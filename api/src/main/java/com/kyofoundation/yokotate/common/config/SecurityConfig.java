package com.kyofoundation.yokotate.common.config;

import com.kyofoundation.yokotate.common.security.CorrelationIdFilter;
import com.kyofoundation.yokotate.common.security.JwtAudienceValidator;
import com.kyofoundation.yokotate.common.security.JwtTokenRevocationAndClaimsValidator;
import com.kyofoundation.yokotate.common.security.SecurityProblemResponseSupport;
import com.kyofoundation.yokotate.common.security.YokotateJwtAuthenticationConverter;
import com.kyofoundation.yokotate.modules.identity.support.OAuth2FailureHandler;
import com.kyofoundation.yokotate.modules.identity.support.OAuth2SuccessHandler;
import com.kyofoundation.yokotate.modules.identity.support.StatelessRedisOAuth2AuthorizationRequestRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.CrossOriginOpenerPolicyHeaderWriter;
import org.springframework.security.web.header.writers.CrossOriginResourcePolicyHeaderWriter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.util.matcher.AnyRequestMatcher;
import org.springframework.web.cors.CorsConfigurationSource;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Cadeia principal de segurança HTTP da API (deny-by-default, CORS restritivo,
 * Security Headers, JWT HS256 com revogação no Redis e OAuth2 Google com PKCE).
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private static final String API_CSP_POLICY =
            "default-src 'none'; frame-ancestors 'none'; base-uri 'none'; form-action 'none'";
    private static final String PERMISSIONS_POLICY =
            "geolocation=(), microphone=(), camera=(), payment=()";

    private final CorsConfigurationSupport corsConfigurationSupport;
    private final SecurityAppProperties securityAppProperties;
    private final JwtProperties jwtProperties;
    private final SecurityProblemResponseSupport securityProblemResponseSupport;

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtDecoder jwtDecoder,
            YokotateJwtAuthenticationConverter jwtAuthenticationConverter,
            ObjectProvider<ClientRegistrationRepository> clientRegistrationRepositoryProvider,
            StatelessRedisOAuth2AuthorizationRequestRepository oAuth2AuthorizationRequestRepository,
            OAuth2SuccessHandler oAuth2SuccessHandler,
            OAuth2FailureHandler oAuth2FailureHandler
    ) throws Exception {
        ClientRegistrationRepository clientRegistrationRepository = clientRegistrationRepositoryProvider.getIfAvailable();

        http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(headers -> {
                    headers
                            .contentTypeOptions(Customizer.withDefaults())
                            .frameOptions(frame -> frame.deny())
                            .cacheControl(Customizer.withDefaults())
                            .referrerPolicy(referrer -> referrer.policy(
                                    ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN
                            ))
                            .contentSecurityPolicy(csp -> csp.policyDirectives(API_CSP_POLICY))
                            .permissionsPolicyHeader(permissions -> permissions.policy(PERMISSIONS_POLICY))
                            .crossOriginOpenerPolicy(coop -> coop.policy(
                                    CrossOriginOpenerPolicyHeaderWriter.CrossOriginOpenerPolicy.SAME_ORIGIN
                            ))
                            .crossOriginResourcePolicy(corp -> corp.policy(
                                    CrossOriginResourcePolicyHeaderWriter.CrossOriginResourcePolicy.SAME_SITE
                            ));

                    if (securityAppProperties.requireHttps()) {
                        headers.httpStrictTransportSecurity(hsts -> hsts
                                .includeSubDomains(true)
                                .maxAgeInSeconds(31536000)
                        );
                    } else {
                        headers.httpStrictTransportSecurity(hsts -> hsts.disable());
                    }
                })
                .authorizeHttpRequests(auth -> {
                    auth
                            .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                            .requestMatchers(HttpMethod.POST,
                                    "/api/v1/auth/register",
                                    "/api/v1/auth/login",
                                    "/api/v1/auth/refresh",
                                    "/api/v1/auth/logout",
                                    "/api/v1/auth/oauth2/exchange"
                            ).permitAll()
                            .requestMatchers(HttpMethod.GET, "/api/v1/auth/oauth2/providers").permitAll();

                    if (clientRegistrationRepository != null) {
                        auth.requestMatchers("/oauth2/authorization/**", "/login/oauth2/code/**").permitAll();
                    }

                    auth.anyRequest().authenticated();
                })
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt
                                .decoder(jwtDecoder)
                                .jwtAuthenticationConverter(jwtAuthenticationConverter)
                        )
                        .authenticationEntryPoint(securityProblemResponseSupport)
                );

        if (clientRegistrationRepository != null) {
            DefaultOAuth2AuthorizationRequestResolver authorizationRequestResolver =
                    new DefaultOAuth2AuthorizationRequestResolver(
                            clientRegistrationRepository,
                            "/oauth2/authorization"
                    );
            authorizationRequestResolver.setAuthorizationRequestCustomizer(
                    OAuth2AuthorizationRequestCustomizers.withPkce()
            );

            http.oauth2Login(oauth2 -> oauth2
                    .authorizationEndpoint(authorization -> authorization
                            .authorizationRequestRepository(oAuth2AuthorizationRequestRepository)
                            .authorizationRequestResolver(authorizationRequestResolver)
                    )
                    .successHandler(oAuth2SuccessHandler)
                    .failureHandler(oAuth2FailureHandler)
            );
        }

        http.exceptionHandling(ex -> ex
                .defaultAuthenticationEntryPointFor(securityProblemResponseSupport, AnyRequestMatcher.INSTANCE)
                .authenticationEntryPoint(securityProblemResponseSupport)
                .accessDeniedHandler(securityProblemResponseSupport)
        );

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        return corsConfigurationSupport.buildCorsConfigurationSource();
    }

    @Bean
    public FilterRegistrationBean<CorrelationIdFilter> correlationIdFilterRegistration() {
        FilterRegistrationBean<CorrelationIdFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new CorrelationIdFilter());
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        registration.addUrlPatterns("/*");
        return registration;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    }

    @Bean
    public SecretKey jwtSecretKey() {
        String secret = jwtProperties.secret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "A chave JWT (yokotate.jwt.secret / JWT_SECRET) deve ser configurada com no mínimo 256 bits."
            );
        }

        String trimmed = secret.trim();
        byte[] keyBytes;
        if (trimmed.regionMatches(true, 0, "base64:", 0, 7)) {
            try {
                keyBytes = Base64.getDecoder().decode(trimmed.substring(7).trim());
            } catch (IllegalArgumentException ex) {
                throw new IllegalStateException("A chave JWT em Base64 configurada é inválida.", ex);
            }
        } else {
            keyBytes = trimmed.getBytes(StandardCharsets.UTF_8);
        }

        if (keyBytes.length < 32) {
            throw new IllegalStateException("A chave JWT deve conter pelo menos 256 bits (32 bytes).");
        }

        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }

    @Bean
    public JwtDecoder jwtDecoder(
            SecretKey jwtSecretKey,
            JwtTokenRevocationAndClaimsValidator tokenRevocationValidator
    ) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtSecretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        OAuth2TokenValidator<Jwt> validator = new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(),
                new JwtIssuerValidator(jwtProperties.issuer()),
                new JwtAudienceValidator(jwtProperties.audience()),
                tokenRevocationValidator
        );
        decoder.setJwtValidator(validator);
        return decoder;
    }
}
