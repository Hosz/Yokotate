package com.kyofoundation.yokotate.common.logging;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SensitiveDataMaskingConverterTest {

    @Test
    void deveMascararBearerJwtSenhaECredenciaisEmLogs() {
        String raw = "Header Authorization: Bearer abcdef1234567890 "
                + "Standalone Bearer xyzToken987654321 "
                + "jwt=eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxMjM0NTY3ODkwIn0.signaturePart123 "
                + "{\"password\":\"MinhaSenhaForte!123\",\"encrypted_credentials\":\"ciphertextBase64==\"}";

        String masked = SensitiveDataMaskingConverter.mask(raw);

        assertThat(masked)
                .doesNotContain("abcdef1234567890")
                .doesNotContain("xyzToken987654321")
                .doesNotContain("MinhaSenhaForte!123")
                .doesNotContain("ciphertextBase64==")
                .doesNotContain("eyJhbGciOiJIUzI1NiJ9")
                .contains("Authorization: ***REDACTED***")
                .contains("Bearer ***REDACTED***")
                .contains("jwt=***JWT_REDACTED***")
                .contains("\"password\":***REDACTED***")
                .contains("\"encrypted_credentials\":***REDACTED***");
    }
}
