# Quickstart & Validation Guide: Motor de Bloqueio e Integrações (`005-blocking-engine-integrations`)

**Date**: 2026-12-31 | **Feature**: `005-blocking-engine-integrations` | **Spec**: [spec.md](spec.md)

Guia de comandos e validações para comprovar todos os contratos de [contracts/engine-and-system-contracts.md](contracts/engine-and-system-contracts.md) e [data-model.md](data-model.md).

---

## 1. Validação Automatizada JVM (Obrigatória — Sem Dispositivo)

```bash
./gradlew testDebugUnitTest
```

**Suites obrigatórias que devem passar 100%**:
- `RuleEvaluatorTest`: sem regras (`Allowed`), limite (`29/30/45 min`), horário normal (`07:59`/`08:00`/`17:59`/`18:00`), dia inativo, travessia de meia-noite (`22:00–07:00` com `previousDayBit`), sobreposição (`08:00–12:00` + `11:00–18:00` -> `18:00`) e prioridade `DAILY_LIMIT` > `SCHEDULE`.
- `RuleValidatorTest`: `EMPTY_PACKAGE_NAME`, `SELF_BLOCK_NOT_ALLOWED`, `INVALID_DAILY_LIMIT` (`0`, `-5`, `1441` vs `null`, `1`, `1440`), `INVALID_MINUTE_OF_DAY`, `SAME_START_AND_END_TIME`, `EMPTY_DAYS_MASK` (`0`, `128`).
- `UsageSessionCalculatorTest`: sessão simples `RESUMED -> PAUSED`, troca interna de Activities (`A RESUMED -> B RESUMED -> A PAUSED -> B PAUSED`), sessão aberta no fim da janela, `PAUSED` órfão, `SCREEN_OFF` fechando sessões abertas, descarte de intervalos negativos e truncamento (`59_999 ms -> 0 min`, `60_000 ms -> 1 min`).
- `BlockDebounceTrackerTest`: relógio monotônico fake em `t = 0, 2000, 4999` (`true`, `false`, `false`), `t = 5000` (`true`) e pacote distinto em `t = 1000` (`true`).
- `DailyResetDelayCalculatorTest`: `23:50 -> 15 min`, `00:02 -> 3 min`, `00:05 -> 24h`.
- Demais suites existentes (`DayOfWeekMaskTest`, `TimeFormattersTest`, `AppRulesViewModelTest`).

---

## 2. Auditoria Estática de Privacidade, Domínio Puro e Build

```bash
./gradlew compileDebugAndroidTestKotlin assembleDebug lintDebug
```

Verificações estáticas obrigatórias:
1. **Domínio 100% puro**: zero ocorrências de `import android.` em `app/src/main/java/com/nodist/domain/` e em `UsageSessionCalculator.kt`.
2. **Manifesto mesclado**: inspecionar `app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml` confirmando:
   - Ausência total de `android.permission.INTERNET`.
   - `android:allowBackup="false"`.
   - `BlockingActivity` com `singleTask`, `excludeFromRecents="true"`, `taskAffinity=""`.
   - `NodistAccessibilityService` com `BIND_ACCESSIBILITY_SERVICE`, `exported="true"` e `label`.
3. **Acessibilidade**: `res/xml/accessibility_service_config.xml` com `canRetrieveWindowContent="false"`, `typeWindowStateChanged`, `feedbackGeneric` e sem `packageNames`.
4. **Build**: `minSdk = 26` sem `coreLibraryDesugaring`.

---

## 3. Testes Instrumentados e Validação em Dispositivo Físico

Com dispositivo Android (8.0+ / API 26+) conectado via USB ou Wi-Fi:

```bash
./gradlew connectedDebugAndroidTest installDebug
```

**Checklist físico (SPEC 05 Seção 9.2)**:
1. Conferir *Merged Manifest* sem `android.permission.INTERNET`.
2. Conceder as 3 permissões via Onboarding (incluindo *"Configurações restritas"* se exigido no Android 13+).
3. Bloquear um app real (ex.: Instagram/TikTok) por horário e confirmar abertura da `BlockingActivity` em `< 300 ms`.
4. Tocar rapidamente em um app bloqueado e voltar imediatamente ao Home -> confirmar ausência de bloqueio fantasma e ausência de duplicidade em `block_events` dentro de 5 segundos.
5. Conferir nas Configurações de Acessibilidade do aparelho que o Nodist não possui permissão de leitura de conteúdo da tela (`canRetrieveWindowContent="false"`).
6. Reiniciar o aparelho e validar que o bloqueio continua ativo sem reabrir o Nodist manualmente.
7. Revogar manualmente uma permissão e confirmar o `PermissionBanner` no Dashboard ao voltar ao app.
8. Executar `DailyResetWorkerTest` confirmando gravação idempotente em `daily_usage_summary` e limpeza de eventos > 90 dias.
