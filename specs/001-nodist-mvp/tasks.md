# Tasks: Nodist MVP — Bloqueio de Aplicativos e Controle de Distrações

**Input**: Design documents from `/specs/001-nodist-mvp/`

**Prerequisites**: [plan.md](plan.md) (required), [spec.md](spec.md) (required), [research.md](research.md), [data-model.md](data-model.md), [contracts/domain-and-service-contracts.md](contracts/domain-and-service-contracts.md), [contracts/ui-state-contracts.md](contracts/ui-state-contracts.md), [quickstart.md](quickstart.md)

**Tests**: Testes unitários para a camada `domain/` (`RuleEvaluator`, cálculo de intervalos horários, máscara de dias da semana e debounce) são **obrigatórios antes da integração à camada `ui/`** conforme a Constituição (v1.0.0, Seção 7). Testes instrumentados para Room e `DailyResetWorker` validam idempotência (`SC-005`).

**Portão Constitucional — Design-First (`[GATE: Google Stitch]`)**: Conforme o Princípio V da Constituição, tarefas marcadas com `[GATE: Google Stitch]` (especificação visual `ui-spec`, tema final e telas Jetpack Compose) **NÃO DEVEM** ser iniciadas antes da definição e validação do protótipo visual no **Google Stitch**. Todas as demais tarefas (`data/`, `domain/`, testes JVM, `service/`, ViewModels e infraestrutura) podem ser executadas imediatamente.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Pode rodar em paralelo (arquivos distintos, sem dependência de tarefa incompleta)
- **[Story]**: História de usuário correspondente (`[US1]` a `[US6]`) — omitido nas fases de Setup, Foundational e Polish
- Caminhos exatos de arquivo incluídos em todas as tarefas

## Path Conventions

Projeto Android nativo single-module (`:app`), namespace `com.example.nodist`:
- Código-fonte: `app/src/main/java/com/example/nodist/`
- Recursos/Manifesto: `app/src/main/`
- Testes unitários JVM: `app/src/test/java/com/example/nodist/`
- Testes instrumentados Android: `app/src/androidTest/java/com/example/nodist/`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Configurar dependências mínimas oficiais (Room + KSP, WorkManager, Navigation Compose, Lifecycle ViewModel Compose, Core Library Desugaring), manifesto seguro (sem `INTERNET`) e configuração do serviço de acessibilidade.

- [ ] T001 Add Room, KSP, WorkManager, Navigation Compose, Lifecycle ViewModel/Runtime Compose, Coroutines Test, and `desugar_jdk_libs` versions and library entries in `gradle/libs.versions.toml`
- [ ] T002 Register the KSP plugin in `build.gradle.kts` and configure KSP, `isCoreLibraryDesugaringEnabled = true`, and MVP dependencies (zero Hilt/network/charting libraries) in `app/build.gradle.kts`
- [ ] T003 [P] Create event-only accessibility service config (`typeWindowStateChanged`, `feedbackGeneric`, `notificationTimeout="100"`, `canRetrieveWindowContent="false"`) in `app/src/main/res/xml/accessibility_service_config.xml`
- [ ] T004 [P] Configure `app/src/main/AndroidManifest.xml` with `PACKAGE_USAGE_STATS`, `SYSTEM_ALERT_WINDOW`, `<queries>` for `ACTION_MAIN` + `CATEGORY_LAUNCHER`, `NodistApplication`, `NodistAccessibilityService`, and `BlockActivity` (`singleTask`, `excludeFromRecents="true"`), explicitly omitting `INTERNET` and `QUERY_ALL_PACKAGES`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Núcleo puro de domínio (`domain/` sem imports `android.*`), testes unitários obrigatórios da JVM, banco de dados Room (`nodist.db`), repositórios e contêiner de injeção manual (`AppContainer`).

**⚠️ CRITICAL**: Nenhuma história de usuário pode iniciar implementação antes da conclusão desta fase.

### Pure Domain Models & Core Rule Engine (`domain/` — zero `android.*` imports)

- [ ] T005 [P] Create `BlockReason` (`DAILY_LIMIT`, `SCHEDULE`), `EvaluationResult` (`Allowed`, `Blocked(reason, dailyLimitMinutes?, blockedUntilMinuteOfDay?)`), and `PermissionStatus` (`accessibilityEnabled`, `usageStatsEnabled`, `overlayEnabled`, derived `allGranted`) in `app/src/main/java/com/example/nodist/domain/model/DomainModels.kt`
- [ ] T006 [P] Create `WeekdayMask` value model (`bits: Int`, valid range `1..127`, constants `SUNDAY = 1 shl 0` through `SATURDAY = 1 shl 6`, `contains(DayOfWeek)`, `withDay(DayOfWeek, Boolean)`, `isValid()`) in `app/src/main/java/com/example/nodist/domain/model/WeekdayMask.kt`
- [ ] T007 [P] Create `ScheduleRule` (`id`, `startMinuteOfDay: 0..1439`, `endMinuteOfDay: 0..1439`, `daysOfWeek: WeekdayMask`, `isEnabled`) and `MonitoredAppRules` (`packageName`, `appName`, `isMonitoringEnabled`, `dailyLimitMinutes: Int?`, `schedules`) in `app/src/main/java/com/example/nodist/domain/model/MonitoredAppRules.kt`
- [ ] T008 [P] Write JVM unit tests for `WeekdayMask` (all 7 days, bitmask boundaries `0`, `1..127`, `128`, toggling days) in `app/src/test/java/com/example/nodist/domain/WeekdayMaskTest.kt`
- [ ] T009 [P] Write JVM unit tests for `RuleValidator` (daily limit `null` or `1..1440`, rejecting `0`/`-1`/`1441`; schedule `start in 0..1439`, `end in 0..1439`, `start != end`, `daysOfWeekMask in 1..127`) in `app/src/test/java/com/example/nodist/domain/RuleValidatorTest.kt`
- [ ] T010 Implement `RuleValidator` enforcing daily limit (`null` or `1..1440`), schedule bounds (`0..1439`, `startMinuteOfDay != endMinuteOfDay`), and valid `WeekdayMask` (`1..127`) in `app/src/main/java/com/example/nodist/domain/RuleValidator.kt`
- [ ] T011 Write core JVM unit tests for `RuleEvaluator` (monitoring disabled -> `Allowed`, daily limit not reached vs `usage >= limit` -> `DAILY_LIMIT`, same-day schedule active/inactive and day matching) in `app/src/test/java/com/example/nodist/domain/RuleEvaluatorTest.kt`
- [ ] T012 Implement pure JVM `RuleEvaluator` (`evaluate` and `isScheduleActive` with logical OR combination, `DAILY_LIMIT` priority over `SCHEDULE`, and furthest end-time selection for overlapping schedules) in `app/src/main/java/com/example/nodist/domain/RuleEvaluator.kt`

### Local Database (`data/local/`) & Core Repositories (`data/repository/`)

- [ ] T013 [P] Create `MonitoredAppEntity` (`tableName = "monitored_apps"`, PK `package_name` non-empty, `app_name` NOT NULL, `is_monitoring_enabled` default `true`, nullable `daily_limit_minutes` `1..1440`, `created_at_epoch_ms`, `updated_at_epoch_ms`) in `app/src/main/java/com/example/nodist/data/local/entity/MonitoredAppEntity.kt`
- [ ] T014 [P] Create `ScheduleRuleEntity` (`tableName = "schedule_rules"`, autoGenerate PK `id`, FK `package_name -> monitored_apps(package_name) ON DELETE CASCADE` indexed, `start_minute_of_day` `0..1439`, `end_minute_of_day` `0..1439`, `days_of_week_mask` `1..127`, `is_enabled` default `true`) in `app/src/main/java/com/example/nodist/data/local/entity/ScheduleRuleEntity.kt`
- [ ] T015 [P] Create `BlockedAttemptEntity` (`tableName = "blocked_attempts"`, autoGenerate PK `id`, indexed `package_name` without cascade delete, indexed `timestamp_epoch_ms`, composite index `(package_name, timestamp_epoch_ms)`, `reason` `"DAILY_LIMIT" | "SCHEDULE"`) in `app/src/main/java/com/example/nodist/data/local/entity/BlockedAttemptEntity.kt`
- [ ] T016 [P] Create `DailyUsageSummaryEntity` (`tableName = "daily_usage_summaries"`, composite PK `(date_iso, package_name)` with `date_iso` `YYYY-MM-DD`, `total_usage_minutes >= 0`, `blocked_attempts_count >= 0`) in `app/src/main/java/com/example/nodist/data/local/entity/DailyUsageSummaryEntity.kt`
- [ ] T017 Create Room DAOs (`MonitoredAppDao` with `@Transaction` `MonitoredAppWithSchedules` Flow, `ScheduleRuleDao`, `BlockedAttemptDao` with today count Flow and range count, `DailyUsageSummaryDao` with idempotent `@Upsert`) and `NodistDatabase` (`nodist.db`, version `1`) in `app/src/main/java/com/example/nodist/data/local/NodistDatabase.kt` and `app/src/main/java/com/example/nodist/data/local/dao/`
- [ ] T018 [P] Write Room instrumented tests verifying `ON DELETE CASCADE` on `schedule_rules`, non-cascading `blocked_attempts`, today's count query, and zero-duplicate `@Upsert` on `daily_usage_summaries` in `app/src/androidTest/java/com/example/nodist/data/NodistDatabaseTest.kt`
- [ ] T019 Create `MonitoredAppRepository`, `UsageHistoryRepository`, manual DI `AppContainer`, and `NodistApplication` wiring in `app/src/main/java/com/example/nodist/data/repository/MonitoredAppRepository.kt`, `app/src/main/java/com/example/nodist/data/repository/UsageHistoryRepository.kt`, `app/src/main/java/com/example/nodist/AppContainer.kt`, and `app/src/main/java/com/example/nodist/NodistApplication.kt`

**Checkpoint**: Fundação pronta — `./gradlew testDebugUnitTest` passa 100% no domínio puro e o banco Room está operacional. As histórias de usuário podem avançar.

---

## Phase 3: User Story 1 — Onboarding e Ativação das Permissões Obrigatórias (Priority: P1) 🎯 MVP

**Goal**: Guiar o usuário na ativação das 3 permissões críticas do Android (Acessibilidade, Acesso ao Uso e Sobreposição), atualizar status automaticamente no `ON_RESUME` sem reiniciar o app e liberar a proteção completa apenas quando todas estiverem concedidas.

**Independent Test**: Instalar em aparelho sem permissões concedidas, abrir o Nodist, conceder cada permissão pelos atalhos diretos nas configurações do sistema, retornar ao app confirmando atualização instantânea de `Pendente` -> `Concedida` e validar bloqueio do avanço até todas estarem ativas.

### Implementation for User Story 1

- [ ] T020 [P] [US1] Implement `PermissionMonitor` checking Accessibility (`Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES` for `NodistAccessibilityService`), Usage Access (`AppOpsManager.OPSTR_GET_USAGE_STATS`), and Overlay (`Settings.canDrawOverlays`), plus direct Android Settings `Intent` factories in `app/src/main/java/com/example/nodist/data/system/PermissionMonitor.kt`
- [ ] T021 [US1] Wire `PermissionMonitor` into `AppContainer` in `app/src/main/java/com/example/nodist/AppContainer.kt`
- [ ] T022 [US1] Implement `OnboardingViewModel` exposing `StateFlow<OnboardingUiState>` with `onRefreshPermissions()` and `canCompleteOnboarding` check (`permissionStatus.allGranted`) in `app/src/main/java/com/example/nodist/ui/onboarding/OnboardingViewModel.kt`
- [ ] T023 [US1] `[GATE: Google Stitch]` Implement `OnboardingScreen` displaying the 3 permissions (`Pendente`/`Concedida`), direct system settings buttons, automatic `Lifecycle.Event.ON_RESUME` refresh, and completion button gated by `canCompleteOnboarding` in `app/src/main/java/com/example/nodist/ui/onboarding/OnboardingScreen.kt`
- [ ] T024 [US1] `[GATE: Google Stitch]` Create `NodistNavGraph` with start destination logic (`onboarding` when `!allGranted`, `dashboard` when `allGranted`) and update `MainActivity` to host it in `app/src/main/java/com/example/nodist/ui/navigation/NodistNavGraph.kt` and `app/src/main/java/com/example/nodist/MainActivity.kt`

**Checkpoint**: User Story 1 funcional e testável de forma independente no dispositivo físico.

---

## Phase 4: User Story 2 — Seleção de Aplicativos Monitorados e Limite Diário de Uso (Priority: P1)

**Goal**: Permitir listar apps instalados com *launcher intent* (excluindo o próprio Nodist), buscar em tempo real (case-insensitive), ativar/desativar monitoramento com persistência imediata e configurar/alterar/remover limites diários em minutos lendo uso real desde `00:00:00` local.

**Independent Test**: Abrir a lista de apps instalados, confirmar ausência do Nodist e processos internos, filtrar pela busca, ativar um app, definir/alterar/remover limite diário (preset e customizado `1..1440`) e verificar persistência imediata no banco local.

### Implementation for User Story 2

- [ ] T025 [P] [US2] Implement `InstalledAppsProvider` querying `ACTION_MAIN` + `CATEGORY_LAUNCHER` via `PackageManager.queryIntentActivities`, filtering out `context.packageName`, sorting alphabetically by label, and safely handling `NameNotFoundException` in `isAppInstalled()` in `app/src/main/java/com/example/nodist/data/system/InstalledAppsProvider.kt`
- [ ] T026 [P] [US2] Implement `UsageStatsReader` reconstructing foreground sessions via `UsageStatsManager.queryEvents` on `Dispatchers.IO` from local `00:00:00` (with pre-midnight lookback clamp) for `getTodayUsageMinutes`, `getTodayUsageMinutesBatch`, and `getUsageMinutesForDate`, safely returning `0`/empty map if `PACKAGE_USAGE_STATS` is revoked in `app/src/main/java/com/example/nodist/data/system/UsageStatsReader.kt`
- [ ] T027 [US2] Wire `InstalledAppsProvider` and `UsageStatsReader` into `AppContainer` in `app/src/main/java/com/example/nodist/AppContainer.kt`
- [ ] T028 [P] [US2] Implement `AppSelectionViewModel` exposing `StateFlow<AppSelectionUiState>` with real-time case-insensitive search filtering and immediate `onToggleAppMonitoring` persistence (rejecting `com.example.nodist`) in `app/src/main/java/com/example/nodist/ui/appselection/AppSelectionViewModel.kt`
- [ ] T029 [P] [US2] Implement `AppRuleConfigViewModel` exposing `StateFlow<AppRuleConfigUiState>` supporting daily limit presets (`15`, `30`, `45`, `60`), custom integer validation (`1..1440` via `RuleValidator`), limit removal (`null`), and monitoring toggle in `app/src/main/java/com/example/nodist/ui/rules/AppRuleConfigViewModel.kt`
- [ ] T030 [US2] `[GATE: Google Stitch]` Implement `AppSelectionScreen` with real app icons/names, search bar, and per-app monitoring switches in `app/src/main/java/com/example/nodist/ui/appselection/AppSelectionScreen.kt`
- [ ] T031 [US2] `[GATE: Google Stitch]` Implement `AppRuleConfigScreen` (daily limit presets, custom minutes input with validation feedback, remove limit option) and register `app_selection` and `app_rules/{packageName}` routes in `app/src/main/java/com/example/nodist/ui/rules/AppRuleConfigScreen.kt` and `app/src/main/java/com/example/nodist/ui/navigation/NodistNavGraph.kt`

**Checkpoint**: User Stories 1 e 2 funcionais — usuário concede permissões, seleciona apps e define limites diários persistidos no Room.

---

## Phase 5: User Story 3 — Interceptação Imediata e Tela de Bloqueio (Priority: P1)

**Goal**: Interceptar em `< 300 ms` a abertura de qualquer aplicativo monitorado que violou uma regra ativa usando exclusivamente eventos `TYPE_WINDOW_STATE_CHANGED` + cache em memória via `Flow`, exibir a tela de bloqueio minimalista redirecionando Voltar/botão principal para a tela inicial do Android e registrar exatamente 1 tentativa bloqueada com debounce de 5 segundos.

**Independent Test**: Configurar um limite diário já atingido em um app real (ex.: Instagram/TikTok), abrir o app pela tela inicial do aparelho e validar exibição imediata da `BlockActivity`, retorno à Home tanto pelo botão principal quanto pelo gesto Voltar, e incremento único de `blocked_attempts` no banco local.

### Tests for User Story 3 (Obrigatório — Camada `domain/`)

- [ ] T032 [P] [US3] Write JVM unit tests for `BlockAttemptDebouncer` (first event recorded, duplicate within 5000ms suppressed, event at/after 5000ms recorded, independent per-package windows) in `app/src/test/java/com/example/nodist/domain/BlockAttemptDebouncerTest.kt`

### Implementation for User Story 3

- [ ] T033 [US3] Implement pure JVM `BlockAttemptDebouncer` (default `windowMillis = 5_000L`, thread-safe per-package map, zero `android.*` imports) in `app/src/main/java/com/example/nodist/domain/BlockAttemptDebouncer.kt`
- [ ] T034 [US3] Implement `NodistAccessibilityService` subscribing reactively to `MonitoredAppRepository.observeEnabledAppsWithRules()` into an in-memory `AtomicReference<Map<String, MonitoredAppRules>>`, handling `TYPE_WINDOW_STATE_CHANGED` with zero polling, skipping `UsageStatsReader` when `dailyLimitMinutes == null`, launching `BlockActivity` with `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TOP | FLAG_ACTIVITY_NO_ANIMATION`, and recording debounced `BlockedAttemptEntity` asynchronously on `Dispatchers.IO` in `app/src/main/java/com/example/nodist/service/NodistAccessibilityService.kt`
- [ ] T035 [US3] Implement `BlockActivity` parsing `BlockScreenArgs` extras (`packageName`, `appName`, `reason`, `dailyLimitMinutes`, `blockedUntilMinuteOfDay`), disabling transition animations, and routing both `onReturnHome()` and system Back press/gesture to `Intent(ACTION_MAIN).addCategory(CATEGORY_HOME)` + `finish()` in `app/src/main/java/com/example/nodist/ui/block/BlockActivity.kt`
- [ ] T036 [US3] `[GATE: Google Stitch]` Implement low-stimulus `BlockScreen` displaying Nodist brand identity, blocked app name, objective reason (*"Limite diário de X min atingido"* / *"Bloqueado até HH:MM"*), and primary **"Voltar para o início"** button in `app/src/main/java/com/example/nodist/ui/block/BlockScreen.kt`
- [ ] T037 [US3] Wire `BlockAttemptDebouncer` into `AppContainer` and connect `BlockScreen` inside `BlockActivity` in `app/src/main/java/com/example/nodist/AppContainer.kt` and `app/src/main/java/com/example/nodist/ui/block/BlockActivity.kt`

**Checkpoint**: MVP Core de proteção completo (US1 + US2 + US3) — bloqueio real em dispositivo físico validável com zero *polling*!

---

## Phase 6: User Story 4 — Regras de Intervalo de Horário e Agendamento Semanal (Priority: P2)

**Goal**: Permitir cadastrar, editar, ativar/desativar e excluir múltiplos intervalos de horário por app (com dias da semana de Domingo a Sábado), avaliando corretamente intervalos diurnos, noturnos que cruzam meia-noite (incluindo virada de semana) e lógica `OU` com prioridade para `DAILY_LIMIT`.

**Independent Test**: Cadastrar intervalo diurno e intervalo noturno (`22:00`–`07:00`) em um app monitorado, validar testes JVM de virada de meia-noite e virada de semana, e testar no dispositivo físico o bloqueio apenas nos dias e horários ativos.

### Tests for User Story 4 (Obrigatório — Camada `domain/`)

- [ ] T038 [US4] Expand `RuleEvaluatorTest` with exhaustive JVM tests for overnight midnight-crossing intervals (`22:00`–`07:00`: Friday `23:15` blocked, Saturday `06:30` blocked, Saturday `07:00` allowed, Saturday -> Sunday weekend rollover), disabled schedules, multiple overlapping schedules returning furthest end time, and OR combination prioritizing `DAILY_LIMIT` over `SCHEDULE` in `app/src/test/java/com/example/nodist/domain/RuleEvaluatorTest.kt`

### Implementation for User Story 4

- [ ] T039 [US4] Add schedule CRUD methods (`addSchedule`, `updateSchedule`, `setScheduleEnabled`, `deleteSchedule`) validating `startMinuteOfDay in 0..1439`, `endMinuteOfDay in 0..1439`, `start != end`, and `daysOfWeekMask in 1..127` in `app/src/main/java/com/example/nodist/data/repository/MonitoredAppRepository.kt`
- [ ] T040 [US4] Extend `AppRuleConfigViewModel` with `onAddSchedule`, `onUpdateSchedule`, `onToggleSchedule`, and `onDeleteSchedule` handlers and validation error state in `app/src/main/java/com/example/nodist/ui/rules/AppRuleConfigViewModel.kt`
- [ ] T041 [US4] `[GATE: Google Stitch]` Add schedule rules list and create/edit dialog/sheet (`HH:MM` start/end time pickers, multi-select Dom–Sáb weekday chips, active switch, delete action) to `app/src/main/java/com/example/nodist/ui/rules/AppRuleConfigScreen.kt`

**Checkpoint**: User Story 4 completa — intervalos diurnos e noturnos refletem instantaneamente no cache do `NodistAccessibilityService`.

---

## Phase 7: User Story 5 — Dashboard Essencial de Acompanhamento Diário (Priority: P2)

**Goal**: Apresentar no Dashboard o status geral da proteção (`Ativo` / `Atenção necessária` com alerta discreto se alguma permissão foi revogada), o destaque **Tentativas Evitadas Hoje**, o **Tempo Total Hoje** e a lista de aplicativos monitorados (com progresso apenas quando houver limite diário, selo de bloqueio ativo, tolerância a apps desinstalados e navegação para regras).

**Independent Test**: Abrir o Dashboard após acionar bloqueios em apps com e sem limite diário (e após revogar uma permissão ou desinstalar um app secundário) validando todos os indicadores, atualização reativa do contador de tentativas, ausência de barra quebrada em apps só com horário e ausência de travamento.

### Implementation for User Story 5

- [ ] T042 [US5] Implement `DashboardViewModel` combining `PermissionMonitor`, reactive `UsageHistoryRepository.observeAvoidedAttemptsToday()` Flow, `MonitoredAppRepository.observeEnabledAppsWithRules()`, `UsageStatsReader.getTodayUsageMinutesBatch()`, `RuleEvaluator` active status calculation, and `InstalledAppsProvider.isAppInstalled()` filtering (handling uninstalled apps gracefully per `FR-019`) in `app/src/main/java/com/example/nodist/ui/dashboard/DashboardViewModel.kt`
- [ ] T043 [US5] `[GATE: Google Stitch]` Implement `DashboardScreen` showing protection status (`Ativo` / `Atenção necessária` + discreet revoked-permission alert with shortcut), **Tentativas Evitadas Hoje**, **Tempo Total Hoje**, monitored app list (icon, name, usage vs daily limit with progress bar only when `dailyLimitMinutes != null`, active block badge, tap to open rules), empty state CTA, and `ON_RESUME` refresh in `app/src/main/java/com/example/nodist/ui/dashboard/DashboardScreen.kt`
- [ ] T044 [US5] `[GATE: Google Stitch]` Connect `DashboardScreen` route, permission alert shortcut to `onboarding`, FAB/CTA to `app_selection`, and item click to `app_rules/{packageName}` in `app/src/main/java/com/example/nodist/ui/navigation/NodistNavGraph.kt`

**Checkpoint**: User Story 5 completa — ciclo completo de uso diário visível e interativo no Dashboard.

---

## Phase 8: User Story 6 — Consolidação Diária do Histórico Local (Priority: P3)

**Goal**: Consolidar automaticamente à meia-noite (`00:05` local) via `WorkManager` (respeitando modo *Doze* e reinicializações) o total de minutos usados e tentativas evitadas do dia anterior por aplicativo monitorado sem duplicidades na chave composta `(date_iso, package_name)`.

**Independent Test**: Executar `DailyResetWorkerTest` rodando o worker duas vezes consecutivas para a mesma data e confirmar exatamente 1 registro por `(date_iso, package_name)` em `daily_usage_summaries` com valores corretos.

### Tests for User Story 6

- [ ] T045 [P] [US6] Write instrumented test using `TestListenableWorkerBuilder` running `DailyResetWorker` twice for the same date and asserting zero duplicate rows and accurate `total_usage_minutes` and `blocked_attempts_count` in `app/src/androidTest/java/com/example/nodist/service/DailyResetWorkerTest.kt`

### Implementation for User Story 6

- [ ] T046 [US6] Implement `DailyResetWorker` (`CoroutineWorker`) consolidating `LocalDate.now().minusDays(1)` across all monitored apps and any packages with blocked attempts yesterday via `UsageStatsReader.getUsageMinutesForDate` + `BlockedAttemptDao.countForPackageInRange` and persisting via idempotent `@Upsert` in `app/src/main/java/com/example/nodist/service/DailyResetWorker.kt`
- [ ] T047 [US6] Implement `DailyResetScheduler` computing initial delay to next local `00:05` and enqueuing 24-hour `PeriodicWorkRequest` (`"nodist_daily_consolidation"`, `ExistingPeriodicWorkPolicy.KEEP`) in `app/src/main/java/com/example/nodist/service/DailyResetScheduler.kt`
- [ ] T048 [US6] Invoke `DailyResetScheduler.schedule(this)` inside `NodistApplication.onCreate()` in `app/src/main/java/com/example/nodist/NodistApplication.kt`

**Checkpoint**: Todas as 6 histórias de usuário (RF-01 a RF-07) implementadas e testáveis de forma independente.

---

## Phase 9: Polish & Cross-Cutting Concerns

**Purpose**: Identidade visual final validada no Google Stitch, auditoria constitucional rigorosa, execução completa de testes automatizados e validação final em dispositivo Android físico.

- [ ] T049 [P] `[GATE: Google Stitch]` Apply final Nodist brand visual tokens (colorful pill + padlock identity, max 3 accent colors harmonized with sober dark base) in `app/src/main/java/com/example/nodist/ui/theme/Color.kt`, `app/src/main/java/com/example/nodist/ui/theme/Theme.kt`, and `app/src/main/java/com/example/nodist/ui/theme/Type.kt`
- [ ] T050 Perform constitutional compliance audit verifying: zero `INTERNET` permission in `app/src/main/AndroidManifest.xml`, zero `android.*` imports under `app/src/main/java/com/example/nodist/domain/`, zero polling loops in `app/src/main/`, and zero Phase 2 features
- [ ] T051 Run full JVM unit tests and debug APK build (`./gradlew testDebugUnitTest assembleDebug`) ensuring 100% green tests and clean compilation
- [ ] T052 Run instrumented Room and `DailyResetWorker` tests (`./gradlew connectedDebugAndroidTest`) on physical Android device
- [ ] T053 Execute end-to-end physical Android device validation (Scenarios A–F in `specs/001-nodist-mvp/quickstart.md`: onboarding < 2 min, Instagram/TikTok interception < 300ms, Home redirect on Back, overnight/daytime schedules, screen lock/unlock, device reboot, permission revocation alert, and uninstalled app resilience)

---

## Dependencies & Execution Order

### Phase Dependencies

- **Phase 1 (Setup)**: Sem dependências — iniciar imediatamente.
- **Phase 2 (Foundational)**: Depende da Phase 1 — **BLOQUEIA** todas as histórias de usuário.
- **Phase 3–8 (User Stories US1–US6)**: Todas dependem da conclusão da Phase 2.
  - **US1 (P1)**, **US2 (P1)**, **US3 (P1)** formam o núcleo mínimo funcional do MVP.
  - **US4 (P2)** depende de `AppRuleConfigViewModel` / `AppRuleConfigScreen` introduzidos na US2.
  - **US5 (P2)** integra dados de US1 (`PermissionMonitor`), US2 (`InstalledAppsProvider`, `UsageStatsReader`) e US3 (`blocked_attempts`).
  - **US6 (P3)** depende de `UsageStatsReader` (US2) e `NodistDatabase` (Phase 2), podendo ser construída em paralelo a US3/US4/US5.
- **Phase 9 (Polish)**: Depende da conclusão de todas as histórias do MVP e da validação visual no **Google Stitch**.

### Design-First Execution Split (Constitution Principle V)

1. **Trilha Imediata (Sem bloqueio visual):** Phase 1 (`T001`–`T004`) -> Phase 2 (`T005`–`T019`) -> Camadas não-visuais de US1–US6 (`T020`–`T022`, `T025`–`T029`, `T032`–`T035`, `T038`–`T040`, `T042`, `T045`–`T048`). Ao final desta trilha, 100% do banco Room, `RuleEvaluator` + testes JVM, `UsageStatsReader`, `PermissionMonitor`, `InstalledAppsProvider`, `NodistAccessibilityService`, `DailyResetWorker` e todos os ViewModels estarão prontos e testados!
2. **Trilha UI (Após validação no Google Stitch):** `T049` (tema) + `T023`–`T024`, `T030`–`T031`, `T036`–`T037`, `T041`, `T043`–`T044` -> validação final `T050`–`T053`.

---

## Parallel Opportunities & Examples

### Phase 2 (Foundational) — Execução Paralela
```text
# Modelos de domínio puro em paralelo:
T005 (DomainModels.kt) | T006 (WeekdayMask.kt) | T007 (MonitoredAppRules.kt)

# Testes unitários JVM em paralelo:
T008 (WeekdayMaskTest.kt) | T009 (RuleValidatorTest.kt)

# Entidades Room em paralelo:
T013 (MonitoredAppEntity.kt) | T014 (ScheduleRuleEntity.kt) | T015 (BlockedAttemptEntity.kt) | T016 (DailyUsageSummaryEntity.kt)
```

### User Story 2 — Execução Paralela
```text
# Provedores de sistema em paralelo:
T025 (InstalledAppsProvider.kt) | T026 (UsageStatsReader.kt)

# ViewModels independentes em paralelo (após T027):
T028 (AppSelectionViewModel.kt) | T029 (AppRuleConfigViewModel.kt)
```

---

## Implementation Strategy

### MVP Incremental Delivery
1. **Milestone 1 (Core Engine & Data — Sem UI):** Concluir Phases 1–2 + camada não-visual de US1–US6 (`./gradlew testDebugUnitTest` 100% verde).
2. **Milestone 2 (Google Stitch Sign-off):** Validar protótipo visual do Nodist no **Google Stitch** e destravar as tarefas `[GATE: Google Stitch]`.
3. **Milestone 3 (MVP Core Funcional — US1 + US2 + US3):** Entregar onboarding de permissões, seleção de apps + limite diário e interceptação `< 300 ms` com `BlockActivity` no aparelho físico.
4. **Milestone 4 (MVP Completo — US4 + US5 + US6 + Polish):** Adicionar intervalos de horário, Dashboard completo, `DailyResetWorker` e executar a auditoria final (`T050`–`T053`).

---

## Notes

- Tarefas `[P]` operam em arquivos distintos e sem dependência entre si.
- Todas as regras de validação de `data-model.md` (`daily_limit_minutes in 1..1440`, `start != end`, `0..1439`, `days_of_week_mask in 1..127`, PK composta `(date_iso, package_name)`, exclusão de `com.example.nodist`) estão explicitamente embutidas nas descrições das tarefas.
- Commits pequenos e descritivos a cada tarefa ou grupo lógico, conforme Seção 7 da Constituição.
