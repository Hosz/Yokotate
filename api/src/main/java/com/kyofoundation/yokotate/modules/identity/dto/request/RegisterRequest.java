package com.kyofoundation.yokotate.modules.identity.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload de registro de conta local por e-mail e senha (RF01).
 */
public record RegisterRequest(
        @NotBlank(message = "O e-mail é obrigatório.")
        @Email(message = "Formato de e-mail inválido.")
        @Size(max = 255, message = "O e-mail excede o tamanho máximo permitido.")
        String email,

        @NotBlank(message = "A senha é obrigatória.")
        String password,

        @NotBlank(message = "O nome de exibição é obrigatório.")
        @Size(min = 2, max = 120, message = "O nome de exibição deve ter entre 2 e 120 caracteres.")
        String displayName,

        @Size(max = 64, message = "O fuso horário excede o tamanho máximo permitido.")
        String timezone,

        @Size(min = 3, max = 3, message = "A moeda base deve seguir o código ISO-4217 de 3 letras.")
        String baseCurrency
) {
}
