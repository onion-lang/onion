<!-- en: 58be0c6754 -->
# Hướng dẫn phong cách

Cách viết Onion để người khác đọc là hiểu ngay. `onion fmt` lo phần khoảng cách. Phần còn lại ở đây.

<!-- en: da5e860cd5 -->
## Tên

| Đối tượng | Cách viết | Ví dụ |
|---|---|---|
| Lớp, record, interface, enum, trait | `UpperCamelCase`, là danh từ | `OrderStore` |
| Hàm, phương thức, biến, tham số | `lowerCamelCase` | `findOrder`, `lineCount` |
| Hằng (`static val`), hằng enum | `UPPER_CASE` | `MAX_RETRIES` |
| Tham số kiểu | một chữ cái viết hoa | `T`, `K`, `V` |
| Mô-đun | chữ thường, phân cách bằng dấu chấm | `shop.orders` |
| Tệp | chữ thường; đặt theo nội dung, không phải mỗi lớp một tệp | `orders.on` |
| Tệp kiểm thử | cùng tên, thêm `_test` | `orders_test.on` |

- Hàm trả lời có hoặc không đọc lên như một câu hỏi: `isEmpty`, `hasNext`.
- Trong mẫu, chữ thường tạo tên mới còn chữ hoa thì so sánh. Vì vậy hãy giữ các quy tắc này, nếu không `case limit =>` sẽ không làm điều nó có vẻ đang làm.

<!-- en: 26de7d6002 -->
## Trình bày

- Thụt lề 2 dấu cách. Giữ mỗi dòng trong 120 ký tự.
- Bỏ dấu chấm phẩy.
- Đặt `public:`, `private:` ngang mức với lớp. Thành viên trước phần đầu tiên là riêng tư.
- Sau `=` chỉ viết một biểu thức ngắn. Dài hơn thì dùng ngoặc nhọn.

```onion
module shop.orders

record Line(product: String, price: Int, count: Int) {
public:
  def total(): Int = price * count
}

/** The orders of one day. */
class Orders {
  val lines: List[Line] = []

public:
  def add(line: Line): void { lines << line }

  /** The sum over all lines, before tax. */
  def total(): Int = lines.map { l -> l.total() }.fold(0) { sum, n -> sum + n }

  def largest(): Line? {
    var best: Line? = null
    foreach line in lines {
      if best == null || line.total() > best.total() { best = line }
    }
    return best
  }
}
```

<!-- en: 5150545d85 -->
## Chọn dạng đơn giản

| Tình huống | Hãy viết |
|---|---|
| Giá trị không thay đổi | `val`. Chỉ dùng `var` khi có gán lại |
| Kiểu đã rõ từ vế phải | `val name = "ann"`, không ghi kiểu |
| Hàm công khai | Luôn ghi kiểu tham số và kiểu trả về |
| Dữ liệu | `record`, không phải lớp có các trường |
| Một trong nhiều loại | `sealed interface` hoặc `enum` có `case`, cùng `match` |
| Biến một list thành list khác | `map`, `filter`, `fold` |
| Làm gì đó với từng phần tử | `foreach` |
| Hàm trợ giúp không cần trạng thái | Hàm cấp cao nhất, không phải lớp chứa toàn phương thức `static` |
| Văn bản có giá trị bên trong | `"#{name}: #{count}"`, không dùng `+` |

<!-- en: 7fff87fb20 -->
## Giá trị thiếu và lỗi

| Tình huống | Hãy viết |
|---|---|
| Giá trị có thể thiếu, và nơi gọi biết vì sao | Trả về `T?` |
| Nơi gọi phải biết điều gì đã sai | Trả về `Result[T, E]` |
| Đọc thứ gì đó từ bên ngoài | Shape, trả về `Outcome` với mọi lý do |
| Bản thân chương trình sai, hoặc không thể tiếp tục | `throw` |

- Chỉ dùng `!!` ở nơi bạn nói được vì sao giá trị có mặt. Phần lớn thì `?:`, `?.` hoặc `if x != null` tốt hơn.
- Bắt ngoại lệ mà bạn xử lý được. `catch e: Exception` thuộc về rìa chương trình, nơi nó được ghi log.
- Đừng bao giờ để `catch` trống.

```onion
def parsePort(text: String): Result[Int, String] {
  val port = text.toIntOrNull()
  if port == null { return Result::err("not a number: " + text) }
  if port < 1 || port > 65535 { return Result::err("out of range: " + port) }
  return Result::ok(port)
}

foreach text in ["8080", "http", "99999"] {
  parsePort(text) match {
    case Result.Ok(port) => println("port " + port)
    case Result.Err(why) => println(why)
  }
}
```
```text
port 8080
not a number: http
out of range: 99999
```

<!-- en: 75962cf3a8 -->
## Dự án

- **Bắt đầu mỗi tệp bằng `module`** khi dự án có nhiều hơn vài tệp. Nhờ vậy hai tệp có lớp cùng tên không đụng nhau.
- **Chia theo chủ đề:** `shop.orders`, `shop.billing`. Không chia theo loại, như `models` và `utils`.
- **Truyền những gì lớp cần** vào hàm khởi tạo của nó: cơ sở dữ liệu, đồng hồ. Khi đó bài kiểm thử có thể [thay thế](testing.md#replace-what-a-test-cannot-use).
- **Giữ `src/main.on` ngắn.** Nó đọc cấu hình, ghép các phần lại và khởi động chúng.
- **`internal`** che một thành viên hoặc lớp khỏi các mô-đun khác.

<!-- en: 06d4d2e255 -->
## Chú thích

- Nói vì sao, không phải làm gì. Mã đã nói làm gì.
- `/** ... */` trước lớp hoặc hàm công khai là tài liệu của nó. `onion doc` và trình soạn thảo hiện nó ra. Câu đầu tiên nên tự đủ nghĩa.

<!-- en: 9a5adedeaa -->
## Để công cụ kiểm tra

```bash
onion fmt                         # tidy the spacing of src/ and tests/
onion fmt --check                 # in CI: fail if something is not tidy
onion check --deny-warnings       # treat every warning as an error
```

Hãy sửa cảnh báo thay vì che đi. Khi cảnh báo sai, chỉ tắt đúng loại đó bằng `--Wno` và mã của nó.

<!-- en: 7cbbafe8aa -->
## Bước tiếp theo

- [Kiểm thử](testing.md)
- [An toàn null](null-safety.md)
- [Lớp và đối tượng](classes-and-objects.md)
