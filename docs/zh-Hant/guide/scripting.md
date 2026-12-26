<!-- en: 592c9d6056 -->
# 撰寫腳本

當 shell 腳本大到 bash 難以應付時，Onion 就是用來取代它的。本頁從頭到尾介紹撰寫腳本的工具。

<!-- en: 275a0da261 -->
## 執行腳本

```bash
onion script.on arg1 arg2     # compile in memory and run
onion --watch script.on       # rerun on every save
onion repl                    # interactive REPL
```

腳本可以使用 shebang：

```onion
#!/usr/bin/env onion
println("hello")
```

頂層陳述式會依序執行，`args` 存放命令列引數。編譯錯誤會以非零狀態結束。

<!-- en: fa4e5194d6 -->
## 命令列引數

```onion
val opts = Args::parse(args)

if opts.flag("verbose") { ... }          // --verbose (-v is flag("v"))
val out = opts.option("output", "a.txt") // --output=x or --output x
val n = opts.intOption("count", 1)       // numeric with default
val files = opts.positional()            // everything else
```

請在 `positional()` **之前**詢問 `flag(..)` 與 `option(..)`。`--verbose a.txt` 可能是旗標加檔案，也可能是帶值的選項，剖析器要等您詢問時才決定。如果只問了 `flag("verbose")`，`a.txt` 就會回到 `positional()`。若先讀 `positional()`，`a.txt` 還不在裡面。

<!-- en: c64dc96ceb -->
## 執行外部命令

```onion
val branch = Proc::run("git", "branch", "--show-current")  // capture stdout, throw on failure

val r = Proc::capture("sh", "-c", "ls missing")            // never throws
if r.failed() { println(r.stderr()) }

val code = Proc::exec("make", "build")                     // inherit console, exit status
```

`Proc::runIn(dir, ...)` 系列可以指定工作目錄。`Proc::command("make").eachLine { l -> ... }` 會在輸出到達時逐行交給您，`Proc::command("node", "api.js").start()` 則讓命令[與腳本同時執行](../reference/stdlib.md#proc-module)。

<!-- en: 5c0426ca91 -->
## 提問、顏色與進度

```onion
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }
if Terminal::confirm("Start on #{port}?", true) { println(Terminal::green("started")) }
Terminal::progress("Copying", Files::glob(".", "*.txt")) { f -> Files::copy(f, f + ".bak") }
```

它們在管線和 CI 中也能正常運作：沒有顏色，沒有進度列，帶有預設答案的問題會直接採用該答案。請參閱 [Terminal 模組](../reference/stdlib.md#terminal-module)。

<!-- en: fcc4af613c -->
## 檔案與 glob

```onion
val text = Files::readText("config.txt")
Files::writeText("out.txt", text.toUpperCase())

foreach f: String in Files::glob(".", "*.on") {
  println(f)
}
Files::glob("src", "**/*.java")    // recursive
```

<!-- en: 74f8e50199 -->
## JSON 與 HTTP

```onion
val body = Http::get("https://api.github.com/repos/onion-lang/onion")
val v = Json::value(body)
println(v["name"].asString() + " stars=" + v["stargazers_count"].asInt())
```

`Json::value` 回傳可以逐層存取的值：以索引進入物件與陣列，再用 `asString` / `asInt` / `asDouble` / `asBoolean` 轉換；路徑不存在時，`isNull()` 會告訴您，而不會擲出例外。

<!-- en: ebf03e4cff -->
## 帶前綴的字面值

`re"..."` / `file"..."` / `http"..."` 是原始字串字面值（反斜線原樣保留，不必寫成 `\\d`），會展開為 `re(...)`、`file(...)`、`http(...)` 呼叫：

```onion
val p    = re"\d+-\d+"                        // compiled Pattern
val rows = file"data.csv".csvRows()           // read + RFC 4180 parse, header-mapped
val text = file"notes.txt".text()             // also: lines() / json() / write() / append()
val body = http"https://api.example.com".get() // also: getJson() / post() / postJson()
```

字面值與函式形式等價，因此動態的值只要用 `file(path)` 即可。

前綴不限於 `re`/`file`/`http`：**任何識別字**後面緊接原始字串，都是會展開為 `prefix("...")` 的字面值。因此只要定義同名的函式，就能建立自己的前綴，不需要其他機制：

```onion
def sql(query: String): String = "[SQL] " + query.trim()
def money(raw: String): Double = Double::parseDouble(raw.substring(1))

sql"SELECT * FROM users WHERE id = 5"   // -> sql("SELECT ...")
money"$19.99"                            // -> money("$19.99") -> 19.99
```

識別字必須緊貼引號（`prefix"..."`）；若有空格（`prefix "..."`），就只是一般識別字後面接著字串。保留關鍵字後面緊接字串時不受影響：`return"x"` 仍是 `return "x"`，不是帶前綴的呼叫。未定義的前綴是一般的「找不到方法」錯誤，不是詞法錯誤。

<!-- en: d2171cc26b -->
## 附帶模式的記錄

為記錄附上正規表示式，就會依其形狀產生具型別的剖析器，擷取群組會轉換為各組成部分的型別：

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val hits = Access::parseAll(file"access.log".text())   // List[Access], bad lines skipped
val one  = Access::parse(line)                          // Access? (null on no match)
```

若想知道某一行為何失敗，而不只是得到 `null`，請使用 `shape` 子句。shape 指南中有一張表說明[該用哪一種](shapes.md#from-re-or-shape)。

<!-- en: 6014fea5de -->
## 以 `derive!` 產生序列化

`derive!(Json)` / `derive!(Yaml)` 會依記錄的形狀產生格式的雙向轉換，不必手寫序列化程式。`derive!` 是巨集（`!` 表示在使用處展開），不是型別類別。以 `u.toJson()` 寫出，以 `User::fromJson(s)` 讀入。

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

u.toJson()                   // {"name":"ko","age":3}
val a = User::fromJson(s)    // User?  (null on bad input)
u.toYaml()                   // name: ko\nage: 3
val b = User::fromYaml(s)    // User?
```

所有格式共用同一個 `toMap` / `fromMap` 核心，因此新增格式只需要一個在共用 `Map` 上提供 `parse` / `stringify` 的標準函式庫型別，巨集不必更動。同一個記錄可以同時有 `derive!(...)` 與 `from re"..."` 子句。支援的組成部分型別是純量 String / Int / Long / Double / Float / Boolean / Short / Byte、enum、`java.time` 的值、`BigDecimal`、`BigInteger`、`UUID`、`URI`，以及它們的 `T?`；清單或巢狀記錄是編譯錯誤（E0062）。未知的標記是 E0063。

<!-- en: 57c99ab3eb -->
## 建置時執行的檢查

對於回傳 `Boolean` 且寫有 `ensures result` 的 `static def`，編譯器每次建置腳本時都會執行它。規格就寫在程式碼旁邊，而不是在另外的測試中：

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

- **沒有參數：**方法必須回傳 `true`。
- **有參數：**編譯器會產生樣本值，方法對所有樣本都必須回傳 `true`。`roundtrip` 檢查 `parse` 能讀回 `format` 寫出的內容。
- **檢查失敗**是編譯錯誤（E0113）。訊息會顯示導致失敗的值。
- **無法產生樣本的參數型別**同樣是 E0113，不會默默略過。

<!-- en: 3ba22ea000 -->
## 管線運算子

`e |> f` 會呼叫 `f(e)`；`e |> f(a)` 會把 `e` 放進第一個引數。`|>` 前的換行會延續管線：

```onion
file"access.log".lines()
  .map { l -> classify(l) }
  .groupBy { c -> c }
  .mapValues { xs -> xs.size }
  |> println
```

<!-- en: 12f5a57859 -->
## 自動 CLI

參數帶有型別的頂層 `main` 會自動產生整個命令列介面：必要參數是位置引數，有預設值的參數成為 `--name` 旗標（預設值為 `Boolean` 的成為開關），發生錯誤時會產生用法說明：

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

旗標接受 `--name value` 與 `--name=value` 兩種寫法；`--help`（或 `-h`）會印出產生的用法並結束。camelCase 參數也可以寫成 kebab-case 旗標：`def main(makeSample: Boolean = false)` 接受 `--make-sample`（顯示在用法中）與 `--makeSample`。

`List` 可以接收多個值。沒有預設值時，它收集剩下的引數；有預設值時，它是可以重複的旗標：

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void {
  println("#{files.size} files, tags #{tags}, depth #{depth}")
}
```

```console
$ onion index.on a.md b.md --tags x --tags y
2 files, tags [x, y], depth 3
```

`main` 回傳的 `Int` 就是結束代碼，因此 shell 或 CI 作業可以得知失敗：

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
## 整合起來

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
