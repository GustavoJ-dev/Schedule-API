package com.gestaoescalas.schedule.config;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.oauth2.jose.jws.*;
import org.springframework.security.oauth2.jwt.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class JwtConfigTest {

    @TempDir
    Path tempDir;

    private KeyPair keyPair;
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void setUp() throws Exception {

        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
        keyPairGenerator.initialize(2048);

        keyPair = keyPairGenerator.generateKeyPair();

        Path publicKeyPath = tempDir.resolve("public.pem");

        String publicKeyBase64 = Base64.getMimeEncoder(64, new byte[]{'\n'})
                .encodeToString(keyPair.getPublic().getEncoded());

        String publicKeyPem = """
                -----BEGIN PUBLIC KEY-----
                %s
                -----END PUBLIC KEY-----
                """.formatted(publicKeyBase64);

        Files.writeString(publicKeyPath, publicKeyPem);

        JwtProperties properties = new JwtProperties(
                publicKeyPath.toString(),
                "auth"
        );

        jwtDecoder = new JwtConfig().jwtDecoder(properties);
    }

    @Test
    @DisplayName("Should decode a valid RS256 token")
    void shouldDecodeValidToken() {

        String token = generateToken(
                keyPair,
                "auth",
                Instant.now().plusSeconds(300)
        );

        Jwt decodedJwt = jwtDecoder.decode(token);

        assertEquals("auth", decodedJwt.getClaims().get("iss"));
        assertEquals("employee-123", decodedJwt.getSubject());
        assertEquals("ADMIN", decodedJwt.getClaimAsString("role"));
    }

    @Test
    @DisplayName("Should reject a token with an invalid issuer")
    void shouldRejectInvalidIssuer() {

        String token = generateToken(
                keyPair,
                "another-service",
                Instant.now().plusSeconds(300)
        );

        assertThrows(
                JwtException.class,
                () -> jwtDecoder.decode(token)
        );
    }

    @Test
    @DisplayName("Should reject an expired token")
    void shouldRejectExpiredToken() {

        String token = generateToken(
                keyPair,
                "auth",
                Instant.now().minusSeconds(60)
        );

        assertThrows(
                JwtException.class,
                () -> jwtDecoder.decode(token)
        );
    }

    @Test
    @DisplayName("Should reject a token signed with another RSA key")
    void shouldRejectTokenWithInvalidSignature() throws Exception {

        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
        keyPairGenerator.initialize(2048);

        KeyPair anotherKeyPair = keyPairGenerator.generateKeyPair();

        String token = generateToken(
                anotherKeyPair,
                "auth",
                Instant.now().plusSeconds(300)
        );

        assertThrows(
                JwtException.class,
                () -> jwtDecoder.decode(token)
        );
    }

    private String generateToken(KeyPair signingKeyPair, String issuer, Instant expiration) {

        RSAKey rsaKey = new RSAKey.Builder(
                (RSAPublicKey) signingKeyPair.getPublic()
        )
                .privateKey((RSAPrivateKey) signingKeyPair.getPrivate())
                .keyID("test-key")
                .build();

        NimbusJwtEncoder encoder = new NimbusJwtEncoder(
                new ImmutableJWKSet<>(new JWKSet(rsaKey))
        );

        Instant now = Instant.now();

        Instant issuedAt = expiration.isBefore(now)
                ? expiration.minusSeconds(300)
                : now.minusSeconds(10);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("employee-123")
                .issuedAt(issuedAt)
                .expiresAt(expiration)
                .claim("role", "ADMIN")
                .build();

        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).build();

        return encoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }
}
