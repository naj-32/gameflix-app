
package com.example.demo;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthControllerTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final JwtService jwtService = mock(JwtService.class);

    private final AuthController authController =
            new AuthController(userRepository, passwordEncoder, jwtService);

    @Test
    void loginWithCorrectPassword_ShouldSucceed() {
        User user = new User("test@example.com", "hashedPassword");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "hashedPassword"))
                .thenReturn(true);
        when(jwtService.generateToken(user))
                .thenReturn("test-token");

        ResponseEntity<?> response = authController.login(
                new LoginRequest("test@example.com", "password123"));

        assertEquals(200, response.getStatusCode().value());
        assertEquals("test-token", ((Map<?, ?>) response.getBody()).get("token"));
    }

    @Test
    void loginWithWrongPassword_ShouldFail() {
        User user = new User("test@example.com", "hashedPassword");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongpassword", "hashedPassword"))
                .thenReturn(false);

        ResponseEntity<?> response = authController.login(
                new LoginRequest("test@example.com", "wrongpassword"));

        assertEquals(401, response.getStatusCode().value());
        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void registerDuplicateEmail_ShouldFail() {
        when(passwordEncoder.encode("password123"))
                .thenReturn("hashedPassword");
        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate email"));

        ResponseEntity<?> response = authController.register(
                new RegisterRequest("test@example.com", "password123"));

        assertEquals(409, response.getStatusCode().value());
        assertNotNull(response.getBody());
    }
}
