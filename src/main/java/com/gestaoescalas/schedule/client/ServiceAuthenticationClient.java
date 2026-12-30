package com.gestaoescalas.schedule.client;

import com.gestaoescalas.schedule.config.AuthServiceProperties;
import com.gestaoescalas.schedule.dto.ServiceTokenRequestDTO;
import com.gestaoescalas.schedule.dto.ServiceTokenResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;


/**
 * Cliente responsável pela comunicação com o serviço de autenticação
 * para obtenção de tokens JWT por meio de autenticação
 * Machine-to-Machine (M2M).
 */
@Component
@RequiredArgsConstructor
public class ServiceAuthenticationClient {

    private final RestClient authServiceRestClient;
    private final AuthServiceProperties authServiceProperties;

    /**
     * Solicita um token JWT ao serviço de autenticação,
     * utilizando as credenciais M2M configuradas nas propriedades.
     *
     * @return token JWT emitido pelo serviço de autenticação
     * @throws IllegalStateException caso a resposta não contenha um token válido
     */

    public String requestAccessToken(){

        ServiceTokenRequestDTO request = new ServiceTokenRequestDTO(

                authServiceProperties.clientId(),
                authServiceProperties.clientSecret()
        );

        ServiceTokenResponseDTO response = authServiceRestClient
                .post()
                .uri("/auth-service/v1/internal/token")
                .body(request)
                .retrieve()
                .body(ServiceTokenResponseDTO.class);

        if (response == null || response.accessToken() == null || response.accessToken().isBlank()){

            throw new IllegalStateException("O serviço de autenticação retornou uma resposta sem token de acesso.");
        }

        return response.accessToken();
    }
}
