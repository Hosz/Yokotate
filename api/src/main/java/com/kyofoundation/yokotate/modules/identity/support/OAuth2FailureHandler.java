package com.kyofoundation.yokotate.modules.identity.support;

import com.kyofoundation.yokotate.common.config.OAuth2AppProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;

/**
 * Redireciona falhas do fluxo OAuth2 para o front-end com código genérico sem vazar detalhes internos.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2FailureHandler implements AuthenticationFailureHandler {

    private final OAuth2AppProperties oAuth2AppProperties;

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException {
        log.warn("Falha no callback OAuth2: {}", exception.getClass().getSimpleName());
        String redirectTarget = UriComponentsBuilder
                .fromUriString(oAuth2AppProperties.frontendCallbackUri())
                .queryParam("oauth_error", "oauth2_failed")
                .build()
                .toUriString();
        response.sendRedirect(redirectTarget);
    }
}
