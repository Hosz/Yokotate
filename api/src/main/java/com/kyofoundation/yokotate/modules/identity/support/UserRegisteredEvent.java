package com.kyofoundation.yokotate.modules.identity.support;

import java.util.UUID;

/**
 * Evento publicado após commit de criação de novo usuário (ex.: inicialização futura de city_districts no Bloco 6).
 */
public record UserRegisteredEvent(
        UUID userId,
        String baseCurrency,
        String timezone
) {
}
