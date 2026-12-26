<!-- en: 592c9d6056 -->
# Viết script

Onion được làm ra để thay thế các script shell khi chúng đã quá lớn so với bash. Trang này giới thiệu bộ công cụ viết script từ đầu đến cuối.

<!-- en: 275a0da261 -->
## Chạy script

```bash
onion script.on arg1 arg2     # compile in memory and run
onion --watch script.on       # rerun on every save
onion repl                    # interactive REPL
```

Script có thể dùng shebang:

```onion
#!/usr/bin/env onion
println("hello")
```

Các câu lệnh cấp cao nhất chạy theo thứ tự; `args` chứa dòng lệnh. Lỗi biên dịch kết thúc với mã khác 0.

<!-- en: fa4e5194d6 -->
## Đối số dòng lệnh

```onion
val opts = Args::parse(args)

if opts.flag("verbose") { ... }          // --verbose (-v is flag("v"))
val out = opts.option("output", "a.txt") // --output=x or --output x
val n = opts.intOption("count", 1)       // numeric with default
val files = opts.positional()            // everything else
```

Hãy hỏi `flag(..)` và `option(..)` **trước** `positional()`. `--verbose a.txt` có thể là một cờ kèm một tệp, hoặc một tùy chọn có giá trị; bộ phân tích quyết định khi bạn hỏi. Nếu chỉ hỏi `flag("verbose")`, `a.txt` sẽ trở về `positional()`. Nếu đọc `positional()` trước, `a.txt` chưa có ở đó.

<!-- en: c64dc96ceb -->
## Chạy lệnh bên ngoài

```onion
val branch = Proc::run("git", "branch", "--show-current")  // capture stdout, throw on failure

val r = Proc::capture("sh", "-c", "ls missing")            // never throws
if r.failed() { println(r.stderr()) }

val code = Proc::exec("make", "build")                     // inherit console, exit status
```

Các biến thể `Proc::runIn(dir, ...)` nhận thư mục làm việc. `Proc::command("make").eachLine { l -> ... }` đưa đầu ra ngay khi nó đến, còn `Proc::command("node", "api.js").start()` chạy một lệnh [song song với script](../reference/stdlib.md#proc-module).

<!-- en: 5c0426ca91 -->
## Câu hỏi, màu sắc và tiến độ

```onion
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }
if Terminal::confirm("Start on #{port}?", true) { println(Terminal::green("started")) }
Terminal::progress("Copying", Files::glob(".", "*.txt")) { f -> Files::copy(f, f + ".bak") }
```

Chúng hoạt động đúng cả trong đường ống lẫn trong CI: không màu, không thanh tiến độ, và câu hỏi có sẵn câu trả lời thì dùng câu đó. Xem [module Terminal](../reference/stdlib.md#terminal-module).

<!-- en: fcc4af613c -->
## Tệp và glob

```onion
val text = Files::readText("config.txt")
Files::writeText("out.txt", text.toUpperCase())

foreach f: String in Files::glob(".", "*.on") {
  println(f)
}
Files::glob("src", "**/*.java")    // recursive
```

<!-- en: 74f8e50199 -->
## JSON và HTTP

```onion
val body = Http::get("https://api.github.com/repos/onion-lang/onion")
val v = Json::value(body)
println(v["name"].asString() + " stars=" + v["stargazers_count"].asInt())
```

`Json::value` trả về một giá trị có thể đi sâu vào: dùng chỉ mục để vào đối tượng và mảng, rồi chuyển đổi bằng `asString` / `asInt` / `asDouble` / `asBoolean`; `isNull()` báo đường dẫn không tồn tại thay vì ném ngoại lệ.

<!-- en: ebf03e4cff -->
## Literal có tiền tố

`re"..."` / `file"..."` / `http"..."` là literal chuỗi THÔ (dấu gạch chéo ngược giữ nguyên, không cần viết `\\d`), được chuyển thành các lời gọi `re(...)`, `file(...)`, `http(...)`:

```onion
val p    = re"\d+-\d+"                        // compiled Pattern
val rows = file"data.csv".csvRows()           // read + RFC 4180 parse, header-mapped
val text = file"notes.txt".text()             // also: lines() / json() / write() / append()
val body = http"https://api.example.com".get() // also: getJson() / post() / postJson()
```

Dạng literal và dạng hàm tương đương nhau, nên với giá trị động chỉ cần dùng `file(path)`.

Tiền tố không giới hạn ở `re`/`file`/`http`: **bất kỳ định danh nào** theo ngay sau bởi một chuỗi thô đều là literal có tiền tố, được chuyển thành `prefix("...")`. Vì vậy bạn có thể tạo tiền tố riêng bằng cách định nghĩa hàm có tên đó, không cần cơ chế nào khác:

```onion
def sql(query: String): String = "[SQL] " + query.trim()
def money(raw: String): Double = Double::parseDouble(raw.substring(1))

sql"SELECT * FROM users WHERE id = 5"   // -> sql("SELECT ...")
money"$19.99"                            // -> money("$19.99") -> 19.99
```

Định danh phải đứng sát dấu nháy (`prefix"..."`); nếu có khoảng trắng (`prefix "..."`) thì đó là định danh thông thường rồi đến một chuỗi. Từ khóa dành riêng đứng sát chuỗi không bị ảnh hưởng: `return"x"` vẫn là `return "x"`, không phải lời gọi có tiền tố. Tiền tố chưa định nghĩa là lỗi "không tìm thấy phương thức" thông thường, không phải lỗi từ vựng.

<!-- en: d2171cc26b -->
## Record gắn mẫu

Gắn biểu thức chính quy vào record, và một bộ phân tích có kiểu sẽ được sinh ra từ hình dạng đó; các nhóm bắt giữ được chuyển thành kiểu của các thành phần:

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val hits = Access::parseAll(file"access.log".text())   // List[Access], bad lines skipped
val one  = Access::parse(line)                          // Access? (null on no match)
```

Để biết vì sao một dòng thất bại thay vì chỉ nhận `null`, hãy dùng mệnh đề `shape`. Hướng dẫn về shape có bảng cho biết [nên dùng cách nào](shapes.md#from-re-or-shape).

<!-- en: 6014fea5de -->
## Sinh mã tuần tự hóa bằng `derive!`

`derive!(Json)` / `derive!(Yaml)` sinh cả hai chiều của một định dạng từ hình dạng của record, không cần viết tay bộ tuần tự hóa. `derive!` là macro (dấu `!` cho biết nó được khai triển tại nơi dùng), không phải type class. Ghi bằng `u.toJson()` và đọc bằng `User::fromJson(s)`.

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

u.toJson()                   // {"name":"ko","age":3}
val a = User::fromJson(s)    // User?  (null on bad input)
u.toYaml()                   // name: ko\nage: 3
val b = User::fromYaml(s)    // User?
```

Mọi định dạng dùng chung một lõi `toMap` / `fromMap`, nên để thêm định dạng chỉ cần một kiểu trong thư viện chuẩn có `parse` / `stringify` trên `Map` chung; macro không đổi. `derive!(...)` và mệnh đề `from re"..."` có thể cùng có trên một record. Các kiểu thành phần được hỗ trợ là các kiểu vô hướng String / Int / Long / Double / Float / Boolean / Short / Byte, enum, giá trị `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, và `T?` của chúng; danh sách hoặc record lồng nhau là lỗi biên dịch (E0062). Dấu hiệu không nhận ra là E0063.

<!-- en: 57c99ab3eb -->
## Kiểm tra chạy khi build

Mỗi lần build script, trình biên dịch chạy các `static def` trả về `Boolean` và có ghi `ensures result`. Đặc tả nằm cạnh mã, không nằm trong bộ kiểm thử riêng:

```onion
record Pt(x: Int, y: Int) from re"(-?\d+),(-?\d+)" {
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::parse(Pt::format(p)) == p
  static def parsesThreeFour(): Boolean
    ensures result
    = Pt::parse("3,4") == new Pt(3, 4)
}
```

- **Không có tham số:** phương thức phải trả về `true`.
- **Có tham số:** trình biên dịch sinh các giá trị mẫu, và phương thức phải trả về `true` với tất cả. `roundtrip` kiểm tra rằng `parse` đọc lại được những gì `format` đã ghi.
- **Kiểm tra thất bại** là lỗi biên dịch (E0113). Thông báo cho thấy các giá trị gây thất bại.
- **Kiểu tham số không sinh mẫu được** cũng là E0113, chứ không bị bỏ qua trong im lặng.

<!-- en: 3ba22ea000 -->
## Toán tử pipeline

`e |> f` gọi `f(e)`; `e |> f(a)` chèn `e` làm đối số đầu tiên. Xuống dòng trước `|>` sẽ nối tiếp pipeline:

```onion
file"access.log".lines()
  .map { l -> classify(l) }
  .groupBy { c -> c }
  .mapValues { xs -> xs.size }
  |> println
```

<!-- en: 12f5a57859 -->
## CLI tự động

`main` cấp cao nhất với các tham số có kiểu tự sinh toàn bộ giao diện dòng lệnh: tham số bắt buộc là đối số theo vị trí, tham số có giá trị mặc định trở thành cờ `--name` (mặc định kiểu `Boolean` trở thành công tắc), và khi có lỗi thì một dòng hướng dẫn sử dụng được sinh ra:

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void {
  var msg = "hello " + name + " x" + count
  if loud { msg = msg.toUpperCase() }
  println(msg)
}
```

```console
$ onion greet.on world --count 5 --loud
HELLO WORLD X5
$ onion greet.on world --count=5 --loud     # --name=value form works too
HELLO WORLD X5
$ onion greet.on --help                      # prints usage and exits 0
usage: greet.on <name> [--count VALUE] [--loud] [--help]
$ onion greet.on
error: missing argument: name
usage: greet.on <name> [--count VALUE] [--loud] [--help]
```

Cờ nhận cả `--name value` lẫn `--name=value`; `--help` (hoặc `-h`) in hướng dẫn đã sinh rồi thoát. Tham số camelCase cũng là cờ kebab-case: `def main(makeSample: Boolean = false)` nhận `--make-sample` (hiện trong hướng dẫn) và `--makeSample`.

`List` nhận nhiều giá trị. Không có giá trị mặc định, nó gom các đối số còn lại; có giá trị mặc định, nó là một cờ có thể lặp lại:

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void {
  println("#{files.size} files, tags #{tags}, depth #{depth}")
}
```

```console
$ onion index.on a.md b.md --tags x --tags y
2 files, tags [x, y], depth 3
```

`Int` mà `main` trả về là mã thoát, nên shell hoặc tác vụ CI nhận biết được thất bại:

```onion
def main(path: String): Int {
  if !Files::exists(path) {
    System::err.println("no such file: " + path)
    return 1
  }
  println(Files::readLines(path).size)
  return 0
}
```

<!-- en: eccfe8ed0f -->
## Kết hợp tất cả

```onion
#!/usr/bin/env onion
record Hit(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

def main(log: String, minStatus: Int = 500): void {
  Hit::parseAll(file(log).text())
    .filter { h -> h.status() >= minStatus }
    .groupBy { h -> h.path() }
    .mapValues { xs -> xs.size }
    |> println
}
```
