<!-- en: 74473a0611 -->
# 給 Python 程式設計師的 Onion

腳本仍然是一個檔案、一個命令。不同的是，Onion 會在執行第一行之前檢查型別，而且它在 JVM 上啟動。

<!-- en: a9be7a5e78 -->
## 同一個程式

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

把它存成 `count.on`，用 `onion count.on` 執行。

<!-- en: c473e3f83e -->
## 寫法

| Python | Onion |
|---|---|
| `x = 1` | `val x = 1`；值會改變時用 `var x = 1` |
| `def add(a, b): return a + b` | `def add(a: Int, b: Int): Int = a + b` |
| 縮排 | `{ ... }`；縮排由您決定 |
| `if a: ... elif b: ... else: ...` | `if a { ... } else if b { ... } else { ... }` |
| `for x in xs:` | `foreach x in xs { ... }` |
| `for i, x in enumerate(xs):` | `foreach (i, x) in xs.withIndex() { ... }` |
| `for i in range(10):` | `foreach i in 0..<10 { ... }` |
| `for k, v in d.items():` | `foreach (k, v) in d { ... }` |
| `None`, `x is None` | `null`, `x == null` |
| 用 `x or default` 處理缺少的值 | `x ?: default` |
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
| `self.x` | `this.x`，或只寫 `x` |
| `match v: case 1: ...` | `v match { case 1 => ... case _ => ... }` |
| `raise ValueError("no")` | `throw new IllegalArgumentException("no")` |
| `try: ... except IOError as e:` | `try { ... } catch e: IOException { ... }` |
| `with open(p) as f:` | `try (val f = ...) { ... }` |
| `# comment` | `// comment` |

<!-- en: 484d6a1dab -->
## 日常工作

| Python | Onion |
|---|---|
| `Path(p).read_text()` | `file(p).text()` |
| `for line in open(p):` | `Files::eachLine(p) { line -> ... }` |
| `csv.DictReader(open(p))` | `file(p).csvRows()` |
| `json.loads(s)` | `Json::parse(s)`，或帶有 `shape doc = json` 的記錄 |
| `requests.get(url).text` | `Http::get(url)` |
| `subprocess.run([...])` | `Proc::run("git", "status")` |
| `re.fullmatch(r"(\d+)-(\d+)", s)` | `s match { case re"(\d+)-(\d+)" (a, b) => ... case _ => ... }` |
| `os.environ.get("PORT", "80")` | `Config::getEnv("PORT", "80")` |
| `logging.info(...)` | `Log::info(...)` |
| `argparse` | `main` 的參數，見下文 |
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

旗標、轉換成 `Int` 以及 `--help`，都來自這些參數。

<!-- en: 2de4f2508c -->
## 會讓您意外的地方

**整數有固定大小。** `Int` 有 32 位元，`Long` 有 64 位元。溢位時會繞回。`BigInteger` 會像 Python 的整數一樣增長。`7 / 2` 是 `3`。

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

**型別有錯，程式就不會開始執行**，即使錯在很少執行到的那一行：

```onion
def half(n: Int): Int = n / 2
half("ten")
```

**`null` 必須明確允許。** 可能缺少的值，型別要加上 `?`。您得決定缺少時該怎麼做，否則程式無法編譯：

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

**條件是 `Boolean`。** 請寫 `if xs.isEmpty()`，不要寫 `if xs`。

**執行緒會平行執行。** 沒有全域鎖，因此共用的資料要小心處理。請見[標準函式庫](../reference/stdlib.md)的 `Concurrent` 模組。

<!-- en: d0c2a63dd7 -->
## 您的工具

| 您使用的 | 在這裡 |
|---|---|
| 不指定檔案的 `python` | `onion repl` |
| `pip install x`, `requirements.txt` | `onion add group:name`、`onion.toml` 與 `onion.lock` |
| 給 `uv run` 或 `pipx` 的註解 | 在腳本開頭寫 `//> using dep "group:name:version"` |
| `venv` | 不需要。每個專案各自指定自己的函式庫 |
| PyPI | [Maven Central](https://central.sonatype.com)，以及用來尋找 Onion 函式庫的 `onion search` |
| `pytest` | `onion test`。請見[測試](testing.md) |
| `black` | `onion fmt`，只調整空白 |
| `pdb` | JVM 除錯器。請見[除錯](debugging.md) |

<!-- en: 9d2d182c91 -->
## 下一步

- [快速入門](../getting-started/quick-start.md)
- [腳本撰寫](scripting.md)
- [Shape](shapes.md) - 把 JSON 與日誌讀成記錄，並列出每個錯誤
