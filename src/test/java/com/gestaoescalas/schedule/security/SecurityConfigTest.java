package com.gestaoescalas.schedule.security;

import com.gestaoescalas.schedule.config.AuthServiceProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.ResponseEntity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SecurityTestController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationConverter.class,
        SecurityConfigTest.TestConfig.class
})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Should return 401 when request has no authentication")
    void shouldRejectUnauthenticatedRequest() throws Exception {

        mockMvc.perform(get("/security/test"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should allow ADMIN to access protected endpoints")
    void shouldAllowAdminAccess() throws Exception {

        mockMvc.perform(get("/security/test")
                        .with(SecurityMockMvcRequestPostProcessors.jwt()
                                .authorities(
                                        new SimpleGrantedAuthority("ROLE_ADMIN")
                                )))
                .andExpect(status().isOk())
                .andExpect(content().string("Access granted"));
    }

    @Test
    @DisplayName("Should allow EMPLOYEE to access protected endpoints")
    void shouldAllowEmployeeAccess() throws Exception {

        mockMvc.perform(get("/security/test")
                        .with(SecurityMockMvcRequestPostProcessors.jwt()
                                .authorities(
                                        new SimpleGrantedAuthority("ROLE_EMPLOYEE")
                                )))
                .andExpect(status().isOk())
                .andExpect(content().string("Access granted"));
    }

    @Test
    @DisplayName("Should deny service tokens access to business endpoints")
    void shouldDenyScheduleServiceAccess() throws Exception {

        mockMvc.perform(get("/security/test")
                        .with(SecurityMockMvcRequestPostProcessors.jwt()
                                .authorities(
                                        new SimpleGrantedAuthority("ROLE_SCHEDULE_SERVICE")
                                )))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should deny users who must change their password")
    void shouldDenyPasswordChangeRequiredAccess() throws Exception {

        mockMvc.perform(get("/security/test")
                        .with(SecurityMockMvcRequestPostProcessors.jwt()
                                .authorities(
                                        new SimpleGrantedAuthority("ROLE_PASSWORD_CHANGE_REQUIRED")
                                )))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should allow unauthenticated access to health endpoints")
    void shouldAllowPublicHealthAccess() throws Exception {

        mockMvc.perform(get("/actuator/health/test"))
                .andExpect(status().isOk())
                .andExpect(content().string("UP"));
    }

    @Test
    @DisplayName("Should allow POST requests without CSRF token")
    void shouldAllowPostWithoutCsrfToken() throws Exception {

        mockMvc.perform(post("/security/test")
                        .with(SecurityMockMvcRequestPostProcessors.jwt()
                                .authorities(
                                        new SimpleGrantedAuthority("ROLE_ADMIN")
                                )))
                .andExpect(status().isOk())
                .andExpect(content().string("Operation completed"));
    }

    @RestController
    public static class TestController {

        @GetMapping("/security/test")
        public ResponseEntity<String> protectedEndpoint() {
            return ResponseEntity.ok("Access granted");
        }

        @PostMapping("/security/test")
        public ResponseEntity<String> postEndpoint() {
            return ResponseEntity.ok("Operation completed");
        }

        @GetMapping("/actuator/health/test")
        public ResponseEntity<String> healthEndpoint() {
            return ResponseEntity.ok("UP");
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableWebSecurity
    static class TestConfig {

        @Bean
        AuthServiceProperties authServiceProperties() {
            return new AuthServiceProperties(
                    "http://localhost:8081",
                    "schedule-service",
                    "test-secret"
            );
        }

        @Bean
        JwtDecoder jwtDecoder() {
            return mock(JwtDecoder.class);
        }
    }
}