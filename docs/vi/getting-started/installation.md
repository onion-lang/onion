<!-- en: 046cef0142 -->
# Cài đặt

Hướng dẫn này giúp bạn cài đặt và thiết lập ngôn ngữ lập trình Onion trên máy của mình.

<!-- en: baa24277b8 -->
## Cài đặt

Chỉ một lệnh. Không cần Java, không cần quyền quản trị, và chạy được trên máy hoàn toàn mới.

**Linux và macOS**

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh
```

**Windows** (PowerShell)

```powershell
irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1 | iex
```

Mở một terminal mới và thử:

```bash
onion repl          # type Onion, see the result
onion new hello     # start a project
```

Trình cài đặt làm những việc sau:

- **Onion:** tải bản phát hành mới nhất và đối chiếu với mã kiểm tra của bản đó. Bạn có `onion`, `onionc`, `onion-repl`, và `onion-lsp` cho trình soạn thảo.
- **Java:** dùng JDK 17 trở lên của bạn. Nếu chưa có, nó tải một JDK ([Eclipse Temurin](https://adoptium.net/)) mà chỉ Onion dùng. Java của bạn vẫn giữ nguyên.
- **PATH:** thêm các lệnh vào `PATH`, trong tệp khởi động của shell hoặc trong cài đặt người dùng của Windows.

|  | Linux và macOS | Windows |
|---|---|---|
| Nơi cài đặt | `~/.local` | `%LOCALAPPDATA%\Onion` |
| Cập nhật | Chạy lại lệnh đó | Chạy lại lệnh đó |
| Nơi khác | `ONION_INSTALL_DIR` | `ONION_INSTALL_DIR` |
| Một phiên bản nhất định | `--version=0.170.0` | `-Version 0.170.0` |
| Không tải JDK | `--no-jdk` | `-NoJdk` |
| Thêm tiện ích mở rộng VS Code | `--vscode` | `-VSCode` |
| Không đụng đến `PATH` | `--no-modify-path` | `-NoModifyPath` |
| Gỡ Onion | `--uninstall` | `-Uninstall` |

Các tùy chọn đặt ở cuối:

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --uninstall
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -Uninstall
```

<!-- en: 87d4071324 -->
## Các cách cài đặt khác

<!-- en: 8dae5e9d9c -->
### Tải tệp ZIP

Cách này cần JDK 17 trở lên.

1. Tải `onion-dist-<version>.zip` từ [trang phát hành](https://github.com/onion-lang/onion/releases).
2. Giải nén:
   ```bash
   unzip onion-dist-*.zip -d onion-dist
   chmod +x onion-dist/bin/*    # Linux and macOS
   ```
3. Thêm thư mục `bin` trong đó vào `PATH`.

<!-- en: d096ce56f4 -->
### Build từ mã nguồn

Cách này cần JDK 17 trở lên, ngoài ra không cần gì khác.

1. Clone kho mã:
   ```bash
   git clone https://github.com/onion-lang/onion.git
   cd onion
   ```

2. Build bản phân phối. Lần chạy đầu sẽ tải các thư viện phụ thuộc đã cố định phiên bản.
   ```bash
   ./build.on dist
   ```

   Trên Windows, hãy chạy `java -jar bootstrap/seed/onion-seed.jar build.on dist` thay cho lệnh trên.

   Tệp nén là `target/standalone/onion-dist.zip`. Bạn cũng có thể thêm thẳng `target/standalone/dist/bin` vào PATH.

3. Để đóng gói trình biên dịch và các phụ thuộc vào một tệp JAR duy nhất, hãy chạy
   ```bash
   ./build.on assembly
   java -jar target/standalone/onion-assembly.jar --help
   ```

4. Nếu muốn có các lệnh shell trong `~/.local/bin`, hãy chạy trình cài đặt cục bộ:
   ```bash
   ./install.sh --from-source
   ```

<!-- en: cce4f303a1 -->
## Kiểm tra việc cài đặt

Kiểm tra xem Onion đã được cài đúng chưa:

```bash
# If using the distribution
onionc --help
onion repl
onion-repl

# If using the JAR directly
java -jar onion.jar --help
```

<!-- en: ee2d96d297 -->
## Thời gian khởi động và cờ JVM

Mỗi lần chạy, Onion khởi động một JVM, và việc nạp trình biên dịch chiếm phần lớn thời gian đó. Onion giữ các lớp này trong một kho khởi động ([chia sẻ dữ liệu lớp](https://docs.oracle.com/en/java/javase/21/vm/class-data-sharing.html)), nhờ vậy thời gian chạy `run/Hello.on` giảm từ khoảng 0,32 giây xuống 0,15 giây (JDK 21).

Bạn không phải làm gì cả:

- Lần chạy đầu tiên tạo kho này ở chế độ nền, mất khoảng hai giây.
- Sau khi nâng cấp Onion hoặc JDK, lần chạy kế tiếp sẽ tạo kho mới.
- Đó là tệp `lib/onion.jsa` (khoảng 20 MB) cạnh `onion.jar`. Khi bạn không ghi được vào đó, nó được đặt trong thư mục cache của Onion (`$ONION_CACHE_DIR`, hoặc `~/.cache/onion` trên Linux).

`ONION_CDS_ARCHIVE=<path>` đặt kho ở nơi khác, còn `ONION_CDS_ARCHIVE=off` tắt nó.

Các cờ JVM bổ sung đặt trong `ONION_JAVA_OPTS`:

```bash
ONION_JAVA_OPTS="-Xmx4g" onion big-job.on
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005" onion script.on
```

`ONION_DEBUG_STARTUP=1` khiến trình khởi chạy không còn ẩn các thông báo chia sẻ lớp của JVM. Nhờ đó bạn biết được vì sao một kho bị bỏ qua.

<!-- en: 994d935ab4 -->
### Mã hóa của console (Windows)

Trên Windows, `onion`, `onionc`, `onion repl` và các lệnh dự án ghi kết quả và chẩn đoán bằng UTF-8 khi đầu ra không phải console Windows: một pipe, một tệp, hoặc terminal như Git Bash (mintty). Console thật (cmd.exe, PowerShell, Windows Terminal, terminal của VS Code) giữ code page riêng, vốn đã hiển thị đúng. stdout và stderr được xét riêng, nên `onion script.on > out.txt` ghi UTF-8 vào tệp trong khi chẩn đoán trên console vẫn đọc được. Trên các nền tảng khác, chỉ có trường hợp thiếu locale là đáng kể: trong container hoặc dưới cron, Java sẽ biến mọi `é` thành `?`, ở đầu ra, đối số và tên tệp. Khi đó Onion dùng UTF-8. Tệp nguồn được đọc bằng UTF-8 trừ khi `-encoding` chỉ định khác.

Đầu vào chuẩn theo cùng quy tắc: `IO::readLine` và các hàm đọc khác của `IO` giải mã pipe hoặc tệp bằng UTF-8 (`echo 日本語 | onion script.on`), và giải mã console Windows theo code page của nó, trên JDK 17 cũng như JDK 18+. Các nền tảng khác đọc stdin bằng UTF-8, như JDK 18+ vốn đã làm. `onion.Files` và `file"…"` luôn đọc và ghi văn bản bằng UTF-8, bất kể bộ ký tự của nền tảng; với mã hóa khác, `Files::readText`/`writeText` nhận một `java.nio.charset.Charset`.

`ONION_CONSOLE_ENCODING` thay đổi lựa chọn này:

```bash
ONION_CONSOLE_ENCODING=utf-8 onion script.on   # always UTF-8, consoles included (any OS)
ONION_CONSOLE_ENCODING=native onion script.on  # leave it to the JVM, as before
```

Không đặt, hoặc `auto`, là cách hoạt động mô tả ở trên. Để cố định một mã hóa khác, hãy kết hợp `native` với cờ của chính JVM trong `ONION_JAVA_OPTS`: `-Dstdout.encoding=...` và `-Dstderr.encoding=...` trên JDK 19+, `-Dsun.stdout.encoding=...` và `-Dsun.stderr.encoding=...` trên JDK 17 và 18. Đầu vào chuẩn được cố định bằng `-Donion.stdin.encoding=...`, và trình khởi chạy giữ nguyên giá trị đó; với `native`, stdin được giải mã theo bộ ký tự mặc định của JVM như trước.

<!-- en: ba97e5b705 -->
### Daemon biên dịch

Mỗi lần chạy `onionc` đều khởi động JVM, nạp trình biên dịch và biên dịch JIT nó trước khi đến lượt tệp của bạn. Với `ONION_DAEMON=1`, `onionc` chuyển dòng lệnh cho một tiến trình biên dịch thường trú rồi chuyển tiếp kết quả và mã thoát của nó. Tiến trình này khởi động ở lần dùng đầu tiên, mỗi người dùng, JDK và bản cài Onion có một tiến trình. Daemon giữ trình biên dịch đã nóng máy giữa các lần chạy, nên việc biên dịch một tệp thông thường chỉ mất một phần nhỏ thời gian:

```bash
export ONION_DAEMON=1
onionc Hello.on            # starts the daemon the first time, then reuses it
```

Daemon tự dừng sau 30 phút không có việc; `java -cp onion.jar onion.tools.daemon.DaemonClient stop` (hoặc `status`) điều khiển nó bằng tay. Nó lắng nghe trên một Unix domain socket trong thư mục chỉ bạn đọc được (`$XDG_RUNTIME_DIR` hoặc thư mục tạm; đổi bằng `ONION_DAEMON_SOCKET`), vì thế cần Java 16 trở lên. Khi không kết nối được hoặc không khởi động được daemon, `onionc` biên dịch ngay trong tiến trình của mình như trước. `ONION_DAEMON_JAVA_OPTS` thêm cờ JVM cho chính daemon. `onion script.on` cũng dùng nó: daemon biên dịch và trả lại các lớp, còn chương trình vẫn chạy trong tiến trình của bạn như mọi khi.

<!-- en: 663008ccfa -->
## Thiết lập IDE

<!-- en: 0ea7605785 -->
### Visual Studio Code

Tìm "Onion Language" trong mục Extensions, hoặc mở [trang Marketplace của nó](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang). VSCodium, Cursor và Windsurf tìm thấy nó trên [Open VSX](https://open-vsx.org/extension/onion-lang/onion-lang). Khi bạn mở một tệp `.on`, tiện ích cũng đề nghị cài Onion.

Từ terminal, `--vscode` khiến trình cài đặt thêm cả tiện ích, trong bất kỳ trình soạn thảo nào kể trên.

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --vscode
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -VSCode
```

Mở một tệp `.on`, nhấp vào bên trái số dòng để đặt điểm dừng, rồi nhấn F5. Bạn có thông báo lỗi, gợi ý hoàn thành, tìm tham chiếu và trình gỡ lỗi ([language server](../tools/language-server.md)).

- **Nếu Onion nằm ở nơi khác,** hãy đặt `ONION_HOME` là thư mục chứa `bin`, hoặc đặt `onion.serverPath` trong VS Code là đường dẫn đến `onion-lsp`.
- **Để tự thêm tiện ích,** hãy lấy `editors/onion-lang.vsix` trong bản phân phối và chạy `code --install-extension onion-lang.vsix`. Các bản phát hành có tệp này từ 0.171.0 trở đi.

<!-- en: 2d5c74c8b5 -->
### Trình soạn thảo khác

Mọi trình soạn thảo hỗ trợ Language Server Protocol đều có thể khởi động `onion-lsp`. Nó giao tiếp qua đầu vào và đầu ra chuẩn. Xem [Language Server](../tools/language-server.md).

<!-- en: f37e3c5e46 -->
### IntelliJ IDEA

Để phát triển chính trình biên dịch Onion:

Mở thư mục gốc của kho mã và cấu hình một JDK. Chạy `./build.on test` trong terminal để tải các phụ thuộc, build và chạy bộ kiểm thử Onion.

<!-- en: 455dc78d44 -->
## Bước tiếp theo

- [Bài học Hello World](hello-world.md) - Viết chương trình Onion đầu tiên của bạn
- [Hướng dẫn bắt đầu nhanh](quick-start.md) - Tìm hiểu các tính năng thiết yếu
- Dành cho người đã biết [Java](../guide/from-java.md), [Kotlin](../guide/from-kotlin.md) hoặc [Python](../guide/from-python.md)
