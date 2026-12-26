<!-- en: 2b9b93955e -->
# Đặc tả ngôn ngữ

Trang này tóm tắt cú pháp và ngữ nghĩa của Onion như trình biên dịch hiện tại cài đặt. Về cú pháp, căn cứ chính thức là bộ phân tích cú pháp, `OnionFastParser.on`.

<!-- en: fe2f18f744 -->
## Cấu trúc từ vựng

<!-- en: aacfefb60c -->
### Từ khóa

```
abstract     and          as           break        case         catch
class        const        continue     def          do           else
enum         extends      extension    false        final        finally
for          foreach      forward      goto         if           import
instance     interface    internal     is           module       new
null         or           override     private      protected    public
record       return       sealed       self         static       super
synchronized this         throw        throws       trait        true
try          type         val          var          volatile     while
yield
```

Có thể dùng từ khóa làm định danh bằng cách đặt trong dấu backtick: `` `class` ``.

Hai nhóm sau không cần dấu backtick ở những chỗ chúng không thể là từ khóa:

- `type`, `record`, `instance` và `forward` là tên, trừ khi theo sau là một khai báo: `val type = 1`, `record Token(type: Kind)`, `foreach record in rows { }`.
- Mọi từ khóa trừ `class`, `this`, `super` và `new` đều là tên khi đứng sau `.`, `?.` hoặc `::`, và sau `def` có chữ ký: `p.or(q)`, `token.type()`, `Thread::yield()`, `def is(kind: Kind): Boolean`.

`self` được dành riêng nhưng đã bỏ: đó là lỗi E0117. Hãy viết `this` cho thực thể hiện tại.

<!-- en: aac8b38130 -->
### Định danh

- Bắt đầu bằng chữ cái hoặc dấu gạch dưới, theo sau là chữ cái, chữ số, dấu gạch dưới
- Phân biệt chữ hoa và chữ thường

<!-- en: 4149cd9a83 -->
### Literal

**Literal số nguyên** (dấu gạch dưới có thể nhóm các chữ số trong mọi literal số):
- Thập phân: `42`, `1_000_000`
- Thập lục phân: `0xFF`, `0xFF_FF`
- Nhị phân: `0b1010`, `0b1010_1010`
- Bát phân: `077`

Hậu tố chọn kiểu: `B` (Byte), `S` (Short), `L` (Long); số nguyên không có hậu tố là `Int`.

**Dấu phẩy động:** `3.14`, `1.23e10`, `1_234.5`: mặc định là `Double`, `f`/`F` cho `Float`, `D` để ghi rõ `Double`.

**Chuỗi:** `"text"` với các ký tự thoát thông thường; `"""..."""` cho nhiều dòng. Nội suy nhúng biểu thức bằng `#{expr}` (bên trong được phép có literal chuỗi lồng nhau). `#{expr,8}` đệm giá trị cho đủ 8 cột, căn phải; `#{expr,-8}` căn trái. `#{expr:.2f}` định dạng một số: xem [Format](stdlib.md#format-module).

**Ký tự:** `'A'`, `'\n'`. **Boolean:** `true`, `false`. **Null:** `null`.

**Literal tập hợp:** `[1, 2, 3]` tạo một `List`; `["a": 1, "b": 2]` tạo một `Map` giữ thứ tự chèn; `[:]` là map rỗng.

**Dải:** `a..b` (gồm cả điểm cuối) và `a..<b` (không gồm điểm cuối): duyệt được bằng `foreach` mà không tạo ra tập hợp. Hai `Int` tạo thành một `onion.Range`; dải có đầu mút `Long`, `Char` và `LocalDate` cũng duyệt được, còn dải của bất kỳ kiểu có thứ tự nào khác chỉ trả lời `in`: xem [dải của các giá trị khác](stdlib.md#ranges-of-other-values).

<!-- en: 81438b58a8 -->
## Hệ thống kiểu

<!-- en: 40440dd8d8 -->
### Kiểu nguyên thủy

| Kiểu | Kích thước |
|------|------|
| `Byte` / `Short` / `Int` / `Long` | số nguyên 8/16/32/64 bit |
| `Float` / `Double` | IEEE 754 |
| `Char` | Unicode 16 bit |
| `Boolean` | `true`/`false` |

Tên viết hoa chữ đầu chỉ kiểu nguyên thủy; các lớp bao (boxed) có tên `JByte`, `JInteger`, `JDouble`, v.v. Trong ngữ cảnh `Object`/ `Number`, việc boxing là tự động.

<!-- en: 698272662e -->
### Kiểu tham chiếu

- **Kiểu lớp / giao diện**, gồm cả generic đã áp đối số: `List[String]`, `Box[T]`
- **Kiểu mảng**: `T[]`, `T?[]` (phần tử có thể null), nhiều chiều `T[][]`
- **Kiểu hàm**: `Int -> Int`, `(Int, Int) -> String`
- **Kiểu có thể null**: `T?`, xem bên dưới
- **Kiểu null** (kiểu của `null`) và **kiểu đáy (bottom)** (biểu thức không trả về, như `return`/`throw`/`break`/`continue`)

<!-- en: 2d97681940 -->
### Kiểu có thể null và an toàn null

`T` không chứa được `null`; `T?` thì được. `T → T?` được mở rộng ngầm; `T? → T` cần mở gói:

- `x?.member`: lời gọi an toàn, kết quả mở rộng thành kiểu có thể null
- `xs?[i]`, `xs?[1..3]`: truy cập chỉ mục an toàn
- `x ?: default`: Elvis; khi giá trị dự phòng không thể null, kiểu kết quả cũng không còn có thể null
- `x!!`: khẳng định khác null (ném `NullPointerException` nếu là null)
- Ép kiểu thông minh: `if x != null { ... }` thu hẹp các biến cục bộ bất biến và các tham số không bao giờ bị gán lại; phép kiểm tra `is` cũng thu hẹp tương tự, còn `!(cond)` đổi nhánh được thu hẹp
- Điều này cũng đúng với một đường dẫn luôn cho cùng một giá trị, như `task.due()`: thành phần của record và trường `val`, đi từ một biến cục bộ bất biến, từ `this` hoặc từ một `val` tĩnh. `a?.b() != null` thu hẹp cả `a` lẫn `a.b()`
- Gán literal `null` cho một kiểu không thể null sẽ có cảnh báo (W0012)
- `Object` nhận mọi giá trị có thể null (nó là kiểu cao nhất, như `Any` của Scala)

<!-- en: 2d0155a2ca -->
### Generic

Generic dựa trên xóa kiểu, với cú pháp `[]`: `class Box[T]`, `def first[T](xs: List[T]): T`, `record Pair[A, B](first: A, second: B)`. Đối số kiểu chấp nhận các ký tự đại diện `?`, `? extends T`, `? super T`.

Có thể dùng kiểu nguyên thủy làm đối số kiểu. Bên trong, chúng được boxing (`Int` -> `Integer`), nên mã Onion có thể cài đặt các giao diện generic của Java như `Comparator[Int]` bằng tham số kiểu nguyên thủy. Trình biên dịch sinh ra các phương thức cầu nối cần thiết giữa hợp đồng boxing đã xóa kiểu và phần cài đặt nguyên thủy.

```onion
class IntComparator conforms Comparator[Int] {
public:
  def compare(a: Int, b: Int): Int {
    return a - b
  }
}

val nums: List[Int] = [5, 1, 3]
Collections::sort(nums, new IntComparator())
```

Khả năng null của tham số kiểu theo Kotlin:

- `[T]` trơn chấp nhận đối số kiểu có thể null (`Box[String?]`); trong thân generic, không thể truy cập trực tiếp thành viên của giá trị kiểu `T` (E0057) cho đến khi nó được thu hẹp bằng `?.`, `?:`, `!!` hoặc một phép kiểm tra null
- `[T extends B]` giới hạn `T` ở các kiểu không thể null và cho phép truy cập trực tiếp; `[T extends B?]` cho phép null trở lại với cận `B`
- Biến kiểu từ các lớp Java là kiểu *nền tảng*: dễ dãi theo cả hai chiều

<!-- en: 0faf91adc8 -->
### Chuyển đổi kiểu

Mở rộng (`Byte → Short → Int → Long → Float → Double`, `Char → Int`) là tự động. Thu hẹp cần `as`:

```onion
val i: Int = (3.14 as Int)
```

`as` cũng dùng để ép kiểu tham chiếu: `(obj as JButton).getText()`. `expr is Type` kiểm tra kiểu lúc chạy.

<!-- en: bd0612b2e9 -->
## Khai báo

<!-- en: f56d9f4804 -->
### Biến

```onion
val name: Type = expr     // immutable
var name: Type = expr     // mutable
val inferred = expr       // local type inference
val (a, b) = recordValue  // destructuring (records / Map.Entry / a List or array by index)
```

<!-- en: 057c4286e1 -->
### Hàm

```onion
def name(param: Type, opt: Type = default): ReturnType { body }
def name(param: Type): ReturnType = expression      // expression body
def vararg(parts: String...): String { ... }        // varargs
def generic[T](x: T): T { ... }                     // method type params
```

Lời gọi có thể dùng đối số có tên (`f(b = 2, a = 1)`); tham số bị bỏ qua lấy giá trị mặc định. Phương thức, hàm khởi tạo và record đều hỗ trợ đối số có tên và giá trị mặc định. Đối số được tính theo thứ tự viết.

<!-- en: 1b62c73e46 -->
### Lớp

```onion
class Name [TypeParams] [(primary params)] [extends Super[(args)]] [conforms I1, I2] {
  sections
}
```

**Hàm khởi tạo chính:** tham số `val`/`var` khai báo các trường công khai (final/thay đổi được) được gán tự động, hoặc trường có mức truy cập viết ở phía trước (`private val key: String`); tham số thường chỉ có trong hàm khởi tạo: `extends Super(args)` và phần khởi tạo trường thực thể đọc được chúng, phương thức thì không (E0002). Thân lớp là tùy chọn.

```onion
class Point(val x: Int, val y: Int)
class Dog(name: String, val breed: String) extends Animal(name)
```

**Hàm khởi tạo phụ** được khai báo bằng `def this` và ủy quyền cho một hàm khởi tạo khác của lớp bằng `: this(...)`. Trong một lớp có hàm khởi tạo chính (có danh sách tham số, hoặc đối số trên `extends`, hoặc cả hai), mọi hàm khởi tạo phụ phải ủy quyền cho nó (E0087), trừ một `def this { ... }` duy nhất không có tham số, chạy sau phần khởi tạo trường ở mỗi lần tạo đối tượng; chỉ hàm khởi tạo chính gọi hàm khởi tạo của lớp cha và lưu các trường từ tham số `val`/`var`. Một lớp không có hàm khởi tạo chính có thể khai báo các hàm khởi tạo `def this` ngầm gọi hàm khởi tạo không đối số của lớp cha.

```onion
def this(params) : this(args) { body }   // delegate to a sibling constructor
def this(params) { body }                // only in a class with no primary
def this(params) throws E1, E2 { body }  // `throws` as on a method, after any `: this(args)`
```

Thành viên mặc định là riêng tư; các phần `public:` / `protected:` / `private:` đặt mức truy cập. Thành viên `internal` không lấy mức truy cập của phần: nó chỉ thấy được trong mô-đun của nó và là package-private trên JVM, một kiểu `internal` cũng vậy. Tương tự, một thành viên hoặc lớp Java không có từ khóa truy cập chỉ dùng được từ mô-đun mang tên gói của nó. `static def` khai báo phương thức tĩnh; `static val` khai báo hằng. Phần khởi tạo trường chạy theo thứ tự khai báo, sau khi hàm khởi tạo chính lưu các tham số của nó, và chỉ trong hàm khởi tạo chính. Trong đối số của `: this(...)` hoặc `extends B(...)` không đọc được `this` hay bất kỳ trường nào (E0090); vòng lặp ủy quyền bị từ chối (E0088); record và enum không thể khai báo hàm khởi tạo khác (E0089). Một record có thể khai báo một `def this { ... }` duy nhất không có tham số và không có `return`: nó chạy trong hàm khởi tạo chuẩn tắc, trên các thành phần, trước khi chúng được lưu.

<!-- en: 4afc9a3101 -->
### Giao diện

```onion
interface Greeter {
  def name(): String                                  // abstract
  def greet(): String { return "Hello, " + this.name() }  // default method
  def shout(): String = "HEY " + this.name()          // expression body
  static def polite(name: String): String = "Dear " + name  // Greeter::polite("Ann")
}
```

Phương thức có thân được biên dịch thành phương thức default của JVM. `sealed interface` giới hạn các phần cài đặt trong đơn vị biên dịch và bật kiểm tra tính đầy đủ trong `match`. Tệp class liệt kê các kiểu con, giống như của Java. Vì vậy `match` trong mô-đun khác cũng được kiểm tra, và một lớp hay lambda ở đó không thể cài đặt giao diện này (E0018).

<!-- en: 61a9ad3897 -->
### Kiểu annotation

```onion
annotation Route(path: String, method: String = "GET") on METHOD, TYPE retention RUNTIME
```

Đoạn này khai báo một kiểu annotation để mã Java và reflection sử dụng.

- Một thành phần là kiểu nguyên thủy, `String`, `Class`, enum, annotation khác, hoặc mảng một chiều của các kiểu đó.
- Giá trị mặc định là một literal, hoặc một danh sách literal đối với mảng.
- `on` liệt kê các tên của `java.lang.annotation.ElementType`. Bỏ nó đi để cho phép mọi khai báo.
- `retention` là `SOURCE`, `CLASS` hoặc `RUNTIME` (mặc định).

Mọi thứ khác là E0120. Mã Onion chưa thể viết annotation như vậy trên khai báo của chính mình.

<!-- en: df3af3af3e -->
### Kiểu lồng nhau

Thân của lớp, record hoặc enum có thể khai báo các kiểu `class`, `record`, `interface` và `enum`, trong bất kỳ phần truy cập nào. Thân của giao diện hoặc trait cũng có thể; các kiểu lồng trong đó là công khai:

```onion
class Parser {
public:
  record Result(n: Int)
  static def run(): Result = new Result(1)
}
val r: Parser.Result = Parser::run()
```

Kiểu lồng nhau là tĩnh: nó không giữ thực thể của kiểu chứa nó và không thấy tham số kiểu của kiểu đó. Bên trong kiểu chứa (và trong các kiểu lồng trong nó), tên đơn giản của nó được phân giải trước; bên ngoài thì nó là `Host.Name`. Nó được biên dịch thành lớp thành viên `Host$Name`. Kiểu lồng viết trong phần `private:`, hoặc trước phần đầu tiên, chỉ gọi tên được bên trong kiểu ngoài cùng bao quanh nó (E0015). Các trường hợp của một enum `case` lồng nhau cũng nằm trong cùng kiểu chứa với enum đó.

<!-- en: 646182625b -->
### Record

```onion
record Point(x: Int, y: Int)
record Pair[A, B](first: A, second: B) conforms SomeInterface
```

Các thành phần trở thành trường private final với *phương thức* truy cập công khai (`p.x()`); `equals`/`hashCode`/`toString`/`copy` được sinh ra. `copy` hỗ trợ bản sao đầy đủ, bản sao một phần theo vị trí và theo tên (`p.copy(y = 9)`). Record được tách ra trong `val (a, b) = p` và trong các mẫu `match`.

Một record cũng có thể có thân `{ ... }` gồm các phương thức (phương thức thực thể, hàm tạo tĩnh, hàm phụ riêng tư và phương thức toán tử), giống như lớp hay enum. Thành viên đứng trước phần truy cập đầu tiên là riêng tư, như trong lớp. Các phương thức thấy được phương thức truy cập sinh ra cho các thành phần:

```onion
record Fraction(num: Int, den: Int) {
public:
  static def of(n: Int, d: Int): Fraction { ... }
  def plus(o: Fraction): Fraction =            // backs the `+` operator
    Fraction::of(num() * o.den() + o.num() * den(), den() * o.den())
}
```

Thân cũng có thể khai báo trường. `static val` là hằng của kiểu record (`Fraction::ZERO`). Trường thực thể được khởi tạo sau khi các thành phần được lưu, ở mỗi lần tạo, kể cả `copy`. Nó không phải là thành phần: `equals`, `hashCode`, `toString`, `copy` và các mẫu bỏ qua nó, còn một trường trùng tên với thành phần là E0009.

<!-- en: 6a7068fd9d -->
#### Record gắn mẫu (`from re"..."`)

Một record có thể tự suy ra bộ phân tích có kiểu từ hình dạng của nó bằng cách thêm một literal biểu thức chính quy ngay sau danh sách thành phần (trước các kiểu cha `conforms`, nếu có). `from` là từ khóa mềm, chỉ được nhận ra khi theo ngay sau là literal biểu thức chính quy, nên vẫn dùng được làm định danh thường:

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"
```

Hai phương thức tĩnh được sinh ra:

- `Access::parse(s: String): Access?`: khớp **có neo** trên toàn bộ chuỗi. Mỗi nhóm bắt được chuyển sang kiểu đã khai báo của thành phần tương ứng; nếu thành công thì trả về record. Khi không khớp **hoặc** khi có một chuyển đổi thất bại (ví dụ `status` không phải là số), nó trả về `null`, kết hợp được với ép kiểu thông minh và toán tử Elvis.
- `Access::parseAll(text: String): List[Access]`: tách `text` thành các dòng, phân tích từng dòng, bỏ các `null` và trả về những dòng khớp.

Các kiểu thành phần được hỗ trợ là các kiểu vô hướng `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, một enum, một giá trị `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, và `T?` của bất kỳ kiểu nào trong số đó. Số nhóm bắt được phải bằng số thành phần và biểu thức chính quy phải hợp lệ: cả hai đều được kiểm tra lúc biên dịch (số lượng không khớp là **E0060**, biểu thức chính quy sai dạng là **E0059**), còn kiểu thành phần không được hỗ trợ là **E0061**.

<!-- en: ec0302bea4 -->
#### `shape`: ranh giới có tên cho record

Mệnh đề `shape name = re"..."`, viết trong thân có ngoặc nhọn của record, sinh ra một phương thức tĩnh trả về `Shape[R]`: một sự tương ứng hạng nhất, có thể hai chiều, giữa văn bản và record. `shape` là từ khóa mềm, chỉ được nhận ra ở vị trí này, nên vẫn dùng được làm định danh thường.

```onion
record Access(time: String, method: String, path: String, status: Int) {
  shape v1 = re"(\S+) (\w+) (\S+) (\d+)"
  shape v2 = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
}

val rows = Access::v1().eachLine(logText)
```

Một shape cũng có thể đọc một tài liệu có cấu trúc thay vì một dòng, bằng cách ghi tên định dạng ở chỗ của mẫu:

```onion
record Person(name: String, age: Int) {
  shape doc = json
  shape cfg = yaml
}
```

Ở đây tên các thành phần là khóa của tài liệu. Thiếu khóa và giá trị sai kiểu là khiếm khuyết, còn tài liệu sai dạng sẽ báo dòng bị lỗi. Tên định dạng không biết là **E0076**.

Thành phần của một shape `json`, `yaml` hoặc `toml` có thể vượt ra ngoài kiểu vô hướng: một enum, một giá trị `java.time`, `BigDecimal`, `BigInteger`, `UUID` hoặc `URI`, một record hay enum `case` tự khai báo shape loại này (được đọc qua shape json đầu tiên của nó, nếu không có thì qua shape yaml hoặc toml đầu tiên), `List[T]` và `Map[String, T]` của các kiểu này, và `T?` của bất kỳ kiểu nào trong số đó, nghĩa là khóa có thể vắng hoặc là `null`. Khóa vắng mặt lấy giá trị mặc định của thành phần khi nó có, kể cả với `config`. Khiếm khuyết bên trong một cấu trúc mang theo đường dẫn của nó (`actions[2].owner`), và `jsonSchema()` mô tả dưới dạng JSON Schema các tài liệu mà một shape `json` đọc. Shape `config` hoặc regex không có danh sách, map hay record lồng nhau (**E0061**, nêu tên mệnh đề).

Một record có thể có **nhiều** shape, với bất kỳ định dạng nào. Với shape regex, kiểu của thành phần, số nhóm (**E0060**) và biểu thức chính quy (**E0059**) được kiểm tra như với `from`.

Những gì shape cho mà `from` không cho:

- **Thất bại là một giá trị có vị trí.** `parse` trả về `Outcome[R]`, và mỗi khiếm khuyết cho biết nó đến từ đâu. Khi toàn bộ văn bản không khớp, `path` của khiếm khuyết là rỗng. `parse` của `from` trả về `null` cho mọi thất bại.
- **Mọi trường hỏng cùng một lúc.** Đọc `"abc,def"` thành hai `Int` báo hai khiếm khuyết.
- **Không mất dòng nào.** `eachLine` trả về một `Outcome` cho mỗi dòng. `Outcome::values` cho các dòng đọc được, và `Outcome::defects` cho các dòng thất bại kèm số dòng. `parseAll` bỏ những dòng đó.
- **Nó cho biết có in ra được hay không.** `canPrint()` là `false` khi mẫu không có một cách viết duy nhất, chẳng hạn với dấu phân cách `\s+`.

Shape được dựng lại ở mỗi lời gọi, nên hãy gán nó vào một `val` khi đọc nhiều đầu vào. `onion.Shapes::regex` là cùng cách dựng đó dưới dạng API thường, dành cho shape trên một kiểu không phải do bạn khai báo.

<!-- en: be44eff58f -->
#### `derive!`: suy ra việc tuần tự hóa record

`derive!(Format, ...)` sau danh sách thành phần của record khiến trình biên dịch viết các phương thức tuần tự hóa của nó. Nó đứng sau mệnh đề `from re"..."` và trước `conforms`.

```onion
record User(name: String, age: Int) derive!(Json)
record Config(host: String, port: Int, debug: Boolean) derive!(Json, Yaml)
record Point(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json, Yaml)
  conforms Printable
```

Các dấu hiệu được hỗ trợ là **`Json`** và **`Yaml`**; dấu hiệu không nhận ra là **E0063**. Với mỗi dấu hiệu, trình biên dịch sinh ra hai phương thức tĩnh trên record:

| Dấu hiệu | Phương thức sinh ra | Phương thức sinh ra |
|--------|-------------------|-------------------|
| `Json` | `R::fromJson(s: String): R?` | `R::toJson(v: R): String` |
| `Yaml` | `R::fromYaml(s: String): R?` | `R::toYaml(v: R): String` |

Các phương thức suy ra là tĩnh. Lời gọi trên giá trị, `v.toJson()`, chạy `R::toJson(v)`, và `toYaml`, `toMap` cũng vậy. Phương thức, thành phần hoặc phương thức mở rộng mang tên đó được ưu tiên. Trong `record P(toJson: Int, n: Int) derive!(Json)`, `p.toJson()` là phương thức truy cập của thành phần còn `P::toJson(p)` là hàm tuần tự hóa.

`Json` còn cho `R::fromJsonList(s: String): List[R]`, và `Yaml` cho `R::fromYamlList(s: String): List[R]`. Mỗi hàm đọc một danh sách ở cấp cao nhất. Phần tử không khớp bị bỏ qua. Văn bản sai dạng, hoặc cấp cao nhất không phải danh sách, cho danh sách rỗng.

- `fromJson` và `fromYaml` trả về `null` khi không phân tích được văn bản hoặc một giá trị không chuyển đổi được. Chúng không bao giờ ném ngoại lệ.
- Với thành phần là NaN hoặc vô cực, `toYaml` ném `IllegalArgumentException`, vì YAML không đọc lại được. `toJson` ghi `null` ở đó, và `fromJson` của kết quả trả về `null`.
- Với giá trị hữu hạn, một vòng đi về cho lại cùng giá trị: `fromJson(toJson(v)) == v`.

Các kiểu thành phần được hỗ trợ là các kiểu vô hướng `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, một enum, một giá trị `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, và `T?` của bất kỳ kiểu nào trong số đó. Ngày tháng hoặc enum được ghi thành chuỗi, `BigDecimal` thành số với mọi chữ số. Thành phần thuộc kiểu khác là **E0062**. `derive!` có thể cùng tồn tại với `from re"..."` trên cùng một record; hai tính năng độc lập với nhau.

<!-- en: 2869c2b6ee -->
#### Vị từ hợp đồng: kiểm tra đặc tả lúc biên dịch

Một `static def` trả về `Boolean` và khai báo `ensures result` là một **vị từ hợp đồng**. Trình biên dịch chạy nó trong lúc biên dịch (sau khi kiểm tra kiểu, với `--contracts check`, là mặc định). Vị từ thất bại là **lỗi biên dịch**, không phải lỗi lúc chạy. Ở cấp cao nhất, cùng vị từ đó là một `def` thường.

```onion
record Pt(x: Int, y: Int) from re"(-?\d+),(-?\d+)" {
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::parse(Pt::format(p)) == p
  static def parsesThreeFour(): Boolean
    ensures result
    = Pt::parse("3,4") == new Pt(3, 4)
}
```

**Không có tham số**: một khẳng định cụ thể. Trình biên dịch tính nó và đòi hỏi `true`. Nếu nó là `false`, hoặc ném ngoại lệ, việc biên dịch thất bại với **E0113**.

**Có tham số**: một tính chất. Trình biên dịch sinh một tập giá trị mẫu cho mỗi tham số (giá trị biên, số âm và trường hợp ngẫu nhiên) rồi chạy vị từ trên chúng. Nếu có mẫu nào bác bỏ nó, việc biên dịch thất bại với **E0113** và một báo cáo gồm phản ví dụ cùng `--contract-seed` / `--contract-samples` để tái hiện. Tham số có thể thuộc các kiểu vô hướng mà `derive!` hỗ trợ (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`) hoặc chính kiểu record. Kiểu tham số không lấy mẫu được cũng là E0113, không bao giờ bị bỏ qua trong im lặng.

Chỉ riêng `ensures result` mới đánh dấu một vị từ. Hàm `Boolean` có hậu điều kiện khác, như `ensures result == (x > 0)`, mô tả hàm đó và không được chạy.

Thân dạng khối kết thúc bằng `return`; thân dạng biểu thức dùng `= expr`:

```onion
record R(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json) {
public:
  static def textRoundtrip(r: R): Boolean
    ensures result
    = R::parse(R::format(r)) == r
  static def jsonRoundtrip(r: R): Boolean
    ensures result
    = R::fromJson(R::toJson(r)) == r
}
```

Tính chất được kiểm tra ở mỗi lần biên dịch. Một thay đổi trong mẫu làm hỏng vòng đi về sẽ khiến việc biên dịch thất bại.

<!-- en: 2eca2ac649 -->
### Enum

```onion
enum Color { RED, GREEN, BLUE }

enum Planet(mass: Double) {
  MERCURY(3.3e23),
  EARTH(5.97e24)
public:
  def heavierThan(other: Planet): Boolean = this.mass() > other.mass()
}
```

Enum được biên dịch thành enum của JVM: `name()`, `ordinal()`, `values()`, `valueOf(String)` đều dùng được. Tham số kiểu record trở thành trường final có phương thức truy cập. Các thành viên sau danh sách hằng khai báo phương thức và trường; những thành viên đứng trước phần truy cập đầu tiên là riêng tư. `static val` được khởi tạo sau các hằng, và một `static val` thuộc chính kiểu enum (`static val first: Color = Color::RED`) không phải là hằng của enum: `values()` và `match` bỏ nó ra ngoài. Tham số có thể khai báo giá trị mặc định (`enum Level(code: Int, tag: String = "")`); hằng bỏ qua đối số đó sẽ nhận nó (`LOW(1)`), như trong record. Đối số có thể có tên, như trong `new R(...)`: `HIGH(9, tag = "!")`. `match` trên enum được kiểm tra tính đầy đủ khi không có `case _`.

<!-- en: 58a5e1f5c5 -->
#### Kiểu dữ liệu đại số (các trường hợp `case`)

Khi các trường hợp dùng từ khóa `case`, mỗi trường hợp khai báo các trường riêng, nên `enum` trở thành một tổng của các tích (ADT theo kiểu Scala 3) thay vì một `java.lang.Enum` đồng nhất:

```onion
enum Shape {
  case Circle(radius: Double)
  case Square(side: Double)
  case Origin
public:
  def area(): Double = this match {
    case c: Circle => c.radius() * c.radius() * 3.14
    case s: Square => s.side() * s.side()
    case o: Origin => 0.0
  }
}
```

Enum kiểu `case` được khai triển thành một `sealed interface` với một `record` cho mỗi trường hợp (phương thức trong thân enum trở thành phương thức default của giao diện), nên tính đầy đủ (`E0042`) và so khớp mẫu của `match` đều áp dụng. Trường hợp dạng tích có các trường có kiểu kèm phương thức truy cập; trường hợp đơn lẻ (`case Origin`) là record không có trường, dùng bằng `new Origin()`. `Shape.Circle` chỉ cùng một record với `Circle`. Enum như vậy là một hệ phân cấp sealed, không phải `java.lang.Enum`, nên không có `values()`/`valueOf()`/`ordinal()`. Trộn tham số dùng chung ở cấp enum với các trường hợp `case` là lỗi biên dịch (E0098), và một trường hay `def this` trong thân của nó cũng vậy (E0121).

Trước trường hợp đầu tiên, enum như vậy có thể khai báo một shape JSON. Khóa `type` chứa tên của trường hợp, và các trường của trường hợp nằm bên cạnh:

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Closed
}

Event::doc().print(new Renamed("Plan"))      // {"type":"Renamed","title":"Plan"}
Event::doc().parse("{\"type\":\"Closed\"}")    // Ok(value=Closed())
```

- Mỗi trường hợp theo các quy tắc của một record có shape `json`, và cũng nhận shape đó.
- Shape `json` của một record có thể chứa enum này, một danh sách của nó, hoặc `Event?`.
- Record tham gia enum từ bên ngoài thân của nó (`conforms Event`) không nằm trong shape: `printable` là `false` với nó, và `print` ném ngoại lệ.
- Các định dạng khác, enum generic, enum không có trường hợp nào, và một trường tên `type` là **E0122**.

<!-- en: 0506654ac7 -->
### Phương thức mở rộng

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}
```

Một khối có thể khai báo tham số kiểu sau từ khóa; chúng có hiệu lực trong kiểu nhận và trong mọi phương thức, và được suy ra từ đối tượng nhận tại lời gọi:

```onion
extension[T extends Comparable[T]] List[T] {
  def biggest(): T { ... }
}
```

Các tệp được biên dịch cùng nhau thấy phương thức mở rộng của nhau. Phương thức mở rộng của một thư viện đã biên dịch đến được một tệp nhập mô-đun của nó bằng ký tự đại diện, hoặc thuộc cùng mô-đun:

```onion
import { geo.text.* }        // every extension of module geo.text
println("a".shout())
```

- `import { geo.text.Point }` chỉ đưa vào lớp đó.
- Các tệp không có mô-đun thấy phương thức mở rộng của những tệp class cũng không có mô-đun. Nhờ vậy test của một dự án thấy được những gì trong `src/` của nó.
- Phương thức mở rộng của chính bạn thay thế phương thức của thư viện có cùng kiểu nhận và cùng tham số.
- Hai thư viện có cùng một phương thức mở rộng khiến lời gọi bị mơ hồ (E0006).

<!-- en: 36a46c4ddb -->
### Định nghĩa cú pháp

`syntax(name)` ở cấp cao nhất của tệp định nghĩa một macro. Mẫu của nó gán cho mỗi phần một kiểu cú pháp, và mỗi lần dùng được kiểm tra theo đó trước khi khai triển. Các quy tắc nằm trong [Macro](../guide/macros.md).

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = { ... }
```

- Tệp khác nhập nó bằng `import syntax { timing.seconds }` hoặc `import syntax { timing.* }`, sau `import { ... }` của tệp đó. Dùng trong chính tệp định nghĩa nó, hoặc khi chưa nhập, là E0124.
- Lần dùng không khớp với mẫu là E0123, hoặc E0127 với thông báo riêng của định nghĩa.
- `import syntax` tìm mô-đun trong số các tệp đang biên dịch, bên cạnh tệp nhập nó, hoặc trên classpath.
- Khuôn mẫu dạng `x match { case k: Literal[Int] if k.value < 0 => ...; case _ => ... }` chọn nhánh của nó ngay lúc biên dịch. `x.text` là văn bản nguồn của một đối số.
- Định nghĩa không thể hoạt động là E0126. Lệnh nhập sai hoặc mơ hồ là E0125.

<!-- en: 37387f7b6e -->
### Bí danh kiểu

```onion
type Names = List[String]
type Table[K, V] = Map[K, List[V]]
```

Bí danh vẫn dùng được sau khi biên dịch. `import { geo.* }` đưa vào các bí danh của mô-đun `geo`, còn `import { geo.Names }` hoặc `import { geo.Names as N }` đưa vào một bí danh.

<!-- en: 4d1da67d22 -->
### Hàm và giá trị cấp cao nhất của một thư viện

`import { geo.* }` cũng đưa vào các hàm và giá trị cấp cao nhất của mô-đun `geo`. Tệp thuộc cùng mô-đun không cần nhập. Tên của chính tệp này, các lệnh nhập tĩnh và các tệp được biên dịch cùng nhau được ưu tiên hơn tên của thư viện. `internal def` chỉ thấy được trong mô-đun của nó.

<!-- en: afb7f8ab93 -->
### Ủy quyền

```onion
class MyClass conforms Interface {
  forward val member: Interface
  ...
}
```

`forward` tự động ủy quyền các phương thức của giao diện cho thành viên đó.

<!-- en: 8e2e58b817 -->
## Câu lệnh và biểu thức

Các dạng điều khiển luồng là biểu thức: khối có giá trị là biểu thức cuối cùng của nó, `if`/`match`/`try` cho ra giá trị, vòng lặp có giá trị `void`, còn `return`/`throw`/`break`/`continue` có kiểu đáy (bottom).

<!-- en: c2177e8939 -->
### Điều kiện

```onion
if cond { ... } else if cond2 { ... } else { ... }
val label = if ok { "yes" } else { "no" }
```

Được phép gán bên trong điều kiện có ngoặc: `while (line = reader.readLine()) != null { ... }`.

<!-- en: 7dd6f0297f -->
### Vòng lặp

```onion
while cond { ... }
do { ... } while cond                  // body-first
for var i = 0; i < n; i += 1 { ... }
foreach x in collection { ... }        // type inferred from the collection
foreach x: Type in collection { ... }
foreach i: Int in 0..<n { ... }
foreach (k, v) in map { ... }
break / continue
```

<!-- en: cad1b9dcf4 -->
### Match (so khớp mẫu)

```onion
expr match {
case 1 | 2 => ...                    // value cases (any expressions)
case Color::RED => ...               // enum constants (exhaustiveness-checked)
case s: String => ...                // type pattern, binds s narrowed
case Circle(r) if r > 9 => ...       // record destructuring + guard
case Rect(w, _) => ...               // _ ignores a component
case re"(\w+)@(\w+)" (u, h) => ...   // regex pattern: binds capture groups
case other => ...                    // a small-letter name binds the value
case _ => ...                        // anything else
}
```

- `match` đứng sau giá trị: `value match { ... }`. Nó liên kết lỏng hơn mọi toán tử, nên `a + b match { ... }` so khớp `a + b`.
- `|` phân cách các phương án. Một phương án không thể gắn tên (E0100). Một điều kiện canh áp dụng cho tất cả. Hãy đặt trong ngoặc giá trị tự nó dùng `|`: `case (A | B) =>`.
- Tên bắt đầu bằng chữ thường sẽ gắn với giá trị. Tên viết hoa chữ đầu, hoặc đặt trong dấu backtick (`` case `limit` => ``), được so sánh với giá trị. Trong match trên enum, tên của một hằng luôn là hằng đó.
- Thân của một trường hợp kéo dài đến `case` kế tiếp; không có chuyện chạy tiếp sang trường hợp sau.
- `match` chỉ là từ khóa ở vị trí này, nên phương thức hoặc biến vẫn có thể tên là `match`.

Match trên giao diện `sealed` và enum được kiểm tra tính đầy đủ (E0042) khi không có `case _`; match đầy đủ dùng được làm biểu thức.

Mẫu biểu thức chính quy so khớp một giá trị `String` với một literal biểu thức chính quy **có neo** (toàn bộ giá trị phải khớp) và gắn các nhóm bắt được thành biến cục bộ `String`; điều kiện canh có thể dùng các nhóm đã gắn. Vì mẫu là literal, nó được kiểm tra lúc biên dịch: biểu thức chính quy sai dạng là E0059, còn số nhóm không khớp với số tên gắn là E0060.

<!-- en: f67298ebfe -->
### Ngoại lệ

```onion
try { ... }
catch e: IllegalArgumentException | IllegalStateException { ... }  // multi-catch
catch e: Exception { ... }
finally { ... }

try (val r = open(); val w = openOther()) { ... }   // try-with-resources
throw new IllegalStateException("message")
```

Tài nguyên tự động đóng theo thứ tự ngược với thứ tự khai báo.

<!-- en: 0296fc406f -->
### Lambda và giá trị hàm

```onion
val f: Int -> Int = x -> x * 2          // bare param, expression body
val g = (a: Int, b: Int) -> a + b
list.map { x -> x * 2 }                 // trailing lambda
Future::async { compute() }             // no parameters: no arrow needed
val r: Runnable = () -> println("hi")   // SAM conversion
```

<!-- en: 283770eb67 -->
### Ký pháp do

```onion
do[Option] { a <- getA(); b <- getB(); yield a + b }
do[Future] { x <- fetch(); yield x.size() }
do[List]   { x <- [1, 2]; y <- ["a", "b"]; yield x + y }   // comprehension
```

`x <- e; rest` được khai triển thành `e.bind((x) -> rest)`; phép gắn mà ngay sau là `yield e2` cuối cùng trở thành `e.map((x) -> e2)`. Nó dùng được với mọi kiểu có `bind`/`map` (phương thức thực thể hoặc mở rộng): `Option`, `Result`, `Future`, `List` (list comprehension) và kiểu của người dùng. Nó cũng dùng được ở cấp cao nhất của script.

<!-- en: 6ba7d2ba8f -->
### Literal có tiền tố

```onion
val p    = re"\d+-\d+"                        // compiled Pattern (RAW: no \\ escaping)
val text = file"notes.txt".text()             // FileResource: text/lines/csv/csvRows/json/yaml/toml/xml/write/append
val rows = file"data.csv".csvRows()           // List of Map (header -> value), RFC 4180
val body = http"https://api.example.com".get() // HttpResource: get/getJson/post/postJson/put/delete
```

`prefix"raw"` nghĩa là lời gọi `prefix("raw")`, với **bất kỳ định danh nào**. `re`, `file`, `http` và `duration` là các hàm của `onion.Resources`, được nhập mặc định. Hãy định nghĩa một hàm để tạo tiền tố của riêng bạn: `sql"SELECT ..."` gọi `sql("SELECT ...")`. Với giá trị không phải literal, hãy gọi hàm: `file(path)`.

- Phần thân là chuỗi thô: dấu gạch chéo ngược chỉ là chính nó. `\"` là dấu nháy, và vẫn giữ dấu gạch chéo ngược.
- Không được có khoảng trắng giữa tiền tố và dấu nháy.
- Từ khóa không bao giờ là tiền tố: `return"x"` nghĩa là `return "x"`.
- Tiền tố chưa định nghĩa là lỗi thông thường: không tìm thấy phương thức.

<!-- en: 398cc22331 -->
#### Đọc tài nguyên qua shape

`file"…"` có các phương thức đọc cố định: `text`, `lines`, `json`, `yaml`, `toml`, `xml`, `csv` và `csvRows`. `http"…"` có `get`, `getJson`, `post`, `postJson`, `put` và `delete`. Để đọc một tài nguyên thành kiểu của riêng bạn, hãy truyền một shape cho `read`:

```onion
record Pt(x: Int, y: Int) {
  shape doc = json
  shape line = re"(-?\d+),(-?\d+)"
}

val one  = file"point.json".read(Pt::doc())        // Outcome[Pt]
val many = file"points.txt".eachLine(Pt::line())   // List[Outcome[Pt]]
val api  = http"https://example.com/p".read(Pt::doc())
```

Mỗi khiếm khuyết nêu tên tệp hoặc URL. Tệp không đọc được, hoặc yêu cầu thất bại, cũng là khiếm khuyết chứ không phải ngoại lệ.

<!-- en: 7887b6d6d7 -->
### Toán tử đường ống

```onion
5 |> double               // double(5)
5 |> add(3)               // add(5, 3) — first-argument injection
xs.map { x -> x * 2 }
  |> println              // a newline before |> continues the pipeline
```

`e |> f(args...)` đưa `e` vào làm đối số đầu tiên; vế phải có thể là một tên hàm đơn thuần, một lời gọi không có tiền tố hoặc một lời gọi phương thức/tĩnh. Độ ưu tiên của nó nằm giữa phép gán và `||`.

<!-- en: 7854909652 -->
### Toán tử

Độ ưu tiên (từ cao nhất):

1. Truy cập thành viên / truy cập tĩnh / chỉ mục: `.` `?.` `::` `[]` `?[]`
2. Hậu tố: `++` `--` `!!` / ép kiểu `as`
3. Một ngôi: `!` `-` `+` `~`
4. Nhân chia: `*` `/` `%`
5. Cộng trừ: `+` `-`
6. Dịch bit: `<<` `>>` `>>>` (`<<` trên tập hợp là thêm vào)
7. Dải: `..` `..<`
8. Quan hệ: `<` `>` `<=` `>=` `is` `in` `!in`
9. Bằng nhau: `==` `!=` (giá trị), `===` `!==` (tham chiếu)
10. AND theo bit: `&`
11. XOR theo bit: `^`
12. OR theo bit: `|`
13. AND logic: `&&`
14. OR logic / Elvis: `||` `?:` (cùng cấp, từ trái sang phải)
15. Gán: `=` và gán kết hợp `+=` `-=` `*=` `/=` `%=` `&=` `|=` `^=` `<<=` `>>=` `>>>=`

Mỗi dòng liên kết chặt hơn dòng bên dưới: `6 | 1 & 2` là `6 | (1 & 2)`, không phải `(6 | 1) & 2`, và `a || b && c` là `a || (b && c)`, không phải `(a || b) && c`.

`==` trên đối tượng là so sánh bằng giá trị (`equals`), và `null` chỉ bằng `null`; `===` so sánh tham chiếu. Hai số được so sánh theo giá trị bất kể kiểu của chúng, cả khi một số có thể null: một `Long?` chứa `1L` bằng `1`. `<` `<=` `>` `>=` trên một `Comparable` không thể null (String, BigDecimal, LocalDate, một lớp tuân theo `Comparable`) nghĩa là `a.compareTo(b) < 0`, v.v. `x in xs` nghĩa là `xs.contains(x)`, và `x !in xs` nghĩa là `!xs.contains(x)`; với map, `contains` tìm một khóa. `+` nối chuỗi khi một trong hai toán hạng là `String`.

<!-- en: 1fd3a8c68a -->
## Nhập và mô-đun

```onion
module my.pkg

import {
  java.util.*
  java.lang.Long as JLong;
}
```

`onion.*`, `java.lang.*`, `java.io.*`, `java.util.*` được nhập mặc định. Nhập riêng một lớp không tồn tại là lỗi biên dịch.

Khi nhiều lệnh nhập cùng đưa ra một tên đơn giản, tên đó chỉ mục đầu tiên trong số sau:

1. lớp của lệnh nhập một lớp (`import { geo.Server }`)
2. lớp Onion thuộc mô-đun của chính tệp, hoặc thuộc mô-đun được nhập bằng ký tự đại diện (`import { geo.* }`)
3. một lệnh nhập mặc định, `onion.*` trước tiên
4. mọi lệnh nhập khác bằng ký tự đại diện

Vì vậy `Server` là `geo.Server` sau `import { geo.* }`. Một gói Java không che khuất lệnh nhập mặc định: sau `import { java.nio.file.* }`, `Files` vẫn là `onion.Files`. Hãy nhập `java.nio.file.Files as JFiles` để dùng lớp kia.

<!-- en: 28b757ac7b -->
## Điểm vào

Với `onion`/`runScript`, điểm vào lần lượt là: một lớp tường minh có phương thức `main`; phương thức `main` của lớp đứng đầu; nếu không thì là câu lệnh cấp cao nhất đầu tiên. Các câu lệnh cấp cao nhất, hàm `def` và khai báo `val`/ `var` tạo thành script ngầm định; có sẵn `args: String[]`.

<!-- en: 884d62f8fd -->
### CLI tự động

Một `main` cấp cao nhất có các tham số đều thuộc kiểu chuyển đổi được từ CLI (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, hoặc một enum của cùng mô-đun, đọc theo tên hằng) sẽ được gọi tự động với các đối số phân tích từ dòng lệnh:

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void { ... }
// $ onion greet.on world --count 5 --loud
```

- Tham số không có giá trị mặc định là đối số theo vị trí. Tham số có giá trị mặc định trở thành cờ `--name`, và tham số `Boolean` trở thành công tắc.
- Tên camelCase cũng dùng được ở dạng kebab-case: `makeSample` nhận cả `--make-sample` lẫn `--makeSample`. Hai tham số có cùng cờ, như `parseURL` và `parseUrl`, là **E0093**.
- Giá trị được chuyển sang kiểu đã khai báo. Giá trị mặc định được tính khi thiếu cờ. Khi có lỗi, một dòng cách dùng được in ra.
- Khi `main` trả về một `Int`, đó là mã thoát. `onion run` và tệp jar đã đóng gói thoát với `1` cho mọi giá trị khác không.
- Mọi thứ sau tệp script trên dòng lệnh `onion` đều thuộc về script.

Có thêm hai dạng nhận mảng:

```onion
def main(args: String[]): void { ... }              // raw argv, unparsed
def main(cmd: String, files: String[]): void { ... } // scalar prefix + rest collector
```

- Một `String[]` duy nhất nhận nguyên dòng lệnh.
- Một `String[]` ở cuối gom mọi đối số sau các đối số bắt buộc.
- Cả hai đều có thể viết là `List[String]`, khi đó nhận được một danh sách.
- `String[]` như vậy ở bất kỳ chỗ nào khác, hoặc có giá trị mặc định, là **E0095**.

`List[T]` của bất kỳ kiểu nào chuyển đổi được cũng có thể đứng cạnh các cờ, trong `main` và trong `tool`:

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void { ... }
// $ onion index.on a.md b.md --tags x --tags y
```

- Không có giá trị mặc định, nó lấy mọi đối số vị trí còn lại, có thể là không có đối số nào. Nó phải là tham số cuối cùng không có giá trị mặc định: nếu không là **E0095** (`main`) hoặc **E0081** (`tool`).
- Có giá trị mặc định, nó là một cờ có thể lặp lại. Các giá trị được đưa vào thay cho giá trị mặc định.

<!-- en: 5a3be1b8df -->
## Tệp class

<!-- en: b146e05378 -->
### Tên tham số và giá trị mặc định

Một lớp đã biên dịch giữ tên các tham số và giá trị mặc định của chúng. Lời gọi đến nó có thể ghi tên đối số và bỏ qua những đối số có giá trị mặc định:

```onion
// geo.on, compiled first
record Endpoint(host: String, port: Int = 8080)
```

```onion
// use.on, run with the class files of geo.on
println(new Endpoint("a"))                  // Endpoint(host=a, port=8080)
println(new Endpoint("a").copy(port = 9))   // Endpoint(host=a, port=9)
```

Chính thư viện tính giá trị mặc định. Giá trị mặc định đã đổi có hiệu lực mà không cần biên dịch lại chương trình dùng nó.

<!-- en: 16d3742361 -->
### Thuộc tính OnionSignature

Một lớp đã biên dịch giữ các kiểu có thể null của nó. `T?` trong kiểu trả về, tham số, trường hoặc đối số kiểu vẫn là `T?` khi một lần biên dịch khác đọc tệp class.

```onion
// Lib.on, compiled first with `onionc -d out Lib.on`
class Lib {
public:
  static def maybe(s: String): String? = if s == "" { null } else { s }
}
```

```onion
// use.on, run with `-classpath out`
println(Lib::maybe("a").length())   // E0070, as in one compilation
```

Descriptor của JVM và thuộc tính `Signature` của JVM không diễn đạt được `T?`. Vì vậy trình biên dịch ghi một thuộc tính của tệp class tên là `OnionSignature`:

- **Ở đâu:** trên phương thức, hàm khởi tạo hoặc trường.
- **Khi nào:** chỉ khi kiểu của thành viên có chứa `?`. Các thành viên khác không có thuộc tính này.
- **Nội dung:** văn bản chữ ký dạng UTF-8, chiếm toàn bộ thuộc tính. Nó không chứa chỉ mục nào của constant pool.

Văn bản gồm phiên bản, dấu hai chấm, rồi kiểu của thành viên:

```
OnionSignature ::= Version ':' ( MethodType | Type )
Version        ::= digit+
MethodType     ::= '(' Type* ')' Type
Type           ::= '?' NonNull | NonNull
NonNull        ::= Primitive | 'V' | 'N' | ClassType | TypeVariable | ArrayType
Primitive      ::= 'Z' | 'B' | 'S' | 'C' | 'I' | 'J' | 'F' | 'D'
ClassType      ::= 'L' BinaryName ( '<' TypeArgument+ '>' )? ';'
TypeVariable   ::= '!'? 'T' Name ';'
ArrayType      ::= '[' Type
TypeArgument   ::= '*' | '+' Type | '-' Type | Type
```

| Văn bản | Ý nghĩa |
|------|---------|
| `?` trước một kiểu | có thể null (`T?`) |
| `Z B S C I J F D` | `Boolean Byte Short Char Int Long Float Double` |
| `V`, `N` | `void`, `Nothing` |
| `Lpkg/Outer$Inner;` | một lớp, theo tên nội bộ của JVM |
| `<...>` sau tên lớp | các đối số kiểu của nó |
| `TName;` | một biến kiểu; `!` phía trước nghĩa là đã thu hẹp thành không null |
| `[` | một chiều của mảng |
| `*`, `+T`, `-T` | các ký tự đại diện `?`, `? extends T`, `? super T` |

Ngoài `?`, `!` và `N`, đây là ngữ pháp của chữ ký JVM. `?I` là `Int?`.

| Khai báo | Văn bản của thuộc tính |
|-------------|----------------|
| `def maybe(s: String): String?` | `1:(Ljava/lang/String;)?Ljava/lang/String;` |
| `def f(xs: List[String?], n: Int): Map[String, T?]?` | `1:(Ljava/util/List<?Ljava/lang/String;>;I)?Ljava/util/Map<Ljava/lang/String;?TT;>;` |
| `var note: String?` | `1:?Ljava/lang/String;` |

Phiên bản là `1`. Thay đổi mà bộ đọc cũ không hiểu được sẽ có số mới.

**Quy tắc dự phòng.** Thuộc tính cho biết các kiểu của thành viên chỉ khi thỏa mãn tất cả các điều sau:

1. văn bản phân tích được và phiên bản của nó đã biết;
2. mọi lớp và biến kiểu trong đó đều phân giải được;
3. dạng đã xóa kiểu của nó bằng descriptor của thành viên.

Nếu không, thành viên được đọc từ descriptor và `Signature` của nó, đúng như với một lớp Java. Thuộc tính hỏng không bao giờ làm việc biên dịch thất bại.

Tệp class từ trình biên dịch Onion cũ không có thuộc tính này. Các tham số có thể null của nó vẫn được đọc từ annotation tham số `onion.internal.Nullable` mà trình biên dịch đó đã ghi.

<!-- en: 7713322f88 -->
## Cảnh báo

`--warn off|on|error` đặt mức cảnh báo; `--Wno codes` tắt các cảnh báo cụ thể. Đáng chú ý: W0006 tham số không dùng, W0012 literal null đi vào kiểu không thể null.

<!-- en: 38ff31d105 -->
## Các giới hạn hiện tại

1. Generic bị xóa kiểu: không có thông tin kiểu lúc chạy. Đối số kiểu là bất biến (invariant), và ký tự đại diện đảm nhận vai trò của biến thiên
2. Tối ưu lời gọi đuôi bao gồm tự đệ quy trực tiếp và đệ quy tương hỗ; không gồm CPS tổng quát
3. Một số chẩn đoán vẫn được báo muộn hơn mức lý tưởng trong đường ống

Trình biên dịch giữ tiêu chuẩn "không sập, không biên dịch sai" bằng một fuzzer đột biến, một kho ví dụ tái hiện lỗi sập và các test về tính đúng đắn của sinh mã. Nếu bạn vẫn gặp trường hợp sập hoặc biên dịch sai, hãy gửi một ví dụ tối thiểu tái hiện được nó.

<!-- en: d521277095 -->
## Tham khảo ngữ pháp

`docs/grammar.txt` phác thảo ngữ pháp. Bộ phân tích cú pháp là `src/main/onion-late/onion/compiler/parser/OnionFastParser.on`.

<!-- en: 56746b62df -->
## Bước tiếp theo

- [Thư viện chuẩn](stdlib.md) - Hàm và lớp có sẵn
- [Kiến trúc trình biên dịch](compiler-architecture.md) - Trình biên dịch hoạt động ra sao
- [Ví dụ](../examples/overview.md) - Mã ví dụ
