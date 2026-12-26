<!-- en: 74473a0611 -->
# Python 프로그래머를 위한 Onion

스크립트는 여전히 파일 하나와 명령 하나입니다. 다른 점은 Onion이 첫 줄을 실행하기 전에 타입을 검사한다는 것과 JVM에서 시작한다는 것입니다.

<!-- en: a9be7a5e78 -->
## 같은 프로그램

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

`count.on`으로 저장하고 `onion count.on`으로 실행하세요.

<!-- en: c473e3f83e -->
## 표기

| Python | Onion |
|---|---|
| `x = 1` | `val x = 1`, 값이 바뀌면 `var x = 1` |
| `def add(a, b): return a + b` | `def add(a: Int, b: Int): Int = a + b` |
| 들여쓰기 | `{ ... }`. 들여쓰기는 자유입니다 |
| `if a: ... elif b: ... else: ...` | `if a { ... } else if b { ... } else { ... }` |
| `for x in xs:` | `foreach x in xs { ... }` |
| `for i, x in enumerate(xs):` | `foreach (i, x) in xs.withIndex() { ... }` |
| `for i in range(10):` | `foreach i in 0..<10 { ... }` |
| `for k, v in d.items():` | `foreach (k, v) in d { ... }` |
| `None`, `x is None` | `null`, `x == null` |
| 없는 값에 쓰는 `x or default` | `x ?: default` |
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
| `self.x` | `this.x`, 또는 그냥 `x` |
| `match v: case 1: ...` | `v match { case 1 => ... case _ => ... }` |
| `raise ValueError("no")` | `throw new IllegalArgumentException("no")` |
| `try: ... except IOError as e:` | `try { ... } catch e: IOException { ... }` |
| `with open(p) as f:` | `try (val f = ...) { ... }` |
| `# comment` | `// comment` |

<!-- en: 484d6a1dab -->
## 일상적인 작업

| Python | Onion |
|---|---|
| `Path(p).read_text()` | `file(p).text()` |
| `for line in open(p):` | `Files::eachLine(p) { line -> ... }` |
| `csv.DictReader(open(p))` | `file(p).csvRows()` |
| `json.loads(s)` | `Json::parse(s)`, 또는 `shape doc = json`이 있는 레코드 |
| `requests.get(url).text` | `Http::get(url)` |
| `subprocess.run([...])` | `Proc::run("git", "status")` |
| `re.fullmatch(r"(\d+)-(\d+)", s)` | `s match { case re"(\d+)-(\d+)" (a, b) => ... case _ => ... }` |
| `os.environ.get("PORT", "80")` | `Config::getEnv("PORT", "80")` |
| `logging.info(...)` | `Log::info(...)` |
| `argparse` | 아래에서 설명하는 `main`의 매개변수 |
| `if __name__ == "__main__":` | 필요 없음 |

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

옵션, `Int`로의 변환, `--help`는 모두 매개변수에서 나옵니다.

<!-- en: 2de4f2508c -->
## 뜻밖일 수 있는 것

**정수에는 크기가 있습니다.** `Int`는 32비트, `Long`은 64비트입니다. 넘치면 반대쪽 끝으로 돌아갑니다. `BigInteger`는 Python처럼 커집니다. `7 / 2`는 `3`입니다.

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

**타입이 틀리면 프로그램이 시작하기 전에 멈춥니다.** 거의 실행되지 않을 줄이라도 그렇습니다:

```onion
def half(n: Int): Int = n / 2
half("ten")
```

**`null`은 허용해야 쓸 수 있습니다.** 없을 수 있는 값의 타입에는 `?`가 붙습니다. 없을 때 어떻게 할지 정하지 않으면 프로그램이 컴파일되지 않습니다:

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

**조건은 `Boolean`입니다.** `if xs`가 아니라 `if xs.isEmpty()`라고 쓰세요.

**스레드는 병렬로 실행됩니다.** 전역 잠금이 없으므로 공유 데이터는 조심해서 다뤄야 합니다. [표준 라이브러리](../reference/stdlib.md)의 `Concurrent` 모듈을 참고하세요.

<!-- en: d0c2a63dd7 -->
## 도구

| 쓰던 것 | 여기서는 |
|---|---|
| 파일 없이 실행하는 `python` | `onion repl` |
| `pip install x`, `requirements.txt` | `onion add group:name`, `onion.toml`, `onion.lock` |
| `uv run`이나 `pipx`용 주석 | 스크립트 맨 위의 `//> using dep "group:name:version"` |
| `venv` | 필요 없음. 프로젝트마다 자기 라이브러리를 적습니다 |
| PyPI | [Maven Central](https://central.sonatype.com), Onion 라이브러리는 `onion search` |
| `pytest` | `onion test`. [테스트](testing.md) 참고 |
| `black` | `onion fmt`. 공백만 바꿉니다 |
| `pdb` | JVM 디버거. [디버깅](debugging.md) 참고 |

<!-- en: 9d2d182c91 -->
## 다음 단계

- [빠른 시작](../getting-started/quick-start.md)
- [스크립팅](scripting.md)
- [Shape](shapes.md) - JSON과 로그를 레코드로 읽고 모든 오류를 얻기
