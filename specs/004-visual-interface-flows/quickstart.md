# Quickstart & Validation Guide: Interface Visual e Fluxos (`004-visual-interface-flows`)

**Date**: 2026-12-31 | **Feature**: `004-visual-interface-flows` | **Spec**: [spec.md](spec.md)

Este guia descreve os comandos e roteiros de validação para comprovar que todas as 5 telas, utilitários de formatação, regras de acessibilidade e isolamento da tela de bloqueio funcionam ponta a ponta conforme [contracts/ui-navigation-and-state-contracts.md](contracts/ui-navigation-and-state-contracts.md) e [data-model.md](data-model.md).

---

## 1. Pré-requisitos

- Android Studio / JDK 17+ com Gradle Wrapper (`./gradlew`) funcional no diretório raiz `/Users/diegoc/AndroidStudioProjects/nodist`.
- Para testes instrumentados (`androidTest`) e validação visual real: dispositivo Android físico (Android 8.0+ / preferencialmente Android 13+) conectado via Depuração USB ou Wi-Fi (`adb devices`).

---

## 2. Validação Automatizada Local (JVM — Sem Dispositivo)

Executa todos os testes unitários (incluindo `TimeFormattersTest`, regras de domínio e ViewModels):

```bash
./gradlew testDebugUnitTest
```

**Critérios esperados**:
- `TimeFormattersTest` aprova 100% dos casos:
  - `formatMinutesDuration`: `0` -> `"0 min"`, `42` -> `"42 min"`, `60` -> `"1h"`, `75` -> `"1h 15m"`.
  - `formatMinuteOfDay`: `0` -> `"00:00"`, `480` -> `"08:00"`, `1439` -> `"23:59"`.
  - `formatDaysMask`: `62` -> `"Seg a Sex"`, `65` -> `"Fim de semana"`, `127` -> `"Todos os dias"`, combinações avulsas ordenadas `Dom..Sáb`.
  - `formatShortUsageRatio`: `(12, 45)` -> `"12m / 45m"`, `(65, 90)` -> `"1h 5m / 1h 30m"`.
- Testes existentes de domínio (`RuleEvaluatorTest`, `RuleValidatorTest`, `DayOfWeekMaskTest`, `BlockDebounceTrackerTest`) permanecem 100% verdes.

---

## 3. Compilação e Verificação de Recursos/Build

```bash
./gradlew assembleDebug lintDebug
```

**Critérios esperados**:
- Build `assembleDebug` conclui sem erros de compilação ou recursos ausentes (`strings.xml`, `nodist_logo.png`, `ic_launcher`).
- Verificação estática confirma ausência de permissão `INTERNET` em `AndroidManifest.xml` e presença de `android:taskAffinity=""`, `android:launchMode="singleTask"` e `android:excludeFromRecents="true"` na `BlockingActivity`.

---

## 4. Testes Instrumentados de UI Compose (`androidTest`)

Com um dispositivo físico ou emulador conectado:

```bash
./gradlew connectedDebugAndroidTest
```

**Cenários cobertos**:
1. **`AppSelectionScreenTest`**:
   - Filtragem case-insensitive em tempo real pelo nome do aplicativo.
   - Botão limpar (`X`) restaura a lista completa; busca sem correspondência exibe `"Nenhum aplicativo encontrado para \"...\""` e botão `"Limpar busca"`.
   - O próprio Nodist não aparece na lista selecionável.
2. **`DayOfWeekSelectorTest`**:
   - Alternância de cada um dos 7 botões `D S T Q Q S S` altera exatamente o bit esperado (`1 shl 0` .. `1 shl 6`).
3. **`ScheduleEditorSheetTest`**:
   - Horário de início igual ao término exibe `"O horário de término deve ser diferente do início."` e impede salvar.
   - Máscara igual a `0` exibe `"Selecione pelo menos um dia da semana."` e impede salvar.
   - Horário `22:00`–`07:00` exibe aviso inline `"Bloqueia durante a madrugada até a manhã do dia seguinte."`.
4. **Regressão de Persistência e Worker**: `NodistDatabaseTest` e `DailyResetWorkerTest` permanecem verdes.

---

## 5. Validação Visual via `@Preview` (Android Studio)

Confirmar renderização em tema escuro (`NodistTheme`) para:
- `OnboardingScreen`: tudo pendente e parcialmente concedido (incluindo dica de configurações restritas).
- `DashboardScreen`: populado (app liberado com barra azul, bloqueado por limite com barra vermelha, bloqueado por horário, app sem limite diário sem barra, app desinstalado com fallback), estado vazio e estado com `PermissionBanner`.
- `AppRulesScreen` e `ScheduleEditorSheet`: limite diário com aviso inline + intervalo normal (`08:00–18:00`) e noturno (`22:00–07:00` com badge `+1 dia`).
- `BlockingScreen`: motivo `DAILY_LIMIT` e motivo `SCHEDULE`.

---

## 6. Checklist de Validação em Dispositivo Android Físico

Instale o APK debug (`./gradlew installDebug`) e valide manualmente:

1. **Tema Escuro Fixo e Brilho Baixo**: alterar papel de parede / tema claro do aparelho e confirmar que o Nodist mantém fundo grafite `#121214` (`#0B0B0D` na tela de bloqueio) sem tinting dinâmico e com leitura confortável no escuro.
2. **Edge-to-Edge, Recortes e Teclado**: verificar barras de status/navegação escuras, botões de rodapé livres dos gestos inferiores (`Onboarding`, `BlockingScreen`, `ScheduleEditorSheet`) e busca da `AppSelectionScreen` acima do teclado.
3. **Escala de Fonte Ampliada**: aumentar a fonte nas Configurações de Acessibilidade do Android e percorrer as 5 telas garantindo que nenhum cartão corte texto.
4. **Onboarding -> Dashboard**: conceder as 3 permissões, tocar `"Continuar para o Nodist"` e pressionar Voltar no Dashboard -> app fecha (não retorna ao Onboarding).
5. **Permissão Revogada**: revogar Sobreposição ou Acessibilidade nas configurações do Android e voltar ao Nodist -> selo muda para `"Atenção"` e `PermissionBanner` aparece sem crash; tocar no banner leva ao Onboarding.
6. **App Sem Limite vs. Com Limite**: confirmar ausência de barra de porcentagem para app sem limite diário e exibição de `"N tentativas evitadas hoje"` após bloqueio.
7. **Regras e Rascunho**: alterar o limite diário sem tocar `"Salvar"` e acionar Voltar -> aparece `"Descartar alterações?"`; testar limite personalizado inválido (`0` ou `2000`) e intervalo `22:00–07:00`.
8. **Isolamento da `BlockingActivity`**:
   - Deixar o Dashboard em segundo plano, abrir um app bloqueado (ex.: Instagram/YouTube) e confirmar aparição imediata (< 300 ms).
   - Testar botão `"Voltar para o início"` e gesto Voltar do sistema -> ambos levam diretamente ao Home.
   - Abrir a visão de Apps Recentes -> `BlockingActivity` não aparece e o Dashboard não foi puxado para a frente.
   - Repetir 3 aberturas seguidas -> zero instâncias empilhadas e contador de tentativas incrementado corretamente.
9. **App Desinstalado**: monitorar um app de teste, desinstalá-lo e retornar ao Dashboard -> cartão aparece com ícone neutro e selo `"Desinstalado"` sem crash, permitindo desativar ou remover.
