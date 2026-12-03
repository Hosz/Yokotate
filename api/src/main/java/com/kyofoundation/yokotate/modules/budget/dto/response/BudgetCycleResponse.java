package com.kyofoundation.yokotate.modules.budget.dto.response;

import com.kyofoundation.yokotate.modules.budget.enums.CycleStatus;
import com.kyofoundation.yokotate.modules.identity.enums.CycleMode;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Visão completa do ciclo orçamentário OBZ com poder de compra diário calculado (RF10, RF11).
 */
public record BudgetCycleResponse(
        UUID id,
        LocalDate referenceMonth,
        CycleMode cycleMode,
        LocalDate startsAt,
        LocalDate endsAt,
        Instant payoutDeclaredAt,
        String baseCurrency,
        long receivedIncomeCents,
        long carriedOverFromPreviousCents,
        long totalAllocatedCents,
        long unallocatedIncomeCents,
        CycleStatus status,
        long dailyBuyingPowerCents,
        long remainingBusinessDays,
        List<EnvelopeResponse> envelopes
) {
}
