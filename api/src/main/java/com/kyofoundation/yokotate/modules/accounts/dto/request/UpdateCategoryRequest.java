package com.kyofoundation.yokotate.modules.accounts.dto.request;

import com.kyofoundation.yokotate.modules.accounts.enums.EnvelopeBucket;
import com.kyofoundation.yokotate.modules.accounts.enums.UrbanBuildingType;
import jakarta.validation.constraints.Size;

/**
 * Payload de atualização de categoria customizada (categorias de sistema são imutáveis).
 */
public record UpdateCategoryRequest(
        @Size(min = 2, max = 80, message = "O nome da categoria deve ter entre 2 e 80 caracteres.")
        String name,

        EnvelopeBucket envelopeBucket,

        UrbanBuildingType urbanBuildingType
) {
}
