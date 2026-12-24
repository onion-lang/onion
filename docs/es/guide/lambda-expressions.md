<!-- en: e8ec7d6bd8 -->
# Expresiones lambda

Las expresiones lambda son una forma concisa de crear funciones anónimas en Onion.

<!-- en: db4ac7975e -->
## Sintaxis de las lambdas

Las lambdas se escriben `(parameters) -> body`, donde el cuerpo es una expresión o un bloque:

```onion
// Expression body
val double = (x: Int) -> x * 2

// Bare single parameter (type inferred from the expected function type)
val triple: Int -> Int = x -> x * 3

// Multiple parameters
val add = (a: Int, b: Int) -> a + b

// Block body for multiple statements
val greet: () -> String = () -> { println("Hello!"); return "done"; }
```

<!-- en: 495dc7635d -->
### Lambdas finales

Cuando una lambda es el último argumento de una llamada, puede ir detrás de ella como un bloque entre llaves. Los parámetros van antes de `->`, dentro de las llaves, y una lambda sin parámetros no necesita flecha: la última expresión del bloque es su valor. Funciona en llamadas de instancia, estáticas y sin calificar, con o sin lista de argumentos en medio:

```onion
list.map { x -> x * 2 }
list.fold(0) { acc, x -> acc + x }
val f: Future[Int] = Future::async { compute() }
val g: Future[Int] = Future::async { -> compute() }   // same, with an explicit arrow
Timing::measure("step") { expensiveOperation() }
```

Los parámetros con valor por defecto que van antes de la lambda se pueden omitir, y los argumentos anteriores a ella pueden llevar nombre:

```onion
def retry(times: Int, wait: Int = 100, body: () -> Int): Int = body()

retry(3) { 5 }               // retry(3, body = () -> 5)
retry(times = 3) { 5 }
```

Una sobrecarga que acepta los argumentos en el orden escrito tiene prioridad.

Un parámetro que sea un registro, un `Map.Entry`, una lista o un array se puede descomponer en el acto. Los paréntesis marcan las partes y `_` ignora una:

```onion
val prices = ["tea", "milk"].zip([300, 200])
println(prices.map { (name, yen) -> "#{name}: #{yen}" })       // [tea: 300, milk: 200]
println(prices.fold(0) { total, (_, yen) -> total + yen })     // 500
```

- `{ (a, b) -> ... }` recibe **un** valor de dos partes. `{ a, b -> ... }` recibe **dos** valores, como los que dan los métodos propios de un mapa: `ages.filter { name, age -> age > 20 }`.
- Usar una forma donde hace falta la otra es E0101, con una pista que muestra la correcta.

En una posición de condición (la condición de `if`, `while` y `do ... while`, la colección de `foreach ... in`, el valor examinado por `match`, la cabecera de `for`), una `{` sola es el bloque de sentencias, así que `if flag { ... }` y `foreach x in xs { ... }` significan lo de siempre. Ahí solo la forma con flecha es una lambda; para pasar una lambda sin flecha dentro de una condición, pon la llamada entre paréntesis:

```onion
if xs.any { x -> x > 0 } { println("positive") }   // arrow form: a lambda
if (once { 1 }) == 1 { println("one") }             // parenthesized: a lambda
if ready { println("go") }                          // block of the if
```

Dentro de una lista de argumentos, o en cualquier otro sitio donde se espera un valor, una lambda entre llaves necesita su flecha. Ahí `{ -> body }` es una lambda sin parámetros, de modo que una llamada que recibe dos lambdas puede usar las llaves para ambas. Sin la flecha, `{ "c" }` es un bloque cuyo valor es `"c"`, no una lambda:

```onion
opt.fold({ -> "none" }, { s -> s.toUpperCase() })
val h: () -> Int = { -> 7 }
twice({ "c" })     // E0005: the argument is the String "c"
```

<!-- en: 3046f6048b -->
## Inferencia de tipos

Cuando se conoce el tipo de función de destino, los tipos de los parámetros se pueden omitir:

```onion
val add: (Int, Int) -> Int = (x, y) -> { return x + y; }
```

Si la lambda no tiene un tipo de función explícito, el tipo de retorno se infiere de su cuerpo:

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

Cuando no hay un tipo de función de destino, los tipos de los parámetros deben ser explícitos.

Una lambda también toma los tipos de sus parámetros de los demás argumentos, estén donde estén:

```onion
def check[T](test: T -> Boolean, make: () -> T): Boolean = test.call(make.call())
def chain[T, U](x: T, f: T -> U, g: U -> Boolean): Boolean = g.call(f.call(x))

check((n) -> n > 2) { 3 }                  // `make` gives an Int, so `n` is an Int
chain(3, (x) -> "n" + x) { s -> s.length() == 2 }   // `f` gives a String, so `s` is a String
```

Los argumentos se siguen ejecutando en el orden en que están escritos.

<!-- en: 9386a1368a -->
## Llamar a las lambdas

Los valores de función se llaman directamente con la sintaxis de llamada:

```onion
val double = (x: Int) -> x * 2
println(double(21))   // 42
```

Por dentro, un valor de función es un objeto que implementa `onion.Function0` .. `onion.Function10`, cuyo único método es `call`; `double(21)` se compila como `double.call(21)`. El código Java lo invoca por ese nombre.

Cualquier valor que sea una función se llama igual, con el `(` en la misma línea:

```onion
def adder(n: Int): Int -> Int = x -> x + n
val steps: List[Int -> Int] = [adder(1), adder(10)]

println(adder(1)(2))             // 3
println(steps[1](5))             // 15
println(((x: Int) -> x * x)(7))  // 49
```

También un campo que guarda una función. Un método o un método de extensión con ese nombre tiene prioridad:

```onion
class Rule(val check: Int -> Boolean) { }

val even = new Rule(n -> n % 2 == 0)
println(even.check(4))           // true
```

<!-- en: dce76680e1 -->
## Tipos de función

El tipo de una lambda se puede escribir con la sintaxis de flecha `(A, B) -> R`. Con un solo parámetro, los paréntesis son opcionales (`A -> R`):

```onion
// Function with 0 parameters
val func0: () -> Int = () -> { return 42; }
val value: Int = func0()

// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }
val doubled: Int = func1(10)

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val sum: Int = func2(3, 7)
```

Un tipo de función puede ir entre paréntesis. `(Int -> Int)` es `Int -> Int`, y se lee mejor después de `as`:

```onion
val stored: Object = (x: Int) -> x * 2
val twice = stored as (Int -> Int)
println(twice(21))   // 42
```

<!-- en: bd66163707 -->
### Funciones que devuelven void

En las lambdas que solo tienen efectos secundarios, el tipo de retorno se puede escribir `void` o `Unit`. En ejecución se borran a `Object`, así que el cuerpo de la lambda devuelve `null`:

```onion
def repeat(n: Int, block: () -> Unit): void {
  for var i: Int = 0; i < n; i = i + 1 {
    block()
  }
}

repeat(3, () -> { println("tick") })
```

Nadie recoge el valor de una lambda así, por lo que las ramas de un `try`, `if` o `match` final no necesitan un tipo común. Lo mismo vale para una interfaz de Java cuyo método devuelve `void`:

```onion
repeat(1) { try { Integer::parseInt("x") } catch e: Exception { println("not a number") } }
```

Donde el resultado se usa, todas las ramas deben seguir dando un valor (`E0000`).

<!-- en: c9a26fadc8 -->
## Pasar una función o un método

Donde se espera una función, basta con su nombre:

```onion
def twice(n: Int): Int = n * 2

println([1, 2].map(twice))        // [2, 4]
val f: Int -> Int = twice
[1, 2].forEach(println)
```

El nombre puede ser el de una función de este archivo, de otro archivo o de una biblioteca importada, un método de la clase en la que estás o un método estático que importas. Una variable con el mismo nombre tiene prioridad.

Para un método de otra clase, escribe `Type::method`:

```onion
val nums = ["1", "2"].map(Json::parse)       // s -> Json::parse(s)
val names = [" a ", "b "].map(String::trim)  // (s: String) -> s.trim()
["x", "y"].forEach(IO::println)
val larger: (Int, Int) -> Int = Math::max
```

- Un método estático recibe los argumentos de la función. Un método de instancia recibe primero su receptor.
- Si el nombre existe en ambas clases de método, se elige el estático.
- Como argumento de una llamada, se usa la sobrecarga con menos parámetros. Escribe una lambda para usar otra.
- Un campo estático, o una función que devuelve un valor sin argumentos, sigue siendo ese valor.
- `val f = String::trim` es E0004 y `val f = twice` es E0002, porque nada indica a qué tipo de función se refiere.

<!-- en: 8a805bdc18 -->
## Interfaces funcionales de Java (conversión SAM)

Las lambdas se convierten a cualquier interfaz de Java con un solo método abstracto:

```onion
val r: Runnable = () -> println("ran")
new Thread(r).start()

val cmp: Comparator[Integer] = (a, b) -> (b as Int) - (a as Int)
Collections::sort(xs, cmp)

// Argument position works too
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 7d154db864 -->
### Argumentos de tipo primitivos

Onion envuelve los argumentos de tipo primitivos en las interfaces genéricas, así que `Comparator[Int]` se representa internamente como `Comparator[Integer]`. Aun así, puedes escribir los parámetros de la lambda con sus tipos primitivos:

```onion
import { java.util.Comparator }

val cmp: Comparator[Int] = (a: Int, b: Int) -> a - b
Collections::sort(xs, cmp)

// The same lambda can be written directly at argument position.
Collections::sort(xs, (a: Int, b: Int) -> a - b)
```

El compilador hace corresponder los tipos primitivos de los parámetros con la firma envuelta de la interfaz y genera automáticamente el método puente necesario. También funciona con tipos de retorno primitivos:

```onion
import { java.util.function.Supplier }

val s: Supplier[Int] = () -> 42
```

<!-- en: c2cb8346fe -->
## Clausuras

Las lambdas pueden capturar variables del ámbito que las rodea:

<!-- en: c509e36649 -->
### Clausura simple

```onion
val multiplier: Int = 10
val multiply: (Int) -> Int = (x: Int) -> { return x * multiplier; }

println(multiply(5))  // 50
```

<!-- en: 4b554d65fb -->
### Clausuras que modifican

Las clausuras pueden modificar las variables capturadas:

```onion
var count: Int = 0
val increment: () -> Int = () -> {
  count = count + 1
  return count;
}

println(increment())  // 1
println(increment())  // 2
println(increment())  // 3
```

<!-- en: 4521bfba4a -->
### Fábrica de contadores

```onion
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1
    return count;
  };
}

val counter1: () -> Int = makeCounter()
val counter2: () -> Int = makeCounter()

println(counter1())  // 1
println(counter1())  // 2
println(counter2())  // 1
println(counter1())  // 3
```

<!-- en: 3563a451d1 -->
## Funciones de orden superior

Funciones que aceptan lambdas como parámetros:

<!-- en: 6310b98a8f -->
### Función de filtrado

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def filter(items: List[String], predicate: (String) -> Boolean): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach item: String in items {
    if predicate(item) {
      result << item
    }
  }

  return result
}

val lines: List[String] = [
  "INFO: System started",
  "ERROR: Connection failed",
  "INFO: Processing data",
  "ERROR: Timeout"
]

val isError: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

val errors: List[String] = filter(lines, isError)
foreach error: String in errors {
  println(error)
}
// Output:
// ERROR: Connection failed
// ERROR: Timeout
```

<!-- en: f46926caa9 -->
### Función de transformación

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def map(items: List[String], transform: (String) -> String): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach item: String in items {
    result << transform(item)
  }

  return result
}

val words: List[String] = ["hello", "world", "onion"]
val toUpper: (String) -> String = (s: String) -> { return s.toUpperCase(); }

val upper: List[String] = map(words, toUpper)
foreach word: String in upper {
  println(word)
}
// Output:
// HELLO
// WORLD
// ONION
```

<!-- en: a80322774b -->
### Función de reducción

```onion
import { java.util.List; }

def reduce(items: List[Int], operation: (Int, Int) -> Int, initial: Int): Int {
  var accumulator: Int = initial

  foreach item: Int in items {
    accumulator = operation(accumulator, item)
  }

  return accumulator
}

val numbers: List[Int] = [1, 2, 3, 4, 5]
val sum: (Int, Int) -> Int = (acc: Int, n: Int) -> { return acc + n; }

val total: Int = reduce(numbers, sum, 0)
println(total)  // 15
```

<!-- en: f818a3ffba -->
## Ejemplos prácticos

<!-- en: 8231e5035b -->
### Filtrar líneas

```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

def filterFile(filename: String, predicate: (String) -> Boolean): void {
  val reader: BufferedReader = new BufferedReader(
    new FileReader(filename)
  )

  var line: String? = null
  while (line = reader.readLine()) != null {
    if predicate(line) {
      println(line)
    }
  }

  reader.close()
}

// Filter lines starting with ERROR
val errorFilter: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

filterFile("logfile.txt", errorFilter)
```

<!-- en: 840ee27c53 -->
### Comparador de ordenación propio

```onion
import {
  java.util.ArrayList;
  java.util.Collections;
  java.util.Comparator;
}

class LambdaComparator conforms Comparator[Object] {
  val compareFunc: (Object, Object) -> Int

  public:
    def this(func: (Object, Object) -> Int) {
      this.compareFunc = func
    }

    def compare(a: Object, b: Object): Int = compareFunc(a, b)
}

val list: ArrayList[String] = new ArrayList[String]()
list << "banana"
list << "apple"
list << "cherry"

val alphabetical: (Object, Object) -> Int = (a: Object, b: Object) -> {
  val s1: String = (a as String)
  val s2: String = (b as String)
  return s1.compareTo(s2);
}

val comparator: LambdaComparator = new LambdaComparator(alphabetical)
Collections::sort(list, comparator)

foreach item: Object in list {
  println((item as String))
}
// Output:
// apple
// banana
// cherry
```

<!-- en: fa8e633f5d -->
### Manejadores de eventos

```onion
import {
  javax.swing.JButton;
  java.awt.event.ActionListener;
  java.awt.event.ActionEvent;
}

class LambdaActionListener conforms ActionListener {
  val handler: (ActionEvent) -> Int

  public:
    def this(h: (ActionEvent) -> Int) {
      this.handler = h
    }

    def actionPerformed(event: ActionEvent): void {
      handler(event)
    }
}

val button: JButton = new JButton("Click me")

val onClick: (ActionEvent) -> Int = (event: ActionEvent) -> {
  println("Button was clicked!")
  return 0
}

val listener: LambdaActionListener = new LambdaActionListener(onClick)
button.addActionListener(listener)
```

<!-- en: b570f1fa73 -->
## Buenas prácticas con lambdas

<!-- en: 297e99483a -->
### Mantén las lambdas cortas

```onion
// Good: Simple, focused lambda
val isEven: (Int) -> Boolean = (n: Int) -> { return n % 2 == 0; }

// Bad: Complex lambda (use named function instead)
val complex: (Int) -> Int = (n: Int) -> {
  val temp: Int = n * 2
  val result: Int = temp + 10
  if result > 100 {
    return result / 2;
  } else {
    return result * 3;
  }
}
```

<!-- en: b37fd52d7f -->
### Usa nombres de variables descriptivos

```onion
// Good
val filterErrors: (String) -> Boolean = (logLine: String) -> { return logLine.startsWith("ERROR"); }

// Bad
val f: (String) -> Boolean = (x: String) -> { return x.startsWith("ERROR"); }
```

<!-- en: fb012a786b -->
### Evita los efectos secundarios cuando sea posible

```onion
// Good: Pure function
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

// Less ideal: Side effect
var count: Int = 0
val incrementCounter: () -> Int = () -> {
  count = count + 1  // Modifies external state
  return count
}
```

<!-- en: 8968c2b685 -->
## Próximos pasos

- [Funciones](functions.md) - Funciones con nombre y métodos
- [Clases y objetos](classes-and-objects.md) - Programación orientada a objetos
- [Ejemplos](../examples/functional.md) - Ejemplos de programación funcional
