package com.conectavalle.backend.auth.service;

import com.conectavalle.backend.auth.dto.AuthResponse;

public record LoginResult(
        AuthResponse response,
        SessionGrant session) {

    @Override
    public String toString() {
        return "LoginResult[tokens=REDACTED]";
    }
}