<!-- en: 1a8b405e5b -->
# Colecciones

Onion usa directamente las clases de colecciones de Java y les añade literales, operaciones encadenables e iteración por rangos.

<!-- en: f7a0dbce65 -->
## Literales de lista

```onion
val xs = [1, 2, 3]          // java.util.List (mutable ArrayList)
val empty = []
xs[0]                        // indexed read
xs[1] = 42                   // indexed write
xs[2] += 1                   // compound assignment
xs + [4, 5]                  // a new list; xs itself stays as it is
```

`+` también admite una lista de un subtipo: una `List[Shape]` y una `List[Circle]` dan una `List[Shape]`. Una `List[Circle]` y una `List[Square]` dan una lista de lo que ambas son, de nuevo una `List[Shape]`.

Un literal que mezcla tipos declarados por ti contiene lo que comparten: `[new Circle(1), new Square(2)]` es una `List[Shape]`. Si solo comparten `Object` o un tipo de Java, como en `["a", 1]`, es una `List[Object]`.

Los literales escritos uno junto a otro comparten un mismo tipo de elemento: `[["a", 1], ["b", null]]` es una `List[List[Object?]]`, así que `xs[1].size` funciona. Una lista guardada en una variable conserva su propio tipo.

Un tipo declarado también amplía los números que contiene: `val xs: List[Double] = [1, 2.5]` guarda `1.0` y `2.5`, y `xs.add(3)` añade `3.0`. Sin la declaración, `[1, 2.5]` es una `List[Object]`.

Puede haber una coma después del último elemento. Así, si se escribe en varias líneas, todas tienen la misma forma y añadir una cambia solo una línea. También la admiten los argumentos, los parámetros, los componentes de registro, las entradas de un map y los argumentos de tipo:

```onion
record Server(
  host: String,
  port: Int = 80,
)

val servers = [
  new Server("a"),
  new Server("b", port = 8080),
]
println(servers.size)   // 2
```

<!-- en: 757361882a -->
## Literales de mapa

```onion
val ages = ["alice": 12, "bob": 34]   // insertion-ordered LinkedHashMap
val none = [:]                        // empty map
ages.get("alice")                     // 12
ages["alice"]                         // 12  — index read (same as get)
ages["carol"] = 9                     // index assignment (compiles to put)
ages["alice"] += 1                    // compound assignment through the index
foreach k: String in ages.keySet() { println(k) }
```

<!-- en: 6749903d0c -->
## Literales vacíos

`[]` y `[:]` no tienen tipos de elemento propios, así que el compilador toma el tipo del contexto: declaraciones `val`, retornos, inicializadores de campos y la **posición de argumento**, donde el tipo esperado del parámetro da los tipos de los elementos:

```onion
import {
  java.util.List
  java.util.Map
}

def size(xs: List[String]): Int = xs.size()
def count(m: Map[String, Integer]): Int = m.size()

size([])      // 0  - [] takes the List[String] parameter type
count([:])    // 0  - [:] takes the Map[String, Integer] parameter type
```

El tipo esperado también llega a las **ramas y los operandos**, de modo que un literal vacío en una rama de `if`/`else` o `match`, en una de `try`/`catch`, en el operando derecho de `?:` o en el `yield` de un bloque `do` infiere el tipo de sus elementos en lugar de fallar:

```onion
def pick(b: Boolean): List[Int] = if b { [] } else { [1] }   // [] is List[Int]
def orEmpty(o: List[Int]?): List[Int] = o ?: []              // [] is List[Int]
```

Un `fold` también puede partir de un literal vacío. La lambda indica qué contiene:

```onion
val doubled = [1, 2].fold([]) { acc, x -> acc + [x * 2] }                 // List[Int]
val sizes = ["a", "bc"].fold([:]) { acc, w -> acc + [w: w.length()] }    // Map[String, Int]
```

Una lambda que solo llama a métodos de `acc`, como `acc.add(x)`, no lo indica: declara entonces el tipo.

<!-- en: 42714ca89b -->
## Operaciones encadenables

`java.util.List` y `java.lang.Iterable` se amplían con métodos auxiliares (incorporados, sin importar nada), así que las transformaciones se encadenan con lambdas finales:

```onion
val lines = ["alpha beta", "gamma", "alpha delta"]

val lengths = lines
  .filter { s -> s.contains("alpha") }
  .map { s -> s.length() }       // [10, 11]
```

Los métodos para agrupar en lotes y en ventanas se encadenan igual:

```onion
val nums = [1, 2, 3, 4, 5, 6, 7]
nums.chunked(3)      // [[1,2,3], [4,5,6], [7]]  — fixed-size batches
nums.windowed(3)     // [[1,2,3], [2,3,4], ...]  — sliding windows
nums.slice(1, 4)     // [2, 3, 4]                — bounds-clamping sublist
```

<!-- en: 966d928610 -->
## ¿Está dentro?

`x in xs` es verdadero cuando `xs` contiene `x`, y `x !in xs` cuando no lo contiene:

```onion
val fruits = ["apple", "fig"]
val prices = ["apple": 120]

println("fig" in fruits)       // true
println("pear" !in fruits)     // true
println("apple" in prices)     // true: a map is asked for its keys
println(5 in 1..10)            // true
println('e' in "hello")        // true
```

Significa `xs.contains(x)`, así que también funciona con tu propia clase si tiene un método `contains`.

<!-- en: f87f2d7117 -->
## Rangos

`a..b` (con el final incluido) y `a..<b` (sin él) crean rangos de enteros que se pueden recorrer:

```onion
foreach i: Int in 1..5 { println(i) }          // 1 2 3 4 5
foreach i: Int in 0..<xs.size() { use(xs[i]) }     // index iteration

val r = 2..4
r.size()        // 3
r.contains(3)   // true
```

Un rango como índice toma una parte de un `String`, una `List` o un array:

```onion
val s = "hello"
s[1..3]              // "ell"
s[0..<2]             // "he"
s[2..]               // "llo": to the end
s[..1]               // "he": from the start
[10, 20, 30][1..2]   // [20, 30], a new List
s.getBytes()[0..3]   // a new Byte[] of four
```

Una posición fuera de los límites lanza `IndexOutOfBoundsException`, igual que `s[9]`. Para ajustarse a los límites, usa `xs.slice(from, to)` o `Strings::substring(s, from, to)`.

<!-- en: 101ae5e1c7 -->
## Ordenación

Pasa una lambda donde se espera un `Comparator`:

```onion
val xs = [3, 1, 2]
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 62785f6284 -->
## Recorrer mapas

Los nombres de clases anidadas sirven como tipos:

```onion
foreach (name, age) in ages {            // entry destructuring
  println(name + " is " + age)
}

foreach e: Map.Entry[String, Integer] in ages.entrySet() { // explicit entry form
  println(e.getKey() + " is " + e.getValue())
}
```
