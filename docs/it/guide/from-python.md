<!-- en: 74473a0611 -->
# Onion per chi programma in Python

Uno script è sempre un file e un comando. La differenza è che Onion controlla i tipi prima di eseguire la prima riga, e parte sulla JVM.

<!-- en: a9be7a5e78 -->
## Lo stesso programma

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

Salvalo come `count.on` ed eseguilo con `onion count.on`.

<!-- en: c473e3f83e -->
## Come si scrive

| Python | Onion |
|---|---|
| `x = 1` | `val x = 1`, oppure `var x = 1` se cambia |
| `def add(a, b): return a + b` | `def add(a: Int, b: Int): Int = a + b` |
| indentazione | `{ ... }`; l'indentazione la decidi tu |
| `if a: ... elif b: ... else: ...` | `if a { ... } else if b { ... } else { ... }` |
| `for x in xs:` | `foreach x in xs { ... }` |
| `for i, x in enumerate(xs):` | `foreach (i, x) in xs.withIndex() { ... }` |
| `for i in range(10):` | `foreach i in 0..<10 { ... }` |
| `for k, v in d.items():` | `foreach (k, v) in d { ... }` |
| `None`, `x is None` | `null`, `x == null` |
| `x or default` per un valore mancante | `x ?: default` |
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
| `self.x` | `this.x`, o soltanto `x` |
| `match v: case 1: ...` | `v match { case 1 => ... case _ => ... }` |
| `raise ValueError("no")` | `throw new IllegalArgumentException("no")` |
| `try: ... except IOError as e:` | `try { ... } catch e: IOException { ... }` |
| `with open(p) as f:` | `try (val f = ...) { ... }` |
| `# comment` | `// comment` |

<!-- en: 484d6a1dab -->
## Le operazioni di ogni giorno

| Python | Onion |
|---|---|
| `Path(p).read_text()` | `file(p).text()` |
| `for line in open(p):` | `Files::eachLine(p) { line -> ... }` |
| `csv.DictReader(open(p))` | `file(p).csvRows()` |
| `json.loads(s)` | `Json::parse(s)`, o un record con `shape doc = json` |
| `requests.get(url).text` | `Http::get(url)` |
| `subprocess.run([...])` | `Proc::run("git", "status")` |
| `re.fullmatch(r"(\d+)-(\d+)", s)` | `s match { case re"(\d+)-(\d+)" (a, b) => ... case _ => ... }` |
| `os.environ.get("PORT", "80")` | `Config::getEnv("PORT", "80")` |
| `logging.info(...)` | `Log::info(...)` |
| `argparse` | i parametri di `main`, più sotto |
| `if __name__ == "__main__":` | non serve |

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

Le opzioni, la conversione in `Int` e `--help` derivano dai parametri.

<!-- en: 2de4f2508c -->
## Che cosa ti sorprenderà

**I numeri interi hanno una dimensione.** Un `Int` ha 32 bit e un `Long` 64. Quando superano il limite, ripartono dall'altro estremo. `BigInteger` cresce, come in Python. `7 / 2` fa `3`.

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

**Un errore in un tipo ferma il programma prima che parta**, anche su una riga che verrebbe eseguita di rado:

```onion
def half(n: Int): Int = n / 2
half("ten")
```

**`null` va permesso.** Un valore che può mancare ha un tipo con `?`. Decidi tu che cosa succede in quel caso, altrimenti il programma non si compila:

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

**Una condizione è un `Boolean`.** Scrivi `if xs.isEmpty()`, non `if xs`.

**I thread girano in parallelo.** Non c'è un lock globale, quindi i dati condivisi richiedono attenzione. Vedi il modulo `Concurrent` nella [libreria standard](../reference/stdlib.md).

<!-- en: d0c2a63dd7 -->
## I tuoi strumenti

| Usi | Qui |
|---|---|
| `python` senza file | `onion repl` |
| `pip install x`, `requirements.txt` | `onion add group:name`, `onion.toml` e `onion.lock` |
| Un commento per `uv run` o `pipx` | `//> using dep "group:name:version"` all'inizio di uno script |
| `venv` | Non serve. Ogni progetto indica le proprie librerie |
| PyPI | [Maven Central](https://central.sonatype.com), e `onion search` per le librerie Onion |
| `pytest` | `onion test`. Vedi [Test](testing.md) |
| `black` | `onion fmt`, che cambia solo gli spazi |
| `pdb` | Un debugger per la JVM. Vedi [Debug](debugging.md) |

<!-- en: 9d2d182c91 -->
## Passi successivi

- [Avvio rapido](../getting-started/quick-start.md)
- [Scripting](scripting.md)
- [Shape](shapes.md) - Leggere JSON e log in record, con ogni errore
