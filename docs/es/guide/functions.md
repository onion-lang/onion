<!-- en: 6904097b73 -->
# Funciones

Las funciones de Onion permiten encapsular código reutilizable. Onion admite funciones con nombre (métodos) y funciones anónimas (lambdas).

<!-- en: 9d24e45942 -->
## Definición de funciones

<!-- en: 2de40987e8 -->
### Función básica

Define funciones con la palabra clave `def`:

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("Alice")
println(message)  // "Hello, Alice!"
```

<!-- en: dcbbbac98e -->
### Función con varios parámetros

```onion
def add(a: Int, b: Int): Int = a + b

val sum: Int = add(5, 3)
println(sum)  // 8
```

Una lista de parámetros larga puede ocupar varias líneas: después de `(`, después de una `,` y antes de `)`.

```onion
def volume(
  width: Int,
  height: Int,
  depth: Int
): Int = width * height * depth

println(volume(2, 3, 4))  // 24
```

<!-- en: 00409adc3c -->
### Función sin parámetros

```onion
def getCurrentTime: String = "#{System::currentTimeMillis()}"

println(getCurrentTime())
```

<!-- en: 27000ce52e -->
### Función sin valor de retorno

Una función que no devuelve ningún valor tiene el tipo de retorno `void`:

```onion
def printMessage(msg: String): void {
  println("Message: " + msg)
}

printMessage("Hello")
```

<!-- en: adf6d2eb25 -->
### Valores predeterminados y argumentos con nombre

Los parámetros pueden declarar valores predeterminados; al llamar se pueden omitir, o pasar los argumentos por nombre (en cualquier orden). Ambas cosas sirven para métodos y constructores:

```onion
def greet(name: String, greeting: String = "Hello"): String {
  return greeting + ", " + name
}

greet("kota")                  // Hello, kota
greet("kota", "Yo")            // Yo, kota
greet(greeting = "Hi", name = "kota")
```

Un valor predeterminado se evalúa en el método llamado, cada vez que se omite el argumento. Puede usar:
- los parámetros declarados antes: `def range(from: Int, to: Int = from + 10)`
- los campos y métodos del receptor, incluidos los privados: `def f(n: Int, m: Int = this.limit)`

Un valor predeterminado que menciona su propio parámetro o uno posterior es `E0002`.

El valor predeterminado pertenece al método al que se resuelve la llamada al compilar, no a la clase del objeto durante la ejecución:

```onion
class A {
public:
  def this {}
  def f(n: Int = 5): Int = n
}
class B extends A {
public:
  def this {}
  override def f(n: Int = 9): Int = n * 100
}

val b = new B()
val a: A = b
a.f()   // 500: A's default (5), then B's f
b.f()   // 900: B's default (9)
```

Un método de una subclase con el mismo nombre nunca sustituye un valor predeterminado heredado.

<!-- en: 8d2888d715 -->
### Argumentos variables

Un parámetro final `Type...` reúne los argumentos restantes en un array; también se puede pasar un array directamente:

```onion
def join(parts: String...): String {
  var r = ""
  foreach p: String in parts { r = r + p }
  return r
}

join("a", "b", "c")   // "abc"
join(existingArray)   // array passes through
```

Una lambda en la posición de un argumento variable se convierte al tipo del elemento, como en cualquier otro sitio:

```onion
def runAll(tasks: Runnable...): void {
  foreach t: Runnable in tasks { t.run() }
}

runAll(() -> println("first"), () -> println("second"))
```

<!-- en: 209b493212 -->
### Métodos de extensión

Los bloques `extension` añaden métodos a tipos existentes, incluidas las clases de Java, y se resuelven estáticamente en el lugar de la llamada:

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}

println("hello".shout())   // HELLO!
```

Un bloque declara sus propios parámetros de tipo después de la palabra clave. Son visibles en el tipo del receptor y en todos los métodos, y la llamada los infiere del receptor:

```onion
extension[K, V] Map[K, V] {
  def firstKey(): K? {
    foreach e in this.entrySet() { return e.getKey() }
    return null
  }
}

val ages: Map[String, Int] = ["ann": 31]
val name: String? = ages.firstKey()   // K is String
```

- Una cota se escribe como en una clase: `extension[T extends Comparable[T]] List[T]`.
- Un método puede añadir los suyos: `def pairWith[U](u: U): Map[T, U]`.
- `extension[T] List[T]` junto a `extension List[Int]` hace ambigua una llamada sobre una `List[Int]` (E0006), igual que junto a `extension List`.
- Las extensiones de una biblioteca llegan con su módulo: `import { geo.text.* }`. Las pruebas de un proyecto ven las de su `src/` sin importarlas, salvo que `src/` declare un módulo.

Estos métodos de extensión vienen con Onion y no hay que importarlos. Están escritos en Onion (`src/main/onion/onion/prelude/Prelude.on`):

| Llamada | Resultado |
|---|---|
| `(0..<10).step(3)` | `[0, 3, 6, 9]`: uno de cada n valores de un rango |
| `m.toList` sobre un `Map[K, V]` | `List[Map.Entry[K, V]]`, en el orden del mapa |
| `arr.toList` sobre un `Int[]`, `Double[]`, etc. | `List[Int]`, `List[Double]`, ... |
| `m.mapValues { ... }`, `m.filter { k, v -> ... }`, etc. sobre un `Map[K, V]` | consulta [Métodos de Map](../reference/stdlib.md#map-methods) |
| `xs.groupBy { ... }`, `xs.countBy { ... }` sobre una `List[T]` | un `Map` de cada clave a sus elementos, o a su cantidad |
| `a.union(b)`, `a.filter { ... }`, etc. sobre un `Set[T]` | consulta [Métodos de Set](../reference/stdlib.md#set-methods) |
| `(1..5).map { ... }`, `it.foldl(0) { acc, x -> ... }`, etc. sobre un `Iterable[T]` | consulta [Métodos de Iterable](../reference/stdlib.md#iterable-methods) |

Una `extension` tuya con el mismo nombre tiene prioridad sobre ellos.

<!-- en: 7473bfa133 -->
## Sentencias return

<!-- en: 5500bc572e -->
### Retorno explícito

Usa `return` para salir antes de una función:

```onion
def max(a: Int, b: Int): Int {
  if a > b {
    return a
  }
  return b
}
```

<!-- en: a8303a19c0 -->
### Cuerpo de expresión

Para las funciones cortas, es preferible un cuerpo de expresión con `=`:

```onion
def square(x: Int): Int = x * x
```

<!-- en: 140bbbf7d8 -->
## Funciones locales

Un `def` dentro de un método, o de cualquier bloque, declara una función que solo ve ese bloque:

```onion
def total(xs: List[Int]): Int {
  var sum = 0
  def add(x: Int): void { sum += x }
  def fact(k: Int): Int {
    if k <= 1 { return 1 }
    return k * fact(k - 1)
  }
  foreach x in xs { add(fact(x)) }
  return sum
}
```

- Lee y modifica las variables locales que la rodean (`sum` en el ejemplo).
- Puede llamarse a sí misma. Es visible desde su declaración hasta el final del bloque.
- Las funciones declaradas justo una tras otra pueden llamarse entre sí en cualquier orden ([ejemplo](#local-functions-that-call-each-other)).
- Dentro del bloque oculta cualquier función o método del mismo nombre. Pasarle argumentos que no acepta es un error de compilación; no se prueba con la función externa.
- Es un valor de función, así que se puede pasar a otra parte: `val f: (Int) -> Int = fact`.
- Los paréntesis son obligatorios, también sin parámetros: `def now(): Long = ...`.
- Sus últimos parámetros pueden tener valores predeterminados: `def log(text: String, level: Int = 1): void { ... }`. El valor predeterminado se calcula en cada llamada que lo omite.
- Sus argumentos se dan en orden, no por nombre. No admite varargs ni parámetros de tipo, pero los del método que la contiene están disponibles.
- Una llamada a sí misma en posición de retorno es [un bucle](#tail-recursion), como en un método: la pila no crece.

<!-- en: da65e290b9 -->
### Funciones locales que se llaman entre sí

`sum` llama a `atom`, que se declara después:

```onion
def value(s: String): Int {
  var at = 0
  def sum(): Int {
    var n = atom()
    while at < s.length() && s[at] == '+' { at++; n += atom() }
    return n
  }
  def atom(): Int {
    if s[at] == '(' { at++; val n = sum(); at++; return n }
    at++
    return s[at - 1] - '0'
  }
  return sum()
}

println(value("1+(2+3)+4"))   // 10
```

Esto funciona con funciones declaradas justo una tras otra. Otra instrucción entre ellas, como un `val`, termina el grupo: una función anterior no ve una posterior.

<!-- en: d0b7621d36 -->
## Expresiones lambda

<!-- en: f7478270b5 -->
### Sintaxis de lambda

Las funciones anónimas usan la sintaxis `(params) -> { body }`. Un valor de función se llama como cualquier función, con `f(args)`:

```onion
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

val result: Int = double(5)  // 10
```

Si se conoce el tipo de función esperado, se pueden omitir los tipos de los parámetros:

```onion
val double: (Int) -> Int = (x) -> { return x * 2; }
```

Cuando no se indica un tipo de función explícito, el tipo de retorno se infiere:

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

<!-- en: 7fdd9b70b0 -->
### Lambda con varios parámetros

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val sum: Int = add(3, 7)  // 10
```

<!-- en: 334fecef6e -->
### Lambda sin parámetros

```onion
val sayHello: () -> String = () -> { println("Hello!"); return "done"; }

sayHello()
```

<!-- en: 07680e65a0 -->
### Una lambda que se llama a sí misma

Un `val` con tipo de función puede usar su propio nombre dentro de la lambda:

```onion
val fact: (Int) -> Int = n -> if n <= 1 { 1 } else { n * fact(n - 1) }

println(fact(5))  // 120
```

El tipo es obligatorio. Si ya hay una función llamada `fact` al alcance, la llamada va a esa.

<!-- en: 176abfa0c9 -->
## Clausuras

Las lambdas pueden capturar variables del ámbito que las rodea:

```onion
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1
    return count;
  };
}

val counter: () -> Int = makeCounter()
println(counter())  // 1
println(counter())  // 2
println(counter())  // 3
```

<!-- en: ff8688f098 -->
### Captura de variables de bucle

```onion
var i: Int = 0
val filter: (String) -> String = (line: String) -> {
  i = i + 1
  return line + " (line " + i + ")";
}

println(filter("First"))   // "First (line 1)"
println(filter("Second"))  // "Second (line 2)"
```

<!-- en: 57dfc6c85f -->
## Tipos de función

Puedes usar las interfaces `Function0` a `Function10` o la sintaxis de flecha `(A, B) -> R` (con un solo parámetro, los paréntesis son opcionales: `A -> R`):

```onion
// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

// Function with no parameters
val func0: () -> Int = () -> { return 42; }
```

El número indica la cantidad de parámetros:
- `Function0` - Sin parámetros
- `Function1` - Un parámetro
- `Function2` - Dos parámetros
- ... hasta `Function10` - Diez parámetros

<!-- en: 4438d4847c -->
## Funciones de orden superior

Funciones que reciben o devuelven otras funciones:

```onion
def applyTwice(f: (Int) -> Int, value: Int): Int {
  val temp: Int = f(value)
  return f(temp)
}

val increment: (Int) -> Int = (x: Int) -> { return x + 1; }
val result: Int = applyTwice(increment, 5)  // 7
```

<!-- en: 073e300c63 -->
## Funciones recursivas

Las funciones pueden llamarse a sí mismas:

```onion
def factorial(n: Int): Int {
  if n <= 1 {
    return 1
  }
  return n * factorial(n - 1)
}

println(factorial(5))  // 120
```

<!-- en: b5735f3c4d -->
### Recursión de cola

**Optimización de llamadas de cola:** Onion convierte automáticamente en bucles las funciones recursivas de cola. Así, una recursión profunda no desborda la pila.

Al compilar con `--verbose`, el compilador registra qué métodos se optimizan por recursión de cola.

Las funciones recursivas de cola admiten recursiones muy profundas sin desbordar la pila:

```onion
// Tail-recursive factorial with accumulator
def factorialTail(n: Int, acc: Int): Int {
  if (n <= 1) {
    return acc
  }
  return factorialTail(n - 1, n * acc)  // Tail call - optimized to loop
}

def factorial(n: Int): Int {
  return factorialTail(n, 1)
}

println(factorial(5))     // 120
println(factorial(1000))  // Works without stack overflow!
```

**¿Qué es la recursión de cola?** Una llamada recursiva está en «posición de cola» cuando es la última operación antes de retornar. El compilador detecta este patrón y convierte la recursión en un bucle eficiente.

**Ventajas:**
- Evita el `StackOverflowError` en recursiones profundas
- Uso constante de la pila
- Rendimiento equivalente al de un bucle

**Limitaciones:**
- La autorrecursión directa se optimiza automáticamente; la recursión mutua (dos o más métodos que se llaman entre sí en posición de cola) *no* se detecta automáticamente
- La llamada recursiva debe estar en posición de retorno (sin operaciones después de la llamada)
- Una [función local](#local-functions) también se optimiza, igual que una [lambda que se llama a sí misma](#lambda-that-calls-itself)

<!-- en: 4bd7b91da8 -->
### Recursión mutua

La detección automática no reconoce dos métodos que se llaman entre sí en posición de cola: cada llamada va a un método *distinto*, así que nunca parece «un método que se llama a sí mismo». Marca todos los métodos del grupo con `@TailRecursive` para activarla; el compilador los fusiona en un único método con una máquina de estados en lugar de un bucle:

```onion
class Parity {
private:
  @TailRecursive
  def isEven(n: Int): Boolean {
    if n == 0 { return true }
    return isOdd(n - 1)
  }

  @TailRecursive
  def isOdd(n: Int): Boolean {
    if n == 0 { return false }
    return isEven(n - 1)
  }
public:
  def check(n: Int): Boolean = isEven(n)
}

println(new Parity().check(100000))  // true, no stack overflow
```

El grupo solo se optimiza si todos sus miembros son `private`, comparten el tipo de retorno y los tipos de los parámetros, y cada llamada de cola dentro del grupo va a otro miembro. Un grupo anotado que no cumple estos requisitos no es un error: la anotación simplemente no tiene efecto, y el compilador emite el aviso `W0016` para señalarlo al compilar, en vez de que acabe en un `StackOverflowError`. Consulta los requisitos completos en [Optimización de llamadas de cola](../compiler/tail-call-optimization.md#mutual-recursion-with-tailrecursive).

<!-- en: d80357b363 -->
## Sobrecarga de métodos

Una clase puede tener varios métodos con el mismo nombre y distintos tipos de parámetros:

```onion
class Calculator {
  public:
    def add(a: Int, b: Int): Int = a + b

    def add(a: Double, b: Double): Double = a + b

    def add(a: String, b: String): String = a + b
}

val calc: Calculator = new Calculator
println(calc.add(5, 3))           // 8
println(calc.add(2.5, 3.7))       // 6.2
println(calc.add("Hello", "!"))   // "Hello!"
```

<!-- en: 7fe1b3439e -->
## Métodos estáticos

Los métodos pueden ser estáticos (de la clase) en lugar de pertenecer a la instancia:

```onion
class MathUtils {
  public:
    static def square(x: Int): Int = x * x

    static def cube(x: Int): Int = x * x * x
}

// Call static methods with ::
println(MathUtils::square(5))  // 25
println(MathUtils::cube(3))    // 27
```

<!-- en: 24c1feb7d8 -->
## Ejemplos de funciones

<!-- en: 542dbb6421 -->
### Función de filtrado

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def filterLines(lines: List[String], predicate: (String) -> Boolean): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach line: String in lines {
    if predicate(line) {
      result << line
    }
  }

  return result
}

val startsWithError: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

val lines: List[String] = ["INFO: OK", "ERROR: Failed", "ERROR: Timeout"]
val errors: List[String] = filterLines(lines, startsWithError)
```

<!-- en: 569c06a01e -->
### Función de transformación

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def mapLines(lines: List[String], transform: (String) -> String): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach line: String in lines {
    result << transform(line)
  }

  return result
}

val toUpper: (String) -> String = (s: String) -> { return s.toUpperCase(); }

val lines: List[String] = ["hello", "world"]
val upper: List[String] = mapLines(lines, toUpper)
```

<!-- en: 0f443fd6dc -->
## Buenas prácticas

<!-- en: 4cdee96386 -->
### Responsabilidad única

Cada función debe hacer bien una sola cosa:

```onion
// Good: Each function has a single purpose
def readFile(path: String): String { ... }
def parseData(content: String): Data { ... }
def validateData(data: Data): Boolean { ... }

// Bad: Function does too much
def processFile(path: String): Boolean {
  // Reads, parses, validates, and saves
  ...
}
```

<!-- en: 44f668c5d2 -->
### Nombres descriptivos

Usa nombres de función claros y descriptivos:

```onion
// Good
def calculateTotalPrice(items: Item[]): Double { ... }
def isValidEmail(email: String): Boolean { ... }

// Bad
def calc(arr: Item[]): Double { ... }
def check(s: String): Boolean { ... }
```

<!-- en: 65833d821b -->
### Funciones cortas

Procura que cada función quepa en una pantalla:

```onion
def processOrder(order: Order): Boolean {
  if !validateOrder(order) {
    return false
  }

  if !chargePayment(order) {
    return false
  }

  if !shipOrder(order) {
    return false
  }

  true
}
```

<!-- en: ba2a621d7a -->
## Próximos pasos

- [Clases y objetos](classes-and-objects.md) - Métodos en las clases
- [Expresiones lambda](lambda-expressions.md) - Las lambdas en profundidad
- [Ejemplos](../examples/functional.md) - Ejemplos de programación funcional
