package com.conectavalle.backend.auth.service;

import com.conectavalle.backend.auth.dto.AuthResponse;
import com.conectavalle.backend.security.jwt.JwtService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RefreshService {

    private final RefreshTokenService refreshTokenService;
    private final JwtService jwtService;

    public Optional<LoginResult> refresh(String rawToken) {

        return refreshTokenService.rotate(rawToken)
                .map(session -> {

                    String accessToken = jwtService.generateToken(
                            session.email(),
                            session.roles());

                    AuthResponse response = new AuthResponse(
                            accessToken,
                            "Bearer",
                            jwtService.getAccessTokenTtl(),
                            session.email(),
                            session.roles());

                    return new LoginResult(
                            response,
                            session);
                });
    }
}