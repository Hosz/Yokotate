package com.kyofoundation.yokotate.modules.installments.repository;

import com.kyofoundation.yokotate.common.security.TenantScopedRepository;
import com.kyofoundation.yokotate.modules.installments.entity.ScheduledBill;
import com.kyofoundation.yokotate.modules.installments.enums.ScheduledBillStatus;

import java.util.List;
import java.util.UUID;

public interface ScheduledBillRepository extends TenantScopedRepository<ScheduledBill, UUID> {

    List<ScheduledBill> findAllByTenantIdOrderByDueDateAsc(UUID tenantId);

    List<ScheduledBill> findAllByTenantIdAndStatusOrderByDueDateAsc(UUID tenantId, ScheduledBillStatus status);
}
