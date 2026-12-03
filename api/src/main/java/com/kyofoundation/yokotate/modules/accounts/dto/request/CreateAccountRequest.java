package com.kyofoundation.yokotate.modules.accounts.dto.request;

import com.kyofoundation.yokotate.modules.accounts.enums.AccountType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Payload de criação de conta financeira ou cartão de crédito do tenant (RF02, RF12).
 */
public record CreateAccountRequest(
        @NotBlank(message = "O nome da conta é obrigatório.")
        @Size(min = 2, max = 120, message = "O nome da conta deve ter entre 2 e 120 caracteres.")
        String name,

        @NotNull(message = "O tipo da conta é obrigatório.")
        AccountType accountType,

        @Size(min = 3, max = 3, message = "A moeda deve seguir o código ISO-4217 de 3 letras.")
        String currency,

        Long initialBalanceCents,

        @Valid
        CreditCardSpecRequest creditCard
) {
    public record CreditCardSpecRequest(
            @NotNull(message = "O limite do cartão é obrigatório.")
            @Min(value = 0, message = "O limite do cartão não pode ser negativo.")
            Long creditLimitCents,

            @NotNull(message = "O dia de fechamento é obrigatório.")
            @Min(value = 1, message = "O dia de fechamento deve estar entre 1 e 31.")
            @Max(value = 31, message = "O dia de fechamento deve estar entre 1 e 31.")
            Short closingDay,

            @NotNull(message = "O dia de vencimento é obrigatório.")
            @Min(value = 1, message = "O dia de vencimento deve estar entre 1 e 31.")
            @Max(value = 31, message = "O dia de vencimento deve estar entre 1 e 31.")
            Short dueDay
    ) {
    }
}
