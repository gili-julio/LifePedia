# lifepedia-web

Front web do [LifePedia](../README.md). React 19 · TypeScript · Vite · Tailwind CSS v4 · shadcn/ui ·
React Router · TanStack Query · React Hook Form + Zod · Recharts · dnd-kit (arrastar para ordenar).

**Visual** (tema "Sóbrio Elétrico"): shadcn no estilo `radix-maia` (cantos arredondados, botões em pílula), fonte
Manrope, tema escuro (preto com roxo) e claro (branco com roxo); logo = raio no quadrado roxo. **Roxo só para marca,
botão principal, foco e item ativo** (fundo roxo suave + bolinha no menu). Status com significado fixo: **verde =
ganho/feito**, **vermelho = perda/erro**, **âmbar = atenção**, **azul = totais e indicadores**. Cada módulo e categoria
usa uma das 6 cores da **paleta categórica** (azul, laranja, rosa, turquesa, amarelo e cinza para "Outros"), sempre junto
de nome ou ícone: Finanças turquesa, Tarefas azul, Notas amarelo, Escola laranja, Concursos rosa (mapa completo e tokens
no [`AGENTS.md`](AGENTS.md), seção **Tema e cores**). Cards de totais são neutros, com o chip do ícone colorido e o valor em
verde/vermelho só quando é ganho ou perda. Todo valor leva sinal `+`/`−` e seta, para não depender só da cor.

## Rodando

```bash
npm install
npm run dev       # http://localhost:5173 — /api é repassado para http://localhost:8080
npm run build     # typecheck + build de produção em dist/
npm run lint      # oxlint
npm test          # Vitest (funções puras, *.test.ts ao lado do arquivo)
```

A API precisa estar no ar (veja o [README da raiz](../README.md)). Para apontar o proxy para outro endereço:
`API_PROXY_TARGET=http://outro-host:8080 npm run dev`.

O servidor de desenvolvimento escuta só em `127.0.0.1` (ninguém da rede acessa). Para testar no celular na mesma rede,
rode `npm run dev -- --host` só enquanto testa.

No container (`docker compose up -d --build` na raiz), um nginx **sem root** serve o build em http://localhost:3080,
faz o proxy de `/api` para o serviço `api` e envia os cabeçalhos de segurança (CSP, `X-Frame-Options`, HSTS de 1 ano
sem `includeSubDomains`, que o navegador ignora em `http://localhost`, etc.).
Atrás do proxy do Coolify, pega o IP real do cliente (`real_ip`, só de rede privada) e repassa o protocolo HTTPS.

## App instalável (PWA)

O site instala como app no celular e no desktop (Chrome, Edge, Android; no iPhone/iPad pelo Safari):

- `public/manifest.webmanifest`: nome, cores, ícones (`icon-192/512.png`, `icon-maskable-512.png`,
  `apple-touch-icon.png` e `badge-96.png` monocromático, todos gerados do raio do `favicon.svg` com o `sharp` que já vem
  nas dependências) e **atalhos** do ícone: *Nova tarefa* (`/tarefas?nova=1`),
  *Novo lançamento* (`/financeiro?novo=1`) e *Agenda*.
- `public/sw.js`: service worker registrado só no build (`lib/pwa.ts` → `setupPwa`). Guarda **apenas** a página
  `offline.html` ("Sem conexão", volta sozinha quando a internet volta). Nada da API nem das telas fica em cache.
- **Instalar app** no menu do usuário: usa o convite do navegador (`beforeinstallprompt`); no iPhone/iPad abre o
  passo a passo (*Compartilhar → Adicionar à Tela de Início*). Some quando já está instalado.
- **Notificações push**: *Meu perfil → Notificações no aparelho* (`PushCard`) pede a permissão, inscreve no
  `pushManager` com a chave VAPID da API e manda a inscrição (`/api/push/subscription`). Ao abrir o app, a inscrição
  existente é religada à sessão (`useDevicePush` no `AppLayout`). O `sw.js` mostra a notificação (só se o app não
  está em foco; com ele em foco só avisa a tela, que atualiza notificações e não lidas) e, ao tocar, abre a tela sem
  recarregar. iPhone/iPad: só no app instalado (iOS 16.4+). No `npm run dev` não há service worker.
- Barra do sistema com a cor do tema escolhido (`ThemeColor`). Depois de um deploy, a tela aberta há tempo que
  tenta carregar um arquivo que não existe mais recarrega uma vez (`vite:preloadError`).
- Precisa de HTTPS (em produção o Traefik do Coolify) ou `localhost`. No `npm run dev` o service worker não é
  registrado; teste com o container (http://localhost:3080).

**Sessão**: o login é guardado pela API num cookie HttpOnly — o front não lê nem guarda token. Ao abrir o app,
`AuthProvider` chama `/api/users/me` para saber se há sessão.

## Telas

| Rota | Tela |
|---|---|
| `/privacidade`, `/termos` | Política de privacidade e Termos de uso (LGPD), públicas, com ou sem sessão |
| `/login`, `/cadastro` | Autenticação (cadastro pede o @username e o aceite dos termos, com links que abrem em outra aba). Login com **Lembrar de mim** (sessão de 30 dias) e, nos dois, **botão do Google** (só aparece com `GOOGLE_CLIENT_ID` na API; conta nova pelo Google vai direto ao perfil escolher o @) |
| `/` | **Início** (logo no topo; botão **Editar Início**, que abre `/?editar=1`: arrastar pela alça ou setas para mudar a ordem, ligar/desligar cada cartão, cartão de módulo escondido travado com link para o perfil, *Restaurar padrão*, *Cancelar*/*Salvar* numa barra fixa embaixo e aviso ao sair ou cancelar sem salvar; vale para a conta; cartões aparecem na ordem salva, sem preencher buracos, e só na ordem padrão a grade fecha os espaços): cartão **Seu ano no LifePedia** de 1º de dezembro a 31 de janeiro (leva à retrospectiva; o x fecha até o ano seguinte), cartão **Seu dia** (carregado sob demanda; contagem de cada parte do resumo com a cor do módulo, os próximos 3 horários de agora em diante com o ícone de cada parte, chips que levam à parte e *Abrir*; some quando desligado nas preferências ou no *Editar Início*, sem piscar), tarefas de hoje e atrasadas (até 5, abrem a tarefa), hábitos com a sequência, **frequência** (faltas/limite de cada compromisso e dias pendentes), **financiamentos** (próximas parcelas com a sua parte e % quitado), **notas** (fixadas e editadas por último), **escola** (só com prova ou trabalho atrasado ou dos próximos 7 dias, com o "entregue"), **concursos** (só depois de começar: questões de hoje contra a meta, revisões do dia, dias para a prova e continuar simulado), o mês no financeiro (entradas, saídas, saldo), **entregas** (só com alguma a caminho: as que chegam hoje, taxa pendente e problemas), **veículos** (só com manutenção, revisão ou documento perto de vencer ou vencido), **preços** (só com algum item acompanhado: itens no alvo e os que mais mudaram, com o menor preço; todos pausados ou sem preço ainda mostra o aviso e *Ver itens*), **arquitetura** (só com algum projeto: 3 mexidos por último, seus e compartilhados, com a versão), **contas ligadas** e **Mudanças recentes no sistema** (linha do tempo com as 3 últimas, badges das áreas, "Novo" por 7 dias, tocar expande o detalhe) |
| `/novidades` | Todas as mudanças do sistema (mesma linha do tempo) |
| `/retrospectiva` | **Retrospectiva do ano** (`?ano=`; seletor quando a conta tem mais de um ano): abertura "Seu ano no LifePedia", **destaque do ano** e um cartão por módulo usado e visível (número grande, detalhes, tarefas por mês, maiores gastos); **Compartilhar imagem** (gerada no aparelho; compartilhar do sistema ou baixar; valores em reais e nomes de categoria e curso só se ligar "Incluir valores e nomes"). Também pelo menu do usuário e pela busca |
| `/notificacoes/preferencias` | **Preferências de notificações** (pelo sino, por *Meu perfil* e pela busca): **Resumo** (horário; o que entra no resumo do dia, uma caixa por parte com o ícone e a cor do módulo, só as de módulos visíveis; prévia do próximo, ex.: "amanhã às 08:00, com tarefas, contas e fixos do dia e 3 avisos guardados"; **Resumo da semana** liga/desliga e dia da semana, com a prévia do próximo; cartão **Seu dia** no Início liga/desliga, com link para *Editar Início*; links para ver o dia e os próximos 7 dias agora), **Horário de silêncio** (liga/desliga, começo e fim, pode atravessar a meia-noite; **fuso** escolhido numa lista com busca ou com *Usar o fuso deste aparelho*; a prévia avisa quando o resumo cai no silêncio) e **Avisos por módulo** (cartão com a cor do módulo; cada tipo com *Na hora*, *Só no resumo* ou *Desligado*; avisos de conta e da administração travados em "Sempre na hora"; módulo escondido avisa que não manda nada, fica atenuado e leva à seção Menu do perfil); *Restaurar padrão* (com confirmação; não muda o fuso) e *Salvar* na barra de baixo; sair com alterações não salvas pede confirmação |
| `/notificacoes/resumo/:digestId` | **Seu dia** / **Sua semana**: um cartão por parte com a cor do módulo (tarefas, hábitos, agenda e compromissos, contas e fixos, entregas, Escola, veículos), cada item com dia/horário ("Vence hoje", "Vence dom. 27/12"), complemento e link para a tela de onde veio; valores só nos fixos e documentos, com "−" e sempre com o *ocultar valores*; na semana, itens por dia e o que se repete uma vez só ("Todo dia às 19:00"), **Semana que passou** (tarefas, hábitos, questões, notas e gastos contra o mês) e **Vem aí**; depois os **avisos guardados** por módulo, cada um com **Ver** (abre a tela e marca como lido); abrir o do aviso marca como lido. `hoje` e `semana` no lugar do id mostram o dia de hoje e os próximos 7 dias sem gerar aviso (com o seletor *Hoje* / *Próximos 7 dias*; também pela busca) |
| `/perfil` | Meu perfil: foto (envia ao confirmar o recorte), nome e @username (conta sem dado obrigatório é trazida para cá com um aviso); **Conta Google** (vincular com o botão do Google ou desvincular; conta sem senha não desvincula); **Senha e aparelhos** (trocar a senha com a atual ou criar uma confirmando pelo Google; quantos outros aparelhos estão conectados e *Sair dos outros aparelhos*, com confirmação); **Notificações no aparelho** (ativar/desativar o push neste aparelho); **Preferências de notificações** (resumo do que está ligado e atalho para `/notificacoes/preferencias`); **Menu** (formato no computador: completo ou só ícones; ligar/desligar módulos, que somem do menu e do Início e param de mandar avisos; vale para a conta); **Integrações** (quantas contas ligadas, atalho para a central); **Endereços de entrega** (os mesmos da página de Entregas; some se o módulo estiver escondido); **Meus dados** (exportar .json/.xlsx, importar com prévia *Somar*/*Substituir*) e **Excluir conta** (prévia por grupo, baixar dados, senha ou confirmação pelo Google + EXCLUIR) |
| `/admin` | **Administração** (só admin; *Dashboard* no menu do perfil; `?aba=usuarios\|avisos\|auditoria\|sistema`): visão geral (cards, cadastros por dia/semana, IA da importação, uso por módulo), usuários (busca, filtro, ordem, toggle de admin com confirmação, detalhe com bloquear e encerrar sessões), avisos (faixa no topo e notificação em massa), auditoria e sistema (com **Limites dos serviços**: cota do 17TRACK, consultas da FIPE no dia, IA por dia (total de todos os recursos contra o limite e a contagem de cada um) e pessoas no Google Agenda, aviso a partir de 80%) |
| `/dev` | **Dev**: aviso de conta que parou de sincronizar; aviso **Sem anotações hoje ainda** (com atalho para a aba Reports de cada projeto); **Hoje no dev** (reuniões de hoje com *Entrar* na chamada, revisões pedidas a você, seus MRs abertos, pipelines quebradas e suas issues com a raia e os dias nela); **Projetos** (card inteiro clicável: cor, contagens, *Anotado hoje*); **Atividade** de 12 semanas (mapa de calor por dia com os números ao passar o mouse ou focar, somas e por projeto). Ações: *Novo projeto* (nome, cor, descrição, atalhos com tipo e a conta Google das reuniões), *Resumo do daily* (IA: ontem, hoje, bloqueios, copiar), *Integrações* |
| `/dev/:id` | Projeto (`?aba=geral\|quadro\|reports\|repositorios\|reunioes`, `?dia=` na aba Reports): atalhos; **Visão geral** (seus MRs, para revisar, suas issues com selo da raia e dias, branch principal, atividade); **Quadro** (uma coluna por raia acompanhada, issues com os dias e *Participando*); **Reports** (calendário com ponto nos dias anotados, anotação do dia com *Sugerir do dia*, lista do mês); **Repositórios** (conta, última sincronização, regras: issues viram tarefas, concluir fecha a issue, etiqueta quando o MR abre e quando é aceito, etiquetas que saem, raias acompanhadas em ordem com limite de dias; *Ligar repositório* com busca na conta); **Reuniões** dos próximos 7 dias. Editar e excluir |
| `/entregas` | **Entregas** (`?aba=andamento\|entregues\|enderecos`; `?nova=1` abre a nova): cartões com foto, nome, código, transportadora, **barra de etapas**, último evento, previsão e selos (*Chega hoje*, *Aguardando pagamento*, problema, *Parada há X dias*, grupo); **Histórico** (entregues depois de 7 dias e arquivadas); **Endereços** (CEP preenche rua, bairro, cidade e UF; padrão). *Nova entrega*: código, nome, foto, endereço (ou *Novo*) e grupo |
| `/entregas/:id` | Entrega: foto, código (copiar), link da transportadora, etapas, previsão ou data da entrega, tempo em trânsito, última novidade, origem; alerta de **taxa** (com link) e de **parada**; **histórico do rastreio** (linha do tempo); endereço (completo só para o dono; no grupo, apelido e cidade). Ações: *Atualizar agora*, *Editar*, *Arquivar*/*Voltar para em andamento*, *Excluir* (só o dono) |
| `/veiculos` | **Veículos** (`?novo=1` abre o cadastro): cartões com foto, nome, marca/modelo/ano, placa, km de hoje, valor da FIPE, próximo vencimento com a situação (*Em dia*, *Chegando*, *Passou da hora*, sempre com ícone e texto); **compartilhados com você** (com o dono e a permissão) e **arquivados**. Cadastro: tipo, apelido, **Tabela FIPE** (marca, modelo com filtro, ano; preenche marca/modelo/ano e mostra o valor), placa, cor, combustível, tanque, km atual, tabela sugerida de manutenção e foto |
| `/veiculos/:id` | Veículo (`?aba=resumo\|gastos\|manutencao\|documentos\|km`): km de hoje estimado, última leitura, ritmo e FIPE; **Resumo** (próximos vencimentos, gasto total, custo por km, consumo médio, preço médio do litro, gráficos de **gasto por mês** empilhado por grupo e **consumo km/l**, período 3 a 24 meses); **Gastos** (lista com quem lançou, km, litros, preço do litro, comprovante, *No financeiro*; editar só os seus); **Manutenção** (itens com intervalo, última vez e previsão, *Feito*, *Tabela sugerida*; revisões com *Montar plano* e *Feita* marcando os itens trocados; histórico); **Documentos** (vencimento e *Pago/renovado*); **Km** (leituras). Ações conforme a permissão: *Atualizar km*, *Abastecer*, *Lançar gasto*, *Editar*, *Atualizar valor da FIPE*, *Compartilhar*, *Arquivar*, *Excluir* ou *Sair do compartilhamento* |
| `/integracoes` | **Integrações**: um cartão por serviço (Google Agenda, GitLab, GitHub, Duolingo) com o que você ganha, *Como conectar* (passo a passo) e as contas ligadas (situação, última sincronização, onde é usada, token vencendo, ofensiva do Duolingo). Por conta: *Sincronizar agora*, *Apelido e cor*, *Trocar token*/*Reconectar*, *Histórico* e *Desligar*. *Conectar*: token (GitLab com endereço da empresa opcional, GitHub), usuário (Duolingo) ou *Continuar no Google*; a volta do Google traz `?conectado=`/`?erro=` (aviso e some da URL) |
| `/arquitetura` | **Arquitetura**: meus projetos (capa, versão atual, espaço usado) e os compartilhados comigo (papel e de quem/grupo); criar projeto |
| `/arquitetura/:id` | Projeto (`?aba=versoes\|anexos`, `?versao=<id>`): **Maquete** 3D com girar/zoom, **caminhar** (W A S D e arrastar; joystick no celular; **fantasma** com G atravessa paredes e sobe/desce com E/Q; **minimapa** da planta em volta, toque para ir; Esc sai), **medir**, **detalhes da peça** (nome, tipo, medidas, material e link do nome), **acabamentos** (paleta dos materiais, cor ou textura da biblioteca, variantes salvas por quem edita), **cômodos** (marcar tocando no piso: área e contorno achados; ir até cada um; nomes na maquete), **comentar** (botão *Novo comentário* ao lado ou na barra; lista com resolver/reabrir), **corte**, **planta** de cima e **andares**, **partes por tipo** e arestas, **visual** (realista, maquete branca, raio-x) e **comparar lado a lado** (variantes e versões), **sol e noite** (luzes nos cômodos e colocadas à mão), **vistas salvas** com **tour**, **foto em alta** (PNG), enquadrar e tela cheia; **Versões** (ver, tornar atual, renomear, excluir); **Anexos** (renders, fotos e plantas em PDF). Ações: *Nova versão* (escolher/arrastar a exportação do SketchUp com a pasta das texturas, uma pasta ou um .zip; aviso das texturas que faltaram com *Adicionar pasta/arquivos*; ajustar unidade e posição, comprimir no navegador, prévia e envio com progresso; a capa é tirada da prévia), *Compartilhar* (amigos, grupos e link com validade), editar, sair, excluir |
| `/maquete/:token` | Link público da maquete (sem login e sem o app em volta): só a versão atual, as vistas, as variantes, os cômodos e as luzes, com as ferramentas de ver (testar acabamentos sem salvar) |
| `/tarefas` | Tarefas: **Hoje** (atrasadas + hoje, campo rápido), **Semana** (quadro com os 7 dias, como "Seg - 26/10"; no desktop cada dia recolhe numa faixa para dar espaço aos outros, e a escolha fica salva no navegador; no celular, um dia embaixo do outro; título do cartão até 2 linhas com "..."; arrastar pela alça muda o dia, inclusive para um dia recolhido), **Próximos** (por dia, +7 dias por vez), **Sem data**, **Hábitos** (sequência, recorde, % do mês, últimos 7 dias clicáveis) e **Concluídas** (separadas por dia, "28 de out · Hoje", com o total do dia ao lado; `?aba=`; `?tarefa=<id>` abre a tarefa; `?nova=1` abre uma nova). Lembrete, hábito e fixo do financeiro no formulário; concluir tarefa ligada a fixo abre *Registrar no financeiro?*. Filtro por lista/etiqueta, ordem (minha ordem arrastando, prioridade, horário). Concluir, subtarefas, mover para, pular, editar/excluir com "só esta / esta e as próximas / todas"; listas e etiquetas no ⋮. Mostra também as de grupo em que você é o responsável (com o nome do grupo) |
| `/grupos` | Meus grupos (alfinete fixa na sidebar, até 3) e **Solicitações (n)** (convites recebidos: aceitar/recusar); criar grupo com imagem |
| `/amigos` | **Meus amigos** (abre o perfil), **Pedidos (n)** (recebidos: aceitar/recusar; enviados: cancelar) e **Conquistas** (as minhas, com nível, data em que foi conquistado e barra até a próxima meta) (`?aba=pedidos\|conquistas`); *Adicionar amigo* busca por nome/@username |
| `/amigos/:id` | Perfil do amigo: foto, desde quando são amigos e as conquistas dele (sem as "só você vê"); *Desfazer amizade* no ⋮ |
| `/agenda` | **Agenda**: grade de horários por dia ou semana (`?vista=dia\|semana&dia=`; no celular abre em dia). Blocos no intervalo da duração (sem duração, 30 min), lado a lado quando se cruzam ("+N" na semana), cores por lista/grupo/prioridade, linha do "agora", "+N sem horário" no topo de cada dia (leva para *Tarefas*), arrastar muda dia/horário (repetida: só esta ou todas), clicar no vazio cria, horário visível nos ajustes, filtro pessoais/grupos. Na pessoal, **indicadores da semana** no fim (botão *Indicadores* no topo rola até eles): horas ocupadas (semana, seg-sex, fim de semana), sono da semana, livres e barra por dia, descontando o **sono por dia** (editável, salvo na conta; dia alterado e não salvo fica em âmbar (atenção) com aviso e *Descartar*). Os indicadores somam os compromissos da *Frequência*. Compromissos aparecem como bloco tracejado (tocar marca presença, falta ou sem aula); com tarefa ligada no dia, só o bloco da tarefa com o selo do compromisso. Eventos do **Google Agenda** (contas ligadas em *Integrações*) aparecem listrados na cor da conta, só leitura (tocar mostra horário, local, *Entrar na chamada* e *Abrir no Google Agenda*) |
| `/frequencia` | **Frequência**: compromissos (ex.: matérias) em cartões com dias/horário, período, barra de faltas (azul, laranja perto do limite, vermelha ao passar, sempre com texto), presenças/pendentes e tarefa ligada; *Marcar pendentes* abre os dias com Presente / Falta / Sem aula; ⋮ edita ou exclui. **Importar do SIGAA**: cola o texto da página de frequência (passo a passo no "i"), confere o que foi lido (nome, dias, horário, período, limite, marcações, opções de *Sem aula* pelas notícias e feriados) e cria, ou atualiza só as marcações de uma matéria que já existe |
| `/financiamentos` | **Financiamentos**: em andamento (pessoais e dos grupos) em cartões com % quitado, saldo e próxima parcela; **simulações salvas** (abrir refaz com as taxas do dia); *Simular* e *Cadastrar financiamento* (dados do contrato; sem a taxa, botões com as médias dos bancos) |
| `/financiamentos/simular` | **Simulador** (`?grupo=` salva no grupo; `?preco=&nome=` vindo do planejamento): tipo do bem, novo/usado, preço, entrada, FGTS (imóvel), mês da entrada, prazo, renda e, em *Avançado*, a taxa de uma proposta. Resultado da API: cenários (taxa boa/média/alta e a sua), SAC x Price com CET, cabe na renda, prazos lado a lado, gastos padrão editáveis, bancos do mais barato ao mais caro, gráfico juros x amortização e tabela de parcelas (CSV). *Salvar simulação* e *Cadastrar como financiamento* (pré-preenchido) |
| `/financiamentos/:id` · `/grupos/:id/financiamentos/:financingId` | Financiamento: saldo devedor, próxima parcela, % quitado, término, **quitar hoje**, contrato, **nas suas finanças** (liga a parcela ou a sua parte a um fixo), parte de cada um (grupo), **amortizações extras** (prévia da economia e registro), **gastos do bem** (mensal/anual, com aviso), gráfico e tabela com as pagas marcadas; editar e excluir |
| `/escola` | **Escola**: vínculos em abas (`?vinculo=`), cartões do índice (IRA), carga cumprida, semestres que faltam e matérias em risco; **semestre atual** em cartões (unidades, média parcial, faltas, próxima avaliação, risco e links); gráfico da média por semestre; progresso por tipo (obrigatórias, optativas, complementares); **histórico** por semestre (aproveitadas por último); matérias **dos seus grupos** (links, professor, sala e próximas avaliações). **Para entregar** no topo (atividades atrasadas e dos próximos 7 dias, marcar entregue); índices e % integralizado do SIGAA ao lado dos do app, com o gráfico das leituras (IRA e MC) e aviso para colar de novo depois de 7 dias; selo de novidade no cartão da matéria. Ações: importar histórico (PDF do SIGAA no navegador ou IA, com prévia), colar tela inicial do SIGAA (botão que lê a área de transferência; prévia com vínculo, índices, turmas com compromisso na Frequência e aviso de mesmo horário, atividades com tarefa e lembrete de cada uma, prazo do título, matéria escolhida à mão, novidades), nova matéria, colar notas do SIGAA, novo/editar/excluir vínculo |
| `/escola/materias/:id` | **Matéria**: notas (unidades, reposição, média, situação pelas notas, risco), provas e trabalhos (data, unidade, peso, nota; com data viram tarefa com lembrete; marcar entregue; selo SIGAA), novidades da turma, frequência do compromisso ligado (e a do SIGAA), informações (situação, tipo, professor, e-mail, sala, horário, links, pasta nas Notas, grupo). Ações: lançar notas, nova avaliação, colar notas do SIGAA, pasta de notas, editar e excluir |
| `/escola/concursos` | **Concursos** (troca com Faculdade no topo da Escola): abas `?aba=` Questões (filtros por disciplina, assunto, dificuldade, tipo, origem, banca, ano, prova, situação e ordem; resolve na hora com gabarito, explicação e % de cada alternativa; discursiva abre o diálogo com a correção da IA e as correções anteriores), Simulados (modelos da banca com o que a base tem, montar o seu, histórico com nota), Revisão (vencidas hoje), Desempenho (7/30/90/365 dias: acerto, sequência, 12 semanas, por disciplina, assuntos fracos), Plano (data, meta diária, pesos, metas da semana, tarefas) e Base (só admin: importar JSON com prévia, gerar com IA, rascunhos, editar, classificar dificuldade, limite das correções) |
| `/escola/concursos/simulados/:id` | **Modo prova**: cronômetro pelo relógio do servidor (fecha sozinho no fim), uma questão por vez, folha de respostas por bloco, marcar para voltar, discursiva salva sozinha; terminado: nota, acertos por bloco com mínimos, aprovação, correção das discursivas pela IA e revisão (só erradas e em branco) |
| `/notas` | **Notas**: abas Notas / Arquivadas / Modelos / Lixeira, busca no título e no texto, pasta, etiqueta e ordem (tudo pela API, paginado), cartões com ícone, cor, começo do texto, pasta e etiquetas; ⋮ fixa, arquiva, manda para a lixeira (ou restaura / apaga de vez). *Nova nota* (em branco, modelos prontos ou os seus) e *Pastas e etiquetas*. `?tarefa=<id>` / `?compromisso=<id>` mostram só as ligadas (menu da tarefa pessoal e do compromisso) |
| `/notas/:id` · `/grupos/:id/notas/:noteId` | Nota: título, editor **Visual** (barra, menu "/", `[[` sugere notas, checklist, tabela, código com cores, foto colada ou enviada), **Markdown** e **Lado a lado** (≥ lg, checklist marca na prévia); salva sozinha (aviso de conflito com *Ver a versão nova* / *Manter a minha*); detalhes (ícone, cor, pasta, etiquetas, tarefa, compromisso), fixar, atividade, baixar `.md`, arquivar, lixeira; rodapé com palavras, tempo de leitura, links da nota e "Citada em" |
| `/grupos/:id` | Grupo: visão geral (totais, investido no mês, reserva total, por membro, fixos x ocasionais, 6 meses, investido em 12 meses, categorias), **chat** (`?aba=chat`, estilo WhatsApp: responder, editar/apagar a própria mensagem, tempo real; contador de não lidas na aba), lançamentos (adiantar/adiar parcela), fixos, **planejamento**, **tarefas** (`?aba=tarefas&vista=`; responsáveis/todos/rodízio, "cada um conclui a sua", comentários, filtro por responsável; `&tarefa=<id>` abre a tarefa), **agenda** (`?aba=agenda`, a mesma grade, cor por responsável com legenda e fotos), **financiamentos** (`?aba=financiamentos`, com simulações do grupo), **notas** (`?aba=notas`) e membros; levar meus itens, novo lançamento/fixo direto no grupo (mesmos formulários do pessoal), convidar (admin). No celular as abas rolam na própria faixa |
| `/grupos/convite/:token` | Entrar num grupo pelo link de convite (sem sessão: depois de entrar ou criar a conta, volta para o convite) |
| `/financeiro` | Visão geral do mês (`?novo=1` abre o novo lançamento): totais, **investido** (fora das despesas, com % dos ganhos), % da renda fixa comprometida, fixos x ocasionais, últimos 6 meses, investido nos últimos 12 meses (se houver), categorias (expandem os itens agrupados pelo nome), maiores bancos |
| `/financeiro/fixos` | Ganhos e despesas fixas (mensais), paginados; filtro por banco (`?banco=`) e seleção para definir o banco em lote |
| `/financeiro/lancamentos` | Lançamentos ocasionais do mês, paginados; filtro por banco (`?banco=`), seleção para definir o banco em lote, ação **Tornar fixo** em cada item e **Adiantar ou adiar parcela** nos que têm "(n/total)" no nome (só esta ou esta e as seguintes) |
| `/precos` | Preços: lista de desejos e itens dos grupos com menor preço, variação e alvo; `?novo=1` abre o formulário |
| `/precos/:id` | Item: menor preço, variação, mínimo/média/máximo, gráfico, lojas, links e preços anotados |
| `/precos/capturar` | Chegada do botão do navegador (`?url=&nome=&preco=&loja=`): confirmar e salvar |
| `/financeiro/carteira` | Carteira: cartões desenhados com a fatura atual, situação e ciclo, fechada a pagar, limite livre; contas com saldo de hoje e do fim do mês; lançamento rápido (`?rapido=1`, `?rapido=colar` abre colando o aviso do banco) |
| `/financeiro/carteira/:cardId` | Fatura do cartão (`?fatura=yyyy-MM`): previsão, média, meta, limite, ciclo, composição, gráfico das faturas vizinhas, itens conferidos; Paguei, editar, recalcular faturas |
| `/financeiro/bancos` | Gastos do mês por banco: maior banco, valor sem banco, lista com conta e cartão, comparação de 6 meses e um cartão por banco com as maiores categorias |
| `/financeiro/simulador` | **Simulador** (`?aba=simular\|salvas`): ponto de partida (saldo de hoje, prazo de 6 meses a 20 anos ou até 600 meses), *Seu mês hoje* (somar fixos, média dos ocasionais de 3/6/12 meses, com o que entrou na conta), **ganhos e gastos** livres (valor, mês, só uma vez ou até um mês), **investimento** (já investido, aporte por mês, % do CDI, Tesouro Selic, IPCA+, prefixado ou poupança, IR, aporte saindo do saldo). Resultado: cards (saldo no fim, diferença, rendimento, 1º mês negativo), **saldo sem mudanças x simulado** e **aportado x rendimento**; *Mostrar em reais de hoje*. *Salvar simulação*/*Salvar alterações*/*Salvar como nova*; aba **Salvas** com abrir, excluir e **comparar** 2 ou 3 no mesmo gráfico |
| `/financeiro/importar` | Importar extratos e faturas com IA (juntos, um ou vários meses). **Pelo site** (padrão, com a API configurada): envia os arquivos, vê os limites e o quanto já usou e pode sair; a leitura segue em segundo plano e avisa ao terminar. **Com o seu agente**: copia o prompt, cola a resposta. Nos dois, revisa numa prévia editável, salva como rascunho a cada edição, e importa ou descarta |
| `/financeiro/categorias` | Categorias de despesa e ganho em cartões (lista completa): criar, editar (nome/cor), excluir movendo os lançamentos |

O mês selecionado fica na URL (`?mes=2026-09`); a aba do grupo também (`?aba=lancamentos`).

**Notificações**: o avatar do menu mostra quantas não lidas há (atualiza a cada minuto); no menu, *Notificações*
abre a lista lateral com **Ver** em cada item e o botão *Preferências*. Aviso criado no horário de silêncio
(`held`) aparece só quando o silêncio acaba, com a marca "Chegou no silêncio", e não vira aviso na tela. **Cadastros de fixo e ocasional** têm a seção expansível *Levar para
grupos* (foto, nome e participantes de cada grupo, com caixinhas e o modo sincronizado/cópia).

**Planejamento** (aba do grupo): cartões com saldo previsto por mês (ajustável), reserva (informada + investimentos do grupo), total planejado e situação
(tudo cabe / faltam R$ X); painel **E se...?** (renda/gasto extra só na tela); **linha do tempo** (saldo acumulado com
e sem os planos + pagamentos do mês); **itens** em ordem de prioridade (arrastar pela alça ⋮⋮ — mouse, toque ou teclado — ou setas ↑↓), com foto, link da loja, chave
liga/desliga e a situação de cada um; **cenários** lado a lado (ver, aplicar, excluir); **adquiridos** (desfazer).
No cadastro do item, colar o link busca nome, preço e foto pela API; dá para trocar a foto (recorte quadrado). Loja
que bloqueia: aviso "não deu para ler X" + preço/foto de produto parecido no Buscapé (caixa com link, removível); sem
link, "Buscar preço e foto pelo nome". O item mostra "Preço/foto de referência: Buscapé" ao lado do link.

**Navegação**: sidebar (shadcn `Sidebar`) com a logo no topo, seções (Finanças, Organização, Social) com itens que
expandem, cada subitem com ícone (Financeiro → telas do módulo; Tarefas → abas; Agenda (item próprio); Grupos → 3 atalhos com a foto, fixados
primeiro e depois os de atividade recente, alfinete ao passar o mouse, bolinha com as mensagens não lidas do chat na foto, + *Ver todos*; Amigos → amigos, pedidos,
conquistas) e o usuário no rodapé
(notificações, perfil, instalar app, tema, sair). A partir de 1024px fica fixa e recolhe para só ícones (botão no topo ou
`Ctrl+B`; subitens abrem num menu ao lado; a escolha fica no cookie `sidebar_state`). Abaixo disso vira gaveta
lateral aberta pelo ☰ do topo, que fecha ao navegar. O topo mostra o caminho (ex.: Financeiro › Lançamentos).

**Ações no mobile** (< 640px): o cabeçalho de cada página mostra só o atalho da ação principal (`+`) e um `⋮` que
abre um *action sheet* (sobe da base da tela, fecha arrastando) com todas as ações. O filtro de mês fica visível,
em linha própria abaixo de 1280px (no desktop largo, ao lado das ações). Abaixo de 768px as tabelas de Fixos e Lançamentos viram listas, e cada item tem um `⋮` com
Editar/Excluir (o mesmo vale para os cards de Categorias). No celular os formulários abrem sem subir o teclado
(só a nova tarefa já foca o título), e abas que não cabem rolam na própria faixa mantendo a aba ativa à vista.

Na **prévia da importação**, o desktop mostra a tabela editável; no mobile, uma lista compacta com todos os itens
(caixinha para incluir/excluir, avisos e "Corrigir: …" na própria linha). Tocar num item abre um formulário que sobe
da base da tela para editar só aquele lançamento; "Salvar" aplica, "Cancelar" descarta.

## Importar com IA — formato

Um prompt só serve para extratos bancários e faturas de cartão, juntos ou separados, de um ou vários meses: o agente
marca a origem de cada item (`source`) e tira as datas (e, na fatura, o mês de vencimento) do documento. Leva as
categorias, os fixos ativos ou encerrados há até 12 meses (com a vigência) e os nomes mais usados nos últimos 12 meses
(`GET /transactions/descriptions`). O agente responde com um JSON assim:

```json
{
  "format": "lifepedia/transactions@4",
  "items": [
    { "source": "card", "date": "2026-09-05", "descriptionOficial": "PAG*SUPERM BOM PRECO CENTRO", "descriptionNormal": "Supermercado Bom Preço", "category": "Alimentação", "type": "EXPENSE", "amount": 245.9, "invoiceMonth": "2026-10" },
    { "source": "statement", "date": "2026-09-10", "descriptionOficial": "PIX ENVIADO JOAO S", "descriptionNormal": "João S.", "category": "Moradia", "type": "EXPENSE", "amount": 1800, "fixed": "Aluguel" }
  ]
}
```

`descriptionOficial` é o texto do documento: aparece só para leitura na revisão e fica guardado no lançamento
(`originalDescription`, "No documento" na edição). `descriptionNormal` é o nome padronizado e editável. O parser ainda
unifica nomes com as mesmas palavras em qualquer ordem, usando a grafia já existente (ou a primeira da resposta).
Os formatos `@1` (só `description`) e `@2` (sem `source`/`invoiceMonth`) continuam aceitos.

Item de **extrato** conta no mês da data. Item de **fatura** conta no mês da fatura (`month` = `invoiceMonth`, mês de
**vencimento**, `AAAA-MM` ou `MM/AAAA`), mesmo compras de meses anteriores; sem ele ou antes da compra, no mês da
compra. Sem `source` (prompt antigo ou esquecido): com `invoiceMonth` é fatura, senão extrato, com aviso. A prévia mostra
a origem de cada linha (dá para trocar: recalcula o mês) e "Conta em …" quando o mês não é o da data. Data depois do
mês atual tem o ano ajustado para o anterior.

Na prévia, cada item tem **Lançar como**: *Ocasional (novo)* ou *Fixo: X*. Item de fixo não vira lançamento: com o
mesmo valor já está contado; com valor diferente, vira o valor real do fixo no mês. Além do `fixed` do agente, a tela
liga itens a fixos por conta própria (valor até 15% diferente + valor exato, mesma categoria, descrição parecida ou dia
próximo) e avisa "confira". Dá para trocar o vínculo em cada linha.

O parser é tolerante: aceita texto em volta, bloco ```json, lista pura, datas `dd/mm[/aaaa]`, valores `"1.234,56"`,
tipo em português e valores negativos (viram positivos e mantêm o tipo informado; sem tipo, o sinal decide pela origem do item:
no extrato negativo = despesa e positivo = ganho, na fatura negativo = ganho/crédito e positivo = despesa; sempre com
aviso).
Categoria desconhecida vira "Outros" com aviso. Lançamentos
com mesma data e valor de um já salvo aparecem como possível duplicado (desmarcados se a descrição padronizada ou a do
documento também bater).

## Estrutura

```
src/
├── app/router.tsx            rotas (páginas de módulo com lazy load)
├── components/
│   ├── ui/                   componentes shadcn (gerados pelo CLI — evite editar à mão)
│   ├── layout/
│   │   ├── AppLayout.tsx     sidebar + topo fino (☰/recolher, caminho da página), notificações
│   │   ├── AppSidebar.tsx    sidebar: logo, seções com itens que expandem, usuário no rodapé
│   │   ├── UserMenu.tsx      usuário no rodapé: notificações, perfil, instalar app, tema, sair
│   │   ├── IosInstallDialog.tsx  passo a passo para instalar no iPhone/iPad
│   │   ├── use-dynamic-links.ts subitens vindos da API (grupos)
│   │   └── nav-items.ts      seções, itens e subitens da navegação + regra de item ativo
│   ├── PageHeader.tsx        título + ações (botões no desktop, `secondary` no ⋮; `+` e ⋮ no mobile) + toolbar (mês; linha própria abaixo de xl) + olhinho (`hideValues`)
│   ├── HideValuesButton.tsx  olhinho: oculta/mostra os valores em dinheiro (topo e cabeçalhos das telas com dinheiro)
│   ├── image/                ImagePicker (escolher → recortar), ImageCropDialog (zoom/girar, recorte redondo ou quadrado), crop-image
│   ├── PhotoAvatar.tsx       foto redonda com iniciais/ícone de reserva (base de UserAvatar e GroupAvatar)
│   ├── UserAvatar.tsx        foto de perfil de um usuário (sidebar, membros, convites, comentários, autorias)
│   ├── ActionSheet.tsx       folha de opções mobile (vaul/drawer)
│   ├── DialogLayout.tsx      dialog com altura máxima: cabeçalho/rodapé fixos, miolo rola
│   ├── ThemeColor.tsx        cor da barra do sistema igual ao tema do app
│   ├── StatCard.tsx          total/indicador em card neutro: chip do ícone colorido (status ou `accent` do módulo), valor verde/vermelho em ganho/perda
│   ├── ScrollTabsList.tsx    abas que rolam na faixa no celular, com a ativa sempre à vista
│   ├── DatePicker.tsx        campo de data do sistema (calendário pt-BR)
│   ├── MonthField.tsx        campo de mês do sistema (grade de meses, opcionalmente limpável)
│   ├── ColorPicker.tsx       as 6 cores da paleta (lib/colors, com nome) + cor livre
│   ├── ConfirmDelete.tsx     confirmação de exclusão (com botão próprio ou controlada)
│   ├── ListSearch.tsx        campo de busca das listas (pausa na digitação, Esc limpa) + NoMatches; use-list-search (`?busca=`)
│   ├── Highlight.tsx         destaca as palavras da busca (sem acento)
│   ├── SortableItems.tsx     lista reordenável (dnd-kit: alça, teclado, anúncios pt-BR)
│   ├── data-table/           listagens: useListState, SortableHead, SortSelect (mobile), DataTablePagination
│   └── Logo.tsx
├── features/
│   ├── auth/                 AuthProvider, guards de rota, login e cadastro, ProfilePage + ProfilePhoto, ProfileGate (aviso de cadastro incompleto), username,
│   │                         GoogleButton (script do Google, carregado sob demanda) + GoogleSignIn (login/cadastro) +
│   │                         GoogleAccount (vincular no perfil), AccountSecurity (senha e aparelhos no perfil),
│   │                         auth-config (Client ID vindo da API)
│   ├── chat/                 chat do grupo: api (histórico por cursor, upsert vindo do stream), use-chat-stream (SSE no
│   │                         AppLayout), GroupChat (bolhas, responder/editar/apagar, campo de mensagem)
│   ├── admin/                painel /admin: api, types, labels (textos dos códigos), RequireAdmin (guarda da rota),
│   │                         abas (OverviewTab, UsersTab + UserDetailSheet + AdminSwitch, MessagesTab, AuditTab, SystemTab
│   │                         + LimitsCard: limites do 17TRACK, FIPE, Gemini e Google Agenda)
│   ├── deliveries/           entregas: api, types, labels (etapas, situações, previsão, endereço); StageBar, DeliveryCard
│   │                         (+ DeliveryThumb, DeliveryBadges), DeliveryDialog, AddressDialog (CEP), AddressList,
│   │                         AddressesProfileCard; DeliveriesPage, DeliveryPage
│   ├── vehicles/             veículos: api (useCare para itens/revisões/documentos), types, labels (tipos, papéis, gastos,
│   │                         grupos dos gráficos, km, textos de vencimento), finance-link (estado do "lançar no
│   │                         financeiro"); VehicleCard (+ VehicleThumb, StageBadge), VehicleDialog + FipePicker,
│   │                         ExpenseDialog, FinanceFields, CareDialogs (km, item, feito, revisão, plano, documento,
│   │                         renovar), ShareDialog, RowMenu, abas (SummaryTab + charts, ExpensesTab, CareTab, DocumentsTab,
│   │                         ReadingsTab); VehiclesPage, VehiclePage
│   ├── integrations/         central de integrações: api, types, providers.ts (textos, benefícios e passo a passo),
│   │                         calendar.ts (dia/minutos do evento), IntegrationsPage, ConnectDialog, AccountRow
│   │                         (apelido, histórico, desligar), EventBlock (evento na agenda), IntegrationsProfileCard
│   ├── dev/                  módulo Dev: api, types, labels (atalhos, pipelines, !/# do número); DevPage (hoje no dev,
│   │                         projetos, atividade), DevProjectPage; DevProjectDialog, RepoDialog, RulesDialog,
│   │                         DailyDialog, ItemRow, EventList, ActivityHeatmap, LaneBadge, LaneBoard (quadro),
│   │                         ReportsTab (anotações do dia)
│   ├── architecture/         maquetes 3D: api, types, labels; convert/ (options leve + convert, baixado só ao enviar:
│   │                         lê .dae/.glb/.fbx/.obj/.zip, unidade, GLB comprimido com texturas WebP e meshopt;
│   │                         ndarray-pixels-stub para a CSP; dropped-files: pastas soltas); viewer/ (ModelViewer em
│   │                         three.js: órbita, caminhar com colisão no worker e fantasma, corte, planta, partes, medidas,
│   │                         sol, noite, comparar, foto, pins; optimize.ts: junta malhas por tipo e material e guarda a
│   │                         peça de cada vértice; categories.ts: tipo/nome/link pelo nome do componente; materials.ts:
│   │                         variantes, modos e destaque; textures.ts: biblioteca desenhada no navegador; levels.ts:
│   │                         andares; minimap.ts: corte da planta; sun.ts; use-model-viewer); componentes (stage/:
│   │                         painéis, popovers e barras da maquete; ModelStage, ModelTab com comentários e cena,
│   │                         NewVersionDialog, ShareDialog, VersionsTab,
│   │                         AttachmentsTab, ProjectFormDialog, UsageBar, WalkJoystick); páginas (lista, projeto, link público)
│   ├── prices/               preços: types, api, labels (variação, bookmarklet), ChangeBadge, PriceChart, OffersTable,
│   │                         WatchDialog, ManualPriceDialog, BookmarkletCard, WatchCard, PricesPage, PricePage, CapturePage
│   ├── search/               busca geral: SearchProvider (Ctrl K, "/", grupo da página), SearchPalette (resultados,
│   │                         teclado, prévia), SearchFiltersBar, SearchPreview, api, query.ts (valor no texto, período),
│   │                         kinds.ts (textos e ícones), actions.ts (telas e ações), recent.ts (recentes até sair)
│   ├── announcements/        AnnouncementBanner (faixa dos avisos no topo do AppLayout) + api
│   ├── legal/                Termos e Política (LegalLayout, PrivacyPage, TermsPage), legal.ts (versão, controlador e
│   │                         contato), LegalLinks (rodapés), LegalGate (aceite obrigatório, no AppLayout)
│   ├── account/              exportar/importar (ImportDialog com prévia) e excluir conta (DeleteAccountDialog) — seções do perfil
│   ├── home/                 página Início (resumo de tarefas, hábitos, frequência, financeiro, financiamentos, notas, preços e arquitetura), layout.ts (cartões e layout salvo), HomeLayoutEditor (Editar Início), changelog.ts (mudanças do sistema),
│   │                         RecentChanges (linha do tempo), ChangelogPage (/novidades)
│   ├── retrospective/        retrospectiva do ano: api, types, blocks.ts (texto/ícone/cor por bloco), season.ts (cartão do
│   │                         Início), share-image.ts (imagem no canvas), ShareDialog, RetrospectivePage (/retrospectiva)
│   ├── notifications/        hooks, NotificationsSheet, texto por tipo (notification-content), push (useDevicePush) +
│   │                         PushCard (ativar no aparelho), use-reminder-toasts
│   │                         (lembrete que chega com o app aberto vira toast; pula os do silêncio),
│   │                         preferences.ts (nome de cada tipo, modos, módulo/cor, prévia do resumo),
│   │                         NotificationSettingsCard (perfil), pages/ (NotificationPreferencesPage, DigestPage)
│   ├── groups/               grupos: api, GroupAvatar, GroupFormDialog, InviteDialog + UserPicker, MembersList, páginas
│   ├── attendance/           frequência: api, absences.ts (tom e textos das faltas), AbsenceMeter, MarkButtons,
│   │                         CommitmentDialog (CommitmentForm), DaysDialog, CommitmentBlock (bloco da agenda),
│   │                         SigaaImportDialog + sigaa.ts (leitura do texto do SIGAA), AttendancePage
│   ├── school/               escola: api, types, labels.ts (textos, regra padrão, notas), import/ (pdf-text.ts: pdf.js
│   │                         carregado só ao importar; sigaa-history.ts, sigaa-grades.ts e sigaa-home.ts, puros), components/
│   │                         (Enrollment/Course/Assessment/Grades/PasteGrades/Import/HomeImportDialog, parts, charts), pages/
│   │                         (SchoolPage, CoursePage), SchoolSections (Faculdade | Concursos)
│   ├── contests/             concursos: api (chaves `['contests', ...]`), types, labels.ts (textos, origem, relógio, cota), components/
│   │                         (parts: texto com ⟦grifo⟧, alternativas, gabarito, correção; QuestionCard, QuestionDialog, abas
│   │                         Questions/Attempts/Review/Stats/Plan/Admin, CustomAttempt/Import/Generate/QuestionEdit dialogs),
│   │                         pages/ (ContestsPage, AttemptPage)
│   ├── financing/            financiamentos: api (rotas por `financingBase`, telas por `financingUrl`/`simulatorUrl`), types,
│   │                         labels.ts (tipos de bem, cenários, CSV), sim-form.ts (campos do simulador → pedido),
│   │                         components (SimulationForm, SimulationResults, Schedule (gráfico + tabela), FinancingDialog,
│   │                         ExtraCostDialogs, FinancingLists, GroupFinancingsTab), pages (Financings, Simulator, Financing)
│   ├── notes/                notas: api, types, markdown.ts (palavras, checklist, `[[...]]`, baixar .md, reduzir foto),
│   │                         templates.ts (modelos prontos), use-autosave (rascunho + versão), paths, editor/ (Tiptap:
│   │                         extensions, Toolbar, NoteEditor com os 3 modos, suggestions "/" e "[[", WikiLinks),
│   │                         components (NotesBoard, NoteCard, NewNoteDialog, LabelsDialog, NoteDetailsSheet,
│   │                         ActivitySheet, GroupNotesTab), NotesPage, NotePage
│   ├── friends/              amigos e conquistas: api, achievements (texto/ícone por código), AchievementGrid,
│   │                         AddFriendDialog, FriendsPage, FriendProfilePage
│   ├── planning/             planejamento do grupo: api, link.ts (isSafeLink), PlanningTab, PlanItemDialog (link → prévia),
│   │                         PlanItemRow, PlanTimelineChart, ScenariosCard, AcquireDialog, BaseSettingsDialog
│   ├── tasks/                tarefas: api, dates (repetição em texto, dias), labels (listas/etiquetas por id),
│   │                         TaskRow, TaskItems (lista arrastável, atrasadas agrupadas), TaskDialog + RepeatFields +
│   │                         task-form, ScopeDialog, MoveDialog, LabelsDialog, QuickAdd, TaskViews, task-actions, TasksPage,
│   │                         board (contexto pessoal/grupo), TasksBoard (abas + filtros, na página e no grupo),
│   │                         GroupTasksTab, AssignmentFields (responsável/rodízio), AssignDialog, TaskComments,
│   │                         WeekView (semana com arrastar; `?dia=` abre a semana do dia), HabitsView, FixedField +
│   │                         FixedPaymentDialog (fixo ligado), ConflictWarning (choque de horário no formulário),
│   │                         GroupMoveDialog (levar para um grupo), progress (concluída para quem vê, "1/3"),
│   │                         agenda/ (AgendaBoard: grade dia/semana; layout.ts: colunas dos blocos que se cruzam;
│   │                         colors.ts; AgendaSettingsButton; AgendaMetrics + metrics.ts: indicadores
│   │                         da semana e sono por dia), AgendaPage
│   └── finance/
│       ├── types.ts, api.ts          tipos e hooks React Query
│       ├── categories.ts             ordenação/normalização de nomes
│       ├── use-category-lookup.ts    categorias do usuário por id/tipo
│       ├── import/format.ts          versão do formato e origem dos itens (o prompt vem da API)
│       ├── import/DocumentImport.tsx envio dos documentos para a IA, com os limites
│       ├── import/ManualImport.tsx   prompt para o agente da pessoa e resposta colada
│       ├── import/ImportReview.tsx   prévia editável, importar e descartar
│       ├── import/rows.ts            monta as linhas da prévia (resposta da IA ou rascunho)
│       ├── import/use-draft-autosave.ts grava a prévia na API a cada edição
│       ├── import/use-import-watcher.ts acompanha a leitura em qualquer tela
│       ├── import/parse.ts           lê a resposta do agente, casa categorias, detecta duplicados
│       ├── simulator/                simulador: types, api, form.ts (formulário ↔ pedido, prazos, onde rende),
│       │                             SimulatorForm, SimulationResults, charts (saldo, aportado x rendimento,
│       │                             comparar), FinanceSimulatorPage
│       ├── wallet/                   carteira: types, api, cycle.ts (espelho de CardCycle), labels, notification.ts
│       │                             (lê o aviso de compra colado), CardFace, CardDialog, AccountDialog,
│       │                             QuickPurchaseDialog, PayDialog, RecalculateDialog, InvoiceChart, GroupCards,
│       │                             WalletStrip, WalletPage, CardPage
│       ├── import/MatchNote.tsx      aviso de lançamento já feito que fica conferido na importação
│       ├── fixed.ts                  vigência e valor do fixo no mês (valueIn)
│       ├── installments.ts           parcela no nome ("(3/10)"), espelho de Installments.java
│       ├── components/MoveInstallmentDialog.tsx  adiantar/adiar parcela (pessoal e grupo)
│       ├── components/ReplacedOccasionals.tsx  "tornar fixo": ocasionais de mesmo nome a remover
│       ├── import/FixedSelect.tsx    "Lançar como": ocasional ou fixo
│       ├── import/ImportRowItem.tsx  linha da prévia no mobile
│       ├── import/ImportRowSheet.tsx formulário de um item da prévia no mobile
│       ├── components/               dialogs, seletores, gráficos, EntryListItem (linha mobile)
│       ├── group/                    financeiro dentro dos grupos: visão geral, abas de itens, BringItemsDialog, GroupShareSection
│       └── pages/                    Dashboard, Fixos, Lançamentos, Importar, Categorias
├── hooks/use-mobile.ts       gerado pelo shadcn (sidebar); celular = abaixo de 1024px
├── lib/                      pwa (service worker, instalar, cor da barra), api (fetch com cookie + X-Requested-With), format (moeda/mês/data, formatInstantDate no fuso local), hide-values (ocultar valores: `useMoney`, preferência no aparelho), search-text (sem acento, erro de digitação, trechos), colors (paleta do seletor e `colorChipStyle` para etiqueta com cor do usuário), tones (classes da paleta categórica por cor), utils (cn), skipAutoFocusOnTouch
└── index.css                 tema shadcn (maia) + Manrope + cores de significado (--income/--expense/--data)
```
