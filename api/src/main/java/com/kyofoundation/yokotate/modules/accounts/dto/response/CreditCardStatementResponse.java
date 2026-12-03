package com.kyofoundation.yokotate.modules.accounts.dto.response;

import com.kyofoundation.yokotate.modules.accounts.enums.CreditCardStatementStatus;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Representação de fatura mensal do cartão de crédito.
 */
public record CreditCardStatementResponse(
        UUID id,
        UUID creditCardId,
        LocalDate referenceMonth,
        LocalDate closingDate,
        LocalDate dueDate,
        long committedCents,
        long paidCents,
        CreditCardStatementStatus status
) {
}
