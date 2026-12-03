package com.kyofoundation.yokotate.common.crypto;

/**
 * Exceção lançada quando a criptografia/descriptografia AES-256-GCM falha
 * (ex.: tag adulterada, AAD divergente ou chave incompatível).
 */
public class AesGcmEncryptionException extends RuntimeException {

    public AesGcmEncryptionException(String message, Throwable cause) {
        super(message, cause);
    }

    public AesGcmEncryptionException(String message) {
        super(message);
    }
}
