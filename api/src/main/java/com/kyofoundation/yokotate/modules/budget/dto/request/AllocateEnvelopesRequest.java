package com.kyofoundation.yokotate.modules.budget.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Alocação dos 3 envelopes mestres no Orçamento Base Zero (RF10).
 */
public record AllocateEnvelopesRequest(
        UUID cycleId,

        @NotNull(message = "A alocação de Custos Fixos/Sobrevivência é obrigatória.")
        @Min(value = 0, message = "A alocação não pode ser negativa.")
        Long fixedSurvivalCents,

        @NotNull(message = "A alocação de Reserva/Defesa é obrigatória.")
        @Min(value = 0, message = "A alocação não pode ser negativa.")
        Long reserveDefenseCents,

        @NotNull(message = "A alocação de Gasto Livre/Lazer é obrigatória.")
        @Min(value = 0, message = "A alocação não pode ser negativa.")
        Long freeLeisureCents
) {
}
