# Implementation Plan: Nodist MVP — Bloqueio de Aplicativos e Controle de Distrações

**Branch**: `001-nodist-mvp` | **Date**: 2026-12-31 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/001-nodist-mvp/spec.md`

## Summary

Entregar o MVP (Fase 1) do **Nodist** (*No Distraction*): um aplicativo Android 100% nativo,
offline-first e orientado a eventos (zero *polling*) capaz de guiar o usuário na ativação das três
permissões obrigatórias, monitorar aplicativos selecionados com regras de limite diário e
intervalos de horário (diurnos e noturnos), interceptar aberturas proibidas em < 300 ms via
`NodistAccessibilityService` + cache em memória reativo (`Flow`/Room) + `BlockActivity`, exibir o
Dashboard essencial e consolidar o histórico diário à meia-noite via `WorkManager`.

A arquitetura segue MVVM simplificado em 4 camadas (`data/`, `domain/`, `service/`, `ui/`), com
injeção de dependências manual leve (`AppContainer`), `RuleEvaluator` 100% puro na JVM testado
unitariamente antes da integração à UI e respeito estrito ao portão Design-First (**Google Stitch**
antes da `ui-spec` e implementação das telas Jetpack Compose).

## Technical Context

**Language/Version**: Kotlin `2.2.10` (JVM target Java 11, com `coreLibraryDesugaring` para `java.time` em API 24+)

**Primary Dependencies**:
- Android Gradle Plugin `9.5.3` (`compileSdk = 37`, `targetSdk = 37`, `minSdk = 24`)
- Jetpack Compose BOM `2026.02.01` + Material 3 + `androidx.activity:activity-compose`
- `androidx.navigation:navigation-compose` (navegação entre telas MVP)
- `androidx.lifecycle:lifecycle-viewmodel-compose` + `lifecycle-runtime-compose`
- `androidx.room:room-runtime`, `room-ktx`, `room-compiler` via KSP (`com.google.devtools.ksp`)
- `androidx.work:work-runtime-ktx` (`WorkManager` para `DailyResetWorker`)
- `com.android.tools:desugar_jdk_libs` (`java.time` em API 24–25)
- Zero Hilt/Dagger, zero bibliotecas de rede, zero bibliotecas pesadas de gráficos

**Storage**: SQLite local via Room (`nodist.db`, 4 tabelas: `monitored_apps`, `schedule_rules`, `blocked_attempts`, `daily_usage_summaries`), 100% offline sem permissão `INTERNET`

**Testing**:
- JUnit 4 + Kotlin Coroutines Test (`app/src/test/`) para testes unitários puros na JVM (`RuleEvaluator`, `WeekdayMask`, `RuleValidator`, `BlockAttemptDebouncer`)
- Room in-memory + `WorkManager` `TestListenableWorkerBuilder` (`app/src/androidTest/`) para testes de DAO/consolidação idempotente
- Validação manual obrigatória em dispositivo Android físico via Depuração USB/Wi-Fi (apps reais como Instagram e TikTok)

**Target Platform**: Android nativo (`minSdk = 24` / Android 7.0 até `targetSdk = 37`), otimizado para dispositivo físico

**Project Type**: mobile-app (Android nativo single-module `:app`)

**Performance Goals**:
- Interceptação e exibição da tela de bloqueio em `< 300 ms` após `TYPE_WINDOW_STATE_CHANGED`
- Decisão de bloqueio puramente em memória (`< 5 ms`) para apps não monitorados ou apenas com regra de horário
- Zero queries bloqueantes de banco de dados na Main Thread durante troca de aplicativos

**Constraints**:
- Zero *polling* em segundo plano (`AccessibilityService` puramente orientado a eventos)
- Zero permissão `INTERNET`, zero telemetria, zero contas/nuvem (100% offline)
- Resiliência a bloqueio/desbloqueio de tela, modo *Doze* (`WorkManager`), reinicialização do aparelho, revogação de permissões e desinstalação de aplicativos monitorados
- **Portão Design-First:** protótipo visual validado no **Google Stitch** antes de gerar `ui-spec` ou codificar telas Jetpack Compose

**Scale/Scope**:
- MVP Fase 1 restrito a `RF-01`–`RF-07`: 4 telas principais (`Onboarding`, `Dashboard`, `AppSelection`, `AppRuleConfig`) + 1 `BlockActivity` dedicada
- ~10–150 apps instalados listados no seletor; tipicamente 1–20 apps monitorados simultaneamente no dispositivo
- Itens de Fase 2 (Limite de Sessão/Cooldown, Modo Estrito, Pausa Consciente, Métricas Avançadas, Backup) estritamente fora de escopo

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Princípio / Diretriz | Pré-Fase 0 | Pós-Fase 1 | Evidência de Conformidade |
| :--- | :---: | :---: | :--- |
| **I. Leveza Extrema & Zero Polling** | PASS | PASS | `NodistAccessibilityService` escuta exclusivamente `TYPE_WINDOW_STATE_CHANGED` com cache em memória via `Flow`; `DailyResetWorker` usa `WorkManager` respeitando modo *Doze*. |
| **II. 100% Nativo** | PASS | PASS | Apenas Kotlin, Jetpack Compose Material 3, Room, WorkManager e APIs nativas Android (`AccessibilityService`, `UsageStatsManager`, `PackageManager`). |
| **III. Offline-First & Privacidade Absoluta** | PASS | PASS | Persistência exclusiva em SQLite local (Room); manifesto sem `INTERNET`; `canRetrieveWindowContent="false"` no serviço de acessibilidade; uso de `<queries>` em vez de `QUERY_ALL_PACKAGES`. |
| **IV. Simplicidade Pragmática (Zero Over-Engineering)** | PASS | PASS | Módulo único `:app`, `AppContainer` manual sem Hilt/Dagger, dependências mínimas, sem libs de gráficos pesadas. |
| **V. Spec-Driven & Design-First** | PASS (Gated) | PASS (Gated) | `spec.md` aprovada antes do plano; apenas contratos de estado/rotas definidos em `contracts/ui-state-contracts.md`. Implementação de `ui-spec` e telas Jetpack Compose explicitamente bloqueada até validação do protótipo no **Google Stitch**. |
| **Diretrizes Arquiteturais (4 camadas MVVM)** | PASS | PASS | Estrutura `data/`, `domain/`, `service/`, `ui/`; `RuleEvaluator` sem imports `android.*`; cache em memória sincronizado via `Flow` no serviço. |
| **Qualidade, Testes & Validação** | PASS | PASS | Testes unitários obrigatórios para `domain/` antes da UI e roteiro completo em dispositivo físico em `quickstart.md`. |
| **Portão de Escopo (Fase 1 MVP apenas)** | PASS | PASS | Nenhuma funcionalidade da Fase 2 incluída no modelo de dados, contratos ou estrutura de telas. |

## Project Structure

### Documentation (this feature)

```text
specs/001-nodist-mvp/
├── plan.md                                      # Este arquivo (/speckit-plan)
├── research.md                                  # Decisões técnicas e alternativas (Fase 0)
├── data-model.md                                # Schema Room, entidades e modelos de domínio (Fase 1)
├── quickstart.md                                # Guia de validação JVM + dispositivo físico (Fase 1)
├── contracts/
│   ├── domain-and-service-contracts.md          # Contratos de RuleEvaluator, Debouncer, Service e Worker
│   └── ui-state-contracts.md                    # Contratos de rotas, UiState e portão Google Stitch
├── checklists/
│   └── requirements.md                          # Checklist de qualidade da especificação (16/16)
└── tasks.md                                     # Gerado posteriormente por /speckit-tasks
```

### Source Code (repository root)

```text
app/src/main/
├── AndroidManifest.xml                          # Declara <queries>, NodistAccessibilityService, BlockActivity, permissões (SEM INTERNET)
├── res/
│   └── xml/
│       └── accessibility_service_config.xml     # TYPE_WINDOW_STATE_CHANGED, canRetrieveWindowContent=false
└── java/com/example/nodist/
    ├── NodistApplication.kt                     # Inicializa AppContainer e agenda DailyResetWorker
    ├── AppContainer.kt                          # DI manual leve (DB, repositórios, readers, evaluator)
    ├── MainActivity.kt                          # Host Compose Navigation (Onboarding/Dashboard/AppSelection/AppRuleConfig)
    ├── data/
    │   ├── local/
    │   │   ├── NodistDatabase.kt                # RoomDatabase (4 entidades, versão 1)
    │   │   ├── entity/
    │   │   │   ├── MonitoredAppEntity.kt
    │   │   │   ├── ScheduleRuleEntity.kt
    │   │   │   ├── BlockedAttemptEntity.kt
    │   │   │   └── DailyUsageSummaryEntity.kt
    │   │   └── dao/
    │   │       ├── MonitoredAppDao.kt           # Inclui @Transaction Flow de MonitoredAppWithSchedules
    │   │       ├── ScheduleRuleDao.kt
    │   │       ├── BlockedAttemptDao.kt
    │   │       └── DailyUsageSummaryDao.kt
    │   ├── repository/
    │   │   ├── MonitoredAppRepository.kt
    │   │   └── UsageHistoryRepository.kt
    │   └── system/
    │       ├── UsageStatsReader.kt              # Reconstrução de sessões via UsageStatsManager.queryEvents
    │       ├── InstalledAppsProvider.kt         # PackageManager queryIntentActivities + isAppInstalled
    │       └── PermissionMonitor.kt             # Checagem e Intents das 3 permissões obrigatórias
    ├── domain/                                  # 100% Kotlin + java.time puro (ZERO imports android.*)
    │   ├── model/
    │   │   ├── BlockReason.kt
    │   │   ├── WeekdayMask.kt
    │   │   ├── ScheduleRule.kt
    │   │   ├── MonitoredAppRules.kt
    │   │   ├── EvaluationResult.kt
    │   │   └── PermissionStatus.kt
    │   ├── RuleEvaluator.kt                     # Motor puro de decisão (limite diário, horário normal/noturno, prioridade)
    │   ├── RuleValidator.kt                     # Validação de limites (1..1440) e intervalos (start != end, mask válida)
    │   └── BlockAttemptDebouncer.kt             # Debounce puro em memória (janela 5s por pacote)
    ├── service/
    │   ├── NodistAccessibilityService.kt        # Cache reativo Flow + interceptação < 300ms + disparo BlockActivity
    │   ├── DailyResetWorker.kt                  # CoroutineWorker (WorkManager) consolidação idempotente à meia-noite
    │   └── DailyResetScheduler.kt               # Cálculo de atraso até 00:05 local e enqueueUniquePeriodicWork
    └── ui/                                      # Telas Compose implementadas APÓS validação visual no Google Stitch
        ├── theme/                               # Color.kt, Theme.kt, Type.kt (atualizados após protótipo Stitch)
        ├── navigation/
        │   └── NodistNavGraph.kt
        ├── onboarding/
        │   ├── OnboardingViewModel.kt
        │   └── OnboardingScreen.kt              # Gated on Google Stitch
        ├── dashboard/
        │   ├── DashboardViewModel.kt
        │   └── DashboardScreen.kt               # Gated on Google Stitch
        ├── appselection/
        │   ├── AppSelectionViewModel.kt
        │   └── AppSelectionScreen.kt            # Gated on Google Stitch
        ├── rules/
        │   ├── AppRuleConfigViewModel.kt
        │   └── AppRuleConfigScreen.kt           # Gated on Google Stitch
        └── block/
            ├── BlockActivity.kt                 # singleTask, excludeFromRecents, BackHandler -> Home
            └── BlockScreen.kt                   # Gated on Google Stitch

app/src/test/java/com/example/nodist/
└── domain/
    ├── RuleEvaluatorTest.kt                     # Obrigatório antes da UI: limites, diurno, noturno, virada de semana, prioridade
    ├── WeekdayMaskTest.kt
    ├── RuleValidatorTest.kt
    └── BlockAttemptDebouncerTest.kt

app/src/androidTest/java/com/example/nodist/
├── data/
│   └── NodistDatabaseTest.kt                    # Validação de cascade, queries de hoje e upsert sem duplicidade
└── service/
    └── DailyResetWorkerTest.kt                  # Validação de consolidação diária idempotente (SC-005)
```

**Structure Decision**: Projeto Android nativo single-module (`:app`) organizado estritamente nas
4 camadas definidas na Constituição (`data/`, `domain/`, `service/`, `ui/`), preservando o
namespace existente `com.example.nodist`. A fundação não-visual (`data/`, `domain/` + testes JVM,
`service/`, ViewModels) é desacoplada da apresentação visual para permitir execução imediata de
testes de núcleo enquanto a camada de telas Compose aguarda a validação do protótipo visual no
**Google Stitch** (Princípio V).

## Complexity Tracking

Nenhuma violação constitucional identificada; não há desvios arquiteturais a justificar.
