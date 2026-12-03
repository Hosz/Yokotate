package com.kyofoundation.yokotate.modules.budget.repository;

import com.kyofoundation.yokotate.common.security.TenantScopedRepository;
import com.kyofoundation.yokotate.modules.budget.entity.BudgetCycle;
import com.kyofoundation.yokotate.modules.budget.enums.CycleStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BudgetCycleRepository extends TenantScopedRepository<BudgetCycle, UUID> {

    Optional<BudgetCycle> findByTenantIdAndStatus(UUID tenantId, CycleStatus status);

    Optional<BudgetCycle> findByTenantIdAndStatusAndReferenceMonth(
            UUID tenantId,
            CycleStatus status,
            LocalDate referenceMonth
    );

    List<BudgetCycle> findAllByTenantIdOrderByStartsAtDesc(UUID tenantId);
}
