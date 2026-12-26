<!-- en: 8520e57242 -->
# LLM 擴充函式庫（`onion-llm`）

`onion-llm` 是 Onion 的第一個*擴充函式庫*（battery）：它是選用的，以自己的 Maven 成品發佈，放在 `onion.jar` 旁邊，而不是裡面。它透過 Anthropic Messages API 呼叫 Claude，並用已經在讀取你的 JSON 檔案的同一個 `Shape`，把回答讀成具有型別的記錄：

```onion
//> using dep "org.onion-lang:onion-llm:<version>"
import { onion.llm.Llm; onion.llm.LlmError }

record Action(owner: String, task: String) { shape doc = json }
record Summary(title: String, actions: List[Action], risk: Int?) { shape doc = json }

val claude = Llm::claude().effort("low").system("You summarize meetings.")
val r: Result[Summary, LlmError] = claude.ask(Summary::doc(), "Summarize: " + notes)
r match {
  case ok: Result.Ok => println(ok.value().title())
  case err: Result.Err =>
    err.error() match {
      case e: LlmError.Refusal => println("declined: " + e.category())
      case e: LlmError.Invalid => foreach d: Defect in e.defects() { println(d.describe()) }
      case e: LlmError.Truncated => println("output cut at max_tokens")
      case e: LlmError.Api => println("api " + e.status() + ": " + e.message())
      case e: LlmError.Transport => println("network: " + e.message())
    }
}

val t: Result[String, LlmError] = claude.text("Say hi in Japanese")
```

記錄就是回答的唯一描述。`Summary::doc().jsonSchema()` 會作為結構化輸出的格式送出，所以模型會被限制在那個形狀內；`Summary::doc().parse(...)` 則讀取回覆，所以仍然不符合的部分會以缺陷的形式傳回，並附上 `actions[1].owner` 這樣的路徑，而不是例外。

<!-- en: 7f2ba5e6dd -->
## 安裝

發行版本以 `org.onion-lang:onion-llm` 發佈到 Maven Central，版本與 Onion 本身相同。腳本只需要 `//> using dep` 那一行（請參閱[腳本執行器](../tools/script-runner.md)）：

```onion
//> using dep "org.onion-lang:onion-llm:<version>"
```

專案則列在 `onion.toml` 中：

```toml
[dependencies]
"org.onion-lang:onion-llm" = "<version>"
```

| | |
|---|---|
| 座標 | `org.onion-lang:onion-llm:<version>` |
| 套件 | `onion.llm` (`Llm`, `Claude`, `LlmError`) |
| 相依於 | `com.anthropic:anthropic-java` 2.68.0（官方 Java SDK） |
| Onion 執行階段 | `org.onion-lang:onion`，`provided`：腳本本來就搭配 `onion.jar` 執行，所以擴充函式庫不會帶來第二份 |

Onion 執行階段刻意設為 `provided`。`//> using dep` 和 `[dependencies]` 會把所有間接相依的套件放到類別路徑上，所以一般的相依關係會在執行腳本的編譯器旁邊，再載入第二個編譯器（以及它的 ASM、JLine 和 LSP4J），而且版本可能不同。直接使用這個擴充函式庫的 Java 或 Kotlin 程式，要自行宣告相同版本的 `org.onion-lang:onion`。

<!-- en: 7ed3376294 -->
### 尚未發行的建置

要試用尚未發行的擴充函式庫，請從 Onion 的原始碼建立 Maven 儲存庫：

```bash
./build.on maven --version 0.135.0-local
```

這也會執行擴充函式庫的測試。儲存庫位於原始碼目錄中的 `target/standalone/maven`，只包含你指定的版本。

接著在相依套件旁邊，以絕對的 `file:` URL 指定那個儲存庫。在腳本中使用 `//> using repository`，在 `onion.toml` 中使用 `[[repositories]]`：

```onion
//> using dep "org.onion-lang:onion-llm:0.135.0-local"
//> using repository "file:///home/you/onion/target/standalone/maven"
```

```toml
[dependencies]
"org.onion-lang:onion-llm" = "0.135.0-local"

[[repositories]]
url = "file:///home/you/onion/target/standalone/maven"
```

在 Windows 上，URL 的樣子是 `file:///C:/Users/you/onion/target/standalone/maven`。

`onion.jar` 本身不會改變：擴充函式庫和 SDK 只會出現在要求它們的腳本和專案的類別路徑上。

<!-- en: 3ce6432584 -->
## API

`Llm::claude()` 傳回一個 `Claude`：對用戶端的不可變描述。每個建構步驟都會傳回新的 `Claude`，並讓接收者維持原樣，所以可以共用一個基本的用戶端，再各自調整。建構過程沒有效果；只有 `ask` 和 `text` 會呼叫 API。

| 方法 | 意思 |
|---|---|
| `Llm::claude()` | 下面的預設值 |
| `Llm::claude(model)` | 使用另一個模型，其餘為預設值 |
| `.model(id)` | 模型的 id，例如 `"claude-sonnet-5-5"` |
| `.effort(level)` | `output_config.effort`: `"low"`, `"medium"`, `"high"`, `"xhigh"`, `"max"` |
| `.maxTokens(n)` | `max_tokens`，輸出的上限 |
| `.system(text)` | 系統提示（`null` 會移除它） |
| `.fallbacks(on)` | 伺服器端的拒絕後備，預設開啟 |
| `.baseUrl(url)` | 把請求送到別處：閘道、代理伺服器、測試用的本機假伺服器 |
| `.apiKey(key)` | 使用這個金鑰，而不是從環境中尋找 |
| `.ask(shape, prompt)` | `Result[T, LlmError]`：透過 `json` shape 讀取的回答 |
| `.text(prompt)` | `Result[String, LlmError]`：自由文字的回答 |

建構步驟收到不正確的值時（`effort("extreme")`、`maxTokens(0)`、相對的 `baseUrl`），會在寫下它的地方拋出 `IllegalArgumentException`。把沒有 JSON Schema 的 shape 傳給 `ask` 時也一樣：只有 `shape name = json` 的 shape 才有（`Shape.hasJsonSchema()`），傳入正規表示式或 config 的 shape 是程式設計上的錯誤，不是要從回應中才發現的事。這些規則與 `Http::request` 的建構器相同。

<!-- en: bd992bc019 -->
### 預設值

| 設定 | 預設值 | 變更方式 |
|---|---|---|
| 模型 | `claude-opus-5-5` | `.model(...)` |
| 投入程度 | `"medium"` | `.effort(...)` |
| `max_tokens` | 16000 | `.maxTokens(...)` |
| 拒絕後備 | **開啟**：`fallbacks: "default"`，並附上 `server-side-fallback-2026-07-01` beta 標頭 | `.fallbacks(false)` |
| 憑證 | `ANTHROPIC_API_KEY`，或 `ant auth login` 的設定檔 | `.apiKey(...)` |
| 重試 | 由 SDK 決定：對 429、5xx 和連線失敗重試 2 次，並逐漸拉長等待時間 | — |

拒絕後備預設是開啟的。安全分類器拒絕請求時，API 不會把拒絕傳回給你，而是在伺服器端以 Anthropic 為那種拒絕類別所建議的後備模型重新執行。只有在鏈中的每個模型都拒絕時，你才會看到 `LlmError.Refusal`。`.fallbacks(false)` 既不送出 `fallbacks` 欄位，也不送出 beta 標頭，所以被拒絕的請求會直接以拒絕的形式傳回。

這個擴充函式庫絕不會送出 `thinking` 參數。Claude Opus 5.5 總是會思考，並且會以 400 拒絕 `thinking: {type: "disabled"}` 和權杖預算兩者。要控制的是投入程度：程度越低，思考越少。請求不使用串流。

憑證的解析方式與 SDK 的 `fromEnv()` 相同：先找 `ANTHROPIC_API_KEY`（或 `ANTHROPIC_AUTH_TOKEN`），再找 `ant auth login` 的設定檔。`ANTHROPIC_BASE_URL` 會被採用，而 `.baseUrl(...)` 會覆寫它。完全沒有憑證時，請求仍會在未驗證的情況下送出，並以 `LlmError.Api` 401 `authentication_error` 傳回。

<!-- en: f4a5c69ac9 -->
### 如何讀取回應

每次呼叫都會依固定的順序檢查回應：

1. `stop_reason: "refusal"` 會成為 `LlmError.Refusal`，API 有提供時會附上 `stop_details` 的類別和說明。拒絕是 HTTP 200，所以會在讀取任何內容之前先檢查。
2. `stop_reason: "max_tokens"`（或 `"model_context_window_exceeded"`）會成為 `LlmError.Truncated`，並保留部分文字。
3. 否則，回答就是回應中文字區塊的文字；思考區塊會被略過。`text` 直接傳回它。`ask` 用 `shape.parse` 讀取它，而 `Outcome.Bad` 會成為 `LlmError.Invalid`，包含每個缺陷和原始文字。

<!-- en: 411b743897 -->
## 錯誤

`LlmError` 是密封介面，裡面巢狀包含五個記錄。模式以點號指名巢狀型別，而對密封型別的 `match` 會檢查是否窮盡。所以本頁開頭的 `match` 不需要 `case _`，漏掉一個情況就是編譯錯誤（E0042）。

| 情況 | 組成部分 | 何時 |
|---|---|---|
| `LlmError.Transport` | `message()`, `cause()` | 沒有 HTTP 回應：連線失敗或中斷、回應無法讀取，或設定的憑證來源無法解析 |
| `LlmError.Api` | `status()`, `errorType()`, `message()`, `retryable()` | API 以錯誤狀態回應。`errorType()` 是 API 的錯誤類型（`"invalid_request_error"`、`"rate_limit_error"`、`"overloaded_error"`……）。`retryable()` 對 429 和 5xx 為 true；SDK 已經重試過它們了 |
| `LlmError.Refusal` | `category()`, `explanation()` | `stop_reason: "refusal"`。兩個組成部分都可能是 null |
| `LlmError.Truncated` | `stopReason()`, `partialText()` | 輸出達到 `max_tokens`：請提高 `.maxTokens(...)` |
| `LlmError.Invalid` | `defects()`, `rawText()` | 回答無法讀成那個 shape |

每個情況也都有 `describe()`，用一行說明它。

API 錯誤的類型是 `errorType()`，不是 `type()`：`type` 在 Onion 中是保留字，所以 `e.type()` 無法剖析。

錯誤是值：`ask` 和 `text` 以 `Err` 傳回錯誤，絕不拋出。例外只有上面所說的程式設計錯誤（`IllegalArgumentException`），以及被中斷的執行緒。

<!-- en: 90ba1f8fa3 -->
## 效果與 `--plan`

擴充函式庫的 jar 在 `META-INF/onion/effect-table.txt` 附有效果表：

```
onion.llm.Llm#*=pure
onion.llm.Claude#*=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Claude#text=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.LlmError#*=pure
```

建立用戶端是 `pure`。`ask` 和 `text` 是 `net`（到 `api.anthropic.com`）和 `env`（它們會讀取 `ANTHROPIC_API_KEY`）。錯誤值是 `pure`。

編譯器會從類別路徑上的 jar 讀取這張表（請參閱[效果參考](../reference/effects.md)）。所以呼叫 Claude 的 `tool` 要宣告真正的效果，漏掉 `net` 或 `env` 就是錯誤（E0077）：

```onion
tool summarize(notes: String, out: String): Int
  requires { read(notes), write(out), net, env, console } {
  Llm::claude().ask(Summary::doc(), Files::readText(notes)) match {
    case Result.Ok(s) => Files::writeText(out, s.title()); return 0
    case Result.Err(e) => println(e.describe()); return 1
  }
}
```

`--plan` 會顯示 tool 會接觸到什麼，而不呼叫 API：

```
$ onion summarize.on --plan notes.txt summary.txt
plan: `summarize` would
  read    derived from notes = notes.txt
  write   derived from out = summary.txt
  net     api.anthropic.com
  env     ANTHROPIC_API_KEY
  console
```

<!-- en: 43b81c73e9 -->
## 不用 API 金鑰進行測試

把用戶端指向一個像 Messages API 那樣回應的本機伺服器。`baseUrl` 和 `apiKey` 就是為此而設。絕不應該連上網路的測試，可以啟動 `onion.Server`，提供預先準備的回應，之後再停止它：

```onion
import { onion.llm.Llm; onion.llm.Claude; onion.llm.LlmError }

def summarizeAgainst(fixture: String): Result[Summary, LlmError] {
  val body = Files::readText("tests/fixtures/" + fixture)
  val server = Server::start("127.0.0.1", 0).handleAll { req ->
    Server::status(200, body).withHeader("Content-Type", "application/json")
  }
  try {
    val claude: Claude = Llm::claude().baseUrl("http://127.0.0.1:" + server.port()).apiKey("test-key")
    return claude.ask(Summary::doc(), "notes")
  } finally {
    server.stop()
  }
}
```

預先準備的回應與 Messages API 的形狀相同：`content` 先是思考區塊，再是文字區塊，另外還有 `stop_reason`。拒絕時，`content` 是空的，`stop_reason` 是 `"refusal"`，`stop_details` 則帶有 `category` 和 `explanation`。

<!-- en: 9bbc546767 -->
## 建置擴充函式庫

擴充函式庫位於 `batteries/llm`。它絕不是 `onion.jar` 的一部分。用一個任務就能建置並測試它：

```bash
./build.on test-llm   # writes target/standalone/onion-llm.jar
```

測試絕不會連上網路。它們把用戶端指向本機的 `com.sun.net.httpserver.HttpServer`，它會傳回預先準備的 Messages API JSON 並記錄每個請求，所以可以檢查送出了什麼：模型、`output_config.effort`、作為 `output_config.format` 的 shape 的 JSON Schema、`fallbacks: "default"` 和 beta 標頭。
