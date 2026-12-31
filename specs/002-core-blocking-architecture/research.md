# Phase 0 Research: Alinhamento Arquitetural do Núcleo (`SPEC 02`)

**Feature**: `002-core-blocking-architecture` | **Date**: 2026-12-31 | **Spec**: [spec.md](spec.md)

Este documento consolida as decisões técnicas de alinhamento do código-fonte atual (`001-nodist-mvp`)
à arquitetura oficial definida na **SPEC 02**, mantendo 100% de conformidade com a Constituição do
Projeto (v1.0.0) e preservando integralmente o design validado no Google Stitch.

---

## 1. Migração de Namespace e `applicationId` (`com.example.nodist` → `com.nodist`)

- **Decision**: Migrar `namespace` e `applicationId` em `app/build.gradle.kts` de `com.example.nodist` para `com.nodist`, movendo todas as fontes (`main`, `test`, `androidTest`) para `java/com/nodist/` e removendo integralmente `java/com/example/nodist/`.
- **Rationale**:
  - Elimina o identificador temporário de template do Android Studio (`com.example.*`) e adota o pacote definitivo especificado na `SPEC 02` (`com.nodist`).
  - Como o app ainda está em estágio MVP local de desenvolvimento (sem publicação na Play Store), migrar agora evita custo de migração futuro.
  - **Impacto operacional documentado:** no dispositivo físico (Galaxy S23), a instalação de `com.nodist` cria uma nova identidade de aplicativo; deve-se desinstalar o build antigo `com.example.nodist` (`adb uninstall com.example.nodist`) para não manter dois ícones no launcher e conceder as 3 permissões ao novo pacote `com.nodist`.
- **Alternatives considered**:
  - Manter `com.example.nodist` e apenas mover subpacotes: Deixa divergência permanente contra a `SPEC 02` e impede futura publicação limpa.

---

## 2. Alinhamento Estrutural de Pacotes e Componentes (`SPEC 02`)

- **Decision**: Reorganizar o código exatamente nas camadas e nomes da `SPEC 02`:
  - `com.nodist.di.AppContainer` (extraído da raiz para `di/`)
  - `com.nodist.data.system.UsageStatsProvider` (antes `UsageStatsReader`) e `PermissionChecker` (antes `PermissionMonitor`)
  - `com.nodist.domain.model.{ManagedApp, BlockSchedule, BlockDecision, BlockReason, WeekdayMask, PermissionStatus}`
  - `com.nodist.domain.evaluator.{RuleEvaluator, RuleValidator}`
  - `com.nodist.service.{NodistAccessibilityService, BlockDebounceTracker, DailyResetWorker, DailyResetScheduler}`
  - `com.nodist.ui.apps.*` (antes `ui.appselection.*`) e `com.nodist.ui.blocker.{BlockingActivity, BlockScreen}` (antes `ui.block.*`)
- **Rationale**:
  - Estabelece correspondência 1-para-1 entre especificações (`SPEC 02`, `SPEC 03`, `SPEC 04`) e o código real, facilitando manutenção e leitura didática (Princípio IV).
  - Mantém `BlockDebounceTracker` em `service/` porém **sem qualquer import `android.*`**, garantindo execução instantânea de `BlockDebounceTrackerTest` na JVM.
- **Alternatives considered**:
  - Criar *typealiases* mantendo os nomes antigos: Introduziria duplicidade confusa de vocabulário (contra Princípio IV — Zero Over-Engineering).

---

## 3. Assinatura Pura do `RuleEvaluator` (`domain/evaluator/RuleEvaluator.kt`)

- **Decision**: Implementar a assinatura explícita da `SPEC 02` no `RuleEvaluator` recebendo `dailyLimitMinutes: Int?`, `usedMinutesToday: Int`, `schedules: List<BlockSchedule>`, `currentMinuteOfDay: Int` (`0..1439`), `currentDayOfWeek: Int` (bitmask) e `previousDayOfWeek: Int` (bitmask), retornando `BlockDecision` (`Allowed` | `Blocked(reason, limitMinutes?, unblockMinuteOfDay?)`), além de uma sobrecarga conveniente para `ManagedApp` + `DayOfWeek`.
- **Rationale**:
  - Elimina até mesmo dependência implícita de conversão de `DayOfWeek` nos testes unitários diretos do motor de regras, deixando a aritmética de bitmask (`currentDayOfWeek` e `previousDayOfWeek`) 100% explícita e transparente para intervalos que cruzam meia-noite (`22:00`–`07:00`).
  - Zero imports de `android.*`, testável na JVM em milissegundos.
- **Alternatives considered**:
  - Receber apenas `DayOfWeek` sem a sobrecarga por bitmask: Desalinhado com o contrato da Seção 5 da `SPEC 02`.

---

## 4. Hardening do Fluxo de Interceptação (`NodistAccessibilityService` & `BlockingActivity`)

- **Decision**:
  1. Usar `CoroutineScope(SupervisorJob() + Dispatchers.IO)` no `NodistAccessibilityService` (iniciado em `onServiceConnected()`, cancelado em `onDestroy()`) alimentando cache `@Volatile` / `AtomicReference<Map<String, ManagedApp>>` via `Flow` do Room.
  2. Adicionar guarda explícita `BlockingActivity.isVisible` junto ao filtro `targetPackage == applicationContext.packageName` para evitar relançamento redundante enquanto a tela de bloqueio já estiver ativa.
  3. Incluir explicitamente `Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS` nas flags de disparo da `BlockingActivity` (junto de `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TOP | FLAG_ACTIVITY_NO_ANIMATION`).
- **Rationale**:
  - Atende letra por letra a Seção 4 e Seção 8 da `SPEC 02`.
  - Mantém custo `O(1)` puramente em memória para todos os pacotes não monitorados, sem tocar no Room ou no `UsageStatsManager` na Main Thread.
- **Alternatives considered**:
  - Confiar apenas no atributo `android:excludeFromRecents="true"` no manifesto: Adicionar também a flag na `Intent` garante comportamento uniforme entre fabricantes Android (ex.: Samsung One UI).

---

## 5. Nomenclatura de Tabelas Room (`block_events`, `daily_usage_summary`, `block_schedules`)

- **Decision**: Alinhar os nomes de tabelas Room aos nomes referenciados na `SPEC 02`: `monitored_apps`, `block_schedules`, `block_events` e `daily_usage_summary` (mantendo banco versão `1`, já que o `applicationId` muda para `com.nodist` e gera base limpa sem conflito de migração).
- **Rationale**:
  - Garante consistência direta entre `SPEC 02`, próxima `SPEC 03` (Data Spec) e o schema SQLite real.
  - Preserva integridade de `ON DELETE CASCADE` em `block_schedules`, preservação histórica em `block_events` e chave primária composta `(date_iso, package_name)` com `@Upsert` em `daily_usage_summary`.
- **Alternatives considered**:
  - Manter `blocked_attempts` / `daily_usage_summaries`: Criaria divergência nominal com `SPEC 02` e `SPEC 03`.

---

## 6. Eliminação de Warnings de Compilação (`PermissionChecker`)

- **Decision**: Substituir `AppOpsManager.unsafeCheckOpNoThrow` (depreciado em API 36/37) por `AppOpsManagerCompat` / ramificação de API limpa (`checkOpNoThrow` com `@Suppress("DEPRECATION")` apenas onde aplicável ou `AppOpsManager` compatível), eliminando o único warning observado no build anterior.
- **Rationale**:
  - Mantém compilação 100% limpa em `compileSdk = 37` e `minSdk = 24`.
- **Alternatives considered**:
  - Ignorar warning: Baixa qualidade de manutenção desnecessária.
