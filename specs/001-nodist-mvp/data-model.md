# Data Model: Nodist MVP

**Feature**: `001-nodist-mvp` | **Date**: 2026-12-31 | **Storage**: SQLite local via Room (100% Offline)

## 1. Visão Geral das Entidades

O banco de dados local (`nodist.db`, versão `1`) possui 4 tabelas Room que servem como fonte única
de verdade para regras de bloqueio, monitoramento e histórico local.

```mermaid
erDiagram
    MONITORED_APPS ||--o{ SCHEDULE_RULES : "possui 0..N"
    MONITORED_APPS ||--o{ BLOCKED_ATTEMPTS : "registra 0..N (por package_name)"
    MONITORED_APPS ||--o{ DAILY_USAGE_SUMMARIES : "consolida 0..N (por package_name)"

    MONITORED_APPS {
        TEXT package_name PK
        TEXT app_name
        INTEGER is_monitoring_enabled
        INTEGER daily_limit_minutes "nullable"
        INTEGER created_at_epoch_ms
        INTEGER updated_at_epoch_ms
    }

    SCHEDULE_RULES {
        INTEGER id PK "autoGenerate"
        TEXT package_name FK
        INTEGER start_minute_of_day "0..1439"
        INTEGER end_minute_of_day "0..1439"
        INTEGER days_of_week_mask "1..127 (7-bit)"
        INTEGER is_enabled
    }

    BLOCKED_ATTEMPTS {
        INTEGER id PK "autoGenerate"
        TEXT package_name
        INTEGER timestamp_epoch_ms
        TEXT reason "DAILY_LIMIT | SCHEDULE"
    }

    DAILY_USAGE_SUMMARIES {
        TEXT date_iso PK "YYYY-MM-DD"
        TEXT package_name PK
        INTEGER total_usage_minutes
        INTEGER blocked_attempts_count
    }
```

---

## 2. Especificação das Entidades Room (`data/local/entity/`)

### 2.1 `MonitoredAppEntity` (tabela `monitored_apps`)

Representa um aplicativo instalado selecionado pelo usuário para monitoramento.

| Coluna | Tipo Kotlin | Tipo SQLite | Restrições | Descrição |
| :--- | :--- | :--- | :--- | :--- |
| `package_name` | `String` | `TEXT` | `PRIMARY KEY`, não vazio | Identificador único do pacote Android (ex.: `com.instagram.android`). |
| `app_name` | `String` | `TEXT` | `NOT NULL` | Último nome legível conhecido (fallback seguro se o app for desinstalado). |
| `is_monitoring_enabled` | `Boolean` | `INTEGER` | `NOT NULL`, default `true` | Define se o monitoramento está ativo para o pacote. |
| `daily_limit_minutes` | `Int?` | `INTEGER` | `NULLABLE`, se não nulo `1..1440` | Limite máximo diário em minutos; `null` significa sem limite diário. |
| `created_at_epoch_ms` | `Long` | `INTEGER` | `NOT NULL` | Instante de criação do registro (epoch ms). |
| `updated_at_epoch_ms` | `Long` | `INTEGER` | `NOT NULL` | Última atualização de configuração (epoch ms). |

**Regras de validação:**
- `packageName` NUNCA pode ser igual ao `applicationId` do Nodist (`com.example.nodist`).
- `dailyLimitMinutes`, quando presente, DEVE estar no intervalo `1..1440`.

---

### 2.2 `ScheduleRuleEntity` (tabela `schedule_rules`)

Representa um intervalo de horário recorrente associado a um aplicativo monitorado.

| Coluna | Tipo Kotlin | Tipo SQLite | Restrições | Descrição |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `Long` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT` | Identificador da regra de horário. |
| `package_name` | `String` | `TEXT` | `FOREIGN KEY -> monitored_apps(package_name) ON DELETE CASCADE`, indexado | Pacote ao qual a regra pertence. |
| `start_minute_of_day` | `Int` | `INTEGER` | `NOT NULL`, `0..1439` | Hora/minuto de início convertido (`hour * 60 + minute`). |
| `end_minute_of_day` | `Int` | `INTEGER` | `NOT NULL`, `0..1439` | Hora/minuto de término convertido (`hour * 60 + minute`). |
| `days_of_week_mask` | `Int` | `INTEGER` | `NOT NULL`, `1..127` | Máscara de bits de dias da semana (Dom=1, Seg=2, Ter=4, Qua=8, Qui=16, Sex=32, Sáb=64). |
| `is_enabled` | `Boolean` | `INTEGER` | `NOT NULL`, default `true` | Permite pausar o intervalo sem excluí-lo. |

**Regras de validação:**
- `startMinuteOfDay in 0..1439` e `endMinuteOfDay in 0..1439`.
- `startMinuteOfDay != endMinuteOfDay` (intervalo de duração zero é inválido).
- `daysOfWeekMask in 1..127` (pelo menos 1 dia da semana selecionado).
- **Intervalo diurno (`start < end`):** bloqueia quando `day` está em `daysOfWeekMask` e `currentMinute in start until end`.
- **Intervalo noturno (`start > end`, cruza meia-noite):** bloqueia quando (`day` está em `daysOfWeekMask` e `currentMinute >= start`) **OU** (`day.previousDay()` está em `daysOfWeekMask` e `currentMinute < end`).

---

### 2.3 `BlockedAttemptEntity` (tabela `blocked_attempts`)

Registra cada interceptação efetiva realizada pelo serviço de bloqueio.

| Coluna | Tipo Kotlin | Tipo SQLite | Restrições | Descrição |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `Long` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT` | Identificador do evento. |
| `package_name` | `String` | `TEXT` | `NOT NULL`, indexado | Pacote bloqueado (sem `CASCADE DELETE` para preservar contagem do dia). |
| `timestamp_epoch_ms` | `Long` | `INTEGER` | `NOT NULL`, indexado | Timestamp exato da interceptação (epoch ms). |
| `reason` | `String` | `TEXT` | `NOT NULL` (`DAILY_LIMIT` \| `SCHEDULE`) | Motivo prioritário do bloqueio. |

**Índices recomendados:**
- `Index(value = ["timestamp_epoch_ms"])` — acelera a contagem reativa de *Tentativas Evitadas Hoje* (`WHERE timestamp_epoch_ms >= :startOfDay AND timestamp_epoch_ms < :endOfDay`).
- `Index(value = ["package_name", "timestamp_epoch_ms"])` — acelera a consolidação diária por pacote no `DailyResetWorker`.

---

### 2.4 `DailyUsageSummaryEntity` (tabela `daily_usage_summaries`)

Armazena a consolidação diária sem duplicidades por `(date_iso, package_name)`.

| Coluna | Tipo Kotlin | Tipo SQLite | Restrições | Descrição |
| :--- | :--- | :--- | :--- | :--- |
| `date_iso` | `String` | `TEXT` | `PRIMARY KEY` (parte 1), formato `YYYY-MM-DD` | Data civil local consolidada. |
| `package_name` | `String` | `TEXT` | `PRIMARY KEY` (parte 2) | Pacote do aplicativo consolidado. |
| `total_usage_minutes` | `Int` | `INTEGER` | `NOT NULL`, `>= 0` | Total de minutos usados naquela data. |
| `blocked_attempts_count` | `Int` | `INTEGER` | `NOT NULL`, `>= 0` | Total de tentativas bloqueadas naquela data. |

**Garantia de Idempotência:**
- Chave primária composta `(date_iso, package_name)` com `@Upsert`, assegurando `SC-005` (zero registros duplicados sob reexecuções do `DailyResetWorker`).

---

## 3. Modelos de Domínio Puros (`domain/model/`)

Todos os modelos abaixo são **100% independentes do Android SDK** (apenas Kotlin padrão + `java.time`):

- `enum class BlockReason { DAILY_LIMIT, SCHEDULE }`
- `data class WeekdayMask(val bits: Int)`:
  - Constantes: `SUNDAY = 1 shl 0`, `MONDAY = 1 shl 1`, `TUESDAY = 1 shl 2`, `WEDNESDAY = 1 shl 3`, `THURSDAY = 1 shl 4`, `FRIDAY = 1 shl 5`, `SATURDAY = 1 shl 6`.
  - Métodos puros: `contains(day: DayOfWeek): Boolean`, `withDay(day: DayOfWeek, selected: Boolean): WeekdayMask`, `isValid(): Boolean`.
- `data class ScheduleRule(val id: Long, val startMinuteOfDay: Int, val endMinuteOfDay: Int, val daysOfWeek: WeekdayMask, val isEnabled: Boolean)`
- `data class MonitoredAppRules(val packageName: String, val appName: String, val isMonitoringEnabled: Boolean, val dailyLimitMinutes: Int?, val schedules: List<ScheduleRule>)`
- `sealed interface EvaluationResult`:
  - `data object Allowed : EvaluationResult`
  - `data class Blocked(val reason: BlockReason, val dailyLimitMinutes: Int? = null, val blockedUntilMinuteOfDay: Int? = null) : EvaluationResult`
- `data class PermissionStatus(val accessibilityEnabled: Boolean, val usageStatsEnabled: Boolean, val overlayEnabled: Boolean)`:
  - Propriedade derivada `val allGranted: Boolean get() = accessibilityEnabled && usageStatsEnabled && overlayEnabled`

---

## 4. Transições de Estado

### 4.1 Estado de Proteção do Aplicativo
- `ONBOARDING_REQUIRED` (primeira abertura ou `!allGranted` na entrada inicial) -> usuário concede as 3 permissões -> `PROTECTED_ACTIVE`
- `PROTECTED_ACTIVE` -> usuário ou sistema revoga qualquer permissão em segundo plano -> `ATTENTION_NEEDED` (exibe alerta discreto no Dashboard sem travar)
- `ATTENTION_NEEDED` -> usuário reativa a permissão revogada e retorna ao app -> `PROTECTED_ACTIVE`

### 4.2 Estado de Bloqueio de um Aplicativo Monitorado
- `MONITORING_OFF`: `isMonitoringEnabled == false` -> sempre `Allowed`.
- `MONITORING_ON_ALLOWED`: `isMonitoringEnabled == true`, uso hoje `< dailyLimitMinutes` (ou sem limite) e nenhum intervalo ativo corresponde ao horário atual.
- `MONITORING_ON_BLOCKED_DAILY_LIMIT`: `usageMinutesToday >= dailyLimitMinutes` -> bloqueado até `00:00` local do dia seguinte (tem prioridade sobre `SCHEDULE`).
- `MONITORING_ON_BLOCKED_SCHEDULE`: dentro de ao menos um `ScheduleRule` ativo -> bloqueado até `endMinuteOfDay` do intervalo ativo (quando múltiplos intervalos se sobrepõem, informar o horário de término mais distante entre os intervalos ativos no momento).
- `UNINSTALLED`: pacote não encontrado via `PackageManager` -> ocultado graciosamente da lista ativa do Dashboard sem lançar exceção, preservando histórico já consolidado.
