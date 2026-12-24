<!-- en: e444bf45dc -->
# Непрерывная интеграция

Проверяйте каждый push на GitHub шагом, который устанавливает Onion, а затем теми же командами, которыми пользуетесь сами.

<!-- en: f2994efee7 -->
## Рабочий процесс для проекта

Сохраните это как `.github/workflows/ci.yml`:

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

- `onion fmt --check` завершается ошибкой, если файл не отформатирован, и показывает его.
- `onion check --format github` показывает каждую ошибку и предупреждение на нужной строке в pull request. Добавьте `--deny-warnings`, чтобы ошибкой считалось и предупреждение.
- `onion test` завершается ошибкой, если не прошёл тест. Отчёт имеет формат JUnit XML, который умеют показывать большинство инструментов CI.
- Храните `onion.lock` в репозитории. Тогда сборка использует те же библиотеки, что и вы, с проверкой по SHA-256.

<!-- en: 5125b1ee4c -->
## `setup-onion`

Шаг устанавливает JDK, загружает выпуск, проверяет его по `checksums.txt` и добавляет `onion`, `onionc`, `onionjar` и `onion-lsp` в `PATH`. Он работает в Linux, macOS и Windows.

| Вход | По умолчанию | Значение |
|---|---|---|
| `version` | `latest` | Версия Onion. Укажите её, чтобы новый выпуск не сломал вашу сборку |
| `java-version` | `21` | Какой JDK установить (Temurin). `''` берёт уже имеющуюся Java 17 или новее |
| `cache` | `true` | Сохраняет загруженные библиотеки между запусками |

- **Выход:** `version` — установленная версия.
- **То, что стоит после `@`,** — версия самого шага. Он входит в выпуски начиная с `v0.171.0`. Устанавливать он умеет и более старые выпуски.
- **В Windows** оставьте оболочку по умолчанию. При `shell: bash` пишите `onion.bat`.

<!-- en: 046b303853 -->
## Несколько систем и версий Java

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
## Скрипт вместо проекта

Скрипту не нужна сборка. Запустите его или только скомпилируйте, чтобы проверить типы:

```yaml
      - run: onionc -d "$RUNNER_TEMP/out" scripts/report.on
      - run: onion scripts/report.on --dry-run
```

<!-- en: f33dc0a719 -->
## Другие сервисы CI

Возьмите образ с Java 17 или новее и установщик. Вот пример для GitLab CI:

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
## Что дальше

- [CLI для проектов](project-cli.md) - Что делает каждая команда
- [Компилятор (onionc)](compiler.md) - Параметры вроде `--warn error`
