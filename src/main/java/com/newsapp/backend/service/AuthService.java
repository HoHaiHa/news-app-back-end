package com.newsapp.backend.service;

import com.newsapp.backend.api.dto.ApiDtos.AuthResponse;
import com.newsapp.backend.api.dto.ApiDtos.AuthUserDto;
import com.newsapp.backend.domain.AdminUser;
import com.newsapp.backend.domain.RefreshToken;
import com.newsapp.backend.repository.AdminUserRepository;
import com.newsapp.backend.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

@Service
public class AuthService {
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final long LOCK_MINUTES = 15;
    private final AuthenticationManager authenticationManager;
    private final AdminUserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final long refreshTokenDays;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(AuthenticationManager authenticationManager, AdminUserRepository users,
                       RefreshTokenRepository refreshTokens, PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       @Value("${app.security.refresh-token-days:7}") long refreshTokenDays) {
        this.authenticationManager = authenticationManager;
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenDays = refreshTokenDays;
    }

    @Transactional
    public AuthResult login(String email, String password) {
        AdminUser user = users.findByEmailIgnoreCase(email.trim()).orElseThrow(this::invalidCredentials);
        if (!user.isEnabled()) throw invalidCredentials();
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Account temporarily locked after too many failed sign-in attempts.");
        }
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(user.getEmail(), password));
        } catch (AuthenticationException exception) {
            user.setFailedLoginAttempts(user.getFailedLoginAttempts() + 1);
            if (user.getFailedLoginAttempts() >= MAX_FAILED_ATTEMPTS) {
                user.setFailedLoginAttempts(0);
                user.setLockedUntil(Instant.now().plus(LOCK_MINUTES, ChronoUnit.MINUTES));
            }
            users.save(user);
            if (exception instanceof LockedException) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Account temporarily locked after too many failed sign-in attempts.");
            }
            if (exception instanceof DisabledException) throw invalidCredentials();
            throw invalidCredentials();
        }
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        users.save(user);
        return issueSession(user);
    }

    @Transactional
    public AuthResult refresh(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) throw invalidCredentials();
        RefreshToken saved = refreshTokens.findByTokenHash(hash(rawToken)).orElseThrow(this::invalidCredentials);
        Instant now = Instant.now();
        if (saved.getRevokedAt() != null || saved.getExpiresAt().isBefore(now) || !saved.getUser().isEnabled()) {
            throw invalidCredentials();
        }
        saved.setRevokedAt(now);
        refreshTokens.save(saved);
        return issueSession(saved.getUser());
    }

    @Transactional
    public void logout(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) return;
        refreshTokens.findByTokenHash(hash(rawToken)).ifPresent(token -> {
            if (token.getRevokedAt() == null) {
                token.setRevokedAt(Instant.now());
                refreshTokens.save(token);
            }
        });
    }

    @Transactional(readOnly = true)
    public AuthUserDto currentUser(String email) {
        AdminUser user = users.findByEmailIgnoreCase(email).orElseThrow(this::invalidCredentials);
        return userDto(user);
    }

    @Transactional
    public void changePassword(String email, String currentPassword, String newPassword) {
        AdminUser user = users.findByEmailIgnoreCase(email).orElseThrow(this::invalidCredentials);
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The current password is incorrect.");
        }
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The new password must differ from the current password.");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        users.save(user);
        refreshTokens.findAllByUser_IdAndRevokedAtIsNull(user.getId()).forEach(token -> token.setRevokedAt(Instant.now()));
    }

    private AuthResult issueSession(AdminUser user) {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        String rawRefreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(hash(rawRefreshToken));
        refreshToken.setExpiresAt(Instant.now().plus(refreshTokenDays, ChronoUnit.DAYS));
        refreshTokens.save(refreshToken);
        JwtService.IssuedToken access = jwtService.issue(user);
        AuthResponse response = new AuthResponse(access.value(), "Bearer", access.expiresAt(), userDto(user));
        return new AuthResult(response, rawRefreshToken, refreshToken.getExpiresAt());
    }

    private AuthUserDto userDto(AdminUser user) {
        return new AuthUserDto(user.getId(), user.getEmail(), user.getFullName(), user.getRole());
    }

    private ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "The email address or password is incorrect.");
    }

    private String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required by the Java runtime", exception);
        }
    }

    public record AuthResult(AuthResponse response, String refreshToken, Instant refreshExpiresAt) { }
}
