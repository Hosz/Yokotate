package com.kyofoundation.yokotate.modules.installments.dto.request;

import com.kyofoundation.yokotate.modules.installments.enums.BillRecurrence;
import com.kyofoundation.yokotate.modules.installments.enums.ScheduledBillStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Payload controlado de atualização de conta agendada pendente ou em atraso.
 */
public record UpdateScheduledBillRequest(
        UUID categoryId,

        @Size(min = 1, max = 200, message = "A descrição deve ter entre 1 e 200 caracteres.")
        String description,

        @Min(value = 1, message = "O valor deve ser positivo.")
        Long amountCents,

        LocalDate dueDate,

        BillRecurrence recurrence,

        ScheduledBillStatus status
) {
}
