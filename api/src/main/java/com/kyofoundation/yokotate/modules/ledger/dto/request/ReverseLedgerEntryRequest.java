package com.kyofoundation.yokotate.modules.ledger.dto.request;

import jakarta.validation.constraints.Size;

/**
 * Payload opcional para criação de lançamento de estorno (REVERSAL).
 */
public record ReverseLedgerEntryRequest(
        @Size(max = 200, message = "O motivo do estorno excede o limite permitido.")
        String reason
) {
}
