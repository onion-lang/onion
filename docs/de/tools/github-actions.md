<!-- en: e444bf45dc -->
# Continuous Integration

Prüfen Sie jeden Push auf GitHub mit einem Schritt, der Onion installiert, und danach mit den Befehlen, die Sie selbst verwenden.

<!-- en: f2994efee7 -->
## Ein Workflow für ein Projekt

Speichern Sie dies als `.github/workflows/ci.yml`:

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

- `onion fmt --check` schlägt fehl, wenn eine Datei nicht formatiert ist, und zeigt sie an.
- `onion check --format github` zeigt jeden Fehler und jede Warnung an der betreffenden Zeile des Pull Requests. Mit `--deny-warnings` schlägt der Schritt auch bei einer Warnung fehl.
- `onion test` schlägt fehl, wenn ein Test fehlschlägt. Der Bericht ist JUnit-XML, das die meisten CI-Werkzeuge anzeigen können.
- Nehmen Sie `onion.lock` in die Versionsverwaltung auf. Dann verwendet der Build dieselben Bibliotheken wie Sie, geprüft per SHA-256.

<!-- en: 5125b1ee4c -->
## `setup-onion`

Der Schritt installiert ein JDK, lädt die Version herunter, prüft sie gegen ihre `checksums.txt` und nimmt `onion`, `onionc`, `onionjar` und `onion-lsp` in den `PATH` auf. Er läuft unter Linux, macOS und Windows.

| Eingabe | Standard | Bedeutung |
|---|---|---|
| `version` | `latest` | Die Onion-Version. Geben Sie eine an, damit eine neue Version Ihren Build nicht bricht |
| `java-version` | `21` | Das zu installierende JDK (Temurin). `''` nimmt das vorhandene Java 17 oder neuer |
| `cache` | `true` | Behält heruntergeladene Bibliotheken zwischen den Läufen |

- **Ausgabe:** `version` ist die installierte Version.
- **Was nach `@` steht,** ist die Version des Schritts selbst. Die Versionen enthalten ihn ab `v0.171.0`. Er kann auch ältere Versionen installieren.
- **Unter Windows** behalten Sie die Standard-Shell bei. Mit `shell: bash` schreiben Sie `onion.bat`.

<!-- en: 046b303853 -->
## Mehrere Systeme und Java-Versionen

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
## Ein Skript statt eines Projekts

Ein Skript braucht keinen Build. Führen Sie es aus, oder übersetzen Sie es nur, um seine Typen zu prüfen:

```yaml
      - run: onionc -d "$RUNNER_TEMP/out" scripts/report.on
      - run: onion scripts/report.on --dry-run
```

<!-- en: f33dc0a719 -->
## Andere CI-Dienste

Verwenden Sie ein Image mit Java 17 oder neuer und das Installationsskript. So sieht es bei GitLab CI aus:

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
## Nächste Schritte

- [Projekt-CLI](project-cli.md) - Was die einzelnen Befehle tun
- [Compiler (onionc)](compiler.md) - Optionen wie `--warn error`
