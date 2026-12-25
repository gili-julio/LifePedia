# AGENTS.md — lifepedia-web

Leia antes o [`../AGENTS.md`](../AGENTS.md) (regras gerais, **segurança** e a regra de **documentação sempre
atualizada**). Aqui ficam só as regras do front. Mudou tela, rota, estrutura ou convenção? Atualize este arquivo e o
`README.md` desta pasta na mesma tarefa.

## Stack

React 19 · TypeScript 6 · Vite 8 · Tailwind CSS v4 (sem `tailwind.config`, tema em `src/index.css`) ·
shadcn/ui (estilo `radix-maia`: cantos bem arredondados, botões em pílula) · tema "Sóbrio Elétrico" (ver **Tema e cores**) · fonte Manrope (`@fontsource-variable/manrope`) · React Router 8 (data router) · TanStack Query 5 · React Hook Form + Zod 4 ·
Recharts 3 (via `components/ui/chart.tsx`) · dnd-kit (listas reordenáveis) · Tiptap 3 + lowlight (editor das notas) · three.js + three-mesh-bvh + gltf-transform + meshoptimizer + fflate (maquetes 3D) · pdfjs-dist (histórico da Escola, lido no navegador) · next-themes · sonner · lucide-react. Lint com oxlint. Testes com Vitest.

## Convenções

- Comentários: regra da raiz (só o essencial, JSDoc de uma linha). Não mexa nos de `components/ui/*`.
- **Por feature**: `src/features/<modulo>/{types.ts, api.ts, components/, pages/}`. Páginas entram em
  `src/app/router.tsx` com `lazy`.
- Import com alias `@/` (→ `src/`).
- **Componentes shadcn**: adicione com `npx shadcn@latest add <nome>`; não reescreva `components/ui/*` à mão (exceção: textos em inglês para leitor de tela traduzidos, "Fechar" em `dialog`/`sheet` e "Abrir ou fechar menu", "Menu" e "Navegação do LifePedia" (título e descrição da gaveta no celular) em `sidebar`; refaça ao atualizar o componente).
  Atenção: o CLI atual às vezes gera `import { cn } from "cn"` e instala o pacote npm `cn` — troque o import por
  `@/lib/utils` e rode `npm uninstall cn`. Trocar o estilo: `style` no `components.json` + `add <todos> --overwrite`.
- **Dados do servidor só via TanStack Query**. Chaves começam com o nome do módulo (`['finance', ...]`) e as
  mutações invalidam o módulo inteiro. Chamadas HTTP sempre por `lib/api.ts` (envia cookie e `X-Requested-With`,
  trata 401, converte ProblemDetail em `ApiError`). Nunca use `fetch` direto. Baixar arquivo da API: `apiDownload`
  (blob + nome do `Content-Disposition`).
- **Sessão**: cookie HttpOnly controlado pela API. **Nunca** guarde token/dados sensíveis em `localStorage`,
  `sessionStorage` ou estado global persistido.
- **CSP** (nginx): só scripts do próprio site (exceção única: `accounts.google.com/gsi` para o botão do Google, só via
  `GoogleButton`, que carrega o script quando há Client ID). `'wasm-unsafe-eval'` e `connect-src blob:` só para as
  maquetes 3D (WebAssembly do meshopt e texturas lidas de arquivos locais); `eval`/`new Function` continuam barrados. Nada de script inline, CDN, fontes/imagens externas ou
  `dangerouslySetInnerHTML`. Dependências entram pelo npm e são empacotadas pelo Vite. Fontes nunca são embutidas
  como `data:` URL (`build.assetsInlineLimit` no `vite.config.ts`), pois a CSP só aceita `font-src 'self'`.
- **Categorias** vêm da API (`useCategoryLookup()`); nunca fixe lista de categorias no código. Use `CategorySelect`,
  `CategoryBadge` e `ColorDot` para exibi-las.
- **Totais**: sempre do `/summary` (componente `TotalCard`); não somar no front. Totais e indicadores usam
  `components/StatCard` (card neutro; o tom `income`/`expense`/`data` pinta o valor e o chip do ícone, e `accent` põe a cor
  do módulo no chip dos indicadores `data`).
- **Listagens**: sempre paginadas e ordenadas pela API com o kit `components/data-table/`: `useListState` (página,
  tamanho, ordenação → `params` da query), `SortableHead` (cabeçalho clicável), `SortSelect` (ordenação no mobile),
  `DataTablePagination` (rodapé: intervalo, total, 10/25/50/100, páginas) e `useClampPage`. Mudou filtro/mês/aba?
  `list.resetPage()`. Nunca ordene/pagine array no front; listas completas vêm de `/all`.
  Exceção: a tela de Categorias é uma grade de cartões com a lista completa (`useCategoryLookup`), sem paginação.
  Exceção: a agenda de Tarefas (por dia) e "Sem data" vêm inteiras e já ordenadas da API; "Concluídas" é paginada e
  agrupa por `completedDay` só os itens seguidos da página (o total do dia é o `dayCount` da API, nunca a soma da página).
- **Dialogs de formulário**: `DialogScrollContent` + `DialogBody` (`components/DialogLayout.tsx`): altura máxima da
  tela, cabeçalho e botões sempre visíveis, miolo com rolagem. No toque, abre sem focar o 1º campo
  (`skipAutoFocusOnTouch` de `lib/utils`; use também em `DialogContent` com campos); `autoFocus` só onde digitar é a
  ação principal (ex.: título da tarefa nova).
- **Datas**: `DatePicker` (dia) e `MonthField` (mês) de `src/components`; não use `<input type="date|month">`.
- **Imagens enviadas**: sempre por `components/image/ImagePicker` (valida tipo/tamanho, recorta em 512 px JPEG);
  `shape="rect"` para foto de produto (padrão: redondo, avatar). Envio por `FormData` via `lib/api.ts` (grupo, foto
  de perfil) ou data URL no JSON (`imageData` do item do planejamento). A CSP permite `blob:`/`data:` só em `img-src` (prévia).
- **Pessoas**: mostre sempre com `components/UserAvatar` (foto do `imageUrl` do `UserSummary`; sem foto ou se falhar,
  iniciais). Grupo: `GroupAvatar`. Os dois usam `PhotoAvatar`. Trocou a foto de perfil? `setUser` + invalidar todas as
  queries (a URL aparece em vários módulos).
- **Estado de dialog que recomeça a cada abertura**: coloque-o num componente filho do `DialogContent` (desmonta ao
  fechar) em vez de `useEffect` com `setState` (ver `InviteDialog`, `BringItemsDialog`).
- **Login/cadastro**: `RequireAuth` guarda a página pedida em `state.from`; login, cadastro e `GuestOnly` voltam para
  ela (`returnTo`), e os links entre login e cadastro repassam o `state` (ex.: link de convite aberto sem sessão).
- **Termos e privacidade** (`features/legal`): texto em `PrivacyPage`/`TermsPage` (seções com `Section`/`List`),
  versão e controlador em `legal.ts` (`LEGAL_VERSION` espelha `LegalTerms.VERSION` da API). `LegalGate` (no
  `AppLayout`, antes do `ProfileGate`) bloqueia o app sem `user.termsAccepted`; cadastro manda `acceptTerms`. Mudou o
  que o app coleta, compartilha ou guarda? Atualize a política e a versão nos dois lados. Sem travessão no texto.
- **Cadastro incompleto**: `ProfileGate` (no `AppLayout`) bloqueia o app com aviso e leva a `/perfil` quando
  `user.profileComplete` é false.
- **Grupos**: chaves `['groups', ...]`; mutações invalidam também `['notifications']` e `['finance', 'groups']`. Sair ou
  excluir (`useGroupExit`) não recarrega as consultas daquele grupo (dariam 404 antes de sair da tela). Link de convite sem
  link ativo: a API responde 204 (`useInviteLink` devolve `null`).
  Financeiro de grupo fica em `features/finance/group` (chaves `['finance', 'groups', groupId, ...]`, invalidadas por
  qualquer mutação do financeiro). Novo cadastro com "levar para grupos": `ShareFields` + campos `groupIds`/`shareMode`.
- **Planejamento**: chaves `['planning', groupId, ...]`, `staleTime: 0` (a base depende dos itens financeiros do
  grupo, alterados em outras telas); mutações invalidam o planejamento e `['finance', 'groups', groupId]`. Números
  (falta, data possível, saldo) sempre da API. Preço/foto de referência (`reference`) nunca aparece sem dizer a
  origem. Link externo só com `isSafeLink` + `LinkChip` (`http(s)`, nova aba,
  `noopener noreferrer`); foto de fora nunca direto no `<img>` — vem da API (data URL da prévia ou `/api/.../image`).
- **Reordenar arrastando**: `components/SortableItems` (`@dnd-kit`: alça com `setActivatorNodeRef` e `touch-none`,
  `KeyboardSensor`, anúncios em pt-BR); mostre a nova ordem na hora (estado local até a API responder). No
  planejamento também há setas.
- **Compartilhados**: `ColorPicker` (paleta em `lib/colors.ts`: só as 6 de `CATEGORY_SWATCHES`, com nome em `SWATCH_NAME`, + "Outra"), `ConfirmDelete` e `SortableItems` ficam em
  `src/components` — não importe componente de outro módulo.
- **Tarefas** (`features/tasks`): chaves `['tasks', 'me' | groupId, ...]` (mutações invalidam o módulo e as
  notificações; mutações de grupo invalidam as tarefas). Rotas por `tasksBase(groupId)`; ação numa linha usa o
  `item.groupId` (a visão pessoal traz tarefas de grupo). Página pessoal e aba do grupo usam `TasksBoard` (contexto
  `BoardContext`: `groupId`, membros, nomes); arrastar só as do próprio quadro; "Excluir" só com `item.canDelete`;
  "Mudar responsável…" (`AssignDialog`) só em grupo. A agenda, as atrasadas, o
  "hoje" (`agenda.today`) e a ordem vêm da API. Ocorrência é `taskId` + `date` (`occurrenceKey`); ações na ocorrência
  mandam o `date` dela. Editar/excluir tarefa com regra fixa pergunta o escopo (`ScopeDialog`); "só esta" só quando
  regra/lista/etiquetas/duração/subtarefas/hábito/lembrete/fixo não mudaram (`changesSeries`). Ações das linhas e seus dialogs em
  `useTaskActions`. Horário: `<Input type="time">`; dia: `DatePicker`.
  Semana (`WeekView`): `@dnd-kit/core` (colunas droppable, alça, `DragOverlay`), mostra no dia novo até a agenda
  recarregar. Desktop (`lg`): quadro com os 7 dias lado a lado; cada dia recolhe numa faixa (lembrado por dia da
  semana no `localStorage`, só preferência de tela) e o espaço vai para os outros; cartão estreito (container query)
  põe o título na linha de baixo. Celular: dias empilhados, sem recolher. Título em `line-clamp-2` + `title`. Sequência/% do hábito sempre da API (`streak`, `/habits`). Fixo ligado só em tarefa pessoal
  (`FixedField`); ao concluir, `FixedPaymentDialog` grava o ajuste do mês pelas rotas do financeiro (valor igual ao
  cadastrado remove o ajuste). Responsáveis: `item.assignees` (lista; nome por `board.assigneesLabel`); "feita" para
  quem vê sempre por `isDoneFor` (em `EACH` a parte da pessoa) e progresso por `eachProgress`. Tarefa nova no grupo já
  vem com quem cria (`TaskDefaults.assignees`). Choque de horário só pela API (`useConflicts`, `ConflictWarning`).
  **Agenda** (`tasks/agenda`): os dias vêm da `useAgenda` (`sort: TIME`); a posição dos blocos é só desenho
  (`place`/`fit` em `layout.ts`), sem ordenar a lista. Arrastar: `@dnd-kit/core` com uma coluna droppable por dia e o
  `delta.y` em passos de 15 min; mostra no lugar novo até recarregar (como a semana); repetida com horário novo pergunta
  só esta (`/occurrence`) ou todas (`PUT` da tarefa com `fromTask`). Soltar não abre a tarefa (ref `dragged`). Cor
  escolhida no `localStorage` (só preferência de tela); horas visíveis na API (`useAgendaSettings`). Grade com rolagem
  própria (cabeçalho dos dias e coluna das horas fixos); semana com largura mínima e rolagem lateral só dentro dela.
  Indicadores (`AgendaMetrics`, só na pessoal): busca a semana inteira com `useAgenda` (mesma chave da vista semana) e
  calcula em `metrics.ts` (união dos horários do dia, sem duração = `DEFAULT_MINUTES`, puladas fora); sono vem de
  `sleepMinutes` do `useAgendaSettings`. Quem salva as configurações manda o objeto inteiro (`...settings`). O botão
  *Indicadores* da barra rola até o título (`METRICS_ID`) e põe o foco nele.
- **Login**: "Lembrar de mim" vai no corpo do login (`remember`); o cookie é da API. Google: `GoogleButton` (botão
  oficial, `ux_mode: popup`, tema pelo `dark`), Client ID por `useAuthConfig` (`/api/auth/config`); sem ID, nada do
  Google aparece. Conta sem senha (`hasPassword` false) confirma ações sensíveis pelo Google. Login com Google que devolve
  `passwordRemoved` (vinculou conta que tinha senha) mostra um aviso calmo no `GoogleSignIn` (`loginWithGoogle` devolve
  `{user, passwordRemoved, googleReplaced}`). Senha e aparelhos no perfil: `AccountSecurity` (`PUT /api/users/me/password`, chave
  `['auth', 'sessions']` para `GET|DELETE /api/users/me/sessions`, sair dos outros com `AlertDialog`; formulário valida todos
  os campos de uma vez e erro da API vai para o campo, sem toast repetido). Espera do login (429 com `retryAfter`, lido em
  `ApiError.retryAfter`): aviso fixo `role="alert"` com contagem regressiva e *Entrar* desligado até acabar. Dev: Vite só em
  `127.0.0.1` (`npm run dev -- --host` para testar no celular).
- **Chat** (`features/chat`): chaves `['chat', groupId, 'messages']` (infinite, `staleTime: Infinity`, a 1ª página é a
  mais recente) e `['chat', 'unread']`. Um `EventSource` por aba (`useChatStream` no `AppLayout`) faz `upsertMessage`
  e invalida as não lidas; reconectou → invalida `['chat']`. Mutações também fazem upsert (o stream repete, sem
  duplicar). Abrir o chat (e voltar para a aba do navegador) marca como lido. Menu da mensagem `modal={false}` e sem
  devolver o foco ao botão (o foco vai para o campo de mensagem). Não lidas: bolinha na foto do grupo na sidebar
  (`link.group.unread`) e na aba *Chat*.
- **Investimentos/parcelas**: `invested`, `investedPercent` e `reserve` sempre da API; parcela pelo nome com
  `parseInstallment` (só para mostrar a ação; a API decide quais seguem).
- **Frequência** (`features/attendance`): chaves `['attendance', ...]`; mutações invalidam o módulo, e as de tarefas
  também (tarefa ligada concluída conta presença). Contagem, status do dia e "pendente" sempre da API; o front só
  escolhe o tom (`absenceTone`: atenção/âmbar com falta e até 2 sobrando, vermelho ao passar) e sempre mostra o texto junto.
  Dia futuro só aceita "Sem aula" (`MarkButtons future`). Agenda pessoal: `useAttendanceAgenda` no `AgendaBoard`, bloco
  `CommitmentBlock` (posição pela grade, `blockStyle`); compromisso com a tarefa ligada no mesmo dia vira selo no bloco
  da tarefa (sem duplicar). Indicadores somam os compromissos (menos "sem aula") em `metrics.ts`.
  **SIGAA**: `sigaa.ts` é puro (`parseSigaa` lê o texto colado; `sigaaMarks` filtra pelos dias/período escolhidos e até
  hoje); o texto nunca vai para a API, só `POST /api/attendance/import`. Horário da UFRN em `SLOT_STARTS` (aulas de
  50 min). Página do SIGAA mudou? Ajuste o parser e confira com um texto real; sempre mostre o que foi lido antes de salvar.
  O formulário da importação é o `CommitmentForm` (com `defaults` e `onSubmit`).
- **Notas** (`features/notes`): chaves `['notes', 'me' | groupId, ...]`; mutações invalidam o módulo, menos salvar,
  que atualiza a nota aberta no cache (`setQueryData`) e não recarrega a tela (o rascunho local manda). Rotas por
  `notesBase(groupId)`, telas por `noteUrl`/`notesListUrl`. Lista, busca, ordem, resumo (`excerpt`) e "citada em" sempre
  da API. Salvar: `useAutosave` (1 s depois da última mudança, com a `version` que a pessoa tinha; 409 → aviso com
  *Ver a versão nova* / *Manter a minha*; sai da tela → salva na hora; fechar a aba pendente → confirmação).
  **Editor** (`editor/`, Tiptap fixado na versão exata): conteúdo entra e sai em markdown (`contentType: 'markdown'`,
  `getMarkdown`); sem sublinhado (não existe em markdown). O editor escapa colchetes: passe sempre a saída por
  `unescapeWikiLinks`. `setContent`/`setEditable` sem emitir update (senão abrir a nota já regrava). Link só `http(s)`/
  `mailto`, nova aba, `noopener noreferrer`; imagem só `isNoteImage` (foto da API daquela nota). Checklist da prévia
  (lado a lado) escuta o `change` nativo (o checkbox é criado pelo editor, fora do React) e inverte no texto
  (`toggleTask`). Menus "/" e `[[` em `suggestions.ts` (`SuggestionMenu` posicionado no cursor); `[[Nome]]` só é
  destacado (`WikiLinks`, decoração), o texto não muda. "Lado a lado" em tela menor que `lg` aparece como Visual
  (`effective`; antes virava Markdown e a nota parecia sem formatação). Modo (visual/markdown/lado a lado) no `localStorage` (só
  preferência de tela). Foto: `shrinkImage` (1600 px, JPEG até 1 MB) e `uploadNoteImage`. Estilo do conteúdo em
  `.note-content` (`index.css`). Modelos prontos em `templates.ts` (item de lista com texto: markdown não guarda item
  vazio). Outras telas só levam para a lista por URL (`/notas?tarefa=` / `?compromisso=` / `?pasta=`), sem importar o módulo.
- **Financiamentos** (`features/financing`): banco por `BankSelect` (`bankCode` + `bank` só em outro banco); chaves
  `['financing', 'me' | groupId, ...]` e `['financing', 'overview']`; mutações invalidam o módulo e `['finance']` (o fixo ligado muda os fixos). Rotas por `financingBase(groupId)`, telas
  por `financingUrl`/`simulatorUrl`. **Nenhum cálculo no front**: parcelas, cenários, CET, renda, saldo, quitação e
  prévia da amortização vêm da API; o front só monta o pedido (`sim-form.ts`, campos como texto) e mostra. Simulação
  refeita com o formulário (debounce de 400 ms sobre o pedido em JSON, `keepPreviousData`); gasto editado vai em
  `costs` pela chave (0 tira da conta). Simulação salva abre o simulador com `state: {input, name}`. Planejamento e
  Início só levam por URL ou leem `useFinancingOverview`. Dinheiro sempre por `useMoney` e `hideValues` nas telas.
  Layout do simulador: 2 colunas só em `xl`; os resultados usam container queries (`@container`, `@2xl:`).
- **Amigos** (`features/friends`): chaves `['friends', ...]`; mutações invalidam o módulo e as notificações.
  Conquistas: nível (nunca cai), meta, valor e `unlockedAt` sempre da API; o front só tem texto/ícone por código (`achievements.ts`, espelha
  `Achievement`). Perfil de não amigo → 404 (tela com volta para Amigos).
- **Instante x dia**: `yyyy-MM-dd` → `formatDate` (texto, sem fuso); instante ISO (`createdAt`, `since`) →
  `formatInstantDate`/`formatRelative` (fuso do navegador). Nunca `slice(0, 10)` num instante (vira o dia em UTC).
- **Início** (`features/home`, rota índice `/`): só lê hooks de outros módulos (`useAgenda`, `useHabits`, `useSummary`,
  `useCommitments` + os textos/tom de `attendance/absences.ts`, `useNotes`, `useFinancingOverview`, `usePriceWatches`,
  `useProjects`); não some valores nem calcule sequência no front. **Cartões**: registro em `layout.ts` (`HOME_CARDS`, espelho
  de `user/HomeCard`: id, nome, dica, caminho, módulo) e desenho em `CARDS` do `HomePage` (cada um usa `HomeCard`/`HomeCardFallback`
  de `components/HomeCard.tsx`; Preços, Arquitetura e *Seu dia* `lazy` com `Suspense`; *Seu dia* e Arquitetura com `HomeCardFallback` da altura de um
  item (`body`, igual ao esqueleto interno); Preços não desenha nada até a lista chegar, para não piscar um cartão que some). Cartão novo só aparece com algo para mostrar (Preços com item acompanhado, Arquitetura com projeto; volta nulo, como
  Dev, Entregas e Veículos). Grade: ordem salva é respeitada (`custom`); só a ordem padrão usa `grid-flow-dense`. Ordem e escondidos
  vêm de `user.preferences.homeLayout` (`useHomeLayout`; sem o campo, API antiga, = padrão; id desconhecido é ignorado e
  mantido ao salvar; `completeOrder` igual ao da API). Módulo escondido no perfil esconde o cartão (`moduleHidden`) e no editor
  o interruptor fica travado com link para `/perfil#modulos`. **Editar Início** (`HomeLayoutEditor`, aberto por `?editar` na
  URL: botão no topo, ação da busca e link nas preferências de notificações): rascunho local, `SortableItems` + setas
  (botões 44px no celular) + `Switch`, *Restaurar padrão*, barra fixa com *Cancelar*/*Salvar* (`saveHomeLayout` → `setUser`,
  invalida `['notifications', 'settings']` e o `['notifications', 'digest', 'today']`), `useBlocker` (sair da rota ou do
  `?editar`) + `beforeunload`; *Cancelar* com rascunho pergunta antes. Sair pelo botão volta no histórico (`state.fromHome`,
  sem entrada repetida). Desligado = selo "Escondido" e só o ícone atenuado (texto com contraste normal); nome sempre
  inteiro, dica em 2 linhas; abaixo de 360px as setas viram menu ⋮ (*Subir*/*Descer*). Arrastando: `bg-brand-soft` +
  `ring-brand`. Acessibilidade: seta que chega na ponta passa o foco para a outra, *Restaurar padrão* foca *Salvar* (ou o
  título), região `aria-live` anuncia a nova posição e o cancelamento do arraste, interruptor travado com `aria-describedby`
  no "Escondido no perfil". `useBlocker` + `AlertDialog`: *Sair sem salvar* marca `leaving` antes do `proceed` e o
  `onOpenChange` não chama `reset` depois disso (senão o voltar do celular reabre a tela); o mesmo nas preferências de
  notificações. **Mudanças do sistema**: lista em `home/changelog.ts` (mais nova
  primeiro; `modules` só com os valores de `ChangeModule`); toda entrega que o usuário percebe adiciona uma entrada,
  escrita para quem usa (sem nomes de tela internos, rota, API ou termos técnicos), sem travessão. "Novo" = até 7
  dias; Início mostra 3, `/novidades` todas.
- **Admin** (`features/admin`): rota `/admin` dentro de `RequireAdmin` (reconfere `/api/users/me` ao abrir e ao voltar
  para a aba; sem `admin` volta ao início) e item *Dashboard* no `UserMenu` só com `user.admin`. Isso só esconde: quem
  protege é a API (403). Chaves `['admin', ...]`, consultas sem `retry`. Mudar permissão, bloquear, encerrar sessões,
  publicar aviso e enviar notificação sempre com `ConfirmAction`. Números e ordem sempre da API. Avisos para todos:
  `features/announcements` (`AnnouncementBanner` no `AppLayout`); fechados ficam no `localStorage` só pelo id.
- **Integrações** (`features/integrations`): chaves `['integrations', ...]`; mutações invalidam também `['dev']`,
  `['friends']` (conquistas do Duolingo) e as notificações. Token só vai no corpo do POST/PUT e nunca volta (campo
  `type="password"`, `autoComplete="off"`). Textos de cada serviço (o que ganha, passo a passo, aviso) só em
  `providers.ts`. Google: `useGoogleStart` e `window.location.assign(url)`; a página lê `?conectado`/`?erro` (textos em
  `GOOGLE_ERRORS`) e limpa a URL. Eventos na Agenda pessoal por `useCalendarEvents` + `EventBlock` (slot `event` no
  `AgendaBoard`, só leitura; dia/minutos em `calendar.ts`, no fuso do navegador).
- **Dev** (`features/dev`): chaves `['dev', ...]`; mutações invalidam também `['integrations']` e `['tasks']` (issue vira
  tarefa). Busca de repositório espera 400 ms antes de chamar (`RepoDialog`). Link externo (MR, issue, atalho, chamada)
  sempre `target="_blank" rel="noopener noreferrer"`. Mapa de calor (`ActivityHeatmap`) num tom só (`--cat-blue`, a cor do Dev, misturado
  com `--card`), legenda Menos/Mais e números do dia em texto (`aria-live`) ao passar o mouse ou focar. Raia e dias
  (`laneDays`, `laneLimit`) e a ordem das issues sempre da API; o front só escolhe o tom (`laneTone`: amarelo ao passar do
  limite, vermelho no dobro) em `LaneBadge`, sempre com o texto e ícone. Quadro (`LaneBoard`) agrupa pelas `lanes` do
  detalhe, na ordem da API. Reports (`ReportsTab`): dia na URL (`?dia=`, nunca futuro), editor remontado por dia
  (`key`), rascunho só pela API (`useReportSuggestion`).
- **Simulador do financeiro** (`features/finance/simulator`): chaves `['finance', 'simulator', ...]` (mutações invalidam
  só o simulador). **Nenhuma conta no front**: saldo, rendimento, IR, inflação e o líquido de cada mês (`invested`) vêm
  da API; o front monta o pedido (`form.ts`, campos como texto, saldo aceita "-") e refaz com debounce de 400 ms sobre o
  pedido em JSON (`keepPreviousData`), como o simulador de financiamentos. Gráficos em `components/charts.tsx` (comparar
  usa `--chart-1..3`, cor pela posição escolhida). Dinheiro por `useMoney`.
- **Entregas** (`features/deliveries`): chaves `['deliveries', ...]`; mutações invalidam o módulo e as notificações.
  Lista recarrega a cada 5 min com a tela aberta. Etapa, problema, dias em trânsito, parada e "chega hoje" sempre da API
  (`stage`, `problem`, `daysInTransit`, `stalledDays`, `arrivesToday`); textos e ícones das etapas em `labels.ts`
  (`STALL_DAYS` igual ao aviso da API). Foto por `ImagePicker shape="rect"`, enviada depois de salvar (`useDeliveryImage`).
  Link da transportadora só o que a API mandou (`http(s)`), nova aba, `noopener noreferrer`. CEP só pela API
  (`lookupCep`). Dialog de endereço aberto de dentro do de entrega fica **fora** do `<form>` (senão o submit sobe para o
  formulário de fora). `AddressList` serve à aba Endereços e ao `AddressesProfileCard` do perfil.
- **Veículos** (`features/vehicles`): chaves `['vehicles', ...]`; mutações invalidam o módulo, as notificações e
  `['finance']` (gasto vira lançamento). Ritmo, km de hoje, vencimentos (`due`), consumo, custo por km e totais **sempre da
  API**; o front só formata (`dueText`, `formatKm`). Papel por `canAct(role, ...)` só esconde botões (a API confere).
  Itens, revisões e documentos por `useCare` (ação tipada, devolve o detalhe). Situação (`StageBadge`) sempre com ícone e
  texto. FIPE só pela API (`useFipeBrands/Models/Years/Price`, `FipePicker` com filtro de modelos). "Lançar no meu
  financeiro" por `FinanceFields` + `finance-link.ts` (padrão: categoria Transporte; grupos só ao criar); formulários que o
  usam esperam as categorias carregarem (Select não mostra valor que chega depois). Comprovante por `shrinkPhoto` (1600 px,
  sem recorte), foto do veículo por `ImagePicker shape="rect"`. Gráfico de gasto empilhado com a paleta categórica do tema
  em ordem fixa por grupo (`GROUPS`, "Outros" em cinza), legenda na mesma ordem; consumo em linha com `--cat-yellow` (cor do módulo).
- **Admin, limites**: `LimitsCard` (aba Sistema) lê `useAdminLimits`; texto e unidade de cada chave em `LIMIT_LABEL`.
  Linha com `limit` nulo e `used` (Gemini por recurso) mostra só a contagem; o teto da IA é o `GEMINI_ALL`.
- **Arquitetura** (`features/architecture`): chaves `['architecture', ...]`; mutações invalidam o módulo e as
  notificações. Papel sempre da API (`canAct(role, 'EDIT')` só esconde botões). **Conversão no navegador**
  (`convert/convert.ts`, importado com `import()` só ao enviar; constantes e tipos em `convert/options.ts`): arquivos
  soltos ou `.zip` (`fflate`), loaders do three (texturas pelo nome via `LoadingManager.setURLModifier`, nunca de fora;
  espera as texturas terminarem contando `itemStart`/`itemEnd` do manager; `.dae` lido como texto e passado por
  `keepComponentNames`, senão o ColladaLoader troca "Porta"/"Cadeira" por `instance_N`), materiais viram `MeshStandardMaterial` dos dois lados, unidade/posição (chão em y = 0,
  centro em x/z = 0, metros), `GLTFExporter` (texturas até 2048 px) e gltf-transform (`dedup`, `prune`, `weld`, WebP no
  canvas, `meshopt` em `high`). O UV do SketchUp repete a textura fora de 0 a 1 e assim não comprime: `normalizeTexcoords`
  leva o UV de cada material para 0 a 1 e guarda a repetição em `KHR_texture_transform`. Nunca use `textureCompress` do gltf-transform: o `ndarray-pixels` é trocado por um stub no
  `vite.config.ts` (gera código com `new Function`, barrado pela CSP). Envio: reserva + `apiUpload` (GLB cru com
  progresso); download por `apiBinary` (com progresso). **Visualizador**: `viewer/ModelViewer.ts` (three.js puro, sem
  React; desenha só quando algo muda). Ao abrir, `viewer/optimize.ts` junta as malhas por tipo de peça e material e as
  arestas por cor (exportação do SketchUp traz dezenas de milhares de malhas: 20 mil chamadas de desenho viram ~100),
  guarda em cada vértice a peça de onde veio (`objectOf`, para a ficha) e acha a câmera salva no arquivo (vista inicial).
  Nomes vêm do JSON do GLB (`parser.json.nodes`; o loader tira pontos e barras). Tipo, nome e link por
  `viewer/categories.ts` (palavras no nome do componente; o `.dae` não leva as etiquetas do SketchUp); andares por
  `levels.ts` (pisos com parede em cima). Materiais por `materials.ts` (`MaterialTable`): variante = índice do material
  no GLB → cor/textura, modos realista/branca/raio-x e destaque; textura da biblioteca (`textures.ts`, desenhada no
  canvas, sem imagem de fora) usa o canal de UV 1 com projeção de caixa em metros (`ensureBoxUv`). Comparar desenha os
  dois lados com `setScissor` (outra versão é um segundo modelo sem colisão). Cômodos por raios logo acima das portas
  (`detectRoom`); luzes da noite = teto dos cômodos + as colocadas (até 16). Minimapa (`minimap.ts`) = corte das
  paredes a 1,2 m calculado da geometria, centrado em quem anda. Clique que não acha a maquete avisa (`onMiss`). Colisão e cliques num BVH do que está visível, montado no worker do
  `three-mesh-bvh` (`pickReady`; a tela não trava); raios com `raycastFirst` sem corte. Sol por `sun.ts`; sombra com
  `shadowSide = FrontSide`, senão a superfície de dois lados escurece inteira. Textura que o modelo pede e não veio
  (`LoadedModel.missing`) aparece como aviso no envio, com *Adicionar pasta/arquivos*; soltar pasta entra nas
  subpastas (`convert/dropped-files.ts`). Tela cheia = a página inteira (`documentElement`) com a maquete `fixed` por cima; sem a API de tela cheia
  (iPhone, ou recusada) a maquete ocupa a janela mesmo assim. Só a maquete em tela cheia escondia menus, diálogos e
  avisos (são desenhados no `body`). `ModelStage` monta as ferramentas (painéis e popovers em
  `components/stage/`) e serve também à prévia (sem `scene`) e ao link público (cena só para ver: `actions` só com
  `EDIT`); comandos de fora por `controlRef` (`pickTool`). Comentários, vistas e pins usam pontos em metros no espaço do GLB. Página pública
  `/maquete/:token` fica fora do `RequireAuth`.
- **Concursos** (`features/contests`): chaves `['contests', ...]`; mutações invalidam o módulo (`['tasks']` também ao criar as
  tarefas do plano). Resposta do item do simulado atualiza o cache direto (`setQueryData`), sem recarregar. Cronômetro: diferença
  entre o `now` da API e a hora em que a resposta chegou (`receivedAt`, gravado no `queryFn`), nunca só o relógio do aparelho.
  Resultado, aprovação, dificuldade, revisão e metas **sempre da API**; o front só mostra (a sugestão de pesos ao escolher um
  modelo no plano é só preenchimento). Texto da questão por `RichText` (⟦trecho⟧ sublinhado, sem HTML). `revealLocked`
  (questão num simulado em andamento): `QuestionDialog` esconde *Ver gabarito*, o link do gabarito oficial e a correção e mostra `LockedNotice` (cadeado + *Ir para o
  simulado*); na lista, `QuestionCard` com `mine.lockedAttemptId` troca *Responder*/*Ver gabarito* pelo mesmo aviso. Aba Base só para
  `user.admin` (a API confere de novo).
- **Escola** (`features/school`): chaves `['school', ...]`; mutações invalidam o módulo, `['tasks']` (avaliação vira
  tarefa) e `['notes']` (pasta da matéria). Média, parcial, situação, risco, índice, média por semestre, progresso e faltas
  **sempre da API**; o front só formata (`formatGrade`, `StatusBadge` com texto e tom por `statusTone`). **Importação**: o
  PDF do SIGAA é lido no navegador (`import/pdf-text.ts`, carregado com `import()` só ao escolher o arquivo; pdf.js
  `pdfjs-dist` em versão exata, worker por `?url` do próprio site, sem WebAssembly nem fontes) e remontado em linhas
  (itens agrupados por altura, colunas afastadas viram TAB) para o `parseSigaaHistory` (puro). A IA só recebe arquivos
  (`useReadWithAi`); os dois caminhos caem na mesma prévia (`usePreviewImport`, `dryRun` como query) antes de gravar.
  Tela inicial do SIGAA: `parseSigaaHome` (puro; horário pelo código da UFRN em `parseSchedule`) → `HomeImportDialog` com
  prévia pela API (`usePreviewHome`, `dryRun`; casar com as matérias é da API) e o que ficou marcado vai em `useImportHome`.
  "Para entregar" (`week` do `useSchool`, também no `SchoolCard` do Início) e o "entregue" da matéria por `useAssessmentDone`
  (com tarefa ligada a API já devolve o estado da tarefa). Prévia: prazo do título por `titleDeadline` (puro), matéria
  escolhida vai como `courseId` (ou o nome de uma turma nova), lembrete por atividade, `conflicts` da API nas turmas; botão
  "colar da área de transferência" (`navigator.clipboard.readText`, cai na caixa se o navegador negar). Abrir a matéria
  com `newsUnread` chama `useNewsSeen`. Histórico dos índices em `IndicesChart` (IRA em `--cat-orange`, MC tracejado em
  `--muted-foreground`, legenda e tooltip com todos).
  Colar notas: `parseSigaaGrades` (puro) acha a linha pela matrícula do vínculo e a matéria pelo código + semestre; sempre
  mostra o que leu antes de salvar. Texto colado e PDF nunca vão para a API. Página do SIGAA mudou? Ajuste o parser e
  confira com um histórico real (sem copiar dados pessoais para o repositório). Link da matéria só `http(s)`, nova aba,
  `noopener noreferrer` (`LinkButtons`). Pasta de notas: `useNoteFolder` e depois `/notas?pasta=<id>` (o `NotesBoard`
  abre na pasta por `initialFolderId`). Compromisso e grupo escolhidos nos formulários vêm de `useCommitments` e
  `useGroups` (o formulário só abre com eles carregados).
- **Retrospectiva** (`features/retrospective`, rota `/retrospectiva`, `?ano=`): chave `['retrospective', ano | 'current']`, só
  leitura. Todos os números vêm da API (`useRetrospective`); `blocks.ts` só escolhe texto, ícone e cor do módulo de cada
  bloco (a ordem é a do destaque: o primeiro vira o cartão grande) e o número grande nunca é dinheiro. Dinheiro dos detalhes
  por `useMoney` (`PageHeader hideValues`). Entrada dos cartões com `animate-in` + `motion-reduce:animate-none`. Imagem para
  compartilhar em `share-image.ts` (canvas 1080 x 1350, cores lidas das variáveis do tema, fonte Manrope já carregada;
  nada de serviço externo; com menos de 5 quadros eles crescem e centralizam, quadro sozinho na linha ocupa as 2 colunas) e
  `ShareDialog` (Web Share com arquivo quando `navigator.canShare` aceita, senão "Baixar imagem" é o botão principal; valores
  em reais e nomes só com "Incluir valores e nomes", travada com os valores ocultos; por padrão a imagem usa a legenda
  `anonymous` do bloco, sem categoria nem curso; nunca link público). Cartão no Início só de 1º de dezembro a 31
  de janeiro (`season.ts`, `featuredYear`; o x guarda o ano fechado no `localStorage`, volta no ano seguinte); fora disso
  pelo menu do usuário e pela ação rápida da busca. Não entra na sidebar.
- **Notificação nova**: tipo em `features/notifications/types.ts` + texto/link em `notification-content.tsx` + nome em
  `preferences.ts` (`TYPE_LABEL`, aparece nas preferências). `useReminderToasts` (no `AppLayout`) mostra `TASK_REMINDER`
  como toast quando as não lidas sobem (nunca os com `held`: chegaram no horário de silêncio).
- **Preferências de notificação** (`features/notifications`, rota `/notificacoes/preferencias`): chave
  `['notifications', 'settings']` (`useNotificationSettings`; salvar põe a resposta no cache e invalida `['notifications']`).
  Lista de tipos, módulo, trava (`lock`) e a prévia do resumo (`next`) **sempre da API**; o front só agrupa por módulo
  (`moduleMeta`/`moduleOrder`: nome de `MODULES`, ícone e cor do `nav-items.ts`; sem módulo = "Conta e sistema") e
  formata (`digestWhen`, no fuso da conta). Rascunho local na página (remontada por `dataUpdatedAt`), barra fixa embaixo
  com *Salvar*; *Restaurar padrão* com `AlertDialog`. Modo por tipo = `role="radiogroup"` com `input type="radio"` (teclado
  nativo; 44px no celular). Resumo aberto em `/notificacoes/resumo/:digestId` (`useDigest`, marca como lido ao abrir;
  `hoje`/`semana` usam `useDigestToday`/`useDigestWeek`, sem aviso). Partes, contagens, links e valores **sempre da API**
  (`DigestView.sections`, até 30 itens por parte com o `total`); o front só escolhe nome, ícone e cor (`SECTIONS` em
  `digest.ts`, espelho de `DigestSection`), link por `itemLink(kind)`, complemento por `itemDetail` e dia por `shortDay`.
  Cartão da parte: `DigestSectionCard` (contagem colada ao título; na semana, com linhas juntadas, "N no total"; `id` = a parte, para `/notificacoes/resumo/hoje#BILLS`; valor por `useMoney`, com
  "−" neutro e "a pagar" para leitor de tela em fixos e documentos por `isPayable`; a tela tem `hideValues`). Linha do item:
  no celular só o nome trunca e quando/valor vão numa 2ª linha pequena; no desktop coluna de quando `w-32`. Quando por
  `itemWhen` ("Vence hoje", "Vence dom. 27/12", horário, "Dia todo"). Semana: `groupWeek` (o que se repete em 2 dias ou mais
  uma vez só, "Todo dia às 19:00", em "Na semana toda"; o resto por dia, com cabeçalho). Gastos do recap com "−". Id que não
  é UUID (ou 400/404 da API) = "Resumo não encontrado."; seletor *Hoje*/*Próximos 7 dias* logo abaixo do título (posição
  fixa), período numa linha abaixo dele; o resumo de um aviso não repete a data. Texto do aviso
  (`notification-content.tsx`) por `partTexts`/`joinParts` (espelho de `PushTexts.partTexts`: até 3 partes e "mais N itens").
  Cartão **Seu dia** do Início: `DayDigestCard` (export default, `lazy` + `Suspense` no `HomePage`; aparece pelo layout do
  Início, item `DAY_DIGEST`; volta nulo com erro ou com `homeCard` falso no resumo). O interruptor das preferências grava o mesmo
  `DAY_DIGEST` (a página recarrega o `user` depois de salvar). Próximos itens só
  de agora em diante no fuso da conta (`timeZone` das preferências, relógio a cada minuto), com o ícone da parte; chips
  levam à parte (`#SEÇÃO`); vazio com *Escolher o que entra no resumo*; ação *Abrir* como os outros cartões.
  Preferências do resumo: `SummaryCard` (partes por `Checkbox`, só as com módulo visível por
  `sectionVisible`; `digestOff` sempre em ordem do enum para comparar o rascunho; dia da semana por `Select` de `WEEKDAYS`;
  prévias `next` e `nextWeekly` da API, e, com horário ou partes mudados, o texto "Salve para valer"; texto do cartão
  monta a lista só com as partes visíveis; `Select` com 44px no celular por `data-[size=default]:h-11` e itens `min-h-11`).
  Sino (`NotificationsSheet`): largura toda no celular e `max-w-sm` a partir de `sm` (classes com `data-[side=right]:` para
  vencer as do `sheet`). Entradas: botão *Preferências* no `NotificationsSheet`, `NotificationSettingsCard` no perfil e ação rápida da busca.
  Rótulo do modo no celular é o `short` de `MODES` (nome acessível = `label` no `aria-label` do radio; sem `truncate`);
  selecionado com fundo, borda `brand-border` e negrito. Fuso por `TimeZonePicker` (combobox com busca sobre
  `Intl.supportedValuesOf('timeZone')`; a API confere); *Restaurar padrão* mantém o fuso salvo. Sair com alterações não
  salvas: `useBlocker` + `AlertDialog` e `beforeunload`. Aviso com `held` mostra "Chegou no silêncio" no sino (neutro).
  `next.quiet`: o resumo cai no silêncio e `next.at` já é o fim dele. Módulo escondido: só o nome do aviso atenuado
  (`text-muted-foreground`; controles com contraste normal) + link `/perfil#modulos` (bloco Módulos do `MenuPreferences`).
- **Conta** (`features/account`): importar manda só `format/categories/recurring/transactions/taskLists/taskTags/tasks`
  (perfil, grupos, frequência, notas, financiamentos, arquitetura, Dev, integrações, simulações, entregas, veículos, carteira, preços, escola, concursos, preferências de notificação e cartões do Início do arquivo são registro; aceita `IMPORTABLE_FORMATS`, `@1` sem tarefas; exporta `@16`); sempre prévia (`dryRun`) antes de gravar; `REPLACE` exige confirmação explícita. Excluir
  conta: senha (ou Google, em conta sem senha) + "EXCLUIR", e depois `logout()` (limpa o estado local).
- **Abas com muitos itens**: `components/ScrollTabsList` (com o `value` da aba) no lugar do `TabsList`: rola dentro da
  faixa no celular (a página não ganha rolagem lateral) e mantém a aba ativa à vista.
- **Cabeçalho que não espreme**: o `PageHeader` quebra linha (`flex-wrap`, título com `sm:basis-72`) e os botões descem
  inteiros quando não cabem ao lado do título; não force o título a encolher.
- **Menu do cartão**: no celular o ⋮ abre `ActionSheet`; a partir de `lg` (`useIsMobile`) use `DropdownMenu` com `modal={false}`
  (ex.: cartões da Frequência).
- **Ações do cabeçalho**: muitas ações? Marque as menos usadas como `secondary` (vão para o ⋮ no desktop). Excluir
  leva `destructive` (vermelho no menu).
- **Fixos**: vigência e valor do mês sempre por `features/finance/fixed.ts` (`isActiveIn`, `valueIn`).
- **Preços** (`features/prices`): chaves `['prices', ...]` (mutações também recarregam `['planning']`). Menor preço,
  variação, estatísticas e avisos **sempre da API**; o front só formata (`formatChange`, `ChangeBadge`). O botão do navegador
  (`bookmarkletCode`) só lê a página da loja e abre `/precos/capturar`, onde a pessoa confirma; o `href` com `javascript:`
  é posto no elemento (o React bloqueia no JSX).
- **Entregas, passos à mão**: `status` já vem com os passos (o front não junta); `events` traz `manual`/`id` para apagar.
  Transportadora escolhida pela lista `CARRIERS` (espelho de `DeliveryCarrier`).
- **Busca**: a geral é a paleta (`features/search`, aberta por `useSearch().openSearch()`, Ctrl K ou "/"); resultados,
  relevância e soma vêm da API, o front só monta seções, teclado e prévia. Lista nova com busca: `ListSearch` +
  `useListSearch()` (guarda em `?busca=`, para a paleta abrir a lista filtrada) e, se a lista vem toda, `matchesSearch` de
  `lib/search-text.ts`; paginada na API, mande `q`. Destaque com `Highlight`; sem resultado, `NoMatches`. Recentes só em
  `recent.ts` (apagados em `clearSession`). Novo `SearchKind` na API = entrada em `kinds.ts`.
- **Carteira** (`features/finance/wallet`): chaves `['finance', 'wallet', ...]` e `['finance', 'groups', groupId, 'cards']`
  (qualquer mutação do financeiro recarrega: lançamento muda a fatura). Totais, situação, previsão, média, meta, limite e
  saldos **sempre da API**; o front só formata (`invoiceHint`, `STATUS` com ícone e texto). `cycle.ts` (espelho de
  `CardCycle`) só sugere o mês no `TransactionDialog` e mostra "vai para a fatura de..." no lançamento rápido; a API decide.
  Aviso de compra colado é lido só no front (`notification.ts`, `parsePurchase`) e nunca vai para a API; sempre mostrar os
  campos antes de salvar. Cartão desenhado (`CardFace`) com a cor do usuário e texto branco sobre gradiente escurecido.
  Importação: `matchLaunched` casa linha com lançamento feito à mão (não conferido) e o plano manda `checks` em vez de criar;
  "já importado" só considera lançamentos conferidos ou vindos de documento; `MatchNote` explica e deixa desfazer.
  Lista de lançamentos mostra o ícone de conferido (`checked`).
- **Bancos**: catálogo em `lib/banks.ts` (espelha `Bank.java`; `matchBank` reconhece o banco em texto livre, como nomes
  do Banco Central). Mostrar: `components/bank/BankLogo` (`BankLogo`; `BankBadge` com nome; `BankMark` só logo, em linha sem espaço; coluna *Banco* só em `xl`); escolher: `BankSelect` (só a lista) e
  `BankField` (lista + conta ou cartão + nome em outro banco; `bankSchema` no Zod). Logos em `assets/banks/<code>.svg`,
  empacotados pelo Vite (CSP), sempre com o nome em texto ao lado. Banco novo = código em `Bank.java`, entrada em
  `BANKS` e o SVG (sem script e com `viewBox`). Filtro: `BankFilterSelect` + `toBankFilter` em `bank-filter.ts` (`chave` ou `chave|CARD`, na
  URL como `?banco=`); lote: `useSelection` + `BankAssignBar`. Totais por banco só da API (`useBankOverview`,
  `useSummary(month, filtro)`); gráfico `BankHistoryChart` com a cor presa à ordem das chaves, não ao valor.
- **Importação pelo site**: tudo a partir de `useImportDraft` (revisão aberta, confere a cada 4 s enquanto lê): `RUNNING`
  mostra a leitura, `FAILED` o motivo, `REVIEW` a prévia (`ImportReview`, remontada por `draft.id`). Rascunho **sempre na API**
  (`useDraftAutosave`, 1 s depois da última edição, ao sair da tela e ao esconder a aba), nunca em `localStorage`: é dado
  financeiro. Autosave fora do `useFinanceMutation`, senão recarrega o módulo a cada edição. Avisos do envio ficam no hook
  (`useSendDocuments`), pois a pessoa pode sair no meio. `useImportWatcher` (no `AppLayout`) recarrega as notificações quando a
  leitura termina e o toast vem de `useReminderToasts`, para aparecer uma vez só. Limites sempre da API (`useImportAssistant`).
- **Importação por IA**: o formato `lifepedia/transactions@4` é um contrato com prompts que o usuário já copiou.
  Mudou `ImportPrompt.java` na API? Mantenha `import/parse.ts` compatível (ou crie `@5` aceitando todos; `@1` só tem
  `description`, `@2` não tem `source`/`invoiceMonth`, `@3` não tem `bank`). Prompt único para extrato e fatura: cada linha tem `source`;
  item de fatura conta no `invoiceMonth`. Conta ou cartão sai da origem (`rowBank`); trocar o banco na prévia sempre por `withBank`. Trocar a origem na prévia sempre por `withSource` (recalcula o `month`). `descriptionOficial` → `originalDescription`: só leitura na revisão (`OriginalDescription`) e no
  lançamento; só `descriptionNormal` (a `description`) é editável.
- **Formulários**: React Hook Form + Zod; campos do form como string e conversão no submit
  (`parseAmount` aceita `1.234,56`). Use `Field`/`FieldLabel`/`FieldError` do shadcn.
- **Formatação**: sempre `lib/format.ts` (`formatCurrency`, `formatMonth`, `formatDate`...). Datas `yyyy-MM-dd`
  são tratadas como texto para evitar bug de fuso.
- **Ocultar valores** (`lib/hide-values.ts`): dinheiro na tela sempre por `const { formatCurrency } = useMoney()`
  (ou `Money`), que vira `R$ ••••` com o olhinho ligado; `formatCurrency` direto de `lib/format` só fora da tela (ex.:
  prompt da IA; campo de formulário usa `amountToInput`). Preferência lembrada no `localStorage` (só ligado/desligado).
  Botão: `HideValuesButton` no `TopBar` e `PageHeader hideValues` nas telas com dinheiro (financeiro, abas de dinheiro
  do grupo). Tela nova com valores? Use `useMoney` e passe `hideValues`.
- **Tema e cores** ("Sóbrio Elétrico"; tokens em `src/index.css`, `:root` = claro, `.dark` = escuro, todos com contraste AA
  como texto onde viram texto):
  - **Base**: `background`, `card`/`popover`, `muted`/`accent` (superfície elevada e hover), `border`, `input`, `track`
    (trilho de barras de progresso, `bg-track`), `sidebar-*`. Fonte Manrope; números com `tabular-nums`. Ligaduras e alternativas contextuais desligadas no `body`
    (`index.css`): a Manrope trocaria "(c)" por "©" em texto da pessoa (questões, notas, chat); não religue em texto de usuário.
  - **Roxo só para marca, botão principal, foco e item ativo**: `primary` (#7C3AED, texto branco), `ring` e `brand`
    (destaque: ícone ativo, foco, raio), `brand-text` (links e texto ativo), `brand-soft`/`brand-soft-foreground` (aba
    escolhida, seleção), `brand-border`, `sidebar-active` (fundo do item ativo do menu, com bolinha `bg-brand`). Link do
    `Button`/`Badge` e aba ativa do `TabsList` ganham o roxo por regras em `index.css` (sem mexer em `components/ui`).
  - **Status** (reservados, sempre com ícone ou texto): `income` (ganho, acerto, feito, Fácil), `expense`/`destructive`
    (perda, erro, atrasado, Difícil), `warning` (atenção, revisar, Média) e `data` (azul da paleta, `cat-blue` no claro e
    `#93C5FD` no escuro: só totais e indicadores neutros e módulos azuis; dentro de um módulo de outra cor use a cor do módulo
    ou neutro, ex.: Concursos rosa, Escola laranja, Financeiro turquesa). Livre, zero e "ok" sem significado = neutro. Chip de
    status = fundo com ~15% de alfa + texto `text-income-text`/`text-expense`/`text-warning-text` (as versões `-text`
    passam AA sobre o fundo tingido no claro). Verde e vermelho se confundem para quem tem daltonismo: valor sempre com
    sinal `+`/`−` (`Money` com `type`), ícone de seta (`TypeIcon`) e, nos gráficos, ganho à esquerda e perda à direita com
    legenda. Saldo negativo: `text-destructive`. Tarefa/hábito feito usa `bg-income`.
  - **Paleta categórica** (6 cores, ordem fixa, nunca uma 7ª: o que sobra vira cinza/"Outros"): `cat-blue`, `cat-orange`,
    `cat-pink`, `cat-teal`, `cat-yellow`, `cat-gray` (marca: barras, bolinhas, ícones, fatias) e `cat-*-text` (texto de
    chip). Classes prontas por cor em `lib/tones.ts` (`TONE_CLASS[tone].icon | text | soft | chip | mark | subIcon`); use-as em
    vez de montar a classe. **Ícone x texto**: ícone usa `cat-*-icon` (no claro a cor da marca, >= 3:1 no branco e no
    `#F5F5F7`; amarelo vira `#A16207` e rosa `#BE185D`; no escuro = texto de chip); texto usa `cat-*-text` (AA). Texto sobre
    fundo de status sólido (`bg-income`, `bg-expense`, `bg-warning`) é `text-background`, nunca branco. Gráficos: `--chart-1..5` = azul, laranja, rosa, turquesa e amarelo; sem eixo duplo; legenda sempre.
  - **Cor do módulo**: campo `tone` do item em `nav-items.ts` (o subitem só leva `tone` quando difere do item) e
    `navStyle(to)` para achar ícone + cor de um caminho (títulos dos cartões do Início). Mapa: Financeiro, Financiamentos
    e Preços = turquesa; Tarefas, Agenda, Frequência e Dev = azul; Notas, Entregas, Veículos e Arquitetura = amarelo;
    Escola = laranja; Concursos (subitem da Escola), Grupos e Amigos = rosa; Integrações = cinza; Início sem cor (roxo
    quando ativo). Nunca roxo nem cor de status para módulo. `StatCard` aceita `accent` (cor do módulo no chip do ícone
    dos indicadores `data`).
  - **Regra**: cor **sempre** junto de nome ou ícone, nunca sozinha.
  - **Prioridade da tarefa** (`PRIORITY_COLOR` em `tasks/dates.ts`): baixa `cat-blue`, média `cat-yellow`, alta `expense`
    (vermelho de status, como no mockup de tarefas). Sempre com o rótulo: bandeira + "Baixa/Média/Alta" na `TaskRow`, `title` +
    `sr-only` na `WeekView` e no nome acessível do check.
  - **Seleção** (aba ativa, segmentado Dia/Semana, Visual/Markdown, Faculdade/Concursos, prioridade e etiquetas no
    diálogo): `bg-brand-soft text-brand-soft-foreground` (+ `border-brand-border` em pílulas). Folha de respostas do
    simulado: respondida em `brand-soft`, atual em `primary`, marcada para voltar com borda `warning` e legenda.
  - **Desvios do design system** (contraste): `--accent` no escuro = `#1F1F24` (igual a `muted`, hover visível no
    `#131316`); textos de chip laranja/turquesa/amarelo mais escuros no claro; `warning-text`/`income-text` para texto;
    rótulo de grupo do menu (`--sidebar-label`), skeleton (`--skeleton`) e borda do `Checkbox` desmarcado e
    trilho do `Switch` desligado (`--control-border`: `#7A7A84` no claro, `#70707A` no escuro, >= 3:1 no cartão e no fundo; o
    `--input` global fica como está para não escurecer os campos) por regra em `index.css`, sem mexer em `components/ui`; avisos do sonner com as
    cores de status por variáveis em `index.css` e abaixo da barra do topo (`offset` no `main.tsx`).
  - **Cores do usuário** (categorias, etiquetas, listas, matérias): dado salvo no banco, nunca sobrescreva. Use-as em
    marcas (bolinha, barras) e, como etiqueta, só por `colorChipStyle(cor)` de `lib/colors.ts` (fundo com alfa + texto
    puxado para `--foreground`, legível nos dois temas); nunca a cor pura como texto. `CategoryBadge chip` nas tabelas,
    etiquetas da tarefa em chip, ícone da linha de lançamento no celular com a cor da categoria (`EntryListItem color`,
    o valor segue verde/vermelho). O seletor só sugere as 6 cores da paleta; cor antiga ou "Outra" continua valendo.
    Cores padrão da API (categorias novas, etiqueta de Concursos rosa, tarefa da Escola laranja) usam os hex de
    `CATEGORY_SWATCHES`; dados existentes não mudam.
- **Navegação**: só em `components/layout/nav-items.ts` (seção → item com ícone e `tone` → subitens, todos com `icon`;
  `dynamic` para subitens da API, em `use-dynamic-links.ts`; subitem de grupo leva `group` e mostra a foto + alfinete).
  Grupos na sidebar = `useGroupShortcuts` (`/api/groups/shortcuts`, ordem da API); o `MutationCache` do `main.tsx`
  invalida `['groups', 'shortcuts']` após qualquer mutação (atividade de grupo vem de todo módulo; mutação com
  `meta.skipShortcuts`, como excluir a conta, não recarrega). A sidebar (`AppSidebar`) é fixa a partir de `lg` (o `useIsMobile` de
  `hooks/use-mobile.ts` foi ajustado para 1024px) e gaveta abaixo disso. Com a sidebar aberta o conteúdo perde
  256px: grades de 4 colunas só em `xl`. Coisa que precisa existir com a gaveta fechada (notificações, toasts)
  fica no `AppLayout`, não dentro da sidebar.
  Rolagem: `ScrollReset` (no `AppLayout`) vai ao topo quando o caminho muda (ou ao `#id`, esperando a tela montar, ex.:
  `/perfil#modulos`, também ao abrir o app direto nesse link); voltar/avançar ficam com o navegador. Não use o
  `ScrollRestoration` do React Router: com a chave padrão ele sobe a página a cada `?aba=`/`?mes=`. `PageHeader` com uma
  única ação: sem `secondary` vira atalho (contorno) no celular; `secondary` (ex.: *Desfazer amizade*) vai para o ⋮
  (`ActionSheet`, com o vermelho de `destructive`).
  Item com `module` some quando a pessoa o esconde no perfil (`visibleSections` + `useHiddenModules`; o Início esconde
  os cartões do módulo e não busca os dados dele). Formato da sidebar vem da conta (`preferences.sidebarIcons` no
  `defaultOpen` do `SidebarProvider`; o cookie `sidebar_state` não é mais lido): Ctrl+B e a borda trocam só até
  recarregar; o perfil (`MenuPreferences`) grava e aplica na hora.
- **PWA**: manifest e ícones em `public/`; `public/sw.js` só guarda a página offline (`offline.html`/`offline.js`).
  Nunca ponha em cache resposta de `/api` nem telas. Mudou algo que o service worker guarda? Troque o nome do
  `CACHE` (o antigo é apagado ao ativar). Instalar app, cor da barra e recarga após deploy em `lib/pwa.ts`. Atalhos do
  manifest abrem formulários por parâmetro (`/tarefas?nova=1`, `/financeiro?novo=1`): mantenha essas rotas.
  O service worker só é registrado no build; teste no container.
  **Push**: tudo em `features/notifications/push.ts` (`useDevicePush`: estado do aparelho, ativar/desativar, religar
  ao abrir o app com `auto`); nunca chame `pushManager` em outro lugar. O `sw.js` manda `{type: 'push'}` (invalida
  notificações e não lidas do chat) e `{type: 'navigate', url}` (o `main.tsx` navega pelo router) para as telas
  abertas. Texto do push vem pronto da API (`PushTexts`): notificação nova precisa de texto lá também.
- **Mobile**: teste em 375px (e confira 320px). Sem scroll horizontal na página.
  - Campo editável com fonte de 16px no celular (`text-base md:text-sm`): menor que isso o iPhone dá zoom ao focar.
  - Alvo de toque pequeno (check, alça, chevron): amplie a área com `relative after:absolute after:-inset-2` sem mudar
    o visual (ver `TaskRow`).
  - Linha com nome + data/status: só o nome trunca (`min-w-0` + `truncate` no texto, como `CategoryBadge`); data e
    status ficam inteiros.
  - Ações de página: sempre via `PageHeader` (`actions` com uma `primary`; `toolbar` para filtros como o mês).
    Não coloque botões soltos no cabeçalho.
  - Listas: tabela a partir de `md`; abaixo disso lista com `EntryListItem` (ou card) e `⋮` abrindo `ActionSheet`.
  - Formulário por item no mobile: `Drawer` com rascunho local; remonte com `key` a cada abertura (ver `ImportRowSheet`).
  - `ActionSheet` executa a ação depois de fechar; mantenha o item selecionado no estado durante o fechamento
    (`{ open, item }`) e use dialogs controlados (ex.: `ConfirmDelete` com `open`).
  - Animações com `transition-*` do Tailwind e sempre com `motion-reduce:transition-none`.
- Textos de UI em pt-BR. Estados vazios sempre com uma ação (botão para cadastrar).

## Verificação

```bash
npm run build && npm run lint && npm test
```

O CI (`.github/workflows/web.yml`) roda os três quando muda código em `lifepedia-web/` (só `.md` não dispara).

**Testes** (Vitest, `npm test`): só funções puras (`lib/`, utilitários e regras das features), em `<arquivo>.test.ts` ao
lado do arquivo testado. Sem teste de componente nem de tela; o que depende de API se valida no navegador.

Para testar no navegador: API no ar (compose da raiz) + `npm run dev`.
