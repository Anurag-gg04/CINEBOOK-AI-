package com.cinebook.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {
    @Mock private UserRepository users;
    @Mock private PasswordResetTokenRepository resetTokens;
    @Mock private RefreshTokenRepository refreshTokens;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AccountEmailService emails;

    private PasswordResetService service;

    @BeforeEach
    void setUp() {
        service = new PasswordResetService(users, resetTokens, refreshTokens, passwordEncoder, emails,
                "https://cinebook.example");
    }

    @Test
    void requestUsesGenericResponseAndPersistsOnlyHashedToken() {
        UserAccount user = org.mockito.Mockito.mock(UserAccount.class);
        when(user.getId()).thenReturn(42L);
        when(user.isEnabled()).thenReturn(true);
        when(user.isEmailVerified()).thenReturn(true);
        when(users.findByEmailIgnoreCase("reader@example.com")).thenReturn(Optional.of(user));
        when(emails.sendPasswordReset(eq(user), anyString())).thenReturn(true);

        AuthDtos.PasswordResetResponse response = service.requestReset("Reader@Example.com", "192.0.2.10");

        assertTrue(response.message().contains("If an eligible account exists"));
        org.mockito.ArgumentCaptor<PasswordResetToken> saved = org.mockito.ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(resetTokens).save(saved.capture());
        assertEquals(64, saved.getValue().getTokenHash().length());
        assertTrue(saved.getValue().getExpiresAt().isAfter(Instant.now()));
        verify(emails).sendPasswordReset(eq(user), anyString());
    }

    @Test
    void unknownAddressReturnsSameGenericResponseWithoutSendingEmail() {
        when(users.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());

        AuthDtos.PasswordResetResponse response = service.requestReset("missing@example.com", "192.0.2.11");

        assertTrue(response.message().contains("If an eligible account exists"));
        verify(emails, never()).sendPasswordReset(any(), anyString());
        verify(resetTokens, never()).save(any());
    }

    @Test
    void resetChangesPasswordAndRevokesEveryRefreshSession() {
        UserAccount user = org.mockito.Mockito.mock(UserAccount.class);
        when(user.getId()).thenReturn(84L);
        when(user.isEnabled()).thenReturn(true);
        when(user.isEmailVerified()).thenReturn(true);
        PasswordResetToken token = org.mockito.Mockito.mock(PasswordResetToken.class);
        when(token.active(any(Instant.class))).thenReturn(true);
        when(token.getUser()).thenReturn(user);
        when(resetTokens.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(token));
        when(passwordEncoder.encode("correct horse battery staple")).thenReturn("encoded-password-hash");

        service.resetPassword("opaque-reset-token", "correct horse battery staple");

        verify(user).setPasswordHash("encoded-password-hash");
        verify(token).markUsed(any(Instant.class));
        verify(resetTokens).expireOutstandingForUser(eq(84L), any(Instant.class));
        verify(refreshTokens).revokeAllActiveForUser(eq(84L), any(Instant.class));
    }

    @Test
    void expiredOrReplayedTokenCannotChangePassword() {
        PasswordResetToken token = org.mockito.Mockito.mock(PasswordResetToken.class);
        when(token.active(any(Instant.class))).thenReturn(false);
        when(resetTokens.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(token));

        org.junit.jupiter.api.Assertions.assertThrows(
                com.cinebook.common.ApiException.class,
                () -> service.resetPassword("expired-reset-token", "correct horse battery staple"));
        verify(passwordEncoder, never()).encode(anyString());
        verify(refreshTokens, never()).revokeAllActiveForUser(any(), any());
    }
}
