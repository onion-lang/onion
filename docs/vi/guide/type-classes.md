<!-- en: 04553006dd -->
# Type class

Type class mang lại cho Onion *đa hình ad-hoc*: bạn có thể ràng buộc generic theo những phép toán mà kiểu phải hỗ trợ, và trình biên dịch cung cấp đúng bản hiện thực ở mỗi lời gọi. Chúng được khai báo theo kiểu trait của Rust, với `trait`, `instance` và ràng buộc ngữ cảnh `[T: Trait]`.

<!-- en: 0115bf3540 -->
## Khai báo trait

`trait` mô tả các phép toán trên một tham số kiểu:

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
```

Trait có thể có phương thức mặc định, giống như interface:

```onion
trait Greeter {
  def name(): String
  def greet(): String = "Hi " + name()
}
```

<!-- en: 9f695a7b96 -->
## Cung cấp instance

`instance` hiện thực một trait cho một kiểu cụ thể:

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

Mỗi `(trait, type)` có nhiều nhất **một instance** (tính nhất quán). Dạng nguyên thủy và dạng đóng hộp là cùng một kiểu, nên `Numeric[Int]` và `Numeric[Integer]` là một instance; khai báo cả hai là lỗi. Quy tắc này áp dụng cho toàn bộ chương trình: một `instance Numeric[Int]` thứ hai trong `module` khác hoặc tệp khác cũng là lỗi đó (E0097).

Instance được tìm thấy khi nó được khai báo trong mô-đun của mã cần đến nó, trong mô-đun của trait, trong mô-đun của kiểu, hoặc trong tệp không có dòng `module`.

<!-- en: 2584ee1414 -->
## Generic có ràng buộc

Viết `[T: Numeric]` để yêu cầu `T` có instance `Numeric`. Trong thân, gọi phương thức của trait qua `Numeric[T]::method(...)`:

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

Ở mỗi lời gọi, trình biên dịch tìm instance cho `T` đã suy ra và truyền vào thay bạn; bạn không bao giờ phải nhắc tới nó. Gọi hàm có ràng buộc với kiểu không có instance là lỗi biên dịch, không phải lỗi lúc chạy.

Bạn có thể kết hợp ràng buộc ngữ cảnh với cận trên `extends`, và dùng nhiều ràng buộc: `[T extends Comparable[T]: Numeric]` hoặc `[T: Numeric, U: Numeric]`.

<!-- en: c16344623f -->
## Truy cập trực tiếp instance cụ thể

`Trait[ConcreteType]::method(...)` dùng được trực tiếp, bên ngoài mọi generic:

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
## Hàm có ràng buộc gọi hàm có ràng buộc

Hàm có ràng buộc có thể gọi một hàm khác với cùng tham số kiểu trừu tượng; instance được chuyển tiếp tự động:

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
## `Numeric` có sẵn

Onion có sẵn một trait là `onion.typeclass.Numeric[T]`, với `zero`, `one`, `plus` và `times`. Khi đã import nó, các instance dưới đây không cần khai báo `instance`:

| Kiểu | Instance | Ghi chú |
|---|---|---|
| `Int`, `Long` | chính xác | tràn số thì ném `ArithmeticException` |
| `Double`, `Float` | dấu phẩy động | `Float` cộng với độ chính xác float |
| `BigInteger`, `BigDecimal` | độ chính xác tùy ý | `BigDecimal` không bao giờ làm tròn |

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

- Với kiểu khác, hãy tự viết `instance Numeric[Short] { ... }` với đủ bốn phương thức.
- Instance thứ hai cho một kiểu trong bảng, như `instance Numeric[Int]`, là E0097.
- Mã Java lấy instance từ `Numeric.forInt()`, `forLong()`, `forDouble()`, `forFloat()`, `forBigInteger()` hoặc `forBigDecimal()`.
- `Stats::sum` chưa dùng nó (RFC #2760).

<!-- en: 1811f71962 -->
## Trait của riêng bạn

Type class không chỉ dành cho số; hãy định nghĩa bất kỳ trait nào bạn cần:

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
## Giới hạn hiện tại

Phiên bản đầu tiên tập trung vào các trường hợp thường gặp:

- Trait một tham số (`trait C[T]`).
- Ràng buộc ngữ cảnh trên hàm và phương thức (`def f[T: C]`); ràng buộc trên *lớp* generic (`class Box[T: C]`) phân tích được nhưng chưa có hiệu lực.
- Phương thức của trait được gọi tường minh qua `Trait[T]::method(...)`; dạng UFCS `value.method(...)` chưa có.
- Instance dành cho kiểu cụ thể (`instance Numeric[Integer]`), không dành cho kiểu có tham số (`instance Numeric[List[T]]`).
- `Numeric` là trait có sẵn duy nhất; chưa có `Eq`/`Ord`.
- Truy cập trực tiếp trait của package khác, như `Numeric[Int]::zero()` với trait có sẵn, hiện là E0003 (#2962). Hãy gọi nó từ một hàm có ràng buộc.
