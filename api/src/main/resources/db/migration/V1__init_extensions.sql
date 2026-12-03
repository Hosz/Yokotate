-- ==============================================================================
-- LootFlow (Yokotate) - V1: Extensões base e funções auxiliares de integridade
-- Convenções:
--   - PKs: UUID
--   - Valores monetários: BIGINT (em centavos)
--   - Taxas/Câmbio: NUMERIC(18,8)
--   - Datas/Auditorias: TIMESTAMPTZ (UTC)
-- ==============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- Função padrão para manter updated_at sincronizado em tabelas mutáveis
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;
