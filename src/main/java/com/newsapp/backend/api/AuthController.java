package com.newsapp.backend.api;

import com.newsapp.backend.api.dto.ApiDtos.AuthResponse;
import com.newsapp.backend.api.dto.ApiDtos.ChangePasswordRequest;
import com.newsapp.backend.api.dto.ApiDtos.LoginRequest;
import com.newsapp.backend.service.AuthService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.Instant;

import static com.newsapp.backend.service.AuthService.AuthResult;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "JWT sign-in, refresh-token, logout, profile, and password endpoints.")
public class AuthController {
    private static final String COOKIE_NAME = "news_refresh";
    private final AuthService authService;
    private final boolean secureCookies;
    private final long refreshTokenDays;

    public AuthController(AuthService authService,
                          @Value("${app.security.secure-cookies:false}") boolean secureCookies,
                          @Value("${app.security.refresh-token-days:7}") long refreshTokenDays) {
        this.authService = authService;
        this.secureCookies = secureCookies;
        this.refreshTokenDays = refreshTokenDays;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return withSession(authService.login(request.email(), request.password()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@CookieValue(name = COOKIE_NAME, required = false) String token) {
        return withSession(authService.refresh(token));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CookieValue(name = COOKIE_NAME, required = false) String token) {
        authService.logout(token);
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, clearCookie().toString()).build();
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    public Object me(Authentication authentication) {
        return authService.currentUser(authentication.getName());
    }

    @PostMapping("/password")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> changePassword(Authentication authentication,
                                               @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(authentication.getName(), request.currentPassword(), request.newPassword());
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<AuthResponse> withSession(AuthResult result) {
        Duration maxAge = Duration.between(Instant.now(), result.refreshExpiresAt());
        ResponseCookie cookie = ResponseCookie.from(COOKIE_NAME, result.refreshToken())
                .httpOnly(true).secure(secureCookies).sameSite("Strict").path("/api/auth")
                .maxAge(maxAge.isNegative() ? Duration.ZERO : maxAge).build();
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie.toString()).body(result.response());
    }

    private ResponseCookie clearCookie() {
        return ResponseCookie.from(COOKIE_NAME, "").httpOnly(true).secure(secureCookies)
                .sameSite("Strict").path("/api/auth").maxAge(Duration.ZERO).build();
    }
}
