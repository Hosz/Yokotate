package com.kyofoundation.yokotate.modules.identity.support;

import com.kyofoundation.yokotate.common.config.JwtProperties;
import com.kyofoundation.yokotate.common.config.SecurityAppProperties;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * Construção segura do cookie HttpOnly; SameSite=Strict para transporte do Refresh Token (RF01).
 */
@Component
@RequiredArgsConstructor
public class RefreshCookieSupport {

    public static final String REFRESH_COOKIE_NAME = "yokotate_refresh_token";
    public static final String REFRESH_COOKIE_PATH = "/api/v1/auth";

    private final JwtProperties jwtProperties;
    private final SecurityAppProperties securityAppProperties;

    public ResponseCookie buildRefreshCookie(String rawRefreshToken, HttpServletRequest request) {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, rawRefreshToken)
                .httpOnly(true)
                .secure(shouldUseSecureFlag(request))
                .sameSite("Strict")
                .path(REFRESH_COOKIE_PATH)
                .maxAge(jwtProperties.refreshExpirationSeconds())
                .build();
    }

    public ResponseCookie buildClearRefreshCookie(HttpServletRequest request) {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(shouldUseSecureFlag(request))
                .sameSite("Strict")
                .path(REFRESH_COOKIE_PATH)
                .maxAge(0)
                .build();
    }

    private boolean shouldUseSecureFlag(HttpServletRequest request) {
        return securityAppProperties.requireHttps() || (request != null && request.isSecure());
    }
}
