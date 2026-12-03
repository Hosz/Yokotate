package com.kyofoundation.yokotate.modules.accounts.repository;

import com.kyofoundation.yokotate.common.security.TenantScopedRepository;
import com.kyofoundation.yokotate.modules.accounts.entity.Account;

import java.util.List;
import java.util.UUID;

public interface AccountRepository extends TenantScopedRepository<Account, UUID> {

    List<Account> findAllByTenantIdOrderByCreatedAtAsc(UUID tenantId);
}
