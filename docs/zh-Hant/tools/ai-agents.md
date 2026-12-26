<!-- en: 0adba3b5cc -->
# 搭配 AI 代理程式使用 Onion

Claude Code 或 Codex 之類的 AI 代理程式會從 Java、Scala 與 Kotlin 猜測 Onion，而且會猜錯。`onion mcp` 讓它改為詢問：它會檢查程式碼、查詢方法，並閱讀您所安裝版本的文件。

<!-- en: 8b91556a0a -->
## 設定

安裝比 0.170.0 更新的 Onion，再安裝您的代理程式所用的外掛：

| 代理程式 | 操作方式 |
|---|---|
| Claude Code | 先執行 `claude plugin marketplace add onion-lang/onion`，再執行 `claude plugin install onion@onion-lang` |
| Codex | 先執行 `codex plugin marketplace add onion-lang/onion`，再執行 `codex plugin add onion@onion-lang` |
| Antigravity | 先執行 `git clone --depth 1 https://github.com/onion-lang/onion`，再執行 `agy plugin install ./onion/plugins/onion` |
| 其他 | 以參數 `mcp` 啟動 `onion`，透過標準輸入與輸出通訊 |

外掛帶來：

| 部分 | 作用 | 適用 |
|---|---|---|
| 技能 | 以一頁教導這個語言，只在代理程式撰寫 Onion 時使用 | 三者皆可 |
| MCP 伺服器 | 下列工具 | 三者皆可 |
| 每次編輯後檢查 | 對專案執行 `onion check` 並將錯誤交給代理程式，它不必詢問就會修正 | Claude Code、Codex |
| 語言伺服器 | 前往定義、尋找參考 | Claude Code |

- **Codex 會詢問一次**是否信任這項檢查。請以 `/hooks` 檢視。
- 沒有錯誤時，**這項檢查什麼都不說**；對 `.on` 以外的檔案，它不會啟動任何東西。
- **不使用外掛時**，`claude mcp add onion -- onion mcp` 或 `codex mcp add onion -- onion mcp` 只會加入工具。

若要與專案的所有成員共用這些工具，請在專案最上層提交 `.mcp.json`：

```json
{
  "mcpServers": {
    "onion": { "command": "onion", "args": ["mcp"] }
  }
}
```

`onion` 必須在 `PATH` 中。否則請寫出完整路徑。

<!-- en: 5e963057cd -->
## 代理程式得到什麼

| 工具 | 作用 |
|---|---|
| `check` | 程式碼片段、檔案或整個專案的錯誤與警告。不執行任何東西 |
| `run` | 執行程式碼片段、腳本或專案；回傳結束代碼與輸出 |
| `test` | 執行專案的測試，或指定名稱的測試 |
| `debug` | 執行它並顯示變數：在例外處、在某一行，或在函式的每一行 |
| `members` | 型別的方法及其簽章，例如 `List[Int]` 的方法 |
| `docs` | 搜尋本文件並回傳能回答問題的部分。也能取得一頁或其中一節 |
| `explain` | 錯誤代碼的意義 |

- **相對路徑**從伺服器啟動時所在的目錄開始。
- **`run`、`test` 與 `debug` 會以您的權限執行程式碼。**代理程式通常會在呼叫前詢問。`onion mcp --read-only` 則不提供它們。
- **它們會自行停止：**60 秒後，或在代理程式指定的上限之後，最長 10 分鐘。每個串流的輸出會在 30,000 位元組處截斷。
- **`check` 可能會下載**專案或 `//> using dep` 行所指明的函式庫。

<!-- en: 6e2185b66c -->
## 給專案的指示

代理程式會先閱讀 `AGENTS.md` 或 `CLAUDE.md` 之類的檔案。幾行就足夠：

```markdown
This project is written in Onion. Before writing it, load the onion skill, or read
the page tools/ai-agents, section "The language on one page", with the `docs` tool of the onion MCP server.
After each edit run `onion check`. Before you finish run `onion test`.
When a result is wrong, look at the variables with `onion debug` instead of adding println.
```

<!-- en: 4c4c33ec92 -->
## 查看程式內部

代理程式無法在除錯器中點選操作。`debug` 改以一次呼叫回答：它執行程式，在指定的地方記下變數，然後繼續。

| 問題 | 引數 |
|---|---|
| 為什麼會擲出例外？ | `{"path": "cart.on"}` |
| 這裡的值是什麼？ | `{"path": "cart.on", "at": ["7 if sum > 100"]}` |
| 哪一行讓結果出錯？ | `{"path": "cart.on", "trace": ["total"]}` |
| 這個測試為什麼失敗？ | `{"tests": ["empty cart"], "at": ["cart.on:7"]}` |
| 它停在哪裡？ | `{"path": "cart.on", "timeoutSeconds": 5}` |

命令列也有相同的功能：[`onion debug`](../guide/debugging.md#see-the-variables-without-stepping)。

<!-- en: a5489367f7 -->
## 一頁看懂這個語言

這個程式可以直接執行。它展示與 Java、Scala 和 Kotlin 差異最大的部分。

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
### 常見錯誤

| 錯誤 | Onion |
|---|---|
| `if (x > 0) { }`, `switch`, `x ? a : b` | `if x > 0 { }`, `x match { case ... => ... }`, `if x { a } else { b }` |
| `List<String>`, `int`, `String \| null` | `List[String]`, `Int`, `String?` |
| `Files.readText(p)`, `System.out` | `Files::readText(p)`, `System::out` |
| `(String) x`, `x as String.length()` | `(x as String).length()` |
| lambda 中的 `x => x * 2` | `x -> x * 2`；`=>` 屬於 `case` |
| `list.stream().map(f).collect(...)` | `list.map(f)` |
| `"$name"`, `"${name}"` | `"#{name}"` |
| `class A : B`, `implements I` | `class A extends B conforms I` |
| 以 `A(int x) { }` 作為建構子 | `def this(x: Int) { }` |
| 對記錄使用 `point.x` | `point.x()` |
| `x ?? y` | `x ?: y` |
| `import java.util.*;` | `import { java.util.* }` |

<!-- en: e5c5a1cc5b -->
## 從其他代理程式進行檢查

`onion check --hook` 會從標準輸入以 JSON 讀取代理程式剛才所做的事，並檢查其中指明的 `.on` 檔案。有錯誤時，它會將錯誤印到標準錯誤，並以 `2` 結束。

| 代理程式 | 它讀取的事件 |
|---|---|
| Claude Code | `{"tool_input": {"file_path": "/work/cart.on"}}` |
| Codex | `{"cwd": "/work", "tool_input": {"command": "*** Update File: cart.on ..."}}` |

<!-- en: e0d1c58e29 -->
## 不使用 MCP

命令列也能給出相同的答案：帶有 `--format json` 的 [`onion check`](project-cli.md#onion-check)、[`onion explain`](project-cli.md#onion-explain) 與 [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping)。
