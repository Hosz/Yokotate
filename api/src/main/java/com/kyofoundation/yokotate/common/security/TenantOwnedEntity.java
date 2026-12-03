package com.kyofoundation.yokotate.common.security;

import java.util.UUID;

/**
 * Contrato para entidades individuais vinculadas estritamente a um tenant_id (RF02).
 */
public interface TenantOwnedEntity {

    UUID getTenantId();
}
