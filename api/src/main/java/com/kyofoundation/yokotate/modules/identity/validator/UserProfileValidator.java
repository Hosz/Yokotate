package com.kyofoundation.yokotate.modules.identity.validator;

import com.kyofoundation.yokotate.common.exception.BadRequestException;
import com.kyofoundation.yokotate.common.exception.ForbiddenException;
import com.kyofoundation.yokotate.modules.identity.dto.request.UpdateUserProfileRequest;
import com.kyofoundation.yokotate.modules.identity.entity.User;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.util.Currency;
import java.util.Locale;

/**
 * Valida atualizações de perfil do usuário autenticado (RF02, RNF10).
 */
@Component
public class UserProfileValidator {

    public void validateActiveUser(User user) {
        if (user.getAnonymizedAt() != null) {
            throw new ForbiddenException("Conta anonimizada e indisponível para acesso.");
        }
    }

    public void validateUpdateRequest(UpdateUserProfileRequest request) {
        if (request.displayName() != null && request.displayName().isBlank()) {
            throw new BadRequestException("O nome de exibição não pode estar em branco.");
        }
        if (request.baseCurrency() != null) {
            String normalized = request.baseCurrency().trim().toUpperCase(Locale.ROOT);
            try {
                Currency.getInstance(normalized);
            } catch (IllegalArgumentException ex) {
                throw new BadRequestException("Código de moeda ISO-4217 inválido.");
            }
        }
        if (request.timezone() != null && !ZoneId.getAvailableZoneIds().contains(request.timezone().trim())) {
            throw new BadRequestException("Fuso horário IANA inválido.");
        }
        if (request.expectedMonthlyIncomeCents() != null && request.expectedMonthlyIncomeCents() < 0) {
            throw new BadRequestException("A renda mensal esperada não pode ser negativa.");
        }
    }
}
