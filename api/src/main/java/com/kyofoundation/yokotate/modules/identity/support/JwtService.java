package com.kyofoundation.yokotate.modules.identity.support;

import com.kyofoundation.yokotate.common.config.JwtProperties;
import com.kyofoundation.yokotate.common.security.JwtTokenRevocationAndClaimsValidator;
import com.kyofoundation.yokotate.modules.identity.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Emissão, revogação por JTI e invalidação em massa no Redis para Access Tokens JWT (RF01).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final JwtDecoder jwtDecoder;
    private final JwtProperties jwtProperties;
    private final StringRedisTemplate stringRedisTemplate;

    public IssuedAccessToken issueAccessToken(User user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(jwtProperties.accessExpirationSeconds());
        String jti = UUID.randomUUID().toString();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(jwtProperties.issuer())
                .audience(List.of(jwtProperties.audience()))
                .subject(user.getId().toString())
                .id(jti)
                .issuedAt(now)
                .notBefore(now)
                .expiresAt(expiresAt)
                .claim("email", user.getEmail())
                .claim("name", user.getDisplayName())
                .build();

        String tokenValue = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedAccessToken(tokenValue, jti, expiresAt, jwtProperties.accessExpirationSeconds());
    }

    public void blacklistAccessTokenIfValid(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return;
        }
        String rawToken = authorizationHeader.substring(7).trim();
        if (rawToken.isEmpty()) {
            return;
        }
        try {
            Jwt jwt = jwtDecoder.decode(rawToken);
            String jti = jwt.getId();
            Instant expiresAt = jwt.getExpiresAt();
            if (jti != null && expiresAt != null) {
                Duration remainingTtl = Duration.between(Instant.now(), expiresAt);
                if (!remainingTtl.isNegative() && !remainingTtl.isZero()) {
                    stringRedisTemplate.opsForValue().set(
                            JwtTokenRevocationAndClaimsValidator.JWT_BLACKLIST_PREFIX + jti,
                            "revoked",
                            remainingTtl
                    );
                }
            }
        } catch (JwtException ex) {
            log.debug("Ignorando Access Token já expirado ou inválido durante logout.");
        }
    }

    public void revokeAllUserAccessTokens(UUID userId) {
        stringRedisTemplate.opsForValue().set(
                JwtTokenRevocationAndClaimsValidator.USER_REVOKED_BEFORE_PREFIX + userId,
                String.valueOf(Instant.now().toEpochMilli()),
                Duration.ofSeconds(jwtProperties.accessExpirationSeconds())
        );
    }

    public record IssuedAccessToken(
            String token,
            String jti,
            Instant expiresAt,
            long expiresInSeconds
    ) {
    }
}
