package com.kyofoundation.yokotate.modules.fx.repository;

import com.kyofoundation.yokotate.modules.fx.entity.ExchangeRate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExchangeRateRepository extends JpaRepository<ExchangeRate, UUID> {

    Optional<ExchangeRate> findTopByFromCurrencyAndToCurrencyAndQuotedAtLessThanEqualOrderByQuotedAtDesc(
            String fromCurrency,
            String toCurrency,
            Instant quotedAt
    );

    Optional<ExchangeRate> findTopByFromCurrencyAndToCurrencyOrderByQuotedAtDesc(
            String fromCurrency,
            String toCurrency
    );

    List<ExchangeRate> findTop50ByOrderByQuotedAtDesc();
}
