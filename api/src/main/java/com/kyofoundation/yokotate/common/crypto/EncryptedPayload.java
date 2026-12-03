package com.kyofoundation.yokotate.common.crypto;

/**
 * Representa um segredo cifrado em repouso via AES-256-GCM com versão de chave (RNF01).
 */
public record EncryptedPayload(
        String ciphertextBase64,
        short keyVersion
) {
}
