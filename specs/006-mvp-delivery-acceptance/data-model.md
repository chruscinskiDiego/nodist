# Data Model (MVP Governance & Acceptance Artifacts): `006-mvp-delivery-acceptance`

**Date**: 2026-12-31 | **Feature**: `006-mvp-delivery-acceptance` | **Spec**: [spec.md](spec.md)

Esta feature não altera tabelas Room nem modelos de runtime do aplicativo. Ela modela os artefatos estruturados de governança, rastreabilidade e aprovação Go/No-Go do MVP (`v1.0.0-mvp`).

---

## 1. Fase de Entrega (`DeliveryPhase`)

| Campo | Valores / Restrições | Descrição |
| :--- | :--- | :--- |
| `phaseId` | `Fase 0` .. `Fase 6` | Identificador sequencial da etapa no roteiro `SPEC 06`. |
| `specRefs` | `01`..`06`, `constitution` | Especificações que regem a etapa. |
| `gateStatus` | `PASS` \| `PENDING_PHYSICAL` \| `FAIL` | Critério de saída verde da etapa. |
| `verificationCommand` | Comando Gradle / auditoria | Evidência objetiva executável da etapa. |

### Estado Atual das 7 Fases
- **Fase 0 (Setup Base)**: `PASS` (`minSdk = 26`, KSP, Manifesto, XML de acessibilidade, assets, `app/schemas/`).
- **Fase 1 (Domínio Puro)**: `PASS` (`0` imports `android.*`, 21 testes JVM de domínio verdes).
- **Fase 2 (Persistência Local)**: `PASS` (schema `1.json` versionado; execução em aparelho de `NodistDatabaseTest` pendente na Fase 6).
- **Fase 3 (Sistema & Repositórios)**: `PASS` (`UsageSessionCalculator` 6 testes verdes + wrappers + repositórios).
- **Fase 4 (Serviços & DI)**: `PASS` (`BlockDebounceTracker` 2 testes + `DailyResetDelayCalculatorTest` 3 testes + `NodistAccessibilityService` + `AppContainer`).
- **Fase 5 (UI Compose — 5 Telas)**: `PASS` (`TimeFormattersTest` 4 testes + `AppRulesViewModelTest` 3 testes + 3 suites Compose `androidTest` compiladas).
- **Fase 6 (Aceite & Go/No-Go)**: `PENDING_PHYSICAL` (auditoria estática local pronta; suíte `connectedDebugAndroidTest` + 11 cenários físicos + tag `v1.0.0-mvp` aguardam dispositivo físico).

---

## 2. Registro de Rastreabilidade (`TraceabilityEntry`)

- Mapeia cada um dos **12 requisitos do MVP** (`RF-01`..`RF-07`, `RNF-01`..`RNF-05`) para:
  - Especificações de origem (`01`–`05`, `constitution`)
  - Tarefas da `SPEC 06` (`T0.x`..`T6.x`)
  - Arquivos implementados em `app/`
  - Evidência automatizada (JVM / Lint / Merged Manifest) e/ou física (`T6.3`)

---

## 3. Portão de Decisão Go/No-Go (`ReleaseGateReport`)

Todos os 5 critérios abaixo são **obrigatórios** (`AND` lógico) para transição de `NO_GO` -> `GO`:
1. `unitTestsPassed`: 100% de `./gradlew testDebugUnitTest` verde (`0` falhas, `0` erros).
2. `instrumentedTestsPassed`: 100% de `./gradlew connectedDebugAndroidTest` verde em dispositivo físico (`NodistDatabaseTest`, `DailyResetWorkerTest`, `AppSelectionScreenTest`, `DayOfWeekSelectorTest`, `ScheduleEditorSheetTest`).
3. `privacyAndLightweightAuditPassed`: `0` `INTERNET`, `0` `QUERY_ALL_PACKAGES`, `allowBackup="false"`, `canRetrieveWindowContent="false"`, `0` loops de polling, `0` dependências proibidas, `app/schemas/.../1.json` versionado no Git e `0` funcionalidades da Fase 2.
4. `physicalChecklistPassed`: `11/11` itens da bateria física (`T6.3`) aprovados (incluindo `< 300 ms` e estabilidade pós-reboot).
5. `milestoneTagged`: tag Git `v1.0.0-mvp` criada sobre o commit final aprovado antes de abrir qualquer especificação da Fase 2.
