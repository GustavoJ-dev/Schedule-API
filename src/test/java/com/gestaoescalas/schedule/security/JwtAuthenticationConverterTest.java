package com.gestaoescalas.schedule.security;

import com.gestaoescalas.schedule.config.AuthServiceProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtAuthenticationConverterTest {

    private JwtAuthenticationConverter converter;

    @BeforeEach
    void setUp() {
        AuthServiceProperties properties = new AuthServiceProperties(
                "http://localhost:8081",
                "schedule-service",
                "test-secret"
        );

        converter = new JwtAuthenticationConverter(properties);
    }

    @Test
    void shouldConvertAdminRole() {

        Jwt jwt = createJwt()
                .claim("role", "ADMIN")
                .build();

        var authentication = converter.convert(jwt);

        assertEquals(1, authentication.getAuthorities().size());
        assertTrue(authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN")));
    }

    @Test
    void shouldConvertEmployeeRole() {

        Jwt jwt = createJwt()
                .claim("role", "EMPLOYEE")
                .build();

        var authentication = converter.convert(jwt);

        assertEquals(1, authentication.getAuthorities().size());
        assertTrue(authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_EMPLOYEE")));
    }

    @Test
    void shouldConvertScheduleServiceToken() {

        Jwt jwt = createJwt()
                .claim("token_type", "service")
                .claim("client_id", "schedule-service")
                .build();

        var authentication = converter.convert(jwt);

        assertEquals(1, authentication.getAuthorities().size());
        assertTrue(authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_SCHEDULE_SERVICE")));
    }

    @Test
    void shouldNotGrantServiceAuthorityToAnotherClient() {

        Jwt jwt = createJwt()
                .claim("token_type", "service")
                .claim("client_id", "another-service")
                .build();

        var authentication = converter.convert(jwt);

        assertTrue(authentication.getAuthorities().isEmpty());
    }

    @Test
    void shouldConvertPasswordChangeRequiredClaim() {

        Jwt jwt = createJwt()
                .claim("must_change_password", true)
                .claim("role", "ADMIN")
                .build();

        var authentication = converter.convert(jwt);

        assertEquals(1, authentication.getAuthorities().size());
        assertTrue(authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_PASSWORD_CHANGE_REQUIRED")));
    }

    @Test
    void shouldReturnEmptyAuthoritiesForUnknownRole() {

        Jwt jwt = createJwt()
                .claim("role", "UNKNOWN")
                .build();

        var authentication = converter.convert(jwt);

        assertTrue(authentication.getAuthorities().isEmpty());
    }

    private Jwt.Builder createJwt() {
        return Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .claim("iss", "auth");
    }
}