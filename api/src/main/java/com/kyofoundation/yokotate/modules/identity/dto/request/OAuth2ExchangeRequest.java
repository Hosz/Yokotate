package com.kyofoundation.yokotate.modules.identity.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload para troca de código temporário de uso único obtido após callback OAuth2 (RF01).
 */
public record OAuth2ExchangeRequest(
        @NotBlank(message = "O código de troca OAuth2 é obrigatório.")
        @Size(max = 256, message = "Código de troca inválido.")
        String code
) {
}
