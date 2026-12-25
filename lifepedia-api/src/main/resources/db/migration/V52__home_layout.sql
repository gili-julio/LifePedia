-- Cartões do Início escolhidos pela pessoa (nomes de HomeCard separados por vírgula). home_order vazio = ordem padrão;
-- home_hidden = cartões escondidos. O cartão "Seu dia" passa a ser um deles: quem tinha desligado em
-- notification_settings.home_card continua sem ele, e a coluna antiga sai (o PUT de notificações ainda aceita homeCard).
ALTER TABLE users
    ADD COLUMN home_order  VARCHAR(600) NOT NULL DEFAULT '',
    ADD COLUMN home_hidden VARCHAR(600) NOT NULL DEFAULT '';

UPDATE users u SET home_hidden = 'DAY_DIGEST'
FROM notification_settings s
WHERE s.user_id = u.id AND NOT s.home_card;

ALTER TABLE notification_settings DROP COLUMN home_card;
