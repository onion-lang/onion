<!-- en: 30948890a4 -->
# Ví dụ viết script và CLI

Onion phù hợp với script dòng lệnh và các việc tự động hóa nhỏ. Trang này trình bày các mẫu thực tế để phân tích đối số, chạy tiến trình và đọc ghi tệp.

<!-- en: cc857aecb2 -->
## Phân tích đối số dòng lệnh

Dùng module `Args` để phân tích cờ, tùy chọn và đối số theo vị trí.

```onion
val parsed = Args::parse(args)

val name: String = parsed.option("name", "World")
val count: Int = parsed.intOption("count", 1)
val verbose: Boolean = parsed.flag("verbose")
val rest: List[String] = parsed.positional()

if verbose {
  println("name=" + name + " count=" + count)
}

for var i: Int = 0; i < count; i = i + 1 {
  println("Hello, " + name + "!")
}
```

Chạy bằng:

```bash
onion greet.on --name Alice --count 3 --verbose
```

<!-- en: 251f0aaa47 -->
## Đọc và ghi tệp

Dùng literal tài nguyên `file"..."`, hoặc hàm `file(...)` cho đường dẫn động.

```onion
val content: String = file("input.txt").text()
println("Read " + content.length() + " characters")

file("output.txt").write("Hello from Onion\n")
```

Tệp CSV cũng được hỗ trợ:

```onion
val rows: List[Map[String, String]] = file("data.csv").csvRows()
foreach row: Object in rows {
  val m = row as Map
  println("name=" + m.get("name") + " age=" + m.get("age"))
}
```

<!-- en: d7aed3cb24 -->
## Chạy lệnh shell

Module `Proc` giúp dễ dàng chạy chương trình bên ngoài và lấy kết quả xuất.

```onion
val result = Proc::capture("git", "status")
if result.succeeded() {
  println(result.stdout())
} else {
  println("failed: " + result.stderr())
}
```

Bạn cũng có thể chạy đường ống qua shell:

```onion
val sorted = Proc::capture("sh", "-c", "cat words.txt | sort | uniq -c")
println(sorted.stdout())
```

<!-- en: 223a3c8ce8 -->
## Import tĩnh để script gọn hơn

Import từng phương thức tĩnh để khỏi lặp lại tên lớp:

```onion
import { java.lang.Math::max; java.lang.Math::min; }

println(max(10, 20))
println(min(10, 20))
```

Bạn cũng có thể import mọi thành viên tĩnh của một lớp:

```onion
import { java.lang.Math }

println(max(10, 20))
println(Math::PI)
```

<!-- en: 6c7c37b0c4 -->
## Ví dụ hoàn chỉnh: CLI và tệp cấu hình

**`ConfigApp.on`** kết hợp việc phân tích đối số với một tệp cấu hình YAML.

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

def defaultConfig(): ServerConfig {
  return new ServerConfig("localhost", 8080, false)
}

val parsed = Args::parse(args)
val configPath: String = parsed.option("config", "")
val portOverride: Int = parsed.intOption("port", -1)
val debugFlag: Boolean = parsed.flag("debug")

val base: ServerConfig =
  if configPath.length() > 0 {
    val loaded = ServerConfig::fromYaml(file(configPath).text())
    if loaded != null { loaded } else { defaultConfig() }
  } else {
    defaultConfig()
  }

val port = if portOverride >= 0 { portOverride } else { base.port() }
val debug = if debugFlag { true } else { base.debug() }

println("host=" + base.host())
println("port=" + port)
println("debug=" + debug)
```

Chạy bằng:

```bash
onion ConfigApp.on --config server.yaml --port 9000 --debug
```

<!-- en: 6b3779d669 -->
## Ví dụ đường ống tiến trình

**`ShellPipeline.on`** chạy `wc`, `sort` và `head` thành một đường ống.

```onion
val inputPath = "words.txt"

val countResult = Proc::capture("wc", "-l", inputPath)
println("wc exit=" + countResult.status() + " out=" + countResult.stdout().trim())

val pipelineResult = Proc::capture("sh", "-c", "sort " + inputPath + " | head -n 3")
println(pipelineResult.stdout())
```

<!-- en: b5a512c21c -->
## Bộ đổi đơn vị với phương thức mở rộng

**`UnitConverter.on`** dùng phương thức mở rộng để thêm phép đổi đơn vị vào `Double`.

```onion
extension Double {
  def celsiusToFahrenheit(): Double {
    return this * 9.0 / 5.0 + 32.0
  }
  def kilometersToMiles(): Double {
    return this * 0.621371
  }
  def rounded(decimals: Int): Double {
    val factor = Math::pow(10.0, decimals as Double)
    return (Math::round(this * factor) as Double) / factor
  }
}

val celsius = 25.0
println(celsius + "C = " + celsius.celsiusToFahrenheit().rounded(2) + "F")
```

<!-- en: 841fe08d68 -->
## Đọc log và báo các dòng không đọc được

`parseAll` bỏ dòng sai định dạng mà không để lại dấu vết. Shape trả về một `Outcome` cho mỗi dòng, nên bạn có cả các dòng đọc được lẫn lý do các dòng còn lại thất bại, kèm số dòng.

**`LogLines.on`**

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}

def main(): void {
  val log = "10.0.0.1 GET /a 200\nbroken line\n10.0.0.2 GET /b 404"
  val each = Access::common().eachLine(log, Origin::atLine("access.log", 1))

  val rows = Outcome::values(each)
  val bad = Outcome::defects(each)

  println(rows.size + " read, " + bad.size + " not read")
  foreach d: Defect in bad {
    println("  line " + d.origin().line() + ": " + d.expected())
  }

  val first = rows[0] as Access
  println(Access::common().print(first))
}
```

<!-- en: 722b67310f -->
## Sửa cấu hình mà không làm hỏng nó

**ConfigEdit.on**

```onion
record Server(host: String, port: Int, debug: Boolean) {
  shape cfg = config
}

tool setport(path: String, port: Int): Int
  requires { read(path), write(path), console }
{
  val read = file(path).readLossless(Server::cfg())
  if read.isBad() { return 1 }
  val out = read.get().edit { v -> v.copy(port = port) }.render()
  Files::writeText(path, out)
  IO::println("port -> " + port)
  return 0
}
```

Chú thích, dòng trống, thứ tự khóa, khoảng trắng và khóa không nhận ra đều được giữ nguyên; `diff` chỉ cho thấy một dòng. `--plan` cho thấy thao tác đọc và ghi trước khi có gì xảy ra.

<!-- en: 33ccf282a7 -->
## Bước tiếp theo

- [Ví dụ JSON và HTTP](json-http.md) - Viết script với mạng và định dạng dữ liệu
- [Ví dụ xử lý lỗi](error-handling.md) - Kiểm tra dữ liệu nhập và xử lý thất bại
- [Công cụ: Trình chạy script](../tools/script-runner.md) - Chạy script trực tiếp
