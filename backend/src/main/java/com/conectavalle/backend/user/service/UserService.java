package com.conectavalle.backend.user.service;

import com.conectavalle.backend.user.dto.UserResponse;
import com.conectavalle.backend.user.entity.User;
import com.conectavalle.backend.user.mapper.UserMapper;
import com.conectavalle.backend.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String email) {

        User user = userRepository
                .findByEmail(email)
                .filter(account -> account.isActive())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuario no autorizado"));

        return userMapper.toResponse(user);
    }
}