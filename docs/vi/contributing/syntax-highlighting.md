<!-- en: ca492e4406 -->
# Tô màu cú pháp

Có hai bộ tô màu cho mã Onion. Cả hai đều theo bộ phân tích cú pháp của trình biên dịch.

| Đối tượng | Tệp | Từ khóa lấy từ đâu |
|---|---|---|
| **Nguồn chuẩn** | `TokenKinds.on` và bộ phân tích cú pháp (`src/main/onion-late/onion/compiler/parser/`) | trình biên dịch |
| Trang tài liệu này | `tools/site/src/Highlighter.on` | từ khóa cứng và literal lấy từ bộ phân tích từ vựng của chính trình biên dịch; từ khóa mềm được liệt kê bằng tay |
| Văn phạm TextMate, cho VS Code và các trình soạn thảo khác | `vscode-onion/syntaxes/onion.tmLanguage.json` | liệt kê bằng tay |

- **Từ khóa cứng** là từ mà bộ quét luôn đọc như từ khóa, chẳng hạn `class`.
- **Từ khóa mềm** chỉ là từ khóa ở một vị trí, chẳng hạn `tool` hoặc `shape`. Ở mọi nơi khác, nó là một tên bình thường.

<!-- en: d0aca29e08 -->
## Thêm một từ khóa

1. Thêm từ khóa cứng vào `TokenKinds.on`, hoặc từ khóa mềm vào tệp của bộ phân tích cú pháp đọc nó.
2. Thêm nó vào `vscode-onion/syntaxes/onion.tmLanguage.json`.
3. Thêm cả từ khóa mềm vào `isSoftKeyword` trong `tools/site/src/Highlighter.on`.
4. Build, rồi [chạy](building.md#one-suite) `SyntaxHighlightingDrift_test.on`.

Chỉ tô màu từ khóa mềm ở nơi bộ phân tích cú pháp chấp nhận nó: `val shape = 1` phải không có màu. Trong văn phạm TextMate, hãy dùng phép nhìn trước như `\btool\b(?=\s+[a-zA-Z_]\w*\s*\()`.

Giữ các quy tắc từ khóa của TextMate trước quy tắc cho chuỗi có tiền tố. Trình biên dịch đọc `return"x"` là một từ khóa và một chuỗi, không phải lời gọi `return`.

Trang web dùng bộ phân tích từ vựng trong hạt giống. Một từ khóa cứng mới có màu ở đó sau lần `./build.on update-seed` tiếp theo.

<!-- en: 459d8782f4 -->
## Kiểm thử sự sai lệch

`src/test/onion/tests/SyntaxHighlightingDrift_test.on` đọc các từ khóa từ bộ phân tích cú pháp và thất bại khi:

- văn phạm TextMate thiếu một từ khóa, hoặc vẫn còn từ khóa mà bộ phân tích cú pháp đã bỏ;
- văn phạm TextMate thiếu chuỗi thô, `|>` hoặc tên trong dấu huyền ngược;
- trang web thiếu một từ khóa mềm.

<!-- en: 3f9c037110 -->
## Build tài liệu

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main build
```

Lệnh này ghi trang web vào `site/`. Để xem trước, hãy dùng máy chủ web có trong JDK 18 trở lên:

```bash
jwebserver -d "$PWD/site"
```

Bản build thất bại, và nêu tên tệp, khi nó tìm thấy:

- một liên kết hỏng;
- một trang không có trong phần điều hướng ở `docs/site.json`;
- một khối mã `onion` mà bộ phân tích từ vựng của trình biên dịch không đọc được;
- một khối mã có tên ngôn ngữ không xác định.

`./build.on test-scripts` và `.github/workflows/docs.yml` thực hiện cùng các kiểm tra này.

<!-- en: d0a68d1d7a -->
## GitHub

Khối mã `onion` không có màu trên github.com, và kho mã này không thể thay đổi điều đó. GitHub chỉ tô màu các ngôn ngữ trong [github-linguist](https://github.com/github-linguist/linguist), nơi đòi hỏi ít nhất 2000 tệp trải trên nhiều kho mã.

Tệp `.on` thì có màu. `.gitattributes` bảo GitHub hiển thị chúng như Scala, vốn có cú pháp gần giống, và không tính chúng vào thống kê ngôn ngữ:

```
*.on linguist-language=Scala linguist-detectable=false
```

Các từ chung như `def`, `val` và `class` hiện đúng. Các từ chỉ có trong Onion như `conforms` và `foreach` không có màu.

Hãy giữ nhãn `onion` cho các khối mã. Các kiểm thử biên dịch ví dụ trong tài liệu tìm chúng nhờ nhãn đó.
