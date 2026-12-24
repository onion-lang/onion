<!-- en: e444bf45dc -->
# 지속적 통합

한 단계로 Onion을 설치하고 평소에 쓰는 명령을 실행해, GitHub의 모든 푸시를 검사하세요.

<!-- en: f2994efee7 -->
## 프로젝트용 워크플로

`.github/workflows/ci.yml`로 저장합니다.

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

- `onion fmt --check`는 서식이 맞지 않는 파일이 있으면 실패하고 그 파일을 나열합니다.
- `onion check --format github`는 오류와 경고를 풀 리퀘스트의 해당 줄에 보여 줍니다. `--deny-warnings`를 붙이면 경고에도 실패합니다.
- `onion test`는 테스트가 실패하면 실패합니다. 보고서는 대부분의 CI 도구가 보여 줄 수 있는 JUnit XML입니다.
- `onion.lock`을 커밋하세요. 그러면 빌드가 여러분과 같은 라이브러리를 쓰고 SHA-256으로 확인합니다.

<!-- en: 5125b1ee4c -->
## `setup-onion`

이 단계는 JDK를 설치하고, 릴리스를 내려받아 릴리스의 `checksums.txt`와 대조한 뒤, `onion`, `onionc`, `onionjar`, `onion-lsp`를 `PATH`에 넣습니다. Linux, macOS, Windows에서 동작합니다.

| 입력 | 기본값 | 의미 |
|---|---|---|
| `version` | `latest` | Onion 릴리스. 새 릴리스 때문에 빌드가 깨지지 않도록 하나를 지정하세요 |
| `java-version` | `21` | 설치할 JDK(Temurin). `''`이면 이미 있는 Java 17 이상을 씁니다 |
| `cache` | `true` | 내려받은 라이브러리를 실행 사이에 보관합니다 |

- **출력:** `version`은 설치된 버전입니다.
- **`@` 뒤의 부분**은 이 단계 자체의 버전입니다. `v0.171.0` 릴리스부터 들어 있습니다. 더 오래된 릴리스도 설치할 수 있습니다.
- **Windows에서는** 기본 셸을 그대로 두세요. `shell: bash`에서는 `onion.bat`이라고 쓰세요.

<!-- en: 046b303853 -->
## 여러 시스템과 Java 버전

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
## 프로젝트 대신 스크립트

스크립트에는 빌드가 필요 없습니다. 실행하거나, 컴파일만 해서 타입을 검사하세요.

```yaml
      - run: onionc -d "$RUNNER_TEMP/out" scripts/report.on
      - run: onion scripts/report.on --dry-run
```

<!-- en: f33dc0a719 -->
## 다른 CI 서비스

Java 17 이상이 있는 이미지와 설치 프로그램을 쓰세요. 다음은 GitLab CI입니다.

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
## 다음 단계

- [프로젝트 CLI](project-cli.md) - 각 명령이 하는 일
- [컴파일러(onionc)](compiler.md) - `--warn error` 같은 옵션
