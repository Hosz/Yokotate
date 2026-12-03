package com.kyofoundation.yokotate.modules.budget.mapper;

import com.kyofoundation.yokotate.modules.accounts.enums.EnvelopeBucket;
import com.kyofoundation.yokotate.modules.budget.dto.request.AllocateEnvelopesRequest;
import com.kyofoundation.yokotate.modules.budget.dto.response.BudgetCycleResponse;
import com.kyofoundation.yokotate.modules.budget.dto.response.EnvelopeResponse;
import com.kyofoundation.yokotate.modules.budget.entity.BudgetCycle;
import com.kyofoundation.yokotate.modules.budget.entity.Envelope;
import com.kyofoundation.yokotate.modules.budget.enums.CycleStatus;
import com.kyofoundation.yokotate.modules.budget.support.DailyBuyingPowerSupport;
import com.kyofoundation.yokotate.modules.identity.enums.CycleMode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Mapper dedicado entre entidades BudgetCycle, Envelope e DTOs.
 */
@Component
@RequiredArgsConstructor
public class BudgetMapper {

    private final DailyBuyingPowerSupport dailyBuyingPowerSupport;

    public BudgetCycle toNewCycle(
            UUID tenantId,
            LocalDate referenceMonth,
            CycleMode cycleMode,
            LocalDate startsAt,
            LocalDate endsAt,
            Instant payoutDeclaredAt,
            String baseCurrency,
            long carriedOverFromPreviousCents
    ) {
        return BudgetCycle.builder()
                .tenantId(tenantId)
                .referenceMonth(referenceMonth)
                .cycleMode(cycleMode)
                .startsAt(startsAt)
                .endsAt(endsAt)
                .payoutDeclaredAt(payoutDeclaredAt)
                .baseCurrency(baseCurrency)
                .receivedIncomeCents(0L)
                .carriedOverFromPreviousCents(carriedOverFromPreviousCents)
                .status(CycleStatus.OPEN)
                .build();
    }

    public Envelope toNewEnvelope(
            UUID tenantId,
            BudgetCycle cycle,
            EnvelopeBucket bucketType,
            long carriedOverCents,
            long preCommittedInstallmentsCents
    ) {
        return Envelope.builder()
                .tenantId(tenantId)
                .cycle(cycle)
                .bucketType(bucketType)
                .carriedOverCents(carriedOverCents)
                .allocatedCents(0L)
                .spentCents(0L)
                .preCommittedInstallmentsCents(preCommittedInstallmentsCents)
                .protectedReserve(bucketType == EnvelopeBucket.RESERVE_DEFENSE)
                .build();
    }

    public void applyAllocation(List<Envelope> envelopes, AllocateEnvelopesRequest request) {
        for (Envelope envelope : envelopes) {
            switch (envelope.getBucketType()) {
                case FIXED_SURVIVAL -> envelope.setAllocatedCents(request.fixedSurvivalCents());
                case RESERVE_DEFENSE -> envelope.setAllocatedCents(request.reserveDefenseCents());
                case FREE_LEISURE -> envelope.setAllocatedCents(request.freeLeisureCents());
            }
        }
    }

    public EnvelopeResponse toEnvelopeResponse(Envelope envelope) {
        return new EnvelopeResponse(
                envelope.getId(),
                envelope.getBucketType(),
                envelope.getCarriedOverCents(),
                envelope.getAllocatedCents(),
                envelope.getSpentCents(),
                envelope.getPreCommittedInstallmentsCents(),
                envelope.calculateAvailableCents(),
                envelope.isProtectedReserve()
        );
    }

    public BudgetCycleResponse toCycleResponse(
            BudgetCycle cycle,
            List<Envelope> envelopes,
            String timezone
    ) {
        long totalAllocated = envelopes.stream()
                .mapToLong(Envelope::getAllocatedCents)
                .sum();
        long unallocatedIncome = Math.max(0L, cycle.getReceivedIncomeCents() - totalAllocated);
        long remainingBusinessDays = dailyBuyingPowerSupport.calculateRemainingBusinessDays(cycle, timezone);
        long dailyBuyingPower = dailyBuyingPowerSupport.calculateDailyBuyingPowerCents(
                envelopes,
                remainingBusinessDays
        );

        List<EnvelopeResponse> envelopeResponses = envelopes.stream()
                .map(this::toEnvelopeResponse)
                .toList();

        return new BudgetCycleResponse(
                cycle.getId(),
                cycle.getReferenceMonth(),
                cycle.getCycleMode(),
                cycle.getStartsAt(),
                cycle.getEndsAt(),
                cycle.getPayoutDeclaredAt(),
                cycle.getBaseCurrency(),
                cycle.getReceivedIncomeCents(),
                cycle.getCarriedOverFromPreviousCents(),
                totalAllocated,
                unallocatedIncome,
                cycle.getStatus(),
                dailyBuyingPower,
                remainingBusinessDays,
                envelopeResponses
        );
    }
}
