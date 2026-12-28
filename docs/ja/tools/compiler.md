# コンパイラ（onionc）

`onionc` コマンドは、OnionのソースファイルをJVMの `.class` ファイルにコンパイルします。

## 使い方

```bash
onionc [オプション] ソースファイル...
```

## オプション

### `-classpath <classpath>`

コンパイル時のクラスパスを設定します。外部のJavaライブラリや、他のコンパイル済みOnionクラスを参照する場合に使います。

```bash
onionc -classpath lib/mylib.jar:lib/other.jar MyProgram.on
```

### `-encoding <encoding>`

ソースファイルの文字エンコーディングを指定します。未指定時はプラットフォームや JDK によらず UTF-8 です
（日本語 Windows 上の JDK 17 のように、プラットフォームの既定が MS932 の場合も同じです）。

```bash
onionc -encoding UTF-8 MyProgram.on
```

### `-d <出力ディレクトリ>`

生成されたクラスファイルの出力先を設定します。未指定時はカレントディレクトリに出力されます。

```bash
onionc -d build/classes MyProgram.on
```

クラスファイルはモジュール名に応じて整理されます。
- Unix系: `org/onion_lang/MyClass.class`
- Windows: `org\onion_lang\MyClass.class`

### `-maxErrorReport <count>`

報告するコンパイルエラーの最大数を制限します。大量のエラーがある大規模プロジェクトで便利です。

```bash
onionc -maxErrorReport 10 MyProgram.on
```

### `-super <super class>`

トップレベルのスクリプトが生成するクラスの親クラスを指定します。明示的なクラス宣言が
ない場合にのみ意味を持ちます。

```bash
onionc -super java.lang.Object MyScript.on
```

### `--verbose`

各コンパイルフェーズ（構文解析、書き換え、型検査、コード生成）の所要時間を実行時に
表示します。

```bash
onionc --verbose MyProgram.on
```

### `--dump-ast`

構文解析後のASTを標準エラー出力に出力します。構文やパースのデバッグに便利です。

```bash
onionc --dump-ast MyProgram.on
```

### `--dump-typed-ast`

型付きASTの概要（クラス、フィールド、メソッド）を標準エラー出力に出力します。

```bash
onionc --dump-typed-ast MyProgram.on
```

### `--profile-compile`

各フェーズの所要時間、ソース数、クラスパスサイズ、生成クラス数を含むコンパイルプロファイルを出力します。

```bash
onionc --profile-compile MyProgram.on
```

### `--profile-format <text|json>`

コンパイルプロファイルの出力形式を選択します。

```bash
onionc --profile-compile --profile-format json MyProgram.on
```

### `--profile-output <target>`

コンパイルプロファイルを `stderr`、`stdout`、またはファイルパスに出力します。

```bash
onionc --profile-compile --profile-format json \
       --profile-output target/profile.json \
       MyProgram.on
```

### `--warn <off|on|error>`

警告の扱いを制御します。`error` を指定すると警告をコンパイルエラーとして扱います。

```bash
onionc --warn error MyProgram.on
```

### `--Wno <codes>`

特定の警告カテゴリをコードまたは名前で抑制します。

```bash
onionc --Wno W0001,unused-parameter MyProgram.on
```

各コードは `W####` 形式、または以下に示す `--Wno` 用の名前のどちらでも指定できます。
説明に **（予約）** と付いたコードはここで受け付けられますが、実際に検出するパスが
まだ無いため、抑制しても効果はありません。

| コード | 名前 | 説明 |
|------|------|--------------|
| `W0001` | `unused-variable` | 未使用の変数 |
| `W0002` | `unused-import` | 未使用の import（予約） |
| `W0003` | `unreachable-code` | 到達不能コード |
| `W0004` | `deprecated`, `deprecated-feature` | 非推奨の機能（予約） |
| `W0005` | `shadowed-variable` | 変数のシャドーイング |
| `W0006` | `unused-parameter` | 未使用の引数（サブクラスが上書きできる空のメソッドでは出ません） |
| `W0007` | `empty-block` | 空のブロック（予約） |
| `W0008` | `redundant-cast` | 冗長なキャスト（予約） |
| `W0009` | `possible-null-deref`, `null-deref` | null 参照の可能性（予約） |
| `W0010` | `unnecessary-conversion` | 不要な型変換（予約） |
| `W0011` | `unchecked-cast` | 未検査キャスト: 実行時の検査で型引数を確かめられないキャスト |
| `W0012` | `null-to-non-nullable` | 非 null 型への null 代入 |
| `W0013` | `suspicious-interpolation` | 疑わしい文字列補間構文 |
| `W0014` | `discarded-toplevel` | main が定義されているためトップレベル文が無視された |
| `W0015` | `platform-unboxing` | ボックス化されたプラットフォーム値が非 null プリミティブへ暗黙的にアンボックスされた |
| `W0016` | `ineffective-tail-recursive` | `@TailRecursive` が付与されているが、そのメソッドまたは相互再帰グループを最適化できなかった |
| `W0017` | `malformed-effect-table` | ライブラリ jar の効果表が壊れていて無視された |
| `W0018` | `foreign-effect-entry` | ライブラリ jar の効果表が jar の外のクラスを名指しており、それらのエントリは無視された |
| `W0019` | `discarded-builder-result` | イミュータブルなビルダーのメソッドの結果や、`xs.sort()`、`s.trim()` のような変更したコピーが捨てられており、呼び出しが何も行わない |
| `W0020` | `extension-method-shadowed` | `extension` メソッドの名前とアリティが既存のメンバーと完全に一致しており、その extension メソッドは呼び出されない |
| `W0021` | `history-not-proved` | メソッドが `history` を壊しうる。ソルバーが反例を見つけた |
| `W0022` | `shape-not-sampled` | Shape の契約を確かめられなかった。値型からサンプルを作れない |
| `W0023` | `predicate-not-run` | ビルドが契約の述語または Shape のラウンドトリップ検査を実行しなかった。外部に効果がある、または時間内に終わらなかった |
| `W0024` | `history-not-checked` | `history` が名指すフィールドにメソッドが書き込むが、`history` が保たれるかをどの検査も決めていない |
| `W0025` | `override-breaks-contract` | オーバーライドが継承した契約を壊しうる。ソルバーが反例を見つけた |
| `W0026` | `contract-not-enforced` | `--contracts runtime` が実行時に守らない契約の節がある |
| `W0028` | `ensures-not-proved` | 契約が破れうる（`ensures`、呼び出しでの `requires`、`invariant`）。ソルバーが反例を見つけた |
| `W0048` | `contract-not-proved` | 契約の節を証明できない。何が足りないかをメッセージが示す |
| `W0049` | `pattern-hides-local` | リストやレコードのパターンの小文字の名前は新しい値を受け取り、同じ名前のローカル変数を隠します。比べるなら `` `a` `` と書きます |
| `W0030` | `unmarked-nullable-overload` | `override` のないメソッドが、継承メソッドと `?` かボックス化だけ違うので、オーバーライドではなくオーバーロードになっている |
| `W0031` | `unknown-import-package` | ワイルドカード import の package にクラスがありません |
| `W0033` | `function-type-spelling` | 関数型を `Function1[A, B]` と書いています。`A -> B` と書いてください（`onion migrate` が書き換えます） |
| `W0034` | `split-by-pattern` | `split(".")` は `.` を正規表現として読みます。`split(re"\.")` と書いてください |
| `W0035` | `mismatched-lookup` | `longs.contains(1)` は `List[Long]` から `Int` を見つけられません。`contains(1L)` と書いてください |
| `W0036` | `empty-map-read` | まだ空の Map への `counts[w] += 1` は例外になります。`counts[w] = (counts[w] ?: 0) + 1` と書いてください |
| `W0037` | `written-twice` | Map のキー、`case`、`else if` の条件、引数の名前が2回書かれています。意味を持つのは片方だけです |
| `W0038` | `idle-statement` | 何もしない文です。`x = 5` のつもりで書いた `x == 5` や、`-` で始まる行です |
| `W0039` | `leading-zero` | `0755` は10進数の 755 です。8進数は `"755".toInt(8)` と書いてください |
| `W0040` | `throws-when-empty` | `xs.max ?: 0` の `max` は、空のリストで例外を投げます。`xs.maxOrNull() ?: 0` と書いてください |
| `W0041` | `negative-index` | `xs[-1]` は例外になります。`xs[xs.size - 1]` か `xs.last` と書いてください |
| `W0042` | `shared-element` | `[[0] * 3] * 2` は同じ行を2回持ちます。`(0..<2).map { _ -> [0] * 3 }` と書いてください |
| `W0043` | `idle-annotation` | メソッドに付けた引数なしの `@Name` に効果がありません。import するか、消してください |
| `W0044` | `hidden-override` | `override` を付けたメソッドが private で、何も上書きしません。`public:` の下に移してください |
| `W0045` | `unreached-tool` | `tool` を宣言したスクリプトで、トップレベルの文が代わりに実行されます。文をツールの中に移すか、`main` を書きます |
| `W0046` | `unwaited-server` | サーバーを起動した直後に、プログラムが終わります。最後にサーバーの `await()` を呼びます |
| `W0047` | `list-becomes-text` | `names + name` は、文字列を足すと文字列になり、リストは長くなりません。`names + [name]` と書きます |
| `W0032` | `top-level-val-other-entry` | 現在は報告されません。トップレベルの `val` を読むクラスは、設定済みの値を読みます |
| `W0027` | `contract-trusted` | `@Trusted` により、検証されない契約を前提にしている |

### `--contract-seed <n>` / `--contract-samples <n>`

引数を持つ述語（`ensures result` の `static def`）のサンプリングを制御します。偽になったサンプルは、反例を作った設定を報告するので、同じ実行を再現できます。サンプル数を増やすと、探索が広がります。

```bash
onionc --contract-samples 500 MyProgram.on
onionc --contract-seed 7 MyProgram.on
```

### `--contracts <off|check|runtime|verify>`

[契約](../guide/contracts.md)（メソッドの `requires` と `ensures`、クラスの `invariant` と
`history`）の扱いを決めます。これはプレビュー機能です（RFC #2557）。

| モード | 破れる節や証明できない節は |
|---|---|
| `check`（既定） | 警告になります。実行中は何も検査しません |
| `verify` | エラーになります |
| `runtime` | 警告になり、実行中にも検査されます。偽のときは `onion.ContractViolation`（`AssertionError`）を投げます。ループの `invariant` は証明だけです |
| `off` | 使えません。どの節もこのフラグを示すエラーになるので、黙って無視されることはありません |

```bash
onionc --contracts verify MyProgram.on
```

### `--effects`

コンパイルされた各メソッドの推論済みエフェクト集合（`read write net exec env clock rand console unknown`。空はpureを意味する）を標準エラー出力に表示します。

```bash
onionc --effects MyProgram.on
```

### `-g:none`

ローカル変数の名前を省いて、クラスファイルを小さくします。デバッガはソースを1行ずつ進められますが、
変数の値は表示できません。

```bash
onionc -g:none MyProgram.on
```

### `--print-classpath`

コンパイルしたクラスを実行するための classpath を表示し、何もコンパイルせずに終了します。
標準出力に1行で、プラットフォームのパス区切り文字（`:`、Windows では `;`）で区切って
出力します。並びは次の順で、同じエントリは1回だけです。

1. 出力ディレクトリ: `-d` の値。指定がなければ `.`（`onionc` がクラスを書き出す場所）
2. `-classpath` を指定した場合は、そのエントリ
3. 指定したファイルの `//> using dep` ディレクティブが解決する jar（推移的依存を含む。
   後述の「依存ライブラリ」を参照）

ディレクティブはコンパイル時とまったく同じように、同じキャッシュを通して解決されるので、
後で問い合わせても追加のコストはかかりません。ダウンロードの進捗とエラーは標準エラー出力に
出ます。ディレクティブの誤りや読めないファイルがあると、classpath を出力せずに
0 以外で終了します。

```bash
onionc -d out Main.on
java -cp "$(onionc --print-classpath -d out Main.on)" Main
```

## 依存ライブラリ（`//> using dep`）

`onionc` は、コンパイルするファイルの `//> using dep` と `//> using repository`
ディレクティブを、[スクリプトランナー](script-runner.md)とまったく同じように読み取ります。
パーサー、厳密バージョンの規則、リゾルバー、classpath キャッシュはすべて共通です。
解決された jar（推移的依存を含む）は、`-classpath` の指定の後ろに追加されて
コンパイル時の classpath に載ります。

```onion
//> using dep "com.google.code.gson:gson:2.11.0"

import { com.google.gson.Gson }

class ToJson {
public:
  static def of(value: Object): String { return new Gson().toJson(value) }
}
```

```bash
onionc -d out ToJson.on
```

複数のファイルを一緒にコンパイルすると、それぞれのディレクティブは**和集合**になります。
どれか1つのファイルが宣言したライブラリはすべてのファイルの classpath に載り、
リポジトリはファイルと行の順に検索されます。同じモジュールを2つのバージョンで宣言すると、
1つのファイル内でも2つのファイルにまたがっていてもエラーになり、エラーは両方のファイルを
示します。ディレクティブのエラーがあると、`onionc` は何もコンパイルせずに止まります。

`onionc` はコンパイルするだけです。クラスを実行するには、同じ jar を `java` の
classpath に載せる必要があります。[`--print-classpath`](#--print-classpath) がその
classpath を表示します。[プロジェクト](project-cli.md)（`onion run`）や
スクリプトランナーなら自動で載せてくれます。

## 例

### 基本的なコンパイル

1つのファイルをコンパイルします。

```bash
onionc Hello.on
```

クラスファイルはカレントディレクトリに書き出されます。`class Hello` を宣言したファイルからは
`Hello.class` が、クラスの外に文を書いたファイルからは `HelloMain.class` ができます。

### 複数ファイルのコンパイル

複数のソースファイルを同時にコンパイルします。

```bash
onionc Person.on Employee.on Manager.on
```

### 出力ディレクトリの指定

出力を整理します。

```bash
onionc -d out/classes src/Main.on src/Utils.on
```

クラスファイルは `out/classes/` に出力されます。

### クラスパス付きのコンパイル

外部ライブラリを参照します。

```bash
onionc -classpath lib/gson-2.8.jar:lib/commons-lang.jar \
       src/JsonParser.on
```

### 完全な例

```bash
onionc \
  -d build/classes \
  -classpath lib/external.jar \
  -encoding UTF-8 \
  -maxErrorReport 20 \
  src/*.on
```

## コンパイル後の実行

コンパイル後は、Javaで実行します。実行には `onion.jar` が必要です。Onion をインストールした
ディレクトリにあります。Windows では `:` の代わりに `;` と書きます。

```bash
# コンパイル
onionc -d build Main.on

# Javaで実行
java -cp "/path/to/onion.jar:build" Main
```

`java -jar` で動くJARを1つにまとめて配るには、[プロジェクト](project-cli.md)にして
`onion package` を使います。ライブラリと Onion のランタイムもJARに入ります。

## モジュール構成

OnionはJavaと同様のモジュール名（パッケージ）を使用します。

**MyClass.on:**
```onion
module com.example.myapp

class MyClass {
  public:
    static def main(args: String[]): void {
      println("Hello")
    }
}
```

コンパイル:
```bash
onionc -d build MyClass.on
```

出力:
```
build/com/example/myapp/MyClass.class
```

実行:
```bash
java -cp "/path/to/onion.jar:build" com.example.myapp.MyClass
```

## コンパイルエラー

エラーには、ファイル名、行、列、コードと、ソースのその行が出ます。多くの場合、ヒントも付きます。

```text
$ onionc BadProgram.on
BadProgram.on:5:18: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  5 |     val n: Int = "a"
    |                  ~~~
BadProgram.on:6:13: [E0002] local variable count is not found.
  hint: `count` is a function. Call it with its arguments, or use it where a function type is written: `val f: A -> B = count`, `xs.map(count)`.
  6 |     println(count)
    |             ~~~~~
BadProgram.on:7:13: [E0005] a method applicable for P.getValue() is not found. Check spelling and argument types.
  7 |     new P().getValue()
    |             ~~~~~~~~~~
3 errors. Start with the first one.
```

`onion explain E0000` は、そのコードを例とともに説明します。
[エラーコード](../reference/error-codes.md)も参照してください。

## インクリメンタルコンパイル

`onionc` は指定したファイルを毎回すべてコンパイルします。大規模プロジェクトでは以下を検討してください。

1. [プロジェクト](project-cli.md)にする。`onion build` がソースとライブラリを自分で見つけます
2. [後で説明するように](#分割コンパイルとリンク)、部分ごとにコンパイルする

## ビルドツールとの統合

### Makefileの例

```makefile
SRC_DIR = src
OUT_DIR = build/classes
SOURCES = $(wildcard $(SRC_DIR)/*.on)

all: compile

compile:
	mkdir -p $(OUT_DIR)
	onionc -d $(OUT_DIR) $(SOURCES)

clean:
	rm -rf $(OUT_DIR)

run: compile
	java -cp "/path/to/onion.jar:$(OUT_DIR)" Main
```

### シェルスクリプトの例

```bash
#!/bin/bash

SRC_DIR="src"
OUT_DIR="build/classes"
LIBRARY="lib/gson-2.11.0.jar"
ONION_JAR="/path/to/onion.jar"

mkdir -p "$OUT_DIR"

echo "Compiling Onion sources..."
onionc -d "$OUT_DIR" -classpath "$LIBRARY" "$SRC_DIR"/*.on

if [ $? -eq 0 ]; then
    echo "Compilation successful"
    echo "Running program..."
    java -cp "$ONION_JAR:$OUT_DIR:$LIBRARY" Main
else
    echo "Compilation failed"
    exit 1
fi
```

## コンパイラ出力

### 成功時のコンパイル

通常、成功時は何も出力されません。

```bash
$ onionc Hello.on
$ ls
HelloMain.class  Hello.on
```

### コンパイルエラー

エラーと警告は標準エラー出力に書き出され、終了コードは0以外になります。エラーがあると、
クラスファイルは書き出されません。

## 分割コンパイルとリンク

Onion のユニットは独立してコンパイルでき、クラスパスを介してロード時にリンクされます
——すべてのソースを 1 回の `onionc` 呼び出しに含める必要はありません。ライブラリを先に
コンパイルし、生成された `.class` に対してクライアントをコンパイルします。

```bash
# ライブラリを先にコンパイル
onionc -d out/lib greeter/Greeter.on

# ライブラリ出力をクラスパスに置いてクライアントをコンパイル
onionc -d out/app -classpath out/lib app/Main.on

# リンクは JVM の仕事——全出力ディレクトリ（と onion.jar）をクラスパスに
java -cp onion.jar:out/lib:out/app Main   # => Hello, Onion
```

クラス・インターフェース・レコード・enum・継承・静的メンバ、**そしてジェネリック型**が
ユニット境界を越えられます。`onionc` が `.class` に JVM ジェネリックシグネチャを書き込むため、
ジェネリック型は型パラメータを保持します（別ユニットの `new Container[String](x)` が解決）。

ユニットは依存順にコンパイルします（参照先を先にコンパイル）。インクリメンタルビルドの
キャッシュは無いため、ユニットの公開 API が変わったら依存側を再コンパイルしてください。

## 次のステップ

- [スクリプトランナー](script-runner.md) - Onionスクリプトを直接実行
- [REPLシェル](repl.md) - 対話型プログラミング
- [ソースからビルド](../contributing/building.md) - コンパイラをビルド
