package com.conectavalle.backend.security.cookie;

import com.conectavalle.backend.auth.service.SessionGrant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
public class AuthCookieService {

    public static final String REFRESH_COOKIE_NAME = "CV_REFRESH";

    private static final String COOKIE_PATH = "/api/v1/auth";

    @Value("${app.security.refresh.cookie-secure}")
    private boolean secure;

    public ResponseCookie createRefreshCookie(
            SessionGrant grant) {

        long maxAge = Math.max(
                0,
                Duration.between(
                        Instant.now(),
                        grant.expiresAt()).getSeconds());

        return ResponseCookie
                .from(
                        REFRESH_COOKIE_NAME,
                        grant.refreshToken())
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path(COOKIE_PATH)
                .maxAge(Duration.ofSeconds(maxAge))
                .build();
    }

    public ResponseCookie clearRefreshCookie() {

        return ResponseCookie
                .from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path(COOKIE_PATH)
                .maxAge(Duration.ZERO)
                .build();
    }
}