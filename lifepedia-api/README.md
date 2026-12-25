# lifepedia-api

API REST do [LifePedia](../README.md). Spring Boot 4 · Java 21 · PostgreSQL 17 · Flyway · JWT (HS256).

## Rodando

```bash
cd .. && docker compose up -d db && cd lifepedia-api     # Postgres em localhost:5440 (compose da raiz)
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev    # API em http://localhost:8080, lendo ../.env
./mvnw test                                              # testes com Testcontainers (Docker precisa estar rodando)
./mvnw test -Dtest='!*IntegrationTest'                   # só os unitários, sem Docker
./mvnw test -Dtest=TaskIntegrationTest                   # só uma classe
./mvnw checkstyle:check                                  # estilo (checkstyle.xml); também roda no CI
```

O perfil `dev` (`application-dev.yml`) importa o `.env` da pasta raiz, então `JWT_SECRET` e `DB_PASSWORD` são os
mesmos do docker compose. Sem perfil e sem variáveis de ambiente a API **não sobe** (de propósito: não há segredo padrão).

> Se o Tomcat falhar com `Unable to establish loopback connection` no Windows, o `TEMP` está com caminho longo
> demais para o socket interno do Java: rode com
> `-Dspring-boot.run.jvmArguments=-Djdk.net.unixdomain.tmpdir=C:/Windows/Temp`.

Imagem Docker: `docker build -t lifepedia-api .` (o `docker-compose.yml` da raiz já faz isso).

### Configuração (variáveis de ambiente)

| Variável | Padrão | Descrição |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5440/lifepedia` | JDBC do Postgres |
| `DB_USER` | `lifepedia` | Usuário do banco |
| `DB_PASSWORD` | — (**obrigatória**) | Senha do banco |
| `JWT_SECRET` | — (**obrigatória**) | Segredo HS256, mín. 32 caracteres. Trocar invalida todas as sessões |
| `JWT_EXPIRATION` | `8h` | Validade da sessão sem "lembrar de mim" (com ele: `lifepedia.auth.remember-for`, 30 dias) |
| `COOKIE_SECURE` | `true` | Cookie de sessão só em HTTPS (navegadores aceitam em `http://localhost`) |
| `CORS_ORIGINS` | `http://localhost:5173` (no compose: localhost e 127.0.0.1, portas 3080 e 5173) | Origens liberadas (separadas por vírgula); origem fora da lista recebe 403 |
| `PORT` | `8080` | Porta HTTP |
| `TIME_ZONE` | `America/Sao_Paulo` | Fuso que define "hoje" nas tarefas (atrasadas, repetição); o container roda em UTC |
| `GOOGLE_CLIENT_ID` | vazio (login com Google desligado) | OAuth Client ID (Aplicativo da Web) do Google Cloud; público, sem secret. Passo a passo no README da raiz |
| `VAPID_PUBLIC_KEY` / `VAPID_PRIVATE_KEY` | vazio (push desligado) | Par VAPID P-256 em base64url (comando no README da raiz). A API confere na subida que formam um par |
| `VAPID_SUBJECT` | vazio | Contato para os serviços de push (`https://...` ou `mailto:`); obrigatório com as chaves |
| `AI_API_KEY` | vazio (importação pelo site desligada) | Chave do Gemini, de projeto com cobrança ativa (ver README da raiz) |
| `AI_MODEL` | `gemini-3.5-flash-lite` | Modelo do Gemini |
| `AI_TIMEOUT` | `180s` | Tempo máximo de uma leitura (número puro = segundos) |
| `AI_DAILY_LIMIT` | `100` | Usos da IA nas últimas 24 h somando todas as contas e todos os recursos (contado em `ai_usage`) |
| `ADMIN_EMAIL` | vazio | Conta sempre admin (`AdminBootstrap`: só ao entrar ou vincular com Google de e-mail confirmado); não perde o acesso nem é bloqueada |
| `TRUSTED_PROXIES` | redes privadas 10/8, 172.16/12, 192.168/16 | Regex dos IPs de proxy cujo `X-Forwarded-For` vale (`server.tomcat.remoteip.internal-proxies`); loopback e IPs públicos nunca |
| `ARCHITECTURE_QUOTA` | `300MB` | Espaço de cada conta para maquetes e anexos dos projetos dela (inclui versões reservadas) |
| `ARCHITECTURE_MAX_MODEL` | `100MB` | Tamanho máximo de uma maquete (GLB já comprimido no navegador) |
| `TRACK17_API_KEY` | vazio (entregas sem atualização automática) | Chave da API do 17TRACK (cabeçalho `17token`) para o rastreio das entregas |
| `FIPE_TOKEN` | vazio (500 consultas por dia sem cadastro) | Token da API da Tabela FIPE (parallelum v2, cabeçalho `X-Subscription-Token`) |
| `INTEGRATIONS_KEY` | vazio (só o Duolingo) | Chave AES de 32 bytes em base64 que cifra os tokens das contas ligadas. Trocar ou perder = cada pessoa conecta de novo |
| `GOOGLE_CLIENT_SECRET` | vazio (Google Agenda desligado) | Segredo do mesmo OAuth Client do `GOOGLE_CLIENT_ID` (código de autorização, só `calendar.readonly`) |
| `APP_URL` | 1ª origem do `CORS_ORIGINS` | Endereço público do site; a volta do Google é `<APP_URL>/api/integrations/google/callback` |
| `AI_BASE_URL` | API do Google | Endereço da API; só para apontar a um servidor falso em teste |
| `STORAGE_DIR` | `data/uploads` (no compose: `/data/uploads`, volume `lifepedia-uploads`) | Pasta dos arquivos (`users/`, `groups/`, `plan-items/`, `notes/` com `<chave>.jpg`; `architecture/` com `<chave>.glb`, `.jpg` e `.pdf`) |

Limites de segurança ficam em `lifepedia.auth.*` no `application.yml` (tentativas por IP, bloqueio por e-mail).

## Autenticação

- **Navegador**: login/cadastro devolvem `{expiresAt, remember, user}` e o cookie `lifepedia_session`
  (HttpOnly, Secure, SameSite=Strict, Path=/api). O token nunca aparece no corpo. Sem `remember` o cookie não tem
  `Max-Age` (some ao fechar o navegador).
- **Sessões**: cada login grava uma linha em `user_sessions`; o JWT leva o `sid` e só vale enquanto ela existir e não
  vencer. `logout` apaga a sessão (o token antigo dá `401` na hora). Vencidas são apagadas às 3h30.
- **Google**: o front manda o ID token do botão oficial para `POST /api/auth/google`; a API confere assinatura (chaves
  públicas do Google), emissor, audiência (`GOOGLE_CLIENT_ID`) e validade.
- **Outros clientes** (mobile, scripts): envie `X-Auth-Mode: token` no login/cadastro para receber `token` no corpo
  e use `Authorization: Bearer <token>` depois.
- **CSRF**: requisições `POST/PUT/PATCH/DELETE` sem `Authorization` precisam do cabeçalho `X-Requested-With`
  (qualquer valor), senão `403`.
- **Limites**: 20 chamadas de login/cadastro por IP a cada 10 min (`429`); 5 senhas erradas para o mesmo e-mail
  bloqueiam esse e-mail por 15 min (`429`). Confirmação de senha (excluir conta) segue a mesma regra, por usuário.
- **Conta excluída**: as sessões somem junto (cascata); token de conta apagada → `401`.

## Endpoints

Todas as rotas, exceto `auth` (inclui `GET /api/auth/config`) e `health`, exigem sessão (cookie ou Bearer).

**Listagens paginadas** (`GET` de categorias, fixos e ocasionais, e dos itens de grupo): `page` (começa em 0), `size` (1 a 100, padrão 10)
e `sort=campo,asc|desc` (campos da lista de cada rota; outro campo → `400`). Resposta:
`{items, page, size, totalItems, totalPages}`. Para listas completas (seleção, importação) use `/all`.

**Erros e corpo JSON**: erros saem como `ProblemDetail` (RFC 9457) com `detail` em pt-BR e, na validação, `errors: {campo:
mensagem}`. O corpo é lido de forma estrita (`config/JsonConfig`): cada campo no tipo do DTO, sem conversão (`"homeCard": 5`,
`"weeklyDay": 3.5`, `"amount": "12.50"`, `"name": 5`, `"type": 0` ou `""` em número/booleano → `400` "Dados inválidos na
requisição."; enum pelo número ou fora da lista → `400` "Opção desconhecida na requisição."), chave repetida → `400`, sem
repetir o valor enviado. Campo desconhecido é ignorado (front de outra versão e arquivos antigos da conta continuam valendo);
inteiro em campo decimal e `""` em data/mês continuam aceitos. `Content-Type` que a rota não aceita → `415` "Formato do corpo
não suportado.". Parâmetro de rota/consulta com tipo errado → `400` "Parâmetro inválido na requisição.".

### Auth / usuários

| Método | Rota | Descrição |
|---|---|---|
| POST | `/api/auth/register` | `{name, username, email, password, acceptTerms: true}` → `201` (grava versão e data do aceite) · `400` sem o aceite · `409` se e-mail ou username já existe · cria as categorias padrão |
| POST | `/api/auth/login` | `{email, password, remember?}` → `200` · `401` se inválido · `429` espera progressiva (mesmo e-mail + IP depois de 5 erros; `Retry-After` e `retryAfter` em segundos) ou teto do e-mail |
| POST | `/api/auth/google` | `{credential, remember?}` (ID token do Google) → `200`. Conta vinculada entra; e-mail confirmado pelo Google de conta existente é vinculado; senão cria conta sem senha e sem @username (`profileComplete=false`). Vincular conta com senha apaga a senha, encerra as outras sessões e devolve `passwordRemoved: true`. Conta de e-mail nunca comprovado (`email_verified_at` nulo) ligada a outro Google: o dono comprovado assume (`googleReplaced: true`). `400` e-mail não confirmado (conta nova) · `409` e-mail não confirmado de conta existente ou a conta (de e-mail já comprovado) tem outro Google · `401` token inválido · `404` sem `GOOGLE_CLIENT_ID` |
| GET | `/api/auth/config` | Público: `{googleClientId}` (nulo = sem botão do Google) |
| POST | `/api/auth/logout` | Encerra a sessão do token (cookie ou Bearer) e apaga o cookie → `204` |
| GET | `/api/users/me` | Usuário logado (`username`, `profileComplete`: false = falta dado obrigatório, `googleLinked`, `hasPassword`) |
| PUT / DELETE | `/api/users/me/google` | `{credential}` vincula a conta Google (`409` se já é de outro usuário ou se já há outra vinculada) · desvincula (`400` em conta sem senha) |
| PUT | `/api/users/me/password` | `{currentPassword?, newPassword (8 a 72), googleCredential?}` → `UserResponse`; troca (confere a atual) ou cria (conta sem senha: ID token do Google de até 10 min da conta vinculada) e encerra as outras sessões · `400` senha atual errada/confirmação faltando · `429` muitas tentativas |
| GET / DELETE | `/api/users/me/sessions` | `{others}` = outras sessões abertas · sai dos outros aparelhos (fica só a atual) → `204` |
| PUT | `/api/users/me` | `{name, username}` — completa/edita o perfil · `409` se o username é de outro |
| PUT | `/api/users/me/preferences` | `{sidebarIcons, hiddenModules: [FINANCE\|FINANCING\|TASKS\|AGENDA\|ATTENDANCE\|NOTES\|GROUPS\|FRIENDS\|ARCHITECTURE]}` → `UserResponse` (menu só com ícones e módulos escondidos do menu e do Início; repetidos viram um; não mexe nos cartões do Início) |
| PUT | `/api/users/me/home-layout` | `{order: [HomeCard], hidden: [HomeCard]}` (até 40 cada; `DAY_DIGEST\|TASKS\|HABITS\|ATTENDANCE\|SCHOOL\|CONTESTS\|FINANCE\|FINANCING\|NOTES\|DEV\|DELIVERIES\|VEHICLES\|PRICES\|ARCHITECTURE\|ACCOUNTS`) → `UserResponse` com `preferences.homeLayout` `{order, hidden, custom}` (cartão que faltar na ordem vai para o fim, na ordem padrão; repetido em `hidden` conta uma vez; listas vazias = padrão) · `400` cartão desconhecido ou repetido na ordem, lista ausente |
| PUT | `/api/users/me/terms` | `{version}` → `UserResponse` com `termsAccepted: true` (conta criada pelo Google ou termos novos) · `400` se não é a versão vigente (`LegalTerms.VERSION`) |
| PUT / DELETE | `/api/users/me/image` | Foto de perfil: multipart `file` (JPEG/PNG até 1 MB, 64–4096 px), regravada como JPEG ≤ 512 px · remover. A anterior sai do disco |
| GET | `/api/users/{id}/image?v=` | Foto de qualquer usuário (só logado); cache privado de 30 dias. `imageUrl` vem em `/me` e em todo `UserSummary` (membros, convites, autorias) |

### Administração (`/api/admin`, só admin)

Sem login **401**; sem admin **403** (`AdminAccess` na cadeia de segurança, conferido no banco a cada requisição, e de novo
no controller). Toda escrita grava em `admin_audit_log`.

| Método | Rota | Descrição |
|---|---|---|
| GET | `/overview` | `{totalUsers, newUsers7, newUsers30, activeUsers7, activeUsers30, admins, blocked, signupsDaily (30), signupsWeekly (26)}` (dias no fuso `TIME_ZONE`, sem buraco) |
| GET | `/modules` | `{totalUsers, modules: [{key, users, items}]}` (mais usado primeiro; tarefas e notas de grupo contam para quem criou) |
| GET | `/ai` | Importação pelo site: `enabled`, `model`, `timeoutSeconds`, `dailyLimit`, `last24h`, `running`, `users30`, `avgDurationMs`, `outcomes` (30 dias) e `daily` (concluídas x falhas) |
| GET | `/limits` | `[{key, configured, period, used, limit, error}]`: `TRACK17` (plano) e `TRACK17_DAILY` (hoje) pela cota do 17TRACK (guardada 5 min), `GEMINI_ALL` (todos os usos da IA nas últimas 24 h contra `AI_DAILY_LIMIT`), `GEMINI_IMPORT`, `GEMINI_DAILY` e `GEMINI_CONTEST` (só contagem, `limit` nulo), `GOOGLE_CALENDAR` (pessoas com Google Agenda ligado contra 100), `FIPE` (consultas do dia pelos cabeçalhos `x-ratelimit-*` da última resposta; erro até a 1ª consulta) |
| GET | `/status` | Versão e data da build, uptime, Java, fuso, memória, banco (`up`, latência, versão, tamanho, migration), recursos ligados e tarefas agendadas (última execução, situação, próxima) |
| GET | `/users?q=&filter=ALL\|ADMIN\|BLOCKED&page=&size=&sort=createdAt\|lastSeenAt\|name,asc\|desc` | Paginado: `{id, name, username, email, imageUrl, createdAt, lastSeenAt, admin, blocked, fixedAdmin, self}` |
| GET | `/users/{id}` | Detalhe: Google, senha, termos, `blockedAt`, sessões ativas, aparelhos com push e `counts` por módulo (nunca conteúdo) · `404` |
| PUT | `/users/{id}/admin` | `{admin}` · `400` tirar o próprio ou o do `ADMIN_EMAIL` |
| PUT | `/users/{id}/blocked` | `{blocked}`; bloquear apaga as sessões (`SessionsRevokedEvent` fecha o stream do chat) · `400` a própria conta ou a do `ADMIN_EMAIL` |
| DELETE | `/users/{id}/sessions` | Encerra todas as sessões → `204` · `400` as próprias |
| GET | `/audit?page=&size=` | Registro das ações (mais nova primeiro) |
| GET / POST | `/announcements` | Lista paginada · `{message (até 500), level INFO\|WARNING, endsAt?}` → `201` (`400` fim no passado ou além de 90 dias; `409` já há 3 no ar) |
| DELETE | `/announcements/{id}` | Encerra o aviso → `204` |
| POST | `/broadcast` | `{title (até 80), body (até 300), audience ALL\|ADMINS}` → `{recipients}`; notificação `SYSTEM_MESSAGE` com push para contas não bloqueadas · `429` acima de 5 por dia |

Para todos os logados: `GET /api/announcements` → avisos no ar `[{id, message, level, endsAt}]`.

Conta bloqueada (`users.blocked_at`): login e Google → `403`; o `jwtDecoder` recusa token de conta bloqueada. Último
acesso: `users.last_seen_at`, gravado pelo `LastSeenTracker` (interceptor em `/api/**`) no máximo a cada 10 min.

### Conta (`/api/account`)

| Método | Rota | Descrição |
|---|---|---|
| GET | `/export` | Arquivo JSON `lifepedia/account@16` (anexo): `profile` (com `preferences.homeLayout` desde o `@16`), `categories` (`ref`, nome, tipo, cor), `recurring` (`ref`, com `adjustments`), `transactions` (`category` = `ref`), `taskLists`/`taskTags` (`ref`, nome, cor), `tasks` (pessoais: regra, subtarefas, `list`/`tags`/`fixed` = `ref`, `occurrences` com o que mudou em cada dia) `groups` (itens da pessoa em cada grupo, só registro) `commitments` (frequência com `marks`, só registro) `notes` (notas pessoais com pasta e etiquetas pelo nome, só registro), `financings` (contratos pessoais com extras e gastos), `financingSimulations` (pedidos salvos) `architecture` (projetos com versões, vistas e nomes dos anexos + comentários da pessoa, sem os arquivos 3D), `devProjects` (nome, descrição, atalhos, repositórios, `reports` = anotações do dia), `integrations` (serviço, apelido, login, endereço; nunca token), `financeSimulations` (simulações salvas do financeiro) e `deliveries` (`addresses` e `deliveries`: nome, código, situação, transportadora, apelido do endereço, datas) `vehicles` (veículos da pessoa com leituras, gastos, itens, revisões e documentos), `wallet`, `prices` (itens acompanhados) `school` (vínculos com matérias, notas, links e nomes das avaliações) e `contests` (plano, simulados, respostas e discursivas corrigidas) e `notifications` (preferências de notificação: `quietEnabled`, `quietStart`, `quietEnd`, `digestTime`, `timeZone`, `modes`), só registro · 20/h |
| GET | `/export/spreadsheet` | Os mesmos dados em `.xlsx` (abas Lançamentos, Fixos, Ajustes dos fixos, Categorias, Tarefas, Tarefas concluídas, Grupos), gerado sem biblioteca (`XlsxWriter`) |
| POST | `/import` | `{mode: MERGE\|REPLACE, dryRun, data}` (`data.format` `@1` a `@16`) → `{applied, created, skipped, removed, categoriesReused, syncedDetached}` (contagens com `tasks` e `taskLabels`). Tudo ou nada; `dryRun` só conta · `400` se versão/ref/tipo/mês inválidos · 10/h (prévia 60/h) |
| GET | `/deletion-preview` | Contagens pessoais + por grupo: `deletesGroup`, `newAdmin`, itens que saem |
| DELETE | `/` | `{password, confirmation: "EXCLUIR"}` → `204` + cookie apagado · `400` senha errada · `429` após 5 erros |

Importação: categoria com mesmo tipo+nome é reaproveitada (senão criada). **MERGE** não duplica ocasional igual
(descrição, tipo, categoria, valor, data e mês) nem fixo igual (descrição, tipo, categoria, valor e início); ajustes
entram só nos meses que faltam e dentro da vigência. **REPLACE** transforma os sincronizados em grupos em cópia,
apaga ocasionais e fixos pessoais e as categorias sem uso em grupo que não estão no arquivo (de tipo presente no
arquivo), e então importa. `profile` e `groups` do arquivo são ignorados.
Tarefas (`TaskTransferService`): sem `tasks` no arquivo (`@1`) nada muda nelas. Com `tasks`, **REPLACE** apaga as
tarefas, listas e etiquetas pessoais antes; **MERGE** reaproveita lista/etiqueta de mesmo nome e não duplica tarefa
igual (título, dia, horário e repetição). O fixo ligado vem pelo `ref` do fixo no mesmo arquivo.

Exclusão: em cada grupo roda o mesmo `GroupService.leave` do "Sair do grupo" (itens da pessoa saem, admin passa ao
membro mais antigo, grupo vazio é apagado com a imagem), os membros que ficam recebem `MEMBER_ACCOUNT_DELETED`, e o
usuário é apagado com a foto de perfil — FKs em cascata cuidam do resto (`user_groups.created_by` vira nulo, V13).

`username`: 3 a 30 caracteres, `a-z 0-9 . _`, sem `.`/`_` nas pontas; `@` inicial e maiúsculas são normalizados.

### Notificações

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/notifications?page=&size=` | Só as do sino, mais recentes primeiro (`size` até 50): `{id, type, data, groupId, imageUrl, read, held, createdAt}`. Fora: as guardadas para o resumo e as criadas no silêncio até ele acabar (`held: true` depois disso: o app não faz aviso na tela) |
| GET | `/api/notifications/unread-count` | `{count}` (só as do sino) |
| POST | `/api/notifications/{id}/read` · `/api/notifications/read-all` | Marca como lida(s) (`read-all` só as do sino: a guardada no silêncio continua não lida) |
| GET | `/api/notifications/{id}/digest` | Resumo do dia ou da semana da pessoa (`DigestController`): `DigestResponse` `{id, kind (DAY\|WEEK), from, to, createdAt, read, count, groups: [{module, items}], sections: [{section, total, items}], recap, pending, homeCard}` (`groups` = avisos guardados que entraram nele, por módulo; `sections` refeitas na hora para o `day` do aviso, até 30 itens por parte; `recap` só no da semana) · `404` se não for um resumo dela |
| GET | `/api/digest/today` | O dia de hoje no fuso da pessoa, com as partes ligadas e `pending` (avisos esperando o próximo resumo), **sem gerar aviso** (tela "Seu dia" e cartão do Início) |
| GET | `/api/digest/week` | Os próximos 7 dias (`sections`) e os 7 que passaram (`recap`: `tasksDone`, `habitsDone`, `notesCreated`, `questions`, `correct`, `spent`, `monthSpent`; campo nulo = módulo escondido), sem gerar aviso |
| GET | `/api/notifications/settings` | Preferências: `{quietEnabled, quietStart, quietEnd, digestTime, timeZone, types: [{type, module, mode, lock}], next: {at, count, quiet}}` (`at` = quando aparece no sino; horário do resumo dentro do silêncio → fim do silêncio e `quiet: true`), `digestOff` (partes tiradas do resumo do dia), `weeklyEnabled`, `weeklyDay` (1 = segunda a 7 = domingo), `homeCard` (lido do layout do Início: `DAY_DIGEST` fora de `hidden`) e `nextWeekly` (`{at, quiet}` ou nulo com o da semana desligado); sem nada salvo = padrão (tudo `IMMEDIATE`, silêncio desligado 22:00 às 07:00, resumo 08:00 com todas as partes, sem o da semana, cartão do Início ligado, fuso `TIME_ZONE`). `lock` = `ACCOUNT` (integrações) ou `ADMIN` (`SYSTEM_MESSAGE`); `DAILY_DIGEST` e `WEEKLY_DIGEST` não aparecem |
| PUT | `/api/notifications/settings` | `{quietEnabled, quietStart, quietEnd, digestTime ("HH:mm"), timeZone (IANA), modes: {TIPO: IMMEDIATE\|DIGEST\|OFF}, digestOff?: [TASKS\|HABITS\|EVENTS\|BILLS\|DELIVERIES\|SCHOOL\|VEHICLES], weeklyEnabled?, weeklyDay? (1..7), homeCard?}` (`homeCard` liga/desliga o `DAY_DIGEST` do layout do Início, sem mexer na ordem; até 60 modos; ausente = `IMMEDIATE`; campo do resumo nulo = mantém o salvo) → mesma resposta do GET · `400` dia da semana fora de 1..7, parte fora da lista, horário inválido, silêncio **ligado** com início igual ao fim, fuso desconhecido, tipo/modo fora da lista (`detail` "Opção desconhecida na requisição.") ou tipo travado com outro modo que não `IMMEDIATE` |
| GET | `/api/push/config` | `{publicKey}` (chave VAPID para o navegador; nula = push desligado) |
| PUT | `/api/push/subscription` | `{endpoint, keys: {p256dh, auth}, auto?}` → `{active}`. Liga o aparelho à conta e à **sessão** atual (logout/sessão vencida param o envio). `auto: true` (ao abrir o app) só religa aparelho que já era da pessoa; nunca cria. Ativar de propósito manda um push de confirmação. `400` serviço de push fora da lista ou chaves inválidas · `503` push desligado |
| DELETE | `/api/push/subscription` | `{endpoint}` → `204` (só o aparelho da própria conta) |

Tipos: `GROUP_INVITE` (`data`: `actorName`, `actorUsername`, `groupName`, `inviteId`), `MEMBER_ACCOUNT_DELETED`
(`data`: `actorName`, `actorUsername`, `groupName`, `promoted` = `"true"` para quem virou admin) e, das tarefas de
grupo (`data`: `groupName`, `taskId`, `taskTitle`, `date` se houver e `actorName`/`actorUsername` de quem agiu):
`TASK_ASSIGNED` (virou responsável), `TASK_TURN` (sua vez no rodízio), `TASK_COMPLETED` (outra pessoa concluiu a
sua), `TASK_COMMENT` (+ `preview`, até 100 caracteres) e `TASK_OVERDUE` (aviso diário às 8h, sem ator).
`TASK_REMINDER` (lembrete; pessoal ou de grupo, sem ator): `taskId`, `taskTitle`, `date`, `time` (`HH:mm`), `minutes`
e `groupName` (só grupo). Amizade: `FRIEND_REQUEST` (`actorName`, `actorUsername`, `requestId`) e `FRIEND_ACCEPTED`
(`actorName`, `actorUsername`). `SYSTEM_MESSAGE` (aviso da administração): `title`, `body`. Arquitetura:
`ARCHITECTURE_SHARED` (`actorName`, `actorUsername`, `projectId`, `projectName`, `role`, `groupName` quando foi para um
grupo) e `ARCHITECTURE_COMMENT` (`actorName`, `actorUsername`, `projectId`, `projectName`, `preview`; vai para o dono e
quem pode editar). Integrações (sem ator): `INTEGRATION_FAILED` (`provider`, `nickname`, `accountId`) e
`INTEGRATION_EXPIRING` (+ `date`). Dev (sem ator; `projectId`, `projectName`, `repoName`, `title`, `number`):
`DEV_PIPELINE_FAILED` (MR ou `branch`), `DEV_MR_APPROVED`, `DEV_MR_MERGED` (+ `lane`), `DEV_MR_COMMENTED` (+ `count`) e
`DEV_REVIEW_REQUESTED` (+ `author`) e `DEV_ISSUE_STUCK` (issue parada na raia além do limite: + `lane`, `days`). Entregas (sem ator, para o dono e os membros do grupo da entrega):
`DELIVERY_UPDATE` (`deliveryId`, `name`, `status` = `OUT_FOR_DELIVERY`, `PICKUP`, `DELIVERED`, `FAILED`, `EXCEPTION`,
`EXPIRED`, `TAX` ou `STALLED`, `text` = último evento, `days` na parada; push urgente quando sai para entrega).
Veículos: `VEHICLE_SHARED` (`vehicleId`, `vehicleName`, `role`, `groupName` se pelo grupo) e `VEHICLE_REMINDER` (sem ator,
para o dono e quem pode lançar; `vehicleId`, `vehicleName`, `kind` = `ITEM`/`REVISION`/`DOCUMENT`, `name`, `stage` =
`SOON`/`DUE`, `date` esperada e `kmLeft`).
Carteira: `CARD_REMINDER` (sem ator; `cardId`, `cardName`, `kind` = `CLOSING`/`DUE`/`BUDGET`, `amount`, `date` do
fechamento ou vencimento, `percent` na meta).

`DAILY_DIGEST` (resumo do dia, sem ator): `count` (itens das partes + avisos guardados), `modules` (`AppModule` separados
por vírgula), `day` (`yyyy-MM-dd`, dia do resumo no fuso da pessoa), `parts` (`SEÇÃO:n` separados por vírgula) e `notices`
(avisos guardados). Resumo antigo, sem `parts`: só os avisos. `WEEKLY_DIGEST` (resumo da semana, sem ator): `day` (1º dia
dos próximos 7), `parts` (dos próximos 7 dias), `modules`, `count` e `done` (tarefas concluídas nos 7 que passaram). Nunca
valores, títulos nem nomes: a tela refaz as partes na hora.

**Preferências** (`NotificationPolicy`, em lote para cada envio): módulo do tipo escondido no perfil ou modo `OFF` → o
aviso não é criado; `DIGEST` → gravado com `in_digest` (fora do sino, sem push) até o próximo resumo; no **silêncio**
(janela `[início, fim)` no fuso da pessoa; início depois do fim atravessa a meia-noite) → gravado com `held_until` = fim do
silêncio, sem push. Tipos travados (`NotificationType.Lock`) sempre na hora, só respeitando o silêncio. O push do chat
pula quem está no silêncio ou escondeu Grupos.

**Resumo diário** (`notification/digest`): `DailyDigestJob` a cada minuto chama `DailyDigestService.run(agora)`.
Primeiro `DigestDueQueries` acha as pessoas (por rodada do job, 3 consultas leves: os fusos gravados, lidos uma vez e
usados pelos dois resumos, + quem está na janela do diário + quem está na do semanal) cujo horário
do resumo (sem preferência = 08:00 no fuso do app) caiu entre 4 h atrás e agora no fuso de cada uma, que ainda não têm a
marca do dia e que não se cadastraram nesse dia (nem resumo do dia nem da semana no dia do cadastro); ninguém na janela = as fontes nem rodam. Para quem o horário passou há no máximo 3 h
(`NotificationTimes.DIGEST_CATCH_UP`, conferido em memória; depois disso fica para o dia seguinte), grava a marca `notification_settings.last_digest_date` com um upsert condicional
(`... on conflict do update ... where last_digest_date < :dia returning user_id`, pula conta bloqueada) e, na mesma
transação, cria um `DAILY_DIGEST` por pessoa (respeita o silêncio) e liga os avisos a ele (`digest_id`, um `update` só).
Reiniciar a API ou duas instâncias não duplicam. Sem nada para mostrar, não sai (a marca fica: aviso guardado depois do
horário entra no resumo do dia seguinte). O push dos resumos sai em lote
(`PushService.sendEach`: aparelhos de todos lidos numa consulta, cada um com a sua mensagem). Fuso gravado que deixou de
existir vale como o do app (`NotificationPolicy.zone`, log WARN sem dado pessoal).

**Partes do dia** (`SectionSource`, um `@Component` por módulo e no pacote dele): `TaskDigestSource` (tarefas com e sem
horário e hábitos pela `TaskAgendaService.pending`; pessoais + de grupo em que a pessoa é responsável), `CalendarDigestSource`
(eventos da agenda conectada), `CommitmentDigestSource` (compromissos da Frequência; ligado a uma matéria vira aula da
Escola; dia marcado "sem aula" e ligado a tarefa ficam fora), `BillDigestSource` (fixos de despesa ativos com dia do mês,
valor do ajuste do mês se houver, investimento fora, de hoje até +3 dias), `DeliveryDigestSource` (suas e dos grupos, não
entregues: previsão no dia ou movimento nas últimas 24 h), `SchoolDigestSource` (avaliações sem nota nem entrega, sem
tarefa ligada) e `VehicleDigestSource` (documentos e revisões com data, para o dono e quem lança). Cada fonte faz **uma
consulta por lote** (lista de pessoas, por janela distinta) e devolve `DigestItem` (valor só nos fixos e documentos, para a
tela). `DigestAudience` lê preferências, módulos escondidos e fuso de todos numa vez; `DigestRecipient` filtra partes
tiradas (`digest_off`) e módulos escondidos. As fontes só recebem as pessoas que `DigestDueQueries` achou (nada de
consulta em todos os fixos ou tarefas de todos a cada minuto).

**Resumo da semana** (`WeeklyDigestService`, no mesmo job): quem tem `weekly_enabled` e cujo dia e horário caíram na
janela no fuso dele (`DigestDueQueries.weekly`), devido pelo `NotificationTimes.weeklyDue` (mesmo horário
do resumo, dia da semana no fuso da pessoa, até 3 h de atraso), marca própria `last_weekly_date` por `update ... returning`
condicional (idempotente), próximos 7 dias pelas mesmas fontes e a semana que passou por `WeekRecapQueries` (contagens
agregadas, gastos ocasionais pela data contra o mês até hoje, investimento fora). Ignora as partes tiradas do resumo do
dia; módulo escondido fica de fora. Prévia `nextWeekly` por `NotificationTimes.nextWeekly`.

**Extensão**: parte nova = valor em `DigestSection` + `SectionSource` + texto em `PushTexts.PART_LABELS` e no front
(`features/notifications/digest.ts`).

**Push**: toda notificação vira também push (texto em `PushTexts`, link para a tela) e cada mensagem nova do chat vai
para os outros membros (tag por grupo, a última substitui). O envio roda depois do commit, numa thread virtual, e
nunca afeta a ação; resposta `404`/`410` do serviço de push apaga a inscrição. Até 10 aparelhos por pessoa (os mais
antigos saem).

### Grupos

Não membro recebe `404`; ação de admin feita por membro comum, `403`.

| Método | Rota | Descrição |
|---|---|---|
| GET / POST | `/api/groups` | Meus grupos por nome (`{id, name, imageUrl, memberCount, role, pinned}`) · cria `{name}` (quem cria é admin) |
| GET | `/api/groups/shortcuts` | Até 3 grupos para a sidebar: fixados (na ordem em que foram fixados) e depois os de atividade mais recente |
| PUT | `/api/groups/{id}/pin` | `{pinned}` fixa/desafixa na sidebar de quem pede (até 3; o 4º → 400). Não conta como atividade |
| GET / PUT / DELETE | `/api/groups/{id}` | Detalhe com membros · renomear (admin) · excluir (admin) |
| PUT / DELETE | `/api/groups/{id}/image` | Multipart `file` (JPEG/PNG até 1 MB, 64–4096 px), regravado como JPEG ≤ 512 px · remover (admin) |
| GET | `/api/groups/{id}/image?v=` | Imagem (membros e convidados); cache privado de 30 dias (a URL muda a cada imagem) |
| POST | `/api/groups/{id}/leave` | Sair (último admin → membro mais antigo vira admin; último membro → grupo excluído) |
| DELETE | `/api/groups/{id}/members/{userId}` | Remover membro (admin) |
| PUT | `/api/groups/{id}/members/{userId}/role` | `{role: ADMIN\|MEMBER}` (admin; o grupo mantém ao menos um admin) |
| GET | `/api/groups/{id}/invite-candidates?q=` | Busca por nome/@username (admin, mín. 2 caracteres, até 10) com `status` `MEMBER`/`INVITED`/nulo |
| GET / POST | `/api/groups/{id}/invites` | Pendentes enviados · convidar `{userIds}` (até 20; ignora membros/já convidados) e notificar |
| DELETE | `/api/groups/{id}/invites/{inviteId}` | Cancelar convite (admin) |
| GET | `/api/groups/invites` · `/api/groups/invites/count` | Convites recebidos pendentes ("Solicitações") |
| POST | `/api/groups/invites/{inviteId}/accept` · `/decline` | Responder convite |
| GET / POST / DELETE | `/api/groups/{id}/invite-link` | Link ativo (`{token, expiresAt}`; sem link, 204) · gerar novo (7 dias; invalida o anterior) · desativar |
| GET | `/api/groups/join/{token}` (+ `/image`) | Prévia do grupo pelo link (`{groupId, name, imageUrl, memberCount, member}`) |
| POST | `/api/groups/join/{token}` | Entrar pelo link (aceita convites pendentes do mesmo grupo) |

Toda escrita com sucesso em `/api/groups/{id}/...` (e entrar no grupo) atualiza a **última atividade** do grupo
(`last_activity_at`), usada nos atalhos.

### Chat do grupo (`/api/groups/{groupId}/chat`)

| Método | Rota | Descrição |
|---|---|---|
| GET | `/messages?before=&size=` | Histórico por cursor: sem `before`, as mais recentes; `before` = id da mais antiga já carregada. `size` 1–100 (padrão 30). `{items (antiga → nova), hasMore}` |
| POST | `/messages` | `{body (até 2000), replyToId?}` → `201`. 30/min por pessoa (`429`). Quem envia fica com o chat lido |
| PUT / DELETE | `/messages/{id}` | `{body}` edita (`editedAt`) · apaga (`deleted`, `body` nulo). Só o autor (`403`); apagada não edita (`400`) |
| POST | `/read` | Marca como lido até agora → `204` (não conta como atividade) |
| GET | `/api/groups/chat/unread` | `{groupId: total}` dos meus grupos com não lidas (dos outros, depois da última leitura ou de quando entrei) |
| GET | `/api/groups/chat/stream` | SSE (`text/event-stream`) de todos os meus grupos: evento `message` com a mensagem nova, editada ou apagada. "Ping" (comentário) a cada 25 s; até 5 conexões por usuário |

Mensagem: `{id, groupId, author: UserSummary, body, replyTo: {id, author, body (até 140)} | null, createdAt, editedAt, deleted}`.
Não membro → `404` em tudo. Excluir a conta apaga as mensagens da pessoa (respostas a elas ficam sem a citação).

### Amigos (`/api/friends`) e conquistas

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/friends` | Amigos por nome (`[{user, since}]`, até 200) |
| GET | `/api/friends/candidates?q=` | Busca por nome/@username (mín. 2 caracteres, até 10) com `status` `FRIEND`/`SENT`/`RECEIVED`/nulo |
| GET | `/api/friends/requests` · `/requests/count` | Pendentes `{received, sent}` (`[{id, user, createdAt}]`) · `{count}` recebidos |
| POST | `/api/friends/requests` | `{userId}` envia o pedido (`{status: PENDING}`) ou, se a pessoa já tinha pedido, aceita (`ACCEPTED`). 30/h, até 50 sem resposta |
| POST | `/api/friends/requests/{id}/accept` | Aceitar (só quem recebeu) |
| DELETE | `/api/friends/requests/{id}` | Recusar (recebido) ou cancelar (enviado) |
| GET / DELETE | `/api/friends/{userId}` | Perfil do amigo `{user, since, achievements}` (sem as `ownerOnly`) · desfazer amizade. Não amigo → 404 |
| GET | `/api/achievements` | Minhas conquistas `[{code, value, level, maxLevel, target, unlockedAt, ownerOnly}]` (todas) |

Conquistas: cada nível alcançado fica em `user_achievements` com a data (`unlockedAt` = do nível atual) e não se perde
se os dados diminuírem; no nível máximo a contagem para. Confere depois de cada ação e ao ler. Códigos: `TASKS_DONE` (ocorrências concluídas por mim), `GROUP_TASKS_DONE` (as de
grupo), `HABIT_STREAK` (maior sequência entre os hábitos pessoais em andamento), `FRIENDS`, `GROUPS` e
`TRANSACTIONS` (lançamentos; `ownerOnly`). Os valores de cada nível ficam em `achievement/Achievement`.

### Retrospectiva (`/api/retrospective`)

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/retrospective` | Ano padrão (em janeiro, o que acabou, se a conta já existia; senão o atual) |
| GET | `/api/retrospective/{ano}` | Ano do cadastro da conta até o atual (fora disso 400). `{year, years, from, to, complete, finance, tasks, notes, attendance, school, contests, vehicles, deliveries, achievements, groups}` |

Só os números de quem está logado. Bloco nulo = módulo escondido no perfil (Concursos segue a Escola; conquistas, Amigos)
ou sem nada no ano. Ano corrente conta até hoje (`to`). `finance`: `income`, `expense` (sem investimento), `invested`,
`balance`, `savedPercent`, `entries` (ocasionais) e até 5 `categories` `{name, color, total, percent}`; fixos com o ajuste
de cada mês, como no resumo. `tasks`: `done` (sem hábitos), `groupDone`, `habitDays` (dias de hábito feitos), `byMonth` (12, sem hábitos), `bestMonth`,
`habit {title, best}`. Porcentagens (`savedPercent`, `percent`, `rate`) arredondam para baixo e nunca dão 0 ou 100 sem ser exato. `notes`:
`created`. `attendance`: marcações `present`, `absent`, `canceled`, `rate`. `school` (vínculo com mais matérias no ano):
`course`, `courses`, `passed`, `hours`, `average` (do ano), `index` (até o fim do ano). `contests`: `answered`, `correct`,
`rate`, `essays`, `attempts`. `vehicles` (os da pessoa): `km`, `fuelUps`, `liters`, `spent`. `deliveries`: `delivered`,
`tracked`. `achievements`: `unlocked` (níveis no ano). `groups`: `joined`, `total`, `messages`.

### Financeiro em grupo (`/api/groups/{groupId}/finance`)

| Método | Rota | Descrição |
|---|---|---|
| POST | `/items` | `{transactionIds, recurringIds, mode: SYNC\|COPY}` — leva itens pessoais (sincronizado repetido é ignorado) → `{added, skipped}` |
| GET | `/origins` | Meus itens pessoais que já estão no grupo (`{originId, synced}`) |
| GET | `/transactions?month=&type=&page=&size=&sort=` | Ocasionais do grupo. `sort`: `date` (padrão, desc), `description`, `category`, `member`, `amount` |
| GET | `/recurring?type=&page=&size=&sort=` | Fixos do grupo. `sort`: `amount` (padrão, desc), `description`, `category`, `member`, `day`, `start` |
| POST | `/transactions` · `/recurring` | Cadastra direto no grupo (mesmo corpo do pessoal; categoria de quem cadastra) → `201` com o item. Fica como cópia sem item pessoal |
| PUT / DELETE | `/transactions/{id}` · `/recurring/{id}` | Editar cópia (só quem levou; sincronizado → `400`) · tirar do grupo (quem levou ou admin) |
| PUT | `/transactions/{id}/month` | `{month, following?}` adianta/adia a parcela (cópia de quem levou) e, com `following`, as seguintes → `{moved}` |
| GET | `/summary?month=` | Resumo no formato do pessoal + `members: [{member, income, expense, invested, balance}]` + `reserve: {manual, invested, total}` (reserva do planejamento + investimentos do grupo até o mês); categorias somadas pelo nome (`categoryId` = `TIPO:nome`) |
| GET | `/summary/history?until=&months=` | Série mensal do grupo (1 a 24) |
| GET | `/summary/category-items?category=&month=` | Itens da categoria (chave do resumo) agrupados pela descrição |

Itens de grupo trazem `category {id, name, color}` (de quem levou), `member {id, name, username}`, `synced` e `mine`.
Ao **criar** fixo ou ocasional, `groupIds` (até 20) + `shareMode` (padrão `SYNC`) já levam o item para esses grupos.

### Planejamento em grupo (`/api/groups/{groupId}/planning`)

| Método | Rota | Descrição |
|---|---|---|
| GET | `?scenario=&extraIncome=&extraExpense=` | Simulação completa: `settings`, `base` (de onde vem o saldo do mês), `outcome` (total, falta, ponto mais baixo, saldo final), `timeline` mês a mês, `items` (por prioridade, com `considered`, `shortfall`, `earliestMonth`, `monthlySaving`/`installmentAmount`, `overdue`) e `acquired`. `scenario` simula o cenário em vez dos ativos; `extra*` = "e se" (não salvo) |
| POST / PUT / DELETE | `/items` · `/items/{id}` | Item `{name, kind: PURCHASE|INVESTMENT, amount, targetMonth, installments (1–120), notes, active, url, linkTitle, linkSite, linkPrice, referenceSite, referenceTitle, referenceUrl, referencePrice, imageData, removeImage}`. `reference*` = produto parecido de onde vieram preço/foto. `imageData` = data URL JPEG/PNG (até 1 MB). Editar/excluir: quem cadastrou ou admin |
| PUT | `/items/{id}/active` | `{active}` — liga/desliga na simulação (qualquer membro) |
| PUT | `/items/order` | `{itemIds}` — nova prioridade (os demais vão para o fim) |
| POST / DELETE | `/items/{id}/acquire` | `{date, amount, launch, categoryId}` — marca como comprado/feito; `launch` lança despesa no grupo (em parcelas, se parcelado) · desfaz |
| GET | `/items/{id}/image` | Foto do item (membros; cache privado com `?v=`) |
| PUT | `/settings` | `{reserve, averageMonths: 0|3|6|12, manualBalance}` — base da simulação (qualquer membro). Resposta (e `settings` da simulação) traz também `invested` (investimentos do grupo até o mês atual) e `totalReserve` = `reserve + invested`, de onde a simulação parte |
| GET / POST | `/scenarios` | Lista · cria `{name, itemIds}` (`itemIds` nulo = ativos agora; até 20 por grupo) |
| PUT / DELETE | `/scenarios/{id}` | Edita nome/itens (qualquer membro) · exclui (quem criou ou admin) |
| POST | `/scenarios/{id}/apply` | Deixa ativos só os itens do cenário |
| GET | `/scenarios/compare?extraIncome=&extraExpense=` | `outcome` dos itens ativos e de cada cenário |
| POST | `/link-preview` | `{url}` → `{url, title, titleFromUrl, price, currency, site, imageData, blocked, reference}`. A API busca a página (anti-SSRF, 20 por usuário / 10 min); loja que bloqueia vem com `blocked` e nome tirado do link (ou do destino da página de verificação). Faltou preço ou foto → `reference` = `{site, title, url, price, stores, store, imageData}` de produto parecido no Buscapé (nulo se nada parecido) |
| POST | `/price-reference` | `{name}` → `{reference}` — mesmo que acima, pelo nome (sem link); conta no mesmo limite |

Simulação: saldo do mês = fixos do grupo no mês (vigência + ajustes) + média de (ganhos − despesas) ocasionais dos
`averageMonths` meses completos anteriores **que têm lançamentos** (nenhum → mês atual; lista em `base.averageBasis`)
(ou `manualBalance`) + "e se". Itens ativos entram por prioridade: cada um
só usa o que sobra depois dos anteriores (`shortfall` = falta a mais que ele causa). Mostra ao menos 24 meses (até o
fim do último pagamento, máx. 20 anos) e simula mais 5 anos para achar `earliestMonth`. Até 100 itens por grupo.

### Tarefas (`/api/tasks` e `/api/groups/{groupId}/tasks`)

Mesmas rotas para as tarefas pessoais (`/api/tasks`) e as de um grupo (`/api/groups/{groupId}/tasks`, só membros —
quem não é recebe 404). Ocorrência = `taskId` + `date` (dia pela regra; `null` na tarefa sem data). Abaixo, `/api/tasks`
vale para as duas bases.

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/tasks/agenda?from=&to=&overdue=&list=&tag=&assignee=&sort=` | `{today, overdue, days: [{date, items}]}` de `from` a `to` (até 62 dias). `overdue=true` traz as pendentes antes de `from` (repetidas: últimos 90 dias). `sort`: `MANUAL` (padrão), `PRIORITY`, `TIME`; pendentes antes das concluídas; puladas não aparecem. Pessoal sem `list`/`tag`: inclui as ocorrências de grupo em que a pessoa é a responsável (item com `groupId`, depois das pessoais na ordem manual). `assignee` (grupo): só as desse responsável |
| GET | `/api/tasks/undated?list=&tag=&assignee=&sort=` | Pendentes sem data (mesma regra da agenda) |
| GET | `/api/tasks/conflicts?date=&time=&duration=&people=&task=` | Choque de horário: pendentes de `date` que se cruzam com `time` + `duration` (nula = 30 min; sem duração contam 30) → `[{taskId, date, title, dueTime, durationMinutes, groupId, people}]`. Pessoal: a agenda da pessoa (com as de grupo em que é responsável). Grupo: as do grupo com algum de `people` (ids separados por vírgula; `people` da resposta = quem tem o choque) ou sem responsável e, se quem consulta está em `people`, também a agenda pessoal dele. `task` sai da conta · `400` duração fora de 1 a 1440 ou mais de 50 pessoas |
| GET / PUT | `/api/tasks/agenda-settings` | Horas visíveis na agenda `{dayStart, dayEnd, sleepMinutes}` (0–23 e 1–24, pelo menos 4 horas; padrão 6 e 23), da pessoa (vale nos grupos). `sleepMinutes`: sono de segunda a domingo (7 valores, 0–960 min, padrão 480); nulo no PUT mantém o salvo |
| GET | `/api/tasks/history?page=&size=&sort=` | Concluídas (paginado). `sort`: `completedAt` (padrão, desc). Cada item traz `completedDay` (dia da conclusão no fuso `TIME_ZONE`) e `dayCount` (concluídas nesse dia, contando todas as páginas) |
| GET | `/api/tasks/habits` | Hábitos abertos: `{taskId, title, listId, groupId, repeat, start, streak, best, monthRate, monthDone, monthDue, days: [{date, state}]}` (7 últimos dias; `state` `DONE\|SKIPPED\|MISSED\|PENDING` ou nulo se o dia não é da regra) |
| GET | `/api/tasks/{id}` | Tarefa completa (regra, subtarefas) para editar |
| POST | `/api/tasks` | `{title, notes, priority, dueDate, dueTime, durationMinutes, listId, tagIds, habit, repeat, subtasks: [{id?, title}], reminderMinutes, recurringEntryId, assignees, allMembers, rotation, completion}` (os quatro últimos só em grupo; `recurringEntryId` só pessoal) |
| PUT | `/api/tasks/{id}?from=` | Sem `from`: todas as ocorrências. Com `from`: esta e as próximas — a série acaba antes do dia e uma nova começa (resposta = a nova) |
| PUT | `/api/tasks/{id}/occurrence` | Só esta: `{date, moveTo, title, notes, dueTime, priority}` |
| PUT | `/api/tasks/{id}/move` | `{date, to}` — muda o dia só desta (`to` nulo = sem data, só sem repetição) |
| PUT | `/api/tasks/{id}/status` | `{date, status: DONE\|SKIPPED\|PENDING}` (pular só em repetida) |
| PUT | `/api/tasks/{id}/overdue` | `{status: DONE\|SKIPPED}` para todas as atrasadas da tarefa → `{updated}` |
| PUT | `/api/tasks/{id}/subtasks/{subtaskId}/check` | `{date, done}` — checklist da ocorrência |
| PUT | `/api/tasks/{id}/assignee` | Grupo: `{date, assigneeId}` — uma pessoa só nesta ocorrência (`null` volta ao da tarefa; sem repetição vira a responsável da tarefa) |
| PUT | `/api/tasks/{id}/group` | Pessoal: `{groupId}` leva a tarefa para o grupo (membro; senão `404`); quem levou vira a responsável; lista, etiquetas e fixo saem; ocorrências e subtarefas ficam → tarefa do grupo · `400` pela rota do grupo ou grupo no limite |
| DELETE | `/api/tasks/{id}?scope=THIS\|FOLLOWING\|ALL&date=` | Só esta (= pular), esta e as próximas, ou a tarefa inteira (padrão). Grupo: só quem criou ou admin (403) |
| GET | `/api/tasks/{id}/comments?page=&size=&sort=` | Grupo: comentários paginados (`sort`: `createdAt`, padrão desc) `{id, author, body, createdAt, canDelete}` |
| POST / DELETE | `/api/tasks/{id}/comments[/{commentId}]` | Grupo: `{body}` (até 2000; 1000 por tarefa) · apagar: quem escreveu ou admin (403) |
| PUT | `/api/tasks/order` | `{taskIds}` — as listadas trocam de posição entre si, na ordem dada |
| GET | `/api/tasks/labels` | `{lists, tags}` com `openCount` |
| POST / PUT / DELETE | `/api/tasks/lists[/{id}]` e `/api/tasks/tags[/{id}]` | `{name, color}` · `409` se nome repetido · excluir desliga das tarefas |

`repeat`: `{unit: DAY|WEEK|MONTH|YEAR, interval: 1–999, weekdays: [1–7] (semanal), monthMode: DAY_OF_MONTH|LAST_DAY|WEEKDAY
(mensal), fromCompletion, until | count}`. Precisa de `dueDate` (início). "A partir da conclusão" tem uma ocorrência
por vez (`dueDate` avança ao concluir/pular: hoje + intervalo; desfazer só a última). Limites: 2000 tarefas abertas,
50 subtarefas, 10 etiquetas por tarefa, 50 listas, 100 etiquetas. Horário exige dia; duração exige horário; hábito
exige repetição em dias fixos (não "a partir da conclusão").

- **Hábito** (`HabitStats`, olhando até 400 dias): cada dia da regra é feito, pulado, não feito (passou pendente) ou
  pendente (hoje). `streak` = feitos desde o último não feito (pulado e hoje pendente não contam nem quebram);
  `best` = maior sequência; `monthRate` = feitos ÷ (feitos + não feitos) no mês (nulo sem dias). O item da agenda traz
  `streak` (nulo se não é hábito). Dividir a série cria outra tarefa: a sequência recomeça.
- **Lembrete** (`reminderMinutes` 0–43200, ou seja, até 30 dias; exige `dueTime`; tirar o horário apaga): `TaskReminderJob` roda a cada
  minuto (fuso `TIME_ZONE`) e avisa as ocorrências pendentes cujo horário menos os minutos caiu na janela; mover ou
  editar só esta usa o dia e o horário novos. Destino: pessoal → dono; grupo → responsável da ocorrência ou todos os
  membros. API parada: recupera no máximo 10 min. Cada tarefa gera as ocorrências só até onde o lembrete dela alcança
  (1 dia para os curtos; 7, 15 ou 30 dias para os antecipados).
- **Fixo** (`recurringEntryId`): só em tarefa pessoal e só fixo do próprio usuário (`400` senão); excluir o fixo
  desliga (`SET NULL`). O valor é registrado pelo front em `PUT /api/finance/recurring/{id}/adjustments/{month}`.

Em grupo: qualquer membro cria, edita, conclui e comenta; o item traz `groupId`, `assignees` (responsáveis da
ocorrência: trocado só nela, vez do rodízio, todos os membros com `allMembers` ou os fixos), `allMembers`, `rotating`,
`completion`, `doneBy`, `createdBy`, `completedBy`, `commentCount` e `canDelete`. `assignees` (até 50), `allMembers` e
`rotation` (2 a 50 membros, sem repetir; precisa de repetição) não vão juntos. `completion: EACH` (só com mais de um
responsável ou `allMembers`; senão vira `ANY`): `status DONE` de um responsável grava só a parte dele (`doneBy`) e a
ocorrência fecha quando todos fizeram; `PENDING` desfaz só a parte de quem pede; quem não é responsável conclui para
todos. Lembrete e aviso de atrasada vão para os responsáveis que não fizeram a sua parte. Rodízio: a ocorrência de índice *i* é de
`rotation[(rotation_start + i) mod n]`; "a partir da conclusão" avança `rotation_start` a cada ocorrência resolvida;
"esta e as próximas" continua a vez de onde parou. Ao concluir/pular, o responsável fica gravado na ocorrência. Quem sai
do grupo deixa de ser responsável, sai dos rodízios e leva os comentários (as tarefas ficam). Aviso diário das
atrasadas: `TaskOverdueJob` (8h no fuso `TIME_ZONE`). Agendamentos ligam com `lifepedia.scheduling.enabled` (padrão
`true`; `false` nos testes).

### Frequência (`/api/attendance`)

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/attendance` | Compromissos da pessoa (lista completa, até 50, por nome) com `stats` `{presences, absences, pending, canceled, remaining, upcoming}` contados até hoje (ou até o fim); `upcoming` = encontros que ainda vão acontecer, de hoje até o fim (sem os já marcados; nulo sem data de fim) e `task` ligada |
| POST / PUT | `/api/attendance` · `/{id}` | `{name, color, weekdays [1..7], time "HH:mm", durationMinutes 5–720, startDate, endDate?, maxAbsences 0–999, taskId?}` · início até 5 anos atrás, período até 5 anos · `taskId` de tarefa pessoal da pessoa (senão 404) |
| DELETE | `/api/attendance/{id}` | Apaga com as marcações (a tarefa fica) → `204` |
| GET | `/api/attendance/{id}/days` | Dias que já chegaram, do mais novo: `{date, status, fromTask}` |
| PUT | `/api/attendance/{id}/days/{date}` | `{status: PRESENT \| ABSENT \| CANCELED \| null}` (nulo tira) · dia fora da regra → 400 · presença/falta depois de hoje → 400 |
| GET | `/api/attendance/agenda?from=&to=` | Dias dos compromissos no intervalo (até 62 dias) com `status`, `taskId` e as faltas do compromisso |
| GET | `/api/attendance/tasks` | Tarefas pessoais em aberto com data, para ligar |
| POST | `/api/attendance/import` | `{commitment, marks: [{date, status}]}` cria com as marcações; `{targetId, marks}` grava no existente (dados do compromisso não mudam; a marcação nova vale sobre a antiga) · até 500 dias · dia inválido → 400 e nada é gravado |

`status` do dia: marcação gravada; senão `PRESENT` com `fromTask` se a tarefa ligada foi concluída naquele dia (pela
regra); senão `PENDING` se já terminou (hoje: depois de `time + durationMinutes`, fuso `TIME_ZONE`) ou `UPCOMING`.

### Notas (`/api/notes` e `/api/groups/{groupId}/notes`)

Mesmas rotas para as notas pessoais e as do grupo (só membros; quem não é membro recebe 404).

| Método | Rota | Descrição |
|---|---|---|
| GET | `/` | Paginado (`page`, `size` 1–100, padrão 20; `sort` `updatedAt` (padrão, desc), `createdAt` ou `title`; fixadas sempre primeiro) · filtros `status` (`ACTIVE` padrão, `ARCHIVED`, `TRASH`, `TEMPLATE` só pessoal), `q` (título e texto), `folderId`, `tagId`, `taskId`, `commitmentId` · item sem o conteúdo, com `excerpt` (começo sem markdown), `editedBy` e `canDelete` |
| GET | `/all` | `[{id, title, icon}]` das notas em uso (sem modelos nem lixeira), para os links `[[Nome]]` |
| GET | `/{id}` | Nota inteira com `version`, `task`/`commitment` ligados, `backlinks` (notas que citam `[[título]]`), `createdBy`/`editedBy` |
| POST | `/` | `{title ≤200, content ≤200 mil, folderId?, tagIds ≤20, icon?, color?, taskId?, commitmentId?, template?}` → `201` · até 2000 por dono · modelo e compromisso só pessoal · pasta/etiqueta/tarefa de outro dono → 400 |
| PUT | `/{id}` | Mesmo corpo + `version` (a que a pessoa tinha): diferente da atual → `409` · na lixeira → 400 · tira fotos que saíram do texto há mais de 1 h |
| PUT | `/{id}/pin` · `/{id}/archive` | `{pinned}` · `{archived}` → `204` |
| DELETE | `/{id}` | Lixeira → `204` · só quem criou ou admin do grupo (403) |
| POST | `/{id}/restore` · DELETE `/{id}/permanent` | Restaura · apaga de vez (só da lixeira) com as fotos |
| GET | `/{id}/activity` | 30 últimas `{action, user, at}` (`CREATED`, `EDITED`, `ARCHIVED`, `UNARCHIVED`, `TRASHED`, `RESTORED`) |
| POST | `/{id}/images` | Multipart `file` (JPEG/PNG até 1 MB) → `201 {url}` (JPEG de até 1600 px) · até 30 por nota |
| GET | `/{id}/images/{key}` | A foto (cache privado) |
| GET | `/labels` | `{folders: [{id, name, count}], tags: [{id, name, color, count}]}` |
| POST / PUT / DELETE | `/folders` · `/folders/{id}` | `{name ≤80}`; nome repetido → 409; excluir só tira das notas |
| POST / PUT / DELETE | `/tags` · `/tags/{id}` | `{name ≤40, color}`; nome repetido → 409 |
| GET | `/link-options` | `{tasks, commitments}` em aberto que dá para ligar (grupo: tarefas do grupo, sem compromissos) |

`NoteTrashJob` (3h45) apaga de vez o que está na lixeira há mais de 30 dias.

### Financiamentos (`/api/financings` e `/api/groups/{groupId}/financings`)

Mesmas rotas para os pessoais e os do grupo (só membros; quem não é membro recebe 404). Taxas em % ao mês; cálculo
todo na API (`FinancingMath`).

| Método | Rota | Descrição |
|---|---|---|
| POST | `/simulate` | `{kind: HOUSE\|APARTMENT\|CAR\|MOTORCYCLE\|OTHER, condition: NEW\|USED, price ≥1000, downPayment, fgts?, startMonth?, months?, income?, customRate?, costs?: {chave: valor}, scenario?, system?}` → cenários `LOW`/`MEDIAN`/`HIGH` (quartis dos bancos) e `CUSTOM` (se `customRate`), SAC e Price de cada um (1ª/última parcela, total, juros, CET), `terms` (prazos lado a lado), `costs` (gastos padrão com `when`: `UPFRONT`/`FINANCED`/`INSTALLMENT`/`YEARLY`/`MONTHLY`), `costTotals`, `income` (% da renda, preço máximo a 30%), `banks` (parcela por banco), `schedule` (do cenário/sistema escolhidos), `correction` (TR no imóvel) e `warnings`. Nada é salvo |
| GET | `/rates?kind=` | `{source, low, median, high, index}` para preencher um contrato |
| GET / POST | `/simulations` | Salvas (mais nova primeiro) · `{name ≤120, input}` → `201` · até 100 por dono |
| DELETE | `/simulations/{id}` | Só quem salvou ou admin (403) |
| GET | `/` | Lista do dono com `progress` (pagas, saldo, %, próxima, quitar hoje) e `myShare` |
| GET | `/overview` | Pessoal: todos de que a pessoa participa (inclusive de grupos, com `groupName`) |
| GET | `/{id}` | Contrato + `progress`, `members` (parte, valor na próxima, `fixed`; `recurringEntryId` só o próprio), `extras`, `costs` (com `nextDate`), `schedule` e `canDelete` |
| POST / PUT | `/` · `/{id}` | `{name, kind, condition, price?, downPayment?, fgts?, financed, monthlyRate (0–20), system: SAC\|PRICE, months 1–420, firstMonth, dueDay, insuranceRate? (% do saldo ao mês), monthlyFee?, index: NONE\|TR\|IPCA\|INCC, bank?, reminderDays? (0–15), notes?, shares?: [{userId, share}]}` (`shares` só grupo, soma 100; ao criar sem `shares` divide igual) · até 50 por dono · refaz os fixos ligados |
| DELETE | `/{id}` | Só quem cadastrou ou admin (403); apaga os fixos gerados |
| POST | `/{id}/extras/preview` · `/{id}/extras` | `{month, amount, mode: TERM\|PAYMENT}` → prévia `{monthsBefore/After, lastMonthBefore/After, nextPaymentBefore/After, interestSaved, totalSaved}` · registra (mês entre a 1ª e a última parcela; até 120) |
| DELETE | `/{id}/extras/{extraId}` | Remove a amortização |
| POST / PUT / DELETE | `/{id}/costs` · `/{id}/costs/{costId}` | Gasto do bem `{name ≤80, amount, frequency: MONTHLY\|YEARLY, dueMonth (anual), dueDay}` · até 30 |
| PUT | `/{id}/my-fixed` | `{enabled, categoryId (ao ligar), shareToGroup?}`: fixo pessoal com a parte de quem chama (valor do 1º mês + ajuste em cada mês diferente, via `ScheduledFixed`); no grupo pode ir sincronizado para o grupo |

`FinancingRateJob` (1 min depois de subir e a cada 6 h) guarda as taxas por banco (Olinda, `ConsultaUnificada` por
intervalo de datas: a consulta ordenada leva mais de 10 s) e os índices (SGS 7811 TR, 433 IPCA, 7456 INCC e, para o
simulador do financeiro, 4391 CDI e 4390 Selic; até 20 valores por consulta, sem o mês atual, que no CDI e na Selic vem
parcial);
`FinancingReminderJob` (8h) manda `FINANCING_DUE`/`FINANCING_COST_DUE` `reminderDays` antes do vencimento.

### Arquitetura (`/api/architecture`)

Projeto do dono, compartilhado com amigos e grupos do dono com papel `VIEW` (ver), `COMMENT` (+ comentar) ou `EDIT`
(+ versões, anexos, vistas, variantes, cômodos, luzes, editar dados; usa o espaço do dono). Sem acesso → `404`; papel menor → `403`; compartilhar e
excluir o projeto só o dono. A maquete é um **GLB** gerado e comprimido no navegador (o `.skp` não é lido), em metros.

| Método | Rota | Descrição |
|---|---|---|
| GET | `/projects` | `{owned, shared (com role e sharedVia = grupo), usage {usedBytes, quotaBytes, maxModelBytes}}`, mexidos por último primeiro |
| POST | `/projects` | `{name ≤120, description?, latitude? (-90..90), northDegrees? (0..359)}` → detalhe · até 20 por conta |
| GET / PUT / DELETE | `/projects/{id}` | Detalhe (`role`, `versions` prontas da mais nova, `views`, `attachments`, `openComments`, `usage` para quem edita) · editar (`EDIT`) · excluir tudo e os arquivos (dono) |
| PUT / GET | `/projects/{id}/cover` | Capa (multipart `file`, JPEG/PNG até 1 MB, regravada com 960 px) · imagem |
| POST | `/projects/{id}/versions` | `{sizeBytes, label?, note?, sourceName?, sourceBytes?}` → `201 {id, uploadUrl}`: reserva o espaço (versão `PENDING`; some em 2 h sem arquivo) · `400` acima do limite da maquete ou sem espaço · `409` com 3 envios em andamento · até 30 versões |
| PUT | `/versions/{id}/model` | Corpo = o GLB cru (`model/gltf-binary`), até o tamanho reservado, só quem reservou → versão pronta, número novo e atual · `400` se não for GLB 2.0 inteiro · `409` já enviada · 20/h |
| GET | `/versions/{id}/model` | O GLB (cache privado longo, ETag) |
| PUT / DELETE | `/versions/{id}` | `{label, note}` · excluir (comentários juntos; a atual passa a ser a mais nova) |
| PUT | `/projects/{id}/current` | `{versionId}` |
| GET / POST | `/projects/{id}/comments` | `?versionId=` (em ordem) · `{versionId, body ≤1000, point [x,y,z]}` (`COMMENT`; 20/min; até 500 por versão) |
| PUT / DELETE | `/projects/{id}/comments/{commentId}[/resolved]` | `{resolved}` · excluir: quem escreveu ou quem edita |
| POST / DELETE | `/projects/{id}/views[/{viewId}]` | `{name ≤60, position [x,y,z], target [x,y,z]}` (`EDIT`, até 30) |
| GET | `/projects/{id}/scene?versionId=` | Cena da versão: `{variants, rooms, lights}` (`VIEW`) |
| POST / PUT / DELETE | `/projects/{id}/variants[/{variantId}]` | `{versionId, name ≤60, materials: {"<índice do material>": {color "#rrggbb"?, texture?, scale 0,05..20?}}}` (até 300 materiais; PUT sem `versionId`) · `EDIT`, até 20 por versão |
| POST / PUT / DELETE | `/projects/{id}/rooms[/{roomId}]` | `{versionId, name ≤60, point [x,y,z], ceiling?, area? (m²), outline [[x,z]...] ≤128}` (achado no navegador) · renomear `{name}` · `EDIT`, até 60 por versão |
| POST / DELETE | `/projects/{id}/lights[/{lightId}]` | `{versionId, point, color "#rrggbb", intensity 0,1..5}` · `EDIT`, até 40 por versão |
| GET / POST | `/projects/{id}/attachments` | Lista · multipart `file` + `name`: imagem (até 1 MB, regravada com 2048 px) ou PDF (até 15 MB) (`EDIT`, até 60, conta no espaço) |
| GET / DELETE | `/projects/{id}/attachments/{attachmentId}[/file]` | Arquivo inline (PDF com `Content-Security-Policy: sandbox`) · excluir (`EDIT`) |
| GET | `/projects/{id}/shares` · `/share-options` | Pessoas, grupos e links ativos · amigos e grupos do dono que ainda não têm acesso (dono) |
| PUT / DELETE | `/projects/{id}/shares/users/{userId}` · `/shares/groups/{groupId}` | `{role}` (só amigo aceito / grupo de que o dono é membro; avisa na 1ª vez) · tirar o acesso · até 50 |
| DELETE | `/projects/{id}/shares/me` | Quem recebeu direto sai do projeto |
| POST / DELETE | `/projects/{id}/links[/{linkId}]` | `{days 1..365}` → `{id, token, expiresAt}` (até 5 ativos) · apagar (para na hora) |
| GET | `/api/public/architecture/{token}` · `/{token}/model` | **Sem login**: nome, descrição, nome do dono, versão atual, vistas e a cena dela (`scene`: variantes, cômodos e luzes) · o GLB · `404` vencido/apagado · 120 por IP a cada 10 min |

`ArchitectureCleanupJob` (a cada hora) apaga reservas vencidas e links vencidos há mais de 30 dias.

### Integrações (`/api/integrations`)

| Método | Rota | Descrição |
|---|---|---|
| GET | `/` | `{providers: [{provider, available, unavailable}], accounts}`; conta sem token: apelido, cor, login, `baseUrl`, `status` (`ACTIVE`/`ERROR`), `lastSyncAt`, `lastError`, `tokenExpiresAt`, `canWrite`, `duolingo` e `projects` (projetos do Dev que usam) |
| GET | `/summary` | `{connected, problems, duolingo}` (Início e perfil) |
| POST | `/gitlab` · `/github` | `{baseUrl? (só GitLab; vazio = gitlab.com; só https 443), token, nickname?, color?}` → 201; token conferido no serviço (escopo `read_api`/`api`, validade). Mesmo usuário e servidor = troca o token · 15 tentativas/h |
| POST | `/duolingo` | `{username}` (perfil público) → 201; uma por pessoa (outra → 409) |
| POST | `/google/start` | `{url}` do consentimento (`state` cifrado, 10 min, com `nonce`) + cookie `lifepedia_google_state` (HttpOnly, `SameSite=Lax`, só em `/api/integrations/google`, 10 min) com o mesmo `nonce` |
| GET | `/google/callback` | Volta do Google (pública: o cookie `SameSite=Strict` não vem de outro site; a pessoa sai do `state`, que só vale com o cookie do mesmo navegador, uso único; o cookie é apagado na resposta): cria/atualiza a conta e redireciona para `/integracoes?conectado=<id>` ou `?erro=...` |
| PUT | `/{id}` | `{nickname, color}` |
| PUT | `/{id}/token` | `{token}`; precisa ser a mesma conta no serviço (outra → 400) |
| POST | `/{id}/sync` | Sincroniza agora (1 por minuto por conta → 429) |
| GET | `/{id}/syncs` | 20 últimas sincronizações (`outcome`, `manual`, `items`, `message`, `durationMs`) |
| DELETE | `/{id}` | Desliga: eventos, repositórios, MRs e issues saem em cascata (as tarefas ficam); Google revoga o acesso |
| GET | `/calendar?from&to` | Eventos do Google Agenda (até 62 dias), com a conta e a cor |

`IntegrationSyncJob`: a cada 5 min roda as contas na vez delas (`IntegrationProvider.interval`; em erro, a cada 6 h) e,
às 9h, avisa token que vence em 7 dias. Clientes: `code/GitLabClient`, `code/GitHubClient` (`CodeHost`),
`google/GoogleCalendarClient`, `duolingo/DuolingoClient`, todos via `ApiCalls` → `SafeHttpClient.exchange`.

### Dev (`/api/dev`)

| Método | Rota | Descrição |
|---|---|---|
| GET / POST | `/projects` | Projetos (ordem da pessoa) com `links`, `repos` (com as regras) e `counts`; criar `{name, color, description?, links? (até 12: label, url http(s), kind), calendarAccountId? (conta Google)}` · até 30 |
| PUT | `/projects/order` | `{ids}` |
| GET / PUT / DELETE | `/projects/{id}` | Detalhe: `project`, `items` (MRs, issues, pipelines; issue com `lane`, `laneSince`, `laneDays`, `laneLimit` e `mine` = atribuída, a mais parada primeiro), `events` (7 dias da conta Google do projeto), `activity` (12 semanas), `lanes` (colunas do quadro) |
| GET | `/projects/{id}/reports?month=yyyy-MM` | Anotações do mês (`day`, `text`, `updatedAt`), da mais nova |
| PUT / DELETE | `/projects/{id}/reports/{day}` | `{text}` (até 4000) grava a anotação do dia (dia futuro → 400) · apaga (204) |
| GET | `/projects/{id}/reports/{day}/suggestion` | `{text}`: tópicos com MRs abertos, aceitos e mexidos no dia, issues que mudaram de raia, commits e revisões (vazio = nada) |
| POST | `/projects/{id}/repos` | `{accountId, externalId}` (id do projeto no GitLab ou `dono/nome` no GitHub) → 201 e sincroniza · até 15 por projeto; repetido → 409 |
| GET | `/repo-options?accountId&q` | Repositórios da conta no serviço (`linked` = já ligado) · 30/min |
| PUT | `/repos/{id}` | `{importIssues, closeIssues, labelMrOpened?, labelMrMerged?, labelsClear?, lanes?: [{label, days? 1..365}] (até 8, em ordem)}`; etiquetas iguais ou raia repetida → 400 |
| GET | `/repos/{id}/labels` | Etiquetas do repositório no serviço |
| DELETE | `/repos/{id}` | Desliga o repositório (as tarefas ficam) |
| GET | `/today` | `events` de hoje, `myMergeRequests`, `reviews`, `failing`, `issues`, `problems` (contas em erro), `aiEnabled`, `projects`, `reports` (`projectId`, nome, cor, `written` = já anotou hoje) |
| GET | `/activity?weeks=12` | `days` (commits, MRs abertos, aceitos, revisões por dia) e `projects` (somas) · até 26 semanas |
| POST | `/daily` | Resumo do daily pelo Gemini: `{yesterday, today, blockers, text}` · 10/dia por pessoa; sem IA → 503 |

### Simulador do financeiro (`/api/finance/simulator`)

| Método | Rota | Descrição |
|---|---|---|
| POST | `/run?real=` | Corpo `{months 1..600, startBalance, useFixed, averageMonths 0\|3\|6\|12, changes?: [{name, type, amount, start, end?, once}] (até 30), investment?: {initial, monthly, source: CDI\|SELIC\|IPCA\|FIXED\|SAVINGS, rate (% do índice, taxa a.a. acima do IPCA ou prefixada; poupança ignora), tax, fromBalance}}` → `{start, real, base, rates (% a.a.), summary, points}` · 120/min |
| POST | `/compare?real=` | `{ids}` (2 ou 3 salvas) → `[{id, name, summary, points}]` |
| GET / POST | `/saved` | Salvas (mais nova primeiro) · criar `{name, input}` → 201 · até 50 |
| PUT / DELETE | `/saved/{id}` | Atualiza `{name, input}` · exclui (204) |

`points[]`: `current` (saldo sem mudanças), `simulated` (em conta + investimento líquido), `cash`, `contributed`,
`interest` (bruto), `tax` (IR se resgatar tudo) e `invested` (líquido), acumulados no fim do mês; com `real=true`, em
reais de hoje (IPCA projetado). Conta em `FinanceSimulator` (pura, `FinanceSimulatorTest`).

### Escola (`/api/school`)

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/school` | `{enrollments, shared, aiEnabled, week}`: vínculos (com `index`, `currentPeriod`, `courses`, `atRisk`, `advisor`, `official` = índices e carga pendente do SIGAA, `history` = leituras dos índices, `sigaaReadAt`), `week` = atividades pendentes atrasadas (até 30 dias) e dos próximos 7 dias de matérias em andamento e as matérias que colegas compartilharam nos grupos da pessoa (só links, professor, sala e até 5 próximas avaliações) |
| POST / PUT | `/enrollments` · `/enrollments/{id}` | `{kind, course, institution?, registration?, startPeriod? "2026.1", active, color, rules {scale NUMERIC\|CONCEPT, passAverage, lowAverage, minUnit, minAttendance}, required? {mandatory, optional, complementary}, complementaryDone?}` · média mínima acima da média para aprovar → 400 · até 10 |
| GET | `/enrollments/{id}` | `{enrollment, courses, periods, progress}`: matérias do semestre mais novo, média ponderada por semestre, horas cumpridas por tipo, em andamento, exigidas e semestres que faltam |
| DELETE | `/enrollments/{id}` | Apaga com matérias e avaliações (tarefas, pastas e compromissos ficam) → `204` |
| POST | `/enrollments/{id}/import` | `{courses: [ImportCourse], required?, dryRun?}` (até 200) → `{created, updated}`. Mesma matéria (semestre + código, ou nome) atualiza; nada é apagado; em andamento sem compromisso liga ao da Frequência com o código ou o nome; `required` vai para o vínculo |
| POST | `/enrollments/{id}/sigaa-home` | Tela inicial do SIGAA (lida no navegador): `{period, enrollment? {course?, startPeriod?, advisor?}, official? {indices, pendingMandatory, pendingOptional, pendingComplementary, totalRequired, percent}, classes: [{name, room?, schedule?, meeting? {weekdays, time, durationMinutes, startDate, endDate}, createCommitment}] (até 20), activities: [{courseName, courseId?, kind, title, dueDate, dueTime?, createTask, reminderMinutes?}] (até 100), news: [{courseName, date, text}] (até 50), reminderMinutes?, dryRun?}` → `{classes [{name, courseId, hasCommitment, commitmentCreated, conflicts}], activities [{courseName, title, matched, existing, hasTask, taskCreated}], newsAdded, coursesCreated, activitiesCreated, activitiesUpdated, commitmentsCreated}`. `courseId` = matéria escolhida (vale mais que o nome); já importada com tarefa só muda o dia da tarefa (lembrete fica), sem tarefa cria se `createTask`; `conflicts` = compromissos da Frequência e outras turmas no mesmo horário; grava `sigaaReadAt`, a leitura dos índices no histórico (mesmo dia substitui, até 100) e `newsUnread` na matéria com novidade nova |
| POST | `/courses/{id}/news-seen` | 204; a novidade da matéria deixa de ser nova |
| POST | `/enrollments/{id}/courses` | `CourseRequest` `{period?, code?, name, hours?, classCode?, category, status, teacher?, teacherEmail?, room?, schedule?, links? (até 12, http(s)), commitmentId?, groupId?}` → `CourseDetail` · em andamento com nota ganha 3 unidades · até 300 por vínculo |
| GET / PUT / DELETE | `/courses/{id}` | `CourseDetail` `{course, assessments, enrollmentName, scale}`; `course.result` = `{partial, average, outcome, gradeRisk, absenceRisk}` e `attendance` pelo compromisso ligado · compromisso de outra pessoa → 400 · grupo sem ser membro → 404 |
| PUT | `/courses/{id}/grades` | `{units: [{label, grade}] (até 8), recovery?, absences?, average?, attendance?, concept?, status?}` → `CourseDetail`; confere o risco na hora |
| POST | `/courses/{id}/notes-folder` | Cria (ou reaproveita) a pasta pessoal da matéria nas Notas → `CourseDetail` com `noteFolderId` |
| POST / PUT / DELETE | `/courses/{id}/assessments` · `/{assessmentId}` | `{title, kind, dueDate?, dueTime? "HH:mm", unit? 1–8, weight? 0,1–100, grade?, createTask?, reminderMinutes? 0–10080}` → `CourseDetail` · com data e `createTask` cria a tarefa pessoal (etiqueta = código da matéria); editar reagenda; excluir mantém a tarefa · até 40 |
| PUT | `/courses/{id}/assessments/{assessmentId}/done` | `{done}` → `CourseDetail`; entregue conclui a tarefa ligada e pendente a reabre. Com tarefa ligada, `doneAt` é o da tarefa (concluir nas Tarefas já conta) |
| POST | `/import/ai` | multipart `files` (até 3, 15 MB somados, PDF/PNG/JPG/WebP pelo conteúdo) → `{course, institution, required, courses}` lido pelo Gemini; nada é gravado · `503` sem IA · `429` (5 por pessoa por dia ou `AI_DAILY_LIMIT`) · `502` leitura falhou |

Contas em `SchoolMath`: unidade = média das avaliações com nota dela pelo peso (senão a digitada); parcial = média das
unidades com nota; com todas, a reposição troca a menor e a situação sai da regra (`APR` na média para aprovar, `APRN`
entre a mínima e ela com toda unidade na nota mínima, `REC` sem reposição, senão `REPN`/`REP`); conceito: A, B e C
aprovam. Índice = média final ponderada pela carga horária das matérias com média. `SchoolRiskJob` às 19h (e ao salvar
notas) manda `SCHOOL_RISK` uma vez por motivo: média parcial abaixo da média para aprovar ou faltas a 2 do limite.

### Concursos (`/api/contests`)

Questões, simulados, revisão, desempenho e plano. Respostas e o resto da pessoa só dela (**404**); a base de questões é
do app (só publicadas aqui). Contas em `ContestRules` (puro, `ContestRulesTest`).

| Método | Rota | Descrição |
|---|---|---|
| GET | `/options` | Facetas das publicadas: `disciplines`, `subjects` (por disciplina), `boards`, `years`, `exams`, `total`, `essays` |
| GET | `/summary` | Início: `today`, `dailyGoal`, `reviewsDue`, `plan`, `openAttemptId` |
| GET | `/questions?discipline&subject&difficulty&kind&origin&board&year&examId&q&mine&includeCancelled&sort&page&size` | Paginado, sem gabarito. `mine` `ALL\|NEW\|WRONG\|RIGHT` (pela última resposta); `sort` `exam` (padrão) \| `recent` \| `difficulty` \| `random` (fixo no dia por pessoa). Cada item traz `origin`, `exam` (banca, órgão, ano, cargo, links), `difficulty`, `correctRate` e `mine` (`lockedAttemptId` = simulado em andamento com a questão: gabarito fechado e `exam.answersUrl` nulo) |
| GET | `/questions/{id}?reveal=` | `{question, reveal, essays, quota, revealLocked}`; `reveal` só depois de responder ou com `reveal=true`, e nunca com a questão num simulado em andamento da pessoa (`revealLocked: true`) |
| POST | `/questions/{id}/answer` | `{answer}` A-E (ou C/E no certo/errado) → `{correct, reveal, reviewDue}` · `400` alternativa inexistente ou discursiva · `409` questão de simulado em andamento |
| POST | `/questions/{id}/essay` | `{text}` (30 a 8000) → `{essay, reveal, quota}`; correção pelo Gemini fora de transação · `409` outra rodando ou questão de simulado em andamento · `429` limite · `503` IA desligada |
| GET | `/models` | Modelos com os blocos e quantas questões a base tem para cada um |
| GET / POST | `/attempts` | Paginado / `{modelId}` ou `{name, blocks [{disciplines, count}], essays, durationMinutes, kind, difficulty, onlyNew, penalty}` → `201` com o detalhe e `warnings` (o que faltou na base) · `409` com 3 abertos |
| GET / DELETE | `/attempts/{id}` | Detalhe com `now` do servidor, itens (gabarito só depois do fim), `result` e `quota`; vencido + 2 min fecha sozinho |
| PUT | `/attempts/{id}/items/{itemId}` | `{answer?, marked?, essayText?}` (`answer` vazio limpa) · `409` terminado ou tempo esgotado |
| POST | `/attempts/{id}/finish` | Termina, corrige e grava as respostas (revisão e dificuldade) |
| POST | `/attempts/{id}/items/{itemId}/correct` | Corrige a discursiva do simulado terminado (mesmos limites) |
| GET | `/reviews` | `{due, upcoming, items}`: vencidas até hoje (1, 3, 7, 15 dias) |
| GET | `/stats?days=` | Acerto, hoje, sequência, por disciplina, assuntos fracos (3+ respostas), 12 semanas, discursivas |
| GET / PUT / DELETE | `/plan` | `204` sem plano / `{name, modelId?, examDate?, dailyGoal, disciplines [{name, weight}]}` |
| POST | `/plan/tasks` | Uma tarefa pessoal por disciplina (etiqueta "Concursos", domingo) · `409` já criou na semana |

Admin (`/api/admin/contests`, mesma proteção do admin): `GET /questions?status=PUBLISHED|DRAFT&...` (com gabarito),
`GET/POST/PUT/DELETE /questions[/{id}]`, `PUT /questions/{id}/status {status}`, `POST /import {files, dryRun}` (JSON do
TechConcursos + extras; prévia com `created/updated/skipped/exams/warnings`), `POST /generate {kind, discipline, subject?,
difficulty, board, count}` (rascunhos), `POST /classify {discipline?, limit}` (IA nas que estão com a dificuldade padrão),
`GET/PUT /settings {essayDayLimit, essayMonthLimit}`. Toda escrita grava auditoria (`CONTEST_*`). `ContestSeeder` grava
uma vez as discursivas de `resources/contests/` (`contest_settings.seed_version`).

### Entregas (`/api/deliveries`)

| Método | Rota | Descrição |
|---|---|---|
| GET | `?archived=` | Entregas da pessoa e as compartilhadas com os grupos dela (ativas ou do histórico), mais nova primeiro |
| GET | `/summary` | `{active, today (saíram para entrega ou previstas para hoje), problems, taxes}` (Início) |
| POST | `/` | `{trackingCode (6 a 40 letras/números/hífen), name, addressId?, groupId?}` → 201; registra no 17TRACK e já lê · mesmo código → 409 · 15 por dia · até 60 em andamento |
| GET / PUT / DELETE | `/{id}` | Detalhe (com `events`) · `{name, addressId, groupId}` (só o dono) · exclui |
| PUT | `/{id}/archive` | `{archived}` (só o dono) |
| POST | `/{id}/refresh` | Atualiza agora (quem vê; 429 se consultou há menos de 5 min; 503 sem `TRACK17_API_KEY`) |
| PUT / DELETE / GET | `/{id}/image` | Foto do item (multipart `file`, JPEG até 512 px) |
| GET / POST | `/addresses` | Endereços (padrão primeiro) · `{label, recipient?, cep, street, number?, complement?, district?, city, state, defaultAddress?}` · até 20 |
| PUT / DELETE | `/addresses/{id}` | Edita · exclui (as entregas ficam sem endereço; o padrão passa para o próximo) |
| GET | `/cep/{cep}` | `{cep, street, district, city, state}` pelo ViaCEP · 404 sem CEP · 30/min |

Resposta: `status`, `stage` (0 postado, 1 em trânsito, 2 saiu para entrega/retirada, 3 entregue; -1 sem informação),
`problem`, `taxPending`, `carrier {name, url}`, último evento, `origin`, previsão (`estimatedFrom/To`), `daysInTransit`,
`stalledDays`, `arrivesToday`, `address` (só o dono) ou `addressShort` (apelido e cidade), `group`, `owner`, `mine`,
`tracking` (chave configurada) e `syncError`. `DeliverySyncJob`: a cada 15 min lê as não entregues sem sincronizar há
50 min (lotes de 40, 400 por vez) e às 4h arquiva as entregues há 7 dias.

### Veículos (`/api/vehicles`)

Papel por `VehicleAccess`: dono (`OWNER`) ou compartilhado com a pessoa ou com um grupo dela (`VIEW` < `LOG` < `EDIT`, vale o
maior). Sem acesso → 404; papel menor → 403.

| Método | Rota | Descrição |
|---|---|---|
| GET | `/` | `{owned, shared}`: seus (com arquivados) e os ativos compartilhados com você (`owner`, `role`, `sharedVia`). Cartão: km de hoje estimado, ritmo, `next` (vencimento mais urgente), `alerts`, `fipeValue` |
| GET | `/summary` | `{vehicles, upcoming}` (até 5 vencimentos perto ou vencidos dos ativos; Início) |
| GET | `/templates?type=` | Tabela sugerida de manutenção do tipo (`{name, intervalKm, intervalMonths}`) |
| POST | `/` | `{type, name, brand?, model?, modelYear?, plate?, color?, fuel?, tankLiters?, odometer?, notes?, fipe?: {kind, brand, model, year}, template?}` → 201 (detalhe); `odometer` vira a 1ª leitura, `template` cria os itens, `fipe` busca o valor · até 20 |
| GET / PUT / DELETE | `/{id}` | Detalhe (`vehicle`, `fipe`, `items`, `revisions`, `documents`, `upcoming`) · edita (`EDIT`; `fipe` nulo tira) · exclui (dono; os lançamentos no financeiro ficam) |
| PUT | `/{id}/archive` | `{archived}` (dono; arquivado não recebe aviso) |
| PUT / DELETE / GET | `/{id}/image` | Foto (multipart `file`, 768 px) |
| POST | `/{id}/fipe/refresh` | Lê o valor da FIPE agora (`EDIT`; 1 a cada 10 min por veículo; 503 se a FIPE não responder) |
| GET | `/fipe/{kind}/brands[/{brand}/models[/{model}/years[/{year}]]]` | Listas da FIPE (`CARS`, `MOTORCYCLES`, `TRUCKS`; guardadas 1 dia) e o preço do ano · 60/min |
| GET / PUT / DELETE | `/{id}/shares`, `/{id}/share-options`, `/{id}/shares/users/{userId}`, `/{id}/shares/groups/{groupId}` | Compartilhar (só dono, `{role}` `VIEW`/`LOG`/`EDIT`; amigos e grupos do dono; até 30) |
| DELETE | `/{id}/shares/me` | Sair (quem recebeu direto) |
| GET / POST | `/{id}/readings` | Leituras (mais nova primeiro) · `{km, date}` (`LOG`; km fora de ordem ou data futura → 400) |
| DELETE | `/{id}/readings/{rid}` | Quem lançou ou `EDIT` (leitura de gasto muda pelo gasto) |
| GET | `/{id}/expenses?months=` | Gastos dos últimos 1 a 36 meses (padrão 12) com `pricePerLiter`, `user`, `mine`, `canDelete` e `finance` (só de quem lançou) |
| POST / PUT / DELETE | `/{id}/expenses[/{eid}]` | `{kind, date, amount, description?, odometer?, liters?, fuel?, fullTank?, station?, notes?, finance?: {categoryId, groupIds?}}` (`LOG`; editar só quem lançou; apagar quem lançou ou `EDIT`) · 200 lançamentos por dia |
| PUT / DELETE / GET | `/{id}/expenses/{eid}/image` | Comprovante (multipart `file`, 1600 px; só quem lançou muda) |
| GET | `/{id}/stats?months=` | `byMonth` (combustível, manutenção, documentos e taxas, outros), `consumption` (trechos entre tanques cheios), `total`, `kmDriven`, `costPerKm`, `avgKmPerLiter`, `lastKmPerLiter`, `avgFuelPrice`, `liters` |
| GET | `/{id}/logs` | Histórico do que foi feito (100), com o valor do gasto |
| POST / PUT / DELETE | `/{id}/items[/{iid}]` | Item `{name, intervalKm?, intervalMonths?, lastKm?, lastOn?, alert?}` (`EDIT`; até 40) |
| POST | `/{id}/items/{iid}/done` | `{date, km?, amount?, shop?, notes?, finance?}` (`LOG`): vira a última vez, histórico e, com valor, gasto de manutenção |
| POST / PUT / DELETE | `/{id}/revisions[/{rid}]` | `{name, dueKm?, dueOn?, notes?}` (`EDIT`; até 30) |
| POST | `/{id}/revisions/plan` | `{everyKm?, everyMonths?, since?, count}`: próximas revisões (as abaixo do km atual ficam de fora; meses de `since` ou, sem ela, de hoje) |
| POST / DELETE | `/{id}/revisions/{rid}/done` | Feita (`LOG`, como o item + `itemIds` trocados nela) · desfaz (`EDIT`) |
| POST / PUT / DELETE | `/{id}/documents[/{did}]` | `{kind, name, dueOn, amount?, notes?}` (`EDIT`; até 20) |
| POST | `/{id}/documents/{did}/renew` | `{nextDue, paidOn?, amount?, finance?}` (`LOG`): próximo vencimento e, com valor, o gasto do tipo |

Itens, revisões e documentos devolvem o detalhe inteiro com `due` (`stage` `OK`/`SOON`/`DUE`, `dueKm`, `dueOn`, `kmLeft`,
`daysLeft`, `expectedOn`), calculado em `VehicleMath`. `VehicleReminderJob`: às 9h avisa (`VEHICLE_REMINDER`) e às 5h relê
a FIPE dos veículos lidos há mais de 20 dias (até 200 por vez).

### Financeiro

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/finance/categories?type=&page=&size=&sort=` | Página de categorias, com `usageCount`. `sort`: `name` (padrão), `type`, `usage` |
| GET | `/api/finance/categories/all?type=INCOME\|EXPENSE` | Todas, sem paginação |
| POST | `/api/finance/categories` | `{name, type, color: "#rrggbb"}` · `409` se nome repetido no tipo |
| PUT | `/api/finance/categories/{id}` | Atualiza (tipo só muda se não houver lançamentos) |
| DELETE | `/api/finance/categories/{id}?replaceWith={id}` | Exclui; se em uso, `replaceWith` (mesmo tipo) é obrigatório e recebe os lançamentos (`409` sem ele). Não exclui a última do tipo |
| GET | `/api/finance/recurring?type=&bank=&bankKind=&page=&size=&sort=` | Página de fixos; `bank` = chave do banco (`NUBANK`, `OTHER:nome`, `NONE`). `sort`: `amount` (padrão, desc), `description`, `category`, `day`, `start` |
| GET | `/api/finance/recurring/all?type=` | Todos, sem paginação |
| POST | `/api/finance/recurring` | Cria fixo; `removeTransactionIds` (opcional) exclui na mesma transação os ocasionais que ele substitui ("tornar fixo") |
| PUT | `/api/finance/recurring/{id}` | Atualiza fixo |
| DELETE | `/api/finance/recurring/{id}` | Exclui fixo |
| PUT | `/api/finance/recurring/{id}/adjustments/{yyyy-MM}` | `{amount}` — valor real do fixo naquele mês (cria ou substitui; mês precisa estar na vigência) |
| DELETE | `/api/finance/recurring/{id}/adjustments/{yyyy-MM}` | Volta o mês ao valor cadastrado |
| GET | `/api/finance/transactions?month=&type=&bank=&bankKind=&page=&size=&sort=` | Página de ocasionais do mês (padrão: atual), com o filtro de banco dos fixos. `sort`: `date` (padrão, desc), `description`, `category`, `amount` |
| GET | `/api/finance/transactions/all?month=` ou `?from=&to=&type=&description=` | Todos do período, sem paginação; `description` compara sem maiúsculas/espaços nas pontas |
| GET | `/api/finance/transactions/descriptions` | Até 200 descrições dos últimos 12 meses, as mais usadas primeiro (padronização da importação) |
| POST / PUT / DELETE | `/api/finance/transactions[/{id}]` | CRUD de ocasionais |
| PUT | `/api/finance/transactions/{id}/month` | `{month, following?}` adianta/adia a parcela ("Loja (3/10)"); `following` move as seguintes da mesma compra com o mesmo deslocamento (sincronizadas nos grupos também) → `{moved}` · `400` antes do mês da compra ou `following` sem parcela no nome |
| POST | `/api/finance/transactions/batch` | `{items: [...]}` (1 a 500) — lote de ocasionais, tudo ou nada; erro indica a linha |
| GET | `/api/finance/transactions/search?q=&from=&to=&min=&max=&type=&categoryId=&bank=&bankKind=&page=&size=20&sort=` | Busca em todos os meses (texto sem acento e com erro de digitação; `from`/`to` pela data) → página + `income`/`expense` de tudo o que achou |
| PUT | `/api/finance/transactions/batch` | `{ids, categoryId?, month?}` (até 500) muda categoria e/ou mês, tudo ou nada → `{count}` · `400` categoria de outro tipo ou mês antes da data · `404` item de outra pessoa |
| POST | `/api/finance/transactions/batch/delete` | `{ids}` (até 500) exclui, tudo ou nada → `204` |
| GET | `/api/search?q=&modules=&kinds=&groupId=&from=&to=&min=&max=&type=&categoryId=&limit=5` | Busca geral: `groups` por tipo (`kind`, `module`, `items`, `more`) e `totals` dos lançamentos · precisa de 2 letras ou um filtro · `groupId` só para membros (`404`) |
| POST | `/api/finance/import` | `{transactions: [...], fixedAdjustments: [{recurringEntryId, month, amount}], fixedBanks: [{recurringEntryId, bank}], draftId?}` — importação de extrato/fatura, tudo ou nada; `fixedBanks` só preenche fixo sem banco; `draftId` fecha a revisão junto (`409` se já fechada) |
| GET | `/api/finance/import/assistant` | `{enabled, maxFiles, maxTotalBytes, maxPages, quota: {intervalHours, weekLimit, monthLimit, usedWeek, usedMonth, nextAt}}` |
| GET | `/api/finance/import/prompt` | `{prompt}` com as categorias, os fixos e os nomes da pessoa |
| POST | `/api/finance/import/analyze` | Multipart `files` → `202` com a revisão em `RUNNING`; a leitura segue em segundo plano. `400` arquivo fora dos limites, com senha ou de tipo não aceito · `404` sem `AI_API_KEY` · `409` já há revisão aberta · `429` limite de envios · `503` leituras demais ao mesmo tempo |
| GET | `/api/finance/import/draft` | Revisão aberta (`{id, origin, status, fileCount, itemCount, error, createdAt}`) ou `204` |
| GET | `/api/finance/import/draft/{id}/content` | `{result, rows}`: prévia gravada ou, na primeira abertura, a resposta da IA |
| POST | `/api/finance/import/draft` | `{rows, itemCount}` → `201`: revisão da importação com o agente da pessoa |
| PUT | `/api/finance/import/draft/{id}` | `{rows, itemCount}`: grava a prévia (`rows` é JSON do front, até 2 milhões de caracteres) |
| DELETE | `/api/finance/import/draft/{id}` | Descarta a revisão ou tira o aviso da leitura que falhou; `409` enquanto lê |
| GET | `/api/finance/banks/last` | `{bank}`: banco do item com banco criado por último (nulo se nenhum), para o formulário abrir com ele |
| GET | `/api/finance/wallet` | Carteira: `cards` (fatura aberta `current`, fechada a pagar `pending`, `limit`, `groups`), `accounts` (`today`, `endOfMonth`, `pendingInvoices`), `openTotal`, `toPay`, `today` |
| POST | `/api/finance/wallet/cards` | `{bank, nickname, lastDigits, color, closingDay, dueDay, creditLimit, budget, reminders, accountId, groupIds}` → `201` com o detalhe · `409` se o banco já tem cartão · até 20 |
| GET | `/api/finance/wallet/cards/{id}?month=` | Fatura (padrão: a aberta) com itens, `purchases`/`committed`/`credits`, `projection` e 6 faturas antes e depois |
| PUT / DELETE | `/api/finance/wallet/cards/{id}` | Edita / exclui o cartão (os lançamentos ficam) |
| PUT / DELETE | `/api/finance/wallet/cards/{id}/invoices/{yyyy-MM}/paid` | `{paidOn, amount, accountId}` (opcionais) marca paga, sem criar lançamento / desfaz |
| GET | `/api/finance/wallet/cards/{id}/recalculate?from=` | Lançamentos feitos à mão, não conferidos, numa fatura diferente da do ciclo (`month` e `expected`) |
| POST | `/api/finance/wallet/cards/{id}/recalculate` | `{from, ids}` move só os escolhidos para a fatura do ciclo → `{moved}` |
| POST / PUT / DELETE | `/api/finance/wallet/accounts[/{id}]` | Conta `{bank, nickname, balance, balanceOn}` (dia não pode ser futuro) · `409` se o banco já tem conta |
| PUT | `/api/finance/wallet/accounts/{id}/balance` | `{balance, balanceOn}`: novo saldo informado |
| POST | `/api/finance/wallet/purchases` | Lançamento rápido `{cardId \| accountId, description, amount, date, installments, categoryId?, groupIds?}` → `201 {created, firstMonth, categoryId}` |
| GET | `/api/prices?groupId=` | Itens com preço acompanhado: sem grupo, os pessoais e os dos grupos da pessoa; com grupo, os dele (membro) |
| POST | `/api/prices` | `{name, groupId?, planItemId?, settings?, links?, price?}` → `201` já consultado · até `PRICE_MAX_WATCHES` por pessoa · `409` item do planejamento já acompanhado |
| GET / PUT / DELETE | `/api/prices/{id}` | Detalhe (`offers`, `history`, `stats`, `links`, `manual`) / `{name, settings}` / excluir (criador ou admin do grupo) |
| POST | `/api/prices/{id}/refresh` | Consulta agora · `429` se consultou há menos de 15 min, 20/h por pessoa ou cota do dia |
| POST / DELETE | `/api/prices/{id}/links[/{linkId}]` | Link de loja `{url}` (até 5; já consulta) |
| POST / DELETE | `/api/prices/{id}/prices[/{pointId}]` | Preço anotado `{store, price, day?, url?}` (até 200) |
| POST / DELETE | `/api/deliveries/{id}/steps[/{stepId}]` | Passo à mão `{status, at?, text?, location?}` (`POST`, `IN_TRANSIT`, `OUT_FOR_DELIVERY`, `PICKUP`, `DELIVERED`); só o dono |
| PUT | `/api/deliveries/{id}/carrier` | `{carrier}` código do 17TRACK (`DeliveryCarrier`) ou nulo = automática; já consulta |
| GET | `/api/groups/{groupId}/finance/cards` | Cartões que os membros mostram no grupo: `owner`, `mine`, fatura aberta e `groupSpent` |
| PUT | `/api/finance/banks/assign` | `{transactionIds, recurringIds, bank}` — define o banco de até 500 itens de cada tipo, tudo ou nada; `bank` nulo tira; sincronizados acompanham · `404` se algum item não for do usuário |
| GET | `/api/finance/summary/banks?month=&months=6` | Uma linha por banco (`key`, `code`, `name`, `income`, `expense`, `invested`, `fixed`, `occasional`, `account`, `card`, `categories`, `history`), sem banco por último. Mesma rota no grupo: `/api/groups/{id}/finance/summary/banks` |
| GET | `/api/finance/summary?month=2026-09&bank=&bankKind=` | Comparativo do mês, opcionalmente só de um banco (fixos x ocasionais, % comprometido, `investedPercent`, categorias). `Totals` = `{income, expense, invested, balance}`: despesa em categoria "Investir"/"Investimento(s)" vai para `invested`, fica fora de `expense` e de `expensesByCategory` e desconta do `balance` |
| GET | `/api/finance/summary/categories/{categoryId}?month=` | Itens da categoria no mês: fixos + ocasionais agrupados pela descrição (`{description, fixed, count, total}`) |
| GET | `/api/finance/summary/history?until=2026-09&months=6` | Série mensal (1 a 24 meses), com `invested` por mês |

Exemplo de fixo:

```json
{
  "description": "Aluguel",
  "type": "EXPENSE",
  "categoryId": "5f0c…",
  "amount": 1800.00,
  "dayOfMonth": 10,
  "startMonth": "2026-01",
  "endMonth": null,
  "active": true,
  "notes": null
}
```

Um fixo entra no mês `M` quando `active` e `startMonth <= M <= endMonth` (fim nulo = sem fim), com o valor ajustado
do mês, se houver. A listagem de fixos traz `adjustments: [{month, amount}]`.

Ocasionais aceitam `originalDescription` (até 200, opcional): a descrição como veio no documento importado. Só é
gravada na criação (`POST` e importação); o `PUT` a ignora e ela volta sempre na resposta.

Erros seguem RFC 9457 (`application/problem+json`), com `errors: {campo: mensagem}` em falhas de validação.

## Estrutura

```
src/main/java/com/lifepedia/api/
├── config/        SecurityConfig (JWT, cookie, CORS, BCrypt), SecurityFilters (CSRF, rate limit), WebConfig, JsonConfig (JSON de entrada estrito)
│                  (interceptors), propriedades
├── shared/        BaseEntity, exceções, handler global, CurrentUser, RateLimiter, Paging/PageResponse,
│                  image/ (validação e gravação de imagens), net/SafeHttpClient (busca de URL do usuário, anti-SSRF)
├── auth/          cadastro, login/logout, sessões no banco (UserSession, limpeza diária), cookie (SessionCookies),
│                  emissão de token, login/vínculo com Google (GoogleTokenVerifier), bloqueio por tentativas,
│                  confirmação de identidade
├── account/       exportar (JSON + XlsxWriter), importar (MERGE/REPLACE) e excluir a conta
├── user/          entidade User (@username), /api/users/me (ver/editar perfil, foto em UserImageStore, aceite dos termos:
│                 LegalTerms), UserRegisteredEvent
├── admin/         painel: AdminAccess (regra de acesso), AdminBootstrap (ADMIN_EMAIL), usuários (AdminUserService),
│                  números (AdminStats, SQL só de contagem), status (AdminStatusService), avisos (Announcement),
│                  notificação em massa, auditoria (AuditEntry/AuditService)
├── notification/  notificações (tipo com módulo/trava + dados JSON), contador de não lidas, preferências
│                 (NotificationSettings, NotificationPolicy, NotificationTimes: silêncio e horário do resumo);
│                 digest/ (resumos do dia e da semana: DigestDueQueries, DigestSource, SectionSource, HeldNotificationsSource,
│                 DigestAudience, DailyDigestService, WeeklyDigestService, WeekRecapQueries, DigestViewService/Controller,
│                 DailyDigestJob; as fontes das partes ficam nos pacotes dos módulos); push/ (Web Push:
│                 inscrições, PushCrypto aes128gcm + VAPID, PushTexts, envio pelo PushGateway)
├── group/         grupos, membros, convites, link de convite, imagens (GroupImageStore), GroupAccess,
│                  GroupMemberRemovedEvent, GroupDeletedEvent, atividade (GroupActivityInterceptor), atalhos/fixar
├── friend/        pedidos de amizade, amigos, perfil do amigo
├── price/         preços: itens (PriceWatchService: lista, grupo, links, preços anotados), consulta (PriceCheckService:
│                  Buscapé, lojas, histórico, avisos, valor do plano), BuscapeProduct e PriceBook puros, PriceJob (8h30)
├── search/        busca geral: SearchService/Controller, SearchKind, SearchSql (consulta, filtros, relevância), SearchText
│                  (sem acento, trecho); cada módulo tem o seu SearchProvider (TransactionSearch, NoteSearch...)
├── architecture/  projetos com maquete 3D: acesso por papel (ArchitectureAccess), versões e espaço (ArchitectureService),
│                  arquivos (ArchitectureFiles: GLB conferido, capa, anexos), compartilhamento e link público
│                  (ArchShareService, PublicModelController), comentários/vistas/anexos (ArchCollabService), variantes/cômodos/luzes (ArchSceneService), limpeza
├── integration/   contas externas: SecretBox (tokens cifrados), IntegrationService (conectar, Google OAuth, agenda),
│                  IntegrationSyncService + job (sincronização, histórico, avisos), AccountSyncer (agenda, Duolingo, Dev),
│                  IntegrationLinks (fachada), clientes code/ (GitLab, GitHub, Pipelines), google/, duolingo/
├── dev/           projetos de trabalho, repositórios e regras de raia (DevService), retrato e raias (DevSyncService),
│                  issue e tarefa (DevTaskListener), resumo do daily (DevDailyService + DevDailyPrompt)
├── delivery/      entregas (DeliveryService: lista, grupo, foto, endereços, CEP), rastreio (Track17Client, TrackSnapshot
│                  puro, DeliverySyncService + job: registro, leitura em lotes, avisos, arquivo), CepClient (ViaCEP),
│                  TrackingQuota (cota do 17TRACK para o admin)
├── vehicle/       veículos (VehicleService: cadastro, lista, FIPE, foto), papéis (VehicleAccess), compartilhamento
│                  (VehicleShareService), km e gastos com o financeiro (VehicleLogService + ExpenseLinks), manutenção,
│                  revisões e documentos (VehicleCareService), contas puras (VehicleMath), tabela sugerida
│                  (VehicleTemplates), FipeClient, VehicleReminderJob (avisos e FIPE)
├── chat/          chat do grupo: mensagens (cursor), leitura/não lidas, stream SSE (ChatStreams, em memória)
├── achievement/   conquistas (Achievement: níveis; AchievementService: contagens + níveis gravados; AchievementProgress)
├── retrospective/ retrospectiva do ano (RetrospectiveService: blocos por módulo visível; RetrospectiveQueries: SQL agregado)
├── task/         tarefas: regra de repetição (Recurrence, pura), ocorrências, agenda (e choque de horário),
│                 horas visíveis e sono da agenda (AgendaPreference), listas/etiquetas, grupo (responsáveis, Completion)
│                 (responsável, rodízio, comentários, avisos, aviso diário de atrasadas), hábitos (HabitStats),
│                 lembretes (TaskReminderJob), export/import (TaskTransferService), TaskLinks (leitura para frequência e notas)
├── attendance/    frequência: compromissos (Commitment), marcações por dia (CommitmentMark), contagem e agenda,
│                  CommitmentLinks (leitura para as notas e a escola)
├── school/        escola: vínculos (SchoolEnrollment), matérias (SchoolCourse), avaliações (SchoolAssessment →
│                  tarefa), contas (SchoolMath, puro), importação (SchoolService.importCourses, IA em SchoolAiService +
│                  SchoolImportPrompt), aviso de risco (SchoolRiskJob), busca (SchoolSearch)
├── contest/       concursos: questões (ContestQuestion, ContestExam), importação (ContestImporter), IA (ContestAiService +
│                  ContestPrompts: gerar, classificar, corrigir), simulados (ContestAttemptService), regras (ContestRules,
│                  puro), revisão e dificuldade (ContestProgress), limites (ContestSettings, ContestEssayService), seed
├── financing/     financiamentos: cálculo (FinancingMath, puro), gastos padrão (FinancingCosts), simulador
│                  (FinancingSimulator), taxas e índices do Banco Central (BcbClient, FinancingRateService/Job),
│                  contratos com partes, extras e gastos (FinancingService), avisos (FinancingReminderJob), simulações salvas
├── note/          notas pessoais e de grupo (NoteOwner), pastas/etiquetas, fotos (NoteImageStore), atividade,
│                  lixeira (NoteTrashJob)
├── planning/      planejamento do grupo: itens, cenários, base, simulação (PlanningSimulator), prévia de link,
│                  preço de referência (PriceReferenceService + ProductMatcher)
└── finance/
    ├── EntryType, YearMonthConverter, Installments (parcela no nome: adiantar/adiar)
    ├── category/      categorias do usuário, padrões (DefaultCategories), exclusão com migração, InvestmentCategories
    ├── recurring/     lançamentos fixos e ajustes mensais (valor real); ScheduledFixed (fixo mantido por outro módulo)
    ├── importing/     importação de extrato/fatura (ocasionais + ajustes)
    ├── transaction/   lançamentos ocasionais
    ├── summary/       comparativo e histórico
    ├── simulation/    simulador do saldo e investimento (FinanceSimulator, puro), simulações salvas
    ├── wallet/        carteira: cartões (CardCycle, CardBook puros), contas, faturas pagas, lançamento rápido,
    │                  recálculo, CardMonths (fatura de um lançamento), cartões no grupo, WalletReminderJob
    └── group/         itens em grupos (sincronizados/cópias), sync com o pessoal, métricas do grupo
src/main/resources/
├── application.yml, application-dev.yml
└── db/migration/   V1 users · V2 finance · V3 categorias do usuário · V4 ajustes mensais de fixos · V5 mês do lançamento
                    · V6 descrição original · V7 username · V8 grupos · V9 itens de grupo · V10 notificações
                    · V11 planejamento · V12 preço de referência do item · V13 criador do grupo anulável
                    · V14 tarefas · V15 tarefas de grupo (responsável, rodízio, comentários)
                    · V16 lembrete e fixo do financeiro nas tarefas · V17 foto de perfil
                    · V18 atividade/fixar grupo e amizades · V19 níveis de conquista
                    · V20 sessões, Google e observações de 10 mil · V21 chat do grupo
                    · V22 vários responsáveis, "cada um conclui", horas da agenda
                    · V23 push · V24 aceite dos termos · V25 sono por dia na agenda
                    · V26 frequência · V27 lembrete até 30 dias · V28 notas
                    · V29 financiamentos (taxas, índices, simulações, contratos, partes, extras, gastos)
                    · V30 banco nos ocasionais, fixos, itens de grupo e financiamentos
```
