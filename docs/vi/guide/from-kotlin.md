<!-- en: d8db6f0429 -->
# Onion cho lập trình viên Kotlin

An toàn với null, `val` và `var`, lambda đặt cuối, hàm mở rộng và kiểu kín hoạt động như bạn đã biết. Trang này liệt kê những gì được viết khác đi và những gì còn thiếu.

<!-- en: 0cfbef362d -->
## Cùng một chương trình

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
## Cách viết

| Kotlin | Onion |
|---|---|
| `fun add(a: Int, b: Int) = a + b` | `def add(a: Int, b: Int): Int = a + b` |
| `fun f() { ... }` | `def f(): void { ... }` |
| `List<String>`, `Box<Int>(1)` | `List[String]`, `new Box[Int](1)` |
| `Point(1, 2)` | `new Point(1, 2)` |
| `data class Point(val x: Int, val y: Int)` | `record Point(x: Int, y: Int)` |
| `p.x` trên data class | `p.x()` |
| `p.copy(y = 9)` | giống hệt |
| `when (v) { 1 -> a; else -> b }` | `v match { case 1 => a case _ => b }` |
| `when (v) { in 1..9 -> a }` | `v match { case 1..9 => a }` |
| `when (e) { is Joined -> ... }` | `e match { case j: Joined => ... }` |
| `x as Dog`, `x is Dog` | giống hệt. `x as Dog` ném ngoại lệ khi giá trị không thuộc kiểu đó |
| `"$name ${a + b}"` | `"#{name} #{a + b}"` |
| `for (x in xs)`, `for ((k, v) in map)` | `foreach x in xs`, `foreach (k, v) in map` |
| `0..9`, `0 until 10` | `0..9`, `0..<10` |
| `listOf(1, 2)`, `mapOf("a" to 1)` | `[1, 2]`, `["a": 1]`. Cả hai đều thay đổi được |
| `xs.map { it * 2 }` | `xs.map { x -> x * 2 }` |
| `xs.asSequence().map { f(it) }`, `generateSequence(1) { it * 2 }` | `xs.lazy.map { x -> f(x) }`, `Lazy::iterate(1) { n -> n * 2 }` |
| `pairs.map { (a, b) -> a + b }` | giống hệt. Với map, viết `m.map { k, v -> ... }` không có dấu ngoặc |
| `val (a, b) = pair` | giống hệt, cho record, list và mục của map |
| `a?.b()`, `a ?: b`, `a!!` | giống hệt |
| `class A : B(), C` | `class A extends B conforms C` |
| `companion object { fun of() ... }` | `static def of() ...` trong lớp |
| `object Registry { ... }` | Một lớp có các thành viên `static`, hoặc các hàm cấp cao nhất |
| `throw`, `try` và `if` dùng như giá trị | giống hệt |
| `x.let { f(it) }` | `x \|> f` |
| `import a.b.C as D` | `import { a.b.C as D }` |

<!-- en: bc9097011f -->
## Phần mở rộng

Các phần mở rộng của cùng một kiểu nằm chung trong một khối:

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
## Lớp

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

- **Thành viên là riêng tư cho đến khi gặp `public:`.** Trong Kotlin, chúng công khai trừ khi bạn nói khác đi.
- **Lớp là mở.** Viết `final class` để đóng một lớp.
- **Không có property** với `get()` tự định nghĩa. Hãy viết một phương thức; lời gọi không có đối số có thể bỏ dấu ngoặc.

<!-- en: 7630778d42 -->
## Những gì còn thiếu

| Kotlin | Thay bằng |
|---|---|
| Dùng tên hàm như một giá trị, `::describe` | `describe`. Với phương thức của lớp: `String::trim` |
| Coroutine, `suspend` | `Future`, `Concurrent::pool`, hoặc một executor của Java |
| `it` | Đặt tên cho tham số |
| `out T`, `in T` | Generic là bất biến (invariant): `List[Dog]` không phải là `List[Animal]` |
| `by lazy`, delegate | Một trường được điền vào lần dùng đầu tiên |
| `inline`, `reified` | Truyền vào một `Class[T]`, như trong `db.queryAs(User::class, ...)` |
| Multiplatform | Chỉ JVM |

<!-- en: 2ccec64056 -->
## Những gì Kotlin không có

- **Shape** đọc JSON, log và cấu hình thành record, và giữ lại mọi lý do khiến dữ liệu không khớp. Xem [Shape](shapes.md).
- **Hàm `main` có kiểu** cho script các tùy chọn và `--help`:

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

- **Một lệnh cho mọi việc:** `onion test`, `onion add`, `onion package`. Không có tệp Gradle.

<!-- en: ea0f8e4519 -->
## Bước tiếp theo

- [An toàn với null](null-safety.md) - Chỗ các quy tắc khác với Kotlin
- [Kiểm thử](testing.md) và [Gỡ lỗi](debugging.md)
- [Tương tác với Java](java-interop.md)
