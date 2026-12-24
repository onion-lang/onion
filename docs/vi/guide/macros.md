<!-- en: aa765fafcc -->
# Macro

Macro trong Onion là một **định nghĩa cú pháp**. Nó cho biết cách dùng trông ra sao, mỗi phần có kiểu gì và có nghĩa gì. Bạn có thể dùng macro mà không cần biết nó khai triển thành gì.

```onion
// timing.on
module timing
import { java.time.Duration }

syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)

syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = {
  val start = System::nanoTime()
  val result: T = body
  if System::nanoTime() - start > limit.toNanos() { println("too slow") }
  result
}
```

```onion
// main.on
import syntax { timing.* }

val t = 1s
within!(t.plus(2s)) { println("working") }
```

Chạy bằng `onion main.on`: mô-đun `timing` được tìm thấy trong `timing.on` nằm cạnh nó.

<!-- en: eb071df627 -->
## Đọc một định nghĩa

`syntax(NAME)[T] PATTERN : RESULT = TEMPLATE`

| Phần | Ý nghĩa |
|---|---|
| `NAME` | đặt tên cho cú pháp, dùng cho `import syntax` và cho các mẫu khác |
| `[T]` | tham số kiểu, được xác định ở mỗi lần dùng |
| `PATTERN` | hình thức chính xác của một lần dùng |
| `RESULT` | kiểu của một lần dùng |
| `TEMPLATE` | biểu thức mà nó đại diện |

Trong mẫu, `name:Kind` là biến, còn `"word"` được viết nguyên như vậy.

| Loại | Nhận |
|---|---|
| `Expr[T]` | một biểu thức kiểu `T`, được tính một lần |
| `Literal[T]` | một literal kiểu `T` |
| `Type[T]` | một kiểu, dưới dạng `Class[T]`: `make!(User)` |
| `Name` | một tên mới, được `with` trao cho khối |
| `Block[T]` | một `{ ... }` có giá trị kiểu `T` |
| `Loop[T]` | một `{ ... }` mà khuôn mẫu chạy trong vòng lặp: `break` và `continue` tác động lên vòng lặp đó |
| tên của một cú pháp | chỉ dạng đó: `limit:seconds` nhận `1s`, không nhận biến |

Có hai dạng sử dụng:

- **Một biểu thức và một từ**, như `1s` hoặc `500ms`. Đó là biểu thức bình thường và kết hợp chặt hơn `+`. Cả hai nằm trên cùng một dòng.
- **`name!( ... )`**, theo sau là một khối nếu mẫu có khối.

<!-- en: 406e154b9b -->
## Khối

Thêm cú pháp thứ hai vào `timing.on`. Nó chạy lại khối khi khối ném ngoại lệ:

```onion
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = {
  var result: T = null
  var done = false
  var left = n
  while !done {
    left -= 1
    try {
      result = body
      done = true
    } catch e: Exception {
      if left <= 0 { throw e }
    }
  }
  result
}
```

`return`, `break` và `continue` trong khối tác động lên mã **của bạn**, không phải khuôn mẫu:

```onion
import syntax { timing.retry }

def load(path: String): String {
  retry!(3 times) { return Files::readText(path) }
  return ""
}
```

`with` trao cho khối một biến mang tên do người dùng chọn:

```onion
syntax(eachLine) eachLine!(line:Name "in" text:Expr[String]) body:Loop[void] with line:String : void = {
  foreach line in text.split("\n") { body }
}
```

```onion
eachLine!(row in "a\nb") { println(row) }
```

Tên trong khuôn mẫu và tên ở nơi dùng không bao giờ xung đột, kể cả khi trùng nhau.

<!-- en: c685e07f86 -->
## Lỗi

Cách dùng sai là lỗi ngay tại chỗ bạn viết, trước khi có gì được khai triển:

| Cách viết | Lỗi |
|---|---|
| `"3"s` | E0123: cần Expr[Int], nhưng đây là Literal[String] |
| `retry!(3 time) { }` | E0123: cần "times", nhưng đây là `time` |
| `println(1s)` khi chưa import | E0124, kèm dòng cần thêm |

Định nghĩa có thể thêm thông báo riêng. Các định nghĩa cùng tên được thử từ trên xuống:

```onion
syntax(within)[T] within!(limit:Literal[Int]) body:Block[T] : T = error("Write a unit: 3s or 500ms.")
syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = body
```

Giờ `within!(3) { ... }` báo "Write a unit: 3s or 500ms." (E0127).

<!-- en: a3422decaa -->
## Xem những gì đã viết

Khuôn mẫu có thể lựa chọn theo kiểu cú pháp của đối số. Lựa chọn được thực hiện khi biên dịch:

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = n match {
  case k: Literal[Int] if k.value < 0 => error("Write 0 or more seconds.")
  case _ => Duration::ofSeconds(n as Long)
}
```

- Một case nêu `Literal[T]`, `Name` hoặc một cú pháp: `case t: seconds =>`.
- Điều kiện `if` so sánh giá trị của literal. Nó không gọi được hàm của bạn.
- Bắt buộc phải có `case _`. Nhánh `error("...")` sẽ từ chối cách dùng đó (E0127).

`x.text` là văn bản nguồn của một đối số:

```onion
syntax(expect) expect!(cond:Expr[Boolean]) : void =
  if !cond { throw new AssertionError("failed: " + cond.text) }
```

`expect!(xs.size == 3)` thất bại với "failed: xs.size == 3".

<!-- en: a477da1841 -->
## Import

- `import syntax { timing.seconds }` đưa vào một cú pháp, còn `timing.*` đưa vào tất cả.
- Dòng này đứng sau `import { ... }`.
- Mô-đun `a.b` được tìm trong các tệp bạn biên dịch, rồi trong `a/b.on` hoặc `b.on` cạnh tệp import, rồi trên classpath.
- Mô-đun đã biên dịch mang theo cú pháp của nó, nên jar hoặc phụ thuộc của dự án cũng dùng theo cách đó.
- Không dùng được cú pháp trong chính tệp định nghĩa nó.
- Khi hai mô-đun đưa ra cùng một dạng, việc dùng nó là lỗi (E0125). Import theo tên được ưu tiên hơn `.*`.

<!-- en: f8edea6e06 -->
## Quy tắc cho định nghĩa

Trình biên dịch kiểm tra định nghĩa ngay cả khi không ai dùng nó (E0126, hoặc các lỗi kiểu thông thường).

- Từ kết thúc một biểu thức là một định danh duy nhất. Nó không được là hậu tố số: `3d` là Double.
- Giữa hai biến phải có một từ hoặc dấu phẩy.
- Khuôn mẫu không dùng được `return`, `this`, `super` hay nhãn vòng lặp.
- Khuôn mẫu chỉ nhắc tới khối của nó một lần. Muốn chạy lại, hãy đặt nó trong vòng lặp.
- Khuôn mẫu chỉ dùng thành viên công khai và không dùng lớp `internal`: nó chạy bên trong các mô-đun khác.
- Khuôn mẫu không đọc được `val` hoặc `var` cấp cao nhất trong tệp của nó. Hàm thì được.
- `Name` và `Type` chỉ đứng bên trong `name!( ... )`.

<!-- en: fd6bff8b87 -->
## Trong trình soạn thảo

Language server hiện mẫu khi rê chuột, dẫn từ nơi dùng tới định nghĩa, và gợi ý hoàn thành các dạng đã import cùng các từ của chúng. Không đổi tên được chính cú pháp ở đó.
