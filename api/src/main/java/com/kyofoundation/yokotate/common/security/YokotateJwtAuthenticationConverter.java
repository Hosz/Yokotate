package com.kyofoundation.yokotate.common.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Converte um JWT validado em YokotateAuthenticationToken com tenant_id imutável.
 */
@Component
public class YokotateJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        UUID tenantId = UUID.fromString(jwt.getSubject());
        String email = jwt.getClaimAsString("email");
        String displayName = jwt.getClaimAsString("name");
        String jti = jwt.getId();

        AuthenticatedUserPrincipal principal = new AuthenticatedUserPrincipal(
                tenantId,
                email,
                displayName,
                jti,
                jwt.getExpiresAt()
        );

        return new YokotateAuthenticationToken(
                principal,
                jwt,
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }
}
