package com.ticketsystem.service;

import com.ticketsystem.dto.AuthResponse;
import com.ticketsystem.dto.LoginRequest;
import com.ticketsystem.dto.RegisterRequest;
import com.ticketsystem.entity.Role;
import com.ticketsystem.entity.User;
import com.ticketsystem.exception.EmailAlreadyExistsException;
import com.ticketsystem.repository.UserRepository;
import com.ticketsystem.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for AuthService using JUnit 5 and Mockito (no database or Spring context needed).
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_success_hashesPasswordAssignsUserRoleAndReturnsToken() {
        // Arrange
        RegisterRequest request = new RegisterRequest("Aarav", "Aarav@Example.com", "secret123");
        User savedUser = User.builder()
                .id(1L)
                .name("Aarav")
                .email("aarav@example.com")
                .password("hashed-password")
                .role(Role.USER)
                .build();

        when(userRepository.existsByEmail("aarav@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("hashed-password");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(jwtUtil.generateToken("aarav@example.com", Role.USER)).thenReturn("jwt-token");

        // Act
        AuthResponse response = authService.register(request);

        // Assert: check saved entity fields
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertEquals("aarav@example.com", userCaptor.getValue().getEmail());
        assertEquals("hashed-password", userCaptor.getValue().getPassword());
        assertEquals(Role.USER, userCaptor.getValue().getRole());

        // Assert: check returned DTO
        assertEquals("jwt-token", response.getToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(Role.USER, response.getRole());
    }

    @Test
    void register_duplicateEmail_throwsEmailAlreadyExistsException() {
        // Arrange
        RegisterRequest request = new RegisterRequest("Aarav", "aarav@example.com", "secret123");
        when(userRepository.existsByEmail("aarav@example.com")).thenReturn(true);

        // Act & Assert
        assertThrows(EmailAlreadyExistsException.class, () -> authService.register(request));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void login_validCredentials_returnsTokenAndUserInfo() {
        // Arrange
        LoginRequest request = new LoginRequest("aarav@example.com", "secret123");
        User existingUser = User.builder()
                .id(1L)
                .name("Aarav")
                .email("aarav@example.com")
                .password("hashed-password")
                .role(Role.USER)
                .build();

        when(userRepository.findByEmail("aarav@example.com")).thenReturn(Optional.of(existingUser));
        when(jwtUtil.generateToken("aarav@example.com", Role.USER)).thenReturn("login-jwt");

        // Act
        AuthResponse response = authService.login(request);

        // Assert
        verify(authenticationManager).authenticate(
                new UsernamePasswordAuthenticationToken("aarav@example.com", "secret123")
        );
        assertEquals("login-jwt", response.getToken());
        assertEquals("aarav@example.com", response.getEmail());
    }
}
