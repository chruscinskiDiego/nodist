# Phase 0 Research: Modelo de Dados e Persistência (`SPEC 03`)

**Feature**: `003-local-data-persistence` | **Date**: 2026-12-31 | **Spec**: [spec.md](spec.md)

Decisões técnicas para alinhar integralmente a camada `com.nodist.data.local` do Nodist à **SPEC 03**
(Room 2.8.4 + KSP 2.3.6 sobre SQLite local, `nodist.db`, versão `1`).

---

## 1. Exportação Versionada do Schema Room (`exportSchema = true` + KSP)

- **Decision**: Ativar `exportSchema = true` no `@Database` de `NodistDatabase` e configurar `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` em `app/build.gradle.kts`, versionando `app/schemas/com.nodist.data.local.NodistDatabase/1.json` no Git e proibindo `fallbackToDestructiveMigration()` em produção.
- **Rationale**:
  - Permite `AutoMigration` e `MigrationTestHelper` quando a Fase 2 adicionar colunas (`session_limit_minutes`, `cooldown_minutes`) ou novas tabelas sem perder regras/histórico do usuário (`FR-012`, `SC-005`).
  - Funciona nativamente com KSP `2.3.6` e Room `2.8.4` em AGP `9.5.3` sem adicionar nenhuma dependência extra.
- **Alternatives considered**:
  - Manter `exportSchema = false`: Impede auditoria automatizada de schema e dificulta migrações seguras na Fase 2.

---

## 2. Alinhamento Exato de Tabelas, Colunas, Índices e FKs (`ON DELETE CASCADE`)

- **Decision**: Alinhar as 4 entidades Room exatamente ao DDL da `SPEC 03`:
  - `ManagedAppEntity` → `managed_apps` (`package_name`, `app_name`, `daily_limit_minutes`, `is_active` DEFAULT `1`, `created_at`, índice `index_managed_apps_is_active`).
  - `BlockScheduleEntity` → `block_schedules` (FK `ON DELETE CASCADE`, índice composto `index_block_schedules_package_name_is_enabled` em `(package_name, is_enabled)`, `is_enabled` DEFAULT `1`).
  - `BlockEventEntity` → `block_events` (FK `ON DELETE CASCADE`, coluna `timestamp`, `reason: BlockReason` via `NodistTypeConverters`, índices `index_block_events_package_name_timestamp` e `index_block_events_timestamp`).
  - `DailyUsageSummaryEntity` → `daily_usage_summary` (PK composta `(date, package_name)`, FK `ON DELETE CASCADE`, índice `index_daily_usage_summary_package_name`, colunas `total_usage_minutes` e `blocked_attempts`).
- **Rationale**:
  - Cumpre integralmente `FR-002`–`FR-006` e `SC-001`: desativar monitoramento usa `UPDATE is_active = 0` (preserva regras e histórico), enquanto `DELETE` definitivo em `managed_apps` limpa todas as 3 tabelas filhas em cascata sem registros órfãos.
  - Índices nomeados explicitamente satisfazem cobertura de todas as FKs (eliminando warnings do Room) e aceleram queries do Dashboard e do `DailyResetWorker`.
- **Alternatives considered**:
  - Manter `block_events` e `daily_usage_summary` sem FK: Deixaria registros órfãos após exclusão definitiva de um aplicativo desinstalado, violando `FR-006` / `SC-001`.

---

## 3. Conversor de Tipos Explícito (`NodistTypeConverters`)

- **Decision**: Criar `com.nodist.data.local.converter.NodistTypeConverters` convertendo `BlockReason` ↔ `String` via `.name` e `BlockReason.valueOf(...)`, registrado via `@TypeConverters(NodistTypeConverters::class)` em `NodistDatabase`.
- **Rationale**:
  - Mantém `BlockEventEntity.reason` fortemente tipado como `BlockReason` no Kotlin e persistido como `TEXT` legível (`"DAILY_LIMIT"`, `"SCHEDULE"`), seguro para adição de novos valores na Fase 2 sem corromper registros existentes (`FR-004`).
- **Alternatives considered**:
  - Persistir como `Int` ordinal ou `String` solta na entidade: Ordinal quebra ao reordenar enum; `String` solta perde segurança de tipo no DAO/repositório.

---

## 4. Separação de Leitura para Cache Ativo vs. Tela de Configuração

- **Decision**: Criar `ManagedAppWithSchedules` em `data/local/model/` e expor no repositório:
  - `observeActiveAppsForProtection()`: usa `observeActiveAppsWithSchedules()` filtrando `schedules.filter { it.isEnabled }` ao alimentar o cache em memória do `NodistAccessibilityService` (`FR-007`).
  - `observeApp(packageName)`: combina `managedAppDao.observeByPackage(pkg)` + `blockScheduleDao.observeByPackage(pkg)` preservando intervalos pausados na `AppRuleConfigScreen` para que o usuário possa reativá-los.
- **Rationale**:
  - Room `@Relation` retorna todos os filhos (`is_enabled = 0` e `1`); filtrar na camada de repositório mantém o cache do serviço enxuto e evita trabalho redundante no `RuleEvaluator`, sem esconder regras pausadas na tela de edição.
- **Alternatives considered**:
  - Filtrar `isEnabled` na UI: Acoplaria regra de negócio à camada de apresentação.

---

## 5. Eliminação de N+1 no Dashboard (`PackageBlockCount`) e Retenção de 90 Dias

- **Decision**:
  - Adicionar `PackageBlockCount` (`data/local/model/PackageBlockCount.kt`) e `BlockEventDao.observeCountsGroupedByPackageInRange(...)` para obter contagens de bloqueio por aplicativo em uma única query `GROUP BY` (`FR-009`, `SC-004`).
  - Adicionar `BlockEventDao.deleteOlderThan(cutoffMillis)` e executá-lo no `DailyResetWorker` **somente após** `upsertAll(summaries)` concluir com sucesso, usando janela de retenção de **90 dias** (`LocalDate.now().minusDays(90)` em `ZoneId.systemDefault()`, `FR-010`, `SC-003`).
- **Rationale**:
  - Mantém `nodist.db` leve ao longo de anos de uso, preserva 90 dias de timestamps brutos para futuros *Horários de Pico* da Fase 2 e garante segurança transacional/sequencial (nunca apaga eventos se a consolidação falhar).
- **Alternatives considered**:
  - Manter eventos brutos indefinidamente ou apagar após 7 dias: Retenção ilimitada engorda o banco; 7 dias é curto demais para análise futura de horários de pico.
