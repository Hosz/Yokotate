package com.kyofoundation.yokotate.modules.identity.dto.response;

/**
 * Resposta de autenticação contendo apenas o Access Token em memória (Refresh Token trafega em cookie HttpOnly).
 */
public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        UserProfileResponse user
) {
}
