<!-- en: fa95b38a87 -->
# Shape

**Shape** mô tả cách văn bản và một giá trị có kiểu tương ứng với nhau. Bạn khai báo một lần; việc phân tích, in ra và báo lỗi đều bắt nguồn từ mô tả duy nhất đó.

<!-- en: 18daa864af -->
## `from re"…"` hay `shape`? {#from-re-or-shape}

Cả hai đều sinh bộ phân tích cho record từ biểu thức chính quy. Chúng khác nhau ở những gì bạn nhận được khi thất bại.

| Bạn cần | Hãy viết |
|---|---|
| một giá trị hoặc `null`; bỏ qua dòng sai | `record R(...) from re"…"` → `R::parse`, `R::parseAll` |
| lý do một dòng thất bại, hoặc `print` ngược lại | `record R(...) { shape name = re"…" }` → `R::name()` |
| nhiều định dạng cho một record | nhiều mệnh đề `shape` (`from` có thể đứng cạnh chúng) |

Tóm lại: dùng `from` khi chỉ quan tâm đến phần khớp; dùng `shape` khi quan tâm cả phần còn lại.

<!-- en: a750fa35e5 -->
## `derive!(Json, Yaml)` hay `shape doc = json`? {#derive-or-json-shape}

Cả hai đều chuyển record thành JSON và ngược lại. Chúng khác nhau ở phạm vi và những gì bạn nhận được khi thất bại.

|  | `derive!(Json, Yaml)` | `shape doc = json` |
|---|---|---|
| Thành phần | kiểu vô hướng, ngày tháng, enum, `T?` | kiểu vô hướng, ngày tháng, enum, `T?`, `List`, `Map`, record lồng nhau |
| Thất bại | `null` | `Outcome` với mọi khiếm khuyết và đường dẫn của chúng |
| Định dạng | JSON và YAML | JSON; cả `= yaml`, `= toml` |
| Lời gọi | `u.toJson()`, `User::fromJson(s)` | `Doc::doc().print(d)`, `Doc::doc().parse(s)` |
| Thêm | `toMap` / `fromMap` | `jsonSchema()`, các luật |

- **`derive!(Json, Yaml)`:** record phẳng, bạn muốn lời gọi một dòng, hoặc cần YAML.
- **`shape doc = json`:** record có list hoặc record lồng nhau, bạn phải nói rõ *vì sao* đầu vào thất bại, hoặc cần JSON Schema.

<!-- en: 8a2247b95e -->
## Vấn đề mà nó giải quyết

Đọc một dòng log vào record vốn luôn làm được:

```onion
record Access(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val rows = Access::parseAll(logText)
```

Chạy đoạn đó trên một nghìn dòng, trong đó năm dòng bị hỏng, và bạn nhận được 995 dòng. Năm dòng kia biến mất: không được đếm, không được báo, và không thể phân biệt với một tệp vốn chỉ có 995 dòng. `Access::parse` trả về `null` cho chúng, cũng là thứ nó trả về cho một dòng hoàn toàn không phải mục log truy cập.

<!-- en: f7052a78f6 -->
## Khai báo shape

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}
```

`shape name = ...` đặt tên cho ranh giới, nên một record có thể mang bao nhiêu tùy cần:

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
  shape tabbed = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
  shape doc    = json
}
```

`shape` là từ khóa mềm: vẫn dùng được làm định danh thông thường.

<!-- en: fadba0313c -->
## Đọc

`parse` trả về `Outcome`: một giá trị, hoặc **mọi** lý do vì sao không có giá trị.

```onion
val o = Access::common().parse(line)
if o.isOk() { println(o.get().path()) }
else        { println(o.describe()) }
```

Khiếm khuyết biết nó đến từ đâu và điều gì được mong đợi:

```onion
Access::common().parse("10.0.0.1 GET")
// ip: ... no. The whole line did not match:
//   expected "match of /(\S+) (\w+) (\S+) (\d+)/", found "10.0.0.1 GET"

Access::common().parse("10.0.0.1 GET /x 99999999999")
//   status: expected Int, found 99999999999      <- a broken field, not a non-match
```

Đó là sự phân biệt mà `from re"..."` không diễn tả được: nó trả về `null` cho cả hai.

<!-- en: 01a9d23661 -->
## Đọc nhiều dòng

```onion
val each = Access::common().eachLine(logText)

val rows    = Outcome::values(each)     // the 995 that read
val defects = Outcome::defects(each)    // the 5 that did not, with line numbers

foreach d: Defect in defects {
  println("line " + d.origin().line() + ": " + d.expected())
}
```

Hãy dùng `lines()` khi kết quả một phần là vô nghĩa: được tất cả hoặc không gì cả, và nó báo khiếm khuyết của mọi dòng sai cùng lúc.

<!-- en: 8c2aa9eb3d -->
## Ghi

Shape vừa phân tích vừa in ra, và hai chiều khớp với nhau:

```onion
val s = Access::common()
s.parse(s.print(row)).get() == row     // true
```

Không phải mẫu nào cũng in ra được. `\s+` làm dấu phân cách không có cách viết duy nhất (bao nhiêu khoảng trắng?), nên shape như vậy chỉ đọc được và nói rõ điều đó:

```onion
record Pt(x: Int, y: Int) {
  shape loose = re"(-?\d+)\s+(-?\d+)"
}

Pt::loose().canPrint()     // false
```

Đây là câu hỏi bạn có thể đặt ra, chứ không phải một phương thức âm thầm không tồn tại.

Một số shape in ra được nhưng vẫn từ chối một giá trị cụ thể, khi in nó sẽ phá vỡ vòng đi về. `lines()` và `sepBy(separator)` nối kết quả in của các phần tử bằng dấu phân tách (xuống dòng, hoặc văn bản phân cách), để khi đọc lại phân biệt được ranh giới thật với nội dung của phần tử. Nếu kết quả in của một phần tử đã chứa dấu đó, việc nối sẽ âm thầm tách nó thành một phần tử thừa giả. Thay vì in sai, cả hai ném `IllegalArgumentException` nêu chỉ mục của phần tử gây lỗi:

```onion
val intList: Shape[List[Int]] = intShape.sepBy(",")
intList.print(evilInts)   // throws: element at index 1 contains the separator, ...
```

`shape name = config` có cùng sự bảo vệ ở cấp trên: dòng `key = value` kéo dài đến cuối dòng, nên giá trị có văn bản chứa dấu xuống dòng cũng không biểu diễn được. `print` và `printLossless` ném ngoại lệ nêu trường gây lỗi, thay vì chèn vào một mục giả.

<!-- en: a0f46e4061 -->
## Tài liệu

Nêu tên định dạng thay cho mẫu thì sẽ đọc một tài liệu có cấu trúc, với tên thành phần làm khóa:

```onion
record Person(name: String, age: Int) {
  shape doc = json
}

Person::doc().parse("{\"age\": 30}")
//   name: expected String, found absent
```

Các định dạng được hỗ trợ là `json`, `yaml`, `toml` và `config`. Tên không nhận ra là lỗi biên dịch (E0076).

<!-- en: d1e2b8041e -->
### List, record lồng nhau và khóa vắng mặt

Shape `json`, `yaml` hoặc `toml` đọc cả cấu trúc, không chỉ kiểu vô hướng. Ngoài các kiểu vô hướng, thành phần của nó có thể là:

- `List[S]` với `S` là kiểu vô hướng: mảng JSON của kiểu đó
- `R`, một record tự khai báo shape json, yaml hoặc toml: đối tượng lồng nhau
- `List[R]` của record như vậy: mảng các đối tượng
- enum có các `case` và khai báo shape json: [một trong nhiều đối tượng](#one-of-several)
- enum không có `case`: tên của một hằng
- giá trị `java.time`, `BigDecimal`, `BigInteger`, `UUID` hoặc `URI`: [xem bên dưới](#dates-money-and-enums)
- `Map[String, T]` của bất kỳ kiểu nào ở trên: đối tượng có khóa tùy ý
- `T?` của bất kỳ kiểu nào ở trên: khóa có thể vắng mặt hoặc là `null`, khi đó thành phần là `null`

```onion
record Action(owner: String, task: String) {
  shape doc = json
}

record Summary(title: String, decisions: List[String], actions: List[Action], lead: Action?) {
  shape doc = json
public:
  static def nested(): Boolean
    ensures result
  {
    val v = new Summary("sync", ["ship"], [new Action("sato", "review")], null)
    return Summary::doc().parse(Summary::doc().print(v)).get() == v
  }
}
```

Record lồng nhau được đọc qua shape json **đầu tiên** theo thứ tự khai báo, hoặc shape yaml hay toml đầu tiên nếu không có shape json. Record có thể khai báo ở bất kỳ đâu, thậm chí chứa chính nó (`record Node(name: String, kids: List[Node])`).

Các thất bại vẫn được gom lại, và mỗi thất bại nêu toàn bộ đường dẫn tới nơi xảy ra. Phần tử sai không bao giờ che khuất các phần tử khác:

```onion
Summary::doc().parse("{\"title\": \"t\", \"decisions\": [\"a\", 3], \"actions\": [{\"owner\": \"o\"}, 5]}")
//   decisions[1]: expected String, found 3
//   actions[0].task: expected String, found absent
//   actions[1]: expected object, found 5
```

Shape `yaml` đọc tệp workflow hoặc compose theo cùng cách, shape `toml` đọc `Cargo.toml`, và khiếm khuyết nêu số dòng:

```onion
record Step(name: String?, uses: String?, run: String?) { shape doc = yaml }
record Job(steps: List[Step]) { shape doc = yaml }

val job = Job::doc().parse(Files::readText("job.yaml"))
job.defects().forEach { d -> println(d) }
// <input>:4: steps[1].run: expected String, found 5
```

<!-- en: 65ae96a76b -->
### Ngày tháng, tiền và enum

Những kiểu này không cần shape riêng:

```onion
import {
  java.math.BigDecimal
  java.time.LocalDate
}

enum State { DRAFT, SENT, PAID }

record Invoice(number: String, due: LocalDate, state: State, amounts: Map[String, BigDecimal]) {
  shape doc = json
}

val text = """{"number": "A-1", "due": "2026-01-31", "state": "SENT", "amounts": {"JPY": 1200, "USD": 19.99}}"""
val invoice = Invoice::doc().parse(text).get()
println(invoice.due().plusDays(30L))       // 2026-03-02
println(invoice.amounts()["USD"])          // 19.99

Invoice::doc().parse(text.replace("SENT", "sent")).defects().forEach { d -> println(d) }
// <input>:1: state: expected "DRAFT" or "SENT" or "PAID", found "sent"
```

| Thành phần | Trong tài liệu |
|---|---|
| `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime`, `Instant` | văn bản ISO 8601; trong TOML là kiểu ngày riêng của nó |
| `Duration` | `1h30m`, `2d 4h`, `1.5s`, `250ms`, hoặc văn bản ISO 8601 như `PT1H30M`. Được ghi ra theo ISO 8601 |
| `BigDecimal`, `BigInteger` | một số, đọc đủ mọi chữ số; văn bản chứa số cũng đọc được |
| một enum | tên của hằng, đúng chính xác |
| `UUID`, `URI` | văn bản |

<!-- en: 5c7ade45af -->
### Giá trị mặc định

Giá trị mặc định của thành phần được dùng khi khóa của nó vắng mặt, trong tài liệu `json`, `yaml`, `toml` hoặc `config`:

```onion
record Service(host: String, port: Int = 8080, note: String? = "none") {
  shape doc = json
}

println(Service::doc().parse("{\"host\": \"a\"}").get())
println(Service::doc().parse("{\"host\": \"a\", \"note\": null}").get())
// Service(host=a, port=8080, note=none)
// Service(host=a, port=8080, note=null)
```

- Khóa có mặt được đọc như thường lệ. Giá trị sai là khiếm khuyết, không quay về giá trị mặc định.
- `null` viết rõ được giữ nguyên với `T?`. Với thành phần khác, đó là khiếm khuyết.
- Giá trị mặc định có thể đọc thành phần đứng trước: `record Span(from: Int, to: Int = from + 1)`.
- `print` ghi mọi thành phần. `parseLossless` và `printLossless` của shape `config` không thêm dòng cho giá trị mặc định đã dùng. Shape `config` không ghi được `null` cho thành phần có giá trị mặc định, và ném `IllegalArgumentException`.
- Shape biểu thức chính quy và `derive!` không dùng giá trị mặc định.

<!-- en: c64a14effd -->
### Mỗi định dạng đọc được gì

Chỉ `json`, `yaml` và `toml` đọc danh sách, map và record lồng nhau. Shape biểu thức chính quy hoặc `config` đọc một giá trị cho mỗi thành phần: kiểu vô hướng, ngày tháng, enum, `BigDecimal`, `UUID`:

```onion
import { java.time.Instant }

enum Level { INFO, WARN, ERROR }
record Line(at: Instant, level: Level, text: String) from re"(\S+) (\w+) (.*)"

val line = Line::parse("2026-12-24T10:00:00Z WARN disk is full")
println(line?.level())                                        // WARN
println(Line::parse("2026-12-24T10:00:00Z LOUD disk"))        // null: no such Level
```

Vì mọi shape của một record đọc cùng các thành phần, record trộn chúng cũng vậy. E0061 nêu tên mệnh đề không đọc được thành phần đó.

Shape biểu thức chính quy hoặc `config` cũng nhận `T?` như các shape khác: khóa vắng mặt, hoặc nhóm bắt giữ không tham gia vào lần khớp, được đọc là `null` thay vì giá trị thế chỗ khác null mà một thành phần không cho phép null nhận khi bị thiếu (`""` với `String`). `derive!(Json, Yaml)` cũng nhận `T?`: khóa thiếu hoặc null của JSON được đọc là `null`, và thành phần `null` được ghi thành `null` thật của JSON/YAML, không phải bỏ khóa. Dù cách nào, khóa có mặt nhưng sai kiểu vẫn làm cả record thất bại.

<!-- en: c74b8c01ce -->
### Một trong nhiều loại {#one-of-several}

Enum có các `case` đọc một đối tượng thuộc một trong nhiều loại. Khóa `type` cho biết là loại nào:

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Left(number: Int)
  case Closed
}

Event::doc().parse(text) match {
  case Outcome.Ok(Renamed(title)) => println("now " + title)
  case Outcome.Ok(event) => println("something else: " + event)
  case Outcome.Bad(defects) => foreach d in defects { println(d) }
}
```

| Giá trị | Văn bản |
|---|---|
| `new Renamed("Plan")` | `{"type":"Renamed","title":"Plan"}` |
| `new Closed()` | `{"type":"Closed"}` |

- Mệnh đề đứng trước `case` đầu tiên.
- `type` lạ hoặc vắng mặt là khiếm khuyết tại `type`, kèm danh sách các case.
- JSON Schema là một `anyOf`, còn kiểu TypeScript là một union.

<!-- en: d62ad7f053 -->
### JSON Schema cho đầu ra có cấu trúc

Shape json có thể mô tả các tài liệu nó đọc dưới dạng JSON Schema, đúng dạng mà chế độ đầu ra có cấu trúc của LLM nhận. Khi đó record là mô tả duy nhất của câu trả lời, thay vì một record cộng với một schema viết tay phải giữ cho khớp:

```onion
Summary::doc().jsonSchema()
// {"type":"object",
//  "properties":{"title":{"type":"string"},
//                "decisions":{"type":"array","items":{"type":"string"}},
//                "actions":{"type":"array","items":{"type":"object", ... }},
//                "lead":{"anyOf":[{"type":"object", ... },{"type":"null"}]}},
//  "required":["title","decisions","actions"],
//  "additionalProperties":false}
```

Mọi đối tượng đều đóng (`additionalProperties: false`) và bắt buộc mọi thành phần không cho phép null và không có giá trị mặc định; thành phần có thể null chấp nhận `null`. Số nguyên thành `integer`, `Double`/`Float` thành `number`. Schema là văn bản JSON; `Json::parse` chuyển nó thành map để nhúng vào thân yêu cầu.

`hasJsonSchema()` cho biết shape có làm được việc này không: chỉ shape json làm được, còn `jsonSchema()` của mọi shape khác ném ngoại lệ thay vì mô tả tài liệu mà nó không đọc.

`describe(component, text)` gắn `"description"` cho một thành phần, tức phần hướng dẫn về trường mà schema viết tay thường có. Chất lượng đầu ra có cấu trúc phụ thuộc vào nó, và việc này không cần thay đổi ngôn ngữ:

```onion
val schema = Summary::doc()
  .describe("title", "a one-line summary of the decision")
  .describe("risk", "1 (low) to 5 (high)")
  .jsonSchema()
```

Nó trả về shape mới; việc phân tích và in ra không đổi, và các lời gọi nối được với nhau. Nó ném `UnsupportedOperationException` ở nơi `jsonSchema()` cũng ném, và `IllegalArgumentException` với tên thành phần mà shape không có.

<!-- en: 05c294239e -->
## Tệp và URL

```onion
val one  = file"person.json".read(Person::doc())
val many = file"access.log".eachLine(Access::common())
val api  = http"https://example.com/p".read(Person::doc())
```

Mọi khiếm khuyết đều mang đường dẫn hoặc URL, nên thất bại cho biết đó là tài nguyên *nào*. Tệp không đọc được cũng là khiếm khuyết, không phải ngoại lệ: ở ranh giới, đọc thứ có thể không tồn tại là chuyện bình thường.

Phương thức là `read`, không phải `as`: `as` là từ khóa ép kiểu.

<!-- en: c690ea02eb -->
## Shape không mất mát: L1 và L2

Mọi shape in ra được đều bảo đảm **L1**, luật vòng đi về: `parse(print(v)) == Ok(v)`. Luật ngược lại, **L2**, `print(parse(t)) == t`, nói chung là sai, vì những lý do bình thường: `"007"` là một `Int` hoàn toàn hợp lệ nhưng in ra thành `"7"`, và hai tài liệu chỉ khác khoảng trắng được phân tích như nhau. Shape thỏa cả L2 là shape **không mất mát**, và việc sửa rồi ghi lại được xây dựng trên tính chất đó.

`shape name = config` là shape không mất mát đầu tiên: tài liệu `key = value` có chú thích. `parseLossless` trả về giá trị cùng một `Residue`, tức mọi thứ shape không dùng đến: chú thích, dòng trống, thứ tự khóa, khoảng cách, khóa lạ và cách viết gốc của mỗi giá trị. `printLossless` ghép hai phần lại:

```onion
record Server(host: String, port: Int, debug: Boolean) {
  shape cfg = config
public:
  static def l2(): Boolean
    ensures result
  {
    val t = "# prod\nhost = h\nport = 007\ndebug = true\n"
    val r = Server::cfg().parseLossless(t).get()
    return Server::cfg().printLossless(r.value(), r.residue()) == t
  }
}
```

Điểm mấu chốt là vị từ `ensures result`: L2 không phải lời chú thích, nó được máy kiểm tra khi build, và shape không còn thỏa nó sẽ không biên dịch được. Việc sửa cũng đi qua cặp này: đổi một thành phần thì chỉ ô giá trị của nó được in lại; thành phần *không đổi* giữ cách viết gốc, nên `007` vẫn là `007` trừ khi chương trình thực sự đổi cổng.

Tính không mất mát là một lời khẳng định, không phải mặc định: `isLossless()` trả lời trung thực, shape có mất mát từ chối `parseLossless` thay vì giả vờ bằng một residue rỗng, và residue chỉ được chính shape tạo ra nó chấp nhận.

Giá trị `String` trong tệp config theo một quy tắc: văn bản trong dấu nháy kép được lấy nguyên văn, còn lại thì cắt khoảng trắng hai đầu. `print` chỉ đặt giá trị trong dấu nháy khi cần (có khoảng trắng ở đầu hoặc cuối, bắt đầu bằng `"`, hoặc chứa ` #`), nên vòng đi về L1 không bao giờ mất khoảng trắng nào:

| Trong tệp | Đọc thành |
|---|---|
| `name = "Alice"` | `Alice` |
| `name =   Alice  ` | `Alice` |
| `name = "  Alice  "` | `  Alice  ` |
| `name = Alice   # admin` | `Alice` |
| `name = "A #1"  # admin` | `A #1` |
| `name = a#b` | `a#b` |

Khoảng trắng theo sau bởi `#` mở đầu chú thích cuối dòng, ở mọi thành phần. Hãy đặt giá trị cần ` #` trong dấu nháy. Sửa qua `printLossless` giữ nguyên chú thích của dòng.

Bên trong dấu nháy, `\"` là dấu nháy và `\\` là dấu gạch chéo ngược; mọi dấu gạch chéo ngược khác giữ nguyên. Giá trị trong nháy không có `"` đóng, hoặc có `"` trần bên trong, là một `Defect` tại dòng đó.

<!-- en: 3c7a3189b5 -->
### Sửa tệp qua thấu kính

`Lossless` là một thấu kính (lens): `edit` tập trung việc cập nhật vào giá trị, `render` ghép lại văn bản thông qua residue. Nhờ `file"..."` đọc trung thực từng byte, việc "đổi một khóa trong config mà không phá hỏng nó", điều mọi trình sửa config tạm bợ đều làm sai, chỉ cần ba dòng; và khi nằm trong `tool`, việc ghi lại là một hiệu ứng được khai báo và kiểm tra:

```onion
val lens = file(path).readLossless(Server::cfg()).get()
val out  = lens.edit { v -> v.copy(port = 9090) }.render()
Files::writeText(path, out)
```

Sau đó `diff` cho thấy đúng một dòng thay đổi. Bản minh họa (`run/ConfigEditDemo.on`) chạy nó như một tool, nên `--plan` cho thấy việc đọc và ghi trước khi có gì xảy ra.

<!-- en: 6023207c41 -->
## Kiểm tra shape khi build

`static def` trả về `Boolean` và có ghi `ensures result` sẽ chạy lúc biên dịch, nên tính chất vòng đi về có thể được máy kiểm tra. Nếu có tham số, nó được kiểm tra bằng mẫu:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

Vị từ có kiểu tham số không sinh mẫu được là lỗi (E0113), không bị bỏ qua trong im lặng: kiểm tra không chạy thì không được trông giống kiểm tra đã đạt.

<!-- en: 13975a5aed -->
## Tự viết shape

Các cách sinh có sẵn (`re""`, `json`, `yaml`, `toml`, `config`) cố ý là một tập đóng; luật của chúng đi kèm theo. Với định dạng trình biên dịch chưa từng biết, như bản ghi độ rộng cố định, khung nhị phân hay giao thức riêng, hãy hiện thực trực tiếp `onion.Shape[T]`:

```onion
class FixedWidth conforms Shape[Person] {
public:
  def this {}
  def parse(text: String, origin: Origin): Outcome[Person] { ... }
  def canPrint(): Boolean = true
  def print(v: Person): String { ... }
  def describe(): String = "fixed-width Person"
}

def fixedWidthL1(): Boolean
  ensures result
{
  val s = new FixedWidth()
  val v = new Person("KOTA", 42)
  return s.parse(s.print(v)).get() == v
}
```

Các bộ kết hợp `eachLine`, `sepBy`, `xmap`, `orElse` có sẵn, và thất bại dùng cùng từ vựng `Outcome`/`Defect` như mọi shape có sẵn.

Bản build tự kiểm tra vòng đi về của shape bạn viết mà không cần yêu cầu. Nó sinh các giá trị mẫu và đòi `parse(print(v))` trả lại `v`:

- Giá trị không trở lại được là lỗi biên dịch (**E0114**), và thông báo hiện giá trị đó.
- Hãy ghi đè `printable(v)` khi shape chỉ in được một số giá trị.
- Kiểu giá trị không sinh mẫu được là cảnh báo W0022, còn shape có thực hiện I/O là W0023.
- Shape chỉ phân tích thì nói rõ bằng `canPrint(): false` và không bị kiểm tra.

Vị từ như `fixedWidthL1` thêm vào một giá trị do bạn chọn. Nếu sai thì là E0113.

<!-- en: 7b40655664 -->
## Khi nào nên dùng trực tiếp `Shapes`

`onion.Shapes` cung cấp đúng bốn cách dựng mà `shape name = ...` sinh ra, dưới dạng API thông thường, cho shape trên kiểu không do bạn khai báo:

- `Shapes::regex`: dạng `re"..."`
- `Shapes::json`: dạng `json`; bản nạp chồng năm đối số nhận các nhãn thành phần mở rộng (`List[Int]`, `Nested`, dấu `?` ở cuối) và một thunk shape lồng nhau cho mỗi thành phần
- `Shapes::yaml`: dạng `yaml`
- `Shapes::toml`: dạng `toml`
- `Shapes::config`: dạng `config`, không mất mát (`parseLossless`/`printLossless`) như `shape name = config`

<!-- en: 357ead54ab -->
## Xem thêm

- [Viết script](scripting.md): literal có tiền tố, `|>`, CLI tự động
- [Đặc tả ngôn ngữ](../reference/specification.md#records)
- `run/BrokenLogDemo.on`: tất cả trong một chương trình
