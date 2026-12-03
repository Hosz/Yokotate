package com.kyofoundation.yokotate.modules.budget.finder;

import com.kyofoundation.yokotate.common.exception.ResourceNotFoundException;
import com.kyofoundation.yokotate.modules.budget.entity.BudgetCycle;
import com.kyofoundation.yokotate.modules.budget.enums.CycleStatus;
import com.kyofoundation.yokotate.modules.budget.repository.BudgetCycleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Finder dedicado para ciclos orçamentários escopados por tenantId.
 */
@Component
@RequiredArgsConstructor
public class BudgetCycleFinder {

    private final BudgetCycleRepository budgetCycleRepository;

    public BudgetCycle findByIdAndTenantId(UUID cycleId, UUID tenantId) {
        return budgetCycleRepository.findByIdAndTenantId(cycleId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Ciclo orçamentário não encontrado."));
    }

    public BudgetCycle findOpenByTenantId(UUID tenantId) {
        return budgetCycleRepository.findByTenantIdAndStatus(tenantId, CycleStatus.OPEN)
                .orElseThrow(() -> new ResourceNotFoundException("Nenhum ciclo orçamentário aberto encontrado."));
    }

    public Optional<BudgetCycle> findOptionalOpenByTenantId(UUID tenantId) {
        return budgetCycleRepository.findByTenantIdAndStatus(tenantId, CycleStatus.OPEN);
    }

    public Optional<BudgetCycle> findOptionalOpenByTenantIdAndReferenceMonth(
            UUID tenantId,
            LocalDate referenceMonth
    ) {
        return budgetCycleRepository.findByTenantIdAndStatusAndReferenceMonth(
                tenantId, CycleStatus.OPEN, referenceMonth
        );
    }

    public List<BudgetCycle> findAllByTenantId(UUID tenantId) {
        return budgetCycleRepository.findAllByTenantIdOrderByStartsAtDesc(tenantId);
    }
}
