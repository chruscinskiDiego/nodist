---

description: "Lista de tarefas ordenada por dependências para a implementação da SPEC 04 — Interface Visual, Fluxos e Jetpack Compose do Nodist"
---

# Tasks: Interface Visual, Fluxos de Navegação e Experiência de Uso do Nodist

**Input**: Design documents from `/specs/004-visual-interface-flows/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/ui-navigation-and-state-contracts.md`, `quickstart.md`

**Tests**: Incluídos explicitamente conforme `SPEC 04` (Seção 9), `plan.md` e `quickstart.md` (`TimeFormattersTest`, `AppRulesViewModelTest`, `AppSelectionScreenTest`, `DayOfWeekSelectorTest` e `ScheduleEditorSheetTest`).

**Organization**: Tarefas agrupadas por fase fundacional e por User Story (`US1` a `US6`) para viabilizar implementação e validação incrementais e independentes.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Pode executar em paralelo (arquivos distintos, sem dependência de tarefas incompletas do mesmo lote)
- **[Story]**: User Story correspondente em `spec.md` (`US1` a `US6`)
- Todos os caminhos são relativos à raiz do repositório (`/Users/diegoc/AndroidStudioProjects/nodist`)

---

## Phase 1: Setup (Design Tokens, Recursos Escuros e Strings Centralizadas)

**Purpose**: Estabelecer a identidade visual escura fixa da `SPEC 04` (tokens de cor, tipografia, bordas/espaçamentos, tema e 100% dos textos em `pt-BR`) antes de qualquer refatoração de tela.

- [X] T001 [P] Atualizar fundo do ícone adaptativo para `#0B0B0D` em `app/src/main/res/drawable/ic_launcher_background.xml`, tema de janela escuro (`#121214`) em `app/src/main/res/values/themes.xml` e remover cores template não utilizadas em `app/src/main/res/values/colors.xml`
- [X] T002 [P] Centralizar 100% dos textos de UI, plurais (`dashboard_active_count`, `dashboard_avoided_attempts_today`), validações, diálogos, nomes de dias da semana (`day_sunday`..`day_saturday`) e `contentDescription`s em Português (Brasil) em `app/src/main/res/values/strings.xml` conforme seção 6 de `specs/004-visual-interface-flows/contracts/ui-navigation-and-state-contracts.md`
- [X] T003 [P] Implementar os 12 tokens de cor da `SPEC 04` (`NodistBackground` `#121214`, `NodistBlockerBackground` `#0B0B0D`, `NodistSurface` `#1E1E22`, `NodistSurfaceVariant` `#27272D`, `NodistOutline` `#3A3D45`, `NodistNavyDeep` `#1E3552`, `NodistNavyAccent` `#6E95C9`, `NodistRedLock` `#C9322C`, `NodistRedContainer` `#3D1615`, `NodistRedText` `#F08A84`, `NodistSilver` `#A6ACB6`, `NodistTextPrimary` `#F0F2F5`) e `NodistNavyOnContainer` (`#9BC0F0`, contraste >= 6,5:1 sobre `NodistNavyDeep`) em `app/src/main/java/com/nodist/ui/theme/Color.kt`
- [X] T004 [P] Criar `NodistShapes` (`small = 8.dp`, `medium = 12.dp`, `large = 16.dp`, `extraLarge = 24.dp`) e `NodistSpacing` (`xs = 4.dp`, `sm = 8.dp`, `cardGap = 12.dp`, `md = 16.dp`, `lg = 24.dp`, `xl = 32.dp`) em `app/src/main/java/com/nodist/ui/theme/Shape.kt`
- [X] T005 [P] Atualizar `NodistTypography` usando `FontFamily.Default` com escala `displayMedium` (`40.sp` Bold, `lineHeight = 46.sp`, `fontFeatureSettings = "tnum"`), `headlineSmall` (`24.sp` SemiBold), `titleLarge` (`20.sp` SemiBold), `titleMedium` (`16.sp` Medium), `bodyMedium` (`14.sp` Normal), `labelMedium` (`12.sp` Medium) e `labelSmall` (`11.sp` Medium) em `app/src/main/java/com/nodist/ui/theme/Type.kt`
- [X] T006 Atualizar `NodistTheme(dynamicColor: Boolean = false)` aplicando `darkColorScheme` fixo com `NodistTypography` e `NodistShapes` em `app/src/main/java/com/nodist/ui/theme/Theme.kt` (depende de T003, T004, T005)

---

## Phase 2: Foundational (Utilitários de Formatação, Componentes Compartilhados e Rotas)

**Purpose**: Infraestrutura compartilhada da camada `ui/` consumida pelas 5 telas.

**⚠️ CRITICAL**: Todas as tarefas desta fase devem ser concluídas antes de iniciar as User Stories (Phases 3–8).

- [X] T007 [P] Implementar funções puras `formatMinutesDuration(minutes: Int)`, `formatMinuteOfDay(minuteOfDay: Int)`, `formatDaysMask(mask: Int)` e `formatShortUsageRatio(usedMinutes: Int, limitMinutes: Int)` normalizando valores negativos (`coerceAtLeast(0)`) e minutos do dia (`0..1439`) em `app/src/main/java/com/nodist/ui/util/TimeFormatters.kt`
- [X] T008 Criar testes unitários JVM cobrindo `formatMinutesDuration` (`0` -> `"0 min"`, `42` -> `"42 min"`, `60` -> `"1h"`, `75` -> `"1h 15m"`), `formatMinuteOfDay` (`0` -> `"00:00"`, `480` -> `"08:00"`, `1439` -> `"23:59"`), `formatDaysMask` (`62` -> `"Seg a Sex"`, `65` -> `"Fim de semana"`, `127` -> `"Todos os dias"`, combinações avulsas) e `formatShortUsageRatio` (`12m / 45m`, `1h 5m / 1h 30m`) em `app/src/test/java/com/nodist/ui/util/TimeFormattersTest.kt` (depende de T007)
- [X] T009 [P] Adicionar ícones vetoriais leves `MoreVert`, `AppFallback` e `Warning` sem introduzir `material-icons-extended` em `app/src/main/java/com/nodist/ui/components/NodistIcons.kt`
- [X] T010 [P] Atualizar `NodistSwitch` para utilizar os tokens `NodistNavyAccent`, `NodistTextPrimary`, `NodistOutline` e `NodistSurfaceVariant` em `app/src/main/java/com/nodist/ui/components/NodistSwitch.kt`
- [X] T011 Refatorar `AppIcon` para carregamento assíncrono em `Dispatchers.IO` via `produceState`, rasterização limitada a `96x96 px`, cache compartilhado `LruCache<String, ImageBitmap>(60)` e fallback vetorial neutro (`NodistIcons.AppFallback`) quando `PackageManager.NameNotFoundException` ocorrer em `app/src/main/java/com/nodist/ui/components/AppIcon.kt` (depende de T009)
- [X] T012 [P] Criar `StatusBadge` com `StatusBadgeTone` (`ACTIVE_NAVY` fundo `NodistNavyDeep` / texto `NodistNavyOnContainer` / dot `NodistNavyAccent`, `ALERT_RED` fundo `NodistRedContainer` / texto `NodistRedText` / dot `NodistRedLock`, `NEUTRAL` fundo `NodistSurfaceVariant` / texto `NodistSilver`), suporte opcional a `leadingIcon` e `showDot` em `app/src/main/java/com/nodist/ui/components/StatusBadge.kt`
- [X] T013 [P] Criar `PermissionBanner` com fundo `NodistRedContainer`, borda `1.dp` `NodistRedLock` (50% opacidade), texto `R.string.dashboard_permission_banner` em `NodistRedText` e altura clicável `heightIn(min = 48.dp)` em `app/src/main/java/com/nodist/ui/components/PermissionBanner.kt`
- [X] T014 [P] Criar `DayOfWeekSelector` com 7 botões circulares `D S T Q Q S S` (`40.dp` visual dentro de área clicável mínima `48.dp`), mapeados aos bits `1 shl 0` (Domingo) até `1 shl 6` (Sábado), `semantics` com nome completo em `pt-BR` e estado `selected`, além de `testTag("day_bit_$bit")` em `app/src/main/java/com/nodist/ui/components/DayOfWeekSelector.kt`
- [X] T015 [P] Criar `NodistRoutes` com as rotas `onboarding`, `dashboard`, `apps` e `rules/{packageName}` (com helper `rules(packageName)` usando `Uri.encode`) em `app/src/main/java/com/nodist/ui/navigation/NodistRoutes.kt`

**Checkpoint**: Fundação de tema, strings, formatadores (testados na JVM), componentes compartilhados e rotas pronta — telas das User Stories podem avançar.

---

## Phase 3: User Story 1 — Onboarding Guiado de Permissões e Entrada na Proteção (Priority: P1) 🎯 MVP

**Goal**: Entregar a Tela 1 (`OnboardingScreen`) fiel à `SPEC 04`, com 3 cartões de permissão, badges `Concedida`/`Pendente` na paleta azul-marinho/vermelho, dica de `"Configurações restritas"` para Android 13+ e botão principal liberado somente com todas as 3 permissões concedidas.

**Independent Test**: Abrir o app sem permissões concedidas, conceder cada permissão nas configurações do sistema, retornar ao Nodist confirmando atualização automática em `ON_RESUME`, testar abertura repetida de Acessibilidade para exibição da dica de configurações restritas e validar que `"Continuar para o Nodist"` só habilita com 3/3 permissões.

### Implementation for User Story 1

- [X] T016 [P] [US1] Criar `OnboardingUiState` separado com `accessibilityGranted`, `usageStatsGranted`, `overlayGranted`, `accessibilityOpenAttempts`, `allGranted` e `showRestrictedSettingsHint` (`!accessibilityGranted && accessibilityOpenAttempts >= 2`) em `app/src/main/java/com/nodist/ui/onboarding/OnboardingUiState.kt`
- [X] T017 [US1] Atualizar `OnboardingViewModel` para mapear `PermissionChecker.getCurrentStatus()` para `OnboardingUiState`, preservar `accessibilityOpenAttempts` em `onRefreshPermissions()` e expor `onAccessibilitySettingsOpened()` em `app/src/main/java/com/nodist/ui/onboarding/OnboardingViewModel.kt` (depende de T016)
- [X] T018 [US1] Atualizar `OnboardingScreen` com logo `88.dp`, 3 cards (`NodistSurface`, borda `NodistOutline`, canto `16.dp`, clicáveis inteiros + botão `"Ativar"` somente quando `Pendente`), `StatusBadge` (`Concedida` com check em `ACTIVE_NAVY` e `Pendente` em `ALERT_RED`), dica discreta de `"Configurações restritas"` quando `showRestrictedSettingsHint == true`, revalidação em `Lifecycle.Event.ON_RESUME`, rodapé fixo `"Continuar para o Nodist"` (`heightIn(min = 52.dp)`, `navigationBarsPadding()`), 100% `strings.xml` e `@Preview`s (tudo pendente e parcialmente concedido) em `app/src/main/java/com/nodist/ui/onboarding/OnboardingScreen.kt` (depende de T017)

**Checkpoint**: User Story 1 (Onboarding) completa e validável via `@Preview` e teste em dispositivo.

---

## Phase 4: User Story 2 — Tela de Bloqueio Imediata, Isolada e de Baixo Estímulo (Priority: P1)

**Goal**: Entregar a Tela 5 (`BlockingActivity` + `BlockingScreen`) com isolamento real de tarefa (`taskAffinity=""`, `singleTask`, `excludeFromRecents="true"`), estética OLED `#0B0B0D`, zero ações de burla e retorno imediato ao Home via botão ou gesto Voltar.

**Independent Test**: Acionar `BlockingActivity` para `DAILY_LIMIT` e `SCHEDULE` com o Dashboard em segundo plano, confirmar renderização em `#0B0B0D` com motivo exato, validar retorno ao Home pelo botão `"Voltar para o início"` e pelo gesto Voltar, e confirmar ausência nos Apps Recentes e não exposição do Dashboard.

### Implementation for User Story 2

- [X] T019 [P] [US2] Atualizar a declaração de `.ui.blocker.BlockingActivity` adicionando `android:taskAffinity=""`, mantendo `android:exported="false"`, `android:launchMode="singleTask"` e `android:excludeFromRecents="true"`, e removendo `android:noHistory="true"` em `app/src/main/AndroidManifest.xml`
- [X] T020 [P] [US2] Criar `BlockingScreen` com fundo `NodistBlockerBackground` (`#0B0B0D`), logo centralizada `132.dp` (`ContentScale.Fit`), título `"Acesso bloqueado pelo Nodist"`, nome do app bloqueado em `NodistSilver`, card de motivo (`NodistRedContainer`, borda `1.dp` `NodistRedLock` 50%, ícone cadeado e texto formatado via `strings.xml` + `TimeFormatters.formatMinuteOfDay`), botão único de rodapé `"Voltar para o início"` (`height = 56.dp`, `NodistNavyDeep`, `navigationBarsPadding()`), `BackHandler(enabled = true)` acionando `onReturnHome`, ausência total de botões de extensão/burla e `@Preview`s (`DAILY_LIMIT` e `SCHEDULE`) em `app/src/main/java/com/nodist/ui/blocker/BlockingScreen.kt`
- [X] T021 [US2] Atualizar `BlockingActivity` configurando `enableEdgeToEdge` com `SystemBarStyle.dark(...)`, padronizando a constante `EXTRA_UNBLOCK_MINUTE = "extra_unblock_minute"`, renderizando `BlockingScreen` e mantendo retorno ao Home (`ACTION_MAIN` + `CATEGORY_HOME` + `FLAG_ACTIVITY_NEW_TASK` + `finish()`) em `app/src/main/java/com/nodist/ui/blocker/BlockingActivity.kt`, removendo o arquivo substituído `app/src/main/java/com/nodist/ui/blocker/BlockScreen.kt` (depende de T020)

**Checkpoint**: User Story 2 (Tela de Bloqueio isolada) completa e testável independentemente.

---

## Phase 5: User Story 3 — Dashboard de Proteção e Acompanhamento Diário (Priority: P1)

**Goal**: Entregar a Tela 2 (`DashboardScreen`) com métricas diárias, contagem agrupada de tentativas evitadas por app em consulta única, barra de progresso condicional (omitida para apps sem limite), banner de permissão revogada e tratamento gracioso de apps desinstalados.

**Independent Test**: Renderizar e testar o Dashboard nos estados carregando, vazio, permissão revogada e populado (app liberado com limite, bloqueado por limite, bloqueado por horário, sem limite diário sem barra e app desinstalado com diálogo de desativar/remover).

### Implementation for User Story 3

- [X] T022 [P] [US3] Criar `DashboardAppStatus` (`ALLOWED`, `BLOCKED_DAILY_LIMIT`, `BLOCKED_SCHEDULE`, `UNINSTALLED`), `DashboardAppItem` (`packageName`, `appName`, `usedMinutesToday`, `dailyLimitMinutes`, `blockedAttemptsToday`, `status`, `unblockMinuteOfDay`) e `DashboardUiState` em `app/src/main/java/com/nodist/ui/dashboard/DashboardUiState.kt`
- [X] T023 [US3] Atualizar `DashboardViewModel` integrando `usageHistoryRepository.observeAvoidedAttemptsGroupedForDate(date)` no `combine`, preservando aplicativos desinstalados com `DashboardAppStatus.UNINSTALLED` (sem filtrá-los fora da lista), somando `totalUsageMinutesToday` apenas para apps instalados e expondo `onDeactivateApp(packageName)` e `onRemoveApp(packageName)` em `app/src/main/java/com/nodist/ui/dashboard/DashboardViewModel.kt` (depende de T022)
- [X] T024 [US3] Atualizar `DashboardScreen` com TopAppBar (`"Nodist"` + `StatusBadge` `"Proteção Ativa"`/`"Atenção"` com `showDot = true`), `PermissionBanner` condicional, 2 cards de métricas (`displayMedium` tabular + `"Tentativas evitadas hoje"` e `titleLarge` via `TimeFormatters.formatMinutesDuration` + `"Nos apps monitorados"`), seção `"Apps monitorados"` + plural de ativos, lista com `AppIcon(44.dp)`, `StatusBadge` nos 4 estados, `LinearProgressIndicator` (`6.dp`, `StrokeCap.Round`, animado via `animateFloatAsState`, `NodistNavyAccent` < 1f e `NodistRedLock` >= 1f) SOMENTE quando `dailyLimitMinutes != null`, texto `"<X> min hoje"` + `"Sem limite diário"` sem barra quando `dailyLimitMinutes == null`, linha opcional `"N tentativas evitadas hoje"` apenas quando `blockedAttemptsToday > 0`, ação/diálogo para app `UNINSTALLED` (`Desativar` / `Remover`), `FloatingActionButton` (`+`, `NodistNavyDeep`, `contentDescription`), `CircularProgressIndicator` inicial, estado vazio calmo, 100% `strings.xml` e `@Preview`s (populado completo, vazio e com `PermissionBanner`) em `app/src/main/java/com/nodist/ui/dashboard/DashboardScreen.kt` (depende de T023)

**Checkpoint**: Todas as histórias P1 (`US1`, `US2`, `US3`) estão implementadas e verificáveis independentemente.

---

## Phase 6: User Story 4 — Seleção e Busca em Tempo Real de Aplicativos Monitorados (Priority: P2)

**Goal**: Entregar a Tela 3 (`AppSelectionScreen`) com busca case-insensitive em tempo real, exclusão do próprio Nodist, contador de apps ativos, acesso direto às regras para itens monitorados e toggle não-destrutivo.

**Independent Test**: Abrir a tela de seleção, pesquisar por termo parcial em maiúsculas/minúsculas, testar termo inexistente + `"Limpar busca"`, alternar o monitoramento preservando regras ao desativar, tocar em linha monitorada para abrir regras e rodar `AppSelectionScreenTest`.

### Implementation for User Story 4

- [X] T025 [P] [US4] Criar `SelectableAppItem` e `AppSelectionUiState` (com `monitoredCount: Int = 0`) em `app/src/main/java/com/nodist/ui/apps/AppSelectionUiState.kt`
- [X] T026 [US4] Atualizar `AppSelectionViewModel` para expor `monitoredCount` no `AppSelectionUiState` preservando leitura assíncrona via `InstalledAppsProvider`, filtro case-insensitive e toggle não-destrutivo em `app/src/main/java/com/nodist/ui/apps/AppSelectionViewModel.kt` (depende de T025)
- [X] T027 [US4] Atualizar `AppSelectionScreen` com TopAppBar (botão Voltar, título `"Selecionar aplicativos"` e contador plural `"N ativos"`), busca pílula com ícone lupa e botão limpar (`X`), `imePadding()`, linhas `heightIn(min = 64.dp)` exibindo `AppIcon(40.dp)`, subtítulo `"Monitorado"` em `NodistNavyAccent` e clique na linha navegando para `rules/{packageName}` quando `isMonitored == true`, estado de carregamento, estado vazio de busca `"Nenhum aplicativo encontrado para \"<query>\""` com botão `"Limpar busca"`, 100% `strings.xml` e `@Preview` em `app/src/main/java/com/nodist/ui/apps/AppSelectionScreen.kt` (depende de T026)
- [X] T028 [P] [US4] Criar teste instrumentado Compose validando filtragem case-insensitive, limpeza da busca, estado vazio com `"Limpar busca"` e exclusão do próprio Nodist da lista em `app/src/androidTest/java/com/nodist/ui/apps/AppSelectionScreenTest.kt` (depende de T027)

**Checkpoint**: User Story 4 (Seleção de Aplicativos) completa com teste instrumentado Compose.

---

## Phase 7: User Story 5 — Configuração de Limite Diário e Intervalos de Bloqueio (Priority: P2)

**Goal**: Entregar a Tela 4 (`AppRulesScreen` + `ScheduleEditorSheet`) e finalizar o grafo `NodistNavHost`, garantindo estado explícito de rascunho no limite diário, proteção contra descarte acidental, menu overflow (`Desativar` / `Remover`), intervalos diurnos e noturnos (`+1 dia`) e validações inline completas.

**Independent Test**: Alterar limite diário via chips/slider/`Personalizado` (`1..1440`), testar bloqueio de saída via `"Descartar alterações?"`, salvar limite com aviso de bloqueio imediato, criar/editar/alternar/excluir intervalo normal e noturno (`22:00–07:00`), e rodar `AppRulesViewModelTest`, `DayOfWeekSelectorTest` e `ScheduleEditorSheetTest`.

### Implementation for User Story 5

- [X] T029 [US5] Criar `ScheduleEditorState` (padrões `startMinuteOfDay = 480`, `endMinuteOfDay = 1080`, `daysOfWeekMask = 62`, propriedades `isEditing`, `crossesMidnight`, `canSave`), `ScheduleValidationError` (`SAME_START_AND_END`, `NO_DAYS_SELECTED`), `AppRulesMessage` e `AppRulesUiState` (`effectiveDraftLimit`, `hasUnsavedLimitChanges`, `willBlockImmediatelyOnSave`) em `app/src/main/java/com/nodist/ui/rules/AppRulesUiState.kt`
- [X] T030 [P] [US5] Criar `AppRulesViewModel` recebendo `packageName`, `monitoredAppRepository`, `usageStatsProvider` e `installedAppsProvider`, mantendo rascunho do limite diário sem sobrescrita durante alterações de intervalos, validando limites `1..1440` via `RuleValidator`, gerenciando `editorState` (abrir novo/edição, atualizar horários/máscara, presets, validação inline e persistência imediata), alternância/exclusão de intervalos e ações `onDeactivateMonitoring` e `onDeleteAppAndHistory` em `app/src/main/java/com/nodist/ui/rules/AppRulesViewModel.kt` (depende de T029)
- [X] T031 [P] [US5] Criar `ScheduleEditorSheet` (`ModalBottomSheet` fundo `NodistSurface`, topo `24.dp`, `navigationBarsPadding()`) com título `"Novo intervalo"`/`"Editar intervalo"`, 2 seletores `"Início"` e `"Término"` abrindo `TimePicker` Material 3 em modo 24h via `Dialog`, aviso inline de madrugada quando `crossesMidnight == true`, chips de preset `Seg–Sex` (`62`), `Fim de semana` (`65`), `Todos` (`127`), `DayOfWeekSelector`, mensagens de validação inline (`start == end` e `mask == 0`), rodapé `"Cancelar"` (`TextButton`) e `"Salvar intervalo"` (`Button`), 100% `strings.xml` e `@Preview`s (diurno `08:00–18:00` e noturno `22:00–07:00`) em `app/src/main/java/com/nodist/ui/rules/ScheduleEditorSheet.kt` (depende de T029)
- [X] T032 [US5] Criar `AppRulesScreen` com TopAppBar (Voltar, `AppIcon(28.dp)`, nome do app, `TextButton` `"Salvar"` em `NodistNavyAccent` habilitado somente se `hasUnsavedLimitChanges`, menu overflow `MoreVert` com `"Desativar monitoramento"` e `"Remover app e histórico"` com `AlertDialog` de confirmação), `BackHandler(enabled = uiState.hasUnsavedLimitChanges)` + `AlertDialog` `"Descartar alterações?"`, seção Limite Diário (`animateContentSize()`, `"Uso hoje: ..."`, `Switch`, `FlowRow` de `FilterChip` `15 min`/`30 min`/`45 min`/`1h`/`Personalizado`, `Slider` `5..240` min passo `5`, `AlertDialog` numérico `"Personalizado"` aceitando apenas inteiros `1..1440`, aviso inline `NodistRedText` quando `willBlockImmediatelyOnSave`), seção Intervalos de Bloqueio (legenda de lógica OU, cards clicáveis com `TimeFormatters`, badge `"+1 dia"` quando `start > end`, `Switch` imediato, botão lixeira com alvo `48.dp` + diálogo de confirmação, estado vazio, `OutlinedButton` `"+ Adicionar intervalo"`), 100% `strings.xml` e `@Preview`s em `app/src/main/java/com/nodist/ui/rules/AppRulesScreen.kt` (depende de T030, T031)
- [X] T033 [US5] Criar `NodistNavHost` conectando `onboarding`, `dashboard`, `apps` (com toque em app monitorado -> `rules/{packageName}`) e `rules/{packageName}` (fornecendo `usageStatsProvider` e `installedAppsProvider`, retornando ao Dashboard em desativar/remover), atualizar `app/src/main/java/com/nodist/MainActivity.kt` para usar `NodistNavHost` e remover arquivos substituídos `app/src/main/java/com/nodist/ui/navigation/NodistNavGraph.kt`, `app/src/main/java/com/nodist/ui/rules/AppRuleConfigScreen.kt` e `app/src/main/java/com/nodist/ui/rules/AppRuleConfigViewModel.kt` (depende de T015, T018, T024, T027, T032)
- [X] T034 [P] [US5] Criar testes unitários JVM para `AppRulesViewModel` verificando inicialização do rascunho, `hasUnsavedLimitChanges`, preservação do rascunho ao editar intervalos, `willBlockImmediatelyOnSave`, validações inline do `ScheduleEditorState` (`start == end`, `mask == 0`, `crossesMidnight`) e desativação vs. exclusão em cascata em `app/src/test/java/com/nodist/ui/rules/AppRulesViewModelTest.kt` (depende de T030)
- [X] T035 [P] [US5] Criar testes instrumentados Compose para `DayOfWeekSelector` validando alternância de cada um dos 7 bits (`1 shl 0`..`1 shl 6`) em `app/src/androidTest/java/com/nodist/ui/components/DayOfWeekSelectorTest.kt` (depende de T014)
- [X] T036 [P] [US5] Criar testes instrumentados Compose para `ScheduleEditorSheet` validando bloqueio de `start == end` e `mask == 0`, seleção de presets de dias e aviso inline de madrugada (`22:00–07:00`) em `app/src/androidTest/java/com/nodist/ui/rules/ScheduleEditorSheetTest.kt` (depende de T031)

**Checkpoint**: Todas as 5 telas e o grafo completo de navegação estão integrados e cobertos por testes unitários e instrumentados.

---

## Phase 8: User Story 6 — Identidade Visual Sóbria, Formatação Consistente e Acessibilidade (Priority: P3)

**Goal**: Garantir 100% de aderência visual, linguística e de acessibilidade em toda a camada `ui/`.

**Independent Test**: Auditar ausência de strings hardcoded fora de `strings.xml`/`TimeFormatters`, ausência de tokens antigos/verdes, contraste >= `4,5:1`, alvos de toque >= `48.dp`, `contentDescription` em todos os botões somente-ícone e suporte a ampliação de fonte e margens seguras.

### Implementation for User Story 6

- [X] T037 [US6] Auditar todos os arquivos em `app/src/main/java/com/nodist/ui/` removendo qualquer string de interface hardcoded fora de `app/src/main/res/values/strings.xml` e `TimeFormatters.kt`, eliminando referências residuais a tokens legados (`SuccessContainer`, `DarkPrimary`, `DarkSurface`, `PadlockRed`) e confirmando uso de vermelho apenas em bloqueio, limite atingido, permissão pendente/revogada e ações destrutivas (depende de T033)
- [X] T038 [US6] Auditar acessibilidade e responsividade em `app/src/main/java/com/nodist/ui/` garantindo alvos clicáveis mínimos `48.dp x 48.dp` (incluindo ícones de lixeira, fechar, voltar e `DayOfWeekSelector`), `heightIn(min = ...)` em cards (sem cortes com fonte ampliada), `contentDescription` em todos os botões somente-ícone e logos, e `statusBarsPadding()` / `navigationBarsPadding()` / `imePadding()` em todas as telas e modais (depende de T037)

---

## Phase 9: Polish & Cross-Cutting Verification

**Purpose**: Validação final de build, testes automatizados e checklist em dispositivo Android físico.

- [X] T039 Executar `./gradlew testDebugUnitTest assembleDebug lintDebug` verificando 100% de aprovação nos testes unitários (`TimeFormattersTest`, `AppRulesViewModelTest`, `RuleEvaluatorTest`, `RuleValidatorTest`, `DayOfWeekMaskTest`, `BlockDebounceTrackerTest`), compilação limpa e ausência de permissão `INTERNET` em `app/src/main/AndroidManifest.xml` (depende de T008, T034, T038)
- [ ] T040 Executar `./gradlew connectedDebugAndroidTest` (cobrindo `AppSelectionScreenTest`, `DayOfWeekSelectorTest`, `ScheduleEditorSheetTest`, `NodistDatabaseTest` e `DailyResetWorkerTest`) e validar manualmente o checklist em dispositivo Android físico documentado em `specs/004-visual-interface-flows/quickstart.md` (depende de T028, T035, T036, T039)

---

## Dependencies & Execution Order

### Phase Dependencies

- **Phase 1 (Setup)**: Sem dependências — inicia imediatamente (`T001`–`T005` em paralelo, seguidos por `T006`).
- **Phase 2 (Foundational)**: Depende da Phase 1 — **BLOQUEIA** todas as User Stories (`US1`–`US6`).
- **Phases 3–7 (`US1`–`US5`)**: Todas dependem da conclusão da Phase 2. `US1`, `US2`, `US3`, `US4` e os arquivos de estado/sheet/VM de `US5` podem ser desenvolvidos em paralelo, convergindo em `T033` (`NodistNavHost` + `MainActivity` + remoção dos arquivos legados).
- **Phase 8 (`US6`)**: Depende de `T033` (auditoria transversal sobre todas as 5 telas finalizadas).
- **Phase 9 (Polish)**: Depende de `T038` e dos testes das fases anteriores.

### User Story Dependencies

- **US1 (Onboarding — P1)**: Depende apenas da Phase 2.
- **US2 (BlockingScreen/Activity — P1)**: Depende apenas da Phase 2.
- **US3 (Dashboard — P1)**: Depende apenas da Phase 2.
- **US4 (AppSelection — P2)**: Depende apenas da Phase 2.
- **US5 (AppRules + ScheduleEditor + NavHost — P2)**: `T029`–`T032` dependem apenas da Phase 2; `T033` integra `US1`, `US3`, `US4` e `US5` no `NodistNavHost`.
- **US6 (Identidade Visual & Acessibilidade — P3)**: Audita e valida `US1`–`US5` completas.

### Parallel Opportunities

- **Phase 1**: `T001`, `T002`, `T003`, `T004`, `T005` em paralelo.
- **Phase 2**: `T007`, `T009`, `T010`, `T012`, `T013`, `T014`, `T015` em paralelo; depois `T008` e `T011` em paralelo.
- **Phases 3–7**:
  - `T016` (US1), `T019` + `T020` (US2), `T022` (US3), `T025` (US4), `T029` (US5) em paralelo.
  - Dentro de US5: após `T029`, executar `T030` (`AppRulesViewModel`) e `T031` (`ScheduleEditorSheet`) em paralelo; após conclusão dos respectivos alvos, executar `T034`, `T035` e `T036` em paralelo.

---

## Parallel Example: User Story 5

```bash
# Após T029 (AppRulesUiState.kt), paralelizar ViewModel e BottomSheet:
Task: "T030 [P] [US5] Criar AppRulesViewModel em app/src/main/java/com/nodist/ui/rules/AppRulesViewModel.kt"
Task: "T031 [P] [US5] Criar ScheduleEditorSheet em app/src/main/java/com/nodist/ui/rules/ScheduleEditorSheet.kt"

# Em paralelo com a integração final, criar os testes de US5:
Task: "T034 [P] [US5] Criar AppRulesViewModelTest em app/src/test/java/com/nodist/ui/rules/AppRulesViewModelTest.kt"
Task: "T035 [P] [US5] Criar DayOfWeekSelectorTest em app/src/androidTest/java/com/nodist/ui/components/DayOfWeekSelectorTest.kt"
Task: "T036 [P] [US5] Criar ScheduleEditorSheetTest em app/src/androidTest/java/com/nodist/ui/rules/ScheduleEditorSheetTest.kt"
```

---

## Implementation Strategy

### MVP Increment (P1 Primeiro)

1. Concluir **Phase 1 (Setup)** e **Phase 2 (Foundational)** (`T001`–`T015`), validando `TimeFormattersTest`.
2. Concluir **US1 (Onboarding)**, **US2 (BlockingActivity/Screen)** e **US3 (Dashboard)** (`T016`–`T024`).
3. Validar visualmente via `@Preview`s e testes de interceptação isolada antes de seguir.

### Entrega Incremental Completa (`SPEC 04`)

4. Concluir **US4 (AppSelection + teste Compose)** (`T025`–`T028`).
5. Concluir **US5 (AppRules + ScheduleEditorSheet + NodistNavHost + testes)** (`T029`–`T036`).
6. Concluir **US6 (Auditoria visual, strings e acessibilidade)** (`T037`–`T038`).
7. Executar **Phase 9 (`T039`–`T040`)**: suite completa JVM + `androidTest` + validação física no dispositivo.

---

## Notes

- Tarefas marcadas com `[P]` operam em arquivos distintos sem conflito de edição.
- Não adicionar dependências externas no Gradle (`libs.versions.toml` já cobre 100% do escopo).
- A remoção dos arquivos legados (`BlockScreen.kt` em `T021`; `NodistNavGraph.kt`, `AppRuleConfigScreen.kt`, `AppRuleConfigViewModel.kt` em `T033`) ocorre somente junto à criação dos seus substitutos para manter o projeto sempre compilável.
- Caso o Google Stitch forneça ajustes finais de hex após a implementação, basta atualizar `Color.kt` (`T003`).
