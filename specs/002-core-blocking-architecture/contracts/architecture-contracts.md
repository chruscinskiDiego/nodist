# Architecture & Component Contracts (`SPEC 02`)

**Feature**: `002-core-blocking-architecture` | **Date**: 2026-12-31 | **Package**: `com.nodist`

---

## 1. `RuleEvaluator` (`com.nodist.domain.evaluator.RuleEvaluator`)

Pure Kotlin — **proibido qualquer import `android.*`**.

```kotlin
interface RuleEvaluator {
    fun evaluate(
        dailyLimitMinutes: Int?,
        usedMinutesToday: Int,
        schedules: List<BlockSchedule>,
        currentMinuteOfDay: Int,
        currentDayOfWeek: Int,
        previousDayOfWeek: Int
    ): BlockDecision

    fun evaluate(
        app: ManagedApp,
        usedMinutesToday: Int,
        dayOfWeek: DayOfWeek,
        currentMinuteOfDay: Int
    ): BlockDecision

    fun isScheduleActive(
        schedule: BlockSchedule,
        currentMinuteOfDay: Int,
        currentDayOfWeek: Int,
        previousDayOfWeek: Int
    ): Boolean
}
```

### Regras Contratuais
1. `ManagedApp.isMonitoringEnabled == false` → `BlockDecision.Allowed`.
2. `dailyLimitMinutes != null && usedMinutesToday >= dailyLimitMinutes` → `BlockDecision.Blocked(BlockReason.DAILY_LIMIT, limitMinutes = dailyLimitMinutes)` (prioridade absoluta sobre `SCHEDULE`).
3. Intervalo normal (`start < end`): bloqueia se `(mask and currentDayOfWeek) != 0 && currentMinuteOfDay in start until end`.
4. Intervalo noturno (`start > end`, ex.: `22:00–07:00`): bloqueia se `((mask and currentDayOfWeek) != 0 && currentMinuteOfDay >= start) || ((mask and previousDayOfWeek) != 0 && currentMinuteOfDay < end)`.
5. Múltiplos intervalos ativos simultaneamente: retorna `BlockDecision.Blocked(BlockReason.SCHEDULE, unblockMinuteOfDay = ...)` escolhendo o término mais distante em minutos restantes.

---

## 2. `BlockDebounceTracker` (`com.nodist.service.BlockDebounceTracker`)

Pure Kotlin (zero `android.*`), testável na JVM em `BlockDebounceTrackerTest`.

```kotlin
class BlockDebounceTracker(
    private val windowMillis: Long = 5_000L
) {
    fun shouldRecord(packageName: String, nowEpochMillis: Long): Boolean
    fun clear()
}
```

---

## 3. `NodistAccessibilityService` (`com.nodist.service.NodistAccessibilityService`)

- **Escopo de Coroutine:** `CoroutineScope(SupervisorJob() + Dispatchers.IO)` criado em `onServiceConnected()`, cancelado em `onDestroy()`.
- **Cache em Memória:** `@Volatile` / `AtomicReference<Map<String, ManagedApp>>` sincronizado reativamente via `MonitoredAppRepository.observeEnabledApps()`.
- **Fast-Path (`O(1)`):**
  1. Aceita exclusivamente `AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED`.
  2. Descarta imediatamente se `packageName.isNullOrBlank()`, `packageName == applicationContext.packageName`, ou `BlockingActivity.isVisible`.
  3. Consulta `cachedApps[packageName] ?: return` em `O(1)`.
  4. Consulta `UsageStatsProvider.getTodayUsageMinutes(packageName)` apenas se `app.dailyLimitMinutes != null`.
  5. Avalia `RuleEvaluator.evaluate(...)`.
  6. Se `BlockDecision.Blocked`:
     - Dispara `BlockingActivity` com `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TOP | FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS | FLAG_ACTIVITY_NO_ANIMATION`.
     - Se `blockDebounceTracker.shouldRecord(packageName, nowEpochMs)` retornar `true`, insere `BlockEventEntity` em `block_events` via `UsageHistoryRepository` em `Dispatchers.IO`.

---

## 4. `BlockingActivity` (`com.nodist.ui.blocker.BlockingActivity`)

- Rastreia visibilidade via `@Volatile var isVisible: Boolean` (`onResume` → `true`, `onPause`/`onDestroy` → `false`).
- Extras: `EXTRA_PACKAGE_NAME`, `EXTRA_APP_NAME`, `EXTRA_BLOCK_REASON`, `EXTRA_LIMIT_MINUTES`, `EXTRA_UNBLOCK_MINUTE_OF_DAY`.
- Botão **"Voltar para o início"** e gesto/botão **Voltar** disparam `Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)` e chamam `finish()`.

---

## 5. Provedores de Sistema e DI Manual

- `com.nodist.di.AppContainer`: singletons lazy (`database`, `monitoredAppRepository`, `usageHistoryRepository`, `usageStatsProvider`, `installedAppsProvider`, `permissionChecker`, `ruleEvaluator`, `blockDebounceTracker`). Zero Hilt/Dagger.
- `com.nodist.data.system.UsageStatsProvider`: reconstrução via `UsageStatsManager.queryEvents` em `Dispatchers.IO`, tolerando revogação de permissão e apps desinstalados.
- `com.nodist.data.system.InstalledAppsProvider`: `ACTION_MAIN` + `CATEGORY_LAUNCHER`, excluindo `com.nodist`, tratando `NameNotFoundException`.
- `com.nodist.data.system.PermissionChecker`: verifica Acessibilidade (`com.nodist.service.NodistAccessibilityService`), Acesso ao Uso e Sobreposição, com zero warnings de depreciação em API 24–37.
- `com.nodist.service.DailyResetWorker`: `PeriodicWorkRequest` 24h (`ExistingPeriodicWorkPolicy.KEEP`, atraso inicial para `00:05` local), consolidando `block_events` + `UsageStatsProvider` em `daily_usage_summary` via `@Upsert`.
