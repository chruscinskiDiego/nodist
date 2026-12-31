# Feature Specification: Roteiro de Entrega Incremental, Auditoria e Aceite Final do MVP do Nodist

**Feature Branch**: `006-mvp-delivery-acceptance`

**Created**: 2026-12-31

**Status**: Aprovada para Planejamento Técnico

**Input**: User description: "SPEC 06 — Plano de Tarefas e Roteiro de Implementação (MVP) do Nodist: governança de entrega em 7 fases dependentes com portão verde entre fases, bloqueio estrito de escopo da Fase 2, checkpoint visual pré-polimento, rastreabilidade completa dos requisitos funcionais (RF-01 a RF-07) e não funcionais (RNF-01 a RNF-05), auditoria técnica de privacidade, zero polling e leveza, bateria de validação em dispositivo físico e critério Go/No-Go com marcação de versão estável v1.0.0-mvp."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Entrega Incremental Ordenada e Governança de Escopo do MVP (Priority: P1)

Como mantenedor e responsável pelo produto Nodist, quero conduzir a consolidação do MVP em sete
etapas sequenciais com dependências claras — só avançando quando a etapa anterior estiver compilando
e aprovada em testes, mantendo histórico versionado limpo, validando a paleta visual antes do
polimento final e bloqueando qualquer vazamento de funcionalidades pós-MVP.

**Why this priority**: Garante previsibilidade de entrega, impede regressões entre camadas e protege
o cronograma do MVP contra aumento descontrolado de escopo.

**Independent Test**: Pode ser testado independentemente auditando a conclusão ordenada das etapas
(Setup Base, Domínio Puro, Persistência Local, Integrações de Sistema, Serviços em Segundo Plano,
Interface Visual das 5 Telas e Aceite Físico), confirmando o bloqueio estrito de itens da Fase 2 e
o versionamento das especificações e do esquema inicial de armazenamento.

**Acceptance Scenarios**:

1. **Given** o roteiro oficial de sete etapas do MVP (Setup Base -> Domínio Puro -> Persistência
   Local -> Integrações de Sistema -> Serviços e Proteção -> Interface Visual -> Validação Física),
   **When** uma etapa termina, **Then** o avanço para a etapa seguinte só ocorre após build verde e
   100% dos testes correspondentes aprovados, acompanhados de registros de versão pequenos e
   descritivos.
2. **Given** o início do polimento da etapa de Interface Visual, **When** a paleta de cores da marca
   é revisada frente ao protótipo visual aprovado, **Then** eventuais ajustes de tonalidade ficam
   isolados na definição central do tema sem impactar os fluxos ou regras já construídos.
3. **Given** qualquer revisão do escopo implementado no MVP, **When** comparado contra o portão de
   escopo da Constituição, **Then** nenhuma funcionalidade da Fase 2 (Limite de Sessão/Cooldown,
   Modo Estrito, Pausa Consciente, Streak, Tempo Recuperado, Horários de Pico ou backup manual) está
   presente antes da aprovação final do MVP.

---

### User Story 2 - Rastreabilidade Integral e Auditoria de Privacidade, Zero Polling e Leveza (Priority: P1)

Como responsável por qualidade e privacidade do Nodist, quero verificar a rastreabilidade completa
de todos os requisitos funcionais (`RF-01` a `RF-07`) e não funcionais (`RNF-01` a `RNF-05`) e
executar uma auditoria objetiva garantindo ausência de rede, ausência de polling contínuo, backup em
nuvem desabilitado, pacote enxuto e versionamento do esquema inicial de dados.

**Why this priority**: Assegura que o produto entregue honre todos os princípios inegociáveis da
Constituição antes de chegar ao usuário final.

**Independent Test**: Pode ser testado independentemente executando a auditoria completa de
rastreabilidade (12 requisitos cobertos), inspeção de permissões finais do pacote compilado, varredura
contra loops contínuos em segundo plano, medição do tamanho do pacote e conferência da presença do
esquema inicial versionado no repositório.

**Acceptance Scenarios**:

1. **Given** a matriz oficial de rastreabilidade cobrindo `RF-01` a `RF-07` e `RNF-01` a `RNF-05`,
   **When** cada requisito é auditado contra o produto construído, **Then** 100% dos requisitos
   possuem entregas correspondentes implementadas e verificáveis, sem lacunas.
2. **Given** o pacote compilado do aplicativo, **When** a auditoria de privacidade e permissões é
   executada, **Then** confirma ausência total de permissão de internet/rede, ausência de permissão
   ampla irrestrita de consulta a todos os pacotes, backup automático em nuvem desabilitado e
   leitura de conteúdo de tela desativada.
3. **Given** o código-fonte completo do aplicativo, **When** a auditoria de leveza e zero polling é
   executada, **Then** confirma 0 loops contínuos de verificação em segundo plano, ausência de
   dependências proibidas de rede/telemetria/animações pesadas, tamanho de pacote enxuto e presença
   do arquivo versionado do esquema inicial de dados fora das regras de exclusão do repositório.

---

### User Story 3 - Bateria de Aceite em Dispositivo Físico e Portão Go/No-Go do MVP (Priority: P1)

Como usuário e avaliador final do MVP, quero validar o comportamento real do Nodist em um
smartphone físico sobre aplicativos distrativos reais — incluindo reinicialização do aparelho,
revogação de permissões, aplicativo desinstalado e condições reais de leitura — para aprovar o
critério Go/No-Go e marcar o marco estável `v1.0.0-mvp`.

**Why this priority**: Comportamentos críticos de bloqueio em segundo plano, sobreposição, gesto
voltar, modo economia de energia e pós-reinicialização só são comprovados com segurança em hardware
real.

**Independent Test**: Pode ser testado independentemente percorrendo os 11 itens da bateria de
aceite em um dispositivo físico, rodando toda a suíte automatizada (unitária e instrumentada) e
validando todos os critérios do checklist Go/No-Go antes da marcação da versão `v1.0.0-mvp`.

**Acceptance Scenarios**:

1. **Given** o Nodist recém-instalado em um dispositivo físico, **When** o avaliador percorre o
   Onboarding concedendo as três permissões obrigatórias (inclusive liberando configurações
   restritas quando exigido pelo aparelho), **Then** cada status atualiza automaticamente ao
   retornar ao aplicativo e as configurações do sistema confirmam que nenhuma leitura de conteúdo de
   tela é solicitada.
2. **Given** um aplicativo distrativo real (como Instagram ou TikTok) monitorado no aparelho,
   **When** o avaliador testa bloqueio por intervalo de horário (inclusive cruzando meia-noite) e por
   limite diário (inclusive violação simultânea de ambos), **Then** a interceptação ocorre em menos
   de `300 ms`, `Limite Diário` tem prioridade quando ambos violam, o botão `"Voltar para o início"`
   e o gesto Voltar levam ao Home sem expor o Dashboard, e toques rápidos em menos de 5 segundos não
   duplicam registros nem geram bloqueio fantasma ao sair rapidamente.
3. **Given** proteção ativa configurada no dispositivo físico, **When** o avaliador revoga uma
   permissão manualmente, desinstala um app monitorado, reinicia o aparelho, valida a consolidação
   diária e inspeciona a interface em brilho baixo, fonte ampliada e margens seguras, **Then** o
   banner de permissão aparece ao retornar ao Dashboard, o app desinstalado não causa falhas, o
   bloqueio continua funcionando após reiniciar o celular sem reabrir o Nodist, a consolidação é
   idempotente com limpeza apenas pós-gravação e todas as 5 telas permanecem legíveis sem cortes.
4. **Given** todos os testes automatizados (unitários e instrumentados) verdes, auditoria técnica
   aprovada e os 11 cenários físicos aprovados, **When** o critério Go/No-Go é avaliado, **Then** o
   MVP é declarado pronto e marcado com a tag de marco estável `v1.0.0-mvp` antes de iniciar
   qualquer especificação da Fase 2.

---

### Edge Cases

- **Pendência de dispositivo físico conectado durante execução automatizada:** As etapas de testes
  unitários, compilação de testes instrumentados, auditoria estática de manifesto/código e tamanho
  do pacote DEVEM ser concluídas de forma determinística mesmo sem aparelho plugado, sinalizando de
  forma explícita que o portão Go/No-Go final depende da execução em dispositivo físico.
- **Discrepância entre especificações anteriores (`001`–`005`) e estado real do repositório:** Qualquer
  diferença residual encontrada durante a convergência da Fase 0 à Fase 6 (como arquivos ausentes,
  configurações de versão, regras ignoradas pelo controle de versão ou testes não executados) DEVE
  ser corrigida e revalidada antes do aceite Go/No-Go.
- **Falha em qualquer item da bateria física ou suíte automatizada:** O portão Go/No-Go permanece em
  estado `No-Go` (bloqueando criação da tag `v1.0.0-mvp` e abertura da Fase 2) até correção e
  reexecução com 100% de aprovação.
- **Tentativa de introduzir funcionalidade da Fase 2 durante ajustes finais do MVP:** Bloqueada pelo
  portão de escopo até que o marco `v1.0.0-mvp` seja fechado e aprovado.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001 (Governança de Execução em 7 Fases Dependentes):** A entrega do MVP DEVE seguir e validar
  a sequência completa de sete fases (Fase 0: Setup Base; Fase 1: Domínio Puro; Fase 2: Persistência
  Local; Fase 3: Integrações de Sistema e Repositórios; Fase 4: Serviços, Inicialização e Contrato
  de Bloqueio; Fase 5: Interface Visual e 5 Telas; Fase 6: Testes de Interface, Auditoria e Aceite
  Físico), exigindo build verde e testes aprovados em cada etapa antes de considerar a seguinte
  concluída.
- **FR-002 (Portão de Escopo Estrito do MVP):** O sistema entregue no marco `v1.0.0-mvp` DEVE conter
  exclusivamente os requisitos da Fase 1 (`RF-01` a `RF-07` e `RNF-01` a `RNF-05`), proibindo a
  inclusão de qualquer funcionalidade da Fase 2 (Limite de Sessão/Cooldown, Modo Estrito, Pausa
  Consciente, Streak, Tempo Recuperado, Horários de Pico ou backup manual).
- **FR-003 (Versionamento de Especificações e Esquema Inicial):** Todas as especificações oficiais
  (Constituição e especificações `01` a `06`) e o artefato versionado do esquema inicial de
  armazenamento de dados DEVEM estar rastreados no controle de versão e protegidos contra exclusão
  por regras de arquivos ignorados.
- **FR-004 (Matriz Completa de Rastreabilidade):** Todos os 7 requisitos funcionais (`RF-01` a
  `RF-07`) e 5 requisitos não funcionais (`RNF-01` a `RNF-05`) DEVEM possuir mapeamento explícito e
  verificado de atendimento entre especificação, entrega implementada e método de validação.
- **FR-005 (Auditoria Técnica de Privacidade, Zero Polling e Leveza):** Antes do aceite final, DEVE
  ser executada uma auditoria verificável confirmando: (a) 0 permissões de rede/internet e 0
  permissões irrestritas de listagem de todos os pacotes no manifesto final mesclado; (b) backup
  automático em nuvem desabilitado; (c) leitura de conteúdo de tela desativada no serviço de
  proteção; (d) 0 loops contínuos de verificação em segundo plano; (e) ausência de dependências
  proibidas de rede, telemetria, injeção pesada ou animações pesadas; e (f) verificação do tamanho
  enxuto do pacote gerado.
- **FR-006 (Checkpoint Visual de Identidade de Marca):** A paleta de cores da interface DEVE passar
  por conferência contra a identidade visual definida no protótipo de design, mantendo os valores
  isolados em um único ponto de configuração para eventual ajuste fino sem impacto estrutural.
- **FR-007 (Suítes Automatizadas Completas):** Todas as suítes automatizadas previstas no MVP —
  testes unitários de domínio, cálculo de uso, debounce, agendamento diário, formatação e estados de
  regras, mais testes instrumentados de persistência, consolidação diária e componentes de interface
  — DEVEM existir, compilar sem erros e passar 100%.
- **FR-008 (Bateria de Aceite em Dispositivo Físico):** Todos os 11 cenários de validação real em
  smartphone físico (permissões e configurações restritas, confirmação de não leitura de tela,
  bloqueio por horário inclusive madrugada `< 300 ms`, bloqueio por limite diário com prioridade,
  retorno ao Home sem puxar o Dashboard, debounce 5s e anti-bloqueio fantasma, alerta de permissão
  revogada, continuidade pós-reinicialização, resiliência a app desinstalado, consolidação diária
  idempotente pós-gravação e leitura em brilho baixo/margens seguras/fonte ampliada) DEVEM ser
  executados e registrados com resultado aprovado.
- **FR-009 (Critério Go/No-Go e Marco de Versão `v1.0.0-mvp`):** A liberação do MVP só DEVE ser
  aprovada quando 100% dos testes unitários e instrumentados passarem, a auditoria técnica estiver
  verde, o esquema inicial estiver versionado, os 11 cenários físicos estiverem aprovados e a tag de
  versão estável (`v1.0.0-mvp`) estiver pronta/criada antes de qualquer iniciativa da Fase 2.

### Key Entities *(include if feature involves data)*

- **Fase de Entrega do MVP:** Unidade sequencial do roteiro (Fases 0 a 6) contendo objetivo, lista
  de entregáveis verificáveis, dependências e critério de saída verde.
- **Registro de Rastreabilidade:** Associação auditável entre cada requisito (`RF-01`–`RF-07`,
  `RNF-01`–`RNF-05`), especificações de origem, entregáveis implementados e evidência de validação.
- **Relatório de Auditoria e Aceite Go/No-Go:** Consolidação final do estado das suítes
  automatizadas, auditoria de privacidade/zero polling/tamanho do pacote, resultados dos 11 cenários
  em dispositivo físico e decisão final de liberação (`Go` ou `No-Go`).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001 (Cobertura Total de Rastreabilidade):** 100% dos 12 requisitos do MVP (`RF-01`–`RF-07` e
  `RNF-01`–`RNF-05`) mapeados e verificados sem nenhuma lacuna aberta.
- **SC-002 (Aprovação Integral de Testes Automatizados):** 100% das suítes de testes unitários e
  100% das suítes de testes instrumentados executam com `0` falhas e `0` erros.
- **SC-003 (Auditoria Limpa de Privacidade e Leveza):** `0` ocorrências de permissão de internet ou
  consulta irrestrita de pacotes no manifesto final, `0` loops de polling contínuo no código-fonte,
  backup em nuvem desabilitado, `0` dependências proibidas e pacote final mantendo porte enxuto.
- **SC-004 (Aprovação Integral em Hardware Real):** 11 de 11 cenários da bateria de validação em
  dispositivo físico aprovados (incluindo interceptação `< 300 ms` e estabilidade após
  reinicialização do aparelho).
- **SC-005 (Fechamento Limpo do Marco `v1.0.0-mvp`):** Repositório versionado com o esquema inicial
  de dados preservado, 0 funcionalidades da Fase 2 vazadas no MVP e tag estável `v1.0.0-mvp` pronta
  para marcar o encerramento formal da Fase 1.

## Assumptions

- **Estado Atual de Convergência (`001`–`005`):** Como as especificações `001` a `005` já foram
  especificadas, planejadas e implementadas na base do projeto, a execução prática de
  `006-mvp-delivery-acceptance` atua como a etapa formal de verificação ponta a ponta das Fases 0 a
  6, fechamento de eventuais lacunas residuais (como controle de versão, auditoria de tamanho de
  pacote, confirmação de zero polling, bateria de testes instrumentados e validação em dispositivo
  físico) e selagem do marco `v1.0.0-mvp`.
- **Dependência de Dispositivo Físico para o Portão Final:** A validação física (11 cenários + suíte
  instrumentada em aparelho real) depende de um smartphone Android (8.0+) conectado pelo usuário via
  Depuração USB ou Wi-Fi; todas as demais auditorias e verificações automatizadas são executadas
  localmente de forma imediata.
- **Governança:** Todo o processo de verificação, commit e marcação de tag segue estritamente
  [constitution.md](file:///Users/diegoc/AndroidStudioProjects/nodist/.specify/memory/constitution.md)
  (v1.0.0).
