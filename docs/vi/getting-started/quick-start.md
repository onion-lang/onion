<!-- en: 1b80019c20 -->
# Bắt đầu nhanh

Hướng dẫn này trình bày các tính năng thiết yếu của Onion để bạn nhanh chóng làm việc được.

<!-- en: 60cd8713c2 -->
## Biến và kiểu

Onion có kiểu tĩnh. Khai báo cục bộ `val` / `var` có thể ghi chú thích kiểu, hoặc bỏ đi khi có giá trị khởi tạo:

```onion
// Type annotation
val name: String = "Alice"
val age: Int = 30
val price: Double = 19.99

// Type inference (local only)
val count = 42         // Inferred as Int
var greeting = "Hello" // Inferred as String
```

<!-- en: a4f7c290de -->
## Luồng điều khiển

<!-- en: f5f0d312b7 -->
### If-Else

```onion
val x: Int = 10

if x > 5 {
  println("x is greater than 5")
} else {
  println("x is 5 or less")
}
```

<!-- en: 5a5f1ae0bd -->
### Vòng lặp while

```onion
var i: Int = 0
while i < 5 {
  println(i)
  i = i + 1
}
```

<!-- en: 387dcc6b5a -->
### Vòng lặp for

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println("Count: " + i)
}
```

<!-- en: e8f96be3f1 -->
### Vòng lặp foreach

```onion
val names: java.util.List[String] = ["Alice", "Bob", "Charlie"]
foreach name: String in names {
  println("Hello, " + name)
}
```

<!-- en: 8ad39685c3 -->
### Match (so khớp mẫu)

```onion
val score: Int = 85

score match {
  case 90..100 =>
    println("Grade: A")
  case 80..<90 =>
    println("Grade: B")
  case 70..<80 =>
    println("Grade: C")
  case _ =>
    println("Grade: F")
}
```

<!-- en: 98c1a37df1 -->
## Hàm

<!-- en: 5551b8c5bd -->
### Hàm cơ bản

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("World")
println(message)
```

<!-- en: ef684bfe77 -->
### Biểu thức lambda

```onion
// Lambda syntax: (params) -> { body }
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val result: Int = add(5, 3)  // 8
println(result)
```

<!-- en: 6700d53fb5 -->
### Hàm có nhiều tham số

```onion
def multiply(a: Int, b: Int): Int = a * b

println(multiply(6, 7))  // 42
```

<!-- en: 6985cd4223 -->
## List và map

```onion
val colors = ["red", "green", "blue"]
val ages = ["alice": 30, "bob": 25]

println(colors[0])        // "red"
println(colors.size)      // 3
println(ages["alice"])    // 30

foreach color: String in colors {
  println(color)
}
```

Pipeline có sẵn trong ngôn ngữ, nên bạn hiếm khi cần chỉ mục:

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

Thư viện chuẩn nhận và trả về list. Mảng tồn tại để giao tiếp với Java, như `main(args: String[])` và `byte[]`; mảng dùng `.length` ở chỗ list dùng `.size`.

<!-- en: 42b1456afd -->
## Lớp và đối tượng

<!-- en: 68d284783b -->
### Lớp cơ bản

```onion
class Person {
  val name: String
  var age: Int

  public:
    def this(n: String, a: Int) {
      this.name = n
      this.age = a
    }

    def greet: String = "Hello, I'm " + this.name
}

val person: Person = new Person("Alice", 30)
println(person.greet)
```

Những điểm chính:
- Truy cập trường qua `this.field`
- Thành viên mặc định là riêng tư
- Dùng `public:` để đánh dấu thành viên công khai
- `def this` khai báo hàm khởi tạo

<!-- en: 7f72ddf620 -->
### Kế thừa

```onion
interface Logger {
  def log(message: String): void
  def count(): Int
}

class BasicLogger conforms Logger {
  var n: Int

  public:
    def this { this.n = 0 }
    def log(message: String): void {
      this.n = this.n + 1
      println(message)
    }
    def count(): Int = n
}

// `forward` auto-implements the Logger interface by delegating to `delegate`.
class PrefixLogger conforms Logger {
  forward val delegate: Logger

  public:
    def this(delegate: Logger) {
      this.delegate = delegate
    }
}
```

Cú pháp:
- `class Child extends Parent` - mở rộng một lớp
- `class Impl conforms Interface` - hiện thực một interface
- `class Multi extends Parent conforms Interface` - cả hai
- `forward val m: Interface` - tự động hiện thực `Interface` bằng cách ủy quyền cho `m`

<!-- en: b5ca04976f -->
## Tương tác với Java

Onion dùng thư viện Java một cách liền mạch:

```onion
import {
  java.io.File;
  javax.swing.JFrame;
  javax.swing.JButton;
}

val frame: JFrame = new JFrame("My Window")
frame.setSize(400, 300)
frame.setVisible(true)

val file: File = new File("data.txt")
if file.exists {
  println("File exists!")
}
```

<!-- en: a67cc138b0 -->
### Các lớp Java thường dùng

```onion
// Math operations
val random: Double = Math::random()
val sqrt: Double = Math::sqrt(16.0)

// String operations
val upper: String = "hello".toUpperCase()
val length: Int = "hello".length

// Parsing
val num: Int = JInteger::parseInt("42")
```

<!-- en: d45c27e5f4 -->
## Xử lý ngoại lệ

```onion
try {
  val value: Int = JInteger::parseInt("not a number")
  println(value)
} catch e: NumberFormatException {
  println("Invalid number format: " + e.getMessage)
}
```

<!-- en: 7d8adcd05c -->
## Ép kiểu

Dùng từ khóa `as` để ép kiểu. Khi gọi tiếp phương thức, hãy dùng dấu ngoặc:

```onion
val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int

val obj: Object = "Hello"
val str: String = obj as String

// When chaining method calls, parentheses are required
val btn: Object = getButton()
val text: String = (btn as JButton).getText()
```

<!-- en: c3a530ad0a -->
## Hệ thống module

```onion
// Import Java classes
import {
  java.util.ArrayList;
  java.util.HashMap;
  java.io.File;
}

// Use fully qualified names without import
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
```

<!-- en: c148b716b0 -->
## Shape: đọc dữ liệu lộn xộn

Đây là phần của Onion không giống các ngôn ngữ kể trên. Mệnh đề `shape` mô tả sự tương ứng giữa văn bản và record, và cả hai chiều đều đến từ một mô tả đó:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
  shape doc  = json
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

Việc đọc trả về một `Outcome`: một giá trị, hoặc **mọi** lý do khiến không có giá trị:

```onion
val o = Pt::text().parse("3,x")
if o.isOk() { println(o.get().x()) }
else        { println(o.describe()) }
// <input>:1: : expected match of /(-?\d+),(-?\d+)/, found 3,x
```

Một thất bại biết nó đến từ đâu và đã mong đợi điều gì. `null` không cho bạn biết cả hai điều đó.

Khi đọc nhiều dòng, những dòng thất bại được giữ lại thay vì bị bỏ đi:

```onion
val each = file"points.txt".eachLine(Pt::text())
println(Outcome::values(each).size + " read, " + Outcome::defects(each).size + " not")
```

`ensures result` ở trên không phải là chú thích. Trình biên dịch chạy `roundtrip` với các giá trị mẫu khi build, và kết quả false là lỗi biên dịch. Xem [hướng dẫn về Shape](../guide/shapes.md).

<!-- en: 3985b147e9 -->
## Bước tiếp theo

- [Shape](../guide/shapes.md) - Phần khác biệt: ranh giới, `Outcome`, tính thuận nghịch
- [Hướng dẫn ngôn ngữ](../guide/overview.md) - Tìm hiểu sâu các tính năng của ngôn ngữ
- [Ví dụ](../examples/overview.md) - Thêm các chương trình ví dụ hoàn chỉnh
- [Tham khảo công cụ](../tools/compiler.md) - Tìm hiểu các tùy chọn của trình biên dịch
