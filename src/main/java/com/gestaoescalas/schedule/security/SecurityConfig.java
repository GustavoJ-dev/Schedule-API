package com.gestaoescalas.schedule.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configura as regras de segurança HTTP do schedule-service.
 *
 * <p>Define a política de autenticação e autorização das requisições,
 * utilizando Spring Security como OAuth2 Resource Server para validar
 * tokens JWT recebidos nas chamadas à API.</p>
 *
 * <p>A configuração estabelece as seguintes regras:</p>
 * <ul>
 *     <li>Desabilita CSRF, considerando que a API utiliza autenticação
 *     baseada em Bearer Token.</li>
 *     <li>Define a aplicação como stateless, sem criação ou utilização
 *     de sessões HTTP.</li>
 *     <li>Permite acesso público às requisições GET dos endpoints
 *     de saúde do Actuator.</li>
 *     <li>Exige os perfis ADMIN ou EMPLOYEE para as demais requisições.</li>
 *     <li>Habilita a autenticação JWT por meio do OAuth2 Resource Server.</li>
 *     <li>Habilita a segurança em nível de método, permitindo utilizar
 *     anotações como {@code @PreAuthorize} nos componentes da aplicação.</li>
 * </ul>
 */
@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationConverter jwtAuthenticationConverter;

    /**
     * Configura a cadeia de filtros responsável por proteger as requisições HTTP.
     *
     * <p>As requisições protegidas devem apresentar um JWT válido no cabeçalho
     * Authorization, utilizando o esquema Bearer.</p>
     *
     * @param http configuração HTTP utilizada pelo Spring Security.
     * @return cadeia de filtros com as regras de autenticação e autorização.
     * @throws Exception caso ocorra algum erro durante a configuração da cadeia.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception{

        http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(auth ->
                        auth.requestMatchers(HttpMethod.GET, "/actuator/health/**")
                                .permitAll()
                                .anyRequest()
                                .hasAnyRole("ADMIN", "EMPLOYEE")
                )
                .oauth2ResourceServer(oauth2 ->
                        oauth2.jwt(jwt -> jwt
                                .jwtAuthenticationConverter(jwtAuthenticationConverter)));

        return http.build();
    }
}
