<!-- en: a8d8d8ed39 -->
# 空安全

Onion 提供了受 Kotlin 启发的空安全功能，帮助你在编译时避免 `NullPointerException`。

<!-- en: 13e59bea01 -->
## 可空类型

默认情况下，Onion 的类型不能包含 `null`。要允许 `null`，请使用 `?` 后缀：

```onion
// Non-nullable: not meant to hold null
val name: String = "Alice"
// val name: String = null  // W0012 warning — see "Null Literal Checking" below

// Nullable: can be null
val maybeName: String? = null  // OK
val anotherName: String? = "Bob"  // Also OK
```

把 `null` 字面量赋给非空类型是**警告**，而不是错误，这样在 `null` 属于普通 JVM 代码的地方（例如 `val anything: Object = null`）仍然可以使用它。[null 字面量检查](#null-literal-checking-w0012)一节说明了这样取舍的原因，以及如何在你自己的构建中把它变成错误。

<!-- en: c8678c83ac -->
### 类型兼容性

- 允许从 `T` 到 `T?`（拓宽）
- **不**允许从 `T?` 到 `T`（需要明确处理）

```onion
val s: String = "hello"
val nullable: String? = s  // OK: String → String?

val maybeS: String? = "world"
// val nonNull: String = maybeS  // Compile error: String? → String
```

<!-- en: 9b752e24eb -->
## 安全调用运算符（`?.`）

安全调用运算符可以安全地访问可空值的方法或属性。如果目标是 `null`，整个表达式返回 `null`，而不会抛出异常。

<!-- en: 71bac31eb8 -->
### 基本用法

```onion
val s: String? = null
val upper: Object? = s?.toUpperCase()  // Returns null, no exception!

val s2: String? = "hello"
val upper2: Object? = s2?.toUpperCase()  // Returns "HELLO"
```

<!-- en: 80bcb9f4c4 -->
### 带实参的方法调用

```onion
val s: String? = "hello world"
val sub: Object? = s?.substring(0, 5)  // Returns "hello"

val nullS: String? = null
val nullSub: Object? = nullS?.substring(0, 5)  // Returns null
```

<!-- en: 6b8bf7b61a -->
### 对非空类型使用安全调用

`?.` 也可以用在非空类型上（不过它们不会是 `null`，所以用处不大）：

```onion
val s: String = "hello"
val upper: Object? = s?.toUpperCase()  // Works, returns "HELLO"
```

<!-- en: 1923018995 -->
## 与 Elvis 运算符（`?:`）结合

安全调用运算符与 Elvis 运算符配合，可以方便地提供默认值：

```onion
val name: String? = null

// If name is null, use "unknown"
val displayName: String = name ?: "unknown"

// Chain safe call with Elvis
val s: String? = null
val upper: String = s?.toUpperCase() ?: "DEFAULT"  // Returns "DEFAULT"

val s2: String? = "hello"
val upper2: String = s2?.toUpperCase() ?: "DEFAULT"  // Returns "HELLO"
```

<!-- en: e455a1c483 -->
### 对可空基本类型使用 Elvis

Elvis 运算符也适用于可空的*基本*类型。结果是拆箱后的基本类型值，所以可以直接赋给非空的 `Int`、`Long`、`Double` 等：

```onion
val n: Int? = null
val v: Int = n ?: -1        // -1

val m: Int? = 42
val w: Int = m ?: -1        // 42
```

它与返回基本类型的方法的安全调用自然配合：调用得到装箱的 `Integer?`，当接收者为 `null` 时由 `?:` 提供基本类型的后备值：

```onion
val s: String? = null
val len: Int = s?.length() ?: -1    // -1 (s is null)

val s2: String? = "hello"
val len2: Int = s2?.length() ?: -1  // 5
```

<!-- en: a7cf810943 -->
### 其他类型的后备值

值和它的后备值取两者共有的类型：

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

val circles: Map[String, Circle] = [:]
val shape: Shape = circles["a"] ?: new Square(2)

val found: Option[Circle] = Option::none()
val other: Shape = found.getOrElse(new Square(2))
```

- 对 `Option`、`Result`、`Outcome` 或 `Future` 使用 `orElse`、`orElseGet`、`recover` 和 `recoverWith` 时也是如此。
- 空字面量采用值的类型：对 `Map[String, List[Int]]` 来说，`m[key] ?: []` 是 `List[Int]`。
- 两个类型只共有 `Object` 时是错误：`?:` 为 E0001，方法为 E0005。

<!-- en: 68d181a7ae -->
### 右侧为控制表达式的 Elvis

`?:` 的右侧可以是任何表达式，包括 `throw` 和 `return` 这样的控制流表达式。因此缺少值时，用 `?:` 就能简洁地立即失败或提前退出：

```onion
def firstName(s: String?): String {
  // If s is null, throw instead of producing a value
  val name: String = s ?: throw new RuntimeException("nil")
  return name
}

def lenOrDefault(s: String?, default: Int): Int {
  // If s is null, return early from the method
  val v: String = s ?: return default
  return v.length()
}
```

在循环中，`continue` 跳过缺失的值，`break` 结束循环：

```onion
def total(prices: List[Int?]): Int {
  var sum = 0
  foreach p in prices {
    val price = p ?: continue
    sum += price
  }
  return sum
}
```

<!-- en: 52352b7af3 -->
## 用 `if` 检查 null

可以用普通的 `if` 语句检查 `null`：

```onion
val name: String? = getUserName()

if name != null {
  // Inside this block, we know name is not null
  println("Hello, " + name)
} else {
  println("Hello, guest")
}
```

<!-- en: b2942c4ee0 -->
### 取反的条件

`!(cond)` 会交换发生收窄的分支，适合提前退出的写法：

```onion
def f(s: String?): String {
  if !(s != null) {
    return "nil"
  } else {
    return "n" + s.length()   // s narrowed to String here
  }
}

if !(o is String) { return "not a string" }
```

<!-- en: 6b01bf0b7b -->
### 可空字段的智能转换

null 检查不仅能收窄局部变量，也能收窄不可变（`val`）的可空字段。在 `if field != null { ... }` 块中，类型为 `T?` 的 `val` 字段被当作 `T`，可以直接调用它的方法：

```onion
class Person {
  val name: String?
public:
  def this(name: String?) { this.name = name }
  def nameLength(): Int {
    if name != null {
      return name.length()   // name narrowed to String here
    } else {
      return -1
    }
  }
}

println(new Person("Alice").nameLength())  // 5
println(new Person(null).nameLength())     // -1
```

可变（`var`）字段**不会**被收窄，因为它的值可能在检查和使用之间改变（这样做会得到 E0041）。请先把它存入局部 `val`，局部变量总能被收窄：

```onion
class Counter {
  var label: String?
public:
  def this(label: String?) { this.label = label }
  def show(): Int {
    val l = label            // snapshot into a local val
    if l != null {
      return l.length()      // l narrowed to String
    } else {
      return -1
    }
  }
}

println(new Counter("hi").show())   // 2
println(new Counter(null).show())   // -1
```

可变（`var`）的**局部变量**也会被收窄，只要在检查和使用之间没有重新赋值。所以只赋值一次、或只在别处重新赋值的 `var`，在需要的地方仍会被收窄：

```onion
def firstNonEmpty(lines: List[String]): String {
  var found: String? = null
  foreach line: String in lines {
    if found == null && line.length() > 0 {
      found = line
    }
  }
  if found != null {
    return found            // found (a var) narrowed to String here
  }
  return "(none)"
}
```

在检查过的分支内，收窄一直持续到变量被重新赋值。可能给它重新赋值的语句（嵌套的 `if`、循环）会结束后续代码的收窄：

```onion
var shortest: String? = null
foreach s: String in words {
  if shortest == null {
    shortest = s
  } else {
    if shortest.length() > s.length() { shortest = s }   // narrowed in the condition
    // shortest is String? again here: the `if` above may have reassigned it
  }
}
```

这也适用于循环读取的惯用写法 `while (line = next()) != null { ... }`，其中 `line` 在循环体开头被收窄。在使用*之后*重新赋值不会取消收窄，但被闭包捕获的 `var` 在闭包内仍是可空的，因为闭包可能在变量改变之后才运行。

<!-- en: 8944988a39 -->
### 检查另一个值里面的值

对于记录的组件和 `val` 字段，只要途经的值都不会改变，检查同样有效：

```onion
record Address(city: String?)
record User(name: String, address: Address?)

def label(u: User): String {
  if u.address()?.city() != null {
    return u.address().city().toUpperCase()   // neither is null here
  }
  return "unknown"
}

println(label(new User("Ann", new Address("Oslo"))))   // OSLO
println(label(new User("Bob", null)))                  // unknown
```

- `x?.a() != null` 说明 `x` 也不是 null。
- `is` 也是如此：在 `if e.left() is Num` 之后，`e.left()` 就是 `Num`。
- 路径从不会被重新赋值的局部变量、`this` 或顶层的 `val` 开始。
- 途中如果有 `var` 或你自己写的方法，路径就到此为止，因为第二次读取的结果可能不同。请把值存入 `val`，再检查它。

<!-- en: 4078164b5b -->
### null 检查在哪里收窄

只要控制流能保证被检查的值不是 null，就会收窄，不限于 `if` 的 `then` 分支。下面这些都会收窄 `x`：

```onion
if x != null && x.length() > 0 { ... }   // right operand of && (x is non-null there)
val ok = x == null || x.length() == 0    // right operand of || (x is non-null when the left is false)
while x != null { x.length() }           // while body (runs only when x != null)
for var i: Int = 0; x != null; i = i + 1 { x.length() }   // for body, same reason
v match { case s if s != null => s.length() ... }        // a case body, guarded by its `if`
```

`while`/`for` 的收窄会考虑执行流程，所以常见的指针前移循环可以正常工作：前移*之前*的使用是收窄的，重新赋值则从那里起取消收窄：

```onion
var cur: Node? = head
while cur != null {
  visit(cur.value)   // cur narrowed to Node here
  cur = cur.next     // advance; narrowing cleared past this point
}
```

用 `if x == null || cond { return }` 作保护，会在继续执行的路径上收窄 `x`，因此提前返回之后 `x` 就是非空的。

<!-- en: 80f3035ead -->
## 安全调用的返回类型

安全调用表达式的返回类型总是可空的（`T?`），因为目标为 `null` 时它会返回 `null`：

```onion
val s: String? = "hello"

// toUpperCase() returns String, but s?.toUpperCase() returns String?
val upper: Object? = s?.toUpperCase()
```

返回基本类型时会装箱（例如 `Int` 变成 `Integer?`）：

```onion
val s: String? = "hello"
val len: Object? = s?.length()  // Returns boxed Integer (5), not primitive int
```

<!-- en: b60765a699 -->
## 完整示例

```onion
class Main {
public:
  static def main(args: String[]): void {
    // Nullable type declaration
    val maybeString: String? = null
    println("maybeString is null: " + (maybeString == null))

    val definiteString: String? = "hello"
    println("definiteString is null: " + (definiteString == null))

    // Safe call returns nullable result
    val upper: Object? = definiteString?.toUpperCase()
    if upper != null {
      println("Upper: " + upper)
    }

    // Safe call on null returns null
    val nullResult: Object? = maybeString?.toUpperCase()
    if nullResult == null {
      println("nullResult is null as expected")
    }

    // Safe call with arguments
    val sub: Object? = definiteString?.substring(0, 3)
    if sub != null {
      println("Substring: " + sub)
    }
  }
}
```

输出：
```
maybeString is null: true
definiteString is null: false
Upper: HELLO
nullResult is null as expected
Substring: hel
```

<!-- en: 91bed560e6 -->
## 最佳实践

1. **优先使用非空类型** - 只有当 `null` 是有意义的值时才使用 `T?`
2. **链式调用使用 `?.`** - 用安全调用链代替嵌套的 null 检查
3. **用 `?:` 提供默认值** - 用 Elvis 运算符给出合理的默认值
4. **尽早检查** - 在函数的入口处验证可空的输入

<!-- en: 8795fd3e66 -->
## 与其他语言的比较

| 功能 | Onion | Kotlin | Java |
|---------|-------|--------|------|
| 可空类型 | `T?` | `T?` | `@Nullable T` |
| 安全调用 | `?.` | `?.` | N/A |
| 安全索引 | `?[i]` | N/A | N/A |
| Elvis 运算符 | `?:` | `?:` | N/A |
| 非空断言 | `!!` | `!!` | N/A |

<!-- en: c277914bf8 -->
## null 字面量检查（W0012）

把 `null` 字面量赋给非空类型会产生警告：

```onion
val s: String = null     // W0012: declare as String? or avoid null
val ok: String? = null   // fine
```

这个警告涵盖声明、赋值、实参和返回值。用 `--warn error` 可以把它升级为错误，用 `--Wno null-to-non-nullable` 可以关闭它。

Java API 不受检查，因为编译器不知道它们是否可空：

- Java 方法返回的值。
- 传给 Java 方法的 `null` 实参：`String::format("%s", null)` 和 `Http::encodeUrl(null)` 不会警告。
- 例外是参数类型正是接收者自己的类型实参的情况：对 `List[String]` 调用 `xs.add(null)` 会警告，因为那里的 `String` 是你选择的。如果该类型实参是基本类型，就是错误（E0000）而不是警告：例如对 `List[Int]` 调用 `xs.add(null)`，或对 `(Int) -> T` 调用 `f(null)`。`Int` 永远不会是 null；要存放 `null`，请把类型实参写成 `Int?`（`List[Int?]`）。

用 Onion 编写的方法会警告，即使它是单独编译的（项目的 `tests/` 调用 `src/`，或 Onion 库的 jar）。

<!-- en: db52893ae6 -->
### 为什么是警告而不是错误

这里写的值静态地就知道是 `null`，之后解引用必然抛出 `NullPointerException`，看起来报错会更好。但它是警告，因为在同一检查涵盖的几个地方，`null` 也是*合理的*值：

- `val anything: Object = null`，这是普通的 JVM 代码。
- 类型是裸类型变量 `T` 的字段或局部变量，没有实例时 `null` 是唯一可用的值（见 issue #283）。

我们试过把它变成错误，后来放弃了：它让 12 个测试套件中的 23 个测试失败，几乎全都是上面这样的合理用法，而不是潜在的 NPE。如果你自己的代码没有这类情况，`--warn error` 可以让你的构建采用严格行为，而不会影响与 Java 的互操作。

如果只想在最重要的地方严格，就不要在非空的*声明*中写 `null`（`val s: String = null`），日后意外的 NPE 正是来自这种写法；只在文档说明接受 `null` 的 API 的实参中使用它。

<!-- en: 9114c028bc -->
## 可空类型上的 `==` 是对 null 安全的值相等

即使操作数的静态类型可空，`==` 也是**值相等**（等同于 `java.util.Objects.equals`）。两者都是 null 则相等，只有一个是 null 则不等，否则用 `equals` 比较。**不需要先检查 null：**

```onion
def compute(): String? = null

class Test {
public:
  static def main(args: String[]): void {
    val a: String? = compute()
    if a == "expected" { println("match") } else { println("no match") }
  }
}
```

输出：
```
no match
```

类型中没有写 `?` 时也是如此。`Map` 对不存在的键会给出 `null`，Java 方法也可能如此：

```onion
val ages: Map[String, Int] = ["ann": 30]
println(ages["bob"] == 30)        // false
println(ages["bob"] != 30)        // true
```

需要比较引用而不是值时，请使用 `===`。

<!-- en: 8ead6d8f65 -->
## 安全索引（`?[]`）与非空断言（`!!`）

`xs?[i]` 对可空的接收者取索引：`xs` 为 null 时得到 null，否则得到元素（拓宽为可空）。它适用于数组、`List` 和映射，也可以与 `?.` 串联：

```onion
val xs: List[String]? = loadOrNull()
val first = xs?[0]
val rest = xs?[1..]       // a slice works the same way
val len = names?[0]?.length()
```

`expr!!` 断言值不是 null：静态类型去掉一层可空性；如果值实际上是 null，就在断言处抛出 `NullPointerException`。请优先使用 `?.`、`?:` 或 null 检查；只有当你比类型系统更清楚时才用 `!!`：

```onion
val s: String? = definitelyThere()
println(s!!.length())
```

<!-- en: 79d0d76a16 -->
## 支持可空性的泛型

类型参数与可空性的关系和 Kotlin 相同。

<!-- en: 0c5f5f41e0 -->
### 裸 `[T]` 包括可空类型

没有写上界的类型参数既接受 `String`，也接受 `String?` 作为类型实参：

```onion
class Box[T] {
  val item: T
public:
  def this(item: T) { this.item = item }
  def get(): T { return this.item }
}

val maybe: String? = null
val box = new Box[String?](maybe)   // OK: T := String?
val out: String? = box.get()
```

因为 `T` 可能被实例化为可空类型，所以在泛型的主体内不能直接解引用类型为 `T` 的值（E0057）：

```onion
def show(): String {
  return this.item.toString()       // E0057: item may be null
}
```

请使用安全调用、Elvis 运算符或 null 检查，也就是对 `T?` 有效的那些工具：

```onion
def safe(): String? { return this.item?.toString() }
def fallback(): String { return (this.item ?: "fb").toString() }
def checked(): String {
  val it = this.item
  if it != null { return it.toString() } else { return "<null>" }
}
```

<!-- en: a44d492030 -->
### `[T extends B]` 使 T 保持非空

声明上界会把参数限制为非空类型：可空的类型实参会被拒绝，主体内可以自由地解引用 `T` 的值：

```onion
class Sorted[T extends Comparable] {
  val item: T
public:
  def this(item: T) { this.item = item }
  def show(): String { return this.item.toString() }  // OK
}

new Sorted[String]("ok")      // OK
new Sorted[String?](maybe)    // E0000: String? does not satisfy the bound
```

`[T extends Object]` 也是如此：与裸 `[T]` 不同，它拒绝可空的实参。

<!-- en: 7c8dbbb534 -->
### `[T extends B?]` 在有上界时重新允许可空

```onion
class Cache[T extends Comparable?] { ... }   // accepts String and String?
```

<!-- en: 9a1ed86a39 -->
### 推断

当实参需要时，类型实参推断会绑定可空类型，并合并不同的可空性：

```onion
static def first[T](a: T, b: T): T { return a }

first(maybe, "solid")   // T := String?  (String? + String merge)
```

来自 Java 类的类型变量是*平台*参数：它们的可空性未知，所以既接受可空的实参，也可以解引用（与其他地方对 Java 值的处理一致）。

<!-- en: ca7fb99e77 -->
### 拆箱可能为 null 的值（W0015）

把 null 拆箱为 `Int` 会抛出异常，所以会发出警告，除非该值或它所在的集合是由 Onion 创建的：

```onion
def f(n: Int): Int = n
val made = [1, 2]
val java = Arrays::asList(new Integer[2])   // holds two nulls

f(made[0])          // no warning
f(java[0])          // W0015: Java made the list
f(["a": 1]["b"])    // W0015: a lookup that finds nothing is null
```

用默认值或检查来解决：

```onion
f(java[0] ?: 0)
val n = java[0]
if n != null { f(n) }
```

- 总是警告：用 null 表示“这里没有”的查找（`map[k]`、`Map.get`、`Deque.poll()`）。
- 读取元素（`xs[i]`、`List.get`、`Iterator.next`、`Map.Entry.getValue`）取决于集合。类型标注不会改变这一点：`val l: List[Int] = Arrays::asList(..)` 仍是由 Java 创建的列表。
- 声明为 `List[Int]` 的参数、字段或方法结果，在直接从中读取元素时会被信任。把 Java 列表传给别处之前，请先检查它。
- 检查可以解决局部变量的问题。字段或顶层的 `var` 请先读入一个 `val`。
- 对 `List[Int]` 调用 `xs.add(null)` 无法编译。拿到这个列表的 Java 代码仍可能放入 null，而从 `xs` 读取时不会对此发出警告。

<!-- en: f39894bfc6 -->
### 可能返回 null 的库调用

用 null 表示“这里没有”的标准库调用具有可空类型。不经检查就使用它的结果是 E0070：

```onion
def agent(req: Server.Request): String = req.header("User-Agent") ?: "unknown"

def port(config: Object): Int = Json::getInt(config, "port") ?: 8080
```

| 何时为 null | 调用 |
|---|---|
| 头、选项或路径不存在 | 服务器请求或响应的 `header(name)`、`Args` 的 `option(name)`、`Config::get` |
| 键不存在，或存放的是其他类型 | `Json::get`、`getString`、`getInt` 等取值方法，以及 `asObject`、`asArray` |
| 文本无法解析 | `Json::parseOrNull`, `Yaml::parseOrNull`, `Toml::parseOrNull`, `Xml::parseOrNull` |
| 没有更多内容可读 | `Net` 的 `readLine()`，通道的 `receive()` 和 `receiveTimeout(n)` |
| 没有值 | `orNull()`、`minOrNull()`、`maxOrNull()`，以及 `Json::value` 的 `asString()` 和 `raw()` |

`Json::parse` 的类型是普通的 `Object`，但文档 `null` 会解析为 null。

<!-- en: d073f7005b -->
## 下一步

- [控制流](control-flow.md) - if、while、for、match
- [函数](functions.md) - 函数定义与 lambda
- [变量与类型](variables-and-types.md) - 类型系统概览
