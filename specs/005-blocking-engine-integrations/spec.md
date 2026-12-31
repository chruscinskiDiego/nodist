# Feature Specification: Motor de Bloqueio, Domínio Puro e Integrações de Sistema do Nodist

**Feature Branch**: `005-blocking-engine-integrations`

**Created**: 2026-12-31

**Status**: Aprovada para Planejamento Técnico

**Input**: User description: "SPEC 05 — Motor de Bloqueio, Domínio Puro e Integrações de Sistema do Nodist: lógica pura de avaliação e validação de regras (prioridade de limite diário sobre horário, faixas noturnas cruzando meia-noite e sobreposição de horários), cálculo preciso de sessões de uso diário com truncamento de minutos e fechamento ao desligar a tela, detecção de aplicativos instaláveis e permissões com fallback seguro, interceptação orientada a eventos em segundo plano com prevenção de bloqueio fantasma e debounce de 5 segundos imune a mudanças de relógio, consolidação diária automática às 00:05 com retenção pós-consolidação de 90 dias, e garantias estritas de privacidade offline sem leitura de conteúdo de tela nem backup em nuvem."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Avaliação Determinística de Regras e Validação de Integridade (Priority: P1)

Como usuário do Nodist, quero que a decisão de liberar ou bloquear qualquer aplicativo monitorado
siga regras previsíveis, exatas e livres de contradições — priorizando o limite diário quando
combinado com horários, respeitando faixas que atravessam a meia-noite e impedindo o cadastro de
configurações inválidas.

**Why this priority**: É o cérebro do produto; qualquer imprecisão na avaliação de horários, dias da
semana, limites ou validações resulta em bloqueios indevidos ou falhas de proteção.

**Independent Test**: Pode ser testado independentemente executando cenários determinísticos de
avaliação de regras (sem limite/horário, limite no limiar, intervalos diurnos, noturnos cruzando
meia-noite, intervalos sobrepostos, violação simultânea de limite e horário) e cenários de validação
de entradas inválidas sem depender de aparelho físico.

**Acceptance Scenarios**:

1. **Given** que um aplicativo monitorado possui limite diário de `30 min` e nenhum intervalo ativo,
   **When** o uso hoje é `29 min`, **Then** o acesso é permitido (`Allowed`); **When** o uso hoje
   atinge `30 min` ou `45 min`, **Then** o acesso é bloqueado com motivo `Limite Diário` e limite
   informado de `30 min`.
2. **Given** que um aplicativo monitorado possui um intervalo diurno ativo de `08:00` às `18:00` em
   dias selecionados, **When** avaliado às `07:59` ou `18:00`, **Then** o acesso é permitido;
   **When** avaliado às `08:00` ou `17:59` em um dia ativo, **Then** o acesso é bloqueado com
   desbloqueio previsto para `18:00`; **When** avaliado em um dia não selecionado na máscara,
   **Then** o acesso é permitido.
3. **Given** que um aplicativo possui um intervalo noturno cruzando a meia-noite (`22:00` às `07:00`)
   ativo apenas na segunda-feira, **When** avaliado na segunda-feira às `23:30` ou na terça-feira às
   `02:00`, **Then** o acesso é bloqueado com desbloqueio previsto para `07:00`; **When** avaliado
   na terça-feira às `07:00` ou `22:30`, **Then** o acesso é permitido.
4. **Given** que um aplicativo possui dois intervalos sobrepostos ativos ao mesmo tempo (`08:00–12:00`
   e `11:00–18:00`) avaliados às `11:30`, **When** o motor calcula o horário de desbloqueio,
   **Then** informa o término mais distante no ciclo de 24 horas (`18:00`).
5. **Given** que um aplicativo viola simultaneamente o limite diário e um intervalo de horário ativo,
   **When** a decisão de bloqueio é calculada, **Then** o motivo `Limite Diário` tem prioridade
   sobre `Intervalo de Horário`.
6. **Given** uma tentativa de cadastrar auto-bloqueio do próprio Nodist, identificador vazio, limite
   diário fora de `1..1440` minutos, horários fora de `00:00`–`23:59`, início igual ao término ou
   nenhum dia da semana selecionado, **When** a validação executa antes da gravação, **Then** a
   operação é rejeitada com código de erro específico e nenhum dado inválido é salvo.

---

### User Story 2 - Interceptação Reativa Sem Bloqueio Fantasma e Sem Duplicação (Priority: P1)

Como usuário, quero que o Nodist intercepte imediatamente (< 300 ms) qualquer abertura de aplicativo
bloqueado sem gastar bateria com verificações periódicas, sem exibir telas de bloqueio atrasadas se
eu já tiver saído do aplicativo e sem duplicar a contagem de tentativas evitadas em eventos rápidos
consecutivos.

**Why this priority**: Entrega a proteção prática contínua em segundo plano mantendo bateria, RAM e
precisão das métricas sob controle rigoroso.

**Independent Test**: Pode ser testado independentemente verificando o mecanismo de estabilização
(debounce de 5 segundos com relógio monotônico injetável), a leitura em cache de regras ativas sem
acesso ao banco na troca de janela, o cancelamento da interceptação quando o usuário muda de app
antes da conclusão assíncrona e testes reais em dispositivo físico com apps como Instagram/TikTok.

**Acceptance Scenarios**:

1. **Given** que o usuário alterna para um aplicativo não monitorado, para o próprio Nodist ou para
   elementos da interface do sistema (notificações, volume, tela de bloqueio ou painel rápido),
   **When** o evento de mudança de janela chega, **Then** o serviço ignora imediatamente o evento
   sem consultar histórico de uso nem gravar dados.
2. **Given** que o usuário abre um aplicativo monitorado que viola uma regra ativa, **When** o
   evento de troca de janela é processado, **Then** o motor consulta as regras ativas mantidas em
   memória (sincronizadas reativamente com o armazenamento local), consulta o tempo de uso do dia
   apenas se houver limite diário configurado e exibe a tela de bloqueio isolada em menos de 300 ms.
3. **Given** que o usuário abriu rapidamente um aplicativo bloqueado e retornou imediatamente à tela
   inicial ou a outro aplicativo antes da avaliação assíncrona terminar, **When** o resultado da
   avaliação retorna como bloqueado, **Then** o sistema reconhece que o aplicativo alvo não está
   mais em primeiro plano e cancela a abertura da tela de bloqueio (zero bloqueio fantasma).
4. **Given** que múltiplos eventos de abertura do mesmo aplicativo bloqueado chegam dentro de 5
   segundos (`t = 0 ms`, `2000 ms`, `4999 ms`), **When** o registro de tentativas é avaliado,
   **Then** a tela de bloqueio continua sendo exibida em toda tentativa, mas apenas 1 evento de
   tentativa evitada é gravado; após `5000 ms`, uma nova abertura registra novo evento, e aberturas
   de um aplicativo diferente mantêm janelas independentes mesmo dentro dos 5 segundos.
5. **Given** que o usuário altera manualmente o relógio do aparelho enquanto o controle de
   estabilização está ativo, **When** novas tentativas ocorrem, **Then** a janela de 5 segundos não
   é distorcida por depender exclusivamente de tempo monotônico decorrido desde a inicialização do
   sistema.

---

### User Story 3 - Cálculo Preciso de Sessões de Uso, Inventário de Apps e Permissões (Priority: P1)

Como usuário, quero que meu tempo diário de uso seja calculado com exatidão real (mesmo ao navegar
entre várias telas dentro do mesmo aplicativo ou ao desligar a tela do celular), que a lista de
aplicativos instalados seja confiável e que o diagnóstico das três permissões obrigatórias nunca
falhe mesmo em aparelhos de fabricantes diferentes.

**Why this priority**: Limites diários só são confiáveis quando o tempo medido corresponde ao uso
real; erros de pareamento de sessões ou falhas em telas de configuração de fabricantes comprometem
diretamente a confiança do usuário.

**Independent Test**: Pode ser testado independentemente via bateria de cenários de pareamento de
sessões de uso (sessão simples, troca interna de telas, desligamento de tela, sessão ainda aberta no
fim da janela, eventos órfãos, saltos de relógio e fronteira de 59,999s vs 60,000s), listagem de
apps e checagem/redirecionamento de permissões com fallback.

**Acceptance Scenarios**:

1. **Given** que o usuário usa um aplicativo navegando internamente entre duas telas (`Tela A aberta
   -> Tela B aberta -> Tela A pausada -> Tela B pausada`), **When** o cálculo de sessão processa a
   sequência cronológica, **Then** mantém a sessão contínua sem encerrar prematuramente nem duplicar
   o tempo contado.
2. **Given** que o usuário bloqueia/desliga a tela do celular com um aplicativo monitorado aberto,
   **When** ocorre o evento de tela não interativa ou desligamento, **Then** todas as sessões
   abertas são encerradas naquele instante exato para não contabilizar tempo de tela apagada.
3. **Given** que um aplicativo acumulou `59,999` segundos de uso na janela analisada, **When** o
   total é convertido em minutos inteiros, **Then** resulta em `0 min` (truncamento); ao atingir
   `60,000` segundos, resulta em `1 min`, evitando bloqueio prematuro antes de completar cada minuto.
4. **Given** eventos de pausa/parada sem abertura correspondente ou intervalos negativos causados
   por ajuste de relógio, **When** o cálculo processa os eventos, **Then** descarta com segurança
   esses eventos sem gerar tempos negativos nem falhas; sessões ainda abertas no fim da janela são
   fechadas no limite configurado (instante atual para hoje ou meia-noite para ontem).
5. **Given** que a permissão de acesso ao uso foi revogada ou está indisponível, **When** o sistema
   tenta medir o uso diário, **Then** retorna `0` / coleção vazia sem encerrar o aplicativo.
6. **Given** que o usuário abre o redirecionamento para configurações de Acesso ao Uso ou
   Sobreposição em um aparelho que não aceita atalho direto para o pacote específico, **When** o
   sistema abre a configuração, **Then** recorre automaticamente à tela geral daquela permissão sem
   erro.

---

### User Story 4 - Consolidação Diária Automática às 00:05 e Retenção Leve de 90 Dias (Priority: P2)

Como usuário de longo prazo, quero que o Nodist consolide automaticamente o resumo do dia anterior
logo após a meia-noite (às `00:05`), mesmo para aplicativos desativados no meio do dia anterior, e
remova eventos brutos com mais de 90 dias somente após confirmar a consolidação, mantendo o
armazenamento enxuto sem perder o histórico resumido.

**Why this priority**: Preserva métricas históricas confiáveis independentemente da janela curta de
retenção do sistema operacional e mantém o aplicativo leve ao longo de meses e anos de uso.

**Independent Test**: Pode ser testado independentemente validando o cálculo de atraso inicial até o
próximo `00:05` (`23:50` -> `15 min`, `00:02` -> `3 min`, `00:05` -> `24h`), executando a rotina de
consolidação para o dia anterior em cenários com apps ativos, apps desativados com eventos e lista
vazia, e verificando idempotência e ordem segura da limpeza de 90 dias.

**Acceptance Scenarios**:

1. **Given** que o aplicativo inicializa às `23:50`, **When** o agendamento diário calcula o atraso
   inicial para a próxima execução às `00:05`, **Then** agenda para daqui a `15 min`; se inicializa
   às `00:02`, agenda para daqui a `3 min`; se inicializa exatamente às `00:05`, agenda para daqui a
   `24 horas`, preservando um agendamento único já existente sem duplicá-lo.
2. **Given** que ontem houve uso e bloqueios em aplicativos ainda ativos e em um aplicativo
   desativado antes da meia-noite, **When** a rotina diária executa, **Then** consolida o intervalo
   semi-aberto `[início de ontem, início de hoje)` para toda a união desses aplicativos de forma
   idempotente (reexecuções atualizam o mesmo resumo sem duplicatas).
3. **Given** que a gravação dos resumos diários consolidados foi confirmada com sucesso (ou não
   havia aplicativos alvo no dia anterior), **When** a etapa de retenção executa, **Then** remove
   apenas eventos brutos anteriores a 90 dias mantendo 100% dos resumos consolidados; se ocorrer
   erro transitório de armazenamento durante a consolidação, a limpeza não executa e a rotina
   solicita nova tentativa automática.

---

### User Story 5 - Privacidade Absoluta, Sem Leitura de Tela e Inicialização Leve (Priority: P2)

Como usuário preocupado com privacidade e leveza do aparelho, quero a garantia estrutural de que o
Nodist nunca acessa a internet, nunca envia meu histórico para backups em nuvem, nunca lê o conteúdo
exibido na tela dos meus aplicativos e continua funcionando após reiniciar o celular sem exigir
reabertura manual.

**Why this priority**: Sustenta o compromisso central de privacidade absoluta e baixo impacto de
recursos que diferencia o Nodist de bloqueadores pesados ou invasivos.

**Independent Test**: Pode ser testado independentemente inspecionando as declarações de permissões
e configurações de privacidade do pacote gerado (ausência de permissão de rede, backup em nuvem
desabilitado, leitura de conteúdo de janela desativada e ausência de lista fixa de pacotes no
serviço) e reiniciando um dispositivo físico para confirmar continuidade da proteção.

**Acceptance Scenarios**:

1. **Given** o pacote compilado do Nodist, **When** suas permissões e políticas de sistema são
   inspecionadas, **Then** não existe permissão de acesso à internet, o backup automático em nuvem
   está desabilitado e o serviço de detecção de janelas tem a leitura de conteúdo de tela
   explicitamente desativada.
2. **Given** que o usuário reinicia o aparelho após configurar regras e permissões no Nodist,
   **When** tenta abrir um aplicativo bloqueado sem abrir o Nodist antes, **Then** o serviço de
   proteção recarrega o cache de regras locais e intercepta o aplicativo normalmente.
3. **Given** que o usuário monitora qualquer combinação de aplicativos escolhidos dinamicamente,
   **When** adiciona ou remove aplicativos monitorados, **Then** a detecção funciona para qualquer
   aplicativo selecionado sem depender de lista estática pré-configurada.

---

### Edge Cases

- **Uso contínuo sem troca de aplicativo quando o limite estoura ou o horário começa:** No MVP, a
  interceptação estrita ocorre em eventos de troca de janela (garantindo zero polling e zero alarmes
  contínuos); uma eventual evolução futura só pode usar espera única cancelável enquanto o
  aplicativo monitorado estiver em primeiro plano, nunca um loop periódico.
- **Múltiplas entradas de inicialização para o mesmo aplicativo instalado:** O inventário de
  aplicativos deduplica pelo identificador do aplicativo para nunca exibir o mesmo app duas vezes, e
  usa o identificador como fallback caso o nome legível esteja vazio.
- **Ajuste manual do relógio do dispositivo:** Intervalos negativos no cálculo de sessão são
  descartados sem erro, e o debounce de 5 segundos usa relógio monotônico imune a alterações manuais
  de data/hora.
- **Troca rápida de aplicativo bloqueado -> Home -> outro aplicativo:** A revalidação do último
  aplicativo em primeiro plano antes de abrir a tela de bloqueio impede o bloqueio fantasma sobre o
  Home ou sobre o outro aplicativo.
- **Aplicativo monitorado apenas por intervalo de horário (sem limite diário):** O serviço de
  interceptação pula completamente a consulta de eventos de uso do sistema, reduzindo latência e
  consumo de bateria.
- **Intervalo degenerado (`início == término`) ou desabilitado no armazenamento:** Mesmo que um
  registro inesperado exista, o motor de avaliação ignora defensivamente intervalos desabilitados ou
  com início igual ao término.
- **Falta de aplicativos monitorados na consolidação noturna:** Mesmo sem nenhum aplicativo ativo ou
  evento ontem, a rotina diária ainda executa a limpeza de retenção de eventos brutos com mais de 90
  dias com segurança.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001 (Núcleo de Domínio Isolado e Determinístico):** Toda a lógica de máscara semanal
  (`1..127` com Domingo = bit 0 até Sábado = bit 6), avaliação de bloqueio e validação de invariantes
  DEVE ser pura e independente de componentes do sistema operacional, permitindo verificação direta
  e rápida sem dispositivo físico.
- **FR-002 (Prioridade e Semântica de Avaliação de Regras):** O motor de avaliação DEVE decidir em
  ordem estrita: (1) bloquear por `Limite Diário` quando houver limite configurado e
  `uso hoje >= limite`, tendo precedência sobre horários em violação simultânea; (2) bloquear por
  `Intervalo de Horário` considerando apenas intervalos habilitados e válidos (`início != término`),
  tratando faixas diurnas (`[início, término)` no dia atual) e noturnas que cruzam meia-noite
  (`>= início` no dia atual ou `< término` no dia anterior), escolhendo como horário de desbloqueio
  o término mais distante no ciclo de 24 horas quando múltiplos intervalos se sobrepuserem; (3)
  permitir acesso caso nenhuma regra seja violada.
- **FR-003 (Validação Centralizada Pré-Persistência):** Antes de gravar alterações de aplicativos ou
  intervalos, o validador DEVE rejeitar com código de erro explícito: identificador vazio,
  auto-bloqueio do próprio Nodist, limite diário fora de `1..1440` (quando não nulo), minutos fora
  de `0..1439`, início igual ao término e máscara semanal fora de `1..127`.
- **FR-004 (Cálculo Preciso de Sessões de Uso Diário):** O calculador de sessões de uso DEVE parear
  cronologicamente aberturas e pausas/paradas de telas dentro da janela `[início, fim)`, mantendo a
  sessão contínua em trocas internas de tela do mesmo aplicativo, encerrando todas as sessões
  abertas ao desligar a tela ou o aparelho, fechando sessões ainda abertas no limite configurado da
  janela, ignorando pausas órfãs e durações negativas, e convertendo o total para minutos inteiros
  por **truncamento** (`totalMs / 60_000`).
- **FR-005 (Consulta Resiliente de Uso e Otimização para Apps Sem Limite):** A leitura de tempo de
  uso DEVE executar de forma assíncrona sem travar a interface, retornar coleção vazia imediatamente
  se o conjunto de aplicativos for vazio, degradar graciosamente para `0` / vazio sem falha quando a
  permissão de uso estiver ausente ou revogada, e ser completamente evitada durante a interceptação
  quando o aplicativo monitorado não possuir limite diário configurado.
- **FR-006 (Inventário de Aplicativos Instalados e Permissões com Fallback):** O sistema DEVE listar
  aplicativos inicializáveis em ordem alfabética insensível a maiúsculas/minúsculas, deduplicados,
  excluindo o próprio Nodist, verificar se um aplicativo continua instalado sem erro e identificar o
  launcher padrão quando necessário; DEVE também verificar precisamente o estado das três
  permissões obrigatórias (serviço de detecção ativo, acesso ao uso permitido e sobreposição
  permitida) e oferecer redirecionamento seguro para cada configuração com fallback quando o atalho
  específico do pacote não for suportado pelo aparelho.
- **FR-007 (Interceptação Reativa Instantânea e Prevenção de Bloqueio Fantasma):** O serviço de
  proteção em segundo plano DEVE reagir exclusivamente a eventos de mudança de janela (zero
  polling), filtrar imediatamente eventos irrelevantes (próprio Nodist e interface do sistema),
  consultar regras ativas em memória local atualizada reativamente (zero leitura bloqueante em disco
  na chegada do evento), avaliar assincronamente e revalidar se o aplicativo bloqueado ainda está em
  primeiro plano antes de abrir a tela de bloqueio isolada.
- **FR-008 (Estabilização de 5 Segundos Imune a Relógio):** O controle de estabilização (debounce)
  DEVE ser seguro para acesso concorrente, usar tempo monotônico injetável com janela padrão de `5`
  segundos independente por aplicativo e restringir apenas a gravação de eventos duplicados de
  tentativa evitada — garantindo que a tela de bloqueio visual continue sendo exibida em 100% das
  tentativas, sem estender indefinidamente a janela durante toques repetidos.
- **FR-009 (Consolidação Diária Automática às 00:05 e Retenção Pós-Consolidação):** A rotina diária
  DEVE ser agendada de forma única (política de preservação de agendamento existente) para o próximo
  horário local `00:05:00` a cada 24 horas, consolidar de forma idempotente o dia civil anterior
  `[início de ontem, início de hoje)` para a união de aplicativos ativos e aplicativos que tiveram
  bloqueios ontem, executar a remoção de eventos brutos com mais de 90 dias **somente após** o
  sucesso da consolidação e solicitar nova tentativa em caso de erro transitório de armazenamento.
- **FR-010 (Privacidade Estrutural, Isolamento e Inicialização Leve):** O aplicativo DEVE ser
  configurado sem permissão de internet, com backup automático em nuvem desabilitado, com leitura de
  conteúdo de janela explicitamente desativada no serviço de proteção, sem lista estática de
  aplicativos no serviço (monitoramento dinâmico), com inicialização única e enxuta das dependências
  no arranque do aplicativo (sem frameworks pesados de injeção de dependência ou SDKs de rede) e sem
  política destrutiva silenciosa de banco de dados.

### Key Entities *(include if feature involves data)*

- **Regra Ativa em Cache:** Projeção imutável mantida em memória para consulta instantânea na
  interceptação, contendo identificador do aplicativo, nome legível, limite diário opcional em
  minutos e lista apenas dos intervalos habilitados.
- **Decisão de Bloqueio:** Resultado determinístico da avaliação de regras: `Permitido` ou
  `Bloqueado` (contendo motivo `Limite Diário` ou `Intervalo de Horário`, limite em minutos quando
  aplicável e minuto de desbloqueio quando aplicável).
- **Evento Bruto de Uso:** Representação simplificada de transição de tela usada no cálculo de
  sessões: identificador do aplicativo, identificador da tela (opcional), instante em milissegundos
  e tipo (`Retomada`, `Pausa`, `Parada` ou `Tela Desligada`).
- **Estado de Permissões:** Diagnóstico consolidado das três permissões obrigatórias (serviço de
  detecção, acesso ao uso e sobreposição) e indicador derivado de prontidão completa.
- **Resultado de Validação:** Resposta estruturada da checagem de invariantes (`Válido` ou
  `Inválido` com código de erro tipado).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001 (Precisão 100% nas Regras de Domínio e Cálculo de Uso):** 100% dos cenários automatizados
  de avaliação de regras, validação de invariantes, cálculo de sessões de uso (incluindo trocas
  internas, desligamento de tela e truncamento `59,999s -> 0 min` / `60,000s -> 1 min`), debounce de
  5 segundos e cálculo de atraso para `00:05` passam em execução isolada sem dispositivo físico.
- **SC-002 (Interceptação Rápida e Sem Bloqueio Fantasma):** 100% das tentativas de abrir um
  aplicativo bloqueado em dispositivo físico exibem a tela de bloqueio em menos de `300 ms`, com `0`
  ocorrências de bloqueio fantasma ao sair rapidamente do aplicativo e `0` registros duplicados para
  eventos consecutivos do mesmo aplicativo dentro da janela de `5` segundos.
- **SC-003 (Continuidade Pós-Reinicialização e Zero Polling):** Após reiniciar o dispositivo físico,
  100% das regras previamente configuradas continuam bloqueando sem reabrir o aplicativo
  manualmente, operando com `0` loops periódicos de verificação em segundo plano.
- **SC-004 (Integridade da Consolidação Diária e Retenção):** 100% das execuções (e reexecuções) da
  rotina diária gravam exatamente 1 resumo por `(data, aplicativo)` para toda a união de apps ativos
  e apps bloqueados no dia anterior, removendo 100% dos eventos brutos com mais de 90 dias somente
  após confirmação da gravação.
- **SC-005 (Conformidade Total de Privacidade Offline):** O manifesto final do aplicativo contém `0`
  permissões de rede/internet, backup automático em nuvem desabilitado e leitura de conteúdo de
  janela desativada (`false`), verificáveis tanto em inspeção estática quanto nas configurações de
  acessibilidade do dispositivo físico.

## Assumptions

- **Continuidade e Alinhamento sobre `001`–`004`:** A fundação do projeto já possui implementações
  iniciais do motor de avaliação, validação, leitura de uso, inventário de apps, permissões,
  debounce, serviço de interceptação e rotina diária; esta especificação (`SPEC 05`) consolida e
  endurece os contratos finais (incluindo cálculo puro de sessões com fechamento ao desligar a tela
  e pareamento de telas internas, prevenção de bloqueio fantasma, filtro de eventos da interface do
  sistema, desativação de backup automático em nuvem, fallbacks de redirecionamento de permissões e
  relógio monotônico na estabilização de 5 segundos).
- **Versão Mínima do Sistema:** A versão mínima suportada do sistema operacional é ajustada para
  Android 8.0+ conforme `SPEC 05`, dispensando camadas extras de compatibilidade de data/hora e
  mantendo o pacote mais enxuto.
- **Compatibilidade com `003` e `004`:** Todos os contratos de persistência local (`003`) e de
  exibição da tela de bloqueio isolada (`004`) permanecem 100% preservados.
- **Governança:** Detalhes concretos de organização de código, assinaturas de componentes, APIs
  nativas do sistema e configurações de build permanecem regidos por
  [constitution.md](file:///Users/diegoc/AndroidStudioProjects/nodist/.specify/memory/constitution.md)
  (v1.0.0) e serão mapeados integralmente na fase de planejamento técnico (`/speckit-plan`).
