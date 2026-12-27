# 変数と型

## 変数宣言

`val` は不変、`var` は可変です。型は推論されますが、明示もできます。

```onion
val x: Int = 42
var name: String = "ko"
val inferred = 3.14        // 型推論で Double
```

## 型システム

### プリミティブ型

先頭が大文字です：`Int` / `Long` / `Double` / `Float` / `Boolean` / `Byte` / `Short` / `Char`。

```onion
val i: Int = 42
val l: Long = 100L         // L 接尾辞
val d: Double = 3.14
val f: Float = 2.5f        // f/F 接尾辞（d/D も可）
```

`Double` / `Int` などはプリミティブとして直接書け、`Object` / `Number` のスロットへは自動的にボクシングされます（ラッパークラスは `JDouble` / `JInteger` …）。

### 参照型・配列型

`String`、クラス型、インターフェース型、そして `List[T]` / `Map[K, V]`。後の2つには
リテラル形式があるので、型を書かずに済むことがほとんどです。

```onion
val s: String = "hello"
val names = ["ann", "bo"]              // List[String] と推論される
val ages  = ["ann": 30, "bo": 25]      // Map[String, Int] と推論される
val empty: List[String] = []           // 推論の手がかりが無いときは型を書く
```

標準ライブラリはリストを受け取り・返すので、プログラムを流れるのはこれらの型です。

配列もありますが、使うのは Java と話すときです——`main(args: String[])`、バイナリ I/O の
`byte[]`、可変長引数。

```onion
val arr: Int[] = new Int[5]
arr[0] = 10
val len = arr.length       // 配列は .length、リストは .size
```

### Nullable型

`T?` で `null` を許可します。詳細は [Null安全](null-safety.md) を参照してください。

```onion
val maybe: String? = null
```

### ボトム型（Nothing）

`Nothing` はすべての型のサブタイプであり、`return`・`throw`・`break`・`continue` のような、
決して値を返さない式に使われます。

必ず例外を投げる関数や、終わらない関数の戻り値の型にも書けます。その呼び出しは、値が必要な場所に置けます。

```onion
def fail(message: String): Nothing { throw new IllegalArgumentException(message) }

def port(text: String): Int = text.toIntOrNull() ?: fail("not a port: #{text}")
println(port("8080"))   // 8080
```

- `if x == null { fail("no x") }` の後では、`x` は null ではありません。
- 本体の末尾に到達する可能性があると、E0067 になります。
- この型を書けるのは `def` の戻り値だけです。変数、引数、`() -> Nothing` には書けません。

## 型キャスト

`as` 演算子を使います。メソッドチェーンには括弧が必要です。

```onion
val btn = (event.source as JButton)
val text = (obj as JButton).getText()
```

- 拡大変換（`Int` → `Long` → `Double`）は自動です。リストや Map から取り出した数も同じです（`val n: Long = xs[0]`）
- 縮小変換は明示的な `as` が必要です

## 変数スコープ

ローカル変数、フィールド、static 変数があります。トップレベルの `val` はスクリプトの合成クラスのフィールドに昇格されつつ、`if x != null` のスマートキャストも効きます。

### 複数のファイルとトップレベルの値

プロジェクトのファイルは、互いのトップレベルの `val` と `var` を名前で参照できます。関数と同じです。

```onion
// src/config.on
val names = ["a", "b"]
def size(): Int = names.size
```

```onion
// src/main.on
println(names[0])   // a
println(size())     // 2
```

- **実行するファイル**は、ほかの文と並んだ順に値を設定します。
- **それ以外のファイル**は、値を読む関数、メソッド、クラスが使われる直前に、すべての値をまとめて設定します。ほかの文は実行されません。そこでの `args` は空です。
- 自分のファイルの名前が優先されます。ほかの 2 つのファイルが同じ名前を宣言していると E0002 になります。
- `var` は、`src/` の別のファイルから変更できます。`tests/` のテストからは読むだけです。
- 別々のファイルの値が互いの型を必要とするときは、片方に型を書きます（`val limit: Int = ...`）。

コンパイル済みのライブラリの関数と値は、モジュールを import すると使えます。ライブラリの `var` は読むだけです。

```onion
import { geo.* }          // ライブラリの宣言は `module geo`

println(area(3, 2))       // geo のトップレベルの関数
println(names.size)       // geo のトップレベルの値
```

- 自分のプロジェクトの名前と、静的 import が優先されます。`max(1, 2)` は、すべてのファイルが import している `Math::max` のままです。ライブラリのものは `geoMain::max(1, 2)` と書きます。
- import した 2 つのライブラリが同じ名前を持つときは、見つからない扱いになります。クラス名を付けて書きます。`geo.on` の `area` なら `geoMain::area(3, 2)` です。
- `internal def` と書いた関数は、そのモジュールの中でだけ使えます。

## 分解宣言

`val (a, b) = expr` は、レコードの構成要素を順に名前へ入れます。`Map.Entry` ならキーと値です。
`var` にすると、あとから代入できます。`expr` の評価は1回だけで、名前の数が合わなければコンパイルエラーです。

```onion
record Point(x: Int, y: Int)

val (a, b) = new Point(1, 2)   // a = 1, b = 2
var (mx, my) = new Point(7, 8)
mx = mx + 1
```

リストと配列は、添字の順に分解します。要素が名前より少ないと、例外を投げます。

```onion
val (key, value) = "name=Alice".split("=", 2)   // key = "name", value = "Alice"
```

最後の名前に `...` を付けると、残りの要素を受け取ります。

```onion
val (command, args...) = "add milk eggs".split(" ")   // command = "add", args = ["milk", "eggs"]
```

要素も、その場で分解できます。

```onion
record Line(from: Point, to: Point)

val ((x1, y1), (x2, _)) = new Line(new Point(1, 2), new Point(3, 4))   // x1 = 1, y1 = 2, x2 = 3
```

`_` は値を使わないという意味で、何度でも書けます: `val (_, _, year) = date.split("/")`。
`foreach`（[制御構文](control-flow.md)）と[トレイリングラムダ](lambda-expressions.md#トレイリングラムダ)でも、
同じように分解できます。

## ジェネリック型

ジェネリック型は `[]` で型引数を指定します（raw 型は禁止 = E0066）。型引数にはプリミティブ型（`Int` など）も使え、JVM の消去に伴い境界で自動的にボックス化／アンボックス化されます：

```onion
val list: ArrayList[Int] = new ArrayList[Int]
list.add(1)
val x: Int = list.get(0)
```

### 型引数の不変性

型引数は**不変**です。`Dog` が `Animal` の派生型であっても、`Box[Dog]` は `Box[Animal]` に代入できません（ヒープ汚染を防ぐため）。互換なのは同一のパラメータ化だけです：

```onion
class Animal { public: def this {} }
class Dog extends Animal { public: def this {} }

class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}

val bd: Box[Dog] = new Box(new Dog())
val same: Box[Dog] = bd        // OK: 同一のパラメータ化
// val wide: Box[Animal] = bd  // エラー E0000: Box[Dog] は Box[Animal] ではない
```

不変性は型*引数*に適用されるもので、ジェネリッククラス自体は通常の派生関係に従います（例: `ArrayList[String]` は `List[String]`）。

中身を取り出すだけの型は、型引数の派生関係に従います。`Option`、`Result`、`Outcome`、`Future`、
`Pair` がそうです。関数も、結果についてはそうなります。引数については逆です。

```onion
sealed interface Refusal {}
record Overdrawn(by: Int) conforms Refusal

def withdraw(sum: Int): Result[Int, Overdrawn] = Result::err(new Overdrawn(sum))
def order(sum: Int): Result[Int, Refusal] = withdraw(sum)   // Overdrawn は Refusal

val make: Object -> Overdrawn = o -> new Overdrawn(1)
val wide: String -> Refusal = make
```

`List`、`Map`、自分で書いたクラスの型引数は、同じでなければなりません。

## 次のステップ

- [Null安全](null-safety.md) - nullable型とスマートキャスト
- [制御フロー](control-flow.md) - if、ループ、match
