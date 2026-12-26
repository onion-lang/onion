<!-- en: 74473a0611 -->
# Onion für Python-Entwickler

Ein Skript ist weiterhin eine Datei und ein Befehl. Der Unterschied: Onion prüft die Typen, bevor die erste Zeile läuft, und es startet auf der JVM.

<!-- en: a9be7a5e78 -->
## Dasselbe Programm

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

Speichern Sie es als `count.on` und starten Sie es mit `onion count.on`.

<!-- en: c473e3f83e -->
## Schreibweise

| Python | Onion |
|---|---|
| `x = 1` | `val x = 1`, oder `var x = 1`, wenn es sich ändert |
| `def add(a, b): return a + b` | `def add(a: Int, b: Int): Int = a + b` |
| Einrückung | `{ ... }`; die Einrückung ist Ihnen überlassen |
| `if a: ... elif b: ... else: ...` | `if a { ... } else if b { ... } else { ... }` |
| `for x in xs:` | `foreach x in xs { ... }` |
| `for i, x in enumerate(xs):` | `foreach (i, x) in xs.withIndex() { ... }` |
| `for i in range(10):` | `foreach i in 0..<10 { ... }` |
| `for k, v in d.items():` | `foreach (k, v) in d { ... }` |
| `None`, `x is None` | `null`, `x == null` |
| `x or default` für einen fehlenden Wert | `x ?: default` |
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
| `self.x` | `this.x`, oder nur `x` |
| `match v: case 1: ...` | `v match { case 1 => ... case _ => ... }` |
| `raise ValueError("no")` | `throw new IllegalArgumentException("no")` |
| `try: ... except IOError as e:` | `try { ... } catch e: IOException { ... }` |
| `with open(p) as f:` | `try (val f = ...) { ... }` |
| `# comment` | `// comment` |

<!-- en: 484d6a1dab -->
## Alltägliche Aufgaben

| Python | Onion |
|---|---|
| `Path(p).read_text()` | `file(p).text()` |
| `for line in open(p):` | `Files::eachLine(p) { line -> ... }` |
| `csv.DictReader(open(p))` | `file(p).csvRows()` |
| `json.loads(s)` | `Json::parse(s)`, oder ein Record mit `shape doc = json` |
| `requests.get(url).text` | `Http::get(url)` |
| `subprocess.run([...])` | `Proc::run("git", "status")` |
| `re.fullmatch(r"(\d+)-(\d+)", s)` | `s match { case re"(\d+)-(\d+)" (a, b) => ... case _ => ... }` |
| `os.environ.get("PORT", "80")` | `Config::getEnv("PORT", "80")` |
| `logging.info(...)` | `Log::info(...)` |
| `argparse` | die Parameter von `main`, siehe unten |
| `if __name__ == "__main__":` | nicht nötig |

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

Die Optionen, die Umwandlung in `Int` und `--help` ergeben sich aus den Parametern.

<!-- en: 2de4f2508c -->
## Was Sie überraschen wird

**Ganze Zahlen haben eine Größe.** Ein `Int` hat 32 Bit, ein `Long` 64. Bei einem Überlauf springen sie ans andere Ende. `BigInteger` wächst wie in Python. `7 / 2` ist `3`.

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

**Ein Typfehler stoppt das Programm, bevor es startet**, auch in einer Zeile, die selten ausgeführt würde:

```onion
def half(n: Int): Int = n / 2
half("ten")
```

**`null` muss erlaubt sein.** Ein Wert, der fehlen kann, hat einen Typ mit `?`. Sie entscheiden, was dann geschieht, sonst kompiliert das Programm nicht:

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

**Eine Bedingung ist ein `Boolean`.** Schreiben Sie `if xs.isEmpty()`, nicht `if xs`.

**Threads laufen parallel.** Es gibt keine globale Sperre, gemeinsame Daten verlangen also Sorgfalt. Siehe das Modul `Concurrent` in der [Standardbibliothek](../reference/stdlib.md).

<!-- en: d0c2a63dd7 -->
## Ihre Werkzeuge

| Sie verwenden | Hier |
|---|---|
| `python` ohne Datei | `onion repl` |
| `pip install x`, `requirements.txt` | `onion add group:name`, `onion.toml` und `onion.lock` |
| Ein Kommentar für `uv run` oder `pipx` | `//> using dep "group:name:version"` am Anfang eines Skripts |
| `venv` | Nicht nötig. Jedes Projekt nennt seine eigenen Bibliotheken |
| PyPI | [Maven Central](https://central.sonatype.com), und `onion search` für Onion-Bibliotheken |
| `pytest` | `onion test`. Siehe [Testen](testing.md) |
| `black` | `onion fmt`, das nur Leerraum ändert |
| `pdb` | Ein JVM-Debugger. Siehe [Debuggen](debugging.md) |

<!-- en: 9d2d182c91 -->
## Nächste Schritte

- [Schnellstart](../getting-started/quick-start.md)
- [Skripte](scripting.md)
- [Shapes](shapes.md) - JSON und Logs in Records lesen, mit jedem Fehler
