package com.kyofoundation.yokotate.common.security;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/**
 * Valida claims estruturais obrigatórias ('sub' como UUID e 'jti') e verifica
 * revogação imediata do Access Token no Redis (logout, detecção de roubo ou anonimização).
 */
@Component
@RequiredArgsConstructor
public class JwtTokenRevocationAndClaimsValidator implements OAuth2TokenValidator<Jwt> {

    public static final String JWT_BLACKLIST_PREFIX = "yokotate:v1:jwt-blacklist:";
    public static final String USER_REVOKED_BEFORE_PREFIX = "yokotate:v1:user-revoked-before:";

    private static final OAuth2Error INVALID_CLAIMS = new OAuth2Error(
            "invalid_token",
            "O token JWT não contém claims obrigatórias válidas.",
            null
    );

    private static final OAuth2Error REVOKED_TOKEN = new OAuth2Error(
            "invalid_token",
            "O token JWT foi revogado.",
            null
    );

    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        String subject = jwt.getSubject();
        String jti = jwt.getId();
        if (subject == null || subject.isBlank() || jti == null || jti.isBlank()) {
            return OAuth2TokenValidatorResult.failure(INVALID_CLAIMS);
        }

        UUID userId;
        try {
            userId = UUID.fromString(subject);
        } catch (IllegalArgumentException ex) {
            return OAuth2TokenValidatorResult.failure(INVALID_CLAIMS);
        }

        Boolean blacklisted = stringRedisTemplate.hasKey(JWT_BLACKLIST_PREFIX + jti);
        if (Boolean.TRUE.equals(blacklisted)) {
            return OAuth2TokenValidatorResult.failure(REVOKED_TOKEN);
        }

        String revokedBeforeRaw = stringRedisTemplate.opsForValue().get(USER_REVOKED_BEFORE_PREFIX + userId);
        if (revokedBeforeRaw != null) {
            try {
                Instant revokedBefore = Instant.ofEpochMilli(Long.parseLong(revokedBeforeRaw));
                Instant issuedAt = jwt.getIssuedAt();
                if (issuedAt == null || !issuedAt.isAfter(revokedBefore)) {
                    return OAuth2TokenValidatorResult.failure(REVOKED_TOKEN);
                }
            } catch (NumberFormatException ignored) {
                return OAuth2TokenValidatorResult.failure(REVOKED_TOKEN);
            }
        }

        return OAuth2TokenValidatorResult.success();
    }
}
