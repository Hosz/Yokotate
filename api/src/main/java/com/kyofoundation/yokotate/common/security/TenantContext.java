package com.kyofoundation.yokotate.common.security;

import com.kyofoundation.yokotate.common.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * Resolve o tenant_id do usuário autenticado exclusivamente a partir do SecurityContext (JWT validado).
 * Nenhum endpoint individual deve aceitar userId/tenantId arbitrário do cliente para liberar recursos (anti-BOLA/IDOR).
 */
@Component
public class TenantContext {

    public AuthenticatedUserPrincipal requireCurrentPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new UnauthorizedException("Autenticação obrigatória.");
        }
        if (authentication.getPrincipal() instanceof AuthenticatedUserPrincipal principal) {
            return principal;
        }
        throw new UnauthorizedException("Contexto de autenticação inválido.");
    }

    public UUID requireCurrentTenantId() {
        return requireCurrentPrincipal().tenantId();
    }

    public Optional<UUID> currentTenantIdOptional() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null
                && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof AuthenticatedUserPrincipal principal) {
            return Optional.of(principal.tenantId());
        }
        return Optional.empty();
    }
}
