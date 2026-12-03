package com.kyofoundation.yokotate.common.crypto;

import com.kyofoundation.yokotate.common.config.CryptoProperties;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.UUID;

/**
 * Serviço criptográfico AES-256-GCM para segredos em repouso (RNF01).
 * Utiliza IV único de 96 bits via SecureRandom, tag de 128 bits e AAD vinculando
 * tenant_id, resource_id e key_version para impedir troca de ciphertexts entre linhas ou tenants.
 */
@Service
public class AesGcmEncryptionService {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int KEY_LENGTH_BYTES = 32;
    private static final int IV_LENGTH_BYTES = 12;
    private static final int TAG_LENGTH_BITS = 128;
    private static final int TAG_LENGTH_BYTES = TAG_LENGTH_BITS / 8;

    private final SecretKey masterKey;
    private final short currentKeyVersion;
    private final SecureRandom secureRandom = new SecureRandom();

    public AesGcmEncryptionService(CryptoProperties cryptoProperties) {
        this.masterKey = decodeAndValidateKey(cryptoProperties.aesMasterKeyBase64());
        this.currentKeyVersion = cryptoProperties.keyVersion();
    }

    public EncryptedPayload encrypt(String plaintext, UUID tenantId, UUID resourceId) {
        if (resourceId == null) {
            throw new IllegalArgumentException("resourceId é obrigatório para compor o AAD.");
        }
        return encrypt(plaintext, tenantId, resourceId.toString());
    }

    public EncryptedPayload encrypt(String plaintext, UUID tenantId, String resourceId) {
        validateContext(tenantId, resourceId);
        if (plaintext == null) {
            throw new IllegalArgumentException("O conteúdo a ser criptografado não pode ser nulo.");
        }

        byte[] iv = new byte[IV_LENGTH_BYTES];
        secureRandom.nextBytes(iv);

        byte[] plaintextBytes = plaintext.getBytes(StandardCharsets.UTF_8);
        byte[] aadBytes = buildAad(tenantId, resourceId, currentKeyVersion);

        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            GCMParameterSpec parameterSpec = new GCMParameterSpec(TAG_LENGTH_BITS, iv);
            cipher.init(Cipher.ENCRYPT_MODE, masterKey, parameterSpec);
            cipher.updateAAD(aadBytes);
            byte[] encryptedBytes = cipher.doFinal(plaintextBytes);

            byte[] output = new byte[IV_LENGTH_BYTES + encryptedBytes.length];
            System.arraycopy(iv, 0, output, 0, IV_LENGTH_BYTES);
            System.arraycopy(encryptedBytes, 0, output, IV_LENGTH_BYTES, encryptedBytes.length);

            return new EncryptedPayload(Base64.getEncoder().encodeToString(output), currentKeyVersion);
        } catch (GeneralSecurityException ex) {
            throw new AesGcmEncryptionException("Falha ao criptografar dados sensíveis com AES-256-GCM.", ex);
        } finally {
            Arrays.fill(plaintextBytes, (byte) 0);
            Arrays.fill(aadBytes, (byte) 0);
        }
    }

    public String decrypt(String ciphertextBase64, short keyVersion, UUID tenantId, UUID resourceId) {
        if (resourceId == null) {
            throw new IllegalArgumentException("resourceId é obrigatório para validar o AAD.");
        }
        return decrypt(ciphertextBase64, keyVersion, tenantId, resourceId.toString());
    }

    public String decrypt(String ciphertextBase64, short keyVersion, UUID tenantId, String resourceId) {
        validateContext(tenantId, resourceId);
        if (ciphertextBase64 == null || ciphertextBase64.isBlank()) {
            throw new IllegalArgumentException("O texto cifrado é obrigatório.");
        }
        if (keyVersion != currentKeyVersion) {
            throw new AesGcmEncryptionException("Versão de chave criptográfica não suportada.");
        }

        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(ciphertextBase64.trim());
        } catch (IllegalArgumentException ex) {
            throw new AesGcmEncryptionException("Payload criptografado em Base64 inválido.", ex);
        }

        if (decoded.length < IV_LENGTH_BYTES + TAG_LENGTH_BYTES) {
            throw new AesGcmEncryptionException("Payload criptografado truncado ou inválido.");
        }

        byte[] iv = Arrays.copyOfRange(decoded, 0, IV_LENGTH_BYTES);
        byte[] cipherPayload = Arrays.copyOfRange(decoded, IV_LENGTH_BYTES, decoded.length);
        byte[] aadBytes = buildAad(tenantId, resourceId, keyVersion);
        byte[] decrypted = null;

        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            GCMParameterSpec parameterSpec = new GCMParameterSpec(TAG_LENGTH_BITS, iv);
            cipher.init(Cipher.DECRYPT_MODE, masterKey, parameterSpec);
            cipher.updateAAD(aadBytes);
            decrypted = cipher.doFinal(cipherPayload);
            return new String(decrypted, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException ex) {
            throw new AesGcmEncryptionException(
                    "Falha na verificação de autenticidade ou descriptografia AES-256-GCM.", ex
            );
        } finally {
            Arrays.fill(aadBytes, (byte) 0);
            if (decrypted != null) {
                Arrays.fill(decrypted, (byte) 0);
            }
        }
    }

    private SecretKey decodeAndValidateKey(String aesMasterKeyBase64) {
        if (aesMasterKeyBase64 == null || aesMasterKeyBase64.isBlank()) {
            throw new IllegalStateException(
                    "A chave mestra AES-256 (yokotate.crypto.aes-master-key-base64 / AES_MASTER_KEY_BASE64) deve ser configurada."
            );
        }

        byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(aesMasterKeyBase64.trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("A chave mestra AES-256 configurada não está em Base64 válido.", ex);
        }

        if (keyBytes.length != KEY_LENGTH_BYTES) {
            throw new IllegalStateException(
                    "A chave mestra AES-256 deve conter exatamente 32 bytes (256 bits) após decodificação Base64."
            );
        }

        return new SecretKeySpec(keyBytes, "AES");
    }

    private void validateContext(UUID tenantId, String resourceId) {
        if (tenantId == null) {
            throw new IllegalArgumentException("tenantId é obrigatório para compor o AAD.");
        }
        if (resourceId == null || resourceId.isBlank()) {
            throw new IllegalArgumentException("resourceId é obrigatório para compor o AAD.");
        }
    }

    private byte[] buildAad(UUID tenantId, String resourceId, short keyVersion) {
        return ("tenant=" + tenantId + "|resource=" + resourceId + "|v=" + keyVersion)
                .getBytes(StandardCharsets.UTF_8);
    }
}
