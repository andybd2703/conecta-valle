package com.conectavalle.backend.user.service;

import com.conectavalle.backend.user.entity.User;
import com.conectavalle.backend.user.mapper.UserMapper;
import com.conectavalle.backend.user.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(
                userRepository,
                new UserMapper());
    }

    @Test
    void returnsSafeProfileForAuthenticatedUser() {

        String email = "ana@conectavalle.example";

        User user = new User();

        user.setFirstName("Ana");
        user.setLastName("Valle");
        user.setEmail(email);
        user.setPasswordHash("never-return-this-value");
        user.setActive(true);
        user.setEmailVerified(false);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        var response = userService.getCurrentUser(email);

        assertThat(response).isNotNull();
        assertThat(response.email()).isEqualTo(email);
        assertThat(response.firstName()).isEqualTo("Ana");
        assertThat(response.lastName()).isEqualTo("Valle");
        assertThat(response.active()).isTrue();
        assertThat(response.emailVerified()).isFalse();
        assertThat(response.roles()).isEmpty();

        assertThat(response.toString())
                .doesNotContain("never-return-this-value");

        verify(userRepository).findByEmail(email);
    }

    @Test
    void rejectsProfileWhenUserDoesNotExist() {

        String email = "missing@example.com";

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.empty());

        assertThatThrownBy(
                () -> userService.getCurrentUser(email))
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        exception -> assertThat(
                                exception.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED));

        verify(userRepository).findByEmail(email);
    }

    @Test
    void rejectsProfileWhenUserIsInactive() {

        String email = "inactive@conectavalle.example";

        User user = new User();

        user.setEmail(email);
        user.setActive(false);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        assertThatThrownBy(
                () -> userService.getCurrentUser(email))
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        exception -> assertThat(
                                exception.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED));

        verify(userRepository).findByEmail(email);
    }
}