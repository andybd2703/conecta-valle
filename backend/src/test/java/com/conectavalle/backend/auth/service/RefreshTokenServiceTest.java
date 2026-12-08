package com.conectavalle.backend.auth.service;

import com.conectavalle.backend.auth.entity.AuthSession;
import com.conectavalle.backend.auth.entity.RefreshToken;
import com.conectavalle.backend.auth.repository.AuthSessionRepository;
import com.conectavalle.backend.auth.repository.RefreshTokenRepository;
import com.conectavalle.backend.user.entity.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private AuthSessionRepository authSessionRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    private RefreshTokenGenerator tokenGenerator;

    private RefreshTokenService refreshTokenService;

    @BeforeEach
    void setUp() {

        tokenGenerator = new RefreshTokenGenerator();

        refreshTokenService = new RefreshTokenService(
                authSessionRepository,
                refreshTokenRepository,
                tokenGenerator);
    }

    private AuthSession createSession(UUID sessionId) {

        User user = new User();

        user.setEmail("ana@conectavalle.example");
        user.setActive(true);

        Instant now = Instant.now();

        AuthSession session = new AuthSession(
                user,
                now.minusSeconds(60),
                now.plusSeconds(604800));

        ReflectionTestUtils.setField(
                session,
                "id",
                sessionId);

        return session;
    }

    @Test
    void rotatesValidRefreshToken() {

        UUID sessionId = UUID.randomUUID();

        AuthSession session = createSession(sessionId);

        String rawToken = tokenGenerator.generate();

        String tokenHash = tokenGenerator.hash(rawToken);

        RefreshToken oldToken = new RefreshToken(
                session,
                tokenHash,
                session.getCreatedAt());

        when(refreshTokenRepository
                .findSessionIdByTokenHash(tokenHash))
                .thenReturn(Optional.of(sessionId));

        when(authSessionRepository.findByIdForUpdate(sessionId))
                .thenReturn(Optional.of(session));

        when(refreshTokenRepository.findByTokenHash(tokenHash))
                .thenReturn(Optional.of(oldToken));

        var result = refreshTokenService.rotate(rawToken);

        assertThat(result).isPresent();

        SessionGrant grant = result.orElseThrow();

        assertThat(oldToken.isUsed()).isTrue();

        assertThat(grant.refreshToken())
                .isNotEqualTo(rawToken)
                .matches("[A-Za-z0-9_-]{43}");

        assertThat(grant.sessionId())
                .isEqualTo(sessionId);

        assertThat(grant.expiresAt())
                .isEqualTo(session.getExpiresAt());

        var captor = ArgumentCaptor.forClass(
                RefreshToken.class);

        var ordered = inOrder(refreshTokenRepository);

        ordered.verify(refreshTokenRepository).flush();

        ordered.verify(refreshTokenRepository)
                .save(captor.capture());

        assertThat(captor.getValue().getTokenHash())
                .isEqualTo(
                        tokenGenerator.hash(grant.refreshToken()));

        assertThat(captor.getValue().getTokenHash())
                .matches("[0-9a-f]{64}")
                .isNotEqualTo(grant.refreshToken());

        assertThat(session.isRevoked()).isFalse();
    }

    @Test
    void revokesSessionWhenUsedTokenIsReplayed() {

        UUID sessionId = UUID.randomUUID();

        AuthSession session = createSession(sessionId);

        String rawToken = tokenGenerator.generate();

        String tokenHash = tokenGenerator.hash(rawToken);

        RefreshToken oldToken = new RefreshToken(
                session,
                tokenHash,
                session.getCreatedAt());

        oldToken.markAsUsed(Instant.now().minusSeconds(5));

        when(refreshTokenRepository
                .findSessionIdByTokenHash(tokenHash))
                .thenReturn(Optional.of(sessionId));

        when(authSessionRepository.findByIdForUpdate(sessionId))
                .thenReturn(Optional.of(session));

        when(refreshTokenRepository.findByTokenHash(tokenHash))
                .thenReturn(Optional.of(oldToken));

        var result = refreshTokenService.rotate(rawToken);

        assertThat(result).isEmpty();

        assertThat(session.isRevoked()).isTrue();

        verify(refreshTokenRepository, never())
                .save(any(RefreshToken.class));
    }

    @Test
    void rejectsUnknownRefreshToken() {

        String rawToken = tokenGenerator.generate();

        String tokenHash = tokenGenerator.hash(rawToken);

        when(refreshTokenRepository
                .findSessionIdByTokenHash(tokenHash))
                .thenReturn(Optional.empty());

        var result = refreshTokenService.rotate(rawToken);

        assertThat(result).isEmpty();

        verifyNoInteractions(authSessionRepository);
    }
}