package com.kyofoundation.yokotate.modules.fx.support;

import com.kyofoundation.yokotate.common.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Aritmética determinística de conversão cambial sobre valores inteiros em centavos.
 */
@Component
public class FxArithmeticSupport {

    public long convertCents(long originalAmountCents, BigDecimal rate) {
        if (originalAmountCents <= 0) {
            throw new BadRequestException("O valor monetário para conversão deve ser positivo.");
        }
        if (rate == null || rate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("A taxa de câmbio deve ser positiva.");
        }

        BigDecimal converted = BigDecimal.valueOf(originalAmountCents)
                .multiply(rate)
                .setScale(0, RoundingMode.HALF_UP);

        long result;
        try {
            result = converted.longValueExact();
        } catch (ArithmeticException ex) {
            throw new BadRequestException("Valor convertido excede o limite numérico permitido.");
        }

        if (result <= 0) {
            throw new BadRequestException("O valor convertido resultou em zero centavos.");
        }
        return result;
    }
}
