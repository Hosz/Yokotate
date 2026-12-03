package com.kyofoundation.yokotate.modules.budget.dto.request;

import com.kyofoundation.yokotate.modules.accounts.enums.EnvelopeBucket;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Transferência controlada de alocação entre envelopes do ciclo aberto (sujeita à trava RN01).
 */
public record TransferEnvelopeAllocationRequest(
        UUID cycleId,

        @NotNull(message = "O balde de origem é obrigatório.")
        EnvelopeBucket fromBucket,

        @NotNull(message = "O balde de destino é obrigatório.")
        EnvelopeBucket toBucket,

        @NotNull(message = "O valor da transferência é obrigatório.")
        @Min(value = 1, message = "O valor da transferência deve ser positivo.")
        Long amountCents
) {
}
