# UI State & Navigation Contracts: Nodist MVP

**Feature**: `001-nodist-mvp` | **Date**: 2026-12-31

> **Portão Constitucional (Princípio V — Spec-Driven & Design-First):**
> Este documento define **apenas os contratos de rotas, estado imutável (`UiState`) e intenções do
> usuário (`UiEvent`)** entre ViewModels e telas. A especificação visual detalhada (`ui-spec`:
> paleta final, tipografia, componentes, espaçamentos e animações) e a implementação das telas
> Jetpack Compose **NÃO DEVEM** ser iniciadas antes da definição e validação do protótipo visual no
> **Google Stitch**.

---

## 1. Grafo de Navegação (`MainActivity`)

| Rota | Destino | Condição de Entrada | Saída Principal |
| :--- | :--- | :--- | :--- |
| `onboarding` | Fluxo de Permissões | Destino inicial quando `!permissionStatus.allGranted` na primeira abertura | `dashboard` (após 3 permissões concedidas) |
| `dashboard` | Dashboard Essencial | Destino inicial quando permissões já concedidas (ou após concluir onboarding) | `app_selection`, `app_rules/{packageName}`, `onboarding` (se alerta de permissão) |
| `app_selection` | Seleção de Aplicativos | Acionada pelo Dashboard | Voltar para `dashboard` |
| `app_rules/{packageName}` | Configuração de Regras | Toque em um app monitorado no Dashboard | Voltar para `dashboard` |

**Destino Independente (Interceptação):**
- `BlockActivity`: Iniciada exclusivamente pelo `NodistAccessibilityService` quando uma regra é violada (`launchMode="singleTask"`, `excludeFromRecents="true"`). Ação primária e botão/gesto Voltar redirecionam para a tela inicial (*Home*) do Android.

---

## 2. Contratos de Estado por Tela (`ui/`)

### 2.1 Onboarding (`OnboardingUiState`)
```kotlin
data class OnboardingUiState(
    val permissionStatus: PermissionStatus = PermissionStatus(false, false, false)
) {
    val canCompleteOnboarding: Boolean get() = permissionStatus.allGranted
}
```
- **Ações:** `onRefreshPermissions()` (chamado no `ON_RESUME` do lifecycle), `onRequestAccessibility()`, `onRequestUsageAccess()`, `onRequestOverlay()`, `onContinueToDashboard()`.

### 2.2 Dashboard (`DashboardUiState`)
```kotlin
data class DashboardAppItem(
    val packageName: String,
    val appName: String,
    val usageMinutesToday: Int,
    val dailyLimitMinutes: Int?,       // null = apenas regras de horário (sem barra quebrada)
    val activeBlockReason: BlockReason?, // null = liberado no momento
    val blockedUntilMinuteOfDay: Int?
)

data class DashboardUiState(
    val isLoading: Boolean = true,
    val permissionStatus: PermissionStatus = PermissionStatus(false, false, false),
    val avoidedAttemptsToday: Int = 0,
    val totalUsageMinutesToday: Int = 0,
    val monitoredApps: List<DashboardAppItem> = emptyList()
) {
    val isProtectionFullyActive: Boolean get() = permissionStatus.allGranted
    val isEmpty: Boolean get() = !isLoading && monitoredApps.isEmpty()
}
```
- **Ações:** `onResumeRefresh()` (atualiza permissões + tempo de uso de hoje), `onOpenPermissionFix()`, `onOpenAppSelection()`, `onAppClick(packageName: String)`.

### 2.3 Seleção de Aplicativos (`AppSelectionUiState`)
```kotlin
data class SelectableAppItem(
    val packageName: String,
    val appName: String,
    val isMonitored: Boolean
)

data class AppSelectionUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val apps: List<SelectableAppItem> = emptyList()
)
```
- **Ações:** `onSearchQueryChange(query: String)` (filtro case-insensitive em tempo real), `onToggleAppMonitoring(packageName: String, appName: String, enabled: Boolean)`.

### 2.4 Configuração de Regras (`AppRuleConfigUiState`)
```kotlin
data class AppRuleConfigUiState(
    val packageName: String = "",
    val appName: String = "",
    val isMonitoringEnabled: Boolean = true,
    val dailyLimitMinutes: Int? = null,
    val schedules: List<ScheduleRule> = emptyList(),
    val validationError: String? = null
)
```
- **Ações:**
  - `onSetDailyLimit(minutes: Int?)` (presets 15/30/45/60, valor customizado `1..1440`, ou `null` para remover)
  - `onAddSchedule(startMinuteOfDay: Int, endMinuteOfDay: Int, daysOfWeek: WeekdayMask)`
  - `onUpdateSchedule(rule: ScheduleRule)`
  - `onToggleSchedule(ruleId: Long, enabled: Boolean)`
  - `onDeleteSchedule(ruleId: Long)`
  - `onToggleMonitoring(enabled: Boolean)`

### 2.5 Tela de Bloqueio (`BlockScreenArgs`)
```kotlin
data class BlockScreenArgs(
    val packageName: String,
    val appName: String,
    val reason: BlockReason,
    val dailyLimitMinutes: Int?,
    val blockedUntilMinuteOfDay: Int?
)
```
- **Ações:** `onReturnHome()` — dispara `Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)` e finaliza `BlockActivity`. Intercepta igualmente o gesto/botão Voltar do sistema.
