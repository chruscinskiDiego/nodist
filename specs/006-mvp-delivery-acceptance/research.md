# Research & MVP Readiness Audit Findings (`006-mvp-delivery-acceptance`)

**Date**: 2026-12-31 | **Feature**: `006-mvp-delivery-acceptance` | **Spec**: [spec.md](spec.md)

## 1. Estado Real de Convergência das Fases 0 a 5 no Repositório

- **Decision**: Tratar `006-mvp-delivery-acceptance` como a etapa formal de convergência, auditoria automatizada de conformidade, limpeza de artefatos residuais, validação em dispositivo físico e portão Go/No-Go (`v1.0.0-mvp`) sobre as entregas já versionadas das specs `001` a `005`.
- **Rationale**:
  - Auditoria direta do repositório na data atual (`HEAD = 53fda0d`) confirma:
    - **Fase 0 (Setup Base)**: `minSdk = 26`, KSP + `room.schemaLocation`, zero dependências proibidas, `nodist_logo.png` (`512x512`) e ícone adaptativo (`#0B0B0D`), `accessibility_service_config.xml` (`canRetrieveWindowContent="false"`, `feedbackGeneric`, `typeWindowStateChanged`, sem `packageNames`), `AndroidManifest.xml` sem `INTERNET` e com `allowBackup="false"`, e `app/schemas/com.nodist.data.local.NodistDatabase/1.json` versionado.
    - **Fase 1 (Domínio Puro)**: zero imports `android.*` em `com.nodist.domain`; `DayOfWeekMaskTest` (4), `RuleEvaluatorTest` (12), `RuleValidatorTest` (5) — 100% verdes.
    - **Fase 2 (Persistência Local)**: 4 entidades Room + FK `CASCADE` + `NodistTypeConverters` + `PackageBlockCount` + `NodistDatabase` (`version = 1`, `exportSchema = true`, sem `fallbackToDestructiveMigration()`) + `NodistDatabaseTest` compilando.
    - **Fase 3 (Sistema & Repositórios)**: `UsageSessionCalculator` (zero `android.*`, 6 testes verdes), `UsageStatsProvider`, `InstalledAppsProvider`, `PermissionChecker` com fallbacks e `MonitoredAppRepository` / `UsageHistoryRepository`.
    - **Fase 4 (Serviços & DI)**: `BlockDebounceTracker` monotônico (2 testes), `DailyResetScheduler` / `DailyResetWorker` (3 testes JVM + `DailyResetWorkerTest` compilando), `NodistAccessibilityService` (filtro `systemui` + anti-bloqueio fantasma), `AppContainer` e `NodistApplication`.
    - **Fase 5 (UI Compose)**: tema escuro fixo (`dynamicColor = false`), `TimeFormatters` (4 testes), `AppIcon` (`LruCache(60)` async), `StatusBadge`, `PermissionBanner`, `DayOfWeekSelector`, 5 telas + `ScheduleEditorSheet` + `NodistNavHost` + `AppRulesViewModelTest` (3 testes) + 3 testes Compose `androidTest` compilando.
  - **Itens pendentes reais para fechar o Go/No-Go (Fase 6)**:
    1. Verificação de resíduos (ex.: `backup_rules.xml` e `data_extraction_rules.xml` não referenciados após `allowBackup="false"`, conferência de `lint-results-debug`).
    2. Registro formal da auditoria de conformidade (Merged Manifest sem `INTERNET`/`QUERY_ALL_PACKAGES`, `allowBackup="false"`, zero polling, tamanho do APK debug e release com R8).
    3. Execução de `./gradlew connectedDebugAndroidTest` (5 suites instrumentadas: `NodistDatabaseTest`, `DailyResetWorkerTest`, `AppSelectionScreenTest`, `DayOfWeekSelectorTest`, `ScheduleEditorSheetTest`) em dispositivo Android físico (API 26+).
    4. Execução e registro dos 11 cenários da bateria física (`T6.3` da `SPEC 06`).
    5. Criação da tag Git `v1.0.0-mvp` somente após aprovação de todos os itens Go/No-Go.
- **Alternatives considered**:
  - Reimplementar do zero as Fases 0–5: rejeitada pois o código das specs `001`–`005` já está implementado, versionado e passando em 39/39 testes JVM.

## 2. Verificação de Tamanho de APK (Debug vs. Release Otimizado)

- **Decision**: Auditar tanto o APK debug (`app/build/outputs/apk/debug/app-debug.apk`, atualmente ~13 MB sem minificação) quanto o build otimizado (`./gradlew assembleRelease` ou medição de conteúdo do APK) para confirmar leveza real e ausência de bibliotecas pesadas ou permissões indevidas.
- **Rationale**:
  - O APK debug inclui símbolos de depuração, `ui-tooling` e código não minificado pelo R8; verificar o tamanho e a composição de dependências garante aderência objetiva ao `RNF-04` e ao Princípio IV da Constituição.
- **Alternatives considered**:
  - Olhar apenas o tamanho do APK debug: rejeitada por superestimar o tamanho real entregue ao usuário final.

## 3. Limpeza de Recursos de Backup Residuais

- **Decision**: Verificar durante a auditoria da Fase 6 se `app/src/main/res/xml/backup_rules.xml` e `app/src/main/res/xml/data_extraction_rules.xml` geram alerta `UnusedResources` no Lint após `android:allowBackup="false"` e removê-los caso não possuam mais referência.
- **Rationale**:
  - Com `android:allowBackup="false"` (obrigatório pela `SPEC 05` e `SPEC 06`), arquivos de regras de backup em nuvem ficam órfãos e contradizem visualmente a política de zero backup em nuvem.
- **Alternatives considered**:
  - Deixar arquivos XML de backup órfãos no projeto: rejeitada por poluir o lint e gerar ambiguidade na auditoria de privacidade.

## 4. Política de Tagging `v1.0.0-mvp`

- **Decision**: Bloquear a criação da tag Git `v1.0.0-mvp` até que o usuário confirme a aprovação da suíte instrumentada (`./gradlew connectedDebugAndroidTest`) e dos 11 itens da bateria em dispositivo físico. Enquanto o aparelho não estiver conectado, o relatório de Go/No-Go deve registrar status explícito `READY FOR PHYSICAL ACCEPTANCE (NO-GO UNTIL PHYSICAL CHECKLIST PASSES)`.
- **Rationale**:
  - A Constituição (seção *Qualidade, Testes e Validação*) exige validação funcional de bloqueio em dispositivo Android físico real sobre apps como Instagram e TikTok antes de considerar o MVP concluído.
- **Alternatives considered**:
  - Criar a tag `v1.0.0-mvp` apenas com testes JVM: rejeitada pois viola o critério explícito de Go/No-Go da `SPEC 06` (Seção 4) e da Constituição.
