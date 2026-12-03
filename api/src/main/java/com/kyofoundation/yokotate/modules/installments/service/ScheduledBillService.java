package com.kyofoundation.yokotate.modules.installments.service;

import com.kyofoundation.yokotate.common.security.TenantContext;
import com.kyofoundation.yokotate.modules.accounts.entity.Account;
import com.kyofoundation.yokotate.modules.accounts.entity.Category;
import com.kyofoundation.yokotate.modules.accounts.finder.AccountFinder;
import com.kyofoundation.yokotate.modules.accounts.finder.CategoryFinder;
import com.kyofoundation.yokotate.modules.installments.dto.request.CreateScheduledBillRequest;
import com.kyofoundation.yokotate.modules.installments.dto.request.SettleScheduledBillRequest;
import com.kyofoundation.yokotate.modules.installments.dto.request.UpdateScheduledBillRequest;
import com.kyofoundation.yokotate.modules.installments.dto.response.ScheduledBillResponse;
import com.kyofoundation.yokotate.modules.installments.entity.ScheduledBill;
import com.kyofoundation.yokotate.modules.installments.enums.ScheduledBillStatus;
import com.kyofoundation.yokotate.modules.installments.finder.ScheduledBillFinder;
import com.kyofoundation.yokotate.modules.installments.mapper.ScheduledBillMapper;
import com.kyofoundation.yokotate.modules.installments.repository.ScheduledBillRepository;
import com.kyofoundation.yokotate.modules.installments.support.ScheduledBillSupport;
import com.kyofoundation.yokotate.modules.installments.validator.ScheduledBillValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Orquestração do CRUD e liquidação de contas agendadas e recorrentes (RF16).
 */
@Service
@RequiredArgsConstructor
public class ScheduledBillService {

    private final TenantContext tenantContext;
    private final CategoryFinder categoryFinder;
    private final AccountFinder accountFinder;
    private final ScheduledBillFinder scheduledBillFinder;
    private final ScheduledBillValidator scheduledBillValidator;
    private final ScheduledBillMapper scheduledBillMapper;
    private final ScheduledBillSupport scheduledBillSupport;
    private final ScheduledBillRepository scheduledBillRepository;

    @Transactional
    public ScheduledBillResponse createBill(CreateScheduledBillRequest request) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        Category category = categoryFinder.findAccessibleById(request.categoryId(), tenantId);
        String currency = scheduledBillValidator.validateAndResolveCurrency(request.currency());

        ScheduledBill saved = scheduledBillRepository.save(
                scheduledBillMapper.toEntity(request, tenantId, category, currency)
        );
        return scheduledBillMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ScheduledBillResponse> listBills(ScheduledBillStatus statusFilter) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        return scheduledBillFinder.findByTenantId(tenantId, statusFilter).stream()
                .map(scheduledBillMapper::toResponse)
                .toList();
    }

    @Transactional
    public ScheduledBillResponse updateBill(UUID billId, UpdateScheduledBillRequest request) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        ScheduledBill existing = scheduledBillFinder.findByIdAndTenantId(billId, tenantId);
        scheduledBillValidator.validateUpdate(existing, request, tenantId);

        Category newCategory = request.categoryId() != null
                ? categoryFinder.findAccessibleById(request.categoryId(), tenantId)
                : null;
        scheduledBillMapper.applyUpdate(existing, request, newCategory);
        return scheduledBillMapper.toResponse(scheduledBillRepository.save(existing));
    }

    @Transactional
    public ScheduledBillResponse settleBill(UUID billId, SettleScheduledBillRequest request) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        ScheduledBill bill = scheduledBillFinder.findByIdAndTenantId(billId, tenantId);
        Account payingAccount = accountFinder.findByIdAndTenantId(request.accountId(), tenantId);
        scheduledBillValidator.validateSettlement(bill, payingAccount, tenantId);

        Instant occurredAt = request.occurredAt() != null ? request.occurredAt() : Instant.now();
        ScheduledBill settled = scheduledBillSupport.settleBillAndScheduleNext(bill, payingAccount, occurredAt);
        return scheduledBillMapper.toResponse(settled);
    }

    @Transactional
    public void deleteBill(UUID billId) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        ScheduledBill existing = scheduledBillFinder.findByIdAndTenantId(billId, tenantId);
        scheduledBillValidator.validateDelete(existing, tenantId);
        scheduledBillRepository.delete(existing);
    }
}
