package com.kyofoundation.yokotate.modules.installments.dto.request;

import com.kyofoundation.yokotate.modules.installments.enums.PaymentMethod;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Payload de compra parcelada universal (Cartão, Boleto ou PIX Parcelado) (RF12, RN05).
 */
public record CreateInstallmentPlanRequest(
        @NotNull(message = "A conta ou cartão é obrigatório.")
        UUID accountId,

        @NotNull(message = "O método de pagamento é obrigatório.")
        PaymentMethod paymentMethod,

        @NotNull(message = "A categoria é obrigatória.")
        UUID categoryId,

        @NotBlank(message = "A descrição é obrigatória.")
        @Size(max = 255, message = "A descrição excede 255 caracteres.")
        String description,

        @NotNull(message = "O valor total em centavos é obrigatório.")
        @Min(value = 1, message = "O valor total deve ser positivo.")
        Long originalTotalCents,

        @NotNull(message = "A quantidade de parcelas é obrigatória.")
        @Min(value = 1, message = "O plano deve ter pelo menos 1 parcela.")
        @Max(value = 120, message = "O número máximo de parcelas é 120.")
        Short totalInstallments,

        @NotNull(message = "A data da compra é obrigatória.")
        LocalDate purchaseDate,

        LocalDate firstDueDate
) {
}
