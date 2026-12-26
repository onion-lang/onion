<!-- en: e444bf45dc -->
# 持續整合

以一個安裝 Onion 的步驟，加上您自己使用的命令，在 GitHub 上檢查每次推送。

<!-- en: f2994efee7 -->
## 專案的 workflow

儲存為 `.github/workflows/ci.yml`：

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

- `onion fmt --check` 在檔案未格式化時失敗，並列出該檔案。
- `onion check --format github` 會在 pull request 的對應行顯示每個錯誤與警告。加上 `--deny-warnings` 則有警告時也會失敗。
- `onion test` 在有測試失敗時失敗。報告是 JUnit XML，大多數 CI 工具都能顯示。
- 請提交 `onion.lock`。建置就會使用與您相同的函式庫，並以 SHA-256 檢查。

<!-- en: 5125b1ee4c -->
## `setup-onion`

這個步驟會安裝 JDK、下載發行版、以該發行版的 `checksums.txt` 檢查，並將 `onion`、`onionc`、`onionjar` 與 `onion-lsp` 放入 `PATH`。它可在 Linux、macOS 與 Windows 上執行。

| 輸入 | 預設值 | 意義 |
|---|---|---|
| `version` | `latest` | Onion 的發行版。請指明一個，讓新的發行版不會弄壞您的建置 |
| `java-version` | `21` | 要安裝的 JDK（Temurin）。`''` 會使用已經存在的 Java 17 或更新版本 |
| `cache` | `true` | 在各次執行之間保留下載的函式庫 |

- **輸出：**`version` 是所安裝的版本。
- **`@` 之後的部分**是步驟本身的版本。從 `v0.171.0` 起的發行版都有它。它也能安裝較舊的發行版。
- **在 Windows 上**，請保留預設的 shell。在 `shell: bash` 中請寫 `onion.bat`。

<!-- en: 046b303853 -->
## 多個系統與 Java 版本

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
## 腳本而非專案

腳本不需要建置。執行它，或只編譯它以檢查型別：

```yaml
      - run: onionc -d "$RUNNER_TEMP/out" scripts/report.on
      - run: onion scripts/report.on --dry-run
```

<!-- en: f33dc0a719 -->
## 其他 CI 服務

使用具有 Java 17 或更新版本的映像，以及安裝程式。這是 GitLab CI：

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
## 下一步

- [專案 CLI](project-cli.md) - 每個命令的作用
- [編譯器（onionc）](compiler.md) - `--warn error` 等選項
