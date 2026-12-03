package com.kyofoundation.yokotate.modules.installments.dto.response;

import com.kyofoundation.yokotate.modules.installments.enums.BillRecurrence;
import com.kyofoundation.yokotate.modules.installments.enums.ScheduledBillStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Representação de conta agendada do radar de vencimentos (RF16).
 */
public record ScheduledBillResponse(
        UUID id,
        UUID categoryId,
        String description,
        long amountCents,
        String currency,
        LocalDate dueDate,
        BillRecurrence recurrence,
        ScheduledBillStatus status,
        UUID settledLedgerEntryId,
        Instant createdAt
) {
}
