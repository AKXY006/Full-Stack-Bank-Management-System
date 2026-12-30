package com.bank.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bank.config.JwtProperties;
import com.bank.config.SecurityProperties;
import com.bank.dto.AuthDtos;
import com.bank.dto.MessageResponse;
import com.bank.entity.AppUser;
import com.bank.entity.RefreshToken;
import com.bank.entity.Role;
import com.bank.entity.UserStatus;
import com.bank.exception.AccountLockedException;
import com.bank.exception.BusinessRuleException;
import com.bank.exception.ConflictException;
import com.bank.exception.ForbiddenException;
import com.bank.exception.NotFoundException;
import com.bank.exception.UnauthorizedException;
import com.bank.mapper.UserMapper;
import com.bank.repository.AppUserRepository;
import com.bank.repository.RefreshTokenRepository;
import com.bank.security.JwtService;
import com.bank.security.UserPrincipal;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final AppUserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final SecurityProperties securityProperties;
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        String fullName = request.fullName().trim();
        String email = normalizeEmail(request.email());
        String password = request.password();

        validatePassword(password);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }

        AppUser user = new AppUser();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPhone(trimToNull(request.phone()));
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(Role.CUSTOMER);
        user.setStatus(UserStatus.ACTIVE);
        user.setTokenVersion(0);
        AppUser saved = userRepository.save(user);

        log.info("Registered new customer {}", saved.getEmail());
        return issueTokens(saved);
    }

    @Transactional
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        String email = normalizeEmail(request.email());
        AppUser user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UnauthorizedException("INVALID_CREDENTIALS", "Email or password is incorrect"));

        Instant now = Instant.now();
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            throw new AccountLockedException("Too many failed login attempts. Try again after " + user.getLockedUntil());
        }
        if (!user.isActive()) {
            throw new ForbiddenException("This account is " + user.getStatus().name().toLowerCase(Locale.ROOT) + ". Contact support.");
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            registerFailedLogin(user, now);
            throw new UnauthorizedException("INVALID_CREDENTIALS", "Email or password is incorrect");
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(now);
        userRepository.save(user);

        log.info("Customer {} signed in", user.getEmail());
        return issueTokens(user);
    }

    @Transactional
    public AuthDtos.AuthResponse refresh(AuthDtos.RefreshRequest request) {
        String tokenHash = hash(request.refreshToken());
        RefreshToken stored = refreshTokenRepository.findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("INVALID_REFRESH_TOKEN", "Invalid refresh token"));

        AppUser user = stored.getUser();
        if (stored.isRevoked()) {
            // Reuse of an already-rotated token suggests theft: revoke the whole family.
            for (RefreshToken active : refreshTokenRepository.findByUserIdAndRevokedFalse(user.getId())) {
                active.setRevoked(true);
                refreshTokenRepository.save(active);
            }
            user.setTokenVersion(user.getTokenVersion() + 1);
            userRepository.save(user);
            log.warn("Refresh token reuse detected for {}. All sessions revoked.", user.getEmail());
            throw new UnauthorizedException(
                    "REFRESH_TOKEN_REUSED",
                    "This refresh token has already been used. Please sign in again."
            );
        }
        if (!stored.isUsable()) {
            throw new UnauthorizedException("REFRESH_TOKEN_EXPIRED", "Refresh token has expired");
        }
        if (!user.isActive()) {
            throw new ForbiddenException("This account is not active. Contact support.");
        }

        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        return issueTokens(user);
    }

    @Transactional
    public MessageResponse logout(UserPrincipal principal, AuthDtos.LogoutRequest request) {
        AppUser user = requireUser(principal.id());

        if (request != null && request.refreshToken() != null && !request.refreshToken().isBlank()) {
            refreshTokenRepository.findByTokenHash(hash(request.refreshToken()))
                    .filter(token -> token.getUser().getId().equals(user.getId()))
                    .ifPresent(token -> {
                        token.setRevoked(true);
                        refreshTokenRepository.save(token);
                    });
        } else {
            refreshTokenRepository.revokeAllByUserId(user.getId());
            user.setTokenVersion(user.getTokenVersion() + 1);
            userRepository.save(user);
        }

        return new MessageResponse("Signed out successfully");
    }

    @Transactional
    public MessageResponse changePassword(UserPrincipal principal, AuthDtos.ChangePasswordRequest request) {
        AppUser user = requireUser(principal.id());
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException("INVALID_PASSWORD", "Current password is incorrect");
        }
        validatePassword(request.newPassword());
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BusinessRuleException("PASSWORD_REUSE", "New password must be different from the current password");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setTokenVersion(user.getTokenVersion() + 1);
        userRepository.save(user);
        refreshTokenRepository.revokeAllByUserId(user.getId());

        log.info("Password changed for {}", user.getEmail());
        return new MessageResponse("Password changed successfully. Please sign in again.");
    }

    @Transactional
    public AuthDtos.UserResponse updateProfile(UserPrincipal principal, AuthDtos.UpdateProfileRequest request) {
        AppUser user = requireUser(principal.id());
        user.setFullName(request.fullName().trim());
        user.setPhone(trimToNull(request.phone()));
        return UserMapper.toResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserResponse getUser(Long userId) {
        return UserMapper.toResponse(requireUser(userId));
    }

    private AuthDtos.AuthResponse issueTokens(AppUser user) {
        JwtService.IssuedToken accessToken = jwtService.createAccessToken(user);

        String rawRefreshToken = generateRefreshToken();
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(hash(rawRefreshToken));
        refreshToken.setExpiresAt(Instant.now().plus(Duration.ofDays(Math.max(1, jwtProperties.refreshTokenDays()))));
        refreshToken.setRevoked(false);
        refreshTokenRepository.save(refreshToken);

        return new AuthDtos.AuthResponse(
                accessToken.value(),
                rawRefreshToken,
                "Bearer",
                accessToken.expiresInSeconds(),
                UserMapper.toResponse(user)
        );
    }

    private void registerFailedLogin(AppUser user, Instant now) {
        int attempts = user.getFailedLoginAttempts() + 1;
        user.setFailedLoginAttempts(attempts);
        if (attempts >= securityProperties.maxFailedLogins()) {
            user.setLockedUntil(now.plus(Duration.ofMinutes(securityProperties.lockMinutes())));
            log.warn("Locked account {} after {} failed login attempts", user.getEmail(), attempts);
        }
        userRepository.save(user);
    }

    private AppUser requireUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User", id));
    }

    private void validatePassword(String password) {
        if (password == null
                || password.length() < 8
                || password.length() > 72
                || !password.matches(".*[A-Za-z].*")
                || !password.matches(".*\\d.*")) {
            throw new BusinessRuleException(
                    "WEAK_PASSWORD",
                    "Password must be 8-72 characters and include at least one letter and one digit"
            );
        }
    }

    private String generateRefreshToken() {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
