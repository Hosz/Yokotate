package com.kyofoundation.yokotate.common.security;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.Optional;
import java.util.UUID;

/**
 * Contrato padrão para repositórios de entidades individuais multi-tenant (RF02).
 * Obriga consultas individuais explicitamente escopadas por tenantId para evitar IDOR/BOLA.
 */
@NoRepositoryBean
public interface TenantScopedRepository<T extends TenantOwnedEntity, ID> extends JpaRepository<T, ID> {

    Optional<T> findByIdAndTenantId(ID id, UUID tenantId);

    boolean existsByIdAndTenantId(ID id, UUID tenantId);
}
