package com.kyofoundation.yokotate.modules.fx.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Payload de registro manual de cotação de câmbio.
 */
public record CreateExchangeRateRequest(
        @NotBlank(message = "A moeda de origem é obrigatória.")
        @Size(min = 3, max = 3, message = "A moeda de origem deve ter 3 letras ISO-4217.")
        String fromCurrency,

        @NotBlank(message = "A moeda de destino é obrigatória.")
        @Size(min = 3, max = 3, message = "A moeda de destino deve ter 3 letras ISO-4217.")
        String toCurrency,

        @NotNull(message = "A taxa de câmbio é obrigatória.")
        @DecimalMin(value = "0.00000001", message = "A taxa de câmbio deve ser positiva.")
        @Digits(integer = 10, fraction = 8, message = "A taxa de câmbio suporta até 10 inteiros e 8 decimais.")
        BigDecimal rate,

        Instant quotedAt
) {
}
