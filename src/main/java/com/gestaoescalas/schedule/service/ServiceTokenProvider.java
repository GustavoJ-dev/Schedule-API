package com.gestaoescalas.schedule.service;

import com.gestaoescalas.schedule.client.ServiceAuthenticationClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * Gerencia o token JWT utilizado na comunicação entre o schedule-service
 * e o auth-service.
 *
 * Mantém o token em memória para reutilizá-lo enquanto estiver válido,
 * realizando uma nova solicitação quando não houver token armazenado
 * ou quando estiver próximo do vencimento.
 */
@Service
@RequiredArgsConstructor
public class ServiceTokenProvider {

    /**
     * Tempo de validade do token JWT emitido pelo serviço de autenticação.
     */
    public static final Duration TOKEN_VALIDITY = Duration.ofSeconds(300);

    /**
     * Antecedência utilizada para renovar o token antes do vencimento.
     */
    public static final Duration REFRESH_MARGIN = Duration.ofSeconds(30);

    private final ServiceAuthenticationClient authenticationClient;

    private String accessToken;

    private final Clock clock;

    private Instant refreshAt = Instant.MIN;

    /**
     * Retorna o token JWT armazenado ou solicita um novo ao serviço
     * de autenticação quando necessário.
     *
     * A renovação ocorre 30 segundos antes do tempo de validade
     * do token, evitando sua utilização próxima do vencimento.
     *
     * O método é sincronizado para evitar solicitações simultâneas
     * de tokens quando múltiplas threads acessam o provider.
     *
     * @return token JWT utilizado na autenticação entre serviços.
     */
    public synchronized String getAccessToken(){

        if (accessToken == null || !Instant.now(clock).isBefore(refreshAt)){

            accessToken = authenticationClient.requestAccessToken();

            refreshAt = Instant.now(clock)
                    .plus(TOKEN_VALIDITY)
                    .minus(REFRESH_MARGIN);
        }

        return accessToken;
    }
}
