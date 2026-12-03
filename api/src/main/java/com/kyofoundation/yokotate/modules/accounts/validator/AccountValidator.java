package com.kyofoundation.yokotate.modules.accounts.validator;

import com.kyofoundation.yokotate.common.exception.BadRequestException;
import com.kyofoundation.yokotate.modules.accounts.dto.request.CreateAccountRequest;
import com.kyofoundation.yokotate.modules.accounts.dto.request.UpdateAccountRequest;
import com.kyofoundation.yokotate.modules.accounts.entity.Account;
import com.kyofoundation.yokotate.modules.accounts.entity.CreditCard;
import com.kyofoundation.yokotate.modules.accounts.enums.AccountType;
import com.kyofoundation.yokotate.modules.fx.validator.ExchangeRateValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Valida regras de criação e atualização de contas e cartões de crédito (RF02, RF12).
 */
@Component
@RequiredArgsConstructor
public class AccountValidator {

    private final ExchangeRateValidator exchangeRateValidator;

    public String validateAndResolveCurrency(String rawCurrency) {
        if (rawCurrency == null || rawCurrency.isBlank()) {
            return "BRL";
        }
        return exchangeRateValidator.normalizeAndValidateCurrency(rawCurrency);
    }

    public void validateCreation(CreateAccountRequest request) {
        if (request.name().isBlank()) {
            throw new BadRequestException("O nome da conta é obrigatório.");
        }

        if (request.accountType() == AccountType.CREDIT_CARD) {
            if (request.creditCard() == null) {
                throw new BadRequestException("Dados do cartão de crédito são obrigatórios para contas CREDIT_CARD.");
            }
            if (request.initialBalanceCents() != null && request.initialBalanceCents() != 0L) {
                throw new BadRequestException("Cartões de crédito devem iniciar com saldo físico zerado.");
            }
        } else if (request.creditCard() != null) {
            throw new BadRequestException("Especificação de cartão só é permitida para contas do tipo CREDIT_CARD.");
        }
    }

    public void validateUpdate(Account account, CreditCard existingCard, UpdateAccountRequest request) {
        if (request.name() != null && request.name().isBlank()) {
            throw new BadRequestException("O nome da conta não pode estar em branco.");
        }
        if (request.creditCard() != null) {
            if (account.getAccountType() != AccountType.CREDIT_CARD || existingCard == null) {
                throw new BadRequestException("Esta conta não é um cartão de crédito.");
            }
            Long newLimit = request.creditCard().creditLimitCents();
            if (newLimit != null && newLimit < existingCard.getCommittedFutureCents()) {
                throw new BadRequestException(
                        "O novo limite do cartão não pode ser inferior ao total já comprometido em parcelas futuras."
                );
            }
        }
    }

    public void validateCreditCardAccount(Account account) {
        if (account.getAccountType() != AccountType.CREDIT_CARD) {
            throw new BadRequestException("A conta informada não é um cartão de crédito.");
        }
    }
}
