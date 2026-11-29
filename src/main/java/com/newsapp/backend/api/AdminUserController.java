package com.newsapp.backend.api;

import com.newsapp.backend.api.dto.ApiDtos.*;
import com.newsapp.backend.domain.AdminRole;
import com.newsapp.backend.domain.AdminUser;
import com.newsapp.backend.domain.RefreshToken;
import com.newsapp.backend.repository.AdminUserRepository;
import com.newsapp.backend.repository.RefreshTokenRepository;
import com.newsapp.backend.service.ContentService;
import com.newsapp.backend.service.DtoMapper;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
@Tag(name = "Admin Users", description = "Administrator-only user and password management endpoints.")
@SecurityRequirement(name = "bearerAuth")
public class AdminUserController {
    private final AdminUserRepository users;
    private final RefreshTokenRepository tokens;
    private final PasswordEncoder passwords;
    private final ContentService content;
    public AdminUserController(AdminUserRepository users, RefreshTokenRepository tokens, PasswordEncoder passwords, ContentService content) {
        this.users = users; this.tokens = tokens; this.passwords = passwords; this.content = content;
    }
    @GetMapping public List<AdminUserDto> list() { return users.findAll().stream().map(DtoMapper::adminUser).toList(); }
    @PostMapping public AdminUserDto create(@Valid @RequestBody CreateUserRequest body, Authentication auth,
                                            jakarta.servlet.http.HttpServletRequest req) {
        if (users.existsByEmailIgnoreCase(body.email().trim())) throw new ResponseStatusException(HttpStatus.CONFLICT, "The email address is already in use.");
        AdminUser user = new AdminUser(); user.setEmail(body.email().trim().toLowerCase()); user.setFullName(body.fullName().trim());
        user.setPasswordHash(passwords.encode(body.password())); user.setRole(body.role()); user.setEnabled(body.enabled() == null || body.enabled());
        user = users.save(user); content.audit(auth.getName(), "CREATE", "USER", user.getId(), user.getEmail(), req.getRemoteAddr());
        return DtoMapper.adminUser(user);
    }
    @PutMapping("/{id}") public AdminUserDto update(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest body, Authentication auth,
                                                      jakarta.servlet.http.HttpServletRequest req) {
        AdminUser user = users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User account not found."));
        if (user.getEmail().equalsIgnoreCase(auth.getName()) && (!Boolean.TRUE.equals(body.enabled()) || body.role() != AdminRole.ADMIN))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot disable or lower the role of your own account.");
        if (user.getRole() == AdminRole.ADMIN && (body.role() != AdminRole.ADMIN || Boolean.FALSE.equals(body.enabled())) && users.findAll().stream().filter(u -> u.isEnabled() && u.getRole() == AdminRole.ADMIN).count() <= 1)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "At least one active administrator must remain.");
        user.setFullName(body.fullName().trim()); user.setRole(body.role()); if (body.enabled() != null) user.setEnabled(body.enabled());
        user = users.save(user);
        if (!user.isEnabled()) tokens.findAllByUser_IdAndRevokedAtIsNull(user.getId()).forEach(token -> token.setRevokedAt(Instant.now()));
        content.audit(auth.getName(), "UPDATE", "USER", user.getId(), user.getEmail(), req.getRemoteAddr());
        return DtoMapper.adminUser(user);
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication auth, jakarta.servlet.http.HttpServletRequest req) {
        AdminUser user = users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User account not found."));
        if (user.getEmail().equalsIgnoreCase(auth.getName())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot delete your own account.");
        if (user.getRole() == AdminRole.ADMIN && user.isEnabled() && users.findAll().stream().filter(u -> u.isEnabled() && u.getRole() == AdminRole.ADMIN).count() <= 1)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "At least one active administrator must remain.");
        String email = user.getEmail(); tokens.deleteAll(tokens.findAllByUser_Id(id)); users.delete(user);
        content.audit(auth.getName(), "DELETE", "USER", id, email, req.getRemoteAddr());
    }
    @PostMapping("/{id}/password") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@PathVariable Long id, @Valid @RequestBody PasswordResetRequest body, Authentication auth,
                              jakarta.servlet.http.HttpServletRequest req) {
        AdminUser user = users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User account not found."));
        user.setPasswordHash(passwords.encode(body.password())); users.save(user);
        tokens.findAllByUser_IdAndRevokedAtIsNull(id).forEach(token -> token.setRevokedAt(Instant.now()));
        content.audit(auth.getName(), "RESET_PASSWORD", "USER", id, user.getEmail(), req.getRemoteAddr());
    }
    public record PasswordResetRequest(@jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(min=12,max=200) String password) { }
}
