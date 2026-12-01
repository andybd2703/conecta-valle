package com.conectavalle.backend.auth.service;

import com.conectavalle.backend.auth.dto.RegisterRequest;

import com.conectavalle.backend.role.entity.Role;
import com.conectavalle.backend.role.entity.RoleName;
import com.conectavalle.backend.role.repository.RoleRepository;

import com.conectavalle.backend.user.dto.UserResponse;
import com.conectavalle.backend.user.entity.User;
import com.conectavalle.backend.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserResponse register(RegisterRequest request) {

        String email = request.email()
                .strip()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No fue posible registrar el correo"
            );
        }

        if (request.password()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La contraseña supera el límite permitido"
            );
        }

        Role userRole = roleRepository
                .findByName(RoleName.USER)
                .orElseThrow(() -> new IllegalStateException(
                        "El rol USER no está configurado"
                ));

        User user = new User();

        user.setFirstName(request.firstName().strip());
        user.setLastName(request.lastName().strip());
        user.setEmail(email);

        user.setPasswordHash(
                passwordEncoder.encode(request.password())
        );

        user.getRoles().add(userRole);

        try {
            User savedUser = userRepository.saveAndFlush(user);

            return toResponse(savedUser);

        } catch (DataIntegrityViolationException exception) {

            Throwable cause = exception;

            while (cause != null) {

                if (cause instanceof
                        org.hibernate.exception.ConstraintViolationException violation
                        && "users_email_key".equals(
                                violation.getConstraintName())) {

                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "No fue posible registrar el correo"
                    );
                }

                cause = cause.getCause();
            }

            throw exception;
        }
    }

    private UserResponse toResponse(User user) {

        return new UserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.isActive(),
                user.isEmailVerified(),
                user.getRoles()
                        .stream()
                        .map(role -> role.getName().name())
                        .collect(Collectors.toUnmodifiableSet()),
                user.getCreatedAt()
        );
    }
}