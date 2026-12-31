---

description: "Lista de tarefas ordenada por dependências para auditoria final, convergência e aceite Go/No-Go do MVP (`SPEC 06`)"
---

# Tasks: Roteiro de Entrega Incremental, Auditoria e Aceite Final do MVP do Nodist

**Input**: Design documents from `/specs/006-mvp-delivery-acceptance/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/mvp-traceability-and-gonogo-contract.md`, `quickstart.md`

**Organization**: Tarefas organizadas em limpeza residual, convergência de governança (`US1`), auditoria técnica de rastreabilidade/privacidade/leveza (`US2`) e portão físico Go/No-Go `v1.0.0-mvp` (`US3`).

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Pode executar em paralelo (arquivos/verificações distintos, sem dependência de tarefas incompletas do mesmo lote)
- **[Story]**: User Story correspondente em `spec.md` (`US1`, `US2`, `US3`)
- Todos os caminhos são relativos à raiz do repositório (`/Users/diegoc/AndroidStudioProjects/nodist`)

---

## Phase 1: Setup (Limpeza de Artefatos Residuais de Backup)

**Purpose**: Eliminar arquivos XML de backup em nuvem tornados órfãos após `android:allowBackup="false"`, garantindo coerência total com `RNF-02` e zero alertas residuais de lint.

- [X] T001 Remover arquivos órfãos de backup em nuvem `app/src/main/res/xml/backup_rules.xml` e `app/src/main/res/xml/data_extraction_rules.xml` (sem referências em `app/src/main/AndroidManifest.xml`)

---

## Phase 2: Foundational (Verificação de Base, Schema Versionado e Controle de Versão)

**Purpose**: Confirmar integridade de versionamento da Constituição, especificações `01`–`06` e esquema Room v1 antes da auditoria completa.

- [X] T002 Verificar que `.specify/memory/constitution.md`, `specs/001-*`..`specs/006-*` e `app/schemas/com.nodist.data.local.NodistDatabase/1.json` existem, estão versionados e não são ignorados por `.gitignore`

**Checkpoint**: Base limpa e schema v1 confirmado no controle de versão.

---

## Phase 3: User Story 1 — Entrega Incremental Ordenada e Governança de Escopo do MVP (Priority: P1) 🎯 MVP

**Goal**: Confirmar convergência integral das Fases 0 a 5, checkpoint de paleta isolada em `Color.kt` e bloqueio estrito de qualquer item da Fase 2.

**Independent Test**: Executar `./gradlew testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug lintDebug` e auditar ausência de funcionalidades da Fase 2 no código-fonte.

### Verification for User Story 1

- [X] T003 [P] [US1] Auditar escopo da Fase 1 em `app/src/main/java/com/nodist/` confirmando 0 funcionalidades da Fase 2 (Limite de Sessão/Cooldown, Modo Estrito, Pausa Consciente, Streak, Tempo Recuperado, Horários de Pico ou backup manual) e tokens de marca isolados em `app/src/main/java/com/nodist/ui/theme/Color.kt`
- [X] T004 [US1] Executar `./gradlew testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug lintDebug` confirmando 100% de aprovação nas 8 suites JVM (`39/39`), compilação limpa das 5 suites instrumentadas `androidTest`, zero erros de lint e APK debug gerado (depende de T001)

**Checkpoint**: Fases 0–5 verificadas e 100% verdes.

---

## Phase 4: User Story 2 — Rastreabilidade Integral e Auditoria de Privacidade, Zero Polling e Leveza (Priority: P1)

**Goal**: Executar a auditoria objetiva de `T6.2` (Merged Manifest, zero polling, domínio puro, dependências proibidas, tamanho de APK debug/release) e registrar a matriz de rastreabilidade 12/12.

**Independent Test**: Rodar as verificações automatizadas sobre o *Merged Manifest*, `app/src/main/java/`, `gradle/libs.versions.toml` e APKs gerados, consolidando os resultados em `specs/006-mvp-delivery-acceptance/acceptance-report.md`.

### Verification & Reporting for User Story 2

- [X] T005 [P] [US2] Auditar o *Merged Manifest* em `app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml`, `app/src/main/res/xml/accessibility_service_config.xml`, `app/src/main/java/` e `gradle/libs.versions.toml` confirmando: 0 `<uses-permission>` de `INTERNET` ou `QUERY_ALL_PACKAGES`, `allowBackup="false"`, `minSdkVersion="26"`, `canRetrieveWindowContent="false"`, 0 loops de polling (`while (true)`, `Timer`, `scheduleAtFixedRate`, `delay(`), 0 `import android.` em `com.nodist.domain` e `UsageSessionCalculator.kt`, e 0 dependências proibidas (depende de T004)
- [X] T006 [P] [US2] Compilar o build otimizado `./gradlew assembleRelease` e registrar os tamanhos objetivos de `app/build/outputs/apk/debug/app-debug.apk` e `app/build/outputs/apk/release/app-release-unsigned.apk` para evidência de leveza (`RNF-04`) (depende de T004)
- [X] T007 [US2] Gerar relatório formal de conformidade, rastreabilidade (`RF-01`..`RF-07`, `RNF-01`..`RNF-05`), métricas de testes/APK e checklist de 11 cenários físicos Go/No-Go em `specs/006-mvp-delivery-acceptance/acceptance-report.md` (depende de T002, T003, T005, T006)

**Checkpoint**: Auditoria técnica completa (`T6.2`) e rastreabilidade 12/12 registradas em `acceptance-report.md`.

---

## Phase 5: User Story 3 — Bateria de Aceite em Dispositivo Físico e Portão Go/No-Go do MVP (Priority: P1)

**Goal**: Executar a suíte instrumentada e os 11 cenários físicos em smartphone Android real e selar a tag `v1.0.0-mvp` somente mediante aprovação 100%.

**Independent Test**: Conectar dispositivo físico Android 8.0+ (API 26+), rodar `./gradlew connectedDebugAndroidTest installDebug`, aprovar 11/11 cenários em `specs/006-mvp-delivery-acceptance/acceptance-report.md` e criar a tag `v1.0.0-mvp`.

### Physical Acceptance & Release Gate for User Story 3

- [ ] T008 [US3] Com dispositivo Android físico (API 26+) conectado via USB/Wi-Fi, executar `./gradlew connectedDebugAndroidTest installDebug` validando 100% de aprovação nas 5 suites instrumentadas (`NodistDatabaseTest`, `DailyResetWorkerTest`, `AppSelectionScreenTest`, `DayOfWeekSelectorTest`, `ScheduleEditorSheetTest`) (depende de T007)
- [ ] T009 [US3] Percorrer os 11 cenários da bateria física descritos em `specs/006-mvp-delivery-acceptance/quickstart.md` e atualizar o status de cada item em `specs/006-mvp-delivery-acceptance/acceptance-report.md` (depende de T008)
- [ ] T010 [US3] Após confirmação de 100% dos critérios Go/No-Go (testes unitários + instrumentados + auditoria + schema `1.json` + 11/11 cenários físicos), atualizar a decisão para `GO` em `specs/006-mvp-delivery-acceptance/acceptance-report.md` e criar a tag Git anotada `v1.0.0-mvp` antes de iniciar qualquer especificação da Fase 2 (depende de T009)

---

## Dependencies & Execution Order

- **Phase 1 (`T001`)** -> destrava `T004`.
- **Phase 2 (`T002`)** -> pode rodar em paralelo com `T001` e `T003`.
- **Phase 3 (`T003`, `T004`)** -> `T004` destrava `T005` e `T006` (paralelos entre si).
- **Phase 4 (`T005`, `T006` -> `T007`)** -> fecha 100% da verificação automatizada local e gera `acceptance-report.md`.
- **Phase 5 (`T008` -> `T009` -> `T010`)** -> executada com dispositivo físico Android conectado para encerramento formal do MVP (`v1.0.0-mvp`).

---

## Implementation Strategy

1. Executar imediatamente **Phases 1–4 (`T001`–`T007`)** de forma 100% local e determinística (limpeza, build debug + release, 39 testes JVM, lint, auditoria de privacidade/zero polling/APK e geração do `acceptance-report.md`).
2. Conectar o dispositivo Android físico para executar **Phase 5 (`T008`–`T010`)**, validar os 11 cenários reais e selar `v1.0.0-mvp`.
