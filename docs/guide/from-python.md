# Onion for Python Programmers

A script is still one file and one command. The difference is that Onion checks its types before
the first line runs, and it starts on the JVM.

## The same program

<!-- onion-example: run -->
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
<!-- onion-output: stdout -->
```text
the: 3
and: 2
```

Save it as `count.on` and run it with `onion count.on`.

## Spelling

| Python | Onion |
|---|---|
| `x = 1` | `val x = 1`, or `var x = 1` if it changes |
| `def add(a, b): return a + b` | `def add(a: Int, b: Int): Int = a + b` |
| indentation | `{ ... }`; the indentation is up to you |
| `if a: ... elif b: ... else: ...` | `if a { ... } else if b { ... } else { ... }` |
| `for x in xs:` | `foreach x in xs { ... }` |
| `for i, x in enumerate(xs):` | `foreach (i, x) in xs.withIndex() { ... }` |
| `for i in range(10):` | `foreach i in 0..<10 { ... }` |
| `for k, v in d.items():` | `foreach (k, v) in d { ... }` |
| `None`, `x is None` | `null`, `x == null` |
| `x or default` for a missing value | `x ?: default` |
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
| `self.x` | `this.x`, or only `x` |
| `match v: case 1: ...` | `v match { case 1 => ... case _ => ... }` |
| `raise ValueError("no")` | `throw new IllegalArgumentException("no")` |
| `try: ... except IOError as e:` | `try { ... } catch e: IOException { ... }` |
| `with open(p) as f:` | `try (val f = ...) { ... }` |
| `# comment` | `// comment` |

## Everyday tasks

| Python | Onion |
|---|---|
| `Path(p).read_text()` | `file(p).text()` |
| `for line in open(p):` | `Files::eachLine(p) { line -> ... }` |
| `csv.DictReader(open(p))` | `file(p).csvRows()`, `file(p).csv(Order::doc())` for records, or `Csv::withRecords(p) { rows -> ... }` for a large file |
| `json.loads(s)` | `Json::parse(s)`, or a record with `shape doc = json` |
| `requests.get(url).text` | `Http::get(url)` |
| `subprocess.run([...])` | `Proc::run("git", "status")` |
| `re.fullmatch(r"(\d+)-(\d+)", s)` | `s match { case re"(\d+)-(\d+)" (a, b) => ... case _ => ... }` |
| `os.environ.get("PORT", "80")` | `Config::getEnv("PORT", "80")` |
| `logging.info(...)` | `Log::info(...)` |
| `argparse` | parameters of `main`, below |
| `if __name__ == "__main__":` | not needed |

<!-- onion-example: compile -->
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

The flags, the conversion to `Int` and `--help` come from the parameters.

## What will surprise you

**Whole numbers have a size.** An `Int` has 32 bits and a `Long` 64. They wrap around when they
overflow. `BigInteger` grows, as in Python. `7 / 2` is `3`.

<!-- onion-example: run -->
```onion
import { java.math.BigInteger }

println(7 / 2)
println(7 / 2.0)
println(2147483647 + 1)
println(BigInteger::valueOf(2L).pow(100))
```
<!-- onion-output: stdout -->
```text
3
3.5
-2147483648
1267650600228229401496703205376
```

**A mistake in a type stops the program before it starts**, even on a line that would rarely run:

<!-- onion-example: reject code=E0005 -->
```onion
def half(n: Int): Int = n / 2
half("ten")
```

**`null` has to be allowed.** A value that may be missing has a type with `?`. You decide what
happens then, or the program does not compile:

<!-- onion-example: run -->
```onion
def find(id: Int): String? = if id == 1 { "ann" } else { null }

println(find(2) ?: "nobody")
val name = find(1)
if name != null { println(name.toUpperCase()) }
```
<!-- onion-output: stdout -->
```text
nobody
ANN
```

**A condition is a `Boolean`.** Write `if xs.isEmpty()`, not `if xs`.

**Threads run in parallel.** There is no global lock, so shared data needs care. See the `Concurrent`
module in the [standard library](../reference/stdlib.md).

## Your tools

| You use | Here |
|---|---|
| `python` with no file | `onion repl` |
| `pip install x`, `requirements.txt` | `onion add group:name`, `onion.toml` and `onion.lock` |
| A comment for `uv run` or `pipx` | `//> using dep "group:name:version"` at the top of a script |
| `venv` | Not needed. Each project names its own libraries |
| PyPI | [Maven Central](https://central.sonatype.com), and `onion search` for Onion libraries |
| `pytest` | `onion test`. See [Testing](testing.md) |
| `black` | `onion fmt`; it never moves a line break |
| `pdb` | A JVM debugger. See [Debugging](debugging.md) |

## Next Steps

- [Quick Start](../getting-started/quick-start.md)
- [Scripting](scripting.md)
- [Shapes](shapes.md) - Reading JSON and logs into records, with every error
