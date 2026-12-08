package com.conectavalle.backend.auth.service;

import com.conectavalle.backend.auth.entity.AuthSession;
import com.conectavalle.backend.auth.entity.RefreshToken;
import com.conectavalle.backend.auth.repository.AuthSessionRepository;
import com.conectavalle.backend.auth.repository.RefreshTokenRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final AuthSessionRepository authSessionRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final RefreshTokenGenerator tokenGenerator;

    SessionGrant issue(AuthSession session, Instant now) {

        String rawToken = tokenGenerator.generate();

        String tokenHash = tokenGenerator.hash(rawToken);

        RefreshToken refreshToken = new RefreshToken(
                session,
                tokenHash,
                now);

        refreshTokenRepository.save(refreshToken);

        List<String> roles = session.getUser()
                .getRoles()
                .stream()
                .map(role -> role.getName().name())
                .distinct()
                .sorted()
                .toList();

        return new SessionGrant(
                session.getId(),
                rawToken,
                session.getExpiresAt(),
                session.getUser().getEmail(),
                roles);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Optional<SessionGrant> rotate(String rawToken) {

        if (rawToken == null
                || !rawToken.matches("[A-Za-z0-9_-]{43}")) {

            return Optional.empty();
        }

        String tokenHash = tokenGenerator.hash(rawToken);

        var sessionId = refreshTokenRepository
                .findSessionIdByTokenHash(tokenHash);

        if (sessionId.isEmpty()) {
            return Optional.empty();
        }

        var lockedSession = authSessionRepository
                .findByIdForUpdate(sessionId.get());

        if (lockedSession.isEmpty()) {
            return Optional.empty();
        }

        AuthSession session = lockedSession.get();

        Instant now = Instant.now()
                .truncatedTo(ChronoUnit.MICROS);

        if (!session.isActive(now)) {
            return Optional.empty();
        }

        var storedToken = refreshTokenRepository
                .findByTokenHash(tokenHash);

        if (storedToken.isEmpty()) {
            return Optional.empty();
        }

        RefreshToken currentToken = storedToken.get();

        if (currentToken.isUsed()) {

            session.revoke(now);

            return Optional.empty();
        }

        if (!session.getUser().isActive()) {

            session.revoke(now);

            return Optional.empty();
        }

        currentToken.markAsUsed(now);

        refreshTokenRepository.flush();

        return Optional.of(issue(session, now));
    }
}