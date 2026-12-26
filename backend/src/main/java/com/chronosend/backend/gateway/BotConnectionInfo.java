package com.chronosend.backend.gateway;

public record BotConnectionInfo(
        boolean valid,
        String accountIdentifier,
        String displayName,
        String errorMessage
) {
    public static BotConnectionInfo ok(String accountIdentifier, String displayName) {
        return new BotConnectionInfo(true, accountIdentifier, displayName, null);
    }

    public static BotConnectionInfo failed(String errorMessage) {
        return new BotConnectionInfo(false, null, null, errorMessage);
    }
}