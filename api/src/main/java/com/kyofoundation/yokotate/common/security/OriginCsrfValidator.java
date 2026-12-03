package com.kyofoundation.yokotate.common.security;

import com.kyofoundation.yokotate.common.config.CorsProperties;
import com.kyofoundation.yokotate.common.exception.ForbiddenException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.List;
import java.util.Locale;

/**
 * Validação estrita de Origin / Referer contra CSRF em endpoints baseados em cookie HttpOnly
 * (/api/v1/auth/refresh e /api/v1/auth/logout).
 */
@Component
@RequiredArgsConstructor
public class OriginCsrfValidator {

    private final CorsProperties corsProperties;

    public void validateSameOriginRequest(HttpServletRequest request) {
        String candidateOrigin = extractOriginHeader(request);
        if (candidateOrigin == null || candidateOrigin.isBlank()) {
            throw new ForbiddenException("Cabeçalho Origin ou Referer obrigatório para esta operação.");
        }

        String normalizedCandidate = normalizeOrigin(candidateOrigin);
        if (normalizedCandidate == null) {
            throw new ForbiddenException("Origem da requisição inválida.");
        }

        List<String> allowedOrigins = corsProperties.allowedOrigins() == null
                ? List.of()
                : corsProperties.allowedOrigins();

        boolean allowed = allowedOrigins.stream()
                .map(this::normalizeOrigin)
                .anyMatch(normalized -> normalized != null && normalized.equals(normalizedCandidate));

        if (!allowed) {
            throw new ForbiddenException("Origem não autorizada para esta operação.");
        }
    }

    public boolean isAllowedOriginUri(String targetUri) {
        String normalizedTarget = normalizeOrigin(targetUri);
        if (normalizedTarget == null || corsProperties.allowedOrigins() == null) {
            return false;
        }
        return corsProperties.allowedOrigins().stream()
                .map(this::normalizeOrigin)
                .anyMatch(normalized -> normalized != null && normalized.equals(normalizedTarget));
    }

    private String extractOriginHeader(HttpServletRequest request) {
        String origin = request.getHeader(HttpHeaders.ORIGIN);
        if (origin != null && !origin.isBlank()) {
            return origin;
        }
        return request.getHeader(HttpHeaders.REFERER);
    }

    private String normalizeOrigin(String rawUri) {
        if (rawUri == null || rawUri.isBlank()) {
            return null;
        }
        try {
            URI uri = URI.create(rawUri.trim());
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null || host == null) {
                return null;
            }
            int port = uri.getPort();
            String normalizedScheme = scheme.toLowerCase(Locale.ROOT);
            String normalizedHost = host.toLowerCase(Locale.ROOT);
            if (port == -1
                    || ("http".equals(normalizedScheme) && port == 80)
                    || ("https".equals(normalizedScheme) && port == 443)) {
                return normalizedScheme + "://" + normalizedHost;
            }
            return normalizedScheme + "://" + normalizedHost + ":" + port;
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
