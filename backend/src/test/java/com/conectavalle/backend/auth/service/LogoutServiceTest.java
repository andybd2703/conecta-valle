package com.conectavalle.backend.auth.service;

import com.conectavalle.backend.auth.entity.AuthSession;
import com.conectavalle.backend.auth.repository.AuthSessionRepository;
import com.conectavalle.backend.auth.repository.RefreshTokenRepository;
import com.conectavalle.backend.user.entity.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LogoutServiceTest {

    @Mock
    private AuthSessionRepository authSessionRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    private RefreshTokenGenerator tokenGenerator;

    private LogoutService logoutService;

    private static final String EMAIL = "demo@conectavalle.example";

    @BeforeEach
    void setUp() {

        tokenGenerator = new RefreshTokenGenerator();

        logoutService = new LogoutService(
                authSessionRepository,
                refreshTokenRepository,
                tokenGenerator);
    }

    private AuthSession createSession() {

        User user = new User();

        user.setEmail(EMAIL);
        user.setActive(true);

        Instant now = Instant.now();

        return new AuthSession(
                user,
                now.minusSeconds(60),
                now.plusSeconds(604800));
    }

    @Test
    void revokesCurrentSession() {

        UUID sessionId = UUID.randomUUID();

        AuthSession session = createSession();

        String rawToken = tokenGenerator.generate();

        String tokenHash = tokenGenerator.hash(rawToken);

        when(refreshTokenRepository
                .findSessionIdByTokenHash(tokenHash))
                .thenReturn(Optional.of(sessionId));

        when(authSessionRepository
                .findByIdForUpdate(sessionId))
                .thenReturn(Optional.of(session));

        logoutService.logoutCurrent(rawToken);

        assertThat(session.isRevoked()).isTrue();

        assertThat(session.getRevokedAt()).isNotNull();

        verify(authSessionRepository)
                .findByIdForUpdate(sessionId);
    }

    @Test
    void ignoresMissingOrInvalidRefreshToken() {

        logoutService.logoutCurrent(null);

        logoutService.logoutCurrent("");

        logoutService.logoutCurrent("invalid-token");

        verifyNoInteractions(
                authSessionRepository,
                refreshTokenRepository);
    }

    @Test
    void ignoresUnknownRefreshToken() {

        String rawToken = tokenGenerator.generate();

        String tokenHash = tokenGenerator.hash(rawToken);

        when(refreshTokenRepository
                .findSessionIdByTokenHash(tokenHash))
                .thenReturn(Optional.empty());

        logoutService.logoutCurrent(rawToken);

        verify(refreshTokenRepository)
                .findSessionIdByTokenHash(tokenHash);

        verifyNoInteractions(authSessionRepository);
    }

    @Test
    void preservesOriginalRevocationTimestamp() {

        UUID sessionId = UUID.randomUUID();

        AuthSession session = createSession();

        Instant originalRevocation = Instant.now().minusSeconds(30);

        session.revoke(originalRevocation);

        String rawToken = tokenGenerator.generate();

        String tokenHash = tokenGenerator.hash(rawToken);

        when(refreshTokenRepository
                .findSessionIdByTokenHash(tokenHash))
                .thenReturn(Optional.of(sessionId));

        when(authSessionRepository
                .findByIdForUpdate(sessionId))
                .thenReturn(Optional.of(session));

        logoutService.logoutCurrent(rawToken);

        assertThat(session.getRevokedAt())
                .isEqualTo(originalRevocation);
    }

    @Test
    void revokesAllUserSessions() {

        UUID firstId = UUID.randomUUID();

        UUID secondId = UUID.randomUUID();

        AuthSession firstSession = createSession();

        AuthSession secondSession = createSession();

        when(authSessionRepository
                .findUnrevokedSessionIdsByEmail(EMAIL))
                .thenReturn(List.of(firstId, secondId));

        when(authSessionRepository
                .findByIdForUpdate(firstId))
                .thenReturn(Optional.of(firstSession));

        when(authSessionRepository
                .findByIdForUpdate(secondId))
                .thenReturn(Optional.of(secondSession));

        logoutService.logoutAll(EMAIL);

        assertThat(firstSession.isRevoked()).isTrue();

        assertThat(secondSession.isRevoked()).isTrue();

        verify(authSessionRepository)
                .findByIdForUpdate(firstId);

        verify(authSessionRepository)
                .findByIdForUpdate(secondId);
    }

    @Test
    void handlesUserWithoutSessions() {

        when(authSessionRepository
                .findUnrevokedSessionIdsByEmail(EMAIL))
                .thenReturn(List.of());

        logoutService.logoutAll(EMAIL);

        verify(authSessionRepository)
                .findUnrevokedSessionIdsByEmail(EMAIL);

        verifyNoMoreInteractions(authSessionRepository);

        verifyNoInteractions(refreshTokenRepository);
    }
}