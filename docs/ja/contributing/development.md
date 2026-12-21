# 開発ガイド

Onionプログラミング言語への貢献ガイドです。

## はじめに

### 前提条件

- JDK 17 以降
- Git
- テキストエディタ。`vscode-onion/` の VS Code 拡張機能で `.on` ファイルに色が付きます

### リポジトリのクローン

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
```

### プロジェクトのビルド

```bash
./build.on build
```

依存ライブラリをダウンロードし、`target/standalone/dist` にコンパイラをビルドします。
Windows では `java -jar bootstrap/seed/onion-seed.jar build.on build` を実行します。
タスクの一覧は[ソースからビルド](building.md)にあります。

## プロジェクト構成

```
onion/
├── build.on                 # ビルド（Onion スクリプト）
├── bootstrap/seed/          # ビルドの起点になるコンパイラ
├── src/
│   ├── main/
│   │   ├── onion/           # 構文木、スキャナー、標準ライブラリなど
│   │   ├── onion-late/      # コンパイラの処理フェーズ、CLI など
│   │   └── java/            # Javaランタイムライブラリ
│   │       └── onion/
│   │           ├── Function0.java - Function10.java
│   │           ├── IO.java
│   │           └── ...
│   └── test/
│       ├── onion/
│       │   ├── src/         # 共通のテストヘルパー
│       │   └── tests/       # テストスイート（*_test.on）
│       └── run/             # テストが使うプログラム
├── batteries/               # オプションのライブラリ
├── tools/site/              # ドキュメントサイトの生成ツール
├── run/                     # Onionのサンプルプログラム
└── docs/                    # ドキュメント
```

## 開発ワークフロー

### 1. 機能ブランチの作成

```bash
git checkout -b feature/my-new-feature
```

### 2. 変更を加える

好みのエディタでソースファイルを編集します。

### 3. ビルド

```bash
./build.on build
```

### 4. テストを実行

作業中は[関係するスイートだけを実行](building.md#one-suite)します。PR を作る前に、すべてのテストを
実行します。

```bash
./build.on test
```

### 5. 手動での確認

```bash
# スクリプトを実行
target/standalone/dist/bin/onion run/Hello.on

# またはクラスファイルにコンパイル
target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

### 6. コードの整形

Onion コードでは、既存のファイルの書式に合わせてください。
- インデントは2スペース
- 行の長さ制限: 120文字
- 意味のある変数名を使う

### 7. 変更をコミット

```bash
git add .
git commit -m "Add feature: description of change"
```

### 8. プッシュしてプルリクエストを作成

```bash
git push origin feature/my-new-feature
```

その後、GitHubでプルリクエストを作成します。

## 一般的な開発タスク

### パーサーの修正

`src/main/onion-late/onion/compiler/parser/OnionFastParser.on` を更新します。
その後ビルドし、`FastPathParserParity_test.on` と `ErrorRecoveryParity_test.on` を実行します。

### 言語機能の追加

1. `OnionFastParser.on` を更新します。
2. `AST.on` と必要に応じて `TypedAST.on` を更新します。
3. `Typing.on` と `typing/` の型チェックを更新します。
4. `backend/BytecodeGenerationPhase.on` と `backend/asm/` のバイトコード生成を更新します。
5. テストを追加し、`./build.on test-bootstrap` でも検証します。

新しい構文をコンパイラ自身で使うには、その構文を扱えるシードが必要です。先に対応するコンパイラをビルドし、`./build.on update-seed` でシードを更新します。

### テストの追加

`src/test/onion/tests/MyFeature_test.on` を作成します。ビルドはこのディレクトリの `*_test.on` をすべて実行します。

<!-- onion-example: fragment reason="Uses the repository's test helpers" -->
```onion
import { regression.ShellSuite }

class MyFeatureSpec extends ShellSuite {
public:
  def this {
    test("returns the result of main") {
      val source = """
class Answer {
public:
  static def main(args: String[]): Int = 42
}
"""
      assertSuccess(42, runScript(source, "Answer.on"))
    }

    test("rejects a String where an Int is expected") {
      val codes = errorCodes("val x: Int = \"hello\"", "Wrong.on", 10)
      assert(codes.contains("E0000"), codes.toString())
    }
  }
}

new MyFeatureSpec().run()
```

コンパイラをビルドしてから、テストを実行します。

```bash
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/MyFeature_test.on
```

### コンパイラのデバッグ

print文の追加またはデバッガの使用:

<!-- onion-example: fragment reason="AST variable in the compiler" -->
```onion
println("AST = " + ast)
```

JVM のデバッガを接続することもできます。次のコマンドはポート 5005 で接続を待ちます。

```bash
ONION_JAVA_OPTS=-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005 \
  target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

## コード構成

### コンパイラフェーズ

**パース** (`Parsing.on`):
- コンパイルのエントリーポイント
- 再帰下降パーサー `OnionFastParser.on` を実行
- 型なしASTを生成

**書き換え** (`rewrite/OnionRewriting.on`):
- ASTの正規化
- 複雑な構文を脱糖

**型チェック** (`Typing.on`):
- 型推論と検証
- 名前解決
- シンボルテーブル管理
- セッション状態は `typing/session/TypingSession.on` で保持

**コード生成** (`backend/BytecodeGenerationPhase.on`、`backend/asm/OnionCodeGeneration.on`):
- 型付きASTからバイトコード境界へ
- ASMベースのバイトコード生成
- JVM命令の出力

### サポートモジュール

**AST** (`AST.on`, `TypedAST.on`):
- 抽象構文木の定義

**シンボルテーブル** (`ClassTable.on`, `LocalContext.on`):
- シンボル管理
- スコープ処理

**エラー処理** (`SemanticError.on`, `CompilationReporter.on`):
- エラー収集
- エラー整形

## テスト戦略 {#testing-strategy}

テストは `onion.test.FunSuite` を基にした Onion のクラスです。`src/test/onion/src` のヘルパーが
これを拡張しています。

| 継承するクラス | テストする内容 |
|---|---|
| `ShellSuite` | プログラムの戻り値（`runScript`）や出力（`captureScript`） |
| `CompilerSuite` | 診断。`errorCodes`、`errorMessages`、`errors` を使います |
| `HintSuite` | 英語と日本語のメッセージにあるヒント |
| `CliSuite` | コマンドラインツール |
| `CorpusSuite` | `run/` や `docs/` など、このリポジトリのファイル |

エラーメッセージはロケールによって変わり、CI は英語と日本語の両方でテストを実行します。
メッセージの文面ではなく、`E0000` のようなエラーコードを検査してください。

全テストの実行では、サンプルプログラムとドキュメントのコード例もコンパイルします。

## ドキュメント

### コードドキュメント

Onion の公開 API にはドキュメントコメントを付けます。

<!-- onion-example: fragment reason="Method inside OnionCompiler" -->
```onion
/** ファイルのコンパイル結果または診断を返す。 */
def compile(fileNames: String[]): CompilationOutcome = compileDetailed(fileNames).toOutcome()
```

### ユーザードキュメント

`docs/` ディレクトリのドキュメントを更新します。
- Markdown形式を使用
- コード例を含める
- 例を最新の状態に保つ

## 貢献ガイドライン

### コードスタイル

- コンパイラの変更もテストも Onion で書く
- 意味のある名前を使う
- 関数は単一の責務に保つ
- 複雑なロジックにはコメントを追加

### コミットメッセージ

明確で説明的なコミットメッセージを使います。

```
Add feature: Lambda expression support

- Implement lambda syntax in parser
- Add lambda type checking
- Generate Function interface calls
- Add lambda tests
```

### プルリクエストのプロセス

1. リポジトリをフォーク
2. 機能ブランチを作成
3. テスト付きで変更を加える
4. すべてのテストが通ることを確認
5. ドキュメントを更新
6. プルリクエストを作成
7. レビュー指摘に対応

### イシュー

イシューを作成する際は:
- 説明的なタイトルを使う
- 例のコードを提供
- エラーメッセージを含める
- Onionのバージョンを明記

## デバッグのヒント

### コンパイラクラッシュ

1. 失敗しているフェーズを特定
2. デバッグ出力を追加
3. AST構造を確認
4. 型情報を検証

### 型エラー

1. シンボルテーブルを確認
2. 型解決を検証
3. 型変換ルールを確認

### バイトコードの問題

1. `javap` で生成されたバイトコードを確認
2. スタックフレームの正しさを検証
3. ローカル変数のインデックスを確認

## リリースプロセス

1. 両方のロケールでテストを実行します。`./build.on test --language en` の次に `--language ja` を実行します。
2. `./build.on assembly` と `./build.on dist` で JAR と配布用 ZIP を作成して確認します。

詳細は [RELEASING.md](../RELEASING.md) を参照してください。

## 次のステップ

- [ソースからビルド](building.md) - 詳細なビルド手順
- [コンパイラアーキテクチャ](../reference/compiler-architecture.md) - コンパイラの内部構造
- [言語仕様](../reference/specification.md) - 言語の詳細
