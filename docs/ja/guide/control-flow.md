# 制御フロー

## 条件分岐

`if` / `else` は条件を括弧で囲みません。式としても使えます。

```onion
if condition { doThis() } else { doThat() }

val max = if a > b { a } else { b }      // if は式
val fare = 100 + if adult { 50 } else { 0 }   // 演算の途中にも書ける。条件の中ではかっこで囲む
```

`else if` のチェーンも書けます。条件内での代入は括弧で囲みます（`while (x = read()) != null`）。

## ループ

```onion
while cond { ... }

for var i: Int = 0; i < 10; i++ { ... }

do { ... } while cond

foreach x: Int in 0..10 { ... }          // 範囲: a..b は包含、a..<b は排他
foreach (k, v) in map { ... }            // Map のエントリ分解
foreach (x, y, z) in points { ... }      // レコードなどの要素の分解
```

日付、`Long`、文字にも範囲があります。値が範囲に入っているかは `in` で調べます。

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 2026-01-31, 2026-02-01
foreach c in 'a'..'e' { print(c) }                       // abcde
println(0.5 in 0.0..<1.0)                                // true
```

要素がレコード、エントリ、リスト、配列なら、要素をその場で分解できます。

```onion
record Point(x: Int, y: Int, z: Int)
foreach (x, y, z) in [new Point(1, 2, 3)] { println(x + y + z) }   // 6
foreach (key, value) in ["a=1", "b=2"].map { s -> s.split("=") } { println(key) }
foreach (i, (key, value)) in ["a": 1, "b": 2].toList.withIndex { println("#{i} #{key}") }
```

## パターンマッチング（match）

`switch` ではなく `match` を使います。

```onion
value match {
case 1 | 2 | 3 => handleSmall()
case 4..99 => handleMedium()             // 範囲（両端を含む。4..<100 なら終わりを含まない）
case s: String => handleString(s)        // 型パターン（名前: 型）
case Point(x, y) => handlePoint(x, y)      // レコード分解
case n if n > 0 => handlePositive(n)     // ガード
case re"(\d+)" (num) => handleNumber(num)  // 正規表現パターン（コンパイル時に検査）
case _ => handleOther()
}
```

### 範囲

`case 90..100 =>` は、両端を含む範囲の値に一致します。`80..<90` は終わりを含みません。

```onion
def kind(c: Char): String = c match {
  case 'a'..'z' | 'A'..'Z' => "letter"
  case '0'..'9' => "digit"
  case _ => "other"
}

def level(load: Double): String = load match {
  case 0.0..<0.5 => "low"
  case 0.5..<0.9 => "busy"
  case _ => "full"
}
```

- 両端とは `<=` や `<` で比べます。そのため、`String` や `LocalDate` でも `case start..end =>` と書けます。
- `null` はどの範囲にも入りません。
- 範囲は型のすべての値を網羅しません。値として使う `match` には `case _ =>` が必要です。

### null になり得る値

`T?` の null は `case null =>` で受け取ります。残りの case は、`T` のときと同じく残りの値をすべて扱います。

```onion
def label(n: Int?): String = n match {
  case null => "none"
  case 0 => "zero"
  case k => "#{k + 1}"      // ここでの k は Int? ではなく Int
}

def show(p: Pair[Int, String]?): String = p match {
  case null => "none"
  case Pair(id, name) => "#{id}: #{name.trim()}"
}
```

レコードの中でも同じです。ガードのない前の case が null を受け取った要素は、null でない型になります。

```onion
def order(p: Pair[String?, String?]): Int = p match {
  case Pair(null, null) => 0
  case Pair(null, _) => -1
  case Pair(_, null) => 1
  case Pair(a, b) => a.compareTo(b)      // どちらも String? ではなく String
}
```

`case null =>` も `case _ =>` もない `T?` の `match` は E0070 です。

### 型と分解

パターンは入れ子にできます。型パターンも同様で、成分をその場で絞り込んで
絞り込んだ型のまま使えます。

```onion
sealed interface E {}
record Num(v: Int) conforms E
record Add(l: E, r: E) conforms E
record Wrap(x: Object)

e match {
  case Add(l, n: Num) => println("added " + n.v())  // ここでの n は Num
  case Add(l, r) => println("added something else")
  case n: Num => println("just " + n.v())
}

// 成分の宣言型がレコードでない場合にも使えます
// （入れ子のコンストラクタパターンでは表現できないケース）
w match {
  case Wrap(s: String) => println(s.toUpperCase())
  case Wrap(o) => println("not a string")
}
```

プリミティブ型も同じように書けます。読む人のために、成分の型を書いておくこともできます。

```onion
record Line(name: String, count: Int)

def show(line: Line): String = line match {
  case Line(_, 0) => "none"
  case Line(name: String, n: Int) => name + " x" + n
}
```

`Int` の成分に `n: Long` と書くように、決して合わない型は E0000 です。

成分には値も書けます。`==` で比較します。リテラル、`null`、`Color::RED`、
`limit + 1` のような式が使えます。

```onion
sealed interface Expr {}
record Lit(n: Int) conforms Expr
record Bin(op: String, l: Expr, r: Expr) conforms Expr

def eval(e: Expr): Int = e match {
  case Lit(n) => n
  case Bin("+", l, r) => eval(l) + eval(r)
  case Bin("*", l, r) => eval(l) * eval(r)
  case Bin(op, _, _) => throw new Exception("unknown operator: " + op)
}
```

- 値を書いた case は、そのレコードのすべてを扱ったことになりません。最後の `case` がなければ、この `match` は E0042 です。
- 複数の case で1つのレコードを網羅することもできます。`F(true, _)`、`F(false, true)`、`F(false, false)` があれば、`case _` は不要です。
- パターンに合った値の全体に名前を付けるには `@` を使います。`case all @ Bin(_, l, _) =>` と書くと、`all` の型は `Bin` になります。
  選択肢はかっこで囲みます: `case Bin(op @ ("+" | "-"), l, r) =>`。
- 1つの場所に複数の値を書くには `|` を使います。`case Bin("+" | "-", l, r) =>` のように書き、選択肢の中では名前を束縛できません。
- 同じ名前を束縛するパターンは、丸ごと `|` で並べられます：`case Add(l, r) | Sub(l, r) => [l, r]`。
- 大文字で始まる名前は、その名前の定数、値、ケースがあれば比較になります（`case Paint(RED, n) =>`）。
  小文字で始まる名前と、どこにもない名前は、新しい変数です。

sealed な階層に対しては網羅性が検査されます（漏れは E0042）。

それでも、キーのない Map や Java のメソッドからは `null` が来ることがあります。値を使う `match` は、そのとき
`NullPointerException` を投げます。値がないかもしれない場所では `case null =>` を書きます:

```onion
sealed interface Shape { record Circle(r: Int) conforms Shape; record Square(s: Int) conforms Shape }
val shapes: Map[String, Shape] = ["a": new Shape.Circle(1)]

def width(name: String): Int = shapes[name] match {
  case null => 0
  case Circle(r) => r * 2
  case Square(s) => s
}
```

### Java のネストした型にマッチする

型パターンには、Java のソースと同じくドット区切りでネストした Java クラスを書けます
（`Result.Ok`、`onion.Result.Ok`、`Map.Entry`）。標準ライブラリの直和型
`onion.Result`（`Ok`/`Err`）、`onion.Outcome`（`Ok`/`Bad`）、`onion.Option`（`Some`/`None`）
も、これでケースごとにマッチできます。

```onion
def describe(r: Result[Int, String]): String = r match {
  case o: Result.Ok => "ok " + (o.value() + 1)    // o は Result.Ok[Int, String]
  case e: Result.Err => "failed: " + e.error()
}
```

Onion の `enum` と同じく、束縛は検査対象の型引数を引き継ぐので、`o.value()` は `Int`、
`e.error()` は `String` になります。この 3 つは `sealed` な Java インターフェースで、網羅性検査は
Java クラスの `permits` も読みます。上の例から `Result.Err` を外すと E0042 になり、両方そろって
いれば `case _` は要りません。自作の jar にある sealed な階層でも同じです。

ネストしたクラスはドット区切りの名前でインポートでき（別名も可）、以後は単純名で使えます。

<!-- onion-example: fragment reason="Only the imports" -->
```onion
import {
  onion.Result.Ok
  onion.Result.Err as Failed
}
```

ドット区切りの名前は Java と同じ規則で解釈します。トップレベルクラスを指す最も長い接頭辞を
優先し、残りをその中のメンバークラスとみなします。つまり `a.b.C.D` は、クラス `a.b` の中の
`C.D` より先に、クラス `a.b.C` の中の `D` として解決されます。存在しないメンバー
（`Result.Okk`）は E0003 で、外側クラスのメンバーから候補を示します（`did you mean: Result.Ok`）。

分解パターンはどのレコードにも使えます。コンパイル済みライブラリのレコードは、ドット区切りの
名前で書きます（`case Result.Ok(v) => v`）。

`match` では、調べる値の型からどの `Ok` かが決まります。そのため、その型のケースは修飾なしで書けます。

```onion
def show(r: Result[Option[Int], String]): String = r match {
  case Ok(Some(n)) => "found " + n
  case Ok(None) => "nothing"
  case Err(message) => message
}
```

- 調べる型の中に入れ子になった型と、レコードパターンのフィールドで使えます。
- 同じ名前の型がスコープにあり、それが調べる型のケースなら、そちらを使います。
- フィールドのないケースは、名前だけで書けます。レコードパターンの中でも同じです（`case None =>`、`case Ok(None) =>`）。
  型の名前を付けて `case Option.None =>` とも書けます。

### リストパターン

`[...]` は、リストや配列を要素に分けます。`rest...` には、残りの要素が新しいリストとして入ります。

```onion
def run(words: List[String]): String = words match {
  case [] => "nothing to do"
  case ["add", name] => "adding " + name
  case ["remove", names...] => "removing " + names.size
  case [command, _...] => "unknown command: " + command
}

println(run("add milk".split(" ").toList))  // adding milk

def sum(xs: List[Int]): Int = xs match {
  case [] => 0
  case [first, rest...] => first + sum(rest)
}
```

- `...` がなければ、要素の数が一致するときだけ合います。
- `...` は1回だけ、どの位置にも書けます（`case [first, middle..., last] =>`）。使わない要素は `_...` と書きます。
- 要素にはどのパターンも書けます。値、`_`、`n: Int`、レコード、正規表現、別のリストなどです。小文字の名前は新しい変数で、
  `` `limit` `` と書くと比較になります。
- 正規表現のグループには、ここでも名前を付けられます（`case ["get", re"id=(\d+)" (id)] =>`）。
- 扱っていない長さがあれば、コンパイラが知らせます。`[]` と `[_, _...]` がそろえば、`case _` は不要です。
- 2つの値を同時に調べるには、リストにします（`[a, b] match { case [true, _] => ...; case [_, _] => ... }`）。調べる長さは、
  書いた要素の数だけです。型が違うときは、`new Pair(a, b)` と `case Pair(x, y) =>` を使います。
- `Object` の値では、その値がリストか配列のときに合います。

## break / continue

```onion
while true {
  if done { break }
  if skip { continue }
}
```

ループには `name: while ...` のようにラベルを付けられ（`for` / `foreach` /
`do...while` も同様）、`break name` / `continue name`
（ラベルは `break`/`continue` と同じ行に書く）で内側のループではなく
そのラベルの付いたループを対象にできます。外側のループを内側から抜けたり
次の周に進めたりできるのはこの形だけです。束縛されていないラベルの参照は
`[E0058]` になります。

```onion
outer: for var i: Int = 0; i < 3; i = i + 1 {
  for var j: Int = 0; j < 3; j = j + 1 {
    if i == 1 && j == 1 { break outer }      // outer の for ごと抜ける
    println(i + "," + j)
  }
}
```

ラベル付き `break`/`continue` は、それとラベルの付いたループの間にある
`synchronized` ブロックや `try`（try-with-resources を含む）も正しく巻き戻します
— モニタは解放され、リソースは通常どおり制御を抜けた場合と同じようにクローズ
されます。

## 例外処理

```onion
try {
  riskyOperation()
} catch e: Exception {
  println(e.message())
} finally {
  cleanup()
}
```

複数の `catch`、multi-catch（`catch e: IOException | SQLException`）、try-with-resources（`try (val r = open()) { ... }`、逆順にクローズ）も書けます。

## Do記法（モナド合成）

`Option`・`Result`・`Future` のようなモナド型に対する操作を連鎖させるための構文です。内部的には `flatMap`/`map` 呼び出しに展開されます。

```onion
do[Option] { a <- getA(); b <- getB(); yield a + b }
do[List]   { x <- [1, 2]; y <- ["a", "b"]; yield x + y }   // 内包表記
```

### エラーの早期終了（ショートサーキット）

途中のどれか一つが失敗すると、do ブロック全体がそこで打ち切られ、以降のバインドは実行されません：

```onion
val result: Option[Int] = do[Option] {
  x <- Option::some(10)    // 成功
  y <- Option::none()      // ここで失敗 - 打ち切られる
  z <- Option::some(30)    // 実行されない
  yield x + y + z
}
println(result.isEmpty())
```

Output:
```
true
```

### 途中の値と副作用

do ブロックに書けるのは `x <- expr` のバインドと、最後の `yield` だけです。`val`/`var` や、単独の文は書けません。

- 途中の値に名前を付けるときは、バインドします：`doubled <- Option::some(x * 2)`。
- `do[Result]` の中の `y <- Result::ok(e)`（または `Result::successful(e)`）は `val y = e` と同じです。ブロックのエラー型は、ほかのバインドから決まります。これは `onion.Result` だけに当てはまり、自分で定義した `Result` という名前のクラスには当てはまりません。
- 副作用を実行するときは、`yield` のブロックの中で、結果の前に書きます。

```onion
def parseNumber(s: String): Option[Int] = Option::some(JInteger::parseInt(s))
def validateRange(n: Int): Option[Int] = if n < 100 { Option::some(n) } else { Option::none() }

val result: Option[Int] = do[Option] {
  x <- parseNumber("21")
  doubled <- Option::some(x * 2)   // 途中の値
  y <- validateRange(doubled)
  yield {
    println("Valid: " + y)         // 副作用
    y
  }
}
println(result.get())
```

Output:
```
Valid: 42
42
```

## 次のステップ

- [関数](functions.md) - 関数定義とラムダ
- [Null安全](null-safety.md) - nullable型とスマートキャスト
