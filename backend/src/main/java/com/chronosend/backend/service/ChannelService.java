package com.chronosend.backend.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.chronosend.backend.dto.ChannelResponse;
import com.chronosend.backend.dto.CreateChannelRequest;
import com.chronosend.backend.dto.TestSendRequest;
import com.chronosend.backend.dto.TestSendResponse;
import com.chronosend.backend.dto.UpdateChannelRequest;
import com.chronosend.backend.entity.Channel;
import com.chronosend.backend.entity.Contact;
import com.chronosend.backend.entity.Template;
import com.chronosend.backend.entity.User;
import com.chronosend.backend.enums.ChannelStatus;
import com.chronosend.backend.enums.Platform;
import com.chronosend.backend.exception.BadRequestException;
import com.chronosend.backend.exception.DuplicateResourceException;
import com.chronosend.backend.exception.ResourceNotFoundException;
import com.chronosend.backend.gateway.BotConnectionInfo;
import com.chronosend.backend.gateway.MessagingGateway;
import com.chronosend.backend.gateway.MessagingGatewayFactory;
import com.chronosend.backend.gateway.TelegramChatPreview;
import com.chronosend.backend.gateway.TelegramGateway;
import com.chronosend.backend.gateway.TwilioWhatsAppGateway;
import com.chronosend.backend.repository.ChannelRepository;
import com.chronosend.backend.repository.UserRepository;
import com.chronosend.backend.security.TokenEncryptionService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ChannelService {

    private final ChannelRepository channelRepository;
    private final UserRepository userRepository;
    private final TokenEncryptionService tokenEncryptionService;
    private final MessagingGatewayFactory gatewayFactory;
    private final TelegramGateway telegramGateway;

    @Transactional
    public ChannelResponse createChannel(Long userId, CreateChannelRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));

        if (request.platform() == Platform.WHATSAPP &&
                (request.accountIdentifier() == null || request.accountIdentifier().isBlank())) {
            throw new BadRequestException(
                    "Para WHATSAPP (Twilio) debes enviar accountIdentifier con el número From (ej. whatsapp:+14155238886)");
        }

        MessagingGateway gateway = gatewayFactory.getGateway(request.platform());
        BotConnectionInfo connectionInfo = gateway.verifyConnection(request.apiToken().trim());

        if (!connectionInfo.valid()) {
            throw new BadRequestException("No se pudo verificar el canal: " + connectionInfo.errorMessage());
        }

        String accountIdentifier = (request.platform() == Platform.WHATSAPP)
                ? TwilioWhatsAppGateway.normalizeWhatsAppAddress(request.accountIdentifier())
                : connectionInfo.accountIdentifier();

        if (channelRepository.existsByUserIdAndPlatformAndAccountIdentifier(
                userId, request.platform(), accountIdentifier)) {
            throw new DuplicateResourceException("Este bot/canal ya está registrado en tu cuenta");
        }

        Channel channel = Channel.builder()
                .user(user)
                .platform(request.platform())
                .name(request.name().trim())
                .accountIdentifier(accountIdentifier)
                .apiTokenEncrypted(tokenEncryptionService.encrypt(request.apiToken().trim()))
                .status(ChannelStatus.ACTIVE)
                .build();

        return ChannelResponse.from(channelRepository.save(channel));
    }

    @Transactional(readOnly = true)
    public List<ChannelResponse> listChannels(Long userId) {
        return channelRepository.findByUserId(userId).stream()
                .map(ChannelResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ChannelResponse getChannel(Long userId, Long channelId) {
        return ChannelResponse.from(findOwnedChannel(userId, channelId));
    }

    @Transactional
    public ChannelResponse updateChannel(Long userId, Long channelId, UpdateChannelRequest request) {
        Channel channel = findOwnedChannel(userId, channelId);
        channel.setName(request.name().trim());

        if (channel.getPlatform() == Platform.WHATSAPP &&
                request.accountIdentifier() != null && !request.accountIdentifier().isBlank()) {
            channel.setAccountIdentifier(TwilioWhatsAppGateway.normalizeWhatsAppAddress(request.accountIdentifier()));
        }

        if (request.apiToken() != null && !request.apiToken().isBlank()) {
            MessagingGateway gateway = gatewayFactory.getGateway(channel.getPlatform());
            BotConnectionInfo connectionInfo = gateway.verifyConnection(request.apiToken().trim());

            if (!connectionInfo.valid()) {
                throw new BadRequestException("El nuevo token no es válido: " + connectionInfo.errorMessage());
            }

            if (channel.getPlatform() == Platform.TELEGRAM) {
                channel.setAccountIdentifier(connectionInfo.accountIdentifier());
            }
            channel.setApiTokenEncrypted(tokenEncryptionService.encrypt(request.apiToken().trim()));
            channel.setStatus(ChannelStatus.ACTIVE);
        }

        return ChannelResponse.from(channelRepository.save(channel));
    }

    @Transactional
    public ChannelResponse verifyChannel(Long userId, Long channelId) {
        Channel channel = findOwnedChannel(userId, channelId);
        MessagingGateway gateway = gatewayFactory.getGateway(channel.getPlatform());

        String plainToken = tokenEncryptionService.decrypt(channel.getApiTokenEncrypted());
        BotConnectionInfo connectionInfo = gateway.verifyConnection(plainToken);

        if (connectionInfo.valid()) {
            if (channel.getPlatform() == Platform.TELEGRAM) {
                channel.setAccountIdentifier(connectionInfo.accountIdentifier());
            }
            channel.setStatus(ChannelStatus.ACTIVE);
        } else {
            channel.setStatus(ChannelStatus.ERROR);
        }

        return ChannelResponse.from(channelRepository.save(channel));
    }

   public TestSendResponse sendTestMessage(Long userId, Long channelId, TestSendRequest request) {
    Channel channel = findOwnedChannel(userId, channelId);
    if (channel.getStatus() != ChannelStatus.ACTIVE) {
        throw new BadRequestException("El canal no está activo (estado actual: " + channel.getStatus() + ")");
    }

    boolean hasContentSid = request.contentSid() != null && !request.contentSid().isBlank();
    boolean hasMessage = request.message() != null && !request.message().isBlank();

    if (channel.getPlatform() == Platform.TELEGRAM && !hasMessage) {
        throw new BadRequestException("Para TELEGRAM el campo 'message' es obligatorio");
    }
    if (!hasContentSid && !hasMessage) {
        throw new BadRequestException("Debes enviar 'message' (texto libre) o 'contentSid' (plantilla de Twilio)");
    }

    MessagingGateway gateway = gatewayFactory.getGateway(channel.getPlatform());
    String plainToken = tokenEncryptionService.decrypt(channel.getApiTokenEncrypted());

    Contact tempContact = Contact.builder()
            .telegramChatId(channel.getPlatform() == Platform.TELEGRAM ? request.recipient().trim() : null)
            .phoneNumber(channel.getPlatform() == Platform.WHATSAPP ? request.recipient().trim() : null)
            .build();

    Template tempTemplate = hasContentSid
            ? Template.builder().externalTemplateName(request.contentSid().trim()).build()
            : null;

    String payloadText = hasContentSid ? request.contentVariables() : request.message();
    String externalMessageId = gateway.sendMessage(channel, plainToken, tempContact, tempTemplate, payloadText);

    return new TestSendResponse(
            channel.getId(),
            channel.getPlatform(),
            request.recipient().trim(),
            externalMessageId,
            LocalDateTime.now()
    );
}

    public List<TelegramChatPreview> getTelegramChats(Long userId, Long channelId) {
        Channel channel = findOwnedChannel(userId, channelId);
        if (channel.getPlatform() != Platform.TELEGRAM) {
            throw new BadRequestException("Este endpoint solo está disponible para canales de TELEGRAM");
        }
        String plainToken = tokenEncryptionService.decrypt(channel.getApiTokenEncrypted());
        return telegramGateway.fetchRecentChats(plainToken);
    }

    @Transactional
    public void deleteChannel(Long userId, Long channelId) {
        Channel channel = findOwnedChannel(userId, channelId);
        channelRepository.delete(channel);
    }

    private Channel findOwnedChannel(Long userId, Long channelId) {
        return channelRepository.findByIdAndUserId(channelId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Canal no encontrado con id: " + channelId));
    }
}