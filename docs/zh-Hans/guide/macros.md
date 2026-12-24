<!-- en: aa765fafcc -->
# 宏

Onion 的宏是一个**语法定义**。它说明用法的样子、每个部分的类型以及整体的含义。使用时不必知道它会展开成什么。

```onion
// timing.on
module timing
import { java.time.Duration }

syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)

syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = {
  val start = System::nanoTime()
  val result: T = body
  if System::nanoTime() - start > limit.toNanos() { println("too slow") }
  result
}
```

```onion
// main.on
import syntax { timing.* }

val t = 1s
within!(t.plus(2s)) { println("working") }
```

用 `onion main.on` 运行：模块 `timing` 会在旁边的 `timing.on` 中找到。

<!-- en: eb071df627 -->
## 读懂定义

`syntax(NAME)[T] PATTERN : RESULT = TEMPLATE`

| 部分 | 含义 |
|---|---|
| `NAME` | 语法的名称，供 `import syntax` 和其他模式使用 |
| `[T]` | 类型参数，每次使用时推断 |
| `PATTERN` | 用法的确切样子 |
| `RESULT` | 用法的类型 |
| `TEMPLATE` | 它所代表的表达式 |

在模式中，`name:Kind` 是变量，`"word"` 则按原样书写。

| 种类 | 接受 |
|---|---|
| `Expr[T]` | 类型为 `T` 的表达式，只求值一次 |
| `Literal[T]` | 类型为 `T` 的字面量 |
| `Type[T]` | 一个类型，以 `Class[T]` 形式传入：`make!(User)` |
| `Name` | 一个新名称，通过 `with` 提供给块 |
| `Block[T]` | 一个 `{ ... }`，其值的类型为 `T` |
| `Loop[T]` | 一个由模板在循环中运行的 `{ ... }`：`break` 和 `continue` 作用于该循环 |
| 某个语法的名称 | 只接受那种形式：`limit:seconds` 接受 `1s`，不接受变量 |

用法有两种形式：

- **表达式加一个单词**，例如 `1s` 或 `500ms`。它是普通的表达式，结合得比 `+` 更紧。两者必须在同一行。
- **`name!( ... )`**，如果模式中有块，后面再跟一个块。

<!-- en: 406e154b9b -->
## 块

在 `timing.on` 中再加一个语法。当块抛出异常时，它会重新运行这个块：

```onion
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = {
  var result: T = null
  var done = false
  var left = n
  while !done {
    left -= 1
    try {
      result = body
      done = true
    } catch e: Exception {
      if left <= 0 { throw e }
    }
  }
  result
}
```

块中的 `return`、`break` 和 `continue` 作用于**你的**代码，而不是模板：

```onion
import syntax { timing.retry }

def load(path: String): String {
  retry!(3 times) { return Files::readText(path) }
  return ""
}
```

`with` 用使用者选择的名称，给块提供一个变量：

```onion
syntax(eachLine) eachLine!(line:Name "in" text:Expr[String]) body:Loop[void] with line:String : void = {
  foreach line in text.split("\n") { body }
}
```

```onion
eachLine!(row in "a\nb") { println(row) }
```

模板中的名称与使用处的名称永远不会冲突，即使它们相同。

<!-- en: c685e07f86 -->
## 错误

用法有误时，会在展开之前，就在你书写的位置报错：

| 写法 | 错误 |
|---|---|
| `"3"s` | E0123：期望 Expr[Int]，实际是 Literal[String] |
| `retry!(3 time) { }` | E0123：期望 "times"，实际是 `time` |
| 没有导入时的 `println(1s)` | E0124，并给出应添加的那一行 |

定义可以加上自己的消息。同名的定义会从上到下依次尝试：

```onion
syntax(within)[T] within!(limit:Literal[Int]) body:Block[T] : T = error("Write a unit: 3s or 500ms.")
syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = body
```

`within!(3) { ... }` 现在会提示“Write a unit: 3s or 500ms.”（E0127）。

<!-- en: a3422decaa -->
## 查看写下的内容

模板可以根据参数的语法类型作出选择。选择在编译时进行：

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = n match {
  case k: Literal[Int] if k.value < 0 => error("Write 0 or more seconds.")
  case _ => Duration::ofSeconds(n as Long)
}
```

- case 中写 `Literal[T]`、`Name` 或某个语法：`case t: seconds =>`。
- `if` 守卫比较字面量的值，不能调用你的函数。
- 必须有 `case _`。内容为 `error("...")` 的分支会拒绝这种用法（E0127）。

`x.text` 是参数的源代码文本：

```onion
syntax(expect) expect!(cond:Expr[Boolean]) : void =
  if !cond { throw new AssertionError("failed: " + cond.text) }
```

`expect!(xs.size == 3)` 失败时显示“failed: xs.size == 3”。

<!-- en: a477da1841 -->
## 导入

- `import syntax { timing.seconds }` 导入一个语法，`timing.*` 则导入全部。
- 这一行写在 `import { ... }` 之后。
- 查找模块 `a.b` 的顺序是：正在编译的文件，然后是导入它的文件旁边的 `a/b.on` 或 `b.on`，最后是类路径。
- 编译后的模块带有自己的语法，所以 jar 和项目依赖也以同样的方式工作。
- 不能在定义语法的那个文件中使用它。
- 如果两个模块提供了相同的形式，使用它就是错误（E0125）。按名称的导入优先于 `.*`。

<!-- en: f8edea6e06 -->
## 定义的规则

即使没有人使用，编译器也会检查定义（E0126，或通常的类型错误）。

- 结束表达式的单词是一个标识符。它不能是数字后缀：`3d` 是 Double。
- 两个变量之间要有单词或逗号。
- 模板中不能使用 `return`、`this`、`super` 或循环标签。
- 模板中只能写一次它的块。要再次运行，请把它放进循环。
- 模板只能使用 public 成员，不能使用 `internal` 类，因为它会在其他模块中运行。
- 模板不能读取所在文件的顶层 `val` 或 `var`。函数则可以。
- `Name` 和 `Type` 只能出现在 `name!( ... )` 之中。

<!-- en: fd6bff8b87 -->
## 在编辑器中

语言服务器会在悬停时显示模式，从使用处跳转到定义，并补全已导入的形式及其单词。语法本身不能在那里重命名。
