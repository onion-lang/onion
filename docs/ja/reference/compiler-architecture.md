# コンパイラアーキテクチャ

Onion コンパイラは、`.on` ファイルを7つのフェーズで JVM バイトコードに変換します。コンパイラ自身も Onion で書いてあります。

## 概要

```
.on ファイル
    ↓
[1] Parsing                      → 型なし構文木
    ↓
[2] Rewriting                    → より単純な型なし構文木
    ↓
[3] Typing                       → 型付き構文木
    ↓
[4] TailCallOptimization         → 型付き構文木
    ↓
[5] MutualRecursionOptimization  → 型付き構文木
    ↓
[6] BytecodeGeneration           → クラスファイル
    ↓
[7] ContractChecks
```

`pipeline/PipelineRunner.on` がフェーズを順に実行します。フェーズがエラーを見つけると、コンパイルはそこで
止まります。フェーズが異常終了したときは、そのフェーズの名前を付けた `I0000` として報告します。

各フェーズにかかる時間は、`--profile-compile` を付けてコンパイルすると分かります。

## ソースの場所

コンパイラのソースは2つのツリーに分かれています。[ビルド](../contributing/building.md#how-the-build-works)が
片方を先にコンパイルするためです。

| ツリー | 内容 |
|---|---|
| `src/main/onion/onion/compiler/` | スキャナー、2種類の構文木、クラスの検索、エラーの値 |
| `src/main/onion-late/onion/compiler/` | フェーズ本体 |

以下のパスは、どちらかのツリーの `onion/compiler/` から始まります。

## フェーズ 1: パース

パーサーは手書きの再帰下降パーサーです。`parser/OnionScanner.on` のトークンを読み、`AST.on` で定義した
型なし構文木を作ります。

文法は `parser/` のファイルに分かれています。

| ファイル | 読み取るもの |
|---|---|
| `TypeParser.on` | 型と仮引数 |
| `LiteralParser.on` | 数値と文字列 |
| `ExpressionParser.on` | 演算子、呼び出し、ラムダ |
| `StatementParser.on` | ブロック、制御構文、パターン |
| `DeclarationParser.on` | 関数、型、メンバー |
| `OnionFastParser.on` | ファイル全体とインポート |

パーサーが失敗すると、`OnionSourceParsing.on` が回復モードでもう一度実行します。この2回目で、最初の1件だけでなく
複数の構文エラーを集めます。

## フェーズ 2: 書き換え

`rewrite/OnionRewriting.on` は、便利な構文をより単純な構文に変えます。型はまだ分かっていません。

| 書いたもの | 変換するファイル |
|---|---|
| 引数のある `main`、`tool` | `CommandLineRewriting.on` |
| `from re"..."`、`derive!`、`shape` | `RecordRewriting.on` |
| `do[M] { ... }` | `DoRewriting.on` |
| トレイトのインスタンス | `TraitRewriting.on` |
| `case` のある `enum` | `AdtEnumLowering.on` |

## フェーズ 3: 型付け

`typing/TypingRun.on` は、全ファイルに対して4つのパスを順に実行します。

1. `OnionHeaderPass.on` は、クラス、インターフェース、レコード、列挙型、エイリアスを登録します。
2. `OnionOutlinePass.on` は、メンバー、スーパータイプ、型パラメータを解決します。
3. `TypingBodyPass.on` は、メソッドとコンストラクタの本体を検査し、型を推論します。
4. `OnionDuplicationPass.on` は、重複したメンバーと、型消去で同じになるメソッドを見つけます。

その後、効果と契約を検査します。結果は `TypedAST.on` で定義した型付き構文木です。すべての式に型が付き、
すべての名前が、指すものに結び付いています。

`typing/` の主なファイルは次のとおりです。

| ファイル | 役割 |
|---|---|
| `OnionExpressionDispatch.on` | 式の種類ごとに、型を付けるコードへ渡します |
| `OnionNameResolution.on` | 名前が指す型を見つけます |
| `MethodResolution.on` | オーバーロードから1つを選びます |
| `GenericMethodTypeArguments.on` | 呼び出しの型引数を推論します |
| `OnionMethodCalls.on` | メソッド呼び出しに型を付けます |

クラスは `ClassTable.on`、ローカル変数は `LocalContext.on` で検索します。

## フェーズ 4: 末尾呼び出し最適化

`optimization/OnionTailCallOptimization.on` は、末尾の位置で自分自身を呼ぶメソッドをループに変えます。
対象は、オーバーライドされることのないメソッドです。private、static、final のメソッドと、継承できないクラスの
メソッドが当てはまります。

## フェーズ 5: 相互再帰最適化

`optimization/OnionMutualRecursionOptimization.on` は、互いに呼び合う `@TailRecursive` メソッドの集まりを、
1つのループに変えます。条件を満たさない集まりには `W0016` の警告を出します。

## フェーズ 6: コード生成

`backend/asm/OnionCodeGeneration.on` は、[ASM](https://asm.ow2.io/) ライブラリでクラスファイルを書き出します。
クラスファイルは Java 17 以降で動きます。

| `backend/asm/` のファイル | 役割 |
|---|---|
| `OnionCodeVisitor.on` | 型付き構文木の各ノードを、それを出力するコードに渡します |
| `MethodEmitter.on` | メソッドを書き出します |
| `OnionLocalSlots.on` | ローカル変数にスロットを割り当てます |
| `AsmUtil.on` | Onion の型を JVM の型に対応付けます |

## フェーズ 7: 契約の検査

`verification/OnionContractChecks.on` は、いまコンパイルしたプログラムの一部を実行します。

- `history` 節への反例
- `ensures result` のある述語（サンプルの値で実行）
- 各 `Shape`（出力したものを読み戻すと、同じ値になる必要があります）

実行するのは、外部に影響しないコードだけです。

## 結果とエラー

ツールは `OnionCompiler.on` からコンパイラを使います。`compile` は `CompilationOutcome` を返します。

- `Success(classes)`: メモリ上のクラスファイル
- `Failure(errors)`: `CompileError` のリスト

`compileDetailed` は、警告、時間、構文木も返します。

`CompilationReporter.on` は、エラーをコードと場所付きで表示します。多くの場合、ヒントも付きます。

```
Wrong.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "hello"
    |              ~~~~~~~
1 error to fix.
```

すべてのコードは[エラーコード](error-codes.md)で説明しています。

## ツール

どのコマンドも同じコンパイラを使います。入口は `src/main/onion-late/onion/tools/` にあります。

| コマンド | ファイル |
|---|---|
| `onionc` | `OnionCompilerFrontend.on` |
| `onion` | `OnionShell.on`。スクリプトは `OnionScriptRunner.on` で実行します |
| `onion repl` | `Repl.on` |

`onion` は、スクリプトのクラスをメモリに置き、`OnionClassLoader.on` で読み込みます。

## セルフホスティング

自分自身の言語で書いたコンパイラを動かし始めるには、古い版のコンパイラが必要です。それがシード
`bootstrap/seed/onion-seed.jar` です。`./build.on test-bootstrap` は、新しいコンパイラが自分のクラスファイルを
バイト単位で再現することを確かめます。

## 次のステップ

- [言語仕様](specification.md) - 言語の詳細
- [ソースからビルド](../contributing/building.md) - コンパイラのビルド
- [開発ガイド](../contributing/development.md) - コンパイラの変更
