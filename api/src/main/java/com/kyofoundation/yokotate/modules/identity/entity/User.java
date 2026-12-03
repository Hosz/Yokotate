package com.kyofoundation.yokotate.modules.identity.entity;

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
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/**
 * Entidade raiz de usuário / tenant individual (RF01, RF02, RNF10).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@ToString(exclude = "passwordHash")
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "email", nullable = false, unique = true, length = 255)
    private String email;

    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    @Column(name = "display_name", nullable = false, length = 120)
    private String displayName;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "base_currency", nullable = false, length = 3)
    private String baseCurrency;

    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_cycle_mode", nullable = false, length = 24)
    private CycleMode preferredCycleMode;

    @Column(name = "expected_monthly_income_cents", nullable = false)
    private Long expectedMonthlyIncomeCents;

    @Column(name = "auto_approve_enabled", nullable = false)
    private boolean autoApproveEnabled;

    @Column(name = "timezone", nullable = false, length = 64)
    private String timezone;

    @Column(name = "anonymized_at")
    private Instant anonymizedAt;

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
        if (preferredCycleMode == null) {
            preferredCycleMode = CycleMode.CALENDAR_MONTH;
        }
        if (expectedMonthlyIncomeCents == null) {
            expectedMonthlyIncomeCents = 0L;
        }
        if (timezone == null) {
            timezone = "America/Sao_Paulo";
        }
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }
}
