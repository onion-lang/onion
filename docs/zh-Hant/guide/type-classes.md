<!-- en: 04553006dd -->
# 型別類別

型別類別為 Onion 帶來*特設多型*：您可以限制泛型的型別必須支援哪些操作，編譯器則在每次呼叫時提供正確的實作。宣告方式類似 Rust 的 trait，使用 `trait`、`instance` 與 `[T: Trait]` 上下文界限。

<!-- en: 0115bf3540 -->
## 宣告 trait

`trait` 描述針對一個型別參數的操作：

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
```

trait 可以有預設方法，就像介面一樣：

```onion
trait Greeter {
  def name(): String
  def greet(): String = "Hi " + name()
}
```

<!-- en: 9f695a7b96 -->
## 提供實例

`instance` 為具體型別實作一個 trait：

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

每個 `(trait, type)` 最多**只有一個實例**（一致性）。基本型別與裝箱形式是同一個型別，因此 `Numeric[Int]` 與 `Numeric[Integer]` 是同一個實例，兩者都宣告就是錯誤。這條規則適用於整個程式：在另一個 `module` 或另一個檔案中再寫一個 `instance Numeric[Int]`，也是同樣的錯誤（E0097）。

實例宣告在下列任一處時都能找到：需要它的程式碼所在的模組、trait 的模組、型別的模組，或沒有 `module` 行的檔案。

<!-- en: 2584ee1414 -->
## 受限的泛型

寫 `[T: Numeric]` 來要求 `T` 必須有 `Numeric` 實例。在主體中，透過 `Numeric[T]::method(...)` 呼叫 trait 的方法：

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

編譯器會在每次呼叫時為推斷出的 `T` 找到實例並替您傳入，您完全不必提到它。對沒有實例的型別呼叫受限函式，是編譯錯誤，而不是執行時的失敗。

上下文界限可以和 `extends` 上界併用，也可以寫多個：`[T extends Comparable[T]: Numeric]` 或 `[T: Numeric, U: Numeric]`。

<!-- en: c16344623f -->
## 直接存取具體型別的實例

`Trait[ConcreteType]::method(...)` 可以在泛型之外直接使用：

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
## 受限函式呼叫受限函式

受限函式可以用同一個抽象型別參數呼叫另一個受限函式，實例會自動轉交：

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
## 內建的 `Numeric`

Onion 內建一個 trait：`onion.typeclass.Numeric[T]`，具有 `zero`、`one`、`plus` 與 `times`。匯入之後，下列實例不需要 `instance` 宣告：

| 型別 | 實例 | 備註 |
|---|---|---|
| `Int`, `Long` | 精確 | 溢位時擲出 `ArithmeticException` |
| `Double`, `Float` | 浮點數 | `Float` 以 float 精度相加 |
| `BigInteger`, `BigDecimal` | 任意精度 | `BigDecimal` 永不捨入 |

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

- 對於其他型別，請自行撰寫 `instance Numeric[Short] { ... }`，並提供全部四個方法。
- 為表中的型別再寫一個實例（例如 `instance Numeric[Int]`）是 E0097。
- Java 程式碼可從 `Numeric.forInt()`、`forLong()`、`forDouble()`、`forFloat()`、`forBigInteger()` 或 `forBigDecimal()` 取得實例。
- `Stats::sum` 尚未使用它（RFC #2760）。

<!-- en: 1811f71962 -->
## 您自己的 trait

型別類別不限於數字，您可以定義任何需要的 trait：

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

第一個版本著重於常見情況：

- 單一參數的 trait（`trait C[T]`）。
- 函式與方法上的上下文界限（`def f[T: C]`）。泛型*類別*上的界限（`class Box[T: C]`）可以剖析，但尚未強制執行。
- trait 的方法要透過 `Trait[T]::method(...)` 明確呼叫；尚不支援 UFCS 形式的 `value.method(...)`。
- 實例只能用於具體型別（`instance Numeric[Integer]`），不能用於參數化型別（`instance Numeric[List[T]]`）。
- `Numeric` 是唯一內建的 trait，目前沒有內建的 `Eq`/`Ord`。
- 直接存取其他套件的 trait（例如內建 trait 的 `Numeric[Int]::zero()`）目前是 E0003（#2962）。請改從受限函式中呼叫。
