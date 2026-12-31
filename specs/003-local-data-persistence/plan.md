# Implementation Plan: Modelo de Dados e Persistência (`SPEC 03`)

**Branch**: `003-local-data-persistence` | **Date**: 2026-12-31 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/003-local-data-persistence/spec.md`

## Summary

Alinhar integralmente a camada `com.nodist.data.local` do **Nodist** à **SPEC 03**: habilitar
`exportSchema = true` com geração do arquivo versionado `app/schemas/.../1.json` via KSP (sem
`fallbackToDestructiveMigration()`), introduzir `NodistTypeConverters` (`BlockReason <-> String`),
alinhar as 4 entidades Room (`managed_apps`, `block_schedules`, `block_events`,
`daily_usage_summary`) com `ON DELETE CASCADE` nas 3 tabelas filhas e os 5 índices oficiais, criar
os modelos de leitura (`ManagedAppWithSchedules`, `PackageBlockCount`), implementar os 4 DAOs
completos com consultas agrupadas e históricas, filtrar `isEnabled` no cache ativo de proteção,
adicionar limpeza pós-consolidação de `block_events` com mais de 90 dias no `DailyResetWorker` e
cobrir tudo com `NodistDatabaseTest`, `DailyResetWorkerTest` e `DayOfWeekMaskTest`.

## Technical Context

**Language/Version**: Kotlin `2.2.10` (JVM target Java 11 + `coreLibraryDesugaring` para `java.time` em API 24+)

**Primary Dependencies**:
- Android Gradle Plugin `9.5.3` (`compileSdk = 37`, `targetSdk = 37`, `minSdk = 24`)
- `androidx.room:room-runtime`, `room-ktx`, `room-compiler`, `room-testing` (`2.8.4`) com KSP `2.3.6` (`ksp { arg("room.schemaLocation", "$projectDir/schemas") }`)
- `androidx.work:work-runtime-ktx` + `work-testing` (`2.10.1`)
- Zero novas dependências externas; DI manual em `com.nodist.di.AppContainer`

**Storage**: SQLite local via Room (`nodist.db`, versão `1`, `exportSchema = true`, schema JSON versionado em `app/schemas/`), 100% offline sem `INTERNET`

**Testing**:
- JVM unit tests (`app/src/test/java/com/nodist/`): `DayOfWeekMaskTest` (`62`, `65`, `127`, mapeamento `java.time.DayOfWeek`), `RuleEvaluatorTest`, `RuleValidatorTest`, `BlockDebounceTrackerTest`
- Instrumented Room & WorkManager tests (`app/src/androidTest/java/com/nodist/`): `NodistDatabaseTest` (7 cenários da Seção 12.1) e `DailyResetWorkerTest` (consolidação idempotente + retenção 90 dias)

**Target Platform**: Android nativo (`minSdk = 24` a `targetSdk = 37`), `applicationId = "com.nodist"`

**Project Type**: mobile-app (Android nativo single-module `:app`)

**Performance Goals**:
- Lookup de regras no `NodistAccessibilityService` em `O(1)` em memória (filtrando apenas `isEnabled == true`) sem tocar no SQLite durante troca de aplicativos
- Contagens agrupadas de bloqueios por app no Dashboard em 1 única query `GROUP BY` (`PackageBlockCount`), eliminando N+1
- Queries diárias indexadas em `(timestamp)`, `(package_name, timestamp)`, `(package_name, is_enabled)`, `(is_active)` e `(package_name)`

**Constraints**:
- 100% offline (zero permissão `INTERNET`, zero telemetria)
- Proibido `fallbackToDestructiveMigration()` em produção
- Limpeza de 90 dias em `block_events` executada somente após sucesso do `upsertAll` em `daily_usage_summary`
- Zero funcionalidades de Fase 2 (apenas compatibilidade estrutural de schema)

**Scale/Scope**:
- Camada de persistência local (`com.nodist.data.local.*`), repositórios (`data/repository/`), `DailyResetWorker`, `NodistAccessibilityService`, `AppContainer` e testes automatizados

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Princípio / Diretriz | Pré-Fase 0 | Pós-Fase 1 | Evidência de Conformidade |
| :--- | :---: | :---: | :--- |
| **I. Leveza Extrema & Zero Polling** | PASS | PASS | Queries indexadas + cache em memória filtrado (`isEnabled`) no serviço + retenção leve de 90 dias em `block_events` no `DailyResetWorker` (`WorkManager`). |
| **II. 100% Nativo** | PASS | PASS | Room sobre SQLite nativo + KSP + Coroutines/`Flow`. |
| **III. Offline-First & Privacidade Absoluta** | PASS | PASS | 100% local em `nodist.db`, zero rede/nuvem/telemetria, zero `INTERNET`. |
| **IV. Simplicidade Pragmática (Zero Over-Engineering)** | PASS | PASS | Zero novas dependências externas; projeções leves (`PackageBlockCount`, `ManagedAppWithSchedules`) e DI manual. |
| **V. Spec-Driven & Design-First** | PASS | PASS | `spec.md` aprovada (`16/16`); nenhuma alteração visual fora dos protótipos validados do Google Stitch. |
| **Diretrizes Arquiteturais (4 camadas MVVM)** | PASS | PASS | Isolamento estrito em `data/local/`, repositórios em `data/repository/`, `domain/` puro sem `android.*`. |
| **Qualidade, Testes & Validação** | PASS | PASS | `DayOfWeekMaskTest` (JVM), `NodistDatabaseTest` (7 cenários) e `DailyResetWorkerTest` (idempotência + retenção 90 dias). |
| **Portão de Escopo (Fase 1 MVP apenas)** | PASS | PASS | Apenas schema `v1` compatível com evolução futura; zero features da Fase 2 implementadas. |

## Project Structure

### Documentation (this feature)

```text
specs/003-local-data-persistence/
├── plan.md                                      # Este arquivo (/speckit-plan)
├── research.md                                  # Decisões técnicas de schema, FKs e retenção (Fase 0)
├── data-model.md                                # DER, 5 índices, projeções e invariantes (Fase 1)
├── quickstart.md                                # Guia de verificação de schema JSON e testes (Fase 1)
├── contracts/
│   └── dao-and-repository-contracts.md          # Contratos completos dos 4 DAOs, Converter, Repos e Worker
├── checklists/
│   └── requirements.md                          # Checklist de qualidade (16/16)
└── tasks.md                                     # Gerado por /speckit-tasks
```

### Source Code (repository root)

```text
app/
├── build.gradle.kts                             # ksp { arg("room.schemaLocation", "$projectDir/schemas") }
├── schemas/
│   └── com.nodist.data.local.NodistDatabase/
│       └── 1.json                               # Gerado pelo Room KSP e versionado no Git
└── src/
    ├── main/java/com/nodist/
    │   ├── di/AppContainer.kt                   # Conecta ManagedAppDao + BlockScheduleDao + BlockEventDao + DailyUsageSummaryDao
    │   ├── data/
    │   │   ├── local/
    │   │   │   ├── NodistDatabase.kt            # version = 1, exportSchema = true, @TypeConverters
    │   │   │   ├── converter/
    │   │   │   │   └── NodistTypeConverters.kt  # BlockReason <-> String
    │   │   │   ├── entity/
    │   │   │   │   ├── ManagedAppEntity.kt      # managed_apps + index_managed_apps_is_active
    │   │   │   │   ├── BlockScheduleEntity.kt   # block_schedules + FK CASCADE + index (package_name, is_enabled)
    │   │   │   │   ├── BlockEventEntity.kt      # block_events + FK CASCADE + BlockReason + 2 índices
    │   │   │   │   └── DailyUsageSummaryEntity.kt # daily_usage_summary + PK (date, package_name) + FK CASCADE + índice
    │   │   │   ├── model/
    │   │   │   │   ├── ManagedAppWithSchedules.kt
    │   │   │   │   └── PackageBlockCount.kt
    │   │   │   └── dao/
    │   │   │       ├── ManagedAppDao.kt
    │   │   │       ├── BlockScheduleDao.kt
    │   │   │       ├── BlockEventDao.kt
    │   │   │       └── DailyUsageSummaryDao.kt
    │   │   └── repository/
    │   │       ├── MonitoredAppRepository.kt    # Filtra isEnabled no cache ativo; setActive(false) não destrutivo; delete CASCADE
    │   │       └── UsageHistoryRepository.kt    # Contagem agrupada, queries de histórico, validação e pruneOlderThan(90d)
    │   └── service/
    │       ├── NodistAccessibilityService.kt    # Consome observeActiveAppsForProtection() (apenas schedules isEnabled)
    │       └── DailyResetWorker.kt              # Consolida união ativos+eventos e limpa block_events > 90 dias após sucesso
    ├── test/java/com/nodist/domain/
    │   └── DayOfWeekMaskTest.kt                 # Valida 62, 65, 127 e mapeamento java.time.DayOfWeek
    └── androidTest/java/com/nodist/
        ├── data/NodistDatabaseTest.kt           # 7 cenários da SPEC 03 Seção 12.1
        └── service/DailyResetWorkerTest.kt      # Consolidação idempotente + app desativado + retenção 90 dias
```

**Structure Decision**: Evolução direcionada da camada `com.nodist.data.local` no módulo `:app`,
substituindo `MonitoredAppEntity`/`MonitoredAppDao` por `ManagedAppEntity`/`ManagedAppDao` e
adicionando `converter/`, `model/` e `app/schemas/` conforme a árvore exata da `SPEC 03`.

## Complexity Tracking

Nenhuma violação constitucional identificada; não há desvios a justificar.
