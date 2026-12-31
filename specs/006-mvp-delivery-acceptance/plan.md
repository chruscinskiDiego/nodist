# Implementation Plan: Roteiro de Entrega Incremental, Auditoria e Aceite Final do MVP do Nodist

**Branch**: `006-mvp-delivery-acceptance` | **Date**: 2026-12-31 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/006-mvp-delivery-acceptance/spec.md` (consolidação final da `SPEC 06` sobre as implementações já versionadas das specs `001`–`005`).

## Summary

Consolidar, auditar e encerrar formalmente o MVP (Fase 1) do **Nodist** conforme a `SPEC 06`:
1. **Convergência das Fases 0–5**: verificar integralmente cada entregável das Fases 0 a 5 já implementado nas specs `001`–`005`, removendo eventuais arquivos residuais órfãos (como `res/xml/backup_rules.xml` e `res/xml/data_extraction_rules.xml` deixados de fora após `android:allowBackup="false"`).
2. **Auditoria Técnica, Privacidade & Leveza (`T6.2`)**: verificar de forma reproduzível: (a) *Merged Manifest* sem `INTERNET` e sem `QUERY_ALL_PACKAGES`, com `allowBackup="false"` e `minSdkVersion="26"`; (b) zero polling em `app/src/main/java/`; (c) zero `import android.` em `domain/` e `UsageSessionCalculator`; (d) `app/schemas/com.nodist.data.local.NodistDatabase/1.json` versionado no Git e não ignorado; (e) zero dependências proibidas e zero código da Fase 2; (f) relatório objetivo de tamanho do APK (`assembleDebug` e `assembleRelease`).
3. **Validação Automatizada & Relatório de Aceite Go/No-Go (`T6.1` + `T6.3`)**: revalidar 100% dos testes unitários JVM (`./gradlew testDebugUnitTest`), compilação das 5 suites instrumentadas (`./gradlew compileDebugAndroidTestKotlin`), lint (`./gradlew lintDebug`), gerar o relatório de auditoria/rastreabilidade da `SPEC 06` (`specs/006-mvp-delivery-acceptance/acceptance-report.md`) e disponibilizar o portão final para execução de `./gradlew connectedDebugAndroidTest installDebug`, aprovação dos 11 itens físicos e criação da tag `v1.0.0-mvp` assim que o dispositivo físico for conectado.

## Technical Context

**Language/Version**: Kotlin `2.2.10` (JVM 11, `minSdk = 26`, `compileSdk = 37`, `targetSdk = 37`)

**Primary Dependencies**: Stack mínima oficial da Constituição (Compose BOM `2026.02.01`, Material 3, Navigation Compose `2.8.9`, Lifecycle `2.8.7`, Room `2.8.4` + KSP `2.3.6`, WorkManager `2.10.1`, JUnit `4.13.2`, Coroutines Test `1.10.2`, Room/Work/Compose Test) — zero novas dependências

**Storage**: Room SQLite v1 com esquema versionado em `app/schemas/com.nodist.data.local.NodistDatabase/1.json`

**Testing**: 8 suites JVM (`39` testes) + 5 suites instrumentadas `androidTest` (`NodistDatabaseTest`, `DailyResetWorkerTest`, `AppSelectionScreenTest`, `DayOfWeekSelectorTest`, `ScheduleEditorSheetTest`) + bateria física de 11 cenários

**Target Platform**: Android físico 8.0+ (API 26+)

**Project Type**: Mobile app (Android `:app` — fase de auditoria final e aceite Go/No-Go do MVP)

**Performance Goals**: Interceptação `< 300 ms`, zero polling, APK enxuto (verificado em debug e release)

**Constraints**: Zero `INTERNET`, zero `QUERY_ALL_PACKAGES`, `allowBackup="false"`, `canRetrieveWindowContent="false"`, zero vazamento da Fase 2, tag `v1.0.0-mvp` bloqueada até aprovação física

**Scale/Scope**: Rastreabilidade de 12/12 requisitos (`RF-01`–`RF-07`, `RNF-01`–`RNF-05`), auditoria completa do repositório e checklist Go/No-Go final da Fase 1

## Constitution Check

*GATE: Evaluated before Phase 0 research and re-checked after Phase 1 design.*

| Princípio / Regra da Constituição (v1.0.0) | Gate Pré-Pesquisa | Gate Pós-Design | Evidência / Conformidade |
| :--- | :---: | :---: | :--- |
| **I. Leveza Extrema e Zero Polling** | PASS | PASS | Varredura estática confirma `0` loops periódicos; `minSdk = 26` sem desugaring; auditoria de tamanho de APK incluída. |
| **II. 100% Nativo** | PASS | PASS | Código 100% Kotlin + Android SDK/Jetpack nativo. |
| **III. Offline-First e Privacidade Absoluta** | PASS | PASS | Auditoria do *Merged Manifest* confirma `0` `INTERNET`, `allowBackup="false"` e `canRetrieveWindowContent="false"`; limpeza de XMLs de backup órfãos planejada. |
| **IV. Simplicidade Pragmática** | PASS | PASS | Zero novas dependências ou scripts complexos; auditoria executada com ferramentas padrão do projeto (Gradle, Git, Lint). |
| **V. Spec-Driven & Design-First** | PASS | PASS | Todas as specs `01`–`06` + `constitution.md` versionadas; checkpoint de cor isolado em `Color.kt`. |
| **Portão de Escopo & Validação Física** | PASS | PASS | Zero itens da Fase 2 no código; tag `v1.0.0-mvp` explicitamente condicionada à aprovação em dispositivo Android físico. |

**Resultado do Gate**: **APROVADO** — nenhuma violação pendente.

## Project Structure

### Documentation (this feature)

```text
specs/006-mvp-delivery-acceptance/
├── plan.md                                      # Este arquivo
├── research.md                                  # Diagnóstico real de convergência das Fases 0–5
├── data-model.md                                # Fases, rastreabilidade e modelo de decisão Go/No-Go
├── quickstart.md                                # Runbook completo de auditoria, testes e tag v1.0.0-mvp
├── contracts/
│   └── mvp-traceability-and-gonogo-contract.md  # Matriz 12/12 + regras de auditoria e Go/No-Go
├── checklists/
│   └── requirements.md                          # Checklist de qualidade (16/16)
├── spec.md                                      # Especificação funcional aprovada
└── acceptance-report.md                         # [GENERATED ON IMPLEMENT] Relatório auditado de conformidade & Go/No-Go
```

### Source Code (`app/` — Limpeza Residual e Verificação)

```text
app/src/main/res/xml/
├── accessibility_service_config.xml             # [VERIFY] canRetrieveWindowContent="false", feedbackGeneric, sem packageNames
├── backup_rules.xml                             # [REMOVE] Órfão após android:allowBackup="false"
└── data_extraction_rules.xml                    # [REMOVE] Órfão após android:allowBackup="false"

app/schemas/com.nodist.data.local.NodistDatabase/
└── 1.json                                       # [VERIFY] Presente e rastreado no Git (não ignorado pelo .gitignore)
```

**Structure Decision**: Nenhuma nova camada ou classe de produção é introduzida em `006`; apenas remoção dos 2 XMLs de backup órfãos (alinhando 100% com `allowBackup="false"`), geração do relatório auditado `acceptance-report.md` e execução dos comandos de build/lint/testes/auditoria até o portão físico de `v1.0.0-mvp`.

## Complexity Tracking

Nenhuma violação à Constituição foi introduzida.
