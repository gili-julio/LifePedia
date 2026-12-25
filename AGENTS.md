# AGENTS.md — LifePedia (visão geral)

Guia para agentes de código (Claude, Codex, Copilot etc.) e pessoas novas no projeto.
Leia este arquivo e depois o `AGENTS.md` do projeto em que for trabalhar.

## O que é

Plataforma pessoal que centraliza dados da vida (finanças, metas, saúde...) em **módulos**.
Visão de produto e roadmap: [`README.md`](README.md).

## Mapa

```
LifePedia/                 ← monorepo (único repo git)
├── README.md / AGENTS.md  ← visão geral e este guia
├── docker-compose.yml     ← stack completo: db + api + web (local)
├── docker-compose.prod.yml ← produção no Coolify: sem portas, limites de memória
├── .github/workflows/     ← CI: api.yml, web.yml (cada um só quando a pasta muda), secrets.yml (gitleaks)
├── .env / .env.example    ← segredos locais (.env nunca vai para git)
├── lifepedia-api/         ← Spring Boot 4 + Java 21 + PostgreSQL
├── lifepedia-web/         ← React 19 + TS + Vite + Tailwind v4 + shadcn/ui
└── lifepedia-mobile/      ← ainda vazio (stack a definir); no celular hoje vale o PWA do web
```

## ⚠️ Documentação sempre atualizada (obrigatório)

**Toda alteração de código só está pronta quando a documentação reflete a mudança.** Na mesma tarefa, revise e
atualize o que for afetado:

- `README.md` da raiz — módulos/funcionalidades, como rodar, portas, variáveis de ambiente.
- `AGENTS.md` da raiz — regras, contratos API ↔ Web, checklists.
- `README.md` e `AGENTS.md` de cada projeto tocado — endpoints, telas, estrutura de pastas, convenções, comandos.
- `.env.example` — toda variável de ambiente nova ou removida.
- `lifepedia-web/src/features/home/changelog.ts` — toda mudança que o usuário percebe ganha uma entrada no topo
  (data, título-resumo, áreas afetadas e pontos curtos **sem termos técnicos**: o que a pessoa vê ou passa a poder
  fazer). Aparece em *Mudanças recentes no sistema* no Início.

Se nada precisou mudar na documentação, confirme isso explicitamente ao final da tarefa.

## Regras gerais

- **Idioma**: código (classes, variáveis, endpoints, colunas) em **inglês**; textos de UI, mensagens de erro
  para o usuário, comentários e documentação em **português (pt-BR)**.
- **Módulos isolados**: cada módulo tem seu pacote na API (`com.lifepedia.api.<modulo>`) e sua pasta no
  front (`src/features/<modulo>`). Não importe coisas internas de outro módulo; o que for compartilhado vai para
  `shared/` (API) ou `src/lib` / `src/components` (web).
- **Todo dado pertence a um usuário.** Toda tabela de módulo tem `user_id`, e toda consulta filtra pelo usuário
  do JWT. Buscar por id sempre como `findByIdAndUserId` → responde **404** (nunca 403) para dado de outro usuário.
  Exceção: **dados de grupo** (compartilhados) — acesso sempre por `GroupAccess.requireMember/requireAdmin`
  (não membro → 404; membro sem permissão → 403) e o item guarda `user_id` de quem levou.
- **Dinheiro**: `NUMERIC(14,2)` no banco, `BigDecimal` na API, `number` no front (só para exibição/entrada).
  Valores são sempre positivos; o `type` (`INCOME`/`EXPENSE`) define o sinal.
- **Meses** trafegam como `yyyy-MM` (ex.: `2026-09`), datas como `yyyy-MM-dd`.
- **Segredos** só por variável de ambiente (`.env` na raiz para o docker compose). Nunca commite `.env`.
- **Não faça commit/push** sem o usuário pedir.
- **Comentários: só o essencial, curtos.**
  - Javadoc/JSDoc de **uma linha** em classe/função/tipo quando o nome não basta; `@param` só se agregar.
  - Comentário de linha só para o que não é óbvio no código (um "porquê"), em poucas palavras.
  - Nada de comentário que repete o código, blocos longos, listas ou histórico de mudanças.
  - Explicação longa vai para `README.md`/`AGENTS.md`, não para o código.
  - Exceções: migrations já aplicadas (não editar) e `components/ui/*` (gerado pelo shadcn).

## Segurança (dados sensíveis — regras obrigatórias)

- **Senha**: só `PasswordEncoder` (BCrypt 12). Nunca logar, devolver ou persistir senha/token em texto puro. Trocar senha
  confere a atual (conta sem senha: login recente no Google com a conta vinculada) e encerra as outras sessões. Sem
  "esqueci a senha" por e-mail (o app não envia e-mail): quem tem Google vinculado entra por ele e cria outra senha no perfil.
- **Login**: senha errada atrasa só o par e-mail + IP (IPv6 pelo /64): 5 livres, depois espera de 15 s dobrando até 15 min;
  por e-mail só um teto alto (50 em 15 min, todos os IPs), para erro de outra pessoa nunca travar o dono. Cadastro responde
  409 para e-mail já usado (enumeração aceita como risco: o login não revela, e há limite por IP).
- **E-mail comprovado**: o app não confirma e-mail; só o Google (`email_verified`) comprova. `ADMIN_EMAIL` vira admin só no
  login/vínculo com Google de e-mail confirmado (cadastro por senha com ele nasce comum). Google só cria conta ou vincula a
  de mesmo e-mail com `email_verified`; ao vincular uma conta que tinha senha, a senha é apagada e as outras sessões saem
  (`passwordRemoved` na resposta; o front avisa). E-mail comprovado fica em `users.email_verified_at`. Conta com e-mail
  nunca comprovado e ligada a outro Google: o dono comprovado do e-mail assume (troca o Google, apaga a senha, encerra as
  sessões, `googleReplaced`); com o e-mail já comprovado, outro Google recebe 409. Vincular pelo perfil um Google de outro
  e-mail continua livre (quem faz isso de propósito não perde nada; quem fez para tomar o e-mail perde no 1º login do dono).
- **Sessões e tempo real**: logout fecha os streams SSE daquela sessão (`sid` no stream), "sair dos outros aparelhos" e
  troca de senha fecham os outros, bloqueio/`revokeAll` fecha todos, token vencido fecha no próximo ping.
- **IA**: chave só no ambiente, só na API (`shared/ai/GeminiClient`, cabeçalho, nunca na URL). Prompt montado na API, nunca
  vindo do cliente. Documento e resposta nunca vão para log nem disco; só a lista lida fica no rascunho do dono (na Escola,
  nem isso: o lido volta para a prévia e só grava o que a pessoa importar).
- **Concursos** (`contest/`): respostas, revisão, simulados, discursivas e plano só do dono (404). Base de questões do app:
  escrever só em `/api/admin/contests` (admin), rascunho nunca aparece para os outros. Texto da discursiva vai ao Gemini só
  quando a pessoa pede, entre marcadores aleatórios (`PromptData`) e tratado como dado no prompt; limite por pessoa (admin
  sem) + `AI_DAILY_LIMIT`. Questão de um simulado em andamento da pessoa não mostra gabarito (`revealLocked`; responder ou
  corrigir fora do simulado dá 409) até terminar; a lista também avisa (`mine.lockedAttemptId`) e o link do gabarito
  oficial some.
- **Limites de IA**: `AI_DAILY_LIMIT` é um só, somando todos os recursos (`shared/ai/AiQuota`), e os diários (global e por
  pessoa) contam no banco (`ai_usage`), então não zeram no deploy. Texto de fora (da pessoa, de outro serviço) sempre por
  `PromptData` (marcador com sufixo aleatório por chamada e marcador parecido neutralizado).
- **Escola** (`school/`): tudo só do dono (404); compromisso validado como dele (`CommitmentLinks.personal`) e grupo como
  membro (`GroupAccess.requireMember`). No grupo nunca vão notas. PDF do SIGAA, texto das notas e da tela inicial só no navegador.
- **Token**: nunca guardar em `localStorage`/`sessionStorage` nem expor ao JavaScript. No navegador a sessão é o
  cookie HttpOnly `lifepedia_session`. O JWT só leva o id do usuário (`sub`) — nada de dados pessoais.
- **CSRF**: toda requisição que altera dados sem `Authorization` precisa de `X-Requested-With` (o `lib/api.ts` já envia).
- **Novas rotas públicas** (`permitAll`) exigem justificativa; o padrão é autenticado.
- **Novos dados**: sempre com `user_id` e filtro por usuário; referências a outras entidades do usuário (ex.:
  `categoryId`) precisam ser validadas como dele (`CategoryService.requireUsable`).
- **URL vinda do usuário**: a API só acessa por `shared/net/SafeHttpClient` (anti-SSRF: IP público, portas 80/443,
  tamanho e tempo limitados) e com limite por usuário. Imagem de fora é baixada e regravada pela API; o front nunca
  carrega recurso externo. Link exibido: só `http(s)`, com `rel="noopener noreferrer"`.
- **Infra**: portas só em `127.0.0.1`; containers sem root; segredos só no `.env`; nada de valor padrão para segredo. HSTS
  no nginx (1 ano, sem `includeSubDomains`; em HTTP o navegador ignora). A API só aceita `X-Forwarded-For` de proxy nas redes
  privadas do Docker (`TRUSTED_PROXIES`; no dev o gateway do Docker também conta, então dá para forjar o IP só da própria
  máquina). HSTS só no nginx (o do Spring Security está desligado). Vite de desenvolvimento só em `127.0.0.1` (`npm run dev
  -- --host` para o celular).
  Limite por IP sempre com `ClientIps.key` (IPv6 pelo /64).
  Mudou serviço, variável ou volume no `docker-compose.yml`? Repita no `docker-compose.prod.yml` (produção, sem
  portas publicadas, variáveis no painel do Coolify) e atualize a seção **Deploy** do `README.md`.
- **Front**: respeitar a CSP (sem scripts inline, sem CDN/recursos externos, sem `dangerouslySetInnerHTML`). Única
  exceção: o script/iframe do botão do Google (`accounts.google.com/gsi`, liberado no `nginx.conf` e carregado só por
  `features/auth/GoogleButton.tsx`). `'wasm-unsafe-eval'` (WebAssembly, não `eval`) e `connect-src blob:` existem só
  para comprimir/abrir maquetes 3D (`features/architecture`).
- **Veículos** (`vehicle/`): acesso só por `VehicleAccess.require(veículo, pessoa, papel mínimo)` (sem acesso 404, papel
  menor 403). À FIPE vão só códigos validados (`FipeClient`, `SafeHttpClient`, fora de transação); token opcional
  `FIPE_TOKEN` só no ambiente (cabeçalho). Gasto de outra pessoa nunca mexe no financeiro dela.
- **Preços** (`price/`): item pessoal só do dono, do grupo só para membros (404); excluir só criador ou admin (403). Rede
  só pelo `SafeHttpClient` e fora de transação (`PriceCheckService`); ao Buscapé vai só o nome. Botão do navegador só abre o
  app com nome, preço e link para a pessoa confirmar.
- **Busca** (`search/` + um `SearchProvider` por módulo): cada fonte filtra por quem vê (dono, grupos em que é membro,
  compartilhados) e pula módulos escondidos; busca num grupo exige membro (404). Texto sempre como parâmetro (`SearchSql`),
  `LIKE` escapado (`SearchText.like`). Amigos só por nome e @username. Recentes só no aparelho, apagados ao sair.
- **Carteira** (`finance/wallet`): cartão, conta e fatura só do dono (404); só os 4 últimos números do cartão. O aviso de
  compra colado é lido só no navegador. No grupo, só os cartões que o dono marcou e só para membros (404).
- **Entregas** (`delivery/`): ao 17TRACK vai só o código de rastreio e ao ViaCEP só o CEP, sempre pelo
  `SafeHttpClient` (`Track17Client`, `CepClient`) e fora de transação; chave `TRACK17_API_KEY` só no ambiente (cabeçalho
  `17token`). Nome, foto e endereço nunca saem do servidor. Link da transportadora só `http(s)`.
- **Contas externas** (`integration/`): token só cifrado (`SecretBox`, AES-256-GCM, `INTEGRATIONS_KEY` no ambiente); nunca
  volta na resposta, nem em log, nem no arquivo da conta. Toda chamada a GitLab/GitHub/Google/Duolingo pelo
  `SafeHttpClient.exchange` (o GitLab da empresa é URL do usuário: só https na 443 e IP público). OAuth do Google com
  `state` cifrado ligado ao usuário (10 min, uso único em `OneTimeUse`) e ao navegador (cookie curto `lifepedia_google_state`
  com o `nonce`, HttpOnly, `SameSite=Lax`, só em `/api/integrations/google`, apagado na volta) e só `calendar.readonly`; o `GET
  /google/callback` é público (volta de outro site não traz o cookie `SameSite=Strict`), a pessoa sai do `state` + cookie. Escrever no serviço (etiqueta, fechar issue) só
  pelas regras que a pessoa ligou no repositório.
- **Retrospectiva** (`retrospective/`): só os números da própria pessoa (todas as consultas com o `user_id` do JWT, SQL com
  parâmetros), módulos escondidos ficam fora; a imagem é desenhada no navegador e, por padrão, sem valores em reais nem nomes
  (categoria, curso: legenda `anonymous` do bloco).
- **Rotas públicas** de dados: só `GET /api/public/architecture/**` (link da maquete: token aleatório de 256 bits,
  validade, limite por IP; nunca devolve e-mail, comentários nem anexos; leva vistas, variantes, cômodos e luzes).
- **Push** (`notification/push`): só para hosts de `lifepedia.push.allowed-hosts` (`https`, 443, sem redirect);
  payload sempre cifrado (`PushCrypto`); aparelho só recebe com sessão de login válida (`session_id`); sincronização
  automática (`auto`) nunca cria nem toma o aparelho de outra pessoa.
- **Notificações** (`notification/`): preferências só da própria pessoa (rota sem id, usuário do JWT); entrada com horário
  `HH:mm`, fuso IANA conhecido e tipos/modos de enum (chave desconhecida 400; tipo travado só `IMMEDIATE`); nada de JSON livre
  gravado. Resumo só do dono (404), idempotente pela marca no banco, em lote, e nunca para conta bloqueada.
- **PWA** (`lifepedia-web/public/sw.js`): o service worker só guarda a página offline. Nunca coloque em cache
  resposta de `/api` nem telas (dados sensíveis ficariam no aparelho depois de sair).
- **Admin**: rota nova de administração sempre sob `/api/admin/` (já protegida por `AdminAccess`) e com `admin(jwt)` no
  controller. Nunca devolva conteúdo do usuário (valores, textos) no painel: só cadastro e contagens.
- Mudou algo de segurança? Atualize a seção **Segurança** do `README.md` da raiz e o `SecurityIntegrationTest`.

## Contrato API ↔ Web

- Base: `/api`. O front sempre chama caminhos relativos; o Vite (dev) e o nginx (container) fazem o proxy.
- **Termos/Política**: `user/LegalTerms.VERSION` (API) ↔ `features/legal/legal.ts` `LEGAL_VERSION` (web), mesma data.
  Cadastro exige `acceptTerms: true`; `UserResponse.termsAccepted` = aceitou a versão vigente; `PUT /api/users/me/terms
  {version}` registra (versão diferente da vigente → 400). Texto mudou de forma relevante? Nova data nos dois lados
  (todos aceitam de novo). Novo dado pessoal, serviço externo ou compartilhamento ⇒ atualizar a política na mesma tarefa.
- Auth: `POST /api/auth/register` | `login` (`remember` opcional) | `google` (`{credential, remember}`) | `logout`;
  `GET /api/auth/config` (público: `googleClientId` ou nulo). Cada login cria uma linha em `user_sessions` e o JWT leva
  `sid`; o token só vale com a sessão viva (logout apaga). Sem `remember`: cookie sem `Max-Age` e `JWT_EXPIRATION` (8h);
  com: cookie e sessão de 30 dias. Conta Google: `PUT/DELETE /api/users/me/google`; `UserResponse` traz `googleLinked`
  e `hasPassword` (false = conta sem senha: entra só pelo Google; criada por ele fica sem @username até completar o perfil).
  `PUT /api/users/me/password {currentPassword?, newPassword, googleCredential?}` (troca ou cria; encerra as outras sessões),
  `GET /api/users/me/sessions` (`{others}`) e `DELETE /api/users/me/sessions` (sai dos outros aparelhos, 204). Login com
  Google que vinculou conta com senha devolve `passwordRemoved: true` (e `googleReplaced: true` quando o dono comprovado do
  e-mail tirou outro Google). Espera do login: 429 com `Retry-After` e `retryAfter` (segundos) no ProblemDetail.
  - Navegador: resposta `{ expiresAt, user }` + cookie HttpOnly `lifepedia_session` (enviado sozinho pelo navegador).
  - Outros clientes (mobile): cabeçalho `X-Auth-Mode: token` → resposta inclui `token`; depois `Authorization: Bearer <token>`.
- Erros: RFC 9457 (`ProblemDetail`). O front mostra `detail`; erros de validação vêm em `errors: { campo: mensagem }`.
  Parâmetro de rota ou de consulta com tipo errado (ex.: id que não é UUID) → 400 "Parâmetro inválido na requisição.", sem
  repetir o valor enviado. Erros saem sem `instance` (`shared/ProblemInstanceAdvice`).
- **JSON de entrada estrito** (`config/JsonConfig`): o front manda cada campo no tipo do DTO. Booleano é `true`/`false`
  (nunca `1` ou `"true"`), inteiro sem casa decimal, número como número (nunca `"12.5"`), texto como texto, enum pelo nome e
  campo opcional numérico/booleano/enum vazio como `null` (nunca `""`); chave repetida é recusada. Fora disso → 400 "Dados
  inválidos na requisição." (enum: "Opção desconhecida na requisição."). Campo desconhecido é ignorado (compatibilidade) e
  `""` em data/mês ainda vira nulo. `Content-Type` errado → 415 "Formato do corpo não suportado."; rota inexistente → 404 "Endereço não encontrado.", método
  errado → 405 "Operação não permitida neste endereço.", 406 "Formato de resposta não disponível." (tudo em pt-BR).
- **Categorias** são dados do usuário (tabela `categories`), referenciadas por `categoryId` nos lançamentos.
  As 19 padrão ficam em `DefaultCategories.java` (novos usuários) e na migration `V3` (usuários antigos).
- Espelhados manualmente — **mudou em um lado, mude no outro**:
  - `EntryType` (`INCOME`/`EXPENSE`) ↔ `lifepedia-web/src/features/finance/types.ts`
  - `NotificationType` ↔ `features/notifications/types.ts` + texto em `notification-content.tsx` + nome em
    `preferences.ts` (`TYPE_LABEL`); `NotificationMode`, `NotificationType.Lock` e DTOs de `NotificationSettingsDtos` e
    `DigestDtos.DigestResponse`, `DigestItem` (e `Kind`), `DigestSection`, `WeekRecap` ↔ `features/notifications/types.ts`;
    partes e texto do resumo (`PushTexts.PART_LABELS`) ↔ `features/notifications/digest.ts` (`SECTIONS`, `partTexts`)
  - `GroupMember.Role` (`ADMIN`/`MEMBER`) ↔ `features/groups/types.ts`; `ShareMode` (`SYNC`/`COPY`) ↔ `features/finance/group/types.ts`
  - `PlanItem.Kind` (`PURCHASE`/`INVESTMENT`) e meses da média (0, 3, 6, 12) ↔ `features/planning/types.ts`
  - Regra do @username (`user/Usernames.java`) ↔ `features/auth/username.ts`
  - Módulos que dá para esconder (`user/AppModule`) ↔ `features/auth/types.ts` (`AppModule`) + textos em
    `features/auth/preferences.ts` (`MODULES`) + `module` dos itens em `components/layout/nav-items.ts`
  - Cartões do Início (`user/HomeCard`, ordem padrão e `module()`; `HomeLayout.complete`) ↔ `features/home/layout.ts`
    (`HOME_CARDS`, `completeOrder`) + `CARDS` em `features/home/pages/HomePage.tsx`
  - Parcela no nome ("Loja (3/10)": `finance/Installments.java`) ↔ `features/finance/installments.ts`
  - Nomes de categoria de investimento (`finance/category/InvestmentCategories.java`) ↔ textos que citam "Investir"/"Investimento" no front
  - Versão dos termos (`user/LegalTerms.VERSION`) ↔ `features/legal/legal.ts` (`LEGAL_VERSION`)
  - Versão do arquivo da conta (`account/AccountDtos.FORMAT`) ↔ `features/account/types.ts` (`ACCOUNT_FORMAT`)
  - Tarefas: `Priority`, `Recurrence.Unit/MonthMode`, `TaskOccurrence.Status`, `TaskDtos.Sort/Scope` ↔ `features/tasks/types.ts`
  - Frequência: `AttendanceDtos.DayStatus`, `CommitmentMark.Mark` ↔ `features/attendance/types.ts`
  - Notas: `NoteDtos.Status`, `NoteActivity.Action` ↔ `features/notes/types.ts`
  - Bancos: `finance/bank/Bank` (códigos e nomes), `BankKind` ↔ `src/lib/banks.ts` (+ logo em `src/assets/banks/<code>.svg`)
  - Importação: `ImportDraft.Origin/Status` ↔ `features/finance/types.ts` (`ImportDraft`); `ImportPrompt.FORMAT` ↔ `import/format.ts`
  - Financiamentos: `FinancingKind` (e prazos padrão/máximo), `ItemCondition`, `CorrectionIndex`,
    `FinancingMath.AmortizationSystem/ExtraMode`, `FinancingDtos.Scenario/CostWhen`, `FinancingCost.Frequency` ↔
    `features/financing/types.ts` (+ `MONTHS_LIMIT` em `labels.ts`)
  - Administração: `AdminDtos` (`UserFilter`, `Audience`), `AuditEntry.Action`, `Announcement.Level`, `AiUsage.Outcome`,
    chaves de `AdminStats` (`MODULES`, `USER_COUNTS`) ↔ `features/admin/types.ts` + textos em `features/admin/labels.ts`
  - Arquitetura: `ArchRole` (`VIEW`/`COMMENT`/`EDIT`/`OWNER`), `ArchAttachment.Kind` (`IMAGE`/`PDF`) e DTOs de
    `ArchitectureDtos` ↔ `features/architecture/types.ts` (+ textos em `labels.ts`)
  - Conquistas: `achievement.Achievement` (códigos) ↔ `features/friends/types.ts` + texto/ícone em `features/friends/achievements.ts`
  - Integrações: `IntegrationProvider`, `IntegrationAccount.Status`, `IntegrationSync.Outcome` e DTOs de `IntegrationDtos` ↔
    `features/integrations/types.ts` (+ textos em `providers.ts`)
  - Dev: `DevDtos.LinkKind`, `DevItem.Kind`, status de `integration/code/Pipelines` e DTOs de `DevDtos` (`Lane`, `ReportStatus`,
    `ReportResponse`) ↔ `features/dev/types.ts` (+ textos em `labels.ts`; tom do selo da raia em `laneTone`)
  - Simulador do financeiro: `SimulatorDtos` (`Yield`, `Input`, `Result`...) ↔ `features/finance/simulator/types.ts` (+ textos em `form.ts`)
  - Entregas: `DeliveryStatus` (e o `stage` de cada um), DTOs de `DeliveryDtos` ↔ `features/deliveries/types.ts` (+ textos e
    etapas em `labels.ts`); `status` da notificação `DELIVERY_UPDATE` ↔ `deliveryText` em `notification-content.tsx`
  - Limites do admin: chaves de `AdminDtos.ServiceLimit` ↔ `features/admin/types.ts` (`LimitKey`) + `LIMIT_LABEL`
  - Veículos: `VehicleType` (e a tabela FIPE de cada um), `FipeKind`, `VehicleFuel`, `VehicleRole`, `ExpenseKind` (e o
    `group` dos gráficos), `DocumentKind`, `VehicleMath.Stage` e DTOs de `VehicleDtos` ↔ `features/vehicles/types.ts` (+ textos
    em `labels.ts`, `FIPE_KIND` e `GROUPS`); `kind`/`stage` da notificação `VEHICLE_REMINDER` ↔ `vehicleText` em
    `notification-content.tsx`
  - Carteira: `finance/wallet/CardCycle` (fechamento, vencimento e fatura de uma data) ↔ `features/finance/wallet/cycle.ts`;
    `InvoiceStatus` e DTOs de `WalletDtos` ↔ `features/finance/wallet/types.ts` (+ textos em `labels.ts`); `kind` da
    notificação `CARD_REMINDER` ↔ `cardText` em `notification-content.tsx`
  - Busca: `SearchKind` (e o módulo de cada um) e DTOs de `SearchDtos`/`SearchHit` ↔ `features/search/types.ts` (+ textos e
    ícones em `kinds.ts`); `search_norm` (V41) ↔ `SearchText.normalize` ↔ `lib/search-text.ts` (`normalizeText`)
  - Entregas (passos à mão): `DeliveryCarrier` (código do 17TRACK) ↔ `CARRIERS` em `features/deliveries/labels.ts`;
    `DeliveryTimeline.MANUAL` ↔ `MANUAL_STEPS`; `DeliveryTimeline.Event` ↔ `TimelineEvent`
  - Escola (tela inicial do SIGAA): `HomeImportRequest`/`HomeImportResult`, `Official`, `OfficialPoint`, `News`, `WeekItem` ↔ `features/school/types.ts`
    (`HomeImportInput`/`HomeImportResult`); código de horário (`SLOT_STARTS` da UFRN) em `import/sigaa-home.ts`
  - Escola: `SchoolEnrollment.Kind/Scale`, `SchoolCourse.Category/Status` (e `passed`/`graded`/`ongoing`), `SchoolAssessment.Kind`,
    `SchoolDtos.LinkKind` e DTOs de `SchoolDtos` ↔ `features/school/types.ts` (+ textos em `labels.ts`, `isOngoing`/`isPassed`);
    `reason`/`value` da notificação `SCHOOL_RISK` ↔ `schoolText` em `notification-content.tsx`; formato do prompt da IA
    (`SchoolImportPrompt`) ↔ `SchoolAiService` (a resposta já volta como `HistoryRead`)
  - Concursos: `ContestQuestion.Kind/Origin/Status/Difficulty`, `ContestDtos` (`Mine`, `QuestionView`, `Reveal`, `AttemptDetail`,
    `Stats`, `PlanView`...) e `ContestRules.Result/BlockResult` ↔ `features/contests/types.ts` (+ textos em `labels.ts`); sort das
    questões (`exam`/`recent`/`difficulty`/`random`) ↔ `QuestionSort`; formato de importação (`ContestImporter`) ↔ README
  - Preços: `PriceDtos` e `PricePoint.Source` ↔ `features/prices/types.ts` (+ `SOURCE_LABEL`); `kind` da notificação
    `PRICE_ALERT` ↔ `priceText` em `notification-content.tsx`; `AppModule.PRICES` ↔ `AppModule` do front
  - Retrospectiva: DTOs de `RetrospectiveDtos` ↔ `features/retrospective/types.ts` (+ textos dos cartões em `blocks.ts`)
  - DTOs da API ↔ `types.ts` de cada feature no front
- **Investimento** = despesa em categoria de despesa chamada "Investir"/"Investimento(s)" (sem acento/maiúscula;
  `InvestmentCategories`). `Totals.expense` e `MonthPoint.*Expense` vêm **sem** investimento; `invested` à parte;
  `balance` desconta os dois; `expensesByCategory` não traz as categorias de investimento. No grupo, `reserve` (resumo)
  e `totalReserve` (planejamento) = reserva informada + investimentos do grupo até o mês (`GroupSummaryService.reserve`);
  a simulação parte de `totalReserve` e o saldo previsto não desconta investimento.
- **Parcela**: `PUT /api/finance/transactions/{id}/month` e `/api/groups/{id}/finance/transactions/{id}/month`
  (`{month, following}`) mudam o `month`; `following` leva as parcelas seguintes da mesma compra (mesmo nome sem a
  parcela e mesmo total) com o mesmo deslocamento. Nunca antes do mês da `date` (400). No grupo, só cópias de quem levou.
- **Chat do grupo** (`/api/groups/{id}/chat/...`): histórico por **cursor** (`before` = id da mais antiga carregada,
  `size` até 100; resposta `{items (antiga → nova), hasMore}`), exceção à paginação por página (mensagens novas
  deslocariam as páginas). `POST/PUT/DELETE messages`, `POST read`; `GET /api/groups/chat/unread` (`{groupId: n}`) e
  `GET /api/groups/chat/stream` (SSE, evento `message` com a mensagem nova/editada/apagada; um por aba, no `AppLayout`).
  Apagar = `deleted` com `body` nulo. Não lidas = dos outros, depois da última leitura (ou de quando entrou).
- **Mês do ocasional** = campo `month` (padrão: mês da data; fatura do cartão: mês da fatura). Listagem e totais usam `month`, não `date`.
- **Totais vêm da API** (`/summary`) e consideram todos os itens, não a página; o front não soma valores salvos.
- **Listagens**: `GET /recurso` é paginado na API (`page` a partir de 0, `size` 1–100, padrão 10; `sort=campo,asc|desc`
  com campos permitidos por rota) e responde `{items, page, size, totalItems, totalPages}`. `GET /recurso/all` dá a lista
  completa (seleção, importação). **Nada de ordenar ou paginar no front.**
- **Valor de fixo no mês** = ajuste do mês (`recurring_adjustments`), se houver; senão o cadastrado. API
  (`SummaryService.amountIn`) e web (`features/finance/fixed.ts` → `valueIn`) seguem a mesma regra.
- **Administração** (`/api/admin/**`, só admin): `AdminAccess` na cadeia de segurança (sem login 401, sem admin 403,
  conferido no banco a cada requisição) + nova checagem no `AdminController`. `UserResponse.admin` mostra o menu
  *Dashboard*; o front nunca decide acesso sozinho. `ADMIN_EMAIL` (`AdminBootstrap`) = admin fixo quando entra ou vincula
  com Google de e-mail confirmado (cadastro por senha não promove; quem já é admin continua); depois de admin, não perde o
  acesso nem é bloqueado. Instância sem Google: promover à mão no banco (comando no `README.md`, *Administração*).
  `GET /overview`, `/modules`, `/ai`, `/status`; `GET /users` (paginado:
  `q`, `filter` `ALL|ADMIN|BLOCKED`, `sort` `createdAt|lastSeenAt|name`), `GET /users/{id}` (só cadastro e contagens),
  `PUT /users/{id}/admin {admin}`, `PUT /users/{id}/blocked {blocked}` (bloquear apaga as sessões), `DELETE
  /users/{id}/sessions`; `GET /audit`; `GET/POST /announcements`, `DELETE /announcements/{id}` (encerra);
  `POST /broadcast {title, body, audience}` (notificação `SYSTEM_MESSAGE`, 5/dia por admin). Todos: `GET
  /api/announcements` (avisos no ar). Conta bloqueada: login/Google 403 e `jwtDecoder` recusa o token (sessão +
  `blocked_at`). Último acesso em `users.last_seen_at` (`LastSeenTracker`, no máximo a cada 10 min). Toda ação de admin
  grava `AuditService.record` na mesma transação. Uso da IA em `ai_usage` (`AiUsageLog`, só o resultado).
- **Usuário**: `username` obrigatório; `profileComplete=false` (conta antiga sem username) → o front bloqueia com
  aviso e leva a `/perfil` (`PUT /api/users/me`). **Preferências** da conta em `UserResponse.preferences`
  (`sidebarIcons`, `hiddenModules`, `homeLayout`), gravadas por `PUT /api/users/me/preferences` (só menu e módulos) e `PUT
  /api/users/me/home-layout {order, hidden}` (cartões do Início; valem em todos os aparelhos): módulo escondido some do menu e
  do Início, mas a rota continua abrindo e nada é apagado. **Layout do Início**: ids do enum fechado `user/HomeCard` (desconhecido
  ou repetido na ordem → 400 em pt-BR; repetido em `hidden` conta uma vez); `homeLayout` = `{order (todos, na ordem), hidden,
  custom}`; cartão que faltar na ordem vai para o fim, na ordem padrão (`HomeLayout.complete`, igual ao `completeOrder` do
  front), então cartão novo aparece sozinho; nada salvo = ordem padrão (`users.home_order` vazio). Escritas concorrentes não
  se perdem: `User` tem `@DynamicUpdate`, layout e preferências travam a linha (`lockById`) e o `homeCard` das notificações é
  um `UPDATE` direto em `home_hidden`. No arquivo da conta, `profile.preferences` é só registro e aceita ids desconhecidos. O cartão *Seu dia* é o `DAY_DIGEST` (V52 levou
  `notification_settings.home_card = false` para `users.home_hidden`).
- **Notificações**: `NotificationService.notify(userId, type, actorId, groupId, data)`; `data` são strings gravadas
  no envio (nomes da época). O front monta o texto por `type`; o push usa o texto de `notification/push/PushTexts`
  (espelho de `notification-content.tsx`: **mudou um, mude o outro**).
- **Preferências de notificação** (`GET/PUT /api/notifications/settings`, só da própria pessoa): `{quietEnabled,
  quietStart, quietEnd, digestTime ("HH:mm"), timeZone (IANA), modes: {TIPO: IMMEDIATE|DIGEST|OFF}, digestOff?: [SEÇÃO], weeklyEnabled?,
  weeklyDay? (1..7), homeCard?}` (`homeCard` = compatibilidade: lê e grava o `DAY_DIGEST` do layout do Início; tipo ausente = na hora; campo do resumo nulo = mantém o salvo; a resposta traz também
  `digestOff`, `weeklyEnabled`, `weeklyDay`, `homeCard` e `nextWeekly` `{at, quiet}` ou nulo, e `types` com `module`/`mode`/`lock` e `next` = `{at, count, quiet}` do próximo resumo: `at` = quando
  aparece no sino, já no fim do silêncio se o horário cair nele, `quiet: true`). Todo aviso passa
  pela `NotificationPolicy` em lote: módulo do tipo (`NotificationType.module()`) escondido ou `OFF` = não cria; `DIGEST` =
  grava fora do sino (`in_digest`) para o resumo; no silêncio = grava com `held_until` (aparece no sino depois, sem push; mudar o silêncio move o que ainda está guardado;
  `held: true` na resposta e o front não faz toast); tipos com `lock` (`ACCOUNT`: integrações; `ADMIN`: `SYSTEM_MESSAGE`;
  `SYSTEM`: `DAILY_DIGEST`, `WEEKLY_DIGEST`) sempre na hora (só o silêncio vale). Push do chat segue o silêncio e o módulo Grupos.
  **Resumo do dia** (`notification/digest`): `DailyDigestJob` a cada minuto → `DailyDigestService.run(now)` e
  `WeeklyDigestService.run(now)`. Antes de tudo, `DigestDueQueries` acha em SQL quem está perto do horário (horário e fuso
  de cada um em `notification_settings`; nada no dia do cadastro; sem ninguém, as fontes nem rodam). Do dia: para essas pessoas, as fontes
  `DigestSource` (avisos guardados e as partes `SectionSource`: tarefas/hábitos, agenda + Frequência, fixos que vencem até
  +3 dias, entregas, Escola, veículos), marca em
  `notification_settings.last_digest_date` (upsert condicional, mesma transação) e um `DAILY_DIGEST` (`count`, `modules`,
  `day`, `parts` = `SEÇÃO:n,...`, `notices`). Da semana (opcional, `weekly_enabled` + `weekly_day` ISO, no horário do resumo e
  fuso da pessoa): marca própria `last_weekly_date`, `WEEKLY_DIGEST` (`day`, `parts` dos próximos 7 dias, `done`). Partes
  sempre em lote (uma consulta por fonte), por `user_id` + grupos/compartilhamentos da pessoa, módulos escondidos e partes
  tiradas (`digest_off`, só no do dia) fora; **nunca valor nem nome no `data` ou no push** (valor só na tela, por `useMoney`).
  Telas: `GET /api/notifications/{id}/digest` (o do aviso; partes refeitas na hora pelo `day`), `GET /api/digest/today` e
  `GET /api/digest/week` (sem gerar aviso) → `DigestDtos.DigestResponse` ↔ `DigestView` no front. Parte nova = `DigestSection`
  + `SectionSource` (`@Component`) + `SECTIONS` em `features/notifications/digest.ts` + `PART_LABELS` em `PushTexts`. Tipo
  novo de aviso = módulo (ou `lock`) no enum +
  nome em `features/notifications/preferences.ts` (`TYPE_LABEL`).
- **Push** (`/api/push`): `GET /config` (`publicKey` VAPID ou nulo), `PUT /subscription`
  (`{endpoint, keys: {p256dh, auth}, auto}` → `{active}`; liga o aparelho à sessão do JWT; `auto` = religar ao abrir o
  app, só se o aparelho já era da pessoa) e `DELETE /subscription` (`{endpoint}`, só do dono). Envio por
  `PushService.send(userIds, PushMessage)` depois do commit; notificações e mensagens novas do chat já mandam. O
  payload é `{title, body, url, tag, urgent}`; o `sw.js` mostra (tag `test` aparece mesmo com o app em foco).
- **Itens de grupo** (`group_transactions`/`group_recurring_entries`) guardam os dados do item: **sincronizado**
  (`source_id`) é atualizado junto com o pessoal (`GroupFinanceSync`) e some com ele (FK em cascata); **cópia**
  (`source_id` nulo) é independente; item cadastrado direto no grupo é uma cópia sem `origin_id`. A categoria é a de quem levou; nas métricas do grupo as categorias somam pelo
  nome (`categoryId` do resumo = `TIPO:nome`). Fixo sincronizado usa os ajustes mensais do pessoal.
- **Atividade do grupo**: escrita com sucesso em `/api/groups/{groupId}/...` atualiza `user_groups.last_activity_at`
  (`GroupActivityInterceptor`; escrita que não é atividade leva `@NoGroupActivity`, ex.: fixar, prévia de link). Entrar
  no grupo também conta. `GET /api/groups/shortcuts` = até 3 grupos para a sidebar: fixados (`group_members.pinned_at`,
  até 3 por pessoa, `PUT /{id}/pin {pinned}`) e depois os de atividade mais recente. Como a atividade vem de qualquer
  módulo, o front invalida `['groups', 'shortcuts']` após toda mutação (`MutationCache` em `main.tsx`).
- **Amigos** (`/api/friends`): `friendships` com um registro por par (`PENDING` ou `ACCEPTED`; recusar, cancelar e
  desfazer apagam a linha). Pedido para quem já pediu vira amizade na hora. Perfil (`GET /{userId}`) só entre amigos
  (senão 404) e traz as conquistas sem as `ownerOnly`. Lista completa (até 200), sem paginação, como grupos. Amizades
  não entram no arquivo exportado (relação com outras pessoas, como os grupos).
- **Conquistas** (`/api/achievements`): cada nível alcançado é gravado em `user_achievements` com a data e **nunca se
  perde** (dados que diminuem não baixam o nível; a barra não fica abaixo da meta do nível). Só o próximo nível usa as
  contagens atuais; no nível máximo nada é contado. Confere depois do commit de cada ação (`AchievementProgress`,
  publicado ao concluir tarefa, lançar, entrar/criar grupo, virar amigo, importar a conta) e também ao ler (dados de
  antes da tabela). Cada código tem os valores de cada nível em `Achievement`; nível, meta e `unlockedAt` vêm da API.
  Conquista nova = valor no enum + `value(...)` em `AchievementService` + evento na ação + texto no front. Dado
  financeiro só como contagem e marcado `ownerOnly`.
- **Planejamento** (`/api/groups/{id}/planning`): a simulação inteira vem da API (`GET` devolve base, itens com o
  resultado de cada um, linha do tempo e totais); o front não calcula saldo nem falta. Saldo do mês = fixos do grupo
  naquele mês (com ajustes) + média dos ocasionais dos N meses completos anteriores que têm lançamentos (nenhum → mês
  atual; meses usados em `base.averageBasis`), ou o valor manual; "e se" vai por
  query (`extraIncome`/`extraExpense`), nunca é salvo. Prioridade = `position`. Busca de link externo **só** pela API
  (`SafeHttpClient`); a foto volta como data URL JPEG e é reenviada no `imageData` ao salvar o item. Loja bloqueou
  ou faltou preço/foto → `reference` (produto parecido no Buscapé); o front avisa a origem e grava `reference*` no item.
- **Conta** (`/api/account`): `GET /export` (JSON `lifepedia/account@16`, anexo; importa `@1` a `@16`), `GET /export/spreadsheet` (.xlsx),
  `POST /import` (`{mode: MERGE|REPLACE, dryRun, data}`; `dryRun` = prévia com as contagens), `GET /deletion-preview`,
  `DELETE` (`{password, confirmation: "EXCLUIR"}` → 204 + cookie apagado). No arquivo, categorias ligam por `ref` (e fixos também, para a tarefa ligada a um fixo);
  tarefas pessoais vão em `taskLists`/`taskTags`/`tasks` (ausentes = a importação não mexe nas tarefas);
  `profile`, `groups`, `commitments` (frequência, desde o `@3`), `notes` (desde o `@4`), `financings` e `financingSimulations` (desde o `@5`) e `architecture` (projetos com versões,
  vistas, nomes dos anexos, das variantes e dos cômodos, mais os comentários da pessoa; sem os arquivos 3D, desde o `@6`),
  `devProjects` (nome, descrição, atalhos e repositórios) e `integrations` (serviço, apelido, login, endereço; nunca token),
  desde o `@7`, `financeSimulations` (simulações do financeiro) e `deliveries` (`addresses` + `deliveries`: nome, código,
  situação, transportadora, apelido do endereço), desde o `@8`, e `vehicles` (veículos da pessoa com leituras, gastos, itens,
  revisões e documentos; `mine` diz se o gasto foi dela), desde o `@9`, e `wallet` (cartões com ciclo, limite, meta e
  pagamentos; contas com o saldo informado), desde o `@10`, e `prices` (itens acompanhados com alvo, links e preços
  anotados), desde o `@11`, as anotações do dia do Dev (`devProjects[].reports`), desde o `@12`, e `school` (vínculos com matérias, notas, links e
  nomes das avaliações), desde o `@13`, e `contests` (plano, simulados, respostas e discursivas corrigidas), desde o `@14`,
  e `notifications` (preferências de notificação: silêncio, resumo, partes do resumo, resumo da semana, cartão do Início,
  fuso e modos), desde o `@15`, e os cartões do Início (`profile.preferences.homeLayout`), desde o `@16`,
  são só registro. Mudou o formato? Crie `@17` e mantenha
  a importação dos anteriores (usuários guardam arquivos antigos). Excluir conta = `GroupService.leave` em cada grupo + apagar o usuário (cascata).
- **Tarefas** (`/api/tasks` e `/api/groups/{id}/tasks`, mesmas rotas): dono é o usuário (`user_id`) ou um grupo
  (`group_id`). A regra de repetição fica
  na tarefa (`due_date` = início); as ocorrências são **geradas na leitura** e `task_occurrences` só guarda o que mudou
  numa delas (concluída, pulada, movida, editada só nela, subtarefas marcadas). Ocorrência = `taskId` + `date` (dia pela
  regra; sem data = `null`). "Hoje" vem da API (`Agenda.today`, fuso `TIME_ZONE`); atrasadas, ordem (`sort`) e
  agrupamento por dia também. `GET /agenda` (até 62 dias) e `GET /undated` devolvem a lista inteira (limitada pelo
  máximo de tarefas abertas); `GET /history` é paginado. Editar/excluir série: `?from=` (esta e as próximas) divide a
  tarefa; "só esta" é `PUT /{id}/occurrence`/`/move`/`/status`/`/assignee`. Em grupo: responsáveis fixos
  (`task_assignees`, vários), `allMembers` (todos, resolvido na leitura) ou rodízio (`task_rotation` +
  `rotation_start`), nunca juntos; `completion` `ANY`/`EACH` (`EACH` só com mais de um; parte de cada um em
  `task_occurrence_done`, item com `doneBy`; status `DONE` quando todos fizeram). Os responsáveis de cada ocorrência vêm
  na agenda (`assignees`) e a agenda pessoal inclui as de grupo em que a pessoa é responsável (item com `groupId`;
  ações vão para a rota do grupo). `PUT /api/tasks/{id}/group {groupId}` leva a pessoal para um grupo (lista, etiquetas
  e fixo saem). `GET /conflicts` (choque de horário) e `GET/PUT /api/tasks/agenda-settings` (horas visíveis da agenda
  e `sleepMinutes` = sono de seg a dom, por pessoa; `sleepMinutes` nulo no PUT mantém o salvo). Excluir: criador ou
  admin (`canDelete` no item). Comentários só em grupo.
  **Hábito** (`habit`, só com regra de dias fixos): sequência/recorde/% do mês calculados na API (`HabitStats`;
  pulada é neutra, só dia passado pendente quebra) — `streak` no item da agenda e `GET /habits`. **Lembrete**
  (`reminderMinutes` 0–43200 = até 30 dias, exige `dueTime`) vira notificação `TASK_REMINDER` pelo `TaskReminderJob` (a cada minuto).
  **Fixo** (`recurringEntryId`, só pessoal e do próprio usuário): o front abre o diálogo e grava o ajuste do mês pela
  rota do financeiro; a API de tarefas não mexe em valores.
- **Frequência** (`/api/attendance`): compromisso pessoal (`commitments`: dias da semana `1..7`, horário, duração,
  período, `maxAbsences`, `taskId` opcional) com os dias **gerados pela regra**; `commitment_marks` guarda só a marcação
  (`PRESENT`/`ABSENT`/`CANCELED`). Sem marcação: tarefa ligada (pessoal, `TaskLinks`) concluída no dia = `PRESENT`
  (`fromTask`); dia que já terminou (fuso `TIME_ZONE`) = `PENDING`; senão `UPCOMING`. Contagem (`stats`) só até hoje (ou o
  fim) e sempre da API; `stats.upcoming` = dias `UPCOMING` de hoje até o fim (nulo sem fim). `GET` (lista completa, até 50), `POST`, `PUT/DELETE /{id}`, `GET /{id}/days` (até hoje, do mais
  novo), `PUT /{id}/days/{date} {status}` (nulo tira; presença/falta só até hoje, "sem aula" também no futuro),
  `GET /agenda?from&to` (até 62 dias, com as faltas do compromisso), `GET /tasks` (tarefas pessoais abertas para ligar) e
  `POST /import {commitment | targetId, marks}` (cria, ou usa o existente sem mudar os dados, e grava as marcações; tudo
  ou nada). O texto do SIGAA é lido só no front (`features/attendance/sigaa.ts`) e nunca vai para a API.
  Tarefa excluída: `task_id` vira nulo. Mutação de tarefa invalida `['attendance']` no front.
- **Notas** (`/api/notes` e `/api/groups/{id}/notes`, mesmas rotas): dono é o usuário ou o grupo (`NoteOwner`), como
  nas tarefas; pastas (`note_folders`) e etiquetas (`note_tags`) também. Conteúdo é **markdown** (até 200 mil
  caracteres). `GET` paginado (`status` `ACTIVE`/`ARCHIVED`/`TRASH`/`TEMPLATE`, `q` no título e no texto, `folderId`,
  `tagId`, `taskId`, `commitmentId`; `sort` `updatedAt`/`createdAt`/`title`; fixadas sempre primeiro; item sem o conteúdo,
  com `excerpt`), `GET /all` (id/título/ícone das notas em uso, para `[[Nome]]`), `GET /{id}` (com `backlinks` = notas
  que citam `[[título]]`), `POST`, `PUT /{id}` (nota inteira + `version`: diferente da atual → **409**), `PUT /{id}/pin`,
  `PUT /{id}/archive`, `DELETE /{id}` (lixeira), `POST /{id}/restore`, `DELETE /{id}/permanent` (só da lixeira),
  `GET /{id}/activity` (30 últimas; edições seguidas da mesma pessoa em 30 min viram uma linha), `POST /{id}/images`
  (multipart `file`, devolve a URL) e `GET /{id}/images/{key}`, `GET/POST/PUT/DELETE /folders` e `/tags`, `GET /labels`
  e `GET /link-options`. Modelo (`template`) só pessoal; compromisso só em nota pessoal; tarefa do mesmo dono (pela
  fachada `TaskLinks`). Lixeira: só criador ou admin; `NoteTrashJob` apaga de vez depois de 30 dias. Foto fora do
  texto há mais de 1 h é apagada ao salvar.
- **Financiamentos** (`/api/financings` e `/api/groups/{id}/financings`, mesmas rotas): dono é o usuário ou o grupo
  (`FinancingOwner`). **Todo cálculo é da API** (`FinancingMath`: SAC/Price, seguro sobre o saldo, tarifa fixa,
  correção por índice, amortizações extras e CET); o front só mostra. `POST /simulate` (nada é salvo; sem
  `customRate` usa os quartis das taxas dos bancos: `LOW`/`MEDIAN`/`HIGH`; `costs` = valor editado de cada gasto padrão
  pela chave; `scenario`/`system` escolhem a tabela devolvida), `GET /rates?kind=` (médias para preencher o contrato),
  `GET/POST /simulations` e `DELETE /simulations/{id}` (guarda só o pedido), `GET` (lista do dono), `GET /overview`
  (pessoal: todos de que a pessoa participa, inclusive de grupos), `GET/POST/PUT/DELETE /{id}`, `POST
  /{id}/extras/preview` e `/{id}/extras`, `DELETE /{id}/extras/{extraId}`, `POST/PUT/DELETE /{id}/costs[/{costId}]` e
  `PUT /{id}/my-fixed {enabled, categoryId, shareToGroup}`. Parcelas calculadas na leitura (paga = vencimento antes de
  hoje). Taxas e índices vêm do Banco Central (`BcbClient`: Olinda `ConsultaUnificada` por intervalo de datas, SGS
  7811/433/7456), guardados em `financing_rates`/`financing_index_values` pelo `FinancingRateJob` (6 h) ou na hora se
  vazio (no máximo 1 tentativa por hora); sem dados, taxa padrão de `Modality` e aviso. Partes (`financing_members`):
  pessoal = dono 100%; grupo = soma 100 (igual ao criar). O fixo da parte (`ScheduledFixed`, fachada do financeiro)
  tem o valor do 1º mês e um ajuste em cada mês diferente; é refeito a cada mudança do financiamento. Aviso
  (`reminderDays`) às 8h pelo `FinancingReminderJob` (`FINANCING_DUE`, `FINANCING_COST_DUE`).
- **Bancos**: ocasionais, fixos e os itens de grupo têm `bank` (`{code, name, kind}`, `BankRef`, embutido na entidade;
  nulo = sem banco). `code` é do catálogo `Bank` ou `OTHER` (só aí `name`, digitado); `kind` `ACCOUNT`/`CARD` (padrão
  conta). Tudo que vem de fora passa por `BankRef.clean`. Filtro nas listas e no `/summary`: `bank` (chave da linha:
  código, `OTHER:<nome em minúsculas>` ou `NONE`) + `bankKind`. `GET /api/finance/summary/banks?month&months=6` e
  `/api/groups/{id}/finance/summary/banks` devolvem uma linha por banco (mês + `history`), sempre calculadas na API
  (`BankReport`, despesas sem investimento, sem banco por último). `GET /api/finance/banks/last` (banco do item com banco
  criado por último) e `PUT /api/finance/banks/assign {transactionIds, recurringIds, bank}` (lote, tudo ou nada; `bank`
  nulo tira; sincronizados acompanham). Financiamento guarda `bank` (nome) + `bankCode`; o fixo ligado herda o banco como
  conta (nome digitado antes do catálogo vira `OTHER`). O banco **não** entra no arquivo da conta.
- **Carteira** (`/api/finance/wallet`): cartão (`finance_cards`) e conta (`finance_accounts`), um de cada por banco (chave do
  `BankRef`), ligados aos lançamentos pelo banco + `kind` (`CARD`/`ACCOUNT`). **Fatura = mês do vencimento**; fecha no último
  dia de fechamento antes do vencimento; compra no dia do fechamento ou depois vai para a seguinte; parcela "(n/total)" vai
  n-1 faturas depois (`CardCycle`). Lançamento no cartão **sem `month`** (pessoal, lote, rápido) recebe a fatura do ciclo
  (`CardMonths`); com `month`, vale o informado. Totais, situação (`FUTURE`/`OPEN`/`CLOSED`/`PAID`/`OVERDUE`; fatura sem
  valor ou vencida antes do cadastro do cartão conta como paga), previsão (fixos e parcelas + compras à vista do ciclo no
  ritmo dos dias passados, a partir do 3º dia), média das 3 últimas, meta, limite (fechada a pagar + aberta + parcelas
  futuras) e saldo projetado das contas **sempre da API** (`CardBook`). `GET` (`{cards, accounts, openTotal, toPay,
  today}`), `POST /cards`, `GET/PUT/DELETE /cards/{id}` (`?month=` = fatura; detalhe com `invoice`, `history` e `upcoming`
  de 6; excluir não apaga lançamentos), `PUT|DELETE /cards/{id}/invoices/{month}/paid` (`{paidOn, amount, accountId}`, tudo
  opcional; não cria lançamento), `GET /cards/{id}/recalculate?from=` (feitos à mão, não conferidos, fora do ciclo) e
  `POST /cards/{id}/recalculate {from, ids}` (só os marcados; grupos sincronizados acompanham), `POST /accounts`, `PUT
  /accounts/{id}`, `PUT /accounts/{id}/balance {balance, balanceOn}`, `DELETE /accounts/{id}`, `POST /purchases` (`cardId`
  ou `accountId`, `description`, `amount` total, `date`, `installments` só no cartão, `categoryId` opcional = a do último
  com o mesmo nome ou "Outros", `groupIds`). Até 20 cartões e 20 contas. Grupo: `GET /api/groups/{id}/finance/cards`
  (membro; cartões que os donos mostram ali, com a fatura aberta e `groupSpent`); quem sai do grupo tira os cartões dele.
  **Conferido** (`transactions.checked`): veio de documento (lote com `originalDescription`) ou foi casado na importação
  (`POST /api/finance/import` com `checks: [{transactionId, amount?, month?}]`). Aviso `CARD_REMINDER` às 9h
  (`WalletReminderJob`, uma vez por fatura: `CLOSING`, `DUE`, `BUDGET` em 80 e 100).
- **Preços** (`/api/prices`): `GET ?groupId=` (sem grupo: pessoais + dos grupos da pessoa), `POST {name, groupId?,
  planItemId?, settings{targetPrice, dropPercent, notifyGroup, updatePlan, active}, links?, price?}` (já consulta), `GET /{id}`
  (`watch`, `buscapeUrl`, `offers`, `history` de 180 dias, `stats`, `links`, `manual`), `PUT /{id} {name, settings}`, `DELETE
  /{id}`, `POST /{id}/refresh`, `POST|DELETE /{id}/links[/{linkId}]`, `POST|DELETE /{id}/prices[/{pointId}]` (anotado),
  `GET /{id}/image`. Consulta e contas só na API (`PriceCheckService`, `PriceBook` puro, `BuscapeProduct` puro): ofertas de uma
  loja por origem, menor preço, histórico por dia, aviso `PRICE_ALERT` (`TARGET`/`DROP`), valor do item do planejamento
  (`PlanItemPrices`). Job diário 8h30 até `PRICE_DAILY_CHECKS`.
- **Entregas, passos à mão**: `POST /api/deliveries/{id}/steps {status, at?, text?, location?}`, `DELETE
  /api/deliveries/{id}/steps/{stepId}` e `PUT /api/deliveries/{id}/carrier {carrier}` (só o dono). `status` = mais avançada
  entre `trackedStatus` (17TRACK) e os passos (`DeliveryTimeline`); `events` junta os dois (`manual`, `id`).
- **Busca** (`/api/search?q=&modules=&kinds=&groupId=&from=&to=&min=&max=&type=&categoryId=&limit=`): junta o que cada
  `SearchProvider` acha (um por módulo, no pacote do módulo) em `groups` (tipo, módulo, até `limit` itens, `more`), do tipo mais
  relevante ao menos, e `totals` (contagem e soma de entradas e saídas dos lançamentos achados). Cada item traz `link` (rota da
  web), `subtitle`, `snippet` (trecho do texto longo), `amount`/`entryType`, `groupName` e `fields` (prévia). Sem 2 letras nem
  filtro: vazio. Filtros de período/valor/tipo só nos tipos que têm aquilo (`SearchKind`); `groupId` só os tipos de grupo.
  Texto: `search_norm` (V41: `unaccent` + `lower`, IMMUTABLE), palavra contida ou `strict_word_similarity >= 0.3` nas de 5+
  letras (`SearchSql`). Listas: `GET /api/finance/transactions/search?q=&from=&to=&min=&max=&type=&categoryId=&bank=&bankKind=
  &page=&size=&sort=` (todos os meses, `income`/`expense` somam tudo o que achou), `PUT /api/finance/transactions/batch
  {ids, categoryId?, month?}` → `{count}` e `POST /api/finance/transactions/batch/delete {ids}` (até 500, tudo ou nada;
  grupos sincronizados acompanham), `q` em `GET /api/finance/recurring` e nas páginas de lançamentos e fixos do grupo
  (texto inteiro sem acento, `SearchText.listPattern`).
- **Importação pelo site** (`AI_API_KEY`): `GET /api/finance/import/assistant` (`enabled`, limites de arquivo e `quota`),
  `POST /analyze` (multipart `files`, **202**: valida, grava `import_drafts` em `RUNNING` e a API chama o Gemini em segundo
  plano; o front nunca manda prompt), `GET /prompt` (o mesmo prompt, para o agente da pessoa). Limites por conta em
  `ImportQuota` (janelas móveis, contados no banco; falha não conta, descartar não devolve): 1 a cada 4 h, 5 em 7 dias, 10 em
  30 dias. Arquivos: `ImportDocuments` (10, 15 MB somados, 50 páginas por PDF, sem senha; tipo pelo conteúdo). Terminou:
  notificação `IMPORT_READY`/`IMPORT_FAILED` (com push). **Rascunho**: uma revisão aberta por pessoa, em `/draft`: `GET`
  (204 sem revisão), `GET /{id}/content` (`rows` ou, na 1ª abertura, `result`), `POST` (revisão manual), `PUT /{id}` (a cada
  edição; `rows` é JSON do front, a API não lê), `DELETE /{id}`. Importar com `draftId` fecha a revisão na mesma transação
  (repetir → 409). Linha fechada fica sem conteúdo, só para contar os limites.
- **Importação por IA**: `POST /api/finance/import` grava ocasionais + ajustes de fixos + banco de fixos sem banco
  (`fixedBanks`, nunca troca banco já definido; tudo ou nada). O modelo de resposta é `lifepedia/transactions@4`: `descriptionOficial` (como no documento, só leitura, gravada em
  `original_description` e nunca alterada depois) e `descriptionNormal` (nome padronizado, editável, vira
  `description`); campos `source` (`statement` | `card`, origem do item: fatura vira cartão, extrato vira conta) e `bank`
  (nome do catálogo ou outro; fora da lista vira `OTHER`, com aviso) e
  opcionais `fixed` = nome do fixo e `invoiceMonth` = mês de vencimento da fatura (item `card`; vira o `month` do
  ocasional) (prompt único para extrato e fatura em
  `lifepedia-api/.../finance/importing/ImportPrompt.java`, parser em `lifepedia-web/src/features/finance/import/parse.ts`). Mudou o formato? Crie `@5`
  e mantenha o parser aceitando os anteriores (`@1` usa só `description`, `@2` não tem `source`/`invoiceMonth`, `@3` não tem
  `bank`; usuários podem ter prompts antigos salvos).
- **Arquitetura** (`/api/architecture`): projeto do dono (`arch_projects.user_id`) compartilhado por `arch_shares` com
  um amigo (`user_id`) ou um grupo do dono (`group_id`, vale para todos os membros na hora da leitura) e papel
  `VIEW < COMMENT < EDIT` (o maior vale; `OWNER` só o dono). Acesso sempre por `ArchitectureAccess.require` (sem acesso
  **404**, papel menor **403**). **A maquete nunca é `.skp`**: o navegador lê a exportação do SketchUp (`.dae`, `.glb`,
  `.gltf`, `.fbx`, `.obj` ou `.zip`), aplica unidade/posição (chão em y = 0, centro em x/z = 0, metros) e gera **GLB
  comprimido** (texturas WebP até 2048 px, geometria meshopt). Envio em dois passos: `POST /projects/{id}/versions
  {sizeBytes, label, note, sourceName, sourceBytes}` reserva o espaço (versão `PENDING`, conta na cota; some em 2 h sem
  arquivo) e `PUT /versions/{id}/model` com o GLB cru (`model/gltf-binary`, até o tamanho reservado; vira `READY`, número
  novo e versão atual). `GET /projects` (`owned`, `shared` com `sharedVia`, `usage`), `POST`/`GET`/`PUT`/`DELETE
  /projects/{id}`, `PUT/GET /projects/{id}/cover` (foto da maquete tirada no envio), `GET /versions/{id}/model`, `PUT
  /versions/{id}`, `DELETE /versions/{id}`, `PUT /projects/{id}/current {versionId}`, comentários (`GET
  ?versionId`, `POST {versionId, body, point}`, `PUT /{id}/resolved`, `DELETE`; ponto em metros no espaço do GLB),
  vistas (`POST {name, position, target}`, `DELETE`), anexos (`GET`, `POST` multipart `file` + `name`: imagem até 1 MB
  regravada ou PDF até 15 MB; `GET /{id}/file`, `DELETE`), compartilhamento (só dono: `GET /shares`, `GET
  /share-options`, `PUT|DELETE /shares/users/{userId}` e `/shares/groups/{groupId}` com `{role}`, `POST /links {days}`,
  `DELETE /links/{id}`; quem recebeu direto sai com `DELETE /shares/me`). Link público: `GET
  /api/public/architecture/{token}` e `/{token}/model` (sem login; só versão atual, vistas e a cena dela). Espaço por dono
  (`ARCHITECTURE_QUOTA`, maquetes + anexos + reservas) e tamanho por maquete (`ARCHITECTURE_MAX_MODEL`). Notificações
  `ARCHITECTURE_SHARED` e `ARCHITECTURE_COMMENT` (dono e quem edita). **Cena da versão** (`GET
  /projects/{id}/scene?versionId`): variantes (`materials` = índice do material no GLB → `{color, texture, scale}`;
  `texture` = id da biblioteca do front, `viewer/textures.ts`), cômodos (ponto, teto, área e contorno achados no navegador)
  e luzes; `POST/PUT/DELETE /variants`, `/rooms`, `/lights` só com `EDIT`. O índice do material é estável por versão (o
  GLB não muda depois de enviado).

- **Integrações** (`/api/integrations`): `GET` (`providers` com `available`/`unavailable` e `accounts` sem token, com
  `projects` = projetos do Dev que usam a conta), `GET /summary` (`connected`, `problems`, `duolingo`), `POST /gitlab`
  e `/github` (`{baseUrl?, token, nickname?, color?}`: a API confere o token no serviço; mesmo usuário no mesmo servidor só
  troca o token), `POST /duolingo {username}` (uma por pessoa), `POST /google/start` → `{url}` e `GET /google/callback`
  (volta do Google, redireciona para `/integracoes?conectado=<id>` ou `?erro=google|google-cancelado|google-permissao|
  google-limite`), `PUT /{id} {nickname, color}`, `PUT /{id}/token {token}` (mesma conta lá), `POST /{id}/sync` (1/min),
  `GET /{id}/syncs` (20 últimas), `DELETE /{id}` (o banco apaga eventos, repositórios, MRs e issues; Google revoga),
  `GET /calendar?from&to` (até 62 dias). Até 20 contas por pessoa. `IntegrationSyncJob` a cada 5 min (Google 15 min,
  GitLab/GitHub 10 min, Duolingo 1 h; conta em erro a cada 6 h) e às 9h avisa token pessoal vencendo em 7 dias
  (`INTEGRATION_EXPIRING`, uma vez por token). Token recusado → conta `ERROR` + `INTEGRATION_FAILED` (uma vez); falha
  passageira só vai para o histórico. Duolingo guarda a maior ofensiva vista (conquistas `DUOLINGO_STREAK`/`DUOLINGO_XP`).
- **Dev** (`/api/dev`): `GET/POST /projects`, `PUT /projects/order {ids}`, `GET/PUT/DELETE /projects/{id}` (detalhe com
  `items`, `events` dos próximos 7 dias da `calendarAccountId` e `activity` de 12 semanas), `POST /projects/{id}/repos
  {accountId, externalId}` (confere no serviço e sincroniza), `GET /repo-options?accountId&q`, `PUT /repos/{id}`
  (`{importIssues, closeIssues, labelMrOpened, labelMrMerged, labelsClear, lanes}`; mudar etiqueta = `rules_since` agora,
  nada do passado muda; `lanes` = `[{label, days?}]` em ordem, até 8, sem repetir), `GET /repos/{id}/labels`, `DELETE
  /repos/{id}`, `GET /today` (+ `reports`: anotação de hoje de cada projeto), `GET /activity?weeks` (até 26), `POST
  /daily` (Gemini; 10 por pessoa por dia), `GET /projects/{id}/reports?month=`, `PUT|DELETE /projects/{id}/reports/{day}`
  (`{text}` até 4000; dia futuro → 400) e `GET /projects/{id}/reports/{day}/suggestion` (`{text}` em tópicos). Sincronização
  (`DevSyncService`, um `AccountSyncer`) guarda o retrato em `dev_items` (MRs da pessoa abertos e aceitos nos últimos 3
  dias, MRs com revisão pedida a ela (GitLab confere `reviewers`), issues e última pipeline do branch principal disparada por
  ela). **Só o que é da pessoa.** Issues: repositório sem `lanes` = atribuídas; com `lanes` = abertas nessas etiquetas em que
  ela participa (responsável, autora ou participante; `mine` = atribuída). Raia da issue = a última da ordem entre as
  etiquetas dela; `lane_since` vem do serviço (quando a etiqueta entrou, `labelAddedAt`) só quando a raia muda (até 40 por
  sincronização); dias na raia (`laneDays`), `laneLimit` e a ordem (mais parada primeiro) vêm da API. Passou do limite:
  `DEV_ISSUE_STUCK` uma vez por raia (`lane_warned`). Só issue atribuída vira tarefa. **Raia**: MR da pessoa (fora de rascunho, criado/aceito depois de `rules_since`) põe a
  etiqueta nas issues que ele fecha ("Closes #12" ou branch "12-...") e tira `labelsClear` + a da outra raia; cada MR e
  evento uma vez só (`dev_automations`); só com token que escreve. Issue nova vira tarefa pessoal (fachada
  `TaskLinks.createPersonal`, etiqueta = nome do projeto; apagada não volta); issue que fechou lá conclui a tarefa;
  concluir a tarefa (`TaskDoneEvent`) fecha a issue se `closeIssues`. Avisos (nunca na 1ª sincronização do
  repositório): `DEV_PIPELINE_FAILED`, `DEV_MR_APPROVED`, `DEV_MR_MERGED` (com a raia), `DEV_MR_COMMENTED`,
  `DEV_REVIEW_REQUESTED`, `DEV_ISSUE_STUCK`. Anotações do dia em `dev_reports` (uma por projeto e dia), na busca geral
  (`DEV_REPORT`) e no arquivo da conta (`devProjects[].reports`, desde o `@12`).
- **Simulador do financeiro** (`/api/finance/simulator`): `POST /run?real=` (corpo = `Input`: `months` 1 a 600,
  `startBalance`, `useFixed`, `averageMonths` 0/3/6/12, `changes` até 30, `investment` opcional) → `Result` (`base`,
  `rates` em % ao ano, `summary`, `points` mês a mês); `POST /compare?real= {ids}` (2 ou 3 salvas); `GET/POST /saved`,
  `PUT/DELETE /saved/{id}` (`{name, input}`, até 50). Toda a conta em `FinanceSimulator` (puro); base pelo
  `SummaryService.history` (meses futuros: fixos com fim e ajustes) e taxas pela fachada `financing/MarketRates`
  (CDI, Selic, IPCA, TR do SGS, guardados em `financing_index_values`; CDI e Selic nunca entram como correção de
  financiamento). 120 simulações por minuto por pessoa. `real` divide pela inflação projetada acumulada.
- **Entregas** (`/api/deliveries`): `GET ?archived=` (suas + compartilhadas com os grupos da pessoa, sem paginação: até
  60 ativas por dono), `GET /summary` (`active`, `today`, `problems`, `taxes`), `POST {trackingCode, name, addressId?,
  groupId?}` (registra no 17TRACK e lê na hora; mesmo código → 409; 15 por dia), `GET/PUT/DELETE /{id}`, `PUT
  /{id}/archive {archived}`, `POST /{id}/refresh` (quem vê; 5 min), `PUT/DELETE/GET /{id}/image`, `GET/POST
  /addresses`, `PUT/DELETE /addresses/{id}` (até 20; um padrão), `GET /cep/{cep}` (ViaCEP; 404 sem CEP). Ver: dono ou
  membro do grupo da entrega (senão 404); mudar: só o dono (membro → 403). Membro recebe `address` nulo e
  `addressShort` (apelido e cidade). `stage`, `problem`, `daysInTransit`, `stalledDays` e `arrivesToday` vêm da API.
  `DeliverySyncService` (job a cada 15 min, entregas sem sincronizar há 50 min e não entregues; arquiva entregues há 7
  dias às 4h) registra os códigos novos, lê em lotes de 40 e avisa `DELIVERY_UPDATE` (`status`: `OUT_FOR_DELIVERY`,
  `PICKUP`, `DELIVERED`, `FAILED`, `EXCEPTION`, `EXPIRED`, `TAX`, `STALLED`) para o dono e os membros do grupo; nunca
  na 1ª leitura. Quem sai do grupo descompartilha as entregas dele (`GroupMemberRemovedEvent`).
- **Veículos** (`/api/vehicles`): `GET` (`{owned, shared}`: seus, inclusive arquivados, e os ativos compartilhados com a
  pessoa, com `owner`, `role` e `sharedVia`), `GET /summary` (até 5 vencimentos perto ou vencidos, para o Início), `GET
  /templates?type=`, `POST` (`VehicleRequest` + `odometer` inicial e `template`; com `fipe` busca o valor na hora), `GET/PUT/DELETE
  /{id}`, `PUT /{id}/archive`, `PUT/DELETE/GET /{id}/image`, `POST /{id}/fipe/refresh` (10 min), `GET /fipe/{kind}/brands[/{b}/models[/{m}/years[/{y}]]]`
  (listas e preço, 60/min), compartilhamento como na arquitetura (`/shares`, `/share-options`, `PUT|DELETE
  /shares/users/{userId}` e `/shares/groups/{groupId}` com `{role}` `VIEW|LOG|EDIT`, `DELETE /shares/me`). Dentro do veículo
  (`/api/vehicles/{id}/...`): `GET/POST /readings`, `DELETE /readings/{rid}`, `GET /expenses?months` (1 a 36), `POST`, `PUT/DELETE
  /expenses/{eid}` (+ `/image`), `GET /stats?months`, `GET /logs`, `POST/PUT/DELETE /items[/{iid}]`, `POST /items/{iid}/done`,
  `POST/PUT/DELETE /revisions[/{rid}]`, `POST /revisions/plan`, `POST|DELETE /revisions/{rid}/done`, `POST/PUT/DELETE
  /documents[/{did}]`, `POST /documents/{did}/renew`. Itens, revisões e documentos devolvem o detalhe inteiro. **Toda conta
  é da API** (`VehicleMath`: ritmo, km de hoje, vencimento por km ou data, consumo pelo tanque cheio, km rodados); `due`
  traz `stage`, `kmLeft`, `daysLeft` e `expectedOn`. Gasto com `finance {categoryId, groupIds}` vira despesa de quem lançou
  (fachada `finance/transaction/ExpenseLinks`, nome "Tipo - Veículo"); `PUT` sem `finance` tira do financeiro. Aviso
  `VEHICLE_REMINDER` (job das 9h, dono e quem lança, uma vez por etapa) e `VEHICLE_SHARED`; valor da FIPE de novo a cada 20
  dias (5h).
- **Escola** (`/api/school`): `GET` (`{enrollments, shared, aiEnabled}`: vínculos com índice, semestre atual e quantas em
  risco, e as matérias que colegas compartilharam nos grupos), `POST /enrollments`, `GET/PUT/DELETE /enrollments/{id}`
  (detalhe com `courses` do semestre mais novo, `periods` = média ponderada por semestre e `progress`), `POST
  /enrollments/{id}/import {courses, required, dryRun}` (mesma matéria = semestre + código, ou nome: atualiza; senão cria;
  nunca apaga; matéria em andamento sem compromisso liga ao compromisso da Frequência com o código ou o nome), `POST
  /enrollments/{id}/courses`, `GET/PUT/DELETE /courses/{id}` (`CourseDetail` com `assessments`), `PUT /courses/{id}/grades
  {units, recovery, absences, average?, attendance?, concept?, status?}` (confere o risco na hora), `POST
  /courses/{id}/notes-folder` (pasta pessoal nas Notas pela fachada `note/NoteLinks`), `POST|PUT|DELETE
  /courses/{id}/assessments[/{id}]` (com data e `createTask`: tarefa pessoal pela `TaskLinks.createPersonal`, com
  lembrete; editar reagenda pela `reschedulePersonal`; excluir mantém a tarefa) e `POST /import/ai` (multipart `files`, até
  3, 15 MB somados, PDF/PNG/JPG/WebP pelo conteúdo; devolve o lido, nada é gravado; 5 por pessoa por dia + `AI_DAILY_LIMIT`;
  uso em `ai_usage` como `SCHOOL`), `POST /enrollments/{id}/sigaa-home` (`{period, enrollment?, official?, classes, activities,
  news, reminderMinutes, dryRun}` → `{classes, activities, newsAdded, coursesCreated, activitiesCreated, activitiesUpdated,
  commitmentsCreated}`; casa pelo nome com as matérias do semestre e depois as em andamento; atividade de mesmo título na
  matéria só atualiza prazo e tipo (tarefa ligada muda de dia pela `TaskLinks.movePersonal`, sem mexer no lembrete; sem
  tarefa e `createTask`, cria); `courseId` da atividade = matéria escolhida na prévia; `reminderMinutes` por atividade (o
  do pedido é o padrão); turma sem matéria cria a matéria; `conflicts` da turma = compromissos (`CommitmentLinks.slots`, menos
  o já ligado) e outras turmas no mesmo horário; compromisso pela `CommitmentLinks.create` com o limite de faltas pela
  frequência mínima; grava `sigaaReadAt` e a leitura dos índices em `history` (a do mesmo dia substitui, até 100); novidade
  nova marca `newsUnread`), `POST /courses/{id}/news-seen` (204) e `PUT /courses/{id}/assessments/{id}/done {done}`
  (entregue conclui a tarefa ligada; pendente reabre pela `TaskLinks.reopenPersonal`). **Entregue com tarefa ligada = a
  tarefa** (`TaskLinks.completedAt`, lido no `Context`): concluir nas Tarefas já conta; sem tarefa (ou apagada), vale o
  `doneAt` da avaliação. `GET` traz também `week` (pendentes atrasadas até 30 dias e dos próximos 7, por prazo); vínculo com
  `advisor`, `official`, `history` e `sigaaReadAt`; matéria com `news` e `newsUnread`. **Toda conta é da API** (`SchoolMath`, puro): nota da unidade pelas avaliações com nota
  (peso), parcial, média com reposição, situação pela regra do vínculo, índice ponderado pela carga horária e progresso.
  Frequência só pela fachada `attendance/CommitmentLinks` (contagem igual à da tela da Frequência). Grupo: matéria com
  `groupId` aparece para os membros só com links, professor, sala e próximas avaliações (nunca notas); quem sai do grupo
  descompartilha (`GroupMemberRemovedEvent`). Aviso `SCHOOL_RISK` (`reason` `GRADE`|`ABSENCES`, `value`) uma vez por motivo
  (`risk_warned`), ao salvar notas e no `SchoolRiskJob` (19h, vínculos ativos). O PDF do SIGAA e o texto das notas são
  lidos só no front (`features/school/import`).
- **Concursos** (`/api/contests`): `GET /options` (facetas das publicadas), `GET /summary` (Início: hoje, meta, revisões, plano,
  simulado aberto), `GET /questions` (paginado: `discipline`, `subject`, `difficulty`, `kind`, `origin`, `board`, `year`, `examId`,
  `q`, `mine` `ALL|NEW|WRONG|RIGHT`, `includeCancelled`, `sort` `exam|recent|difficulty|random`; sem gabarito), `GET
  /questions/{id}?reveal` (`{question, reveal, essays, quota, revealLocked}`; `reveal` só depois de responder ou pedindo, e
  nunca com a questão num simulado em andamento da pessoa: `revealLocked`, e `answer`/`essay` dessa questão dão 409), `POST
  /questions/{id}/answer {answer}` (A-E ou C/E; grava, mexe na revisão e conta para a dificuldade só a 1ª resposta da pessoa),
  `POST /questions/{id}/essay {text}` (correção pela IA, fora de transação; 409 com outra correção rodando, 429 no limite),
  `GET /models`, `GET/POST /attempts` (`{modelId}` ou `{blocks, essays, durationMinutes, kind, difficulty, onlyNew, penalty}`;
  até 3 abertos), `GET/DELETE /attempts/{id}` (`now` do servidor; vencido + 2 min fecha sozinho), `PUT
  /attempts/{id}/items/{itemId} {answer?, marked?, essayText?}` (`answer` vazio limpa; 409 depois do fim), `POST
  /attempts/{id}/finish`, `POST /attempts/{id}/items/{itemId}/correct` (só depois do fim), `GET /reviews`, `GET /stats?days`,
  `GET/PUT/DELETE /plan` (204 sem plano), `POST /plan/tasks` (409 se já criou na semana). Admin (`/api/admin/contests`):
  `GET /questions?status`, `GET/POST/PUT/DELETE /questions[/{id}]`, `PUT /questions/{id}/status`, `POST /import {files, dryRun}`,
  `POST /generate` (rascunhos), `POST /classify {discipline?, limit}`, `GET/PUT /settings`. Conta tudo na API
  (`ContestRules`, puro); o front só mostra.
- **Retrospectiva** (`/api/retrospective`): `GET` (ano padrão: em janeiro o que acabou, se a conta já existia; senão o atual)
  e `GET /{ano}` (do ano de cadastro da conta até o atual; fora disso **400**). Resposta `{year, years, from, to, complete,
  finance, tasks, notes, attendance, school, contests, vehicles, deliveries, achievements, groups}`: bloco nulo = módulo
  escondido (`AppModule`; Concursos segue `SCHOOL`, conquistas `FRIENDS`) ou sem nada no ano. Só dados da pessoa, agregados
  no SQL (`RetrospectiveQueries`, `JdbcClient`, nada carregado item a item); dia pelo campo de data, instante pelo fuso
  `TIME_ZONE`; ano corrente até hoje. Financeiro igual ao resumo (fixos com ajuste por mês + ocasionais pelo `month`,
  investimento à parte por `InvestmentCategories`); `tasks.done` sem hábitos e `tasks.habitDays` = dias de hábito feitos;
  porcentagens para baixo, nunca 0 ou 100 sem ser exato; maior sequência de hábito por `TaskAgendaService.bestHabit`. Nada é
  gravado. O front só formata e monta a imagem para compartilhar no navegador (sem link público).
- **Limites dos serviços** (`GET /api/admin/limits`, só admin): `[{key, configured, period, used, limit, error}]` para
  17TRACK (plano e dia, pela `getquota`, guardada 5 min), FIPE (dia, pelos cabeçalhos da última consulta), Gemini
  (`GEMINI_ALL` = todos os recursos nas últimas 24 h contra `AI_DAILY_LIMIT`; importação, daily e discursivas só como
  contagem, `limit` nulo) e Google Agenda (pessoas com conta ligada contra 100, o teto sem verificação).

## Checklist: novo módulo

1. **API**: migration Flyway nova `V<n>__<descricao>.sql` (nunca edite migration já aplicada), entidade estendendo
   `BaseEntity` com `userId`, repository com `findByIdAndUserId`, service `@Transactional`, controller em
   `/api/<modulo>/...`, DTOs como `record` com Bean Validation (mensagens em pt-BR).
2. **Teste** de integração (Testcontainers) cobrindo o fluxo feliz, validação e isolamento entre usuários.
3. **Web**: `src/features/<modulo>/` com `types.ts`, `api.ts` (hooks React Query com chave iniciando pelo nome do
   módulo), `components/`, `pages/`; rota lazy em `src/app/router.tsx`; seção/links em `src/components/layout/nav-items.ts`
   (vale para a sidebar no desktop e na gaveta do celular).
4. Dados iniciais para novos usuários: escute `UserRegisteredEvent` (como `CategoryService.onUserRegistered`).
   Dados do módulo dentro de grupos: tabela com `group_id` + `user_id`, acesso por `GroupAccess` e limpeza em
   `GroupMemberRemovedEvent` (quem sai leva seus itens).
5. **Conta**: FK para `users` com `ON DELETE CASCADE` (ou `SET NULL` se o dado for do grupo), arquivo em disco apagado
   quando o dono sai/é excluído, e dados pessoais do módulo no export (`account/AccountExportService`; importável?
   então também no `AccountImportService` com nova versão do formato).
6. Atualize a tabela de módulos no `README.md` da raiz e os `AGENTS.md` afetados.

## Como verificar

```bash
cd lifepedia-api && ./mvnw checkstyle:check && ./mvnw test   # testes precisam do Docker (Testcontainers)
cd lifepedia-web && npm run build && npm run lint && npm test
docker compose up -d --build             # na raiz: sobe tudo e confere em http://localhost:3080
```

**CI (GitHub Actions)**, em push na `main` e PR para a `main`:

- `api.yml` (só se mudar código/config em `lifepedia-api/**`; `.md` não conta): Checkstyle, testes e build da imagem
  Docker (sem publicar).
- `web.yml` (só se mudar código/config em `lifepedia-web/**`; `.md` não conta): lint (oxlint), testes (Vitest) e build (tsc + vite).
- `secrets.yml` (sempre, inclusive docs: segredo também vaza em `.md`): gitleaks nos commits; segredo commitado falha o check.

Novo projeto (ex.: `lifepedia-mobile`) ganha o próprio workflow com filtro `paths` da pasta dele (e `!pasta/**/*.md`). Workflow com filtro
`paths` não roda quando a pasta não muda: não marque esses checks como obrigatórios na proteção da branch.
