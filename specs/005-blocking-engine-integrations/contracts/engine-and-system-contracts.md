# Blocking Engine & System Integration Contracts (`005-blocking-engine-integrations`)

**Date**: 2026-12-31 | **Feature**: `005-blocking-engine-integrations` | **Spec**: [spec.md](spec.md)

---

## 1. Domínio Puro (`com.nodist.domain`)

**Invariante de compilação**: Zero imports de `android.*` em qualquer arquivo sob `com.nodist.domain`.

### `RuleEvaluator` (`com.nodist.domain.evaluator.RuleEvaluator`)
- Ordem de prioridade:
  1. `DAILY_LIMIT`: se `dailyLimitMinutes != null && usedMinutesToday >= dailyLimitMinutes` -> `Blocked(DAILY_LIMIT, limitMinutes = dailyLimitMinutes, unblockMinuteOfDay = null)`.
  2. `SCHEDULE`: filtra `isEnabled == true`, ignora `start == end`, trata normal (`start < end`) e madrugada (`start > end` com `currentDayBit` e `previousDayBit`); em sobreposição, escolhe `maxBy { (end - current + 1440) % 1440 }.endMinuteOfDay`.
  3. Caso contrário -> `Allowed`.

### `RuleValidator` (`com.nodist.domain.evaluator.RuleValidator`)
```kotlin
fun validatePackageName(packageName: String, ownPackageName: String): ValidationResult
fun validateDailyLimit(minutes: Int?): ValidationResult
fun validateSchedule(startMinuteOfDay: Int, endMinuteOfDay: Int, daysOfWeek: WeekdayMask): ValidationResult
```

---

## 2. Adaptadores de Sistema (`com.nodist.data.system`)

### `UsageStatsProvider`
```kotlin
interface UsageStatsProvider {
    suspend fun getUsageMinutesForPackage(
        packageName: String,
        startMillis: Long,
        endMillis: Long
    ): Int

    suspend fun getUsageMinutesByPackage(
        packageNames: Set<String>,
        startMillis: Long,
        endMillis: Long
    ): Map<String, Int>

    suspend fun getTodayUsageMinutes(
        packageName: String,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): Int

    suspend fun getTodayUsageMinutesBatch(
        packageNames: Set<String>,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): Map<String, Int>

    suspend fun getUsageMinutesForDate(
        packageNames: Set<String>,
        date: LocalDate
    ): Map<String, Int>
}
```
- Executa sempre em `Dispatchers.IO`.
- `packageNames.isEmpty()` -> retorna `emptyMap()` imediatamente sem chamar `UsageStatsManager`.
- `SecurityException` ou serviço indisponível -> retorna `0` / `emptyMap()` sem crash.
- API 29+: `ACTIVITY_RESUMED`, `ACTIVITY_PAUSED`, `ACTIVITY_STOPPED`, `SCREEN_NON_INTERACTIVE`, `DEVICE_SHUTDOWN`.
- API 26–28: `MOVE_TO_FOREGROUND`, `MOVE_TO_BACKGROUND`, `SCREEN_NON_INTERACTIVE`, `DEVICE_SHUTDOWN`.

### `InstalledAppsProvider`
```kotlin
interface InstalledAppsProvider {
    suspend fun getLaunchableApps(): List<InstalledAppInfo>
    fun isAppInstalled(packageName: String): Boolean
    fun getDefaultLauncherPackage(): String? = null
}
```
- `getLaunchableApps()`: `Dispatchers.IO`, exclui `context.packageName`, deduplica por `packageName`, fallback `ifBlank { packageName }`, ordena com `String.CASE_INSENSITIVE_ORDER`.
- `isAppInstalled(packageName)`: `getApplicationInfo(...)` capturando `NameNotFoundException` -> `false`.
- `getDefaultLauncherPackage()`: resolve `Intent(ACTION_MAIN).addCategory(CATEGORY_HOME)`.

### `PermissionChecker`
```kotlin
interface PermissionChecker {
    fun getCurrentStatus(): PermissionStatus
    fun createAccessibilitySettingsIntent(): Intent
    fun createUsageAccessSettingsIntent(): Intent
    fun createOverlaySettingsIntent(): Intent
}
```
- **Acessibilidade**: `accessibilityManager.isEnabled == true` **e** `ENABLED_ACCESSIBILITY_SERVICES.split(':')` contém `ComponentName.unflattenFromString(entry) == ComponentName(context, NodistAccessibilityService::class.java)`.
- **Uso**: `AppOpsManager` `MODE_ALLOWED`, ou `MODE_DEFAULT` + `checkCallingOrSelfPermission(PACKAGE_USAGE_STATS) == PERMISSION_GRANTED`.
- **Sobreposição**: `Settings.canDrawOverlays(context)`.
- **Fallback de Intents**: `createUsageAccessSettingsIntent()` e `createOverlaySettingsIntent()` tentam `Uri.parse("package:${context.packageName}")`; se `intent.resolveActivity(context.packageManager) == null`, retornam a mesma `Action` sem `data`.

---

## 3. Serviços e Worker (`com.nodist.service`)

### `BlockDebounceTracker`
```kotlin
class BlockDebounceTracker(
    private val windowMillis: Long = DEFAULT_WINDOW_MILLIS,
    private val nowMillis: () -> Long = SystemClock::elapsedRealtime
) {
    @Synchronized
    fun shouldRecord(packageName: String): Boolean
    @Synchronized
    fun clear()
}
```

### `NodistAccessibilityService`
- Fast-path Main Thread:
  1. `event == null || event.eventType != TYPE_WINDOW_STATE_CHANGED` -> return
  2. `pkg.isNullOrBlank() || pkg == applicationContext.packageName || pkg == SYSTEM_UI_PACKAGE || BlockingActivity.isVisible` -> return
  3. `lastForegroundPackage = pkg`
  4. `val managedApp = activeRulesCache[pkg] ?: return`
- `serviceScope.launch` (`Dispatchers.IO`):
  5. Lê uso diário somente se `managedApp.dailyLimitMinutes != null`
  6. Avalia `ruleEvaluator.evaluate(...)`
  7. Se `Blocked`: revalida `if (lastForegroundPackage != pkg) return@launch` (prevenção de bloqueio fantasma)
  8. Dispara `BlockingActivity.createIntent(...)` (`FLAG_ACTIVITY_NEW_TASK`, `FLAG_ACTIVITY_CLEAR_TOP`, `FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS`)
  9. Se `blockDebounceTracker.shouldRecord(pkg)` -> `usageHistoryRepository.recordBlockEvent(...)`

### `DailyResetScheduler` & `DailyResetWorker`
- `UNIQUE_WORK_NAME = "nodist_daily_reset_worker"`
- `PeriodicWorkRequestBuilder<DailyResetWorker>(24, TimeUnit.HOURS).setInitialDelay(initialDelayMs, MILLISECONDS).setConstraints(Constraints.NONE).build()`
- `ExistingPeriodicWorkPolicy.KEEP`
- `computeInitialDelayMillis(now: ZonedDateTime)`: próximo `00:05:00` local (`target = today.atTime(0, 5); if (!target.isAfter(now)) target = target.plusDays(1)`).
- `doWork()`: consolida união de apps ativos + apps com eventos ontem em `[startOfYesterday, startOfToday)`, executa `upsertDailySummaries`, e **somente após sucesso** executa `pruneBlockEventsOlderThan(cutoff90Days)`. Em exceção transitória, retorna `Result.retry()`.

---

## 4. Configurações Obrigatórias de Manifesto, Acessibilidade e Build

- **`AndroidManifest.xml`**:
  - Zero `android.permission.INTERNET`
  - `android:allowBackup="false"` (sem upload automático do SQLite para nuvem)
  - `<uses-permission android:name="android.permission.PACKAGE_USAGE_STATS" />` e `<uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />`
  - `<queries>` para `ACTION_MAIN` + `CATEGORY_LAUNCHER`
  - `BlockingActivity`: `exported="false"`, `launchMode="singleTask"`, `excludeFromRecents="true"`, `taskAffinity=""`
  - `NodistAccessibilityService`: `exported="true"`, `label="@string/accessibility_service_label"`, `permission="android.permission.BIND_ACCESSIBILITY_SERVICE"`
- **`res/xml/accessibility_service_config.xml`**:
  - `accessibilityEventTypes="typeWindowStateChanged"`
  - `accessibilityFeedbackType="feedbackGeneric"`
  - `canRetrieveWindowContent="false"`
  - `description="@string/accessibility_service_description"`
  - `notificationTimeout="100"`
  - Sem `android:packageNames` estático
- **`app/build.gradle.kts`**:
  - `minSdk = 26` (sem `coreLibraryDesugaring` / `desugar_jdk_libs`)
  - `ksp { arg("room.schemaLocation", "$projectDir/schemas") }`
  - Zero dependências de rede/telemetria/Hilt/Lottie
