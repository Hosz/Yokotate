package com.kyofoundation.yokotate.modules.ledger.validator;

import com.kyofoundation.yokotate.common.exception.BadRequestException;
import com.kyofoundation.yokotate.common.exception.ConflictException;
import com.kyofoundation.yokotate.modules.ledger.entity.LedgerEntry;
import com.kyofoundation.yokotate.modules.ledger.enums.LedgerDirection;
import com.kyofoundation.yokotate.modules.ledger.enums.LedgerEntryType;
import com.kyofoundation.yokotate.modules.ledger.repository.LedgerEntryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Valida integridade de lançamentos contábeis, direções e unicidade de estorno (RNF09).
 */
@Component
@RequiredArgsConstructor
public class LedgerValidator {

    private final LedgerEntryRepository ledgerEntryRepository;

    public LedgerDirection resolveAndValidateDirection(
            LedgerEntryType entryType,
            LedgerDirection requestedDirection
    ) {
        if (entryType == LedgerEntryType.REVERSAL) {
            throw new BadRequestException("Estornos devem ser executados pelo endpoint dedicado de reversão.");
        }

        LedgerDirection effective = requestedDirection != null
                ? requestedDirection
                : inferDefaultDirection(entryType);

        if ((entryType == LedgerEntryType.INCOME || entryType == LedgerEntryType.TRANSFER_IN)
                && effective != LedgerDirection.CREDIT) {
            throw new BadRequestException("Lançamentos de entrada exigem direção CREDIT.");
        }
        if ((entryType == LedgerEntryType.EXPENSE
                || entryType == LedgerEntryType.TRANSFER_OUT
                || entryType == LedgerEntryType.VAULT_CONTRIBUTION)
                && effective != LedgerDirection.DEBIT) {
            throw new BadRequestException("Lançamentos de saída exigem direção DEBIT.");
        }
        return effective;
    }

    public void validatePosting(long originalAmountCents, String description) {
        if (originalAmountCents <= 0) {
            throw new BadRequestException("O valor do lançamento deve ser estritamente positivo.");
        }
        if (description == null || description.isBlank()) {
            throw new BadRequestException("A descrição do lançamento é obrigatória.");
        }
    }

    public void validateReversal(LedgerEntry original) {
        if (original.getEntryType() == LedgerEntryType.REVERSAL) {
            throw new ConflictException("Não é possível estornar um lançamento que já é um estorno.");
        }
        if (ledgerEntryRepository.existsByReversedEntryId(original.getId())) {
            throw new ConflictException("Este lançamento já foi estornado anteriormente.");
        }
    }

    public LedgerDirection oppositeDirection(LedgerDirection direction) {
        return direction == LedgerDirection.CREDIT ? LedgerDirection.DEBIT : LedgerDirection.CREDIT;
    }

    private LedgerDirection inferDefaultDirection(LedgerEntryType entryType) {
        return switch (entryType) {
            case INCOME, TRANSFER_IN -> LedgerDirection.CREDIT;
            case EXPENSE, TRANSFER_OUT, VAULT_CONTRIBUTION, FX_CONVERSION -> LedgerDirection.DEBIT;
            case REVERSAL -> throw new BadRequestException("Tipo inválido para lançamento direto.");
        };
    }
}
