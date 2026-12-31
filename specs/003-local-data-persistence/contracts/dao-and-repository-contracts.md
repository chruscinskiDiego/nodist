# DAO, Converter & Repository Contracts (`SPEC 03`)

**Feature**: `003-local-data-persistence` | **Date**: 2026-12-31 | **Package**: `com.nodist.data.local`

---

## 1. `NodistTypeConverters` (`data/local/converter/NodistTypeConverters.kt`)

```kotlin
class NodistTypeConverters {
    @TypeConverter
    fun fromBlockReason(reason: BlockReason): String = reason.name

    @TypeConverter
    fun toBlockReason(value: String): BlockReason = BlockReason.valueOf(value)
}
```

---

## 2. Contratos dos 4 DAOs (`data/local/dao/`)

### 2.1 `ManagedAppDao`
- `observeAll(): Flow<List<ManagedAppEntity>>` (`ORDER BY app_name COLLATE NOCASE ASC`)
- `observeActiveApps(): Flow<List<ManagedAppEntity>>` (`WHERE is_active = 1 ORDER BY app_name COLLATE NOCASE ASC`)
- `@Transaction observeActiveAppsWithSchedules(): Flow<List<ManagedAppWithSchedules>>` (`WHERE is_active = 1`)
- `observeByPackage(packageName: String): Flow<ManagedAppEntity?>`
- `getByPackage(packageName: String): ManagedAppEntity?`
- `getActiveApps(): List<ManagedAppEntity>`
- `getAll(): List<ManagedAppEntity>`
- `@Upsert upsert(app: ManagedAppEntity)`
- `setActive(packageName: String, isActive: Boolean)`
- `updateDailyLimit(packageName: String, limitMinutes: Int?)`
- `deleteByPackage(packageName: String)`

### 2.2 `BlockScheduleDao`
- `observeByPackage(packageName: String): Flow<List<BlockScheduleEntity>>` (`ORDER BY start_minute_of_day ASC, end_minute_of_day ASC`)
- `getEnabledByPackage(packageName: String): List<BlockScheduleEntity>`
- `@Upsert upsert(schedule: BlockScheduleEntity): Long`
- `setEnabled(scheduleId: Long, isEnabled: Boolean)`
- `deleteById(scheduleId: Long)`

### 2.3 `BlockEventDao`
- `@Insert insert(event: BlockEventEntity): Long`
- `observeCountInRange(startMillis: Long, endMillis: Long): Flow<Int>` (`timestamp >= :startMillis AND timestamp < :endMillis`)
- `observeCountByPackageInRange(packageName: String, startMillis: Long, endMillis: Long): Flow<Int>`
- `observeCountsGroupedByPackageInRange(startMillis: Long, endMillis: Long): Flow<List<PackageBlockCount>>` (`GROUP BY package_name`)
- `getPackagesWithEventsInRange(startMillis: Long, endMillis: Long): List<String>`
- `getCountByPackageInRange(packageName: String, startMillis: Long, endMillis: Long): Int`
- `deleteOlderThan(cutoffMillis: Long): Int`

### 2.4 `DailyUsageSummaryDao`
- `@Upsert upsert(summary: DailyUsageSummaryEntity)`
- `@Upsert upsertAll(summaries: List<DailyUsageSummaryEntity>)`
- `observeByDateRange(startDate: String, endDate: String): Flow<List<DailyUsageSummaryEntity>>`
- `observeByPackageInRange(packageName: String, startDate: String, endDate: String): Flow<List<DailyUsageSummaryEntity>>`
- `getByDate(date: String): List<DailyUsageSummaryEntity>`

---

## 3. Contratos dos Repositórios & Worker

### 3.1 `MonitoredAppRepository`
- `observeActiveAppsForProtection(): Flow<List<ManagedApp>>` — mapeia `observeActiveAppsWithSchedules()` **filtrando `schedules.filter { it.isEnabled }`** (para o cache em memória do `NodistAccessibilityService`).
- `observeEnabledApps(): Flow<List<ManagedApp>>` — apps ativos com seus intervalos para o Dashboard / seleção.
- `observeApp(packageName: String): Flow<ManagedApp?>` — combina `managedAppDao.observeByPackage` + `blockScheduleDao.observeByPackage` (exibe intervalos ativos e pausados na tela de edição).
- `setMonitoringEnabled(packageName, appName, enabled)`: usa `setActive(packageName, false)` ao desativar (preserva regras e histórico).
- `deleteManagedApp(packageName)`: executa `deleteByPackage(packageName)` com `ON DELETE CASCADE`.

### 3.2 `UsageHistoryRepository`
- `recordBlockEvent(packageName: String, reason: BlockReason, timestampEpochMs: Long)`
- `observeAvoidedAttemptsForDate(date, zoneId): Flow<Int>` (janela semi-aberta `[startOfDay, nextDayStart)`)
- `observeAvoidedAttemptsGroupedForDate(date, zoneId): Flow<Map<String, Int>>` (via `observeCountsGroupedByPackageInRange` — 1 query)
- `observeSummariesByDateRange(startDate: LocalDate, endDate: LocalDate): Flow<List<DailyUsageSummaryEntity>>`
- `observeSummariesByPackageInRange(packageName: String, startDate: LocalDate, endDate: LocalDate): Flow<List<DailyUsageSummaryEntity>>`
- `upsertDailySummaries(summaries: List<DailyUsageSummaryEntity>)` — valida `date` ISO `YYYY-MM-DD` e `totalUsageMinutes >= 0`, `blockedAttempts >= 0`.
- `pruneBlockEventsOlderThan(cutoffMillis: Long): Int` — delega para `blockEventDao.deleteOlderThan`.

### 3.3 `DailyResetWorker` (Pós-Consolidação)
1. Consolida `yesterday` para a união `managedAppDao.getActiveApps()` ∪ `blockEventDao.getPackagesWithEventsInRange(...)`.
2. Executa `usageHistoryRepository.upsertDailySummaries(summaries)`.
3. **Somente após o passo 2 suceder**, remove `block_events` anteriores a `today.minusDays(90)` (`atStartOfDay(zoneId)`).
