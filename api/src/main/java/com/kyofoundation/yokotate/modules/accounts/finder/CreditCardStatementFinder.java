package com.kyofoundation.yokotate.modules.accounts.finder;

import com.kyofoundation.yokotate.modules.accounts.entity.CreditCardStatement;
import com.kyofoundation.yokotate.modules.accounts.repository.CreditCardStatementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Finder dedicado para faturas de cartão de crédito escopadas por tenantId.
 */
@Component
@RequiredArgsConstructor
public class CreditCardStatementFinder {

    private final CreditCardStatementRepository statementRepository;

    public Optional<CreditCardStatement> findByCardAndMonth(
            UUID creditCardId,
            UUID tenantId,
            LocalDate referenceMonth
    ) {
        return statementRepository.findByCreditCardAccountIdAndTenantIdAndReferenceMonth(
                creditCardId, tenantId, referenceMonth
        );
    }

    public List<CreditCardStatement> findAllByCardAndTenantId(UUID creditCardId, UUID tenantId) {
        return statementRepository.findAllByCreditCardAccountIdAndTenantIdOrderByReferenceMonthAsc(
                creditCardId, tenantId
        );
    }
}
