package com.kyofoundation.yokotate.modules.identity.validator;

import com.kyofoundation.yokotate.common.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Valida política de força de senha sem truncamento silencioso (RF01).
 */
@Component
public class PasswordPolicyValidator {

    public static final int MIN_LENGTH = 12;
    public static final int MAX_LENGTH = 128;

    public void validate(String rawPassword, String normalizedEmail) {
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new BadRequestException("A senha é obrigatória.");
        }
        if (rawPassword.length() < MIN_LENGTH) {
            throw new BadRequestException("A senha deve conter pelo menos " + MIN_LENGTH + " caracteres.");
        }
        if (rawPassword.length() > MAX_LENGTH) {
            throw new BadRequestException(
                    "A senha excede o limite máximo de " + MAX_LENGTH + " caracteres."
            );
        }

        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;

        for (int i = 0; i < rawPassword.length(); i++) {
            char ch = rawPassword.charAt(i);
            if (Character.isUpperCase(ch)) {
                hasUpper = true;
            } else if (Character.isLowerCase(ch)) {
                hasLower = true;
            } else if (Character.isDigit(ch)) {
                hasDigit = true;
            } else {
                hasSpecial = true;
            }
        }

        if (!hasUpper || !hasLower || !hasDigit || !hasSpecial) {
            throw new BadRequestException(
                    "A senha deve conter letras maiúsculas, minúsculas, números e ao menos um caractere especial."
            );
        }

        if (normalizedEmail != null && normalizedEmail.contains("@")) {
            String localPart = normalizedEmail.substring(0, normalizedEmail.indexOf('@'));
            if (localPart.length() >= 4
                    && rawPassword.toLowerCase(Locale.ROOT).contains(localPart.toLowerCase(Locale.ROOT))) {
                throw new BadRequestException("A senha não deve conter o identificador do seu e-mail.");
            }
        }
    }
}
