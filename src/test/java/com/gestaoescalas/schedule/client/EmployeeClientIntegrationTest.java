
package com.gestaoescalas.schedule.client;

import com.gestaoescalas.schedule.config.AuthServiceProperties;
import com.gestaoescalas.schedule.service.ServiceTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Clock;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class EmployeeClientIntegrationTest {

    private static final String BASE_URL = "http://localhost:8081";
    private static final String CLIENT_ID = "schedule-service";
    private static final String CLIENT_SECRET = "integration-test-secret";
    private static final String ACCESS_TOKEN = "jwt-integration-test";

    private EmployeeClient employeeClient;
    private MockRestServiceServer mockServer;

    @BeforeEach
    void setUp() {

        RestClient.Builder builder = RestClient.builder()
                .baseUrl(BASE_URL);

        mockServer = MockRestServiceServer
                .bindTo(builder)
                .build();

        AuthServiceProperties properties = new AuthServiceProperties(
                BASE_URL,
                CLIENT_ID,
                CLIENT_SECRET
        );

        ServiceAuthenticationClient authenticationClient =
                new ServiceAuthenticationClient(
                        builder.build(),
                        properties
                );

        ServiceTokenProvider tokenProvider = new ServiceTokenProvider(
                authenticationClient,
                Clock.systemUTC()
        );

        employeeClient = new EmployeeClient(
                builder.build(),
                tokenProvider
        );
    }

    @Test
    void shouldAuthenticateAndReturnTrueWhenEmployeeIsActive() {

        // Primeira requisição: solicitar token M2M.
        mockServer.expect(
                        requestTo(BASE_URL + "/auth-service/v1/internal/token")
                )
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json(
                        """
                        {
                            "clientId": "schedule-service",
                            "clientSecret": "integration-test-secret"
                        }
                        """
                ))
                .andRespond(withSuccess(
                        """
                        {
                            "access_token": "jwt-integration-test"
                        }
                        """,
                        MediaType.APPLICATION_JSON
                ));

        // Segunda requisição: consultar status do colaborador.
        mockServer.expect(
                        requestTo(
                                BASE_URL +
                                        "/auth-service/v1/internal/employees/1/status"
                        )
                )
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + ACCESS_TOKEN
                ))
                .andRespond(withSuccess(
                        """
                        {
                            "active": true
                        }
                        """,
                        MediaType.APPLICATION_JSON
                ));

        boolean result = employeeClient.isEmployeeActive(1L);

        assertTrue(result);

        mockServer.verify();
    }
}
