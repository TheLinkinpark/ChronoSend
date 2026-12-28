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
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Component
public class TwilioWhatsAppGateway implements MessagingGateway {

    private final RestClient twilioRestClient;

    public TwilioWhatsAppGateway(@Qualifier("twilioRestClient") RestClient twilioRestClient) {
        this.twilioRestClient = twilioRestClient;
    }

    @Override
    public Platform getPlatform() {
        return Platform.WHATSAPP;
    }

    @Override
    public BotConnectionInfo verifyConnection(String plainApiToken) {
        TwilioCredentials creds;
        try {
            creds = parseCredentials(plainApiToken);
        } catch (IllegalArgumentException ex) {
            return BotConnectionInfo.failed(ex.getMessage());
        }

        try {
            TwilioAccountResponse response = twilioRestClient.get()
                    .uri("/2010-04-01/Accounts/{accountSid}.json", creds.accountSid())
                    .headers(headers -> headers.setBasicAuth(creds.accountSid(), creds.authToken()))
                    .retrieve()
                    .body(TwilioAccountResponse.class);

            if (response == null || response.sid() == null) {
                return BotConnectionInfo.failed("Respuesta inválida de Twilio API");
            }

            if (!"active".equalsIgnoreCase(response.status())) {
                return BotConnectionInfo.failed("La cuenta de Twilio no está activa (estado: " + response.status() + ")");
            }

            return BotConnectionInfo.ok(response.sid(), response.friendlyName());
        } catch (RestClientResponseException ex) {
            log.warn("Error verificando cuenta Twilio (HTTP {}): {}", ex.getStatusCode(), ex.getResponseBodyAsString());
            return BotConnectionInfo.failed("Credenciales de Twilio inválidas (HTTP " + ex.getStatusCode().value() + ")");
        } catch (RestClientException ex) {
            log.error("Error de red conectando con Twilio API", ex);
            return BotConnectionInfo.failed("No se pudo conectar con Twilio API");
        }
    }

    @Override
    public String sendMessage(Channel channel, String plainApiToken, Contact contact, Template template, String renderedContent) {
        if (channel.getAccountIdentifier() == null || channel.getAccountIdentifier().isBlank()) {
            throw new MessagingGatewayException("El canal WhatsApp no tiene número From (accountIdentifier) configurado");
        }
        if (contact.getPhoneNumber() == null || contact.getPhoneNumber().isBlank()) {
            throw new MessagingGatewayException("El contacto " + contact.getId() + " no tiene número de teléfono");
        }

        TwilioCredentials creds;
        try {
            creds = parseCredentials(plainApiToken);
        } catch (IllegalArgumentException ex) {
            throw new MessagingGatewayException(ex.getMessage(), ex);
        }

        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
        formData.add("From", normalizeWhatsAppAddress(channel.getAccountIdentifier()));
        formData.add("To", normalizeWhatsAppAddress(contact.getPhoneNumber()));

        if (template != null && template.getExternalTemplateName() != null && !template.getExternalTemplateName().isBlank()) {
            formData.add("ContentSid", template.getExternalTemplateName().trim());
            if (renderedContent != null && !renderedContent.isBlank()) {
                formData.add("ContentVariables", renderedContent.trim());
            }
        } else {
            if (renderedContent == null || renderedContent.isBlank()) {
                throw new MessagingGatewayException("El mensaje no puede estar vacío si no se usa ContentSid");
            }
            formData.add("Body", renderedContent);
        }

        try {
            TwilioMessageResponse response = twilioRestClient.post()
                    .uri("/2010-04-01/Accounts/{accountSid}/Messages.json", creds.accountSid())
                    .headers(headers -> headers.setBasicAuth(creds.accountSid(), creds.authToken()))
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(formData)
                    .retrieve()
                    .body(TwilioMessageResponse.class);

            if (response == null || response.sid() == null) {
                throw new MessagingGatewayException("Twilio rechazó el envío del mensaje");
            }

            return response.sid();
        } catch (RestClientResponseException ex) {
            log.warn("Fallo enviando WhatsApp vía Twilio a {} (HTTP {}): {}",
                    contact.getPhoneNumber(), ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new MessagingGatewayException(
                    "Twilio HTTP " + ex.getStatusCode().value() + ": " + ex.getResponseBodyAsString(), ex);
        } catch (RestClientException ex) {
            log.error("Error de red enviando mensaje a Twilio", ex);
            throw new MessagingGatewayException("Error de conexión con Twilio API", ex);
        }
    }

    public static String normalizeWhatsAppAddress(String raw) {
        String cleaned = raw.trim().replaceAll("\\s+", "");
        if (cleaned.toLowerCase().startsWith("whatsapp:")) {
            cleaned = cleaned.substring(9);
        }
        if (!cleaned.startsWith("+")) {
            cleaned = "+" + cleaned;
        }
        return "whatsapp:" + cleaned;
    }

    private TwilioCredentials parseCredentials(String plainApiToken) {
        if (plainApiToken == null || !plainApiToken.contains(":")) {
            throw new IllegalArgumentException("Formato de apiToken inválido para Twilio. Usa: ACCOUNT_SID:AUTH_TOKEN");
        }
        String[] parts = plainApiToken.split(":", 2);
        String accountSid = parts[0].trim();
        String authToken = parts[1].trim();
        if (!accountSid.startsWith("AC") || authToken.isBlank()) {
            throw new IllegalArgumentException("Credenciales Twilio inválidas: ACCOUNT_SID debe empezar por 'AC' y AUTH_TOKEN no puede estar vacío");
        }
        return new TwilioCredentials(accountSid, authToken);
    }

    private record TwilioCredentials(String accountSid, String authToken) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TwilioAccountResponse(
            String sid,
            @JsonProperty("friendly_name") String friendlyName,
            String status
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TwilioMessageResponse(String sid, String status) {}
}