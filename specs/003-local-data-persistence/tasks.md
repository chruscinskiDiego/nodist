# Tasks: Modelo de Dados e Persistência (`SPEC 03` — Room / SQLite)

**Input**: Design documents from `/specs/003-local-data-persistence/`

**Prerequisites**: [plan.md](plan.md) (required), [spec.md](spec.md) (required), [research.md](research.md), [data-model.md](data-model.md), [contracts/dao-and-repository-contracts.md](contracts/dao-and-repository-contracts.md), [quickstart.md](quickstart.md)

**Tests**: `DayOfWeekMaskTest` (JVM puro), `NodistDatabaseTest` (7 cenários Room in-memory da Seção 12.1) e `DailyResetWorkerTest` (consolidação idempotente + retenção 90 dias) são obrigatórios conforme a `SPEC 03` e a Constituição (v1.0.0).

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Pode rodar em paralelo (arquivos distintos, sem dependência de tarefa incompleta)
- **[Story]**: História de usuário correspondente (`[US1]` a `[US4]`) — omitido em Setup, Foundational e Polish
- Caminhos exatos de arquivo incluídos em todas as tarefas

## Path Conventions

Projeto Android nativo single-module (`:app`), pacote `com.nodist`:
- Camada de dados local: `app/src/main/java/com/nodist/data/local/`
- Schemas Room exportados: `app/schemas/com.nodist.data.local.NodistDatabase/`
- Testes JVM: `app/src/test/java/com/nodist/`
- Testes instrumentados: `app/src/androidTest/java/com/nodist/`

---

## Phase 1: Setup (KSP Schema Export & TypeConverter)

**Purpose**: Habilitar exportação versionada de schema Room via KSP e criar o conversor explícito `BlockReason <-> String`.

- [X] T001 Configure `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` in `app/build.gradle.kts`
- [X] T002 [P] Create `NodistTypeConverters` converting `BlockReason` to/from `String` via `.name` and `BlockReason.valueOf` in `app/src/main/java/com/nodist/data/local/converter/NodistTypeConverters.kt`

---

## Phase 2: Foundational (Aligned Entities, Auxiliary Models & `NodistDatabase`)

**Purpose**: Alinhar as 4 entidades Room, FKs `ON DELETE CASCADE`, 5 índices nomeados, modelos auxiliares de leitura e `NodistDatabase` (`exportSchema = true`).

**⚠️ CRITICAL**: Todas as histórias de usuário dependem deste schema unificado.

- [X] T003 [P] Create `ManagedAppEntity` (`tableName = "managed_apps"`, PK `package_name` non-empty, `app_name` NOT NULL, nullable `daily_limit_minutes` `1..1440`, `is_active` NOT NULL default `true`, `created_at` epoch ms UTC, index `index_managed_apps_is_active` on `(is_active)`) in `app/src/main/java/com/nodist/data/local/entity/ManagedAppEntity.kt` and delete obsolete `app/src/main/java/com/nodist/data/local/entity/MonitoredAppEntity.kt`
- [X] T004 [P] Update `BlockScheduleEntity` (`tableName = "block_schedules"`, FK `package_name -> managed_apps(package_name) ON DELETE CASCADE`, composite index `index_block_schedules_package_name_is_enabled` on `(package_name, is_enabled)`, `start_minute_of_day` `0..1439`, `end_minute_of_day` `0..1439`, `days_of_week_mask` `1..127`, `is_enabled` default `true`) in `app/src/main/java/com/nodist/data/local/entity/BlockScheduleEntity.kt`
- [X] T005 [P] Update `BlockEventEntity` (`tableName = "block_events"`, FK `package_name -> managed_apps(package_name) ON DELETE CASCADE`, `timestamp` epoch ms UTC, `reason: BlockReason`, indices `index_block_events_package_name_timestamp` on `(package_name, timestamp)` and `index_block_events_timestamp` on `(timestamp)`) in `app/src/main/java/com/nodist/data/local/entity/BlockEventEntity.kt`
- [X] T006 [P] Update `DailyUsageSummaryEntity` (`tableName = "daily_usage_summary"`, composite PK `(date, package_name)`, FK `package_name -> managed_apps(package_name) ON DELETE CASCADE`, index `index_daily_usage_summary_package_name` on `(package_name)`, `total_usage_minutes >= 0`, `blocked_attempts >= 0`) in `app/src/main/java/com/nodist/data/local/entity/DailyUsageSummaryEntity.kt`
- [X] T007 [P] Create auxiliary read models `ManagedAppWithSchedules` (`@Embedded` + `@Relation`) and `PackageBlockCount` (`package_name`, `blocked_count`) in `app/src/main/java/com/nodist/data/local/model/ManagedAppWithSchedules.kt` and `app/src/main/java/com/nodist/data/local/model/PackageBlockCount.kt`
- [X] T008 Update `NodistDatabase` (`version = 1`, `exportSchema = true`, `@TypeConverters(NodistTypeConverters::class)`, registering the 4 aligned entities and `managedAppDao()`, without `fallbackToDestructiveMigration()`) in `app/src/main/java/com/nodist/data/local/NodistDatabase.kt`

**Checkpoint**: Schema v1 alinhado e pronto para DAOs, repositórios e exportação JSON.

---

## Phase 3: User Story 1 — Persistência Local Confiável de Aplicativos e Regras (Priority: P1) 🎯 MVP

**Goal**: Garantir persistência íntegra em `managed_apps` e `block_schedules`, desativação não-destrutiva (`is_active = 0`), validação pré-persistência e filtragem de `schedules.filter { it.isEnabled }` ao alimentar o cache do `NodistAccessibilityService`.

**Independent Test**: Executar `DayOfWeekMaskTest` (JVM) e validar CRUD de aplicativos/intervalos com preservação ao desativar e filtragem apenas de regras habilitadas no cache de proteção.

### Tests for User Story 1

- [X] T009 [P] [US1] Create pure Kotlin `DayOfWeekMaskTest` verifying `Seg–Sex = 62`, `Fim de semana = 65`, `Todos os dias = 127`, `java.time.DayOfWeek` mapping (`SUNDAY -> 1`..`SATURDAY -> 64`), and validity bounds `1..127` in `app/src/test/java/com/nodist/domain/DayOfWeekMaskTest.kt` and remove obsolete `app/src/test/java/com/nodist/domain/WeekdayMaskTest.kt`

### Implementation for User Story 1

- [X] T010 [P] [US1] Create `ManagedAppDao` implementing all 11 SPEC 03 Section 7.1 methods (`observeAll`, `observeActiveApps`, `observeActiveAppsWithSchedules`, `observeByPackage`, `getByPackage`, `getActiveApps`, `getAll`, `upsert`, `setActive`, `updateDailyLimit`, `deleteByPackage`) in `app/src/main/java/com/nodist/data/local/dao/ManagedAppDao.kt` and delete obsolete `app/src/main/java/com/nodist/data/local/dao/MonitoredAppDao.kt`
- [X] T011 [P] [US1] Update `BlockScheduleDao` implementing all 5 SPEC 03 Section 7.2 methods (`observeByPackage`, `getEnabledByPackage`, `upsert`, `setEnabled`, `deleteById`) in `app/src/main/java/com/nodist/data/local/dao/BlockScheduleDao.kt`
- [X] T012 [US1] Update `MonitoredAppRepository` and `AppContainer` to use `ManagedAppDao`, non-destructive `setActive(false)` on disable, `deleteManagedApp` cascade delete, and `observeActiveAppsForProtection()` filtering `schedules.filter { it.isEnabled }` in `app/src/main/java/com/nodist/data/repository/MonitoredAppRepository.kt` and `app/src/main/java/com/nodist/di/AppContainer.kt`
- [X] T013 [US1] Update `NodistAccessibilityService` to collect `monitoredAppRepository.observeActiveAppsForProtection()` into its in-memory `O(1)` cache in `app/src/main/java/com/nodist/service/NodistAccessibilityService.kt`

**Checkpoint**: User Story 1 completa — persistência de apps/regras alinhada e cache ativo filtrando regras pausadas.

---

## Phase 4: User Story 2 — Contagem Precisa de Tentativas Evitadas e Consultas Agrupadas (Priority: P1)

**Goal**: Garantir janelas semi-abertas `[startMillis, endMillis)`, persistência fortemente tipada de `BlockReason` e contagens agrupadas por aplicativo (`PackageBlockCount`) em consulta única sem N+1.

**Independent Test**: Validar `BlockEventDao` em janelas `[startMillis, endMillis)` (testando bordas exatas) e `observeCountsGroupedByPackageInRange` retornando totais agrupados em 1 única query.

### Implementation for User Story 2

- [X] T014 [P] [US2] Update `BlockEventDao` with all 7 SPEC 03 Section 7.3 methods (`insert`, `observeCountInRange`, `observeCountByPackageInRange`, `observeCountsGroupedByPackageInRange`, `getPackagesWithEventsInRange`, `getCountByPackageInRange`, `deleteOlderThan`) enforcing semi-open `[startMillis, endMillis)` in `app/src/main/java/com/nodist/data/local/dao/BlockEventDao.kt`
- [X] T015 [US2] Update `UsageHistoryRepository` to store typed `BlockReason` in `BlockEventEntity` and expose `observeAvoidedAttemptsGroupedForDate` (`PackageBlockCount` map) and `observeAvoidedAttemptsForPackageOnDate` in `app/src/main/java/com/nodist/data/repository/UsageHistoryRepository.kt`

**Checkpoint**: User Story 2 completa — consultas reativas de bloqueios exatas na virada de dia e livres de N+1.

---

## Phase 5: User Story 3 — Consolidação Diária Idempotente e Retenção Enxuta de 90 Dias (Priority: P2)

**Goal**: Consolidar o dia anterior para a união de apps ativos + apps com eventos ontem via `@Upsert` idempotente em `daily_usage_summary` e remover `block_events` com mais de 90 dias somente após confirmação da consolidação.

**Independent Test**: Executar `DailyResetWorkerTest` verificando consolidação idempotente para apps ativos e desativados no dia anterior + remoção de eventos com > 90 dias preservando eventos recentes e todos os resumos.

### Implementation for User Story 3

- [X] T016 [P] [US3] Update `DailyUsageSummaryDao` with all 5 SPEC 03 Section 7.4 methods (`upsert`, `upsertAll`, `observeByDateRange`, `observeByPackageInRange`, `getByDate`) in `app/src/main/java/com/nodist/data/local/dao/DailyUsageSummaryDao.kt`
- [X] T017 [US3] Add ISO `YYYY-MM-DD` date and `>= 0` counter validation before `upsertAll`, historical observation methods (`observeSummariesByDateRange`, `observeSummariesByPackageInRange`), and `pruneBlockEventsOlderThan(cutoffMillis)` in `app/src/main/java/com/nodist/data/repository/UsageHistoryRepository.kt`
- [X] T018 [US3] Update `DailyResetWorker` to consolidate the union of active managed apps and packages with yesterday block events and invoke 90-day `pruneBlockEventsOlderThan` strictly after `upsertDailySummaries` succeeds in `app/src/main/java/com/nodist/service/DailyResetWorker.kt`
- [X] T019 [P] [US3] Expand `DailyResetWorkerTest` verifying idempotent consolidation of active and deactivated apps plus 90-day `block_events` pruning preserving recent events and consolidated summaries in `app/src/androidTest/java/com/nodist/service/DailyResetWorkerTest.kt`

**Checkpoint**: User Story 3 completa — consolidação abrangente e retenção de 90 dias operacionais.

---

## Phase 6: User Story 4 — Integridade Referencial na Remoção Definitiva e Evolução Segura (Priority: P2)

**Goal**: Provar integridade referencial `ON DELETE CASCADE` nas 3 tabelas filhas (`block_schedules`, `block_events`, `daily_usage_summary`) e validar todos os 7 cenários da Seção 12.1 da `SPEC 03`.

**Independent Test**: Executar `NodistDatabaseTest` com banco Room in-memory validando todos os 7 cenários da Seção 12.1.

### Tests for User Story 4

- [X] T020 [US4] Expand `NodistDatabaseTest` covering all 7 SPEC 03 Section 12.1 cases (nullable/int daily limit, `observeActiveAppsWithSchedules` excluding `is_active = false`, `ON DELETE CASCADE` across `block_schedules` + `block_events` + `daily_usage_summary`, semi-open `[startMillis, endMillis)` exact boundary, `observeCountsGroupedByPackageInRange`, idempotent `upsertAll`, and `NodistTypeConverters` round-trip) in `app/src/androidTest/java/com/nodist/data/NodistDatabaseTest.kt`

**Checkpoint**: User Story 4 completa — integridade referencial e conversores 100% cobertos.

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: Gerar e auditar o schema exportado `v1`, confirmar build/testes sem warnings e executar validação final no dispositivo físico.

- [X] T021 Run `./gradlew testDebugUnitTest assembleDebug compileDebugAndroidTestKotlin` and verify `app/schemas/com.nodist.data.local.NodistDatabase/1.json` is generated containing all 4 tables, 3 CASCADE FKs, and 5 named indices
- [X] T022 Perform persistence & constitutional audit verifying zero `fallbackToDestructiveMigration()` in `app/src/main/java/com/nodist/data/local/NodistDatabase.kt`, zero `INTERNET` permission in `app/src/main/AndroidManifest.xml`, zero `android.*` imports in `app/src/main/java/com/nodist/domain/`, and zero compiler warnings
- [ ] T023 Run `./gradlew connectedDebugAndroidTest` on physical Android device verifying `NodistDatabaseTest` and `DailyResetWorkerTest`
- [ ] T024 Perform clean reinstall (`adb uninstall com.nodist || true && ./gradlew installDebug`) and verify end-to-end persistence and blocking on physical Android device per `specs/003-local-data-persistence/quickstart.md`

---

## Dependencies & Execution Order

- **Phase 1 (Setup)**: Sem dependências.
- **Phase 2 (Foundational)**: Depende da Phase 1 — **BLOQUEIA** US1–US4.
- **Phase 3–6 (US1–US4)**: Dependem da Phase 2; `T010`, `T011`, `T014`, `T016` (os 4 DAOs) podem ser escritos em paralelo.
- **Phase 7 (Polish)**: Depende de todas as fases anteriores; `T021` gera o arquivo `app/schemas/com.nodist.data.local.NodistDatabase/1.json` via KSP.

### Parallel Opportunities

```text
# Phase 2 (Entidades & Modelos em paralelo):
T003 (ManagedAppEntity) | T004 (BlockScheduleEntity) | T005 (BlockEventEntity) | T006 (DailyUsageSummaryEntity) | T007 (ManagedAppWithSchedules + PackageBlockCount)

# DAOs em paralelo:
T010 (ManagedAppDao) | T011 (BlockScheduleDao) | T014 (BlockEventDao) | T016 (DailyUsageSummaryDao)

# Testes em paralelo:
T009 (DayOfWeekMaskTest) | T019 (DailyResetWorkerTest) | T020 (NodistDatabaseTest)
```

---

## Implementation Strategy

1. Executar Phases 1 → 6 + `T021`–`T022` em sequência contínua para migrar o schema `v1`, gerar `app/schemas/.../1.json` e validar todos os testes JVM e compilação de testes instrumentados com zero warnings.
2. No dispositivo físico (Galaxy S23), rodar `T023` (`connectedDebugAndroidTest`) e `T024` (reinstalação limpa + validação).
