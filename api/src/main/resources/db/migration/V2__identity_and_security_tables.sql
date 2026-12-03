-- ==============================================================================
-- LootFlow (Yokotate) - V2: Identidade, Autenticação OAuth2 e Refresh Tokens
-- Requisitos: RF01, RF02, RNF01, RNF10
-- ==============================================================================

CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NULL,
    display_name VARCHAR(120) NOT NULL,
    base_currency CHAR(3) NOT NULL DEFAULT 'BRL',
    preferred_cycle_mode VARCHAR(24) NOT NULL DEFAULT 'CALENDAR_MONTH',
    expected_monthly_income_cents BIGINT NOT NULL DEFAULT 0,
    auto_approve_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    timezone VARCHAR(64) NOT NULL DEFAULT 'America/Sao_Paulo',
    anonymized_at TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_users_email_normalized CHECK (email = LOWER(BTRIM(email))),
    CONSTRAINT chk_users_base_currency_len CHECK (CHAR_LENGTH(base_currency) = 3),
    CONSTRAINT chk_users_cycle_mode CHECK (preferred_cycle_mode IN ('CALENDAR_MONTH', 'PAYOUT_TRIGGERED')),
    CONSTRAINT chk_users_expected_income_non_negative CHECK (expected_monthly_income_cents >= 0)
);

CREATE TRIGGER trg_users_updated_at
BEFORE UPDATE ON users
FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TABLE user_oauth_identities (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    provider VARCHAR(32) NOT NULL,
    provider_subject_id VARCHAR(255) NOT NULL,
    provider_email VARCHAR(255) NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_user_oauth_provider CHECK (provider IN ('GOOGLE')),
    CONSTRAINT uq_user_oauth_provider_subject UNIQUE (provider, provider_subject_id),
    CONSTRAINT uq_user_oauth_user_provider UNIQUE (user_id, provider)
);

CREATE INDEX idx_user_oauth_user_id ON user_oauth_identities (user_id);

CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    token_hash CHAR(64) NOT NULL UNIQUE,
    family_id UUID NOT NULL,
    replaced_by_token_id UUID NULL REFERENCES refresh_tokens(id),
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_refresh_tokens_hash_len CHECK (CHAR_LENGTH(token_hash) = 64)
);

CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens (user_id);
CREATE INDEX idx_refresh_tokens_family_id ON refresh_tokens (family_id);
