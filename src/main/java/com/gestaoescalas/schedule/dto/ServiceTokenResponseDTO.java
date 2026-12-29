package com.gestaoescalas.schedule.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO responsável por representar a resposta de autenticação
 * recebida do auth-service durante a comunicação entre microsserviços.
 *
 * <p>Transporta o token de acesso emitido pelo serviço de autenticação,
 * utilizado pelo schedule-service nas chamadas aos endpoints internos
 * protegidos do auth-service.</p>
 *
 * @param accessToken token JWT de acesso emitido pelo auth-service.
 */
public record ServiceTokenResponseDTO(

        @JsonProperty("access_token")
        String accessToken
){
}
