<!-- en: 2c45f0b593 -->
# Trình biên dịch (onionc)

Lệnh `onionc` biên dịch các tệp nguồn Onion thành tệp lớp JVM.

<!-- en: 27f0dd6101 -->
## Cách dùng

```bash
onionc [options] source files...
```

<!-- en: d3ad6f781e -->
## Tùy chọn

<!-- en: 9c709abea3 -->
### `-classpath <classpath>`

Đặt classpath cho việc biên dịch. Dùng khi mã của bạn tham chiếu đến thư viện Java bên ngoài hoặc các lớp Onion đã biên dịch khác.

```bash
onionc -classpath lib/mylib.jar:lib/other.jar MyProgram.on
```

<!-- en: fd3f230e4a -->
### `-encoding <encoding>`

Chỉ định bảng mã ký tự của các tệp nguồn. Mặc định là UTF-8 trên mọi nền tảng và JDK (kể cả JDK 17, vốn có mặc định của nền tảng là MS932 với thiết lập ngôn ngữ tiếng Nhật trên Windows).

```bash
onionc -encoding UTF-8 MyProgram.on
```

<!-- en: 807e35d023 -->
### `-d <output directory>`

Đặt thư mục đầu ra cho các tệp lớp được tạo. Nếu không chỉ định, các lớp được ghi vào thư mục hiện tại.

```bash
onionc -d build/classes MyProgram.on
```

Các tệp lớp được sắp xếp theo tên mô-đun:
- Hệ thống kiểu Unix: `org/onion_lang/MyClass.class`
- Windows: `org\onion_lang\MyClass.class`

<!-- en: d78d211caf -->
### `-maxErrorReport <count>`

Giới hạn số lỗi biên dịch được báo. Hữu ích với dự án lớn có nhiều lỗi.

```bash
onionc -maxErrorReport 10 MyProgram.on
```

<!-- en: f3aebf03d5 -->
### `-super <super class>`

Chỉ định lớp mà lớp được tổng hợp từ một script cấp cao nhất sẽ mở rộng. Chỉ có ý nghĩa khi mã nguồn không khai báo lớp một cách tường minh.

```bash
onionc -super java.lang.Object MyScript.on
```

<!-- en: 5c30ebce3c -->
### `--verbose`

Hiển thị thời gian của từng giai đoạn biên dịch (phân tích cú pháp, viết lại, kiểm tra kiểu, sinh mã) trong khi chạy.

```bash
onionc --verbose MyProgram.on
```

<!-- en: 90b350455c -->
### `--dump-ast`

In AST đã phân tích ra stderr. Hữu ích khi gỡ lỗi cú pháp và quá trình phân tích.

```bash
onionc --dump-ast MyProgram.on
```

<!-- en: c919c4df01 -->
### `--dump-typed-ast`

In bản tóm tắt AST có kiểu (lớp, trường, phương thức) ra stderr.

```bash
onionc --dump-typed-ast MyProgram.on
```

<!-- en: 42853dd708 -->
### `--profile-compile`

Xuất hồ sơ biên dịch gồm thời gian từng giai đoạn, số tệp nguồn, kích thước classpath và số lớp được tạo.

```bash
onionc --profile-compile MyProgram.on
```

<!-- en: 4640442a00 -->
### `--profile-format <text|json>`

Chọn cách trình bày hồ sơ biên dịch.

```bash
onionc --profile-compile --profile-format json MyProgram.on
```

<!-- en: 3bc02f59e2 -->
### `--profile-output <target>`

Ghi hồ sơ biên dịch ra `stderr`, `stdout` hoặc một đường dẫn tệp.

```bash
onionc --profile-compile --profile-format json \
       --profile-output target/profile.json \
       MyProgram.on
```

<!-- en: 80d3dabfcc -->
### `--warn <off|on|error>`

Điều khiển việc báo cảnh báo. `error` coi cảnh báo là lỗi biên dịch.

```bash
onionc --warn error MyProgram.on
```

<!-- en: 5cc26906b7 -->
### `--Wno <codes>`

Tắt các loại cảnh báo cụ thể theo mã hoặc tên.

```bash
onionc --Wno W0001,unused-parameter MyProgram.on
```

Mỗi mã nhận cả dạng `W####` lẫn tên `--Wno` nêu bên dưới. Mô tả có đánh dấu **(dành riêng)** chỉ một mã mà trình biên dịch chấp nhận ở đây nhưng thực tế không bao giờ báo: chưa có bước nào phát hiện nó, nên tắt nó không có tác dụng gì.

| Mã | Tên | Mô tả |
|------|------|--------------|
| `W0001` | `unused-variable` | Biến không dùng |
| `W0002` | `unused-import` | Import không dùng (dành riêng) |
| `W0003` | `unreachable-code` | Mã không thể chạy tới |
| `W0004` | `deprecated`, `deprecated-feature` | Tính năng lỗi thời (dành riêng) |
| `W0005` | `shadowed-variable` | Biến bị che khuất |
| `W0006` | `unused-parameter` | Tham số không dùng |
| `W0007` | `empty-block` | Khối rỗng (dành riêng) |
| `W0008` | `redundant-cast` | Ép kiểu thừa (dành riêng) |
| `W0009` | `possible-null-deref`, `null-deref` | Có thể truy cập qua null (dành riêng) |
| `W0010` | `unnecessary-conversion` | Chuyển kiểu không cần thiết (dành riêng) |
| `W0011` | `unchecked-cast` | Ép kiểu không được kiểm tra: phép ép kiểu có đối số kiểu mà việc kiểm tra lúc chạy không thể xác minh |
| `W0012` | `null-to-non-nullable` | Gán null cho kiểu không cho phép null |
| `W0013` | `suspicious-interpolation` | Cú pháp nội suy chuỗi đáng ngờ |
| `W0014` | `discarded-toplevel` | Các câu lệnh cấp cao nhất bị bỏ qua vì đã định nghĩa main |
| `W0015` | `platform-unboxing` | Giá trị đóng hộp từ nền tảng bị mở hộp ngầm thành kiểu nguyên thủy không cho phép null |
| `W0016` | `ineffective-tail-recursive` | Có chú giải `@TailRecursive` nhưng không thể tối ưu phương thức hoặc nhóm đệ quy tương hỗ của nó |
| `W0017` | `malformed-effect-table` | Bảng hiệu ứng của jar thư viện sai định dạng và đã bị bỏ qua |
| `W0018` | `foreign-effect-entry` | Bảng hiệu ứng của jar thư viện nêu các lớp nằm ngoài jar; các mục đó đã bị bỏ qua |
| `W0019` | `discarded-builder-result` | Kết quả của một phương thức builder bất biến, hoặc một bản sao đã thay đổi như `xs.sort()` hay `s.trim()`, bị bỏ đi, nên lời gọi không có tác dụng |
| `W0020` | `extension-method-shadowed` | Tên và số tham số của một phương thức mở rộng trùng khớp hoàn toàn với một thành viên có sẵn, nên phần mở rộng không bao giờ được gọi |
| `W0021` | `history-not-proved` | Một phương thức có thể phá vỡ một history; bộ giải đã tìm thấy phản ví dụ |
| `W0022` | `shape-not-sampled` | Hợp đồng của một Shape không được kiểm tra: không thể lấy mẫu kiểu giá trị của nó |
| `W0023` | `predicate-not-run` | Bản dựng không chạy một vị từ hợp đồng hoặc phép kiểm tra khứ hồi của một Shape: nó truy cập ra bên ngoài, hoặc không kết thúc kịp thời |
| `W0024` | `history-not-checked` | Một phương thức ghi vào trường mà một history nêu tên, và không phép kiểm tra nào xác định được history còn đúng hay không |
| `W0025` | `override-breaks-contract` | Một phương thức ghi đè có thể phá vỡ hợp đồng mà nó thừa kế; bộ giải đã tìm thấy phản ví dụ |
| `W0026` | `contract-not-enforced` | Một mệnh đề hợp đồng không được `--contracts runtime` bắt buộc khi chạy |
| `W0028` | `ensures-not-proved` | Một phương thức có thể phá vỡ `ensures` của chính nó; bộ giải đã tìm thấy phản ví dụ |
| `W0030` | `unmarked-nullable-overload` | Một phương thức không có `override` chỉ khác phương thức thừa kế ở `?` hoặc ở việc đóng hộp, nên nó là nạp chồng chứ không phải ghi đè |
| `W0031` | `unknown-import-package` | Một import dùng ký tự đại diện nêu một gói không chứa lớp nào |
| `W0032` | `top-level-val-other-entry` | Không còn được báo: lớp đọc một `val` cấp cao nhất sẽ thấy nó đã được gán |
| `W0033` | `function-type-spelling` | Một kiểu hàm được viết là `Function1[A, B]`; hãy viết `A -> B` (`onion migrate` viết lại giúp) |
| `W0034` | `split-by-pattern` | `split(".")` đọc `.` như một biểu thức chính quy; hãy viết `split(re"\.")` |
| `W0027` | `contract-trusted` | Dựa vào một hợp đồng mà không xác minh nó (`@Trusted`) |

<!-- en: e6b545160f -->
### `--contract-seed <n>` / `--contract-samples <n>`

Điều khiển cách lấy mẫu một vị từ có tham số (một `static def` nêu `ensures result`). Mẫu thất bại báo các thiết lập đã tạo ra nó, nên có thể lặp lại chính xác lần chạy; tăng số mẫu sẽ mở rộng phạm vi tìm kiếm.

```bash
onionc --contract-samples 500 MyProgram.on
onionc --contract-seed 7 MyProgram.on
```

<!-- en: a118d76069 -->
### `--contracts <off|check|runtime>`

Chấp nhận các mệnh đề hợp đồng (`requires` và `ensures` trên phương thức, `invariant` và `history` trong lớp) và kiểm tra chúng một cách tĩnh. Đây là tính năng xem trước (RFC #2557). Mặc định là `check`. Với `--contracts off`, một mệnh đề là lỗi có nêu tên cờ này, nên hợp đồng không bao giờ bị lặng lẽ bỏ qua.

`check` kiểm tra kiểu của các mệnh đề và chạy các phép kiểm tra tĩnh. **Không có gì bị bắt buộc khi chương trình chạy.** `runtime` làm như vậy và còn giữ một chốt bảo vệ cho mỗi mệnh đề `requires`: khi một mệnh đề sai, phương thức ném `onion.ContractViolation` (một `AssertionError`) trước khi phần thân chạy, với mệnh đề và phương thức trong thông báo. Chốt bảo vệ cho `ensures`, `invariant` và `history` chưa được xây dựng. `verify` (chứng minh) là tên dành riêng: dòng lệnh từ chối nó cho đến khi nó thực sự kiểm tra điều gì đó.

```bash
onionc --contracts check MyProgram.on
```

<!-- en: f1e7ca0739 -->
### `--effects`

In ra stderr tập hiệu ứng được suy luận của từng phương thức đã biên dịch (`read write net exec env clock rand console unknown`; rỗng nghĩa là thuần túy).

```bash
onionc --effects MyProgram.on
```

<!-- en: 773f227052 -->
### `-g:none`

Bỏ tên các biến cục bộ khỏi tệp lớp để tệp nhỏ hơn. Trình gỡ lỗi vẫn có thể đi từng bước qua mã nguồn, nhưng không hiển thị biến.

```bash
onionc -g:none MyProgram.on
```

<!-- en: ce5269c1b7 -->
### `--print-classpath`

In classpath dùng để chạy các lớp đã biên dịch rồi thoát mà không biên dịch gì. Dòng này đi ra stdout, phân tách bằng ký tự phân tách đường dẫn của nền tảng (`:`, hoặc `;` trên Windows), và chứa theo thứ tự sau, mỗi mục một lần:

1. thư mục đầu ra: giá trị của `-d`, hoặc `.` khi không có, vì đó là nơi `onionc` ghi các lớp;
2. các mục của `-classpath`, khi có `-classpath`;
3. các jar mà chỉ thị `//> using dep` của các tệp đã cho phân giải ra, kể cả phụ thuộc bắc cầu (xem phần Phụ thuộc bên dưới).

Các chỉ thị được phân giải đúng như khi biên dịch, qua cùng bộ nhớ đệm, nên hỏi trước không tốn thêm gì về sau. Tiến độ tải và lỗi đi ra stderr; chỉ thị sai định dạng hoặc tệp không đọc được sẽ thoát với mã khác không và không in classpath.

```bash
onionc -d out Main.on
java -cp "$(onionc --print-classpath -d out Main.on)" Main
```

<!-- en: 214334d3e4 -->
## Phụ thuộc (`//> using dep`)

`onionc` đọc các chỉ thị `//> using dep` và `//> using repository` của những tệp nó biên dịch, đúng như [trình chạy script](script-runner.md): cùng bộ phân tích, cùng quy tắc phiên bản chính xác, cùng bộ phân giải và cùng bộ nhớ đệm classpath. Các jar đã phân giải, kể cả bắc cầu, được thêm vào classpath biên dịch sau các mục của `-classpath` nếu có.

```onion
//> using dep "com.google.code.gson:gson:2.11.0"

import { com.google.gson.Gson }

class ToJson {
public:
  static def of(value: Object): String { return new Gson().toJson(value) }
}
```

```bash
onionc -d out ToJson.on
```

Khi biên dịch nhiều tệp cùng nhau, các chỉ thị của chúng được **gộp lại**: thư viện mà bất kỳ tệp nào khai báo đều nằm trên classpath của tất cả, và các kho được tìm theo thứ tự các tệp và dòng nêu chúng. Cùng một mô-đun ở hai phiên bản là lỗi, dù hai khai báo nằm trong một hay hai tệp, và lỗi nêu tên cả hai tệp. Lỗi chỉ thị làm `onionc` dừng trước khi biên dịch bất cứ thứ gì.

`onionc` chỉ biên dịch: để chạy các lớp, cùng các jar đó phải nằm trên classpath của `java`. [`--print-classpath`](#--print-classpath) in classpath đó; một [dự án](project-cli.md) (`onion run`) hoặc trình chạy script thì tự thêm giúp bạn.

<!-- en: 0d19ab4631 -->
## Ví dụ

<!-- en: 05cbdf832f -->
### Biên dịch cơ bản

Biên dịch một tệp:

```bash
onionc Hello.on
```

Lệnh này ghi tệp lớp vào thư mục hiện tại. Tệp khai báo `class Hello` cho `Hello.class`. Tệp có câu lệnh của riêng nó cho `HelloMain.class`.

<!-- en: e97095ba33 -->
### Nhiều tệp

Biên dịch nhiều tệp nguồn:

```bash
onionc Person.on Employee.on Manager.on
```

<!-- en: 9d0fb69d31 -->
### Với thư mục đầu ra

Sắp xếp đầu ra:

```bash
onionc -d out/classes src/Main.on src/Utils.on
```

Các tệp lớp xuất hiện trong `out/classes/`.

<!-- en: d481e44220 -->
### Với classpath

Tham chiếu thư viện bên ngoài:

```bash
onionc -classpath lib/gson-2.8.jar:lib/commons-lang.jar \
       src/JsonParser.on
```

<!-- en: 769828c3cc -->
### Ví dụ đầy đủ

```bash
onionc \
  -d build/classes \
  -classpath lib/external.jar \
  -encoding UTF-8 \
  -maxErrorReport 20 \
  src/*.on
```

<!-- en: 32e8559e3a -->
## Chạy chương trình đã biên dịch

Sau khi biên dịch, hãy chạy bằng Java. Chương trình cần `onion.jar`, nằm trong thư mục cài đặt Onion. Trên Windows, hãy viết `;` thay cho `:`.

```bash
# Compile
onionc -d build Main.on

# Run with Java
java -cp "/path/to/onion.jar:build" Main
```

Để phân phối một JAR chạy được bằng `java -jar`, hãy tạo một [dự án](project-cli.md) và dùng `onion package`. Lệnh này đưa các thư viện và phần thời gian chạy của Onion vào JAR.

<!-- en: b44dc46271 -->
## Tổ chức mô-đun

Onion dùng tên mô-đun (gói) tương tự Java:

**MyClass.on:**
```onion
module com.example.myapp

class MyClass {
  public:
    static def main(args: String[]): void {
      println("Hello")
    }
}
```

Biên dịch:
```bash
onionc -d build MyClass.on
```

Đầu ra:
```
build/com/example/myapp/MyClass.class
```

Chạy:
```bash
java -cp "/path/to/onion.jar:build" com.example.myapp.MyClass
```

<!-- en: 83f09968e4 -->
## Lỗi biên dịch

Mỗi lỗi nêu tệp, dòng và cột, mã lỗi và dòng mã nguồn. Thường có kèm gợi ý:

```text
$ onionc BadProgram.on
BadProgram.on:5:18: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  5 |     val n: Int = "a"
    |                  ~~~
BadProgram.on:6:13: [E0002] local variable count is not found.
  hint: `count` is a function. Call it with its arguments, or use it where a function type is written: `val f: A -> B = count`, `xs.map(count)`.
  6 |     println(count)
    |             ~~~~~
BadProgram.on:7:13: [E0005] a method applicable for P.getValue() is not found. Check spelling and argument types.
  7 |     new P().getValue()
    |             ~~~~~~~~~~
3 errors. Start with the first one.
```

`onion explain E0000` giải thích một mã bằng ví dụ. Xem thêm [mã lỗi](../reference/error-codes.md).

<!-- en: 6ee4e3b64f -->
## Biên dịch tăng dần

`onionc` luôn biên dịch tất cả các tệp được chỉ định. Với dự án lớn, hãy cân nhắc:

1. Biến nó thành [dự án](project-cli.md): `onion build` tự tìm mã nguồn và thư viện
2. Biên dịch riêng từng phần, như [mô tả bên dưới](#separate-compilation-and-linking)

<!-- en: 872cba92fc -->
## Tích hợp với công cụ dựng

<!-- en: 3d5bf82102 -->
### Ví dụ Makefile

```makefile
SRC_DIR = src
OUT_DIR = build/classes
SOURCES = $(wildcard $(SRC_DIR)/*.on)

all: compile

compile:
	mkdir -p $(OUT_DIR)
	onionc -d $(OUT_DIR) $(SOURCES)

clean:
	rm -rf $(OUT_DIR)

run: compile
	java -cp "/path/to/onion.jar:$(OUT_DIR)" Main
```

<!-- en: de0889b17a -->
### Ví dụ script shell

```bash
#!/bin/bash

SRC_DIR="src"
OUT_DIR="build/classes"
LIBRARY="lib/gson-2.11.0.jar"
ONION_JAR="/path/to/onion.jar"

mkdir -p "$OUT_DIR"

echo "Compiling Onion sources..."
onionc -d "$OUT_DIR" -classpath "$LIBRARY" "$SRC_DIR"/*.on

if [ $? -eq 0 ]; then
    echo "Compilation successful"
    echo "Running program..."
    java -cp "$ONION_JAR:$OUT_DIR:$LIBRARY" Main
else
    echo "Compilation failed"
    exit 1
fi
```

<!-- en: fded8ae9ad -->
## Đầu ra của trình biên dịch

<!-- en: 90080937b7 -->
### Biên dịch thành công

Không có đầu ra thường nghĩa là thành công:

```bash
$ onionc Hello.on
$ ls
HelloMain.class  Hello.on
```

<!-- en: def7f6bd54 -->
### Lỗi biên dịch

Lỗi và cảnh báo được ghi ra luồng lỗi chuẩn, và mã thoát khác 0. Khi có lỗi, không tệp lớp nào được ghi.

<!-- en: c7a3b6f9d1 -->
## Biên dịch riêng và liên kết

Các đơn vị Onion có thể được biên dịch độc lập và liên kết lúc nạp thông qua classpath, nên bạn không cần mọi mã nguồn trong một lần gọi `onionc`. Hãy biên dịch thư viện, rồi biên dịch các chương trình dùng nó dựa trên các tệp `.class` đã tạo.

Biên dịch thư viện trước:

```onion
// greeter/Greeter.on
class Greeter {
public:
  def this {}
  def greet(name: String): String = "Hello, " + name
}
```

```bash
onionc -d out/lib greeter/Greeter.on
```

Sau đó biên dịch chương trình dùng nó bằng cách đưa đầu ra của thư viện vào classpath:

```onion
// app/Main.on
class Main {
public:
  static def main(args: String[]): void {
    IO::println((new Greeter()).greet("Onion"))
  }
}
```

```bash
onionc -d out/app -classpath out/lib app/Main.on
```

Liên kết là việc của JVM: hãy chạy với mọi thư mục đầu ra (và `onion.jar` cho phần thời gian chạy) trên classpath:

```bash
java -cp onion.jar:out/lib:out/app Main   # prints: Hello, Onion
```

Lớp, giao diện, record, enum, kế thừa, thành viên tĩnh **và kiểu generic** đều vượt qua được ranh giới đơn vị. Kiểu generic giữ các tham số kiểu của nó, vì `onionc` ghi chữ ký generic của JVM vào tệp `.class`:

```bash
onionc -d out/lib Container.on            # class Container[T]
onionc -d out/app -classpath out/lib App.on   # new Container[String](x) resolves
```

Hãy biên dịch các đơn vị theo thứ tự phụ thuộc (một đơn vị phải được biên dịch sau những đơn vị nó tham chiếu). Không có bộ nhớ đệm dựng tăng dần: hãy biên dịch lại những phần phụ thuộc vào một đơn vị khi API công khai của nó thay đổi.

<!-- en: 5ad690b57d -->
## Bước tiếp theo

- [Trình chạy script](script-runner.md) - Chạy trực tiếp script Onion
- [Shell REPL](repl.md) - Lập trình tương tác
- [Biên dịch từ mã nguồn](../contributing/building.md) - Dựng trình biên dịch
