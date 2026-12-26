<!-- en: 5688e59e83 -->
# Build từ mã nguồn

Bạn cần Git và JDK phiên bản 17 trở lên. Không phải cài gì khác.

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
./build.on build
target/standalone/dist/bin/onion run/Hello.on
```

Bản build là `build.on`, một script Onion. Trình biên dịch hạt giống có sẵn trong kho mã, `bootstrap/seed/onion-seed.jar`, chạy script này.

Trên Windows, hãy khởi động qua Java:

```powershell
java -jar bootstrap/seed/onion-seed.jar build.on build
target\standalone\dist\bin\onion.bat run\Hello.on
```

<!-- en: bd7e1c7cac -->
## Các tác vụ

Chạy `./build.on <task>` từ thư mục gốc của kho mã.

| Tác vụ | Việc nó làm | Kết quả trong `target/standalone/` |
|---|---|---|
| `build` | Build trình biên dịch, thư viện và các công cụ | `dist/onion.jar`, `dist/lib/`, `dist/bin/` |
| `test` | Chạy `test-onion`, `test-llm` và `test-scripts` | `onion-tests.xml`, `llm-tests.xml` |
| `test-onion` | Kiểm thử trình biên dịch, thư viện và các công cụ | `onion-tests.xml` |
| `test-bootstrap` | Chỉ kiểm tra rằng trình biên dịch tái tạo chính nó giống hệt từng byte. `test-onion` đã bao gồm việc này |  |
| `test-llm` | Build và kiểm thử [thư viện bổ sung LLM](../batteries/llm.md) | `onion-llm.jar`, `llm-tests.xml` |
| `test-scripts` | Kiểm thử các script của kho mã và build trang này |  |
| `assembly` | Đóng gói trình biên dịch cùng các phần phụ thuộc vào một JAR | `onion-assembly.jar` |
| `dist` | Đóng gói bản phân phối | `onion-dist.zip` |
| `maven` | Sắp sẵn những gì một bản phát hành đưa lên Maven Central | `maven/` |
| `release` | Chạy cùng lúc `test`, `assembly` và `dist` | tất cả những mục trên trừ `maven/` |
| `update-seed` | Thay hạt giống bằng trình biên dịch vừa build | `bootstrap/seed/onion-seed.jar` |

Một lần build mất khoảng 15 giây. Toàn bộ bộ kiểm thử mất khoảng 8 phút trên 4 nhân.

| Tùy chọn | Ý nghĩa |
|---|---|
| `--language en` hoặc `--language ja` | Ngôn ngữ hệ thống mà các kiểm thử chạy với. Mặc định là của máy |
| `--offline` | Báo lỗi thay vì tải một phần phụ thuộc còn thiếu |
| `--with-maven` | Đi với `test`, làm cả việc của `maven` |
| `--version X.Y.Z` | Phiên bản mà `maven` ghi, mặc định là `0.0.0-local` |

Lần build đầu tiên tải các phần phụ thuộc từ Maven Central. `project/dependencies.lock` cố định từng phần bằng mã kiểm tra.

Mỗi lần build đều bắt đầu từ mã nguồn nên không có gì phải dọn. Xóa `target` để bỏ mọi kết quả, kể cả các phần phụ thuộc đã tải.

<!-- en: c7fed0a915 -->
## Bản build hoạt động thế nào

1. Hạt giống biên dịch `src/main/onion`.
2. Hạt giống biên dịch `src/main/onion-late` dựa trên các lớp đó.
3. Trình biên dịch mới biên dịch lại cả hai cây. Kết quả chỉ chứa các lớp này.

Cả hai cây Onion chỉ được dùng cú pháp mà hạt giống hiểu. [`src/main/onion/README.md`](https://github.com/onion-lang/onion/blob/main/src/main/onion/README.md) giải thích thứ tự này.

<!-- en: df42b71eff -->
## Dùng kết quả

`target/standalone/dist` là một bản cài đặt hoàn chỉnh:

```bash
export PATH="$PWD/target/standalone/dist/bin:$PATH"
onion run/Hello.on           # run a script
onionc -d /tmp run/Hello.on  # compile to class files
onion repl                   # start the REPL
```

`onion-assembly.jar` chạy độc lập. `java -jar` khởi động trình biên dịch `onionc`. Để chạy một script, hãy nêu điểm vào:

```bash
./build.on assembly
java -jar target/standalone/onion-assembly.jar -d /tmp run/Hello.on
java -cp target/standalone/onion-assembly.jar onion.tools.OnionCli run/Hello.on
```

<!-- en: fc4b6fa5ef -->
## Chạy một bộ kiểm thử {#one-suite}

Hãy build trước. Sau đó biên dịch một lần các lớp hỗ trợ dùng chung, rồi chạy bất kỳ tệp kiểm thử nào như một script:

```bash
./build.on build
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/HelloWorld_test.on
```

- Chạy từ `src/test/onion`; các kiểm thử tìm kho mã từ đó.
- Sau khi thay đổi trình biên dịch, hãy chạy lại `./build.on build` từ thư mục gốc.
- Để dùng tiếng Nhật, hãy đặt `ONION_JAVA_OPTS=-Duser.language=ja`.
- `Db_test.on` còn cần trình điều khiển cơ sở dữ liệu H2. Hãy đặt `CLASSPATH` trỏ tới tệp `h2-*.jar` trong `target/standalone/dependencies`, do `./build.on test-onion` tải về.

<!-- en: 6e1d173384 -->
## Đo hiệu năng

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner
```

Báo cáo được ghi vào `target/readiness/benchmark-v3.json`. Để kiểm tra nhanh rằng phép đo chạy được, hãy dùng thiết lập nhỏ nhất:

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner --warmups 0 --iterations 1
```

Những thứ được đo:

- biên dịch `run/Hello.on`, `run/TodoManager.on` và `run/StatsApp.on` trong một JVM đã nóng máy;
- một tiến trình `onion run/Hello.on` mới, kể cả lúc JVM khởi động và tắt;
- các lần nhập vào một phiên REPL ngày càng lớn;
- biên dịch cùng lúc 20 tệp trong `benchmarks/fixtures/automation-project/`.

Mỗi mục được đo 25 lần với giới hạn 30 giây. Tiến trình mới có 3 lượt làm nóng, các mục khác có 8; `--warmups N` thay đổi tất cả. Báo cáo giữ thời gian thô, trung vị và p95, cùng thiết lập và máy dùng để đo.

Các giới hạn sau là cột mốc thực dụng đầu tiên:

| Phép đo | Trung vị | p95 |
|---|---:|---:|
| Tiến trình `onion Hello.on` mới | 1.5 s | 2.5 s |
| Biên dịch `Hello.on`, đã nóng máy | 150 ms | 300 ms |
| Biên dịch `StatsApp.on`, đã nóng máy | 750 ms | 1.2 s |
| Lần nhập REPL tiếp theo | 100 ms | 250 ms |
| Dự án 20 tệp, khoảng 2.000 dòng | 2.0 s | 3.0 s |

Chúng chỉ bắt buộc trên máy tham chiếu: Ubuntu 24.04 x86-64, Eclipse Adoptium Temurin JDK 21, hai bộ xử lý, 4 GiB bộ nhớ, heap tối đa 2 GiB và G1. Ở đó, kết quả vượt giới hạn làm phép đo thất bại. Ở nơi khác, báo cáo ghi `informational`.

Để xem một lần biên dịch tốn thời gian vào đâu, hãy dùng `--profile-compile`:

```bash
target/standalone/dist/bin/onionc -d /tmp --profile-compile run/Hello.on
```

Còn `benchmarks/runtime/Idioms.on` đo mã được sinh ra. Nó so cách viết tự nhiên với một vòng lặp viết tay; tỉ lệ gần 1 nghĩa là cách viết tự nhiên không tốn thêm gì:

```bash
target/standalone/dist/bin/onion benchmarks/runtime/Idioms.on
```

Máy chủ web có script riêng, để so tốc độ với nginx và để chịu tải nhiều giờ: xem [benchmarks/server](https://github.com/onion-lang/onion/blob/main/benchmarks/server/README.md).

[benchmarks/languages](https://github.com/onion-lang/onion/blob/main/benchmarks/languages/README.md) so các chương trình nhỏ với chính chúng viết bằng Go và Rust.

<!-- en: b0d46fb087 -->
## Xử lý sự cố

| Thông báo | Cần làm gì |
|---|---|
| `run this from the root of the checkout` | Dùng `cd` để vào thư mục chứa `build.on` |
| `Missing offline dependency` | Chạy một lần không có `--offline` |
| `HTTP 429 fetching ...` | Maven Central đang giới hạn địa chỉ của bạn; hãy thử lại sau |
| `Unexpected contents: ...` | Xóa tệp được nêu tên rồi build lại |
| `UnsupportedClassVersionError` | `java -version` cho thấy JDK cũ hơn 17; trên macOS, chạy `export JAVA_HOME=$(/usr/libexec/java_home -v 17)` |

<!-- en: ec0a5212cc -->
## Bước tiếp theo

- [Hướng dẫn phát triển](development.md) - Đóng góp cho Onion
- [Kiến trúc trình biên dịch](../reference/compiler-architecture.md) - Bên trong
- [Kiểm thử](development.md#testing-strategy) - Viết kiểm thử
