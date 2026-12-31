# Implementation Plan: Motor de Bloqueio, Domínio Puro e Integrações de Sistema do Nodist

**Branch**: `005-blocking-engine-integrations` | **Date**: 2026-12-31 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/005-blocking-engine-integrations/spec.md` (alinhada à `SPEC 05` sobre a base já entregue em `001`–`004`).

## Summary

Endurecer e concluir integralmente o motor de bloqueio, domínio puro, integrações de sistema Android, privacidade de manifesto e configuração de build conforme a `SPEC 05`, mantendo 100% de compatibilidade com a camada de persistência (`003`) e a interface Compose (`004`):

1. **Domínio Puro (`domain/`)**: evoluir `RuleValidator` com `ValidationError` tipado e `validatePackageName(packageName, ownPackageName)`, integrar na gravação do `MonitoredAppRepository`, auditar ausência absoluta de imports `android.*` em `com.nodist.domain` e expandir `RuleEvaluatorTest` + `RuleValidatorTest`.
2. **Cálculo de Uso & Adaptadores de Sistema (`data/system/`)**: extrair `UsageSessionCalculator` (Kotlin puro, rastreamento de `className` para trocas internas de Activity, fechamento de sessões em `SCREEN_OFF`, truncamento de minutos e descarte de durações negativas) + `UsageSessionCalculatorTest`; conectar `AndroidUsageStatsProvider` ao `UsageSessionCalculator` mapeando `SCREEN_NON_INTERACTIVE` e `DEVICE_SHUTDOWN`; endurecer `AndroidPermissionChecker` (`AccessibilityManager.isEnabled`, `ComponentName.unflattenFromString`, fallback `MODE_DEFAULT` e fallback de intents sem URI `package:`); refinar `AndroidInstalledAppsProvider` (`CASE_INSENSITIVE_ORDER`, `getApplicationInfo`, `getDefaultLauncherPackage()`).
3. **Serviços em Segundo Plano (`service/`)**: refatorar `BlockDebounceTracker` para relógio monotônico injetável (`SystemClock::elapsedRealtime`) e `@Synchronized`; atualizar `NodistAccessibilityService` com filtro rápido de `com.android.systemui`, rastreamento `@Volatile lastForegroundPackage` e prevenção de bloqueio fantasma; alinhar `DailyResetScheduler` (`UNIQUE_WORK_NAME = "nodist_daily_reset_worker"`, `Constraints.NONE`), expor `DailyResetWorker.schedule(context)` e criar `DailyResetDelayCalculatorTest`.
4. **Privacidade, Manifesto, Acessibilidade & Gradle**: definir `android:allowBackup="false"`, `NodistAccessibilityService` (`exported="true"`, `label="@string/accessibility_service_label"`), `accessibilityFeedbackType="feedbackGeneric"` em `accessibility_service_config.xml`, elevar `minSdk = 26` removendo `coreLibraryDesugaring` / `desugar_jdk_libs`, e verificar o *Merged Manifest* sem `INTERNET`.

## Technical Context

**Language/Version**: Kotlin `2.2.10` (JVM target 11, API nativa `java.time.*` via `minSdk = 26`)

**Primary Dependencies**: Room `2.8.4` (KSP `2.3.6`), WorkManager `2.10.1`, Compose BOM `2026.02.01`, Navigation Compose `2.8.9`, Lifecycle `2.8.7` — **removendo** `desugar_jdk_libs` após elevar `minSdk = 26` (zero novas dependências adicionadas)

**Storage**: SQLite local via Room (`nodist.db`, schema v1 exportado em `app/schemas/`, sem `fallbackToDestructiveMigration()`) + cache `@Volatile` em memória no `NodistAccessibilityService`

**Testing**: JUnit 4 (`4.13.2`) + `kotlinx-coroutines-test` (`1.10.2`) na JVM (`RuleEvaluatorTest`, `RuleValidatorTest`, `UsageSessionCalculatorTest`, `BlockDebounceTrackerTest`, `DailyResetDelayCalculatorTest`, `DayOfWeekMaskTest`, `TimeFormattersTest`, `AppRulesViewModelTest`) + `androidTest` (`NodistDatabaseTest`, `DailyResetWorkerTest`, testes Compose)

**Target Platform**: Android native (`minSdk = 26`, `compileSdk = 37`, `targetSdk = 37`)

**Project Type**: Mobile app (Android single-module `:app`, arquitetura 4 camadas MVVM)

**Performance Goals**: Interceptação `< 300 ms` com lookup `O(1)` em memória na Main Thread; zero leitura de `UsageStatsManager` para apps sem limite diário; zero polling em segundo plano

**Constraints**: Zero permissão `INTERNET` no Merged Manifest; `android:allowBackup="false"`; `android:canRetrieveWindowContent="false"`; zero imports `android.*` em `com.nodist.domain` e `UsageSessionCalculator`; zero frameworks pesados (sem Hilt/Dagger, Retrofit, OkHttp, Firebase)

**Scale/Scope**: Motor completo da Fase 1 (MVP) — domínio puro, 4 adaptadores de sistema, 3 componentes de serviço/worker, injeção manual (`AppContainer` + `NodistApplication`), manifesto e configuração Gradle

## Constitution Check

*GATE: Evaluated before Phase 0 research and re-checked after Phase 1 design.*

| Princípio / Regra da Constituição (v1.0.0) | Gate Pré-Pesquisa | Gate Pós-Design | Evidência / Conformidade |
| :--- | :---: | :---: | :--- |
| **I. Leveza Extrema e Zero Polling** | PASS | PASS | Interceptação 100% orientada a `TYPE_WINDOW_STATE_CHANGED`; cache `@Volatile` `O(1)` em memória; pula `UsageStatsManager` se `dailyLimitMinutes == null`; `WorkManager` respeitando Doze; remove `desugar_jdk_libs` com `minSdk = 26`. |
| **II. 100% Nativo** | PASS | PASS | Kotlin puro + APIs nativas Android (`AccessibilityService`, `UsageStatsManager`, `AppOpsManager`, `PackageManager`, `WorkManager`, `Room`). |
| **III. Offline-First e Privacidade Absoluta** | PASS | PASS | Zero `INTERNET` no Merged Manifest; `android:allowBackup="false"` bloqueando backup do SQLite no Google Drive; `canRetrieveWindowContent="false"`. |
| **IV. Simplicidade Pragmática (Zero Over-Engineering)** | PASS | PASS | Injeção manual via `AppContainer` sem Hilt/Dagger; zero novas bibliotecas; reaproveita nomes de repositórios/modelos já integrados nas specs `003` e `004` evitando churn artificial. |
| **V. Spec-Driven & Design-First** | PASS | PASS | `SPEC 05` formalizada em `spec.md` (16/16 checklist) e detalhada em `research.md`, `data-model.md`, `contracts/` e `quickstart.md` antes da implementação. |
| **Separação de Camadas & Testes Unitários em `domain/`** | PASS | PASS | Zero `android.*` em `com.nodist.domain` e `UsageSessionCalculator`; 5 suites JVM obrigatórias cobrindo 100% das regras de negócio e algoritmos puros. |
| **Portão de Escopo (Fase 1 MVP)** | PASS | PASS | Nenhuma funcionalidade da Fase 2 incluída; Edge Case 2 documentado mantendo zero polling no MVP. |

**Resultado do Gate**: **APROVADO** — nenhuma violação pendente.

## Project Structure

### Documentation (this feature)

```text
specs/005-blocking-engine-integrations/
├── plan.md                                    # Este arquivo
├── research.md                                # Decisões técnicas e análise de gaps sobre 001–004
├── data-model.md                              # ValidationError, RawUsageEvent, estado em memória do motor
├── quickstart.md                              # Comandos JVM, auditoria Merged Manifest e checklist físico
├── contracts/
│   └── engine-and-system-contracts.md         # Assinaturas, manifest, accessibility XML e Gradle
├── checklists/
│   └── requirements.md                        # Checklist de qualidade (16/16)
└── spec.md                                    # Especificação funcional aprovada
```

### Source Code (`app/` — Delta Planejado sobre o Código Existente)

```text
gradle/
└── libs.versions.toml                         # [UPDATE] Remover desugar-jdk-libs (dispensado com minSdk = 26)
app/
├── build.gradle.kts                           # [UPDATE] minSdk = 26; remover isCoreLibraryDesugaringEnabled e desugar-jdk-libs
└── src/
    ├── main/
    │   ├── AndroidManifest.xml                # [UPDATE] allowBackup="false"; NodistAccessibilityService exported="true" + label
    │   ├── res/
    │   │   ├── values/strings.xml             # [UPDATE] Adicionar accessibility_service_label
    │   │   └── xml/accessibility_service_config.xml # [UPDATE] Adicionar accessibilityFeedbackType="feedbackGeneric"
    │   └── java/com/nodist/
    │       ├── NodistApplication.kt           # [UPDATE] Chamar DailyResetWorker.schedule(this)
    │       ├── di/
    │       │   └── AppContainer.kt            # [KEEP/VERIFY] Singletons manuais (database sem fallback destrutivo)
    │       ├── domain/
    │       │   └── evaluator/
    │       │       └── RuleValidator.kt       # [UPDATE] ValidationError enum + validatePackageName + Invalid(errorCode, message)
    │       ├── data/
    │       │   ├── repository/
    │       │   │   └── MonitoredAppRepository.kt # [UPDATE] Validar packageName via RuleValidator.validatePackageName
    │       │   └── system/
    │       │       ├── UsageSessionCalculator.kt # [NEW] Pareamento puro de eventos (className, SCREEN_OFF, truncamento)
    │       │       ├── UsageStatsProvider.kt  # [UPDATE] Delegar ao UsageSessionCalculator; expor getUsageMinutesForPackage/ByPackage; mapear SCREEN_OFF
    │       │       ├── InstalledAppsProvider.kt # [UPDATE] CASE_INSENSITIVE_ORDER, getApplicationInfo, getDefaultLauncherPackage()
    │       │       └── PermissionChecker.kt   # [UPDATE] AccessibilityManager.isEnabled, ComponentName.unflattenFromString, MODE_DEFAULT, fallback de intents
    │       └── service/
    │           ├── BlockDebounceTracker.kt    # [UPDATE] Clock injetável SystemClock::elapsedRealtime + @Synchronized shouldRecord(pkg)
    │           ├── NodistAccessibilityService.kt # [UPDATE] Filtro systemui, @Volatile lastForegroundPackage (anti-bloqueio fantasma), debounce monotônico
    │           ├── DailyResetScheduler.kt     # [UPDATE] UNIQUE_WORK_NAME = "nodist_daily_reset_worker", Constraints.NONE
    │           └── DailyResetWorker.kt        # [UPDATE] Expor DailyResetWorker.schedule(context)
    └── test/java/com/nodist/
        ├── domain/
        │   ├── RuleEvaluatorTest.kt           # [UPDATE] Completar casos de fronteira SPEC 05 (07:59, 17:59, segunda->terça 02:00/07:00/22:30)
        │   └── RuleValidatorTest.kt           # [UPDATE] Cobrir ValidationError tipado + validatePackageName (vazio e auto-bloqueio)
        ├── data/system/
        │   └── UsageSessionCalculatorTest.kt  # [NEW] 6+ casos SPEC 05 (simples, troca Activity, janela aberta, órfão, SCREEN_OFF, 59_999 vs 60_000 ms, salto negativo)
        └── service/
            ├── BlockDebounceTrackerTest.kt    # [UPDATE] Testar com relógio monotônico fake (0, 2000, 4999, 5000 e pacote diferente em 1000)
            └── DailyResetDelayCalculatorTest.kt # [NEW] Testar 23:50 -> 15 min, 00:02 -> 3 min, 00:05 -> 24h
```

**Structure Decision**: Preservar o módulo único `:app` e as 4 camadas MVVM (`data/`, `domain/`, `service/`, `ui/`) já integradas em `001`–`004`, aplicando exatamente os endurecimentos técnicos, de privacidade e de cobertura de testes definidos na `SPEC 05`.

## Complexity Tracking

Nenhuma violação à Constituição foi introduzida; inclusive reduzimos a complexidade de build ao remover `coreLibraryDesugaring` com `minSdk = 26`.
