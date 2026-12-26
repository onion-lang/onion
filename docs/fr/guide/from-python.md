<!-- en: 74473a0611 -->
# Onion pour les programmeurs Python

Un script reste un fichier et une commande. La différence : Onion vérifie les types avant d'exécuter la première ligne, et il démarre sur la JVM.

<!-- en: a9be7a5e78 -->
## Le même programme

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

Enregistrez-le sous `count.on` et lancez-le avec `onion count.on`.

<!-- en: c473e3f83e -->
## Écriture

| Python | Onion |
|---|---|
| `x = 1` | `val x = 1`, ou `var x = 1` si la valeur change |
| `def add(a, b): return a + b` | `def add(a: Int, b: Int): Int = a + b` |
| indentation | `{ ... }` ; l'indentation est libre |
| `if a: ... elif b: ... else: ...` | `if a { ... } else if b { ... } else { ... }` |
| `for x in xs:` | `foreach x in xs { ... }` |
| `for i, x in enumerate(xs):` | `foreach (i, x) in xs.withIndex() { ... }` |
| `for i in range(10):` | `foreach i in 0..<10 { ... }` |
| `for k, v in d.items():` | `foreach (k, v) in d { ... }` |
| `None`, `x is None` | `null`, `x == null` |
| `x or default` pour une valeur absente | `x ?: default` |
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
| `self.x` | `this.x`, ou simplement `x` |
| `match v: case 1: ...` | `v match { case 1 => ... case _ => ... }` |
| `raise ValueError("no")` | `throw new IllegalArgumentException("no")` |
| `try: ... except IOError as e:` | `try { ... } catch e: IOException { ... }` |
| `with open(p) as f:` | `try (val f = ...) { ... }` |
| `# comment` | `// comment` |

<!-- en: 484d6a1dab -->
## Tâches courantes

| Python | Onion |
|---|---|
| `Path(p).read_text()` | `file(p).text()` |
| `for line in open(p):` | `Files::eachLine(p) { line -> ... }` |
| `csv.DictReader(open(p))` | `file(p).csvRows()` |
| `json.loads(s)` | `Json::parse(s)`, ou un enregistrement avec `shape doc = json` |
| `requests.get(url).text` | `Http::get(url)` |
| `subprocess.run([...])` | `Proc::run("git", "status")` |
| `re.fullmatch(r"(\d+)-(\d+)", s)` | `s match { case re"(\d+)-(\d+)" (a, b) => ... case _ => ... }` |
| `os.environ.get("PORT", "80")` | `Config::getEnv("PORT", "80")` |
| `logging.info(...)` | `Log::info(...)` |
| `argparse` | les paramètres de `main`, plus bas |
| `if __name__ == "__main__":` | inutile |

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

Les options, la conversion en `Int` et `--help` viennent des paramètres.

<!-- en: 2de4f2508c -->
## Ce qui vous surprendra

**Les entiers ont une taille.** Un `Int` a 32 bits et un `Long` 64. En cas de dépassement, ils repartent de l'autre extrémité. `BigInteger` grandit, comme en Python. `7 / 2` vaut `3`.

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

**Une erreur de type arrête le programme avant son démarrage**, même sur une ligne rarement exécutée :

```onion
def half(n: Int): Int = n / 2
half("ten")
```

**`null` doit être autorisé.** Une valeur qui peut manquer a un type avec `?`. C'est à vous de décider ce qui se passe alors, sinon le programme ne compile pas :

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

**Une condition est un `Boolean`.** Écrivez `if xs.isEmpty()`, et non `if xs`.

**Les threads s'exécutent en parallèle.** Il n'y a pas de verrou global ; les données partagées demandent donc du soin. Voir le module `Concurrent` de la [bibliothèque standard](../reference/stdlib.md).

<!-- en: d0c2a63dd7 -->
## Vos outils

| Vous utilisez | Ici |
|---|---|
| `python` sans fichier | `onion repl` |
| `pip install x`, `requirements.txt` | `onion add group:name`, `onion.toml` et `onion.lock` |
| Un commentaire pour `uv run` ou `pipx` | `//> using dep "group:name:version"` en tête de script |
| `venv` | Inutile. Chaque projet nomme ses propres bibliothèques |
| PyPI | [Maven Central](https://central.sonatype.com), et `onion search` pour les bibliothèques Onion |
| `pytest` | `onion test`. Voir [Tests](testing.md) |
| `black` | `onion fmt`, qui ne change que les espaces |
| `pdb` | Un débogueur JVM. Voir [Débogage](debugging.md) |

<!-- en: 9d2d182c91 -->
## Étapes suivantes

- [Démarrage rapide](../getting-started/quick-start.md)
- [Scripts](scripting.md)
- [Shapes](shapes.md) - Lire du JSON et des journaux dans des enregistrements, avec toutes les erreurs
