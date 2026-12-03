-- ==============================================================================
-- LootFlow (Yokotate) - V3: Core Contábil, OBZ, Câmbio, Parcelamentos e Ledger Imutável
-- Requisitos: RF02, RF10, RF11, RF12, RF16, RF23, RNF03, RNF09, RN01, RN05
-- ==============================================================================

CREATE TABLE exchange_rates (
    id UUID PRIMARY KEY,
    from_currency CHAR(3) NOT NULL,
    to_currency CHAR(3) NOT NULL,
    rate NUMERIC(18,8) NOT NULL,
    source VARCHAR(64) NOT NULL,
    quoted_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_fx_from_currency_len CHECK (CHAR_LENGTH(from_currency) = 3 AND from_currency = UPPER(from_currency)),
    CONSTRAINT chk_fx_to_currency_len CHECK (CHAR_LENGTH(to_currency) = 3 AND to_currency = UPPER(to_currency)),
    CONSTRAINT chk_fx_rate_positive CHECK (rate > 0)
);

CREATE INDEX idx_fx_pair_date ON exchange_rates (from_currency, to_currency, quoted_at DESC);

CREATE TABLE accounts (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES users(id),
    connection_id UUID NULL,
    external_account_id VARCHAR(128) NULL,
    name VARCHAR(120) NOT NULL,
    account_type VARCHAR(32) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'BRL',
    current_balance_cents BIGINT NOT NULL DEFAULT 0,
    reserved_for_installments_cents BIGINT NOT NULL DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_accounts_type CHECK (account_type IN ('CHECKING', 'SAVINGS', 'WALLET', 'INVESTMENT', 'CREDIT_CARD')),
    CONSTRAINT chk_accounts_currency_len CHECK (CHAR_LENGTH(currency) = 3 AND currency = UPPER(currency)),
    CONSTRAINT chk_accounts_reserved_non_negative CHECK (reserved_for_installments_cents >= 0)
);

CREATE INDEX idx_accounts_tenant ON accounts (tenant_id);

CREATE TRIGGER trg_accounts_updated_at
BEFORE UPDATE ON accounts
FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TABLE credit_cards (
    account_id UUID PRIMARY KEY REFERENCES accounts(id),
    tenant_id UUID NOT NULL REFERENCES users(id),
    credit_limit_cents BIGINT NOT NULL,
    committed_future_cents BIGINT NOT NULL DEFAULT 0,
    closing_day SMALLINT NOT NULL,
    due_day SMALLINT NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_cc_limit_non_negative CHECK (credit_limit_cents >= 0),
    CONSTRAINT chk_cc_committed_non_negative CHECK (committed_future_cents >= 0),
    CONSTRAINT chk_cc_closing_day CHECK (closing_day BETWEEN 1 AND 31),
    CONSTRAINT chk_cc_due_day CHECK (due_day BETWEEN 1 AND 31)
);

CREATE INDEX idx_credit_cards_tenant ON credit_cards (tenant_id);

CREATE TABLE credit_card_statements (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES users(id),
    credit_card_id UUID NOT NULL REFERENCES credit_cards(account_id),
    reference_month DATE NOT NULL,
    closing_date DATE NOT NULL,
    due_date DATE NOT NULL,
    committed_cents BIGINT NOT NULL DEFAULT 0,
    paid_cents BIGINT NOT NULL DEFAULT 0,
    status VARCHAR(24) NOT NULL DEFAULT 'OPEN',
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_cc_stmt_committed_non_negative CHECK (committed_cents >= 0),
    CONSTRAINT chk_cc_stmt_paid_non_negative CHECK (paid_cents >= 0),
    CONSTRAINT chk_cc_stmt_status CHECK (status IN ('OPEN', 'CLOSED', 'PAID', 'OVERDUE')),
    CONSTRAINT uq_credit_card_statement_month UNIQUE (credit_card_id, reference_month)
);

CREATE INDEX idx_cc_statements_tenant_due ON credit_card_statements (tenant_id, due_date);

CREATE TABLE categories (
    id UUID PRIMARY KEY,
    tenant_id UUID NULL REFERENCES users(id),
    name VARCHAR(80) NOT NULL,
    envelope_bucket VARCHAR(32) NOT NULL,
    urban_building_type VARCHAR(32) NOT NULL DEFAULT 'NONE',
    is_system BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_categories_bucket CHECK (envelope_bucket IN ('FIXED_SURVIVAL', 'RESERVE_DEFENSE', 'FREE_LEISURE')),
    CONSTRAINT chk_categories_building CHECK (urban_building_type IN ('CONDOMINIUM', 'KONBINI', 'IZAKAYA_ARCADE', 'POWER_SUBSTATION', 'TELECOM_EXCHANGE', 'NONE')),
    CONSTRAINT chk_categories_system_tenant CHECK (
        (is_system = TRUE AND tenant_id IS NULL)
        OR (is_system = FALSE AND tenant_id IS NOT NULL)
    )
);

CREATE UNIQUE INDEX uq_categories_system_name ON categories (LOWER(name)) WHERE is_system = TRUE;
CREATE UNIQUE INDEX uq_categories_tenant_name ON categories (tenant_id, LOWER(name)) WHERE tenant_id IS NOT NULL;

CREATE TABLE budget_cycles (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES users(id),
    reference_month DATE NOT NULL,
    cycle_mode VARCHAR(24) NOT NULL DEFAULT 'CALENDAR_MONTH',
    starts_at DATE NOT NULL,
    ends_at DATE NOT NULL,
    payout_declared_at TIMESTAMPTZ NULL,
    base_currency CHAR(3) NOT NULL DEFAULT 'BRL',
    received_income_cents BIGINT NOT NULL DEFAULT 0,
    carried_over_from_previous_cents BIGINT NOT NULL DEFAULT 0,
    status VARCHAR(16) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_budget_cycle_mode CHECK (cycle_mode IN ('CALENDAR_MONTH', 'PAYOUT_TRIGGERED')),
    CONSTRAINT chk_budget_cycle_dates CHECK (ends_at >= starts_at),
    CONSTRAINT chk_budget_cycle_currency_len CHECK (CHAR_LENGTH(base_currency) = 3 AND base_currency = UPPER(base_currency)),
    CONSTRAINT chk_budget_cycle_income_non_negative CHECK (received_income_cents >= 0),
    CONSTRAINT chk_budget_cycle_carryover_non_negative CHECK (carried_over_from_previous_cents >= 0),
    CONSTRAINT chk_budget_cycle_status CHECK (status IN ('OPEN', 'CLOSED'))
);

CREATE UNIQUE INDEX uq_budget_cycle_open ON budget_cycles (tenant_id) WHERE status = 'OPEN';
CREATE INDEX idx_budget_cycles_tenant_ref ON budget_cycles (tenant_id, reference_month DESC);

CREATE TRIGGER trg_budget_cycles_updated_at
BEFORE UPDATE ON budget_cycles
FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TABLE envelopes (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES users(id),
    cycle_id UUID NOT NULL REFERENCES budget_cycles(id),
    bucket_type VARCHAR(32) NOT NULL,
    carried_over_cents BIGINT NOT NULL DEFAULT 0,
    allocated_cents BIGINT NOT NULL DEFAULT 0,
    spent_cents BIGINT NOT NULL DEFAULT 0,
    pre_committed_installments_cents BIGINT NOT NULL DEFAULT 0,
    is_protected BOOLEAN NOT NULL DEFAULT FALSE,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_envelope_bucket CHECK (bucket_type IN ('FIXED_SURVIVAL', 'RESERVE_DEFENSE', 'FREE_LEISURE')),
    CONSTRAINT chk_envelope_carryover_non_negative CHECK (carried_over_cents >= 0),
    CONSTRAINT chk_envelope_allocated_non_negative CHECK (allocated_cents >= 0),
    CONSTRAINT chk_envelope_spent_non_negative CHECK (spent_cents >= 0),
    CONSTRAINT chk_envelope_pre_committed_non_negative CHECK (pre_committed_installments_cents >= 0),
    CONSTRAINT chk_envelope_reserve_protected CHECK (bucket_type <> 'RESERVE_DEFENSE' OR is_protected = TRUE),
    CONSTRAINT uq_envelope_cycle_bucket UNIQUE (cycle_id, bucket_type)
);

CREATE INDEX idx_envelopes_tenant_cycle ON envelopes (tenant_id, cycle_id);

CREATE TABLE ledger_entries (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES users(id),
    account_id UUID NOT NULL REFERENCES accounts(id),
    envelope_id UUID NULL REFERENCES envelopes(id),
    category_id UUID NULL REFERENCES categories(id),
    raw_transaction_id UUID NULL UNIQUE,
    entry_type VARCHAR(32) NOT NULL,
    direction VARCHAR(16) NOT NULL,
    original_amount_cents BIGINT NOT NULL,
    original_currency CHAR(3) NOT NULL,
    fx_rate NUMERIC(18,8) NOT NULL DEFAULT 1.00000000,
    base_amount_cents BIGINT NOT NULL,
    description VARCHAR(255) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    reversed_entry_id UUID NULL UNIQUE REFERENCES ledger_entries(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_ledger_entry_type CHECK (entry_type IN ('INCOME', 'EXPENSE', 'TRANSFER_IN', 'TRANSFER_OUT', 'FX_CONVERSION', 'VAULT_CONTRIBUTION', 'REVERSAL')),
    CONSTRAINT chk_ledger_direction CHECK (direction IN ('DEBIT', 'CREDIT')),
    CONSTRAINT chk_ledger_original_amount_positive CHECK (original_amount_cents > 0),
    CONSTRAINT chk_ledger_base_amount_positive CHECK (base_amount_cents > 0),
    CONSTRAINT chk_ledger_fx_rate_positive CHECK (fx_rate > 0),
    CONSTRAINT chk_ledger_currency_len CHECK (CHAR_LENGTH(original_currency) = 3 AND original_currency = UPPER(original_currency))
);

CREATE INDEX idx_ledger_tenant_occurred ON ledger_entries (tenant_id, occurred_at DESC);
CREATE INDEX idx_ledger_tenant_account_cat ON ledger_entries (tenant_id, account_id, category_id);

CREATE OR REPLACE FUNCTION prevent_ledger_mutation()
RETURNS TRIGGER AS $$
BEGIN
    IF TG_OP = 'DELETE' THEN
        RAISE EXCEPTION 'DELETE proibido em ledger_entries: o livro-razão é imutável (RNF09).';
    END IF;

    IF OLD.id IS DISTINCT FROM NEW.id
       OR OLD.original_amount_cents IS DISTINCT FROM NEW.original_amount_cents
       OR OLD.base_amount_cents IS DISTINCT FROM NEW.base_amount_cents
       OR OLD.original_currency IS DISTINCT FROM NEW.original_currency
       OR OLD.fx_rate IS DISTINCT FROM NEW.fx_rate
       OR OLD.direction IS DISTINCT FROM NEW.direction
       OR OLD.entry_type IS DISTINCT FROM NEW.entry_type
       OR OLD.account_id IS DISTINCT FROM NEW.account_id
       OR OLD.envelope_id IS DISTINCT FROM NEW.envelope_id
       OR OLD.category_id IS DISTINCT FROM NEW.category_id
       OR OLD.tenant_id IS DISTINCT FROM NEW.tenant_id
       OR OLD.occurred_at IS DISTINCT FROM NEW.occurred_at
       OR OLD.reversed_entry_id IS DISTINCT FROM NEW.reversed_entry_id
       OR OLD.raw_transaction_id IS DISTINCT FROM NEW.raw_transaction_id
       OR OLD.created_at IS DISTINCT FROM NEW.created_at THEN
        RAISE EXCEPTION 'UPDATE financeiro proibido em ledger_entries: utilize lançamento REVERSAL (RNF09).';
    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_ledger_entries_immutable
BEFORE UPDATE OR DELETE ON ledger_entries
FOR EACH ROW EXECUTE FUNCTION prevent_ledger_mutation();

CREATE TABLE scheduled_bills (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES users(id),
    category_id UUID NOT NULL REFERENCES categories(id),
    description VARCHAR(200) NOT NULL,
    amount_cents BIGINT NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'BRL',
    due_date DATE NOT NULL,
    recurrence VARCHAR(16) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    settled_ledger_entry_id UUID NULL UNIQUE REFERENCES ledger_entries(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_bills_amount_positive CHECK (amount_cents > 0),
    CONSTRAINT chk_bills_currency_len CHECK (CHAR_LENGTH(currency) = 3 AND currency = UPPER(currency)),
    CONSTRAINT chk_bills_recurrence CHECK (recurrence IN ('ONCE', 'MONTHLY', 'YEARLY')),
    CONSTRAINT chk_bills_status CHECK (status IN ('PENDING', 'SETTLED', 'OVERDUE'))
);

CREATE INDEX idx_bills_tenant_due ON scheduled_bills (tenant_id, due_date) WHERE status = 'PENDING';

CREATE TABLE installment_plans (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES users(id),
    account_id UUID NOT NULL REFERENCES accounts(id),
    payment_method VARCHAR(24) NOT NULL,
    category_id UUID NOT NULL REFERENCES categories(id),
    envelope_bucket VARCHAR(32) NOT NULL,
    description VARCHAR(255) NOT NULL,
    original_total_cents BIGINT NOT NULL,
    original_currency CHAR(3) NOT NULL,
    fx_rate NUMERIC(18,8) NOT NULL DEFAULT 1.00000000,
    base_total_cents BIGINT NOT NULL,
    total_installments SMALLINT NOT NULL,
    purchase_date DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_inst_plan_payment_method CHECK (payment_method IN ('CREDIT_CARD', 'BOLETO', 'PIX_INSTALLMENT')),
    CONSTRAINT chk_inst_plan_bucket CHECK (envelope_bucket IN ('FIXED_SURVIVAL', 'RESERVE_DEFENSE', 'FREE_LEISURE')),
    CONSTRAINT chk_inst_plan_original_positive CHECK (original_total_cents > 0),
    CONSTRAINT chk_inst_plan_base_positive CHECK (base_total_cents > 0),
    CONSTRAINT chk_inst_plan_fx_positive CHECK (fx_rate > 0),
    CONSTRAINT chk_inst_plan_total_count CHECK (total_installments >= 1),
    CONSTRAINT chk_inst_plan_currency_len CHECK (CHAR_LENGTH(original_currency) = 3 AND original_currency = UPPER(original_currency))
);

CREATE INDEX idx_installment_plans_tenant ON installment_plans (tenant_id, purchase_date DESC);

CREATE TABLE installment_items (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES users(id),
    plan_id UUID NOT NULL REFERENCES installment_plans(id),
    statement_id UUID NULL REFERENCES credit_card_statements(id),
    scheduled_bill_id UUID NULL REFERENCES scheduled_bills(id),
    installment_number SMALLINT NOT NULL,
    reference_month DATE NOT NULL,
    due_date DATE NOT NULL,
    amount_cents BIGINT NOT NULL,
    ledger_entry_id UUID NULL UNIQUE REFERENCES ledger_entries(id),
    status VARCHAR(24) NOT NULL DEFAULT 'PROJECTED',
    CONSTRAINT chk_inst_item_number_positive CHECK (installment_number >= 1),
    CONSTRAINT chk_inst_item_amount_positive CHECK (amount_cents > 0),
    CONSTRAINT chk_inst_item_status CHECK (status IN ('PROJECTED', 'POSTED', 'CANCELLED')),
    CONSTRAINT uq_installment_plan_number UNIQUE (plan_id, installment_number)
);

CREATE INDEX idx_installments_tenant_month ON installment_items (tenant_id, reference_month) WHERE status = 'PROJECTED';
CREATE INDEX idx_installments_bill ON installment_items (scheduled_bill_id) WHERE scheduled_bill_id IS NOT NULL;

-- ==============================================================================
-- Seed inicial das categorias padrão do sistema (RF23)
-- ==============================================================================
INSERT INTO categories (id, tenant_id, name, envelope_bucket, urban_building_type, is_system) VALUES
    ('10000000-0000-0000-0000-000000000001', NULL, 'Moradia e Fixos', 'FIXED_SURVIVAL', 'CONDOMINIUM', TRUE),
    ('10000000-0000-0000-0000-000000000002', NULL, 'Supermercado', 'FIXED_SURVIVAL', 'KONBINI', TRUE),
    ('10000000-0000-0000-0000-000000000003', NULL, 'Transporte e Saúde', 'FIXED_SURVIVAL', 'NONE', TRUE),
    ('10000000-0000-0000-0000-000000000004', NULL, 'Reserva de Emergência', 'RESERVE_DEFENSE', 'POWER_SUBSTATION', TRUE),
    ('10000000-0000-0000-0000-000000000005', NULL, 'Investimentos', 'RESERVE_DEFENSE', 'TELECOM_EXCHANGE', TRUE),
    ('10000000-0000-0000-0000-000000000006', NULL, 'Lazer e Delivery', 'FREE_LEISURE', 'IZAKAYA_ARCADE', TRUE),
    ('10000000-0000-0000-0000-000000000007', NULL, 'Compras e Assinaturas', 'FREE_LEISURE', 'NONE', TRUE);
