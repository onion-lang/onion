<!-- en: fa95b38a87 -->
# Shapes

Un **shape** describe cómo se corresponden un texto y un valor con tipo. Se declara una vez; el análisis, la escritura y la información sobre los fallos salen de esa única descripción.

<!-- en: 18daa864af -->
## ¿`from re"…"` o `shape`? {#from-re-or-shape}

Ambos derivan de una expresión regular un analizador para un registro. Se diferencian en lo que te da un fallo.

| Necesitas | Escribe |
|---|---|
| un valor o `null`; saltarte las líneas malas | `record R(...) from re"…"` → `R::parse`, `R::parseAll` |
| el motivo por el que falló una línea, o escribirla de vuelta con `print` | `record R(...) { shape name = re"…" }` → `R::name()` |
| varios formatos para un registro | varias cláusulas `shape` (`from` puede ir junto a ellas) |

En resumen: `from` cuando solo te importan las coincidencias; `shape` cuando también te importa el resto.

<!-- en: a750fa35e5 -->
## ¿`derive!(Json, Yaml)` o `shape doc = json`? {#derive-or-json-shape}

Ambos convierten un registro en JSON y viceversa. Se diferencian en el alcance y en lo que te da un fallo.

|  | `derive!(Json, Yaml)` | `shape doc = json` |
|---|---|---|
| Componentes | escalares, fechas, enums, `T?` | escalares, fechas, enums, `T?`, `List`, `Map`, registros anidados |
| Fallo | `null` | `Outcome` con todos los defectos y su ruta |
| Formatos | JSON y YAML | JSON; también `= yaml`, `= toml` |
| Llamada | `u.toJson()`, `User::fromJson(s)` | `Doc::doc().print(d)`, `Doc::doc().parse(s)` |
| Extras | `toMap` / `fromMap` | `jsonSchema()`, leyes |

- **`derive!(Json, Yaml)`:** un registro plano, quieres la llamada de una línea o necesitas YAML.
- **`shape doc = json`:** el registro tiene listas o registros anidados, debes decir *por qué* falló una entrada o necesitas un JSON Schema.

<!-- en: 8a2247b95e -->
## El problema que resuelve

Leer una línea de registro en un `record` siempre ha sido posible:

```onion
record Access(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val rows = Access::parseAll(logText)
```

Ejecútalo sobre mil líneas con cinco dañadas y obtienes 995 filas. Las otras cinco han desaparecido: ni contadas ni comunicadas, e imposibles de distinguir de un archivo que solo tuvo 995 líneas. `Access::parse` sobre una de ellas devuelve `null`, que es también lo que devuelve para una línea que no es en absoluto una entrada del registro de accesos.

<!-- en: f7052a78f6 -->
## Declarar un shape

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}
```

`shape name = ...` da un nombre a esa frontera, así que un registro puede llevar tantos como necesite:

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
  shape tabbed = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
  shape doc    = json
}
```

`shape` es una palabra clave contextual: se puede seguir usando como identificador normal.

<!-- en: fadba0313c -->
## Lectura

`parse` devuelve un `Outcome`: un valor, o **todos** los motivos por los que no lo hay.

```onion
val o = Access::common().parse(line)
if o.isOk() { println(o.get().path()) }
else        { println(o.describe()) }
```

Un defecto sabe de dónde viene y qué se esperaba:

```onion
Access::common().parse("10.0.0.1 GET")
// ip: ... no. The whole line did not match:
//   expected "match of /(\S+) (\w+) (\S+) (\d+)/", found "10.0.0.1 GET"

Access::common().parse("10.0.0.1 GET /x 99999999999")
//   status: expected Int, found 99999999999      <- a broken field, not a non-match
```

Esa distinción es la que `from re"..."` no puede expresar: devuelve `null` en ambos casos.

<!-- en: 01a9d23661 -->
## Leer muchas líneas

```onion
val each = Access::common().eachLine(logText)

val rows    = Outcome::values(each)     // the 995 that read
val defects = Outcome::defects(each)    // the 5 that did not, with line numbers

foreach d: Defect in defects {
  println("line " + d.origin().line() + ": " + d.expected())
}
```

Usa `lines()` cuando un resultado parcial no tenga sentido: es todo o nada, y comunica juntos los defectos de todas las líneas malas.

<!-- en: 8c2aa9eb3d -->
## Escritura

Un shape escribe además de analizar, y ambas cosas concuerdan:

```onion
val s = Access::common()
s.parse(s.print(row)).get() == row     // true
```

No todos los patrones pueden escribir. `\s+` como separador no tiene una única forma escrita (¿cuántos espacios?), así que ese shape es de solo lectura y lo dice:

```onion
record Pt(x: Int, y: Int) {
  shape loose = re"(-?\d+)\s+(-?\d+)"
}

Pt::loose().canPrint()     // false
```

Es una pregunta que puedes hacer, no un método que falta sin avisar.

Algunos shapes pueden escribir y aun así rechazan un valor concreto cuando escribirlo rompería la ida y vuelta. `lines()` y `sepBy(separator)` unen el texto de cada elemento con un delimitador (un salto de línea o el separador) para que, al releer, un límite real se distinga del contenido de un elemento. Si el texto de un elemento ya contiene ese delimitador, la unión crearía sin avisar un elemento falso. En lugar de escribir algo incorrecto, ambos lanzan `IllegalArgumentException` e indican el índice del elemento:

```onion
val intList: Shape[List[Int]] = intShape.sepBy(",")
intList.print(evilInts)   // throws: element at index 1 contains the separator, ...
```

`shape name = config` tiene la misma protección un nivel más arriba: una línea `key = value` llega hasta el final de la línea, así que tampoco se puede representar un valor cuyo texto contenga un salto de línea. `print` y `printLossless` lanzan una excepción que nombra el campo en lugar de introducir una entrada falsa.

<!-- en: a0f46e4061 -->
## Documentos

Si nombras un formato en lugar de un patrón, se lee un documento estructurado con los nombres de los componentes como claves:

```onion
record Person(name: String, age: Int) {
  shape doc = json
}

Person::doc().parse("{\"age\": 30}")
//   name: expected String, found absent
```

Los formatos admitidos son `json`, `yaml`, `toml` y `config`. Un nombre desconocido es un error de compilación (E0076).

<!-- en: d1e2b8041e -->
### Listas, registros anidados y claves ausentes

Un shape `json`, `yaml` o `toml` lee estructura, no solo escalares. Además de los tipos escalares, sus componentes pueden ser:

- `List[S]` de un escalar `S`: un array JSON de ese escalar
- `R`, un registro que declara su propio shape json, yaml o toml: un objeto anidado
- `List[R]` de un registro así: un array de objetos
- una enumeración con `case` que declara un shape json: [uno de varios objetos](#one-of-several)
- un enum sin `case`: el nombre de una constante
- un valor de `java.time`, `BigDecimal`, `BigInteger`, `UUID` o `URI`: [véase más abajo](#dates-money-and-enums)
- `Map[String, T]` de cualquiera de ellos: un objeto con claves cualesquiera
- `T?` de cualquiera de ellos: la clave puede faltar o ser `null`, y entonces el componente es `null`

```onion
record Action(owner: String, task: String) {
  shape doc = json
}

record Summary(title: String, decisions: List[String], actions: List[Action], lead: Action?) {
  shape doc = json
public:
  static def nested(): Boolean
    ensures result
  {
    val v = new Summary("sync", ["ship"], [new Action("sato", "review")], null)
    return Summary::doc().parse(Summary::doc().print(v)).get() == v
  }
}
```

Un registro anidado se lee mediante su **primer** shape json en orden de declaración, o mediante su primer shape yaml o toml si no tiene ninguno json. El registro se puede declarar en cualquier sitio e incluso contenerse a sí mismo (`record Node(name: String, kids: List[Node])`).

Los fallos se siguen acumulando, y cada uno da la ruta completa del lugar donde ocurrió. Un elemento malo nunca oculta a sus hermanos:

```onion
Summary::doc().parse("{\"title\": \"t\", \"decisions\": [\"a\", 3], \"actions\": [{\"owner\": \"o\"}, 5]}")
//   decisions[1]: expected String, found 3
//   actions[0].task: expected String, found absent
//   actions[1]: expected object, found 5
```

Un shape `yaml` lee del mismo modo un flujo de trabajo o un archivo compose, uno `toml` un `Cargo.toml`, y cada defecto indica la línea:

```onion
record Step(name: String?, uses: String?, run: String?) { shape doc = yaml }
record Job(steps: List[Step]) { shape doc = yaml }

val job = Job::doc().parse(Files::readText("job.yaml"))
job.defects().forEach { d -> println(d) }
// <input>:4: steps[1].run: expected String, found 5
```

<!-- en: 65ae96a76b -->
### Fechas, dinero y enums

Estos tipos no necesitan un shape propio:

```onion
import {
  java.math.BigDecimal
  java.time.LocalDate
}

enum State { DRAFT, SENT, PAID }

record Invoice(number: String, due: LocalDate, state: State, amounts: Map[String, BigDecimal]) {
  shape doc = json
}

val text = """{"number": "A-1", "due": "2026-01-31", "state": "SENT", "amounts": {"JPY": 1200, "USD": 19.99}}"""
val invoice = Invoice::doc().parse(text).get()
println(invoice.due().plusDays(30L))       // 2026-03-02
println(invoice.amounts()["USD"])          // 19.99

Invoice::doc().parse(text.replace("SENT", "sent")).defects().forEach { d -> println(d) }
// <input>:1: state: expected "DRAFT" or "SENT" or "PAID", found "sent"
```

| Componente | En el documento |
|---|---|
| `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime`, `Instant` | texto ISO 8601; en TOML, una fecha propia del formato |
| `Duration` | `1h30m`, `2d 4h`, `1.5s`, `250ms`, o texto ISO 8601 como `PT1H30M`. Se escribe en ISO 8601 |
| `BigDecimal`, `BigInteger` | un número, leído con todas sus cifras; también se lee un texto que contenga un número |
| un enum | el nombre exacto de la constante |
| `UUID`, `URI` | texto |

<!-- en: 5c7ade45af -->
### Valores por defecto

El valor por defecto de un componente se usa cuando falta su clave en un documento `json`, `yaml`, `toml` o `config`:

```onion
record Service(host: String, port: Int = 8080, note: String? = "none") {
  shape doc = json
}

println(Service::doc().parse("{\"host\": \"a\"}").get())
println(Service::doc().parse("{\"host\": \"a\", \"note\": null}").get())
// Service(host=a, port=8080, note=none)
// Service(host=a, port=8080, note=null)
```

- Una clave presente se lee como siempre. Un valor incorrecto es un defecto y no recurre al valor por defecto.
- Un `null` explícito se conserva en un `T?`. En cualquier otro componente es un defecto.
- Un valor por defecto puede leer un componente anterior: `record Span(from: Int, to: Int = from + 1)`.
- `print` escribe todos los componentes. `parseLossless` y `printLossless` de un shape `config` no añaden ninguna línea por un valor por defecto usado. Un shape `config` no puede escribir `null` en un componente con valor por defecto, y lanza `IllegalArgumentException`.
- Los shapes de expresión regular y `derive!` no usan los valores por defecto.

<!-- en: c64a14effd -->
### Qué lee cada formato

Solo `json`, `yaml` y `toml` leen listas, mapas y registros anidados. Un shape de expresión regular o `config` lee un valor por componente: un escalar, una fecha, un enum, un `BigDecimal`, un `UUID`:

```onion
import { java.time.Instant }

enum Level { INFO, WARN, ERROR }
record Line(at: Instant, level: Level, text: String) from re"(\S+) (\w+) (.*)"

val line = Line::parse("2026-12-24T10:00:00Z WARN disk is full")
println(line?.level())                                        // WARN
println(Line::parse("2026-12-24T10:00:00Z LOUD disk"))        // null: no such Level
```

Como todos los shapes de un registro leen los mismos componentes, un registro que los mezcla tiene el mismo límite. E0061 nombra la cláusula que no puede leer el componente.

Un shape de expresión regular o `config` sí acepta `T?`, igual que los demás: una clave ausente, o un grupo de captura que no participó en la coincidencia, se lee como `null` y no como el valor sustituto no nulo que recibe un componente no anulable que falta (`""` para un `String`). `derive!(Json, Yaml)` también acepta `T?`: una clave ausente o un null de JSON se lee como `null`, y un componente `null` se escribe como un `null` real de JSON/YAML, sin omitir la clave. En ambos casos, una clave presente con el tipo incorrecto hace fallar todo el registro.

<!-- en: c74b8c01ce -->
### Uno de varios {#one-of-several}

Una enumeración con `case` lee un objeto que es de una entre varias clases. La clave `type` dice cuál:

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Left(number: Int)
  case Closed
}

Event::doc().parse(text) match {
  case Outcome.Ok(Renamed(title)) => println("now " + title)
  case Outcome.Ok(event) => println("something else: " + event)
  case Outcome.Bad(defects) => foreach d in defects { println(d) }
}
```

| Valor | Texto |
|---|---|
| `new Renamed("Plan")` | `{"type":"Renamed","title":"Plan"}` |
| `new Closed()` | `{"type":"Closed"}` |

- La cláusula va antes del primer `case`.
- Un `type` desconocido o ausente es un defecto en `type` que enumera los casos.
- El JSON Schema es un `anyOf`, y el tipo de TypeScript es una unión.

<!-- en: d62ad7f053 -->
### Un JSON Schema para salida estructurada

Un shape json puede describir los documentos que lee como un JSON Schema, la forma que acepta el modo de salida estructurada de un LLM. Así el registro es la única descripción de la respuesta, en lugar de un registro más un esquema escrito a mano que hay que mantener sincronizado:

```onion
Summary::doc().jsonSchema()
// {"type":"object",
//  "properties":{"title":{"type":"string"},
//                "decisions":{"type":"array","items":{"type":"string"}},
//                "actions":{"type":"array","items":{"type":"object", ... }},
//                "lead":{"anyOf":[{"type":"object", ... },{"type":"null"}]}},
//  "required":["title","decisions","actions"],
//  "additionalProperties":false}
```

Todos los objetos son cerrados (`additionalProperties: false`) y exigen todos los componentes no anulables sin valor por defecto; uno anulable admite `null`. Los enteros pasan a ser `integer`, y `Double`/`Float`, `number`. El esquema es texto JSON; `Json::parse` lo convierte en un mapa para incluirlo en el cuerpo de una petición.

`hasJsonSchema()` responde si un shape puede hacerlo. Solo puede un shape json; el `jsonSchema()` de los demás lanza una excepción en lugar de describir documentos que no lee.

`describe(component, text)` añade una `"description"` a un componente, para las indicaciones por campo que lleva un esquema escrito a mano. La calidad de la salida estructurada depende de ella, y no hace falta cambiar el lenguaje:

```onion
val schema = Summary::doc()
  .describe("title", "a one-line summary of the decision")
  .describe("risk", "1 (low) to 5 (high)")
  .jsonSchema()
```

Devuelve un shape nuevo; el análisis y la escritura no cambian, y las llamadas se encadenan. Lanza `UnsupportedOperationException` donde `jsonSchema()` fallaría, e `IllegalArgumentException` para un nombre de componente que el shape no tiene.

<!-- en: 05c294239e -->
## Archivos y URL

```onion
val one  = file"person.json".read(Person::doc())
val many = file"access.log".eachLine(Access::common())
val api  = http"https://example.com/p".read(Person::doc())
```

Todo defecto lleva la ruta o la URL, así que un fallo dice *qué* recurso fue. Un archivo ilegible también es un defecto y no una excepción: leer algo que puede no estar es lo normal en una frontera.

El método es `read` y no `as`, porque `as` es la palabra clave de conversión.

<!-- en: c690ea02eb -->
## Shapes sin pérdida: L1 y L2

Todo shape que escribe garantiza **L1**, la ley de ida y vuelta: `parse(print(v)) == Ok(v)`. La ley inversa, **L2**, `print(parse(t)) == t`, es falsa en general, por razones corrientes: `"007"` es un `Int` perfectamente válido que se escribe como `"7"`, y dos documentos que solo difieren en los espacios se analizan igual. Un shape que también cumple L2 es **sin pérdida**, y sobre esa propiedad se construye el editar y volver a escribir.

`shape name = config` es el primer shape sin pérdida: un documento `key = value` con comentarios. `parseLossless` devuelve el valor junto con un `Residue`, todo lo que el shape no consumió: comentarios, líneas en blanco, orden de las claves, espaciado, claves desconocidas y la forma original de cada valor. `printLossless` vuelve a unir ambos:

```onion
record Server(host: String, port: Int, debug: Boolean) {
  shape cfg = config
public:
  static def l2(): Boolean
    ensures result
  {
    val t = "# prod\nhost = h\nport = 007\ndebug = true\n"
    val r = Server::cfg().parseLossless(t).get()
    return Server::cfg().printLossless(r.value(), r.residue()) == t
  }
}
```

Lo importante es el predicado `ensures result`: L2 no es un comentario, se comprueba automáticamente al compilar, y un shape que dejara de cumplirla dejaría de compilar. La edición usa la misma pareja: al cambiar un componente solo se vuelve a escribir el hueco de su valor; un componente *sin cambios* conserva su forma original, así que `007` sigue siendo `007` salvo que el programa cambie realmente el puerto.

La ausencia de pérdida es una afirmación, no algo que se dé por supuesto: `isLossless()` responde con honestidad, un shape con pérdida rechaza `parseLossless` en lugar de fingir con un residuo vacío, y un residuo solo lo acepta el shape que lo produjo.

Un valor `String` en un archivo de configuración sigue una sola regla: el texto entre comillas dobles se toma literalmente y a todo lo demás se le quitan los espacios de los extremos. `print` pone comillas solo cuando hacen falta (si hay espacios en los extremos, si empieza por `"` o si contiene ` #`), así que una ida y vuelta L1 nunca pierde un espacio:

| En el archivo | Se lee como |
|---|---|
| `name = "Alice"` | `Alice` |
| `name =   Alice  ` | `Alice` |
| `name = "  Alice  "` | `  Alice  ` |
| `name = Alice   # admin` | `Alice` |
| `name = "A #1"  # admin` | `A #1` |
| `name = a#b` | `a#b` |

Un espacio seguido de `#` inicia un comentario al final de la línea, en cualquier componente. Pon comillas a un valor que necesite ` #`. Una edición con `printLossless` conserva el comentario de la línea.

Dentro de las comillas, `\"` es una comilla y `\\` una barra invertida; cualquier otra barra invertida queda como está. Un valor entre comillas sin `"` de cierre, o con una `"` suelta dentro, es un `Defect` en su línea.

<!-- en: 3c7a3189b5 -->
### Editar un archivo a través de la lente

`Lossless` es una lente: `edit` centra el cambio en el valor y `render` recompone el texto a partir del residuo. Con `file"..."`, que lee byte por byte con fidelidad, «cambiar una clave de la configuración sin destrozarla», la tarea que todo editor de configuración improvisado hace mal, son tres líneas; y dentro de una `tool`, la escritura es un efecto declarado y comprobado:

```onion
val lens = file(path).readLossless(Server::cfg()).get()
val out  = lens.edit { v -> v.copy(port = 9090) }.render()
Files::writeText(path, out)
```

Después, `diff` muestra exactamente una línea cambiada. La demostración (`run/ConfigEditDemo.on`) lo ejecuta como tool, así que `--plan` muestra la lectura y la escritura antes de que ocurra nada.

<!-- en: 6023207c41 -->
## Comprobar un shape al compilar

Una `static def` que devuelve `Boolean` y declara `ensures result` se ejecuta al compilar, así que la propiedad de ida y vuelta se puede comprobar automáticamente. Con parámetros, se comprueba por muestreo:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

Un predicado con un parámetro de un tipo que no se puede muestrear es un error (E0113), no una omisión silenciosa: una comprobación que no se ejecuta no debe parecer una que pasó.

<!-- en: 13975a5aed -->
## Escribir tu propio shape

Las derivaciones incluidas (`re""`, `json`, `yaml`, `toml`, `config`) son a propósito un conjunto cerrado, y sus leyes vienen con ellas. Para un formato que el compilador no conoce (registros de ancho fijo, tramas binarias, un protocolo propio), implementa `onion.Shape[T]` directamente:

```onion
class FixedWidth conforms Shape[Person] {
public:
  def this {}
  def parse(text: String, origin: Origin): Outcome[Person] { ... }
  def canPrint(): Boolean = true
  def print(v: Person): String { ... }
  def describe(): String = "fixed-width Person"
}

def fixedWidthL1(): Boolean
  ensures result
{
  val s = new FixedWidth()
  val v = new Person("KOTA", 42)
  return s.parse(s.print(v)).get() == v
}
```

Los combinadores `eachLine`, `sepBy`, `xmap` y `orElse` vienen gratis, y los fallos usan el mismo vocabulario `Outcome`/`Defect` que todos los shapes incluidos.

La compilación comprueba la ida y vuelta de un shape escrito por ti sin que lo pidas. Genera valores de muestra y exige que `parse(print(v))` devuelva `v`:

- Un valor que no vuelve igual es un error de compilación (**E0114**), y el mensaje lo muestra.
- Redefine `printable(v)` si el shape solo puede imprimir algunos valores.
- Un tipo de valor del que no se pueden generar muestras da la advertencia W0022, y un shape que hace E/S, la W0023.
- Un shape que solo analiza lo indica con `canPrint(): false`, y no se comprueba.

Un predicado como `fixedWidthL1` añade un valor elegido por ti. Si es falso, es E0113.

<!-- en: 7b40655664 -->
## Cuándo usar `Shapes` directamente

`onion.Shapes` ofrece como API normal las mismas cuatro construcciones que deriva `shape name = ...`, para un shape de un tipo que no declaraste tú:

- `Shapes::regex`: la forma `re"..."`
- `Shapes::json`: la forma `json`; su sobrecarga de cinco argumentos recibe las etiquetas de componente ampliadas (`List[Int]`, `Nested`, un `?` final) y, por componente, una función que devuelve el shape anidado
- `Shapes::yaml`: la forma `yaml`
- `Shapes::toml`: la forma `toml`
- `Shapes::config`: la forma `config`, sin pérdida (`parseLossless`/`printLossless`) como `shape name = config`

<!-- en: 357ead54ab -->
## Véase también

- [Scripting](scripting.md): literales con esquema, `|>`, CLI automática
- [Especificación del lenguaje](../reference/specification.md#records)
- `run/BrokenLogDemo.on`: todo ello en un solo programa
