# Quickstart & Validation Guide: Persistência Local (`SPEC 03`)

**Feature**: `003-local-data-persistence` | **Date**: 2026-12-31 | **Database**: `nodist.db` (`v1`)

---

## 1. Verificação de Schema Exportado, Build e Testes JVM

Na raiz do repositório (`/Users/diegoc/AndroidStudioProjects/nodist`):

```bash
# 1. Compilar com KSP (gera app/schemas/com.nodist.data.local.NodistDatabase/1.json) e rodar testes JVM
./gradlew testDebugUnitTest assembleDebug compileDebugAndroidTestKotlin

# 2. Confirmar que o schema v1 foi exportado pelo Room/KSP
ls -lh app/schemas/com.nodist.data.local.NodistDatabase/1.json
```

**Resultados esperados:**
- `app/schemas/com.nodist.data.local.NodistDatabase/1.json` gerado contendo exatamente as 4 tabelas (`managed_apps`, `block_schedules`, `block_events`, `daily_usage_summary`), FKs com `CASCADE` e todos os 5 índices da `SPEC 03`.
- `DayOfWeekMaskTest` passa validando `Seg–Sex = 62`, `Fim de semana = 65`, `Todos os dias = 127` e mapeamento `java.time.DayOfWeek` (`SUNDAY -> 1` até `SATURDAY -> 64`).
- `RuleEvaluatorTest`, `RuleValidatorTest` e `BlockDebounceTrackerTest` 100% verdes com zero warnings de compilação.
- `NodistDatabase.kt` **NÃO** utiliza `fallbackToDestructiveMigration()`.

---

## 2. Testes Instrumentados no Dispositivo Físico (Galaxy S23)

Como as colunas/tabelas da versão `1` foram alinhadas à `SPEC 03` (`managed_apps`, `is_active`, `timestamp`, `date`, `blocked_attempts`), faça uma reinstalação limpa antes de testar manualmente:

```bash
# Remover build de desenvolvimento anterior com schema antigo
/Users/diegoc/Library/Android/sdk/platform-tools/adb uninstall com.nodist || true

# Rodar todos os testes instrumentados (NodistDatabaseTest + DailyResetWorkerTest)
./gradlew connectedDebugAndroidTest

# Instalar build atualizado
./gradlew installDebug
```

**Cenários cobertos automaticamente em `NodistDatabaseTest` e `DailyResetWorkerTest`:**
1. Inserção/atualização de `ManagedAppEntity` com `daily_limit_minutes = null` e inteiro.
2. `observeActiveAppsWithSchedules()` ignora apps com `is_active = false`.
3. `ON DELETE CASCADE` em `managed_apps` remove registros de `block_schedules`, `block_events` e `daily_usage_summary`.
4. Janela semi-aberta `[startMillis, endMillis)` inclui `timestamp == startMillis` e exclui `timestamp == endMillis`.
5. `observeCountsGroupedByPackageInRange` agrupa corretamente por `package_name` em 1 única consulta.
6. Idempotência de `upsertAll` em `daily_usage_summary` na chave `(date, package_name)`.
7. Conversão de `BlockReason` via `NodistTypeConverters`.
8. `DailyResetWorker` consolida apps ativos + apps desativados com eventos ontem e remove `block_events` com mais de 90 dias preservando eventos recentes e todos os resumos.
