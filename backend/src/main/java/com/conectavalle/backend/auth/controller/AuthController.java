package com.conectavalle.backend.auth.controller;

import com.conectavalle.backend.auth.dto.AuthResponse;
import com.conectavalle.backend.auth.dto.LoginRequest;
import com.conectavalle.backend.auth.dto.RegisterRequest;
import com.conectavalle.backend.auth.service.AuthService;
import com.conectavalle.backend.auth.service.LoginService;
import com.conectavalle.backend.user.dto.UserResponse;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final LoginService loginService;

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(
            @Valid @RequestBody RegisterRequest request
    ) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {

        return ResponseEntity
                .ok(loginService.login(request));
    }
}