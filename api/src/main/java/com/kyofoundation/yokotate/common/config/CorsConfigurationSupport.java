package com.kyofoundation.yokotate.common.config;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.net.URI;
import java.util.List;

/**
 * Constrói e valida de forma fail-fast a política restritiva de CORS da API.
 */
@Component
@RequiredArgsConstructor
public class CorsConfigurationSupport {

    private final CorsProperties corsProperties;
    private final SecurityAppProperties securityAppProperties;

    public CorsConfigurationSource buildCorsConfigurationSource() {
        List<String> origins = sanitizeList(corsProperties.allowedOrigins());
        validateOrigins(origins, corsProperties.allowCredentials(), securityAppProperties.requireHttps());

        List<String> methods = sanitizeList(corsProperties.allowedMethods());
        List<String> headers = sanitizeList(corsProperties.allowedHeaders());
        List<String> exposedHeaders = sanitizeList(corsProperties.exposedHeaders());

        validateNoWildcardWithCredentials(methods, "allowedMethods");
        validateNoWildcardWithCredentials(headers, "allowedHeaders");

        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(origins);
        configuration.setAllowedMethods(methods);
        configuration.setAllowedHeaders(headers);
        configuration.setExposedHeaders(exposedHeaders);
        configuration.setAllowCredentials(corsProperties.allowCredentials());
        configuration.setMaxAge(corsProperties.maxAgeSeconds());

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }

    private List<String> sanitizeList(List<String> values) {
        if (values == null) {
            return List.of();
        }
        return values.stream()
                .map(String::trim)
                .filter(item -> !item.isBlank())
                .toList();
    }

    private void validateOrigins(List<String> origins, boolean allowCredentials, boolean requireHttps) {
        if (origins.isEmpty()) {
            throw new IllegalStateException("yokotate.cors.allowed-origins não pode estar vazio.");
        }

        for (String origin : origins) {
            if ("*".equals(origin) || origin.contains("*")) {
                throw new IllegalStateException(
                        "Origem CORS com wildcard é proibida ('" + origin + "'), especialmente com allowCredentials=" + allowCredentials
                );
            }

            URI uri = URI.create(origin);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null || host == null) {
                throw new IllegalStateException("Origem CORS inválida: " + origin);
            }

            boolean validScheme = requireHttps ? "https".equalsIgnoreCase(scheme)
                    : ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme));
            if (!validScheme) {
                throw new IllegalStateException(
                        "Esquema de origem CORS inválido para o perfil atual: " + origin
                );
            }

            if ((uri.getPath() != null && !uri.getPath().isEmpty())
                    || uri.getQuery() != null
                    || uri.getFragment() != null) {
                throw new IllegalStateException("Origem CORS não deve conter path, query ou fragmento: " + origin);
            }
        }
    }

    private void validateNoWildcardWithCredentials(List<String> values, String fieldName) {
        if (values.isEmpty()) {
            throw new IllegalStateException("yokotate.cors." + fieldName + " não pode estar vazio.");
        }
        if (values.stream().anyMatch("*"::equals)) {
            throw new IllegalStateException("yokotate.cors." + fieldName + " não deve utilizar wildcard '*'.");
        }
    }
}
