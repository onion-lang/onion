<!-- en: 74473a0611 -->
# Onion cho lập trình viên Python

Script vẫn là một tệp và một lệnh. Khác biệt là Onion kiểm tra kiểu trước khi chạy dòng đầu tiên, và nó khởi động trên JVM.

<!-- en: a9be7a5e78 -->
## Cùng một chương trình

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

Lưu tệp thành `count.on` rồi chạy bằng `onion count.on`.

<!-- en: c473e3f83e -->
## Cách viết

| Python | Onion |
|---|---|
| `x = 1` | `val x = 1`, hoặc `var x = 1` nếu giá trị thay đổi |
| `def add(a, b): return a + b` | `def add(a: Int, b: Int): Int = a + b` |
| thụt lề | `{ ... }`; thụt lề thế nào là tùy bạn |
| `if a: ... elif b: ... else: ...` | `if a { ... } else if b { ... } else { ... }` |
| `for x in xs:` | `foreach x in xs { ... }` |
| `for i, x in enumerate(xs):` | `foreach (i, x) in xs.withIndex() { ... }` |
| `for i in range(10):` | `foreach i in 0..<10 { ... }` |
| `for k, v in d.items():` | `foreach (k, v) in d { ... }` |
| `None`, `x is None` | `null`, `x == null` |
| `x or default` cho giá trị bị thiếu | `x ?: default` |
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
| `self.x` | `this.x`, hoặc chỉ `x` |
| `match v: case 1: ...` | `v match { case 1 => ... case _ => ... }` |
| `raise ValueError("no")` | `throw new IllegalArgumentException("no")` |
| `try: ... except IOError as e:` | `try { ... } catch e: IOException { ... }` |
| `with open(p) as f:` | `try (val f = ...) { ... }` |
| `# comment` | `// comment` |

<!-- en: 484d6a1dab -->
## Công việc hằng ngày

| Python | Onion |
|---|---|
| `Path(p).read_text()` | `file(p).text()` |
| `for line in open(p):` | `Files::eachLine(p) { line -> ... }` |
| `csv.DictReader(open(p))` | `file(p).csvRows()` |
| `json.loads(s)` | `Json::parse(s)`, hoặc một record có `shape doc = json` |
| `requests.get(url).text` | `Http::get(url)` |
| `subprocess.run([...])` | `Proc::run("git", "status")` |
| `re.fullmatch(r"(\d+)-(\d+)", s)` | `s match { case re"(\d+)-(\d+)" (a, b) => ... case _ => ... }` |
| `os.environ.get("PORT", "80")` | `Config::getEnv("PORT", "80")` |
| `logging.info(...)` | `Log::info(...)` |
| `argparse` | các tham số của `main`, xem bên dưới |
| `if __name__ == "__main__":` | không cần |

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

Các tùy chọn, việc chuyển sang `Int` và `--help` đều đến từ các tham số.

<!-- en: 2de4f2508c -->
## Những gì sẽ khiến bạn bất ngờ

**Số nguyên có kích thước.** `Int` có 32 bit và `Long` có 64 bit. Khi tràn, chúng quay vòng. `BigInteger` lớn dần như trong Python. `7 / 2` bằng `3`.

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

**Lỗi về kiểu chặn chương trình trước khi nó bắt đầu**, kể cả ở dòng hiếm khi chạy tới:

```onion
def half(n: Int): Int = n / 2
half("ten")
```

**Phải cho phép `null`.** Giá trị có thể thiếu thì có kiểu kèm `?`. Bạn quyết định điều gì xảy ra khi đó, nếu không chương trình sẽ không biên dịch được:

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

**Điều kiện là một `Boolean`.** Viết `if xs.isEmpty()`, không viết `if xs`.

**Các luồng chạy song song.** Không có khóa toàn cục, nên cần cẩn thận với dữ liệu dùng chung. Xem mô-đun `Concurrent` trong [thư viện chuẩn](../reference/stdlib.md).

<!-- en: d0c2a63dd7 -->
## Công cụ của bạn

| Bạn dùng | Ở đây |
|---|---|
| `python` không kèm tệp | `onion repl` |
| `pip install x`, `requirements.txt` | `onion add group:name`, `onion.toml` và `onion.lock` |
| Chú thích dành cho `uv run` hoặc `pipx` | `//> using dep "group:name:version"` ở đầu script |
| `venv` | Không cần. Mỗi dự án tự ghi tên các thư viện của mình |
| PyPI | [Maven Central](https://central.sonatype.com), và `onion search` để tìm thư viện Onion |
| `pytest` | `onion test`. Xem [Kiểm thử](testing.md) |
| `black` | `onion fmt`, chỉ thay đổi khoảng trắng |
| `pdb` | Một trình gỡ lỗi JVM. Xem [Gỡ lỗi](debugging.md) |

<!-- en: 9d2d182c91 -->
## Bước tiếp theo

- [Bắt đầu nhanh](../getting-started/quick-start.md)
- [Viết script](scripting.md)
- [Shape](shapes.md) - Đọc JSON và log thành record, kèm mọi lỗi
