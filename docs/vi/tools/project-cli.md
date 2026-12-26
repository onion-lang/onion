<!-- en: 4e04d60125 -->
# CLI dự án

Lệnh `onion` tạo, biên dịch, chạy, kiểm thử và chia sẻ dự án. Dự án là một thư mục có `onion.toml`, mã nguồn trong `src/` và các bài kiểm thử trong `tests/`. Không cần thiết lập gì thêm.

Một tệp đơn lẻ không cần dự án: `onion file.on` [sẽ chạy nó](script-runner.md).

<!-- en: 3513672f8c -->
## Bắt đầu nhanh

```bash
onion new hello
cd hello
onion run
onion test
```

`onion new hello` tạo ra:

```text
hello/
├── onion.toml
├── src/
│   └── main.on
└── tests/
    └── main_test.on
```

Mọi thứ được sinh ra nằm trong `hello/target/`, và `onion clean` sẽ xóa chúng. Lệnh không khởi tạo kho Git và không bao giờ ghi đè lên đường dẫn đã có.

Tệp cấu hình dự án được sinh ra:

```toml
[package]
name = "hello"
version = "0.1.0"
```

Chương trình được sinh ra:

```onion
def main(): void {
  println("Hello, hello!")
}
```

Bài kiểm thử được sinh ra:

```onion
import { onion.test.FunSuite }

class MainSuite extends FunSuite {
public:
  def this {
    test("addition") {
      assertEquals(2 + 2, 4)
    }
  }
}

new MainSuite().run()
```

<!-- en: a7ddca3b26 -->
## Các lệnh

```text
onion help [<command>]
onion new [--web] <name>
onion init [--web] [<name>]
onion build [--verbose]
onion run [--verbose] [-- <arguments...>]
onion test [--verbose] [--coverage] [--report-xml <path>] [<name>...]
onion check [--format text|json|github] [--deny-warnings] [<path>...]
onion debug [--at <place>] [--trace <function>] [...] <source.on> | run | test
onion explain <code>
onion mcp [--read-only]
onion search [<word>...]
onion add [--test] <group:artifact[:version]>
onion add --path <dir>
onion add --git <url> [--tag <tag> | --rev <commit>]
onion remove <name>...
onion outdated
onion update [--major] [<name>...]
onion generate migration <Name> [<column>:<type>...]
onion generate seeds
onion db:migrate [--to <version>] [--no-dump] [--database <url>]
onion db:rollback [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:redo [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:status [--database <url>]
onion db:schema:load [--database <url>]
onion db:schema:dump [--database <url>]
onion db:seed [--database <url>]
onion db:setup [--database <url>]
onion package [--native] [-o <file>]
onion publish [--dry-run | --release]
onion clean
onion doc [-d <dir>] [<source.on>...]
onion fmt [--check] [<path>...]
onion migrate [--check] [-classpath <path>] <path>...
```

<!-- en: 2653884428 -->
### `onion help`

`onion help` liệt kê mọi lệnh, mỗi lệnh một dòng giải thích. `onion help <command>`, hoặc `onion <command> --help`, cho biết cách viết lệnh và ý nghĩa của các tùy chọn:

```text
$ onion help package
Write one jar that runs with java -jar, or one native program.

Usage:
  onion package [--native] [-o <file>]

Options:
  --native             Write a program that needs no Java and starts in milliseconds (needs GraalVM)
  -o <file>            Where to write it
```

Lệnh gõ sai sẽ nhận được gợi ý và kết thúc với mã `2`:

```text
$ onion buidl
error: `buidl` is neither an onion command nor a file.
Did you mean `onion build`?
`onion help` lists the commands.
```

Những gì đứng sau `--` thuộc về chương trình: `onion run -- --help` hiển thị phần trợ giúp của chính chương trình.

<!-- en: 1f5f4633be -->
### `onion init`

Biến thư mục hiện tại thành dự án:

```text
$ cd notes
$ onion init
Created /home/me/notes/src/main.on
Created /home/me/notes/tests/main_test.on
Created /home/me/notes/onion.toml
```

- **Tên** là tên của thư mục, các ký tự khác được đổi thành `-`. `onion init <name>` đặt tên khác.
- **Những gì đã có đều không bị thay đổi.** `src/main.on` chỉ được ghi khi `src/` không có tệp `.on` nào, và `tests/main_test.on` chỉ được ghi khi `tests/` không có bài kiểm thử nào.
- **Các tệp `.on` ngoài `src/`** được liệt kê chứ không bị di chuyển. Hãy tự di chuyển những tệp thuộc về dự án.

<!-- en: 787cf7ca44 -->
### `onion new --web`

Tạo một ứng dụng web: một API JSON có kiểu, một trang dùng API đó và một bài kiểm thử. Xem [Ứng dụng web](../guide/web-apps.md).

- `onion init --web` tạo nó trong thư mục hiện tại.
- Lệnh từ chối và không ghi gì khi `src/`, `tests/` hoặc `web/` đã tồn tại.

<!-- en: 9b0bc14b4d -->
### Khi `onion run` thất bại

Ngoại lệ không được bắt sẽ được báo cùng tệp, dòng và các lời gọi dẫn đến đó. Mã thoát là `1`:

```text
$ onion run
src/ink.on:2: error: IllegalArgumentException: negative count: ink
  2 |   if n < 0 { throw new IllegalArgumentException("negative count: " + name) }
  called from src/main.on:2 (main)
  (onion run --verbose shows the full JVM trace)
```

`--verbose` thêm dấu vết ngăn xếp của Java.

<!-- en: 60fca02759 -->
### `onion test <name>...`

Chỉ chạy các bài kiểm thử có tên chứa một trong những đoạn văn bản đã cho:

```text
$ onion test "adds two"
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
```

- **Nơi tìm kiếm** là tên mà `onion test` in ra: `<file> / <suite> / <test>`. Chữ hoa và chữ thường là khác nhau.
- **Đường dẫn của tệp** chạy cả tệp: `onion test math_test`.
- **Tệp không có bộ kiểm thử** chỉ chạy khi đường dẫn của nó khớp.
- **Không khớp gì là lỗi**, với mã thoát `1`, để tên viết sai không trông như thành công.
- Mọi tệp kiểm thử vẫn được biên dịch. Tệp không biên dịch được chỉ được ghi chú, trừ khi đường dẫn của nó khớp.
- Tệp khai báo bộ kiểm thử được khởi động để tìm các bài kiểm thử của nó, nên mã cấp cao nhất của tệp đó sẽ chạy.

<!-- en: 3e48279e8b -->
### `onion test --report-xml`

Ghi kết quả dưới dạng JUnit XML để CI có thể hiển thị bài kiểm thử nào thất bại:

```bash
onion test --report-xml target/test-reports/junit.xml
```

Phần tóm tắt và mã thoát vẫn như cũ. Báo cáo không ghi được là một lỗi riêng.

<!-- en: d5878a8ef2 -->
### `onion test --coverage`

Cho biết các bài kiểm thử đã chạy những dòng nào của `src/`:

```text
$ onion test --coverage
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
Line coverage: 83.3% (35 of 42 lines)
Wrote /home/me/calc/target/coverage/index.html and /home/me/calc/target/coverage/cobertura.xml
```

| Tệp | Dành cho |
|---|---|
| `target/coverage/index.html` | Con người: tỷ lệ của từng tệp, và mã nguồn của nó với các dòng đã chạy và chưa chạy |
| `target/coverage/cobertura.xml` | CI: định dạng Cobertura mà GitLab, Jenkins, Azure DevOps và Codecov đọc được |

- **Chỉ tính các dòng có mã.** Dòng trống, chú thích hay dấu ngoặc nhọn đóng đều không được tính.
- **Một dòng được tính là đã chạy khi bất kỳ phần mã nào của nó đã chạy.** `if a { b() } else { c() }` trên một dòng không cho biết nhánh nào đã chạy.
- **Khi có tên bài kiểm thử**, báo cáo chỉ bao gồm các bài đó. Mỗi lần chạy sẽ thay thế báo cáo.
- **Không đo:** chính các bài kiểm thử, các phụ thuộc, phần khởi tạo trường, và những chương trình mà bài kiểm thử khởi động dưới dạng tiến trình khác.
- Mã thoát vẫn chỉ cho biết các bài kiểm thử có đạt hay không.

<!-- en: 44bb7890e0 -->
### `onion check`

Tìm lỗi và cảnh báo mà không chạy gì:

```text
$ onion check
src/main.on:3:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  3 | val x: Int = "s"
    |              ~~~
Checked 12 file(s): 1 error(s), 0 warning(s)
```

- **Trong một dự án**, lệnh kiểm tra mọi tệp trong `src/` và `tests/`. `onion build` không biên dịch các bài kiểm thử.
- **Khi có đường dẫn**, lệnh kiểm tra các script và thư mục đó. Tệp của một dự án được kiểm tra cùng cả dự án, còn script thì riêng lẻ.
- **Mã của bạn không chạy,** và không có gì được ghi vào dự án. Các vị từ hợp đồng mà bản dựng đánh giá cũng không được đánh giá: `onion build` vẫn có thể báo `E0113`. Ngoại lệ là các dự án Onion khác mà nó phụ thuộc qua đường dẫn hoặc git: chúng được biên dịch trước, như trong một bản dựng.
- **Mã thoát** là `1` khi có lỗi. `--deny-warnings` khiến nó là `1` cả khi có cảnh báo.
- **`--hook`** dành cho tác tử lập trình, sau mỗi lần chỉnh sửa: [Onion với tác tử AI](ai-agents.md#checking-from-another-agent).

| `--format` | Dành cho |
|---|---|
| `text` | Con người. Đây là mặc định |
| `json` | Chương trình: `diagnostics` chứa tệp, vị trí, mức độ nghiêm trọng, mã và thông báo của từng mục |
| `github` | GitHub Actions, nơi hiển thị mỗi thông báo tại dòng tương ứng của pull request |

<!-- en: bc6826affa -->
### `onion debug`

Chạy dự án (`onion debug run`), các bài kiểm thử của nó (`onion debug test <name>`) hoặc một script, và báo các biến tại ngoại lệ, dòng và hàm. Xem [Gỡ lỗi](../guide/debugging.md#see-the-variables-without-stepping).

<!-- en: 16ffc11f1b -->
### `onion explain`

Cho biết ý nghĩa của mã lỗi hoặc mã cảnh báo, lấy từ tài liệu của phiên bản đã cài:

```text
$ onion explain E0066
`E0066` — Raw generic type not allowed

A generic type was used without type arguments. ...
```

Lệnh không cần mạng. Với thiết lập ngôn ngữ tiếng Nhật, văn bản là tiếng Nhật.

<!-- en: 600cb420d4 -->
### `onion mcp`

Khởi động một máy chủ Model Context Protocol để tác tử AI có thể kiểm tra và chạy mã Onion cũng như tra cứu. Xem [Onion với tác tử AI](ai-agents.md).

<!-- en: 996cf12e09 -->
### `onion search`

Tìm thư viện Onion trong một danh sách công khai và in lệnh thêm từng thư viện:

```text
$ onion search claude
onion-llm - Calls Claude and reads the answer back as a typed record
  https://github.com/onion-lang/onion
  onion add org.onion-lang:onion-llm
```

- **Mọi từ đều phải khớp** với tên, mô tả hoặc địa chỉ. Chữ hoa và chữ thường như nhau. Khi không có từ nào, toàn bộ danh sách được in ra.
- **Chỉ liệt kê thư viện Onion.** Với thư viện Java, hãy tìm trên [central.sonatype.com](https://central.sonatype.com).
- **Để thêm thư viện của bạn**, hãy mở một pull request thêm vài dòng vào [libraries.toml](https://github.com/onion-lang/onion/blob/main/libraries.toml). Thư viện phải có trên Maven Central, hoặc trong một kho git có thẻ phiên bản. Có tên trong danh sách không có nghĩa là mã đã được xem xét.

<!-- en: 43cd83827d -->
### `onion add`

Thêm một phụ thuộc vào `onion.toml`:

```text
$ onion add com.google.code.gson:gson
Resolving com.google.code.gson:gson:2.15.0
Added "com.google.code.gson:gson" = "2.15.0"
$ onion add --path ../greeter
Added greeter = { path = "../greeter" }
```

- **Khi không có phiên bản**, lệnh lấy phiên bản mới nhất không phải bản phát hành trước, từ các kho của dự án rồi đến Maven Central. `group:artifact:version` chỉ định một phiên bản.
- **Lệnh kiểm tra trước.** Thư viện không phân giải được thì không thay đổi gì.
- **Thư viện đã có sẵn** nhận phiên bản mới ngay tại chỗ.
- **`--test`** thêm nó [chỉ cho các bài kiểm thử](#test-dependencies).
- **`--path <dir>`** thêm [một dự án Onion khác](#another-project-by-path) bằng tên riêng của nó.
- **`--git <url>`** thêm [một dự án Onion trong kho git](#a-project-from-git) bằng tên riêng của nó. Lệnh lấy thẻ phiên bản mới nhất, chẳng hạn `v1.2.0`; `--tag` và `--rev` chỉ định một thẻ hoặc commit.
- **Phần còn lại của tệp giữ nguyên**, kể cả chú thích.

`onion.lock` được cập nhật ở lần `build`, `run` hoặc `test` tiếp theo.

<!-- en: 3205442b29 -->
### `onion outdated`, `onion update`

`outdated` liệt kê các phụ thuộc có phiên bản mới hơn. `update` lấy những phiên bản không nên làm hỏng mã của bạn:

```text
$ onion outdated
Library                    Now       Compatible  Newest
com.google.code.gson:gson  2.10.1    2.15.0      2.15.0
com.google.guava:guava     31.1-jre  -           33.8.0-jre
$ onion update
Changed com.google.code.gson:gson from 2.10.1 to 2.15.0
com.google.guava:guava 33.8.0-jre may break your code. To take it: onion update --major com.google.guava:guava
```

- **Tương thích** nghĩa là cùng số đầu tiên: từ 2.10 lên 2.15. Trước 1.0, nghĩa là cùng hai số đầu tiên: từ 0.4.1 lên 0.4.9. Đây là quy ước; một thư viện có thể không tuân theo, nên hãy chạy các bài kiểm thử của bạn.
- **`--major`** lấy phiên bản mới nhất, dù số của nó là gì.
- **Tên** giới hạn việc cập nhật: `onion update gson`. Hãy viết `group:artifact` khi hai thư viện có cùng tên ngắn.
- **Tất cả hoặc không gì cả.** Nếu các phiên bản mới không thể phân giải cùng nhau, `onion.toml` giữ nguyên như cũ.
- **Phụ thuộc git** chuyển sang thẻ phiên bản mới hơn. Phụ thuộc có `rev`, hoặc có `path`, thì được giữ nguyên.
- **Bản phát hành trước bị bỏ qua**, trừ khi bạn đang dùng một bản như vậy. Biến thể vẫn là chính nó: `-jre` không bao giờ thành `-android`.

<!-- en: 2a9c845e1d -->
### `onion remove`

Bỏ các phụ thuộc khỏi `onion.toml`:

```text
$ onion remove gson
Removed "com.google.code.gson:gson" = "2.15.0"
```

<!-- en: 74f9f7421d -->
### `onion generate migration`, `onion db:`

Thay đổi các bảng của cơ sở dữ liệu từng bước một. [Hướng dẫn cơ sở dữ liệu](../guide/database.md#change-the-schema) cho thấy cách dùng, còn [tài liệu tham khảo](../reference/stdlib.md#schema-migrations) cho biết một migration có thể viết gì.

```text
$ onion generate migration AddEmailToUsers email:string:uniq
Created db/migrate/20261223093000_add_email_to_users.on
$ onion db:migrate --database jdbc:sqlite:app.db
```

- **Tên cho biết phải viết gì.** `Create<Table>`, `Add<What>To<Table>` và `Remove<What>From<Table>` dùng các cột. Mọi tên khác cho một `change` rỗng.
- **Một cột** có dạng `<name>:<type>`. `!` sau kiểu sẽ cấm NULL. `:index` hoặc `:uniq` ở cuối thêm chỉ mục. Các kiểu là `string`, `text`, `integer`, `bigint`, `float`, `decimal`, `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` và `references`.
- **Tên tệp** gồm thời gian theo UTC và tên lớp. Bản dựng thất bại khi lớp có tên khác.
- **Cơ sở dữ liệu** là `--database <url>`, nếu không có thì là `DATABASE_URL`. Cả hai đều nhận địa chỉ JDBC, `postgres://user:password@host/name`, `mysql://...`, `mariadb://...` hoặc `sqlite:<file>`. Trình điều khiển của nó phải có trong `[dependencies]`.
- `db:migrate --to <version>` tiến hoặc lùi đến một phiên bản. `--to 0` hoàn tác tất cả.
- `db:rollback` và `db:migrate:redo` nhận `--steps <n>`.
- **`db/schema.on`** được ghi sau mỗi lệnh trong ba lệnh này khi các bảng đã thay đổi. `--no-dump` không đụng đến nó, dành cho máy chủ không có cây mã nguồn. `db:schema:dump` ghi nó bất cứ lúc nào.
- `db:schema:load` tạo các bảng của `db/schema.on` trong một cơ sở dữ liệu trống. `db:seed` chạy `db/seeds.on`, tệp do `onion generate seeds` tạo ra. `db:setup` làm cả hai.
- `--verbose` thêm dấu vết ngăn xếp của Java vào lỗi.

<!-- en: 6ad80e04ef -->
### `onion package`

Ghi dự án thành một jar chỉ cần Java, phiên bản 17 trở lên, để chạy. Nơi chạy không cần cài Onion:

```text
$ onion package
Packaged /home/me/hello/target/hello-0.1.0.jar
$ java -jar target/hello-0.1.0.jar
Hello, hello!
```

- **Tệp** là `target/<name>-<version>.jar`. `-o <file.jar>` ghi nó ở nơi khác, tính từ thư mục hiện tại.
- **Jar chứa** các lớp của dự án, các phụ thuộc đã phân giải và thư viện thời gian chạy của Onion. Trình biên dịch không được đưa vào.
- **Nó khởi động đúng thứ mà `onion run` khởi động**, nên dự án cần đúng một [điểm vào](#entrypoint-convention). Các đối số đi thẳng đến chương trình: `java -jar app.jar --help`.
- **Mã thoát** là `1` khi `main` trả về một số khác không hoặc ném ngoại lệ. Ngoại lệ không được bắt sẽ in dấu vết ngăn xếp của Java.
- **Cùng đầu vào cho ra cùng các byte.** Các mục có thời gian và thứ tự cố định.

Các jar phụ thuộc được gộp vào một jar duy nhất:

| Có trong nhiều hơn một jar | Điều xảy ra |
|---|---|
| `META-INF/services/*` | Các danh sách nhà cung cấp được nối lại |
| Mọi tệp khác | Tệp đầu tiên thắng, theo thứ tự classpath |
| Chữ ký, tệp manifest hoặc `module-info.class` của một jar | Bị bỏ ra |

<!-- en: bfd8c085e9 -->
#### Chương trình gốc

`onion package --native` ghi ra một tệp thực thi không cần Java và khởi động trong vài mili giây:

```text
$ onion package --native
Building hello with native-image. This takes a minute or two.
Packaged /home/me/hello/target/hello
$ ./target/hello
Hello, hello!
```

Lệnh cần `native-image` của [GraalVM](https://www.graalvm.org/downloads/) cho JDK 21 trở lên. Onion tìm trong `GRAALVM_HOME`, rồi `JAVA_HOME`, rồi trên `PATH`.

|  | `onion package` | `onion package --native` |
|---|---|---|
| Chạy trên | Mọi hệ thống có Java 17 | Hệ thống và bộ xử lý nơi nó được biên dịch |
| Khởi động | Khoảng 0,1 giây trở lên | Vài mili giây |
| Tính toán dài | Nhanh hơn: JVM tối ưu trong khi chạy | Thường chậm hơn |
| Phù hợp với | Máy chủ, công việc xử lý dữ liệu | Công cụ dòng lệnh, container nhỏ |

**Thư viện tìm lớp theo tên có thể thất bại khi chạy.** Nhiều thư viện mang sẵn các danh sách mà `native-image` cần. Với thư viện không có, xem [hướng dẫn của nó](https://www.graalvm.org/latest/reference-manual/native-image/metadata/). Thư viện của chính Onion, record và JSON không cần gì.

<!-- en: f17562d822 -->
### `onion publish`

Đưa thư viện lên Maven Central, nơi ai cũng có thể thêm nó bằng `onion add group:name`. Để chia sẻ mà không cần tài khoản, [một kho git](#a-project-from-git) là đủ.

**Một lần duy nhất:**

1. Đăng nhập tại [central.sonatype.com](https://central.sonatype.com) và xác minh một không gian tên. Đăng nhập bằng GitHub cho bạn `io.github.<user>`.
2. Tạo một token người dùng tại [central.sonatype.com/usertoken](https://central.sonatype.com/usertoken). Đặt `CENTRAL_USERNAME` và `CENTRAL_PASSWORD` bằng hai nửa của nó.
3. Tạo khóa GPG bằng `gpg --gen-key` và gửi nửa công khai đến một máy chủ khóa: `gpg --keyserver keyserver.ubuntu.com --send-keys <key id>`. `gpg` sẽ hỏi cụm mật khẩu; hãy đặt `PGP_PASSPHRASE` ở nơi nó không thể hỏi, như trong CI.
4. Cho biết thư viện là gì trong `onion.toml`. Mọi khóa đều bắt buộc:

```toml
[publish]
group = "io.github.someone"
description = "Greets people"
license = "MIT"                      # an SPDX name; "MIT OR Apache-2.0" for a choice
repository = "https://github.com/someone/greeter"
developer = "Some One"
```

**Với mỗi phiên bản:**

```text
$ onion publish --dry-run
Checked io.github.someone:greeter:1.0.0. Nothing was signed or uploaded:
  target/publish/io/github/someone/greeter/1.0.0/greeter-1.0.0.jar
  ...
$ onion publish
Uploaded io.github.someone:greeter:1.0.0 as deployment 2f6c...
Maven Central accepted io.github.someone:greeter:1.0.0. Press Publish to release it, for good: https://central.sonatype.com/publishing/deployments
```

- **Bản phát hành là vĩnh viễn.** Không thể thay đổi hay xóa. Vì vậy `onion publish` dừng trước bước cuối cùng, và bạn nhấn Publish trên trang web. `--release` làm luôn bước đó.
- **`--dry-run`** không cần tài khoản và không cần khóa. Khi đó `target/publish` là một kho Maven: hãy ghi URL `file:` của nó trong [`[[repositories]]`](#repositories) của một dự án khác để thử thư viện.
- **Những gì được xuất bản:** các lớp, một POM có các phụ thuộc, mã nguồn, và các trang do `onion doc` tạo ra. Người dùng có thể gọi các hàm cấp cao nhất của thư viện theo tên.
- **Mọi tệp đều cần `module`.** Nếu không, một lớp có thể xung đột với lớp của thư viện khác.
- **Chương trình của chính dự án không được đưa vào:** đó là tệp mà `onion run` khởi động. Thư viện không được dùng nó.
- **Các phụ thuộc cũng phải được xuất bản.** Phụ thuộc `path` và `git` cùng các bản snapshot bị từ chối.

<!-- en: db99ae7e8c -->
### `onion fmt`

Dọn gọn khoảng trắng. Trong một dự án, lệnh định dạng mọi thứ trong `src/` và `tests/`:

```bash
onion fmt
```

Khi có đường dẫn, lệnh định dạng các tệp và thư mục đó, kể cả ngoài dự án:

```bash
onion fmt scripts/
```

`--check` không ghi gì, liệt kê các tệp sẽ thay đổi, và kết thúc với mã `1` nếu có. Hãy dùng nó trong CI:

```bash
onion fmt --check
```

| Những gì nó thay đổi | Trước | Sau |
|---|---|---|
| Khoảng trắng trước dấu phẩy hoặc dấu chấm | `f(a , b)` | `f(a, b)` |
| Khoảng trắng sau dấu trừ | `f(- 1)` | `f(-1)` |
| Thiếu ký tự xuống dòng ở cuối tệp |  | được thêm |

Mọi thứ khác giữ nguyên từng byte:

- **Thụt lề.** Một dòng có thể tiếp nối dòng trên mà không cần dấu ngoặc, nên không thể suy ra thụt lề đúng từ các dấu ngoặc nhọn.
- **Ngắt dòng.** Ngắt dòng có thể kết thúc một câu lệnh, nên di chuyển nó có thể làm thay đổi chương trình.
- **Khoảng trắng quanh dấu ngoặc.** Chúng thường dùng để canh thẳng các cột.

Trước khi ghi một tệp, lệnh kiểm tra rằng văn bản mới có cùng các token và chú thích như văn bản cũ. Nếu không, tệp giữ nguyên như cũ và lệnh báo một lỗi của chính nó.

<!-- en: c649cc5f66 -->
### `onion migrate`

Viết lại mã mà một phiên bản Onion cũ chấp nhận để nó biên dịch được ngày nay. Lệnh thay đổi tệp ngay tại chỗ và in từng thay đổi:

```bash
onion migrate scripts/
```

```text
scripts/old.on:5:3: ret -> yield
Migrated 1 of 4 file(s)
```

| Nội dung | Trước | Sau |
|---|---|---|
| Khớp mẫu | `select n { case 1, 2: a() else: b() }` | `n match { case 1 \| 2 => a() case _ => b() }` |
| Chính đối tượng | `self` | `this` |
| Kiểu hàm | `Function1[Int, Int]` | `Int -> Int` |
| Giá trị cuối của khối `do` | `ret a + b` | `yield a + b` |
| Số nguyên ngẫu nhiên | `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)` |
| `law` của record | `law rt(p: Pt) { e }` | `public: static def rt(p: Pt): Boolean ensures result = e` |
| `example` | `example { e }` | `static def example1(): Boolean ensures result = e` |

- **Hãy đưa các tệp của cùng một chương trình vào cùng lúc:** `onion migrate src/ tests/`. Hãy chuyển đổi từng script không liên quan một. Trong thư mục, lệnh tìm các tệp `.on`.
- **`--check`** không ghi gì, in ra những gì sẽ thay đổi, và kết thúc với mã `1` nếu có thay đổi.
- **Chỉ mã thay đổi.** Chuỗi, chú thích và khoảng trắng giữ nguyên. Mã bên trong `#{...}` của chuỗi cũng được thay đổi.
- **Trình biên dịch quyết định.** Khi một từ cũ như `ret` hoặc `self` có thể là tên do bạn đặt, tệp chỉ được thay đổi nếu nó không biên dịch được như đang viết và biên dịch được sau khi sửa.
- **Lệnh không đoán.** Những gì không quyết định được sẽ được in ra cùng số dòng và lỗi của trình biên dịch, còn tệp giữ nguyên như cũ. Khi đó mã thoát là `1`. Hãy sửa lỗi đó, hoặc tự sửa dòng bằng tay.
- **`-classpath <path>`** chỉ ra các lớp đến từ nơi khác, chẳng hạn jar của một thư viện.

[Chuyển sang 1.0](../migration/pre-1.0.md) giải thích mọi thay đổi, kể cả những thay đổi không được viết lại tự động.

<!-- en: 535f6fe38b -->
### `onion doc`

Ghi tài liệu API dưới dạng HTML. Trong một dự án, lệnh ghi tài liệu của `src/` vào `target/doc`:

```bash
onion doc
```

`-d <dir>` ghi ở nơi khác. Với các tệp nguồn, lệnh cũng dùng được ngoài dự án:

```bash
onion doc -d api src/main.on src/util.on
```

Các trang hiển thị chú thích `/** … */` trên lớp, giao diện, record, enum và phương thức.

<!-- en: 41bb212611 -->
### Nơi các lệnh hoạt động, và mã thoát

Các lệnh dự án tìm `onion.toml` trong thư mục hiện tại rồi lần lượt trong từng thư mục cấp trên. Vì vậy chúng cũng dùng được từ `src/` hoặc bất kỳ thư mục nào khác của dự án.

| Mã thoát | Ý nghĩa |
|---|---|
| `0` | Thành công |
| `1` | Dự án, tệp cấu hình dự án, bản dựng, một bài kiểm thử hoặc chương trình thất bại |
| `2` | Dòng lệnh sai |

<!-- en: 7cea14741c -->
## Tệp cấu hình dự án

`onion.toml` cần `[package]` với hai khóa:

- `name`: một chữ cái, sau đó là chữ cái, chữ số, `_` và `-`.
- `version`: một phiên bản [SemVer 2.0](https://semver.org/spec/v2.0.0.html), chẳng hạn `0.1.0`.

Khóa hoặc bảng mà Onion không biết là lỗi, nên tên viết sai không bị bỏ sót.

<!-- en: 08007a2308 -->
### `[dependencies]`

Các thư viện từ Maven, mỗi dòng một thư viện, dưới dạng `"group:artifact" = "version"`:

```toml
[package]
name = "report"
version = "0.1.0"

[dependencies]
"org.postgresql:postgresql" = "42.7.3"
"com.fasterxml.jackson.core:jackson-databind" = "2.17.0"
```

- **Hãy đặt tên trong dấu nháy,** vì nó chứa dấu hai chấm.
- **Phiên bản phải chính xác.** Khoảng phiên bản (`[1.0,2.0)`), `1.+`, `LATEST`, `RELEASE` và `latest.*` là lỗi. Phiên bản `-SNAPSHOT` được chấp nhận.
- **Các thư viện mà một thư viện cần** sẽ đi kèm, cả khi biên dịch lẫn khi chạy.
- **Thư viện không tìm thấy** làm bản dựng thất bại, với thông báo nêu tên nó.

Một script đơn lẻ thì viết `//> using dep "group:artifact:version"` ở đầu tệp: xem [Trình chạy script](script-runner.md).

<!-- en: 8ac4858a26 -->
### `[test-dependencies]`

Các thư viện chỉ các bài kiểm thử dùng, viết như trong `[dependencies]`:

```toml
[test-dependencies]
"com.h2database:h2" = "2.3.232"
```

`onion add --test com.h2database:h2` viết mục này giúp bạn.

- **`onion test` và `onion check`** dùng chúng cho các tệp trong `tests/`, và trình soạn thảo cũng vậy.
- **`build`, `run`, `package` và `publish`** bỏ qua chúng. Chúng không được tải về, không nằm trong jar đóng gói, và không đòi hỏi ở người dùng thư viện của bạn.
- **Phiên bản của chương trình thắng.** Khi cả hai cần cùng một thư viện, các bài kiểm thử chạy với phiên bản mà chương trình chạy. Lần chạy đầu tiên in một ghi chú khi đó không phải phiên bản bạn đã viết.
- **`onion.lock` cố định chúng** trong một phần riêng, `[test]`. Khi `[dependencies]` thay đổi, phần đó bị bỏ, nên hãy chạy `onion test` trước khi commit tệp.
- Một thư viện nằm trong cả hai bảng là lỗi. Dự án theo đường dẫn hoặc git cũng vậy: hãy viết nó trong `[dependencies]`.

<!-- en: bc5451d4ac -->
### Một dự án khác theo đường dẫn

`[dependencies]` cũng có thể chỉ ra một dự án Onion khác bằng thư mục của nó:

```toml
[dependencies]
greeter = { path = "../greeter" }
```

Khóa là `name` trong `onion.toml` của dự án đó. Đường dẫn tính từ `onion.toml` của dự án này.

```onion
// greeter/src/greet.on
def shout(s: String): String = s.toUpperCase()

// app/src/main.on
println(shout("hello"))
```

- **Những gì bạn có thể dùng:** các lớp của nó, và các hàm cấp cao nhất theo tên. Các hàm trong chương trình của chính nó (tệp mà `onion run` sẽ khởi động) không được đưa vào.
- **Khi nào nó được biên dịch:** `build`, `run`, `test` và `package` biên dịch nó trước, như `onion build` trong thư mục của nó. Thay đổi ở đó cũng khiến dự án này được biên dịch lại.
- **Các phụ thuộc của chính nó đi kèm**, cả đường dẫn lẫn tọa độ Maven. `onion.lock` của dự án này ghi lại các phụ thuộc Maven. Khi hai dự án yêu cầu các phiên bản khác nhau của một thư viện, phiên bản mới hơn được dùng.
- **Tên lớp phải khác nhau.** Một lớp có trong cả hai dự án là lỗi và được nêu tên. Mã cấp cao nhất của một tệp được tính là một lớp: `util.on` trong cả hai dự án xung đột dưới tên `utilMain`. Hãy đổi tên một tệp, hoặc bắt đầu nó bằng `module <name>`. Hai chương trình `src/main.on` thì không sao, miễn là không có gì khác dùng chương trình của thư viện.
- Các dự án phụ thuộc vòng tròn vào nhau là lỗi.

<!-- en: 78750e408d -->
### Dự án từ git

Một dự án Onion trong kho git cũng có thể là phụ thuộc. Không ai phải xuất bản nó ở đâu cả:

```toml
[dependencies]
greeter = { git = "https://github.com/someone/greeter", tag = "v1.0.0" }
```

```text
$ onion run
Fetching https://github.com/someone/greeter v1.0.0
Hello, app
```

Nó được dùng như [dự án chỉ ra bằng đường dẫn](#another-project-by-path). Để chia sẻ thư viện theo cách này, hãy push nó với `onion.toml` ở cấp cao nhất của kho, và gắn thẻ cho commit.

- **`tag` hoặc `rev`:** hãy đưa ra một trong hai. `rev` là một commit đầy đủ, 40 chữ số thập lục phân. Nhánh không được chấp nhận, vì nó di chuyển.
- **URL** là `https://`, `ssh://`, `git@host:path` hoặc `file://`. Kho riêng tư hoạt động với khóa ssh và trình hỗ trợ thông tin đăng nhập git của chính bạn. Mật khẩu trong URL bị từ chối.
- **`onion.lock` ghi lại commit** của mỗi thẻ. Thẻ bị di chuyển sau đó không thay đổi gì cho đến khi bạn xóa `onion.lock`.
- **Phải cài lệnh `git`.** Lệnh chỉ được dùng cho commit mà máy này chưa có. Các tệp được giữ trong thư mục bộ nhớ đệm của Onion, nên `onion clean` không khiến phải tải lại.
- **Hai thư viện yêu cầu các phiên bản khác nhau** của một thư viện thứ ba là lỗi. Hãy thêm phiên bản cần dùng vào `[dependencies]` của chính bạn; mục của bạn thắng. Nó cũng có thể là một `path`, để thử thay đổi của riêng bạn.
- Một thư viện chỉ có thể chỉ ra các dự án khác theo đường dẫn bên trong kho của chính nó. Submodule của git không được tải về, và liên kết tượng trưng không được theo.

<!-- en: 60f921ed58 -->
### `[[repositories]]`

Các kho Maven khác. Chúng được tìm theo thứ tự đã viết, **trước** Maven Central:

```toml
[[repositories]]
url = "https://nexus.example.com/repository/maven-public"
```

URL là tuyệt đối và bắt đầu bằng `http`, `https` hoặc `file`. Viết một `[[repositories]]` cho mỗi kho.

<!-- en: 8794df4ab6 -->
### Nơi lưu các thư viện

Các thư viện đã tải được giữ trong `ivy/` dưới thư mục bộ nhớ đệm của Onion, và mọi dự án đều dùng chúng. `ONION_CACHE_DIR` chuyển thư mục đó đi nơi khác. Thư viện từ kho `file` được dùng ngay tại chỗ của nó.

<!-- en: 59a8163c6b -->
### `onion.lock`

Bản dựng ghi `onion.lock` bên cạnh `onion.toml`. **Hãy commit nó**, và mọi người sẽ biên dịch với cùng các thư viện.

- **Nó ghi lại** phiên bản và SHA-256 của mọi thư viện, kể cả những thư viện mà các thư viện của bạn cần.
- **Nó được ghi lại từ đầu** khi bạn đổi một phiên bản trong `[dependencies]` hoặc một kho. Đổi thứ tự các dòng thì không tính.
- **Với một [phụ thuộc git](#a-project-from-git)**, nó giữ commit mà thẻ đã trỏ đến.
- **`onion clean` không đụng đến nó.**
- **Không cần mạng** sau khi một bản dựng đã tìm thấy các thư viện, cho đến khi tệp khóa thay đổi, thiếu một tệp thư viện, hoặc bạn chạy `onion clean`.

Bản dựng dừng khi nội dung của một tệp không đúng với tệp khóa:

```text
error: Resolved dependencies do not match onion.lock:
different bytes for the same file:
  postgresql-42.7.3.jar
    locked 8f3a...
    found  1c90...
A published version's bytes should never change. Check the repository, or delete onion.lock
to accept what it is serving now.
```

Nó cũng dừng khi các phiên bản khác nhau:

```text
error: Resolved dependencies do not match onion.lock:
not in the lock: lib-2.0.0.jar
missing: lib-1.0.0.jar
resolved versions differ from the lock:
  com.example:lib  locked 1.0.0  resolved 2.0.0
The artifacts resolved differently from the ones the lock records; no file's bytes changed.
Delete onion.lock to resolve again and record the new answer.
```

<!-- en: a698bd8575 -->
## Bố cục mã nguồn

| Tệp | Là |
|---|---|
| `src/**/*.on` | Chương trình. Cần ít nhất một tệp |
| `db/migrate/`, `db/schema.on`, `db/seeds.on` | Cũng là một phần của chương trình: [cơ sở dữ liệu](../guide/database.md) |
| `tests/**/*_test.on` | Các bài kiểm thử. Không có cũng được |

Liên kết tượng trưng không được theo.

<!-- en: d647ebb9d6 -->
## Bộ nhớ đệm bản dựng

`onion build` biên dịch dự án một lần và giữ kết quả trong `target/`. `run` và `test` cũng dùng nó:

```text
$ onion build
Built hello (1 classes)
$ onion build
Built hello (cached)
```

- **Mọi thứ được biên dịch lại** khi một tệp nguồn, `onion.toml`, một thư viện, phiên bản Java hoặc chính Onion thay đổi. Bạn không bao giờ cần `onion clean` cho việc đó.
- **Bản dựng thất bại** giữ lại các lớp của lần thành công gần nhất.

<!-- en: 11ca4b4626 -->
## Quy ước điểm vào

`onion run` khởi động tệp duy nhất trong `src/` là một chương trình:

1. `src/main.on`, khi nó có câu lệnh ở cấp cao nhất, như `println("hi")` hoặc `val n = 1`.
2. Tệp khai báo hàm cấp cao nhất `main`.
3. Tệp khai báo một `tool` ở cấp cao nhất, và không có `main` lẫn câu lệnh nào ở cấp cao nhất.

Khi không có tệp như vậy, hoặc có nhiều hơn một, lệnh dừng và cho biết đã tìm thấy gì.

Các đối số sau `--` đi đến chương trình. Khi đó một [tool](../guide/tools.md) trả lời như trong script:

```text
$ onion run -- --help
usage: meeting-summary <notes> <out>
  ...
$ onion run -- samples/notes.md out.json --plan
plan: `summarize` would
  read    derived from notes = samples/notes.md
  write   derived from out = out.json
  ...
```

Dòng cách dùng hiển thị tên của dự án.

<!-- en: 58c0e45301 -->
## Kiểm thử

<!-- en: 4448331518 -->
### Bài kiểm thử có tên trong Onion

Lưu đoạn này thành `tests/math_test.on` rồi chạy `onion test`. Thư viện chuẩn có sẵn `onion.test.FunSuite`. Không cần khung kiểm thử bên ngoài.

```onion
import { onion.test.FunSuite }

class MathSuite extends FunSuite {
public:
  def this {
    test("adds two integers") {
      assertEquals(2 + 3, 5)
    }

    test("rejects invalid input") {
      val error = intercept(IllegalArgumentException::class) {
        throw new IllegalArgumentException("negative size")
      }
      assertEquals(error.getMessage(), "negative size")
    }
  }
}

new MathSuite().run()
```

Hàm khởi tạo đăng ký các trường hợp. `run()` thực thi chúng theo thứ tự khai báo. Một khẳng định thất bại không ngăn trường hợp tiếp theo chạy. Mỗi trường hợp có kết quả riêng trong terminal và trong `--report-xml`. Cả tệp dùng chung một bản ghi đầu ra, hiển thị một lần khi thất bại hoặc với `--verbose`.

- `assert(condition)` nhận một thông báo tùy chọn. `fail(message)` thất bại ngay lập tức.
- `assertEquals(actual, expected)` và `assertNotEquals(actual, expected)` so sánh giá trị, kể cả mảng.
- `intercept(ExceptionType::class) { ... }` trả về ngoại lệ khớp. Ngoại lệ khác, hoặc không có ngoại lệ, làm bài kiểm thử thất bại.
- Ghi đè `beforeAll()`, `beforeEach()`, `afterEach()` hoặc `afterAll()` để chuẩn bị và dọn dẹp. Việc dọn dẹp chạy cả khi thất bại.
- `evaluate()` trả về từng kết quả mà không in ra. Với CLI, hãy dùng `run()`.
- Chạy một tệp độc lập bằng `onion tests/math_test.on`. Nó ném thất bại đầu tiên sau khi mọi trường hợp đã chạy.
- Một thất bại hiển thị thông báo và dòng trong mã nguồn của bạn. Truyền `--stacktrace` cho `onion` để có dấu vết JVM đầy đủ.

<!-- en: 893f229005 -->
### Kiểm thử theo tệp

Tệp kiểm thử không cần bộ kiểm thử. Nó đạt khi chạy đến hết:

```onion
// src/main.on
def twice(n: Int): Int = n * 2

// tests/main_test.on
Assert::equals(42, twice(21))
```

Bài kiểm thử gọi các lớp và hàm cấp cao nhất của dự án theo tên:

- Hàm mà tệp kiểm thử khai báo được ưu tiên hơn hàm của dự án.
- Khi hai tệp của dự án cùng khai báo một hàm phù hợp, lời gọi là E0005.
- Các câu lệnh cấp cao nhất của dự án không chạy trong bài kiểm thử. Vì vậy, hàm được gọi mà đọc một `var` cấp cao nhất sẽ thấy `0`, `false` hoặc `null`. Hàm đọc một `val` cũng vậy, trừ khi giá trị của nó là hằng như `val limit = 10`.
- Bài kiểm thử không thấy các hàm của tệp kiểm thử khác.

Các tệp chạy lần lượt theo thứ tự tên. Một tệp thất bại không làm dừng các tệp khác. Những gì bài kiểm thử in ra được hiển thị khi nó thất bại, hoặc với `--verbose`. Thất bại nêu rõ dòng:

```text
$ onion test
test tests/summary_test.on ... FAILED

1 tests, 0 passed, 1 failed
error: tests/summary_test.on:4: AssertionError: Expected true but was false
  4 | Assert::isTrue(words.size == 4)
```

<!-- en: 47585c308f -->
## Dọn dẹp

`onion clean` xóa thư mục `target/` của dự án và không xóa gì khác:

```text
$ onion clean
Cleaned target
```

Lệnh từ chối khi `target` là liên kết tượng trưng.

<!-- en: de49c232a8 -->
## Tương thích với script và REPL

Tên lệnh chỉ có hiệu lực khi là đối số đầu tiên và được viết chính xác. `onion build.on` chạy script `build.on`, còn `onion repl` khởi động [REPL](repl.md).

<!-- en: 281edc49a2 -->
## Chưa hỗ trợ

Dự án chưa thể làm những việc sau:

- nhiều mô-đun hoặc một workspace trong một dự án; hãy dùng [đường dẫn](#another-project-by-path) thay thế
- các thư mục khác ngoài `src/` và `tests/`
- chỉ biên dịch những tệp đã thay đổi
- chạy lại mỗi khi một tệp thay đổi; script có thể làm điều đó với `onion --watch`
- script hoặc hook trong `onion.toml`

<!-- en: 1c65830e39 -->
## Bước tiếp theo

- [Trình chạy script (onion)](script-runner.md) - Chạy trực tiếp một tệp Onion
- [Trình biên dịch (onionc)](compiler.md) - Biên dịch thành tệp lớp
- [Shell REPL](repl.md) - Lập trình tương tác
