package com.kyofoundation.yokotate.modules.fx.mapper;

import com.kyofoundation.yokotate.modules.fx.dto.response.ExchangeRateResponse;
import com.kyofoundation.yokotate.modules.fx.entity.ExchangeRate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

/**
 * Mapper dedicado entre entidade ExchangeRate e DTOs.
 */
@Component
public class ExchangeRateMapper {

    public ExchangeRate toEntity(
            String fromCurrency,
            String toCurrency,
            BigDecimal rate,
            String source,
            Instant quotedAt
    ) {
        return ExchangeRate.builder()
                .fromCurrency(fromCurrency)
                .toCurrency(toCurrency)
                .rate(rate.setScale(8, RoundingMode.HALF_UP))
                .source(source)
                .quotedAt(quotedAt)
                .build();
    }

    public ExchangeRateResponse toResponse(ExchangeRate entity) {
        return new ExchangeRateResponse(
                entity.getId(),
                entity.getFromCurrency(),
                entity.getToCurrency(),
                entity.getRate(),
                entity.getSource(),
                entity.getQuotedAt()
        );
    }
}
