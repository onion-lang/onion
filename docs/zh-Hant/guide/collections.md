<!-- en: 1a8b405e5b -->
# 集合

Onion 直接使用 Java 的集合類別，並在其上加入字面值、管線與範圍走訪。

<!-- en: f7a0dbce65 -->
## List 字面值

```onion
val xs = [1, 2, 3]          // java.util.List (mutable ArrayList)
val empty = []
xs[0]                        // indexed read
xs[1] = 42                   // indexed write
xs[2] += 1                   // compound assignment
xs + [4, 5]                  // a new list; xs itself stays as it is
```

`+` 也接受子型別的 list：`List[Shape]` 加上 `List[Circle]` 得到 `List[Shape]`。`List[Circle]` 加上 `List[Square]` 則得到兩者共同型別的 list，同樣是 `List[Shape]`。

混合了您所宣告型別的字面值，元素取共有的型別：`[new Circle(1), new Square(2)]` 是 `List[Shape]`。若共有的只有 `Object` 或某個 Java 型別，如 `["a", 1]`，則是 `List[Object]`。

並列的字面值共用一個元素型別：`[["a", 1], ["b", null]]` 是 `List[List[Object?]]`，因此 `xs[1].size` 可以使用。變數中的 list 保留自己的型別。

宣告的型別也會擴大其中的數字：`val xs: List[Double] = [1, 2.5]` 存放 `1.0` 和 `2.5`，而 `xs.add(3)` 會加入 `3.0`。沒有宣告時，`[1, 2.5]` 是 `List[Object]`。

最後一個元素後面可以有逗號。分成多行時，每一行的形式就都一樣，新增一行也只會改動一行。引數、參數、記錄元件、map 項目和型別引數也都可以：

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
## Map 字面值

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
## 空的字面值

`[]` 和 `[:]` 本身沒有元素型別，因此編譯器從周圍取得型別：`val` 宣告、傳回值、欄位初始值，以及由預期參數型別提供元素型別的**引數位置**：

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

預期型別也會傳到**分支與運算元的位置**，因此 `if`/`else` 或 `match` 的分支、`try`/`catch` 的分支、`?:` 的右運算元，或 `do` 區塊的 `yield` 中的空字面值，都能推論出元素型別，而不會失敗：

```onion
def pick(b: Boolean): List[Int] = if b { [] } else { [1] }   // [] is List[Int]
def orEmpty(o: List[Int]?): List[Int] = o ?: []              // [] is List[Int]
```

`fold` 也可以從空的字面值開始。由 lambda 表明它存放什麼：

```onion
val doubled = [1, 2].fold([]) { acc, x -> acc + [x * 2] }                 // List[Int]
val sizes = ["a", "bc"].fold([:]) { acc, w -> acc + [w: w.length()] }    // Map[String, Int]
```

只呼叫 `acc` 的方法的 lambda，例如 `acc.add(x)`，並沒有表明：這時請宣告型別。

<!-- en: 42714ca89b -->
## 管線

`java.util.List` 和 `java.lang.Iterable` 內建了輔助方法（不需匯入），因此可以用尾隨 lambda 串接各種轉換：

```onion
val lines = ["alpha beta", "gamma", "alpha delta"]

val lengths = lines
  .filter { s -> s.contains("alpha") }
  .map { s -> s.length() }       // [10, 11]
```

分批與滑動視窗的輔助方法也以同樣方式串接：

```onion
val nums = [1, 2, 3, 4, 5, 6, 7]
nums.chunked(3)      // [[1,2,3], [4,5,6], [7]]  — fixed-size batches
nums.windowed(3)     // [[1,2,3], [2,3,4], ...]  — sliding windows
nums.slice(1, 4)     // [2, 3, 4]                — bounds-clamping sublist
```

<!-- en: 966d928610 -->
## 在裡面嗎？

`xs` 包含 `x` 時，`x in xs` 為 true；不包含時，`x !in xs` 為 true：

```onion
val fruits = ["apple", "fig"]
val prices = ["apple": 120]

println("fig" in fruits)       // true
println("pear" !in fruits)     // true
println("apple" in prices)     // true: a map is asked for its keys
println(5 in 1..10)            // true
println('e' in "hello")        // true
```

它的意思就是 `xs.contains(x)`，所以只要你自己的類別有 `contains` 方法，也可以這樣用。

<!-- en: f87f2d7117 -->
## 範圍

`a..b`（包含結尾）和 `a..<b`（不含結尾）會建立可走訪的整數範圍：

```onion
foreach i: Int in 1..5 { println(i) }          // 1 2 3 4 5
foreach i: Int in 0..<xs.size() { use(xs[i]) }     // index iteration

val r = 2..4
r.size()        // 3
r.contains(3)   // true
```

以範圍作為索引可取得 `String`、`List` 或陣列的一部分：

```onion
val s = "hello"
s[1..3]              // "ell"
s[0..<2]             // "he"
s[2..]               // "llo": to the end
s[..1]               // "he": from the start
[10, 20, 30][1..2]   // [20, 30], a new List
s.getBytes()[0..3]   // a new Byte[] of four
```

超出範圍的位置會擲出 `IndexOutOfBoundsException`，和 `s[9]` 一樣。若要改為截到邊界，請用 `xs.slice(from, to)` 或 `Strings::substring(s, from, to)`。

<!-- en: 101ae5e1c7 -->
## 排序

在需要 `Comparator` 的地方傳入 lambda：

```onion
val xs = [3, 1, 2]
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 62785f6284 -->
## 走訪 Map

巢狀類別的名稱可用於型別的位置：

```onion
foreach (name, age) in ages {            // entry destructuring
  println(name + " is " + age)
}

foreach e: Map.Entry[String, Integer] in ages.entrySet() { // explicit entry form
  println(e.getKey() + " is " + e.getValue())
}
```
