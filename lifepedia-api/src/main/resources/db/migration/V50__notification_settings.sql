-- Preferências de notificação por pessoa: modo por tipo ("TIPO:MODO" separados por vírgula, só os que não são
-- "Na hora"), horário de silêncio e resumo diário. last_digest_date = dia do último resumo (marca contra duplicar).
CREATE TABLE notification_settings (
    user_id          UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    quiet_enabled    BOOLEAN       NOT NULL DEFAULT FALSE,
    quiet_start      TIME          NOT NULL DEFAULT '22:00',
    quiet_end        TIME          NOT NULL DEFAULT '07:00',
    digest_time      TIME          NOT NULL DEFAULT '08:00',
    time_zone        VARCHAR(64),
    modes            VARCHAR(2000) NOT NULL DEFAULT '',
    last_digest_date DATE,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

-- held_until: criada no silêncio, aparece no sino só depois (sem push). in_digest: marcada "Só no resumo"; digest_id =
-- resumo em que entrou (nulo = ainda esperando o próximo).
ALTER TABLE notifications
    ADD COLUMN held_until TIMESTAMP WITH TIME ZONE,
    ADD COLUMN in_digest  BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN digest_id  UUID REFERENCES notifications (id) ON DELETE CASCADE;

CREATE INDEX idx_notifications_digest_pending ON notifications (user_id) WHERE in_digest AND digest_id IS NULL;
CREATE INDEX idx_notifications_digest ON notifications (digest_id) WHERE digest_id IS NOT NULL;
