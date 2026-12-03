package com.kyofoundation.yokotate.modules.installments.support;

import com.kyofoundation.yokotate.modules.accounts.entity.Account;
import com.kyofoundation.yokotate.modules.budget.entity.BudgetCycle;
import com.kyofoundation.yokotate.modules.budget.finder.BudgetCycleFinder;
import com.kyofoundation.yokotate.modules.budget.finder.EnvelopeFinder;
import com.kyofoundation.yokotate.modules.installments.entity.ScheduledBill;
import com.kyofoundation.yokotate.modules.installments.enums.BillRecurrence;
import com.kyofoundation.yokotate.modules.installments.enums.ScheduledBillStatus;
import com.kyofoundation.yokotate.modules.installments.mapper.ScheduledBillMapper;
import com.kyofoundation.yokotate.modules.installments.repository.ScheduledBillRepository;
import com.kyofoundation.yokotate.modules.ledger.dto.payload.InternalLedgerPostingCommand;
import com.kyofoundation.yokotate.modules.ledger.entity.LedgerEntry;
import com.kyofoundation.yokotate.modules.ledger.enums.LedgerDirection;
import com.kyofoundation.yokotate.modules.ledger.enums.LedgerEntryType;
import com.kyofoundation.yokotate.modules.ledger.service.LedgerPostingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Liquidação atômica de contas agendadas e geração automática da próxima recorrência (RF16).
 */
@Component
@RequiredArgsConstructor
public class ScheduledBillSupport {

    private final BudgetCycleFinder budgetCycleFinder;
    private final EnvelopeFinder envelopeFinder;
    private final LedgerPostingService ledgerPostingService;
    private final ScheduledBillRepository scheduledBillRepository;
    private final ScheduledBillMapper scheduledBillMapper;

    public ScheduledBill settleBillAndScheduleNext(
            ScheduledBill bill,
            Account payingAccount,
            Instant occurredAt
    ) {
        UUID tenantId = bill.getTenantId();
        Optional<BudgetCycle> openCycleOpt = budgetCycleFinder.findOptionalOpenByTenantId(tenantId);
        UUID envelopeId = openCycleOpt
                .map(cycle -> envelopeFinder.findByCycleIdAndTenantIdAndBucket(
                        cycle.getId(), tenantId, bill.getCategory().getEnvelopeBucket()
                ).getId())
                .orElse(null);

        LedgerEntry posted = ledgerPostingService.postInternalEntry(
                new InternalLedgerPostingCommand(
                        tenantId,
                        payingAccount.getId(),
                        bill.getCategory().getId(),
                        envelopeId,
                        null,
                        LedgerEntryType.EXPENSE,
                        LedgerDirection.DEBIT,
                        bill.getAmountCents(),
                        bill.getDescription(),
                        occurredAt,
                        false
                )
        );

        bill.setStatus(ScheduledBillStatus.SETTLED);
        bill.setSettledLedgerEntryId(posted.getId());
        ScheduledBill saved = scheduledBillRepository.save(bill);

        createNextOccurrenceIfRecurring(saved);
        return saved;
    }

    private void createNextOccurrenceIfRecurring(ScheduledBill settledBill) {
        LocalDate nextDueDate = switch (settledBill.getRecurrence()) {
            case ONCE -> null;
            case MONTHLY -> settledBill.getDueDate().plusMonths(1);
            case YEARLY -> settledBill.getDueDate().plusYears(1);
        };
        if (nextDueDate != null) {
            scheduledBillRepository.save(scheduledBillMapper.toNextRecurrence(settledBill, nextDueDate));
        }
    }
}
