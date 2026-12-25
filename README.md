# LifePedia

> Sua vida inteira, organizada num só lugar.

O **LifePedia** é uma plataforma pessoal para **centralizar dados da nossa vida** — finanças, metas, saúde,
rotina, documentos — e transformar isso em uma visão clara do todo. Em vez de uma planilha para cada
assunto e vários apps que não conversam entre si, tudo mora num lugar só, com o mesmo login e a mesma cara.

No celular, o site **instala como app** (PWA): ícone na tela de início, tela cheia e atalhos (nova tarefa, novo
lançamento, agenda). Basta abrir o site e tocar em *Instalar app* no menu do usuário.

A ideia é crescer **por módulos**: cada área da vida vira um módulo independente (API + telas), mas todos
compartilham usuário, autenticação, design e padrões.

## Módulos

| Módulo | Status | O que faz |
|---|---|---|
| **Usuários** | ✅ v1.3 | Cadastro com **@username** único e obrigatório, login (sessão em cookie HttpOnly, **lembrar de mim** por 30 dias), **entrar/cadastrar com o Google** e vincular no perfil, **notificações** (também **push** no celular/computador), **exportar/importar dados** e **excluir conta** |
| **Busca** | ✅ v1.0 | **Busca geral** (Ctrl K, "/" ou a lupa do topo) em lançamentos, fixos, categorias, cartões, contas, financiamentos, tarefas, agenda, frequência, notas (com o trecho do texto), matérias da Escola, entregas, veículos (gastos e manutenções), grupos (lançamentos, fixos, planejamento e chat), amigos, Dev (com as anotações do dia) e Arquitetura: **sem acento** e com **erro de digitação**, resultados por tipo com **prévia**, palavras **destacadas**, filtros de módulo, período, entrada/saída e **valor** (também digitado: "> 100", "50,90", "100-200"), **telas e ações rápidas**, buscas e itens **recentes** e **só no grupo** aberto; **busca dentro das listas** (lançamentos em todos os meses com **soma** do que achou e **ações em lote**: categoria, mês, banco e excluir) |
| **Retrospectiva** | ✅ v1.0 | **Seu ano no LifePedia**: um cartão por módulo usado com os números do ano (ganhos x gastos e maior categoria, tarefas concluídas e mês mais produtivo, dias de hábito e maior sequência, notas, presença, média e índice da Escola, questões e acerto nos Concursos, km e abastecimentos, entregas, conquistas e grupos), **destaque do ano**, seletor de ano, cartão no **Início** em dezembro e janeiro e **imagem para compartilhar** gerada no aparelho (sem valores em reais nem nomes de categoria e curso, a menos que a pessoa peça; sem link público) |
| **Grupos** | ✅ v1.3 | Grupos com nome e **imagem** (recorte antes de salvar), convites diretos (aceitar/recusar) ou por **link**, admins e membros, **chat** em tempo real (responder, editar, apagar, não lidas na sidebar), **atalhos na sidebar** (até 3 fixados ou com atividade recente) e **planejamento** (compras e investimentos com prazo, simulação, cenários e "e se") |
| **Amigos** | ✅ v1.0 | Pedidos de amizade por nome ou @username (aceitar/recusar/cancelar), perfil do amigo e **conquistas** com níveis (tarefas, hábitos, amigos, grupos, lançamentos) |
| **Financeiro** | ✅ v1.3 | Ganhos e despesas **fixos** (mensais), lançamentos **ocasionais**, **categorias personalizáveis com cor**, comparativo do mês, histórico, gastos por categoria, **investimentos** (fora das despesas, somam na reserva do grupo), **adiantar/adiar parcelas**, **importação de extrato/fatura com IA, pelo site ou com o seu agente** e **finanças em grupo**; **simulador** do saldo dos próximos meses (fixos + média dos ocasionais, ganhos e gastos livres) com **investimento** (CDI, Selic, IPCA+, prefixado ou poupança, taxas do Banco Central, IR regressivo), **saldo atual x simulado**, **aportado x rendimento**, valores em **reais de hoje**, salvar e **comparar** até 3; **Carteira**: cartões com **fechamento e vencimento** (compra cai na **fatura certa**, parcelas nas seguintes), fatura aberta com **previsão**, média, **meta** e **limite livre**, próximas faturas, botão **Paguei**, contas com **saldo projetado** até o fim do mês, **lançamento rápido** (ou colando o aviso do banco), **conferência** com a fatura importada, avisos de fechamento, vencimento e meta e cartões mostrados no **grupo** |
| **Preços** | ✅ v1.0 | **Lista de desejos** pessoal e itens dos **grupos** (ligados ao **planejamento**, que pode ter o valor atualizado com o menor preço): o produto é achado no **Buscapé** com as **lojas** (à vista e parcelado) e o **histórico** dos últimos dias, mais os **links** de lojas colados e os preços **anotados**; **gráfico** do menor preço por dia, **tabela de lojas**, **mínimo, média e máximo**, **variação** em 7 e 30 dias; aviso no **preço-alvo** e em **queda** relevante (para quem criou ou o grupo todo); consulta **diária** e **atualizar agora**; **botão do navegador** para salvar o preço direto da página da loja |
| **Financiamentos** | ✅ v1.0 | **Simulador** sem pedir juros (casa, apartamento, carro, moto ou outro bem, novo ou usado): cenários com as **taxas médias dos bancos** do Banco Central, **ranking por banco**, **SAC x Price**, prazos lado a lado, **gastos padrão** editáveis (ITBI, cartório, seguros, IOF, tarifas, IPVA...), **CET**, **FGTS**, **cabe na renda**, gráfico e tabela de parcelas (CSV); **simulações salvas**; **financiamentos em andamento** com saldo, % quitado, **quitar hoje**, **amortização extra** (prévia e registro), **correção por índice** (TR/IPCA/INCC), **gastos do bem** com aviso, **parcelas nos fixos** (valor de cada mês), **financiamento do grupo** com a parte de cada um, atalho no **planejamento** e card no **Início** |
| **Tarefas** | ✅ v1.1 | Tarefas pessoais e **em grupo** para hoje, outros dias ou sem data, **atrasadas**, **repetição** (a cada N dias/semanas/meses/anos, dias da semana, dia do mês, a partir da conclusão), prioridade, horário e duração, **subtarefas**, **listas** e **etiquetas**; **agenda** em grade de horários (dia/semana, pessoal e no grupo); no grupo, **vários responsáveis** ou **todos**, "basta um" ou "cada um conclui a sua", **rodízio**, **comentários** e avisos; **levar tarefa pessoal para um grupo**; **semana** (arrastar muda o dia), **hábitos** (sequência e % do mês), **lembretes** e **ligação com fixos do financeiro** |
| **Notas** | ✅ v1.0 | Anotações em **markdown** com editor visual (barra, menu "/", checklist, tabela, código com cores, fotos), modo **markdown** e **lado a lado**, salvar automático, **pastas**, **etiquetas**, cor/ícone, **fixar**, **arquivar**, **lixeira** (30 dias), **modelos**, links `[[Nome]]` entre notas, ligação com **tarefa** ou **compromisso**, **notas do grupo** com atividade, baixar `.md` e card no **Início** |
| **Frequência** | ✅ v1.0 | Compromissos fixos (ex.: matérias) com dias da semana, horário, período e **limite de faltas**; marcar presença, falta ou sem aula em cada dia; **tarefa ligada** concluída conta presença; aparece na **agenda** e no **Início**; **importar do SIGAA** (UFRN) colando a página de frequência |
| **Escola** | ✅ v1.0 | **Vínculos** (graduação, segunda graduação, mestrado...) com a **regra de aprovação** de cada um (padrão UFRN: média 6, entre 5 e 6 com toda unidade a partir de 3, reposição troca a menor nota, 75% de frequência; pós por conceito); **importar o histórico** do SIGAA em PDF (lido no navegador) ou de qualquer instituição com a **IA** (PDF ou foto), sempre com prévia; **colar as notas** da turma do SIGAA; **colar a tela inicial** do SIGAA (atividades viram provas e trabalhos, com tarefa e lembrete se quiser; sala e horário das turmas, com o compromisso da Frequência se quiser; índices oficiais, carga pendente, entrada, orientador e novidades das turmas; aviso de **choque de horário**, prazo escrito no título, matéria escolhida à mão quando o nome não casa e lembrete por atividade; botão que cola direto da área de transferência); **histórico dos índices** em gráfico e aviso para colar de novo depois de 7 dias; painel **Para entregar** (atrasadas e próximos 7 dias, também no Início) e **marcar entregue** (fica igual à tarefa: concluir lá marca entregue, voltar para pendente reabre); selo de **novidade** na matéria; **IRA** e média por semestre em gráfico, **progresso do curso** (carga cumprida contra a exigida e semestres que faltam); por matéria: unidades, reposição, situação calculada, **provas e trabalhos** (viram tarefa com lembrete; a nota entra na unidade), **faltas** do compromisso da Frequência (liga sozinho pelo código ou nome), **links** (Discord, WhatsApp...), professor e sala, **pasta no módulo Notas** e **compartilhar com um grupo** (sem as notas); aviso de **nota em risco** e de faltas no limite |
| **Concursos** (na Escola) | ✅ v1.0 | **Banco de questões** de provas reais (importadas pelo admin, ex.: TechConcursos), **inéditas** e **geradas pelo LifePedia**, cada uma com a **origem** (banca, órgão, ano, cargo e número), **dificuldade** fácil/média/difícil (ajusta sozinha pelo acerto de todos depois de 10 respostas) e assuntos; filtros por disciplina, assunto, dificuldade, tipo, origem, banca, ano, prova e situação (não fiz, errei, acertei); responder com gabarito, explicação e quanto cada alternativa foi marcada; **simulados no modelo da banca** (ex.: FGV TJ-RN Analista de TI: 70 objetivas por bloco + 2 discursivas, 5 h, mínimos do edital) ou **montados** por disciplina, com cronômetro do servidor, folha de respostas, marcar para voltar e resultado por bloco com aprovação; **discursivas** (de provas e geradas) com **correção pela IA** por critério e **limite** configurável no admin (padrão 4 por dia e 20 em 30 dias; admin sem limite); **revisão dos erros** em 1, 3, 7 e 15 dias; **desempenho** por disciplina e assuntos fracos; **plano até a prova** (meta diária por peso, contagem regressiva, tarefas da semana); card no Início |
| **Arquitetura** | ✅ v1.0 | **Maquete 3D** da casa exportada do SketchUp (.dae, .glb, .fbx ou .obj, ou um .zip com as texturas; o .skp não abre fora do SketchUp), **comprimida no navegador** antes de subir; visualizador com girar/zoom, **caminhar** por dentro (colisão com paredes, degraus, joystick no celular, **modo fantasma** que atravessa paredes e voa, **minimapa** da planta), **corte**, **planta** de cima e **andares**, **partes por tipo** (paredes, portas, janelas, móveis, louças...), **ficha da peça** (nome, medidas, material e link), **provador de acabamentos** (cor ou textura por material, **biblioteca de texturas**, **variantes** salvas), **visual** realista, maquete branca ou raio-x, **comparar lado a lado** (variantes e versões), **cômodos** com área, **noite com luzes**, **medir** em metros, **sol e sombra** por mês e hora, **vistas salvas** com **tour**, **foto em alta** e **tela cheia**; **versões** (trocar e comparar), **comentários presos na maquete** (resolver/reabrir), **anexos** (renders, fotos, plantas em PDF), **espaço por conta** e **compartilhar** com amigos, grupos (só ver, comentar ou editar) ou **link público** com validade |
| **Dev** | ✅ v1.0 | **Projetos de trabalho** (ex.: Acme, Loja Online, Freela) com **atalhos** (board, homologação, produção, documentação) e os **repositórios** do GitLab/GitHub de cada um; painel **Hoje no dev** (reuniões do Google Agenda, seus MRs, revisões pedidas, pipelines que você disparou e quebraram e suas issues); só o que é **seu** (MRs, revisões pedidas a você, pipelines disparadas por você); **raias acompanhadas** por repositório (issues nessas etiquetas em que você participa, mesmo sem estar atribuído) com **dias na raia**, da mais parada primeiro, selo e aviso ao passar do limite e **Quadro** por raia; **Reports**: anotação do que fez em cada dia (calendário, aviso "sem anotações hoje" e **rascunho** com o que o GitLab/GitHub registrou); **issues viram tarefas** (concluem sozinhas ao fechar; opcional: concluir fecha a issue); **raias automáticas** por etiqueta (MR aberto → "esperando MR", aceito → "livre para testes"); **resumo do daily** com IA; **atividade** (commits, MRs e revisões por dia); avisos de pipeline falhou, MR aprovado, aceito, comentado, revisão pedida e issue parada na raia |
| **Integrações** | ✅ v1.0 | Central para ligar **Google Agenda** (OAuth só leitura, várias contas), **GitLab** (gitlab.com ou da empresa, token pessoal), **GitHub** (token) e **Duolingo** (perfil público): o que cada um traz, **passo a passo**, várias contas com apelido e cor, situação de cada conta, **sincronizar agora**, histórico, aviso de token vencendo ou recusado e desligar (apaga o que veio dela); eventos na **Agenda**; ofensiva do Duolingo no Início e nas **conquistas** |
| **Entregas** | ✅ v1.0 | Cole o **código de rastreio** da compra (Correios, AliExpress, Shopee, Mercado Livre, Jadlog, Loggi... pelo **17TRACK**) com nome e **foto**; **barra de etapas** (postado, em trânsito, saiu para entrega, entregue), **linha do tempo** com todos os eventos, **passos anotados à mão** e **marcar como entregue**,
**transportadora** escolhida (Shopee/SPX detectada pelo código), **previsão**, dias em trânsito e aviso de **parada há X dias**; **aviso de taxa/imposto** com link para pagar; **push** quando sai para entrega, é entregue, chega para retirar ou tem problema; **endereços** salvos com apelido e **CEP** que preenche o resto (também em *Meu perfil*); **compartilhar com um grupo** (membros veem o andamento e o apelido e a cidade do endereço); entregues vão para o **histórico** depois de 7 dias; "chega hoje" no Início |
| **Veículos** | ✅ v1.0 | Carro, moto, caminhão, bicicleta ou outro com apelido, placa, foto e **Tabela FIPE** (marca, modelo e ano; valor atualizado todo mês); **km** com histórico, **ritmo de uso** (km por dia) e km estimado de hoje; **abastecimentos** (litros, preço do litro, posto, tanque cheio) com **consumo km/l** e outros gastos (oficina, peças, IPVA, seguro, multa, pedágio, lavagem) com **comprovante**, cada um **lançado no financeiro** de quem pagou (e no grupo, se quiser); **itens de manutenção** a cada X km ou Y meses (óleo, corrente, filtros, freios...) com **tabela sugerida** por tipo; **plano de revisões**; **documentos** com vencimento (IPVA, licenciamento, seguro, CNH); **avisos push** quando chega perto e quando vence; gráficos de **gasto por mês** e **consumo**, custo por km; **compartilhar** com amigos e grupos (ver, lançar ou editar), mostrando de quem é o veículo; cartão no Início |
| Metas | 💡 ideia | Objetivos pessoais e financeiros com acompanhamento |
| Saúde | 💡 ideia | Consultas, exames, medicamentos, hábitos |
| Documentos | 💡 ideia | Documentos importantes, vencimentos, lembretes |

### Financeiro v1 — conceitos

- **Fixos (recorrentes)**: valores que se repetem todo mês (salário, aluguel, internet...). Têm mês de
  início, mês de fim opcional e podem ser pausados. Entram automaticamente no cálculo de cada mês em que estão vigentes.
  Um fixo pode ter o **valor real de um mês** (ex.: conta de luz que veio diferente), que substitui o cadastrado só naquele mês.
- **Ocasionais**: lançamentos avulsos com data (uma compra, um freela, um presente) e o **mês em que contam**
  (padrão: o da data; compra no cartão: o mês da fatura).
- **Tornar fixo**: num ocasional, abre o cadastro de fixo já preenchido; ao salvar, os ocasionais de mesmo nome dentro
  da vigência (você confirma quais) são removidos para não contar em dobro.
- **Categorias**: cada usuário tem as suas (de despesa e de ganho), com nome e **cor**. O cadastro já cria
  19 categorias padrão, que podem ser editadas, excluídas (movendo os lançamentos para outra) ou complementadas.
  A cor é usada nos gráficos e listas.
- **Comparativo**: para qualquer mês, mostra ganhos x despesas separando fixos e ocasionais, saldo,
  **% da renda fixa comprometida com despesas fixas**, histórico dos últimos 6 meses e composição por categoria
  (cada categoria abre os itens do mês agrupados pelo nome, ex.: "Lanche Faculdade 5×").
- **Ocultar valores** (olhinho): no topo de todas as telas e no cabeçalho das telas com dinheiro (financeiro, grupo).
  Troca todo valor em dinheiro do app por `R$ ••••` (totais, listas, gráficos, planejamento, Início, fixo da tarefa);
  campos de formulário abertos para editar continuam com o valor. A escolha fica lembrada só neste aparelho.
- **Investimentos**: despesa (fixa ou ocasional) numa categoria chamada **"Investir"**, **"Investimento"** ou
  **"Investimentos"** (de despesa; acento e maiúscula não importam) é dinheiro guardado: fica **fora das despesas** (e
  do gráfico por categoria), mas **desconta do saldo**. A visão geral mostra o card *Investido* (com % dos ganhos) e o
  gráfico dos últimos 12 meses. Num grupo, esses lançamentos **somam na reserva** (ver Planejamento).
- **Parcelas**: lançamento com a parcela no fim do nome (ex.: "Loja (3/10)", como vem da importação ou do
  planejamento) ganha a ação **Adiantar ou adiar parcela**: escolhe o novo mês e se vai **só esta** ou **esta e as
  seguintes** (mesmo deslocamento; nunca antes do mês da compra). No grupo, vale para as cópias de quem levou.
- **Observações** (lançamentos, fixos, itens do planejamento e tarefas): até 10 mil caracteres.
- **Listagens** (lançamentos e fixos): paginadas e ordenadas pela API (10/25/50/100 por página, clique no
  cabeçalho para ordenar). Os totais do topo sempre consideram todos os itens do mês.
- **Importar com IA**: dois caminhos para **extratos bancários** e **faturas do cartão** (juntos ou separados, de um ou
  vários meses), com o mesmo prompt, que traz as categorias, os fixos e os nomes que você já usa nos lançamentos.
  - **Pelo site** (padrão, com `AI_API_KEY`): você envia os arquivos (até 10 por vez, 15 MB somados, até 50 páginas por
    PDF, sem senha) e a API chama o Gemini **em segundo plano**: dá para sair da tela ou fechar o app. Ao terminar chegam
    toast, notificação e push. Limites por conta: **1 envio a cada 4 horas, 5 em 7 dias e 10 em 30 dias**, mostrados na
    tela; leitura que falha não conta. Os arquivos ficam só na memória enquanto a leitura roda e vão inteiros para o Google.
  - **Com o seu agente**: você copia o prompt para um agente (ChatGPT, Claude, Gemini...) junto com o documento; ele
    devolve um JSON no modelo `lifepedia/transactions@4` (com o banco de cada item) e você cola a resposta. Aqui o
    LifePedia não envia o documento a lugar nenhum.
  - Nos dois, você revisa numa prévia editável e importa tudo de uma vez. A revisão fica salva como **rascunho** na API a
    cada edição: saia e volte sem perder nada. Uma revisão aberta por pessoa; sem mexer por 30 dias, ela é apagada.
  - O agente marca a **origem** de cada item (extrato ou fatura) e tira as datas do documento: item de extrato conta
    no mês da data; compra no cartão conta no mês de vencimento da sua fatura. Na prévia dá para conferir e trocar a
    origem de cada linha.
  - Cada item traz a **descrição do documento** (guardada como veio, não editável) e um **nome padronizado**
    (editável): o mesmo lugar ganha sempre o mesmo nome, e nomes com as mesmas palavras em outra ordem
    ("Padaria Centro" / "Centro Padaria") são unificados; assim o agrupamento por nome da visão geral fica certo.
  - Itens que **correspondem a um fixo** (marcados pelo agente ou detectados por valor/categoria/descrição/dia) não viram
    lançamento: se o valor for igual, já estão contados; se for diferente, viram o **valor real do fixo naquele mês**.
  - Itens já importados antes vêm desmarcados. No extrato, o pagamento da fatura do cartão é ignorado (a fatura é
    importada à parte, item a item), assim como transferências entre contas próprias e aplicações/resgates.

### Usuários e grupos — conceitos

- **Entrar**: e-mail e senha ou **botão do Google** (se `GOOGLE_CLIENT_ID` estiver configurado). **Lembrar de mim**
  mantém a sessão por 30 dias (cookie persistente); sem marcar, a sessão acaba ao fechar o navegador (ou em 8h). Sair
  encerra a sessão no servidor (o token deixa de valer na hora).
  - **Google**: a primeira entrada cria a conta (sem senha; o app leva ao perfil para escolher o @username). E-mail que
    já tem conta e que o Google confirma é **vinculado automaticamente**: por segurança, a senha antiga é apagada e os
    outros aparelhos saem (a tela avisa; dá para criar outra senha no perfil). E-mail que o Google não confirma não cria
    conta nem vincula. Em *Meu perfil → Conta Google* dá para vincular ou desvincular (conta sem senha não desvincula,
    pois ficaria sem como entrar). Excluir conta sem senha pede para confirmar com o Google.
  - **Senha e aparelhos** (*Meu perfil*): trocar a senha (pede a atual) ou criar uma (conta sem senha confirma com o
    Google); os outros aparelhos saem na hora. "Sair dos outros aparelhos" encerra todas as sessões, menos a atual. Não
    há "esqueci a senha" por e-mail (o app não envia e-mail): quem vinculou o Google entra por ele e cria outra senha.
- **Termos de uso e Política de privacidade** (LGPD): páginas públicas em `/termos` e `/privacidade` (links no login,
  no cadastro, no perfil e nas próprias páginas). O cadastro exige marcar "Tenho 18 anos ou mais, li e aceito"; quem
  entra pelo Google ou chega depois de uma versão nova vê um aviso que bloqueia o app até aceitar (ou sair). A versão e
  a data do aceite ficam na conta. Controlador e contato de privacidade: `features/legal/legal.ts` (web).
- **Administração** (`/admin`, só admins; *Dashboard* no menu do perfil): a conta do `ADMIN_EMAIL` vira admin quando
  entra (ou vincula) com o Google e o Google confirma o e-mail; cadastro por senha com esse e-mail nasce comum. Depois é sempre admin
  (não perde o acesso nem pode ser bloqueada); os outros admins são dados ou tirados por um admin no painel (ninguém tira
  o próprio acesso). Sem login com Google na instância, promova o primeiro admin à mão no banco:
  `docker compose exec db psql -U lifepedia -d lifepedia -c "update users set admin = true where email = 'voce@exemplo.com'"`
  (ajuste usuário e banco se mudou `DB_USER`; no Coolify, pelo terminal do serviço `db`). Abas: **Visão geral** (usuários, novos e ativos em 7/30 dias pelo último acesso, cadastros por dia
  ou semana, uso da IA da importação com resultado de cada leitura, pessoas por módulo), **Usuários** (busca, filtro,
  ordem, cadastro, último acesso, toggle de admin com confirmação; detalhe só com dados de cadastro e quantidades, nunca
  o conteúdo; bloquear conta e encerrar sessões), **Avisos** (faixa no topo do app para todos, até 3 no ar, com
  duração; notificação em massa com push para todos ou só admins, até 5 por dia), **Auditoria** (quem fez o quê) e
  **Sistema** (versão, memória, banco, recursos ligados e tarefas agendadas).
- **@username**: obrigatório e único (3 a 30 caracteres: letras minúsculas, números, ponto e `_`). Contas antigas sem
  ele recebem um aviso ao abrir o app e vão para **Meu perfil** até completar o cadastro.
- **Notificações**: no menu do perfil (avatar com contador): convite para grupo
  ("*Fulano* te chamou para participar do grupo *X*" · **Ver**), com a foto do grupo, membro que excluiu a conta
  (avisa também quem virou admin) e tarefas de grupo (responsável, sua vez no rodízio, alguém concluiu a sua,
  comentário, atrasada), **lembretes** de tarefa (na hora ou X min antes; com o app aberto aparecem também na tela)
  e **amizade** (pedido recebido, pedido aceito) — **Ver** abre a tarefa (em *Tarefas* ou na aba *Tarefas* do grupo)
  ou *Amigos*.
- **Notificações push**: em *Meu perfil → Notificações no aparelho*, cada aparelho ativa as suas. Chegam com o app
  fechado as mesmas notificações acima e as **mensagens do chat** dos grupos (a última de cada grupo substitui as
  anteriores). Tocar abre a tela certa. Com o app aberto e em foco, não aparece nada (a tela já se atualiza). Sair da
  conta para o push do aparelho; entrar de novo com a mesma conta religa sozinho. No iPhone/iPad só pelo app instalado.
- **Preferências de notificações** (`/notificacoes/preferencias`, pelo sino, por *Meu perfil* e pela busca): para cada
  módulo e cada tipo de aviso, **Na hora** (padrão, como sempre foi), **Só no resumo diário** ou **Desligado**. Avisos de
  segurança e das contas conectadas e os avisos da administração ficam travados em "Na hora" (com a explicação). Módulo
  escondido no perfil não gera aviso (nem push do chat, no caso de Grupos). **Horário de silêncio** (desligado por padrão;
  ex.: 22:00 às 07:00, pode atravessar a meia-noite, no fuso escolhido): sem push nem aviso na tela, e o que chegar aparece
  no sino quando o silêncio acaba (mudou o horário? o que está guardado segue o novo). Nada de resumo no dia do cadastro.
  **Resumo do dia** no horário escolhido (padrão 08:00): um aviso só com o dia da pessoa
  (tarefas e agenda com hora, hábitos, contas e fixos que vencem hoje e nos próximos 3 dias, entregas com previsão ou
  novidade, aulas/provas/entregas da Escola, documentos e revisões de veículo) e o que ficou guardado, por módulo e com o
  link de cada item (`/notificacoes/resumo/<id>`); cada parte pode ser tirada nas preferências e módulo escondido fica de
  fora; sem nada, não sai. O push só traz contagens ("Seu dia: 3 compromissos, 2 contas vencendo"), nunca valores nem
  nomes. **Resumo da semana** (opcional, no dia escolhido, padrão segunda, no horário do resumo): a semana que passou
  (tarefas concluídas, hábitos, gastos contra o mês, questões de Concursos, notas criadas) e os próximos 7 dias
  (compromissos, vencimentos, provas). *Seu dia* e *Próximos 7 dias* também abrem a qualquer hora
  (`/notificacoes/resumo/hoje` e `/semana`, sem gerar aviso), e o Início tem o cartão **Seu dia** (dá para desligar ali ou em *Editar Início*). A tela
  mostra a prévia ("Amanhã às 08:00, com 3 avisos") e tem *Restaurar padrão*. As preferências vão no arquivo da conta.
- **Início** (`/`, logo no topo): cartão **Seu dia** (opcional: contagem por parte do resumo e os próximos horários),
  tarefas de hoje e atrasadas, sequência dos hábitos, o mês no financeiro (entradas, saídas, saldo), **Preços** (com algum item acompanhado: itens no
  alvo ou que mais mudaram de preço, com o menor preço visto) e **Arquitetura** (com algum projeto: os mexidos por último,
  seus e compartilhados). **Editar Início** (botão no topo, ou "Editar o Início" na busca): arrastar pela alça ou usar as setas
  para mudar a ordem, ligar/desligar cada cartão, *Restaurar padrão*, *Salvar*/*Cancelar* e aviso ao sair ou cancelar sem salvar; vale
  para a conta em todos os aparelhos, e módulo escondido no perfil some do Início sozinho. Por último, **Mudanças recentes no sistema**: linha do tempo com as 3
  novidades mais recentes (título, áreas afetadas em badges, "Novo" por 7 dias; tocar abre o detalhe em linguagem
  simples) e *Ver todas* (`/novidades`).
- **Meus dados** (em *Meu perfil*):
  - **Exportar (.json)**: arquivo `lifepedia/account@5` com perfil, categorias, fixos (com os valores de cada mês),
    lançamentos e **tarefas pessoais** (com listas, etiquetas e o que foi feito em cada ocorrência) — é o que dá para
    importar; arquivos `@1` a `@4` antigos continuam aceitos e o `@1` não mexe nas tarefas — e, só como registro, os seus itens em cada grupo (lançamentos, fixos,
    planejamento), a **frequência** (compromissos com as marcações) as **notas** pessoais (com pasta e etiquetas) e os **financiamentos** e **simulações** pessoais. **Planilha (.xlsx)**: as mesmas informações em abas, para ver no Excel/Google Planilhas.
  - **Importar** (nesta ou em outra conta): mostra antes o que vai acontecer. *Somar* junta ao que já existe
    (categoria com mesmo tipo e nome é reaproveitada; lançamento/fixo igual não duplica). *Substituir* apaga os
    lançamentos e fixos pessoais antes (e as tarefas pessoais, se o arquivo tiver tarefas; pede confirmação); categorias sem uso saem, e itens **sincronizados** em grupos
    viram **cópia** e continuam no grupo. Perfil e itens de grupo do arquivo não são importados.
- **Amigos** (menu *Social → Amigos*): *Adicionar amigo* busca por nome ou @username e envia o pedido (se a pessoa
  já tinha pedido, viram amigos na hora). Pedidos recebidos e enviados ficam em *Amigos → Pedidos*; desfazer a amizade
  fica no perfil do amigo. Até 200 amigos e 50 pedidos sem resposta.
  - **Conquistas** (*Amigos → Conquistas* e no perfil de cada amigo): cada nível fica gravado com a data em que foi
    conquistado e **não se perde** (excluir tarefas, sair de grupo etc. não tira o nível); no nível máximo a contagem
    para. Níveis: *Mãos à obra* (tarefas concluídas), *Trabalho em equipe* (tarefas de grupo concluídas),
    *Constância* (maior sequência num hábito em andamento), *Turma* (amigos), *Em grupo* (grupos) e *Organizado*
    (lançamentos registrados, **só você vê**). Amigos veem as demais no seu perfil.
- **Foto de perfil** (em *Meu perfil*): mesmo recorte da imagem do grupo. Aparece na sidebar, nos membros, nos
  convites, nos comentários e em quem cadastrou cada item do grupo. Trocar ou remover apaga o arquivo antigo do disco.
- **Excluir conta** (em *Meu perfil*): mostra o que some e o que acontece em cada grupo, oferece baixar os dados e
  pede **senha (ou confirmar com o Google, em conta sem senha) + digitar EXCLUIR**. Em cada grupo é como "Sair do grupo": seus itens (lançamentos, fixos,
  planejamento) saem, se você era o único admin o membro mais antigo vira admin, e grupo só seu é excluído. Os membros
  recebem um aviso. Não dá para desfazer.
- **Chat do grupo** (aba *Chat*, estilo WhatsApp): foto, nome e @ de quem escreveu, separador por dia, **responder**
  (cita a mensagem; tocar na citação leva até ela), **editar** e **apagar** a própria mensagem ("editada" / "Mensagem
  apagada"). Mensagens chegam na hora (SSE). As **não lidas** aparecem como bolinha na foto do grupo na sidebar e na
  aba *Chat*; abrir o chat marca como lido. Até 2.000 caracteres e 30 mensagens por minuto por pessoa. Excluir a conta
  apaga as suas mensagens; sair do grupo não (o histórico fica).
- **Grupos** (menu *Social → Grupos*): nome e imagem (JPEG/PNG/WebP; você arrasta, dá zoom e gira antes de salvar,
  como no WhatsApp). Quem cria vira **admin**; admins editam, convidam, geram o link, promovem e removem membros.
  Último admin que sai passa o posto ao membro mais antigo; último membro que sai apaga o grupo.
  - **Sidebar**: mostra 3 grupos com a foto: primeiro os **fixados** (alfinete no item da sidebar ou no cartão em
    *Grupos*; até 3, cada pessoa fixa os seus), depois os de **atividade mais recente** (qualquer escrita no grupo:
    tarefa, comentário, lançamento, fixo, planejamento, membros; fixar não conta). *Ver todos* abre a lista.
  - **Convite direto**: busca por nome ou @username; a pessoa recebe a notificação e aceita ou recusa em
    *Grupos → Solicitações (n)*.
  - **Link de convite**: vale 7 dias; gerar outro invalida o anterior; dá para desativar. Quem abre logado entra direto.
- **Bancos**: cada ocasional e fixo guarda o banco (logo, nome e se foi conta ou cartão), escolhido na mão, vindo da
  importação ou definido em lote nos itens antigos. A tela *Bancos* soma os gastos por banco, compara os últimos 6 meses
  e leva às listas filtradas; o que não tem banco aparece como *Sem banco*. Banco fora da lista: *Outro banco*, com o
  nome digitado. Logos embutidos no build (a CSP não aceita imagem externa), adaptados do repositório público
  [Bancos em SVG](https://github.com/Tgentil/Bancos-em-SVG), que não declara licença; as marcas são dos bancos.
- **Carteira** (*Financeiro → Carteira*): cada cartão tem banco, dia de **fechamento** e de **vencimento** e, se quiser,
  limite e meta. A fatura é o mês do vencimento; compra no dia do fechamento ou depois já vai para a seguinte. Lançamento
  no cartão sem mês informado (lançamento rápido, formulário, importação sem mês da fatura) entra na fatura do ciclo; o
  formulário já sugere o mês. Lançamentos antigos **não mudam sozinhos**: *Recalcular faturas* mostra os feitos à mão que
  estão fora do ciclo e só move os marcados (os que vieram de fatura importada ficam como estão). Contas guardam o saldo
  informado num dia; o saldo de hoje e o do fim do mês são projetados pelos lançamentos da conta, fixos e faturas que ela
  paga. *Paguei* marca a fatura como paga (não vira lançamento: os gastos já estão nas compras). Na importação, lançamento
  feito à mão que veio no documento fica **conferido** (valor e mês do documento valem) em vez de duplicar, e a revisão
  lista o que foi lançado e não veio. Aviso às 9h: fecha em até 3 dias, fechada vence em até 3 dias, meta em 80% e 100%.
- **Finanças em grupo**: cada membro **leva** para o grupo os fixos e ocasionais que quiser — pelo seletor
  *Levar meus itens* do grupo ou pela seção *Levar para grupos* ao cadastrar um fixo/ocasional (um ou vários grupos).
  - **Sincronizado**: espelho do item pessoal (editar ou excluir o pessoal reflete no grupo).
  - **Cópia**: independente; só quem levou edita. Fixo copiado usa o valor cadastrado (sem os ajustes mensais).
  - **Direto no grupo**: *Novo lançamento* (aba Lançamentos) e *Novo fixo* (aba Fixos) cadastram um item só do grupo,
    sem item pessoal — funciona como uma cópia de quem cadastrou (categoria dele, só ele edita).
  - Membros veem tudo do item (descrição, valor, categoria, data, quem levou). Quem levou (ou um admin) pode tirá-lo
    do grupo; quem sai do grupo leva seus itens junto.
  - **Visão do grupo**: totais do mês, **investido no mês** e **reserva total**, % da renda fixa comprometida,
    **quanto cada membro trouxe**, fixos x ocasionais, últimos 6 meses, investido nos últimos 12 meses e categorias (somadas pelo nome entre os membros; cada uma abre os itens agrupados).
- **Planejamento em grupo** (aba *Planejamento* do grupo): coisas que o grupo quer **comprar ou investir** até um mês.
  - Item: nome, valor, prazo, à vista ou **parcelado** (parcelas a partir do prazo), observação, **link** opcional e foto.
    Ao colar o link, a API tenta ler **nome, preço e foto** da página (Amazon e KaBuM funcionam). Se a loja bloqueia
    (Mercado Livre, Magalu, Shopee) ou falta preço/foto, o nome vem do próprio link e a API busca um **produto parecido
    no Buscapé** (comparador de preços): traz o menor preço e a foto e avisa de onde veio ("preço/foto de referência").
    Sem link, dá para **buscar preço e foto pelo nome** do item.
  - **Saldo previsto por mês** = ganhos fixos − despesas fixas do grupo (mês a mês, com vigência e ajustes) + média dos
    ocasionais (ganhos − despesas) dos últimos 3, 6 ou 12 meses completos — só os meses **com lançamentos** contam
    (mês vazio não puxa a média para baixo); sem nenhum, usa o **mês atual**. A tela mostra quais meses entraram.
    Ou um **valor definido** pelo grupo.
    **Reserva** = valor informado (guardado fora dos lançamentos) + **investimentos lançados no grupo** até o mês
    atual (despesas em categoria "Investir"/"Investimento", fixas e ocasionais). Por isso os investimentos não descontam
    do saldo previsto da simulação: o dinheiro continua do grupo, na reserva.
  - **Simulação**: saldo acumulado mês a mês, descontando os pagamentos dos itens **ativos** na ordem de **prioridade**
    (o 1º recebe o dinheiro primeiro; muda **arrastando** o item pela alça ⋮⋮ — mouse, toque ou teclado — ou pelas setas). Cada item mostra se **cabe no prazo**, **quanto falta**, a partir de quando daria
    e quanto guardar por mês (à vista) ou a parcela. **Linha do tempo** com e sem os planos.
  - **Ativar/desativar** item (vale para o grupo), **cenários** salvos (conjuntos de itens, comparados lado a lado,
    "ver" e "aplicar") e **"e se"** (renda ou gasto extra por mês, só na tela).
  - **Marcar como comprado/feito**: sai da simulação; opcionalmente vira despesa no grupo (em nome de quem marcou, com
    a categoria dele; parcelado vira uma despesa por mês).
  - Qualquer membro cadastra e liga/desliga itens; editar/excluir: quem cadastrou ou admin. Quem sai leva os seus itens.

### Tarefas — conceitos

- **Onde**: menu *Organização → Tarefas*. Abas **Hoje** (atrasadas + hoje), **Semana** (seg–dom em colunas; arrastar
  uma pendente pela alça muda o dia só dela), **Próximos** (a partir de amanhã, 7 dias por vez, até 8 semanas),
  **Sem data**, **Hábitos** e **Concluídas** (histórico separado por dia, com quantas foram concluídas em cada dia). Filtro por lista/etiqueta e ordem: *minha ordem*
  (arrastando pela alça ⋮⋮), *prioridade* ou *horário*. Campo rápido: digitar e Enter cria a tarefa do dia.
- **Tarefa**: título, notas, dia (ou sem data), horário e duração opcionais, prioridade (nenhuma/baixa/média/alta, cor
  no círculo), **lista** (uma) e **etiquetas** (até 10), **subtarefas** (checklist, até 50).
- **"Hoje"** segue o fuso `TIME_ZONE` (padrão `America/Sao_Paulo`). Pendente de dia que já passou = **atrasada**.
- **Repetição**: a cada N dias, semanas (escolhendo os dias), meses (mesmo dia — dia 31 vira o último em meses curtos —,
  "2ª terça" ou último dia) ou anos; termina nunca, numa data ou após N vezes. **A partir da conclusão**: a próxima
  conta de quando você concluiu (ex.: regar a planta 3 dias depois).
  - **Cada ocorrência é independente**: perdeu segunda e terça, as duas aparecem atrasadas (as da mesma tarefa ficam
    juntas numa linha, com "Concluir/Pular as N atrasadas"). Atrasadas de tarefa repetida: até 90 dias para trás.
  - Por ocorrência: **concluir**, **pular**, **mover para** outro dia (só ela) e o checklist marcado só nela.
  - **Editar** ou **excluir** pergunta: *só esta*, *esta e as próximas* (a série é dividida no dia) ou *todas*. "Só
    esta" muda título, notas, horário, prioridade e dia; regra, lista, etiquetas, duração e subtarefas valem para a série.
- **Agenda** (menu *Organização → Agenda* e aba *Agenda* do grupo): grade de horários por **dia** ou **semana** (no
  celular abre em dia, com os dias da semana no topo). Cada tarefa com horário ocupa o intervalo da duração (sem duração:
  30 min); as que se cruzam ficam **lado a lado** dividindo a largura (na semana, a partir de 3 aparece "+N", que abre a
  lista; o dia mostra até 6). **Cores**: pessoal por lista (padrão), grupo ou prioridade; no grupo por responsável
  (padrão, com legenda e as fotos no bloco), lista ou prioridade. A escolha fica salva no navegador.
  - **Arrastar** o bloco muda o dia e o horário (de 15 em 15 min); em tarefa repetida, mudar o horário pergunta *só
    esta* ou *todas*. **Clicar num horário vazio** cria a tarefa já com o dia e a hora. Linha vermelha marca **agora**
    (a agenda abre rolada até ela).
  - Tarefas do dia **sem horário** viram um selo "+N sem horário" no topo da coluna, que leva para *Tarefas* (hoje ou a
    semana daquele dia).
  - **Horário visível** (botão de ajustes): início e fim (padrão 6h às 23h, mínimo 4 horas), salvo na sua conta.
    Tarefas fora dele aparecem num aviso com *Mostrar o dia todo*.
  - **Indicadores da semana** (agenda pessoal, no fim da página; o botão *Indicadores* no topo leva até eles): horas
    ocupadas na semana, de segunda a sexta e no fim de semana, **sono da semana** (com a média por noite) e **horas
    livres** já descontando o **sono de cada dia**
    (editável por dia da semana, padrão 8h, salvo na conta; mudança ainda não salva fica em laranja, com aviso e
    *Descartar*). Ocupado = tarefas com horário (sem duração: 30 min; o que
    se cruza conta uma vez; puladas não contam). Barra por dia com sono, ocupado e livre.
  - **Choque de horário**: ao criar/editar, o formulário avisa (sem impedir) se o horário bate com outra tarefa pendente
    dos responsáveis: na pessoal, a sua agenda inteira; no grupo, as do grupo dessas pessoas e, se você está entre elas,
    a sua agenda também (tarefas pessoais de outra pessoa nunca aparecem). Ao arrastar, avisa pelo que está na tela.
  - Pessoal: filtro *Pessoais e grupos / Só pessoais / cada grupo*. Grupo: filtro por responsável.
- **Hábitos**: numa tarefa com repetição em dias fixos, ligue *Acompanhar como hábito*. Mostra a **sequência** (🔥, dias
  feitos seguidos), o recorde e o **% do mês** (feitos ÷ devidos até hoje). **Pular não quebra** a sequência; só quebra
  um dia que passou sem fazer. Na aba *Hábitos*, tocar num dos últimos 7 dias marca ou desmarca. Dividir a série
  ("esta e as próximas") começa uma sequência nova.
- **Lembrete** (tarefa com horário): na hora, 5/15/30/60 min antes, 1 dia antes ou 7, 15 ou 30 dias antes; chega como notificação (tarefa
  pessoal: você; de grupo: o responsável ou, sem ninguém, todos os membros). Checado a cada minuto; com a API parada,
  recupera no máximo os últimos 10 minutos.
- **Fixo do financeiro** (só tarefa pessoal): ligue a tarefa a um fixo seu (ex.: "Pagar luz"). Ao concluir, abre
  *Registrar no financeiro?* com o valor do mês; valor diferente do cadastrado vira o **ajuste daquele mês**. Excluir o
  fixo só desliga a tarefa.
- **Listas e etiquetas** (⋮ → *Listas e etiquetas*): nome e cor; excluir não apaga tarefas, só as desliga.
- **Em grupo** (aba *Tarefas* do grupo): mesmas abas e ações; listas/etiquetas do grupo são separadas das suas.
  - **Permissões**: qualquer membro cria, edita, conclui, pula e comenta; **excluir** é de quem criou ou de um admin.
  - **Responsáveis**: ninguém, **pessoas escolhidas** (uma ou várias; tarefa nova já vem com quem cria), **todos do
    grupo** (inclusive quem entrar depois) ou **rodízio** (ordem fixa; precisa de repetição). No rodízio cada
    ocorrência é de uma pessoa, na ordem (pular também passa a vez); em "a partir da conclusão" a vez passa ao
    concluir/pular. *Mudar responsável…* põe uma pessoa só naquela ocorrência. Filtro *Responsável* (todos, minhas,
    cada um).
  - **Com mais de um responsável**: *basta um concluir* (padrão; ex.: lavar a louça) ou *cada um conclui a sua* (ex.:
    academia juntos): cada responsável marca a própria parte ("1/3 fizeram") e a ocorrência fica concluída quando
    todos marcarem; desfazer tira só a sua parte. Quem não é responsável e conclui, conclui para todos.
  - **Levar para um grupo** (⋮ de uma tarefa pessoal): a tarefa vira do grupo, com você como responsável; lista,
    etiquetas e fixo ligado ficam para trás (são pessoais). Histórico e subtarefas vão junto.
  - **Na sua tela de Tarefas** aparecem também as de grupo em que você é responsável (inclusive "todos do grupo"; com
    o nome do grupo, depois das suas na ordem manual; sem filtro de lista/etiqueta).
  - **Comentários** dentro da tarefa (apagar: quem escreveu ou admin).
  - **Avisos**: você virou responsável (não em "todos do grupo"); é a sua vez no rodízio; alguém concluiu a sua;
    comentário novo (para quem criou, responsáveis e quem já comentou); e, todo dia às 8h, a ocorrência de ontem que
    ficou pendente (para os responsáveis que não fizeram a sua parte ou, sem responsável, quem criou). Lembrete vai
    para os responsáveis que ainda não fizeram a sua parte. Nunca avisa quem fez a ação.
  - **Quem sai do grupo** deixa de ser responsável, sai dos rodízios (rodízio de uma pessoa vira responsável fixo) e
    leva os comentários; as tarefas que criou ficam no grupo.

### Frequência - conceitos

- **Compromisso** (menu *Organização → Frequência*): nome, cor, **dias da semana**, horário e duração, início e fim
  opcional do período, **limite de faltas** (número) e, se quiser, uma **tarefa pessoal ligada**. Até 50 por pessoa.
- **Cada dia** que já aconteceu (hoje conta depois do fim do horário) fica **pendente** até você marcar **Presente**,
  **Falta** ou **Sem aula** (feriado, aula cancelada: não conta). Tocar de novo no marcado tira a marcação. Dias que
  ainda vêm aceitam só *Sem aula*. Pendente não conta como falta.
- **Tarefa ligada**: concluí-la num dia do compromisso conta **presença** nesse dia (sem marcação; marcar Falta vale
  mais). Excluir a tarefa só desliga.
- **Cores**: barra de faltas azul; **laranja** quando já faltou e sobram até 2 (ou nenhuma); **vermelha** ao passar do
  limite. Sempre com o texto ("Pode faltar mais 3", "No limite", "Passou do limite").
- **Encontros restantes**: com data de fim, o card mostra quantos ainda vão acontecer de hoje até o fim ("Restam 4
  encontros"), sem os que já passaram (pendentes) e sem os marcados como *Sem aula*.
- **Agenda pessoal**: bloco tracejado com o nome e as faltas; tocar abre *Presente / Falta / Sem aula*. Com a tarefa
  ligada no mesmo dia, aparece um bloco só (o da tarefa, com o selo do compromisso). Os **indicadores da semana**
  somam os compromissos (menos *Sem aula*). **Início**: card com faltas/limite de cada um e os dias pendentes.
- **Importar do SIGAA** (UFRN): na turma virtual, aba *Grupos* → *Frequência*, `Ctrl + A`, copiar e colar no campo (o
  passo a passo fica no "i" ao lado). O texto é lido no navegador e preenche: nome (do código da turma), dias da semana
  (os que se repetem no Mapa de Frequências), início (1ª aula) e fim (última avaliação), horário pelo código (ex.: `T12`
  = 13:00 às 14:40, aulas de 50 min) e o **limite** (aulas da carga horária × faltas permitidas ÷ aulas por dia; ex.:
  72 × 25% = 18 aulas ÷ 2 = 9 dias). Marca *Presente*, *Falta* (`N Falta(s)`) e, se quiser, *Sem aula* nos dias avisados
  nas notícias ("Não haverá aula...") e nos dias de aula que não aparecem no Mapa (feriados); "Não Registrada" fica
  pendente. Tudo aparece para conferir antes de salvar. Importar de novo na mesma matéria só atualiza as marcações.

### Financiamentos - conceitos

- **Simulador** (*Finanças → Financiamentos → Simular*, ou *Simular financiamento* num item de compra do
  planejamento): tipo do bem, novo/usado, preço, entrada, FGTS (imóvel), mês da entrada (1ª parcela no mês seguinte),
  prazo e renda (opcional). A taxa **não** é pedida: a API usa as taxas médias que cada banco informa ao Banco Central
  (dados abertos, modalidade "Aquisição de veículos", "Financiamento imobiliário com taxas de mercado" ou "Aquisição de
  outros bens", pessoa física) e monta três cenários pelos quartis da lista (**boa**, **média**, **alta**). Uma proposta
  do banco entra em *Avançado* (% ao mês ou ao ano) como quarto cenário. Imóvel corrige o saldo pela **TR** (média dos
  últimos 12 meses).
- **Resultado**: SAC x Price (1ª e última parcela, total pago, juros, **CET** = taxa que iguala o valor recebido às
  parcelas, com seguros e tarifas do banco), prazos lado a lado, bancos do mais barato ao mais caro com a parcela de
  cada um, se a parcela cabe em 30% da renda e o preço máximo, gráfico juros x amortização por ano e a tabela de
  parcelas (CSV). Avisos: entrada abaixo de 20% no imóvel, parcela acima de 30% da renda, sem dados do Banco Central.
- **Gastos padrão** (estimativas, editáveis; 0 tira da conta): imóvel = ITBI 3%, registro 1%, avaliação, seguros MIP
  (0,025% do saldo ao mês) e DFI (0,007% do valor), taxa de administração, IPTU e condomínio (apartamento); veículo =
  IOF, tarifa de cadastro, gravame (financiados), emplacamento (0 km) ou transferência e vistoria (usado), IPVA,
  seguro, licenciamento e revisões; outro bem = IOF e tarifa.
- **Simulações salvas** (pessoais ou do grupo): guardam só o que foi preenchido; ao abrir, refazem com as taxas do dia.
- **Financiamento em andamento**: dados do contrato (valor financiado, taxa, SAC/Price, prazo, 1ª parcela e dia,
  seguro sobre o saldo, valores fixos da parcela, índice de correção, banco). Sem a taxa, botões com as médias dos
  bancos. As parcelas são calculadas na hora: parcela paga = vencimento já passou. Mostra saldo devedor, % quitado,
  próxima parcela, fim, juros pagos e a pagar e **quitar hoje** (saldo devedor; economia = parcelas que faltam menos o
  saldo). Índice: meses já divulgados usam o valor real (SGS do Banco Central), os outros a média de 12 meses.
- **Amortização extra**: prévia (prazo e parcela antes e depois, juros economizados) e registro; *reduzir o prazo*
  mantém a parcela, *reduzir a parcela* mantém o prazo.
- **Gastos do bem** (IPVA, seguro, revisão, IPTU, condomínio): mensais ou anuais (mês e dia). Com o **aviso** ligado
  (no dia ou até 15 dias antes), cada participante recebe notificação da parcela (com a sua parte) e dos gastos, às 8h.
- **Nas suas finanças**: liga a parcela (ou a sua parte) a uma despesa fixa pessoal com o valor de cada mês (ajustes
  mensais), atualizada sozinha quando o financiamento muda; no grupo, pode ir sincronizada para os fixos do grupo.
  Excluir o financiamento apaga esses fixos.
- **Grupo** (aba *Financiamentos*): todos veem e editam; a parte de cada membro (%, soma 100, igual ao criar); excluir
  só quem cadastrou ou admin. Quem sai do grupo deixa de ter parte.

### Simulador do financeiro - conceitos

- **Onde**: *Financeiro → Simulador* (só pessoal; grupos continuam com o Planejamento). Toda a conta é da API.
- **Base de cada mês**: fixos daquele mês (com fim e ajustes, ou seja, parcelas acabam) + média dos ocasionais dos últimos
  3, 6 ou 12 meses completos que têm lançamentos (como no Planejamento). Investimento em categoria "Investir" conta como
  sobra. *Sem mudanças* = saldo de hoje + base, mês a mês.
- **Ganhos e gastos livres**: valor por mês de um mês até outro (ou até o fim) ou só uma vez.
- **Investimento**: já investido + aporte por mês (sai do saldo, opcional), rendendo % do CDI, % da Selic, IPCA + taxa,
  prefixado ou poupança (0,5% + TR com a Selic acima de 8,5% ao ano; senão 70% da Selic + TR). CDI, Selic, IPCA e TR são
  a média dos últimos 12 meses do Banco Central (SGS 4391, 4390, 433 e 7811; sem dados, valores padrão e aviso). IR
  regressivo por aporte (22,5% até 6 meses, 20% até 1 ano, 17,5% até 2 anos, 15% depois); poupança isenta.
- **Resultado**: saldo no fim (simulado = em conta + investimento líquido), diferença para *sem mudanças*, rendimento,
  aportado, IR se resgatar tudo, 1º mês negativo; gráficos *saldo sem mudanças x simulado* e *aportado x rendimento*.
  *Reais de hoje* divide cada mês pela inflação projetada (IPCA) acumulada.
- **Salvas**: guardam só o que foi digitado (até 50); ao abrir, refazem com os lançamentos e taxas do dia. Marque 2 ou
  3 para comparar o saldo simulado no mesmo gráfico.

### Entregas - conceitos

- **Cadastro**: código de rastreio (letras, números e hífen, 6 a 40; espaços somem e vira maiúsculo), nome do item, foto
  (opcional), endereço salvo (o padrão já vem marcado) e, se quiser, um grupo. A transportadora é descoberta pelo
  17TRACK.
- **Rastreio**: ao cadastrar, a API registra o código no 17TRACK e lê os eventos; depois, a cada hora (até sair para
  entrega ou ser entregue), ou à mão em *Atualizar agora* (no máximo a cada 5 min). Guarda até 80 eventos (o mais novo
  primeiro), situação, transportadora, origem e previsão.
- **Etapas**: postado → em trânsito → saiu para entrega (ou disponível para retirada) → entregue. Problema (tentativa
  sem sucesso, exceção, rastreio expirado) aparece em vermelho na etapa onde parou.
- **Avisos** (dono e membros do grupo; nunca na 1ª leitura): saiu para entrega, para retirar, entregue, problema,
  **aguardando pagamento** (taxa/imposto, pelo texto do último evento: "aguardando pagamento", "tributado"...) e
  **parada** há 7 dias sem novidade (uma vez por parada).
- **Transportadora**: o 17TRACK detecta sozinho, mas confunde alguns códigos: o da Shopee (BR + 12 a 14 dígitos + letra)
  já vai como SPX Express. A pessoa também escolhe a transportadora na entrega; se o 17TRACK tinha registrado outra, a API
  troca uma vez (ele aceita até 5 trocas por código).
- **Passos à mão**: dá para anotar uma etapa (postado, em trânsito, saiu para entrega, para retirar, entregue), com dia,
  hora, texto e local, ou só **Marcar como entregue**. A situação mostrada é a mais avançada entre o rastreio e os passos;
  quando o rastreio trouxer algo à frente, ele assume. Passo à mão não gera aviso.
- **Histórico**: entregue há mais de 7 dias vai para o histórico sozinho (4h); dá para arquivar e desarquivar à mão.
- **Endereços**: apelido, quem recebe, CEP (busca no ViaCEP), rua, número, complemento, bairro, cidade e UF; um é o
  padrão. Também em *Meu perfil*. Apagar um endereço deixa as entregas sem endereço.

### Veículos - conceitos

- **Cadastro**: tipo, apelido, marca/modelo/ano (à mão ou pela **FIPE**, que preenche os três), placa, cor, combustível,
  tanque, foto, km atual (vira a 1ª leitura) e, se quiser, a **tabela sugerida** de manutenção do tipo (intervalos comuns,
  editáveis). Até 20 veículos por pessoa; vendido ou parado pode ser **arquivado** (os avisos param).
- **Km**: leituras com data (manuais ou vindas de um gasto com km). Km fora de ordem (menor que uma leitura anterior ou
  maior que uma posterior) é recusado. **Ritmo** = km por dia entre as leituras dos últimos 180 dias (pelo menos 7 dias
  entre a primeira e a última); **km de hoje** = última leitura + ritmo (até 90 dias).
- **Vencimento**: item vence em *última vez + X km* ou *última vez + Y meses*, o que vier primeiro (pelo ritmo, o app
  calcula a data esperada do km). "Chegando": faltam até 10% do intervalo (mín. 200 km) ou 15 dias; revisão: 500 km ou 30
  dias; documento: 30 dias. Item sem "última vez" fica sem previsão até ser marcado feito.
- **Gastos**: abastecimento (litros, combustível, posto, tanque cheio) e outros tipos. **Consumo** = km entre dois tanques
  cheios ÷ litros colocados nesse trecho (os parciais do meio entram; abastecimento sem litros quebra a conta). Com
  *Lançar no meu financeiro*, vira uma despesa de quem lançou ("Abastecimento - Gol", categoria escolhida, padrão
  Transporte) e, se marcar, vai sincronizada para grupos; editar ou excluir o gasto muda o lançamento (mês, banco e
  observações ficam como a pessoa deixou no financeiro). Marcar manutenção feita, revisão feita ou documento pago com valor
  também lança o gasto.
- **Compartilhar** (só o dono): com amigos e grupos, com **Pode ver**, **Pode lançar** (km, gastos, manutenção feita,
  documento pago) ou **Pode editar** (também dados, itens, revisões e documentos). Quem recebe vê "De Fulano". Cada um
  edita só os próprios gastos; o lançamento vai para o financeiro de quem lançou.
- **Avisos** (push, às 9h, dono e quem pode lançar): perto de vencer e vencido, uma vez em cada etapa (volta a valer
  quando é feito ou renovado).

### Notas - conceitos

- **Nota** (menu *Organização → Notas*, ou aba *Notas* do grupo): título e texto em **markdown** (até 200 mil
  caracteres). O editor **Visual** mostra a estrutura pronta e grava markdown: barra de botões (títulos, negrito,
  itálico, riscado, código, link, listas, checklist, citação, bloco de código com cores, divisória, tabela e imagem),
  atalhos (`Ctrl+B`, `Ctrl+I`) e markdown digitado vira estrutura (`## `, `- `, `[ ] `, `**texto**`). Digitar `/` abre
  a lista de blocos. **Markdown** mostra o código para editar à mão; **Lado a lado** (computador) mostra o código e a
  nota pronta, e a checklist pode ser marcada na prévia. O modo fica lembrado no aparelho.
- **Salvar automático**: 1 s depois de parar de digitar. Cada gravação leva a versão que a pessoa tinha; se outra aba
  ou pessoa salvou antes, aparece o aviso com *Ver a versão nova* ou *Manter a minha* (nada se perde sem perguntar).
- **Organização**: pastas, etiquetas com cor, ícone (emoji) e cor da nota; **fixar** (aparece primeiro),
  **arquivar** (sai da lista sem excluir) e **lixeira** (some de vez depois de 30 dias; só quem criou ou o admin do
  grupo manda para a lixeira, restaura ou apaga de vez). Busca no título e no texto, filtro por pasta e etiqueta.
- **Modelos**: prontos (reunião, aula, diário, lista de compras) e os seus (nota marcada como modelo, só pessoal; fica
  na aba *Modelos* e aparece em *Nova nota*, também no grupo).
- **Links entre notas**: `[[Nome da nota]]` (digitar `[[` sugere as notas). `Ctrl + clique` abre; o rodapé lista os
  links (o que não existe é criado ao tocar) e onde a nota é **citada**.
- **Ligações**: nota pessoal com uma tarefa pessoal ou um compromisso da *Frequência*; nota do grupo com uma tarefa do
  grupo. O menu do compromisso e da tarefa pessoal tem *Notas*, que abre a lista filtrada.
- **Fotos**: enviadas do aparelho (reduzidas para até 1600 px), guardadas pela API e mostradas só para quem pode ver
  a nota. Foto tirada do texto é apagada depois de 1 hora; nota apagada leva as fotos junto.
- **Grupo**: todos os membros leem e editam; **Atividade** mostra quem criou, editou (edições seguidas viram uma
  linha), arquivou, mandou para a lixeira ou restaurou.
- **Extras**: palavras e tempo de leitura no rodapé, **Baixar .md** no menu da nota e card no **Início** (fixadas e
  editadas por último). As notas pessoais vão no arquivo da conta (só registro).

### Escola - conceitos

- **Vínculo** (menu *Organização → Escola*): um por curso (graduação, segunda graduação, mestrado, doutorado,
  especialização, técnico...), com instituição, matrícula, semestre de entrada, cor e a **regra de aprovação**: média
  para aprovar, média mínima com nota mínima por unidade, frequência mínima e nota de 0 a 10 ou **conceito** (A, B e C
  aprovam). Padrão da graduação da UFRN: média 6; entre 5 e 6 aprova se toda unidade tiver pelo menos 3; a reposição
  troca a menor unidade; 75% de frequência. Até 10 vínculos e 300 matérias por vínculo.
- **Importar o histórico**: (1) **PDF do SIGAA** (*Ensino → Emitir Histórico*), lido **no navegador** com o pdf.js (o
  arquivo não sai do aparelho; só a lista de matérias vai para a API); (2) **IA**: PDF ou foto do histórico ou boletim de
  qualquer instituição (até 3 arquivos, 15 MB somados, 5 leituras por dia por pessoa e o limite diário da IA do
  servidor); o arquivo vai para o Gemini e nada fica guardado. Nos dois casos aparece a **prévia** (o que será criado e
  atualizado, dá para desmarcar); mesma matéria (semestre + código, ou nome) é atualizada, nada é apagado. A carga
  horária exigida do histórico vai para o vínculo. Matéria em andamento sem compromisso **liga sozinha** ao compromisso
  da Frequência com o código ou o nome dela.
- **Colar a tela inicial** (Portal do Discente, `Ctrl + A`): lida no navegador (`parseSigaaHome`). Prévia com o que casa
  com as matérias do semestre (pelo nome): **atividades** ("Tarefa:" vira trabalho, "Avaliação:" vira prova; a mesma de
  novo só atualiza o prazo; marca quais viram tarefa e o lembrete), **turmas** (sala e horário traduzido do código, ex.:
  24T34 = seg e qua 14:55 às 16:35; marca quais viram compromisso na Frequência, com o limite de faltas pela frequência
  mínima; turma sem matéria cria a matéria), **índices** (MC, IRA, MCN...) e carga pendente (guardados no vínculo e
  mostrados ao lado da conta do app), **entrada e orientador**, e as **novidades** das turmas (vão para a matéria). Horário
  com dois blocos no mesmo dia ou dias extras numa parte do semestre: entra o principal e a prévia avisa o que fica de fora.
  A prévia também avisa turma no **mesmo horário** de um compromisso da Frequência ou de outra turma, usa o **prazo escrito
  no título** ("até 03/12 às 10:00") quando difere do SIGAA, deixa **escolher a matéria** de uma atividade cujo nome não
  casa, ajustar o **lembrete de cada atividade** e criar a tarefa que faltou numa já importada (a já importada com tarefa
  só muda o prazo; o lembrete que a pessoa ajustou fica). Cada leitura dos índices entra no **histórico** (gráfico de IRA
  e MC); passou de 7 dias sem colar, a Escola sugere colar de novo. Novidade trazida aparece como **selo** no cartão da
  matéria até a página dela ser aberta.
- **Para entregar**: no topo da Escola e no Início, as atividades pendentes atrasadas (até 30 dias) e dos próximos 7 dias de
  todas as matérias. Com tarefa ligada, entregue = tarefa concluída (concluir nas Tarefas marca entregue; voltar para
  pendente na Escola reabre a tarefa).
- **Colar notas** (SIGAA, turma virtual → *Ver notas*, `Ctrl + A`): lê unidades, reposição, resultado, faltas e
  situação, acha a matéria pelo código e semestre e mostra antes de salvar. O texto não vai para a API.
- **Contas (sempre da API)**: unidade com avaliações com nota usa a média delas pelo peso; média parcial, média final
  com a reposição, situação pelas notas (aprovado, aprovado por nota, recuperação, reprovado); **IRA** = média final
  ponderada pela carga horária (aprovadas e reprovadas com média), geral e por semestre (gráfico); **progresso** =
  horas cumpridas (aprovadas, dispensadas, aproveitadas) por tipo contra as exigidas e semestres que faltam no ritmo
  dos já feitos.
- **Avisos** (`SCHOOL_RISK`, com push): média parcial abaixo da média para aprovar ou faltas a 2 do limite, uma vez por
  motivo (volta a valer quando sai do risco). Confere ao salvar as notas e todo dia às 19h, só em vínculos ativos.
- **Por matéria**: provas e trabalhos (data, horário, unidade, peso e nota; com data viram **tarefa** com lembrete, e a
  tarefa muda junto ao editar), links de acesso rápido (até 12, só `http(s)`), professor, e-mail, sala e horário,
  **pasta no módulo Notas** (criada na hora, abre as Notas já nela) e **compartilhar com um grupo**: os membros veem
  links, professor, sala e as próximas avaliações, **nunca as notas**. Quem sai do grupo descompartilha as dele.
- **Busca geral** acha as matérias pelo nome, código, professor, sala e curso. No arquivo da conta (`@13`) os vínculos
  vão como registro (matérias, notas, links e nomes das avaliações).

### Concursos - conceitos

- **Onde fica**: *Escola → Concursos* (`/escola/concursos`), com as abas Questões, Simulados, Revisão, Desempenho,
  Plano e Base (só admin). Faz parte do módulo Escola (esconder a Escola esconde os dois).
- **Base única do app**, cuidada pelos admins: importar arquivos JSON no formato do TechConcursos (`prova` ou `fonte` +
  `questoes`; extras aceitos: `origem` GERADA/INEDITA, `estilo`, `dificuldade` FACIL/MEDIA/DIFICIL e, na discursiva,
  `tipo: DISCURSIVA`, `padraoResposta`, `criterios[{nome, pontos}]`, `pontos`, `linhas`), com prévia; questão de prova
  não repete pelo número, as outras pelo texto. **Gerar com a IA** só pelo admin, como **rascunho** para revisar e
  publicar. O app já vem com 8 discursivas geradas no estilo FGV para tribunais (TI), gravadas uma vez ao subir.
- **Dificuldade**: a de origem (ou a que o admin/IA classificou) até 10 respostas; depois, pelo acerto de todos na
  primeira resposta de cada pessoa (75% ou mais = fácil, 45% ou mais = média, abaixo = difícil).
- **Simulado**: pelo **modelo** (blocos com disciplinas, quantidade e mínimo de acertos, discursivas, pontos, tempo,
  mínimo total e "erro anula acerto") ou **montado** (até 10 blocos, 200 questões e 5 discursivas). O sorteio prefere
  questões que a pessoa ainda não fez. Até 3 em andamento; o tempo vem do servidor e, vencido (com 2 min de folga), fecha
  sozinho. Anulada conta como acerto. Resultado por bloco, nota e aprovação pelas regras do modelo (pendente até
  corrigir as discursivas).
- **Discursiva com IA**: o texto vai ao Gemini com o enunciado, o padrão de resposta e os critérios; volta a nota por
  critério (passos de 0,25), pontos fortes, o que faltou e um resumo. Limite por pessoa configurável na aba Base (padrão
  4 por dia e 20 em 30 dias), sem limite para admin; o `AI_DAILY_LIMIT` do servidor vale para todos. Questão de um
  simulado em andamento não mostra o gabarito nem corrige fora dele até o simulado terminar.
- **Revisão**: errou, a questão entra na fila e volta em 1, 3, 7 e 15 dias; acertou na data, avança; errou de novo,
  recomeça.
- **Plano**: nome, modelo, data da prova (opcional), meta diária e disciplinas com peso (1 a 3); a meta da semana se
  divide pelo peso e o feito conta as respostas da semana. Botão cria uma tarefa por disciplina (etiqueta "Concursos",
  para domingo), uma vez por semana.
- **TJ-RN**: modelo pelo edital FGV 2023 (Analista Judiciário, Análise de Sistemas): Português 20, Direito Constitucional
  e Administrativo 10, Legislação Específica 10, Conhecimentos Específicos 30 (mínimo 15), 35 acertos no total, 2
  discursivas valendo 30 (mínimo 15), 5 h. O próximo concurso está previsto, ainda sem banca.
- **Arquivo da conta** (`@14`): plano, simulados, respostas e discursivas corrigidas, só como registro.

### Preços - conceitos

- **Item**: nome do produto (marca e modelo ajudam), na **lista de desejos** pessoal ou num **grupo** (membros veem e
  editam; excluir é de quem criou ou de admin). Item do **planejamento** pode ganhar acompanhamento: com *Atualizar o valor
  no planejamento*, a compra passa a valer o menor preço.
- **Fontes**: (1) **Buscapé**: a API acha a página do produto pelo nome (uma vez) e lê as lojas (preço à vista, parcelado e
  link) e o histórico do menor preço dos últimos dias; (2) **links** de lojas colados (até 5; a loja que não libera o preço
  fica marcada); (3) preço **anotado** (loja, valor, dia), que vale como oferta por 7 dias; (4) **botão do navegador**: na
  página da loja, lê nome e preço ali mesmo e abre o LifePedia para confirmar (nada é salvo sem confirmar).
- **Conta**: um preço por loja, dia e origem; o menor preço do dia forma o gráfico; mínimo, média e máximo dos últimos 90
  dias; variação contra 7 e 30 dias atrás.
- **Avisos**: chegou no **preço-alvo** ou **caiu** pelo menos X% (5 a 30, padrão 10) desde a consulta anterior; só avisa de
  novo se baixar mais (ou depois de subir de novo). Vai para quem criou ou, se marcado, para todo o grupo.
- **Consulta**: todo dia às 8h30 (o que não foi consultado nas últimas 20 h) e em *Atualizar agora* (no máximo a cada 15
  min por item e 20 por hora por pessoa). Cota diária total em `PRICE_DAILY_CHECKS` (painel do admin) e itens por pessoa em
  `PRICE_MAX_WATCHES`.

### Busca - conceitos

- **Busca geral** (`/api/search`): cada módulo responde pelo que é dele e só com o que a pessoa vê (o dela, o dos grupos
  em que é membro e o compartilhado com ela); módulos escondidos no perfil ficam fora. Texto sem acento e sem maiúscula
  (`search_norm` = `unaccent` + `lower`); cada palavra precisa aparecer em algum campo ou, nas de 5 letras ou mais, ser
  parecida (trigramas, `pg_trgm`). Relevância: semelhança com o texto todo e bônus quando o título começa com ele. Precisa
  de 2 letras ou de um filtro; filtros de período, valor e entrada/saída deixam só os tipos que têm aquilo.
- **Paleta** (Ctrl K, "/" ou lupa): resultados por tipo (5 de cada, "ver mais" mostra 20), prévia com os detalhes, soma
  dos lançamentos achados com atalho para a lista, telas do menu e ações rápidas. Dentro de um grupo começa só nele.
  Buscas e itens recentes ficam **só neste aparelho e só até sair** da conta.
- **Nas listas** (`?busca=`): Lançamentos busca em todos os meses (com período e valor vindos da paleta), soma tudo o que
  achou e permite marcar para mudar categoria, mês ou banco e excluir de uma vez (tudo ou nada). Fixos e as abas de
  lançamentos e fixos do grupo filtram na API; Tarefas usa a busca geral; as demais listas filtram no navegador.
- **Banco**: a migração V41 cria as extensões `unaccent` e `pg_trgm` (vêm na imagem `postgres`); o usuário do banco
  precisa poder criar extensão (o do compose pode).

### Retrospectiva - conceitos

- **O que é** (`/retrospectiva`): o ano da pessoa em números, um cartão por módulo que ela usa e não escondeu no perfil
  (cartão sem dado não aparece). O primeiro cartão é o destaque do ano. Anos: do cadastro da conta até o atual; o ano
  corrente conta até hoje (fuso `TIME_ZONE`). Em janeiro, a página abre no ano que acabou.
- **Números** (sempre da API, `GET /api/retrospective[/{ano}]`, só da própria pessoa): ganhos x gastos com fixos (ajuste de
  cada mês) e ocasionais pelo mês, como no resumo do financeiro, investimento à parte, quanto sobrou e as 5 maiores
  categorias; tarefas concluídas sem contar hábitos (por mês, mês mais produtivo, de grupo), dias de hábito feitos e a
  maior sequência de um hábito; notas criadas;
  presença nos compromissos (marcações); média do ano e índice até o fim do ano do vínculo com mais matérias; questões
  resolvidas, acerto, discursivas e simulados; km rodados pelas leituras, abastecimentos e gasto com os veículos da
  pessoa; entregas recebidas; níveis de conquista; grupos novos e mensagens. Contas agregadas no banco, nada é gravado.
  Porcentagens arredondam para baixo e nunca mostram 0% ou 100% quando não são exatas (99,7% vira 99%).
- **Onde aparece**: cartão "Seu ano no LifePedia" no Início de 1º de dezembro a 31 de janeiro (o x fecha até o ano
  seguinte, lembrado no aparelho); o ano todo pelo menu do
  usuário (*Retrospectiva do ano*) e pela busca (ação rápida).
- **Compartilhar**: a imagem (PNG 1080 x 1350, nas cores do tema) é desenhada no próprio navegador e vai pelo
  compartilhar do aparelho ou é baixada; não existe link público. Por padrão mostra só contagens e porcentagens, sem
  nomes (categoria, curso); valores em reais e nomes só ligando "Incluir valores e nomes" (desligada e travada com
  "ocultar valores" ligado).

## Arquitetura

```
                ┌──────────────────────┐
  navegador ───►│ lifepedia-web        │  React + TypeScript + Vite + Tailwind + shadcn/ui
  app (PWA) ───►│ (nginx no container) │  instalável no celular/desktop (manifest + service worker)
                └──────────┬───────────┘
                           │ /api/*  (mesmo host; proxy do Vite em dev / nginx no container)
                ┌──────────▼───────────┐
  app mobile ──►│ lifepedia-api        │  Spring Boot 4 · Java 21 · Spring Security (JWT HS256)
   (futuro)     │                      │  JPA/Hibernate · Flyway
                └──────────┬───────────┘
                ┌──────────▼───────────┐
                │ PostgreSQL 17        │
                └──────────────────────┘
```

## CI

GitHub Actions em `.github/workflows/`: **API** (Checkstyle, testes, imagem Docker) só quando muda código em `lifepedia-api/`,
**Web** (lint, testes, build) só quando muda código em `lifepedia-web/` (alterar só `.md` não dispara) e **Segredos** (gitleaks) em todo push/PR na `main`.

## Projetos

Monorepo (um único repositório git nesta pasta) com três projetos:

| Pasta | Stack | Descrição |
|---|---|---|
| [`lifepedia-api/`](lifepedia-api/README.md) | Java 21, Spring Boot 4, PostgreSQL | API REST de todos os módulos |
| [`lifepedia-web/`](lifepedia-web/README.md) | React 19, TypeScript, Vite, Tailwind v4, shadcn/ui | Front web, instalável como app (PWA) |
| [`lifepedia-mobile/`](lifepedia-mobile/README.md) | a definir | App nativo (ainda não iniciado; hoje o celular usa o PWA) |

Os arquivos da raiz (`README.md`, `AGENTS.md`, `docker-compose.yml`, `.env.example`) são a "cola" entre eles.

## Como rodar

Pré-requisitos: Docker Desktop. Para desenvolver fora do container: JDK 21, Maven (ou `./mvnw`), Node 24.

### Tudo em containers (jeito mais simples)

```bash
cp .env.example .env        # e preencha JWT_SECRET e DB_PASSWORD com valores aleatórios
docker compose up -d --build
```

| Serviço | URL |
|---|---|
| Front | http://localhost:3080 (ou http://127.0.0.1:3080; outro endereço precisa entrar em `CORS_ORIGINS` no `.env`) |
| API | http://localhost:8080 (health: `/actuator/health`) |
| Postgres | `localhost:5440` · db e usuário `lifepedia`, senha em `.env` |

Todas as portas escutam **só em `127.0.0.1`** (variável `BIND_ADDRESS`): outros dispositivos da rede não acessam.

Os containers usam `restart: unless-stopped`: sobem de novo sozinhos junto com o Docker.
Os dados ficam no volume `lifepedia-db` e as imagens (fotos de perfil, grupos e itens do planejamento) no volume
`lifepedia-uploads` (sobrevivem a `docker compose down`; só somem com `down -v`).

Comandos úteis:

```bash
docker compose ps                    # status
docker compose logs -f api           # logs da API
docker compose up -d --build api     # rebuild só da API depois de mudar código
docker compose down                  # para tudo (mantém os dados)
```

### Desenvolvimento com hot reload (híbrido)

Banco no container, API e front rodando local:

```bash
docker compose up -d db                                            # só o Postgres (porta 5440)
cd lifepedia-api && ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev   # API em :8080 (lê ../.env)
cd lifepedia-web && npm install && npm run dev                     # front em :5173 (proxy /api -> :8080)
```

> Se o stack completo estiver no ar, pare a API do container antes (`docker compose stop api`) para liberar a porta 8080.

### Dados de teste locais

Nenhum usuário é semeado: crie o seu pela tela de cadastro. Use uma senha só desse ambiente e nunca reaproveite
credenciais de teste fora dele.

## Deploy (Coolify)

Produção usa o `docker-compose.prod.yml`: nenhuma porta publicada (o proxy do Coolify, Traefik, atende HTTPS e fala
com o serviço `web` pela rede interna), limites de memória (db 512 MB, API 1 GB com heap em 70%, web 128 MB; cabe numa
VPS de 4 GB com o Coolify) e `COOKIE_SECURE` sempre ligado.

1. **Coolify** → New Resource → repositório (GitHub App) → build pack **Docker Compose**, arquivo
   `/docker-compose.prod.yml`.
2. Serviço `web`: domínio `https://app.seudominio.com.br` (porta interna 8080). O certificado sai sozinho.
3. Variáveis (o deploy falha se faltar alguma obrigatória):

   | Variável | Valor |
   |---|---|
   | `JWT_SECRET` | aleatório, 48 bytes (comando no `.env.example`); **diferente** do local |
   | `DB_PASSWORD` | aleatório; vale só na criação do volume do banco (trocar depois: `ALTER USER`) |
   | `CORS_ORIGINS` | o endereço público, ex.: `https://app.seudominio.com.br` |
   | `TIME_ZONE` | opcional, padrão `America/Sao_Paulo` |
   | `GOOGLE_CLIENT_ID` | opcional: login com Google (ver abaixo); vazio = sem botão |
   | `VAPID_PUBLIC_KEY` / `VAPID_PRIVATE_KEY` | opcional: notificações push (ver abaixo); vazias = sem push |
   | `VAPID_SUBJECT` | com o push: contato, ex.: `https://app.seudominio.com.br` ou `mailto:...` |
   | `AI_API_KEY` | opcional: chave do Gemini para a importação pelo site (ver abaixo); vazia = só o agente da pessoa |
   | `AI_MODEL` / `AI_TIMEOUT` / `AI_DAILY_LIMIT` | opcionais: modelo (`gemini-3.5-flash-lite`), tempo máximo da leitura (`180s`) e usos da IA por dia somando todas as contas e todos os recursos (importação, Escola, daily, Concursos; `100`, contado no banco) |
   | `ADMIN_EMAIL` | opcional: e-mail da conta que é sempre admin (painel `/admin`), promovida só ao entrar com Google de e-mail confirmado; vazio = nenhuma fixa |
   | `ARCHITECTURE_QUOTA` / `ARCHITECTURE_MAX_MODEL` | opcionais: espaço de cada conta para maquetes e anexos (`300MB`) e tamanho máximo de uma maquete comprimida (`100MB`); os arquivos ficam no volume de uploads |
   | `INTEGRATIONS_KEY` | opcional: chave AES (32 bytes em base64, `openssl rand -base64 32`) que cifra os tokens das contas ligadas (GitLab, GitHub, Google Agenda); vazia = só o Duolingo. **Não perca nem troque**: os tokens salvos deixam de abrir |
   | `TRACK17_API_KEY` | opcional: chave da API do **17TRACK** (rastreio das entregas, ver abaixo); vazia = entregas salvas sem atualização automática |
   | `PRICE_DAILY_CHECKS` / `PRICE_MAX_WATCHES` | opcional: consultas de preço por dia (padrão 300) e itens acompanhados por pessoa (padrão 30) |
   | `FIPE_TOKEN` | opcional: token da API da **Tabela FIPE** ([fipe.parallelum.com.br](https://fipe.parallelum.com.br)); vazio = 500 consultas por dia sem cadastro |
   | `GOOGLE_CLIENT_SECRET` / `APP_URL` | opcionais: Google Agenda nas integrações (ver abaixo) e o endereço público do site para a volta do Google (vazio = 1ª origem do `CORS_ORIGINS`) |
   | `DB_USER` | opcional, padrão `lifepedia` |

4. Deploy. O primeiro build demora (Maven e npm baixam tudo).

**Login com Google** (opcional): no [Google Cloud Console](https://console.cloud.google.com/), crie (ou escolha) um
projeto e abra *Google Auth Platform* (antes *APIs e serviços → Tela de permissão OAuth*):

1. *Branding*: nome do app, e-mail de suporte e o domínio de produção em *Domínios autorizados*.
2. *Público-alvo*: **Externo** e **Publicar app** (em "Teste" só entram os e-mails listados como testadores). Com
   os escopos básicos (`openid`, `email`, `profile`) não há verificação do Google.
3. *Clientes* → *Criar cliente* → tipo **Aplicativo da Web** → *Origens JavaScript autorizadas*: o domínio público
   exato, com `https` e sem barra no fim (ex.: `https://app.seudominio.com.br`) e, para testar local,
   `http://localhost`, `http://localhost:3080` e `http://localhost:5173`. Sem URIs de redirecionamento.
4. Copie o **ID do cliente** para `GOOGLE_CLIENT_ID` (Coolify e, se quiser local, `.env`) e reinicie a API. Mudança de
   origem no Console pode levar alguns minutos para valer.

Não há secret: a API só confere a assinatura do token do Google com o ID. O mesmo botão serve para entrar, cadastrar
e vincular a conta em *Meu perfil*.

**Google Agenda nas integrações** (opcional, usa o mesmo cliente do login): defina `INTEGRATIONS_KEY` e, no Console:

1. *Acesso a dados* → *Adicionar ou remover escopos*: `https://www.googleapis.com/auth/calendar.readonly` → *Salvar*.
   É escopo sensível: sem a verificação do Google, com o app publicado, a tela de permissão mostra "O Google não
   verificou este app" (*Avançado* → *Acessar*) e vale para até 100 pessoas; em modo *Teste* só entram os testadores e
   a conexão vence a cada 7 dias.
2. *Clientes* → o mesmo cliente do login → *URIs de redirecionamento autorizados*:
   `https://app.seudominio.com.br/api/integrations/google/callback` (e
   `http://localhost:3080/api/integrations/google/callback` para testar local) → *Salvar*.
3. No mesmo cliente, *Chaves secretas do cliente* → *Adicionar chave secreta*; copie na hora (o Google só mostra uma vez)
   para `GOOGLE_CLIENT_SECRET`. `APP_URL` = o endereço público, igual ao da URI acima sem o caminho.

**GitLab e GitHub** não precisam de nada no servidor além do `INTEGRATIONS_KEY`: cada pessoa cola o próprio token na
página *Integrações*. GitLab da empresa precisa abrir na internet (https, porta 443): o servidor não acessa rede interna nem VPN.

**Entregas** (opcional): crie a conta em [api.17track.net](https://api.17track.net), copie a *Security Key* e coloque em
`TRACK17_API_KEY`. O plano gratuito tem uma **cota de rastreios** (cada código novo gasta 1; consultar de novo não gasta) e
um teto por dia: o uso aparece em *Dashboard → Sistema → Limites dos serviços*. A API registra o código ao cadastrar e
consulta as entregas não entregues a cada hora (job a cada 15 min, até 400 por vez, 40 por chamada). Cada pessoa cadastra
até 15 entregas novas por dia e tem até 60 em andamento.

**Veículos / Tabela FIPE** (opcional): funciona sem nada com a API pública da parallelum (500 consultas por dia; listas de
marcas, modelos e anos ficam 1 dia na memória da API). Para mais, crie um token grátis em
[fipe.parallelum.com.br](https://fipe.parallelum.com.br) e coloque em `FIPE_TOKEN`. O uso do dia aparece em *Dashboard →
Sistema → Limites dos serviços*. O valor de cada veículo é lido de novo a cada 20 dias (job às 5h).

**Importação pelo site** (opcional): crie a chave no [Google AI Studio](https://aistudio.google.com/apikey), num projeto
com **cobrança ativa**, e coloque em `AI_API_KEY` (Coolify e, se quiser local, `.env`). A assinatura Google AI (Pro ou de
estudante) não cobre a API. Sem cobrança a chave cai no plano gratuito, em que o Google pode usar o conteúdo para melhorar
produtos e pessoas podem revisá-lo, e a Política de privacidade do app promete o contrário: não use chave gratuita com
documentos reais. Defina um teto de gastos no projeto do Google, porque a chave é uma só para todas as contas.

**Notificações push** (opcional): gere um par de chaves VAPID (uma vez; **diferente** do local) e coloque no Coolify:

```bash
node -e "const k=require('crypto').generateKeyPairSync('ec',{namedCurve:'prime256v1'}).privateKey.export({format:'jwk'});console.log('VAPID_PUBLIC_KEY='+Buffer.concat([Buffer.from([4]),Buffer.from(k.x,'base64url'),Buffer.from(k.y,'base64url')]).toString('base64url'));console.log('VAPID_PRIVATE_KEY='+k.d)"
```

`VAPID_SUBJECT` = o endereço do app (`https://...`) ou um `mailto:`. A privada é segredo (nunca no git); a pública
vai para o navegador. Trocar as chaves invalida as inscrições: cada pessoa ativa de novo no aparelho.

**Chat (SSE)**: as conexões ficam na memória da API, então o compose roda **uma instância** da API (com mais de uma,
mensagens de uma não chegariam às conexões da outra). O nginx não segura os eventos (`X-Accel-Buffering: no`) e a API
manda um "ping" a cada 25 s para o proxy não fechar a conexão.

O nginx do web confia no `X-Forwarded-For` só vindo de rede privada (o Traefik) e usa o último IP de fora da rede:
o limite de login por IP vale por cliente e não dá para forjar. Com a **Cloudflare**, deixe o registro DNS como
"DNS only" (nuvem cinza); com o proxy dela ligado, todos os acessos chegariam com IPs da Cloudflare.

**Backups**: o Coolify não copia os volumes deste compose. Faça `pg_dump` diário do banco e copie o volume
`lifepedia-uploads` (fotos) para fora do servidor (ex.: `rclone` para Cloudflare R2/Backblaze B2), e teste restaurar.

## Segurança

Os dados são sensíveis, então a segurança é parte do projeto, não um extra. Resumo do que está implementado:

| Tema | Como está |
|---|---|
| Senhas | **BCrypt custo 12** (hash com salt; nunca texto puro). Hashes antigos são atualizados no login. Senha mín. 8 caracteres |
| Sessão no navegador | JWT (HS256) em **cookie HttpOnly + Secure + SameSite=Strict**, `Path=/api`. O JavaScript não lê o token (protege contra roubo via XSS). O token só carrega o id do usuário e o id da sessão. Cada login cria uma **sessão no banco**: o token só vale enquanto ela existe (sair, ou excluir a conta, invalida na hora). Sem "lembrar de mim": cookie de sessão do navegador e 8h; com: cookie persistente de 30 dias. Sessões vencidas são apagadas toda madrugada |
| Login com Google | Botão oficial (Google Identity Services); a API confere o ID token (assinatura pelas chaves do Google, emissor, **audiência = nosso Client ID**, validade). Cria conta e vincula automaticamente só e-mail **confirmado pelo Google**; ao vincular uma conta que tinha senha, a senha é apagada e as outras sessões saem (quem cadastrou o e-mail de outra pessoa perde o acesso). Conta cujo e-mail nunca foi comprovado e que está ligada a outro Google: o dono comprovado do e-mail assume (o Google de antes sai, a senha é apagada e as sessões saem); com o e-mail já comprovado, o Google vinculado nunca é trocado. Vincular pelo perfil um Google de outro e-mail continua permitido (não dá para tomar o e-mail de ninguém por esse caminho). Mesmo limite por IP do login. Conta sem senha nunca entra por senha. Ação sensível em conta sem senha: login no Google dos últimos 10 min com a conta vinculada |
| CSRF | SameSite=Strict + cabeçalho `X-Requested-With` obrigatório em requisições que alteram dados |
| Força bruta | Limite de login/cadastro por IP (20 / 10 min; IP real do cliente atrás de proxy, sem dar para forjar; IPv6 conta pelo /64). Senha errada atrasa o par e-mail + IP: 5 livres, depois espera de 15 s que dobra até 15 min (a tela de login mostra a contagem e libera o botão no fim); por e-mail, só um teto alto (50 em 15 min) para erros de outra pessoa nunca travarem o dono (que pode entrar de outra rede ou pelo Google). Confirmação de senha (excluir conta, trocar senha): bloqueio por usuário |
| Senha e sessões | Trocar senha pede a atual (conta sem senha: login no Google dos últimos 10 min com a conta vinculada) e encerra as outras sessões. "Sair dos outros aparelhos" no perfil. Logout fecha também o tempo real (chat) daquela sessão; sessão vencida fecha no próximo ping. Sem recuperação por e-mail (o app não envia e-mail): risco aceito, a saída é o Google vinculado ou o admin |
| LGPD | Política de privacidade e Termos de uso publicados (`/privacidade`, `/termos`), com controlador, encarregado e canal do titular. Aceite obrigatório no cadastro e a cada versão nova, gravado com versão e data (`users.terms_version`/`terms_accepted_at`). Direitos do titular no próprio app: acessar e levar os dados (exportar), corrigir (perfil), apagar (excluir conta), revogar consentimento (desvincular Google, desativar push). Sem cookies de rastreio ou publicidade |
| Conta | Excluir pede a senha atual (ou o Google, em conta sem senha) + "EXCLUIR"; apaga tudo do usuário (FKs em cascata, foto de perfil, fotos dos itens e das notas, maquetes e anexos dos projetos de arquitetura no disco) e o cookie. Token de conta que não existe mais é recusado (**401**) em toda requisição |
| Exportar/importar | Só os próprios dados, logado. Exportar: 20/h; importar: 10/h (prévia 60/h); arquivo até 25 MB (nginx), validado inteiro (versão, categorias, valores, datas) antes de gravar — tudo ou nada |
| Enumeração de contas | Login responde igual e no mesmo tempo para e-mail inexistente e senha errada. O cadastro avisa "e-mail já cadastrado" (risco aceito: sem confirmação por e-mail não há como esconder sem confundir a pessoa; limitado por IP) |
| Isolamento | Todo dado tem dono; buscas sempre filtram pelo usuário do token (outro usuário recebe 404) |
| Foto de perfil | Visível para qualquer usuário logado (nunca sem sessão); só o dono troca ou remove. Mesma validação e regravação das imagens de grupo |
| Grupos | Tudo do grupo (itens, métricas, membros, imagem) só para membros; quem não é membro recebe **404**. Ações de admin → 403 para membro comum. Convite direto exige aceite |
| Link de convite | Token aleatório de 256 bits, válido por 7 dias, um por grupo, revogável; entrar exige estar logado |
| Uploads | Só JPEG/PNG até 1 MB (o front já envia recortado em 512 px); a API confere o tipo pelos bytes e as dimensões antes de decodificar e **regrava** um JPEG novo (sem metadados do arquivo). Servido só a membros/convidados |
| Prévia de links | A API busca a página do link (proteção contra **SSRF**): só http(s) nas portas 80/443, só **IPs públicos** (checado na conexão, sem brecha de DNS rebinding), sem proxy/cookies, redirecionamentos revalidados, 12 s e 3 MB no máximo, 20 buscas por usuário a cada 10 min (inclui a busca de produto parecido no Buscapé). A foto é baixada, validada e **regravada** pela API (o navegador nunca carrega imagem de fora). Links só abrem em http(s), em outra aba, sem `Referer` |
| Notas | Nota pessoal só do dono e nota de grupo só dos membros (**404** para os outros); lixeira só de quem criou ou do admin (**403**). O conteúdo é markdown puro: o editor não aceita HTML solto, links só `http(s)`/`mailto` (outra aba, sem `Referer`) e imagem só se for foto enviada pela API para aquela nota (endereço de fora não carrega). Fotos validadas e regravadas em JPEG pela API e servidas só a quem pode ver a nota |
| Financiamentos | Pessoal só do dono e do grupo só dos membros (**404** para os outros); excluir só quem cadastrou ou admin (**403**); partes só para membros do grupo. A busca de taxas e índices é feita pela API (`SafeHttpClient`) nos dados abertos do Banco Central, sem dado do usuário, e guardada no banco (atualiza a cada 6 h; sem resposta, usa taxa padrão e avisa) |
| Busca de usuários | Convite de grupo (só admins) e adicionar amigo: mín. 2 caracteres, até 10 resultados, devolve apenas nome, @username e foto (nunca e-mail) |
| Chat do grupo | Só membros leem, escrevem e recebem o stream (não membro → **404**); editar/apagar só a própria mensagem (403). O stream SSE é por usuário logado e só recebe mensagens de grupos de que ele é membro no envio. Texto puro (sem HTML), até 2.000 caracteres, 30 mensagens/min por pessoa |
| Amigos | Perfil e conquistas de alguém só para quem é amigo (senão **404**); conquistas financeiras nunca aparecem para amigos (só contagem, nunca valores). Pedidos: 30/h por usuário, até 50 sem resposta; aceitar só quem recebeu |
| Administração | Rotas `/api/admin/**` barradas na cadeia do Spring Security (`AdminAccess`, confere no banco a cada requisição: tirar o admin vale na hora) e de novo no controller; sem login **401**, sem admin **403**. O front só esconde o menu e a rota (`RequireAdmin`, que reconfere a conta). Primeiro admin só pelo `ADMIN_EMAIL`, e só com o e-mail comprovado pelo Google (fixo: não perde o acesso nem é bloqueado); os outros só por outro admin, nunca o próprio. Bloquear apaga as sessões (token vale nada na hora, stream do chat fecha) e impede login; o detalhe da conta mostra só cadastro e contagens. Toda ação fica em `admin_audit_log` |
| Arquitetura | Projeto só para o dono e para quem ele compartilhou (amigo aceito ou membro de um grupo do dono); sem acesso → **404**, papel menor → **403** (só ver < comentar < editar; compartilhar e excluir só o dono). Maquete enviada como GLB cru, conferida pela API (cabeçalho, tamanho declarado, bloco JSON) e gravada com nome aleatório; espaço por conta reservado antes do envio. Anexos: imagens regravadas em JPEG; PDF servido com `Content-Security-Policy: sandbox` e `nosniff`. **Link público** (`/maquete/<token>`): única rota de dados sem login (`GET /api/public/architecture/**`), token aleatório de 256 bits, com validade (1 a 365 dias), apagável, limite por IP; mostra só a versão atual e as vistas (nada de comentários, anexos ou e-mail) |
| Integrações e Dev | Tokens das contas externas **cifrados** (AES-256-GCM, chave `INTEGRATIONS_KEY` só no ambiente), nunca devolvidos nem logados; contas, eventos, repositórios, MRs e issues só do dono (**404** para os outros). Chamadas ao GitLab/GitHub/Google/Duolingo só pelo `SafeHttpClient` (GitLab da empresa: só https, porta 443, IP público). Google: OAuth com `state` cifrado ligado à pessoa e ao navegador (cookie curto HttpOnly só na rota da volta; 10 min, uso único), só `calendar.readonly`; desligar revoga. Limites por pessoa para conectar, sincronizar e buscar repositórios. Resumo do daily: só quando a pessoa pede, com o prompt montado na API |
| Entregas | Entrega só do dono e, se ele compartilhou com um grupo, dos membros (os outros recebem **404**); só o dono edita, arquiva, troca a foto ou exclui (**403** para membros). Membros veem só o apelido e a cidade do endereço. Ao **17TRACK** vai só o código de rastreio e ao **ViaCEP** só o CEP (os dois pelo `SafeHttpClient`); link da transportadora só `http(s)`. Limites: 15 entregas novas por dia, 60 em andamento, 30 buscas de CEP por minuto e atualizar à mão no máximo a cada 5 min |
| Veículos | Acesso por `VehicleAccess` (dono, amigo ou grupo com quem foi compartilhado; sem acesso **404**, papel menor **403**): ver < lançar < editar; compartilhar, arquivar e excluir só o dono. Cada um edita só os próprios gastos; o dono e quem edita podem apagar o de outro (o financeiro da pessoa não muda). Lançamento no financeiro só pela fachada `ExpenseLinks` (mesmas regras de categoria e grupo do financeiro). À FIPE vão só os códigos de marca/modelo/ano (validados, `SafeHttpClient`). Limites: 20 veículos, 200 lançamentos por dia, 60 consultas à FIPE por minuto |
| Preços | Item pessoal só do dono; do grupo, só para membros (**404** para os outros); excluir só quem criou ou admin (**403**). Ao Buscapé vai só o nome do produto e às lojas só o link colado, pelo `SafeHttpClient` (http(s), IP público, sem seguir para endereço interno). O botão do navegador roda só quando a pessoa clica, na página da loja, e só abre o LifePedia com nome, preço e link para confirmar. Limites: itens por pessoa, 5 links por item, 200 preços anotados, consultas por hora e cota diária |
| Concursos | Respostas, revisão, simulados, discursivas e plano só do dono (**404** para os outros). A base de questões é do app: escrever só pelo admin (`/api/admin/contests`), rascunho invisível para os outros. Discursiva vai ao Gemini só quando a pessoa pede (prompt na API, texto entre marcadores aleatórios e tratado como dado); limite por pessoa no banco (admin sem limite) + `AI_DAILY_LIMIT`. Gabarito fechado para questões do simulado em andamento. Links de prova e gabarito importados só `http(s)`. Painel do admin mostra só contagens |
| Escola | Vínculos, matérias e avaliações só do dono (**404** para os outros); compromisso e grupo escolhidos são conferidos (o compromisso precisa ser dele, o grupo precisa tê-lo como membro). No grupo, só links, professor, sala e próximas avaliações, nunca notas. O PDF do SIGAA, o texto das notas e o da tela inicial são lidos só no navegador (só vai o que a pessoa marcou na prévia); na leitura por IA o arquivo vai ao Gemini pela API (prompt montado na API, nada vai para log ou disco). Limites: 10 vínculos, 300 matérias por vínculo, 40 avaliações por matéria, 12 links, 5 leituras por IA por dia |
| Busca | Cada módulo busca só no que a pessoa vê (dela, dos grupos em que é membro e compartilhado com ela; módulos escondidos ficam fora); busca num grupo só para membros (**404**); amigos por nome e @username, nunca e-mail. Texto até 100 letras, 8 palavras e 20 itens por tipo; SQL com parâmetros (o texto nunca entra na consulta) e `LIKE` escapado. Lote: até 500 lançamentos, todos da pessoa (**404**), tudo ou nada. Recentes só no aparelho, apagados ao sair |
| Retrospectiva | Só logado e só os números da própria pessoa (toda consulta filtra pelo usuário do token; não existe id de outra pessoa na rota); módulos escondidos no perfil ficam fora; ano fora do período da conta → **400**. SQL só com parâmetros. A imagem para compartilhar é desenhada no navegador (nada vai para servidor de fora, sem link público) e, por padrão, sem valores em reais nem nomes de categoria e curso |
| Preferências de notificações | Só as da própria pessoa (rota sem id: `/api/notifications/settings`, sempre o usuário do token); horários `HH:mm`, fuso da lista IANA, tipos e modos de uma lista fechada (tipo desconhecido **400**); avisos de segurança/contas e da administração não desligam (**400**). Resumos do dia e da semana: abre só o da própria pessoa (**404**), cada um sai uma vez (marca própria no banco, sem duplicar se a API reiniciar ou rodar em duas instâncias), nunca para conta bloqueada, partes sempre filtradas pelo `user_id` (e grupos/compartilhamentos da pessoa) e pelos módulos visíveis; push e texto do aviso só com contagens (sem valores nem nomes); dia da semana `1..7` e partes de uma lista fechada (**400**) |
| Carteira | Cartões, contas e faturas só do dono (`findByIdAndUserId`, **404**); conta escolhida para pagar e grupos validados como da pessoa. Só os 4 últimos números do cartão, nunca o número completo nem senha do banco. O aviso de compra colado é lido só no navegador e não vai para a API. No grupo aparecem só os cartões que o dono marcou, para membros (**404** para quem não é), e saem quando ele deixa o grupo. Limites: 20 cartões e 20 contas |
| Rede | Portas só em `127.0.0.1`; banco com senha aleatória; API e nginx rodam **sem root**; `no-new-privileges`. A API só aceita `X-Forwarded-For` vindo das redes privadas do Docker (10/8, 172.16/12, 192.168/16; nunca de loopback ou de fora). Nginx fora dessas redes? Passe `TRUSTED_PROXIES` (regex) no `environment` da API. No dev, quem chama a porta local da API passa pelo gateway do Docker (confiável) e pode forjar o IP, mas só da própria máquina. Vite de desenvolvimento só em `127.0.0.1` |
| IA | `AI_DAILY_LIMIT` único para todos os recursos, contado no banco (não zera no deploy), + limites por pessoa. Texto de fora vai entre marcadores com sufixo aleatório, e marcadores parecidos no texto são neutralizados |
| Navegador | HSTS de 1 ano só pelo nginx (sem `includeSubDomains`; em `http://localhost` o navegador ignora; o da API está desligado para não haver dois). CSP restritiva (única origem externa: `accounts.google.com/gsi`, para o botão do Google; `wasm-unsafe-eval` só para o WebAssembly que comprime e abre as maquetes, sem `eval` de JS), `Cross-Origin-Opener-Policy: same-origin-allow-popups` (popup do Google), `X-Frame-Options: DENY`, `nosniff`, `Referrer-Policy: no-referrer`, sem versão do servidor |
| Notificações push | Web Push com chaves VAPID (a privada só no ambiente). O conteúdo vai **cifrado de ponta a ponta** até o aparelho (RFC 8291): o serviço de push do navegador (Google, Mozilla, Apple, Microsoft) não lê o texto. A API só envia para esses serviços (lista fixa, `https` na porta 443, sem redirecionamento). Cada aparelho fica ligado à **sessão de login**: sair, sessão vencida ou excluir a conta param o envio; outra pessoa no mesmo navegador não herda o push. Com o app em foco nada aparece. O texto da notificação aparece na tela de bloqueio, conforme o aparelho |
| App instalado (PWA) | O service worker **não guarda nada da API nem das telas**: só a página "Sem conexão" (e o ícone dela); também recebe e mostra os push. Os dados vêm sempre da rede, com a mesma sessão em cookie; sair do app não deixa dado salvo no aparelho (as buscas recentes também são apagadas). Instalar exige HTTPS (ou `localhost`) |
| Segredos | Só em `.env` (fora do git). A API **não sobe** sem `JWT_SECRET` |
| Erros | Sem stack trace nem mensagens internas nas respostas |

Pontos em aberto / recomendações:

- **HTTPS**: hoje é só local. Antes de expor fora da máquina, coloque um proxy com TLS (Caddy/Traefik) na frente.
- **Criptografia em disco**: o volume do Postgres não é criptografado — ative o **BitLocker** no Windows.
- **Backup**: ainda não há rotina de backup dos volumes `lifepedia-db` e `lifepedia-uploads`.
- **Recuperar senha**: não há envio de e-mail. Sem Google vinculado, quem esquece a senha depende do admin.
- **Dependências e imagens**: o CI do web roda `npm audit --omit=dev --audit-level=high` (falha com vulnerabilidade alta ou
  crítica no que vai para o navegador). Falta o OWASP dependency-check na API, fixar imagens por digest e as Actions por SHA,
  e endurecer containers (`cap_drop`, `read_only`).
- **Busca de usuários**: qualquer usuário logado encontra outros pelo nome/@username ao adicionar amigo (sem opção de ficar oculto).
- **Importação com IA**: com o agente da pessoa, a fatura vai para o serviço que ela escolher e a tela orienta a ocultar
  dados do cartão. Pelo site, o arquivo vai inteiro para o Google com a chave do servidor, conforme avisa a tela. O prompt é
  montado na API, nunca vem do navegador, para a chave não virar um Gemini aberto a qualquer conta. Os arquivos só ficam na
  memória e o nginx não os grava em disco. O resultado da IA só vira lançamento depois da revisão da pessoa, e o rascunho
  tem os mesmos cuidados dos lançamentos (dono, `ON DELETE CASCADE`), mas não entra no arquivo exportado.
- **Prévia de links**: ao buscar um link, a loja vê um acesso vindo do servidor do LifePedia (não do navegador). O nome
  do produto (tirado do link ou digitado) vai para a busca do Buscapé quando a loja não libera os dados.
- **Preço de referência** é de um produto **parecido**, não necessariamente o mesmo (cor/versão podem mudar); a tela
  sempre avisa. Depende do formato da página de busca do Buscapé — se mudar, a referência só deixa de aparecer.
- **Taxas dos financiamentos**: são médias informadas pelos bancos ao Banco Central (com atraso de semanas) e os
  gastos padrão são estimativas; a tela avisa que a proposta real pode mudar. Depende do formato das APIs de dados
  abertos do Banco Central (Olinda e SGS): se mudar, a simulação cai na taxa padrão e mostra o aviso. O SGS recusa
  mais de 20 valores por consulta (HTTP 400).
- **Textos legais**: escritos a partir do que o sistema faz hoje; não substituem revisão de um advogado. Mudou algo
  que trata dados (novo serviço externo, novo dado, retenção de logs)? Atualize a política e a versão.
- **Logs do servidor** (nginx/Traefik): têm IP e páginas acessadas; configure a retenção no Coolify/Docker (a política
  diz "pelo tempo necessário à segurança ou exigido por lei").
- **Arquivo exportado** (.json/.xlsx) tem todos os seus dados financeiros **sem criptografia**: guarde em lugar seguro.
- **Conta excluída**: notificações já enviadas a outras pessoas guardam o nome da época (ex.: convite antigo).

## Documentação para agentes

- [`AGENTS.md`](AGENTS.md) — visão geral, convenções e checklist para qualquer agente/IA que trabalhe no projeto.
- Cada projeto (`lifepedia-api/`, `lifepedia-web/`, `lifepedia-mobile/`) tem o seu `AGENTS.md` com detalhes da stack.
- **Regra do projeto:** toda alteração atualiza, na mesma tarefa, os `README.md`/`AGENTS.md` afetados e o `.env.example`.
