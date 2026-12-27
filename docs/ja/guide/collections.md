# コレクション

OnionはJavaのコレクションクラスをそのまま使用し、リテラル構文・パイプライン・範囲イテレーションを追加しています。

## リストリテラル

```onion
val xs = [1, 2, 3]   // java.util.List（可変 ArrayList）
val empty = []
xs[0]                 // インデックス読み取り
xs[1] = 42            // インデックス書き込み
xs[2] += 1            // 複合代入
xs + [4, 5]           // 新しいリスト。xs 自身は変わらない
[0] * 9               // 0 が 9 個並んだ新しいリスト
xs << 6 << 7          // xs 自身に 2 つとも加える
```

`+` は部分型のリストも受け取ります。`List[Shape]` と `List[Circle]` を足すと `List[Shape]` になります。
`List[Circle]` と `List[Square]` を足すと、共通の親のリスト、つまり `List[Shape]` になります。

自分で宣言した型を混ぜたリテラルは、共通の親のリストになります。`[new Circle(1), new Square(2)]` は `List[Shape]` です。
`["a", 1]` のように、共通なのが `Object` か Java の型だけなら、`List[Object]` になります。

並べたリテラルは、要素の型を共有します。`[["a", 1], ["b", null]]` は `List[List[Object?]]` なので、`xs[1].size` と書けます。
変数に入ったリストは、元の型のままです。

型を宣言すると、中の数値も広い型に変わります。`val xs: List[Double] = [1, 2.5]` の中身は `1.0` と `2.5` です。
`xs.add(3)` は `3.0` を加えます。宣言がないときは、次のようになります。

- 整数のリテラルは、並んだ数の型に合わせます。`[1, 2.5]` は `List[Double]` です。
- 変数は元の型のままです。`val n = 1` のとき、`[n, 2.5]` は `List[Object]` です。`["lines": 1, "total": 2.5]` のような Map の値も同じです。
- `Result[Int, String]` と `Result[User, String]` を並べると、`List[Result[Object, String]]` になります。
  `Option`、`Outcome`、`Future`、`Pair` も同じです。

最後の要素の後にもカンマを書けます。複数行に分けたとき、どの行も同じ形になり、1 行の追加が 1 行の差分で
済みます。引数、パラメータ、レコードの成分、マップの項目、型引数でも同じです。

```onion
record Server(
  host: String,
  port: Int = 80,
)

val servers = [
  new Server("a"),
  new Server("b", port = 8080),
]
println(servers.size)   // 2
```

## マップリテラル

```onion
val ages = ["alice": 12, "bob": 34]   // 挿入順を保持する LinkedHashMap
val none = [:]                        // 空マップ
ages.get("alice")                     // 12
ages["alice"]                         // 12  — 添字での読み取り（get と同じ）
ages["carol"] = 9                     // 添字での代入（put にコンパイルされる）
ages["alice"] += 1                    // 添字を介した複合代入
foreach k: String in ages.keySet() { println(k) }
```

## セット

セットは、リストに `toSet` を付けて書きます。要素の型は、セットに期待される型に合わせます。

```onion
val primes = [2, 3, 5].toSet          // Set[Int]。この順序を保つ
val ids: Set[Long] = [1, 2].toSet
val seen: Set[String] = [].toSet      // 空のセット。後から追加できる
seen << "a"
println(3 in primes)                  // true
```

## 空リテラル

`[]` と `[:]` は自身の要素型を持たないため、コンパイラは周囲の文脈から型を決定します。これは `val` 宣言・戻り値・フィールド初期化子ではすでに機能していましたが、**引数位置**でも動作するようになりました。期待される引数の型が要素型を与えます：

```onion
import {
  java.util.List
  java.util.Map
}

def size(xs: List[String]): Int = xs.size()
def count(m: Map[String, Integer]): Int = m.size()

size([])      // 0  - [] は List[String] のパラメータ型を受け取る
count([:])    // 0  - [:] は Map[String, Integer] のパラメータ型を受け取る
```

期待型は**分岐やオペランドの位置**にも伝わります。`if`/`else` や `match` の分岐、`try`/`catch` の分岐、`?:` の右オペランド、`do` ブロックの `yield` にある空リテラルも、エラーにならず要素型を推論します：

```onion
def pick(b: Boolean): List[Int] = if b { [] } else { [1] }   // [] は List[Int]
def orEmpty(o: List[Int]?): List[Int] = o ?: []              // [] は List[Int]
```

`fold` も空リテラルから始められます。中身の型はラムダから決まります：

```onion
val doubled = [1, 2].fold([]) { acc, x -> acc + [x * 2] }                 // List[Int]
val sizes = ["a", "bc"].fold([:]) { acc, w -> acc + [w: w.length()] }    // Map[String, Int]
```

sealed な型の1つのケースからも始められます。結果は、ラムダが返す型になります：

```onion
sealed interface State { record Empty() conforms State; record Total(n: Int) conforms State }
def add(s: State, n: Int): State = s match {
  case State.Empty() => new State.Total(n)
  case State.Total(k) => new State.Total(k + n)
}
val end = [1, 2].fold(new State.Empty()) { s, n -> add(s, n) }    // State
```

`Result::ok(0)` から始めると、エラーの型は決まりません。結果の型を宣言すると、その型で補われます：

```onion
def digit(s: String): Result[Int, String] =
  if s.matches("[0-9]") { Result::ok(s.toInt()) } else { Result::err("not a digit: " + s) }

val sum: Result[Int, String] = ["1", "2"].fold(Result::ok(0)) { acc, s ->
  acc.flatMap { n -> digit(s).map { d -> n + d } }
}
```

`acc.add(x)` のように `acc` のメソッドを呼ぶだけのラムダからは決まりません。その場合は型を宣言してください。

## パイプライン

`java.util.List` と `java.lang.Iterable` にはヘルパーメソッド（組み込み。import は不要）が追加されており、トレイリングラムダでチェインできます：

```onion
val lines = ["alpha beta", "gamma", "alpha delta"]

val lengths = lines
  .filter { s -> s.contains("alpha") }
  .map { s -> s.length() }       // [10, 11]
```

バッチ分割・ウィンドウ化のヘルパーも同様にチェインできます：

```onion
val nums = [1, 2, 3, 4, 5, 6, 7]
nums.chunked(3)      // [[1,2,3], [4,5,6], [7]]  — 固定サイズのバッチ
nums.windowed(3)     // [[1,2,3], [2,3,4], ...]  — スライディングウィンドウ
nums.slice(1, 4)     // [2, 3, 4]                — 範囲をクランプする部分リスト
```

## 含まれるかを調べる

`x in xs` は、`xs` に `x` が含まれるときに true です。`x !in xs` はその逆です。

```onion
val fruits = ["apple", "fig"]
val prices = ["apple": 120]

println("fig" in fruits)       // true
println("pear" !in fruits)     // true
println("apple" in prices)     // true。Mapではキーを調べる
println(5 in 1..10)            // true
println('e' in "hello")        // true
```

`xs.contains(x)` と同じ意味です。自分のクラスでも、`contains` メソッドがあれば使えます。

## 範囲（Range）

`a..b`（両端含む）と `a..<b`（末端を含まない）で整数範囲を作成できます：

```onion
foreach i: Int in 1..5 { println(i) }         // 1 2 3 4 5
foreach i: Int in 0..<xs.size() { use(xs[i]) }    // インデックスイテレーション

val r = 2..4
r.size()       // 3
r.contains(3)  // true
```

範囲を添字にすると、`String`、`List`、配列の一部を取り出せます：

```onion
val s = "hello"
s[1..3]              // "ell"
s[0..<2]             // "he"
s[2..]               // "llo"（最後まで）
s[..1]               // "he"（先頭から）
[10, 20, 30][1..2]   // [20, 30]（新しい List）
s.getBytes()[0..3]   // 4要素の新しい Byte[]
```

`a + b` は、同じ型の2つの配列をつないだ新しい配列です。リストの `+` と同じです。

範囲外の位置は、`s[9]` と同じく `IndexOutOfBoundsException` になります。はみ出した分を
切り詰めたいときは `xs.slice(from, to)` か `Strings::substring(s, from, to)` を使います。

## ソート

`Comparator` が期待される箇所にラムダを渡せます：

```onion
val xs = [3, 1, 2]
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

## マップのイテレーション

入れ子のクラス名は型位置で使えます：

```onion
foreach (name, age) in ages {            // エントリ分割代入
  println(name + " is " + age)
}

foreach e: Map.Entry[String, Integer] in ages.entrySet() { // 明示的エントリ形式
  println(e.getKey() + " is " + e.getValue())
}
```

## 次のステップ

- [基本構文](basic-syntax.md) - 配列と基本的な構文
- [Javaとの相互運用](java-interop.md) - Java コレクションクラスの詳細
- [標準ライブラリ](../reference/stdlib.md) - 組み込みユーティリティ
