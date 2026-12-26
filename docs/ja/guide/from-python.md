# Python 経験者のための Onion

スクリプトは、これまでどおり一つのファイルと一つのコマンドです。違うのは、最初の行が動く前に型を検査する
ことと、JVM の上で動くことです。

## 同じプログラムを書くと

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

`count.on` に保存し、`onion count.on` で動かします。

## 書き方の対応

| Python | Onion |
|---|---|
| `x = 1` | `val x = 1`。後で変えるなら `var x = 1` |
| `def add(a, b): return a + b` | `def add(a: Int, b: Int): Int = a + b` |
| 字下げ | `{ ... }`。字下げは自由です |
| `if a: ... elif b: ... else: ...` | `if a { ... } else if b { ... } else { ... }` |
| `for x in xs:` | `foreach x in xs { ... }` |
| `for i, x in enumerate(xs):` | `foreach (i, x) in xs.withIndex() { ... }` |
| `for i in range(10):` | `foreach i in 0..<10 { ... }` |
| `for k, v in d.items():` | `foreach (k, v) in d { ... }` |
| `None`, `x is None` | `null`, `x == null` |
| 値が無いときの `x or default` | `x ?: default` |
| `a if c else b` | `if c { a } else { b }` |
| `and`, `or`, `not` | `&&`, `\|\|`, `!` |
| `f"{name}: {n}"` | `"#{name}: #{n}"` |
| `[1, 2]`, `{"a": 1}`, `{}` | `[1, 2]`, `["a": 1]`, `[:]` |
| `x in xs`、`x not in xs` | `x in xs`、`x !in xs` |
| `(f(x) for x in xs)`, `itertools.count(1)` | `xs.lazy.map { x -> f(x) }`, `Lazy::iterate(1) { n -> n + 1 }` |
| `[x * 2 for x in xs if x > 1]` | `xs.filter { x -> x > 1 }.map { x -> x * 2 }` |
| `lambda x: x * 2` | `x -> x * 2` |
| `s[1:4]`, `len(s)` | `s[1..<4]`, `s.length` |
| `len(xs)`, `xs.append(1)` | `xs.size`, `xs << 1` |
| `@dataclass class P: x: int` | `record P(x: Int)` |
| `self.x` | `this.x`、または単に `x` |
| `match v: case 1: ...` | `v match { case 1 => ... case _ => ... }` |
| `raise ValueError("no")` | `throw new IllegalArgumentException("no")` |
| `try: ... except IOError as e:` | `try { ... } catch e: IOException { ... }` |
| `with open(p) as f:` | `try (val f = ...) { ... }` |
| `# comment` | `// comment` |

## よくある作業

| Python | Onion |
|---|---|
| `Path(p).read_text()` | `file(p).text()` |
| `for line in open(p):` | `Files::eachLine(p) { line -> ... }` |
| `csv.DictReader(open(p))` | `file(p).csvRows()`。レコードとして読むなら `file(p).csv(Order::doc())`。大きなファイルは `Csv::withRecords(p) { rows -> ... }` |
| `json.loads(s)` | `Json::parse(s)`、または `shape doc = json` を持つレコード |
| `requests.get(url).text` | `Http::get(url)` |
| `subprocess.run([...])` | `Proc::run("git", "status")` |
| `re.fullmatch(r"(\d+)-(\d+)", s)` | `s match { case re"(\d+)-(\d+)" (a, b) => ... case _ => ... }` |
| `os.environ.get("PORT", "80")` | `Config::getEnv("PORT", "80")` |
| `logging.info(...)` | `Log::info(...)` |
| `argparse` | `main` の引数（下の例） |
| `if __name__ == "__main__":` | 不要 |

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

フラグ、`Int` への変換、`--help` は、引数の宣言からできます。

## 戸惑いやすいところ

**整数には大きさの限りがあります。** `Int` は 32 ビット、`Long` は 64 ビットです。あふれると負の側に
回り込みます。Python のように桁が増えるのは `BigInteger` です。`7 / 2` は `3` です。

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

**型の間違いがあると、プログラムは始まりません。** めったに通らない行でも同じです。

<!-- onion-example: reject code=E0005 -->
```onion
def half(n: Int): Int = n / 2
half("ten")
```

**`null` は、許した型にしか入りません。** 無いかもしれない値の型には `?` が付きます。無いときにどうするかを
書かないと、コンパイルできません。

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

**条件は `Boolean` です。** `if xs` ではなく `if xs.isEmpty()` と書きます。

**スレッドは本当に並行して動きます。** 全体のロックは無いので、共有するデータには注意が要ります。
[標準ライブラリ](../reference/stdlib.md)の `Concurrent` を参照してください。

## 道具の対応

| 使ってきたもの | Onion では |
|---|---|
| ファイルを付けない `python` | `onion repl` |
| `pip install x`、`requirements.txt` | `onion add group:name`、`onion.toml` と `onion.lock` |
| `uv run` や `pipx` 用のコメント | スクリプトの先頭の `//> using dep "group:name:version"` |
| `venv` | 不要。使うライブラリはプロジェクトごとに書きます |
| PyPI | [Maven Central](https://central.sonatype.com)。Onion のライブラリは `onion search` で探せます |
| `pytest` | `onion test`。[テスト](testing.md)を参照 |
| `black` | `onion fmt`。変えるのは空白だけです |
| `pdb` | JVM のデバッガ。[デバッグ](debugging.md)を参照 |

## 次のステップ

- [クイックスタート](../getting-started/quick-start.md)
- [スクリプティング](scripting.md)
- [Shape](shapes.md) - JSON やログを、すべてのエラーとともにレコードに読み込む
