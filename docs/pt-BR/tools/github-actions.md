<!-- en: e444bf45dc -->
# Integração contínua

Verifique cada push no GitHub com um passo que instala o Onion e, depois, os comandos que você mesmo usa.

<!-- en: f2994efee7 -->
## Um fluxo de trabalho para um projeto

Salve isto como `.github/workflows/ci.yml`:

```yaml
name: ci
on:
  pull_request:
  push:
    branches: [main]

permissions:
  contents: read

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v7
      - uses: onion-lang/onion/setup-onion@v0.171.0
        with:
          version: 0.171.0
      - run: onion fmt --check
      - run: onion check --format github
      - run: onion test --report-xml target/test-reports/junit.xml
      - run: onion package
      - uses: actions/upload-artifact@v7
        if: always()
        with:
          name: build
          path: |
            target/test-reports/
            target/*.jar
```

- `onion fmt --check` falha quando um arquivo não está formatado, e o mostra.
- `onion check --format github` mostra cada erro e aviso na linha correspondente do pull request. Acrescente `--deny-warnings` para falhar também com um aviso.
- `onion test` falha quando um teste falha. O relatório é JUnit XML, que a maioria das ferramentas de CI sabe exibir.
- Faça commit de `onion.lock`. Assim a compilação usa as mesmas bibliotecas que você, verificadas por SHA-256.

<!-- en: 5125b1ee4c -->
## `setup-onion`

O passo instala um JDK, baixa a versão, confere-a com o `checksums.txt` dela e põe `onion`, `onionc`, `onionjar` e `onion-lsp` no `PATH`. Funciona no Linux, no macOS e no Windows.

| Entrada | Padrão | Significado |
|---|---|---|
| `version` | `latest` | A versão do Onion. Indique uma, para que uma versão nova não quebre sua compilação |
| `java-version` | `21` | O JDK a instalar (Temurin). `''` usa o Java 17 ou posterior que já estiver presente |
| `cache` | `true` | Guarda as bibliotecas baixadas entre as execuções |

- **Saída:** `version` é a versão que foi instalada.
- **O que vem depois de `@`** é a versão do próprio passo. As versões o trazem a partir da `v0.171.0`. Ele também instala versões anteriores.
- **No Windows,** mantenha o shell padrão. Com `shell: bash`, escreva `onion.bat`.

<!-- en: 046b303853 -->
## Vários sistemas e versões do Java

```yaml
jobs:
  test:
    strategy:
      matrix:
        os: [ubuntu-latest, macos-latest, windows-latest]
        java: ['17', '25']
    runs-on: ${{ matrix.os }}
    steps:
      - uses: actions/checkout@v7
      - uses: onion-lang/onion/setup-onion@v0.171.0
        with:
          version: 0.171.0
          java-version: ${{ matrix.java }}
      - run: onion test
```

<!-- en: c641f3ec2f -->
## Um script em vez de um projeto

Um script não precisa de build. Execute-o, ou apenas compile-o para verificar os tipos:

```yaml
      - run: onionc -d "$RUNNER_TEMP/out" scripts/report.on
      - run: onion scripts/report.on --dry-run
```

<!-- en: f33dc0a719 -->
## Outros serviços de CI

Use uma imagem com Java 17 ou posterior, e o instalador. Este é o GitLab CI:

```yaml
test:
  image: eclipse-temurin:21
  script:
    - curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --version=v0.171.0
    - export PATH="$HOME/.local/bin:$PATH"
    - onion test --coverage --report-xml target/junit.xml
  coverage: '/Line coverage: ([0-9.]+)%/'
  artifacts:
    when: always
    reports:
      junit: target/junit.xml
      coverage_report:
        coverage_format: cobertura
        path: target/coverage/cobertura.xml
```

<!-- en: 5b796c2ed5 -->
## Próximos passos

- [CLI de projetos](project-cli.md) - O que cada comando faz
- [Compilador (onionc)](compiler.md) - Opções como `--warn error`
