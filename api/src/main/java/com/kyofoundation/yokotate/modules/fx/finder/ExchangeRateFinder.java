package com.kyofoundation.yokotate.modules.fx.finder;

import com.kyofoundation.yokotate.common.exception.BadRequestException;
import com.kyofoundation.yokotate.modules.fx.entity.ExchangeRate;
import com.kyofoundation.yokotate.modules.fx.repository.ExchangeRateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/**
 * Finder dedicado para consultas de cotações cambiais determinísticas.
 */
@Component
@RequiredArgsConstructor
public class ExchangeRateFinder {

    private final ExchangeRateRepository exchangeRateRepository;

    public ExchangeRate findEffectiveRate(String fromCurrency, String toCurrency, Instant referenceAt) {
        return exchangeRateRepository
                .findTopByFromCurrencyAndToCurrencyAndQuotedAtLessThanEqualOrderByQuotedAtDesc(
                        fromCurrency, toCurrency, referenceAt
                )
                .or(() -> exchangeRateRepository
                        .findTopByFromCurrencyAndToCurrencyOrderByQuotedAtDesc(fromCurrency, toCurrency))
                .orElseThrow(() -> new BadRequestException(
                        "Cotação de câmbio não encontrada para o par " + fromCurrency + "/" + toCurrency + "."
                ));
    }

    public List<ExchangeRate> findRecentRates() {
        return exchangeRateRepository.findTop50ByOrderByQuotedAtDesc();
    }
}
