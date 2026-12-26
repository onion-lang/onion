<!-- en: 1f23c807b4 -->
# 迁移到 1.0

Onion 在 1.0 之前整理语法和标准库，因为现在受影响的程序还很少。本页列出每一项这样的变更，以及新的写法。

1.0 之后，Onion 会遵守一个承诺：能在 1.x 上编译的程序，在之后的 1.x 版本上仍能编译，含义也不变。

<!-- en: bb325f2331 -->
## 如何更新

1. 运行 `onion migrate src/ tests/`。它会完成[第一张表](#what-onion-migrate-rewrites)中的修改。
2. 编译。其他变更大多会报错，并告诉你该怎么写。下面的表按主题列出它们。
3. 阅读[不报错的变更](#changes-without-an-error)。编译器不会指出这些地方。
4. 重新编译旧的类文件。如果它调用了已删除或已变更的库方法，运行时会失败。

<!-- en: d3f715da7d -->
## `onion migrate` 会改写什么

| 以前 | 现在 |
|---|---|
| `select x { case 1, 2: a; else: b }` | `x match { case 1 \| 2 => a; case _ => b }` |
| `case s is String:` | `case s: String =>` |
| `case n when n > 0:` | `case n if n > 0 =>` |
| 与变量比较的 `case limit:` | `` case `limit` => `` |
| `do[Option] { a <- f(); ret a }` | `do[Option] { a <- f(); yield a }` |
| `self.name` | `this.name` |
| `law same(p: Pt) { e }` | `static def same(p: Pt): Boolean ensures result = e` |
| `example { e }` | `static def example1(): Boolean ensures result = e` |
| `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)`，不包含结束值 |

- 它也会改写 `#{...}` 里的代码，但不动注释和普通文本。
- 无法判断的地方会保持原样，命令会给出行号。
- `yield` 现在是保留字。Java 的同名方法请写成 ``Thread::`yield`()``。
- 需要手动修改：`--law-seed` 和 `--law-samples` 改为 `--contract-seed` 和 `--contract-samples`，`--no-check-laws` 改为 `--contracts off`。

<!-- en: ab70ec31e2 -->
## 数字

| 以前 | 现在 | 新写法 |
|---|---|---|
| `1 - 2147483648` | 超出范围；以前会回绕 | `1 - 2147483648L` |
| `-2147483648 as Long` | 超出范围，因为 `as` 的优先级高于 `-` | `-2147483648L` |
| `val m: Byte = 255B` | 超出范围 | `0b11111111B` |
| `val p: Short = 40000S` | 超出范围 | `val p: Int = 40000` |
| `val n: Byte = -b`，其中 `b` 是 `Byte` | E0000：`-b` 是 `Int` | `(-b) as Byte` |

<!-- en: 227b1d3810 -->
## 空值

| 以前 | 现在 | 新写法 |
|---|---|---|
| `xs.add(null)`，其中 `xs: List[Int]` | E0000 | 类型写成 `List[Int?]` |
| `["a", null][0].length()` | E0070：列表是 `List[String?]` | `?.length()` |
| `total([1, null])`，其中 `total(xs: List[Int])` | E0005 | `total(xs: List[Int?])` |
| `val n: String = names.find { ... }` | E0070 | `names.find { ... } ?: "nobody"` |
| `val n: Int = xs.reduce { a, b -> a + b }` | E0070 | `xs.reduce(0) { a, b -> a + b }` |
| `val n: Int = Json::getInt(obj, "n")` | E0070 | `Json::getIntOr(obj, "n", 0)` |
| `req.header("X").trim()` | E0070 | `req.header("X")?.trim()` |
| `db.queryOne(sql).size()` | E0070 | `db.queryOne(sql)?.size() ?: 0` |
| 没有任何构造函数赋值的 `var name: String` | E0130 | `var name: String = ""`，或 `String?` |

- 列表的 `first`、`last`、`head`、`maxBy` 和 `minBy` 也可能为 null。如果值一定存在，请写 `xs[0]` 或加上 `!!`。
- `db.queryValue` 的类型是 `Object?`。更多这样的调用见[空安全指南](../guide/null-safety.md#library-calls-that-can-return-null)。

<!-- en: 3ffd2a33cc -->
## 推断得更准确的类型

| 以前 | 现在 | 新写法 |
|---|---|---|
| `val adj = [[1, 2], []]`，然后 `adj.add("x")` | E0005: a `List[List[Int]]` | `val adj: List[Object] = ...` |
| `val xs = [new Circle(1), new Square(2)]`，当作 `List[Object]` 使用 | E0000: a `List[Shape]` | `val xs: List[Object] = ...` |
| `val xs = [[1], ["a"]]`，当作 `List[Object]` 使用 | E0000: a `List[List[Object]]` | `val xs: List[Object] = ...` |
| `var xs = (1..3).map { ... }`，然后把 `TreeSet` 放进 `xs` | E0000: a `List[Int]` | `var xs: Iterable[Int] = ...` |
| `val c: Option[Int] = if b { some } else { other }`，其中 `other` 是 `Option[String]` | 在该分支报 E0000 | 两个分支使用同一类型 |
| `val r: P[Object, Int] = p.copy(y = 3)`，其中 `p: P[String, Int]` | E0000 | `new P[Object, Int](p.x(), 3)` |
| 泛型类中的 `t = u`，其中 `t: T`、`u: U` | E0000 | `t = (u as T)`，前提是它确实是 `T` |
| `class Mid[U] extends Box[U]` 中的 `get().toString()` | E0057：`U` 可能为 null | `get()?.toString()` |
| `if t.due() != null` 之后的 `val l = [t.due()]`，当作 `List[String?]` 使用 | E0000: a `List[String]` | `val l: List[String?] = ...` |
| `case null =>` 之后，`case k =>` 中的 `val l = [k]`，当作 `List[Int?]` 使用 | E0000: a `List[Int]` | `val l: List[Int?] = ...` |
| `w match { case W(s: String) => 5 }`，而 `W` 中还可能是其他值 | E0129；密封类型则是 E0042 | 为其余情况添加分支，或 `case _ =>` |

<!-- en: e365a04b9a -->
## 类、记录和枚举

| 以前 | 现在 | 新写法 |
|---|---|---|
| 对 `dec(k: Int)` 的 `override def dec(k: Int?)` | E0068 | 与基类相同的参数类型 |
| 为抽象方法 `n(x: JInteger)` 编写的 `def n(x: Int)` | E0037 | `def n(x: JInteger)` |
| `abstract def f(n: Int = "x")` | E0000：默认值也会检查 | 类型正确的默认值 |
| 对 `protected` 成员的 `new A(9)` 或 `a.f(b = 3, a = 7)` | E0013，与传入全部参数时相同 | 把成员移到 `public:` 下 |
| `record R(hashCode: Long)`，`toString` 和 `getClass` 也一样 | E0010 | 换一个名字 |
| 记录中的 `def toString(): String?` | E0000；如果是 `Int` 则为 E0104 | `def toString(): String` |
| 带 `case` 的枚举中的 `val unit: Int = 1` | E0121；以前会被忽略 | `static def unit(): Int = 1` |
| 一个程序中有两个 `instance Show[Int]`，不论在哪个模块 | E0097 | 只保留一个 |
| 从其他模块调用顶层的 `internal def helper()` | E0005 或 E0013 | 去掉 `internal` |

<!-- en: 797ea3ae40 -->
## 适用于多个方法的调用

与 Java 一样，现在会考虑更多重载，因此调用可能变成 E0006。请写明你要的是哪一个。

| 以前 | 现在 | 新写法 |
|---|---|---|
| `g("a")`，存在 `g(c: CharSequence)` 和 `g[T](c: Comparable[T])` | E0006 | `g("a" as CharSequence)` |
| `f(1)`，存在 `f(n: Long)` 和两个带默认值的 `f(n: Int, ...)` | E0006 | `f(1L)` |
| `f(x = 1)`，存在 `f(x: Int)` 和 `f(x: Int, y: Int = 2)` | E0006 | `f(x = 1, y = 2)` |
| `"a".k { "v" }`，存在 `Supplier` 和 `Callable` 两个重载 | E0006 | 带类型的值：`val s: Supplier[String] = ...` |
| `b(arg0 = 1, arg1 = 2)` | E0043 | 参数自己的名字 |
| `val n: List[String[]] = JList::of(sa)`，其中 `sa: String[]` | E0000 | `JList::of[String[]](sa)` |

<!-- en: 9d2b5f94a1 -->
## 契约和工具

| 以前 | 现在 | 新写法 |
|---|---|---|
| `c.t = 5`，而该类的 `invariant` 或 `history` 提到了 `t` | E0110 | 该类的方法或构造函数 |
| `ensures` 或 `history` 的 lambda 中的 `old(n)` | E0107 | `((o: Int) -> n >= o).call(old(n))` |
| `tool` 调用的代码具有 `requires` 未列出的效果 | E0077 | 错误信息指出的能力 |
| `tool` 列出了没有用到的能力 | E0078 | 去掉该能力的 `requires` |

`tool` 现在还会计入重写的方法、静态初始化，以及 `try (val r = ...)` 的 `close()`。

<!-- en: 26d9fd6afe -->
## 标准库

| 以前 | 现在 |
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
| `zip` 结果的 `pair[0]`、`pair[1]` | `pair.first()`, `pair.second()` |
| `Stats::sumInt(xs)`, `Stats::sumLong(xs)` | `Stats::sum(xs)` |
| 当作 `Double` 使用的 `xs.sum()` | `(xs.sum() as Double)` |
| 对 `List[Short]` 或 `List[Number]` 调用 `sum`（E0119） | `xs.sumBy { x -> x.doubleValue() }` |
| `val h: Map[String, Object] = req.headers()` | `val h: Map[String, String] = req.headers()` |

- `Colls`、`Iterables`、`Maps` 和 `Sets` 已删除，使用这些名字会报 E0003。它们把 `null` 当作空集合，而对 `null` 调用方法会抛出异常。
- **在 Java 中使用时：**用 `status()`、`body()` 和 `headers()` 读取 `Http.Response`，它的字段是私有的。`Result.Ok` 等库中的记录是普通类，所以请用 `value()` 代替记录模式。

<!-- en: 85d398deea -->
## 不报错的变更

这些程序仍能编译，但现在的行为可能不同。请在你的代码中搜索它们。

| 程序 | 以前 | 现在 | 要得到以前的结果 |
|---|---|---|---|
| `0x1B`：`B` 是十六进制数字 | 1 | 27 | `1B` |
| `[1, 2].sumBy { x -> x } / 2` | 1.5 | 1，因为整数相除 | `[1, 2].averageBy { x -> x }` |
| `Strings::split("a,b,", ",").size` | 2 | 3：保留末尾的空字段 | `Regex::split(s, ",", 0)`；按行拆分则用 `Strings::lines(s)` |
| `xs.take(2)`、`xs.map(f)` 等 | 有些不可修改，有些就是 `xs` 本身 | 总是可以修改的新列表 | `java.util.Collections::unmodifiableList(...)` |
| `foreach p: Object in xs.zip(ys)`，然后 `p as List` | 一个列表 | `ClassCastException` | `p as Pair` |
| `f("a")`，存在 `f(o: Object)` 和 `f[T](c: Comparable[T])` | 第一个 | 第二个 | `f("a" as Object)` |
| 写在 `pick()` 和 `pick(n: Int = 1)` 上方的 `pick()` | 第一个 | 第二个，与写在下方时相同 | 给其中一个换名字 |
| `JList::of(sa).size()`，其中 `sa: String[]` 有三个字符串 | 1 | 3 | `JList::of[String[]](sa)` |
| 与继承来的 `dec(k: Int)` 并存的 `def dec(k: Int?)` | 重写 | 重载（W0030） | `override def dec(k: Int)` |
| `class C(n: Int) extends P(n + 1)` 中的 `val m: Int = n`，而 `P` 有字段 `n` | 字段 | 参数 | `this.n` |
| 局部函数调用后面的局部函数，而后者与外层函数同名 | 外层函数 | 局部函数 | 给局部函数换名字 |
| `import { geo.* }` 之后的 `Server`，而模块 `geo` 中有 `Server` | `onion.Server` | `geo.Server` | `import { onion.Server }` |
| `def main(path: String): Int { return 1 }` | 退出码 0 | 退出码 1 | 返回类型写成 `void` |
| `config` 文件中的 `name = "Alice"` | 保留引号 | `Alice` | `name = "\"Alice\""` |
| `json`、`yaml` 或 `config` 文档缺少某个键，而对应的组件有默认值 | 一个缺陷，或 `null` | 默认值 | 没有默认值的组件 |
| 对 `--count abc` 调用 `opts.intOption("count", 3)` | 3 | `IllegalArgumentException` | 返回 3 的 `catch` |
| 返回 `Result.Err` 的 `db.transaction` 块 | 更新会保留 | 更新会回滚 | 在事务之外更新 |
| 发给 `Server` 的超过 10 MiB 的请求体 | 会读取 | 以 413 拒绝 | `server.maxBodySize(...)` |
| 传给 `server.handle` 的路径中的 `:id` | 只匹配它本身 | 匹配任意一段 | 不含 `:` 的路径 |
