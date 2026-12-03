package com.kyofoundation.yokotate.modules.budget.repository;

import com.kyofoundation.yokotate.common.security.TenantScopedRepository;
import com.kyofoundation.yokotate.modules.accounts.enums.EnvelopeBucket;
import com.kyofoundation.yokotate.modules.budget.entity.Envelope;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EnvelopeRepository extends TenantScopedRepository<Envelope, UUID> {

    List<Envelope> findAllByCycleIdAndTenantIdOrderByBucketTypeAsc(UUID cycleId, UUID tenantId);

    Optional<Envelope> findByCycleIdAndTenantIdAndBucketType(
            UUID cycleId,
            UUID tenantId,
            EnvelopeBucket bucketType
    );
}
