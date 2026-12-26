// exception/MessagingGatewayException.java
package com.chronosend.backend.exception;

public class MessagingGatewayException extends RuntimeException {
    public MessagingGatewayException(String message) {
        super(message);
    }

    public MessagingGatewayException(String message, Throwable cause) {
        super(message, cause);
    }
}