# Domain & Service Contracts: Nodist MVP

**Feature**: `001-nodist-mvp` | **Date**: 2026-12-31

Define as fronteiras contratuais entre as camadas `domain/`, `data/` e `service/` para garantir
testabilidade isolada na JVM, zero *polling*, latência de interceptação < 300 ms e conformidade
estrita com a Constituição do Projeto.

---

## 1. Motor de Avaliação de Regras (`domain/RuleEvaluator.kt`)

**Restrição Constitucional:** ZERO imports de `android.*`. Deve ser 100% determinístico (recebe
`now: LocalDateTime` ou `(dayOfWeek: DayOfWeek, currentMinuteOfDay: Int)` explicitamente, sem
depender de relógio global).

```kotlin
interface RuleEvaluator {
    fun evaluate(
        rules: MonitoredAppRules,
        usageMinutesToday: Int,
        dayOfWeek: DayOfWeek,
        currentMinuteOfDay: Int
    ): EvaluationResult

    fun isScheduleActive(
        rule: ScheduleRule,
        dayOfWeek: DayOfWeek,
        currentMinuteOfDay: Int
    ): Boolean
}
```

### Garantias Contratuais de `RuleEvaluator`
1. Se `!rules.isMonitoringEnabled` -> retorna `EvaluationResult.Allowed`.
2. **Prioridade de Limite Diário (`FR-010`):** Se `rules.dailyLimitMinutes != null` e
   `usageMinutesToday >= rules.dailyLimitMinutes` -> retorna
   `EvaluationResult.Blocked(reason = BlockReason.DAILY_LIMIT, dailyLimitMinutes = rules.dailyLimitMinutes)`,
   mesmo que também haja um intervalo de horário ativo.
3. **Avaliação de Horários (`FR-009`):** Avalia todos os `ScheduleRule` com `isEnabled == true`.
   - Se nenhum estiver ativo -> retorna `EvaluationResult.Allowed`.
   - Se um ou mais estiverem ativos -> retorna `EvaluationResult.Blocked(reason = BlockReason.SCHEDULE, blockedUntilMinuteOfDay = ...)`, selecionando o horário de término aplicável (em caso de múltiplos intervalos simultâneos, o término mais distante em minutos restantes).
4. **Validação de Regras (`domain/RuleValidator.kt`):**
   - `validateDailyLimit(minutes: Int?): ValidationResult` -> válido se `null` ou `minutes in 1..1440`.
   - `validateSchedule(startMinuteOfDay: Int, endMinuteOfDay: Int, mask: WeekdayMask): ValidationResult` -> válido se ambos em `0..1439`, `start != end` e `mask.isValid()`.

---

## 2. Debounce de Tentativas Bloqueadas (`domain/BlockAttemptDebouncer.kt`)

Componente puro em `domain/` (testável unitariamente sem Android SDK) utilizado pelo serviço de
acessibilidade para cumprir `FR-013`.

```kotlin
class BlockAttemptDebouncer(
    private val windowMillis: Long = 5_000L
) {
    /**
     * Retorna true se esta interceptação deve ser registrada no banco local,
     * atualizando o último timestamp registrado para [packageName].
     * Retorna false se ocorreu outro registro para o mesmo pacote dentro de [windowMillis].
     */
    fun shouldRecord(packageName: String, nowEpochMillis: Long): Boolean
}
```

---

## 3. Leitor de Tempo de Uso (`data/system/UsageStatsReader.kt`)

Abstrai o acesso ao `UsageStatsManager` do Android para uso pelo Dashboard, pelo
`NodistAccessibilityService` e pelo `DailyResetWorker`.

```kotlin
interface UsageStatsReader {
    /**
     * Retorna o tempo de uso em minutos (arredondado para baixo ou precisão de minutos inteiros)
     * desde 00:00:00 local de hoje até [nowEpochMillis] para um pacote específico.
     */
    suspend fun getTodayUsageMinutes(packageName: String, nowEpochMillis: Long = System.currentTimeMillis()): Int

    /**
     * Retorna o mapa <packageName -> minutos usados> desde 00:00:00 local de hoje para um conjunto
     * de pacotes monitorados em uma única leitura de eventos do sistema.
     */
    suspend fun getTodayUsageMinutesBatch(
        packageNames: Set<String>,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): Map<String, Int>

    /**
     * Retorna o mapa <packageName -> minutos usados> para uma data civil local fechada (00:00..23:59:59.999).
     * Usado pelo DailyResetWorker na consolidação à meia-noite.
     */
    suspend fun getUsageMinutesForDate(
        packageNames: Set<String>,
        date: LocalDate
    ): Map<String, Int>
}
```

### Garantias Contratuais de `UsageStatsReader`
- Executa sempre em `Dispatchers.IO` (nunca bloqueia a Main Thread).
- Se a permissão `PACKAGE_USAGE_STATS` estiver revogada, retorna `0` / mapa vazio de forma segura sem lançar exceção (`FR-003`).
- Reconstrói sessões via `UsageStatsManager.queryEvents(...)` com *lookback* pré-meia-noite para precisão exata na fronteira de `00:00:00` local.

---

## 4. Provedor de Apps Instalados e Monitor de Permissões (`data/system/`)

```kotlin
data class InstalledAppInfo(
    val packageName: String,
    val appName: String
)

interface InstalledAppsProvider {
    /**
     * Lista apps com ACTION_MAIN + CATEGORY_LAUNCHER, excluindo o próprio Nodist,
     * ordenados alfabeticamente por nome.
     */
    suspend fun getLaunchableApps(): List<InstalledAppInfo>

    /**
     * Verifica se um pacote ainda está instalado (tratamento de app desinstalado — FR-019).
     */
    fun isAppInstalled(packageName: String): Boolean
}

interface PermissionMonitor {
    fun getCurrentStatus(): PermissionStatus
    fun createAccessibilitySettingsIntent(): Intent
    fun createUsageAccessSettingsIntent(): Intent
    fun createOverlaySettingsIntent(): Intent
}
```

---

## 5. Serviço de Acessibilidade (`service/NodistAccessibilityService.kt`)

### Contrato de Eventos e Desempenho
- **Evento escutado exclusivamente:** `AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED`.
- **Zero Polling:** Nenhum `Timer`, `Handler.postDelayed` recorrente, `while(true)` ou `delay()` em loop.
- **Cache Reativo em Memória:**
  - Ao conectar (`onServiceConnected`), coleta `monitoredAppRepository.observeEnabledAppsWithRules()` em `CoroutineScope(SupervisorJob() + Dispatchers.Default)` e mantém um mapa imutável em memória (`AtomicReference<Map<String, MonitoredAppRules>>`).
- **Fluxo de Interceptação (`onAccessibilityEvent`):**
  1. Extrai `packageName = event.packageName?.toString()`. Se nulo, vazio ou igual a `applicationContext.packageName` -> retorna imediatamente.
  2. Consulta `rules = cachedRules.get()[packageName]`. Se nulo -> retorna imediatamente (< 1 ms).
  3. Lança verificação leve na coroutine do serviço:
     - Se `rules.dailyLimitMinutes != null`: obtém `usageMinutesToday = usageStatsReader.getTodayUsageMinutes(packageName)`.
     - Caso contrário: `usageMinutesToday = 0` (dispensa chamada ao `UsageStatsManager`).
     - Avalia `result = ruleEvaluator.evaluate(rules, usageMinutesToday, now.dayOfWeek, nowMinuteOfDay)`.
     - Se `result is EvaluationResult.Blocked`:
       1. Inicia `BlockActivity` imediatamente com extras (`EXTRA_PACKAGE_NAME`, `EXTRA_APP_NAME`, `EXTRA_REASON`, `EXTRA_DAILY_LIMIT_MINUTES`, `EXTRA_BLOCKED_UNTIL_MINUTE`).
       2. Se `debouncer.shouldRecord(packageName, nowMs)` retornar `true`, persiste `BlockedAttemptEntity` de forma assíncrona no Room (`Dispatchers.IO`).

---

## 6. Worker de Consolidação Diária (`service/DailyResetWorker.kt`)

- **Identificador único:** `"nodist_daily_consolidation"`
- **Política:** `PeriodicWorkRequest` de 24 horas com `ExistingPeriodicWorkPolicy.KEEP` e `initialDelay` alinhado ao próximo `00:05` local.
- **Contrato de Execução (`doWork`):**
  1. Determina `yesterday = LocalDate.now().minusDays(1)`.
  2. Obtém o conjunto de pacotes relevantes (todos os pacotes monitorados + quaisquer pacotes com tentativas registradas em `yesterday`).
  3. Consulta `usageStatsReader.getUsageMinutesForDate(packages, yesterday)` e a contagem de `blocked_attempts` no intervalo `[startOfYesterday, endOfYesterday)`.
  4. Executa `@Upsert` em lote em `daily_usage_summaries` para cada pacote com `(date_iso = yesterday.toString(), package_name = pkg)`.
  5. Retorna `Result.success()` (ou `Result.retry()` apenas em erro transitório de I/O).
