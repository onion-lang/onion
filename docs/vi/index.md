<!-- en: ad4656d842 -->
# Ngôn ngữ lập trình Onion

**Những script lớn lên thành chương trình.** Onion là ngôn ngữ kiểu tĩnh, chạy trên JVM và gọi trực tiếp Java.

- **Bắt đầu với một tệp.** `onion hello.on` kiểm tra kiểu rồi chạy tệp đó. Một hàm `main` có kiểu đã là chương trình dòng lệnh có sẵn `--help`.
- **Phát triển thành dự án.** `onion init` thêm tệp cấu hình dự án và kiểm thử, còn `onion add` đưa thư viện Maven vào. Ngôn ngữ vẫn như cũ.
- **Bàn giao.** [`onion package`](tools/project-cli.md#onion-package) tạo một tệp jar chỉ cần Java là chạy được.

<!-- en: 31c2a15e2b -->
## Tính năng chính

- **Kiểu tĩnh** - Phát hiện lỗi khi biên dịch, với suy luận kiểu cục bộ
- **An toàn với null** - Kiểu có thể null (`T?`), lời gọi an toàn (`?.`) và chỉ mục an toàn (`?[]`), Elvis (`?:`), khẳng định khác null (`!!`), ép kiểu thông minh và generic có phân biệt null
- **Kiểu dữ liệu** - Record (generic, phân rã được), enum mang dữ liệu, và so khớp mẫu được kiểm tra đầy đủ trường hợp trên các phân cấp kín
- **Record hai chiều** - Một khai báo `record ... from re"..." derive!(Json, Yaml)` cho cả phân tích lẫn định dạng, cùng việc đọc và ghi JSON/YAML theo *cả hai* chiều
- **Đặc tả lúc biên dịch** - Trình biên dịch chạy vị từ `ensures result` khi build, nên các bất biến như `parse∘format == id` được máy kiểm tra
- **Lớp ngắn gọn** - Hàm khởi tạo chính: `class Point(val x: Int, val y: Int)`
- **Lớp kiểu** - `trait` / `instance` với cơ chế truyền từ điển cho generic có ràng buộc (`sum[T: Numeric]`)
- **Hướng đối tượng** - Lớp, kế thừa, interface và nạp chồng phương thức
- **Yếu tố hàm** - Biểu thức lambda, closure và hàm là giá trị hạng nhất
- **Kết hợp monad** - Ký pháp do cho các kiểu Option, Result và Future
- **Lập trình bất đồng bộ** - Kiểu Future có sẵn với các tổ hợp hàm
- **Tương tác với Java** - Dùng trực tiếp thư viện và framework Java
- **Nền tảng JVM** - Biên dịch thành bytecode JVM hiệu quả
- **Cú pháp gọn** - Mã rõ ràng, dễ đọc, hỗ trợ lambda đặt cuối

<!-- en: a82f5f74c7 -->
## Ví dụ nhanh

```onion
// Hello World
println("Hello, World!")

// Class definition with inheritance
class Calculator extends JFrame conforms ActionListener {
  var result: Long

  public:
    def this {
      // Constructor logic
      this.result = 0L;
    }

    def calculate(x: Long, y: Long): Long {
      return x + y;
    }
}

// Lambda expressions
val filter: String -> Boolean = (line: String) -> {
  return line.startsWith("ERROR");
}

// Pattern matching with match
val value = 3
value match {
  case 0 | 1 | 2 =>
    println("Low")
  case 3 | 4 | 5 =>
    println("Medium")
  case _ =>
    println("High")
}

// Do notation for monadic composition
val result: Option[Int] = do[Option] {
  x <- parseNumber("42")
  y <- parseNumber("10")
  yield x + y
}

// Async programming with Future
val future: Future[String] = Future::async { fetchData() }
future.map { data -> processData(data) }
      .onSuccess { result -> println(result) }

// Null safety with safe call operator
val name: String? = getUserName()  // Nullable type
val upper: Object? = name?.toUpperCase()  // Safe call - returns null if name is null
val display: String = name ?: "unknown"  // Elvis operator for default value
```

<!-- en: 8db648a689 -->
## Bắt đầu

- [Hướng dẫn cài đặt](getting-started/installation.md) - Cài Onion trên máy của bạn
- [Bài học Hello World](getting-started/hello-world.md) - Chương trình Onion đầu tiên của bạn
- [Bắt đầu nhanh](getting-started/quick-start.md) - Các tính năng thiết yếu của ngôn ngữ
- Dành cho người đã biết [Java](guide/from-java.md), [Kotlin](guide/from-kotlin.md) hoặc [Python](guide/from-python.md) - Những gì được viết khác đi

<!-- en: 19d98fe2b1 -->
## Hướng dẫn ngôn ngữ

- [Tổng quan](guide/overview.md) - Triết lý và thiết kế của ngôn ngữ
- [Cú pháp cơ bản](guide/basic-syntax.md) - Biến, toán tử và biểu thức
- [Biến và kiểu](guide/variables-and-types.md) - Hệ thống kiểu và chú thích kiểu
- [An toàn với null](guide/null-safety.md) - Kiểu có thể null (`T?`) và toán tử gọi an toàn (`?.`)
- [Luồng điều khiển](guide/control-flow.md) - if, while, for, foreach, match và ký pháp do
- [Hàm](guide/functions.md) - Định nghĩa hàm và biểu thức lambda
- [Biểu thức lambda](guide/lambda-expressions.md) - Closure và cú pháp lambda đặt cuối
- [Lớp và đối tượng](guide/classes-and-objects.md) - Lập trình hướng đối tượng
- [Kế thừa](guide/inheritance.md) - Tạo lớp con và hiện thực interface
- [Collection](guide/collections.md) - List, map và các pipeline có sẵn
- [Lớp kiểu](guide/type-classes.md) - `trait`, `instance` và generic có ràng buộc
- [Tương tác với Java](guide/java-interop.md) - Dùng thư viện Java
- [Shape](guide/shapes.md) - Ranh giới có tên: phân tích, in ra, và mọi lý do khiến việc đọc thất bại
- [Viết script](guide/scripting.md) - literal re""/file"", derive!, kiểm tra khi build, pipeline, dòng lệnh tự động

<!-- en: 88af174a84 -->
## Làm việc với Onion

- [Kiểm thử](guide/testing.md) - Kiểm thử, đối tượng giả, máy chủ và các quy tắc được kiểm tra khi build
- [Gỡ lỗi](guide/debugging.md) - Báo cáo lỗi, điểm dừng và chương trình bị treo
- [Cơ sở dữ liệu](guide/database.md) - Record từ SQL, giao dịch, pool và kiểm thử
- [Chạy trong môi trường thực tế](guide/production.md) - Docker, cấu hình, log, số liệu, kiểm tra tình trạng và dừng gọn gàng
- [Hướng dẫn phong cách](guide/style.md) - Đặt tên, trình bày, và nên chọn dạng nào

<!-- en: 43798aeac5 -->
## Ví dụ

- [Tổng quan](examples/overview.md) - Bộ sưu tập chương trình ví dụ
- [Chương trình cơ bản](examples/basic.md) - Hello World, mảng, vòng lặp, vào/ra
- [Ví dụ hướng đối tượng](examples/oop.md) - Lớp, kế thừa, interface, ủy quyền
- [Lập trình hàm](examples/functional.md) - Lambda, closure, đệ quy, ký pháp do, Future
- [Script và dòng lệnh](examples/scripting.md) - Đối số dòng lệnh, chạy tiến trình, vào/ra tệp
- [JSON và HTTP](examples/json-http.md) - Phân tích JSON/YAML, cơ bản về HTTP client
- [Bất đồng bộ và đồng thời](examples/async.md) - Future, kết hợp bất đồng bộ, ký pháp do
- [Xử lý lỗi](examples/error-handling.md) - Option, Result, các mẫu kiểm tra dữ liệu

<!-- en: e584aa913b -->
## Công cụ

- [Trình biên dịch (onionc)](tools/compiler.md) - Biên dịch tệp nguồn Onion thành tệp .class
- [Trình chạy script (onion)](tools/script-runner.md) - Chạy trực tiếp script Onion (biên dịch và thực thi)
- [CLI dự án (onion new/build/run/test/clean)](tools/project-cli.md) - Dự án nhiều tệp, theo quy ước thay vì cấu hình
- [REPL](tools/repl.md) - REPL tương tác để thử nghiệm
- [Tích hợp liên tục](tools/github-actions.md) - Cài Onion trong GitHub Actions và kiểm tra mỗi lần push

<!-- en: 7fb9521d8b -->
## Tham khảo

- [Đặc tả ngôn ngữ](reference/specification.md) - Đặc tả đầy đủ của ngôn ngữ Onion
- [Thư viện chuẩn](reference/stdlib.md) - IO, Option, Result, Future và nhiều nữa
- [Kiến trúc trình biên dịch](reference/compiler-architecture.md) - Trình biên dịch hoạt động thế nào
- [Mã lỗi](reference/error-codes.md) - Các lỗi biên dịch thường gặp và cách sửa
- [Hiệu ứng](reference/effects.md) - Từ vựng hiệu ứng, bảng hiệu ứng và `--effects`
- [Bên trong trình biên dịch](compiler/tail-call-optimization.md) - Tối ưu lời gọi đuôi

<!-- en: f6a55f6c84 -->
## Đóng góp

- [Hướng dẫn phát triển](contributing/development.md) - Cách đóng góp cho Onion
- [Build từ mã nguồn](contributing/building.md) - Build trình biên dịch từ mã nguồn
- [Phát hành](RELEASING.md) - Quy trình phát hành

<!-- en: bc9b663c75 -->
## Ghi chú thiết kế

- [Lớp kiểu](design/type-classes.md) - `trait`/`instance`, tính nhất quán và truyền từ điển
- [Thiết kế generic](GENERICS_DESIGN.md) - Thiết kế generic dựa trên xóa kiểu
- [Chuẩn chất lượng](quality-bar.md) - Các chỉ số đo được về chất lượng thực tế

<!-- en: 8aff2b2923 -->
## Lịch sử dự án

Onion ra đời năm 2005, viết bằng Java. Ngày nay trình biên dịch, công cụ, kiểm thử và phần build đều viết bằng Onion, và trình biên dịch tự biên dịch mã nguồn của chính nó. Thư viện runtime cũng là Onion.

1. **Phân tích cú pháp** - Bộ phân tích Onion viết tay tạo ra AST chưa có kiểu.
2. **Viết lại** - Chuẩn hóa và biến đổi AST
3. **Kiểm tra kiểu** - Suy luận kiểu, phân giải tên, phân giải nạp chồng và dựng AST có kiểu
4. **Tối ưu lời gọi đuôi** - Chuyển đệ quy trực tiếp thành vòng lặp
5. **Tối ưu đệ quy tương hỗ** - Chuyển các nhóm `@TailRecursive` thành máy trạng thái
6. **Sinh mã** - Sinh bytecode trực tiếp từ AST có kiểu qua ASM
7. **Kiểm tra hợp đồng** - Chạy các kiểm tra trên những lớp đã sinh, chẳng hạn thử vị từ với giá trị mẫu

<!-- en: dbec3506a8 -->
## Cộng đồng

- [Kho GitHub](https://github.com/onion-lang/onion)
- [Theo dõi vấn đề](https://github.com/onion-lang/onion/issues)
- [Hướng dẫn đóng góp](contributing/development.md)

<!-- en: 37b54a9e16 -->
## Giấy phép

Onion là phần mềm mã nguồn mở. Xem chi tiết trong [LICENSE](https://github.com/onion-lang/onion/blob/main/LICENSE).

Phần mềm này có chứa phần mềm do [Apache Software Foundation](http://www.apache.org/) phát triển.
