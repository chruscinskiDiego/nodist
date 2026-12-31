# Data Model (UI State & View Projections): Interface Visual e Fluxos do Nodist (`004-visual-interface-flows`)

**Date**: 2026-12-31 | **Feature**: `004-visual-interface-flows` | **Spec**: [spec.md](spec.md)

Este documento define exclusivamente os modelos de estado imutáveis da camada `ui/` e suas projeções a partir dos modelos de domínio (`domain/model/`) e repositórios (`data/repository/`) estabelecidos em `002-core-blocking-architecture` e `003-local-data-persistence`. Nenhuma nova tabela ou alteração de esquema Room é introduzida.

---

## 1. Onboarding (`com.nodist.ui.onboarding`)

### `OnboardingUiState`
```kotlin
data class OnboardingUiState(
    val accessibilityGranted: Boolean = false,
    val usageStatsGranted: Boolean = false,
    val overlayGranted: Boolean = false,
    val accessibilityOpenAttempts: Int = 0
) {
    val allGranted: Boolean
        get() = accessibilityGranted && usageStatsGranted && overlayGranted

    val showRestrictedSettingsHint: Boolean
        get() = !accessibilityGranted && accessibilityOpenAttempts >= 2
}
```
- **Origem**: `PermissionChecker.getCurrentStatus()` (`PermissionStatus`).
- **Transições**:
  - `onRefreshPermissions()` (invocado no `init` e em todo `Lifecycle.Event.ON_RESUME`): atualiza os 3 booleans mantendo `accessibilityOpenAttempts`.
  - `onAccessibilityCardClicked()`: incrementa `accessibilityOpenAttempts` quando `!accessibilityGranted` e dispara abertura das configurações de Acessibilidade.
  - `allGranted == true`: habilita o botão `"Continuar para o Nodist"`.

---

## 2. Dashboard (`com.nodist.ui.dashboard`)

### `DashboardAppStatus`
```kotlin
enum class DashboardAppStatus {
    ALLOWED,
    BLOCKED_DAILY_LIMIT,
    BLOCKED_SCHEDULE,
    UNINSTALLED
}
```

### `DashboardAppItem`
```kotlin
data class DashboardAppItem(
    val packageName: String,
    val appName: String,
    val usedMinutesToday: Int,
    val dailyLimitMinutes: Int?,
    val blockedAttemptsToday: Int,
    val status: DashboardAppStatus,
    val unblockMinuteOfDay: Int? = null
)
```

### `DashboardUiState`
```kotlin
data class DashboardUiState(
    val isLoading: Boolean = true,
    val allPermissionsGranted: Boolean = true,
    val totalBlockedAttemptsToday: Int = 0,
    val totalUsageMinutesToday: Int = 0,
    val monitoredApps: List<DashboardAppItem> = emptyList()
) {
    val isEmpty: Boolean
        get() = !isLoading && monitoredApps.isEmpty()

    val activeAppsCount: Int
        get() = monitoredApps.size
}
```

- **Origem e Composição Reativa (`combine`)**:
  1. `permissionStatus: MutableStateFlow<PermissionStatus>` (atualizado em `ON_RESUME`)
  2. `usageHistoryRepository.observeAvoidedAttemptsForDate(date)` -> `totalBlockedAttemptsToday`
  3. `usageHistoryRepository.observeAvoidedAttemptsGroupedForDate(date)` -> `Map<String, Int>` (consulta única agrupada -> `blockedAttemptsToday`)
  4. `monitoredAppRepository.observeEnabledApps()` -> `List<ManagedApp>` (ordenado alfabeticamente case-insensitive)
  5. `usageMinutesByPackage: MutableStateFlow<Map<String, Int>>` (atualizado em `ON_RESUME` via `usageStatsProvider.getTodayUsageMinutesBatch`)
- **Regras de Derivação de Status**:
  - Se `!installedAppsProvider.isAppInstalled(app.packageName)` -> `DashboardAppStatus.UNINSTALLED` (não é excluído da lista; `usedMinutesToday = 0` ou valor conhecido).
  - Caso instalado, executa `ruleEvaluator.evaluate(app, usedToday, now.dayOfWeek, currentMinuteOfDay)`:
    - `BlockDecision.Allowed` -> `DashboardAppStatus.ALLOWED`
    - `BlockDecision.Blocked(BlockReason.DAILY_LIMIT, ...)` -> `DashboardAppStatus.BLOCKED_DAILY_LIMIT`
    - `BlockDecision.Blocked(BlockReason.SCHEDULE, unblockMinuteOfDay = m)` -> `DashboardAppStatus.BLOCKED_SCHEDULE` (`unblockMinuteOfDay = m`)
- **Invariantes Visuais**:
  - `totalUsageMinutesToday = monitoredApps.filter { it.status != UNINSTALLED }.sumOf { it.usedMinutesToday }`.
  - Progresso visual (somente quando `dailyLimitMinutes != null && dailyLimitMinutes > 0`): `(usedMinutesToday.toFloat() / dailyLimitMinutes).coerceIn(0f, 1f)`.
  - Quando `dailyLimitMinutes == null`: nenhuma barra de progresso é renderizada.

---

## 3. Seleção de Aplicativos (`com.nodist.ui.apps`)

### `SelectableAppItem`
```kotlin
data class SelectableAppItem(
    val packageName: String,
    val appName: String,
    val isMonitored: Boolean
)
```

### `AppSelectionUiState`
```kotlin
data class AppSelectionUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val apps: List<SelectableAppItem> = emptyList(),
    val monitoredCount: Int = 0
)
```

- **Origem e Regras**:
  - `installedAppsProvider.getLaunchableApps()` (executado em `Dispatchers.IO`, já exclui o próprio `context.packageName` e ordena alfabeticamente case-insensitive).
  - `monitoredAppRepository.observeEnabledApps()` -> `monitoredPackages` e `monitoredCount = monitoredPackages.size` (contagem total de ativos, independente do filtro da busca).
  - Filtro em tempo real: `appName.contains(searchQuery.trim(), ignoreCase = true)`.
  - Toggle `onToggleAppMonitoring(pkg, appName, enabled)`: delega a `monitoredAppRepository.setMonitoringEnabled(...)` (desativação não-destrutiva preservando regras/histórico; reativação restaura regras; novo cadastro inicia com `dailyLimitMinutes = null`).

---

## 4. Configuração de Regras e Editor de Intervalo (`com.nodist.ui.rules`)

### `ScheduleEditorState`
```kotlin
data class ScheduleEditorState(
    val isOpen: Boolean = false,
    val editingScheduleId: Long? = null,
    val startMinuteOfDay: Int = 480,   // 08:00
    val endMinuteOfDay: Int = 1080,    // 18:00
    val daysOfWeekMask: Int = WeekdayMask.WEEKDAYS, // 62 (Seg-Sex)
    val validationError: ScheduleValidationError? = null
) {
    val isEditing: Boolean
        get() = editingScheduleId != null

    val crossesMidnight: Boolean
        get() = startMinuteOfDay > endMinuteOfDay

    val canSave: Boolean
        get() = startMinuteOfDay != endMinuteOfDay && daysOfWeekMask in 1..WeekdayMask.ALL_DAYS
}

enum class ScheduleValidationError {
    SAME_START_AND_END,
    NO_DAYS_SELECTED
}
```

### `AppRulesUiState`
```kotlin
data class AppRulesUiState(
    val isLoading: Boolean = true,
    val packageName: String = "",
    val appName: String = "",
    val isAppInstalled: Boolean = true,
    val usedMinutesToday: Int = 0,
    val isLimitEnabled: Boolean = false,
    val draftDailyLimitMinutes: Int = 30,
    val persistedDailyLimitMinutes: Int? = null,
    val schedules: List<BlockSchedule> = emptyList(),
    val editorState: ScheduleEditorState = ScheduleEditorState(),
    val userMessage: AppRulesMessage? = null
) {
    val effectiveDraftLimit: Int?
        get() = if (isLimitEnabled) draftDailyLimitMinutes else null

    val hasUnsavedLimitChanges: Boolean
        get() = !isLoading && effectiveDraftLimit != persistedDailyLimitMinutes

    val willBlockImmediatelyOnSave: Boolean
        get() = isLimitEnabled && usedMinutesToday >= draftDailyLimitMinutes
}

enum class AppRulesMessage {
    LIMIT_SAVED,
    INVALID_DAILY_LIMIT,
    SCHEDULE_SAVED,
    SCHEDULE_DELETED
}
```

- **Nota de Localização**: Usar enums (`ScheduleValidationError`, `AppRulesMessage`) nos ViewModels em vez de strings hardcoded permite mapear 100% das mensagens para `strings.xml` na camada Compose (`FR-003`), mantendo o ViewModel independente de `Context` e 100% testável em JVM pura.
- **Regras de Sincronização do Rascunho**:
  - Na primeira emissão válida de `monitoredAppRepository.observeApp(packageName)`, inicializa `isLimitEnabled = app.dailyLimitMinutes != null`, `draftDailyLimitMinutes = app.dailyLimitMinutes ?: 30`, `persistedDailyLimitMinutes = app.dailyLimitMinutes`.
  - Emissões subsequentes (ex.: ao adicionar/editar/alternar/excluir intervalos) atualizam `schedules` e `persistedDailyLimitMinutes` **sem sobrescrever** um rascunho não salvo de `isLimitEnabled`/`draftDailyLimitMinutes`.
  - Ao executar `onSaveDailyLimit()`: valida `1..1440` (se habilitado) via `RuleValidator.validateDailyLimit(...)`, persiste via `monitoredAppRepository.setDailyLimit(packageName, effectiveDraftLimit)`, e sincroniza `persistedDailyLimitMinutes = effectiveDraftLimit`.
- **Regras de Validação**:
  - Limite personalizado: inteiro estrito em `1..1440` (`RuleValidator.MIN_DAILY_LIMIT_MINUTES..MAX_DAILY_LIMIT_MINUTES`).
  - Slider rápido: `5..240` min em passos de `5` min (`46` steps internos para 48 valores discretos `5, 10, ..., 240`).
  - Intervalo de bloqueio: `startMinuteOfDay in 0..1439`, `endMinuteOfDay in 0..1439`, `startMinuteOfDay != endMinuteOfDay`, `daysOfWeekMask in 1..127`.

---

## 5. Tela de Bloqueio Isolada (`com.nodist.ui.blocker`)

### `BlockScreenArgs`
```kotlin
data class BlockScreenArgs(
    val packageName: String,
    val appName: String,
    val reason: BlockReason,
    val limitMinutes: Int?,
    val unblockMinuteOfDay: Int?
)
```
- **Origem**: Extraído sincronamente do `Intent` recebido pela `BlockingActivity` (enviado por `NodistAccessibilityService`), garantindo renderização imediata (< 300 ms) sem nenhuma consulta a banco de dados ou `PackageManager`.
- **Fallbacks**:
  - Se `appName` ausente/vazio -> usa `packageName` ou recurso genérico `strings.xml`.
  - Se `reason == DAILY_LIMIT` e `limitMinutes == null` -> exibe texto de limite atingido genérico sem crash.
  - Se `reason == SCHEDULE` e `unblockMinuteOfDay == null` -> exibe texto de horário bloqueado genérico sem crash.
