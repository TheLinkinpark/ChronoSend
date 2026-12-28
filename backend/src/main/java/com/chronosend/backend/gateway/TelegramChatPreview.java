package com.chronosend.backend.gateway;

public record TelegramChatPreview(
        String chatId,
        String username,
        String firstName,
        String lastMessage
) {}