package com.kyofoundation.yokotate.modules.identity.support;

import com.kyofoundation.yokotate.common.config.SecurityAppProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Repositório stateless (Redis + cookie HttpOnly vinculado) para requisições de autorização OAuth2.
 * Preserva state, nonce OIDC e code_verifier PKCE sem depender de HttpSession, prevenindo Login CSRF.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StatelessRedisOAuth2AuthorizationRequestRepository
        implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {

    private static final String REDIS_PREFIX = "yokotate:v1:oauth2:auth-req:";
    private static final String TX_COOKIE_NAME = "yokotate_oauth2_tx";
    private static final Duration AUTH_REQUEST_TTL = Duration.ofMinutes(5);

    private final StringRedisTemplate stringRedisTemplate;
    private final TokenHashSupport tokenHashSupport;
    private final SecurityAppProperties securityAppProperties;
    private final JsonMapper jsonMapper;

    @Override
    public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest request) {
        String state = request.getParameter("state");
        String txSecret = extractTxCookie(request);
        if (state == null || state.isBlank() || txSecret == null || txSecret.isBlank()) {
            return null;
        }

        String rawPayload = stringRedisTemplate.opsForValue().get(buildRedisKey(state));
        return deserializeIfMatching(rawPayload, txSecret);
    }

    @Override
    public void saveAuthorizationRequest(
            OAuth2AuthorizationRequest authorizationRequest,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        if (authorizationRequest == null) {
            clearTxCookie(request, response);
            return;
        }

        String state = authorizationRequest.getState();
        if (state == null || state.isBlank()) {
            throw new IllegalStateException("OAuth2AuthorizationRequest sem parâmetro state.");
        }

        String txSecret = tokenHashSupport.generateOpaqueToken();
        String txSecretHash = tokenHashSupport.sha256Hex(txSecret);

        PendingAuthorizationState pendingState = new PendingAuthorizationState(
                txSecretHash,
                authorizationRequest.getAuthorizationUri(),
                authorizationRequest.getClientId(),
                authorizationRequest.getRedirectUri(),
                new LinkedHashSet<>(authorizationRequest.getScopes()),
                state,
                toStringMap(authorizationRequest.getAdditionalParameters()),
                toStringMap(authorizationRequest.getAttributes())
        );

        try {
            String json = jsonMapper.writeValueAsString(pendingState);
            stringRedisTemplate.opsForValue().set(buildRedisKey(state), json, AUTH_REQUEST_TTL);
        } catch (JacksonException ex) {
            throw new IllegalStateException("Falha ao serializar estado OAuth2 no Redis.", ex);
        }

        ResponseCookie cookie = ResponseCookie.from(TX_COOKIE_NAME, txSecret)
                .httpOnly(true)
                .secure(shouldUseSecureFlag(request))
                .sameSite("Lax")
                .path("/")
                .maxAge(AUTH_REQUEST_TTL)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        String state = request.getParameter("state");
        String txSecret = extractTxCookie(request);
        clearTxCookie(request, response);

        if (state == null || state.isBlank() || txSecret == null || txSecret.isBlank()) {
            return null;
        }

        String rawPayload = stringRedisTemplate.opsForValue().getAndDelete(buildRedisKey(state));
        return deserializeIfMatching(rawPayload, txSecret);
    }

    private OAuth2AuthorizationRequest deserializeIfMatching(String rawPayload, String txSecret) {
        if (rawPayload == null || rawPayload.isBlank()) {
            return null;
        }

        PendingAuthorizationState pendingState;
        try {
            pendingState = jsonMapper.readValue(rawPayload, PendingAuthorizationState.class);
        } catch (JacksonException ex) {
            log.warn("Falha ao deserializar estado OAuth2 no Redis.");
            return null;
        }

        String candidateHash = tokenHashSupport.sha256Hex(txSecret);
        if (!MessageDigest.isEqual(
                pendingState.txSecretHash().getBytes(StandardCharsets.UTF_8),
                candidateHash.getBytes(StandardCharsets.UTF_8))) {
            return null;
        }

        return OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri(pendingState.authorizationUri())
                .clientId(pendingState.clientId())
                .redirectUri(pendingState.redirectUri())
                .scopes(pendingState.scopes())
                .state(pendingState.state())
                .additionalParameters(new HashMap<>(pendingState.additionalParameters()))
                .attributes(new HashMap<>(pendingState.attributes()))
                .build();
    }

    private String buildRedisKey(String state) {
        return REDIS_PREFIX + tokenHashSupport.sha256Hex(state);
    }

    private String extractTxCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (TX_COOKIE_NAME.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private void clearTxCookie(HttpServletRequest request, HttpServletResponse response) {
        ResponseCookie cleared = ResponseCookie.from(TX_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(shouldUseSecureFlag(request))
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cleared.toString());
    }

    private boolean shouldUseSecureFlag(HttpServletRequest request) {
        return securityAppProperties.requireHttps() || (request != null && request.isSecure());
    }

    private Map<String, String> toStringMap(Map<String, Object> source) {
        Map<String, String> result = new HashMap<>();
        if (source == null) {
            return result;
        }
        for (Map.Entry<String, Object> entry : source.entrySet()) {
            if (entry.getValue() instanceof String strValue) {
                result.put(entry.getKey(), strValue);
            }
        }
        return result;
    }

    public record PendingAuthorizationState(
            String txSecretHash,
            String authorizationUri,
            String clientId,
            String redirectUri,
            Set<String> scopes,
            String state,
            Map<String, String> additionalParameters,
            Map<String, String> attributes
    ) {
    }
}
