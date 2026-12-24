<!-- en: 81688c829f -->
# Variables y tipos

Onion es un lenguaje de tipado estático: cada variable tiene un tipo que se determina al compilar.

<!-- en: a8bc8d5ab9 -->
## Anotaciones de tipo

Las declaraciones `val` / `var` locales y de nivel superior pueden omitir el tipo cuando tienen un valor inicial. Un campo de una clase solo puede omitirlo cuando el propio valor nombra el tipo, como hacen `new T(...)` o un literal. Una declaración sin valor inicial siempre lo necesita:

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val height: Double = 5.8
```

<!-- en: 81438b58a8 -->
## Sistema de tipos

<!-- en: 6833dbbb5d -->
### Tipos primitivos

Onion admite todos los tipos primitivos de la JVM:

```onion
val byteVal: Byte = 127
val shortVal: Short = 32767
val intVal: Int = 2147483647
val longVal: Long = 9223372036854775807L
val floatVal: Float = 3.14f
val doubleVal: Double = 3.14159
val charVal: Char = 'A'
val boolVal: Boolean = true
```

<!-- en: 54d1c6256f -->
### Tipos de referencia

<!-- en: b952a1cbbd -->
#### El tipo String

```onion
val message: String = "Hello, World!"
val empty: String = ""
val multiline: String = "Line 1\nLine 2"
```

<!-- en: fcd6f4e79d -->
#### Tipos de clase

Cualquier clase de Java u Onion puede usarse como tipo:

```onion
import {
  java.util.ArrayList;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val file: File = new File("data.txt")
```

<!-- en: f70bc322ae -->
#### Tipos de interfaz

```onion
import {
  java.util.List;
  java.util.ArrayList;
}

val list: List[String] = new ArrayList[String]()  // Interface type
```

<!-- en: 24f58be676 -->
### Tipos de lista y de mapa

`List[T]` y `Map[K, V]` son los que más usarás, y ambos tienen una forma literal, así que casi nunca tendrás que escribir el tipo:

```onion
val names = ["ann", "bo"]              // List[String], inferred
val ages  = ["ann": 30, "bo": 25]      // Map[String, Int], inferred

val empty: List[String] = []           // annotate when there is nothing to infer from
val blank: Map[String, Int] = [:]
```

La biblioteca estándar recibe y devuelve listas, de modo que estos son los tipos que circulan por tu programa.

<!-- en: f0536133f2 -->
### Tipos de array

Los arrays se declaran con `Type[]` y existen sobre todo para hablar con Java: `main(args: String[])`, `byte[]` para E/S binaria y los argumentos variables:

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val n = buffer.length     // .length for an array, .size for a list
```

`args.toList` convierte uno en lista cuando quieres volver a usar las operaciones encadenables.

<!-- en: ca815a5208 -->
### Tipo nulo y tipos anulables

El literal `null` puede asignarse a los tipos de referencia. Para mayor seguridad frente a nulos, usa tipos anulables (`T?`):

```onion
// Traditional (allows null implicitly)
val maybeString: String = null
val maybeObject: Object = null

// Recommended: Explicit nullable types
val safeName: String? = null        // Clearly nullable
val definite: String = "hello"      // Cannot be null
val upper: Object? = safeName?.toUpperCase()  // Safe call
```

Consulta [Seguridad ante null](null-safety.md) para conocer en detalle los tipos anulables y el operador de llamada segura (`?.`).

<!-- en: 7dba8e4c01 -->
### Tipo inferior (Nothing)

`Nothing` es subtipo de todos los tipos y se usa para expresiones que nunca retornan, como `return`, `throw`, `break` y `continue`.

<!-- en: 9fe479f218 -->
## Conversión de tipos

<!-- en: 7a55f9b963 -->
### Uso del operador `as`

Convierte entre tipos con el operador `as`:

```onion
// Numeric casting
val x: Double = 3.14
val y: Int = (x as Int)  // 3

// Object casting
val obj: Object = "Hello"
val str: String = (obj as String)

// Random number to Int
val random: Int = (Math::random() * 100) as Int
```

<!-- en: 4e39a8e450 -->
### Ampliación automática

Los tipos numéricos más pequeños se amplían automáticamente a los más grandes:

```onion
val i: Int = 42
val l: Long = i  // Int → Long (automatic)
val d: Double = l  // Long → Double (automatic)
```

<!-- en: 328f1e44ee -->
### Reducción explícita

Las conversiones que reducen el tipo deben escribirse de forma explícita:

```onion
val d: Double = 3.14
val i: Int = (d as Int)  // Must use an explicit cast
```

<!-- en: df1b6d5baa -->
## Compatibilidad de tipos

<!-- en: d5897ab911 -->
### Compatibilidad en la asignación

Un valor puede asignarse a una variable si:

1. Los tipos son exactamente iguales
2. El tipo del valor es un subtipo del tipo de la variable
3. Se aplica la ampliación automática (en los primitivos)

```onion
import { java.util.ArrayList; java.util.List; }

// Same type
val s1: String = "Hello"
val s2: String = s1  // OK

// Subtype
val arrayList: ArrayList[String] = new ArrayList[String]()
val list: List[String] = arrayList  // OK (ArrayList implements List)

// Widening
val i: Int = 42
val l: Long = i  // OK (Int → Long)
```

<!-- en: af0a3486c8 -->
## Ámbito de las variables

<!-- en: 73b57e1291 -->
### Variables locales

Variables declaradas en métodos o bloques:

```onion
def method: void {
  val local: Int = 10
  if true {
    val nested: Int = 20
    println(local)   // OK
    println(nested)  // OK
  }
  // println(nested)  // ERROR: nested not in scope
}
```

<!-- en: a39d4e674d -->
### Campos

Declara los campos con `val` / `var` y accede a ellos con `this.field`:

```onion
class Counter {
  var count: Int

  public:
    def this {
      this.count = 0  // Initialize member
    }

    def increment: void {
      this.count = this.count + 1  // Access member
    }

    def getCount: Int = this.count  // Return member value
}
```

<!-- en: 5f7e91f0c4 -->
### Variables estáticas

Los miembros estáticos pertenecen a la clase, no a las instancias:

```onion
class MathUtils {
  public:
    static val PI: Double = 3.14159

    static def square(x: Double): Double = x * x
}

// Access static members
val pi: Double = MathUtils::PI
val result: Double = MathUtils::square(5.0)
```

<!-- en: aa5fc1d117 -->
### Valores de nivel superior en varios archivos

Los archivos de un proyecto ven por su nombre los `val` y `var` de nivel superior de los demás, igual que las funciones:

```onion
// src/config.on
val names = ["a", "b"]
def size(): Int = names.size
```

```onion
// src/main.on
println(names[0])   // a
println(size())     // 2
```

- **El archivo que se ejecuta** da sus valores en orden, entre sus otras sentencias.
- **Cualquier otro archivo** da todos sus valores a la vez, justo antes de que se use una función, un método o una clase que lea alguno. Sus otras sentencias no se ejecutan, y allí `args` está vacío.
- Los nombres propios del archivo tienen prioridad. Un nombre que declaran otros dos archivos es E0002.
- Un `var` puede modificarse desde otro archivo de `src/`. Una prueba de `tests/` solo puede leerlo.
- Cuando dos valores de archivos distintos necesitan cada uno el tipo del otro, escribe el tipo de uno: `val limit: Int = ...`.

Las funciones y los valores de una biblioteca compilada llegan con su módulo. Sus `var` son de solo lectura:

```onion
import { geo.* }          // the library has `module geo`

println(area(3, 2))       // a top-level function of geo
println(names.size)       // a top-level value of geo
```

- Los nombres propios de tu proyecto tienen prioridad, y también las importaciones estáticas. `max(1, 2)` sigue siendo `Math::max`, que todos los archivos importan; escribe `geoMain::max(1, 2)` para usar el de la biblioteca.
- Un nombre que tienen dos bibliotecas importadas no se encuentra. Escribe su clase: `geoMain::area(3, 2)` para `area` de `geo.on`.
- `internal def` mantiene una función dentro de su módulo.

<!-- en: 16601c5aae -->
## Inferencia de tipos

Onion infiere el tipo de un `val` / `var` local o de nivel superior a partir de su valor inicial. En un campo de una clase hay que escribir el tipo, salvo que el propio valor lo nombre, como hacen `new T(...)` o un literal:

```onion
// With explicit type
val name: String = "Alice"

// Inferred from the initializer
val age = 30         // Int
var greeting = "Hi"  // String
```

<!-- en: debba09019 -->
## Declaraciones con desestructuración

`val (a, b) = expr` asocia nombres a los componentes de un registro según su posición (o a un `Map.Entry` mediante getKey/getValue). Con `var`, las variables son mutables. El valor inicial se evalúa una sola vez; si la cantidad no coincide, es un error de compilación.

```onion
record Point(x: Int, y: Int)

val (a, b) = new Point(1, 2)   // a = 1, b = 2
var (mx, my) = new Point(7, 8)
mx = mx + 1
```

Una `List` y un array se separan por índice. Si tiene menos elementos que nombres, lanza una excepción:

```onion
val (key, value) = "name=Alice".split("=", 2)   // key = "name", value = "Alice"
```

`_` ignora un valor, tantas veces como haga falta: `val (_, _, year) = date.split("/")`. Un `foreach` ([Control de flujo](control-flow.md)) y una [lambda final](lambda-expressions.md#trailing-lambdas) descomponen un valor de la misma manera.

<!-- en: 770dc7d410 -->
## Tipos genéricos (genéricos de Java)

Al usar tipos genéricos de Java, indica los parámetros de tipo con `[]`:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
}

val list: ArrayList[String] = new ArrayList[String]
val map: HashMap[String, Int] = new HashMap[String, Int]
```

<!-- en: b3a86918f8 -->
### Primitivos como argumentos de tipo

Los argumentos de tipo pueden ser primitivos (por ejemplo, `Int`). Onion usa el borrado de tipos de la JVM, así que los argumentos primitivos se convierten a objeto y viceversa en los límites de las llamadas:

```onion
val list: ArrayList[Int] = new ArrayList[Int]
list.add(1)
val x: Int = list.get(0)
```

<!-- en: 87b300482b -->
### Invarianza de los argumentos de tipo

Los argumentos de tipo son **invariantes**: `Box[Dog]` *no* puede asignarse a `Box[Animal]` aunque `Dog` sea subtipo de `Animal`. Así se evita la contaminación del heap (de lo contrario, a través de `Box[Animal]` se podría guardar algo que no es un `Dog`). Solo es compatible una parametrización idéntica:

```onion
class Animal { public: def this {} }
class Dog extends Animal { public: def this {} }

class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}

val bd: Box[Dog] = new Box(new Dog())
val same: Box[Dog] = bd        // OK: identical parameterization
// val wide: Box[Animal] = bd  // ERROR E0000: Box[Dog] is not a Box[Animal]
```

La invarianza se aplica a los *argumentos* de tipo; la clase genérica en sí sigue participando en la relación normal de subtipos (por ejemplo, `ArrayList[String]` es una `List[String]`).

<!-- en: 7cf480db6d -->
## Tipos de función

Las funciones se representan con las interfaces `Function0` a `Function10`:

```onion
val func: (Int) -> Int = (x: Int) -> { return x * 2; }
val result: Int = func(5)  // 10
```

Cuando se conoce el tipo de función esperado, los parámetros de la lambda pueden omitir sus tipos. Si no se indica un tipo de función explícito, el tipo de retorno se infiere del cuerpo.

- `Function0` - Sin parámetros
- `Function1` - Un parámetro
- `Function2` - Dos parámetros
- ... hasta `Function10`

<!-- en: 13405cb5bd -->
## Próximos pasos

- [Seguridad ante null](null-safety.md) - Tipos anulables y operador de llamada segura
- [Control de flujo](control-flow.md) - if, while, for, match
- [Funciones](functions.md) - Definición de funciones y lambdas
- [Clases y objetos](classes-and-objects.md) - Programación orientada a objetos
