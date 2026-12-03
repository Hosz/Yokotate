package com.kyofoundation.yokotate.common.exception;

/**
 * Exceção de domínio quando um recurso solicitado não existe ou não pertence ao tenant (HTTP 404).
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
