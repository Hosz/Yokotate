package com.kyofoundation.yokotate.modules.installments.finder;

import com.kyofoundation.yokotate.common.exception.ResourceNotFoundException;
import com.kyofoundation.yokotate.modules.installments.entity.InstallmentItem;
import com.kyofoundation.yokotate.modules.installments.entity.InstallmentPlan;
import com.kyofoundation.yokotate.modules.installments.repository.InstallmentItemRepository;
import com.kyofoundation.yokotate.modules.installments.repository.InstallmentPlanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Finder dedicado para planos e itens de parcelamento escopados por tenantId.
 */
@Component
@RequiredArgsConstructor
public class InstallmentFinder {

    private final InstallmentPlanRepository planRepository;
    private final InstallmentItemRepository itemRepository;

    public InstallmentPlan findPlanByIdAndTenantId(UUID planId, UUID tenantId) {
        return planRepository.findByIdAndTenantId(planId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Plano de parcelamento não encontrado."));
    }

    public List<InstallmentPlan> findAllPlansByTenantId(UUID tenantId) {
        return planRepository.findAllByTenantIdOrderByPurchaseDateDesc(tenantId);
    }

    public List<InstallmentItem> findItemsByPlanIdAndTenantId(UUID planId, UUID tenantId) {
        return itemRepository.findAllByPlanIdAndTenantIdOrderByInstallmentNumberAsc(planId, tenantId);
    }

    public InstallmentItem findItemByIdAndTenantId(UUID itemId, UUID tenantId) {
        return itemRepository.findByIdAndTenantId(itemId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Parcela não encontrada."));
    }
}
