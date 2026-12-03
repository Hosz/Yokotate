package com.kyofoundation.yokotate.modules.budget.dto.response;

import com.kyofoundation.yokotate.modules.accounts.enums.EnvelopeBucket;

import java.util.UUID;

/**
 * Estado atual de um envelope mestre OBZ (RF10, RN01, RN05).
 */
public record EnvelopeResponse(
        UUID id,
        EnvelopeBucket bucketType,
        long carriedOverCents,
        long allocatedCents,
        long spentCents,
        long preCommittedInstallmentsCents,
        long availableCents,
        boolean protectedReserve
) {
}
