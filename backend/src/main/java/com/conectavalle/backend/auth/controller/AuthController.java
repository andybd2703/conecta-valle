package com.conectavalle.backend.auth.controller;

import java.time.Instant;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.conectavalle.backend.auth.dto.AuthResponse;
import com.conectavalle.backend.auth.dto.LoginRequest;
import com.conectavalle.backend.auth.dto.RegisterRequest;
import com.conectavalle.backend.auth.service.AuthService;
import com.conectavalle.backend.auth.service.LoginResult;
import com.conectavalle.backend.auth.service.LoginService;
import com.conectavalle.backend.auth.service.LogoutService;
import com.conectavalle.backend.auth.service.RefreshService;
import com.conectavalle.backend.common.exception.ApiError;
import com.conectavalle.backend.security.cookie.AuthCookieService;
import com.conectavalle.backend.user.dto.UserResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final LoginService loginService;
    private final RefreshService refreshService;
    private final LogoutService logoutService;
    private final AuthCookieService authCookieService;

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {

        LoginResult result = loginService.login(request);

        var cookie = authCookieService
                .createRefreshCookie(result.session());

        return ResponseEntity
                .ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        cookie.toString())
                .body(result.response());
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(
            @CookieValue(name = AuthCookieService.REFRESH_COOKIE_NAME, required = false) String refreshToken) {

        var result = refreshService.refresh(refreshToken);

        if (result.isEmpty()) {

            ApiError error = new ApiError(
                    Instant.now(),
                    401,
                    "Sesión inválida o expirada",
                    "/api/v1/auth/refresh",
                    Map.of());

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .header(
                            HttpHeaders.SET_COOKIE,
                            authCookieService
                                    .clearRefreshCookie()
                                    .toString())
                    .body(error);
        }

        LoginResult refreshed = result.get();

        return ResponseEntity
                .ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        authCookieService
                                .createRefreshCookie(refreshed.session())
                                .toString())
                .body(refreshed.response());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = AuthCookieService.REFRESH_COOKIE_NAME, required = false) String refreshToken) {

        logoutService.logoutCurrent(refreshToken);

        return ResponseEntity
                .noContent()
                .header(
                        HttpHeaders.SET_COOKIE,
                        authCookieService
                                .clearRefreshCookie()
                                .toString())
                .build();
    }

    @PostMapping("/logout-all")
    public ResponseEntity<Void> logoutAll(
            Authentication authentication) {

        logoutService.logoutAll(
                authentication.getName());

        return ResponseEntity
                .noContent()
                .header(
                        HttpHeaders.SET_COOKIE,
                        authCookieService
                                .clearRefreshCookie()
                                .toString())
                .build();
    }

    @GetMapping("/csrf")
    public ResponseEntity<Void> csrf(CsrfToken csrfToken) {

        csrfToken.getToken();

        return ResponseEntity.noContent().build();
    }
}