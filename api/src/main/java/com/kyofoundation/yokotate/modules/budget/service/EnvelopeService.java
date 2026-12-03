package com.kyofoundation.yokotate.modules.budget.service;

import com.kyofoundation.yokotate.common.security.TenantContext;
import com.kyofoundation.yokotate.modules.budget.dto.request.AllocateEnvelopesRequest;
import com.kyofoundation.yokotate.modules.budget.dto.request.TransferEnvelopeAllocationRequest;
import com.kyofoundation.yokotate.modules.budget.dto.response.BudgetCycleResponse;
import com.kyofoundation.yokotate.modules.budget.entity.BudgetCycle;
import com.kyofoundation.yokotate.modules.budget.entity.Envelope;
import com.kyofoundation.yokotate.modules.budget.finder.BudgetCycleFinder;
import com.kyofoundation.yokotate.modules.budget.finder.EnvelopeFinder;
import com.kyofoundation.yokotate.modules.budget.mapper.BudgetMapper;
import com.kyofoundation.yokotate.modules.budget.repository.EnvelopeRepository;
import com.kyofoundation.yokotate.modules.budget.validator.EnvelopeValidator;
import com.kyofoundation.yokotate.modules.identity.entity.User;
import com.kyofoundation.yokotate.modules.identity.finder.UserFinder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Orquestração de alocação e transferência dos 3 envelopes mestres OBZ (RF10, RN01).
 */
@Service
@RequiredArgsConstructor
public class EnvelopeService {

    private final TenantContext tenantContext;
    private final UserFinder userFinder;
    private final BudgetCycleFinder budgetCycleFinder;
    private final EnvelopeFinder envelopeFinder;
    private final EnvelopeValidator envelopeValidator;
    private final BudgetMapper budgetMapper;
    private final EnvelopeRepository envelopeRepository;

    @Transactional
    public BudgetCycleResponse allocateEnvelopes(AllocateEnvelopesRequest request) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        User user = userFinder.findById(tenantId);
        BudgetCycle cycle = resolveTargetCycle(request.cycleId(), tenantId);
        List<Envelope> envelopes = envelopeFinder.findAllByCycleIdAndTenantId(cycle.getId(), tenantId);

        envelopeValidator.validateAllocation(cycle, envelopes, request);
        budgetMapper.applyAllocation(envelopes, request);
        List<Envelope> saved = envelopeRepository.saveAll(envelopes);

        return budgetMapper.toCycleResponse(cycle, saved, user.getTimezone());
    }

    @Transactional
    public BudgetCycleResponse transferAllocation(TransferEnvelopeAllocationRequest request) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        User user = userFinder.findById(tenantId);
        BudgetCycle cycle = resolveTargetCycle(request.cycleId(), tenantId);

        Envelope source = envelopeFinder.findByCycleIdAndTenantIdAndBucket(
                cycle.getId(), tenantId, request.fromBucket()
        );
        Envelope target = envelopeFinder.findByCycleIdAndTenantIdAndBucket(
                cycle.getId(), tenantId, request.toBucket()
        );

        envelopeValidator.validateTransfer(cycle, source, target, request);
        source.setAllocatedCents(Math.subtractExact(source.getAllocatedCents(), request.amountCents()));
        target.setAllocatedCents(Math.addExact(target.getAllocatedCents(), request.amountCents()));
        envelopeRepository.saveAll(List.of(source, target));

        List<Envelope> allEnvelopes = envelopeFinder.findAllByCycleIdAndTenantId(cycle.getId(), tenantId);
        return budgetMapper.toCycleResponse(cycle, allEnvelopes, user.getTimezone());
    }

    private BudgetCycle resolveTargetCycle(UUID cycleId, UUID tenantId) {
        return cycleId != null
                ? budgetCycleFinder.findByIdAndTenantId(cycleId, tenantId)
                : budgetCycleFinder.findOpenByTenantId(tenantId);
    }
}
