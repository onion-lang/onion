<!-- en: 3e830ef17f -->
# Hướng dẫn phát triển

Cách thay đổi trình biên dịch, thư viện hoặc tài liệu, và cách kiểm tra thay đổi đó.

<!-- en: c6144136c5 -->
## Bắt đầu

<!-- en: 7d19e7915b -->
### Cần chuẩn bị

- JDK 17 trở lên
- Git
- Một trình soạn thảo văn bản. Tiện ích VS Code trong `vscode-onion/` tô màu các tệp `.on`

<!-- en: f915ecbf92 -->
### Sao chép kho mã

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
```

<!-- en: a8f178ac89 -->
### Build dự án

```bash
./build.on build
```

Lệnh này tải các phần phụ thuộc và build trình biên dịch vào `target/standalone/dist`. Trên Windows, hãy chạy `java -jar bootstrap/seed/onion-seed.jar build.on build`. [Build từ mã nguồn](building.md) liệt kê mọi tác vụ.

<!-- en: 0beceb94d8 -->
## Cấu trúc dự án

```
onion/
├── build.on                 # The build, an Onion script
├── bootstrap/seed/          # The compiler that starts the build
├── src/
│   ├── main/
│   │   ├── onion/           # Trees, scanner, standard library and other early sources
│   │   └── onion-late/      # Compiler phases, CLI entry points and other late sources
│   └── test/
│       ├── onion/
│       │   ├── src/         # Shared test helpers
│       │   └── tests/       # Test suites, *_test.on
│       └── run/             # Programs the tests use
├── batteries/               # Optional libraries
├── tools/site/              # The documentation site generator
├── run/                     # Example Onion programs
└── docs/                    # Documentation
```

<!-- en: e6944ed08e -->
## Quy trình phát triển

<!-- en: 36218d9ec0 -->
### 1. Tạo nhánh cho tính năng

```bash
git checkout -b feature/my-new-feature
```

<!-- en: 4b9ec5e013 -->
### 2. Thực hiện thay đổi

Hãy viết thay đổi của trình biên dịch và kiểm thử bằng Onion. Thêm một kiểm thử sẽ thất bại nếu không có thay đổi của bạn.

<!-- en: febd6eea24 -->
### 3. Build

```bash
./build.on build
```

<!-- en: 12e523e77c -->
### 4. Chạy kiểm thử

Trong lúc làm, hãy [chạy các bộ kiểm thử liên quan](building.md#one-suite). Trước khi mở PR, hãy chạy tất cả:

```bash
./build.on test
```

<!-- en: 7077923d57 -->
### 5. Thử bằng tay

```bash
# Run a script
target/standalone/dist/bin/onion run/Hello.on

# Or compile it to class files
target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 6f791bd859 -->
### 6. Giữ đúng phong cách

Theo mã xung quanh: thụt lề 2 dấu cách, mỗi dòng tối đa 120 ký tự.

<!-- en: 4a5fb4daa1 -->
### 7. Commit thay đổi

```bash
git add .
git commit -m "fix(server): answer HEAD for a file"
```

<!-- en: ccaa147498 -->
### 8. Push và tạo PR

```bash
git push origin feature/my-new-feature
```

Sau đó tạo một Pull Request trên GitHub.

<!-- en: 93e0241dcd -->
## Các việc phát triển thường gặp

<!-- en: 567ef6380b -->
### Sửa bộ phân tích cú pháp

Sửa tệp chứa quy tắc trong `src/main/onion-late/onion/compiler/parser/`. Sau đó build và chạy `FastPathParserParity_test.on` cùng `ErrorRecoveryParity_test.on`.

<!-- en: e15621b8b6 -->
### Thêm một tính năng ngôn ngữ

1. Sửa tệp trong `parser/` chứa quy tắc.
2. Sửa `AST.on` và, nếu cần, `TypedAST.on`.
3. Sửa phần kiểm tra kiểu trong `Typing.on` và `typing/`.
4. Sửa phần sinh bytecode trong `backend/BytecodeGenerationPhase.on` và `backend/asm/`.
5. Thêm kiểm thử và chạy `./build.on test-bootstrap`.

Trước khi dùng cú pháp mới trong chính trình biên dịch, hãy build một trình biên dịch hỗ trợ nó và làm mới hạt giống bằng `./build.on update-seed`.

<!-- en: 6a46ef35d0 -->
### Thêm một kiểm thử

Tạo `src/test/onion/tests/MyFeature_test.on`. Bản build chạy mọi tệp `*_test.on` ở đó.

```onion
import { regression.ShellSuite }

class MyFeatureSpec extends ShellSuite {
public:
  def this {
    test("returns the result of main") {
      val source = """
class Answer {
public:
  static def main(args: String[]): Int = 42
}
"""
      assertSuccess(42, runScript(source, "Answer.on"))
    }

    test("rejects a String where an Int is expected") {
      val codes = errorCodes("val x: Int = \"hello\"", "Wrong.on", 10)
      assert(codes.contains("E0000"), codes.toString())
    }
  }
}

new MyFeatureSpec().run()
```

Build trình biên dịch, rồi chạy kiểm thử:

```bash
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/MyFeature_test.on
```

<!-- en: 9169eb11fc -->
### Gỡ lỗi trình biên dịch

Xem một pha đã tạo ra gì:

| Lệnh | Nó cho thấy gì |
|---|---|
| `onionc --dump-ast file.on` | Cây sau khi phân tích cú pháp |
| `onionc --dump-typed-ast file.on` | Bản tóm tắt cây sau khi kiểm tra kiểu |
| `onionc --profile-compile file.on` | Thời gian mỗi pha đã dùng |
| `javap -c -p Name.class` | Bytecode |

Lỗi có mã `I0000` là lỗi của chính trình biên dịch. Thông báo của nó nêu tên pha bị hỏng.

Bạn cũng có thể gắn một trình gỡ lỗi JVM. Lệnh này chờ kết nối ở cổng 5005:

```bash
ONION_JAVA_OPTS=-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005 \
  target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 1079f1f0d1 -->
## Cách tổ chức mã

[Kiến trúc trình biên dịch](../reference/compiler-architecture.md) đi qua từng pha và nêu tên các tệp của mỗi pha.

<!-- en: 966372983f -->
## Chiến lược kiểm thử

Kiểm thử là các lớp Onion dựa trên `onion.test.FunSuite`. Các lớp hỗ trợ trong `src/test/onion/src` mở rộng nó:

| Mở rộng lớp | Để kiểm thử |
|---|---|
| `ShellSuite` | Thứ mà chương trình trả về (`runScript`) hoặc in ra (`captureScript`) |
| `CompilerSuite` | Chẩn đoán: `errorCodes`, `errorMessages`, `errors` |
| `HintSuite` | Một gợi ý trong thông báo tiếng Anh và tiếng Nhật |
| `CliSuite` | Một công cụ dòng lệnh |
| `CorpusSuite` | Các tệp trong kho mã này, như `run/` và `docs/` |

Thông báo lỗi thay đổi theo ngôn ngữ hệ thống, và CI chạy bộ kiểm thử bằng tiếng Anh và tiếng Nhật. Hãy kiểm tra mã lỗi như `E0000`, đừng kiểm tra lời văn của thông báo.

Lần chạy đầy đủ còn biên dịch các chương trình mẫu và các ví dụ trong tài liệu.

<!-- en: 060d66a4f3 -->
## Tài liệu

<!-- en: db6d50f783 -->
### Tài liệu trong mã

Hãy dùng chú thích tài liệu cho các API công khai của Onion.

```onion
/** Return generated classes or diagnostics for the given files. */
def compile(fileNames: String[]): CompilationOutcome = compileDetailed(fileNames).toOutcome()
```

<!-- en: 0c598335f6 -->
### Tài liệu cho người dùng

Sửa trang trong `docs/` và trang tiếng Nhật trong `docs/ja/` trong cùng một PR. Đưa ví dụ mã ở nơi có ích; các kiểm thử sẽ biên dịch nó.

<!-- en: 966f6ea5e7 -->
### Bản dịch

Hãy sửa trang tiếng Anh và trang tiếng Nhật, và để yên các ngôn ngữ khác. Chúng đi theo tiếng Anh từng mục một:

- Mỗi mục đã dịch ghi rõ văn bản tiếng Anh mà nó được dịch từ đó: `<!-- en: 0123456789 -->`.
- Khi mục tiếng Anh thay đổi, trang web hiển thị văn bản tiếng Anh mới ở chỗ đó.
- Vì vậy bản dịch không bao giờ lỗi thời và không bao giờ chặn PR của bạn.

Biên dịch công cụ của trang web một lần, rồi dùng lệnh `translate` của nó:

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
alias site='java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main'
site translate                                # what is left to translate, by language
site translate es                             # put the new English text into the Spanish pages
site translate es guide/shapes.md             # start a new page
site build                                    # check and write the site
```

1. `translate` đánh dấu mỗi mục cần dịch bằng `todo`: `<!-- en: 0123456789 todo -->`.
2. Dịch văn bản bên dưới dấu, rồi xóa từ `todo`. Giữ phần còn lại của dấu.
3. Giữ nguyên mã, liên kết và cấp tiêu đề. Chú thích trong mã có thể được dịch. `site build` báo mọi khác biệt khác.

**Một ngôn ngữ mới** cần ba thứ: mã của nó dưới `translations` trong `docs/site.json`, một tệp `docs/<code>/language.json` có tên ngôn ngữ, các từ trong menu và tiêu đề trang, và một tệp `docs/<code>/index.md`.

<!-- en: 5eba3c031f -->
## Commit và Pull Request

[CONTRIBUTING.md](https://github.com/onion-lang/onion/blob/main/CONTRIBUTING.md) cho biết cách đặt tên commit, một Pull Request cần gì và điều gì xảy ra với nó. Hãy báo vấn đề bảo mật theo hướng dẫn trong [SECURITY.md](https://github.com/onion-lang/onion/blob/main/SECURITY.md), đừng bao giờ báo trong issue.

<!-- en: fe87a5f758 -->
## Quy trình phát hành

[RELEASING.md](../RELEASING.md) liệt kê các bước.

<!-- en: 28b031ee7a -->
## Bước tiếp theo

- [Build từ mã nguồn](building.md) - Hướng dẫn build chi tiết
- [Kiến trúc trình biên dịch](../reference/compiler-architecture.md) - Bên trong trình biên dịch
- [Đặc tả ngôn ngữ](../reference/specification.md) - Chi tiết về ngôn ngữ
