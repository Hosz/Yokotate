package com.kyofoundation.yokotate.modules.budget.support;

import com.kyofoundation.yokotate.modules.accounts.enums.EnvelopeBucket;
import com.kyofoundation.yokotate.modules.budget.dto.response.BudgetCycleResponse;
import com.kyofoundation.yokotate.modules.budget.entity.BudgetCycle;
import com.kyofoundation.yokotate.modules.budget.entity.Envelope;
import com.kyofoundation.yokotate.modules.budget.enums.CycleStatus;
import com.kyofoundation.yokotate.modules.budget.finder.BudgetCycleFinder;
import com.kyofoundation.yokotate.modules.budget.finder.EnvelopeFinder;
import com.kyofoundation.yokotate.modules.budget.mapper.BudgetMapper;
import com.kyofoundation.yokotate.modules.budget.repository.BudgetCycleRepository;
import com.kyofoundation.yokotate.modules.budget.repository.EnvelopeRepository;
import com.kyofoundation.yokotate.modules.budget.validator.EnvelopeValidator;
import com.kyofoundation.yokotate.modules.identity.entity.User;
import com.kyofoundation.yokotate.modules.identity.enums.CycleMode;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Executa fechamento atômico do ciclo anterior com rollover de sobras e criação
 * do novo ciclo OPEN preservando unicidade via uq_budget_cycle_open (RF10, RN05).
 */
@Component
@RequiredArgsConstructor
public class BudgetCycleRolloverSupport {

    private final BudgetCycleFinder budgetCycleFinder;
    private final EnvelopeFinder envelopeFinder;
    private final BudgetCycleRepository budgetCycleRepository;
    private final EnvelopeRepository envelopeRepository;
    private final EnvelopeValidator envelopeValidator;
    private final BudgetMapper budgetMapper;
    private final ObjectProvider<ProjectedInstallmentTotalsProvider> projectedTotalsProvider;

    public BudgetCycleResponse openOrRolloverCycle(
            User user,
            CycleMode requestedMode,
            LocalDate requestedStartsAt,
            LocalDate requestedEndsAt
    ) {
        UUID tenantId = user.getId();
        ZoneId zoneId = ZoneId.of(user.getTimezone());
        LocalDate today = LocalDate.now(zoneId);
        CycleMode effectiveMode = requestedMode != null ? requestedMode : user.getPreferredCycleMode();

        LocalDate startsAt;
        LocalDate endsAt;
        Instant payoutDeclaredAt = null;

        if (effectiveMode == CycleMode.PAYOUT_TRIGGERED) {
            startsAt = requestedStartsAt != null ? requestedStartsAt : today;
            endsAt = requestedEndsAt != null ? requestedEndsAt : startsAt.plusMonths(1).minusDays(1);
            payoutDeclaredAt = Instant.now();
        } else {
            startsAt = requestedStartsAt != null ? requestedStartsAt : today.withDayOfMonth(1);
            endsAt = requestedEndsAt != null
                    ? requestedEndsAt
                    : startsAt.withDayOfMonth(startsAt.lengthOfMonth());
        }

        envelopeValidator.validateCycleDates(startsAt, endsAt);
        LocalDate referenceMonth = startsAt.withDayOfMonth(1);

        Map<EnvelopeBucket, Long> carryOverByBucket = closePreviousOpenCycleIfPresent(tenantId);
        long totalCarryOver = carryOverByBucket.values().stream().mapToLong(Long::longValue).sum();

        ProjectedInstallmentTotalsProvider provider = projectedTotalsProvider.getIfAvailable();
        Map<EnvelopeBucket, Long> projectedByBucket = provider != null
                ? provider.sumProjectedBaseAmountsByBucket(tenantId, referenceMonth)
                : Map.of();

        BudgetCycle newCycle = budgetCycleRepository.save(
                budgetMapper.toNewCycle(
                        tenantId,
                        referenceMonth,
                        effectiveMode,
                        startsAt,
                        endsAt,
                        payoutDeclaredAt,
                        user.getBaseCurrency(),
                        totalCarryOver
                )
        );

        List<Envelope> newEnvelopes = List.of(
                createBucketEnvelope(tenantId, newCycle, EnvelopeBucket.FIXED_SURVIVAL, carryOverByBucket, projectedByBucket),
                createBucketEnvelope(tenantId, newCycle, EnvelopeBucket.RESERVE_DEFENSE, carryOverByBucket, projectedByBucket),
                createBucketEnvelope(tenantId, newCycle, EnvelopeBucket.FREE_LEISURE, carryOverByBucket, projectedByBucket)
        );
        List<Envelope> savedEnvelopes = envelopeRepository.saveAll(newEnvelopes);

        return budgetMapper.toCycleResponse(newCycle, savedEnvelopes, user.getTimezone());
    }

    private Map<EnvelopeBucket, Long> closePreviousOpenCycleIfPresent(UUID tenantId) {
        Map<EnvelopeBucket, Long> carryOver = new EnumMap<>(EnvelopeBucket.class);
        Optional<BudgetCycle> openOpt = budgetCycleFinder.findOptionalOpenByTenantId(tenantId);
        if (openOpt.isEmpty()) {
            return carryOver;
        }

        BudgetCycle previous = openOpt.get();
        List<Envelope> previousEnvelopes = envelopeFinder.findAllByCycleIdAndTenantId(previous.getId(), tenantId);
        for (Envelope env : previousEnvelopes) {
            carryOver.put(env.getBucketType(), env.calculateRolloverCarryOverCents());
        }

        previous.setStatus(CycleStatus.CLOSED);
        // Flush explícito para satisfazer o índice parcial único uq_budget_cycle_open antes do INSERT
        budgetCycleRepository.saveAndFlush(previous);
        return carryOver;
    }

    private Envelope createBucketEnvelope(
            UUID tenantId,
            BudgetCycle cycle,
            EnvelopeBucket bucket,
            Map<EnvelopeBucket, Long> carryOverByBucket,
            Map<EnvelopeBucket, Long> projectedByBucket
    ) {
        return budgetMapper.toNewEnvelope(
                tenantId,
                cycle,
                bucket,
                carryOverByBucket.getOrDefault(bucket, 0L),
                projectedByBucket.getOrDefault(bucket, 0L)
        );
    }
}
