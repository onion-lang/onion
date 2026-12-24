<!-- en: 6904097b73 -->
# Hàm

Hàm trong Onion cho phép bạn đóng gói mã dùng lại được. Onion hỗ trợ cả hàm có tên (phương thức) lẫn hàm ẩn danh (lambda).

<!-- en: 9d24e45942 -->
## Định nghĩa hàm

<!-- en: 2de40987e8 -->
### Hàm cơ bản

Định nghĩa hàm bằng từ khóa `def`:

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("Alice")
println(message)  // "Hello, Alice!"
```

<!-- en: dcbbbac98e -->
### Hàm có nhiều tham số

```onion
def add(a: Int, b: Int): Int = a + b

val sum: Int = add(5, 3)
println(sum)  // 8
```

Danh sách tham số dài có thể xuống dòng: sau `(`, sau dấu `,` và trước `)`.

```onion
def volume(
  width: Int,
  height: Int,
  depth: Int
): Int = width * height * depth

println(volume(2, 3, 4))  // 24
```

<!-- en: 00409adc3c -->
### Hàm không có tham số

```onion
def getCurrentTime: String = "#{System::currentTimeMillis()}"

println(getCurrentTime())
```

<!-- en: 27000ce52e -->
### Hàm không trả về giá trị

Hàm không trả về giá trị có kiểu trả về `void`:

```onion
def printMessage(msg: String): void {
  println("Message: " + msg)
}

printMessage("Hello")
```

<!-- en: adf6d2eb25 -->
### Giá trị mặc định của tham số và đối số có tên

Tham số có thể khai báo giá trị mặc định; nơi gọi có thể bỏ qua chúng hoặc truyền đối số theo tên (theo thứ tự bất kỳ). Cả hai đều dùng được cho phương thức và hàm khởi tạo:

```onion
def greet(name: String, greeting: String = "Hello"): String {
  return greeting + ", " + name
}

greet("kota")                  // Hello, kota
greet("kota", "Yo")            // Yo, kota
greet(greeting = "Hi", name = "kota")
```

Giá trị mặc định được tính bên trong phương thức được gọi, mỗi lần đối số bị bỏ qua. Nó có thể dùng:
- các tham số khai báo trước nó: `def range(from: Int, to: Int = from + 10)`
- các trường và phương thức của đối tượng nhận, kể cả riêng tư: `def f(n: Int, m: Int = this.limit)`

Giá trị mặc định gọi tên chính tham số đó hoặc một tham số phía sau là `E0002`.

Giá trị mặc định thuộc về phương thức mà lời gọi được phân giải tới khi biên dịch, không thuộc về lớp của đối tượng lúc chạy:

```onion
class A {
public:
  def this {}
  def f(n: Int = 5): Int = n
}
class B extends A {
public:
  def this {}
  override def f(n: Int = 9): Int = n * 100
}

val b = new B()
val a: A = b
a.f()   // 500: A's default (5), then B's f
b.f()   // 900: B's default (9)
```

Phương thức cùng tên ở lớp con không bao giờ thay thế giá trị mặc định được kế thừa.

<!-- en: 8d2888d715 -->
### Số đối số thay đổi (varargs)

Tham số cuối `Type...` gom các đối số dư vào một mảng; truyền thẳng một mảng cũng được:

```onion
def join(parts: String...): String {
  var r = ""
  foreach p: String in parts { r = r + p }
  return r
}

join("a", "b", "c")   // "abc"
join(existingArray)   // array passes through
```

Lambda ở vị trí varargs được chuyển sang kiểu phần tử, như ở mọi nơi khác:

```onion
def runAll(tasks: Runnable...): void {
  foreach t: Runnable in tasks { t.run() }
}

runAll(() -> println("first"), () -> println("second"))
```

<!-- en: 209b493212 -->
### Phương thức mở rộng

Khối `extension` thêm phương thức vào kiểu có sẵn, kể cả lớp Java, và được phân giải tĩnh tại nơi gọi:

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}

println("hello".shout())   // HELLO!
```

Khối khai báo tham số kiểu của riêng nó sau từ khóa. Chúng có hiệu lực trong kiểu nhận và trong mọi phương thức, và lời gọi suy ra chúng từ đối tượng nhận:

```onion
extension[K, V] Map[K, V] {
  def firstKey(): K? {
    foreach e in this.entrySet() { return e.getKey() }
    return null
  }
}

val ages: Map[String, Int] = ["ann": 31]
val name: String? = ages.firstKey()   // K is String
```

- Ràng buộc được viết như ở lớp: `extension[T extends Comparable[T]] List[T]`.
- Phương thức có thể thêm tham số kiểu của mình: `def pairWith[U](u: U): Map[T, U]`.
- `extension[T] List[T]` đứng cạnh `extension List[Int]` làm lời gọi trên `List[Int]` trở nên mơ hồ (E0006), cũng như khi đứng cạnh `extension List`.
- Phần mở rộng của một thư viện đi kèm mô-đun của nó: `import { geo.text.* }`. Kiểm thử của dự án thấy các phần mở rộng trong `src/` mà không cần import, trừ khi `src/` khai báo mô-đun.

Các phương thức mở rộng sau đi kèm Onion và không cần import. Chúng được viết bằng Onion (`src/main/onion/onion/prelude/Prelude.on`):

| Lời gọi | Kết quả |
|---|---|
| `(0..<10).step(3)` | `[0, 3, 6, 9]`: cứ mỗi n giá trị của dải thì lấy một |
| `m.toList` trên `Map[K, V]` | `List[Map.Entry[K, V]]`, theo thứ tự của map |
| `arr.toList` trên `Int[]`, `Double[]`, ... | `List[Int]`, `List[Double]`, ... |
| `m.mapValues { ... }`, `m.filter { k, v -> ... }`, ... trên `Map[K, V]` | xem [Phương thức của map](../reference/stdlib.md#map-methods) |
| `xs.groupBy { ... }`, `xs.countBy { ... }` trên `List[T]` | một `Map` từ mỗi khóa tới các phần tử của nó, hoặc tới số lượng của chúng |
| `a.union(b)`, `a.filter { ... }`, ... trên `Set[T]` | xem [Phương thức của set](../reference/stdlib.md#set-methods) |
| `(1..5).map { ... }`, `it.foldl(0) { acc, x -> ... }`, ... trên `Iterable[T]` | xem [Phương thức của Iterable](../reference/stdlib.md#iterable-methods) |

`extension` cùng tên của riêng bạn được ưu tiên hơn chúng.

<!-- en: 7473bfa133 -->
## Câu lệnh return

<!-- en: 5500bc572e -->
### Return tường minh

Dùng `return` để thoát hàm sớm:

```onion
def max(a: Int, b: Int): Int {
  if a > b {
    return a
  }
  return b
}
```

<!-- en: a8303a19c0 -->
### Thân là biểu thức

Với hàm ngắn gọn, hãy ưu tiên thân dạng biểu thức dùng `=`:

```onion
def square(x: Int): Int = x * x
```

<!-- en: 140bbbf7d8 -->
## Hàm cục bộ

`def` bên trong phương thức, hoặc bên trong bất kỳ khối nào, khai báo một hàm chỉ khối đó nhìn thấy:

```onion
def total(xs: List[Int]): Int {
  var sum = 0
  def add(x: Int): void { sum += x }
  def fact(k: Int): Int {
    if k <= 1 { return 1 }
    return k * fact(k - 1)
  }
  foreach x in xs { add(fact(x)) }
  return sum
}
```

- Nó đọc và gán được các biến cục bộ xung quanh (`sum` ở trên).
- Nó có thể tự gọi chính mình. Nó nhìn thấy được từ chỗ khai báo đến cuối khối.
- Các hàm khai báo liền kề nhau có thể gọi lẫn nhau theo thứ tự bất kỳ ([ví dụ](#local-functions-that-call-each-other)).
- Bên trong khối, nó che mọi hàm hoặc phương thức cùng tên. Đối số mà nó không nhận được là lỗi biên dịch; hàm bên ngoài không được thử.
- Nó là một giá trị hàm, nên có thể truyền đi: `val f: (Int) -> Int = fact`.
- Dấu ngoặc là bắt buộc, kể cả khi không có tham số: `def now(): Long = ...`.
- Các tham số cuối của nó có thể có giá trị mặc định: `def log(text: String, level: Int = 1): void { ... }`. Giá trị mặc định được tính ở mỗi lời gọi bỏ qua nó.
- Đối số được đưa theo thứ tự, không theo tên. Nó không nhận varargs hay tham số kiểu, nhưng dùng được tham số kiểu của phương thức bao quanh.
- Tự gọi ở vị trí trả về là [một vòng lặp](#tail-recursion), như trong phương thức: nó không làm ngăn xếp lớn thêm.

<!-- en: da65e290b9 -->
### Các hàm cục bộ gọi lẫn nhau

`sum` gọi `atom`, được khai báo sau nó:

```onion
def value(s: String): Int {
  var at = 0
  def sum(): Int {
    var n = atom()
    while at < s.length() && s[at] == '+' { at++; n += atom() }
    return n
  }
  def atom(): Int {
    if s[at] == '(' { at++; val n = sum(); at++; return n }
    at++
    return s[at - 1] - '0'
  }
  return sum()
}

println(value("1+(2+3)+4"))   // 10
```

Cách này dùng được với các hàm khai báo liền kề nhau. Một câu lệnh khác chen giữa, chẳng hạn `val`, sẽ kết thúc nhóm: hàm ở trên không nhìn thấy hàm ở dưới.

<!-- en: d0b7621d36 -->
## Biểu thức lambda

<!-- en: f7478270b5 -->
### Cú pháp lambda

Hàm ẩn danh dùng cú pháp `(params) -> { body }`. Gọi giá trị hàm như mọi hàm khác, bằng `f(args)`:

```onion
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

val result: Int = double(5)  // 10
```

Nếu đã biết kiểu hàm đích, có thể bỏ kiểu tham số:

```onion
val double: (Int) -> Int = (x) -> { return x * 2; }
```

Khi không ghi rõ kiểu hàm, kiểu trả về được suy ra:

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

<!-- en: 7fdd9b70b0 -->
### Lambda có nhiều tham số

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val sum: Int = add(3, 7)  // 10
```

<!-- en: 334fecef6e -->
### Lambda không có tham số

```onion
val sayHello: () -> String = () -> { println("Hello!"); return "done"; }

sayHello()
```

<!-- en: 07680e65a0 -->
### Lambda tự gọi chính nó

Một `val` có kiểu hàm có thể dùng tên của chính nó bên trong lambda:

```onion
val fact: (Int) -> Int = n -> if n <= 1 { 1 } else { n * fact(n - 1) }

println(fact(5))  // 120
```

Bắt buộc phải ghi kiểu. Nếu đã có sẵn một hàm tên `fact` trong tầm với, lời gọi sẽ tới hàm đó.

<!-- en: 176abfa0c9 -->
## Closure

Lambda có thể bắt giữ biến từ phạm vi bao quanh:

```onion
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1
    return count;
  };
}

val counter: () -> Int = makeCounter()
println(counter())  // 1
println(counter())  // 2
println(counter())  // 3
```

<!-- en: ff8688f098 -->
### Bắt giữ biến vòng lặp

```onion
var i: Int = 0
val filter: (String) -> String = (line: String) -> {
  i = i + 1
  return line + " (line " + i + ")";
}

println(filter("First"))   // "First (line 1)"
println(filter("Second"))  // "Second (line 2)"
```

<!-- en: 57dfc6c85f -->
## Kiểu hàm

Bạn có thể dùng các interface từ `Function0` đến `Function10`, hoặc cú pháp mũi tên `(A, B) -> R` (với một tham số, dấu ngoặc là tùy chọn: `A -> R`):

```onion
// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

// Function with no parameters
val func0: () -> Int = () -> { return 42; }
```

Con số cho biết số tham số:
- `Function0` - Không có tham số
- `Function1` - Một tham số
- `Function2` - Hai tham số
- ... cho đến `Function10` - Mười tham số

<!-- en: 4438d4847c -->
## Hàm bậc cao

Hàm nhận hoặc trả về hàm khác:

```onion
def applyTwice(f: (Int) -> Int, value: Int): Int {
  val temp: Int = f(value)
  return f(temp)
}

val increment: (Int) -> Int = (x: Int) -> { return x + 1; }
val result: Int = applyTwice(increment, 5)  // 7
```

<!-- en: 073e300c63 -->
## Hàm đệ quy

Hàm có thể tự gọi chính nó:

```onion
def factorial(n: Int): Int {
  if n <= 1 {
    return 1
  }
  return n * factorial(n - 1)
}

println(factorial(5))  // 120
```

<!-- en: b5735f3c4d -->
### Đệ quy đuôi

**Tối ưu lời gọi đuôi:** Onion tự động tối ưu các hàm đệ quy đuôi bằng cách chuyển chúng thành vòng lặp. Nhờ vậy đệ quy sâu không làm tràn ngăn xếp.

Khi biên dịch với `--verbose`, trình biên dịch ghi lại những phương thức được tối ưu cho đệ quy đuôi.

Hàm đệ quy đuôi xử lý được độ sâu đệ quy lớn mà không tràn ngăn xếp:

```onion
// Tail-recursive factorial with accumulator
def factorialTail(n: Int, acc: Int): Int {
  if (n <= 1) {
    return acc
  }
  return factorialTail(n - 1, n * acc)  // Tail call - optimized to loop
}

def factorial(n: Int): Int {
  return factorialTail(n, 1)
}

println(factorial(5))     // 120
println(factorial(1000))  // Works without stack overflow!
```

**Đệ quy đuôi là gì?** Lời gọi đệ quy ở "vị trí đuôi" khi nó là thao tác cuối cùng trước khi trả về. Trình biên dịch tự nhận ra mẫu này và chuyển đệ quy thành vòng lặp hiệu quả.

**Lợi ích:**
- Tránh `StackOverflowError` khi đệ quy sâu
- Dùng lượng ngăn xếp không đổi
- Hiệu năng tương đương vòng lặp

**Giới hạn:**
- Đệ quy trực tiếp được tối ưu tự động; đệ quy lẫn nhau (hai hay nhiều phương thức gọi nhau ở vị trí đuôi) *không* được nhận ra tự động
- Lời gọi đệ quy phải ở vị trí trả về (không có thao tác nào sau lời gọi)
- [Hàm cục bộ](#local-functions) cũng được tối ưu, và [lambda tự gọi chính nó](#lambda-that-calls-itself) cũng vậy

<!-- en: 4bd7b91da8 -->
### Đệ quy lẫn nhau

Hai phương thức gọi đuôi lẫn nhau không được cơ chế tự động ở trên nhận ra: mỗi lời gọi nhắm tới một phương thức *khác*, nên không bao giờ giống "phương thức tự gọi chính nó". Hãy đánh dấu mọi phương thức trong nhóm bằng `@TailRecursive` để bật tính năng này; trình biên dịch gộp chúng thành một phương thức máy trạng thái duy nhất thay vì một vòng lặp:

```onion
class Parity {
private:
  @TailRecursive
  def isEven(n: Int): Boolean {
    if n == 0 { return true }
    return isOdd(n - 1)
  }

  @TailRecursive
  def isOdd(n: Int): Boolean {
    if n == 0 { return false }
    return isEven(n - 1)
  }
public:
  def check(n: Int): Boolean = isEven(n)
}

println(new Parity().check(100000))  // true, no stack overflow
```

Nhóm chỉ được tối ưu khi mọi thành viên đều là `private`, có cùng kiểu trả về và cùng kiểu tham số, và mọi lời gọi đuôi trong nhóm đều nhắm tới một thành viên khác của nhóm. Nhóm đã đánh dấu mà không đạt các yêu cầu này không phải là lỗi; chú giải chỉ không có tác dụng, và trình biên dịch phát cảnh báo `W0016` ngay khi biên dịch, thay vì để bạn gặp `StackOverflowError` về sau. Xem đầy đủ yêu cầu ở [Tối ưu lời gọi đuôi](../compiler/tail-call-optimization.md#mutual-recursion-with-tailrecursive).

<!-- en: d80357b363 -->
## Nạp chồng phương thức

Lớp có thể có nhiều phương thức cùng tên nhưng khác kiểu tham số:

```onion
class Calculator {
  public:
    def add(a: Int, b: Int): Int = a + b

    def add(a: Double, b: Double): Double = a + b

    def add(a: String, b: String): String = a + b
}

val calc: Calculator = new Calculator
println(calc.add(5, 3))           // 8
println(calc.add(2.5, 3.7))       // 6.2
println(calc.add("Hello", "!"))   // "Hello!"
```

<!-- en: 7fe1b3439e -->
## Phương thức tĩnh

Phương thức có thể là tĩnh (ở cấp lớp) thay vì ở cấp đối tượng:

```onion
class MathUtils {
  public:
    static def square(x: Int): Int = x * x

    static def cube(x: Int): Int = x * x * x
}

// Call static methods with ::
println(MathUtils::square(5))  // 25
println(MathUtils::cube(3))    // 27
```

<!-- en: 24c1feb7d8 -->
## Ví dụ về hàm

<!-- en: 542dbb6421 -->
### Hàm filter

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def filterLines(lines: List[String], predicate: (String) -> Boolean): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach line: String in lines {
    if predicate(line) {
      result << line
    }
  }

  return result
}

val startsWithError: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

val lines: List[String] = ["INFO: OK", "ERROR: Failed", "ERROR: Timeout"]
val errors: List[String] = filterLines(lines, startsWithError)
```

<!-- en: 569c06a01e -->
### Hàm map

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def mapLines(lines: List[String], transform: (String) -> String): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach line: String in lines {
    result << transform(line)
  }

  return result
}

val toUpper: (String) -> String = (s: String) -> { return s.toUpperCase(); }

val lines: List[String] = ["hello", "world"]
val upper: List[String] = mapLines(lines, toUpper)
```

<!-- en: 0f443fd6dc -->
## Cách làm tốt

<!-- en: 4cdee96386 -->
### Một trách nhiệm

Mỗi hàm nên làm tốt một việc:

```onion
// Good: Each function has a single purpose
def readFile(path: String): String { ... }
def parseData(content: String): Data { ... }
def validateData(data: Data): Boolean { ... }

// Bad: Function does too much
def processFile(path: String): Boolean {
  // Reads, parses, validates, and saves
  ...
}
```

<!-- en: 44f668c5d2 -->
### Tên mô tả rõ

Dùng tên hàm rõ ràng, có tính mô tả:

```onion
// Good
def calculateTotalPrice(items: Item[]): Double { ... }
def isValidEmail(email: String): Boolean { ... }

// Bad
def calc(arr: Item[]): Double { ... }
def check(s: String): Boolean { ... }
```

<!-- en: 65833d821b -->
### Giữ hàm ngắn

Hướng tới các hàm vừa trong một màn hình:

```onion
def processOrder(order: Order): Boolean {
  if !validateOrder(order) {
    return false
  }

  if !chargePayment(order) {
    return false
  }

  if !shipOrder(order) {
    return false
  }

  true
}
```

<!-- en: ba2a621d7a -->
## Bước tiếp theo

- [Lớp và đối tượng](classes-and-objects.md) - Phương thức trong lớp
- [Biểu thức lambda](lambda-expressions.md) - Tìm hiểu sâu về lambda
- [Ví dụ](../examples/functional.md) - Ví dụ lập trình hàm
