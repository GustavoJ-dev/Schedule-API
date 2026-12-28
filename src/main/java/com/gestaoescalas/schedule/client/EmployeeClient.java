package com.gestaoescalas.schedule.client;

import com.gestaoescalas.schedule.dto.EmployeeStatusResponseDTO;
import com.gestaoescalas.schedule.service.ServiceTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Client responsável pela comunicação HTTP com o auth-service
 * para consultar o status dos colaboradores.
 */
@Component
@RequiredArgsConstructor
public class EmployeeClient {

    private final RestClient authServiceRestClient;
    private final ServiceTokenProvider tokenProvider;


    /**
     * Consulta se um colaborador existe e está ativo no serviço de autenticação.
     *
     * @param employeeId identificador do colaborador.
     * @return true se o colaborador estiver ativo; caso contrário, false.
     */
    public boolean isEmployeeActive(Long employeeId){

        String accessToken = tokenProvider.getAccessToken();

        EmployeeStatusResponseDTO responseDTO = authServiceRestClient
                .get()
                .uri("/auth-service/v1/internal/employees/{employeeId}/status", employeeId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .retrieve()
                .body(EmployeeStatusResponseDTO.class);

        return responseDTO != null && responseDTO.active();
    }
}
