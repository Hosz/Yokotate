package com.kyofoundation.yokotate.modules.identity.support;

import com.kyofoundation.yokotate.common.config.RateLimitProperties;
import com.kyofoundation.yokotate.common.security.RedisRateLimiterSupport;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Políticas de rate limit distribuído no Redis para rotas de autenticação (anti-brute-force).
 */
@Component
@RequiredArgsConstructor
public class AuthRateLimitSupport {

    private final RedisRateLimiterSupport redisRateLimiterSupport;
    private final RateLimitProperties rateLimitProperties;
    private final TokenHashSupport tokenHashSupport;

    public void checkLoginLimit(HttpServletRequest request, String normalizedEmail) {
        String ipKey = "auth:login:ip:" + resolveClientIp(request);
        redisRateLimiterSupport.checkLimit(
                ipKey,
                rateLimitProperties.loginIpMaxAttempts(),
                rateLimitProperties.loginIpWindowSeconds()
        );

        String identityKey = "auth:login:id:" + tokenHashSupport.sha256Hex(normalizedEmail);
        redisRateLimiterSupport.checkLimit(
                identityKey,
                rateLimitProperties.loginIdentityMaxAttempts(),
                rateLimitProperties.loginIdentityWindowSeconds()
        );
    }

    public void checkRegisterLimit(HttpServletRequest request) {
        String ipKey = "auth:register:ip:" + resolveClientIp(request);
        redisRateLimiterSupport.checkLimit(
                ipKey,
                rateLimitProperties.registerIpMaxAttempts(),
                rateLimitProperties.registerIpWindowSeconds()
        );
    }

    public void checkRefreshLimit(HttpServletRequest request) {
        String ipKey = "auth:refresh:ip:" + resolveClientIp(request);
        redisRateLimiterSupport.checkLimit(
                ipKey,
                rateLimitProperties.refreshIpMaxAttempts(),
                rateLimitProperties.refreshIpWindowSeconds()
        );
    }

    public void checkOAuth2ExchangeLimit(HttpServletRequest request) {
        String ipKey = "auth:oauth2-exchange:ip:" + resolveClientIp(request);
        redisRateLimiterSupport.checkLimit(
                ipKey,
                rateLimitProperties.oauth2ExchangeIpMaxAttempts(),
                rateLimitProperties.oauth2ExchangeIpWindowSeconds()
        );
    }

    private String resolveClientIp(HttpServletRequest request) {
        String remoteAddr = request != null ? request.getRemoteAddr() : null;
        if (remoteAddr == null || remoteAddr.isBlank()) {
            return "unknown";
        }
        return remoteAddr.trim();
    }
}
