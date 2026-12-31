# Quickstart & Validation Guide: Nodist MVP

**Feature**: `001-nodist-mvp` | **Date**: 2026-12-31 | **Spec**: [spec.md](spec.md)

Guia prático de validação ponta a ponta para verificar regras de domínio (JVM), persistência
local (Room) e bloqueio real em dispositivo Android físico (conforme Constituição do Projeto).

---

## 1. Pré-requisitos

- Android Studio / Gradle Wrapper (`./gradlew`) com JDK 11+.
- Dispositivo Android físico (Android 7.0+ / API 24+, recomendado Android 12–15) conectado via
  Depuração USB ou Depuração Wi-Fi (`adb devices` listando o aparelho como `device`).
- Pelo menos 1 aplicativo real instalado para teste de bloqueio (ex.: Instagram, TikTok ou YouTube).
- **Portão Design-First:** Para validação da interface final (telas Compose), confirmar que o
  protótipo visual foi aprovado no **Google Stitch** antes da implementação da camada `ui/`.

---

## 2. Verificação de Build e Testes Unitários (JVM — Obrigatório antes da UI)

Execute na raiz do repositório (`/Users/diegoc/AndroidStudioProjects/nodist`):

```bash
# 1. Executar todos os testes unitários JVM (RuleEvaluator, WeekdayMask, RuleValidator, Debouncer)
./gradlew testDebugUnitTest

# 2. Compilar APK de debug e verificar integridade do projeto
./gradlew assembleDebug
```

**Resultados esperados:**
- `RuleEvaluatorTest` passa 100% cobrindo:
  - Limite diário não atingido vs. atingido (`usage >= limit`).
  - Intervalo diurno dentro/fora do horário e em dias marcados/desmarcados.
  - Intervalo noturno cruzando meia-noite (ex.: `22:00–07:00`, validando `23:15` no dia marcado, `06:30` no dia seguinte e `07:00` liberado, incluindo virada Sábado -> Domingo).
  - Combinação `OU` com prioridade de `DAILY_LIMIT` quando limite diário e horário são violados juntos.
- `BlockAttemptDebouncerTest` passa validando supressão de duplicatas dentro da janela de 5 segundos.
- Auditoria de privacidade e arquitetura:
  - `AndroidManifest.xml` **NÃO** declara `android.permission.INTERNET`.
  - Nenhum loop de *polling* (`while (true)` + `delay` / `Timer` / `scheduleAtFixedRate`) no código-fonte.

---

## 3. Instalação e Validação no Dispositivo Android Físico

```bash
# Confirmar dispositivo conectado
adb devices

# Instalar build de debug
./gradlew installDebug
```

### Cenário A — Onboarding e Permissões (`RF-01`, `SC-002`)
1. Abrir o **Nodist** pela primeira vez no aparelho.
2. Confirmar que o onboarding exibe as 3 permissões obrigatórias (`Acessibilidade`, `Acesso ao Uso`, `Sobreposição`) como `Pendente`.
3. Tocar em cada atalho, conceder a permissão nas configurações do Android e retornar ao Nodist.
4. Confirmar que o status atualiza automaticamente para `Concedida` sem reiniciar o app e libera o Dashboard ao concluir as 3.

### Cenário B — Seleção de Apps e Limite Diário (`RF-02`, `RF-03`)
1. Abrir a tela de seleção de aplicativos e confirmar ícones/nomes reais e ausência do próprio Nodist.
2. Buscar por `"insta"` ou `"tik"` (case-insensitive) e ativar o monitoramento.
3. Configurar um limite diário inferior ou igual ao uso atual do app (ou usar `1 min` após 1 minuto de uso).

### Cenário C — Interceptação Imediata e Tela de Bloqueio (`RF-05`, `SC-001`, `SC-004`)
1. Ir à tela inicial do celular e abrir o aplicativo bloqueado (ex.: Instagram/TikTok).
2. Confirmar que a `BlockActivity` do Nodist aparece imediatamente (< 300 ms), exibindo nome do app, motivo objetivo do bloqueio e botão **"Voltar para o início"**.
3. Testar o botão **"Voltar para o início"** e, em outra tentativa, o gesto/botão físico **Voltar** do Android — ambos devem levar à tela inicial do aparelho (nunca ao app bloqueado).
4. Reabrir o Nodist e confirmar que **Tentativas Evitadas Hoje** incrementou exatamente `+1` por tentativa distinta (sem duplicar por eventos consecutivos na mesma abertura).

### Cenário D — Intervalo de Horário Normal e Noturno (`RF-04`, `SC-003`)
1. Remover o limite diário do app de teste e criar um intervalo cobrindo o horário atual (e o dia da semana atual).
2. Tentar abrir o app -> confirmar bloqueio com motivo de horário (*"Bloqueado até HH:MM"*).
3. Desmarcar o dia atual (ou desativar o intervalo) -> confirmar que o app abre normalmente.
4. Confirmar no Dashboard que o app sem limite diário mostra o tempo usado hoje sem barra de progresso quebrada (`RF-06`).

### Cenário E — Resiliência e Casos de Borda (`SC-007`)
1. **Bloqueio/Desbloqueio de tela:** Travar a tela, desbloquear e tentar abrir o app bloqueado -> bloqueio continua ativo.
2. **Reinicialização:** Reiniciar o aparelho, não abrir o Nodist e tentar abrir o app bloqueado -> serviço de acessibilidade volta ativo e bloqueia normalmente.
3. **Revogação de permissão:** Desativar o serviço de acessibilidade nas configurações do Android e abrir o Nodist -> app não trava e exibe alerta discreto de proteção incompleta no Dashboard com atalho de reativação.
4. **App desinstalado:** Monitorar um app secundário e desinstalá-lo -> abrir o Dashboard e confirmar ausência de travamento.

### Cenário F — Consolidação Diária sem Duplicidade (`RF-07`, `SC-005`)
1. Executar teste instrumentado do `DailyResetWorker` (via `TestListenableWorkerBuilder`) rodando duas vezes consecutivas para a mesma data:
   ```bash
   ./gradlew connectedDebugAndroidTest
   ```
2. Confirmar que exatamente 1 registro por `(date_iso, package_name)` existe em `daily_usage_summaries` com `total_usage_minutes` e `blocked_attempts_count` corretos.
