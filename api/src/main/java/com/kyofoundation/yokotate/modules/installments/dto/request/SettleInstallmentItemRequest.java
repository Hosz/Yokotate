package com.kyofoundation.yokotate.modules.installments.dto.request;

import java.time.Instant;

/**
 * Payload opcional para liquidação de uma parcela projetada (PROJECTED -> POSTED).
 */
public record SettleInstallmentItemRequest(
        Instant occurredAt
) {
}
