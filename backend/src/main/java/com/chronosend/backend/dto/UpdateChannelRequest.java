// dto/channel/UpdateChannelRequest.java
package com.chronosend.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateChannelRequest(
        @NotBlank(message = "El nombre del canal es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
        String name,

        // Opcional: solo se revalida y actualiza si viene informado
        String apiToken
) {}