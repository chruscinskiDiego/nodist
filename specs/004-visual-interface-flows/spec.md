# Feature Specification: Interface Visual, Fluxos de Navegação e Experiência de Uso do Nodist

**Feature Branch**: `004-visual-interface-flows`

**Created**: 2026-12-31

**Status**: Aprovada para Planejamento Técnico

**Input**: User description: "SPEC 04 — Interface Visual, Fluxos e Experiência do Nodist (MVP): design escuro exclusivo de baixo estímulo e alto contraste derivado da identidade da logo (sem adaptação dinâmica de papel de parede), 100% em Português (Brasil), cobrindo as 5 telas essenciais (Onboarding de Permissões, Dashboard, Seleção de Aplicativos, Configuração de Regras com Editor de Intervalos e Tela de Bloqueio isolada), formatação consistente de tempos e dias, tratamento resiliente de aplicativos desinstalados e permissões revogadas, acessibilidade e responsividade."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Onboarding Guiado de Permissões e Entrada na Proteção (Priority: P1)

Como usuário que abre o Nodist sem todas as permissões obrigatórias concedidas, quero percorrer um
checklist claro e direto em tema escuro para ativar as três permissões necessárias do dispositivo,
acompanhando em tempo real quais já foram concedidas até liberar o acesso ao Dashboard.

**Why this priority**: É a porta de entrada obrigatória do produto; sem clareza visual no status de
cada permissão e redirecionamento direto às configurações do aparelho, o usuário abandona o setup
antes de ativar a proteção.

**Independent Test**: Pode ser testado independentemente abrindo o aplicativo sem permissões
concedidas, concedendo uma permissão por vez nas configurações do dispositivo, retornando ao Nodist
para verificar a mudança automática de `Pendente` para `Concedida`, e confirmando que o botão
principal só habilita com as três permissões ativas e remove o onboarding do histórico de navegação.

**Acceptance Scenarios**:

1. **Given** que pelo menos uma das três permissões obrigatórias não está concedida ao abrir o
   Nodist, **When** o aplicativo inicia, **Then** a tela inicial exibida é o Onboarding com a logo
   do Nodist centralizada, o título `"Configure a proteção do Nodist"`, o subtítulo `"O Nodist
   funciona 100% offline e precisa de 3 permissões nativas do Android."` e os três cartões de
   permissão (`Serviço de Acessibilidade`, `Acesso ao Uso` e `Sobreposição sobre outros apps`) com
   descrição curta e selo `Pendente` ou `Concedida`.
2. **Given** que um cartão de permissão está `Pendente`, **When** o usuário toca em `"Ativar"` (ou
   no próprio cartão), **Then** o sistema abre diretamente a tela de configurações correspondente
   daquela permissão; cartões já `Concedida` exibem confirmação visual e não exibem o botão
   `"Ativar"`.
3. **Given** que o usuário retornou das configurações do aparelho após conceder ou revogar uma
   permissão, **When** o Onboarding volta ao primeiro plano, **Then** os selos de status e o estado
   do botão `"Continuar para o Nodist"` são atualizados automaticamente sem precisar reiniciar o
   aplicativo.
4. **Given** que a permissão de Acessibilidade permanece `Pendente` após o usuário abrir suas
   configurações mais de uma vez em aparelhos com restrição de instalação lateral, **When** retorna
   ao Onboarding, **Then** o cartão exibe uma dica discreta orientando a liberar `"Configurações
   restritas"` nas informações do aplicativo.
5. **Given** que todas as três permissões estão `Concedida`, **When** o usuário toca em
   `"Continuar para o Nodist"`, **Then** é levado ao Dashboard e acionar o botão/gesto Voltar no
   Dashboard fecha o aplicativo em vez de retornar ao Onboarding.

---

### User Story 2 - Tela de Bloqueio Imediata, Isolada e de Baixo Estímulo (Priority: P1)

Como usuário que abre um aplicativo bloqueado por hábito automático, quero ver imediatamente uma
tela sóbria, quase preta e sem distrações que informe claramente qual aplicativo foi bloqueado e por
qual motivo, oferecendo exclusivamente o retorno rápido à tela inicial do aparelho.

**Why this priority**: É o momento crítico de entrega de valor do Nodist; a interface precisa quebrar
o impulso de uso em fração de segundo sem oferecer atalhos de burla nem puxar o restante do
aplicativo para a frente.

**Independent Test**: Pode ser testado independentemente disparando a tela de bloqueio para ambos os
motivos (limite diário atingido e intervalo de horário ativo), validando o visual de baixo estímulo,
a ausência de botões de extensão/desbloqueio, o isolamento em relação aos aplicativos recentes e o
redirecionamento imediato à tela inicial tanto pelo botão principal quanto pelo gesto Voltar.

**Acceptance Scenarios**:

1. **Given** que um aplicativo monitorado é bloqueado por atingir o limite diário, **When** a tela de
   bloqueio é exibida, **Then** apresenta fundo escuro profundo de baixo estímulo, a logo do Nodist
   centralizada, o título `"Acesso bloqueado pelo Nodist"`, o nome do aplicativo bloqueado, o selo
   de motivo em destaque vermelho com ícone de cadeado indicando `"Limite diário de <N> min
   atingido"` e, no rodapé fixo, apenas o botão principal `"Voltar para o início"`.
2. **Given** que um aplicativo monitorado é bloqueado por um intervalo de horário ativo, **When** a
   tela de bloqueio é exibida, **Then** o selo de motivo exibe `"Bloqueado até <HH:MM>"` no formato
   24 horas correspondente ao término do intervalo.
3. **Given** que a tela de bloqueio está aberta, **When** o usuário toca em `"Voltar para o início"`
   ou aciona o botão/gesto Voltar do sistema, **Then** é levado diretamente à tela inicial do
   aparelho e a tela de bloqueio é encerrada sem devolver foco ao aplicativo bloqueado.
4. **Given** que a tela de bloqueio é exibida repetidas vezes ou enquanto o Dashboard estava aberto
   anteriormente, **When** ocorre uma interceptação, **Then** apenas uma instância isolada da tela
   de bloqueio é exibida, ela não aparece na lista de aplicativos recentes e não traz a tela
   principal do Dashboard para o primeiro plano.
5. **Given** que o usuário está na tela de bloqueio no MVP, **When** inspeciona toda a tela,
   **Then** não existe nenhum botão `"Ignorar"`, `"Só mais 5 minutos"` ou atalho direto para editar
   regras.

---

### User Story 3 - Dashboard de Proteção e Acompanhamento Diário (Priority: P1)

Como usuário com a proteção configurada, quero abrir o Nodist diretamente no Dashboard para saber em
um relance se a proteção está ativa, quantas tentativas de distração evitei hoje, quanto tempo
gastei nos aplicativos monitorados e a situação atual de cada um deles.

**Why this priority**: É a tela principal recorrente do aplicativo; fornece retorno imediato sobre o
progresso diário, alerta sobre permissões revogadas e dá acesso direto à seleção de apps e à edição
de regras.

**Independent Test**: Pode ser testado independentemente populando o Dashboard com aplicativos em
todos os estados (liberado com limite, bloqueado por limite, bloqueado por horário, sem limite
diário e desinstalado), além dos estados vazio, carregando e com permissão revogada.

**Acceptance Scenarios**:

1. **Given** que todas as permissões estão concedidas ao abrir o Nodist, **When** o Dashboard
   carrega, **Then** exibe o título `"Nodist"` sem botão voltar, o selo `"Proteção Ativa"` no topo,
   dois cartões de métricas lado a lado com a mesma altura (**Tentativas evitadas hoje** com
   algarismos tabulares e **Tempo total hoje** com rótulo `"Nos apps monitorados"`), o cabeçalho
   `"Apps monitorados"` com a contagem de ativos e o botão flutuante `+` (`"Gerenciar apps"`).
2. **Given** que uma permissão obrigatória foi revogada pelo usuário nas configurações do aparelho,
   **When** o usuário retorna ao Dashboard, **Then** o selo superior muda para `"Atenção"` e um
   banner discreto em tom vermelho escuro exibe `"Proteção incompleta. Toque para reativar as
   permissões."`, levando ao Onboarding ao ser tocado.
3. **Given** que um aplicativo monitorado possui limite diário configurado, **When** aparece na lista
   do Dashboard, **Then** seu cartão exibe ícone, nome em uma linha, selo de status (`"Liberado"`,
   `"Bloqueado"` ou `"Horário bloqueado"`), proporção de uso (ex.: `"12m / 45m"`), complemento
   (`"Restam 33 min"` ou `"Limite atingido"`), barra de progresso arredondada limitada entre 0% e
   100% (em azul enquanto abaixo do limite e em vermelho quando atingido/bloqueado por limite) e,
   quando houver bloqueios hoje, a linha discreta `"<N> tentativas evitadas hoje"`.
4. **Given** que um aplicativo monitorado NÃO possui limite diário configurado, **When** aparece na
   lista do Dashboard, **Then** seu cartão exibe `"<X> min hoje"` à esquerda e `"Sem limite diário"`
   à direita, sem renderizar nenhuma barra de progresso ou percentual.
5. **Given** que um aplicativo monitorado foi desinstalado do aparelho, **When** o Dashboard é
   exibido, **Then** o aplicativo não causa falha visual, apresenta ícone neutro de fallback, selo
   `"Desinstalado"` e ação rápida ou diálogo ao toque permitindo desativar ou remover o registro.
6. **Given** que nenhum aplicativo está com monitoramento ativo, **When** o Dashboard termina o
   carregamento inicial, **Then** exibe um estado vazio calmo com título `"Nenhum app monitorado"`,
   subtítulo `"Adicione os aplicativos que mais distraem você."` e botão `"Selecionar apps"`.
7. **Given** que o usuário toca em um cartão de aplicativo instalado no Dashboard, **When** aciona o
   item, **Then** navega para a tela de configuração de regras daquele aplicativo; tocar no botão
   flutuante `+` navega para a tela de seleção de aplicativos.

---

### User Story 4 - Seleção e Busca em Tempo Real de Aplicativos Monitorados (Priority: P2)

Como usuário, quero explorar rapidamente todos os aplicativos inicializáveis do meu aparelho, buscar
pelo nome e ativar ou desativar o monitoramento sem perder regras configuradas anteriormente.

**Why this priority**: Permite montar e ajustar a lista de aplicativos distrativos com atrito mínimo
e acesso direto às regras de cada aplicativo já monitorado.

**Independent Test**: Pode ser testado independentemente abrindo a tela de seleção, verificando a
ordenação alfabética e a exclusão do próprio Nodist, filtrando pela busca (incluindo termo sem
resultados), ligando/desligando chaves de monitoramento e tocando em um item monitorado para abrir
suas regras.

**Acceptance Scenarios**:

1. **Given** que o usuário abre a tela de seleção de aplicativos, **When** a listagem termina de
   carregar, **Then** a barra superior mostra botão Voltar, título `"Selecionar aplicativos"` e
   contador discreto de aplicativos ativos (ex.: `"3 ativos"`), abaixo de uma barra de busca em
   formato pílula com placeholder `"Buscar aplicativo..."`, listando em ordem alfabética (sem
   diferenciar maiúsculas/minúsculas) apenas aplicativos inicializáveis e nunca exibindo o próprio
   Nodist.
2. **Given** que o usuário digita um termo na barra de busca, **When** o texto muda, **Then** a lista
   é filtrada em tempo real sem diferenciar maiúsculas/minúsculas e um botão limpar (`X`) aparece
   para apagar a busca imediatamente.
3. **Given** que a busca não encontra nenhum aplicativo correspondente, **When** o filtro é
   aplicado, **Then** a tela exibe `"Nenhum aplicativo encontrado para \"<busca>\""` acompanhado do
   botão `"Limpar busca"`.
4. **Given** que o usuário desliga a chave de um aplicativo monitorado e depois a liga novamente,
   **When** alterna a chave, **Then** desligar apenas desativa o monitoramento preservando limites,
   intervalos e histórico, e religar restaura imediatamente as configurações preservadas; ligar um
   aplicativo nunca monitorado ativa-o inicialmente sem limite diário.
5. **Given** que um aplicativo está marcado como monitorado na lista, **When** o usuário visualiza o
   item e toca na linha, **Then** o item exibe o subtítulo discreto `"Monitorado"` e o toque na linha
   navega diretamente para a tela de regras daquele aplicativo.

---

### User Story 5 - Configuração de Limite Diário e Intervalos de Bloqueio (Priority: P2)

Como usuário, quero configurar o limite diário e gerenciar múltiplos intervalos de horário (incluindo
faixas que atravessam a meia-noite) para cada aplicativo monitorado, com validações claras e
proteção contra perda acidental de alterações.

**Why this priority**: Concentra todo o controle fino de regras de proteção do MVP em um fluxo claro
que evita configurações inválidas e deixa explícito o efeito imediato das escolhas.

**Independent Test**: Pode ser testado independentemente abrindo a tela de regras de um aplicativo,
alterando o limite diário via atalhos, controle deslizante e valor personalizado, testando o diálogo
de descarte ao voltar sem salvar, criando/editando/alternando/excluindo intervalos diurnos e
noturnos na folha modal e validando as ações de desativação e remoção definitiva no menu.

**Acceptance Scenarios**:

1. **Given** que o usuário abre a tela de regras de um aplicativo, **When** a tela carrega, **Then**
   a barra superior mostra botão Voltar, ícone e nome do aplicativo, botão `"Salvar"` desabilitado
   enquanto não houver alteração pendente no limite diário e menu adicional com `"Desativar
   monitoramento"` e `"Remover app e histórico"`.
2. **Given** que o usuário ativa a chave do cartão `"Limite diário"`, **When** escolhe um atalho
   rápido (`15 min`, `30 min`, `45 min`, `1h`), ajusta o controle deslizante (`5` a `240` minutos em
   passos de `5` minutos) ou toca em `"Personalizado"` informando um inteiro entre `1` e `1440`,
   **Then** o botão `"Salvar"` é habilitado; se o uso de hoje já for igual ou superior ao limite
   rascunhado, um aviso inline em vermelho suave informa `"Esse limite já foi atingido hoje. O app
   será bloqueado imediatamente após salvar."`.
3. **Given** que existem alterações não salvas no limite diário, **When** o usuário aciona Voltar,
   **Then** um diálogo de confirmação exibe `"Descartar alterações?"` com opções `"Continuar
   editando"` e `"Descartar"`.
4. **Given** que o usuário visualiza a seção `"Intervalos de bloqueio"`, **When** lê a seção, **Then**
   vê a legenda explicando a regra combinada (`"O app bloqueia se atingir o limite diário ou entrar
   em qualquer intervalo ativo."`), a lista de intervalos existentes (com faixa `HH:MM – HH:MM`,
   selo `"+1 dia"` quando o início for maior que o término, resumo dos dias, chave de ativação
   imediata e botão de exclusão com confirmação ou opção de desfazer), ou `"Nenhum intervalo
   configurado."` quando vazia, e o botão `"+ Adicionar intervalo"`.
5. **Given** que o usuário abre a folha modal do editor de intervalo (`"Novo intervalo"` ou `"Editar
   intervalo"`), **When** seleciona horários `"Início"` e `"Término"` (em seletores 24 horas),
   escolhe atalhos rápidos (`Seg–Sex`, `Fim de semana`, `Todos`) ou alterna os sete botões
   circulares `D S T Q Q S S`, **Then**:
   - se `Início > Término`, exibe aviso inline `"Bloqueia durante a madrugada até a manhã do dia
     seguinte."`;
   - se `Início == Término`, impede salvar e exibe `"O horário de término deve ser diferente do
     início."`;
   - se nenhum dia estiver selecionado, impede salvar e exibe `"Selecione pelo menos um dia da
     semana."`;
   - com dados válidos, tocar em `"Salvar intervalo"` persiste imediatamente o intervalo e fecha a
     folha modal.
6. **Given** que o usuário abre o menu adicional da tela de regras, **When** escolhe `"Desativar
   monitoramento"`, **Then** desativa o aplicativo preservando regras/histórico e retorna ao
   Dashboard; **When** escolhe `"Remover app e histórico"`, **Then** exige confirmação explícita em
   diálogo antes de excluir definitivamente o aplicativo e todo o seu histórico.

---

### User Story 6 - Identidade Visual Sóbria, Formatação Consistente e Acessibilidade (Priority: P3)

Como usuário cotidiano do Nodist (inclusive à noite, com brilho baixo ou fonte ampliada), quero uma
interface visualmente calma, consistente em Português do Brasil, legível, fácil de tocar e sem
elementos que chamem atenção desnecessária.

**Why this priority**: Sustenta o propósito de bem-estar digital, garante inclusão/ergonomia e
assegura clareza numérica e visual em todas as telas do MVP.

**Independent Test**: Pode ser testado independentemente auditando a paleta fixa em tema escuro sob
diferentes papéis de parede do aparelho, testando funções de formatação de duração/horário/dias,
ativando fonte ampliada no sistema, verificando áreas de toque, contraste e margens seguras de tela
em um dispositivo físico.

**Acceptance Scenarios**:

1. **Given** que o dispositivo possui tema claro ou cores dinâmicas baseadas em papel de parede
   ativadas, **When** o usuário abre o Nodist, **Then** o aplicativo mantém exclusivamente o tema
   escuro fixo derivado da identidade da logo (fundo grafite escuro, azul-marinho para proteção
   ativa, vermelho reservado exclusivamente para bloqueio, limite atingido, permissão pendente ou
   ação destrutiva, prata para textos secundários e branco suave para textos principais).
2. **Given** que o aplicativo exibe durações, horários, dias da semana ou razões de uso em qualquer
   tela, **When** formata os valores, **Then** aplica regras determinísticas e uniformes (`0` ->
   `"0 min"`, `42` -> `"42 min"`, `60` -> `"1h"`, `75` -> `"1h 15m"`; horários `00:00` a `23:59`;
   dias `"Todos os dias"`, `"Seg a Sex"`, `"Fim de semana"` ou abreviações `"Dom, Seg, Ter, Qua,
   Qui, Sex, Sáb"`; razão curta `"12m / 45m"` ou `"1h 5m / 1h 30m"`).
3. **Given** que o usuário aumenta a escala de fonte do sistema ou utiliza navegação por gestos e
   recortes de câmera/teclado virtual, **When** navega pelas 5 telas, **Then** nenhum cartão corta
   texto por altura rígida, todos os controles clicáveis mantêm área mínima de toque de 48 × 48
   unidades independentes de densidade (dp), textos principais e secundários mantêm contraste mínimo
   de 4,5:1, controles somente-ícone possuem descrições semânticas de acessibilidade e nenhum rodapé
   ou campo fica oculto sob barras do sistema ou teclado.

---

### Edge Cases

- **Aplicativo monitorado desinstalado do aparelho:** Ícone ausente não provoca erro ao renderizar o
  Dashboard ou a tela de regras; exibe ícone genérico neutro de fallback, selo `"Desinstalado"` no
  Dashboard e fluxo seguro para desativar ou remover o registro.
- **Permissão revogada em segundo plano com o app já aberto:** Ao retornar do menu de configurações
  do sistema para o Onboarding ou Dashboard, o estado das permissões é revalidado imediatamente sem
  polling contínuo e sem exigir reinício do app.
- **Limite diário excedido ou igual ao uso atual no momento da edição:** O usuário recebe aviso
  inline antes de salvar e, se a barra de progresso no Dashboard receber uso acima do limite (ex.:
  45 min usados para limite reduzido para 30 min), o preenchimento visual permanece limitado a 100%
  em vermelho.
- **Intervalo que atravessa a meia-noite (ex.: `22:00 – 07:00`):** Exibido com o selo `"+1 dia"` no
  cartão de intervalo e acompanhado de aviso explicativo no editor modal.
- **Tentativa de salvar intervalo inválido (`Início == Término` ou `0` dias selecionados) ou limite
  personalizado fora de `1..1440`:** Bloqueada na própria interface com feedback textual imediato em
  Português sem gravar dados inconsistentes.
- **Saída acidental da tela de regras com alteração pendente no limite diário:** Interceptada pelo
  diálogo `"Descartar alterações?"`; alterações de intervalos de horário já são persistidas
  imediatamente ao confirmar o editor ou alternar a chave, evitando ambiguidade.
- **Voltar físico/gesto na tela de bloqueio ou múltiplas tentativas rápidas de abertura do app
  bloqueado:** Nunca devolve ao aplicativo bloqueado, nunca empilha múltiplas telas de bloqueio e
  nunca puxa o Dashboard para frente; sempre encaminha para a tela inicial do dispositivo.
- **Lista grande de aplicativos instalados e rolagem rápida:** Carregamento assíncrono em segundo
  plano com indicador discreto e cache de ícones com limite fixo em memória para evitar travamentos
  e excesso de uso de RAM.
- **Fonte do sistema ampliada e nomes longos de aplicativos:** Nomes de aplicativos nos cartões e
  linhas usam truncamento elegante em uma linha com reticências (`...`), enquanto cartões crescem
  verticalmente conforme o conteúdo sem cortar textos.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001 (Identidade Visual Escura Fixa e Sem Distrações):** A interface do MVP DEVE operar
  exclusivamente em tema escuro fixo derivado da logo oficial do Nodist, desativando adaptações
  automáticas de cores do papel de parede do sistema, sem banners promocionais, gamificação
  excessiva, fontes externas empacotadas ou animações infinitas em loop.
- **FR-002 (Hierarquia Cromática Semântica):** A cor vermelha da paleta DEVE ser reservada
  exclusivamente para bloqueio ativo, limite diário atingido, permissão pendente/revogada e ações
  destrutivas (excluir intervalo ou remover aplicativo/histórico), nunca sendo aplicada a elementos
  neutros ou meramente informativos; a cor azul-marinho acentuada comunica proteção ativa e estados
  dentro do limite.
- **FR-003 (Idioma 100% Português do Brasil e Centralização de Textos):** Todos os rótulos,
  títulos, descrições, mensagens de validação, diálogos e descrições de acessibilidade DEVEM estar
  em Português do Brasil (`pt-BR`) e centralizados em recursos de texto (zero texto fixo espalhado
  fora dos recursos centralizados e formatadores de tempo/dias).
- **FR-004 (Fluxo de Navegação e Destino Inicial Condicional):** Ao abrir o aplicativo principal, o
  sistema DEVE iniciar no Onboarding caso falte qualquer uma das três permissões obrigatórias ou
  diretamente no Dashboard caso todas estejam concedidas; ao concluir o Onboarding, ele DEVE ser
  removido do histórico de navegação para que o gesto/botão Voltar no Dashboard feche o aplicativo.
- **FR-005 (Tela de Onboarding de Permissões):** O Onboarding DEVE apresentar logo, título,
  subtítulo explicativo sobre funcionamento 100% offline, os três cartões de permissão
  (`Serviço de Acessibilidade`, `Acesso ao Uso` e `Sobreposição sobre outros apps`) com selo
  `Concedida`/`Pendente`, atalho direto às configurações do sistema apenas quando pendente, dica
  discreta para restrições de instalação lateral caso o usuário abra as configurações de
  Acessibilidade mais de uma vez e o item permaneça pendente, revalidação automática ao retornar ao
  primeiro plano e botão fixo `"Continuar para o Nodist"` habilitado somente com todas as permissões
  concedidas.
- **FR-006 (Tela de Dashboard e Monitoramento Reativo):** O Dashboard DEVE exibir barra superior com
  `"Nodist"` e selo `"Proteção Ativa"` ou `"Atenção"`, banner condicional de permissão revogada com
  atalho para o Onboarding, dois cartões de métricas (**Tentativas evitadas hoje** com algarismos
  tabulares e **Tempo total hoje**), lista de aplicativos monitorados com seus respectivos estados
  (`Liberado`, `Bloqueado`, `Horário bloqueado`, `Desinstalado`), botão flutuante `+` para seleção
  de aplicativos, estado vazio amigável e atualização reativa aliada à recarga em retorno ao
  primeiro plano (sem polling).
- **FR-007 (Exibição Condicional de Progresso no Dashboard):** Cartões de aplicativos COM limite
  diário DEVEM exibir razão de uso, texto complementar (`"Restam ..."` ou `"Limite atingido"`) e
  barra de progresso arredondada limitada entre 0% e 100% (azul abaixo de 100%, vermelha ao atingir
  o limite); cartões SEM limite diário DEVEM exibir apenas `"<X> min hoje"` e `"Sem limite diário"`,
  NÃO devendo exibir barra de progresso ou porcentagem; a linha `"<N> tentativas evitadas hoje"` só
  DEVE aparecer quando houver ao menos 1 tentativa bloqueada no dia.
- **FR-008 (Tela de Seleção de Aplicativos):** A tela de seleção DEVE listar em ordem alfabética
  (insensível a maiúsculas/minúsculas) apenas aplicativos inicializáveis instalados no dispositivo,
  excluindo o próprio Nodist, oferecer busca em tempo real com botão de limpar e estado vazio
  dedicado, exibir contador de ativos, indicar itens `"Monitorado"` (permitindo tocar na linha para
  abrir suas regras) e usar a chave de alternância de forma não destrutiva (desligar desativa
  preservando regras e histórico; ligar reativa regras preservadas ou adiciona sem limite diário).
- **FR-009 (Tela de Regras — Limite Diário e Proteção de Alterações):** A tela de regras DEVE exibir
  ícone e nome do aplicativo, ação `"Salvar"` habilitada apenas quando houver mudança não salva no
  limite diário, diálogo `"Descartar alterações?"` ao voltar com mudança pendente, menu com
  `"Desativar monitoramento"` e `"Remover app e histórico"` (este último protegido por diálogo de
  confirmação antes da exclusão em cascata), cartão `"Limite diário"` com uso de hoje, chave
  liga/desliga, atalhos rápidos (`15 min`, `30 min`, `45 min`, `1h`, `Personalizado`), controle
  deslizante de `5` a `240` minutos (passo de `5` min), entrada personalizada validada entre `1` e
  `1440` minutos e aviso inline quando o limite rascunhado já tiver sido atingido hoje.
- **FR-010 (Tela de Regras — Intervalos de Bloqueio e Editor Modal):** A tela de regras DEVE
  explicar a lógica combinada **OU**, listar intervalos configurados com faixa `HH:MM – HH:MM`, selo
  `"+1 dia"` para faixas que cruzam a meia-noite, resumo dos dias, chave de ativação com
  persistência imediata, exclusão protegida por confirmação ou ação de desfazer e abertura em modo
  edição ao toque; o editor modal (`"Novo intervalo"` / `"Editar intervalo"`) DEVE fornecer
  seletores 24 horas de `"Início"` e `"Término"`, aviso inline para travessia da meia-noite,
  atalhos `Seg–Sex`, `Fim de semana` e `Todos`, sete botões circulares `D S T Q Q S S` alinhados à
  máscara semanal `1..127` e validação inline bloqueando `Início == Término` ou `0` dias
  selecionados.
- **FR-011 (Tela de Bloqueio Isolada):** A tela de bloqueio DEVE operar de forma isolada do fluxo
  principal do aplicativo (instância única, oculta dos aplicativos recentes e sem trazer o Dashboard
  à frente), exibir fundo escuro profundo, logo centralizada, título `"Acesso bloqueado pelo
  Nodist"`, nome do aplicativo bloqueado, motivo objetivo (`"Limite diário de <N> min atingido"` ou
  `"Bloqueado até <HH:MM>"`) e exclusivamente o botão `"Voltar para o início"`, sem qualquer ação de
  burla, prorrogação ou edição de regras; tanto o botão quanto o voltar do sistema DEVEM encaminhar
  imediatamente à tela inicial do dispositivo e encerrar a tela de bloqueio.
- **FR-012 (Formatação Determinística de Tempo e Dias):** O sistema DEVE formatar de maneira pura,
  reutilizável e verificável por testes: durações (`0` -> `"0 min"`, `42` -> `"42 min"`, `60` ->
  `"1h"`, `75` -> `"1h 15m"`), minutos do dia em formato 24h (`00:00`–`23:59`), máscaras semanais
  (`127` -> `"Todos os dias"`, `62` -> `"Seg a Sex"`, `65` -> `"Fim de semana"`, outras combinações
  como abreviações ordenadas de `Dom` a `Sáb`) e razões curtas de uso (`"12m / 45m"` ou `"1h 5m /
  1h 30m"`).
- **FR-013 (Carregamento Leve e Resiliente de Ícones):** Ícones de aplicativos DEVEM ser carregados
  de forma assíncrona sem travar a rolagem ou a resposta da interface, dimensionados de forma
  compacta com reaproveitamento temporário em memória de capacidade limitada e substituídos
  automaticamente por um ícone genérico neutro caso o aplicativo tenha sido desinstalado.
- **FR-014 (Acessibilidade, Ergonomia e Margens Seguras):** Todos os controles interativos DEVEM
  possuir área mínima de toque de 48 × 48 unidades independentes de densidade (dp); textos
  principais e secundários DEVEM manter razão de contraste mínima de 4,5:1 sobre os fundos escuros;
  cartões DEVEM usar altura flexível para suportar ampliação de fonte do sistema sem cortes; telas,
  rodapés fixos e campos de busca/entrada DEVEM respeitar margens seguras de barras do sistema,
  recortes de tela e teclado virtual; e botões somente-ícone e a logo DEVEM possuir descrições
  semânticas de acessibilidade.

### Key Entities *(include if feature involves data)*

- **Estado de Onboarding:** Representa o status atual de concessão das três permissões obrigatórias
  (Acessibilidade, Acesso ao Uso e Sobreposição) e o estado derivado de liberação completa para
  acesso ao Dashboard.
- **Resumo Visual de Aplicativo no Dashboard:** Visão consolidada de um aplicativo monitorado para
  exibição diária, contendo identificador, nome, minutos usados hoje, limite diário opcional,
  tentativas bloqueadas hoje, status operacional (`Liberado`, `Bloqueado`, `Horário bloqueado`,
  `Desinstalado`) e horário opcional de desbloqueio.
- **Item Selecionável de Aplicativo:** Representa um aplicativo inicializável instalado no aparelho
  na tela de seleção, contendo identificador, nome de exibição e indicador de monitoramento ativo.
- **Estado de Edição de Regras e Intervalo:** Representa o rascunho de edição do limite diário
  (comparado ao valor persistido para controle de alterações não salvas), a lista de intervalos
  salvos do aplicativo e o estado do editor modal de intervalo (modo criação/edição, minuto inicial,
  minuto final, máscara de dias `1..127` e mensagem de validação inline).
- **Contexto de Exibição de Bloqueio:** Conjunto mínimo de dados necessários para renderizar a tela
  de bloqueio isolada sem atrasar a exibição: identificador do aplicativo, nome legível, motivo do
  bloqueio (`Limite Diário` ou `Intervalo de Horário`) e parâmetro complementar (minutos do limite ou
  minuto do dia de término do bloqueio).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001 (Clareza e Velocidade do Onboarding):** Usuários conseguem identificar e ativar as três
  permissões obrigatórias com feedback visual imediato em menos de 2 minutos, com 100% de
  atualização automática do status ao retornar das configurações do sistema sem reinício do app.
- **SC-002 (Interrupção Imediata e Sem Atrito na Tela de Bloqueio):** 100% das exibições da tela de
  bloqueio ocorrem em menos de 300 ms após a tentativa de abertura, exibem claramente o aplicativo e
  o motivo do bloqueio, oferecem exclusivamente o retorno à tela inicial (por botão ou gesto Voltar)
  e produzem 0 instâncias empilhadas, 0 aparições nos recentes e 0 exposições indesejadas do
  Dashboard.
- **SC-003 (Precisão Visual e Ausência de Ruído no Dashboard):** 100% dos cartões sem limite diário
  omitirão barra de porcentagem, 100% dos cartões com limite manterão o progresso visual limitado a
  0%–100% com mudança cromática ao atingir o limite, e 100% dos casos de aplicativo desinstalado ou
  permissão revogada serão exibidos sem travamento nem encerramento inesperado.
- **SC-004 (Eficiência na Configuração de Regras e Busca):** Usuários localizam qualquer aplicativo
  instalado por busca em tempo real (insensível a maiúsculas/minúsculas) sem que o próprio Nodist
  apareça na lista, e 100% das tentativas de configurar limite fora de `1..1440` minutos ou
  intervalo com início igual ao término ou sem dias selecionados são bloqueadas com mensagem clara
  antes da gravação.
- **SC-005 (Consistência de Formatação e Acessibilidade):** 100% dos casos de teste dos formatadores
  de duração, horário 24h, razão de uso e máscara semanal passam sem discrepâncias; 100% dos
  controles interativos atendem à área de toque mínima de 48 × 48 dp; 100% dos textos principais e
  secundários mantêm contraste >= 4,5:1 sobre os fundos escuros; e 100% dos textos de interface
  estão em Português do Brasil sem textos soltos fora dos recursos centralizados.

## Assumptions

- **Alinhamento ao Princípio V da Constituição (Design-First / Google Stitch):** Os tons exatos da
  paleta escura derivada da logo oficial do Nodist são tratados como aproximações iniciais aprovadas
  para implementação, concentrados em um ponto único de definição de tema para que eventuais ajustes
  finos de cor vindos do protótipo no Google Stitch exijam substituição apenas desses tokens, sem
  impactar fluxos, telas ou regras desta especificação.
- **Integração com Especificações Anteriores (`001`, `002`, `003`):** Esta especificação cobre a
  camada de experiência visual e fluxos de usuário sobre a fundação de monitoramento/bloqueio
  (`002-core-blocking-architecture`) e persistência local (`003-local-data-persistence`), mantendo
  total compatibilidade com os contratos de máscara semanal (`1..127`), motivos de bloqueio e
  desativação não destrutiva já estabelecidos.
- **Identidade Gráfica e Assets:** A logo oficial do Nodist em formato transparente otimizado (até
  512 × 512 px) e o ícone adaptativo de launcher com fundo escuro serão fornecidos/integrados no
  módulo do aplicativo para manter o pacote leve.
- **Escopo Estrito de MVP (Fase 1):** Funcionalidades de Fase 2 (Limite de Sessão/Cooldown, Modo
  Estrito, Pausa Consciente e gráficos/métricas avançadas como Streak ou Horários de Pico) permanecem
  explicitamente fora do escopo desta interface.
- **Governança e Mapeamento Técnico:** Detalhes de implementação da interface nativa (estrutura de
  pacotes, componentes declarativos, gerenciamento de estado, rotas, componentes isolados do sistema
  e previews/testes instrumentados descritos na `SPEC 04`) permanecem governados por
  [constitution.md](file:///Users/diegoc/AndroidStudioProjects/nodist/.specify/memory/constitution.md)
  (v1.0.0) e serão detalhados integralmente na fase de planejamento técnico (`/speckit-plan`).
