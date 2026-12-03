package com.kyofoundation.yokotate.modules.budget.finder;

import com.kyofoundation.yokotate.common.exception.ResourceNotFoundException;
import com.kyofoundation.yokotate.modules.accounts.enums.EnvelopeBucket;
import com.kyofoundation.yokotate.modules.budget.entity.Envelope;
import com.kyofoundation.yokotate.modules.budget.repository.EnvelopeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Finder dedicado para envelopes mestres escopados por tenantId.
 */
@Component
@RequiredArgsConstructor
public class EnvelopeFinder {

    private final EnvelopeRepository envelopeRepository;

    public Envelope findByIdAndTenantId(UUID envelopeId, UUID tenantId) {
        return envelopeRepository.findByIdAndTenantId(envelopeId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Envelope não encontrado."));
    }

    public List<Envelope> findAllByCycleIdAndTenantId(UUID cycleId, UUID tenantId) {
        return envelopeRepository.findAllByCycleIdAndTenantIdOrderByBucketTypeAsc(cycleId, tenantId);
    }

    public Envelope findByCycleIdAndTenantIdAndBucket(
            UUID cycleId,
            UUID tenantId,
            EnvelopeBucket bucketType
    ) {
        return envelopeRepository.findByCycleIdAndTenantIdAndBucketType(cycleId, tenantId, bucketType)
                .orElseThrow(() -> new ResourceNotFoundException("Envelope do balde informado não encontrado no ciclo."));
    }
}
