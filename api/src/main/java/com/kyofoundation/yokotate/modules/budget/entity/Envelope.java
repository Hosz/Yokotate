package com.kyofoundation.yokotate.modules.budget.entity;

import com.kyofoundation.yokotate.common.security.TenantOwnedEntity;
import com.kyofoundation.yokotate.modules.accounts.enums.EnvelopeBucket;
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
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.UUID;

/**
 * Envelope mestre OBZ vinculado a um ciclo orçamentário com bloqueio otimista (RF10, RN01, RNF03).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@ToString(exclude = "cycle")
@Entity
@Table(name = "envelopes")
public class Envelope implements TenantOwnedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cycle_id", nullable = false)
    private BudgetCycle cycle;

    @Enumerated(EnumType.STRING)
    @Column(name = "bucket_type", nullable = false, length = 32)
    private EnvelopeBucket bucketType;

    @Column(name = "carried_over_cents", nullable = false)
    private Long carriedOverCents;

    @Column(name = "allocated_cents", nullable = false)
    private Long allocatedCents;

    @Column(name = "spent_cents", nullable = false)
    private Long spentCents;

    @Column(name = "pre_committed_installments_cents", nullable = false)
    private Long preCommittedInstallmentsCents;

    @Column(name = "is_protected", nullable = false)
    private boolean protectedReserve;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    public long calculateAvailableCents() {
        long totalBudget = Math.addExact(carriedOverCents, allocatedCents);
        long totalConsumed = Math.addExact(spentCents, preCommittedInstallmentsCents);
        return Math.subtractExact(totalBudget, totalConsumed);
    }

    public long calculateRolloverCarryOverCents() {
        long totalBudget = Math.addExact(carriedOverCents, allocatedCents);
        return Math.max(0L, Math.subtractExact(totalBudget, spentCents));
    }

    @PrePersist
    void prePersist() {
        if (carriedOverCents == null) {
            carriedOverCents = 0L;
        }
        if (allocatedCents == null) {
            allocatedCents = 0L;
        }
        if (spentCents == null) {
            spentCents = 0L;
        }
        if (preCommittedInstallmentsCents == null) {
            preCommittedInstallmentsCents = 0L;
        }
        if (bucketType == EnvelopeBucket.RESERVE_DEFENSE) {
            protectedReserve = true;
        }
    }
}
