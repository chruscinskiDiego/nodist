# MVP Traceability Matrix & Go/No-Go Audit Contract (`006-mvp-delivery-acceptance`)

**Date**: 2026-12-31 | **Feature**: `006-mvp-delivery-acceptance` | **Spec**: [spec.md](spec.md)

---

## 1. Matriz Completa de Rastreabilidade do MVP (12/12 Requisitos)

| ID | Requisito | Specs | Entregáveis Implementados (`app/`) | Validação Automatizada / Física |
| :--- | :--- | :--- | :--- | :--- |
| **RF-01** | Onboarding de Permissões | `01`, `04`, `05` | `PermissionChecker.kt`, `OnboardingScreen.kt`, `OnboardingViewModel.kt`, `OnboardingUiState.kt` | `lintDebug`, `@Preview`, Bateria Física itens 1 e 7 |
| **RF-02** | Seleção e Gestão de Apps | `01`, `03`, `04`, `05` | `ManagedAppEntity.kt`, `ManagedAppDao.kt`, `InstalledAppsProvider.kt`, `MonitoredAppRepository.kt`, `AppSelectionScreen.kt`, `AppSelectionViewModel.kt` | `AppSelectionScreenTest`, `NodistDatabaseTest`, Bateria Física item 9 |
| **RF-03** | Limite Diário | `01`, `02`, `03`, `04`, `05` | `RuleEvaluator.kt`, `RuleValidator.kt`, `UsageSessionCalculator.kt`, `UsageStatsProvider.kt`, `AppRulesScreen.kt`, `AppRulesViewModel.kt` | `RuleEvaluatorTest`, `RuleValidatorTest`, `UsageSessionCalculatorTest`, `AppRulesViewModelTest`, Bateria Física item 4 |
| **RF-04** | Intervalos de Horário | `01`, `02`, `03`, `04`, `05` | `WeekdayMask.kt`, `BlockScheduleEntity.kt`, `BlockScheduleDao.kt`, `DayOfWeekSelector.kt`, `ScheduleEditorSheet.kt`, `AppRulesScreen.kt` | `DayOfWeekMaskTest`, `RuleEvaluatorTest`, `DayOfWeekSelectorTest`, `ScheduleEditorSheetTest`, Bateria Física item 3 |
| **RF-05** | Interceptação e Tela de Bloqueio | `01`, `02`, `04`, `05` | `BlockDebounceTracker.kt`, `NodistAccessibilityService.kt`, `BlockingActivity.kt`, `BlockingScreen.kt`, `AndroidManifest.xml` | `BlockDebounceTrackerTest`, Merged Manifest (`taskAffinity=""`, `singleTask`, `excludeFromRecents`), Bateria Física itens 3–6 |
| **RF-06** | Dashboard Essencial | `01`, `03`, `04`, `05` | `BlockEventDao.kt` (`PackageBlockCount`), `UsageHistoryRepository.kt`, `DashboardScreen.kt`, `DashboardViewModel.kt`, `PermissionBanner.kt`, `TimeFormatters.kt` | `TimeFormattersTest`, `NodistDatabaseTest`, `@Preview`, Bateria Física itens 7, 9 e 11 |
| **RF-07** | Consolidação Diária | `01`, `02`, `03`, `05` | `DailyUsageSummaryEntity.kt`, `DailyUsageSummaryDao.kt`, `DailyResetScheduler.kt`, `DailyResetWorker.kt`, `NodistApplication.kt` | `DailyResetDelayCalculatorTest`, `DailyResetWorkerTest`, Bateria Física item 10 |
| **RNF-01** | Zero Polling / Eventos | `constitution`, `01`, `02`, `05` | `accessibility_service_config.xml`, `NodistAccessibilityService.kt`, `DashboardViewModel.kt` | Auditoria estática zero polling (`while(true)`/`Timer`/`delay`), Bateria Física item 2 |
| **RNF-02** | 100% Offline / Privacidade | `constitution`, `01`, `03`, `05` | `AndroidManifest.xml` (`allowBackup="false"`, zero `INTERNET`), `accessibility_service_config.xml` (`canRetrieveWindowContent="false"`), `NodistDatabase.kt` | Auditoria Merged Manifest + `app/schemas/.../1.json`, Bateria Física item 2 |
| **RNF-03** | Interceptação < 300 ms | `01`, `02`, `05` | Cache `@Volatile` `O(1)` em `NodistAccessibilityService.kt`, pula `UsageStatsProvider` se `dailyLimitMinutes == null`, `BlockingActivity` sem queries | Bateria Física itens 3 e 4 |
| **RNF-04** | Leveza / APK e RAM | `constitution`, `01`, `04`, `05` | `minSdk = 26` (sem desugaring), `NodistIcons.kt` (sem `material-icons-extended`), `AppIcon.kt` (`LruCache(60)`), `nodist_logo.png` (`512x512`), zero SDKs externos | Auditoria `libs.versions.toml` + análise de tamanho do APK (`assembleDebug` / `assembleRelease`) |
| **RNF-05** | Resiliência / Doze / Reboot | `01`, `02`, `05` | `DailyResetWorker` (`WorkManager` + `KEEP` + `Result.retry()`), `NodistAccessibilityService` (`onServiceConnected` recarrega cache), tratamento app desinstalado e permissão revogada | `DailyResetWorkerTest`, Bateria Física itens 7, 8, 9 e 10 |

---

## 2. Contrato de Auditoria Técnica (`T6.2`)

Comandos determinísticos que devem retornar **zero violações**:
1. **Merged Manifest sem permissões proibidas**:
   - Ausência de `<uses-permission ... android.permission.INTERNET`
   - Ausência de `<uses-permission ... android.permission.QUERY_ALL_PACKAGES`
   - Presença de `android:allowBackup="false"`
   - Presença de `android:minSdkVersion="26"`
2. **Zero Polling**:
   - Ausência de `while (true)`, `Timer(`, `scheduleAtFixedRate` ou loops com `delay(` em `app/src/main/java/`.
3. **Domínio Puro**:
   - Ausência de `import android.` em `app/src/main/java/com/nodist/domain/` e `UsageSessionCalculator.kt`.
4. **Dependências Proibidas**:
   - Ausência de `retrofit`, `okhttp`, `firebase`, `hilt`, `dagger`, `lottie`, `material-icons-extended`, `desugar` em `gradle/libs.versions.toml` e `app/build.gradle.kts`.
5. **Schema Versionado no Git**:
   - `app/schemas/com.nodist.data.local.NodistDatabase/1.json` existente e não ignorado pelo `.gitignore`.
6. **Portão de Escopo (Fase 2 ausente)**:
   - Zero código de Modo Estrito, Limite de Sessão/Cooldown, Pausa Consciente, Streak/Horários de Pico ou backup manual.

---

## 3. Contrato Go/No-Go para Tag `v1.0.0-mvp`

```text
GO  iff (testDebugUnitTest == PASS)
    AND (connectedDebugAndroidTest == PASS)
    AND (technicalPrivacyAudit == PASS)
    AND (roomSchemaV1Tracked == PASS)
    AND (physicalChecklist11of11 == PASS)
```
Somente no estado `GO` deve ser criada a tag Git `v1.0.0-mvp`.
