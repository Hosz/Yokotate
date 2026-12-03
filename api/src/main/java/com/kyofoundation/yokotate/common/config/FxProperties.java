package com.kyofoundation.yokotate.common.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Propriedades de câmbio e sincronização segura BCB PTAX (anti-SSRF).
 */
@Validated
@ConfigurationProperties(prefix = "yokotate.fx")
public record FxProperties(
        boolean ptaxEnabled,
        @NotBlank String bcbPtaxBaseUrl,
        @Positive int timeoutSeconds
) {
}
