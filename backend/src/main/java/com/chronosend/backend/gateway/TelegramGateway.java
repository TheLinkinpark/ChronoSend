package com.chronosend.backend.gateway;

import com.chronosend.backend.entity.Channel;
import com.chronosend.backend.entity.Contact;
import com.chronosend.backend.entity.Template;
import com.chronosend.backend.enums.Platform;
import com.chronosend.backend.exception.MessagingGatewayException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class TelegramGateway implements MessagingGateway {

    private final RestClient telegramRestClient;

    public TelegramGateway(@Qualifier("telegramRestClient") RestClient telegramRestClient) {
        this.telegramRestClient = telegramRestClient;
    }

    @Override
    public Platform getPlatform() {
        return Platform.TELEGRAM;
    }

    @Override
    public BotConnectionInfo verifyConnection(String plainApiToken) {
        try {
            TelegramMeResponse response = telegramRestClient.get()
                    .uri("/bot{token}/getMe", plainApiToken)
                    .retrieve()
                    .body(TelegramMeResponse.class);

            if (response == null || !response.ok() || response.result() == null) {
                return BotConnectionInfo.failed("Respuesta inválida de Telegram Bot API");
            }

            String username = response.result().username();
            String firstName = response.result().firstName();
            String identifier = (username != null && !username.isBlank())
                    ? username
                    : String.valueOf(response.result().id());

            return BotConnectionInfo.ok(identifier, firstName);
        } catch (RestClientResponseException ex) {
            log.warn("Error verificando bot de Telegram (HTTP {}): {}", ex.getStatusCode(), ex.getResponseBodyAsString());
            return BotConnectionInfo.failed("Token de Telegram inválido o revocado (HTTP " + ex.getStatusCode().value() + ")");
        } catch (RestClientException ex) {
            log.error("Error de red conectando con Telegram Bot API", ex);
            return BotConnectionInfo.failed("No se pudo conectar con Telegram Bot API");
        }
    }

    @Override
    public String sendMessage(Channel channel, String plainApiToken, Contact contact, Template template, String renderedContent) {
        if (contact.getTelegramChatId() == null || contact.getTelegramChatId().isBlank()) {
            throw new MessagingGatewayException("El contacto " + contact.getId() + " no tiene telegram_chat_id");
        }

        Map<String, Object> payload = Map.of(
                "chat_id", contact.getTelegramChatId(),
                "text", renderedContent
        );

        try {
            TelegramSendMessageResponse response = telegramRestClient.post()
                    .uri("/bot{token}/sendMessage", plainApiToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(TelegramSendMessageResponse.class);

            if (response == null || !response.ok() || response.result() == null) {
                throw new MessagingGatewayException("Telegram rechazó el envío del mensaje");
            }

            return String.valueOf(response.result().messageId());
        } catch (RestClientResponseException ex) {
            log.warn("Fallo enviando mensaje a chat_id={} (HTTP {}): {}",
                    contact.getTelegramChatId(), ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new MessagingGatewayException(
                    "Telegram HTTP " + ex.getStatusCode().value() + ": " + ex.getResponseBodyAsString(), ex);
        } catch (RestClientException ex) {
            log.error("Error de red enviando mensaje a Telegram", ex);
            throw new MessagingGatewayException("Error de conexión con Telegram Bot API", ex);
        }
    }

    public List<TelegramChatPreview> fetchRecentChats(String plainApiToken) {
        try {
            TelegramUpdatesResponse response = telegramRestClient.get()
                    .uri("/bot{token}/getUpdates", plainApiToken)
                    .retrieve()
                    .body(TelegramUpdatesResponse.class);

            if (response == null || !response.ok() || response.result() == null) {
                return List.of();
            }

            Map<String, TelegramChatPreview> chatsById = new LinkedHashMap<>();
            for (TelegramUpdate update : response.result()) {
                if (update.message() == null || update.message().chat() == null) {
                    continue;
                }
                TelegramChat chat = update.message().chat();
                String chatId = String.valueOf(chat.id());
                chatsById.put(chatId, new TelegramChatPreview(
                        chatId,
                        chat.username(),
                        chat.firstName(),
                        update.message().text()
                ));
            }
            return new ArrayList<>(chatsById.values());
        } catch (RestClientResponseException ex) {
            log.warn("Error leyendo updates de Telegram (HTTP {}): {}", ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new MessagingGatewayException(
                    "Telegram HTTP " + ex.getStatusCode().value() + ": " + ex.getResponseBodyAsString(), ex);
        } catch (RestClientException ex) {
            log.error("Error de red leyendo updates de Telegram", ex);
            throw new MessagingGatewayException("Error de conexión con Telegram Bot API", ex);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TelegramMeResponse(boolean ok, TelegramBotUser result) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TelegramBotUser(
            Long id,
            @JsonProperty("first_name") String firstName,
            String username
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TelegramSendMessageResponse(boolean ok, TelegramSentMessage result) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TelegramSentMessage(@JsonProperty("message_id") Long messageId) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TelegramUpdatesResponse(boolean ok, List<TelegramUpdate> result) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TelegramUpdate(TelegramMessage message) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TelegramMessage(TelegramChat chat, String text) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TelegramChat(
            Long id,
            @JsonProperty("first_name") String firstName,
            String username
    ) {}
}