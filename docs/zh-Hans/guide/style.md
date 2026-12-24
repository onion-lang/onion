<!-- en: 58be0c6754 -->
# 代码风格

怎样写出别人一眼就能读懂的 Onion 代码。空格交给 `onion fmt` 处理，其余的都在这里。

<!-- en: da5e860cd5 -->
## 命名

| 对象 | 写法 | 示例 |
|---|---|---|
| 类、记录、接口、枚举、trait | `UpperCamelCase`，用名词 | `OrderStore` |
| 函数、方法、变量、参数 | `lowerCamelCase` | `findOrder`, `lineCount` |
| 常量（`static val`）、枚举常量 | `UPPER_CASE` | `MAX_RETRIES` |
| 类型参数 | 一个大写字母 | `T`, `K`, `V` |
| 模块 | 小写，用点分隔 | `shop.orders` |
| 文件 | 小写；按内容命名，不必每个类一个文件 | `orders.on` |
| 测试文件 | 同样的名称加上 `_test` | `orders_test.on` |

- 回答是或否的函数，读起来要像一个问题：`isEmpty`、`hasNext`。
- 在模式中，小写字母开头会引入新名称，大写字母开头则进行比较。所以请遵守这些规则，否则 `case limit =>` 的行为会与看上去的不同。

<!-- en: 26de7d6002 -->
## 排版

- 用 2 个空格缩进。每行不超过 120 个字符。
- 省略分号。
- `public:` 和 `private:` 与类对齐。第一个这样的标记之前的成员是私有的。
- `=` 后面只写一个简短的表达式。更长的内容请用花括号。

```onion
module shop.orders

record Line(product: String, price: Int, count: Int) {
public:
  def total(): Int = price * count
}

/** The orders of one day. */
class Orders {
  val lines: List[Line] = []

public:
  def add(line: Line): void { lines << line }

  /** The sum over all lines, before tax. */
  def total(): Int = lines.map { l -> l.total() }.fold(0) { sum, n -> sum + n }

  def largest(): Line? {
    var best: Line? = null
    foreach line in lines {
      if best == null || line.total() > best.total() { best = line }
    }
    return best
  }
}
```

<!-- en: 5150545d85 -->
## 选择简单的写法

| 情况 | 写法 |
|---|---|
| 不会改变的值 | `val`。只有需要再次赋值时才用 `var` |
| 从右侧就能看出类型 | `val name = "ann"`，不写类型 |
| 公开的函数 | 始终写明参数类型和返回类型 |
| 数据 | `record`，而不是带字段的类 |
| 几种类型之一 | `sealed interface` 或带 `case` 的 `enum`，配合 `match` |
| 把一个列表变成另一个 | `map`, `filter`, `fold` |
| 对每个元素做某件事 | `foreach` |
| 不需要状态的辅助函数 | 顶层函数，而不是只有 `static` 方法的类 |
| 包含值的文本 | `"#{name}: #{count}"`，而不是 `+` |

<!-- en: 7fff87fb20 -->
## 缺失的值与错误

| 情况 | 写法 |
|---|---|
| 值可能缺失，而且调用者知道原因 | 返回 `T?` |
| 调用者必须知道出了什么问题 | 返回 `Result[T, E]` |
| 从外部读取数据 | Shape，它返回带有全部原因的 `Outcome` |
| 程序本身有错，或者无法继续 | `throw` |

- 只有在你能说明值为什么一定存在时才用 `!!`。多数情况下 `?:`、`?.` 或 `if x != null` 更好。
- 只捕获你能处理的异常。`catch e: Exception` 应该放在程序的边缘，并在那里记录日志。
- 绝不要让 `catch` 为空。

```onion
def parsePort(text: String): Result[Int, String] {
  val port = text.toIntOrNull()
  if port == null { return Result::err("not a number: " + text) }
  if port < 1 || port > 65535 { return Result::err("out of range: " + port) }
  return Result::ok(port)
}

foreach text in ["8080", "http", "99999"] {
  parsePort(text) match {
    case Result.Ok(port) => println("port " + port)
    case Result.Err(why) => println(why)
  }
}
```
```text
port 8080
not a number: http
out of range: 99999
```

<!-- en: 75962cf3a8 -->
## 项目

- 项目的文件多起来之后，**每个文件都以 `module` 开头**。这样，两个文件中的同名类就不会冲突。
- **按主题划分：**`shop.orders`、`shop.billing`。不要按种类划分，例如 `models` 和 `utils`。
- **把类所需要的东西传给**它的构造函数：数据库、时钟。这样测试就能[替换它们](testing.md#replace-what-a-test-cannot-use)。
- **让 `src/main.on` 保持简短。**它读取设置，把各部分组合起来并启动它们。
- **`internal`** 对其他模块隐藏成员或类。

<!-- en: 06d4d2e255 -->
## 注释

- 说明为什么，而不是做什么。做什么由代码来说明。
- 公开的类或函数前面的 `/** ... */` 就是它的文档。`onion doc` 和编辑器会显示它。第一句话应该能够独立成义。

<!-- en: 9a5adedeaa -->
## 让工具来检查

```bash
onion fmt                         # tidy the spacing of src/ and tests/
onion fmt --check                 # in CI: fail if something is not tidy
onion check --deny-warnings       # treat every warning as an error
```

请修正警告，而不是隐藏它。如果警告不对，就用 `--Wno` 加上它的代码，只关闭那一种。

<!-- en: 7cbbafe8aa -->
## 下一步

- [测试](testing.md)
- [空安全](null-safety.md)
- [类与对象](classes-and-objects.md)
