# コンパイラアーキテクチャ

Onion コンパイラは、ソースコードを JVM バイトコードに変換するマルチフェーズパイプラインコンパイラです。

## 概要

```
ソースコード (.on ファイル)
    ↓
[1] パース（手書きパーサー、または JavaCC）→ 型なし AST
    ↓
[2] 書き換え → 正規化された型なし AST
    ↓
[3] 型付け → Typed AST
    ↓
[4] TailCallOptimization → Typed AST
    ↓
[5] MutualRecursionOptimization → Typed AST
    ↓
[6] BytecodeGenerationPhase (ASM) → JVM バイトコード
    ↓
[7] 契約の検査
```

## 実装

- **実装言語**: Onion。ランタイムの一部と JavaCC 生成パーサーは Java で実装
- **パーサージェネレータ**: JavaCC 5.0
- **バイトコードライブラリ**: ASM 9.8
- **ビルドツール**: SBT
- **JVM ターゲット**: Java 17+

## フェーズ 1: パース

**ファイル**: `src/main/onion-late/onion/compiler/Parsing.on`

### 文法

通常は `parser/OnionFastParser.on` の再帰下降パーサーを使用します。
失敗すると、`OnionSourceParsing.on` が同じパーサーをエラー回復モードで実行し、複数の構文エラーを収集します。

`-Donion.parser.javacc=true` を指定すると、`grammar/JJOnionParser.jj` から生成した
`JJOnionParser` を使用します。どちらも `OnionScanner.on` を使い、同じ入力から同じ AST を構築します。

### 出力

`src/main/onion/onion/compiler/AST.on` で定義される型なし AST:

- `ClassDeclaration` - クラス定義
- `MethodDeclaration` - メソッド定義
- `LocalVariableDeclaration` - 変数宣言
- 式: `MethodCall`、`IntegerLiteral` など

## フェーズ 2: 書き換え

**ファイル**: `src/main/onion-late/onion/compiler/rewrite/OnionRewriting.on`

### 目的

型なし AST を変換・正規化します。

- 複雑な構文を脱糖
- 式を正規化
- 型チェックの準備

### 例

- 高レベル構文をより単純な形に変換
- 構文糖衣を展開
- 演算子の優先順位を正規化

## フェーズ 3: 型付け

**ファサード**: `src/main/onion-late/onion/compiler/Typing.on`

### 責務

1. **型推論**: 式の型を決定
2. **型検証**: 型の互換性を確認
3. **名前解決**: 変数名やメソッド名を解決
4. **シンボルテーブル**: シンボル情報を構築・管理

### 内部構造

`typing/TypingRun.on` は、4つのパスのオーケストレーション層です。

1. `OnionHeaderPass` - クラス、インポート、トップレベルコンテナを登録
2. `OnionOutlinePass` - メンバー、スーパータイプ、エイリアスのアウトラインを解決
3. `TypingBodyPass` - 実行可能な本体と式を型チェック
4. `OnionDuplicationPass` - 重複メンバーと消去後のシグネチャを検証

両方のソースツリーの `onion/compiler/typing/` に、以下の実装があります。

- `OnionNameResolution.on` - 型パラメータ、型エイリアス、インポート名の解決
- `MethodResolution.on` - オーバーロードとジェネリックメソッドの選択
- `TypeSubstitution.on` と `GenericMethodTypeArguments.on` - ジェネリック特殊化
- `OnionControlExpressions.on`、`OnionMethodCalls.on` - 制御式とメソッド呼び出しの型付け

### サポートコンポーネント

**シンボルテーブル** (`src/main/onion/onion/compiler/`):
- `ClassTable.on` - クラスのシンボルテーブル
- `LocalContext.on` - ローカル変数環境
- `Symbol.on` - シンボル定義

**エラー報告**:
- `SemanticError.on` - 型エラー定義
- `OnionSemanticLog.on` - エラー収集

**型システム**:
- `BasicType` - プリミティブ型（Int、Long、Double など）
- `ClassType` - 参照型
- `ArrayType` - 配列型
- `NullType` - null リテラル型

### 処理

1. クラス定義からクラステーブルを構築
2. インポートを処理し外部型を解決
3. メソッド本体を型チェック
4. 代入とメソッド呼び出しを検証
5. 可能な場所で型を推論
6. 型エラーを報告

### 出力

`src/main/onion/onion/compiler/TypedAST.on` で定義される Typed AST:

- 各ノードに型情報が付く
- 名前はシンボルに解決済み
- コード生成の準備完了

## フェーズ 4: 末尾呼び出し最適化

**ファイル**: `src/main/onion-late/onion/compiler/optimization/OnionTailCallOptimization.on`

このフェーズは、自己末尾再帰の private メソッドを Typed AST 内の明示的なループに書き換えます。

## フェーズ 5: 相互再帰最適化

**ファイル**: `src/main/onion-late/onion/compiler/optimization/OnionMutualRecursionOptimization.on`

このフェーズは、`@TailRecursive` 相互再帰グループをステートマシンスタイルのメソッドに低減します。

## フェーズ 6: コード生成

`src/main/onion-late/onion/compiler/backend/BytecodeGenerationPhase.on` が `asm/OnionCodeGeneration.on` を呼び出します。

### ASM ライブラリ

バイトコード生成に ASM ライブラリを使用します。
- 型安全なバイトコード出力
- スタックフレーム管理
- ローカル変数の追跡

### サポートコンポーネント

両方のソースツリーの `onion/compiler/backend/asm/` に生成処理があります。

- `OnionCodeVisitor.on` は型付き AST をたどって各ノードの生成処理を呼び出します。
- `MethodEmitter.on` が JVM メソッドを生成し、`OnionLocalSlots.on` がローカル変数のスロットを管理します。
- `AsmUtil.on` が型を ASM の表現に変換します。

### 出力

`CompiledClass` オブジェクトを含む:
- クラス名
- JVM バイトコード（バイト配列）
- `.class` ファイルに書き出し可能、またはメモリ内にロード可能

## フェーズ 7: 契約の検査

`verification/OnionContractChecks.on` は生成したクラスを使って、履歴の反例を再現したり、述語をサンプル入力で実行したりします。

## コンパイラのオーケストレーション

- `src/main/onion-late/onion/compiler/OnionCompiler.on`
- `src/main/onion-late/onion/compiler/pipeline/PipelineRunner.on`

`OnionCompiler` は意図的に薄くなっています。フェーズ実行を `PipelineRunner` に委譲し、例外マッピングを処理し、タイミング、診断、デバッグ成果物が必要なツール向けに `compileDetailed` を公開します。

### プロファイリング

コンパイルプロファイリングは以下で制御されます。

- `--verbose` - 人間が読めるフェーズタイミング
- `--profile-compile` - 構造化プロファイルの出力
- `--profile-format text|json`
- `--profile-output stderr|stdout|<path>`

プロファイルには以下が含まれます。

- 総 wall-clock 時間
- フェーズごとの wall-clock 時間
- ソース数
- クラスパスエントリ数
- 生成クラス数

### コンパイル結果

`CompilationOutcome` を返します。
- `Success(classes: java.util.List[CompiledClass])` - コンパイル成功
- `Failure(errors: java.util.List[CompileError])` - コンパイル失敗

## エントリーポイント

### CompilerFrontend

**ファイル**: `src/main/onion-late/onion/tools/OnionCompilerFrontend.on`

`onionc` のコマンドラインインターフェース:
- コマンドライン引数をパース
- コンパイラを呼び出す
- `.class` ファイルをディスクに書き出す

### OnionCli / ScriptRunner

**ファイル**: `src/main/onion-late/onion/tools/OnionScriptRunner.on`

`OnionShell.on` の `OnionCli` がスクリプト実行を `ScriptRunner` に渡します。
- ソースファイルをメモリにコンパイル
- カスタムクラスローダーでクラスをロード
- main メソッドまたはトップレベルコードを実行

### REPL

**ファイル**: `src/main/onion-late/onion/tools/Repl.on`

推奨される REPL エントリーポイントは `sbt repl`、`onion repl`、`onion-repl` です。

## クラスローディング

**ファイル**: `src/main/onion/onion/compiler/OnionClassLoader.on`

メモリ内コンパイル用のカスタムクラスローダー:
- バイトコードを直接受け取る
- 実行時にクラスを定義
- スクリプト実行をサポート

## エラー処理

### コンパイルエラー

**型**:
- `OnionSourceParsing.on` は構文エラーを `CompileError` に変換します。
- `SemanticError` - 型エラー
- `CompileError` - 一般的なコンパイルエラー

**報告**:
- `CompilationReporter` - エラーの整形と表示
- ソース位置（ファイル、行、列）を含む
- エラー周辺のコンテキストを表示

### エラーの例

```
Error: Type mismatch
  Expected: Int
  Found: String
  at MyProgram.on:15
    val x: Int = "hello"
                 ^^^^^^^
```

## ユーティリティ

### Toolbox

**場所**: `src/main/onion/onion/compiler/toolbox/`

ヘルパーユーティリティ:
- `Classes.on` - クラス操作
- `Paths.on` - パス処理
- `SymbolGenerator.on` - 一意なシンボル生成
- `MethodInvoker.on` - リフレクションベースの呼び出し
- `OnionBoxingRules.on` - プリミティブ/オブジェクトのボックス化

### Environment

`src/main/onion/onion/compiler/environment/`, `src/main/onion-late/onion/compiler/environment/`

型解決:
- `ClassFileTable.on` - ロード済みクラスのキャッシュ
- `AsmRefs.on` - ASM 型参照
- `ReflectionRefs.on` - リフレクションベースの型

## ビルドプロセス

### SBT 設定

**ファイル**: `build.sbt`

- バージョン: sbt-dynver により直近の git タグから導出
- テスト用の Scala バージョン: 3.3.7
- メインクラス: `onion.tools.CompilerFrontend`
- REPL タスク: `sbt repl`
- ベンチマークタスク: `sbt bench`

### セルフホスティング

シード `bootstrap/seed/onion-seed.jar` が先に `src/main/onion` をコンパイルします。
Java ランタイムと JavaCC 生成パーサーのビルド後、シードはそれらのクラスを参照して `src/main/onion-late` をコンパイルします。
新しいコンパイラで `src/main/onion` を再コンパイルします。
`sbt 'testOnly *BootstrapFixpointSpec'` で両方のツリーの再コンパイル結果をバイト単位で比較できます。

### アセンブリ

スタンドアロン JAR を作成:

```bash
sbt assembly
# target/out/jvm/scala-3.3.7/onion/onion-<version>.jar
```

### ディストリビューション

配布用 ZIP を作成:

```bash
sbt dist
# target/out/jvm/scala-3.3.7/onion/onion-dist-<version>.zip
#   - onion.jar
#   - lib/ (依存関係)
#   - bin/ (スクリプト)
#   - run/ (サンプル)
```

## テスト

**フレームワーク**: ScalaTest 3.2.19

**場所**: `src/test/scala/onion/compiler/tools/`

**基底クラス**: `AbstractShellSpec`
- Onion コードを実行
- 出力をキャプチャ
- 結果を検証

**テスト例**:
- `HelloWorldSpec` - 基本的な出力
- `FactorialSpec` - 再帰
- `StringInterpolationSpec` - 文字列機能

## 開発ワークフロー

1. **文法を修正**: `grammar/JJOnionParser.jj` と `OnionFastParser.on` を更新
2. **コンパイル**: `sbt compile` を実行（パーサーを再生成）
3. **テスト**: `sbt testFull` を実行
4. **繰り返し**

## パフォーマンス特性

- **パース**: O(n)、n = ソースサイズ
- **型チェック**: O(n × m)、n = ノード数、m = シンボル数
- **コード生成**: O(n)、n = Typed AST ノード数

## 今後の強化

潜在的な改善:
- インクリメンタルコンパイル
- より良いエラーメッセージ
- 型推論の改善
- 最適化パス
- デバッグサポート

## 次のステップ

- [言語仕様](specification.md) - 言語の詳細
- [ソースからビルド](../contributing/building.md) - 開発者ガイド
- [貢献](../contributing/development.md) - 貢献方法
