<!-- en: 81688c829f -->
# Biến và kiểu

Onion là ngôn ngữ kiểu tĩnh, nghĩa là kiểu của mọi biến được xác định khi biên dịch.

<!-- en: a8bc8d5ab9 -->
## Chú thích kiểu

Khai báo `val` / `var` cục bộ và cấp cao nhất có thể bỏ kiểu khi có giá trị khởi tạo. Trường của lớp chỉ bỏ được kiểu khi chính giá trị nêu rõ kiểu, như `new T(...)` hoặc một literal. Khai báo không có giá trị khởi tạo thì luôn cần kiểu:

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val height: Double = 5.8
```

<!-- en: 81438b58a8 -->
## Hệ thống kiểu

<!-- en: 6833dbbb5d -->
### Kiểu nguyên thủy

Onion hỗ trợ tất cả các kiểu nguyên thủy của JVM:

```onion
val byteVal: Byte = 127
val shortVal: Short = 32767
val intVal: Int = 2147483647
val longVal: Long = 9223372036854775807L
val floatVal: Float = 3.14f
val doubleVal: Double = 3.14159
val charVal: Char = 'A'
val boolVal: Boolean = true
```

<!-- en: 54d1c6256f -->
### Kiểu tham chiếu

<!-- en: b952a1cbbd -->
#### Kiểu chuỗi

```onion
val message: String = "Hello, World!"
val empty: String = ""
val multiline: String = "Line 1\nLine 2"
```

<!-- en: fcd6f4e79d -->
#### Kiểu lớp

Mọi lớp Java hoặc Onion đều dùng được làm kiểu:

```onion
import {
  java.util.ArrayList;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val file: File = new File("data.txt")
```

<!-- en: f70bc322ae -->
#### Kiểu interface

```onion
import {
  java.util.List;
  java.util.ArrayList;
}

val list: List[String] = new ArrayList[String]()  // Interface type
```

<!-- en: 24f58be676 -->
### Kiểu list và map

Bạn thường dùng `List[T]` và `Map[K, V]`; cả hai đều có dạng literal nên bạn hiếm khi phải viết kiểu:

```onion
val names = ["ann", "bo"]              // List[String], inferred
val ages  = ["ann": 30, "bo": 25]      // Map[String, Int], inferred

val empty: List[String] = []           // annotate when there is nothing to infer from
val blank: Map[String, Int] = [:]
```

Thư viện chuẩn nhận và trả về list, nên đây là các kiểu đi qua chương trình của bạn.

<!-- en: f0536133f2 -->
### Kiểu mảng

Mảng được khai báo bằng `Type[]` và chủ yếu để giao tiếp với Java: `main(args: String[])`, `byte[]` cho vào/ra nhị phân, varargs:

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val n = buffer.length     // .length for an array, .size for a list
```

`args.toList` chuyển nó thành list khi bạn muốn dùng lại các pipeline.

<!-- en: ca815a5208 -->
### Kiểu null và kiểu có thể null

Literal `null` có thể gán cho các kiểu tham chiếu. Để an toàn với null hơn, hãy dùng kiểu có thể null (`T?`):

```onion
// Traditional (allows null implicitly)
val maybeString: String = null
val maybeObject: Object = null

// Recommended: Explicit nullable types
val safeName: String? = null        // Clearly nullable
val definite: String = "hello"      // Cannot be null
val upper: Object? = safeName?.toUpperCase()  // Safe call
```

Xem [An toàn với null](null-safety.md) để biết chi tiết về kiểu có thể null và toán tử gọi an toàn (`?.`).

<!-- en: 7dba8e4c01 -->
### Kiểu đáy (Nothing)

`Nothing` là kiểu con của mọi kiểu, dùng cho các biểu thức không bao giờ trả về, như `return`, `throw`, `break` và `continue`.

<!-- en: 9fe479f218 -->
## Ép kiểu

<!-- en: 7a55f9b963 -->
### Dùng toán tử `as`

Chuyển giữa các kiểu bằng toán tử `as`:

```onion
// Numeric casting
val x: Double = 3.14
val y: Int = (x as Int)  // 3

// Object casting
val obj: Object = "Hello"
val str: String = (obj as String)

// Random number to Int
val random: Int = (Math::random() * 100) as Int
```

<!-- en: 4e39a8e450 -->
### Tự động mở rộng

Kiểu số nhỏ hơn tự động mở rộng thành kiểu lớn hơn:

```onion
val i: Int = 42
val l: Long = i  // Int → Long (automatic)
val d: Double = l  // Long → Double (automatic)
```

<!-- en: 328f1e44ee -->
### Thu hẹp tường minh

Phép chuyển thu hẹp phải được viết tường minh:

```onion
val d: Double = 3.14
val i: Int = (d as Int)  // Must use an explicit cast
```

<!-- en: df1b6d5baa -->
## Tương thích kiểu

<!-- en: d5897ab911 -->
### Tương thích khi gán

Một giá trị gán được cho biến nếu:

1. Hai kiểu giống hệt nhau
2. Kiểu của giá trị là kiểu con của kiểu biến
3. Áp dụng được phép tự động mở rộng (với kiểu nguyên thủy)

```onion
import { java.util.ArrayList; java.util.List; }

// Same type
val s1: String = "Hello"
val s2: String = s1  // OK

// Subtype
val arrayList: ArrayList[String] = new ArrayList[String]()
val list: List[String] = arrayList  // OK (ArrayList implements List)

// Widening
val i: Int = 42
val l: Long = i  // OK (Int → Long)
```

<!-- en: af0a3486c8 -->
## Phạm vi của biến

<!-- en: 73b57e1291 -->
### Biến cục bộ

Biến khai báo trong phương thức hoặc khối:

```onion
def method: void {
  val local: Int = 10
  if true {
    val nested: Int = 20
    println(local)   // OK
    println(nested)  // OK
  }
  // println(nested)  // ERROR: nested not in scope
}
```

<!-- en: a39d4e674d -->
### Trường

Khai báo trường bằng `val` / `var` và truy cập qua `this.field`:

```onion
class Counter {
  var count: Int

  public:
    def this {
      this.count = 0  // Initialize member
    }

    def increment: void {
      this.count = this.count + 1  // Access member
    }

    def getCount: Int = this.count  // Return member value
}
```

<!-- en: 5f7e91f0c4 -->
### Biến tĩnh

Thành viên tĩnh thuộc về lớp, không thuộc về từng đối tượng:

```onion
class MathUtils {
  public:
    static val PI: Double = 3.14159

    static def square(x: Double): Double = x * x
}

// Access static members
val pi: Double = MathUtils::PI
val result: Double = MathUtils::square(5.0)
```

<!-- en: aa5fc1d117 -->
### Giá trị cấp cao nhất trong nhiều tệp

Các tệp của một dự án nhìn thấy `val` và `var` cấp cao nhất của nhau qua tên, giống như với hàm:

```onion
// src/config.on
val names = ["a", "b"]
def size(): Int = names.size
```

```onion
// src/main.on
println(names[0])   // a
println(size())     // 2
```

- **Tệp được chạy** tính các giá trị của nó theo thứ tự, xen giữa các câu lệnh khác.
- **Mọi tệp khác** tính tất cả giá trị của mình cùng một lúc, ngay trước khi một hàm, phương thức hoặc lớp có đọc giá trị đó được dùng. Các câu lệnh khác của tệp không chạy, và ở đó `args` là rỗng.
- Tên của chính tệp được ưu tiên. Một tên mà hai tệp khác cùng khai báo là lỗi E0002.
- Một `var` có thể được gán từ tệp khác trong `src/`. Kiểm thử trong `tests/` chỉ đọc được nó.
- Khi hai giá trị ở hai tệp khác nhau cần kiểu của nhau, hãy viết kiểu cho một trong hai: `val limit: Int = ...`.

Hàm và giá trị của thư viện đã biên dịch đi kèm mô-đun của nó. Các `var` của thư viện chỉ đọc được:

```onion
import { geo.* }          // the library has `module geo`

println(area(3, 2))       // a top-level function of geo
println(names.size)       // a top-level value of geo
```

- Tên của chính dự án bạn được ưu tiên, các import tĩnh cũng vậy. `max(1, 2)` vẫn là `Math::max`, thứ mà mọi tệp đều import; muốn dùng hàm của thư viện, hãy viết `geoMain::max(1, 2)`.
- Một tên có trong cả hai thư viện được import sẽ không được tìm thấy. Hãy viết lớp của nó: `geoMain::area(3, 2)` cho `area` trong `geo.on`.
- `internal def` giữ hàm lại bên trong mô-đun của nó.

<!-- en: 16601c5aae -->
## Suy luận kiểu

Onion suy ra kiểu của `val` / `var` cục bộ hoặc cấp cao nhất từ giá trị khởi tạo. Trường của lớp cần được viết kiểu, trừ khi chính giá trị nêu rõ kiểu, như `new T(...)` hoặc một literal:

```onion
// With explicit type
val name: String = "Alice"

// Inferred from the initializer
val age = 30         // Int
var greeting = "Hi"  // String
```

<!-- en: debba09019 -->
## Khai báo phân rã

`val (a, b) = expr` gắn các tên với các thành phần của record theo vị trí (hoặc với một `Map.Entry` qua getKey/getValue). `var` làm cho các tên đó thay đổi được. Giá trị khởi tạo chỉ được tính một lần; số lượng không khớp là lỗi biên dịch.

```onion
record Point(x: Int, y: Int)

val (a, b) = new Point(1, 2)   // a = 1, b = 2
var (mx, my) = new Point(7, 8)
mx = mx + 1
```

`List` và mảng được phân rã theo chỉ mục. Nếu ngắn hơn số tên thì ném ngoại lệ:

```onion
val (key, value) = "name=Alice".split("=", 2)   // key = "name", value = "Alice"
```

`_` bỏ qua một giá trị, dùng bao nhiêu lần cũng được: `val (_, _, year) = date.split("/")`. `foreach` ([Luồng điều khiển](control-flow.md)) và [lambda đặt cuối](lambda-expressions.md#trailing-lambdas) cũng phân rã giá trị theo cách đó.

<!-- en: 770dc7d410 -->
## Kiểu generic (generic của Java)

Khi dùng kiểu generic của Java, hãy ghi tham số kiểu bằng `[]`:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
}

val list: ArrayList[String] = new ArrayList[String]
val map: HashMap[String, Int] = new HashMap[String, Int]
```

<!-- en: b3a86918f8 -->
### Đối số kiểu nguyên thủy

Đối số kiểu có thể là kiểu nguyên thủy (ví dụ `Int`). Onion dùng cơ chế xóa kiểu của JVM, nên các đối số kiểu nguyên thủy được đóng hộp và mở hộp tại ranh giới lời gọi:

```onion
val list: ArrayList[Int] = new ArrayList[Int]
list.add(1)
val x: Int = list.get(0)
```

<!-- en: 87b300482b -->
### Tính bất biến của đối số kiểu

Đối số kiểu là **bất biến** (invariant): `Box[Dog]` *không* gán được cho `Box[Animal]` dù `Dog` là kiểu con của `Animal`. Điều này tránh làm bẩn dữ liệu (nếu không, qua `Box[Animal]` có thể cất vào một thứ không phải `Dog`). Chỉ các tham số hóa giống hệt nhau mới tương thích:

```onion
class Animal { public: def this {} }
class Dog extends Animal { public: def this {} }

class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}

val bd: Box[Dog] = new Box(new Dog())
val same: Box[Dog] = bd        // OK: identical parameterization
// val wide: Box[Animal] = bd  // ERROR E0000: Box[Dog] is not a Box[Animal]
```

Tính bất biến áp dụng cho *đối số* kiểu; bản thân lớp generic vẫn theo quan hệ kiểu con thông thường (ví dụ `ArrayList[String]` là một `List[String]`).

<!-- en: 7cf480db6d -->
## Kiểu hàm

Hàm được biểu diễn bằng các interface từ `Function0` đến `Function10`:

```onion
val func: (Int) -> Int = (x: Int) -> { return x * 2; }
val result: Int = func(5)  // 10
```

Khi đã biết kiểu hàm đích, tham số của lambda có thể bỏ kiểu. Nếu không ghi rõ kiểu hàm, kiểu trả về được suy ra từ thân hàm.

- `Function0` - Không có tham số
- `Function1` - Một tham số
- `Function2` - Hai tham số
- ... cho đến `Function10`

<!-- en: 13405cb5bd -->
## Bước tiếp theo

- [An toàn với null](null-safety.md) - Kiểu có thể null và toán tử gọi an toàn
- [Luồng điều khiển](control-flow.md) - if, while, for, match
- [Hàm](functions.md) - Định nghĩa hàm và lambda
- [Lớp và đối tượng](classes-and-objects.md) - Lập trình hướng đối tượng
