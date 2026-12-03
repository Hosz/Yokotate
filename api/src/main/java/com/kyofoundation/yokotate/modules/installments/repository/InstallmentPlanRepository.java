package com.kyofoundation.yokotate.modules.installments.repository;

import com.kyofoundation.yokotate.common.security.TenantScopedRepository;
import com.kyofoundation.yokotate.modules.installments.entity.InstallmentPlan;

import java.util.List;
import java.util.UUID;

public interface InstallmentPlanRepository extends TenantScopedRepository<InstallmentPlan, UUID> {

    List<InstallmentPlan> findAllByTenantIdOrderByPurchaseDateDesc(UUID tenantId);
}
