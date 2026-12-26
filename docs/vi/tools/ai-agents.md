<!-- en: 0adba3b5cc -->
# Onion với tác tử AI

Một tác tử AI như Claude Code hay Codex đoán Onion dựa vào Java, Scala và Kotlin, và đoán sai. `onion mcp` cho phép nó hỏi thay vì đoán: kiểm tra mã, tra cứu phương thức và đọc tài liệu của phiên bản bạn đã cài.

<!-- en: 8b91556a0a -->
## Thiết lập

Cài Onion mới hơn 0.170.0, rồi cài plugin cho tác tử của bạn:

| Tác tử | Cần làm gì |
|---|---|
| Claude Code | `claude plugin marketplace add onion-lang/onion`, rồi `claude plugin install onion@onion-lang` |
| Codex | `codex plugin marketplace add onion-lang/onion`, rồi `codex plugin add onion@onion-lang` |
| Antigravity | `git clone --depth 1 https://github.com/onion-lang/onion`, rồi `agy plugin install ./onion/plugins/onion` |
| Khác | Khởi động `onion` với đối số `mcp`, qua đầu vào và đầu ra chuẩn |

Plugin mang lại:

| Phần | Tác dụng | Ở đâu |
|---|---|---|
| Skill | Dạy ngôn ngữ trong một trang, chỉ khi tác tử viết Onion | Cả ba |
| Máy chủ MCP | Các công cụ bên dưới | Cả ba |
| Kiểm tra sau mỗi lần sửa | Chạy `onion check` trên dự án và đưa lỗi cho tác tử, để nó tự sửa mà không hỏi | Claude Code, Codex |
| Máy chủ ngôn ngữ | Đi tới định nghĩa, tìm tham chiếu | Claude Code |

- **Codex hỏi một lần** xem có tin cậy phép kiểm tra không. Hãy xem nó bằng `/hooks`.
- **Phép kiểm tra không nói gì** khi không có lỗi, và không khởi động gì với các tệp không phải `.on`.
- **Không dùng plugin,** `claude mcp add onion -- onion mcp` hoặc `codex mcp add onion -- onion mcp` chỉ thêm các công cụ.

Để chia sẻ các công cụ với mọi người cùng làm dự án, hãy commit một tệp `.mcp.json` ở thư mục gốc của dự án:

```json
{
  "mcpServers": {
    "onion": { "command": "onion", "args": ["mcp"] }
  }
}
```

`onion` phải nằm trong `PATH`. Nếu không, hãy viết đường dẫn đầy đủ.

<!-- en: 5e963057cd -->
## Tác tử nhận được gì

| Công cụ | Tác dụng |
|---|---|
| `check` | Lỗi và cảnh báo của một đoạn mã, các tệp hoặc cả dự án. Không chạy gì cả |
| `run` | Chạy một đoạn mã, một script hoặc dự án; trả về mã thoát và kết quả xuất |
| `test` | Chạy các bài kiểm thử của dự án, hoặc những bài có tên cho trước |
| `debug` | Chạy và hiển thị các biến: tại ngoại lệ, tại một dòng, hoặc ở từng dòng của một hàm |
| `members` | Các phương thức của một kiểu cùng chữ ký, chẳng hạn của `List[Int]` |
| `docs` | Tìm trong tài liệu này và trả về những phần có câu trả lời. Cũng lấy được một trang, hoặc một mục của trang |
| `explain` | Ý nghĩa của một mã lỗi |

- **Đường dẫn tương đối** tính từ thư mục nơi máy chủ được khởi động.
- **`run`, `test` và `debug` chạy mã với quyền của bạn.** Thông thường tác tử hỏi trước khi gọi chúng. `onion mcp --read-only` bỏ chúng ra.
- **Chúng tự dừng:** sau 60 giây, hoặc theo giới hạn mà tác tử đưa ra, tối đa 10 phút. Kết quả xuất bị cắt ở 30.000 byte cho mỗi luồng.
- **`check` có thể tải về** các thư viện mà dự án hoặc dòng `//> using dep` nêu tên.

<!-- en: 6e2185b66c -->
## Chỉ dẫn cho dự án

Tác tử đọc trước tiên một tệp như `AGENTS.md` hoặc `CLAUDE.md`. Vài dòng là đủ:

```markdown
This project is written in Onion. Before writing it, load the onion skill, or read
the page tools/ai-agents, section "The language on one page", with the `docs` tool of the onion MCP server.
After each edit run `onion check`. Before you finish run `onion test`.
When a result is wrong, look at the variables with `onion debug` instead of adding println.
```

<!-- en: 4c4c33ec92 -->
## Nhìn vào bên trong chương trình

Tác tử không thể bấm chuột trong trình gỡ lỗi. `debug` trả lời chỉ trong một lời gọi: nó chạy chương trình, ghi lại các biến ở nơi được yêu cầu rồi chạy tiếp.

| Câu hỏi | Đối số |
|---|---|
| Vì sao nó ném ngoại lệ? | `{"path": "cart.on"}` |
| Các giá trị ở đây là gì? | `{"path": "cart.on", "at": ["7 if sum > 100"]}` |
| Dòng nào làm kết quả sai? | `{"path": "cart.on", "trace": ["total"]}` |
| Vì sao bài kiểm thử này thất bại? | `{"tests": ["empty cart"], "at": ["cart.on:7"]}` |
| Nó bị treo ở đâu? | `{"path": "cart.on", "timeoutSeconds": 5}` |

Dòng lệnh cũng có chức năng này: [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).

<!-- en: a5489367f7 -->
## Ngôn ngữ trong một trang

Chương trình này chạy được ngay. Nó cho thấy những phần khác Java, Scala và Kotlin nhiều nhất.

```onion
import {
  java.time.LocalDate
  java.util.concurrent.ConcurrentHashMap as Table
}

// Values. Types are inferred; `var` can change.
val name: String = "Onion"
var count = 0
val big = 42L
val maybe: String? = System::getenv("HOME")       // `?`: may be null
val home = maybe ?: "/tmp"                        // a default instead of null
val length = maybe?.length()                      // null when maybe is null
println("#{name} has #{count + 1} user in #{home}, #{length}")

// Control flow: no parentheses around the condition. `if` and `match` are also expressions.
val size = if big > 10L { "large" } else if big > 5L { "medium" } else { "small" }
foreach i in 1..3 { count += i }
for var i: Int = 0; i < 3; i++ { if i == 1 { continue } }
while count > 0 { count -= 1 }

// Collections. A List and a Map read and write with [].
val xs = [3, 1, 2]
val ages = ["ann": 31, "bob": 25]
val none: Map[String, Int] = [:]
println(xs[0] + xs.size)
println(xs.map { x -> x * 2 }.filter { x -> x > 2 }.sorted())
foreach (person, age) in ages { println(person + " " + age) }
val table = new Table[String, Int]()

// Functions. The last expression is returned only from an expression body and a lambda.
def add(a: Int, b: Int = 1): Int = a + b
def sign(n: Int): String {
  if n < 0 { return "-" }
  return "+"
}
val twice: Int -> Int = x -> x * 2
println(add(b = 5, a = twice(2)) + sign(-1))

// Types. A member section starts with `public:` or `private:`; before it, members are private.
interface Greeter { def greet(who: String): String }
class Polite(val prefix: String) conforms Greeter {
  var used: Int = 0
public:
  def greet(who: String): String {
    used += 1
    return prefix + ", " + who
  }
  static def standard(): Polite = new Polite("Hello")
}
println(Polite::standard().greet("Ann"))

// Records have accessor methods. An enum with `case`s is a closed set of records.
record Point(x: Int, y: Int)
println(new Point(1, 2).copy(y = 9).y())
enum Shape {
  case Circle(radius: Double)
  case Square(side: Double)
}
def area(s: Shape): Double = s match {
  case Circle(r) => 3.14 * r * r
  case q: Square => q.side() * q.side()
}
def word(n: Int): String = n match {
  case 1 | 2 => "few"
  case _ => "many"
}
def kind(v: Object?): String = v match {
  case s: String if s.isEmpty() => "empty"
  case s: String => s
  case _ => "other"
}
println(area(new Circle(1.0)) + kind("text") + word(2))

// Errors.
try {
  println(Integer::parseInt("x"))
} catch e: NumberFormatException {
  println("not a number: " + e.getMessage())
} finally { println(LocalDate::of(2026, 1, 2)) }

// JSON, read into a typed value.
record User(name: String, tags: List[String]) { shape doc = json }
User::doc().parse("{\"name\": \"ann\", \"tags\": [\"a\"]}") match {
  case ok: Outcome.Ok => println(ok.value().name())
  case bad: Outcome.Bad => println(bad.defects())
}

// Files. The other modules are listed in reference/stdlib.
if Files::exists("data.csv") { println(file"data.csv".csvRows()) }
```

<!-- en: 24b4f64f7a -->
### Lỗi thường gặp

| Sai | Onion |
|---|---|
| `if (x > 0) { }`, `switch`, `x ? a : b` | `if x > 0 { }`, `x match { case ... => ... }`, `if x { a } else { b }` |
| `List<String>`, `int`, `String \| null` | `List[String]`, `Int`, `String?` |
| `Files.readText(p)`, `System.out` | `Files::readText(p)`, `System::out` |
| `(String) x`, `x as String.length()` | `(x as String).length()` |
| `x => x * 2` trong lambda | `x -> x * 2`; `=>` thuộc về `case` |
| `list.stream().map(f).collect(...)` | `list.map(f)` |
| `"$name"`, `"${name}"` | `"#{name}"` |
| `class A : B`, `implements I` | `class A extends B conforms I` |
| `A(int x) { }` làm hàm khởi tạo | `def this(x: Int) { }` |
| `point.x` trên một record | `point.x()` |
| `x ?? y` | `x ?: y` |
| `import java.util.*;` | `import { java.util.* }` |

<!-- en: e5c5a1cc5b -->
## Kiểm tra từ tác tử khác

`onion check --hook` đọc việc tác tử vừa làm, ở dạng JSON trên đầu vào chuẩn, và kiểm tra các tệp `.on` được nêu tên. Khi có lỗi, nó in lỗi ra lỗi chuẩn và thoát với `2`.

| Tác tử | Sự kiện mà nó đọc |
|---|---|
| Claude Code | `{"tool_input": {"file_path": "/work/cart.on"}}` |
| Codex | `{"cwd": "/work", "tool_input": {"command": "*** Update File: cart.on ..."}}` |

<!-- en: e0d1c58e29 -->
## Không dùng MCP

Dòng lệnh cho cùng các câu trả lời: [`onion check`](project-cli.md#onion-check) với `--format json`, [`onion explain`](project-cli.md#onion-explain) và [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).
