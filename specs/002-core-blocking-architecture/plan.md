# Implementation Plan: Alinhamento Arquitetural do Núcleo (`SPEC 02`)

**Branch**: `002-core-blocking-architecture` | **Date**: 2026-12-31 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/002-core-blocking-architecture/spec.md`

## Summary

Alinhar integralmente o código-fonte do **Nodist** à arquitetura oficial definida na **SPEC 02**:
migrar o namespace e `applicationId` de `com.example.nodist` para `com.nodist`, reorganizar os
pacotes e contratos exatamente nas camadas oficiais (`di/`, `data/`, `domain/evaluator/`,
`service/`, `ui/apps/`, `ui/blocker/`), alinhar as tabelas Room (`monitored_apps`,
`block_schedules`, `block_events`, `daily_usage_summary`), expor a assinatura explícita de bitmask
no `RuleEvaluator` puro, endurecer o fast-path do `NodistAccessibilityService` (`Dispatchers.IO`,
guarda `BlockingActivity.isVisible`, `FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS`) e eliminar o único
warning de compilação no `PermissionChecker`, preservando 100% da interface validada no Google
Stitch.

## Technical Context

**Language/Version**: Kotlin `2.2.10` (JVM target Java 11 + `coreLibraryDesugaring` para `java.time` em API 24+)

**Primary Dependencies**:
- Android Gradle Plugin `9.5.3` (`compileSdk = 37`, `targetSdk = 37`, `minSdk = 24`)
- Jetpack Compose BOM `2026.02.01` + Material 3 + `androidx.navigation:navigation-compose`
- `androidx.lifecycle:lifecycle-runtime-compose` + `lifecycle-viewmodel-compose`
- `androidx.room:room-runtime`, `room-ktx`, `room-compiler` via KSP `2.3.6`
- `androidx.work:work-runtime-ktx` (`WorkManager`)
- Injeção de dependência 100% manual (`com.nodist.di.AppContainer`), sem Hilt/Dagger, sem bibliotecas de rede ou telemetria

**Storage**: SQLite local via Room (`nodist.db`, versão `1`), 4 tabelas: `monitored_apps`, `block_schedules`, `block_events`, `daily_usage_summary`

**Testing**:
- JUnit 4 + Kotlin Coroutines Test (`app/src/test/java/com/nodist/`): `RuleEvaluatorTest`, `BlockDebounceTrackerTest`, `RuleValidatorTest`, `WeekdayMaskTest`
- Room in-memory + `WorkManager` `TestListenableWorkerBuilder` (`app/src/androidTest/java/com/nodist/`): `NodistDatabaseTest`, `DailyResetWorkerTest`
- Validação em dispositivo Android físico (Galaxy S23) conforme [quickstart.md](quickstart.md)

**Target Platform**: Android nativo (`minSdk = 24` a `targetSdk = 37`), `applicationId = "com.nodist"`

**Project Type**: mobile-app (Android nativo single-module `:app`)

**Performance Goals**:
- Interceptação e exibição da `BlockingActivity` em `< 300 ms` após `TYPE_WINDOW_STATE_CHANGED`
- Descarte em `O(1)` puramente em memória para pacotes nulos, próprio app, `BlockingActivity` ativa e apps não monitorados
- Consulta ao `UsageStatsProvider` restrita a apps monitorados com `dailyLimitMinutes != null`

**Constraints**:
- Zero *polling* contínuo em segundo plano
- Zero permissão `INTERNET`, zero `QUERY_ALL_PACKAGES`, `canRetrieveWindowContent="false"`
- `domain/` 100% Kotlin puro (zero `android.*`), `BlockDebounceTracker` 100% testável na JVM
- Zero regressão visual nas 5 telas validadas no Google Stitch

**Scale/Scope**:
- Refatoração estrutural e hardening sobre o MVP Fase 1 (`~35` arquivos Kotlin + `AndroidManifest.xml` + `app/build.gradle.kts` + suítes de testes JVM e instrumentados)
- Zero escopo de Fase 2

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Princípio / Diretriz | Pré-Fase 0 | Pós-Fase 1 | Evidência de Conformidade |
| :--- | :---: | :---: | :--- |
| **I. Leveza Extrema & Zero Polling** | PASS | PASS | `NodistAccessibilityService` orientado exclusivamente a `TYPE_WINDOW_STATE_CHANGED` com cache em memória `O(1)` via `Flow`; `DailyResetWorker` via `WorkManager` respeitando modo *Doze*. |
| **II. 100% Nativo** | PASS | PASS | Kotlin + Jetpack Compose + Room + WorkManager + APIs nativas do Android. |
| **III. Offline-First & Privacidade Absoluta** | PASS | PASS | Manifesto sem `INTERNET` e sem `QUERY_ALL_PACKAGES`; `canRetrieveWindowContent="false"`; 100% SQLite local. |
| **IV. Simplicidade Pragmática (Zero Over-Engineering)** | PASS | PASS | DI manual em `com.nodist.di.AppContainer`, zero Hilt/Dagger, zero abstrações desnecessárias, limpeza total do pacote legado `com.example.nodist`. |
| **V. Spec-Driven & Design-First** | PASS | PASS | Protótipos do Google Stitch já validados em `specs/001-nodist-mvp/references/` e preservados integralmente na camada `com.nodist.ui`. |
| **Diretrizes Arquiteturais (4 camadas MVVM)** | PASS | PASS | `data/`, `domain/`, `service/`, `ui/` (mais `di/AppContainer.kt` enxuto); `RuleEvaluator` sem imports `android.*`; cache reativo em memória no serviço. |
| **Qualidade, Testes & Validação** | PASS | PASS | `RuleEvaluatorTest` + `BlockDebounceTrackerTest` na JVM, `NodistDatabaseTest` + `DailyResetWorkerTest` instrumentados e roteiro em dispositivo físico. |
| **Portão de Escopo (Fase 1 MVP apenas)** | PASS | PASS | Nenhuma funcionalidade da Fase 2 introduzida. |

## Project Structure

### Documentation (this feature)

```text
specs/002-core-blocking-architecture/
├── plan.md                                      # Este arquivo (/speckit-plan)
├── research.md                                  # Decisões técnicas e migração (Fase 0)
├── data-model.md                                # Schema Room alinhado e modelos de domínio (Fase 1)
├── quickstart.md                                # Guia de auditoria e validação (Fase 1)
├── contracts/
│   └── architecture-contracts.md                # Contratos de RuleEvaluator, Debounce, Service e Providers
├── checklists/
│   └── requirements.md                          # Checklist de qualidade (16/16)
└── tasks.md                                     # Gerado por /speckit-tasks
```

### Source Code (repository root)

```text
app/src/main/
├── AndroidManifest.xml                          # Declara com.nodist, <queries>, NodistAccessibilityService, BlockingActivity (SEM INTERNET)
├── res/xml/accessibility_service_config.xml     # typeWindowStateChanged, notificationTimeout=100, canRetrieveWindowContent=false
└── java/com/nodist/
    ├── NodistApplication.kt                     # Inicializa AppContainer e agenda DailyResetWorker
    ├── MainActivity.kt                          # Host Compose Navigation
    ├── di/
    │   └── AppContainer.kt                      # DI manual leve (singletons lazy)
    ├── data/
    │   ├── local/
    │   │   ├── NodistDatabase.kt                # RoomDatabase (4 entidades, versão 1)
    │   │   ├── entity/
    │   │   │   ├── MonitoredAppEntity.kt        # monitored_apps
    │   │   │   ├── BlockScheduleEntity.kt       # block_schedules (ON DELETE CASCADE)
    │   │   │   ├── BlockEventEntity.kt          # block_events
    │   │   │   └── DailyUsageSummaryEntity.kt   # daily_usage_summary (PK composta)
    │   │   └── dao/
    │   │       ├── MonitoredAppDao.kt
    │   │       ├── BlockScheduleDao.kt
    │   │       ├── BlockEventDao.kt
    │   │       └── DailyUsageSummaryDao.kt
    │   ├── system/
    │   │   ├── UsageStatsProvider.kt            # Reconstrução de sessões via UsageStatsManager.queryEvents
    │   │   ├── InstalledAppsProvider.kt         # ACTION_MAIN + CATEGORY_LAUNCHER (exclui com.nodist)
    │   │   └── PermissionChecker.kt             # Acessibilidade, Acesso ao Uso e Sobreposição (zero warnings)
    │   └── repository/
    │       ├── MonitoredAppRepository.kt
    │       └── UsageHistoryRepository.kt
    ├── domain/                                  # 100% Kotlin puro (ZERO imports android.*)
    │   ├── model/
    │   │   ├── BlockDecision.kt                 # Allowed | Blocked + BlockReason
    │   │   ├── BlockSchedule.kt
    │   │   ├── ManagedApp.kt
    │   │   ├── WeekdayMask.kt
    │   │   └── PermissionStatus.kt
    │   └── evaluator/
    │       ├── RuleEvaluator.kt                 # Assinatura SPEC 02 (bitmask currentDayOfWeek/previousDayOfWeek)
    │       └── RuleValidator.kt
    ├── service/
    │   ├── NodistAccessibilityService.kt        # Dispatchers.IO, cache Flow O(1), guarda BlockingActivity.isVisible
    │   ├── BlockDebounceTracker.kt              # Debounce puro 5s por pacote (testável na JVM)
    │   ├── DailyResetWorker.kt                  # Consolidação diária idempotente
    │   └── DailyResetScheduler.kt               # Agendamento 24h alinhado a 00:05 local
    └── ui/
        ├── theme/                               # Color.kt, Theme.kt, Type.kt (Google Stitch)
        ├── components/                          # AppIcon.kt, NodistIcons.kt, NodistSwitch.kt
        ├── navigation/
        │   └── NodistNavGraph.kt
        ├── onboarding/
        │   ├── OnboardingViewModel.kt
        │   └── OnboardingScreen.kt
        ├── dashboard/
        │   ├── DashboardViewModel.kt
        │   └── DashboardScreen.kt
        ├── apps/
        │   ├── AppSelectionViewModel.kt
        │   └── AppSelectionScreen.kt
        ├── rules/
        │   ├── AppRuleConfigViewModel.kt
        │   └── AppRuleConfigScreen.kt
        └── blocker/
            ├── BlockingActivity.kt              # singleTask, excludeFromRecents, isVisible, Voltar -> Home
            └── BlockScreen.kt

app/src/test/java/com/nodist/
├── domain/
│   ├── RuleEvaluatorTest.kt                     # Inclui 23:30, 02:00, 07:00, prioridade DAILY_LIMIT e bitmasks
│   ├── RuleValidatorTest.kt
│   └── WeekdayMaskTest.kt
└── service/
    └── BlockDebounceTrackerTest.kt              # Janela 5s por pacote e independência entre pacotes

app/src/androidTest/java/com/nodist/
├── data/
│   └── NodistDatabaseTest.kt
└── service/
    └── DailyResetWorkerTest.kt
```

**Structure Decision**: Refatoração in-place no módulo único `:app` migrando completamente de
`com.example.nodist` para `com.nodist` com eliminação total dos arquivos legados, alinhando 1-para-1
com a árvore da `SPEC 02`.

## Complexity Tracking

Nenhuma violação constitucional identificada; não há desvios a justificar.
