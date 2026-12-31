# Implementation Plan: Interface Visual, Fluxos de Navegação e Experiência de Uso do Nodist

**Branch**: `004-visual-interface-flows` | **Date**: 2026-12-31 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/004-visual-interface-flows/spec.md` (alinhada à `SPEC 04` sobre a fundação já entregue em `001-nodist-mvp`, `002-core-blocking-architecture` e `003-local-data-persistence`).

## Summary

Alinhar e finalizar integralmente a camada `ui/` do Nodist MVP em Jetpack Compose com Material Design 3 em tema escuro exclusivo (`dynamicColor = false`), identidade visual derivada da logo (azul-marinho para proteção ativa e vermelho reservado estritamente para bloqueio, limite atingido, permissão pendente/revogada e ações destrutivas), 100% em Português (Brasil) centralizado em `res/values/strings.xml`.

O plano consolida o refinamento sobre o código existente da Fase 1 em seis frentes coordenadas:
1. **Design Tokens & Recursos (`ui/theme/`, `res/`)**: substituir a paleta inicial em `Color.kt`, criar `Shape.kt`, atualizar `Type.kt` (`displayMedium` `40.sp` com `tnum`, `FontFamily.Default`) e `Theme.kt`, e centralizar 100% dos textos em `strings.xml`.
2. **Utilitários & Componentes Compartilhados (`ui/util/`, `ui/components/`)**: introduzir `TimeFormatters.kt` (funções puras + `TimeFormattersTest.kt`), refatorar `AppIcon.kt` para carregamento assíncrono em `Dispatchers.IO` com `LruCache(60)` e fallback vetorial, e criar `StatusBadge.kt`, `PermissionBanner.kt` e `DayOfWeekSelector.kt` (alvos mínimos de toque `48.dp`).
3. **Navegação (`ui/navigation/`)**: alinhar rotas em `NodistRoutes.kt` (`onboarding`, `dashboard`, `apps`, `rules/{packageName}`) e `NodistNavHost.kt` (incluindo toque em item monitorado na seleção -> regras e saída pós-remoção/desativação).
4. **Onboarding, Dashboard e Seleção de Apps**: separar arquivos `*UiState.kt`, adicionar dica de `"Configurações restritas"` no Onboarding, integrar contagem agrupada de tentativas evitadas (`observeAvoidedAttemptsGroupedForDate`) e tratamento gracioso de apps desinstalados no Dashboard (sem ocultá-los), adicionar indicador inicial de carregamento, contador de ativos, `imePadding()` e estado vazio com `"Limpar busca"` na Seleção.
5. **Regras do App & Editor de Intervalos (`ui/rules/`)**: refatorar para `AppRulesScreen.kt`, `AppRulesViewModel.kt`, `AppRulesUiState.kt` e `ScheduleEditorSheet.kt` com estado explícito de rascunho no limite diário, diálogo `"Descartar alterações?"`, menu overflow (`Desativar monitoramento` / `Remover app e histórico`), slider `5..240` min, diálogo `"Personalizado"` (`1..1440`), aviso inline de bloqueio imediato, badge `"+1 dia"`, legenda de lógica OU, presets de dias, confirmação de exclusão e validações inline.
6. **Tela de Bloqueio Isolada (`ui/blocker/`, `AndroidManifest.xml`)**: renomear `BlockScreen.kt` -> `BlockingScreen.kt` (`#0B0B0D`, logo `132.dp`, botão `56.dp`), adicionar `android:taskAffinity=""` na `BlockingActivity`, configurar barras de sistema escuras explícitas (`SystemBarStyle.dark`), padronizar `EXTRA_UNBLOCK_MINUTE`, adicionar `BackHandler(enabled = true)` e cobrir tudo com `@Preview`s e testes de UI Compose (`androidTest`).

## Technical Context

**Language/Version**: Kotlin `2.2.10` (JVM target 11, core library desugaring `2.1.5`)

**Primary Dependencies**: Jetpack Compose BOM `2026.02.01` (`material3`, `ui`, `ui-graphics`, `ui-tooling-preview`), `androidx.navigation:navigation-compose:2.8.9`, `androidx.lifecycle:lifecycle-runtime-compose:2.8.7`, `androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7`, `androidx.activity:activity-compose:1.8.0` (zero novas dependências adicionadas)

**Storage**: Room `2.8.4` local existente (via `MonitoredAppRepository` e `UsageHistoryRepository`, sem alterações de schema) + `android.util.LruCache<String, ImageBitmap>(60)` em memória para ícones de aplicativos

**Testing**: JUnit 4 (`4.13.2`) + `kotlinx-coroutines-test` (`1.10.2`) na JVM (`TimeFormattersTest`, testes de ViewModel) e Jetpack Compose UI Test (`androidx.compose.ui:ui-test-junit4`) em `androidTest` (`AppSelectionScreenTest`, `DayOfWeekSelectorTest`, `ScheduleEditorSheetTest`)

**Target Platform**: Android native (`minSdk = 24`, `compileSdk = 37`, `targetSdk = 37`)

**Project Type**: Mobile app (Android single-module `:app`, arquitetura 4 camadas MVVM)

**Performance Goals**: Abertura da `BlockingScreen` em `< 300 ms` sem queries bloqueantes; rolagem fluida (60 fps) em listas de 100+ aplicativos sem leitura de `PackageManager` na main thread; uso máximo ~2,1 MB no cache de ícones (`60` entradas ≤ `96x96 px`)

**Constraints**: 100% offline (zero permissão `INTERNET`), zero polling (reatividade via `Flow` + atualização em `ON_RESUME`), tema escuro fixo (`dynamicColor = false`), 100% `pt-BR` em `strings.xml`, contraste >= `4.5:1`, área de toque mínima `48.dp x 48.dp`, zero bibliotecas extras de ícones/animações/fontes

**Scale/Scope**: 5 telas do MVP (`Onboarding`, `Dashboard`, `AppSelection`, `AppRules + ScheduleEditorSheet`, `BlockingActivity/BlockingScreen`), 4 componentes compartilhados, 1 utilitário puro de formatação, 100% aderente à Fase 1 (MVP)

## Constitution Check

*GATE: Evaluated before Phase 0 research and re-checked after Phase 1 design.*

| Princípio / Regra da Constituição (v1.0.0) | Gate Pré-Pesquisa | Gate Pós-Design | Evidência / Conformidade |
| :--- | :---: | :---: | :--- |
| **I. Leveza Extrema e Zero Polling** | PASS | PASS | Atualização do Dashboard/Onboarding via `Flow` do Room + `Lifecycle.Event.ON_RESUME`; zero timers/loops; ícones assíncronos em `Dispatchers.IO` com `LruCache(60)`; animações contidas (`animateFloatAsState`, `animateContentSize`) sem loops infinitos. |
| **II. 100% Nativo** | PASS | PASS | Exclusivamente Kotlin + Jetpack Compose + Material 3 + APIs nativas Android. |
| **III. Offline-First e Privacidade Absoluta** | PASS | PASS | Nenhuma permissão `INTERNET`; nenhum analytics/telemetria; 100% dados locais. |
| **IV. Simplicidade Pragmática (Zero Over-Engineering)** | PASS | PASS | Zero novas dependências no Gradle; mantém `NodistIcons` vetorial leve em vez de `material-icons-extended`; reutiliza `AppContainer`, `MonitoredAppRepository`, `UsageHistoryRepository` e `RuleValidator`. |
| **V. Spec-Driven & Design-First** | PASS | PASS | `SPEC 04` formalizada em `spec.md` com 16/16 itens aprovados; tokens de cor derivados da logo estão isolados em `ui/theme/Color.kt` para eventual ajuste fino pós-Stitch sem impactar fluxos ou contratos. |
| **Arquitetura 4 Camadas MVVM** | PASS | PASS | `ui/` consome apenas `domain/` (`ManagedApp`, `BlockSchedule`, `BlockReason`, `WeekdayMask`, `RuleValidator`) e `data/repository/` / `data/system/`; `BlockScheduleEntity` não vaza para a UI. |
| **Portão de Escopo (Fase 1 MVP)** | PASS | PASS | Nenhuma funcionalidade da Fase 2 (Modo Estrito, Cooldown, Pausa Consciente, Streak/Horários de Pico) incluída; `BlockingScreen` proíbe botões de burla/extensão. |
| **Validação Física & Testes Unitários** | PASS | PASS | `TimeFormattersTest` em JVM pura + testes Compose `androidTest` + roteiro completo em dispositivo físico em `quickstart.md`. |

**Resultado do Gate**: **APROVADO** — nenhuma violação pendente.

## Project Structure

### Documentation (this feature)

```text
specs/004-visual-interface-flows/
├── plan.md                                      # Este arquivo
├── research.md                                  # Decisões técnicas, WCAG AA e análise de gaps
├── data-model.md                                # Estados imutáveis de UI e projeções
├── quickstart.md                                # Comandos de teste e validação em dispositivo físico
├── contracts/
│   └── ui-navigation-and-state-contracts.md     # Tokens, rotas, Intent extras, formatadores e strings
├── checklists/
│   └── requirements.md                          # Checklist de qualidade da especificação (16/16)
└── spec.md                                      # Especificação funcional aprovada
```

### Source Code (`app/` — Delta Planejado sobre o Código Existente)

```text
app/src/
├── main/
│   ├── AndroidManifest.xml                      # [UPDATE] BlockingActivity: adicionar android:taskAffinity="", remover noHistory
│   ├── res/
│   │   ├── drawable/
│   │   │   └── ic_launcher_background.xml       # [UPDATE] Fundo #0B0B0D (SPEC 04 Seção 8)
│   │   ├── drawable-nodpi/
│   │   │   ├── nodist_logo.png                  # [KEEP] Já otimizado (512x512 RGBA PNG)
│   │   │   └── ic_launcher_foreground_logo.png  # [KEEP] Já otimizado (432x432 RGBA PNG)
│   │   └── values/
│   │       ├── colors.xml                       # [UPDATE] Limpar cores template não usadas e alinhar base escura
│   │       ├── strings.xml                      # [UPDATE] 100% dos textos de UI, plurais e contentDescriptions em pt-BR
│   │       └── themes.xml                       # [UPDATE] windowBackground / statusBar / navigationBar = #121214
│   └── java/com/nodist/
│       ├── MainActivity.kt                      # [UPDATE] Usar NodistNavHost
│       └── ui/
│           ├── theme/
│           │   ├── Color.kt                     # [UPDATE] 12 tokens SPEC 04 + NodistNavyOnContainer (AA >= 4.5:1)
│           │   ├── Type.kt                      # [UPDATE] FontFamily.Default, displayMedium 40sp tnum, escala SPEC 04
│           │   ├── Shape.kt                     # [NEW] NodistShapes (8/12/16/24dp) e NodistSpacing (4dp grid)
│           │   └── Theme.kt                     # [UPDATE] NodistTheme(dynamicColor = false), darkColorScheme + shapes
│           ├── util/
│           │   └── TimeFormatters.kt            # [NEW] formatMinutesDuration, formatMinuteOfDay, formatDaysMask, formatShortUsageRatio
│           ├── navigation/
│           │   ├── NodistRoutes.kt              # [NEW] Rotas onboarding, dashboard, apps, rules/{packageName}
│           │   ├── NodistNavHost.kt             # [NEW] Grafo atualizado (substitui NodistNavGraph.kt)
│           │   └── NodistNavGraph.kt            # [REMOVE] Substituído por NodistRoutes.kt + NodistNavHost.kt
│           ├── components/
│           │   ├── AppIcon.kt                   # [UPDATE] Async Dispatchers.IO + LruCache(60) + 96x96 + fallback vetorial
│           │   ├── StatusBadge.kt               # [NEW] Pill reutilizável (navy/red/neutral, dot/icon)
│           │   ├── PermissionBanner.kt          # [NEW] Alerta discreto de permissão revogada no Dashboard
│           │   ├── DayOfWeekSelector.kt         # [NEW] 7 círculos D S T Q Q S S (40dp visual / 48dp toque) -> bitmask 1..127
│           │   ├── NodistIcons.kt               # [UPDATE] Adicionar MoreVert, AppFallback, Warning
│           │   └── NodistSwitch.kt              # [UPDATE] Usar tokens NodistNavyAccent / NodistOutline / NodistSurfaceVariant
│           ├── onboarding/
│           │   ├── OnboardingUiState.kt         # [NEW] Estado separado + showRestrictedSettingsHint
│           │   ├── OnboardingViewModel.kt       # [UPDATE] Contabilizar tentativas de Acessibilidade e mapear PermissionStatus
│           │   └── OnboardingScreen.kt          # [UPDATE] Tokens SPEC 04, strings.xml, cards clicáveis, dica Android 13+, Previews
│           ├── dashboard/
│           │   ├── DashboardUiState.kt          # [NEW] DashboardAppStatus (inclui UNINSTALLED), blockedAttemptsToday
│           │   ├── DashboardViewModel.kt        # [UPDATE] Integrar observeAvoidedAttemptsGroupedForDate + apps desinstalados + ações remover/desativar
│           │   └── DashboardScreen.kt           # [UPDATE] TopAppBar, PermissionBanner, métricas, LinearProgressIndicator animado, dialog desinstalado, FAB +, loading/empty, Previews
│           ├── apps/
│           │   ├── AppSelectionUiState.kt       # [NEW] Inclui monitoredCount
│           │   ├── AppSelectionViewModel.kt     # [UPDATE] Expor monitoredCount
│           │   └── AppSelectionScreen.kt        # [UPDATE] Contador ativos, imePadding, linha monitorada abre Regras, empty search com Limpar busca, strings.xml
│           ├── rules/
│           │   ├── AppRulesUiState.kt           # [NEW] ScheduleEditorState + draft/persisted limit + hasUnsavedLimitChanges
│           │   ├── AppRulesViewModel.kt         # [NEW] Substitui AppRuleConfigViewModel (draft limit, usedMinutesToday, deactivate/delete)
│           │   ├── AppRulesScreen.kt            # [NEW] Substitui AppRuleConfigScreen (Save condicional, BackHandler descarte, overflow menu, slider 5..240, dialog personalizado, legenda OU, +1 dia, confirmação exclusão, Previews)
│           │   ├── ScheduleEditorSheet.kt       # [NEW] ModalBottomSheet (TimePicker 24h, aviso madrugada, presets dias, DayOfWeekSelector, validações inline, Previews)
│           │   ├── AppRuleConfigScreen.kt       # [REMOVE] Substituído por AppRulesScreen.kt + ScheduleEditorSheet.kt
│           │   └── AppRuleConfigViewModel.kt    # [REMOVE] Substituído por AppRulesViewModel.kt + AppRulesUiState.kt
│           └── blocker/
│               ├── BlockingActivity.kt          # [UPDATE] SystemBarStyle.dark, EXTRA_UNBLOCK_MINUTE, integração BlockingScreen
│               ├── BlockingScreen.kt            # [NEW] Substitui BlockScreen.kt (#0B0B0D, logo 132dp, botão 56dp, BackHandler, strings.xml, Previews)
│               └── BlockScreen.kt               # [REMOVE] Substituído por BlockingScreen.kt
├── test/java/com/nodist/ui/
│   ├── util/
│   │   └── TimeFormattersTest.kt                # [NEW] Testes unitários puros dos formatadores
│   └── rules/
│       └── AppRulesViewModelTest.kt             # [NEW] Testes unitários de estado rascunho/descarte/validação do editor
└── androidTest/java/com/nodist/ui/
    ├── apps/
    │   └── AppSelectionScreenTest.kt            # [NEW] Busca case-insensitive, limpar busca e exclusão do Nodist
    ├── components/
    │   └── DayOfWeekSelectorTest.kt             # [NEW] Mapeamento exato dos 7 bits da máscara semanal
    └── rules/
        └── ScheduleEditorSheetTest.kt           # [NEW] Validações inline (start == end, mask == 0) e aviso madrugada
```

**Structure Decision**: Manter o módulo Android único `:app` e o layout exato de pacotes `com.nodist.ui/` especificado na `SPEC 04` (`theme`, `util`, `navigation`, `components`, `onboarding`, `dashboard`, `apps`, `rules`, `blocker`), substituindo de forma limpa os arquivos provisórios do rascunho `001` (`NodistNavGraph`, `AppRuleConfigScreen/ViewModel`, `BlockScreen`) sem alterar as camadas `data/`, `domain/` e `service/` (com exceção de qualquer atualização automática de referência a `BlockingActivity.createIntent` — que já encapsula `EXTRA_UNBLOCK_MINUTE` internamente).

## Complexity Tracking

Nenhuma violação à Constituição foi introduzida; todas as decisões utilizam exclusivamente APIs nativas já presentes no projeto, sem novas dependências externas.
