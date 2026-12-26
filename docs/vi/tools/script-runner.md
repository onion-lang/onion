<!-- en: cb639ffce9 -->
# Trình chạy script (onion)

Lệnh `onion` biên dịch và chạy tệp nguồn Onion trực tiếp trong bộ nhớ, không tạo tệp `.class`.

<!-- en: 8129b272ec -->
## Cách dùng

```bash
onion [options] source_file [program arguments]
```

<!-- en: d3ad6f781e -->
## Tùy chọn

<!-- en: 6825b00600 -->
### `-classpath <classpath>`

Đặt classpath cho việc biên dịch và chạy.

```bash
onion -classpath lib/mylib.jar MyScript.on
```

<!-- en: e6054f2b3f -->
### `-encoding <encoding>`

Chỉ định bảng mã ký tự của tệp nguồn. Mặc định là UTF-8.

```bash
onion -encoding UTF-8 MyScript.on
```

<!-- en: 44d2ab6d1c -->
### `-maxErrorReport <count>`

Giới hạn số lỗi biên dịch được báo.

```bash
onion -maxErrorReport 10 MyScript.on
```

<!-- en: af606d3650 -->
### `-super <super class>`

Chỉ định lớp mà lớp được sinh ra cho script cấp cao nhất sẽ mở rộng. Chỉ có ý nghĩa khi mã nguồn không có khai báo lớp tường minh.

```bash
onion -super java.lang.Object MyScript.on
```

<!-- en: a4fef9621a -->
### `--verbose`

Hiển thị thời gian của từng giai đoạn biên dịch (phân tích cú pháp, viết lại, kiểm tra kiểu, sinh mã) trước khi chạy script.

```bash
onion --verbose MyScript.on
```

<!-- en: 54431641ab -->
### `--dump-ast`

In AST đã phân tích ra stderr trước khi chạy script.

```bash
onion --dump-ast MyScript.on
```

<!-- en: a28a04f91c -->
### `--dump-typed-ast`

In bản tóm tắt AST có kiểu (lớp, trường, phương thức) ra stderr trước khi chạy script.

```bash
onion --dump-typed-ast MyScript.on
```

<!-- en: 91664f11f1 -->
### `--profile-compile`

Xuất hồ sơ biên dịch trước khi script được chạy.

```bash
onion --profile-compile MyScript.on
```

<!-- en: fba10e21f5 -->
### `--profile-format <text|json>`

Chọn đầu ra hồ sơ dạng văn bản hoặc JSON.

```bash
onion --profile-compile --profile-format json MyScript.on
```

<!-- en: 059a245730 -->
### `--profile-output <target>`

Ghi hồ sơ biên dịch ra `stderr`, `stdout` hoặc một đường dẫn tệp.

```bash
onion --profile-compile --profile-format json \
      --profile-output target/script-profile.json \
      MyScript.on
```

<!-- en: 64fc08097a -->
### `--warn <off|on|error>`

Điều khiển việc báo cảnh báo. `error` coi cảnh báo là lỗi biên dịch.

```bash
onion --warn error MyScript.on
```

<!-- en: 5c09e574d1 -->
### `--Wno <codes>`

Tắt những loại cảnh báo cụ thể theo mã hoặc tên.

```bash
onion --Wno W0001,unused-parameter MyScript.on
```

<!-- en: 54583c1024 -->
### `--contract-seed <n>` / `--contract-samples <n>`

Điều khiển cách lấy mẫu một vị từ có tham số (một `static def` nêu `ensures result`). Mẫu thất bại sẽ báo các thiết lập đã tạo ra nó, nên có thể lặp lại chính xác lần chạy; tăng số mẫu sẽ mở rộng phạm vi tìm kiếm.

```bash
onion --contract-samples 500 MyScript.on
```

<!-- en: 6b57343456 -->
### `--contracts <off|check|runtime>`

Chấp nhận các mệnh đề hợp đồng (`requires` và `ensures` trên phương thức, `invariant` và `history` trong lớp) và kiểm tra chúng một cách tĩnh. Đây là tính năng xem trước (RFC #2557). Mặc định là `check`. Với `--contracts off`, một mệnh đề là lỗi có nêu tên cờ này, nên hợp đồng không bao giờ bị âm thầm bỏ qua.

`check` kiểm tra kiểu của các mệnh đề và chạy các phép kiểm tra tĩnh. **Không có gì được áp đặt khi chương trình chạy.** `runtime` làm như vậy và còn giữ một chốt chặn cho mỗi mệnh đề `requires`: khi mệnh đề sai, phương thức ném `onion.ContractViolation` (một `AssertionError`) trước khi phần thân chạy, với mệnh đề và phương thức trong thông báo. Chốt chặn cho `ensures`, `invariant` và `history` chưa được xây dựng. `verify` (chứng minh) là tên dành riêng: dòng lệnh từ chối nó cho đến khi nó kiểm tra được điều gì đó.

```bash
onion --contracts check MyScript.on
```

<!-- en: 11520ca541 -->
### `--effects`

In ra stderr tập hiệu ứng suy ra của từng phương thức đã biên dịch (`read write net exec env clock rand console unknown`; rỗng nghĩa là thuần khiết).

```bash
onion --effects MyScript.on
```

<!-- en: 97bd1080ae -->
### `--stacktrace`

In dấu vết JVM thô cho lỗi lúc chạy không được bắt, thay cho báo cáo chẩn đoán đã trình bày.

```bash
onion --stacktrace MyScript.on
```

<!-- en: b66d7dacbc -->
### `--watch`

Chạy script, rồi tự động chạy lại mỗi khi tệp thay đổi. Lỗi biên dịch và ngoại lệ lúc chạy được in ra mà không dừng vòng theo dõi; nhấn Ctrl-C để dừng.

```bash
onion --watch MyScript.on
```

<!-- en: f8f8c53976 -->
## Phụ thuộc (`//> using dep`)

Script khai báo các thư viện Maven nó cần ngay trong phần đầu của mình, theo cú pháp của scala-cli, thay vì lấy từ `-classpath`:

```onion
//> using dep "org.apache.poi:poi-ooxml:5.5.1"

import { org.apache.poi.xssf.usermodel.XSSFWorkbook }

tool book(dst: String): Int requires { write(dst), unknown } {
  val wb = new XSSFWorkbook()
  wb.createSheet("report").createRow(0).createCell(0).setCellValue("hello")
  val bytes = new java.io.ByteArrayOutputStream()
  wb.write(bytes)
  wb.close()
  Files::writeBytes(dst, bytes.toByteArray())   // the `write(dst)` the tool declares
  return 0
}
```

```bash
onion book.on report.xlsx --plan
```

Thư viện không có trên Maven Central cần thêm kho của nó:

```onion
//> using repository "https://nexus.example.com/repository/maven-public"   // optional
//> using dep "com.example.internal:ledger:2.3.0"
```

- `using dep` nhận một hoặc nhiều tọa độ `"group:artifact:version"`, và `using repository` nhận một hoặc nhiều URL tuyệt đối `http`, `https` hoặc `file`. Giá trị có thể đặt trong ngoặc kép hoặc không, và cho phép `// comment` ở cuối. Cách viết số nhiều `deps` và `repositories` cũng được chấp nhận.
- Các kho được tìm **trước** Maven Central, theo thứ tự viết, đúng như `[[repositories]]` của dự án. Việc phân giải dùng cùng bộ phân giải Apache Ivy như dự án.
- Các jar đã phân giải, kể cả phụ thuộc bắc cầu, đều nằm trong classpath khi biên dịch và khi chạy, kể cả với `--effects`, `--plan`/`--help` của tool, `--watch` và `ONION_DAEMON=1` (daemon biên dịch với cùng các jar).
- Chỉ thị chỉ được đọc từ **khối chú thích đầu tệp**: một dòng `#!` tùy chọn, rồi các dòng trống và chú thích, trước mọi mã. Dòng `//>` ở đó phải là chỉ thị đúng dạng, và dòng `//> using` nằm sau mã là lỗi, không phải chú thích bị bỏ qua. Chỉ thị sai dạng sẽ nêu script, dòng và cột, rồi dừng trước khi biên dịch.
- Phiên bản phải chính xác: khoảng (`[1.0,2.0)`), `latest.*`, `LATEST`, `RELEASE` hoặc `1.+` đều bị từ chối, cũng như cùng một module ở hai phiên bản. Đây là quy tắc mà `[dependencies]` của `onion.toml` áp dụng, từ cùng một đoạn mã, nên tọa độ mà dự án chấp nhận thì script cũng chấp nhận. Dạng `group::artifact` của Scala không được hỗ trợ; hãy viết tên artifact đầy đủ.
- Tiến độ tải được in ra stderr.
- `onionc` đọc cùng các chỉ thị từ những tệp nó biên dịch, qua cùng bộ phân tích và bộ nhớ đệm (xem [trình biên dịch](compiler.md)), và `onionc --print-classpath` in classpath mà chúng phân giải ra.
- Máy chủ ngôn ngữ cũng đọc chúng: một script độc lập được kiểm tra với các jar mà chỉ thị của nó phân giải ra (xem [máy chủ ngôn ngữ](language-server.md)).

**Script không có tệp khóa.** Các chỉ thị cố định từng phụ thuộc trực tiếp, nhưng phiên bản bắc cầu là thứ mà việc phân giải chọn vào lúc đó, nên hai máy có thể chạy cùng một script với các jar bắc cầu khác nhau. Khi điều đó quan trọng, hãy chuyển thành [dự án](project-cli.md): `[dependencies]` trong `onion.toml` cùng một `onion.lock` đã commit.

Để khỏi phân giải phụ thuộc lặp lại, Onion lưu đệm classpath cho mỗi bộ chỉ thị (giá trị băm của các phụ thuộc đã sắp xếp và các kho theo thứ tự) trong `script-deps/` dưới thư mục bộ nhớ đệm của Onion, và dùng lại chừng nào mọi jar trong danh sách vẫn còn. Thư mục bộ nhớ đệm là `$ONION_CACHE_DIR` (hoặc `-Donion.cache.dir`) nếu được đặt, nếu không thì là `%LOCALAPPDATA%\onion\cache` trên Windows, `~/Library/Caches/onion` trên macOS và `$XDG_CACHE_HOME/onion` (`~/.cache/onion`) ở nơi khác. Xóa nó lúc nào cũng an toàn; lần chạy sau sẽ phân giải lại từ đầu.

<!-- en: 634634929b -->
## Đối số của chương trình

Các đối số sau tệp nguồn được truyền cho chương trình của bạn:

```bash
onion MyScript.on arg1 arg2 arg3
```

Truy cập chúng trong mã:

```onion
class MyScript {
  public:
    static def main(args: String[]): void {
      foreach arg: String in args {
        println("Argument: " + arg)
      }
    }
}
```

<!-- en: a6d93a28d8 -->
## Điểm vào

Trình chạy script tự động xác định điểm vào:

<!-- en: 0fee08590f -->
### 1. Phương thức main tường minh

Nếu một lớp có phương thức `main`, đó là điểm vào:

```onion
class MyProgram {
  public:
    static def main(args: String[]): void {
      println("Hello from main method")
    }
}
```

<!-- en: b2b4fb5fbc -->
### 2. Lớp đầu tiên có main

Nếu nhiều lớp có phương thức `main`, phương thức đầu tiên được dùng:

```onion
class First {
  public:
    static def main(args: String[]): void {
      println("This will run")
    }
}

class Second {
  public:
    static def main(args: String[]): void {
      println("This won't run")
    }
}
```

<!-- en: 22b76fffc3 -->
### 3. Khai báo và biểu thức cấp cao nhất

Nếu không có phương thức `main` tường minh, khai báo hoặc biểu thức cấp cao nhất đầu tiên là điểm vào:

```onion
println("Hello, World!")

val x: Int = 10
println("x = " + x)

// These block elements execute immediately
```

<!-- en: 0d19ab4631 -->
## Ví dụ

<!-- en: 7625fa73c2 -->
### Script đơn giản

**hello.on:**
```onion
println("Hello, World!")
```

Chạy:
```bash
$ onion hello.on
Hello, World!
```

<!-- en: a9d9a864ee -->
### Với đối số

**greet.on:**
```onion
class Greeter {
  public:
    static def main(args: String[]): void {
      if args.length > 0 {
        println("Hello, " + args[0] + "!")
      } else {
        println("Hello, stranger!")
      }
    }
}
```

Chạy:
```bash
$ onion greet.on Alice
Hello, Alice!

$ onion greet.on
Hello, stranger!
```

<!-- en: 76b5802a43 -->
### Tính toán nhanh

**calc.on:**
```onion
val a: Int = 10
val b: Int = 20
println("Sum: " + (a + b))
println("Product: " + (a * b))
```

Chạy:
```bash
$ onion calc.on
Sum: 30
Product: 200
```

<!-- en: dbf454e581 -->
### Xử lý tệp

**count_lines.on:**
```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

class LineCounter {
  public:
    static def main(args: String[]): void {
      if args.length == 0 {
        println("Usage: onion count_lines.on <filename>")
        return
      }

      val filename: String = args[0]
      val reader: BufferedReader = new BufferedReader(
        new FileReader(filename)
      )

      var count: Int = 0
      var line: String? = null
      while (line = reader.readLine()) != null {
        count = count + 1
      }

      reader.close()
      println("Lines: " + count)
    }
}
```

Chạy:
```bash
$ onion count_lines.on data.txt
Lines: 42
```

<!-- en: 1a2005bf4e -->
## Biên dịch trong bộ nhớ

Lệnh `onion`:

1. Biên dịch tệp nguồn thành bytecode
2. Nạp các lớp vào bộ nhớ
3. Chạy điểm vào
4. Không tạo tệp `.class`

Rất phù hợp cho:
- Script nhanh
- Thử các đoạn mã
- Công việc tự động hóa
- Chương trình dùng một lần

<!-- en: 18d4e59b02 -->
### Lần chạy thứ hai không biên dịch

`onion` giữ các lớp đã biên dịch của script trong `scripts/` dưới [thư mục bộ nhớ đệm của Onion](#dependencies-using-dep). Script không thay đổi sẽ khởi động từ chúng, chỉ mất khoảng một nửa thời gian.

- Script được biên dịch lại khi văn bản của nó, các tùy chọn, Onion, JDK, hoặc một jar hay tệp lớp mà nó dùng đã thay đổi.
- Cảnh báo được in ở mọi lần chạy, dù có biên dịch hay không.
- Hợp đồng, chẳng hạn một `static def` nêu `ensures result`, được kiểm tra khi biên dịch script, nên không được kiểm tra ở lần chạy dùng lại các lớp.
- `--verbose` và các tùy chọn in thông tin về việc biên dịch luôn biên dịch.
- `ONION_SCRIPT_CACHE=off` tắt tính năng này. Xóa thư mục lúc nào cũng an toàn.

<!-- en: 607dcb0e59 -->
## Nhiều tệp nguồn

`onion` chạy một tệp; những gì theo sau được truyền cho chương trình. Hãy biên dịch các tệp khác trước và đưa các lớp của chúng vào classpath:

```bash
onionc -d classes Utils.on Helper.on
onion -classpath classes Main.on
```

Nếu có hơn vài tệp, hãy tạo một [dự án](project-cli.md): `onion run` biên dịch chúng cùng nhau.

<!-- en: 660ef21289 -->
## Xử lý lỗi

<!-- en: 1e391359c0 -->
### Lỗi biên dịch

```text
$ onion bad_syntax.on
bad_syntax.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "a"
    |              ~~~
1 error to fix.
```

<!-- en: fde959d9ec -->
### Lỗi lúc chạy

```text
$ onion runtime_error.on
runtime_error.on:1: error: division by zero
  1 | def f(n: Int): Int = 10 / n
  (run with --stacktrace for the full JVM trace)
```

[`onion debug`](../guide/debugging.md) chạy script và hiển thị các biến tại nơi nó thất bại.

<!-- en: 7ef9265f9f -->
## Gỡ lỗi với điểm dừng

Trình soạn thảo có thể làm việc này cho bạn: xem [Gỡ lỗi](language-server.md#debugging). Mục này dùng `jdb`.

Mọi trình gỡ lỗi JVM đều có thể dừng script, chạy từng bước và hiển thị các biến. Hãy khởi động script sao cho nó chờ trình gỡ lỗi ở cổng 5005:

```bash
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005" \
  onion script.on
```

Rồi gắn vào từ một terminal khác. `jdb` đi kèm JDK:

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at scriptMain:5
main[1] run
Breakpoint hit: "thread=main", scriptMain.total(), line=5 bci=56
main[1] locals
xs = instance of java.util.ArrayList(id=1438)
sum = 0.0
part = 1.5
main[1] next
```

- Lớp là tên tệp cộng với `Main`: `script.on` trở thành `scriptMain`.
- Mã của lambda nằm trong lớp riêng, chẳng hạn `scriptMain$Closure1`.
- Đừng đặt `ONION_DAEMON` khi gỡ lỗi.

<!-- en: 8887b6ee99 -->
## So sánh với onionc

| Đặc điểm | onion | onionc |
|---------|-------|--------|
| Tạo tệp .class | Không | Có |
| Thực thi | Ngay lập tức | Cần lệnh `java` |
| Trường hợp dùng | Script, thử nghiệm | Môi trường thật, thư viện |
| Tốc độ | Nhanh với chương trình nhỏ | Như nhau sau lần chạy đầu |
| Phân phối | Cần mã nguồn | Có thể phân phối .class/.jar |

<!-- en: f36216fd38 -->
## Thực hành tốt khi viết script

<!-- en: 10122aff01 -->
### Dòng shebang (hệ thống kiểu Unix)

Làm cho script chạy được trực tiếp:

**hello.on:**
```onion
#!/usr/bin/env onion
println("Hello from script!")
```

Cấp quyền thực thi:
```bash
chmod +x hello.on
./hello.on
```

<!-- en: 10c1c14871 -->
### Thông báo lỗi

Đưa ra thông báo lỗi hữu ích:

```onion
class Script {
  public:
    static def main(args: String[]): void {
      if args.length < 2 {
        println("Error: Missing arguments")
        println("Usage: onion script.on <input> <output>")
        return
      }

      // Process arguments...
    }
}
```

<!-- en: cb32a268aa -->
### Mã thoát

Trả về mã thoát phù hợp:

```onion
class Script {
  public:
    static def main(args: String[]): void {
      if args.length == 0 {
        System::exit(1)  // Error
      }

      // Success
      System::exit(0)
    }
}
```

<!-- en: 53810067c8 -->
## Bước tiếp theo

- [Trình biên dịch (onionc)](compiler.md) - Biên dịch thành tệp lớp
- [REPL](repl.md) - Lập trình tương tác
- [Ví dụ](../examples/basic.md) - Script ví dụ
