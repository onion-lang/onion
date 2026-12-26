<!-- en: 8520e57242 -->
# Thư viện bổ sung LLM (`onion-llm`)

`onion-llm` là *thư viện bổ sung* (battery) đầu tiên của Onion: nó là tùy chọn, và được xuất bản thành gói Maven riêng bên cạnh `onion.jar` chứ không nằm bên trong. Nó gọi Claude qua Anthropic Messages API và đọc câu trả lời thành một record có kiểu, bằng chính `Shape` vốn đã đọc các tệp JSON của bạn:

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

Record là mô tả duy nhất của câu trả lời. `Summary::doc().jsonSchema()` được gửi làm định dạng đầu ra có cấu trúc, nên mô hình bị giới hạn trong hình dạng đó; còn `Summary::doc().parse(...)` đọc phần trả lời, nên những gì vẫn không khớp sẽ trở về dưới dạng khiếm khuyết kèm đường dẫn như `actions[1].owner`, chứ không phải ngoại lệ.

<!-- en: 7f2ba5e6dd -->
## Cài đặt

Các bản phát hành được xuất bản lên Maven Central với tên `org.onion-lang:onion-llm`, cùng phiên bản với chính Onion. Script chỉ cần dòng `//> using dep` (xem [Trình chạy script](../tools/script-runner.md)):

```onion
//> using dep "org.onion-lang:onion-llm:<version>"
```

Dự án thì liệt kê nó trong `onion.toml`:

```toml
[dependencies]
"org.onion-lang:onion-llm" = "<version>"
```

| | |
|---|---|
| Tọa độ | `org.onion-lang:onion-llm:<version>` |
| Gói | `onion.llm` (`Llm`, `Claude`, `LlmError`) |
| Phụ thuộc vào | `com.anthropic:anthropic-java` 2.68.0 (SDK Java chính thức) |
| Phần thời gian chạy của Onion | `org.onion-lang:onion`, `provided`: script vốn đã chạy với `onion.jar`, nên thư viện bổ sung không mang theo bản thứ hai |

Phần thời gian chạy của Onion được cố ý đặt là `provided`. `//> using dep` và `[dependencies]` đưa toàn bộ tập phụ thuộc bắc cầu vào classpath, nên một phụ thuộc thông thường sẽ nạp thêm trình biên dịch thứ hai (cùng ASM, JLine và LSP4J của nó), có thể ở phiên bản khác, bên cạnh trình biên dịch đang chạy script. Chương trình Java hoặc Kotlin dùng trực tiếp thư viện này thì tự khai báo `org.onion-lang:onion` với cùng phiên bản.

<!-- en: 7ed3376294 -->
### Bản dựng chưa phát hành

Để thử một thư viện bổ sung chưa phát hành, hãy tạo một kho Maven từ mã nguồn Onion:

```bash
./build.on maven --version 0.135.0-local
```

Việc này cũng chạy các bài kiểm thử của thư viện. Kho nằm ở `target/standalone/maven` trong thư mục mã nguồn, và chỉ chứa phiên bản bạn nêu.

Sau đó chỉ ra kho đó bên cạnh phụ thuộc, bằng một URL `file:` tuyệt đối. Dùng `//> using repository` trong script hoặc `[[repositories]]` trong `onion.toml`:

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

Trên Windows, URL có dạng `file:///C:/Users/you/onion/target/standalone/maven`.

Bản thân `onion.jar` không thay đổi: thư viện bổ sung và SDK chỉ nằm trên classpath của những script và dự án yêu cầu chúng.

<!-- en: 3ce6432584 -->
## API

`Llm::claude()` trả về một `Claude`: bản mô tả bất biến của một client. Mỗi bước xây dựng trả về một `Claude` mới và giữ nguyên đối tượng nhận, nên có thể dùng chung một client cơ sở rồi tùy chỉnh thêm. Việc xây dựng không có hiệu ứng; chỉ `ask` và `text` gọi API.

| Phương thức | Ý nghĩa |
|---|---|
| `Llm::claude()` | Các giá trị mặc định bên dưới |
| `Llm::claude(model)` | Các giá trị mặc định với một mô hình khác |
| `.model(id)` | Id của mô hình, ví dụ `"claude-sonnet-5-5"` |
| `.effort(level)` | `output_config.effort`: `"low"`, `"medium"`, `"high"`, `"xhigh"`, `"max"` |
| `.maxTokens(n)` | `max_tokens`, giới hạn của đầu ra |
| `.system(text)` | Lời nhắc hệ thống (`null` sẽ bỏ nó) |
| `.fallbacks(on)` | Cơ chế dự phòng phía máy chủ khi bị từ chối, mặc định bật |
| `.baseUrl(url)` | Gửi yêu cầu đến nơi khác: một gateway, một proxy, một máy chủ giả cục bộ khi kiểm thử |
| `.apiKey(key)` | Dùng khóa này thay vì tìm khóa trong môi trường |
| `.ask(shape, prompt)` | `Result[T, LlmError]`: câu trả lời được đọc qua một shape `json` |
| `.text(prompt)` | `Result[String, LlmError]`: câu trả lời dạng văn bản tự do |

Bước xây dựng nhận giá trị sai (`effort("extreme")`, `maxTokens(0)`, `baseUrl` tương đối) sẽ ném `IllegalArgumentException` ngay tại nơi viết nó. `ask` với một shape không có JSON Schema cũng vậy: chỉ shape `shape name = json` mới có (`Shape.hasJsonSchema()`), còn truyền shape regex hoặc config là lỗi lập trình, không phải điều nên phát hiện từ một phản hồi. Đây cũng là các quy tắc của builder `Http::request`.

<!-- en: bd992bc019 -->
### Giá trị mặc định

| Thiết lập | Mặc định | Thay đổi bằng |
|---|---|---|
| Mô hình | `claude-opus-5-5` | `.model(...)` |
| Mức nỗ lực | `"medium"` | `.effort(...)` |
| `max_tokens` | 16000 | `.maxTokens(...)` |
| Dự phòng khi bị từ chối | **bật**: `fallbacks: "default"` với header beta `server-side-fallback-2026-07-01` | `.fallbacks(false)` |
| Thông tin xác thực | `ANTHROPIC_API_KEY`, hoặc một hồ sơ `ant auth login` | `.apiKey(...)` |
| Thử lại | theo SDK: thử lại 2 lần với thời gian chờ tăng dần cho 429, 5xx và lỗi kết nối | — |

Dự phòng khi bị từ chối được bật theo mặc định. Khi một bộ phân loại an toàn từ chối yêu cầu, API chạy lại yêu cầu đó ở phía máy chủ trên mô hình dự phòng mà Anthropic khuyến nghị cho loại từ chối ấy, thay vì trả lời từ chối cho bạn. Bạn chỉ thấy `LlmError.Refusal` khi mọi mô hình trong chuỗi đều từ chối. `.fallbacks(false)` không gửi trường `fallbacks` lẫn header beta, nên yêu cầu bị từ chối sẽ trở về ngay dưới dạng từ chối.

Thư viện này không bao giờ gửi tham số `thinking`. Claude Opus 5.5 luôn suy nghĩ, và nó từ chối cả `thinking: {type: "disabled"}` lẫn ngân sách token bằng mã 400. Thứ để điều khiển là mức nỗ lực: nỗ lực thấp hơn nghĩa là suy nghĩ ít hơn. Các yêu cầu không dùng streaming.

Thông tin xác thực được phân giải như `fromEnv()` của SDK: `ANTHROPIC_API_KEY` (hoặc `ANTHROPIC_AUTH_TOKEN`), nếu không có thì một hồ sơ `ant auth login`. `ANTHROPIC_BASE_URL` được tôn trọng, và `.baseUrl(...)` ghi đè lên nó. Khi không có thông tin xác thực nào, yêu cầu vẫn được gửi đi mà không xác thực, và trở về dưới dạng `LlmError.Api` 401 `authentication_error`.

<!-- en: f4a5c69ac9 -->
### Cách đọc phản hồi

Mỗi lời gọi kiểm tra phản hồi theo một thứ tự cố định:

1. `stop_reason: "refusal"` trở thành `LlmError.Refusal`, kèm loại và lời giải thích trong `stop_details` khi API có cung cấp. Từ chối là một HTTP 200, nên nó được kiểm tra trước khi đọc bất kỳ nội dung nào.
2. `stop_reason: "max_tokens"` (hoặc `"model_context_window_exceeded"`) trở thành `LlmError.Truncated`, giữ lại phần văn bản đã có.
3. Nếu không, câu trả lời là văn bản của các khối văn bản trong phản hồi; các khối suy nghĩ bị bỏ qua. `text` trả về nó. `ask` đọc nó bằng `shape.parse`, và một `Outcome.Bad` trở thành `LlmError.Invalid` với mọi khiếm khuyết và văn bản thô.

<!-- en: 411b743897 -->
## Lỗi

`LlmError` là một giao diện sealed với năm record lồng bên trong. Một mẫu nêu tên kiểu lồng bằng dấu chấm, và `match` trên một kiểu sealed được kiểm tra xem đã đủ mọi trường hợp chưa. Vì vậy `match` ở đầu trang này không cần `case _`, và bỏ sót một trường hợp là lỗi biên dịch (E0042).

| Trường hợp | Thành phần | Khi nào |
|---|---|---|
| `LlmError.Transport` | `message()`, `cause()` | Không có phản hồi HTTP: kết nối thất bại hoặc bị đứt, không đọc được phản hồi, hoặc không phân giải được một nguồn thông tin xác thực đã cấu hình |
| `LlmError.Api` | `status()`, `errorType()`, `message()`, `retryable()` | API trả lời bằng một trạng thái lỗi. `errorType()` là loại lỗi của API (`"invalid_request_error"`, `"rate_limit_error"`, `"overloaded_error"`, ...). `retryable()` là true với 429 và 5xx; SDK đã thử lại những trường hợp đó rồi |
| `LlmError.Refusal` | `category()`, `explanation()` | `stop_reason: "refusal"`. Cả hai thành phần đều có thể là null |
| `LlmError.Truncated` | `stopReason()`, `partialText()` | Đầu ra chạm `max_tokens`: hãy tăng `.maxTokens(...)` |
| `LlmError.Invalid` | `defects()`, `rawText()` | Câu trả lời không đọc được thành shape |

Mỗi trường hợp còn có `describe()`, mô tả nó trong một dòng.

Loại của lỗi API là `errorType()`, không phải `type()`: `type` là từ dành riêng trong Onion, nên `e.type()` sẽ không phân tích được.

Lỗi là giá trị: `ask` và `text` trả về chúng trong một `Err` và không bao giờ ném. Ngoại lệ chỉ gồm các lỗi lập trình nêu trên (`IllegalArgumentException`) và luồng bị ngắt.

<!-- en: 90ba1f8fa3 -->
## Hiệu ứng và `--plan`

Jar của thư viện mang theo một bảng hiệu ứng tại `META-INF/onion/effect-table.txt`:

```
onion.llm.Llm#*=pure
onion.llm.Claude#*=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Claude#text=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.LlmError#*=pure
```

Xây dựng client là `pure`. `ask` và `text` là `net` (đến `api.anthropic.com`) và `env` (chúng đọc `ANTHROPIC_API_KEY`). Các giá trị lỗi là `pure`.

Trình biên dịch đọc bảng này từ jar trên classpath (xem [tham khảo về hiệu ứng](../reference/effects.md)). Vì vậy một `tool` gọi Claude khai báo các hiệu ứng thật, và bỏ sót `net` hoặc `env` là lỗi (E0077):

```onion
tool summarize(notes: String, out: String): Int
  requires { read(notes), write(out), net, env, console } {
  Llm::claude().ask(Summary::doc(), Files::readText(notes)) match {
    case Result.Ok(s) => Files::writeText(out, s.title()); return 0
    case Result.Err(e) => println(e.describe()); return 1
  }
}
```

`--plan` cho biết tool sẽ đụng đến những gì, mà không gọi API:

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
## Kiểm thử không cần khóa API

Hãy trỏ client đến một máy chủ cục bộ trả lời giống Messages API. `baseUrl` và `apiKey` tồn tại vì mục đích này. Bài kiểm thử không bao giờ được chạm đến mạng có thể khởi động một `onion.Server`, phục vụ một phản hồi soạn sẵn, rồi dừng nó:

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

Phản hồi soạn sẵn có hình dạng của Messages API: `content` với một khối suy nghĩ rồi một khối văn bản, và một `stop_reason`. Với trường hợp từ chối, `content` rỗng, `stop_reason` là `"refusal"`, và `stop_details` mang `category` và `explanation`.

<!-- en: 9bbc546767 -->
## Dựng thư viện bổ sung

Thư viện nằm trong `batteries/llm`. Nó không bao giờ là một phần của `onion.jar`. Một tác vụ dựng và kiểm thử nó:

```bash
./build.on test-llm   # writes target/standalone/onion-llm.jar
```

Các bài kiểm thử không bao giờ chạm đến mạng. Chúng trỏ client đến một `com.sun.net.httpserver.HttpServer` cục bộ, máy chủ này trả về JSON Messages API soạn sẵn và ghi lại từng yêu cầu, nên có thể kiểm tra những gì đã gửi: mô hình, `output_config.effort`, JSON Schema của shape làm `output_config.format`, `fallbacks: "default"` và header beta.
