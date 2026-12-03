package com.kyofoundation.yokotate.modules.installments.mapper;

import com.kyofoundation.yokotate.modules.accounts.entity.Category;
import com.kyofoundation.yokotate.modules.installments.dto.request.CreateScheduledBillRequest;
import com.kyofoundation.yokotate.modules.installments.dto.request.UpdateScheduledBillRequest;
import com.kyofoundation.yokotate.modules.installments.dto.response.ScheduledBillResponse;
import com.kyofoundation.yokotate.modules.installments.entity.ScheduledBill;
import com.kyofoundation.yokotate.modules.installments.enums.BillRecurrence;
import com.kyofoundation.yokotate.modules.installments.enums.ScheduledBillStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Mapper dedicado entre entidade ScheduledBill e DTOs.
 */
@Component
public class ScheduledBillMapper {

    public ScheduledBill toEntity(
            CreateScheduledBillRequest request,
            UUID tenantId,
            Category category,
            String normalizedCurrency
    ) {
        return ScheduledBill.builder()
                .tenantId(tenantId)
                .category(category)
                .description(request.description().trim())
                .amountCents(request.amountCents())
                .currency(normalizedCurrency)
                .dueDate(request.dueDate())
                .recurrence(request.recurrence())
                .status(ScheduledBillStatus.PENDING)
                .build();
    }

    public ScheduledBill toInstallmentBill(
            UUID tenantId,
            Category category,
            String baseDescription,
            short installmentNumber,
            short totalInstallments,
            long amountCents,
            String currency,
            LocalDate dueDate
    ) {
        String label = baseDescription + " (" + installmentNumber + "/" + totalInstallments + ")";
        String safeDescription = label.length() <= 200 ? label : label.substring(0, 200);
        return ScheduledBill.builder()
                .tenantId(tenantId)
                .category(category)
                .description(safeDescription)
                .amountCents(amountCents)
                .currency(currency)
                .dueDate(dueDate)
                .recurrence(BillRecurrence.ONCE)
                .status(ScheduledBillStatus.PENDING)
                .build();
    }

    public ScheduledBill toNextRecurrence(ScheduledBill settledBill, LocalDate nextDueDate) {
        return ScheduledBill.builder()
                .tenantId(settledBill.getTenantId())
                .category(settledBill.getCategory())
                .description(settledBill.getDescription())
                .amountCents(settledBill.getAmountCents())
                .currency(settledBill.getCurrency())
                .dueDate(nextDueDate)
                .recurrence(settledBill.getRecurrence())
                .status(ScheduledBillStatus.PENDING)
                .build();
    }

    public void applyUpdate(ScheduledBill bill, UpdateScheduledBillRequest request, Category newCategory) {
        if (newCategory != null) {
            bill.setCategory(newCategory);
        }
        if (request.description() != null) {
            bill.setDescription(request.description().trim());
        }
        if (request.amountCents() != null) {
            bill.setAmountCents(request.amountCents());
        }
        if (request.dueDate() != null) {
            bill.setDueDate(request.dueDate());
        }
        if (request.recurrence() != null) {
            bill.setRecurrence(request.recurrence());
        }
        if (request.status() != null) {
            bill.setStatus(request.status());
        }
    }

    public ScheduledBillResponse toResponse(ScheduledBill bill) {
        return new ScheduledBillResponse(
                bill.getId(),
                bill.getCategory().getId(),
                bill.getDescription(),
                bill.getAmountCents(),
                bill.getCurrency(),
                bill.getDueDate(),
                bill.getRecurrence(),
                bill.getStatus(),
                bill.getSettledLedgerEntryId(),
                bill.getCreatedAt()
        );
    }
}
