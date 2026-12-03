package com.kyofoundation.yokotate.common.crypto;

import com.kyofoundation.yokotate.common.config.CryptoProperties;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AesGcmEncryptionServiceTest {

    private static final String TEST_KEY_BASE64 =
            Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8));

    private final AesGcmEncryptionService encryptionService =
            new AesGcmEncryptionService(new CryptoProperties(TEST_KEY_BASE64, (short) 1));

    @Test
    void deveCriptografarEDescriptografarComSucessoQuandoAadCoincide() {
        UUID tenantId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        String plaintext = "pluggy_refresh_secret_token_xyz_987";

        EncryptedPayload encrypted = encryptionService.encrypt(plaintext, tenantId, resourceId);

        assertThat(encrypted.keyVersion()).isEqualTo((short) 1);
        assertThat(encrypted.ciphertextBase64()).isNotBlank().isNotEqualTo(plaintext);

        String decrypted = encryptionService.decrypt(
                encrypted.ciphertextBase64(),
                encrypted.keyVersion(),
                tenantId,
                resourceId
        );
        assertThat(decrypted).isEqualTo(plaintext);
    }

    @Test
    void deveGerarIvUnicoACadaOperacaoDeCriptografia() {
        UUID tenantId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        String plaintext = "mesmo_segredo_bancario";

        EncryptedPayload first = encryptionService.encrypt(plaintext, tenantId, resourceId);
        EncryptedPayload second = encryptionService.encrypt(plaintext, tenantId, resourceId);

        assertThat(first.ciphertextBase64()).isNotEqualTo(second.ciphertextBase64());
        assertThat(encryptionService.decrypt(first.ciphertextBase64(), (short) 1, tenantId, resourceId))
                .isEqualTo(plaintext);
        assertThat(encryptionService.decrypt(second.ciphertextBase64(), (short) 1, tenantId, resourceId))
                .isEqualTo(plaintext);
    }

    @Test
    void deveFalharAoAdulterarTagOuCiphertext() {
        UUID tenantId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        EncryptedPayload encrypted = encryptionService.encrypt("segredo_critico", tenantId, resourceId);

        byte[] bytes = Base64.getDecoder().decode(encrypted.ciphertextBase64());
        bytes[bytes.length - 1] ^= 0x01; // adultera último byte (GCM authentication tag)
        String tampered = Base64.getEncoder().encodeToString(bytes);

        assertThatThrownBy(() -> encryptionService.decrypt(tampered, (short) 1, tenantId, resourceId))
                .isInstanceOf(AesGcmEncryptionException.class);
    }

    @Test
    void deveFalharQuandoAadDivergePorTrocaDeTenantOuRecurso() {
        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();
        UUID resource1 = UUID.randomUUID();
        UUID resource2 = UUID.randomUUID();

        EncryptedPayload encrypted = encryptionService.encrypt("credencial_tenant_a", tenantA, resource1);

        assertThatThrownBy(() ->
                encryptionService.decrypt(encrypted.ciphertextBase64(), (short) 1, tenantB, resource1)
        ).isInstanceOf(AesGcmEncryptionException.class);

        assertThatThrownBy(() ->
                encryptionService.decrypt(encrypted.ciphertextBase64(), (short) 1, tenantA, resource2)
        ).isInstanceOf(AesGcmEncryptionException.class);

        assertThatThrownBy(() ->
                encryptionService.decrypt(encrypted.ciphertextBase64(), (short) 2, tenantA, resource1)
        ).isInstanceOf(AesGcmEncryptionException.class);
    }

    @Test
    void deveRejeitarChaveMestraComTamanhoInvalidoNaInicializacao() {
        String shortKey = Base64.getEncoder().encodeToString("chave-curta".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> new AesGcmEncryptionService(new CryptoProperties(shortKey, (short) 1)))
                .isInstanceOf(IllegalStateException.class);

        assertThatThrownBy(() -> new AesGcmEncryptionService(new CryptoProperties(" ", (short) 1)))
                .isInstanceOf(IllegalStateException.class);
    }
}
