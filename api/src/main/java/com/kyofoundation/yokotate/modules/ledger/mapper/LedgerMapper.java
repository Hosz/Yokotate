package com.kyofoundation.yokotate.modules.ledger.mapper;

import com.kyofoundation.yokotate.modules.accounts.entity.Account;
import com.kyofoundation.yokotate.modules.accounts.entity.Category;
import com.kyofoundation.yokotate.modules.budget.entity.Envelope;
import com.kyofoundation.yokotate.modules.fx.dto.payload.FxConversionResult;
import com.kyofoundation.yokotate.modules.ledger.dto.payload.InternalLedgerPostingCommand;
import com.kyofoundation.yokotate.modules.ledger.dto.payload.LedgerEntryPostedEvent;
import com.kyofoundation.yokotate.modules.ledger.dto.request.PostLedgerEntryRequest;
import com.kyofoundation.yokotate.modules.ledger.dto.response.LedgerEntryResponse;
import com.kyofoundation.yokotate.modules.ledger.entity.LedgerEntry;
import com.kyofoundation.yokotate.modules.ledger.enums.LedgerDirection;
import com.kyofoundation.yokotate.modules.ledger.enums.LedgerEntryType;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/**
 * Mapper dedicado entre entidade LedgerEntry, comandos internos e DTOs.
 */
@Component
public class LedgerMapper {

    public InternalLedgerPostingCommand toInternalCommand(
            UUID tenantId,
            PostLedgerEntryRequest request,
            LedgerDirection effectiveDirection
    ) {
        return new InternalLedgerPostingCommand(
                tenantId,
                request.accountId(),
                request.categoryId(),
                request.envelopeId(),
                null,
                request.entryType(),
                effectiveDirection,
                request.amountCents(),
                request.description().trim(),
                request.occurredAt() != null ? request.occurredAt() : Instant.now(),
                false
        );
    }

    public LedgerEntry toNewEntry(
            InternalLedgerPostingCommand command,
            Account account,
            Envelope envelope,
            Category category,
            FxConversionResult fx
    ) {
        return LedgerEntry.builder()
                .tenantId(command.tenantId())
                .account(account)
                .envelope(envelope)
                .category(category)
                .rawTransactionId(command.rawTransactionId())
                .entryType(command.entryType())
                .direction(command.direction())
                .originalAmountCents(command.originalAmountCents())
                .originalCurrency(account.getCurrency())
                .fxRate(fx.fxRate())
                .baseAmountCents(fx.baseAmountCents())
                .description(truncateDescription(command.description()))
                .occurredAt(command.occurredAt())
                .build();
    }

    public LedgerEntry toReversalEntry(
            LedgerEntry original,
            LedgerDirection reversalDirection,
            String reason
    ) {
        String baseDesc = (reason != null && !reason.isBlank())
                ? "Estorno (" + reason.trim() + "): " + original.getDescription()
                : "Estorno: " + original.getDescription();

        return LedgerEntry.builder()
                .tenantId(original.getTenantId())
                .account(original.getAccount())
                .envelope(original.getEnvelope())
                .category(original.getCategory())
                .entryType(LedgerEntryType.REVERSAL)
                .direction(reversalDirection)
                .originalAmountCents(original.getOriginalAmountCents())
                .originalCurrency(original.getOriginalCurrency())
                .fxRate(original.getFxRate())
                .baseAmountCents(original.getBaseAmountCents())
                .description(truncateDescription(baseDesc))
                .occurredAt(Instant.now())
                .reversedEntryId(original.getId())
                .build();
    }

    public LedgerEntryResponse toResponse(LedgerEntry entry) {
        return new LedgerEntryResponse(
                entry.getId(),
                entry.getAccount().getId(),
                entry.getEnvelope() != null ? entry.getEnvelope().getId() : null,
                entry.getCategory() != null ? entry.getCategory().getId() : null,
                entry.getEntryType(),
                entry.getDirection(),
                entry.getOriginalAmountCents(),
                entry.getOriginalCurrency(),
                entry.getFxRate(),
                entry.getBaseAmountCents(),
                entry.getDescription(),
                entry.getOccurredAt(),
                entry.getReversedEntryId(),
                entry.getCreatedAt()
        );
    }

    public LedgerEntryPostedEvent toPostedEvent(LedgerEntry entry) {
        return new LedgerEntryPostedEvent(
                entry.getTenantId(),
                entry.getId(),
                entry.getAccount().getId(),
                entry.getEnvelope() != null ? entry.getEnvelope().getId() : null,
                entry.getCategory() != null ? entry.getCategory().getId() : null,
                entry.getEntryType(),
                entry.getDirection(),
                entry.getBaseAmountCents(),
                entry.getOccurredAt()
        );
    }

    private String truncateDescription(String value) {
        String trimmed = value.trim();
        return trimmed.length() <= 255 ? trimmed : trimmed.substring(0, 255);
    }
}
