<!-- en: 91544410c9 -->
# Control de flujo

Onion ofrece varias construcciones de control de flujo para condicionales, bucles y coincidencia de patrones.

<!-- en: f00e805083 -->
## Sentencias condicionales

<!-- en: 4fad95e061 -->
### El control de flujo como expresión

Las formas de control de flujo son expresiones. Un bloque vale lo que su última expresión, y `return`/`throw`/`break`/`continue` tienen el tipo inferior (nunca producen un valor). Los bucles valen `void`.

```onion
val label: String = if age >= 18 { "Adult" } else { "Minor" }

val word: String = {
  val base = "a"
  base + "!"
}
```

<!-- en: 4f3f76b076 -->
### if-else

Ejecución condicional básica:

```onion
val age: Int = 18

if age >= 18 {
  println("Adult")
} else {
  println("Minor")
}
```

<!-- en: 6ebcea8014 -->
### if-else if-else

Varias condiciones:

```onion
val score: Int = 85

if score >= 90 {
  println("Grade: A")
} else if score >= 80 {
  println("Grade: B")
} else if score >= 70 {
  println("Grade: C")
} else if score >= 60 {
  println("Grade: D")
} else {
  println("Grade: F")
}
```

<!-- en: f8ea4708df -->
### Asignación en condiciones

Puedes asignar y comprobar en una sola expresión:

```onion
import {
  java.io.BufferedReader;
  java.io.InputStreamReader;
}

val reader: BufferedReader = new BufferedReader(
  new InputStreamReader(System::in)
)

var line: String? = null
while (line = reader.readLine()) != null {
  println("Read: " + line)
}
```

<!-- en: 98a40227ba -->
## Bucles

<!-- en: 5247c5dcb1 -->
### Bucle while

Se ejecuta mientras la condición sea verdadera:

```onion
var count: Int = 0
while count < 5 {
  println("Count: " + count)
  count = count + 1
}
```

Salida:
```
Count: 0
Count: 1
Count: 2
Count: 3
Count: 4
```

<!-- en: 72fb5a5fe9 -->
### Bucle for

El bucle for tradicional al estilo de C:

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println(i)
}
```

Sintaxis: `for init; condition; update { body }`

<!-- en: d4e41addba -->
### Bucle do-while

Ejecuta el cuerpo al menos una vez y comprueba la condición después. `continue` salta a la comprobación y `break` sale:

```onion
var i = 0
do {
  i = i + 1
} while i < 3
```

<!-- en: aa9b70dd48 -->
### Bucle foreach

Recorre una lista, un array, los caracteres de un String o cualquier cosa con un `iterator()`:

```onion
val fruits = ["apple", "banana", "cherry"]

foreach fruit: String in fruits {
  println("Fruit: " + fruit)
}
```

Con colecciones:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"

foreach item: Object in list {
  println((item as String))
}
```

Los rangos se recorren sin crear un array (`a..b` incluye el final, `a..<b` lo excluye), y los mapas se separan en pares de clave y valor:

```onion
foreach i: Int in 0..<5 { println("" + i) }     // 0 1 2 3 4

val ages = ["alice": 30, "bob": 25]
foreach (name, age) in ages {
  println(name + " is " + age)
}
```

Las fechas, los `Long` y los caracteres también tienen rangos, e `in` pregunta si un valor está dentro de uno:

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 2026-01-31, 2026-02-01
foreach c in 'a'..'e' { print(c) }                       // abcde
println(0.5 in 0.0..<1.0)                                // true
```

Otros elementos también se separan cuando son registros, entradas, listas o arrays:

```onion
record Point(x: Int, y: Int, z: Int)
foreach (x, y, z) in [new Point(1, 2, 3)] { println(x + y + z) }   // 6
foreach (key, value) in ["a=1", "b=2"].map { s -> s.split("=") } { println(key) }
```

<!-- en: 7de67cf867 -->
## Coincidencia de patrones

<!-- en: 788164a69b -->
### match

Coincidencia de patrones al estilo de switch, con varios valores por caso:

```onion
val day: Int = 3

day match {
  case 1 =>
    println("Monday")
  case 2 =>
    println("Tuesday")
  case 3 =>
    println("Wednesday")
  case 4 =>
    println("Thursday")
  case 5 =>
    println("Friday")
  case 6 | 7 =>
    println("Weekend")
  case _ =>
    println("Invalid day")
}
```

`match` también puede producir un valor:

```onion
val grade: String = score match {
  case 90..100 =>
    "A"
  case 80..<90 =>
    "B"
  case _ =>
    "F"
}
```

<!-- en: 3c7bb213c3 -->
### Rangos

`case 90..100 =>` acepta todos los valores entre los límites, ambos incluidos. `80..<90` deja fuera el final.

```onion
def kind(c: Char): String = c match {
  case 'a'..'z' | 'A'..'Z' => "letter"
  case '0'..'9' => "digit"
  case _ => "other"
}

def level(load: Double): String = load match {
  case 0.0..<0.5 => "low"
  case 0.5..<0.9 => "busy"
  case _ => "full"
}
```

- Los límites se comparan como lo hacen `<=` y `<`, así que también sirven un `String` o un `LocalDate`: `case start..end =>`.
- Un `null` no está en ningún rango.
- Los rangos no cubren ningún tipo por completo, así que un `match` usado como valor sigue necesitando `case _ =>`.

<!-- en: 9b7f23766e -->
### Valores que pueden ser null

`case null =>` recoge el null de un `T?`. Los demás casos tienen que cubrir el resto, como para un `T`:

```onion
def label(n: Int?): String = n match {
  case null => "none"
  case 0 => "zero"
  case k => "#{k + 1}"      // k is an Int here, not an Int?
}

def show(p: Pair[Int, String]?): String = p match {
  case null => "none"
  case Pair(id, name) => "#{id}: #{name.trim()}"
}
```

Sin `case null =>` ni `case _ =>`, un `match` sobre un `T?` es E0070.

<!-- en: 2ed8f76c66 -->
### Varios valores por caso

Agrupa varios valores en un solo caso:

```onion
val num: Int = (Math::random() * 10) as Int

num match {
  case 0 | 1 | 2 | 3 =>
    println("Low")
  case 4 | 5 | 6 =>
    println("Medium")
  case 7 | 8 | 9 =>
    println("High")
  case _ =>
    println("Other")
}
```

<!-- en: 0189587d1d -->
### match con expresiones

```onion
val score: Int = 85
var grade: String? = null

score match {
  case 90..100 =>
    grade = "A"
  case 80..<90 =>
    grade = "B"
  case 70..<80 =>
    grade = "C"
  case _ =>
    grade = "F"
}

println("Grade: " + grade)
```

<!-- en: d85e2e5ab3 -->
### Patrones de tipo, desestructuración y guardas

`match` también compara tipos y la estructura de los registros. Un patrón de tipo introduce un nombre nuevo que, en su rama, tiene el tipo más preciso:

```onion
o match {
  case s: String => println("string of length " + s.length())
  case i: Integer => println("int " + i)
  case _ => println("something else")
}
```

Los registros se desestructuran por posición (`_` ignora un componente), e `if` añade una guarda a cualquier patrón:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape

val shape: Shape = new Circle(12)
shape match {
  case Circle(r) if r > 10 => println("big circle")
  case Circle(r) => println("circle " + r)
  case Rect(w, _) => println("rect of width " + w)
}
```

Los patrones se anidan, incluidos los de tipo, de modo que se puede precisar el tipo de un componente en su sitio y usarlo con ese tipo:

```onion
sealed interface E {}
record Num(v: Int) conforms E
record Add(l: E, r: E) conforms E
record Wrap(x: Object)

e match {
  case Add(l, n: Num) => println("added " + n.v())  // n is a Num here
  case Add(l, r) => println("added something else")
  case n: Num => println("just " + n.v())
}

// Works for a component whose declared type is not a record, which a
// nested constructor pattern cannot express:
w match {
  case Wrap(s: String) => println(s.toUpperCase())
  case Wrap(o) => println("not a string")
}
```

Un componente también puede ser un valor, comparado con `==`: un literal, `null`, `Color::RED` o una expresión como `limit + 1`:

```onion
sealed interface Expr {}
record Lit(n: Int) conforms Expr
record Bin(op: String, l: Expr, r: Expr) conforms Expr

def eval(e: Expr): Int = e match {
  case Lit(n) => n
  case Bin("+", l, r) => eval(l) + eval(r)
  case Bin("*", l, r) => eval(l) * eval(r)
  case Bin(op, _, _) => throw new Exception("unknown operator: " + op)
}
```

- Un caso así no cubre su registro: sin el último `case`, este `match` es E0042.
- Varios casos pueden cubrir juntos un registro: `F(true, _)`, `F(false, true)` y `F(false, false)` no necesitan `case _`.
- Un nombre solo siempre crea una variable, así que escribe las constantes con su clase: `Color::RED`.

Cuando el tipo del valor comparado es una interfaz `sealed`, el compilador comprueba que se cubren todos los casos (E0042) y enumera los subtipos que faltan. Si todos están tratados, `case _` no hace falta.

<!-- en: 472410891e -->
### Comparar con tipos anidados de Java

Un patrón de tipo puede nombrar una clase anidada de Java con puntos, como en el código Java: `Result.Ok`, `onion.Result.Ok`, `Map.Entry`. Así se comparan por casos los tipos suma de la propia biblioteca estándar: `onion.Result` (`Ok`/`Err`), `onion.Outcome` (`Ok`/`Bad`) y `onion.Option` (`Some`/`None`):

```onion
def describe(r: Result[Int, String]): String = r match {
  case o: Result.Ok => "ok " + (o.value() + 1)    // o: Result.Ok[Int, String]
  case e: Result.Err => "failed: " + e.error()
}
```

La variable recupera los argumentos de tipo del valor comparado, igual que con un `enum` de Onion, así que `o.value()` es un `Int` y `e.error()` un `String`. Las tres son interfaces `sealed` de Java, y la comprobación lee también la lista `permits` de una clase Java: si quitas `Result.Err` del ejemplo, el match es E0042, y con ambos casos no hace falta `case _`. Lo mismo vale para una jerarquía sellada de un jar propio.

Una clase anidada también puede importarse por su nombre con puntos, con o sin alias, y usarse después por su nombre simple:

```onion
import {
  onion.Result.Ok
  onion.Result.Err as Failed
}
```

Un nombre con puntos se lee como lo hace Java: gana el prefijo más largo que nombra una clase de nivel superior, y el resto son clases miembro dentro de ella. Por eso `a.b.C.D` es `D` dentro de la clase `a.b.C` antes que `C.D` dentro de la clase `a.b`. Un miembro desconocido (`Result.Okk`) es E0003, con una sugerencia tomada de los miembros de la clase externa (`did you mean: Result.Ok`).

La desestructuración acepta cualquier registro, incluso el de una biblioteca compilada, escrito con su nombre con puntos: `case Result.Ok(v) => v`.

<!-- en: 93dbef94cc -->
### Patrones de expresiones regulares

Un literal de expresión regular es un patrón de pleno derecho: `case re"..." (g1, g2)` compara un `String` con una expresión regular **anclada** (debe coincidir la cadena entera) y asocia los grupos de captura a variables locales `String`. Las guardas pueden usar esos grupos:

```onion
request match {
  case re"GET (\S+) HTTP/(\S+)" (path, ver) => handleGet(path, ver)
  case re"POST (\S+)" (path) => handlePost(path)
  case re"(\d+)-(\d+)" (lo, hi) if Integer::parseInt(lo) < 20 => low(lo, hi)
  case re"PING" => pong()   // exact-match test
  case _ => bad()
}
```

Como el patrón es un literal, se valida al compilar: una expresión regular mal formada es E0059, y un número distinto de grupos y variables es E0060. El contenido es texto sin procesar: `\d` no necesita doble escape.

<!-- en: 2a48c18871 -->
## Notación do (composición monádica)

La notación do ofrece una sintaxis limpia para encadenar operaciones sobre tipos monádicos como `Option`, `Result` y `Future`. Se traduce a llamadas a `flatMap`/`map`.

<!-- en: 64e9a022f0 -->
### Sintaxis básica

```onion
do[MonadType] {
  x <- expr1   // Bind: extract value from monad
  y <- expr2   // Chain multiple bindings
  yield result   // Return: wrap result in monad
}
```

<!-- en: ee371df477 -->
### Con Option

Encadena operaciones que pueden fallar:

```onion
def findUser(id: Int): Option[User] { /* ... */ }
def getEmail(user: User): Option[String] { /* ... */ }

val email: Option[String] = do[Option] {
  user <- findUser(42)
  email <- getEmail(user)
  yield email
}

// Equivalent to:
// findUser(42).flatMap((user) -> getEmail(user).map((email) -> email))
```

<!-- en: 4a4c792ba2 -->
### Con Result

Trata los errores con elegancia:

```onion
def parseNumber(s: String): Result[Int, String] { /* ... */ }
def divide(a: Int, b: Int): Result[Int, String] { /* ... */ }

val result: Result[Int, String] = do[Result] {
  x <- parseNumber("10")
  y <- parseNumber("2")
  z <- divide(x, y)
  yield z
}
```

<!-- en: 247211eded -->
### Con Future

Compón operaciones asíncronas:

```onion
def fetchUser(id: Int): Future[User] { /* ... */ }
def fetchPosts(user: User): Future[List[String]] { /* ... */ }

val posts: Future[List[String]] = do[Future] {
  user <- fetchUser(42)
  posts <- fetchPosts(user)
  yield posts
}
```

<!-- en: d55f381280 -->
### Con List (comprensiones)

`do[List]` recorre todas las combinaciones de sus variables; es una comprensión de listas:

```onion
val pairs = do[List] {
  x <- [1, 2]
  y <- ["a", "b"]
  yield x + y
}
// [1a, 1b, 2a, 2b]
```

<!-- en: f6d7b5825a -->
### Valores intermedios y efectos secundarios

Un bloque do contiene solo asociaciones `x <- expr` y un `yield` final. No admite `val`/`var` ni sentencias sueltas.

- Para dar nombre a un valor intermedio, asócialo: `doubled <- Option::some(x * 2)`.
- En `do[Result]`, `y <- Result::ok(e)` (o `Result::successful(e)`) equivale a `val y = e`; el tipo de error del bloque procede entonces de sus otras asociaciones. Esto se aplica solo a `onion.Result`, no a una clase tuya que se llame `Result`.
- Para ejecutar un efecto secundario, ponlo en el bloque `yield`, antes del resultado.

```onion
def parseNumber(s: String): Option[Int] = Option::some(JInteger::parseInt(s))
def validateRange(n: Int): Option[Int] = if n < 100 { Option::some(n) } else { Option::none() }

val result: Option[Int] = do[Option] {
  x <- parseNumber("21")
  doubled <- Option::some(x * 2)   // an intermediate value
  y <- validateRange(doubled)
  yield {
    println("Valid: " + y)         // a side effect
    y
  }
}
println(result.get())
```

Salida:
```
Valid: 42
42
```

<!-- en: a22c073db5 -->
### Interrupción ante errores

Si falla cualquier paso, el bloque do entero termina ahí:

```onion
val result: Option[Int] = do[Option] {
  x <- Option::some(10)    // Success
  y <- Option::none()      // Fails here - short circuits
  z <- Option::some(30)    // Never executed
  yield x + y + z
}
// result is Option::none()
```

<!-- en: 589f10c26d -->
## break y continue

<!-- en: 27e7f3b3b4 -->
### La sentencia break

Sale de un bucle antes de tiempo:

```onion
var i: Int = 0
while true {
  if i >= 5 {
    break
  }
  println(i)
  i = i + 1
}
```

<!-- en: 80fb453194 -->
### La sentencia continue

Salta a la siguiente iteración:

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  if i % 2 == 0 {
    continue  // Skip even numbers
  }
  println(i)  // Print odd numbers only
}
```

Salida: `1 3 5 7 9`

<!-- en: 1837eea4d8 -->
### break y continue con etiqueta

Un bucle puede llevar una etiqueta (`name: while ...`, `name: for ...`, `name: foreach ...` o `name: do { ... } while ...`), y `break name` / `continue name` (la etiqueta debe estar en la misma línea que `break`/`continue`) se aplica a ese bucle en lugar de al más interno. Es la única forma de salir de un bucle externo, o de continuarlo, desde uno anidado. Usar una etiqueta que no pertenece a ningún bucle que lo contenga es `[E0058]`.

`break name` sale por completo del bucle etiquetado:

```onion
outer: for var i: Int = 0; i < 3; i = i + 1 {
  for var j: Int = 0; j < 3; j = j + 1 {
    if i == 1 && j == 1 {
      break outer
    }
    println(i + "," + j)
  }
}
```

Salida:
```
0,0
0,1
0,2
1,0
```

`continue name` omite el resto de ambos cuerpos y pasa directamente a la siguiente iteración del bucle etiquetado:

```onion
outer: for var i: Int = 0; i < 3; i = i + 1 {
  for var j: Int = 0; j < 3; j = j + 1 {
    if j == 1 {
      continue outer
    }
    println(i + "," + j)
  }
}
```

Salida:
```
0,0
1,0
2,0
```

Un `break`/`continue` con etiqueta también sale correctamente de los bloques `synchronized` y `try` (incluido try-with-resources) que haya entre él y el bucle etiquetado: los monitores se liberan y los recursos se cierran igual que si se hubiera salido con normalidad.

<!-- en: f1798268cb -->
## Manejo de excepciones

<!-- en: db5b2636c7 -->
### try-catch

Maneja las excepciones con bloques try-catch:

```onion
import { java.lang.NumberFormatException; }

val input: String = "not a number"

try {
  val number: Int = JInteger::parseInt(input)
  println("Parsed: " + number)
} catch e: NumberFormatException {
  println("Invalid number: " + e.getMessage())
}
```

<!-- en: 26deef558d -->
### Varios bloques catch

```onion
import {
  java.io.FileReader;
  java.io.FileNotFoundException;
  java.io.IOException;
}

try {
  val reader: FileReader = new FileReader("file.txt")
  // Use reader...
} catch e: FileNotFoundException {
  println("File not found: " + e.getMessage())
} catch e: IOException {
  println("IO error: " + e.getMessage())
}
```

<!-- en: 60df600088 -->
### Captura múltiple

Un solo bloque para varios tipos de excepción:

```onion
try {
  risky()
} catch e: IllegalArgumentException | IllegalStateException {
  println("bad state or argument: " + e.getMessage())
} catch e: Exception {
  println("anything else")
}
```

<!-- en: 82485388b8 -->
### try-with-resources

Los recursos declarados entre paréntesis después de `try` se cierran automáticamente al salir del bloque, ya sea con normalidad o por una excepción. Varios recursos se cierran en orden inverso al de su declaración; `catch`/`finally` se combinan como siempre:

```onion
import { java.io.* }

try (val reader = new BufferedReader(new FileReader("file.txt"))) {
  println(reader.readLine())
} catch e: IOException {
  println("IO error: " + e.getMessage())
}

try (val a = openA(); val b = openB()) {
  // b closes first, then a
}
```

El tipo del recurso necesita un método `close(): void` (los `AutoCloseable` / `Closeable` de Java funcionan directamente).

<!-- en: d81e833c93 -->
### Acceso a la información de la excepción

```onion
try {
  val result: Int = 10 / 0
} catch e: ArithmeticException {
  println("Error: " + e.getMessage())
  println("Type: " + e.getClass().getName())
}
```

<!-- en: aae7097a88 -->
## Buenas prácticas de control de flujo

<!-- en: 9d3767a844 -->
### Retorno temprano

Usa retornos tempranos para reducir el anidamiento:

```onion
def processData(data: String): Int {
  if data == null {
    return 0
  }

  if data.length() == 0 {
    return 0
  }

  // Process data...
  return data.length()
}
```

<!-- en: 26721a7557 -->
### Cláusulas de guarda

Valida las condiciones previas cuanto antes:

```onion
def divide(a: Int, b: Int): Int {
  if b == 0 {
    println("Error: Division by zero")
    return 0
  }

  return a / b
}
```

<!-- en: ebc8d9eadc -->
### Evita el anidamiento profundo

Prefiere el código plano a las condiciones muy anidadas:

```onion
// Bad: Deep nesting
if condition1 {
  if condition2 {
    if condition3 {
      // Code here
    }
  }
}

// Good: Early returns or guard clauses
if !condition1 { return }
if !condition2 { return }
if !condition3 { return }
// Code here
```

<!-- en: cd577e93da -->
## Próximos pasos

- [Funciones](functions.md) - Definición de funciones y lambdas
- [Clases y objetos](classes-and-objects.md) - Programación orientada a objetos en Onion
- [Ejemplos](../examples/basic.md) - El control de flujo en acción
