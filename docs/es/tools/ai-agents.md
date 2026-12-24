<!-- en: 0adba3b5cc -->
# Onion con un agente de IA

Un agente de IA como Claude Code o Codex adivina cómo es Onion a partir de Java, Scala y Kotlin, y se equivoca. `onion mcp` le permite preguntar: comprueba código, consulta métodos y lee la documentación de la versión que tienes instalada.

<!-- en: 8b91556a0a -->
## Configuración

Instala Onion, en una versión posterior a la 0.170.0, y después el complemento para tu agente:

| Agente | Qué hacer |
|---|---|
| Claude Code | `claude plugin marketplace add onion-lang/onion` y después `claude plugin install onion@onion-lang` |
| Codex | `codex plugin marketplace add onion-lang/onion` y después `codex plugin add onion@onion-lang` |
| Antigravity | `git clone --depth 1 https://github.com/onion-lang/onion` y después `agy plugin install ./onion/plugins/onion` |
| Otros | Inicia `onion` con el argumento `mcp`, por la entrada y la salida estándar |

El complemento aporta:

| Parte | Qué hace | Dónde |
|---|---|---|
| Skill | Enseña el lenguaje en una página, solo cuando el agente escribe Onion | Los tres |
| Servidor MCP | Las herramientas de más abajo | Los tres |
| Comprobación tras cada edición | Ejecuta `onion check` en el proyecto y entrega los errores al agente, que los corrige sin preguntar | Claude Code, Codex |
| Servidor de lenguaje | Ir a la definición, buscar referencias | Claude Code |

- **Codex pregunta una vez** si confías en la comprobación. Puedes verla con `/hooks`.
- **La comprobación no dice nada** cuando no hay errores, y no inicia nada para archivos que no sean `.on`.
- **Sin el complemento,** `claude mcp add onion -- onion mcp` o `codex mcp add onion -- onion mcp` añaden solo las herramientas.

Para compartir las herramientas con todas las personas que trabajan en un proyecto, incluye un `.mcp.json` en su raíz:

```json
{
  "mcpServers": {
    "onion": { "command": "onion", "args": ["mcp"] }
  }
}
```

`onion` debe estar en el `PATH`. Si no lo está, escribe su ruta completa.

<!-- en: 5e963057cd -->
## Qué obtiene el agente

| Herramienta | Qué hace |
|---|---|
| `check` | Los errores y advertencias de un fragmento, de archivos o de todo el proyecto. No ejecuta nada |
| `run` | Ejecuta un fragmento, un script o el proyecto; devuelve el código de salida y la salida |
| `test` | Ejecuta las pruebas del proyecto, o las que tienen un nombre dado |
| `debug` | Lo ejecuta y muestra las variables: en una excepción, en una línea o en cada línea de una función |
| `members` | Los métodos de un tipo con sus firmas, como los de `List[Int]` |
| `docs` | Busca en esta documentación y devuelve las partes que responden. También una página o una de sus secciones |
| `explain` | Qué significa un código de error |

- **Las rutas relativas** parten del directorio en el que se inició el servidor.
- **`run`, `test` y `debug` ejecutan código con tus permisos.** Los agentes suelen preguntar antes de llamarlos. `onion mcp --read-only` los deja fuera.
- **Se detienen solos:** a los 60 segundos, o al llegar al límite que indique el agente, de hasta 10 minutos. La salida se corta a los 30 000 bytes por flujo.
- **`check` puede descargar** las bibliotecas que nombre un proyecto o una línea `//> using dep`.

<!-- en: 6e2185b66c -->
## Instrucciones para un proyecto

Los agentes leen primero un archivo como `AGENTS.md` o `CLAUDE.md`. Bastan unas pocas líneas:

```markdown
This project is written in Onion. Before writing it, load the onion skill, or read
the page tools/ai-agents, section "The language on one page", with the `docs` tool of the onion MCP server.
After each edit run `onion check`. Before you finish run `onion test`.
When a result is wrong, look at the variables with `onion debug` instead of adding println.
```

<!-- en: 4c4c33ec92 -->
## Mirar dentro de un programa

Un agente no puede manejar un depurador a golpe de clic. `debug` responde en una sola llamada: ejecuta el programa, anota las variables donde se le pide y sigue adelante.

| La pregunta | Los argumentos |
|---|---|
| ¿Por qué lanza una excepción? | `{"path": "cart.on"}` |
| ¿Qué valores hay aquí? | `{"path": "cart.on", "at": ["7 if sum > 100"]}` |
| ¿Qué línea estropea el resultado? | `{"path": "cart.on", "trace": ["total"]}` |
| ¿Por qué falla esta prueba? | `{"tests": ["empty cart"], "at": ["cart.on:7"]}` |
| ¿Dónde se queda colgado? | `{"path": "cart.on", "timeoutSeconds": 5}` |

La línea de comandos ofrece lo mismo: [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).

<!-- en: a5489367f7 -->
## El lenguaje en una página

Este programa funciona tal cual. Muestra las partes que más se diferencian de Java, Scala y Kotlin.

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
### Errores frecuentes

| Incorrecto | Onion |
|---|---|
| `if (x > 0) { }`, `switch`, `x ? a : b` | `if x > 0 { }`, `x match { case ... => ... }`, `if x { a } else { b }` |
| `List<String>`, `int`, `String \| null` | `List[String]`, `Int`, `String?` |
| `Files.readText(p)`, `System.out` | `Files::readText(p)`, `System::out` |
| `(String) x`, `x as String.length()` | `(x as String).length()` |
| `x => x * 2` en una lambda | `x -> x * 2`; `=>` es cosa de `case` |
| `list.stream().map(f).collect(...)` | `list.map(f)` |
| `"$name"`, `"${name}"` | `"#{name}"` |
| `class A : B`, `implements I` | `class A extends B conforms I` |
| `A(int x) { }` como constructor | `def this(x: Int) { }` |
| `point.x` en un registro | `point.x()` |
| `x ?? y` | `x ?: y` |
| `import java.util.*;` | `import { java.util.* }` |

<!-- en: e5c5a1cc5b -->
## Comprobar desde otro agente

`onion check --hook` lee lo que el agente acaba de hacer, como JSON en la entrada estándar, y comprueba los archivos `.on` que nombra. Si hay errores, los imprime en la salida de error y termina con `2`.

| Agente | El evento que lee |
|---|---|
| Claude Code | `{"tool_input": {"file_path": "/work/cart.on"}}` |
| Codex | `{"cwd": "/work", "tool_input": {"command": "*** Update File: cart.on ..."}}` |

<!-- en: e0d1c58e29 -->
## Sin MCP

La línea de comandos da las mismas respuestas: [`onion check`](project-cli.md#onion-check) con `--format json`, [`onion explain`](project-cli.md#onion-explain) y [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).
