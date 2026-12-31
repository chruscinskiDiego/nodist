# Data Model: Alinhamento Arquitetural (`SPEC 02`)

**Feature**: `002-core-blocking-architecture` | **Date**: 2026-12-31 | **Package**: `com.nodist`

## 1. Schema Room (`nodist.db`, versão `1`)

Alinha as 4 tabelas SQLite locais às nomenclaturas oficiais da `SPEC 02`:

```mermaid
erDiagram
    MONITORED_APPS ||--o{ BLOCK_SCHEDULES : "1:N (ON DELETE CASCADE)"
    MONITORED_APPS ||--o{ BLOCK_EVENTS : "1:N lógico (preserva histórico)"
    MONITORED_APPS ||--o{ DAILY_USAGE_SUMMARY : "1:N lógico (PK composta)"

    MONITORED_APPS {
        TEXT package_name PK
        TEXT app_name
        INTEGER is_monitoring_enabled
        INTEGER daily_limit_minutes "nullable, 1..1440"
        INTEGER created_at_epoch_ms
        INTEGER updated_at_epoch_ms
    }

    BLOCK_SCHEDULES {
        INTEGER id PK "autoGenerate"
        TEXT package_name FK
        INTEGER start_minute_of_day "0..1439"
        INTEGER end_minute_of_day "0..1439"
        INTEGER days_of_week_mask "1..127 (7-bit)"
        INTEGER is_enabled
    }

    BLOCK_EVENTS {
        INTEGER id PK "autoGenerate"
        TEXT package_name
        INTEGER timestamp_epoch_ms
        TEXT reason "DAILY_LIMIT | SCHEDULE"
    }

    DAILY_USAGE_SUMMARY {
        TEXT date_iso PK "YYYY-MM-DD"
        TEXT package_name PK
        INTEGER total_usage_minutes ">= 0"
        INTEGER blocked_attempts_count ">= 0"
    }
```

## 2. Mapeamento de Migração de Entidades (`001` → `002`)

| Entidade Anterior (`com.example.nodist`) | Nova Entidade (`com.nodist`) | Tabela SQLite | Regras / Índices Preservados |
| :--- | :--- | :--- | :--- |
| `MonitoredAppEntity` | `MonitoredAppEntity` | `monitored_apps` | PK `package_name` (exclui `com.nodist`), `daily_limit_minutes` nulo ou `1..1440` |
| `ScheduleRuleEntity` | `BlockScheduleEntity` | `block_schedules` | FK `package_name -> monitored_apps` com `ON DELETE CASCADE`, índice `package_name`, `start != end`, `0..1439`, `days_of_week_mask in 1..127` |
| `BlockedAttemptEntity` | `BlockEventEntity` | `block_events` | Sem `CASCADE DELETE`, índices `timestamp_epoch_ms` e `(package_name, timestamp_epoch_ms)`, `reason` in `{"DAILY_LIMIT", "SCHEDULE"}` |
| `DailyUsageSummaryEntity` | `DailyUsageSummaryEntity` | `daily_usage_summary` | PK composta `(date_iso, package_name)`, `@Upsert` idempotente, contadores `>= 0` |

## 3. Modelos de Domínio Puros (`com.nodist.domain.model`)

Zero imports de `android.*`:

- `enum class BlockReason { DAILY_LIMIT, SCHEDULE }`
- `sealed interface BlockDecision`:
  - `data object Allowed : BlockDecision`
  - `data class Blocked(val reason: BlockReason, val limitMinutes: Int? = null, val unblockMinuteOfDay: Int? = null) : BlockDecision`
- `data class WeekdayMask(val bits: Int)`:
  - `SUNDAY = 1 shl 0` .. `SATURDAY = 1 shl 6` (`bits in 1..127`)
- `data class BlockSchedule(val id: Long = 0L, val startMinuteOfDay: Int, val endMinuteOfDay: Int, val daysOfWeek: WeekdayMask, val isEnabled: Boolean = true)`
- `data class ManagedApp(val packageName: String, val appName: String, val isMonitoringEnabled: Boolean, val dailyLimitMinutes: Int?, val schedules: List<BlockSchedule>)`
- `data class PermissionStatus(val accessibilityEnabled: Boolean = false, val usageStatsEnabled: Boolean = false, val overlayEnabled: Boolean = false)` (`val allGranted: Boolean`)
