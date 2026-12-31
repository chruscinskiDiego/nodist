# Feature Specification: Nodist MVP — Bloqueio de Aplicativos e Controle de Distrações

**Feature Branch**: `001-nodist-mvp`

**Created**: 2026-12-31

**Status**: Aprovada para Planejamento Técnico

**Input**: User description: "SPEC 01 — Especificação de Produto e Escopo (MVP) do Nodist (No Distraction): aplicativo Android nativo e ultraleve para bloqueio de aplicativos distrativos por limites diários de tempo e intervalos de horário configuráveis, com onboarding guiado de permissões, tela de bloqueio imediata, dashboard essencial offline e consolidação diária local."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Onboarding e Ativação das Permissões Obrigatórias (Priority: P1)

Como usuário que abre o Nodist pela primeira vez, quero ser guiado passo a passo na concessão das
três permissões obrigatórias do dispositivo (detecção de abertura de aplicativos, leitura de tempo
de uso e exibição sobre outros aplicativos) para que a proteção contra distrações funcione de forma
confiável desde o início.

**Why this priority**: Sem as três permissões críticas concedidas, o aplicativo não consegue detectar
aberturas, medir o consumo diário nem exibir a tela de bloqueio. É o pré-requisito funcional de toda
a experiência.

**Independent Test**: Pode ser testado independentemente instalando o app em um aparelho sem
permissões concedidas, percorrendo o fluxo de onboarding, concedendo cada permissão nas
configurações do sistema e confirmando a atualização automática de status até a liberação da
proteção completa.

**Acceptance Scenarios**:

1. **Given** que o usuário abre o Nodist pela primeira vez sem permissões concedidas, **When** o
   aplicativo inicia, **Then** o fluxo de onboarding é exibido listando as três permissões
   obrigatórias com status `Pendente` e um botão de atalho direto para a configuração correspondente
   de cada uma.
2. **Given** que o usuário está na tela de onboarding e toca no botão de uma permissão pendente,
   **When** concede a permissão nas configurações do aparelho e retorna ao Nodist, **Then** o status
   daquela permissão atualiza automaticamente para `Concedida` sem exigir reinício do aplicativo.
3. **Given** que apenas parte das permissões obrigatórias está concedida, **When** o usuário tenta
   avançar para a proteção ativa completa, **Then** o sistema mantém visível quais permissões ainda
   estão pendentes e só libera a proteção ativa completa quando as três estiverem concedidas.
4. **Given** que o usuário já concluiu o onboarding e posteriormente revoga uma das permissões nas
   configurações do aparelho, **When** reabre o Nodist, **Then** o aplicativo não falha e exibe no
   Dashboard um alerta discreto indicando proteção incompleta com atalho direto para reativação.

---

### User Story 2 - Seleção de Aplicativos Monitorados e Limite Diário de Uso (Priority: P1)

Como usuário, quero escolher quais aplicativos instalados serão monitorados pelo Nodist e definir
um limite máximo diário de minutos para cada um deles, para controlar o tempo total que gasto em
redes sociais e outros apps distrativos.

**Why this priority**: Selecionar os aplicativos-alvo e impor um limite diário de uso constitui o
núcleo primário de valor do produto.

**Independent Test**: Pode ser testado independentemente listando os aplicativos do dispositivo,
filtrando pela busca, ativando o monitoramento em um aplicativo e configurando, editando e removendo
seu limite diário de minutos.

**Acceptance Scenarios**:

1. **Given** que o usuário acessa a tela de seleção de aplicativos, **When** a lista é carregada,
   **Then** são exibidos o ícone e o nome real de cada aplicativo inicializável instalado no
   dispositivo, ocultando processos internos de sistema irrelevantes e excluindo o próprio Nodist.
2. **Given** que a lista de aplicativos está aberta, **When** o usuário digita parte do nome de um
   aplicativo na busca, **Then** a lista é filtrada em tempo real sem diferenciar maiúsculas de
   minúsculas.
3. **Given** que o usuário ativa ou desativa o monitoramento de um aplicativo, **When** alterna o
   controle do item, **Then** a alteração é salva imediatamente no dispositivo e passa a valer na
   hora para o mecanismo de proteção.
4. **Given** que um aplicativo está monitorado, **When** o usuário configura um limite diário (por
   atalhos como 15, 30, 45, 60 minutos ou valor personalizado), altera esse limite ou o remove,
   **Then** a regra é persistida localmente e o bloqueio passa a considerar o tempo utilizado desde a
   meia-noite local (`00:00:00`) até o momento atual.
5. **Given** que um aplicativo monitorado atingiu o limite diário hoje, **When** o relógio do
   aparelho vira para `00:00` do dia seguinte, **Then** a contagem de uso diário recomeça
   automaticamente e o acesso é liberado (salvo se houver regra de horário ativa no momento).

---

### User Story 3 - Interceptação Imediata e Tela de Bloqueio (Priority: P1)

Como usuário, quero ser impedido imediatamente de acessar um aplicativo bloqueado e ver uma tela de
aviso objetiva e de baixo estímulo, para quebrar o hábito automático de abrir redes sociais sem
pensar.

**Why this priority**: É a entrega tangível do propósito do Nodist; sem interceptação rápida e
confiável, as regras configuradas não produzem efeito prático.

**Independent Test**: Pode ser testado independentemente configurando um limite já excedido ou uma
faixa horária ativa para um aplicativo real instalado no aparelho, tentando abri-lo e validando a
aparição imediata da tela de bloqueio, o redirecionamento à tela inicial e o incremento único do
contador de tentativas evitadas.

**Acceptance Scenarios**:

1. **Given** que um aplicativo monitorado violou seu limite diário (`tempo usado >= limite diário`)
   ou está dentro de um intervalo de horário bloqueado ativo, **When** o usuário tenta abrir esse
   aplicativo, **Then** a tela de bloqueio do Nodist aparece imediatamente (em menos de 300 ms após
   a abertura), impedindo a interação com o aplicativo alvo.
2. **Given** que a tela de bloqueio está sendo exibida, **When** o usuário visualiza o conteúdo,
   **Then** a tela apresenta a identidade visual do Nodist, o nome do aplicativo bloqueado, o motivo
   objetivo do bloqueio (por exemplo, *"Limite diário de 30 min atingido"* ou *"Bloqueado até
   18:00"*) e o botão principal **"Voltar para o início"**.
3. **Given** que a tela de bloqueio está aberta, **When** o usuário toca em **"Voltar para o
   início"** ou aciona o botão/gesto físico de voltar do aparelho, **Then** o usuário é levado à
   tela inicial do dispositivo e nunca devolvido ao aplicativo bloqueado.
4. **Given** que um aplicativo bloqueado é aberto pelo usuário, **When** a interceptação ocorre,
   **Then** exatamente 1 evento de tentativa bloqueada é registrado com data/hora e motivo,
   ignorando disparos duplicados consecutivos dentro de uma curta janela de estabilização para a
   mesma abertura.

---

### User Story 4 - Regras de Intervalo de Horário e Agendamento Semanal (Priority: P2)

Como usuário, quero configurar faixas de horário e dias da semana em que determinados aplicativos
ficam proibidos, para evitar distrações durante o trabalho, os estudos ou o período de sono.

**Why this priority**: Complementa o limite diário com bloqueios baseados em rotina, cobrindo o
segundo grande caso de uso do MVP sem depender de consumo prévio de minutos.

**Independent Test**: Pode ser testado independentemente cadastrando faixas horárias diurnas e
noturnas (cruzando meia-noite) em um aplicativo monitorado, alternando dias da semana e estado
ativo/inativo, e validando se o bloqueio aciona apenas nos períodos e dias selecionados.

**Acceptance Scenarios**:

1. **Given** que o usuário abre a configuração de um aplicativo monitorado, **When** cria, edita,
   ativa/desativa ou exclui um ou mais intervalos de horário (com hora de início `HH:MM`, hora de
   término `HH:MM`, seleção múltipla de dias de Domingo a Sábado e estado ativo/inativo), **Then**
   as regras são salvas imediatamente no dispositivo.
2. **Given** que um aplicativo possui um intervalo diurno ativo (ex.: `08:00` às `18:00` de segunda
   a sexta), **When** o usuário tenta abrir o aplicativo na quarta-feira às `10:30`, **Then** o
   aplicativo é bloqueado; **When** tenta abrir no sábado às `10:30`, **Then** o bloqueio de
   horário não é acionado.
3. **Given** que um aplicativo possui um intervalo noturno que cruza a meia-noite (ex.: `22:00` às
   `07:00` selecionado para sexta-feira), **When** o usuário tenta abrir o aplicativo na
   sexta-feira às `23:15` ou no sábado às `06:30`, **Then** o aplicativo é bloqueado; **When**
   tenta abrir no sábado às `07:00`, **Then** o intervalo não bloqueia mais.
4. **Given** que um aplicativo possui simultaneamente regra de Limite Diário e regra de Intervalo
   de Horário, **When** qualquer uma das duas regras é violada, **Then** o bloqueio é disparado
   (lógica `OU`).

---

### User Story 5 - Dashboard Essencial de Acompanhamento Diário (Priority: P2)

Como usuário, quero abrir o Nodist e ver rapidamente o status da minha proteção, quantas tentativas
de distração evitei hoje, quanto tempo gastei nos aplicativos monitorados e a situação de cada um,
para acompanhar meu progresso e ajustar minhas regras com um toque.

**Why this priority**: Fornece visibilidade imediata do valor entregue pelo aplicativo e serve como
ponto central de navegação para ajustar regras e monitorar a saúde das permissões.

**Independent Test**: Pode ser testado independentemente após monitorar aplicativos com e sem
limite diário, acionar bloqueios e abrir o Dashboard para validar todos os indicadores, barras de
progresso, estados visuais de bloqueio e navegação para configuração de regras.

**Acceptance Scenarios**:

1. **Given** que o usuário abre o Dashboard com permissões ativas e aplicativos monitorados,
   **When** a tela é exibida, **Then** mostra o status geral da proteção (`Ativo` ou `Atenção
   necessária`), o indicador de destaque **Tentativas Evitadas Hoje**, o **Tempo Total Hoje** gasto
   nos apps monitorados e a lista de aplicativos monitorados.
2. **Given** que a lista de aplicativos monitorados é exibida no Dashboard, **When** um aplicativo
   possui limite diário configurado, **Then** exibe ícone, nome, tempo usado hoje em relação ao
   limite, barra de progresso correspondente e indicação visual caso esteja atualmente bloqueado
   (por limite ou por horário).
3. **Given** que um aplicativo monitorado possui apenas regra de horário (sem limite diário),
   **When** é exibido no Dashboard, **Then** apresenta o tempo usado hoje de forma limpa sem barra
   de porcentagem quebrada ou inválida.
4. **Given** que uma nova tentativa de abertura foi bloqueada pelo Nodist, **When** o usuário
   retorna ao Dashboard, **Then** o contador de **Tentativas Evitadas Hoje** reflete
   automaticamente o incremento.
5. **Given** que o usuário está no Dashboard, **When** toca em qualquer aplicativo monitorado da
   lista, **Then** é direcionado à tela de configuração de regras (limite diário e intervalos de
   horário) daquele aplicativo.

---

### User Story 6 - Consolidação Diária do Histórico Local (Priority: P3)

Como usuário, quero que o Nodist consolide automaticamente no dispositivo o resumo diário de tempo
de uso e tentativas evitadas na virada de cada dia, para manter um histórico local leve e confiável
sem consumir bateria excessiva.

**Why this priority**: Garante integridade histórica para a virada de dia e prepara a base local de
dados do produto sem bloquear o uso imediato das funcionalidades centrais do MVP.

**Independent Test**: Pode ser testado independentemente acionando a rotina de consolidação diária
para uma data específica mais de uma vez e confirmando que o resumo consolidado por aplicativo é
persistido corretamente sem registros duplicados.

**Acceptance Scenarios**:

1. **Given** que o dia terminou com uso e tentativas bloqueadas registradas para aplicativos
   monitorados, **When** a rotina diária de consolidação é executada na virada do dia, **Then** o
   sistema grava no armazenamento local o total de minutos utilizados e o total de tentativas
   bloqueadas do dia anterior para cada aplicativo monitorado.
2. **Given** que a rotina de consolidação diária é reexecutada para a mesma data e o mesmo
   aplicativo, **When** o resumo é salvo, **Then** o registro existente é atualizado ou mantido sem
   criar duplicidades para a combinação `data + aplicativo`.

---

### Edge Cases

- **Aplicativo monitorado desinstalado:** Se o usuário desinstalar um aplicativo previamente
  monitorado, o Nodist NÃO DEVE travar ao carregar ícones ou renderizar o Dashboard; o item deve
  ser tratado de forma graciosa (ocultando-o da lista ativa ou marcando-o como inativo/removido).
- **Regra violada enquanto o usuário já está dentro do aplicativo:** No MVP orientado a eventos de
  troca de janela, o bloqueio é garantido imediatamente na abertura ou retorno ao aplicativo; como
  evolução compatível com o princípio de zero verificações contínuas, o sistema pode agendar um
  disparo pontual apenas enquanto o aplicativo monitorado permanecer em primeiro plano.
- **Permissão revogada em segundo plano:** Se o usuário ou o sistema operacional desativar alguma
  permissão obrigatória, o aplicativo NÃO DEVE falhar e DEVE sinalizar proteção incompleta no
  Dashboard na próxima abertura, com atalho direto para reativação.
- **Múltiplas regras violadas simultaneamente:** Se um aplicativo tiver atingido o limite diário e
  também estiver dentro de um intervalo de horário bloqueado, o sistema DEVE priorizar a exibição
  do motivo de **Limite Diário atingido**.
- **Reinicialização do dispositivo:** Após reiniciar o aparelho, com as permissões mantidas ativas
  no sistema, a proteção de bloqueio DEVE continuar interceptando aplicativos bloqueados sem exigir
  que o usuário abra o Nodist manualmente.
- **Nenhum aplicativo monitorado configurado:** Ao concluir o onboarding sem nenhum aplicativo
  selecionado, o Dashboard DEVE exibir um estado vazio claro orientando o usuário a escolher seus
  primeiros aplicativos para monitorar.
- **Intervalo noturno na virada de semana (Domingo -> Segunda ou Sábado -> Domingo):** Um intervalo
  que cruza a meia-noite iniciado no sábado às `22:00` até `07:00` DEVE bloquear corretamente a
  madrugada de domingo (`00:00`–`06:59`) mesmo que domingo não esteja marcado como dia de início.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001 (Verificação de Permissões):** O sistema DEVE verificar continuamente ao retornar ao
  primeiro plano o estado das três permissões obrigatórias (detecção de abertura de apps, leitura de
  tempo de uso e exibição sobre outros apps), classificando cada uma como `Pendente` ou `Concedida`.
- **FR-002 (Fluxo de Onboarding):** O sistema DEVE apresentar o onboarding guiado na primeira
  abertura enquanto as permissões obrigatórias não estiverem concedidas, fornecendo atalho direto
  para a tela de configuração de cada permissão e atualizando o status automaticamente no retorno.
- **FR-003 (Alerta de Proteção Incompleta):** O sistema DEVE exibir um alerta discreto no Dashboard
  sempre que qualquer permissão obrigatória estiver revogada ou pendente, com ação direta para
  reativação, liberando o estado de proteção completa somente quando todas estiverem concedidas.
- **FR-004 (Listagem de Aplicativos Instalados):** O sistema DEVE listar os aplicativos instalados
  pelo usuário que possuam ponto de entrada inicializável, exibindo nome real e ícone, ocultando
  processos internos de sistema irrelevantes e excluindo o próprio Nodist para impedir
  auto-bloqueio.
- **FR-005 (Busca e Ativação de Monitoramento):** O sistema DEVE permitir busca em tempo real por
  nome do aplicativo (insensível a maiúsculas/minúsculas) e ativação/desativação individual do
  monitoramento com persistência local imediata e reflexo instantâneo nas regras de bloqueio.
- **FR-006 (Configuração de Limite Diário):** O sistema DEVE permitir definir, alterar ou remover
  um limite diário opcional em minutos (com atalhos pré-definidos como 15, 30, 45 e 60 minutos além
  de entrada personalizada) para cada aplicativo monitorado.
- **FR-007 (Avaliação de Limite Diário):** O sistema DEVE calcular o tempo consumido no dia atual a
  partir da meia-noite local (`00:00:00`) até o instante corrente e considerar o aplicativo
  bloqueado até a próxima virada de dia (`00:00`) sempre que `tempo usado >= limite diário`.
- **FR-008 (Gestão de Intervalos de Horário):** O sistema DEVE permitir criar, editar, ativar,
  desativar e excluir zero, um ou múltiplos intervalos de bloqueio por aplicativo monitorado, cada
  um contendo hora de início (`HH:MM`), hora de término (`HH:MM`), seleção múltipla de dias da
  semana (Domingo a Sábado) e estado ativo/inativo.
- **FR-009 (Avaliação de Intervalos Diurnos e Noturnos):** O sistema DEVE avaliar corretamente
  tanto intervalos no mesmo dia (ex.: `08:00`–`18:00`) quanto intervalos que cruzam a meia-noite
  (ex.: `22:00`–`07:00`, bloqueando de `22:00` a `23:59` do dia marcado e de `00:00` a `06:59` do
  dia seguinte), desconsiderando dias desmarcados e intervalos inativos.
- **FR-10 (Combinação e Prioridade de Regras):** O sistema DEVE aplicar lógica `OU` quando um
  aplicativo possuir limite diário e intervalos de horário configurados; quando ambos estiverem
  violados simultaneamente, DEVE priorizar a apresentação do motivo de limite diário atingido.
- **FR-011 (Interceptação e Tela de Bloqueio):** Ao detectar abertura de aplicativo monitorado com
  regra violada, o sistema DEVE apresentar imediatamente uma tela de bloqueio minimalista exibindo
  a identidade visual do Nodist, o nome do aplicativo bloqueado, o motivo objetivo do bloqueio e o
  botão principal **"Voltar para o início"**.
- **FR-12 (Saída Segura do Bloqueio):** O botão **"Voltar para o início"** e o botão/gesto de
  voltar do dispositivo na tela de bloqueio DEVEM redirecionar o usuário para a tela inicial do
  aparelho, impedindo o retorno ao aplicativo bloqueado.
- **FR-13 (Registro de Tentativas com Debounce):** A cada interceptação efetiva, o sistema DEVE
  registrar exatamente 1 tentativa bloqueada com data/hora e motivo, aplicando uma janela curta de
  estabilização (*debounce*) por aplicativo para evitar contagens duplicadas de uma mesma abertura.
- **FR-14 (Dashboard Essencial):** O sistema DEVE exibir no Dashboard o status geral da proteção
  (`Ativo` / `Atenção necessária`), o total de **Tentativas Evitadas Hoje**, o **Tempo Total Hoje**
  nos aplicativos monitorados e a lista de aplicativos monitorados com ícone, nome, tempo usado hoje,
  progresso frente ao limite diário (quando houver limite) e indicação de bloqueio ativo.
- **FR-15 (Navegação para Regras):** Tocar em qualquer aplicativo monitorado listado no Dashboard
  DEVE abrir sua tela de configuração de regras de limite diário e intervalos de horário.
- **FR-16 (Consolidação Diária sem Duplicidade):** O sistema DEVE consolidar automaticamente, na
  virada do dia e respeitando economia de bateria do aparelho, o resumo diário de tempo total de
  uso (em minutos) e tentativas bloqueadas por aplicativo monitorado sem duplicidade para a chave
  `data + aplicativo`.
- **FR-17 (Privacidade Offline-First):** Todos os dados de aplicativos monitorados, regras,
  tentativas bloqueadas e histórico diário DEVEM permanecer exclusivamente no dispositivo, sem
  contas, login, sincronização em nuvem, analytics externos, telemetria ou acesso à internet.
- **FR-18 (Monitoramento Orientado a Eventos e Resiliência):** O monitoramento de abertura de
  aplicativos DEVE ser inteiramente orientado a eventos do sistema (sem verificações periódicas
  contínuas em segundo plano), mantendo operação contínua após bloqueio/desbloqueio de tela e após
  reinicialização do dispositivo.
- **FR-19 (Tratamento de Aplicativos Desinstalados):** O sistema DEVE detectar ou tolerar
  aplicativos monitorados que foram desinstalados do aparelho sem gerar falhas visuais ou travamento
  no Dashboard ou no monitoramento.

### Key Entities *(include if feature involves data)*

- **Aplicativo Monitorado:** Representa um aplicativo instalado selecionado pelo usuário para gestão
  no Nodist. Atributos-chave: identificador único do aplicativo, nome de exibição, estado de
  monitoramento (ativo/inativo) e limite diário opcional em minutos.
- **Intervalo de Horário (Agendamento):** Representa uma faixa horária recorrente associada a um
  Aplicativo Monitorado (relação 1:N). Atributos-chave: hora/minuto de início, hora/minuto de
  término, conjunto de dias da semana aplicáveis (Domingo a Sábado) e estado ativo/inativo.
- **Tentativa Bloqueada:** Representa cada interceptação efetiva realizada pelo Nodist para um
  Aplicativo Monitorado. Atributos-chave: aplicativo alvo, data/hora do bloqueio e motivo do
  bloqueio (limite diário ou intervalo de horário).
- **Resumo Diário Consolidado:** Representa o histórico consolidado de um dia encerrado para um
  Aplicativo Monitorado, com unicidade por `data + aplicativo`. Atributos-chave: data civil local,
  aplicativo alvo, tempo total utilizado no dia (em minutos) e total de tentativas evitadas no dia.
- **Estado de Permissões:** Visão em tempo real da disponibilidade das três permissões obrigatórias
  do dispositivo (detecção de abertura, acesso ao uso e sobreposição em tela) usada pelo onboarding
  e pelo indicador de saúde do Dashboard.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001 (Velocidade de Interceptação):** Em 95% ou mais das tentativas de abertura de um
  aplicativo bloqueado em dispositivo Android físico, a tela de bloqueio do Nodist é exibida em
  menos de 300 milissegundos após a abertura, impedindo interação com o aplicativo alvo.
- **SC-002 (Conclusão do Onboarding):** 100% dos usuários em teste de validação conseguem ativar as
  três permissões obrigatórias e concluir o onboarding em menos de 2 minutos, com atualização
  imediata de status ao retornar de cada configuração.
- **SC-003 (Precisão das Regras de Bloqueio):** 100% dos cenários de avaliação de regras — limite
  diário atingido/não atingido, intervalos diurnos, intervalos noturnos cruzando meia-noite, dias da
  semana selecionados/desmarcados e combinação `OU` com prioridade de limite diário — produzem a
  decisão esperada sem falsos positivos ou falsos negativos.
- **SC-004 (Confiabilidade de Contagem):** Cada tentativa distinta de abertura de aplicativo
  bloqueado incrementa o contador **Tentativas Evitadas Hoje** em exatamente 1 unidade e reflete o
  novo valor imediatamente na próxima visualização do Dashboard.
- **SC-005 (Integridade do Histórico Diário):** A consolidação diária grava 100% dos resumos de
  aplicativos monitorados com zero registros duplicados para a mesma combinação de data e
  aplicativo, mesmo sob reexecuções.
- **SC-006 (Eficiência e Privacidade):** O aplicativo opera 100% offline (zero requisições de rede
  e zero coleta externa de dados) e mantém impacto negligenciável de bateria em uso diário normal
  sem qualquer rotina de verificação contínua em segundo plano.
- **SC-007 (Resiliência Operacional):** A proteção permanece funcional em 100% dos testes após
  bloqueio/desbloqueio da tela, após reinicialização do dispositivo e sem travamentos quando um
  aplicativo monitorado é desinstalado ou uma permissão é revogada.

## Assumptions

- **Limites de entrada de regras:** Um limite diário customizado aceita valores inteiros positivos
  em minutos (mínimo de 1 minuto e máximo de 1440 minutos por dia). Um intervalo de horário válido
  exige hora de início diferente da hora de término e pelo menos um dia da semana selecionado.
- **Janela de debounce na tela de bloqueio:** Adota-se como padrão uma janela curta de
  estabilização de 5 segundos por aplicativo para evitar duplicidade de registro de tentativa
  bloqueada em uma mesma ação de abertura.
- **Comportamento para aplicativo já aberto na transição de regra:** No MVP, a garantia de bloqueio
  cobre toda abertura ou retorno ao aplicativo monitorado; bloqueio proativo enquanto o usuário já
  permanece dentro do aplicativo pode ser entregue como refinamento pontual orientado a eventos,
  nunca por verificação contínua em loop.
- **Fronteira de Escopo (Fora do MVP — Fase 2):** Estão explicitamente excluídos desta
  especificação e reservados para a Fase 2 após validação estável do MVP:
  - Limite de sessão com *cooldown* obrigatório;
  - Modo Estrito (anti-burla com fricção para edição/desativação de regras);
  - Pausa Consciente (tela de respiro antes de abrir um aplicativo permitido);
  - Métricas avançadas no Dashboard (*Streak*, Tempo Recuperado estimado e Horários de Pico);
  - Exportação ou backup manual de dados locais.
- **Dependências de Governança e Design:** Restrições técnicas (plataforma Android nativa, stack
  oficial e camadas arquiteturais) e a validação prévia do protótipo visual no Google Stitch antes
  da especificação de UI são regidas por [constitution.md](file:///Users/diegoc/AndroidStudioProjects/nodist/.specify/memory/constitution.md)
  (v1.0.0) e serão detalhadas na fase de planejamento técnico (`/speckit-plan`).
