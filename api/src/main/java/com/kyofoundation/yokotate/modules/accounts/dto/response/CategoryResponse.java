package com.kyofoundation.yokotate.modules.accounts.dto.response;

import com.kyofoundation.yokotate.modules.accounts.enums.EnvelopeBucket;
import com.kyofoundation.yokotate.modules.accounts.enums.UrbanBuildingType;

import java.util.UUID;

/**
 * Representação de categoria contábil mapeada a envelope mestre e edifício Tycoon.
 */
public record CategoryResponse(
        UUID id,
        String name,
        EnvelopeBucket envelopeBucket,
        UrbanBuildingType urbanBuildingType,
        boolean system
) {
}
