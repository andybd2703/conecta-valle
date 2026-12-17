package com.conectavalle.backend.user.dto;

import java.time.Instant;
import java.util.Set;

public record UserResponse(

    Long id,
    String firstName,
    String lastName,
    String email,
    boolean active,
    boolean emailVerified,
    Set<String> roles,
    String phone,
    String whatsapp,
    Instant createdAt

) {
}