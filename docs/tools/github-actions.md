# Continuous Integration

Check every push on GitHub with one step that installs Onion, then the commands you use yourself.

## A workflow for a project

Save this as `.github/workflows/ci.yml`:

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

- `onion fmt --check` fails when a file is not formatted, and lists it.
- `onion check --format github` shows each error and warning on its line of the pull request. Add
  `--deny-warnings` to fail on a warning too.
- `onion test` fails when a test does. The report is JUnit XML, which most CI tools can show.
- Commit `onion.lock`. The build then uses the same libraries as yours, checked by SHA-256.

## `setup-onion`

The step installs a JDK, downloads the release, checks it against the release's `checksums.txt`,
and puts `onion`, `onionc`, `onionjar` and `onion-lsp` on the `PATH`. It runs on Linux, macOS and
Windows.

| Input | Default | Meaning |
|---|---|---|
| `version` | `latest` | The Onion release. Name one, so that a new release cannot break your build |
| `java-version` | `21` | The JDK to install (Temurin). `''` uses the Java 17 or later that is already there |
| `cache` | `true` | Keep downloaded libraries between runs |

- **Output:** `version` is the version it installed.
- **The part after `@`** is the version of the step itself. Releases have it from `v0.171.0` on. It can
  install older releases too.
- **On Windows,** keep the default shell. In `shell: bash`, write `onion.bat`.

## Several systems and Java versions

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

## A script instead of a project

A script needs no build. Run it, or only compile it to check its types:

```yaml
      - run: onionc -d "$RUNNER_TEMP/out" scripts/report.on
      - run: onion scripts/report.on --dry-run
```

## Other CI services

Use an image with Java 17 or later, and the installer. This is GitLab CI:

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

## Next Steps

- [Project CLI](project-cli.md) - What each command does
- [Compiler (onionc)](compiler.md) - Options such as `--warn error`
