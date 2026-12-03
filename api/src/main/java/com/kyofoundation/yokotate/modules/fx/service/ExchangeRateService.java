package com.kyofoundation.yokotate.modules.fx.service;

import com.kyofoundation.yokotate.modules.fx.dto.payload.FxConversionResult;
import com.kyofoundation.yokotate.modules.fx.dto.request.CreateExchangeRateRequest;
import com.kyofoundation.yokotate.modules.fx.dto.response.ExchangeRateResponse;
import com.kyofoundation.yokotate.modules.fx.entity.ExchangeRate;
import com.kyofoundation.yokotate.modules.fx.finder.ExchangeRateFinder;
import com.kyofoundation.yokotate.modules.fx.mapper.ExchangeRateMapper;
import com.kyofoundation.yokotate.modules.fx.repository.ExchangeRateRepository;
import com.kyofoundation.yokotate.modules.fx.support.BcbPtaxClient;
import com.kyofoundation.yokotate.modules.fx.support.FxArithmeticSupport;
import com.kyofoundation.yokotate.modules.fx.validator.ExchangeRateValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

/**
 * Orquestração de registro, consulta e conversão determinística de moedas (B2.T2.3).
 */
@Service
@RequiredArgsConstructor
public class ExchangeRateService {

    private final ExchangeRateRepository exchangeRateRepository;
    private final ExchangeRateFinder exchangeRateFinder;
    private final ExchangeRateValidator exchangeRateValidator;
    private final ExchangeRateMapper exchangeRateMapper;
    private final FxArithmeticSupport fxArithmeticSupport;
    private final BcbPtaxClient bcbPtaxClient;

    @Transactional
    public ExchangeRateResponse registerManualRate(CreateExchangeRateRequest request) {
        String from = exchangeRateValidator.normalizeAndValidateCurrency(request.fromCurrency());
        String to = exchangeRateValidator.normalizeAndValidateCurrency(request.toCurrency());
        exchangeRateValidator.validateDistinctCurrenciesAndRate(from, to, request.rate());

        Instant quotedAt = request.quotedAt() != null ? request.quotedAt() : Instant.now();
        ExchangeRate saved = exchangeRateRepository.save(
                exchangeRateMapper.toEntity(from, to, request.rate(), "MANUAL", quotedAt)
        );
        return exchangeRateMapper.toResponse(saved);
    }

    @Transactional
    public ExchangeRateResponse syncFromBcbPtax(String rawCurrency) {
        String from = exchangeRateValidator.normalizeAndValidateCurrency(rawCurrency);
        BigDecimal rate = bcbPtaxClient.fetchLatestPurchaseRateToBrl(from);
        exchangeRateValidator.validateDistinctCurrenciesAndRate(from, "BRL", rate);

        ExchangeRate saved = exchangeRateRepository.save(
                exchangeRateMapper.toEntity(from, "BRL", rate, "BCB_PTAX", Instant.now())
        );
        return exchangeRateMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ExchangeRateResponse> listRecentRates() {
        return exchangeRateFinder.findRecentRates().stream()
                .map(exchangeRateMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public FxConversionResult convertToBaseCurrency(
            long originalAmountCents,
            String rawFromCurrency,
            String rawToCurrency,
            Instant referenceAt
    ) {
        String from = exchangeRateValidator.normalizeAndValidateCurrency(rawFromCurrency);
        String to = exchangeRateValidator.normalizeAndValidateCurrency(rawToCurrency);

        if (from.equals(to)) {
            return new FxConversionResult(
                    originalAmountCents,
                    BigDecimal.ONE.setScale(8, RoundingMode.HALF_UP),
                    to
            );
        }

        ExchangeRate effectiveRate = exchangeRateFinder.findEffectiveRate(from, to, referenceAt);
        long baseAmountCents = fxArithmeticSupport.convertCents(originalAmountCents, effectiveRate.getRate());
        return new FxConversionResult(baseAmountCents, effectiveRate.getRate(), to);
    }
}
