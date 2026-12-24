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
│   │   └── onion-late/      # コンパイラの処理フェーズ、CLI など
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
git commit -m "fix(server): answer HEAD for a file"
```

### 8. プッシュしてプルリクエストを作成

```bash
git push origin feature/my-new-feature
```

その後、GitHubでプルリクエストを作成します。

## 一般的な開発タスク

### パーサーの修正

`src/main/onion-late/onion/compiler/parser/` のうち、その規則があるファイルを更新します。
その後ビルドし、`FastPathParserParity_test.on` と `ErrorRecoveryParity_test.on` を実行します。

### 言語機能の追加

1. `parser/` のうち、その規則があるファイルを更新します。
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
- 同じ PR で `docs/ja/` の日本語ページも変更する

### 翻訳

英語と日本語のページだけを編集し、ほかの言語はそのままにします。
ほかの言語は、節ごとに英語版を追いかけます。

- 訳した節には、元にした英語の文章の印が付いています（`<!-- en: 0123456789 -->`）。
- 英語の節が変わると、サイトはその場所に新しい英語を表示します。
- そのため、古い訳が表示されることも、訳が PR を止めることもありません。

サイトのツールを一度コンパイルし、`translate` コマンドを使います。

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
alias site='java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main'
site translate                                # 訳が残っている節を言語ごとに表示
site translate es                             # スペイン語のページに新しい英語を入れる
site translate es guide/shapes.md             # 新しいページを始める
site build                                    # 検査してサイトを書き出す
```

1. `translate` は、訳す節に `todo` の印を付けます（`<!-- en: 0123456789 todo -->`）。
2. 印の下の文章を訳し、`todo` という語だけを消します。印の残りは消しません。
3. コード、リンク、見出しの階層は変えません。コードのコメントは訳してかまいません。
   それ以外の違いは `site build` が報告します。

**言語を追加する**には、3つのものが必要です。`docs/site.json` の `translations` に言語コードを加え、
名前・メニューの語・ページ名を書いた `docs/<コード>/language.json` と、`docs/<コード>/index.md` を置きます。

## 貢献ガイドライン

### コードスタイル

- コンパイラの変更もテストも Onion で書く
- 意味のある名前を使う
- 関数は単一の責務に保つ
- 複雑なロジックにはコメントを追加

### コミットとプルリクエスト

コミットの名前の付け方、プルリクエストに必要なもの、その後の流れは
[CONTRIBUTING.md](https://github.com/onion-lang/onion/blob/main/CONTRIBUTING.md)（英語）にあります。
セキュリティの問題はイシューに書かず、
[SECURITY.md](https://github.com/onion-lang/onion/blob/main/SECURITY.md)（英語）の手順で報告してください。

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
