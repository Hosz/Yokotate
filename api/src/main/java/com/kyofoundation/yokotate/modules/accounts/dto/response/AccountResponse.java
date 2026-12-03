package com.kyofoundation.yokotate.modules.accounts.dto.response;

import com.kyofoundation.yokotate.modules.accounts.enums.AccountType;

import java.time.Instant;
import java.util.UUID;

/**
 * Representação da conta com saldo físico, reservado para parcelas e saldo livre calculado.
 */
public record AccountResponse(
        UUID id,
        String name,
        AccountType accountType,
        String currency,
        long currentBalanceCents,
        long reservedForInstallmentsCents,
        long freeBalanceCents,
        CreditCardResponse creditCard,
        Instant createdAt,
        Instant updatedAt
) {
    public record CreditCardResponse(
            long creditLimitCents,
            long committedFutureCents,
            long availableLimitCents,
            short closingDay,
            short dueDay
    ) {
    }
}
