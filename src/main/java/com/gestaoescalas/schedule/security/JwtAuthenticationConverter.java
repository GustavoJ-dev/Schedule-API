package com.gestaoescalas.schedule.security;

import com.gestaoescalas.schedule.config.AuthServiceProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

/**
 * Converte os claims de um JWT em autoridades reconhecidas pelo Spring Security.
 *
 * <p>Responsável por identificar o tipo de token recebido e determinar
 * quais permissões serão atribuídas à autenticação do usuário ou serviço.</p>
 *
 * <p>As autoridades são definidas conforme as seguintes regras:</p>
 * <ul>
 *     <li>Token de serviço com client ID correspondente ao Schedule:
 *     ROLE_SCHEDULE_SERVICE.</li>
 *     <li>Usuário com alteração de senha obrigatória:
 *     ROLE_PASSWORD_CHANGE_REQUIRED.</li>
 *     <li>Usuário com perfil ADMIN:
 *     ROLE_ADMIN.</li>
 *     <li>Usuário com perfil EMPLOYEE:
 *     ROLE_EMPLOYEE.</li>
 *     <li>Claims desconhecidas ou não reconhecidas:
 *     nenhuma autoridade é atribuída.</li>
 * </ul>
 *
 * <p>A identificação do serviço é verificada antes das demais condições.
 * A exigência de alteração de senha tem prioridade sobre os perfis
 * convencionais de usuário.</p>
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationConverter implements Converter<Jwt, JwtAuthenticationToken> {

    private final AuthServiceProperties authServiceProperties;


    /**
     * Converte um JWT em um objeto de autenticação do Spring Security.
     *
     * @param jwt token JWT validado recebido da camada de autenticação.
     * @return autenticação contendo o JWT e as autoridades extraídas de seus claims.
     */
    @Override
    public JwtAuthenticationToken convert(Jwt jwt) {

        Collection<GrantedAuthority> authorities = extractAuthorities(jwt);

        return new JwtAuthenticationToken(jwt, authorities);
    }

    /**
     * Extrai as autoridades a partir dos claims do JWT.
     *
     * <p>A identificação de tokens de serviço é realizada por meio dos claims
     * {@code token_type} e {@code client_id}. Para usuários, são considerados
     * os claims {@code must_change_password} e {@code role}.</p>
     *
     * @param jwt token JWT cujos claims serão analisados.
     * @return coleção de autoridades correspondentes às permissões identificadas.
     */
    private Collection<GrantedAuthority> extractAuthorities(Jwt jwt) {

        String tokenType = jwt.getClaimAsString("token_type");
        String clientId = jwt.getClaimAsString("client_id");

        if ("service".equals(tokenType) && authServiceProperties.clientId().equals(clientId)) {

            return List.of(new SimpleGrantedAuthority("ROLE_SCHEDULE_SERVICE"));
        }

        Boolean mustChangePassword = jwt.getClaim("must_change_password");

        if (Boolean.TRUE.equals(mustChangePassword)) {


            return List.of(new SimpleGrantedAuthority("ROLE_PASSWORD_CHANGE_REQUIRED"));
        }

        String role = jwt.getClaimAsString("role");

        if ("ADMIN".equals(role) || "EMPLOYEE".equals(role)){

            return List.of(new SimpleGrantedAuthority("ROLE_" + role));
        }

        return List.of();
    }
}
