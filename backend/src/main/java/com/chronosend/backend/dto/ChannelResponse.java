// dto/channel/ChannelResponse.java
package com.chronosend.backend.dto;

import com.chronosend.backend.entity.Channel;
import com.chronosend.backend.enums.ChannelStatus;
import com.chronosend.backend.enums.Platform;

import java.time.LocalDateTime;

public record ChannelResponse(
        Long id,
        Platform platform,
        String name,
        String accountIdentifier,
        ChannelStatus status,
        String subscriptionLink,
        LocalDateTime createdAt
) {
    public static ChannelResponse from(Channel channel) {
        String link = null;
        if (channel.getPlatform() == Platform.TELEGRAM && channel.getAccountIdentifier() != null) {
            link = "https://t.me/" + channel.getAccountIdentifier() + "?start=ch_" + channel.getId();
        }
        return new ChannelResponse(
                channel.getId(),
                channel.getPlatform(),
                channel.getName(),
                channel.getAccountIdentifier(),
                channel.getStatus(),
                link,
                channel.getCreatedAt()
        );
    }
}