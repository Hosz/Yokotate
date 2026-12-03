package com.kyofoundation.yokotate.modules.ledger.dto.payload;

import com.kyofoundation.yokotate.modules.ledger.enums.LedgerDirection;
import com.kyofoundation.yokotate.modules.ledger.enums.LedgerEntryType;

import java.time.Instant;
import java.util.UUID;

/**
 * Comando interno reutilizável para consolidação no Ledger a partir de parcelas, triagem ou cofre.
 */
public record InternalLedgerPostingCommand(
        UUID tenantId,
        UUID accountId,
        UUID categoryId,
        UUID envelopeId,
        UUID rawTransactionId,
        LedgerEntryType entryType,
        LedgerDirection direction,
        long originalAmountCents,
        String description,
        Instant occurredAt,
        boolean deductPreCommittedInstallment
) {
}
