<!-- en: 1e31a587ce -->
# Biblioteca estándar

La biblioteca estándar de Onion reúne módulos e interfaces integrados para las tareas habituales.

<!-- en: 614d36526c -->
## Los módulos de un vistazo

| Área | Módulos |
|------|---------|
| **E/S y sistema** | `IO` (consola), `Terminal` (preguntas, colores, progreso), `Files` (archivos y rutas), `FileResource` (el literal `file"…"`), `Resources` (los literales `file"…"`/`http"…"`/`re"…"` como funciones normales), `System`, `Proc` (subprocesos), `Args` (línea de comandos), `Cli` (soporte en ejecución de la CLI automática) |
| **Red** | `Http` (cliente HTTP), `Url` (direcciones, parte por parte), `HttpResource` (el literal `http"…"`), `Net` (sockets TCP), `Server` (servidor HTTP), `WebApi` (API JSON con tipos para una aplicación de una sola página), `Sessions` (quién ha iniciado sesión), `RateLimit` (con qué frecuencia se puede intentar algo) |
| **Almacenes de datos** | `Db` (SQL sobre JDBC) |
| **Archivos comprimidos** | `Archive` (zip, gzip) |
| **Concurrencia** | `Future`, `Concurrent` (pools, trabajo repetido, contadores, bloqueos, canales) |
| **Colecciones** | [métodos de las colecciones](#collection-methods) (map/filter/fold, chunked/windowed, sumBy/maxBy), [métodos de `Iterable`](#iterable-methods), [métodos de `Map`](#map-methods), [métodos de `Set`](#set-methods), `Range` (el tipo de los literales `a..b`/`a..<b`), [`Lazy`](#lazy) (un valor cada vez), `Pair` (dos valores, cada uno con su tipo) |
| **Texto** | `Strings` (mayúsculas, división, relleno, lectura), `Text` (ajuste de línea/sangría/tablas), `Regex` |
| **Números** | [métodos de los números](#number-methods) (`n.abs()`, `d.round(2)`), `Math`, `OnionMath` (trigonometría hiperbólica, `clamp`, `hypot`), `Stats` (suma/media/mediana/desviación típica), `Format` (separadores de miles, bytes, duraciones) |
| **Formatos de datos** | `Json`, `Yaml`, `Toml`, `Xml`, `Csv`, `Config` (configuración con rutas separadas por puntos) |
| **Codificación** | `Codec` (base64/hex/url), `Hash` (md5/sha256/…) |
| **Funcional** | `Option`, `Result`, `Future`, `Outcome` + `Defect` (lectura de datos externos) |
| **Posiciones** | `Origin` (de dónde salió un valor, en el texto del que se leyó) |
| **Fronteras** | `Shape` + `Shapes` (texto <-> valor con tipo), `Scalars`, `Lossless` + `Residue` (una lente sobre un shape sin pérdida, que conserva el texto al reescribirlo) |
| **Fechas y azar** | `DateTime`, `Rand` (choice/shuffle/sample/uuid) |
| **Pruebas y medición de tiempo** | `Assert`, `Timing` |
| **Registro** | `Log` (niveles, horas, líneas de texto o JSON) |

La mayoría de las funciones también se pueden encadenar como métodos, no solo llamar como `Module::`: colecciones (`list.filter { ... }.map { ... }`, `m.mapValues { ... }`), cadenas (`"s".capitalize()`), hashes y codificación (`"pw".sha256()`, `"x".base64Encode()`), composición de texto (`text.wrap(40)`), cálculos sobre listas de números (`nums.sum()`, `nums.average()`) y formato de números (`(1536L).bytes()`, `(21L).ordinal()`).

<!-- en: 2bafa4604c -->
## Módulo IO

Entrada y salida por consola.

La entrada estándar se decodifica como UTF-8 cuando es una tubería o un archivo, en cualquier JDK; una consola de Windows se decodifica con su propia página de códigos (consulta [Codificación de la consola](../getting-started/installation.md#console-encoding-windows)).

<!-- en: 39ad26599b -->
### IO::println

Escribe una línea en la salida estándar:

```onion
IO::println("Hello, World!")
IO::println("Value: " + value)
IO::println()                          // an empty line
```

<!-- en: 7369e3ff67 -->
### IO::print

Escribe sin salto de línea:

```onion
IO::print("Enter name: ")
val name: String = IO::readln()
```

<!-- en: 25a8c9f1e5 -->
### IO::readln

Lee una línea que escribe el usuario:

```onion
val name: String = IO::readln("What's your name? ")
IO::println("Hello, " + name)
```

`IO::input(prompt)` es la misma operación con otro nombre; `readln(prompt)` se apoya en ella:

```onion
val name: String = IO::input("What's your name? ")
```

<!-- en: 3b065dfa09 -->
### IO::readLine

Lee una línea de la entrada estándar, o `null` al final de la entrada. `IO::readln()` (sin mensaje) es un alias:

```onion
val line: String? = IO::readLine()
```

<!-- en: 2420f4df18 -->
### IO::readAll

Lee todo lo que queda de la entrada estándar como una sola cadena:

```onion
val everything: String = IO::readAll()
```

<!-- en: 996f79017c -->
### Salida con formato

```onion
IO::printf("%s is %d\n", "age", 30)
val s: String = IO::format("%.2f", 3.14159)
```

<!-- en: 5370d55985 -->
### Salida de errores (stderr)

```onion
IO::eprint("warning: ")
IO::eprintln("disk almost full")
IO::eprintf("failed after %d retries\n", 3)
```

<!-- en: fbb924f535 -->
### Entrada con tipos

Lee una línea y la convierte al tipo indicado; lanza una excepción si la entrada no es válida. Cada función tiene una sobrecarga que antes muestra un mensaje:

```onion
val age: Int = IO::readInt("Age: ")
val price: Long = IO::readLong("Price: ")
val ratio: Double = IO::readDouble("Ratio: ")
val ok: Boolean = IO::readBoolean("Continue? ")  // accepts true/yes/1, false/no/0
```

<!-- en: 11de23a8dc -->
### Entrada segura

Como las funciones anteriores, pero devuelven `null` en vez de lanzar una excepción cuando la entrada no es válida o se acaba:

```onion
val n: Int? = IO::tryReadInt("N: ")
val d: Double? = IO::tryReadDouble("D: ")
val l: Long? = IO::tryReadLong("L: ")
```

<!-- en: 07a1cb0ca9 -->
### E/S por líneas

```onion
val lines: List[String] = IO::readLines()  // reads until end of input
IO::eachLine { line -> IO::println(line) } // applies a callback to each remaining line
IO::printLines(["a", "b", "c"])            // one item per line
IO::printAll("a", "b", "c")                // varargs form of printLines
```

<!-- en: d34c4c4667 -->
### Utilidades

```onion
IO::flush()    // flushes standard output
IO::newline()  // prints a blank line
IO::clear()    // clears the terminal screen (ANSI escape codes)
```

<!-- en: 47446c8cba -->
## Módulo Terminal

Para un comando que habla con la persona que lo ejecuta: preguntas, colores y progreso (`onion.Terminal`).

```onion
val name = Terminal::ask("Project name?", "demo")            // an empty answer is "demo"
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }   // Int; asks again until it is one
val plan = Terminal::choose("Which plan?", ["free", "pro"])  // by number or by text
if Terminal::confirm("Delete 3 files?", false) { println("deleted") }
val key = Terminal::password("API key?")                     // not shown while typing
```

| Pregunta | Da |
|---|---|
| `Terminal::ask(q)` | un texto que no está vacío |
| `Terminal::ask(q, preset)` | el texto, o `preset` |
| `Terminal::ask(q) { s -> ... }` | lo que da el bloque. Con `null` o una `IllegalArgumentException` vuelve a preguntar |
| `Terminal::confirm(q)`, `Terminal::confirm(q, preset)` | un `Boolean`, a partir de `y`/`yes`/`n`/`no` |
| `Terminal::choose(q, choices)`, `Terminal::choose(q, choices) { c -> label }` | una de las opciones |
| `Terminal::password(q)` | el texto, tal como se escribió |

- Las preguntas y el progreso van a la salida de errores, así que `tool > out.txt` guarda solo los resultados.
- También funcionan desde una tubería: `yes | tool`. Cuando la entrada se acaba, una pregunta con respuesta predefinida la usa. Las demás lanzan `UncheckedIOException`.
- `Terminal::isInteractive()` es false cuando la entrada o la salida es una tubería o un archivo.

<!-- en: 9351fd6a07 -->
### Colores

```onion
println(Terminal::green("ok") + " " + Terminal::bold("3 files") + " " + Terminal::gray("(1.2 s)"))
println(Text::table([[Terminal::red("failed"), "2"], [Terminal::green("passed"), "40"]]))   // columns still line up
```

- `Terminal::red`, `Terminal::green`, `Terminal::yellow`, `Terminal::blue`, `Terminal::magenta`, `Terminal::cyan`, `Terminal::gray`, `Terminal::bold`, `Terminal::dim`, `Terminal::underline` aceptan cualquier valor y dan un `String`.
- Solo dan color en un terminal. `NO_COLOR=1` los desactiva y `FORCE_COLOR=1` los activa en una tubería.
- `Terminal::useColor(false)` sirve para una opción `--no-color` propia; `Terminal::useColor(null)` vuelve a lo que diga el entorno. `Terminal::usesColor()` indica cuál es el caso.
- `Terminal::plain(text)` vuelve a quitar los colores.

<!-- en: 6a4e21f2b6 -->
### Progreso

```onion
val files = ["a.txt", "b.txt"]
Terminal::progress("Copying", files) { f -> Thread::sleep(10L) }

try (val bar = Terminal::progress("Fetching", files.size)) {
  files.parallelMap(8) { f -> bar.step(); f.length() }
  bar.println("all fetched")              // a line above the bar
}
```

`Terminal::progress` dibuja una barra con el tiempo restante. Sin un terminal, como en la CI, no dibuja nada. Varios hilos pueden llamar a `step()` o `step(n)`. `done()` es la cuenta hasta el momento.

<!-- en: 3ab4d7333a -->
## Módulo System

Acceso a operaciones del sistema mediante la clase `System` de Java.

<!-- en: 22479f92d5 -->
### System::out

Flujo de salida estándar:

```onion
System::out.println("Direct system output")
System::out.print("No newline")
```

<!-- en: 0382e99349 -->
### System::in

Flujo de entrada estándar:

```onion
import {
  java.io.BufferedReader;
  java.io.InputStreamReader;
}

val reader: BufferedReader = new BufferedReader(
  new InputStreamReader(System::in)
)
```

<!-- en: d7aee0d3a2 -->
### System::currentTimeMillis

Obtiene la hora actual en milisegundos:

```onion
val time: Long = System::currentTimeMillis()
IO::println("Current time: " + time)
```

<!-- en: 0aec2e9e43 -->
### System::getProperty

Obtiene propiedades del sistema:

```onion
val os: String = System::getProperty("os.name")
val user: String = System::getProperty("user.name")
val home: String = System::getProperty("user.home")
```

<!-- en: 9be5228b6f -->
### System::exit

Termina el programa:

```onion
System::exit(0)  // Success
System::exit(1)  // Error
```

<!-- en: 3574ea9dc5 -->
## Módulo Math

Operaciones matemáticas mediante la clase `Math` de Java.

<!-- en: b89dd99611 -->
### Math::random

Genera un número aleatorio entre 0.0 y 1.0:

```onion
val r: Double = Math::random()
val randomInt: Int = (Math::random() * 100) as Int
```

<!-- en: 9f62a0c5e7 -->
### Math::sqrt

Raíz cuadrada:

```onion
val result: Double = Math::sqrt(16.0)  // 4.0
```

<!-- en: 57f8e9631d -->
### Math::pow

Potencia:

```onion
val result: Double = Math::pow(2.0, 3.0)  // 8.0
```

<!-- en: 2829065d3a -->
### Math::abs

Valor absoluto:

```onion
val abs1: Int = Math::abs(-10)     // 10
val abs2: Double = Math::abs(-3.14)  // 3.14
```

<!-- en: 26e83fdde1 -->
### Math::max / Math::min

Máximo y mínimo:

```onion
val max: Int = Math::max(10, 20)    // 20
val min: Int = Math::min(10, 20)    // 10
```

<!-- en: ba671f31a5 -->
### Math::floor / Math::ceil / Math::round

Funciones de redondeo:

```onion
val floor: Double = Math::floor(3.7)  // 3.0
val ceil: Double = Math::ceil(3.2)    // 4.0
val round: Long = Math::round(3.5)    // 4
```

<!-- en: 6efee13ef6 -->
### Math::sin / Math::cos / Math::tan

Funciones trigonométricas (radianes):

```onion
val sine: Double = Math::sin(Math::PI / 2)    // 1.0
val cosine: Double = Math::cos(0.0)           // 1.0
val tangent: Double = Math::tan(Math::PI / 4) // 1.0
```

<!-- en: 8c5fb05fb7 -->
### Constantes de Math

```onion
val pi: Double = Math::PI       // 3.14159...
val e: Double = Math::E         // 2.71828...
```

<!-- en: afc061556d -->
## Métodos de los números {: #number-methods }

`Int`, `Long` y `Double` ofrecen la aritmética habitual como métodos, así que se puede encadenar.

```onion
(-3).abs()              // 3
10.max(3)               // 10, also min
120.clamp(0, 100)       // 100, the nearest value of the range
2.pow(10)               // 1024, an Int
255.toRadix(16)         // "ff"; the other way is "ff".toInt(16)
12.gcd(18)              // 6, the greatest common divisor
2.345.round(2)          // 2.35, a half away from zero
2.5.round()             // 3, a Long
2.0.sqrt()              // 1.4142135623730951, also floor, ceil, pow
2.9.toInt()             // 2, also toLong, toDouble
```

- `abs` y `pow` de un `Int` o un `Long` lanzan `ArithmeticException` cuando el resultado no cabe.
- `min` y `max` entre dos tipos dan el más amplio: `5.max(2.5)` es un `Double`.
- `-3.abs()` es `-(3.abs())`. Pon entre paréntesis un literal negativo.
- `toInt` y `toLong` descartan la parte decimal y lanzan `ArithmeticException` cuando el valor no cabe en el tipo. `(n as Int)` nunca lanza una excepción: da el valor más cercano o el resultado del desbordamiento.
- Para importes de dinero, usa `BigDecimal`: `round(2)` sigue dando un `Double` binario.

<!-- en: dc00fb8fd5 -->
## Módulo OnionMath

Un módulo numérico de `onion.*`, distinto del `Math` del JDK, con trigonometría hiperbólica, redondeo y límites seguros, y un `Double` aleatorio. Para un `Int` aleatorio en un rango, usa `Rand::nextInt(min, max)`. Se importa por defecto como el resto de la biblioteca estándar, así que no hace falta una importación explícita.

<!-- en: c582da3262 -->
### OnionMath::sin / OnionMath::cos / OnionMath::tan / OnionMath::asin / OnionMath::acos / OnionMath::atan / OnionMath::atan2

Funciones trigonométricas y sus inversas (radianes):

```onion
val sine: Double = OnionMath::sin(OnionMath::PI / 2)     // 1.0
val angle: Double = OnionMath::atan2(1.0, 1.0)           // pi/4
```

<!-- en: ffb5ceb401 -->
### OnionMath::sinh / OnionMath::cosh / OnionMath::tanh

Funciones hiperbólicas:

```onion
val h: Double = OnionMath::sinh(1.0)
```

<!-- en: 535e2ac67c -->
### OnionMath::exp / OnionMath::log / OnionMath::log10

Exponencial y logaritmos:

```onion
val e2: Double = OnionMath::exp(1.0)     // e
val l: Double = OnionMath::log(OnionMath::E)   // 1.0
val l10: Double = OnionMath::log10(100.0)      // 2.0
```

<!-- en: 5daa5fdadd -->
### OnionMath::pow / OnionMath::sqrt / OnionMath::cbrt

Potencias y raíces:

```onion
val cube: Double = OnionMath::pow(2.0, 3.0)  // 8.0
val root: Double = OnionMath::sqrt(16.0)     // 4.0
val croot: Double = OnionMath::cbrt(27.0)    // 3.0
```

<!-- en: 823bd1e65e -->
### OnionMath::abs / OnionMath::absFloat / OnionMath::absInt / OnionMath::absLong

Valor absoluto, por tipo primitivo:

```onion
val a1: Double = OnionMath::abs(-3.14)
val a2: Int = OnionMath::absInt(-10)      // 10
val a3: Long = OnionMath::absLong(-10L)   // 10
```

<!-- en: 49afda629a -->
### OnionMath::min / OnionMath::minInt / OnionMath::minLong / OnionMath::max / OnionMath::maxInt / OnionMath::maxLong

Mínimo y máximo, por tipo primitivo:

```onion
val lo: Int = OnionMath::minInt(10, 20)   // 10
val hi: Int = OnionMath::maxInt(10, 20)   // 20
```

<!-- en: b06231bf12 -->
### OnionMath::floor / OnionMath::ceil / OnionMath::round / OnionMath::roundFloat

Funciones de redondeo:

```onion
val f: Double = OnionMath::floor(3.7)     // 3.0
val c: Double = OnionMath::ceil(3.2)      // 4.0
val r: Long = OnionMath::round(3.5)       // 4
val rf: Int = OnionMath::roundFloat(3.5f) // 4
```

<!-- en: 688d0a61ab -->
### OnionMath::random

Un `Double` aleatorio, que el comprobador de efectos registra como efecto `Rand`. Para un `Int` aleatorio en un rango, usa `Rand::nextInt(min, max)` (más abajo); su `max` queda excluido.

```onion
val r: Double = OnionMath::random()          // [0.0, 1.0)
val n: Int = Rand::nextInt(1, 11)            // 1 to 10
```

<!-- en: 09882c8a58 -->
### OnionMath::signum / OnionMath::signumFloat

Signo de un número (`-1.0`, `0.0` o `1.0`):

```onion
val s: Double = OnionMath::signum(-5.0)   // -1.0
```

<!-- en: d6ff0e3f1b -->
### OnionMath::toRadians / OnionMath::toDegrees

Conversión de unidades de ángulo:

```onion
val rad: Double = OnionMath::toRadians(180.0)  // pi
val deg: Double = OnionMath::toDegrees(OnionMath::PI)  // 180.0
```

<!-- en: e6af130688 -->
### OnionMath::clamp / OnionMath::clampInt

Limita un valor a un rango:

```onion
val c1: Double = OnionMath::clamp(15.0, 0.0, 10.0)  // 10.0
val c2: Int = OnionMath::clampInt(-5, 0, 10)        // 0
```

Unos límites invertidos (`min > max`) lanzan `IllegalArgumentException`.

<!-- en: deff618c53 -->
### OnionMath::hypot

Hipotenusa sin desbordamiento intermedio, ni por exceso ni por defecto:

```onion
val h: Double = OnionMath::hypot(3.0, 4.0)  // 5.0
```

<!-- en: 7281490c57 -->
### Constantes de OnionMath

```onion
val pi: Double = OnionMath::PI  // 3.14159...
val e: Double = OnionMath::E    // 2.71828...
```

<!-- en: 8828aa5fd1 -->
## Origin

Un lugar en un texto (`onion.Origin`), para que un error pueda decir dónde está.

- `source` es cualquier texto: la ruta de un archivo, una URL, `"<stdin>"`.
- Las líneas y columnas empiezan en 1. Una columna `0` significa que solo se conoce la línea.

```onion
import { onion.Origin; }

val o = Origin::at("access.log", 12, 5)
println(o.describe())          // access.log:12:5

val lineOnly = Origin::atLine("data.json", 4)
println(lineOnly.describe())   // data.json:4
println(lineOnly.hasColumn())  // false
```

<!-- en: 1594158736 -->
### Origin::at / Origin::atLine / Origin::spanning

- `at(source, line, column)`: un carácter
- `atLine(source, line)`: una línea, sin columna
- `spanning(source, line, column, span)`: `span` caracteres

<!-- en: bbffcf46bf -->
### origin.onLine / origin.inSource

Un texto leído línea a línea da lugares dentro de una línea. `onLine` les pone su línea en el texto completo, e `inSource` les da otro origen.

```onion
Origin::at("log.txt", 1, 3).onLine(40).describe()   // log.txt:40:3
```

<!-- en: e36b7dfd41 -->
### origin.describe

Da `file:line:column`, o `file:line` cuando solo se conoce la línea. Los editores pueden saltar ahí. `toString` da lo mismo.

<!-- en: 5cbb1dbc18 -->
## Pair

`onion.Pair[A, B]` es un registro de dos valores, cada uno con su tipo: `record Pair[A, B](first: A, second: B)`. `xs.zip(ys)` da una lista de ellos.

```onion
def minMax(xs: List[Int]): Pair[Int, Int] = new Pair(xs.min(), xs.max())

val (low, high) = minMax([3, 1, 2])
println(high - low)                              // 2

foreach (name, age) in ["Ann", "Bob"].zip([30, 25]) {
  println(name + " " + (age + 1))                // Ann 31, Bob 26
}
```

Cuando los dos valores tienen un significado propio, declara un registro que les ponga nombre.

<!-- en: 0c293c152f -->
## Outcome y Defect

Lo que da leer datos externos: un valor, o **todas** las razones por las que no se pudo leer. Un `Outcome[T]` es el valor o una lista de `Defect` (defectos), e `isOk()` e `isBad()` dicen cuál de los dos.

Un `Defect` dice tres cosas:

- en qué lugar del texto: `origin()`, si `hasOrigin()` es true
- en qué lugar del valor: `path()`
- qué se esperaba y qué se encontró

```onion
import { onion.Outcome; onion.Defect; onion.Origin; }

val d = Defect::at(Origin::atLine("config.json", 4), "port", "Int", "\"http\"")
println(d.describe())     // config.json:4: port: expected Int, found "http"
println(d.hasOrigin())    // true -- it knows where in config.json

val missing = Defect::of("name", "String", "absent")
println(missing.describe())     // name: expected String, found absent
println(missing.hasOrigin())    // false -- a missing key has no position to point at
```

<!-- en: e30da5af93 -->
### ¿Por qué no Result?

Un `Result` se detiene en el primer error. Cuando tres campos de un registro están mal, el `zip` de `Outcome` informa de los tres:

```
Ok(f)   zip Ok(x)   = Ok(f(x))
Bad(d1) zip Ok(_)   = Bad(d1)
Ok(_)   zip Bad(d2) = Bad(d2)
Bad(d1) zip Bad(d2) = Bad(d1 ++ d2)     <- the reason this type exists
```

```onion
val a: Outcome[JInteger] = Outcome::bad(Defect::of("x", "Int", "p"))
val b: Outcome[JInteger] = Outcome::bad(Defect::of("y", "Int", "q"))
println(a.zip(b) { p, q -> p + q }.defects().size)   // 2, not 1
```

`bind` se detiene en el primer error, porque el paso siguiente puede necesitar el valor. `do[Outcome]` usa `bind`.

<!-- en: f3f7dd11e0 -->
### Leer muchos valores

`all` da todos los valores, o todos los defectos. Cuando los valores buenos sirven por sí solos, como en un archivo de registro, usa `values` y `defects`:

```onion
val os: List[Outcome[JInteger]] =
  [Outcome::ok(1), Outcome::bad(Defect::of("a", "Int", "x")), Outcome::ok(3)]

println(Outcome::values(os).size)    // 2
println(Outcome::defects(os).size)   // 1
println(Outcome::all(os).isOk())     // false
```

<!-- en: d53554cffa -->
### Situar una lectura anidada o por líneas

`under` pone un prefijo delante de la ruta de cada defecto. `onLine` da a un lugar dentro de una línea su línea en el texto completo.

```onion
o.under("address")     // "city" becomes "address.city"
o.onLine(40)           // a defect at line 1 of a fragment becomes line 40 of the file
```

<!-- en: de35329e5b -->
## Shape

Cómo se corresponden un texto y un valor con tipo (`onion.Shape`). Un `Shape[T]` lee un texto como `T`, y la mayoría de los shapes también escribe uno de vuelta. La [guía](../guide/shapes.md) empieza desde el principio.

```onion
import { onion.Shape; onion.Shapes; onion.Outcome; }

val r = pointShape.parse("3,4")
if r.isOk() { println(r.get()) }
println(pointShape.print(pt))
```

<!-- en: 4846e113ac -->
### Dos leyes, separadas a propósito

```
L1  round-trip      parse(print(v)) == Ok(v)     guaranteed wherever print exists
L2  normalization   print(parse(t)) == t         false in general
```

La segunda ley falla a menudo: `"007"` es un buen `Int`, pero se escribe como `"7"`. Un shape que cumple ambas es *sin pérdidas*.

<!-- en: 2979458d6c -->
### canPrint

Dice si `print` funciona. Una expresión regular con `\s+` entre sus grupos solo puede leer, porque hay muchas formas de escribir el espacio.

<!-- en: 4a5b67dfc0 -->
### printable

`printable(v)` dice si el shape puede escribir `v` de modo que se lea igual. Por defecto, cualquier valor puede. Redefínelo cuando alguno no pueda, como un nombre más largo que su columna.

La compilación prueba valores de muestra que `printable` acepta. Uno que no se lee igual es **E0114**.

<!-- en: 9ea621455a -->
### describe

`describe()` dice qué lee el shape, por ejemplo `re"\d+-\d+"`. Los mensajes de error lo nombran así.

<!-- en: 9fab0260a2 -->
### Los fallos de los componentes se acumulan

Leer dos componentes `Int` de `"abc,def"` informa de **dos** defectos, no solo del primero.

<!-- en: 4ec23a3029 -->
### Shapes sin pérdidas y lentes

Un shape sin pérdidas cambia un valor de un archivo y deja intactos todos los demás bytes. `isLossless()` dice si un shape lo es.

```onion
val r   = file"app.conf".readLossless(configShape).get()
val out = r.edit { v -> v.copy(port = 9090) }.render()
// diff app.conf out  ->  one changed line
```

| Llamada | Da |
|---|---|
| `shape.parseLossless(text)` | Un `Lossless[T]`: el valor y el `Residue` que lo rodea (comentarios, espacios, orden de las claves) |
| `r.value()`, `r.residue()` | Las dos partes |
| `r.withValue(v)`, `r.edit { v -> ... }` | Lo mismo con otro valor |
| `r.render()` | El texto otra vez. Solo se escribe de nuevo lo que cambiaste |
| `shape.printLossless(value, residue)` | El texto de esos dos. El residuo debe venir del mismo shape |

También se conserva la marca de orden de bytes (BOM) al principio de un archivo.

`Shapes::config` y `Shapes::yaml` crean los shapes sin pérdidas que hay detrás de `shape name = config` y `shape name = yaml`. `Shapes::regex` y `Shapes::json` crean los que hay detrás de `shape name = re"..."` y `shape name = json`.

Un texto `config` tiene un `key = value` por línea:

- El primer `=` divide la línea. El espacio a su alrededor es libre, y una línea en blanco se ignora.
- Una línea que empieza por `#` es un comentario. No hay comentarios detrás de un valor: `host = a.com  # main` lee `host` como `"a.com  # main"`.
- Se quitan los espacios de los extremos de un valor. Las comillas dobles los conservan: `name = "  padded  "`. Dentro de ellas solo `\"` y `\\` son escapes, así que `\n` sigue siendo dos caracteres.
- `print` pone comillas a un texto solo cuando tiene espacios en los extremos o empieza por `"`.
- Un valor entre comillas sin el `"` de cierre, o con un `"` suelto dentro, es un `Defect`.

<!-- en: 20c2177991 -->
### JSON estructurado y JSON Schema

Un componente de un shape json puede ser:

- un escalar, un enum, un valor de `java.time`, `BigDecimal`, `BigInteger`, `UUID` o `URI`
- un registro que declara un shape json
- una `List[T]` o un `Map[String, T]` de los anteriores
- un `T?` de cualquiera de ellos: la clave puede faltar o ser `null`

Un defecto en el interior lleva su ruta, como `actions[2].owner`.

`jsonSchema()` da el JSON Schema de un shape json como texto. Sirve para la salida estructurada de un LLM: los objetos son cerrados, y `required` enumera cada componente que ni es `T?` ni tiene un valor por defecto.

```onion
val schema = Json::parse(summaryShape.jsonSchema())   // embed in a request body
```

- `hasJsonSchema()` solo es true para los shapes json. En cualquier otro, `jsonSchema()` lanza `UnsupportedOperationException`.
- `shape.describe("owner", "Who does it")` añade al esquema la descripción de un componente. Un nombre que el shape no tiene es un `IllegalArgumentException`.
- `Shapes::ofClass(type)` da el shape que declara una clase, o el integrado de un enum, una fecha y similares.
- `Shapes::json(names, tags, nested, build, explode)` construye un shape sin un registro. Lo usa el compilador.

<!-- en: 5e3c5fd15e -->
### Combinadores

| Llamada | Da |
|---|---|
| `shape.eachLine(text)` | Un `Outcome[T]` por línea, buena o mala. `Outcome::values` y `Outcome::defects` los separan |
| `shape.lines()` | Un `Shape[List[T]]` con un valor por línea; una línea mala lo hace fallar |
| `shape.sepBy(separator)` | Un `Shape[List[T]]` de valores entre separadores; un valor malo lo hace fallar |
| `shape.list()` | Un `Shape[List[T]]` de un array JSON, solo para shapes json |
| `shape.xmap(forward, backward)` | Un shape de otro tipo, mediante una función en cada sentido |
| `shape.orElse(other)` | Lee con `other` cuando este falla, y escribe con este |

<!-- en: adffaadfc7 -->
## Módulo Scalars

Lee números y booleanos de forma estricta (`onion.Scalars`). Lo usan los analizadores que Onion deriva para `from re"..."` y `shape`.

<!-- en: 84b77bd3ee -->
### ¿Por qué no `Boolean::parseBoolean`?

`Boolean::parseBoolean` convierte en `false` todo lo que no sea `"true"`, también `"yes"` y `"1"`. `Scalars::toBoolean`, en cambio, lanza una excepción:

```onion
Scalars::toBoolean("TRUE")     // true
Scalars::toBoolean("false")    // false
Scalars::toBoolean("yes")      // throws IllegalArgumentException
Scalars::isBoolean("yes")      // false -- check before you call toBoolean
```

<!-- en: 4fe91e5b29 -->
### Scalars::read

Lee un texto como el tipo que nombra una etiqueta: `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short` o `Byte`. Un texto incorrecto da un `Defect`, no una excepción:

```onion
import { onion.Scalars; onion.Outcome; }

val port: Outcome[Object] = Scalars::read("Int", "8080", null, "port")
println(port.get())                                    // 8080

val bad: Outcome[Object] = Scalars::read("Int", "http", null, "port")
println(bad.defects().get(0).describe())                // port: expected Int, found http
```

El tercer argumento es el `Origin` del texto, o `null`. El cuarto es la ruta que nombra el defecto.

<!-- en: 276dbd6898 -->
### Scalars::coerce

Lo mismo para un valor ya leído, como uno de `Json` o `Yaml`. Un valor de otra clase es un defecto:

```onion
Scalars::coerce("Int", 8080, null, "port")        // Outcome::ok(8080)
Scalars::coerce("Int", "8080", null, "port")      // Outcome::ok(8080) -- numeric string still parses
Scalars::coerce("Int", [1, 2], null, "port")      // a defect: expected Int, found an array
```

<!-- en: fb4e7c0cc6 -->
### Scalars::isStrictDecimal y Scalars::integral

Las dos comprobaciones en las que se apoyan `read` y `coerce`.

```onion
Scalars::isStrictDecimal("1.5e3")   // true: sign, digits, fraction, exponent
Scalars::isStrictDecimal("NaN")     // false, like "Infinity", "1.5f" and "0x1p3"
Scalars::integral(42, 0L, 255L)     // 42
Scalars::integral(42.5, 0L, 255L)   // null: not a whole number
Scalars::integral(300, 0L, 255L)    // null: outside the range
```

- `isStrictDecimal(text)`: true para un número decimal normal o en notación científica. `null` da false.
- `integral(n, min, max)`: `n` como `Long` cuando es un número entero dentro de `[min, max]`; si no, `null`. Un número nunca se convierte en otro por desbordamiento o truncamiento.

<!-- en: 799dd66e80 -->
## Interfaces de función

Tipos de función integrados para lambdas y clausuras. Se escriben con flechas: `Int -> Int`, `(Int, Int) -> Int`, `() -> Int`, y `(Int -> Int)?` si admite null. Java los ve como las interfaces `onion.Function0` a `Function10`. Puedes llamar a un valor con `f(args)`, forma corta de `f.call(args)`.

<!-- en: 4f105d636d -->
### Function0

Función sin parámetros:

```onion
val func: () -> Int = () -> { return 42; }
val result: Int = func()
```

<!-- en: c262a3065c -->
### Function1

Función con un parámetro:

```onion
val double: Int -> Int = (x: Int) -> { return x * 2; }
val result: Int = double(5)
```

<!-- en: cfe8a39d0b -->
### Function2

Función con dos parámetros:

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val result: Int = add(3, 7)
```

<!-- en: ca6227d2c9 -->
### De Function3 a Function10

Las funciones de 3 a 10 parámetros siguen el mismo patrón.

<!-- en: 774910e20e -->
## Clases envoltorio

Las clases de Java para los tipos primitivos, con nombres que empiezan por `J`.

<!-- en: 59ee7071bd -->
### JInteger

Operaciones con Integer:

```onion
val i: Int = JInteger::parseInt("42")
val s: String = JInteger::toString(42)
val max: Int = JInteger::MAX_VALUE
val min: Int = JInteger::MIN_VALUE
```

<!-- en: 2b119dbffa -->
### JLong

Operaciones con Long:

```onion
val l: Long = JLong::parseLong("1234567890")
val s: String = JLong::toString(1234567890L)
```

<!-- en: 0ac454b1e9 -->
### JDouble

Operaciones con Double:

```onion
val d: Double = JDouble::parseDouble("3.14")
val s: String = JDouble::toString(3.14)
```

<!-- en: 99c111638e -->
### JBoolean

Operaciones con Boolean:

```onion
val b: Boolean = JBoolean::parseBoolean("true")
val s: String = JBoolean::toString(true)
```

<!-- en: 019b45d330 -->
## Clases comunes de Java

Clases de la biblioteca estándar de Java que se usan a menudo.

<!-- en: cd55abbab6 -->
### String

Operaciones con cadenas (disponibles sin importar nada):

```onion
val text: String = "Hello, World!"
val upper: String = text.toUpperCase()
val lower: String = text.toLowerCase()
val length: Int = text.length()
val sub: String = text.substring(0, 5)
val contains: Boolean = text.contains("World")
val starts: Boolean = text.startsWith("Hello")
val ends: Boolean = text.endsWith("!")
val first: Char = text[0]            // the character at an index
foreach c in text { print(c) }       // walks the characters
```

<!-- en: d88112b478 -->
### StringBuilder

Construcción eficiente de cadenas:

```onion
import { java.lang.StringBuilder; }

val builder: StringBuilder = new StringBuilder()
builder.append("Hello")
builder.append(" ")
builder.append("World")
val result: String = builder.toString()
```

<!-- en: 58f7c59c99 -->
### ArrayList

Arrays dinámicos:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]
list.add("First")
list << "Second"  // Using << operator
val size: Int = list.size()
val item: Object = list.get(0)
list.remove(0)
val empty: Boolean = list.isEmpty()
```

<!-- en: 7a23a7504c -->
### HashMap

Mapas de clave a valor:

```onion
import { java.util.HashMap; }

val map: HashMap[String, String] = new HashMap[String, String]
map.put("key1", "value1")
map.put("key2", "value2")
val value: Object = map.get("key1")
val has: Boolean = map.containsKey("key1")
val size: Int = map.size()
```

<!-- en: f4f635fdd3 -->
### File

Operaciones con archivos:

```onion
import { java.io.File; }

val file: File = new File("data.txt")
val exists: Boolean = file.exists()
val isFile: Boolean = file.isFile()
val isDir: Boolean = file.isDirectory()
val name: String = file.getName()
val path: String = file.getPath()
val length: Long = file.length()
```

<!-- en: 327916afe8 -->
### BufferedReader

Leer texto:

```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

val reader: BufferedReader = new BufferedReader(
  new FileReader("file.txt")
)

var line: String? = null
while (line = reader.readLine()) != null {
  IO::println(line)
}

reader.close()
```

<!-- en: 4ececc4c8f -->
### BufferedWriter

Escribir texto:

```onion
import {
  java.io.BufferedWriter;
  java.io.FileWriter;
}

val writer: BufferedWriter = new BufferedWriter(
  new FileWriter("output.txt")
)

writer.write("Hello, World!")
writer.newLine()
writer.close()
```

<!-- en: 9a75f1a219 -->
## Range

El tipo que hay detrás de los literales de rango `a..b` (incluye el final) y `a..<b` (lo excluye), `onion.Range`. Es un `Iterable[Int]`, así que funciona directamente en `foreach` y con los [métodos de `Iterable`](#iterable-methods), y además tiene unos pocos miembros propios:

```onion
val r = 2..5                 // Range(2..<6), inclusive endpoint folded in
r.start()                    // 2, the first value
r.endExclusive()             // 6, one past the last value (works the same for a..<b)
r.isEmpty()                  // false
r.size()                     // 4
r.contains(3)                // true
r.contains(9)                // false
r.toString()                 // "Range(2..<6)"; empty ranges print "Range(empty)"

foreach i: Int in r { IO::println(i) }   // 2 3 4 5

val evens = (1..10).filter { x -> x % 2 == 0 }   // a List[Int]: [2, 4, 6, 8, 10]
evens.size                   // 5
```

<!-- en: 50f8371691 -->
### Rangos de otros valores

Cuando los extremos no son los dos `Int`, resulta una clase de `onion.Interval`:

| Se escribe | Tipo | En `foreach` |
|---|---|---|
| `1L..n` (un `Int` junto a un `Long` se amplía) | `Interval.Longs` | sí |
| `'a'..'z'` | `Interval.Chars` | sí |
| `from..to`, dos `LocalDate` | `Interval.Days` | sí, un día cada vez |
| `0.0..<1.0` | `Interval.Doubles` | no |
| dos valores de cualquier otro `Comparable` | `Interval[T]` | no |

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 01-31, 02-01
(from..<from.plusDays(15)).step(7)      // once a week: a List of 01-30, 02-06, 02-13
(from..<from.plusDays(15)).size         // 15
0.5 in 0.0..<1.0                        // true
"m" in "a".."n"                         // true: any Comparable
```

- Todos tienen `start()`, `end()`, `isInclusive()`, `isEmpty()` y `contains(x)`, que es a lo que llama `in`.
- Los que admite `foreach` tienen además `size`, `step(n)` y los métodos de más abajo.
- Los extremos que no tienen un orden entre sí, como `1.."x"`, son E0000.
- El compilador llama para ellos a `Interval::longs`, `Interval::doubles`, `Interval::chars`, `Interval::days` e `Interval::of`. `Interval::of(a, b, true)` es `a..b`, y `false` deja fuera el final.

<!-- en: a485820ff8 -->
## Lazy

`xs.lazy` da los valores de cualquier `Iterable` de uno en uno, cuando algo pide el siguiente (`onion.Lazy`). Úsalo cuando un paso es lento, cuando hay muchos valores o cuando no tienen fin:

```onion
val hit = (1..1000).lazy.map { id -> id * id }.find { n -> n > 50 }   // 64, after 8 steps
Lazy::iterate(1) { n -> n * 2 }.takeWhile { n -> n < 100 }.toList     // [1, 2, 4, 8, 16, 32, 64]
val fib = Lazy::iterate(new Pair(0, 1)) { (a, b) -> new Pair(b, a + b) }.map { (a, _) -> a }
fib.take(6).toList                                                    // [0, 1, 1, 2, 3, 5]

var page = 0
val rows = Lazy::generate { page++; if page > 3 { null } else { [page, page * 10] } }.flatMap { p -> p }
rows.toList                                                           // [1, 10, 2, 20, 3, 30]
```

- Pasos que dan otro `Lazy` y todavía no hacen ningún trabajo: `map`, `filter`, `filterNot`, `mapNotNull`, `flatMap`, `take`, `drop`, `takeWhile`, `dropWhile`, `distinct`, `chunked`, `zip`, `onEach`.
- `foreach` y todos los demás métodos de un `Iterable` hacen el trabajo, cada vez desde el principio. `toList` guarda el resultado.
- `Lazy::iterate(first) { x -> next }` no tiene fin. `Lazy::generate { ... }` termina en el primer `null`. `Lazy::of(xs)` es `xs.lazy`.
- A uno sin fin, pídele solo lo que tenga respuesta: `take(n)`, `find`, `first`, `any`. `toList` o `sum` no volverían nunca.

<!-- en: cd2c65da63 -->
## Métodos de Iterable

Los métodos que tiene todo `Iterable`: un rango, un `Deque`, `m.values()`, una `List`, un `Set`. Están escritos en Onion, en el preludio, y no necesitan importación. El receptor no debe ser `null`. Sustituyeron a la clase `onion.Iterables`: consulta [Migrar a 1.0](../migration/pre-1.0.md).

```onion
val r = 1..5
r.toList()                                  // [1, 2, 3, 4, 5]; a new mutable List
r.map((x: Int) -> x * 2)                    // [2, 4, 6, 8, 10]; a new mutable List
r.filter((x: Int) -> x % 2 == 0)            // [2, 4]; a new mutable List
r.foldl(0, (acc: Int, x: Int) -> acc + x)   // 15; the start value when there are no elements
r.exists((x: Int) -> x > 4)                 // true if at least one element is accepted
r.forAll((x: Int) -> x > 0)                 // true if every element is accepted (true when empty)
```

- `foldl` va de izquierda a derecha: `f(f(f(init, x1), x2), x3)`.
- `exists` y `forAll` se detienen en el primer elemento que decide la respuesta.
- Un predicado que devuelve `null` cuenta como `false` en `filter`, `exists` y `forAll`.
- También sirve una lambda final: `r.map { x -> x * 2 }`, `r.foldl(0) { acc, x -> acc + x }`.

<!-- en: 02b1369ce9 -->
### Agrupar, ordenar y lo demás

Hacen lo mismo que el método de `List` del mismo nombre. El receptor no cambia.

```onion
val r = 1..5
r.groupBy(x -> x % 2)                               // {1=[1, 3, 5], 0=[2, 4]}
r.groupBy(x -> x % 2, x -> x * 10)                  // {1=[10, 30, 50], 0=[20, 40]}; what each element adds
r.countBy(x -> x % 2)                               // {1=3, 0=2}
r.partition(x -> x > 3)                             // [[4, 5], [1, 2, 3]]
r.sortedBy(x -> -x)                                 // [5, 4, 3, 2, 1]
r.sortedByDescending(x -> x)                        // [5, 4, 3, 2, 1]
r.sortedWith((a, b) -> b - a)                       // [5, 4, 3, 2, 1]
r.maxBy(x -> x % 4)                                 // 3
r.minBy(x -> x % 4)                                 // 4
r.sumBy(x -> x * 2)                                 // 30
r.count(x -> x > 3)                                 // 2
r.find(x -> x > 3)                                  // 4
r.flatMap(x -> [x, x])                              // [1, 1, 2, 2, ...]
r.mapNotNull(x -> if x > 3 { x } else { null })     // [4, 5]
r.associateBy(x -> "k" + x)                         // {k1=1, k2=2, ...}
r.associateWith(x -> x * x)                         // {1=1, 2=4, ...}
r.toMap(x -> new Pair(x, x * x))                    // {1=1, 2=4, ...}
r.join(", ")                                        // "1, 2, 3, 4, 5"
r.reduce((a, b) -> a * b)                           // 120
r.fold(100, (a, x) -> a + x)                        // 115; the same as foldl
r.first()                                           // 1
r.last()                                            // 5
r.take(2)                                           // [1, 2]
r.drop(2)                                           // [3, 4, 5]
r.takeLast(2)                                       // [4, 5]
r.dropLast(2)                                       // [1, 2, 3]
r.scan(0, (a, x) -> a + x)                          // [0, 1, 3, 6, 10, 15]
r.takeWhile(x -> x < 3)                             // [1, 2]
r.dropWhile(x -> x < 3)                             // [3, 4, 5]
r.chunked(2)                                        // [[1, 2], [3, 4], [5]]
r.windowed(4)                                       // [[1, 2, 3, 4], [2, 3, 4, 5]]
r.windowed(3, 2)                                    // [[1, 2, 3], [3, 4, 5]]; each window starts 2 later
r.zipWithNext((a, b) -> b - a)                      // [1, 1, 1, 1]; without a function, pairs of neighbours
r.splitAt(2)                                        // Pair([1, 2], [3, 4, 5])
r.zip(["a", "b"]).size                              // 2 pairs: Pair(1, a), Pair(2, b)
r.zip(["a", "b"], (n, s) -> s + n)                  // [a1, b2]
r.withIndex()                                       // {0=1, 1=2, ...}
r.mapIndexed((i, x) -> i * x)                       // [0, 2, 6, 12, 20]
r.forEachIndexed((i, x) -> println(i + ": " + x))
r.onEach(x -> println(x))                           // calls the function, then gives the elements on
r.indexOfFirst(x -> x > 3)                          // 3
r.lazy()                                            // the same values, one at a time: see Lazy above
r.indexOfLast(x -> x < 3)                           // 1; -1 when no element is accepted
r.findLast(x -> x < 3)                              // 2; null when no element is accepted
r.reverse()                                         // [5, 4, 3, 2, 1]
r.reversed()                                        // the same; works on Java 17 too
r.filterIsInstance(Circle::class)                   // the elements that are a Circle, as a List[Circle]
r.distinct()                                        // [1, 2, 3, 4, 5]
r.distinctBy(x -> x % 2)                            // [1, 2]; the first element for each key
r.parallelMap(x -> x * x)                           // [1, 4, 9, 16, 25]; as map, several at a time
r.filterNot(x -> x > 3)                             // [1, 2, 3]
r.chunkWhile((a, b) -> b % 3 != 0)                  // [[1, 2], [3, 4, 5]]; a new list starts where it is false
r.combinations(2)                                   // [[1, 2], [1, 3], ...]; each way to choose 2, 10 in all
r.permutations()                                    // each order of the elements; n! lists, so for a few elements only
r.maxOf(x -> x * 2)                                 // 10; the value, where maxBy gives the element
r.minOf(x -> x * 2)                                 // 2; null when there are no elements, as for maxOf
r.toSet()                                           // the elements as a Set
r.any(x -> x > 4)                                   // true; the same as exists
r.all(x -> x > 4)                                   // false; the same as forAll
r.none(x -> x > 9)                                  // true
r.averageBy(x -> x * 2)                             // 6.0
r.mkString("-")                                     // "1-2-3-4-5"
r.contains(3)                                       // true
r.isEmpty()                                         // false
r.isNotEmpty()                                      // true
```

`maxBy`, `minBy`, `find`, `first`, `last` y `reduce` devuelven aquí `T?`: null cuando no existe ese elemento. `take`, `takeWhile` y `first` no leen más de lo necesario.

Los elementos con un orden natural se pueden ordenar, y los números tienen media. Sin elementos, `min` y `max` lanzan `NoSuchElementException` y `average` es `0.0`:

```onion
val r = 1..5
r.sorted()              // [1, 2, 3, 4, 5]
r.sortedDescending()    // [5, 4, 3, 2, 1]
r.min()                 // 1
r.max()                 // 5
r.minOrNull()           // 1
r.maxOrNull()           // 5
r.isSorted()            // true; false when an element is greater than the next
r.average()             // 3.0
```

Elementos que pueden ser null y filas de una tabla:

```onion
val found: List[Int?] = [1, null, 3]
val known: List[Int] = found.filterNotNull()    // [1, 3]
[[1, 2], [3, 4]].transpose()                    // [[1, 3], [2, 4]]; rows of different lengths throw
```

<!-- en: 649832d2be -->
### `map`, `filter` y `toList` sobre una List o un Set

`List` y `Set` tienen su propio `map`, `filter` o `toList`. A cuál llega una llamada depende del tipo declarado del receptor:

| Tipo declarado | `map`, `filter` | `toList` |
|---------------|-----------------|----------|
| `Set`, `HashSet`, `TreeSet` u otra clase Set | un `Set` nuevo | una `List` nueva |
| Todo lo demás: `List`, `ArrayList`, `Range`, `ArrayDeque`, `Iterable`, ... | una `List` nueva | una `List` nueva |

<!-- en: e20263a5ab -->
### Un método de colección devuelve una colección nueva que puedes modificar

Esto vale para todos los métodos de colección llamados sobre un valor: `xs.take(2)`, `m.keys()`, `s.union(t)`. El receptor nunca cambia. Los resultados anidados (`groupBy`, `partition`, `zip`, `chunked`) también son nuevos y modificables.

```onion
val xs: List[Int] = [1, 2, 3]
val ys = xs.map { x -> x * 2 }
ys.add(8)                           // ys is [2, 4, 6, 8]; xs is unchanged
```

- **Las fábricas inmutables de Java son la excepción.** Lo que devuelven no se puede modificar.
- **Para un resultado de solo lectura,** envuélvelo: `java.util.Collections::unmodifiableList(xs.take(2))`.

`exists`, `forAll` y `foldl` son iguales para cualquier receptor.

<!-- en: d371f72d27 -->
### `fold`, `reduce` y `foldl` parten de tu valor

El resultado de `xs.fold(init, f)`, `xs.reduce(init, f)` y `foldl` es el valor inicial o un valor que devolvió `f`. Cuando el valor inicial es un primitivo no nulo y la lambda solo devuelve primitivos, el resultado no es null, y asignarlo a un `Int` no da `[W0015]`:

```onion
val total: Int = xs.fold(0) { a, b -> a + b }        // no warning
val t: Int = keys.fold(0) { a, k -> m.get(k) }      // [W0015]: Map.get can return null
```

Una lambda que devuelve `null` sigue recibiendo `[W0012]`, y un valor inicial que admite null (`Int?`) sigue siendo `E0070`. `[W0015]` se mantiene para una lambda que devuelve un valor de Java como `m.get(k)`, para un valor de función que no es una lambda y para otros métodos estáticos genéricos como `Objects::requireNonNullElse`.

<!-- en: d9ec230867 -->
### Ordenar una List

```onion
val xs: List[Int] = [3, 1, 2]
xs.sort()                             // [1, 2, 3]; a new mutable List, xs is unchanged
xs.sort((a, b) -> b - a)              // xs is now [3, 2, 1]: java.util.List's own method, in place
val ys = xs.sort((a, b) -> a - b)     // [E0000]: that method returns void
```

- `xs.sort()` usa el orden natural de los elementos. Deben ser `Comparable`: `[new Object()].sort()` es un error de compilación.
- Para una copia ordenada por una clave, usa `xs.sortedBy { x -> key }`.

<!-- en: 6106aa0628 -->
## Módulo Option

Lo ofrece `onion.Option`.

- `Option::some(value)` / `Option::none()` / `Option::of(value)`
- `opt.isDefined()` / `opt.isEmpty()` / `opt.get()`: `get()` lanza `NoSuchElementException` con `None`
- `opt.getOrElse(defaultValue)` / `opt.orElseGet(() -> default)` / `opt.orNull()`
- `opt.orElseThrow()` / `opt.orElseThrow(() -> customException)`
- `opt.orElse(otherOption)`
- `opt.map(f)` / `opt.flatMap(f)` / `opt.filter(predicate)` / `opt.forEach(action)`
- `opt.contains(value)` / `opt.exists(predicate)`
- `opt.fold(() -> ifEmpty, v -> ifPresent)`: lo reduce a un solo valor
- `opt.toList()`: lista de cero o un elemento

<!-- en: 49fd21b570 -->
## Módulo Result

Lo ofrece `onion.Result`.

- `Result::ok(value)` / `Result::err(error)`
- `Result::ofNullable(value, errorIfNull)` / `Result::trying(operation)`
- `Result::all(results)`: un `Ok` con todos los valores en orden, o el primer `Err`: `Result::all(lines.map(parse))`
- `res.isOk()` / `res.isErr()` / `res.get()` / `res.getError()`: `get()` lanza una excepción con `Err`, `getError()` la lanza con `Ok`
- `res.map(f)` / `res.mapError(f)` / `res.flatMap(f)` / `res.toOption()`
- `res.getOrElse(default)` / `res.orElseGet(() -> default)` / `res.orNull()`
- `res.getOrThrow()` / `res.getOrThrow(e -> customException)`: lanza el error (envuelto si no es un `Throwable`) o la excepción que da la función
- `res.forEach(action)` / `res.forEachError(action)`
- `res.fold(e -> ifErr, v -> ifOk)`: lo reduce a un solo valor
- `res.recover(e -> value)` / `res.recoverWith(e -> otherResult)`: se recupera de un `Err`
- `res.exists(predicate)` / `res.toList()`
- Comparación por casos: `case o: Result.Ok` / `case e: Result.Err`, y luego `o.value()` / `e.error()`, con los argumentos de tipo del valor comparado; un `match` con los dos casos es exhaustivo (consulta [tipos anidados de Java](../guide/control-flow.md#matching-nested-java-types)). `Option.Some`/`Option.None` y `Outcome.Ok`/`Outcome.Bad` se comparan igual.

<!-- en: fd906bcfc4 -->
## Módulo Future

Lo ofrece `onion.Future`. Representa cálculos asíncronos.

<!-- en: 53885aa99e -->
### Crear Futures

```onion
// Already completed with a value
val done: Future[Int] = Future::successful(42)

// Already failed
val fail: Future[Int] = Future::failed(new RuntimeException("error"))

// Run async on background thread
val async: Future[String] = Future::async { compute() }

// Async with exception handling
val safe: Future[Int] = Future::asyncThrowing {
  riskyOperation()
}

// Delay
val delayed: Future[Void] = Future::delay(1000L)  // 1 second
```

Una espera de cero o negativa termina al instante, así que `Future::delay(deadline - Timing::millis())` es seguro aunque el plazo ya haya pasado.

**En Java 21 o posterior, cada tarea de `Future::async` tiene un hilo virtual.** Decenas de miles de tareas pueden esperar a la vez, y una tarea puede hacer `await` de otras que ella inició.

- Antes de Java 21, las tareas comparten un hilo por núcleo. Allí, que sean pocas las tareas que se esperan entre sí, o usa un `Concurrent::pool`.
- `ONION_JAVA_OPTS=-Donion.future.virtualThreads=false` vuelve a los hilos compartidos.
- `Future::delay` no ocupa ningún hilo mientras espera, en ninguna versión.

<!-- en: b949229f49 -->
### Métodos de transformación

```onion
val f: Future[Int] = Future::successful(10)

// Transform the value
f.map((x: Int) -> { return x * 2; })  // Future[Int] = 20

// Chain async operations
f.flatMap((x: Int) -> { return Future::successful(x + 1); })

// Filter (fails if predicate false)
f.filter((x: Int) -> { return x > 0; })

// Alias for flatMap (used by do notation)
f.bind((x: Int) -> { return Future::successful(x); })
```

<!-- en: 248f8a1954 -->
### Tratamiento de errores

```onion
val f: Future[Int] = Future::failed(new RuntimeException("oops"))

// Recover with value
f.recover((e: Throwable) -> { return 0; })

// Recover with another Future
f.recoverWith((e: Throwable) -> { return Future::successful(42); })

// Transform error
f.mapError((e: Throwable) -> { return new CustomException(e); })
```

<!-- en: 0ccd2f943c -->
### Callbacks

```onion
val f: Future[String] = Future::async { "result" }

f.onSuccess((value: String) -> { IO::println(value); })
f.onFailure((error: Throwable) -> { IO::println(error); })
f.onComplete(
  (value: String) -> { IO::println("ok: " + value); },
  (error: Throwable) -> { IO::println("err: " + error); }
)
```

<!-- en: bd61b33385 -->
### Operaciones bloqueantes

```onion
val f: Future[Int] = Future::successful(42)

f.await()              // Block and get result (throws on failure)
f.awaitTimeout(5000L)  // Block with timeout in ms
f.getOrElse(0)         // Get result or default on failure
```

<!-- en: 8dcb41015d -->
### Un límite de tiempo

`f.timeout(limit)` es un Future que falla con una `TimeoutException` cuando `f` no tiene resultado a tiempo. A diferencia de `awaitTimeout`, no bloquea nada, así que la respuesta se puede dar en la cadena:

```onion
val price: Future[Int] = Future::async { askShop() }
  .timeout(duration"2s")          // or timeout(2000L), in milliseconds
  .recover { e -> 0 }
```

La tarea en sí no se detiene. Solo se deja de esperar su resultado.

<!-- en: aa8c88ab94 -->
### Consultas de estado

```onion
f.isCompleted()  // true if done (success or failure)
f.isSuccess()    // true if completed successfully
f.isFailure()    // true if completed with error
```

Son **no bloqueantes**: informan del estado *actual* del future, así que uno que sigue en marcha da `false` tanto en `isSuccess()` como en `isFailure()`. Para esperar el resultado, usa `await()`/`getOrElse()` (o `onSuccess`/`onFailure`/`recover`) en vez de consultar `isFailure()` una y otra vez.

<!-- en: 0c0dba28b0 -->
### Combinar Futures

```onion
val f1: Future[Int] = Future::successful(1)
val f2: Future[Int] = Future::successful(2)

// Zip into tuple-like array
f1.zip(f2)  // Future[List[Object]] = [1, 2]

// Race: first to complete wins
f1.race(f2)

// Wait for all
Future::all(f1, f2, f3)  // Future[List[Int]] = [1, 2, 3]
Future::all([f1, f2, f3])  // same, but takes a List[Future[T]] built at runtime

// First to complete
Future::first(f1, f2, f3)  // or a List[Future[T]]
```

<!-- en: 1458b55daf -->
### Conversiones

```onion
val f: Future[Int] = Future::successful(42)

f.toOption()  // Option[Int] - Some(42) or None (blocks)
f.toResult()  // Result[Int, Throwable] (blocks)
f.underlying() // Java CompletableFuture for interop

// The reverse direction: wrap a Java CompletableFuture as a Future
val cf: java.util.concurrent.CompletableFuture[Int] = someJavaApi()
val wrapped: Future[Int] = Future::fromCompletableFuture(cf)
```

<!-- en: f3f2542bf9 -->
### Soporte de la notación do

Future funciona con la notación do para componer operaciones asíncronas en secuencia:

```onion
val result: Future[Int] = do[Future] {
  x <- Future::async { fetchA() }
  y <- Future::async { fetchB(x) }
  yield x + y
}
```

<!-- en: 9a0e5bb037 -->
## Módulo Rand

Utilidades para generar números aleatorios, en `onion.Rand`.

<!-- en: fd0b8e8a06 -->
### Rand::nextInt / nextLong / nextDouble / nextBoolean

Genera números aleatorios:

```onion
val randomInt: Int = Rand::nextInt()            // Random Int
val randomLong: Long = Rand::nextLong()         // Random Long
val randomDouble: Double = Rand::nextDouble()   // 0.0 to 1.0
val randomBool: Boolean = Rand::nextBoolean()   // Random Boolean
```

<!-- en: 260ca54a1c -->
### Rand::nextInt (con límites)

Genera un entero aleatorio en un rango:

```onion
val dice: Int = Rand::nextInt(6) + 1      // 1 to 6
val percent: Int = Rand::nextInt(100)     // 0 to 99
val d20: Int = Rand::nextInt(1, 21)       // 1 to 20 (min, exclusive max)
```

`max` queda excluido, como en `a..<b`, en `ThreadLocalRandom` de Java y en `Random.nextInt(from, until)` de Kotlin. Así, `Rand::nextInt(0, xs.size)` es un índice válido de `xs`. El `randomInt` de `OnionMath`, cuyo `max` estaba incluido, se eliminó (consulta `docs/migration/pre-1.0.md`).

<!-- en: 5ccd910845 -->
### Rand::nextLong (con límites)

Genera un Long aleatorio en un rango:

```onion
val bigId: Long = Rand::nextLong(1000000L)   // 0 to 999999
```

<!-- en: 5ef452e222 -->
### Rand::nextDouble (con límites)

```onion
val small: Double = Rand::nextDouble(10.0)         // 0.0 to 10.0
val ranged: Double = Rand::nextDouble(1.0, 2.0)    // 1.0 to 2.0
```

<!-- en: d933328eb5 -->
### Rand::choice

Elige un elemento al azar de una lista:

```onion
val colors: List[String] = ["red", "green", "blue"]
val picked: String = Rand::choice(colors)
```

<!-- en: ad08dd44ae -->
### Rand::shuffle

Da una copia de una lista en orden aleatorio:

```onion
val cards: List[String] = ["A", "B", "C", "D"]
val shuffled: List[String] = Rand::shuffle(cards)
```

<!-- en: 9f6d727c0c -->
### Rand::sample

Elige `n` elementos distintos al azar de una lista, sin reemplazo:

```onion
val deck: List[String] = ["A", "B", "C", "D", "E"]
val hand: List[String] = Rand::sample(deck, 3)   // 3 distinct cards
```

`choice`, `shuffle` y `sample` aceptan un `java.util.Random` como último argumento. Con la misma semilla, eligen lo mismo en cada ejecución:

```onion
val random = new java.util.Random(42L)
val order = Rand::shuffle(["A", "B", "C"], random)
```

<!-- en: 125e1f55e5 -->
### Rand::uuid

Genera una cadena UUID aleatoria:

```onion
val id: String = Rand::uuid()   // e.g. "3fa85f64-5717-4562-b3fc-2c963f66afa6"
```

<!-- en: 439935e02b -->
### Rand::token

Crea un secreto que nadie pueda adivinar, para un enlace de restablecimiento o una clave de API:

```onion
val token: String = Rand::token()      // 43 characters, safe in a URL; 256 random bits
val short: String = Rand::token(16)    // from 16 random bytes, the least it accepts
```

<!-- en: a84aa96b84 -->
## Módulo Assert

Aserciones para pruebas, en `onion.Assert`. Lanza `AssertionError` si fallan.

<!-- en: 281ddcbb66 -->
### Aserciones básicas

```onion
Assert::isTrue(x > 0)
Assert::isFalse(list.isEmpty())
Assert::equals(expected, actual)
Assert::notEquals(a, b)
```

Cada una tiene además una sobrecarga que recibe un mensaje de fallo propio como último argumento:

```onion
Assert::isTrue(x > 0, "x must be positive")
Assert::isFalse(hasErrors, "must not have errors")
Assert::equals(expected, actual, "expected and actual should match")
Assert::notEquals(a, b, "a and b should differ")
```

`Assert::equals` sobre textos de varias líneas muestra qué líneas difieren:

```text
The texts differ from line 4 on (- expected, + actual):
    ...
    b
    c
  - d
  + D
    e
```

<!-- en: 20506b35a2 -->
### Aserciones sobre null

```onion
Assert::notNull(result)
Assert::isNull(errorMessage)
```

También aceptan un mensaje de fallo propio:

```onion
Assert::notNull(result, "result must not be null")
Assert::isNull(errorMessage, "errorMessage should be null")
```

<!-- en: 444763b0ee -->
### Fallo explícito

```onion
if invalidState {
  Assert::fail("Should not reach here")
}
```

<!-- en: 88e3f657bb -->
## Módulo Timing

Utilidades para medir tiempo, en `onion.Timing`.

<!-- en: a906f44dcf -->
### Obtener la hora actual

```onion
val startNanos: Long = Timing::nanos()     // High-precision (System.nanoTime)
val startMillis: Long = Timing::millis()   // Wall clock (System.currentTimeMillis)
```

<!-- en: 1c33f4b282 -->
### Medir el tiempo transcurrido

```onion
val start: Long = Timing::nanos()
// ... some operation ...
val elapsedNs: Long = Timing::elapsedNanos(start)      // Elapsed in nanoseconds
val elapsedMs: Double = Timing::elapsedMs(start)       // Elapsed in milliseconds (double, sub-ms precision)
val elapsedMillis: Long = Timing::elapsedMillis(start) // Elapsed in milliseconds since a Timing::millis() start
```

<!-- en: 8e9a6bc8b7 -->
### Dar formato al tiempo

```onion
val nanos: Long = 1234567890L
val formatted: String = Timing::formatNanos(nanos)   // "1.23s"
// Output formats: "123ns", "45.67us", "12.34ms", "1.23s"

val millis: Long = 125000L
val formattedMs: String = Timing::formatMillis(millis)  // "2m5s"
// Output formats: "500ms", "1.23s", "2m30s"
```

<!-- en: 209b21562f -->
### Pausa

```onion
Timing::sleep(1000L)        // Sleep for 1000 milliseconds
Timing::sleepNanos(500000L) // Sleep for 500,000 nanoseconds
```

Una duración de cero o negativa vuelve al instante, así que `Timing::sleep(deadline - Timing::millis())` es seguro aunque el plazo ya haya pasado.

<!-- en: 21faf9bec4 -->
### Medir la ejecución de una función

```onion
// Measure and print execution time, return result
val result: Int = Timing::measure { expensiveOperation() }
// Prints: "Elapsed: 123.45ms"
val result2: Int = Timing::measure("task") { expensiveOperation() }
// Prints: "task: 123.45ms"

// Same, but for a function that returns nothing
Timing::measureVoid { expensiveOperation() }
// Prints: "Elapsed: 123.45ms"
Timing::measureVoid("task") { expensiveOperation() }
// Prints: "task: 123.45ms"

// Get execution time in nanoseconds without printing
val timeNanos: Long = Timing::time { expensiveOperation() }
```

<!-- en: ce3d5cd8bf -->
## Módulo Log

Líneas de registro en la salida de errores, cada una con su hora y su nivel (`onion.Log`).

```onion
Log::info("listening", ["port": 8080])
Log::warn("slow answer", ["ms": 1240, "path": path])
Log::error("could not save " + id, e)      // the stack trace follows
Log::debug("cache: " + cache)              // hidden unless asked for
```

```text
2026-12-22T09:25:23.120+09:00 INFO  listening port=8080
```

Cada nivel recibe un mensaje, o un mensaje y un `Map` de campos. `warn` y `error` reciben además una excepción; `error` acepta campos y excepción a la vez.

El entorno decide qué se muestra, así que el programa no cambia:

| Variable | Valores | Por defecto |
|---|---|---|
| `ONION_LOG` | `debug`, `info`, `warn`, `error`, `off` | `info` |
| `ONION_LOG_FORMAT` | `text`, `json` (un objeto por línea) | `text` |

- `Log::setLevel("debug")` y `Log::setFormat("json")` hacen lo mismo desde el programa, y tienen prioridad.
- `Log::isEnabled("debug")` dice si una línea se mostraría. Úsalo para evitar trabajo costoso.
- Un salto de línea en un mensaje o un campo se escribe `\n`, así que un texto externo no puede falsificar una línea.
- En JSON, las claves propias de la línea son `time`, `level`, `message` y `error`. Un campo con uno de esos nombres se escribe `field.<name>`.

<!-- en: ba6138c321 -->
## Módulo Strings

Utilidades para cadenas (`onion.Strings`, importado automáticamente):

```onion
Strings::split("a,b,c", ",")          // List[String] ["a","b","c"]
"a, b;c".split(re"[,;]\s*")         // List[String] ["a","b","c"]: the parts between the matches
Strings::splitRegex("a1b2c", "[0-9]") // List[String] ["a","b","c"]
Strings::split("a,b,,", ",")          // ["a","b","",""]: trailing empty fields are kept
Strings::join(parts, "-")             // arrays or Lists
Strings::upper(s)
Strings::lower(s)
Strings::trim(s)
Strings::replace(s, "a", "b")
Strings::replaceRegex(s, "[0-9]+", "#")
Strings::startsWith(s, p)
Strings::endsWith(s, p)
Strings::contains(s, sub)      // sub may be one character
Strings::padLeft(s, 8, '0')
Strings::padRight(s, 8, ' ')
Strings::repeat(s, 3)
Strings::times("=", 40)     // the same as "=" * 40
```

Mayúsculas, minúsculas y comprobaciones:

```onion
Strings::capitalize("hello")             // "Hello"
Strings::decapitalize("Hello")           // "hello"
Strings::capitalizeWords("a b c")        // "A B C"
Strings::toCamelCase("user_name")        // "userName"; also from `user-name`, `user name`, `UserName`
Strings::toPascalCase("user_name")       // "UserName"
Strings::toSnakeCase("HTTPServerPort")   // "http_server_port"
Strings::toKebabCase("userName")         // "user-name"
Strings::equalsIgnoreCase(a, b)
Strings::containsIgnoreCase(s, sub)
Strings::count("banana", "a")            // 3
Strings::count("a1b2", (c) -> c.isDigit()) // 2, also `"a1b2".count { c -> c.isDigit() }`
Strings::filter("a1b2", (c) -> c.isDigit()) // "12"
Strings::map("ab", (c) -> c.toUpperCase()) // [A, B], a List
Strings::all("42", (c) -> c.isDigit())    // true: every character passes; also `any`
Strings::any("a1", (c) -> c.isDigit())    // true
Strings::isEmpty("")  // true
Strings::isBlank("   ")  // true
Strings::reverse("abc")                  // "cba"
Strings::lines("a\nb\r\nc")              // List[String] ["a","b","c"]
```

Cuatro métodos de un texto aceptan un literal de expresión regular:

```onion
Strings::matches("a1", re"\w+")                       // true: the whole text; also "a1".matches(re"\w+")
Strings::findAll("a1b22", re"\d+")                    // ["1", "22"]
Strings::replaceAll("a1b22", re"\d+", "#")            // "a#b#"; `$1` is the first group
Strings::replaceAll("a1b22", re"\d+", (m) -> "<" + m[0] + ">")   // "a<1>b<22>"
```

Los caracteres tienen sus propias comprobaciones: `c.isDigit()`, `c.isLetter()`, `c.isLetterOrDigit()`, `c.isWhitespace()`, `c.isUpperCase()`, `c.isLowerCase()`, `c.toUpperCase()`, `c.toLowerCase()` y `c.digit()`, que da el valor de `'7'` como `Int` (-1 si no es un dígito). `'a'.code()` es 97.

Dar forma y descomponer:

```onion
Strings::removePrefix("unhappy", "un")   // "happy"
Strings::substringBefore("a.tar.gz", ".")      // "a", also "a.tar.gz".substringBefore("."); the whole text when there is no separator
Strings::substringAfter("a.tar.gz", ".")       // "tar.gz"
Strings::substringBeforeLast("a.tar.gz", ".")  // "a.tar"
Strings::substringAfterLast("a.tar.gz", ".")   // "gz"
Strings::take("2026-12-24", 4)           // "2026", also "2026-12-24".take(4); n is clamped
Strings::drop("2026-12-24", 5)           // "12-24"
Strings::takeLast("2026-12-24", 2)       // "24"
Strings::dropLast("2026-12-24", 3)       // "2026-12"
Strings::takeWhile("12px", (c) -> c.isDigit()) // "12", also "12px".takeWhile { c -> c.isDigit() }
Strings::dropWhile("12px", (c) -> c.isDigit()) // "px"
Strings::toList("abc")                   // ['a', 'b', 'c'], a List[Char]
Strings::removeSuffix("running", "ing")  // "runn"
Strings::truncate("hello world", 8, "...")   // "hello..."
Strings::center("hi", 6, '*')            // "**hi**"
Strings::ifBlank("   ", "default")       // "default"
Strings::words("  a  b  c ")             // List[String] ["a","b","c"]
Strings::chars("abc")                    // List ["a","b","c"]
Strings::substring("hello", 1)  // "ello"
Strings::substring("hello", 1, 3)  // "el"
Strings::slice("hello", 1..3)            // "ell", what "hello"[1..3] calls; throws outside the string
Strings::indexOf("hello", "l")  // 2
Strings::lastIndexOf("hello", "l")  // 3
```

Conversión que lanza `NumberFormatException` (`"not an integer: \"abc\""`) si la entrada no es válida, con las mismas reglas que las formas seguras ante null de más abajo; también se puede escribir `"42".toInt()`:

```onion
Strings::toInt("42")
Strings::toLong("100")
Strings::toDouble("3.14")
```

Conversión segura ante null (devuelve `null` o un valor alternativo en vez de lanzar una excepción):

```onion
Strings::toIntOrNull("42")               // 42, or null if not an int
Strings::toLongOrNull("100")
Strings::toDoubleOrNull("3.14")
Strings::toIntOr("nope", 0)              // 0
```

`toDoubleOrNull` solo acepta un número decimal corriente o en notación científica (`3.14`, `-2.5e10`); las formas literales de Java como `1d`, `0x1p3`, `NaN` e `Infinity` dan `null`.

La mayoría son también métodos de una cadena: `s.capitalize()`, `s.padLeft(8, '0')`. El `String` de Java tiene algunos métodos con el mismo nombre. Una llamada sobre el valor ejecuta el de Java:

| Llamada sobre un valor | Qué hace | La forma `Strings::` |
|---|---|---|
| `s.split(",")` | recibe una expresión regular, da un `String[]`, descarta los campos vacíos del final | recibe texto normal, da una `List`, los conserva |
| `s.substring(10)` más allá del final | lanza una excepción | da `""` |
| `s.lines()`, `s.chars()` | dan un flujo de Java | dan una `List` |
| `s.repeat(-1)` | lanza una excepción | da `""` |
| `s.isBlank()` | cuenta como blanco cualquier espacio Unicode, como U+2003 | cuenta solo lo que `trim()` quita |
| `s.isEmpty()`, `s.trim()`, `s.contains(x)`, `s.startsWith(x)`, `s.endsWith(x)`, `s.indexOf(x)`, `s.lastIndexOf(x)`, `s.replace(a, b)`, `s.equalsIgnoreCase(x)` | lanzan `NullPointerException` cuando `s` vino de Java y es `null` | tratan `null` como un texto vacío o ausente |

`parts.join("-")` escribe un elemento `null` como `null`. `Strings::join(parts, "-")` lanza `NullPointerException` en ese caso.

<!-- en: ca51fe9223 -->
## Módulo Files

Lectura y escritura de archivos (`onion.Files`). El texto se lee y se escribe en UTF-8 en todos los JDK y plataformas; para otra codificación, `Files::readText(path, charset)` y `Files::writeText(path, content, charset)` reciben un `java.nio.charset.Charset`:

```onion
Files::readText("path.txt")            // whole file as String
Files::readLines("path.txt")           // List[String]
Files::eachLine("big.log") { line -> count(line) }   // for a large file: one line in memory at a time
Files::writeText("out.txt", content)
Files::writeLines("out.txt", lines)    // List[String] -> one line per entry
Files::appendText("out.txt", content)  // appends, creating the file if needed
Files::readBytes(path) / Files::writeBytes(path, bytes)
Files::list("dir")                     // List of entry names
Files::listFiles("dir")                // List of java.io.File entries
Files::glob("dir", "*.on")             // glob-matched names
Files::walk("dir")                     // every file under dir, recursively: relative paths, sorted
Files::delete(path) / Files::exists(path)
Files::isFile(path) / Files::isDirectory(path)
Files::mkdirs(path)                    // creates dir + missing parents
Files::withTempDir { dir -> build(dir) } // a temporary directory for the block, deleted afterwards
Files::replaceText(path, text)         // replaces the file in one step: no reader sees half of it
Files::createTempDir("report")         // a new, empty temporary directory; returns its path
Files::deleteDir(path)                 // deletes the directory and everything in it
Files::size(path)                      // Long, size in bytes (0 if missing)
Files::lastModified(path)              // Long, epoch milliseconds for DateTime (0 if missing)
Files::copy(src, dst)                  // replaces dst if it exists
Files::move(src, dst)                  // rename; replaces dst if it exists
Files::copyDir(src, dst)               // recursive directory copy; rejects dst inside/equal to src
```

Funciones para rutas: nombres de archivo, directorio superior, unión y extensiones:

```onion
Files::getFileName("a/b/c.txt")        // "c.txt"
Files::getParent("a/b/c.txt")          // "a/b"
Files::getAbsolutePath("a/b/c.txt")    // absolute path resolved against the cwd
Files::joinPath("a/b", "c.txt")        // "a/b/c.txt"
Files::ext("report.txt")               // "txt"   (extension, keyword-safe name)
Files::stem("report.txt")              // "report"
Files::withExtension("report.txt", "md")   // "report.md"
```

<!-- en: d6828b2a70 -->
### Vigilar archivos

`Files::watch(path)` dice qué archivos cambian, en un directorio con todo lo que hay debajo, o en un solo archivo:

```onion
Files::watch("src") { changes ->       // runs for each group of changes, and does not return
  println("changed: " + changes)       // changed: [main.on, util/text.on]
}
```

Sin una acción da un `FileWatcher`, que espera cuando se lo pides:

```onion
try (val watcher = Files::watch("src")) {
  val changes = watcher.next()         // waits; the changed files, sorted
  val more = watcher.next(1000L)       // an empty list when nothing changes in a second
}
```

- Una lista contiene los archivos añadidos, cambiados o borrados, con los nombres que les da `Files::walk`.
- Los archivos guardados juntos llegan en una sola lista.
- Lo que empieza por un punto se omite: `.git`, los archivos de intercambio de un editor.
- `watcher.close()` termina un `next()` de otro hilo, con una lista vacía.
- Funciona en una unidad de red y en el directorio montado de un contenedor. Mira los archivos unas diez veces por segundo, y con menos frecuencia cuando son muchos.

<!-- en: 477fe20f4b -->
## Módulo Resources

Las funciones que hay detrás de los literales de cadena con prefijo de Onion (`onion.Resources`). Están en la lista de importaciones estáticas por defecto, así que todas se llaman sin calificar, igual que el literal al que corresponden:

```onion
Resources::file(path)                  // same as file"path" / file(path), a FileResource
Resources::http(url)                   // same as http"url" / http(url), an HttpResource
Resources::re(pattern)                 // same as re"pattern" / re(pattern), a compiled Pattern
Resources::duration(text)              // same as duration"text" / duration(text), a java.time.Duration
```

`file"x"` se convierte en la llamada sin calificar `file("x")`; para una ruta dinámica se usa directamente la función (`file(pathVariable)`). El literal y la función son equivalentes por completo. Lo mismo vale para `http"…"` / `http(url)` y `re"…"` / `re(pattern)`.

`duration"1h30m"` es una duración, escrita con las unidades `w`, `d`, `h`, `m`, `s` y `ms`. Un literal que no lo es da un error de compilación (E0131). Un texto que viene de fuera pasa por `Format::parseDuration`, que da `null` en lugar de lanzar una excepción. Estas llamadas aceptan una duración:

```onion
Timing::sleep(duration"1.5s")
val cleanup = Concurrent::every(duration"1m") { store.purge() }
Future::delay(duration"200ms")
f.timeout(duration"2s")
f.awaitTimeout(duration"2s")
Http::request("GET", url).timeout(duration"5s")
```

<!-- en: f6463ae8a4 -->
## FileResource

El objeto que hay detrás del literal `file"…"` (forma dinámica: `file(path)`), devuelto por `onion.Resources::file`. Reúne una ruta con las operaciones de lectura y escritura de ese archivo; el método que llames decide cómo se interpreta el contenido:

```onion
val f = file"data.csv"
f.path()                               // the underlying path string, "data.csv"
f.exists()                             // Boolean

f.text()                               // whole file as String (UTF-8)
f.lines()                              // List[String]
f.eachLine { line -> println(line) }   // each line, without loading the whole file
f.json()                               // parsed JSON value (see Json::parse)
f.csv()                                // List of List of String (see Csv::parse)
f.xml()                                // Xml::parseBytes of the file
f.toml()                               // Toml::parse of the text
f.yaml()                               // Yaml::parse of the text
f.csvRows()                            // List of Map, header -> value (see Csv::parseWithHeader)

f.write("new content")                 // replaces the file's contents
f.append("more\n")                     // appends, creating the file if needed
```

Los métodos anteriores leen un archivo solo de unas formas fijas. `read(shape)` abre esa lista: la interpretación la pone el `Shape[T]` que pasas, y un fallo de lectura lleva la ruta de este archivo en el `Defect` resultante (así dice *qué archivo* fue):

```onion
val o: Outcome[Config] = file"app.json".read(shape)     // Outcome[T], not an exception
```

`readLossless(shape)` es la versión sin pérdida, la mitad de lectura de una lente de configuración. Junto con `Lossless::edit`/`render` reescribe un valor en su sitio y conserva los comentarios, los espacios y el orden de las claves:

```onion
val lossless: Outcome[Lossless[Config]] = file"app.conf".readLossless(shape)
```

`eachLine(shape)` lee un valor por línea y conserva tanto las líneas que se leyeron bien como los `Defect` de las que no, cada uno con su línea del archivo:

```onion
val results: List[Outcome[Row]] = file"data.log".eachLine(shape)
```

<!-- en: 3c6d2b71f4 -->
## Módulo Json

Lectura y escritura de JSON (`onion.Json`). La representación intermedia son `Map`/`List`/escalares normales de Java (`String`/`Long`/`Double`/`Boolean`/`null`):

```onion
val obj = Json::parse("{\"name\": \"kota\"}")
Json::getString(obj, "name")           // a String?: null if absent; also getInt/getDouble/getBoolean
Json::stringify(obj)
Json::stringifyPretty(obj)

// Building a value to stringify
val m = Json::object()                 // empty Map
m.put("x", 1)
Json::stringify(m)                     // {"x":1}
val a = Json::array()                  // empty List, for JSON array values

// A non-finite Double/Float (NaN, +/-Infinity) stringifies as the JSON literal `null` --
// JSON has no token for one, and Json::parse can never produce one either
Json::stringify(0.0d / 0.0d)           // "null"

// A record serializes as a JSON object of its components, in declaration order,
// recursing into nested records/Lists/Maps the same way a Map's values already do.
record Point(x: Int, y: Int)
Json::stringify(new Point(1, 2))       // {"x":1,"y":2}

// A Set or a Java array is a JSON array too, in iteration order
Json::stringify(args.toList)           // ["a","b"]; Json::stringify(args) gives the same

// Navigable wrapper: index with [] and convert with as-methods
val v = Json::value(jsonText)
v["users"][0]["name"].asString()
```

`getString`/`getInt`/`getLong`/`getDouble`/`getFloat`/`getBoolean`/`getShort`/`getByte` devuelven un valor en caja (boxed) que es `null` cuando falta la clave o el tipo no coincide; asignarlo directamente a un primitivo no nulo lanza `NullPointerException`. `getStringOr`/`getIntOr`/`getLongOr`/`getDoubleOr`/`getFloatOr`/`getBooleanOr(obj, key, default)` devuelven un primitivo con un valor alternativo explícito:

```onion
val obj = Json::parse("{}")
Json::getIntOr(obj, "missing", 42)     // 42, no NPE
Json::getStringOr(obj, "name", "anon") // "anon"
```

En el envoltorio de `Json::value`, una clave que falta o un índice fuera de rango da un `Value` que contiene null, no una excepción. Así, una cadena como `v["users"][99]["name"]` es segura hasta que la conviertes: al final, `asString()`/`asInt()`/etc. devuelven `null`/`0`/`false`. `asInt()`/`asLong()` también dan `0` para un número con decimales (`3.7`) o fuera del rango del tipo, nunca un valor truncado o desbordado. `Value` tiene además `isNull()` (¿el valor interno era `null`?), `size()` (número de elementos de un array u objeto, `0` en otro caso) y `raw()` (el `Map`/`List`/escalar/`null` interno).

`Json::parseOrNull(json)` hace lo mismo que `Json::parse(json)`, pero devuelve `null` ante una entrada mal formada en vez de lanzar `Json.JsonParseException`. Es útil cuando un fallo de lectura es solo otro caso de "no hay valor":

```onion
val obj = Json::parseOrNull("not json")   // null, no exception
```

El anidamiento tiene un límite de 512 niveles. Una entrada más profunda es una `Json.JsonParseException` ("Nesting too deep"), así que `parseOrNull` devuelve `null`.

Cuando sí quieras tratar una entrada mal formada, `Json.JsonParseException` ofrece `getPosition()`, la posición del carácter donde se detuvo la lectura, además del `message()` habitual:

```onion
try {
  Json::parse("{bad json")
} catch e: Json.JsonParseException {
  IO::println(e.message() + " at offset " + e.getPosition())
}
```

`Json::asObject(obj)` y `Json::asArray(obj)` son conversiones seguras sobre la representación normal de `Map`/`List`: devuelven su argumento como `Map`/`List` si el tipo en ejecución coincide, o `null` si no. Son prácticas cuando `Json::get`, `Json::parse` o `Json::parseOrNull` devuelven `Object` y quieres recorrerlo como Map o List:

```onion
val obj = Json::parse("{\"tags\": [\"a\", \"b\"]}")
val tags = Json::asArray(Json::get(obj, "tags"))   // List, or null if "tags" wasn't an array
```

<!-- en: 0e54a302f9 -->
## Módulo Yaml

Lee y escribe YAML 1.2 tal como lo usan los archivos de configuración (`onion.Yaml`). Los valores son los de `Json`: un mapa es un `LinkedHashMap`, una secuencia un `ArrayList`, y los escalares corresponden a los mismos tipos de Java. Un entero mayor que `Long` es un `BigInteger`.

| Lee | Ejemplo |
|---|---|
| Mapas y secuencias anidados | `services:` con `web:` debajo, `- name: a` |
| Colecciones entre corchetes o llaves, también en varias líneas | `[a, b]`, `{x: 1}`, y por tanto JSON |
| Textos en bloque | `run: \|` conserva los saltos de línea, `>` une las líneas; detrás valen `-` y `+` |
| Anclas, alias y fusiones | `&base`, `*base`, `<<: *base` |
| Varios documentos en un mismo flujo | `Yaml::parseAll` |

Lo que no lee es un error con su línea, nunca datos perdidos: una etiqueta (`!!str 5`, `!Ref x`), un ancla en una clave, un mapa o una secuencia como clave, una clave escrita dos veces y un documento que es un solo escalar.

<!-- en: 263ecad1bc -->
### Yaml::parse

```onion
val data = Yaml::parse("name: Alice\nage: 30\ntags: [admin, dev]\n") as Map[String, Object]
println(data["age"])                     // 30, a Long
println(data["tags"])                    // [admin, dev], an ArrayList
val text = Yaml::parse(Files::readText("compose.yaml"))
val same = file"compose.yaml".yaml()     // the same, shorter
```

`Yaml::parse` lee un documento; un segundo es un error. Un texto vacío da un mapa vacío. `Yaml::parseAll(text)` los lee todos en una `List` y omite los documentos sin contenido:

```onion
val manifests = Yaml::parseAll("kind: Service\n---\nkind: Deployment\n")   // two maps
```

| Valor | Tipo |
|---|---|
| nada, `null`, `~` | `null` |
| `true`, `false` | `Boolean` |
| `42`, `-7` | `Long` |
| `3.14`, `1e3` | `Double` |
| `"..."` | `String`, con escapes como `\n` y `\u00e9` |
| `'...'` | `String`, tal cual; `''` es un `'` |
| cualquier otra cosa | `String` |

- Un `#` después de un espacio empieza un comentario, pero no entre comillas: `a: 1 # note` es el número 1, y `b: 'q # no'` es el texto `q # no`.
- Una clave se puede entrecomillar de las mismas formas: `'a: b': 1` tiene la clave `a: b`.
- Un texto que no es YAML lanza `Yaml.YamlParseException`; `getLine()` es la línea, desde 1. `Yaml::parseOrNull(text)` da `null` en su lugar.

```onion
try {
  Yaml::parse("no colon here")
} catch e: Yaml.YamlParseException {
  IO::println(e.message() + " at line " + e.getLine())
}
```

<!-- en: 395609b69d -->
### Yaml::stringify

Escribe un `Map` o una `List`. Lo anidado va dos columnas más adentro, y lo vacío es `{}` o `[]`:

```onion
val service: Map[String, Object] = ["image": "nginx", "ports": ["80:80"], "env": ["DEBUG": true]]
println(Yaml::stringify(service))
// image: nginx
// ports:
//   - "80:80"
// env:
//   DEBUG: true
```

Se entrecomilla una clave o un texto que se leería como otra cosa: con un `:` o un `#`, con aspecto de número o booleano, o que empieza por un indicador como `[` o `*`. Un escalar en el nivel superior, `null`, un NaN o un infinito lanza `IllegalArgumentException`.

<!-- en: 658cbd029b -->
### Garantía de ida y vuelta

`Yaml::parse(Yaml::stringify(m))` es igual a `m` para todo `Map` o `List` que haya dado `Yaml::parse`. Para un registro con `derive!(Yaml)`, `fromYaml(toYaml(v)) == v`.

<!-- en: 420b91fc2a -->
### Uso con `derive!(Yaml)`

`derive!(Yaml)` da a un registro plano `toYaml` y `fromYaml`, que es `null` para un texto que no encaja. Consulta [Registros — derive!](specification.md#derive-record-serde-derivation).

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val cfg = new ServerConfig("localhost", 8080, false)
val yaml = cfg.toYaml()
// "host: localhost\nport: 8080\ndebug: false\n"

val cfg2 = ServerConfig::fromYaml(yaml)   // ServerConfig? — null on parse/convert failure
```

- `fromYamlList(text)` lee una lista de registros. Omite los elementos que no encajan.
- `derive!(Json, Yaml)` da los dos formatos:

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

val u = new User("ko", 3)
val viaJson = User::fromJson(u.toJson())   // == u
val viaYaml = User::fromYaml(u.toYaml())  // == u
```

<!-- en: b30db183f3 -->
## Módulo Toml

Lee y escribe TOML 1.0, el formato de `onion.toml`, `Cargo.toml` y `pyproject.toml` (`onion.Toml`). También lee lo que añade TOML 1.1, como una tabla en línea repartida en varias líneas.

| TOML | Onion |
|---|---|
| tabla, tabla en línea | `LinkedHashMap[String, Object]` |
| lista, `[[tables]]` | `ArrayList[Object]` |
| texto, entero, decimal, booleano | `String`, `Long`, `Double`, `Boolean` |
| fecha, hora, ambas, ambas con desfase horario | `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime` |

```onion
val data = Toml::parse("title = \"x\"\n[server]\nport = 8080\n")
val server = data["server"] as Map[String, Object]
println(server["port"])                     // 8080, a Long
val project = file"onion.toml".toml()       // reads a file
```

- Un texto que no es TOML lanza `Toml.TomlParseException`; `getLine()` es la línea. `Toml::parseOrNull(text)` da `null` en su lugar.
- Para leer un archivo como registros e informar de todos los errores, usa [`shape doc = toml`](../guide/shapes.md).

`Toml::stringify(table)` escribe un `Map`. Los mapas anidados pasan a ser `[tables]`, y las listas de mapas, `[[tables]]`:

```onion
val table: Map[String, Object] = ["name": "x", "server": ["port": 8080], "jobs": [["id": 1], ["id": 2]]]
println(Toml::stringify(table))
// name = "x"
//
// [server]
// port = 8080
//
// [[jobs]]
// id = 1
//
// [[jobs]]
// id = 2
```

TOML no tiene null. Una entrada cuyo valor es `null` se omite, y un `null` en una lista lanza `IllegalArgumentException`.

<!-- en: dc1c197032 -->
## Módulo Xml

Lee y escribe XML (`onion.Xml`), como un feed, una factura o un `pom.xml`.

```onion
val feed = Xml::parse("<feed><item id=\"1\"><title>First</title></item></feed>")
foreach item in feed.all("item") {
  println("" + item.attribute("id") + ": " + item.textOf("title"))     // 1: First
}
val pom = file"pom.xml".xml()                   // reads a file, in the encoding it names
```

`Xml::parse` da la raíz, un `Xml.Element`:

| Método | Qué da |
|---|---|
| `e.name()` | El nombre, con su prefijo, como en `svg:rect` |
| `e.attribute(name)`, `e.attributes()` | Un atributo (o `null`), o un `Map` con todos |
| `e.child(name)` | El primer elemento directamente dentro con ese nombre, o `null` |
| `e.children()`, `e.children(name)` | Los elementos directamente dentro, todos o los que tienen ese nombre |
| `e.all(name)` | Todos los elementos con ese nombre que hay dentro, a cualquier profundidad |
| `e.text()` | Todo el texto que hay dentro |
| `e.textOf(name)` | El texto de `child(name)`, o `null` |
| `e.nodes()` | Los elementos y textos directamente dentro, en orden |

Para escribir XML, construye elementos. Un atributo o un nodo puede ser cualquier valor; `&` y `<` se escapan:

```onion
val order = new Xml.Element("order", ["id": 7], [new Xml.Element("note", ["fast & safe"])])
println(Xml::stringify(order))      // <order id="7"><note>fast &amp; safe</note></order>
println(Xml::pretty(order))         // the same over several lines
```

- Se puede leer sin peligro el XML de un desconocido. `Xml::parse` nunca abre un archivo ni una dirección que nombre el texto, y rechaza las entidades que el texto define.
- Un texto que no es XML lanza `Xml.XmlParseException`; `getLine()` es la línea. `Xml::parseOrNull(text)` da `null` en su lugar.
- `Xml::parseBytes(bytes)` lee bytes en la codificación que indica el documento, como Shift_JIS.
- `Xml::escape(text)` escapa un texto para un XML que el propio programa compone.
- Los comentarios y las instrucciones de procesamiento se omiten.

<!-- en: 522157c278 -->
## Módulo Config

Lee ajustes en JSON mediante rutas con puntos, y las variables de entorno pueden sustituirlos (`onion.Config`). Para YAML o TOML, usa [`Yaml`](#yaml-module) o [`Toml`](#toml-module):

```onion
val config = Config::loadJson("config.json")          // reads + parses a JSON file
val config2 = Config::parseJson("{\"port\": 8080}")   // parses a JSON string directly

Config::get(config, "database.host")                   // raw value, or null if not found
Config::getString(config, "database.host", "localhost")
Config::getInt(config, "database.port", 5432)         // the default if the number is a fraction or out of Int range
Config::getLong(config, "database.maxConnections", 10L)
Config::getDouble(config, "database.timeout", 30.0)
Config::getBoolean(config, "database.ssl", false)
```

Una ruta atraviesa objetos y listas. Un número en ella es un índice de una lista:

```onion
val config = Config::parseJson("{\"users\": [{\"name\": \"Alice\"}, {\"name\": \"Bob\"}]}")
Config::getString(config, "users.0.name", "unknown")   // "Alice"
```

La configuración puede ser cualquier `Map` y `List`, no solo JSON leído. Un mapa creado con un literal o un `HashMap` de Java funciona igual.

Una clave que falta, un índice fuera de rango y un valor de otro tipo dan el valor por defecto. Los métodos numéricos leen también un número escrito como texto. `hasPath` dice si existe una ruta:

```onion
Config::hasPath(config, "database.host")   // true / false
```

`getEnv` lee una variable de entorno. `getWithEnvOverride` lee una ruta, pero la variable gana cuando está definida:

```onion
Config::getEnv("PORT", "3000")
Config::getWithEnvOverride(config, "database.host", "DB_HOST", "localhost")
```

`Config::env` lee varias variables en un registro, según su shape JSON:

```onion
record Settings(databaseUrl: String, workers: Int = 4) { shape doc = json }

val settings = Config::env(Settings::doc())   // DATABASE_URL and WORKERS
```

- Un campo es un escalar, una fecha, un enum o un `BigDecimal`, no una lista ni un registro. Solo se puede omitir uno de tipo `T?` o con valor por defecto, y una variable vacía cuenta como no definida.
- Una `IllegalStateException` nombra todas las variables que faltan o no encajan.
- `Config::env(shape, variables)` lee en cambio un mapa, para las pruebas.

<!-- en: 3779ad846f -->
## Módulo Csv

Lectura y escritura de CSV según el RFC 4180, sin dependencias (`onion.Csv`, importado automáticamente). Admite campos entre comillas, comas y saltos de línea dentro de un campo, y comillas dobles duplicadas. Un campo entre comillas sin cerrar lanza `IllegalArgumentException` con la línea donde se abrió la comilla, en vez de tragarse el resto de la entrada.

```onion
val rows = Csv::parse(text)                  // List of List of String
val recs = Csv::parseWithHeader(text)        // List of Map (header -> value)
                                             // a repeated header keeps its last column;
                                             // a different value in an earlier one throws

Csv::column(rows, 0)                          // one positional column
Csv::columnByName(recs, "age")                // one header-named column

val out  = Csv::stringify(rows)               // rows -> CSV text
val out2 = Csv::stringifyWithHeader(recs)     // records -> CSV (inverse of parseWithHeader)
```

<!-- en: 73c797b55d -->
## Módulo Hash

Resúmenes criptográficos y sumas de verificación (`onion.Hash`). Cada función procesa los bytes UTF-8 de una cadena y devuelve un resumen hexadecimal en minúsculas.

```onion
Hash::sha256("password")   // 64-char hex
Hash::sha512(text)         // 128-char hex
Hash::md5(text) / Hash::sha1(text)   // checksums / interop (not collision-safe)
Hash::crc32("123456789")   // "cbf43926", the checksum in a ZIP; it finds accidents, not forgeries
```

Para procesar bytes tal cual, como los de un archivo, usa las variantes `...Bytes`. Su resumen coincide con el de `sha256sum`, incluso si el archivo no es texto UTF-8:

```onion
Hash::sha256Bytes(Files::readBytes("photo.jpg"))   // 64-char hex
Hash::crc32Bytes(Files::readBytes("photo.jpg"))    // 8 hex digits
Hash::md5Bytes(bytes) / Hash::sha1Bytes(bytes) / Hash::sha512Bytes(bytes)
```

Para una contraseña, usa estas dos. Son lentas a propósito y añaden una sal a cada contraseña:

```onion
val stored = Hash::password("open sesame")       // the text to keep
Hash::checkPassword("open sesame", stored)       // true; false when stored is null
```

Para firmar un mensaje con una clave compartida, como hacen los webhooks, usa `Hash::hmacSha256(key, text)`. Compara las firmas con `Hash::same`, que tarda lo mismo sea cual sea el punto en que difieren los textos:

```onion
def isFromPartner(body: String, signature: String, key: String): Boolean =
  Hash::same(Hash::hmacSha256(key, body), signature)
```

`Hash::hmacSha256Bytes(key, bytes)` firma bytes con una clave en bytes.

Cada resumen es también un método de extensión integrado de `String`, así que se puede encadenar en vez de llamarse de forma estática:

```onion
"password".sha256()        // same as Hash::sha256("password")
"x".base64Encode().sha256().substring(0, 8)   // chains with Codec below
```

`Hash::sha256(text)` y los demás resúmenes tratan un texto `null` como vacío.

<!-- en: f990c6bc26 -->
## Módulo Codec

Codificación y decodificación de texto (`onion.Codec`): Base64, hexadecimal y la forma de URL (con porcentajes).

```onion
val enc = Codec::base64Encode("Hello")    // "SGVsbG8="
Codec::base64Decode(enc)                  // "Hello"
Codec::hexEncode("Hi")
Codec::hexDecode("4869")
Codec::urlEncode("a b&c")
Codec::urlDecode(s)
Codec::htmlEscape("<b>T&J</b>")           // "&lt;b&gt;T&amp;J&lt;/b&gt;"; for what a user wrote, shown in a page
Codec::base64UrlEncode("a?b>")            // "YT9iPg", as in a JWT; Codec::base64UrlDecode reads it
```

Para bytes, como los de una imagen, cada forma tiene una pareja que termina en `Bytes`:

| De bytes a texto | De texto a bytes |
|---|---|
| `Codec::base64EncodeBytes(bytes)` | `Codec::base64DecodeBytes(text)` |
| `Codec::base64UrlEncodeBytes(bytes)` | `Codec::base64UrlDecodeBytes(text)` |
| `Codec::hexEncodeBytes(bytes)` | `Codec::hexDecodeBytes(text)` |

- `base64Decode` pasa por alto los espacios en blanco, así que el salto de línea final de un archivo o las líneas de 76 columnas de `base64` se decodifican tal cual. También pasa por alto una marca de orden de bytes al principio (un archivo guardado como "UTF-8 con BOM").
- Una entrada no válida lanza `IllegalArgumentException` y nombra el problema, por ejemplo `invalid Base64 character '!' at index 10` (un carácter invisible o no ASCII se muestra como `U+00A0`) o `invalid % escape at index 3 in "100%zz"`.

También son métodos de extensión integrados de `String`:

```onion
"Hello".base64Encode().base64Decode()   // "Hello"
"Hi".hexEncode()
"4869".hexDecode()
"a b&c".urlEncode()
s.urlDecode()
```

<!-- en: 532ef96087 -->
## Módulo Url

Una dirección web separada en partes, y compuesta sin pegar textos (`onion.Url`).

```onion
val api = Url::of("https://api.example.com/v1")
val page = api.child("users").child("Ann Lee").withQuery("page", 2)
println(page)                    // https://api.example.com/v1/users/Ann%20Lee?page=2

page.host()                      // "api.example.com"
page.port()                      // 443, the scheme's own when none is written
page.segments()                  // ["v1", "users", "Ann Lee"]
page.query("page")               // "2", or null when it is absent
page.resolve("../groups")        // https://api.example.com/v1/groups
```

| Llamada | Resultado |
|---|---|
| `Url::parse(text)` | La dirección, o `null` si el texto no es una con esquema y host |
| `Url::of(text)` | Lo mismo, pero lanza `IllegalArgumentException` |
| `u.scheme()`, `u.path()`, `u.fragment()` | Las demás partes. `path` se queda con sus escapes |
| `u.query()`, `u.queryAll(name)` | La consulta como `Map`; todos los valores de un nombre repetido |
| `u.child(name)` | Un nivel más abajo, sin la consulta. Una `/` en el nombre se escapa; `..` se rechaza |
| `u.withPath(path)`, `u.withFragment(text)` | Otra ruta u otro fragmento |
| `u.withQuery(name, value)`, `u.addQuery(name, value)`, `u.withoutQuery(name)` | Sustituye, añade o quita un valor de la consulta |
| `u.resolve(link)` | Adónde lleva un enlace de esa página |

Una `Url` nunca cambia: cada uno de estos métodos da otra. Pásala a `Http` como texto: `Http::get(u.toString())`.

<!-- en: b5a6d5288a -->
## Módulo Crypt

Cifra un texto o unos bytes con una clave que tienen las dos partes (`onion.Crypt`, AES-256-GCM).

```onion
val key = Crypt::newKey()                       // make it once, keep it in the environment
val hidden = Crypt::encrypt(key, "4111-1111")   // "v1.l40MPCTK..."
Crypt::decrypt(key, hidden)                     // "4111-1111"
```

- `Crypt::decrypt` da `null` cuando la clave es otra o cuando se cambió un solo carácter del texto.
- Cada llamada a `Crypt::encrypt` da un texto distinto, así que dos secretos iguales no parecen iguales.
- El resultado solo tiene letras, dígitos, `.`, `-` y `_`. Cabe en una cookie, una URL o una columna.
- Para bytes, usa `Crypt::encryptBytes(key, bytes)` y `Crypt::decryptBytes(key, hidden)`.
- Un texto que no es una clave lanza `IllegalArgumentException`.
- Para la contraseña con la que alguien inicia sesión, usa `Hash::password`. No se puede revertir.

<!-- en: 9c08332662 -->
## Módulo Stats

Cálculos sobre una lista de números (`onion.Stats`). `sum` es exacta para el tipo de los elementos; los demás cálculos aceptan `List[Int]`, `List[Long]` o `List[Double]` y trabajan en doble precisión.

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.sum()             // 100   (an Int; Stats::sum(xs) is the same call)
Stats::average(xs)   // 25.0       Stats::median(xs)   // 25.0
Stats::min(xs) / Stats::max(xs)    // 10.0 / 40.0
Stats::variance(xs) / Stats::stddev(xs)
Stats::percentile(xs, 95.0)          // 38.5, which 95 % of the numbers do not exceed; 50.0 is the median
Stats::mode(["a", "b", "b"])         // "b", the most frequent value; null for an empty list
Stats::correlation([1, 2, 3], [2.0, 4.0, 6.0])   // 1.0; -1.0 when one falls as the other grows
```

`sum` funciona con listas de `Int`, `Long`, `Double`, `Float`, `BigInteger` y `BigDecimal` (mediante `onion.typeclass.Numeric`). `Int` y `Long` lanzan `ArithmeticException` si hay desbordamiento, `BigDecimal` es exacto y un elemento `null` se salta. Una lista con otro tipo de elemento (`Short`, `Number`) es E0119; escribe `xs.sumBy { x -> x.doubleValue() }`. Para el total de una lista de `Int` como `Double`, escribe `(xs.sum() as Double)`.

`xs.min()` y `xs.max()` son otros métodos, los de la propia lista. Dan el tipo de los elementos y lanzan `NoSuchElementException` si la lista está vacía. `Stats::min` y `Stats::max` dan un `Double`, y `0.0` para una lista vacía:

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.min()             // 10   (Int — the list's own min, not onion.Stats::min)
Stats::min(xs)       // 10.0 (Double, and 0.0 rather than a throw for [])
```

<!-- en: 09e6753e9f -->
## Módulo Format

Formato legible e independiente de la configuración regional (`onion.Format`): separadores de miles, decimales, tamaños y duraciones. Para separar los miles de un número entero, usa `Format::integer`; `Format::number` separa los de un `Double` y lo redondea a un número fijo de decimales.

```onion
Format::integer(1234567)          // "1,234,567"  (thousands separator / digit grouping)
Format::number(1234.5678, 2)      // "1,234.57"
Format::fixed(3.14159, 2)         // "3.14"
Format::percent(0.756, 1)         // "75.6%"; percent(0.756) is "76%"
Format::bytes(1536)               // "1.5 KB"  (1024-based)
Format::duration(3661)            // "1h 1m 1s"
Format::duration(java.time.Duration::ofMillis(2500))   // "2s 500ms"
Format::parseDuration("1h30m")    // a java.time.Duration; also "2d 4h", "1.5s", "250ms", "PT1H30M"; null for "90"
Format::ordinal(21)               // "21st"
Format::format(java.time.LocalDate::of(2026, 12, 24), "d MMM yyyy")   // "24 Dec 2026"; any java.time value; also date.format("...")
```

Dentro de una cadena, escribe el formato después de dos puntos. Es el de `printf`, sin el `%`:

```onion
val price = 1234.5
val n = 42
println("#{price:.2f}")       // 1234.50
println("#{price:,.2f}")      // 1,234.50
println("#{price:,}")         // 1,234.5: the decimals stay as they are
println("#{n:05d}")           // 00042
println("#{n:x}")             // 2a
println("#{0.1256:.1%}")      // 12.6%
println("[#{price,12:.1f}]")  // [      1234.5]: 12 columns wide
```

| Letra | Para |
|---|---|
| `f`, `e`, `%` | cualquier número; `%` multiplica por 100 |
| `d`, `x`, `X`, `o` | números enteros; cualquier otro número lanza `IllegalArgumentException` |

`Format::number(price, ",.2f")` hace lo mismo con un formato guardado en una variable. El separador decimal es siempre `.`, sea cual sea la configuración regional.

Cada función es también un método de extensión integrado de su tipo numérico (`Long` para `integer`/`bytes`/`duration`/`ordinal`, `Double` para `number`/`fixed`/`percent`):

```onion
(1536L).bytes()                   // "1.5 KB"
(3661L).duration()                // "1h 1m 1s"
(21L).ordinal()                   // "21st"
(0.756).percent(1)                // "75.6%"
(3.14159).fixed(2)                // "3.14"
```

<!-- en: 9afda27306 -->
## Módulo Text

Composición de texto para la consola (`onion.Text`): ajuste de línea, sangría y tablas alineadas.

```onion
Text::wrap("a long sentence ...", 40)   // List of wrapped lines
Text::indent("a\nb", "> ")              // "> a\n> b"
Text::dedent("    a\n    b")            // "a\nb"

Text::table([["Name", "Dept"], ["Alice", "Eng"], ["Bob", "Sales"]])
// Name   Dept
// Alice  Eng
// Bob    Sales

// With a header, cells may be of any type, and numbers line up on the right.
Text::table(["Item", "Qty"], [["Apple", 5], ["Melon", 12]])
// Item   Qty
// -----  ---
// Apple    5
// Melon   12
```

`wrap` y `table` miden el ancho en columnas del terminal: un carácter de ancho completo (japonés, chino, coreano) cuenta como dos. `wrap` corta en los espacios y también entre caracteres de ancho completo, así que un texto sin espacios también se ajusta:

```onion
Text::wrap("吾輩は猫である。名前はまだ無い。", 10)
// ["吾輩は猫で", "ある。名前", "はまだ無", "い。"]
```

Un signo de cierre (`。`, `」`) nunca empieza una línea y un paréntesis de apertura (`「`) nunca la termina. El coreano separa las palabras con espacios, así que una palabra coreana nunca se parte: `Text::wrap("나는 학교에 갑니다", 10)` es `["나는", "학교에", "갑니다"]`.

Cada función es también un método de extensión integrado de su receptor (`String` para `wrap`/`indent`/`dedent`, `List` para `table`):

```onion
"a long sentence ...".wrap(40)    // List of wrapped lines
"a\nb".indent("> ")                // "> a\n> b"
[["Name", "Dept"], ["Alice", "Eng"]].table()
```

<!-- en: 0033bf8ce0 -->
## Módulo Proc

Ejecución de procesos desde scripts (`onion.Proc`):

```onion
val r = Proc::capture("git", "status")  // r.status() / r.stdout() / r.stderr() / r.succeeded() / r.failed()
r.lines()                               // stdout as a List[String]
Proc::run("ls", "-la")                  // stdout as String (throws on failure)
Proc::exec("make", "build")             // exit code, output passes through
Proc::run(["git", "log"] + options)     // each of them also takes the command as a List
Proc::captureIn("/tmp", "ls")           // ...In variants set the working directory
Proc::runIn("/tmp", "ls")               // like run, but in the given working directory
Proc::execIn("/tmp", "make", "build")   // like exec, but in the given working directory
```

Cada orden se ejecuta directamente, sin shell: una cadena con tuberías, redirecciones o `&&` llega al sistema operativo tal cual, sin interpretarse. Para usar la sintaxis del shell, ejecuta uno de forma explícita: `Proc::capture("sh", "-c", "ls | wc -l")`.

`Proc::command` construye una orden que necesita algo más que sus argumentos:

```onion
val sorted = Proc::command("sort", "-r")
  .input("b\na\n")              // its standard input; without it, the input is empty
  .env("LC_ALL", "C")           // on top of the inherited variables; null removes one
  .dir("/tmp")                  // working directory
  .timeoutSeconds(5)            // or timeoutMillis(n)
  .run()                        // or capture() or exec(), as above
```

- Cada paso devuelve una orden nueva, así que se puede guardar una y ejecutarla otra vez.
- Una orden que supera su límite de tiempo se detiene, junto con los procesos que inició. Entonces `run()` y `exec()` lanzan una excepción, y `capture()` devuelve un resultado cuyo `timedOut()` es true.

Hay otras dos formas de ejecutarlo que no esperan al final:

```onion
val status = Proc::command("make", "test").eachLine { line -> println("> " + line) }

try (val api = Proc::command("node", "api.js").start()) {
  println(Http::get("http://localhost:3000/health"))
}                                       // stopped here
```

- `eachLine` ejecuta el bloque con cada línea de la salida estándar a medida que llega, y devuelve el estado de salida. Una excepción del bloque detiene el comando.
- `start()` devuelve un `Proc.Running`: `isRunning()`, `pid()`, `await()` (el estado de salida), `stop()` y `timedOut()`. `stop()` termina también los procesos que el comando inició, y a los cinco segundos fuerza el cierre de los que queden.
- `start { line -> ... }` ejecuta además el bloque con cada línea de la salida estándar, en otro hilo: espera ahí el "listening" de un servidor.
- La salida de errores va a la consola, y también la salida estándar de `start()`.

<!-- en: a8fa4fa521 -->
## Módulo Args

Lectura de argumentos de la línea de comandos (`onion.Args`):

```onion
val parsed = Args::parse(args)
parsed.flag("verbose")                  // --verbose
parsed.option("out", "a.out")           // --out path (with default)
parsed.option("out")                    // --out path, or null if absent
parsed.intOption("level", 3)              // default only when absent; "--level x" throws
parsed.positional()                     // List of non-option arguments
```

Llama a `flag`/`option` antes que a `positional()`: `--name value` puede ser una opción, o un indicador más un argumento posicional, y eso se decide al preguntar. Un `positional()` leído antes no tiene ese valor.

<!-- en: 15efa2a1fc -->
## Módulo Cli

Lo que usan un `def main(...)` de nivel superior y una `tool` para leer sus argumentos (`onion.Cli`; consulta [Tools y capacidades](../guide/tools.md)). Para leer argumentos a mano, usa `Args`, más arriba. `Cli` es para un script que quiere las mismas reglas que el código generado:

```onion
import { onion.Cli; }

// spec entries: "name" (positional), "name=" (--name VALUE), "name?" (--name switch)
val args: String[] = Cli::parse(rawArgs, "path,top=,verbose?")

// "name*" takes every argument left, "name*=" is a flag that may be repeated
val more: String[] = Cli::parse(rawArgs, "files*,tag*=")
val files = Cli::listOf("<files>", "String", more[0])       // a List of its values
val levels = Cli::constants("tag", Level::class, Cli::listOf("tag", "String", more[1]))  // of an enum

Cli::parseInt("count", "5")             // typed conversion; exits with a usage
Cli::parseLong("size", "100")           // message (not an exception) on a bad value
Cli::parseDouble("ratio", "3.14")
Cli::parseBoolean("loud", "true")       // accepts true/false only, unlike Boolean::parseBoolean

Cli::rest(rawArgs, 2)                   // trailing positionals from index 2 on, for a String[] rest param
Cli::requireArgs(rawArgs, 1, "<name> [more...]")  // usage-and-exit if fewer than 1 argument given

Cli::kebab("makeSample")                // "make-sample": the flag spelling usage shows
```

Una entrada de indicador coincide con su propio nombre y con su forma kebab-case, así que `"makeSample?"` acepta `--make-sample` y `--makeSample`.

`Cli::tryParse(args, specString)` devuelve un `Outcome[String[]]`. No escribe nada ni termina el programa.

<!-- en: 33da8b06c7 -->
## Métodos de las colecciones

Una lista, un conjunto, un mapa y un array tienen estos métodos sin importar nada:

```onion
xs.map { x -> x * 2 }.filter { x -> x > 0 }
people.sortedBy { p -> p.age() }        // a new List, youngest first
people.sortedBy { p -> [-p.age(), p.name()] }   // oldest first, then by name
```

Una List o un `Pair` como clave se compara parte por parte. Una clave null va primero.

Un array devuelve una `List`, también un `Int[]` o un `Byte[]`: `bytes.map { b -> b & 0xff }` es una `List[Int]`.

<!-- en: c6b033e6dc -->
### Crear una colección

| Para crear | Escribe |
|---|---|
| una lista | `[1, 2, 3]`, o `[]` con un tipo declarado |
| un mapa | `["a": 1]`, o `[:]` con un tipo declarado |
| un conjunto | `[1, 2].toSet`, o `new HashSet[Int]()` |
| enteros consecutivos | `0..<5` (`(0..<5).toList` para una lista) |
| enteros con un paso | `(0..<10).step(2)`, que es `[0, 2, 4, 6, 8]` |
| una entrada de mapa | `new AbstractMap.SimpleEntry[String, String]("name", "Alice")` |
| una lista a partir de un array | `args.toList` |
| una lista que no se puede modificar | `Collections::unmodifiableList(xs)` |

No hay una clase `Colls::` que llamar. `Colls::map(xs, f)` es E0003: escribe `xs.map(f)`.

<!-- en: e802a289f3 -->
### Utilidades para listas, conjuntos y mapas

Todas se pueden encadenar:

```onion
xs.concat(ys)                     // elements of xs followed by elements of ys
xs + ys                           // same as concat (also xs.plus(ys), xs += ys); a new List
xs.associateBy { x -> key(x) }    // Map key -> element; a later element wins a shared key
xs.associateWith { x -> f(x) }    // Map element -> f(element), in order
xs.toMap { x -> new Pair(k, v) }  // Map of the pairs, in order; the later one wins
xs.indexOfFirst { x -> x > 6 }    // index of the first match, or -1
xs.maxOrNull()  // like max()/min(), but null for an empty list
xs.minOrNull()
foreach (i, x) in xs.withIndex() { ... }   // withIndex(): ordered Map index -> element
xs.mapNotNull { x -> f(x) }       // map, without the nulls f gives
xs.filterIsInstance(Circle::class) // the elements that are a Circle, as a List[Circle]
xs.reversed()                     // from the last to the first; also (1..3).reversed()
xs.mapIndexed { i, x -> x + i }   // map with each element's index
xs.forEachIndexed { i, x -> ... } // forEach with each element's index
[[1, 2], [3, 4]].flatten()        // [1, 2, 3, 4] - one level of nesting removed
xs.flatMap { x -> [x, x] }        // maps each element to a list, a set or a range (`1..x`), then flattens one level
                                   // (bind is an alias, used by do[List] { x <- xs; ... })
xs.partition { x -> x > 1 }       // [matching, nonMatching] - two Lists
xs.zip(ys)                        // a List[Pair[A, B]]: `foreach (x, y) in xs.zip(ys)`
xs.zip(ys) { x, y -> x * y }      // the function of each pair
xs.toSet()                        // Set built from xs's elements
xs.distinct()                     // duplicates removed, first-seen order preserved
xs.slice(0, 2)                    // sublist [0, 2), clamped into range
xs.sorted()                       // new List, ascending (elements must be Comparable)
xs.sortedDescending()             // new List, descending
xs.sortedByDescending { x -> x }  // like sortedBy, but descending
xs.head()                         // first element, or null if empty (alias for first)
xs.first()                        // first element, or null if empty
xs.last()                         // last element, or null if empty
xs.tail()                         // all but the first element (throws on an empty list)
xs.take(2) / xs.drop(1)           // first n elements / all but the first n; n is clamped
xs.takeLast(2) / xs.dropLast(1)   // last n elements / all but the last n; n is clamped
xs.takeWhile { x -> x < 3 }       // longest leading run matching the predicate
xs.dropWhile { x -> x < 3 }       // xs with that leading run removed
xs.zip(ys)                        // Pair(x0, y0), Pair(x1, y1), ... - as many as the shorter list has
xs.zip(ys).toMap()                // Map x0 -> y0, ...: from a list of Pair or of Map.Entry; the later one wins
xs.groupBy { x -> x % 2 }         // Map from key to the List of elements with that key
xs.join(", ", "[", "]")           // "[1, 2, 3]" - with a prefix and a suffix
xs.mkString(", ")                 // "1, 2, 3" - joins elements into a String (join is an alias)
xs.isNotEmpty()                   // true - the negation of isEmpty
m.filterMap { k, v -> k == "name" }   // Map with only the matching entries
xs.any { x -> x > 1 }             // true if some element matches
xs.all { x -> x > 0 }             // true if every element matches
xs.none { x -> x > 5 }            // true if no element matches
xs.find { x -> x > 1 }            // first matching element, or null
xs.reduce { a, b -> a + b }       // combined from the left; null for an empty list
xs.forEach { x -> println(x) }    // runs an action per element, returns nothing
xs.count { x -> x > 1 }           // how many elements match
xs.scan(0) { acc, x -> acc + x }  // [0, x0, x0 + x1, ...] - fold that keeps every step
xs.reverse()                      // new List, elements in reverse order
xs.contains(2)                    // true if some element equals 2
xs.isEmpty()                      // true if xs has no elements
xs.size()                         // element count
m.get("key")                      // value for "key", or null if absent
m.containsKey("key")              // true if the map has a "key" entry
args.toList                       // a Java array (e.g. main's String[]) as a List
xs.toIntArray                     // a List[Int] as an Int[]; also toLongArray, toDoubleArray, toByteArray
```

`contains`, `isEmpty`, `size`, `get`, `containsKey` y `forEach` son métodos de Java de la propia colección. Si una lista vino de Java y puede ser `null`, escribe `xs?.forEach(action)`.

<!-- en: d7d4f5d98b -->
### Lotes, ventanas y cálculos con un selector

Estos también se encadenan:

```onion
xs.chunked(3)                     // [[1,2,3],[4,5,6],[7]] - batches of at most 3, last may be smaller
xs.windowed(3)                    // [[1,2,3],[2,3,4],[3,4,5]] - sliding windows, one step at a time
ps.sumBy((p) -> p.age())          // Int - sum of the selector, typed by it as sum is (Long, Double, ...)
ps.averageBy((p) -> p.age())      // Double - average of the selector, 0.0 if empty
ps.maxBy((p) -> p.age())          // the element with the greatest key, null if empty
ps.minBy((p) -> p.born())         // the element with the smallest key: a number, a date, an amount, a string

xs.chunked(2).map { b -> (b as List).size() }   // chains like any other pipeline stage
```

<!-- en: 1895f1992e -->
## Http

Utilidades de cliente HTTP (usa el HttpClient de Java 11+).

<!-- en: badaf40bdc -->
### Peticiones GET

```
Http::get(url): String
Http::get(url, headers): String    // headers: ["Name1", "Value1", ...]
```

<!-- en: 65b7cc1e2b -->
### Peticiones POST

```
Http::post(url, body): String
Http::postJson(url, jsonBody): String    // Sets Content-Type: application/json
Http::post(url, body, headers): String   // headers: as for get
```

<!-- en: 3cc72fd353 -->
### El objeto Response

```
Http::getResponse(url): Response                  // status/body/headers, instead of just the body
Http::getResponse(url, headers): Response         // headers: as for get
Http::postResponse(url, body): Response
Http::postResponse(url, body, headers): Response
```

`Response` tiene los accesores `status(): Int`, `body(): String` y `headers(): List` (`r.status` sin paréntesis llama al mismo método), además de `isOk(): Boolean` (2xx), `isError(): Boolean` (4xx/5xx) y `header(name): String?` (el primer valor de esa cabecera, sin distinguir mayúsculas). Úsalos cuando te importen el código de estado o las cabeceras, no solo el cuerpo.

<!-- en: 77893e94cb -->
### Construir una petición

Para cualquier método, cabeceras propias, un cuerpo y un tiempo límite, construye la petición y envíala con `send()`. `send()` devuelve un `Result[Http.Response, Http.HttpFailure]` (consulta el módulo Result, más arriba), que separa dos desenlaces:

- **`Ok(response)`**: el servidor respondió, *sea cual sea el código de estado*. Un 404 o un 500 también es un `Ok`; comprueba `status`, `isOk()` o `isError()` en el `Response`.
- **`Err(failure)`**: no llegó ninguna respuesta. El `Http.HttpFailure` dice por qué.

```
val r = Http::request("POST", "https://api.example.com/v1/messages")
  .header("content-type", "application/json")
  .header("x-api-key", key)
  .body(json)
  .timeoutSeconds(120)
  .send()                                  // Result[Http.Response, Http.HttpFailure]

if r.isOk() {
  val res = r.get()
  if res.isError() {
    IO::println("the API said no: #{res.status} #{res.body}")
  } else {
    IO::println(res.body)
  }
} else {
  val f = r.getError()
  f.kind() match {
    case "timeout" => IO::println("gave up after 120 s")
    case "connect" => IO::println("could not reach #{f.url()}: #{f.message()}")
    case _ => IO::println("connection broke: #{f.message()}")
  }
}
```

Los dos desenlaces también se pueden comparar por casos. Los tipos salen de los argumentos de tipo del `Result`, así que `ok.value()` es un `Http.Response` y `no.error()` un `Http.HttpFailure`, y el `match` no necesita `case _`:

```
Http::request("GET", url).send() match {
  case ok: Result.Ok => IO::println("HTTP #{ok.value().status}")
  case no: Result.Err => IO::println("no response (#{no.error().kind()})")
}
```

Sirven los combinadores habituales de `Result`. `fold` reduce los dos desenlaces a un valor, `map` actúa sobre la respuesta, y `do[Result]` encadena peticiones y se detiene en la primera que no obtuvo respuesta:

```
val line = r.fold((f) -> "no response: #{f.kind()}", (res) -> "HTTP #{res.status}")
val body = r.map { res -> res.body }.getOrElse("")
val both = do[Result] {
  a <- Http::request("GET", urlA).send()
  b <- Http::request("GET", urlB).send()
  yield a.status + b.status
}
```

Para un script que simplemente deba detenerse si no hay respuesta, usa `sendOrThrow()`. Devuelve el `Response` y vuelve a lanzar la excepción original: `java.net.http.HttpTimeoutException` u otra `java.io.IOException`. En cambio, `send().getOrThrow()` envolvería el texto del fallo en una `RuntimeException`.

```
Http::request(method, url): Http.Request   // method sent as written: "GET", "PUT", "PATCH", ...
  .header(name, value)                     // adds a header (a repeated name is sent twice)
  .headers(pairs)                          // adds ["Name1", "Value1", ...]
  .body(text)                              // UTF-8 body; without one, no body is sent
  .bodyBytes(bytes)                        // a body that is not text
  .timeoutSeconds(n) / .timeoutMillis(n)   // per-request timeout (default: none)
  .send(): Result[Http.Response, Http.HttpFailure]
  .sendOrThrow(): Http.Response            // throws on no response
  .download(path): Long                    // writes the body to a file; its size

Http.HttpFailure                           // a value, never thrown
  .kind(): String                          // "timeout" | "connect" | "io"
  .isTimeout() / .isConnect(): Boolean
  .method() / .url() / .message(): String
  .cause(): Throwable                      // the underlying exception
```

- `kind` es uno de estos valores:
  - `"timeout"`: se agotó el tiempo límite de la petición.
  - `"connect"`: no se estableció la conexión. Incluye rechazo, host desconocido, host inalcanzable, el límite de 30 segundos para conectar y un fallo en la negociación TLS.
  - `"io"`: la conexión se cortó al enviar o recibir.
- Conectar tiene un límite de 30 segundos, haya o no un tiempo límite para la petición.
- Una `Request` es inmutable: cada paso devuelve una nueva, así que se puede compartir y ampliar una petición base con cabeceras de autenticación.
- Los errores de programación no son desenlaces, así que lanzan `IllegalArgumentException` en el paso que los contiene, no en `send()`. Son estos:
  - una URL o un método mal formados
  - un nombre o un valor de cabecera null
  - una cabecera que gestiona el propio cliente del JDK (`Host`, `Content-Length`, ...)
  - un tiempo límite que no es positivo
- Una URL que viene de fuera del programa, como la que escribe un usuario, no es un error de programación. Compruébala antes: `if !Http::isUrl(text) { ... }`. Solo mira el texto, así que el host aún puede estar dentro de tu propia red.
- Efectos: construir es puro. `send()`/`sendOrThrow()` son `net`, y `download` es `net` y `write`. `--plan` sigue los pasos hasta una URL literal y muestra su host (`net api.example.com`).

<!-- en: 8762da3d53 -->
### Cuerpos binarios y descargas

```
Http::getBytes(url): byte[]
Http::download(url, path): Long          // streams to disk; returns the size in bytes
response.bytes(): byte[]                 // on any Http.Response
```

- `getBytes` y `download` lanzan `IOException` con un código distinto de 2xx. Una página de error nunca se guarda como si fuera el archivo.
- `download` nunca tiene el cuerpo entero en memoria. El archivo aparece solo cuando ha llegado completo, así que si se pierde la conexión el archivo antiguo queda como estaba.
- Para una descarga que necesita una cabecera, construye la petición: `Http::request("GET", url).header("Authorization", "Bearer t").download("report.pdf")`.
- `response.body()` decodifica con el juego de caracteres que indica el servidor, y con UTF-8 si no indica ninguno.

<!-- en: 304bc77c80 -->
### Otros métodos

```
Http::put(url, body): String
Http::delete(url): String
```

<!-- en: 4e94fc105a -->
### Cliente WebSocket

`Http::webSocket(url)` abre una conexión en la que ambos lados envían cuando quieren:

```onion
import { onion.Http }

try (val socket = Http::webSocket("wss://example.com/feed", ["Authorization", "Bearer t"])) {
  socket.send("subscribe")
  socket.eachText { text -> println(text) }
}
```

| Método | Hace |
|---|---|
| `send(text)`, `send(bytes)` | envía un mensaje |
| `receive()` | espera el siguiente mensaje, como texto; null cuando la conexión está cerrada |
| `receive(millis)` | se rinde pasado ese tiempo, con null; `isOpen()` distingue los dos casos |
| `receiveBytes()` | el siguiente mensaje como bytes |
| `eachText { text -> }` | se ejecuta con cada mensaje hasta que se cierra la conexión |
| `close()`, `isOpen()`, `closeStatus()` | la termina; si está abierta; el estado con el que el otro lado cerró |

- Las cabeceras son opcionales: nombres y valores alternados.
- Si no hay conexión, es una `IOException`, con el estado cuando el servidor la rechaza (`the server answered 404`).
- Si la conexión se corta, `receive()` lanza una `IOException`. Un final normal da null.
- Los mensajes esperan en orden hasta que los tomas. Con 1000 mensajes en espera, el emisor también tiene que esperar.

<!-- en: c27a663dfd -->
### Utilidades para URL

```
Http::isUrl(str): Boolean                // an absolute http or https URL
Http::encodeUrl(str): String
Http::decodeUrl(str): String            // same as Codec::urlDecode
Http::buildQuery(params): String        // params: alternating keys and values
Http::buildUrl(baseUrl, params): String // appends "?"/"&" + buildQuery(params)
```

<!-- en: 696d5ce6dd -->
### Ejemplo

```
val response: String = Http::get("https://api.example.com/data");
val data: Object = Json::parse(response);

val postResponse: String = Http::postJson(
  "https://api.example.com/users",
  "{\"name\": \"Bob\"}"
);
```

<!-- en: 3cc1c0c1a1 -->
## HttpResource

El objeto que hay detrás del literal `http"…"` (forma dinámica: `http(url)`), devuelto por `onion.Resources::http`. Reúne una URL con los métodos de petición para ese punto de acceso, así que obtener y leer los datos es una sola expresión:

```onion
val h = http"https://api.example.com/users"
h.url()                                // the underlying URL string

h.get()                                // GET, response body as String
h.get(["Authorization", "Bearer t"])   // GET with headers (alternating names/values)
h.getJson()                            // GET, body parsed as JSON (see Json::parse)
h.bytes()                              // GET, response body as byte[]; throws unless 2xx
h.download("users.zip")                // GET to a file, streamed; throws unless 2xx

h.post("body text")                    // POST, response body as String
h.postJson("{\"name\": \"Bob\"}")      // POST with Content-Type: application/json
h.put("body text")                     // PUT, response body as String
h.delete()                             // DELETE, response body as String
```

`read(shape)` hace un GET y lee el cuerpo con el `Shape[T]` que pasas. Un fallo, de transporte o de lectura, lleva esta URL en el `Defect` resultante (así dice *qué punto de acceso* fue):

```onion
val o: Outcome[Config] = http"https://api.example.com/config".read(shape)   // Outcome[T], not an exception
```

`eachLine(shape)` hace un GET y lee un valor por línea del cuerpo. Conserva tanto las líneas que se leyeron bien como los `Defect` de las que no, cada uno con su línea de la respuesta. Un fallo de transporte es un solo defecto, no una excepción:

```onion
val results: List[Outcome[Row]] = http"https://api.example.com/feed".eachLine(shape)
```

`request(method)` da el constructor completo de `Http::request`, ya con la URL de este recurso, para lo que no cubren los métodos anteriores: una cabecera, un tiempo límite, un cuerpo con cualquier método o el código de estado:

```onion
val res = http"https://api.example.com/x".request("GET")
  .header("Authorization", "Bearer t")
  .timeoutSeconds(5)
  .send()                                // Result[Http.Response, Http.HttpFailure]
```

---

<!-- en: 6d1a0c8fca -->
## DateTime

Utilidades de fecha y hora con milisegundos desde la época Unix.

<!-- en: 0a1db92965 -->
### Hora actual

```
DateTime::now(): Long              // Current epoch milliseconds
DateTime::nowString(): String      // ISO format (local timezone)
DateTime::nowString(pattern): String
```

<!-- en: b7a8ecfb8a -->
### Lectura

```
DateTime::parse(isoString): Long
DateTime::parse(dateTime, pattern): Long
```

`parse(isoString)` acepta `2026-11-11`, `2026-11-11T10:00[:00]` (zona local) y un valor con `Z` o con desfase (`2026-11-11T10:00:00+09:00`), que es un instante exacto.

<!-- en: 86885d20b2 -->
### Formato

```
DateTime::format(epochMillis): String
DateTime::format(epochMillis, pattern): String
```

<!-- en: 2e46e64276 -->
### Componentes

```
DateTime::year(epochMillis): Int
DateTime::month(epochMillis): Int       // 1-12
DateTime::day(epochMillis): Int         // 1-31
DateTime::hour(epochMillis): Int        // 0-23
DateTime::minute(epochMillis): Int      // 0-59
DateTime::second(epochMillis): Int      // 0-59
DateTime::dayOfWeek(epochMillis): Int   // 1=Monday, 7=Sunday
DateTime::dayOfYear(epochMillis): Int   // 1-366
```

<!-- en: 7bb9322309 -->
### Aritmética

```
DateTime::addDays(epochMillis, days): Long
DateTime::addHours(epochMillis, hours): Long
DateTime::addMinutes(epochMillis, minutes): Long
DateTime::addSeconds(epochMillis, seconds): Long
DateTime::addMonths(epochMillis, months): Long
DateTime::addYears(epochMillis, years): Long
```

`addDays`, `addMonths` y `addYears` mueven la fecha del calendario y conservan la hora local, incluso al cruzar un cambio de horario de verano. `addHours`, `addMinutes` y `addSeconds` suman tiempo transcurrido.

<!-- en: 453bd32ab3 -->
### Comparación

```
DateTime::diff(time1, time2): Long        // Difference in milliseconds
DateTime::diffDays(time1, time2): Int
DateTime::diffHours(time1, time2): Long   // whole hours / minutes / seconds
DateTime::diffMinutes(time1, time2): Long
DateTime::diffSeconds(time1, time2): Long
DateTime::isBefore(time1, time2): Boolean
DateTime::isAfter(time1, time2): Boolean
DateTime::dayName(epochMillis): String    // "Friday"  (English, locale-independent)
DateTime::monthName(epochMillis): String  // "March"
```

<!-- en: 8e0293152e -->
### Creación

```
DateTime::of(year, month, day): Long
DateTime::of(year, month, day, hour, minute, second): Long
DateTime::today(): Long                 // = startOfDay(now())
DateTime::startOfDay(epochMillis): Long
DateTime::endOfDay(epochMillis): Long
```

<!-- en: d7fed8272b -->
### Ejemplo

```
val now: Long = DateTime::now();
IO::println("Today: " + DateTime::format(now, "yyyy-MM-dd"));

val tomorrow: Long = DateTime::addDays(now, 1);
IO::println("Tomorrow: " + DateTime::format(tomorrow));

val birthday: Long = DateTime::of(1990, 5, 15);
val age: Int = DateTime::diffDays(now, birthday) / 365;
```

---

<!-- en: 37ba999a73 -->
## Net

Sockets TCP. `Http` hace peticiones; este módulo habla cualquier protocolo y acepta conexiones.

<!-- en: 76959cd1ea -->
### Net::connect

```onion
val conn = Net::connect("example.com", 80)
conn.writeLine("GET / HTTP/1.0")
conn.writeLine("Host: example.com")
conn.writeLine("")
IO::println(conn.readAll())
conn.close()
```

`Net::connect(host, port, timeoutMillis)` se rinde al cabo de ese tiempo, en vez de esperar el límite del sistema operativo, que con un paquete perdido puede superar el minuto.

Una conexión lee con `readLine()` (null al final del flujo), `readAll()` (UTF-8, hasta que el otro lado cierra) y `readBytes()`; escribe con `write(text)`, `writeLine(text)` (añade CRLF, que es lo que esperan los protocolos por líneas) y `writeBytes(bytes)`. Cada escritura se envía al momento, así que nada se queda en un búfer. `timeout(millis)` limita la espera de una lectura, `closeWrite()` cierra solo la escritura para indicar el final mientras se sigue leyendo, `close()` se puede llamar varias veces y `conn.isClosed()` dice si ya está cerrada.

<!-- en: 9b6c3e30e0 -->
### Net::listen

```onion
val listener = Net::listen("localhost", 0, 4)   // 0 asks the OS for a free port
IO::println("listening on " + listener.port())

val peer = listener.accept()
peer.writeLine("hello " + peer.remoteAddress())
peer.close()
listener.close()
```

El puerto 0 pide al sistema operativo un puerto libre, y `port()` dice cuál eligió; así se puede probar un servidor sin adivinar un número. Con `"localhost"` queda fuera de la red; con `null` como host escucha en todas las direcciones locales. Para liberar un hilo que espera en `accept()`, cierra el listener; `listener.isClosed()` dice si ya se cerró.

`Net::listen(port)` es la forma corta de ese último caso: escucha en todas las direcciones locales con una cola de 50 conexiones, igual que `Net::listen(null, port, 50)`.

Los fallos llevan la dirección que falló, así que un `catch` en Onion nombra el host en vez de decir solo "connection refused".

---

<!-- en: 1568392534 -->
## Server

Un servidor HTTP/1.1 y WebSocket, escrito en Onion y sin dependencias.

<!-- en: 1151ded1ef -->
### Server::start

```onion
val server = Server::start("localhost", 8080)
server.get("/hello/:name") { req -> Server::text("hi " + req.param("name")) }
server.await()
```

`Server::start(port)` escucha en todas las direcciones locales; `Server::start(host, port)`, en una. El puerto 0 pide uno libre al sistema operativo, y `port()` dice después cuál es. `await()` espera hasta que termina el proceso. `stop()` detiene el servidor; consulta [Detener el servidor](#stopping).

<!-- en: 728911f4e7 -->
### Rutas

Una ruta es un método y una dirección. Un segmento escrito `:name` coincide con cualquier segmento, y `req.param("name")` lo devuelve decodificado:

```onion
server
  .get("/todos/:id") { req -> Server::text("todo " + req.param("id")) }
  .post("/todos") { req -> Server::text(req.body()).withStatus(201) }
  .delete("/todos/:id") { req -> Server::status(204, "") }
```

| Método | Atiende |
|---|---|
| `get`, `post`, `put`, `delete`, `patch` | ese método HTTP; `get` responde también a HEAD |
| `route(method, path, handler)` | cualquier otro método, como `"OPTIONS"` |
| `handle(path, handler)` | todos los métodos |
| `files(prefix, directory)` | los archivos de un directorio (ver más abajo) |
| `spa(directory)` | una aplicación de una sola página: sus archivos, e `index.html` para las direcciones que gestiona ella misma |
| `handleAll(handler)` | lo que no coincidió con nada más |

- **Gana la ruta más literal.** `/todos/new` se elige antes que `/todos/:id`, sea cual sea el orden en que se añadieron.
- **Sin `handleAll`**, una ruta conocida con otro método es un 405 con la cabecera `Allow`, y una ruta desconocida es un 404.
- **Un manejador que lanza una excepción** es un 500. El servidor sigue en marcha.

`handleAll` también sirve para elegir con `match`, cuando las rutas necesitan un patrón:

```onion
server.handleAll((req) -> req.path() match {
  case re"/users/(\d+)" (id) => Server::json("{\"id\":" + id + "}")
  case "/health" => Server::text("ok")
  case _ => Server::notFound()
})
```

<!-- en: 30ab5ba745 -->
### Archivos estáticos

```onion
server.files("/assets", "public")      // GET /assets/app.css is public/app.css
```

- El tipo de contenido sale de la extensión.
- Un directorio responde con su `index.html`.
- Los archivos se envían desde el disco, así que uno grande no llena la memoria.
- No se sirve nada de fuera del directorio: ni con `..` ni a través de un enlace simbólico.
- Un nombre que empieza por punto, como `.env`, es un 404. La excepción es `.well-known`.

`files`, `spa` y `Server::file` no envían más de lo que el cliente necesita:

| El cliente | Recibe |
|---|---|
| ya tiene el archivo (`If-None-Match`, `If-Modified-Since`) | un 304 sin el contenido |
| pide una parte (`Range`), como hace un reproductor de vídeo o `curl -C -` | un 206 con esa parte, o un 416 si no existe |
| pide varias partes a la vez | el archivo entero |

- Un archivo lleva `ETag` y `Last-Modified`, hechos a partir de su fecha y su tamaño.
- Se envía con `Cache-Control: no-cache`: el navegador lo guarda, pero pregunta cada vez si ha cambiado.
- Un archivo con fecha anterior a 1981 no recibe nada de esto. Las compilaciones reproducibles dan esa fecha a todos los archivos, así que no dice nada de la versión.

Para archivos cuyo nombre cambia con el contenido, como en una compilación de Vite, ahorra incluso la pregunta:

```onion
server.use { req, next ->
  val answer = next.handle(req)
  if req.path().startsWith("/assets/") && answer.status() == 200 {
    answer.withHeader("Cache-Control", "public, max-age=31536000, immutable")
  } else { answer }
}
```

<!-- en: 12063746ae -->
### Compresión

El texto, el JSON, los scripts, los SVG y el WebAssembly salen en gzip hacia los clientes que lo aceptan. Vale tanto para archivos como para manejadores y un `WebApi`. Las respuestas de menos de 1 KiB se envían tal cual.

- `server.compress(false)` la desactiva.
- `withHeader("Cache-Control", "no-transform")` deja una respuesta como está. Hazlo cuando una misma respuesta contenga un secreto y texto que un extraño puede elegir: su longitud comprimida revela algo del secreto.
- Un manejador que pone `ETag` o `Last-Modified` en un 200 también obtiene el 304.

<!-- en: 08b380d1cc -->
### Petición

| Método | Devuelve |
|---|---|
| `method()`, `path()` | la ruta va sin la cadena de consulta |
| `param(name)` | lo que coincidió con `:name`; un error si la ruta no tiene ese nombre |
| `longParam(name)` | lo mismo como `Long`; todo lo que no sea un entero es un 404 |
| `params(shape)` | los parámetros de consulta como registro, según su shape `json`; lo que no encaja es un 422 |
| `params()`, `query()` | los parámetros de consulta como `Map`; la cadena de consulta sin procesar, `""` si no hay |
| `body()`, `bytes()` | el cuerpo como texto UTF-8, o tal como se envió |
| `header(name)`, `headers()` | una cabecera o null; todas como `Map` |
| `cookie(name)`, `cookies()` | una cookie o null; todas como `Map` |

El cuerpo se lee entero antes de ejecutar el manejador. Uno de más de 10 MiB es un 413 y no llega a ningún manejador. `server.maxBodySize(bytes)` cambia el límite, y `server.maxBodySize("/videos", bytes)` el de una sola ruta.

<!-- en: 9b7ca06022 -->
### Formularios y subida de archivos

```onion
server.maxBodySize("/photos", 100L * 1024L * 1024L)
server.post("/photos") { req ->
  val form = req.form()
  val photo = form.file("photo")
  if photo == null { throw Server::failure(422, "no photo") }
  photo.saveTo("photos/" + newId() + ".jpg")
  Server::text("saved " + (form.value("title") ?: "it")).withStatus(201)
}
```

| Método | Devuelve |
|---|---|
| `form.value(name)`, `form.values(name)`, `form.names()` | el primer texto de un campo o null; todos; los nombres de los campos |
| `form.file(name)`, `form.files(name)` | el primer archivo de un campo o null; todos |
| `upload.saveTo(path)` | nada; escribe un archivo nuevo |
| `upload.open()`, `upload.bytes()`, `upload.size()` | el contenido como flujo o en memoria; su longitud |
| `upload.fileName()`, `upload.contentType()` | lo que dice el cliente. No te fíes de ninguno de los dos |

- `req.form()` lee `multipart/form-data` y `application/x-www-form-urlencoded`. Cualquier otra cosa es un 415.
- **Un cuerpo largo no llena la memoria.** Si pasa de 1 MiB, espera en un archivo temporal, que se borra al responder. Los archivos de todas las peticiones ocupan como mucho la mitad del espacio libre en disco.
- `req.open()` lee cualquier cuerpo como flujo, y `req.size()` es su longitud.
- Guarda lo que suban con un nombre que elijas tú. El nombre del cliente puede ser cualquier cosa.

<!-- en: 311acb82b8 -->
### Respuestas largas

`Server::stream` escribe el cuerpo poco a poco, así que nunca tiene que caber en memoria:

```onion
server.get("/numbers.csv") { req ->
  Server::stream("text/csv") { out ->
    foreach i in 1..1000000 { out.write((i + "\n").getBytes("UTF-8")) }
  }
}
```

- Se escribe después de que el manejador retorna, así que un cliente lento no ocupa el turno de ningún manejador.
- Si lanza una excepción, la conexión se corta. Así el cliente sabe que el cuerpo no está completo.
- `out.flush()` envía lo que haya hasta el momento.

<!-- en: e9a6bab46e -->
### Detener el servidor

`stop()` deja de aceptar conexiones, espera a las peticiones en curso y después cierra las demás. Los canales de eventos y los WebSockets se cierran primero.

- Espera como mucho 5 segundos; `server.graceSeconds(n)` lo cambia. Lo que no haya acabado entonces se corta.
- Un servidor en `await()` se detiene igual cuando el proceso recibe SIGTERM o Ctrl-C.
- `server.onStop { db.close() }` se ejecuta una vez hecho todo eso. Varias acciones se ejecutan en el orden en que se añadieron; una que lanza una excepción queda en el registro y no frena a las demás.
- Usa un tiempo menor que el que da el sistema antes de matar el proceso: 10 segundos en Docker, 30 en Kubernetes.

<!-- en: 4ce277ea2e -->
### HTTPS

```onion
val server = Server::startHttps(443, Server::certificate("fullchain.pem", "privkey.pem"))
server.redirectHttp(80)          // sends plain HTTP to HTTPS
server.strictTransport(300L)     // tells browsers to use HTTPS only
```

- Los archivos son PEM, como los escriben certbot, acme.sh y mkcert. Una clave con contraseña se rechaza.
- **Un certificado renovado no exige reiniciar.** Los archivos se miran cada minuto. Mientras los nuevos no se puedan leer, sigue el certificado antiguo y el registro dice por qué.
- Habla TLS 1.3, y TLS 1.2 con cifrados que tienen secreto hacia adelante.
- **Los navegadores usan HTTP/2 por sí solos**, y nada cambia para tus manejadores. Una conexión lleva hasta 100 peticiones a la vez. `server.http2(false)` lo desactiva. Los WebSockets y el HTTP sin cifrar siguen en HTTP/1.1.
- `redirectHttp` devuelve el listener del otro puerto, que se detiene con el servidor.
- `strictTransport(seconds)` no se puede retirar hasta que pase ese tiempo. Empieza con uno corto.
- `req.isSecure()` dice si el cliente usó HTTPS; en ese caso `Sessions` marca su cookie como `Secure`.
- `metrics()` tiene `tls_certificate_expires_timestamp_seconds`, para avisarte antes de que caduque.
- Varios nombres: `Server::certificate(...) + Server::certificate(...)`. Cada cliente recibe el certificado del nombre que pide, y el primero si no hay ninguno.

<!-- en: b4bbf416fb -->
### Certificados de Let's Encrypt

```onion
val server = Server::startHttps(443, Server::letsEncrypt("you@example.com", ["example.com"], "certificates"))
server.redirectHttp(80)          // needed: Let's Encrypt looks here for the proof
```

El servidor obtiene el certificado por sí mismo y lo renueva cuando le queda un tercio de su tiempo.

- Los nombres ya deben apuntar a esta máquina, y el puerto 80 debe estar abierto a internet.
- Hasta tener el primer certificado, por lo general unos segundos, se rechazan las conexiones HTTPS.
- **Conserva el directorio**, aquí `certificates`, de un despliegue al siguiente. Contiene la clave de la cuenta y el certificado, y Let's Encrypt limita cuántos da para los mismos nombres en una semana.
- Cuando falla, el registro dice por qué. Vuelve a intentarlo a los 15 minutos, y después cada vez con menos frecuencia.
- Un nombre con asterisco (`*.example.com`) se rechaza: el puerto 80 no puede demostrarlo.
- Al llamar a esta función aceptas las condiciones de Let's Encrypt.
- `Server::acme(directoryUrl, email, names, directory)` usa otra autoridad. Prueba primero con la de ensayo de Let's Encrypt, `https://acme-staging-v02.api.letsencrypt.org/directory`.
- Con varios servidores tras un mismo nombre, obtén el certificado en otro sitio y usa `Server::certificate`.

<!-- en: 025b4bf048 -->
### Registro de accesos

`server.accessLog()` escribe una línea con [`Log`](#log-module) por cada petición, una vez respondida:

```text
2026-12-22T09:25:23.120+09:00 INFO  request id=5f0c2a91b3d4e687 method=GET path=/todos/7 status=200 ms=3 bytes=41 client=127.0.0.1
```

- `ONION_LOG_FORMAT=json` hace de cada línea un objeto JSON, para un recolector de registros.
- Un código de estado 500 o mayor es una advertencia, así que `ONION_LOG=warn` muestra solo esos.
- Una excepción de un manejador es una línea de error con su traza de pila y el mismo `id`.
- `req.id()` da ese `id`, para ponerlo en tus propias líneas: `Log::info("paid", ["id": req.id()])`. Tras `server.behindProxy(true)` es el `X-Request-Id` del proxy, si lo hay.
- `cut=true` significa que el cliente se fue antes de que saliera la respuesta. Una línea `refused` es una conexión que no envió ninguna petición válida.
- La consulta, las cabeceras y las cookies no se escriben, porque pueden contener secretos.

<!-- en: ef024d7ddd -->
### Métricas

`server.metrics()` devuelve recuentos y tiempos en el texto que lee Prometheus. Sírvelo donde solo llegue tu monitorización, por ejemplo en un segundo servidor en `localhost`:

```onion
Server::start("localhost", 9100).get("/metrics") { req -> Server::text(server.metrics()) }
```

| Métrica | Indica |
|---|---|
| `http_requests_total` | respuestas, por `method`, `route` y `status` |
| `http_request_duration_seconds` | un histograma de lo que tardaron, por `method` y `route` |
| `http_requests_refused_total`, `http_requests_cut_total` | peticiones mal formadas o lentas; clientes que se fueron antes de tiempo |
| `http_requests_in_flight`, `http_requests_waiting` | peticiones ahora; las que esperan por `maxConcurrent` |
| `http_connections_open`, `http_websockets_open` | conexiones ahora |
| `jvm_heap_used_bytes`, `jvm_heap_max_bytes` | memoria |

`route` es el patrón de la ruta, como `/todos/:id`, así que nunca hay más series que rutas. Los archivos son `(file)`, las páginas de `spa` `(app)`, `handleAll` `(other)`, y todo lo demás `(none)`.

<!-- en: f7dd44497a -->
### Límites

| Límite | Qué pasa al superarlo |
|---|---|
| 64 manejadores a la vez; `server.maxConcurrent(n)` lo cambia | las demás peticiones esperan su turno |
| 10.000 conexiones abiertas | se cierra la nueva |
| 2500 de ellas para un mismo cliente; `server.maxConnectionsPerClient(n)` lo cambia | se cierra la nueva |
| sin límite de peticiones; `server.limitRequests(600, 60L)` permite a un cliente 600 por minuto | 429 con `Retry-After` |
| 64 KiB de línea de petición y cabeceras | 431 |
| 10 s para la negociación TLS | se cierra la conexión |
| 30 s para las cabeceras, y entre peticiones de una misma conexión | 408, o se cierra la conexión |
| un cuerpo que llega a menos de 1000 bytes por segundo, tras un minuto de margen | 408 |
| cuerpos en recepción que llenan un cuarto del heap | 503 |
| un cliente que recibe menos de 64 KiB de una respuesta más larga en un minuto | se cierra la conexión |

- Sube `maxConcurrent` cuando los manejadores sobre todo esperan a una base de datos o a otro servicio.
- Un cliente lento ocupa una conexión, pero nunca el turno de un manejador.
- **Con Java 24 o posterior, miles de conexiones a la vez cuestan poco:** usan hilos virtuales.
  - Los manejadores cortos también se ejecutan en ellos. Siempre queda al menos un procesador libre de manejadores, así que un cálculo largo no frena a nadie.
  - Cuando los cálculos de otra parte, como los de `Future::async`, ocupan todos los procesadores, el servidor añade hilos en cosa de medio segundo.
  - `ONION_JAVA_OPTS=-Donion.server.virtualThreads=false` los desactiva. Con Java 21 a 23, `=true` los activa, pero entonces los cálculos de `Future::async` pueden frenar el servidor.
- Un cliente es una dirección IPv4 o una red IPv6 /64. Una oficina o una red móvil pueden compartir una dirección, así que deja algo de margen.
- Tras `server.behindProxy(true)`, las conexiones no se cuentan por cliente, y `limitRequests` se guía por `X-Forwarded-For`.
- El límite de conexiones no afecta a esta misma máquina, salvo que lo fijes tú.

<!-- en: 5a48f7bf29 -->
### Respuesta

| Función | Respuesta |
|---|---|
| `Server::text`, `Server::json`, `Server::html` | 200 con texto de ese tipo |
| `Server::bytes(content, contentType)` | 200 con bytes |
| `Server::file(path)` | 200 con un archivo, enviado desde el disco |
| `Server::notFound()` | 404 |
| `Server::status(code, body)` | cualquier otra cosa |
| `throw Server::failure(code, message)` | un error, desde cualquier profundidad dentro de un manejador, como problem JSON |

`Server::file` sirve exactamente la ruta que recibe. Para que el cliente elija el archivo, usa `files`.

Las respuestas son inmutables, así que `withStatus`, `withHeader` y `withCookie` devuelven una nueva:

```onion
val r = Server::json("{\"a\":1}").withStatus(201).withHeader("X-Test", "yes")
```

Construir una respuesta no toca ningún socket, así que se puede probar un manejador por separado: lee la respuesta con `status()`, `body()`, `bytes()` y `header(name)`.

<!-- en: fbaa30d251 -->
### Cookies

```onion
val signedIn = Server::text("hi").withCookie("sid", token)
val forAnHour = Server::text("hi").withCookie(Server::cookie("sid", token).maxAgeSeconds(3600).secure(true))
val signedOut = Server::text("bye").withoutCookie("sid")
```

- Por defecto, una cookie dura hasta que se cierra el navegador, vale para todas las rutas y es `HttpOnly` y `SameSite=Lax`.
- `Server::cookie` devuelve un `Server.Cookie`. Sus pasos son `maxAgeSeconds`, `path`, `domain`, `secure`, `httpOnly` y `sameSite`.
- `req.setCookie(cookie)` pone una desde un manejador que no devuelve `Response`.
- El valor puede ser cualquier texto. Lo que una cookie no admite se codifica con porcentajes, y `req.cookie` lo decodifica.

<!-- en: f1042f4b6c -->
### WebSocket

`server.webSocket(path) { socket -> ... }` define una conexión en la que ambos lados envían cuando quieren:

```onion
server.webSocket("/rooms/:id") { socket ->
  if !rooms.contains(socket.param("id")) { throw Server::failure(404, "no such room") }
  socket.send("welcome")
  socket.onText { text -> socket.send("you said " + text) }
  socket.onClose { println("gone") }
}
```

| Método | Hace |
|---|---|
| `send(text)`, `send(bytes)` | envía un mensaje y retorna enseguida; un cliente demasiado lento se desconecta |
| `onText { text -> }`, `onBytes { bytes -> }` | se ejecuta con cada mensaje, uno tras otro |
| `onClose { }` | se ejecuta una vez, termine como termine la conexión |
| `close()`, `isOpen()` | la termina; si aún acepta mensajes |
| `request()`, `param(name)` | la petición que la abrió |

- El manejador se ejecuta antes de abrir la conexión, y puede rechazarla lanzando `Server::failure`.
- Una página de otro origen se rechaza con 403, porque su navegador enviaría también las cookies del usuario.
- Un mensaje mide como mucho lo que permite `maxBodySize`.
- Para enviar valores con tipos a una página, usa `events` de `WebApi`, que hace todo esto por ti.

<!-- en: ce1baec548 -->
### Filtros

`server.use { req, next -> ... next.handle(req) ... }` se ejecuta alrededor de cada petición. El primero que se añade es el más externo. Un filtro puede responder él mismo o cambiar lo que respondió `next`.

<!-- en: f798451c45 -->
### WebApi

`server.api("/api")` devuelve un `WebApi`, una API JSON cuyos manejadores trabajan con registros:

```onion
val api = server.api("/api")
api.get("/todos").returns(Todo::doc().list()) { req -> store.all() }
api.post("/todos").takes(Draft::doc()).returns(Todo::doc()) { req, draft -> store.add(draft) }
api.delete("/todos/:id").runs { req -> store.remove(req.longParam("id")) }
```

| Método | Hace |
|---|---|
| `get`, `post`, `put`, `patch`, `delete` | empieza una ruta; `takes`, `returns` y `runs` la terminan |
| `query(shape)` | después de `get(path)` y similares: da al manejador los parámetros de consulta como registro |
| `events(path, shape)` | un canal de eventos; `send(value)` envía a todas las páginas que escuchan, `listeners()` las cuenta. Un `{ req -> ... }` final puede rechazar a un oyente lanzando una excepción |
| `events(path, shape, query)` | lo mismo, para páginas que envían parámetros de consulta con tipos; la comprobación es `{ req, query -> ... }` |
| `feed.send(value) { page -> ... }` | envía solo a las páginas que elige la condición, por ejemplo según `page.param("id")` |
| `feed.onOpen { page -> ... }`, `feed.onClose { page -> ... }` | se ejecuta cuando una página empieza a escuchar, y cuando se ha ido; `page.send(value)` envía solo a esa página, `page.request()` es su petición |
| `typescript()`, `javascript()` | el cliente del navegador, con y sin tipos |
| `allowOrigin(origin)` | permite que una aplicación servida desde otro origen llame a la API |

El cliente también se sirve como `client.js` bajo el prefijo. La guía es [Aplicaciones web](../guide/web-apps.md).

<!-- en: 9937bd624b -->
### Sessions

`Sessions[T]` recuerda quién ha iniciado sesión, mediante una cookie. `T` es lo que guarda una sesión, como el id de un usuario:

```onion
val logins = new Sessions[String]()
logins.start(req, "ali")                 // signs in, and sets the cookie
val name: String? = logins.find(req)     // null when nobody is signed in
val sure: String = logins.require(req)   // or answers 401
logins.end(req)                          // signs out
```

| Método | Establece |
|---|---|
| `lifetimeSeconds(n)` | cuánto dura una sesión sin usar; dos semanas si no se indica |
| `cookieName(name)` | el nombre de la cookie; `sid` si no se indica |
| `secure(true)` | `Secure` siempre en la cookie, no solo tras HTTPS |

Las sesiones se guardan en memoria, salvo que se indique un almacén:

- `new Sessions[String](Sessions::database(db))` las guarda en una base de datos, así que sobreviven a un reinicio.
- `Sessions::database(db, shape)` guarda un registro; un tercer argumento da nombre a la tabla.
- Un `Sessions.Store` propio las guarda en cualquier otro sitio.

<!-- en: 45b6797439 -->
### RateLimit

`new RateLimit(times, seconds)` limita con qué frecuencia se puede intentar algo, contando por clave:

| Método | Hace |
|---|---|
| `take(key)` | cuenta un intento; uno de más es un 429 con `Retry-After` |
| `tryTake(key)` | lo mismo, pero devuelve `false` |
| `clear(key)` | pone a cero la clave |

`req.clientAddress()` es una buena clave. Tras `server.behindProxy(true)` es la dirección que indica el proxy, no la del propio proxy.

---

<!-- en: b4431a7a99 -->
## Archive

Zip y gzip (`onion.Archive`). No hay tar.

```onion
Archive::zip("out.zip", ["a.txt", "b.txt"])
Archive::zipDir("site.zip", "site")          // keeps paths relative to "site"
val names = Archive::entries("out.zip")      // without extracting
val written = Archive::unzip("out.zip", "extracted")

Archive::gzipFile("big.log", "big.log.gz")   // streams, rather than reading it all in
Archive::gunzipFile("big.log.gz", "big.log") // and the reverse
val bytes = Archive::gunzip(Archive::gzip(text.getBytes()))
```

- **`unzip` no escribe nada fuera del directorio de destino.** Una entrada llamada `../../.ssh/authorized_keys` (el ataque "zip slip") lanza una excepción cuyo mensaje nombra la entrada.
- `unzip` devuelve rutas absolutas, también con un `targetDir` relativo.
- La hora de las entradas es fija, así que los mismos archivos dan siempre los mismos bytes. Se puede calcular la suma de verificación del archivo y guardarlo en caché.

---

<!-- en: c0aaf2d667 -->
## Concurrent

Hilos, y lo que necesitan para compartir trabajo con seguridad (`onion.Concurrent`).

Un pool tiene un número fijo de hilos normales: úsalo para limitar cuánto se ejecuta a la vez. Para muchas tareas que sobre todo esperan, usa [`Future::async`](#future-module).

<!-- en: 711b488ebb -->
### Varios elementos a la vez

`parallelMap` es `map` con varios elementos en proceso al mismo tiempo:

```onion
val thumbs = files.parallelMap { f -> resize(f) }          // one for each processor
val pages = urls.parallelMap(16) { u -> Http::get(u) }     // at most 16; good for work that waits
```

- Los resultados siguen el orden de la lista.
- Cuando la función lanza una excepción, no se empieza ningún elemento más y esa excepción llega a quien hizo la llamada.

<!-- en: defc5db665 -->
### Pool

```onion
val pool = Concurrent::pool(4)                     // or Concurrent::pool() for one per CPU
val bodies = pool.mapAll(urls, (u) -> Http::get(u))
pool.close()
```

- `mapAll` da los resultados **en el orden de la entrada**, termine quien termine primero. Cuando un elemento falla, espera a los demás y después lanza la excepción.
- Cierra el pool cuando acabes. Uno olvidado no mantiene vivo el programa.

API completa:

- `Concurrent::cpus()`: procesadores disponibles en esta máquina (el tamaño que toma `Concurrent::pool()` sin argumento)
- `pool.size()`: cuántos hilos tiene este pool
- `pool.submit(f)`: ejecuta `f` en un hilo del pool y devuelve un `Future`
- `pool.mapAll(items, f)`: ver más arriba
- `pool.close()`: deja de aceptar trabajo e interrumpe el que está en marcha
- `pool.awaitClose(timeoutMillis)`: deja de aceptar trabajo y espera al que está en marcha; devuelve si todo terminó dentro del tiempo límite

<!-- en: 93c890d766 -->
### Trabajo repetido

```onion
val cleanup = Concurrent::every(60000L) { store.purge() }   // now, then a minute after each run ends
cleanup.close()                                             // waits for the run in progress
```

- Todas las ejecuciones ocurren en un solo hilo, así que nunca se solapan dos.
- Una ejecución que lanza una excepción se registra como error, y la siguiente tiene lugar igualmente.
- `close()` nunca interrumpe una ejecución. `awaitClose(timeoutMillis)` no espera más que ese tiempo, y devuelve si el trabajo ha terminado.
- El propio bloque puede llamar a `close()`: esa ejecución es entonces la última.
- `isClosed()` dice si se cerró. El hilo es un demonio y no mantiene vivo el programa.

<!-- en: c7f51a8fe6 -->
### Counter, Lock, Channel

```onion
val hits = Concurrent::counter()
hits.increment()

val lock = Concurrent::lock()
lock.withLock { /* … */ }         // releases even if the body throws

val chan: Concurrent.Channel[String] = Concurrent::channel(16)   // bounded on purpose
chan.send("work")                   // chan.send(42) is a compile error
val item = chan.receiveTimeout(1000) // a String?, null rather than blocking forever
```

- Prefiere `withLock` a `acquire` y `release`. Si el código entre los dos lanza una excepción, el bloqueo queda tomado y los demás hilos esperan para siempre.
- Un canal siempre tiene un límite, así que un emisor rápido no puede llenar la memoria. Rechaza `null`, que significa "no llegó nada".

API completa:

- `Concurrent::counter()` / `Concurrent::counter(initial)`
- `counter.get()` / `counter.increment()` / `counter.decrement()` / `counter.add(delta)` / `counter.set(next)`
- `counter.compareAndSet(expected, next)`: pone el valor solo si sigue siendo igual a `expected`
- `Concurrent::lock()`
- `lock.withLock(body)`: ver más arriba
- `lock.acquire()` / `lock.release()`: toma y devuelve el bloqueo a mano
- `lock.tryAcquire()`: toma el bloqueo solo si está libre; devuelve si lo tomó
- `lock.isHeld()`: si el bloqueo está tomado en este momento
- `Concurrent::channel(capacity)`: un `Channel[T]`; indica `T` con el tipo declarado (`val c: Concurrent.Channel[String] = ...`) o con `Concurrent::channel[String](capacity)`. Sin indicarlo, el canal acepta cualquier valor y `receive()` da un `Object`
- `chan.send(item)` / `chan.trySend(item)`: si está lleno, el primero espera y el segundo devuelve false
- `chan.receive()` / `chan.receiveTimeout(timeoutMillis)`: el primero espera a que llegue algo (null cuando el canal está cerrado y vacío); el segundo devuelve null al agotarse el tiempo
- `chan.size()` / `chan.isEmpty()`
- `chan.close()` / `chan.isClosed()`: rechaza más envíos, también uno que espera sitio; lo que ya está en la cola se puede recibir, y después `receive()` devuelve null
- `chan.drain()`: todo lo que hay ahora en la cola; deja el canal vacío

---

<!-- en: 6094fc3998 -->
## Retry

Vuelve a intentar lo que falla de vez en cuando, como una llamada por la red (`onion.Retry`).

```onion
val page = new Retry(3).run { download(url) }        // three tries at most
```

- Cuando falla el último intento, se lanza su excepción.
- Espera 200 ms antes del segundo intento, y después el doble cada vez, pero nunca más de 30 segundos.
- Cada espera se acorta al azar hasta la mitad, así que muchos programas no vuelven en el mismo momento.
- `new Retry(5, 100L)` empieza con 100 ms. `new Retry(5, 100L, 2000L)` espera dos segundos como máximo.

`onlyIf` dice qué excepciones merecen otro intento. Cualquier otra se lanza de inmediato:

```onion
val text = new Retry(3).onlyIf((e) -> e is java.io.IOException).run { download(url) }
```

`runUntil` es para una llamada que devuelve su fallo. Tras el último intento da lo que haya vuelto:

```onion
val reply = new Retry(3).runUntil(() -> Http::request("GET", url).send()) { r -> r.isOk() }
```

Repite solo lo que se puede ejecutar dos veces sin peligro. Un pedido puede haber llegado aunque su respuesta no lo hiciera.

<!-- en: 83ca616e75 -->
## Cache

Guarda resultados que cuesta obtener (`onion.Cache`), hasta un número de entradas y durante un tiempo limitado.

```onion
val users = new Cache[Long, String](1000, 60000L)    // 1000 entries, each for a minute
val name = users.get(42L) { loadName(42L) }          // loads it only when it is not there
```

- Varios hilos pueden compartir una caché. Cuando varios piden a la vez una clave que falta, uno la carga y los demás esperan su resultado.
- Cuando está llena, sale la entrada que lleva más tiempo sin usarse.
- `new Cache[K, V](1000)`, sin tiempo, conserva una entrada hasta que otra la desplaza.
- Una carga que lanza una excepción no se guarda, así que el siguiente `get` lo intenta de nuevo.

| Método | Qué hace |
|---|---|
| `cache.get(key) { ... }` | El valor, que se carga si falta o es demasiado antiguo |
| `cache.find(key)` | El valor, o `null` si falta |
| `cache.put(key, value)` | Guarda un valor |
| `cache.remove(key)`, `cache.clear()` | Olvida una clave, o todas |
| `cache.size` | Cuántas entradas contiene |

<!-- en: 01a17a5ecd -->
## Db

SQL sobre JDBC. El controlador no viene incluido: es el que declare el proyecto:

```toml
[dependencies]
"org.postgresql:postgresql" = "42.7.3"
```

```onion
val db = Db::connect("jdbc:postgresql://localhost/app", "user", "secret")

val rows = db.query("SELECT id, name FROM users WHERE age > ?", 18)
val one  = db.queryOne("SELECT * FROM users WHERE id = ?", 7)   // Map[String, Object]?: null when nothing matches
val n    = db.queryValue("SELECT COUNT(*) FROM users")          // Object?: first column of first row, null when none or SQL NULL
db.update("INSERT INTO users VALUES (?, ?)", 8, "ada")
val id   = db.insert("INSERT INTO notes(title) VALUES (?)", "x") // the generated key, a Long

db.transaction((conn) -> {
  conn.update("UPDATE accounts SET balance = balance - ? WHERE id = ?", 100, 1)
  conn.update("UPDATE accounts SET balance = balance + ? WHERE id = ?", 100, 2)
})

db.isClosed()   // false until db.close() is called
db.close()
```

`Db::connect(url)` tiene también una forma sin credenciales, de un argumento, para bases de datos que no las necesitan (SQLite, H2): `Db::connect("jdbc:sqlite:local.db")` es `Db::connect(url, null, null)`.

Los valores siempre van **enlazados**, nunca pegados en el SQL, así que `WHERE name = ?` es seguro con cualquier nombre y no hay forma de componer la cadena por descuido.

- Una List rellena `in (?)`: `db.query("... WHERE id IN (?)", ids)` se convierte en `IN (?, ?, ?)`. Una List vacía no coincide con ninguna fila. Una List vacía para `not in (?)`, y una List en cualquier otro lugar, es un error.
- Una constante de enum se escribe con su nombre, tal como `queryAs` la vuelve a leer.

Una transacción se confirma cuando el bloque retorna, y se deshace cuando lanza una excepción, que se vuelve a lanzar. Devuelve lo que devuelve el bloque: `val id = db.transaction { t -> t.insert("...") }`. Un bloque que devuelve un `Result.Err` también se deshace, y la llamada devuelve ese `Err`. No hay un par `begin`/`commit` que olvidar: si el código entre los dos lanza una excepción, la conexión se queda con una transacción abierta y la siguiente sentencia, sin relación alguna, se une a ella.

Una fila es un `Map` de etiqueta de columna a valor, en el orden de la consulta. Es la etiqueta, así que `SELECT x AS y` da `y`. Dos columnas con la misma etiqueta son un error, en vez de perder una en silencio; pon un alias a una con `AS`. Una columna se encuentra sin distinguir mayúsculas: H2 da `ID` para `select id`, y `row["id"]` la lee igual.

<!-- en: dfe5e761c4 -->
### Filas como registros

`queryAs` lee cada fila en un registro, y `queryOneAs` lee la primera o devuelve null:

```onion
record User(id: Long, name: String, age: Int?, createdAt: java.time.LocalDate)

val users: List[User] = db.queryAs(User::class, "SELECT * FROM users")
val one: User?        = db.queryOneAs(User::class, "SELECT * FROM users WHERE id = ?", 7)
```

- Un componente lee la columna del mismo nombre, sin distinguir mayúsculas ni `_`: `createdAt` lee `created_at`. Las demás columnas se ignoran.
- Un componente sin columna toma su valor predeterminado: `tags: List[String] = []`.
- Estos son errores que nombran la columna y el componente: no existe esa columna ni hay valor predeterminado, un NULL para un componente que no es `T?`, y un valor que no cabe en el tipo (3000000000 para un `Int`).
- Un componente puede ser un número, `String`, `Boolean` (0 y 1 también valen, por SQLite), un enum leído por su nombre, `LocalDate`, `LocalDateTime`, `Instant` o el tipo propio del controlador.

<!-- en: 406eb23575 -->
### Pools de conexiones

Un `Conn` pertenece a un solo hilo. Para un servidor, o cualquier código con varios hilos, usa un pool:

```onion
val db = Db::pool("jdbc:postgresql://localhost/app", "user", "secret", 20)   // at most 20 connections

db.query("SELECT * FROM users")                    // borrows a connection for this call
db.transaction { conn -> conn.update("...") }      // one connection for the whole body
val n = db.withConnection { conn -> conn.queryValue("SELECT 1") }
db.close()
```

- Dentro de un bloque de `transaction` o `withConnection`, usa la conexión que recibe. Una llamada al pool tomaría ahí una segunda conexión, fuera de la transacción.
- Cuando todas las conexiones siguen ocupadas durante 30 segundos, la llamada falla.
- Sin un tamaño, `Db::pool(url)` y `Db::pool(url, user, password)` tienen 10 como mucho.

<!-- en: 87d5b6dded -->
### Migraciones del esquema

Una migración es una clase que extiende `Migration`. Un proyecto guarda una en cada archivo de `db/migrate`, y [`onion db:migrate`](../tools/project-cli.md#onion-generate-migration-onion-db) las ejecuta. La [guía de bases de datos](../guide/database.md#change-the-schema) empieza desde el principio.

```onion
class CreateOrders extends Migration {
public:
  override def change(): void {
    createTable("orders") { t ->
      t.string("code", limit = 20, nullable = false, unique = true)
      t.decimal("total", precision = 12, scale = 2, default = 0)
      t.references("user", foreignKey = true)
      t.timestamps()
    }
    addIndex("orders", ["user_id", "created_at"])
  }
}
```

`createTable` añade por sí sola la columna clave `id`. `createTableWithoutId` no.

| En el bloque de `createTable` | Columna |
|---|---|
| `string` (`limit`, 255 por defecto), `text` | texto |
| `integer`, `bigint`, `float`, `decimal` (`precision`, `scale`) | números |
| `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` | el tipo propio de la base de datos para eso |
| `column(name, "tsvector")` | un tipo escrito como lo escribe la base de datos |
| `references("user")` | `user_id` y un índice sobre ella; `foreignKey = true` comprueba que el usuario existe |
| `timestamps()` | `created_at` y `updated_at`, que se rellenan al insertar la fila |
| `index(["a", "b"])` | un índice, no una columna |
| `foreignKey("boss_id", "users")` | una clave foránea de una columna anterior |
| `primaryKey(["a", "b"])` | la clave de una tabla creada con `createTableWithoutId` |

- Todas las columnas admiten `nullable = false`. La mayoría admite `default = ...`; `sql("...")` como valor por defecto es SQL.
- `string`, `integer`, `bigint`, `uuid` y `column` admiten `unique = true`.

| En `change` | Al revertir |
|---|---|
| `createTable`, `createTableWithoutId` | borra la tabla |
| `renameTable`, `renameColumn` | devuelve el nombre antiguo |
| `addColumn(table, name, type, ...)`, `addTimestamps(table)` | quita la columna |
| `addIndex(table, columns)`, `addReference(table, name)`, `addForeignKey(table, toTable)` | lo quita |
| `removeIndex`, `removeReference`, `removeForeignKey` | la vuelve a añadir, con las opciones dadas |
| `removeColumn(table, name, type, ...)`, `dropTable(table) { t -> ... }` | la vuelve a crear, sin sus datos |
| `changeColumnNull(table, name, nullable)`, `changeColumnDefault(table, name, from, to)` | pone el antiguo |
| `reversible { dir -> dir.up { ... }; dir.down { ... } }` | ejecuta `down` |
| `removeColumn(table, name)`, `dropTable(table)`, `changeColumn`, `execute(sql)`, `db()` | es un error, antes de cambiar nada |

Para la última fila, escribe `up` y `down` en lugar de `change`, o usa `reversible`. `db()` es la conexión, para leer o cambiar filas.

- **Cada migración es una transacción.** Cuando falla, PostgreSQL y SQLite la deshacen entera. MySQL, MariaDB y H2 no pueden deshacer un cambio de esquema: ahí pon un solo cambio por migración.
- **Una sentencia que no admite transacciones**, como `CREATE INDEX CONCURRENTLY` de PostgreSQL, va en su propia migración con `override def transactional(): Boolean = false`.
- **La tabla `schema_migrations`** tiene las versiones ejecutadas. Una migración más antigua que la última, que llega al fusionar una rama, también se ejecuta.
- **SQLite no puede cambiar una columna** ni añadir una clave foránea a una tabla que ya existe. `changeColumn`, `changeColumnNull`, `changeColumnDefault` y `addForeignKey` son errores ahí. MySQL no tiene `changeColumnNull`: usa `changeColumn`.

Un programa ejecuta las migraciones con las que se compiló, o las que lleva él mismo:

```onion
db.migrate()                                                    // the project's, on a Conn or a Pool
db.migrate(["20261223093000_create_orders": new CreateOrders()])

val migrations = new Migrations(conn)                           // or new Migrations(conn, [...])
migrations.onProgress { line -> Log::info(line) }
migrations.migrate()                                            // the names of what ran
migrations.rollback(2)
migrations.redo()
migrations.migrateTo("20261223093000")
migrations.status()                                             // up(), version() and name() of each
```

<!-- en: 5283c1715b -->
### Esquema y datos iniciales

`db/schema.on` contiene la clase `DbSchema`, que extiende `Schema`. `onion db:migrate`, `db:rollback` y `db:migrate:redo` la escriben a partir de las tablas de la base de datos. `db/seeds.on` contiene tu clase `DbSeeds`, que extiende `Seeds`.

```onion
db.loadSchema()                            // the tables of db/schema.on, on a Conn or a Pool
db.migrate()                               // only what is newer than the schema
db.seed()                                  // db/seeds.on

new Migrations(conn).schema()              // the source of db/schema.on, from the tables now
```

- **`loadSchema` exige una base de datos vacía.** Nunca borra una tabla.
- **Los datos iniciales son una sola transacción.** En `run`, `db()` es la conexión, e `insertOnce(table, key, others)` añade una fila salvo que ya exista una con las columnas de `key`.
- **Qué contiene el esquema:** tablas, columnas, claves, claves foráneas e índices, también los que llevan una condición o una expresión. Deja fuera vistas, triggers, comprobaciones, columnas calculadas, y los enums y extensiones de PostgreSQL. Un proyecto que los necesite ejecuta en cambio sus migraciones: `onion db:migrate --no-dump`.
- **Cárgalo en el mismo tipo de base de datos del que salió.** Un tipo para el que Onion no tiene nombre se escribe como lo escribe esa base de datos.

<!-- en: d4f8d0d53b -->
### Un tipo para ambos

`Db.Session` es la interfaz común de `Conn` y `Pool`: recibe un `Db.Session` en una clase que solo ejecuta sentencias, y una prueba podrá pasarle una única conexión.

---

<!-- en: 089c53ed06 -->
## Regex

Utilidades para expresiones regulares.

<!-- en: 7d6132c571 -->
### Coincidencia

```
Regex::matches(input, pattern): Boolean   // Entire string matches
Regex::find(input, pattern): Boolean      // Pattern found anywhere
```

<!-- en: f854518a7e -->
### Extracción

```
Regex::findAll(input, pattern): List[String]
Regex::findFirst(input, pattern): String
Regex::groups(input, pattern): List[String]   // First match groups
Regex::groupsAll(input, pattern): List[List[String]]  // All matches groups
```

<!-- en: c784f67561 -->
### Sustitución

```
Regex::replace(input, pattern, replacement): String
Regex::replaceFirst(input, pattern, replacement): String
```

`replacement` sigue la sintaxis de sustitución de `java.util.regex.Matcher`, no es texto normal: `$1`, `$2`, ... insertan los grupos capturados, y un `$` literal debe llegar a Java como `\$`. En un literal de cadena de Onion esa barra invertida también se escapa, así que escribe `\\$`. (Un simple `"\$"` es un error de compilación: el escape `\$` no existe.)

```
Regex::replace("2024-05", "(\\d+)-(\\d+)", "$2/$1")   // "05/2024"
Regex::replace("a.b", ".", "\\$")                      // "$$$"  -- literal dollar signs
```

Una función calcula cada sustitución. Recibe los grupos de la coincidencia, con la coincidencia completa en el índice 0, y su resultado se inserta tal cual:

```
Regex::replace("a1b22", re"\d+") { g -> "<" + g[0].length() + ">" }        // "a<1>b<2>"
Regex::replace("x **b** y", re"\*\*(.+?)\*\*") { g -> "<b>" + g[1] + "</b>" }   // "x <b>b</b> y"
```

<!-- en: 202d2c88b3 -->
### División

```
Regex::split(input, pattern): List[String]   // trailing empty fields are kept: ("x;y;;", ";") is 4 fields
Regex::split(input, pattern, limit): List[String]
```

<!-- en: d4c4cdd840 -->
### Utilidades

```
Regex::quote(literal): String    // Escape special characters
Regex::isValid(pattern): Boolean
```

<!-- en: 6ace1c672b -->
### Llamadas sobre una cadena

`Regex` no añade métodos a las cadenas: escribe `Regex::findAll(s, p)`, no `s.findAll(p)`. El `String` de Java tiene cuatro métodos con el mismo nombre que funciones de aquí, y se comportan de otra forma:

| Llamada sobre un valor | Qué hace | La forma `Regex::` |
|---|---|---|
| `s.replace(a, b)` | trata `a` como texto normal | trata `a` como expresión regular |
| `s.split(p)` | da un `String[]`, descarta los campos vacíos del final | da una `List`, los conserva |
| `s.matches(p)`, `s.replaceFirst(p, r)` | lanzan `NullPointerException` cuando `s` vino de Java y es `null` | dan `false` y `""` |

```
"a1b22c333".replace("\\d+", "-")          // "a1b22c333": there is no text \d+ in it
Regex::replace("a1b22c333", "\\d+", "-")  // "a-b-c-"
```

<!-- en: 46cc5f0e26 -->
### Coincidencia completa

```
Regex::matchGroups(input, pattern): List[String]
```

Los grupos cuando coincide **todo** el `input`; si no, `null`. El índice 0 es el grupo 1, y un grupo que no participó en la coincidencia es `""`. Lo usa el patrón `case re"..." (a, b) =>`.

```
Regex::captureGroup(input, pattern, group): String?
```

El texto de un solo grupo, o `null`. El primero tiene el número 1. Es `null` cuando la entrada no coincide y también cuando esa parte del patrón está ausente, así que ausente se distingue de vacío. Lo usa un componente `T?` de `record ... from re"..."`.

<!-- en: d0e52ee92d -->
### Sobrecargas para literales Pattern

Un literal `re"..."` es un `java.util.regex.Pattern`. Todos los métodos anteriores lo aceptan en lugar del texto:

```
Regex::matches(input, pattern: Pattern): Boolean
Regex::find(input, pattern: Pattern): Boolean
Regex::findAll(input, pattern: Pattern): List[String]
Regex::findFirst(input, pattern: Pattern): String
Regex::groups(input, pattern: Pattern): List[String]
Regex::groupsAll(input, pattern: Pattern): List[List[String]]
Regex::replace(input, pattern: Pattern, replacement): String
Regex::replaceFirst(input, pattern: Pattern, replacement): String
Regex::split(input, pattern: Pattern): List[String]
Regex::split(input, pattern: Pattern, limit): List[String]
```

```
val p = re"[\w.]+@[\w.]+";
val emails: List[String] = Regex::findAll("alice@example.com", p);
```

<!-- en: a7547721c6 -->
### Ejemplo

```
val text: String = "Email: alice@example.com, bob@test.org";
val emails: List[String] = Regex::findAll(text, "[\\w.]+@[\\w.]+");
// ["alice@example.com", "bob@test.org"]

val masked: String = Regex::replace(text, "@[\\w.]+", "@***");
// "Email: alice@***, bob@***"

if (Regex::matches("hello123", "[a-z]+\\d+")) {
  IO::println("Pattern matched!");
}
```

---

<!-- en: 909e920b00 -->
## Métodos de Map

Los métodos que tiene un `Map` además de los de `java.util.Map`, y los dos métodos de `List` que construyen un mapa. Están escritos en Onion, en el preludio, y no necesitan importación. El receptor no debe ser `null`. Sustituyeron a la clase `onion.Maps`: consulta [Migrar a 1.0](../migration/pre-1.0.md).

<!-- en: 325e0125f8 -->
### Construcción

```onion
val m: Map[String, Int] = ["a": 1, "b": 2]   // a LinkedHashMap: insertion order, mutable
val empty: Map[String, Int] = [:]            // empty, mutable
```

<!-- en: 0877de1944 -->
### Acceso

| Llamada | Resultado |
|------|--------|
| `m.getOrElse("x") { compute() }` | el valor de la clave; el bloque solo se ejecuta cuando falta la clave |
| `m.getOrPut("x") { make() }` | el valor de la clave; si no hay, el bloque se ejecuta y su resultado se guarda. El bloque puede usar el propio mapa, como hace una memoización recursiva |
| `m.keys()` | las claves como `List`, en orden; una copia separada del mapa |
| `m.toList()` | las entradas como `List[Map.Entry[K, V]]`, en orden |
| `m.getOrDefault("x", 0)` | método propio de `java.util.Map` |
| `m.values()` | método propio de `java.util.Map`: una vista viva del mapa, no una copia |

<!-- en: 0dba842083 -->
### Transformación

El mapa resultante conserva el orden de iteración del receptor.

```onion
m.mapValues((v: Int) -> v * 2)                 // same keys, new values; mutable
m.mapKeys((k: String) -> k.toUpperCase())      // new keys; mutable. Equal new keys: the later entry wins
m.filter((k: String, v: Int) -> v > 0)         // the accepted entries; mutable
m.filterKeys((k: String) -> k.startsWith("a")) // by key; mutable
m.filterValues((v: Int) -> v > 0)              // by value; mutable
m.invert()                                     // keys and values swapped; mutable
m.sortedByKey()                                // in the order of the keys; mutable
m.mapMap((e) -> new AbstractMap.SimpleEntry[Int, String](e.getValue(), e.getKey()))   // a new Map of what f makes of each entry; mutable
m.map((k: String, v: Int) -> k + "=" + v)      // one value per entry, as a mutable List
m.toList((k: String, v: Int) -> k + "=" + v)   // the same as map
m.forEach((k: String, v: Int) -> println(k))   // java.util.Map's own method
```

Una lambda final no necesita tipos en los parámetros: `m.map { k, v -> k + "=" + v }`.

<!-- en: dd34263ba5 -->
### Consulta

```onion
m.count((k: String, v: Int) -> v > 0)          // how many entries are accepted
m.anyEntry((k: String, v: Int) -> v < 0)       // true if at least one is accepted
m.allEntries((k: String, v: Int) -> v >= 0)    // true if every one is accepted (true when empty)
m.any((k: String, v: Int) -> v < 0)            // `any`, `all` and `none`, as on a list
m.all((k: String, v: Int) -> v >= 0)
m.none((k: String, v: Int) -> v < 0)
m.contains("a")                                // true if the map has the key; also `"a" in m`
```

<!-- en: a02ae82f24 -->
### Construir a partir de listas

```onion
xs.groupBy((x: Item) -> x.category())   // Map[K, List[Item]]; the map and its lists are mutable
xs.countBy((x: Item) -> x.category())   // Map[K, Int] of frequencies; mutable
xs.addFirst(item)                       // these four change xs itself
xs.addLast(item)
xs.removeFirst()                        // gives the element; NoSuchElementException when xs is empty
xs.removeLast()
xs.getOrNull(9)                         // null outside the list, where xs[9] throws
foreach i in xs.indices() { ... }       // the positions, 0..<xs.size
xs.lastIndex()                          // the last position; -1 for an empty list
```

Las claves aparecen en el orden en que se ven por primera vez. Los dos métodos sirven también para un array.

<!-- en: 52e528e4fd -->
### Combinación

Cada uno devuelve un mapa nuevo y modificable, y deja el receptor como estaba.

```onion
m.merge(other)                                 // other's value wins for a key in both
m + other                                      // the same; also m.plus(other), and m += other for a var
m.mergeWith(other, (x: Int, y: Int) -> x + y)  // a key in both gets combine(m's, other's)
m.maxBy((k: String, v: Int) -> v)              // the entry with the greatest value; null for an empty map
m.minBy((k: String, v: Int) -> v)              // the entry with the smallest
m.sumBy((k: String, v: Int) -> v)              // the sum over the entries
m.sortedBy((k: String, v: Int) -> -v)          // a copy in that order; mutable
m.update("a", (v: Int) -> v + 1)               // one value replaced; a plain copy when the key is absent
```

`m.merge(key, value, f)` con tres argumentos es el método propio de `java.util.Map`, que modifica `m`.

---

<!-- en: a59d3c15c1 -->
## Métodos de Set

Los métodos que tiene un `Set` además de los de `java.util.Set`. Están escritos en Onion, en el preludio, y no necesitan importación. El receptor no debe ser `null`. Sustituyeron a la clase `onion.Sets`: consulta [Migrar a 1.0](../migration/pre-1.0.md).

<!-- en: 6b62b8521f -->
### Construcción

```onion
val a = Set::of(1, 2, 3)               // unmodifiable (java.util.Set)
val b = new HashSet[Int]()             // empty, mutable
val c = [1, 1, 2, 3].toSet()           // distinct, first-seen order, mutable
a.toList()                             // back to a List: mutable, iteration order
```

<!-- en: e01a39acf5 -->
### Álgebra de conjuntos

El conjunto resultante conserva el orden de iteración del receptor.

| Llamada | Resultado |
|------|--------|
| `a.union(b)`, `a + b`, `a.plus(b)` | todos los elementos de cualquiera de los dos; modificable |
| `a.intersection(b)` | los elementos que están en ambos; modificable |
| `a.difference(b)`, `a - b`, `a.minus(b)` | los elementos de `a` que no están en `b`; modificable |
| `a.symmetricDifference(b)` | los elementos que están en uno solo de los dos; modificable |
| `a.isSubsetOf(b)` | `true` si todos los elementos de `a` están en `b` |
| `a.isSupersetOf(b)` | `true` si todos los elementos de `b` están en `a` |
| `a.isDisjoint(b)` | `true` si los dos no comparten ningún elemento |
| `a.containsAll(b)` | método propio de `java.util.Set`; lanza `NullPointerException` con un argumento `null` |

<!-- en: ba79cbbc59 -->
### Operaciones funcionales

```onion
a.map((x: Int) -> x * 2)               // Set of the distinct results; mutable
a.filter((x: Int) -> x > 1)            // Set of the accepted elements; mutable
a.count((x: Int) -> x > 1)             // how many elements are accepted
a.any((x: Int) -> x > 2)               // true if at least one is accepted
a.all((x: Int) -> x > 0)               // true if every one is accepted (true when empty)
a.find((x: Int) -> x > 2)              // the first accepted element, or null
a.forEach((x: Int) -> println(x))      // java.lang.Iterable's own method
```

`map` y `filter` reúnen el resultado en un `LinkedHashSet`, así que conserva el orden en que se produjo cada elemento por primera vez.

---

<!-- en: 24a9b9c84c -->
## Próximos pasos

- [Especificación del lenguaje](specification.md): la especificación formal
- [Arquitectura del compilador](compiler-architecture.md): el interior del compilador
- [Interoperabilidad con Java](../guide/java-interop.md): uso de bibliotecas de Java
