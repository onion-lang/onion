<!-- en: 74473a0611 -->
# 致 Python 程序员

脚本仍然是一个文件、一条命令。不同之处在于，Onion 在第一行运行之前就检查类型，并且在 JVM 上启动。

<!-- en: a9be7a5e78 -->
## 同一个程序

```onion
def count(words: List[String]): Map[String, Int] {
  val result: Map[String, Int] = [:]
  foreach w in words {
    result[w] = result.getOrDefault(w, 0) + 1
  }
  return result
}

val text = "the cat and the dog and the bird"
val counts = count(text.split(" ").toList)
foreach (word, n) in counts {
  if n > 1 { println("#{word}: #{n}") }
}
```
```text
the: 3
and: 2
```

把它保存为 `count.on`，用 `onion count.on` 运行。

<!-- en: c473e3f83e -->
## 写法

| Python | Onion |
|---|---|
| `x = 1` | `val x = 1`；如果它会变，用 `var x = 1` |
| `def add(a, b): return a + b` | `def add(a: Int, b: Int): Int = a + b` |
| 缩进 | `{ ... }`；如何缩进由你决定 |
| `if a: ... elif b: ... else: ...` | `if a { ... } else if b { ... } else { ... }` |
| `for x in xs:` | `foreach x in xs { ... }` |
| `for i, x in enumerate(xs):` | `foreach (i, x) in xs.withIndex() { ... }` |
| `for i in range(10):` | `foreach i in 0..<10 { ... }` |
| `for k, v in d.items():` | `foreach (k, v) in d { ... }` |
| `None`, `x is None` | `null`, `x == null` |
| 对缺失的值用 `x or default` | `x ?: default` |
| `a if c else b` | `if c { a } else { b }` |
| `and`, `or`, `not` | `&&`, `\|\|`, `!` |
| `f"{name}: {n}"` | `"#{name}: #{n}"` |
| `[1, 2]`, `{"a": 1}`, `{}` | `[1, 2]`, `["a": 1]`, `[:]` |
| `x in xs`, `x not in xs` | `x in xs`, `x !in xs` |
| `(f(x) for x in xs)`, `itertools.count(1)` | `xs.lazy.map { x -> f(x) }`, `Lazy::iterate(1) { n -> n + 1 }` |
| `[x * 2 for x in xs if x > 1]` | `xs.filter { x -> x > 1 }.map { x -> x * 2 }` |
| `lambda x: x * 2` | `x -> x * 2` |
| `s[1:4]`, `len(s)` | `s[1..<4]`, `s.length` |
| `len(xs)`, `xs.append(1)` | `xs.size`, `xs << 1` |
| `@dataclass class P: x: int` | `record P(x: Int)` |
| `self.x` | `this.x`，或只写 `x` |
| `match v: case 1: ...` | `v match { case 1 => ... case _ => ... }` |
| `raise ValueError("no")` | `throw new IllegalArgumentException("no")` |
| `try: ... except IOError as e:` | `try { ... } catch e: IOException { ... }` |
| `with open(p) as f:` | `try (val f = ...) { ... }` |
| `# comment` | `// comment` |

<!-- en: 484d6a1dab -->
## 日常任务

| Python | Onion |
|---|---|
| `Path(p).read_text()` | `file(p).text()` |
| `for line in open(p):` | `Files::eachLine(p) { line -> ... }` |
| `csv.DictReader(open(p))` | `file(p).csvRows()` |
| `json.loads(s)` | `Json::parse(s)`，或带 `shape doc = json` 的记录 |
| `requests.get(url).text` | `Http::get(url)` |
| `subprocess.run([...])` | `Proc::run("git", "status")` |
| `re.fullmatch(r"(\d+)-(\d+)", s)` | `s match { case re"(\d+)-(\d+)" (a, b) => ... case _ => ... }` |
| `os.environ.get("PORT", "80")` | `Config::getEnv("PORT", "80")` |
| `logging.info(...)` | `Log::info(...)` |
| `argparse` | `main` 的参数，见下文 |
| `if __name__ == "__main__":` | 不需要 |

```onion
def main(path: String, limit: Int = 10, quiet: Boolean = false): void {
  val lines = file(path).lines()
  if !quiet { println("#{lines.size} lines") }
  foreach line in lines.take(limit) { println(line) }
}
```

```console
$ onion head.on notes.txt --limit 1
2 lines
first line
```

命令行选项、到 `Int` 的转换和 `--help` 都来自这些参数。

<!-- en: 2de4f2508c -->
## 会让你意外的地方

**整数有大小限制。** `Int` 有 32 位，`Long` 有 64 位，溢出时会回绕。`BigInteger` 像 Python 一样会自动变大。`7 / 2` 等于 `3`。

```onion
import { java.math.BigInteger }

println(7 / 2)
println(7 / 2.0)
println(2147483647 + 1)
println(BigInteger::valueOf(2L).pow(100))
```
```text
3
3.5
-2147483648
1267650600228229401496703205376
```

**类型错误会让程序在启动之前就停下**，哪怕那一行很少执行：

```onion
def half(n: Int): Int = n / 2
half("ten")
```

**`null` 需要明确允许。** 可能缺失的值，类型带有 `?`。你必须决定缺失时怎么办，否则程序无法编译：

```onion
def find(id: Int): String? = if id == 1 { "ann" } else { null }

println(find(2) ?: "nobody")
val name = find(1)
if name != null { println(name.toUpperCase()) }
```
```text
nobody
ANN
```

**条件必须是 `Boolean`。** 写 `if xs.isEmpty()`，而不是 `if xs`。

**线程真正并行运行。** 没有全局锁，所以共享数据时要小心。参见[标准库](../reference/stdlib.md)中的 `Concurrent` 模块。

<!-- en: d0c2a63dd7 -->
## 你的工具

| 你在用 | 在这里 |
|---|---|
| 不带文件的 `python` | `onion repl` |
| `pip install x`, `requirements.txt` | `onion add group:name`、`onion.toml` 和 `onion.lock` |
| 给 `uv run` 或 `pipx` 用的注释 | 脚本开头的 `//> using dep "group:name:version"` |
| `venv` | 不需要。每个项目写明自己的库 |
| PyPI | [Maven Central](https://central.sonatype.com)；查找 Onion 库用 `onion search` |
| `pytest` | `onion test`。参见[测试](testing.md) |
| `black` | `onion fmt`，只调整空白 |
| `pdb` | JVM 调试器。参见[调试](debugging.md) |

<!-- en: 9d2d182c91 -->
## 下一步

- [快速上手](../getting-started/quick-start.md)
- [脚本编程](scripting.md)
- [Shape](shapes.md) - 把 JSON 和日志读入记录，并得到每一个错误
