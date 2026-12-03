package com.kyofoundation.yokotate.modules.identity.support;

import com.kyofoundation.yokotate.common.config.OAuth2AppProperties;
import com.kyofoundation.yokotate.common.security.OriginCsrfValidator;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;

/**
 * Configura o cliente OAuth2/OIDC do Google quando as credenciais estiverem definidas
 * e valida de forma fail-fast que a URI de callback pertence às origens autorizadas.
 */
@Configuration
@RequiredArgsConstructor
public class OAuth2ClientConfig {

    private final OAuth2AppProperties oAuth2AppProperties;
    private final OriginCsrfValidator originCsrfValidator;

    @PostConstruct
    void validateFrontendCallbackUri() {
        if (!originCsrfValidator.isAllowedOriginUri(oAuth2AppProperties.frontendCallbackUri())) {
            throw new IllegalStateException(
                    "yokotate.oauth2.frontend-callback-uri deve pertencer a uma origem autorizada em yokotate.cors.allowed-origins."
            );
        }
    }

    @Bean
    @ConditionalOnProperty(prefix = "yokotate.oauth2.google", name = "client-id")
    public ClientRegistrationRepository clientRegistrationRepository() {
        OAuth2AppProperties.GoogleProperties google = oAuth2AppProperties.google();
        if (google == null || !google.isConfigured()) {
            throw new IllegalStateException(
                    "Credenciais Google OAuth2 incompletas: informe GOOGLE_CLIENT_ID e GOOGLE_CLIENT_SECRET."
            );
        }

        ClientRegistration googleRegistration = ClientRegistration.withRegistrationId("google")
                .clientId(google.clientId().trim())
                .clientSecret(google.clientSecret().trim())
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .scope("openid", "profile", "email")
                .authorizationUri(google.authorizationUri())
                .tokenUri(google.tokenUri())
                .jwkSetUri(google.jwkSetUri())
                .userInfoUri(google.userInfoUri())
                .issuerUri(google.issuerUri())
                .userNameAttributeName("sub")
                .clientName("Google")
                .build();

        return new InMemoryClientRegistrationRepository(googleRegistration);
    }
}
