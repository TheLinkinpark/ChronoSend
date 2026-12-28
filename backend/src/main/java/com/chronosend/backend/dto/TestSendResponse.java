package com.chronosend.backend.dto;

import com.chronosend.backend.enums.Platform;

import java.time.LocalDateTime;

public record TestSendResponse(
        Long channelId,
        Platform platform,
        String recipient,
        String externalMessageId,
        LocalDateTime sentAt
) {}