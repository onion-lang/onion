<!-- en: 00bf233eb5 -->
# Onion 编译器错误代码

Onion 用固定的代码报告编译错误。本页说明最常见的代码，并给出修正方法。

<!-- en: 5524f9afb0 -->
## 内部错误

<!-- en: 3314a98f47 -->
### `I0000`：编译器内部错误

编译器的某个阶段抛出了意外的异常。这是编译器的 bug，不是你的程序的问题。请把源代码缩减成最小的重现示例，并提交 issue。

<!-- en: c0a3d9009b -->
## 类型错误

<!-- en: 2ad12e0615 -->
### `E0000`：类型不兼容

在需要某种类型的地方使用了另一种类型的值。

```onion
val x: Int = "hello"   // E0000: String where Int expected
```

修正：显式转换这个值，例如用 `Integer::parseInt(s)`。在需要 `T` 的地方使用可空值（`T?`）属于 [`E0070`](#e0070--nullable-value-used-without-a-null-check)。

<!-- en: 1b63cbafde -->
### `E0001`：操作数类型不兼容

对某个类型使用了它不支持的运算符。

```onion
val b = true + 1   // E0001
```

<!-- en: b1b5297577 -->
### `E0066`：不允许使用原始泛型类型

使用泛型类型时没有写类型参数。Onion 不允许原始泛型类型，请显式写出类型参数。

```onion
val xs: List = [1]        // E0066: raw List
val ok: List[Int] = [1]   // fixed
```

<!-- en: 1776eed498 -->
### `E0067`：缺少 return

有返回值的方法使用了代码块主体，而执行可能到达末尾却没有返回值。请让每条路径都返回，或者改用表达式主体。

```onion
class C {
public:
  static def f(): Int { 5 + 10 }   // E0067: value is never returned
}
```

修正方法：
- 显式写出 `return`：`{ return 5 + 10 }`。
- 使用表达式主体：`def f(): Int = 5 + 10`。

<!-- en: 5dbc166ad4 -->
### `E0027`：类型无法装箱

在需要值的地方使用了 `void` 类型的表达式（即调用 `void` 方法的结果），例如用作字符串拼接的操作数。`void` 没有装箱形式，所以没有东西可以装箱。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a" + IO::println("b")   // E0027: IO::println returns void
    return 0
  }
}
```

修正：不要把 `void` 调用的结果当作值，把它写成单独的语句。

<!-- en: 80a2a545f6 -->
### `E0028`：需要左值

赋值的左边不是可以赋值的位置（局部变量、字段或数组元素），例如方法调用的结果或字面量。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    "a".length() = 3   // E0028: the left side isn't an assignable location
    return 0
  }
}
```

修正：改为给变量、字段或数组元素赋值。

<!-- en: 2b86ccbae6 -->
### `E0036`：不能给 val 赋值

用 `val` 声明的绑定在初次赋值之后又被重新赋值（或自增、自减）。它可以是局部变量，也可以是在构造函数之外写入的实例字段。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: Int = 1
    x = 2   // E0036: x is a val, not a var
    return x
  }
}
```

修正：如果它需要变化，就声明为 `var`；实例的 `val` 字段只能在构造函数里赋值一次。

<!-- en: a9e08f9a7c -->
### `E0030`：类型不是泛型

给不接受类型参数的类型写了类型参数。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String[Int] = null   // E0030: String takes no type arguments
    return 0
  }
}
```

修正：去掉类型参数（写 `String`，而不是 `String[Int]`）。

<!-- en: 7506e97078 -->
### `E0031`：类型参数的个数不匹配

使用泛型类型时，类型参数的个数不对。

```onion
class Box[T] { public: def this {} }
class Test {
public:
  static def main(args: String[]): Int {
    val b = new Box[String, String]()   // E0031: Box takes 1, not 2
    return 0
  }
}
```

写在可空类型标注里时也会报告，例如 `val b: Box[String, String]? = null`。

<!-- en: 8e26e72290 -->
### `E0032`：类型参数必须是引用类型

`void` 不能作为类型参数。当前的语法无法写出这种情况：`new Box[void]()` 和 `type T = void` 都是语法错误，所以你应该不会看到这个代码。

<!-- en: ca4fbcf9fb -->
### `E0033`：方法不是泛型

调用不接受类型参数的方法时写了类型参数。

```onion
class Test {
public:
  static def main(args: String[]): Int { return "abc".length[String]() }   // E0033
}
```

修正：从调用中去掉类型参数（`"abc".length()`）。

<!-- en: 6e26d4585f -->
### `E0034`：方法类型参数的个数不匹配

调用泛型方法时，显式类型参数的个数不对。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val l = java.util.Collections::emptyList[String, String]()   // E0034: expects 1, not 2
    return 0
  }
}
```

<!-- en: 7073727327 -->
### `E0035`：擦除后的 JVM 签名冲突

两个重载的参数类型在 Onion 中不同，在 JVM 上却相同。泛型会被擦除，所以 `List[String]` 和 `List[Integer]` 在那里是同一个类型。

```onion
class C {
public:
  def this {}
  def f(x: java.util.List[String]): Int = 1
  def f(x: java.util.List[Integer]): Int = 2   // E0035: both erase to f(List)I
}
```

修正：让其中一个重载使用不同的参数个数或不同的类，或者把它们合并成一个方法。

<!-- en: 9e66fdcb0d -->
## 解析错误

<!-- en: 0631ffd10c -->
### `E0002`：找不到变量

引用的局部变量在作用域中不存在。如果有相近的名字，编译器会给出建议。

```onion
val userName = "ok"
println(usrName)   // E0002, suggests userName
```

<!-- en: 515520e2e5 -->
### `E0003`：找不到类

无法解析类型名。请检查拼写和导入。

```onion
val xs = new ArrayLst[String]()   // E0003, suggests ArrayList
```

`extension` 块在关键字后面声明它的类型参数。没有在那里声明的类型参数会被当作普通的类型引用来解析：

```onion
extension List[T] {               // E0003: T is not declared
  def second: T = this[1]
}

extension[T] List[T] {            // OK
  def second: T = this[1]
}
```

诊断会附上提示，给出两种写法：`extension[T] List[T] { ... }` 用于所有 `List`，`extension List[Int] { ... }` 用于一个具体的实例化。

<!-- en: 5a05a09e39 -->
### `E0004`：找不到字段

目标类型上没有这个名字的字段。请检查拼写和字段的可见性。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a".noSuchField   // E0004
    return 0
  }
}
```

<!-- en: 913dd27f9e -->
### `E0005`：找不到方法

没有方法与这次调用匹配。如果有同名但参数类型不同的方法，消息会列出可用的签名。如果这次调用能访问到名字相近的方法，消息会给出建议。

如果只可能是一个签名，提示会指出哪个参数的类型不对、缺少哪个参数，或参数太多。对于构造函数，`E0021` 也是如此。

<!-- en: 08969cb260 -->
### `E0006`：方法有歧义

两个重载同样适用于这次调用，谁也不比谁更具体。常见原因是参数的静态类型（例如 `null` 或共同的父类型）同时符合多个互不相关的参数类型。

```onion
class A {}
class B {}
class Test {
public:
  static def foo(x: A): Int = 1
  static def foo(x: B): Int = 2
  static def main(args: String[]): Int {
    foo(null)   // E0006: applicable to both foo(A) and foo(B)
    return 0
  }
}
```

修正：用类型转换指定重载（`foo(null as A)`），或者重命名、合并其中一个重载，使候选只剩一个。

<!-- en: f878bac269 -->
### `E0011`：全局变量重复定义

两个顶层的 `var`/`val` 声明同名，不论有没有 `static` 之类的修饰符。

```onion
static var x: Int = 1
static var x: Int = 2   // E0011: x already defined
```

<!-- en: a54b867d99 -->
### `E0012`：函数重复定义

两个顶层 `def` 函数的名字和参数类型都相同。参数类型不同的重载仍然可以。

```onion
def foo(x: Int): Int { return x }
def foo(x: Int): Int { return x + 1 }   // E0012: foo(Int) already defined

def bar(x: Int): Int { return x }
def bar(x: String): String { return x }   // fine: different parameter types
```

<!-- en: bd86b73700 -->
### `E0013`：方法不可访问

从看不到它的类里调用了 `private`（或可见性不足的）方法、构造函数或静态方法。

```onion
class C {
private:
  static def s(): Int = 1
}
def main(args: String[]): void { IO::println(C::s()) }   // E0013
```

`internal` 方法只能在它的模块里调用；没有访问修饰符的 Java 方法只能从与其包同名的模块里调用。从其他地方调用都是 E0013。

<!-- en: 63f2415443 -->
### `E0014`：字段不可访问

从声明字段的类之外读写了非公开的字段。

```onion
class Plain {
  var value: String
public:
  def this(v: String) { value = v }
}
val p = new Plain("orig")
p.value = "changed"   // E0014: value is not public
```

<!-- en: 2aab41ba18 -->
### `E0015`：类不可访问

在一个值上选取成员，而它的静态类型是另一个模块声明的 `internal` 类。可见性以模块为单位：`internal` 类只在声明它的模块（类名前面用点分隔的前缀）内可见。

```onion
module pkg.a
internal class Hidden {
public:
  var n: Int
  def this { n = 1 }
}
```

```onion
module pkg.b
import { pkg.a.Hidden }
class UseIt {
public:
  static def main(args: String[]): Int {
    val h: Hidden = null
    return h.n   // E0015: Hidden is internal to pkg.a
  }
}
```

写出这种类的名字也是 E0015（`new Hidden()`、`val h: Hidden`），从另一个包写出非公开的 Java 类的名字也一样。

在最外层的外围类型之外写出 `private:` 区段中的嵌套类型，也会报告这个代码：

```onion
class Outer {
private:
  record Secret(n: Int)
}
val s = new Outer.Secret(1)   // E0015: Secret is private to Outer
```

<!-- en: eee40cc424 -->
### `E0016`：循环继承

类或接口的父类型链（`extends`/`conforms`）直接或经过中间类型绕回了自己。

```onion
class A extends B {
}
class B extends A {   // E0016: A -> B -> A cyclicity
}
```

修正：打破循环，其中一个不能再扩展另一个。

<!-- en: ac45a89506 -->
### `E0018`：非法继承

类或接口用 `extends`/`conforms` 指定了不允许的父类型：父类型是 `final`，或者接口的位置上写了类（或反过来），或者父类型是在别处编译的 `sealed` 类型。lambda 也不能实现 sealed 接口。

```onion
class A extends java.lang.String { public: def this {} }   // E0018: String is final
```

修正：扩展非 `final` 的类；`conforms` 只用于接口，`extends` 只用于类。

<!-- en: c3265b83e1 -->
### `E0019`：非法的方法调用

通过实例（`obj.m(...)` 或 `obj?.m(...)`）而不是类调用了 `static` 方法。

```onion
class A {
public:
  def this {}
  static def s(): Int = 1
}
class Test {
public:
  static def main(args: String[]): Int { return new A().s() }   // E0019
}
```

修正：通过类来调用，即 `A::s()`。

<!-- en: d20cdcdd83 -->
### `E0071`：在实例上使用静态调用

写了 `s::m()`，而 `s` 是局部变量，不是类型。这是 Java 和 Kotlin 用户在实例上使用 `::` 的习惯。编译器不会报告笼统的“找不到类型”，而是直接指出修正方法。

```onion
class Test {
public:
  static def main(args: String[]): void {
    val s: String = "hi"
    IO::println(s::length())   // E0071: s is a variable, not a type
  }
}
```

修正：调用实例方法用 `.`（`s.length()`）；`::` 只用于类型的静态成员。与局部变量同名的真实类型仍会正确解析，只有对变量使用 `::` 时才会报告。

<!-- en: d28529afef -->
### `E0091`：把类当作值使用

在需要值的地方使用了类名，通常是在 `.` 的前面。它与 `E0071` 正好相反。

```onion
static def main(args: String[]): void {
  IO::println(System.currentTimeMillis())   // E0091: System is a class, not a variable
}
```

修正：静态成员用 `::`（`System::currentTimeMillis()`）。`.` 用于实例的成员。

<!-- en: 910411e56c -->
### `E0092`：不能实例化基本类型

对基本类型（`Int`、`Long`、`Double`、`Boolean`、`Byte`、`Short`、`Char`、`Float`）使用了 `new`。

```onion
static def main(args: String[]): void {
  val d = new Double(1.5)   // E0092: Double is primitive, not a class
}
```

修正：直接写字面量（`val d = 1.5`）。需要对象的地方会自动装箱。包装类是 `JByte`、`JShort`、`JCharacter`、`JInteger`、`JLong`、`JFloat`、`JDouble` 和 `JBoolean`。

<!-- en: e2c59631e7 -->
### `E0020`：不能返回值

返回类型不是 `void` 的方法里出现了单独的 `return;`，或者在需要值的地方 `return` 了 `void` 类型的表达式。

```onion
class Test {
public:
  static def f(): Int { return }   // E0020: f must return an Int
  static def main(args: String[]): Int { return 0 }
}
```

修正：返回声明类型的值（`return 0`），或者把方法的返回类型改为 `void`。

<!-- en: 945c18c891 -->
### `E0021`：找不到构造函数

没有构造函数与参数匹配。编译器会列出可用的构造函数。

<!-- en: 8cd040d089 -->
### `E0022`：构造函数有歧义

两个构造函数重载同样适用于这个 `new` 调用。常见原因是参数的静态类型（例如 `null`）同时符合多个互不相关的参数类型。

```onion
class C {
public:
  def this(a: String) {}
  def this(b: StringBuilder) {}
}
class Test {
public:
  static def main(args: String[]): Int { val c = new C(null); return 0 }   // E0022
}
```

修正：用类型转换指定重载（`new C(null as String)`），或者修改、合并其中一个构造函数，使候选只剩一个。

<!-- en: a77751308b -->
### `E0023`：需要接口

在需要接口类型的位置写了非接口（例如类）类型。这种位置有 `forward` 委托字段的声明类型，以及 `{ ... }` 闭包字面量的目标类型。

```onion
class A {
  forward val x: String   // E0023: String is a class, not an interface
public:
  def this { x = "a" }
}
```

修正：把字段或目标声明为接口类型；如果不需要委托，就去掉 `forward`。

<!-- en: 6e193d5afd -->
### `E0037`：没有实现抽象方法

类没有实现它 `conforms` 的接口（或它 `extends` 的抽象类）声明的抽象方法，而类本身也没有声明为 `abstract`。

```onion
interface I { def m(): Int }
class A conforms I {   // E0037: A must implement m() or be declared abstract
public:
  def this {}
}
```

修正：实现缺少的方法，或者把类声明为 `abstract`。

<!-- en: 17173b592d -->
### `E0038`：不能实例化抽象类

`new` 的对象是声明为 `abstract` 的类，不论它自己有没有抽象方法。

```onion
abstract class Shape {
public:
  abstract def area(): Int
}
class Test {
public:
  static def main(args: String[]): Int {
    val s: Shape = new Shape();   // E0038: Shape is abstract
    return 0
  }
}
```

修正：改为实例化具体的子类。

<!-- en: 6ffe46f5a9 -->
### `E0039`：不能重写 final 方法

标有 `override` 的方法要重写的是父类声明为 `final` 的方法。

```onion
class A {
public:
  def this {}
  final def m(): Int = 1
}
class B extends A {
public:
  def this {}
  override def m(): Int = 2   // E0039: A.m is final
}
```

修正：去掉 `override`；如果确实需要重写，就去掉父类方法的 `final`。

<!-- en: 2cc5877bd4 -->
### `E0068`：找不到重写的目标

标有 `override` 的方法其实没有重写任何东西：它的父类和接口都没有声明同名（且签名相同）的方法。

```onion
class Base {
public:
  def helper(): Int { return 1; }
}
class Sub extends Base {
public:
  override def notInBase(): Int { return 2; }   // E0068: no such method on Base
}
```

修正：把方法的名字或签名改成与被重写的方法一致；如果它是新方法，就去掉 `override`。

<!-- en: 739ae71fad -->
### `E0072`：抽象方法有主体

显式声明为 `abstract` 的方法又有主体。`abstract` 和主体互相矛盾，所以编译器会拒绝它，而不是悄悄丢掉主体。

```onion
abstract class B {
public:
  abstract def foo(): Int { return 99 }   // E0072: abstract method cannot have a body
}
```

修正：想保留主体就去掉 `abstract`（成为具体方法），想保持抽象就去掉主体。接口的默认方法（有主体，没有 `abstract` 关键字）不受影响。

<!-- en: 125af1186a -->
### `E0040`：不能在基本类型上调用方法

方法调用的目标是 `void` 类型的表达式，通常是在没有返回值的调用后面直接接了另一个调用。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    IO::println("a").toString()   // E0040: println returns void
    return 0
  }
}
```

修正：把两个调用拆成单独的语句。

<!-- en: 100a2c6d31 -->
### `E0041`：无效的方法调用目标

方法调用（或 `[...]` 索引）的目标表达式的类型不能作为接收者，例如还没有解包的可空类类型（`T?`），或者没有具体上界的通配符类型。

```onion
class Box {
public:
  def this {}
}
class Test {
public:
  static def main(args: String[]): Int {
    val b: Box? = null;
    val v = b[0];   // E0041: Box? is not a valid method call target
    return 0
  }
}
```

修正：先排除 `null`（`if b != null { ... }`、`b ?: default`，或 `b?.method()`/`b?[...]`），让接收者具有确定的非空类型。

<!-- en: 87d02d73c4 -->
### `E0061`：`from re"..."` 或 `shape` 子句不支持的记录组件类型

把文本读成记录的子句遇到了它无法读取的组件类型。

```onion
record Inner(x: Int)
record R(a: String, b: Inner) from re"(\S+) (\S+)"   // E0061: Inner is not a supported component type
```

| 子句 | 它能读取的组件类型 |
|---|---|
| `from re"..."`, `shape name = re"..."`, `shape name = config` | `String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short`、`Byte`；枚举；`java.time` 的值；`BigDecimal`、`BigInteger`、`UUID`、`URI`；以及以上任何类型的 `T?` |
| `shape name = json`, `yaml`, `toml` | 与上面相同；自己带有这种 shape 的记录；以上类型的 `List[T]` 和 `Map[String, T]`；以及以上任何类型的 `T?` |

缺失的 `T?` 组件是 `null`。下面这些在任何子句中都是 E0061：键不是字符串的 `Map`、数组、`List[List[S]]`、`List[S?]`，以及没有 shape 的记录：

```onion
record Inner(x: Int)                                   // no json shape
record R(a: String, b: Inner) { shape doc = json }     // E0061: shape doc = json cannot read Inner
```

一个记录的所有 shape 读取相同的组件。因此带有 `List[String]` 的记录不能同时有正则 shape。消息会指出是哪个子句失败。

修正：使用表中的类型，或者给嵌套的记录加上它自己的 `shape doc = json`。

<!-- en: 060bb28f85 -->
### `E0062`：`derive!` 不支持的记录组件类型

`derive!(Json)` 和 `derive!(Yaml)` 读写只有一个值的组件：`String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short`、`Byte`、枚举、`java.time` 的值、`BigDecimal`、`BigInteger`、`UUID`、`URI`，以及以上任何类型的 `T?`。

```onion
record Inner(z: Int)
record Bad(a: String, b: Inner) derive!(Json)   // E0062: Inner cannot be serialized
```

`T?` 组件把缺失的键或 `null` 读作 `null`，写回时也写 `null`。类型错误的值仍会让整个记录失败：

```onion
record Person(name: String, nickname: String?) derive!(Json)
Person::fromJson("{\"name\": \"Ko\"}")                 // ok: nickname() is null
Person::fromJson("{\"name\": \"Ko\", \"nickname\": 5}") // null: nickname present as a number
```

修正：使用上面列出的类型。对于列表和嵌套的记录，用 `shape doc = json` 代替 `derive!`。

<!-- en: 9f1941d6d1 -->
### `E0063`：未知的 `derive!` 标记

`derive!(...)` 指定了编译器没有实现的格式。支持的标记是 `Json` 和 `Yaml`，可以单独使用，也可以一起写成 `derive!(Json, Yaml)`。

```onion
record U(a: String) derive!(Bogus)   // E0063: unknown derive! marker Bogus
```

修正：使用 `derive!(Json)`、`derive!(Yaml)` 或 `derive!(Json, Yaml)`，或者去掉这个子句。

<!-- en: 473176fc53 -->
### `E0086`：记录组件重复

一个记录的两个组件同名。

```onion
record R(a: Int, a: Int)   // E0086: duplicated record component a in R
```

修正：重命名其中一个。

<!-- en: 2378ff4fa3 -->
### `E0073`：不能直接遍历 Map

`foreach` 遍历数组或带有 `iterator()` 的对象；`Map` 两者都不是。

```onion
val m = ["a": 1]
foreach k: String in m { println(k) }   // E0073
```

用解构的写法遍历条目，或者选择一个视图：

```onion
foreach (k, v) in m { println(k + "=" + v) }
foreach k: String in m.keySet() { println(k) }
```

<!-- en: 530349b5f7 -->
### `E0076`：未知的 shape 格式

`shape name = <format>` 子句指定了编译器不认识的文档格式。猜测会得到一个什么也读不到的 shape，所以编译器报错，并列出支持的格式。

```onion
record Pt(x: Int, y: Int) {
  shape doc = xml      // E0076: supported formats are json, yaml, toml, config
}
```

如果要写内联模式，请写 `shape name = re"..."`。

<!-- en: bd1e29e83a -->
## 能力错误

`tool` 声明用 `requires { ... }` 子句划定边界。编译器推断整个主体的效果（包括经过普通函数间接产生的），并与声明对照。

<!-- en: 506f57cf61 -->
### `E0077`：tool 执行了没有声明的效果

主体执行了 `requires` 子句没有涵盖的效果。诊断会指出缺少的效果、被调用者和调用位置。

```onion
tool sneaky(src: String, dst: String): void
  requires { read(src) }
{
  Files::writeText(dst, Files::readText(src))   // E0077: performs `write` (writeText)
}
```

如果效果是由程序中更深处的函数执行的，消息会显示通向它的调用，例如 `calling app.Report.save -> onion.Files::writeText`。

修正：加上缺少的能力，即 `requires { read(src), write(dst) }`。

<!-- en: 426bd26ef8 -->
### `E0078`：声明了主体不可能用到的能力

`requires` 中的某个能力没有用到：主体里没有任何东西执行它。诚实的边界只列出实际会发生的事。

```onion
tool overclaim(src: String): String
  requires { read(src), net }   // E0078: `net` is unused
{
  return Files::readText(src)
}
```

修正：去掉没有用到的能力。

<!-- en: 124a0adf71 -->
### `E0079`：无效的能力条目

`requires` 的条目不是有效的能力：效果名未知，给不接受参数的效果写了参数，或者参数不是这个 tool 的参数名。

```onion
tool t(): Int requires { teleport } { return 0 }
  // E0079: `teleport` is not an effect

tool t2(x: String): Int requires { console(x) } { IO::println(x); return 0 }
  // E0079: `console` does not take a parameter argument

tool t3(src: String): String requires { read(nope) } { return Files::readText(src) }
  // E0079: `nope` does not name a parameter
```

效果的词汇是 `read write net exec env clock rand console unknown`；只有 `read`、`write`、`net` 和 `exec` 接受参数。

<!-- en: 9d132cf860 -->
## 空安全错误

<!-- en: 9cbdf1d028 -->
### `E0057`：类型参数可能为 null

单独的类型参数 `[T]` 可以用可空类型来实例化，所以没有空检查或非空上界时，不能直接访问它的成员。

```onion
class Box[T] {
public:
  def size(x: T): Int = x.toString().length()   // E0057
}
```

修正方法：
- 使用 `?.` / `?:` / `if x != null`。
- 声明非空上界：`class Box[T extends Object]`。

<!-- en: 8124d25ebf -->
### `E0070`：没有空检查就使用可空值

在不允许 `null` 的地方使用了可空类型（`T?`）的值，而且没有做空检查。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String? = "abc"
    return x.length   // E0070: x may be null
  }
}
```

用以下任一方法修正：

- 用 `?.` 或 `?[` 安全地访问
- 用 `?:` 提供默认值
- 用 `!!` 断言它不为 null
- 先检查：`if x != null { ... }`

这个代码涵盖可空值的以下用法：

| 用法 | 示例 |
|---|---|
| 访问成员、索引 | `x.length`, `b[i]`, `b[i] = v` |
| 操作数 | `n + 1`, `-n`, `n++`, `n += 1` |
| 条件或 `match` 守卫 | 用 `Boolean?` 写 `if flag { }` |
| `foreach` 的集合、范围的边界、数组的大小 | `foreach x in xs { }`, `1..n`, `new Int[n]` |
| 解构 | `val (a, b) = p` |
| `match` 的值，除非有模式接受一切 | `s match { case "a" => 1 }` |
| `throw`，或 `try` 的资源 | `throw e`, `try (val r = res) { }` |
| 在类型不可空的地方赋值、初始化或返回 | `val s: String = name` |

`catch e: E?` 也是 E0070。捕获到的异常永远不会是 null，所以请去掉 `?`。

**顶层的 `var`：** 如果函数或 lambda 也会给这个变量赋值，空检查就不起作用。检查之后它可能又变成 `null`：

```onion
var s: String? = "hi"
def clear(): void { s = null }
if s != null {
  IO::println(s.length)   // E0070
}
```

先把它复制到 `val`（`val t = s`），再检查 `t`。

<!-- en: 3efb4700d6 -->
### `E0081`：tool 的参数无法从命令行读取

`tool` 的命令行来自它的参数，所以每个参数都必须能从命令行参数读取。

```onion
record P(x: Int)

tool takeRec(p: P): Int requires { console } { IO::println("" + p.x()); return 0 }
// E0081: parameter `p` has type P, which cannot be read from an argument.
//        Supported: String, Int, Long, Double, Float, Boolean, Short, Byte,
//        an enum of the same module, or a List of these.
```

`String[]` 同样是 E0081：请写 `List[String]`。没有默认值的列表会接收剩下的所有参数，所以必须是最后一个必需参数。有默认值时，它是可以重复的选项：

```onion
tool greet(names: List[String], titles: List[String] = []) requires { console } {
  foreach n in names { println("Hello, " + (titles + [n]).join(" ")) }
}
// $ onion greet.on ann bob --titles Dr.
```

<!-- en: 0fed4b0d9c -->
### `E0082`：tool 名重复

两个 `tool` 同名。函数重载没有问题，但命令行**只按名字**选择 tool，所以第二个永远无法调用，`--contract` 也会列出两个无法区分的同名 tool。

```onion
tool same(a: Int): Int requires { console } { IO::println("A"); return 0 }
tool same(b: String): Int requires { console } { IO::println("B"); return 0 }
// E0082: duplicate tool name `same`.
```

<!-- en: f0f707e8c3 -->
### `E0093`：两个参数对应同一个命令行标志

`def main` 自动 CLI 或 `tool` 的标志参数，既接受自己的名字，也接受 kebab-case 形式（`makeSample` 对应 `--makeSample` 和 `--make-sample`）。如果两个标志参数的写法相同，其中一个就永远无法设置，所以编译时会报告第二个。

```onion
def main(parseURL: Int = 1, parseUrl: Int = 2): void { IO::println(parseURL + parseUrl) }
// E0093: parameters `parseURL` and `parseUrl` of `main` would both answer to the
//        command-line flag `--parse-url`.
```

重命名其中一个。位置参数（没有默认值的参数）没有标志，不在检查范围内。

<!-- en: e855469fd9 -->
### `E0094`：`main` 的参数类型无法由自动 CLI 读取

顶层自动 CLI `main` 的参数类型不是支持的标量（`String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short`、`Byte`），不是同一模块的枚举，也不是由它们组成的 `List`。`String[]` 可以作为最后一个参数。

```onion
def main(name: String, count: Int = 3, opts: Map[String, String] = [:]): Int {
  return 0
}
// E0094: `main` cannot derive a command line: parameter `opts` has type
//        Map[String,String], which cannot be read from an argument.
```

请使用标量，或用 `List[String]` 收集末尾的参数（例如 `def main(cmd: String, files: List[String])`）。

可变参数（`files: String...`）也是 E0094：请写 `files: String[]`。`tool` 中同样的错误报告为 `E0081`。

<!-- en: bc27e069e1 -->
### `E0095` — `main` 的 `String[]` 或 `List` 参数位置不对

`String[]` 或没有默认值的 `List` 会接收剩下的所有参数。这里还有另一个参数需要值，或者 `String[]` 与选项并列。

```onion
def main(args: String[], flag: Boolean = false): void {
  IO::println("BODY RAN")
}
// E0095: `main` has a String[] or List parameter, `args`, that is not in a
//        supported position.
```

| 参数 | 可以放在哪里 |
|---|---|
| `args: String[]` | 单独使用，或放在必需参数之后的最后位置 |
| `files: List[String]` | 必需参数中的最后一个；旁边可以有选项 |
| `tags: List[String] = []` | 任何位置：它是可以重复的选项 |

把这个例子改成 `args: List[String]` 就能编译。

<!-- en: b00b3a1a24 -->
## try/catch 错误

<!-- en: d68ad4965a -->
### `E0083`：无法到达的 catch 子句

后面的 `catch` 子句的异常类型与前面某个子句相同，或是它的子类型，因此永远不会执行，因为前面的子句会先处理。

```onion
try {
  risky()
} catch e: RuntimeException {
  handle(e)
} catch e: IllegalArgumentException {
  // E0083: IllegalArgumentException is a RuntimeException, already caught above
}
```

把更具体的类型放在前面，或者去掉无法到达的子句。同一个多重捕获子句（`catch e: A | B`）里的各个类型不会互相检查。

<!-- en: d1efabd4d9 -->
## 扩展方法错误

<!-- en: 33b32a0268 -->
### `E0084`：扩展方法重复

一个 `extension` 块里有两个名字和参数类型都相同的方法。

```onion
extension Double {
  def pct(): String = "" + this
  def pct(): String = "" + this   // E0084: duplicated extension method pct() on Double
}
```

修正：删除或重命名其中一个。参数类型不同的方法是普通的重载。

<!-- en: bfa6cf332b -->
### `E0102`：同一接收者类型的 `extension` 块重复

一个文件里有两个接收者类型完全相同的 `extension` 块。

```onion
extension List[Int] { def foo(): Int = 1 }
extension List[Int] { def bar(): Int = 2 }   // E0102: an extension block for List[int] is already defined
```

修正：把方法放在一个块里。`extension List[Int]` 和 `extension List[String]` 是不同的类型，可以并存。

<!-- en: e5ecf3c965 -->
### `E0103`：对无法拆开的元素使用 `foreach (a, b)`

`foreach (a, b) in xs` 遍历 `Map`（或任何自带 `entrySet()` 的类）的条目。对于其他对象，它像 `val (a, b) = p` 那样拆开每个元素：记录、`Map.Entry`、`List` 或数组。其他类型的元素就是这个错误。

```onion
record P(x: Int, y: Int)
foreach (x, y) in [new P(1, 2), new P(3, 4)] { println(x + y) }   // 3, 7
foreach (a, b) in [1, 2, 3] { println(a) }                        // E0103: List[Int]
```

修正：给整个元素起一个名字。

```onion
foreach a in [1, 2, 3] { println(a) }
```

<!-- en: 4ded780655 -->
### `E0104`：重写改变了基本类型的返回类型

方法或记录组件的访问器用不同的返回类型重写了继承来的方法，而两个类型中有一个是基本类型。在 JVM 上这不算重写，所以通过父类型调用时会执行继承来的方法。

```onion
interface Shape { def area(): JInteger }
record Circle(area: Int) conforms Shape   // E0104: area(): Int cannot override Shape.area(): JInteger
```

修正：使用继承来的类型（`area: JInteger`），或者重命名组件或方法。

<!-- en: 1c11eaf1bd -->
### `E0105`：关闭契约时出现了契约子句

程序中有 `requires`、`ensures`、`invariant` 或 `history` 子句，却用 `--contracts off` 编译。悄悄忽略契约会造成误解，所以这是错误。

```onion
class Counter {
  var n: Int
public:
  def get(): Int ensures result == n { return n }   // E0105: contracts are off
}
```

修正：用 `--contracts check`（默认）编译，或者去掉这个子句。

<!-- en: fd5bfdefd8 -->
### `E0106`：契约不是纯的

契约表达式调用了会做 I/O、写内存，或效果推断无法担保的东西。契约陈述什么成立，不能改变任何东西。如果程序中的方法是纯的，就可以调用它。

```onion
import { java.util.* }
class A {
public:
  def f(xs: List[Int]): Int requires xs.add(1) { return 0 }   // E0106: List.add writes to memory
}
```

修正：调用纯方法（`xs.size`、`xs.get(0)`），或者把这些工作移出契约。

<!-- en: b0cd559f54 -->
### `E0107`：`old(...)` 的位置不对

`old(e)` 是进入方法时 `e` 的值。它只在 `ensures` 或 `history` 中有这个含义。`requires` 或 `invariant` 没有更早的状态可看。

```onion
class A {
  var n: Int
public:
  def f(): void requires old(n) > 0 { }   // E0107
}
```

修正：在 `requires` 中直接使用这个值，或者把条件移到 `ensures`。

在 lambda 里，即使在 `ensures` 或 `history` 中，`old(...)` 也是 E0107：方法把进入时的值保存在自己的栈帧里，lambda 读不到（`result` 和参数可以捕获，`old(...)` 不行）。请把这个值作为参数传进去：

```onion
def f(): void ensures ((o: Int) -> n >= o).call(old(n)) { n = n + 1 }
```

<!-- en: 88145b496c -->
### `E0108`：`history` 不是预序

`history` 关联同一个对象的两个状态。它必须是自反的（`h(a, a)` 成立）和传递的，这样逐次检查调用就等于检查了对象的整个生命周期。`n == old(n) + 1` 两者都不满足；`n > old(n)` 不是自反的。

```onion
class A {
  var n: Int
  history n == old(n) + 1   // E0108
  history n >= old(n)       // ok
}
```

修正：使用 `x >= old(x)`、`x <= old(x)` 或 `x == old(x)`。

<!-- en: 4d6f2af2be -->
### `E0109`：可能破坏 `history` 的写入

`history n >= old(n)` 表示 `n` 永不减小。让 `n` 变小的方法可能破坏它。当另一个方法增大 `n` 时，把 `n` 设为常量的方法也可能破坏它。

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def inc(): void requires n < 2147483647 { n = n + 1 }
}
class ResettableCounter extends Counter {
public:
  def reset(): void { n = 0 }   // E0109: inc raises n, so n can be above 0
}
```

修正：去掉这次写入，或者放宽 history。

- lambda 里的写入也算。
- 子类中的 history 也约束它继承的方法。请重写这样的方法，或者在父类中声明 history。
- 编译器无法判断写入是否保持 history 时，会给出警告 `W0024`。
- 通过另一个对象的写入（`o.n = 0`）是 `E0110`。

<!-- en: cc05e7944c -->
### `E0110`：对可变对象使用 `invariant` 或 `history`，或者通过另一个对象写入它的字段

子句只能写出基本类型、`String`、枚举或记录类型的字段。`List` 或其他对象可能在这个类不知情时改变。

```onion
class A {
  var items: java.util.List
  invariant items != null   // E0110
}
```

修正：使用这些类型的字段，或者调用读取该对象的纯方法。

子句写出的字段只能通过 `this` 写入（`n` 或 `this.n`）：

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def copyFrom(o: Counter): void { o.n = n }                      // E0110
  static def at(k: Int): Counter { val c = new Counter(); c.n = k; return c }   // E0110
}
```

修正：调用另一个对象的方法，或者在构造函数中设置值（`def this(k: Int) { n = k }`）。

<!-- en: a6a2b36498 -->
### `E0111`：在有 Java 父类的类上使用 `invariant` 或 `history`

Java 父类可能有改变状态的方法，编译器既无法证明也无法守护它们。请只扩展 `Object` 或 Onion 的类。

```onion
class A extends java.util.ArrayList[String] {
  invariant size >= 0   // E0111
}
```

<!-- en: 0df14b9433 -->
### `E0112`：代码运行时破坏了 history

求解器找到了一个状态，方法在该状态下会破坏 `history`，而从该状态运行编译后的代码也证实了这一点。对于 `history n >= old(n)`，`n = n + 1` 在 `n = 2147483647` 时会破坏它，因为 `n + 1` 会回绕成负数。

修正：加上排除该状态的 `invariant` 或 `requires`，或者放宽 history。运行时没有破坏的反例仍然是警告 `W0021`。

<!-- en: f355a3fad5 -->
### `E0113`：封闭谓词为假

返回 `Boolean` 并写有 `ensures result` 的 `static def` 或顶层 `def` 会在构建时运行。它必须返回 `true`。如果有参数，对每个样本值都必须如此。

```onion
def sums(): Boolean
  ensures result
  = 1 + 1 == 3   // E0113: false when the build runs it
```

修正：改正表达式，或者改正它检查的代码。

如果谓词会打印、做 I/O、调用效果未知的东西，或者运行超过 10 秒，构建就不会运行它，而是给出警告 `W0023`，指出效果所在的位置。运行能到达的一切都算在内：重写、静态初始化器，以及库会调用的 `toString` 等方法。

<!-- en: 6faa6b6a0a -->
### `E0114`：`Shape` 不能往返

每个 `onion.Shape` 都有一个契约：对于 shape 能打印的每个值，`parse(print(v))` 必须等于 `v`。构建时会对 shape 的值类型取样并检查。不能还原的值就是 E0114，消息会给出这个值以及用于重现的 `--contract-seed` / `--contract-samples`。

```onion
class FixedWidth conforms Shape[Person] {
public:
  // ... print pads `name` to 10 columns and does not cut it ...
  def printable(v: Person): Boolean =   // states the domain; the default admits every value
    v.name().length() <= 10 && v.name() == v.name().trim()
}
```

修正：重写 `printable`，说明 shape 能打印哪些值，或者修正 `print` / `parse`。`canPrint() == false` 的 shape 没有这个义务。值类型无法取样时是警告 `W0022`，不会悄悄通过。

<!-- en: 5d6c0701a7 -->
### `E0115`：用 `super` 调用抽象方法

`super.f()` 运行父类自己的主体。如果 `f` 在那里是抽象的，或者实现接口的抽象类没有实现它，就没有主体可以运行。没有这个错误时，调用能通过编译，却会抛出 `AbstractMethodError`。

```onion
abstract class Base {
public:
  abstract def f(): Int
}
class Child extends Base {
public:
  override def f(): Int = 2
  def g(): Int = super.f()   // E0115
}
```

修正：在 `this` 上调用重写后的方法（`f()`），或者给父类方法加上主体。

<!-- en: 9c1a85e213 -->
### `E0116`：同一方法有互不相关的接口默认实现

类遵循两个接口，它们都给同一个方法提供了主体，而两个接口之间没有扩展关系。JVM 无法选择，所以在有这个错误之前，调用能通过编译，却会抛出 `AbstractMethodError`。Java 也拒绝这样的类。

```onion
interface A { def g(): Int = 1 }
interface B { def g(): Int = 2 }
class C conforms A, B {   // E0116
public:
  def this {}
}
```

修正：在类中重写这个方法（`override def g(): Int = 1`）。从父类继承的方法也能解决问题，扩展了其他接口的那个接口中的默认实现也可以。

<!-- en: ab9821e3d9 -->
## 声明错误

<!-- en: f3e4cdb6aa -->
### `E0007`：局部变量重复

同一作用域中两次声明了同名的局部变量。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x = 1
    val x = 2   // E0007: x is already declared in this scope
    return 0
  }
}
```

修正：重命名其中一个变量，或者去掉多余的声明。

<!-- en: ca95c1581d -->
### `E0008`：类重复

两个顶层类（或接口、记录、枚举）同名。

```onion
class A { public: def this {} }
class A { public: def this {} }   // E0008: A is already declared
```

修正：重命名或删除其中一个声明。

<!-- en: 9ffbc65ab5 -->
### `E0009`：字段重复

一个类两次声明了同名的字段。

```onion
class A {
  var x: Int
  var x: Int   // E0009: x is already declared on A
public:
  def this {}
}
```

修正：去掉重复的字段，或者换一个名字。

<!-- en: f23ac022c7 -->
### `E0010`：方法重复

一个类有两个名字和参数类型都相同的方法。

```onion
class Test {
public:
  def m(): Int = 1
  def m(): Int = 2   // E0010: m() is already declared on Test
  static def main(args: String[]): Int { return 0 }
}
```

修正：重命名其中一个，或者使用不同的参数类型。

记录的组件已经有访问器，所以记录不能再定义同名的无参数方法：

```onion
record R(a: Int) {
public:
  def a(): Int = 42   // E0010: component a: Int already generates a(): Int
}
```

记录还有 `equals(Object)`、`hashCode()` 和 `toString()`。公开或受保护的实例方法会替换自动生成的方法。私有或 `static` 的方法则是 E0010：

```onion
record R(name: String) {
public:
  static def toString(): String = "s"   // E0010: clashes with the generated toString()
}
```

<!-- en: 8c4552d33a -->
### `E0025`：构造函数重复

一个类的两个构造函数参数类型相同，所以谁也不是另一个的有效重载。

```onion
class A {
public:
  def this(x: Int) {}
  def this(y: Int) {}   // E0025: this(Int) is already declared on A
}
```

修正：给其中一个使用不同的参数类型，或者去掉重复的。

<!-- en: c148f3113b -->
### `E0026`：生成的方法重复

`shape doc = json` 这样的子句会生成同名的方法，这里是 `doc()`。这个名字已经被组件的访问器或另一个子句占用。

```onion
record Point(x: Int, doc: String) {
  shape doc = json   // E0026
}
```

修正：重命名子句或组件。

<!-- en: efb4c3767e -->
### `E0029`：类型参数重复

同一个类、接口或方法的类型参数列表中，同一个名字出现了两次。

```onion
class Box[T, T] { public: def this {} }   // E0029: T is already declared
```

修正：给类型参数起不同的名字。

<!-- en: 662b63bee2 -->
### `E0051`：需要返回类型

顶层函数或扩展方法没有声明返回类型，编译器也无法推断。通常是因为函数递归调用自己，没有已确定类型的主体可供推断。

```onion
def f(n: Int) = f(n)   // E0051: f needs an explicit return type
def main(): void { }
```

修正：显式写出返回类型，例如 `def f(n: Int): Int = f(n)`。

<!-- en: f566943dbf -->
### `E0052`：lambda 参数必须指定类型

lambda 参数没有类型标注，而 lambda 所在的位置也没有给出可以推断参数类型的函数类型。

```onion
val f = (x) -> x + 1   // E0052: x's type can't be inferred here
def main(): void { }
```

修正：显式标注参数（`(x: Int) -> x + 1`），或者在目标类型已知的地方使用 lambda，例如直接传给参数声明为函数类型的方法。

<!-- en: 58e1e5abe8 -->
### `E0053`：类型别名循环

两个或更多 `type` 别名互相引用，解析其中任何一个都会无限递归。

```onion
type A = B
type B = A   // E0053: A -> B -> A
```

修正：让至少一个别名指向具体的类型，打破循环。

<!-- en: 0d11da177b -->
### `E0054`：类型别名重复

同一作用域中两次声明了同名的 `type` 别名。

```onion
type A = java.lang.String
type A = java.lang.Integer   // E0054: A is already declared
```

修正：重命名或删除其中一个声明。

<!-- en: b1e2d4b6dd -->
### `E0055`：函数需要主体

顶层函数声明时没有主体（既没有 `{ ... }`，也没有 `= expr`）。与类的方法不同，顶层函数不能是抽象的，所以必须有实现。

```onion
def f(): Int;   // E0055: f requires a body
def main(): void { }
```

修正：给函数加上主体。

<!-- en: 7a8cf9c07e -->
### `E0085`：静态方法没有主体

`static` 方法没有主体。它也不能是抽象的，因为静态方法永远不会被重写。

```onion
class LineFilter {
public:
  static def main(args: String[]): void
  // E0085: static method main must have a body
}
```

修正：加上主体，或者去掉 `static`，声明为抽象的实例方法。

<!-- en: 5f469477f0 -->
### `E0120`：非法的注解声明

`annotation` 声明要求了类文件无法保存的东西：其他类型的组件、不是组件类型字面量的默认值，或者未知的 `on` 或 `retention` 名字。

```onion
annotation Route(path: Object)            // E0120: a component cannot be an Object
annotation Retry(times: Int = "three")    // E0120: the default is not an Int
```

修正：使用基本类型、`String`、`Class`、枚举、注解或它们的数组，并用该类型的字面量作为默认值。

<!-- en: fb56dad59e -->
### `E0096`：私有的抽象方法

抽象方法（没有主体的 `def`）是私有的。写在任何 `public:`/`protected:` 区段之前的成员是私有的，`private:` 下面的也是。私有方法不能重写，所以没有子类能实现它。JVM 拒绝 `ACC_PRIVATE|ACC_ABSTRACT` 这个组合。

```onion
abstract class Shape {
  abstract def area(): Double
  // E0096: abstract method area cannot be private ...
}
```

修正：在 `public:` 或 `protected:` 下声明它。

<!-- en: 6aa09c0bb3 -->
### `E0097`：同一（trait，类型）的 `instance` 重复

两个 `instance` 声明为同一个类型提供了同一个 trait。

```onion
trait Numeric[T] { def zero(): T }
instance Numeric[Integer] { def zero(): Integer = 0 }
instance Numeric[Integer] { def zero(): Integer = 1 }
// E0097: instance Numeric[Integer] is already defined ...
```

修正：去掉其中一个，或者合并。基本类型和它的装箱类型（`Int` 和 `Integer`）算作同一个类型。

<!-- en: 5ac0e0255f -->
### `E0098`：ADT 枚举混用了共享参数和 `case`

带 `case` 的枚举又有自己的参数。在这种枚举中，每个 case 声明自己的字段。

```onion
enum Mixed(tag: String) {
  case A(x: Int)
  case B
}
// E0098: enum Mixed mixes shared parameters with `case` cases ...
```

修正：把共享的数据移到各个 case 里，或者去掉 `case` 关键字（`enum Mixed(tag: String) { A("a"), B("b") }`）。

<!-- en: 4f100b179e -->
### `E0121`：`case` 枚举的主体中有字段或构造函数

带 `case` 的枚举的主体声明了 `val`、`var` 或 `def this`。这种枚举会变成 sealed 接口，只能包含方法。以前这个成员会被悄悄丢掉，不报错。

```onion
enum Shape {
  case Circle(radius: Double)
  case Origin
public:
  static val PI: Double = 3.14
}
// E0121: enum Shape has `case` cases, so its body can declare only methods ...
```

修正：把常量改为 `static def`（`static def pi(): Double = 3.14`），把每个 case 的数据放在 case 自己里面。

<!-- en: 60272777b2 -->
### `E0122`：枚举不能有的 shape 子句

带 `case` 的枚举可以有 `json` shape。键 `type` 保存 case 的名字。以下情况无法这样表达：

- 其他格式，例如 `shape doc = yaml` 或 `shape line = re"..."`
- 没有 `case` 的枚举
- 带类型参数的枚举
- case 中有名为 `type` 的字段

```onion
enum Event {
  shape doc = yaml
  case Closed(reason: String)
}
// E0122: enum Event can only have a json shape ...
```

修正：写 `shape doc = json`。对于只有常量的枚举，读取 `String` 并使用 `Color::valueOf(name)`。把名为 `type` 的字段改名。

<!-- en: 2e83a4d051 -->
### `E0123`：用法与语法不匹配

用法的某些部分语法类型不对，或形式不对。

```onion
import syntax { timing.* }

val a = "3"s                 // E0123: expected Expr[Int] here, but this is Literal[String]
retry!(3 time) { poll() }    // E0123: expected "times" here, but this is `time`
```

修正：按消息显示的形式来写。参见[宏](../guide/macros.md)。

<!-- en: bdc843681e -->
### `E0124`：语法没有导入

`1s` 或 `retry!(...)` 这样的用法没有导入对应的语法，或者写在定义它的文件里。

```onion
println(1s)
// E0124: `s` is not imported. Add this line after `module`: import syntax { timing.seconds }
```

修正：加上 `import syntax` 一行。语法要定义在与使用处不同的文件里。

<!-- en: 87417a6960 -->
### `E0125`：错误的 `import syntax`

`import syntax` 指定了不存在的模块或语法，或者两个导入提供了同样的形式。

```onion
import syntax { timing.*; other.* }

val t = 1s    // E0125: `s` could be timing.seconds or other.sec
```

修正：按名字导入其中一个。按名字的导入优先于 `.*`。

<!-- en: d072237a41 -->
### `E0126`：无法工作的语法定义

模式无法读取，或者模板会影响使用处周围的代码。

```onion
module lib

syntax(days) n:Expr[Int] "d" : Int = n                 // E0126: `3d` is already a Double
syntax(now)[T] now!() body:Block[T] : T = { return body }  // E0126: a template cannot use `return`
```

修正：按消息的提示修改。规则列在[宏](../guide/macros.md#rules-for-a-definition)中。

<!-- en: a89eddaeab -->
### `E0127`：用法被语法拒绝

定义用自己的消息拒绝了这种用法，消息由 `error("...")` 写出。

```onion
within!(3) { poll() }    // E0127: write 3s or 500ms (from syntax timing.within)
```

修正：按消息说的做。

<!-- en: ba259976ac -->
### `E0128`：接口方法的实现不是公开的

实现接口方法的方法是 `protected` 或 `internal` 的。通过接口的调用无法到达它。

```onion
interface Greeter { def greet(): String }
class Impl conforms Greeter {
public:
  def this {}
protected:
  def greet(): String = "hi"   // E0128: greet() implements a method of Greeter, so it must be public
}
```

修正：把方法移到 `public:` 区段，或者去掉 `internal`。如果每个具体子类都用公开的方法重写它，抽象类可以保留它。

<!-- en: 9ba45f8e94 -->
### `E0129`：用作值的 `match` 没有默认分支

`match` 的结果被使用（赋值、返回或传递），却没有 `case _ =>`。如果没有 case 匹配，就没有值。

```onion
val r: String = v match { case 1 => "a" }   // E0129
```

修正：加上 `case _ => ...`。对 sealed 类型列出了所有 case 的 `match` 不需要它（否则是 E0042）。

查看组件内容的记录模式只涵盖它接受的值。消息会指出一个遗漏的情况：

```onion
record Flags(a: Boolean, b: Boolean)

val n: Int = flags match {     // E0129: not covered: Flags(false, _)
  case Flags(true, _) => 1
}
```

<!-- en: e463b90a6f -->
### `E0130`：字段没有值

构造函数可能在没有给字段赋值的情况下结束。之后读取它会得到 `null`，对于 `val` 也可能得到 `0`。

```onion
class User {
  val name: String        // E0130 when a constructor does not set it
  var nickname: String?   // fine: null is a value of String?
  var visits: Int         // fine: starts at 0
public:
  def this(name: String) {
    if name != "" { this.name = name }   // not set when name is ""
  }
}
```

检查涵盖每个 `val`，以及类型不允许 `null` 的每个 `var`。`static` 字段需要在声明处给出值。

用以下任一方法修正：

- 在声明处给出值：`var name: String = ""`。
- 在每个构造函数的每条路径上设置字段。抛出异常的路径不算。
- 如果 `null` 确实是字段的一种值，就把类型声明为 `T?`。

<!-- en: fbd5976025 -->
### `E0099`：同质枚举带有类型参数

同质枚举（没有 `case`）声明了类型参数。它会编译成 `java.lang.Enum`，而 JVM 不允许它是泛型的。只有 ADT 枚举（带 `case`，会变成 sealed 接口加记录）才能是泛型的。

```onion
enum Color[T] { RED, GREEN }
// E0099: enum Color cannot take type parameters ...
```

修正：去掉类型参数；如果每个 case 确实需要自己的类型参数，就改成 ADT（`case`）枚举。

<!-- en: 1f468a4d41 -->
### `E0100`：一个 `case` 中的多个选项绑定了名字

`case` 用 `|` 分隔模式，而其中一个绑定了名字：类型模式、解构模式、正则模式，或者单纯的名字。如果匹配的是另一个选项，这个名字就没有值。

```onion
enum Shape { case Circle(radius: Double); case Square(side: Double); case Triangle(base: Double, height: Double) }
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square | t: Triangle => false   // E0100: only Triangle's binding survives
    case _ => false
  }
}
isRound(new Square(2.0))   // would throw: class Square cannot be cast to class Triangle
```

修正：为每个选项各写一个 `case`：

```onion
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square => false
    case t: Triangle => false
  }
}
```

单纯的值（`case 1 | 2 | 3 =>`）没有问题。

<!-- en: ff76f126c4 -->
### `E0101`：lambda 的参数个数不对

lambda 的参数个数与所需的函数类型不同。消息会给出两个个数和所需的类型。

```onion
val m = ["a": 1, "b": 2]
m.filter { e -> e.getValue() > 0 }      // E0101: Map's filter takes (key, value)
[1, 2].fold(0) { acc -> acc }           // E0101: fold's function takes (acc, element)
```

修正：按函数类型接受的参数来写 lambda，即 `m.filter { k, v -> v > 0 }`、`[1, 2].fold(0) { acc, x -> acc + x }`。

<!-- en: fe5818d017 -->
### `E0069`：局部 val 需要初始值

局部 `val` 声明时没有初始值（没有 `= expr`）。与 `var` 不同，`val` 之后不能再赋值，所以没有初始值的 `val` 只能读到 JVM 的零值，这是 bug，不是值。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String   // E0069: x is never initialized
    IO::println(x)
    return 0
  }
}
```

修正：在声明处给出初始值（`val x: String = ...`），如果确实需要稍后赋值，就用 `var`。在构造函数中初始化的 `val` 字段不受影响。

<!-- en: a1d1642401 -->
## 构造函数错误

<!-- en: 99d650a73b -->
### `E0087`：次构造函数必须委托给主构造函数

类有主构造函数（参数列表，或 `extends` 上的参数），而其中的 `def this` 没有委托给它。只有主构造函数会调用父类并保存 `val`/`var` 参数。

```onion
class Point(val x: Int, val y: Int) {
public:
  def this(x: Int) { }   // E0087: must delegate — write `: this(x, 0)`
}
```

修正：加上委托：`def this(x: Int) : this(x, 0) { }`。

允许有一个无参的 `def this { ... }`。它在字段设置之后运行；写第二个就是 E0087。

<!-- en: f19b908d54 -->
### `E0088`：构造函数委托循环

两个或更多构造函数循环委托，没有任何路径能到达调用父类的构造函数。执行 `new` 时会是 `StackOverflowError`。

```onion
class C {
public:
  def this(a: Int) : this("s") { }   // E0088
  def this(s: String) : this(1) { }
}
```

修正：让循环中的一个构造函数不再委托（如果类有主构造函数，就委托给它）。

<!-- en: 37275f48d7 -->
### `E0089`：记录或枚举的主体中有构造函数

记录或枚举只有一个构造函数，由组件列表或参数列表生成。主体不能再声明另一个。

```onion
record R(a: Int, b: Int) {
public:
  def this(a: Int) { }   // E0089
}
```

修正：使用静态工厂方法（`static def of(a: Int): R = new R(a, 0)`）。要检查记录的组件，可以写一个没有参数也没有 `return` 的 `def this { ... }`。

<!-- en: d18f2f6611 -->
### `E0090`：在构造函数委托之前使用 `this`

`: this(...)` 或 `extends B(...)` 的参数使用了 `this` 或字段。这时对象还不存在。

```onion
class F(val x: Int) {
public:
  var seed: Int = 3
  def this : this(seed) { }   // E0090: `seed` is a field of the not-yet-built object
}
```

修正：传入参数或常量。那里的 lambda 可以使用 `this`，因为它稍后才运行。

<!-- en: 1c587532f1 -->
## 控制流错误

<!-- en: 8b356543ec -->
### `E0048`：循环外的 break

`break`（无论有没有标签）出现在任何循环之外。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    break   // E0048: no enclosing loop
    return 0
  }
}
```

修正：只在 `while`、`for` 或 `foreach` 循环里使用 `break`。

<!-- en: 2f5b35350f -->
### `E0049`：循环外的 continue

`continue`（无论有没有标签）出现在任何循环之外。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    continue   // E0049: no enclosing loop
    return 0
  }
}
```

修正：只在 `while`、`for` 或 `foreach` 循环里使用 `continue`。

<!-- en: 4ea1d1bd5b -->
### `E0050`：静态上下文中没有当前实例

在没有接收者实例的 `static` 方法里使用了 `this`。

```onion
class Test {
public:
  static def s(): Int { return this.hashCode() }   // E0050: s is static
  static def main(args: String[]): Int { return 0 }
}
```

修正：去掉 `static`，或者把实例作为参数显式传入。

`extension` 方法里的 `super` 也是 E0050，但有自己的消息：接收者是 `this`，所以请在它上面调用方法。

<!-- en: 6545da5cd9 -->
### `E0117`：`self` 已废弃

`self` 曾是 `this` 的另一种写法。它已经废弃（RFC #2788），所以每个 `self` 都是这个错误。一个文件里的所有 `self` 会一次全部报告。在静态代码中，E0117 取代 E0050。

```onion
class Counter {
  var n: Int
public:
  def this { self.n = 0 }   // E0117: write this.n
}
```

修正：写 `this`。`onion migrate <path>` 会改写你指定的文件中的每个 `self`，包括字符串里 `#{...}` 中的。

<!-- en: 346985323d -->
### `E0118`：do 块的步骤不是该 monad 的值

在 `do[M]` 块中，每个 `x <- e` 的右边和每条单独的语句都必须是 `M` 的值。无论步骤是什么类型，代码都相同（以前 `void` 的步骤是 E0040，其他类型是 E0005）。

```onion
val r = do[Option] { x <- 42; yield x }   // E0118: 42 is an Int, not an Option
val s = do[Option] { x <- [1, 2]; yield x } // E0118: a List is another monad, not an Option
```

另一个 monad 的步骤也是 E0118：每个 `do` 块只在一个 monad 中工作。

修正：把值包装起来（`x <- Option::some(42)`），或者在块外用 `val` 绑定普通的值。副作用放在 `yield` 块里：`yield { println(".."); x }`。

<!-- en: c83cdcd676 -->
### `E0119`：`sum` 需要元素类型的 `Numeric` 实例

`sum` 适用于元素类型有 `Numeric` 实例的列表：`Int`、`Long`、`Double`、`Float`、`BigInteger` 和 `BigDecimal`。其他元素类型（`Short`、`Number`、用户类型）是 E0119。以前的消息说找不到名为 `instance` 的类型。

```onion
val xs: List[Short] = [1 as Short]
xs.sum()   // E0119: sum needs a Numeric instance for Short
```

修正：用 `xs.sumBy { x -> x.doubleValue() }` 得到 `Double` 总和，或者在 `import { onion.typeclass.Numeric }` 之后声明 `instance Numeric[Short] { ... }`。

<!-- en: 4e7aefe4e0 -->
### `E0058`：找不到标签

带标签的 `break`/`continue` 指定的标签不属于任何外围循环。

```onion
class Test {
public:
  static def main(args: String[]): void {
    foreach i: Int in 0..3 {
      break nosuch   // E0058: no enclosing loop labeled nosuch
    }
  }
}
```

修正：给目标循环加上标签（`outer: foreach ... { break outer }`），或者改正标签的拼写。

<!-- en: 166a136a77 -->
## 模式匹配错误

<!-- en: 53afec7fee -->
### `E0042`：模式匹配不完整

对 sealed 类型的 `match` 没有涵盖所有情况。

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape

shape match {
  case Circle(r) => println("circle")
  // missing Rect case → E0042
}
```

<!-- en: 00f71d3d40 -->
### `E0043`：未知的命名参数

调用时用 `name = value` 写的参数名，与解析到的方法、构造函数或函数的任何参数都不匹配。

```onion
class T {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, nope = 2) }   // E0043: f has no parameter named nope
}
```

修正：对照目标的声明，检查参数名的拼写。

<!-- en: 31235725fc -->
### `E0044`：参数重复

一次调用中同一个参数绑定了两次，例如命名参数重复了同一调用中前面已经用过的名字。

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, x = 2) }   // E0044: x is already bound
}
```

修正：去掉重复的绑定。

<!-- en: eca6d47e80 -->
### `E0045`：命名参数之后出现位置参数

调用在命名参数后面又写了位置参数。一旦开始给参数命名，之后的每个参数都必须命名，否则无法确定位置参数对应哪一个。

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, 2) }   // E0045: 2 comes after a named argument
}
```

修正：给剩下的参数都加上名字，或者把位置参数移到前面。

<!-- en: 82b28f7ae2 -->
### `E0046`：解构模式的绑定个数不对

解构的 `val`/`var (a, b, ...)` 声明（或嵌套的解构模式）写出的变量个数与记录的组件个数不同。

```onion
record Point(x: Int, y: Int)
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b, c) = new Point(1, 2)   // E0046: Point has 2 fields, 3 bindings given
    return 0
  }
}
```

修正：让绑定的个数与记录的组件个数一致。

<!-- en: cfe613d755 -->
### `E0047`：不是记录类型

对类型不是记录的值使用了解构的 `val`/`var (a, b, ...) = expr`，没有可以按位置绑定的组件。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b) = "not a record"   // E0047: String is not a record type
    return 0
  }
}
```

修正：解构记录的值，或者用普通的 `val`/`var` 绑定整个值。

<!-- en: 642ae5ef31 -->
### `E0059`：无效的正则字面量

`re"..."` 字面量（单独使用、在 `match case` 中，或在 `from re"..."` 子句中）不是正确的正则表达式。编译时就会验证，所以错误的模式不会等到运行时才抛出 `PatternSyntaxException`。

```onion
val p = re"(unclosed"   // E0059: invalid regular expression literal
```

修正：改正模式。

<!-- en: ccfba498e0 -->
### `E0131`：无效的时长字面量

`duration"..."` 字面量的文本不是时长。

```onion
val limit = duration"5 minutes"   // E0131
```

修正：用单位 `w`、`d`、`h`、`m`、`s` 和 `ms` 书写数字，从大到小：`duration"5m"`、`duration"1h30m"`。

<!-- en: eb89a48646 -->
### `E0060`：正则捕获组与绑定的个数不匹配

`case re"..." (b1, b2, ...)` 模式（或 `record ... from re"..."` 子句）写出的绑定或组件个数与模式的捕获组个数不同。

```onion
"x" match {
  case re"(\d+)-(\d+)" (a) => a   // E0060: pattern has 2 groups, 1 binding given
  case _ => "no"
}
```

修正：让绑定（或记录组件）的个数与模式的捕获组个数一致。

<!-- en: c5e26879b8 -->
## 解析器错误

解析器错误没有 `E` 代码，它们报告遇到的记号和期望的记号。

```
Test.on:2:10: Syntax error. Encountered "{", but expecting ";"
```

<!-- en: 4bd6ecef53 -->
## 警告

与 `E` 代码不同，`W` 代码默认不会让编译失败（`--warn error` 会把它们变成错误），并且可以用 `--Wno` 单独关闭（每个代码的 `--Wno` 名字见[编译器工具](../tools/compiler.md#-wno-codes)）。

标有 **(reserved)**（保留）的代码已经声明，也可以用 `--Wno` 指定，但还没有任何编译阶段会报告它，所以它不会出现在构建日志里。

| 代码 | 含义 |
|------|---------|
| `W0001` | 未使用的变量 |
| `W0002` | 未使用的导入（保留） |
| `W0003` | 无法到达的代码 |
| `W0004` | 已弃用的功能（保留） |
| `W0005` | 变量遮蔽 |
| `W0006` | 未使用的参数 |
| `W0007` | 空代码块（保留） |
| `W0008` | 多余的类型转换（保留） |
| `W0009` | 可能的空引用（保留） |
| `W0010` | 不必要的类型转换（保留） |
| `W0011` | 未检查的转换：`e as D` 的运行时检查无法验证 D 的类型参数（`o as List[String]`）或类型变量 D（`o as T`）。向上转换、参数全为 `Object`，以及参数可由来源得出的向下转换（`ls as ArrayList[String]`）不会警告 |
| `W0012` | 把 null 赋给不可空的类型 |
| `W0013` | 可疑的字符串插值语法 |
| `W0014` | 因为定义了 main，顶层语句被忽略 |
| `W0015` | 装箱的平台值被隐式拆箱成非空基本类型 |
| `W0016` | 有 `@TailRecursive` 注解，但该方法或它的相互递归组无法优化 |
| `W0017` | 库 jar 的 `META-INF/onion/effect-table.txt` 格式错误，被整体忽略（报告 jar 和行号） |
| `W0018` | 库 jar 的效果表写了 jar 之外的类，这些条目被忽略 |
| `W0019` | 不可变构建器方法（`Http.Request.header` 等）的结果作为语句被丢弃，所以这次调用什么也不做。对 `String`、`List`、`java.time` 的值或 `BigDecimal` 的修改副本也是如此：`xs.sort()` 和 `s.trim()` 不会改变 `xs` 和 `s` |
| `W0020` | `extension` 方法的名字和参数个数与已有成员（自己的或继承的）完全相同；已有成员总是优先，所以扩展方法永远不会被调用 |
| `W0021` | 方法可能破坏 `history`：求解器找到了反例（只是警告，因为它可能依赖程序永远不会遇到的整数回绕） |
| `W0022` | 没有检查 Shape 的契约：它的值类型无法取样 |
| `W0023` | 构建没有运行某个契约谓词：它的效果超出了 `mutate`（会打印、做 I/O 或调用 `unknown` 的东西），或者没有在 10 秒内结束；也用于往返检查（`E0114`）会运行带有这种效果的代码、或没有及时结束的 `Shape` |
| `W0024` | 方法写入了 `history` 写出的字段，而没有检查能确定 history 是否仍然成立：字段不是 `Int`；求解器无法对方法主体建模；写入发生在 lambda 里；证明需要类的 `invariant`（编译时还没有任何东西能证明 invariant，所以构造函数可能破坏它）；或者 history 不是 `x >= old(x)`、`x <= old(x)`、`x == old(x)` 的形式。这里的 history 没有任何保证 |
| `W0025` | 重写可能破坏它继承的契约：求解器找到了反例（只是警告，因为它可能依赖程序永远不会遇到的整数回绕） |
| `W0026` | `--contracts runtime` 在运行时不强制执行某个契约子句，并给出原因（用警告说明，没有守护的子句绝不会悄无声息） |
| `W0027` | 方法的契约是被信任的，没有经过验证（`@Trusted`）：不检查它的主体，调用者依赖它；每次使用都会列出 |
| `W0028` | 方法可能破坏它的 `ensures`：求解器找到了让主体结束时子句为假的值 |
| `W0030` | 没有 `override` 的方法与继承来的具体方法只差 `?` 或装箱（`dec(k: Int?)` 与 `Base.dec(k: Int)`，或反过来），所以它是单独的重载，通过基类型调用会运行基类的方法。重写必须与基类的参数类型完全一致：加上 `override` 并使用那些类型（`override def dec(k: Int)`），或者重命名方法，保留为单独的方法 |
| `W0031` | 通配符导入（`import { totally.nonexistent.pkg.* }`）的包在 JDK、classpath 和源代码中都没有任何类。请检查拼写，或者把 jar 加入 classpath。 |
| `W0032` | 不再报告。现在，无论程序从哪个文件启动，读取顶层 `val` 的类都会看到它已经设置好。 |
| `W0033` | 在类型的位置把函数类型写成了 `Function1[A, B]`（或 `Function0[R]`、`Function2[A, B, R]` 等）。它与 `A -> B`、`() -> R`、`(A, B) -> R` 是同一个类型，请写箭头形式。`onion migrate` 会改写所有位置。带限定名的 `onion.Function1[...]` 和 `import` 中的不会报告。 |
| `W0034` | `String` 的 `split` 接受正则表达式，而这里给它的是一个特殊字符：`path.split(".")` 得不到任何部分，`split("\|")` 会在任意两个字母之间切开。要在该字符本身处切分，请写 `path.split(re"\.")`，它给出的也是 `List`。 |

<!-- en: bf2566f419 -->
## 所有诊断代码

上面各节用示例说明了最容易遇到的代码。下表列出所有 `E` 和 `I` 代码，所以构建日志中出现的代码总能在这里查到。`W` 代码见上面的[警告](#warnings)。

| 代码 | 含义 |
|------|---------|
| `I0000` | 编译器内部错误：编译器的 bug，不是你的程序的问题 |
| `E0000` | 需要类型 …，却使用了类型 … |
| `E0001` | 运算符 … 不适用于类型 … |
| `E0002` | 找不到变量 |
| `E0003` | 找不到类 |
| `E0004` | 找不到字段 ….… |
| `E0005` | 找不到适用于 ….…(…) 的方法 |
| `E0006` | 方法有歧义 |
| `E0007` | 局部变量 … 重复定义 |
| `E0008` | 类 … 重复定义 |
| `E0009` | 字段 ….… 重复定义 |
| `E0010` | 方法 ….…(…) 重复定义 |
| `E0011` | 全局变量 … 重复定义 |
| `E0012` | 函数 …(…) 重复定义 |
| `E0013` | 不能从类 … 访问方法 ….…(…) |
| `E0014` | 不能从类 … 访问字段 ….… |
| `E0015` | 类 … 不能从类 … 访问 |
| `E0016` | 包含 … 的继承关系存在循环 |
| `E0018` | 类 … 的继承非法：… |
| `E0019` | 不能调用方法 ….… |
| `E0020` | 这个方法不能返回值 |
| `E0021` | 找不到适用于 …(…) 的构造函数 |
| `E0022` | 构造函数有歧义 |
| `E0023` | 需要接口，却使用了类型 … |
| `E0025` | 构造函数 …(…) 重复定义 |
| `E0026` | 生成的方法 ….…(…) 重复定义 |
| `E0027` | 类型 … 无法装箱 |
| `E0028` | 需要左值 |
| `E0029` | 类型参数 … 重复定义 |
| `E0030` | 类型 … 不接受类型参数 |
| `E0031` | 类型 … 需要 … 个类型参数，却给出了 … 个 |
| `E0032` | 类型参数 … 必须是引用类型 |
| `E0033` | 方法 ….… 不接受类型参数 |
| `E0034` | 方法 ….… 需要 … 个类型参数，却给出了 … 个 |
| `E0035` | 擦除后的 JVM 签名冲突：….…… |
| `E0036` | 不能给 val … 赋值 |
| `E0037` | 类 … 必须实现抽象方法 …(…)，或者声明为 abstract |
| `E0038` | 不能实例化抽象类 … |
| `E0039` | 方法 …(…) 不能重写 … 中的 final 方法 |
| `E0040` | 不能在基本类型 … 上调用方法 … |
| `E0041` | 类型 … 不是有效的方法调用目标 |
| `E0042` | 模式匹配不完整 |
| `E0043` | 未知的参数名：… |
| `E0044` | 参数重复：… |
| `E0045` | 命名参数之后不允许出现位置参数 |
| `E0046` | 解构模式的绑定个数不对 |
| `E0047` | … 不是记录类型，或者不存在 |
| `E0048` | break 只能用在循环里 |
| `E0049` | continue 只能用在循环里 |
| `E0050` | 静态上下文中没有当前实例 |
| `E0051` | 方法 … 需要返回类型 |
| `E0052` | lambda 参数 … 必须指定类型 |
| `E0053` | 发现类型别名循环：… |
| `E0054` | 类型别名重复：… |
| `E0055` | 函数 … 需要主体 |
| `E0057` | 类型参数 … 的值可能为 null，不能直接访问 |
| `E0058` | 没有任何外围循环定义了标签 … |
| `E0059` | 无效的正则表达式字面量：… |
| `E0060` | 正则模式有 … 个捕获组，却给出了 … 个绑定 |
| `E0061` | 记录组件 … 的类型是 …，无法由 `…` 子句派生 |
| `E0062` | 记录组件 … 的类型是 …，derive! 无法序列化 |
| `E0063` | 未知的 derive! 标记 `…` |
| `E0066` | 不允许使用原始类型 …；请写出类型参数（例如 |
| `E0067` | 方法 … 可能到达主体末尾而没有返回 … |
| `E0068` | 方法 …(…) 标有 override，却没有重写 … 的父类或接口中的任何方法 |
| `E0069` | 局部 val … 必须在声明处初始化 |
| `E0070` | 类型 … 的值可能为 null，不能直接访问 |
| `E0071` | … 是变量，不是类型 |
| `E0072` | 抽象方法 … 不能有主体（主体会被悄悄忽略） |
| `E0073` | foreach 不能直接遍历 Map（…） |
| `E0076` | 未知的 shape 格式 `…` |
| `E0077` | tool `…` 在这里执行 `…`（调用 …），却没有声明它 |
| `E0078` | tool `…` 声明了能力 `…`，但主体中没有任何东西能执行它 |
| `E0079` | tool `…` 有无效的能力 `…`：… |
| `E0081` | tool 的参数无法从命令行转换 |
| `E0082` | tool 名 `…` 重复 |
| `E0083` | 针对 … 的 catch 子句永远无法到达：前面针对 … 的 catch 子句已经处理了它 |
| `E0084` | … 上的扩展方法 …(…) 重复 |
| `E0085` | 静态方法 … 必须有主体 |
| `E0086` | … 中的记录组件 … 重复 |
| `E0087` | 类 … 有主构造函数，所以每个 `def this` 都必须委托给它 |
| `E0088` | … 的构造函数委托永远到达不了调用父类的构造函数 |
| `E0089` | 记录或枚举不能声明 `def this`：… 已经有规范构造函数 |
| `E0090` | 在 … 的对象存在之前，构造函数的委托参数中使用了 `this` |
| `E0091` | … 是类，不是变量 |
| `E0092` | 不能用 `new` 实例化基本类型 … |
| `E0093` | `…` 的参数 `…` 和 `…` 会对应同一个命令行标志 `--…` |
| `E0094` | `main` 的参数 `…` 的类型是 …，无法从命令行参数读取 |
| `E0095` | `main` 的 String[] 或 List 参数 `…` 不在支持的位置 |
| `E0096` | 抽象方法 … 不能是私有的 |
| `E0097` | 实例 … 已经定义（每个（trait，类型）最多一个实例） |
| `E0098` | 枚举 … 混用了共享参数和 `case` |
| `E0099` | 枚举 … 不能有类型参数 |
| `E0100` | 这个 `case` 用 `,` 组合了多个类型、解构、正则或绑定模式 |
| `E0101` | 这个 lambda 接受 … 个参数，但所需的函数类型 … 接受 … 个 |
| `E0102` | 针对 … 的 extension 块已经定义（请把同一类型的方法合并到一个块里） |
| `E0103` | `foreach (a, b) in ...` 遍历 Map 的条目，或者拆开记录、条目、列表或数组类型的元素，但这里是 … |
| `E0104` | …(): … 不能重写 ….…(): …（只要有一个返回类型是基本类型，两者就必须相同） |
| `E0105` | `…` 子句是契约，而契约已关闭（请用 `--contracts check` 编译） |
| `E0106` | 这个契约调用了 …，它 …（契约不能做 I/O 或写内存） |
| `E0107` | `old(...)` 只能用在 `ensures` 或 `history` 中 |
| `E0108` | 这个 `history` 不是预序：… 不同时满足自反性和传递性 |
| `E0109` | 这次写入可能破坏 … 上的 history … |
| `E0110` | `invariant` 或 `history` 写出了保存可变对象的字段，或者这样的字段通过另一个对象写入 |
| `E0111` | 带有 `invariant` 或 `history` 的类扩展了 Java 类 |
| `E0112` | 从 … 运行时，这个方法破坏了 history … |
| `E0113` | 构建运行封闭谓词 … 时，它是 … |
| `E0114` | Shape … 违反了它的往返契约 |
| `E0115` | `super.…(...)` 调用了 … 的抽象方法 |
| `E0116` | 类 … 从 … 中的每一个都继承了默认的 …(…)，而它们之中没有一个重写其他的 |
| `E0117` | `self` 已废弃；请写 `this` |
| `E0118` | do 块中 `<-` 的右边（或语句）必须是该 monad 的值，但这里是 … |
| `E0119` | `sum` 需要元素类型的 `Numeric` 实例：Int、Long、Double、Float、BigInteger 和 BigDecimal 可以；其他类型请写 `xs.sumBy { x -> x.doubleValue() }` |
| `E0120` | 注解 …：未知的目标、未知的 retention、不允许的组件类型或默认值 |
| `E0121` | 枚举 … 带有 `case`，所以主体只能声明方法 |
| `E0122` | 枚举 … 只能有 json shape |
| `E0123` | 这里需要 …，但写的是 …。形式是：… |
| `E0124` | 没有导入 …；请加上 `import syntax { … }` |
| `E0125` | 没有这样的语法可以导入，或者 … 可能是 … 或 … |
| `E0126` | 语法定义：模式或模板无法工作 |
| `E0127` | 语法定义用 `error("...")` 给出的消息 |
| `E0128` | … 中的方法 …(…) 实现了接口 … 的方法，所以必须是公开的 |
| `E0129` | 这个 `match` 用作值，所以需要 `case _ =>` |
| `E0130` | 字段 … 没有值 |
| `E0131` | “…”不是时长 |

<!-- en: 73c9499ed9 -->
## 另请参阅

- [语言规范](specification.md)
- [标准库](stdlib.md)
