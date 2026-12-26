package com.chronosend.backend.service;

import com.chronosend.backend.dto.UpdateUserRequest;
import com.chronosend.backend.dto.UserResponse;
import com.chronosend.backend.entity.User;
import com.chronosend.backend.enums.Role;
import com.chronosend.backend.exception.ResourceNotFoundException;
import com.chronosend.backend.repository.UserRepository;
import com.chronosend.backend.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(UserResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long targetId, CustomUserDetails currentUser) {
        validateOwnershipOrAdmin(targetId, currentUser);
        return UserResponse.fromEntity(findUserOrThrow(targetId));
    }

    @Transactional
    public UserResponse updateUser(Long targetId, UpdateUserRequest request, CustomUserDetails currentUser) {
        validateOwnershipOrAdmin(targetId, currentUser);
        User user = findUserOrThrow(targetId);

        if (request.name() != null && !request.name().isBlank()) {
            user.setName(request.name().trim());
        }
        if (request.timezone() != null && !request.timezone().isBlank()) {
            user.setTimezone(request.timezone().trim());
        }
        if (request.password() != null && !request.password().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }

        return UserResponse.fromEntity(userRepository.save(user));
    }

    @Transactional
    public void deactivateUser(Long targetId, CustomUserDetails currentUser) {
        validateOwnershipOrAdmin(targetId, currentUser);
        User user = findUserOrThrow(targetId);
        user.setActive(false);
        userRepository.save(user);
    }

    private User findUserOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + id));
    }

    private void validateOwnershipOrAdmin(Long targetId, CustomUserDetails currentUser) {
        boolean isOwner = currentUser.getId().equals(targetId);
        boolean isAdmin = currentUser.getRole() == Role.ADMIN;

        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("Solo puedes operar sobre tu propia cuenta");
        }
    }
}