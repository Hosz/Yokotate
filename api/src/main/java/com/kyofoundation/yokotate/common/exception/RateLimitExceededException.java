package com.kyofoundation.yokotate.common.exception;

import lombok.Getter;

/**
 * Exceção de domínio para bloqueio por excesso de requisições (HTTP 429).
 */
@Getter
public class RateLimitExceededException extends RuntimeException {

    private final long retryAfterSeconds;

    public RateLimitExceededException(String message, long retryAfterSeconds) {
        super(message);
        this.retryAfterSeconds = retryAfterSeconds;
    }
}
