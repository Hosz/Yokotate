package com.kyofoundation.yokotate.modules.installments.finder;

import com.kyofoundation.yokotate.common.exception.ResourceNotFoundException;
import com.kyofoundation.yokotate.modules.installments.entity.ScheduledBill;
import com.kyofoundation.yokotate.modules.installments.enums.ScheduledBillStatus;
import com.kyofoundation.yokotate.modules.installments.repository.ScheduledBillRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Finder dedicado para contas agendadas escopadas por tenantId.
 */
@Component
@RequiredArgsConstructor
public class ScheduledBillFinder {

    private final ScheduledBillRepository scheduledBillRepository;

    public ScheduledBill findByIdAndTenantId(UUID billId, UUID tenantId) {
        return scheduledBillRepository.findByIdAndTenantId(billId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Conta agendada não encontrada."));
    }

    public List<ScheduledBill> findByTenantId(UUID tenantId, ScheduledBillStatus statusFilter) {
        if (statusFilter != null) {
            return scheduledBillRepository.findAllByTenantIdAndStatusOrderByDueDateAsc(tenantId, statusFilter);
        }
        return scheduledBillRepository.findAllByTenantIdOrderByDueDateAsc(tenantId);
    }
}
