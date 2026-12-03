package com.kyofoundation.yokotate.common.config;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Limites de requisições distribuídos no Redis para rotas sensíveis.
 */
@Validated
@ConfigurationProperties(prefix = "yokotate.rate-limit")
public record RateLimitProperties(
        @Positive int loginIpMaxAttempts,
        @Positive long loginIpWindowSeconds,
        @Positive int loginIdentityMaxAttempts,
        @Positive long loginIdentityWindowSeconds,
        @Positive int registerIpMaxAttempts,
        @Positive long registerIpWindowSeconds,
        @Positive int refreshIpMaxAttempts,
        @Positive long refreshIpWindowSeconds,
        @Positive int oauth2ExchangeIpMaxAttempts,
        @Positive long oauth2ExchangeIpWindowSeconds
) {
}
