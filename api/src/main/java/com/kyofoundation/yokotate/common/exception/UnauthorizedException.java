package com.kyofoundation.yokotate.common.exception;

/**
 * Exceção de domínio para falhas de autenticação ou tokens inválidos/expirados (HTTP 401).
 */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
