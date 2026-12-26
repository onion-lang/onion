<!-- en: 592c9d6056 -->
# Scripting

Onion está hecho para sustituir a los scripts de shell cuando bash se les queda pequeño. Esta página recorre de principio a fin las herramientas para escribir scripts.

<!-- en: 275a0da261 -->
## Ejecutar scripts

```bash
onion script.on arg1 arg2     # compile in memory and run
onion --watch script.on       # rerun on every save
onion repl                    # interactive REPL
```

Los scripts pueden usar un shebang:

```onion
#!/usr/bin/env onion
println("hello")
```

Las sentencias de nivel superior se ejecutan en orden; `args` contiene la línea de comandos. Si hay errores de compilación, el código de salida es distinto de cero.

<!-- en: fa4e5194d6 -->
## Argumentos de la línea de comandos

```onion
val opts = Args::parse(args)

if opts.flag("verbose") { ... }          // --verbose (-v is flag("v"))
val out = opts.option("output", "a.txt") // --output=x or --output x
val n = opts.intOption("count", 1)       // numeric with default
val files = opts.positional()            // everything else
```

Llama a `flag(..)` y `option(..)` **antes** que a `positional()`. `--verbose a.txt` podría ser un indicador seguido de un archivo o una opción con valor; el analizador lo decide cuando preguntas. Si solo preguntas por `flag("verbose")`, `a.txt` vuelve a `positional()`. Si lees antes `positional()`, `a.txt` todavía no está ahí.

<!-- en: c64dc96ceb -->
## Ejecutar comandos externos

```onion
val branch = Proc::run("git", "branch", "--show-current")  // capture stdout, throw on failure

val r = Proc::capture("sh", "-c", "ls missing")            // never throws
if r.failed() { println(r.stderr()) }

val code = Proc::exec("make", "build")                     // inherit console, exit status
```

Las variantes `Proc::runIn(dir, ...)` reciben un directorio de trabajo. `Proc::command("make").eachLine { l -> ... }` da la salida a medida que llega, y `Proc::command("node", "api.js").start()` ejecuta un comando [al mismo tiempo que el script](../reference/stdlib.md#proc-module).

<!-- en: 5c0426ca91 -->
## Preguntas, colores y progreso

```onion
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }
if Terminal::confirm("Start on #{port}?", true) { println(Terminal::green("started")) }
Terminal::progress("Copying", Files::glob(".", "*.txt")) { f -> Files::copy(f, f + ".bak") }
```

Se comportan bien en una tubería y en la CI: sin colores, sin barra, y una pregunta con respuesta predefinida la usa. Consulta [el módulo Terminal](../reference/stdlib.md#terminal-module).

<!-- en: fcc4af613c -->
## Archivos y patrones glob

```onion
val text = Files::readText("config.txt")
Files::writeText("out.txt", text.toUpperCase())

foreach f: String in Files::glob(".", "*.on") {
  println(f)
}
Files::glob("src", "**/*.java")    // recursive
```

<!-- en: 74f8e50199 -->
## JSON y HTTP

```onion
val body = Http::get("https://api.github.com/repos/onion-lang/onion")
val v = Json::value(body)
println(v["name"].asString() + " stars=" + v["stargazers_count"].asInt())
```

`Json::value` devuelve un valor navegable: entra en objetos y arrays con índices y convierte después con `asString` / `asInt` / `asDouble` / `asBoolean`; `isNull()` indica las rutas que faltan en lugar de lanzar una excepción.

<!-- en: ebf03e4cff -->
## Literales con prefijo

`re"..."` / `file"..."` / `http"..."` son literales de cadena SIN PROCESAR (las barras invertidas pasan tal cual, sin escribir `\\d`) que se convierten en las llamadas `re(...)`, `file(...)`, `http(...)`:

```onion
val p    = re"\d+-\d+"                        // compiled Pattern
val rows = file"data.csv".csvRows()           // read + RFC 4180 parse, header-mapped
val text = file"notes.txt".text()             // also: lines() / json() / write() / append()
val body = http"https://api.example.com".get() // also: getJson() / post() / postJson()
```

El literal y la función son equivalentes, así que para valores dinámicos basta con `file(path)`.

El prefijo no se limita a `re`/`file`/`http`: **cualquier identificador** seguido inmediatamente de una cadena sin procesar es un literal que se convierte en `prefix("...")`. Puedes crear los tuyos definiendo una función con ese nombre, sin ningún mecanismo adicional:

```onion
def sql(query: String): String = "[SQL] " + query.trim()
def money(raw: String): Double = Double::parseDouble(raw.substring(1))

sql"SELECT * FROM users WHERE id = 5"   // -> sql("SELECT ...")
money"$19.99"                            // -> money("$19.99") -> 19.99
```

El identificador debe ir pegado a la comilla (`prefix"..."`); con un espacio (`prefix "..."`) es un identificador corriente seguido de una cadena. Una palabra reservada seguida de una cadena no cambia: `return"x"` sigue siendo `return "x"`, no una llamada. Un prefijo sin definir da el error normal de «método no encontrado», no un error léxico.

<!-- en: d2171cc26b -->
## Registros con patrón

Asocia una expresión regular a un registro y se deriva de ella un analizador con tipos: los grupos de captura se convierten a los tipos de los componentes:

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val hits = Access::parseAll(file"access.log".text())   // List[Access], bad lines skipped
val one  = Access::parse(line)                          // Access? (null on no match)
```

Para saber por qué falló una línea en lugar de recibir `null`, usa una cláusula `shape`. La guía de shapes tiene una tabla sobre [cuál usar](shapes.md#from-re-or-shape).

<!-- en: 6014fea5de -->
## Derivar la serialización con `derive!`

`derive!(Json)` / `derive!(Yaml)` generan las dos direcciones de un formato a partir de la forma del registro, sin serializador escrito a mano. `derive!` es una macro (el `!` marca la expansión en el lugar de uso), no una clase de tipos. Escribe con `u.toJson()` y lee con `User::fromJson(s)`.

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

u.toJson()                   // {"name":"ko","age":3}
val a = User::fromJson(s)    // User?  (null on bad input)
u.toYaml()                   // name: ko\nage: 3
val b = User::fromYaml(s)    // User?
```

Todos los formatos comparten un mismo núcleo `toMap` / `fromMap`, así que para añadir un formato basta un tipo de la biblioteca estándar con `parse` / `stringify` sobre el `Map` compartido; la macro no cambia. `derive!(...)` y una cláusula `from re"..."` pueden convivir en un registro. Los tipos de componente admitidos son los escalares String / Int / Long / Double / Float / Boolean / Short / Byte, un enum, un valor de `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, y el `T?` de cualquiera de ellos; una lista o un registro anidado es un error de compilación (E0062). Un marcador desconocido es E0063.

<!-- en: 57c99ab3eb -->
## Comprobaciones que ejecuta la compilación

El compilador ejecuta un `static def` que devuelve `Boolean` y declara `ensures result` cada vez que compila el script. La especificación queda junto al código, no en un conjunto de pruebas aparte:

```onion
record Pt(x: Int, y: Int) from re"(-?\d+),(-?\d+)" {
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::parse(Pt::format(p)) == p
  static def parsesThreeFour(): Boolean
    ensures result
    = Pt::parse("3,4") == new Pt(3, 4)
}
```

- **Sin parámetros:** el método debe devolver `true`.
- **Con parámetros:** el compilador genera valores de muestra y el método debe devolver `true` para todos. `roundtrip` comprueba que `parse` recupera lo que escribió `format`.
- **Una comprobación fallida** es un error de compilación (E0113). El mensaje muestra los valores que fallaron.
- **Un tipo de parámetro del que no se pueden generar muestras** también es E0113, no una omisión silenciosa.

<!-- en: 3ba22ea000 -->
## Operador de canalización

`e |> f` llama a `f(e)`; `e |> f(a)` introduce `e` como primer argumento. Un salto de línea antes de `|>` continúa la cadena:

```onion
file"access.log".lines()
  .map { l -> classify(l) }
  .groupBy { c -> c }
  .mapValues { xs -> xs.size }
  |> println
```

<!-- en: 12f5a57859 -->
## CLI automática

De un `main` de nivel superior con parámetros tipados se deriva toda la interfaz de línea de comandos: los parámetros obligatorios son posicionales, los que tienen valor por defecto se convierten en opciones `--name` (los `Boolean`, en interruptores) y, si hay un error, se genera una línea de uso:

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void {
  var msg = "hello " + name + " x" + count
  if loud { msg = msg.toUpperCase() }
  println(msg)
}
```

```console
$ onion greet.on world --count 5 --loud
HELLO WORLD X5
$ onion greet.on world --count=5 --loud     # --name=value form works too
HELLO WORLD X5
$ onion greet.on --help                      # prints usage and exits 0
usage: greet.on <name> [--count VALUE] [--loud] [--help]
$ onion greet.on
error: missing argument: name
usage: greet.on <name> [--count VALUE] [--loud] [--help]
```

Las opciones admiten `--name value` y `--name=value`; `--help` (o `-h`) imprime el uso generado y termina. Un parámetro en camelCase también es una opción en kebab-case: `def main(makeSample: Boolean = false)` acepta `--make-sample` (la que muestra el uso) y `--makeSample`.

Una `List` admite varios valores. Sin valor por defecto recoge los argumentos que quedan; con él, es una opción que se puede repetir:

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void {
  println("#{files.size} files, tags #{tags}, depth #{depth}")
}
```

```console
$ onion index.on a.md b.md --tags x --tags y
2 files, tags [x, y], depth 3
```

El `Int` que devuelve `main` es el código de salida, así que un shell o una tarea de CI puede detectar un fallo:

```onion
def main(path: String): Int {
  if !Files::exists(path) {
    System::err.println("no such file: " + path)
    return 1
  }
  println(Files::readLines(path).size)
  return 0
}
```

<!-- en: eccfe8ed0f -->
## Todo junto

```onion
#!/usr/bin/env onion
record Hit(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

def main(log: String, minStatus: Int = 500): void {
  Hit::parseAll(file(log).text())
    .filter { h -> h.status() >= minStatus }
    .groupBy { h -> h.path() }
    .mapValues { xs -> xs.size }
    |> println
}
```
