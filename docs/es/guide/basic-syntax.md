<!-- en: cd444f31cc -->
# Sintaxis básica

Esta guía cubre los elementos sintácticos fundamentales del lenguaje de programación Onion.

<!-- en: 5adaacd267 -->
## Comentarios

Los comentarios se escriben como en C y Java:

```onion
// Single-line comment

/*
 * Multi-line comment
 * Spans multiple lines
 */
```

<!-- en: e68ef70099 -->
## Variables

<!-- en: cec8d298e8 -->
### Declaración de variables

Las variables se declaran con `val` (inmutable) o `var` (mutable). Las declaraciones locales pueden omitir el tipo cuando hay un valor inicial; si no lo hay, escribe el tipo de forma explícita:

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val price: Double = 19.99
val isActive: Boolean = true
```

Las asignaciones actualizan variables existentes; no declaran otras nuevas.

<!-- en: 539baab165 -->
### Convenciones de nombres

- Los nombres de variables usan camelCase: `firstName`, `totalCount`
- Los nombres de clases usan PascalCase: `Person`, `Calculator`
- A los campos se accede con `this.field`

<!-- en: 0ecddfbb00 -->
## Tipos primitivos

Onion admite los tipos primitivos habituales de la JVM:

| Tipo | Descripción | Ejemplo |
|------|-------------|---------|
| `Int` | Entero de 32 bits | `42` |
| `Long` | Entero de 64 bits | `42L` |
| `Double` | Coma flotante de 64 bits | `3.14` |
| `Float` | Coma flotante de 32 bits | `3.14f` |
| `Boolean` | verdadero o falso | `true`, `false` |
| `Char` | Un solo carácter | `'A'` |
| `Byte` | Entero de 8 bits | `127` |
| `Short` | Entero de 16 bits | `1000` |

<!-- en: 21c8d3ed4c -->
## Literales

<!-- en: 8f0a5f2ffa -->
### Literales de cadena

```onion
val greeting: String = "Hello, World!"
val multiline: String = "Line 1\nLine 2\nLine 3"
val withQuotes: String = "She said \"Hello\""
```

<!-- en: f10f5ce3bc -->
### Literales numéricos

```onion
val decimal: Int = 42
val hex: Int = 0xFF
val binary: Int = 0b1010
val octal: Int = 077
val longValue: Long = 100L
val byteValue: Byte = 5B
val shortValue: Short = 5S
val doubleValue: Double = 3.14
val floatValue: Float = 3.14f
val scientific: Double = 1.23e10
```

Los guiones bajos agrupan dígitos en cualquier literal numérico:

```onion
val million = 1_000_000
val mask = 0xFF_FF
val flags = 0b1010_1010
val precise = 1_234.5
```

<!-- en: 19b7c161e6 -->
### Literales de carácter

```onion
val letter: Char = 'A'
val newline: Char = '\n'
val tab: Char = '\t'
```

<!-- en: c9c81d809b -->
### Literales booleanos

```onion
val isTrue: Boolean = true
val isFalse: Boolean = false
```

<!-- en: 9b8083ba20 -->
### Literal nulo

```onion
val nullable: String? = null   // null needs a nullable type (W0012 otherwise)
```

<!-- en: e844bf426f -->
## Operadores

<!-- en: d827676d34 -->
### Operadores aritméticos

```onion
val a: Int = 10
val b: Int = 3

val sum: Int = a + b        // 13
val diff: Int = a - b       // 7
val product: Int = a * b    // 30
val quotient: Int = a / b   // 3
val remainder: Int = a % b  // 1
```

<!-- en: 179f176bec -->
### Operadores de comparación

```onion
val x: Int = 5
val y: Int = 10

x == y  // false (equal)
x != y  // true  (not equal)
x < y   // true  (less than)
x > y   // false (greater than)
x <= y  // true  (less than or equal)
x >= y  // false (greater than or equal)
```

<!-- en: 6da96c262f -->
### Operadores lógicos

```onion
val a: Boolean = true
val b: Boolean = false

a && b  // false (logical AND)
a || b  // true  (logical OR)
!a      // false (logical NOT)
```

<!-- en: 9f815a4008 -->
### Operadores de asignación

```onion
var x: Int = 10

x = 20       // Simple assignment
x += 5       // Add and assign
x -= 3       // Subtract and assign
x *= 2       // Multiply and assign
```

<!-- en: 960869a9b6 -->
### Incremento y decremento

```onion
var count: Int = 0
count++      // 1
count--      // 0
```

<!-- en: 49522c30ca -->
### Operador de conversión de tipos

La palabra clave `as` convierte tipos. Si después encadenas una llamada a un método, usa paréntesis:

```onion
val x: Double = 3.14
val y: Int = x as Int  // Cast to Int (3)

val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int

// When chaining method calls, parentheses are required
val btn: Object = getButton()
val text: String = (btn as JButton).getText()
```

<!-- en: 2bbb3ae3c8 -->
### Operador para añadir a listas

El operador `<<` añade elementos a una lista:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"
```

En un `StringBuilder`, `sb << "text"` es `sb.append("text")`.

<!-- en: 370d505098 -->
## Listas y mapas

Escribe una lista entre corchetes. Es lo que usarás casi siempre: la biblioteca estándar recibe y devuelve listas, nunca arrays.

```onion
val colors = ["red", "green", "blue"]
val scores = [95.5, 87.3, 91.0]
val empty: List[String] = []          // annotate when there is nothing to infer from
```

Lee y escribe elementos con `[]`, y obtén el tamaño con `.size`:

```onion
val first = colors[0]      // "red"
val n = colors.size        // 3
```

Un literal de mapa empareja claves con valores:

```onion
val ages = ["alice": 30, "bob": 25]
val lookup = ages["alice"]            // 30
val nothing: Map[String, Int] = [:]   // the empty map
```

Las listas traen operaciones encadenables incorporadas, así que rara vez necesitas un índice:

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

Consulta [Colecciones](collections.md) para verlo todo.

<!-- en: 38e2caa951 -->
### Arrays

Los arrays existen, pero los necesitas en un solo sitio: al hablar con Java. Los casos habituales son `main(args: String[])`, `byte[]` para E/S binaria y los argumentos variables.

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val length: Int = buffer.length   // .length, not .size — arrays are the Java type
```

`args.toList` convierte un array en lista cuando quieres volver a usar las operaciones encadenables.

<!-- en: 0c077656c3 -->
## Expresiones

<!-- en: de218e72f2 -->
### Expresiones aritméticas

```onion
val result: Int = (10 + 5) * 2 - 3  // 27
val average: Double = (10 + 20 + 30) / 3.0
```

<!-- en: 3e077f50a5 -->
### Concatenación de cadenas

```onion
val firstName: String = "Alice"
val lastName: String = "Smith"
val fullName: String = firstName + " " + lastName

val age: Int = 30
val message: String = "I am " + age + " years old"
```

<!-- en: 908c534a10 -->
### Llamadas a métodos

```onion
// Static method call
println("Hello")

// Instance method call
val text: String = "hello"
val upper: String = text.toUpperCase()
val len: Int = text.length
```

<!-- en: dc8be68e44 -->
### Creación de objetos

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
val array: String[] = new String[10]
val grid: Int[][] = new Int[2][3]    // 2 rows of 3
val rows: Int[][] = new Int[3][]     // 3 rows, each null until assigned
rows[0] = new Int[5]
```

<!-- en: 8f9ed94d94 -->
## Elementos de un bloque

<!-- en: 3696e3efff -->
### Expresiones en bloques

Cualquier expresión puede aparecer directamente dentro de un bloque:

```onion
println("Hello")
var x: Int = 10
x = x + 1
```

<!-- en: e3a0c4c627 -->
### Expresiones de bloque

Los bloques se encierran entre llaves:

```onion
{
  val temp: Int = 5
  println(temp)
  // temp is only visible in this block
}
```

<!-- en: e46e696e3c -->
## Ámbito y visibilidad

<!-- en: 8b461c4c61 -->
### Variables locales

Las variables declaradas en un método o bloque son locales a ese ámbito:

```onion
def method: void {
  val local: Int = 10
  // local is only visible here
}
```

<!-- en: f21919d478 -->
### Campos

Los campos se declaran con `val` / `var` y se accede a ellos con `this.field`:

```onion
class Example {
  var count: Int
  val name: String = "default"

  public:
    def increment: void {
      this.count = this.count + 1
    }
}
```

<!-- en: 372ecccc04 -->
### Modificadores de acceso

Los miembros son privados de forma predeterminada. Usa `public:` para marcar los públicos:

```onion
class Person {
  val ssn: String = "000-00-0000"  // Private by default

  public:
    val name: String = "Alice"  // Public

    def getName: String = this.name  // Public method
}
```

<!-- en: 2354489eaa -->
## Interfaces

Una interfaz declara firmas de métodos sin cuerpo. Una interfaz entera puede caber en una sola línea, y tras un método sin cuerpo puede ir la `}` de cierre en la misma línea:

```onion
interface Shape { def area(): Double }

class Circle extends Object conforms Shape {
  val r: Double
public:
  def this(r: Double) { this.r = r }
  override def area(): Double = 3.14 * this.r * this.r
}

val s: Shape = new Circle(2.0)
println(s.area())   // 12.56
```

<!-- en: e29c4f55b3 -->
## Sistema de módulos

<!-- en: ad86c77e93 -->
### Sentencias de importación

Importa clases de Java para usarlas en tu código Onion:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val map: HashMap[String, String] = new HashMap[String, String]()
val file: File = new File("data.txt")
```

<!-- en: ccc8759435 -->
### Nombres completamente cualificados

También puedes usar nombres completamente cualificados sin importar:

```onion
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
```

<!-- en: c5077a3cc8 -->
## Próximos pasos

- [Variables y tipos](variables-and-types.md) - El sistema de tipos en profundidad
- [Control de flujo](control-flow.md) - Condicionales y bucles
- [Funciones](functions.md) - Definición de funciones y lambdas
