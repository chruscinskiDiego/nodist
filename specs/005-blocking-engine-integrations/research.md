# Research & Technical Decisions: Motor de Bloqueio, Domínio Puro e Integrações de Sistema (`005-blocking-engine-integrations`)

**Date**: 2026-12-31 | **Feature**: `005-blocking-engine-integrations` | **Spec**: [spec.md](spec.md)

## 1. Extração do `UsageSessionCalculator` Puro com Rastreamento de `className` e `SCREEN_OFF`

- **Decision**: Extrair o algoritmo de pareamento de sessões de uso do `AndroidUsageStatsProvider` para uma classe Kotlin pura `com.nodist.data.system.UsageSessionCalculator` (sem imports de `android.*`), aceitando `List<RawUsageEvent>` com `className: String?` e `UsageEventType { RESUMED, PAUSED, STOPPED, SCREEN_OFF }`.
- **Rationale**:
  - Na implementação atual de `AndroidUsageStatsProvider`, o pareamento rastreava apenas `packageName -> startTime` sem `className` e sem tratar `SCREEN_NON_INTERACTIVE` / `DEVICE_SHUTDOWN`. Isso gerava dois defeitos reais: (a) trocas internas entre Activities do mesmo aplicativo (`Activity A RESUMED -> Activity B RESUMED -> Activity A PAUSED`) encerravam a sessão prematuramente perdendo o restante do uso em `Activity B`; (b) desligar a tela com um aplicativo monitorado aberto continuava somando tempo de tela apagada.
  - A API `UsageEvents.Event.SCREEN_NON_INTERACTIVE` (16) e `DEVICE_SHUTDOWN` (26) estão disponíveis nativamente a partir da API 26 (`minSdk = 26`).
  - Manter o algoritmo 100% puro permite testar todas as bordas na JVM em milissegundos (`UsageSessionCalculatorTest`): troca interna de Activities, `SCREEN_OFF`, sessões abertas ao fim da janela, `PAUSED` órfão, ajuste negativo de relógio e truncamento `59_999 ms -> 0 min` vs `60_000 ms -> 1 min`.
- **Alternatives considered**:
  - Usar `UsageStatsManager.queryUsageStats(INTERVAL_DAILY, ...)`: rejeitada porque os buckets diários do Android nem sempre coincidem com a meia-noite civil local e podem incluir uso do dia anterior.
  - Testar `AndroidUsageStatsProvider` via Robolectric/emulador: rejeitada por lentidão e acoplamento desnecessário; a separação `UsageSessionCalculator` (puro) + `AndroidUsageStatsProvider` (wrapper fino) mantém o núcleo 100% testável na JVM.

## 2. Prevenção de Bloqueio Fantasma e Filtro `com.android.systemui` no `NodistAccessibilityService`

- **Decision**: Adicionar no `NodistAccessibilityService`:
  1. Filtro rápido na Main Thread para `pkg == "com.android.systemui"` (notificações, controle de volume, painel rápido, tela de bloqueio).
  2. Campo `@Volatile private var lastForegroundPackage: String? = null` atualizado em todo evento `TYPE_WINDOW_STATE_CHANGED` relevante **antes** do lookup em cache (assim, sair para o Home ou outro app não monitorado atualiza imediatamente `lastForegroundPackage`).
  3. Revalidação `if (lastForegroundPackage != targetPackage) return@launch` imediatamente antes de chamar `startActivity(BlockingActivity.createIntent(...))`.
- **Rationale**:
  - Como a leitura de `UsageStatsProvider` ocorre assincronamente em `Dispatchers.IO`, se o usuário abrir um app bloqueado e sair rapidamente para o Home em ~50–150 ms, sem a guarda `lastForegroundPackage != targetPackage` a `BlockingActivity` abriria atrasada por cima do Home (*bloqueio fantasma*), violando `FR-007` e `SC-002`.
  - Ignorar `com.android.systemui` evita falsos cancelamentos quando o usuário puxa a barra de notificações ou ajusta o volume, e evita trabalho desnecessário na Main Thread.
- **Alternatives considered**:
  - Executar `UsageStatsProvider` sincronamente na Main Thread do serviço: rejeitada por risco de ANR e violação da diretriz de não bloquear a thread principal.

## 3. `BlockDebounceTracker` com Relógio Monotônico Injetável (`SystemClock::elapsedRealtime`)

- **Decision**: Refatorar `BlockDebounceTracker` para receber `nowMillis: () -> Long = SystemClock::elapsedRealtime` no construtor e expor `@Synchronized fun shouldRecord(packageName: String): Boolean`, garantindo janela padrão de `5_000L` ms imune a mudanças manuais no relógio do aparelho e sem estender a janela em tentativas suprimidas.
- **Rationale**:
  - A implementação anterior recebia `nowEpochMillis` (wall-clock `System.currentTimeMillis()`), vulnerável a recuos/avanços manuais de hora do sistema operacional ou sincronização NTP.
  - O lambda `nowMillis: () -> Long` permite injetar um relógio fake determinístico nos testes JVM (`BlockDebounceTrackerTest`) sem chamar `android.os.SystemClock` durante testes unitários.
- **Alternatives considered**:
  - Manter `System.currentTimeMillis()`: rejeitada por falhar sob alterações de relógio (`FR-008`).

## 4. Endurecimento do `PermissionChecker` e `InstalledAppsProvider`

- **Decision**:
  - Em `AndroidPermissionChecker`:
    - Acessibilidade: exigir `AccessibilityManager.isEnabled == true` **e** comparar cada entrada de `ENABLED_ACCESSIBILITY_SERVICES` via `ComponentName.unflattenFromString(entry) == ComponentName(context, NodistAccessibilityService::class.java)`.
    - Uso (`PACKAGE_USAGE_STATS`): aceitar `MODE_ALLOWED` ou, quando `MODE_DEFAULT`, verificar `context.checkCallingOrSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) == PackageManager.PERMISSION_GRANTED`.
    - Intents de redirecionamento: tentar `Uri.parse("package:${context.packageName}")` para `ACTION_USAGE_ACCESS_SETTINGS` e `ACTION_MANAGE_OVERLAY_PERMISSION`, fazendo fallback automático para a mesma action sem `data` caso `resolveActivity(packageManager) == null`.
  - Em `AndroidInstalledAppsProvider`:
    - Ordenar com `compareBy(String.CASE_INSENSITIVE_ORDER) { it.appName }`, usar `getApplicationInfo` em `isAppInstalled`, e expor `getDefaultLauncherPackage(): String?`.
- **Rationale**:
  - Fabricantes (Samsung OneUI, Xiaomi MIUI/HyperOS, Motorola) frequentemente divergem no suporte a URIs `package:` em `ACTION_USAGE_ACCESS_SETTINGS` e no formato encurtado vs. completo em `ENABLED_ACCESSIBILITY_SERVICES`. `ComponentName.unflattenFromString` e o fallback de intent eliminam falhas específicas de OEM (`FR-006`).
- **Alternatives considered**:
  - Comparação textual simples ou intent único sem fallback: rejeitadas por fragilidade em dispositivos físicos variados.

## 5. `ValidationError` Tipado no `RuleValidator` e Preservação de Compatibilidade das Camadas Existentes

- **Decision**: Evoluir `RuleValidator` adicionando `enum class ValidationError { EMPTY_PACKAGE_NAME, SELF_BLOCK_NOT_ALLOWED, INVALID_DAILY_LIMIT, INVALID_MINUTE_OF_DAY, SAME_START_AND_END_TIME, EMPTY_DAYS_MASK }`, `validatePackageName(packageName, ownPackageName)` e `ValidationResult.Invalid(val errorCode: ValidationError, val message: String = ...)` em `com.nodist.domain.evaluator` (mantendo o pacote atual e a compatibilidade com `MonitoredAppRepository`, `UsageHistoryRepository`, `WeekdayMask`, `ManagedApp`, `AppRulesViewModel` e os testes de `001`–`004`).
- **Rationale**:
  - Seguindo o Princípio IV (Simplicidade Pragmática / Zero Over-Engineering), renomear `MonitoredAppRepository` -> `AppRulesRepository`, `UsageHistoryRepository` -> `UsageMetricsRepository` ou `WeekdayMask` -> `DayOfWeekMask` geraria churn em 15+ arquivos já validados das specs `003` e `004` sem nenhum ganho funcional para o usuário.
  - Em vez disso, todos os comportamentos, invariantes, códigos de erro tipados (`ValidationError`) e métodos exigidos pela `SPEC 05` ficam presentes e cobertos por testes unitários, preservando 100% de compatibilidade entre `003`, `004` e `005`.
- **Alternatives considered**:
  - Renomear todos os repositórios e mover `RuleValidator` para `domain/validation/`: rejeitada por introduzir churn desnecessário nas camadas já fechadas de `003` e `004` sem alterar nenhum contrato funcional.

## 6. Privacidade no Manifesto (`allowBackup="false"`), Acessibilidade e `minSdk = 26`

- **Decision**:
  - Atualizar `AndroidManifest.xml`: `android:allowBackup="false"` (remover `dataExtractionRules` e `fullBackupContent` redundantes para garantir zero upload do SQLite ao Google Drive), e na declaração de `NodistAccessibilityService` definir `android:exported="true"` + `android:label="@string/accessibility_service_label"` (mantendo `android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"`).
  - Atualizar `res/xml/accessibility_service_config.xml`: adicionar `android:accessibilityFeedbackType="feedbackGeneric"`, mantendo `android:canRetrieveWindowContent="false"`, `android:accessibilityEventTypes="typeWindowStateChanged"` e `android:notificationTimeout="100"`.
  - Atualizar `app/build.gradle.kts` e `gradle/libs.versions.toml`: elevar `minSdk = 26`, remover `isCoreLibraryDesugaringEnabled = true` e `desugar.jdk.libs` (suporte nativo a `java.time.*`, `SCREEN_NON_INTERACTIVE` e `DEVICE_SHUTDOWN` na API 26+).
  - Alinhar `DailyResetScheduler.UNIQUE_WORK_NAME = "nodist_daily_reset_worker"` e `.setConstraints(Constraints.NONE)`, adicionando `DailyResetWorker.schedule(context)` e `DailyResetDelayCalculatorTest`.
- **Rationale**:
  - Elimina completamente o risco de backup automático em nuvem do banco de uso local (`Princípio III` / `FR-010` / `SC-005`).
  - `minSdk = 26` remove a dependência `desugar_jdk_libs` reduzindo tamanho do APK e tempo de build, conforme `SPEC 05` Seção 7.3.
- **Alternatives considered**:
  - Manter `minSdk = 24` com desugaring e `allowBackup="true"`: rejeitada pois contraria explicitamente `SPEC 05` Seções 7.1 e 7.3 e o princípio de privacidade absoluta.
