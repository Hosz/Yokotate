package com.kyofoundation.yokotate.modules.accounts.finder;

import com.kyofoundation.yokotate.common.exception.ResourceNotFoundException;
import com.kyofoundation.yokotate.modules.accounts.entity.CreditCard;
import com.kyofoundation.yokotate.modules.accounts.repository.CreditCardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Finder dedicado para cartões de crédito escopados por tenantId.
 */
@Component
@RequiredArgsConstructor
public class CreditCardFinder {

    private final CreditCardRepository creditCardRepository;

    public CreditCard findByAccountIdAndTenantId(UUID accountId, UUID tenantId) {
        return creditCardRepository.findByAccountIdAndTenantId(accountId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Cartão de crédito não encontrado."));
    }

    public Optional<CreditCard> findOptionalByAccountIdAndTenantId(UUID accountId, UUID tenantId) {
        return creditCardRepository.findByAccountIdAndTenantId(accountId, tenantId);
    }

    public List<CreditCard> findAllByTenantId(UUID tenantId) {
        return creditCardRepository.findAllByTenantId(tenantId);
    }
}
