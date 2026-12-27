# 関数

Onionでは `def` キーワードで名前付き関数（メソッド）を定義します。ラムダ式（匿名関数）もサポートしています。

## 基本的な関数定義

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("Alice")
println(message)  // "Hello, Alice!"
```

式ボディ（`=`）と文ボディ（`{ }`）の両方が使えます：

```onion
def square(x: Int): Int = x * x           // 式ボディ

def max(a: Int, b: Int): Int {            // 文ボディ
  if a > b { return a }
  b
}
```

### 複数行の本体を持つ関数

本体の最後の式が、関数の値になります。ラムダと同じです。途中で返すには `return` を使います：

```onion
def grade(points: Int): String {
  if points < 0 { return "invalid" }
  val percent = points * 100 / 40
  if percent >= 80 { "good" } else { "fair" }
}

println(grade(35))  // good
```

- `else` のある `if`、`match`、`try` では、実行されたブロックの最後の式が値になります。
- `else` のない `if` のように、値がないまま終わるパスは E0067 です。

長いパラメータリストは複数行に分けられます。`(` の後、`,` の後、`)` の前で改行できます。

```onion
def volume(
  width: Int,
  height: Int,
  depth: Int
): Int = width * height * depth

println(volume(2, 3, 4))  // 24
```

## デフォルト引数と名前付き引数

パラメータにデフォルト値を設定できます。呼び出し側は省略したり名前を指定して渡せます：

```onion
def greet(name: String, greeting: String = "Hello"): String {
  return greeting + ", " + name
}

greet("kota")                         // Hello, kota
greet("kota", "Yo")                   // Yo, kota
greet(greeting = "Hi", name = "kota") // 名前付き引数（順序自由）
```

デフォルト値は、引数を省略するたびに、呼ばれたメソッドの中で評価されます。使えるものは次のとおりです。
- それより前に宣言した引数: `def range(from: Int, to: Int = from + 10)`
- レシーバ（呼び出し先のオブジェクト）のフィールドとメソッド。private なものも含みます: `def f(n: Int, m: Int = this.limit)`

自分自身や、後ろの引数を参照するデフォルト値は `E0002` です。

デフォルト値は、コンパイル時に呼び出しが解決されたメソッドのものが使われます。実行時のオブジェクトのクラスでは決まりません:

```onion
class A {
public:
  def this {}
  def f(n: Int = 5): Int = n
}
class B extends A {
public:
  def this {}
  override def f(n: Int = 9): Int = n * 100
}

val b = new B()
val a: A = b
a.f()   // 500: A のデフォルト値（5）で B の f を呼ぶ
b.f()   // 900: B のデフォルト値（9）
```

サブクラスに同じ名前のメソッドがあっても、継承したデフォルト値が置き換わることはありません。

## 可変長引数（Varargs）

最後の引数を `Type...` と宣言すると、残りの引数が配列にまとめられます。
`xs...` と書くと、手元にあるリストの要素を渡せます：

```onion
def join(parts: String...): String {
  var r = ""
  foreach p: String in parts { r = r + p }
  return r
}

val rest = ["b", "c"]
join("a", "b", "c")   // "abc"
join("a", rest...)    // "abc"
```

- `xs...` は最後の引数に書きます。`xs` には `List`、`Set`、範囲などの `Iterable` と、配列を使えます。
- `T...` の引数なら、どこでも使えます。コンストラクタ、拡張メソッド、`String::format("%s-%s", parts...)` のような Java のメソッドも同じです。
- `T...` の引数がない呼び出しでは E0133 になります。

`T...` の前の引数には、デフォルト値を書けます。呼び出しがその手前で終わると使われます：

```onion
def log(text: String, level: Int = 1, tags: String...): String = "#{level} #{text} #{tags.length}"

log("up")                  // "1 up 0"
log("up", 2, "net", "db")  // "2 up 2"
```

可変長引数の位置に書いたラムダも、ほかの位置と同じく要素の型に変換されます：

```onion
def runAll(tasks: Runnable...): void {
  foreach t: Runnable in tasks { t.run() }
}

runAll(() -> println("first"), () -> println("second"))
```

## 拡張メソッド（Extension Methods）

`extension` ブロックで既存の型（Javaクラスを含む）にメソッドを追加できます：

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}

println("hello".shout())   // HELLO!
```

`this.` は省けます。`toUpperCase() + "!"` と書いても同じ意味です。同じ名前のローカル変数や関数があれば、そちらが優先されます。

ブロックは、キーワードの直後で自分の型パラメータを宣言できます。型パラメータは、レシーバーの型とすべてのメソッドで使えます。呼び出しでは、レシーバーから推論されます：

```onion
extension[K, V] Map[K, V] {
  def firstKey(): K? {
    foreach e in this.entrySet() { return e.getKey() }
    return null
  }
}

val ages: Map[String, Int] = ["ann": 31]
val name: String? = ages.firstKey()   // K は String
```

- 上限はクラスと同じ書き方です：`extension[T extends Comparable[T]] List[T]`
- メソッドは自分の型パラメータを足せます：`def pairWith[U](u: U): Map[T, U]`
- `extension[T] List[T]` と `extension List[Int]` を並べると、`List[Int]` への呼び出しは曖昧になります（E0006）。`extension List` と並べた場合と同じです。
- ライブラリの拡張は、そのモジュールと一緒に取り込みます：`import { geo.text.* }`。プロジェクトのテストは、`src/` の拡張をimportなしで使えます。`src/` がモジュールを宣言しているときは、importが必要です。

型パラメータをそのままレシーバーにすると、すべての値にメソッドを足せます。レシーバーの型に `?` を付けると、null にも使えます：

```onion
extension[T] T {
  def also(act: (T) -> void): T { act(this); return this }
}
extension String? {
  def orText(text: String): String = if this == null { text } else { "" + this }
}

val sorted = [3, 1].also { xs -> xs.sort() }.size   // also の後も List[Int] のまま
val nick: String? = null
println(nick.orText("none"))                        // none
```

- 上限を付けると、対象の値を絞れます：`extension[C extends Comparable[C]] C`。`[T extends Object]` と書くと、null があり得る値には先に確認が必要です。
- クラス自身が持つメソッドが優先されます。その場合も、null の確認が必要です。

演算子の名前（`plus`、`minus`、`times`、`div`、`rem`）のメソッドは、その演算子になります。左側が数のときも同じです：

```onion
record Vec(x: Double, y: Double) {
public:
  def times(k: Double): Vec = new Vec(x * k, y * k)
}
extension Double {
  def times(v: Vec): Vec = v * this
}

println(2.0 * new Vec(1.0, 3.0))   // Vec(x=2.0, y=6.0)
```

`Int` は `Double` として扱えるので、`2 * v` でも同じメソッドが見つかります。

Onionには、importなしで使える次の拡張メソッドが付いています。Onion自身で書かれています（`src/main/onion/onion/prelude/Prelude.on`）：

| 呼び出し | 結果 |
|---|---|
| `(0..<10).step(3)` | `[0, 3, 6, 9]`：範囲のn個ごとの値 |
| `Map[K, V]` の `m.toList` | `List[Map.Entry[K, V]]`（マップの順序のまま） |
| `Int[]`、`Double[]` などの `arr.toList` | `List[Int]`、`List[Double]` など |
| `Map[K, V]` の `m.mapValues { ... }`、`m.filter { k, v -> ... }` など | [Map のメソッド](../reference/stdlib.md#map-のメソッド)を参照 |
| `List[T]` の `xs.groupBy { ... }`、`xs.countBy { ... }` | キーごとの要素、またはその個数を持つ `Map` |
| `Set[T]` の `a.union(b)`、`a.filter { ... }` など | [Set のメソッド](../reference/stdlib.md#set-のメソッド)を参照 |
| `Iterable[T]` の `(1..5).map { ... }`、`it.foldl(0) { acc, x -> ... }` など | [Iterable のメソッド](../reference/stdlib.md#iterable-のメソッド)を参照 |

同じ名前の `extension` を自分で書くと、そちらが優先されます。

## ローカル関数

メソッドの中、または任意のブロックの中に `def` を書くと、そのブロックだけから見える関数になります。

```onion
def total(xs: List[Int]): Int {
  var sum = 0
  def add(x: Int): void { sum += x }
  def fact(k: Int): Int {
    if k <= 1 { return 1 }
    return k * fact(k - 1)
  }
  foreach x in xs { add(fact(x)) }
  return sum
}
```

- まわりのローカル変数を読み書きできます（上の `sum`）。
- 自分自身を呼び出せます。宣言した位置からブロックの終わりまで見えます。
- 続けて宣言した関数どうしは、順番に関係なく互いを呼び出せます（[例](#local-functions-that-call-each-other)）。
- ブロックの中では、同じ名前の関数やメソッドを隠します。受け取れない引数はコンパイルエラーです。外側の関数は試されません。
- 関数値なので、そのまま渡せます。例: `val f: (Int) -> Int = fact`
- 引数がなくても括弧が必要です。例: `def now(): Long = ...`
- 末尾の引数にはデフォルト値を書けます。例: `def log(text: String, level: Int = 1): void { ... }`
  デフォルト値は、省略した呼び出しのたびに計算します。
- 引数は順番に渡します。名前では渡せません。可変長引数と型パラメータは書けませんが、外側のメソッドの型パラメータは使えます。
- 末尾位置の自己呼び出しは、メソッドと同じくループになります。スタックは消費しません。

### 互いに呼び合うローカル関数 {: #local-functions-that-call-each-other }

`sum` は、後で宣言される `atom` を呼び出しています。

```onion
def value(s: String): Int {
  var at = 0
  def sum(): Int {
    var n = atom()
    while at < s.length() && s[at] == '+' { at++; n += atom() }
    return n
  }
  def atom(): Int {
    if s[at] == '(' { at++; val n = sum(); at++; return n }
    at++
    return s[at - 1] - '0'
  }
  return sum()
}

println(value("1+(2+3)+4"))   // 10
```

使えるのは、続けて宣言した関数どうしです。間に `val` などの文があると、そこでグループが終わります。その文より上の関数から、下の関数は見えません。

### 自分を呼び出すラムダ {: #lambda-that-calls-itself }

関数型を書いた `val` は、ラムダの中で自分の名前を使えます。

```onion
val fact: (Int) -> Int = n -> if n <= 1 { 1 } else { n * fact(n - 1) }

println(fact(5))  // 120
```

型は必ず書きます。`fact` という名前の関数がすでに見えている場合は、その関数が呼ばれます。

## 末尾再帰の最適化

末尾位置の自己再帰呼び出しはコンパイラが自動的にループに変換します。大きな深さでもスタックオーバーフローが起きません：

```onion
def factorialTail(n: Int, acc: Int): Int {
  if n <= 1 { return acc }
  return factorialTail(n - 1, n * acc)  // 末尾呼び出し → ループに最適化
}

def factorial(n: Int): Int = factorialTail(n, 1)

println(factorial(1000))  // スタックオーバーフローなし
```

ローカル関数の再帰も、[自分を呼び出すラムダ](#lambda-that-calls-itself)の再帰も最適化されます。

自動で最適化されるのは自己再帰（メソッドが自分自身を末尾位置で呼ぶ場合）だけです。相互再帰（複数のメソッドが末尾位置で互いを呼び合う場合）は自動検出の対象外ですが、`@TailRecursive` アノテーションを付けることでオプトインできます。コンパイラはグループ全体を1つの状態機械メソッドにまとめます：

```onion
class Parity {
private:
  @TailRecursive
  def isEven(n: Int): Boolean {
    if n == 0 { return true }
    return isOdd(n - 1)
  }

  @TailRecursive
  def isOdd(n: Int): Boolean {
    if n == 0 { return false }
    return isEven(n - 1)
  }
public:
  def check(n: Int): Boolean = isEven(n)
}

println(new Parity().check(100000))  // true、スタックオーバーフローなし
```

最適化されるのは、グループの全メンバーが `private` で、戻り値の型とパラメータの型がすべて一致し、グループ内の末尾呼び出しがすべて同じグループの別メンバーを対象にしている場合だけです。条件を満たさないグループはエラーにはならず、アノテーションが単に効果を持たないだけですが、コンパイラは警告 `W0016` を出してコンパイル時に気付けるようにします。詳細は [末尾呼び出し最適化](../compiler/tail-call-optimization.md#tailrecursive-による相互再帰) を参照してください。

## 高階関数

関数を引数として受け取ったり返したりできます：

```onion
def applyTwice(f: (Int) -> Int, value: Int): Int {
  val temp: Int = f(value)
  return f(temp)
}

val increment: (Int) -> Int = (x: Int) -> { return x + 1; }
val result: Int = applyTwice(increment, 5)  // 7
```

## メソッドのオーバーロード

引数の型が違えば、同じ名前のメソッドを複数書けます。当てはまるメソッドが複数あるときは、Java と同じく、最も具体的なものが呼ばれます。`of(xs: List[E])` は、何でも受け取る `of(x: T)` より優先されます。

```onion
class Sizes {
  public:
    static def of[T](x: T): String = "one value"
    static def of[E](xs: List[E]): String = "a list of #{xs.size}"
}

println(Sizes::of([1, 2]))   // a list of 2
println(Sizes::of("a"))      // one value
```

渡した引数だけで足りるものは、デフォルト値を使うものより優先されます。

```onion
def pick(a: Int): String = "one"
def pick(a: Int, b: Int = 2): String = "two"

println(pick(1))      // one
println(pick(1, 3))   // two
```

ラムダは、`Object` の引数より、関数や Java のインターフェースの引数に優先して渡されます。

```onion
import { java.util.function.Supplier }

class Cache {
  public:
    static def add(x: Object): String = "kept"
    static def add(x: Supplier[String]): String = "asked: " + x.get()
}

println(Cache::add(() -> "a"))   // asked: a
```

## staticメソッド

クラスレベルのメソッドは `static` で定義し、`::` でアクセスします：

```onion
class MathUtils {
  public:
    static def square(x: Int): Int = x * x
    static def cube(x: Int): Int = x * x * x
}

println(MathUtils::square(5))  // 25
println(MathUtils::cube(3))    // 27
```

## 次のステップ

- [ラムダ式](lambda-expressions.md) - 匿名関数の詳細
- [クラスとオブジェクト](classes-and-objects.md) - クラス内のメソッド
- [標準ライブラリ](../reference/stdlib.md) - 組み込みユーティリティ
