<!-- en: 0adba3b5cc -->
# Onion mit einem KI-Agenten

Ein KI-Agent wie Claude Code oder Codex errät Onion aus Java, Scala und Kotlin und liegt dabei falsch. Mit `onion mcp` kann er stattdessen nachfragen: Er prüft Code, schlägt Methoden nach und liest die Dokumentation der Version, die Sie installiert haben.

<!-- en: 8b91556a0a -->
## Einrichten

Installieren Sie Onion in einer neueren Version als 0.170.0 und dann das Plugin für Ihren Agenten:

| Agent | Was zu tun ist |
|---|---|
| Claude Code | `claude plugin marketplace add onion-lang/onion`, dann `claude plugin install onion@onion-lang` |
| Codex | `codex plugin marketplace add onion-lang/onion`, dann `codex plugin add onion@onion-lang` |
| Antigravity | `git clone --depth 1 https://github.com/onion-lang/onion`, dann `agy plugin install ./onion/plugins/onion` |
| Andere | Starten Sie `onion` mit dem Argument `mcp`, über Standardeingabe und Standardausgabe |

Das Plugin bringt mit:

| Bestandteil | Was er tut | Wo |
|---|---|---|
| Skill | Vermittelt die Sprache auf einer Seite, nur wenn der Agent Onion schreibt | Alle drei |
| MCP-Server | Die Werkzeuge weiter unten | Alle drei |
| Prüfung nach jeder Änderung | Führt `onion check` für das Projekt aus und gibt die Fehler an den Agenten weiter, der sie ohne Rückfrage behebt | Claude Code, Codex |
| Sprachserver | Zur Definition springen, Verweise finden | Claude Code |

- **Codex fragt einmal,** ob Sie der Prüfung vertrauen. Ansehen können Sie sie mit `/hooks`.
- **Die Prüfung meldet nichts,** wenn es keine Fehler gibt, und startet nichts für andere Dateien als `.on`.
- **Ohne das Plugin** fügt `claude mcp add onion -- onion mcp` oder `codex mcp add onion -- onion mcp` nur die Werkzeuge hinzu.

Um die Werkzeuge mit allen zu teilen, die an einem Projekt arbeiten, legen Sie in dessen oberstem Verzeichnis eine `.mcp.json` ab und committen Sie sie:

```json
{
  "mcpServers": {
    "onion": { "command": "onion", "args": ["mcp"] }
  }
}
```

`onion` muss im `PATH` liegen. Andernfalls geben Sie den vollständigen Pfad an.

<!-- en: 5e963057cd -->
## Was der Agent bekommt

| Werkzeug | Was er tut |
|---|---|
| `check` | Die Fehler und Warnungen eines Codeausschnitts, von Dateien oder des ganzen Projekts. Führt nichts aus |
| `run` | Führt einen Codeausschnitt, ein Skript oder das Projekt aus; liefert den Exit-Code und die Ausgabe |
| `test` | Führt die Tests des Projekts aus oder die mit einem bestimmten Namen |
| `debug` | Führt es aus und zeigt die Variablen: bei einer Exception, in einer Zeile oder für jede Zeile einer Funktion |
| `members` | Die Methoden eines Typs mit ihren Signaturen, etwa die von `List[Int]` |
| `docs` | Durchsucht diese Dokumentation und liefert die Teile, die antworten. Auch eine Seite oder einen Abschnitt davon |
| `explain` | Was ein Fehlercode bedeutet |

- **Relative Pfade** beginnen in dem Verzeichnis, in dem der Server gestartet wurde.
- **`run`, `test` und `debug` führen Code mit Ihren Rechten aus.** Agenten fragen normalerweise, bevor sie sie aufrufen. `onion mcp --read-only` lässt sie weg.
- **Sie enden von selbst:** nach 60 Sekunden oder nach der Frist, die der Agent angibt, höchstens 10 Minuten. Die Ausgabe wird je Datenstrom bei 30.000 Byte abgeschnitten.
- **`check` lädt unter Umständen** die Bibliotheken **herunter,** die ein Projekt oder eine Zeile `//> using dep` nennt.

<!-- en: 6e2185b66c -->
## Anweisungen für ein Projekt

Agenten lesen zuerst eine Datei wie `AGENTS.md` oder `CLAUDE.md`. Wenige Zeilen genügen:

```markdown
This project is written in Onion. Before writing it, load the onion skill, or read
the page tools/ai-agents, section "The language on one page", with the `docs` tool of the onion MCP server.
After each edit run `onion check`. Before you finish run `onion test`.
When a result is wrong, look at the variables with `onion debug` instead of adding println.
```

<!-- en: 4c4c33ec92 -->
## In ein Programm hineinsehen

Ein Agent kann sich nicht durch einen Debugger klicken. `debug` antwortet stattdessen in einem einzigen Aufruf: Es führt das Programm aus, hält an den genannten Stellen die Variablen fest und läuft weiter.

| Die Frage | Die Argumente |
|---|---|
| Warum wirft es eine Exception? | `{"path": "cart.on"}` |
| Welche Werte liegen hier vor? | `{"path": "cart.on", "at": ["7 if sum > 100"]}` |
| Welche Zeile macht das Ergebnis falsch? | `{"path": "cart.on", "trace": ["total"]}` |
| Warum schlägt dieser Test fehl? | `{"tests": ["empty cart"], "at": ["cart.on:7"]}` |
| Wo hängt es? | `{"path": "cart.on", "timeoutSeconds": 5}` |

Die Kommandozeile bietet dasselbe: [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).

<!-- en: a5489367f7 -->
## Die Sprache auf einer Seite

Dieses Programm läuft so, wie es dasteht. Es zeigt die Teile, die sich am stärksten von Java, Scala und Kotlin unterscheiden.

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
### Häufige Fehler

| Falsch | Onion |
|---|---|
| `if (x > 0) { }`, `switch`, `x ? a : b` | `if x > 0 { }`, `x match { case ... => ... }`, `if x { a } else { b }` |
| `List<String>`, `int`, `String \| null` | `List[String]`, `Int`, `String?` |
| `Files.readText(p)`, `System.out` | `Files::readText(p)`, `System::out` |
| `(String) x`, `x as String.length()` | `(x as String).length()` |
| `x => x * 2` in einem Lambda | `x -> x * 2`; `=>` gehört zu `case` |
| `list.stream().map(f).collect(...)` | `list.map(f)` |
| `"$name"`, `"${name}"` | `"#{name}"` |
| `class A : B`, `implements I` | `class A extends B conforms I` |
| `A(int x) { }` als Konstruktor | `def this(x: Int) { }` |
| `point.x` bei einem Record | `point.x()` |
| `x ?? y` | `x ?: y` |
| `import java.util.*;` | `import { java.util.* }` |

<!-- en: e5c5a1cc5b -->
## Aus einem anderen Agenten prüfen

`onion check --hook` liest als JSON von der Standardeingabe, was der Agent gerade getan hat, und prüft die darin genannten `.on`-Dateien. Gibt es Fehler, schreibt es sie in die Standardfehlerausgabe und endet mit `2`.

| Agent | Das Ereignis, das es liest |
|---|---|
| Claude Code | `{"tool_input": {"file_path": "/work/cart.on"}}` |
| Codex | `{"cwd": "/work", "tool_input": {"command": "*** Update File: cart.on ..."}}` |

<!-- en: e0d1c58e29 -->
## Ohne MCP

Dieselben Antworten liefert die Kommandozeile: [`onion check`](project-cli.md#onion-check) mit `--format json`, [`onion explain`](project-cli.md#onion-explain) und [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).
