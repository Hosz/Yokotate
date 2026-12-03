package com.kyofoundation.yokotate.modules.identity.validator;

import com.kyofoundation.yokotate.common.exception.BadRequestException;
import com.kyofoundation.yokotate.common.exception.ConflictException;
import com.kyofoundation.yokotate.common.exception.UnauthorizedException;
import com.kyofoundation.yokotate.modules.identity.dto.request.RegisterRequest;
import com.kyofoundation.yokotate.modules.identity.entity.RefreshToken;
import com.kyofoundation.yokotate.modules.identity.entity.User;
import com.kyofoundation.yokotate.modules.identity.finder.UserFinder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Currency;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Validações de regras de negócio de autenticação, cadastro e rotação de sessão (RF01).
 */
@Component
public class AuthValidator {

    private final UserFinder userFinder;
    private final PasswordPolicyValidator passwordPolicyValidator;
    private final PasswordEncoder passwordEncoder;
    private final String dummyPasswordHash;

    public AuthValidator(
            UserFinder userFinder,
            PasswordPolicyValidator passwordPolicyValidator,
            PasswordEncoder passwordEncoder
    ) {
        this.userFinder = userFinder;
        this.passwordPolicyValidator = passwordPolicyValidator;
        this.passwordEncoder = passwordEncoder;
        this.dummyPasswordHash = passwordEncoder.encode("YokotateDummy#" + UUID.randomUUID());
    }

    public String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new BadRequestException("O e-mail é obrigatório.");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public void validateRegistration(RegisterRequest request, String normalizedEmail) {
        passwordPolicyValidator.validate(request.password(), normalizedEmail);
        validateOptionalCurrency(request.baseCurrency());
        validateOptionalTimezone(request.timezone());

        if (userFinder.existsByEmail(normalizedEmail)) {
            // Mensagem genérica anti-enumeração de contas
            throw new ConflictException("Não foi possível concluir o cadastro com os dados informados.");
        }
    }

    public User verifyAndResolveLoginUser(Optional<User> userOpt, String rawPassword) {
        if (userOpt.isEmpty()) {
            passwordEncoder.matches(rawPassword, dummyPasswordHash);
            throw new UnauthorizedException("Credenciais inválidas.");
        }

        User user = userOpt.get();
        if (user.getPasswordHash() == null) {
            passwordEncoder.matches(rawPassword, dummyPasswordHash);
            throw new UnauthorizedException("Credenciais inválidas.");
        }

        boolean matches = passwordEncoder.matches(rawPassword, user.getPasswordHash());
        if (!matches || user.getAnonymizedAt() != null) {
            throw new UnauthorizedException("Credenciais inválidas.");
        }
        return user;
    }

    public void validateRefreshTokenCookiePresence(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new UnauthorizedException("Sessão expirada ou inválida.");
        }
    }

    public boolean isRefreshTokenReused(RefreshToken token) {
        return token.getRevokedAt() != null || token.getReplacedByTokenId() != null;
    }

    public boolean isRefreshTokenExpiredOrUserInactive(RefreshToken token, User user, Instant now) {
        return token.getExpiresAt().isBefore(now) || user.getAnonymizedAt() != null;
    }

    public String resolveCurrency(String rawCurrency) {
        if (rawCurrency == null || rawCurrency.isBlank()) {
            return "BRL";
        }
        return rawCurrency.trim().toUpperCase(Locale.ROOT);
    }

    public String resolveTimezone(String rawTimezone) {
        if (rawTimezone == null || rawTimezone.isBlank()) {
            return "America/Sao_Paulo";
        }
        return rawTimezone.trim();
    }

    private void validateOptionalCurrency(String rawCurrency) {
        if (rawCurrency == null || rawCurrency.isBlank()) {
            return;
        }
        String normalized = rawCurrency.trim().toUpperCase(Locale.ROOT);
        try {
            Currency.getInstance(normalized);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Código de moeda ISO-4217 inválido.");
        }
    }

    private void validateOptionalTimezone(String rawTimezone) {
        if (rawTimezone == null || rawTimezone.isBlank()) {
            return;
        }
        String trimmed = rawTimezone.trim();
        if (!ZoneId.getAvailableZoneIds().contains(trimmed)) {
            throw new BadRequestException("Fuso horário IANA inválido.");
        }
    }
}
