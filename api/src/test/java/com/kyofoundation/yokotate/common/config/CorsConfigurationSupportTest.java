package com.kyofoundation.yokotate.common.config;

import org.junit.jupiter.api.Test;
import org.springframework.web.cors.CorsConfigurationSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CorsConfigurationSupportTest {

    @Test
    void deveConstruirCorsQuandoConfiguracaoEhSegura() {
        CorsProperties corsProperties = new CorsProperties(
                List.of("http://localhost:5173", "https://app.yokotate.com"),
                List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"),
                List.of("Authorization", "Content-Type"),
                List.of("X-Correlation-ID"),
                true,
                3600L
        );
        CorsConfigurationSupport support = new CorsConfigurationSupport(
                corsProperties,
                new SecurityAppProperties(false)
        );

        CorsConfigurationSource source = support.buildCorsConfigurationSource();
        assertThat(source).isNotNull();
    }

    @Test
    void deveFalharQuandoOrigemContiverWildcard() {
        CorsProperties corsProperties = new CorsProperties(
                List.of("*"),
                List.of("GET", "POST"),
                List.of("Authorization", "Content-Type"),
                List.of("X-Correlation-ID"),
                true,
                3600L
        );
        CorsConfigurationSupport support = new CorsConfigurationSupport(
                corsProperties,
                new SecurityAppProperties(false)
        );

        assertThatThrownBy(support::buildCorsConfigurationSource)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("wildcard");
    }

    @Test
    void deveFalharQuandoOrigemUsarHttpEmProducao() {
        CorsProperties corsProperties = new CorsProperties(
                List.of("http://app.yokotate.com"),
                List.of("GET", "POST"),
                List.of("Authorization", "Content-Type"),
                List.of("X-Correlation-ID"),
                true,
                3600L
        );
        CorsConfigurationSupport support = new CorsConfigurationSupport(
                corsProperties,
                new SecurityAppProperties(true)
        );

        assertThatThrownBy(support::buildCorsConfigurationSource)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Esquema de origem CORS inválido");
    }

    @Test
    void deveFalharQuandoHeadersContiveremWildcard() {
        CorsProperties corsProperties = new CorsProperties(
                List.of("https://app.yokotate.com"),
                List.of("GET"),
                List.of("*"),
                List.of("X-Correlation-ID"),
                true,
                3600L
        );
        CorsConfigurationSupport support = new CorsConfigurationSupport(
                corsProperties,
                new SecurityAppProperties(true)
        );

        assertThatThrownBy(support::buildCorsConfigurationSource)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("allowedHeaders");
    }
}
