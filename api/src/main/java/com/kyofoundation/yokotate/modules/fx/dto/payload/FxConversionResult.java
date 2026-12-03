package com.kyofoundation.yokotate.modules.fx.dto.payload;

import java.math.BigDecimal;

/**
 * Resultado determinístico de conversão monetária para moeda base do usuário.
 */
public record FxConversionResult(
        long baseAmountCents,
        BigDecimal fxRate,
        String baseCurrency
) {
}
