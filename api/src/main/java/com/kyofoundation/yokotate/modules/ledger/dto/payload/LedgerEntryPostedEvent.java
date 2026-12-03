package com.kyofoundation.yokotate.modules.ledger.dto.payload;

import com.kyofoundation.yokotate.modules.ledger.enums.LedgerDirection;
import com.kyofoundation.yokotate.modules.ledger.enums.LedgerEntryType;

import java.time.Instant;
import java.util.UUID;

/**
 * Evento de domínio emitido após consolidação de lançamento no Ledger para consumo assíncrono (RNF05).
 */
public record LedgerEntryPostedEvent(
        UUID tenantId,
        UUID ledgerEntryId,
        UUID accountId,
        UUID envelopeId,
        UUID categoryId,
        LedgerEntryType entryType,
        LedgerDirection direction,
        long baseAmountCents,
        Instant occurredAt
) {
}
