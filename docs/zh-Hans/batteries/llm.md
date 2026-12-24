<!-- en: 8520e57242 -->
# LLM 扩展库（`onion-llm`）

`onion-llm` 是 Onion 的第一个*扩展库*：它是可选的库，作为独立的 Maven 构件与 `onion.jar` 并列发布，而不是包含在其中。它通过 Anthropic Messages API 调用 Claude，并把回答读成带类型的记录，用的正是读取 JSON 文件的那个 `Shape`：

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

回答的形状只由记录描述。`Summary::doc().jsonSchema()` 作为结构化输出的格式发送，所以模型受到这个形状的约束；`Summary::doc().parse(...)` 读取回复，所以仍然不符合的内容会以带路径的缺陷返回，例如 `actions[1].owner`，而不是抛出异常。

<!-- en: 7f2ba5e6dd -->
## 安装

各版本以 `org.onion-lang:onion-llm` 发布到 Maven Central，版本号与 Onion 本身相同。脚本只需要 `//> using dep` 这一行（参见[脚本运行器](../tools/script-runner.md)）：

```onion
//> using dep "org.onion-lang:onion-llm:<version>"
```

项目则在 `onion.toml` 中列出它：

```toml
[dependencies]
"org.onion-lang:onion-llm" = "<version>"
```

| | |
|---|---|
| 坐标 | `org.onion-lang:onion-llm:<version>` |
| 包 | `onion.llm` (`Llm`, `Claude`, `LlmError`) |
| 依赖 | `com.anthropic:anthropic-java` 2.68.0（官方 Java SDK） |
| Onion 运行时 | `org.onion-lang:onion`，范围为 `provided`：脚本本来就带着 `onion.jar` 运行，所以扩展库不会再带来一份 |

Onion 运行时特意设为 `provided`。`//> using dep` 和 `[dependencies]` 会把全部传递依赖放到 classpath 上，所以普通依赖会在正在运行脚本的编译器旁边再加载一个编译器（以及它的 ASM、JLine 和 LSP4J），版本还可能不同。直接使用这个扩展库的 Java 或 Kotlin 程序，需要自己声明相同版本的 `org.onion-lang:onion`。

<!-- en: 7ed3376294 -->
### 尚未发布的构建

要试用尚未发布的扩展库，请从 Onion 的检出目录构建一个 Maven 仓库：

```bash
./build.on maven --version 0.135.0-local
```

这也会运行扩展库的测试。仓库位于检出目录中的 `target/standalone/maven`，只包含你指定的版本。

然后在依赖旁边写上这个仓库，用绝对的 `file:` URL。脚本中使用 `//> using repository`，`onion.toml` 中使用 `[[repositories]]`：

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

在 Windows 上，URL 形如 `file:///C:/Users/you/onion/target/standalone/maven`。

`onion.jar` 本身不变：只有要求使用扩展库和 SDK 的脚本与项目，才会把它们放到 classpath 上。

<!-- en: 3ce6432584 -->
## API

`Llm::claude()` 返回一个 `Claude`，即对客户端的不可变描述。构建器的每一步都返回新的 `Claude`，原来的保持不变，所以可以共享一个基础客户端，再按需调整。构建过程没有效果；只有 `ask` 和 `text` 会调用 API。

| 方法 | 含义 |
|---|---|
| `Llm::claude()` | 使用下面的默认值 |
| `Llm::claude(model)` | 使用默认值，但换一个模型 |
| `.model(id)` | 模型 ID，例如 `"claude-sonnet-5-5"` |
| `.effort(level)` | `output_config.effort`: `"low"`, `"medium"`, `"high"`, `"xhigh"`, `"max"` |
| `.maxTokens(n)` | `max_tokens`，输出的上限 |
| `.system(text)` | 系统提示词（`null` 会去掉它） |
| `.fallbacks(on)` | 服务器端的拒绝后备，默认开启 |
| `.baseUrl(url)` | 把请求发往别处：网关、代理，或测试用的本地假服务器 |
| `.apiKey(key)` | 使用这个密钥，而不是从环境中取得 |
| `.ask(shape, prompt)` | `Result[T, LlmError]`：通过 `json` shape 读取的回答 |
| `.text(prompt)` | `Result[String, LlmError]`：自由文本的回答 |

构建器的某一步得到错误的值时（`effort("extreme")`、`maxTokens(0)`、相对的 `baseUrl`），会在写下它的地方抛出 `IllegalArgumentException`。把没有 JSON Schema 的 shape 传给 `ask` 也是如此：只有 `shape name = json` 的 shape 才有（`Shape.hasJsonSchema()`），传入正则或 config shape 是编程错误，不该等到响应回来才发现。`Http::request` 的构建器遵循同样的规则。

<!-- en: bd992bc019 -->
### 默认值

| 设置 | 默认值 | 修改方式 |
|---|---|---|
| 模型 | `claude-opus-5-5` | `.model(...)` |
| 投入程度（effort） | `"medium"` | `.effort(...)` |
| `max_tokens` | 16000 | `.maxTokens(...)` |
| 拒绝后备 | **开启**：`fallbacks: "default"`，并附带 beta 头 `server-side-fallback-2026-07-01` | `.fallbacks(false)` |
| 凭据 | `ANTHROPIC_API_KEY`，或 `ant auth login` 的配置 | `.apiKey(...)` |
| 重试 | 由 SDK 决定：遇到 429、5xx 和连接失败时重试 2 次，间隔逐次加长 | — |

拒绝后备默认开启。当安全分类器拒绝某个请求时，API 会在服务器端用 Anthropic 针对该拒绝类别推荐的后备模型重新运行它，而不是把拒绝返回给你。只有链上的每个模型都拒绝时，你才会看到 `LlmError.Refusal`。`.fallbacks(false)` 既不发送 `fallbacks` 字段，也不发送 beta 头，所以被拒绝的请求会直接作为拒绝返回。

扩展库从不发送 `thinking` 参数。Claude Opus 5.5 总是会思考，对 `thinking: {type: "disabled"}` 和 token 预算都会返回 400。请用 effort 来控制：effort 越低，思考越少。请求不使用流式传输。

凭据的取得方式与 SDK 的 `fromEnv()` 相同：先看 `ANTHROPIC_API_KEY`（或 `ANTHROPIC_AUTH_TOKEN`），否则使用 `ant auth login` 的配置。`ANTHROPIC_BASE_URL` 也会生效，`.baseUrl(...)` 会覆盖它。完全没有凭据时，请求仍会在未认证的状态下发出，并以 `LlmError.Api` 401 `authentication_error` 返回。

<!-- en: f4a5c69ac9 -->
### 响应的读取方式

每次调用都按固定的顺序检查响应：

1. `stop_reason: "refusal"` 成为 `LlmError.Refusal`；如果 API 给出了 `stop_details` 中的类别和说明，也会一并带上。拒绝是 HTTP 200，所以要在读取内容之前检查。
2. `stop_reason: "max_tokens"`（或 `"model_context_window_exceeded"`）成为 `LlmError.Truncated`，并保留已有的部分文本。
3. 除此之外，回答就是响应中文本块的文本；思考块会被跳过。`text` 直接返回它。`ask` 用 `shape.parse` 读取它，而 `Outcome.Bad` 会成为 `LlmError.Invalid`，带有每个缺陷和原始文本。

<!-- en: 411b743897 -->
## 错误

`LlmError` 是一个密封接口，其中嵌套了五个记录。模式用点号写出嵌套类型的名称，对密封类型的 `match` 会检查是否穷尽。所以本页开头的 `match` 不需要 `case _`，漏掉一种情况就是编译错误（E0042）。

| 情况 | 组成部分 | 何时出现 |
|---|---|---|
| `LlmError.Transport` | `message()`, `cause()` | 没有 HTTP 响应：连接失败或中断、响应无法读取，或者已配置的凭据来源无法解析 |
| `LlmError.Api` | `status()`, `errorType()`, `message()`, `retryable()` | API 以错误状态作答。`errorType()` 是 API 的错误类型（`"invalid_request_error"`、`"rate_limit_error"`、`"overloaded_error"` 等）。`retryable()` 对 429 和 5xx 为 true；SDK 已经重试过这些请求 |
| `LlmError.Refusal` | `category()`, `explanation()` | `stop_reason: "refusal"`。两个组成部分都可能是 null |
| `LlmError.Truncated` | `stopReason()`, `partialText()` | 输出达到了 `max_tokens`：请调高 `.maxTokens(...)` |
| `LlmError.Invalid` | `defects()`, `rawText()` | 回答无法按 shape 读取 |

每种情况还有 `describe()`，用一行文字说明它。

API 错误的类型是 `errorType()`，不是 `type()`：`type` 是 Onion 的保留字，所以 `e.type()` 无法解析。

错误是值：`ask` 和 `text` 把它们放在 `Err` 中返回，从不抛出。例外只有上面的编程错误（`IllegalArgumentException`）和线程被中断的情况。

<!-- en: 90ba1f8fa3 -->
## 效果与 `--plan`

扩展库的 jar 在 `META-INF/onion/effect-table.txt` 中附带一张效果表：

```
onion.llm.Llm#*=pure
onion.llm.Claude#*=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Claude#text=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.LlmError#*=pure
```

构建客户端是 `pure`。`ask` 和 `text` 是 `net`（访问 `api.anthropic.com`）和 `env`（读取 `ANTHROPIC_API_KEY`）。错误值是 `pure`。

编译器会从 classpath 上的 jar 读取这张表（参见[效果参考](../reference/effects.md)）。所以调用 Claude 的 `tool` 要声明真实的效果，漏掉 `net` 或 `env` 就是错误（E0077）：

```onion
tool summarize(notes: String, out: String): Int
  requires { read(notes), write(out), net, env, console } {
  Llm::claude().ask(Summary::doc(), Files::readText(notes)) match {
    case Result.Ok(s) => Files::writeText(out, s.title()); return 0
    case Result.Err(e) => println(e.describe()); return 1
  }
}
```

`--plan` 显示这个 tool 会触及什么，而不调用 API：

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
## 不用 API 密钥进行测试

让客户端指向一个像 Messages API 那样作答的本地服务器。`baseUrl` 和 `apiKey` 就是为此准备的。绝不该访问网络的测试，可以启动一个 `onion.Server`，返回事先准备好的响应，然后停止它：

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

事先准备的响应采用 Messages API 的形状：`content` 里先是一个思考块，再是一个文本块，另有 `stop_reason`。如果是拒绝，`content` 为空，`stop_reason` 是 `"refusal"`，`stop_details` 带有 `category` 和 `explanation`。

<!-- en: 9bbc546767 -->
## 构建扩展库

扩展库位于 `batteries/llm`，从不包含在 `onion.jar` 中。一个任务就能构建并测试它：

```bash
./build.on test-llm   # writes target/standalone/onion-llm.jar
```

测试从不访问网络。它们让客户端指向本地的 `com.sun.net.httpserver.HttpServer`，后者返回准备好的 Messages API JSON 并记录每个请求，因此可以检查发送的内容：模型、`output_config.effort`、作为 `output_config.format` 的 shape 的 JSON Schema、`fallbacks: "default"` 和 beta 头。
