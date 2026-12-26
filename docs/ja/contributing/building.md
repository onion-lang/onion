# ソースからビルド

必要なのは Git と JDK 17 以降だけです。ほかにインストールするものはありません。

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
./build.on build
target/standalone/dist/bin/onion run/Hello.on
```

ビルドは Onion で書いたスクリプト `build.on` です。リポジトリに入っているシードコンパイラ
（最初の段階で使うビルド済みのコンパイラ）`bootstrap/seed/onion-seed.jar` が実行します。

Windows では Java から起動します。

```powershell
java -jar bootstrap/seed/onion-seed.jar build.on build
target\standalone\dist\bin\onion.bat run\Hello.on
```

## タスク

チェックアウトのルートで `./build.on <タスク>` を実行します。

| タスク | 内容 | `target/standalone/` への出力 |
|---|---|---|
| `build` | コンパイラ、ライブラリ、ツールをビルドします | `dist/onion.jar`、`dist/lib/`、`dist/bin/` |
| `test` | `test-onion`、`test-llm`、`test-scripts` を実行します | `onion-tests.xml`、`llm-tests.xml` |
| `test-onion` | コンパイラ、ライブラリ、ツールをテストします | `onion-tests.xml` |
| `test-bootstrap` | コンパイラが自分自身をバイト単位で再現することだけを確認します。`test-onion` にも含まれます | |
| `test-llm` | [LLM バッテリー](../batteries/llm.md)をビルドしてテストします | `onion-llm.jar`、`llm-tests.xml` |
| `test-scripts` | リポジトリのスクリプトをテストし、このサイトをビルドします | |
| `assembly` | コンパイラと依存ライブラリを1つの JAR にまとめます | `onion-assembly.jar` |
| `dist` | 配布物をまとめます | `onion-dist.zip` |
| `maven` | リリースで Maven Central に公開するファイルを並べます | `maven/` |
| `release` | `test`、`assembly`、`dist` をまとめて実行します | `maven/` 以外の上記すべて |
| `update-seed` | シードを、いまビルドしたコンパイラに置き換えます | `bootstrap/seed/onion-seed.jar` |

ビルドは約15秒で終わります。全テストは4コアで約8分かかります。

| オプション | 意味 |
|---|---|
| `--language en`、`--language ja` | テストを実行するロケールです。省略するとマシンの設定に従います |
| `--offline` | 足りない依存ライブラリをダウンロードせず、エラーにします |
| `--with-maven` | `test` に付けると、`maven` の内容も実行します |
| `--version X.Y.Z` | `maven` が書き込むバージョンです。省略すると `0.0.0-local` です |

最初のビルドで、依存ライブラリを Maven Central からダウンロードします。
それぞれの内容は `project/dependencies.lock` のチェックサムで固定しています。

ビルドは毎回ソースから始まるので、クリーンは不要です。`target` を削除すると、
ダウンロードした依存ライブラリも含めて出力がすべて消えます。

## ビルドの仕組み {#how-the-build-works}

1. シードが `src/main/onion` をコンパイルします。
2. シードがこれらのクラスを参照して `src/main/onion-late` をコンパイルします。
3. 新しいコンパイラが両方のツリーをもう一度コンパイルします。ビルド結果に入るのは、このクラスだけです。

どちらの Onion ツリーでも、シードが理解できる構文だけを使えます。順序の理由は
[`src/main/onion/README.md`](https://github.com/onion-lang/onion/blob/main/src/main/onion/README.md)
で説明しています。

## ビルド結果を使う

`target/standalone/dist` はそのまま使えるインストール一式です。

```bash
export PATH="$PWD/target/standalone/dist/bin:$PATH"
onion run/Hello.on           # スクリプトを実行
onionc -d /tmp run/Hello.on  # クラスファイルにコンパイル
onion repl                   # REPL を起動
```

`onion-assembly.jar` は単体で動きます。`java -jar` ではコンパイラ `onionc` が起動します。
スクリプトを実行するときはエントリーポイントを指定します。

```bash
./build.on assembly
java -jar target/standalone/onion-assembly.jar -d /tmp run/Hello.on
java -cp target/standalone/onion-assembly.jar onion.tools.OnionCli run/Hello.on
```

## テストスイートを1つだけ実行する {#one-suite}

先にビルドします。次に共通のテストヘルパーを一度だけコンパイルすると、どのテストファイルも
スクリプトとして実行できます。

```bash
./build.on build
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/HelloWorld_test.on
```

- `src/test/onion` で実行します。テストはここを基準にリポジトリを探します。
- コンパイラを変更したら、ルートで `./build.on build` をもう一度実行します。
- 日本語ロケールで実行するには `ONION_JAVA_OPTS=-Duser.language=ja` を設定します。
- `Db_test.on` には H2 データベースのドライバも必要です。`./build.on test-onion` が
  `target/standalone/dependencies` にダウンロードする `h2-*.jar` を `CLASSPATH` に設定します。

## ベンチマーク

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner
```

結果は `target/readiness/benchmark-v3.json` に書き出します。ベンチマークが動くことだけを
手早く確かめるには、最小の設定で実行します。

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner --warmups 0 --iterations 1
```

計測する内容は次のとおりです。

- ウォームアップ済みの JVM での `run/Hello.on`、`run/TodoManager.on`、`run/StatsApp.on` のコンパイル
- JVM の起動と終了を含む、新しい `onion run/Hello.on` プロセス
- 状態が増え続ける1つの REPL セッションへの入力
- `benchmarks/fixtures/automation-project/` にある20ファイルの一括コンパイル

それぞれ25回計測し、タイムアウトは30秒です。ウォームアップは新しいプロセスが3回、その他は8回です。
`--warmups N` を付けると、すべての回数が変わります。結果には計測値そのもの、中央値、p95、
計測時の設定とマシンの情報が残ります。

最初の実用化マイルストーンの上限は次のとおりです。

| 計測 | 中央値 | p95 |
|---|---:|---:|
| 新しい `onion Hello.on` プロセス | 1.5 s | 2.5 s |
| `Hello.on` のコンパイル（ウォームアップ済み） | 150 ms | 300 ms |
| `StatsApp.on` のコンパイル（ウォームアップ済み） | 750 ms | 1.2 s |
| REPL への次の入力 | 100 ms | 250 ms |
| 20ファイル、約2,000行のプロジェクト | 2.0 s | 3.0 s |

上限を適用するのは基準のマシンだけです。条件は Ubuntu 24.04 x86-64、Eclipse Adoptium
Temurin JDK 21、プロセッサ2個、メモリ 4 GiB、最大ヒープ 2 GiB、G1 です。そこでは上限を
超えるとベンチマークが失敗します。ほかのマシンでは `informational` と表示します。

1回のコンパイルのどこに時間がかかったかは `--profile-compile` で調べます。

```bash
target/standalone/dist/bin/onionc -d /tmp --profile-compile run/Hello.on
```

`benchmarks/runtime/Idioms.on` は、生成されたコードの速さを計測します。自然な書き方と手書きの
ループを比べ、比が1に近いほど、自然な書き方の余分なコストがないことを表します。

```bash
target/standalone/dist/bin/onion benchmarks/runtime/Idioms.on
```

Webサーバーには専用のスクリプトがあります。nginxとの速さの比較と、数時間の連続運転です。
[benchmarks/server](https://github.com/onion-lang/onion/blob/main/benchmarks/server/README.md) を参照してください。

[benchmarks/languages](https://github.com/onion-lang/onion/blob/main/benchmarks/languages/README.md) は、小さなプログラムを Go と Rust の同じものと比べます。

## トラブルシューティング

| メッセージ | 対処 |
|---|---|
| `run this from the root of the checkout` | `build.on` があるディレクトリに `cd` します |
| `Missing offline dependency` | 一度 `--offline` なしで実行します |
| `HTTP 429 fetching ...` | Maven Central がアクセスを制限しています。時間をおいて再実行します |
| `Unexpected contents: ...` | 表示されたファイルを削除してビルドし直します |
| `UnsupportedClassVersionError` | `java -version` の JDK が17より古い状態です。macOS では `export JAVA_HOME=$(/usr/libexec/java_home -v 17)` を実行します |

## 次のステップ

- [開発ガイド](development.md) - Onion への貢献
- [コンパイラアーキテクチャ](../reference/compiler-architecture.md) - 内部構造
- [テスト](development.md#testing-strategy) - テストの書き方
