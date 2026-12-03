package com.kyofoundation.yokotate.common.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Propriedades de emissão e validação estrita de JWT.
 */
@Validated
@ConfigurationProperties(prefix = "yokotate.jwt")
public record JwtProperties(
        String secret,
        @NotBlank String issuer,
        @NotBlank String audience,
        @Positive long accessExpirationSeconds,
        @Positive long refreshExpirationSeconds
) {
}
