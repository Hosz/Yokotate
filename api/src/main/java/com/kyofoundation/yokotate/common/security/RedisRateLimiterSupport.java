package com.kyofoundation.yokotate.common.security;

import com.kyofoundation.yokotate.common.exception.RateLimitExceededException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Rate limiter distribuído atômico no Redis via Lua Script (previne race conditions entre INCR e EXPIRE).
 */
@Component
@RequiredArgsConstructor
public class RedisRateLimiterSupport {

    private static final String KEY_PREFIX = "yokotate:v1:ratelimit:";

    @SuppressWarnings("rawtypes")
    private static final DefaultRedisScript<List> INCREMENT_WITH_TTL_SCRIPT = createScript();

    private final StringRedisTemplate stringRedisTemplate;

    public void checkLimit(String scopeKey, int maxAttempts, long windowSeconds) {
        String redisKey = KEY_PREFIX + scopeKey;
        @SuppressWarnings("unchecked")
        List<Long> result = (List<Long>) stringRedisTemplate.execute(
                INCREMENT_WITH_TTL_SCRIPT,
                List.of(redisKey),
                String.valueOf(windowSeconds)
        );

        if (result == null || result.size() < 2) {
            return;
        }

        long currentCount = result.get(0);
        long ttlSeconds = Math.max(1L, result.get(1));

        if (currentCount > maxAttempts) {
            throw new RateLimitExceededException(
                    "Muitas tentativas em sequência. Aguarde antes de tentar novamente.",
                    ttlSeconds
            );
        }
    }

    @SuppressWarnings("rawtypes")
    private static DefaultRedisScript<List> createScript() {
        DefaultRedisScript<List> script = new DefaultRedisScript<>();
        script.setResultType(List.class);
        script.setScriptText("""
                local current = redis.call('INCR', KEYS[1])
                if current == 1 then
                    redis.call('EXPIRE', KEYS[1], tonumber(ARGV[1]))
                end
                local ttl = redis.call('TTL', KEYS[1])
                if ttl < 0 then
                    redis.call('EXPIRE', KEYS[1], tonumber(ARGV[1]))
                    ttl = tonumber(ARGV[1])
                end
                return {current, ttl}
                """);
        return script;
    }
}
