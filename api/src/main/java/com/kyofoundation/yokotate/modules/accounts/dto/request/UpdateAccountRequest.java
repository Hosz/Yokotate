package com.kyofoundation.yokotate.modules.accounts.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * Payload controlado de atualização cadastral de conta ou parâmetros de cartão (sem mutação direta de saldo).
 */
public record UpdateAccountRequest(
        @Size(min = 2, max = 120, message = "O nome da conta deve ter entre 2 e 120 caracteres.")
        String name,

        @Valid
        CreditCardUpdateRequest creditCard
) {
    public record CreditCardUpdateRequest(
            @Min(value = 0, message = "O limite do cartão não pode ser negativo.")
            Long creditLimitCents,

            @Min(value = 1, message = "O dia de fechamento deve estar entre 1 e 31.")
            @Max(value = 31, message = "O dia de fechamento deve estar entre 1 e 31.")
            Short closingDay,

            @Min(value = 1, message = "O dia de vencimento deve estar entre 1 e 31.")
            @Max(value = 31, message = "O dia de vencimento deve estar entre 1 e 31.")
            Short dueDay
    ) {
    }
}
