<!-- en: e444bf45dc -->
# Intégration continue

Vérifiez chaque push sur GitHub avec une étape qui installe Onion, puis les commandes que vous utilisez vous-même.

<!-- en: f2994efee7 -->
## Un workflow pour un projet

Enregistrez ceci sous `.github/workflows/ci.yml` :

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

- `onion fmt --check` échoue quand un fichier n'est pas formaté, et l'affiche.
- `onion check --format github` affiche chaque erreur et avertissement sur sa ligne dans la pull request. Ajoutez `--deny-warnings` pour échouer aussi sur un avertissement.
- `onion test` échoue quand un test échoue. Le rapport est au format JUnit XML, que la plupart des outils de CI savent afficher.
- Versionnez `onion.lock`. La compilation utilise alors les mêmes bibliothèques que vous, vérifiées par SHA-256.

<!-- en: 5125b1ee4c -->
## `setup-onion`

L'étape installe un JDK, télécharge la version, la vérifie avec son `checksums.txt` et place `onion`, `onionc`, `onionjar` et `onion-lsp` dans le `PATH`. Elle fonctionne sous Linux, macOS et Windows.

| Entrée | Par défaut | Signification |
|---|---|---|
| `version` | `latest` | La version d'Onion. Indiquez-en une, pour qu'une nouvelle version ne casse pas votre build |
| `java-version` | `21` | Le JDK à installer (Temurin). `''` utilise le Java 17 ou plus récent déjà présent |
| `cache` | `true` | Conserve les bibliothèques téléchargées d'une exécution à l'autre |

- **Sortie :** `version` est la version installée.
- **Ce qui suit `@`** est la version de l'étape elle-même. Les versions la contiennent à partir de `v0.171.0`. Elle peut aussi installer des versions plus anciennes.
- **Sous Windows,** gardez le shell par défaut. Avec `shell: bash`, écrivez `onion.bat`.

<!-- en: 046b303853 -->
## Plusieurs systèmes et versions de Java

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
## Un script au lieu d'un projet

Un script n'a pas besoin de build. Exécutez-le, ou compilez-le seulement pour vérifier ses types :

```yaml
      - run: onionc -d "$RUNNER_TEMP/out" scripts/report.on
      - run: onion scripts/report.on --dry-run
```

<!-- en: f33dc0a719 -->
## Autres services de CI

Utilisez une image avec Java 17 ou plus récent, et l'installateur. Voici GitLab CI :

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
## Étapes suivantes

- [CLI de projet](project-cli.md) - Ce que fait chaque commande
- [Compilateur (onionc)](compiler.md) - Des options comme `--warn error`
