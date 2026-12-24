<!-- en: ab924c8e2d -->
# 致 Java 程序员

Onion 编译出的类文件与 Java 相同，并且直接调用 Java 库。本页列出写法不同的地方，以及会让你意外的地方。

<!-- en: 8fb0c7f463 -->
## 同一个程序

```onion
record Order(customer: String, amount: Int)

def totals(orders: List[Order]): Map[String, Int] {
  val result: Map[String, Int] = [:]
  foreach o in orders {
    result[o.customer()] = result.getOrDefault(o.customer(), 0) + o.amount()
  }
  return result
}

val orders = [new Order("ann", 30), new Order("bob", 5), new Order("ann", 12)]
foreach (name, total) in totals(orders) { println("#{name}: #{total}") }
```
```text
ann: 42
bob: 5
```

没有 `public static void main`，没有分号，外面也没有类。把它保存为 `totals.on`，用 `onion totals.on` 启动。

<!-- en: 642f8f234e -->
## 写法

| Java | Onion |
|---|---|
| `final int n = 1;` / `int n = 1;` | `val n = 1` / `var n = 1` |
| `int`, `long`, `boolean` | `Int`, `Long`, `Boolean` |
| `List<String>` | `List[String]` |
| `String[] a = new String[3]` | `val a: String[] = new String[3]` |
| `int add(int a, int b) { return a + b; }` | `def add(a: Int, b: Int): Int = a + b` |
| `if (x > 0) { ... }` | `if x > 0 { ... }` |
| `for (var x : xs) { ... }` | `foreach x in xs { ... }` |
| `switch (v) { case 1 -> ...; default -> ... }` | `v match { case 1 => ... case _ => ... }` |
| `cond ? a : b` | `if cond { a } else { b }` |
| `(Dog) animal` | `animal as Dog` |
| `animal instanceof Dog` | `animal is Dog` |
| `Math.max(1, 2)`, `System.out` | `Math::max(1, 2)`, `System::out` |
| `String.class` | `String::class` |
| 把 `String::trim` 当作函数 | `String::trim` |
| `"a" + x + "b"` | 相同，或 `"a#{x}b"` |
| `import java.util.*;` | `import { java.util.* }` |
| `catch (IOException e)` | `catch e: IOException` |
| `try (var in = open()) { ... }` | `try (val in = open()) { ... }` |
| `class A extends B implements C` | `class A extends B conforms C` |

<!-- en: 8b3cfff351 -->
## 类

```onion
interface Greeter {
  def greet(name: String): String
}

class Polite(title: String) conforms Greeter {
  val prefix: String = "Dear " + title
  var count: Int = 0
public:
  def greet(name: String): String {
    count += 1
    return "#{prefix} #{name} (#{count})"
  }
  static def formal(): Polite = new Polite("Dr.")
}

val g = Polite::formal()
println(g.greet("Ito"))
println(g.greet("Sato"))
```
```text
Dear Dr. Ito (1)
Dear Dr. Sato (2)
```

- **访问权限按区段划分，不必写在每个成员上。** `public:` 之后的内容都是公开的。第一个区段之前的成员是私有的。
- **类名后面的参数**就是构造函数。要再写一个构造函数，用 `def this(...) { ... }`。
- **不用写 getter。** `class Point(val x: Int)` 让 `x` 成为公开字段。单纯的数据请用 `record`。

<!-- en: 4ed66fb801 -->
## 会让你意外的地方

| 在 Java 中 | 在 Onion 中 |
|---|---|
| `==` 比较引用 | `==` 比较值，遇到 `null` 也安全。`===` 比较引用 |
| 任何引用都可能是 `null` | 只有 `String?` 可以。编译器会要求你先检查 |
| 受检异常必须声明 | 任何异常都不必声明或捕获 |
| `[1, 2]` 不是表达式 | 它是可以修改的 `List[Int]`。`["a": 1]` 是 `Map` |
| `list.get(0)`, `map.get("a")` | `list[0]`, `map["a"]` |
| `list.stream().map(f).toList()` | `list.map(f)` |
| `if` 和 `switch` 决定做什么 | `if`、`match` 和 `try` 也是值 |
| lambda 需要一个接口，例如 `BiFunction` | `(Int, Int) -> Int` 本身也是类型 |
| `? extends T` | 没有通配符。`List[Dog]` 不是 `List[Animal]` |

```onion
def lookup(id: Int): String? = if id == 1 { "ann" } else { null }

val name = lookup(2)
println(name ?: "nobody")            // a default
println(name?.length() ?: 0)         // a call only when it is there

val found = lookup(1)
if found != null { println(found.toUpperCase()) }   // found is a String in here

val words = ["pear", "fig", "apple"]
println(words.filter { w -> w.length > 3 }.map(String::toUpperCase).sorted())
```
```text
nobody
0
ANN
[APPLE, PEAR]
```

把 `name` 当作不会为 null 的值来用，是编译期错误：

```onion
def lookup(id: Int): String? = if id == 1 { "ann" } else { null }
val name: String = lookup(2)
```

<!-- en: e08cb1f124 -->
## 使用 Java 库

写明库、导入类，然后调用。不需要编写包装层：

```onion
import {
  java.time.LocalDate
  java.util.concurrent.Executors
}

println(LocalDate::of(2026, 1, 31).plusMonths(1L))

val pool = Executors::newFixedThreadPool(2)
val answer = pool.submit(() -> 6 * 7)     // a lambda is a Callable where Java wants one
println(answer.get())
pool.shutdown()
```
```text
2026-02-28
42
```

Java 方法返回的值是否可能为 null，Onion 并不知道。你可以像在 Java 中那样立即使用它。如果你知道它可能为 null，就在类型后面加上 `?`。

<!-- en: cf5ff95241 -->
## 你的工具

| 你在用 | 在这里 |
|---|---|
| `javac`, `java` | `onionc`, `onion` |
| Maven 或 Gradle | `onion.toml`，配合 `onion build`、`onion test`、`onion package` |
| `mvn dependency:tree`、锁定插件 | `onion.lock`，由构建写出 |
| JUnit | `onion.test.FunSuite`。参见[测试](testing.md) |
| IDE | [语言服务器](../tools/language-server.md) |
| 调试器 | 任何 JVM 调试器。参见[调试](debugging.md) |

<!-- en: 7b1485e12e -->
## 下一步

- [空安全](null-safety.md)和[类与对象](classes-and-objects.md)
- [Shape](shapes.md) - 把 JSON、日志和配置读入记录
- [与 Java 互操作](java-interop.md)
