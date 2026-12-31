# Quickstart & Validation Guide: Alinhamento Arquitetural (`SPEC 02`)

**Feature**: `002-core-blocking-architecture` | **Date**: 2026-12-31 | **Package**: `com.nodist`

---

## 1. Verificação Automatizada na JVM e Build Limpo

Na raiz do repositório (`/Users/diegoc/AndroidStudioProjects/nodist`):

```bash
# 1. Rodar todos os testes unitários JVM (RuleEvaluatorTest, BlockDebounceTrackerTest, RuleValidatorTest, WeekdayMaskTest)
./gradlew testDebugUnitTest

# 2. Compilar APK de debug e testes instrumentados (zero erros, zero warnings)
./gradlew assembleDebug compileDebugAndroidTestKotlin
```

### Auditoria Arquitetural & Constitucional
```bash
# Verificar ausência de resíduos do pacote antigo com.example.nodist
find app/src -path '*example*'

# Verificar ausência da permissão INTERNET no manifesto
grep -n 'INTERNET' app/src/main/AndroidManifest.xml || echo "OK: Sem INTERNET"

# Verificar pureza da camada domain/ (zero imports android.*)
grep -rn '^import android\.' app/src/main/java/com/nodist/domain/ || echo "OK: Domain 100% puro"

# Verificar ausência de loops de polling
grep -rnE 'while\s*\(\s*true\s*\)|scheduleAtFixedRate|fixedRateTimer' app/src/main/java/ || echo "OK: Zero polling"

# Verificar canRetrieveWindowContent="false"
grep -n 'canRetrieveWindowContent="false"' app/src/main/res/xml/accessibility_service_config.xml
```

---

## 2. Validação no Dispositivo Físico (Galaxy S23)

Como `applicationId` muda de `com.example.nodist` para `com.nodist`, remova o build antigo antes de instalar o novo:

```bash
# Opcional: remover build antigo com.example.nodist para evitar 2 ícones no launcher
/Users/diegoc/Library/Android/sdk/platform-tools/adb uninstall com.example.nodist || true

# Rodar testes instrumentados (NodistDatabaseTest + DailyResetWorkerTest)
./gradlew connectedDebugAndroidTest

# Instalar novo pacote com.nodist
./gradlew installDebug
```

### Cenários de Confirmação (`SC-001`–`SC-006`)
1. **Permissões (`PermissionChecker`):** Conceder Acessibilidade, Acesso ao Uso e Sobreposição para o novo pacote `com.nodist` e confirmar atualização automática no retorno ao app.
2. **Interceptação `< 300 ms` e `BlockingActivity`:** Abrir Instagram/TikTok bloqueado, validar exibição imediata fora dos apps recentes, botão **"Voltar para o início"** e gesto Voltar levando à Home, e registro único (debounce 5 s) na tabela `block_events`.
3. **Revogação e Resiliência:** Desativar Acessibilidade nas Configurações → abrir Nodist → confirmar alerta imediato no Dashboard; reativar, reiniciar o aparelho e confirmar bloqueio ativo sem reabrir o Nodist.
