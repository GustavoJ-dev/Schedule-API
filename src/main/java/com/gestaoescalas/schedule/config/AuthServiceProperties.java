package com.gestaoescalas.schedule.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.services.auth")
public record AuthServiceProperties(

        String baseUrl,
        String clientId,
        String clientSecret
) {
}
