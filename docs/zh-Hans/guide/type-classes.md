<!-- en: 04553006dd -->
# 类型类

类型类为 Onion 提供*特设多态*：你可以按类型必须支持的操作来约束泛型，编译器会在每次调用时提供合适的实现。声明方式与 Rust 的 trait 相似，使用 `trait`、`instance` 和上下文界定 `[T: Trait]`。

<!-- en: 0115bf3540 -->
## 声明 trait

`trait` 描述针对类型参数的操作：

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
```

与接口一样，trait 可以有默认方法：

```onion
trait Greeter {
  def name(): String
  def greet(): String = "Hi " + name()
}
```

<!-- en: 9f695a7b96 -->
## 提供实例

`instance` 为具体类型实现 trait：

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def zero(): Integer = 0
  def plus(a: Integer, b: Integer): Integer = a + b
}
instance Numeric[Long] {
  def zero(): Long = 0L
  def plus(a: Long, b: Long): Long = a + b
}
```

**每个 `(trait, type)` 最多有一个实例**（一致性）。基本类型与其装箱形式是同一个类型，所以 `Numeric[Int]` 和 `Numeric[Integer]` 是同一个实例，两个都声明是错误。这条规则适用于整个程序：在另一个 `module` 或另一个文件中再写一个 `instance Numeric[Int]` 也是同样的错误（E0097）。

实例声明在以下位置时可以被找到：需要它的代码所在的模块、trait 的模块、类型的模块，或没有 `module` 行的文件。

<!-- en: 2584ee1414 -->
## 受约束的泛型

写 `[T: Numeric]` 可以要求 `T` 有 `Numeric` 实例。在主体中，通过 `Numeric[T]::method(...)` 调用 trait 的方法：

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def zero(): Integer = 0
  def plus(a: Integer, b: Integer): Integer = a + b
}
instance Numeric[Double] {
  def zero(): Double = 0.0
  def plus(a: Double, b: Double): Double = a + b
}

def sum[T: Numeric](xs: List[T]): T {
  var acc: T = Numeric[T]::zero()
  foreach x: T in xs { acc = Numeric[T]::plus(acc, x) }
  return acc
}

def main(args: String[]): void {
  println(sum([1, 2, 3, 4]))     // => 10
  println(sum([1.5, 2.5, 3.0]))  // => 7.0
}
```

编译器在每次调用时为推断出的 `T` 找到实例并替你传入，你不必写出它。对没有实例的类型调用受约束的函数是编译错误，而不是运行时失败。

上下文界定可以与 `extends` 上界结合，也可以使用多个：`[T extends Comparable[T]: Numeric]` 或 `[T: Numeric, U: Numeric]`。

<!-- en: c16344623f -->
## 直接访问具体类型的实例

在泛型之外也可以直接写 `Trait[ConcreteType]::method(...)`：

```onion
trait Numeric[T] {
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def plus(a: Integer, b: Integer): Integer = a + b
}

def main(args: String[]): void {
  println(Numeric[Integer]::plus(3, 4))  // => 7
}
```

<!-- en: b35da45612 -->
## 受约束的函数调用受约束的函数

受约束的函数可以用同一个抽象类型参数调用另一个受约束的函数，实例会自动传递：

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def zero(): Integer = 0
  def plus(a: Integer, b: Integer): Integer = a + b
}

def sum[T: Numeric](xs: List[T]): T {
  var acc: T = Numeric[T]::zero()
  foreach x: T in xs { acc = Numeric[T]::plus(acc, x) }
  return acc
}
def sumTwice[T: Numeric](xs: List[T]): T = Numeric[T]::plus(sum(xs), sum(xs))

def main(args: String[]): void {
  println(sumTwice([1, 2, 3]))  // => 12
}
```

<!-- en: 7fe042adf9 -->
## 内置的 `Numeric`

Onion 自带一个 trait：`onion.typeclass.Numeric[T]`，其中有 `zero`、`one`、`plus` 和 `times`。导入它之后，下列实例无需 `instance` 声明即可使用：

| 类型 | 实例 | 说明 |
|---|---|---|
| `Int`, `Long` | 精确 | 溢出时抛出 `ArithmeticException` |
| `Double`, `Float` | 浮点 | `Float` 以 float 精度相加 |
| `BigInteger`, `BigDecimal` | 任意精度 | `BigDecimal` 从不舍入 |

```onion
import { onion.typeclass.Numeric }

def total[T: Numeric](xs: List[T]): T {
  var acc = Numeric[T]::zero()
  foreach x in xs { acc = Numeric[T]::plus(acc, x) }
  return acc
}

def main(args: String[]): void {
  println(total([3, 4]))        // => 7, an Int
  println(total([1.5, 2.0]))    // => 3.5
}
```

- 对其他类型，请自己编写包含全部四个方法的 `instance Numeric[Short] { ... }`。
- 为表中的类型再声明一个实例（例如 `instance Numeric[Int]`）是 E0097。
- Java 代码可以从 `Numeric.forInt()`、`forLong()`、`forDouble()`、`forFloat()`、`forBigInteger()` 或 `forBigDecimal()` 取得实例。
- `Stats::sum` 尚未使用它（RFC #2760）。

<!-- en: 1811f71962 -->
## 自己的 trait

类型类不限于数字，可以定义你需要的任何 trait：

```onion
trait Eq[T] {
  def eq(a: T, b: T): Boolean
}
instance Eq[Integer] {
  def eq(a: Integer, b: Integer): Boolean = a == b
}

def allSame[T: Eq](xs: List[T]): Boolean {
  if xs.size() < 2 { return true }
  val head: T = xs.get(0)
  foreach x: T in xs {
    if !Eq[T]::eq(head, x) { return false }
  }
  return true
}

def main(args: String[]): void {
  println(allSame([7, 7, 7]))  // => true
  println(allSame([7, 8, 7]))  // => false
}
```

<!-- en: dfd359a4ec -->
## 目前的限制

第一个版本侧重于常见情况：

- 只有一个参数的 trait（`trait C[T]`）。
- 函数和方法上的上下文界定（`def f[T: C]`）；泛型*类*上的界定（`class Box[T: C]`）可以解析，但尚未强制执行。
- trait 的方法要用 `Trait[T]::method(...)` 明确调用；`value.method(...)` 形式的 UFCS 尚不可用。
- 实例针对具体类型（`instance Numeric[Integer]`），不能带类型参数（`instance Numeric[List[T]]`）。
- `Numeric` 是唯一的内置 trait；目前还没有内置的 `Eq`/`Ord`。
- 直接访问其他包中的 trait，例如内置 trait 的 `Numeric[Int]::zero()`，目前是 E0003（#2962）。请改为在受约束的函数中调用。
