<!-- en: 91544410c9 -->
# Luồng điều khiển

Onion có nhiều cấu trúc điều khiển cho điều kiện, vòng lặp và so khớp mẫu.

<!-- en: f00e805083 -->
## Câu lệnh điều kiện

<!-- en: 4fad95e061 -->
### Luồng điều khiển là biểu thức

Các dạng điều khiển đều là biểu thức. Giá trị của khối là biểu thức cuối cùng, còn `return`/`throw`/`break`/`continue` có kiểu đáy (không bao giờ cho ra giá trị). Vòng lặp có giá trị `void`.

```onion
val label: String = if age >= 18 { "Adult" } else { "Minor" }

val word: String = {
  val base = "a"
  base + "!"
}
```

<!-- en: 4f3f76b076 -->
### If-Else

Thực thi có điều kiện cơ bản:

```onion
val age: Int = 18

if age >= 18 {
  println("Adult")
} else {
  println("Minor")
}
```

<!-- en: 6ebcea8014 -->
### If-Else If-Else

Nhiều điều kiện:

```onion
val score: Int = 85

if score >= 90 {
  println("Grade: A")
} else if score >= 80 {
  println("Grade: B")
} else if score >= 70 {
  println("Grade: C")
} else if score >= 60 {
  println("Grade: D")
} else {
  println("Grade: F")
}
```

<!-- en: f8ea4708df -->
### Gán trong điều kiện

Bạn có thể vừa gán vừa kiểm tra trong một biểu thức:

```onion
import {
  java.io.BufferedReader;
  java.io.InputStreamReader;
}

val reader: BufferedReader = new BufferedReader(
  new InputStreamReader(System::in)
)

var line: String? = null
while (line = reader.readLine()) != null {
  println("Read: " + line)
}
```

<!-- en: 98a40227ba -->
## Vòng lặp

<!-- en: 5247c5dcb1 -->
### Vòng lặp while

Thực thi khi điều kiện còn đúng:

```onion
var count: Int = 0
while count < 5 {
  println("Count: " + count)
  count = count + 1
}
```

Kết quả:
```
Count: 0
Count: 1
Count: 2
Count: 3
Count: 4
```

<!-- en: 72fb5a5fe9 -->
### Vòng lặp for

Vòng lặp for truyền thống kiểu C:

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println(i)
}
```

Cú pháp: `for init; condition; update { body }`

<!-- en: d4e41addba -->
### Vòng lặp do-while

Chạy thân ít nhất một lần rồi mới kiểm tra điều kiện. `continue` nhảy tới chỗ kiểm tra, `break` thoát ra:

```onion
var i = 0
do {
  i = i + 1
} while i < 3
```

<!-- en: aa9b70dd48 -->
### Vòng lặp foreach

Duyệt qua list, mảng, các ký tự của String, hoặc bất cứ thứ gì có `iterator()`:

```onion
val fruits = ["apple", "banana", "cherry"]

foreach fruit: String in fruits {
  println("Fruit: " + fruit)
}
```

Với collection:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"

foreach item: Object in list {
  println((item as String))
}
```

Dải được duyệt mà không cần tạo mảng (`a..b` gồm cả điểm cuối, `a..<b` thì không), còn map được phân rã thành cặp khóa/giá trị:

```onion
foreach i: Int in 0..<5 { println("" + i) }     // 0 1 2 3 4

val ages = ["alice": 30, "bob": 25]
foreach (name, age) in ages {
  println(name + " is " + age)
}
```

Ngày, `Long` và ký tự cũng có dải, và `in` hỏi một giá trị có nằm trong dải hay không:

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 2026-01-31, 2026-02-01
foreach c in 'a'..'e' { print(c) }                       // abcde
println(0.5 in 0.0..<1.0)                                // true
```

Các phần tử khác cũng được phân rã khi chúng là record, mục, list hoặc mảng:

```onion
record Point(x: Int, y: Int, z: Int)
foreach (x, y, z) in [new Point(1, 2, 3)] { println(x + y + z) }   // 6
foreach (key, value) in ["a=1", "b=2"].map { s -> s.split("=") } { println(key) }
```

<!-- en: 7de67cf867 -->
## So khớp mẫu

<!-- en: 788164a69b -->
### Match

So khớp mẫu theo kiểu switch, mỗi trường hợp có thể gồm nhiều giá trị:

```onion
val day: Int = 3

day match {
  case 1 =>
    println("Monday")
  case 2 =>
    println("Tuesday")
  case 3 =>
    println("Wednesday")
  case 4 =>
    println("Thursday")
  case 5 =>
    println("Friday")
  case 6 | 7 =>
    println("Weekend")
  case _ =>
    println("Invalid day")
}
```

`match` cũng có thể cho ra giá trị:

```onion
val grade: String = score match {
  case 90..100 =>
    "A"
  case 80..<90 =>
    "B"
  case _ =>
    "F"
}
```

<!-- en: 3c7bb213c3 -->
### Dải

`case 90..100 =>` nhận mọi giá trị giữa hai cận, gồm cả hai. `80..<90` bỏ điểm cuối.

```onion
def kind(c: Char): String = c match {
  case 'a'..'z' | 'A'..'Z' => "letter"
  case '0'..'9' => "digit"
  case _ => "other"
}

def level(load: Double): String = load match {
  case 0.0..<0.5 => "low"
  case 0.5..<0.9 => "busy"
  case _ => "full"
}
```

- Các cận được so sánh như `<=` và `<`, nên `String` hoặc `LocalDate` cũng dùng được: `case start..end =>`.
- `null` không thuộc dải nào.
- Dải không bao giờ phủ hết một kiểu, nên `match` dùng như giá trị vẫn cần `case _ =>`.

<!-- en: 9b7f23766e -->
### Giá trị có thể null

`case null =>` nhận giá trị null của `T?`. Các trường hợp khác phải phủ phần còn lại, như với `T`:

```onion
def label(n: Int?): String = n match {
  case null => "none"
  case 0 => "zero"
  case k => "#{k + 1}"      // k is an Int here, not an Int?
}

def show(p: Pair[Int, String]?): String = p match {
  case null => "none"
  case Pair(id, name) => "#{id}: #{name.trim()}"
}
```

Không có `case null =>` hoặc `case _ =>`, `match` trên `T?` là E0070.

<!-- en: 2ed8f76c66 -->
### Nhiều giá trị cho mỗi trường hợp

Gộp nhiều giá trị vào một trường hợp:

```onion
val num: Int = (Math::random() * 10) as Int

num match {
  case 0 | 1 | 2 | 3 =>
    println("Low")
  case 4 | 5 | 6 =>
    println("Medium")
  case 7 | 8 | 9 =>
    println("High")
  case _ =>
    println("Other")
}
```

<!-- en: 0189587d1d -->
### Match với biểu thức

```onion
val score: Int = 85
var grade: String? = null

score match {
  case 90..100 =>
    grade = "A"
  case 80..<90 =>
    grade = "B"
  case 70..<80 =>
    grade = "C"
  case _ =>
    grade = "F"
}

println("Grade: " + grade)
```

<!-- en: d85e2e5ab3 -->
### Mẫu kiểu, phân rã và điều kiện chặn

`match` cũng so khớp theo kiểu và cấu trúc record. Mẫu kiểu gắn một tên mới với kiểu đã thu hẹp trong nhánh của nó:

```onion
o match {
  case s: String => println("string of length " + s.length())
  case i: Integer => println("int " + i)
  case _ => println("something else")
}
```

Record được phân rã theo vị trí (`_` bỏ qua một thành phần), và `if` thêm điều kiện chặn vào bất kỳ mẫu nào:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape

val shape: Shape = new Circle(12)
shape match {
  case Circle(r) if r > 10 => println("big circle")
  case Circle(r) => println("circle " + r)
  case Rect(w, _) => println("rect of width " + w)
}
```

Các mẫu lồng nhau được, kể cả mẫu kiểu, nên có thể thu hẹp một thành phần tại chỗ và dùng nó với kiểu đã thu hẹp:

```onion
sealed interface E {}
record Num(v: Int) conforms E
record Add(l: E, r: E) conforms E
record Wrap(x: Object)

e match {
  case Add(l, n: Num) => println("added " + n.v())  // n is a Num here
  case Add(l, r) => println("added something else")
  case n: Num => println("just " + n.v())
}

// Works for a component whose declared type is not a record, which a
// nested constructor pattern cannot express:
w match {
  case Wrap(s: String) => println(s.toUpperCase())
  case Wrap(o) => println("not a string")
}
```

Thành phần cũng có thể là một giá trị, được so sánh bằng `==`: một literal, `null`, `Color::RED`, hoặc biểu thức như `limit + 1`:

```onion
sealed interface Expr {}
record Lit(n: Int) conforms Expr
record Bin(op: String, l: Expr, r: Expr) conforms Expr

def eval(e: Expr): Int = e match {
  case Lit(n) => n
  case Bin("+", l, r) => eval(l) + eval(r)
  case Bin("*", l, r) => eval(l) * eval(r)
  case Bin(op, _, _) => throw new Exception("unknown operator: " + op)
}
```

- Trường hợp như vậy không phủ hết record của nó: thiếu `case` cuối cùng, `match` này là E0042.
- Nhiều trường hợp có thể cùng nhau phủ một record: `F(true, _)`, `F(false, true)` và `F(false, false)` không cần `case _`.
- Một tên đứng riêng luôn là phép gắn tên, nên hãy viết hằng kèm lớp của nó: `Color::RED`.

Khi kiểu của giá trị được so khớp là interface `sealed`, trình biên dịch kiểm tra xem đã đủ mọi trường hợp chưa (E0042) và liệt kê các kiểu con còn thiếu; khi đã xử lý hết thì không cần `case _`.

<!-- en: 472410891e -->
### So khớp kiểu Java lồng nhau

Mẫu kiểu có thể gọi tên một lớp Java lồng nhau bằng dấu chấm, như trong mã Java: `Result.Ok`, `onion.Result.Ok`, `Map.Entry`. Đó là cách so khớp từng trường hợp của các kiểu tổng trong thư viện chuẩn: `onion.Result` (`Ok`/`Err`), `onion.Outcome` (`Ok`/`Bad`) và `onion.Option` (`Some`/`None`):

```onion
def describe(r: Result[Int, String]): String = r match {
  case o: Result.Ok => "ok " + (o.value() + 1)    // o: Result.Ok[Int, String]
  case e: Result.Err => "failed: " + e.error()
}
```

Phép gắn tên khôi phục đối số kiểu của giá trị được so khớp, giống như với `enum` của Onion, nên `o.value()` là `Int` và `e.error()` là `String`. Ba interface này là interface Java `sealed`, và phép kiểm tra đủ trường hợp cũng đọc danh sách `permits` của lớp Java: bỏ `Result.Err` ở trên thì match là E0042; khi có đủ hai trường hợp thì không cần `case _`. Phân cấp kín trong jar của riêng bạn cũng vậy.

Lớp lồng nhau cũng có thể được import bằng tên có dấu chấm, có hoặc không có bí danh, rồi dùng bằng tên đơn giản:

```onion
import {
  onion.Result.Ok
  onion.Result.Err as Failed
}
```

Tên có dấu chấm được đọc như trong Java: tiền tố dài nhất gọi tên một lớp cấp cao nhất được chọn, phần còn lại là các lớp thành viên bên trong. Vì thế `a.b.C.D` là `D` trong lớp `a.b.C` trước khi là `C.D` trong lớp `a.b`. Thành viên không tồn tại (`Result.Okk`) là E0003, kèm gợi ý từ các thành viên của lớp ngoài (`did you mean: Result.Ok`).

Phân rã dùng được với mọi record, kể cả record từ thư viện đã biên dịch, viết bằng tên có dấu chấm: `case Result.Ok(v) => v`.

<!-- en: 93dbef94cc -->
### Mẫu biểu thức chính quy

Literal biểu thức chính quy là một mẫu thực thụ: `case re"..." (g1, g2)` so một `String` với biểu thức **neo hai đầu** (cả chuỗi phải khớp) và gắn các nhóm bắt được vào biến cục bộ `String`. Điều kiện chặn có thể dùng các nhóm đó:

```onion
request match {
  case re"GET (\S+) HTTP/(\S+)" (path, ver) => handleGet(path, ver)
  case re"POST (\S+)" (path) => handlePost(path)
  case re"(\d+)-(\d+)" (lo, hi) if Integer::parseInt(lo) < 20 => low(lo, hi)
  case re"PING" => pong()   // exact-match test
  case _ => bad()
}
```

Vì mẫu là literal, nó được kiểm tra khi biên dịch: biểu thức sai cú pháp là E0059, số nhóm không khớp số tên là E0060. Nội dung là chuỗi thô, nên `\d` không cần thoát hai lần.

<!-- en: 2a48c18871 -->
## Ký pháp do (kết hợp monad)

Ký pháp do cho một cú pháp gọn để nối các phép toán trên kiểu monad như `Option`, `Result` và `Future`. Nó được chuyển thành các lời gọi `flatMap`/`map`.

<!-- en: 64e9a022f0 -->
### Cú pháp cơ bản

```onion
do[MonadType] {
  x <- expr1   // Bind: extract value from monad
  y <- expr2   // Chain multiple bindings
  yield result   // Return: wrap result in monad
}
```

<!-- en: ee371df477 -->
### Với Option

Nối các phép toán có thể thất bại:

```onion
def findUser(id: Int): Option[User] { /* ... */ }
def getEmail(user: User): Option[String] { /* ... */ }

val email: Option[String] = do[Option] {
  user <- findUser(42)
  email <- getEmail(user)
  yield email
}

// Equivalent to:
// findUser(42).flatMap((user) -> getEmail(user).map((email) -> email))
```

<!-- en: 4a4c792ba2 -->
### Với Result

Xử lý lỗi một cách gọn gàng:

```onion
def parseNumber(s: String): Result[Int, String] { /* ... */ }
def divide(a: Int, b: Int): Result[Int, String] { /* ... */ }

val result: Result[Int, String] = do[Result] {
  x <- parseNumber("10")
  y <- parseNumber("2")
  z <- divide(x, y)
  yield z
}
```

<!-- en: 247211eded -->
### Với Future

Kết hợp các phép toán bất đồng bộ:

```onion
def fetchUser(id: Int): Future[User] { /* ... */ }
def fetchPosts(user: User): Future[List[String]] { /* ... */ }

val posts: Future[List[String]] = do[Future] {
  user <- fetchUser(42)
  posts <- fetchPosts(user)
  yield posts
}
```

<!-- en: d55f381280 -->
### Với List (list comprehension)

`do[List]` duyệt mọi tổ hợp của các phép gắn, tức là một list comprehension:

```onion
val pairs = do[List] {
  x <- [1, 2]
  y <- ["a", "b"]
  yield x + y
}
// [1a, 1b, 2a, 2b]
```

<!-- en: f6d7b5825a -->
### Giá trị trung gian và tác dụng phụ

Khối do chỉ chứa các phép gắn `x <- expr` và một `yield` cuối cùng. Không có `val`/`var` và không có câu lệnh đứng riêng.

- Để đặt tên cho giá trị trung gian, hãy gắn nó: `doubled <- Option::some(x * 2)`.
- Trong `do[Result]`, `y <- Result::ok(e)` (hoặc `Result::successful(e)`) giống với `val y = e`; khi đó kiểu lỗi của khối đến từ các phép gắn khác. Điều này chỉ áp dụng cho `onion.Result`, không áp dụng cho lớp của riêng bạn có tên `Result`.
- Để chạy một tác dụng phụ, hãy đặt nó trong khối `yield`, trước kết quả.

```onion
def parseNumber(s: String): Option[Int] = Option::some(JInteger::parseInt(s))
def validateRange(n: Int): Option[Int] = if n < 100 { Option::some(n) } else { Option::none() }

val result: Option[Int] = do[Option] {
  x <- parseNumber("21")
  doubled <- Option::some(x * 2)   // an intermediate value
  y <- validateRange(doubled)
  yield {
    println("Valid: " + y)         // a side effect
    y
  }
}
println(result.get())
```

Kết quả:
```
Valid: 42
42
```

<!-- en: a22c073db5 -->
### Dừng ngay khi có lỗi

Nếu bất kỳ bước nào thất bại, cả khối do dừng lại:

```onion
val result: Option[Int] = do[Option] {
  x <- Option::some(10)    // Success
  y <- Option::none()      // Fails here - short circuits
  z <- Option::some(30)    // Never executed
  yield x + y + z
}
// result is Option::none()
```

<!-- en: 589f10c26d -->
## Break và continue

<!-- en: 27e7f3b3b4 -->
### Câu lệnh break

Thoát vòng lặp sớm:

```onion
var i: Int = 0
while true {
  if i >= 5 {
    break
  }
  println(i)
  i = i + 1
}
```

<!-- en: 80fb453194 -->
### Câu lệnh continue

Chuyển sang lần lặp kế tiếp:

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  if i % 2 == 0 {
    continue  // Skip even numbers
  }
  println(i)  // Print odd numbers only
}
```

Kết quả: `1 3 5 7 9`

<!-- en: 1837eea4d8 -->
### Break và continue có nhãn

Vòng lặp có thể mang nhãn: `name: while ...`, `name: for ...`, `name: foreach ...` hoặc `name: do { ... } while ...`. `break name` / `continue name` (nhãn phải nằm cùng dòng với `break`/`continue`) nhắm tới vòng lặp bao ngoài đó thay vì vòng trong cùng. Đây là cách duy nhất để thoát hoặc tiếp tục vòng lặp ngoài từ bên trong vòng lặp lồng nhau. Tham chiếu tới nhãn không thuộc vòng lặp bao ngoài nào là `[E0058]`.

`break name` thoát hẳn khỏi vòng lặp có nhãn:

```onion
outer: for var i: Int = 0; i < 3; i = i + 1 {
  for var j: Int = 0; j < 3; j = j + 1 {
    if i == 1 && j == 1 {
      break outer
    }
    println(i + "," + j)
  }
}
```

Kết quả:
```
0,0
0,1
0,2
1,0
```

`continue name` bỏ qua phần còn lại của cả hai thân vòng lặp và chuyển thẳng sang lần lặp kế tiếp của vòng lặp có nhãn:

```onion
outer: for var i: Int = 0; i < 3; i = i + 1 {
  for var j: Int = 0; j < 3; j = j + 1 {
    if j == 1 {
      continue outer
    }
    println(i + "," + j)
  }
}
```

Kết quả:
```
0,0
1,0
2,0
```

`break`/`continue` có nhãn cũng thoát đúng cách khỏi mọi khối `synchronized` và `try` (kể cả try-with-resources) nằm giữa nó và vòng lặp có nhãn: monitor được nhả và tài nguyên được đóng y như khi rời khỏi chúng một cách bình thường.

<!-- en: f1798268cb -->
## Xử lý ngoại lệ

<!-- en: db5b2636c7 -->
### Try-catch

Xử lý ngoại lệ bằng khối try-catch:

```onion
import { java.lang.NumberFormatException; }

val input: String = "not a number"

try {
  val number: Int = JInteger::parseInt(input)
  println("Parsed: " + number)
} catch e: NumberFormatException {
  println("Invalid number: " + e.getMessage())
}
```

<!-- en: 26deef558d -->
### Nhiều khối catch

```onion
import {
  java.io.FileReader;
  java.io.FileNotFoundException;
  java.io.IOException;
}

try {
  val reader: FileReader = new FileReader("file.txt")
  // Use reader...
} catch e: FileNotFoundException {
  println("File not found: " + e.getMessage())
} catch e: IOException {
  println("IO error: " + e.getMessage())
}
```

<!-- en: 60df600088 -->
### Catch nhiều kiểu

Một khối xử lý cho nhiều kiểu ngoại lệ:

```onion
try {
  risky()
} catch e: IllegalArgumentException | IllegalStateException {
  println("bad state or argument: " + e.getMessage())
} catch e: Exception {
  println("anything else")
}
```

<!-- en: 82485388b8 -->
### Try-with-resources

Tài nguyên khai báo trong ngoặc sau `try` được tự động đóng khi rời khối, dù bình thường hay do ngoại lệ. Nhiều tài nguyên được đóng theo thứ tự ngược với khai báo; `catch`/`finally` kết hợp như thường lệ:

```onion
import { java.io.* }

try (val reader = new BufferedReader(new FileReader("file.txt"))) {
  println(reader.readLine())
} catch e: IOException {
  println("IO error: " + e.getMessage())
}

try (val a = openA(); val b = openB()) {
  // b closes first, then a
}
```

Kiểu của tài nguyên cần có phương thức `close(): void` (`AutoCloseable` / `Closeable` của Java dùng được trực tiếp).

<!-- en: d81e833c93 -->
### Lấy thông tin ngoại lệ

```onion
try {
  val result: Int = 10 / 0
} catch e: ArithmeticException {
  println("Error: " + e.getMessage())
  println("Type: " + e.getClass().getName())
}
```

<!-- en: aae7097a88 -->
## Cách làm tốt với luồng điều khiển

<!-- en: 9d3767a844 -->
### Trả về sớm

Dùng trả về sớm để giảm lồng nhau:

```onion
def processData(data: String): Int {
  if data == null {
    return 0
  }

  if data.length() == 0 {
    return 0
  }

  // Process data...
  return data.length()
}
```

<!-- en: 26721a7557 -->
### Mệnh đề chặn

Kiểm tra điều kiện tiên quyết sớm:

```onion
def divide(a: Int, b: Int): Int {
  if b == 0 {
    println("Error: Division by zero")
    return 0
  }

  return a / b
}
```

<!-- en: ebc8d9eadc -->
### Tránh lồng nhau quá sâu

Ưu tiên mã phẳng hơn các điều kiện lồng sâu:

```onion
// Bad: Deep nesting
if condition1 {
  if condition2 {
    if condition3 {
      // Code here
    }
  }
}

// Good: Early returns or guard clauses
if !condition1 { return }
if !condition2 { return }
if !condition3 { return }
// Code here
```

<!-- en: cd577e93da -->
## Bước tiếp theo

- [Hàm](functions.md) - Định nghĩa hàm và lambda
- [Lớp và đối tượng](classes-and-objects.md) - Lập trình hướng đối tượng trong Onion
- [Ví dụ](../examples/basic.md) - Xem luồng điều khiển trong thực tế
