package com.kyofoundation.yokotate.modules.identity.validator;

import com.kyofoundation.yokotate.common.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasswordPolicyValidatorTest {

    private final PasswordPolicyValidator validator = new PasswordPolicyValidator();

    @Test
    void deveAceitarSenhaForteDentroDosLimites() {
        assertThatCode(() -> validator.validate("KyoTokyo!2026#", "alice@yokotate.dev"))
                .doesNotThrowAnyException();
    }

    @Test
    void deveRejeitarSenhasFracasOuAcimaDoLimiteSemTruncamentoSilencioso() {
        assertThatThrownBy(() -> validator.validate("Curta1!", "alice@yokotate.dev"))
                .isInstanceOf(BadRequestException.class);

        assertThatThrownBy(() -> validator.validate("semmaiuscula123!", "alice@yokotate.dev"))
                .isInstanceOf(BadRequestException.class);

        assertThatThrownBy(() -> validator.validate("SemNumeroAqui!!", "alice@yokotate.dev"))
                .isInstanceOf(BadRequestException.class);

        assertThatThrownBy(() -> validator.validate("SemEspecial1234", "alice@yokotate.dev"))
                .isInstanceOf(BadRequestException.class);

        assertThatThrownBy(() -> validator.validate("AliceSenhaForte123!", "alice@yokotate.dev"))
                .isInstanceOf(BadRequestException.class);

        String oversized = "A1!".repeat(45); // 135 caracteres (> 128)
        assertThatThrownBy(() -> validator.validate(oversized, "bob@yokotate.dev"))
                .isInstanceOf(BadRequestException.class);
    }
}
