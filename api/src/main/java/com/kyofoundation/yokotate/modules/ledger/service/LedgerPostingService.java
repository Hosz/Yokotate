package com.kyofoundation.yokotate.modules.ledger.service;

import com.kyofoundation.yokotate.common.security.TenantContext;
import com.kyofoundation.yokotate.modules.accounts.entity.Account;
import com.kyofoundation.yokotate.modules.accounts.entity.Category;
import com.kyofoundation.yokotate.modules.accounts.finder.AccountFinder;
import com.kyofoundation.yokotate.modules.accounts.finder.CategoryFinder;
import com.kyofoundation.yokotate.modules.budget.entity.Envelope;
import com.kyofoundation.yokotate.modules.fx.dto.payload.FxConversionResult;
import com.kyofoundation.yokotate.modules.fx.service.ExchangeRateService;
import com.kyofoundation.yokotate.modules.identity.entity.User;
import com.kyofoundation.yokotate.modules.identity.finder.UserFinder;
import com.kyofoundation.yokotate.modules.ledger.dto.payload.InternalLedgerPostingCommand;
import com.kyofoundation.yokotate.modules.ledger.dto.request.PostLedgerEntryRequest;
import com.kyofoundation.yokotate.modules.ledger.dto.request.ReverseLedgerEntryRequest;
import com.kyofoundation.yokotate.modules.ledger.dto.response.LedgerEntryResponse;
import com.kyofoundation.yokotate.modules.ledger.entity.LedgerEntry;
import com.kyofoundation.yokotate.modules.ledger.enums.LedgerDirection;
import com.kyofoundation.yokotate.modules.ledger.finder.LedgerEntryFinder;
import com.kyofoundation.yokotate.modules.ledger.mapper.LedgerMapper;
import com.kyofoundation.yokotate.modules.ledger.repository.LedgerEntryRepository;
import com.kyofoundation.yokotate.modules.ledger.support.LedgerBalanceSupport;
import com.kyofoundation.yokotate.modules.ledger.validator.LedgerValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Motor append-only do livro-razão financeiro com conversão cambial, bloqueio otimista e estornos (RNF03, RNF09).
 */
@Service
@RequiredArgsConstructor
public class LedgerPostingService {

    private final TenantContext tenantContext;
    private final UserFinder userFinder;
    private final AccountFinder accountFinder;
    private final CategoryFinder categoryFinder;
    private final LedgerEntryFinder ledgerEntryFinder;
    private final LedgerValidator ledgerValidator;
    private final LedgerMapper ledgerMapper;
    private final LedgerBalanceSupport ledgerBalanceSupport;
    private final ExchangeRateService exchangeRateService;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public LedgerEntryResponse postManualEntry(PostLedgerEntryRequest request) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        LedgerDirection effectiveDirection = ledgerValidator.resolveAndValidateDirection(
                request.entryType(),
                request.direction()
        );
        InternalLedgerPostingCommand command = ledgerMapper.toInternalCommand(tenantId, request, effectiveDirection);
        LedgerEntry saved = postInternalEntry(command);
        return ledgerMapper.toResponse(saved);
    }

    @Transactional
    public LedgerEntry postInternalEntry(InternalLedgerPostingCommand command) {
        ledgerValidator.validatePosting(command.originalAmountCents(), command.description());

        User user = userFinder.findById(command.tenantId());
        Account account = accountFinder.findByIdAndTenantId(command.accountId(), command.tenantId());
        Category category = command.categoryId() != null
                ? categoryFinder.findAccessibleById(command.categoryId(), command.tenantId())
                : null;
        Envelope envelope = ledgerBalanceSupport.resolveTargetEnvelope(
                command.tenantId(),
                command.envelopeId(),
                category
        );

        String baseCurrency = ledgerBalanceSupport.resolveBaseCurrency(command.tenantId(), user.getBaseCurrency());
        FxConversionResult fx = exchangeRateService.convertToBaseCurrency(
                command.originalAmountCents(),
                account.getCurrency(),
                baseCurrency,
                command.occurredAt()
        );

        ledgerBalanceSupport.applyPostingImpact(
                command.tenantId(),
                account,
                envelope,
                command.entryType(),
                command.direction(),
                command.originalAmountCents(),
                fx.baseAmountCents(),
                command.deductPreCommittedInstallment()
        );

        LedgerEntry saved = ledgerEntryRepository.save(
                ledgerMapper.toNewEntry(command, account, envelope, category, fx)
        );
        eventPublisher.publishEvent(ledgerMapper.toPostedEvent(saved));
        return saved;
    }

    @Transactional
    public LedgerEntryResponse reverseEntry(UUID entryId, ReverseLedgerEntryRequest request) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        LedgerEntry original = ledgerEntryFinder.findByIdAndTenantId(entryId, tenantId);
        ledgerValidator.validateReversal(original);

        LedgerDirection reversalDirection = ledgerValidator.oppositeDirection(original.getDirection());
        ledgerBalanceSupport.applyReversalImpact(original, reversalDirection);

        String reason = request != null ? request.reason() : null;
        LedgerEntry reversal = ledgerEntryRepository.save(
                ledgerMapper.toReversalEntry(original, reversalDirection, reason)
        );
        eventPublisher.publishEvent(ledgerMapper.toPostedEvent(reversal));
        return ledgerMapper.toResponse(reversal);
    }

    @Transactional(readOnly = true)
    public List<LedgerEntryResponse> listRecentEntries() {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        return ledgerEntryFinder.findRecentByTenantId(tenantId).stream()
                .map(ledgerMapper::toResponse)
                .toList();
    }
}
