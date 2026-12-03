package com.kyofoundation.yokotate.modules.identity.mapper;

import com.kyofoundation.yokotate.modules.identity.dto.response.AuthResponse;
import com.kyofoundation.yokotate.modules.identity.dto.response.OAuth2ProvidersResponse;
import com.kyofoundation.yokotate.modules.identity.entity.RefreshToken;
import com.kyofoundation.yokotate.modules.identity.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/**
 * Mapper dedicado para tokens e respostas de autenticação.
 */
@Component
@RequiredArgsConstructor
public class AuthMapper {

    private final UserMapper userMapper;

    public RefreshToken toRefreshToken(
            User user,
            String tokenHash,
            UUID familyId,
            Instant expiresAt
    ) {
        return RefreshToken.builder()
                .user(user)
                .tokenHash(tokenHash)
                .familyId(familyId)
                .expiresAt(expiresAt)
                .build();
    }

    public AuthResponse toAuthResponse(String accessToken, long expiresInSeconds, User user) {
        return new AuthResponse(
                accessToken,
                "Bearer",
                expiresInSeconds,
                userMapper.toProfileResponse(user)
        );
    }

    public OAuth2ProvidersResponse toProvidersResponse(boolean googleEnabled) {
        return new OAuth2ProvidersResponse(googleEnabled);
    }
}
