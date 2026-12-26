<!-- en: d8db6f0429 -->
# 給 Kotlin 程式設計師的 Onion

Null 安全、`val` 與 `var`、尾隨 lambda、擴充和密封型別，都和您熟悉的一樣。本頁列出寫法不同的地方，以及沒有的功能。

<!-- en: 0cfbef362d -->
## 同一個程式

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
```text
ann joined
bob left: no reason
```

<!-- en: 7d46ae9b62 -->
## 寫法

| Kotlin | Onion |
|---|---|
| `fun add(a: Int, b: Int) = a + b` | `def add(a: Int, b: Int): Int = a + b` |
| `fun f() { ... }` | `def f(): void { ... }` |
| `List<String>`, `Box<Int>(1)` | `List[String]`, `new Box[Int](1)` |
| `Point(1, 2)` | `new Point(1, 2)` |
| `data class Point(val x: Int, val y: Int)` | `record Point(x: Int, y: Int)` |
| 資料類別的 `p.x` | `p.x()` |
| `p.copy(y = 9)` | 相同 |
| `when (v) { 1 -> a; else -> b }` | `v match { case 1 => a case _ => b }` |
| `when (v) { in 1..9 -> a }` | `v match { case 1..9 => a }` |
| `when (e) { is Joined -> ... }` | `e match { case j: Joined => ... }` |
| `x as Dog`, `x is Dog` | 相同。型別不符時，`x as Dog` 會擲出例外 |
| `"$name ${a + b}"` | `"#{name} #{a + b}"` |
| `for (x in xs)`, `for ((k, v) in map)` | `foreach x in xs`, `foreach (k, v) in map` |
| `0..9`, `0 until 10` | `0..9`, `0..<10` |
| `listOf(1, 2)`, `mapOf("a" to 1)` | `[1, 2]`、`["a": 1]`。兩者都可以修改 |
| `xs.map { it * 2 }` | `xs.map { x -> x * 2 }` |
| `xs.asSequence().map { f(it) }`, `generateSequence(1) { it * 2 }` | `xs.lazy.map { x -> f(x) }`, `Lazy::iterate(1) { n -> n * 2 }` |
| `pairs.map { (a, b) -> a + b }` | 相同。對 map 則寫 `m.map { k, v -> ... }`，不加括號 |
| `val (a, b) = pair` | 相同，可用於記錄、list 與 map 的項目 |
| `a?.b()`, `a ?: b`, `a!!` | 相同 |
| `class A : B(), C` | `class A extends B conforms C` |
| `companion object { fun of() ... }` | 在類別中寫 `static def of() ...` |
| `object Registry { ... }` | 帶有 `static` 成員的類別，或頂層函式 |
| 把 `throw`、`try` 和 `if` 當成值 | 相同 |
| `x.let { f(it) }` | `x \|> f` |
| `import a.b.C as D` | `import { a.b.C as D }` |

<!-- en: bc9097011f -->
## 擴充

同一型別的擴充放在同一個區塊中：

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
```text
HELLO!
b
```

<!-- en: faea57f7dd -->
## 類別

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
```text
ann: 30
```

- **在 `public:` 之前，成員都是私有的。** 在 Kotlin 中，除非另外指定，成員都是公開的。
- **類別是開放的。** 要禁止繼承，請寫 `final class`。
- **沒有**帶自訂 `get()` 的**屬性**。請寫成方法；沒有引數的呼叫可以省略括號。

<!-- en: 7630778d42 -->
## 沒有的功能

| Kotlin | 替代方式 |
|---|---|
| 把函式名稱當成值，`::describe` | `describe`。類別的方法則寫 `String::trim` |
| 協程、`suspend` | `Future`、`Concurrent::pool`，或 Java 的 executor |
| `it` | 為參數取名 |
| `out T`, `in T` | 泛型是不變的：`List[Dog]` 不是 `List[Animal]` |
| `by lazy`、委派 | 在第一次使用時才填入的欄位 |
| `inline`, `reified` | 傳入 `Class[T]`，例如 `db.queryAs(User::class, ...)` |
| Multiplatform | 只支援 JVM |

<!-- en: 2ccec64056 -->
## Kotlin 沒有的功能

- **Shape** 把 JSON、日誌與設定讀成記錄，並保留每一個不符之處的原因。請見 [Shape](shapes.md)。
- **帶有型別的 `main`** 會為腳本提供旗標與 `--help`：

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

- **一個命令包辦一切：** `onion test`、`onion add`、`onion package`。沒有 Gradle 檔案。

<!-- en: ea0f8e4519 -->
## 下一步

- [Null 安全](null-safety.md) - 與 Kotlin 規則不同的地方
- [測試](testing.md)與[除錯](debugging.md)
- [Java 互通](java-interop.md)
