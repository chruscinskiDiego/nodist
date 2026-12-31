# UI, Navigation & Component Contracts (`004-visual-interface-flows`)

**Date**: 2026-12-31 | **Feature**: `004-visual-interface-flows` | **Spec**: [spec.md](spec.md)

---

## 1. Design Tokens (`com.nodist.ui.theme`)

### 1.1 `Color.kt` (Paleta Fixa Escura)

| Token | Valor Hex | Função no `darkColorScheme` / UI | Contraste Verificado |
| :--- | :---: | :--- | :---: |
| `NodistBackground` | `#121214` | `background` (fundo principal) | Base |
| `NodistBlockerBackground` | `#0B0B0D` | Fundo exclusivo da `BlockingScreen` e ícone launcher | Base OLED |
| `NodistSurface` | `#1E1E22` | `surface` (cards, TopAppBar, listas) | Elevação 1 |
| `NodistSurfaceVariant` | `#27272D` | `surfaceVariant` (chips inativos, inputs, BottomSheet) | Elevação 2 |
| `NodistOutline` | `#3A3D45` | `outlineVariant` / `outline` (bordas sutis e divisores) | Divisor |
| `NodistNavyDeep` | `#1E3552` | `primaryContainer` (botões principais, FAB, chips ativos) | Container |
| `NodistNavyAccent` | `#6E95C9` | `primary` (ícones ativos, barras < 100%, switches, ação Salvar) | 6,1:1 sobre `#121214` / 5,4:1 sobre `#1E1E22` |
| `NodistNavyOnContainer` | `#9BC0F0` | `onPrimaryContainer` (texto/ícone de badge sobre `NodistNavyDeep`) | 6,5:1 sobre `#1E3552` |
| `NodistRedLock` | `#C9322C` | Barra atingida (`>= 100%`), borda crítica, ponto de alerta | Acento não-textual |
| `NodistRedContainer` | `#3D1615` | `errorContainer` (badges bloqueado/pendente, `PermissionBanner`, card motivo) | Container |
| `NodistRedText` | `#F08A84` | `error` / `onErrorContainer` (texto/ícone sobre `NodistRedContainer` e avisos) | 6,6:1 sobre `#3D1615` / 7,1:1 sobre `#1E1E22` |
| `NodistSilver` | `#A6ACB6` | `onSurfaceVariant` (textos secundários, ícones inativos) | 8,2:1 sobre `#121214` / 7,3:1 sobre `#1E1E22` |
| `NodistTextPrimary` | `#F0F2F5` | `onBackground`, `onSurface`, texto de botões sobre `NodistNavyDeep` | 16,6:1 / 14,7:1 / 11,1:1 |

### 1.2 `Type.kt` (`FontFamily.Default`)

| Estilo M3 | Tamanho | Peso | Line Height | Propriedade Extra |
| :--- | :---: | :---: | :---: | :--- |
| `displayMedium` | `40.sp` | `Bold` | `46.sp` | `fontFeatureSettings = "tnum"` |
| `headlineSmall` | `24.sp` | `SemiBold` | `30.sp` | — |
| `titleLarge` | `20.sp` | `SemiBold` | `26.sp` | — |
| `titleMedium` | `16.sp` | `Medium` | `22.sp` | — |
| `bodyMedium` | `14.sp` | `Normal` | `20.sp` | — |
| `labelMedium` | `12.sp` | `Medium` | `16.sp` | — |
| `labelSmall` | `11.sp` | `Medium` | `14.sp` | — |

### 1.3 `Shape.kt` & `NodistSpacing`

- `NodistShapes`: `small = 8.dp`, `medium = 12.dp`, `large = 16.dp`, `extraLarge = 24.dp`.
- `NodistSpacing`: `xs = 4.dp`, `sm = 8.dp`, `cardGap = 12.dp`, `md = 16.dp`, `lg = 24.dp`, `xl = 32.dp`.

### 1.4 `Theme.kt`

```kotlin
@Composable
fun NodistTheme(
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
)
```
- Mesmo que `dynamicColor` exista como parâmetro documentado, o padrão é `false` e o esquema aplicado é sempre `NodistDarkColorScheme` (tema escuro fixo da marca).

---

## 2. Contrato de Navegação (`com.nodist.ui.navigation`)

### `NodistRoutes.kt`
```kotlin
object NodistRoutes {
    const val ONBOARDING = "onboarding"
    const val DASHBOARD = "dashboard"
    const val APPS = "apps"
    const val RULES_PATTERN = "rules/{packageName}"
    const val ARG_PACKAGE_NAME = "packageName"

    fun rules(packageName: String): String = "rules/${Uri.encode(packageName)}"
}
```

### Grafo `NodistNavHost.kt`

| Origem | Ação do Usuário | Destino | Regra de Back Stack |
| :--- | :--- | :--- | :--- |
| Inicialização | `!allPermissionsGranted` | `onboarding` | Start destination |
| Inicialização | `allPermissionsGranted` | `dashboard` | Start destination |
| `onboarding` | Botão `"Continuar para o Nodist"` | `dashboard` | `popUpTo("onboarding") { inclusive = true }`, `launchSingleTop = true` |
| `dashboard` | `PermissionBanner` ou pill `"Atenção"` | `onboarding` | Push padrão (ou `launchSingleTop = true`) |
| `dashboard` | FAB `+` ou botão `"Selecionar apps"` | `apps` | Push padrão |
| `dashboard` | Toque em card de app instalado | `rules/{packageName}` | Push padrão |
| `apps` | Toque na linha de app monitorado | `rules/{packageName}` | Push padrão |
| `apps` | Voltar | `dashboard` | `popBackStack()` |
| `rules/{packageName}` | Voltar (sem alterações pendentes ou após confirmar descarte) | Origem (`dashboard` ou `apps`) | `popBackStack()` |
| `rules/{packageName}` | `"Desativar monitoramento"` ou `"Remover app e histórico"` (confirmado) | `dashboard` | `popUpTo("dashboard") { inclusive = false }` |

---

## 3. Contrato da `BlockingActivity` (`com.nodist.ui.blocker`)

### Manifesto (`AndroidManifest.xml`)
```xml
<activity
    android:name=".ui.blocker.BlockingActivity"
    android:excludeFromRecents="true"
    android:exported="false"
    android:launchMode="singleTask"
    android:taskAffinity=""
    android:theme="@style/Theme.Nodist" />
```

### Extras do `Intent` (`BlockingActivity.Companion`)
```kotlin
const val EXTRA_PACKAGE_NAME = "extra_package_name"
const val EXTRA_APP_NAME = "extra_app_name"
const val EXTRA_BLOCK_REASON = "extra_block_reason"
const val EXTRA_LIMIT_MINUTES = "extra_limit_minutes"
const val EXTRA_UNBLOCK_MINUTE = "extra_unblock_minute"
```

### Comportamento de Retorno ao Home
- Executado tanto no clique de `"Voltar para o início"` quanto em `BackHandler(enabled = true)` e `OnBackPressedCallback(true)`:
  ```kotlin
  val homeIntent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_HOME)
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
  }
  startActivity(homeIntent)
  finish()
  ```

---

## 4. Contrato de Formatação (`com.nodist.ui.util.TimeFormatters`)

Funções puras (JVM-testáveis, sem dependência de `Context`):

| Função | Entrada de Exemplo | Saída Esperada |
| :--- | :--- | :--- |
| `formatMinutesDuration(minutes: Int)` | `0` | `"0 min"` |
| `formatMinutesDuration(minutes: Int)` | `42` | `"42 min"` |
| `formatMinutesDuration(minutes: Int)` | `60` | `"1h"` |
| `formatMinutesDuration(minutes: Int)` | `75` | `"1h 15m"` |
| `formatMinuteOfDay(minuteOfDay: Int)` | `0`, `480`, `1080`, `1439` | `"00:00"`, `"08:00"`, `"18:00"`, `"23:59"` |
| `formatDaysMask(mask: Int)` | `127` | `"Todos os dias"` |
| `formatDaysMask(mask: Int)` | `62` | `"Seg a Sex"` |
| `formatDaysMask(mask: Int)` | `65` | `"Fim de semana"` |
| `formatDaysMask(mask: Int)` | `1 shl 1 or (1 shl 3) or (1 shl 5)` (`42`) | `"Seg, Qua, Sex"` |
| `formatDaysMask(mask: Int)` | `1` (`1 shl 0`) | `"Dom"` |
| `formatShortUsageRatio(usedMinutes: Int, limitMinutes: Int)` | `(12, 45)` | `"12m / 45m"` |
| `formatShortUsageRatio(usedMinutes: Int, limitMinutes: Int)` | `(30, 30)` | `"30m / 30m"` |
| `formatShortUsageRatio(usedMinutes: Int, limitMinutes: Int)` | `(65, 90)` | `"1h 5m / 1h 30m"` |
| `formatShortUsageRatio(usedMinutes: Int, limitMinutes: Int)` | `(60, 120)` | `"1h / 2h"` |

*(Valores negativos em `minutes` são normalizados com `.coerceAtLeast(0)`; `minuteOfDay` é normalizado em `0..1439`.)*

---

## 5. Contratos de Componentes Compartilhados (`com.nodist.ui.components`)

### `AppIcon.kt`
```kotlin
@Composable
fun AppIcon(
    packageName: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
)
```
- Usa `LruCache<String, ImageBitmap>(60)` compartilhado + `produceState` em `Dispatchers.IO` (`96x96 px`).
- Em `NameNotFoundException` ou erro, renderiza ícone vetorial neutro (`NodistIcons.AppFallback`) dentro de superfície `NodistSurfaceVariant`.

### `StatusBadge.kt`
```kotlin
enum class StatusBadgeTone {
    ACTIVE_NAVY,    // fundo NodistNavyDeep, conteúdo NodistNavyOnContainer, dot NodistNavyAccent
    ALERT_RED,      // fundo NodistRedContainer, conteúdo NodistRedText, dot NodistRedLock
    NEUTRAL         // fundo NodistSurfaceVariant, conteúdo NodistSilver
}

@Composable
fun StatusBadge(
    text: String,
    tone: StatusBadgeTone,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    showDot: Boolean = false
)
```

### `PermissionBanner.kt`
```kotlin
@Composable
fun PermissionBanner(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
)
```
- Fundo `NodistRedContainer`, borda `1.dp` `NodistRedLock` (50% opacidade), texto `R.string.dashboard_permission_banner` em `NodistRedText`, altura mínima `>= 48.dp`, clicável inteiro.

### `DayOfWeekSelector.kt`
```kotlin
@Composable
fun DayOfWeekSelector(
    selectedMask: Int,
    onToggleDayBit: (Int) -> Unit,
    modifier: Modifier = Modifier
)
```
- Ordem fixa `D S T Q Q S S` mapeada para `1 shl 0` (Domingo) até `1 shl 6` (Sábado).
- Cada item usa área clicável mínima de `48.dp` envolvendo círculo visual de `40.dp` (`CircleShape`), com `semantics { selected = isSelected; contentDescription = dayFullName }` e `testTag("day_bit_$bit")` para testes de UI Compose.

---

## 6. Centralização de Recursos (`res/values/strings.xml`)

Grupos de chaves obrigatórias em `pt-BR`:
- **Comuns**: `app_name`, `cd_back`, `cd_nodist_logo`, `action_cancel`, `action_save`, `action_remove`, `action_deactivate`.
- **Onboarding**: `onboarding_title`, `onboarding_subtitle`, `onboarding_perm_accessibility_title`, `onboarding_perm_accessibility_desc`, `onboarding_perm_accessibility_restricted_hint`, `onboarding_perm_usage_title`, `onboarding_perm_usage_desc`, `onboarding_perm_overlay_title`, `onboarding_perm_overlay_desc`, `onboarding_badge_granted`, `onboarding_badge_pending`, `onboarding_action_enable`, `onboarding_action_continue`.
- **Dashboard**: `dashboard_status_active`, `dashboard_status_attention`, `dashboard_permission_banner`, `dashboard_metric_avoided_label`, `dashboard_metric_usage_label`, `dashboard_section_apps`, `dashboard_active_count` (`<plurals>`), `dashboard_badge_allowed`, `dashboard_badge_blocked`, `dashboard_badge_schedule`, `dashboard_badge_uninstalled`, `dashboard_remaining_format`, `dashboard_limit_reached`, `dashboard_usage_today_format`, `dashboard_no_daily_limit`, `dashboard_avoided_attempts_today` (`<plurals>`), `dashboard_empty_title`, `dashboard_empty_subtitle`, `dashboard_empty_cta`, `dashboard_fab_manage_apps`, `dashboard_uninstalled_dialog_title`, `dashboard_uninstalled_dialog_body`.
- **Seleção de Apps**: `apps_title`, `apps_search_placeholder`, `apps_search_clear_cd`, `apps_label_monitored`, `apps_empty_search_format`, `apps_empty_search_clear`, `apps_empty_none`.
- **Regras e Editor de Intervalo**: `rules_menu_more_cd`, `rules_menu_deactivate`, `rules_menu_remove_all`, `rules_discard_dialog_title`, `rules_discard_dialog_body`, `rules_discard_continue`, `rules_discard_confirm`, `rules_remove_dialog_title`, `rules_remove_dialog_body`, `rules_remove_confirm`, `rules_daily_limit_title`, `rules_usage_today_subtitle`, `rules_limit_per_day_format`, `rules_chip_15m`, `rules_chip_30m`, `rules_chip_45m`, `rules_chip_1h`, `rules_chip_custom`, `rules_custom_dialog_title`, `rules_custom_dialog_hint`, `rules_custom_dialog_error`, `rules_limit_already_reached_warning`, `rules_schedules_title`, `rules_schedules_or_legend`, `rules_schedules_empty`, `rules_schedules_add`, `rules_schedule_next_day_badge`, `rules_schedule_delete_cd`, `rules_schedule_delete_dialog_title`, `rules_schedule_delete_dialog_body`, `rules_schedule_delete_confirm`, `schedule_editor_new_title`, `schedule_editor_edit_title`, `schedule_editor_start_label`, `schedule_editor_end_label`, `schedule_editor_overnight_notice`, `schedule_editor_days_title`, `schedule_editor_preset_weekdays`, `schedule_editor_preset_weekend`, `schedule_editor_preset_all`, `schedule_editor_error_same_time`, `schedule_editor_error_no_days`, `schedule_editor_save`, `schedule_time_picker_start_title`, `schedule_time_picker_end_title`, `day_sunday`..`day_saturday`.
- **Tela de Bloqueio**: `blocker_title`, `blocker_fallback_app_name`, `blocker_reason_daily_limit_format`, `blocker_reason_daily_limit_generic`, `blocker_reason_schedule_format`, `blocker_reason_schedule_generic`, `blocker_action_home`.
