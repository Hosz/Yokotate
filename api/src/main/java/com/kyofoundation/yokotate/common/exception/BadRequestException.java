package com.kyofoundation.yokotate.common.exception;

/**
 * Exceção de domínio para violação de regras de negócio ou parâmetros inválidos (HTTP 400).
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
