<!-- en: e8ec7d6bd8 -->
# Biểu thức lambda

Biểu thức lambda là cách ngắn gọn để tạo hàm ẩn danh trong Onion.

<!-- en: db4ac7975e -->
## Cú pháp lambda

Lambda được viết là `(parameters) -> body`, trong đó thân là một biểu thức hoặc một khối:

```onion
// Expression body
val double = (x: Int) -> x * 2

// Bare single parameter (type inferred from the expected function type)
val triple: Int -> Int = x -> x * 3

// Multiple parameters
val add = (a: Int, b: Int) -> a + b

// Block body for multiple statements
val greet: () -> String = () -> { println("Hello!"); return "done"; }
```

<!-- en: 495dc7635d -->
### Lambda đặt cuối

Khi lambda là đối số cuối của lời gọi, nó có thể đứng sau lời gọi dưới dạng khối ngoặc nhọn. Tham số đứng trước `->` bên trong ngoặc, còn lambda không tham số thì không cần mũi tên: biểu thức cuối của khối là giá trị của nó. Cách này dùng được với lời gọi trên đối tượng, lời gọi tĩnh và lời gọi không kèm tên lớp, dù có danh sách đối số ở giữa hay không:

```onion
list.map { x -> x * 2 }
list.fold(0) { acc, x -> acc + x }
val f: Future[Int] = Future::async { compute() }
val g: Future[Int] = Future::async { -> compute() }   // same, with an explicit arrow
Timing::measure("step") { expensiveOperation() }
```

Có thể bỏ các tham số có giá trị mặc định đứng trước lambda, và các đối số trước nó có thể ghi tên:

```onion
def retry(times: Int, wait: Int = 100, body: () -> Int): Int = body()

retry(3) { 5 }               // retry(3, body = () -> 5)
retry(times = 3) { 5 }
```

Bản nạp chồng nhận các đối số đúng theo thứ tự viết được ưu tiên.

Tham số là record, `Map.Entry`, list hoặc mảng có thể được phân rã ngay tại chỗ. Dấu ngoặc đánh dấu các phần, và `_` bỏ qua một phần:

```onion
val prices = ["tea", "milk"].zip([300, 200])
println(prices.map { (name, yen) -> "#{name}: #{yen}" })       // [tea: 300, milk: 200]
println(prices.fold(0) { total, (_, yen) -> total + yen })     // 500
```

- `{ (a, b) -> ... }` nhận **một** giá trị gồm hai phần. `{ a, b -> ... }` nhận **hai** giá trị, như các phương thức riêng của map đưa ra: `ages.filter { name, age -> age > 20 }`.
- Dùng dạng này ở chỗ cần dạng kia là E0101, kèm gợi ý cho thấy dạng đúng.

Ở vị trí điều kiện (điều kiện của `if`, `while` và `do ... while`, collection của `foreach ... in`, giá trị của `match`, phần đầu của `for`), dấu `{` đứng riêng là khối câu lệnh, nên `if flag { ... }` và `foreach x in xs { ... }` vẫn có nghĩa như xưa nay. Ở đó chỉ dạng có mũi tên mới là lambda; muốn truyền lambda không mũi tên trong điều kiện, hãy đặt lời gọi trong dấu ngoặc:

```onion
if xs.any { x -> x > 0 } { println("positive") }   // arrow form: a lambda
if (once { 1 }) == 1 { println("one") }             // parenthesized: a lambda
if ready { println("go") }                          // block of the if
```

Bên trong danh sách đối số, hoặc ở bất kỳ nơi nào khác cần một giá trị, lambda trong ngoặc nhọn cần có mũi tên. `{ -> body }` ở đó là lambda không tham số, nên lời gọi nhận hai lambda vẫn dùng được ngoặc nhọn cho cả hai. Không có mũi tên, `{ "c" }` là khối có giá trị `"c"`, không phải lambda:

```onion
opt.fold({ -> "none" }, { s -> s.toUpperCase() })
val h: () -> Int = { -> 7 }
twice({ "c" })     // E0005: the argument is the String "c"
```

<!-- en: 3046f6048b -->
## Suy luận kiểu

Khi đã biết kiểu hàm đích, có thể bỏ kiểu tham số:

```onion
val add: (Int, Int) -> Int = (x, y) -> { return x + y; }
```

Nếu lambda không có kiểu hàm tường minh, kiểu trả về được suy ra từ thân:

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

Khi không có kiểu hàm đích, phải viết rõ kiểu tham số.

Lambda cũng lấy kiểu tham số từ các đối số khác, dù chúng đứng ở đâu:

```onion
def check[T](test: T -> Boolean, make: () -> T): Boolean = test.call(make.call())
def chain[T, U](x: T, f: T -> U, g: U -> Boolean): Boolean = g.call(f.call(x))

check((n) -> n > 2) { 3 }                  // `make` gives an Int, so `n` is an Int
chain(3, (x) -> "n" + x) { s -> s.length() == 2 }   // `f` gives a String, so `s` is a String
```

Các đối số vẫn được tính theo thứ tự viết.

<!-- en: 9386a1368a -->
## Gọi lambda

Giá trị hàm được gọi trực tiếp bằng cú pháp gọi hàm:

```onion
val double = (x: Int) -> x * 2
println(double(21))   // 42
```

Bên dưới, giá trị hàm là một đối tượng hiện thực `onion.Function0` .. `onion.Function10`, với phương thức duy nhất là `call`; `double(21)` được biên dịch thành `double.call(21)`. Mã Java gọi nó bằng tên đó.

Mọi giá trị là hàm đều được gọi theo cùng cách, với dấu `(` trên cùng dòng:

```onion
def adder(n: Int): Int -> Int = x -> x + n
val steps: List[Int -> Int] = [adder(1), adder(10)]

println(adder(1)(2))             // 3
println(steps[1](5))             // 15
println(((x: Int) -> x * x)(7))  // 49
```

Trường chứa một hàm cũng vậy. Phương thức hoặc phương thức mở rộng cùng tên được ưu tiên:

```onion
class Rule(val check: Int -> Boolean) { }

val even = new Rule(n -> n % 2 == 0)
println(even.check(4))           // true
```

<!-- en: dce76680e1 -->
## Kiểu hàm

Kiểu của lambda có thể viết bằng cú pháp mũi tên `(A, B) -> R`. Với một tham số, dấu ngoặc là tùy chọn (`A -> R`):

```onion
// Function with 0 parameters
val func0: () -> Int = () -> { return 42; }
val value: Int = func0()

// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }
val doubled: Int = func1(10)

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val sum: Int = func2(3, 7)
```

Kiểu hàm có thể đặt trong dấu ngoặc. `(Int -> Int)` chính là `Int -> Int`, và dễ đọc hơn khi đứng sau `as`:

```onion
val stored: Object = (x: Int) -> x * 2
val twice = stored as (Int -> Int)
println(twice(21))   // 42
```

<!-- en: bd66163707 -->
### Hàm không trả về giá trị

Với lambda chỉ có tác dụng phụ, kiểu trả về có thể viết là `void` hoặc `Unit`. Lúc chạy chúng bị xóa thành `Object`, nên thân lambda trả về `null`:

```onion
def repeat(n: Int, block: () -> Unit): void {
  for var i: Int = 0; i < n; i = i + 1 {
    block()
  }
}

repeat(3, () -> { println("tick") })
```

Không có gì lấy giá trị của lambda như vậy, nên các nhánh của `try`, `if` hoặc `match` cuối cùng không cần kiểu chung. Điều này cũng đúng với interface Java có phương thức trả về `void`:

```onion
repeat(1) { try { Integer::parseInt("x") } catch e: Exception { println("not a number") } }
```

Ở nơi kết quả được dùng, mọi nhánh vẫn phải cho ra giá trị (`E0000`).

<!-- en: c9a26fadc8 -->
## Truyền hàm hoặc phương thức

Ở nơi cần một hàm, chỉ cần tên của nó:

```onion
def twice(n: Int): Int = n * 2

println([1, 2].map(twice))        // [2, 4]
val f: Int -> Int = twice
[1, 2].forEach(println)
```

Tên đó có thể là hàm của tệp này, của tệp khác hoặc của thư viện được import, phương thức của lớp bạn đang ở trong, hoặc phương thức tĩnh mà bạn import. Biến cùng tên được ưu tiên.

Với phương thức của lớp khác, hãy viết `Type::method`:

```onion
val nums = ["1", "2"].map(Json::parse)       // s -> Json::parse(s)
val names = [" a ", "b "].map(String::trim)  // (s: String) -> s.trim()
["x", "y"].forEach(IO::println)
val larger: (Int, Int) -> Int = Math::max
```

- Phương thức tĩnh nhận các đối số của hàm. Phương thức của đối tượng nhận đối tượng nhận trước tiên.
- Phương thức tĩnh được chọn khi cả hai loại cùng có tên đó.
- Khi làm đối số của lời gọi, bản nạp chồng ít tham số nhất được dùng. Muốn dùng bản khác, hãy viết lambda.
- Trường tĩnh, hoặc hàm trả về giá trị mà không cần đối số, vẫn là chính giá trị đó.
- `val f = String::trim` là E0004 và `val f = twice` là E0002, vì không có gì cho biết muốn dùng kiểu hàm nào.

<!-- en: 8a805bdc18 -->
## Interface hàm của Java (chuyển đổi SAM)

Lambda chuyển được thành mọi interface Java có đúng một phương thức trừu tượng:

```onion
val r: Runnable = () -> println("ran")
new Thread(r).start()

val cmp: Comparator[Integer] = (a, b) -> (b as Int) - (a as Int)
Collections::sort(xs, cmp)

// Argument position works too
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 7d154db864 -->
### Đối số kiểu nguyên thủy

Onion đóng hộp đối số kiểu nguyên thủy ở cấp interface generic, nên `Comparator[Int]` được biểu diễn bên trong là `Comparator[Integer]`. Bạn vẫn viết được tham số lambda bằng kiểu nguyên thủy:

```onion
import { java.util.Comparator }

val cmp: Comparator[Int] = (a: Int, b: Int) -> a - b
Collections::sort(xs, cmp)

// The same lambda can be written directly at argument position.
Collections::sort(xs, (a: Int, b: Int) -> a - b)
```

Trình biên dịch khớp các kiểu tham số nguyên thủy với chữ ký interface đã đóng hộp và tự sinh phương thức cầu nối cần thiết. Cách này cũng dùng được với kiểu trả về nguyên thủy:

```onion
import { java.util.function.Supplier }

val s: Supplier[Int] = () -> 42
```

<!-- en: c2cb8346fe -->
## Closure

Lambda có thể bắt giữ biến từ phạm vi bao quanh:

<!-- en: c509e36649 -->
### Closure đơn giản

```onion
val multiplier: Int = 10
val multiply: (Int) -> Int = (x: Int) -> { return x * multiplier; }

println(multiply(5))  // 50
```

<!-- en: 4b554d65fb -->
### Closure có thay đổi

Closure có thể sửa các biến mà nó bắt giữ:

```onion
var count: Int = 0
val increment: () -> Int = () -> {
  count = count + 1
  return count;
}

println(increment())  // 1
println(increment())  // 2
println(increment())  // 3
```

<!-- en: 4521bfba4a -->
### Hàm tạo bộ đếm

```onion
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1
    return count;
  };
}

val counter1: () -> Int = makeCounter()
val counter2: () -> Int = makeCounter()

println(counter1())  // 1
println(counter1())  // 2
println(counter2())  // 1
println(counter1())  // 3
```

<!-- en: 3563a451d1 -->
## Hàm bậc cao

Hàm nhận lambda làm tham số:

<!-- en: 6310b98a8f -->
### Hàm filter

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def filter(items: List[String], predicate: (String) -> Boolean): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach item: String in items {
    if predicate(item) {
      result << item
    }
  }

  return result
}

val lines: List[String] = [
  "INFO: System started",
  "ERROR: Connection failed",
  "INFO: Processing data",
  "ERROR: Timeout"
]

val isError: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

val errors: List[String] = filter(lines, isError)
foreach error: String in errors {
  println(error)
}
// Output:
// ERROR: Connection failed
// ERROR: Timeout
```

<!-- en: f46926caa9 -->
### Hàm map

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def map(items: List[String], transform: (String) -> String): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach item: String in items {
    result << transform(item)
  }

  return result
}

val words: List[String] = ["hello", "world", "onion"]
val toUpper: (String) -> String = (s: String) -> { return s.toUpperCase(); }

val upper: List[String] = map(words, toUpper)
foreach word: String in upper {
  println(word)
}
// Output:
// HELLO
// WORLD
// ONION
```

<!-- en: a80322774b -->
### Hàm reduce

```onion
import { java.util.List; }

def reduce(items: List[Int], operation: (Int, Int) -> Int, initial: Int): Int {
  var accumulator: Int = initial

  foreach item: Int in items {
    accumulator = operation(accumulator, item)
  }

  return accumulator
}

val numbers: List[Int] = [1, 2, 3, 4, 5]
val sum: (Int, Int) -> Int = (acc: Int, n: Int) -> { return acc + n; }

val total: Int = reduce(numbers, sum, 0)
println(total)  // 15
```

<!-- en: f818a3ffba -->
## Ví dụ thực tế

<!-- en: 8231e5035b -->
### Lọc dòng

```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

def filterFile(filename: String, predicate: (String) -> Boolean): void {
  val reader: BufferedReader = new BufferedReader(
    new FileReader(filename)
  )

  var line: String? = null
  while (line = reader.readLine()) != null {
    if predicate(line) {
      println(line)
    }
  }

  reader.close()
}

// Filter lines starting with ERROR
val errorFilter: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

filterFile("logfile.txt", errorFilter)
```

<!-- en: 840ee27c53 -->
### Bộ so sánh sắp xếp tùy chỉnh

```onion
import {
  java.util.ArrayList;
  java.util.Collections;
  java.util.Comparator;
}

class LambdaComparator conforms Comparator[Object] {
  val compareFunc: (Object, Object) -> Int

  public:
    def this(func: (Object, Object) -> Int) {
      this.compareFunc = func
    }

    def compare(a: Object, b: Object): Int = compareFunc(a, b)
}

val list: ArrayList[String] = new ArrayList[String]()
list << "banana"
list << "apple"
list << "cherry"

val alphabetical: (Object, Object) -> Int = (a: Object, b: Object) -> {
  val s1: String = (a as String)
  val s2: String = (b as String)
  return s1.compareTo(s2);
}

val comparator: LambdaComparator = new LambdaComparator(alphabetical)
Collections::sort(list, comparator)

foreach item: Object in list {
  println((item as String))
}
// Output:
// apple
// banana
// cherry
```

<!-- en: fa8e633f5d -->
### Trình xử lý sự kiện

```onion
import {
  javax.swing.JButton;
  java.awt.event.ActionListener;
  java.awt.event.ActionEvent;
}

class LambdaActionListener conforms ActionListener {
  val handler: (ActionEvent) -> Int

  public:
    def this(h: (ActionEvent) -> Int) {
      this.handler = h
    }

    def actionPerformed(event: ActionEvent): void {
      handler(event)
    }
}

val button: JButton = new JButton("Click me")

val onClick: (ActionEvent) -> Int = (event: ActionEvent) -> {
  println("Button was clicked!")
  return 0
}

val listener: LambdaActionListener = new LambdaActionListener(onClick)
button.addActionListener(listener)
```

<!-- en: b570f1fa73 -->
## Cách làm tốt với lambda

<!-- en: 297e99483a -->
### Giữ lambda ngắn

```onion
// Good: Simple, focused lambda
val isEven: (Int) -> Boolean = (n: Int) -> { return n % 2 == 0; }

// Bad: Complex lambda (use named function instead)
val complex: (Int) -> Int = (n: Int) -> {
  val temp: Int = n * 2
  val result: Int = temp + 10
  if result > 100 {
    return result / 2;
  } else {
    return result * 3;
  }
}
```

<!-- en: b37fd52d7f -->
### Dùng tên biến mô tả rõ

```onion
// Good
val filterErrors: (String) -> Boolean = (logLine: String) -> { return logLine.startsWith("ERROR"); }

// Bad
val f: (String) -> Boolean = (x: String) -> { return x.startsWith("ERROR"); }
```

<!-- en: fb012a786b -->
### Tránh tác dụng phụ khi có thể

```onion
// Good: Pure function
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

// Less ideal: Side effect
var count: Int = 0
val incrementCounter: () -> Int = () -> {
  count = count + 1  // Modifies external state
  return count
}
```

<!-- en: 8968c2b685 -->
## Bước tiếp theo

- [Hàm](functions.md) - Hàm có tên và phương thức
- [Lớp và đối tượng](classes-and-objects.md) - Lập trình hướng đối tượng
- [Ví dụ](../examples/functional.md) - Ví dụ lập trình hàm
