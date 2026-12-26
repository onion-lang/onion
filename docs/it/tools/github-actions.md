<!-- en: e444bf45dc -->
# Integrazione continua

Controlla ogni push su GitHub con un passo che installa Onion, seguito dai comandi che usi tu stesso.

<!-- en: f2994efee7 -->
## Un workflow per un progetto

Salvalo come `.github/workflows/ci.yml`:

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

- `onion fmt --check` fallisce quando un file non è formattato, e lo elenca.
- `onion check --format github` mostra ogni errore e avviso sulla riga corrispondente della pull request. Aggiungi `--deny-warnings` per fallire anche in caso di avviso.
- `onion test` fallisce quando fallisce un test. Il rapporto è in JUnit XML, che la maggior parte degli strumenti di CI sa mostrare.
- Fai il commit di `onion.lock`. La build usa allora le tue stesse librerie, verificate con SHA-256.

<!-- en: 5125b1ee4c -->
## `setup-onion`

Il passo installa un JDK, scarica la release, la verifica con il file `checksums.txt` della release e mette `onion`, `onionc`, `onionjar` e `onion-lsp` nel `PATH`. Funziona su Linux, macOS e Windows.

| Input | Valore predefinito | Significato |
|---|---|---|
| `version` | `latest` | La release di Onion. Indicane una, così una nuova release non può rompere la tua build |
| `java-version` | `21` | Il JDK da installare (Temurin). `''` usa il Java 17 o successivo già presente |
| `cache` | `true` | Conservare tra un'esecuzione e l'altra le librerie scaricate |

- **Output:** `version` è la versione installata.
- **La parte dopo `@`** è la versione del passo stesso. Le release lo contengono da `v0.171.0` in poi. Può installare anche release precedenti.
- **Su Windows,** mantieni la shell predefinita. In `shell: bash`, scrivi `onion.bat`.

<!-- en: 046b303853 -->
## Più sistemi e versioni di Java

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
## Uno script invece di un progetto

Uno script non richiede una build. Eseguilo, oppure compilalo soltanto per controllarne i tipi:

```yaml
      - run: onionc -d "$RUNNER_TEMP/out" scripts/report.on
      - run: onion scripts/report.on --dry-run
```

<!-- en: f33dc0a719 -->
## Altri servizi di CI

Usa un'immagine con Java 17 o successivo, e l'installer. Questo è GitLab CI:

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
## Prossimi passi

- [CLI di progetto](project-cli.md) - Che cosa fa ogni comando
- [Compilatore (onionc)](compiler.md) - Opzioni come `--warn error`
