package com.chronosend.backend.gateway;

import com.chronosend.backend.enums.Platform;
import com.chronosend.backend.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class MessagingGatewayFactory {

    private final Map<Platform, MessagingGateway> gateways;

    public MessagingGatewayFactory(List<MessagingGateway> gatewayList) {
        this.gateways = gatewayList.stream()
                .collect(Collectors.toMap(MessagingGateway::getPlatform, Function.identity()));
    }

    public MessagingGateway getGateway(Platform platform) {
        MessagingGateway gateway = gateways.get(platform);
        if (gateway == null) {
            throw new BadRequestException("Plataforma no habilitada actualmente: " + platform);
        }
        return gateway;
    }
}