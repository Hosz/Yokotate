package com.kyofoundation.yokotate.modules.ledger.dto.response;

import com.kyofoundation.yokotate.modules.ledger.enums.LedgerDirection;
import com.kyofoundation.yokotate.modules.ledger.enums.LedgerEntryType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Representação de lançamento contábil imutável do Ledger (RNF09).
 */
public record LedgerEntryResponse(
        UUID id,
        UUID accountId,
        UUID envelopeId,
        UUID categoryId,
        LedgerEntryType entryType,
        LedgerDirection direction,
        long originalAmountCents,
        String originalCurrency,
        BigDecimal fxRate,
        long baseAmountCents,
        String description,
        Instant occurredAt,
        UUID reversedEntryId,
        Instant createdAt
) {
}
