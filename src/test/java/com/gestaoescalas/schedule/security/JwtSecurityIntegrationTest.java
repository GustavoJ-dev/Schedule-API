
package com.gestaoescalas.schedule.security;

import com.gestaoescalas.schedule.config.AuthServiceProperties;
import com.gestaoescalas.schedule.config.JwtConfig;
import com.gestaoescalas.schedule.config.JwtProperties;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Base64;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SecurityTestController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationConverter.class,
        JwtSecurityIntegrationTest.TestConfig.class
})
class JwtSecurityIntegrationTest {

    private static final String ENDPOINT = "/security/test";
    private static final String ISSUER = "auth";

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Should allow ADMIN with a valid JWT")
    void shouldAllowAdminWithValidJwt() throws Exception {

        String token = generateToken(
                KeyMaterial.keyPair,
                "ADMIN",
                Instant.now().plusSeconds(300),
                null,
                null,
                null
        );

        mockMvc.perform(get(ENDPOINT)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string("Access granted"));
    }

    @Test
    @DisplayName("Should allow EMPLOYEE with a valid JWT")
    void shouldAllowEmployeeWithValidJwt() throws Exception {

        String token = generateToken(
                KeyMaterial.keyPair,
                "EMPLOYEE",
                Instant.now().plusSeconds(300),
                null,
                null,
                null
        );

        mockMvc.perform(get(ENDPOINT)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string("Access granted"));
    }

    @Test
    @DisplayName("Should reject JWT signed with another RSA key")
    void shouldRejectInvalidSignature() throws Exception {

        KeyPair anotherKeyPair = generateKeyPair();

        String token = generateToken(
                anotherKeyPair,
                "ADMIN",
                Instant.now().plusSeconds(300),
                null,
                null,
                null
        );

        mockMvc.perform(get(ENDPOINT)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should reject an expired JWT")
    void shouldRejectExpiredToken() throws Exception {

        String token = generateToken(
                KeyMaterial.keyPair,
                "ADMIN",
                Instant.now().minusSeconds(60),
                null,
                null,
                null
        );

        mockMvc.perform(get(ENDPOINT)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should reject JWT with an invalid issuer")
    void shouldRejectInvalidIssuer() throws Exception {

        String token = generateToken(
                KeyMaterial.keyPair,
                "ADMIN",
                Instant.now().plusSeconds(300),
                "another-service",
                null,
                null
        );

        mockMvc.perform(get(ENDPOINT)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should deny service JWT from business endpoints")
    void shouldDenyScheduleServiceToken() throws Exception {

        String token = generateToken(
                KeyMaterial.keyPair,
                null,
                Instant.now().plusSeconds(300),
                null,
                "service",
                "schedule-service"
        );

        mockMvc.perform(get(ENDPOINT)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should deny users who must change their password")
    void shouldDenyPasswordChangeRequiredToken() throws Exception {

        String token = generateToken(
                KeyMaterial.keyPair,
                "ADMIN",
                Instant.now().plusSeconds(300),
                null,
                null,
                null,
                true
        );

        mockMvc.perform(get(ENDPOINT)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should deny JWT with an unknown role")
    void shouldDenyUnknownRole() throws Exception {

        String token = generateToken(
                KeyMaterial.keyPair,
                "MANAGER",
                Instant.now().plusSeconds(300),
                null,
                null,
                null
        );

        mockMvc.perform(get(ENDPOINT)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    private String generateToken(
            KeyPair signingKeyPair,
            String role,
            Instant expiration,
            String issuer,
            String tokenType,
            String clientId
    ) {

        return generateToken(
                signingKeyPair,
                role,
                expiration,
                issuer,
                tokenType,
                clientId,
                false
        );
    }

    private String generateToken(
            KeyPair signingKeyPair,
            String role,
            Instant expiration,
            String issuer,
            String tokenType,
            String clientId,
            boolean mustChangePassword
    ) {

        RSAKey rsaKey = new RSAKey.Builder(
                (RSAPublicKey) signingKeyPair.getPublic()
        )
                .privateKey((RSAPrivateKey) signingKeyPair.getPrivate())
                .keyID("integration-test-key")
                .build();

        NimbusJwtEncoder encoder = new NimbusJwtEncoder(
                new ImmutableJWKSet<>(new JWKSet(rsaKey))
        );

        Instant now = Instant.now();

        Instant issuedAt = expiration.isBefore(now)
                ? expiration.minusSeconds(300)
                : now.minusSeconds(10);

        JwtClaimsSet.Builder claimsBuilder = JwtClaimsSet.builder()
                .issuer(issuer != null ? issuer : ISSUER)
                .subject("employee-123")
                .issuedAt(issuedAt)
                .expiresAt(expiration);

        if (role != null) {
            claimsBuilder.claim("role", role);
        }

        if (tokenType != null) {
            claimsBuilder.claim("token_type", tokenType);
        }

        if (clientId != null) {
            claimsBuilder.claim("client_id", clientId);
        }

        if (mustChangePassword) {
            claimsBuilder.claim("must_change_password", true);
        }

        return encoder.encode(
                JwtEncoderParameters.from(
                        org.springframework.security.oauth2.jwt.JwsHeader
                                .with(SignatureAlgorithm.RS256)
                                .build(),
                        claimsBuilder.build()
                )
        ).getTokenValue();
    }

    private static KeyPair generateKeyPair() {

        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);

            return generator.generateKeyPair();

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Could not generate RSA test keys",
                    exception
            );
        }
    }

    private static class KeyMaterial {

        private static final KeyPair keyPair = generateKeyPair();

        private static final Path publicKeyPath = createPublicKeyFile();

        private static Path createPublicKeyFile() {

            try {
                Path path = Files.createTempFile(
                        "schedule-public-key-",
                        ".pem"
                );

                String encodedKey = Base64.getMimeEncoder(
                        64,
                        new byte[]{'\n'}
                ).encodeToString(keyPair.getPublic().getEncoded());

                String pem = """
                        -----BEGIN PUBLIC KEY-----
                        %s
                        -----END PUBLIC KEY-----
                        """.formatted(encodedKey);

                Files.writeString(path, pem);

                return path;

            } catch (Exception exception) {
                throw new IllegalStateException(
                        "Could not create temporary RSA public key",
                        exception
                );
            }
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
        JwtDecoder jwtDecoder() throws Exception {

            JwtProperties properties = new JwtProperties(
                    KeyMaterial.publicKeyPath.toString(),
                    ISSUER
            );

            return new JwtConfig().jwtDecoder(properties);
        }
    }
}
