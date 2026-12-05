package com.conectavalle.backend.auth.controller;

import com.conectavalle.backend.auth.dto.AuthResponse;
import com.conectavalle.backend.auth.dto.LoginRequest;
import com.conectavalle.backend.auth.dto.RegisterRequest;

import com.conectavalle.backend.auth.service.AuthService;
import com.conectavalle.backend.auth.service.LoginService;
import com.conectavalle.backend.auth.service.LoginResult;
import com.conectavalle.backend.auth.service.RefreshService;

import com.conectavalle.backend.security.cookie.AuthCookieService;
import com.conectavalle.backend.user.dto.UserResponse;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final LoginService loginService;
    private final RefreshService refreshService;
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
    public ResponseEntity<AuthResponse> refresh(
            @CookieValue(name = AuthCookieService.REFRESH_COOKIE_NAME, required = false) String refreshToken) {

        log.info(
                "[REFRESH CONTROLLER] Token presente: {}, longitud: {}",
                refreshToken != null,
                refreshToken != null ? refreshToken.length() : 0);

        var result = refreshService.refresh(refreshToken);

        if (result.isEmpty()) {

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .header(
                            HttpHeaders.SET_COOKIE,
                            authCookieService
                                    .clearRefreshCookie()
                                    .toString())
                    .build();
        }

        LoginResult refreshed = result.get();

        var cookie = authCookieService
                .createRefreshCookie(refreshed.session());

        return ResponseEntity
                .ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        cookie.toString())
                .body(refreshed.response());
    }

    @GetMapping("/csrf")
    public ResponseEntity<Void> csrf(CsrfToken csrfToken) {

        csrfToken.getToken();

        return ResponseEntity.noContent().build();
    }
}