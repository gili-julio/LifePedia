import { Link } from 'react-router'
import { CONTROLLER } from './legal'
import { LegalLayout, List, Section } from './LegalLayout'

/** Política de privacidade (LGPD, Lei 13.709/2018). Mudou o conteúdo? Nova `LEGAL_VERSION` (API e web). */
export function PrivacyPage() {
  const mail = <a href={`mailto:${CONTROLLER.email}`} className="font-medium text-foreground underline underline-offset-4">{CONTROLLER.email}</a>

  return (
    <LegalLayout
      title="Política de privacidade"
      summary="Em resumo: usamos seus dados só para o LifePedia funcionar para você e para as pessoas com quem você escolhe
        compartilhar (grupos e amigos). Não vendemos dados, não mostramos anúncios e não usamos rastreadores. Você pode
        ver, corrigir, baixar e apagar seus dados a qualquer momento pelo próprio app."
    >
      <Section title="1. Quem cuida dos seus dados">
        <p>
          O LifePedia é mantido por <strong>{CONTROLLER.name}</strong>, que é o <strong>controlador</strong> dos dados
          pessoais tratados no serviço, nos termos da Lei Geral de Proteção de Dados (LGPD, Lei nº 13.709/2018). O mesmo
          responsável atua como <strong>encarregado</strong> (canal com os titulares e com a ANPD), pelo e-mail {mail}.
        </p>
      </Section>

      <Section title="2. Quais dados tratamos">
        <p><strong>Cadastro e conta</strong></p>
        <List>
          <li>Nome, nome de usuário (@), e-mail e senha. A senha nunca é guardada: guardamos só um resumo criptográfico
            (hash BCrypt) que não permite recuperá-la.</li>
          <li>Foto de perfil, se você enviar.</li>
          <li>Se você entrar com o Google: o identificador da sua conta Google, o e-mail e o nome que o Google informa.</li>
          <li>Data e versão em que você aceitou estes documentos.</li>
        </List>
        <p><strong>O que você registra no app</strong></p>
        <List>
          <li>Finanças: ganhos e despesas fixas, lançamentos, categorias, banco de cada item (conta ou cartão), ajustes do
            mês, investimentos e os dados que você importa de extratos e faturas (inclusive a descrição original de cada
            lançamento).</li>
          <li>Tarefas, hábitos, agenda (inclusive as horas de sono que você informa), listas, etiquetas, lembretes e comentários.</li>
          <li>Frequência: compromissos que você cadastra (dias, horário, período, limite de faltas) e as presenças e faltas marcadas.</li>
          <li>Notas: o texto, as fotos que você coloca nelas, pastas, etiquetas, modelos e o histórico de quem criou,
            editou, arquivou ou mandou para a lixeira. Notas na lixeira são apagadas de vez depois de 30 dias.</li>
          <li>Financiamentos: simulações que você salva (tipo de bem, preço, entrada, FGTS, renda e prazo) e os dados dos
            contratos que você cadastra (valor, taxa, prazo, banco, amortizações extras e gastos do bem).</li>
          <li>Grupos: nome, imagem, membros, itens financeiros que você leva, planejamento (com links e fotos de produtos),
            financiamentos do grupo (com a parte de cada um), notas do grupo e mensagens do chat.</li>
          <li>Arquitetura: projetos (nome, descrição, latitude e direção do norte), as maquetes 3D que você envia (já
            convertidas e comprimidas no seu aparelho; o arquivo original do SketchUp não é enviado), a foto de capa, as
            versões, comentários presos na maquete, vistas salvas, variantes de acabamento (cores e texturas escolhidas),
            cômodos marcados (nome, área e contorno), luzes da vista noturna, anexos (imagens e PDFs), com quem você
            compartilhou e os links públicos que criou.</li>
          <li>Amigos, pedidos de amizade, conquistas e notificações.</li>
          <li>Preferências do menu e do Início: formato no computador, módulos que você escondeu e a ordem e os cartões
            escondidos do Início (inclusive o "Seu dia").</li>
          <li>Preferências de notificação: o que chega na hora, só no resumo do dia ou desligado em cada tipo de aviso, o
            horário de silêncio, o horário do resumo, as partes que entram nele, se o resumo da semana está ligado e em que
            dia e o seu fuso horário. O resumo do dia e o da semana são montados na
            hora com o que você já tem nos módulos (só os que estão visíveis); o aviso guarda só contagens e o push nunca
            leva valores em reais nem nomes.</li>
          <li>Contas externas que você liga (Google Agenda, GitLab, GitHub, Duolingo): o apelido e a cor que você deu, o
            usuário ou e-mail da conta, o endereço do GitLab da empresa, a validade do token e o histórico das
            sincronizações. Os tokens de acesso ficam <strong>cifrados</strong> e nunca são mostrados de novo.</li>
          <li>Dev: projetos de trabalho (nome, cor, descrição e atalhos), os repositórios ligados com as regras das raias
            e as raias que você acompanha, as anotações do que você fez em cada dia e, copiados das suas contas, os
            títulos, números, etiquetas, autores e status dos MRs, issues e pipelines (só os seus e as issues de que você
            participa), desde quando cada issue está na raia, sua atividade por dia (quantos commits, MRs e revisões) e os
            eventos do Google Agenda (título, horário, local e link da chamada) de 7 dias atrás a 60 dias à frente. Para
            saber se você participa de uma issue, consultamos a lista de participantes dela, que não é guardada.</li>
          <li>Duolingo: ofensiva, maior ofensiva, XP e o dia da última lição, lidos do seu perfil público.</li>
          <li>Entregas: o nome e a foto que você deu ao item, o código de rastreio, os eventos do rastreio (data, local e
            descrição), a transportadora, a previsão e, se você escolher, o grupo com quem compartilha. Endereços de
            entrega salvos: apelido, quem recebe (opcional), CEP, rua, número, complemento, bairro, cidade e estado.</li>
          <li>Simulações do financeiro que você salvar (nome e os valores digitados).</li>
          <li>Veículos: tipo, apelido, marca, modelo, ano, placa, cor, combustível, foto e a referência na Tabela FIPE com o
            valor; leituras do km; gastos (tipo, data, valor, km, litros, posto, observações e foto do comprovante) com quem
            lançou; itens de manutenção, revisões, o histórico do que foi feito e documentos com vencimento (IPVA,
            licenciamento, seguro, CNH).</li>
          <li>Carteira: cartões (banco, apelido, os 4 últimos números se você informar, cor, dias de fechamento e
            vencimento, limite, meta da fatura e os grupos em que aparece), as faturas marcadas como pagas (dia, valor e
            conta) e contas com o saldo que você informou e o dia dele. Nunca pedimos o número completo do cartão nem
            senhas do banco. O texto do aviso de compra que você colar é lido só no seu aparelho e não é enviado.</li>
          <li>Preços: itens que você acompanha (nome, foto do produto, preço-alvo e avisos), os links de lojas que você colar,
            os preços que você anotar e o histórico de preços das lojas. Itens de um grupo são vistos pelos membros.</li>
          <li>Entregas: os passos que você anotar à mão (etapa, dia, texto e local) e a transportadora que escolher.</li>
          <li>Escola: vínculos (tipo, curso, instituição, matrícula se você informar, semestre de entrada, cor, regra de
            aprovação e carga horária exigida) e matérias (código, nome, semestre, turma, carga horária, situação, notas das
            unidades, reposição, média, frequência, faltas, professor, e-mail do professor, sala, horário, links, o
            compromisso da Frequência e o grupo com quem você compartilha), além das provas e trabalhos (nome, data, unidade,
            peso, nota e se foi entregue). Da tela inicial do SIGAA, se você colar: índices acadêmicos, carga horária pendente,
            semestre de entrada, nome do orientador acadêmico, sala e horário das turmas, atividades e novidades das turmas
            (guardamos cada leitura dos índices para mostrar a evolução e quando foi a última). O PDF
            do histórico, o texto das notas e o da tela inicial são lidos só no seu aparelho; só o que você confirmar na prévia é
            enviado (nunca sua matrícula, e-mail ou outros dados da tela). No grupo, os membros veem links, professor, sala e as próximas
            avaliações, nunca as suas notas.</li>
          <li>Concursos: as respostas que você dá às questões (alternativa, se acertou e quando), a fila de revisão das que
            errou, os simulados (nome, regras, respostas, marcações e o texto das discursivas), as discursivas corrigidas pela
            IA (o seu texto, a nota e o comentário) e o plano até a prova (nome, data, meta diária e disciplinas). As
            questões da base são do LifePedia, não suas; o acerto de cada questão é somado entre todos, sem mostrar quem
            respondeu.</li>
        </List>
        <p><strong>Dados técnicos</strong></p>
        <List>
          <li>Sessões de login (identificador e validade), para manter você conectado e permitir sair de qualquer
            aparelho.</li>
          <li>Data e hora do seu último acesso (atualizada no máximo a cada 10 minutos), para saber quantas contas estão
            em uso e cuidar da segurança.</li>
          <li>Resultado de cada leitura pela importação do site e do histórico escolar pela IA (deu certo ou o motivo da
            falha, quantos arquivos e itens e quanto tempo levou), sem o conteúdo dos arquivos.</li>
          <li>Endereço IP, usado na hora para limitar tentativas de login (proteção contra invasão) e registrado nos
            logs de acesso do servidor (IP, data e hora, página pedida e navegador).</li>
          <li>Se você ativar as notificações no aparelho: o endereço de entrega e as chaves fornecidas pelo navegador.</li>
        </List>
        <p>
          Não pedimos dados sensíveis (saúde, religião, biometria etc.). Evite escrevê-los em campos livres, como
          observações, notas e mensagens.
        </p>
      </Section>

      <Section title="3. Para que usamos e com qual base legal">
        <List>
          <li><strong>Prestar o serviço</strong> que você pediu: criar a conta, guardar e mostrar seus registros, calcular
            resumos, gerar lembretes e notificações, compartilhar com grupos e amigos. Base: execução de contrato
            (art. 7º, V).</li>
          <li><strong>Segurança</strong>: limitar tentativas de login, encerrar sessões, investigar abusos e incidentes.
            Base: legítimo interesse (art. 7º, IX), limitado ao necessário para proteger você e o
            serviço.</li>
          <li><strong>Login com o Google e notificações push</strong>: só se você escolher usar. Base: consentimento
            (art. 7º, I), que você retira a qualquer momento desvinculando o Google ou desativando as notificações em
            <em> Meu perfil</em>.</li>
          <li><strong>Importação pelo site</strong>: só quando você envia os arquivos. Base: consentimento (art. 7º, I),
            dado a cada envio; basta não enviar, ou usar a importação com o seu agente.</li>
          <li><strong>Obrigações legais</strong> e defesa de direitos, quando houver (art. 7º, II e VI), como guardar
            registros de acesso pelo prazo exigido pelo Marco Civil da Internet, quando aplicável.</li>
        </List>
        <p>Não usamos seus dados para publicidade, perfilamento comercial ou decisões automatizadas que afetem você.</p>
      </Section>

      <Section title="4. Com quem os dados são compartilhados">
        <List>
          <li><strong>Pessoas que você escolhe</strong>: membros dos seus grupos veem seu nome, @, foto e o que você leva
            ou escreve no grupo. Amigos veem seu perfil e suas conquistas (nunca valores financeiros). Qualquer pessoa
            com conta pode encontrar você pelo nome ou @ ao convidar ou adicionar amigos (só nome, @ e foto, nunca o
            e-mail).</li>
          <li><strong>Projetos de arquitetura</strong>: só quem você escolher. Amigos e membros dos grupos com quem você
            compartilha veem o projeto, a maquete, as versões, os anexos, os comentários (com nome e foto de quem
            escreveu) e quem enviou cada versão; conforme a permissão, também comentam ou editam. Um <strong>link
            público</strong> deixa qualquer pessoa que o receber ver, sem conta, a maquete atual, as vistas salvas, as variantes, os cômodos e as luzes dela, o nome
            e a descrição do projeto e o seu nome, até a data de validade ou até você apagar o link. Quem recebe pode
            repassar o link: compartilhe com cuidado.</li>
          <li><strong>Hospedagem</strong>: o provedor de servidor onde o LifePedia funciona armazena os dados em nosso
            nome, como operador.</li>
          <li><strong>Google</strong>: se você usar o botão do Google, a página carrega o script do Google e o Google
            sabe que você entrou no LifePedia, conforme a política de privacidade dele.</li>
          <li><strong>Google (Gemini)</strong>: se você usar a importação pelo site, os arquivos enviados vão inteiros,
            com tudo o que estiver neles, junto das suas categorias, fixos e nomes de lançamentos, para o Gemini ler e
            devolver os lançamentos. Usamos o plano pago da API, em que o Google não usa esse conteúdo para melhorar seus
            produtos, mas pode registrá-lo por tempo limitado para detectar abusos, conforme os termos dele. O mesmo vale
            para a leitura do histórico escolar pela IA na Escola: o PDF ou a foto vai inteiro para o Gemini devolver as
            matérias, e nada dele fica guardado no LifePedia (só o que você importar). Nos Concursos, ao pedir a correção
            de uma discursiva, enviamos ao Gemini o seu texto junto do enunciado, do padrão de resposta e dos critérios da
            questão; a nota e o comentário voltam e ficam guardados com o seu texto. Nada é enviado se você não pedir.</li>
          <li><strong>Serviços que você liga</strong> (Google Agenda, GitLab, GitHub, Duolingo): o LifePedia acessa a sua
            conta neles só com a permissão que você deu e lê o que aparece no Dev, na Agenda e no Início. No Google, só a
            leitura das agendas; no GitLab e no GitHub, se o token permitir, o LifePedia também muda as etiquetas das
            issues (raias) e fecha issues quando você liga essas regras. No Duolingo lemos só o perfil público. Cada
            serviço trata os dados conforme a política dele. Desligar a conta apaga o que veio dela e, no Google, desfaz
            o acesso.</li>
          <li><strong>Google (Gemini) no resumo do daily</strong>: ao pedir o resumo no Dev, enviamos ao Gemini os títulos
            dos seus MRs e issues, os nomes dos repositórios, suas contagens de atividade do dia anterior e os títulos e
            horários das reuniões de hoje, nas mesmas condições da importação. Nada é enviado se você não pedir.</li>
          <li><strong>Serviços de notificação</strong> do seu navegador (Google, Mozilla, Apple ou Microsoft), se você
            ativar o push. O conteúdo vai <strong>criptografado de ponta a ponta</strong>: esses serviços só entregam,
            não conseguem ler.</li>
          <li><strong>Lojas e Buscapé</strong>: ao colar o link de um produto no planejamento ou num item acompanhado, nosso
            servidor acessa a página da loja; para acompanhar o preço (e quando a loja não informa preço ou foto), busca o
            nome do produto no Buscapé, uma vez por dia. Nenhum dado seu é enviado além do link e do nome do produto. O
            botão do navegador para salvar preços roda só quando você clica nele, na página da loja, e só abre o LifePedia
            com o nome, o preço e o link para você confirmar.</li>
          <li><strong>Banco Central</strong>: nosso servidor baixa dos dados abertos do Banco Central as taxas médias dos
            bancos e os índices (TR, IPCA, INCC, CDI e Selic) usados nos financiamentos e no simulador. Nenhum dado seu é
            enviado.</li>
          <li><strong>17TRACK</strong>: para acompanhar as entregas, enviamos só o <strong>código de rastreio</strong> ao
            17TRACK, que consulta a transportadora e devolve os eventos. Nome do item, foto e endereço nunca saem do
            LifePedia. O 17TRACK trata o código conforme a política dele.</li>
          <li><strong>ViaCEP</strong>: ao buscar um endereço pelo CEP, enviamos só o CEP.</li>
          <li><strong>Grupos nas entregas</strong>: se você compartilhar uma entrega com um grupo, os membros veem o nome,
            a foto, o código, o andamento e o apelido e a cidade do endereço (nunca a rua e o número) e recebem os
            avisos. Quem sai do grupo deixa de ver.</li>
          <li><strong>Amigos e grupos nos veículos</strong>: se você compartilhar um veículo, quem recebe vê seu nome como
            dono e todos os dados do veículo (km, gastos com quem lançou e os comprovantes, manutenção e documentos) e, com
            a permissão, lança ou edita. O gasto que uma pessoa lança vai para o financeiro dela, nunca para o seu. Você
            pode tirar o acesso a qualquer momento.</li>
          <li><strong>Grupos nos cartões</strong>: se você mostrar um cartão num grupo, os membros veem o nome dele, o
            banco, os 4 últimos números (se informados), a fatura aberta (valor e datas) e quanto dos gastos do grupo que
            você lançou está nesse cartão. Você pode tirar o grupo a qualquer momento, e quem sai do grupo deixa de mostrar
            os cartões nele.</li>
          <li><strong>Tabela FIPE</strong>: para mostrar o valor do veículo, enviamos só os códigos de marca, modelo e ano
            à API pública da FIPE (parallelum). Placa, km e gastos nunca saem do LifePedia.</li>
          <li><strong>Administradores do LifePedia</strong>: pessoas da equipe com acesso ao painel de administração
            veem seu nome, @, e-mail, foto, datas de cadastro e de último acesso, a versão dos termos aceita, se a conta
            usa Google ou notificações e <strong>quantos</strong> itens você tem em cada parte do app. Nunca veem o
            conteúdo (valores, descrições, tarefas, notas ou mensagens). Podem bloquear uma conta ou encerrar as sessões
            dela em caso de abuso ou pedido seu, e cada ação fica registrada.</li>
          <li><strong>Autoridades</strong>, somente quando a lei ou uma ordem judicial exigir.</li>
        </List>
        <p>
          <strong>Importação com IA</strong>: há dois caminhos, e você escolhe. <em>Pelo site</em>, o LifePedia envia os
          arquivos ao Google (Gemini): eles ficam no nosso servidor só enquanto a leitura roda e não são gravados; guardamos
          os lançamentos lidos como rascunho até você importar ou descartar (no máximo 30 dias sem mexer) e, por até 31
          dias, só a data do envio, para contar os limites. <em>Com o seu agente</em>, nada é enviado à IA pelo LifePedia:
          você copia o texto gerado e o leva, por conta própria, ao serviço que escolher, que trata os dados conforme as
          regras dele. Nesse caso oculte dados do cartão e documentos antes de enviar. Nos dois caminhos, o rascunho da
          revisão fica guardado da mesma forma.
        </p>
        <p>Não vendemos, alugamos ou cedemos seus dados a terceiros.</p>
      </Section>

      <Section title="5. Transferência internacional">
        <p>
          Google, GitLab, GitHub, Duolingo, 17TRACK, os serviços de notificação dos navegadores e o provedor de hospedagem podem processar dados fora do
          Brasil. Nesses casos a transferência ocorre para prestar o serviço que você pediu (art. 33, V e IX), com
          fornecedores que adotam padrões de proteção compatíveis com a LGPD.
        </p>
      </Section>

      <Section title="6. Cookies e armazenamento no navegador">
        <List>
          <li><strong>Cookie de sessão</strong> (essencial): mantém você conectado. É protegido (HttpOnly, Secure,
            SameSite) e não pode ser lido por scripts.</li>
          <li><strong>Preferências de tela</strong> (tema, menu recolhido, dias recolhidos na semana, cores da agenda, ocultar valores,
            avisos do sistema que você fechou),
            guardadas só no seu navegador.</li>
          <li><strong>Buscas recentes</strong>: o que você buscou e os itens que abriu pela busca ficam só no seu navegador,
            para facilitar a próxima busca, e são apagados quando você sai da conta.</li>
        </List>
        <p>Não usamos cookies de publicidade, de análise ou de terceiros, por isso não pedimos consentimento para eles.</p>
      </Section>

      <Section title="7. Por quanto tempo guardamos">
        <List>
          <li>Seus dados ficam enquanto sua conta existir. Você pode apagar itens a qualquer momento.</li>
          <li><strong>Ao excluir a conta</strong>, apagamos na hora seus dados, fotos, projetos e maquetes, mensagens do chat, sessões e
            inscrições de notificação. Em cada grupo, seus itens saem como se você tivesse saído do grupo.</li>
          <li>Contas externas ficam até você desligá-las; o que veio delas (eventos, MRs, issues, pipelines, atividade) é
            refeito a cada sincronização e sai junto quando você desliga a conta. Eventos fora da janela de 7 dias atrás a
            60 à frente são apagados. Tarefas criadas a partir de issues continuam até você apagar.</li>
          <li>Projetos de arquitetura ficam até você excluí-los (maquetes, anexos e capa saem do servidor junto). Envios de
            maquete que não terminaram são descartados em até 2 horas, e links públicos vencidos são apagados depois de 30
            dias.</li>
          <li>Veículos e tudo o que foi lançado neles ficam até você excluir o veículo (arquivar guarda o histórico e para
            os avisos). Lançamentos que já foram para o financeiro ficam lá até você apagá-los.</li>
          <li>Cartões, pagamentos de fatura e contas da Carteira ficam até você excluí-los. Excluir um cartão não apaga os
            lançamentos dele.</li>
          <li>Entregas ficam até você excluí-las; entregues vão para o histórico uma semana depois. Endereços ficam até
            você apagá-los (entregas que usavam o endereço ficam sem ele).</li>
          <li>Vínculos, matérias e avaliações da Escola ficam até você excluí-los. Tarefas, pastas de notas e compromissos
            ligados a uma matéria continuam nos módulos deles até você apagar.</li>
          <li>Sessões vencidas são apagadas todos os dias. Ao sair da conta, o aparelho para de receber notificações.</li>
          <li>Logs de acesso do servidor são mantidos só pelo tempo necessário à segurança ou exigido por lei.</li>
          <li>O registro das ações dos administradores guarda o seu nome na época, se a ação foi sobre a sua conta.</li>
          <li>Notificações já entregues a outras pessoas guardam o nome que você tinha na época (por exemplo, um convite
            antigo).</li>
        </List>
      </Section>

      <Section title="8. Como protegemos">
        <List>
          <li>Conexão criptografada (HTTPS) e senhas com hash BCrypt.</li>
          <li>Tokens das contas externas cifrados (AES-256-GCM) com uma chave que fica só no servidor, fora do banco.</li>
          <li>Cada dado é ligado ao seu dono e só aparece para ele ou para quem ele compartilhou.</li>
          <li>Limite de tentativas de login, bloqueio temporário após senhas erradas e sessões que podem ser encerradas.</li>
          <li>Proteções contra ataques comuns da web (CSP, CSRF, clickjacking) e servidores sem privilégios de
            administrador.</li>
          <li>O app instalado não guarda seus dados no aparelho; tudo vem do servidor a cada acesso (só as buscas recentes ficam no navegador até você sair).</li>
        </List>
        <p>
          Nenhum sistema é totalmente imune. Se houver um incidente de segurança que possa causar risco ou dano
          relevante, avisaremos você e a Autoridade Nacional de Proteção de Dados (ANPD), como manda a LGPD (art. 48).
        </p>
      </Section>

      <Section title="9. Seus direitos">
        <p>A LGPD (art. 18) garante a você, a qualquer momento:</p>
        <List>
          <li><strong>Confirmação e acesso</strong> aos dados: em <Link to="/perfil" className="underline underline-offset-4">Meu perfil</Link>,
            <em> Meus dados</em> baixa tudo em JSON ou planilha.</li>
          <li><strong>Correção</strong>: edite o perfil e seus registros direto no app.</li>
          <li><strong>Portabilidade</strong>: o arquivo exportado pode ser importado em outra conta ou usado em outro
            serviço.</li>
          <li><strong>Eliminação</strong>: <em>Excluir conta</em> em Meu perfil apaga seus dados.</li>
          <li><strong>Revogar consentimento</strong>: desvincule o Google ou desative as notificações em Meu perfil.</li>
          <li><strong>Informação</strong> sobre com quem compartilhamos, <strong>oposição</strong> a um tratamento,
            <strong> anonimização ou bloqueio</strong> de dados desnecessários: peça pelo e-mail {mail}.</li>
        </List>
        <p>
          Respondemos pedidos por e-mail em até 15 dias. Podemos pedir uma confirmação de identidade antes de atender,
          para proteger sua conta. Se não ficar satisfeito, você pode reclamar à ANPD (gov.br/anpd).
        </p>
      </Section>

      <Section title="10. Idade mínima">
        <p>
          O LifePedia é destinado a maiores de 18 anos. Não coletamos de propósito dados de crianças ou adolescentes; se
          soubermos de uma conta assim, ela será excluída.
        </p>
      </Section>

      <Section title="11. Mudanças nesta política">
        <p>
          Quando esta política mudar de forma relevante, a nova versão aparece aqui com a data, e o app pede que você a
          leia e aceite antes de continuar.
        </p>
      </Section>

      <Section title="12. Contato">
        <p>Dúvidas ou pedidos sobre seus dados: {CONTROLLER.name}, {mail}.</p>
      </Section>
    </LegalLayout>
  )
}
