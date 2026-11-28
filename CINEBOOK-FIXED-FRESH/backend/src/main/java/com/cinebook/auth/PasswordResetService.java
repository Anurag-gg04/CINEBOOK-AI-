package com.cinebook.auth;

import com.cinebook.common.ApiException;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/** Single-use, 30-minute password-reset links. Only token hashes are persisted. */
@Service
public class PasswordResetService {
    private static final long WINDOW_MILLIS = 15 * 60 * 1000L;
    private static final int MAX_REQUESTS_PER_CLIENT = 8;
    private static final int MAX_REQUESTS_PER_ADDRESS = 3;
    private static final long TOKEN_LIFETIME_SECONDS = 30 * 60L;

    private final UserRepository users;
    private final PasswordResetTokenRepository resetTokens;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final AccountEmailService emails;
    private final String publicUrl;
    private final SecureRandom random = new SecureRandom();
    private final ConcurrentHashMap<String, AttemptWindow> attempts = new ConcurrentHashMap<>();

    private record AttemptWindow(long startedAt, int count) {}

    public PasswordResetService(UserRepository users,
                                PasswordResetTokenRepository resetTokens,
                                RefreshTokenRepository refreshTokens,
                                PasswordEncoder passwordEncoder,
                                AccountEmailService emails,
                                @Value("${app.mail.public-url:http://localhost:5173}") String publicUrl) {
        this.users = users;
        this.resetTokens = resetTokens;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.emails = emails;
        this.publicUrl = publicUrl == null ? "http://localhost:5173" : publicUrl.replaceAll("/+$", "");
    }

    /** Always returns the same public response for existing and unknown email addresses. */
    @Transactional
    public AuthDtos.PasswordResetResponse requestReset(String emailAddress, String clientAddress) {
        String email = normalizeEmail(emailAddress);
        rateLimit("client:" + safe(clientAddress), MAX_REQUESTS_PER_CLIENT);
        rateLimit("email:" + email, MAX_REQUESTS_PER_ADDRESS);

        UserAccount user = users.findByEmailIgnoreCase(email).orElse(null);
        if (user == null || !user.isEnabled() || !user.isEmailVerified()) {
            return genericResponse();
        }

        Instant now = Instant.now();
        resetTokens.expireOutstandingForUser(user.getId(), now);

        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        resetTokens.save(new PasswordResetToken(user, sha256(rawToken), now.plusSeconds(TOKEN_LIFETIME_SECONDS)));

        String resetUrl = publicUrl + "/reset-password?token=" + rawToken;
        // When SMTP is disabled or unavailable, do not leave a valid token that was never delivered.
        if (!emails.sendPasswordReset(user, resetUrl)) {
            resetTokens.expireOutstandingForUser(user.getId(), Instant.now());
        }
        return genericResponse();
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        if (rawToken == null || rawToken.isBlank() || rawToken.length() > 120
                || newPassword == null || newPassword.length() < 12 || newPassword.length() > 72) {
            throw invalidToken();
        }

        Instant now = Instant.now();
        PasswordResetToken token = resetTokens.findByTokenHashForUpdate(sha256(rawToken))
                .orElseThrow(PasswordResetService::invalidToken);
        if (!token.active(now)) throw invalidToken();

        UserAccount user = token.getUser();
        if (!user.isEnabled() || !user.isEmailVerified()) throw invalidToken();

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        token.markUsed(now);
        resetTokens.expireOutstandingForUser(user.getId(), now);
        // Rotating every outstanding refresh credential forces all devices to sign in again.
        refreshTokens.revokeAllActiveForUser(user.getId(), now);
    }

    private void rateLimit(String key, int limit) {
        long now = System.currentTimeMillis();
        AttemptWindow current = attempts.compute(key, (ignored, previous) ->
                previous == null || now - previous.startedAt() >= WINDOW_MILLIS
                        ? new AttemptWindow(now, 1)
                        : new AttemptWindow(previous.startedAt(), previous.count() + 1));
        if (current.count() > limit) {
            throw new ApiException(429, "PASSWORD_RESET_RATE_LIMIT", "Too many password-reset requests. Try again later.");
        }
        if (attempts.size() > 10_000) {
            attempts.entrySet().removeIf(entry -> now - entry.getValue().startedAt() >= WINDOW_MILLIS);
        }
    }

    private static AuthDtos.PasswordResetResponse genericResponse() {
        return new AuthDtos.PasswordResetResponse(
                "If an eligible account exists for that address, password-reset instructions will be sent.");
    }

    private static ApiException invalidToken() {
        return new ApiException(400, "INVALID_PASSWORD_RESET_TOKEN",
                "This password-reset link is invalid, expired, or already used. Request a new link.");
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static String safe(String value) {
        return value == null || value.isBlank() ? "unknown-client" : value.trim();
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
