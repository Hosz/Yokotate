package com.kyofoundation.yokotate.modules.ledger.finder;

import com.kyofoundation.yokotate.common.exception.ResourceNotFoundException;
import com.kyofoundation.yokotate.modules.ledger.entity.LedgerEntry;
import com.kyofoundation.yokotate.modules.ledger.repository.LedgerEntryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Finder dedicado para lançamentos contábeis escopados por tenantId (RF02, RNF09).
 */
@Component
@RequiredArgsConstructor
public class LedgerEntryFinder {

    private final LedgerEntryRepository ledgerEntryRepository;

    public LedgerEntry findByIdAndTenantId(UUID entryId, UUID tenantId) {
        return ledgerEntryRepository.findByIdAndTenantId(entryId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Lançamento contábil não encontrado."));
    }

    public List<LedgerEntry> findRecentByTenantId(UUID tenantId) {
        return ledgerEntryRepository.findTop50ByTenantIdOrderByOccurredAtDesc(tenantId);
    }
}
