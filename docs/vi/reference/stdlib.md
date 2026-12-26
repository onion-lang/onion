<!-- en: 1e31a587ce -->
# Thư viện chuẩn

Thư viện chuẩn của Onion gồm các module và giao diện có sẵn cho những việc thường gặp.

<!-- en: 614d36526c -->
## Tổng quan các module

| Lĩnh vực | Module |
|------|---------|
| **Vào/ra và hệ thống** | `IO` (console), `Terminal` (câu hỏi, màu sắc, tiến độ), `Files` (tệp và đường dẫn), `FileResource` (literal `file"…"`), `Resources` (các hàm trần đứng sau literal `file"…"`/`http"…"`/`re"…"`), `System`, `Proc` (tiến trình con), `Args` (dòng lệnh), `Cli` (phần chạy của auto-CLI) |
| **Mạng** | `Http` (client HTTP), `Url` (địa chỉ theo từng phần), `HttpResource` (literal `http"…"`), `Net` (socket TCP), `Server` (máy chủ HTTP), `WebApi` (API JSON có kiểu cho ứng dụng một trang), `Sessions` (ai đang đăng nhập), `RateLimit` (một việc được thử bao nhiêu lần) |
| **Kho dữ liệu** | `Db` (SQL qua JDBC) |
| **Tệp nén** | `Archive` (zip, gzip) |
| **Đồng thời** | `Future`, `Concurrent` (pool, việc lặp lại, bộ đếm, khóa, kênh) |
| **Tập hợp** | [phương thức của tập hợp](#collection-methods) (map/filter/fold, chunked/windowed, sumBy/maxBy), [phương thức của `Iterable`](#iterable-methods), [phương thức của `Map`](#map-methods), [phương thức của `Set`](#set-methods), `Range` (kiểu của literal `a..b`/`a..<b`), [`Lazy`](#lazy) (từng giá trị một), `Pair` (hai giá trị có kiểu) |
| **Văn bản** | `Strings` (chữ hoa/thường, tách, đệm, phân tích), `Text` (xuống dòng/thụt lề/bảng), `Regex` |
| **Số** | [phương thức của số](#number-methods) (`n.abs()`, `d.round(2)`), `Math`, `OnionMath` (lượng giác hyperbolic, `clamp`, `hypot`), `Stats` (tổng/trung bình/trung vị/độ lệch chuẩn), `Format` (nhóm chữ số, byte, khoảng thời gian) |
| **Định dạng dữ liệu** | `Json`, `Yaml`, `Toml`, `Xml`, `Csv`, `Config` (đọc cấu hình bằng đường dẫn có dấu chấm) |
| **Mã hóa ký tự** | `Codec` (base64/hex/url), `Hash` (md5/sha256/…) |
| **Lập trình hàm** | `Option`, `Result`, `Future`, `Outcome` + `Defect` (đọc dữ liệu bên ngoài) |
| **Vị trí** | `Origin` (một giá trị đến từ đâu trong văn bản đã đọc) |
| **Ranh giới** | `Shape` + `Shapes` (văn bản <-> giá trị có kiểu), `Scalars`, `Lossless` + `Residue` (thấu kính trên một shape không mất mát, giữ nguyên khi đọc rồi ghi lại) |
| **Ngày giờ và ngẫu nhiên** | `DateTime`, `Rand` (chọn/xáo trộn/lấy mẫu/uuid) |
| **Kiểm thử và đo thời gian** | `Assert`, `Timing` |
| **Nhật ký** | `Log` (mức, thời gian, dòng văn bản hoặc JSON) |

Phần lớn tiện ích không chỉ là lời gọi tĩnh `Module::` mà còn viết được thành chuỗi phương thức: tập hợp (`list.filter { ... }.map { ... }`, `m.mapValues { ... }`), chuỗi (`"s".capitalize()`), băm và mã hóa (`"pw".sha256()`, `"x".base64Encode()`), dàn trang văn bản (`text.wrap(40)`), tổng hợp số (`nums.sum()`, `nums.average()`) và định dạng số (`(1536L).bytes()`, `(21L).ordinal()`).

<!-- en: 2bafa4604c -->
## Module IO

Các thao tác nhập và xuất trên console.

Đầu vào chuẩn được giải mã theo UTF-8 khi nó là pipe hoặc tệp, trên mọi JDK; console Windows được giải mã theo bảng mã riêng của nó (xem [Mã hóa ký tự của console](../getting-started/installation.md#console-encoding-windows)).

<!-- en: 39ad26599b -->
### IO::println

In một dòng ra đầu ra chuẩn:

```onion
IO::println("Hello, World!")
IO::println("Value: " + value)
IO::println()                          // an empty line
```

<!-- en: 7369e3ff67 -->
### IO::print

In mà không xuống dòng:

```onion
IO::print("Enter name: ")
val name: String = IO::readln()
```

<!-- en: 25a8c9f1e5 -->
### IO::readln

Đọc một dòng người dùng nhập:

```onion
val name: String = IO::readln("What's your name? ")
IO::println("Hello, " + name)
```

`IO::input(prompt)` là cùng thao tác đó, gọi trực tiếp bằng tên này; `readln(prompt)` được viết dựa trên nó:

```onion
val name: String = IO::input("What's your name? ")
```

<!-- en: 3b065dfa09 -->
### IO::readLine

Đọc một dòng từ đầu vào chuẩn, hoặc `null` khi hết đầu vào. `IO::readln()` (không có lời nhắc) là tên khác của nó:

```onion
val line: String? = IO::readLine()
```

<!-- en: 2420f4df18 -->
### IO::readAll

Đọc toàn bộ phần còn lại của đầu vào chuẩn thành một chuỗi:

```onion
val everything: String = IO::readAll()
```

<!-- en: 996f79017c -->
### Xuất có định dạng

```onion
IO::printf("%s is %d\n", "age", 30)
val s: String = IO::format("%.2f", 3.14159)
```

<!-- en: 5370d55985 -->
### Xuất lỗi (stderr)

```onion
IO::eprint("warning: ")
IO::eprintln("disk almost full")
IO::eprintf("failed after %d retries\n", 3)
```

<!-- en: fbb924f535 -->
### Nhập có kiểu

Đọc một dòng và phân tích thành một kiểu cụ thể, ném ngoại lệ khi dữ liệu không hợp lệ. Mỗi hàm có một bản nạp chồng in lời nhắc trước:

```onion
val age: Int = IO::readInt("Age: ")
val price: Long = IO::readLong("Price: ")
val ratio: Double = IO::readDouble("Ratio: ")
val ok: Boolean = IO::readBoolean("Continue? ")  // accepts true/yes/1, false/no/0
```

<!-- en: 11de23a8dc -->
### Nhập an toàn

Giống các hàm đọc có kiểu ở trên, nhưng trả về `null` thay vì ném ngoại lệ khi dữ liệu không hợp lệ hoặc hết luồng:

```onion
val n: Int? = IO::tryReadInt("N: ")
val d: Double? = IO::tryReadDouble("D: ")
val l: Long? = IO::tryReadLong("L: ")
```

<!-- en: 07a1cb0ca9 -->
### Vào/ra theo dòng

```onion
val lines: List[String] = IO::readLines()  // reads until end of input
IO::eachLine { line -> IO::println(line) } // applies a callback to each remaining line
IO::printLines(["a", "b", "c"])            // one item per line
IO::printAll("a", "b", "c")                // varargs form of printLines
```

<!-- en: d34c4c4667 -->
### Tiện ích

```onion
IO::flush()    // flushes standard output
IO::newline()  // prints a blank line
IO::clear()    // clears the terminal screen (ANSI escape codes)
```

<!-- en: 47446c8cba -->
## Module Terminal

Dành cho lệnh trò chuyện với người chạy nó: câu hỏi, màu sắc và tiến độ (`onion.Terminal`).

```onion
val name = Terminal::ask("Project name?", "demo")            // an empty answer is "demo"
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }   // Int; asks again until it is one
val plan = Terminal::choose("Which plan?", ["free", "pro"])  // by number or by text
if Terminal::confirm("Delete 3 files?", false) { println("deleted") }
val key = Terminal::password("API key?")                     // not shown while typing
```

| Câu hỏi | Cho |
|---|---|
| `Terminal::ask(q)` | một văn bản không rỗng |
| `Terminal::ask(q, preset)` | văn bản đó, hoặc `preset` |
| `Terminal::ask(q) { s -> ... }` | thứ mà khối đưa ra. Gặp `null` hoặc `IllegalArgumentException` thì hỏi lại |
| `Terminal::confirm(q)`, `Terminal::confirm(q, preset)` | một `Boolean`, từ `y`/`yes`/`n`/`no` |
| `Terminal::choose(q, choices)`, `Terminal::choose(q, choices) { c -> label }` | một trong các lựa chọn |
| `Terminal::password(q)` | văn bản, đúng như đã gõ |

- Câu hỏi và tiến độ đi ra luồng lỗi chuẩn, nên `tool > out.txt` chỉ giữ kết quả.
- Chúng cũng hoạt động từ đường ống: `yes | tool`. Khi đầu vào hết, câu hỏi có sẵn câu trả lời thì dùng câu đó. Các câu khác ném `UncheckedIOException`.
- `Terminal::isInteractive()` là false khi đầu vào hoặc đầu ra là đường ống hay tệp.

<!-- en: 9351fd6a07 -->
### Màu sắc

```onion
println(Terminal::green("ok") + " " + Terminal::bold("3 files") + " " + Terminal::gray("(1.2 s)"))
println(Text::table([[Terminal::red("failed"), "2"], [Terminal::green("passed"), "40"]]))   // columns still line up
```

- `Terminal::red`, `Terminal::green`, `Terminal::yellow`, `Terminal::blue`, `Terminal::magenta`, `Terminal::cyan`, `Terminal::gray`, `Terminal::bold`, `Terminal::dim`, `Terminal::underline` nhận bất kỳ giá trị nào và cho ra một `String`.
- Chúng chỉ tô màu trong terminal. `NO_COLOR=1` tắt màu, `FORCE_COLOR=1` bật màu cho đường ống.
- `Terminal::useColor(false)` dành cho cờ `--no-color` của riêng bạn; `Terminal::useColor(null)` quay lại theo môi trường. `Terminal::usesColor()` cho biết đang ở trường hợp nào.
- `Terminal::plain(text)` bỏ màu đi.

<!-- en: 6a4e21f2b6 -->
### Tiến độ

```onion
val files = ["a.txt", "b.txt"]
Terminal::progress("Copying", files) { f -> Thread::sleep(10L) }

try (val bar = Terminal::progress("Fetching", files.size)) {
  files.parallelMap(8) { f -> bar.step(); f.length() }
  bar.println("all fetched")              // a line above the bar
}
```

`Terminal::progress` vẽ một thanh kèm thời gian còn lại. Không có terminal, như trong CI, nó không vẽ gì. Nhiều luồng có thể gọi `step()` hoặc `step(n)`. `done()` là số đếm tính đến lúc đó.

<!-- en: 3ab4d7333a -->
## Module System

Truy cập các thao tác mức hệ thống qua lớp `System` của Java.

<!-- en: 22479f92d5 -->
### System::out

Luồng đầu ra chuẩn:

```onion
System::out.println("Direct system output")
System::out.print("No newline")
```

<!-- en: 0382e99349 -->
### System::in

Luồng đầu vào chuẩn:

```onion
import {
  java.io.BufferedReader;
  java.io.InputStreamReader;
}

val reader: BufferedReader = new BufferedReader(
  new InputStreamReader(System::in)
)
```

<!-- en: d7aee0d3a2 -->
### System::currentTimeMillis

Lấy thời gian hiện tại tính bằng mili giây:

```onion
val time: Long = System::currentTimeMillis()
IO::println("Current time: " + time)
```

<!-- en: 0aec2e9e43 -->
### System::getProperty

Lấy thuộc tính hệ thống:

```onion
val os: String = System::getProperty("os.name")
val user: String = System::getProperty("user.name")
val home: String = System::getProperty("user.home")
```

<!-- en: 9be5228b6f -->
### System::exit

Thoát chương trình:

```onion
System::exit(0)  // Success
System::exit(1)  // Error
```

<!-- en: 3574ea9dc5 -->
## Module Math

Các phép toán qua lớp `Math` của Java.

<!-- en: b89dd99611 -->
### Math::random

Tạo số ngẫu nhiên từ 0.0 đến 1.0:

```onion
val r: Double = Math::random()
val randomInt: Int = (Math::random() * 100) as Int
```

<!-- en: 9f62a0c5e7 -->
### Math::sqrt

Căn bậc hai:

```onion
val result: Double = Math::sqrt(16.0)  // 4.0
```

<!-- en: 57f8e9631d -->
### Math::pow

Lũy thừa:

```onion
val result: Double = Math::pow(2.0, 3.0)  // 8.0
```

<!-- en: 2829065d3a -->
### Math::abs

Giá trị tuyệt đối:

```onion
val abs1: Int = Math::abs(-10)     // 10
val abs2: Double = Math::abs(-3.14)  // 3.14
```

<!-- en: 26e83fdde1 -->
### Math::max / Math::min

Lớn nhất và nhỏ nhất:

```onion
val max: Int = Math::max(10, 20)    // 20
val min: Int = Math::min(10, 20)    // 10
```

<!-- en: ba671f31a5 -->
### Math::floor / Math::ceil / Math::round

Các hàm làm tròn:

```onion
val floor: Double = Math::floor(3.7)  // 3.0
val ceil: Double = Math::ceil(3.2)    // 4.0
val round: Long = Math::round(3.5)    // 4
```

<!-- en: 6efee13ef6 -->
### Math::sin / Math::cos / Math::tan

Các hàm lượng giác (radian):

```onion
val sine: Double = Math::sin(Math::PI / 2)    // 1.0
val cosine: Double = Math::cos(0.0)           // 1.0
val tangent: Double = Math::tan(Math::PI / 4) // 1.0
```

<!-- en: 8c5fb05fb7 -->
### Hằng số của Math

```onion
val pi: Double = Math::PI       // 3.14159...
val e: Double = Math::E         // 2.71828...
```

<!-- en: afc061556d -->
## Phương thức của số {: #number-methods }

`Int`, `Long` và `Double` có các phép tính thông dụng dưới dạng phương thức, nên viết được trong một chuỗi lời gọi.

```onion
(-3).abs()              // 3
10.max(3)               // 10, also min
120.clamp(0, 100)       // 100, the nearest value of the range
2.pow(10)               // 1024, an Int
255.toRadix(16)         // "ff"; the other way is "ff".toInt(16)
12.gcd(18)              // 6, the greatest common divisor
2.345.round(2)          // 2.35, a half away from zero
2.5.round()             // 3, a Long
2.0.sqrt()              // 1.4142135623730951, also floor, ceil, pow
2.9.toInt()             // 2, also toLong, toDouble
```

- `abs` và `pow` của một `Int` hoặc `Long` ném `ArithmeticException` khi kết quả không vừa.
- `min` và `max` của hai kiểu khác nhau cho kiểu rộng hơn: `5.max(2.5)` là một `Double`.
- `-3.abs()` là `-(3.abs())`. Hãy đặt literal âm trong ngoặc đơn.
- `toInt` và `toLong` bỏ phần thập phân, và ném `ArithmeticException` khi kiểu không chứa được giá trị. `(n as Int)` không bao giờ ném ngoại lệ: nó cho giá trị gần nhất hoặc giá trị đã quay vòng.
- Với tiền, hãy dùng `BigDecimal`: `round(2)` vẫn cho một `Double` nhị phân.

<!-- en: dc00fb8fd5 -->
## Module OnionMath

Một module số trong `onion.*`, tách biệt với `Math` của JDK. Nó có lượng giác hyperbolic, làm tròn và giới hạn an toàn, và `Double` ngẫu nhiên. Để có `Int` ngẫu nhiên trong một khoảng, hãy dùng `Rand::nextInt(min, max)`. Module được import mặc định như phần còn lại của thư viện chuẩn, nên không cần import riêng.

<!-- en: c582da3262 -->
### OnionMath::sin / OnionMath::cos / OnionMath::tan / OnionMath::asin / OnionMath::acos / OnionMath::atan / OnionMath::atan2

Các hàm lượng giác và lượng giác ngược (radian):

```onion
val sine: Double = OnionMath::sin(OnionMath::PI / 2)     // 1.0
val angle: Double = OnionMath::atan2(1.0, 1.0)           // pi/4
```

<!-- en: ffb5ceb401 -->
### OnionMath::sinh / OnionMath::cosh / OnionMath::tanh

Các hàm lượng giác hyperbolic:

```onion
val h: Double = OnionMath::sinh(1.0)
```

<!-- en: 535e2ac67c -->
### OnionMath::exp / OnionMath::log / OnionMath::log10

Hàm mũ và logarit:

```onion
val e2: Double = OnionMath::exp(1.0)     // e
val l: Double = OnionMath::log(OnionMath::E)   // 1.0
val l10: Double = OnionMath::log10(100.0)      // 2.0
```

<!-- en: 5daa5fdadd -->
### OnionMath::pow / OnionMath::sqrt / OnionMath::cbrt

Lũy thừa và căn:

```onion
val cube: Double = OnionMath::pow(2.0, 3.0)  // 8.0
val root: Double = OnionMath::sqrt(16.0)     // 4.0
val croot: Double = OnionMath::cbrt(27.0)    // 3.0
```

<!-- en: 823bd1e65e -->
### OnionMath::abs / OnionMath::absFloat / OnionMath::absInt / OnionMath::absLong

Giá trị tuyệt đối, theo kiểu nguyên thủy:

```onion
val a1: Double = OnionMath::abs(-3.14)
val a2: Int = OnionMath::absInt(-10)      // 10
val a3: Long = OnionMath::absLong(-10L)   // 10
```

<!-- en: 49afda629a -->
### OnionMath::min / OnionMath::minInt / OnionMath::minLong / OnionMath::max / OnionMath::maxInt / OnionMath::maxLong

Nhỏ nhất và lớn nhất, theo kiểu nguyên thủy:

```onion
val lo: Int = OnionMath::minInt(10, 20)   // 10
val hi: Int = OnionMath::maxInt(10, 20)   // 20
```

<!-- en: b06231bf12 -->
### OnionMath::floor / OnionMath::ceil / OnionMath::round / OnionMath::roundFloat

Các hàm làm tròn:

```onion
val f: Double = OnionMath::floor(3.7)     // 3.0
val c: Double = OnionMath::ceil(3.2)      // 4.0
val r: Long = OnionMath::round(3.5)       // 4
val rf: Int = OnionMath::roundFloat(3.5f) // 4
```

<!-- en: 688d0a61ab -->
### OnionMath::random

Một `Double` ngẫu nhiên, được trình kiểm tra hiệu ứng theo dõi như hiệu ứng `Rand`. Để có `Int` ngẫu nhiên trong một khoảng, hãy dùng `Rand::nextInt(min, max)` (bên dưới); `max` của nó không nằm trong khoảng.

```onion
val r: Double = OnionMath::random()          // [0.0, 1.0)
val n: Int = Rand::nextInt(1, 11)            // 1 to 10
```

<!-- en: 09882c8a58 -->
### OnionMath::signum / OnionMath::signumFloat

Dấu của một số (`-1.0`, `0.0` hoặc `1.0`):

```onion
val s: Double = OnionMath::signum(-5.0)   // -1.0
```

<!-- en: d6ff0e3f1b -->
### OnionMath::toRadians / OnionMath::toDegrees

Đổi đơn vị góc:

```onion
val rad: Double = OnionMath::toRadians(180.0)  // pi
val deg: Double = OnionMath::toDegrees(OnionMath::PI)  // 180.0
```

<!-- en: e6af130688 -->
### OnionMath::clamp / OnionMath::clampInt

Giới hạn một giá trị trong một khoảng:

```onion
val c1: Double = OnionMath::clamp(15.0, 0.0, 10.0)  // 10.0
val c2: Int = OnionMath::clampInt(-5, 0, 10)        // 0
```

Hai cận bị đảo (`min > max`) sẽ ném `IllegalArgumentException`.

<!-- en: deff618c53 -->
### OnionMath::hypot

Cạnh huyền mà không tràn số ở bước trung gian:

```onion
val h: Double = OnionMath::hypot(3.0, 4.0)  // 5.0
```

<!-- en: 7281490c57 -->
### Hằng số của OnionMath

```onion
val pi: Double = OnionMath::PI  // 3.14159...
val e: Double = OnionMath::E    // 2.71828...
```

<!-- en: 8828aa5fd1 -->
## Origin

Một vị trí trong văn bản (`onion.Origin`), để lỗi có thể nói nó nằm ở đâu.

- `source` là văn bản bất kỳ: đường dẫn tệp, URL, `"<stdin>"`.
- Dòng và cột bắt đầu từ 1. Cột `0` nghĩa là chỉ biết dòng.

```onion
import { onion.Origin; }

val o = Origin::at("access.log", 12, 5)
println(o.describe())          // access.log:12:5

val lineOnly = Origin::atLine("data.json", 4)
println(lineOnly.describe())   // data.json:4
println(lineOnly.hasColumn())  // false
```

<!-- en: 1594158736 -->
### Origin::at / Origin::atLine / Origin::spanning

- `at(source, line, column)`: một ký tự
- `atLine(source, line)`: một dòng, không có cột
- `spanning(source, line, column, span)`: `span` ký tự

<!-- en: bbffcf46bf -->
### origin.onLine / origin.inSource

Văn bản đọc theo từng dòng cho vị trí bên trong một dòng. `onLine` gắn cho cùng vị trí đó số dòng trong toàn văn bản, còn `inSource` gắn một nguồn khác.

```onion
Origin::at("log.txt", 1, 3).onLine(40).describe()   // log.txt:40:3
```

<!-- en: e36b7dfd41 -->
### origin.describe

Cho `file:line:column`, hoặc `file:line` khi chỉ biết dòng. Trình soạn thảo có thể nhảy đến đó. `toString` cho kết quả giống vậy.

<!-- en: 5cbb1dbc18 -->
## Pair

`onion.Pair[A, B]` là record gồm hai giá trị, mỗi giá trị có kiểu riêng: `record Pair[A, B](first: A, second: B)`. `xs.zip(ys)` cho một danh sách các cặp này.

```onion
def minMax(xs: List[Int]): Pair[Int, Int] = new Pair(xs.min(), xs.max())

val (low, high) = minMax([3, 1, 2])
println(high - low)                              // 2

foreach (name, age) in ["Ann", "Bob"].zip([30, 25]) {
  println(name + " " + (age + 1))                // Ann 31, Bob 26
}
```

Khi hai giá trị có ý nghĩa riêng, hãy khai báo một record đặt tên cho chúng.

<!-- en: 0c293c152f -->
## Outcome và Defect

Kết quả của việc đọc dữ liệu bên ngoài: một giá trị, hoặc **mọi** lý do khiến không đọc được. `Outcome[T]` là giá trị hoặc một danh sách `Defect`; `isOk()` và `isBad()` cho biết là trường hợp nào.

Một `Defect` nói ba điều:

- ở đâu trong văn bản: `origin()`, nếu `hasOrigin()` là đúng
- ở đâu trong giá trị: `path()`
- mong đợi điều gì, và đã gặp điều gì

```onion
import { onion.Outcome; onion.Defect; onion.Origin; }

val d = Defect::at(Origin::atLine("config.json", 4), "port", "Int", "\"http\"")
println(d.describe())     // config.json:4: port: expected Int, found "http"
println(d.hasOrigin())    // true -- it knows where in config.json

val missing = Defect::of("name", "String", "absent")
println(missing.describe())     // name: expected String, found absent
println(missing.hasOrigin())    // false -- a missing key has no position to point at
```

<!-- en: e30da5af93 -->
### Vì sao không dùng Result?

`Result` dừng ở lỗi đầu tiên. Khi ba trường của một record đều sai, `zip` của `Outcome` báo cả ba:

```
Ok(f)   zip Ok(x)   = Ok(f(x))
Bad(d1) zip Ok(_)   = Bad(d1)
Ok(_)   zip Bad(d2) = Bad(d2)
Bad(d1) zip Bad(d2) = Bad(d1 ++ d2)     <- the reason this type exists
```

```onion
val a: Outcome[JInteger] = Outcome::bad(Defect::of("x", "Int", "p"))
val b: Outcome[JInteger] = Outcome::bad(Defect::of("y", "Int", "q"))
println(a.zip(b) { p, q -> p + q }.defects().size)   // 2, not 1
```

`bind` dừng ở lỗi đầu tiên, vì bước sau có thể cần giá trị. `do[Outcome]` dùng `bind`.

<!-- en: f3f7dd11e0 -->
### Đọc nhiều giá trị

`all` cho mọi giá trị, hoặc mọi khiếm khuyết. Khi các giá trị tốt tự nó đã có ích, như trong tệp nhật ký, hãy dùng `values` và `defects`:

```onion
val os: List[Outcome[JInteger]] =
  [Outcome::ok(1), Outcome::bad(Defect::of("a", "Int", "x")), Outcome::ok(3)]

println(Outcome::values(os).size)    // 2
println(Outcome::defects(os).size)   // 1
println(Outcome::all(os).isOk())     // false
```

<!-- en: d53554cffa -->
### Vị trí khi đọc lồng nhau hoặc theo dòng

`under` đặt một tiền tố trước đường dẫn của mọi khiếm khuyết. `onLine` gắn cho vị trí trong một dòng số dòng của nó trong toàn văn bản.

```onion
o.under("address")     // "city" becomes "address.city"
o.onLine(40)           // a defect at line 1 of a fragment becomes line 40 of the file
```

<!-- en: de35329e5b -->
## Shape

Cách một văn bản và một giá trị có kiểu tương ứng với nhau (`onion.Shape`). `Shape[T]` đọc văn bản thành `T`, và phần lớn shape cũng ghi ngược lại được. [Hướng dẫn](../guide/shapes.md) bắt đầu từ đầu.

```onion
import { onion.Shape; onion.Shapes; onion.Outcome; }

val r = pointShape.parse("3,4")
if r.isOk() { println(r.get()) }
println(pointShape.print(pt))
```

<!-- en: 4846e113ac -->
### Hai định luật, được cố ý tách riêng

```
L1  round-trip      parse(print(v)) == Ok(v)     guaranteed wherever print exists
L2  normalization   print(parse(t)) == t         false in general
```

Định luật thứ hai thường không đúng: `"007"` là một `Int` hợp lệ, nhưng in ra là `"7"`. Shape giữ được cả hai gọi là *không mất mát*.

<!-- en: 2979458d6c -->
### canPrint

Cho biết `print` có dùng được không. Một regex có `\s+` giữa các nhóm chỉ đọc được, vì có nhiều cách viết khoảng trắng.

<!-- en: 4a5b67dfc0 -->
### printable

`printable(v)` cho biết shape có ghi được `v` sao cho đọc lại vẫn như cũ không. Mặc định thì giá trị nào cũng được. Hãy ghi đè nó khi có giá trị không ghi được, chẳng hạn một tên dài hơn cột của nó.

Bản build thử các giá trị mẫu mà `printable` chấp nhận. Giá trị đọc lại không giống ban đầu là lỗi **E0114**.

<!-- en: 9ea621455a -->
### describe

`describe()` nói shape đọc gì, chẳng hạn `re"\d+-\d+"`. Thông báo lỗi gọi shape bằng chuỗi này.

<!-- en: 9fab0260a2 -->
### Lỗi của các thành phần được cộng dồn

Đọc hai thành phần `Int` từ `"abc,def"` báo **hai** khiếm khuyết, không chỉ cái đầu tiên.

<!-- en: 4ec23a3029 -->
### Shape không mất mát và thấu kính

Shape không mất mát đổi một giá trị trong tệp và giữ nguyên mọi byte khác. `isLossless()` cho biết một shape có như vậy không.

```onion
val r   = file"app.conf".readLossless(configShape).get()
val out = r.edit { v -> v.copy(port = 9090) }.render()
// diff app.conf out  ->  one changed line
```

| Lời gọi | Cho |
|---|---|
| `shape.parseLossless(text)` | Một `Lossless[T]`: giá trị, và `Residue` quanh nó (chú thích, khoảng cách, thứ tự khóa) |
| `r.value()`, `r.residue()` | Hai phần |
| `r.withValue(v)`, `r.edit { v -> ... }` | Giống vậy với một giá trị khác |
| `r.render()` | Văn bản trở lại. Chỉ phần bạn đổi được viết mới |
| `shape.printLossless(value, residue)` | Văn bản của hai phần này. Residue phải đến từ cùng một shape |

Dấu thứ tự byte (BOM) ở đầu tệp cũng được giữ lại.

`Shapes::config` và `Shapes::yaml` tạo các shape không mất mát đứng sau `shape name = config` và `shape name = yaml`. `Shapes::regex` và `Shapes::json` tạo các shape đứng sau `shape name = re"..."` và `shape name = json`.

Văn bản `config` có một `key = value` trên mỗi dòng:

- Dấu `=` đầu tiên chia đôi dòng. Khoảng trắng quanh nó tùy ý, và dòng trống bị bỏ qua.
- Dòng bắt đầu bằng `#` là chú thích. Không có chú thích sau giá trị: `host = a.com  # main` đọc `host` thành `"a.com  # main"`.
- Giá trị được cắt khoảng trắng hai đầu. Dấu nháy kép giữ lại khoảng trắng: `name = "  padded  "`. Bên trong nháy, chỉ `\"` và `\\` là chuỗi thoát, nên `\n` vẫn là hai ký tự.
- `print` chỉ đặt nháy quanh văn bản khi nó có khoảng trắng ở đầu hoặc cuối, hoặc bắt đầu bằng `"`.
- Giá trị trong nháy mà thiếu `"` đóng, hoặc có `"` trần bên trong, là một `Defect`.

<!-- en: 20c2177991 -->
### JSON có cấu trúc và JSON Schema

Một thành phần của json shape có thể là:

- một giá trị vô hướng, một enum, một giá trị `java.time`, `BigDecimal`, `BigInteger`, `UUID` hoặc `URI`
- một record có khai báo json shape
- một `List[T]` hoặc `Map[String, T]` của những thứ này
- `T?` của bất kỳ thứ nào ở trên: khóa có thể vắng mặt hoặc là `null`

Khiếm khuyết bên trong có đường dẫn của nó, chẳng hạn `actions[2].owner`.

`jsonSchema()` cho JSON Schema của một json shape dưới dạng văn bản. Nó hợp với đầu ra có cấu trúc của LLM: các đối tượng là đóng, và `required` liệt kê mọi thành phần không phải `T?` và không có giá trị mặc định.

```onion
val schema = Json::parse(summaryShape.jsonSchema())   // embed in a request body
```

- `hasJsonSchema()` chỉ đúng với json shape. Với shape khác, `jsonSchema()` ném `UnsupportedOperationException`.
- `shape.describe("owner", "Who does it")` thêm mô tả cho một thành phần vào schema. Tên mà shape không có sẽ là `IllegalArgumentException`.
- `Shapes::ofClass(type)` cho shape mà một lớp khai báo, hoặc shape có sẵn của enum, ngày tháng và những thứ tương tự.
- `Shapes::json(names, tags, nested, build, explode)` dựng một shape mà không cần record. Trình biên dịch dùng nó.

<!-- en: 5e3c5fd15e -->
### Các hàm kết hợp

| Lời gọi | Cho |
|---|---|
| `shape.eachLine(text)` | Một `Outcome[T]` cho mỗi dòng, tốt hay hỏng. `Outcome::values` và `Outcome::defects` tách chúng ra |
| `shape.lines()` | Một `Shape[List[T]]` với mỗi dòng một giá trị; một dòng hỏng làm hỏng tất cả |
| `shape.sepBy(separator)` | Một `Shape[List[T]]` gồm các giá trị giữa dấu phân cách; một giá trị hỏng làm hỏng tất cả |
| `shape.list()` | Một `Shape[List[T]]` của mảng JSON, chỉ dành cho json shape |
| `shape.xmap(forward, backward)` | Shape của một kiểu khác, qua một hàm cho mỗi chiều |
| `shape.orElse(other)` | Đọc bằng `other` khi shape này thất bại, và ghi bằng shape này |

<!-- en: adffaadfc7 -->
## Module Scalars

Đọc số và boolean một cách nghiêm ngặt (`onion.Scalars`). Các bộ phân tích mà Onion sinh ra cho `from re"..."` và `shape` dùng nó.

<!-- en: 84b77bd3ee -->
### Vì sao không dùng `Boolean::parseBoolean`?

`Boolean::parseBoolean` biến mọi thứ trừ `"true"` thành `false`, kể cả `"yes"` và `"1"`. `Scalars::toBoolean` thì ném ngoại lệ:

```onion
Scalars::toBoolean("TRUE")     // true
Scalars::toBoolean("false")    // false
Scalars::toBoolean("yes")      // throws IllegalArgumentException
Scalars::isBoolean("yes")      // false -- check before you call toBoolean
```

<!-- en: 4fe91e5b29 -->
### Scalars::read

Đọc văn bản theo kiểu mà nhãn nêu tên: `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short` hoặc `Byte`. Văn bản hỏng cho một `Defect`, không phải ngoại lệ:

```onion
import { onion.Scalars; onion.Outcome; }

val port: Outcome[Object] = Scalars::read("Int", "8080", null, "port")
println(port.get())                                    // 8080

val bad: Outcome[Object] = Scalars::read("Int", "http", null, "port")
println(bad.defects().get(0).describe())                // port: expected Int, found http
```

Đối số thứ ba là `Origin` của văn bản, hoặc `null`. Đối số thứ tư là đường dẫn mà khiếm khuyết sẽ nêu.

<!-- en: 276dbd6898 -->
### Scalars::coerce

Tương tự, nhưng cho giá trị đã đọc rồi, chẳng hạn từ `Json` hoặc `Yaml`. Giá trị thuộc loại khác là khiếm khuyết:

```onion
Scalars::coerce("Int", 8080, null, "port")        // Outcome::ok(8080)
Scalars::coerce("Int", "8080", null, "port")      // Outcome::ok(8080) -- numeric string still parses
Scalars::coerce("Int", [1, 2], null, "port")      // a defect: expected Int, found an array
```

<!-- en: fb4e7c0cc6 -->
### Scalars::isStrictDecimal và Scalars::integral

Hai phép kiểm tra mà `read` và `coerce` dựa vào.

```onion
Scalars::isStrictDecimal("1.5e3")   // true: sign, digits, fraction, exponent
Scalars::isStrictDecimal("NaN")     // false, like "Infinity", "1.5f" and "0x1p3"
Scalars::integral(42, 0L, 255L)     // 42
Scalars::integral(42.5, 0L, 255L)   // null: not a whole number
Scalars::integral(300, 0L, 255L)    // null: outside the range
```

- `isStrictDecimal(text)`: đúng với số thập phân thường hoặc theo ký hiệu khoa học. `null` cho sai.
- `integral(n, min, max)`: `n` dưới dạng `Long` khi nó là số nguyên nằm trong `[min, max]`, ngược lại là `null`. Một số không bao giờ bị quay vòng hay cắt cụt thành số khác.

<!-- en: 799dd66e80 -->
## Giao diện hàm

Các kiểu hàm có sẵn cho lambda và closure. Viết chúng bằng mũi tên: `Int -> Int`, `(Int, Int) -> Int`, `() -> Int`, và `(Int -> Int)?` cho kiểu có thể null. Chúng là các giao diện từ `onion.Function0` đến `Function10` mà Java nhìn thấy. Bạn có thể gọi một giá trị bằng `f(args)` thay cho `f.call(args)`.

<!-- en: 4f105d636d -->
### Function0

Hàm không có tham số:

```onion
val func: () -> Int = () -> { return 42; }
val result: Int = func()
```

<!-- en: c262a3065c -->
### Function1

Hàm có một tham số:

```onion
val double: Int -> Int = (x: Int) -> { return x * 2; }
val result: Int = double(5)
```

<!-- en: cfe8a39d0b -->
### Function2

Hàm có hai tham số:

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val result: Int = add(3, 7)
```

<!-- en: ca6227d2c9 -->
### Function3 đến Function10

Các hàm có từ 3 đến 10 tham số theo cùng một mẫu.

<!-- en: 774910e20e -->
## Các lớp bao

Các lớp của Java cho kiểu nguyên thủy, với tên bắt đầu bằng `J`.

<!-- en: 59ee7071bd -->
### JInteger

Các thao tác với Integer:

```onion
val i: Int = JInteger::parseInt("42")
val s: String = JInteger::toString(42)
val max: Int = JInteger::MAX_VALUE
val min: Int = JInteger::MIN_VALUE
```

<!-- en: 2b119dbffa -->
### JLong

Các thao tác với Long:

```onion
val l: Long = JLong::parseLong("1234567890")
val s: String = JLong::toString(1234567890L)
```

<!-- en: 0ac454b1e9 -->
### JDouble

Các thao tác với Double:

```onion
val d: Double = JDouble::parseDouble("3.14")
val s: String = JDouble::toString(3.14)
```

<!-- en: 99c111638e -->
### JBoolean

Các thao tác với Boolean:

```onion
val b: Boolean = JBoolean::parseBoolean("true")
val s: String = JBoolean::toString(true)
```

<!-- en: 019b45d330 -->
## Các lớp Java thông dụng

Những lớp hay dùng trong thư viện chuẩn của Java.

<!-- en: cd55abbab6 -->
### String

Các thao tác với chuỗi (luôn dùng được ngay):

```onion
val text: String = "Hello, World!"
val upper: String = text.toUpperCase()
val lower: String = text.toLowerCase()
val length: Int = text.length()
val sub: String = text.substring(0, 5)
val contains: Boolean = text.contains("World")
val starts: Boolean = text.startsWith("Hello")
val ends: Boolean = text.endsWith("!")
val first: Char = text[0]            // the character at an index
foreach c in text { print(c) }       // walks the characters
```

<!-- en: d88112b478 -->
### StringBuilder

Dựng chuỗi hiệu quả:

```onion
import { java.lang.StringBuilder; }

val builder: StringBuilder = new StringBuilder()
builder.append("Hello")
builder.append(" ")
builder.append("World")
val result: String = builder.toString()
```

<!-- en: 58f7c59c99 -->
### ArrayList

Mảng động:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]
list.add("First")
list << "Second"  // Using << operator
val size: Int = list.size()
val item: Object = list.get(0)
list.remove(0)
val empty: Boolean = list.isEmpty()
```

<!-- en: 7a23a7504c -->
### HashMap

Ánh xạ khóa và giá trị:

```onion
import { java.util.HashMap; }

val map: HashMap[String, String] = new HashMap[String, String]
map.put("key1", "value1")
map.put("key2", "value2")
val value: Object = map.get("key1")
val has: Boolean = map.containsKey("key1")
val size: Int = map.size()
```

<!-- en: f4f635fdd3 -->
### File

Các thao tác với tệp:

```onion
import { java.io.File; }

val file: File = new File("data.txt")
val exists: Boolean = file.exists()
val isFile: Boolean = file.isFile()
val isDir: Boolean = file.isDirectory()
val name: String = file.getName()
val path: String = file.getPath()
val length: Long = file.length()
```

<!-- en: 327916afe8 -->
### BufferedReader

Đọc văn bản:

```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

val reader: BufferedReader = new BufferedReader(
  new FileReader("file.txt")
)

var line: String? = null
while (line = reader.readLine()) != null {
  IO::println(line)
}

reader.close()
```

<!-- en: 4ececc4c8f -->
### BufferedWriter

Ghi văn bản:

```onion
import {
  java.io.BufferedWriter;
  java.io.FileWriter;
}

val writer: BufferedWriter = new BufferedWriter(
  new FileWriter("output.txt")
)

writer.write("Hello, World!")
writer.newLine()
writer.close()
```

<!-- en: 9a75f1a219 -->
## Range

Kiểu lúc chạy đứng sau các literal dải `a..b` (gồm cả điểm cuối) và `a..<b` (không gồm điểm cuối), `onion.Range`. Nó là `Iterable[Int]`, nên dùng được trực tiếp trong `foreach` và với [phương thức của `Iterable`](#iterable-methods), ngoài ra còn có vài thành viên riêng:

```onion
val r = 2..5                 // Range(2..<6), inclusive endpoint folded in
r.start()                    // 2, the first value
r.endExclusive()             // 6, one past the last value (works the same for a..<b)
r.isEmpty()                  // false
r.size()                     // 4
r.contains(3)                // true
r.contains(9)                // false
r.toString()                 // "Range(2..<6)"; empty ranges print "Range(empty)"

foreach i: Int in r { IO::println(i) }   // 2 3 4 5

val evens = (1..10).filter { x -> x % 2 == 0 }   // a List[Int]: [2, 4, 6, 8, 10]
evens.size                   // 5
```

<!-- en: 50f8371691 -->
### Dải của các giá trị khác

Khi hai đầu mút không cùng là `Int`, kết quả là một lớp của `onion.Interval`:

| Cách viết | Kiểu | Trong `foreach` |
|---|---|---|
| `1L..n` (`Int` đứng cạnh `Long` được mở rộng) | `Interval.Longs` | có |
| `'a'..'z'` | `Interval.Chars` | có |
| `from..to`, hai `LocalDate` | `Interval.Days` | có, mỗi lần một ngày |
| `0.0..<1.0` | `Interval.Doubles` | không |
| hai giá trị của bất kỳ `Comparable` nào khác | `Interval[T]` | không |

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 01-31, 02-01
(from..<from.plusDays(15)).step(7)      // once a week: a List of 01-30, 02-06, 02-13
(from..<from.plusDays(15)).size         // 15
0.5 in 0.0..<1.0                        // true
"m" in "a".."n"                         // true: any Comparable
```

- Tất cả đều có `start()`, `end()`, `isInclusive()`, `isEmpty()` và `contains(x)`, thứ mà `in` gọi.
- Những dải mà `foreach` nhận còn có `size`, `step(n)` và các phương thức bên dưới.
- Các đầu mút không có thứ tự với nhau, như `1.."x"`, là E0000.
- Với chúng, trình biên dịch gọi `Interval::longs`, `Interval::doubles`, `Interval::chars`, `Interval::days` và `Interval::of`. `Interval::of(a, b, true)` là `a..b`, còn `false` bỏ điểm cuối.

<!-- en: a485820ff8 -->
## Lazy

`xs.lazy` đưa ra từng giá trị của bất kỳ `Iterable` nào, khi có thứ gì đó hỏi giá trị tiếp theo (`onion.Lazy`). Hãy dùng nó khi một bước chạy chậm, khi có nhiều giá trị, hoặc khi chúng không có điểm dừng:

```onion
val hit = (1..1000).lazy.map { id -> id * id }.find { n -> n > 50 }   // 64, after 8 steps
Lazy::iterate(1) { n -> n * 2 }.takeWhile { n -> n < 100 }.toList     // [1, 2, 4, 8, 16, 32, 64]
val fib = Lazy::iterate(new Pair(0, 1)) { (a, b) -> new Pair(b, a + b) }.map { (a, _) -> a }
fib.take(6).toList                                                    // [0, 1, 1, 2, 3, 5]

var page = 0
val rows = Lazy::generate { page++; if page > 3 { null } else { [page, page * 10] } }.flatMap { p -> p }
rows.toList                                                           // [1, 10, 2, 20, 3, 30]
```

- Các bước cho ra một `Lazy` khác và chưa làm việc gì: `map`, `filter`, `filterNot`, `mapNotNull`, `flatMap`, `take`, `drop`, `takeWhile`, `dropWhile`, `distinct`, `chunked`, `zip`, `onEach`.
- `foreach` và mọi phương thức khác của `Iterable` mới thực hiện công việc, mỗi lần đều từ đầu. `toList` giữ lại kết quả.
- `Lazy::iterate(first) { x -> next }` không có điểm dừng. `Lazy::generate { ... }` dừng ở `null` đầu tiên. `Lazy::of(xs)` là `xs.lazy`.
- Với một Lazy không có điểm dừng, chỉ hỏi những gì có câu trả lời: `take(n)`, `find`, `first`, `any`. `toList` hoặc `sum` sẽ không bao giờ trả về.

<!-- en: cd2c65da63 -->
## Phương thức của Iterable

Các phương thức mà mọi `Iterable` đều có: một dải, một `Deque`, `m.values()`, một `List`, một `Set`. Chúng được viết bằng Onion trong prelude và không cần import. Đối tượng nhận không được là `null`. Chúng thay cho lớp `onion.Iterables`: xem [Chuyển sang 1.0](../migration/pre-1.0.md).

```onion
val r = 1..5
r.toList()                                  // [1, 2, 3, 4, 5]; a new mutable List
r.map((x: Int) -> x * 2)                    // [2, 4, 6, 8, 10]; a new mutable List
r.filter((x: Int) -> x % 2 == 0)            // [2, 4]; a new mutable List
r.foldl(0, (acc: Int, x: Int) -> acc + x)   // 15; the start value when there are no elements
r.exists((x: Int) -> x > 4)                 // true if at least one element is accepted
r.forAll((x: Int) -> x > 0)                 // true if every element is accepted (true when empty)
```

- `foldl` đi từ trái sang phải: `f(f(f(init, x1), x2), x3)`.
- `exists` và `forAll` dừng ở phần tử đầu tiên quyết định được câu trả lời.
- Vị từ trả về `null` được tính là `false` trong `filter`, `exists` và `forAll`.
- Lambda ở cuối cũng dùng được: `r.map { x -> x * 2 }`, `r.foldl(0) { acc, x -> acc + x }`.

<!-- en: 02b1369ce9 -->
### Nhóm, sắp xếp và các việc khác

Chúng làm đúng như phương thức cùng tên của `List`. Đối tượng nhận giữ nguyên.

```onion
val r = 1..5
r.groupBy(x -> x % 2)                               // {1=[1, 3, 5], 0=[2, 4]}
r.groupBy(x -> x % 2, x -> x * 10)                  // {1=[10, 30, 50], 0=[20, 40]}; what each element adds
r.countBy(x -> x % 2)                               // {1=3, 0=2}
r.partition(x -> x > 3)                             // [[4, 5], [1, 2, 3]]
r.sortedBy(x -> -x)                                 // [5, 4, 3, 2, 1]
r.sortedByDescending(x -> x)                        // [5, 4, 3, 2, 1]
r.sortedWith((a, b) -> b - a)                       // [5, 4, 3, 2, 1]
r.maxBy(x -> x % 4)                                 // 3
r.minBy(x -> x % 4)                                 // 4
r.sumBy(x -> x * 2)                                 // 30
r.count(x -> x > 3)                                 // 2
r.find(x -> x > 3)                                  // 4
r.flatMap(x -> [x, x])                              // [1, 1, 2, 2, ...]
r.mapNotNull(x -> if x > 3 { x } else { null })     // [4, 5]
r.associateBy(x -> "k" + x)                         // {k1=1, k2=2, ...}
r.associateWith(x -> x * x)                         // {1=1, 2=4, ...}
r.toMap(x -> new Pair(x, x * x))                    // {1=1, 2=4, ...}
r.join(", ")                                        // "1, 2, 3, 4, 5"
r.reduce((a, b) -> a * b)                           // 120
r.fold(100, (a, x) -> a + x)                        // 115; the same as foldl
r.first()                                           // 1
r.last()                                            // 5
r.take(2)                                           // [1, 2]
r.drop(2)                                           // [3, 4, 5]
r.takeLast(2)                                       // [4, 5]
r.dropLast(2)                                       // [1, 2, 3]
r.scan(0, (a, x) -> a + x)                          // [0, 1, 3, 6, 10, 15]
r.takeWhile(x -> x < 3)                             // [1, 2]
r.dropWhile(x -> x < 3)                             // [3, 4, 5]
r.chunked(2)                                        // [[1, 2], [3, 4], [5]]
r.windowed(4)                                       // [[1, 2, 3, 4], [2, 3, 4, 5]]
r.windowed(3, 2)                                    // [[1, 2, 3], [3, 4, 5]]; each window starts 2 later
r.zipWithNext((a, b) -> b - a)                      // [1, 1, 1, 1]; without a function, pairs of neighbours
r.splitAt(2)                                        // Pair([1, 2], [3, 4, 5])
r.zip(["a", "b"]).size                              // 2 pairs: Pair(1, a), Pair(2, b)
r.zip(["a", "b"], (n, s) -> s + n)                  // [a1, b2]
r.withIndex()                                       // {0=1, 1=2, ...}
r.mapIndexed((i, x) -> i * x)                       // [0, 2, 6, 12, 20]
r.forEachIndexed((i, x) -> println(i + ": " + x))
r.onEach(x -> println(x))                           // calls the function, then gives the elements on
r.indexOfFirst(x -> x > 3)                          // 3
r.lazy()                                            // the same values, one at a time: see Lazy above
r.indexOfLast(x -> x < 3)                           // 1; -1 when no element is accepted
r.findLast(x -> x < 3)                              // 2; null when no element is accepted
r.reverse()                                         // [5, 4, 3, 2, 1]
r.reversed()                                        // the same; works on Java 17 too
r.filterIsInstance(Circle::class)                   // the elements that are a Circle, as a List[Circle]
r.distinct()                                        // [1, 2, 3, 4, 5]
r.distinctBy(x -> x % 2)                            // [1, 2]; the first element for each key
r.parallelMap(x -> x * x)                           // [1, 4, 9, 16, 25]; as map, several at a time
r.filterNot(x -> x > 3)                             // [1, 2, 3]
r.chunkWhile((a, b) -> b % 3 != 0)                  // [[1, 2], [3, 4, 5]]; a new list starts where it is false
r.combinations(2)                                   // [[1, 2], [1, 3], ...]; each way to choose 2, 10 in all
r.permutations()                                    // each order of the elements; n! lists, so for a few elements only
r.maxOf(x -> x * 2)                                 // 10; the value, where maxBy gives the element
r.minOf(x -> x * 2)                                 // 2; null when there are no elements, as for maxOf
r.toSet()                                           // the elements as a Set
r.any(x -> x > 4)                                   // true; the same as exists
r.all(x -> x > 4)                                   // false; the same as forAll
r.none(x -> x > 9)                                  // true
r.averageBy(x -> x * 2)                             // 6.0
r.mkString("-")                                     // "1-2-3-4-5"
r.contains(3)                                       // true
r.isEmpty()                                         // false
r.isNotEmpty()                                      // true
```

`maxBy`, `minBy`, `find`, `first`, `last` và `reduce` ở đây trả về `T?`: null khi không có phần tử như vậy. `take`, `takeWhile` và `first` không đọc nhiều hơn mức cần thiết.

Các phần tử có thứ tự tự nhiên thì sắp xếp được, và số thì có trung bình. Khi không có phần tử nào, `min` và `max` ném `NoSuchElementException`, còn `average` là `0.0`:

```onion
val r = 1..5
r.sorted()              // [1, 2, 3, 4, 5]
r.sortedDescending()    // [5, 4, 3, 2, 1]
r.min()                 // 1
r.max()                 // 5
r.minOrNull()           // 1
r.maxOrNull()           // 5
r.isSorted()            // true; false when an element is greater than the next
r.average()             // 3.0
```

Phần tử có thể null, và các hàng của một bảng:

```onion
val found: List[Int?] = [1, null, 3]
val known: List[Int] = found.filterNotNull()    // [1, 3]
[[1, 2], [3, 4]].transpose()                    // [[1, 3], [2, 4]]; rows of different lengths throw
```

<!-- en: 649832d2be -->
### `map`, `filter` và `toList` trên List hoặc Set

`List` và `Set` có `map`, `filter` hoặc `toList` riêng. Lời gọi đến cái nào phụ thuộc vào kiểu đã khai báo của đối tượng nhận:

| Kiểu đã khai báo | `map`, `filter` | `toList` |
|---------------|-----------------|----------|
| `Set`, `HashSet`, `TreeSet`, một lớp Set khác | một `Set` mới | một `List` mới |
| Mọi thứ còn lại: `List`, `ArrayList`, `Range`, `ArrayDeque`, `Iterable`, ... | một `List` mới | một `List` mới |

<!-- en: e20263a5ab -->
### Phương thức của tập hợp trả về một tập hợp mới mà bạn thay đổi được

Điều này đúng với mọi phương thức của tập hợp gọi trên một giá trị: `xs.take(2)`, `m.keys()`, `s.union(t)`. Đối tượng nhận không bao giờ đổi. Các kết quả lồng nhau (`groupBy`, `partition`, `zip`, `chunked`) cũng mới và thay đổi được.

```onion
val xs: List[Int] = [1, 2, 3]
val ys = xs.map { x -> x * 2 }
ys.add(8)                           // ys is [2, 4, 6, 8]; xs is unchanged
```

- **Các hàm tạo tập hợp bất biến của chính Java là ngoại lệ.** Thứ chúng trả về không thay đổi được.
- **Để có kết quả chỉ đọc,** hãy bọc nó lại: `java.util.Collections::unmodifiableList(xs.take(2))`.

`exists`, `forAll` và `foldl` giống nhau với mọi đối tượng nhận.

<!-- en: d371f72d27 -->
### `fold`, `reduce` và `foldl` bắt đầu từ giá trị của bạn

Kết quả của `xs.fold(init, f)`, `xs.reduce(init, f)` và `foldl` là giá trị ban đầu hoặc một giá trị do `f` trả về. Khi giá trị ban đầu là kiểu nguyên thủy không null và lambda chỉ trả về kiểu nguyên thủy, kết quả không null, và gán nó cho một `Int` không gây `[W0015]`:

```onion
val total: Int = xs.fold(0) { a, b -> a + b }        // no warning
val t: Int = keys.fold(0) { a, k -> m.get(k) }      // [W0015]: Map.get can return null
```

Lambda trả về `null` vẫn nhận `[W0012]`, và giá trị ban đầu có thể null (`Int?`) là `E0070`, như trước. `[W0015]` vẫn còn với lambda trả về một giá trị Java như `m.get(k)`, với giá trị hàm không phải lambda, và với các phương thức tĩnh generic khác như `Objects::requireNonNullElse`.

<!-- en: d9ec230867 -->
### Sắp xếp một List

```onion
val xs: List[Int] = [3, 1, 2]
xs.sort()                             // [1, 2, 3]; a new mutable List, xs is unchanged
xs.sort((a, b) -> b - a)              // xs is now [3, 2, 1]: java.util.List's own method, in place
val ys = xs.sort((a, b) -> a - b)     // [E0000]: that method returns void
```

- `xs.sort()` dùng thứ tự tự nhiên của các phần tử. Chúng phải là `Comparable`: `[new Object()].sort()` là lỗi biên dịch.
- Để có bản sao đã sắp xếp theo một khóa, hãy dùng `xs.sortedBy { x -> key }`.

<!-- en: 6106aa0628 -->
## Module Option

Có trong `onion.Option`.

- `Option::some(value)` / `Option::none()` / `Option::of(value)`
- `opt.isDefined()` / `opt.isEmpty()` / `opt.get()` — `get()` ném `NoSuchElementException` khi là `None`
- `opt.getOrElse(defaultValue)` / `opt.orElseGet(() -> default)` / `opt.orNull()`
- `opt.orElseThrow()` / `opt.orElseThrow(() -> customException)`
- `opt.orElse(otherOption)`
- `opt.map(f)` / `opt.flatMap(f)` / `opt.filter(predicate)` / `opt.forEach(action)`
- `opt.contains(value)` / `opt.exists(predicate)`
- `opt.fold(() -> ifEmpty, v -> ifPresent)` — gộp thành một giá trị
- `opt.toList()` — danh sách có không hoặc một phần tử

<!-- en: 49fd21b570 -->
## Module Result

Có trong `onion.Result`.

- `Result::ok(value)` / `Result::err(error)`
- `Result::ofNullable(value, errorIfNull)` / `Result::trying(operation)`
- `Result::all(results)`: `Ok` chứa mọi giá trị theo thứ tự, hoặc `Err` đầu tiên: `Result::all(lines.map(parse))`
- `res.isOk()` / `res.isErr()` / `res.get()` / `res.getError()` — `get()` ném ngoại lệ khi là `Err`, `getError()` ném ngoại lệ khi là `Ok`
- `res.map(f)` / `res.mapError(f)` / `res.flatMap(f)` / `res.toOption()`
- `res.getOrElse(default)` / `res.orElseGet(() -> default)` / `res.orNull()`
- `res.getOrThrow()` / `res.getOrThrow(e -> customException)` — ném lỗi (được bọc nếu không phải `Throwable`) hoặc một ngoại lệ do hàm tạo ra
- `res.forEach(action)` / `res.forEachError(action)`
- `res.fold(e -> ifErr, v -> ifOk)` — gộp thành một giá trị
- `res.recover(e -> value)` / `res.recoverWith(e -> otherResult)` — cứu một `Err`
- `res.exists(predicate)` / `res.toList()`
- So khớp theo trường hợp: `case o: Result.Ok` / `case e: Result.Err`, rồi `o.value()` / `e.error()` với đối số kiểu của giá trị được xét; một `match` có cả hai trường hợp là đầy đủ (xem [So khớp kiểu Java lồng nhau](../guide/control-flow.md#matching-nested-java-types)). `Option.Some`/`Option.None` và `Outcome.Ok`/`Outcome.Bad` so khớp theo cùng cách.

<!-- en: fd906bcfc4 -->
## Module Future

Có trong `onion.Future`. Biểu diễn các phép tính bất đồng bộ.

<!-- en: 53885aa99e -->
### Tạo Future

```onion
// Already completed with a value
val done: Future[Int] = Future::successful(42)

// Already failed
val fail: Future[Int] = Future::failed(new RuntimeException("error"))

// Run async on background thread
val async: Future[String] = Future::async { compute() }

// Async with exception handling
val safe: Future[Int] = Future::asyncThrowing {
  riskyOperation()
}

// Delay
val delayed: Future[Void] = Future::delay(1000L)  // 1 second
```

Độ trễ bằng không hoặc âm hoàn tất ngay, nên `Future::delay(deadline - Timing::millis())` vẫn an toàn khi đã quá hạn.

**Từ Java 21 trở đi, mỗi tác vụ của `Future::async` có một luồng ảo.** Hàng chục nghìn tác vụ có thể chờ cùng lúc, và một tác vụ có thể `await` những tác vụ khác mà nó đã khởi động.

- Trước Java 21, các tác vụ dùng chung mỗi nhân một luồng. Ở đó hãy giữ ít tác vụ chờ lẫn nhau, hoặc dùng `Concurrent::pool`.
- `ONION_JAVA_OPTS=-Donion.future.virtualThreads=false` quay lại các luồng dùng chung.
- `Future::delay` không giữ luồng nào trong khi chờ, trên mọi phiên bản.

<!-- en: b949229f49 -->
### Các phương thức biến đổi

```onion
val f: Future[Int] = Future::successful(10)

// Transform the value
f.map((x: Int) -> { return x * 2; })  // Future[Int] = 20

// Chain async operations
f.flatMap((x: Int) -> { return Future::successful(x + 1); })

// Filter (fails if predicate false)
f.filter((x: Int) -> { return x > 0; })

// Alias for flatMap (used by do notation)
f.bind((x: Int) -> { return Future::successful(x); })
```

<!-- en: 248f8a1954 -->
### Xử lý lỗi

```onion
val f: Future[Int] = Future::failed(new RuntimeException("oops"))

// Recover with value
f.recover((e: Throwable) -> { return 0; })

// Recover with another Future
f.recoverWith((e: Throwable) -> { return Future::successful(42); })

// Transform error
f.mapError((e: Throwable) -> { return new CustomException(e); })
```

<!-- en: 0ccd2f943c -->
### Callback

```onion
val f: Future[String] = Future::async { "result" }

f.onSuccess((value: String) -> { IO::println(value); })
f.onFailure((error: Throwable) -> { IO::println(error); })
f.onComplete(
  (value: String) -> { IO::println("ok: " + value); },
  (error: Throwable) -> { IO::println("err: " + error); }
)
```

<!-- en: bd61b33385 -->
### Các thao tác chặn

```onion
val f: Future[Int] = Future::successful(42)

f.await()              // Block and get result (throws on failure)
f.awaitTimeout(5000L)  // Block with timeout in ms
f.getOrElse(0)         // Get result or default on failure
```

<!-- en: 8dcb41015d -->
### Giới hạn thời gian

`f.timeout(limit)` là một Future thất bại với `TimeoutException` khi `f` không có kết quả kịp lúc. Khác với `awaitTimeout`, nó không chặn gì cả, nên có thể trả lời ngay trong chuỗi lời gọi:

```onion
val price: Future[Int] = Future::async { askShop() }
  .timeout(duration"2s")          // or timeout(2000L), in milliseconds
  .recover { e -> 0 }
```

Bản thân tác vụ không bị dừng. Chỉ là kết quả của nó không còn được chờ nữa.

<!-- en: aa8c88ab94 -->
### Hỏi trạng thái

```onion
f.isCompleted()  // true if done (success or failure)
f.isSuccess()    // true if completed successfully
f.isFailure()    // true if completed with error
```

Chúng **không chặn**: chúng báo trạng thái *hiện tại* của future, nên một future đang chạy cho cả `isSuccess()` lẫn `isFailure()` là `false`. Để chờ kết quả, hãy dùng `await()`/`getOrElse()` (hoặc `onSuccess`/`onFailure`/`recover`) thay vì hỏi đi hỏi lại `isFailure()`.

<!-- en: 0c0dba28b0 -->
### Kết hợp các Future

```onion
val f1: Future[Int] = Future::successful(1)
val f2: Future[Int] = Future::successful(2)

// Zip into tuple-like array
f1.zip(f2)  // Future[List[Object]] = [1, 2]

// Race: first to complete wins
f1.race(f2)

// Wait for all
Future::all(f1, f2, f3)  // Future[List[Int]] = [1, 2, 3]
Future::all([f1, f2, f3])  // same, but takes a List[Future[T]] built at runtime

// First to complete
Future::first(f1, f2, f3)  // or a List[Future[T]]
```

<!-- en: 1458b55daf -->
### Chuyển đổi

```onion
val f: Future[Int] = Future::successful(42)

f.toOption()  // Option[Int] - Some(42) or None (blocks)
f.toResult()  // Result[Int, Throwable] (blocks)
f.underlying() // Java CompletableFuture for interop

// The reverse direction: wrap a Java CompletableFuture as a Future
val cf: java.util.concurrent.CompletableFuture[Int] = someJavaApi()
val wrapped: Future[Int] = Future::fromCompletableFuture(cf)
```

<!-- en: f3f2542bf9 -->
### Hỗ trợ ký pháp do

Future dùng được với ký pháp do để nối tiếp các bước bất đồng bộ:

```onion
val result: Future[Int] = do[Future] {
  x <- Future::async { fetchA() }
  y <- Future::async { fetchB(x) }
  yield x + y
}
```

<!-- en: 9a0e5bb037 -->
## Module Rand

Tiện ích tạo số ngẫu nhiên trong `onion.Rand`.

<!-- en: fd0b8e8a06 -->
### Rand::nextInt / nextLong / nextDouble / nextBoolean

Tạo số ngẫu nhiên:

```onion
val randomInt: Int = Rand::nextInt()            // Random Int
val randomLong: Long = Rand::nextLong()         // Random Long
val randomDouble: Double = Rand::nextDouble()   // 0.0 to 1.0
val randomBool: Boolean = Rand::nextBoolean()   // Random Boolean
```

<!-- en: 260ca54a1c -->
### Rand::nextInt (có giới hạn)

Tạo số nguyên ngẫu nhiên trong một khoảng:

```onion
val dice: Int = Rand::nextInt(6) + 1      // 1 to 6
val percent: Int = Rand::nextInt(100)     // 0 to 99
val d20: Int = Rand::nextInt(1, 21)       // 1 to 20 (min, exclusive max)
```

`max` không nằm trong khoảng, giống `a..<b`, `ThreadLocalRandom` của Java và `Random.nextInt(from, until)` của Kotlin. Vì vậy `Rand::nextInt(0, xs.size)` là một chỉ mục hợp lệ của `xs`. `randomInt` của `OnionMath`, có `max` nằm trong khoảng, đã bị bỏ (xem `docs/migration/pre-1.0.md`).

<!-- en: 5ccd910845 -->
### Rand::nextLong (có giới hạn)

Tạo số long ngẫu nhiên trong một khoảng:

```onion
val bigId: Long = Rand::nextLong(1000000L)   // 0 to 999999
```

<!-- en: 5ef452e222 -->
### Rand::nextDouble (có giới hạn)

```onion
val small: Double = Rand::nextDouble(10.0)         // 0.0 to 10.0
val ranged: Double = Rand::nextDouble(1.0, 2.0)    // 1.0 to 2.0
```

<!-- en: d933328eb5 -->
### Rand::choice

Chọn ngẫu nhiên một phần tử trong danh sách:

```onion
val colors: List[String] = ["red", "green", "blue"]
val picked: String = Rand::choice(colors)
```

<!-- en: ad08dd44ae -->
### Rand::shuffle

Cho một bản sao đã xáo trộn của danh sách:

```onion
val cards: List[String] = ["A", "B", "C", "D"]
val shuffled: List[String] = Rand::shuffle(cards)
```

<!-- en: 9f6d727c0c -->
### Rand::sample

Chọn ngẫu nhiên `n` phần tử khác nhau trong danh sách, không hoàn lại:

```onion
val deck: List[String] = ["A", "B", "C", "D", "E"]
val hand: List[String] = Rand::sample(deck, 3)   // 3 distinct cards
```

`choice`, `shuffle` và `sample` nhận một `java.util.Random` làm đối số cuối. Với cùng một seed, lần chạy nào chúng cũng chọn như nhau:

```onion
val random = new java.util.Random(42L)
val order = Rand::shuffle(["A", "B", "C"], random)
```

<!-- en: 125e1f55e5 -->
### Rand::uuid

Tạo một chuỗi UUID ngẫu nhiên:

```onion
val id: String = Rand::uuid()   // e.g. "3fa85f64-5717-4562-b3fc-2c963f66afa6"
```

<!-- en: 439935e02b -->
### Rand::token

Tạo một bí mật không ai đoán được, cho liên kết đặt lại mật khẩu hoặc khóa API:

```onion
val token: String = Rand::token()      // 43 characters, safe in a URL; 256 random bits
val short: String = Rand::token(16)    // from 16 random bytes, the least it accepts
```

<!-- en: a84aa96b84 -->
## Module Assert

Các phép khẳng định cho kiểm thử trong `onion.Assert`. Ném `AssertionError` khi thất bại.

<!-- en: 281ddcbb66 -->
### Khẳng định cơ bản

```onion
Assert::isTrue(x > 0)
Assert::isFalse(list.isEmpty())
Assert::equals(expected, actual)
Assert::notEquals(a, b)
```

Mỗi hàm này còn có một bản nạp chồng nhận thông báo lỗi riêng làm đối số cuối:

```onion
Assert::isTrue(x > 0, "x must be positive")
Assert::isFalse(hasErrors, "must not have errors")
Assert::equals(expected, actual, "expected and actual should match")
Assert::notEquals(a, b, "a and b should differ")
```

`Assert::equals` trên văn bản nhiều dòng cho thấy những dòng nào khác nhau:

```text
The texts differ from line 4 on (- expected, + actual):
    ...
    b
    c
  - d
  + D
    e
```

<!-- en: 20506b35a2 -->
### Khẳng định về null

```onion
Assert::notNull(result)
Assert::isNull(errorMessage)
```

Chúng cũng nhận thông báo lỗi riêng:

```onion
Assert::notNull(result, "result must not be null")
Assert::isNull(errorMessage, "errorMessage should be null")
```

<!-- en: 444763b0ee -->
### Chủ động báo thất bại

```onion
if invalidState {
  Assert::fail("Should not reach here")
}
```

<!-- en: 88e3f657bb -->
## Module Timing

Tiện ích đo thời gian trong `onion.Timing`.

<!-- en: a906f44dcf -->
### Lấy thời gian hiện tại

```onion
val startNanos: Long = Timing::nanos()     // High-precision (System.nanoTime)
val startMillis: Long = Timing::millis()   // Wall clock (System.currentTimeMillis)
```

<!-- en: 1c33f4b282 -->
### Đo thời gian đã trôi qua

```onion
val start: Long = Timing::nanos()
// ... some operation ...
val elapsedNs: Long = Timing::elapsedNanos(start)      // Elapsed in nanoseconds
val elapsedMs: Double = Timing::elapsedMs(start)       // Elapsed in milliseconds (double, sub-ms precision)
val elapsedMillis: Long = Timing::elapsedMillis(start) // Elapsed in milliseconds since a Timing::millis() start
```

<!-- en: 8e9a6bc8b7 -->
### Định dạng thời gian

```onion
val nanos: Long = 1234567890L
val formatted: String = Timing::formatNanos(nanos)   // "1.23s"
// Output formats: "123ns", "45.67us", "12.34ms", "1.23s"

val millis: Long = 125000L
val formattedMs: String = Timing::formatMillis(millis)  // "2m5s"
// Output formats: "500ms", "1.23s", "2m30s"
```

<!-- en: 209b21562f -->
### Tạm dừng

```onion
Timing::sleep(1000L)        // Sleep for 1000 milliseconds
Timing::sleepNanos(500000L) // Sleep for 500,000 nanoseconds
```

Khoảng thời gian bằng không hoặc âm trả về ngay, nên `Timing::sleep(deadline - Timing::millis())` vẫn an toàn khi đã quá hạn.

<!-- en: 21faf9bec4 -->
### Đo thời gian chạy của một hàm

```onion
// Measure and print execution time, return result
val result: Int = Timing::measure { expensiveOperation() }
// Prints: "Elapsed: 123.45ms"
val result2: Int = Timing::measure("task") { expensiveOperation() }
// Prints: "task: 123.45ms"

// Same, but for a function that returns nothing
Timing::measureVoid { expensiveOperation() }
// Prints: "Elapsed: 123.45ms"
Timing::measureVoid("task") { expensiveOperation() }
// Prints: "task: 123.45ms"

// Get execution time in nanoseconds without printing
val timeNanos: Long = Timing::time { expensiveOperation() }
```

<!-- en: ce3d5cd8bf -->
## Module Log

Ghi các dòng nhật ký ra lỗi chuẩn, mỗi dòng có thời gian và mức (`onion.Log`).

```onion
Log::info("listening", ["port": 8080])
Log::warn("slow answer", ["ms": 1240, "path": path])
Log::error("could not save " + id, e)      // the stack trace follows
Log::debug("cache: " + cache)              // hidden unless asked for
```

```text
2026-12-22T09:25:23.120+09:00 INFO  listening port=8080
```

Mọi mức đều nhận một thông điệp, hoặc một thông điệp và một `Map` các trường. `warn` và `error` còn nhận một ngoại lệ; `error` nhận được cả trường lẫn ngoại lệ.

Môi trường quyết định những gì được hiện, nên không cần sửa chương trình:

| Biến | Giá trị | Mặc định |
|---|---|---|
| `ONION_LOG` | `debug`, `info`, `warn`, `error`, `off` | `info` |
| `ONION_LOG_FORMAT` | `text`, `json` (mỗi dòng một đối tượng) | `text` |

- `Log::setLevel("debug")` và `Log::setFormat("json")` làm việc đó từ trong chương trình, và được ưu tiên.
- `Log::isEnabled("debug")` cho biết một dòng có được hiện không. Dùng nó để bỏ qua việc tốn kém.
- Dấu xuống dòng trong thông điệp hoặc trường được ghi thành `\n`, nên văn bản từ bên ngoài không giả được một dòng.
- Trong JSON, các khóa riêng của dòng là `time`, `level`, `message` và `error`. Trường trùng một trong các tên đó được ghi thành `field.<name>`.

<!-- en: ba6138c321 -->
## Module Strings

Tiện ích chuỗi (`onion.Strings`, tự động import):

```onion
Strings::split("a,b,c", ",")          // List[String] ["a","b","c"]
"a, b;c".split(re"[,;]\s*")         // List[String] ["a","b","c"]: the parts between the matches
Strings::splitRegex("a1b2c", "[0-9]") // List[String] ["a","b","c"]
Strings::split("a,b,,", ",")          // ["a","b","",""]: trailing empty fields are kept
Strings::join(parts, "-")             // arrays or Lists
Strings::upper(s)
Strings::lower(s)
Strings::trim(s)
Strings::replace(s, "a", "b")
Strings::replaceRegex(s, "[0-9]+", "#")
Strings::startsWith(s, p)
Strings::endsWith(s, p)
Strings::contains(s, sub)      // sub may be one character
Strings::padLeft(s, 8, '0')
Strings::padRight(s, 8, ' ')
Strings::repeat(s, 3)
Strings::times("=", 40)     // the same as "=" * 40
```

Các hàm về chữ hoa/thường và kiểm tra:

```onion
Strings::capitalize("hello")             // "Hello"
Strings::decapitalize("Hello")           // "hello"
Strings::capitalizeWords("a b c")        // "A B C"
Strings::toCamelCase("user_name")        // "userName"; also from `user-name`, `user name`, `UserName`
Strings::toPascalCase("user_name")       // "UserName"
Strings::toSnakeCase("HTTPServerPort")   // "http_server_port"
Strings::toKebabCase("userName")         // "user-name"
Strings::equalsIgnoreCase(a, b)
Strings::containsIgnoreCase(s, sub)
Strings::count("banana", "a")            // 3
Strings::count("a1b2", (c) -> c.isDigit()) // 2, also `"a1b2".count { c -> c.isDigit() }`
Strings::filter("a1b2", (c) -> c.isDigit()) // "12"
Strings::map("ab", (c) -> c.toUpperCase()) // [A, B], a List
Strings::all("42", (c) -> c.isDigit())    // true: every character passes; also `any`
Strings::any("a1", (c) -> c.isDigit())    // true
Strings::isEmpty("")  // true
Strings::isBlank("   ")  // true
Strings::reverse("abc")                  // "cba"
Strings::lines("a\nb\r\nc")              // List[String] ["a","b","c"]
```

Bốn phương thức của văn bản nhận literal regex:

```onion
Strings::matches("a1", re"\w+")                       // true: the whole text; also "a1".matches(re"\w+")
Strings::findAll("a1b22", re"\d+")                    // ["1", "22"]
Strings::replaceAll("a1b22", re"\d+", "#")            // "a#b#"; `$1` is the first group
Strings::replaceAll("a1b22", re"\d+", (m) -> "<" + m[0] + ">")   // "a<1>b<22>"
```

Ký tự có các phép kiểm tra riêng: `c.isDigit()`, `c.isLetter()`, `c.isLetterOrDigit()`, `c.isWhitespace()`, `c.isUpperCase()`, `c.isLowerCase()`, `c.toUpperCase()`, `c.toLowerCase()`, và `c.digit()`, tức giá trị của `'7'` dưới dạng `Int` (-1 khi không phải chữ số). `'a'.code()` là 97.

Tạo hình và tách chuỗi:

```onion
Strings::removePrefix("unhappy", "un")   // "happy"
Strings::substringBefore("a.tar.gz", ".")      // "a", also "a.tar.gz".substringBefore("."); the whole text when there is no separator
Strings::substringAfter("a.tar.gz", ".")       // "tar.gz"
Strings::substringBeforeLast("a.tar.gz", ".")  // "a.tar"
Strings::substringAfterLast("a.tar.gz", ".")   // "gz"
Strings::take("2026-12-24", 4)           // "2026", also "2026-12-24".take(4); n is clamped
Strings::drop("2026-12-24", 5)           // "12-24"
Strings::takeLast("2026-12-24", 2)       // "24"
Strings::dropLast("2026-12-24", 3)       // "2026-12"
Strings::takeWhile("12px", (c) -> c.isDigit()) // "12", also "12px".takeWhile { c -> c.isDigit() }
Strings::dropWhile("12px", (c) -> c.isDigit()) // "px"
Strings::toList("abc")                   // ['a', 'b', 'c'], a List[Char]
Strings::removeSuffix("running", "ing")  // "runn"
Strings::truncate("hello world", 8, "...")   // "hello..."
Strings::center("hi", 6, '*')            // "**hi**"
Strings::ifBlank("   ", "default")       // "default"
Strings::words("  a  b  c ")             // List[String] ["a","b","c"]
Strings::chars("abc")                    // List ["a","b","c"]
Strings::substring("hello", 1)  // "ello"
Strings::substring("hello", 1, 3)  // "el"
Strings::slice("hello", 1..3)            // "ell", what "hello"[1..3] calls; throws outside the string
Strings::indexOf("hello", "l")  // 2
Strings::lastIndexOf("hello", "l")  // 3
```

Phân tích có ném `NumberFormatException` (`"not an integer: \"abc\""`) khi dữ liệu hỏng, theo cùng quy tắc với các dạng an toàn với null bên dưới; cũng gọi được là `"42".toInt()`:

```onion
Strings::toInt("42")
Strings::toLong("100")
Strings::toDouble("3.14")
```

Phân tích an toàn với null (trả về `null` hoặc giá trị dự phòng thay vì ném ngoại lệ):

```onion
Strings::toIntOrNull("42")               // 42, or null if not an int
Strings::toLongOrNull("100")
Strings::toDoubleOrNull("3.14")
Strings::toIntOr("nope", 0)              // 0
```

`toDoubleOrNull` chỉ nhận số thập phân thường hoặc theo ký hiệu khoa học (`3.14`, `-2.5e10`); các dạng literal của Java như `1d`, `0x1p3`, `NaN` và `Infinity` cho `null`.

Phần lớn các hàm này cũng là phương thức của chuỗi: `s.capitalize()`, `s.padLeft(8, '0')`. `String` của Java có vài phương thức trùng tên. Lời gọi trên giá trị sẽ chạy phương thức của Java:

| Lời gọi trên giá trị | Việc nó làm | Dạng `Strings::` |
|---|---|---|
| `s.split(",")` | nhận regex, cho `String[]`, bỏ các trường trống ở cuối | nhận văn bản thường, cho `List`, giữ lại chúng |
| `s.substring(10)` vượt quá cuối chuỗi | ném ngoại lệ | cho `""` |
| `s.lines()`, `s.chars()` | cho một stream của Java | cho `List` |
| `s.repeat(-1)` | ném ngoại lệ | cho `""` |
| `s.isBlank()` | coi mọi khoảng trắng Unicode là trống, chẳng hạn U+2003 | chỉ tính những gì `trim()` bỏ đi |
| `s.isEmpty()`, `s.trim()`, `s.contains(x)`, `s.startsWith(x)`, `s.endsWith(x)`, `s.indexOf(x)`, `s.lastIndexOf(x)`, `s.replace(a, b)`, `s.equalsIgnoreCase(x)` | ném `NullPointerException` khi `s` đến từ Java và là `null` | coi `null` là văn bản rỗng hoặc vắng mặt |

`parts.join("-")` ghi phần tử `null` thành `null`. `Strings::join(parts, "-")` ném `NullPointerException` với phần tử đó.

<!-- en: ca51fe9223 -->
## Module Files

Vào/ra tệp (`onion.Files`). Văn bản được đọc và ghi theo UTF-8 trên mọi JDK và nền tảng; `Files::readText(path, charset)` và `Files::writeText(path, content, charset)` nhận một `java.nio.charset.Charset` cho bảng mã khác:

```onion
Files::readText("path.txt")            // whole file as String
Files::readLines("path.txt")           // List[String]
Files::eachLine("big.log") { line -> count(line) }   // for a large file: one line in memory at a time
Files::writeText("out.txt", content)
Files::writeLines("out.txt", lines)    // List[String] -> one line per entry
Files::appendText("out.txt", content)  // appends, creating the file if needed
Files::readBytes(path) / Files::writeBytes(path, bytes)
Files::list("dir")                     // List of entry names
Files::listFiles("dir")                // List of java.io.File entries
Files::glob("dir", "*.on")             // glob-matched names
Files::walk("dir")                     // every file under dir, recursively: relative paths, sorted
Files::delete(path) / Files::exists(path)
Files::isFile(path) / Files::isDirectory(path)
Files::mkdirs(path)                    // creates dir + missing parents
Files::withTempDir { dir -> build(dir) } // a temporary directory for the block, deleted afterwards
Files::replaceText(path, text)         // replaces the file in one step: no reader sees half of it
Files::createTempDir("report")         // a new, empty temporary directory; returns its path
Files::deleteDir(path)                 // deletes the directory and everything in it
Files::size(path)                      // Long, size in bytes (0 if missing)
Files::lastModified(path)              // Long, epoch milliseconds for DateTime (0 if missing)
Files::copy(src, dst)                  // replaces dst if it exists
Files::move(src, dst)                  // rename; replaces dst if it exists
Files::copyDir(src, dst)               // recursive directory copy; rejects dst inside/equal to src
```

Các hàm về đường dẫn: tên tệp, thư mục cha, nối đường dẫn và phần mở rộng:

```onion
Files::getFileName("a/b/c.txt")        // "c.txt"
Files::getParent("a/b/c.txt")          // "a/b"
Files::getAbsolutePath("a/b/c.txt")    // absolute path resolved against the cwd
Files::joinPath("a/b", "c.txt")        // "a/b/c.txt"
Files::ext("report.txt")               // "txt"   (extension, keyword-safe name)
Files::stem("report.txt")              // "report"
Files::withExtension("report.txt", "md")   // "report.md"
```

<!-- en: d6828b2a70 -->
### Theo dõi tệp

`Files::watch(path)` cho biết những tệp nào thay đổi, trong một thư mục cùng mọi thứ bên dưới, hoặc trong một tệp:

```onion
Files::watch("src") { changes ->       // runs for each group of changes, and does not return
  println("changed: " + changes)       // changed: [main.on, util/text.on]
}
```

Khi không có hành động, nó cho một `FileWatcher`, và đối tượng này chờ khi bạn yêu cầu:

```onion
try (val watcher = Files::watch("src")) {
  val changes = watcher.next()         // waits; the changed files, sorted
  val more = watcher.next(1000L)       // an empty list when nothing changes in a second
}
```

- Danh sách chứa các tệp được thêm, sửa hoặc xóa, đặt tên như `Files::walk` đặt.
- Các tệp được lưu cùng lúc nằm trong một danh sách.
- Những gì bắt đầu bằng dấu chấm bị bỏ qua: `.git`, tệp swap của trình soạn thảo.
- `watcher.close()` kết thúc `next()` của một luồng khác, với danh sách rỗng.
- Nó hoạt động trên ổ đĩa mạng và trong thư mục được gắn vào container. Nó xem các tệp khoảng mười lần mỗi giây, và thưa hơn khi có nhiều tệp.

<!-- en: 477fe20f4b -->
## Module Resources

Các điểm vào đứng sau những literal chuỗi có tiền tố của Onion (`onion.Resources`). Module nằm trong danh sách import tĩnh mặc định, nên mọi hàm tạo này gọi được mà không cần tên lớp, đúng như các literal mà chúng đứng sau:

```onion
Resources::file(path)                  // same as file"path" / file(path), a FileResource
Resources::http(url)                   // same as http"url" / http(url), an HttpResource
Resources::re(pattern)                 // same as re"pattern" / re(pattern), a compiled Pattern
Resources::duration(text)              // same as duration"text" / duration(text), a java.time.Duration
```

`file"x"` được chuyển thành lời gọi không kèm tên lớp `file("x")`; với đường dẫn động, hãy dùng thẳng dạng hàm (`file(pathVariable)`). Literal và hàm hoàn toàn tương đương. `http"…"` / `http(url)` và `re"…"` / `re(pattern)` cũng vậy.

`duration"1h30m"` là một khoảng thời gian, viết bằng các đơn vị `w`, `d`, `h`, `m`, `s` và `ms`. Literal không phải khoảng thời gian là lỗi biên dịch (E0131). Văn bản từ bên ngoài thì qua `Format::parseDuration`, hàm này cho `null` thay vì ném ngoại lệ. Những hàm sau nhận khoảng thời gian:

```onion
Timing::sleep(duration"1.5s")
val cleanup = Concurrent::every(duration"1m") { store.purge() }
Future::delay(duration"200ms")
f.timeout(duration"2s")
f.awaitTimeout(duration"2s")
Http::request("GET", url).timeout(duration"5s")
```

<!-- en: f6463ae8a4 -->
## FileResource

Đối tượng đứng sau literal `file"…"` (dạng động: `file(path)`), do `onion.Resources::file` trả về. Nó gộp một đường dẫn với các thao tác đọc và ghi của riêng tệp đó; bước phân tích được chọn bởi phương thức đọc mà bạn gọi:

```onion
val f = file"data.csv"
f.path()                               // the underlying path string, "data.csv"
f.exists()                             // Boolean

f.text()                               // whole file as String (UTF-8)
f.lines()                              // List[String]
f.eachLine { line -> println(line) }   // each line, without loading the whole file
f.json()                               // parsed JSON value (see Json::parse)
f.csv()                                // List of List of String (see Csv::parse)
f.xml()                                // Xml::parseBytes of the file
f.toml()                               // Toml::parse of the text
f.yaml()                               // Yaml::parse of the text
f.csvRows()                            // List of Map, header -> value (see Csv::parseWithHeader)

f.write("new content")                 // replaces the file's contents
f.append("more\n")                     // appends, creating the file if needed
```

Các phương thức cố định ở trên giới hạn những gì một tệp có thể được đọc thành. `read(shape)` mở rộng giới hạn đó: bước phân tích đến từ `Shape[T]` bạn truyền vào, và lỗi đọc mang đường dẫn của tệp vào `Defect` nhận được (nên nó nói rõ *tệp nào*):

```onion
val o: Outcome[Config] = file"app.json".read(shape)     // Outcome[T], not an exception
```

`readLossless(shape)` là bản không mất mát: nửa đọc của thấu kính cấu hình, đi cùng `Lossless::edit`/`render` để viết lại đúng một giá trị tại chỗ mà vẫn giữ chú thích, khoảng cách và thứ tự khóa:

```onion
val lossless: Outcome[Lossless[Config]] = file"app.conf".readLossless(shape)
```

`eachLine(shape)` đọc mỗi dòng một giá trị, giữ cả các dòng phân tích được lẫn `Defect` của những dòng không được, mỗi cái kèm dòng của nó trong tệp:

```onion
val results: List[Outcome[Row]] = file"data.log".eachLine(shape)
```

<!-- en: 3c6d2b71f4 -->
## Module Json

Phân tích và ghi JSON (`onion.Json`). Biểu diễn trung gian là `Map`/`List`/giá trị vô hướng thường của Java (`String`/`Long`/`Double`/`Boolean`/`null`):

```onion
val obj = Json::parse("{\"name\": \"kota\"}")
Json::getString(obj, "name")           // a String?: null if absent; also getInt/getDouble/getBoolean
Json::stringify(obj)
Json::stringifyPretty(obj)

// Building a value to stringify
val m = Json::object()                 // empty Map
m.put("x", 1)
Json::stringify(m)                     // {"x":1}
val a = Json::array()                  // empty List, for JSON array values

// A non-finite Double/Float (NaN, +/-Infinity) stringifies as the JSON literal `null` --
// JSON has no token for one, and Json::parse can never produce one either
Json::stringify(0.0d / 0.0d)           // "null"

// A record serializes as a JSON object of its components, in declaration order,
// recursing into nested records/Lists/Maps the same way a Map's values already do.
record Point(x: Int, y: Int)
Json::stringify(new Point(1, 2))       // {"x":1,"y":2}

// A Set or a Java array is a JSON array too, in iteration order
Json::stringify(args.toList)           // ["a","b"]; Json::stringify(args) gives the same

// Navigable wrapper: index with [] and convert with as-methods
val v = Json::value(jsonText)
v["users"][0]["name"].asString()
```

Các hàm thường `getString`/`getInt`/`getLong`/`getDouble`/`getFloat`/`getBoolean`/`getShort`/`getByte` trả về giá trị đóng hộp, là `null` khi thiếu khóa hoặc sai kiểu; gán thẳng nó vào một kiểu nguyên thủy không null sẽ ném `NullPointerException`. `getStringOr`/`getIntOr`/ `getLongOr`/`getDoubleOr`/`getFloatOr`/`getBooleanOr(obj, key, default)` thì trả về kiểu nguyên thủy với giá trị dự phòng rõ ràng:

```onion
val obj = Json::parse("{}")
Json::getIntOr(obj, "missing", 42)     // 42, no NPE
Json::getStringOr(obj, "name", "anon") // "anon"
```

Khóa bị thiếu hoặc chỉ mục ngoài phạm vi trên lớp bao `Json::value` cho một `Value` chứa null thay vì ném ngoại lệ, nên chuỗi như `v["users"][99]["name"]` vẫn an toàn cho đến khi bạn chuyển đổi: ở cuối chuỗi, `asString()`/`asInt()`/v.v. trả về `null`/`0`/`false`. `asInt()`/`asLong()` cũng cho `0` với số có phần lẻ (`3.7`) hoặc số ngoài phạm vi của kiểu, không bao giờ cho số bị cắt cụt hay quay vòng. `Value` còn có `isNull()` (giá trị bên dưới có phải `null` không?), `size()` (số phần tử với Value là mảng hoặc đối tượng, ngược lại là `0`) và `raw()` (`Map`/`List`/giá trị vô hướng/`null` bên dưới).

`Json::parseOrNull(json)` hoạt động như `Json::parse(json)` nhưng trả về `null` khi dữ liệu hỏng thay vì ném `Json.JsonParseException`. Nó có ích khi lỗi phân tích chỉ là một trường hợp "không có" nữa, chứ không phải lỗi cần xử lý riêng:

```onion
val obj = Json::parseOrNull("not json")   // null, no exception
```

Độ lồng nhau giới hạn ở 512 cấp. Dữ liệu sâu hơn là một `Json.JsonParseException` ("Nesting too deep"), nên `parseOrNull` trả về `null` cho nó.

Khi bạn muốn xử lý lỗi dữ liệu hỏng, ngoài `message()` thông thường, `Json.JsonParseException` còn có `getPosition()`: vị trí ký tự trong dữ liệu mà việc phân tích dừng lại:

```onion
try {
  Json::parse("{bad json")
} catch e: Json.JsonParseException {
  IO::println(e.message() + " at offset " + e.getPosition())
}
```

`Json::asObject(obj)` và `Json::asArray(obj)` là phép ép kiểu an toàn trên biểu diễn `Map`/`List` thường: mỗi hàm trả về đối số đã ép thành `Map`/`List` khi kiểu lúc chạy khớp, ngược lại là `null`. Chúng tiện khi `Json::get`, `Json::parse` hoặc `Json::parseOrNull` trả về `Object` và bạn cần lại Map/List để duyệt:

```onion
val obj = Json::parse("{\"tags\": [\"a\", \"b\"]}")
val tags = Json::asArray(Json::get(obj, "tags"))   // List, or null if "tags" wasn't an array
```

<!-- en: 0e54a302f9 -->
## Module Yaml

Đọc và ghi YAML 1.2 theo cách các tệp cấu hình dùng nó (`onion.Yaml`). Các giá trị giống của `Json`: một ánh xạ là `LinkedHashMap`, một dãy là `ArrayList`, và giá trị vô hướng ứng với cùng các kiểu Java. Số nguyên vượt quá `Long` là `BigInteger`.

| Những gì đọc được | Ví dụ |
|---|---|
| Ánh xạ và dãy lồng nhau | `services:` với `web:` bên dưới, `- name: a` |
| Tập hợp trong ngoặc, kể cả trên nhiều dòng | `[a, b]`, `{x: 1}`, và do đó cả JSON |
| Văn bản dạng khối | `run: \|` giữ dấu xuống dòng, `>` nối các dòng; `-` và `+` đặt sau chúng cũng dùng được |
| Neo, bí danh và phép trộn | `&base`, `*base`, `<<: *base` |
| Nhiều tài liệu trong một luồng | `Yaml::parseAll` |

Những gì nó không đọc được là lỗi kèm số dòng, không bao giờ là dữ liệu bị mất: một thẻ (`!!str 5`, `!Ref x`), neo trên khóa, ánh xạ hoặc dãy làm khóa, khóa viết hai lần, và tài liệu chỉ là một giá trị vô hướng.

<!-- en: 263ecad1bc -->
### Yaml::parse

```onion
val data = Yaml::parse("name: Alice\nage: 30\ntags: [admin, dev]\n") as Map[String, Object]
println(data["age"])                     // 30, a Long
println(data["tags"])                    // [admin, dev], an ArrayList
val text = Yaml::parse(Files::readText("compose.yaml"))
val same = file"compose.yaml".yaml()     // the same, shorter
```

`Yaml::parse` đọc một tài liệu; tài liệu thứ hai là lỗi. Văn bản rỗng cho một map rỗng. `Yaml::parseAll(text)` đọc tất cả vào một `List`, và bỏ qua tài liệu không có gì bên trong:

```onion
val manifests = Yaml::parseAll("kind: Service\n---\nkind: Deployment\n")   // two maps
```

| Giá trị | Kiểu |
|---|---|
| không có gì, `null`, `~` | `null` |
| `true`, `false` | `Boolean` |
| `42`, `-7` | `Long` |
| `3.14`, `1e3` | `Double` |
| `"..."` | `String`, với các chuỗi thoát như `\n` và `\u00e9` |
| `'...'` | `String`, nguyên như viết; `''` là một dấu `'` |
| mọi thứ khác | `String` |

- Dấu `#` sau khoảng trắng mở đầu chú thích, nhưng không phải khi ở trong nháy: `a: 1 # note` là số 1, còn `b: 'q # no'` là văn bản `q # no`.
- Khóa cũng đặt trong nháy được theo các cách đó: `'a: b': 1` có khóa `a: b`.
- Văn bản không phải YAML ném `Yaml.YamlParseException`; `getLine()` là số dòng, tính từ 1. `Yaml::parseOrNull(text)` thì cho `null`.

```onion
try {
  Yaml::parse("no colon here")
} catch e: Yaml.YamlParseException {
  IO::println(e.message() + " at line " + e.getLine())
}
```

<!-- en: 395609b69d -->
### Yaml::stringify

Ghi một `Map` hoặc `List`. Phần lồng bên trong thụt vào hai cột, còn phần rỗng là `{}` hoặc `[]`:

```onion
val service: Map[String, Object] = ["image": "nginx", "ports": ["80:80"], "env": ["DEBUG": true]]
println(Yaml::stringify(service))
// image: nginx
// ports:
//   - "80:80"
// env:
//   DEBUG: true
```

Khóa hoặc văn bản mà đọc lại sẽ thành thứ khác được đặt trong nháy: có `:` hoặc `#`, trông như số hoặc boolean, hoặc bắt đầu bằng ký hiệu như `[` hay `*`. Giá trị vô hướng ở cấp cao nhất, `null`, NaN hoặc vô cực ném `IllegalArgumentException`.

<!-- en: 658cbd029b -->
### Bảo đảm khi ghi rồi đọc lại

`Yaml::parse(Yaml::stringify(m))` bằng `m` với mọi `Map` hoặc `List` mà `Yaml::parse` đã cho. Với record có `derive!(Yaml)`, `fromYaml(toYaml(v)) == v`.

<!-- en: 420b91fc2a -->
### Dùng với `derive!(Yaml)`

`derive!(Yaml)` cho một record phẳng `toYaml` và `fromYaml`; `fromYaml` cho `null` với văn bản không khớp. Xem [Record — derive!](specification.md#derive-record-serde-derivation).

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val cfg = new ServerConfig("localhost", 8080, false)
val yaml = cfg.toYaml()
// "host: localhost\nport: 8080\ndebug: false\n"

val cfg2 = ServerConfig::fromYaml(yaml)   // ServerConfig? — null on parse/convert failure
```

- `fromYamlList(text)` đọc một danh sách record. Nó bỏ qua phần tử không khớp.
- `derive!(Json, Yaml)` cho cả hai định dạng:

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

val u = new User("ko", 3)
val viaJson = User::fromJson(u.toJson())   // == u
val viaYaml = User::fromYaml(u.toYaml())  // == u
```

<!-- en: b30db183f3 -->
## Module Toml

Đọc và ghi TOML 1.0, định dạng của `onion.toml`, `Cargo.toml` và `pyproject.toml` (`onion.Toml`). Những gì TOML 1.1 thêm vào cũng đọc được, chẳng hạn bảng nội tuyến trên nhiều dòng.

| TOML | Onion |
|---|---|
| bảng, bảng nội tuyến | `LinkedHashMap[String, Object]` |
| danh sách, `[[tables]]` | `ArrayList[Object]` |
| văn bản, số nguyên, số thực, boolean | `String`, `Long`, `Double`, `Boolean` |
| ngày, giờ, cả hai, cả hai kèm độ lệch múi giờ | `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime` |

```onion
val data = Toml::parse("title = \"x\"\n[server]\nport = 8080\n")
val server = data["server"] as Map[String, Object]
println(server["port"])                     // 8080, a Long
val project = file"onion.toml".toml()       // reads a file
```

- Văn bản không phải TOML ném `Toml.TomlParseException`; `getLine()` là số dòng. `Toml::parseOrNull(text)` thì cho `null`.
- Để đọc một tệp vào các record và được báo mọi lỗi sai, hãy dùng [`shape doc = toml`](../guide/shapes.md).

`Toml::stringify(table)` ghi một `Map`. Map lồng nhau thành `[tables]`, và danh sách map thành `[[tables]]`:

```onion
val table: Map[String, Object] = ["name": "x", "server": ["port": 8080], "jobs": [["id": 1], ["id": 2]]]
println(Toml::stringify(table))
// name = "x"
//
// [server]
// port = 8080
//
// [[jobs]]
// id = 1
//
// [[jobs]]
// id = 2
```

TOML không có null. Mục có giá trị `null` bị bỏ qua, và `null` trong danh sách ném `IllegalArgumentException`.

<!-- en: dc1c197032 -->
## Module Xml

Đọc và ghi XML (`onion.Xml`), chẳng hạn một feed, một hóa đơn hoặc `pom.xml`.

```onion
val feed = Xml::parse("<feed><item id=\"1\"><title>First</title></item></feed>")
foreach item in feed.all("item") {
  println("" + item.attribute("id") + ": " + item.textOf("title"))     // 1: First
}
val pom = file"pom.xml".xml()                   // reads a file, in the encoding it names
```

`Xml::parse` cho phần tử gốc, một `Xml.Element`:

| Phương thức | Kết quả |
|---|---|
| `e.name()` | Tên, kèm tiền tố của nó, như trong `svg:rect` |
| `e.attribute(name)`, `e.attributes()` | Một thuộc tính (hoặc `null`), hoặc một `Map` gồm tất cả |
| `e.child(name)` | Phần tử đầu tiên ngay bên trong có tên này, hoặc `null` |
| `e.children()`, `e.children(name)` | Các phần tử ngay bên trong, tất cả hoặc chỉ những cái có tên này |
| `e.all(name)` | Mọi phần tử có tên này bên trong, dù sâu đến đâu |
| `e.text()` | Toàn bộ văn bản bên trong |
| `e.textOf(name)` | Văn bản của `child(name)`, hoặc `null` |
| `e.nodes()` | Các phần tử và văn bản ngay bên trong, theo thứ tự |

Để ghi XML, hãy dựng các phần tử. Thuộc tính hoặc nút có thể là giá trị bất kỳ; `&` và `<` được thoát:

```onion
val order = new Xml.Element("order", ["id": 7], [new Xml.Element("note", ["fast & safe"])])
println(Xml::stringify(order))      // <order id="7"><note>fast &amp; safe</note></order>
println(Xml::pretty(order))         // the same over several lines
```

- Đọc XML từ người lạ là an toàn. `Xml::parse` không bao giờ mở tệp hay địa chỉ mà văn bản nêu tên, và từ chối các thực thể (entity) mà văn bản định nghĩa.
- Văn bản không phải XML ném `Xml.XmlParseException`; `getLine()` là số dòng. `Xml::parseOrNull(text)` thì cho `null`.
- `Xml::parseBytes(bytes)` đọc các byte theo bảng mã mà tài liệu nêu, chẳng hạn Shift_JIS.
- `Xml::escape(text)` thoát một văn bản để dùng trong XML do chương trình tự ghép.
- Chú thích và chỉ thị xử lý bị bỏ qua.

<!-- en: 522157c278 -->
## Module Config

Đọc cấu hình từ JSON bằng đường dẫn có dấu chấm, và cho biến môi trường ghi đè (`onion.Config`). Với YAML hoặc TOML, hãy dùng [`Yaml`](#yaml-module) hoặc [`Toml`](#toml-module):

```onion
val config = Config::loadJson("config.json")          // reads + parses a JSON file
val config2 = Config::parseJson("{\"port\": 8080}")   // parses a JSON string directly

Config::get(config, "database.host")                   // raw value, or null if not found
Config::getString(config, "database.host", "localhost")
Config::getInt(config, "database.port", 5432)         // the default if the number is a fraction or out of Int range
Config::getLong(config, "database.maxConnections", 10L)
Config::getDouble(config, "database.timeout", 30.0)
Config::getBoolean(config, "database.ssl", false)
```

Đường dẫn đi qua các đối tượng và danh sách. Con số trong đó là chỉ mục của danh sách:

```onion
val config = Config::parseJson("{\"users\": [{\"name\": \"Alice\"}, {\"name\": \"Bob\"}]}")
Config::getString(config, "users.0.name", "unknown")   // "Alice"
```

Cấu hình có thể là `Map` và `List` bất kỳ, không chỉ là JSON đã phân tích. Map dựng bằng literal map hoặc `HashMap` của Java hoạt động như nhau.

Khóa bị thiếu, chỉ mục ngoài phạm vi và giá trị khác kiểu đều cho giá trị mặc định. Các hàm lấy số cũng đọc được số viết dưới dạng văn bản. `hasPath` cho biết một đường dẫn có tồn tại không:

```onion
Config::hasPath(config, "database.host")   // true / false
```

`getEnv` đọc một biến môi trường. `getWithEnvOverride` đọc một đường dẫn, nhưng nếu biến được đặt thì biến thắng:

```onion
Config::getEnv("PORT", "3000")
Config::getWithEnvOverride(config, "database.host", "DB_HOST", "localhost")
```

`Config::env` đọc nhiều biến vào một record, theo JSON shape của nó:

```onion
record Settings(databaseUrl: String, workers: Int = 4) { shape doc = json }

val settings = Config::env(Settings::doc())   // DATABASE_URL and WORKERS
```

- Trường là giá trị vô hướng, ngày, enum hoặc `BigDecimal`, không phải danh sách hay record. Chỉ `T?` hoặc trường có giá trị mặc định mới được bỏ trống, và biến rỗng được coi như chưa đặt.
- Một `IllegalStateException` nêu tên mọi biến bị thiếu hoặc không khớp.
- `Config::env(shape, variables)` thì đọc một map, dùng cho kiểm thử.

<!-- en: 3779ad846f -->
## Module Csv

Đọc và ghi CSV theo RFC 4180, không cần thư viện khác (`onion.Csv`, tự động import). Nó xử lý trường trong nháy, dấu phẩy và xuống dòng bên trong, và dấu nháy viết đôi. Trường trong nháy không được đóng sẽ ném `IllegalArgumentException` nêu dòng mở nháy, thay vì nuốt hết phần dữ liệu còn lại.

```onion
val rows = Csv::parse(text)                  // List of List of String
val recs = Csv::parseWithHeader(text)        // List of Map (header -> value)
                                             // a repeated header keeps its last column;
                                             // a different value in an earlier one throws

Csv::column(rows, 0)                          // one positional column
Csv::columnByName(recs, "age")                // one header-named column

val out  = Csv::stringify(rows)               // rows -> CSV text
val out2 = Csv::stringifyWithHeader(recs)     // records -> CSV (inverse of parseWithHeader)
```

<!-- en: 73c797b55d -->
## Module Hash

Giá trị băm mật mã và checksum (`onion.Hash`). Mỗi hàm băm các byte UTF-8 của một chuỗi và trả về kết quả dạng hex chữ thường.

```onion
Hash::sha256("password")   // 64-char hex
Hash::sha512(text)         // 128-char hex
Hash::md5(text) / Hash::sha1(text)   // checksums / interop (not collision-safe)
Hash::crc32("123456789")   // "cbf43926", the checksum in a ZIP; it finds accidents, not forgeries
```

Để băm nguyên các byte, chẳng hạn của một tệp, hãy dùng các biến thể `...Bytes`. Kết quả của chúng khớp với `sha256sum`, kể cả với tệp không phải văn bản UTF-8:

```onion
Hash::sha256Bytes(Files::readBytes("photo.jpg"))   // 64-char hex
Hash::crc32Bytes(Files::readBytes("photo.jpg"))    // 8 hex digits
Hash::md5Bytes(bytes) / Hash::sha1Bytes(bytes) / Hash::sha512Bytes(bytes)
```

Với mật khẩu, hãy dùng hai hàm này. Chúng cố ý chậm, và thêm salt cho từng mật khẩu:

```onion
val stored = Hash::password("open sesame")       // the text to keep
Hash::checkPassword("open sesame", stored)       // true; false when stored is null
```

Để ký một thông điệp bằng khóa dùng chung, như webhook vẫn làm, hãy dùng `Hash::hmacSha256(key, text)`. So sánh chữ ký bằng `Hash::same`, hàm này tốn cùng thời gian dù hai văn bản khác nhau ở đâu:

```onion
def isFromPartner(body: String, signature: String, key: String): Boolean =
  Hash::same(Hash::hmacSha256(key, body), signature)
```

`Hash::hmacSha256Bytes(key, bytes)` ký các byte thô bằng một khóa thô.

Mỗi hàm băm cũng là phương thức mở rộng có sẵn của `String`, nên viết được thành chuỗi phương thức thay cho lời gọi tĩnh:

```onion
"password".sha256()        // same as Hash::sha256("password")
"x".base64Encode().sha256().substring(0, 8)   // chains with Codec below
```

`Hash::sha256(text)` và các hàm băm khác coi văn bản `null` là rỗng.

<!-- en: f990c6bc26 -->
## Module Codec

Mã hóa và giải mã văn bản (`onion.Codec`): Base64, hex và dạng URL/phần trăm.

```onion
val enc = Codec::base64Encode("Hello")    // "SGVsbG8="
Codec::base64Decode(enc)                  // "Hello"
Codec::hexEncode("Hi")
Codec::hexDecode("4869")
Codec::urlEncode("a b&c")
Codec::urlDecode(s)
Codec::htmlEscape("<b>T&J</b>")           // "&lt;b&gt;T&amp;J&lt;/b&gt;"; for what a user wrote, shown in a page
Codec::base64UrlEncode("a?b>")            // "YT9iPg", as in a JWT; Codec::base64UrlDecode reads it
```

Với byte, chẳng hạn của một bức ảnh, mỗi dạng có một cặp hàm kết thúc bằng `Bytes`:

| Byte thành văn bản | Văn bản thành byte |
|---|---|
| `Codec::base64EncodeBytes(bytes)` | `Codec::base64DecodeBytes(text)` |
| `Codec::base64UrlEncodeBytes(bytes)` | `Codec::base64UrlDecodeBytes(text)` |
| `Codec::hexEncodeBytes(bytes)` | `Codec::hexDecodeBytes(text)` |

- `base64Decode` bỏ qua khoảng trắng, nên dấu xuống dòng ở cuối tệp hoặc các dòng 76 cột của `base64` giải mã được ngay. Dấu thứ tự byte ở đầu (tệp lưu dạng "UTF-8 with BOM") cũng được bỏ qua.
- Dữ liệu hỏng đưa vào hàm giải mã ném `IllegalArgumentException` nêu rõ vấn đề, ví dụ `invalid Base64 character '!' at index 10` (ký tự vô hình hoặc ngoài ASCII hiện thành `U+00A0`) hoặc `invalid % escape at index 3 in "100%zz"`.

Chúng cũng là phương thức mở rộng có sẵn của `String`:

```onion
"Hello".base64Encode().base64Decode()   // "Hello"
"Hi".hexEncode()
"4869".hexDecode()
"a b&c".urlEncode()
s.urlDecode()
```

<!-- en: 532ef96087 -->
## Module Url

Một địa chỉ web được tách ra, và ghép lại mà không phải dán văn bản (`onion.Url`).

```onion
val api = Url::of("https://api.example.com/v1")
val page = api.child("users").child("Ann Lee").withQuery("page", 2)
println(page)                    // https://api.example.com/v1/users/Ann%20Lee?page=2

page.host()                      // "api.example.com"
page.port()                      // 443, the scheme's own when none is written
page.segments()                  // ["v1", "users", "Ann Lee"]
page.query("page")               // "2", or null when it is absent
page.resolve("../groups")        // https://api.example.com/v1/groups
```

| Lời gọi | Kết quả |
|---|---|
| `Url::parse(text)` | Địa chỉ, hoặc `null` khi văn bản không phải địa chỉ có scheme và host |
| `Url::of(text)` | Giống vậy, nhưng ném `IllegalArgumentException` |
| `u.scheme()`, `u.path()`, `u.fragment()` | Các phần còn lại. `path` vẫn giữ các chuỗi thoát |
| `u.query()`, `u.queryAll(name)` | Phần truy vấn dưới dạng `Map`; mọi giá trị của một tên lặp lại |
| `u.child(name)` | Xuống một bậc, không kèm truy vấn. `/` trong tên được thoát; `..` bị từ chối |
| `u.withPath(path)`, `u.withFragment(text)` | Đường dẫn hoặc fragment khác |
| `u.withQuery(name, value)`, `u.addQuery(name, value)`, `u.withoutQuery(name)` | Thay, thêm hoặc bỏ một giá trị truy vấn |
| `u.resolve(link)` | Liên kết trên trang đó dẫn đến đâu |

Một `Url` không bao giờ đổi: mỗi hàm này cho một cái mới. Truyền nó cho `Http` dưới dạng văn bản: `Http::get(u.toString())`.

<!-- en: b5a6d5288a -->
## Module Crypt

Mã hóa văn bản hoặc byte bằng một khóa mà cả hai bên cùng giữ (`onion.Crypt`, AES-256-GCM).

```onion
val key = Crypt::newKey()                       // make it once, keep it in the environment
val hidden = Crypt::encrypt(key, "4111-1111")   // "v1.l40MPCTK..."
Crypt::decrypt(key, hidden)                     // "4111-1111"
```

- `Crypt::decrypt` cho `null` khi khóa là khóa khác, hoặc khi một ký tự của văn bản đã bị đổi.
- Mỗi lần gọi `Crypt::encrypt` cho một văn bản khác, nên hai bí mật giống nhau trông không giống nhau.
- Kết quả chỉ có chữ cái, chữ số, `.`, `-` và `_`. Nó vừa với cookie, URL hoặc một cột.
- Với byte, hãy dùng `Crypt::encryptBytes(key, bytes)` và `Crypt::decryptBytes(key, hidden)`.
- Văn bản không phải khóa ném `IllegalArgumentException`.
- Với mật khẩu mà một người dùng để đăng nhập, hãy dùng `Hash::password`. Nó không đảo ngược được.

<!-- en: 9c08332662 -->
## Module Stats

Tổng hợp số trên một danh sách số (`onion.Stats`). `sum` chính xác theo kiểu phần tử; các phép tổng hợp khác nhận `List[Int]`, `List[Long]` hoặc `List[Double]` và tính với độ chính xác kép.

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.sum()             // 100   (an Int; Stats::sum(xs) is the same call)
Stats::average(xs)   // 25.0       Stats::median(xs)   // 25.0
Stats::min(xs) / Stats::max(xs)    // 10.0 / 40.0
Stats::variance(xs) / Stats::stddev(xs)
Stats::percentile(xs, 95.0)          // 38.5, which 95 % of the numbers do not exceed; 50.0 is the median
Stats::mode(["a", "b", "b"])         // "b", the most frequent value; null for an empty list
Stats::correlation([1, 2, 3], [2.0, 4.0, 6.0])   // 1.0; -1.0 when one falls as the other grows
```

`sum` dùng được trên danh sách `Int`, `Long`, `Double`, `Float`, `BigInteger` và `BigDecimal` (qua `onion.typeclass.Numeric`). `Int` và `Long` ném `ArithmeticException` khi tràn số, `BigDecimal` là chính xác, và phần tử `null` bị bỏ qua. Danh sách có kiểu phần tử khác (`Short`, `Number`) là E0119; hãy viết `xs.sumBy { x -> x.doubleValue() }`. Để có tổng `Double` của danh sách `Int`, hãy viết `(xs.sum() as Double)`.

`xs.min()` và `xs.max()` là phương thức khác, của chính danh sách. Chúng cho kiểu của phần tử, và ném `NoSuchElementException` với danh sách rỗng. `Stats::min` và `Stats::max` cho một `Double`, và `0.0` với danh sách rỗng:

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.min()             // 10   (Int — the list's own min, not onion.Stats::min)
Stats::min(xs)       // 10.0 (Double, and 0.0 rather than a throw for [])
```

<!-- en: 09e6753e9f -->
## Module Format

Định dạng dễ đọc, không phụ thuộc locale (`onion.Format`): dấu nhóm chữ số, phần thập phân, kích thước và khoảng thời gian. Để có dấu phân cách hàng nghìn cho số nguyên, hãy dùng `Format::integer`; `Format::number` nhóm chữ số của một `Double` và làm tròn đến số chữ số thập phân cố định.

```onion
Format::integer(1234567)          // "1,234,567"  (thousands separator / digit grouping)
Format::number(1234.5678, 2)      // "1,234.57"
Format::fixed(3.14159, 2)         // "3.14"
Format::percent(0.756, 1)         // "75.6%"; percent(0.756) is "76%"
Format::bytes(1536)               // "1.5 KB"  (1024-based)
Format::duration(3661)            // "1h 1m 1s"
Format::duration(java.time.Duration::ofMillis(2500))   // "2s 500ms"
Format::parseDuration("1h30m")    // a java.time.Duration; also "2d 4h", "1.5s", "250ms", "PT1H30M"; null for "90"
Format::ordinal(21)               // "21st"
Format::format(java.time.LocalDate::of(2026, 12, 24), "d MMM yyyy")   // "24 Dec 2026"; any java.time value; also date.format("...")
```

Bên trong chuỗi, hãy viết định dạng sau dấu hai chấm. Đó là định dạng của `printf`, không có `%`:

```onion
val price = 1234.5
val n = 42
println("#{price:.2f}")       // 1234.50
println("#{price:,.2f}")      // 1,234.50
println("#{price:,}")         // 1,234.5: the decimals stay as they are
println("#{n:05d}")           // 00042
println("#{n:x}")             // 2a
println("#{0.1256:.1%}")      // 12.6%
println("[#{price,12:.1f}]")  // [      1234.5]: 12 columns wide
```

| Chữ | Dành cho |
|---|---|
| `f`, `e`, `%` | số bất kỳ; `%` nhân với 100 |
| `d`, `x`, `X`, `o` | số nguyên; số khác ném `IllegalArgumentException` |

`Format::number(price, ",.2f")` làm giống vậy với định dạng nằm trong một biến. Dấu thập phân luôn là `.`, dù locale là gì.

Mỗi hàm cũng là phương thức mở rộng có sẵn trên số nhận nó (`Long` cho `integer`/`bytes`/`duration`/`ordinal`, `Double` cho `number`/`fixed`/`percent`):

```onion
(1536L).bytes()                   // "1.5 KB"
(3661L).duration()                // "1h 1m 1s"
(21L).ordinal()                   // "21st"
(0.756).percent(1)                // "75.6%"
(3.14159).fixed(2)                // "3.14"
```

<!-- en: 9afda27306 -->
## Module Text

Dàn trang văn bản trên console (`onion.Text`): xuống dòng theo từ, thụt lề và bảng căn cột.

```onion
Text::wrap("a long sentence ...", 40)   // List of wrapped lines
Text::indent("a\nb", "> ")              // "> a\n> b"
Text::dedent("    a\n    b")            // "a\nb"

Text::table([["Name", "Dept"], ["Alice", "Eng"], ["Bob", "Sales"]])
// Name   Dept
// Alice  Eng
// Bob    Sales

// With a header, cells may be of any type, and numbers line up on the right.
Text::table(["Item", "Qty"], [["Apple", 5], ["Melon", 12]])
// Item   Qty
// -----  ---
// Apple    5
// Melon   12
```

`wrap` và `table` đo độ rộng bằng cột của terminal: một ký tự toàn độ rộng (tiếng Nhật, Trung, Hàn) tính là hai. `wrap` ngắt ở khoảng trắng, và cả giữa các ký tự toàn độ rộng, nên văn bản không có khoảng trắng cũng xuống dòng được:

```onion
Text::wrap("吾輩は猫である。名前はまだ無い。", 10)
// ["吾輩は猫で", "ある。名前", "はまだ無", "い。"]
```

Dấu câu đóng (`。`, `」`) không bao giờ đứng đầu dòng, và dấu ngoặc mở (`「`) không bao giờ đứng cuối dòng. Tiếng Hàn tách từ bằng khoảng trắng, nên một từ tiếng Hàn không bao giờ bị cắt: `Text::wrap("나는 학교에 갑니다", 10)` là `["나는", "학교에", "갑니다"]`.

Mỗi hàm cũng là phương thức mở rộng có sẵn trên đối tượng nhận (`String` cho `wrap`/`indent`/`dedent`, `List` cho `table`):

```onion
"a long sentence ...".wrap(40)    // List of wrapped lines
"a\nb".indent("> ")                // "> a\n> b"
[["Name", "Dept"], ["Alice", "Eng"]].table()
```

<!-- en: 0033bf8ce0 -->
## Module Proc

Chạy tiến trình trong script (`onion.Proc`):

```onion
val r = Proc::capture("git", "status")  // r.status() / r.stdout() / r.stderr() / r.succeeded() / r.failed()
r.lines()                               // stdout as a List[String]
Proc::run("ls", "-la")                  // stdout as String (throws on failure)
Proc::exec("make", "build")             // exit code, output passes through
Proc::run(["git", "log"] + options)     // each of them also takes the command as a List
Proc::captureIn("/tmp", "ls")           // ...In variants set the working directory
Proc::runIn("/tmp", "ls")               // like run, but in the given working directory
Proc::execIn("/tmp", "make", "build")   // like exec, but in the given working directory
```

Mỗi lệnh chạy trực tiếp, không qua shell: một chuỗi có pipe, chuyển hướng hoặc `&&` được truyền nguyên văn cho hệ điều hành, không được diễn giải. Muốn dùng cú pháp shell, hãy chạy shell một cách tường minh: `Proc::capture("sh", "-c", "ls | wc -l")`.

`Proc::command` dựng một lệnh cần nhiều hơn các đối số của nó:

```onion
val sorted = Proc::command("sort", "-r")
  .input("b\na\n")              // its standard input; without it, the input is empty
  .env("LC_ALL", "C")           // on top of the inherited variables; null removes one
  .dir("/tmp")                  // working directory
  .timeoutSeconds(5)            // or timeoutMillis(n)
  .run()                        // or capture() or exec(), as above
```

- Mỗi bước trả về một lệnh mới, nên có thể giữ một lệnh lại và chạy lần nữa.
- Lệnh vượt quá giới hạn thời gian bị dừng, cùng với các tiến trình nó đã khởi động. Khi đó `run()` và `exec()` ném ngoại lệ. `capture()` trả về kết quả có `timedOut()` là đúng.

Còn hai cách chạy nữa không chờ đến khi kết thúc:

```onion
val status = Proc::command("make", "test").eachLine { line -> println("> " + line) }

try (val api = Proc::command("node", "api.js").start()) {
  println(Http::get("http://localhost:3000/health"))
}                                       // stopped here
```

- `eachLine` chạy khối trên từng dòng của đầu ra chuẩn ngay khi nó đến, và trả về mã thoát. Ngoại lệ từ khối sẽ dừng lệnh.
- `start()` trả về một `Proc.Running`: `isRunning()`, `pid()`, `await()` (mã thoát), `stop()` và `timedOut()`. `stop()` kết thúc cả các tiến trình mà lệnh đã khởi động, và sau năm giây buộc dừng những gì còn lại.
- `start { line -> ... }` còn chạy khối trên từng dòng của đầu ra chuẩn, ở một luồng khác: hãy chờ dòng "listening" của máy chủ ở đó.
- Luồng lỗi chuẩn đi ra console, và đầu ra chuẩn của `start()` cũng vậy.

<!-- en: a8fa4fa521 -->
## Module Args

Phân tích đối số dòng lệnh (`onion.Args`):

```onion
val parsed = Args::parse(args)
parsed.flag("verbose")                  // --verbose
parsed.option("out", "a.out")           // --out path (with default)
parsed.option("out")                    // --out path, or null if absent
parsed.intOption("level", 3)              // default only when absent; "--level x" throws
parsed.positional()                     // List of non-option arguments
```

Hãy gọi `flag`/`option` trước `positional()`: `--name value` có thể là một tùy chọn, hoặc một cờ và một đối số theo vị trí, và điều đó được quyết định khi bạn hỏi. `positional()` đọc sớm hơn sẽ thiếu giá trị đó.

<!-- en: 15efa2a1fc -->
## Module Cli

Thứ mà `def main(...)` ở cấp cao nhất và `tool` dùng để đọc đối số của chúng (`onion.Cli`; xem [Tool và khả năng](../guide/tools.md)). Để tự đọc đối số, hãy dùng `Args` ở trên. `Cli` dành cho script muốn có cùng quy tắc với mã được sinh ra:

```onion
import { onion.Cli; }

// spec entries: "name" (positional), "name=" (--name VALUE), "name?" (--name switch)
val args: String[] = Cli::parse(rawArgs, "path,top=,verbose?")

// "name*" takes every argument left, "name*=" is a flag that may be repeated
val more: String[] = Cli::parse(rawArgs, "files*,tag*=")
val files = Cli::listOf("<files>", "String", more[0])       // a List of its values
val levels = Cli::constants("tag", Level::class, Cli::listOf("tag", "String", more[1]))  // of an enum

Cli::parseInt("count", "5")             // typed conversion; exits with a usage
Cli::parseLong("size", "100")           // message (not an exception) on a bad value
Cli::parseDouble("ratio", "3.14")
Cli::parseBoolean("loud", "true")       // accepts true/false only, unlike Boolean::parseBoolean

Cli::rest(rawArgs, 2)                   // trailing positionals from index 2 on, for a String[] rest param
Cli::requireArgs(rawArgs, 1, "<name> [more...]")  // usage-and-exit if fewer than 1 argument given

Cli::kebab("makeSample")                // "make-sample": the flag spelling usage shows
```

Một mục cờ khớp với cả tên của nó lẫn cách viết kebab-case, nên `"makeSample?"` nhận `--make-sample` và `--makeSample`.

`Cli::tryParse(args, specString)` trả về một `Outcome[String[]]`. Nó không in gì và cũng không thoát chương trình.

<!-- en: 33da8b06c7 -->
## Phương thức của tập hợp

Danh sách, tập, map và mảng có các phương thức này mà không cần import:

```onion
xs.map { x -> x * 2 }.filter { x -> x > 0 }
people.sortedBy { p -> p.age() }        // a new List, youngest first
people.sortedBy { p -> [-p.age(), p.name()] }   // oldest first, then by name
```

Khóa là một List hoặc `Pair` được so sánh từng phần. Khóa null đứng đầu.

Mảng cho lại một `List`, kể cả `Int[]` hoặc `Byte[]`: `bytes.map { b -> b & 0xff }` là một `List[Int]`.

<!-- en: c6b033e6dc -->
### Tạo tập hợp

| Để tạo | Hãy viết |
|---|---|
| một danh sách | `[1, 2, 3]`, hoặc `[]` với kiểu đã khai báo |
| một map | `["a": 1]`, hoặc `[:]` với kiểu đã khai báo |
| một tập | `[1, 2].toSet`, hoặc `new HashSet[Int]()` |
| các số nguyên liên tiếp | `0..<5` (`(0..<5).toList` để có danh sách) |
| các số nguyên có bước nhảy | `(0..<10).step(2)`, tức `[0, 2, 4, 6, 8]` |
| một mục của map | `new AbstractMap.SimpleEntry[String, String]("name", "Alice")` |
| danh sách từ một mảng | `args.toList` |
| danh sách không thay đổi được | `Collections::unmodifiableList(xs)` |

Không có lớp `Colls::` để gọi. `Colls::map(xs, f)` là E0003: hãy viết `xs.map(f)`.

<!-- en: e802a289f3 -->
### Tiện ích cho danh sách, tập và map

Mỗi phương thức nối được vào một pipeline:

```onion
xs.concat(ys)                     // elements of xs followed by elements of ys
xs + ys                           // same as concat (also xs.plus(ys), xs += ys); a new List
xs.associateBy { x -> key(x) }    // Map key -> element; a later element wins a shared key
xs.associateWith { x -> f(x) }    // Map element -> f(element), in order
xs.toMap { x -> new Pair(k, v) }  // Map of the pairs, in order; the later one wins
xs.indexOfFirst { x -> x > 6 }    // index of the first match, or -1
xs.maxOrNull()  // like max()/min(), but null for an empty list
xs.minOrNull()
foreach (i, x) in xs.withIndex() { ... }   // withIndex(): ordered Map index -> element
xs.mapNotNull { x -> f(x) }       // map, without the nulls f gives
xs.filterIsInstance(Circle::class) // the elements that are a Circle, as a List[Circle]
xs.reversed()                     // from the last to the first; also (1..3).reversed()
xs.mapIndexed { i, x -> x + i }   // map with each element's index
xs.forEachIndexed { i, x -> ... } // forEach with each element's index
[[1, 2], [3, 4]].flatten()        // [1, 2, 3, 4] - one level of nesting removed
xs.flatMap { x -> [x, x] }        // maps each element to a list, a set or a range (`1..x`), then flattens one level
                                   // (bind is an alias, used by do[List] { x <- xs; ... })
xs.partition { x -> x > 1 }       // [matching, nonMatching] - two Lists
xs.zip(ys)                        // a List[Pair[A, B]]: `foreach (x, y) in xs.zip(ys)`
xs.zip(ys) { x, y -> x * y }      // the function of each pair
xs.toSet()                        // Set built from xs's elements
xs.distinct()                     // duplicates removed, first-seen order preserved
xs.slice(0, 2)                    // sublist [0, 2), clamped into range
xs.sorted()                       // new List, ascending (elements must be Comparable)
xs.sortedDescending()             // new List, descending
xs.sortedByDescending { x -> x }  // like sortedBy, but descending
xs.head()                         // first element, or null if empty (alias for first)
xs.first()                        // first element, or null if empty
xs.last()                         // last element, or null if empty
xs.tail()                         // all but the first element (throws on an empty list)
xs.take(2) / xs.drop(1)           // first n elements / all but the first n; n is clamped
xs.takeLast(2) / xs.dropLast(1)   // last n elements / all but the last n; n is clamped
xs.takeWhile { x -> x < 3 }       // longest leading run matching the predicate
xs.dropWhile { x -> x < 3 }       // xs with that leading run removed
xs.zip(ys)                        // Pair(x0, y0), Pair(x1, y1), ... - as many as the shorter list has
xs.zip(ys).toMap()                // Map x0 -> y0, ...: from a list of Pair or of Map.Entry; the later one wins
xs.groupBy { x -> x % 2 }         // Map from key to the List of elements with that key
xs.join(", ", "[", "]")           // "[1, 2, 3]" - with a prefix and a suffix
xs.mkString(", ")                 // "1, 2, 3" - joins elements into a String (join is an alias)
xs.isNotEmpty()                   // true - the negation of isEmpty
m.filterMap { k, v -> k == "name" }   // Map with only the matching entries
xs.any { x -> x > 1 }             // true if some element matches
xs.all { x -> x > 0 }             // true if every element matches
xs.none { x -> x > 5 }            // true if no element matches
xs.find { x -> x > 1 }            // first matching element, or null
xs.reduce { a, b -> a + b }       // combined from the left; null for an empty list
xs.forEach { x -> println(x) }    // runs an action per element, returns nothing
xs.count { x -> x > 1 }           // how many elements match
xs.scan(0) { acc, x -> acc + x }  // [0, x0, x0 + x1, ...] - fold that keeps every step
xs.reverse()                      // new List, elements in reverse order
xs.contains(2)                    // true if some element equals 2
xs.isEmpty()                      // true if xs has no elements
xs.size()                         // element count
m.get("key")                      // value for "key", or null if absent
m.containsKey("key")              // true if the map has a "key" entry
args.toList                       // a Java array (e.g. main's String[]) as a List
xs.toIntArray                     // a List[Int] as an Int[]; also toLongArray, toDoubleArray, toByteArray
```

`contains`, `isEmpty`, `size`, `get`, `containsKey` và `forEach` là phương thức Java của chính tập hợp. Khi danh sách đến từ Java và có thể là `null`, hãy viết `xs?.forEach(action)`.

<!-- en: d7d4f5d98b -->
### Chia nhóm, cửa sổ trượt và tổng hợp theo hàm chọn

Chúng cũng nối được vào một pipeline:

```onion
xs.chunked(3)                     // [[1,2,3],[4,5,6],[7]] - batches of at most 3, last may be smaller
xs.windowed(3)                    // [[1,2,3],[2,3,4],[3,4,5]] - sliding windows, one step at a time
ps.sumBy((p) -> p.age())          // Int - sum of the selector, typed by it as sum is (Long, Double, ...)
ps.averageBy((p) -> p.age())      // Double - average of the selector, 0.0 if empty
ps.maxBy((p) -> p.age())          // the element with the greatest key, null if empty
ps.minBy((p) -> p.born())         // the element with the smallest key: a number, a date, an amount, a string

xs.chunked(2).map { b -> (b as List).size() }   // chains like any other pipeline stage
```

<!-- en: 1895f1992e -->
## Http

Tiện ích client HTTP (dùng HttpClient của Java 11+).

<!-- en: badaf40bdc -->
### Yêu cầu GET

```
Http::get(url): String
Http::get(url, headers): String    // headers: ["Name1", "Value1", ...]
```

<!-- en: 65b7cc1e2b -->
### Yêu cầu POST

```
Http::post(url, body): String
Http::postJson(url, jsonBody): String    // Sets Content-Type: application/json
Http::post(url, body, headers): String   // headers: as for get
```

<!-- en: 3cc72fd353 -->
### Đối tượng Response

```
Http::getResponse(url): Response                  // status/body/headers, instead of just the body
Http::getResponse(url, headers): Response         // headers: as for get
Http::postResponse(url, body): Response
Http::postResponse(url, body, headers): Response
```

`Response` có các phương thức truy cập `status(): Int`, `body(): String` và `headers(): List` (`r.status` không có ngoặc gọi cùng phương thức đó), cùng với `isOk(): Boolean` (2xx), `isError(): Boolean` (4xx/5xx) và `header(name): String?` (giá trị đầu tiên của header đó, không phân biệt hoa thường). Dùng chúng khi mã trạng thái hoặc header quan trọng, chứ không chỉ phần thân.

<!-- en: 77893e94cb -->
### Dựng yêu cầu

Với phương thức HTTP bất kỳ, header riêng, phần thân và thời gian chờ, hãy dựng yêu cầu rồi `send()` nó. `send()` trả về `Result[Http.Response, Http.HttpFailure]` (xem module Result ở trên), tách riêng hai kết cục:

- **`Ok(response)`**: máy chủ đã trả lời, *dù trạng thái là gì*. 404 hay 500 cũng là `Ok`; hãy xem `status`, `isOk()` hoặc `isError()` trên `Response`.
- **`Err(failure)`**: không có phản hồi nào đến. `Http.HttpFailure` nói lý do.

```
val r = Http::request("POST", "https://api.example.com/v1/messages")
  .header("content-type", "application/json")
  .header("x-api-key", key)
  .body(json)
  .timeoutSeconds(120)
  .send()                                  // Result[Http.Response, Http.HttpFailure]

if r.isOk() {
  val res = r.get()
  if res.isError() {
    IO::println("the API said no: #{res.status} #{res.body}")
  } else {
    IO::println(res.body)
  }
} else {
  val f = r.getError()
  f.kind() match {
    case "timeout" => IO::println("gave up after 120 s")
    case "connect" => IO::println("could not reach #{f.url()}: #{f.message()}")
    case _ => IO::println("connection broke: #{f.message()}")
  }
}
```

Hai kết cục cũng so khớp theo trường hợp được. Các tên được gắn lấy kiểu từ đối số kiểu của `Result`, nên `ok.value()` là `Http.Response` và `no.error()` là `Http.HttpFailure`, và `match` không cần `case _`:

```
Http::request("GET", url).send() match {
  case ok: Result.Ok => IO::println("HTTP #{ok.value().status}")
  case no: Result.Err => IO::println("no response (#{no.error().kind()})")
}
```

Các hàm kết hợp quen thuộc của `Result` đều dùng được. `fold` gộp cả hai kết cục, `map` tác động lên phản hồi, còn `do[Result]` nối các yêu cầu và dừng ở yêu cầu đầu tiên không có phản hồi:

```
val line = r.fold((f) -> "no response: #{f.kind()}", (res) -> "HTTP #{res.status}")
val body = r.map { res -> res.body }.getOrElse("")
val both = do[Result] {
  a <- Http::request("GET", urlA).send()
  b <- Http::request("GET", urlB).send()
  yield a.status + b.status
}
```

Với script mà "không có phản hồi" chỉ cần dừng chương trình, hãy dùng `sendOrThrow()`. Nó trả về `Response` và ném lại ngoại lệ gốc: `java.net.http.HttpTimeoutException`, hoặc một `java.io.IOException` khác. Còn `send().getOrThrow()` sẽ bọc nội dung lỗi trong một `RuntimeException`.

```
Http::request(method, url): Http.Request   // method sent as written: "GET", "PUT", "PATCH", ...
  .header(name, value)                     // adds a header (a repeated name is sent twice)
  .headers(pairs)                          // adds ["Name1", "Value1", ...]
  .body(text)                              // UTF-8 body; without one, no body is sent
  .bodyBytes(bytes)                        // a body that is not text
  .timeoutSeconds(n) / .timeoutMillis(n)   // per-request timeout (default: none)
  .send(): Result[Http.Response, Http.HttpFailure]
  .sendOrThrow(): Http.Response            // throws on no response
  .download(path): Long                    // writes the body to a file; its size

Http.HttpFailure                           // a value, never thrown
  .kind(): String                          // "timeout" | "connect" | "io"
  .isTimeout() / .isConnect(): Boolean
  .method() / .url() / .message(): String
  .cause(): Throwable                      // the underlying exception
```

- `kind` là một trong:
  - `"timeout"`: đã hết thời gian chờ của yêu cầu.
  - `"connect"`: không kết nối được. Gồm bị từ chối, host không rõ, không tới được, hết 30 giây chờ kết nối, và bắt tay TLS thất bại.
  - `"io"`: kết nối đứt trong khi gửi hoặc nhận.
- Việc kết nối bị giới hạn ở 30 giây, dù yêu cầu có thời gian chờ riêng hay không.
- `Request` là bất biến: mỗi bước trả về một yêu cầu mới, nên yêu cầu gốc có header xác thực có thể dùng chung và mở rộng.
- Lỗi lập trình không phải là kết cục, nên chúng vẫn ném `IllegalArgumentException` ở bước chứa lỗi, không phải ở `send()`. Gồm có:
  - URL hoặc phương thức HTTP sai dạng
  - tên hoặc giá trị header là null
  - header mà client của JDK tự quản lý (`Host`, `Content-Length`, ...)
  - thời gian chờ không dương
- URL từ bên ngoài chương trình, chẳng hạn do người dùng nhập, không phải lỗi lập trình. Hãy kiểm tra trước: `if !Http::isUrl(text) { ... }`. Hàm này chỉ nhìn văn bản, nên host vẫn có thể nằm trong mạng nội bộ của bạn.
- Hiệu ứng: dựng yêu cầu là thuần. `send()`/`sendOrThrow()` là `net`, còn `download` là `net` và `write`. `--plan` lần ngược các bước dựng đến một URL viết sẵn và hiện host của nó (`net api.example.com`).

<!-- en: 8762da3d53 -->
### Phần thân nhị phân và tải xuống

```
Http::getBytes(url): byte[]
Http::download(url, path): Long          // streams to disk; returns the size in bytes
response.bytes(): byte[]                 // on any Http.Response
```

- `getBytes` và `download` ném `IOException` khi trạng thái khác 2xx. Trang lỗi không bao giờ bị lưu thành tệp.
- `download` không bao giờ giữ cả phần thân trong bộ nhớ. Tệp chỉ xuất hiện khi đã nhận đủ, nên mất kết nối thì tệp cũ vẫn nguyên.
- Khi tải xuống cần header, hãy dựng yêu cầu: `Http::request("GET", url).header("Authorization", "Bearer t").download("report.pdf")`.
- `response.body()` giải mã theo bảng mã mà máy chủ nêu, và UTF-8 khi máy chủ không nêu gì.

<!-- en: 304bc77c80 -->
### Các phương thức HTTP khác

```
Http::put(url, body): String
Http::delete(url): String
```

<!-- en: 4e94fc105a -->
### Client WebSocket

`Http::webSocket(url)` mở một kết nối mà cả hai bên gửi lúc nào cũng được:

```onion
import { onion.Http }

try (val socket = Http::webSocket("wss://example.com/feed", ["Authorization", "Bearer t"])) {
  socket.send("subscribe")
  socket.eachText { text -> println(text) }
}
```

| Phương thức | Việc nó làm |
|---|---|
| `send(text)`, `send(bytes)` | gửi một thông điệp |
| `receive()` | chờ thông điệp tiếp theo, dạng văn bản; null khi kết nối đã đóng |
| `receive(millis)` | bỏ cuộc sau thời gian đó, với null; `isOpen()` phân biệt hai trường hợp |
| `receiveBytes()` | thông điệp tiếp theo dạng byte |
| `eachText { text -> }` | chạy cho từng thông điệp đến khi kết nối đóng |
| `close()`, `isOpen()`, `closeStatus()` | kết thúc nó; nó có đang mở không; mã trạng thái mà bên kia dùng khi đóng |

- Header là tùy chọn: tên và giá trị xen kẽ nhau.
- Không kết nối được là một `IOException`, kèm trạng thái khi máy chủ từ chối (`the server answered 404`).
- Kết nối bị đứt khiến `receive()` ném `IOException`. Kết thúc bình thường cho null.
- Các thông điệp chờ theo thứ tự đến khi bạn lấy chúng. Sau 1000 thông điệp đang chờ, bên gửi cũng phải chờ.

<!-- en: c27a663dfd -->
### Tiện ích URL

```
Http::isUrl(str): Boolean                // an absolute http or https URL
Http::encodeUrl(str): String
Http::decodeUrl(str): String            // same as Codec::urlDecode
Http::buildQuery(params): String        // params: alternating keys and values
Http::buildUrl(baseUrl, params): String // appends "?"/"&" + buildQuery(params)
```

<!-- en: 696d5ce6dd -->
### Ví dụ

```
val response: String = Http::get("https://api.example.com/data");
val data: Object = Json::parse(response);

val postResponse: String = Http::postJson(
  "https://api.example.com/users",
  "{\"name\": \"Bob\"}"
);
```

<!-- en: 3cc1c0c1a1 -->
## HttpResource

Đối tượng đứng sau literal `http"…"` (dạng động: `http(url)`), do `onion.Resources::http` trả về. Nó gộp một URL với các phương thức yêu cầu cho riêng endpoint đó, nên việc tải về rồi phân tích chỉ là một biểu thức:

```onion
val h = http"https://api.example.com/users"
h.url()                                // the underlying URL string

h.get()                                // GET, response body as String
h.get(["Authorization", "Bearer t"])   // GET with headers (alternating names/values)
h.getJson()                            // GET, body parsed as JSON (see Json::parse)
h.bytes()                              // GET, response body as byte[]; throws unless 2xx
h.download("users.zip")                // GET to a file, streamed; throws unless 2xx

h.post("body text")                    // POST, response body as String
h.postJson("{\"name\": \"Bob\"}")      // POST with Content-Type: application/json
h.put("body text")                     // PUT, response body as String
h.delete()                             // DELETE, response body as String
```

`read(shape)` gửi GET đến endpoint và phân tích phần thân qua `Shape[T]` bạn truyền vào. Bước phân tích đến từ shape, và lỗi (truyền tải hoặc phân tích) mang URL này vào `Defect` nhận được (nên nó nói rõ *endpoint nào*):

```onion
val o: Outcome[Config] = http"https://api.example.com/config".read(shape)   // Outcome[T], not an exception
```

`eachLine(shape)` gửi GET đến endpoint và đọc mỗi dòng của phần thân một giá trị. Nó giữ cả các dòng phân tích được lẫn `Defect` của những dòng không được, mỗi cái kèm dòng của nó trong phản hồi. Lỗi truyền tải là một khiếm khuyết duy nhất, không phải ngoại lệ:

```onion
val results: List[Outcome[Row]] = http"https://api.example.com/feed".eachLine(shape)
```

`request(method)` chuyển sang bộ dựng đầy đủ của `Http::request`, đã có sẵn URL của tài nguyên này, cho mọi thứ mà các phương thức cố định ở trên không làm được: header, thời gian chờ, phần thân với phương thức HTTP bất kỳ, hoặc trạng thái của phản hồi:

```onion
val res = http"https://api.example.com/x".request("GET")
  .header("Authorization", "Bearer t")
  .timeoutSeconds(5)
  .send()                                // Result[Http.Response, Http.HttpFailure]
```

---

<!-- en: 6d1a0c8fca -->
## DateTime

Tiện ích ngày giờ dùng mili giây epoch.

<!-- en: 0a1db92965 -->
### Thời gian hiện tại

```
DateTime::now(): Long              // Current epoch milliseconds
DateTime::nowString(): String      // ISO format (local timezone)
DateTime::nowString(pattern): String
```

<!-- en: b7a8ecfb8a -->
### Phân tích

```
DateTime::parse(isoString): Long
DateTime::parse(dateTime, pattern): Long
```

`parse(isoString)` nhận `2026-11-11`, `2026-11-11T10:00[:00]` (múi giờ địa phương), và giá trị có `Z` hoặc độ lệch (`2026-11-11T10:00:00+09:00`), tức một thời điểm chính xác.

<!-- en: 86885d20b2 -->
### Định dạng

```
DateTime::format(epochMillis): String
DateTime::format(epochMillis, pattern): String
```

<!-- en: 2e46e64276 -->
### Các thành phần

```
DateTime::year(epochMillis): Int
DateTime::month(epochMillis): Int       // 1-12
DateTime::day(epochMillis): Int         // 1-31
DateTime::hour(epochMillis): Int        // 0-23
DateTime::minute(epochMillis): Int      // 0-59
DateTime::second(epochMillis): Int      // 0-59
DateTime::dayOfWeek(epochMillis): Int   // 1=Monday, 7=Sunday
DateTime::dayOfYear(epochMillis): Int   // 1-366
```

<!-- en: 7bb9322309 -->
### Tính toán

```
DateTime::addDays(epochMillis, days): Long
DateTime::addHours(epochMillis, hours): Long
DateTime::addMinutes(epochMillis, minutes): Long
DateTime::addSeconds(epochMillis, seconds): Long
DateTime::addMonths(epochMillis, months): Long
DateTime::addYears(epochMillis, years): Long
```

`addDays`, `addMonths` và `addYears` dời ngày trên lịch và giữ giờ địa phương, kể cả khi đổi giờ mùa hè. `addHours`, `addMinutes` và `addSeconds` cộng thời gian trôi qua.

<!-- en: 453bd32ab3 -->
### So sánh

```
DateTime::diff(time1, time2): Long        // Difference in milliseconds
DateTime::diffDays(time1, time2): Int
DateTime::diffHours(time1, time2): Long   // whole hours / minutes / seconds
DateTime::diffMinutes(time1, time2): Long
DateTime::diffSeconds(time1, time2): Long
DateTime::isBefore(time1, time2): Boolean
DateTime::isAfter(time1, time2): Boolean
DateTime::dayName(epochMillis): String    // "Friday"  (English, locale-independent)
DateTime::monthName(epochMillis): String  // "March"
```

<!-- en: 8e0293152e -->
### Tạo mới

```
DateTime::of(year, month, day): Long
DateTime::of(year, month, day, hour, minute, second): Long
DateTime::today(): Long                 // = startOfDay(now())
DateTime::startOfDay(epochMillis): Long
DateTime::endOfDay(epochMillis): Long
```

<!-- en: d7fed8272b -->
### Ví dụ

```
val now: Long = DateTime::now();
IO::println("Today: " + DateTime::format(now, "yyyy-MM-dd"));

val tomorrow: Long = DateTime::addDays(now, 1);
IO::println("Tomorrow: " + DateTime::format(tomorrow));

val birthday: Long = DateTime::of(1990, 5, 15);
val age: Int = DateTime::diffDays(now, birthday) / 365;
```

---

<!-- en: 37ba999a73 -->
## Net

Socket TCP. `Http` gửi yêu cầu; module này nói được mọi giao thức, và nhận kết nối.

<!-- en: 76959cd1ea -->
### Net::connect

```onion
val conn = Net::connect("example.com", 80)
conn.writeLine("GET / HTTP/1.0")
conn.writeLine("Host: example.com")
conn.writeLine("")
IO::println(conn.readAll())
conn.close()
```

`Net::connect(host, port, timeoutMillis)` bỏ cuộc thay vì chờ theo mặc định của hệ điều hành, vốn có thể mất một phút hoặc hơn khi gói tin bị rơi.

Kết nối đọc bằng `readLine()` (null khi hết luồng), `readAll()` (UTF-8, đến khi bên kia đóng) và `readBytes()`; ghi bằng `write(text)`, `writeLine(text)` (thêm CRLF, đúng như các giao thức theo dòng mong đợi) và `writeBytes(bytes)`. Mỗi lần ghi đều được gửi đi ngay, nên không có gì nằm lại trong bộ đệm. `timeout(millis)` giới hạn một lần đọc bị chặn, `closeWrite()` chỉ đóng chiều ghi để báo hết dữ liệu trong khi vẫn đọc, `close()` gọi nhiều lần cũng được, và `conn.isClosed()` cho biết nó đã đóng chưa.

<!-- en: 9b6c3e30e0 -->
### Net::listen

```onion
val listener = Net::listen("localhost", 0, 4)   // 0 asks the OS for a free port
IO::println("listening on " + listener.port())

val peer = listener.accept()
peer.writeLine("hello " + peer.remoteAddress())
peer.close()
listener.close()
```

Cổng 0 xin hệ điều hành một cổng trống, và `port()` báo cổng đã được chọn; nhờ vậy kiểm thử được máy chủ mà không phải chọn đại một số. Gắn vào `"localhost"` giữ nó khỏi mạng; truyền `null` làm host thì gắn vào mọi địa chỉ cục bộ. Đóng listener là cách giải phóng một luồng đang chờ trong `accept()`, và `listener.isClosed()` cho biết điều đó đã xảy ra chưa.

`Net::listen(port)` là cách viết tắt cho trường hợp cuối đó: gắn vào mọi địa chỉ cục bộ với hàng chờ mặc định là 50, tương đương `Net::listen(null, port, 50)`.

Lỗi mang theo địa chỉ đã thất bại, nên `catch` trong Onion nêu được host thay vì chỉ nói "connection refused".

---

<!-- en: 1568392534 -->
## Server

Máy chủ HTTP/1.1 và WebSocket viết bằng Onion, không cần thư viện nào.

<!-- en: 1151ded1ef -->
### Server::start

```onion
val server = Server::start("localhost", 8080)
server.get("/hello/:name") { req -> Server::text("hi " + req.param("name")) }
server.await()
```

`Server::start(port)` gắn vào mọi địa chỉ cục bộ; `Server::start(host, port)` gắn vào một địa chỉ. Cổng 0 xin hệ điều hành một cổng trống, rồi `port()` báo cổng đó. `await()` chặn đến khi tiến trình kết thúc. `stop()` dừng máy chủ; xem [Dừng](#stopping).

<!-- en: 728911f4e7 -->
### Định tuyến

Một tuyến là một phương thức HTTP và một đường dẫn. Đoạn viết `:name` khớp với một đoạn bất kỳ, và `req.param("name")` trả về đoạn đó, đã giải mã:

```onion
server
  .get("/todos/:id") { req -> Server::text("todo " + req.param("id")) }
  .post("/todos") { req -> Server::text(req.body()).withStatus(201) }
  .delete("/todos/:id") { req -> Server::status(204, "") }
```

| Phương thức | Định tuyến cho |
|---|---|
| `get`, `post`, `put`, `delete`, `patch` | phương thức HTTP đó; `get` cũng trả lời HEAD |
| `route(method, path, handler)` | phương thức khác bất kỳ, chẳng hạn `"OPTIONS"` |
| `handle(path, handler)` | mọi phương thức |
| `files(prefix, directory)` | các tệp dưới một thư mục (xem bên dưới) |
| `spa(directory)` | ứng dụng một trang: các tệp của nó, và `index.html` cho những địa chỉ nó tự định tuyến |
| `handleAll(handler)` | những gì không khớp với tuyến nào khác |

- **Tuyến cụ thể hơn thắng.** `/todos/new` được chọn trước `/todos/:id`, dù thêm theo thứ tự nào.
- **Khi không có `handleAll`**, đường dẫn đã biết với phương thức khác là 405 kèm header `Allow`, và đường dẫn không biết là 404.
- **Handler ném ngoại lệ** là 500. Máy chủ vẫn chạy tiếp.

`handleAll` cũng là nơi định tuyến bằng `match`, khi đường dẫn cần một mẫu:

```onion
server.handleAll((req) -> req.path() match {
  case re"/users/(\d+)" (id) => Server::json("{\"id\":" + id + "}")
  case "/health" => Server::text("ok")
  case _ => Server::notFound()
})
```

<!-- en: 30ab5ba745 -->
### Tệp tĩnh

```onion
server.files("/assets", "public")      // GET /assets/app.css is public/app.css
```

- Kiểu nội dung lấy theo phần mở rộng.
- Thư mục trả lời bằng `index.html` của nó.
- Tệp được gửi từ đĩa, nên tệp lớn không làm đầy bộ nhớ.
- Không có gì ngoài thư mục được phục vụ: không qua `..`, cũng không qua liên kết tượng trưng.
- Tên bắt đầu bằng dấu chấm, chẳng hạn `.env`, là 404. `.well-known` là ngoại lệ.

`files`, `spa` và `Server::file` không gửi nhiều hơn mức client cần:

| Client | Nhận |
|---|---|
| đã có tệp (`If-None-Match`, `If-Modified-Since`) | 304 không kèm nội dung |
| xin một phần (`Range`), như trình phát video hoặc `curl -C -` | 206 với phần đó, hoặc 416 nếu không có |
| xin nhiều phần cùng lúc | cả tệp |

- Tệp mang `ETag` và `Last-Modified`, tạo từ thời gian và kích thước của nó.
- Nó được gửi với `Cache-Control: no-cache`: trình duyệt giữ lại, nhưng lần nào cũng hỏi nó có đổi không.
- Tệp có ngày trước năm 1981 không nhận những thứ này. Các bản build tái lập được gán cho mọi tệp một ngày như vậy, nên ngày đó không nói gì về phiên bản.

Với tệp có tên đổi theo nội dung, như trong bản build của Vite, hãy bớt luôn cả câu hỏi đó:

```onion
server.use { req, next ->
  val answer = next.handle(req)
  if req.path().startsWith("/assets/") && answer.status() == 200 {
    answer.withHeader("Cache-Control", "public, max-age=31536000, immutable")
  } else { answer }
}
```

<!-- en: 12063746ae -->
### Nén

Văn bản, JSON, script, SVG và WebAssembly được gửi dạng gzip cho client chấp nhận nó. Điều này áp dụng cho cả tệp, handler và `WebApi`. Câu trả lời dưới 1 KiB được gửi nguyên.

- `server.compress(false)` tắt nó.
- `withHeader("Cache-Control", "no-transform")` giữ nguyên một câu trả lời. Hãy làm vậy khi một câu trả lời chứa cả bí mật lẫn văn bản do người lạ chọn được: độ dài sau khi nén tiết lộ phần nào về bí mật.
- Handler tự đặt `ETag` hoặc `Last-Modified` trên một 200 cũng được dùng 304.

<!-- en: 08b380d1cc -->
### Yêu cầu

| Phương thức | Trả về |
|---|---|
| `method()`, `path()` | đường dẫn không kèm chuỗi truy vấn |
| `param(name)` | phần mà `:name` khớp; là lỗi nếu tuyến không có tên đó |
| `longParam(name)` | giống vậy dưới dạng `Long`; thứ gì không phải số nguyên là 404 |
| `params(shape)` | các tham số truy vấn dưới dạng record, theo `json` shape của nó; thứ không khớp là 422 |
| `params()`, `query()` | các tham số truy vấn dưới dạng `Map`; chuỗi truy vấn thô, `""` khi không có |
| `body()`, `bytes()` | phần thân dưới dạng văn bản UTF-8, hoặc nguyên như được gửi |
| `header(name)`, `headers()` | một header hoặc null; tất cả dưới dạng `Map` |
| `cookie(name)`, `cookies()` | một cookie hoặc null; tất cả dưới dạng `Map` |

Phần thân được đọc hết trước khi handler chạy. Phần thân quá 10 MiB là 413 và không đến handler nào. `server.maxBodySize(bytes)` đổi giới hạn, còn `server.maxBodySize("/videos", bytes)` đổi giới hạn của một đường dẫn.

<!-- en: 9b7ca06022 -->
### Biểu mẫu và tải lên

```onion
server.maxBodySize("/photos", 100L * 1024L * 1024L)
server.post("/photos") { req ->
  val form = req.form()
  val photo = form.file("photo")
  if photo == null { throw Server::failure(422, "no photo") }
  photo.saveTo("photos/" + newId() + ".jpg")
  Server::text("saved " + (form.value("title") ?: "it")).withStatus(201)
}
```

| Phương thức | Trả về |
|---|---|
| `form.value(name)`, `form.values(name)`, `form.names()` | văn bản đầu tiên của một trường hoặc null; tất cả; tên các trường |
| `form.file(name)`, `form.files(name)` | tệp đầu tiên của một trường hoặc null; tất cả |
| `upload.saveTo(path)` | không gì cả; ghi một tệp mới |
| `upload.open()`, `upload.bytes()`, `upload.size()` | nội dung dạng luồng hoặc trong bộ nhớ; độ dài của nó |
| `upload.fileName()`, `upload.contentType()` | điều client nói. Đừng tin cái nào cả |

- `req.form()` đọc `multipart/form-data` và `application/x-www-form-urlencoded`. Thứ khác là 415.
- **Phần thân dài không làm đầy bộ nhớ.** Trên 1 MiB, nó chờ trong một tệp tạm, và tệp này bị xóa khi yêu cầu đã được trả lời. Tệp của mọi yêu cầu chiếm nhiều nhất một nửa dung lượng đĩa trống.
- `req.open()` đọc phần thân bất kỳ dưới dạng luồng, và `req.size()` là độ dài của nó.
- Hãy lưu tệp tải lên dưới tên do bạn chọn. Tên client gửi có thể là bất cứ gì.

<!-- en: 311acb82b8 -->
### Câu trả lời dài

`Server::stream` ghi phần thân từng chút một, nên nó không bao giờ phải nằm vừa trong bộ nhớ:

```onion
server.get("/numbers.csv") { req ->
  Server::stream("text/csv") { out ->
    foreach i in 1..1000000 { out.write((i + "\n").getBytes("UTF-8")) }
  }
}
```

- Nó được ghi sau khi handler đã trả về, nên client chậm không chiếm lượt của handler nào.
- Nếu nó ném ngoại lệ, kết nối bị cắt. Nhờ đó client biết phần thân không trọn vẹn.
- `out.flush()` gửi những gì đã có đến lúc đó.

<!-- en: e9a6bab46e -->
### Dừng

`stop()` không nhận thêm kết nối, chờ các yêu cầu đang xử lý, rồi đóng phần còn lại. Feed và WebSocket được đóng trước.

- Nó chờ nhiều nhất 5 giây. `server.graceSeconds(n)` đổi điều đó. Việc gì chưa xong lúc ấy bị cắt.
- Máy chủ đang ở `await()` cũng dừng như vậy khi tiến trình nhận SIGTERM hoặc Ctrl-C.
- `server.onStop { db.close() }` chạy sau khi việc đó xong. Nhiều hành động chạy theo thứ tự được thêm, và hành động ném ngoại lệ được ghi vào nhật ký mà không cản các hành động khác.
- Hãy giữ thời gian này thấp hơn mức hệ thống cho phép trước khi giết tiến trình: 10 giây với Docker, 30 giây với Kubernetes.

<!-- en: 4ce277ea2e -->
### HTTPS

```onion
val server = Server::startHttps(443, Server::certificate("fullchain.pem", "privkey.pem"))
server.redirectHttp(80)          // sends plain HTTP to HTTPS
server.strictTransport(300L)     // tells browsers to use HTTPS only
```

- Các tệp ở dạng PEM, như certbot, acme.sh và mkcert ghi ra. Khóa có mật khẩu bị từ chối.
- **Chứng chỉ được gia hạn không cần khởi động lại.** Các tệp được xem mỗi phút. Khi chưa đọc được tệp mới, chứng chỉ cũ vẫn ở lại, và nhật ký nói lý do.
- Nó dùng TLS 1.3, và TLS 1.2 với các bộ mã có forward secrecy.
- **Trình duyệt tự dùng HTTP/2**, và handler của bạn không phải đổi gì. Một kết nối mang tới 100 yêu cầu cùng lúc. `server.http2(false)` tắt nó. WebSocket và HTTP thường vẫn dùng HTTP/1.1.
- `redirectHttp` trả về listener ở cổng kia, và nó dừng cùng máy chủ.
- `strictTransport(seconds)` không rút lại được cho đến khi hết thời gian. Hãy bắt đầu bằng thời gian ngắn.
- `req.isSecure()` cho biết client có dùng HTTPS không, và khi có, `Sessions` đánh dấu cookie của nó là `Secure`.
- `metrics()` có `tls_certificate_expires_timestamp_seconds`, để bạn được báo trước khi chứng chỉ hết hạn.
- Nhiều tên: `Server::certificate(...) + Server::certificate(...)`. Mỗi client nhận chứng chỉ của tên nó hỏi, và cái đầu tiên nếu không có.

<!-- en: b4bbf416fb -->
### Chứng chỉ từ Let's Encrypt

```onion
val server = Server::startHttps(443, Server::letsEncrypt("you@example.com", ["example.com"], "certificates"))
server.redirectHttp(80)          // needed: Let's Encrypt looks here for the proof
```

Máy chủ tự lấy chứng chỉ, và gia hạn khi còn một phần ba thời hạn.

- Các tên phải trỏ sẵn đến máy này, và cổng 80 phải mở ra internet.
- Cho đến khi có chứng chỉ đầu tiên, thường là vài giây, các kết nối HTTPS bị từ chối.
- **Hãy giữ thư mục**, ở đây là `certificates`, từ lần triển khai này sang lần khác. Nó chứa khóa của tài khoản và chứng chỉ, và Let's Encrypt giới hạn số chứng chỉ cấp cho cùng các tên trong một tuần.
- Khi thất bại, nhật ký nói lý do. Nó thử lại sau 15 phút, rồi thưa dần.
- Tên có dấu sao (`*.example.com`) bị từ chối: cổng 80 không chứng minh được nó.
- Gọi hàm này nghĩa là chấp nhận điều khoản của Let's Encrypt.
- `Server::acme(directoryUrl, email, names, directory)` dùng một nơi cấp chứng chỉ khác. Hãy thử trước với nơi thử nghiệm của Let's Encrypt, `https://acme-staging-v02.api.letsencrypt.org/directory`.
- Khi có nhiều máy chủ sau một tên, hãy lấy chứng chỉ ở nơi khác và dùng `Server::certificate`.

<!-- en: 025b4bf048 -->
### Nhật ký truy cập

`server.accessLog()` ghi một dòng qua [`Log`](#log-module) cho mỗi yêu cầu, sau khi đã trả lời:

```text
2026-12-22T09:25:23.120+09:00 INFO  request id=5f0c2a91b3d4e687 method=GET path=/todos/7 status=200 ms=3 bytes=41 client=127.0.0.1
```

- `ONION_LOG_FORMAT=json` biến mỗi dòng thành một đối tượng JSON, cho bộ thu nhật ký.
- Trạng thái từ 500 trở lên là cảnh báo, nên `ONION_LOG=warn` chỉ hiện những dòng đó.
- Ngoại lệ từ handler là một dòng lỗi kèm stack trace và cùng `id`.
- `req.id()` cho `id` để bạn đặt vào các dòng của mình: `Log::info("paid", ["id": req.id()])`. Sau `server.behindProxy(true)`, nó là `X-Request-Id` của proxy, nếu có.
- `cut=true` nghĩa là client đã rời đi trước khi câu trả lời gửi xong. Dòng `refused` là một kết nối không gửi yêu cầu hợp lệ nào.
- Truy vấn, header và cookie bị bỏ ra ngoài, vì chúng có thể chứa bí mật.

<!-- en: ef024d7ddd -->
### Số đo

`server.metrics()` trả về số đếm và thời gian dưới dạng văn bản mà Prometheus đọc. Chỉ phục vụ nó ở nơi hệ thống giám sát của bạn tới được, chẳng hạn một máy chủ thứ hai trên `localhost`:

```onion
Server::start("localhost", 9100).get("/metrics") { req -> Server::text(server.metrics()) }
```

| Số đo | Cho biết |
|---|---|
| `http_requests_total` | các câu trả lời, theo `method`, `route` và `status` |
| `http_request_duration_seconds` | biểu đồ phân bố thời gian xử lý, theo `method` và `route` |
| `http_requests_refused_total`, `http_requests_cut_total` | yêu cầu sai dạng hoặc chậm; client rời đi quá sớm |
| `http_requests_in_flight`, `http_requests_waiting` | yêu cầu hiện tại; những yêu cầu đang chờ `maxConcurrent` |
| `http_connections_open`, `http_websockets_open` | kết nối hiện tại |
| `jvm_heap_used_bytes`, `jvm_heap_max_bytes` | bộ nhớ |

`route` là mẫu của tuyến, chẳng hạn `/todos/:id`, nên số chuỗi số liệu không bao giờ nhiều hơn số tuyến. Tệp là `(file)`, các trang của `spa` là `(app)`, `handleAll` là `(other)`, và mọi thứ khác là `(none)`.

<!-- en: f7dd44497a -->
### Giới hạn

| Giới hạn | Điều xảy ra khi vượt quá |
|---|---|
| 64 handler cùng lúc; `server.maxConcurrent(n)` đổi nó | các yêu cầu tiếp theo chờ đến lượt |
| 10.000 kết nối đang mở | kết nối mới bị đóng |
| 2500 trong số đó cho một client; `server.maxConnectionsPerClient(n)` đổi nó | kết nối mới bị đóng |
| không giới hạn số yêu cầu; `server.limitRequests(600, 60L)` cho một client 600 yêu cầu mỗi phút | 429 kèm `Retry-After` |
| 64 KiB cho dòng yêu cầu và các header | 431 |
| 10 giây cho bắt tay TLS | kết nối bị đóng |
| 30 giây cho các header, và giữa các yêu cầu trên một kết nối | 408, hoặc kết nối bị đóng |
| phần thân đến chậm hơn 1000 byte mỗi giây, sau một phút du di | 408 |
| các phần thân đang nhận chiếm đầy một phần tư heap | 503 |
| client nhận chưa tới 64 KiB của một câu trả lời dài hơn trong một phút | kết nối bị đóng |

- Hãy tăng `maxConcurrent` khi các handler chủ yếu chờ cơ sở dữ liệu hoặc dịch vụ khác.
- Client chậm giữ một kết nối, nhưng không bao giờ giữ lượt của handler.
- **Từ Java 24 trở đi, hàng nghìn kết nối cùng lúc tốn rất ít:** chúng dùng luồng ảo.
  - Các handler ngắn cũng chạy trên đó. Luôn có ít nhất một bộ xử lý không bị handler chiếm, nên một phép tính dài không cản ai.
  - Khi các phép tính ở nơi khác, chẳng hạn trong `Future::async`, chiếm hết bộ xử lý, máy chủ thêm luồng trong khoảng nửa giây.
  - `ONION_JAVA_OPTS=-Donion.server.virtualThreads=false` tắt chúng. Với Java 21 đến 23, `=true` bật chúng, nhưng khi đó các phép tính trong `Future::async` có thể cản máy chủ.
- Một client là một địa chỉ IPv4, hoặc một mạng IPv6 /64. Một văn phòng hoặc mạng di động có thể dùng chung một địa chỉ, nên hãy chừa chút khoảng trống.
- Sau `server.behindProxy(true)`, kết nối không được đếm theo client, và `limitRequests` dựa vào `X-Forwarded-For`.
- Giới hạn kết nối không áp dụng cho chính máy này, trừ khi bạn đặt nó.

<!-- en: 5a48f7bf29 -->
### Phản hồi

| Hàm | Phản hồi |
|---|---|
| `Server::text`, `Server::json`, `Server::html` | 200 với văn bản thuộc kiểu đó |
| `Server::bytes(content, contentType)` | 200 với các byte |
| `Server::file(path)` | 200 với một tệp, gửi từ đĩa |
| `Server::notFound()` | 404 |
| `Server::status(code, body)` | mọi thứ khác |
| `throw Server::failure(code, message)` | một lỗi, từ độ sâu bất kỳ trong handler, dưới dạng problem JSON |

`Server::file` phục vụ đúng đường dẫn được đưa. Để client chọn tệp, hãy dùng `files`.

Phản hồi là bất biến, nên `withStatus`, `withHeader` và `withCookie` đưa lại một phản hồi mới:

```onion
val r = Server::json("{\"a\":1}").withStatus(201).withHeader("X-Test", "yes")
```

Dựng phản hồi không đụng đến socket nào, nên có thể kiểm thử riêng một handler: đọc lại câu trả lời bằng `status()`, `body()`, `bytes()` và `header(name)`.

<!-- en: fbaa30d251 -->
### Cookie

```onion
val signedIn = Server::text("hi").withCookie("sid", token)
val forAnHour = Server::text("hi").withCookie(Server::cookie("sid", token).maxAgeSeconds(3600).secure(true))
val signedOut = Server::text("bye").withoutCookie("sid")
```

- Mặc định, cookie tồn tại đến khi đóng trình duyệt, áp dụng cho mọi đường dẫn, và là `HttpOnly` cùng `SameSite=Lax`.
- `Server::cookie` trả về một `Server.Cookie`. Các bước của nó là `maxAgeSeconds`, `path`, `domain`, `secure`, `httpOnly` và `sameSite`.
- `req.setCookie(cookie)` đặt cookie từ một handler không trả về `Response`.
- Giá trị có thể là văn bản bất kỳ. Những gì cookie không chứa được thì mã hóa phần trăm, và `req.cookie` giải mã lại.

<!-- en: f1042f4b6c -->
### WebSocket

`server.webSocket(path) { socket -> ... }` định tuyến một kết nối mà cả hai bên gửi lúc nào cũng được:

```onion
server.webSocket("/rooms/:id") { socket ->
  if !rooms.contains(socket.param("id")) { throw Server::failure(404, "no such room") }
  socket.send("welcome")
  socket.onText { text -> socket.send("you said " + text) }
  socket.onClose { println("gone") }
}
```

| Phương thức | Việc nó làm |
|---|---|
| `send(text)`, `send(bytes)` | gửi một thông điệp và trả về ngay; client quá chậm không theo kịp sẽ bị ngắt |
| `onText { text -> }`, `onBytes { bytes -> }` | chạy cho từng thông điệp, hết cái này đến cái khác |
| `onClose { }` | chạy một lần, dù kết nối kết thúc thế nào |
| `close()`, `isOpen()` | kết thúc nó; nó còn nhận thông điệp không |
| `request()`, `param(name)` | yêu cầu đã mở nó |

- Handler chạy trước khi kết nối mở, và có thể từ chối bằng cách ném `Server::failure`.
- Trang thuộc origin khác bị từ chối với 403, vì trình duyệt của nó sẽ gửi kèm cookie của người dùng.
- Thông điệp dài nhất bằng mức `maxBodySize` cho phép.
- Để đẩy các giá trị có kiểu đến một trang, hãy dùng `events` của `WebApi`, nó làm mọi việc này cho bạn.

<!-- en: ce1baec548 -->
### Bộ lọc

`server.use { req, next -> ... next.handle(req) ... }` chạy quanh mọi yêu cầu. Cái được thêm đầu tiên nằm ngoài cùng. Bộ lọc có thể tự trả lời, hoặc đổi câu trả lời của `next`.

<!-- en: f798451c45 -->
### WebApi

`server.api("/api")` trả về một `WebApi`, tức một API JSON có handler làm việc với record:

```onion
val api = server.api("/api")
api.get("/todos").returns(Todo::doc().list()) { req -> store.all() }
api.post("/todos").takes(Draft::doc()).returns(Todo::doc()) { req, draft -> store.add(draft) }
api.delete("/todos/:id").runs { req -> store.remove(req.longParam("id")) }
```

| Phương thức | Việc nó làm |
|---|---|
| `get`, `post`, `put`, `patch`, `delete` | bắt đầu một tuyến; `takes`, `returns` và `runs` hoàn tất nó |
| `query(shape)` | sau `get(path)` và tương tự: đưa các tham số truy vấn cho handler dưới dạng record |
| `events(path, shape)` | một feed; `send(value)` đẩy đến mọi trang đang nghe, `listeners()` đếm chúng. Khối `{ req -> ... }` ở cuối có thể từ chối một bên nghe bằng cách ném ngoại lệ |
| `events(path, shape, query)` | giống vậy, cho các trang gửi tham số truy vấn có kiểu; phép kiểm tra là `{ req, query -> ... }` |
| `feed.send(value) { page -> ... }` | chỉ đẩy đến các trang mà điều kiện chọn, ví dụ theo `page.param("id")` |
| `feed.onOpen { page -> ... }`, `feed.onClose { page -> ... }` | chạy khi một trang bắt đầu nghe, và khi nó đã rời đi; `page.send(value)` chỉ gửi đến trang đó, `page.request()` là yêu cầu của nó |
| `typescript()`, `javascript()` | client cho trình duyệt, có kiểu và không có kiểu |
| `allowOrigin(origin)` | cho phép ứng dụng được phục vụ từ origin khác gọi API |

Client cũng được phục vụ thành `client.js` dưới tiền tố đó. Hướng dẫn là [Ứng dụng web](../guide/web-apps.md).

<!-- en: 9937bd624b -->
### Sessions

`Sessions[T]` nhớ ai đang đăng nhập, bằng một cookie. `T` là thứ mà phiên giữ, chẳng hạn id của người dùng:

```onion
val logins = new Sessions[String]()
logins.start(req, "ali")                 // signs in, and sets the cookie
val name: String? = logins.find(req)     // null when nobody is signed in
val sure: String = logins.require(req)   // or answers 401
logins.end(req)                          // signs out
```

| Phương thức | Thiết lập |
|---|---|
| `lifetimeSeconds(n)` | phiên không dùng đến tồn tại bao lâu; hai tuần nếu không đặt |
| `cookieName(name)` | tên của cookie; `sid` nếu không đặt |
| `secure(true)` | luôn có `Secure` trên cookie, không chỉ khi sau HTTPS |

Các phiên được giữ trong bộ nhớ trừ khi có nơi lưu:

- `new Sessions[String](Sessions::database(db))` giữ chúng trong cơ sở dữ liệu, nên khởi động lại vẫn còn.
- `Sessions::database(db, shape)` giữ một record; đối số thứ ba đặt tên bảng.
- Một `Sessions.Store` của riêng bạn giữ chúng ở bất cứ nơi nào khác.

<!-- en: 45b6797439 -->
### RateLimit

`new RateLimit(times, seconds)` giới hạn một việc được thử bao nhiêu lần, đếm riêng cho từng khóa:

| Phương thức | Việc nó làm |
|---|---|
| `take(key)` | đếm một lần thử; quá một lần là 429 kèm `Retry-After` |
| `tryTake(key)` | giống vậy, nhưng trả về `false` |
| `clear(key)` | đếm lại từ đầu cho khóa đó |

`req.clientAddress()` là một khóa tốt. Sau `server.behindProxy(true)`, nó là địa chỉ mà proxy báo, không phải địa chỉ của chính proxy.

---

<!-- en: b4431a7a99 -->
## Archive

Zip và gzip (`onion.Archive`). Không có tar.

```onion
Archive::zip("out.zip", ["a.txt", "b.txt"])
Archive::zipDir("site.zip", "site")          // keeps paths relative to "site"
val names = Archive::entries("out.zip")      // without extracting
val written = Archive::unzip("out.zip", "extracted")

Archive::gzipFile("big.log", "big.log.gz")   // streams, rather than reading it all in
Archive::gunzipFile("big.log.gz", "big.log") // and the reverse
val bytes = Archive::gunzip(Archive::gzip(text.getBytes()))
```

- **`unzip` không ghi gì ra ngoài thư mục đích.** Mục có tên `../../.ssh/authorized_keys` (kiểu tấn công "zip slip") ném ngoại lệ, và thông báo nêu tên mục đó.
- `unzip` trả về đường dẫn tuyệt đối, kể cả khi `targetDir` là tương đối.
- Thời gian của các mục là cố định, nên cùng các tệp luôn cho cùng các byte. Có thể tính checksum và lưu đệm tệp nén.

---

<!-- en: c0aaf2d667 -->
## Concurrent

Các luồng, và những gì chúng cần để chia việc an toàn (`onion.Concurrent`).

Một pool có số luồng thường cố định: dùng nó để giới hạn bao nhiêu việc chạy cùng lúc. Với nhiều tác vụ chủ yếu là chờ, hãy dùng [`Future::async`](#future-module).

<!-- en: 711b488ebb -->
### Nhiều phần tử cùng lúc

`parallelMap` là `map` xử lý nhiều phần tử cùng lúc:

```onion
val thumbs = files.parallelMap { f -> resize(f) }          // one for each processor
val pages = urls.parallelMap(16) { u -> Http::get(u) }     // at most 16; good for work that waits
```

- Kết quả theo thứ tự của danh sách.
- Khi hàm ném ngoại lệ, không phần tử nào nữa được bắt đầu, và ngoại lệ đó đến tay nơi gọi.

<!-- en: defc5db665 -->
### Pool

```onion
val pool = Concurrent::pool(4)                     // or Concurrent::pool() for one per CPU
val bodies = pool.mapAll(urls, (u) -> Http::get(u))
pool.close()
```

- `mapAll` cho kết quả **theo thứ tự đầu vào**, dù cái nào xong trước. Khi một phần tử thất bại, nó chờ các phần tử khác rồi ném ngoại lệ.
- Hãy đóng pool khi dùng xong. Pool bị quên không giữ chương trình sống.

Toàn bộ API:

- `Concurrent::cpus()` - số bộ xử lý dùng được trên máy này (cỡ mà `Concurrent::pool()` không đối số tự lấy)
- `pool.size()` - pool này có bao nhiêu luồng
- `pool.submit(f)` - chạy `f` trên một luồng của pool, trả về một `Future`
- `pool.mapAll(items, f)` - xem ở trên
- `pool.close()` - thôi nhận việc và ngắt những gì đang chạy
- `pool.awaitClose(timeoutMillis)` - thôi nhận việc và chờ những gì đang chạy; trả về việc mọi thứ có xong trong thời hạn không

<!-- en: 93c890d766 -->
### Việc lặp lại

```onion
val cleanup = Concurrent::every(60000L) { store.purge() }   // now, then a minute after each run ends
cleanup.close()                                             // waits for the run in progress
```

- Các lần chạy diễn ra trên một luồng, nên không bao giờ chồng lên nhau.
- Lần chạy ném ngoại lệ được ghi vào nhật ký là lỗi, và lần sau vẫn diễn ra.
- `close()` không bao giờ ngắt một lần chạy. `awaitClose(timeoutMillis)` không chờ lâu hơn thời hạn, và trả về việc đã kết thúc chưa.
- Phần thân có thể tự gọi `close()`: khi đó lần chạy ấy là lần cuối.
- `isClosed()` cho biết nó đã được đóng chưa. Luồng là daemon và không giữ chương trình sống.

<!-- en: c7f51a8fe6 -->
### Counter, Lock, Channel

```onion
val hits = Concurrent::counter()
hits.increment()

val lock = Concurrent::lock()
lock.withLock { /* … */ }         // releases even if the body throws

val chan: Concurrent.Channel[String] = Concurrent::channel(16)   // bounded on purpose
chan.send("work")                   // chan.send(42) is a compile error
val item = chan.receiveTimeout(1000) // a String?, null rather than blocking forever
```

- Hãy ưu tiên `withLock` hơn `acquire` và `release`. Khi mã giữa hai lời gọi đó ném ngoại lệ, khóa vẫn bị giữ và các luồng khác chờ mãi mãi.
- Kênh luôn có giới hạn, nên bên gửi nhanh không làm đầy bộ nhớ được. Nó từ chối `null`, vì null nghĩa là "không có gì đến".

Toàn bộ API:

- `Concurrent::counter()` / `Concurrent::counter(initial)`
- `counter.get()` / `counter.increment()` / `counter.decrement()` / `counter.add(delta)` / `counter.set(next)`
- `counter.compareAndSet(expected, next)` - chỉ đặt giá trị nếu nó vẫn bằng `expected`
- `Concurrent::lock()`
- `lock.withLock(body)` - xem ở trên
- `lock.acquire()` / `lock.release()` - tự lấy khóa và trả khóa
- `lock.tryAcquire()` - chỉ lấy khóa nếu nó đang rảnh; trả về có lấy được không
- `lock.isHeld()` - khóa hiện có đang bị giữ không
- `Concurrent::channel(capacity)` - một `Channel[T]`; nêu `T` bằng kiểu đã khai báo (`val c: Concurrent.Channel[String] = ...`) hoặc `Concurrent::channel[String](capacity)`. Nếu không nêu, kênh nhận mọi giá trị và `receive()` cho một `Object`
- `chan.send(item)` / `chan.trySend(item)` - khi kênh đầy, cái đầu chờ, cái sau trả về false
- `chan.receive()` / `chan.receiveTimeout(timeoutMillis)` - cái đầu chờ đến khi có gì đó (null khi kênh đã đóng và đã lấy hết), cái sau trả về null khi hết thời gian
- `chan.size()` / `chan.isEmpty()`
- `chan.close()` / `chan.isClosed()` - từ chối các lần gửi tiếp, kể cả lần đang chờ chỗ; những gì đã xếp hàng vẫn nhận được, sau đó `receive()` trả về null
- `chan.drain()` - mọi thứ đang xếp hàng lúc này, để lại kênh rỗng

---

<!-- en: 6094fc3998 -->
## Retry

Thử lại những việc thỉnh thoảng thất bại, chẳng hạn lời gọi qua mạng (`onion.Retry`).

```onion
val page = new Retry(3).run { download(url) }        // three tries at most
```

- Khi lần thử cuối thất bại, ngoại lệ của nó được ném.
- Nó chờ 200 ms trước lần thử thứ hai, rồi mỗi lần gấp đôi, nhưng không bao giờ quá 30 giây.
- Mỗi lần chờ được rút ngắn ngẫu nhiên tới một nửa, nên nhiều chương trình không quay lại cùng một lúc.
- `new Retry(5, 100L)` bắt đầu với 100 ms. `new Retry(5, 100L, 2000L)` chờ nhiều nhất hai giây.

`onlyIf` nói những ngoại lệ nào đáng thử lại. Ngoại lệ khác được ném ngay:

```onion
val text = new Retry(3).onlyIf((e) -> e is java.io.IOException).run { download(url) }
```

`runUntil` dành cho lời gọi trả về thất bại của nó. Sau lần thử cuối, nó cho những gì nhận được:

```onion
val reply = new Retry(3).runUntil(() -> Http::request("GET", url).send()) { r -> r.isOk() }
```

Chỉ thử lại những việc chạy hai lần vẫn an toàn. Một đơn hàng có thể đã đến nơi dù câu trả lời của nó không đến.

<!-- en: 83ca616e75 -->
## Cache

Giữ các kết quả lấy chậm (`onion.Cache`), tối đa một số mục và trong thời gian giới hạn.

```onion
val users = new Cache[Long, String](1000, 60000L)    // 1000 entries, each for a minute
val name = users.get(42L) { loadName(42L) }          // loads it only when it is not there
```

- Nhiều luồng có thể dùng chung một cache. Khi nhiều luồng cùng hỏi một khóa bị thiếu, một luồng tải và các luồng khác chờ kết quả đó.
- Khi đầy, mục lâu nhất không được dùng bị bỏ đi.
- `new Cache[K, V](1000)`, không có thời gian, giữ một mục đến khi nó bị đẩy ra.
- Lần tải ném ngoại lệ không được giữ, nên lần `get` sau sẽ thử lại.

| Phương thức | Việc nó làm |
|---|---|
| `cache.get(key) { ... }` | Giá trị, được tải khi thiếu hoặc quá cũ |
| `cache.find(key)` | Giá trị, hoặc `null` khi thiếu |
| `cache.put(key, value)` | Giữ một giá trị |
| `cache.remove(key)`, `cache.clear()` | Quên một khóa, hoặc tất cả |
| `cache.size` | Nó đang giữ bao nhiêu mục |

<!-- en: 01a17a5ecd -->
## Db

SQL qua JDBC. Driver không đi kèm: đó là driver mà dự án khai báo:

```toml
[dependencies]
"org.postgresql:postgresql" = "42.7.3"
```

```onion
val db = Db::connect("jdbc:postgresql://localhost/app", "user", "secret")

val rows = db.query("SELECT id, name FROM users WHERE age > ?", 18)
val one  = db.queryOne("SELECT * FROM users WHERE id = ?", 7)   // Map[String, Object]?: null when nothing matches
val n    = db.queryValue("SELECT COUNT(*) FROM users")          // Object?: first column of first row, null when none or SQL NULL
db.update("INSERT INTO users VALUES (?, ?)", 8, "ada")
val id   = db.insert("INSERT INTO notes(title) VALUES (?)", "x") // the generated key, a Long

db.transaction((conn) -> {
  conn.update("UPDATE accounts SET balance = balance - ? WHERE id = ?", 100, 1)
  conn.update("UPDATE accounts SET balance = balance + ? WHERE id = ?", 100, 2)
})

db.isClosed()   // false until db.close() is called
db.close()
```

`Db::connect(url)` còn có dạng một đối số không cần thông tin đăng nhập, cho các cơ sở dữ liệu không đòi hỏi (SQLite, H2): `Db::connect("jdbc:sqlite:local.db")` là `Db::connect(url, null, null)`.

Các giá trị luôn được **gắn**, không bao giờ dán vào SQL, nên `WHERE name = ?` an toàn với mọi tên và không có cách nào lỡ tay ghép chuỗi.

- Một List lấp vào `in (?)`: `db.query("... WHERE id IN (?)", ids)` thành `IN (?, ?, ?)`. List rỗng không khớp hàng nào. List rỗng cho `not in (?)`, và List ở bất kỳ chỗ nào khác, là lỗi.
- Hằng enum được ghi bằng tên của nó, đúng như `queryAs` đọc lại.

Giao dịch được commit khi phần thân trả về, và rollback khi nó ném ngoại lệ, rồi ném lại. Nó trả về những gì phần thân trả về: `val id = db.transaction { t -> t.insert("...") }`. Phần thân trả về `Result.Err` cũng bị rollback, và lời gọi trả về `Err` đó. Không có cặp `begin`/`commit` để quên: nếu mã giữa một cặp viết tay ném ngoại lệ, kết nối vẫn giữ một giao dịch đang mở, và câu lệnh không liên quan kế tiếp sẽ nhập vào nó.

Một hàng là một `Map` từ nhãn cột đến giá trị, theo thứ tự đã chọn. Vì là nhãn, `SELECT x AS y` cho `y`. Hai cột trùng nhãn bị từ chối thay vì lặng lẽ mất một cột; hãy đặt tên khác cho một cột bằng `AS`. Cột được tìm theo tên, không phân biệt hoa thường: H2 báo `ID` cho `select id`, và `row["id"]` vẫn đọc được.

<!-- en: dfe5e761c4 -->
### Đọc hàng thành record

`queryAs` đọc mỗi hàng vào một record, còn `queryOneAs` đọc hàng đầu tiên hoặc trả về null:

```onion
record User(id: Long, name: String, age: Int?, createdAt: java.time.LocalDate)

val users: List[User] = db.queryAs(User::class, "SELECT * FROM users")
val one: User?        = db.queryOneAs(User::class, "SELECT * FROM users WHERE id = ?", 7)
```

- Thành phần đọc cột cùng tên, bỏ qua hoa thường và `_`: `createdAt` đọc `created_at`. Các cột khác bị bỏ qua.
- Thành phần không có cột lấy giá trị mặc định của nó: `tags: List[String] = []`.
- Những điều sau là lỗi, và lỗi nêu tên cột và thành phần: không có cột đó và không có giá trị mặc định, NULL cho thành phần không phải `T?`, và giá trị không vừa kiểu (3000000000 cho một `Int`).
- Thành phần có thể là số, `String`, `Boolean` (0 và 1 cũng được, cho SQLite), enum đọc theo tên, `LocalDate`, `LocalDateTime`, `Instant`, hoặc kiểu riêng của driver.

<!-- en: 406eb23575 -->
### Pool kết nối

Một `Conn` thuộc về một luồng. Với máy chủ, hoặc mã chạy trên nhiều luồng, hãy dùng pool:

```onion
val db = Db::pool("jdbc:postgresql://localhost/app", "user", "secret", 20)   // at most 20 connections

db.query("SELECT * FROM users")                    // borrows a connection for this call
db.transaction { conn -> conn.update("...") }      // one connection for the whole body
val n = db.withConnection { conn -> conn.queryValue("SELECT 1") }
db.close()
```

- Bên trong phần thân của `transaction` hoặc `withConnection`, hãy dùng kết nối được đưa cho. Ở đó, một lời gọi trên pool lấy kết nối thứ hai, nằm ngoài giao dịch.
- Khi mọi kết nối đều bận suốt 30 giây, lời gọi thất bại.
- Khi không nêu cỡ, `Db::pool(url)` và `Db::pool(url, user, password)` giữ nhiều nhất 10 kết nối.

<!-- en: 87d5b6dded -->
### Migration của lược đồ

Migration là một lớp mở rộng `Migration`. Dự án giữ mỗi migration trong một tệp của `db/migrate`, và [`onion db:migrate`](../tools/project-cli.md#onion-generate-migration-onion-db) chạy chúng. [Hướng dẫn về cơ sở dữ liệu](../guide/database.md#change-the-schema) bắt đầu từ đầu.

```onion
class CreateOrders extends Migration {
public:
  override def change(): void {
    createTable("orders") { t ->
      t.string("code", limit = 20, nullable = false, unique = true)
      t.decimal("total", precision = 12, scale = 2, default = 0)
      t.references("user", foreignKey = true)
      t.timestamps()
    }
    addIndex("orders", ["user_id", "created_at"])
  }
}
```

`createTable` tự thêm cột khóa `id`. `createTableWithoutId` thì không.

| Trong khối của `createTable` | Cột |
|---|---|
| `string` (`limit`, mặc định 255), `text` | văn bản |
| `integer`, `bigint`, `float`, `decimal` (`precision`, `scale`) | số |
| `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` | kiểu riêng của cơ sở dữ liệu cho nó |
| `column(name, "tsvector")` | một kiểu viết đúng như cơ sở dữ liệu viết |
| `references("user")` | `user_id` và một chỉ mục trên nó; `foreignKey = true` kiểm tra rằng người dùng tồn tại |
| `timestamps()` | `created_at` và `updated_at`, được đặt khi chèn hàng |
| `index(["a", "b"])` | một chỉ mục, không phải cột |
| `foreignKey("boss_id", "users")` | khóa ngoại của một cột ở trên |
| `primaryKey(["a", "b"])` | khóa của bảng tạo bằng `createTableWithoutId` |

- Mọi cột đều nhận `nullable = false`. Phần lớn nhận `default = ...`; `sql("...")` làm giá trị mặc định là SQL.
- `string`, `integer`, `bigint`, `uuid` và `column` nhận `unique = true`.

| Trong `change` | Khi rollback |
|---|---|
| `createTable`, `createTableWithoutId` | xóa bảng |
| `renameTable`, `renameColumn` | trả lại tên cũ |
| `addColumn(table, name, type, ...)`, `addTimestamps(table)` | bỏ cột |
| `addIndex(table, columns)`, `addReference(table, name)`, `addForeignKey(table, toTable)` | bỏ nó |
| `removeIndex`, `removeReference`, `removeForeignKey` | thêm lại, với các tùy chọn đã cho |
| `removeColumn(table, name, type, ...)`, `dropTable(table) { t -> ... }` | tạo lại, không có dữ liệu của nó |
| `changeColumnNull(table, name, nullable)`, `changeColumnDefault(table, name, from, to)` | đặt lại cái cũ |
| `reversible { dir -> dir.up { ... }; dir.down { ... } }` | chạy `down` |
| `removeColumn(table, name)`, `dropTable(table)`, `changeColumn`, `execute(sql)`, `db()` | là lỗi, trước khi có gì thay đổi |

Với hàng cuối của bảng trên, hãy viết `up` và `down` thay cho `change`, hoặc dùng `reversible`. `db()` là kết nối, để đọc hoặc sửa các hàng.

- **Mỗi migration là một giao dịch.** Khi nó thất bại, PostgreSQL và SQLite hoàn tác toàn bộ. MySQL, MariaDB và H2 không hoàn tác được thay đổi lược đồ: ở đó hãy giữ mỗi migration một thay đổi.
- **Câu lệnh không chịu chạy trong giao dịch**, chẳng hạn `CREATE INDEX CONCURRENTLY` của PostgreSQL, được đặt vào một migration riêng với `override def transactional(): Boolean = false`.
- **Bảng `schema_migrations`** chứa các phiên bản đã chạy. Migration cũ hơn cái cuối cùng, đến từ một nhánh được trộn vào, vẫn chạy.
- **SQLite không sửa được cột** và không thêm được khóa ngoại vào bảng đã có. Ở đó `changeColumn`, `changeColumnNull`, `changeColumnDefault` và `addForeignKey` là lỗi. MySQL không có `changeColumnNull`: hãy dùng `changeColumn`.

Chương trình chạy các migration mà nó được build cùng, hoặc những cái nó tự chứa:

```onion
db.migrate()                                                    // the project's, on a Conn or a Pool
db.migrate(["20261223093000_create_orders": new CreateOrders()])

val migrations = new Migrations(conn)                           // or new Migrations(conn, [...])
migrations.onProgress { line -> Log::info(line) }
migrations.migrate()                                            // the names of what ran
migrations.rollback(2)
migrations.redo()
migrations.migrateTo("20261223093000")
migrations.status()                                             // up(), version() and name() of each
```

<!-- en: 5283c1715b -->
### Lược đồ và dữ liệu mồi

`db/schema.on` chứa lớp `DbSchema`, mở rộng `Schema`. `onion db:migrate`, `db:rollback` và `db:migrate:redo` ghi nó từ các bảng của cơ sở dữ liệu. `db/seeds.on` chứa lớp `DbSeeds` của bạn, mở rộng `Seeds`.

```onion
db.loadSchema()                            // the tables of db/schema.on, on a Conn or a Pool
db.migrate()                               // only what is newer than the schema
db.seed()                                  // db/seeds.on

new Migrations(conn).schema()              // the source of db/schema.on, from the tables now
```

- **`loadSchema` cần cơ sở dữ liệu trống.** Nó không bao giờ xóa bảng.
- **Dữ liệu mồi là một giao dịch.** Trong `run`, `db()` là kết nối và `insertOnce(table, key, others)` thêm một hàng trừ khi đã có hàng với các cột của `key`.
- **Lược đồ có gì:** bảng, cột, khóa, khóa ngoại và chỉ mục, kể cả chỉ mục có điều kiện hoặc biểu thức. Nó bỏ qua view, trigger, ràng buộc check, cột tính toán, và các enum cùng extension của PostgreSQL. Dự án cần những thứ đó thì chạy migration thay vào: `onion db:migrate --no-dump`.
- **Hãy nạp nó vào cùng loại cơ sở dữ liệu mà nó đến từ đó.** Kiểu mà Onion không có tên được viết đúng như cơ sở dữ liệu đó viết.

<!-- en: d4f8d0d53b -->
### Một kiểu cho cả hai

`Db.Session` là giao diện của cả `Conn` lẫn `Pool`: hãy nhận `Db.Session` trong lớp chỉ chạy câu lệnh, và kiểm thử có thể truyền vào một kết nối đơn.

---

<!-- en: 089c53ed06 -->
## Regex

Tiện ích biểu thức chính quy.

<!-- en: 7d6132c571 -->
### So khớp

```
Regex::matches(input, pattern): Boolean   // Entire string matches
Regex::find(input, pattern): Boolean      // Pattern found anywhere
```

<!-- en: f854518a7e -->
### Trích xuất

```
Regex::findAll(input, pattern): List[String]
Regex::findFirst(input, pattern): String
Regex::groups(input, pattern): List[String]   // First match groups
Regex::groupsAll(input, pattern): List[List[String]]  // All matches groups
```

<!-- en: c784f67561 -->
### Thay thế

```
Regex::replace(input, pattern, replacement): String
Regex::replaceFirst(input, pattern, replacement): String
```

`replacement` theo cú pháp thay thế của `java.util.regex.Matcher`, không phải văn bản thường: `$1`, `$2`, ... chèn các nhóm bắt được, và một dấu `$` theo nghĩa đen phải đến Java dưới dạng `\$`. Trong literal chuỗi của Onion, chính dấu gạch chéo ngược đó cũng cần được thoát, nên hãy viết `\\$`. (Viết trần `"\$"` là lỗi biên dịch: `\$` không phải chuỗi thoát được hỗ trợ.)

```
Regex::replace("2024-05", "(\\d+)-(\\d+)", "$2/$1")   // "05/2024"
Regex::replace("a.b", ".", "\\$")                      // "$$$"  -- literal dollar signs
```

Một hàm tính từng phần thay thế. Nó nhận các nhóm của lần khớp, chỉ mục 0 là toàn bộ phần khớp, và kết quả của nó được chèn nguyên:

```
Regex::replace("a1b22", re"\d+") { g -> "<" + g[0].length() + ">" }        // "a<1>b<2>"
Regex::replace("x **b** y", re"\*\*(.+?)\*\*") { g -> "<b>" + g[1] + "</b>" }   // "x <b>b</b> y"
```

<!-- en: 202d2c88b3 -->
### Tách chuỗi

```
Regex::split(input, pattern): List[String]   // trailing empty fields are kept: ("x;y;;", ";") is 4 fields
Regex::split(input, pattern, limit): List[String]
```

<!-- en: d4c4cdd840 -->
### Tiện ích

```
Regex::quote(literal): String    // Escape special characters
Regex::isValid(pattern): Boolean
```

<!-- en: 6ace1c672b -->
### Lời gọi trên chuỗi

`Regex` không thêm phương thức nào vào chuỗi: hãy viết `Regex::findAll(s, p)`, không phải `s.findAll(p)`. `String` của Java có bốn phương thức trùng tên với các hàm ở đây, và chúng khác nhau:

| Lời gọi trên giá trị | Việc nó làm | Dạng `Regex::` |
|---|---|---|
| `s.replace(a, b)` | coi `a` là văn bản thường | coi `a` là regex |
| `s.split(p)` | cho `String[]`, bỏ các trường trống ở cuối | cho `List`, giữ lại chúng |
| `s.matches(p)`, `s.replaceFirst(p, r)` | ném `NullPointerException` khi `s` đến từ Java và là `null` | cho `false` và `""` |

```
"a1b22c333".replace("\\d+", "-")          // "a1b22c333": there is no text \d+ in it
Regex::replace("a1b22c333", "\\d+", "-")  // "a-b-c-"
```

<!-- en: 46cc5f0e26 -->
### Khớp toàn bộ

```
Regex::matchGroups(input, pattern): List[String]
```

Các nhóm khi **toàn bộ** `input` khớp, ngược lại là `null`. Chỉ mục 0 là nhóm 1, và nhóm không tham gia vào lần khớp là `""`. Mẫu `case re"..." (a, b) =>` dùng nó.

```
Regex::captureGroup(input, pattern, group): String?
```

Văn bản của một nhóm, hoặc `null`. Nhóm đầu tiên có số 1. Nó là `null` khi đầu vào không khớp, và cả khi phần đó của mẫu vắng mặt, nên vắng mặt khác với rỗng. Thành phần `T?` của `record ... from re"..."` dùng nó.

<!-- en: d0e52ee92d -->
### Các bản nạp chồng nhận literal Pattern

Literal `re"..."` là một `java.util.regex.Pattern`. Mỗi phương thức ở trên nhận nó thay cho văn bản:

```
Regex::matches(input, pattern: Pattern): Boolean
Regex::find(input, pattern: Pattern): Boolean
Regex::findAll(input, pattern: Pattern): List[String]
Regex::findFirst(input, pattern: Pattern): String
Regex::groups(input, pattern: Pattern): List[String]
Regex::groupsAll(input, pattern: Pattern): List[List[String]]
Regex::replace(input, pattern: Pattern, replacement): String
Regex::replaceFirst(input, pattern: Pattern, replacement): String
Regex::split(input, pattern: Pattern): List[String]
Regex::split(input, pattern: Pattern, limit): List[String]
```

```
val p = re"[\w.]+@[\w.]+";
val emails: List[String] = Regex::findAll("alice@example.com", p);
```

<!-- en: a7547721c6 -->
### Ví dụ

```
val text: String = "Email: alice@example.com, bob@test.org";
val emails: List[String] = Regex::findAll(text, "[\\w.]+@[\\w.]+");
// ["alice@example.com", "bob@test.org"]

val masked: String = Regex::replace(text, "@[\\w.]+", "@***");
// "Email: alice@***, bob@***"

if (Regex::matches("hello123", "[a-z]+\\d+")) {
  IO::println("Pattern matched!");
}
```

---

<!-- en: 909e920b00 -->
## Phương thức của Map

Các phương thức mà `Map` có thêm ngoài những phương thức của `java.util.Map`, và hai phương thức của `List` dựng ra map. Chúng được viết bằng Onion trong prelude và không cần import. Đối tượng nhận không được là `null`. Chúng thay cho lớp `onion.Maps`: xem [Chuyển sang 1.0](../migration/pre-1.0.md).

<!-- en: 325e0125f8 -->
### Tạo

```onion
val m: Map[String, Int] = ["a": 1, "b": 2]   // a LinkedHashMap: insertion order, mutable
val empty: Map[String, Int] = [:]            // empty, mutable
```

<!-- en: 0877de1944 -->
### Truy cập

| Lời gọi | Kết quả |
|------|--------|
| `m.getOrElse("x") { compute() }` | giá trị tại khóa; khối chỉ chạy khi không có khóa |
| `m.getOrPut("x") { make() }` | giá trị tại khóa; khi không có, khối chạy và kết quả của nó được lưu. Khối có thể dùng chính map đó, như một phép ghi nhớ đệ quy |
| `m.keys()` | các khóa dưới dạng `List`, theo thứ tự; một bản chụp, tách rời khỏi map |
| `m.toList()` | các mục dưới dạng `List[Map.Entry[K, V]]`, theo thứ tự |
| `m.getOrDefault("x", 0)` | phương thức của chính `java.util.Map` |
| `m.values()` | phương thức của chính `java.util.Map`: khung nhìn sống của map, không phải bản chụp |

<!-- en: 0dba842083 -->
### Biến đổi

Map kết quả giữ thứ tự duyệt của đối tượng nhận.

```onion
m.mapValues((v: Int) -> v * 2)                 // same keys, new values; mutable
m.mapKeys((k: String) -> k.toUpperCase())      // new keys; mutable. Equal new keys: the later entry wins
m.filter((k: String, v: Int) -> v > 0)         // the accepted entries; mutable
m.filterKeys((k: String) -> k.startsWith("a")) // by key; mutable
m.filterValues((v: Int) -> v > 0)              // by value; mutable
m.invert()                                     // keys and values swapped; mutable
m.sortedByKey()                                // in the order of the keys; mutable
m.mapMap((e) -> new AbstractMap.SimpleEntry[Int, String](e.getValue(), e.getKey()))   // a new Map of what f makes of each entry; mutable
m.map((k: String, v: Int) -> k + "=" + v)      // one value per entry, as a mutable List
m.toList((k: String, v: Int) -> k + "=" + v)   // the same as map
m.forEach((k: String, v: Int) -> println(k))   // java.util.Map's own method
```

Lambda ở cuối không cần kiểu tham số: `m.map { k, v -> k + "=" + v }`.

<!-- en: dd34263ba5 -->
### Truy vấn

```onion
m.count((k: String, v: Int) -> v > 0)          // how many entries are accepted
m.anyEntry((k: String, v: Int) -> v < 0)       // true if at least one is accepted
m.allEntries((k: String, v: Int) -> v >= 0)    // true if every one is accepted (true when empty)
m.any((k: String, v: Int) -> v < 0)            // `any`, `all` and `none`, as on a list
m.all((k: String, v: Int) -> v >= 0)
m.none((k: String, v: Int) -> v < 0)
m.contains("a")                                // true if the map has the key; also `"a" in m`
```

<!-- en: a02ae82f24 -->
### Dựng từ danh sách

```onion
xs.groupBy((x: Item) -> x.category())   // Map[K, List[Item]]; the map and its lists are mutable
xs.countBy((x: Item) -> x.category())   // Map[K, Int] of frequencies; mutable
xs.addFirst(item)                       // these four change xs itself
xs.addLast(item)
xs.removeFirst()                        // gives the element; NoSuchElementException when xs is empty
xs.removeLast()
xs.getOrNull(9)                         // null outside the list, where xs[9] throws
foreach i in xs.indices() { ... }       // the positions, 0..<xs.size
xs.lastIndex()                          // the last position; -1 for an empty list
```

Các khóa xuất hiện theo thứ tự được thấy lần đầu. Cả hai cũng dùng được trên mảng.

<!-- en: 52e528e4fd -->
### Kết hợp

Mỗi phương thức trả về một map mới thay đổi được và giữ nguyên đối tượng nhận.

```onion
m.merge(other)                                 // other's value wins for a key in both
m + other                                      // the same; also m.plus(other), and m += other for a var
m.mergeWith(other, (x: Int, y: Int) -> x + y)  // a key in both gets combine(m's, other's)
m.maxBy((k: String, v: Int) -> v)              // the entry with the greatest value; null for an empty map
m.minBy((k: String, v: Int) -> v)              // the entry with the smallest
m.sumBy((k: String, v: Int) -> v)              // the sum over the entries
m.sortedBy((k: String, v: Int) -> -v)          // a copy in that order; mutable
m.update("a", (v: Int) -> v + 1)               // one value replaced; a plain copy when the key is absent
```

`m.merge(key, value, f)` với ba đối số là phương thức của chính `java.util.Map`, và nó thay đổi `m`.

---

<!-- en: a59d3c15c1 -->
## Phương thức của Set

Các phương thức mà `Set` có thêm ngoài những phương thức của `java.util.Set`. Chúng được viết bằng Onion trong prelude và không cần import. Đối tượng nhận không được là `null`. Chúng thay cho lớp `onion.Sets`: xem [Chuyển sang 1.0](../migration/pre-1.0.md).

<!-- en: 6b62b8521f -->
### Tạo

```onion
val a = Set::of(1, 2, 3)               // unmodifiable (java.util.Set)
val b = new HashSet[Int]()             // empty, mutable
val c = [1, 1, 2, 3].toSet()           // distinct, first-seen order, mutable
a.toList()                             // back to a List: mutable, iteration order
```

<!-- en: e01a39acf5 -->
### Đại số tập hợp

Tập kết quả giữ thứ tự duyệt của đối tượng nhận.

| Lời gọi | Kết quả |
|------|--------|
| `a.union(b)`, `a + b`, `a.plus(b)` | mọi phần tử của một trong hai tập; thay đổi được |
| `a.intersection(b)` | các phần tử có trong cả hai; thay đổi được |
| `a.difference(b)`, `a - b`, `a.minus(b)` | các phần tử của `a` không có trong `b`; thay đổi được |
| `a.symmetricDifference(b)` | các phần tử chỉ có trong đúng một tập; thay đổi được |
| `a.isSubsetOf(b)` | `true` nếu mọi phần tử của `a` có trong `b` |
| `a.isSupersetOf(b)` | `true` nếu mọi phần tử của `b` có trong `a` |
| `a.isDisjoint(b)` | `true` nếu hai tập không có phần tử chung |
| `a.containsAll(b)` | phương thức của chính `java.util.Set`; ném `NullPointerException` với đối số `null` |

<!-- en: ba79cbbc59 -->
### Các thao tác hàm

```onion
a.map((x: Int) -> x * 2)               // Set of the distinct results; mutable
a.filter((x: Int) -> x > 1)            // Set of the accepted elements; mutable
a.count((x: Int) -> x > 1)             // how many elements are accepted
a.any((x: Int) -> x > 2)               // true if at least one is accepted
a.all((x: Int) -> x > 0)               // true if every one is accepted (true when empty)
a.find((x: Int) -> x > 2)              // the first accepted element, or null
a.forEach((x: Int) -> println(x))      // java.lang.Iterable's own method
```

`map` và `filter` gom vào một `LinkedHashSet`, nên kết quả giữ thứ tự các phần tử được tạo ra lần đầu.

---

<!-- en: 24a9b9c84c -->
## Bước tiếp theo

- [Đặc tả ngôn ngữ](specification.md) - Đặc tả chính thức của ngôn ngữ
- [Kiến trúc trình biên dịch](compiler-architecture.md) - Bên trong trình biên dịch
- [Tương tác với Java](../guide/java-interop.md) - Dùng thư viện Java
