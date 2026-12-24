<!-- en: e444bf45dc -->
# 持续集成

在 GitHub 上检查每次推送：用一个步骤安装 Onion，然后运行你平时使用的命令。

<!-- en: f2994efee7 -->
## 项目的工作流

保存为 `.github/workflows/ci.yml`：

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

- `onion fmt --check` 在有文件未格式化时失败，并列出该文件。
- `onion check --format github` 在拉取请求的相应行上显示每个错误和警告。加上 `--deny-warnings` 后，有警告时也会失败。
- 有测试失败时 `onion test` 就会失败。报告是 JUnit XML，大多数 CI 工具都能显示。
- 请提交 `onion.lock`。这样构建就会使用与你相同的库，并用 SHA-256 核对。

<!-- en: 5125b1ee4c -->
## `setup-onion`

这个步骤安装 JDK，下载发行版并用其中的 `checksums.txt` 核对，再把 `onion`、`onionc`、`onionjar` 和 `onion-lsp` 加入 `PATH`。它可以在 Linux、macOS 和 Windows 上运行。

| 输入 | 默认值 | 含义 |
|---|---|---|
| `version` | `latest` | Onion 的版本。请指定一个版本，这样新版本就不会让你的构建失败 |
| `java-version` | `21` | 要安装的 JDK（Temurin）。`''` 表示使用已有的 Java 17 或更高版本 |
| `cache` | `true` | 在多次运行之间保留下载的库 |

- **输出：**`version` 是实际安装的版本。
- **`@` 后面的部分**是这个步骤本身的版本。从 `v0.171.0` 起的发行版带有它。它也能安装更早的版本。
- **在 Windows 上**请保留默认 shell。如果用 `shell: bash`，请写 `onion.bat`。

<!-- en: 046b303853 -->
## 多个系统和 Java 版本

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
## 用脚本代替项目

脚本不需要构建。可以直接运行，也可以只编译来检查类型：

```yaml
      - run: onionc -d "$RUNNER_TEMP/out" scripts/report.on
      - run: onion scripts/report.on --dry-run
```

<!-- en: f33dc0a719 -->
## 其他 CI 服务

使用带有 Java 17 或更高版本的镜像，再加上安装程序。下面是 GitLab CI：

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

- [项目命令行](project-cli.md) - 每个命令的作用
- [编译器（onionc）](compiler.md) - `--warn error` 等选项
