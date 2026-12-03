package com.kyofoundation.yokotate.modules.fx.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Representação de taxa de câmbio persistida.
 */
public record ExchangeRateResponse(
        UUID id,
        String fromCurrency,
        String toCurrency,
        BigDecimal rate,
        String source,
        Instant quotedAt
) {
}
