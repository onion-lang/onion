<!-- en: 1a8b405e5b -->
# 集合

Onion 直接使用 Java 的集合类，并在此之上加入了字面量、流水线操作和区间遍历。

<!-- en: f7a0dbce65 -->
## 列表字面量

```onion
val xs = [1, 2, 3]          // java.util.List (mutable ArrayList)
val empty = []
xs[0]                        // indexed read
xs[1] = 42                   // indexed write
xs[2] += 1                   // compound assignment
xs + [4, 5]                  // a new list; xs itself stays as it is
```

`+` 也接受子类型的列表：`List[Shape]` 加 `List[Circle]` 得到 `List[Shape]`。`List[Circle]` 加 `List[Square]` 得到两者共有类型的列表，同样是 `List[Shape]`。

如果字面量混合了你声明的多种类型，它的元素类型就是它们共有的类型：`[new Circle(1), new Square(2)]` 是 `List[Shape]`。如果只共有 `Object` 或某个 Java 类型，例如 `["a", 1]`，它就是 `List[Object]`。

并排写在一起的字面量共用一个元素类型：`[["a", 1], ["b", null]]` 是 `List[List[Object?]]`，所以可以写 `xs[1].size`。变量中的列表保持自己的类型。

声明的类型还会拓宽其中的数值：`val xs: List[Double] = [1, 2.5]` 包含 `1.0` 和 `2.5`，`xs.add(3)` 添加的是 `3.0`。没有声明时，`[1, 2.5]` 是 `List[Object]`。

最后一个元素后面可以写逗号。写成多行时，每一行的形式就都相同，增加一行也只改动一行。实参、形参、记录组件、映射条目和类型实参同样可以这样写：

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
## 映射字面量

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
## 空字面量

`[]` 和 `[:]` 本身没有元素类型，所以编译器从上下文中取得类型：`val` 声明、返回值、字段初始化器，以及**实参位置**（由预期的参数类型给出元素类型）：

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

预期类型也会传入**分支和操作数的位置**，所以 `if`/`else` 或 `match` 的分支、`try`/`catch` 的分支、`?:` 的右操作数，以及 `do` 块的 `yield` 中的空字面量，都能推断出元素类型，而不会报错：

```onion
def pick(b: Boolean): List[Int] = if b { [] } else { [1] }   // [] is List[Int]
def orEmpty(o: List[Int]?): List[Int] = o ?: []              // [] is List[Int]
```

`fold` 也可以从空字面量开始。它包含什么由 lambda 说明：

```onion
val doubled = [1, 2].fold([]) { acc, x -> acc + [x * 2] }                 // List[Int]
val sizes = ["a", "bc"].fold([:]) { acc, w -> acc + [w: w.length()] }    // Map[String, Int]
```

如果 lambda 只在 `acc` 上调用方法，例如 `acc.add(x)`，就无法说明类型，这时请声明类型。

<!-- en: 42714ca89b -->
## 流水线操作

`java.util.List` 和 `java.lang.Iterable` 都扩展了辅助方法（内置，无需导入），因此可以用尾随 lambda 把各种变换串联起来：

```onion
val lines = ["alpha beta", "gamma", "alpha delta"]

val lengths = lines
  .filter { s -> s.contains("alpha") }
  .map { s -> s.length() }       // [10, 11]
```

分批和滑动窗口的辅助方法也可以同样串联：

```onion
val nums = [1, 2, 3, 4, 5, 6, 7]
nums.chunked(3)      // [[1,2,3], [4,5,6], [7]]  — fixed-size batches
nums.windowed(3)     // [[1,2,3], [2,3,4], ...]  — sliding windows
nums.slice(1, 4)     // [2, 3, 4]                — bounds-clamping sublist
```

<!-- en: 966d928610 -->
## 在里面吗？

`xs` 包含 `x` 时，`x in xs` 为 true；不包含时，`x !in xs` 为 true：

```onion
val fruits = ["apple", "fig"]
val prices = ["apple": 120]

println("fig" in fruits)       // true
println("pear" !in fruits)     // true
println("apple" in prices)     // true: a map is asked for its keys
println(5 in 1..10)            // true
println('e' in "hello")        // true
```

它的意思就是 `xs.contains(x)`，所以只要你自己的类有 `contains` 方法，也可以这样用。

<!-- en: f87f2d7117 -->
## 区间

`a..b`（包含终点）和 `a..<b`（不包含终点）创建可遍历的整数区间：

```onion
foreach i: Int in 1..5 { println(i) }          // 1 2 3 4 5
foreach i: Int in 0..<xs.size() { use(xs[i]) }     // index iteration

val r = 2..4
r.size()        // 3
r.contains(3)   // true
```

用区间作索引，可以取出 `String`、`List` 或数组的一部分：

```onion
val s = "hello"
s[1..3]              // "ell"
s[0..<2]             // "he"
s[2..]               // "llo": to the end
s[..1]               // "he": from the start
[10, 20, 30][1..2]   // [20, 30], a new List
s.getBytes()[0..3]   // a new Byte[] of four
```

位置超出范围时会抛出 `IndexOutOfBoundsException`，与 `s[9]` 一样。如果想截到边界为止，请使用 `xs.slice(from, to)` 或 `Strings::substring(s, from, to)`。

<!-- en: 101ae5e1c7 -->
## 排序

在需要 `Comparator` 的地方传入 lambda：

```onion
val xs = [3, 1, 2]
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 62785f6284 -->
## 遍历映射

嵌套类的名字可以用在类型的位置：

```onion
foreach (name, age) in ages {            // entry destructuring
  println(name + " is " + age)
}

foreach e: Map.Entry[String, Integer] in ages.entrySet() { // explicit entry form
  println(e.getKey() + " is " + e.getValue())
}
```
