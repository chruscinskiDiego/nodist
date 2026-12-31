<!--
Sync Impact Report
- Version change: N/A (unfilled template) -> 1.0.0
- Modified principles:
  - [PRINCIPLE_1_NAME] -> I. Leveza Extrema e Arquitetura Orientada a Eventos (Zero Polling)
  - [PRINCIPLE_2_NAME] -> II. 100% Nativo
  - [PRINCIPLE_3_NAME] -> III. Offline-First e Privacidade Absoluta
  - [PRINCIPLE_4_NAME] -> IV. Simplicidade Pragmática (Zero Over-Engineering)
  - [PRINCIPLE_5_NAME] -> V. Spec-Driven & Design-First
- Added sections:
  - Missão e Propósito
  - Restrições Técnicas, Arquitetura e Experiência (UX)
  - Escopo, Qualidade e Fluxo de Desenvolvimento
- Removed sections: None
- Follow-up TODOs: None
-->

# Constituição do Projeto — Nodist

> **Projeto:** Nodist (*No Distraction*) | **Metodologia:** Spec-Driven Development (SDD)

## Missão e Propósito

O **Nodist** é um aplicativo Android nativo e ultraleve projetado para reduzir distrações digitais
(como TikTok, Instagram e similares), bloqueando o acesso a aplicativos selecionados por meio de
limites diários de tempo e intervalos de horário configuráveis.

Toda decisão técnica, visual ou de produto DEVE priorizar o objetivo central: **proteger a atenção
do usuário sem pesar no smartphone**.

## Princípios Inegociáveis

### I. Leveza Extrema e Arquitetura Orientada a Eventos (Zero Polling)

- É **ESTRITAMENTE PROIBIDO** implementar loops contínuos (*polling* a cada segundo ou minuto)
  para verificar qual aplicativo está aberto em primeiro plano.
- Todo monitoramento DEVE ser orientado a eventos do sistema operacional, mantendo o serviço
  ocioso até ser acordado pelo Android via `AccessibilityService` com `TYPE_WINDOW_STATE_CHANGED`.
- Tarefas em segundo plano DEVEM respeitar o modo *Doze* de economia de bateria por meio do
  `WorkManager`.
- **Justificativa:** Garantir impacto mínimo de bateria, CPU e memória RAM sem sacrificar a
  imediatidade da interceptação.

### II. 100% Nativo

- O projeto DEVE ser desenvolvido exclusivamente com tecnologias nativas do Android.
- É **PROIBIDO** introduzir frameworks híbridos ou multiplataforma (ex.: Flutter, React Native)
  que adicionem engines gráficas ou pontes extras em memória.
- **Justificativa:** Manter o APK enxuto, o consumo de memória baixo e o acesso direto às APIs
  de sistema do Android.

### III. Offline-First e Privacidade Absoluta

- Todos os dados de configuração, regras e histórico de uso DEVEM permanecer exclusivamente no
  dispositivo, armazenados em banco de dados local SQLite via Room.
- O aplicativo NÃO DEVE possuir contas, login, sincronização em nuvem, analytics externos ou
  qualquer envio de telemetria.
- Permissões de rede/internet (`INTERNET`) NÃO DEVEM ser adicionadas ao manifesto, salvo se uma
  emenda futura a esta Constituição justificar estritamente a necessidade.
- **Justificativa:** Assegurar privacidade absoluta por arquitetura, eliminando qualquer superfície
  de coleta ou vazamento de dados comportamentais do usuário.

### IV. Simplicidade Pragmática (Zero Over-Engineering)

- O código DEVE ser limpo, legível, didático e escrito em Kotlin idiomático e direto.
- O projeto NÃO DEVE introduzir abstrações excessivas, camadas redundantes ou bibliotecas de
  terceiros desnecessárias quando APIs nativas do Android resolverem o problema.
- Dependências externas DEVEM ser mantidas no mínimo indispensável para preservar tamanho reduzido
  de APK e baixo consumo de RAM.
- **Justificativa:** Facilitar manutenção, acelerar validação do MVP e evitar complexidade
  acidental.

### V. Spec-Driven & Design-First

- Nenhuma funcionalidade DEVE ser codificada sem antes possuir uma especificação clara e aprovada.
- A especificação de interface visual (`ui-spec`) e a implementação em Jetpack Compose NÃO DEVEM
  ser iniciadas antes da definição e validação do protótipo visual no **Google Stitch**.
- **Justificativa:** Alinhar escopo, comportamento e experiência visual antes de investir esforço
  em código.

## Restrições Técnicas, Arquitetura e Experiência (UX)

### Stack Tecnológica Oficial

| Camada | Tecnologia Obrigatória | Restrições |
| :--- | :--- | :--- |
| **Linguagem** | Kotlin | Uso obrigatório de Coroutines e `Flow` para reatividade assíncrona. |
| **Interface (UI)** | Jetpack Compose (Material 3) | NÃO usar bibliotecas de gráficos pesadas; usar Canvas nativo ou alternativa ultraleve (ex.: Vico). |
| **Banco de Dados** | Room (sobre SQLite) | Fonte única de verdade para regras e histórico. |
| **Monitoramento** | `AccessibilityService` + `UsageStatsManager` | Zero polling; leitura de tempo de uso delegada ao Android. |
| **Bloqueio Visual** | `SYSTEM_ALERT_WINDOW` ou `Activity` dedicada | Interceptação imediata ao violar qualquer regra ativa. |
| **Agendamento** | `WorkManager` | Consolidação diária de métricas à meia-noite respeitando o modo *Doze*. |

### Diretrizes Arquiteturais

- **Padrão MVVM Simplificado:** O código-fonte DEVE ser organizado em quatro camadas claras:
  - `data/` — Entidades Room, DAOs, Database e Repositórios.
  - `domain/` — Motor de avaliação de regras (`RuleEvaluator`) e regras de negócio puras.
  - `service/` — `NodistAccessibilityService` e `DailyResetWorker`.
  - `ui/` — Telas Jetpack Compose, ViewModels e tema visual.
- **Desempenho na Interceptação:** O `NodistAccessibilityService` DEVE consultar um cache em
  memória sincronizado reativamente via `Flow` com o Room, proibindo queries bloqueantes na thread
  principal durante a troca de aplicativos.
- **Separação de Regras:** A lógica que decide se um aplicativo deve ser bloqueado (`RuleEvaluator`)
  DEVE permanecer independente do framework Android sempre que possível, permitindo execução direta
  de testes unitários na JVM.

### Identidade Visual e Experiência (UX)

- **Consistência de Marca:** A interface DEVE refletir a identidade visual da logo do Nodist
  (pílula colorida + cadeado), respeitando paleta principal de no máximo 3 cores de destaque
  harmonizadas com uma base escura e sóbria.
- **Baixo Estímulo:** A tela de bloqueio DEVE ser minimalista, direta e desprovida de elementos
  que incentivem distração, apresentando claramente o motivo do bloqueio e uma ação imediata de
  retorno.
- **Onboarding Transparente:** O fluxo inicial DEVE guiar o usuário passo a passo na concessão das
  permissões obrigatórias do Android (Acessibilidade, Acesso ao Uso e Sobreposição), exibindo
  claramente o status atual de cada permissão.

## Escopo, Qualidade e Fluxo de Desenvolvimento

### Escopo e Fases de Entrega

**Fase 1 — MVP (Foco Atual)**
1. Seleção de aplicativos instalados para monitoramento.
2. Regras de limite diário de uso (minutos/dia).
3. Regras de intervalo de horário (faixas horárias + dias da semana).
4. Bloqueio imediato com tela de aviso.
5. Dashboard essencial (tempo usado hoje, tempo restante e contador de *Tentativas Evitadas*).
6. Onboarding guiado de permissões.

**Fase 2 — Evolução Pós-MVP (Fora do Escopo Inicial)**
- Limite de sessão com *cooldown* obrigatório.
- Modo Estrito (anti-burla com fricção para edição de regras).
- Pausa Consciente (tela de respiro antes da abertura).
- Métricas avançadas (*Streak*, Tempo Recuperado e Horários de Pico).

**Portão de Escopo:** Nenhuma funcionalidade da Fase 2 DEVE ser implementada antes da conclusão e
validação estável da Fase 1.

### Qualidade, Testes e Validação

- **Ambiente de Teste Primário:** A validação funcional de bloqueio DEVE ser executada em
  dispositivo Android físico conectado via Depuração USB ou Wi-Fi para verificar interceptações
  reais sobre aplicativos como Instagram e TikTok.
- **Testes Unitários Obrigatórios:** Regras de negócio em `domain/` (`RuleEvaluator`, cálculo de
  intervalos horários e máscara de dias da semana) DEVEM possuir testes unitários aprovados antes
  de sua integração à camada `ui/`.
- **Controle de Versão:** Todo avanço de especificação ou funcionalidade DEVE ser versionado com
  Git em commits pequenos, coesos e descritivos.

## Governança

- **Precedência:** Esta Constituição tem precedência absoluta sobre qualquer especificação técnica,
  plano de implementação, tarefa, revisão de código ou sugestão de arquitetura.
- **Procedimento de Emenda:** Caso uma nova necessidade conflite com qualquer princípio, restrição
  ou portão de escopo deste documento, esta Constituição DEVE ser explicitamente emendada — com
  justificativa registrada, aprovação explícita e incremento de versão — antes de qualquer
  alteração em especificações ou código.
- **Política de Versionamento:** A versão da Constituição segue Versionamento Semântico
  (`MAJOR.MINOR.PATCH`):
  - `MAJOR`: Remoção ou redefinição incompatível de princípios ou regras de governança.
  - `MINOR`: Adição de novos princípios, seções ou expansão material de diretrizes.
  - `PATCH`: Esclarecimentos, ajustes de redação e correções não semânticas.
- **Revisão de Conformidade:** Toda especificação (`spec.md`), plano (`plan.md`), lista de tarefas
  (`tasks.md`) e mudança de código DEVE passar por verificação explícita de conformidade contra
  esta Constituição — em especial ausência de polling, ausência da permissão `INTERNET`, respeito
  às 4 camadas MVVM, cobertura de testes unitários em `domain/`, validação prévia no Google Stitch
  para `ui-spec` e aderência estrita ao escopo da Fase 1.

**Version**: 1.0.0 | **Ratified**: 2026-12-31 | **Last Amended**: 2026-12-31
