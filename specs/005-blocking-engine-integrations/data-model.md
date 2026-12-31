# Data Model & Pure Domain Contracts (`005-blocking-engine-integrations`)

**Date**: 2026-12-31 | **Feature**: `005-blocking-engine-integrations` | **Spec**: [spec.md](spec.md)

Esta especificação não altera o esquema Room v1 estabelecido em `003-local-data-persistence`. Abaixo estão os modelos puros de domínio e de cálculo de sessão introduzidos ou endurecidos pela `SPEC 05`.

---

## 1. Validação Tipada de Domínio (`com.nodist.domain.evaluator`)

### `ValidationError`
```kotlin
enum class ValidationError {
    EMPTY_PACKAGE_NAME,
    SELF_BLOCK_NOT_ALLOWED,
    INVALID_DAILY_LIMIT,
    INVALID_MINUTE_OF_DAY,
    SAME_START_AND_END_TIME,
    EMPTY_DAYS_MASK
}
```

### `ValidationResult`
```kotlin
sealed interface ValidationResult {
    data object Valid : ValidationResult
    data class Invalid(
        val errorCode: ValidationError,
        val message: String
    ) : ValidationResult
}
```

### Invariantes (`RuleValidator`)
- `validatePackageName(packageName: String, ownPackageName: String)`:
  - `packageName.isBlank()` -> `Invalid(ValidationError.EMPTY_PACKAGE_NAME, ...)`
  - `packageName == ownPackageName` -> `Invalid(ValidationError.SELF_BLOCK_NOT_ALLOWED, ...)`
- `validateDailyLimit(minutes: Int?)`:
  - `null` -> `Valid`
  - `minutes in 1..1440` -> `Valid`
  - Caso contrário -> `Invalid(ValidationError.INVALID_DAILY_LIMIT, ...)`
- `validateSchedule(startMinuteOfDay: Int, endMinuteOfDay: Int, daysOfWeek: WeekdayMask)`:
  - `startMinuteOfDay !in 0..1439 || endMinuteOfDay !in 0..1439` -> `Invalid(ValidationError.INVALID_MINUTE_OF_DAY, ...)`
  - `startMinuteOfDay == endMinuteOfDay` -> `Invalid(ValidationError.SAME_START_AND_END_TIME, ...)`
  - `!daysOfWeek.isValid()` (`bits !in 1..127`) -> `Invalid(ValidationError.EMPTY_DAYS_MASK, ...)`

---

## 2. Cálculo Puro de Sessões de Uso (`com.nodist.data.system`)

### `UsageEventType` & `RawUsageEvent`
```kotlin
enum class UsageEventType {
    RESUMED,
    PAUSED,
    STOPPED,
    SCREEN_OFF
}

data class RawUsageEvent(
    val packageName: String?,
    val className: String?,
    val timestampMillis: Long,
    val type: UsageEventType
)
```

### Estado Interno de Sessão (`OpenSession`)
```kotlin
private data class OpenSession(
    val sessionStartMillis: Long,
    val currentClassName: String?
)
```

### Regras de Transição (`UsageSessionCalculator.calculateUsageMinutes`)
- Parâmetros:
  - `events: Iterable<RawUsageEvent>` (ordem cronológica)
  - `targetPackages: Set<String>`
  - `windowStartMillis: Long`
  - `windowEndMillis: Long`
  - `closeOpenSessionsAtMillis: Long? = windowEndMillis`
- Transições:
  1. **`RESUMED`** (`packageName in targetPackages`):
     - Se não houver `OpenSession` para `pkg`: cria `OpenSession(timestampMillis, className)`.
     - Se já houver `OpenSession` para `pkg` (troca interna de Activity): atualiza apenas `currentClassName = className`, mantendo `sessionStartMillis`.
  2. **`PAUSED` / `STOPPED`** (`packageName in targetPackages`):
     - Busca `open = openSessions[pkg]`.
     - Se `open != null` e `(className == null || open.currentClassName == null || className == open.currentClassName)`:
       - Remove `openSessions[pkg]` e acumula duração recortada a `[windowStartMillis, windowEndMillis]` (somente se `clampedEnd > clampedStart`).
     - Caso `PAUSED` pertença a uma Activity anterior diferente de `open.currentClassName`: ignora para não encerrar a sessão ativa prematuramente.
     - Se não houver `open` (evento órfão): ignora.
  3. **`SCREEN_OFF`**:
     - Para toda `OpenSession` ativa, acumula duração recortada entre `sessionStartMillis` e `timestampMillis` (limitado à janela) e limpa `openSessions`.
  4. **Fechamento no fim da janela**:
     - Se `closeOpenSessionsAtMillis != null`: fecha toda `OpenSession` remanescente usando `minOf(closeOpenSessionsAtMillis, windowEndMillis)` como limite final, acumulando apenas durações positivas.
  5. **Conversão para minutos**:
     - `targetPackages.associateWith { pkg -> ((totalMillisByPackage[pkg] ?: 0L) / 60_000L).toInt() }` (**truncamento**).

---

## 3. Estado em Memória do Motor de Interceptação (`com.nodist.service`)

- **`activeRulesCache: Map<String, ManagedApp>` (`@Volatile`)**:
  - Sincronizado reativamente a partir de `monitoredAppRepository.observeActiveAppsForProtection()` (apenas apps com `isActive == true` e intervalos com `isEnabled == true`).
  - Lookup `O(1)` na Main Thread sem nenhuma consulta SQLite.
- **`lastForegroundPackage: String?` (`@Volatile`)**:
  - Atualizado na Main Thread para todo evento `TYPE_WINDOW_STATE_CHANGED` cujo pacote não seja nulo, vazio, o próprio Nodist ou `"com.android.systemui"`.
  - Revalidado antes de chamar `startActivity(BlockingActivity)` para prevenir bloqueios fantasma.
- **`BlockDebounceTracker`**:
  - `lastRecordedByPackage: MutableMap<String, Long>` protegido por `@Synchronized`.
  - Chave: `packageName`; valor: timestamp monotônico (`SystemClock.elapsedRealtime()`) da última gravação efetiva em `block_events`.
