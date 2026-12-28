// UpdateChannelRequest.java (reemplazar)
package com.chronosend.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateChannelRequest(
        @NotBlank(message = "El nombre del canal es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
        String name,

        String apiToken,

        String accountIdentifier
) {}