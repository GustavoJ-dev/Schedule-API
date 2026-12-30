package com.gestaoescalas.schedule.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * Classe responsável pela configuração da validação de tokens JWT
 * recebidos pelo schedule-service.
 *
 * <p>Configura um {@link JwtDecoder} utilizando a chave pública RSA
 * fornecida pelo auth-service, permitindo verificar a assinatura
 * dos tokens emitidos pelo serviço de autenticação.</p>
 *
 * <p>Além das validações padrão do Spring Security, configura uma
 * validação personalizada para garantir que o emissor (issuer) do
 * token corresponda ao valor esperado pela aplicação.</p>
 */
@Configuration
public class JwtConfig {

    /**
     * Cria e configura o decodificador responsável por validar tokens JWT.
     *
     * <p>O método realiza as seguintes operações:</p>
     * <ul>
     *     <li>Lê o conteúdo da chave pública RSA a partir do caminho configurado.</li>
     *     <li>Remove as marcações PEM e decodifica o conteúdo Base64.</li>
     *     <li>Reconstrói a chave pública no formato RSA.</li>
     *     <li>Configura o NimbusJwtDecoder para verificar a assinatura dos tokens.</li>
     *     <li>Aplica as validações padrão e a validação personalizada do issuer.</li>
     * </ul>
     *
     * @param jwtProperties propriedades de configuração relacionadas ao JWT,
     *                       incluindo o caminho da chave pública e o issuer esperado.
     * @return decodificador configurado para validar tokens JWT.
     * @throws Exception caso ocorra algum erro na leitura da chave,
     *                   na reconstrução da chave pública ou na configuração do decoder.
     */
    @Bean
    public JwtDecoder jwtDecoder(JwtProperties jwtProperties) throws Exception {

        String publicKeyContent = Files.readString(Path.of(jwtProperties.publicKeyPath()));

        String publicKeyBase64 = publicKeyContent
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s", "");

        byte[] publicKeyBytes = Base64.getDecoder().decode(publicKeyBase64);

        X509EncodedKeySpec keySpec = new X509EncodedKeySpec(publicKeyBytes);

        KeyFactory keyFactory = KeyFactory.getInstance("RSA");

        RSAPublicKey publicKey = (RSAPublicKey) keyFactory.generatePublic(keySpec);

        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(publicKey).build();

        OAuth2TokenValidator<Jwt> issuerValidator = jwt -> {

            String issuer = jwt.getClaims().get("iss") instanceof String value ? value : null;

            if (jwtProperties.issuer().equals(issuer)) {

                return OAuth2TokenValidatorResult.success();
            }

            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error(
                            "invalid_token",
                            "Invalid JWT issuer",
                            null
                    )
            );
        };

        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefault(), issuerValidator
        ));

        return decoder;
    }
}
