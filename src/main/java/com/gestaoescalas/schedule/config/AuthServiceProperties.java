package com.gestaoescalas.schedule.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Centraliza as propriedades de configuração utilizadas na comunicação
 * entre o schedule-service e o auth-service.
 *
 * @param baseUrl URL base do serviço de autenticação.
 * @param clientId identificador do cliente utilizado na autenticação M2M.
 * @param clientSecret segredo utilizado na autenticação entre os serviços.
 */
@ConfigurationProperties(prefix = "app.services.auth")
public record AuthServiceProperties(

        String baseUrl,
        String clientId,
        String clientSecret
) {
}
