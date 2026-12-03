package com.kyofoundation.yokotate.modules.ledger.dto.request;

import com.kyofoundation.yokotate.modules.ledger.enums.LedgerDirection;
import com.kyofoundation.yokotate.modules.ledger.enums.LedgerEntryType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

/**
 * Payload de registro manual de lançamento imutável no Ledger.
 */
public record PostLedgerEntryRequest(
        @NotNull(message = "A conta do lançamento é obrigatória.")
        UUID accountId,

        UUID categoryId,

        UUID envelopeId,

        @NotNull(message = "O tipo do lançamento é obrigatório.")
        LedgerEntryType entryType,

        LedgerDirection direction,

        @NotNull(message = "O valor em centavos é obrigatório.")
        @Min(value = 1, message = "O valor do lançamento deve ser positivo.")
        Long amountCents,

        @NotBlank(message = "A descrição é obrigatória.")
        @Size(max = 255, message = "A descrição excede o limite de 255 caracteres.")
        String description,

        Instant occurredAt
) {
}
