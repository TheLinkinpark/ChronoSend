package com.chronosend.backend.dto;

import com.chronosend.backend.enums.Platform;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateChannelRequest(
        @NotNull(message = "La plataforma es obligatoria")
        Platform platform,

        @NotBlank(message = "El nombre del canal es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
        String name,

        @NotBlank(message = "El token de API es obligatorio")
        String apiToken,

        // Obligatorio para WHATSAPP (número de Twilio)
        // Opcional para TELEGRAM (se autodescubre vía getMe)
        String accountIdentifier
) {}