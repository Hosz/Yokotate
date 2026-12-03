package com.kyofoundation.yokotate.common.security;

import java.time.Instant;
import java.util.UUID;

/**
 * Principal autenticado extraído exclusivamente do JWT validado (RF02).
 * O tenantId corresponde sempre à claim 'sub' assinada pelo servidor.
 */
public record AuthenticatedUserPrincipal(
        UUID tenantId,
        String email,
        String displayName,
        String jti,
        Instant expiresAt
) {
}
