package com.chronosend.backend.dto;

import com.chronosend.backend.entity.User;
import com.chronosend.backend.enums.Role;

import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String name,
        String email,
        Role role,
        String timezone,
        boolean active,
        LocalDateTime createdAt
) {
    public static UserResponse fromEntity(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getTimezone(),
                user.isActive(),
                user.getCreatedAt()
        );
    }
}