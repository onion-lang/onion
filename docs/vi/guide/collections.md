<!-- en: 1a8b405e5b -->
# Collection

Onion dùng trực tiếp các lớp collection của Java và bổ sung literal, pipeline cùng việc duyệt theo dải.

<!-- en: f7a0dbce65 -->
## Literal list

```onion
val xs = [1, 2, 3]          // java.util.List (mutable ArrayList)
val empty = []
xs[0]                        // indexed read
xs[1] = 42                   // indexed write
xs[2] += 1                   // compound assignment
xs + [4, 5]                  // a new list; xs itself stays as it is
```

`+` cũng nhận list của kiểu con: `List[Shape]` và `List[Circle]` tạo thành `List[Shape]`. `List[Circle]` và `List[Square]` tạo thành list của kiểu chung của cả hai, cũng là `List[Shape]`.

Literal trộn các kiểu do bạn khai báo sẽ chứa kiểu chung của chúng: `[new Circle(1), new Square(2)]` là `List[Shape]`. Khi chúng chỉ có chung `Object` hoặc một kiểu Java, như trong `["a", 1]`, đó là `List[Object]`.

Các literal đứng cạnh nhau dùng chung một kiểu phần tử: `[["a", 1], ["b", null]]` là `List[List[Object?]]`, nên `xs[1].size` dùng được. List trong một biến giữ nguyên kiểu của nó.

Kiểu được khai báo cũng mở rộng các số bên trong: `val xs: List[Double] = [1, 2.5]` chứa `1.0` và `2.5`, còn `xs.add(3)` thêm `3.0`. Không khai báo thì `[1, 2.5]` là `List[Object]`.

Có thể có dấu phẩy sau phần tử cuối. Khi viết trên nhiều dòng, mọi dòng nhờ vậy có cùng dạng, và thêm một phần tử chỉ thay đổi một dòng. Đối số, tham số, thành phần record, mục của map và đối số kiểu cũng vậy:

```onion
record Server(
  host: String,
  port: Int = 80,
)

val servers = [
  new Server("a"),
  new Server("b", port = 8080),
]
println(servers.size)   // 2
```

<!-- en: 757361882a -->
## Literal map

```onion
val ages = ["alice": 12, "bob": 34]   // insertion-ordered LinkedHashMap
val none = [:]                        // empty map
ages.get("alice")                     // 12
ages["alice"]                         // 12  — index read (same as get)
ages["carol"] = 9                     // index assignment (compiles to put)
ages["alice"] += 1                    // compound assignment through the index
foreach k: String in ages.keySet() { println(k) }
```

<!-- en: 6749903d0c -->
## Literal rỗng

`[]` và `[:]` không có kiểu phần tử riêng, nên trình biên dịch lấy kiểu từ ngữ cảnh xung quanh: khai báo `val`, giá trị trả về, giá trị khởi tạo của trường, và **vị trí đối số**, nơi kiểu tham số mong đợi cung cấp kiểu phần tử:

```onion
import {
  java.util.List
  java.util.Map
}

def size(xs: List[String]): Int = xs.size()
def count(m: Map[String, Integer]): Int = m.size()

size([])      // 0  - [] takes the List[String] parameter type
count([:])    // 0  - [:] takes the Map[String, Integer] parameter type
```

Kiểu mong đợi cũng đi tới **vị trí nhánh và toán hạng**, nên literal rỗng trong nhánh `if`/`else` hoặc `match`, nhánh `try`/`catch`, toán hạng phải của `?:`, hoặc `yield` của khối `do` sẽ suy ra được kiểu phần tử thay vì báo lỗi:

```onion
def pick(b: Boolean): List[Int] = if b { [] } else { [1] }   // [] is List[Int]
def orEmpty(o: List[Int]?): List[Int] = o ?: []              // [] is List[Int]
```

`fold` cũng có thể bắt đầu từ literal rỗng. Lambda cho biết nó chứa gì:

```onion
val doubled = [1, 2].fold([]) { acc, x -> acc + [x * 2] }                 // List[Int]
val sizes = ["a", "bc"].fold([:]) { acc, w -> acc + [w: w.length()] }    // Map[String, Int]
```

Lambda chỉ gọi phương thức trên `acc`, như `acc.add(x)`, thì không cho biết điều đó: khi ấy hãy khai báo kiểu.

<!-- en: 42714ca89b -->
## Pipeline

`java.util.List` và `java.lang.Iterable` được mở rộng bằng các phương thức trợ giúp (có sẵn, không cần import), nên các phép biến đổi nối với nhau bằng lambda đặt cuối:

```onion
val lines = ["alpha beta", "gamma", "alpha delta"]

val lengths = lines
  .filter { s -> s.contains("alpha") }
  .map { s -> s.length() }       // [10, 11]
```

Các hàm chia nhóm và cửa sổ trượt cũng nối theo cách đó:

```onion
val nums = [1, 2, 3, 4, 5, 6, 7]
nums.chunked(3)      // [[1,2,3], [4,5,6], [7]]  — fixed-size batches
nums.windowed(3)     // [[1,2,3], [2,3,4], ...]  — sliding windows
nums.slice(1, 4)     // [2, 3, 4]                — bounds-clamping sublist
```

<!-- en: 966d928610 -->
## Có trong đó không?

`x in xs` là đúng khi `xs` chứa `x`, và `x !in xs` là đúng khi không chứa:

```onion
val fruits = ["apple", "fig"]
val prices = ["apple": 120]

println("fig" in fruits)       // true
println("pear" !in fruits)     // true
println("apple" in prices)     // true: a map is asked for its keys
println(5 in 1..10)            // true
println('e' in "hello")        // true
```

Nó có nghĩa là `xs.contains(x)`, nên cũng dùng được với lớp của chính bạn nếu lớp đó có phương thức `contains`.

<!-- en: f87f2d7117 -->
## Dải

`a..b` (gồm điểm cuối) và `a..<b` (không gồm điểm cuối) tạo dải số nguyên duyệt được:

```onion
foreach i: Int in 1..5 { println(i) }          // 1 2 3 4 5
foreach i: Int in 0..<xs.size() { use(xs[i]) }     // index iteration

val r = 2..4
r.size()        // 3
r.contains(3)   // true
```

Dải dùng làm chỉ mục sẽ lấy một phần của `String`, `List` hoặc mảng:

```onion
val s = "hello"
s[1..3]              // "ell"
s[0..<2]             // "he"
s[2..]               // "llo": to the end
s[..1]               // "he": from the start
[10, 20, 30][1..2]   // [20, 30], a new List
s.getBytes()[0..3]   // a new Byte[] of four
```

Vị trí nằm ngoài sẽ ném `IndexOutOfBoundsException`, giống `s[9]`. Muốn cắt về biên thay vì báo lỗi, hãy dùng `xs.slice(from, to)` hoặc `Strings::substring(s, from, to)`.

<!-- en: 101ae5e1c7 -->
## Sắp xếp

Truyền lambda vào nơi cần một `Comparator`:

```onion
val xs = [3, 1, 2]
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 62785f6284 -->
## Duyệt map

Tên lớp lồng nhau dùng được ở vị trí kiểu:

```onion
foreach (name, age) in ages {            // entry destructuring
  println(name + " is " + age)
}

foreach e: Map.Entry[String, Integer] in ages.entrySet() { // explicit entry form
  println(e.getKey() + " is " + e.getValue())
}
```
