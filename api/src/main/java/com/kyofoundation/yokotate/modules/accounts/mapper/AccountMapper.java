package com.kyofoundation.yokotate.modules.accounts.mapper;

import com.kyofoundation.yokotate.modules.accounts.dto.request.CreateAccountRequest;
import com.kyofoundation.yokotate.modules.accounts.dto.request.UpdateAccountRequest;
import com.kyofoundation.yokotate.modules.accounts.dto.response.AccountResponse;
import com.kyofoundation.yokotate.modules.accounts.dto.response.CreditCardStatementResponse;
import com.kyofoundation.yokotate.modules.accounts.entity.Account;
import com.kyofoundation.yokotate.modules.accounts.entity.CreditCard;
import com.kyofoundation.yokotate.modules.accounts.entity.CreditCardStatement;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Mapper dedicado entre entidades Account, CreditCard, CreditCardStatement e DTOs.
 */
@Component
public class AccountMapper {

    public Account toAccountEntity(CreateAccountRequest request, UUID tenantId, String normalizedCurrency) {
        long initialBalance = request.initialBalanceCents() != null ? request.initialBalanceCents() : 0L;
        return Account.builder()
                .tenantId(tenantId)
                .name(request.name().trim())
                .accountType(request.accountType())
                .currency(normalizedCurrency)
                .currentBalanceCents(initialBalance)
                .reservedForInstallmentsCents(0L)
                .build();
    }

    public CreditCard toCreditCardEntity(
            Account account,
            UUID tenantId,
            CreateAccountRequest.CreditCardSpecRequest spec
    ) {
        return CreditCard.builder()
                .account(account)
                .tenantId(tenantId)
                .creditLimitCents(spec.creditLimitCents())
                .committedFutureCents(0L)
                .closingDay(spec.closingDay())
                .dueDay(spec.dueDay())
                .build();
    }

    public void applyAccountUpdate(Account account, CreditCard creditCard, UpdateAccountRequest request) {
        if (request.name() != null) {
            account.setName(request.name().trim());
        }
        if (creditCard != null && request.creditCard() != null) {
            UpdateAccountRequest.CreditCardUpdateRequest spec = request.creditCard();
            if (spec.creditLimitCents() != null) {
                creditCard.setCreditLimitCents(spec.creditLimitCents());
            }
            if (spec.closingDay() != null) {
                creditCard.setClosingDay(spec.closingDay());
            }
            if (spec.dueDay() != null) {
                creditCard.setDueDay(spec.dueDay());
            }
        }
    }

    public AccountResponse toResponse(Account account, CreditCard creditCard) {
        AccountResponse.CreditCardResponse cardResponse = creditCard == null
                ? null
                : new AccountResponse.CreditCardResponse(
                        creditCard.getCreditLimitCents(),
                        creditCard.getCommittedFutureCents(),
                        creditCard.calculateAvailableLimitCents(),
                        creditCard.getClosingDay(),
                        creditCard.getDueDay()
                );

        return new AccountResponse(
                account.getId(),
                account.getName(),
                account.getAccountType(),
                account.getCurrency(),
                account.getCurrentBalanceCents(),
                account.getReservedForInstallmentsCents(),
                account.calculateFreeBalanceCents(),
                cardResponse,
                account.getCreatedAt(),
                account.getUpdatedAt()
        );
    }

    public CreditCardStatementResponse toStatementResponse(CreditCardStatement statement) {
        return new CreditCardStatementResponse(
                statement.getId(),
                statement.getCreditCard().getAccountId(),
                statement.getReferenceMonth(),
                statement.getClosingDate(),
                statement.getDueDate(),
                statement.getCommittedCents(),
                statement.getPaidCents(),
                statement.getStatus()
        );
    }
}
