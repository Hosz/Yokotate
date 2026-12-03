package com.kyofoundation.yokotate.modules.installments.dto.response;

import com.kyofoundation.yokotate.modules.installments.enums.InstallmentItemStatus;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Parcela individual projetada ou liquidada (RF12).
 */
public record InstallmentItemResponse(
        UUID id,
        UUID planId,
        short installmentNumber,
        LocalDate referenceMonth,
        LocalDate dueDate,
        long amountCents,
        UUID statementId,
        UUID scheduledBillId,
        UUID ledgerEntryId,
        InstallmentItemStatus status
) {
}
