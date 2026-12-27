# Kotlin 経験者のための Onion

Null安全、`val` と `var`、末尾ラムダ、拡張、sealed は、知っているとおりに働きます。この頁では、書き方が
違うところと、Onion に無いものを挙げます。

## 同じプログラムを書くと

<!-- onion-example: run -->
```onion
sealed interface Event {}
record Joined(name: String) conforms Event
record Left(name: String, reason: String?) conforms Event

def describe(e: Event): String = e match {
  case Joined(name) => "#{name} joined"
  case l: Left => "#{l.name()} left: #{l.reason() ?: "no reason"}"
}

val events: List[Event] = [new Joined("ann"), new Left("bob", null)]
foreach e in events { println(describe(e)) }
```
<!-- onion-output: stdout -->
```text
ann joined
bob left: no reason
```

## 書き方の対応

| Kotlin | Onion |
|---|---|
| `fun add(a: Int, b: Int) = a + b` | `def add(a: Int, b: Int): Int = a + b` |
| `fun f() { ... }` | `def f(): void { ... }` |
| `List<String>`, `Box<Int>(1)` | `List[String]`, `new Box[Int](1)` |
| `Point(1, 2)` | `new Point(1, 2)` |
| `data class Point(val x: Int, val y: Int)` | `record Point(x: Int, y: Int)` |
| data class の `p.x` | `p.x()` |
| `p.copy(y = 9)` | 同じ |
| `when (v) { 1 -> a; else -> b }` | `v match { case 1 => a case _ => b }` |
| `when (v) { in 1..9 -> a }` | `v match { case 1..9 => a }` |
| `when (e) { is Joined -> ... }` | `e match { case j: Joined => ... }` |
| `x as Dog`, `x is Dog` | 同じ。`x as Dog` は、違う型なら例外を投げます |
| `"$name ${a + b}"` | `"#{name} #{a + b}"` |
| `for (x in xs)`, `for ((k, v) in map)` | `foreach x in xs`, `foreach (k, v) in map` |
| `0..9`, `0 until 10` | `0..9`, `0..<10` |
| `listOf(1, 2)`, `mapOf("a" to 1)` | `[1, 2]`、`["a": 1]`。どちらも変更できます |
| `xs.map { it * 2 }` | `xs.map { x -> x * 2 }` |
| `xs.asSequence().map { f(it) }`, `generateSequence(1) { it * 2 }` | `xs.lazy.map { x -> f(x) }`, `Lazy::iterate(1) { n -> n * 2 }` |
| `pairs.map { (a, b) -> a + b }` | 同じ。マップでは括弧なしで `m.map { k, v -> ... }` と書きます |
| `val (a, b) = pair` | 同じ。レコード、リスト、マップの要素に使えます |
| `a?.b()`、`a ?: b`、`a!!` | 同じ |
| `class A : B(), C` | `class A extends B conforms C` |
| `companion object { fun of() ... }` | クラスの中の `static def of() ...` |
| `object Registry { ... }` | `static` メンバを持つクラスか、トップレベルの関数 |
| 値としての `throw`、`try`、`if` | 同じ |
| `x.let { f(it) }` | `x \|> f` |
| `x.let { it.a + it.b }` | `x \|> { v -> v.a + v.b }` |
| `x?.let { f(it) }` | `x?.let(f)` または `x?.let { v -> f(v) }` |
| `import a.b.C as D` | `import { a.b.C as D }` |

## 拡張

一つの型への拡張は、一つのブロックにまとめます。

<!-- onion-example: run -->
```onion
extension String {
  def shout(): String = this.toUpperCase() + "!"
}

extension[T] List[T] {
  def second(): T = this[1]
}

println("hello".shout())
println(["a", "b", "c"].second())
```
<!-- onion-output: stdout -->
```text
HELLO!
b
```

## クラス

<!-- onion-example: run -->
```onion
class Account(val owner: String) {
  var balance: Int = 0
public:
  def deposit(amount: Int): void {
    if amount <= 0 { throw new IllegalArgumentException("amount must be positive") }
    balance += amount
  }
  def total(): Int = balance
}

val a = new Account("ann")
a.deposit(30)
println("#{a.owner}: #{a.total()}")
```
<!-- onion-output: stdout -->
```text
ann: 30
```

- **`public:` より前のメンバは非公開です。** Kotlin では、何も書かなければ公開です。
- **クラスは継承できます。** 禁じるには `final class` と書きます。
- **独自の `get()` を持つプロパティはありません。** メソッドを書いてください。引数の無い呼び出しでは
  括弧を省けます。

## Onion に無いもの

| Kotlin | 代わりに |
|---|---|
| 関数名を値にする `::describe` | `describe`。クラスのメソッドは `String::trim`、オブジェクトのメソッドは `log::add` や `this::add` |
| コルーチン、`suspend` | `Future`、`Concurrent::pool`、または Java の executor |
| `it` | 引数に名前を付けます |
| `out T`、`in T` | ジェネリクスは不変です。`List[Dog]` は `List[Animal]` ではありません。`Option`、`Result`、`Outcome`、`Future`、`Pair`、関数は例外で、`Option[Dog]` は `Option[Animal]` です |
| `by lazy`、委譲 | 最初に使うときに値を入れるフィールド |
| `inline`、`reified` | `db.queryAs(User::class, ...)` のように `Class[T]` を渡します |
| マルチプラットフォーム | JVM のみ |

## Kotlin に無いもの

- **Shape** は、JSON、ログ、設定をレコードに読み込みます。合わなかった理由もすべて残します。
  [Shape](shapes.md)を参照してください。
- **型の付いた `main`** から、スクリプトのフラグと `--help` ができます。

<!-- onion-example: compile -->
```onion
def main(name: String, times: Int = 1, loud: Boolean = false): void {
  val text = if loud { "HELLO " + name } else { "hello " + name }
  foreach i in 1..times { println(text) }
}
```

```console
$ onion hello.on ann --times 2
hello ann
hello ann
```

- **コマンドは一つです。** `onion test`、`onion add`、`onion package` を使います。Gradle のファイルは
  ありません。

## 次のステップ

- [Null安全](null-safety.md) - Kotlin と規則が違うところ
- [テスト](testing.md)と[デバッグ](debugging.md)
- [Javaとの相互運用](java-interop.md)
