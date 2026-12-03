package com.kyofoundation.yokotate.modules.accounts.finder;

import com.kyofoundation.yokotate.common.exception.ResourceNotFoundException;
import com.kyofoundation.yokotate.modules.accounts.entity.Account;
import com.kyofoundation.yokotate.modules.accounts.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Finder dedicado para consultas de contas escopadas estritamente por tenantId (anti-BOLA/IDOR).
 */
@Component
@RequiredArgsConstructor
public class AccountFinder {

    private final AccountRepository accountRepository;

    public Account findByIdAndTenantId(UUID accountId, UUID tenantId) {
        return accountRepository.findByIdAndTenantId(accountId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));
    }

    public List<Account> findAllByTenantId(UUID tenantId) {
        return accountRepository.findAllByTenantIdOrderByCreatedAtAsc(tenantId);
    }
}
