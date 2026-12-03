package com.kyofoundation.yokotate.modules.identity.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload de login por e-mail e senha (RF01).
 */
public record LoginRequest(
        @NotBlank(message = "O e-mail é obrigatório.")
        @Email(message = "Formato de e-mail inválido.")
        @Size(max = 255, message = "O e-mail excede o tamanho máximo permitido.")
        String email,

        @NotBlank(message = "A senha é obrigatória.")
        String password
) {
}
