<!-- en: 69d107ead3 -->
# Tổng quan về ví dụ

Phần này đưa ra các ví dụ thực tế về chương trình Onion, minh họa nhiều tính năng của ngôn ngữ và các mẫu lập trình.

<!-- en: 2a2ceffcb7 -->
## Các chương trình ví dụ

Mọi ví dụ đều nằm trong thư mục `run/` của kho Onion.

<!-- en: 19d2911712 -->
### Chương trình cơ bản

- [Hello World](basic.md#hello-world) - Xuất đơn giản
- [Mảng](basic.md#arrays) - Thao tác với mảng
- [Dữ liệu người dùng nhập](basic.md#user-input) - Đọc dữ liệu nhập

<!-- en: 08d4ee40f5 -->
### Ví dụ hướng đối tượng

- [Lớp và đối tượng](oop.md#classes-and-objects) - Hướng đối tượng cơ bản
- [Kế thừa](oop.md#inheritance) - Mở rộng lớp
- [Interface](oop.md#interfaces) - Hiện thực interface

<!-- en: 84f18d4ab0 -->
### Lập trình hàm

- [Biểu thức lambda](functional.md#lambda-expressions) - Hàm ẩn danh
- [Closure](functional.md#closures) - Bắt giữ biến
- [Đệ quy](functional.md#recursion) - Thuật toán đệ quy

<!-- en: 27c761c8b3 -->
### Tình huống thực tế

- [Viết script và CLI](scripting.md) - Đối số dòng lệnh, chạy tiến trình, đọc ghi tệp
- [JSON và HTTP](json-http.md) - Phân tích JSON/YAML, cơ bản về HTTP client
- [Bất đồng bộ và đồng thời](async.md) - Future, kết hợp bất đồng bộ, ký pháp do
- [Xử lý lỗi](error-handling.md) - Option, Result, các mẫu kiểm tra hợp lệ

<!-- en: cc749e2e5d -->
## Chạy các ví dụ

<!-- en: 428f5d09ae -->
### Dùng trình chạy script

```bash
cd run
onion Hello.on
```

<!-- en: 17daae6b3b -->
### Biên dịch rồi chạy

```bash
onionc Hello.on
java -cp "/path/to/onion.jar:." HelloMain
```

Các câu lệnh của `Hello.on` trở thành lớp `HelloMain`. `onion.jar` nằm trong thư mục cài đặt Onion. Trên Windows, hãy viết `;` thay cho `:`.

<!-- en: 1a6edeabfd -->
## Danh mục ví dụ

| Tệp | Mô tả | Chủ đề |
|------|-------------|----------------|
| `Hello.on` | Hello World | Nhập xuất cơ bản |
| `Array.on` | Thao tác với mảng | Mảng, vòng lặp |
| `StringCat.on` | Nối chuỗi | Chuỗi, mảng |
| `ReadLine.on` | Dữ liệu người dùng nhập | Nhập xuất, chuỗi |
| `List.on` | Danh sách động | ArrayList, toán tử `<<` |
| `Foreach.on` | Vòng lặp foreach | Duyệt, tập hợp |
| `Match.on` | Khớp mẫu | Biểu thức `match` |
| `LineFilter.on` | Lọc bằng lambda | Lambda, closure |
| `LineCounter.on` | Xử lý tệp | Đệ quy, nhập xuất |
| `Factorial.on` | Đệ quy | Hàm đệ quy |
| `Primes.on` | Sàng Eratosthenes và phân tích thừa số | Mảng boolean, vòng lặp for/while |
| `Delegation.on` | Mẫu ủy quyền | Interface, forward |
| `Calculator.on` | Máy tính có giao diện đồ họa | Swing, xử lý sự kiện |
| `Bean.on` | Mẫu JavaBean | Tuần tự hóa, getter/setter |
| `OrderReport.on` | Đường ống dữ liệu lớn hơn | Record, enum, đường ống tập hợp |
| `DeptReport.on` | Đường ống nhóm và tổng hợp CSV | Csv, record, `groupBy`, Stats |
| `ExprEval.on` | Bộ tính biểu thức | Interface, đa hình |
| `AdtExpr.on` | Bộ tính biểu thức dưới dạng enum ADT | Các `case` của `enum`, `match`, tính đầy đủ |
| `StatsApp.on` | Xử lý thống kê | Generic, phương thức mở rộng |
| `TodoManager.on` | Trình quản lý công việc | Record, enum, phương thức mở rộng |
| `ShapeProcessor.on` | Hình học | Kế thừa, phương thức mở rộng |
| `TextAnalyzer.on` | Thống kê văn bản | Phương thức mở rộng cho String/List |
| `WordStats.on` | Thống kê văn bản theo tần suất từ | Chuỗi, `countBy`, record |
| `LogSummary.on` | Phân tích log bắt đầu từ shape | `record ... from re"..."`, `countBy` |
| `ConfigApp.on` | CLI và tệp cấu hình | Args, YAML, `derive!(Yaml)` |
| `JsonApiClient.on` | JSON và HTTP client | Http, Json, record |
| `AsyncDownloader.on` | Các future đồng thời | Future, ký pháp do |
| `ShellPipeline.on` | Đường ống tiến trình shell | Proc, đọc ghi tệp |
| `ResultValidation.on` | Kiểm tra hợp lệ kèm lỗi | Option, Result |
| `StaticImports.on` | Import phương thức tĩnh | `import { Class::method }` |
| `UnitConverter.on` | Bộ đổi đơn vị trên CLI | Phương thức mở rộng, Args |
| `SetOperations.on` | Đại số tập hợp | Phương thức của `Set` (hợp, giao, hiệu) |
| `PrimitivePredicate.on` | Lọc bằng vị từ kiểu nguyên thủy | `java.util.function.Predicate[Int]`, `removeIf` |
| `PrimitiveFunctionalInterfaces.on` | Functional interface của Java với kiểu nguyên thủy | `Predicate`, `Supplier`, `Function` với đối số kiểu nguyên thủy |
| `SortWithPrimitiveComparator.on` | Sắp xếp bằng bộ so sánh kiểu nguyên thủy | `java.util.Comparator[Int]`, cầu nối lambda nguyên thủy |
| `CollectionUtilities.on` | Tiện ích cho map/danh sách | Phương thức của `Map` (`mapValues`), sắp xếp tùy chỉnh |
| `FizzBuzz.on` | FizzBuzz kinh điển | Vòng lặp, phép chia lấy dư, điều kiện |
| `Fibonacci.on` | Fibonacci đệ quy và lặp | Đệ quy, vòng lặp, `Timing` |
| `DataClass.on` | Minh họa `equals`/`hashCode`/`copy` của record | Record, `toString`, `copy` |
| `Bidirectional.on` | Một record, mọi chiều | `from re"..."`, `derive!(Json, Yaml)`, `ensures result` |
| `CsvProcessor.on` | Phân tích tiêu đề CSV và tổng hợp | `Csv::parseWithHeader` |
| `CliArgsDemo.on` | Tự phân tích đối số CLI | `onion.Args` |
| `FileWordCounter.on` | Đếm từ trong tệp | Đọc ghi tệp, `BufferedReader` |
| `Generics.on` | Lớp hộp generic | Lớp generic, tham số kiểu |
| `PairSample.on` | Lớp cặp generic | Lớp generic, nhiều tham số kiểu |
| `Extension.on` | Phương thức mở rộng trên kiểu có sẵn | Khối `extension` |
| `NullSafety.on` | Kiểu nullable và truy cập an toàn | `T?`, toán tử gọi an toàn `?.` |
| `ValVarInference.on` | Suy luận kiểu với `val`/`var` | Suy luận kiểu cục bộ, khả biến và bất biến |
| `PrimitivePrint.on` | In giá trị nguyên thủy | `IO::println`/`IO::print` |
| `FunctionTypesSample.on` | Tham số kiểu hàm | Kiểu hàm, lambda |
| `JavaCollectionsSample.on` | Tương tác với tập hợp của Java | `java.util.ArrayList`, `Collections` |
| `JavaGenerics.on` | Tương tác với generic của Java | `java.util.ArrayList[String]` |
| `GuessNumber.on` | Trò chơi đoán số | `BufferedReader`, luồng điều khiển |
| `TodoApp.on` | Danh sách việc cần làm tương tác trên CLI | `ArrayList`, nhập xuất console |
| `HttpJsonClient.on` | HTTP và JSON client | `onion.Http` |
| `RegexLogParser.on` | Phân tích dòng log | Mẫu khớp biểu thức chính quy `re"..."` |
| `RecordLaws.on` | Quy tắc của record, kiểm tra lúc biên dịch | `ensures result` trên `static def` |
| `SchemePrefix.on` | Literal có tiền tố do người dùng định nghĩa | Literal chuỗi thô `prefix"..."` |
| `ShapeFirst.on` | Tham quan cách viết script bắt đầu từ shape | `re"..."`, đường ống, ký pháp do, CLI tự động |
| `FixedWidthDemo.on` | Thể hiện `Shape` do người dùng viết | `onion.Shape`, Outcome/Defect, `printable` |
| `JsonYamlShapeDemo.on` | Shape JSON/YAML có tên trên record | `shape name = json`/`yaml` |
| `ConfigEditDemo.on` | Sửa cấu hình không mất mát | Lens, `Residue`, giữ chú thích và thứ tự |
| `BrokenLogDemo.on` | Phân tích log có thể thất bại một phần | `onion.Shape`, `Outcome::values`/`defects` |
| `ToolDemo.on` | CLI suy ra từ khai báo `tool` | `tool`, khả năng, `--help`/`--contract`/`--plan` |
| `ArchiveDemo.on` | Nén zip, giải nén và chuyển đổi hai chiều với gzip | `onion.Archive` |

<!-- en: 64374b13fb -->
## Lộ trình học

<!-- en: 352073fab0 -->
### Người mới

1. Bắt đầu với `Hello.on` - Cú pháp cơ bản
2. Thử `Array.on` - Cấu trúc dữ liệu
3. Khám phá `Foreach.on` - Duyệt

<!-- en: 339f59edb9 -->
### Trung cấp

1. Nghiên cứu `Factorial.on` - Đệ quy
2. Học từ `LineFilter.on` - Lambda
3. Xem lại `Bean.on` - Các mẫu hướng đối tượng
4. Thử `UnitConverter.on` - Phương thức mở rộng và đối số CLI

<!-- en: 750008ab2d -->
### Nâng cao

1. Phân tích `Calculator.on` - Lập trình giao diện đồ họa
2. Hiểu `Delegation.on` - Mẫu thiết kế
3. Xem xét `LineCounter.on` - Xử lý tệp

<!-- en: 5c60492c7e -->
### Thực tế

1. `ConfigApp.on` - Dựng trình nạp cấu hình điều khiển bằng CLI
2. `JsonApiClient.on` - Phân tích JSON và gọi API HTTP
3. `AsyncDownloader.on` - Chạy các tác vụ đồng thời
4. `ShellPipeline.on` - Điều phối các lệnh shell
5. `ResultValidation.on` - Xử lý lỗi theo phong cách hàm

<!-- en: f428f63719 -->
## Bước tiếp theo

- [Ví dụ cơ bản](basic.md) - Chương trình đơn giản
- [Ví dụ hướng đối tượng](oop.md) - Mã hướng đối tượng
- [Ví dụ lập trình hàm](functional.md) - Lập trình hàm
- [Ví dụ viết script](scripting.md) - CLI và tự động hóa tiến trình
- [Ví dụ JSON và HTTP](json-http.md) - Mạng và định dạng dữ liệu
- [Ví dụ bất đồng bộ](async.md) - Lập trình đồng thời
- [Ví dụ xử lý lỗi](error-handling.md) - Kiểm tra hợp lệ và lỗi
