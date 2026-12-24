<!-- en: fa95b38a87 -->
# Shape

**shape** 描述文字與具型別的值如何對應。只要宣告一次，剖析、輸出與失敗的回報都來自這一份描述。

<!-- en: 18daa864af -->
## 該用 `from re"…"` 還是 `shape`？ {#from-re-or-shape}

兩者都會由正規表示式為記錄產生剖析器，差別在於失敗時您能得到什麼。

| 您需要 | 寫法 |
|---|---|
| 值或 `null`；略過不正確的行 | `record R(...) from re"…"` → `R::parse`, `R::parseAll` |
| 某一行失敗的原因，或以 `print` 寫回 | `record R(...) { shape name = re"…" }` → `R::name()` |
| 一個記錄對應多種格式 | 多個 `shape` 子句（`from` 可以並存） |

簡單來說：只在意符合的部分時用 `from`，也在意其餘部分時用 `shape`。

<!-- en: a750fa35e5 -->
## 該用 `derive!(Json, Yaml)` 還是 `shape doc = json`？ {#derive-or-json-shape}

兩者都能讓記錄與 JSON 互相轉換，差別在於能涵蓋的範圍，以及失敗時您能得到什麼。

|  | `derive!(Json, Yaml)` | `shape doc = json` |
|---|---|---|
| 組成部分 | 純量、日期、enum、`T?` | 純量、日期、enum、`T?`、`List`、`Map`、巢狀記錄 |
| 失敗 | `null` | `Outcome`，包含每一個缺陷及其路徑 |
| 格式 | JSON 與 YAML | JSON；另有 `= yaml`、`= toml` |
| 呼叫 | `u.toJson()`, `User::fromJson(s)` | `Doc::doc().print(d)`, `Doc::doc().parse(s)` |
| 附加功能 | `toMap` / `fromMap` | `jsonSchema()`、定律 |

- **`derive!(Json, Yaml)`：**記錄是平面結構、您想要一行就能呼叫，或需要 YAML。
- **`shape doc = json`：**記錄含有清單或巢狀記錄、必須說明輸入*為何*失敗，或需要 JSON Schema。

<!-- en: 8a2247b95e -->
## 它解決的問題

把一行日誌讀成記錄，一直都做得到：

```onion
record Access(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val rows = Access::parseAll(logText)
```

對一千行執行這段程式，若其中五行損毀，您會得到 995 列。另外五行就此消失：沒有計數、沒有回報，也無法和原本就只有 995 行的檔案區分。`Access::parse` 對這些行回傳 `null`，而對根本不是存取日誌的行，它同樣回傳 `null`。

<!-- en: f7052a78f6 -->
## 宣告 shape

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}
```

`shape name = ...` 為邊界命名，因此一個記錄需要幾個就能有幾個：

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
  shape tabbed = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
  shape doc    = json
}
```

`shape` 是軟關鍵字，仍可作為一般識別字使用。

<!-- en: fadba0313c -->
## 讀取

`parse` 回傳 `Outcome`：一個值，或者沒有值的**所有**原因。

```onion
val o = Access::common().parse(line)
if o.isOk() { println(o.get().path()) }
else        { println(o.describe()) }
```

缺陷知道自己來自何處，以及原本預期什麼：

```onion
Access::common().parse("10.0.0.1 GET")
// ip: ... no. The whole line did not match:
//   expected "match of /(\S+) (\w+) (\S+) (\d+)/", found "10.0.0.1 GET"

Access::common().parse("10.0.0.1 GET /x 99999999999")
//   status: expected Int, found 99999999999      <- a broken field, not a non-match
```

這正是 `from re"..."` 無法表達的區別：兩種情況它都回傳 `null`。

<!-- en: 01a9d23661 -->
## 讀取多行

```onion
val each = Access::common().eachLine(logText)

val rows    = Outcome::values(each)     // the 995 that read
val defects = Outcome::defects(each)    // the 5 that did not, with line numbers

foreach d: Defect in defects {
  println("line " + d.origin().line() + ": " + d.expected())
}
```

若部分結果沒有意義，請改用 `lines()`：它不是全部成功就是全部失敗，並會一併回報每一個錯誤行的缺陷。

<!-- en: 8c2aa9eb3d -->
## 寫出

shape 既能剖析也能輸出，而且兩者一致：

```onion
val s = Access::common()
s.parse(s.print(row)).get() == row     // true
```

並非每個模式都能輸出。以 `\s+` 作為分隔時沒有唯一的寫法（要幾個空格？），因此這樣的 shape 是唯讀的，並會如實說明：

```onion
record Pt(x: Int, y: Int) {
  shape loose = re"(-?\d+)\s+(-?\d+)"
}

Pt::loose().canPrint()     // false
```

這是您可以詢問的事，而不是某個方法默默地不存在。

有些 shape 能夠輸出，但當某個值輸出後會破壞往返轉換時，仍會拒絕該值。`lines()` 與 `sepBy(separator)` 以分隔符號（換行或指定的分隔文字）連接每個元素的輸出，讀回時才能分辨真正的邊界與元素自身的內容。如果某個元素的輸出已經含有該分隔符號，連接後就會默默多拆出一個假的元素。因此兩者都不會輸出錯誤的結果，而是擲出 `IllegalArgumentException`，並指出有問題的元素索引：

```onion
val intList: Shape[List[Int]] = intShape.sepBy(",")
intList.print(evilInts)   // throws: element at index 1 contains the separator, ...
```

`shape name = config` 在上一層也有同樣的保護：`key = value` 會一直延伸到行尾，因此文字含有換行的值同樣無法表示。`print` 與 `printLossless` 會擲出例外並指出有問題的欄位，而不會混入假的項目。

<!-- en: a0f46e4061 -->
## 文件

寫格式名稱而不寫模式，就會讀取結構化文件，並以組成部分的名稱作為鍵：

```onion
record Person(name: String, age: Int) {
  shape doc = json
}

Person::doc().parse("{\"age\": 30}")
//   name: expected String, found absent
```

支援的格式有 `json`、`yaml`、`toml` 與 `config`。無法辨識的名稱是編譯錯誤（E0076）。

<!-- en: d1e2b8041e -->
### 清單、巢狀記錄與不存在的鍵

`json`、`yaml` 或 `toml` shape 讀取的是結構，不只是純量。除了純量型別之外，組成部分還可以是：

- `List[S]`，其中 `S` 是純量：該純量的 JSON 陣列
- `R`，自己宣告了 json、yaml 或 toml shape 的記錄：巢狀物件
- 上述記錄的 `List[R]`：物件的陣列
- 帶有 `case` 並宣告 json shape 的 enum：[數種物件之一](#one-of-several)
- 沒有 `case` 的 enum：常數的名稱
- `java.time` 的值、`BigDecimal`、`BigInteger`、`UUID` 或 `URI`：[見下文](#dates-money-and-enums)
- 上述任一型別的 `Map[String, T]`：鍵可為任意名稱的物件
- 上述任一型別的 `T?`：鍵可以不存在或為 `null`，此時該組成部分為 `null`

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

巢狀記錄會透過它依宣告順序的**第一個** json shape 讀取；沒有 json shape 時，則使用第一個 yaml 或 toml shape。該記錄可以宣告在任何地方，甚至可以包含自己（`record Node(name: String, kids: List[Node])`）。

失敗仍會累積，且每個失敗都會指出發生位置的完整路徑。一個錯誤的元素絕不會掩蓋其他元素：

```onion
Summary::doc().parse("{\"title\": \"t\", \"decisions\": [\"a\", 3], \"actions\": [{\"owner\": \"o\"}, 5]}")
//   decisions[1]: expected String, found 3
//   actions[0].task: expected String, found absent
//   actions[1]: expected object, found 5
```

`yaml` shape 以同樣方式讀取 workflow 或 compose 檔案，`toml` shape 則讀取 `Cargo.toml`，缺陷會指出行號：

```onion
record Step(name: String?, uses: String?, run: String?) { shape doc = yaml }
record Job(steps: List[Step]) { shape doc = yaml }

val job = Job::doc().parse(Files::readText("job.yaml"))
job.defects().forEach { d -> println(d) }
// <input>:4: steps[1].run: expected String, found 5
```

<!-- en: 65ae96a76b -->
### 日期、金額與 enum

這些型別不需要自己的 shape：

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

| 組成部分 | 在文件中 |
|---|---|
| `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime`, `Instant` | ISO 8601 文字；在 TOML 中則是它自己的日期型別 |
| `Duration` | `1h30m`、`2d 4h`、`1.5s`、`250ms`，或 `PT1H30M` 這類 ISO 8601 文字。寫出時使用 ISO 8601 |
| `BigDecimal`, `BigInteger` | 數字，讀取時保留每一位；內含數字的文字也能讀取 |
| enum | 常數的名稱，必須完全一致 |
| `UUID`, `URI` | 文字 |

<!-- en: 5c7ade45af -->
### 預設值

在 `json`、`yaml`、`toml` 或 `config` 文件中，鍵不存在時會使用該組成部分的預設值：

```onion
record Service(host: String, port: Int = 8080, note: String? = "none") {
  shape doc = json
}

println(Service::doc().parse("{\"host\": \"a\"}").get())
println(Service::doc().parse("{\"host\": \"a\", \"note\": null}").get())
// Service(host=a, port=8080, note=none)
// Service(host=a, port=8080, note=null)
```

- 存在的鍵照常讀取。錯誤的值是缺陷，不會改用預設值。
- 對於 `T?`，明確寫出的 `null` 會保留。對於其他組成部分則是缺陷。
- 預設值可以讀取前面的組成部分：`record Span(from: Int, to: Int = from + 1)`。
- `print` 會寫出每一個組成部分。`config` shape 的 `parseLossless` 與 `printLossless` 不會為使用了預設值的項目新增一行。`config` shape 無法為有預設值的組成部分寫出 `null`，會擲出 `IllegalArgumentException`。
- 正規表示式 shape 與 `derive!` 不使用預設值。

<!-- en: c64a14effd -->
### 各種格式能讀取的內容

只有 `json`、`yaml` 與 `toml` 會讀取清單、map 與巢狀記錄。正規表示式或 `config` shape 為每個組成部分讀取一個值：純量、日期、enum、`BigDecimal`、`UUID`：

```onion
import { java.time.Instant }

enum Level { INFO, WARN, ERROR }
record Line(at: Instant, level: Level, text: String) from re"(\S+) (\w+) (.*)"

val line = Line::parse("2026-12-24T10:00:00Z WARN disk is full")
println(line?.level())                                        // WARN
println(Line::parse("2026-12-24T10:00:00Z LOUD disk"))        // null: no such Level
```

由於一個記錄的所有 shape 都讀取相同的組成部分，混用它們的記錄也有相同的限制。E0061 會指出無法讀取該組成部分的子句。

正規表示式或 `config` shape 和其他 shape 一樣接受 `T?`：不存在的鍵，或未參與比對的擷取群組，會讀成 `null`，而不是不可為 null 的組成部分缺少時所得到的非 null 代表值（`String` 為 `""`）。`derive!(Json, Yaml)` 也接受 `T?`：缺少的鍵或 JSON 的 null 會讀成 `null`，而 `null` 的組成部分會寫成真正的 JSON/YAML `null`，不會省略鍵。無論哪一種，存在但型別錯誤的鍵仍會讓整個記錄失敗。

<!-- en: c74b8c01ce -->
### 數種之一 {#one-of-several}

帶有 `case` 的 enum 會讀取屬於數種之一的物件，由鍵 `type` 說明是哪一種：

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

| 值 | 文字 |
|---|---|
| `new Renamed("Plan")` | `{"type":"Renamed","title":"Plan"}` |
| `new Closed()` | `{"type":"Closed"}` |

- 該子句寫在第一個 `case` 之前。
- `type` 未知或不存在時，會在 `type` 處產生缺陷，並列出所有 case。
- JSON Schema 是 `anyOf`，TypeScript 型別則是聯集。

<!-- en: d62ad7f053 -->
### 用於結構化輸出的 JSON Schema

json shape 可以用 JSON Schema 描述它所讀取的文件，這正是 LLM 結構化輸出模式所接受的形式。如此一來，記錄就是答案的唯一描述，不必另外手寫 schema 並設法與記錄保持一致：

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

每個物件都是封閉的（`additionalProperties: false`），並要求所有不可為 null 且沒有預設值的組成部分；可為 null 的組成部分則允許 `null`。整數成為 `integer`，`Double`/`Float` 成為 `number`。schema 是 JSON 文字；`Json::parse` 可將它轉為 map，以便嵌入請求主體。

`hasJsonSchema()` 會回答某個 shape 能否做到這件事。只有 json shape 可以；其他 shape 的 `jsonSchema()` 會擲出例外，而不會描述它不讀取的文件。

`describe(component, text)` 為一個組成部分加上 `"description"`，也就是手寫 schema 中的欄位說明。結構化輸出的品質取決於它，而這不需要改動語言：

```onion
val schema = Summary::doc()
  .describe("title", "a one-line summary of the decision")
  .describe("risk", "1 (low) to 5 (high)")
  .jsonSchema()
```

它回傳新的 shape；剖析與輸出不變，呼叫可以串接。在 `jsonSchema()` 會擲出例外的情況下，它擲出 `UnsupportedOperationException`；若 shape 沒有該名稱的組成部分，則擲出 `IllegalArgumentException`。

<!-- en: 05c294239e -->
## 檔案與 URL

```onion
val one  = file"person.json".read(Person::doc())
val many = file"access.log".eachLine(Access::common())
val api  = http"https://example.com/p".read(Person::doc())
```

每個缺陷都帶有路徑或 URL，因此失敗會指出是*哪個*資源。無法讀取的檔案同樣是缺陷，而不是例外：在邊界處，讀取可能不存在的東西是很平常的事。

方法名稱是 `read` 而不是 `as`，因為 `as` 是轉型的關鍵字。

<!-- en: c690ea02eb -->
## 無損 shape：L1 與 L2

每個能輸出的 shape 都保證 **L1**，也就是往返定律：`parse(print(v)) == Ok(v)`。反向的定律 **L2**，即 `print(parse(t)) == t`，一般來說並不成立，原因也很平常：`"007"` 是完全合格的 `Int`，但輸出時會是 `"7"`；兩份只有空白不同的文件，剖析結果也相同。同時滿足 L2 的 shape 是**無損**的，而「編輯後寫回」正是以無損為基礎。

`shape name = config` 是第一個無損 shape：帶有註解的 `key = value` 文件。`parseLossless` 會回傳值與一個 `Residue`，其中包含 shape 沒有取用的一切：註解、空行、鍵的順序、間距、未知的鍵，以及每個值原本的寫法。`printLossless` 再將兩者組合起來：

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

重點在於 `ensures result` 述詞：L2 不是註解，而是在建置時由機器檢查；不再滿足它的 shape 就無法編譯。編輯也使用同一對方法：更改一個組成部分，只有它的值會重新輸出；*未更改*的組成部分保留原本的寫法，因此除非程式真的改了連接埠，否則 `007` 仍是 `007`。

無損是一種宣稱，而不是預設：`isLossless()` 會如實回答；有損的 shape 會拒絕 `parseLossless`，而不是用空的 residue 假裝；residue 也只有產生它的 shape 才會接受。

config 檔案中的 `String` 值遵循一條規則：雙引號內的文字照原樣採用，其他文字則去除前後空白。`print` 只在需要時（前後有空白、以 `"` 開頭，或含有 ` #`）為值加上引號，因此 L1 往返絕不會遺失空格：

| 在檔案中 | 讀取結果 |
|---|---|
| `name = "Alice"` | `Alice` |
| `name =   Alice  ` | `Alice` |
| `name = "  Alice  "` | `  Alice  ` |
| `name = Alice   # admin` | `Alice` |
| `name = "A #1"  # admin` | `A #1` |
| `name = a#b` | `a#b` |

在任何組成部分中，空白後面接 `#` 都會開始行尾註解。需要 ` #` 的值請加上引號。透過 `printLossless` 編輯會保留該行的註解。

引號之內，`\"` 是引號，`\\` 是反斜線；其他反斜線照原樣保留。沒有結尾 `"` 的加引號值，或內部有未跳脫的 `"`，都是該行的 `Defect`。

<!-- en: 3c7a3189b5 -->
### 透過 lens 編輯檔案

`Lossless` 是一個 lens：`edit` 將更新集中在值上，`render` 再透過 residue 重組文字。由於 `file"..."` 會逐位元組忠實讀取，「更改 config 中的一個鍵而不破壞其餘內容」這件臨時編寫的編輯程式總是做錯的事，只需要三行；放在 `tool` 中時，寫回也是經過宣告與檢查的效果：

```onion
val lens = file(path).readLossless(Server::cfg()).get()
val out  = lens.edit { v -> v.copy(port = 9090) }.render()
Files::writeText(path, out)
```

之後執行 `diff`，只會顯示一行變更。範例程式（`run/ConfigEditDemo.on`）將它作為工具執行，因此 `--plan` 會在任何事發生之前顯示讀取與寫入。

<!-- en: 6023207c41 -->
## 在建置時檢查 shape

回傳 `Boolean` 並寫有 `ensures result` 的 `static def` 會在編譯時執行，因此可以由機器檢查往返性質。有參數時則以樣本檢查：

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

若述詞的參數型別無法產生樣本，就是錯誤（E0113），不會默默略過：沒有執行的檢查，絕不能看起來像通過的檢查。

<!-- en: 13975a5aed -->
## 撰寫自己的 shape

內建的產生方式（`re""`、`json`、`yaml`、`toml`、`config`）刻意是封閉的集合，它們的定律也隨之附上。對於編譯器從未聽過的格式，例如固定寬度的記錄、二進位分框或自訂的傳輸協定，請直接實作 `onion.Shape[T]`：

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

組合子 `eachLine`、`sepBy`、`xmap`、`orElse` 都自動可用，失敗也使用與內建 shape 相同的 `Outcome`/`Defect` 來表達。

您不必要求，建置就會檢查您撰寫的 shape 能否往返。它會產生樣本值，並要求 `parse(print(v))` 還原為 `v`：

- 無法還原的值是編譯錯誤（**E0114**），訊息會顯示該值。
- 若 shape 只能輸出部分的值，請覆寫 `printable(v)`。
- 無法產生樣本的值型別是警告 W0022，執行 I/O 的 shape 則是 W0023。
- 只能剖析的 shape 以 `canPrint(): false` 表明，並且不受檢查。

像 `fixedWidthL1` 這樣的述詞可加入您自選的值。結果為 false 時是 E0113。

<!-- en: 7b40655664 -->
## 何時直接使用 `Shapes`

`onion.Shapes` 以一般 API 的形式，提供與 `shape name = ...` 相同的四種建構方式，用於並非由您宣告的型別：

- `Shapes::regex`：`re"..."` 形式
- `Shapes::json`：`json` 形式；五個引數的多載可接受擴充的組成部分標記（`List[Int]`、`Nested`、結尾的 `?`），並為每個組成部分接受一個巢狀 shape 的 thunk
- `Shapes::yaml`：`yaml` 形式
- `Shapes::toml`：`toml` 形式
- `Shapes::config`：`config` 形式，和 `shape name = config` 一樣無損（`parseLossless`/`printLossless`）

<!-- en: 357ead54ab -->
## 另請參閱

- [撰寫腳本](scripting.md)：帶前綴的字面值、`|>`、自動 CLI
- [語言規格](../reference/specification.md#records)
- `run/BrokenLogDemo.on`：以一個程式展示全部內容
