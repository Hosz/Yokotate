package com.kyofoundation.yokotate.common.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Propriedades de login social OAuth2/OIDC (Google) sem exposição de tokens na URL.
 */
@Validated
@ConfigurationProperties(prefix = "yokotate.oauth2")
public record OAuth2AppProperties(
        @NotBlank String frontendCallbackUri,
        @Valid GoogleProperties google
) {
    public record GoogleProperties(
            String clientId,
            String clientSecret,
            @NotBlank String authorizationUri,
            @NotBlank String tokenUri,
            @NotBlank String jwkSetUri,
            @NotBlank String userInfoUri,
            @NotBlank String issuerUri
    ) {
        public boolean isConfigured() {
            return clientId != null && !clientId.isBlank()
                    && clientSecret != null && !clientSecret.isBlank();
        }
    }
}
