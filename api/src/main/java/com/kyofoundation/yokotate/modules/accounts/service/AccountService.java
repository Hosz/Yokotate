package com.kyofoundation.yokotate.modules.accounts.service;

import com.kyofoundation.yokotate.common.security.TenantContext;
import com.kyofoundation.yokotate.modules.accounts.dto.request.CreateAccountRequest;
import com.kyofoundation.yokotate.modules.accounts.dto.request.UpdateAccountRequest;
import com.kyofoundation.yokotate.modules.accounts.dto.response.AccountResponse;
import com.kyofoundation.yokotate.modules.accounts.dto.response.CreditCardStatementResponse;
import com.kyofoundation.yokotate.modules.accounts.entity.Account;
import com.kyofoundation.yokotate.modules.accounts.entity.CreditCard;
import com.kyofoundation.yokotate.modules.accounts.finder.AccountFinder;
import com.kyofoundation.yokotate.modules.accounts.finder.CreditCardFinder;
import com.kyofoundation.yokotate.modules.accounts.finder.CreditCardStatementFinder;
import com.kyofoundation.yokotate.modules.accounts.mapper.AccountMapper;
import com.kyofoundation.yokotate.modules.accounts.repository.AccountRepository;
import com.kyofoundation.yokotate.modules.accounts.support.AccountSupport;
import com.kyofoundation.yokotate.modules.accounts.validator.AccountValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Orquestração de gestão de contas, cartões de crédito e consulta de faturas por tenant (RF02, RF12).
 */
@Service
@RequiredArgsConstructor
public class AccountService {

    private final TenantContext tenantContext;
    private final AccountFinder accountFinder;
    private final CreditCardFinder creditCardFinder;
    private final CreditCardStatementFinder creditCardStatementFinder;
    private final AccountValidator accountValidator;
    private final AccountMapper accountMapper;
    private final AccountSupport accountSupport;
    private final AccountRepository accountRepository;

    @Transactional
    public AccountResponse createAccount(CreateAccountRequest request) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        accountValidator.validateCreation(request);
        String normalizedCurrency = accountValidator.validateAndResolveCurrency(request.currency());
        return accountSupport.persistAccountWithOptionalCard(request, tenantId, normalizedCurrency);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> listAccounts() {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        List<Account> accounts = accountFinder.findAllByTenantId(tenantId);
        return accountSupport.mapAllForTenant(accounts, tenantId);
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccount(UUID accountId) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        Account account = accountFinder.findByIdAndTenantId(accountId, tenantId);
        CreditCard card = creditCardFinder.findOptionalByAccountIdAndTenantId(accountId, tenantId).orElse(null);
        return accountMapper.toResponse(account, card);
    }

    @Transactional
    public AccountResponse updateAccount(UUID accountId, UpdateAccountRequest request) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        Account account = accountFinder.findByIdAndTenantId(accountId, tenantId);
        CreditCard card = creditCardFinder.findOptionalByAccountIdAndTenantId(accountId, tenantId).orElse(null);
        accountValidator.validateUpdate(account, card, request);
        accountMapper.applyAccountUpdate(account, card, request);
        Account saved = accountRepository.save(account);
        return accountMapper.toResponse(saved, card);
    }

    @Transactional(readOnly = true)
    public List<CreditCardStatementResponse> listCreditCardStatements(UUID accountId) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        Account account = accountFinder.findByIdAndTenantId(accountId, tenantId);
        accountValidator.validateCreditCardAccount(account);
        return creditCardStatementFinder.findAllByCardAndTenantId(accountId, tenantId).stream()
                .map(accountMapper::toStatementResponse)
                .toList();
    }
}
