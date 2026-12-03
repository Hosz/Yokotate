package com.kyofoundation.yokotate.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propriedades gerais de endurecimento HTTP/HTTPS da aplicação.
 */
@ConfigurationProperties(prefix = "yokotate.security")
public record SecurityAppProperties(
        boolean requireHttps
) {
}
