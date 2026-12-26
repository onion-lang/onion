<!-- en: 1f23c807b4 -->
# Chuyển sang 1.0

Onion dọn dẹp cú pháp và thư viện trước 1.0, khi việc làm hỏng một vài chương trình vẫn còn ít tốn kém. Trang này liệt kê mọi thay đổi như vậy và cách viết thay thế.

Sau 1.0, Onion giữ một lời hứa: chương trình biên dịch được trên 1.x sẽ tiếp tục biên dịch được, và giữ nguyên ý nghĩa, trên các bản 1.x về sau.

<!-- en: bb325f2331 -->
## Cách cập nhật

1. Chạy `onion migrate src/ tests/`. Lệnh này thực hiện các chỉnh sửa trong [bảng đầu tiên](#what-onion-migrate-rewrites).
2. Biên dịch. Phần lớn các thay đổi khác là lỗi có nói rõ phải viết gì. Các bảng bên dưới liệt kê chúng theo chủ đề.
3. Đọc [Thay đổi không báo lỗi](#changes-without-an-error). Trình biên dịch không chỉ ra những thay đổi này.
4. Biên dịch lại các tệp lớp cũ. Tệp nào gọi một phương thức thư viện đã bị xóa hoặc đã đổi sẽ hỏng khi chạy.

<!-- en: d3f715da7d -->
## `onion migrate` viết lại những gì

| Trước đây | Bây giờ |
|---|---|
| `select x { case 1, 2: a; else: b }` | `x match { case 1 \| 2 => a; case _ => b }` |
| `case s is String:` | `case s: String =>` |
| `case n when n > 0:` | `case n if n > 0 =>` |
| `case limit:`, khi so sánh với một biến | `` case `limit` => `` |
| `do[Option] { a <- f(); ret a }` | `do[Option] { a <- f(); yield a }` |
| `self.name` | `this.name` |
| `law same(p: Pt) { e }` | `static def same(p: Pt): Boolean ensures result = e` |
| `example { e }` | `static def example1(): Boolean ensures result = e` |
| `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)`, không tính điểm cuối |

- Lệnh cũng viết lại mã bên trong `#{...}`, và không động đến chú thích hay văn bản thường.
- Chỗ nào không quyết định được thì giữ nguyên, và lệnh cho biết số dòng.
- `yield` giờ là từ dành riêng. Hãy gọi phương thức của Java bằng ``Thread::`yield`()``.
- Sửa bằng tay: `--law-seed` và `--law-samples` giờ là `--contract-seed` và `--contract-samples`, còn `--no-check-laws` là `--contracts off`.

<!-- en: ab70ec31e2 -->
## Số

| Trước đây | Bây giờ | Hãy viết |
|---|---|---|
| `1 - 2147483648` | ngoài phạm vi; trước đây giá trị bị quay vòng | `1 - 2147483648L` |
| `-2147483648 as Long` | ngoài phạm vi, vì `as` được ưu tiên hơn `-` | `-2147483648L` |
| `val m: Byte = 255B` | ngoài phạm vi | `0b11111111B` |
| `val p: Short = 40000S` | ngoài phạm vi | `val p: Int = 40000` |
| `val n: Byte = -b`, với `b` là `Byte` | E0000: `-b` là một `Int` | `(-b) as Byte` |

<!-- en: 227b1d3810 -->
## Null

| Trước đây | Bây giờ | Hãy viết |
|---|---|---|
| `xs.add(null)`, với `xs: List[Int]` | E0000 | kiểu `List[Int?]` |
| `["a", null][0].length()` | E0070: danh sách là `List[String?]` | `?.length()` |
| `total([1, null])`, với `total(xs: List[Int])` | E0005 | `total(xs: List[Int?])` |
| `val n: String = names.find { ... }` | E0070 | `names.find { ... } ?: "nobody"` |
| `val n: Int = xs.reduce { a, b -> a + b }` | E0070 | `xs.reduce(0) { a, b -> a + b }` |
| `val n: Int = Json::getInt(obj, "n")` | E0070 | `Json::getIntOr(obj, "n", 0)` |
| `req.header("X").trim()` | E0070 | `req.header("X")?.trim()` |
| `db.queryOne(sql).size()` | E0070 | `db.queryOne(sql)?.size() ?: 0` |
| `var name: String` mà không hàm khởi tạo nào gán | E0130 | `var name: String = ""`, hoặc `String?` |

- `first`, `last`, `head`, `maxBy` và `minBy` của danh sách cũng có thể cho null. Khi giá trị chắc chắn có, hãy viết `xs[0]` hoặc thêm `!!`.
- `db.queryValue` là `Object?`. Các lời gọi khác như vậy có trong [hướng dẫn về an toàn null](../guide/null-safety.md#library-calls-that-can-return-null).

<!-- en: 3ffd2a33cc -->
## Các kiểu được xác định chính xác hơn

| Trước đây | Bây giờ | Hãy viết |
|---|---|---|
| `val adj = [[1, 2], []]`, rồi `adj.add("x")` | E0005: a `List[List[Int]]` | `val adj: List[Object] = ...` |
| `val xs = [new Circle(1), new Square(2)]`, dùng như `List[Object]` | E0000: a `List[Shape]` | `val xs: List[Object] = ...` |
| `val xs = [[1], ["a"]]`, dùng như `List[Object]` | E0000: a `List[List[Object]]` | `val xs: List[Object] = ...` |
| `var xs = (1..3).map { ... }`, rồi đặt một `TreeSet` vào `xs` | E0000: a `List[Int]` | `var xs: Iterable[Int] = ...` |
| `val c: Option[Int] = if b { some } else { other }`, trong đó `other` là `Option[String]` | E0000 tại nhánh đó | cùng một kiểu ở cả hai nhánh |
| `val r: P[Object, Int] = p.copy(y = 3)`, với `p: P[String, Int]` | E0000 | `new P[Object, Int](p.x(), 3)` |
| `t = u` trong một lớp generic, với `t: T` và `u: U` | E0000 | `t = (u as T)`, nếu nó thật sự là `T` |
| `get().toString()` trong `class Mid[U] extends Box[U]` | E0057: `U` có thể null | `get()?.toString()` |
| `val l = [t.due()]` sau `if t.due() != null`, dùng như `List[String?]` | E0000: a `List[String]` | `val l: List[String?] = ...` |
| `val l = [k]` trong `case k =>` sau `case null =>`, dùng như `List[Int?]` | E0000: a `List[Int]` | `val l: List[Int?] = ...` |
| `w match { case W(s: String) => 5 }`, khi `W` còn chứa giá trị khác | E0129, hoặc E0042 với kiểu sealed | một trường hợp cho phần còn lại, hoặc `case _ =>` |

<!-- en: e365a04b9a -->
## Lớp, record và enum

| Trước đây | Bây giờ | Hãy viết |
|---|---|---|
| `override def dec(k: Int?)` đè lên `dec(k: Int)` | E0068 | cùng kiểu tham số với lớp cơ sở |
| `def n(x: Int)` cho một `n(x: JInteger)` trừu tượng | E0037 | `def n(x: JInteger)` |
| `abstract def f(n: Int = "x")` | E0000: giá trị mặc định được kiểm tra | giá trị mặc định đúng kiểu |
| `new A(9)` hoặc `a.f(b = 3, a = 7)` trên một thành viên `protected` | E0013, như khi đưa đủ mọi đối số | thành viên nằm dưới `public:` |
| `record R(hashCode: Long)`, và cả `toString` lẫn `getClass` | E0010 | một tên khác |
| `def toString(): String?` trong một record | E0000, hoặc E0104 với `Int` | `def toString(): String` |
| `val unit: Int = 1` trong enum có các trường hợp `case` | E0121; trước đây bị bỏ qua | `static def unit(): Int = 1` |
| hai `instance Show[Int]` trong một chương trình, ở bất kỳ mô-đun nào | E0097 | chỉ một trong hai |
| `internal def helper()` ở cấp cao nhất, được gọi từ mô-đun khác | E0005 hoặc E0013 | bỏ `internal` |

<!-- en: 797ea3ae40 -->
## Lời gọi khớp với nhiều phương thức

Một lời gọi giờ có thể là E0006, vì nhiều bản nạp chồng hơn được xét đến, như trong Java. Hãy nói rõ bạn muốn bản nào.

| Trước đây | Bây giờ | Hãy viết |
|---|---|---|
| `g("a")`, khi có `g(c: CharSequence)` và `g[T](c: Comparable[T])` | E0006 | `g("a" as CharSequence)` |
| `f(1)`, khi có `f(n: Long)` và hai `f(n: Int, ...)` với giá trị mặc định | E0006 | `f(1L)` |
| `f(x = 1)`, khi có `f(x: Int)` và `f(x: Int, y: Int = 2)` | E0006 | `f(x = 1, y = 2)` |
| `"a".k { "v" }`, khi có một bản nạp chồng nhận `Supplier` và một bản nhận `Callable` | E0006 | một giá trị có kiểu: `val s: Supplier[String] = ...` |
| `b(arg0 = 1, arg1 = 2)` | E0043 | tên thật của các tham số |
| `val n: List[String[]] = JList::of(sa)`, với `sa: String[]` | E0000 | `JList::of[String[]](sa)` |

<!-- en: 9d2b5f94a1 -->
## Hợp đồng và tool

| Trước đây | Bây giờ | Hãy viết |
|---|---|---|
| `c.t = 5`, khi một `invariant` hoặc `history` của lớp nhắc đến `t` | E0110 | một phương thức hoặc hàm khởi tạo của lớp đó |
| `old(n)` bên trong lambda của một `ensures` hoặc `history` | E0107 | `((o: Int) -> n >= o).call(old(n))` |
| một `tool` gọi mã có hiệu ứng mà `requires` không liệt kê | E0077 | khả năng mà lỗi nêu tên |
| một `tool` liệt kê khả năng không ai dùng | E0078 | `requires` không có khả năng đó |

Một `tool` giờ còn tính cả các phương thức ghi đè, khởi tạo tĩnh và `close()` của `try (val r = ...)`.

<!-- en: 26d9fd6afe -->
## Thư viện

| Trước đây | Bây giờ |
|---|---|
| `Colls::map(xs, f)`, `Iterables::map(xs, f)` | `xs.map(f)` |
| `Maps::filter(m, f)`, `Sets::union(a, b)` | `m.filter(f)`, `a.union(b)` |
| `Colls::listOf(1, 2)`, `Iterables::listOf(1, 2)` | `[1, 2]` |
| `Colls::mapOf(Colls::entry("a", 1))` | `["a": 1]` |
| `Colls::setOf(1, 2)`, `Sets::of(1, 2)` | `[1, 2].toSet` |
| `Colls::emptyList()`, `Iterables::newList(n)` | `[]` |
| `Colls::emptyMap()`, `Maps::newMap()` | `[:]` |
| `Colls::entry(k, v)` | `Map::entry(k, v)` |
| `Colls::range(0, 5)`, `Colls::rangeWithStep(0, 10, 2)` | `0..<5`, `(0..<10).step(2)` |
| `Iterables::sort(xs, comparator)` | `xs.sortedBy { x -> key }` |
| `foreach p: List[Object] in xs.zip(ys)` | `foreach (x, y) in xs.zip(ys)` |
| `pair[0]`, `pair[1]` của một `zip` | `pair.first()`, `pair.second()` |
| `Stats::sumInt(xs)`, `Stats::sumLong(xs)` | `Stats::sum(xs)` |
| `xs.sum()` dùng như `Double` | `(xs.sum() as Double)` |
| `sum` của một `List[Short]` hoặc `List[Number]` (E0119) | `xs.sumBy { x -> x.doubleValue() }` |
| `val h: Map[String, Object] = req.headers()` | `val h: Map[String, String] = req.headers()` |

- `Colls`, `Iterables`, `Maps` và `Sets` không còn nữa: nhắc đến tên nào cũng là E0003. Gọi phương thức trên `null` sẽ ném ngoại lệ, còn các lớp này từng coi đó là tập hợp rỗng.
- **Từ Java:** đọc `Http.Response` bằng `status()`, `body()` và `headers()`; các trường của nó là private. `Result.Ok` và các record khác của thư viện là lớp thường, nên hãy dùng `value()` thay cho mẫu record.

<!-- en: 85d398deea -->
## Thay đổi không báo lỗi

Các chương trình này vẫn biên dịch được và giờ có thể làm việc khác. Hãy tìm chúng trong mã của bạn.

| Chương trình | Trước đây | Bây giờ | Để có kết quả cũ |
|---|---|---|---|
| `0x1B`: `B` là một chữ số thập lục phân | 1 | 27 | `1B` |
| `[1, 2].sumBy { x -> x } / 2` | 1.5 | 1, vì chia số nguyên | `[1, 2].averageBy { x -> x }` |
| `Strings::split("a,b,", ",").size` | 2 | 3: phần rỗng ở cuối được giữ lại | `Regex::split(s, ",", 0)`, hoặc `Strings::lines(s)` cho các dòng |
| `xs.take(2)`, `xs.map(f)` và tương tự | một số không sửa được, hoặc chính `xs` | luôn là một danh sách mới mà bạn sửa được | `java.util.Collections::unmodifiableList(...)` |
| `foreach p: Object in xs.zip(ys)`, rồi `p as List` | một danh sách | `ClassCastException` | `p as Pair` |
| `f("a")`, khi có `f(o: Object)` và `f[T](c: Comparable[T])` | bản thứ nhất | bản thứ hai | `f("a" as Object)` |
| `pick()` nằm trên `pick()` và `pick(n: Int = 1)` | bản thứ nhất | bản thứ hai, như khi nằm dưới chúng | đổi tên một trong hai |
| `JList::of(sa).size()`, khi có ba chuỗi trong `sa: String[]` | 1 | 3 | `JList::of[String[]](sa)` |
| `def dec(k: Int?)` bên cạnh `dec(k: Int)` được kế thừa | ghi đè | nạp chồng (W0030) | `override def dec(k: Int)` |
| `val m: Int = n` trong `class C(n: Int) extends P(n + 1)`, khi `P` có trường `n` | trường | tham số | `this.n` |
| một hàm cục bộ gọi hàm cục bộ phía sau trùng tên với hàm bên ngoài | hàm bên ngoài | hàm cục bộ | đổi tên hàm cục bộ |
| `Server` sau `import { geo.* }`, khi mô-đun `geo` có một `Server` | `onion.Server` | `geo.Server` | `import { onion.Server }` |
| `def main(path: String): Int { return 1 }` | mã thoát 0 | mã thoát 1 | kiểu trả về `void` |
| `name = "Alice"` trong một tệp `config` | dấu ngoặc kép được giữ lại | `Alice` | `name = "\"Alice\""` |
| một tài liệu `json`, `yaml` hoặc `config` thiếu khóa mà thành phần của nó có giá trị mặc định | một lỗi dữ liệu, hoặc `null` | giá trị mặc định | một thành phần không có giá trị mặc định |
| `opts.intOption("count", 3)` với `--count abc` | 3 | `IllegalArgumentException` | một `catch` cho ra 3 |
| một khối `db.transaction` trả về `Result.Err` | các cập nhật được giữ lại | chúng bị hoàn tác | cập nhật bên ngoài giao dịch |
| một thân yêu cầu trên 10 MiB gửi đến `Server` | được đọc | bị từ chối với 413 | `server.maxBodySize(...)` |
| `:id` trong một đường dẫn đưa cho `server.handle` | chỉ khớp chính nó | khớp bất kỳ đoạn nào | một đường dẫn không có `:` |
