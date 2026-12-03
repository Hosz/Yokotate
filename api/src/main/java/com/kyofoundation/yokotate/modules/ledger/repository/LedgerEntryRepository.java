package com.kyofoundation.yokotate.modules.ledger.repository;

import com.kyofoundation.yokotate.common.security.TenantScopedRepository;
import com.kyofoundation.yokotate.modules.ledger.entity.LedgerEntry;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.UUID;

public interface LedgerEntryRepository
        extends TenantScopedRepository<LedgerEntry, UUID>, JpaSpecificationExecutor<LedgerEntry> {

    boolean existsByReversedEntryId(UUID reversedEntryId);

    List<LedgerEntry> findTop50ByTenantIdOrderByOccurredAtDesc(UUID tenantId);
}
