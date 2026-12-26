<!-- en: cd444f31cc -->
# Cú pháp cơ bản

Hướng dẫn này trình bày các yếu tố cú pháp nền tảng của ngôn ngữ lập trình Onion.

<!-- en: 5adaacd267 -->
## Chú thích

Chú thích được viết như trong C và Java:

```onion
// Single-line comment

/*
 * Multi-line comment
 * Spans multiple lines
 */
```

<!-- en: e68ef70099 -->
## Biến

<!-- en: cec8d298e8 -->
### Khai báo biến

Biến được khai báo bằng `val` (bất biến) hoặc `var` (thay đổi được). Khai báo cục bộ có thể bỏ kiểu khi có giá trị khởi tạo; nếu không, hãy viết rõ kiểu:

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val price: Double = 19.99
val isActive: Boolean = true
```

Phép gán cập nhật biến đã có; nó không khai báo biến mới.

<!-- en: 539baab165 -->
### Quy ước đặt tên

- Tên biến dùng camelCase: `firstName`, `totalCount`
- Tên lớp dùng PascalCase: `Person`, `Calculator`
- Trường được truy cập qua `this.field`

<!-- en: 0ecddfbb00 -->
## Kiểu nguyên thủy

Onion hỗ trợ các kiểu nguyên thủy tiêu chuẩn của JVM:

| Kiểu | Mô tả | Ví dụ |
|------|-------------|---------|
| `Int` | Số nguyên 32 bit | `42` |
| `Long` | Số nguyên 64 bit | `42L` |
| `Double` | Số dấu phẩy động 64 bit | `3.14` |
| `Float` | Số dấu phẩy động 32 bit | `3.14f` |
| `Boolean` | true hoặc false | `true`, `false` |
| `Char` | Một ký tự | `'A'` |
| `Byte` | Số nguyên 8 bit | `127` |
| `Short` | Số nguyên 16 bit | `1000` |

<!-- en: 21c8d3ed4c -->
## Literal

<!-- en: 8f0a5f2ffa -->
### Literal chuỗi

```onion
val greeting: String = "Hello, World!"
val multiline: String = "Line 1\nLine 2\nLine 3"
val withQuotes: String = "She said \"Hello\""
```

<!-- en: f10f5ce3bc -->
### Literal số

```onion
val decimal: Int = 42
val hex: Int = 0xFF
val binary: Int = 0b1010
val octal: Int = 077
val longValue: Long = 100L
val byteValue: Byte = 5B
val shortValue: Short = 5S
val doubleValue: Double = 3.14
val floatValue: Float = 3.14f
val scientific: Double = 1.23e10
```

Dấu gạch dưới nhóm các chữ số trong mọi literal số:

```onion
val million = 1_000_000
val mask = 0xFF_FF
val flags = 0b1010_1010
val precise = 1_234.5
```

<!-- en: 19b7c161e6 -->
### Literal ký tự

```onion
val letter: Char = 'A'
val newline: Char = '\n'
val tab: Char = '\t'
```

<!-- en: c9c81d809b -->
### Literal boolean

```onion
val isTrue: Boolean = true
val isFalse: Boolean = false
```

<!-- en: 9b8083ba20 -->
### Literal null

```onion
val nullable: String? = null   // null needs a nullable type (W0012 otherwise)
```

<!-- en: e844bf426f -->
## Toán tử

<!-- en: d827676d34 -->
### Toán tử số học

```onion
val a: Int = 10
val b: Int = 3

val sum: Int = a + b        // 13
val diff: Int = a - b       // 7
val product: Int = a * b    // 30
val quotient: Int = a / b   // 3
val remainder: Int = a % b  // 1
```

<!-- en: 179f176bec -->
### Toán tử so sánh

```onion
val x: Int = 5
val y: Int = 10

x == y  // false (equal)
x != y  // true  (not equal)
x < y   // true  (less than)
x > y   // false (greater than)
x <= y  // true  (less than or equal)
x >= y  // false (greater than or equal)
```

<!-- en: 6da96c262f -->
### Toán tử logic

```onion
val a: Boolean = true
val b: Boolean = false

a && b  // false (logical AND)
a || b  // true  (logical OR)
!a      // false (logical NOT)
```

<!-- en: 9f815a4008 -->
### Toán tử gán

```onion
var x: Int = 10

x = 20       // Simple assignment
x += 5       // Add and assign
x -= 3       // Subtract and assign
x *= 2       // Multiply and assign
```

<!-- en: 960869a9b6 -->
### Tăng và giảm

```onion
var count: Int = 0
count++      // 1
count--      // 0
```

<!-- en: 49522c30ca -->
### Toán tử ép kiểu

Từ khóa `as` dùng để ép kiểu. Khi gọi tiếp phương thức, hãy dùng dấu ngoặc:

```onion
val x: Double = 3.14
val y: Int = x as Int  // Cast to Int (3)

val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int

// When chaining method calls, parentheses are required
val btn: Object = getButton()
val text: String = (btn as JButton).getText()
```

<!-- en: 2bbb3ae3c8 -->
### Toán tử thêm vào list

Toán tử `<<` thêm phần tử vào list:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"
```

Với `StringBuilder`, `sb << "text"` chính là `sb.append("text")`.

<!-- en: 370d505098 -->
## List và map

Viết list giữa hai dấu ngoặc vuông. Đây là dạng bạn sẽ dùng nhiều nhất: thư viện chuẩn nhận và trả về list, không bao giờ là mảng.

```onion
val colors = ["red", "green", "blue"]
val scores = [95.5, 87.3, 91.0]
val empty: List[String] = []          // annotate when there is nothing to infer from
```

Đọc và ghi phần tử bằng `[]`, và hỏi kích thước bằng `.size`:

```onion
val first = colors[0]      // "red"
val n = colors.size        // 3
```

Literal map ghép khóa với giá trị:

```onion
val ages = ["alice": 30, "bob": 25]
val lookup = ages["alice"]            // 30
val nothing: Map[String, Int] = [:]   // the empty map
```

List có sẵn các pipeline, nên bạn hiếm khi cần chỉ mục:

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

Xem [Collection](collections.md) để biết đầy đủ.

<!-- en: 38e2caa951 -->
### Mảng

Mảng vẫn có, nhưng bạn chỉ cần chúng ở một nơi: khi giao tiếp với Java. Các trường hợp thường gặp là `main(args: String[])`, `byte[]` cho vào/ra nhị phân và số đối số thay đổi (varargs).

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val length: Int = buffer.length   // .length, not .size — arrays are the Java type
```

`args.toList` chuyển mảng thành list khi bạn muốn dùng lại các pipeline.

<!-- en: 0c077656c3 -->
## Biểu thức

<!-- en: de218e72f2 -->
### Biểu thức số học

```onion
val result: Int = (10 + 5) * 2 - 3  // 27
val average: Double = (10 + 20 + 30) / 3.0
```

<!-- en: 3e077f50a5 -->
### Nối chuỗi

```onion
val firstName: String = "Alice"
val lastName: String = "Smith"
val fullName: String = firstName + " " + lastName

val age: Int = 30
val message: String = "I am " + age + " years old"
```

<!-- en: 908c534a10 -->
### Gọi phương thức

```onion
// Static method call
println("Hello")

// Instance method call
val text: String = "hello"
val upper: String = text.toUpperCase()
val len: Int = text.length
```

<!-- en: dc8be68e44 -->
### Tạo đối tượng

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
val array: String[] = new String[10]
val grid: Int[][] = new Int[2][3]    // 2 rows of 3
val rows: Int[][] = new Int[3][]     // 3 rows, each null until assigned
rows[0] = new Int[5]
```

<!-- en: 8f9ed94d94 -->
## Thành phần của khối

<!-- en: 3696e3efff -->
### Biểu thức trong khối

Mọi biểu thức đều có thể xuất hiện trực tiếp trong khối:

```onion
println("Hello")
var x: Int = 10
x = x + 1
```

<!-- en: e3a0c4c627 -->
### Biểu thức khối

Khối được đặt trong dấu ngoặc nhọn:

```onion
{
  val temp: Int = 5
  println(temp)
  // temp is only visible in this block
}
```

<!-- en: e46e696e3c -->
## Phạm vi và khả năng nhìn thấy

<!-- en: 8b461c4c61 -->
### Biến cục bộ

Biến khai báo trong phương thức hoặc khối chỉ có hiệu lực trong phạm vi đó:

```onion
def method: void {
  val local: Int = 10
  // local is only visible here
}
```

<!-- en: f21919d478 -->
### Trường

Trường được khai báo bằng `val` / `var` và truy cập qua `this.field`:

```onion
class Example {
  var count: Int
  val name: String = "default"

  public:
    def increment: void {
      this.count = this.count + 1
    }
}
```

<!-- en: 372ecccc04 -->
### Bổ từ truy cập

Mặc định, thành viên là riêng tư. Dùng `public:` để đánh dấu các thành viên công khai:

```onion
class Person {
  val ssn: String = "000-00-0000"  // Private by default

  public:
    val name: String = "Alice"  // Public

    def getName: String = this.name  // Public method
}
```

<!-- en: 2354489eaa -->
## Interface

Interface khai báo chữ ký phương thức không có thân. Cả interface có thể nằm trên một dòng, và sau phương thức không có thân, dấu `}` đóng có thể đứng trên cùng dòng:

```onion
interface Shape { def area(): Double }

class Circle extends Object conforms Shape {
  val r: Double
public:
  def this(r: Double) { this.r = r }
  override def area(): Double = 3.14 * this.r * this.r
}

val s: Shape = new Circle(2.0)
println(s.area())   // 12.56
```

<!-- en: e29c4f55b3 -->
## Hệ thống mô-đun

<!-- en: ad86c77e93 -->
### Câu lệnh import

Import lớp Java để dùng trong mã Onion:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val map: HashMap[String, String] = new HashMap[String, String]()
val file: File = new File("data.txt")
```

<!-- en: ccc8759435 -->
### Tên đầy đủ

Bạn cũng có thể dùng tên đầy đủ mà không cần import:

```onion
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
```

<!-- en: c5077a3cc8 -->
## Bước tiếp theo

- [Biến và kiểu](variables-and-types.md) - Tìm hiểu sâu hệ thống kiểu
- [Luồng điều khiển](control-flow.md) - Điều kiện và vòng lặp
- [Hàm](functions.md) - Định nghĩa hàm và lambda
