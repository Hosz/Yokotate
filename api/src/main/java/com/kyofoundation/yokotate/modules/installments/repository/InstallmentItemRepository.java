package com.kyofoundation.yokotate.modules.installments.repository;

import com.kyofoundation.yokotate.common.security.TenantScopedRepository;
import com.kyofoundation.yokotate.modules.installments.entity.InstallmentItem;
import com.kyofoundation.yokotate.modules.installments.enums.InstallmentItemStatus;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface InstallmentItemRepository extends TenantScopedRepository<InstallmentItem, UUID> {

    List<InstallmentItem> findAllByPlanIdAndTenantIdOrderByInstallmentNumberAsc(UUID planId, UUID tenantId);

    boolean existsByScheduledBillIdAndTenantId(UUID scheduledBillId, UUID tenantId);

    @Query("""
            SELECT i FROM InstallmentItem i
            JOIN FETCH i.plan
            WHERE i.tenantId = :tenantId
              AND i.referenceMonth = :referenceMonth
              AND i.status = :status
            """)
    List<InstallmentItem> findWithPlanByTenantAndMonthAndStatus(
            @Param("tenantId") UUID tenantId,
            @Param("referenceMonth") LocalDate referenceMonth,
            @Param("status") InstallmentItemStatus status
    );
}
