package com.kyofoundation.yokotate.modules.identity.dto.response;

import com.kyofoundation.yokotate.modules.identity.enums.CycleMode;

import java.time.Instant;
import java.util.UUID;

/**
 * Perfil seguro do usuário autenticado (sem hash de senha ou credenciais internas).
 */
public record UserProfileResponse(
        UUID id,
        String email,
        String displayName,
        String baseCurrency,
        CycleMode preferredCycleMode,
        long expectedMonthlyIncomeCents,
        boolean autoApproveEnabled,
        String timezone,
        Instant createdAt
) {
}
