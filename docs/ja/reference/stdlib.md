# 標準ライブラリ

Onionの標準ライブラリは、一般的な機能のための組み込みモジュールとインターフェースで構成されています。

## モジュール一覧

| 領域 | モジュール |
|------|-----------|
| **I/O・システム** | `IO`（コンソール）, `Terminal`（質問・色・進み具合）, `Files`（ファイル・パス）, `FileResource`（`file"…"`リテラル）, `Resources`（`file"…"`/`http"…"`/`re"…"`リテラルを非修飾関数として支える）, `System`, `Proc`（サブプロセス）, `Args`（CLI）, `Cli`（auto-CLI ランタイム） |
| **ネットワーク** | `Http`（HTTPクライアント）, `Url`（アドレスの部品）, `HttpResource`（`http"…"`リテラル）, `Net`（TCPソケット）, `Server`（HTTPサーバ）, `WebApi`（SPA向けの型付きJSON API）, `Sessions`（ログイン中のユーザー）, `RateLimit`（試行回数の制限）, `Mail`（メールの送信） |
| **データストア** | `Db`（JDBC経由のSQL） |
| **アーカイブ** | `Archive`（zip・tar・gzip） |
| **並行処理** | `Future`, `Concurrent`（プール・繰り返し・カウンタ・ロック・チャネル）, `Cron`（決まった時刻の実行） |
| **コレクション** | [コレクションのメソッド](#コレクションのメソッド一覧)（map/filter/fold, chunked/windowed, sumBy/maxBy）, [`Iterable` のメソッド](#iterable-のメソッド), [`Map` のメソッド](#map-のメソッド), [`Set` のメソッド](#set-のメソッド), [`Lazy`](#lazy)（1つずつ計算する値）, `Range`（`a..b`/`a..<b`リテラルの型）、`Pair`（型を持つ2つの値） |
| **テキスト** | `Strings`（大小文字・分割・パディング・パース）, `Text`（wrap/indent/table）, `Regex`, `SemVer`（バージョン番号） |
| **数値** | [数値のメソッド](#number-methods)（`n.abs()`、`d.round(2)`）, `Math`, `OnionMath`（双曲線関数, `clamp`, `hypot`）, `Stats`（sum/average/median/stddev）, `Format`（桁区切り・bytes・duration） |
| **データ形式** | `Json`, `Yaml`, `Toml`, `Xml`, `Csv`, `Config`（ドット記法での設定値アクセス） |
| **エンコード** | `Codec`（base64/hex/url）, `Hash`（md5/sha256/…） |
| **関数型** | `Option`, `Result`, `Future`, `Outcome`・`Defect`（外部データの読み取り） |
| **位置情報** | `Origin`（値がどのテキストのどこから来たか） |
| **境界** | `Shape`・`Shapes`（テキスト↔型付き値）, `Scalars`, `Lossless`・`Residue`（ロスレスshapeの往復変換レンズ） |
| **日時・乱数** | `DateTime`, `Rand`（choice/shuffle/sample/uuid） |
| **テスト・計測** | `Assert`, `Timing`, `Bench` |
| **ログ** | `Log`（レベル・時刻つき、テキストまたは JSON の行） |

ほとんどのヘルパーは静的な `Module::` 呼び出しだけでなくメソッドチェインでも書けます——
コレクション（`list.filter { ... }.map { ... }`, `m.mapValues { ... }`）、文字列
（`"s".capitalize()`）、ハッシュ・エンコード（`"pw".sha256()`, `"x".base64Encode()`）、
テキスト整形（`text.wrap(40)`）、数値集計（`nums.sum()`, `nums.average()`）、数値フォーマット
（`(1536L).bytes()`, `(21L).ordinal()`）。

## IO モジュール

コンソール入出力操作。

標準入力は、パイプやファイルのときはどの JDK でも UTF-8 としてデコードします。Windows の
コンソールはそのコードページでデコードします（[コンソールの文字コード](../getting-started/installation.md)を参照）。

### IO::println

標準出力に改行付きで出力：

```onion
IO::println("Hello, World!")
IO::println("値: " + value)
IO::println()                          // 空行
```

### IO::print

改行なしで出力：

```onion
IO::print("名前を入力: ")
val name: String = IO::readln()
```

### IO::readln

ユーザーから1行の入力を読み取り：

```onion
val name: String = IO::readln("名前は？ ")
IO::println("こんにちは、" + name)
```

`IO::input(prompt)` はこの名前で直接呼び出せる同じ操作 -- `readln(prompt)` は
内部で `input` を呼び出す実装：

```onion
val name: String = IO::input("名前は？ ")
```

### IO::readLine

標準入力から1行読み取り、入力の終端では `null` を返す。プロンプトなしの
`IO::readln()` はこのメソッドの別名：

```onion
val line: String? = IO::readLine()
```

### IO::readAll

残りの標準入力全体を1つの文字列として読み取り：

```onion
val everything: String = IO::readAll()
```

### フォーマット出力

```onion
IO::printf("%s is %d\n", "age", 30)
val s: String = IO::format("%.2f", 3.14159)
```

### エラー出力（stderr）

```onion
IO::eprint("warning: ")
IO::eprintln("disk almost full")
IO::eprintf("failed after %d retries\n", 3)
```

### 型安全な入力

1行を指定の型として読み取ってパースし、不正な入力なら例外を投げる。各メソッドには
先にプロンプトを表示するオーバーロードがある：

```onion
val age: Int = IO::readInt("Age: ")
val price: Long = IO::readLong("Price: ")
val ratio: Double = IO::readDouble("Ratio: ")
val ok: Boolean = IO::readBoolean("Continue? ")  // true/yes/1、false/no/0 を受け付け
```

### 安全な入力

上記の型安全な読み取りと同様だが、不正な入力や入力終端では例外を投げず
`null` を返す：

```onion
val n: Int? = IO::tryReadInt("N: ")
val d: Double? = IO::tryReadDouble("D: ")
val l: Long? = IO::tryReadLong("L: ")
```

### 行単位の入出力

```onion
val lines: List[String] = IO::readLines()  // 入力の終端まで読み取り
IO::eachLine { line -> IO::println(line) } // 残りの各行にコールバックを適用
IO::printLines(["a", "b", "c"])            // 1項目1行で出力
IO::printAll("a", "b", "c")                // printLines の可変長引数版
```

### ユーティリティ

```onion
IO::flush()    // 標準出力をフラッシュ
IO::newline()  // 空行を出力
IO::clear()    // ターミナル画面をクリア（ANSIエスケープコード）
```

## Terminal モジュール

実行した人とやり取りするコマンドのためのモジュールです。質問、色、進み具合の表示があります（`onion.Terminal`）。

```onion
val name = Terminal::ask("Project name?", "demo")            // 何も入力しなければ "demo"
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }   // Int。整数になるまで聞き直す
val plan = Terminal::choose("Which plan?", ["free", "pro"])  // 番号でも文字でも選べる
if Terminal::confirm("Delete 3 files?", false) { println("deleted") }
val key = Terminal::password("API key?")                     // 入力は画面に出ない
```

| 質問 | 返るもの |
|---|---|
| `Terminal::ask(q)` | 空でない文字列 |
| `Terminal::ask(q, preset)` | 入力した文字列。なければ `preset` |
| `Terminal::ask(q) { s -> ... }` | ブロックが返した値。`null` か `IllegalArgumentException` なら聞き直します |
| `Terminal::confirm(q)`、`Terminal::confirm(q, preset)` | `Boolean`。`y`/`yes`/`n`/`no` で答えます |
| `Terminal::choose(q, choices)`、`Terminal::choose(q, choices) { c -> label }` | 選択肢の1つ |
| `Terminal::password(q)` | 入力したままの文字列 |

- 質問と進み具合は標準エラーに出ます。`tool > out.txt` で残るのは結果だけです。
- パイプからも答えられます（`yes | tool`）。入力が終わったとき、`preset` のある質問は `preset` になります。
  ほかの質問は `UncheckedIOException` を投げます。
- `Terminal::isInteractive()` は、入力か出力がパイプやファイルなら false です。

### 色

```onion
println(Terminal::green("ok") + " " + Terminal::bold("3 files") + " " + Terminal::gray("(1.2 s)"))
println(Text::table([[Terminal::red("failed"), "2"], [Terminal::green("passed"), "40"]]))   // 色が付いても列はそろう
```

- `Terminal::red`、`Terminal::green`、`Terminal::yellow`、`Terminal::blue`、`Terminal::magenta`、`Terminal::cyan`、
  `Terminal::gray`、`Terminal::bold`、`Terminal::dim`、`Terminal::underline` は、どんな値も受け取り、`String` を返します。
- 色が付くのは端末だけです。`NO_COLOR=1` で消え、`FORCE_COLOR=1` でパイプにも付きます。
- `Terminal::useColor(false)` は、自作の `--no-color` のようなフラグに使います。`Terminal::useColor(null)` で、環境に
  従う動作に戻ります。今の状態は `Terminal::usesColor()` で分かります。
- `Terminal::plain(text)` は、文字列から色を取り除きます。

### 進み具合

```onion
val files = ["a.txt", "b.txt"]
Terminal::progress("Copying", files) { f -> Thread::sleep(10L) }

try (val bar = Terminal::progress("Fetching", files.size)) {
  files.parallelMap(8) { f -> bar.step(); f.length() }
  bar.println("all fetched")              // バーの上に1行出す
}
```

`Terminal::progress` は、残り時間の付いたバーを表示します。CIのように端末がなければ、何も表示しません。`step()` と
`step(n)` は、複数のスレッドから呼べます。`done()` は、ここまでの件数です。

## Math モジュール

Javaの`Math`クラス経由の数学演算。

### Math::random

0.0から1.0の乱数を生成：

```onion
val r: Double = Math::random()
val randomInt: Int = (Math::random() * 100) as Int
```

### Math::sqrt

平方根：

```onion
val result: Double = Math::sqrt(16.0)  // 4.0
```

### Math::pow

累乗：

```onion
val result: Double = Math::pow(2.0, 3.0)  // 8.0
```

### Math::abs

絶対値：

```onion
val abs1: Int = Math::abs(-10)     // 10
val abs2: Double = Math::abs(-3.14)  // 3.14
```

### Math::max / Math::min

最大値と最小値：

```onion
val max: Int = Math::max(10, 20)    // 20
val min: Int = Math::min(10, 20)    // 10
```

### Math::floor / Math::ceil / Math::round

丸め処理：

```onion
val floor: Double = Math::floor(3.7)  // 3.0
val ceil: Double = Math::ceil(3.2)    // 4.0
val round: Long = Math::round(3.5)    // 4
```

### Math::sin / Math::cos / Math::tan

三角関数（ラジアン）：

```onion
val sine: Double = Math::sin(Math::PI / 2)    // 1.0
val cosine: Double = Math::cos(0.0)           // 1.0
val tangent: Double = Math::tan(Math::PI / 4) // 1.0
```

### Math Constants

```onion
val pi: Double = Math::PI       // 3.14159...
val e: Double = Math::E         // 2.71828...
```

## 数値のメソッド {: #number-methods }

`Int`、`Long`、`Double` は、よく使う計算をメソッドとして持ちます。続けて書けます。

```onion
(-3).abs()              // 3
(-3).sign()             // -1、0、1 のどれか
10.max(3)               // 10。min もあります
120.clamp(0, 100)       // 100。範囲の中で最も近い値
2.pow(10)               // 1024。Int のまま
255.toRadix(16)         // "ff"。逆は "ff".toInt(16)
12.gcd(18)              // 6。最大公約数
(-1).floorMod(5)        // 4。一周して戻る。-1 % 5 は -1
2.345.round(2)          // 2.35。ちょうど半分なら 0 から遠いほう
2.5.round()             // 3。Long になります
2.0.sqrt()              // 1.4142135623730951。floor、ceil、pow もあります
2.9.toInt()             // 2。toLong、toDouble もあります
0.1.toBigDecimal()      // ちょうど 0.1。Int と Long でも使えます
```

- `Int` と `Long` の `abs` と `pow` は、結果が型に収まらないと `ArithmeticException` を投げます。
- 型の違う `min` と `max` は、広いほうの型になります。`5.max(2.5)` は `Double` です。
- `-3.abs()` は `-(3.abs())` です。負の数は括弧で囲みます。
- `toInt` と `toLong` は小数部分を捨てます。型に収まらない値では `ArithmeticException` を投げます。
  `(n as Int)` は例外を投げず、最も近い値か、上位の桁を落とした値になります。
- 金額には `BigDecimal` を使います。`round(2)` の結果は 2 進の `Double` のままです。

## OnionMath モジュール

JDKの`Math`とは別の`onion.*`数値モジュールで、双曲線関数、安全な丸め・クランプ、乱数の
`Double`を提供します。範囲内の乱数の`Int`には`Rand::nextInt(min, max)`を使います。標準ライブラリの他のモジュールと同様デフォルトでインポートされるため、
明示的なインポートは不要です。

### OnionMath::sin / OnionMath::cos / OnionMath::tan / OnionMath::asin / OnionMath::acos / OnionMath::atan / OnionMath::atan2

三角関数と逆三角関数（ラジアン）：

```onion
val sine: Double = OnionMath::sin(OnionMath::PI / 2)     // 1.0
val angle: Double = OnionMath::atan2(1.0, 1.0)           // pi/4
```

### OnionMath::sinh / OnionMath::cosh / OnionMath::tanh

双曲線関数：

```onion
val h: Double = OnionMath::sinh(1.0)
```

### OnionMath::exp / OnionMath::log / OnionMath::log10

指数関数と対数関数：

```onion
val e2: Double = OnionMath::exp(1.0)     // e
val l: Double = OnionMath::log(OnionMath::E)   // 1.0
val l10: Double = OnionMath::log10(100.0)      // 2.0
```

### OnionMath::pow / OnionMath::sqrt / OnionMath::cbrt

累乗と平方根・立方根：

```onion
val cube: Double = OnionMath::pow(2.0, 3.0)  // 8.0
val root: Double = OnionMath::sqrt(16.0)     // 4.0
val croot: Double = OnionMath::cbrt(27.0)    // 3.0
```

### OnionMath::abs / OnionMath::absFloat / OnionMath::absInt / OnionMath::absLong

プリミティブ型ごとの絶対値：

```onion
val a1: Double = OnionMath::abs(-3.14)
val a2: Int = OnionMath::absInt(-10)      // 10
val a3: Long = OnionMath::absLong(-10L)   // 10
```

### OnionMath::min / OnionMath::minInt / OnionMath::minLong / OnionMath::max / OnionMath::maxInt / OnionMath::maxLong

プリミティブ型ごとの最小値・最大値：

```onion
val lo: Int = OnionMath::minInt(10, 20)   // 10
val hi: Int = OnionMath::maxInt(10, 20)   // 20
```

### OnionMath::floor / OnionMath::ceil / OnionMath::round / OnionMath::roundFloat

丸め処理：

```onion
val f: Double = OnionMath::floor(3.7)     // 3.0
val c: Double = OnionMath::ceil(3.2)      // 4.0
val r: Long = OnionMath::round(3.5)       // 4
val rf: Int = OnionMath::roundFloat(3.5f) // 4
```

### OnionMath::random

ランダムな`Double`を返します。エフェクトチェッカーは`Rand`エフェクトとして追跡します。範囲内の
ランダムな`Int`には`Rand::nextInt(min, max)`（後述）を使ってください。その`max`は含まれません。

```onion
val r: Double = OnionMath::random()          // [0.0, 1.0)
val n: Int = Rand::nextInt(1, 11)            // 1から10
```

### OnionMath::signum / OnionMath::signumFloat

数値の符号（`-1.0`、`0.0`、または`1.0`）：

```onion
val s: Double = OnionMath::signum(-5.0)   // -1.0
```

### OnionMath::toRadians / OnionMath::toDegrees

角度単位の変換：

```onion
val rad: Double = OnionMath::toRadians(180.0)  // pi
val deg: Double = OnionMath::toDegrees(OnionMath::PI)  // 180.0
```

### OnionMath::clamp / OnionMath::clampInt

値を範囲内に収める：

```onion
val c1: Double = OnionMath::clamp(15.0, 0.0, 10.0)  // 10.0
val c2: Int = OnionMath::clampInt(-5, 0, 10)        // 0
```

上下限が逆（`min > max`）のときは `IllegalArgumentException` を投げます。

### OnionMath::hypot

オーバーフロー・アンダーフローを避けた斜辺の長さ：

```onion
val h: Double = OnionMath::hypot(3.0, 4.0)  // 5.0
```

### OnionMath Constants

```onion
val pi: Double = OnionMath::PI  // 3.14159...
val e: Double = OnionMath::E    // 2.71828...
```

## Origin

テキストの中の位置です（`onion.Origin`）。エラーが、どこで起きたかを示せるようになります。

- `source` は自由なテキストです。ファイルのパス、URL、`"<stdin>"` などです。
- 行と列は1から始まります。列が `0` なら、行だけが分かっています。

```onion
import { onion.Origin; }

val o = Origin::at("access.log", 12, 5)
println(o.describe())          // access.log:12:5

val lineOnly = Origin::atLine("data.json", 4)
println(lineOnly.describe())   // data.json:4
println(lineOnly.hasColumn())  // false
```

### Origin::at / Origin::atLine / Origin::spanning

- `at(source, line, column)`: 1文字
- `atLine(source, line)`: 列のない行
- `spanning(source, line, column, span)`: `span` 文字

### origin.onLine / origin.inSource

1行ずつ読むと、位置はその行の中のものになります。`onLine` は、それをテキスト全体での行に直します。`inSource` は、別のソースに付け替えます。

```onion
Origin::at("log.txt", 1, 3).onLine(40).describe()   // log.txt:40:3
```

### origin.describe

`file:line:column` を返します。行だけが分かっているときは `file:line` です。エディタからその場所へ移動できます。`toString` も同じ結果です。

## Pair

`onion.Pair[A, B]` は、それぞれ型を持つ2つの値のレコードです。定義は `record Pair[A, B](first: A, second: B)` です。`xs.zip(ys)` は、このリストを返します。

```onion
def minMax(xs: List[Int]): Pair[Int, Int] = new Pair(xs.min(), xs.max())

val (low, high) = minMax([3, 1, 2])
println(high - low)                              // 2

foreach (name, age) in ["Ann", "Bob"].zip([30, 25]) {
  println(name + " " + (age + 1))                // Ann 31、Bob 26
}
```

2つの値にそれぞれ意味があるときは、名前を付けたレコードを宣言してください。

## Outcome と Defect

外部データを読んだ結果です。値か、読めなかった理由の**すべて**です。`Outcome[T]` は値か `Defect`（欠陥）のリストで、`isOk()` と `isBad()` でどちらかが分かります。

`Defect` は3つのことを示します。

- テキストのどこか: `origin()`。`hasOrigin()` が true のときに使えます
- 値のどこか: `path()`
- 期待したものと、実際にあったもの

```onion
import { onion.Outcome; onion.Defect; onion.Origin; }

val d = Defect::at(Origin::atLine("config.json", 4), "port", "Int", "\"http\"")
println(d.describe())     // config.json:4: port: expected Int, found "http"
println(d.hasOrigin())    // true -- config.json のどこかがわかっている

val missing = Defect::of("name", "String", "absent")
println(missing.describe())     // name: expected String, found absent
println(missing.hasOrigin())    // false -- 欠落したキーには指し示す位置が無い
```

### なぜ Result ではないのか

`Result` は最初のエラーで止まります。`Outcome` の `zip` は、レコードの3つのフィールドが間違っていれば、3つとも報告します。

```
Ok(f)   zip Ok(x)   = Ok(f(x))
Bad(d1) zip Ok(_)   = Bad(d1)
Ok(_)   zip Bad(d2) = Bad(d2)
Bad(d1) zip Bad(d2) = Bad(d1 ++ d2)     <- この型が存在する理由
```

```onion
val a: Outcome[JInteger] = Outcome::bad(Defect::of("x", "Int", "p"))
val b: Outcome[JInteger] = Outcome::bad(Defect::of("y", "Int", "q"))
println(a.zip(b) { p, q -> p + q }.defects().size)   // 1 ではなく 2
```

`bind` は最初のエラーで止まります。次の処理が前の値を使うことがあるためです。`do[Outcome]` は `bind` を使います。

### 値を取り出す

名前は `Result` と同じです。

| メソッド | `Ok` のとき | `Bad` のとき |
|---|---|---|
| `o.get()` / `o.getOrThrow()` | 値 | すべての欠陥をメッセージに入れて例外を投げる |
| `o.getOrThrow { ds -> new MyError(ds) }` | 値 | ラムダが作った例外を投げる |
| `o.getOrElse(v)` / `o.orElseGet { v }` / `o.orNull()` | 値 | `v`、または `null` |
| `o.recover { ds -> v }` | そのまま | `v` を持つ `Ok` |
| `o.forEach { v -> }` / `o.exists { v -> }` / `o.toList()` | 値を使う | 何もしない、`false`、`[]` |

### まとめて読む

`all` は、すべての値か、すべての欠陥を返します。ログファイルのように、読めた値だけでも役に立つときは、`values` と `defects` を使います。

```onion
val os: List[Outcome[JInteger]] =
  [Outcome::ok(1), Outcome::bad(Defect::of("a", "Int", "x")), Outcome::ok(3)]

println(Outcome::values(os).size)    // 2
println(Outcome::defects(os).size)   // 1
println(Outcome::all(os).isOk())     // false
```

### ネストや行単位の読み取り

`under` は、すべての欠陥のパスの前に名前を付けます。`onLine` は、1行の中の位置を、テキスト全体での行に直します。

```onion
o.under("address")     // "city" が "address.city" になる
o.onLine(40)           // 断片の1行目の defect が、ファイルの40行目になる
```

## Shape

テキストと型の付いた値との対応です（`onion.Shape`）。`Shape[T]` はテキストを `T` として読みます。多くの shape は、書き戻すこともできます。最初から学ぶには[ガイド](../guide/shapes.md)を読んでください。

```onion
import { onion.Shape; onion.Shapes; onion.Outcome; }

val r = pointShape.parse("3,4")
if r.isOk() { println(r.get()) }
println(pointShape.print(pt))
```

### 意図的に区別している2つの法則

```
L1  往復    parse(print(v)) == Ok(v)     print がある限り保証される
L2  正規化  print(parse(t)) == t         一般には成り立たない
```

2つ目の法則は、よく成り立ちません。`"007"` は正しい `Int` ですが、書き戻すと `"7"` になります。両方を満たす shape を *lossless*（情報を失わない）と呼びます。

### canPrint

`print` を使えるかどうかを返します。グループの間に `\s+` がある正規表現は、読むことしかできません。空白の書き方が何通りもあるためです。

### printable

`printable(v)` は、`v` を書き戻して同じ値として読めるかどうかを返します。既定では、すべての値が書けます。桁より長い名前のように、書けない値があるときは上書きしてください。

ビルドは、`printable` が認める値をいくつか試します。同じ値に戻らないものは **E0114** です。

### describe

`describe()` は、その shape が何を読むかを `re"\d+-\d+"` のように返します。エラーメッセージは、この名前で shape を示します。

### 成分の失敗は蓄積する

`"abc,def"` から `Int` を2つ読むと、欠陥は最初の1件だけでなく、**2件**報告されます。

### Lossless shape と lens

lossless な shape は、ファイルの値を1つ変えても、ほかのバイトをそのまま残します。`isLossless()` で、その shape が lossless かどうかが分かります。

```onion
val r   = file"app.conf".readLossless(configShape).get()
val out = r.edit { v -> v.copy(port = 9090) }.render()
// diff app.conf out  ->  1行だけ変わる
```

| 呼び出し | 結果 |
|---|---|
| `shape.parseLossless(text)` | `Lossless[T]`。値と、その周りの `Residue`（コメント、空白、キーの順序） |
| `r.value()`、`r.residue()` | その2つの部分 |
| `r.withValue(v)`、`r.edit { v -> ... }` | 値を変えたもの |
| `r.render()` | 元のテキスト。変えたところだけを書き直します |
| `shape.printLossless(value, residue)` | この2つから作るテキスト。residue は同じ shape のものに限ります |

ファイルの先頭のバイトオーダーマーク（BOM）も残ります。

`Shapes::config` と `Shapes::yaml` は、`shape name = config` と `shape name = yaml` の裏にある lossless な shape を作ります。
`Shapes::regex` と `Shapes::json` は、`shape name = re"..."` と `shape name = json` の裏にある shape を作ります。

`config` のテキストは、1 行に 1 つの `key = value` です。

- 最初の `=` で分けます。前後の空白は自由で、空行は無視します。
- `#` で始まる行はコメントです。値の後ろにコメントは書けません。`host = a.com  # main` は `host` を
  `"a.com  # main"` と読みます。
- 値の前後の空白は取り除きます。残すには二重引用符で囲みます: `name = "  padded  "`。引用符の中の
  エスケープは `\"` と `\\` だけなので、`\n` は 2 文字のままです。
- `print` が引用符を付けるのは、前後に空白があるテキストと、`"` で始まるテキストだけです。
- 閉じる `"` のない値と、中に裸の `"` がある値は `Defect` です。

### 構造化 JSON と JSON Schema

json の shape の成分には、次のものを使えます。

- スカラー（単独の値）、enum、`java.time` の値、`BigDecimal`、`BigInteger`、`UUID`、`URI`
- json の shape を宣言したレコード
- これらの `List[T]`、`Set[T]`、`Map[String, T]`。`Set` は文書では配列です。同じ値が2回出ても1つに数えます
- これらすべての `T?`。キーがなくても、`null` でもかまいません

内側の欠陥には、`actions[2].owner` のようなパスが付きます。

`jsonSchema()` は、json の shape の JSON Schema をテキストで返します。LLM の構造化出力にそのまま使えます。オブジェクトは余分なキーを認めません。`required` には、`T?` でも既定値付きでもない成分が並びます。

```onion
val schema = Json::parse(summaryShape.jsonSchema())   // リクエスト本文に埋め込む
```

- `hasJsonSchema()` は、json の shape でだけ true です。ほかの shape の `jsonSchema()` は
  `UnsupportedOperationException` を投げます。
- `shape.describe("owner", "Who does it")` は、1つの成分の説明をスキーマに加えます。shape にない名前は
  `IllegalArgumentException` です。
- `Shapes::ofClass(type)` は、クラスが宣言した shape か、enum や日付などの組み込みの shape を返します。
- `Shapes::json(names, tags, nested, build, explode)` は、レコードなしで shape を作ります。コンパイラが使うものです。

### コンビネータ

| 呼び出し | 結果 |
|---|---|
| `shape.eachLine(text)` | 読めた行も読めなかった行も、1行ごとに `Outcome[T]`。`Outcome::values` と `Outcome::defects` で分けられます |
| `shape.lines()` | 1行に1つの値の `Shape[List[T]]`。1行でも読めなければ失敗です |
| `shape.sepBy(separator)` | 区切り文字で分けた値の `Shape[List[T]]`。1つでも読めなければ失敗です |
| `shape.list()` | JSON 配列の `Shape[List[T]]`。json の shape だけで使えます |
| `shape.xmap(forward, backward)` | 両方向の関数で作る、別の型の shape |
| `shape.orElse(other)` | 読めなければ `other` で読みます。書くときはこの shape を使います |

## Scalars モジュール

数値と真偽値を厳密に読みます（`onion.Scalars`）。`from re"..."` と `shape` から Onion が作るパーサーも、これを使います。

### なぜ `Boolean::parseBoolean` ではないのか

`Boolean::parseBoolean` は、`"true"` 以外のすべてを `false` にします。`"yes"` も `"1"` も同じです。`Scalars::toBoolean` は例外を投げます。

```onion
Scalars::toBoolean("TRUE")     // true
Scalars::toBoolean("false")    // false
Scalars::toBoolean("yes")      // IllegalArgumentException が発生
Scalars::isBoolean("yes")      // false -- toBoolean を呼ぶ前に確認できる
```

### Scalars::read

タグが示す型としてテキストを読みます。タグは `String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short`、`Byte` です。読めないテキストは、例外ではなく `Defect` になります。

```onion
import { onion.Scalars; onion.Outcome; }

val port: Outcome[Object] = Scalars::read("Int", "8080", null, "port")
println(port.get())                                    // 8080

val bad: Outcome[Object] = Scalars::read("Int", "http", null, "port")
println(bad.defects().get(0).describe())                // port: expected Int, found http
```

3つ目の引数はテキストの `Origin` か `null` です。4つ目は、欠陥が示すパスです。

### Scalars::coerce

`Json` や `Yaml` などで既に読んだ値に、同じことをします。種類の違う値は欠陥になります。

```onion
Scalars::coerce("Int", 8080, null, "port")        // Outcome::ok(8080)
Scalars::coerce("Int", "8080", null, "port")      // Outcome::ok(8080) -- 数値文字列も読める
Scalars::coerce("Int", [1, 2], null, "port")      // defect: expected Int, found an array
```

### Scalars::isStrictDecimal と Scalars::integral

`read` と `coerce` の土台になっている 2 つの検査です。

```onion
Scalars::isStrictDecimal("1.5e3")   // true: 符号、数字、小数部、指数部
Scalars::isStrictDecimal("NaN")     // false。"Infinity"、"1.5f"、"0x1p3" も同じです
Scalars::integral(42, 0L, 255L)     // 42
Scalars::integral(42.5, 0L, 255L)   // null: 整数ではありません
Scalars::integral(300, 0L, 255L)    // null: 範囲の外です
```

- `isStrictDecimal(text)`: 通常の 10 進数か指数表記の数なら true です。`null` は false です。
- `integral(n, min, max)`: `n` が `[min, max]` に収まる整数なら `Long` として返します。
  そうでなければ `null` です。数が桁あふれや切り捨てで別の数になることはありません。

## 関数インターフェース

ラムダとクロージャのための組み込み関数型です。矢印で書きます。`Int -> Int`、`(Int, Int) -> Int`、`() -> Int` です。nullable にするときは `(Int -> Int)?` と書きます。Java から見える実体は `onion.Function0` から `Function10` のインターフェースです。`f.call(args)`の代わりに`f(args)`として呼び出せます。

### Function0

パラメータなしの関数：

```onion
val func: () -> Int = () -> { return 42; }
val result: Int = func()
```

### Function1

1パラメータの関数：

```onion
val double: Int -> Int = (x: Int) -> { return x * 2; }
val result: Int = double(5)
```

### Function2

2パラメータの関数：

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val result: Int = add(3, 7)
```

### Function3 から Function10 まで

3〜10パラメータの関数も同じパターンです。

## ラッパークラス

プリミティブ型に対応する Java のクラスです。名前は `J` で始まります。

### JInteger

Integer操作:

```onion
val i: Int = JInteger::parseInt("42")
val s: String = JInteger::toString(42)
val max: Int = JInteger::MAX_VALUE
val min: Int = JInteger::MIN_VALUE
```

### JLong

Long操作:

```onion
val l: Long = JLong::parseLong("1234567890")
val s: String = JLong::toString(1234567890L)
```

### JDouble

Double操作:

```onion
val d: Double = JDouble::parseDouble("3.14")
val s: String = JDouble::toString(3.14)
```

### JBoolean

Boolean操作:

```onion
val b: Boolean = JBoolean::parseBoolean("true")
val s: String = JBoolean::toString(true)
```

## よく使うJavaクラス

よく使われるJava標準ライブラリのクラス。

### String

文字列操作（自動的に利用可能）:

```onion
val text: String = "Hello, World!"
val upper: String = text.toUpperCase()
val lower: String = text.toLowerCase()
val length: Int = text.length()
val sub: String = text.substring(0, 5)
val contains: Boolean = text.contains("World")
val starts: Boolean = text.startsWith("Hello")
val ends: Boolean = text.endsWith("!")
val first: Char = text[0]            // その位置の文字
foreach c in text { print(c) }       // 1文字ずつ取り出す
```

### StringBuilder

効率的な文字列構築:

```onion
import { java.lang.StringBuilder; }

val builder: StringBuilder = new StringBuilder()
builder.append("Hello")
builder.append(" ")
builder.append("World")
val result: String = builder.toString()
```

### ArrayList

動的配列:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]
list.add("First")
list << "Second"  // <<演算子を使用
val size: Int = list.size()
val item: Object = list.get(0)
list.remove(0)
val empty: Boolean = list.isEmpty()
```

### HashMap

キーバリューマップ:

```onion
import { java.util.HashMap; }

val map: HashMap[String, String] = new HashMap[String, String]
map.put("key1", "value1")
map.put("key2", "value2")
val value: Object = map.get("key1")
val has: Boolean = map.containsKey("key1")
val size: Int = map.size()
```

### File

ファイル操作:

```onion
import { java.io.File; }

val file: File = new File("data.txt")
val exists: Boolean = file.exists()
val isFile: Boolean = file.isFile()
val isDir: Boolean = file.isDirectory()
val name: String = file.getName()
val path: String = file.getPath()
val length: Long = file.length()
```

### BufferedReader

テキストの読み取り:

```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

val reader: BufferedReader = new BufferedReader(
  new FileReader("file.txt")
)

var line: String? = null
while (line = reader.readLine()) != null {
  IO::println(line)
}

reader.close()
```

### BufferedWriter

テキストの書き込み:

```onion
import {
  java.io.BufferedWriter;
  java.io.FileWriter;
}

val writer: BufferedWriter = new BufferedWriter(
  new FileWriter("output.txt")
)

writer.write("Hello, World!")
writer.newLine()
writer.close()
```

## Rand モジュール

`onion.Rand`による乱数生成ユーティリティ。

### Rand::nextInt / nextLong / nextDouble / nextBoolean

乱数を生成：

```onion
val randomInt: Int = Rand::nextInt()            // ランダムなInt
val randomLong: Long = Rand::nextLong()         // ランダムなLong
val randomDouble: Double = Rand::nextDouble()   // 0.0から1.0
val randomBool: Boolean = Rand::nextBoolean()   // ランダムなBoolean
```

### Rand::nextInt（範囲指定）

範囲内の乱数整数を生成：

```onion
val dice: Int = Rand::nextInt(6) + 1      // 1から6
val percent: Int = Rand::nextInt(100)     // 0から99
val d20: Int = Rand::nextInt(1, 21)       // 1から20（min, 排他的max）
```

`max`は含まれません。`a..<b`、Javaの`ThreadLocalRandom`、Kotlinの`Random.nextInt(from, until)`と
同じです。そのため`Rand::nextInt(0, xs.size)`は`xs`の有効な添字になります。
`max`を含んでいた`OnionMath`の`randomInt`は削除されました（`docs/ja/migration/pre-1.0.md`を参照）。

### Rand::nextLong（範囲指定）

範囲内の乱数longを生成：

```onion
val bigId: Long = Rand::nextLong(1000000L)   // 0から999999
```

### Rand::nextDouble（範囲指定）

```onion
val small: Double = Rand::nextDouble(10.0)         // 0.0から10.0
val ranged: Double = Rand::nextDouble(1.0, 2.0)    // 1.0から2.0
```

### Rand::choice

リストからランダムに1要素を選ぶ：

```onion
val colors: List[String] = ["red", "green", "blue"]
val picked: String = Rand::choice(colors)
```

### Rand::shuffle

順序を混ぜたリストのコピーを返します:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list.add("A")
list.add("B")
list.add("C")
val shuffled: List[String] = Rand::shuffle(list)  // 元のリストは変わりません
```

### Rand::sample

リストから重複なくn個の要素をランダムに選ぶ：

```onion
val deck: List[String] = ["A", "B", "C", "D", "E"]
val hand: List[String] = Rand::sample(deck, 3)   // 重複しない3枚
```

`choice`、`shuffle`、`sample` は、最後の引数に `java.util.Random` を取れます。種が同じなら、毎回同じ選び方になります。

```onion
val random = new java.util.Random(42L)
val order = Rand::shuffle(["A", "B", "C"], random)
```

### Rand::uuid

ランダムなUUID文字列を生成：

```onion
val id: String = Rand::uuid()   // 例: "3fa85f64-5717-4562-b3fc-2c963f66afa6"
```

### Rand::token

パスワード再設定のリンクや API キーのために、推測できない秘密のテキストを作ります:

```onion
val token: String = Rand::token()      // 43文字。URL にそのまま使えます。乱数は256ビットです
val short: String = Rand::token(16)    // 16バイトの乱数から作ります。これが下限です
```

## Assert モジュール

`onion.Assert`によるテストアサーション。失敗時に`AssertionError`をスロー。

### 基本アサーション

```onion
Assert::isTrue(x > 0)
Assert::isFalse(list.isEmpty())
Assert::equals(expected, actual)
Assert::notEquals(a, b)
```

いずれも最後の引数にカスタムの失敗メッセージを渡すオーバーロードがある：

```onion
Assert::isTrue(x > 0, "xは正の値である必要があります")
Assert::isFalse(hasErrors, "エラーがあってはいけません")
Assert::equals(expected, actual, "expectedとactualが一致していません")
Assert::notEquals(a, b, "aとbが異なっている必要があります")
```

複数行の文字列を `Assert::equals` で比べると、違う行が表示されます。

```text
The texts differ from line 4 on (- expected, + actual):
    ...
    b
    c
  - d
  + D
    e
```

### Nullアサーション

```onion
Assert::notNull(result)
Assert::isNull(errorMessage)
```

こちらもカスタムの失敗メッセージを渡せる：

```onion
Assert::notNull(result, "resultはnullであってはいけません")
Assert::isNull(errorMessage, "errorMessageはnullである必要があります")
```

### 明示的な失敗

```onion
if invalidState {
  Assert::fail("ここに到達すべきではない")
}
```

## Bench モジュール

`onion.Bench` は、小さな処理にかかる時間を測ります。

```onion
val words = "the quick brown fox".split(" ").toList
val bench = new Bench()                               // 1つにつき約1秒。短くするなら new Bench(200L)
val joined = bench.measure("join") { words.join(",") }  // 1行表示します
bench.measure("fold") { words.fold("") { a, b -> a + "," + b } }
bench.compare()                                       // 速い順に並べます
println(joined.nanos() < 1.0e6)
```

- `measure(名前) { ... }` は、JVM がコンパイルし終えるまでブロックを動かし、その後 20 回に分けて測り、真ん中の値を使います。
- 戻り値は `Bench.Measured` です。`name()`、1回の時間 `nanos()`、ばらつき `spread()`（0.02 は ±2%）、
  使ったメモリ `bytes()`（JVM が教えないときは -1）、回数 `runs()` があります。`results()` は全部を返します。
- `Bench::time(1240.0)` は `"1.24 µs"` です。
- ブロックの最後は、求めた値にしてください。

## Timing モジュール

`onion.Timing`による時間計測ユーティリティ。

### 現在時刻の取得

```onion
val startNanos: Long = Timing::nanos()     // 高精度 (System.nanoTime)
val startMillis: Long = Timing::millis()   // 壁時計 (System.currentTimeMillis)
```

### 経過時間の計測

```onion
val start: Long = Timing::nanos()
// ... 何らかの処理 ...
val elapsedNs: Long = Timing::elapsedNanos(start)      // ナノ秒での経過時間
val elapsedMs: Double = Timing::elapsedMs(start)       // ミリ秒での経過時間（サブミリ秒精度のdouble）
val elapsedMillis: Long = Timing::elapsedMillis(start) // Timing::millis()起点のミリ秒での経過時間
```

### 時間のフォーマット

```onion
val nanos: Long = 1234567890L
val formatted: String = Timing::formatNanos(nanos)   // "1.23s"
// 出力形式: "123ns", "45.67us", "12.34ms", "1.23s"

val millis: Long = 125000L
val formattedMs: String = Timing::formatMillis(millis)  // "2m5s"
// 出力形式: "500ms", "1.23s", "2m30s"
```

### スリープ

```onion
Timing::sleep(1000L)        // 1000ミリ秒スリープ
Timing::sleepNanos(500000L) // 500,000ナノ秒スリープ
```

0 以下の時間を渡すと、待たずにすぐ戻ります。そのため、期限を過ぎた後に `Timing::sleep(deadline - Timing::millis())` を呼んでも安全です。

**Java 21 以降では、`Future::async` のタスクごとに仮想スレッドを使います。** 数万のタスクが同時に
待てます。タスクの中から、自分が始めた別のタスクを `await` しても構いません。

- Java 21 より前では、コアの数ほどのスレッドをタスクが共有します。その場合は、互いに待つタスクを
  少なくするか、`Concurrent::pool` を使ってください。
- `ONION_JAVA_OPTS=-Donion.future.virtualThreads=false` で、共有スレッドに戻せます。
- `Future::delay` は、どのバージョンでも待つ間スレッドを使いません。

### 関数実行時間の計測

```onion
// 実行時間を計測して表示し、結果を返す
val result: Int = Timing::measure { expensiveOperation() }
// 出力: "Elapsed: 123.45ms"
val result2: Int = Timing::measure("task") { expensiveOperation() }
// 出力: "task: 123.45ms"

// 戻り値のない関数版
Timing::measureVoid { expensiveOperation() }
// 出力: "Elapsed: 123.45ms"
Timing::measureVoid("task") { expensiveOperation() }
// 出力: "task: 123.45ms"

// 表示なしで実行時間（ナノ秒）を取得
val timeNanos: Long = Timing::time { expensiveOperation() }
```

## Log モジュール

時刻とレベルのついたログを標準エラーに書きます（`onion.Log`）。

```onion
Log::info("listening", ["port": 8080])
Log::warn("slow answer", ["ms": 1240, "path": path])
Log::error("could not save " + id, e)      // スタックトレースが続く
Log::debug("cache: " + cache)              // 指定しない限り表示されない
```

```text
2026-12-22T09:25:23.120+09:00 INFO  listening port=8080
```

どのレベルも、メッセージだけ、またはメッセージとフィールドの `Map` を受け取ります。`warn` と
`error` は例外も受け取ります。`error` にはフィールドと例外を一緒に渡せます。

何を表示するかは環境変数で決まるので、プログラムを変える必要はありません。

| 変数 | 値 | 既定値 |
|---|---|---|
| `ONION_LOG` | `debug`、`info`、`warn`、`error`、`off` | `info` |
| `ONION_LOG_FORMAT` | `text`、`json`（1行に1オブジェクト） | `text` |

- `Log::setLevel("debug")` と `Log::setFormat("json")` は、同じことをプログラムから指定します。環境変数より優先されます。
- `Log::isEnabled("debug")` は、その行が表示されるかどうかを返します。重い処理を省くときに使います。
- メッセージやフィールドの改行は `\n` と書かれます。外から来た文字列でログの行を偽造できません。
- JSON の行自体のキーは `time`、`level`、`message`、`error` です。同じ名前のフィールドは
  `field.<名前>` と書かれます。

## Option モジュール

`onion.Option`で提供。

- `Option::some(value)` / `Option::none()` / `Option::of(value)`。null は `None` になるので、`String?` の `s` から `Option::of(s)` で `Option[String]` ができます
- `opt.isDefined()` / `opt.isEmpty()` / `opt.get()` — `get()` は `None` の場合 `NoSuchElementException` を投げる
- `opt.getOrElse(defaultValue)` / `opt.orElseGet(() -> default)` / `opt.orNull()`
- `opt.orElseThrow()` / `opt.orElseThrow(() -> customException)` / `opt.getOrThrow()`
- `opt.toResult(error)` — 値があれば `Ok`、なければ `error` を持つ `Err`
- `opt.orElse(otherOption)`
- `opt.map(f)` / `opt.flatMap(f)` / `opt.filter(predicate)` / `opt.forEach(action)`
- `opt.contains(value)` / `opt.exists(predicate)`
- `opt.fold(() -> ifEmpty, v -> ifPresent)` — 単一の値へ畳み込む
- `opt.toList()` — 0個または1個の要素のリスト

## Result モジュール

`onion.Result`で提供。

- `Result::ok(value)` / `Result::err(error)`
- `Result::ofNullable(value, errorIfNull)`（`T?` が `Result[T, E]` になります） / `Result::trying(operation)`
- `Result::all(results)` — 全部の値を順に持つ `Ok`、または最初の `Err`: `Result::all(lines.map(parse))`
- `Result::partition(results)` — 全部の値と全部のエラー: `val (rows, problems) = Result::partition(lines.map(parse))`
- `res.isOk()` / `res.isErr()` / `res.get()` / `res.getError()` — `get()` は `Err` で、`getError()` は `Ok` で例外を投げる
- `res.map(f)` / `res.mapError(f)` / `res.flatMap(f)` / `res.toOption()`
- `res.getOrElse(default)` / `res.orElseGet(() -> default)` / `res.orNull()` / `res.errorOrNull()`
- `res.getOrThrow()` / `res.getOrThrow(e -> customException)` — エラーを（`Throwable` でなければラップして）投げる、またはマッピングした例外を投げる
- `res.forEach(action)` / `res.forEachError(action)`
- `res.fold(e -> ifErr, v -> ifOk)` — 単一の値へ畳み込む
- `res.recover(e -> value)` / `res.recoverWith(e -> otherResult)` — `Err` を回復
- `res.exists(predicate)` / `res.toList()`
- ケースでマッチ: `case o: Result.Ok` / `case e: Result.Err` とし、`o.value()` / `e.error()` は検査対象の型引数の型になる。両方のケースがそろった `match` は網羅的（[Java のネストした型にマッチする](../guide/control-flow.md#java-のネストした型にマッチする)を参照）。`Option.Some`/`Option.None`、`Outcome.Ok`/`Outcome.Bad` も同様にマッチできる。

## Future モジュール

`onion.Future`で提供。非同期計算を表現。

### Futureの作成

```onion
// 値で完了済み
val done: Future[Int] = Future::successful(42)

// 失敗で完了済み
val fail: Future[Int] = Future::failed(new RuntimeException("error"))

// バックグラウンドスレッドで非同期実行
val async: Future[String] = Future::async { compute() }

// 例外処理付きの非同期実行
val safe: Future[Int] = Future::asyncThrowing {
  riskyOperation()
}

// 遅延
val delayed: Future[Void] = Future::delay(1000L)  // 1秒
```

`Future::delay` に 0 以下の時間を渡すと、すぐに完了します。そのため、期限を過ぎた後に `Future::delay(deadline - Timing::millis())` を呼んでも安全です。

### 変換メソッド

```onion
val f: Future[Int] = Future::successful(10)

// 値を変換
f.map((x: Int) -> { return x * 2; })  // Future[Int] = 20

// 非同期操作をチェイン
f.flatMap((x: Int) -> { return Future::successful(x + 1); })

// フィルタ（述語が false なら失敗）
f.filter((x: Int) -> { return x > 0; })

// flatMap の別名（do記法が使用）
f.bind((x: Int) -> { return Future::successful(x); })
```

### エラーハンドリング

```onion
val f: Future[Int] = Future::failed(new RuntimeException("oops"))

// 値で回復
f.recover((e: Throwable) -> { return 0; })

// 別の Future で回復
f.recoverWith((e: Throwable) -> { return Future::successful(42); })

// エラーを変換
f.mapError((e: Throwable) -> { return new CustomException(e); })
```

### コールバック

```onion
val f: Future[String] = Future::async { "result" }

f.onSuccess((value: String) -> { IO::println(value); })
f.onFailure((error: Throwable) -> { IO::println(error); })
f.onComplete(
  (value: String) -> { IO::println("ok: " + value); },
  (error: Throwable) -> { IO::println("err: " + error); }
)
```

### ブロッキング操作

```onion
val f: Future[Int] = Future::successful(42)

f.await()              // ブロックして結果を取得（失敗時は例外）
f.awaitTimeout(5000L)  // タイムアウト付きでブロック（ミリ秒）
f.getOrElse(0)         // 結果を取得、失敗時はデフォルト値
```

### 制限時間

`f.timeout(limit)` は、時間内に `f` の結果が出なければ `TimeoutException` で失敗する Future です。
`awaitTimeout` と違ってブロックしないので、続けて代わりの値を決められます。

```onion
val price: Future[Int] = Future::async { askShop() }
  .timeout(duration"2s")          // timeout(2000L) のようにミリ秒でもよい
  .recover { e -> 0 }
```

処理そのものは止まりません。結果を待つのをやめるだけです。

### ステータス照会

```onion
f.isCompleted()  // 完了していれば true（成功・失敗いずれも）
f.isSuccess()    // 成功で完了していれば true
f.isFailure()    // エラーで完了していれば true
```

これらは**非ブロッキング**です——future の*現在の*状態を報告するだけなので、まだ実行中の
future は `isSuccess()` と `isFailure()` の両方が `false` を返します。結果を待ちたい場合は、
`isFailure()` をポーリングするのではなく `await()`/`getOrElse()`（あるいは
`onSuccess`/`onFailure`/`recover`）を使ってください。

### Futureの結合

```onion
val f1: Future[Int] = Future::successful(1)
val f2: Future[Int] = Future::successful(2)

// タプルのような配列へまとめる
f1.zip(f2)  // Future[List[Object]] = [1, 2]

// レース: 先に完了した方が勝つ
f1.race(f2)

// すべての完了を待つ
Future::all(f1, f2, f3)  // Future[List[Int]] = [1, 2, 3]
Future::all([f1, f2, f3])  // 同じ結果。実行時に組み立てた List[Future[T]] も渡せる

// 最初に完了したもの
Future::first(f1, f2, f3)  // List[Future[T]] も渡せます
```

### 変換

```onion
val f: Future[Int] = Future::successful(42)

f.toOption()   // Option[Int] - Some(42) または None（ブロックする）
f.toResult()   // Result[Int, Throwable]（ブロックする）
f.underlying() // 相互運用のための Java CompletableFuture

// 逆方向: Java の CompletableFuture を Future でラップする
val cf: java.util.concurrent.CompletableFuture[Int] = someJavaApi()
val wrapped: Future[Int] = Future::fromCompletableFuture(cf)
```

### Do記法サポート

Futureは順次非同期合成のためのdo記法で動作：

```onion
val result: Future[Int] = do[Future] {
  x <- Future::async { fetchA() }
  y <- Future::async { fetchB(x) }
  yield x + y
}
```

## Json モジュール

JSON のパースとシリアライズ。中間表現は Java の Map / List / scalar（String / Long / Double / Boolean / null）です。

### Json::parse / Json::stringify

```onion
val obj = Json::parse("{\"name\":\"ko\",\"age\":3}")   // Object（実体は Map）
val name = Json::getString(obj, "name")                // "ko"
val age = Json::getInt(obj, "age")                     // 3

val m = Json::object()                                  // 空の Map
m.put("x", 1)
val text = Json::stringify(m)                           // {"x":1}
val pretty = Json::stringifyPretty(m)                   // インデント付きで整形
val a = Json::array()                                   // 空の List（JSON 配列値の構築に使う）

// 非有限の Double/Float（NaN, +/-Infinity）は JSON リテラル null としてシリアライズされる
// -- JSON にはそれを表すトークンが無く、Json::parse も非有限の値を生成できないため
Json::stringify(0.0d / 0.0d)                            // "null"

// record は宣言順のコンポーネントを持つ JSON オブジェクトとしてシリアライズされる
// (ネストした record / List / Map も Map の値と同様に再帰的に処理される)
record Point(x: Int, y: Int)
Json::stringify(new Point(1, 2))                        // {"x":1,"y":2}

// Set や Java の配列も、反復順の JSON 配列になる
Json::stringify(args.toList)                            // ["a","b"]。Json::stringify(args) も同じ
```

`getString` / `getInt` / `getLong` / `getDouble` / `getFloat` / `getBoolean` / `getShort` / `getByte` でキーから型別に取得します（見つからない・型不一致のときは null）。

これらはボックス化された値を返すため、見つからない場合の null をそのまま非 null なプリミティブへ代入すると NullPointerException になります。`getStringOr` / `getIntOr` / `getLongOr` / `getDoubleOr` / `getFloatOr` / `getBooleanOr(obj, key, default)` はフォールバック値付きでプリミティブを返すので、キーが無くても NPE になりません:

```onion
val obj = Json::parse("{}")
Json::getIntOr(obj, "missing", 42)      // 42（NPE にならない）
Json::getStringOr(obj, "name", "anon")  // "anon"
```

### Json::value（ナビゲート可能なラッパー）

`Json::value(text)` は `[]` でインデックスアクセスできるラッパー値を返します。オブジェクトのキーには文字列、
配列の要素には整数でアクセスでき、値の取り出しには `asString()` / `asInt()` / `asLong()` / `asDouble()` /
`asBoolean()` を使います:

```onion
val v = Json::value(jsonText)
v["users"][0]["name"].asString()
```

キーが存在しない・添字が範囲外のときは null を保持する `Value` を返すので、途中の欠損があっても例外にはなりません
（末尾で `asString()` 等を呼ぶと `null` になります）。`isNull()` で null かどうか、`size()` で配列・オブジェクトの
要素数（それ以外は `0`）を調べられ、`raw()` で内部表現（`Map`/`List`/scalar/`null`）を直接取り出せます。
`asInt()` / `asLong()` は、小数（`3.7`）や型の範囲外の数に対して、切り捨てや桁あふれをした値ではなく `0` を返します。

`Json::parseOrNull(json)` は `Json::parse(json)` と同じですが、不正な入力に対して例外
`Json.JsonParseException` を投げる代わりに `null` を返します。パース失敗を別扱いのエラーではなく
単なる「値が無い」ケースとして扱いたいときに便利です:

```onion
val obj = Json::parseOrNull("not json")   // 例外を投げず null
```

ネスト（`[` や `{` の入れ子）は 512 段までです。それより深い入力は `Json.JsonParseException`
（"Nesting too deep"）になり、`parseOrNull` は `null` を返します。

不正入力の失敗をその場で処理したい場合、`Json.JsonParseException` は通常の `message()` に加えて
`getPosition()`（パースを諦めた位置の文字オフセット）を持っています:

```onion
try {
  Json::parse("{bad json")
} catch e: Json.JsonParseException {
  IO::println(e.message() + " at offset " + e.getPosition())
}
```

`Json::asObject(obj)` と `Json::asArray(obj)` は素の `Map`/`List` 表現に対する型安全なキャストです。
実行時の型が一致していれば `Map`/`List` にキャストした値を、そうでなければ `null` を返します。
`Json::get`・`Json::parse`・`Json::parseOrNull` が `Object` を返した後、Map/List として
イテレートしたいときに使います:

```onion
val obj = Json::parse("{\"tags\": [\"a\", \"b\"]}")
val tags = Json::asArray(Json::get(obj, "tags"))   // List。"tags" が配列でなければ null
```

## Yaml モジュール

設定ファイルで使われる YAML 1.2 を読み書きします（`onion.Yaml`）。値は `Json` と同じです。
マッピングは `LinkedHashMap`、シーケンスは `ArrayList` になり、スカラー（単独の値）は同じ Java の型になります。`Long` に収まらない整数は `BigInteger` になります。

| 読めるもの | 例 |
|---|---|
| 入れ子のマッピングとシーケンス | `services:` の下の `web:`、`- name: a` |
| かっこで書くコレクション（複数行も可） | `[a, b]`、`{x: 1}`。そのため JSON も読めます |
| ブロックテキスト | `run: \|` は改行を残し、`>` は行をつなげます。後ろの `-` と `+` も使えます |
| アンカー、エイリアス、マージ | `&base`、`*base`、`<<: *base` |
| 1つのストリームに並んだ複数の文書 | `Yaml::parseAll` |

読めないものは、データを失う代わりに、行番号付きのエラーになります。タグ（`!!str 5`、`!Ref x`）、キーに付けたアンカー、
マッピングやシーケンスのキー、2回書いたキー、スカラー1つだけの文書です。

### Yaml::parse

```onion
val data = Yaml::parse("name: Alice\nage: 30\ntags: [admin, dev]\n") as Map[String, Object]
println(data["age"])                     // 30（Long）
println(data["tags"])                    // [admin, dev]（ArrayList）
val text = Yaml::parse(Files::readText("compose.yaml"))
val same = file"compose.yaml".yaml()     // 同じことを短く書けます
```

`Yaml::parse` は1つの文書を読みます。2つ目の文書があるとエラーです。空のテキストは空のマップになります。
`Yaml::parseAll(text)` はすべての文書を `List` に読み、中身のない文書は省きます。

```onion
val manifests = Yaml::parseAll("kind: Service\n---\nkind: Deployment\n")   // マップが2つ
```

| 値 | 型 |
|---|---|
| 空、`null`、`~` | `null` |
| `true`、`false` | `Boolean` |
| `42`、`-7` | `Long` |
| `3.14`、`1e3` | `Double` |
| `"..."` | `String`。`\n` や `\u00e9` などのエスケープが使えます |
| `'...'` | `String`。そのまま読みます。`''` は `'` 1つです |
| それ以外 | `String` |

- 空白の後の `#` からはコメントです。引用符の中は違います。`a: 1 # note` は数値の1、`b: 'q # no'` は
  テキスト `q # no` です。
- キーも同じ方法で囲めます。`'a: b': 1` のキーは `a: b` です。
- YAML でないテキストは `Yaml.YamlParseException` を投げます。`getLine()` は1から始まる行番号です。
  `Yaml::parseOrNull(text)` は、代わりに `null` を返します。

```onion
try {
  Yaml::parse("no colon here")
} catch e: Yaml.YamlParseException {
  IO::println(e.message() + " at line " + e.getLine())
}
```

### Yaml::stringify

`Map` か `List` を書き出します。入れ子のものは2桁深くなり、空のものは `{}` か `[]` になります。

```onion
val service: Map[String, Object] = ["image": "nginx", "ports": ["80:80"], "env": ["DEBUG": true]]
println(Yaml::stringify(service))
// image: nginx
// ports:
//   - "80:80"
// env:
//   DEBUG: true
```

そのままでは別の値として読み戻されるキーや文字列は、引用符で囲みます。`:` や `#` を含むもの、数値や真偽値に見えるもの、
`[` や `*` などの記号で始まるものです。`no` や `0x1F` のように、ほかのツールだけが別の値と読むものも囲みます。トップレベルのスカラー、`null`、NaN、無限大は `IllegalArgumentException` になります。

### round-trip の保証

`Yaml::parse` が返したどの `Map` や `List` でも、`Yaml::parse(Yaml::stringify(m))` は `m` と等しくなります。`derive!(Yaml)` を付けたレコードでは、`fromYaml(toYaml(v)) == v` です。

### `derive!(Yaml)` の利用

`derive!(Yaml)` は、平らなレコードに `toYaml` と `fromYaml` を加えます。`fromYaml` は、合わないテキストに `null` を返します。[レコード — derive!](specification.md#derive-record-serde) も参照してください。

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val cfg = new ServerConfig("localhost", 8080, false)
val yaml = cfg.toYaml()
// "host: localhost\nport: 8080\ndebug: false\n"

val cfg2 = ServerConfig::fromYaml(yaml)   // ServerConfig? — パース/変換失敗時は null
```

- `fromYamlList(text)` はレコードのリストを読みます。合わない要素は飛ばします。
- `derive!(Json, Yaml)` は両方の形式を加えます。

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

val u = new User("ko", 3)
val viaJson = User::fromJson(u.toJson())   // == u
val viaYaml = User::fromYaml(u.toYaml())  // == u
```

## Toml モジュール

`onion.toml`、`Cargo.toml`、`pyproject.toml` の形式である TOML 1.0 を読み書きします（`onion.Toml`）。
複数行のインラインテーブルなど、TOML 1.1 で加わった書き方も読めます。

| TOML | Onion |
|---|---|
| テーブル、インラインテーブル | `LinkedHashMap[String, Object]` |
| リスト、`[[tables]]` | `ArrayList[Object]` |
| 文字列、整数、浮動小数点数、真偽値 | `String`、`Long`、`Double`、`Boolean` |
| 日付、時刻、日時、オフセット付きの日時 | `LocalDate`、`LocalTime`、`LocalDateTime`、`OffsetDateTime` |

```onion
val data = Toml::parse("title = \"x\"\n[server]\nport = 8080\n")
val server = data["server"] as Map[String, Object]
println(server["port"])                     // 8080（Long）
val project = file"onion.toml".toml()       // ファイルを読みます
```

- TOML でないテキストは `Toml.TomlParseException` になります。`getLine()` が行番号です。`Toml::parseOrNull(text)` は代わりに `null` を返します。
- ファイルをレコードに読み、誤りをすべて知りたいときは、[`shape doc = toml`](../guide/shapes.md) を使います。

`Toml::stringify(table)` は `Map` を書き出します。入れ子のマップは `[tables]` に、マップのリストは `[[tables]]` になります。

```onion
val table: Map[String, Object] = ["name": "x", "server": ["port": 8080], "jobs": [["id": 1], ["id": 2]]]
println(Toml::stringify(table))
// name = "x"
//
// [server]
// port = 8080
//
// [[jobs]]
// id = 1
//
// [[jobs]]
// id = 2
```

TOML に null はありません。値が `null` の項目は省かれ、リストの中の `null` は `IllegalArgumentException` になります。

## Xml モジュール

フィード、請求書、`pom.xml` などの XML を読み書きします（`onion.Xml`）。

```onion
val feed = Xml::parse("<feed><item id=\"1\"><title>First</title></item></feed>")
foreach item in feed.all("item") {
  println("" + item.attribute("id") + ": " + item.textOf("title"))     // 1: First
}
val pom = file"pom.xml".xml()                   // ファイルを、中で宣言された文字コードで読みます
```

`Xml::parse` は、根の要素を `Xml.Element` として返します。

| メソッド | 返すもの |
|---|---|
| `e.name()` | 名前。`svg:rect` のように接頭辞も含みます |
| `e.attribute(name)`、`e.attributes()` | 1つの属性（なければ `null`）、またはすべての属性の `Map` |
| `e.child(name)` | すぐ内側にある、その名前の最初の要素。なければ `null` |
| `e.children()`、`e.children(name)` | すぐ内側の要素すべて、またはその名前の要素 |
| `e.all(name)` | どれほど深くても、内側にあるその名前の要素すべて |
| `e.text()` | 内側のテキストすべて |
| `e.textOf(name)` | `child(name)` のテキスト。なければ `null` |
| `e.nodes()` | すぐ内側の要素とテキストを、並び順のまま |

XML を書くには、要素を組み立てます。属性と中身にはどんな値も書けます。`&` と `<` は自動でエスケープされます。

```onion
val order = new Xml.Element("order", ["id": 7], [new Xml.Element("note", ["fast & safe"])])
println(Xml::stringify(order))      // <order id="7"><note>fast &amp; safe</note></order>
println(Xml::pretty(order))         // 同じ内容を、複数の行に分けて
```

- 他人から受け取った XML も安全に読めます。`Xml::parse` は、中で指定されたファイルやアドレスを開きません。中で定義されたエンティティも拒否します。
- XML でないテキストは `Xml.XmlParseException` になります。`getLine()` が行番号です。`Xml::parseOrNull(text)` は代わりに `null` を返します。
- `Xml::parseBytes(bytes)` は、Shift_JIS など、文書が宣言した文字コードでバイト列を読みます。
- `Xml::escape(text)` は、プログラムが自分で組み立てる XML のためにテキストをエスケープします。
- コメントと処理命令は読み飛ばします。

## Config モジュール

JSON の設定をドット区切りのパスで読みます。環境変数で上書きもできます（`onion.Config`）。YAML や TOML には
`Yaml` と `Toml` を使います。

```onion
val config = Config::loadJson("config.json")          // ファイルを読んでパース
val config2 = Config::parseJson("{\"port\": 8080}")   // JSON 文字列を直接パース

Config::get(config, "database.host")                   // 生の値、見つからなければ null
Config::getString(config, "database.host", "localhost")
Config::getInt(config, "database.port", 5432)         // 小数や Int 範囲外の数値のときは既定値
Config::getLong(config, "database.maxConnections", 10L)
Config::getDouble(config, "database.timeout", 30.0)
Config::getBoolean(config, "database.ssl", false)
```

パスはオブジェクトとリストをたどります。数字はリストの添字です。

```onion
val config = Config::parseJson("{\"users\": [{\"name\": \"Alice\"}, {\"name\": \"Bob\"}]}")
Config::getString(config, "users.0.name", "unknown")   // "Alice"
```

config には、パースした JSON だけでなく任意の `Map` と `List` を渡せます。マップリテラル や Java の `HashMap` も同じように扱えます。

キーがないとき、添字が範囲外のとき、型が違うときは、どれも既定値になります。数値のメソッドは、テキストで書かれた
数値も読みます。`hasPath` は、パスがあるかを返します。

```onion
Config::hasPath(config, "database.host")   // true / false
```

`getEnv` は環境変数を読みます。`getWithEnvOverride` はパスを読みますが、環境変数が設定されていればそちらを使います。

```onion
Config::getEnv("PORT", "3000")
Config::getWithEnvOverride(config, "database.host", "DB_HOST", "localhost")
```

`Config::env` は、複数の環境変数を JSON の shape でレコードに読み込みます。

```onion
record Settings(databaseUrl: String, workers: Int = 4) { shape doc = json }

val settings = Config::env(Settings::doc())   // DATABASE_URL と WORKERS
```

- 項目に使えるのは、スカラー、日付、enum、`BigDecimal` などです。リストやレコードは使えません。省略できるのは `T?` と既定値のある項目だけで、空の環境変数は設定されていないものとして扱います。
- 足りないものと型の合わないものを、`IllegalStateException` がすべて挙げます。
- `Config::env(shape, variables)` は、代わりにマップを読みます。テストで使います。

## Strings モジュール

文字列ユーティリティ（`onion.Strings`、自動 import）：

```onion
Strings::split("a,b,c", ",")          // List[String] ["a","b","c"]
"a, b;c".split(re"[,;]\s*")         // List[String] ["a","b","c"]: 一致した部分で区切る
Strings::splitRegex("a1b2c", "[0-9]") // List[String] ["a","b","c"]
Strings::split("a,b,,", ",")          // ["a","b","",""]: 末尾の空フィールドも残ります
Strings::join(parts, "-")             // 配列・List どちらも可
Strings::upper(s)
Strings::lower(s)
Strings::trim(s)
Strings::replace(s, "a", "b")
Strings::replaceRegex(s, "[0-9]+", "#")
Strings::startsWith(s, p)
Strings::endsWith(s, p)
Strings::contains(s, sub)      // 1文字でも調べられます
Strings::padLeft(s, 8, '0')
Strings::padRight(s, 8, ' ')
Strings::padLeft("7", 4, "ab")            // "aba7"
Strings::repeat(s, 3)
Strings::times("=", 40)     // "=" * 40 と同じ
```

大文字小文字と検査のヘルパー：

```onion
Strings::capitalize("hello")             // "Hello"
Strings::decapitalize("Hello")           // "hello"
Strings::capitalizeWords("a b c")        // "A B C"
Strings::toCamelCase("user_name")        // "userName"; `user-name`、`user name`、`UserName` からも変換する
Strings::toPascalCase("user_name")       // "UserName"
Strings::toSnakeCase("HTTPServerPort")   // "http_server_port"
Strings::toKebabCase("userName")         // "user-name"
Strings::containsIgnoreCase(s, sub)
Strings::equalsIgnoreCase(a, b)
Strings::count("banana", "a")            // 3
Strings::count("a1b2", (c) -> c.isDigit()) // 2。`"a1b2".count { c -> c.isDigit() }` とも書ける
Strings::filter("a1b2", (c) -> c.isDigit()) // "12"
Strings::map("ab", (c) -> c.toUpperCase()) // [A, B]。List です
Strings::all("42", (c) -> c.isDigit())    // true: すべての文字が条件を満たすか。`any` もあります
Strings::any("a1", (c) -> c.isDigit())    // true
Strings::isEmpty("")  // true
Strings::isBlank("   ")  // true
Strings::isNotEmpty("a")  // true
Strings::isNotBlank("   ")  // false
name.isNullOrBlank()                     // String? に使う。null、空、空白だけなら true。`isNullOrEmpty()` もあります
Strings::reverse("abc")                  // "cba"
Strings::lines("a\nb\r\nc")              // List[String] ["a","b","c"]
Strings::removePrefix("unhappy", "un")   // "happy"
Strings::removeSurrounding("[a]", "[", "]")   // "a"。両端が同じなら `s.removeSurrounding("'")`。両方がなければそのまま
Strings::substringBefore("a.tar.gz", ".")      // "a"。"a.tar.gz".substringBefore(".") とも書ける。区切りがなければ全体
Strings::substringAfter("a.tar.gz", ".")       // "tar.gz"
Strings::substringBeforeLast("a.tar.gz", ".")  // "a.tar"
Strings::substringAfterLast("a.tar.gz", ".")   // "gz"
Strings::take("2026-12-24", 4)           // "2026"。"2026-12-24".take(4) とも書ける。n は範囲内に丸められる
Strings::drop("2026-12-24", 5)           // "12-24"
Strings::takeLast("2026-12-24", 2)       // "24"
Strings::dropLast("2026-12-24", 3)       // "2026-12"
Strings::takeWhile("12px", (c) -> c.isDigit()) // "12"。"12px".takeWhile { c -> c.isDigit() } とも書ける
Strings::dropWhile("12px", (c) -> c.isDigit()) // "px"
Strings::toList("abc")                   // ['a', 'b', 'c']。List[Char]
Strings::removeSuffix("running", "ing")  // "runn"
Strings::truncate("hello world", 8, "...")   // "hello..."
Strings::center("hi", 6, '*')            // "**hi**"
Strings::center("hi", 6)                 // "  hi  "
Strings::trimIndent("\n    a\n      b\n  ")  // "a\n  b", 共通の字下げと、空の最初と最後の行を取り除きます
Strings::trimMargin("\n  |a\n  | b\n")     // "a\n b"
Strings::ifBlank("   ", "default")       // "default"
Strings::words("  a  b  c ")             // List[String] ["a","b","c"]
Strings::chars("abc")                    // List ["a","b","c"]
Strings::substring("hello", 1)  // "ello"
Strings::substring("hello", 1, 3)  // "el"
Strings::slice("hello", 1..3)            // "ell", what "hello"[1..3] calls; throws outside the string
Strings::indexOf("hello", "l")  // 2
Strings::lastIndexOf("hello", "l")  // 3
// 不正な入力で NumberFormatException（"not an integer: \"abc\""）を投げるパース。規則は下の null 安全版と同じ。"42".toInt() とも書ける
Strings::toInt("42")
Strings::toLong("100")
Strings::toDouble("3.14")
// null 安全なパース（例外を投げずに null/フォールバックを返す）
Strings::toIntOrNull("42")
Strings::toLongOrNull("100")
Strings::toIntOrNull("ff", 16)           // 255。ほかの基数の数
Strings::toDoubleOrNull("3.14")
Strings::toIntOr("nope", 0)              // 0
Strings::toBigDecimalOrNull("19.99")     // 誤差のない10進数。金額に使います
"19.99".toBigDecimal() * 3               // 59.97。Strings::toBigDecimal は、読めなければ例外を投げます
Strings::toLocalDate("2026-02-28")                   // LocalDate。"2026-02-30" なら例外
Strings::toLocalDateTime("2026-02-28T09:30")         // LocalDateTime。読めなければ例外
Strings::toLocalDateOrNull("2026-02-28")             // LocalDate。"2026-02-30" なら null
Strings::toLocalDateTimeOrNull("2026-02-28T09:30")   // LocalDateTime
Strings::toEnumOrNull("MID", Level::class)            // 定数 MID。Level になければ null
```

正規表現リテラルを受け取るメソッドもあります。

```onion
Strings::matches("a1", re"\w+")                       // true。全体が一致するか。"a1".matches(re"\w+") とも書ける
Strings::findAll("a1b22", re"\d+")                    // ["1", "22"]
Strings::replaceAll("a1b22", re"\d+", "#")            // "a#b#"。`$1` は最初のグループ
Strings::replaceAll("a1b22", re"\d+", (m) -> "<" + m[0] + ">")   // "a<1>b<22>"
"a1b22".replace(re"\d+", "#")                        // "a#b#"。同じです。`Strings::replace` とも書けます
```

文字にも判定用のメソッドがあります。`c.isDigit()`、`c.isLetter()`、`c.isLetterOrDigit()`、
`c.isWhitespace()`、`c.isUpperCase()`、`c.isLowerCase()`、`c.toUpperCase()`、`c.toLowerCase()` です。
`c.digit()` は `'7'` の値を `Int` で返します（数字でなければ -1）。`'a'.code()` は 97 です。

`toDoubleOrNull` が受け付けるのは通常の小数・指数表記(`3.14`、`-2.5e10`)だけです。`1d`、`0x1p3`、`NaN`、`Infinity` のような Java リテラル形式は `null` になります。

ほとんどは文字列のメソッドとしても呼べます: `s.capitalize()`、`s.padLeft(8, '0')`。
Java の `String` にも同じ名前のメソッドがあるものは、値に対して呼ぶと Java のほうが動きます。

| 値に対する呼び出し | 動作 | `Strings::` の形 |
|---|---|---|
| `s.split(",")` | 引数は正規表現。`String[]` を返し、末尾の空フィールドを捨てる | 引数は普通のテキスト。`List` を返し、残す |
| 終端を越えた `s.substring(10)` | 例外を投げる | `""` を返す |
| `s.lines()`、`s.chars()` | Java のストリームを返す | `List` を返す |
| `s.repeat(-1)` | 例外を投げる | `""` を返す |
| `s.isBlank()` | U+2003 など、Unicode の空白をすべて空白とみなす | `trim()` が取り除くものだけを空白とみなす |
| `s.isEmpty()`、`s.trim()`、`s.contains(x)`、`s.startsWith(x)`、`s.endsWith(x)`、`s.indexOf(x)`、`s.lastIndexOf(x)`、`s.replace(a, b)`、`s.equalsIgnoreCase(x)` | `s` が Java から来た `null` なら `NullPointerException` を投げる | `null` を空、または存在しないテキストとして扱う |

`parts.join("-")` は `null` の要素を `null` と書きます。`Strings::join(parts, "-")` は
`NullPointerException` を投げます。

## Map のメソッド

`java.util.Map` 自身のメソッドに加えて `Map` が持つメソッドと、Map を作る `List` の2つのメソッドです。Onion で書かれたプレリュード（最初から読み込まれるライブラリ）にあります。インポートは不要です。レシーバは `null` であってはいけません。`onion.Maps` クラスの代わりです。[1.0 への移行](../migration/pre-1.0.md)を参照してください。

### 生成

```onion
val m: Map[String, Int] = ["a": 1, "b": 2]   // LinkedHashMap: 挿入順、変更可能
val empty: Map[String, Int] = [:]            // 空で変更可能
```

### アクセス

| 呼び出し | 結果 |
|------|--------|
| `m.getOrElse("x") { compute() }` | キーの値。ブロックはキーがないときだけ実行されます |
| `m.getOrPut("x") { make() }` | キーの値。なければブロックを実行し、結果を格納して返します。ブロックの中で同じ Map を使えるので、再帰的なメモ化に使えます |
| `m.keys()` | キーの `List`（順序どおり）。Map から切り離されたスナップショット |
| `m.toList()` | エントリの `List[Map.Entry[K, V]]`（順序どおり） |
| `m.toMap()` | 同じ中身の新しいマップ（複製）。片方を変えても、もう片方は変わりません |
| `m.getOrDefault("x", 0)` | `java.util.Map` 自身のメソッド |
| `m.values()` | `java.util.Map` 自身のメソッド。スナップショットではなく、Map に連動するビュー |

### 変換

結果の Map はレシーバの反復順を保ちます。

```onion
m.mapValues((v: Int) -> v * 2)                 // 同じキーに新しい値。変更可能
m.mapValues { k, v -> "#{k}=#{v}" }            // キーも受け取れます
m.mapKeys((k: String) -> k.toUpperCase())      // 新しいキー。変更可能。キーが重なれば後のエントリが残る
m.mapKeys { k, v -> "#{k}#{v}" }               // 値も使ってキーを作れます
m.filter((k: String, v: Int) -> v > 0)         // 条件を満たすエントリ。変更可能
m.filterKeys((k: String) -> k.startsWith("a")) // キーで絞る。変更可能
m.filterValues((v: Int) -> v > 0)              // 値で絞る。変更可能
m.invert()                                     // キーと値を入れ替え。変更可能
m.sortedByKey()                                // キーの順。変更可能
m.filterNot((k: String, v: Int) -> v > 0)      // 条件を満たさないエントリ。変更可能
m.minus(["a", "b"])                            // `m - ["a", "b"]` のこと。これらのキーを除いた複製。変更可能
m.sortedByDescending((k: String, v: Int) -> v) // `v` が大きい順。変更可能
m.take(3)                                      // 先頭の3件。変更可能
m.join("&", (k: String, v: Int) -> k + "=" + v) // 1つの文字列
m.isNotEmpty()                                 // isEmpty の否定
m.removeIf((k: String, v: Int) -> v == 0)      // m 自身を変えます。取り除いたものがあれば true
m.mapMap((e) -> new AbstractMap.SimpleEntry[Int, String](e.getValue(), e.getKey()))   // 各エントリから f が作ったエントリの新しい Map。変更可能
m.map((k: String, v: Int) -> k + "=" + v)      // エントリごとに1つの値。変更可能な List
m.toList((k: String, v: Int) -> k + "=" + v)   // map と同じ
m.flatMap((k: String, v: Int) -> [k, "" + v])              // 各エントリから作ったリストを、順につなげる
m.mapNotNull((k: String, v: Int) -> if v > 1 { k } else { null })   // map と同じ。null は除く
m.fold(0, (acc: Int, k: String, v: Int) -> acc + v)             // エントリを順に畳み込む
m.forEach((k: String, v: Int) -> println(k))   // java.util.Map 自身のメソッド
```

末尾ラムダなら引数の型は不要です: `m.map { k, v -> k + "=" + v }`。

### 問い合わせ

```onion
m.count((k: String, v: Int) -> v > 0)          // 条件を満たすエントリの数
m.anyEntry((k: String, v: Int) -> v < 0)       // 1つでも満たせば true
m.allEntries((k: String, v: Int) -> v >= 0)    // すべて満たせば true（空なら true）
m.any((k: String, v: Int) -> v < 0)            // リストと同じ名前でも書けます
m.all((k: String, v: Int) -> v >= 0)
m.none((k: String, v: Int) -> v < 0)
m.find((k: String, v: Int) -> v > 1)                       // 最初に合うエントリ（`?.key`、`?.value`）。なければ null
val (big, small) = m.partition((k: String, v: Int) -> v > 1)   // 合うエントリと残りを、2つのマップに分ける
m.contains("a")                                // キーがあれば true。`"a" in m` とも書けます
```

### リストから作る

```onion
xs.groupBy((x: Item) -> x.category())   // Map[K, List[Item]]。Map も中の List も変更可能
xs.countBy((x: Item) -> x.category())   // 頻度の Map[K, Int]。変更可能
xs.addFirst(item)                       // この4つは xs 自身を変更します
xs.addLast(item)
xs.removeFirst()                        // 要素を返します。xs が空なら NoSuchElementException
xs.removeLast()
xs.getOrNull(9)                         // リストの外では null。xs[9] は例外になります
xs.times(3)                             // 要素を 3 回くり返した新しいリスト。xs * 3 でも同じ
xs.minus(ys)                            // ys の要素を除いた新しいリスト。xs - ys でも同じ
foreach i in xs.indices() { ... }       // 位置。0..<xs.size と同じです
xs.lastIndex()                          // 最後の位置。空のリストでは -1
```

キーは最初に現れた順に並びます。どちらも配列に対して使えます。

### 結合

どれも新しい変更可能な Map を返します。レシーバは変わりません。

```onion
m.merge(other)                                 // 両方にあるキーは other の値が優先
m + other                                      // 同じ。m.plus(other) や、var なら m += other も可
m.mergeWith(other, (x: Int, y: Int) -> x + y)  // 両方にあるキーは combine(m の値, other の値)
m.maxBy((k: String, v: Int) -> v)              // 値が最大の項目。空の Map では null
m.minBy((k: String, v: Int) -> v)              // 値が最小の項目
m.sumBy((k: String, v: Int) -> v)              // 全項目の合計
m.sortedBy((k: String, v: Int) -> -v)          // その順に並べた写し。変更できます
m.update("a", (v: Int) -> v + 1)               // 1つの値を置き換え。キーがなければ単なるコピー
```

引数が3つの `m.merge(key, value, f)` は `java.util.Map` 自身のメソッドです。こちらは `m` を変更します。

## Set のメソッド

`java.util.Set` 自身のメソッドに加えて、`Set` が持つメソッドです。Onion で書かれたプレリュード（最初から読み込まれるライブラリ）にあります。インポートは不要です。レシーバは `null` であってはいけません。`onion.Sets` クラスの代わりです。[1.0 への移行](../migration/pre-1.0.md)を参照してください。

### 生成

```onion
val a = Set::of(1, 2, 3)               // 変更不可（java.util.Set）
val b = new HashSet[Int]()             // 空で変更可能
val c = [1, 1, 2, 3].toSet()           // 重複を除く。最初に現れた順。変更可能
a.toList()                             // List に戻す: 変更可能、反復順
```

### 集合演算

結果の Set はレシーバの反復順を保ちます。

| 呼び出し | 結果 |
|------|--------|
| `a.union(b)`、`a + b`、`a.plus(b)` | どちらかにある要素すべて。変更可能。`+` では、`b` にリスト、範囲などの `Iterable` も使えます（`a + [x]`） |
| `a.intersection(b)` | 両方にある要素。変更可能 |
| `a.difference(b)`、`a - b`、`a.minus(b)` | `a` の要素のうち `b` にないもの。変更可能。`-` でも、`b` に `Iterable` を使えます（`a - [x]`） |
| `a.symmetricDifference(b)` | どちらか一方だけにある要素。変更可能 |
| `a.isSubsetOf(b)` | `a` の要素がすべて `b` にあれば `true` |
| `a.isSupersetOf(b)` | `b` の要素がすべて `a` にあれば `true` |
| `a.isDisjoint(b)` | 共通の要素がなければ `true` |
| `a.containsAll(b)` | `java.util.Set` 自身のメソッド。引数が `null` なら `NullPointerException` を投げます |

### 関数的な操作

```onion
a.map((x: Int) -> x * 2)               // 結果を重複なく集めた Set。変更可能
a.filter((x: Int) -> x > 1)            // 条件を満たす要素の Set。変更可能
a.count((x: Int) -> x > 1)             // 条件を満たす要素の数
a.any((x: Int) -> x > 2)               // 1つでも満たせば true
a.all((x: Int) -> x > 0)               // すべて満たせば true（空なら true）
a.find((x: Int) -> x > 2)              // 条件を満たす最初の要素。なければ null
a.forEach((x: Int) -> println(x))      // java.lang.Iterable 自身のメソッド
```

`map` と `filter` は結果を `LinkedHashSet` に集めます。そのため、結果は要素が最初に作られた順を保ちます。

## Hash モジュール

暗号学的ハッシュ・チェックサム（`onion.Hash`）。文字列の UTF-8 バイトをハッシュ化し、小文字 hex のダイジェストを返します。

```onion
Hash::sha256("password")   // 64文字 hex
Hash::sha512(text)         // 128文字 hex
Hash::md5(text) / Hash::sha1(text)   // チェックサム・互換用（衝突耐性なし）
Hash::crc32("123456789")   // "cbf43926"。ZIP と同じチェックサムです。改ざんの検出には使えません
```

ファイルの中身などのバイト列をそのままハッシュ化するには `...Bytes` 版を使います。
UTF-8 テキストでないファイルでも、ダイジェストは `sha256sum` と一致します:

```onion
Hash::sha256Bytes(Files::readBytes("photo.jpg"))   // 64文字 hex
Hash::crc32Bytes(Files::readBytes("photo.jpg"))    // 8桁の hex
Hash::md5Bytes(bytes) / Hash::sha1Bytes(bytes) / Hash::sha512Bytes(bytes)
```

パスワードには、代わりに次の 2 つを使います。わざと時間をかけ、パスワードごとにソルトを加えます:

```onion
val stored = Hash::password("open sesame")       // 保存するテキスト
Hash::checkPassword("open sesame", stored)       // true。stored が null なら false
```

Webhook のように、共有の鍵でメッセージに署名するには `Hash::hmacSha256(key, text)` を使います。
署名の比較には `Hash::same` を使います。どこで食い違っても、かかる時間が同じです:

```onion
def isFromPartner(body: String, signature: String, key: String): Boolean =
  Hash::same(Hash::hmacSha256(key, body), signature)
```

`Hash::hmacSha256Bytes(key, bytes)` は、バイト列の鍵でバイト列に署名します。

ダイジェストはいずれも `String` の組み込み拡張メソッドとしても使え、静的呼び出しの代わりに
メソッドチェーンで書けます:

```onion
"password".sha256()        // Hash::sha256("password") と同じ
"x".base64Encode().sha256().substring(0, 8)   // 下の Codec とチェーン可能
```

`Hash::sha256(text)` などのダイジェストは、`null` のテキストを空のテキストとして扱います。

## Codec モジュール

テキストのエンコード・デコード（`onion.Codec`）: Base64・hex・URL/パーセント形式。

```onion
val enc = Codec::base64Encode("Hello")    // "SGVsbG8="
Codec::base64Decode(enc)                  // "Hello"
Codec::hexEncode("Hi")
Codec::hexDecode("4869")
Codec::urlEncode("a b&c")
Codec::urlDecode(s)
Codec::htmlEscape("<b>T&J</b>")           // "&lt;b&gt;T&amp;J&lt;/b&gt;"。利用者が書いた文字列をページに出すときに使います
Codec::base64UrlEncode("a?b>")            // "YT9iPg"。JWT と同じ形式で、Codec::base64UrlDecode で戻します
```

画像などのバイト列には、名前が `Bytes` で終わる組を使います。

| バイト列からテキストへ | テキストからバイト列へ |
|---|---|
| `Codec::base64EncodeBytes(bytes)` | `Codec::base64DecodeBytes(text)` |
| `Codec::base64UrlEncodeBytes(bytes)` | `Codec::base64UrlDecodeBytes(text)` |
| `Codec::hexEncodeBytes(bytes)` | `Codec::hexDecodeBytes(text)` |

- `base64Decode` は空白文字を読み飛ばします。ファイル末尾の改行や、`base64` コマンドの 76 桁ごとの改行があってもそのままデコードできます。
  先頭のバイトオーダーマーク（BOM。「UTF-8 (BOM 付き)」で保存したファイルの先頭に付く印）も読み飛ばします。
- デコーダに不正な入力を渡すと、問題を示す `IllegalArgumentException` を投げます。例: `invalid Base64 character '!' at index 10`（目に見えない文字や ASCII 以外の文字は `U+00A0` の形で示します）、`invalid % escape at index 3 in "100%zz"`。

これらも `String` の組み込み拡張メソッドです:

```onion
"Hello".base64Encode().base64Decode()   // "Hello"
"Hi".hexEncode()
"4869".hexDecode()
"a b&c".urlEncode()
s.urlDecode()
```

## Url モジュール

Web のアドレスを部品に分けて読み、文字列をつながずに組み立てます（`onion.Url`）。

```onion
val api = Url::of("https://api.example.com/v1")
val page = api.child("users").child("Ann Lee").withQuery("page", 2)
println(page)                    // https://api.example.com/v1/users/Ann%20Lee?page=2

page.host()                      // "api.example.com"
page.port()                      // 443。書かれていなければスキームの既定のポート
page.segments()                  // ["v1", "users", "Ann Lee"]
page.query("page")               // "2"。無ければ null
page.resolve("../groups")        // https://api.example.com/v1/groups
```

| 呼び出し | 結果 |
|---|---|
| `Url::parse(text)` | アドレス。スキームとホストのあるアドレスでなければ `null` |
| `Url::of(text)` | 同じ。ただし `IllegalArgumentException` を投げます |
| `u.scheme()`、`u.path()`、`u.fragment()` | ほかの部品。`path` はエスケープされたままです |
| `u.query()`、`u.queryAll(name)` | クエリの `Map`。同じ名前が複数あるときのすべての値 |
| `u.child(name)` | 1段下のアドレス。クエリは付きません。名前の中の `/` はエスケープし、`..` は拒否します |
| `u.withPath(path)`、`u.withFragment(text)` | パスやフラグメントを替えたもの |
| `u.withQuery(name, value)`、`u.addQuery(name, value)`、`u.withoutQuery(name)` | クエリの値を置き換える、加える、取り除く |
| `u.resolve(link)` | そのページにあるリンクの行き先 |

`Url` は変化しません。どの呼び出しも新しい値を返します。`Http` には文字列で渡します: `Http::get(u.toString())`。

## SemVer モジュール

バージョン番号を、人が考えるとおりに比べます（`onion.SemVer`、Semantic Versioning 2.0）。

```onion
SemVer::of("1.10.0") > SemVer::of("1.9.2")          // true。文字列で比べると "1.10.0" が先になる
SemVer::of("2.0.0-rc.1") < SemVer::of("2.0.0")      // true。プレリリースが先

val newest = ["v1.9.2", "v1.10.0", "nightly"].mapNotNull { tag -> SemVer::parse(tag) }.sort().last
SemVer::of("1.4.2").nextMinor()                       // 1.5.0
SemVer::of("1.4.2").satisfies("^1.2")                 // true
```

| 呼び出し | 結果 |
|---|---|
| `SemVer::parse(text)` | `1.4.0`、`v1.4.0`、`2.0.0-rc.1+build.5` のバージョン。それ以外の文字列なら `null` |
| `SemVer::of(text)`、`SemVer::of(1L, 4L, 0L)` | 同じ。ただし不正なら `IllegalArgumentException` を投げる |
| `v.major()`、`v.minor()`、`v.patch()` | 3つの数（`Long`） |
| `v.preRelease()`、`v.build()`、`v.isPreRelease()` | `"rc.1"` と `"build.5"`。なければ空 |
| `v.nextMajor()`、`v.nextMinor()`、`v.nextPatch()` | その種類の次のバージョン |
| `v.withPreRelease("rc.1")`、`v.release()` | プレリリースを付ける、または外す |
| `v.satisfies(range)` | 範囲に入るかどうか |

範囲の書き方は、npm や Cargo と同じです。

| 範囲 | 入るもの |
|---|---|
| `^1.2.3` | 1.2.3 以上 2.0.0 未満。`^0.2.3` は 0.3.0 未満 |
| `~1.2.3` | 1.2.3 以上 1.3.0 未満 |
| `1.2`、`1.2.x` | 1.2 のすべて |
| `>=1.2 <3` | 両方を満たすもの。空白の代わりにカンマも使える |
| `1.x \|\| >=3` | どちらかを満たすもの |
| `1.2.0 - 1.4` | `>=1.2.0 <=1.4`。1.4 のすべてを含む。ハイフンの前後に空白が必要 |
| `1.2.3` | 1.2.3 だけ。npm と同じ（Cargo では `^1.2.3`） |

プレリリースは、範囲が同じバージョンのプレリリースを挙げているときだけ入ります。`>=2.0.0-rc.1` には `2.0.0-rc.2` が
入り、`2.1.0-beta` は入りません。ビルド名は `==` と `<` では無視します。

## Crypt モジュール

送り手と受け手が同じ鍵を持つ方式で、テキストやバイト列を暗号化します（`onion.Crypt`、AES-256-GCM）。

```onion
val key = Crypt::newKey()                       // 1度だけ作り、環境変数などで保管します
val hidden = Crypt::encrypt(key, "4111-1111")   // "v1.l40MPCTK..."
Crypt::decrypt(key, hidden)                     // "4111-1111"
```

- `Crypt::decrypt` は、鍵が違うときや、1文字でも書き換えられたときに `null` を返します。
- `Crypt::encrypt` は呼ぶたびに違うテキストを返します。同じ秘密が2つあっても、見分けられません。
- 結果は英数字と `.`、`-`、`_` だけです。Cookie、URL、データベースの列にそのまま入ります。
- バイト列には `Crypt::encryptBytes(key, bytes)` と `Crypt::decryptBytes(key, hidden)` を使います。
- 鍵でないテキストを渡すと `IllegalArgumentException` になります。
- サインイン用のパスワードには `Hash::password` を使います。元に戻せない形で保存できます。

## Jwt モジュール

署名付きトークン（`onion.Jwt`、JSON Web Token）を扱います。サーバーが渡したトークンで、後のリクエストの送り主を確かめられます。
Googleなどのログインサービスも、この形で答えます。

```onion
import { onion.Result.Ok; onion.Result.Err }

val tokens = Jwt::secret(System::getenv("TOKEN_KEY")!!).issuer("https://example.com")
val text = tokens.sign(["sub": "42"], 3600L)     // 1時間有効

tokens.verify(text) match {
  case Ok(claims) => println("user #{claims["sub"]}")
  case Err(problem) => println("refused: #{problem}")
}
```

| 呼び出し | 用途 |
|---|---|
| `Jwt::secret(key)` | 32バイト以上の1つの鍵で、署名も確認もします（HS256）。鍵は `Crypt::newKey()` で作れます |
| `Jwt::keyPair(privatePem, publicPem)` | 秘密鍵で署名します。RSAはRS256、P-256はES256です |
| `Jwt::publicKey(pem)` | 確認だけをします |
| `Jwt::keySet(json)` | ログインサービスが公開する鍵の一覧（JWKS）で確認します |
| `.issuer(name)`、`.audience(name)` | トークンに書き込み、確認のときにも一致を求めます |
| `.leeway(seconds)` | 時計のずれを許します |
| `sign(user, User::doc(), 3600L)` | レコードの要素をクレーム（トークンに書く項目）にします |
| `verify(text, User::doc())` | クレームをレコードとして読みます |

`verify` は `Result` を返します。エラーは `Jwt.Problem` で、`MALFORMED`、`SIGNATURE`、`EXPIRED`、`EARLY`、`ISSUER`、`AUDIENCE` のどれかです。

- トークンの中身は誰でも読めます。署名されているだけで、暗号化はされていません。
- 期限が来る前に、トークンを取り消すことはできません。自分のサーバーのページには `Sessions` が向いています。
- 方式を決めるのは、トークンではなく渡した鍵です。期限（`exp`）のないトークンは拒否します。

## Stats モジュール

数値リストの集計（`onion.Stats`）。`sum` は要素型のまま正確に合計します。ほかの集計は `List[Int]`/`List[Long]`/`List[Double]` を受け付け、倍精度で計算します。

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.sum()             // 100   （Int: Stats::sum(xs) も同じ呼び出し）
Stats::average(xs)   // 25.0       Stats::median(xs)   // 25.0
Stats::min(xs) / Stats::max(xs)    // 10.0 / 40.0
Stats::variance(xs) / Stats::stddev(xs)
Stats::percentile(xs, 95.0)          // 38.5。95 % の値がこれ以下です。50.0 なら中央値です
Stats::mode(["a", "b", "b"])         // "b"。最も多い値です。空のリストでは null です
Stats::correlation([1, 2, 3], [2.0, 4.0, 6.0])   // 1.0。片方が増えるともう片方が減るときは -1.0 です
```

`sum` が使えるのは `Int`・`Long`・`Double`・`Float`・`BigInteger`・`BigDecimal` のリストです（`onion.typeclass.Numeric` を使います）。`Int` と `Long` はオーバーフローで `ArithmeticException` を投げます。`BigDecimal` は正確で、`null` の要素は読み飛ばします。ほかの要素型（`Short`、`Number`）は E0119 です。`xs.sumBy { x -> x.doubleValue() }` と書いてください。`Int` のリストを `Double` で受け取るには `(xs.sum() as Double)` と書きます。

`xs.min()` と `xs.max()` は別のメソッドで、リスト自身のものです。要素の型のまま返し、空のリストでは
`NoSuchElementException` を投げます。`Stats::min` と `Stats::max` は `Double` を返し、空のリストでは `0.0` です。

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.min()             // 10   （Int: リスト自身の min であって onion.Stats::min ではない）
Stats::min(xs)       // 10.0 （Double。空リストでも例外ではなく 0.0）
```

## Format モジュール

locale 非依存の人間可読フォーマット（`onion.Format`）——桁区切り・小数・サイズ・時間。
整数の桁区切り（3 桁ごとのカンマ、thousands separator / digit grouping）は `Format::integer`、
`Double` の桁区切りと小数桁の丸めは `Format::number` を使います。

```onion
Format::integer(1234567)          // "1,234,567"（桁区切り / thousands separator）
Format::number(1234.5678, 2)      // "1,234.57"
Format::fixed(3.14159, 2)         // "3.14"
Format::percent(0.756, 1)         // "75.6%"。percent(0.756) は "76%"
Format::bytes(1536)               // "1.5 KB"（1024基準）
Format::duration(3661)            // "1h 1m 1s"
Format::duration(java.time.Duration::ofMillis(2500))   // "2s 500ms"
Format::parseDuration("1h30m")    // java.time.Duration。"2d 4h"、"1.5s"、"250ms"、"PT1H30M" も可。"90" は null
Format::ordinal(21)               // "21st"
Format::format(java.time.LocalDate::of(2026, 12, 24), "d MMM yyyy")   // "24 Dec 2026"。java.time の値ならどれでも。date.format("...") とも書ける
```

文字列の中では、コロンの後に書式を書きます。`printf` の書式から `%` を除いたものです。

```onion
val price = 1234.5
val n = 42
println("#{price:.2f}")       // 1234.50
println("#{price:,.2f}")      // 1,234.50
println("#{price:,}")         // 1,234.5: 小数部はそのまま
println("#{n:05d}")           // 00042
println("#{n:x}")             // 2a
println("#{n:08b}")           // 00101010
println("#{0.1256:.1%}")      // 12.6%
println("[#{price,12:.1f}]")  // [      1234.5]。12桁の幅
val none: Double? = null
println("#{none ?: "n/a":.2f}")   // n/a。null のときの文字列
val at = java.time.LocalDateTime::of(2026, 3, 4, 15, 6)
println("#{at:yyyy-MM-dd HH:mm}")  // 2026-03-04 15:06
println("#{at:MMM d}")             // Mar 4
```

| 文字 | 対象 |
|---|---|
| `f`、`e`、`%` | すべての数値。`%` は100倍します |
| `d`、`x`、`X`、`o`、`b`（2進数） | 整数。ほかの数値では `IllegalArgumentException` になります |

日付や時刻には、`java.time` のパターンを2文字以上で書きます。`yyyy` は年、`MM` は月、`dd` は日、`HH` は時、`mm` は分、`ss` は秒、`MMM` と `EEE` は英語の名前です。`'T'` のように引用符で囲むと、そのままの文字になります（`#{at:yyyyMMdd'T'HHmmss}`）。`mm` は分なので、`yyyy-mm-dd` はエラーになります。

書式を変数で渡すときは `Format::number(price, ",.2f")` と書きます。`Format::number(price, ".2f", "n/a")` は、null のときにその文字列を返します。小数点は、ロケールによらず常に `.` です。

いずれも数値レシーバの組み込み拡張メソッドとしても使えます（`integer`/`bytes`/
`duration`/`ordinal` は `Long`、`number`/`fixed`/`percent` は `Double`）:

```onion
(1536L).bytes()                   // "1.5 KB"
(3661L).duration()                // "1h 1m 1s"
(21L).ordinal()                   // "21st"
(0.756).percent(1)                // "75.6%"
(3.14159).fixed(2)                // "3.14"
```

## Text モジュール

コンソールのテキストレイアウト（`onion.Text`）——折返し・インデント・整列テーブル。

```onion
Text::wrap("長い文章 ...", 40)          // 折り返した行のリスト
Text::indent("a\nb", "> ")              // "> a\n> b"
Text::indent("a\nb", 4)                 // どの行も4文字下げる
Text::dedent("    a\n    b")            // "a\nb"

Text::table([["Name", "Dept"], ["Alice", "Eng"], ["Bob", "Sales"]])
// Name   Dept
// Alice  Eng
// Bob    Sales

// セルの型は自由です。見出しを付けると、数値は右にそろいます。
Text::table(["Item", "Qty"], [["Apple", 5], ["Melon", 12]])
// Item   Qty
// -----  ---
// Apple    5
// Melon   12

// レコードや、`db.query(..)` の行のようなマップは、名前がそのまま見出しになります。
record Fruit(name: String, qty: Int)
Text::tableOf([new Fruit("Apple", 5), new Fruit("Melon", 12)])
// name   qty
// -----  ---
// Apple    5
// Melon   12
```

`wrap` と `table` は幅を端末の桁数で数えます。全角文字（日本語・中国語・韓国語）は
2 桁です。`wrap` は空白で折り返し、全角文字の間でも折り返します。空白のない文章も
折り返せます:

```onion
Text::wrap("吾輩は猫である。名前はまだ無い。", 10)
// ["吾輩は猫で", "ある。名前", "はまだ無", "い。"]
```

閉じ括弧や句読点（`。`、`」`）は行頭に来ません。開き括弧（`「`）は行末に来ません。韓国語は単語を空白で区切るので、韓国語の単語は途中で分けません。
`Text::wrap("나는 학교에 갑니다", 10)` は `["나는", "학교에", "갑니다"]` です。

`Text::diff(before, after)` は、変わった行を `diff -u` と同じ形で返します。同じテキストなら空です。名前を2つ渡すと、
`patch` や `git apply` が読めるパッチになります:

```onion
Text::diff("a\nb\nc\n", "a\nB\nc\n")
// @@ -1,3 +1,3 @@
//  a
// -b
// +B
//  c

Files::writeText("fix.patch", Text::diff(before, after, "a/app.conf", "b/app.conf"))
```

`Text::closest(word, words)` は、打ち間違えた語がどれのつもりだったかを探します。`Text::slug(title)` は、題名から
アドレスやファイル名の一部を作ります。

```onion
Text::closest("stauts", ["start", "status", "stop"])   // "status"。近いものがなければ null
Text::distance("kitten", "sitting")                      // 3（変える文字の数）
Text::slug("Crème Brûlée, 2 ways!")                      // "creme-brulee-2-ways"
```

`wrap`、`indent`、`dedent`、`table` は、レシーバの組み込み拡張メソッドとしても使えます（`wrap`/`indent`/`dedent`
は `String`、`table` は `List`）:

```onion
"長い文章 ...".wrap(40)            // 折り返した行のリスト
"a\nb".indent("> ")                // "> a\n> b"
[["Name", "Dept"], ["Alice", "Eng"]].table()
```

## System モジュール

Java の `System` クラスを介したシステムレベル操作へのアクセス。

### System::out

標準出力ストリーム:

```onion
System::out.println("直接システム出力")
System::out.print("改行なし")
```

### System::in

標準入力ストリーム:

```onion
import {
  java.io.BufferedReader;
  java.io.InputStreamReader;
}

val reader: BufferedReader = new BufferedReader(
  new InputStreamReader(System::in)
)
```

### System::currentTimeMillis

現在時刻をミリ秒で取得:

```onion
val time: Long = System::currentTimeMillis()
IO::println("現在時刻: " + time)
```

### System::getProperty

システムプロパティを取得:

```onion
val os: String = System::getProperty("os.name")
val user: String = System::getProperty("user.name")
val home: String = System::getProperty("user.home")
```

### System::exit

プログラムを終了:

```onion
System::exit(0)  // 成功
System::exit(1)  // エラー
```

## Range

範囲リテラル `a..b`（両端を含む）と `a..<b`（終端を含まない）の実行時表現である
`onion.Range`。`Iterable[Int]` なので `foreach` や [`Iterable` のメソッド](#iterable-のメソッド)で
そのまま使えるが、それに加えて独自のメンバーも持つ:

```onion
val r = 2..5                 // Range(2..<6)、両端を含む終端は内部で畳み込まれる
r.start()                    // 2、最初の値
r.endExclusive()             // 6、最後の値の次（a..<b でも同じ）
r.isEmpty()                  // false
r.size()                     // 4
r.contains(3)                // true
r.contains(9)                // false
r.toString()                 // "Range(2..<6)"; 空の範囲は "Range(empty)"

foreach i: Int in r { IO::println(i) }   // 2 3 4 5

val evens = (1..10).filter { x -> x % 2 == 0 }   // List[Int]: [2, 4, 6, 8, 10]
evens.size                   // 5
```

### ほかの値の範囲

両端が `Int` でなければ、`onion.Interval` のクラスになります。

| 書き方 | 型 | `foreach` |
|---|---|---|
| `1L..n`（`Long` と並ぶ `Int` は広がる） | `Interval.Longs` | 使える |
| `'a'..'z'` | `Interval.Chars` | 使える |
| `from..to`（2つの `LocalDate`） | `Interval.Days` | 使える。1日ずつ進む |
| `0.0..<1.0` | `Interval.Doubles` | `step(0.1)` を付けて使う |
| `LocalDateTime` など、2つの時刻 | `Interval[T]` | `step(duration"1h")` を付けて使う |
| ほかの `Comparable` の2つの値 | `Interval[T]` | 使えない |

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 01-31, 02-01
(from..<from.plusDays(15)).step(7)      // 週に1度: 01-30, 02-06, 02-13 の List
(from..<from.plusDays(15)).size         // 15
0.5 in 0.0..<1.0                        // true
"m" in "a".."n"                         // true: Comparable なら何でもよい

val open = java.time.LocalTime::of(9, 0)
(open..<open.plusHours(2)).step(duration"30m")   // 09:00, 09:30, 10:00, 10:30
(from..from.plusMonths(2)).step(java.time.Period::ofMonths(1))   // 2026-01-30, 02-28, 03-30
(0.0..1.0).step(0.25)                   // 0.0, 0.25, 0.5, 0.75, 1.0
```

- どれにも `start()`、`end()`、`isInclusive()`、`isEmpty()`、`contains(x)` があります。`in` は
  `contains` を呼びます。
- `foreach` で使えるものには、`size`、`step(n)` と、次の節のメソッドもあります。
- `step` は、最初の値から一定の間隔で並ぶ値を `List` で返します。前に進まない幅を渡すと、
  `IllegalArgumentException` を投げます。
- `1.."x"` のように、大小を比べられない両端は E0000 です。
- コンパイラは、これらに `Interval::longs`、`Interval::doubles`、`Interval::chars`、`Interval::days`、
  `Interval::of` を呼びます。`Interval::of(a, b, true)` は `a..b` です。`false` なら終わりを含みません。

## Lazy

`xs.lazy` は、`Iterable` の値を、次の値が求められたときに1つずつ計算します（`onion.Lazy`）。
時間のかかる処理、数の多い値、終わりのない値に使います。

```onion
val hit = (1..1000).lazy.map { id -> id * id }.find { n -> n > 50 }   // 64, after 8 steps
Lazy::iterate(1) { n -> n * 2 }.takeWhile { n -> n < 100 }.toList     // [1, 2, 4, 8, 16, 32, 64]
val fib = Lazy::iterate(new Pair(0, 1)) { (a, b) -> new Pair(b, a + b) }.map { (a, _) -> a }
fib.take(6).toList                                                    // [0, 1, 1, 2, 3, 5]

var page = 0
val rows = Lazy::generate { page++; if page > 3 { null } else { [page, page * 10] } }.flatMap { p -> p }
rows.toList                                                           // [1, 10, 2, 20, 3, 30]
```

- 次のステップは別の `Lazy` を返し、まだ計算しません: `map`、`filter`、`filterNot`、`mapNotNull`、
  `flatMap`、`take`、`drop`、`takeWhile`、`dropWhile`、`distinct`、`chunked`、`zip`、`onEach`。
- `foreach` と、`Iterable` のほかのメソッドは、そのたびに最初から計算します。結果を取っておくには
  `toList` を使います。
- `Lazy::iterate(first) { x -> next }` と `Lazy::generate { ... }` は、最初の `null` で終わります。`null` を
  返さなければ、終わりがありません。`Lazy::iterate(node) { n -> n.parent() }` は、ノードから根までの道です。
  `Lazy::of(xs)` は `xs.lazy` と同じです。
- 終わりのないものには、`take(n)`、`find`、`first`、`any` のように、答えの出るものだけを
  求めてください。`toList` や `sum` は戻ってきません。

## Iterable のメソッド

すべての `Iterable` が持つメソッドです。範囲、`Deque`、`m.values()`、`List`、`Set` で使えます。
Onion で書かれたプレリュード（最初から読み込まれるライブラリ）にあります。インポートは不要です。
レシーバは `null` であってはいけません。
`onion.Iterables` クラスの代わりです。[1.0 への移行](../migration/pre-1.0.md)を参照してください。

```onion
val r = 1..5
r.toList()                                  // [1, 2, 3, 4, 5]。新しい変更可能な List
r.map((x: Int) -> x * 2)                    // [2, 4, 6, 8, 10]。新しい変更可能な List
r.filter((x: Int) -> x % 2 == 0)            // [2, 4]。新しい変更可能な List
r.foldl(0, (acc: Int, x: Int) -> acc + x)   // 15。要素がなければ初期値
r.exists((x: Int) -> x > 4)                 // 条件を満たす要素が1つでもあれば true
r.forAll((x: Int) -> x > 0)                 // すべての要素が条件を満たせば true（空でも true）
```

- `foldl` は左から順に畳み込みます: `f(f(f(init, x1), x2), x3)`。
- `exists` と `forAll` は、答えが決まった要素で止まります。
- `filter`、`exists`、`forAll` では、述語が返した `null` は `false` として扱います。
- 末尾ラムダでも書けます: `r.map { x -> x * 2 }`、`r.foldl(0) { acc, x -> acc + x }`。

### グループ分けや並べ替えなど

`List` の同じ名前のメソッドと同じ働きをします。レシーバは変わりません。

```onion
val r = 1..5
r.groupBy(x -> x % 2)                               // {1=[1, 3, 5], 0=[2, 4]}
r.groupBy(x -> x % 2, x -> x * 10)                  // {1=[10, 30, 50], 0=[20, 40]}。2つ目の関数が、入れる値を作る
r.countBy(x -> x % 2)                               // {1=3, 0=2}
r.partition(x -> x > 3)                             // [[4, 5], [1, 2, 3]]
r.sortedBy(x -> -x)                                 // [5, 4, 3, 2, 1]
r.sortedByDescending(x -> x)                        // [5, 4, 3, 2, 1]
r.sortedWith((a, b) -> b - a)                       // [5, 4, 3, 2, 1]
r.maxBy(x -> x % 4)                                 // 3
r.minBy(x -> x % 4)                                 // 4
r.sumBy(x -> x * 2)                                 // 30
r.count(x -> x > 3)                                 // 2
r.find(x -> x > 3)                                  // 4
r.flatMap(x -> [x, x])                              // [1, 1, 2, 2, ...]
r.mapNotNull(x -> if x > 3 { x } else { null })     // [4, 5]
r.associateBy(x -> "k" + x)                         // {k1=1, k2=2, ...}
r.associateWith(x -> x * x)                         // {1=1, 2=4, ...}
r.toMap(x -> new Pair(x, x * x))                    // {1=1, 2=4, ...}
r.join(", ")                                        // "1, 2, 3, 4, 5"
r.reduce((a, b) -> a * b)                           // 120
r.fold(100, (a, x) -> a + x)                        // 115; foldl と同じ
r.first()                                           // 1
r.last()                                            // 5
r.take(2)                                           // [1, 2]
r.drop(2)                                           // [3, 4, 5]
r.takeLast(2)                                       // [4, 5]
r.dropLast(2)                                       // [1, 2, 3]
r.scan(0, (a, x) -> a + x)                          // [0, 1, 3, 6, 10, 15]
r.takeWhile(x -> x < 3)                             // [1, 2]
r.dropWhile(x -> x < 3)                             // [3, 4, 5]
r.chunked(2)                                        // [[1, 2], [3, 4], [5]]
r.windowed(4)                                       // [[1, 2, 3, 4], [2, 3, 4, 5]]
r.windowed(3, 2)                                    // [[1, 2, 3], [3, 4, 5]]。2つずつずらす
r.zipWithNext((a, b) -> b - a)                      // [1, 1, 1, 1]。関数を省くと、隣どうしの組
r.splitAt(2)                                        // Pair([1, 2], [3, 4, 5])
r.zip(["a", "b"]).size                              // 組が2つ: Pair(1, a), Pair(2, b)
r.zip(["a", "b"], (n, s) -> s + n)                  // [a1, b2]
r.withIndex()                                       // {0=1, 1=2, ...}
r.mapIndexed((i, x) -> i * x)                       // [0, 2, 6, 12, 20]
r.forEachIndexed((i, x) -> println(i + ": " + x))
r.onEach(x -> println(x))                           // 関数を呼んでから、要素をそのまま返す
r.indexOfFirst(x -> x > 3)                          // 3
r.lazy()                                            // 同じ値を1つずつ計算する。上の Lazy を参照
r.indexOfLast(x -> x < 3)                           // 1。条件を満たす要素がなければ -1
r.findLast(x -> x < 3)                              // 2。条件を満たす要素がなければ null
r.reverse()                                         // [5, 4, 3, 2, 1]
r.reversed()                                        // 同じ結果。Java 17 でも使えます
r.filterIsInstance(Circle::class)                   // Circle である要素を List[Circle] で返します
r.distinct()                                        // [1, 2, 3, 4, 5]
r.distinctBy(x -> x % 2)                            // [1, 2]。キーごとに最初の要素
r.parallelMap(x -> x * x)                           // [1, 4, 9, 16, 25]。map と同じ結果を、同時に計算します
r.filterNot(x -> x > 3)                             // [1, 2, 3]
r.chunkWhile((a, b) -> b % 3 != 0)                  // [[1, 2], [3, 4, 5]]。false になる所で新しいリストを始めます
r.combinations(2)                                   // [[1, 2], [1, 3], ...]。2個の選び方のすべてで、10通りです
r.permutations()                                    // 要素の並べ方のすべて。n! 個になるので、要素が少ないときに使います
r.maxOf(x -> x * 2)                                 // 10。要素ではなく値を返します（要素は maxBy）
r.minOf(x -> x * 2)                                 // 2。maxOf と同じく、要素がなければ null
r.toSet()                                           // 要素の Set
r.any(x -> x > 4)                                   // true; exists と同じ
r.all(x -> x > 4)                                   // false; forAll と同じ
r.none(x -> x > 9)                                  // true
r.averageBy(x -> x * 2)                             // 6.0
r.mkString("-")                                     // "1-2-3-4-5"
r.contains(3)                                       // true
r.isEmpty()                                         // false
r.isNotEmpty()                                      // true
```

ここでの `maxBy`、`minBy`、`find`、`first`、`last`、`reduce` は `T?` を返します。該当する要素がなければ null です。
`take`、`takeWhile`、`first` は、必要な分だけを読みます。

自然な順序を持つ要素は並べ替えができ、数は平均を求められます。
要素がないとき、`min` と `max` は `NoSuchElementException` を投げ、`average` は `0.0` です。

```onion
val r = 1..5
r.sorted()              // [1, 2, 3, 4, 5]
r.sortedDescending()    // [5, 4, 3, 2, 1]
r.min()                 // 1
r.max()                 // 5
r.minOrNull()           // 1
r.maxOrNull()           // 5
r.isSorted()            // true。次の要素より大きい要素があれば false
r.average()             // 3.0
```

null になり得る要素と、表の行には次のメソッドがあります。

```onion
val found: List[Int?] = [1, null, 3]
val known: List[Int] = found.filterNotNull()    // [1, 3]
[[1, 2], [3, 4]].transpose()                    // [[1, 3], [2, 4]]。行の長さが違うと例外になります
```

### List と Set での `map`、`filter`、`toList`

`List` と `Set` は自分の `map`、`filter`、`toList` を持っています。
どれが呼ばれるかは、レシーバの宣言された型で決まります。

| 宣言された型 | `map`、`filter` | `toList` |
|--------------|-----------------|----------|
| `Set`、`HashSet`、`TreeSet` などの Set クラス | 新しい `Set` | 新しい `List` |
| それ以外すべて: `List`、`ArrayList`、`Range`、`ArrayDeque`、`Iterable` など | 新しい `List` | 新しい `List` |

### コレクションのメソッドは、変更できる新しいコレクションを返します

値に対して呼ぶコレクションのメソッドすべてに当てはまります。
たとえば `xs.take(2)`、`m.keys()`、`s.union(t)` です。レシーバは変わりません。
入れ子の結果（`groupBy`、`partition`、`zip`、`chunked`）も、新しく変更可能です。

```onion
val xs: List[Int] = [1, 2, 3]
val ys = xs.map { x -> x * 2 }
ys.add(8)                           // ys は [2, 4, 6, 8]。xs は変わりません
```

- **Java の不変コレクションのファクトリは例外です。** 変更不可のコレクションを返します。
- **読み取り専用の結果がほしいとき**は包みます: `java.util.Collections::unmodifiableList(xs.take(2))`。

`exists`、`forAll`、`foldl` はどのレシーバでも同じです。

### `fold`、`reduce`、`foldl` は初期値から始まります

`xs.fold(init, f)`、`xs.reduce(init, f)`、`foldl` の結果は、初期値か `f` が返した値です。
初期値が null でないプリミティブで、ラムダがプリミティブだけを返すなら、結果も null ではありません。
`Int` へ代入しても `[W0015]` は出ません。

```onion
val total: Int = xs.fold(0) { a, b -> a + b }        // 警告なし
val t: Int = keys.fold(0) { a, k -> m.get(k) }      // [W0015]: Map.get は null を返し得る
```

ラムダが `null` を返す場合は従来どおり `[W0012]`、初期値が `Int?` の場合は
従来どおり `E0070` です。次の場合は `[W0015]` が残ります。

- ラムダが `m.get(k)` のような Java の値を返す
- ラムダではない関数値を渡す
- `Objects::requireNonNullElse` など、ほかのジェネリックな static メソッド

### List のソート

```onion
val xs: List[Int] = [3, 1, 2]
xs.sort()                             // [1, 2, 3]。新しい変更可能な List で、xs は変わりません
xs.sort((a, b) -> b - a)              // xs が [3, 2, 1] になります。java.util.List 自身のメソッドで、その場で並べ替えます
val ys = xs.sort((a, b) -> a - b)     // [E0000]: このメソッドは void を返します
```

- `xs.sort()` は要素の自然順序を使います。要素は `Comparable` でなければなりません。
  `[new Object()].sort()` はコンパイルエラーです。
- キーで並べ替えたコピーが必要なら、`xs.sortedBy { x -> key }` を使います。

## Files モジュール

ファイル I/O（`onion.Files`）。テキストはどの JDK・プラットフォームでも UTF-8 で読み書きします。
別の文字コードには、`Files::readText(path, charset)` と `Files::writeText(path, content, charset)` に
`java.nio.charset.Charset` を渡します。パスは `String` でも `java.nio.file.Path` でも渡せます:

```onion
Files::readText("path.txt")            // ファイル全体を String として
Files::readLines("path.txt")           // List[String]
Files::eachLine("big.log") { line -> count(line) }   // 大きなファイル向け。メモリに置くのは1行ずつ
Files::withLines("big.log") { lines -> lines.filter { l -> "ERROR" in l }.take(10).toList }
                                       // 行を Lazy で渡す。10件目で読むのをやめ、ファイルを閉じる
Files::writeText("out.txt", content)
Files::writeLines("out.txt", lines)    // List[String] を1行ずつ書き込む
Files::appendText("out.txt", content)  // 追記。ファイルが無ければ新規作成
Files::readBytes(path) / Files::writeBytes(path, bytes)
Files::list("dir")                     // エントリ名の List
Files::listFiles("dir")                // java.io.File エントリの List
Files::glob("dir", "*.on")             // glob にマッチしたエントリ名
Files::walk("dir")                     // dir 以下の全ファイルを再帰的に（相対パス、ソート済み）
Files::delete(path) / Files::exists(path)
Files::isFile(path) / Files::isDirectory(path)
Files::mkdirs(path)                    // ディレクトリと不足する親ディレクトリを作成
Files::withTempDir { dir -> build(dir) } // ブロックの間だけの一時ディレクトリ。終わると削除
Files::replaceText(path, text)         // 1 回の操作で置き換える。書きかけの内容は誰にも見えない
Files::createTempDir("report")         // 空の一時ディレクトリを作り、そのパスを返す
Files::createTempFile("report", ".csv") // 空の一時ファイルを作り、そのパスを返す
Files::deleteDir(path)                 // ディレクトリを中身ごと削除
Files::size(path)                      // Long。バイト数（存在しなければ0）
Files::lastModified(path)              // Long。DateTime で使うエポックミリ秒（存在しなければ0）
Files::copy(src, dst)                  // dst が既にあれば置き換える
Files::move(src, dst)                  // 移動（リネーム）。dst が既にあれば置き換える
Files::copyDir(src, dst)               // ディレクトリを再帰的にコピー（dst が src の内部/同一なら拒否）
```

パス操作ヘルパー——ファイル名・親ディレクトリ・結合・拡張子:

```onion
Files::getFileName("a/b/c.txt")        // "c.txt"
Files::getParent("a/b/c.txt")          // "a/b"
Files::getAbsolutePath("a/b/c.txt")    // カレントディレクトリ基準の絶対パス
Files::joinPath("a/b", "c.txt")        // "a/b/c.txt"
Files::ext("report.txt")               // "txt"（拡張子。予約語を避けた名前）
Files::stem("report.txt")              // "report"
Files::withExtension("report.txt", "md")   // "report.md"
Files::relativeName("site", "site/css/a.css")   // "css/a.css"。区切りは常に /
```

### ファイルの監視

`Files::watch(path)` は、変わったファイルを知らせます。対象は、ディレクトリとその下のすべて、または 1 つのファイルです。

```onion
Files::watch("src") { changes ->       // 変更があるたびに動き、戻りません
  println("changed: " + changes)       // changed: [main.on, util/text.on]
}
```

処理を渡さないと `FileWatcher` を返します。変更は、尋ねたときに待ちます。

```onion
try (val watcher = Files::watch("src")) {
  val changes = watcher.next()         // 待ちます。変わったファイルを並べ替えて返します
  val more = watcher.next(1000L)       // 1 秒の間に変更がなければ、空のリストです
}
```

- リストには、追加、変更、削除されたファイルが入ります。名前の付け方は `Files::walk` と同じです。
- まとめて保存したファイルは、1 つのリストで届きます。
- `.git` やエディタの一時ファイルなど、ドットで始まるものは除きます。
- `watcher.close()` は、別のスレッドの `next()` を空のリストで終わらせます。
- ネットワークドライブや、コンテナにマウントしたディレクトリでも動きます。毎秒 10 回ほどファイルを調べ、
  数が多いときは間隔を空けます。

## Resources モジュール

Onionのスキームプレフィックス文字列リテラルの実体（`onion.Resources`）。デフォルトの静的
インポート対象なので、次のファクトリ関数はすべて非修飾で解決する——リテラル糖衣構文と
まったく同じように:

```onion
Resources::file(path)                  // file"path" / file(path) と同じ、FileResourceを返す
Resources::http(url)                   // http"url" / http(url) と同じ、HttpResourceを返す
Resources::re(pattern)                 // re"pattern" / re(pattern) と同じ、コンパイル済みPattern
Resources::duration(text)              // duration"text" / duration(text) と同じ、java.time.Duration
```

`file"x"` は非修飾呼び出し `file("x")` に脱糖される。動的なパスには関数形式をそのまま使う
（`file(pathVariable)`）——リテラルと関数呼び出しは完全に等価。`http"…"` / `http(url)`、
`re"…"` / `re(pattern)` も同様。

`duration"1h30m"` は時間の長さです。単位は `w`、`d`、`h`、`m`、`s`、`ms` です。
リテラルが時間の長さとして読めなければ、コンパイルエラー（E0131）になります。
外から来た文字列には `Format::parseDuration` を使います。読めないときは例外ではなく `null` を返します。
時間の長さを受け取るのは次の関数です。

```onion
Timing::sleep(duration"1.5s")
val cleanup = Concurrent::every(duration"1m") { store.purge() }
Future::delay(duration"200ms")
f.timeout(duration"2s")
f.awaitTimeout(duration"2s")
Http::request("GET", url).timeout(duration"5s")
```

時間の長さは `java.time.Duration` です。`+`、`-`、比較のほかに、`timeout * 2`、`length / 3`、`-offset` と書けます。
`elapsed / total` は `Double` になります。

## FileResource

`file"…"` リテラル（動的な形式: `file(path)`）が返すオブジェクトで、`onion.Resources::file`
が生成する。1つのファイルパスと、そのファイルに対する読み書き操作をまとめたもの——どの
ゲッターを呼ぶかでパース方法が決まる:

```onion
val f = file"data.csv"
f.path()                               // 元のパス文字列、"data.csv"
f.exists()                             // Boolean

f.text()                               // ファイル全体を String として（UTF-8）
f.lines()                              // List[String]
f.eachLine { line -> println(line) }   // 全体を読み込まずに1行ずつ
f.json()                               // パース済みの JSON 値（Json::parse を参照）
f.csv()                                // List of List of String（Csv::parse を参照）
f.xml()                                // ファイルを Xml::parseBytes したもの
f.toml()                               // テキストを Toml::parse したもの
f.yaml()                               // テキストを Yaml::parse したもの
f.csv(Order::doc())                    // Outcome[List[Order]]（Csv::parse を参照）
f.csvRows()                            // List of Map、ヘッダー -> 値（Csv::parseWithHeader を参照）

f.write("new content")                 // ファイルの内容を置き換える
f.append("more\n")                     // 追記。ファイルが無ければ新規作成
```

上記の固定ゲッターは、ファイルを何として読めるかの集合を閉じている。`read(shape)` は
その集合を開く——パース方法は渡した `Shape[T]` が決め、読み取りに失敗すると生成される
`Defect` にこのファイルのパスが乗る（＝*どのファイルか*がわかる）:

```onion
val o: Outcome[Config] = file"app.json".read(shape)     // 例外ではなく Outcome[T]
```

`readLossless(shape)` はロスレス版——`Lossless::edit`/`render` と組み合わせて、コメント・
空白・キー順序を保ったまま1つの値だけを書き換える、設定用レンズの読み取り半分:

```onion
val lossless: Outcome[Lossless[Config]] = file"app.conf".readLossless(shape)
```

`eachLine(shape)` は1行につき1つの値を読み、パースできた行と、できなかった行それぞれの
`Defect`（ファイル中の該当行に位置づけられる）を両方保持する:

```onion
val results: List[Outcome[Row]] = file"data.log".eachLine(shape)
```

## Csv モジュール

RFC 4180 準拠の自己完結型 CSV パース・シリアライズ（`onion.Csv`、自動インポート済み）——引用フィールド・カンマ/改行を含む値・二重引用符に対応。閉じられていない引用フィールドは、入力の残りを飲み込まず、引用が始まった行を示す `IllegalArgumentException` を投げる。

```onion
val rows = Csv::parse(text)                  // List of List of String
val recs = Csv::parseWithHeader(text)        // List of Map（ヘッダー -> 値）
                                             // 重複ヘッダーは最後の列を使う。
                                             // 前の列に異なる値があると IllegalArgumentException

Csv::column(rows, 0)                          // 位置指定で1列取得
Csv::columnByName(recs, "age")                // ヘッダー名で1列取得

val out  = Csv::stringify(rows)               // rows -> CSV テキスト。セルはどの値でもよく、null は空になる
val out2 = Csv::stringifyWithHeader(recs)     // records -> CSV（parseWithHeader の逆）
```

行を自分のレコードとして読むには、レコードの JSON の shape を渡します：

```onion
enum Kind { FOOD, RENT }
record Order(id: Int, orderDate: java.time.LocalDate, amount: java.math.BigDecimal, kind: Kind, note: String?) {
  shape doc = json
}

Csv::parse(text, Order::doc()) match {
  case Ok(orders) => println(orders.map { o -> o.amount() }.sum)
  case Bad(defects) => println(defects.join("\n"))   // <input>:3: amount: expected a decimal number, found "x"
}
print(Csv::stringify(orders, Order::doc()))          // 逆方向。ヘッダー行も付く
val fromFile = file"orders.csv".csv(Order::doc())    // defect がファイル名を示す
```

- `orderDate` は、列 `orderDate` を読みます。その列がなければ、大文字小文字、空白、`_`、`-` だけが違う列（`order_date` や `Order Date`）を読みます。
- 空のセルは、`T?` なら null、既定値のある成分なら既定値になります。
- ほかの列と空行は読み飛ばします。
- 合わないセルは、最初の1つだけでなく、すべて報告します。
- 成分に書けるのは、スカラー、日付、enum、`BigDecimal` です。リストとレコードは書けません。

合わない行があっても、読めた行を使うには、行ごとに読みます：

```onion
val rows = Csv::parseEach(text, Order::doc())        // List of Outcome[Order]
val good = Outcome::values(rows)                     // 読めた注文
Outcome::defects(rows).forEach { d -> println(d) }   // 読めなかった行の理由
```

メモリに収まらない大きなファイルは、1行ずつ読みます：

```onion
val paid = Csv::withRecords("orders.csv") { orders ->
  orders.filter { o -> o["state"] == "paid" }.sumBy { o -> o["amount"].toDouble() }
}
val items = Csv::withRecords("orders.csv", Order::doc()) { orders ->   // 1件ごとに Outcome[Order]
  orders.mapNotNull { o -> o.orNull() }.sumBy { o -> o.amount() }
}
val wide = Csv::withRows("orders.csv") { rows -> rows.count { r -> r.size > 10 } }
```

- ブロックは [`Lazy`](#lazy) を受け取ります。ブロックの結果が、呼び出しの結果になります。
- ファイルは、ブロックが終わると閉じます。行を取っておくには、`Lazy` そのものではなく `toList` を使います。

## Proc モジュール

スクリプト向けのプロセス実行（`onion.Proc`）:

```onion
val r = Proc::capture("git", "status")  // r.status() / r.stdout() / r.stderr() / r.succeeded() / r.failed()
r.lines()                               // stdout を List[String] で
Proc::run("ls", "-la")                  // stdout を String で取得（失敗時は例外）
Proc::exec("make", "build")             // 終了コード、出力はそのまま素通し
Proc::run(["git", "log"] + options)     // どの関数も、コマンドを List でも受け取る
Proc::captureIn("/tmp", "ls")           // ...In 系は作業ディレクトリを指定
Proc::runIn("/tmp", "ls")               // run と同様だが、指定した作業ディレクトリで実行
Proc::execIn("/tmp", "make", "build")   // exec と同様だが、指定した作業ディレクトリで実行
```

各コマンドはシェルを介さず直接実行される。パイプ・リダイレクト・`&&` を含む1つの文字列は、
OS にそのままリテラルな1引数として渡され、シェルには解釈されない。シェル構文を使うには、
シェルを明示的に起動する: `Proc::capture("sh", "-c", "ls | wc -l")`.

引数以外の指定が必要なコマンドは `Proc::command` で組み立てます：

```onion
val sorted = Proc::command("sort", "-r")
  .input("b\na\n")              // 標準入力。指定しなければ空
  .env("LC_ALL", "C")           // 引き継いだ環境変数に追加する。null なら取り除く
  .dir("/tmp")                  // 作業ディレクトリ
  .timeoutSeconds(5)            // timeoutMillis(n) もある
  .run()                        // 上と同じく capture() と exec() もある
```

- 各ステップは新しいコマンドを返します。途中のものを取っておいて何度でも実行できます。
- 制限時間を過ぎたコマンドは、それが起動したプロセスごと止まります。このとき `run()` と
  `exec()` は例外を投げます。`capture()` は `timedOut()` が true の結果を返します。

終わるのを待たない実行のしかたも、2つあります。

```onion
val status = Proc::command("make", "test").eachLine { line -> println("> " + line) }

try (val api = Proc::command("node", "api.js").start()) {
  println(Http::get("http://localhost:3000/health"))
}                                       // ここで止まる
```

- `eachLine` は、stdout の行が届くたびにブロックを実行し、終了コードを返します。ブロックが例外を
  投げると、コマンドを止めます。
- `start()` は `Proc.Running` を返します。`isRunning()`、`pid()`、`await()`（終了コード）、`stop()`、
  `timedOut()` があります。`stop()` は、コマンドが起動したプロセスも止めます。5秒たっても残って
  いれば、強制終了します。
- `start { line -> ... }` は、stdout の各行に対してもブロックを別のスレッドで実行します。サーバーの
  「listening」を待つときに使えます。
- stderr はコンソールに出ます。`start()` の stdout も同じです。

## Args モジュール

コマンドライン引数のパース（`onion.Args`）:

```onion
val parsed = Args::parse(args)
parsed.flag("verbose")                  // --verbose
parsed.option("out", "a.out")           // --out path（デフォルト値付き）
parsed.option("out")                    // --out path。無ければ null
parsed.intOption("level", 3)              // 省略時のみ既定値。"--level x" は例外
parsed.positional()                     // オプション以外の引数の List
```

`positional()` の前に `flag`/`option` を呼んでください。`--name value` はオプションにも、
フラグと位置引数にも読めるため、問い合わせの時点で決まります。先に読んだ `positional()` にはその値が入りません。

## Cli モジュール

トップレベルの `def main(...)` と `tool` が引数を読むのに使うものです（`onion.Cli`。
[ツール・ケーパビリティ・エフェクト](../guide/tools.md)を参照）。自分で引数を読むには、上の `Args` を使います。
`Cli` は、生成されるコードと同じ規則で読みたいスクリプトのためのものです。

```onion
import { onion.Cli; }

// spec の各要素: "name"（位置引数）、"name="（--name VALUE）、"name?"（--name スイッチ）
val args: String[] = Cli::parse(rawArgs, "path,top=,verbose?")

// "name*" は残りの引数をすべて受け取り、"name*=" は繰り返し指定できるフラグ
val more: String[] = Cli::parse(rawArgs, "files*,tag*=")
val files = Cli::listOf("<files>", "String", more[0])       // 値のリスト
val levels = Cli::constants("tag", Level::class, Cli::listOf("tag", "String", more[1]))  // enum のリスト

Cli::parseInt("count", "5")             // 型変換。不正な値では例外ではなく
Cli::parseLong("size", "100")           // usage メッセージを出して終了する
Cli::parseDouble("ratio", "3.14")
Cli::parseBoolean("loud", "true")       // Boolean::parseBoolean と異なり true/false のみ許可

Cli::rest(rawArgs, 2)                   // インデックス2以降の残りの位置引数（String[] rest 用）
Cli::requireArgs(rawArgs, 1, "<name> [more...]")  // 引数が1個未満なら usage を出して終了

Cli::kebab("makeSample")                // "make-sample": usage に表示するフラグの綴り
```

フラグの要素は、名前そのものと kebab-case の綴りの両方に一致します。
`"makeSample?"` は `--make-sample` と `--makeSample` を受け付けます。

`Cli::tryParse(args, specString)` は `Outcome[String[]]` を返します。何も表示せず、終了もしません。

## コレクションのメソッド一覧

リスト、集合、マップ、配列は、import なしで次のメソッドを持ちます。

```onion
xs.map { x -> x * 2 }.filter { x -> x > 0 }
people.sortedBy { p -> p.age() }        // 年齢の昇順に並べた新しい List
people.sortedBy { p -> [-p.age(), p.name()] }   // 年齢の降順、同じなら名前順
```

キーに List や `Pair` を渡すと、前の部分から順に比べます。null のキーは先頭に来ます。

配列に使うと `List` が返ります。`Int[]` や `Byte[]` でも同じです。`bytes.map { b -> b & 0xff }` は `List[Int]` です。

### コレクションを作る

| 作るもの | 書き方 |
|---|---|
| リスト | `[1, 2, 3]`。空なら型を宣言して `[]` |
| マップ | `["a": 1]`。空なら型を宣言して `[:]` |
| 集合 | `[1, 2].toSet`、または `new HashSet[Int]()` |
| 連続した整数 | `0..<5`（リストにするなら `(0..<5).toList`） |
| 間隔をあけた整数 | `(0..<10).step(2)`。結果は `[0, 2, 4, 6, 8]` |
| マップのエントリ | `new AbstractMap.SimpleEntry[String, String]("name", "Alice")` |
| 配列からリスト | `args.toList` |
| 変更できないリスト | `Collections::unmodifiableList(xs)` |

`Colls::` というクラスは呼び出せません。`Colls::map(xs, f)` は E0003 です。`xs.map(f)` と書いてください。

### List・Set・Map のユーティリティ

どれもパイプラインとしてつなげられます。

```onion
xs.concat(ys)                     // xs の要素に続けて ys の要素
xs + ys                           // concat と同じ（xs.plus(ys)、xs += ys も可）。新しい List
xs * 3                            // 要素を 3 回くり返した新しい List。[0] * 9 は 0 が 9 個（xs.times(3) も可）
xs - ys                           // ys にある要素をすべて除いた新しい List（xs.minus(ys)、xs -= ys も可）
xs.associateBy { x -> key(x) }    // キー -> 要素 の Map。同じキーなら後の要素が残る
xs.associateWith { x -> f(x) }    // 要素 -> f(要素) の Map。順序は保たれる
xs.toMap { x -> new Pair(k, v) }  // 組から作る Map。同じキーは後が残る
xs.toMap({ x -> k }, { x -> v })  // 同じ Map を、キーの関数と値の関数から作る
xs.indexOfFirst { x -> x > 6 }    // 条件に合う最初の位置。無ければ -1
xs.maxOrNull()  // max()/min() と同じだが、空の List では null
xs.minOrNull()
foreach (i, x) in xs.withIndex() { ... }   // withIndex(): 添字 -> 要素 の順序付き Map
xs.mapNotNull { x -> f(x) }       // map。f が返した null は除く
xs.filterIsInstance(Circle::class) // Circle である要素。List[Circle] になる
xs.reversed()                     // 後ろから前へ。(1..3).reversed() も可
xs.mapIndexed { i, x -> x + i }   // 添字付きの map
xs.forEachIndexed { i, x -> ... } // 添字付きの forEach
[[1, 2], [3, 4]].flatten()        // [1, 2, 3, 4] - ネストを1段階解消。マップの `m.values.flatten`、セットや範囲のリストでも使えます
xs.flatMap { x -> [x, x] }        // 各要素をリスト、Set、範囲（`1..x`）などに写してから1段階平坦化する
                                   // （bind はその別名で、do[List] { x <- xs; ... } が使う）
xs.partition { x -> x > 1 }       // [matching, nonMatching] - 2つの List
xs.zip(ys)                        // List[Pair[A, B]]。`foreach (x, y) in xs.zip(ys)` と書ける
xs.zip(ys) { x, y -> x * y }      // 組ごとに関数を適用した結果
xs.toSet()                        // xs の要素から作った Set
xs.distinct()                     // 重複を除去、最初に出現した順を保持
xs.slice(0, 2)                    // [0, 2) の部分リスト、範囲内にクランプ
xs.sorted()                       // 昇順の新しい List（要素は Comparable である必要がある）
xs.sortedDescending()             // 降順の新しい List
xs.sortedByDescending { x -> x }  // sortedBy と同様だが降順
xs.head()                         // 先頭要素、空ならnull（first の別名）
xs.first()                        // 先頭の要素、空ならnull
xs.last()                         // 末尾の要素、空ならnull
xs.tail()                         // 先頭要素を除いた残り（空リストでは例外）
xs.take(2) / xs.drop(1)           // 先頭 n 個 / 先頭 n 個を除いた残り。n は範囲内に丸められる
xs.takeLast(2) / xs.dropLast(1)   // 末尾 n 個 / 末尾 n 個を除いた残り。n は範囲内に丸められる
xs.takeWhile { x -> x < 3 }       // 述語を満たす先頭の連続部分
xs.dropWhile { x -> x < 3 }       // その先頭の連続部分を取り除いた残り
xs.zip(ys)                        // Pair(x0, y0), Pair(x1, y1), ... - 短い方に合わせて切り詰め
xs.zip(ys).toMap()                // x0 -> y0, ... の Map。Pair か Map.Entry のリストから作る。同じキーは後が残る
xs.groupBy { x -> x % 2 }         // キーごとの要素の List を値に持つ Map
xs.join(", ", "[", "]")           // "[1, 2, 3]" - 前後に文字列を付ける
xs.join(", ") { x -> "n#{x}" }    // "n1, n2, n3" - 各要素に関数を適用した結果をつなぐ
xs.mkString(", ")                 // "1, 2, 3" - 要素を文字列として連結（join は別名）
xs.isNotEmpty()                   // true - isEmpty の否定
m.filterMap { k, v -> k == "name" }   // 条件に合うエントリだけの Map
xs.any { x -> x > 1 }             // いずれかの要素が条件を満たせば true
xs.all { x -> x > 0 }             // すべての要素が条件を満たせば true
xs.none { x -> x > 5 }            // どの要素も条件を満たさなければ true
xs.find { x -> x > 1 }            // 最初に条件を満たす要素、なければ null
xs.reduce { a, b -> a + b }       // 左から順にまとめた値。空のリストなら null
xs.forEach { x -> println(x) }    // 各要素に対して処理を実行、戻り値なし
xs.count { x -> x > 1 }           // 条件を満たす要素の数
xs.scan(0) { acc, x -> acc + x }  // [0, x0, x0 + x1, ...] - 途中の結果も残す fold
xs.reverse()                      // 要素を逆順にした新しい List
xs.contains(2)                    // いずれかの要素が2と等しければ true
xs.isEmpty()                      // 要素が1つもなければ true
xs.size()                         // 要素数
m.get("key")                      // "key" に対応する値、なければ null
m.containsKey("key")              // "key" というエントリがあれば true
args.toList                       // Java配列（例: main の String[]）を List に変換
arr.fill(0)                       // 配列のすべての要素を 0 にする
xs.toIntArray                     // List[Int] を Int[] に変換。toLongArray、toDoubleArray、toByteArray もある
```

`contains`、`isEmpty`、`size`、`get`、`containsKey`、`forEach` は、コレクション自身の Java のメソッドです。
Java から来たリストが `null` かもしれないときは、`xs?.forEach(action)` と書きます。

### バッチ化・ウィンドウ化・セレクタ集計

これらもパイプラインとしてつなげられます。

```onion
xs.chunked(3)                     // [[1,2,3],[4,5,6],[7]] - 最大3件のバッチ、最後は少なくなることがある
xs.windowed(3)                    // [[1,2,3],[2,3,4],[3,4,5]] - 1要素ずつスライドする窓
ps.sumBy((p) -> p.age())          // Int - セレクタの合計。sum と同じく型はセレクタの型（Long, Double, ...）
ps.averageBy((p) -> p.age())      // Double - セレクタの平均、空なら0.0
ps.maxBy((p) -> p.age())          // キーが最大の要素、空ならnull
ps.minBy((p) -> p.born())         // キーが最小の要素。キーは数、日付、金額、文字列など

xs.chunked(2).map { b -> (b as List).size() }   // 他のパイプライン段と同様に連結できる
```

## Http

HTTPクライアントユーティリティ（Java 11+ の HttpClient を使用）。

### GET リクエスト

```
Http::get(url): String
Http::get(url, headers): String    // headers: ["Name1", "Value1", ...]
```

### POST リクエスト

```
Http::post(url, body): String
Http::postJson(url, jsonBody): String    // Content-Type: application/json を設定
Http::post(url, body, headers): String   // headers は get と同じ
```

### Response オブジェクト

```
Http::getResponse(url): Response                  // ボディだけでなく status/body/headers を返す
Http::getResponse(url, headers): Response         // headers は get と同じ
Http::postResponse(url, body): Response
Http::postResponse(url, body, headers): Response
```

`Response` は `status(): Int`、`body(): String`、`headers(): List` のアクセサ
（括弧なしの `r.status` も同じメソッドを呼ぶ）と、
`isOk(): Boolean`（2xx）・`isError(): Boolean`（4xx/5xx）のヘルパー、
`header(name): String?`（そのヘッダーの最初の値。大文字小文字を区別しない）を持つ。
ボディだけでなくステータスコードやヘッダーが必要なときに使う。

### リクエストビルダー

任意のメソッド・独自ヘッダー・ボディ・タイムアウトが必要なら、リクエストを組み立てて `send()` する。
`send()` は `Result[Http.Response, Http.HttpFailure]` を返し（上の「Result モジュール」を参照）、
二つの結果を区別して保つ:

- **`Ok(response)`**: サーバーが応答した。*ステータスが何であっても*そうなる。404 や 500 も
  `Ok` なので、`Response` の `status`・`isOk()`・`isError()` で確認する。
- **`Err(failure)`**: 応答が得られなかった。`Http.HttpFailure` がその理由を表す。

```
val r = Http::request("POST", "https://api.example.com/v1/messages")
  .header("content-type", "application/json")
  .header("x-api-key", key)
  .body(json)
  .timeoutSeconds(120)
  .send()                                  // Result[Http.Response, Http.HttpFailure]

if r.isOk() {
  val res = r.get()
  if res.isError() {
    IO::println("the API said no: #{res.status} #{res.body}")
  } else {
    IO::println(res.body)
  }
} else {
  val f = r.getError()
  f.kind() match {
    case "timeout" => IO::println("gave up after 120 s")
    case "connect" => IO::println("could not reach #{f.url()}: #{f.message()}")
    case _ => IO::println("connection broke: #{f.message()}")
  }
}
```

二つの結果はケースでマッチすることもできる。束縛は `Result` の型引数から型が決まるので、
`ok.value()` は `Http.Response`、`no.error()` は `Http.HttpFailure` になり、`match` に `case _` は
要らない:

```
Http::request("GET", url).send() match {
  case ok: Result.Ok => IO::println("HTTP #{ok.value().status}")
  case no: Result.Err => IO::println("no response (#{no.error().kind()})")
}
```

いつもの `Result` のコンビネーターが使える。`fold` は二つの結果を一つにまとめ、`map` は
レスポンスの中身に手を入れる。`do[Result]` はリクエストを連ね、応答が得られなかった最初の
ところで止まる:

```
val line = r.fold((f) -> "no response: #{f.kind()}", (res) -> "HTTP #{res.status}")
val body = r.map { res -> res.body }.getOrElse("")
val both = do[Result] {
  a <- Http::request("GET", urlA).send()
  b <- Http::request("GET", urlB).send()
  yield a.status + b.status
}
```

「応答なし」なら単にプログラムを止めたいスクリプトでは `sendOrThrow()` を使う。これは
`Response` を返し、元の例外（`java.net.http.HttpTimeoutException` か、その他の
`java.io.IOException`）をそのまま投げ直す。`send().getOrThrow()` の場合は、失敗の文面を
`RuntimeException` で包むことになる。

```
Http::request(method, url): Http.Request   // メソッドは書いたとおりに送る: "GET", "PUT", "PATCH", ...
  .header(name, value)                     // ヘッダーを追加（同じ名前を二度書けば二つ送る）
  .headers(pairs)                          // ["Name1", "Value1", ...] を追加
  .body(text)                              // UTF-8 のボディ。指定しなければボディなし
  .bodyBytes(bytes)                        // テキストではないボディ
  .form(form)                              // フォーム。Content-Type も付く（下を参照）
  .timeoutSeconds(n) / .timeoutMillis(n)   // リクエスト単位のタイムアウト（既定: なし）
  .send(): Result[Http.Response, Http.HttpFailure]
  .sendOrThrow(): Http.Response            // 応答がなければ例外
  .download(path): Long                    // ボディをファイルに書き、サイズを返す

Http.HttpFailure                           // 値であり、投げられることはない
  .kind(): String                          // "timeout" | "connect" | "io"
  .isTimeout() / .isConnect(): Boolean
  .method() / .url() / .message(): String
  .cause(): Throwable                      // 元になった例外
```

**フォームとアップロード。** `Http::form()` は、ブラウザがフォームで送る内容を組み立てます。

```onion
Http::request("POST", "https://example.com/cats")
  .form(Http::form().field("title", "Cat").file("photo", "cat.png"))
  .send()
```

- ファイルがあれば `multipart/form-data`、なければ `application/x-www-form-urlencoded` で送ります。
- `file(name, path)` は、その場でファイルを読み、名前から種類を決めます。
  手元のバイト列は `file(name, fileName, contentType, bytes)` で渡します。
- 同じ名前のフィールドを二度書くと、二つ送ります。呼ぶたびに新しいフォームを返すので、共通部分を使い回せます。
- フォームの内容はメモリに置きます。

- `kind` は次のいずれか:
  - `"timeout"`: リクエスト単位のタイムアウトが経過した。
  - `"connect"`: 接続できなかった。拒否・ホスト不明・到達不能・30 秒の接続タイムアウト・
    TLS ハンドシェイク失敗がこれに当たる。
  - `"io"`: 送受信の途中で接続が壊れた。
- 接続そのものは、リクエスト単位のタイムアウトの有無にかかわらず 30 秒で打ち切られる。
- `Request` は不変。各ステップは新しい `Request` を返すので、認証ヘッダー付きの土台を
  共有して拡張できる。
- プログラミングの誤りは「結果」ではないので、`send()` ではなくそれを書いたステップで
  `IllegalArgumentException` を投げる。対象は次のとおり:
  - 不正な URL やメソッド
  - null のヘッダー名・値
  - JDK クライアントが自分で管理するヘッダー（`Host`・`Content-Length` など）
  - 正でないタイムアウト
- 利用者の入力など、プログラムの外から来た URL の不正はプログラミングの誤りではない。先に
  `if !Http::isUrl(text) { ... }` で確かめる。見るのは文字列だけなので、ホストが自分のネットワークの
  内側にあることもある。
- 効果: 組み立ては pure。`send()`/`sendOrThrow()` は `net`、`download` は `net` と `write`。`--plan` はビルダーの
  ステップをたどってリテラル URL まで戻り、そのホストを示す（`net api.example.com`）。

### バイナリのボディとダウンロード

```
Http::getBytes(url): byte[]
Http::download(url, path): Long          // ディスクへ順に書き、サイズ（バイト）を返す
response.bytes(): byte[]                 // どの Http.Response にもある
```

- `getBytes` と `download` は、2xx 以外のステータスで `IOException` を投げる。エラーページが
  ファイルとして保存されることはない。
- `download` は、ボディ全体をメモリに持たない。ファイルは全部届いてから現れるので、途中で接続が
  切れても元のファイルはそのまま残る。
- ヘッダーが必要なダウンロードにはビルダーを使う:
  `Http::request("GET", url).header("Authorization", "Bearer t").download("report.pdf")`。
- `response.body()` はサーバが示した文字コードでデコードする。示されなければ UTF-8 を使う。

### その他のメソッド

```
Http::put(url, body): String
Http::delete(url): String
```

### WebSocket クライアント

`Http::webSocket(url)` は、双方が好きなときに送れる接続を開きます。

```onion
import { onion.Http }

try (val socket = Http::webSocket("wss://example.com/feed", ["Authorization", "Bearer t"])) {
  socket.send("subscribe")
  socket.eachText { text -> println(text) }
}
```

| メソッド | 動作 |
|---|---|
| `send(text)`、`send(bytes)` | メッセージを送ります |
| `receive()` | 次のメッセージを待ち、文字列で返します。接続が閉じた後は null です |
| `receive(millis)` | その時間が過ぎると、あきらめて null を返します。閉じたかどうかは `isOpen()` で分かります |
| `receiveBytes()` | 次のメッセージをバイト列で返します |
| `eachText { text -> }` | 接続が閉じるまで、メッセージごとに動きます |
| `close()`、`isOpen()`、`closeStatus()` | 接続を終えます。開いているかどうかを返します。相手が閉じたときのステータスを返します |

- ヘッダーは省略できます。名前と値を交互に並べます。
- 接続できないと `IOException` です。サーバが断ったときは、ステータスも示します（`the server answered 404`）。
- 途中で接続が切れると、`receive()` が `IOException` を投げます。正常に終わったときは null です。
- メッセージは、受け取るまで順に待ちます。1000 件たまると、送る側も待ちます。

### URL ユーティリティ

```
Http::isUrl(str): Boolean                // 絶対形式の http・https の URL かどうか
Http::encodeUrl(str): String
Http::decodeUrl(str): String            // Codec::urlDecode と同じ
Http::buildQuery(params): String        // params: キーと値を交互に並べる
Http::buildUrl(baseUrl, params): String // "?"/"&" + buildQuery(params) を付加
```

### 例

```
val response: String = Http::get("https://api.example.com/data");
val data: Object = Json::parse(response);

val postResponse: String = Http::postJson(
  "https://api.example.com/users",
  "{\"name\": \"Bob\"}"
);
```

## HttpResource

`http"…"` リテラル（動的な形式: `http(url)`）が返すオブジェクトで、`onion.Resources::http`
が生成する。1つの URL と、そのエンドポイントに対するリクエストメソッドをまとめたもの——
フェッチしてパースするパイプラインが1つの式で書ける:

```onion
val h = http"https://api.example.com/users"
h.url()                                 // 元の URL 文字列

h.get()                                 // GET、レスポンスボディを String として
h.get(["Authorization", "Bearer t"])    // ヘッダー付き GET（名前と値を交互に並べる）
h.getJson()                             // GET、ボディを JSON としてパース（Json::parse を参照）
h.bytes()                               // GET、ボディを byte[] として。2xx 以外は例外
h.download("users.zip")                 // GET してファイルへ順に書く。2xx 以外は例外

h.post("body text")                     // POST、レスポンスボディを String として
h.postJson("{\"name\": \"Bob\"}")       // Content-Type: application/json を付けて POST
h.put("body text")                      // PUT、レスポンスボディを String として
h.delete()                              // DELETE、レスポンスボディを String として
```

`read(shape)` はエンドポイントに GET し、渡した `Shape[T]` でボディをパースする——
失敗（通信エラーでもパース失敗でも）した場合に生成される `Defect` にこの URL が乗る
（＝*どのエンドポイントか*がわかる）:

```onion
val o: Outcome[Config] = http"https://api.example.com/config".read(shape)   // 例外ではなく Outcome[T]
```

`eachLine(shape)` はエンドポイントに GET し、レスポンスボディの1行につき1つの値を読む。
パースできた行と、できなかった行それぞれの `Defect`（レスポンス中の該当行に位置づけ
られる）を両方保持する。通信エラーは単一の defect になり、例外にはならない:

```onion
val results: List[Outcome[Row]] = http"https://api.example.com/feed".eachLine(shape)
```

`request(method)` は、この resource 自身の URL を引き継いだ状態で `Http::request` の
フルビルダーへ切り替える——上の固定メソッドでは足りないもの（ヘッダー、タイムアウト、
任意メソッドでのボディ、レスポンスのステータス）が必要になったとき用:

```onion
val res = http"https://api.example.com/x".request("GET")
  .header("Authorization", "Bearer t")
  .timeoutSeconds(5)
  .send()                                // Result[Http.Response, Http.HttpFailure]
```

---

## DateTime

エポックミリ秒を使った日時ユーティリティ。

### 現在時刻

```
DateTime::now(): Long              // 現在のエポックミリ秒
DateTime::nowString(): String      // ISO 形式（ローカルタイムゾーン）
DateTime::nowString(pattern): String
```

### パース

```
DateTime::parse(isoString): Long
DateTime::parse(dateTime, pattern): Long
```

`parse(isoString)` は `2026-11-11`、`2026-11-11T10:00[:00]`(ローカルゾーン)、`Z` やオフセット付き(`2026-11-11T10:00:00+09:00`)を受け付けます。オフセット付きは正確な時刻になります。

### フォーマット

```
DateTime::format(epochMillis): String
DateTime::format(epochMillis, pattern): String
```

### 構成要素

```
DateTime::year(epochMillis): Int
DateTime::month(epochMillis): Int       // 1-12
DateTime::day(epochMillis): Int         // 1-31
DateTime::hour(epochMillis): Int        // 0-23
DateTime::minute(epochMillis): Int      // 0-59
DateTime::second(epochMillis): Int      // 0-59
DateTime::dayOfWeek(epochMillis): Int   // 1=月曜, 7=日曜
DateTime::dayOfYear(epochMillis): Int   // 1-366
```

### 演算

```
DateTime::addDays(epochMillis, days): Long
DateTime::addHours(epochMillis, hours): Long
DateTime::addMinutes(epochMillis, minutes): Long
DateTime::addSeconds(epochMillis, seconds): Long
DateTime::addMonths(epochMillis, months): Long
DateTime::addYears(epochMillis, years): Long
```

`addDays`・`addMonths`・`addYears` は暦の日付を進め、ローカル時刻を保ちます。夏時間の切り替えをまたいでも同じです。`addHours`・`addMinutes`・`addSeconds` は経過時間を足します。

### 比較

```
DateTime::diff(time1, time2): Long        // ミリ秒単位の差分
DateTime::diffDays(time1, time2): Int
DateTime::diffHours(time1, time2): Long   // hours / minutes / seconds は整数値
DateTime::diffMinutes(time1, time2): Long
DateTime::diffSeconds(time1, time2): Long
DateTime::isBefore(time1, time2): Boolean
DateTime::isAfter(time1, time2): Boolean
DateTime::dayName(epochMillis): String    // "Friday"（英語、ロケール非依存）
DateTime::monthName(epochMillis): String  // "March"
```

### ファクトリ

```
DateTime::of(year, month, day): Long
DateTime::of(year, month, day, hour, minute, second): Long
DateTime::today(): Long                 // = startOfDay(now())
DateTime::startOfDay(epochMillis): Long
DateTime::endOfDay(epochMillis): Long
```

### 例

```
val now: Long = DateTime::now();
IO::println("今日: " + DateTime::format(now, "yyyy-MM-dd"));

val tomorrow: Long = DateTime::addDays(now, 1);
IO::println("明日: " + DateTime::format(tomorrow));

val birthday: Long = DateTime::of(1990, 5, 15);
val age: Int = DateTime::diffDays(now, birthday) / 365;
```

---

## Mail

SMTPサーバーを通してメールを送ります。

```onion
val mail = Mail::server("smtp.example.com", 587).login("shop@example.com", password)

mail.send(Mail::message("Shop <shop@example.com>", "ann@example.org", "ご注文", "発送しました。")
  .html("<p><b>発送</b>しました。</p>")
  .attach("invoice.pdf"))
```

| メッセージのメソッド | |
|---|---|
| `to(a)`、`cc(a)`、`bcc(a)` | 宛先を1つ足す。`bcc` はほかの人に見えない |
| `replyTo(a)`、`header(name, value)` | 返信先、そのほかのヘッダー |
| `html(text)` | 同じ内容のHTML。プレーンテキストと並べて送る |
| `attach(path)`、`attach(name, contentType, bytes)` | 添付ファイル |
| `source()` | 送る内容そのもの。テストに使う |

- **暗号化できなければ、何も送りません。** ポート465では最初から、ほかのポートではSTARTTLSで暗号化します。
  証明書は、そのホストのものでなければなりません。自前の証明書は `trust(sslContext)` で受け入れます。
- `unencrypted()` は、テスト用のサーバーのためのものです。その場合、パスワードはこのマシンにだけ送ります。
- `loginWithToken(user, token)` は、OAuthのアクセストークンでログインします。GmailやMicrosoft 365で使います。
- `send` は、サーバーが受け取ると戻ります。失敗すると、サーバーの返事が入った `IOException` を投げます。
  やり直すには `Retry` を使います。`sendAll(messages)` は、1つの接続で何通も送ります。
- アドレス、件名、ヘッダーに改行があると `IllegalArgumentException` です。フォームの入力で宛先を足されることはありません。

---

## Net

TCP ソケット。`Http` がリクエストを送る側なのに対し、こちらは任意のプロトコルを話し、接続を受けられます。

### Net::connect

```onion
val conn = Net::connect("example.com", 80)
conn.writeLine("GET / HTTP/1.0")
conn.writeLine("Host: example.com")
conn.writeLine("")
IO::println(conn.readAll())
conn.close()
```

`Net::connect(host, port, timeoutMillis)` はタイムアウトを指定できます。OS 既定のままだと、
パケットが落ちた場合に 1 分以上待つことがあります。

接続は `readLine()`（終端で null）、`readAll()`（UTF-8、相手が閉じるまで）、`readBytes()` で読み、
`write(text)`、`writeLine(text)`（CRLF を付加。行指向プロトコルが期待する形）、`writeBytes(bytes)`
で書きます。書き込みは毎回フラッシュするので、バッファに溜まったまま送られないことはありません。
`timeout(millis)` はブロックする読み込みの上限、`closeWrite()` は読みを続けたまま書き側だけ閉じて
EOF を通知します。`close()` は冪等で、`conn.isClosed()` で既に閉じているかを確認できます。

### Net::listen

```onion
val listener = Net::listen("localhost", 0, 4)   // 0 で OS に空きポートを選ばせる
IO::println("listening on " + listener.port())

val peer = listener.accept()
peer.writeLine("hello " + peer.remoteAddress())
peer.close()
listener.close()
```

ポート 0 は OS に空きポートを選ばせ、`port()` が実際のポートを返します。番号を決め打ちして祈らずに
サーバをテストできるのはこのためです。`"localhost"` を指定するとネットワークからは到達できません。
ホストに `null` を渡すとすべてのローカルアドレスにバインドします。`accept()` でブロックしている
スレッドを解除するにはリスナーを閉じます。閉じたかどうかは `listener.isClosed()` で分かります。

`Net::listen(port)` は最後のケースの省略形で、バックログのデフォルト値 50 ですべてのローカル
アドレスにバインドします。`Net::listen(null, port, 50)` と同等です。

失敗時は失敗したアドレスがメッセージに入るので、Onion の `catch` で「connection refused」だけでなく
どのホストかが分かります。

---

## Server

HTTP/1.1 と WebSocket のサーバ。Onion で書いてあり、依存は増えません。

### Server::start

```onion
val server = Server::start("localhost", 8080)
server.get("/hello/:name") { req -> Server::text("hi " + req.param("name")) }
server.await()
```

`Server::start(port)` はすべてのローカルアドレス、`Server::start(host, port)` は 1 つだけに
バインドします。ポート 0 なら OS が空きポートを選び、`port()` が返します。`await()` はプロセスが
終わるまでブロックします。`stop()` はサーバーを止めます。くわしくは[停止](#停止)を見てください。

### ルーティング

ルートはメソッドとパスの組です。`:name` と書いた区切りは任意の 1 区切りに一致し、
`req.param("name")` がデコード済みの値を返します。

```onion
server
  .get("/todos/:id") { req -> Server::text("todo " + req.param("id")) }
  .post("/todos") { req -> Server::text(req.body()).withStatus(201) }
  .delete("/todos/:id") { req -> Server::status(204, "") }
```

| メソッド | 受けるもの |
|---|---|
| `get`、`post`、`put`、`delete`、`patch` | その HTTP メソッド。`get` は HEAD にも答えます |
| `route(method, path, handler)` | `"OPTIONS"` など、その他のメソッド |
| `handle(path, handler)` | すべてのメソッド |
| `files(prefix, directory)` | ディレクトリ以下のファイル（後述） |
| `spa(directory)` | SPA のファイルと、画面が自分でルーティングするアドレスへの `index.html` |
| `handleAll(handler)` | ほかのどれにも一致しなかったもの |

- **より具体的なルートが優先されます。** 追加した順番に関係なく、`/todos/:id` より `/todos/new` が
  選ばれます。
- **`handleAll` がない場合**、パスはあるがメソッドが違うリクエストは `Allow` ヘッダー付きの 405、
  知らないパスは 404 になります。
- **ハンドラが例外を投げた場合**は 500 を返します。サーバは動き続けます。

パスにパターンが必要なら、`handleAll` の中で `match` を使ってルーティングできます。

```onion
server.handleAll((req) -> req.path() match {
  case re"/users/(\d+)" (id) => Server::json("{\"id\":" + id + "}")
  case "/health" => Server::text("ok")
  case _ => Server::notFound()
})
```

### 静的ファイル

```onion
server.files("/assets", "public")      // GET /assets/app.css は public/app.css
```

- Content-Type は拡張子で決まります。
- ディレクトリには、その中の `index.html` を返します。
- ファイルはディスクから順に送るので、大きなファイルでもメモリを使い切りません。
- ディレクトリの外は配信しません。`..` でも、シンボリックリンクでも外には出られません。
- `.env` のようにドットで始まる名前は 404 です。例外は `.well-known` です。

`files`、`spa`、`Server::file` は、クライアントに必要な分だけを送ります。

| クライアント | 返すもの |
|---|---|
| すでにファイルを持っている（`If-None-Match`、`If-Modified-Since`） | 中身のない 304 |
| 一部だけを求める（`Range`）。動画の再生や `curl -C -` など | その部分の 206。該当する部分がなければ 416 |
| 複数の部分を一度に求める | ファイル全体 |

- ファイルには `ETag` と `Last-Modified` が付きます。更新時刻とサイズから作ります。
- `Cache-Control: no-cache` も付きます。ブラウザーはファイルを保存しますが、変わったかどうかを毎回たずねます。
- 更新時刻が 1981 年より前のファイルには、どれも付きません。再現可能なビルドは全ファイルをそうした日付にするので、
  版を見分ける役に立たないためです。

Vite のビルドのように、中身が変わると名前も変わるファイルなら、たずねる手間も省けます。

```onion
server.use { req, next ->
  val answer = next.handle(req)
  if req.path().startsWith("/assets/") && answer.status() == 200 {
    answer.withHeader("Cache-Control", "public, max-age=31536000, immutable")
  } else { answer }
}
```

### 圧縮

テキスト、JSON、スクリプト、SVG、WebAssembly は、gzip を受け取れるクライアントには圧縮して送ります。
ファイルでも、ハンドラーの応答でも、`WebApi` でも同じです。1 KiB 未満の応答はそのまま送ります。

- `server.compress(false)` で無効にできます。
- `withHeader("Cache-Control", "no-transform")` を付けた応答は圧縮しません。1 つの応答に、秘密の値と、
  他人が選べる文字列の両方が入る場合に使ってください。圧縮後の長さから秘密の値が推測されるおそれがあります。
- ハンドラーが 200 に `ETag` や `Last-Modified` を付けた場合も、304 を返します。

### Request

| メソッド | 返すもの |
|---|---|
| `method()`、`path()` | パスはクエリ文字列を含みません |
| `param(name)` | `:name` に一致した値。ルートにその名前がなければエラーです |
| `longParam(name)` | 同じ値を `Long` で返します。整数でなければ 404 です |
| `params(shape)` | クエリパラメータを record として読みます。record の `json` の shape を渡します。合わなければ 422 です |
| `query(name)` | クエリパラメータ 1 つ（なければ null）。`?page=2` なら `query("page")` は `2` です |
| `params()`、`query()` | クエリパラメータの `Map`。生のクエリ文字列（なければ `""`） |
| `body()`、`bytes()` | UTF-8 テキストとしての本文。送られたままの本文 |
| `header(name)`、`headers()` | ヘッダー 1 つ（なければ null）。全ヘッダーの `Map` |
| `cookie(name)`、`cookies()` | Cookie 1 つ（なければ null）。全 Cookie の `Map` |

本文は、ハンドラを実行する前に全部読み込みます。10 MiB を超える本文には 413 を返し、ハンドラには
渡しません。上限は `server.maxBodySize(bytes)` で変えられます。1 つのパスだけなら
`server.maxBodySize("/videos", bytes)` です。

### フォームとアップロード

```onion
server.maxBodySize("/photos", 100L * 1024L * 1024L)
server.post("/photos") { req ->
  val form = req.form()
  val photo = form.file("photo")
  if photo == null { throw Server::failure(422, "no photo") }
  photo.saveTo("photos/" + newId() + ".jpg")
  Server::text("saved " + (form.value("title") ?: "it")).withStatus(201)
}
```

| メソッド | 返すもの |
|---|---|
| `form.value(name)`、`form.values(name)`、`form.names()` | 項目の最初のテキストか null。すべてのテキスト。項目名の一覧 |
| `form.file(name)`、`form.files(name)` | 項目の最初のファイルか null。すべてのファイル |
| `upload.saveTo(path)` | なし。新しいファイルに書きます |
| `upload.open()`、`upload.bytes()`、`upload.size()` | 中身のストリーム、メモリ上の中身、長さ |
| `upload.fileName()`、`upload.contentType()` | クライアントの申告です。どちらも信用しないでください |

- `req.form()` は `multipart/form-data` と `application/x-www-form-urlencoded` を読みます。ほかの形式には 415 を返します。
- **長い本文がメモリを埋めることはありません。** 1 MiB を超える本文は一時ファイルに置き、答え終わったら
  消します。全リクエストの合計は、ディスクの空きの半分までです。
- `req.open()` は、どんな本文もストリームとして読みます。`req.size()` はその長さです。
- アップロードは、自分で決めた名前で保存してください。クライアントのつけた名前には何が入るかわかりません。

### 長いレスポンス

`Server::stream` は本文を少しずつ書きます。全体がメモリに収まる必要はありません。

```onion
server.get("/numbers.csv") { req ->
  Server::stream("text/csv") { out ->
    foreach i in 1..1000000 { out.write((i + "\n").getBytes("UTF-8")) }
  }
}
```

- ハンドラが戻ったあとに書くので、遅いクライアントがハンドラの順番をふさぐことはありません。
- 途中で例外が出ると、接続を切ります。クライアントは本文が欠けていると判断できます。
- `out.flush()` は、そこまでの分をすぐに送ります。

### 停止

`stop()` は新しい接続の受付を止め、処理中のリクエストを待ってから、残りを閉じます。フィードと
WebSocket は最初に閉じます。

- 待つのは最長 5 秒です。`server.graceSeconds(n)` で変えられます。それまでに終わらないものは打ち切ります。
- `await()` 中のサーバーは、プロセスが SIGTERM や Ctrl-C を受け取ったときも、同じように止まります。
- `server.onStop { db.close() }` は、それが済んだ後に実行されます。複数あれば追加した順に実行し、例外が出たものは
  ログに残して次へ進みます。
- この時間は、システムがプロセスを強制終了するまでの時間より短くしてください。Docker では 10 秒、
  Kubernetes では 30 秒です。

### HTTPS

```onion
val server = Server::startHttps(443, Server::certificate("fullchain.pem", "privkey.pem"))
server.redirectHttp(80)          // HTTP を HTTPS へ転送します
server.strictTransport(300L)     // HTTPS だけを使うようブラウザに伝えます
```

- ファイルは PEM 形式です。certbot、acme.sh、mkcert が書くものをそのまま使えます。パスフレーズつきの鍵は使えません。
- **証明書を更新しても再起動は不要です。** ファイルを 1 分ごとに確認します。新しいファイルを読めない間は、
  古い証明書を使い続け、理由をログに書きます。
- TLS 1.3 と、前方秘匿性のある暗号だけを使う TLS 1.2 に対応します。
- **ブラウザは自動的に HTTP/2 を使います。** ハンドラの書き方は変わりません。1 本の接続で、同時に 100 件までの
  リクエストを運べます。`server.http2(false)` で無効にできます。WebSocket と、暗号化しない HTTP は HTTP/1.1 のままです。
- `redirectHttp` は、もう一方のポートのリスナーを返します。サーバーと一緒に止まります。
- `strictTransport(seconds)` は、時間が過ぎるまで取り消せません。短い時間から始めてください。
- `req.isSecure()` は、クライアントが HTTPS を使ったかどうかを返します。そのとき `Sessions` は Cookie に
  `Secure` をつけます。
- `metrics()` の `tls_certificate_expires_timestamp_seconds` で、期限が切れる前に気づけます。
- 名前が複数あるときは `Server::certificate(...) + Server::certificate(...)` と書きます。クライアントが求めた名前の
  証明書を使います。該当するものがなければ、最初の証明書を使います。

### Let's Encrypt の証明書

```onion
val server = Server::startHttps(443, Server::letsEncrypt("you@example.com", ["example.com"], "certificates"))
server.redirectHttp(80)          // 必須です。Let's Encrypt がここへ確認に来ます
```

サーバーが自分で証明書を取得します。残りの期間が 3 分の 1 になると更新します。

- 名前は、あらかじめこのマシンを指している必要があります。80 番ポートもインターネットに開けてください。
- 最初の証明書が届くまで、HTTPS の接続は拒否されます。ふつうは数秒です。
- **ディレクトリ（ここでは `certificates`）は、デプロイ後も残してください。** アカウントの鍵と証明書が入っています。
  Let's Encrypt には、同じ名前に対して 1 週間に発行できる数の上限があります。
- 失敗すると、理由をログに書きます。15 分後に再試行し、その後は間隔を延ばします。
- `*.example.com` のような名前は使えません。80 番ポートでは証明できないためです。
- 呼び出すと、Let's Encrypt の利用規約に同意したことになります。
- `Server::acme(directoryUrl, email, names, directory)` で、別の認証局を使えます。まず Let's Encrypt の
  ステージング環境 `https://acme-staging-v02.api.letsencrypt.org/directory` で試してください。
- 1 つの名前を複数のサーバーで受けるときは、証明書を別の方法で取得し、`Server::certificate` を使ってください。

### アクセスログ

`server.accessLog()` を呼ぶと、リクエストに答えるたびに [`Log`](#log-モジュール) で 1 行書きます。

```text
2026-12-22T09:25:23.120+09:00 INFO  request id=5f0c2a91b3d4e687 method=GET path=/todos/7 status=200 ms=3 bytes=41 client=127.0.0.1
```

- `ONION_LOG_FORMAT=json` なら、各行が JSON オブジェクトになります。ログ収集ツール向けです。
- ステータスが 500 以上なら警告です。`ONION_LOG=warn` にすると、それだけが出ます。
- ハンドラの例外は、スタックトレースと同じ `id` のついたエラー行になります。
- `id` は `req.id()` で取れます。自分のログにもつけられます: `Log::info("paid", ["id": req.id()])`。
  `server.behindProxy(true)` を呼んであれば、プロキシが送る `X-Request-Id` を使います。
- `cut=true` は、レスポンスを送り終える前にクライアントがいなくなったことを表します。`refused` の行は、
  正しいリクエストを送らなかった接続です。
- クエリ、ヘッダ、Cookie は書きません。秘密の値を含むことがあるためです。

### メトリクス

`server.metrics()` は、件数と所要時間を Prometheus が読むテキストで返します。監視ツールだけが届く
場所で配信してください。たとえば `localhost` に 2 つ目のサーバーを立てます。

```onion
Server::start("localhost", 9100).get("/metrics") { req -> Server::text(server.metrics()) }
```

| メトリクス | 意味 |
|---|---|
| `http_requests_total` | レスポンスの数。`method`、`route`、`status` ごと |
| `http_request_duration_seconds` | 所要時間のヒストグラム。`method`、`route` ごと |
| `http_requests_refused_total`、`http_requests_cut_total` | 不正または遅すぎるリクエスト、途中でいなくなったクライアント |
| `http_requests_in_flight`、`http_requests_waiting` | いま処理中のリクエスト、`maxConcurrent` の順番待ち |
| `http_connections_open`、`http_websockets_open` | いま開いている接続 |
| `jvm_heap_used_bytes`、`jvm_heap_max_bytes` | メモリ |

`route` は `/todos/:id` のようなルートの形なので、系列の数はルートの数に収まります。ファイルは
`(file)`、`spa` のページは `(app)`、`handleAll` は `(other)`、それ以外は `(none)` です。

### 上限

| 上限 | 超えたとき |
|---|---|
| 同時に動くハンドラは 64 個。`server.maxConcurrent(n)` で変えられます | 後のリクエストは順番を待ちます |
| 開いている接続は 10,000 本 | 新しい接続を閉じます |
| そのうち 1 クライアントあたり 2500 本。`server.maxConnectionsPerClient(n)` で変えられます | 新しい接続を閉じます |
| リクエスト数の上限はありません。`server.limitRequests(600, 60L)` で、1 クライアントを 1 分 600 件までにできます | `Retry-After` つきの 429 |
| リクエスト行とヘッダは合わせて 64 KiB | 431 |
| TLS のハンドシェイクは 10 秒 | 接続を閉じます |
| ヘッダの受信と、同じ接続での次のリクエスト待ちは 30 秒 | 408 を返すか、接続を閉じます |
| 本文は毎秒 1000 バイト以上。ただし 1 分の猶予があります | 408 |
| 受信中の本文の合計は、ヒープの 4 分の 1 まで | 503 |
| クライアントが長いレスポンスを 1 分間に 64 KiB も受け取らない | 接続を閉じます |

- ハンドラがデータベースやほかのサービスを待つことが多いなら、`maxConcurrent` を増やしてください。
- 遅いクライアントは接続を 1 本使いますが、ハンドラの順番はふさぎません。
- **Java 24 以降では、数千の同時接続も軽く扱えます。** 接続に仮想スレッド（JVM が管理する軽いスレッド）を使うためです。
  - 短いハンドラも仮想スレッドで動きます。ハンドラが使わないプロセッサを必ず 1 つ以上残すので、長い計算が
    ほかのリクエストを止めることはありません。
  - `Future::async` など、ほかの場所の計算がすべてのプロセッサを使っているときは、約 0.5 秒以内にサーバーが
    スレッドを増やします。
  - `ONION_JAVA_OPTS=-Donion.server.virtualThreads=false` で無効にできます。Java 21 から 23 では `=true` で有効に
    できますが、`Future::async` の計算がサーバーを止めることがあります。
- 1 クライアントとは、IPv4 アドレス 1 つ、または IPv6 の /64 ネットワーク 1 つです。会社や携帯電話の
  ネットワークは 1 つのアドレスを共有することがあるので、余裕を持たせてください。
- `server.behindProxy(true)` のあとは、クライアントごとの接続を数えません。`limitRequests` は
  `X-Forwarded-For` のアドレスで数えます。
- 接続の上限は、自分で設定しないかぎり、同じマシンからの接続には適用しません。

### Response

| 関数 | レスポンス |
|---|---|
| `Server::text`、`Server::json`、`Server::html` | その種類のテキストを持つ 200 |
| `Server::json(422, body)`（`text` と `html` も同じ） | 同じ内容で、ステータスが別のもの |
| `Server::bytes(content, contentType)` | バイト列を持つ 200 |
| `Server::file(path)` | ディスクから送るファイル 1 つの 200 |
| `Server::notFound()` | 404 |
| `Server::status(code, body)` | それ以外 |
| `throw Server::failure(code, message)` | エラー。ハンドラのどこからでも投げられ、problem JSON になります |

`Server::file` は渡されたパスをそのまま配信します。クライアントにファイルを選ばせるときは `files` を
使ってください。

レスポンスは不変なので、`withStatus`・`withHeader`・`withCookie` は新しい値を返します。

```onion
val r = Server::json("{\"a\":1}").withStatus(201).withHeader("X-Test", "yes")
```

レスポンスの構築はソケットに触れないので、ハンドラを単体でテストできます。結果は `status()`・
`body()`・`bytes()`・`header(name)` で読めます。

### Cookie

```onion
val signedIn = Server::text("hi").withCookie("sid", token)
val forAnHour = Server::text("hi").withCookie(Server::cookie("sid", token).maxAgeSeconds(3600).secure(true))
val signedOut = Server::text("bye").withoutCookie("sid")
```

- 既定の Cookie は、ブラウザを閉じるまで残り、すべてのパスに送られ、`HttpOnly` と `SameSite=Lax` が
  付きます。
- `Server::cookie` は `Server.Cookie` を返します。`maxAgeSeconds`・`path`・`domain`・`secure`・
  `httpOnly`・`sameSite` で変更できます。
- `req.setCookie(cookie)` は、`Response` を返さないハンドラから Cookie を付けます。
- 値はどんなテキストでもかまいません。Cookie に書けない文字はパーセントエンコードされ、`req.cookie` が
  元に戻します。

### WebSocket

`server.webSocket(path) { socket -> ... }` は、双方が好きなときに送れる接続を受け付けます。

```onion
server.webSocket("/rooms/:id") { socket ->
  if !rooms.contains(socket.param("id")) { throw Server::failure(404, "no such room") }
  socket.send("welcome")
  socket.onText { text -> socket.send("you said " + text) }
  socket.onClose { println("gone") }
}
```

| メソッド | 動作 |
|---|---|
| `send(text)`、`send(bytes)` | メッセージを送り、すぐに戻ります。受信が追いつかないクライアントは切断します |
| `onText { text -> }`、`onBytes { bytes -> }` | メッセージごとに、1 つずつ順に動きます |
| `onClose { }` | 接続の終わり方にかかわらず、1 回だけ動きます |
| `close()`、`isOpen()` | 接続を終えます。まだ送れるかどうかを返します |
| `request()`、`param(name)` | 接続を開いたリクエストです |

- ハンドラは接続が開く前に動きます。`Server::failure` を投げると接続を断れます。
- 別オリジンのページは 403 で拒否します。ブラウザが利用者の Cookie を付けて送るためです。
- メッセージの長さの上限は `maxBodySize` です。
- 型つきの値を画面へ送るには、`WebApi` の `events` を使ってください。これらをすべて引き受けます。

### フィルタ

`server.use { req, next -> ... next.handle(req) ... }` はすべてのリクエストの前後で動きます。最初に
追加したものがいちばん外側です。自分で答えることも、`next` の答えを変えることもできます。

### WebApi

`server.api("/api")` は `WebApi` を返します。ハンドラが record だけを扱う JSON API です。

```onion
val api = server.api("/api")
api.get("/todos").returns(Todo::doc().list()) { req -> store.all() }
api.post("/todos").takes(Draft::doc()).returns(Todo::doc()) { req, draft -> store.add(draft) }
api.delete("/todos/:id").runs { req -> store.remove(req.longParam("id")) }
```

| メソッド | 働き |
|---|---|
| `get`、`post`、`put`、`patch`、`delete` | ルートを始めます。`takes`・`returns`・`runs` で完成させます |
| `query(shape)` | `get(path)` などに続けて書きます。クエリパラメータを record としてハンドラに渡します |
| `events(path, shape)` | フィードです。`send(value)` は聞いているすべてのページへ送り、`listeners()` はその数を返します。末尾の `{ req -> ... }` は、例外を投げて相手を断れます |
| `events(path, shape, query)` | 型つきのクエリパラメータを送るページ向けです。検査は `{ req, query -> ... }` になります |
| `feed.send(value) { page -> ... }` | 条件に合うページだけへ送ります。条件には `page.param("id")` などを使います |
| `feed.onOpen { page -> ... }`、`feed.onClose { page -> ... }` | ページが聞き始めたときと、いなくなったときに動きます。`page.send(value)` はそのページだけへ送り、`page.request()` はそのページのリクエストです |
| `typescript()`、`javascript()` | ブラウザ側のクライアント。型ありと型なしです |
| `openapi(title, version)` | それまでに加えたルートを、OpenAPI 3.1 の文書（JSON）で返す |
| `allowOrigin(origin)` | 別オリジンから配信するアプリに API を許可します |

クライアントは接頭辞の下の `client.js` としても配信されます。使い方は
[Webアプリ](../guide/web-apps.md) にあります。

### Sessions

`Sessions[T]` は、誰がログインしているかを Cookie で覚えます。`T` はセッションが持つもので、たとえば
ユーザーの id です。

```onion
val logins = new Sessions[String]()
logins.start(req, "ali")                 // ログインし、Cookie を付ける
val name: String? = logins.find(req)     // ログインしていなければ null
val sure: String = logins.require(req)   // いなければ 401 を返す
logins.end(req)                          // ログアウトする
```

| メソッド | 設定するもの |
|---|---|
| `lifetimeSeconds(n)` | 使われないセッションの寿命。既定は 2 週間です |
| `cookieName(name)` | Cookie の名前。既定は `sid` です |
| `secure(true)` | HTTPS の後ろかどうかにかかわらず、Cookie に常に `Secure` を付けます |

ストアを渡さなければ、セッションはメモリにあります。

- `new Sessions[String](Sessions::database(db))` はデータベースに置きます。再起動しても残ります。
- `Sessions::database(db, shape)` は record を保存します。第 3 引数でテーブル名を指定できます。
- それ以外の場所に置くには、`Sessions.Store` を自作します。

### RateLimit

`new RateLimit(times, seconds)` は、試せる回数をキーごとに制限します。

| メソッド | 働き |
|---|---|
| `take(key)` | 試行を 1 回数えます。上限を超えると `Retry-After` つきの 429 です |
| `tryTake(key)` | 同じですが、例外の代わりに `false` を返します |
| `clear(key)` | そのキーを数え直します |

キーには `req.clientAddress()` が向いています。`server.behindProxy(true)` の後は、プロキシ自身ではなく、
プロキシが伝えるアドレスになります。

---

## Archive

zip、tar、gzip を扱います（`onion.Archive`）。

```onion
Archive::zip("out.zip", ["a.txt", "b.txt"])
Archive::zipDir("site.zip", "site")          // "site" からの相対パスを保つ
val names = Archive::entries("out.zip")      // 展開せずに一覧
val written = Archive::unzip("out.zip", "extracted")

Archive::tar("out.tar", ["a.txt", "b.txt"])
Archive::tarDir("site.tar.gz", "site")       // `.gz` と `.tgz` は圧縮する
val inside = Archive::tarEntries("site.tar.gz")
val files = Archive::untar("site.tar.gz", "extracted")

Archive::gzipFile("big.log", "big.log.gz")   // 全部をメモリに読まずストリーミング
Archive::gunzipFile("big.log.gz", "big.log") // その逆
val bytes = Archive::gunzip(Archive::gzip(text.getBytes()))
```

- **`unzip` と `untar` は、対象ディレクトリの外には何も書きません。** `../../.ssh/authorized_keys` のような名前のエントリ
  （「zip slip」攻撃）があると、その名前を示して例外を投げます。
- `unzip` と `untar` は、`targetDir` が相対パスでも絶対パスを返します。
- `untar` は、GNU、BSD、POSIX の `tar` が書いたものを読みます。長い名前とリンクも読めます。対象ディレクトリの外を
  指すリンクがあると、例外を投げます。実行の許可は保ちます。所有者と時刻は保ちません。
- エントリの時刻は固定なので、同じファイルからはいつも同じバイト列ができます。チェックサムもキャッシュも使えます。

---

## Concurrent

スレッドと、スレッド間で処理を安全に分け合うための部品です（`onion.Concurrent`）。

プールは決まった数の通常のスレッドを持ちます。同時に動く処理の数を制限するときに使います。待ち時間が
中心の処理をたくさん動かすには、[`Future::async`](#future)を使います。

### 複数の要素を同時に処理する

`parallelMap` は、複数の要素を同時に処理する `map` です。

```onion
val thumbs = files.parallelMap { f -> resize(f) }          // プロセッサの数だけ同時に動きます
val pages = urls.parallelMap(16) { u -> Http::get(u) }     // 最大16個。待ち時間の多い処理に向きます
```

- 結果は、リストと同じ順序になります。
- 関数が例外を投げると、新しい要素の処理は始まりません。その例外は呼び出し元に届きます。

### Pool

```onion
val pool = Concurrent::pool(4)                     // Concurrent::pool() で CPU 数
val bodies = pool.mapAll(urls, (u) -> Http::get(u))
pool.close()
```

- `mapAll` は、どれが先に終わっても**入力の順序**で結果を返します。失敗した要素があると、ほかの要素を待って
  から例外を投げます。
- 使い終わったプールは閉じます。閉じ忘れても、プログラムの終了は妨げません。

API 一覧:

- `Concurrent::cpus()` - このマシンで使えるプロセッサ数（引数なしの `Concurrent::pool()` が
  採用するサイズ）
- `pool.size()` - このプールのスレッド数
- `pool.submit(f)` - `f` をワーカーで実行し、`Future` を返す
- `pool.mapAll(items, f)` - 上記の通り
- `pool.close()` - 新規の受け付けを止め、実行中のものを中断する
- `pool.awaitClose(timeoutMillis)` - 新規の受け付けを止め、実行中のものを待つ。
  タイムアウト内に全て終わったかを返す

### 繰り返し

```onion
val cleanup = Concurrent::every(60000L) { store.purge() }   // すぐに1回、その後は終わるたびに1分空けて
cleanup.close()                                             // 実行中の回を待つ
```

- 1本のスレッドで実行するので、同時に2回は動きません。
- 例外が出た回はエラーとしてログに残り、次の回はそのまま実行されます。
- `close()` は実行中の回を中断しません。`awaitClose(timeoutMillis)` は指定の時間までしか待たず、
  処理が終わったかを返します。
- 本体から `close()` を呼ぶこともできます。その回が最後になります。
- `isClosed()` は、閉じたかどうかを返します。スレッドはデーモンなので、プログラムの終了を妨げません。

### Cron

決まった時刻に処理を実行します。書き方はcrontabと同じで、分・時・日・月・曜日の順です。

```onion
val nightly = Cron::run("30 3 * * *") { backup() }     // 毎晩3時半
nightly.close()

Cron::run("0 9 * * MON-FRI", java.time.ZoneId::of("Asia/Tokyo")) { sendReport() }

Cron::of("@weekly").next(java.time.ZonedDateTime::now())         // 次の時刻（ZonedDateTime）
Cron::parse(text)                                      // 書き方が違えば null
```

| 書き方 | 意味 |
|---|---|
| `*` | すべて |
| `1-5`、`1,15` | 範囲、並び |
| `*/10`、`8-18/2` | 10ごと、範囲の中で2ごと |
| `JAN`、`MON` | 月と曜日の名前。日曜は `0`、`7`、`SUN` |
| `@hourly` `@daily` `@weekly` `@monthly` `@yearly` | 1行全体の代わり |

- `Cron::run` の結果は `Concurrent::every` と同じものです。同時に2回は動かず、例外が出た回はログに残ります。
  `close()` は実行中の回を待ちます。実行中に来た時刻は飛ばします。
- 日と曜日を両方書くと、cronと同じく、どちらかが合えば実行します。`0 0 13 * FRI` は毎月13日と毎週金曜日です。
- 夏時間で時計が進んで飛ばされる時刻は、同じ日にその分だけ遅れて実行します。時計が戻る日も `30 2 * * *` は1回だけです。
  毎時（`*`）の処理は、実際の時間どおりに続きます。
- `Cron::of` は、間違った欄の名前が入った `IllegalArgumentException` を投げます。`matches(time)` は、その分が合うかを調べます。

### Counter・Lock・Channel

```onion
val hits = Concurrent::counter()
hits.increment()

val lock = Concurrent::lock()
lock.withLock { /* … */ }         // 本体が例外を投げても解放される

val chan: Concurrent.Channel[String] = Concurrent::channel(16)   // 意図的に上限つき
chan.send("work")                   // chan.send(42) はコンパイルエラー
val item = chan.receiveTimeout(1000) // String?。永久にブロックせず null を返す
```

チャネルを `foreach` で回すと、閉じられて空になるまで受信します。作業スレッドは1つのループで書けます。

```onion
val jobs = Concurrent::channel[Int](4)
val workers = (1..3).map { w ->
  Future::async {
    var done = 0
    foreach job in jobs {         // 3つのループでジョブを分け合う
      println(job * job)
      done++
    }
    done
  }
}
foreach i in 1..20 { jobs.send(i) }
jobs.close()                      // ジョブはもう来ないので、ループが終わる
println(Future::all(workers).await().sum)   // 20
```

- `acquire` と `release` より `withLock` を使ってください。2つの間で例外が出るとロックが残り、ほかのスレッドが
  永久に待ちます。
- チャネルには必ず上限があります。送る側が速くてもメモリを使い切りません。`null` は「何も来なかった」を表すので、
  送れません。

API 一覧:

- `Concurrent::counter()` / `Concurrent::counter(initial)`
- `counter.get()` / `counter.increment()` / `counter.decrement()` / `counter.add(delta)` /
  `counter.set(next)`
- `counter.compareAndSet(expected, next)` - 値がまだ `expected` と等しい場合のみ設定する
- `Concurrent::lock()`
- `lock.withLock(body)` - 上記の通り
- `lock.acquire()` / `lock.release()` - ロックを手動で取得し、返す
- `lock.tryAcquire()` - ロックが空いているときだけ取得する。取得できたかを返す
- `lock.isHeld()` - ロックが現在保持されているか
- `Concurrent::channel(capacity)` - `Channel[T]` を返します。`T` は宣言型
  (`val c: Concurrent.Channel[String] = ...`) か `Concurrent::channel[String](capacity)` で指定します。
  指定しないと任意の値を受け付け、`receive()` は `Object` を返します
- `chan.send(item)` / `chan.trySend(item)` - 満杯ならブロック / 満杯なら false を返す
- `chan.receive()` / `chan.receiveTimeout(timeoutMillis)` - 何か届くまでブロック
  (クローズ済みで空になったら null) / タイムアウト後は null を返す
- `chan.size()` / `chan.isEmpty()`
- `chan.close()` / `chan.isClosed()` - 以降の送信を拒否する。空きを待っている送信も拒否する。既にキューにあるものは受信でき、その後 `receive()` は null を返す
- `foreach item in chan` - 閉じられて空になるまで、1件ずつ受信する。`chan.iterator()` は同じことを手で行う
- `chan.drain()` - 現在キューにあるもの全てを取り出し、チャネルを空にする

---

## Retry

ネットワーク越しの呼び出しのように、ときどき失敗する処理をやり直します（`onion.Retry`）。

```onion
val page = new Retry(3).run { download(url) }        // 最大3回まで試します
```

- 最後の回も失敗すると、その例外を投げます。
- 2回目の前に200ミリ秒待ち、その後は待ち時間を2倍ずつ延ばします。30秒より長くは待ちません。
- 待ち時間は、最大で半分まで乱数で短くなります。多くのプログラムが同時に戻ってくるのを防ぐためです。
- `new Retry(5, 100L)` は100ミリ秒から始めます。`new Retry(5, 100L, 2000L)` は長くても2秒しか待ちません。

`onlyIf` で、やり直す価値のある例外を選べます。ほかの例外は、すぐに投げられます。

```onion
val text = new Retry(3).onlyIf((e) -> e is java.io.IOException).run { download(url) }
```

`runUntil` は、失敗を戻り値で知らせる呼び出しに使います。最後の回では、返ってきた値をそのまま返します。

```onion
val reply = new Retry(3).runUntil(() -> Http::request("GET", url).send()) { r -> r.isOk() }
```

やり直すのは、2回動いても困らない処理だけにしてください。返事が来なくても、注文は届いているかもしれません。

## Cache

取得に時間のかかる結果を取っておきます（`onion.Cache`）。件数と時間に上限を付けられます。

```onion
val users = new Cache[Long, String](1000, 60000L)    // 1000件まで、それぞれ1分間
val name = users.get(42L) { loadName(42L) }          // ないときだけ読み込みます
```

- 複数のスレッドで共有できます。ないキーを同時に求めると、1つが読み込み、ほかはその結果を待ちます。
- いっぱいになると、最も長く使われていない項目が消えます。
- 時間を省いた `new Cache[K, V](1000)` は、押し出されるまで項目を保ちます。
- 読み込みが例外を投げたときは、何も残りません。次の `get` でもう一度試します。

| メソッド | 動作 |
|---|---|
| `cache.get(key) { ... }` | 値を返します。ないときや古いときは読み込みます |
| `cache.find(key)` | 値を返します。ないときは `null` です |
| `cache.put(key, value)` | 値を入れます |
| `cache.remove(key)`、`cache.clear()` | 1つのキー、またはすべてを忘れます |
| `cache.size` | 入っている項目の数です |

## Db

JDBC 経由の SQL。ドライバは同梱していません。プロジェクトが宣言したものを使います。

```toml
[dependencies]
"org.postgresql:postgresql" = "42.7.3"
```

```onion
val db = Db::connect("jdbc:postgresql://localhost/app", "user", "secret")

val rows = db.query("SELECT id, name FROM users WHERE age > ?", 18)
val one  = db.queryOne("SELECT * FROM users WHERE id = ?", 7)   // Map[String, Object]?: 該当なしなら null
val n    = db.queryValue("SELECT COUNT(*) FROM users")          // Object?: 先頭行の先頭列。行がないときや SQL NULL なら null
db.update("INSERT INTO users VALUES (?, ?)", 8, "ada")
val id   = db.insert("INSERT INTO notes(title) VALUES (?)", "x") // 採番されたキー（Long）

db.transaction((conn) -> {
  conn.update("UPDATE accounts SET balance = balance - ? WHERE id = ?", 100, 1)
  conn.update("UPDATE accounts SET balance = balance + ? WHERE id = ?", 100, 2)
})

db.isClosed()   // db.close() を呼ぶまでは false
db.close()
```

`Db::connect(url)` には認証情報が不要なデータベース（SQLite、H2 など）向けの引数 1 つの形式
もあります。`Db::connect("jdbc:sqlite:local.db")` は `Db::connect(url, null, null)` と同じです。

値は常に**バインド**され、SQL 文字列に埋め込まれることはありません。`WHERE name = ?` は
どんな名前でも安全で、うっかり文字列連結してしまう余地がそもそもありません。

- List は `in (?)` に渡せます。`db.query("... WHERE id IN (?)", ids)` は `IN (?, ?, ?)` になります。空の
  List は、どの行にも一致しません。`not in (?)` に空の List を渡すことと、ほかの場所に List を渡すことは
  エラーです。
- enum の定数は名前で書き込みます。`queryAs` も名前で読みます。

トランザクションは本体が正常終了すればコミット、例外を投げればロールバックし、そのうえで
再スローします。本体の結果はそのまま返ります
（`val id = db.transaction { t -> t.insert("...") }`）。本体が `Result.Err` を返したときもロールバックし、その
`Err` を返します。`begin`/`commit` のペアを忘れる余地はありません。手動のペアの間で例外が投げられると
接続はトランザクションを開いたままになり、次の無関係な文がそれに巻き込まれます。

行は「列ラベル → 値」の `Map` で、選択した順序を保ちます。列名ではなくラベルなので
`SELECT x AS y` は `y` になります。同じラベルの列が 2 つある場合は、片方を黙って失う代わりに
拒否します。`AS` で別名を付けてください。列名の大文字と小文字は区別しません。H2 は `select id` の列を
`ID` と報告しますが、`row["id"]` で読めます。

### 行をレコードとして読む

`queryAs` は各行をレコードに変換します。`queryOneAs` は先頭の行を変換し、行がなければ null を返します。

```onion
record User(id: Long, name: String, age: Int?, createdAt: java.time.LocalDate)

val users: List[User] = db.queryAs(User::class, "SELECT * FROM users")
val one: User?        = db.queryOneAs(User::class, "SELECT * FROM users WHERE id = ?", 7)
```

- コンポーネントは同じ名前の列を読みます。大文字と小文字、`_` の有無は区別しません。`createdAt` は
  `created_at` を読みます。ほかの列は無視します。
- 列のないコンポーネントは、既定値になります。例：`tags: List[String] = []`
- 次の場合はエラーになり、列とコンポーネントの名前を示します。列も既定値もない場合、`T?` でないコンポーネントに
  NULL が来た場合、値が型に収まらない場合（`Int` に 3000000000 など）です。
- コンポーネントに使える型は、数値、`String`、`Boolean`（SQLite 向けに 0 と 1 も可）、名前で読む enum、
  `LocalDate`、`LocalDateTime`、`Instant`、ドライバ自身の型です。

### 接続プール

`Conn` は一度に 1 つのことだけをします。あるスレッドが `transaction` の途中なら、ほかのスレッドの
呼び出しは終わるまで待ち、30 秒たつと失敗します。サーバーなど複数のスレッドで動くコードでは
プールを使います。

```onion
val db = Db::pool("jdbc:postgresql://localhost/app", "user", "secret", 20)   // 接続は最大 20 本

db.query("SELECT * FROM users")                    // この呼び出しの間だけ接続を借りる
db.transaction { conn -> conn.update("...") }      // 本体全体で 1 本の接続を使う
val n = db.withConnection { conn -> conn.queryValue("SELECT 1") }
db.close()
```

- `transaction` と `withConnection` の本体では、渡された接続を使ってください。そこでプールを呼ぶと、
  トランザクションの外にある 2 本目の接続を使います。
- すべての接続が 30 秒間使用中のままなら、呼び出しは失敗します。
- 本数を省いた `Db::pool(url)` と `Db::pool(url, user, password)` は最大 10 本です。

### スキーマのマイグレーション

マイグレーションは `Migration` を継承するクラスです。プロジェクトでは `db/migrate` の1ファイルに1つ
置き、[`onion db:migrate`](../tools/project-cli.md#onion-generate-migrationonion-db) が実行します。はじめての方は
[データベースのガイド](../guide/database.md#テーブルの構造を変える)から読んでください。

```onion
class CreateOrders extends Migration {
public:
  override def change(): void {
    createTable("orders") { t ->
      t.string("code", limit = 20, nullable = false, unique = true)
      t.decimal("total", precision = 12, scale = 2, default = 0)
      t.references("user", foreignKey = true)
      t.timestamps()
    }
    addIndex("orders", ["user_id", "created_at"])
  }
}
```

`createTable` は主キーの列 `id` を自分で加えます。`createTableWithoutId` は加えません。

| `createTable` のブロックの中 | 列 |
|---|---|
| `string`（`limit` は省くと 255）、`text` | 文字列 |
| `integer`、`bigint`、`float`、`decimal`（`precision`、`scale`） | 数値 |
| `boolean`、`date`、`time`、`datetime`、`binary`、`json`、`uuid` | それぞれに当たるデータベースの型 |
| `column(name, "tsvector")` | データベースの書き方で書いた型 |
| `references("user")` | `user_id` とそのインデックス。`foreignKey = true` は、そのユーザーがあることを確かめます |
| `timestamps()` | `created_at` と `updated_at`。行を挿入したときに設定します |
| `index(["a", "b"])` | 列ではなくインデックス |
| `foreignKey("boss_id", "users")` | 上に書いた列の外部キー |
| `primaryKey(["a", "b"])` | `createTableWithoutId` で作るテーブルの主キー |

- どの列にも `nullable = false` を付けられます。ほとんどの列に `default = ...` を付けられます。既定値に
  `sql("...")` と書くと SQL になります。
- `string`、`integer`、`bigint`、`uuid`、`column` には `unique = true` を付けられます。

| `change` の中 | ロールバックすると |
|---|---|
| `createTable`、`createTableWithoutId` | テーブルを削除します |
| `renameTable`、`renameColumn` | 元の名前に戻します |
| `addColumn(table, name, type, ...)`、`addTimestamps(table)` | 列を削除します |
| `addIndex(table, columns)`、`addReference(table, name)`、`addForeignKey(table, toTable)` | それを削除します |
| `removeIndex`、`removeReference`、`removeForeignKey` | 渡したオプションで、もう一度加えます |
| `removeColumn(table, name, type, ...)`、`dropTable(table) { t -> ... }` | もう一度作ります。データは戻りません |
| `changeColumnNull(table, name, nullable)`、`changeColumnDefault(table, name, from, to)` | 元の設定に戻します |
| `reversible { dir -> dir.up { ... }; dir.down { ... } }` | `down` を実行します |
| `removeColumn(table, name)`、`dropTable(table)`、`changeColumn`、`execute(sql)`、`db()` | 何も変えないうちにエラーになります |

最後の行のものを使うときは、`change` の代わりに `up` と `down` を書くか、`reversible` を使います。`db()` は
行を読み書きするための接続です。

- **1つのマイグレーションが1つのトランザクションです。** 失敗すると、PostgreSQL と SQLite は全体を
  取り消します。MySQL、MariaDB、H2 はスキーマの変更を取り消せません。そこでは1つのマイグレーションに
  変更を1つだけ書いてください。
- **トランザクションの中で実行できない文**もあります。PostgreSQL の `CREATE INDEX CONCURRENTLY` などです。
  その文だけのマイグレーションに `override def transactional(): Boolean = false` と書きます。
- **`schema_migrations` テーブル**に、実行したバージョンが残ります。ブランチのマージで、最後のものより古い
  マイグレーションが入ることがあります。それも実行します。
- **SQLite は列を変更できません。** すでにあるテーブルに外部キーを加えることもできません。`changeColumn`、
  `changeColumnNull`、`changeColumnDefault`、`addForeignKey` はエラーになります。MySQL では
  `changeColumnNull` を使えません。`changeColumn` を使ってください。

プログラムは、一緒にビルドしたマイグレーションか、自分で持つものを実行します。

```onion
db.migrate()                                                    // プロジェクトのもの。Conn でも Pool でも
db.migrate(["20261223093000_create_orders": new CreateOrders()])

val migrations = new Migrations(conn)                           // または new Migrations(conn, [...])
migrations.onProgress { line -> Log::info(line) }
migrations.migrate()                                            // 実行したものの名前
migrations.rollback(2)
migrations.redo()
migrations.migrateTo("20261223093000")
migrations.status()                                             // それぞれの up()、version()、name()
```

### スキーマと初期データ

`db/schema.on` には、`Schema` を継承する `DbSchema` クラスが入ります。`onion db:migrate`、`db:rollback`、
`db:migrate:redo` が、データベースのテーブルから書き出します。`db/seeds.on` には、`Seeds` を継承する
`DbSeeds` クラスを自分で書きます。

```onion
db.loadSchema()                            // db/schema.on のテーブル。Conn でも Pool でも
db.migrate()                               // スキーマより新しいものだけ
db.seed()                                  // db/seeds.on

new Migrations(conn).schema()              // 今のテーブルから作った db/schema.on の内容
```

- **`loadSchema` は空のデータベースにだけ使えます。** テーブルを削除することはありません。
- **初期データは1つのトランザクションです。** `run` の中では `db()` が接続です。
  `insertOnce(table, key, others)` は、`key` の列の値を持つ行がないときだけ行を加えます。
- **スキーマに入るもの**は、テーブル、列、主キー、外部キー、インデックスです。条件や式の付いたインデックスも
  入ります。ビュー、トリガー、チェック制約、計算で決まる列、PostgreSQL の enum と拡張は入りません。
  それらが必要なプロジェクトでは、代わりに `onion db:migrate --no-dump` でマイグレーションを実行します。
- **書き出したときと同じ種類のデータベースに読み込んでください。** Onion に名前のない型は、その
  データベースの書き方のまま書き出します。

### 両方に共通の型

`Db.Session` は `Conn` と `Pool` に共通のインターフェースです。文を実行するだけのクラスは `Db.Session` を
受け取るようにすると、テストでは 1 本の接続を渡せます。

---

## Regex

正規表現ユーティリティ。

### マッチング

```
Regex::matches(input, pattern): Boolean   // 文字列全体がマッチ
Regex::find(input, pattern): Boolean      // どこかにパターンが見つかる
```

### 抽出

```
Regex::findAll(input, pattern): List[String]
Regex::findFirst(input, pattern): String
Regex::groups(input, pattern): List[String]   // 最初のマッチのグループ
Regex::groupsAll(input, pattern): List[List[String]]  // 全マッチのグループ
```

### 置換

```
Regex::replace(input, pattern, replacement): String
Regex::replaceFirst(input, pattern, replacement): String
```

`replacement` は素のテキストではなく `java.util.regex.Matcher` の置換文字列構文に
従う: `$1`、`$2`、... はキャプチャグループに置き換わり、リテラルな `$` は Java に
`\$` として渡す必要がある。Onion の文字列リテラルではそのバックスラッシュ自体を
エスケープするため `\\$` と書く（`"\$"` だけではサポート外のエスケープとして
コンパイルエラーになる）。

```
Regex::replace("2024-05", "(\\d+)-(\\d+)", "$2/$1")   // "05/2024"
Regex::replace("a.b", ".", "\\$")                      // "$$$"  -- リテラルの $
```

関数を渡すと、置換後の文字列を一致ごとに計算できます。関数は一致したグループを受け取ります
（添字 0 が一致全体）。関数の結果はそのまま挿入されます。

```
Regex::replace("a1b22", re"\d+") { g -> "<" + g[0].length() + ">" }        // "a<1>b<2>"
Regex::replace("x **b** y", re"\*\*(.+?)\*\*") { g -> "<b>" + g[1] + "</b>" }   // "x <b>b</b> y"
```

### 分割

```
Regex::split(input, pattern): List[String]   // 末尾の空フィールドも残ります: ("x;y;;", ";") は4フィールド
Regex::split(input, pattern, limit): List[String]
```

### ユーティリティ

```
Regex::quote(literal): String    // 特殊文字をエスケープ
Regex::isValid(pattern): Boolean
```

### 文字列に対する呼び出し

`Regex` の関数は、文字列のメソッドとしては呼べません。`s.findAll(p)` ではなく `Regex::findAll(s, p)` と
書きます。Java の `String` には、ここの関数と同じ名前のメソッドが4つあり、動作が違います。

| 値に対する呼び出し | 動作 | `Regex::` の形 |
|---|---|---|
| `s.replace(a, b)` | `a` を普通のテキストとして扱う | `a` を正規表現として扱う |
| `s.split(p)` | `String[]` を返し、末尾の空フィールドを捨てる | `List` を返し、残す |
| `s.matches(p)`、`s.replaceFirst(p, r)` | `s` が Java から来た `null` なら `NullPointerException` を投げる | `false` と `""` を返す |

```
"a1b22c333".replace("\\d+", "-")          // "a1b22c333"。\d+ というテキストは含まれない
Regex::replace("a1b22c333", "\\d+", "-")  // "a-b-c-"
```

### アンカー付きマッチ

```
Regex::matchGroups(input, pattern): List[String]
```

`input` **全体**が一致したときはグループのリストを、しなければ `null` を返します。添字 0 がグループ 1 です。
一致に加わらなかったグループは `""` になります。`case re"..." (a, b) =>` というパターンが使っています。

```
Regex::captureGroup(input, pattern, group): String?
```

入力全体が一致したときに、1 から数えたグループを1つ返します。入力が一致しないときも、グループが一致に
加わらなかったときも `null` です。そのため、ないグループと空のグループを区別できます。
`record ... from re"..."` の `T?` のコンポーネントが使っています。

### Pattern リテラルのオーバーロード

`re"..."` リテラルは `java.util.regex.Pattern` です。上のどのメソッドも、テキストの代わりに受け取れます。

```
Regex::matches(input, pattern: Pattern): Boolean
Regex::find(input, pattern: Pattern): Boolean
Regex::findAll(input, pattern: Pattern): List[String]
Regex::findFirst(input, pattern: Pattern): String
Regex::groups(input, pattern: Pattern): List[String]
Regex::groupsAll(input, pattern: Pattern): List[List[String]]
Regex::replace(input, pattern: Pattern, replacement): String
Regex::replaceFirst(input, pattern: Pattern, replacement): String
Regex::split(input, pattern: Pattern): List[String]
Regex::split(input, pattern: Pattern, limit): List[String]
```

```
val p = re"[\w.]+@[\w.]+";
val emails: List[String] = Regex::findAll("alice@example.com", p);
```

### 例

```
val text: String = "Email: alice@example.com, bob@test.org";
val emails: List[String] = Regex::findAll(text, "[\\w.]+@[\\w.]+");
// ["alice@example.com", "bob@test.org"]

val masked: String = Regex::replace(text, "@[\\w.]+", "@***");
// "Email: alice@***, bob@***"

if (Regex::matches("hello123", "[a-z]+\\d+")) {
  IO::println("パターンマッチ!");
}
```

---

## 次のステップ

- [基本構文](../guide/basic-syntax.md) - 言語構文の詳細
