package com.kyofoundation.yokotate.modules.installments.dto.request;

import com.kyofoundation.yokotate.modules.installments.enums.BillRecurrence;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Payload de criação de conta agendada (RF16).
 */
public record CreateScheduledBillRequest(
        @NotNull(message = "A categoria é obrigatória.")
        UUID categoryId,

        @NotBlank(message = "A descrição é obrigatória.")
        @Size(max = 200, message = "A descrição excede 200 caracteres.")
        String description,

        @NotNull(message = "O valor em centavos é obrigatório.")
        @Min(value = 1, message = "O valor deve ser positivo.")
        Long amountCents,

        @Size(min = 3, max = 3, message = "A moeda deve seguir o código ISO-4217 de 3 letras.")
        String currency,

        @NotNull(message = "A data de vencimento é obrigatória.")
        LocalDate dueDate,

        @NotNull(message = "A recorrência é obrigatória.")
        BillRecurrence recurrence
) {
}
