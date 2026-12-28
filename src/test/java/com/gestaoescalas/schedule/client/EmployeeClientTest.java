package com.gestaoescalas.schedule.client;

import com.gestaoescalas.schedule.service.ServiceTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

@ExtendWith(MockitoExtension.class)
class EmployeeClientTest {

    @Mock
    private ServiceTokenProvider tokenProvider;

    private EmployeeClient employeeClient;
    private MockRestServiceServer mockServer;

    private static final String ACCESS_TOKEN = "jwt-test-token";

    @BeforeEach
    void setUp() {

        RestClient.Builder builder = RestClient
                .builder()
                .baseUrl("http://localhost:8081");

        mockServer = MockRestServiceServer
                .bindTo(builder)
                .build();

        employeeClient = new EmployeeClient(
                builder.build(),
                tokenProvider
        );

        when(tokenProvider.getAccessToken())
                .thenReturn(ACCESS_TOKEN);
    }

    @Test
    void shouldReturnTrueWhenEmployeeIsActive() {

        mockServer.expect(
                        requestTo(
                                "http://localhost:8081/auth-service/v1/internal/employees/1/status")
                )
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + ACCESS_TOKEN
                ))
                .andRespond(withSuccess(
                        """
                        {"active": true}
                        """,
                        MediaType.APPLICATION_JSON
                ));

        boolean result = employeeClient.isEmployeeActive(1L);

        assertTrue(result);

        verify(tokenProvider, times(1)).getAccessToken();
        mockServer.verify();
    }

    @Test
    void shouldReturnFalseWhenEmployeeIsNotActive() {

        mockServer.expect(
                        requestTo(
                                "http://localhost:8081/auth-service/v1/internal/employees/2/status")
                )
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + ACCESS_TOKEN
                ))
                .andRespond(withSuccess(
                        """
                        {"active": false}
                        """,
                        MediaType.APPLICATION_JSON
                ));

        boolean result = employeeClient.isEmployeeActive(2L);

        assertFalse(result);

        verify(tokenProvider, times(1)).getAccessToken();
        mockServer.verify();
    }

    @Test
    void shouldReturnFalseWhenResponseBodyIsNull() {

        mockServer.expect(
                        requestTo(
                                "http://localhost:8081/auth-service/v1/internal/employees/3/status")
                )
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + ACCESS_TOKEN
                ))
                .andRespond(withSuccess());

        boolean result = employeeClient.isEmployeeActive(3L);

        assertFalse(result);

        verify(tokenProvider, times(1)).getAccessToken();
        mockServer.verify();
    }

    @Test
    void shouldThrowExceptionWhenAuthServiceReturnsServerError() {

        mockServer.expect(
                        requestTo(
                                "http://localhost:8081/auth-service/v1/internal/employees/4/status")
                )
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + ACCESS_TOKEN
                ))
                .andRespond(withServerError());

        assertThrows(
                RestClientException.class,
                () -> employeeClient.isEmployeeActive(4L)
        );

        verify(tokenProvider, times(1)).getAccessToken();
        mockServer.verify();
    }
}