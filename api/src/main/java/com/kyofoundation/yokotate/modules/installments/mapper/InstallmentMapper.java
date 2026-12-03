package com.kyofoundation.yokotate.modules.installments.mapper;

import com.kyofoundation.yokotate.modules.accounts.entity.Account;
import com.kyofoundation.yokotate.modules.accounts.entity.Category;
import com.kyofoundation.yokotate.modules.accounts.entity.CreditCardStatement;
import com.kyofoundation.yokotate.modules.fx.dto.payload.FxConversionResult;
import com.kyofoundation.yokotate.modules.installments.dto.request.CreateInstallmentPlanRequest;
import com.kyofoundation.yokotate.modules.installments.dto.response.InstallmentItemResponse;
import com.kyofoundation.yokotate.modules.installments.dto.response.InstallmentPlanResponse;
import com.kyofoundation.yokotate.modules.installments.entity.InstallmentItem;
import com.kyofoundation.yokotate.modules.installments.entity.InstallmentPlan;
import com.kyofoundation.yokotate.modules.installments.entity.ScheduledBill;
import com.kyofoundation.yokotate.modules.installments.enums.InstallmentItemStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Mapper dedicado entre planos/itens de parcelamento e DTOs.
 */
@Component
public class InstallmentMapper {

    public InstallmentPlan toPlanEntity(
            CreateInstallmentPlanRequest request,
            UUID tenantId,
            Account account,
            Category category,
            FxConversionResult fx
    ) {
        return InstallmentPlan.builder()
                .tenantId(tenantId)
                .account(account)
                .paymentMethod(request.paymentMethod())
                .category(category)
                .envelopeBucket(category.getEnvelopeBucket())
                .description(request.description().trim())
                .originalTotalCents(request.originalTotalCents())
                .originalCurrency(account.getCurrency())
                .fxRate(fx.fxRate())
                .baseTotalCents(fx.baseAmountCents())
                .totalInstallments(request.totalInstallments())
                .purchaseDate(request.purchaseDate())
                .build();
    }

    public InstallmentItem toItemEntity(
            UUID tenantId,
            InstallmentPlan plan,
            CreditCardStatement statement,
            ScheduledBill scheduledBill,
            short installmentNumber,
            LocalDate referenceMonth,
            LocalDate dueDate,
            long amountCents
    ) {
        return InstallmentItem.builder()
                .tenantId(tenantId)
                .plan(plan)
                .statement(statement)
                .scheduledBill(scheduledBill)
                .installmentNumber(installmentNumber)
                .referenceMonth(referenceMonth)
                .dueDate(dueDate)
                .amountCents(amountCents)
                .status(InstallmentItemStatus.PROJECTED)
                .build();
    }

    public InstallmentItemResponse toItemResponse(InstallmentItem item) {
        return new InstallmentItemResponse(
                item.getId(),
                item.getPlan().getId(),
                item.getInstallmentNumber(),
                item.getReferenceMonth(),
                item.getDueDate(),
                item.getAmountCents(),
                item.getStatement() != null ? item.getStatement().getId() : null,
                item.getScheduledBill() != null ? item.getScheduledBill().getId() : null,
                item.getLedgerEntryId(),
                item.getStatus()
        );
    }

    public InstallmentPlanResponse toPlanResponse(InstallmentPlan plan, List<InstallmentItem> items) {
        List<InstallmentItemResponse> itemResponses = items.stream()
                .map(this::toItemResponse)
                .toList();
        return new InstallmentPlanResponse(
                plan.getId(),
                plan.getAccount().getId(),
                plan.getPaymentMethod(),
                plan.getCategory().getId(),
                plan.getEnvelopeBucket(),
                plan.getDescription(),
                plan.getOriginalTotalCents(),
                plan.getOriginalCurrency(),
                plan.getFxRate(),
                plan.getBaseTotalCents(),
                plan.getTotalInstallments(),
                plan.getPurchaseDate(),
                plan.getCreatedAt(),
                itemResponses
        );
    }
}
