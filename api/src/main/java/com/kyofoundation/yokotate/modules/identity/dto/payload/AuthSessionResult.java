package com.kyofoundation.yokotate.modules.identity.dto.payload;

import com.kyofoundation.yokotate.modules.identity.dto.response.AuthResponse;
import org.springframework.http.ResponseCookie;

/**
 * Payload interno de autenticação combinando resposta JSON e cookie HttpOnly de refresh.
 */
public record AuthSessionResult(
        AuthResponse response,
        ResponseCookie refreshCookie
) {
}
