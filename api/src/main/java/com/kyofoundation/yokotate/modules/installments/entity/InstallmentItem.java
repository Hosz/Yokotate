package com.kyofoundation.yokotate.modules.installments.entity;

import com.kyofoundation.yokotate.common.security.TenantOwnedEntity;
import com.kyofoundation.yokotate.modules.accounts.entity.CreditCardStatement;
import com.kyofoundation.yokotate.modules.installments.enums.InstallmentItemStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Parcela mensal individual alocada a uma fatura de cartão ou conta agendada (RF12, RN05).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@ToString(exclude = {"plan", "statement", "scheduledBill"})
@Entity
@Table(name = "installment_items")
public class InstallmentItem implements TenantOwnedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private InstallmentPlan plan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "statement_id")
    private CreditCardStatement statement;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "scheduled_bill_id")
    private ScheduledBill scheduledBill;

    @Column(name = "installment_number", nullable = false)
    private Short installmentNumber;

    @Column(name = "reference_month", nullable = false)
    private LocalDate referenceMonth;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "amount_cents", nullable = false)
    private Long amountCents;

    @Column(name = "ledger_entry_id", unique = true)
    private UUID ledgerEntryId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private InstallmentItemStatus status;

    @PrePersist
    void prePersist() {
        if (status == null) {
            status = InstallmentItemStatus.PROJECTED;
        }
    }
}
