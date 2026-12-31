---

description: "Lista de tarefas ordenada por dependências para a implementação da SPEC 05 — Motor de Bloqueio, Domínio Puro e Integrações de Sistema do Nodist"
---

# Tasks: Motor de Bloqueio, Domínio Puro e Integrações de Sistema do Nodist

**Input**: Design documents from `/specs/005-blocking-engine-integrations/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/engine-and-system-contracts.md`, `quickstart.md`

**Tests**: Incluídos explicitamente conforme `SPEC 05` (Seção 9.1): `RuleEvaluatorTest`, `RuleValidatorTest`, `UsageSessionCalculatorTest`, `BlockDebounceTrackerTest` e `DailyResetDelayCalculatorTest`.

**Organization**: Tarefas agrupadas por fase de build/fundação e por User Story (`US1` a `US5`) para execução e validação independentes.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Pode executar em paralelo (arquivos distintos, sem dependência de tarefas incompletas do mesmo lote)
- **[Story]**: User Story correspondente em `spec.md` (`US1` a `US5`)
- Todos os caminhos são relativos à raiz do repositório (`/Users/diegoc/AndroidStudioProjects/nodist`)

---

## Phase 1: Setup (Build Enxuto `minSdk = 26`)

**Purpose**: Elevar `minSdk` para API 26 (`Android 8.0+`) dispensando `coreLibraryDesugaring` e liberando uso nativo de `java.time.*`, `SCREEN_NON_INTERACTIVE` e `DEVICE_SHUTDOWN`.

- [X] T001 [P] Remover `desugarJdkLibs` e `desugar-jdk-libs` de `gradle/libs.versions.toml`
- [X] T002 Elevar `minSdk = 26` e remover `isCoreLibraryDesugaringEnabled = true` e `coreLibraryDesugaring(libs.desugar.jdk.libs)` em `app/build.gradle.kts` (depende de T001)

---

## Phase 2: Foundational (Validação Tipada de Domínio Puro)

**Purpose**: Centralizar códigos de erro tipados (`ValidationError`) e validação de `packageName` no domínio puro antes de qualquer persistência.

**⚠️ CRITICAL**: Concluir antes de iniciar as User Stories dependentes.

- [X] T003 Adicionar `enum class ValidationError { EMPTY_PACKAGE_NAME, SELF_BLOCK_NOT_ALLOWED, INVALID_DAILY_LIMIT, INVALID_MINUTE_OF_DAY, SAME_START_AND_END_TIME, EMPTY_DAYS_MASK }`, método `validatePackageName(packageName: String, ownPackageName: String)` e campo `errorCode: ValidationError` em `ValidationResult.Invalid` (mantendo zero imports `android.*`) em `app/src/main/java/com/nodist/domain/evaluator/RuleValidator.kt`
- [X] T004 Atualizar `setMonitoringEnabled` para validar `packageName` via `RuleValidator.validatePackageName(packageName, selfPackageName)` antes de qualquer gravação em `app/src/main/java/com/nodist/data/repository/MonitoredAppRepository.kt` (depende de T003)

**Checkpoint**: Fundação de build `minSdk = 26` e validação tipada pronta — User Stories podem avançar.

---

## Phase 3: User Story 1 — Avaliação Determinística de Regras e Validação de Integridade (Priority: P1) 🎯 MVP

**Goal**: Garantir cobertura completa das regras de decisão pura (`RuleEvaluator`) e dos códigos de erro tipados (`RuleValidator`) sem nenhum import de `android.*`.

**Independent Test**: Executar `./gradlew testDebugUnitTest --tests "com.nodist.domain.*"` validando todas as fronteiras de limite diário, intervalos diurnos, noturnos cruzando meia-noite, sobreposições, prioridade `DAILY_LIMIT > SCHEDULE` e códigos `ValidationError`.

### Tests & Verification for User Story 1

- [X] T005 [P] [US1] Expandir `RuleEvaluatorTest` cobrindo todas as fronteiras da `SPEC 05`: horário diurno `08:00–18:00` às `07:59` (`Allowed`), `08:00` (`Blocked`), `17:59` (`Blocked`) e `18:00` (`Allowed`); intervalo noturno `22:00–07:00` ativo apenas na segunda-feira testado na segunda às `23:30` (`Blocked`, `unblock = 07:00`), terça às `02:00` (`Blocked`, `unblock = 07:00`), terça às `07:00` (`Allowed`) e terça às `22:30` (`Allowed`); e intervalo degenerado `start == end` ignorado em `app/src/test/java/com/nodist/domain/RuleEvaluatorTest.kt`
- [X] T006 [P] [US1] Expandir `RuleValidatorTest` validando `ValidationError` em `validatePackageName` (`EMPTY_PACKAGE_NAME`, `SELF_BLOCK_NOT_ALLOWED`), `validateDailyLimit` (`INVALID_DAILY_LIMIT` para `0`, `-5`, `1441` vs `Valid` para `null`, `1`, `1440`) e `validateSchedule` (`INVALID_MINUTE_OF_DAY`, `SAME_START_AND_END_TIME`, `EMPTY_DAYS_MASK` para `0` e `128`) em `app/src/test/java/com/nodist/domain/RuleValidatorTest.kt`

**Checkpoint**: Domínio puro 100% verificado na JVM.

---

## Phase 4: User Story 2 — Interceptação Reativa Sem Bloqueio Fantasma e Sem Duplicação (Priority: P1)

**Goal**: Garantir interceptação orientada a eventos `O(1)` imune a bloqueios fantasma, ignorando `com.android.systemui`, e debounce de 5 segundos baseado em relógio monotônico (`SystemClock::elapsedRealtime`).

**Independent Test**: Executar `BlockDebounceTrackerTest` com relógio monotônico fake (`t = 0, 2000, 4999, 5000` e pacote paralelo em `1000`) e verificar `NodistAccessibilityService` contra filtro `systemui` e guarda `lastForegroundPackage != targetPackage`.

### Implementation & Tests for User Story 2

- [X] T007 [P] [US2] Refatorar `BlockDebounceTracker` com relógio monotônico injetável `nowMillis: () -> Long = SystemClock::elapsedRealtime`, janela padrão `DEFAULT_WINDOW_MILLIS = 5_000L` e `@Synchronized fun shouldRecord(packageName: String): Boolean` (sem atualizar o timestamp em chamadas suprimidas) em `app/src/main/java/com/nodist/service/BlockDebounceTracker.kt`
- [X] T008 [US2] Atualizar `BlockDebounceTrackerTest` com relógio monotônico fake verificando mesmo pacote em `t = 0`, `2000`, `4999` (`true`, `false`, `false`), `t = 5000` (`true`) e pacote diferente em `t = 1000` (`true`) em `app/src/test/java/com/nodist/service/BlockDebounceTrackerTest.kt` (depende de T007)
- [X] T009 [US2] Endurecer `NodistAccessibilityService` filtrando `"com.android.systemui"` na Main Thread, mantendo `@Volatile private var lastForegroundPackage: String? = null` atualizado antes do lookup em cache, revalidando `if (lastForegroundPackage != targetPackage) return@launch` antes de iniciar `BlockingActivity` (anti-bloqueio fantasma) e registrando via `blockDebounceTracker.shouldRecord(targetPackage)` em `app/src/main/java/com/nodist/service/NodistAccessibilityService.kt` (depende de T007)

**Checkpoint**: Motor de interceptação e estabilização monotônica endurecidos.

---

## Phase 5: User Story 3 — Cálculo Preciso de Sessões de Uso, Inventário de Apps e Permissões (Priority: P1)

**Goal**: Substituir o pareamento simplificado de uso pelo `UsageSessionCalculator` puro (com `className` e `SCREEN_OFF`), aprimorar `InstalledAppsProvider` e blindar `PermissionChecker` contra variações de fabricantes.

**Independent Test**: Executar `UsageSessionCalculatorTest` cobrindo os 6 cenários da `SPEC 05` + salto negativo, e verificar compilação/integração de `UsageStatsProvider`, `InstalledAppsProvider` e `PermissionChecker`.

### Implementation & Tests for User Story 3

- [X] T010 [P] [US3] Implementar `UsageSessionCalculator` (Kotlin puro, zero imports `android.*`) com `UsageEventType { RESUMED, PAUSED, STOPPED, SCREEN_OFF }`, `RawUsageEvent(packageName, className, timestampMillis, type)` e `calculateUsageMinutes(events, targetPackages, windowStartMillis, windowEndMillis, closeOpenSessionsAtMillis)` rastreando `OpenSession(sessionStartMillis, currentClassName)`, preservando sessão em trocas internas de Activity, encerrando sessões em `SCREEN_OFF` e em `closeOpenSessionsAtMillis`, descartando durações negativas e truncando `(totalMillis / 60_000L).toInt()` em `app/src/main/java/com/nodist/data/system/UsageSessionCalculator.kt`
- [X] T011 [US3] Criar `UsageSessionCalculatorTest` cobrindo sessão simples `RESUMED -> PAUSED` (5 min), troca interna de Activities (`A RESUMED -> B RESUMED -> A PAUSED -> B PAUSED`), sessão aberta no fim da janela, `PAUSED` órfão ignorado, `SCREEN_OFF` encerrando sessão aberta, intervalo negativo descartado e truncamento `59_999 ms -> 0 min` vs `60_000 ms -> 1 min` em `app/src/test/java/com/nodist/data/system/UsageSessionCalculatorTest.kt` (depende de T010)
- [X] T012 [US3] Refatorar `UsageStatsProvider` e `AndroidUsageStatsProvider` para expor `getUsageMinutesForPackage(packageName, startMillis, endMillis)` e `getUsageMinutesByPackage(packageNames, startMillis, endMillis)` (mantendo `getTodayUsageMinutes`, `getTodayUsageMinutesBatch` e `getUsageMinutesForDate`), mapear eventos da API 29+ (`ACTIVITY_RESUMED`/`PAUSED`/`STOPPED`) e API 26–28 (`MOVE_TO_FOREGROUND`/`BACKGROUND`) junto a `SCREEN_NON_INTERACTIVE`/`DEVICE_SHUTDOWN` -> `SCREEN_OFF` e delegar o cálculo ao `UsageSessionCalculator` em `app/src/main/java/com/nodist/data/system/UsageStatsProvider.kt` (depende de T010)
- [X] T013 [P] [US3] Refinar `InstalledAppsProvider` e `AndroidInstalledAppsProvider` ordenando via `compareBy(String.CASE_INSENSITIVE_ORDER) { it.appName }`, utilizando `getApplicationInfo` em `isAppInstalled` e adicionando `getDefaultLauncherPackage(): String?` em `app/src/main/java/com/nodist/data/system/InstalledAppsProvider.kt`
- [X] T014 [P] [US3] Endurecer `AndroidPermissionChecker` exigindo `AccessibilityManager.isEnabled == true` + `ComponentName.unflattenFromString(entry) == expectedComponent`, suportando `MODE_DEFAULT` + `checkCallingOrSelfPermission(PACKAGE_USAGE_STATS)` em `isUsageAccessGranted()`, e aplicando fallback seguro sem URI `package:` quando `resolveActivity` retornar nulo em `createUsageAccessSettingsIntent()` e `createOverlaySettingsIntent()` em `app/src/main/java/com/nodist/data/system/PermissionChecker.kt`

**Checkpoint**: Cálculo de sessões puro testado na JVM e todos os adaptadores de sistema endurecidos.

---

## Phase 6: User Story 4 — Consolidação Diária Automática às 00:05 e Retenção Leve de 90 Dias (Priority: P2)

**Goal**: Alinhar o agendamento único às `00:05` (`nodist_daily_reset_worker`, `Constraints.NONE`, `ExistingPeriodicWorkPolicy.KEEP`) e cobrir o cálculo de delay com testes unitários JVM.

**Independent Test**: Executar `DailyResetDelayCalculatorTest` validando `23:50 -> 15 min`, `00:02 -> 3 min` e `00:05 -> 24h`, e manter `DailyResetWorkerTest` compilando/passando.

### Implementation & Tests for User Story 4

- [X] T015 [P] [US4] Alinhar `UNIQUE_WORK_NAME = "nodist_daily_reset_worker"` e `.setConstraints(Constraints.NONE)` em `app/src/main/java/com/nodist/service/DailyResetScheduler.kt`, expor `DailyResetWorker.schedule(context)` em `app/src/main/java/com/nodist/service/DailyResetWorker.kt` e atualizar `app/src/main/java/com/nodist/NodistApplication.kt` para invocar `DailyResetWorker.schedule(this)`
- [X] T016 [US4] Criar `DailyResetDelayCalculatorTest` validando `DailyResetScheduler.computeInitialDelayMillis` para `23:50` (`15 min`), `00:02` (`3 min`) e `00:05` (`24h`) em `app/src/test/java/com/nodist/service/DailyResetDelayCalculatorTest.kt` (depende de T015)

**Checkpoint**: Agendamento diário e cálculo de atraso validados.

---

## Phase 7: User Story 5 — Privacidade Absoluta, Sem Leitura de Tela e Inicialização Leve (Priority: P2)

**Goal**: Garantir `allowBackup="false"`, ausência total de `INTERNET`, `canRetrieveWindowContent="false"`, `feedbackGeneric` e declaração final do `NodistAccessibilityService` no manifesto.

**Independent Test**: Compilar o APK debug e auditar o *Merged Manifest* + `accessibility_service_config.xml`.

### Implementation for User Story 5

- [X] T017 [P] [US5] Adicionar `<string name="accessibility_service_label">Nodist</string>` em `app/src/main/res/values/strings.xml` e `android:accessibilityFeedbackType="feedbackGeneric"` (mantendo `canRetrieveWindowContent="false"`, `typeWindowStateChanged`, `notificationTimeout="100"` e sem `packageNames`) em `app/src/main/res/xml/accessibility_service_config.xml`
- [X] T018 [US5] Atualizar `app/src/main/AndroidManifest.xml` com `android:allowBackup="false"` (removendo `dataExtractionRules` e `fullBackupContent` de backup em nuvem) e `NodistAccessibilityService` com `android:exported="true"` e `android:label="@string/accessibility_service_label"` (mantendo `BIND_ACCESSIBILITY_SERVICE`, ausência de `INTERNET` e `BlockingActivity` isolada) (depende de T017)

**Checkpoint**: Garantias estruturais de privacidade aplicadas no manifesto e na configuração de acessibilidade.

---

## Phase 8: Polish & Cross-Cutting Verification

**Purpose**: Verificação automatizada completa (JVM + compilação `androidTest` + lint + auditoria do *Merged Manifest* + pureza de `domain/`) e roteiro físico.

- [X] T019 Auditar ausência de `import android.` em `app/src/main/java/com/nodist/domain/` e `UsageSessionCalculator.kt`, executar `./gradlew testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug lintDebug` confirmando 100% de aprovação em todas as suites JVM, e validar no *Merged Manifest* (`app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml`) ausência de `INTERNET` e presença de `allowBackup="false"` (depende de T002, T004, T005, T006, T008, T009, T011, T012, T013, T014, T016, T018)
- [ ] T020 Conectar dispositivo Android físico (API 26+) e executar `./gradlew connectedDebugAndroidTest installDebug` junto ao checklist físico da seção 3 de `specs/005-blocking-engine-integrations/quickstart.md` (bloqueio `< 300 ms`, anti-bloqueio fantasma, `canRetrieveWindowContent="false"`, continuidade pós-reboot e `DailyResetWorkerTest`) (depende de T019)

---

## Dependencies & Execution Order

### Phase Dependencies

- **Phase 1 (Setup)**: Sem dependências — `T001` -> `T002`.
- **Phase 2 (Foundational)**: Pode rodar em paralelo com Phase 1 (`T003` -> `T004`).
- **Phases 3–7 (`US1`–`US5`)**: Podem ser executadas em paralelo após Phases 1 e 2.
- **Phase 8 (Polish)**: Depende de todas as tarefas `T001`–`T018`.

### Parallel Opportunities

- `T001`, `T003`, `T005`, `T007`, `T010`, `T013`, `T014`, `T015`, `T017` operam em arquivos distintos e podem ser paralelizados em lotes.
- Dentro de `US3`: após `T010` (`UsageSessionCalculator.kt`), `T011` (`UsageSessionCalculatorTest.kt`) e `T012` (`UsageStatsProvider.kt`) podem rodar em paralelo.
- Dentro de `US2`: após `T007` (`BlockDebounceTracker.kt`), `T008` (`BlockDebounceTrackerTest.kt`) e `T009` (`NodistAccessibilityService.kt`) podem rodar em paralelo.

---

## Parallel Example: User Story 3

```bash
# Lote 1: algoritmo puro + adaptadores independentes
Task: "T010 [P] [US3] Implementar UsageSessionCalculator em app/src/main/java/com/nodist/data/system/UsageSessionCalculator.kt"
Task: "T013 [P] [US3] Refinar InstalledAppsProvider em app/src/main/java/com/nodist/data/system/InstalledAppsProvider.kt"
Task: "T014 [P] [US3] Endurecer AndroidPermissionChecker em app/src/main/java/com/nodist/data/system/PermissionChecker.kt"

# Lote 2 (após T010): testes + integração UsageStatsProvider
Task: "T011 [US3] Criar UsageSessionCalculatorTest em app/src/test/java/com/nodist/data/system/UsageSessionCalculatorTest.kt"
Task: "T012 [US3] Refatorar UsageStatsProvider em app/src/main/java/com/nodist/data/system/UsageStatsProvider.kt"
```

---

## Implementation Strategy

### MVP Increment (P1 Primeiro)

1. Concluir **Phase 1 (Setup)** + **Phase 2 (Foundational)** (`T001`–`T004`).
2. Concluir **US1 (Domínio)**, **US2 (Interceptação + Debounce Monotônico)** e **US3 (`UsageSessionCalculator` + Adaptadores)** (`T005`–`T014`).
3. Validar 100% dos testes JVM de domínio, uso e debounce.

### Entrega Completa (`SPEC 05`)

4. Concluir **US4 (Agendamento `00:05` + `DailyResetDelayCalculatorTest`)** (`T015`–`T016`).
5. Concluir **US5 (Privacidade `allowBackup="false"`, `feedbackGeneric`, Manifesto)** (`T017`–`T018`).
6. Executar **Phase 8 (`T019`–`T020`)**: auditoria estática, build, suites JVM e validação física.
