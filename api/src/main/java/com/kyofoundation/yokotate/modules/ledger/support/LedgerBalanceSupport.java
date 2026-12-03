package com.kyofoundation.yokotate.modules.ledger.support;

import com.kyofoundation.yokotate.modules.accounts.entity.Account;
import com.kyofoundation.yokotate.modules.accounts.entity.Category;
import com.kyofoundation.yokotate.modules.accounts.repository.AccountRepository;
import com.kyofoundation.yokotate.modules.budget.entity.BudgetCycle;
import com.kyofoundation.yokotate.modules.budget.entity.Envelope;
import com.kyofoundation.yokotate.modules.budget.finder.BudgetCycleFinder;
import com.kyofoundation.yokotate.modules.budget.finder.EnvelopeFinder;
import com.kyofoundation.yokotate.modules.budget.repository.BudgetCycleRepository;
import com.kyofoundation.yokotate.modules.budget.repository.EnvelopeRepository;
import com.kyofoundation.yokotate.modules.ledger.entity.LedgerEntry;
import com.kyofoundation.yokotate.modules.ledger.enums.LedgerDirection;
import com.kyofoundation.yokotate.modules.ledger.enums.LedgerEntryType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * Atualiza saldos de Account, BudgetCycle e Envelope sob Optimistic Locking (@Version),
 * garantindo que estouro em FREE_LEISURE jamais debite automaticamente RESERVE_DEFENSE (RN01).
 */
@Component
@RequiredArgsConstructor
public class LedgerBalanceSupport {

    private final AccountRepository accountRepository;
    private final BudgetCycleFinder budgetCycleFinder;
    private final BudgetCycleRepository budgetCycleRepository;
    private final EnvelopeFinder envelopeFinder;
    private final EnvelopeRepository envelopeRepository;

    public Envelope resolveTargetEnvelope(UUID tenantId, UUID explicitEnvelopeId, Category category) {
        if (explicitEnvelopeId != null) {
            return envelopeFinder.findByIdAndTenantId(explicitEnvelopeId, tenantId);
        }
        if (category == null) {
            return null;
        }
        Optional<BudgetCycle> openCycleOpt = budgetCycleFinder.findOptionalOpenByTenantId(tenantId);
        if (openCycleOpt.isEmpty()) {
            return null;
        }
        return envelopeFinder.findByCycleIdAndTenantIdAndBucket(
                openCycleOpt.get().getId(),
                tenantId,
                category.getEnvelopeBucket()
        );
    }

    public String resolveBaseCurrency(UUID tenantId, String userBaseCurrency) {
        return budgetCycleFinder.findOptionalOpenByTenantId(tenantId)
                .map(BudgetCycle::getBaseCurrency)
                .orElse(userBaseCurrency);
    }

    public void applyPostingImpact(
            UUID tenantId,
            Account account,
            Envelope envelope,
            LedgerEntryType entryType,
            LedgerDirection direction,
            long originalAmountCents,
            long baseAmountCents,
            boolean deductPreCommittedInstallment
    ) {
        long updatedBalance = direction == LedgerDirection.CREDIT
                ? Math.addExact(account.getCurrentBalanceCents(), originalAmountCents)
                : Math.subtractExact(account.getCurrentBalanceCents(), originalAmountCents);
        account.setCurrentBalanceCents(updatedBalance);
        accountRepository.save(account);

        if (entryType == LedgerEntryType.INCOME && direction == LedgerDirection.CREDIT) {
            budgetCycleFinder.findOptionalOpenByTenantId(tenantId).ifPresent(openCycle -> {
                openCycle.setReceivedIncomeCents(Math.addExact(openCycle.getReceivedIncomeCents(), baseAmountCents));
                budgetCycleRepository.save(openCycle);
            });
        }

        // RN01: gasto em FREE_LEISURE debita exclusivamente o próprio envelope, nunca RESERVE_DEFENSE
        if (entryType == LedgerEntryType.EXPENSE && direction == LedgerDirection.DEBIT && envelope != null) {
            envelope.setSpentCents(Math.addExact(envelope.getSpentCents(), baseAmountCents));
            if (deductPreCommittedInstallment) {
                long remainingPreCommitted = Math.max(
                        0L,
                        envelope.getPreCommittedInstallmentsCents() - baseAmountCents
                );
                envelope.setPreCommittedInstallmentsCents(remainingPreCommitted);
            }
            envelopeRepository.save(envelope);
        }
    }

    public void applyReversalImpact(LedgerEntry original, LedgerDirection reversalDirection) {
        Account account = original.getAccount();
        long updatedBalance = reversalDirection == LedgerDirection.CREDIT
                ? Math.addExact(account.getCurrentBalanceCents(), original.getOriginalAmountCents())
                : Math.subtractExact(account.getCurrentBalanceCents(), original.getOriginalAmountCents());
        account.setCurrentBalanceCents(updatedBalance);
        accountRepository.save(account);

        if (original.getEntryType() == LedgerEntryType.EXPENSE && original.getEnvelope() != null) {
            Envelope envelope = original.getEnvelope();
            long updatedSpent = Math.max(0L, envelope.getSpentCents() - original.getBaseAmountCents());
            envelope.setSpentCents(updatedSpent);
            envelopeRepository.save(envelope);
        }

        if (original.getEntryType() == LedgerEntryType.INCOME) {
            budgetCycleFinder.findOptionalOpenByTenantId(original.getTenantId()).ifPresent(openCycle -> {
                long updatedIncome = Math.max(0L, openCycle.getReceivedIncomeCents() - original.getBaseAmountCents());
                openCycle.setReceivedIncomeCents(updatedIncome);
                budgetCycleRepository.save(openCycle);
            });
        }
    }
}
