<!-- en: 00bf233eb5 -->
# Mã lỗi của trình biên dịch Onion

Onion báo lỗi biên dịch bằng các mã ổn định. Trang này giải thích những mã thường gặp nhất và gợi ý cách sửa.

<!-- en: 5524f9afb0 -->
## Lỗi nội bộ

<!-- en: 3314a98f47 -->
### `I0000` — Lỗi nội bộ của trình biên dịch

Một ngoại lệ bất ngờ thoát ra từ một giai đoạn của trình biên dịch. Đây là lỗi của trình biên dịch, không phải của chương trình bạn viết. Hãy rút gọn mã nguồn thành ví dụ tối thiểu tái hiện được lỗi và gửi báo cáo.

<!-- en: c0a3d9009b -->
## Lỗi kiểu

<!-- en: 2ad12e0615 -->
### `E0000` — Kiểu không tương thích

Một giá trị thuộc kiểu này được dùng ở nơi cần kiểu khác.

```onion
val x: Int = "hello"   // E0000: String where Int expected
```

Cách sửa: chuyển đổi giá trị một cách tường minh, ví dụ bằng `Integer::parseInt(s)`. Giá trị có thể null (`T?`) dùng ở nơi cần `T` là [`E0070`](#e0070--nullable-value-used-without-a-null-check).

<!-- en: 1b63cbafde -->
### `E0001` — Kiểu toán hạng không tương thích

Một toán tử được áp dụng cho kiểu mà nó không hỗ trợ.

```onion
val b = true + 1   // E0001
```

<!-- en: b1b5297577 -->
### `E0066` — Không cho phép kiểu generic thô

Một kiểu generic được dùng mà không có đối số kiểu. Onion cấm kiểu generic thô; hãy ghi rõ các đối số kiểu.

```onion
val xs: List = [1]        // E0066: raw List
val ok: List[Int] = [1]   // fixed
```

<!-- en: 1776eed498 -->
### `E0067` — Thiếu return

Một phương thức trả về giá trị có thân dạng khối có thể kết thúc mà không trả về gì. Hãy trả về trên mọi nhánh, hoặc dùng thân dạng biểu thức.

```onion
class C {
public:
  static def f(): Int { 5 + 10 }   // E0067: value is never returned
}
```

Các cách sửa:
- Thêm `return` tường minh: `{ return 5 + 10 }`.
- Dùng thân dạng biểu thức: `def f(): Int = 5 + 10`.

<!-- en: 5dbc166ad4 -->
### `E0027` — Kiểu không boxing được

Một biểu thức kiểu `void` (kết quả của lời gọi phương thức `void`) được dùng ở nơi cần giá trị, ví dụ làm toán hạng khi nối chuỗi. `void` không có dạng boxed, nên không có gì để boxing.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a" + IO::println("b")   // E0027: IO::println returns void
    return 0
  }
}
```

Cách sửa: đừng dùng kết quả của lời gọi `void` làm giá trị; hãy viết nó thành một câu lệnh riêng.

<!-- en: 80a2a545f6 -->
### `E0028` — Cần một vị trí gán được (lvalue)

Vế trái của phép gán không phải là vị trí gán được (biến cục bộ, trường hoặc phần tử mảng), mà ví dụ là kết quả của lời gọi phương thức hoặc một literal.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    "a".length() = 3   // E0028: the left side isn't an assignable location
    return 0
  }
}
```

Cách sửa: gán cho một biến, trường hoặc phần tử mảng.

<!-- en: 2b86ccbae6 -->
### `E0036` — Không thể gán cho val

Một tên khai báo bằng `val` bị gán lại (hoặc tăng, giảm) sau lần gán đầu tiên. Đó có thể là biến cục bộ, hoặc trường thực thể được ghi từ bên ngoài hàm khởi tạo của nó.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: Int = 1
    x = 2   // E0036: x is a val, not a var
    return x
  }
}
```

Cách sửa: khai báo nó là `var` nếu nó cần thay đổi, hoặc chỉ gán trường `val` của thực thể một lần, bên trong hàm khởi tạo.

<!-- en: a9e08f9a7c -->
### `E0030` — Kiểu không phải generic

Đối số kiểu được đưa cho một kiểu không nhận đối số kiểu nào.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String[Int] = null   // E0030: String takes no type arguments
    return 0
  }
}
```

Cách sửa: bỏ các đối số kiểu (`String`, không phải `String[Int]`).

<!-- en: 7506e97078 -->
### `E0031` — Sai số lượng đối số kiểu

Một kiểu generic được áp dụng với số đối số kiểu không đúng.

```onion
class Box[T] { public: def this {} }
class Test {
public:
  static def main(args: String[]): Int {
    val b = new Box[String, String]()   // E0031: Box takes 1, not 2
    return 0
  }
}
```

Lỗi này cũng được báo khi chỗ sai nằm trong một chú thích kiểu có thể null, ví dụ `val b: Box[String, String]? = null`.

<!-- en: 8e26e72290 -->
### `E0032` — Đối số kiểu phải là kiểu tham chiếu

`void` không thể là đối số kiểu. Cú pháp hiện tại không có cách nào viết điều đó: `new Box[void]()` và `type T = void` đều là lỗi cú pháp, nên bạn sẽ không thấy mã này.

<!-- en: ca4fbcf9fb -->
### `E0033` — Phương thức không phải generic

Tại lời gọi, đối số kiểu được đưa cho một phương thức không nhận đối số kiểu nào.

```onion
class Test {
public:
  static def main(args: String[]): Int { return "abc".length[String]() }   // E0033
}
```

Cách sửa: bỏ các đối số kiểu khỏi lời gọi (`"abc".length()`).

<!-- en: 6e26d4585f -->
### `E0034` — Sai số lượng đối số kiểu của phương thức

Lời gọi một phương thức generic đưa vào số đối số kiểu tường minh không đúng.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val l = java.util.Collections::emptyList[String, String]()   // E0034: expects 1, not 2
    return 0
  }
}
```

<!-- en: 7073727327 -->
### `E0035` — Xung đột chữ ký JVM sau khi xóa kiểu

Hai phiên bản nạp chồng có kiểu tham số khác nhau trong Onion, nhưng giống nhau trên JVM. Generic bị xóa kiểu, nên ở đó `List[String]` và `List[Integer]` là cùng một kiểu.

```onion
class C {
public:
  def this {}
  def f(x: java.util.List[String]): Int = 1
  def f(x: java.util.List[Integer]): Int = 2   // E0035: both erase to f(List)I
}
```

Cách sửa: cho một phiên bản số tham số khác hoặc một lớp khác, hoặc gộp chúng thành một phương thức.

<!-- en: 9e66fdcb0d -->
## Lỗi phân giải

<!-- en: 0631ffd10c -->
### `E0002` — Không tìm thấy biến

Biến cục bộ được tham chiếu không tồn tại trong phạm vi. Khi có thể, trình biên dịch gợi ý những tên gần giống.

```onion
val userName = "ok"
println(usrName)   // E0002, suggests userName
```

<!-- en: 515520e2e5 -->
### `E0003` — Không tìm thấy lớp

Không phân giải được một tên kiểu. Hãy kiểm tra chính tả và các lệnh nhập.

```onion
val xs = new ArrayLst[String]()   // E0003, suggests ArrayList
```

Khối `extension` khai báo tham số kiểu của nó sau từ khóa. Đối số kiểu không được khai báo ở đó sẽ được phân giải như một tham chiếu kiểu thông thường:

```onion
extension List[T] {               // E0003: T is not declared
  def second: T = this[1]
}

extension[T] List[T] {            // OK
  def second: T = this[1]
}
```

Chẩn đoán kèm theo gợi ý nêu cả hai cách viết: `extension[T] List[T] { ... }` cho mọi `List`, và `extension List[Int] { ... }` cho một dạng cụ thể.

<!-- en: 5a05a09e39 -->
### `E0004` — Không tìm thấy trường

Kiểu đích không có trường nào mang tên đó. Hãy kiểm tra chính tả và mức hiển thị của trường.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a".noSuchField   // E0004
    return 0
  }
}
```

<!-- en: 913dd27f9e -->
### `E0005` — Không tìm thấy phương thức

Không có phương thức nào khớp với lời gọi. Nếu tên đó tồn tại với kiểu đối số khác, thông báo liệt kê các chữ ký có sẵn. Nếu một phương thức mà lời gọi có thể chạm tới có tên gần giống, thông báo gợi ý tên đó.

Khi chỉ có thể là một chữ ký, gợi ý sẽ nói đối số nào sai kiểu, đối số nào còn thiếu, hoặc có quá nhiều đối số. `E0021` cũng làm vậy với hàm khởi tạo.

<!-- en: 08969cb260 -->
### `E0006` — Phương thức mơ hồ

Hai phiên bản nạp chồng đều áp dụng được cho lời gọi và không phiên bản nào cụ thể hơn. Nguyên nhân thường là kiểu tĩnh của một đối số (ví dụ `null`, hoặc một kiểu cha chung) hợp với nhiều kiểu tham số không liên quan nhau.

```onion
class A {}
class B {}
class Test {
public:
  static def foo(x: A): Int = 1
  static def foo(x: B): Int = 2
  static def main(args: String[]): Int {
    foo(null)   // E0006: applicable to both foo(A) and foo(B)
    return 0
  }
}
```

Cách sửa: ép kiểu đối số để chỉ định phiên bản (`foo(null as A)`), hoặc đổi tên hay gộp một phiên bản để chỉ còn một ứng viên.

<!-- en: f878bac269 -->
### `E0011` — Định nghĩa trùng biến toàn cục

Hai khai báo `var`/`val` cấp cao nhất có cùng tên, dù có hay không có từ khóa bổ nghĩa như `static`.

```onion
static var x: Int = 1
static var x: Int = 2   // E0011: x already defined
```

<!-- en: a54b867d99 -->
### `E0012` — Định nghĩa trùng hàm

Hai hàm `def` cấp cao nhất có cùng tên và cùng kiểu tham số. Nạp chồng với kiểu tham số khác nhau vẫn được phép.

```onion
def foo(x: Int): Int { return x }
def foo(x: Int): Int { return x + 1 }   // E0012: foo(Int) already defined

def bar(x: Int): Int { return x }
def bar(x: String): String { return x }   // fine: different parameter types
```

<!-- en: bd86b73700 -->
### `E0013` — Không truy cập được phương thức

Một phương thức, hàm khởi tạo hoặc phương thức tĩnh `private` (hoặc không đủ mức hiển thị) được gọi từ bên ngoài lớp nhìn thấy nó.

```onion
class C {
private:
  static def s(): Int = 1
}
def main(args: String[]): void { IO::println(C::s()) }   // E0013
```

Phương thức `internal` chỉ gọi được trong mô-đun của nó, còn phương thức Java không có từ khóa truy cập chỉ gọi được từ mô-đun mang tên gói của nó. Từ mọi nơi khác, cả hai đều là E0013.

<!-- en: 63f2415443 -->
### `E0014` — Không truy cập được trường

Một trường không công khai được đọc hoặc ghi từ bên ngoài lớp khai báo nó.

```onion
class Plain {
  var value: String
public:
  def this(v: String) { value = v }
}
val p = new Plain("orig")
p.value = "changed"   // E0014: value is not public
```

<!-- en: 2aab41ba18 -->
### `E0015` — Không truy cập được lớp

Một thành viên được chọn trên giá trị có kiểu tĩnh là lớp `internal` khai báo trong mô-đun khác. Quyền truy cập tính theo mô-đun: lớp `internal` chỉ thấy được trong mô-đun (phần tiền tố có dấu chấm trước tên lớp) khai báo nó.

```onion
module pkg.a
internal class Hidden {
public:
  var n: Int
  def this { n = 1 }
}
```

```onion
module pkg.b
import { pkg.a.Hidden }
class UseIt {
public:
  static def main(args: String[]): Int {
    val h: Hidden = null
    return h.n   // E0015: Hidden is internal to pkg.a
  }
}
```

Gọi tên một lớp như vậy cũng là E0015 (`new Hidden()`, `val h: Hidden`), và gọi tên một lớp Java không công khai từ gói khác cũng vậy.

Cùng mã này báo một kiểu lồng nhau thuộc phần `private:` được gọi tên bên ngoài kiểu ngoài cùng bao quanh nó:

```onion
class Outer {
private:
  record Secret(n: Int)
}
val s = new Outer.Secret(1)   // E0015: Secret is private to Outer
```

<!-- en: eee40cc424 -->
### `E0016` — Kế thừa vòng tròn

Chuỗi kiểu cha của một lớp hoặc giao diện (`extends`/`conforms`) quay lại chính nó, trực tiếp hoặc qua một kiểu trung gian.

```onion
class A extends B {
}
class B extends A {   // E0016: A -> B -> A cyclicity
}
```

Cách sửa: phá vòng lặp; một trong hai không được mở rộng kiểu kia.

<!-- en: ac45a89506 -->
### `E0018` — Kế thừa không hợp lệ

Một lớp hoặc giao diện dùng `extends`/`conforms` với kiểu cha mà nó không được phép dùng: kiểu cha là `final`, hoặc ở vị trí của giao diện lại là một lớp (hay ngược lại), hoặc kiểu cha là `sealed` và được biên dịch ở nơi khác. Lambda cũng không thể cài đặt một giao diện sealed.

```onion
class A extends java.lang.String { public: def this {} }   // E0018: String is final
```

Cách sửa: mở rộng một lớp không phải `final`, hoặc chỉ dùng `conforms` với giao diện và `extends` với lớp.

<!-- en: c3265b83e1 -->
### `E0019` — Lời gọi phương thức không hợp lệ

Phương thức `static` được gọi qua một thực thể (`obj.m(...)` hoặc `obj?.m(...)`) thay vì qua chính lớp.

```onion
class A {
public:
  def this {}
  static def s(): Int = 1
}
class Test {
public:
  static def main(args: String[]): Int { return new A().s() }   // E0019
}
```

Cách sửa: gọi nó qua lớp, `A::s()`.

<!-- en: d20cdcdd83 -->
### `E0071` — Gọi tĩnh trên thực thể

`s::m()` được dùng trong khi `s` là biến cục bộ, không phải kiểu; đây là thói quen từ Java và Kotlin khi dùng `::` trên thực thể. Thay vì báo chung chung "không tìm thấy kiểu", trình biên dịch chỉ ngay cách sửa.

```onion
class Test {
public:
  static def main(args: String[]): void {
    val s: String = "hi"
    IO::println(s::length())   // E0071: s is a variable, not a type
  }
}
```

Cách sửa: dùng `.` để gọi trên thực thể (`s.length()`); `::` chỉ dành cho thành viên tĩnh của kiểu. Một kiểu thật trùng tên với biến cục bộ vẫn được phân giải đúng; lỗi này chỉ xảy ra khi `::` áp dụng cho một biến.

<!-- en: d28529afef -->
### `E0091` — Dùng lớp làm giá trị

Tên lớp được dùng ở nơi cần giá trị, thường là trước dấu `.`. Đây là trường hợp ngược với `E0071`.

```onion
static def main(args: String[]): void {
  IO::println(System.currentTimeMillis())   // E0091: System is a class, not a variable
}
```

Cách sửa: dùng `::` cho thành viên tĩnh (`System::currentTimeMillis()`). `.` dành cho thành viên của thực thể.

<!-- en: 910411e56c -->
### `E0092` — Không thể tạo thực thể của kiểu nguyên thủy

`new` được áp dụng cho kiểu nguyên thủy (`Int`, `Long`, `Double`, `Boolean`, `Byte`, `Short`, `Char`, `Float`).

```onion
static def main(args: String[]): void {
  val d = new Double(1.5)   // E0092: Double is primitive, not a class
}
```

Cách sửa: viết literal (`val d = 1.5`). Ở nơi cần đối tượng, boxing là tự động. Các lớp bao là `JByte`, `JShort`, `JCharacter`, `JInteger`, `JLong`, `JFloat`, `JDouble` và `JBoolean`.

<!-- en: e2c59631e7 -->
### `E0020` — Không thể trả về giá trị

Trong phương thức có kiểu trả về không phải `void` lại có `return;` đơn độc, hoặc một `return` cho biểu thức kiểu `void` ở nơi cần giá trị.

```onion
class Test {
public:
  static def f(): Int { return }   // E0020: f must return an Int
  static def main(args: String[]): Int { return 0 }
}
```

Cách sửa: trả về một giá trị thuộc kiểu đã khai báo (`return 0`), hoặc đổi kiểu trả về của phương thức thành `void`.

<!-- en: 945c18c891 -->
### `E0021` — Không tìm thấy hàm khởi tạo

Không có hàm khởi tạo nào khớp với các đối số. Trình biên dịch liệt kê các hàm khởi tạo có sẵn.

<!-- en: 8cd040d089 -->
### `E0022` — Hàm khởi tạo mơ hồ

Hai phiên bản nạp chồng của hàm khởi tạo đều áp dụng được cho lời gọi `new`. Nguyên nhân thường là kiểu tĩnh của một đối số (ví dụ `null`) hợp với nhiều kiểu tham số không liên quan nhau.

```onion
class C {
public:
  def this(a: String) {}
  def this(b: StringBuilder) {}
}
class Test {
public:
  static def main(args: String[]): Int { val c = new C(null); return 0 }   // E0022
}
```

Cách sửa: ép kiểu đối số để chỉ định phiên bản (`new C(null as String)`), hoặc sửa hay gộp một hàm khởi tạo để chỉ còn một ứng viên.

<!-- en: a77751308b -->
### `E0023` — Cần một giao diện

Một vị trí đòi hỏi kiểu giao diện (kiểu khai báo của trường ủy quyền bằng `forward`, hoặc kiểu đích của literal bao đóng `{ ... }`) lại nhận một kiểu không phải giao diện, ví dụ một lớp.

```onion
class A {
  forward val x: String   // E0023: String is a class, not an interface
public:
  def this { x = "a" }
}
```

Cách sửa: khai báo trường hoặc đích bằng một kiểu giao diện, hoặc bỏ `forward` nếu thật ra không cần ủy quyền.

<!-- en: 6e193d5afd -->
### `E0037` — Phương thức trừu tượng chưa được cài đặt

Một lớp không cài đặt phương thức trừu tượng do giao diện mà nó tuân theo bằng `conforms` (hoặc lớp trừu tượng mà nó mở rộng bằng `extends`) khai báo, và chính lớp đó cũng không được khai báo `abstract`.

```onion
interface I { def m(): Int }
class A conforms I {   // E0037: A must implement m() or be declared abstract
public:
  def this {}
}
```

Cách sửa: cài đặt các phương thức còn thiếu, hoặc khai báo lớp là `abstract`.

<!-- en: 17173b592d -->
### `E0038` — Không thể tạo thực thể của lớp trừu tượng

Biểu thức `new` nhắm vào một lớp khai báo `abstract`, dù bản thân nó có khai báo phương thức trừu tượng hay không.

```onion
abstract class Shape {
public:
  abstract def area(): Int
}
class Test {
public:
  static def main(args: String[]): Int {
    val s: Shape = new Shape();   // E0038: Shape is abstract
    return 0
  }
}
```

Cách sửa: tạo thực thể của một lớp con cụ thể.

<!-- en: 6ffe46f5a9 -->
### `E0039` — Không thể ghi đè phương thức final

Một phương thức đánh dấu `override` nhắm vào phương thức mà lớp cha khai báo `final`.

```onion
class A {
public:
  def this {}
  final def m(): Int = 1
}
class B extends A {
public:
  def this {}
  override def m(): Int = 2   // E0039: A.m is final
}
```

Cách sửa: bỏ `override`, hoặc bỏ `final` khỏi phương thức của lớp cha nếu thật sự muốn ghi đè.

<!-- en: 2cc5877bd4 -->
### `E0068` — Không tìm thấy phương thức để ghi đè

Một phương thức đánh dấu `override` thực ra không ghi đè gì cả: không lớp cha hay giao diện nào trong chuỗi kiểu cha khai báo phương thức có tên (và chữ ký) đó.

```onion
class Base {
public:
  def helper(): Int { return 1; }
}
class Sub extends Base {
public:
  override def notInBase(): Int { return 2; }   // E0068: no such method on Base
}
```

Cách sửa: sửa tên hoặc chữ ký cho khớp với phương thức cần ghi đè, hoặc bỏ `override` nếu đây là phương thức mới.

<!-- en: 739ae71fad -->
### `E0072` — Phương thức trừu tượng có thân

Một phương thức khai báo rõ là `abstract` lại có thân. `abstract` và thân mâu thuẫn nhau, nên trình biên dịch từ chối thay vì lặng lẽ bỏ thân đi.

```onion
abstract class B {
public:
  abstract def foo(): Int { return 99 }   // E0072: abstract method cannot have a body
}
```

Cách sửa: bỏ `abstract` để giữ thân (phương thức cụ thể), hoặc bỏ thân để nó vẫn trừu tượng. Phương thức default của giao diện (có thân, không có từ khóa `abstract`) không bị ảnh hưởng.

<!-- en: 125af1186a -->
### `E0040` — Không thể gọi phương thức trên kiểu nguyên thủy

Biểu thức đích của lời gọi phương thức có kiểu `void`; thường là do nối tiếp một lời gọi ngay vào kết quả của lời gọi khác không trả về gì.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    IO::println("a").toString()   // E0040: println returns void
    return 0
  }
}
```

Cách sửa: tách hai lời gọi thành các câu lệnh riêng.

<!-- en: 100a2c6d31 -->
### `E0041` — Đích của lời gọi phương thức không hợp lệ

Lời gọi phương thức (hoặc truy cập chỉ mục `[...]`) nhắm vào một biểu thức có kiểu không thể làm đối tượng nhận: ví dụ giá trị kiểu lớp có thể null (`T?`) chưa được mở gói, hoặc kiểu ký tự đại diện không có cận trên cụ thể.

```onion
class Box {
public:
  def this {}
}
class Test {
public:
  static def main(args: String[]): Int {
    val b: Box? = null;
    val v = b[0];   // E0041: Box? is not a valid method call target
    return 0
  }
}
```

Cách sửa: loại trừ `null` trước (`if b != null { ... }`, `b ?: default`, hoặc `b?.method()`/`b?[...]`) để đối tượng nhận có kiểu xác định, không thể null.

<!-- en: 87d02d73c4 -->
### `E0061` — Kiểu thành phần record không được `from re"..."` hoặc mệnh đề `shape` hỗ trợ

Một mệnh đề đọc văn bản thành record gặp kiểu thành phần mà nó không đọc được.

```onion
record Inner(x: Int)
record R(a: String, b: Inner) from re"(\S+) (\S+)"   // E0061: Inner is not a supported component type
```

| Mệnh đề | Các kiểu thành phần nó đọc được |
|---|---|
| `from re"..."`, `shape name = re"..."`, `shape name = config` | `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`; một enum; một giá trị `java.time`; `BigDecimal`, `BigInteger`, `UUID`, `URI`; và `T?` của bất kỳ kiểu nào trong số đó |
| `shape name = json`, `yaml`, `toml` | như trên; một record có shape loại này của riêng nó; `List[T]` và `Map[String, T]` của các kiểu đó; và `T?` của bất kỳ kiểu nào trong số đó |

Thành phần `T?` vắng mặt là `null`. Những thứ sau là E0061 trong mọi mệnh đề: `Map` có khóa kiểu khác, mảng, `List[List[S]]`, `List[S?]`, và record không có shape:

```onion
record Inner(x: Int)                                   // no json shape
record R(a: String, b: Inner) { shape doc = json }     // E0061: shape doc = json cannot read Inner
```

Mọi shape của một record đọc cùng các thành phần. Vì vậy record có `List[String]` không thể đồng thời có shape regex. Thông báo nêu tên mệnh đề thất bại.

Cách sửa: dùng một kiểu trong bảng, hoặc cho record lồng nhau `shape doc = json` của riêng nó.

<!-- en: 060bb28f85 -->
### `E0062` — Kiểu thành phần record không được `derive!` hỗ trợ

`derive!(Json)` và `derive!(Yaml)` đọc và ghi các thành phần là một giá trị duy nhất: `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, một enum, một giá trị `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, và `T?` của bất kỳ kiểu nào trong số đó.

```onion
record Inner(z: Int)
record Bad(a: String, b: Inner) derive!(Json)   // E0062: Inner cannot be serialized
```

Thành phần `T?` đọc khóa bị thiếu hoặc `null` thành `null`, và ghi lại `null`. Giá trị sai kiểu vẫn làm cả record thất bại:

```onion
record Person(name: String, nickname: String?) derive!(Json)
Person::fromJson("{\"name\": \"Ko\"}")                 // ok: nickname() is null
Person::fromJson("{\"name\": \"Ko\", \"nickname\": 5}") // null: nickname present as a number
```

Cách sửa: dùng một kiểu trong danh sách trên. Với danh sách và record lồng nhau, hãy dùng `shape doc = json` thay cho `derive!`.

<!-- en: 9f1941d6d1 -->
### `E0063` — Dấu hiệu `derive!` không biết

`derive!(...)` nêu một định dạng mà trình biên dịch không cài đặt. Các dấu hiệu được hỗ trợ là `Json` và `Yaml`, dùng riêng hoặc cùng nhau dưới dạng `derive!(Json, Yaml)`.

```onion
record U(a: String) derive!(Bogus)   // E0063: unknown derive! marker Bogus
```

Cách sửa: dùng `derive!(Json)`, `derive!(Yaml)` hoặc `derive!(Json, Yaml)`, hoặc bỏ mệnh đề này.

<!-- en: 473176fc53 -->
### `E0086` — Trùng thành phần record

Hai thành phần của một record có cùng tên.

```onion
record R(a: Int, a: Int)   // E0086: duplicated record component a in R
```

Cách sửa: đổi tên một thành phần.

<!-- en: 2378ff4fa3 -->
### `E0073` — Không thể duyệt trực tiếp Map

`foreach` duyệt một mảng hoặc thứ gì có `iterator()`; `Map` không thuộc loại nào.

```onion
val m = ["a": 1]
foreach k: String in m { println(k) }   // E0073
```

Hãy duyệt các mục bằng dạng tách thành phần, hoặc chọn một khung nhìn:

```onion
foreach (k, v) in m { println(k + "=" + v) }
foreach k: String in m.keySet() { println(k) }
```

<!-- en: 530349b5f7 -->
### `E0076` — Định dạng shape không biết

Mệnh đề `shape name = <format>` nêu một định dạng tài liệu mà trình biên dịch không biết. Đoán mò sẽ tạo ra một shape lặng lẽ không đọc được gì, nên đây là lỗi kèm danh sách các định dạng được hỗ trợ.

```onion
record Pt(x: Int, y: Int) {
  shape doc = xml      // E0076: supported formats are json, yaml, toml, config
}
```

Với mẫu viết tại chỗ, hãy viết `shape name = re"..."`.

<!-- en: bd1e29e83a -->
## Lỗi khả năng

Khai báo `tool` vạch ra ranh giới bằng mệnh đề `requires { ... }`. Trình biên dịch suy ra hiệu ứng của toàn bộ thân (cả những hiệu ứng gián tiếp qua các hàm thường) rồi đối chiếu với khai báo.

<!-- en: 506f57cf61 -->
### `E0077` — Tool thực hiện một hiệu ứng chưa khai báo

Thân thực hiện một hiệu ứng mà mệnh đề `requires` không bao gồm. Chẩn đoán nêu hiệu ứng còn thiếu, thứ được gọi và vị trí lời gọi.

```onion
tool sneaky(src: String, dst: String): void
  requires { read(src) }
{
  Files::writeText(dst, Files::readText(src))   // E0077: performs `write` (writeText)
}
```

Khi một hàm ở sâu hơn trong chương trình thực hiện hiệu ứng, thông báo cho thấy chuỗi lời gọi dẫn đến nó, ví dụ `calling app.Report.save -> onion.Files::writeText`.

Cách sửa: thêm khả năng còn thiếu, `requires { read(src), write(dst) }`.

<!-- en: 426bd26ef8 -->
### `E0078` — Khai báo khả năng mà thân không thể dùng đến

Một khả năng trong `requires` không được dùng: không có gì trong thân thực hiện nó. Một ranh giới trung thực chỉ liệt kê những gì thật sự xảy ra.

```onion
tool overclaim(src: String): String
  requires { read(src), net }   // E0078: `net` is unused
{
  return Files::readText(src)
}
```

Cách sửa: bỏ khả năng không dùng.

<!-- en: 124a0adf71 -->
### `E0079` — Mục khả năng không hợp lệ

Một mục trong `requires` không phải khả năng hợp lệ: tên hiệu ứng không biết, đối số cho hiệu ứng không nhận đối số, hoặc đối số không phải tên của một tham số của tool.

```onion
tool t(): Int requires { teleport } { return 0 }
  // E0079: `teleport` is not an effect

tool t2(x: String): Int requires { console(x) } { IO::println(x); return 0 }
  // E0079: `console` does not take a parameter argument

tool t3(src: String): String requires { read(nope) } { return Files::readText(src) }
  // E0079: `nope` does not name a parameter
```

Từ vựng hiệu ứng là `read write net exec env clock rand console unknown`; chỉ `read`, `write`, `net` và `exec` nhận tham số làm đối số.

<!-- en: 9d132cf860 -->
## Lỗi an toàn null

<!-- en: 9cbdf1d028 -->
### `E0057` — Tham số kiểu có thể null

Tham số kiểu trơn `[T]` có thể nhận một kiểu có thể null, nên không được truy cập trực tiếp thành viên nếu không có phép kiểm tra null hoặc cận không null.

```onion
class Box[T] {
public:
  def size(x: T): Int = x.toString().length()   // E0057
}
```

Các cách sửa:
- Dùng `?.` / `?:` / `if x != null`.
- Khai báo cận không null: `class Box[T extends Object]`.

<!-- en: 8124d25ebf -->
### `E0070` — Dùng giá trị có thể null mà không kiểm tra null

Một giá trị thuộc kiểu có thể null (`T?`) được dùng ở nơi không cho phép `null` mà không kiểm tra null.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String? = "abc"
    return x.length   // E0070: x may be null
  }
}
```

Sửa bằng một trong các cách sau:

- `?.` hoặc `?[` để truy cập an toàn
- `?:` để cho giá trị mặc định
- `!!` để khẳng định nó không phải null
- kiểm tra trước: `if x != null { ... }`

Mã này bao gồm các cách dùng sau của giá trị có thể null:

| Cách dùng | Ví dụ |
|---|---|
| truy cập thành viên, chỉ mục | `x.length`, `b[i]`, `b[i] = v` |
| một toán hạng | `n + 1`, `-n`, `n++`, `n += 1` |
| một điều kiện hoặc điều kiện canh của `match` | `if flag { }` với `Boolean?` |
| tập hợp của `foreach`, điểm biên của dải, kích thước mảng | `foreach x in xs { }`, `1..n`, `new Int[n]` |
| tách thành phần | `val (a, b) = p` |
| giá trị của `match`, trừ khi có mẫu nhận mọi thứ | `s match { case "a" => 1 }` |
| `throw`, hoặc tài nguyên của `try` | `throw e`, `try (val r = res) { }` |
| gán, khởi tạo hoặc trả về ở nơi kiểu không thể null | `val s: String = name` |

`catch e: E?` cũng là E0070. Ngoại lệ bắt được không bao giờ là null, nên hãy bỏ dấu `?`.

**Một `var` cấp cao nhất:** phép kiểm tra null không giúp được khi một hàm hoặc lambda cũng gán biến đó. Sau khi kiểm tra, nó có thể lại thành `null`:

```onion
var s: String? = "hi"
def clear(): void { s = null }
if s != null {
  IO::println(s.length)   // E0070
}
```

Hãy chép nó vào một `val` trước (`val t = s`), rồi kiểm tra `t`.

<!-- en: 3efb4700d6 -->
### `E0081` — Không đọc được tham số của tool từ dòng lệnh

Dòng lệnh của `tool` lấy từ các tham số của nó, nên mỗi tham số phải đọc được từ một đối số.

```onion
record P(x: Int)

tool takeRec(p: P): Int requires { console } { IO::println("" + p.x()); return 0 }
// E0081: parameter `p` has type P, which cannot be read from an argument.
//        Supported: String, Int, Long, Double, Float, Boolean, Short, Byte,
//        an enum of the same module, or a List of these.
```

`String[]` cũng là E0081: hãy viết `List[String]`. Danh sách không có giá trị mặc định lấy mọi đối số còn lại, nên phải là tham số bắt buộc cuối cùng. Có giá trị mặc định, nó là một cờ có thể lặp lại:

```onion
tool greet(names: List[String], titles: List[String] = []) requires { console } {
  foreach n in names { println("Hello, " + (titles + [n]).join(" ")) }
}
// $ onion greet.on ann bob --titles Dr.
```

<!-- en: 0fed4b0d9c -->
### `E0082` — Trùng tên tool

Hai `tool` có cùng tên. Nạp chồng hàm thì không sao, nhưng dòng lệnh chọn tool **chỉ theo tên**, nên tool thứ hai không bao giờ gọi được, và `--contract` liệt kê cả hai dưới cùng một tên mà không có cách nào phân biệt.

```onion
tool same(a: Int): Int requires { console } { IO::println("A"); return 0 }
tool same(b: String): Int requires { console } { IO::println("B"); return 0 }
// E0082: duplicate tool name `same`.
```

<!-- en: f0f707e8c3 -->
### `E0093` — Hai tham số ứng với cùng một cờ dòng lệnh

Tham số dạng cờ của CLI tự động `def main` hoặc của `tool` được nhận cả theo tên của nó lẫn theo kebab-case (`makeSample` nhận `--makeSample` và `--make-sample`). Khi hai tham số dạng cờ có chung một cách viết, một trong hai sẽ không bao giờ đặt được, nên tham số thứ hai bị báo lỗi lúc biên dịch.

```onion
def main(parseURL: Int = 1, parseUrl: Int = 2): void { IO::println(parseURL + parseUrl) }
// E0093: parameters `parseURL` and `parseUrl` of `main` would both answer to the
//        command-line flag `--parse-url`.
```

Hãy đổi tên một tham số. Tham số theo vị trí (không có giá trị mặc định) không có cờ và không được kiểm tra.

<!-- en: e855469fd9 -->
### `E0094` — Tham số của `main` có kiểu mà CLI tự động không đọc được

Kiểu của một tham số trong `main` cấp cao nhất dùng CLI tự động không phải kiểu vô hướng được hỗ trợ (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`), không phải enum của cùng mô-đun, cũng không phải `List` của những kiểu này. `String[]` được chấp nhận làm tham số cuối cùng.

```onion
def main(name: String, count: Int = 3, opts: Map[String, String] = [:]): Int {
  return 0
}
// E0094: `main` cannot derive a command line: parameter `opts` has type
//        Map[String,String], which cannot be read from an argument.
```

Hãy dùng một kiểu vô hướng, hoặc `List[String]` để gom các đối số ở cuối (ví dụ `def main(cmd: String, files: List[String])`).

Tham số varargs (`files: String...`) cũng là E0094: hãy viết `files: String[]`. `tool` báo cùng lỗi này là `E0081`.

<!-- en: bc27e069e1 -->
### `E0095` — Tham số `String[]` hoặc `List` của `main` đặt sai chỗ

`String[]` hoặc `List` không có giá trị mặc định lấy mọi đối số còn lại. Ở đây một tham số khác vẫn cần đối số, hoặc một `String[]` đứng cạnh một cờ.

```onion
def main(args: String[], flag: Boolean = false): void {
  IO::println("BODY RAN")
}
// E0095: `main` has a String[] or List parameter, `args`, that is not in a
//        supported position.
```

| Tham số | Có thể đứng ở đâu |
|---|---|
| `args: String[]` | một mình, hoặc cuối cùng sau các tham số bắt buộc |
| `files: List[String]` | cuối cùng trong các tham số bắt buộc; có thể có cờ bên cạnh |
| `tags: List[String] = []` | bất cứ đâu: nó là một cờ có thể lặp lại |

Ví dụ này biên dịch được với `args: List[String]`.

<!-- en: b00b3a1a24 -->
## Lỗi try/catch

<!-- en: d68ad4965a -->
### `E0083` — Mệnh đề catch không thể chạy tới

Mệnh đề `catch` đứng sau có kiểu ngoại lệ là kiểu con của (hoặc trùng với) kiểu của mệnh đề đứng trước thì không bao giờ chạy được, vì mệnh đề trước xử lý trước.

```onion
try {
  risky()
} catch e: RuntimeException {
  handle(e)
} catch e: IllegalArgumentException {
  // E0083: IllegalArgumentException is a RuntimeException, already caught above
}
```

Hãy sắp xếp lại để kiểu cụ thể hơn đứng trước, hoặc bỏ mệnh đề không thể chạy tới. Các phương án trong cùng một mệnh đề multi-catch (`catch e: A | B`) không được đối chiếu với nhau.

<!-- en: d1efabd4d9 -->
## Lỗi phương thức mở rộng

<!-- en: 33b32a0268 -->
### `E0084` — Trùng phương thức mở rộng

Một khối `extension` có hai phương thức cùng tên và cùng kiểu tham số.

```onion
extension Double {
  def pct(): String = "" + this
  def pct(): String = "" + this   // E0084: duplicated extension method pct() on Double
}
```

Cách sửa: bỏ hoặc đổi tên một phương thức. Các phương thức có kiểu tham số khác nhau là nạp chồng bình thường.

<!-- en: bfa6cf332b -->
### `E0102` — Trùng khối `extension` cho cùng kiểu nhận

Một tệp có hai khối `extension` cho đúng cùng một kiểu nhận.

```onion
extension List[Int] { def foo(): Int = 1 }
extension List[Int] { def bar(): Int = 2 }   // E0102: an extension block for List[int] is already defined
```

Cách sửa: đặt các phương thức vào một khối. `extension List[Int]` và `extension List[String]` là hai kiểu khác nhau và có thể đứng cạnh nhau.

<!-- en: e5ecf3c965 -->
### `E0103` — `foreach (a, b)` trên các phần tử không tách ra được

`foreach (a, b) in xs` duyệt các mục của một `Map` (hoặc của lớp bất kỳ có `entrySet()` riêng). Với mọi thứ khác, nó tách từng phần tử như `val (a, b) = p`: một record, một `Map.Entry`, một `List` hoặc mảng. Phần tử thuộc kiểu khác gây ra lỗi này.

```onion
record P(x: Int, y: Int)
foreach (x, y) in [new P(1, 2), new P(3, 4)] { println(x + y) }   // 3, 7
foreach (a, b) in [1, 2, 3] { println(a) }                        // E0103: List[Int]
```

Cách sửa: đặt một tên cho cả phần tử.

```onion
foreach a in [1, 2, 3] { println(a) }
```

<!-- en: 4ded780655 -->
### `E0104` — Phương thức ghi đè đổi kiểu trả về nguyên thủy

Một phương thức, hoặc phương thức truy cập của một thành phần record, ghi đè phương thức kế thừa với kiểu trả về khác, và một trong hai kiểu là nguyên thủy. Trên JVM đó không phải là ghi đè, nên lời gọi qua kiểu cha sẽ chạy phương thức kế thừa.

```onion
interface Shape { def area(): JInteger }
record Circle(area: Int) conforms Shape   // E0104: area(): Int cannot override Shape.area(): JInteger
```

Cách sửa: dùng kiểu kế thừa (`area: JInteger`), hoặc đổi tên thành phần hay phương thức.

<!-- en: 1c11eaf1bd -->
### `E0105` — Có mệnh đề hợp đồng khi hợp đồng bị tắt

Chương trình có mệnh đề `requires`, `ensures`, `invariant` hoặc `history` và được biên dịch với `--contracts off`. Hợp đồng bị lặng lẽ bỏ qua sẽ gây hiểu lầm, nên đây là lỗi.

```onion
class Counter {
  var n: Int
public:
  def get(): Int ensures result == n { return n }   // E0105: contracts are off
}
```

Cách sửa: biên dịch với `--contracts check` (mặc định), hoặc bỏ mệnh đề.

<!-- en: fd5bfdefd8 -->
### `E0106` — Hợp đồng không thuần khiết

Biểu thức hợp đồng gọi thứ có I/O, ghi bộ nhớ, hoặc thứ mà việc suy luận hiệu ứng không bảo đảm được. Hợp đồng nêu điều luôn đúng; nó không được thay đổi gì. Được phép gọi một phương thức của chương trình khi phương thức đó thuần khiết.

```onion
import { java.util.* }
class A {
public:
  def f(xs: List[Int]): Int requires xs.add(1) { return 0 }   // E0106: List.add writes to memory
}
```

Cách sửa: gọi một phương thức thuần khiết (`xs.size`, `xs.get(0)`), hoặc đưa công việc đó ra khỏi hợp đồng.

<!-- en: b0cd559f54 -->
### `E0107` — `old(...)` đặt sai chỗ

`old(e)` là giá trị của `e` khi bắt đầu vào phương thức. Nó chỉ có nghĩa đó trong `ensures` hoặc `history`. Trong `requires` hay `invariant` không có trạng thái trước đó để nhìn vào.

```onion
class A {
  var n: Int
public:
  def f(): void requires old(n) > 0 { }   // E0107
}
```

Cách sửa: dùng giá trị trơn trong `requires`, hoặc chuyển điều kiện sang `ensures`.

Bên trong lambda, `old(...)` là E0107 ngay cả trong `ensures` hay `history`: phương thức giữ giá trị lúc vào trong khung ngăn xếp của chính nó, mà lambda không đọc được (`result` và các tham số thì bắt được, `old(...)` thì không). Hãy truyền giá trị đó làm đối số:

```onion
def f(): void ensures ((o: Int) -> n >= o).call(old(n)) { n = n + 1 }
```

<!-- en: 88145b496c -->
### `E0108` — Một `history` không phải tiền thứ tự

`history` liên hệ hai trạng thái của một đối tượng. Nó phải phản xạ (`h(a, a)` đúng) và bắc cầu, để việc kiểm tra từng lời gọi một cũng là kiểm tra cả vòng đời của đối tượng. `n == old(n) + 1` không thỏa cả hai; `n > old(n)` không phản xạ.

```onion
class A {
  var n: Int
  history n == old(n) + 1   // E0108
  history n >= old(n)       // ok
}
```

Cách sửa: dùng `x >= old(x)`, `x <= old(x)` hoặc `x == old(x)`.

<!-- en: 4d6f2af2be -->
### `E0109` — Phép ghi có thể phá vỡ một `history`

`history n >= old(n)` nói rằng `n` không bao giờ giảm. Phương thức làm giảm `n` có thể phá vỡ nó. Phương thức đặt `n` thành một hằng trong khi phương thức khác tăng nó cũng vậy.

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def inc(): void requires n < 2147483647 { n = n + 1 }
}
class ResettableCounter extends Counter {
public:
  def reset(): void { n = 0 }   // E0109: inc raises n, so n can be above 0
}
```

Cách sửa: bỏ phép ghi, hoặc nới lỏng history.

- Phép ghi bên trong lambda cũng được tính.
- History trong lớp con cũng ràng buộc các phương thức mà nó kế thừa. Hãy ghi đè phương thức như vậy, hoặc khai báo history trong lớp cha.
- Khi trình biên dịch không xác định được phép ghi có giữ đúng history hay không, nó đưa ra cảnh báo `W0024`.
- Phép ghi qua một đối tượng khác (`o.n = 0`) là `E0110`.

<!-- en: cc05e7944c -->
### `E0110` — `invariant` hoặc `history` trên đối tượng thay đổi được, hoặc trường của nó bị ghi qua một đối tượng khác

Mệnh đề chỉ được nêu tên các trường thuộc kiểu nguyên thủy, `String`, enum hoặc record. Một `List` hay đối tượng khác có thể thay đổi mà lớp này không hay biết.

```onion
class A {
  var items: java.util.List
  invariant items != null   // E0110
}
```

Cách sửa: nêu tên một trường thuộc kiểu như vậy, hoặc gọi một phương thức thuần khiết đọc đối tượng đó.

Trường mà mệnh đề nêu tên chỉ được ghi qua `this` (`n` hoặc `this.n`):

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def copyFrom(o: Counter): void { o.n = n }                      // E0110
  static def at(k: Int): Counter { val c = new Counter(); c.n = k; return c }   // E0110
}
```

Cách sửa: gọi một phương thức của đối tượng kia, hoặc đặt giá trị trong hàm khởi tạo (`def this(k: Int) { n = k }`).

<!-- en: a6a2b36498 -->
### `E0111` — `invariant` hoặc `history` trên lớp có lớp cha Java

Lớp cha Java có thể có những phương thức thay đổi trạng thái, và trình biên dịch không thể chứng minh hay canh giữ chúng. Chỉ mở rộng `Object` hoặc một lớp Onion.

```onion
class A extends java.util.ArrayList[String] {
  invariant size >= 0   // E0111
}
```

<!-- en: 0df14b9433 -->
### `E0112` — History bị phá vỡ khi chạy mã

Bộ giải tìm ra một trạng thái mà ở đó một phương thức phá vỡ `history`, và việc chạy mã đã biên dịch từ trạng thái đó xác nhận điều này. `n = n + 1` với `history n >= old(n)` bị phá vỡ tại `n = 2147483647`, nơi `n + 1` quay vòng thành số âm.

Cách sửa: thêm `invariant` hoặc `requires` loại trừ trạng thái đó, hoặc nới lỏng history. Phản ví dụ không phá vỡ khi chạy thì vẫn là cảnh báo `W0021`.

<!-- en: f355a3fad5 -->
### `E0113` — Vị từ đóng cho kết quả sai

Một `static def` hoặc `def` cấp cao nhất trả về `Boolean` và nêu `ensures result` sẽ được chạy lúc biên dịch. Nó phải trả về `true`. Nếu có tham số, nó phải làm vậy với mọi giá trị mẫu.

```onion
def sums(): Boolean
  ensures result
  = 1 + 1 == 3   // E0113: false when the build runs it
```

Cách sửa: sửa biểu thức, hoặc sửa mã mà nó kiểm tra.

Lúc biên dịch, vị từ in ra màn hình, làm I/O hoặc gọi thứ có hiệu ứng không rõ sẽ không được chạy, và vị từ mất hơn 10 giây cũng vậy. Thay vào đó có cảnh báo `W0023` nêu vị trí của hiệu ứng. Mọi thứ mà lần chạy có thể chạm tới đều được tính: phương thức ghi đè, phần khởi tạo tĩnh, và các phương thức như `toString` mà thư viện gọi.

<!-- en: 6faa6b6a0a -->
### `E0114` — `Shape` không đi về trọn vòng

Mọi `onion.Shape` đều có một hợp đồng: `parse(print(v))` phải bằng `v` với mỗi giá trị mà shape in được. Lúc biên dịch, các giá trị thuộc kiểu của shape được lấy mẫu để kiểm tra điều này. Giá trị không trở lại như cũ là E0114, kèm giá trị đó và `--contract-seed` / `--contract-samples` để tái hiện.

```onion
class FixedWidth conforms Shape[Person] {
public:
  // ... print pads `name` to 10 columns and does not cut it ...
  def printable(v: Person): Boolean =   // states the domain; the default admits every value
    v.name().length() <= 10 && v.name() == v.name().trim()
}
```

Cách sửa: ghi đè `printable` để cho biết shape in được những giá trị nào, hoặc sửa `print` / `parse`. Shape có `canPrint() == false` không có nghĩa vụ gì. Kiểu giá trị không lấy mẫu được là cảnh báo `W0022`, không bao giờ được cho qua trong im lặng.

<!-- en: 5d6c0701a7 -->
### `E0115` — Gọi `super` tới phương thức trừu tượng

`super.f()` chạy thân của chính lớp cha. Nếu ở đó `f` là trừu tượng, hoặc bị bỏ ngỏ bởi một lớp trừu tượng cài đặt giao diện, thì không có thân nào để chạy. Khi chưa có lỗi này, lời gọi vẫn biên dịch được rồi ném `AbstractMethodError`.

```onion
abstract class Base {
public:
  abstract def f(): Int
}
class Child extends Base {
public:
  override def f(): Int = 2
  def g(): Int = super.f()   // E0115
}
```

Cách sửa: gọi phương thức ghi đè trên `this` (`f()`), hoặc cho phương thức của lớp cha một thân.

<!-- en: 9c1a85e213 -->
### `E0116` — Các phương thức default không liên quan nhau cho cùng một phương thức

Một lớp tuân theo hai giao diện đều cho cùng một phương thức có thân, và không giao diện nào mở rộng giao diện kia. JVM không chọn được, nên trước khi có lỗi này lời gọi vẫn biên dịch được rồi ném `AbstractMethodError`. Java cũng từ chối lớp như vậy.

```onion
interface A { def g(): Int = 1 }
interface B { def g(): Int = 2 }
class C conforms A, B {   // E0116
public:
  def this {}
}
```

Cách sửa: ghi đè phương thức trong lớp (`override def g(): Int = 1`). Phương thức mà lớp kế thừa từ lớp cha cũng giải quyết được, và phương thức default trong một giao diện mở rộng các giao diện kia cũng vậy.

<!-- en: ab9821e3d9 -->
## Lỗi khai báo

<!-- en: f3e4cdb6aa -->
### `E0007` — Trùng biến cục bộ

Cùng một tên được khai báo hai lần làm biến cục bộ trong cùng phạm vi.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x = 1
    val x = 2   // E0007: x is already declared in this scope
    return 0
  }
}
```

Cách sửa: đổi tên một biến, hoặc bỏ khai báo thừa.

<!-- en: ca95c1581d -->
### `E0008` — Trùng lớp

Hai lớp cấp cao nhất (hoặc giao diện, record, enum) có cùng tên.

```onion
class A { public: def this {} }
class A { public: def this {} }   // E0008: A is already declared
```

Cách sửa: đổi tên hoặc bỏ một khai báo.

<!-- en: 9ffbc65ab5 -->
### `E0009` — Trùng trường

Cùng một tên trường được khai báo hai lần trong một lớp.

```onion
class A {
  var x: Int
  var x: Int   // E0009: x is already declared on A
public:
  def this {}
}
```

Cách sửa: bỏ trường bị trùng, hoặc đặt cho nó tên khác.

<!-- en: f23ac022c7 -->
### `E0010` — Trùng phương thức

Một lớp có hai phương thức cùng tên và cùng kiểu tham số.

```onion
class Test {
public:
  def m(): Int = 1
  def m(): Int = 2   // E0010: m() is already declared on Test
  static def main(args: String[]): Int { return 0 }
}
```

Cách sửa: đổi tên một phương thức, hoặc cho nó kiểu tham số khác.

Thành phần của record đã có phương thức truy cập, nên record không thể định nghĩa phương thức cùng tên không có tham số:

```onion
record R(a: Int) {
public:
  def a(): Int = 42   // E0010: component a: Int already generates a(): Int
}
```

Record còn có `equals(Object)`, `hashCode()` và `toString()`. Phương thức thực thể công khai hoặc protected thay thế phương thức được sinh ra. Phương thức riêng tư hoặc `static` là E0010:

```onion
record R(name: String) {
public:
  static def toString(): String = "s"   // E0010: clashes with the generated toString()
}
```

<!-- en: 8c4552d33a -->
### `E0025` — Trùng hàm khởi tạo

Hai hàm khởi tạo của cùng một lớp có kiểu tham số giống hệt nhau, nên không cái nào là nạp chồng hợp lệ của cái kia.

```onion
class A {
public:
  def this(x: Int) {}
  def this(y: Int) {}   // E0025: this(Int) is already declared on A
}
```

Cách sửa: cho một hàm khởi tạo kiểu tham số khác, hoặc bỏ hàm bị trùng.

<!-- en: c148f3113b -->
### `E0026` — Trùng phương thức được sinh ra

Mệnh đề như `shape doc = json` sinh ra phương thức mang tên của nó, ở đây là `doc()`. Tên đó đã bị chiếm: bởi phương thức truy cập của một thành phần, hoặc bởi mệnh đề khác.

```onion
record Point(x: Int, doc: String) {
  shape doc = json   // E0026
}
```

Cách sửa: đổi tên mệnh đề hoặc thành phần.

<!-- en: efb4c3767e -->
### `E0029` — Trùng tham số kiểu

Cùng một tên tham số kiểu xuất hiện hai lần trong danh sách tham số kiểu của một lớp, giao diện hoặc phương thức.

```onion
class Box[T, T] { public: def this {} }   // E0029: T is already declared
```

Cách sửa: đặt tên khác nhau cho các tham số kiểu.

<!-- en: 662b63bee2 -->
### `E0051` — Cần kiểu trả về

Một hàm cấp cao nhất hoặc phương thức mở rộng không khai báo kiểu trả về, và trình biên dịch không suy ra được. Thường là vì hàm tự đệ quy, nên không có thân đã định kiểu để suy ra kiểu.

```onion
def f(n: Int) = f(n)   // E0051: f needs an explicit return type
def main(): void { }
```

Cách sửa: ghi rõ kiểu trả về của hàm, ví dụ `def f(n: Int): Int = f(n)`.

<!-- en: f566943dbf -->
### `E0052` — Tham số của lambda phải ghi kiểu

Một tham số của lambda không có chú thích kiểu, và ngữ cảnh của lambda không cho trình biên dịch một kiểu hàm để suy ra kiểu của tham số.

```onion
val f = (x) -> x + 1   // E0052: x's type can't be inferred here
def main(): void { }
```

Cách sửa: ghi rõ kiểu của tham số (`(x: Int) -> x + 1`), hoặc dùng lambda ở nơi đã biết kiểu đích, ví dụ truyền thẳng làm đối số cho phương thức có tham số khai báo kiểu hàm.

<!-- en: 58e1e5abe8 -->
### `E0053` — Bí danh kiểu vòng tròn

Hai hay nhiều bí danh `type` tham chiếu lẫn nhau, nên việc phân giải bất kỳ cái nào cũng sẽ đệ quy vô hạn.

```onion
type A = B
type B = A   // E0053: A -> B -> A
```

Cách sửa: phá vòng lặp bằng cách cho ít nhất một bí danh trỏ đến một kiểu cụ thể.

<!-- en: 0d11da177b -->
### `E0054` — Trùng bí danh kiểu

Cùng một tên bí danh `type` được khai báo hai lần trong cùng phạm vi.

```onion
type A = java.lang.String
type A = java.lang.Integer   // E0054: A is already declared
```

Cách sửa: đổi tên hoặc bỏ một khai báo.

<!-- en: b1e2d4b6dd -->
### `E0055` — Hàm phải có thân

Một hàm cấp cao nhất được khai báo không có thân (không có `{ ... }` cũng không có `= expr`). Khác với phương thức của lớp, hàm cấp cao nhất không bao giờ trừu tượng được, nên luôn phải có phần cài đặt.

```onion
def f(): Int;   // E0055: f requires a body
def main(): void { }
```

Cách sửa: cho hàm một thân.

<!-- en: 7a8cf9c07e -->
### `E0085` — Phương thức tĩnh không có thân

Một phương thức `static` không có thân. Nó cũng không thể trừu tượng, vì phương thức tĩnh không bao giờ bị ghi đè.

```onion
class LineFilter {
public:
  static def main(args: String[]): void
  // E0085: static method main must have a body
}
```

Cách sửa: thêm thân, hoặc bỏ `static` để khai báo một phương thức thực thể trừu tượng.

<!-- en: 5f469477f0 -->
### `E0120` — Khai báo annotation không hợp lệ

Khai báo `annotation` đòi hỏi thứ mà tệp class không chứa được: thành phần thuộc kiểu khác, giá trị mặc định không phải literal thuộc kiểu của thành phần, hoặc một tên `on` hay `retention` không biết.

```onion
annotation Route(path: Object)            // E0120: a component cannot be an Object
annotation Retry(times: Int = "three")    // E0120: the default is not an Int
```

Cách sửa: dùng kiểu nguyên thủy, `String`, `Class`, enum, annotation hoặc mảng của chúng, và một literal thuộc kiểu đó làm giá trị mặc định.

<!-- en: fb56dad59e -->
### `E0096` — Phương thức trừu tượng riêng tư

Một phương thức trừu tượng (`def` không có thân) là riêng tư. Thành viên khai báo trước mọi phần `public:`/`protected:` là riêng tư, mọi thứ dưới `private:` cũng vậy, và phương thức riêng tư không ghi đè được, nên không lớp con nào có thể cài đặt nó. JVM từ chối tổ hợp `ACC_PRIVATE|ACC_ABSTRACT`.

```onion
abstract class Shape {
  abstract def area(): Double
  // E0096: abstract method area cannot be private ...
}
```

Cách sửa: khai báo nó dưới `public:` hoặc `protected:`.

<!-- en: 6aa09c0bb3 -->
### `E0097` — Trùng `instance` cho cùng (trait, kiểu)

Hai khai báo `instance` cho cùng một trait cho cùng một kiểu.

```onion
trait Numeric[T] { def zero(): T }
instance Numeric[Integer] { def zero(): Integer = 0 }
instance Numeric[Integer] { def zero(): Integer = 1 }
// E0097: instance Numeric[Integer] is already defined ...
```

Cách sửa: bỏ một khai báo, hoặc gộp chúng. Kiểu nguyên thủy và kiểu boxed của nó (`Int` và `Integer`) được tính là cùng một kiểu.

<!-- en: 5ac0e0255f -->
### `E0098` — Enum ADT trộn tham số dùng chung với các trường hợp `case`

Một enum có các trường hợp `case` lại có tham số của riêng nó. Trong enum như vậy, mỗi trường hợp khai báo các trường của mình.

```onion
enum Mixed(tag: String) {
  case A(x: Int)
  case B
}
// E0098: enum Mixed mixes shared parameters with `case` cases ...
```

Cách sửa: chuyển dữ liệu dùng chung vào các trường hợp, hoặc bỏ từ khóa `case` (`enum Mixed(tag: String) { A("a"), B("b") }`).

<!-- en: 4f100b179e -->
### `E0121` — Trường hoặc hàm khởi tạo trong thân enum `case`

Thân của enum có các trường hợp `case` khai báo `val`, `var` hoặc `def this`. Enum như vậy trở thành giao diện sealed, vốn chỉ chứa phương thức. Trước đây thành viên này bị bỏ đi mà không báo lỗi.

```onion
enum Shape {
  case Circle(radius: Double)
  case Origin
public:
  static val PI: Double = 3.14
}
// E0121: enum Shape has `case` cases, so its body can declare only methods ...
```

Cách sửa: biến hằng thành `static def` (`static def pi(): Double = 3.14`), và đặt dữ liệu của từng trường hợp vào chính trường hợp đó.

<!-- en: 60272777b2 -->
### `E0122` — Mệnh đề shape mà enum không thể có

Enum có các trường hợp `case` có thể có shape `json`. Khóa `type` chứa tên của trường hợp. Những thứ sau không diễn đạt được theo cách đó:

- định dạng khác, như `shape doc = yaml` hoặc `shape line = re"..."`
- enum không có trường hợp `case`
- enum có tham số kiểu
- trường hợp có trường tên `type`

```onion
enum Event {
  shape doc = yaml
  case Closed(reason: String)
}
// E0122: enum Event can only have a json shape ...
```

Cách sửa: viết `shape doc = json`. Với enum chỉ gồm các hằng, hãy đọc một `String` rồi dùng `Color::valueOf(name)`. Đổi tên trường mang tên `type`.

<!-- en: 2e83a4d051 -->
### `E0123` — Cách dùng không khớp với cú pháp

Các phần của cách dùng có kiểu cú pháp hoặc hình dạng không đúng.

```onion
import syntax { timing.* }

val a = "3"s                 // E0123: expected Expr[Int] here, but this is Literal[String]
retry!(3 time) { poll() }    // E0123: expected "times" here, but this is `time`
```

Cách sửa: viết theo dạng mà thông báo nêu ra. Xem [Macro](../guide/macros.md).

<!-- en: bdc843681e -->
### `E0124` — Cú pháp chưa được nhập

Cách dùng như `1s` hoặc `retry!(...)` không có cú pháp nào được nhập, hoặc nằm trong chính tệp định nghĩa nó.

```onion
println(1s)
// E0124: `s` is not imported. Add this line after `module`: import syntax { timing.seconds }
```

Cách sửa: thêm dòng `import syntax`. Hãy định nghĩa cú pháp trong tệp khác với nơi dùng nó.

<!-- en: 87417a6960 -->
### `E0125` — `import syntax` sai

Một `import syntax` nêu tên mô-đun hoặc cú pháp không tồn tại, hoặc hai lệnh nhập cho cùng một dạng.

```onion
import syntax { timing.*; other.* }

val t = 1s    // E0125: `s` could be timing.seconds or other.sec
```

Cách sửa: nhập một trong hai theo tên. Nhập theo tên được ưu tiên hơn `.*`.

<!-- en: d072237a41 -->
### `E0126` — Định nghĩa cú pháp không thể hoạt động

Không đọc được mẫu, hoặc khuôn mẫu sẽ tác động lên mã xung quanh nơi dùng.

```onion
module lib

syntax(days) n:Expr[Int] "d" : Int = n                 // E0126: `3d` is already a Double
syntax(now)[T] now!() body:Block[T] : T = { return body }  // E0126: a template cannot use `return`
```

Cách sửa: làm theo thông báo. [Macro](../guide/macros.md#rules-for-a-definition) liệt kê các quy tắc.

<!-- en: a89eddaeab -->
### `E0127` — Cách dùng bị cú pháp từ chối

Định nghĩa từ chối cách dùng này bằng thông báo riêng, viết bằng `error("...")`.

```onion
within!(3) { poll() }    // E0127: write 3s or 500ms (from syntax timing.within)
```

Cách sửa: làm theo điều thông báo nói.

<!-- en: ba259976ac -->
### `E0128` — Phần cài đặt phương thức của giao diện không công khai

Một phương thức cài đặt phương thức của giao diện lại là `protected` hoặc `internal`. Lời gọi qua giao diện sẽ không chạm tới được nó.

```onion
interface Greeter { def greet(): String }
class Impl conforms Greeter {
public:
  def this {}
protected:
  def greet(): String = "hi"   // E0128: greet() implements a method of Greeter, so it must be public
}
```

Cách sửa: chuyển phương thức sang phần `public:`, hoặc bỏ `internal`. Lớp trừu tượng có thể giữ nguyên nó, nếu mọi lớp con cụ thể đều ghi đè bằng phương thức công khai.

<!-- en: 9ba45f8e94 -->
### `E0129` — `match` dùng làm giá trị mà không có trường hợp mặc định

Một `match` có kết quả được dùng (gán, trả về, truyền đi) lại không có `case _ =>`. Khi không trường hợp nào khớp thì sẽ không có giá trị.

```onion
val r: String = v match { case 1 => "a" }   // E0129
```

Cách sửa: thêm `case _ => ...`. `match` trên kiểu sealed liệt kê đủ mọi trường hợp thì không cần (nếu thiếu thì là E0042).

Mẫu record nhìn vào bên trong một thành phần chỉ bao gồm những giá trị mà nó nhận. Thông báo nêu một giá trị bị bỏ sót:

```onion
record Flags(a: Boolean, b: Boolean)

val n: Int = flags match {     // E0129: not covered: Flags(false, _)
  case Flags(true, _) => 1
}
```

<!-- en: e463b90a6f -->
### `E0130` — Một trường không có giá trị

Hàm khởi tạo có thể kết thúc mà không cho trường giá trị nào. Khi đó trường sẽ được đọc là `null`, hoặc là `0` với `val`.

```onion
class User {
  val name: String        // E0130 when a constructor does not set it
  var nickname: String?   // fine: null is a value of String?
  var visits: Int         // fine: starts at 0
public:
  def this(name: String) {
    if name != "" { this.name = name }   // not set when name is ""
  }
}
```

Phép kiểm tra bao gồm mọi `val`, và mọi `var` có kiểu không cho phép `null`. Trường `static` cần có giá trị ngay tại khai báo.

Sửa bằng một trong các cách sau:

- Cho giá trị ngay tại khai báo: `var name: String = ""`.
- Đặt giá trị cho trường trên mọi nhánh của mọi hàm khởi tạo. Nhánh ném ngoại lệ không tính.
- Khai báo kiểu là `T?` khi `null` thật sự là một giá trị của trường.

<!-- en: fbd5976025 -->
### `E0099` — Enum đồng nhất có tham số kiểu

Một enum đồng nhất (không có trường hợp `case`) khai báo tham số kiểu. Enum đồng nhất được biên dịch thành `java.lang.Enum`, mà JVM không cho phép là generic; chỉ enum ADT (có các trường hợp `case`, khai triển thành giao diện sealed cùng các record) mới có thể là generic.

```onion
enum Color[T] { RED, GREEN }
// E0099: enum Color cannot take type parameters ...
```

Cách sửa: bỏ các tham số kiểu, hoặc tổ chức lại thành enum ADT (`case`) nếu mỗi trường hợp thật sự cần đối số kiểu riêng.

<!-- en: 1f468a4d41 -->
### `E0100` — Các phương án gắn tên trong cùng một `case`

Một `case` phân cách các mẫu bằng `|`, và một trong số đó gắn tên: mẫu kiểu, mẫu tách thành phần, mẫu biểu thức chính quy, hoặc một tên đơn thuần. Phương án khác sẽ khiến tên đó không có giá trị.

```onion
enum Shape { case Circle(radius: Double); case Square(side: Double); case Triangle(base: Double, height: Double) }
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square | t: Triangle => false   // E0100: only Triangle's binding survives
    case _ => false
  }
}
isRound(new Square(2.0))   // would throw: class Square cannot be cast to class Triangle
```

Cách sửa: viết một `case` cho mỗi mẫu:

```onion
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square => false
    case t: Triangle => false
  }
}
```

Các giá trị đơn thuần (`case 1 | 2 | 3 =>`) thì không sao.

<!-- en: ff76f126c4 -->
### `E0101` — Lambda có số tham số không đúng

Số tham số của lambda khác với số tham số của kiểu hàm mà nó cần có. Thông báo nêu cả hai con số và kiểu cần có.

```onion
val m = ["a": 1, "b": 2]
m.filter { e -> e.getValue() > 0 }      // E0101: Map's filter takes (key, value)
[1, 2].fold(0) { acc -> acc }           // E0101: fold's function takes (acc, element)
```

Cách sửa: viết lambda với các tham số mà kiểu hàm nhận: `m.filter { k, v -> v > 0 }`, `[1, 2].fold(0) { acc, x -> acc + x }`.

<!-- en: fe5818d017 -->
### `E0069` — Val cục bộ cần giá trị khởi tạo

Một `val` cục bộ được khai báo không có giá trị khởi tạo (không có `= expr`). Khác với `var`, `val` không thể gán về sau, nên `val` không có giá trị khởi tạo chỉ có thể cho giá trị không mặc định của JVM: đó là lỗi, không phải giá trị.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String   // E0069: x is never initialized
    IO::println(x)
    return 0
  }
}
```

Cách sửa: cho giá trị khởi tạo ngay tại khai báo (`val x: String = ...`), hoặc dùng `var` nếu thật sự cần gán về sau. Trường `val` được khởi tạo trong hàm khởi tạo không bị ảnh hưởng.

<!-- en: a1d1642401 -->
## Lỗi hàm khởi tạo

<!-- en: 99d650a73b -->
### `E0087` — Hàm khởi tạo phụ phải ủy quyền cho hàm khởi tạo chính

Lớp có hàm khởi tạo chính: một danh sách tham số, hoặc đối số trên `extends`. Một `def this` trong lớp không ủy quyền cho nó. Chỉ hàm khởi tạo chính gọi lớp cha và lưu các tham số `val`/`var`.

```onion
class Point(val x: Int, val y: Int) {
public:
  def this(x: Int) { }   // E0087: must delegate — write `: this(x, 0)`
}
```

Cách sửa: thêm phần ủy quyền: `def this(x: Int) : this(x, 0) { }`.

Được phép có một `def this { ... }` không tham số. Nó chạy sau khi các trường đã được đặt; cái thứ hai là E0087.

<!-- en: f19b908d54 -->
### `E0088` — Vòng lặp ủy quyền giữa các hàm khởi tạo

Hai hay nhiều hàm khởi tạo ủy quyền cho nhau thành vòng, nên không nhánh nào chạm tới hàm khởi tạo gọi lớp cha. Khi `new`, đây là `StackOverflowError`.

```onion
class C {
public:
  def this(a: Int) : this("s") { }   // E0088
  def this(s: String) : this(1) { }
}
```

Cách sửa: cho một hàm khởi tạo trong vòng không ủy quyền nữa (hoặc, trong lớp có hàm khởi tạo chính, ủy quyền cho nó).

<!-- en: 37275f48d7 -->
### `E0089` — Hàm khởi tạo trong thân record hoặc enum

Record hoặc enum có một hàm khởi tạo, tạo từ danh sách thành phần hoặc tham số của nó. Thân của nó không thể khai báo thêm.

```onion
record R(a: Int, b: Int) {
public:
  def this(a: Int) { }   // E0089
}
```

Cách sửa: dùng phương thức tạo tĩnh (`static def of(a: Int): R = new R(a, 0)`). Để kiểm tra các thành phần của record, hãy viết một `def this { ... }` không có tham số và không có `return`.

<!-- en: d18f2f6611 -->
### `E0090` — `this` trước khi ủy quyền hàm khởi tạo

Đối số của `: this(...)` hoặc `extends B(...)` dùng `this` hoặc một trường. Ở thời điểm đó đối tượng chưa tồn tại.

```onion
class F(val x: Int) {
public:
  var seed: Int = 3
  def this : this(seed) { }   // E0090: `seed` is a field of the not-yet-built object
}
```

Cách sửa: truyền một tham số hoặc hằng. Lambda ở đó có thể dùng `this`, vì nó chạy sau.

<!-- en: 1c587532f1 -->
## Lỗi điều khiển luồng

<!-- en: 8b356543ec -->
### `E0048` — Break bên ngoài vòng lặp

Một `break` (có nhãn hay không) nằm ngoài mọi vòng lặp.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    break   // E0048: no enclosing loop
    return 0
  }
}
```

Cách sửa: chỉ dùng `break` bên trong vòng lặp `while`, `for` hoặc `foreach`.

<!-- en: 2f5b35350f -->
### `E0049` — Continue bên ngoài vòng lặp

Một `continue` (có nhãn hay không) nằm ngoài mọi vòng lặp.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    continue   // E0049: no enclosing loop
    return 0
  }
}
```

Cách sửa: chỉ dùng `continue` bên trong vòng lặp `while`, `for` hoặc `foreach`.

<!-- en: 4ea1d1bd5b -->
### `E0050` — Không có thực thể hiện tại trong ngữ cảnh tĩnh

`this` được dùng bên trong phương thức `static`, nơi không có thực thể nhận nào.

```onion
class Test {
public:
  static def s(): Int { return this.hashCode() }   // E0050: s is static
  static def main(args: String[]): Int { return 0 }
}
```

Cách sửa: bỏ `static`, hoặc truyền thực thể vào một cách tường minh qua tham số.

`super` bên trong phương thức `extension` cũng là E0050, với thông báo riêng: đối tượng nhận là `this`, nên hãy gọi phương thức trên nó.

<!-- en: 6545da5cd9 -->
### `E0117` — `self` đã bỏ

`self` từng là cách viết thứ hai của `this`. Nó đã bị bỏ (RFC #2788), nên mỗi `self` là lỗi này. Một tệp báo tất cả các chỗ dùng `self` cùng lúc. Trong mã tĩnh, E0117 thay cho E0050.

```onion
class Counter {
  var n: Int
public:
  def this { self.n = 0 }   // E0117: write this.n
}
```

Cách sửa: viết `this`. `onion migrate <path>` viết lại mọi `self` trong các tệp bạn chỉ định, kể cả bên trong `#{...}` trong chuỗi.

<!-- en: 346985323d -->
### `E0118` — Một bước trong khối do không phải giá trị của monad

Trong khối `do[M]`, vế phải của mỗi `x <- e` và mỗi câu lệnh trơn phải là một giá trị của `M`. Mã này như nhau dù bước đó có kiểu gì (trước đây bước `void` là E0040 và kiểu khác là E0005).

```onion
val r = do[Option] { x <- 42; yield x }   // E0118: 42 is an Int, not an Option
val s = do[Option] { x <- [1, 2]; yield x } // E0118: a List is another monad, not an Option
```

Bước của một monad khác cũng là E0118: mỗi khối `do` làm việc trong một monad.

Cách sửa: bọc giá trị lại (`x <- Option::some(42)`), hoặc gắn giá trị thường bằng `val` bên ngoài khối. Đặt hiệu ứng phụ trong khối `yield`: `yield { println(".."); x }`.

<!-- en: c83cdcd676 -->
### `E0119` — `sum` cần thực thể `Numeric` cho kiểu phần tử

`sum` dùng được với danh sách có kiểu phần tử có thực thể `Numeric`: `Int`, `Long`, `Double`, `Float`, `BigInteger` và `BigDecimal`. Kiểu phần tử khác (`Short`, `Number`, kiểu của người dùng) là E0119. Trước đây thông báo nói thiếu một kiểu tên là `instance`.

```onion
val xs: List[Short] = [1 as Short]
xs.sum()   // E0119: sum needs a Numeric instance for Short
```

Cách sửa: `xs.sumBy { x -> x.doubleValue() }` để có tổng kiểu `Double`, hoặc khai báo `instance Numeric[Short] { ... }` sau `import { onion.typeclass.Numeric }`.

<!-- en: 4e7aefe4e0 -->
### `E0058` — Không tìm thấy nhãn

Một `break`/`continue` có nhãn nêu nhãn không gắn với vòng lặp bao quanh nào.

```onion
class Test {
public:
  static def main(args: String[]): void {
    foreach i: Int in 0..3 {
      break nosuch   // E0058: no enclosing loop labeled nosuch
    }
  }
}
```

Cách sửa: gắn nhãn cho vòng lặp đích (`outer: foreach ... { break outer }`), hoặc sửa chính tả của nhãn.

<!-- en: 166a136a77 -->
## Lỗi so khớp mẫu

<!-- en: 53afec7fee -->
### `E0042` — So khớp mẫu chưa đầy đủ

`match` trên một kiểu sealed không bao gồm mọi trường hợp.

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape

shape match {
  case Circle(r) => println("circle")
  // missing Rect case → E0042
}
```

<!-- en: 00f71d3d40 -->
### `E0043` — Đối số có tên không biết

Một lời gọi dùng cú pháp `name = value` với tên đối số không khớp tham số nào của phương thức, hàm khởi tạo hoặc hàm đã phân giải.

```onion
class T {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, nope = 2) }   // E0043: f has no parameter named nope
}
```

Cách sửa: đối chiếu chính tả của tên đối số với khai báo của đích.

<!-- en: 31235725fc -->
### `E0044` — Trùng đối số

Cùng một tham số được gắn hai lần trong một lời gọi: ví dụ một đối số có tên lặp lại tên đã dùng trước đó trong cùng lời gọi.

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, x = 2) }   // E0044: x is already bound
}
```

Cách sửa: bỏ phần gắn bị trùng.

<!-- en: eca6d47e80 -->
### `E0045` — Đối số theo vị trí đứng sau đối số có tên

Một lời gọi đặt đối số theo vị trí sau đối số có tên. Khi lời gọi đã bắt đầu đặt tên cho đối số, mọi đối số sau đó cũng phải có tên; nếu không, không rõ giá trị theo vị trí ứng với tham số nào.

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, 2) }   // E0045: 2 comes after a named argument
}
```

Cách sửa: đặt tên cho mọi đối số còn lại, hoặc chuyển các đối số theo vị trí lên trước.

<!-- en: 82b28f7ae2 -->
### `E0046` — Sai số tên gắn trong mẫu tách thành phần

Khai báo tách thành phần `val`/`var (a, b, ...)` (hoặc một mẫu tách thành phần lồng nhau) nêu số biến khác với số thành phần của record.

```onion
record Point(x: Int, y: Int)
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b, c) = new Point(1, 2)   // E0046: Point has 2 fields, 3 bindings given
    return 0
  }
}
```

Cách sửa: cho số tên gắn bằng số thành phần của record.

<!-- en: cfe613d755 -->
### `E0047` — Không phải kiểu record

`val`/`var (a, b, ...) = expr` tách thành phần được dùng với giá trị có kiểu không phải record, nên không có thành phần nào để gắn theo vị trí.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b) = "not a record"   // E0047: String is not a record type
    return 0
  }
}
```

Cách sửa: tách một giá trị record, hoặc gắn cả giá trị bằng `val`/`var` thường.

<!-- en: 642ae5ef31 -->
### `E0059` — Literal biểu thức chính quy không hợp lệ

Một literal `re"..."` (đứng riêng, trong `match case`, hoặc trong mệnh đề `from re"..."`) không phải biểu thức chính quy đúng dạng. Nó được kiểm tra lúc biên dịch, nên mẫu sai bị bắt ngay ở đó thay vì ném `PatternSyntaxException` lúc chạy.

```onion
val p = re"(unclosed"   // E0059: invalid regular expression literal
```

Cách sửa: sửa lại mẫu.

<!-- en: ccfba498e0 -->
### `E0131` — Literal thời lượng không hợp lệ

Văn bản của literal `duration"..."` không phải là một khoảng thời gian.

```onion
val limit = duration"5 minutes"   // E0131
```

Cách sửa: viết các số với đơn vị `w`, `d`, `h`, `m`, `s` và `ms`, từ lớn đến nhỏ: `duration"5m"`, `duration"1h30m"`.

<!-- en: eb89a48646 -->
### `E0060` — Số nhóm bắt không khớp với số tên gắn

Mẫu `case re"..." (b1, b2, ...)` (hoặc mệnh đề `record ... from re"..."`) nêu số tên gắn hoặc thành phần khác với số nhóm bắt của mẫu.

```onion
"x" match {
  case re"(\d+)-(\d+)" (a) => a   // E0060: pattern has 2 groups, 1 binding given
  case _ => "no"
}
```

Cách sửa: cho số tên gắn (hoặc số thành phần của record) bằng số nhóm bắt của mẫu.

<!-- en: c5e26879b8 -->
## Lỗi phân tích cú pháp

Lỗi phân tích cú pháp không mang mã `E`; chúng báo token gặp phải và các token cần có.

```
Test.on:2:10: Syntax error. Encountered "{", but expecting ";"
```

<!-- en: 4bd6ecef53 -->
## Cảnh báo

Khác với mã `E`, mã `W` mặc định không làm việc biên dịch thất bại (`--warn error` biến chúng thành lỗi) và có thể tắt từng mã bằng `--Wno` (xem [Trình biên dịch](../tools/compiler.md#-wno-codes) để biết tên `--Wno` của mỗi mã).

Mã đánh dấu **(reserved)** (dành riêng) đã được khai báo và có thể nêu trong `--Wno`, nhưng chưa có giai đoạn biên dịch nào báo nó, nên nó không bao giờ xuất hiện trong nhật ký biên dịch.

| Mã | Ý nghĩa |
|------|---------|
| `W0001` | biến không dùng |
| `W0002` | lệnh nhập không dùng (dành riêng) |
| `W0003` | mã không thể chạy tới |
| `W0004` | tính năng không khuyến khích dùng (dành riêng) |
| `W0005` | biến che khuất biến khác |
| `W0006` | tham số không dùng |
| `W0007` | khối rỗng (dành riêng) |
| `W0008` | ép kiểu thừa (dành riêng) |
| `W0009` | có thể truy cập qua null (dành riêng) |
| `W0010` | chuyển đổi kiểu không cần thiết (dành riêng) |
| `W0011` | ép kiểu không được kiểm tra: `e as D` mà phép kiểm tra lúc chạy không thể kiểm tra các đối số kiểu của D (`o as List[String]`) hoặc D là biến kiểu (`o as T`); ép lên kiểu cha, các đối số đều là `Object`, và ép xuống kiểu con có đối số suy ra được từ nguồn (`ls as ArrayList[String]`) thì không cảnh báo |
| `W0012` | gán null cho kiểu không thể null |
| `W0013` | cú pháp nội suy chuỗi đáng ngờ |
| `W0014` | các câu lệnh cấp cao nhất bị bỏ qua vì đã định nghĩa main |
| `W0015` | giá trị nền tảng dạng boxed được ngầm mở thành kiểu nguyên thủy không thể null |
| `W0016` | có annotation `@TailRecursive` nhưng không tối ưu được phương thức hoặc nhóm đệ quy tương hỗ của nó |
| `W0017` | tệp `META-INF/onion/effect-table.txt` của một jar thư viện sai dạng và bị bỏ qua toàn bộ (báo kèm jar và dòng) |
| `W0018` | bảng hiệu ứng của một jar thư viện nêu các lớp nằm ngoài jar; các mục đó bị bỏ qua |
| `W0019` | kết quả của một phương thức builder bất biến (`Http.Request.header`, ...) bị bỏ đi vì dùng như câu lệnh, nên lời gọi không làm gì. Bản sao đã đổi của `String`, `List`, giá trị `java.time` hoặc `BigDecimal` cũng vậy: `xs.sort()` và `s.trim()` để nguyên `xs` và `s` |
| `W0020` | tên và số tham số của một phương thức `extension` trùng hẳn với một thành viên có sẵn (của chính nó hoặc kế thừa); thành viên có sẵn luôn được ưu tiên, nên phương thức mở rộng không bao giờ được gọi |
| `W0021` | một phương thức có thể phá vỡ `history`: bộ giải tìm ra phản ví dụ (chỉ là cảnh báo, vì nó có thể dựa trên việc số nguyên quay vòng mà chương trình không bao giờ gặp) |
| `W0022` | hợp đồng của một Shape không được kiểm tra: không lấy mẫu được kiểu giá trị của nó |
| `W0023` | lúc biên dịch, một vị từ hợp đồng không được chạy: hiệu ứng của nó vượt quá `mutate` (nó in ra, làm I/O hoặc gọi thứ `unknown`), hoặc nó không xong trong 10 giây; cũng dùng cho `Shape` mà phép kiểm tra đi về (`E0114`) sẽ chạy mã có hiệu ứng như vậy, hoặc không xong kịp |
| `W0024` | một phương thức ghi vào trường mà `history` nêu tên, và không phép kiểm tra nào xác định được history còn đúng hay không: trường không phải `Int`, bộ giải không mô hình hóa được thân phương thức, phép ghi nằm trong lambda, việc chứng minh cần `invariant` của lớp (hiện chưa có gì chứng minh invariant lúc biên dịch, nên hàm khởi tạo có thể phá vỡ nó), hoặc history không có dạng `x >= old(x)`, `x <= old(x)`, `x == old(x)`. Ở đó không có gì bảo đảm cho history |
| `W0025` | một phương thức ghi đè có thể phá vỡ hợp đồng mà nó kế thừa: bộ giải tìm ra phản ví dụ (chỉ là cảnh báo, vì nó có thể dựa trên việc số nguyên quay vòng mà chương trình không bao giờ gặp) |
| `W0026` | một mệnh đề hợp đồng không được `--contracts runtime` thực thi lúc chạy, kèm lý do (là cảnh báo, để mệnh đề không được canh giữ không bao giờ bị im lặng) |
| `W0027` | hợp đồng của một phương thức được tin tưởng chứ không được kiểm chứng (`@Trusted`): thân của nó không được kiểm tra và bên gọi dựa vào nó; mỗi lần dùng đều được liệt kê |
| `W0028` | một phương thức có thể phá vỡ `ensures` của nó: bộ giải tìm ra các giá trị khiến thân kết thúc với mệnh đề sai |
| `W0030` | một phương thức không có `override` chỉ khác phương thức cụ thể được kế thừa ở `?` hoặc boxing (`dec(k: Int?)` bên cạnh `Base.dec(k: Int)`, hoặc ngược lại), nên nó là một nạp chồng riêng và lời gọi qua kiểu cha chạy phương thức của lớp cha. Phương thức ghi đè lấy đúng các kiểu tham số của lớp cha: hãy thêm `override` với các kiểu đó (`override def dec(k: Int)`), hoặc đổi tên phương thức để giữ nó riêng |
| `W0031` | một lệnh nhập bằng ký tự đại diện (`import { totally.nonexistent.pkg.* }`) nêu gói không có lớp nào trong JDK, trên classpath hoặc trong mã nguồn. Hãy kiểm tra chính tả, hoặc thêm jar vào classpath. |
| `W0032` | không còn được báo. Lớp đọc một `val` cấp cao nhất giờ luôn thấy nó đã được đặt, dù chương trình bắt đầu từ tệp nào. |
| `W0033` | một kiểu hàm được viết là `Function1[A, B]` (hoặc `Function0[R]`, `Function2[A, B, R]`, ...) ở vị trí của kiểu. Nó cùng kiểu với `A -> B`, `() -> R`, `(A, B) -> R`; hãy viết dạng mũi tên. `onion migrate` viết lại mọi chỗ. Không báo với dạng đầy đủ `onion.Function1[...]` hoặc trong `import`. |
| `W0034` | `split` của `String` nhận biểu thức chính quy, nhưng ở đây nó nhận một ký tự đặc biệt duy nhất: `path.split(".")` không cho phần nào, còn `split("\|")` cắt giữa hai chữ cái bất kỳ. Để tách tại chính ký tự đó, hãy viết `path.split(re"\.")`, cách này cũng cho một `List`. |

<!-- en: bf2566f419 -->
## Mọi mã chẩn đoán

Các phần trên giải thích, kèm ví dụ, những mã bạn dễ gặp nhất. Bảng này liệt kê mọi mã `E` và `I`, nên mã nào thấy trong nhật ký biên dịch cũng tra được; với mã `W`, xem [Cảnh báo](#warnings) ở trên.

| Mã | Ý nghĩa |
|------|---------|
| `I0000` | lỗi nội bộ của trình biên dịch: lỗi của trình biên dịch, không phải của chương trình bạn viết |
| `E0000` | cần kiểu …, nhưng kiểu … được dùng |
| `E0001` | toán tử … không áp dụng được cho kiểu … |
| `E0002` | không tìm thấy biến |
| `E0003` | không tìm thấy lớp |
| `E0004` | không tìm thấy trường ….… |
| `E0005` | không tìm thấy phương thức áp dụng được cho ….…(…) |
| `E0006` | phương thức mơ hồ |
| `E0007` | định nghĩa trùng biến cục bộ … |
| `E0008` | định nghĩa trùng lớp … |
| `E0009` | định nghĩa trùng trường ….… |
| `E0010` | định nghĩa trùng phương thức ….…(…) |
| `E0011` | định nghĩa trùng biến toàn cục … |
| `E0012` | định nghĩa trùng hàm …(…) |
| `E0013` | không truy cập được phương thức ….…(…) từ lớp … |
| `E0014` | không truy cập được trường ….… từ lớp … |
| `E0015` | lớp … không truy cập được từ lớp … |
| `E0016` | quan hệ kế thừa có … tạo thành vòng |
| `E0018` | lớp … có kế thừa không hợp lệ: … |
| `E0019` | không thể gọi phương thức ….… |
| `E0020` | phương thức này không thể trả về giá trị |
| `E0021` | không tìm thấy hàm khởi tạo áp dụng được cho …(…) |
| `E0022` | hàm khởi tạo mơ hồ |
| `E0023` | cần một giao diện, nhưng kiểu … được dùng |
| `E0025` | định nghĩa trùng hàm khởi tạo …(…) |
| `E0026` | trùng phương thức được sinh ra ….…(…) |
| `E0027` | kiểu … không phải kiểu boxing được |
| `E0028` | cần một vị trí gán được (lvalue) |
| `E0029` | định nghĩa trùng tham số kiểu … |
| `E0030` | kiểu … không nhận đối số kiểu |
| `E0031` | kiểu … cần … đối số kiểu, nhưng nhận được … |
| `E0032` | đối số kiểu … phải là kiểu tham chiếu |
| `E0033` | phương thức ….… không nhận đối số kiểu |
| `E0034` | phương thức ….… cần … đối số kiểu, nhưng nhận được … |
| `E0035` | xung đột chữ ký JVM sau khi xóa kiểu: ….…… |
| `E0036` | không thể gán cho val … |
| `E0037` | lớp … phải cài đặt phương thức trừu tượng …(…) hoặc được khai báo abstract |
| `E0038` | không thể tạo thực thể của lớp trừu tượng … |
| `E0039` | phương thức …(…) không thể ghi đè phương thức final trong … |
| `E0040` | không thể gọi phương thức … trên kiểu nguyên thủy … |
| `E0041` | kiểu … không phải đích hợp lệ cho lời gọi phương thức |
| `E0042` | so khớp mẫu chưa đầy đủ |
| `E0043` | tên tham số không biết: … |
| `E0044` | trùng đối số: … |
| `E0045` | không cho phép đối số theo vị trí đứng sau đối số có tên |
| `E0046` | sai số tên gắn trong mẫu tách thành phần |
| `E0047` | … không phải kiểu record hoặc không tồn tại |
| `E0048` | break chỉ được phép bên trong vòng lặp |
| `E0049` | continue chỉ được phép bên trong vòng lặp |
| `E0050` | không có thực thể hiện tại trong ngữ cảnh tĩnh |
| `E0051` | cần kiểu trả về cho phương thức … |
| `E0052` | tham số … của lambda phải ghi kiểu |
| `E0053` | phát hiện bí danh kiểu vòng tròn: … |
| `E0054` | trùng bí danh kiểu: … |
| `E0055` | hàm … phải có thân |
| `E0057` | giá trị của tham số kiểu … có thể null và không thể truy cập trực tiếp thành viên |
| `E0058` | nhãn … không được định nghĩa ở vòng lặp bao quanh nào |
| `E0059` | literal biểu thức chính quy không hợp lệ: … |
| `E0060` | mẫu biểu thức chính quy có … nhóm bắt nhưng nhận được … tên gắn |
| `E0061` | thành phần record … có kiểu …, không suy ra được từ mệnh đề `…` |
| `E0062` | thành phần record … có kiểu … mà derive! không tuần tự hóa được |
| `E0063` | dấu hiệu derive! không biết `…` |
| `E0066` | không cho phép kiểu thô …; hãy ghi các đối số kiểu (ví dụ |
| `E0067` | phương thức … có thể chạy đến cuối thân mà không trả về … |
| `E0068` | phương thức …(…) được đánh dấu override nhưng không ghi đè phương thức nào trong lớp cha hay giao diện của … |
| `E0069` | val cục bộ … phải được khởi tạo ngay tại khai báo |
| `E0070` | giá trị kiểu … có thể null và không thể truy cập trực tiếp thành viên |
| `E0071` | … là một biến, không phải kiểu |
| `E0072` | phương thức trừu tượng … không thể có thân (thân sẽ bị lặng lẽ bỏ qua) |
| `E0073` | không thể duyệt trực tiếp một Map (…) bằng foreach |
| `E0076` | định dạng shape không biết `…` |
| `E0077` | tool `…` thực hiện `…` ở đây (khi gọi …) nhưng không khai báo nó |
| `E0078` | tool `…` khai báo khả năng `…` nhưng không có gì trong thân thực hiện được nó |
| `E0079` | tool `…` có khả năng không hợp lệ `…`: … |
| `E0081` | tham số của tool không chuyển đổi được từ CLI |
| `E0082` | trùng tên tool `…` |
| `E0083` | mệnh đề catch cho … này không bao giờ chạy tới được: một mệnh đề catch trước đó cho … đã xử lý nó |
| `E0084` | trùng phương thức mở rộng …(…) trên … |
| `E0085` | phương thức tĩnh … phải có thân |
| `E0086` | trùng thành phần record … trong … |
| `E0087` | lớp … có hàm khởi tạo chính, nên mọi `def this` phải ủy quyền cho nó |
| `E0088` | chuỗi ủy quyền hàm khởi tạo trong … không bao giờ chạm tới hàm khởi tạo gọi lớp cha |
| `E0089` | record / enum không thể khai báo `def this`: … đã có hàm khởi tạo chuẩn tắc |
| `E0090` | `this` được dùng trong đối số ủy quyền của hàm khởi tạo trước khi đối tượng của … tồn tại |
| `E0091` | … là một lớp, không phải biến |
| `E0092` | không thể tạo thực thể của kiểu nguyên thủy … bằng `new` |
| `E0093` | các tham số `…` và `…` của `…` đều ứng với cờ dòng lệnh `--…` |
| `E0094` | tham số `…` của `main` có kiểu … không đọc được từ một đối số |
| `E0095` | `main` có tham số String[] hoặc List, `…`, ở vị trí không được hỗ trợ |
| `E0096` | phương thức trừu tượng … không thể riêng tư |
| `E0097` | thực thể … đã được định nghĩa (mỗi (trait, kiểu) chỉ được có tối đa một thực thể) |
| `E0098` | enum … trộn tham số dùng chung với các trường hợp `case` |
| `E0099` | enum … không thể nhận tham số kiểu |
| `E0100` | `case` này kết hợp nhiều hơn một mẫu kiểu/tách thành phần/biểu thức chính quy/gắn tên bằng `,` |
| `E0101` | lambda này nhận … tham số, nhưng kiểu hàm cần có … nhận … |
| `E0102` | khối extension cho … đã được định nghĩa (gộp các phương thức của cùng một kiểu vào một khối) |
| `E0103` | `foreach (a, b) in ...` duyệt các mục của một Map, hoặc tách các phần tử là record, mục, danh sách hay mảng, nhưng đây là … |
| `E0104` | …(): … không thể ghi đè ….…(): … (khi một trong hai kiểu trả về là nguyên thủy, cả hai phải cùng kiểu) |
| `E0105` | mệnh đề `…` là hợp đồng, và hợp đồng đang tắt (biên dịch với `--contracts check`) |
| `E0106` | hợp đồng này gọi …, mà nó … (hợp đồng không được làm I/O hay ghi bộ nhớ) |
| `E0107` | `old(...)` chỉ được phép trong `ensures` hoặc `history` |
| `E0108` | `history` này không phải tiền thứ tự: … không vừa phản xạ vừa bắc cầu |
| `E0109` | phép ghi này có thể phá vỡ history … trên … |
| `E0110` | một `invariant` hoặc `history` nêu tên trường chứa đối tượng thay đổi được, hoặc trường như vậy bị ghi qua một đối tượng khác |
| `E0111` | một lớp có `invariant` hoặc `history` mở rộng lớp Java |
| `E0112` | phương thức này phá vỡ history … khi chạy từ … |
| `E0113` | vị từ đóng … cho … khi được chạy lúc biên dịch |
| `E0114` | Shape … phá vỡ hợp đồng đi về của nó |
| `E0115` | `super.…(...)` gọi một phương thức trừu tượng của … |
| `E0116` | lớp … kế thừa phương thức default …(…) từ mỗi giao diện trong …, và không cái nào ghi đè những cái còn lại |
| `E0117` | `self` đã bỏ; hãy viết `this` |
| `E0118` | vế phải của `<-` (hoặc một câu lệnh) trong khối do phải là giá trị của monad, nhưng đây là … |
| `E0119` | `sum` cần thực thể `Numeric` cho kiểu phần tử: Int, Long, Double, Float, BigInteger và BigDecimal dùng được; với kiểu khác hãy viết `xs.sumBy { x -> x.doubleValue() }` |
| `E0120` | annotation …: đích không biết, retention không biết, hoặc kiểu thành phần hay giá trị mặc định không được phép |
| `E0121` | enum … có các trường hợp `case`, nên thân của nó chỉ khai báo được phương thức |
| `E0122` | enum … chỉ có thể có shape json |
| `E0123` | ở đây cần …, nhưng đây là …. Dạng đúng là: … |
| `E0124` | … chưa được nhập; hãy thêm `import syntax { … }` |
| `E0125` | không có cú pháp như vậy để nhập, hoặc … có thể là … hoặc … |
| `E0126` | định nghĩa cú pháp: mẫu hoặc khuôn mẫu không thể hoạt động |
| `E0127` | thông báo mà định nghĩa cú pháp đưa ra bằng `error("...")` |
| `E0128` | phương thức …(…) trong … cài đặt phương thức của giao diện …, nên phải công khai |
| `E0129` | `match` này được dùng làm giá trị, nên cần có `case _ =>` |
| `E0130` | trường … không có giá trị |
| `E0131` | "…" không phải là khoảng thời gian |

<!-- en: 73c9499ed9 -->
## Xem thêm

- [Đặc tả ngôn ngữ](specification.md)
- [Thư viện chuẩn](stdlib.md)
