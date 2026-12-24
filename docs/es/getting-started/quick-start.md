<!-- en: 1b80019c20 -->
# Inicio rápido

Esta guía recorre lo esencial de Onion para que seas productivo cuanto antes.

<!-- en: 60cd8713c2 -->
## Variables y tipos

Onion es de tipado estático. Las declaraciones locales `val` / `var` pueden llevar una anotación de tipo, u omitirla cuando hay un valor inicial:

```onion
// Type annotation
val name: String = "Alice"
val age: Int = 30
val price: Double = 19.99

// Type inference (local only)
val count = 42         // Inferred as Int
var greeting = "Hello" // Inferred as String
```

<!-- en: a4f7c290de -->
## Control de flujo

<!-- en: f5f0d312b7 -->
### If-Else

```onion
val x: Int = 10

if x > 5 {
  println("x is greater than 5")
} else {
  println("x is 5 or less")
}
```

<!-- en: 5a5f1ae0bd -->
### Bucle while

```onion
var i: Int = 0
while i < 5 {
  println(i)
  i = i + 1
}
```

<!-- en: 387dcc6b5a -->
### Bucle for

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println("Count: " + i)
}
```

<!-- en: e8f96be3f1 -->
### Bucle foreach

```onion
val names: java.util.List[String] = ["Alice", "Bob", "Charlie"]
foreach name: String in names {
  println("Hello, " + name)
}
```

<!-- en: 8ad39685c3 -->
### Match (coincidencia de patrones)

```onion
val score: Int = 85

score match {
  case 90..100 =>
    println("Grade: A")
  case 80..<90 =>
    println("Grade: B")
  case 70..<80 =>
    println("Grade: C")
  case _ =>
    println("Grade: F")
}
```

<!-- en: 98c1a37df1 -->
## Funciones

<!-- en: 5551b8c5bd -->
### Función básica

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("World")
println(message)
```

<!-- en: ef684bfe77 -->
### Expresiones lambda

```onion
// Lambda syntax: (params) -> { body }
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val result: Int = add(5, 3)  // 8
println(result)
```

<!-- en: 6700d53fb5 -->
### Función con varios parámetros

```onion
def multiply(a: Int, b: Int): Int = a * b

println(multiply(6, 7))  // 42
```

<!-- en: 6985cd4223 -->
## Listas y mapas

```onion
val colors = ["red", "green", "blue"]
val ages = ["alice": 30, "bob": 25]

println(colors[0])        // "red"
println(colors.size)      // 3
println(ages["alice"])    // 30

foreach color: String in colors {
  println(color)
}
```

Las operaciones encadenadas vienen integradas, así que rara vez necesitas un índice:

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

La biblioteca estándar recibe y devuelve listas. Los arreglos existen para hablar con Java (`main(args: String[])`, `byte[]`) y usan `.length` donde una lista usa `.size`.

<!-- en: 42b1456afd -->
## Clases y objetos

<!-- en: 68d284783b -->
### Clase básica

```onion
class Person {
  val name: String
  var age: Int

  public:
    def this(n: String, a: Int) {
      this.name = n
      this.age = a
    }

    def greet: String = "Hello, I'm " + this.name
}

val person: Person = new Person("Alice", 30)
println(person.greet)
```

Puntos clave:
- Se accede a los campos con `this.field`
- Los miembros son privados por defecto
- Usa `public:` para marcar los miembros públicos
- `def this` declara un constructor

<!-- en: 7f72ddf620 -->
### Herencia

```onion
interface Logger {
  def log(message: String): void
  def count(): Int
}

class BasicLogger conforms Logger {
  var n: Int

  public:
    def this { this.n = 0 }
    def log(message: String): void {
      this.n = this.n + 1
      println(message)
    }
    def count(): Int = n
}

// `forward` auto-implements the Logger interface by delegating to `delegate`.
class PrefixLogger conforms Logger {
  forward val delegate: Logger

  public:
    def this(delegate: Logger) {
      this.delegate = delegate
    }
}
```

Sintaxis:
- `class Child extends Parent` - extiende una clase
- `class Impl conforms Interface` - implementa una interfaz
- `class Multi extends Parent conforms Interface` - ambas cosas
- `forward val m: Interface` - implementa `Interface` automáticamente delegando en `m`

<!-- en: b5ca04976f -->
## Interoperabilidad con Java

Onion accede a las bibliotecas de Java sin fricción:

```onion
import {
  java.io.File;
  javax.swing.JFrame;
  javax.swing.JButton;
}

val frame: JFrame = new JFrame("My Window")
frame.setSize(400, 300)
frame.setVisible(true)

val file: File = new File("data.txt")
if file.exists {
  println("File exists!")
}
```

<!-- en: a67cc138b0 -->
### Clases comunes de Java

```onion
// Math operations
val random: Double = Math::random()
val sqrt: Double = Math::sqrt(16.0)

// String operations
val upper: String = "hello".toUpperCase()
val length: Int = "hello".length

// Parsing
val num: Int = JInteger::parseInt("42")
```

<!-- en: d45c27e5f4 -->
## Manejo de excepciones

```onion
try {
  val value: Int = JInteger::parseInt("not a number")
  println(value)
} catch e: NumberFormatException {
  println("Invalid number format: " + e.getMessage)
}
```

<!-- en: 7d8adcd05c -->
## Conversión de tipos

Usa la palabra clave `as` para convertir tipos. Si encadenas llamadas a métodos, usa paréntesis:

```onion
val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int

val obj: Object = "Hello"
val str: String = obj as String

// When chaining method calls, parentheses are required
val btn: Object = getButton()
val text: String = (btn as JButton).getText()
```

<!-- en: c3a530ad0a -->
## Sistema de módulos

```onion
// Import Java classes
import {
  java.util.ArrayList;
  java.util.HashMap;
  java.io.File;
}

// Use fully qualified names without import
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
```

<!-- en: c148b716b0 -->
## Shapes: leer datos desordenados

Esta es la parte de Onion que no se parece a los lenguajes anteriores. Una cláusula `shape` describe cómo se corresponden un texto y un registro, y ambas direcciones salen de esa única descripción:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
  shape doc  = json
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

La lectura devuelve un `Outcome`: un valor, o **todos** los motivos por los que no lo hay:

```onion
val o = Pt::text().parse("3,x")
if o.isOk() { println(o.get().x()) }
else        { println(o.describe()) }
// <input>:1: : expected match of /(-?\d+),(-?\d+)/, found 3,x
```

Un fallo sabe de dónde viene y qué esperaba. `null` no puede decirte ninguna de las dos cosas.

Y al leer muchas líneas se conservan las que fallaron, en lugar de descartarlas:

```onion
val each = file"points.txt".eachLine(Pt::text())
println(Outcome::values(each).size + " read, " + Outcome::defects(each).size + " not")
```

El `ensures result` de arriba no es un comentario. El compilador ejecuta `roundtrip` con valores de muestra durante la compilación, y una respuesta falsa es un error de compilación. Consulta la [guía de Shapes](../guide/shapes.md).

<!-- en: 3985b147e9 -->
## Siguientes pasos

- [Shapes](../guide/shapes.md) - La parte diferente: fronteras, `Outcome` y reversibilidad
- [Guía del lenguaje](../guide/overview.md) - Las características del lenguaje a fondo
- [Ejemplos](../examples/overview.md) - Programas de ejemplo más completos
- [Referencia de herramientas](../tools/compiler.md) - Conoce las opciones del compilador
