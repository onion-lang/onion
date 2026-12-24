<!-- en: e444bf45dc -->
# Integración continua

Comprueba cada push en GitHub con un paso que instala Onion y, después, los comandos que tú mismo usas.

<!-- en: f2994efee7 -->
## Un flujo de trabajo para un proyecto

Guarda esto como `.github/workflows/ci.yml`:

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

- `onion fmt --check` falla cuando un archivo no tiene el formato correcto, y lo muestra.
- `onion check --format github` muestra cada error y advertencia en su línea del pull request. Añade `--deny-warnings` para fallar también con una advertencia.
- `onion test` falla cuando falla una prueba. El informe es JUnit XML, que la mayoría de las herramientas de CI saben mostrar.
- Sube `onion.lock` al repositorio. Así la compilación usa las mismas bibliotecas que tú, comprobadas con SHA-256.

<!-- en: 5125b1ee4c -->
## `setup-onion`

El paso instala un JDK, descarga la versión, la comprueba con su `checksums.txt` y pone `onion`, `onionc`, `onionjar` y `onion-lsp` en el `PATH`. Funciona en Linux, macOS y Windows.

| Entrada | Por defecto | Significado |
|---|---|---|
| `version` | `latest` | La versión de Onion. Indica una, para que una versión nueva no rompa tu compilación |
| `java-version` | `21` | El JDK que se instala (Temurin). `''` usa el Java 17 o posterior que ya esté presente |
| `cache` | `true` | Conserva las bibliotecas descargadas entre ejecuciones |

- **Salida:** `version` es la versión que se instaló.
- **Lo que va después de `@`** es la versión del propio paso. Las versiones lo incluyen desde la `v0.171.0`. También puede instalar versiones anteriores.
- **En Windows,** deja el shell por defecto. Con `shell: bash`, escribe `onion.bat`.

<!-- en: 046b303853 -->
## Varios sistemas y versiones de Java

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
## Un script en lugar de un proyecto

Un script no necesita construcción. Ejecútalo, o solo compílalo para comprobar sus tipos:

```yaml
      - run: onionc -d "$RUNNER_TEMP/out" scripts/report.on
      - run: onion scripts/report.on --dry-run
```

<!-- en: f33dc0a719 -->
## Otros servicios de CI

Usa una imagen con Java 17 o posterior, y el instalador. Esto es GitLab CI:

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
## Próximos pasos

- [CLI de proyectos](project-cli.md) - Qué hace cada comando
- [Compilador (onionc)](compiler.md) - Opciones como `--warn error`
