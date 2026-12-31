# Relatório de Auditoria, Rastreabilidade e Aceite Go/No-Go do MVP — Nodist (`v1.0.0-mvp`)

**Data da Auditoria**: 2026-12-31  
**Feature**: `006-mvp-delivery-acceptance`  
**Decisão Atual do Portão Go/No-Go**: **PRONTO PARA VALIDAÇÃO FÍSICA (`NO-GO` até concluir `T008`–`T010` em dispositivo Android físico)**

---

## 1. Resumo Executivo das 7 Fases (`SPEC 06`)

| Fase | Escopo | Status | Evidência Verificada |
| :--- | :--- | :---: | :--- |
| **Fase 0** | Setup, Gradle (`minSdk = 26`), Manifesto, XML Acessibilidade, Assets e Git | **PASS** | `build.gradle.kts`, `accessibility_service_config.xml`, `nodist_logo.png` (`512x512`), `app/schemas/.../1.json` versionado |
| **Fase 1** | Domínio Puro (`domain/`) + Testes Unitários | **PASS** | `0` imports `android.*`; `DayOfWeekMaskTest` (4) + `RuleEvaluatorTest` (12) + `RuleValidatorTest` (5) = **21/21 PASS** |
| **Fase 2** | Persistência Local (Room `v1`, FK `CASCADE`, schema exportado) | **PASS** (JVM/Build) | `app/schemas/com.nodist.data.local.NodistDatabase/1.json` versionado; `NodistDatabaseTest` compilado (aguarda execução física `T008`) |
| **Fase 3** | Sistema (`UsageSessionCalculator`, `UsageStatsProvider`, `InstalledAppsProvider`, `PermissionChecker`) + Repositórios | **PASS** | `UsageSessionCalculatorTest` = **6/6 PASS** (`0` imports `android.*`) |
| **Fase 4** | Serviços (`BlockDebounceTracker`, `NodistAccessibilityService`, `DailyResetWorker`) + DI Manual (`AppContainer`) | **PASS** (JVM/Build) | `BlockDebounceTrackerTest` (2) + `DailyResetDelayCalculatorTest` (3) = **5/5 PASS**; `DailyResetWorkerTest` compilado (aguarda execução física `T008`) |
| **Fase 5** | Tema Escuro Fixo, `TimeFormatters`, Componentes e 5 Telas Compose | **PASS** (JVM/Build) | `TimeFormattersTest` (4) + `AppRulesViewModelTest` (3) = **7/7 PASS**; 3 suites Compose `androidTest` compiladas (aguardam execução física `T008`) |
| **Fase 6** | Auditoria Técnica (`T6.2`) + Aceite Físico (`T6.1`, `T6.3`) + Tag `v1.0.0-mvp` | **PENDENTE FÍSICO** | Auditoria estática, lint, debug e release **PASS**; pendente `connectedDebugAndroidTest`, 11 cenários físicos e tag `v1.0.0-mvp` |

---

## 2. Resultados das Suítes Automatizadas e Builds

- **Comando executado**: `./gradlew testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug assembleRelease lintDebug` -> **BUILD SUCCESSFUL**
- **Testes Unitários JVM (`39/39` aprovados — 0 falhas, 0 erros)**:
  - `com.nodist.domain.RuleEvaluatorTest`: `12/12`
  - `com.nodist.data.system.UsageSessionCalculatorTest`: `6/6`
  - `com.nodist.domain.RuleValidatorTest`: `5/5`
  - `com.nodist.domain.DayOfWeekMaskTest`: `4/4`
  - `com.nodist.ui.util.TimeFormattersTest`: `4/4`
  - `com.nodist.service.DailyResetDelayCalculatorTest`: `3/3`
  - `com.nodist.ui.rules.AppRulesViewModelTest`: `3/3`
  - `com.nodist.service.BlockDebounceTrackerTest`: `2/2`
- **Compilação de Testes Instrumentados (`androidTest`)**: **5/5 compilados sem erro** (`NodistDatabaseTest`, `DailyResetWorkerTest`, `AppSelectionScreenTest`, `DayOfWeekSelectorTest`, `ScheduleEditorSheetTest`).
- **Lint Debug & Lint Vital Release**: **PASS** (0 erros).
- **Tamanho dos APKs gerados (`RNF-04`)**:
  - `app/build/outputs/apk/debug/app-debug.apk`: **13 MB** (sem minificação, com símbolos debug e tooling)
  - `app/build/outputs/apk/release/app-release-unsigned.apk`: **2,2 MB** (otimizado com R8)

---

## 3. Auditoria Técnica, Privacidade e Leveza (`T6.2`)

| Critério Auditado | Resultado | Evidência |
| :--- | :---: | :--- |
| Ausência de `android.permission.INTERNET` no *Merged Manifest* (debug e release) | **PASS** | `0` declarações `<uses-permission>` de `INTERNET` |
| Ausência de `android.permission.QUERY_ALL_PACKAGES` no *Merged Manifest* | **PASS** | `0` declarações (usa `<queries>` restrito a `ACTION_MAIN` + `CATEGORY_LAUNCHER`) |
| `android:allowBackup="false"` e remoção de XMLs de backup em nuvem | **PASS** | `allowBackup="false"` ativo; `backup_rules.xml` e `data_extraction_rules.xml` removidos |
| `android:canRetrieveWindowContent="false"` em `accessibility_service_config.xml` | **PASS** | Confirmado junto a `typeWindowStateChanged`, `feedbackGeneric` e sem `packageNames` |
| `BlockingActivity` isolada no manifesto | **PASS** | `exported="false"`, `launchMode="singleTask"`, `excludeFromRecents="true"`, `taskAffinity=""` |
| Zero Polling em `app/src/main/java/` | **PASS** | `0` ocorrências de `while (true)`, `Timer(`, `scheduleAtFixedRate`, `delay(` |
| Pureza de `com.nodist.domain` e `UsageSessionCalculator.kt` | **PASS** | `0` ocorrências de `import android.` |
| Ausência de dependências proibidas (`retrofit`, `okhttp`, `firebase`, `hilt`, `dagger`, `lottie`, `material-icons-extended`, `desugar`) | **PASS** | Confirmado em `gradle/libs.versions.toml` e `app/build.gradle.kts` (`minSdk = 26`) |
| Schema Room v1 versionado fora do `.gitignore` | **PASS** | `app/schemas/com.nodist.data.local.NodistDatabase/1.json` rastreado pelo Git |
| Bloqueio de Escopo da Fase 2 | **PASS** | `0` código de Modo Estrito, Cooldown, Pausa Consciente, Streak ou Horários de Pico |

---

## 4. Matriz de Rastreabilidade do MVP (12/12 Requisitos)

- **RF-01** (Onboarding de Permissões): `PermissionChecker.kt`, `OnboardingScreen.kt`, `OnboardingViewModel.kt`, `OnboardingUiState.kt` — **Implementado** (validação física pendente).
- **RF-02** (Seleção e Gestão de Apps): `ManagedAppEntity.kt`, `ManagedAppDao.kt`, `InstalledAppsProvider.kt`, `MonitoredAppRepository.kt`, `AppSelectionScreen.kt`, `AppSelectionViewModel.kt` — **Implementado**.
- **RF-03** (Limite Diário): `RuleEvaluator.kt`, `RuleValidator.kt`, `UsageSessionCalculator.kt`, `UsageStatsProvider.kt`, `AppRulesScreen.kt`, `AppRulesViewModel.kt` — **Implementado & Testado na JVM**.
- **RF-04** (Intervalos de Horário): `WeekdayMask.kt`, `BlockScheduleEntity.kt`, `BlockScheduleDao.kt`, `DayOfWeekSelector.kt`, `ScheduleEditorSheet.kt`, `AppRulesScreen.kt` — **Implementado & Testado na JVM**.
- **RF-05** (Interceptação e Tela de Bloqueio): `BlockDebounceTracker.kt`, `NodistAccessibilityService.kt`, `BlockingActivity.kt`, `BlockingScreen.kt` — **Implementado & Testado na JVM** (validação física pendente).
- **RF-06** (Dashboard Essencial): `BlockEventDao.kt`, `UsageHistoryRepository.kt`, `DashboardScreen.kt`, `DashboardViewModel.kt`, `PermissionBanner.kt`, `TimeFormatters.kt` — **Implementado & Testado na JVM**.
- **RF-07** (Consolidação Diária): `DailyUsageSummaryEntity.kt`, `DailyUsageSummaryDao.kt`, `DailyResetScheduler.kt`, `DailyResetWorker.kt`, `NodistApplication.kt` — **Implementado & Testado na JVM**.
- **RNF-01** (Zero Polling / Eventos): **Auditado PASS**.
- **RNF-02** (100% Offline / Privacidade): **Auditado PASS**.
- **RNF-03** (Interceptação < 300 ms): **Arquitetura validada** (validação cronometrada em dispositivo físico pendente).
- **RNF-04** (Leveza / APK e RAM): **Auditado PASS** (`2,2 MB` release R8, `LruCache(60)`, zero SDKs externos).
- **RNF-05** (Resiliência / Doze / Reboot): **Implementado** (validação pós-reboot em dispositivo físico pendente).

---

## 5. Checklist de Validação em Dispositivo Físico (`T008`–`T010` — Pendente)

Execute com um dispositivo Android (8.0+ / API 26+) conectado via Depuração USB ou Wi-Fi:

```bash
./gradlew connectedDebugAndroidTest installDebug
```

- [ ] **T008**: `./gradlew connectedDebugAndroidTest` 100% verde (`NodistDatabaseTest`, `DailyResetWorkerTest`, `AppSelectionScreenTest`, `DayOfWeekSelectorTest`, `ScheduleEditorSheetTest`).
- [ ] **T009.1**: Conceder as 3 permissões via Onboarding (incluindo *"Configurações restritas"* se exigido no Android 13+) e confirmar atualização automática em `ON_RESUME`.
- [ ] **T009.2**: Confirmar nas configurações de Acessibilidade do aparelho que o serviço não solicita leitura de conteúdo da tela (`canRetrieveWindowContent="false"`).
- [ ] **T009.3**: Bloquear Instagram/TikTok por **Intervalo de Horário** (inclusive cruzando meia-noite) — validar interceptação `< 300 ms`.
- [ ] **T009.4**: Bloquear por **Limite Diário** e confirmar prioridade de `DAILY_LIMIT` em violação simultânea.
- [ ] **T009.5**: Confirmar retorno ao Home em **"Voltar para o início"** e gesto **Voltar** sem reabrir o app bloqueado e sem puxar o Dashboard.
- [ ] **T009.6**: Tocar rapidamente em app bloqueado em `< 5s` e confirmar ausência de duplicidade em `block_events` e ausência de bloqueio fantasma ao sair rapidamente.
- [ ] **T009.7**: Revogar manualmente uma permissão e confirmar exibição do `PermissionBanner` ao voltar para o Dashboard.
- [ ] **T009.8**: Reiniciar o aparelho e validar continuidade do bloqueio sem reabrir o Nodist manualmente.
- [ ] **T009.9**: Validar comportamento com app monitorado desinstalado (ícone neutro, badge `"Desinstalado"`, sem crash).
- [ ] **T009.10**: Confirmar `DailyResetWorker` gravando `daily_usage_summary` de forma idempotente + limpeza `> 90 dias` somente pós-`upsertAll`.
- [ ] **T009.11**: Conferir UI em brilho baixo, recortes de câmera/gestos (*edge-to-edge*) e fonte do sistema aumentada.
- [ ] **T010 (Go/No-Go)**: Com 100% acima aprovado, criar a tag `git tag -a v1.0.0-mvp -m "Nodist v1.0.0 MVP — Fase 1 validada e aprovada"`.
