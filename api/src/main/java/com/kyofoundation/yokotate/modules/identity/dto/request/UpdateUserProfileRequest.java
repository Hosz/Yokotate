package com.kyofoundation.yokotate.modules.identity.dto.request;

import com.kyofoundation.yokotate.modules.identity.enums.CycleMode;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * Atualização controlada de preferências do perfil do usuário autenticado.
 */
public record UpdateUserProfileRequest(
        @Size(min = 2, max = 120, message = "O nome de exibição deve ter entre 2 e 120 caracteres.")
        String displayName,

        @Size(min = 3, max = 3, message = "A moeda base deve seguir o código ISO-4217 de 3 letras.")
        String baseCurrency,

        CycleMode preferredCycleMode,

        @Min(value = 0, message = "A renda mensal esperada não pode ser negativa.")
        Long expectedMonthlyIncomeCents,

        Boolean autoApproveEnabled,

        @Size(max = 64, message = "O fuso horário excede o tamanho máximo permitido.")
        String timezone
) {
}
