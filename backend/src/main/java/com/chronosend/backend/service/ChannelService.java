package com.chronosend.backend.service;

import com.chronosend.backend.dto.ChannelResponse;
import com.chronosend.backend.dto.CreateChannelRequest;
import com.chronosend.backend.dto.UpdateChannelRequest;
import com.chronosend.backend.entity.Channel;
import com.chronosend.backend.entity.User;
import com.chronosend.backend.enums.ChannelStatus;
import com.chronosend.backend.exception.BadRequestException;
import com.chronosend.backend.exception.DuplicateResourceException;
import com.chronosend.backend.exception.ResourceNotFoundException;
import com.chronosend.backend.gateway.BotConnectionInfo;
import com.chronosend.backend.gateway.MessagingGateway;
import com.chronosend.backend.gateway.MessagingGatewayFactory;
import com.chronosend.backend.repository.ChannelRepository;
import com.chronosend.backend.repository.UserRepository;
import com.chronosend.backend.security.TokenEncryptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ChannelService {

    private final ChannelRepository channelRepository;
    private final UserRepository userRepository;
    private final TokenEncryptionService tokenEncryptionService;
    private final MessagingGatewayFactory gatewayFactory;

    @Transactional
    public ChannelResponse createChannel(Long userId, CreateChannelRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));

        MessagingGateway gateway = gatewayFactory.getGateway(request.platform());
        BotConnectionInfo connectionInfo = gateway.verifyConnection(request.apiToken().trim());

        if (!connectionInfo.valid()) {
            throw new BadRequestException("No se pudo verificar el canal: " + connectionInfo.errorMessage());
        }

        if (channelRepository.existsByUserIdAndPlatformAndAccountIdentifier(
                userId, request.platform(), connectionInfo.accountIdentifier())) {
            throw new DuplicateResourceException("Este bot/canal ya está registrado en tu cuenta");
        }

        Channel channel = Channel.builder()
                .user(user)
                .platform(request.platform())
                .name(request.name().trim())
                .accountIdentifier(connectionInfo.accountIdentifier())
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

        if (request.apiToken() != null && !request.apiToken().isBlank()) {
            MessagingGateway gateway = gatewayFactory.getGateway(channel.getPlatform());
            BotConnectionInfo connectionInfo = gateway.verifyConnection(request.apiToken().trim());

            if (!connectionInfo.valid()) {
                throw new BadRequestException("El nuevo token no es válido: " + connectionInfo.errorMessage());
            }

            channel.setAccountIdentifier(connectionInfo.accountIdentifier());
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
            channel.setAccountIdentifier(connectionInfo.accountIdentifier());
            channel.setStatus(ChannelStatus.ACTIVE);
        } else {
            channel.setStatus(ChannelStatus.ERROR);
        }

        return ChannelResponse.from(channelRepository.save(channel));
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