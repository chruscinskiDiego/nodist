# Phase 0 Research: Nodist MVP

**Feature**: `001-nodist-mvp` | **Date**: 2026-12-31 | **Spec**: [spec.md](spec.md)

Este documento consolida todas as decisões técnicas para o MVP do **Nodist**, alinhadas à
Constituição do Projeto (v1.0.0) e ao projeto Android existente (`AGP 9.5.3`, `Kotlin 2.2.10`,
`minSdk 24`, `compileSdk 37`, `Jetpack Compose BOM 2026.02.01`).

---

## 1. Leitura Precisa do Tempo de Uso Diário (`UsageStatsManager`)

- **Decision**: Calcular o tempo de uso diário do aplicativo a partir de `UsageStatsManager.queryEvents(startMillis, endMillis)` reconstruindo sessões em primeiro plano (`ACTIVITY_RESUMED` / `MOVE_TO_FOREGROUND` até `ACTIVITY_PAUSED` / `MOVE_TO_BACKGROUND` / `ACTIVITY_STOPPED`), com janela auxiliar de *lookback* antes de `00:00:00` local para capturar sessões já abertas na virada do dia e recorte exato no intervalo `[startOfDay, now]`.
- **Rationale**:
  - `UsageStatsManager.queryUsageStats(INTERVAL_DAILY, ...)` frequentemente agrega dados em janelas desalinhadas da meia-noite local (janelas UTC ou rolantes de 24h), gerando totais imprecisos no Dashboard e bloqueios antecipados ou atrasados.
  - A reconstrução via `queryEvents` entrega precisão de segundos exatamente desde `00:00:00` local (`FR-007`), executa em poucos milissegundos e respeita integralmente a delegação ao Android sem nenhum *polling*.
  - Durante a interceptação (`NodistAccessibilityService`), `UsageStatsManager` só é consultado quando o aplicativo em primeiro plano está presente no cache em memória **e** possui `dailyLimitMinutes != null`. Apps apenas com regra de horário são decididos em < 5 ms puramente em memória.
- **Alternatives considered**:
  - `queryUsageStats(INTERVAL_DAILY, ...)`: Rejeitado por inconsistência conhecida de fuso/janela entre fabricantes Android.
  - Contagem própria em serviço em segundo plano com timer: Rejeitado por violar o Princípio I (Zero Polling) e drenar bateria.

---

## 2. Mecanismo de Exibição da Tela de Bloqueio (`BlockActivity` + `SYSTEM_ALERT_WINDOW`)

- **Decision**: Exibir a tela de bloqueio por meio de uma `Activity` dedicada (`BlockActivity`, Jetpack Compose) com `launchMode="singleTask"`, `excludeFromRecents="true"`, `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TOP | FLAG_ACTIVITY_NO_ANIMATION`, mantendo a permissão `SYSTEM_ALERT_WINDOW` como pré-requisito obrigatório no onboarding.
- **Rationale**:
  - A partir do Android 10 (API 29 até API 37), o sistema restringe fortemente `startActivity()` originado de serviços em segundo plano (Background Activity Launch restrictions). Possuir `SYSTEM_ALERT_WINDOW` concedida (`Settings.canDrawOverlays(context)`) garante isenção oficial e consistente em diferentes OEMs (Samsung OneUI, Xiaomi HyperOS/MIUI, Motorola, Pixel).
  - Usar `BlockActivity` em Jetpack Compose evita acoplar `WindowManager.addView()` com `LifecycleOwner`/`SavedStateRegistryOwner` manuais, mantém baixo consumo de RAM, facilita `BackHandler` para interceptar o botão/gesto Voltar e redirecionar imediatamente para `ACTION_MAIN` / `CATEGORY_HOME` (`FR-012`), e apresenta a tela sem animação de transição em < 300 ms (`SC-001`).
- **Alternatives considered**:
  - Overlay direto via `WindowManager` + `ComposeView`: Maior complexidade de ciclo de vida, tratamento manual de foco/tecla Voltar e risco de vazamento de janela.
  - Notificação de tela cheia (`fullScreenIntent`): Não impede interação imediata com o app bloqueado quando a tela já está desbloqueada.

---

## 3. Interceptação Orientada a Eventos e Cache em Memória (`NodistAccessibilityService`)

- **Decision**: Configurar `NodistAccessibilityService` com `accessibilityEventTypes="typeWindowStateChanged"`, `accessibilityFeedbackType="feedbackGeneric"`, `notificationTimeout="100"` e sem flags invasivas (não lê conteúdo de tela, `canRetrieveWindowContent="false"`). O serviço mantém um cache em memória (`StateFlow` / `AtomicReference<Map<String, MonitoredAppWithRules>>`) alimentado reativamente por `Flow` do Room dentro de um `CoroutineScope(SupervisorJob() + Dispatchers.Default)`.
- **Rationale**:
  - Cumpre rigorosamente o Princípio I (Zero Polling) e as Diretrizes Arquiteturais (consulta em memória sem queries bloqueantes na main thread).
  - `canRetrieveWindowContent="false"` reforça o Princípio III (Privacidade Absoluta): o serviço só recebe o `packageName` da janela em primeiro plano, nunca texto ou hierarquia de views do usuário.
  - Ignora imediatamente `packageName == context.packageName`, `null`/vazio e pacotes ausentes no mapa em memória.
  - Aplica *debounce* em memória por pacote (`ConcurrentHashMap<String, Long>`, janela padrão de 5 segundos) para impedir gravação duplicada de `BlockedAttempt` em múltiplos eventos `TYPE_WINDOW_STATE_CHANGED` da mesma abertura (`FR-013`).
- **Alternatives considered**:
  - Consultar o Room sincronamente no `onAccessibilityEvent`: Rejeitado pela Constituição (bloqueia a thread principal e degrada latência de troca de janela).
  - Escutar `typeWindowContentChanged`: Gera volume altíssimo de eventos e desperdício de CPU/bateria.

---

## 4. Visibilidade de Aplicativos Instalados no Android 11+ (`<queries>`)

- **Decision**: Declarar `<queries>` com `<intent>` para `ACTION_MAIN` + `CATEGORY_LAUNCHER` no `AndroidManifest.xml` e consultar aplicativos via `PackageManager.queryIntentActivities(...)`, filtrando o próprio `context.packageName`.
- **Rationale**:
  - Atende perfeitamente `FR-004` (apenas aplicativos com *launcher intent*, ocultando serviços internos de sistema e excluindo o próprio Nodist).
  - Evita declarar `QUERY_ALL_PACKAGES` (permissão excessiva e restrita em políticas Android), preservando privacidade e simplicidade.
  - Ícones são carregados sob demanda (`PackageManager.getApplicationIcon`) com tratamento gracioso de `PackageManager.NameNotFoundException` para aplicativos desinstalados (`FR-019`).
- **Alternatives considered**:
  - `QUERY_ALL_PACKAGES` + `getInstalledApplications`: Expõe processos internos irrelevantes e exige justificativa pesada de permissão.

---

## 5. Compatibilidade de Data/Hora com `minSdk = 24` e Pureza do `domain/`

- **Decision**: Habilitar `coreLibraryDesugaring` (`com.android.tools:desugar_jdk_libs`) no `app/build.gradle.kts` para disponibilizar `java.time` (`LocalDate`, `LocalTime`, `DayOfWeek`, `ZoneId`, `ZonedDateTime`) a partir da API 24, mantendo `RuleEvaluator` e modelos de domínio 100% em Kotlin + `java.time` puro (zero imports `android.*`).
- **Rationale**:
  - `java.time` elimina bugs clássicos de `Calendar` (meses 0-indexados, mutabilidade, fuso horário e virada de meia-noite).
  - Mantém o pacote `domain/` completamente independente do Android SDK, permitindo testes unitários ultrarrápidos na JVM via `./gradlew testDebugUnitTest` (Princípio de Qualidade e Testes).
  - Para os dias da semana no banco local, adotar máscara de 7 bits (`WeekdayMask`: bit 0 = Domingo `1` até bit 6 = Sábado `64`, intervalo válido `1..127`), tornando armazenamento compacto, determinístico e fácil de testar.
- **Alternatives considered**:
  - `java.util.Calendar`: Verboso, mutável e propenso a erros em intervalos que cruzam meia-noite.
  - `kotlinx-datetime`: Dependência extra desnecessária já que `java.time` + desugaring é nativo da plataforma Android/JDK.

---

## 6. Persistência Local (`Room` + `KSP`) e Idempotência Histórica

- **Decision**: Utilizar Room (`androidx.room:room-runtime`, `room-ktx`, `room-compiler` via plugin `com.google.devtools.ksp`) como fonte única de verdade em SQLite local, com 4 tabelas: `monitored_apps`, `schedule_rules`, `blocked_attempts` e `daily_usage_summaries`.
- **Rationale**:
  - Obrigatório pela Constituição (Stack Oficial).
  - `schedule_rules` possui `ForeignKey` com `ON DELETE CASCADE` para `monitored_apps`.
  - `daily_usage_summaries` utiliza chave primária composta `(date, package_name)` com operação `@Upsert`, garantindo zero duplicidades (`FR-016`, `SC-005`).
  - `blocked_attempts` e `daily_usage_summaries` não removem histórico em cascata ao desativar ou desinstalar um aplicativo, preservando os indicadores do dia e o histórico local.
- **Alternatives considered**:
  - `kapt` para Room: Obsoleto e incompatível com a stack Kotlin 2.2 / AGP 9.x; KSP é o padrão oficial mais rápido.
  - DataStore / SharedPreferences: Inadequado para múltiplos intervalos 1:N, consultas por intervalo de data e histórico consolidado.

---

## 7. Injeção de Dependências Leve (Zero Over-Engineering)

- **Decision**: Adotar injeção manual de dependências via `AppContainer` instanciado em `NodistApplication : Application()`, com `ViewModelProvider.Factory` (`androidx.lifecycle.viewmodel.initializer`) para os ViewModels e acesso direto ao container pelo `NodistAccessibilityService` e `DailyResetWorker`.
- **Rationale**:
  - Cumpre o Princípio IV (Simplicidade Pragmática — Zero Over-Engineering): evita adicionar Hilt/Dagger, plugins adicionais de bytecode/KSP e tempo extra de compilação para um aplicativo de escopo enxuto com ~4 repositórios e ~4 ViewModels.
  - Facilita testes unitários injetando fakes diretamente nos construtores.
- **Alternatives considered**:
  - Hilt/Dagger: Over-engineering para o MVP, aumenta APK e complexidade de build em AGP 9.x.
  - Koin: Adiciona dependência externa de terceiros desnecessária quando um `AppContainer` de ~50 linhas resolve completamente.

---

## 8. Consolidação Diária via `WorkManager` (Modo *Doze* e Reinicialização)

- **Decision**: Agendar `DailyResetWorker : CoroutineWorker` via `WorkManager.enqueueUniquePeriodicWork("nodist_daily_consolidation", ExistingPeriodicWorkPolicy.KEEP, ...)` com período de 24 horas e atraso inicial calculado para o próximo `00:05` local, executando consolidação idempotente do dia anterior (`LocalDate.now().minusDays(1)`).
- **Rationale**:
  - `WorkManager` respeita nativamente o modo *Doze* e sobrevive a reinicializações do dispositivo (`RNF-05`, `FR-016`, `FR-018`).
  - Agendar para `00:05` evita corrida com a virada exata do relógio para eventos de uso do dia encerrado.
  - A consolidação lê todos os apps monitorados ativos (e apps com tentativas registradas ontem), calcula minutos usados no dia anterior via `UsageStatsReader` e soma `blocked_attempts` daquele intervalo de 24h, fazendo `@Upsert` em `daily_usage_summaries`.
- **Alternatives considered**:
  - `AlarmManager.setExactAndAllowWhileIdle`: Acorda o dispositivo desnecessariamente em modo *Doze* e exige permissões extras (`SCHEDULE_EXACT_ALARM`), contrariando a Constituição.

---

## 9. Navegação, UI e Portão Design-First (Google Stitch)

- **Decision**: Utilizar `androidx.navigation:navigation-compose` (Navigation Compose oficial) para o grafo de telas do MVP (`Onboarding`, `Dashboard`, `AppSelection`, `AppRuleConfig`) e `BlockActivity` independente para interceptação. **Portão Constitucional (Princípio V):** nenhuma especificação visual (`ui-spec`) nem implementação de telas Jetpack Compose será iniciada antes da validação do protótipo visual no **Google Stitch**.
- **Rationale**:
  - Permite desenvolver e validar integralmente toda a fundação técnica (`data/`, `domain/` + testes unitários, `service/` + `WorkManager`, ViewModels e contratos de estado) sem violar o Princípio V.
  - Quando o protótipo no Google Stitch for aprovado, a camada de telas Compose consumirá diretamente os contratos definidos em [contracts/ui-state-contracts.md](contracts/ui-state-contracts.md).
- **Alternatives considered**:
  - Implementar telas Compose antes do protótipo Stitch: Proibido explicitamente pelo Princípio V da Constituição.
