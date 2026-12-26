package com.chronosend.backend.service;

import com.chronosend.backend.dto.AuthResponse;
import com.chronosend.backend.dto.LoginRequest;
import com.chronosend.backend.dto.RegisterRequest;
import com.chronosend.backend.dto.UserResponse;
import com.chronosend.backend.entity.User;
import com.chronosend.backend.enums.Role;
import com.chronosend.backend.exception.DuplicateResourceException;
import com.chronosend.backend.repository.UserRepository;
import com.chronosend.backend.security.CustomUserDetails;
import com.chronosend.backend.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException("Ya existe una cuenta registrada con el email: " + normalizedEmail);
        }

        String timezone = (request.timezone() == null || request.timezone().isBlank())
                ? "Europe/Madrid"
                : request.timezone().trim();

        User user = User.builder()
                .name(request.name().trim())
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(Role.USER)
                .timezone(timezone)
                .active(true)
                .build();

        User savedUser = userRepository.save(user);
        String token = jwtService.generateToken(new CustomUserDetails(savedUser));

        return AuthResponse.of(token, UserResponse.fromEntity(savedUser));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        User user = userRepository.findById(userDetails.getId())
                .orElseThrow(() -> new IllegalStateException("Usuario autenticado no encontrado en base de datos"));

        String token = jwtService.generateToken(userDetails);

        return AuthResponse.of(token, UserResponse.fromEntity(user));
    }
}
