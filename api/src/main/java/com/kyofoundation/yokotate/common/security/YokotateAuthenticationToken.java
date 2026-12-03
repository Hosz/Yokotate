package com.kyofoundation.yokotate.common.security;

import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collection;

/**
 * Token de autenticação do Spring Security vinculando o AuthenticatedUserPrincipal ao JWT validado.
 */
public class YokotateAuthenticationToken extends AbstractAuthenticationToken {

    private final AuthenticatedUserPrincipal principal;
    private final Jwt jwt;

    public YokotateAuthenticationToken(
            AuthenticatedUserPrincipal principal,
            Jwt jwt,
            Collection<? extends GrantedAuthority> authorities
    ) {
        super(authorities);
        this.principal = principal;
        this.jwt = jwt;
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return jwt;
    }

    @Override
    public AuthenticatedUserPrincipal getPrincipal() {
        return principal;
    }

    @Override
    public String getName() {
        return principal.tenantId().toString();
    }
}
