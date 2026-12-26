<!-- en: 74473a0611 -->
# Onion для программистов на Python

Скрипт — это по-прежнему один файл и одна команда. Разница в том, что Onion проверяет типы до выполнения первой строки и запускается на JVM.

<!-- en: a9be7a5e78 -->
## Та же программа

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

Сохраните файл как `count.on` и запустите командой `onion count.on`.

<!-- en: c473e3f83e -->
## Запись

| Python | Onion |
|---|---|
| `x = 1` | `val x = 1` или `var x = 1`, если значение меняется |
| `def add(a, b): return a + b` | `def add(a: Int, b: Int): Int = a + b` |
| отступы | `{ ... }`; отступы — на ваше усмотрение |
| `if a: ... elif b: ... else: ...` | `if a { ... } else if b { ... } else { ... }` |
| `for x in xs:` | `foreach x in xs { ... }` |
| `for i, x in enumerate(xs):` | `foreach (i, x) in xs.withIndex() { ... }` |
| `for i in range(10):` | `foreach i in 0..<10 { ... }` |
| `for k, v in d.items():` | `foreach (k, v) in d { ... }` |
| `None`, `x is None` | `null`, `x == null` |
| `x or default` для отсутствующего значения | `x ?: default` |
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
| `self.x` | `this.x` или просто `x` |
| `match v: case 1: ...` | `v match { case 1 => ... case _ => ... }` |
| `raise ValueError("no")` | `throw new IllegalArgumentException("no")` |
| `try: ... except IOError as e:` | `try { ... } catch e: IOException { ... }` |
| `with open(p) as f:` | `try (val f = ...) { ... }` |
| `# comment` | `// comment` |

<!-- en: 484d6a1dab -->
## Повседневные задачи

| Python | Onion |
|---|---|
| `Path(p).read_text()` | `file(p).text()` |
| `for line in open(p):` | `Files::eachLine(p) { line -> ... }` |
| `csv.DictReader(open(p))` | `file(p).csvRows()` |
| `json.loads(s)` | `Json::parse(s)` или запись с `shape doc = json` |
| `requests.get(url).text` | `Http::get(url)` |
| `subprocess.run([...])` | `Proc::run("git", "status")` |
| `re.fullmatch(r"(\d+)-(\d+)", s)` | `s match { case re"(\d+)-(\d+)" (a, b) => ... case _ => ... }` |
| `os.environ.get("PORT", "80")` | `Config::getEnv("PORT", "80")` |
| `logging.info(...)` | `Log::info(...)` |
| `argparse` | параметры `main`, см. ниже |
| `if __name__ == "__main__":` | не нужно |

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

Параметры командной строки, преобразование в `Int` и `--help` берутся из параметров `main`.

<!-- en: 2de4f2508c -->
## Что вас удивит

**У целых чисел есть размер.** В `Int` 32 бита, в `Long` — 64. При переполнении значение переходит на другой край диапазона. `BigInteger` растёт, как в Python. `7 / 2` равно `3`.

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

**Ошибка в типе останавливает программу до запуска**, даже в строке, которая выполняется редко:

```onion
def half(n: Int): Int = n / 2
half("ten")
```

**`null` нужно разрешить.** У значения, которого может не быть, тип с `?`. Вы решаете, что делать в этом случае, иначе программа не скомпилируется:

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

**Условие — это `Boolean`.** Пишите `if xs.isEmpty()`, а не `if xs`.

**Потоки работают параллельно.** Глобальной блокировки нет, поэтому с общими данными нужна осторожность. Смотрите модуль `Concurrent` в [стандартной библиотеке](../reference/stdlib.md).

<!-- en: d0c2a63dd7 -->
## Ваши инструменты

| Вы используете | Здесь |
|---|---|
| `python` без файла | `onion repl` |
| `pip install x`, `requirements.txt` | `onion add group:name`, `onion.toml` и `onion.lock` |
| Комментарий для `uv run` или `pipx` | `//> using dep "group:name:version"` в начале скрипта |
| `venv` | Не нужно. Каждый проект сам называет свои библиотеки |
| PyPI | [Maven Central](https://central.sonatype.com), а для библиотек Onion — `onion search` |
| `pytest` | `onion test`. Смотрите [Тестирование](testing.md) |
| `black` | `onion fmt`, меняет только пробелы |
| `pdb` | Отладчик JVM. Смотрите [Отладка](debugging.md) |

<!-- en: 9d2d182c91 -->
## Что дальше

- [Быстрый старт](../getting-started/quick-start.md)
- [Скрипты](scripting.md)
- [Shape](shapes.md) - Чтение JSON и журналов в записи, со всеми ошибками
