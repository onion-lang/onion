<!-- en: cc47cf2bc1 -->
# Tổng quan về ngôn ngữ

**Những script lớn dần thành chương trình.** Onion là ngôn ngữ kiểu tĩnh chạy trên JVM và gọi Java trực tiếp.

Nếu bạn từng viết Java, Kotlin hoặc Scala, phần lớn trang này sẽ quen thuộc: lớp, interface, generic và lambda đều hoạt động như bạn mong đợi. Trang này lướt nhanh qua những phần đó để bạn đến được phần khác biệt.

<!-- en: a4292f086d -->
## Onion dùng để làm gì

Onion dành cho những chương trình khởi đầu nhỏ và có thể sẽ không nhỏ mãi. Ở quy mô nào, ngôn ngữ vẫn là một:

| Giai đoạn | Bạn làm gì | Bạn có gì |
|---|---|---|
| Script | `onion report.on` | Một tệp đã được kiểm tra kiểu; hàm `main` có kiểu cho nó các tùy chọn và `--help` |
| Dự án | `onion init`, `onion test`, `onion add` | Nhiều tệp, kiểm thử, thư viện Maven |
| Phát hành | `onion package` | Một tệp jar chỉ cần Java là chạy được |

Xem [Viết script](scripting.md) cho giai đoạn đầu và [CLI dự án](../tools/project-cli.md) cho hai giai đoạn còn lại.

<!-- en: 161115a6e2 -->
## Đọc dữ liệu bên ngoài

Cả script lẫn dịch vụ đều đọc văn bản từ bên ngoài. Phần lớn ngôn ngữ chỉ đưa cho bạn một `String` tại ranh giới (một dòng log, một thân JSON, một đối số dòng lệnh) rồi để bạn lo phần còn lại. Onion yêu cầu bạn mô tả ranh giới đó một lần, rồi từ mô tả ấy suy ra việc đọc, việc ghi, việc báo lỗi và cả dòng lệnh.

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}

val each = file"access.log".eachLine(Access::common())
val rows = Outcome::values(each)      // the lines that read
val bad  = Outcome::defects(each)     // the ones that didn't, with line numbers
```

Một log nghìn dòng có năm dòng hỏng cho bạn 995 dòng **và** cả năm dòng không đọc được. Phần lớn công cụ chỉ cho bạn 995 dòng, không hề báo rằng năm dòng kia từng tồn tại.

Ý tưởng đó được trình bày trong [Shape](shapes.md). Mọi thứ bên dưới là phần thông thường của ngôn ngữ.

<!-- en: acae06ca32 -->
## Mục tiêu thiết kế

1. **Một ngôn ngữ cho mọi quy mô** - script trở thành dự án mà không phải viết lại
2. **An toàn kiểu tĩnh** - phát hiện lỗi khi biên dịch mà mã vẫn gọn
3. **Ranh giới trung thực** - việc đọc dữ liệu bên ngoài thất bại là một giá trị cho biết ở đâu và vì sao
4. **Tương tác với Java** - dùng mọi thư viện Java mà không cần lớp bọc
5. **Kiểm tra khi build** - các vị từ đánh dấu `ensures result` chạy trong lúc biên dịch
6. **Hiệu năng của JVM** - môi trường chạy đã trưởng thành, không phải cài thêm máy ảo nào

<!-- en: 151398199e -->
## Đặc điểm của ngôn ngữ

<!-- en: aafcba754a -->
### Kiểu tĩnh

Mọi biến và biểu thức đều có kiểu được biết khi biên dịch:

```onion
val name = "Alice"          // inferred as String
val age: Int = 30
val scores = [95, 87, 91]   // inferred as List[Int]
```

Hệ thống kiểu gồm:
- Kiểu nguyên thủy: `Int`, `Long`, `Double`, `Float`, `Boolean`, `Byte`, `Short`, `Char`
- Kiểu tham chiếu: lớp và interface
- Kiểu mảng: `Type[]`
- Kiểu null: xử lý riêng cho các giá trị `null`
- Kiểu đáy: `Nothing` cho các biểu thức không trả về

<!-- en: 1c93b55d80 -->
### Hướng đối tượng

Onion hỗ trợ đầy đủ lập trình hướng đối tượng:

```onion
class Animal {
  val name: String

  public:
    def this(n: String) {
      this.name = n
    }

    def speak: String {
      return "Some sound"
    }
}

class Dog(n: String) extends Animal(n) {
  public:
    def speak: String {
      return "Woof!"
    }
}
```

Tính năng:
- **Lớp** - Đóng gói dữ liệu và hành vi
- **Kế thừa** - Kế thừa một lớp, hiện thực nhiều interface
- **Đa hình** - Ghi đè và nạp chồng phương thức
- **Kiểm soát truy cập** - Công khai hoặc riêng tư
- **Interface** - Các hợp đồng trừu tượng

<!-- en: 9a23d6d805 -->
### Yếu tố hàm

Tuy chủ yếu là hướng đối tượng, Onion cũng có các tính năng lập trình hàm:

```onion
// Lambda expressions
val filter: (Int) -> Boolean = (x: Int) -> { return x > 10; }

// Closures
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1;
    return count;
  };
}

val counter: () -> Int = makeCounter()
println(counter())  // 1
println(counter())  // 2
```

Tính năng:
- **Biểu thức lambda** - Hàm ẩn danh với cú pháp `(params) -> { body }`
- **Closure** - Hàm bắt giữ các biến của phạm vi bao quanh
- **Hàm là giá trị hạng nhất** - Hàm dùng như giá trị qua các interface từ `Function0` đến `Function10`

<!-- en: cfb1f49d72 -->
### Nền tảng JVM

Onion biên dịch trực tiếp thành bytecode JVM:

- Các tệp `.class` tạo ra là lớp JVM tiêu chuẩn
- Có thể đóng gói trong JAR cùng với lớp Java
- Thừa hưởng đặc tính hiệu năng của JVM
- Dùng được toàn bộ hệ sinh thái Java

<!-- en: fe13ae686a -->
### Tương tác với Java

Truy cập Java trực tiếp, liền mạch:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
  javax.swing.JFrame;
}

val list: ArrayList[String] = new ArrayList[String]()
val map: HashMap[String, String] = new HashMap[String, String]()
val window: JFrame = new JFrame("Title")
```

Điểm chính:
- Import lớp Java bằng `import { }`
- Tạo đối tượng Java bằng `new`
- Gọi phương thức Java như bình thường
- Hiện thực interface Java
- Mở rộng lớp Java
- Dùng `::` để truy cập phương thức tĩnh

<!-- en: 497e26b67d -->
## Mô hình biên dịch

Trình biên dịch Onion theo kiến trúc nhiều giai đoạn:

```
Source Code (.on)
    ↓
[Parsing] - Tokens and grammar → Untyped AST
    ↓
[Rewriting] - Normalization → Transformed AST
    ↓
[Type Checking] - Type inference & validation → Typed AST
    ↓
[Code Generation] - ASM bytecode generation → .class files
```

<!-- en: 85c0c2ea0f -->
### Các cách biên dịch

1. **Biên dịch tệp** (`onionc`) - Tạo ra các tệp `.class`
2. **Chạy script** (`onion`) - Biên dịch vào bộ nhớ và chạy ngay
3. **REPL tương tác** (`onion repl`) - Tính giá trị biểu thức một cách tương tác

<!-- en: 05a2f2643c -->
## Điểm nổi bật về cú pháp

<!-- en: 9ef152a93b -->
### Trường với `val` / `var`

Khai báo trường bằng `val` (bất biến) hoặc `var` (thay đổi được) và truy cập qua `this.field`:

```onion
class Counter {
  var count: Int

  public:
    def increment: void {
      this.count = this.count + 1
    }
}
```

<!-- en: 70c2006c7e -->
### Chú thích kiểu với `:`

Kiểu được viết sau dấu hai chấm. Khai báo cục bộ có thể bỏ kiểu khi có giá trị khởi tạo:

```onion
val variable: Type = value
val inferred = value
def method(param: Type): ReturnType { }
```

<!-- en: a903e9c544 -->
### Truy cập tĩnh với `::`

Phương thức và trường tĩnh dùng `::`:

```onion
println("Hello")
Math::random()
System::out.println("Java style")
```

Các import tĩnh mặc định cho phép dùng thành viên của một số lớp mà không cần `::` (ví dụ `println("Hello")` từ `onion.IO`). Tập mặc định này được cố ý giữ hẹp: chỉ các hàm trợ giúp thuần túy, cùng `onion.IO` là ngoại lệ duy nhất cho console. Nhờ vậy, dòng có tác dụng phụ trông ra ngay: `Files::readText`, `Http::get`, `DateTime::now` và `System::exit` phải được viết kèm tên lớp, hoặc import tường minh bằng `import { onion.Files::* }` (cả lớp) hay `import { java.lang.System::exit }` (một thành viên). Danh sách nằm trong `src/main/resources/onion/default-static-imports.txt`.

<!-- en: 96a9e816ba -->
### Ép kiểu với `as`

Biểu thức ép kiểu dùng toán tử `as`:

```onion
val x: Double = 3.14
val y: Int = (x as Int)  // Cast to Int

val obj: Object = "string"
val str: String = (obj as String)  // Cast to String
```

<!-- en: 21722a4357 -->
### So khớp mẫu với `match`

So khớp mẫu theo kiểu switch:

```onion
value match {
  case 1 | 2 | 3 =>
    println("Small")
  case 4 | 5 | 6 =>
    println("Medium")
  case _ =>
    println("Large")
}
```

<!-- en: 52ac9e56ee -->
## Khác gì so với Java?

| Tính năng | Java | Onion |
|---------|------|-------|
| Khai báo trường | `Type field` | `val/var field: Type` |
| Khai báo biến | `Type variable` | `val/var variable[: Type] = value` |
| Truy cập tĩnh | `Class.method()` | `Class::method()` |
| Ép kiểu | `(Type) value` | `value as Type` |
| Cú pháp lambda | `(x) -> x + 1` | `x -> x + 1` |
| So khớp mẫu | `switch` (Java 14+) | `match` |
| Thêm vào list | `list.add(x)` | `list << x` |

<!-- en: f479f095ff -->
## Giới hạn hiện tại

1. **Độ vững chắc** - Trình biên dịch giữ tiêu chuẩn không sập và không biên dịch sai nhờ fuzzer đột biến, bộ sưu tập các trường hợp từng gây sập và kiểm thử tính đúng của mã sinh ra; nếu bạn vẫn gặp lỗi sập hoặc biên dịch sai, hãy báo kèm một ví dụ nhỏ nhất
2. **Generic xóa kiểu** - Không có thông tin kiểu lúc chạy; đối số kiểu là bất biến (không có biến thiên hay ký tự đại diện)
3. **Tối ưu lời gọi đuôi** - Áp dụng cho đệ quy trực tiếp và đệ quy lẫn nhau, không áp dụng cho kiểu truyền phần tiếp nối (continuation-passing) nói chung
4. **Thông báo lỗi** - Một số lỗi được báo muộn hơn mức lý tưởng

Các ví dụ trong thư mục `run/` đã được xác nhận là biên dịch và chạy đúng.

<!-- en: 09b2a7b422 -->
## Bước tiếp theo

- [Cú pháp cơ bản](basic-syntax.md) - Học những điều nền tảng
- [Lớp và đối tượng](classes-and-objects.md) - Lập trình hướng đối tượng
- [Tương tác với Java](java-interop.md) - Làm việc với thư viện Java
