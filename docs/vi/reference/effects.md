<!-- en: 58942a6267 -->
# Hiệu ứng

Hiệu ứng là điều mà một lời gọi có thể làm với thế giới bên ngoài chương trình, chẳng hạn đọc tệp hoặc dùng mạng. Trình biên dịch tính ra hiệu ứng của mọi phương thức, và `--effects` in chúng:

```bash
$ onionc --effects Report.on
Report#main(java.lang.String[]): console,read
Report#readCfg(java.lang.String): read
Report#<init>(): pure
```

`onionc --effects` biên dịch và in. `onion --effects` in, rồi chạy script.

Trang này liệt kê các hiệu ứng, cho biết chúng đến từ đâu, và nói rõ phép phân tích hứa hẹn và không hứa hẹn điều gì. Một `tool` dùng chúng để khai báo những gì nó được làm: xem [hướng dẫn về tool](../guide/tools.md).

<!-- en: a3866f3c85 -->
## Từ vựng

Một phương thức có một tập hiệu ứng. Tập rỗng được in là `pure`.

| Hiệu ứng | Lời gọi có thể làm gì |
|---|---|
| `read` | Đọc hệ thống tệp |
| `write` | Ghi hệ thống tệp. `Files::copy` có cả `read` lẫn `write` |
| `net` | Dùng mạng, theo bất kỳ chiều nào |
| `exec` | Khởi động, thay thế hoặc kết thúc tiến trình: `Proc::run`, và cả `System::exit` |
| `env` | Đọc môi trường của tiến trình: biến môi trường, thuộc tính hệ thống, thư mục làm việc, số liệu thống kê JVM |
| `clock` | Đọc đồng hồ hoặc chờ theo đồng hồ: `DateTime::now`, `Timing::sleep` |
| `rand` | Lấy giá trị từ một nguồn ngẫu nhiên |
| `console` | Dùng stdin, stdout hoặc stderr |
| `unknown` | Bất cứ điều gì: trình biên dịch không có thông tin về lời gọi này |

Phương thức Java chưa ai phân loại là `unknown`, không phải `pure`. Một `tool` có lời gọi như vậy phải cho phép `unknown` một cách tường minh.

Còn một hiệu ứng nữa, `mutate`, là nội bộ. Nó có nghĩa là lời gọi ghi vào vùng nhớ tồn tại lâu hơn chính nó: một trường, một phần tử mảng, một collection, một `StringBuilder`. Nó nói về trạng thái của chính chương trình, nên `tool` không bao giờ khai báo nó (`requires { mutate }` là E0079). Biểu thức [hợp đồng](specification.md) không được có nó.

```
$ onionc --effects Counter.on
Counter#set(int): mutate
Counter#get(): pure
Counter#<init>(int): pure
```

Hàm khởi tạo điền vào `this` của chính nó thì không làm biến đổi gì, vì chưa ai khác giữ đối tượng đó. Vì vậy `new Counter(1)` là `pure`.

<!-- en: 69fa931ead -->
## Thông tin đến từ đâu

Trình biên dịch đi kèm một bảng, `onion/effect-table.txt`. Mỗi dòng phân loại một phương thức, hoặc cả một lớp với `*`. Dòng cho một phương thức thắng dòng cho lớp của nó:

```
onion.DateTime#*=pure
onion.DateTime#now=clock
onion.Files#copy=read,write
onion.Cli#parse=console,exec
```

Bảng bao gồm:

- **Toàn bộ thư viện chuẩn.** Các lớp có hiệu ứng là `Files`, `FileWatcher`, `FileResource`, `Proc`, `Http`, `HttpResource`, `Config`, `IO`, `Terminal`, `Cli`, `DateTime`, `Timing`, `Rand`, `OnionMath`, `Archive`, `Db`, `Migration`, `Migrations`, `Schema`, `Seeds`, `Net`, `Server`, `WebApi`, `Sessions`, `RateLimit`, `Hash`, `Crypt`, `Retry`, `Cache`, `Future`, `Concurrent`, `Log` và `ToolCli`. Trong các phương thức mở rộng dựng sẵn, `getOrPut` trên `Map` (`onion.prelude.Extension$Map_K_V`) là `mutate`.
- **Các giá trị và collection thông dụng của JDK**, cùng `java.time`, với các phương thức `now` là `clock`.
- **Truy cập tệp của JDK**: các luồng tệp và `File` trong `java.io`, cùng `java.nio.file.Files`. Các lớp bọc như `BufferedReader` vẫn là `unknown`, vì chúng có thể bọc một socket hoặc `System.in`.
- **Các lời gọi JDK quen thuộc có hiệu ứng**: `System::getenv`, `System::exit`, `Runtime::exec`, `Thread::sleep`, và `PrintStream`, kiểu của `System::out`.

Với các lớp giữ trạng thái có thể thay đổi, như `List`, `Map`, `Set`, `StringBuilder`, `Iterator`, `Matcher` và `StringJoiner`, mặc định là `mutate`. Chỉ những phương thức được biết là không đụng đến đối tượng mới được liệt kê là `pure`, và các hàm khởi tạo cũng vậy. Nhờ đó, phương thức mà một JDK sau này thêm vào không bao giờ bị nhầm là `pure`.

Bảng biết các kiểu, không biết các đối tượng. Một `PrintStream` được tính là `console` ngay cả khi nó ghi vào tệp. Khi điều đó quan trọng, hãy dùng `Files` và `IO`.

<!-- en: da175cbc5d -->
## Thư viện có thể phân loại lời gọi của chính mình

Jar của thư viện có thể mang bảng riêng, cùng định dạng, tại:

```text
META-INF/onion/effect-table.txt
```

Trình biên dịch đọc nó từ mọi jar trên classpath biên dịch: `-classpath`, các dòng `//> using dep` của script, và `[dependencies]` của dự án. Khi đó một `tool` gọi thư viện sẽ khai báo các hiệu ứng thật, như `requires { net, env }`, thay cho `unknown`.

Một hiệu ứng có thể nêu một toán hạng cố định, `effect:operand`:

```text
# Class#method=effect[:operand][,effect[:operand]...]   or   Class#method=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#claude=pure
```

- Toán hạng là mọi thứ từ dấu `:` đầu tiên đến dấu `,` tiếp theo, không kể khoảng trắng xung quanh.
- Nó không được rỗng, và `pure` cùng `unknown` không nhận toán hạng.
- `--plan` hiển thị nó, và `--contract` liệt kê nó trong `staticOperands`, cho mọi lời gọi phương thức đó. Nó được thêm vào các toán hạng đọc từ chính lời gọi (xem [Toán hạng viết rõ trong mã nguồn](../guide/tools.md#operands-the-source-spells-out)).

Trình biên dịch áp dụng các quy tắc sau cho bảng của thư viện:

- **Chỉ các lớp của chính nó.** Một dòng chỉ có hiệu lực nếu tệp của lớp nằm trong cùng jar. Các dòng khác bị bỏ qua, với một cảnh báo cho mỗi jar, **W0018**.
- **Bảng dựng sẵn thắng với `onion.*` và `java.*`.** Thư viện vẫn có thể phân loại một lớp `onion.*` mà bảng dựng sẵn không bao gồm, như `onion.llm.Llm`.
- **Jar đầu tiên trên classpath sở hữu lớp.** Khi hai jar phân loại cùng một lớp, chỉ các dòng của jar đầu tiên có hiệu lực.
- **Bảng sai định dạng bị bỏ qua toàn bộ.** Cảnh báo **W0017** nêu jar và dòng. Các lời gọi vào jar đó lại là `unknown`, nên `tool` dùng nó thất bại với E0077.

Trình biên dịch chỉ đọc các bảng này cho chương trình khai báo `tool`, hoặc với `--effects`. Nó không xem các thư mục trên classpath. `--Wno W0017,W0018` tắt cả hai cảnh báo.

<!-- en: 3b1b297eb1 -->
## Cách tính tập hiệu ứng của một phương thức

Trình biên dịch xem mọi lời gọi trong phần thân và gộp hiệu ứng của chúng:

- Lời gọi đến thư viện lấy hiệu ứng từ bảng.
- Lời gọi đến phương thức hoặc hàm khởi tạo trong chương trình của bạn lấy các hiệu ứng đã tính cho nó, qua bao nhiêu lời gọi cũng được, kể cả đệ quy.
- Lời gọi mà cả hai đều không giải thích được là `unknown`.

Hai trường hợp có thể làm bạn bất ngờ:

- **Lambda** được tính cho phương thức tạo ra nó, không phải cho phương thức gọi nó.
- **Đối số mặc định** được tính cho mỗi nơi gọi bỏ qua nó. Với `def f(n: Long = System::currentTimeMillis())`, `f` là `pure` còn nơi gọi `f()` có `clock`.

Kết quả cho biết một phương thức *có thể* làm gì, chứ không phải nó sẽ làm gì trong một lần chạy. Nhánh không bao giờ chạy vẫn được tính. Câu hỏi là «tôi cho phép điều gì khi chạy cái này?», nên thừa một hiệu ứng thì vô hại, còn thiếu thì không.

<!-- en: 5e3e6e11ef -->
## Những điều không được hứa hẹn

- **Đây không phải sandbox.** Không có gì ngăn một chương trình chạy. Các hiệu ứng có mặt để bạn, hoặc một `tool`, quyết định nó có nên chạy hay không.
- **Reflection, class loader và mã gốc không được theo dõi.** Lời gọi chạm đến chúng là `unknown`.
- **Bảng mô tả thư viện chuẩn như khi phát hành.** Nếu bạn cung cấp lớp của riêng mình tên `onion.Files`, bảng vẫn trả lời thay cho nó.
- **Các toán hạng không đầy đủ.** `--plan` cũng hiển thị các toán hạng nó đọc được trong mã nguồn: máy chủ của một URL literal, một lệnh `Proc`, tên truyền cho `System::getenv`, một đường dẫn literal. Toán hạng không phải literal được in là `(operand not statically known)`, và không bao giờ bị đoán.
