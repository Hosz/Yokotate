package com.kyofoundation.yokotate.common.exception;

/**
 * Exceção de domínio para conflitos de estado, duplicidade ou concorrência otimista (HTTP 409).
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
