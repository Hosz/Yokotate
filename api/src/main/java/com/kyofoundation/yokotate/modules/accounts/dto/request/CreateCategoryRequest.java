package com.kyofoundation.yokotate.modules.accounts.dto.request;

import com.kyofoundation.yokotate.modules.accounts.enums.EnvelopeBucket;
import com.kyofoundation.yokotate.modules.accounts.enums.UrbanBuildingType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Payload de criação de categoria customizada do tenant.
 */
public record CreateCategoryRequest(
        @NotBlank(message = "O nome da categoria é obrigatório.")
        @Size(min = 2, max = 80, message = "O nome da categoria deve ter entre 2 e 80 caracteres.")
        String name,

        @NotNull(message = "O envelope mestre da categoria é obrigatório.")
        EnvelopeBucket envelopeBucket,

        UrbanBuildingType urbanBuildingType
) {
}
