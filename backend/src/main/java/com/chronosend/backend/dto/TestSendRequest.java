package com.chronosend.backend.dto;

import jakarta.validation.constraints.NotBlank;

public record TestSendRequest(
        @NotBlank(message = "El destinatario es obligatorio (chat_id en Telegram o +34... en WhatsApp)")
        String recipient,

        String message,

        // Opcional para WhatsApp (Twilio): ej. HXb5b62575e6e4ff6129ad7c8efe1f983e
        String contentSid,

        // Opcional para WhatsApp (Twilio): ej. {"1":"29/12","2":"10:00"}
        String contentVariables
) {}