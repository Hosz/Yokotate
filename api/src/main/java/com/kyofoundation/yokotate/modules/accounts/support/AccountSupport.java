package com.kyofoundation.yokotate.modules.accounts.support;

import com.kyofoundation.yokotate.modules.accounts.dto.request.CreateAccountRequest;
import com.kyofoundation.yokotate.modules.accounts.dto.response.AccountResponse;
import com.kyofoundation.yokotate.modules.accounts.entity.Account;
import com.kyofoundation.yokotate.modules.accounts.entity.CreditCard;
import com.kyofoundation.yokotate.modules.accounts.enums.AccountType;
import com.kyofoundation.yokotate.modules.accounts.finder.CreditCardFinder;
import com.kyofoundation.yokotate.modules.accounts.mapper.AccountMapper;
import com.kyofoundation.yokotate.modules.accounts.repository.AccountRepository;
import com.kyofoundation.yokotate.modules.accounts.repository.CreditCardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Suporte de persistência e montagem combinada de contas e especializações de cartão.
 */
@Component
@RequiredArgsConstructor
public class AccountSupport {

    private final AccountRepository accountRepository;
    private final CreditCardRepository creditCardRepository;
    private final CreditCardFinder creditCardFinder;
    private final AccountMapper accountMapper;

    public AccountResponse persistAccountWithOptionalCard(
            CreateAccountRequest request,
            UUID tenantId,
            String normalizedCurrency
    ) {
        Account savedAccount = accountRepository.save(
                accountMapper.toAccountEntity(request, tenantId, normalizedCurrency)
        );
        CreditCard savedCard = null;
        if (savedAccount.getAccountType() == AccountType.CREDIT_CARD) {
            savedCard = creditCardRepository.save(
                    accountMapper.toCreditCardEntity(savedAccount, tenantId, request.creditCard())
            );
        }
        return accountMapper.toResponse(savedAccount, savedCard);
    }

    public List<AccountResponse> mapAllForTenant(List<Account> accounts, UUID tenantId) {
        Map<UUID, CreditCard> cardsByAccountId = creditCardFinder.findAllByTenantId(tenantId).stream()
                .collect(Collectors.toMap(CreditCard::getAccountId, Function.identity()));
        return accounts.stream()
                .map(account -> accountMapper.toResponse(account, cardsByAccountId.get(account.getId())))
                .toList();
    }
}
