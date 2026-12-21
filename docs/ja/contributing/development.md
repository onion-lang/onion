# 開発ガイド

Onionプログラミング言語への貢献ガイドです。

## はじめに

### 前提条件

- JDK 17 以降
- SBT（Scala Build Tool）
- Git
- テキストエディタまたはIDE（IntelliJ IDEA推奨）

### リポジトリのクローン

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
```

### プロジェクトのビルド

```bash
sbt package
```

これにより以下が行われます。
- 依存関係のダウンロード
- JavaCC文法からのパーサー生成
- シードが Onion ソースをコンパイルし、その間に javac で Java ランタイムをビルド。新しいコンパイラで `src/main/onion` を再コンパイル

## プロジェクト構成

```
onion/
├── build.sbt                 # SBTビルド設定
├── grammar/
│   └── JJOnionParser.jj     # JavaCCパーサー文法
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
│       ├── scala/           # テストスイート
│       └── run/             # サンプルプログラム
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

### 3. コンパイル

```bash
sbt package
```

### 4. テストを実行

```bash
sbt testFull
```

### 5. 手動での確認

```bash
# サンプルを実行
sbt 'runScript run/Hello.on'

# またはコンパイラを使う
sbt 'runMain onion.tools.CompilerFrontend run/Hello.on'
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

`grammar/JJOnionParser.jj` と `src/main/onion-late/onion/compiler/parser/OnionFastParser.on` を更新します。

```bash
sbt clean package
sbt 'testOnly *FastPathParserParitySpec *ErrorRecoveryParitySpec'
```

パーサーは自動的に再生成されます。

### 言語機能の追加

1. `JJOnionParser.jj` と `OnionFastParser.on` を更新します。
2. `AST.on` と必要に応じて `TypedAST.on` を更新します。
3. `Typing.on` と `typing/` の型チェックを更新します。
4. `backend/BytecodeGenerationPhase.on` と `backend/asm/` のバイトコード生成を更新します。
5. テストを追加し、`sbt 'testOnly *BootstrapFixpointSpec'` でも検証します。

新しい構文をコンパイラ自身で使うには、その構文を扱えるシードが必要です。先に対応するコンパイラをビルドし、`sbt updateSeed` でシードを更新します。

### テストの追加

`src/test/scala/onion/compiler/tools/` に新しいテストを作成します。

`onion.tools.Shell` は ScalaTest 用のヘルパーです。製品コードでは `onion.tools.OnionShell` を使います。

```scala
package onion.compiler.tools

import onion.tools.Shell

class MyFeatureSpec extends AbstractShellSpec {
  it("returns the result of main") {
    val source = "class Answer { public: static def main(args: String[]): Int = 42 }"
    val result = shell.run(source, "Answer.on", Array())
    assert(result == Shell.Success(42))
  }
}
```

テストの実行:

```bash
sbt 'testOnly *MyFeatureSpec'
```

### コンパイラのデバッグ

print文の追加またはデバッガの使用:

<!-- onion-example: fragment reason="AST variable in the compiler" -->
```onion
println("AST = " + ast)
```

またはIntelliJ IDEAのデバッガを使います。
1. ブレークポイントを設定
2. テストをデバッグモードで実行

## コード構成

### コンパイラフェーズ

**パース** (`Parsing.on`):
- コンパイルのエントリーポイント
- 通常は手書きパーサーを使い、`-Donion.parser.javacc=true` で JavaCC 版を選択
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

### ユニットテスト

個別のコンポーネントをテストします。

```scala
class TypingSpec extends AnyFlatSpec with Matchers {
  "Type checker" should "infer Int type" in {
    // 型推論のテスト
  }
}
```

### 統合テスト

完全なコンパイルをテストします。

```scala
import onion.tools.Shell

class IntegrationSpec extends AbstractShellSpec {
  it("compiles and runs a program") {
    val source = """class Greeter { public: static def main(args: String[]): String = "Hello" }"""
    assert(shell.run(source, "Greeter.on", Array()) == Shell.Success("Hello"))
  }
}
```

### 例に基づくテスト

サンプルプログラムがコンパイル・実行できることを確認します。

```bash
sbt testFull
# サンプルの検証も含めてすべてのテストを実行
```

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

- Onion でコンパイラを実装し、テストは ScalaTest で記述する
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

## パフォーマンスに関する考慮事項

- パーサー生成は遅いため、不要な再コンパイルを避ける
- 大きなファイルでは型チェックが高コストになりうる
- 可能な限りインクリメンタルコンパイルを活用する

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

1. `sbt testFull` で全テストを実行します。
2. `sbt "assembly; dist"` で JAR と配布用 ZIP を作成して確認します。

詳細は [RELEASING.md](../RELEASING.md) を参照してください。

## 次のステップ

- [ソースからビルド](building.md) - 詳細なビルド手順
- [コンパイラアーキテクチャ](../../reference/compiler-architecture.md) - コンパイラの内部構造
- [言語仕様](../../reference/specification.md) - 言語の詳細
