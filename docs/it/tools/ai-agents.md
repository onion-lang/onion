<!-- en: 0adba3b5cc -->
# Onion con un agente AI

Un agente AI come Claude Code o Codex cerca di indovinare Onion partendo da Java, Scala e Kotlin, e sbaglia. `onion mcp` gli permette invece di chiedere: controlla il codice, cerca i metodi e legge la documentazione della versione che hai installato.

<!-- en: 8b91556a0a -->
## Configurarlo

Installa Onion, più recente di 0.170.0, poi il plugin per il tuo agente:

| Agente | Che cosa fare |
|---|---|
| Claude Code | `claude plugin marketplace add onion-lang/onion`, poi `claude plugin install onion@onion-lang` |
| Codex | `codex plugin marketplace add onion-lang/onion`, poi `codex plugin add onion@onion-lang` |
| Antigravity | `git clone --depth 1 https://github.com/onion-lang/onion`, poi `agy plugin install ./onion/plugins/onion` |
| Altri | Avvia `onion` con l'argomento `mcp`, tramite standard input e output |

Il plugin porta:

| Parte | Che cosa fa | Dove |
|---|---|---|
| Skill | Insegna il linguaggio in una pagina, solo quando l'agente scrive Onion | Tutti e tre |
| Server MCP | Gli strumenti qui sotto | Tutti e tre |
| Controllo dopo ogni modifica | Esegue `onion check` sul progetto e passa gli errori all'agente, che li corregge senza chiedere | Claude Code, Codex |
| Server di linguaggio | Vai alla definizione, trova i riferimenti | Claude Code |

- **Codex chiede una volta** se fidarsi del controllo. Guardalo con `/hooks`.
- **Il controllo non dice nulla** quando non ci sono errori, e non avvia nulla per file diversi da `.on`.
- **Senza il plugin,** `claude mcp add onion -- onion mcp` o `codex mcp add onion -- onion mcp` aggiunge solo gli strumenti.

Per condividere gli strumenti con chiunque lavori a un progetto, fai il commit di un `.mcp.json` nella sua directory principale:

```json
{
  "mcpServers": {
    "onion": { "command": "onion", "args": ["mcp"] }
  }
}
```

`onion` deve essere nel `PATH`. Altrimenti scrivine il percorso completo.

<!-- en: 5e963057cd -->
## Che cosa ottiene l'agente

| Strumento | Che cosa fa |
|---|---|
| `check` | Gli errori e gli avvisi di un frammento, di file o dell'intero progetto. Non esegue nulla |
| `run` | Esegue un frammento, uno script o il progetto; restituisce il codice di uscita e l'output |
| `test` | Esegue i test del progetto, o quelli con un certo nome |
| `debug` | Lo esegue e mostra le variabili: a un'eccezione, a una riga o per ogni riga di una funzione |
| `members` | I metodi di un tipo con le loro firme, come quelli di `List[Int]` |
| `docs` | Cerca in questa documentazione e restituisce le parti che rispondono. Anche una pagina, o una sua sezione |
| `explain` | Che cosa significa un codice di errore |

- **I percorsi relativi** partono dalla directory in cui è stato avviato il server.
- **`run`, `test` e `debug` eseguono codice con i tuoi permessi.** Di norma gli agenti chiedono prima di chiamarli. `onion mcp --read-only` li esclude.
- **Si fermano da soli:** dopo 60 secondi, o al limite indicato dall'agente, fino a 10 minuti. L'output viene troncato a 30.000 byte per ogni flusso.
- **`check` può scaricare** le librerie nominate da un progetto o da una riga `//> using dep`.

<!-- en: 6e2185b66c -->
## Istruzioni per un progetto

Gli agenti leggono per primo un file come `AGENTS.md` o `CLAUDE.md`. Bastano poche righe:

```markdown
This project is written in Onion. Before writing it, load the onion skill, or read
the page tools/ai-agents, section "The language on one page", with the `docs` tool of the onion MCP server.
After each edit run `onion check`. Before you finish run `onion test`.
When a result is wrong, look at the variables with `onion debug` instead of adding println.
```

<!-- en: 4c4c33ec92 -->
## Guardare dentro un programma

Un agente non può fare clic in un debugger. `debug` risponde invece in una sola chiamata: esegue il programma, annota le variabili dove gli viene detto e prosegue.

| La domanda | Gli argomenti |
|---|---|
| Perché lancia un'eccezione? | `{"path": "cart.on"}` |
| Quali sono i valori qui? | `{"path": "cart.on", "at": ["7 if sum > 100"]}` |
| Quale riga rende sbagliato il risultato? | `{"path": "cart.on", "trace": ["total"]}` |
| Perché questo test fallisce? | `{"tests": ["empty cart"], "at": ["cart.on:7"]}` |
| Dove si blocca? | `{"path": "cart.on", "timeoutSeconds": 5}` |

La riga di comando offre lo stesso: [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).

<!-- en: a5489367f7 -->
## Il linguaggio in una pagina

Questo programma si esegue così com'è. Mostra le parti che più differiscono da Java, Scala e Kotlin.

```onion
import {
  java.time.LocalDate
  java.util.concurrent.ConcurrentHashMap as Table
}

// Values. Types are inferred; `var` can change.
val name: String = "Onion"
var count = 0
val big = 42L
val maybe: String? = System::getenv("HOME")       // `?`: may be null
val home = maybe ?: "/tmp"                        // a default instead of null
val length = maybe?.length()                      // null when maybe is null
println("#{name} has #{count + 1} user in #{home}, #{length}")

// Control flow: no parentheses around the condition. `if` and `match` are also expressions.
val size = if big > 10L { "large" } else if big > 5L { "medium" } else { "small" }
foreach i in 1..3 { count += i }
for var i: Int = 0; i < 3; i++ { if i == 1 { continue } }
while count > 0 { count -= 1 }

// Collections. A List and a Map read and write with [].
val xs = [3, 1, 2]
val ages = ["ann": 31, "bob": 25]
val none: Map[String, Int] = [:]
println(xs[0] + xs.size)
println(xs.map { x -> x * 2 }.filter { x -> x > 2 }.sorted())
foreach (person, age) in ages { println(person + " " + age) }
val table = new Table[String, Int]()

// Functions. The last expression is returned only from an expression body and a lambda.
def add(a: Int, b: Int = 1): Int = a + b
def sign(n: Int): String {
  if n < 0 { return "-" }
  return "+"
}
val twice: Int -> Int = x -> x * 2
println(add(b = 5, a = twice(2)) + sign(-1))

// Types. A member section starts with `public:` or `private:`; before it, members are private.
interface Greeter { def greet(who: String): String }
class Polite(val prefix: String) conforms Greeter {
  var used: Int = 0
public:
  def greet(who: String): String {
    used += 1
    return prefix + ", " + who
  }
  static def standard(): Polite = new Polite("Hello")
}
println(Polite::standard().greet("Ann"))

// Records have accessor methods. An enum with `case`s is a closed set of records.
record Point(x: Int, y: Int)
println(new Point(1, 2).copy(y = 9).y())
enum Shape {
  case Circle(radius: Double)
  case Square(side: Double)
}
def area(s: Shape): Double = s match {
  case Circle(r) => 3.14 * r * r
  case q: Square => q.side() * q.side()
}
def word(n: Int): String = n match {
  case 1 | 2 => "few"
  case _ => "many"
}
def kind(v: Object?): String = v match {
  case s: String if s.isEmpty() => "empty"
  case s: String => s
  case _ => "other"
}
println(area(new Circle(1.0)) + kind("text") + word(2))

// Errors.
try {
  println(Integer::parseInt("x"))
} catch e: NumberFormatException {
  println("not a number: " + e.getMessage())
} finally { println(LocalDate::of(2026, 1, 2)) }

// JSON, read into a typed value.
record User(name: String, tags: List[String]) { shape doc = json }
User::doc().parse("{\"name\": \"ann\", \"tags\": [\"a\"]}") match {
  case ok: Outcome.Ok => println(ok.value().name())
  case bad: Outcome.Bad => println(bad.defects())
}

// Files. The other modules are listed in reference/stdlib.
if Files::exists("data.csv") { println(file"data.csv".csvRows()) }
```

<!-- en: 24b4f64f7a -->
### Errori comuni

| Sbagliato | Onion |
|---|---|
| `if (x > 0) { }`, `switch`, `x ? a : b` | `if x > 0 { }`, `x match { case ... => ... }`, `if x { a } else { b }` |
| `List<String>`, `int`, `String \| null` | `List[String]`, `Int`, `String?` |
| `Files.readText(p)`, `System.out` | `Files::readText(p)`, `System::out` |
| `(String) x`, `x as String.length()` | `(x as String).length()` |
| `x => x * 2` in una lambda | `x -> x * 2`; `=>` appartiene a `case` |
| `list.stream().map(f).collect(...)` | `list.map(f)` |
| `"$name"`, `"${name}"` | `"#{name}"` |
| `class A : B`, `implements I` | `class A extends B conforms I` |
| `A(int x) { }` come costruttore | `def this(x: Int) { }` |
| `point.x` su un record | `point.x()` |
| `x ?? y` | `x ?: y` |
| `import java.util.*;` | `import { java.util.* }` |

<!-- en: e5c5a1cc5b -->
## Controllare da un altro agente

`onion check --hook` legge ciò che l'agente ha appena fatto, come JSON sullo standard input, e controlla i file `.on` che nomina. Se ci sono errori, li stampa sullo standard error ed esce con `2`.

| Agente | L'evento che legge |
|---|---|
| Claude Code | `{"tool_input": {"file_path": "/work/cart.on"}}` |
| Codex | `{"cwd": "/work", "tool_input": {"command": "*** Update File: cart.on ..."}}` |

<!-- en: e0d1c58e29 -->
## Senza MCP

Le stesse risposte arrivano dalla riga di comando: [`onion check`](project-cli.md#onion-check) con `--format json`, [`onion explain`](project-cli.md#onion-explain) e [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).
