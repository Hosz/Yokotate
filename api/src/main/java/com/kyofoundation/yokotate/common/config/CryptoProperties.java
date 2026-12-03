package com.kyofoundation.yokotate.common.config;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Propriedades de criptografia em repouso AES-256-GCM (RNF01).
 */
@Validated
@ConfigurationProperties(prefix = "yokotate.crypto")
public record CryptoProperties(
        String aesMasterKeyBase64,
        @Positive short keyVersion
) {
}
