# Feature Specification: Arquitetura do Núcleo de Monitoramento, Avaliação e Resiliência do Nodist

**Feature Branch**: `002-core-blocking-architecture`

**Created**: 2026-12-31

**Status**: Aprovada para Planejamento Técnico

**Input**: User description: "SPEC 02 — Arquitetura e Stack Técnica do Nodist (No Distraction): motor de bloqueio orientado a eventos sem polling (< 300ms), consulta rápida em memória, avaliação determinística e isolada de regras (limites diários e intervalos diurnos/noturnos), tela de bloqueio com saída segura para início e debounce de 5s, medição precisa de uso diário, consolidação diária respeitando economia de bateria, privacidade 100% offline sem leitura de conteúdo de tela e resiliência operacional."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Interceptação Instantânea Orientada a Eventos com Baixo Impacto (Priority: P1)

Como usuário do Nodist, quero que o bloqueio de aplicativos proibidos aconteça quase
instantaneamente ao tentar abri-los, sem verificações periódicas constantes em segundo plano e sem
atrasar a abertura dos meus demais aplicativos não monitorados, para proteger meu foco sem drenar a
bateria nem deixar o celular lento.

**Why this priority**: A velocidade de resposta (< 300 ms), o custo imediato na troca de aplicativos
não monitorados e a ausência de verificações contínuas definem a proposta central de leveza e
eficácia do produto.

**Independent Test**: Pode ser testado independentemente abrindo aplicativos não monitorados
(verificando ausência de atraso perceptível), abrindo aplicativos monitorados bloqueados (medindo
latência de bloqueio e redirecionamento seguro para a tela inicial) e confirmando que múltiplos
eventos da mesma abertura registram apenas 1 tentativa bloqueada.

**Acceptance Scenarios**:

1. **Given** que o usuário alterna entre aplicativos que não estão na lista de monitorados (ou abre
   o próprio Nodist), **When** ocorre a troca de janela, **Then** o sistema descarta imediatamente o
   evento em memória sem consultar medições de uso ou armazenamento persistente.
2. **Given** que um aplicativo monitorado violou um limite diário ou está em horário bloqueado,
   **When** o usuário tenta abri-lo, **Then** a tela de bloqueio é apresentada em menos de 300 ms
   fora do histórico de aplicativos recentes, exibindo o nome do aplicativo e o motivo objetivo do
   bloqueio.
3. **Given** que a tela de bloqueio está visível, **When** o usuário toca em **"Voltar para o
   início"** ou aciona o botão/gesto de voltar do aparelho, **Then** o usuário é levado diretamente
   à tela inicial do dispositivo e a tela de bloqueio é encerrada sem retornar ao aplicativo
   bloqueado.
4. **Given** que a abertura de um aplicativo bloqueado gera múltiplos eventos consecutivos de troca
   de janela em menos de 5 segundos, **When** o sistema registra a tentativa bloqueada, **Then**
   exatamente 1 evento é contabilizado para aquele aplicativo nessa janela, mantendo janelas
   independentes para aplicativos distintos.

---

### User Story 2 - Avaliação Determinística e Isolada de Regras de Bloqueio (Priority: P1)

Como responsável pela confiabilidade do produto, quero que toda decisão de permitir ou bloquear um
aplicativo seja puramente determinística e verificável de forma isolada, cobrindo limites diários,
intervalos diurnos, intervalos noturnos que cruzam a meia-noite e prioridade de motivos, para
garantir zero bloqueios indevidos ou falhas silenciosas.

**Why this priority**: Erros no cálculo de horário noturno, dias da semana ou limites diários
destroem a confiança do usuário no aplicativo.

**Independent Test**: Pode ser testado independentemente executando a suíte automatizada de
cenários sobre o avaliador de regras com datas, horários, dias da semana e tempos de uso
simulados, validando todas as decisões antes de qualquer integração visual.

**Acceptance Scenarios**:

1. **Given** um aplicativo sem regras ativas ou com tempo usado inferior ao limite diário e fora de
   qualquer intervalo ativo, **When** a avaliação é executada, **Then** o acesso é classificado como
   `Permitido`.
2. **Given** um aplicativo com limite diário configurado cujo tempo usado hoje é igual ou superior
   ao limite, **When** a avaliação é executada, **Then** o acesso é classificado como `Bloqueado`
   com motivo de **Limite Diário**, informando o limite atingido.
3. **Given** um aplicativo com intervalo diurno ativo (ex.: `08:00`–`18:00`), **When** avaliado
   dentro do intervalo em um dia marcado, **Then** resulta em `Bloqueado` com horário previsto de
   liberação; **When** avaliado no minuto exato de término (`18:00`) ou em um dia desmarcado,
   **Then** resulta em `Permitido`.
4. **Given** um aplicativo com intervalo noturno que cruza a meia-noite (ex.: `22:00`–`07:00`
   configurado para um dia específico), **When** avaliado às `23:30` do dia configurado ou às
   `02:00` da madrugada do dia seguinte, **Then** resulta em `Bloqueado`; **When** avaliado às
   `07:00` do dia seguinte, **Then** resulta em `Permitido`.
5. **Given** um aplicativo que violou simultaneamente o limite diário e um intervalo de horário
   ativo, **When** a avaliação é executada, **Then** o sistema retorna `Bloqueado` priorizando o
   motivo de **Limite Diário**.

---

### User Story 3 - Privacidade Offline Absoluta e Escopo Mínimo de Permissões (Priority: P1)

Como usuário preocupado com privacidade, quero ter a garantia de que o Nodist nunca envia dados
para fora do dispositivo, nunca lê o conteúdo textual ou visual das minhas telas (como mensagens ou
senhas) e solicita apenas as permissões mínimas indispensáveis para bloquear aplicativos.

**Why this priority**: Privacidade absoluta e transparência são princípios inegociáveis da marca e
requisitos centrais para que o usuário confie permissões sensíveis ao aplicativo.

**Independent Test**: Pode ser testado independentemente auditando as declarações de permissão do
aplicativo, verificando ausência de capacidade de acesso à internet, ausência de inspeção de
conteúdo de tela e listagem restrita a aplicativos inicializáveis pelo usuário.

**Acceptance Scenarios**:

1. **Given** o pacote instalável do Nodist, **When** suas permissões declaradas são inspecionadas,
   **Then** o aplicativo declara apenas as permissões essenciais de detecção de troca de janela,
   leitura de tempo de uso, exibição sobre outros aplicativos e descoberta de aplicativos
   inicializáveis, sem qualquer permissão de rede/internet ou coleta de telemetria.
2. **Given** que a detecção de troca de aplicativos está ativa, **When** o usuário navega em
   qualquer aplicativo (incluindo bancos ou mensageiros), **Then** o Nodist acessa exclusivamente o
   identificador do aplicativo em primeiro plano e jamais inspeciona textos, campos de senha ou
   conteúdo exibido na tela.

---

### User Story 4 - Medição Precisa do Uso Diário e Consolidação Automática à Meia-Noite (Priority: P2)

Como usuário, quero que o tempo de uso exibido e avaliado pelo Nodist reflita fielmente os minutos
consumidos desde a meia-noite local (`00:00:00`) e que o resumo do dia anterior seja salvo
automaticamente na virada do dia sem acordar desnecessariamente o celular durante o sono.

**Why this priority**: Medições imprecisas geram desconfiança no limite diário, e rotinas mal
agendadas consomem bateria durante a madrugada.

**Independent Test**: Pode ser testado independentemente verificando a apuração de tempo diário a
partir de `00:00:00` local, acionando a consolidação diária repetidas vezes para uma mesma data e
confirmando persistência exata sem duplicidades.

**Acceptance Scenarios**:

1. **Given** que o usuário utilizou um aplicativo monitorado em diferentes sessões ao longo do dia
   atual, **When** o Nodist consulta o uso diário para bloqueio ou exibição no Dashboard, **Then**
   soma exclusivamente o tempo efetivamente em primeiro plano desde `00:00:00` local até o momento
   atual, sem distorções de janelas agregadas de dias anteriores.
2. **Given** que o dia civil local encerrou, **When** a rotina periódica de consolidação executa a
   partir de `00:05` local respeitando a economia de bateria do dispositivo, **Then** salva o resumo
   do dia anterior (minutos usados e total de bloqueios por aplicativo) sem criar registros
   duplicados e sem agendamentos redundantes.

---

### User Story 5 - Resiliência Operacional e Reatividade Contínua (Priority: P2)

Como usuário no dia a dia, quero que o Nodist continue protegendo meus aplicativos após reiniciar o
celular, não trave caso eu desinstale um aplicativo monitorado e me avise imediatamente ao abrir o
app se alguma permissão tiver sido revogada, mantendo todas as telas sempre responsivas.

**Why this priority**: Aplicativos de controle de foco perdem utilidade prática se falharem após
reinicializações, desinstalações ou alterações de configuração do sistema.

**Independent Test**: Pode ser testado independentemente em dispositivo físico executando
reinicialização do aparelho, desinstalação de um aplicativo monitorado e revogação manual de
permissões nas configurações do sistema.

**Acceptance Scenarios**:

1. **Given** que o usuário reinicia o smartphone com as permissões do Nodist ativas, **When** tenta
   abrir um aplicativo bloqueado após a reinicialização sem antes reabrir o Nodist, **Then** a
   interceptação e a consolidação periódica permanecem ativas normalmente.
2. **Given** que um aplicativo anteriormente monitorado é desinstalado pelo usuário, **When** o
   usuário abre o Dashboard ou o motor verifica os dados de uso, **Then** o sistema trata a ausência
   do aplicativo graciosamente sem encerrar inesperadamente.
3. **Given** que qualquer uma das três permissões obrigatórias foi revogada nas configurações do
   dispositivo, **When** o usuário retorna ao Nodist, **Then** o status real das permissões é
   revalidado automaticamente no retorno ao primeiro plano e sinalizado no Dashboard.
4. **Given** que o usuário altera regras de limite diário ou intervalos de horário, **When** a
   alteração é salva, **Then** o cache de decisão em memória é atualizado automaticamente sem
   travar a interface do usuário.

---

### Edge Cases

- **Abertura do próprio Nodist ou da tela de bloqueio já visível:** O mecanismo de interceptação
  DEVE ignorar imediatamente eventos gerados pelo próprio aplicativo e pela própria tela de
  bloqueio, evitando loops infinitos de redirecionamento.
- **Pacote nulo ou sem identificador válido na troca de janela:** Eventos sem identificador de
  aplicativo DEVEM ser descartados de forma segura sem erro.
- **Aplicativo monitorado apenas com regra de horário (sem limite diário):** Durante a
  interceptação, o sistema NÃO DEVE realizar consulta desnecessária de tempo de uso diário quando
  não houver limite diário configurado para aquele aplicativo.
- **Sessão de uso atravessando a meia-noite:** Tempo utilizado antes de `00:00:00` NÃO DEVE
  contaminar o limite diário do novo dia civil local; apenas o trecho posterior à meia-noite conta
  para o novo dia.
- **Múltiplos intervalos ativos sobrepostos no mesmo horário:** O motor de decisão DEVE reportar
  coerentemente o horário de liberação aplicável ao bloqueio vigente.
- **Dispositivo em modo de economia intensa de bateria (sono profundo):** A consolidação diária
  DEVE tolerar atrasos impostos pelo sistema operacional sem exigir despertares forçados e manter
  unicidade ao executar posteriormente.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001 (Monitoramento Passivo Orientado a Eventos):** O sistema DEVE detectar aberturas de
  aplicativos exclusivamente por eventos de mudança de janela fornecidos pelo sistema operacional,
  sendo estritamente proibido o uso de verificações periódicas contínuas em segundo plano.
- **FR-002 (Descarte Rápido em Memória):** O sistema DEVE manter em memória um espelho atualizado
  automaticamente dos aplicativos monitorados ativos e suas regras, descartando em tempo constante
  eventos de pacotes nulos, do próprio Nodist, da tela de bloqueio e de aplicativos não monitorados.
- **FR-003 (Consulta Condicional de Uso Diário):** Durante a interceptação de um aplicativo
  monitorado, o sistema DEVE consultar o tempo de uso diário somente quando houver um limite diário
  configurado para aquele aplicativo.
- **FR-004 (Precisão da Medição de Uso Diário):** O cálculo de tempo utilizado no dia DEVE
  considerar exclusivamente sessões em primeiro plano no intervalo de `00:00:00` local até o
  instante atual, convertidas com segurança para minutos inteiros.
- **FR-005 (Avaliação Isolada e Determinística):** O motor de decisão de bloqueio DEVE operar de
  forma pura e determinística a partir do limite diário, tempo usado hoje, lista de intervalos,
  minuto atual do dia (`0..1439`), dia da semana atual e dia da semana anterior, permitindo testes
  automatizados completos sem dependência do ambiente gráfico ou do dispositivo.
- **FR-006 (Lógica de Intervalos Diurnos e Noturnos):** O motor DEVE bloquear em intervalos normais
  (`início < término`) quando o dia atual estiver selecionado e o minuto atual estiver em
  `[início, término)`, e em intervalos que cruzam meia-noite (`início > término`) quando o dia
  atual estiver selecionado com `minuto >= início` OU o dia anterior estiver selecionado com
  `minuto < término`.
- **FR-007 (Combinação e Prioridade de Regras):** O motor DEVE aplicar lógica `OU` entre limite
  diário e intervalos de horário, retornando motivo de **Limite Diário** sempre que ambas as regras
  forem violadas simultaneamente.
- **FR-008 (Apresentação Imediata e Saída Segura do Bloqueio):** Ao detectar violação, o sistema
  DEVE exibir imediatamente a tela de bloqueio fora da lista de apps recentes com nome do
  aplicativo e motivo objetivo, redirecionando tanto o botão principal **"Voltar para o início"**
  quanto o botão/gesto Voltar para a tela inicial do aparelho e encerrando a tela de bloqueio.
- **FR-009 (Estabilização contra Duplicidade de Eventos):** O registro de tentativas bloqueadas
  DEVE aplicar uma janela padrão de 5 segundos por aplicativo para ignorar disparos consecutivos de
  uma mesma abertura, mantendo contagem independente entre aplicativos diferentes.
- **FR-010 (Consolidação Diária Respeitando Economia de Bateria):** O sistema DEVE agendar de forma
  única (sem duplicar agendamentos) uma rotina diária alinhada à virada do dia (`00:05` local),
  respeitando o modo de economia de bateria do dispositivo, para consolidar tempo total usado e
  contagem de bloqueios do dia anterior sem duplicidade.
- **FR-011 (Privacidade sem Rede e sem Leitura de Tela):** O aplicativo NÃO DEVE possuir permissão
  ou capacidade de acesso à internet, telemetria externa ou leitura de conteúdo visual/textual de
  outros aplicativos.
- **FR-012 (Escopo Mínimo de Listagem de Aplicativos):** A descoberta de aplicativos instaláveis
  DEVE restringir-se a aplicativos com ponto de entrada inicializável pelo usuário, evitando
  permissões amplas desnecessárias de inventário global de pacotes.
- **FR-013 (Separação de Responsabilidades e Fluidez):** Operações de persistência local e leitura
  de estatísticas de uso NÃO DEVEM bloquear a interface do usuário; cada tela DEVE reagir a um
  estado consolidado único atualizado automaticamente com dados locais e revalidação de permissões
  no retorno ao primeiro plano.
- **FR-014 (Resiliência a Reboot, Desinstalação e Revogação):** O sistema DEVE manter proteção e
  agendamento diário ativos após reinicialização do aparelho, tolerar aplicativos monitorados
  desinstalados sem travamento e revalidar as três permissões críticas em todo retorno ao Dashboard.
- **FR-015 (Cobertura Obrigatória de Testes do Motor):** Antes da validação final da interface, o
  motor de regras e o controle de estabilização de tentativas DEVEM possuir cobertura de testes
  automatizados validando casos liberados, limites diários, intervalos diurnos, intervalos
  noturnos, prioridade de motivos e janelas de estabilização por pacote.

### Key Entities *(include if feature involves data)*

- **Aplicativo Gerenciado (`ManagedApp`):** Aplicativo selecionado para proteção, contendo
  identificador do pacote, nome de exibição, estado de monitoramento, limite diário opcional em
  minutos e coleção de intervalos associados.
- **Intervalo de Bloqueio (`BlockSchedule`):** Regra recorrente vinculada a um aplicativo
  gerenciado, composta por minuto de início (`0..1439`), minuto de término (`0..1439`), máscara de
  dias da semana e indicador de ativação.
- **Decisão de Bloqueio (`BlockDecision`):** Resultado determinístico da avaliação de regras —
  `Permitido` ou `Bloqueado` (com motivo prioritário, limite diário aplicável ou minuto previsto de
  liberação).
- **Evento de Bloqueio:** Registro unitário e estabilizado de uma tentativa interceptada, com
  aplicativo, data/hora e motivo.
- **Resumo Diário Consolidado:** Registro diário único por data civil local e aplicativo contendo
  minutos totais utilizados e quantidade de eventos de bloqueio consolidados na virada do dia.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001 (Latência de Interceptação):** Em 95% ou mais das tentativas de abertura de um aplicativo
  bloqueado em dispositivo físico, a tela de bloqueio aparece em menos de 300 ms após a mudança de
  janela.
- **SC-002 (Impacto Zero em Apps Não Monitorados):** A abertura e troca entre aplicativos não
  monitorados não apresenta atraso perceptível ao usuário e executa zero leituras de histórico de
  uso ou banco local durante a troca de janela.
- **SC-003 (Precisão 100% do Motor de Regras):** 100% dos cenários automatizados de decisão — sem
  regras, limite diário, intervalos diurnos, intervalos noturnos cruzando meia-noite (`23:30`,
  `02:00`, `07:00`), prioridade de limite diário e estabilização de 5 segundos por pacote — passam
  sem falhas.
- **SC-004 (Garantia de Privacidade Verificável):** 100% das auditorias de permissões e execução
  confirmam zero acesso à rede/internet, zero telemetria e zero leitura de conteúdo de tela de
  outros aplicativos.
- **SC-005 (Integridade da Consolidação Diária):** 100% das execuções da rotina diária gravam
  exatamente 1 resumo consolidado por aplicativo por data civil local, mesmo após reinicializações
  ou reexecuções.
- **SC-006 (Resiliência Comprovada em Dispositivo Físico):** 100% dos testes manuais em dispositivo
  físico passam nos cenários de bloqueio real (ex.: Instagram e TikTok), retorno seguro à tela
  inicial pelo gesto Voltar, reinicialização do aparelho, desinstalação de app monitorado e
  detecção imediata de permissão revogada ao reabrir o Dashboard.

## Assumptions

- **Continuidade com `001-nodist-mvp`:** Esta especificação formaliza os requisitos de
  comportamento arquitetural, desempenho, privacidade, resiliência e estratégia de testes da
  `SPEC 02` do Nodist. Como a entrega funcional do MVP já foi implementada em `001-nodist-mvp`, o
  planejamento técnico (`/speckit-plan`) avaliará exclusivamente eventuais lacunas de comportamento
  e decisões de alinhamento estrutural/nomenclatura (como convenções de pacotes, nomes de
  componentes ou nomes de tabelas) sobre o código existente.
- **Fronteira de Escopo:** Nenhuma funcionalidade da Fase 2 (Limite de Sessão com Cooldown, Modo
  Estrito, Pausa Consciente, Métricas Avançadas ou Exportação Manual) faz parte desta
  especificação.
- **Governança:** Detalhes concretos de stack nativa, camadas de código e restrições de
  dependências permanecem regidos por
  [constitution.md](file:///Users/diegoc/AndroidStudioProjects/nodist/.specify/memory/constitution.md)
  (v1.0.0) e detalhados na fase de planejamento técnico (`/speckit-plan`).
