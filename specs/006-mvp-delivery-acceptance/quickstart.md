# Quickstart & Final MVP Acceptance Runbook (`006-mvp-delivery-acceptance`)

**Date**: 2026-12-31 | **Feature**: `006-mvp-delivery-acceptance` | **Spec**: [spec.md](spec.md)

Roteiro executável completo para fechar a auditoria técnica, rodar todas as suítes automatizadas, completar os 11 cenários em dispositivo físico e selar a tag `v1.0.0-mvp`.

---

## 1. Validação Automatizada Local (Sem Dispositivo)

```bash
./gradlew testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug lintDebug
```

**Critérios esperados**:
- **39/39 testes unitários JVM aprovados** (`RuleEvaluatorTest`, `RuleValidatorTest`, `DayOfWeekMaskTest`, `UsageSessionCalculatorTest`, `BlockDebounceTrackerTest`, `DailyResetDelayCalculatorTest`, `TimeFormattersTest`, `AppRulesViewModelTest`).
- **5/5 suites instrumentadas compiladas** sem erro (`NodistDatabaseTest`, `DailyResetWorkerTest`, `AppSelectionScreenTest`, `DayOfWeekSelectorTest`, `ScheduleEditorSheetTest`).
- **Lint & Build Debug** sem erros.

---

## 2. Auditoria Estática de Privacidade, Zero Polling, Schema e APK (`T6.2`)

Execute a bateria de auditoria local:
- Verificar `app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml` sem `<uses-permission>` de `INTERNET` ou `QUERY_ALL_PACKAGES` e com `android:allowBackup="false"`.
- Confirmar zero ocorrências de `while (true)`, `Timer(`, `scheduleAtFixedRate` ou loops com `delay(` em `app/src/main/java/`.
- Confirmar zero imports `android.` em `app/src/main/java/com/nodist/domain/` e `UsageSessionCalculator.kt`.
- Confirmar `app/schemas/com.nodist.data.local.NodistDatabase/1.json` versionado (`git ls-files app/schemas/`).
- Confirmar tamanho enxuto do APK gerado (`app/build/outputs/apk/debug/app-debug.apk` e build `assembleRelease` se desejado).

---

## 3. Suíte Instrumentada & Bateria em Dispositivo Android Físico (`T6.1` + `T6.3`)

Conecte o smartphone Android (8.0+ / API 26+) via Depuração USB ou Wi-Fi (`adb devices`) e execute:

```bash
./gradlew connectedDebugAndroidTest installDebug
```

Percorra os **11 cenários obrigatórios** da `SPEC 06` (Seção 2 — `T6.3`):
1. Conceder as 3 permissões via Onboarding (incluindo liberar *"Configurações restritas"* se exigido no Android 13+) e confirmar atualização automática em `ON_RESUME`.
2. Conferir nas Configurações de Acessibilidade do aparelho que o Nodist não solicita leitura de conteúdo da tela (`canRetrieveWindowContent="false"`).
3. Adicionar Instagram ou TikTok e testar bloqueio por **Intervalo de Horário** (incluindo intervalo cruzando meia-noite) — validar interceptação em `< 300 ms`.
4. Testar bloqueio por **Limite Diário** (ex.: 1 min ou limite menor que o uso já consumido) e confirmar prioridade de `DAILY_LIMIT` em violação simultânea.
5. Confirmar que **"Voltar para o início"** e o gesto **Voltar** retornam ao Home sem reabrir o app bloqueado e sem puxar o Dashboard junto (nem listar nos Recentes).
6. Tocar rapidamente no app bloqueado várias vezes em `< 5s` e validar que **não** duplica `block_events` e **não** gera bloqueio fantasma ao sair rapidamente.
7. Revogar manualmente uma das 3 permissões e confirmar exibição do `PermissionBanner` ao voltar para o Dashboard.
8. Reiniciar o aparelho e validar que o bloqueio continua ativo sem reabrir o Nodist manualmente.
9. Validar comportamento com app monitorado desinstalado (sem crash, badge `"Desinstalado"` e opção desativar/remover).
10. Validar `DailyResetWorkerTest` (gravação idempotente em `daily_usage_summary` + limpeza de eventos `> 90 dias` somente pós-`upsertAll`).
11. Conferir UI em brilho baixo, recortes de câmera/gestos (*edge-to-edge*) e fonte do sistema aumentada.

---

## 4. Encerramento Go/No-Go e Tag `v1.0.0-mvp`

Somente após **100% de aprovação** das etapas 1, 2 e 3:

```bash
git tag -a v1.0.0-mvp -m "Nodist v1.0.0 MVP — Fase 1 validada e aprovada"
```
