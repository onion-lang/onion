<!-- en: a8d8d8ed39 -->
# An toàn với null

Onion có các tính năng an toàn với null lấy cảm hứng từ Kotlin, giúp bạn tránh `NullPointerException` ngay từ lúc biên dịch.

<!-- en: 13e59bea01 -->
## Kiểu có thể null

Mặc định, các kiểu trong Onion không chứa được `null`. Để cho phép `null`, hãy thêm hậu tố `?`:

```onion
// Non-nullable: not meant to hold null
val name: String = "Alice"
// val name: String = null  // W0012 warning — see "Null Literal Checking" below

// Nullable: can be null
val maybeName: String? = null  // OK
val anotherName: String? = "Bob"  // Also OK
```

Gán literal `null` cho kiểu không thể null là một **cảnh báo**, không phải lỗi, để `null` vẫn dùng được ở nơi nó là mã JVM bình thường, như `val anything: Object = null`. Sự đánh đổi này, và cách biến nó thành lỗi trong bản build của bạn, được mô tả ở [Kiểm tra literal null](#null-literal-checking-w0012).

<!-- en: c8678c83ac -->
### Tương thích kiểu

- Được phép chuyển `T` sang `T?` (mở rộng)
- **Không** được phép chuyển `T?` sang `T` (phải xử lý tường minh)

```onion
val s: String = "hello"
val nullable: String? = s  // OK: String → String?

val maybeS: String? = "world"
// val nonNull: String = maybeS  // Compile error: String? → String
```

<!-- en: 9b752e24eb -->
## Toán tử gọi an toàn (`?.`)

Toán tử gọi an toàn cho phép bạn truy cập an toàn phương thức hoặc thuộc tính của một giá trị có thể null. Nếu đích là `null`, cả biểu thức trả về `null` thay vì ném ngoại lệ.

<!-- en: 71bac31eb8 -->
### Cách dùng cơ bản

```onion
val s: String? = null
val upper: Object? = s?.toUpperCase()  // Returns null, no exception!

val s2: String? = "hello"
val upper2: Object? = s2?.toUpperCase()  // Returns "HELLO"
```

<!-- en: 80bcb9f4c4 -->
### Gọi phương thức có đối số

```onion
val s: String? = "hello world"
val sub: Object? = s?.substring(0, 5)  // Returns "hello"

val nullS: String? = null
val nullSub: Object? = nullS?.substring(0, 5)  // Returns null
```

<!-- en: 6b8bf7b61a -->
### Gọi an toàn trên kiểu không thể null

Bạn cũng có thể dùng `?.` trên kiểu không thể null (dù ít hữu ích hơn, vì chúng không thể là `null`):

```onion
val s: String = "hello"
val upper: Object? = s?.toUpperCase()  // Works, returns "HELLO"
```

<!-- en: 1923018995 -->
## Kết hợp với toán tử Elvis (`?:`)

Toán tử gọi an toàn rất hợp với toán tử Elvis để đưa ra giá trị mặc định:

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
### Elvis với kiểu nguyên thủy có thể null

Toán tử Elvis cũng dùng được với kiểu *nguyên thủy* có thể null. Kết quả là giá trị nguyên thủy đã mở hộp, nên gán thẳng được cho `Int`, `Long`, `Double`, v.v. không thể null:

```onion
val n: Int? = null
val v: Int = n ?: -1        // -1

val m: Int? = 42
val w: Int = m ?: -1        // 42
```

Cách này đi rất tự nhiên với lời gọi an toàn tới phương thức trả về kiểu nguyên thủy: lời gọi cho ra một `Integer?` đã đóng hộp, còn `?:` đưa ra giá trị nguyên thủy dự phòng khi đối tượng nhận là `null`:

```onion
val s: String? = null
val len: Int = s?.length() ?: -1    // -1 (s is null)

val s2: String? = "hello"
val len2: Int = s2?.length() ?: -1  // 5
```

<!-- en: a7cf810943 -->
### Giá trị dự phòng thuộc kiểu khác

Giá trị và phần dự phòng thống nhất ở kiểu mà chúng có chung:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

val circles: Map[String, Circle] = [:]
val shape: Shape = circles["a"] ?: new Square(2)

val found: Option[Circle] = Option::none()
val other: Shape = found.getOrElse(new Square(2))
```

- `orElse`, `orElseGet`, `recover` và `recoverWith` cũng vậy, trên `Option`, `Result`, `Outcome` hoặc `Future`.
- Literal rỗng lấy kiểu của giá trị: `m[key] ?: []` trên `Map[String, List[Int]]` là một `List[Int]`.
- Hai kiểu chỉ có chung `Object` là lỗi: E0001 với `?:`, E0005 với phương thức.

<!-- en: 68d181a7ae -->
### Elvis với biểu thức điều khiển ở bên phải

Vế phải của `?:` có thể là bất kỳ biểu thức nào, kể cả biểu thức điều khiển như `throw` và `return`. Nhờ vậy `?:` là cách ngắn gọn để báo lỗi ngay hoặc thoát sớm khi thiếu giá trị:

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

Trong vòng lặp, `continue` bỏ qua giá trị vắng mặt và `break` kết thúc vòng lặp:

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
## Kiểm tra null bằng `if`

Bạn có thể kiểm tra `null` bằng câu lệnh `if` thông thường:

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
### Điều kiện phủ định

`!(cond)` đổi nhánh nào được thu hẹp kiểu, hữu ích cho phong cách thoát sớm:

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
### Ép kiểu thông minh với trường có thể null

Phép kiểm tra null không chỉ thu hẹp biến cục bộ mà cả trường bất biến (`val`) có thể null. Bên trong khối `if field != null { ... }`, trường `val` kiểu `T?` được coi là `T`, nên bạn gọi phương thức trên nó trực tiếp được:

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

Trường thay đổi được (`var`) **không** được thu hẹp, vì giá trị của nó có thể thay đổi giữa lúc kiểm tra và lúc dùng (thử làm vậy sẽ gặp E0041). Hãy chép nó vào một `val` cục bộ trước; biến cục bộ luôn được thu hẹp:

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

**Biến cục bộ** thay đổi được (`var`) cũng được thu hẹp, miễn là nó không bị gán lại giữa lúc kiểm tra và lúc dùng. Vì thế một `var` chỉ gán một lần, hoặc chỉ gán lại ở nơi khác, vẫn được thu hẹp ở chỗ cần thiết:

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

Trong nhánh đã kiểm tra, việc thu hẹp kéo dài cho đến khi biến bị gán lại. Một câu lệnh có thể gán lại nó (`if` lồng nhau, vòng lặp) sẽ kết thúc việc thu hẹp cho phần phía sau:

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

Điều này cũng áp dụng cho mẫu vòng lặp đọc `while (line = next()) != null { ... }`, trong đó `line` được thu hẹp ngay đầu thân vòng lặp. Việc gán lại *sau* khi dùng không hủy việc thu hẹp, nhưng một `var` bị closure bắt giữ vẫn có thể null bên trong closure, vì closure có thể chạy sau khi biến đã thay đổi.

<!-- en: 8944988a39 -->
### Kiểm tra một giá trị nằm trong giá trị khác

Phép kiểm tra cũng có hiệu lực với thành phần của record và với trường `val`, khi chúng được truy cập qua các giá trị không thể thay đổi:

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

- `x?.a() != null` cũng cho biết `x` không null.
- `is` hoạt động tương tự: sau `if e.left() is Num`, `e.left()` là một `Num`.
- Đường dẫn bắt đầu từ một biến cục bộ không bao giờ bị gán lại, từ `this`, hoặc từ một `val` cấp cao nhất.
- Một `var` trên đường dẫn, hoặc một phương thức do bạn viết, sẽ kết thúc nó, vì lần đọc thứ hai có thể cho kết quả khác. Hãy lưu giá trị vào một `val` rồi kiểm tra `val` đó.

<!-- en: 4078164b5b -->
### Phép kiểm tra null thu hẹp ở đâu

Phép kiểm tra null thu hẹp ở mọi nơi mà luồng điều khiển bảo đảm giá trị khác null, không chỉ ở nhánh `then` của `if`. Tất cả những trường hợp sau đều thu hẹp `x`:

```onion
if x != null && x.length() > 0 { ... }   // right operand of && (x is non-null there)
val ok = x == null || x.length() == 0    // right operand of || (x is non-null when the left is false)
while x != null { x.length() }           // while body (runs only when x != null)
for var i: Int = 0; x != null; i = i + 1 { x.length() }   // for body, same reason
v match { case s if s != null => s.length() ... }        // a case body, guarded by its `if`
```

Việc thu hẹp trong `while`/`for` đi theo luồng, nên vòng lặp dịch con trỏ quen thuộc vẫn chạy: chỗ dùng *trước* khi dịch được thu hẹp, và phép gán lại xóa việc thu hẹp từ điểm đó:

```onion
var cur: Node? = head
while cur != null {
  visit(cur.value)   // cur narrowed to Node here
  cur = cur.next     // advance; narrowing cleared past this point
}
```

Chặn bằng `if x == null || cond { return }` sẽ thu hẹp `x` ở nhánh đi tiếp, nên sau khi trả về sớm, `x` là khác null.

<!-- en: 80f3035ead -->
## Kiểu trả về của lời gọi an toàn

Kiểu trả về của lời gọi an toàn luôn có thể null (`T?`), vì nó có thể trả về `null` khi đích là `null`:

```onion
val s: String? = "hello"

// toUpperCase() returns String, but s?.toUpperCase() returns String?
val upper: Object? = s?.toUpperCase()
```

Kiểu trả về nguyên thủy được đóng hộp (ví dụ `Int` thành `Integer?`):

```onion
val s: String? = "hello"
val len: Object? = s?.length()  // Returns boxed Integer (5), not primitive int
```

<!-- en: b60765a699 -->
## Ví dụ đầy đủ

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

Kết quả:
```
maybeString is null: true
definiteString is null: false
Upper: HELLO
nullResult is null as expected
Substring: hel
```

<!-- en: 91bed560e6 -->
## Cách làm tốt

1. **Ưu tiên kiểu không thể null** - Chỉ dùng `T?` khi `null` là một giá trị có ý nghĩa
2. **Dùng `?.` cho chuỗi lời gọi** - Tránh kiểm tra null lồng nhau bằng chuỗi lời gọi an toàn
3. **Đưa ra mặc định bằng `?:`** - Dùng toán tử Elvis để có giá trị mặc định hợp lý
4. **Kiểm tra sớm** - Xác nhận đầu vào có thể null ngay tại ranh giới của hàm

<!-- en: 8795fd3e66 -->
## So sánh với các ngôn ngữ khác

| Tính năng | Onion | Kotlin | Java |
|---------|-------|--------|------|
| Kiểu có thể null | `T?` | `T?` | `@Nullable T` |
| Lời gọi an toàn | `?.` | `?.` | N/A |
| Chỉ mục an toàn | `?[i]` | N/A | N/A |
| Toán tử Elvis | `?:` | `?:` | N/A |
| Khẳng định khác null | `!!` | `!!` | N/A |

<!-- en: c277914bf8 -->
## Kiểm tra literal null (W0012)

Gán literal `null` cho kiểu không thể null sẽ có cảnh báo:

```onion
val s: String = null     // W0012: declare as String? or avoid null
val ok: String? = null   // fine
```

Cảnh báo áp dụng cho khai báo, phép gán, đối số và giá trị trả về. Nâng nó thành lỗi bằng `--warn error`, hoặc tắt nó bằng `--Wno null-to-non-nullable`.

Các API Java không được kiểm tra, vì trình biên dịch không biết chúng có chấp nhận null hay không:

- Giá trị do phương thức Java trả về.
- Đối số `null` truyền cho phương thức Java: `String::format("%s", null)` và `Http::encodeUrl(null)` không gây cảnh báo.
- Ngoại lệ là khi tham số chính là đối số kiểu của đối tượng nhận: `xs.add(null)` trên `List[String]` có cảnh báo, vì chính bạn đã chọn `String`. Khi đối số kiểu đó là kiểu nguyên thủy, đây là lỗi (E0000) chứ không phải cảnh báo: `xs.add(null)` trên `List[Int]`, `f(null)` trên `(Int) -> T`. `Int` không bao giờ là null; để lưu `null`, hãy viết đối số kiểu là `Int?` (`List[Int?]`).

Phương thức viết bằng Onion thì có cảnh báo, kể cả khi được biên dịch riêng (`tests/` của dự án gọi `src/`, hoặc jar của một thư viện Onion).

<!-- en: db52893ae6 -->
### Vì sao là cảnh báo mà không phải lỗi

Giá trị viết ở đây chắc chắn là `null` ngay lúc biên dịch, nên dùng nó về sau chắc chắn gây `NullPointerException`; một lỗi có vẻ tốt hơn hẳn. Nó là cảnh báo vì `null` cũng là giá trị *hợp lệ* ở vài chỗ mà cùng phép kiểm tra này bao quát:

- `val anything: Object = null`, vốn là mã JVM bình thường.
- Trường hoặc biến cục bộ có kiểu chỉ là biến kiểu `T`, nơi `null` là giá trị duy nhất có được khi chưa có đối tượng nào (xem issue #283).

Đã thử biến nó thành lỗi rồi bỏ: 23 kiểm thử trong 12 bộ bị hỏng, gần như tất cả là cách dùng hợp lệ như trên chứ không phải NPE tiềm ẩn. Nếu mã của bạn không có trường hợp như vậy, `--warn error` cho bản build của bạn hành vi nghiêm ngặt mà không áp đặt nó lên việc tương tác với Java.

Nếu chỉ muốn nghiêm ngặt ở nơi quan trọng nhất, hãy tránh `null` trong các *khai báo* không thể null (`val s: String = null`), vì đó là dạng về sau biến thành NPE bất ngờ; chỉ dành `null` cho đối số của những API có tài liệu nói rằng chúng chấp nhận nó.

<!-- en: 9114c028bc -->
## `==` trên kiểu có thể null là so sánh giá trị an toàn với null

`==` là **so sánh giá trị** (tương đương `java.util.Objects.equals`) ngay cả khi một toán hạng có thể null. Cả hai null thì bằng nhau, chỉ một null thì khác nhau, còn lại thì so sánh bằng `equals`. **Không cần kiểm tra null trước:**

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

Kết quả:
```
no match
```

Điều này vẫn đúng khi kiểu không ghi `?`. `Map` cho `null` khi khóa không có, và phương thức Java cũng có thể như vậy:

```onion
val ages: Map[String, Int] = ["ann": 30]
println(ages["bob"] == 30)        // false
println(ages["bob"] != 30)        // true
```

Dùng `===` khi bạn cần so sánh danh tính tham chiếu thay vì giá trị.

<!-- en: 8ead6d8f65 -->
## Chỉ mục an toàn (`?[]`) và khẳng định khác null (`!!`)

`xs?[i]` lấy phần tử từ một đối tượng nhận có thể null: cho null khi `xs` là null, ngược lại cho phần tử (với kiểu mở rộng thành có thể null). Dùng được với mảng, `List` và map, và nối tiếp được với `?.`:

```onion
val xs: List[String]? = loadOrNull()
val first = xs?[0]
val rest = xs?[1..]       // a slice works the same way
val len = names?[0]?.length()
```

`expr!!` khẳng định giá trị khác null: kiểu tĩnh bớt đi một mức có thể null, và `NullPointerException` được ném ngay tại đó nếu giá trị thực ra là null. Hãy ưu tiên `?.`, `?:` hoặc kiểm tra null; chỉ dùng `!!` khi bạn biết rõ hơn hệ thống kiểu:

```onion
val s: String? = definitelyThere()
println(s!!.length())
```

<!-- en: 79d0d76a16 -->
## Generic có phân biệt null

Tham số kiểu tương tác với tính có thể null giống như trong Kotlin.

<!-- en: 0c5f5f41e0 -->
### `[T]` không ràng buộc bao gồm cả kiểu có thể null

Tham số kiểu khai báo không có ràng buộc chấp nhận cả `String` lẫn `String?` làm đối số kiểu:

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

Vì `T` có thể là một kiểu có thể null, bên trong thân generic không được truy cập trực tiếp thành viên của giá trị kiểu `T` (E0057):

```onion
def show(): String {
  return this.item.toString()       // E0057: item may be null
}
```

Hãy dùng lời gọi an toàn, toán tử Elvis hoặc phép kiểm tra null, tức là những công cụ dùng được với `T?`:

```onion
def safe(): String? { return this.item?.toString() }
def fallback(): String { return (this.item ?: "fb").toString() }
def checked(): String {
  val it = this.item
  if it != null { return it.toString() } else { return "<null>" }
}
```

<!-- en: a44d492030 -->
### `[T extends B]` giữ cho T khác null

Khai báo ràng buộc sẽ giới hạn tham số trong các kiểu không thể null: đối số kiểu có thể null bị từ chối, và trong thân có thể dùng thoải mái các giá trị của `T`:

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

Điều này cũng áp dụng cho `[T extends Object]`: khác với `[T]` không ràng buộc, nó từ chối đối số có thể null.

<!-- en: 7c8dbbb534 -->
### `[T extends B?]` có ràng buộc nhưng lại cho phép null

```onion
class Cache[T extends Comparable?] { ... }   // accepts String and String?
```

<!-- en: 9a1ed86a39 -->
### Suy luận

Việc suy luận đối số kiểu chọn kiểu có thể null khi các đối số đòi hỏi, và hợp nhất các trường hợp lẫn lộn:

```onion
static def first[T](a: T, b: T): T { return a }

first(maybe, "solid")   // T := String?  (String? + String merge)
```

Biến kiểu đến từ lớp Java là tham số *nền tảng*: không rõ chúng có thể null hay không, nên chúng chấp nhận đối số có thể null và vẫn dùng trực tiếp được (giống cách giá trị Java được đối xử ở những nơi khác).

<!-- en: ca7fb99e77 -->
### Mở hộp một giá trị có thể null (W0015)

Mở hộp null thành `Int` sẽ ném ngoại lệ, nên có cảnh báo trừ khi chính Onion tạo ra giá trị đó hoặc collection chứa nó:

```onion
def f(n: Int): Int = n
val made = [1, 2]
val java = Arrays::asList(new Integer[2])   // holds two nulls

f(made[0])          // no warning
f(java[0])          // W0015: Java made the list
f(["a": 1]["b"])    // W0015: a lookup that finds nothing is null
```

Giải quyết bằng giá trị mặc định hoặc phép kiểm tra:

```onion
f(java[0] ?: 0)
val n = java[0]
if n != null { f(n) }
```

- Luôn có cảnh báo: phép tra cứu trả lời null cho "không có gì ở đây" (`map[k]`, `Map.get`, `Deque.poll()`).
- Việc đọc phần tử (`xs[i]`, `List.get`, `Iterator.next`, `Map.Entry.getValue`) phụ thuộc vào collection. Chú thích kiểu không thay đổi điều đó: `val l: List[Int] = Arrays::asList(..)` vẫn là list do Java tạo ra.
- Tham số, trường hoặc kết quả phương thức khai báo là `List[Int]` được tin cậy khi phần tử được đọc trực tiếp từ đó. Hãy kiểm tra list của Java trước khi chuyển nó đi.
- Phép kiểm tra có hiệu lực với biến cục bộ. Hãy đọc trường hoặc `var` cấp cao nhất vào một `val` trước.
- `xs.add(null)` trên `List[Int]` không biên dịch được. Mã Java nhận list đó vẫn có thể đưa null vào, và việc đọc từ `xs` không cảnh báo về điều này.

<!-- en: f39894bfc6 -->
### Các lời gọi thư viện có thể trả về null

Lời gọi thư viện chuẩn trả lời null cho "không có gì ở đây" có kiểu có thể null. Dùng kết quả mà không kiểm tra là E0070:

```onion
def agent(req: Server.Request): String = req.header("User-Agent") ?: "unknown"

def port(config: Object): Int = Json::getInt(config, "port") ?: 8080
```

| Null khi | Lời gọi |
|---|---|
| không có header, tùy chọn hoặc đường dẫn | `header(name)` của yêu cầu hoặc phản hồi máy chủ, `option(name)` của `Args`, `Config::get` |
| khóa không có hoặc chứa kiểu khác | `Json::get`, `getString`, `getInt` và các hàm đọc khác, `asObject`, `asArray` |
| không phân tích được văn bản | `Json::parseOrNull`, `Yaml::parseOrNull`, `Toml::parseOrNull`, `Xml::parseOrNull` |
| không còn gì để đọc | `readLine()` của `Net`, `receive()` và `receiveTimeout(n)` của channel |
| không có giá trị | `orNull()`, `minOrNull()`, `maxOrNull()`, cùng `asString()` và `raw()` của `Json::value` |

`Json::parse` có kiểu đơn thuần là `Object`, dù tài liệu `null` được phân tích thành null.

<!-- en: d073f7005b -->
## Bước tiếp theo

- [Luồng điều khiển](control-flow.md) - if, while, for, match
- [Hàm](functions.md) - Định nghĩa hàm và lambda
- [Biến và kiểu](variables-and-types.md) - Tổng quan hệ thống kiểu
