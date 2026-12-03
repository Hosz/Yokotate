package com.kyofoundation.yokotate.modules.fx.validator;

import com.kyofoundation.yokotate.common.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Currency;
import java.util.Locale;
import java.util.Set;

/**
 * Valida pares de moedas ISO-4217, taxas positivas e allowlist anti-SSRF para PTAX.
 */
@Component
public class ExchangeRateValidator {

    private static final Set<String> ALLOWED_PTAX_HOSTS = Set.of("olinda.bcb.gov.br");

    public String normalizeAndValidateCurrency(String rawCurrency) {
        if (rawCurrency == null || rawCurrency.isBlank()) {
            throw new BadRequestException("O código da moeda é obrigatório.");
        }
        String normalized = rawCurrency.trim().toUpperCase(Locale.ROOT);
        if (!normalized.matches("^[A-Z]{3}$")) {
            throw new BadRequestException("Código de moeda ISO-4217 inválido.");
        }
        try {
            Currency.getInstance(normalized);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Código de moeda ISO-4217 desconhecido.");
        }
        return normalized;
    }

    public void validateDistinctCurrenciesAndRate(String fromCurrency, String toCurrency, BigDecimal rate) {
        if (fromCurrency.equals(toCurrency)) {
            throw new BadRequestException("As moedas de origem e destino devem ser distintas.");
        }
        if (rate == null || rate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("A taxa de câmbio deve ser estritamente positiva.");
        }
    }

    public URI validatePtaxBaseUri(String baseUrl) {
        URI uri;
        try {
            uri = URI.create(baseUrl.trim());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("URL base do serviço PTAX inválida.");
        }

        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (!"https".equalsIgnoreCase(scheme)
                || host == null
                || !ALLOWED_PTAX_HOSTS.contains(host.toLowerCase(Locale.ROOT))) {
            throw new BadRequestException("Host de cotação PTAX não autorizado pela política anti-SSRF.");
        }
        return uri;
    }
}
