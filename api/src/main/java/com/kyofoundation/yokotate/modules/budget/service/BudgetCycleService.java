package com.kyofoundation.yokotate.modules.budget.service;

import com.kyofoundation.yokotate.common.security.TenantContext;
import com.kyofoundation.yokotate.modules.budget.dto.request.OpenBudgetCycleRequest;
import com.kyofoundation.yokotate.modules.budget.dto.request.PayoutTodayRequest;
import com.kyofoundation.yokotate.modules.budget.dto.response.BudgetCycleResponse;
import com.kyofoundation.yokotate.modules.budget.entity.BudgetCycle;
import com.kyofoundation.yokotate.modules.budget.entity.Envelope;
import com.kyofoundation.yokotate.modules.budget.finder.BudgetCycleFinder;
import com.kyofoundation.yokotate.modules.budget.finder.EnvelopeFinder;
import com.kyofoundation.yokotate.modules.budget.mapper.BudgetMapper;
import com.kyofoundation.yokotate.modules.budget.support.BudgetCycleRolloverSupport;
import com.kyofoundation.yokotate.modules.identity.entity.User;
import com.kyofoundation.yokotate.modules.identity.enums.CycleMode;
import com.kyofoundation.yokotate.modules.identity.finder.UserFinder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Orquestração de abertura de ciclos OBZ, gatilho "Recebi hoje" e rollover (RF10, RF11).
 */
@Service
@RequiredArgsConstructor
public class BudgetCycleService {

    private final TenantContext tenantContext;
    private final UserFinder userFinder;
    private final BudgetCycleFinder budgetCycleFinder;
    private final EnvelopeFinder envelopeFinder;
    private final BudgetCycleRolloverSupport rolloverSupport;
    private final BudgetMapper budgetMapper;

    @Transactional
    public BudgetCycleResponse openCycle(OpenBudgetCycleRequest request) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        User user = userFinder.findById(tenantId);
        CycleMode mode = request != null ? request.cycleMode() : null;
        LocalDate startsAt = request != null ? request.startsAt() : null;
        LocalDate endsAt = request != null ? request.endsAt() : null;
        return rolloverSupport.openOrRolloverCycle(user, mode, startsAt, endsAt);
    }

    @Transactional
    public BudgetCycleResponse triggerPayoutToday(PayoutTodayRequest request) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        User user = userFinder.findById(tenantId);
        LocalDate endsAt = request != null ? request.endsAt() : null;
        return rolloverSupport.openOrRolloverCycle(user, CycleMode.PAYOUT_TRIGGERED, null, endsAt);
    }

    @Transactional(readOnly = true)
    public BudgetCycleResponse getCurrentOpenCycle() {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        User user = userFinder.findById(tenantId);
        BudgetCycle cycle = budgetCycleFinder.findOpenByTenantId(tenantId);
        List<Envelope> envelopes = envelopeFinder.findAllByCycleIdAndTenantId(cycle.getId(), tenantId);
        return budgetMapper.toCycleResponse(cycle, envelopes, user.getTimezone());
    }

    @Transactional(readOnly = true)
    public List<BudgetCycleResponse> listCycles() {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        User user = userFinder.findById(tenantId);
        return budgetCycleFinder.findAllByTenantId(tenantId).stream()
                .map(cycle -> budgetMapper.toCycleResponse(
                        cycle,
                        envelopeFinder.findAllByCycleIdAndTenantId(cycle.getId(), tenantId),
                        user.getTimezone()
                ))
                .toList();
    }
}
