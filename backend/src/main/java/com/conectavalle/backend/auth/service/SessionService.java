package com.conectavalle.backend.auth.service;

import com.conectavalle.backend.auth.entity.AuthSession;
import com.conectavalle.backend.auth.repository.AuthSessionRepository;
import com.conectavalle.backend.user.entity.User;
import com.conectavalle.backend.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class SessionService {

    private final UserRepository userRepository;
    private final AuthSessionRepository authSessionRepository;
    private final RefreshTokenService refreshTokenService;

    @Value("${app.security.refresh.session-ttl}")
    private long sessionTtl;

    @Transactional
    public SessionGrant createSession(String email) {

        User user = userRepository
                .findByEmail(email)
                .filter(User::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Credenciales inválidas"));

        Instant now = Instant.now()
                .truncatedTo(ChronoUnit.MICROS);

        Instant expiresAt = now.plusSeconds(sessionTtl);

        AuthSession session = new AuthSession(
                user,
                now,
                expiresAt);

        AuthSession savedSession = authSessionRepository.save(session);

        return refreshTokenService.issue(
                savedSession,
                now);
    }
}