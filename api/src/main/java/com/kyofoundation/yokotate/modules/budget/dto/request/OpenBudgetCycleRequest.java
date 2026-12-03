package com.kyofoundation.yokotate.modules.budget.dto.request;

import com.kyofoundation.yokotate.modules.identity.enums.CycleMode;

import java.time.LocalDate;

/**
 * Payload de abertura de ciclo orçamentário OBZ.
 */
public record OpenBudgetCycleRequest(
        CycleMode cycleMode,
        LocalDate startsAt,
        LocalDate endsAt
) {
}
