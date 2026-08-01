package com.musicinsights.service;

import com.musicinsights.dto.AuthDtos;
import com.musicinsights.entity.User;
import com.musicinsights.exception.ApiException;
import com.musicinsights.repository.UserRepository;
import com.musicinsights.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @Mock private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_rejectsDuplicateUsername() {
        AuthDtos.RegisterRequest request = new AuthDtos.RegisterRequest();
        request.setUsername("alice");
        request.setEmail("alice@example.com");
        request.setPassword("secret12");

        when(userRepository.existsByUsername("alice")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class, () -> authService.register(request));
        assertEquals(409, ex.getStatus().value());
    }

    @Test
    void register_createsUserAndReturnsToken() {
        AuthDtos.RegisterRequest request = new AuthDtos.RegisterRequest();
        request.setUsername("bob");
        request.setEmail("bob@example.com");
        request.setPassword("secret12");

        when(userRepository.existsByUsername("bob")).thenReturn(false);
        when(userRepository.existsByEmail("bob@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret12")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(42L);
            return u;
        });
        when(jwtService.generateToken("bob", 42L)).thenReturn("jwt-token");

        AuthDtos.AuthResponse response = authService.register(request);

        assertEquals("jwt-token", response.token());
        assertEquals("bob", response.username());
        assertEquals(42L, response.userId());
    }
}
