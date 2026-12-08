package com.conectavalle.backend.auth.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SessionGrant(
        UUID sessionId,
        String refreshToken,
        Instant expiresAt,
        String email,
        List<String> roles) {

    @Override
    public String toString() {
        return "SessionGrant[refreshToken=REDACTED]";
    }
}