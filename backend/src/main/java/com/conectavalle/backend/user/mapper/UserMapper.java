package com.conectavalle.backend.user.mapper;

import com.conectavalle.backend.user.dto.UserResponse;
import com.conectavalle.backend.user.entity.User;

import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Component
public class UserMapper {

    public UserResponse toResponse(User user) {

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
                user.getPhone(),
                user.getWhatsapp(),
                user.getCreatedAt());
    }
}