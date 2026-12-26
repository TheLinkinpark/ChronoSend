package com.chronosend.backend.dto;

import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
        @Size(min = 2, max = 100, message = "El nombre debe tener entre 2 y 100 caracteres")
        String name,

        @Size(max = 50, message = "La zona horaria no puede superar los 50 caracteres")
        String timezone,

        @Size(min = 8, max = 72, message = "La contraseña debe tener al menos 8 caracteres")
        String password
) {}