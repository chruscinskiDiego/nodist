# Tasks: Alinhamento Arquitetural do Núcleo (`SPEC 02` — `com.nodist`)

**Input**: Design documents from `/specs/002-core-blocking-architecture/`

**Prerequisites**: [plan.md](plan.md) (required), [spec.md](spec.md) (required), [research.md](research.md), [data-model.md](data-model.md), [contracts/architecture-contracts.md](contracts/architecture-contracts.md), [quickstart.md](quickstart.md)

**Tests**: Testes unitários JVM para `RuleEvaluator`, `RuleValidator`, `WeekdayMask` e `BlockDebounceTracker`, além de testes instrumentados para `NodistDatabase` e `DailyResetWorker`, são obrigatórios conforme a Constituição (v1.0.0) e a Seção 9 da `SPEC 02`.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Pode rodar em paralelo (arquivos distintos, sem dependência de tarefa incompleta)
- **[Story]**: História de usuário correspondente (`[US1]` a `[US5]`) — omitido em Setup, Foundational e Polish
- Caminhos exatos de arquivo incluídos em todas as tarefas

## Path Conventions

Projeto Android nativo single-module (`:app`), namespace migrado para `com.nodist`:
- Código-fonte: `app/src/main/java/com/nodist/`
- Recursos/Manifesto: `app/src/main/`
- Testes unitários JVM: `app/src/test/java/com/nodist/`
- Testes instrumentados Android: `app/src/androidTest/java/com/nodist/`

---

## Phase 1: Setup (Namespace & Manifest Alignment)

**Purpose**: Migrar `namespace`/`applicationId` para `com.nodist` e alinhar declarações de manifesto e configuração do serviço de acessibilidade.

- [X] T001 Update `namespace = "com.nodist"` and `applicationId = "com.nodist"` in `app/build.gradle.kts`
- [X] T002 [P] Update `app/src/main/AndroidManifest.xml` to reference `.NodistApplication`, `.MainActivity`, `.ui.blocker.BlockingActivity` (`launchMode="singleTask"`, `excludeFromRecents="true"`, `noHistory="true"`), and `.service.NodistAccessibilityService`, preserving `<queries>` (`ACTION_MAIN` + `CATEGORY_LAUNCHER`), `PACKAGE_USAGE_STATS`, `SYSTEM_ALERT_WINDOW`, and omitting `INTERNET` and `QUERY_ALL_PACKAGES`
- [X] T003 [P] Verify `app/src/main/res/xml/accessibility_service_config.xml` keeps `typeWindowStateChanged`, `feedbackGeneric`, `notificationTimeout="100"`, and `canRetrieveWindowContent="false"`

---

## Phase 2: Foundational (Core Domain Models, Aligned Room Schema & Manual DI)

**Purpose**: Estabelecer modelos de domínio (`com.nodist.domain.model`), schema Room alinhado (`monitored_apps`, `block_schedules`, `block_events`, `daily_usage_summary`), repositórios e contêiner de DI manual (`com.nodist.di.AppContainer`).

**⚠️ CRITICAL**: Todas as histórias de usuário dependem desta fundação.

- [X] T004 [P] Create pure Kotlin domain models `BlockReason` (`DAILY_LIMIT`, `SCHEDULE`), `BlockDecision` (`Allowed`, `Blocked(reason, limitMinutes?, unblockMinuteOfDay?)`), `PermissionStatus` (`allGranted`), `WeekdayMask` (`bits in 1..127`, `SUNDAY = 1 shl 0`..`SATURDAY = 1 shl 6`), `BlockSchedule` (`startMinuteOfDay 0..1439`, `endMinuteOfDay 0..1439`, `daysOfWeek`, `isEnabled`), and `ManagedApp` (`packageName`, `appName`, `isMonitoringEnabled`, `dailyLimitMinutes: Int?`, `schedules`) with zero `android.*` imports in `app/src/main/java/com/nodist/domain/model/`
- [X] T005 [P] Create aligned Room entities `MonitoredAppEntity` (`tableName = "monitored_apps"`, PK `package_name`, nullable `daily_limit_minutes` `1..1440`), `BlockScheduleEntity` (`tableName = "block_schedules"`, FK `package_name -> monitored_apps` `ON DELETE CASCADE`, `start_minute_of_day` `0..1439`, `end_minute_of_day` `0..1439`, `days_of_week_mask` `1..127`), `BlockEventEntity` (`tableName = "block_events"`, no cascade delete, indexed `timestamp_epoch_ms` and `(package_name, timestamp_epoch_ms)`, `reason` `"DAILY_LIMIT" | "SCHEDULE"`), and `DailyUsageSummaryEntity` (`tableName = "daily_usage_summary"`, composite PK `(date_iso, package_name)`, counters `>= 0`) in `app/src/main/java/com/nodist/data/local/entity/`
- [X] T006 Create Room DAOs (`MonitoredAppDao` with `@Transaction` `MonitoredAppWithSchedules` Flow, `BlockScheduleDao`, `BlockEventDao`, `DailyUsageSummaryDao` with idempotent `@Upsert`) and `NodistDatabase` (`nodist.db`, version `1`) in `app/src/main/java/com/nodist/data/local/dao/` and `app/src/main/java/com/nodist/data/local/NodistDatabase.kt`
- [X] T007 [P] Migrate Room instrumented tests to verify `ON DELETE CASCADE` on `block_schedules`, non-cascading `block_events`, and zero-duplicate `@Upsert` on `daily_usage_summary` in `app/src/androidTest/java/com/nodist/data/NodistDatabaseTest.kt`
- [X] T008 Create `MonitoredAppRepository` (excluding `com.nodist` self-package, validating `dailyLimitMinutes in 1..1440` and schedules via `RuleValidator`) and `UsageHistoryRepository` in `app/src/main/java/com/nodist/data/repository/MonitoredAppRepository.kt` and `app/src/main/java/com/nodist/data/repository/UsageHistoryRepository.kt`
- [X] T009 Create lightweight manual DI `AppContainer` in `app/src/main/java/com/nodist/di/AppContainer.kt` and `NodistApplication` in `app/src/main/java/com/nodist/NodistApplication.kt`

**Checkpoint**: Modelos puros, schema Room `SPEC 02` e `di/AppContainer` prontos em `com.nodist`.

---

## Phase 3: User Story 1 — Interceptação Instantânea Orientada a Eventos com Baixo Impacto (Priority: P1) 🎯 MVP

**Goal**: Garantir interceptação `< 300 ms` com custo `O(1)` em memória para apps não monitorados, guarda explícita de visibilidade da `BlockingActivity`, flags completas incluindo `FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS`, escopo `Dispatchers.IO` e debounce puro de 5 segundos em `service/BlockDebounceTracker.kt`.

**Independent Test**: Executar `BlockDebounceTrackerTest` na JVM e validar abertura de app bloqueado no aparelho físico com saída para Home pelo botão/gesto Voltar e ausência de `BlockingActivity` nos apps recentes.

### Tests for User Story 1

- [X] T010 [P] [US1] Write JVM unit tests for `BlockDebounceTracker` verifying duplicate suppression within 5000ms for the same package, recording at/after 5000ms, and independent tracking for distinct packages in `app/src/test/java/com/nodist/service/BlockDebounceTrackerTest.kt`

### Implementation for User Story 1

- [X] T011 [US1] Implement pure Kotlin `BlockDebounceTracker` (default `windowMillis = 5_000L`, thread-safe per-package map, zero `android.*` imports) in `app/src/main/java/com/nodist/service/BlockDebounceTracker.kt`
- [X] T012 [US1] Migrate and harden `BlockingActivity` (adding `@Volatile var isVisible: Boolean` lifecycle guard, `Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS`, zero-animation launch, and `ACTION_MAIN` + `CATEGORY_HOME` redirect on button and Back press) and `BlockScreen` (preserving Stitch design) in `app/src/main/java/com/nodist/ui/blocker/BlockingActivity.kt` and `app/src/main/java/com/nodist/ui/blocker/BlockScreen.kt`
- [X] T013 [US1] Migrate and harden `NodistAccessibilityService` using `CoroutineScope(SupervisorJob() + Dispatchers.IO)` started in `onServiceConnected()` and cancelled in `onDestroy()`, reactive `Flow` in-memory `O(1)` cache, fast-path discard for null/self/`BlockingActivity.isVisible`, conditional `UsageStatsProvider` query only when `dailyLimitMinutes != null`, and debounced async `block_events` insert in `app/src/main/java/com/nodist/service/NodistAccessibilityService.kt`

**Checkpoint**: Motor de interceptação e `BlockingActivity` 100% alinhados à `SPEC 02`.

---

## Phase 4: User Story 2 — Avaliação Determinística e Isolada de Regras de Bloqueio (Priority: P1)

**Goal**: Expor em `domain/evaluator/RuleEvaluator.kt` a assinatura pura explícita de bitmask da `SPEC 02` (`currentDayOfWeek`, `previousDayOfWeek`) com cobertura completa de testes unitários JVM (incluindo `23:30`, `02:00`, `07:00` e prioridade `DAILY_LIMIT`).

**Independent Test**: Rodar `./gradlew testDebugUnitTest` validando 100% de aprovação em `RuleEvaluatorTest`, `RuleValidatorTest` e `WeekdayMaskTest` sem dependência do Android SDK.

### Tests for User Story 2

- [X] T014 [P] [US2] Migrate JVM unit tests `WeekdayMaskTest` and `RuleValidatorTest` to `app/src/test/java/com/nodist/domain/WeekdayMaskTest.kt` and `app/src/test/java/com/nodist/domain/RuleValidatorTest.kt`
- [X] T015 [P] [US2] Write exhaustive `RuleEvaluatorTest` covering SPEC 02 cases (no rules -> `Allowed`, below/at/above daily limit, daytime `08:00`–`18:00` active/inactive days, overnight `22:00`–`07:00` at `23:30`, `02:00`, and `07:00` with explicit `currentDayOfWeek`/`previousDayOfWeek` bitmasks, weekend crossing, overlapping schedules, and simultaneous violation prioritizing `DAILY_LIMIT`) in `app/src/test/java/com/nodist/domain/RuleEvaluatorTest.kt`

### Implementation for User Story 2

- [X] T016 [P] [US2] Implement pure Kotlin `RuleValidator` enforcing `dailyLimitMinutes` (`null` or `1..1440`), schedule bounds (`0..1439`, `startMinuteOfDay != endMinuteOfDay`), and valid `WeekdayMask` (`1..127`) in `app/src/main/java/com/nodist/domain/evaluator/RuleValidator.kt`
- [X] T017 [US2] Implement pure Kotlin `RuleEvaluator` with explicit SPEC 02 signature `(dailyLimitMinutes, usedMinutesToday, schedules, currentMinuteOfDay, currentDayOfWeek, previousDayOfWeek) -> BlockDecision` and `ManagedApp` convenience overload (zero `android.*` imports) in `app/src/main/java/com/nodist/domain/evaluator/RuleEvaluator.kt`

**Checkpoint**: Camada `domain/` 100% pura e verificada na JVM.

---

## Phase 5: User Story 3 — Privacidade Offline Absoluta e Escopo Mínimo de Permissões (Priority: P1)

**Goal**: Alinhar `PermissionChecker` (com zero warnings de compilação em API 24–37), `InstalledAppsProvider` (escopo mínimo sem `com.nodist`) e o fluxo de onboarding em `com.nodist.ui.onboarding`.

**Independent Test**: Compilar sem warnings em `PermissionChecker.kt`, confirmar ausência de `INTERNET`/`QUERY_ALL_PACKAGES` e validar status de permissões no onboarding em `com.nodist`.

### Implementation for User Story 3

- [X] T018 [P] [US3] Implement `PermissionChecker` verifying `com.nodist.service.NodistAccessibilityService`, `PACKAGE_USAGE_STATS` (eliminating `unsafeCheckOpNoThrow` deprecation warning), and `SYSTEM_ALERT_WINDOW`, plus Android Settings Intent factories in `app/src/main/java/com/nodist/data/system/PermissionChecker.kt`
- [X] T019 [P] [US3] Migrate `InstalledAppsProvider` (`ACTION_MAIN` + `CATEGORY_LAUNCHER`, excluding `com.nodist`, handling `NameNotFoundException` safely) in `app/src/main/java/com/nodist/data/system/InstalledAppsProvider.kt`
- [X] T020 [US3] Migrate `OnboardingViewModel` and `OnboardingScreen` (preserving Stitch design and `nodist_logo`) wired to `PermissionChecker` in `app/src/main/java/com/nodist/ui/onboarding/OnboardingViewModel.kt` and `app/src/main/java/com/nodist/ui/onboarding/OnboardingScreen.kt`

**Checkpoint**: Verificação de permissões limpa e fluxo de privacidade alinhado a `com.nodist`.

---

## Phase 6: User Story 4 — Medição Precisa do Uso Diário e Consolidação Automática à Meia-Noite (Priority: P2)

**Goal**: Alinhar `UsageStatsProvider` (`queryEvents` desde `00:00:00` local) e `DailyResetWorker` / `DailyResetScheduler` (`00:05` local, `ExistingPeriodicWorkPolicy.KEEP`, `@Upsert` idempotente em `daily_usage_summary`).

**Independent Test**: Executar `DailyResetWorkerTest` confirmando consolidação idempotente em `daily_usage_summary` sem duplicidades.

### Tests for User Story 4

- [X] T021 [P] [US4] Migrate instrumented `DailyResetWorkerTest` to verify idempotent double-run consolidation into `daily_usage_summary` in `app/src/androidTest/java/com/nodist/service/DailyResetWorkerTest.kt`

### Implementation for User Story 4

- [X] T022 [P] [US4] Migrate `UsageStatsProvider` (`UsageStatsManager.queryEvents` session reconstruction from local `00:00:00` with pre-midnight lookback clamp, safe `0`/empty fallback when permission revoked) in `app/src/main/java/com/nodist/data/system/UsageStatsProvider.kt`
- [X] T023 [US4] Migrate `DailyResetWorker` and `DailyResetScheduler` (`ExistingPeriodicWorkPolicy.KEEP`, 24h interval aligned to local `00:05`) consolidating `block_events` + `UsageStatsProvider` into `daily_usage_summary` in `app/src/main/java/com/nodist/service/DailyResetWorker.kt` and `app/src/main/java/com/nodist/service/DailyResetScheduler.kt`

**Checkpoint**: Medição diária precisa e consolidação periódica alinhadas em `com.nodist`.

---

## Phase 7: User Story 5 — Resiliência Operacional e Reatividade Contínua na UI (Priority: P2)

**Goal**: Migrar integralmente o tema Google Stitch, componentes compartilhados, telas `apps/`, `rules/`, `dashboard/`, `navigation/` e `MainActivity` para `com.nodist.ui.*` conectados a `di/AppContainer` sem regressão visual.

**Independent Test**: Compilar o APK completo (`com.nodist`), navegar entre Onboarding → Dashboard → Selecionar Apps → Configurar Regras e confirmar reatividade de `StateFlow`, tolerância a apps desinstalados e revalidação de permissões no `ON_RESUME`.

### Implementation for User Story 5

- [X] T024 [P] [US5] Migrate Stitch visual theme (`Color.kt`, `Type.kt`, `Theme.kt`) and shared components (`AppIcon.kt`, `NodistIcons.kt`, `NodistSwitch.kt`) to `app/src/main/java/com/nodist/ui/theme/` and `app/src/main/java/com/nodist/ui/components/`
- [X] T025 [P] [US5] Migrate `AppSelectionViewModel` and `AppSelectionScreen` to `app/src/main/java/com/nodist/ui/apps/AppSelectionViewModel.kt` and `app/src/main/java/com/nodist/ui/apps/AppSelectionScreen.kt`
- [X] T026 [P] [US5] Migrate `AppRuleConfigViewModel` and `AppRuleConfigScreen` to `app/src/main/java/com/nodist/ui/rules/AppRuleConfigViewModel.kt` and `app/src/main/java/com/nodist/ui/rules/AppRuleConfigScreen.kt`
- [X] T027 [P] [US5] Migrate `DashboardViewModel` (combining `PermissionChecker`, `UsageStatsProvider`, `RuleEvaluator`, `InstalledAppsProvider`, and `UsageHistoryRepository`) and `DashboardScreen` to `app/src/main/java/com/nodist/ui/dashboard/DashboardViewModel.kt` and `app/src/main/java/com/nodist/ui/dashboard/DashboardScreen.kt`
- [X] T028 [US5] Migrate `NodistNavGraph` and `MainActivity` wired to `com.nodist.di.AppContainer` in `app/src/main/java/com/nodist/ui/navigation/NodistNavGraph.kt` and `app/src/main/java/com/nodist/MainActivity.kt`

**Checkpoint**: 100% da UI e navegação migradas para `com.nodist` preservando fielmente os protótipos do Google Stitch.

---

## Phase 8: Polish & Cross-Cutting Concerns

**Purpose**: Remover resíduos do pacote antigo `com.example.nodist`, executar auditoria constitucional, validar build/testes sem warnings e confirmar validação no dispositivo físico.

- [X] T029 Delete legacy `app/src/main/java/com/example/`, `app/src/test/java/com/example/`, and `app/src/androidTest/java/com/example/` directories and verify zero remaining `com.example.nodist` references across `app/src/`
- [X] T030 Execute architectural and constitutional audit from `specs/002-core-blocking-architecture/quickstart.md` (zero `example` paths, zero `INTERNET`, zero `android.*` in `domain/`, zero polling loops, `canRetrieveWindowContent="false"`)
- [X] T031 Run `./gradlew testDebugUnitTest assembleDebug compileDebugAndroidTestKotlin` verifying 100% passing JVM unit tests and zero Kotlin compiler warnings
- [ ] T032 Run `./gradlew connectedDebugAndroidTest` on physical Android device (`com.nodist`)
- [ ] T033 Uninstall legacy `com.example.nodist` if present, install `com.nodist`, and validate end-to-end scenarios from `specs/002-core-blocking-architecture/quickstart.md` on physical Android device

---

## Dependencies & Execution Order

### Phase Dependencies

- **Phase 1 (Setup)**: Sem dependências — inicia imediatamente.
- **Phase 2 (Foundational)**: Depende da Phase 1 — **BLOQUEIA** US1–US5.
- **Phase 3–7 (User Stories US1–US5)**: Todas dependem da Phase 2; dentro desta refatoração atômica, `AppContainer` (`T009`) amarra os provedores/serviços de US1–US4 e `MainActivity` (`T028`) amarra toda a navegação, portanto a compilação completa fecha ao fim da Phase 7 + limpeza em `T029`.
- **Phase 8 (Polish)**: Depende de todas as fases anteriores.

### Parallel Opportunities

```text
# Phase 2 em paralelo:
T004 (domain/model/*) | T005 (data/local/entity/*) | T007 (NodistDatabaseTest.kt)

# Phase 4 (Domínio + Testes JVM) em paralelo:
T014 (WeekdayMaskTest + RuleValidatorTest) | T015 (RuleEvaluatorTest) | T016 (RuleValidator.kt)

# Phase 5 & Phase 6 (Provedores de Sistema) em paralelo:
T018 (PermissionChecker.kt) | T019 (InstalledAppsProvider.kt) | T022 (UsageStatsProvider.kt)

# Phase 7 (UI) em paralelo:
T024 (theme + components) | T025 (ui/apps) | T026 (ui/rules) | T027 (ui/dashboard)
```

---

## Implementation Strategy

### Atomic Package Migration (Zero Broken Intermediate Commits)
1. Executar Phases 1 → 7 migrando todos os arquivos para `com.nodist` com os contratos e hardenings da `SPEC 02`.
2. Executar `T029` (remoção do pacote legado `com.example.nodist`) + `T030` (auditoria) + `T031` (`./gradlew testDebugUnitTest assembleDebug compileDebugAndroidTestKotlin` com zero warnings).
3. Validar no Galaxy S23 (`T032`–`T033`) com `com.nodist` limpo.
