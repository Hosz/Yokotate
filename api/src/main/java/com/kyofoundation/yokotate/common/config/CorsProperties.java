package com.kyofoundation.yokotate.common.config;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

/**
 * Propriedades tipadas para configuração restritiva de CORS.
 */
@Validated
@ConfigurationProperties(prefix = "yokotate.cors")
public record CorsProperties(
        List<String> allowedOrigins,
        List<String> allowedMethods,
        List<String> allowedHeaders,
        List<String> exposedHeaders,
        boolean allowCredentials,
        @Positive long maxAgeSeconds
) {
}
