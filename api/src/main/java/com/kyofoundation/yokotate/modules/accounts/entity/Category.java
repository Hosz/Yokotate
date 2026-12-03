package com.kyofoundation.yokotate.modules.accounts.entity;

import com.kyofoundation.yokotate.modules.accounts.enums.EnvelopeBucket;
import com.kyofoundation.yokotate.modules.accounts.enums.UrbanBuildingType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Categoria contábil de sistema (imutável) ou customizada por tenant_id (RF10, RF23).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@Entity
@Table(name = "categories")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id")
    private UUID tenantId;

    @Column(name = "name", nullable = false, length = 80)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "envelope_bucket", nullable = false, length = 32)
    private EnvelopeBucket envelopeBucket;

    @Enumerated(EnumType.STRING)
    @Column(name = "urban_building_type", nullable = false, length = 32)
    private UrbanBuildingType urbanBuildingType;

    @Column(name = "is_system", nullable = false)
    private boolean system;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        if (urbanBuildingType == null) {
            urbanBuildingType = UrbanBuildingType.NONE;
        }
    }
}
