# Feature Specification: Modelo de Dados Local, Integridade e Retenção Histórica do Nodist

**Feature Branch**: `003-local-data-persistence`

**Created**: 2026-12-31

**Status**: Aprovada para Planejamento Técnico

**Input**: User description: "SPEC 03 — Modelo de Dados e Persistência do Nodist: armazenamento 100% local e offline-first como fonte única de verdade para aplicativos gerenciados, intervalos de bloqueio, eventos de bloqueio e resumos diários consolidados; integridade referencial com preservação ao desativar e limpeza em cascata ao excluir definitivamente; janelas diárias semi-abertas; contagens agrupadas sem consultas redundantes; retenção leve de 90 dias para eventos brutos após consolidação; e versionamento seguro do esquema sem perda de dados em atualizações futuras."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Persistência Local Confiável de Aplicativos e Regras (Priority: P1)

Como usuário do Nodist, quero que meus aplicativos monitorados, limites diários e intervalos de
horário sejam salvos localmente de forma íntegra e atualizados imediatamente em todas as telas e no
motor de bloqueio, preservando minhas regras se eu pausar temporariamente o monitoramento de um
aplicativo.

**Why this priority**: É a fonte única de verdade de toda a proteção; qualquer perda de regra,
registro inválido ou inconsistência de estado compromete o propósito central do aplicativo.

**Independent Test**: Pode ser testado independentemente inserindo, atualizando, desativando e
reativando aplicativos gerenciados (com e sem limite diário) e intervalos de horário, validando
invariantes de entrada, filtragem apenas de regras habilitadas no cache ativo e atualização reativa
imediata.

**Acceptance Scenarios**:

1. **Given** que o usuário adiciona um aplicativo ao Nodist com ou sem limite diário e cadastra
   múltiplos intervalos de bloqueio, **When** as configurações são salvas, **Then** permanecem
   disponíveis localmente de forma consistente, ordenadas alfabeticamente para aplicativos e por
   horário para intervalos.
2. **Given** que um aplicativo gerenciado possui limite diário, intervalos e histórico registrados,
   **When** o usuário desativa temporariamente o monitoramento desse aplicativo, **Then** o
   aplicativo deixa de compor o conjunto ativo de proteção, mas seu limite diário, seus intervalos
   e seu histórico permanecem integralmente preservados caso o usuário o reative depois.
3. **Given** que um aplicativo ativo possui intervalos habilitados e intervalos pausados, **When**
   o conjunto de regras ativas é entregue ao mecanismo de proteção, **Then** apenas aplicativos
   ativos e intervalos habilitados são considerados na avaliação de bloqueio.
4. **Given** que o usuário tenta gravar dados inválidos (como auto-monitoramento do próprio Nodist,
   limite diário fora de `1` a `1440` minutos, intervalo com início igual ao término, horário fora
   de `00:00`–`23:59` ou nenhum dia da semana selecionado), **When** o sistema valida antes da
   gravação, **Then** a operação é rejeitada sem corromper o armazenamento local.

---

### User Story 2 - Contagem Precisa de Tentativas Evitadas e Consultas Agrupadas (Priority: P1)

Como usuário, quero que cada tentativa de distração bloqueada seja registrada com data/hora exata e
motivo legível, alimentando automaticamente o total global do dia e os totais individuais por
aplicativo no Dashboard sem atrasos nem distorções na virada da meia-noite.

**Why this priority**: O indicador de **Tentativas Evitadas** é o principal retorno visual de valor
para o usuário e precisa ser exato na fronteira entre dias civis locais.

**Independent Test**: Pode ser testado independentemente inserindo eventos de bloqueio exatamente
no início do dia (`00:00:00`), durante o dia e exatamente no início do dia seguinte, validando a
janela semi-aberta `[início, fim)`, a contagem global, o agrupamento por aplicativo e a preservação
fiel do motivo (`Limite Diário` ou `Intervalo de Horário`).

**Acceptance Scenarios**:

1. **Given** eventos de bloqueio ocorridos exatamente às `00:00:00` de hoje, às `14:30:00` de hoje
   e exatamente às `00:00:00` de amanhã, **When** o sistema calcula a contagem do dia de hoje,
   **Then** contabiliza apenas os eventos ocorridos dentro da janela semi-aberta `[00:00:00 de hoje,
   00:00:00 de amanhã)` (incluindo o início exato e excluindo o instante exato da meia-noite
   seguinte).
2. **Given** bloqueios distribuídos entre múltiplos aplicativos no dia atual, **When** o Dashboard
   solicita os totais por aplicativo, **Then** obtém todas as contagens agrupadas em uma única
   consulta consolidada, atualizando automaticamente a cada novo bloqueio registrado.
3. **Given** que um bloqueio foi registrado por limite diário ou por intervalo de horário, **When**
   o registro é persistido e lido posteriormente, **Then** o motivo armazenado em formato textual
   explícito é recuperado fielmente sem risco de corrupção ao adicionar novos motivos no futuro.

---

### User Story 3 - Consolidação Diária Idempotente e Retenção Enxuta de 90 Dias (Priority: P2)

Como usuário de longo prazo, quero que o Nodist consolide automaticamente o resumo diário de uso e
bloqueios na virada do dia — incluindo aplicativos desativados ao longo do dia anterior — e limpe
eventos brutos antigos com mais de 90 dias, mantendo o histórico leve e independente da retenção
curta do sistema operacional.

**Why this priority**: Mantém o aplicativo leve por anos de uso (alinhado ao princípio de leveza
extrema) enquanto preserva resumos históricos e dados recentes suficientes para futuras métricas.

**Independent Test**: Pode ser testado independentemente consolidando o mesmo dia duas vezes
seguidas para aplicativos ativos e aplicativos que tiveram bloqueios antes de serem desativados, e
executando a limpeza de retenção com eventos mais antigos e mais recentes que 90 dias.

**Acceptance Scenarios**:

1. **Given** que o dia anterior teve uso e bloqueios tanto em aplicativos ainda ativos quanto em um
   aplicativo desativado no meio do dia, **When** a rotina diária de consolidação executa após a
   meia-noite, **Then** consolida o tempo total usado e o total de tentativas bloqueadas para toda a
   união de aplicativos ativos e aplicativos que tiveram eventos naquele dia.
2. **Given** que a rotina de consolidação é executada mais de uma vez para a mesma data e o mesmo
   aplicativo, **When** os resumos são gravados, **Then** o registro único por `(data, aplicativo)`
   é atualizado sem criar duplicidades.
3. **Given** que existem eventos brutos de bloqueio com mais de 90 dias e eventos dentro dos
   últimos 90 dias, **When** a limpeza pós-consolidação é executada após confirmação da gravação
   dos resumos diários, **Then** apenas os eventos anteriores à janela de 90 dias são removidos,
   preservando integralmente todos os resumos diários consolidados.

---

### User Story 4 - Integridade Referencial na Remoção Definitiva e Evolução Segura (Priority: P2)

Como usuário e mantenedor do produto, quero que a remoção definitiva de um aplicativo gerenciado
elimine todos os seus registros dependentes sem deixar dados órfãos, e que o modelo de dados possua
esquema versionado e política não-destrutiva para que atualizações futuras nunca apaguem minhas
regras nem meu histórico.

**Why this priority**: Evita acúmulo de registros órfãos e protege a base de dados do usuário contra
perda total quando funcionalidades da Fase 2 forem lançadas.

**Independent Test**: Pode ser testado independentemente excluindo definitivamente um aplicativo
gerenciado com intervalos, eventos e resumos diários associados (confirmando remoção completa em
cascata) e verificando a presença do artefato versionado do esquema inicial e ausência de política
de limpeza destrutiva em atualizações.

**Acceptance Scenarios**:

1. **Given** um aplicativo gerenciado que possui intervalos de bloqueio, eventos de bloqueio e
   resumos diários associados, **When** o usuário ou a rotina de limpeza realiza sua exclusão
   definitiva, **Then** todos os intervalos, eventos e resumos vinculados àquele aplicativo são
   removidos automaticamente em cascata, sem deixar registros órfãos.
2. **Given** uma atualização futura do aplicativo que introduza novas colunas ou tabelas, **When**
   a versão do modelo de dados evolui, **Then** existe histórico versionado do esquema desde a
   versão 1 e nenhuma política destrutiva silenciosa apaga regras ou histórico já salvos pelo
   usuário.

---

### Edge Cases

- **Evento exatamente na virada da meia-noite (`00:00:00.000`):** Pertence exclusivamente ao novo dia
  (início inclusivo, fim exclusivo `[start, end)`), nunca sendo contado em dois dias nem perdido
  entre dias.
- **Aplicativo desinstalado do aparelho com registro salvo:** A ausência do aplicativo no dispositivo
  NÃO DEVE causar erro ao consultar o histórico ou renderizar listas; o registro pode permanecer
  oculto ou sinalizado até o usuário optar por desativá-lo ou removê-lo definitivamente.
- **Aplicativo com bloqueios ontem mas desativado antes da meia-noite:** A consolidação diária DEVE
  incluir o aplicativo no resumo de ontem desde que seu cadastro ainda exista na lista de
  aplicativos gerenciados.
- **Consulta de intervalo de datas históricas sem dados:** Consultas por intervalo de datas ou por
  aplicativo sem registros DEVEM retornar coleção vazia sem falhas.
- **Falha durante consolidação diária antes da limpeza de 90 dias:** A remoção de eventos brutos
  antigos SÓ DEVE ocorrer após a gravação bem-sucedida dos resumos diários consolidados.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001 (Persistência 100% Local como Fonte Única de Verdade):** Todos os dados de aplicativos
  gerenciados, intervalos de bloqueio, eventos de bloqueio e resumos diários consolidados DEVEM ser
  armazenados exclusivamente no dispositivo (zero sincronização remota, nuvem ou telemetria) e
  expostos de forma reativa às telas e ao cache de proteção.
- **FR-002 (Cadastro de Aplicativos Gerenciados):** O sistema DEVE persistir para cada aplicativo
  gerenciado: identificador único do aplicativo, nome de exibição, limite diário opcional em minutos
  (nulo quando sem limite diário), indicador de monitoramento ativo (`ativo` por padrão) e data/hora
  de criação.
- **FR-003 (Cadastro de Intervalos de Bloqueio):** O sistema DEVE persistir zero, um ou múltiplos
  intervalos por aplicativo gerenciado, contendo minuto inicial do dia (`0..1439`), minuto final do
  dia (`0..1439`), máscara de 7 bits para dias da semana (`1..127`, onde Domingo=`1`, Segunda=`2`,
  Terça=`4`, Quarta=`8`, Quinta=`16`, Sexta=`32`, Sábado=`64`) e indicador de ativação (`habilitado`
  por padrão).
- **FR-004 (Registro de Eventos de Bloqueio com Motivo Explícito):** O sistema DEVE persistir cada
  tentativa interceptada (após estabilização contra duplicatas) com identificador do aplicativo,
  timestamp em milissegundos epoch (UTC) e motivo armazenado em formato textual explícito
  (`DAILY_LIMIT` ou `SCHEDULE`).
- **FR-005 (Resumo Diário Consolidado Idempotente):** O sistema DEVE persistir resumos diários
  identificados de forma única pela combinação `(data civil local YYYY-MM-DD, aplicativo)`,
  contendo total de minutos utilizados (`>= 0`) e total de tentativas bloqueadas (`>= 0`), permitindo
  atualização idempotente sem duplicidades.
- **FR-006 (Desativação Não-Destrutiva vs. Exclusão Definitiva em Cascata):** Desativar o
  monitoramento de um aplicativo DEVE apenas alterar seu estado para inativo preservando todas as
  suas regras e histórico; excluir definitivamente um aplicativo gerenciado DEVE remover
  automaticamente em cascata todos os seus intervalos de bloqueio, eventos de bloqueio e resumos
  diários associados, garantindo zero registros órfãos.
- **FR-007 (Filtragem de Regras Ativas para Proteção):** Ao fornecer os aplicativos gerenciados e
  seus intervalos para o cache em memória do motor de proteção, o sistema DEVE incluir apenas
  aplicativos ativos e filtrar apenas intervalos habilitados.
- **FR-008 (Janelas Diárias Semi-Abertas):** Todas as consultas de eventos por período diário DEVEM
  utilizar o intervalo semi-aberto `[início do dia local, início do dia local seguinte)` para evitar
  contagem dupla ou perda de eventos exatamente à meia-noite.
- **FR-009 (Consultas Agrupadas e Históricas Eficientes):** O sistema DEVE suportar contagem global
  de bloqueios no período, contagem individual por aplicativo, contagem agrupada por aplicativo em
  consulta única (evitando consultas repetidas por item no Dashboard), listagem de aplicativos com
  eventos no período e observação de resumos diários por intervalo de datas (global e por
  aplicativo).
- **FR-010 (Consolidação Diária Abrangente e Retenção de 90 Dias):** A rotina de consolidação
  diária DEVE consolidar o dia civil local anterior para a união de todos os aplicativos ativos e
  aplicativos que registraram eventos naquele dia; após confirmar com sucesso a gravação dos resumos
  consolidados, DEVE permitir/executar a remoção de eventos brutos com mais de 90 dias, preservando
  todos os resumos consolidados.
- **FR-011 (Invariantes de Validação Pré-Persistência):** Antes de gravar qualquer registro, o
  sistema DEVE validar: identificador de aplicativo não vazio e diferente do próprio Nodist; limite
  diário nulo ou em `1..1440`; minutos de início e término em `0..1439` com início diferente de
  término; máscara de dias da semana em `1..127`; data consolidada válida no formato `YYYY-MM-DD`;
  e contadores de uso e tentativas `>= 0`.
- **FR-012 (Versionamento de Esquema e Proteção contra Perda de Dados):** O modelo de dados DEVE
  manter exportação versionada do seu esquema desde a versão `1` para viabilizar evoluções futuras
  (Fase 2) com migrações verificáveis e NÃO DEVE aplicar destruição automática de dados em caso de
  atualização de versão em produção.

### Key Entities *(include if feature involves data)*

- **Aplicativo Gerenciado:** Registro raiz de cada aplicativo acompanhado pelo Nodist. Atributos:
  identificador do aplicativo (único), nome legível, limite diário opcional em minutos, estado
  ativo/inativo e instante de criação.
- **Intervalo de Bloqueio:** Regra recorrente vinculada 1:N a um Aplicativo Gerenciado (com remoção
  em cascata). Atributos: identificador, aplicativo dono, minuto inicial (`0..1439`), minuto final
  (`0..1439`), máscara de dias da semana (`1..127`) e estado habilitado/pausado.
- **Evento de Bloqueio:** Registro granular de cada interceptação vinculada 1:N a um Aplicativo
  Gerenciado (com remoção em cascata). Atributos: identificador, aplicativo alvo, instante do
  bloqueio (epoch ms UTC) e motivo textual explícito (`DAILY_LIMIT` ou `SCHEDULE`).
- **Resumo Diário Consolidado:** Snapshot diário vinculado a um Aplicativo Gerenciado (com remoção
  em cascata) e chave única composta por `(data YYYY-MM-DD, aplicativo)`. Atributos: data local,
  aplicativo, total de minutos usados (`>= 0`) e total de tentativas bloqueadas (`>= 0`).
- **Contagem Agrupada por Aplicativo:** Projeção leve de leitura contendo `(aplicativo, quantidade
  de bloqueios)` para consultas consolidadas sem múltiplas leituras por item.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001 (Integridade Referencial 100%):** 100% das exclusões definitivas de aplicativos
  gerenciados removem automaticamente todos os intervalos, eventos e resumos vinculados (0
  registros órfãos), enquanto 100% das desativações preservam integralmente regras e histórico.
- **SC-002 (Exatidão de Fronteira Diária):** 100% dos testes de contagem por janela semi-aberta
  `[início, fim)` incluem eventos exatamente no início do dia (`00:00:00.000`) e excluem eventos
  exatamente no início do dia seguinte, com 0 erros de arredondamento ou duplicação.
- **SC-003 (Idempotência Histórica e Retenção):** 100% das reexecuções de consolidação diária
  produzem exatamente 1 resumo por `(data, aplicativo)` sem duplicatas, e a limpeza pós-consolidação
  remove 100% dos eventos brutos com mais de 90 dias preservando 100% dos eventos recentes e 100%
  dos resumos consolidados.
- **SC-004 (Eficiência de Leitura do Dashboard):** A obtenção de contagens de bloqueios por
  aplicativo no Dashboard executa em 1 única consulta agrupada independentemente do número de
  aplicativos monitorados (eliminando crescimento linear de consultas por item).
- **SC-005 (Prontidão para Evolução Sem Perda de Dados):** O esquema versionado da versão `1` está
  registrado e verificável no repositório, e 100% das convenções de máscara de dias da semana
  (`Seg–Sex = 62`, `Fim de semana = 65`, `Todos os dias = 127`) e motivos de bloqueio passam em
  testes automatizados com consistência total frente ao motor de regras.

## Assumptions

- **Continuidade com `002-core-blocking-architecture`:** A fundação `com.nodist` já existe em
  funcionamento; esta especificação formaliza o alinhamento exato da camada de persistência
  (`SPEC 03`), incluindo exportação do esquema versionado `v1`, política unificada de cascata nas
  três tabelas filhas, projeção agrupada por aplicativo, consultas históricas por intervalo de datas
  e limpeza de retenção de 90 dias após consolidação.
- **Impacto em banco local de desenvolvimento:** Como o alinhamento ajusta nomes de tabela/colunas
  (ex.: `managed_apps`, `is_active`, `created_at`, `timestamp`, `date`, `blocked_attempts`) na
  versão `1` antes de qualquer publicação em loja, a reinstalação limpa em dispositivo de teste cria
  a base `v1` definitiva já com esquema versionado para todas as migrações futuras da Fase 2.
- **Fronteira de Escopo:** Nenhuma funcionalidade da Fase 2 (Limite de Sessão/Cooldown, Modo
  Estrito, Horários de Pico ou Streak) é implementada agora; o esquema apenas mantém compatibilidade
  estrutural para evolução futura.
- **Governança:** Detalhes de implementação em banco local nativo e geração de código permanecem
  regidos por
  [constitution.md](file:///Users/diegoc/AndroidStudioProjects/nodist/.specify/memory/constitution.md)
  (v1.0.0) e detalhados na fase de planejamento técnico (`/speckit-plan`).
