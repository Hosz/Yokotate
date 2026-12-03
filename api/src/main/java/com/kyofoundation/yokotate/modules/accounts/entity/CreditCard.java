package com.kyofoundation.yokotate.modules.accounts.entity;

import com.kyofoundation.yokotate.common.security.TenantOwnedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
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
 * Especialização de conta para cartão de crédito com controle de limite comprometido (RF12, RN05).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "accountId")
@ToString(exclude = "account")
@Entity
@Table(name = "credit_cards")
public class CreditCard implements TenantOwnedEntity {

    @Id
    @Column(name = "account_id")
    private UUID accountId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "account_id")
    private Account account;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "credit_limit_cents", nullable = false)
    private Long creditLimitCents;

    @Column(name = "committed_future_cents", nullable = false)
    private Long committedFutureCents;

    @Column(name = "closing_day", nullable = false)
    private Short closingDay;

    @Column(name = "due_day", nullable = false)
    private Short dueDay;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    public long calculateAvailableLimitCents() {
        return Math.subtractExact(creditLimitCents, committedFutureCents);
    }

    @PrePersist
    void prePersist() {
        if (committedFutureCents == null) {
            committedFutureCents = 0L;
        }
    }
}
