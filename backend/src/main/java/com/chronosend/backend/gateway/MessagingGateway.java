package com.chronosend.backend.gateway;

import com.chronosend.backend.entity.Channel;
import com.chronosend.backend.entity.Contact;
import com.chronosend.backend.entity.Template;
import com.chronosend.backend.enums.Platform;

public interface MessagingGateway {

    Platform getPlatform();

    BotConnectionInfo verifyConnection(String plainApiToken);

    String sendMessage(Channel channel, String plainApiToken, Contact contact, Template template, String renderedContent);
}