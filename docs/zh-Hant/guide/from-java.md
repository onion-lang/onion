<!-- en: ab924c8e2d -->
# 給 Java 程式設計師的 Onion

Onion 編譯出的類別檔與 Java 相同，並可直接呼叫 Java 函式庫。本頁列出寫法不同的地方，以及會讓您意外的地方。

<!-- en: 8fb0c7f463 -->
## 同一個程式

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

沒有 `public static void main`，沒有分號，外面也不必包一層類別。把它存成 `totals.on`，用 `onion totals.on` 執行。

<!-- en: 642f8f234e -->
## 寫法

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
| 把 `String::trim` 當成函式 | `String::trim` |
| `"a" + x + "b"` | 相同，或寫成 `"a#{x}b"` |
| `import java.util.*;` | `import { java.util.* }` |
| `catch (IOException e)` | `catch e: IOException` |
| `try (var in = open()) { ... }` | `try (val in = open()) { ... }` |
| `class A extends B implements C` | `class A extends B conforms C` |

<!-- en: 8b3cfff351 -->
## 類別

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

- **存取權限以區段表示，不必寫在每個成員上。** `public:` 之後的一切都是公開的。第一個區段之前的成員是私有的。
- **類別名稱後面的參數**就是建構子。要再寫一個建構子，請用 `def this(...) { ... }`。
- **不必寫 getter。** `class Point(val x: Int)` 會讓 `x` 成為公開欄位。單純的資料請用 `record`。

<!-- en: 4ed66fb801 -->
## 會讓您意外的地方

| 在 Java | 在 Onion |
|---|---|
| `==` 比較參考 | `==` 比較值，遇到 `null` 也安全。`===` 比較參考 |
| 任何參考都可能是 `null` | 只有 `String?` 可以。編譯器會要求您先檢查 |
| 受檢例外必須宣告 | 任何例外都不必宣告或捕捉 |
| `[1, 2]` 不是運算式 | 它是可以修改的 `List[Int]`。`["a": 1]` 是 `Map` |
| `list.get(0)`, `map.get("a")` | `list[0]`, `map["a"]` |
| `list.stream().map(f).toList()` | `list.map(f)` |
| `if` 和 `switch` 決定要做什麼 | `if`、`match` 和 `try` 本身也是值 |
| lambda 需要介面，例如 `BiFunction` | `(Int, Int) -> Int` 也是一種型別 |
| `? extends T` | 沒有萬用字元。`List[Dog]` 不是 `List[Animal]` |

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

把 `name` 當成不可能為 null 來使用，會是編譯錯誤：

```onion
def lookup(id: Int): String? = if id == 1 { "ann" } else { null }
val name: String = lookup(2)
```

<!-- en: e08cb1f124 -->
## 使用 Java 函式庫

寫出函式庫的名稱，匯入類別，然後呼叫。不必寫任何包裝：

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

對於 Java 方法傳回的值，Onion 不知道它是否可能為 null。您可以像在 Java 中一樣直接使用它。如果您知道它可能是 null，請在型別後面加上 `?`。

<!-- en: cf5ff95241 -->
## 您的工具

| 您使用的 | 在這裡 |
|---|---|
| `javac`, `java` | `onionc`, `onion` |
| Maven 或 Gradle | `onion.toml`，搭配 `onion build`、`onion test`、`onion package` |
| `mvn dependency:tree`、鎖定版本的外掛 | `onion.lock`，由建置產生 |
| JUnit | `onion.test.FunSuite`。請見[測試](testing.md) |
| IDE | [語言伺服器](../tools/language-server.md) |
| 除錯器 | 任何 JVM 除錯器。請見[除錯](debugging.md) |

<!-- en: 7b1485e12e -->
## 下一步

- [Null 安全](null-safety.md)與[類別與物件](classes-and-objects.md)
- [Shape](shapes.md) - 把 JSON、日誌與設定讀成記錄
- [Java 互通](java-interop.md)
