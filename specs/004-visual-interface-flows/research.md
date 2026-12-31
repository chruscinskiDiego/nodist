# Research & Technical Decisions: Interface Visual, Fluxos de Navegação e Experiência de Uso (`004-visual-interface-flows`)

**Date**: 2026-12-31 | **Feature**: `004-visual-interface-flows` | **Spec**: [spec.md](spec.md)

## 1. Paleta Fixa de Tema Escuro e Conformidade WCAG AA (>= 4,5:1)

- **Decision**: Adotar os 12 tokens nomeados da `SPEC 04` em `com.nodist.ui.theme.Color.kt` (`NodistBackground`, `NodistBlockerBackground`, `NodistSurface`, `NodistSurfaceVariant`, `NodistOutline`, `NodistNavyDeep`, `NodistNavyAccent`, `NodistRedLock`, `NodistRedContainer`, `NodistRedText`, `NodistSilver`, `NodistTextPrimary`), com `NodistTheme(dynamicColor = false)` usando exclusivamente `darkColorScheme(...)`, `NodistTypography` e `NodistShapes`. Adicionar um token derivado `NodistNavyContainerText = Color(0xFF9AC0EE)` (ou usar `NodistTextPrimary` `#F0F2F5` nos botões sobre `NodistNavyDeep` e `#9AC0EE` nos badges `Concedida` / `Proteção Ativa` / `Liberado` sobre `NodistNavyDeep`) para garantir contraste AA >= 4,5:1 em todos os pares texto/fundo.
- **Rationale**:
  - Verificação matemática de luminância relativa (WCAG 2.1):
    - `NodistTextPrimary` (`#F0F2F5`) sobre `NodistBackground` (`#121214`): **16,6:1** (PASS).
    - `NodistTextPrimary` (`#F0F2F5`) sobre `NodistSurface` (`#1E1E22`): **14,7:1** (PASS).
    - `NodistTextPrimary` (`#F0F2F5`) sobre `NodistNavyDeep` (`#1E3552`): **11,1:1** (PASS).
    - `NodistSilver` (`#A6ACB6`) sobre `NodistBackground` (`#121214`): **8,2:1** (PASS); sobre `NodistSurface` (`#1E1E22`): **7,3:1** (PASS); sobre `NodistSurfaceVariant` (`#27272D`): **6,4:1** (PASS).
    - `NodistNavyAccent` (`#6E95C9`) sobre `NodistBackground` (`#121214`): **6,1:1** (PASS); sobre `NodistSurface` (`#1E1E22`): **5,4:1** (PASS).
    - `NodistRedText` (`#F08A84`) sobre `NodistRedContainer` (`#3D1615`): **6,6:1** (PASS); sobre `NodistSurface` (`#1E1E22`): **7,1:1** (PASS).
    - **Ponto de atenção resolvido**: `NodistNavyAccent` (`#6E95C9`) diretamente sobre `NodistNavyDeep` (`#1E3552`) atinge **4,03:1** (abaixo de 4,5:1 para texto pequeno `labelMedium`). Usando `NodistNavyOnContainer = Color(0xFF9BC0F0)` (luminância 0,50 -> contraste **6,5:1** sobre `#1E3552`) em `onPrimaryContainer` e nos textos de `StatusBadge` azul-marinho, preserva-se a exata harmonia azul-marinho da logo enquanto atende rigorosamente `FR-014` e `SC-005`.
  - Mantém o vermelho (`NodistRedLock`, `NodistRedContainer`, `NodistRedText`) estritamente reservado para bloqueio ativo, limite atingido, permissão pendente/revogada e ações destrutivas, removendo completamente os tokens verdes (`SuccessContainer` / `OnSuccessContainer`) presentes no rascunho anterior de `001-nodist-mvp`.
  - Todos os valores hex ficam concentrados em `Color.kt`, permitindo substituição trivial caso ajustes finos finais venham do Google Stitch.
- **Alternatives considered**:
  - Manter a paleta verde/cinza do rascunho `001-nodist-mvp`: rejeitada por divergir da `SPEC 04` (que proíbe elementos coloridos fora da identidade azul-marinho + vermelho do cadeado) e usar verde para status `"Liberado"`/`"Concedida"`.
  - Ativar Material You (`dynamicColor = true`): rejeitada explicitamente pela `SPEC 04` e `FR-001` para preservar identidade de marca e baixo estímulo visual independente do papel de parede.

## 2. Carregamento Assíncrono e Cache Limitado de Ícones (`AppIcon.kt`)

- **Decision**: Substituir o carregamento síncrono atual (`remember(packageName)` chamando `PackageManager.getApplicationIcon()` na thread principal) por um `AppIconCache` baseado em `android.util.LruCache<String, ImageBitmap>(60)` combinado com `produceState` e `withContext(Dispatchers.IO)`, rasterizando ícones no teto de `96 x 96 px` e exibindo ícone vetorial neutro (`NodistIcons.AppFallback`) quando `PackageManager.NameNotFoundException` ocorrer ou enquanto o ícone carrega.
- **Rationale**:
  - Evita bloqueio de frames na main thread durante rolagem rápida de `LazyColumn` na `AppSelectionScreen` e no `DashboardScreen` (especialmente em aparelhos com 100+ aplicativos instalados).
  - Limita o consumo máximo de RAM para ícones (~60 × 96 × 96 × 4 bytes ≈ 2,1 MB no pior caso), atendendo ao Princípio I de leveza extrema e `FR-013`.
  - Não adiciona Coil/Glide (zero dependência externa extra, respeitando o Princípio IV).
- **Alternatives considered**:
  - Carregamento síncrono em `remember`: causa engasgos (*jank*) na lista de apps e recria bitmaps a cada composição descartada.
  - Adicionar biblioteca externa de carregamento de imagens (ex.: Coil): over-engineering para ícones locais do `PackageManager` e aumento desnecessário do APK.

## 3. Isolamento Completo de Tarefa da `BlockingActivity`

- **Decision**: Atualizar a declaração de `BlockingActivity` em `app/src/main/AndroidManifest.xml` para incluir `android:taskAffinity=""`, mantendo `android:exported="false"`, `android:launchMode="singleTask"` e `android:excludeFromRecents="true"` (removendo `android:noHistory="true"` apenas se interferir com reentrega via `onNewIntent`, ou mantendo compatibilidade de ciclo de vida controlada por `finish()` ao ir para Home — ver nota abaixo). Configurar `enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT), navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))`, alinhar a constante de extra para `EXTRA_UNBLOCK_MINUTE`, e garantir que tanto `BackHandler(enabled = true)` na `BlockingScreen` quanto `OnBackPressedCallback` na `BlockingActivity` executem `ACTION_MAIN` + `CATEGORY_HOME` + `FLAG_ACTIVITY_NEW_TASK` + `finish()`.
- **Rationale**:
  - Sem `android:taskAffinity=""`, o Android agrupa `BlockingActivity` na mesma afinidade de tarefa da `MainActivity`. Ao disparar `BlockingActivity` com `FLAG_ACTIVITY_NEW_TASK`, o sistema traz a tarefa do Dashboard para o primeiro plano junto com a tela de bloqueio, violando `FR-011` e `SC-002`.
  - Com `taskAffinity=""` + `launchMode="singleTask"` + `excludeFromRecents="true"`, `BlockingActivity` roda em tarefa isolada de instância única, oculta dos aplicativos recentes, e `onNewIntent` atualiza o conteúdo sem empilhar instâncias se o usuário alternar rapidamente entre apps bloqueados.
  - Remover `android:noHistory="true"` evita que sobreposições transitórias do sistema (como barra de notificações ou janela de sistema) destruam silenciosamente a tela de bloqueio revelando o app bloqueado atrás; a finalização explícita ocorre no `navigateToHome()` (`finish()`).
- **Alternatives considered**:
  - Janela `WindowManager` (`SYSTEM_ALERT_WINDOW`) pura sem `Activity`: exigiria gerenciamento manual de `LifecycleOwner`, `SavedStateRegistryOwner` e captura de gesto Voltar no Android 14+ (*predictive back*). A `Activity` isolada com `taskAffinity=""` e permissão `SYSTEM_ALERT_WINDOW` já aprovada na arquitetura `002` permite abertura confiável em segundo plano no Android 10+ com UI Compose limpa e zero boilerplate.

## 4. Separação de Camadas no `AppRulesUiState` (Domínio vs. Entidade Room)

- **Decision**: Manter `schedules: List<BlockSchedule>` (modelo de domínio `com.nodist.domain.model.BlockSchedule`) em `AppRulesUiState` em vez de vazar `BlockScheduleEntity` diretamente para a camada `ui/`.
- **Rationale**:
  - A Constituição (`constitution.md`) exige separação clara entre `data/`, `domain/`, `service/` e `ui/`. O `MonitoredAppRepository.observeApp(packageName)` já mapeia `ManagedAppEntity` + `BlockScheduleEntity` para `ManagedApp` + `BlockSchedule` (com `WeekdayMask` tipado).
  - `BlockSchedule` contém exatamente os mesmos atributos necessários na UI (`id`, `startMinuteOfDay`, `endMinuteOfDay`, `daysOfWeek: WeekdayMask`, `isEnabled`) e funciona diretamente com `RuleValidator` e `TimeFormatters.formatDaysMask(schedule.daysOfWeek.bits)`.
- **Alternatives considered**:
  - Expor `BlockScheduleEntity` diretamente nos ViewModels: rejeitada por acoplar a camada `ui/` à anotação Room e quebrar o contrato já estabelecido pelo `MonitoredAppRepository` nas specs `002` e `003`.

## 5. Estado de Rascunho do Limite Diário vs. Persistência Imediata de Intervalos (`AppRulesScreen`)

- **Decision**: Na `AppRulesScreen`, modelar explicitamente o limite diário com rascunho em `AppRulesViewModel` (`isLimitEnabled`, `draftDailyLimitMinutes`, `persistedDailyLimitMinutes`, `hasUnsavedLimitChanges`), habilitando o botão `"Salvar"` apenas quando `hasUnsavedLimitChanges == true` e interceptando tanto o botão Voltar da TopAppBar quanto o gesto Voltar do sistema (`BackHandler(enabled = uiState.hasUnsavedLimitChanges)`) com o `AlertDialog` `"Descartar alterações?"`. Em contrapartida, operações de intervalos (`Adicionar`, `Editar`, `Ativar/Desativar`, `Excluir`) continuam com persistência imediata no `MonitoredAppRepository`, com confirmação via `AlertDialog` (ou `Snackbar` com `"Desfazer"`) na exclusão.
- **Rationale**:
  - Alinha exatamente o comportamento com a `SPEC 04` (Seção 5.4) e `FR-009` / `FR-010`, corrigindo o comportamento inconsistente do rascunho `001` onde o limite era salvo imediatamente ao mover o slider/chip e ainda tinha um botão `"Salvar"` sempre ativo.
  - Sincroniza `draft` com `persisted` apenas no primeiro carregamento (e após salvar com sucesso), evitando sobrescrever o rascunho em andamento quando o usuário altera um intervalo na mesma tela.
  - Avisa inline em `NodistRedText` quando `isLimitEnabled && usedMinutesToday >= draftDailyLimitMinutes`, informando bloqueio imediato após salvar.
- **Alternatives considered**:
  - Auto-save silencioso sem botão `"Salvar"`: rejeitada pois contraria explicitamente `FR-009` (exigência de botão `"Salvar"` condicional e diálogo `"Descartar alterações?"`).

## 6. Contagem Agrupada e Aplicativos Desinstalados no `DashboardViewModel`

- **Decision**: Conectar `DashboardViewModel` ao fluxo já implementado na `SPEC 03` (`usageHistoryRepository.observeAvoidedAttemptsGroupedForDate(date)`) em uma única consulta agrupada por pacote, e parar de filtrar aplicativos desinstalados — mapeando-os com `DashboardAppStatus.UNINSTALLED` e disponibilizando ações `onDeactivateApp(packageName)` e `onDeleteAppPermanently(packageName)` acionáveis por botão rápido `"Remover"` ou toque no cartão.
- **Rationale**:
  - Elimina consultas N+1 (aproveitando diretamente `PackageBlockCount` da `SPEC 03`) e entrega o indicador opcional `"N tentativas evitadas hoje"` por cartão (`FR-007`).
  - Garante tratamento gracioso de aplicativos desinstalados (`Edge Case 1` / `FR-006` / `SC-003`) sem quebrar ícones nem esconder silenciosamente registros órfãos.
- **Alternatives considered**:
  - Continuar ocultando apps desinstalados no Dashboard: rejeitada por contradizer `FR-006` e impedir o usuário de remover registros obsoletos.

## 7. Dica de `"Configurações restritas"` no Onboarding (Android 13+)

- **Decision**: Rastrear em `OnboardingViewModel` um contador em memória de cliques no cartão de Acessibilidade (`accessibilityOpenAttempts`). Quando `accessibilityOpenAttempts >= 2` (ou o usuário retorna ao Onboarding após tentar ativar Acessibilidade e o status permanece pendente na segunda tentativa) e `!accessibilityGranted`, expor `showRestrictedSettingsHint = true` em `OnboardingUiState` para exibir a dica discreta no cartão de Acessibilidade.
- **Rationale**:
  - Evita poluir a primeira visualização do Onboarding com jargão técnico, mas ajuda proativamente quem instalou o APK via sideload (Android Studio / USB) no Android 13+ e encontrou o bloqueio de `"Configuração restrita"`.
  - Totalmente determinístico, sem dependências de APIs privadas e facilmente testável.
- **Alternatives considered**:
  - Exibir a dica sempre desde a primeira abertura: rejeitada por adicionar ruído visual desnecessário quando o usuário ainda não tentou ativar.

## 8. Ícones Vetoriais Leves e Centralização 100% em `strings.xml`

- **Decision**: Manter `NodistIcons.kt` com `ImageVector`s definidos sob demanda (adicionando apenas `MoreVert`, `AppFallback` e `Warning` além dos já existentes) sem adicionar `material-icons-extended`, e migrar 100% dos textos de todas as 5 telas, diálogos, badges e `contentDescription`s para `app/src/main/res/values/strings.xml` (incluindo `<plurals>` para contadores como `"1 ativo"`/`"%d ativos"` e `"1 tentativa evitada hoje"`/`"%d tentativas evitadas hoje"`).
- **Rationale**:
  - `material-icons-extended` adiciona dezenas de megabytes antes de R8 e aumenta drasticamente o tempo de build; manter `NodistIcons` customizado preserva o APK ultraleve (`Princípio IV`).
  - Centralizar 100% em `strings.xml` cumpre `FR-003` e `SC-005`, mantendo `TimeFormatters.kt` puro em Kotlin para testes unitários diretos na JVM sem depender de `Context`.
- **Alternatives considered**:
  - Adicionar `androidx.compose.material:material-icons-extended`: rejeitada por peso de dependência desnecessário para ~15 ícones.

## 9. Dependências e Versões Existentes

- **Decision**: Nenhuma nova dependência Gradle é necessária! `gradle/libs.versions.toml` e `app/build.gradle.kts` já fornecem todas as bibliotecas exigidas:
  - Compose BOM `2026.02.01` (`material3`, `ui`, `ui-graphics`, `ui-tooling-preview`, `ui-tooling`, `ui-test-junit4`, `ui-test-manifest`)
  - `navigation-compose` `2.8.9`
  - `lifecycle-runtime-compose` e `lifecycle-viewmodel-compose` `2.8.7`
  - `activity-compose` `1.8.0`
  - `junit` `4.13.2`, `kotlinx-coroutines-test` `1.10.2`, `androidx.junit` `1.1.5`, `espresso-core` `3.5.1`
- **Rationale**: Zero inchaço de dependências (Princípio IV). `LinearProgressIndicator` (com `StrokeCap.Round`), `ModalBottomSheet`, `TimePicker`, `FilterChip`, `FlowRow`, `AlertDialog`, `DropdownMenu`, `SnackbarHost` e animações `animateFloatAsState` / `animateContentSize` já integram o Compose BOM / Material 3 presentes no projeto.
- **Alternatives considered**: Nenhuma biblioteca de terceiros necessária.
