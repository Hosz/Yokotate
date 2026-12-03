package com.kyofoundation.yokotate.common.exception;

/**
 * Exceção de domínio para tentativas de acesso sem permissão ou isolamento de tenant violado (HTTP 403).
 */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
