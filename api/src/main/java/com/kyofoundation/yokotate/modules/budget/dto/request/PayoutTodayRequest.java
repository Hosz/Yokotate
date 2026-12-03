package com.kyofoundation.yokotate.modules.budget.dto.request;

import java.time.LocalDate;

/**
 * Payload do gatilho manual "Recebi hoje" (RF10).
 */
public record PayoutTodayRequest(
        LocalDate endsAt
) {
}
