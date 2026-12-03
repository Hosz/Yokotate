package com.kyofoundation.yokotate.modules.installments.support;

import com.kyofoundation.yokotate.modules.accounts.entity.Account;
import com.kyofoundation.yokotate.modules.accounts.entity.Category;
import com.kyofoundation.yokotate.modules.accounts.entity.CreditCard;
import com.kyofoundation.yokotate.modules.accounts.entity.CreditCardStatement;
import com.kyofoundation.yokotate.modules.accounts.enums.CreditCardStatementStatus;
import com.kyofoundation.yokotate.modules.accounts.enums.EnvelopeBucket;
import com.kyofoundation.yokotate.modules.accounts.finder.CreditCardFinder;
import com.kyofoundation.yokotate.modules.accounts.finder.CreditCardStatementFinder;
import com.kyofoundation.yokotate.modules.accounts.repository.AccountRepository;
import com.kyofoundation.yokotate.modules.accounts.repository.CreditCardRepository;
import com.kyofoundation.yokotate.modules.accounts.repository.CreditCardStatementRepository;
import com.kyofoundation.yokotate.modules.budget.entity.BudgetCycle;
import com.kyofoundation.yokotate.modules.budget.entity.Envelope;
import com.kyofoundation.yokotate.modules.budget.finder.BudgetCycleFinder;
import com.kyofoundation.yokotate.modules.budget.finder.EnvelopeFinder;
import com.kyofoundation.yokotate.modules.budget.repository.EnvelopeRepository;
import com.kyofoundation.yokotate.modules.fx.dto.payload.FxConversionResult;
import com.kyofoundation.yokotate.modules.fx.support.FxArithmeticSupport;
import com.kyofoundation.yokotate.modules.installments.dto.request.CreateInstallmentPlanRequest;
import com.kyofoundation.yokotate.modules.installments.entity.InstallmentItem;
import com.kyofoundation.yokotate.modules.installments.entity.InstallmentPlan;
import com.kyofoundation.yokotate.modules.installments.entity.ScheduledBill;
import com.kyofoundation.yokotate.modules.installments.enums.InstallmentItemStatus;
import com.kyofoundation.yokotate.modules.installments.enums.PaymentMethod;
import com.kyofoundation.yokotate.modules.installments.enums.ScheduledBillStatus;
import com.kyofoundation.yokotate.modules.installments.mapper.InstallmentMapper;
import com.kyofoundation.yokotate.modules.installments.mapper.ScheduledBillMapper;
import com.kyofoundation.yokotate.modules.installments.repository.InstallmentItemRepository;
import com.kyofoundation.yokotate.modules.installments.repository.InstallmentPlanRepository;
import com.kyofoundation.yokotate.modules.installments.repository.ScheduledBillRepository;
import com.kyofoundation.yokotate.modules.ledger.dto.payload.InternalLedgerPostingCommand;
import com.kyofoundation.yokotate.modules.ledger.entity.LedgerEntry;
import com.kyofoundation.yokotate.modules.ledger.enums.LedgerDirection;
import com.kyofoundation.yokotate.modules.ledger.enums.LedgerEntryType;
import com.kyofoundation.yokotate.modules.ledger.service.LedgerPostingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Orquestra comprometimento imediato do total, alocação mensal em faturas/contas/envelopes (RN05)
 * e liquidação atômica de parcelas (PROJECTED -> POSTED).
 */
@Component
@RequiredArgsConstructor
public class InstallmentLifecycleSupport {

    private final InstallmentPlanRepository planRepository;
    private final InstallmentItemRepository itemRepository;
    private final ScheduledBillRepository scheduledBillRepository;
    private final AccountRepository accountRepository;
    private final CreditCardRepository creditCardRepository;
    private final CreditCardFinder creditCardFinder;
    private final CreditCardStatementFinder statementFinder;
    private final CreditCardStatementRepository statementRepository;
    private final BudgetCycleFinder budgetCycleFinder;
    private final EnvelopeFinder envelopeFinder;
    private final EnvelopeRepository envelopeRepository;
    private final InstallmentMapper installmentMapper;
    private final ScheduledBillMapper scheduledBillMapper;
    private final InstallmentSplitSupport splitSupport;
    private final FxArithmeticSupport fxArithmeticSupport;
    private final LedgerPostingService ledgerPostingService;

    public CreatedPlanBundle createPlanAndAllocate(
            CreateInstallmentPlanRequest request,
            UUID tenantId,
            Account account,
            CreditCard creditCard,
            Category category,
            FxConversionResult fx
    ) {
        InstallmentPlan savedPlan = planRepository.save(
                installmentMapper.toPlanEntity(request, tenantId, account, category, fx)
        );

        commitTotalBalanceOrLimit(request.paymentMethod(), account, creditCard, request.originalTotalCents());

        List<Long> splitAmounts = splitSupport.splitAmountsDeterministically(
                request.originalTotalCents(),
                request.totalInstallments()
        );
        List<InstallmentItem> items = new ArrayList<>(request.totalInstallments());

        LocalDate baseDueDate = request.firstDueDate() != null ? request.firstDueDate() : request.purchaseDate();
        LocalDate firstStatementMonth = request.paymentMethod() == PaymentMethod.CREDIT_CARD
                ? splitSupport.resolveFirstStatementMonth(request.purchaseDate(), creditCard)
                : null;

        Optional<BudgetCycle> openCycleOpt = budgetCycleFinder.findOptionalOpenByTenantId(tenantId);

        for (int i = 0; i < splitAmounts.size(); i++) {
            short number = (short) (i + 1);
            long itemAmount = splitAmounts.get(i);
            CreditCardStatement statement = null;
            ScheduledBill bill = null;
            LocalDate referenceMonth;
            LocalDate dueDate;

            if (request.paymentMethod() == PaymentMethod.CREDIT_CARD) {
                referenceMonth = firstStatementMonth.plusMonths(i);
                statement = findOrCreateStatement(creditCard, tenantId, referenceMonth);
                dueDate = statement.getDueDate();
                statement.setCommittedCents(Math.addExact(statement.getCommittedCents(), itemAmount));
                statementRepository.save(statement);
            } else {
                dueDate = baseDueDate.plusMonths(i);
                referenceMonth = dueDate.withDayOfMonth(1);
                bill = scheduledBillRepository.save(
                        scheduledBillMapper.toInstallmentBill(
                                tenantId,
                                category,
                                savedPlan.getDescription(),
                                number,
                                request.totalInstallments(),
                                itemAmount,
                                account.getCurrency(),
                                dueDate
                        )
                );
            }

            InstallmentItem savedItem = itemRepository.save(
                    installmentMapper.toItemEntity(
                            tenantId, savedPlan, statement, bill, number, referenceMonth, dueDate, itemAmount
                    )
            );
            items.add(savedItem);

            preCommitInOpenCycleIfMatchingMonth(
                    openCycleOpt,
                    tenantId,
                    savedPlan.getEnvelopeBucket(),
                    referenceMonth,
                    itemAmount,
                    savedPlan.getFxRate()
            );
        }

        return new CreatedPlanBundle(savedPlan, items);
    }

    public InstallmentItem settleItem(InstallmentItem item, Instant occurredAt) {
        InstallmentPlan plan = item.getPlan();
        UUID tenantId = item.getTenantId();
        Account account = plan.getAccount();

        Optional<BudgetCycle> openCycleOpt = budgetCycleFinder.findOptionalOpenByTenantId(tenantId);
        boolean matchesOpenCycleMonth = openCycleOpt.isPresent()
                && openCycleOpt.get().getReferenceMonth().equals(item.getReferenceMonth());

        UUID targetEnvelopeId = matchesOpenCycleMonth
                ? envelopeFinder.findByCycleIdAndTenantIdAndBucket(
                        openCycleOpt.get().getId(), tenantId, plan.getEnvelopeBucket()
                ).getId()
                : null;

        String entryDescription = plan.getDescription()
                + " (" + item.getInstallmentNumber() + "/" + plan.getTotalInstallments() + ")";

        LedgerEntry postedEntry = ledgerPostingService.postInternalEntry(
                new InternalLedgerPostingCommand(
                        tenantId,
                        account.getId(),
                        plan.getCategory().getId(),
                        targetEnvelopeId,
                        null,
                        LedgerEntryType.EXPENSE,
                        LedgerDirection.DEBIT,
                        item.getAmountCents(),
                        entryDescription,
                        occurredAt,
                        matchesOpenCycleMonth
                )
        );

        releaseCommitmentAfterSettlement(plan, account, item);

        item.setStatus(InstallmentItemStatus.POSTED);
        item.setLedgerEntryId(postedEntry.getId());
        InstallmentItem savedItem = itemRepository.save(item);

        if (item.getScheduledBill() != null) {
            ScheduledBill bill = item.getScheduledBill();
            bill.setStatus(ScheduledBillStatus.SETTLED);
            bill.setSettledLedgerEntryId(postedEntry.getId());
            scheduledBillRepository.save(bill);
        }

        return savedItem;
    }

    private void commitTotalBalanceOrLimit(
            PaymentMethod method,
            Account account,
            CreditCard creditCard,
            long totalAmountCents
    ) {
        if (method == PaymentMethod.CREDIT_CARD) {
            creditCard.setCommittedFutureCents(Math.addExact(creditCard.getCommittedFutureCents(), totalAmountCents));
            creditCardRepository.save(creditCard);
        } else {
            account.setReservedForInstallmentsCents(
                    Math.addExact(account.getReservedForInstallmentsCents(), totalAmountCents)
            );
            accountRepository.save(account);
        }
    }

    private void releaseCommitmentAfterSettlement(
            InstallmentPlan plan,
            Account account,
            InstallmentItem item
    ) {
        if (plan.getPaymentMethod() == PaymentMethod.CREDIT_CARD) {
            CreditCard card = creditCardFinder.findByAccountIdAndTenantId(account.getId(), plan.getTenantId());
            card.setCommittedFutureCents(Math.max(0L, card.getCommittedFutureCents() - item.getAmountCents()));
            creditCardRepository.save(card);

            CreditCardStatement statement = item.getStatement();
            if (statement != null) {
                long newPaid = Math.addExact(statement.getPaidCents(), item.getAmountCents());
                statement.setPaidCents(newPaid);
                if (newPaid >= statement.getCommittedCents()) {
                    statement.setStatus(CreditCardStatementStatus.PAID);
                }
                statementRepository.save(statement);
            }
        } else {
            long updatedReserved = Math.max(0L, account.getReservedForInstallmentsCents() - item.getAmountCents());
            account.setReservedForInstallmentsCents(updatedReserved);
            accountRepository.save(account);
        }
    }

    private CreditCardStatement findOrCreateStatement(
            CreditCard creditCard,
            UUID tenantId,
            LocalDate referenceMonth
    ) {
        return statementFinder.findByCardAndMonth(creditCard.getAccountId(), tenantId, referenceMonth)
                .orElseGet(() -> statementRepository.save(
                        CreditCardStatement.builder()
                                .tenantId(tenantId)
                                .creditCard(creditCard)
                                .referenceMonth(referenceMonth)
                                .closingDate(splitSupport.resolveClosingDate(referenceMonth, creditCard.getClosingDay()))
                                .dueDate(splitSupport.resolveDueDate(
                                        referenceMonth,
                                        creditCard.getClosingDay(),
                                        creditCard.getDueDay()
                                ))
                                .committedCents(0L)
                                .paidCents(0L)
                                .status(CreditCardStatementStatus.OPEN)
                                .build()
                ));
    }

    private void preCommitInOpenCycleIfMatchingMonth(
            Optional<BudgetCycle> openCycleOpt,
            UUID tenantId,
            EnvelopeBucket bucket,
            LocalDate itemReferenceMonth,
            long itemAmountCents,
            BigDecimal fxRate
    ) {
        if (openCycleOpt.isEmpty() || !openCycleOpt.get().getReferenceMonth().equals(itemReferenceMonth)) {
            return;
        }
        Envelope envelope = envelopeFinder.findByCycleIdAndTenantIdAndBucket(
                openCycleOpt.get().getId(),
                tenantId,
                bucket
        );
        long baseAmount = fxArithmeticSupport.convertCents(itemAmountCents, fxRate);
        envelope.setPreCommittedInstallmentsCents(
                Math.addExact(envelope.getPreCommittedInstallmentsCents(), baseAmount)
        );
        envelopeRepository.save(envelope);
    }

    public record CreatedPlanBundle(InstallmentPlan plan, List<InstallmentItem> items) {
    }
}
