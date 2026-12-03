package com.kyofoundation.yokotate.common.security;

import com.kyofoundation.yokotate.common.exception.ForbiddenException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Defesa em profundidade contra BOLA/IDOR na camada de validação/serviço (RF02).
 */
@Component
@RequiredArgsConstructor
public class TenantGuard {

    private final TenantContext tenantContext;

    public void assertOwnership(TenantOwnedEntity entity) {
        if (entity == null) {
            throw new ForbiddenException("Acesso negado ao recurso.");
        }
        assertOwnership(entity.getTenantId());
    }

    public void assertOwnership(UUID resourceTenantId) {
        UUID currentTenantId = tenantContext.requireCurrentTenantId();
        if (resourceTenantId == null || !currentTenantId.equals(resourceTenantId)) {
            throw new ForbiddenException("Você não possui permissão para acessar este recurso.");
        }
    }
}
