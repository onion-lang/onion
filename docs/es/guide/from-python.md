<!-- en: 74473a0611 -->
# Onion para programadores de Python

Un script sigue siendo un archivo y un comando. La diferencia es que Onion comprueba sus tipos antes de ejecutar la primera línea, y que arranca en la JVM.

<!-- en: a9be7a5e78 -->
## El mismo programa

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

Guárdalo como `count.on` y ejecútalo con `onion count.on`.

<!-- en: c473e3f83e -->
## Escritura

| Python | Onion |
|---|---|
| `x = 1` | `val x = 1`, o `var x = 1` si cambia |
| `def add(a, b): return a + b` | `def add(a: Int, b: Int): Int = a + b` |
| sangrado | `{ ... }`; el sangrado es cosa tuya |
| `if a: ... elif b: ... else: ...` | `if a { ... } else if b { ... } else { ... }` |
| `for x in xs:` | `foreach x in xs { ... }` |
| `for i, x in enumerate(xs):` | `foreach (i, x) in xs.withIndex() { ... }` |
| `for i in range(10):` | `foreach i in 0..<10 { ... }` |
| `for k, v in d.items():` | `foreach (k, v) in d { ... }` |
| `None`, `x is None` | `null`, `x == null` |
| `x or default` para un valor ausente | `x ?: default` |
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
| `self.x` | `this.x`, o solo `x` |
| `match v: case 1: ...` | `v match { case 1 => ... case _ => ... }` |
| `raise ValueError("no")` | `throw new IllegalArgumentException("no")` |
| `try: ... except IOError as e:` | `try { ... } catch e: IOException { ... }` |
| `with open(p) as f:` | `try (val f = ...) { ... }` |
| `# comment` | `// comment` |

<!-- en: 484d6a1dab -->
## Tareas cotidianas

| Python | Onion |
|---|---|
| `Path(p).read_text()` | `file(p).text()` |
| `for line in open(p):` | `Files::eachLine(p) { line -> ... }` |
| `csv.DictReader(open(p))` | `file(p).csvRows()` |
| `json.loads(s)` | `Json::parse(s)`, o un registro con `shape doc = json` |
| `requests.get(url).text` | `Http::get(url)` |
| `subprocess.run([...])` | `Proc::run("git", "status")` |
| `re.fullmatch(r"(\d+)-(\d+)", s)` | `s match { case re"(\d+)-(\d+)" (a, b) => ... case _ => ... }` |
| `os.environ.get("PORT", "80")` | `Config::getEnv("PORT", "80")` |
| `logging.info(...)` | `Log::info(...)` |
| `argparse` | los parámetros de `main`, más abajo |
| `if __name__ == "__main__":` | no hace falta |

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

Las opciones, la conversión a `Int` y `--help` salen de los parámetros.

<!-- en: 2de4f2508c -->
## Lo que te sorprenderá

**Los números enteros tienen un tamaño.** Un `Int` tiene 32 bits y un `Long`, 64. Al desbordarse dan la vuelta. `BigInteger` crece, como en Python. `7 / 2` es `3`.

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

**Un error de tipos detiene el programa antes de empezar**, incluso en una línea que casi nunca se ejecutaría:

```onion
def half(n: Int): Int = n / 2
half("ten")
```

**`null` tiene que estar permitido.** Un valor que puede faltar tiene un tipo con `?`. Tú decides qué pasa entonces, o el programa no compila:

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

**Una condición es un `Boolean`.** Escribe `if xs.isEmpty()`, no `if xs`.

**Los hilos se ejecutan en paralelo.** No hay un bloqueo global, así que los datos compartidos exigen cuidado. Consulta el módulo `Concurrent` en la [biblioteca estándar](../reference/stdlib.md).

<!-- en: d0c2a63dd7 -->
## Tus herramientas

| Usas | Aquí |
|---|---|
| `python` sin archivo | `onion repl` |
| `pip install x`, `requirements.txt` | `onion add group:name`, `onion.toml` y `onion.lock` |
| Un comentario para `uv run` o `pipx` | `//> using dep "group:name:version"` al principio de un script |
| `venv` | No hace falta. Cada proyecto nombra sus propias bibliotecas |
| PyPI | [Maven Central](https://central.sonatype.com), y `onion search` para bibliotecas de Onion |
| `pytest` | `onion test`. Consulta [Pruebas](testing.md) |
| `black` | `onion fmt`, que solo cambia los espacios |
| `pdb` | Un depurador de la JVM. Consulta [Depuración](debugging.md) |

<!-- en: 9d2d182c91 -->
## Siguientes pasos

- [Inicio rápido](../getting-started/quick-start.md)
- [Scripting](scripting.md)
- [Shapes](shapes.md) - Leer JSON y logs como registros, con todos los errores
