<!-- en: 2fb110bd4e -->
# Máy chủ ngôn ngữ (`onion-lsp`)

Máy chủ ngôn ngữ Onion cung cấp các tính năng IDE cho tệp `.on`. Tiện ích VSCode (`vscode-onion/`) dùng nó, và có thể tích hợp nó với mọi trình soạn thảo hỗ trợ Language Server Protocol.

<!-- en: c19d43c8e5 -->
## Khởi động máy chủ

```bash
onion-lsp
```

Máy chủ giao tiếp qua stdin/stdout bằng LSP.

<!-- en: 417a3a7431 -->
## Các tính năng được hỗ trợ

| Tính năng | Mô tả |
|---------|-------------|
| Chẩn đoán | Lỗi và cảnh báo biên dịch trong khi bạn gõ, cho cả dự án |
| Thông tin khi rê chuột | Khai báo, kiểu được suy luận và chú thích tài liệu của một tên; tài liệu cho từ khóa và kiểu dựng sẵn |
| Đi đến định nghĩa | Nhảy đến thứ mà một tên chỉ tới, trong bất kỳ tệp nào của dự án |
| Tìm tham chiếu | Mọi nơi dùng một tên trong dự án, kể cả bài kiểm thử |
| Tô sáng | Những nơi khác trong tệp dùng tên tại con trỏ |
| Hoàn thành mã | Thành viên sau `.`, `?.` và `::`; ở chỗ khác là từ khóa, phần dựng sẵn, mô-đun và ký hiệu do người dùng định nghĩa |
| Ký hiệu của tài liệu | Dàn ý gồm lớp, giao diện, phương thức, enum, record và trường |
| Ký hiệu của workspace | Tìm ký hiệu trong các tài liệu đang mở và dự án của chúng |
| Trợ giúp chữ ký | Chữ ký phương thức trong khi gõ lời gọi |
| Đổi tên ký hiệu | Đổi tên thứ tại con trỏ, trong mọi tệp của dự án |
| Sửa nhanh | Cách sửa cho một lỗi, chẳng hạn thêm import |
| Gợi ý nội dòng | Kiểu được suy luận và tên tham số, hiển thị ngay trong văn bản |
| Định dạng | Chuẩn hóa khoảng trắng, dùng chung phần cài đặt với `onion fmt` |
| Token ngữ nghĩa | Tô màu mỗi định danh theo cách tài liệu khai báo nó |

<!-- en: c9dce5a45a -->
### Chẩn đoán dự án

Tệp có `onion.toml` ở thư mục cấp trên được kiểm tra cùng mọi tệp trong `src/`, như cách `onion build` biên dịch chúng. Không cần lưu hay biên dịch gì trước.

- Tài liệu đang mở trong trình soạn thảo được tính theo nội dung chưa lưu, kể cả tệp mới.
- Khi bạn đổi tên một phương thức trong một tệp, các tệp vẫn dùng tên cũ sẽ hiển thị lỗi. Điều đó gồm cả những tệp bạn chưa mở.
- Tệp đang đóng chỉ hiển thị lỗi. Tệp đang mở hiển thị cả cảnh báo.
- Khi một tệp chưa phân tích được, nó hiển thị các lỗi cú pháp. Các tệp khác tiếp tục dùng phiên bản cuối cùng phân tích được của nó.
- Tệp trong `tests/` được kiểm tra cùng `src/` khi nó đang mở.

Việc kiểm tra chạy nền, nên không bao giờ cản trở việc gõ.

<!-- en: e590ca1843 -->
### Hoàn thành thành viên

Sau `.`, `?.` hoặc `::`, danh sách chứa các thành viên của thứ đứng trước nó, và không gì khác.

| Bạn gõ | Bạn nhận được |
|---|---|
| `s.` với một `String` | các phương thức của nó và các phương thức mở rộng cho `String` |
| `xs.map { x -> x.` | các thành viên của kiểu phần tử |
| `this.` | cả thành viên riêng tư |
| `IO::`, `Color::` | phương thức tĩnh, trường tĩnh, hằng enum |

- Các kiểu đến từ trình biên dịch, nên việc suy luận và kiểm tra null đều được tính đến.
- Mỗi mục hiển thị tham số và kiểu của nó: `map((Int) -> U): List[U]`.
- Phương thức nạp chồng được liệt kê một lần, kèm số bản nạp chồng khác.
- Dòng có thể chưa viết xong, và các khối quanh nó cũng vậy.
- Khi không biết kiểu, danh sách chuyển sang các phương thức và trường mà các tài liệu đang mở khai báo.

<!-- en: 013fe79784 -->
### Định nghĩa và thông tin khi rê chuột

Cả hai đều hỏi trình biên dịch xem một tên chỉ tới gì, thay vì tìm cùng một từ.

- `a.run()` dẫn đến `run` của lớp của `a`, và đến bản nạp chồng mà các đối số chọn.
- Biến cục bộ, tham số hoặc tham số kiểu dẫn đến khai báo trong phạm vi của chính nó.
- Trong dự án, định nghĩa có thể nằm trong tệp bạn chưa mở.
- Tên của thư viện không có định nghĩa để nhảy đến. Rê chuột sẽ hiển thị chữ ký của nó.
- Rê chuột lên biến khai báo không có kiểu sẽ hiển thị kiểu mà trình biên dịch suy luận.
- Rê chuột hiển thị chú thích `/** … */` phía trên lớp, phương thức hoặc trường.

Trong mã mà trình biên dịch chưa phân giải được, cả hai chuyển sang các khai báo cùng tên.

<!-- en: 4d595d9cc9 -->
### Tham chiếu

Tìm tham chiếu liệt kê những nơi nêu tên cùng một thứ, chứ không phải cùng một từ.

- Nó tìm trong `src/` và `tests/`, dù tệp đang mở hay không. Với script, nó tìm trong script đó.
- Phương thức của giao diện, các phương thức cài đặt nó và các phương thức ghi đè được tính là một.
- Chú thích và chuỗi bị bỏ qua; mã trong phần nội suy `#{ … }` thì được tính.

<!-- en: 5a79cc8bb9 -->
### Đổi tên

Đổi tên thay đổi một tên ở mọi nơi nó chỉ tới cùng một thứ, trong mọi tệp của dự án, kể cả bài kiểm thử.

- Biến, trường hoặc phương thức khác có cùng tên vẫn giữ tên của mình.
- Phương thức của giao diện được đổi tên cùng với các cài đặt và ghi đè của nó.
- Chú thích và chuỗi giữ nguyên. Mã trong phần nội suy `#{ … }` được đổi tên.
- Từ dành riêng được viết trong dấu nháy ngược: `` `class` ``.

**Kết quả được biên dịch trước khi bạn thấy nó.** Mọi tên vẫn phải mang nghĩa như trước. Nếu không, việc đổi tên bị từ chối, và thông báo cho biết lý do:

| Bị từ chối khi | Ví dụ |
|---|---|
| tên mới xung đột, hoặc sẽ bị khai báo khác chiếm lấy | đổi `a` thành `b` ở nơi `b` là tham số |
| thư viện khai báo tên đó, hoặc khai báo phương thức mà nó ghi đè | `toString` |
| một tệp không phân tích được | hãy sửa lỗi cú pháp trước |
| mã có lỗi dùng tên đó theo cách không xác định được | hãy sửa lỗi trước |

Đổi tên không thấy các tên nằm ngoài mã. Hãy tự kiểm tra những thứ này: khóa JSON hoặc YAML mà `derive!` lấy từ thành phần của record, và cờ dòng lệnh lấy từ tham số.

<!-- en: c61ecfbc0d -->
### Sửa nhanh

Đặt con trỏ lên một lỗi rồi mở biểu tượng bóng đèn (`Ctrl+.` trong VS Code).

| Lỗi | Cách sửa |
|---|---|
| tên viết sai | đổi thành tên tương tự mà thông báo đưa ra |
| E0003, kiểu không xác định | import nó từ dự án, các phụ thuộc của dự án, thư viện chuẩn hoặc JDK |
| `readText(p)`, không được import mặc định | viết `Files::readText(p)` |
| E0070, giá trị có thể là null | `?.`, `?[` hoặc `!!` |
| E0042, `match` thiếu trường hợp | thêm các trường hợp |
| E0067, biểu thức cuối không được trả về | thêm `return` |
| E0037, phương thức trừu tượng chưa cài đặt | viết chúng, cùng kiểu và import |

- Import được thêm vào `import { … }` của tệp theo thứ tự bảng chữ cái, hoặc bắt đầu một khối mới.
- Mỗi gói có tên đó cho một cách sửa import riêng. Các gói thường dùng đứng trước.
- Các trường hợp và phương thức được thêm sẽ ném `UnsupportedOperationException` cho đến khi bạn viết chúng.

<!-- en: ea6c7a9559 -->
### Gợi ý nội dòng

Trình soạn thảo hiển thị những gì mã lược bỏ. Chữ màu xám không thuộc về tệp.

| Bạn viết | Bạn thấy |
|---|---|
| `val ys = xs.map { x -> x.length() }` | `val ys: List[Int] = xs.map { x: String -> x.length() }` |
| `foreach (k, v) in m { … }` | `foreach (k: String, v: Int) in m { … }` |
| `connect("db", 3, true)` | `connect(host: "db", retries: 3, verbose: true)` |

- Kiểu đã hiện rõ trên dòng thì không có gợi ý: `val n = 1`, `val b = new StringBuilder()`.
- Chỉ đối số là literal mới có tên tham số. Tên chỉ một chữ cái bị lược bỏ.
- Tên của tham số duy nhất cũng vậy, trừ khi literal là `true`, `false` hoặc `null`.
- Số lấy từ map hoặc từ phương thức Java hiển thị là `Int`, dù nó có thể là null.

Để tắt chúng trong VS Code, hãy đặt `"editor.inlayHints.enabled": "off"`.

<!-- en: cefc433f2e -->
### Token ngữ nghĩa

Cách tô màu riêng của trình soạn thảo dựa vào hình thức của từ, nên `Greeter`, `greet` và `count` trông giống nhau. Máy chủ tô màu mỗi tên theo cách tài liệu khai báo nó: lớp, giao diện, enum, record, phương thức, trường hoặc biến cục bộ.

- **Tên mà máy chủ không chắc chắn giữ màu của trình soạn thảo.** Điều đó gồm cả từ chỉ là từ khóa ở một số chỗ, chẳng hạn `conforms`.
- **Giao diện màu của bạn phải hỗ trợ.** Trong VS Code, `"editor.semanticHighlighting.enabled": true` bật nó cho mọi giao diện màu.

<!-- en: d3d3738f47 -->
### Định dạng

Trình soạn thảo định dạng tệp đúng như `onion fmt`, nên trình soạn thảo và bước kiểm tra trong CI luôn khớp nhau.

- Nó thu gọn khoảng trắng quanh dấu câu. Nó không thụt lề lại, không di chuyển ngắt dòng và không đụng đến ký tự tab. [Lý do](project-cli.md#onion-fmt)
- Trước khi thay đổi tệp, nó kiểm tra rằng văn bản mới có cùng các token như văn bản cũ. Nếu không, tệp giữ nguyên.

<!-- en: 16588c2b2a -->
### Classpath và phụ thuộc của script (`//> using`)

Tệp có `onion.toml` ở thư mục cấp trên được kiểm tra như cách `onion build` biên dịch nó: cùng các mã nguồn khác của dự án và các phụ thuộc mà `onion.toml` khai báo. Tệp không có thì là script độc lập, được kiểm tra với `.` cộng các jar mà [chỉ thị `//> using dep`](script-runner.md) của nó phân giải ra. Bộ phân tích, bộ phân giải và bộ nhớ đệm giống như của `onion script.on` và `onionc`, nên trình soạn thảo thấy đúng classpath mà một lần chạy thấy.

- **Việc tải về không bao giờ chặn trình soạn thảo.** Cho đến khi các thư viện về tới, một ghi chú trên các dòng chỉ thị cho biết điều đó, và các lỗi của script được tạm giữ lại. Sau đó tệp được kiểm tra lại.
- **Chỉ thị sai định dạng** là lỗi tại dòng và cột của nó, với thông báo mà `onion` và `onionc` in ra. Phần còn lại của tệp vẫn được kiểm tra, với các jar mà script phân giải được lần gần nhất.
- **Phụ thuộc không phân giải được** là lỗi trên các dòng chỉ thị kèm thông báo của bộ phân giải, và tệp được kiểm tra mà không có nó. Thất bại được ghi nhớ chứ không thử lại sau mỗi lần gõ phím; lưu tệp sẽ thử lại.
- **Bên trong dự án, các chỉ thị không được dùng**, vì `onion build` không dùng chúng; một cảnh báo trên các dòng chỉ thị bảo bạn khai báo phụ thuộc trong `onion.toml`. (`onion file.on` và `onionc file.on` vẫn đọc chúng khi được đưa trực tiếp tệp đó.)

<!-- en: f0f09cdc5b -->
## Gỡ lỗi

`onion-lsp --debug-adapter` là trình gỡ lỗi dành cho trình soạn thảo. Nó dùng [Debug Adapter Protocol](https://microsoft.github.io/debug-adapter-protocol/) qua stdin/stdout. Nó cần JDK; môi trường chạy Java không có mô-đun `jdk.jdi` là không đủ.

| Bạn có thể | Ghi chú |
|---------|-------|
| Dừng tại một dòng | cũng có thể chỉ khi điều kiện đúng (`count > 10`), hoặc để ghi thông báo (`count is {count}`) mà không dừng |
| Dừng tại một ngoại lệ | mặc định là ngoại lệ không được bắt; cả ngoại lệ đã bắt nếu bạn yêu cầu |
| Đi từng bước | qua, vào và ra. Thư viện chuẩn và các lớp của Java được đi xuyên qua, nhưng lambda mà chúng gọi thì không |
| Xem biến | record, danh sách và map hiển thị nội dung. Lambda còn hiển thị các biến nó dùng chung với phương thức bao quanh |
| Tính một biểu thức | trong danh sách theo dõi, khi rê chuột hoặc trong console: trường, lời gọi phương thức, toán tử, chỉ số, `new`. Không hỗ trợ lambda |

Cấu hình `launch` nhận các khóa sau:

| Khóa | Giá trị |
|-----|-------|
| `program` | script cần chạy |
| `command` | `"run"` hoặc `"test"` thay cho `program`: chạy dự án, hoặc các bài kiểm thử của nó |
| `args` | các đối số, dưới dạng danh sách |
| `cwd` | thư mục để chạy; mặc định là thư mục của script |
| `env` | các biến môi trường |
| `classpath` | các mục classpath bổ sung cho script, dưới dạng danh sách |
| `vmArgs` | các tùy chọn cho Java, dưới dạng danh sách |
| `console` | `"internalConsole"` hiển thị đầu ra trong trình gỡ lỗi. Mặc định, trình soạn thảo có khả năng sẽ mở một terminal, nơi chương trình cũng có thể đọc đầu vào |

Cấu hình `attach` nhận `host` (`127.0.0.1`), `port` (`5005`) và `cwd`, là thư mục của dự án. Hãy khởi động chương trình sao cho nó [chờ trình gỡ lỗi](../guide/debugging.md#with-jdb). Nó tiếp tục chạy khi bạn ngắt kết nối.

Ví dụ, trong Neovim với [nvim-dap](https://github.com/mfussenegger/nvim-dap):

```text
local dap = require("dap")
dap.adapters.onion = { type = "executable", command = "onion-lsp", args = { "--debug-adapter" } }
dap.configurations.onion = {
  { type = "onion", request = "launch", name = "Script", program = "${file}" },
  { type = "onion", request = "launch", name = "Tests", command = "test", cwd = "${workspaceFolder}" },
}
```

<!-- en: 540d16fc15 -->
## Hỗ trợ ký hiệu

Máy chủ ngôn ngữ lập chỉ mục các ký hiệu sau từ những tài liệu đang mở:

- Lớp, giao diện, enum và record
- Phương thức (`def`)
- Trường ở cấp lớp (`val` / `var`)
- Đối số của phương thức và biến cục bộ

Chúng được dùng cho hoàn thành mã, ký hiệu của tài liệu và ký hiệu của workspace. Ký hiệu của workspace còn bao gồm các lớp, phương thức và trường trong những tệp khác thuộc dự án của tài liệu đang mở.

<!-- en: 9caa180455 -->
## Tích hợp với VSCode

Cài [tiện ích Onion Language](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang). Nó khởi động `onion-lsp` khi bạn mở tệp `.on`, và gỡ lỗi tệp khi bạn nhấn F5: `src/` của dự án như `onion run`, `tests/` như `onion test`, và mọi tệp khác như một script. [Cài đặt](../getting-started/installation.md#visual-studio-code) cho biết cách lấy tiện ích.
