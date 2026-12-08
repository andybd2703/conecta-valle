package com.conectavalle.backend.auth.service;

import com.conectavalle.backend.auth.entity.AuthSession;
import com.conectavalle.backend.auth.repository.AuthSessionRepository;
import com.conectavalle.backend.auth.repository.RefreshTokenRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LogoutService {

    private final AuthSessionRepository authSessionRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final RefreshTokenGenerator tokenGenerator;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void logoutCurrent(String rawToken) {

        if (rawToken == null
                || !rawToken.matches("[A-Za-z0-9_-]{43}")) {
            return;
        }

        String tokenHash = tokenGenerator.hash(rawToken);

        refreshTokenRepository
                .findSessionIdByTokenHash(tokenHash)
                .flatMap(authSessionRepository::findByIdForUpdate)
                .ifPresent(this::revokeSession);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void logoutAll(String email) {

        var sessionIds = authSessionRepository
                .findUnrevokedSessionIdsByEmail(email);

        for (UUID sessionId : sessionIds) {

            authSessionRepository
                    .findByIdForUpdate(sessionId)
                    .ifPresent(this::revokeSession);
        }
    }

    private void revokeSession(AuthSession session) {

        Instant now = Instant.now()
                .truncatedTo(ChronoUnit.MICROS);

        session.revoke(now);
    }
}