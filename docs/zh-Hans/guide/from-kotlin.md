<!-- en: d8db6f0429 -->
# 致 Kotlin 程序员

空安全、`val` 和 `var`、尾随 lambda、扩展和密封类型都和你熟悉的一样。本页列出写法不同的地方，以及缺少的东西。

<!-- en: 0cfbef362d -->
## 同一个程序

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
## 写法

| Kotlin | Onion |
|---|---|
| `fun add(a: Int, b: Int) = a + b` | `def add(a: Int, b: Int): Int = a + b` |
| `fun f() { ... }` | `def f(): void { ... }` |
| `List<String>`, `Box<Int>(1)` | `List[String]`, `new Box[Int](1)` |
| `Point(1, 2)` | `new Point(1, 2)` |
| `data class Point(val x: Int, val y: Int)` | `record Point(x: Int, y: Int)` |
| 数据类上的 `p.x` | `p.x()` |
| `p.copy(y = 9)` | 相同 |
| `when (v) { 1 -> a; else -> b }` | `v match { case 1 => a case _ => b }` |
| `when (v) { in 1..9 -> a }` | `v match { case 1..9 => a }` |
| `when (e) { is Joined -> ... }` | `e match { case j: Joined => ... }` |
| `x as Dog`, `x is Dog` | 相同。不是该类型时，`x as Dog` 会抛出异常 |
| `"$name ${a + b}"` | `"#{name} #{a + b}"` |
| `for (x in xs)`, `for ((k, v) in map)` | `foreach x in xs`, `foreach (k, v) in map` |
| `0..9`, `0 until 10` | `0..9`, `0..<10` |
| `listOf(1, 2)`, `mapOf("a" to 1)` | `[1, 2]`、`["a": 1]`。两者都可以修改 |
| `xs.map { it * 2 }` | `xs.map { x -> x * 2 }` |
| `xs.asSequence().map { f(it) }`, `generateSequence(1) { it * 2 }` | `xs.lazy.map { x -> f(x) }`, `Lazy::iterate(1) { n -> n * 2 }` |
| `pairs.map { (a, b) -> a + b }` | 相同。对映射则不加括号，写作 `m.map { k, v -> ... }` |
| `val (a, b) = pair` | 相同，适用于记录、列表和映射条目 |
| `a?.b()`, `a ?: b`, `a!!` | 相同 |
| `class A : B(), C` | `class A extends B conforms C` |
| `companion object { fun of() ... }` | 类中的 `static def of() ...` |
| `object Registry { ... }` | 带 `static` 成员的类，或顶层函数 |
| 把 `throw`、`try` 和 `if` 当作值 | 相同 |
| `x.let { f(it) }` | `x \|> f` |
| `import a.b.C as D` | `import { a.b.C as D }` |

<!-- en: bc9097011f -->
## 扩展

同一类型的扩展写在一个块里：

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
## 类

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

- **在 `public:` 之前，成员都是私有的。** 在 Kotlin 中，不另外说明就是公开的。
- **类是开放的。** 要封闭一个类，写 `final class`。
- **没有带自定义 `get()` 的属性。** 请写一个方法；没有参数的调用可以省略括号。

<!-- en: 7630778d42 -->
## 缺少的东西

| Kotlin | 替代方式 |
|---|---|
| 把函数名当作值，`::describe` | `describe`。类的方法：`String::trim` |
| 协程、`suspend` | `Future`、`Concurrent::pool` 或 Java 执行器 |
| `it` | 给参数起名 |
| `out T`, `in T` | 泛型是不变的：`List[Dog]` 不是 `List[Animal]` |
| `by lazy`、委托 | 首次使用时再赋值的字段 |
| `inline`, `reified` | 传入 `Class[T]`，如 `db.queryAs(User::class, ...)` |
| 多平台 | 仅限 JVM |

<!-- en: 2ccec64056 -->
## Kotlin 没有的东西

- **Shape** 把 JSON、日志和配置读入记录，并保留每一条不符合的原因。参见 [Shape](shapes.md)。
- **带类型的 `main`** 让脚本自动获得命令行选项和 `--help`：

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

- **一个命令包办一切：** `onion test`、`onion add`、`onion package`。没有 Gradle 文件。

<!-- en: ea0f8e4519 -->
## 下一步

- [空安全](null-safety.md) - 规则与 Kotlin 不同的地方
- [测试](testing.md)和[调试](debugging.md)
- [与 Java 互操作](java-interop.md)
