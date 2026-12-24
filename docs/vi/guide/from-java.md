<!-- en: ab924c8e2d -->
# Onion cho lập trình viên Java

Onion biên dịch ra cùng loại tệp class như Java và gọi trực tiếp thư viện Java. Trang này liệt kê những gì được viết khác đi và những gì sẽ khiến bạn bất ngờ.

<!-- en: 8fb0c7f463 -->
## Cùng một chương trình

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

Không có `public static void main`, không có dấu chấm phẩy và không có lớp bao quanh. Lưu tệp thành `totals.on` rồi chạy bằng `onion totals.on`.

<!-- en: 642f8f234e -->
## Cách viết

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
| `String::trim` dùng như một hàm | `String::trim` |
| `"a" + x + "b"` | giống hệt, hoặc `"a#{x}b"` |
| `import java.util.*;` | `import { java.util.* }` |
| `catch (IOException e)` | `catch e: IOException` |
| `try (var in = open()) { ... }` | `try (val in = open()) { ... }` |
| `class A extends B implements C` | `class A extends B conforms C` |

<!-- en: 8b3cfff351 -->
## Lớp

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

- **Quyền truy cập là một phần của lớp, không phải một từ trên từng thành viên.** Mọi thứ sau `public:` đều công khai. Các thành viên trước phần đầu tiên là riêng tư.
- **Các tham số sau tên lớp** chính là hàm khởi tạo. Muốn có thêm hàm khởi tạo khác, hãy viết `def this(...) { ... }`.
- **Không phải viết getter.** `class Point(val x: Int)` biến `x` thành trường công khai. Với dữ liệu đơn thuần, hãy dùng `record`.

<!-- en: 4ed66fb801 -->
## Những gì sẽ khiến bạn bất ngờ

| Trong Java | Trong Onion |
|---|---|
| `==` so sánh tham chiếu | `==` so sánh giá trị, và an toàn với `null`. `===` so sánh tham chiếu |
| Tham chiếu nào cũng có thể là `null` | Chỉ `String?` mới có thể. Trình biên dịch buộc bạn kiểm tra trước |
| Phải khai báo các ngoại lệ được kiểm tra (checked exception) | Không ngoại lệ nào bắt buộc phải khai báo hay bắt |
| `[1, 2]` không phải là biểu thức | Đó là một `List[Int]` mà bạn có thể thay đổi. `["a": 1]` là một `Map` |
| `list.get(0)`, `map.get("a")` | `list[0]`, `map["a"]` |
| `list.stream().map(f).toList()` | `list.map(f)` |
| `if` và `switch` chọn việc cần làm | `if`, `match` và `try` cũng là giá trị |
| Lambda cần một interface, chẳng hạn `BiFunction` | `(Int, Int) -> Int` cũng là một kiểu |
| `? extends T` | Không có ký tự đại diện. `List[Dog]` không phải là `List[Animal]` |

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

Dùng `name` như thể nó không thể null là lỗi biên dịch:

```onion
def lookup(id: Int): String? = if id == 1 { "ann" } else { null }
val name: String = lookup(2)
```

<!-- en: e08cb1f124 -->
## Dùng thư viện Java

Ghi tên thư viện, import lớp rồi gọi. Không phải viết lớp bọc nào:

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

Onion không biết giá trị do phương thức Java trả về có thể null hay không. Bạn có thể dùng ngay như trong Java. Nếu biết nó có thể null, hãy viết kiểu kèm `?`.

<!-- en: cf5ff95241 -->
## Công cụ của bạn

| Bạn dùng | Ở đây |
|---|---|
| `javac`, `java` | `onionc`, `onion` |
| Maven hoặc Gradle | `onion.toml` cùng `onion build`, `onion test`, `onion package` |
| `mvn dependency:tree`, plugin khóa phiên bản | `onion.lock`, do quá trình build ghi ra |
| JUnit | `onion.test.FunSuite`. Xem [Kiểm thử](testing.md) |
| Một IDE | [Language server](../tools/language-server.md) |
| Trình gỡ lỗi | Bất kỳ trình gỡ lỗi JVM nào. Xem [Gỡ lỗi](debugging.md) |

<!-- en: 7b1485e12e -->
## Bước tiếp theo

- [An toàn với null](null-safety.md) và [Lớp và đối tượng](classes-and-objects.md)
- [Shape](shapes.md) - Đọc JSON, log và cấu hình thành record
- [Tương tác với Java](java-interop.md)
