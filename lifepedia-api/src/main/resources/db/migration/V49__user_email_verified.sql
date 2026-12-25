-- Quando o e-mail da conta foi comprovado (login ou vínculo com Google de e-mail confirmado igual ao da conta).
-- Nulo = nunca comprovado: o dono comprovado do e-mail pode assumir a conta ao entrar com o Google.
alter table users add column email_verified_at timestamptz;
