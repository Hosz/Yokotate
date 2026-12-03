package com.kyofoundation.yokotate.modules.ledger.enums;

/**
 * Tipos de lançamentos contábeis imutáveis no Ledger (RNF09).
 */
public enum LedgerEntryType {
    INCOME,
    EXPENSE,
    TRANSFER_IN,
    TRANSFER_OUT,
    FX_CONVERSION,
    VAULT_CONTRIBUTION,
    REVERSAL
}
