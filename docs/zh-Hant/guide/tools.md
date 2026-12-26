<!-- en: 46413d8519 -->
# 工具與能力

`tool` 是有邊界的函式：它預先說明自己可以對程式外的世界做什麼，而編譯器會要求它遵守。

```onion
tool ingest(src: String, dst: String): Int
  requires { read(src), write(dst) }
{
  val data = Files::readText(src)
  Files::writeText(dst, data)
  return 0
}
```

`requires` 子句列出*能力*：主體可以執行的效果，每一項都可以連結到作為對象的參數。如果主體，或它直接或間接呼叫的任何東西，執行了子句未宣告的效果，程式就無法編譯。

<!-- en: 4fc16c5691 -->
## 約定：處處推斷，只在邊界宣告

一般函式永遠不需要效果標註。編譯器會查看主體並彙整各個呼叫，推斷每個函式能做什麼（[效果參考](../reference/effects.md)說明了詞彙與分析方式）。您只在一個地方宣告效果，也就是 `tool` 的邊界，檢查則是將宣告與推斷結果比對：

```onion
def helper(msg: String): void {
  IO::println(msg)          // inferred: console — no annotation needed
}

tool speak(msg: String): Int
  requires { console }      // declared once, at the boundary
{
  helper(msg)               // covered: helper's inferred console is inside the clause
  return 0
}
```

沒有效果多型，一般簽章中沒有效果變數，也沒有處理器。這樣的節制是刻意的：目的在於程式邊緣一個可檢查的承諾，而不是遍及整個語言的效果系統。

<!-- en: 26be005acf -->
## 違反時的樣子

只宣告 `read` 卻執行寫入的工具無法編譯，診斷訊息會指出效果、被呼叫者，以及引入它的確切呼叫：

```
ingest.on:5:10: [E0077] tool `sneaky` performs `write` here (calling
onion.Files::writeText) but does not declare it. Add `write` to its
`requires { ... }` clause.
  5 |   Files::writeText(dst, data)
    |          ~~~~~~~~~~~~~~~~~~~~
```

反過來的檢查也同樣誠實。主體無法用到的能力是錯誤，而不是裝飾：宣稱 `net` 卻從不碰網路的工具屬於過度宣告，會得到 `E0078`。不在詞彙中的能力，或指定了工具所沒有的參數，則是 `E0079`。

<!-- en: 661ba159e6 -->
## `unknown` 必須承認，不能假裝不存在

效果表無法擔保的 Java 方法具有*未知*的效果，因為沒有任何表能涵蓋 JDK 加上 classpath 上的每個 jar。把未知視為禁止會斷送互通性，視為無害則會讓保證成為謊言。因此 `unknown` 和其他效果一樣會傳播，並且必須在邊界明確承認：

```onion
import { java.util.Random; }

tool roll(): Int
  requires { unknown }      // says out loud: this body calls code I cannot vouch for
{
  return new Random().nextInt()
}
```

沒有這個子句時，呼叫處會得到指出 `unknown` 的 `E0077`。有了它，工具的契約就是真實的：「這裡做了分析無法界定的事。」

<!-- en: e5539d9ba4 -->
## 工具在執行時的成本：零

效果在型別檢查時檢查，並在該處抹除。`tool` 編譯後的位元碼與等價函式完全相同；編譯器的測試會將兩者反組譯並逐一比較指令來確保這點。這個邊界是編譯時的承諾，不是執行時的沙箱：呼叫工具不花任何成本，執行時也不會阻止任何事。它所保證的範圍較窄，卻更實用：*能夠編譯的工具，不可能悄悄做出超過宣告的事*。

<!-- en: 3b0f24eeab -->
## 兩個值得知道的細節

閉包的效果算在*建立*它的函式上，而不是最後呼叫它的函式。如果工具建立了一個會列印的 Lambda，即使該 Lambda 只在別處呼叫，工具仍需要 `console`，因為檢查器總能看到的是建立處。

此外，`tool` 與 `requires` 是軟關鍵字：只有 `tool name(` 會開始宣告，只有 `requires {` 會開始子句，因此兩者在既有程式碼中仍可作為一般識別字使用。

<!-- en: 724fefb8fb -->
## 從宣告到命令列

頂層宣告了工具，且既沒有自己的 `main` 也沒有頂層陳述式的腳本，*就是*一個命令列程式。編譯器會從宣告產生一切。這裡的 `ingest` 還接受 `count: Int = 3` 與 `loud: Boolean = false`，並宣告 `console`：

```bash
$ onion ingest.on --contract
[{"tool":"ingest",
  "params":[{"name":"src","type":"String","role":"positional"},
            {"name":"dst","type":"String","role":"positional"},
            {"name":"count","type":"Int","role":"flag","default":"3"},
            {"name":"loud","type":"Boolean","role":"switch","default":"false"}],
  "returns":"Int",
  "capabilities":["read(src)","write(dst)","console"]}]

$ onion ingest.on --help
usage: ingest.on <src> <dst> [--count <Int>] [--loud]
  <src>                   String
  <dst>                   String
  --count <int>           Int (default: 3)
  --loud                  Boolean (default: false)
  requires: read(src), write(dst), console
  --plan                  show what a run would do, without doing it
  --contract              print the machine-readable contract
  --help, -h              show this help
```

契約是唯一的來源。`--contract` 會原樣印出契約供代理程式讀取；`--help`、旗標剖析、型別轉換與錯誤訊息都在執行時由它產生，對工具的具型別呼叫則在編譯時由同一份宣告產生。必要參數是位置引數，有預設值的參數成為 `--name` 旗標（`--count 5` 或 `--count=5`），預設值為 `Boolean` 的成為開關。camelCase 參數除了自己的名稱，也接受 kebab-case 旗標：`maxRows` 可以是 `--max-rows` 或 `--maxRows`，`--help` 顯示的是 kebab-case。兩個會共用旗標的參數（`parseURL` 與 `parseUrl`）是編譯錯誤（`E0093`）。命令列上未給出的預設值，會在語言中以原本的運算式求值，絕不會經過字串轉換。

`--help` 與旗標處理背後的剖析及型別轉換，是呼叫 `onion.Cli` 的產生程式碼。這是較低階的執行時模組，也可以直接使用，請參閱標準函式庫參考中的 [`Cli` 模組](../reference/stdlib.md#cli-module)。

不是字面值的預設值（例如 `= retries() + 1`）沒有契約可以引用的值，因此其項目帶有 `"defaultComputed":true`，而不是 `"default"` 鍵。`--help` 將它描述為 `(default: computed at call time)`；未設定而與這種參數相連的運算元，`--plan` 會回報為計算得出的預設值，既不捏造也不省略。這和 `--plan` 在其他地方遵循的誠實規則相同。

單獨的 `--` 會結束選項：其後的一切無論怎麼寫都是值，因此可以把以 `--` 開頭的引數交給工具。三個模式旗標（`--help`、`--contract`、`--plan`）互斥，同時給兩個是錯誤，而不會默默擇一。工具名稱必須各不相同（`E0082`），因為名稱是命令列唯一的選擇依據。

失敗以結束代碼表示，而不是 `System.exit`：缺少位置引數、值無法剖析為宣告的型別，或未知的選項，都會印出指明引數與預期型別的訊息，然後由 `main` 回傳 `1`。當腳本宣告多個工具時，第一個引數會以名稱選擇其中一個，就像子命令，契約中則每個工具各有一個項目。

工具的回傳型別決定它印出什麼，以及結束代碼：

| 回傳型別 | 結束代碼 | 輸出 |
|-------------|-----------|--------|
| `Int` | 回傳的值（作業系統只保留低 8 位元，因此 `256` 會以 `0` 結束） | 無 |
| `void` | `0` | 無 |
| 其他任何型別（`String`、`Long`、`Boolean`、記錄等） | `0` | 該值，在 stdout 上占一行 |

因此 `Int` 是狀態，不是答案：計數工具若寫 `return lines.size`，不會印出任何東西，並以非零結束，shell 或 CI 步驟會視為失敗。請自行印出答案並回傳 `0`：

```onion
tool count(path: String): Int requires { read(path), console } {
  println(Files::readLines(path).size)
  return 0
}
```

每個 `tool` 的每個參數都必須是可由 CLI 轉換的型別：`String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short`、`Byte`、enum，或由它們組成的 `List`，因為沒有通用的方法能從命令列字串剖析任意型別。參數為其他型別（例如記錄）的 `tool` 無法編譯，並會指出是哪個工具與參數，而不會默默編譯成一個從不呼叫它的腳本。

enum 參數接受其中一個常數的名稱，大小寫皆可：

```onion
enum Order { SIZE, NAME, AGE }

tool list(dir: String, order: Order = Order::SIZE) requires { console } {
  println(dir + " by " + order)
}
```

```bash
$ onion list.on src --order name
src by NAME
$ onion list.on src --order color
option `--order`: `color` is not a valid Order (SIZE, NAME, AGE).
```

該 enum 必須宣告在工具自己的模組中（任何檔案皆可），且其常數不能是 `case`。`--help` 會列出常數，契約則以 `"choices"` 列出。

`List` 可以接收多個值。沒有預設值時，它接收剩下的所有引數；有預設值時，它是可以重複的旗標：

```onion
tool lines(paths: List[String], skip: List[String] = []) requires { read(paths), console } {
  foreach p in paths {
    if p !in skip { println("#{p}: #{Files::readLines(p).size}") }
  }
}
```

```bash
$ onion lines.on a.txt b.txt c.txt --skip b.txt --skip c.txt
a.txt: 12
```

沒有預設值的清單必須是最後一個必要參數。它在契約中的項目除型別外還有 `"element":"String","repeated":true`。

`--help` 中的能力行與契約中的 `capabilities` 欄位並不是說明文件，而是上一節所述、經過檢查的宣告。契約所說工具可以做的事，就是編譯器已證明它無法超出的範圍。

<!-- en: b7656a8a2d -->
## `--plan`：不實際執行，只說明會做什麼

這就是檢查能力的回報。由於編譯器知道主體能做什麼，CLI 可以回報*某一次特定呼叫*會做什麼，也就是將宣告的效果代入實際的引數值，然後在不執行任何效果的情況下結束：

```bash
$ onion ingest.on access.log /backup/access.log --plan
plan: `ingest` would
  read    derived from src = access.log
  write   derived from dst = /backup/access.log
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

能力將效果繫結到*參數*，因此 `write derived from dst = …` 表示寫入經由 `dst`，而不是說執行時只會碰到該路徑，因為主體可以自由地用它組出 `dst + ".1"`。引數的剖析方式與實際執行完全相同：錯誤的值會讓計畫以同樣方式失敗；留用預設值的運算元則顯示契約中的預設值。誠實規則在兩個方向都很嚴格。環境性的效果（`console`、`clock`、`env`、`rand`）只列出名稱。分析無法連結到參數的運算元回報為 `(operand not statically known)`，絕不猜測。帶有 `unknown` 的主體也會明白說出來：

```
  unknown  — calls code the analysis cannot characterize; this plan is a lower bound
```

默默略去無法描述之處的計畫，比沒有計畫更糟。正因如此，這種試執行才*值得信任*，而不只是裝飾：由簽章產生 CLI 隨處可見，但由檢查過的效果產生計畫，則必須知道主體在做什麼。

<!-- en: 31469c8a36 -->
### 原始碼中寫明的運算元

單純的能力（`net`、`exec`、`env`、`read`、`write`）不連結到參數，但其運算元往往就以字面值寫在原始碼中：API 的主機、工具所呼叫的命令、所讀取的環境變數。`--plan` 會印出這些內容：

```bash
$ onion digest.on out/digest.md gh --plan
plan: `digest` would
  write   derived from out = out/digest.md
  exec    gh … list --repo onion-lang/onion --state all --search … --json number,…
  net     $SLACK_WEBHOOK_URL
  net     api.github.com
  env     SLACK_WEBHOOK_URL
  env     GITHUB_TOKEN
  clock
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

編譯器會從工具可到達的每個呼叫（它的主體、它建立的閉包，以及它遞移呼叫的程式自身方法）讀取：

| 效果 | 顯示的運算元 | 讀取來源 |
|--------|---------------|-----------|
| `net` | 主機（與連接埠） | `Http::get`/`post`/`put`/`delete`/`postJson`/`getResponse`/`postResponse`/`getBytes`/`download`/`request` 的 URL（經過建構步驟直到 `send()`）、`http"…"` 資源、`Net::connect` |
| `exec` | 命令，每個非字面值的引數以 `…` 表示 | `Proc::capture`/`run`/`exec` 的命令字詞，或 `captureIn`/`runIn`/`execIn` 中目錄之後的字詞 |
| `env` | 變數名稱 | `System::getenv("NAME")`, `Config::getEnv("NAME", …)` |
| `read`/`write` | 路徑 | `Files` 操作與 `download` 的路徑引數、`file"…"` 資源 |

下列情況的運算元視為已知：字串字面值；以字面值*開頭*的串接或插值（`"https://api.github.com/search?q=" + q`；只會從這種前綴讀取 URL 的主機，且字面值必須超過主機部分）；由前兩者賦值一次的區域 `val`；或 `System::getenv("NAME")`，會顯示為 `$NAME`（存放在環境變數中的 webhook URL 會印成 `net $SLACK_WEBHOOK_URL`）。URL 中的使用者資訊（`user:password@`）絕不會印出。每個運算元各占一行，並重複效果名稱，依找到呼叫的順序排列：先是工具自身的主體，再來是它呼叫的方法。

`exec` 行會顯示整個命令：字面值引數照原樣顯示，每個不是確切字面值的引數（參數、迴圈變數、`"updated:>=" + since`）以 `…` 代替，連續多個會合併為一個。因此 `Proc::capture("gh", kind, "list", "--repo", "onion-lang/onion")` 在計畫中是 `exec    gh … list --repo onion-lang/onion`，上面的 `digest.on` 就是這樣得到那一行的。超過 72 個字元的命令會截斷並以 `…` 結尾；含有空白或引號的引數以單引號顯示。從兩個呼叫處到達的相同命令只列出一次。

這份清單是**下限**。其他任何情況（參數、`var`、執行時計算的值、傳入輔助函式參數的字面值，因為不會追蹤引數進入被呼叫者）都不會猜測。當某個效果的呼叫處有分析無法讀取的運算元時，已知運算元之後會有同一效果的 `(operand not statically known)` 一行，因此部分清單絕不會被當成完整清單。在繫結到參數的能力（`write(out)`）之下，`derived from` 行不變；主體其他地方相同效果的字面值運算元會列在其下。

相同的事實也出現在 `--contract` 中：每個工具多一個鍵，只在有已知內容時出現；所有既有的鍵都保持原本的值與位置：

```json
"staticOperands":{"net":{"known":["$SLACK_WEBHOOK_URL","api.github.com"],"unresolved":false}}
```

當該效果至少有一個呼叫處的運算元無法由分析判定時，`unresolved` 為 `true`。`exec` 項目還帶有 `commands`，即每個呼叫處的完整引數向量，不是字面值的引數以 `null` 表示；`known` 仍是命令名稱的清單：

```json
"exec":{"known":["gh"],"unresolved":false,"commands":[["gh",null,"list","--repo","onion-lang/onion","--state","all","--search",null,"--json","number,title,author,url","--limit","100"]]}
```

<!-- en: 4687f1d1f8 -->
### 函式庫可以為自己的呼叫分類

對函式庫 jar 的呼叫是 `unknown`，除非另有說明，而函式庫自己就能說明。編譯 classpath 上的 jar（`-classpath`、`//> using dep` 指令、專案的 `[dependencies]`）可以在 `META-INF/onion/effect-table.txt` 附上效果表，格式與內建的表相同，每個效果還可以選擇性地加上固定的運算元：

```text
onion.llm.Llm#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#text=pure
```

當該 jar 在 classpath 上時，呼叫 `Llm::ask(...)` 的工具宣告 `requires { net, env, console }`，不需要 `unknown`；雖然腳本中既沒有寫主機也沒有寫變數，計畫仍會指出它們：

```bash
$ onion ask.on "What is Onion?" --plan
plan: `ask` would
  net     api.anthropic.com
  env     ANTHROPIC_API_KEY
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

固定的運算元也會加入 `--contract` 的 `staticOperands`，與從字面值讀到的並列。函式庫只能為類別檔位於自己 jar 中的類別分類（其他行會被忽略，並有警告 W0018）；對於 `onion.*` 與 `java.*` 類別，內建項目一律優先；兩個 jar 為同一個類別分類時，使用 classpath 上較前面的那一個；無法剖析的表會整份忽略，並以警告 W0017 指出 jar 與行號。完整的行語法與規則請見[效果參考](../reference/effects.md)。
