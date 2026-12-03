package com.kyofoundation.yokotate.modules.installments.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

/**
 * Payload de liquidação de conta agendada com geração atômica de lançamento no Ledger.
 */
public record SettleScheduledBillRequest(
        @NotNull(message = "A conta pagadora é obrigatória.")
        UUID accountId,

        Instant occurredAt
) {
}
