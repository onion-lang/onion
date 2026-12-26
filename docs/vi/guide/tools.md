<!-- en: 46413d8519 -->
# Tool và khả năng

`tool` là hàm có ranh giới: nó nói trước mình được phép làm gì với thế giới bên ngoài chương trình, và trình biên dịch buộc nó giữ lời.

```onion
tool ingest(src: String, dst: String): Int
  requires { read(src), write(dst) }
{
  val data = Files::readText(src)
  Files::writeText(dst, data)
  return 0
}
```

Mệnh đề `requires` liệt kê các *khả năng*: những hiệu ứng mà thân có thể thực hiện, mỗi hiệu ứng có thể gắn với tham số mà nó tác động qua. Nếu thân, hoặc bất cứ thứ gì nó gọi dù gián tiếp đến đâu, thực hiện hiệu ứng mà mệnh đề không khai báo, chương trình sẽ không biên dịch được.

<!-- en: 4fc16c5691 -->
## Thỏa thuận: suy luận ở mọi nơi, khai báo ở ranh giới

Hàm thông thường không bao giờ mang chú thích hiệu ứng. Trình biên dịch suy ra mỗi hàm làm được gì bằng cách xem thân và gộp qua các lời gọi ([tham khảo về hiệu ứng](../reference/effects.md) mô tả từ vựng và cách phân tích). Bạn chỉ khai báo hiệu ứng ở đúng một nơi là ranh giới `tool`, và việc kiểm tra so sánh khai báo với kết quả suy luận:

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

Không có đa hình hiệu ứng, không có biến hiệu ứng trong chữ ký thông thường, không có bộ xử lý. Sự tiết chế đó là cố ý: mục tiêu là một lời hứa kiểm tra được ở rìa chương trình, không phải một hệ hiệu ứng cho toàn ngôn ngữ.

<!-- en: 26be005acf -->
## Vi phạm trông như thế nào

Tool chỉ khai báo `read` rồi lại ghi sẽ không biên dịch được, và chẩn đoán nêu hiệu ứng, hàm được gọi và đúng lời gọi đã đưa nó vào:

```
ingest.on:5:10: [E0077] tool `sneaky` performs `write` here (calling
onion.Files::writeText) but does not declare it. Add `write` to its
`requires { ... }` clause.
  5 |   Files::writeText(dst, data)
    |          ~~~~~~~~~~~~~~~~~~~~
```

Việc kiểm tra cũng trung thực theo chiều ngược lại. Khả năng mà thân không thể dùng tới là lỗi chứ không phải đồ trang trí: tool khai `net` mà không bao giờ chạm tới mạng là khai quá mức, và nhận `E0078`. Khả năng không có trong từ vựng, hoặc nêu tham số mà tool không có, là `E0079`.

<!-- en: 661ba159e6 -->
## `unknown` phải được thừa nhận, không được lờ đi

Phương thức Java mà bảng hiệu ứng không bảo đảm được thì có hiệu ứng *không rõ*: không bảng nào bao quát nổi JDK cùng mọi jar trên classpath. Coi không rõ là bị cấm sẽ giết chết khả năng tương tác; coi là vô hại sẽ biến lời bảo đảm thành lời nói dối. Vì vậy `unknown` lan truyền như mọi hiệu ứng khác và phải được thừa nhận rõ ràng ở ranh giới:

```onion
import { java.util.Random; }

tool roll(): Int
  requires { unknown }      // says out loud: this body calls code I cannot vouch for
{
  return new Random().nextInt()
}
```

Không có mệnh đề đó, nơi gọi nhận `E0077` nêu `unknown`. Có nó, hợp đồng của tool là đúng sự thật: "chỗ này làm điều mà phép phân tích không giới hạn được."

<!-- en: e5539d9ba4 -->
## Chi phí của tool lúc chạy: không có

Hiệu ứng được kiểm tra trong lúc kiểm tra kiểu và bị xóa ngay ở đó. `tool` được biên dịch thành đúng bytecode của hàm tương đương; bộ kiểm thử của trình biên dịch giữ chắc điều này bằng cách dịch ngược cả hai và so từng lệnh. Ranh giới là lời hứa lúc biên dịch, không phải sandbox lúc chạy: gọi tool không tốn gì, và lúc chạy nó cũng không ngăn điều gì. Điều nó bảo đảm hẹp hơn và hữu ích hơn: *tool biên dịch được thì không thể lặng lẽ làm nhiều hơn những gì khai báo của nó nói*.

<!-- en: 3b0f24eeab -->
## Hai chi tiết đáng biết

Hiệu ứng của closure được tính cho hàm *tạo ra* nó, không phải hàm cuối cùng gọi nó. Nếu tool dựng một lambda có in ra, tool cần `console` ngay cả khi lambda chỉ được gọi ở nơi khác; nơi tạo là nơi bộ kiểm tra luôn thấy được.

Ngoài ra, `tool` và `requires` là từ khóa mềm: chỉ `tool name(` mở một khai báo và chỉ `requires {` mở mệnh đề, nên cả hai vẫn dùng được làm định danh thông thường trong mã hiện có.

<!-- en: 724fefb8fb -->
## Từ khai báo đến dòng lệnh

Script khai báo tool ở cấp cao nhất, và không có `main` riêng lẫn câu lệnh cấp cao nhất, *chính là* một chương trình dòng lệnh. Trình biên dịch sinh mọi thứ từ các khai báo. Ở đây `ingest` còn nhận `count: Int = 3` và `loud: Boolean = false`, và khai báo `console`:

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

Hợp đồng là nguồn duy nhất. `--contract` in nguyên văn để một tác tử đọc; `--help`, việc phân tích cờ, chuyển đổi kiểu và thông báo lỗi đều được sinh từ nó lúc chạy, còn lời gọi có kiểu tới tool của bạn được sinh từ cùng khai báo đó lúc biên dịch. Tham số bắt buộc là đối số theo vị trí; tham số có mặc định thành cờ `--name` (`--count 5` hoặc `--count=5`); mặc định `Boolean` thành công tắc. Tham số camelCase nhận cả cờ kebab-case lẫn tên của chính nó: `maxRows` là `--max-rows` hoặc `--maxRows`, và `--help` hiện dạng kebab-case; hai tham số dùng chung một cờ (`parseURL` và `parseUrl`) là lỗi biên dịch (`E0093`). Mặc định không được nêu trên dòng lệnh được tính bằng chính biểu thức gốc trong ngôn ngữ; nó không bao giờ đi vòng qua chuỗi.

Việc phân tích và chuyển đổi kiểu đằng sau `--help` và các cờ là mã sinh ra có gọi `onion.Cli`, một mô-đun lúc chạy ở mức thấp hơn mà bạn cũng dùng trực tiếp được; xem [Mô-đun `Cli`](../reference/stdlib.md#cli-module) trong tham khảo thư viện chuẩn.

Mặc định không phải literal (chẳng hạn `= retries() + 1`) không có giá trị để hợp đồng trích dẫn, nên mục của nó mang `"defaultComputed":true` thay cho khóa `"default"`. `--help` mô tả nó là `(default: computed at call time)`, và `--plan` báo toán hạng chưa đặt gắn với tham số như vậy là mặc định được tính, thay vì bịa ra hay bỏ sót giá trị; đó cũng là quy tắc trung thực `--plan` áp dụng ở mọi nơi khác.

Dấu `--` đứng riêng kết thúc các tùy chọn: mọi thứ sau nó là giá trị, dù viết thế nào, nên có thể đưa cho tool một đối số bắt đầu bằng `--`. Ba cờ chế độ (`--help`, `--contract`, `--plan`) loại trừ lẫn nhau, và truyền hai cờ là lỗi chứ không phải âm thầm chọn một. Tên tool phải khác nhau (`E0082`), vì tên là thứ duy nhất để dòng lệnh chọn.

Thất bại là mã thoát, không phải `System.exit`: thiếu đối số vị trí, giá trị không phân tích được theo kiểu đã khai báo, hoặc tùy chọn lạ đều in thông báo nêu đối số và kiểu mong đợi, rồi `main` trả về `1`. Khi script khai báo nhiều tool, đối số đầu tiên chọn một tool theo tên, kiểu lệnh con, và hợp đồng có một mục cho mỗi tool.

Kiểu trả về của tool quyết định nó in gì và mã thoát của nó:

| Kiểu trả về | Mã thoát | Đầu ra |
|-------------|-----------|--------|
| `Int` | giá trị trả về (hệ điều hành giữ 8 bit thấp, nên `256` thoát với `0`) | không có |
| `void` | `0` | không có |
| mọi kiểu khác (`String`, `Long`, `Boolean`, một record, ...) | `0` | giá trị đó, trên một dòng của stdout |

Vậy `Int` là trạng thái, không phải câu trả lời: `return lines.size` trong một tool đếm không in gì và thoát với mã khác 0, mà shell hoặc bước CI coi là thất bại. Hãy tự in câu trả lời và trả về `0`:

```onion
tool count(path: String): Int requires { read(path), console } {
  println(Files::readLines(path).size)
  return 0
}
```

Mọi tham số của mọi `tool` phải thuộc các kiểu CLI chuyển đổi được: `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, một enum hoặc một `List` của những kiểu này, vì không có cách chung để phân tích một kiểu tùy ý từ chuỗi dòng lệnh. `tool` có tham số kiểu khác (chẳng hạn một record) sẽ không biên dịch được, kèm tên tool và tham số gây lỗi, thay vì âm thầm biên dịch thành script không bao giờ gọi nó.

Tham số enum nhận tên một hằng của nó, viết hoa hoặc viết thường:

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

Enum phải được khai báo trong mô-đun của chính tool, ở bất kỳ tệp nào của mô-đun, và các hằng của nó không được là `case`. `--help` liệt kê các hằng, còn hợp đồng ghi chúng ở `"choices"`.

`List` nhận nhiều giá trị. Không có giá trị mặc định, nó lấy mọi đối số còn lại; có giá trị mặc định, nó là một cờ có thể lặp lại:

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

Danh sách không có giá trị mặc định phải là tham số bắt buộc cuối cùng. Mục của nó trong hợp đồng có `"element":"String","repeated":true` bên cạnh kiểu.

Dòng khả năng trong `--help` và trường `capabilities` trong hợp đồng không phải tài liệu: chúng là khai báo đã được kiểm tra ở phần trên. Điều hợp đồng nói tool được làm chính là điều trình biên dịch đã chứng minh nó không thể vượt quá.

<!-- en: b7656a8a2d -->
## `--plan`: một lần chạy sẽ làm gì, mà không làm

Đây là thành quả của các khả năng được kiểm tra. Vì trình biên dịch biết thân có thể làm gì, CLI có thể báo *một lần gọi cụ thể* sẽ làm gì, tức tập hiệu ứng đã khai báo với các giá trị đối số thực tế, rồi thoát mà không thực hiện hiệu ứng nào:

```bash
$ onion ingest.on access.log /backup/access.log --plan
plan: `ingest` would
  read    derived from src = access.log
  write   derived from dst = /backup/access.log
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

Khả năng gắn hiệu ứng với một *tham số*, nên `write derived from dst = …` nói rằng việc ghi đi qua `dst`, chứ không phải lần chạy chỉ chạm đúng đường dẫn đó, vì thân được tự do dựng `dst + ".1"` từ nó. Đối số được phân tích đúng như một lần chạy thật: giá trị sai làm kế hoạch thất bại giống như làm lần chạy thất bại, và toán hạng để mặc định hiện giá trị mặc định trong hợp đồng. Quy tắc trung thực nghiêm ngặt theo cả hai chiều. Hiệu ứng môi trường (`console`, `clock`, `env`, `rand`) chỉ nêu tên. Toán hạng mà phép phân tích không gắn được với tham số được báo là `(operand not statically known)`, không bao giờ đoán. Và thân mang `unknown` nói thẳng điều đó:

```
  unknown  — calls code the analysis cannot characterize; this plan is a lower bound
```

Kế hoạch âm thầm bỏ qua điều nó không mô tả được còn tệ hơn không có kế hoạch. Đây là điều khiến việc chạy thử *đáng tin* chứ không chỉ để trang trí: CLI sinh từ chữ ký thì phổ biến; kế hoạch sinh từ tập hiệu ứng đã kiểm tra thì đòi hỏi biết thân làm gì.

<!-- en: 31469c8a36 -->
### Toán hạng viết rõ trong mã nguồn

Khả năng trần (`net`, `exec`, `env`, `read`, `write`) không gắn với tham số, nhưng toán hạng của nó thường nằm sẵn trong mã nguồn dưới dạng literal: máy chủ của API, lệnh mà tool gọi, biến môi trường nó đọc. `--plan` in chúng ra:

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

Trình biên dịch đọc từ mọi lời gọi mà tool có thể tới (thân của nó, các closure nó tạo, và các phương thức của chính chương trình mà nó gọi, theo tính bắc cầu):

| Hiệu ứng | Toán hạng được hiện | Đọc từ |
|--------|---------------|-----------|
| `net` | máy chủ (và cổng) | URL của `Http::get`/`post`/`put`/`delete`/`postJson`/`getResponse`/`postResponse`/`getBytes`/`download`/`request` (qua các bước dựng cho đến `send()`), một tài nguyên `http"…"`, `Net::connect` |
| `exec` | lệnh, với `…` cho mỗi đối số không phải literal | các từ của lệnh trong `Proc::capture`/`run`/`exec`, hoặc các từ sau thư mục với `captureIn`/`runIn`/`execIn` |
| `env` | tên biến | `System::getenv("NAME")`, `Config::getEnv("NAME", …)` |
| `read`/`write` | đường dẫn | đối số đường dẫn của các thao tác `Files` và của `download`, một tài nguyên `file"…"` |

Toán hạng được coi là đã biết khi nó là literal chuỗi; là phép nối hoặc nội suy *bắt đầu* bằng literal (`"https://api.github.com/search?q=" + q`; từ tiền tố như vậy chỉ đọc máy chủ của URL, và chỉ khi literal dài quá phần đó); là `val` cục bộ được gán một lần từ một trong hai loại trên; hoặc là `System::getenv("NAME")`, hiện thành `$NAME` (URL webhook lưu trong biến môi trường được in là `net $SLACK_WEBHOOK_URL`). Thông tin người dùng trong URL (`user:password@`) không bao giờ được in. Mỗi toán hạng có một dòng riêng, lặp lại tên hiệu ứng, theo thứ tự tìm thấy lời gọi: thân của tool trước, rồi đến các phương thức nó gọi.

Dòng `exec` hiện toàn bộ lệnh: đối số literal giữ nguyên văn, và `…` thay cho mỗi đối số không phải literal chính xác (tham số, biến vòng lặp, `"updated:>=" + since`), nhiều cái liền nhau gộp thành một. Vì vậy `Proc::capture("gh", kind, "list", "--repo", "onion-lang/onion")` trong kế hoạch là `exec    gh … list --repo onion-lang/onion`, và đó là cách `digest.on` ở trên có được dòng của nó. Lệnh dài hơn 72 ký tự bị cắt và kết thúc bằng `…`; đối số chứa khoảng trắng hoặc dấu nháy được hiện trong nháy đơn. Cùng một lệnh đi tới từ hai nơi gọi chỉ được liệt kê một lần.

Danh sách này là **cận dưới**. Mọi thứ khác (tham số, `var`, giá trị tính lúc chạy, literal truyền vào tham số của hàm trợ giúp, vì đối số không được lần theo vào hàm được gọi) đều không bị đoán. Khi một nơi gọi của hiệu ứng có toán hạng mà phép phân tích không đọc được, sau các toán hạng đã biết là một dòng `(operand not statically known)` cho cùng hiệu ứng, nên danh sách một phần không bao giờ trông như đầy đủ. Dưới khả năng gắn với tham số (`write(out)`), dòng `derived from` không đổi; các toán hạng literal của cùng hiệu ứng ở nơi khác trong thân được liệt kê bên dưới.

Cùng những thông tin này xuất hiện trong `--contract` dưới dạng một khóa thêm cho mỗi tool, chỉ có khi biết được điều gì đó; mọi khóa sẵn có giữ nguyên giá trị và vị trí:

```json
"staticOperands":{"net":{"known":["$SLACK_WEBHOOK_URL","api.github.com"],"unresolved":false}}
```

`unresolved` là `true` khi ít nhất một nơi gọi của hiệu ứng đó có toán hạng mà phép phân tích không xác định được. Mục `exec` còn mang `commands`, tức toàn bộ đối số của mỗi nơi gọi, với `null` cho đối số không phải literal; `known` vẫn là danh sách tên lệnh:

```json
"exec":{"known":["gh"],"unresolved":false,"commands":[["gh",null,"list","--repo","onion-lang/onion","--state","all","--search",null,"--json","number,title,author,url","--limit","100"]]}
```

<!-- en: 4687f1d1f8 -->
### Thư viện có thể tự phân loại lời gọi của mình

Lời gọi vào jar thư viện là `unknown` trừ khi có gì đó nói khác, và chính thư viện có thể nói điều đó. Jar trên classpath biên dịch (`-classpath`, chỉ thị `//> using dep`, `[dependencies]` của dự án) có thể kèm một bảng hiệu ứng tại `META-INF/onion/effect-table.txt`, theo định dạng của bảng có sẵn, với một toán hạng cố định tùy chọn cho mỗi hiệu ứng:

```text
onion.llm.Llm#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#text=pure
```

Khi jar đó có trên classpath, tool gọi `Llm::ask(...)` khai báo `requires { net, env, console }`, không cần `unknown`, và kế hoạch của nó nêu máy chủ và biến dù cả hai không xuất hiện trong script:

```bash
$ onion ask.on "What is Onion?" --plan
plan: `ask` would
  net     api.anthropic.com
  env     ANTHROPIC_API_KEY
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

Các toán hạng cố định cũng vào `staticOperands` của `--contract`, bên cạnh những toán hạng đọc từ literal. Thư viện chỉ phân loại được các lớp có tệp class nằm trong jar của chính nó (các dòng khác bị bỏ qua, kèm cảnh báo W0018); với các lớp `onion.*` và `java.*`, mục có sẵn luôn thắng; khi hai jar phân loại cùng một lớp, jar đứng trước trên classpath được dùng; và bảng không phân tích được bị bỏ qua toàn bộ, kèm cảnh báo W0017 nêu jar và dòng. [Tham khảo về hiệu ứng](../reference/effects.md) có đầy đủ ngữ pháp dòng và quy tắc.
