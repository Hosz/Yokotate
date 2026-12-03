package com.kyofoundation.yokotate.modules.budget.entity;

import com.kyofoundation.yokotate.common.security.TenantOwnedEntity;
import com.kyofoundation.yokotate.modules.budget.enums.CycleStatus;
import com.kyofoundation.yokotate.modules.identity.enums.CycleMode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Ciclo orçamentário OBZ do tenant (mês calendário ou gatilho manual "Recebi hoje").
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@Entity
@Table(name = "budget_cycles")
public class BudgetCycle implements TenantOwnedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "reference_month", nullable = false)
    private LocalDate referenceMonth;

    @Enumerated(EnumType.STRING)
    @Column(name = "cycle_mode", nullable = false, length = 24)
    private CycleMode cycleMode;

    @Column(name = "starts_at", nullable = false)
    private LocalDate startsAt;

    @Column(name = "ends_at", nullable = false)
    private LocalDate endsAt;

    @Column(name = "payout_declared_at")
    private Instant payoutDeclaredAt;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "base_currency", nullable = false, length = 3)
    private String baseCurrency;

    @Column(name = "received_income_cents", nullable = false)
    private Long receivedIncomeCents;

    @Column(name = "carried_over_from_previous_cents", nullable = false)
    private Long carriedOverFromPreviousCents;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private CycleStatus status;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
        if (baseCurrency == null) {
            baseCurrency = "BRL";
        }
        if (receivedIncomeCents == null) {
            receivedIncomeCents = 0L;
        }
        if (carriedOverFromPreviousCents == null) {
            carriedOverFromPreviousCents = 0L;
        }
        if (status == null) {
            status = CycleStatus.OPEN;
        }
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }
}
