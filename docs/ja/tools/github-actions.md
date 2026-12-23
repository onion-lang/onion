# 継続的インテグレーション（CI）

GitHub への push のたびに検査できます。Onion を入れるステップを一つ書き、あとは手元と同じコマンドを
並べます。

## プロジェクト用のワークフロー

次の内容を `.github/workflows/ci.yml` に保存します。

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

- `onion fmt --check` は、整形されていないファイルがあると失敗し、その名前を表示します。
- `onion check --format github` は、エラーと警告をプルリクエストの該当する行に表示します。
  `--deny-warnings` を付けると、警告でも失敗します。
- `onion test` は、テストが一つでも失敗すると失敗します。レポートは JUnit XML で、多くの CI ツールが
  表示できます。
- `onion.lock` をコミットしてください。手元と同じライブラリが使われ、SHA-256 で検査されます。

## `setup-onion`

このステップは JDK を入れ、リリースをダウンロードします。リリースの `checksums.txt` と照合してから、
`onion`、`onionc`、`onionjar`、`onion-lsp` を `PATH` に加えます。Linux、macOS、Windows で動きます。

| 入力 | 既定値 | 意味 |
|---|---|---|
| `version` | `latest` | Onion のリリース。新しいリリースでビルドが壊れないように、番号を書いてください |
| `java-version` | `21` | 入れる JDK（Temurin）。`''` なら、すでにある Java 17 以降を使います |
| `cache` | `true` | ダウンロードしたライブラリを次の実行まで残します |

- **出力:** `version` は、入れたバージョンです。
- **`@` の後ろ**は、このステップ自体のバージョンです。`v0.171.0` 以降のリリースにあります。それより古い
  Onion も入れられます。
- **Windows では**、既定のシェルのまま使います。`shell: bash` では `onion.bat` と書きます。

## 複数の OS と Java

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

## プロジェクトではなくスクリプトの場合

スクリプトにビルドは要りません。実行するか、コンパイルだけして型を検査します。

```yaml
      - run: onionc -d "$RUNNER_TEMP/out" scripts/report.on
      - run: onion scripts/report.on --dry-run
```

## ほかの CI サービス

Java 17 以降の入ったイメージと、インストーラを使います。GitLab CI の例です。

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

## 次のステップ

- [プロジェクトCLI](project-cli.md) - 各コマンドの働き
- [コンパイラ（onionc）](compiler.md) - `--warn error` などのオプション
