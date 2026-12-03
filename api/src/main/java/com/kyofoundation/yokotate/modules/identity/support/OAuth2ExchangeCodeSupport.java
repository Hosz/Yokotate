package com.kyofoundation.yokotate.modules.identity.support;

import com.kyofoundation.yokotate.common.exception.UnauthorizedException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

/**
 * Gerencia códigos temporários de uso único (60s) para troca segura pós-callback OAuth2
 * sem vazar Access Token ou Refresh Token em query strings ou histórico do navegador.
 */
@Component
@RequiredArgsConstructor
public class OAuth2ExchangeCodeSupport {

    private static final String REDIS_PREFIX = "yokotate:v1:oauth2:exchange:";
    private static final Duration CODE_TTL = Duration.ofSeconds(60);

    private final StringRedisTemplate stringRedisTemplate;
    private final TokenHashSupport tokenHashSupport;

    public String issueOneTimeCode(UUID userId) {
        String rawCode = tokenHashSupport.generateOpaqueToken();
        String codeHash = tokenHashSupport.sha256Hex(rawCode);
        stringRedisTemplate.opsForValue().set(REDIS_PREFIX + codeHash, userId.toString(), CODE_TTL);
        return rawCode;
    }

    public UUID consumeOneTimeCode(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            throw new UnauthorizedException("Código de autenticação OAuth2 inválido ou expirado.");
        }
        String codeHash = tokenHashSupport.sha256Hex(rawCode.trim());
        String userIdRaw = stringRedisTemplate.opsForValue().getAndDelete(REDIS_PREFIX + codeHash);
        if (userIdRaw == null || userIdRaw.isBlank()) {
            throw new UnauthorizedException("Código de autenticação OAuth2 inválido ou expirado.");
        }
        try {
            return UUID.fromString(userIdRaw.trim());
        } catch (IllegalArgumentException ex) {
            throw new UnauthorizedException("Código de autenticação OAuth2 inválido.");
        }
    }
}
