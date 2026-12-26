<!-- en: b887ec83ad -->
# Kiến trúc trình biên dịch

Trình biên dịch Onion biến các tệp `.on` thành bytecode JVM qua bảy pha. Bản thân nó được viết bằng Onion.

<!-- en: c2585966fd -->
## Tổng quan

```
.on files
    ↓
[1] Parsing                      → untyped AST
    ↓
[2] Rewriting                    → simpler untyped AST
    ↓
[3] Typing                       → typed AST
    ↓
[4] TailCallOptimization         → typed AST
    ↓
[5] MutualRecursionOptimization  → typed AST
    ↓
[6] BytecodeGeneration           → class files
    ↓
[7] ContractChecks
```

`pipeline/PipelineRunner.on` chạy các pha theo thứ tự. Pha nào tìm thấy lỗi thì dừng việc biên dịch. Pha nào bị sập thì được báo là `I0000`, kèm tên của pha.

Để xem mỗi pha mất bao lâu, hãy biên dịch với `--profile-compile`.

<!-- en: 88821731d4 -->
## Mã nguồn nằm ở đâu

Trình biên dịch nằm trong hai cây, vì [bản build](../contributing/building.md#how-the-build-works) biên dịch cây này trước cây kia:

| Cây | Nội dung |
|---|---|
| `src/main/onion/onion/compiler/` | Bộ quét, cả hai cây cú pháp, việc tra cứu lớp, các giá trị lỗi |
| `src/main/onion-late/onion/compiler/` | Bản thân các pha |

Các đường dẫn dưới đây bắt đầu từ `onion/compiler/` trong một trong hai cây.

<!-- en: 9fd482972c -->
## Pha 1: Phân tích cú pháp

Bộ phân tích cú pháp theo lối đệ quy đi xuống, được viết tay. Nó đọc các token của `parser/OnionScanner.on` và dựng AST chưa có kiểu, được định nghĩa trong `AST.on`.

Văn phạm được chia ra các tệp trong `parser/`:

| Tệp | Phần nó phân tích |
|---|---|
| `TypeParser.on` | Kiểu và tham số |
| `LiteralParser.on` | Số và chuỗi |
| `ExpressionParser.on` | Toán tử, lời gọi, lambda |
| `StatementParser.on` | Khối, luồng điều khiển, mẫu |
| `DeclarationParser.on` | Hàm, kiểu, thành viên |
| `OnionFastParser.on` | Cả tệp và các phần import |

Khi bộ phân tích cú pháp thất bại, `OnionSourceParsing.on` chạy lại nó ở chế độ phục hồi. Lượt đó gom nhiều lỗi cú pháp thay vì chỉ lỗi đầu tiên.

<!-- en: 9676dbb48f -->
## Pha 2: Viết lại

`rewrite/OnionRewriting.on` biến cú pháp tiện dụng thành cú pháp đơn giản hơn, trước khi biết bất kỳ kiểu nào:

| Cách viết | Được biến đổi trong |
|---|---|
| `main` có tham số, `tool` | `CommandLineRewriting.on` |
| `from re"..."`, `derive!`, `shape` | `RecordRewriting.on` |
| `do[M] { ... }` | `DoRewriting.on` |
| Các thể hiện của trait | `TraitRewriting.on` |
| Một `enum` có `case` | `AdtEnumLowering.on` |

<!-- en: 5f9abc45ca -->
## Pha 3: Kiểm tra kiểu

`typing/TypingRun.on` chạy bốn lượt qua tất cả các tệp:

1. `OnionHeaderPass.on` đăng ký các lớp, giao diện, record, enum và bí danh.
2. `OnionOutlinePass.on` xác định các thành viên, kiểu cha và tham số kiểu.
3. `TypingBodyPass.on` kiểm tra thân của phương thức và hàm khởi tạo, và suy luận kiểu.
4. `OnionDuplicationPass.on` tìm các thành viên trùng lặp và các phương thức trở nên giống nhau do xóa kiểu.

Sau đó nó kiểm tra hiệu ứng và hợp đồng. Kết quả là AST có kiểu, được định nghĩa trong `TypedAST.on`: mọi biểu thức đều có kiểu, và mọi tên đều trỏ tới thứ mà nó biểu thị.

Các tệp nên biết trong `typing/`:

| Tệp | Việc nó làm |
|---|---|
| `OnionExpressionDispatch.on` | Chuyển mỗi loại biểu thức tới phần mã xác định kiểu cho nó |
| `OnionNameResolution.on` | Tìm kiểu mà một tên biểu thị |
| `MethodResolution.on` | Chọn giữa các bản nạp chồng |
| `GenericMethodTypeArguments.on` | Suy luận đối số kiểu của một lời gọi |
| `OnionMethodCalls.on` | Xác định kiểu cho lời gọi phương thức |

Lớp được tra cứu qua `ClassTable.on`, biến cục bộ qua `LocalContext.on`.

<!-- en: 67be83bc16 -->
## Pha 4: Tối ưu lời gọi đuôi

`optimization/OnionTailCallOptimization.on` biến một phương thức tự gọi mình ở vị trí đuôi thành vòng lặp. Phương thức đó phải là thứ không gì ghi đè được: private, static, final, hoặc nằm trong một lớp không gì mở rộng được.

<!-- en: 2afd6b3975 -->
## Pha 5: Tối ưu đệ quy tương hỗ

`optimization/OnionMutualRecursionOptimization.on` biến một nhóm phương thức `@TailRecursive` gọi lẫn nhau thành một vòng lặp. Nó cảnh báo `W0016` khi một nhóm không đủ điều kiện.

<!-- en: 1b7f753a7e -->
## Pha 6: Sinh mã

`backend/asm/OnionCodeGeneration.on` ghi các tệp lớp bằng thư viện [ASM](https://asm.ow2.io/). Chúng chạy trên Java 17 trở lên.

| Tệp trong `backend/asm/` | Việc nó làm |
|---|---|
| `OnionCodeVisitor.on` | Chuyển mỗi nút của AST có kiểu tới phần mã xuất ra nó |
| `MethodEmitter.on` | Ghi một phương thức |
| `OnionLocalSlots.on` | Cấp ô nhớ cho các biến cục bộ |
| `AsmUtil.on` | Ánh xạ kiểu của Onion sang kiểu của JVM |

<!-- en: 4a30e2176c -->
## Pha 7: Kiểm tra hợp đồng

`verification/OnionContractChecks.on` chạy một số phần của chương trình vừa biên dịch:

- một phản ví dụ cho mệnh đề `history`;
- một vị từ có `ensures result`, trên các giá trị mẫu;
- mỗi `Shape`: thứ nó in ra phải đọc lại được thành cùng giá trị.

Chỉ chạy mã không có hiệu ứng ra bên ngoài.

<!-- en: 162a4d4b9f -->
## Kết quả và lỗi

`OnionCompiler.on` là lối vào dành cho các công cụ. `compile` trả về một `CompilationOutcome`:

- `Success(classes)`: các tệp lớp, trong bộ nhớ;
- `Failure(errors)`: một danh sách `CompileError`.

`compileDetailed` còn cho biết các cảnh báo, thời gian và các cây.

`CompilationReporter.on` in một lỗi kèm mã, vị trí và thường có cả gợi ý:

```
Wrong.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "hello"
    |              ~~~~~~~
1 error to fix.
```

[Mã lỗi](error-codes.md) giải thích từng mã.

<!-- en: dc785b21c2 -->
## Các công cụ

Các lệnh dùng chung trình biên dịch. Điểm vào của chúng nằm trong `src/main/onion-late/onion/tools/`:

| Lệnh | Tệp |
|---|---|
| `onionc` | `OnionCompilerFrontend.on` |
| `onion` | `OnionShell.on`, chạy script thông qua `OnionScriptRunner.on` |
| `onion repl` | `Repl.on` |

`onion` giữ các lớp của script trong bộ nhớ và nạp chúng qua `OnionClassLoader.on`.

<!-- en: dbdbc5822d -->
## Tự biên dịch

Một trình biên dịch viết bằng chính ngôn ngữ của nó cần một bản cũ hơn của chính nó để khởi động. Bản đó là hạt giống, `bootstrap/seed/onion-seed.jar`. `./build.on test-bootstrap` kiểm tra rằng trình biên dịch mới tái tạo các tệp lớp của chính nó giống hệt từng byte.

<!-- en: 83ffe8871c -->
## Bước tiếp theo

- [Đặc tả ngôn ngữ](specification.md) - Chi tiết về ngôn ngữ
- [Build từ mã nguồn](../contributing/building.md) - Build trình biên dịch
- [Hướng dẫn phát triển](../contributing/development.md) - Thay đổi trình biên dịch
