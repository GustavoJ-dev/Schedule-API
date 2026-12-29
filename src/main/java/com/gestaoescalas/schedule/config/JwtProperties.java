package com.gestaoescalas.schedule.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Centraliza as propriedades necessárias para validar os tokens JWT
 * emitidos pelo serviço de autenticação.
 *
 * @param publicKeyPath caminho do arquivo contendo a chave pública RSA.
 * @param issuer identificação do emissor dos tokens JWT.
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(

        String publicKeyPath,
        String issuer
) {
}
