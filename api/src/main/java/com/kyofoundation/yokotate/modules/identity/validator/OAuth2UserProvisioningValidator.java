package com.kyofoundation.yokotate.modules.identity.validator;

import com.kyofoundation.yokotate.common.exception.ConflictException;
import com.kyofoundation.yokotate.common.exception.ForbiddenException;
import com.kyofoundation.yokotate.common.exception.UnauthorizedException;
import com.kyofoundation.yokotate.modules.identity.entity.User;
import com.kyofoundation.yokotate.modules.identity.finder.UserFinder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Regras anti-Account Takeover para autenticação social Google OAuth2 (RF01).
 */
@Component
@RequiredArgsConstructor
public class OAuth2UserProvisioningValidator {

    private final UserFinder userFinder;

    public String validateAndNormalizeClaims(String providerSubjectId, String email, Boolean emailVerified) {
        if (providerSubjectId == null || providerSubjectId.isBlank()) {
            throw new UnauthorizedException("Identificador de usuário ausente no provedor OAuth2.");
        }
        if (email == null || email.isBlank()) {
            throw new UnauthorizedException("E-mail ausente no provedor OAuth2.");
        }
        if (!Boolean.TRUE.equals(emailVerified)) {
            throw new UnauthorizedException("O e-mail da conta Google precisa estar verificado.");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public void validateExistingLinkedUser(User user) {
        if (user.getAnonymizedAt() != null) {
            throw new ForbiddenException("Conta anonimizada e indisponível para acesso.");
        }
    }

    public void validateNoUnverifiedAccountMerge(String normalizedEmail) {
        if (userFinder.existsByEmail(normalizedEmail)) {
            throw new ConflictException(
                    "Já existe uma conta cadastrada com este e-mail. Faça login com suas credenciais originais."
            );
        }
    }
}
