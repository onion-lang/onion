<!-- en: 2b9b93955e -->
# 语言规范

本页概述当前编译器所实现的 Onion 的语法和语义。语法以解析器 `OnionFastParser.on` 为准。

<!-- en: fe2f18f744 -->
## 词法结构

<!-- en: aacfefb60c -->
### 关键字

```
abstract     and          as           break        case         catch
class        const        continue     def          do           else
enum         extends      extension    false        final        finally
for          foreach      forward      goto         if           import
instance     interface    internal     is           module       new
null         or           override     private      protected    public
record       return       sealed       self         static       super
synchronized this         throw        throws       trait        true
try          type         val          var          volatile     while
yield
```

用反引号转义后，关键字可以用作标识符：`` `class` ``。

有两组关键字，在不可能是关键字的位置上不需要反引号：

- `type`、`record`、`instance` 和 `forward`，只要后面不是声明，就是普通名称：`val type = 1`、`record Token(type: Kind)`、`foreach record in rows { }`。
- 除 `class`、`this`、`super` 和 `new` 之外的任何关键字，在 `.`、`?.` 或 `::` 之后，以及在带有签名的 `def` 之后，都是普通名称：`p.or(q)`、`token.type()`、`Thread::yield()`、`def is(kind: Kind): Boolean`。

`self` 仍是保留字，但已停用：使用它是错误 E0117。当前实例请写作 `this`。

<!-- en: aac8b38130 -->
### 标识符

- 以字母或下划线开头，后面是字母、数字、下划线
- 区分大小写

<!-- en: 4149cd9a83 -->
### 字面量

**整数字面量**（任何数字字面量都可以用下划线分组）：
- 十进制：`42`、`1_000_000`
- 十六进制：`0xFF`、`0xFF_FF`
- 二进制：`0b1010`、`0b1010_1010`
- 八进制：`077`

后缀决定类型：`B`（Byte）、`S`（Short）、`L`（Long）；没有后缀的整数是 `Int`。

**浮点数：** `3.14`、`1.23e10`、`1_234.5`。默认是 `Double`，`f`/`F` 表示 `Float`，`D` 明确表示 `Double`。

**字符串：** `"text"`，支持常见的转义；多行用 `"""..."""`。字符串插值用 `#{expr}` 嵌入表达式（插值里可以嵌套字符串字面量）。`#{expr,8}` 把值补齐到 8 列并右对齐；`#{expr,-8}` 则左对齐。`#{expr:.2f}` 用来格式化数字，见 [Format](stdlib.md#format-module)。

**字符：** `'A'`、`'\n'`。**布尔值：** `true`、`false`。**空值：** `null`。

**集合字面量：** `[1, 2, 3]` 创建 `List`；`["a": 1, "b": 2]` 创建保持插入顺序的 `Map`；`[:]` 是空映射。

**区间：** `a..b`（含末端）和 `a..<b`（不含末端），可以在 `foreach` 中遍历，而不必真正生成集合。两个 `Int` 构成 `onion.Range`；以 `Long`、`Char` 和 `LocalDate` 为端点的区间也能遍历，其他有顺序的类型作端点时只能用于 `in`：参见[其他值的区间](stdlib.md#ranges-of-other-values)。

<!-- en: 81438b58a8 -->
## 类型系统

<!-- en: 40440dd8d8 -->
### 基本类型

| 类型 | 大小 |
|------|------|
| `Byte` / `Short` / `Int` / `Long` | 8/16/32/64 位整数 |
| `Float` / `Double` | IEEE 754 |
| `Char` | 16 位 Unicode |
| `Boolean` | `true`/`false` |

首字母大写的名称表示基本类型；装箱后的包装类可以写作 `JByte`、`JInteger`、`JDouble` 等。在需要 `Object`/`Number` 的地方会自动装箱。

<!-- en: 698272662e -->
### 引用类型

- **类／接口类型**，包括带类型实参的泛型：`List[String]`、`Box[T]`
- **数组类型**：`T[]`、`T?[]`（元素可空）、多维的 `T[][]`
- **函数类型**：`Int -> Int`、`(Int, Int) -> String`
- **可空类型**：`T?`，见下文
- **空类型**（`null` 的类型）和**底类型**（不会返回的表达式，如 `return`/`throw`/`break`/`continue`）

<!-- en: 2d97681940 -->
### 可空类型与空安全

`T` 不能持有 `null`，`T?` 可以。`T → T?` 会隐式拓宽；`T? → T` 需要解包：

- `x?.member`：安全调用，结果拓宽为可空
- `xs?[i]`、`xs?[1..3]`：安全索引
- `x ?: default`：Elvis 运算符；后备值不可能为 null 时，结果类型不再可空
- `x!!`：非空断言（为 null 时抛出 `NullPointerException`）
- 智能转换：`if x != null { ... }` 会收窄不可变的局部变量和从未被赋值的参数；`is` 检查同样会收窄，`!(cond)` 则交换被收窄的分支
- 对于每次都给出同一个值的路径也是如此，例如 `task.due()`：从不可变的局部变量、`this` 或静态 `val` 出发的记录组件和 `val` 字段。`a?.b() != null` 会同时收窄 `a` 和 `a.b()`
- 把 `null` 字面量赋给不可空类型会产生警告（W0012）
- `Object` 接受任何可空值（它是顶层类型，类似 Scala 的 `Any`）

<!-- en: 2d0155a2ca -->
### 泛型

基于擦除的泛型，使用 `[]` 语法：`class Box[T]`、`def first[T](xs: List[T]): T`、`record Pair[A, B](first: A, second: B)`。类型实参中可以使用通配符 `?`、`? extends T`、`? super T`。

基本类型可以用作类型实参。它们在内部会装箱（`Int` -> `Integer`），所以 Onion 代码可以用基本类型的参数来实现 `Comparator[Int]` 这样的 Java 泛型接口。编译器会在擦除后的装箱签名与基本类型的实现之间生成所需的桥接方法。

```onion
class IntComparator conforms Comparator[Int] {
public:
  def compare(a: Int, b: Int): Int {
    return a - b
  }
}

val nums: List[Int] = [5, 1, 3]
Collections::sort(nums, new IntComparator())
```

类型形参的可空性与 Kotlin 相同：

- 单独的 `[T]` 接受可空的类型实参（`Box[String?]`）；在泛型体内，类型为 `T` 的值不能直接访问成员（E0057），要先用 `?.`、`?:`、`!!` 或空检查收窄
- `[T extends B]` 把 `T` 限制为非空类型，并允许直接访问成员；`[T extends B?]` 则以 `B` 为上界，重新允许可空
- 来自 Java 类的类型变量是*平台*类型：两个方向都很宽松

<!-- en: 0faf91adc8 -->
### 类型转换

拓宽（`Byte → Short → Int → Long → Float → Double`、`Char → Int`）是自动的。收窄需要 `as`：

```onion
val i: Int = (3.14 as Int)
```

`as` 也用于引用类型转换：`(obj as JButton).getText()`。`expr is Type` 检查运行时类型。

<!-- en: bd0612b2e9 -->
## 声明

<!-- en: f56d9f4804 -->
### 变量

```onion
val name: Type = expr     // immutable
var name: Type = expr     // mutable
val inferred = expr       // local type inference
val (a, b) = recordValue  // destructuring (records / Map.Entry / a List or array by index)
```

<!-- en: 057c4286e1 -->
### 函数

```onion
def name(param: Type, opt: Type = default): ReturnType { body }
def name(param: Type): ReturnType = expression      // expression body
def vararg(parts: String...): String { ... }        // varargs
def generic[T](x: T): T { ... }                     // method type params
```

调用时可以按名称传递实参（`f(b = 2, a = 1)`）；省略的参数使用默认值。方法、构造函数和记录都支持命名实参和默认值。实参按书写的顺序求值。

<!-- en: 1b62c73e46 -->
### 类

```onion
class Name [TypeParams] [(primary params)] [extends Super[(args)]] [conforms I1, I2] {
  sections
}
```

**主构造函数：** `val`/`var` 参数声明公开的（final／可变）字段，并自动赋值；如果前面写了访问权限，字段就具有该权限（`private val key: String`）。普通参数只存在于构造函数中：`extends Super(args)` 和实例字段的初始化可以读取它们，方法不能（E0002）。类体可以省略。

```onion
class Point(val x: Int, val y: Int)
class Dog(name: String, val breed: String) extends Animal(name)
```

**次构造函数**用 `def this` 声明，并用 `: this(...)` 委托给同一个类的另一个构造函数。如果类有主构造函数（有参数列表，或 `extends` 带有实参，或两者都有），每个次构造函数都必须委托给它（E0087），唯一的例外是一个无参的 `def this { ... }`，它在每次构造时于字段初始化之后运行；只有主构造函数会调用父类的构造函数，并保存 `val`/`var` 参数字段。没有主构造函数的类可以声明 `def this` 构造函数，它们会隐式调用父类的无参构造函数。

```onion
def this(params) : this(args) { body }   // delegate to a sibling constructor
def this(params) { body }                // only in a class with no primary
def this(params) throws E1, E2 { body }  // `throws` as on a method, after any `: this(args)`
```

成员默认是私有的；`public:` / `protected:` / `private:` 区段设置可访问性。`internal` 成员不受区段影响：它只在所在模块中可见，在 JVM 上是包私有的，`internal` 类型也是如此。没有访问修饰符的 Java 成员或类，同样只能在与其包同名的模块中使用。`static def` 声明静态方法，`static val` 声明常量。字段的初始化按声明顺序执行，发生在主构造函数保存参数之后，并且只在主构造函数中执行。在 `: this(...)` 或 `extends B(...)` 的实参中，不能读取 `this` 或字段（E0090）；循环委托会被拒绝（E0088）；记录和枚举不能声明其他构造函数（E0089）。记录可以声明一个没有参数、也没有 `return` 的 `def this { ... }`：它在规范构造函数中运行，在组成部分保存之前处理它们。

<!-- en: 4afc9a3101 -->
### 接口

```onion
interface Greeter {
  def name(): String                                  // abstract
  def greet(): String { return "Hello, " + this.name() }  // default method
  def shout(): String = "HEY " + this.name()          // expression body
  static def polite(name: String): String = "Dear " + name  // Greeter::polite("Ann")
}
```

带有方法体的方法会编译为 JVM 的默认方法。`sealed interface` 把实现限制在同一个编译单元内，并让 `match` 检查是否穷尽。类文件会像 Java 那样列出子类型。所以其他模块中的 `match` 也会检查，而那里的类或 lambda 不能实现这个接口（E0018）。

<!-- en: 61a9ad3897 -->
### 注解类型

```onion
annotation Route(path: String, method: String = "GET") on METHOD, TYPE retention RUNTIME
```

这会声明一个注解类型，供 Java 代码和反射使用。

- 组成部分可以是基本类型、`String`、`Class`、枚举、另一个注解，或它们的一维数组。
- 默认值是字面量；对数组来说是字面量的列表。
- `on` 列出 `java.lang.annotation.ElementType` 的名称。省略它表示允许用于任何声明。
- `retention` 是 `SOURCE`、`CLASS` 或 `RUNTIME`（默认）。

其他写法都是 E0120。Onion 代码目前还不能在自己的声明上使用这种注解。

<!-- en: df3af3af3e -->
### 嵌套类型

类、记录或枚举的主体可以在任何访问区段中声明 `class`、`record`、`interface` 和 `enum` 类型。接口或 trait 的主体也可以，其中的嵌套类型是公开的：

```onion
class Parser {
public:
  record Result(n: Int)
  static def run(): Result = new Result(1)
}
val r: Parser.Result = Parser::run()
```

嵌套类型是静态的：它不持有宿主的实例，也看不到宿主的类型形参。在宿主内部（以及嵌套在其中的类型内部），会优先解析它的简单名称；在外部则写作 `Host.Name`。它编译为成员类 `Host$Name`。写在 `private:` 区段中或第一个区段之前的嵌套类型，只能在包围它的最外层类型内部使用其名称（E0015）。嵌套的 `case` 枚举的各个情况，与该枚举嵌套在同一个宿主中。

<!-- en: 646182625b -->
### 记录

```onion
record Point(x: Int, y: Int)
record Pair[A, B](first: A, second: B) conforms SomeInterface
```

组成部分会成为私有的 final 字段，并带有公开的访问*方法*（`p.x()`）；`equals`/`hashCode`/`toString`/`copy` 会自动生成。`copy` 支持完整复制，以及按位置或按名称的部分修改（`p.copy(y = 9)`）。记录可以在 `val (a, b) = p` 和 `match` 模式中解构。

记录也可以像类或枚举那样带有 `{ ... }` 方法体，包括实例方法、静态工厂、私有辅助方法和运算符方法。与类一样，第一个访问区段之前的成员是私有的。这些方法可以使用自动生成的访问方法：

```onion
record Fraction(num: Int, den: Int) {
public:
  static def of(n: Int, d: Int): Fraction { ... }
  def plus(o: Fraction): Fraction =            // backs the `+` operator
    Fraction::of(num() * o.den() + o.num() * den(), den() * o.den())
}
```

主体中也可以声明字段。`static val` 是记录类型的常量（`Fraction::ZERO`）。实例字段在组成部分保存之后初始化，每次构造都会执行，`copy` 也包括在内。它不是组成部分：`equals`、`hashCode`、`toString`、`copy` 和模式都会忽略它，与组成部分同名的字段是 E0009。

<!-- en: 6a7068fd9d -->
#### 附带模式的记录（`from re"..."`）

在组成部分列表之后（任何 `conforms` 父类型之前）直接附上正则字面量，记录就能由此得到一个带类型的解析器。`from` 是软关键字，只有紧跟正则字面量时才会被识别，所以仍可用作普通标识符：

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"
```

会生成两个静态方法：

- `Access::parse(s: String): Access?`：对整个字符串进行锚定匹配。每个捕获组转换为相应组成部分声明的类型，成功时返回记录。不匹配**或**转换失败（例如 `status` 不是数字）时返回 `null`，可以与智能转换和 Elvis 运算符配合使用。
- `Access::parseAll(text: String): List[Access]`：把 `text` 拆成行，逐行解析，去掉 `null`，返回匹配的结果。

支持的组成部分类型是标量 `String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short`、`Byte`、枚举、`java.time` 的值、`BigDecimal`、`BigInteger`、`UUID`、`URI`，以及以上任何类型的 `T?`。捕获组的数量必须等于组成部分的数量，正则也必须有效。两者都在编译时检查（数量不符是 **E0060**，正则有误是 **E0059**），不支持的组成部分类型是 **E0061**。

<!-- en: ec0302bea4 -->
#### `shape`：记录的命名边界

写在记录花括号主体中的 `shape name = re"..."` 子句，会生成一个返回 `Shape[R]` 的静态方法。`Shape[R]` 是文本与记录之间的对应关系，本身是一个值，并且可以是双向的。`shape` 是软关键字，只在这个位置被识别，所以仍可用作普通标识符。

```onion
record Access(time: String, method: String, path: String, status: Int) {
  shape v1 = re"(\S+) (\w+) (\S+) (\d+)"
  shape v2 = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
}

val rows = Access::v1().eachLine(logText)
```

写上格式的名称而不是模式，shape 就能读取结构化文档，而不是一行文本：

```onion
record Person(name: String, age: Int) {
  shape doc = json
  shape cfg = yaml
}
```

这里组成部分的名称就是文档的键。缺少键、值的类型不对都是缺陷；格式错误的文档会报告出错的行。未知的格式名是 **E0076**。

`json`、`yaml` 或 `toml` shape 的组成部分可以不限于标量：枚举，`java.time` 的值，`BigDecimal`、`BigInteger`、`UUID` 或 `URI`，自己声明了这种 shape 的记录或 `case` 枚举（通过它的第一个 json shape 读取，没有时用第一个 yaml 或 toml shape），这些类型的 `List[T]` 和 `Map[String, T]`，以及以上任何类型的 `T?`（键可以缺失或为 `null`）。缺失的键会取组成部分的默认值（如果有），`config` 也是如此。结构内部的缺陷带有路径（`actions[2].owner`），`jsonSchema()` 用 JSON Schema 描述 `json` shape 读取的文档。`config` 和正则 shape 不支持列表、映射和嵌套记录（**E0061**，会指出是哪个子句）。

一个记录可以带有**多个** shape，格式不限。对于正则 shape，组成部分的类型、组的数量（**E0060**）和正则本身（**E0059**）的检查与 `from` 相同。

shape 提供而 `from` 没有的：

- **失败是带有位置的值。** `parse` 返回 `Outcome[R]`，每个缺陷都说明自己来自哪里。整个文本都不匹配时，缺陷的 `path` 为空。`from` 的 `parse` 对任何失败都返回 `null`。
- **一次报告所有错误的字段。** 把 `"abc,def"` 读成两个 `Int`，会报告两个缺陷。
- **不会丢失行。** `eachLine` 为每一行返回一个 `Outcome`。`Outcome::values` 给出各行的值，`Outcome::defects` 给出失败的行及其行号。`parseAll` 则会丢弃那些行。
- **它会说明能否打印。** 当模式没有唯一的写法时，例如分隔符是 `\s+`，`canPrint()` 为 `false`。

每次调用都会重新构建 shape，所以要读取很多输入时，请把它绑定到 `val`。对于不是你声明的类型，可以用普通 API `onion.Shapes::regex` 构建同样的 shape。

<!-- en: be44eff58f -->
#### `derive!`：记录的序列化派生

在记录的组成部分列表之后写上 `derive!(Format, ...)`，编译器就会写出它的序列化方法。它位于 `from re"..."` 子句之后、`conforms` 之前。

```onion
record User(name: String, age: Int) derive!(Json)
record Config(host: String, port: Int, debug: Boolean) derive!(Json, Yaml)
record Point(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json, Yaml)
  conforms Printable
```

支持的标记是 **`Json`** 和 **`Yaml`**；无法识别的标记是 **E0063**。编译器会为每个标记在记录上生成两个静态方法：

| 标记 | 生成的方法 | 生成的方法 |
|--------|-------------------|-------------------|
| `Json` | `R::fromJson(s: String): R?` | `R::toJson(v: R): String` |
| `Yaml` | `R::fromYaml(s: String): R?` | `R::toYaml(v: R): String` |

派生的方法是静态的。对值的调用 `v.toJson()` 会执行 `R::toJson(v)`，`toYaml` 和 `toMap` 也一样。同名的方法、组成部分或扩展优先。在 `record P(toJson: Int, n: Int) derive!(Json)` 中，`p.toJson()` 是组成部分的访问方法，`P::toJson(p)` 是序列化方法。

`Json` 还提供 `R::fromJsonList(s: String): List[R]`，`Yaml` 提供 `R::fromYamlList(s: String): List[R]`。它们读取顶层的列表。不符合的元素会被跳过。文本格式错误，或顶层不是列表时，得到空列表。

- 文本无法解析或值无法转换时，`fromJson` 和 `fromYaml` 返回 `null`，从不抛出异常。
- 组成部分是 NaN 或无穷大时，`toYaml` 会抛出 `IllegalArgumentException`，因为 YAML 无法把它读回来。`toJson` 会在那里写入 `null`，而对结果调用 `fromJson` 会返回 `null`。
- 对于有限的值，往返之后得到相同的值：`fromJson(toJson(v)) == v`。

支持的组成部分类型是标量 `String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short`、`Byte`、枚举、`java.time` 的值、`BigDecimal`、`BigInteger`、`UUID`、`URI`，以及以上任何类型的 `T?`。日期和枚举写成字符串，`BigDecimal` 写成保留全部数字的数。其他类型的组成部分是 **E0062**。`derive!` 可以与 `from re"..."` 用在同一个记录上，两者互不影响。

<!-- en: 2869c2b6ee -->
#### 契约谓词：编译时的规范检查

返回 `Boolean` 并写有 `ensures result` 的 `static def` 是**契约谓词**。编译器在构建时执行它（类型检查之后，使用默认的 `--contracts check`）。失败的谓词是**编译错误**，不是运行时错误。在顶层，同样的谓词写作普通的 `def`。

```onion
record Pt(x: Int, y: Int) from re"(-?\d+),(-?\d+)" {
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::parse(Pt::format(p)) == p
  static def parsesThreeFour(): Boolean
    ensures result
    = Pt::parse("3,4") == new Pt(3, 4)
}
```

**没有参数**：具体的断言。编译器对它求值，并要求结果为 `true`。如果结果是 `false` 或抛出异常，编译就以 **E0113** 失败。

**有参数**：一种性质。编译器为每个参数生成一组样本值（边界值、负数和随机值），并用它们执行谓词。只要有样本推翻它，编译就以 **E0113** 失败，报告中包含反例，以及重现它所需的 `--contract-seed` / `--contract-samples`。参数可以是 `derive!` 支持的标量类型（`String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short`、`Byte`），或记录类型本身。无法取样的参数类型也是 E0113，绝不会悄悄跳过。

只有 `ensures result` 本身才标记谓词。带有其他后置条件的 `Boolean` 函数，例如 `ensures result == (x > 0)`，是在描述该函数，不会被执行。

块形式的主体以 `return` 结束；表达式形式的主体使用 `= expr`：

```onion
record R(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json) {
public:
  static def textRoundtrip(r: R): Boolean
    ensures result
    = R::parse(R::format(r)) == r
  static def jsonRoundtrip(r: R): Boolean
    ensures result
    = R::fromJson(R::toJson(r)) == r
}
```

每次编译都会检查这个性质。如果对模式的改动破坏了往返，构建就会失败。

<!-- en: 2eca2ac649 -->
### 枚举

```onion
enum Color { RED, GREEN, BLUE }

enum Planet(mass: Double) {
  MERCURY(3.3e23),
  EARTH(5.97e24)
public:
  def heavierThan(other: Planet): Boolean = this.mass() > other.mass()
}
```

枚举编译为 JVM 枚举：`name()`、`ordinal()`、`values()`、`valueOf(String)` 都可以使用。记录风格的参数会成为带访问方法的 final 字段。常量列表之后的成员声明方法和字段；第一个访问区段之前的成员是私有的。`static val` 在常量之后初始化，而类型为枚举自身的 `static val`（`static val first: Color = Color::RED`）不是常量：`values()` 和 `match` 不包括它。参数可以声明默认值（`enum Level(code: Int, tag: String = "")`）；省略该实参的常量会得到默认值（`LOW(1)`），与记录相同。实参可以像 `new R(...)` 那样写出名称：`HIGH(9, tag = "!")`。没有 `case _` 时，对枚举的 `match` 会检查是否穷尽。

<!-- en: 58a5e1f5c5 -->
#### 代数数据类型（`case` 情况）

使用 `case` 关键字时，每种情况声明自己的字段，于是 `enum` 成为积之和（Scala 3 风格的 ADT），而不是同质的 `java.lang.Enum`：

```onion
enum Shape {
  case Circle(radius: Double)
  case Square(side: Double)
  case Origin
public:
  def area(): Double = this match {
    case c: Circle => c.radius() * c.radius() * 3.14
    case s: Square => s.side() * s.side()
    case o: Origin => 0.0
  }
}
```

`case` 风格的枚举会转换为一个 `sealed interface`，每种情况对应一个 `record`（枚举主体中的方法成为接口的默认方法），所以穷尽检查（`E0042`）和 `match` 模式匹配都适用。带字段的情况有类型明确的字段和访问方法；单例情况（`case Origin`）是没有字段的记录，用 `new Origin()` 创建。`Shape.Circle` 与 `Circle` 指的是同一个记录。这样的枚举是密封的层次结构，不是 `java.lang.Enum`，所以没有 `values()`/`valueOf()`/`ordinal()`。把枚举级别的共享参数与 `case` 情况混用是编译错误（E0098），在主体中声明字段或 `def this` 也是（E0121）。

这种枚举可以在第一个 case 之前声明 JSON shape。键 `type` 保存情况的名称，该情况的字段与它并列：

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Closed
}

Event::doc().print(new Renamed("Plan"))      // {"type":"Renamed","title":"Plan"}
Event::doc().parse("{\"type\":\"Closed\"}")    // Ok(value=Closed())
```

- 每种情况都遵循带 `json` shape 的记录的规则，并且自己也会得到这个 shape。
- 记录的 `json` shape 可以包含这个枚举、它的列表，或 `Event?`。
- 在枚举主体之外加入它的记录（`conforms Event`）不在 shape 中：`printable` 对它为 `false`，`print` 会抛出异常。
- 其他格式、泛型枚举、没有 case 的枚举，以及名为 `type` 的字段都是 **E0122**。

<!-- en: 0506654ac7 -->
### 扩展

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}
```

扩展块可以在关键字之后声明类型形参；它们在接收者类型和每个方法中都有效，并在调用时由接收者推断：

```onion
extension[T extends Comparable[T]] List[T] {
  def biggest(): T { ... }
}
```

一起编译的文件可以看到彼此的扩展。已编译库的扩展，对用通配符导入其模块的文件，或属于同一模块的文件可见：

```onion
import { geo.text.* }        // every extension of module geo.text
println("a".shout())
```

- `import { geo.text.Point }` 只导入这个类。
- 没有模块的文件，可以看到同样没有模块的类文件中的扩展。所以项目的测试可以看到 `src/` 中的扩展。
- 你自己的扩展会取代库中接收者和参数都相同的扩展。
- 两个库有相同的扩展时，调用存在歧义（E0006）。

<!-- en: 36a46c4ddb -->
### 语法定义

文件顶层的 `syntax(name)` 定义一个宏。它的模式为每个部分指定语法类型，使用处会在展开之前据此检查。规则参见[宏](../guide/macros.md)。

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = { ... }
```

- 其他文件用 `import syntax { timing.seconds }` 或 `import syntax { timing.* }` 导入它，写在 `import { ... }` 之后。在定义它的文件中使用，或没有导入就使用，是 E0124。
- 不符合模式的使用是 E0123；如果定义自带消息，则是 E0127。
- `import syntax` 会在一起编译的文件、导入文件的旁边，或 classpath 上查找模块。
- 形如 `x match { case k: Literal[Int] if k.value < 0 => ...; case _ => ... }` 的模板，会在编译时选定分支。`x.text` 是实参的源代码文本。
- 不可能成立的定义是 E0126。错误或有歧义的导入是 E0125。

<!-- en: 37387f7b6e -->
### 类型别名

```onion
type Names = List[String]
type Table[K, V] = Map[K, List[V]]
```

编译之后别名仍然有效。`import { geo.* }` 导入模块 `geo` 的别名，`import { geo.Names }` 或 `import { geo.Names as N }` 只导入一个。

<!-- en: 4d1da67d22 -->
### 库的顶层函数和值

`import { geo.* }` 也会导入模块 `geo` 的顶层函数和值。同一模块的文件不需要导入。本文件的名称、静态导入，以及一起编译的文件，都优先于库。`internal def` 只在自己的模块中可见。

<!-- en: afb7f8ab93 -->
### 委托

```onion
class MyClass conforms Interface {
  forward val member: Interface
  ...
}
```

`forward` 会自动把接口的方法委托给该成员。

<!-- en: 8e2e58b817 -->
## 语句与表达式

控制流结构是表达式：代码块的值是最后一个表达式的值，`if`/`match`/`try` 产生值，循环的值是 `void`，`return`/`throw`/`break`/`continue` 的类型是底类型。

<!-- en: c2177e8939 -->
### 条件

```onion
if cond { ... } else if cond2 { ... } else { ... }
val label = if ok { "yes" } else { "no" }
```

在带括号的条件中允许赋值：`while (line = reader.readLine()) != null { ... }`。

<!-- en: 7dd6f0297f -->
### 循环

```onion
while cond { ... }
do { ... } while cond                  // body-first
for var i = 0; i < n; i += 1 { ... }
foreach x in collection { ... }        // type inferred from the collection
foreach x: Type in collection { ... }
foreach i: Int in 0..<n { ... }
foreach (k, v) in map { ... }
break / continue
```

<!-- en: cad1b9dcf4 -->
### match（模式匹配）

```onion
expr match {
case 1 | 2 => ...                    // value cases (any expressions)
case Color::RED => ...               // enum constants (exhaustiveness-checked)
case s: String => ...                // type pattern, binds s narrowed
case Circle(r) if r > 9 => ...       // record destructuring + guard
case Rect(w, _) => ...               // _ ignores a component
case re"(\w+)@(\w+)" (u, h) => ...   // regex pattern: binds capture groups
case other => ...                    // a small-letter name binds the value
case _ => ...                        // anything else
}
```

- `match` 写在值的后面：`value match { ... }`。它的结合比所有运算符都松，所以 `a + b match { ... }` 匹配的是 `a + b`。
- `|` 分隔多个备选项。备选项不能绑定名称（E0100）。一个守卫作用于所有备选项。本身使用 `|` 的值要加括号：`case (A | B) =>`。
- 以小写字母开头的名称会绑定值。首字母大写的名称，或反引号中的名称（`` case `limit` => ``），则与值比较。在对枚举的 match 中，常量的名称总是指常量。
- case 的主体一直到下一个 `case` 为止，不会贯穿到下一个。
- `match` 只在这个位置是关键字，所以方法或变量可以叫 `match`。

没有 `case _` 时，对 `sealed` 接口和枚举的匹配会检查是否穷尽（E0042）；穷尽的匹配可以用作表达式。

正则模式用**锚定**的正则字面量匹配 `String`（整个字符串都必须匹配），并把捕获组绑定为 `String` 局部变量；守卫可以使用这些变量。因为模式是字面量，所以在编译时就会验证：正则有误是 E0059，捕获组与绑定的数量不符是 E0060。

<!-- en: f67298ebfe -->
### 异常

```onion
try { ... }
catch e: IllegalArgumentException | IllegalStateException { ... }  // multi-catch
catch e: Exception { ... }
finally { ... }

try (val r = open(); val w = openOther()) { ... }   // try-with-resources
throw new IllegalStateException("message")
```

资源会按声明的相反顺序自动关闭。

<!-- en: 0296fc406f -->
### Lambda 与函数值

```onion
val f: Int -> Int = x -> x * 2          // bare param, expression body
val g = (a: Int, b: Int) -> a + b
list.map { x -> x * 2 }                 // trailing lambda
Future::async { compute() }             // no parameters: no arrow needed
val r: Runnable = () -> println("hi")   // SAM conversion
```

<!-- en: 283770eb67 -->
### Do 记法

```onion
do[Option] { a <- getA(); b <- getB(); yield a + b }
do[Future] { x <- fetch(); yield x.size() }
do[List]   { x <- [1, 2]; y <- ["a", "b"]; yield x + y }   // comprehension
```

`x <- e; rest` 转换为 `e.bind((x) -> rest)`；如果绑定之后直接是最后的 `yield e2`，则成为 `e.map((x) -> e2)`。任何具有 `bind`/`map`（实例方法或扩展方法）的类型都可以使用 do：`Option`、`Result`、`Future`、`List`（列表推导），以及用户定义的类型。在脚本的顶层也可以使用。

<!-- en: 6ba7d2ba8f -->
### 带前缀的字面量

```onion
val p    = re"\d+-\d+"                        // compiled Pattern (RAW: no \\ escaping)
val text = file"notes.txt".text()             // FileResource: text/lines/csv/csvRows/json/yaml/toml/xml/write/append
val rows = file"data.csv".csvRows()           // List of Map (header -> value), RFC 4180
val body = http"https://api.example.com".get() // HttpResource: get/getJson/post/postJson/put/delete
```

`prefix"raw"` 表示调用 `prefix("raw")`，**任何标识符**都可以作前缀。`re`、`file`、`http` 和 `duration` 是 `onion.Resources` 的函数，默认已导入。定义一个函数，就有了自己的前缀：`sql"SELECT ..."` 调用 `sql("SELECT ...")`。如果值不是字面量，请直接调用函数：`file(path)`。

- 内容是原始文本：反斜杠就是反斜杠。`\"` 表示引号，并保留反斜杠。
- 前缀与引号之间不能有空格。
- 关键字绝不会成为前缀：`return"x"` 表示 `return "x"`。
- 未定义的前缀就是普通的“找不到方法”错误。

<!-- en: 398cc22331 -->
#### 通过 shape 读取资源

`file"…"` 有固定的读取方法：`text`、`lines`、`json`、`yaml`、`toml`、`xml`、`csv` 和 `csvRows`。`http"…"` 有 `get`、`getJson`、`post`、`postJson`、`put` 和 `delete`。要把资源读成你自己的类型，请把 shape 传给 `read`：

```onion
record Pt(x: Int, y: Int) {
  shape doc = json
  shape line = re"(-?\d+),(-?\d+)"
}

val one  = file"point.json".read(Pt::doc())        // Outcome[Pt]
val many = file"points.txt".eachLine(Pt::line())   // List[Outcome[Pt]]
val api  = http"https://example.com/p".read(Pt::doc())
```

每个缺陷都会指出文件或 URL。无法读取的文件或失败的请求也是缺陷，而不是异常。

<!-- en: 7887b6d6d7 -->
### 管道运算符

```onion
5 |> double               // double(5)
5 |> add(3)               // add(5, 3) — first-argument injection
xs.map { x -> x * 2 }
  |> println              // a newline before |> continues the pipeline
```

`e |> f(args...)` 把 `e` 作为第一个实参传入；右侧可以是单独的函数名、不带限定的调用，或方法／静态调用。它的优先级在赋值与 `||` 之间。

<!-- en: 7854909652 -->
### 运算符

优先级（从高到低）：

1. 成员访问／静态访问／索引：`.` `?.` `::` `[]` `?[]`
2. 后缀：`++` `--` `!!` ／ 类型转换 `as`
3. 一元：`!` `-` `+` `~`
4. 乘除：`*` `/` `%`
5. 加减：`+` `-`
6. 移位：`<<` `>>` `>>>`（对集合使用 `<<` 表示追加）
7. 区间：`..` `..<`
8. 关系：`<` `>` `<=` `>=` `is` `in` `!in`
9. 相等：`==` `!=`（值）、`===` `!==`（引用）
10. 按位与：`&`
11. 按位异或：`^`
12. 按位或：`|`
13. 逻辑与：`&&`
14. 逻辑或／Elvis：`||` `?:`（同一级，从左到右）
15. 赋值：`=` 以及复合赋值 `+=` `-=` `*=` `/=` `%=` `&=` `|=` `^=` `<<=` `>>=` `>>>=`

每一行都比下一行结合得更紧：`6 | 1 & 2` 是 `6 | (1 & 2)`，不是 `(6 | 1) & 2`；`a || b && c` 是 `a || (b && c)`，不是 `(a || b) && c`。

对象的 `==` 是值相等（`equals`），`null` 只等于 `null`；`===` 比较引用。两个数字无论类型如何都按值比较，其中一个可能为 null 时也是如此：保存 `1L` 的 `Long?` 等于 `1`。对非空的 `Comparable`（String、BigDecimal、LocalDate、遵循 `Comparable` 的类），`<` `<=` `>` `>=` 表示 `a.compareTo(b) < 0` 等。`x in xs` 表示 `xs.contains(x)`，`x !in xs` 表示 `!xs.contains(x)`；对映射，`contains` 查找的是键。任一操作数是 `String` 时，`+` 进行字符串连接。

<!-- en: 1fd3a8c68a -->
## 导入与模块

```onion
module my.pkg

import {
  java.util.*
  java.lang.Long as JLong;
}
```

`onion.*`、`java.lang.*`、`java.io.*`、`java.util.*` 默认已导入。单独导入未知的类是编译错误。

多个导入都提供同一个简单名称时，取以下顺序中的第一个：

1. 单类导入的类（`import { geo.Server }`）
2. 文件自身模块中的 Onion 类，或用通配符导入的模块中的 Onion 类（`import { geo.* }`）
3. 默认导入，其中 `onion.*` 最先
4. 其他通配符导入

所以在 `import { geo.* }` 之后，`Server` 是 `geo.Server`。Java 的包不会遮蔽默认导入：在 `import { java.nio.file.* }` 之后，`Files` 仍是 `onion.Files`。要使用另一个，请导入 `java.nio.file.Files as JFiles`。

<!-- en: 28b757ac7b -->
## 入口点

对于 `onion`/`runScript`，入口点依次是：带有 `main` 方法的显式类；最上面的类的 `main` 方法；否则是顶层的第一条语句。顶层语句、`def` 函数和 `val`/`var` 声明构成隐式脚本；可以使用 `args: String[]`。

<!-- en: 884d62f8fd -->
### 自动命令行

如果顶层 `main` 的参数都是可以从命令行转换的类型（`String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short`、`Byte`，或同一模块的枚举，按常量名读取），就会用解析命令行得到的实参自动调用它：

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void { ... }
// $ onion greet.on world --count 5 --loud
```

- 没有默认值的参数是位置参数。有默认值的参数成为 `--name` 标志，`Boolean` 参数则成为开关。
- 驼峰式名称也可以写成短横线形式：`makeSample` 同时对应 `--make-sample` 和 `--makeSample`。两个参数的标志相同时，例如 `parseURL` 和 `parseUrl`，是 **E0093**。
- 值会转换为声明的类型。没有给出标志时才计算默认值。出错时打印一行用法。
- `main` 返回 `Int` 时，它就是退出码。`onion run` 和打包的 jar 对任何非零值都以 `1` 退出。
- `onion` 命令行中，脚本文件之后的所有内容都交给脚本。

还有两种接受数组的形式：

```onion
def main(args: String[]): void { ... }              // raw argv, unparsed
def main(cmd: String, files: String[]): void { ... } // scalar prefix + rest collector
```

- 唯一的 `String[]` 参数会原样接收命令行。
- 位于末尾的 `String[]` 会收集必需参数之后的所有实参。
- 两者都可以写成 `List[String]`，这时得到的是列表。
- 这样的 `String[]` 出现在其他位置，或带有默认值，是 **E0095**。

元素为任何可转换类型的 `List[T]` 还可以与选项并列，在 `main` 和 `tool` 中都行：

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void { ... }
// $ onion index.on a.md b.md --tags x --tags y
```

- 没有默认值时，它接收剩下的所有位置参数，也可能一个都没有。它必须是最后一个没有默认值的参数，否则是 **E0095**（`main`）或 **E0081**（`tool`）。
- 有默认值时，它是可以重复的选项。给出的值会取代默认值。

<!-- en: 5a3be1b8df -->
## 类文件

<!-- en: b146e05378 -->
### 参数名与默认值

编译后的类会保留参数的名称和默认值。调用它时，可以写出实参的名称，也可以省略有默认值的实参：

```onion
// geo.on, compiled first
record Endpoint(host: String, port: Int = 8080)
```

```onion
// use.on, run with the class files of geo.on
println(new Endpoint("a"))                  // Endpoint(host=a, port=8080)
println(new Endpoint("a").copy(port = 9))   // Endpoint(host=a, port=9)
```

默认值由库来计算。修改默认值之后，不必重新编译使用它的程序就会生效。

<!-- en: 16d3742361 -->
### OnionSignature 属性

编译后的类会保留可空类型。返回类型、参数、字段或类型实参中的 `T?`，在另一次编译读取该类文件时仍然是 `T?`。

```onion
// Lib.on, compiled first with `onionc -d out Lib.on`
class Lib {
public:
  static def maybe(s: String): String? = if s == "" { null } else { s }
}
```

```onion
// use.on, run with `-classpath out`
println(Lib::maybe("a").length())   // E0070, as in one compilation
```

JVM 描述符和 JVM 的 `Signature` 属性无法表示 `T?`。因此编译器会写入名为 `OnionSignature` 的类文件属性：

- **位置：** 在方法、构造函数或字段上。
- **时机：** 只有成员的类型中出现 `?` 时。其他成员没有这个属性。
- **内容：** UTF-8 编码的签名文本，占满整个属性。其中没有常量池索引。

文本由版本、冒号和成员的类型依次组成：

```
OnionSignature ::= Version ':' ( MethodType | Type )
Version        ::= digit+
MethodType     ::= '(' Type* ')' Type
Type           ::= '?' NonNull | NonNull
NonNull        ::= Primitive | 'V' | 'N' | ClassType | TypeVariable | ArrayType
Primitive      ::= 'Z' | 'B' | 'S' | 'C' | 'I' | 'J' | 'F' | 'D'
ClassType      ::= 'L' BinaryName ( '<' TypeArgument+ '>' )? ';'
TypeVariable   ::= '!'? 'T' Name ';'
ArrayType      ::= '[' Type
TypeArgument   ::= '*' | '+' Type | '-' Type | Type
```

| 文本 | 含义 |
|------|---------|
| 类型之前的 `?` | 可空（`T?`） |
| `Z B S C I J F D` | `Boolean Byte Short Char Int Long Float Double` |
| `V`, `N` | `void`, `Nothing` |
| `Lpkg/Outer$Inner;` | 类，用其 JVM 内部名称表示 |
| 类名之后的 `<...>` | 它的类型实参 |
| `TName;` | 类型变量；前面的 `!` 表示已收窄为非空 |
| `[` | 数组的一个维度 |
| `*`, `+T`, `-T` | 通配符 `?`、`? extends T`、`? super T` |

除了 `?`、`!` 和 `N`，这就是 JVM 签名的语法。`?I` 是 `Int?`。

| 声明 | 属性文本 |
|-------------|----------------|
| `def maybe(s: String): String?` | `1:(Ljava/lang/String;)?Ljava/lang/String;` |
| `def f(xs: List[String?], n: Int): Map[String, T?]?` | `1:(Ljava/util/List<?Ljava/lang/String;>;I)?Ljava/util/Map<Ljava/lang/String;?TT;>;` |
| `var note: String?` | `1:?Ljava/lang/String;` |

版本是 `1`。旧的读取程序无法理解的改动会使用新的编号。

**回退规则。** 只有以下条件全部成立时，才由该属性给出成员的类型：

1. 文本可以解析，并且版本是已知的；
2. 其中的每个类和类型变量都能解析；
3. 它的擦除结果等于成员的描述符。

否则，成员就像 Java 类那样，根据描述符和 `Signature` 读取。错误的属性绝不会让编译失败。

旧版 Onion 编译器生成的类文件没有这个属性。它的可空参数仍会从那个编译器写入的 `onion.internal.Nullable` 参数注解中读取。

<!-- en: 7713322f88 -->
## 警告

`--warn off|on|error` 设置级别；`--Wno codes` 关闭特定的警告。常见的有：W0006 未使用的参数，W0012 null 字面量流入不可空类型。

<!-- en: 38ff31d105 -->
## 当前的限制

1. 泛型会被擦除：运行时没有类型信息。类型实参是不变的，用通配符代替型变
2. 尾调用优化涵盖直接和相互的自递归，不涵盖一般的 CPS
3. 有些诊断仍然在流水线中比理想更晚的阶段才报告

编译器通过变异模糊测试、崩溃重现用例集和代码生成正确性测试，来保证不崩溃、不误编译。如果你遇到崩溃或误编译，请提交一个最小的重现示例。

<!-- en: d521277095 -->
## 语法参考

`docs/grammar.txt` 概述了语法。解析器是 `src/main/onion-late/onion/compiler/parser/OnionFastParser.on`。

<!-- en: 56746b62df -->
## 下一步

- [标准库](stdlib.md) - 内置的函数和类
- [编译器架构](compiler-architecture.md) - 编译器如何工作
- [示例](../examples/overview.md) - 代码示例
