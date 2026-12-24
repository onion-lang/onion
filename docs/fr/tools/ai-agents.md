<!-- en: 0adba3b5cc -->
# Onion avec un agent IA

Un agent IA comme Claude Code ou Codex devine Onion d'après Java, Scala et Kotlin, et se trompe. `onion mcp` lui permet de demander : il vérifie du code, recherche des méthodes et lit la documentation de la version que vous avez installée.

<!-- en: 8b91556a0a -->
## Mise en place

Installez Onion, dans une version postérieure à la 0.170.0, puis l'extension de votre agent :

| Agent | Que faire |
|---|---|
| Claude Code | `claude plugin marketplace add onion-lang/onion`, puis `claude plugin install onion@onion-lang` |
| Codex | `codex plugin marketplace add onion-lang/onion`, puis `codex plugin add onion@onion-lang` |
| Antigravity | `git clone --depth 1 https://github.com/onion-lang/onion`, puis `agy plugin install ./onion/plugins/onion` |
| Autres | Lancez `onion` avec l'argument `mcp`, sur l'entrée et la sortie standard |

L'extension apporte :

| Élément | Ce qu'il fait | Où |
|---|---|---|
| Skill | Enseigne le langage en une page, seulement quand l'agent écrit de l'Onion | Les trois |
| Serveur MCP | Les outils ci-dessous | Les trois |
| Vérification après chaque modification | Lance `onion check` sur le projet et transmet les erreurs à l'agent, qui les corrige sans demander | Claude Code, Codex |
| Serveur de langage | Aller à la définition, trouver les références | Claude Code |

- **Codex demande une fois** si vous faites confiance à la vérification. Consultez-la avec `/hooks`.
- **La vérification ne dit rien** quand il n'y a pas d'erreur, et ne lance rien pour les fichiers autres que `.on`.
- **Sans l'extension,** `claude mcp add onion -- onion mcp` ou `codex mcp add onion -- onion mcp` ajoute les outils seuls.

Pour partager les outils avec tous ceux qui travaillent sur un projet, versionnez un fichier `.mcp.json` à sa racine :

```json
{
  "mcpServers": {
    "onion": { "command": "onion", "args": ["mcp"] }
  }
}
```

`onion` doit être dans le `PATH`. Sinon, écrivez son chemin complet.

<!-- en: 5e963057cd -->
## Ce que l'agent obtient

| Outil | Ce qu'il fait |
|---|---|
| `check` | Les erreurs et avertissements d'un extrait, de fichiers ou de tout le projet. N'exécute rien |
| `run` | Exécute un extrait, un script ou le projet ; renvoie le code de sortie et la sortie |
| `test` | Exécute les tests du projet, ou ceux qui portent un nom donné |
| `debug` | L'exécute et montre les variables : lors d'une exception, à une ligne ou à chaque ligne d'une fonction |
| `members` | Les méthodes d'un type avec leurs signatures, comme celles de `List[Int]` |
| `docs` | Cherche dans cette documentation et renvoie les passages qui répondent. Aussi une page, ou une de ses sections |
| `explain` | Ce que signifie un code d'erreur |

- **Les chemins relatifs** partent du répertoire où le serveur a été lancé.
- **`run`, `test` et `debug` exécutent du code avec vos droits.** Les agents demandent normalement avant de les appeler. `onion mcp --read-only` les laisse de côté.
- **Ils s'arrêtent d'eux-mêmes :** après 60 secondes, ou à la limite donnée par l'agent, jusqu'à 10 minutes. La sortie est coupée à 30 000 octets par flux.
- **`check` peut télécharger** les bibliothèques que nomme un projet ou une ligne `//> using dep`.

<!-- en: 6e2185b66c -->
## Instructions pour un projet

Les agents lisent d'abord un fichier comme `AGENTS.md` ou `CLAUDE.md`. Quelques lignes suffisent :

```markdown
This project is written in Onion. Before writing it, load the onion skill, or read
the page tools/ai-agents, section "The language on one page", with the `docs` tool of the onion MCP server.
After each edit run `onion check`. Before you finish run `onion test`.
When a result is wrong, look at the variables with `onion debug` instead of adding println.
```

<!-- en: 4c4c33ec92 -->
## Regarder à l'intérieur d'un programme

Un agent ne peut pas cliquer dans un débogueur. `debug` répond en un seul appel : il exécute le programme, note les variables là où on le lui demande et continue.

| La question | Les arguments |
|---|---|
| Pourquoi lève-t-il une exception ? | `{"path": "cart.on"}` |
| Quelles sont les valeurs ici ? | `{"path": "cart.on", "at": ["7 if sum > 100"]}` |
| Quelle ligne fausse le résultat ? | `{"path": "cart.on", "trace": ["total"]}` |
| Pourquoi ce test échoue-t-il ? | `{"tests": ["empty cart"], "at": ["cart.on:7"]}` |
| Où reste-t-il bloqué ? | `{"path": "cart.on", "timeoutSeconds": 5}` |

La ligne de commande offre la même chose : [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).

<!-- en: a5489367f7 -->
## Le langage en une page

Ce programme fonctionne tel quel. Il montre ce qui diffère le plus de Java, Scala et Kotlin.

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
### Erreurs fréquentes

| Incorrect | Onion |
|---|---|
| `if (x > 0) { }`, `switch`, `x ? a : b` | `if x > 0 { }`, `x match { case ... => ... }`, `if x { a } else { b }` |
| `List<String>`, `int`, `String \| null` | `List[String]`, `Int`, `String?` |
| `Files.readText(p)`, `System.out` | `Files::readText(p)`, `System::out` |
| `(String) x`, `x as String.length()` | `(x as String).length()` |
| `x => x * 2` dans une lambda | `x -> x * 2` ; `=>` est réservé à `case` |
| `list.stream().map(f).collect(...)` | `list.map(f)` |
| `"$name"`, `"${name}"` | `"#{name}"` |
| `class A : B`, `implements I` | `class A extends B conforms I` |
| `A(int x) { }` comme constructeur | `def this(x: Int) { }` |
| `point.x` sur un enregistrement | `point.x()` |
| `x ?? y` | `x ?: y` |
| `import java.util.*;` | `import { java.util.* }` |

<!-- en: e5c5a1cc5b -->
## Vérifier depuis un autre agent

`onion check --hook` lit ce que l'agent vient de faire, en JSON sur l'entrée standard, et vérifie les fichiers `.on` qui y sont nommés. En cas d'erreurs, il les affiche sur la sortie d'erreur et quitte avec `2`.

| Agent | L'événement qu'il lit |
|---|---|
| Claude Code | `{"tool_input": {"file_path": "/work/cart.on"}}` |
| Codex | `{"cwd": "/work", "tool_input": {"command": "*** Update File: cart.on ..."}}` |

<!-- en: e0d1c58e29 -->
## Sans MCP

La ligne de commande donne les mêmes réponses : [`onion check`](project-cli.md#onion-check) avec `--format json`, [`onion explain`](project-cli.md#onion-explain) et [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).
