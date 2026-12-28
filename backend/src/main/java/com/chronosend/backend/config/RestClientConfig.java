package com.chronosend.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class RestClientConfig {

    @Bean
    public RestClient telegramRestClient() {
        return RestClient.builder()
                .baseUrl("https://api.telegram.org")
                .requestFactory(buildRequestFactory())
                .build();
    }

    @Bean
    public RestClient twilioRestClient() {
        return RestClient.builder()
                .baseUrl("https://api.twilio.com")
                .requestFactory(buildRequestFactory())
                .build();
    }

    private SimpleClientHttpRequestFactory buildRequestFactory() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));
        return factory;
    }
}