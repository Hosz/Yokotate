package com.kyofoundation.yokotate.modules.accounts.repository;

import com.kyofoundation.yokotate.common.security.TenantScopedRepository;
import com.kyofoundation.yokotate.modules.accounts.entity.CreditCardStatement;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CreditCardStatementRepository extends TenantScopedRepository<CreditCardStatement, UUID> {

    Optional<CreditCardStatement> findByCreditCardAccountIdAndTenantIdAndReferenceMonth(
            UUID creditCardId,
            UUID tenantId,
            LocalDate referenceMonth
    );

    List<CreditCardStatement> findAllByCreditCardAccountIdAndTenantIdOrderByReferenceMonthAsc(
            UUID creditCardId,
            UUID tenantId
    );
}
