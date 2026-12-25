-- Resumo do dia e da semana. digest_off = partes que a pessoa tirou do resumo do dia (vazio = todas; parte nova entra
-- ligada). weekly_* = resumo da semana (dia ISO 1 = segunda a 7 = domingo, no mesmo horário do resumo do dia);
-- last_weekly_date = dia do último resumo da semana (marca contra duplicar). home_card = cartão "Seu dia" no Início.
ALTER TABLE notification_settings
    ADD COLUMN digest_off       VARCHAR(200) NOT NULL DEFAULT '',
    ADD COLUMN weekly_enabled   BOOLEAN      NOT NULL DEFAULT FALSE,
    ADD COLUMN weekly_day       SMALLINT     NOT NULL DEFAULT 1 CHECK (weekly_day BETWEEN 1 AND 7),
    ADD COLUMN last_weekly_date DATE,
    ADD COLUMN home_card        BOOLEAN      NOT NULL DEFAULT TRUE;

-- Quem já usa o resumo diário (algum aviso "Só no resumo") começa com o resumo da semana ligado.
UPDATE notification_settings SET weekly_enabled = TRUE WHERE modes LIKE '%:DIGEST%';

CREATE INDEX idx_notification_settings_weekly ON notification_settings (user_id) WHERE weekly_enabled;
