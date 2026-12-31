# Data Model: Camada de Persistência Local (`SPEC 03`)

**Feature**: `003-local-data-persistence` | **Date**: 2026-12-31 | **Database**: `nodist.db` (Room v1, `exportSchema = true`)

## 1. Diagrama Entidade-Relacionamento (`v1`)

```mermaid
erDiagram
    MANAGED_APPS ||--o{ BLOCK_SCHEDULES : "1:N (ON DELETE CASCADE)"
    MANAGED_APPS ||--o{ BLOCK_EVENTS : "1:N (ON DELETE CASCADE)"
    MANAGED_APPS ||--o{ DAILY_USAGE_SUMMARY : "1:N (ON DELETE CASCADE)"

    MANAGED_APPS {
        TEXT package_name PK
        TEXT app_name
        INTEGER daily_limit_minutes "nullable (1..1440)"
        INTEGER is_active "NOT NULL DEFAULT 1"
        INTEGER created_at "Epoch ms UTC"
    }

    BLOCK_SCHEDULES {
        INTEGER id PK "AUTOINCREMENT"
        TEXT package_name FK
        INTEGER start_minute_of_day "0..1439"
        INTEGER end_minute_of_day "0..1439, != start"
        INTEGER days_of_week_mask "1..127 (7-bit)"
        INTEGER is_enabled "NOT NULL DEFAULT 1"
    }

    BLOCK_EVENTS {
        INTEGER id PK "AUTOINCREMENT"
        TEXT package_name FK
        INTEGER timestamp "Epoch ms UTC"
        TEXT reason "BlockReason via TypeConverter"
    }

    DAILY_USAGE_SUMMARY {
        TEXT date PK "YYYY-MM-DD local"
        TEXT package_name PK,FK
        INTEGER total_usage_minutes ">= 0"
        INTEGER blocked_attempts ">= 0"
    }
```

## 2. Índices Obrigatórios

| Tabela | Nome do Índice | Colunas | Finalidade |
| :--- | :--- | :--- | :--- |
| `managed_apps` | `index_managed_apps_is_active` | `(is_active)` | Filtragem rápida de apps ativos no Dashboard e cache do serviço |
| `block_schedules` | `index_block_schedules_package_name_is_enabled` | `(package_name, is_enabled)` | Cobertura de FK + consulta de horários habilitados por app |
| `block_events` | `index_block_events_package_name_timestamp` | `(package_name, timestamp)` | Cobertura de FK + contagem/agrupamento por app no dia |
| `block_events` | `index_block_events_timestamp` | `(timestamp)` | Contagem global do dia, consolidação e limpeza `> 90 dias` |
| `daily_usage_summary` | `index_daily_usage_summary_package_name` | `(package_name)` | Cobertura de FK + consulta histórica por aplicativo |

## 3. Modelos Auxiliares de Leitura (`com.nodist.data.local.model`)

- `ManagedAppWithSchedules(@Embedded val app: ManagedAppEntity, @Relation(parentColumn = "package_name", entityColumn = "package_name") val schedules: List<BlockScheduleEntity>)`
- `PackageBlockCount(@ColumnInfo(name = "package_name") val packageName: String, @ColumnInfo(name = "blocked_count") val blockedCount: Int)`

## 4. Invariantes Pré-Persistência

- `managed_apps.package_name`: não vazio e `!= "com.nodist"`.
- `managed_apps.daily_limit_minutes`: `null` ou `1..1440`.
- `block_schedules.start_minute_of_day` e `end_minute_of_day`: ambos em `0..1439` e `start != end`.
- `block_schedules.days_of_week_mask`: `1..127` (Dom=`1`, Seg=`2`, Ter=`4`, Qua=`8`, Qui=`16`, Sex=`32`, Sáb=`64`).
- `daily_usage_summary.date`: string ISO-8601 local válida (`YYYY-MM-DD`, validada via `LocalDate.parse`).
- `daily_usage_summary.total_usage_minutes` e `blocked_attempts`: inteiros `>= 0`.
