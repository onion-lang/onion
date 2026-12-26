<!-- en: a8d8d8ed39 -->
# Seguridad ante null

Onion ofrece mecanismos de seguridad ante null inspirados en Kotlin, que te ayudan a evitar `NullPointerException` ya al compilar.

<!-- en: 13e59bea01 -->
## Tipos anulables

Por defecto, los tipos de Onion no pueden contener `null`. Para permitirlo, usa el sufijo `?`:

```onion
// Non-nullable: not meant to hold null
val name: String = "Alice"
// val name: String = null  // W0012 warning — see "Null Literal Checking" below

// Nullable: can be null
val maybeName: String? = null  // OK
val anotherName: String? = "Bob"  // Also OK
```

Asignar el literal `null` a un tipo no anulable es una **advertencia**, no un error, para que `null` siga pudiéndose usar donde es código normal de la JVM, como `val anything: Object = null`. En [Comprobación del literal null](#null-literal-checking-w0012) se explica el porqué y cómo convertirla en error en tu propia compilación.

<!-- en: c8678c83ac -->
### Compatibilidad de tipos

- De `T` a `T?` se permite (ampliación)
- De `T?` a `T` **no** se permite (hay que tratarlo de forma explícita)

```onion
val s: String = "hello"
val nullable: String? = s  // OK: String → String?

val maybeS: String? = "world"
// val nonNull: String = maybeS  // Compile error: String? → String
```

<!-- en: 9b752e24eb -->
## Operador de llamada segura (`?.`)

El operador de llamada segura permite acceder sin riesgo a los métodos o propiedades de un valor anulable. Si el destino es `null`, toda la expresión devuelve `null` en lugar de lanzar una excepción.

<!-- en: 71bac31eb8 -->
### Uso básico

```onion
val s: String? = null
val upper: Object? = s?.toUpperCase()  // Returns null, no exception!

val s2: String? = "hello"
val upper2: Object? = s2?.toUpperCase()  // Returns "HELLO"
```

<!-- en: 80bcb9f4c4 -->
### Llamadas a métodos con argumentos

```onion
val s: String? = "hello world"
val sub: Object? = s?.substring(0, 5)  // Returns "hello"

val nullS: String? = null
val nullSub: Object? = nullS?.substring(0, 5)  // Returns null
```

<!-- en: 6b8bf7b61a -->
### Llamada segura en tipos no anulables

También puedes usar `?.` en tipos no anulables (aunque es menos útil, porque no pueden ser `null`):

```onion
val s: String = "hello"
val upper: Object? = s?.toUpperCase()  // Works, returns "HELLO"
```

<!-- en: 1923018995 -->
## Combinarlo con el operador Elvis (`?:`)

El operador de llamada segura combina muy bien con el operador Elvis para dar valores por defecto:

```onion
val name: String? = null

// If name is null, use "unknown"
val displayName: String = name ?: "unknown"

// Chain safe call with Elvis
val s: String? = null
val upper: String = s?.toUpperCase() ?: "DEFAULT"  // Returns "DEFAULT"

val s2: String? = "hello"
val upper2: String = s2?.toUpperCase() ?: "DEFAULT"  // Returns "HELLO"
```

<!-- en: e455a1c483 -->
### Elvis con primitivos anulables

El operador Elvis también funciona con tipos *primitivos* anulables. El resultado es un primitivo sin envolver, así que se puede asignar directamente a un `Int`, `Long`, `Double`, etc. no anulable:

```onion
val n: Int? = null
val v: Int = n ?: -1        // -1

val m: Int? = 42
val w: Int = m ?: -1        // 42
```

Encaja bien con una llamada segura a un método que devuelve un primitivo: la llamada da un `Integer?` envuelto y `?:` aporta el primitivo alternativo cuando el receptor es `null`:

```onion
val s: String? = null
val len: Int = s?.length() ?: -1    // -1 (s is null)

val s2: String? = "hello"
val len2: Int = s2?.length() ?: -1  // 5
```

<!-- en: a7cf810943 -->
### Un valor alternativo de otro tipo

El valor y su alternativa toman el tipo que comparten:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

val circles: Map[String, Circle] = [:]
val shape: Shape = circles["a"] ?: new Square(2)

val found: Option[Circle] = Option::none()
val other: Shape = found.getOrElse(new Square(2))
```

- `orElse`, `orElseGet`, `recover` y `recoverWith` hacen lo mismo en un `Option`, un `Result`, un `Outcome` o un `Future`.
- Un literal vacío toma el tipo del valor: `m[key] ?: []` en un `Map[String, List[Int]]` es una `List[Int]`.
- Dos tipos que solo comparten `Object` son un error: E0001 para `?:`, E0005 para un método.

<!-- en: 68d181a7ae -->
### Elvis con una expresión de control a la derecha

El lado derecho de `?:` puede ser cualquier expresión, incluidas las de control de flujo como `throw` y `return`. Así, `?:` es una forma concisa de fallar o salir pronto cuando falta un valor:

```onion
def firstName(s: String?): String {
  // If s is null, throw instead of producing a value
  val name: String = s ?: throw new RuntimeException("nil")
  return name
}

def lenOrDefault(s: String?, default: Int): Int {
  // If s is null, return early from the method
  val v: String = s ?: return default
  return v.length()
}
```

En un bucle, `continue` omite un valor ausente y `break` termina el bucle:

```onion
def total(prices: List[Int?]): Int {
  var sum = 0
  foreach p in prices {
    val price = p ?: continue
    sum += price
  }
  return sum
}
```

<!-- en: 52352b7af3 -->
## Comprobar null con `if`

Puedes comprobar `null` con sentencias `if` normales:

```onion
val name: String? = getUserName()

if name != null {
  // Inside this block, we know name is not null
  println("Hello, " + name)
} else {
  println("Hello, guest")
}
```

<!-- en: b2942c4ee0 -->
### Condiciones negadas

`!(cond)` cambia la rama en la que se estrecha el tipo, lo que resulta útil para salir pronto:

```onion
def f(s: String?): String {
  if !(s != null) {
    return "nil"
  } else {
    return "n" + s.length()   // s narrowed to String here
  }
}

if !(o is String) { return "not a string" }
```

<!-- en: 6b01bf0b7b -->
### Conversión inteligente de campos anulables

Una comprobación de null no solo estrecha el tipo de las variables locales, sino también el de los campos anulables inmutables (`val`). Dentro de un bloque `if field != null { ... }`, un campo `val` de tipo `T?` se trata como `T`, así que puedes llamar a sus métodos directamente:

```onion
class Person {
  val name: String?
public:
  def this(name: String?) { this.name = name }
  def nameLength(): Int {
    if name != null {
      return name.length()   // name narrowed to String here
    } else {
      return -1
    }
  }
}

println(new Person("Alice").nameLength())  // 5
println(new Person(null).nameLength())     // -1
```

El tipo de un campo modificable (`var`) **no** se estrecha, porque su valor podría cambiar entre la comprobación y el uso (E0041 si lo intentas). Cópialo antes en un `val` local; los locales siempre se estrechan:

```onion
class Counter {
  var label: String?
public:
  def this(label: String?) { this.label = label }
  def show(): Int {
    val l = label            // snapshot into a local val
    if l != null {
      return l.length()      // l narrowed to String
    } else {
      return -1
    }
  }
}

println(new Counter("hi").show())   // 2
println(new Counter(null).show())   // -1
```

El tipo de una variable **local** modificable (`var`) también se estrecha, siempre que no se reasigne entre la comprobación y el uso. Por eso un `var` que asignas una sola vez, o que solo reasignas en otra parte, se estrecha donde importa:

```onion
def firstNonEmpty(lines: List[String]): String {
  var found: String? = null
  foreach line: String in lines {
    if found == null && line.length() > 0 {
      found = line
    }
  }
  if found != null {
    return found            // found (a var) narrowed to String here
  }
  return "(none)"
}
```

Dentro de la rama comprobada, el tipo sigue estrechado hasta que la variable se reasigna. Una sentencia que podría reasignarla (un `if` anidado, un bucle) pone fin al estrechamiento para lo que sigue:

```onion
var shortest: String? = null
foreach s: String in words {
  if shortest == null {
    shortest = s
  } else {
    if shortest.length() > s.length() { shortest = s }   // narrowed in the condition
    // shortest is String? again here: the `if` above may have reassigned it
  }
}
```

Esto incluye el bucle de lectura habitual `while (line = next()) != null { ... }`, donde `line` está estrechada al comienzo del cuerpo. Una reasignación *posterior* al uso no deshace el estrechamiento, pero un `var` capturado por una clausura sigue siendo anulable dentro de ella, porque la clausura puede ejecutarse después de que la variable haya cambiado.

<!-- en: 8944988a39 -->
### Comprobar un valor dentro de otro

Una comprobación también vale para un componente de un registro y para un campo `val`, si se llega a ellos por valores que no pueden cambiar:

```onion
record Address(city: String?)
record User(name: String, address: Address?)

def label(u: User): String {
  if u.address()?.city() != null {
    return u.address().city().toUpperCase()   // neither is null here
  }
  return "unknown"
}

println(label(new User("Ann", new Address("Oslo"))))   // OSLO
println(label(new User("Bob", null)))                  // unknown
```

- `x?.a() != null` indica que `x` tampoco es null.
- `is` funciona igual: después de `if e.left() is Num`, `e.left()` es un `Num`.
- El camino empieza en una variable local que nunca se reasigna, en `this` o en un `val` de nivel superior.
- Un `var` en el camino, o un método que has escrito tú, lo termina, porque la segunda lectura puede ser distinta. Guarda el valor en un `val` y comprueba ese.

<!-- en: 4078164b5b -->
### Dónde estrecha el tipo una comprobación de null

Una comprobación de null estrecha el tipo allí donde el flujo de control garantiza que el valor no es null, no solo en la rama `then` de un `if`. Todo esto estrecha `x`:

```onion
if x != null && x.length() > 0 { ... }   // right operand of && (x is non-null there)
val ok = x == null || x.length() == 0    // right operand of || (x is non-null when the left is false)
while x != null { x.length() }           // while body (runs only when x != null)
for var i: Int = 0; x != null; i = i + 1 { x.length() }   // for body, same reason
v match { case s if s != null => s.length() ... }        // a case body, guarded by its `if`
```

En `while`/`for` el estrechamiento sigue el flujo, así que el bucle típico que avanza un puntero funciona: un uso *antes* del avance está estrechado, y la reasignación lo anula desde ese punto:

```onion
var cur: Node? = head
while cur != null {
  visit(cur.value)   // cur narrowed to Node here
  cur = cur.next     // advance; narrowing cleared past this point
}
```

Protegerse con `if x == null || cond { return }` estrecha `x` en el camino que continúa, de modo que tras ese retorno anticipado `x` no es null.

<!-- en: 80f3035ead -->
## Tipo de retorno de las llamadas seguras

El tipo de retorno de una llamada segura siempre es anulable (`T?`), porque puede devolver `null` cuando el destino es `null`:

```onion
val s: String? = "hello"

// toUpperCase() returns String, but s?.toUpperCase() returns String?
val upper: Object? = s?.toUpperCase()
```

Los tipos primitivos de retorno se envuelven (por ejemplo, `Int` pasa a ser `Integer?`):

```onion
val s: String? = "hello"
val len: Object? = s?.length()  // Returns boxed Integer (5), not primitive int
```

<!-- en: b60765a699 -->
## Ejemplo completo

```onion
class Main {
public:
  static def main(args: String[]): void {
    // Nullable type declaration
    val maybeString: String? = null
    println("maybeString is null: " + (maybeString == null))

    val definiteString: String? = "hello"
    println("definiteString is null: " + (definiteString == null))

    // Safe call returns nullable result
    val upper: Object? = definiteString?.toUpperCase()
    if upper != null {
      println("Upper: " + upper)
    }

    // Safe call on null returns null
    val nullResult: Object? = maybeString?.toUpperCase()
    if nullResult == null {
      println("nullResult is null as expected")
    }

    // Safe call with arguments
    val sub: Object? = definiteString?.substring(0, 3)
    if sub != null {
      println("Substring: " + sub)
    }
  }
}
```

Salida:
```
maybeString is null: true
definiteString is null: false
Upper: HELLO
nullResult is null as expected
Substring: hel
```

<!-- en: 91bed560e6 -->
## Buenas prácticas

1. **Prefiere tipos no anulables** - Usa `T?` solo cuando `null` sea un valor con significado
2. **Usa `?.` para encadenar** - Evita comprobaciones de null anidadas con cadenas de llamadas seguras
3. **Da valores por defecto con `?:`** - Usa el operador Elvis para dar valores por defecto razonables
4. **Comprueba pronto** - Valida las entradas anulables en los límites de las funciones

<!-- en: 8795fd3e66 -->
## Comparación con otros lenguajes

| Característica | Onion | Kotlin | Java |
|---------|-------|--------|------|
| Tipo anulable | `T?` | `T?` | `@Nullable T` |
| Llamada segura | `?.` | `?.` | N/A |
| Indexación segura | `?[i]` | N/A | N/A |
| Operador Elvis | `?:` | `?:` | N/A |
| Aserción de no null | `!!` | `!!` | N/A |

<!-- en: c277914bf8 -->
## Comprobación del literal null (W0012)

Asignar el literal `null` a un tipo no anulable produce una advertencia:

```onion
val s: String = null     // W0012: declare as String? or avoid null
val ok: String? = null   // fine
```

La advertencia abarca declaraciones, asignaciones, argumentos y retornos. Conviértela en error con `--warn error` o desactívala con `--Wno null-to-non-nullable`.

Las API de Java no se comprueban, porque el compilador no sabe si admiten null:

- Un valor devuelto por un método de Java.
- Un argumento `null` para un método de Java: `String::format("%s", null)` y `Http::encodeUrl(null)` no producen advertencia.
- Salvo cuando el parámetro es el argumento de tipo del propio receptor: `xs.add(null)` en una `List[String]` advierte, porque ahí el `String` lo elegiste tú. Si ese argumento de tipo es un primitivo, es un error (E0000) y no una advertencia: `xs.add(null)` en una `List[Int]`, `f(null)` en un `(Int) -> T`. Un `Int` nunca es null; para guardar `null`, escribe el argumento de tipo como `Int?` (`List[Int?]`).

Un método escrito en Onion advierte, también cuando se compiló por separado (los `tests/` de un proyecto que llaman a `src/`, o el jar de una biblioteca de Onion).

<!-- en: db52893ae6 -->
### Por qué una advertencia y no un error

Se sabe estáticamente que el valor escrito aquí es `null`, así que desreferenciarlo después es un `NullPointerException` garantizado, y un error parecería claramente mejor. Es una advertencia porque `null` también es un valor *legítimo* en varios lugares que abarca la misma comprobación:

- `val anything: Object = null`, que es código normal de la JVM.
- Un campo o una variable local cuyo tipo es una variable de tipo sin cota `T`, donde `null` es el único valor disponible sin una instancia (véase el issue #283).

Se probó a convertirlo en error y se descartó: rompía 23 pruebas en 12 suites, casi todas usos legítimos como los anteriores y no NPE latentes. Si tu código no tiene esos casos, `--warn error` te da el comportamiento estricto en tu compilación sin imponerlo a la interoperabilidad con Java.

Si solo quieres rigor donde más importa, no pongas `null` en *declaraciones* no anulables (`val s: String = null`), que es la forma que después se convierte en un NPE inesperado, y resérvalo para argumentos de API cuya documentación diga que lo aceptan.

<!-- en: 9114c028bc -->
## `==` en tipos anulables es igualdad de valor segura frente a null

`==` es **igualdad de valor** (equivale a `java.util.Objects.equals`) aunque un operando sea estáticamente anulable. Si ambos son null, son iguales; si solo uno lo es, son distintos; en los demás casos se comparan con `equals`. **No hace falta comprobar null antes:**

```onion
def compute(): String? = null

class Test {
public:
  static def main(args: String[]): void {
    val a: String? = compute()
    if a == "expected" { println("match") } else { println("no match") }
  }
}
```

Salida:
```
no match
```

Lo mismo vale cuando el tipo no lleva `?`. Un `Map` da `null` para una clave ausente, y un método de Java también puede hacerlo:

```onion
val ages: Map[String, Int] = ["ann": 30]
println(ages["bob"] == 30)        // false
println(ages["bob"] != 30)        // true
```

Usa `===` cuando necesites identidad de referencia en lugar de igualdad de valor.

<!-- en: 8ead6d8f65 -->
## Indexación segura (`?[]`) y aserción de no null (`!!`)

`xs?[i]` indexa un receptor anulable: null cuando `xs` es null y, si no, el elemento (ampliado a anulable). Funciona con arrays, `List` y mapas, y se encadena con `?.`:

```onion
val xs: List[String]? = loadOrNull()
val first = xs?[0]
val rest = xs?[1..]       // a slice works the same way
val len = names?[0]?.length()
```

`expr!!` afirma que el valor no es null: el tipo estático pierde un nivel de anulabilidad, y si el valor es realmente null se lanza un `NullPointerException` en ese punto. Prefiere `?.`, `?:` o las comprobaciones de null; usa `!!` cuando sepas más que el sistema de tipos:

```onion
val s: String? = definitelyThere()
println(s!!.length())
```

<!-- en: 79d0d76a16 -->
## Genéricos que tienen en cuenta null

Los parámetros de tipo se relacionan con la anulabilidad igual que en Kotlin.

<!-- en: 0c5f5f41e0 -->
### Un `[T]` sin cota abarca los tipos anulables

Un parámetro de tipo declarado sin cota acepta tanto `String` como `String?` como argumento:

```onion
class Box[T] {
  val item: T
public:
  def this(item: T) { this.item = item }
  def get(): T { return this.item }
}

val maybe: String? = null
val box = new Box[String?](maybe)   // OK: T := String?
val out: String? = box.get()
```

Como `T` puede ser un tipo anulable, los valores de tipo `T` no se pueden desreferenciar directamente dentro del cuerpo genérico (E0057):

```onion
def show(): String {
  return this.item.toString()       // E0057: item may be null
}
```

Usa la llamada segura, el operador Elvis o una comprobación de null, las mismas herramientas que sirven para `T?`:

```onion
def safe(): String? { return this.item?.toString() }
def fallback(): String { return (this.item ?: "fb").toString() }
def checked(): String {
  val it = this.item
  if it != null { return it.toString() } else { return "<null>" }
}
```

<!-- en: a44d492030 -->
### `[T extends B]` mantiene T no anulable

Declarar una cota restringe el parámetro a tipos no anulables: se rechazan los argumentos de tipo anulables, y los valores de `T` se pueden desreferenciar libremente en el cuerpo:

```onion
class Sorted[T extends Comparable] {
  val item: T
public:
  def this(item: T) { this.item = item }
  def show(): String { return this.item.toString() }  // OK
}

new Sorted[String]("ok")      // OK
new Sorted[String?](maybe)    // E0000: String? does not satisfy the bound
```

Esto también se aplica a `[T extends Object]`: a diferencia de un `[T]` sin cota, rechaza los argumentos anulables.

<!-- en: 7c8dbbb534 -->
### `[T extends B?]` vuelve a admitir null con una cota

```onion
class Cache[T extends Comparable?] { ... }   // accepts String and String?
```

<!-- en: 9a1ed86a39 -->
### Inferencia

La inferencia de argumentos de tipo elige tipos anulables cuando los argumentos lo exigen, y unifica las anulabilidades mezcladas:

```onion
static def first[T](a: T, b: T): T { return a }

first(maybe, "solid")   // T := String?  (String? + String merge)
```

Las variables de tipo que vienen de clases de Java son parámetros de *plataforma*: no se sabe si admiten null, así que aceptan argumentos anulables y se pueden seguir desreferenciando (igual que se tratan los valores de Java en el resto del lenguaje).

<!-- en: ca7fb99e77 -->
### Desenvolver un valor que puede ser null (W0015)

Convertir un null en `Int` lanza una excepción, así que se advierte, salvo que Onion haya creado el valor o la colección de la que se leyó:

```onion
def f(n: Int): Int = n
val made = [1, 2]
val java = Arrays::asList(new Integer[2])   // holds two nulls

f(made[0])          // no warning
f(java[0])          // W0015: Java made the list
f(["a": 1]["b"])    // W0015: a lookup that finds nothing is null
```

Resuélvelo con un valor por defecto o una comprobación:

```onion
f(java[0] ?: 0)
val n = java[0]
if n != null { f(n) }
```

- Siempre se advierte: una búsqueda que responde null para «aquí no hay nada» (`map[k]`, `Map.get`, `Deque.poll()`).
- La lectura de un elemento (`xs[i]`, `List.get`, `Iterator.next`, `Map.Entry.getValue`) depende de la colección. Una anotación no cambia eso: `val l: List[Int] = Arrays::asList(..)` sigue siendo una lista creada por Java.
- Un parámetro, un campo o un resultado de método declarado como `List[Int]` se da por bueno cuando se lee un elemento directamente de él. Comprueba una lista de Java antes de pasarla a otro sitio.
- Una comprobación resuelve el caso de una variable local. Lee antes en un `val` los campos y los `var` del nivel superior.
- `xs.add(null)` en una `List[Int]` no compila. El código Java que reciba la lista aún puede meter un null, y una lectura de `xs` no advierte de ello.

<!-- en: f39894bfc6 -->
### Llamadas de la biblioteca que pueden devolver null

Una llamada de la biblioteca estándar que responde null para «aquí no hay nada» tiene un tipo anulable. Usar su resultado sin comprobarlo es E0070:

```onion
def agent(req: Server.Request): String = req.header("User-Agent") ?: "unknown"

def port(config: Object): Int = Json::getInt(config, "port") ?: 8080
```

| Es null cuando | Llamadas |
|---|---|
| falta la cabecera, la opción o la ruta | `header(name)` de una petición del servidor o de una respuesta, `option(name)` de `Args`, `Config::get` |
| falta la clave o contiene otro tipo | `Json::get`, `getString`, `getInt` y los demás métodos de lectura, `asObject`, `asArray` |
| el texto no se puede analizar | `Json::parseOrNull`, `Yaml::parseOrNull`, `Toml::parseOrNull`, `Xml::parseOrNull` |
| no queda nada por leer | `readLine()` de `Net`, `receive()` y `receiveTimeout(n)` de un canal |
| no hay ningún valor | `orNull()`, `minOrNull()`, `maxOrNull()`, `asString()` y `raw()` de un `Json::value` |

`Json::parse` tiene el tipo `Object` a secas, aunque el documento `null` se analiza como null.

<!-- en: d073f7005b -->
## Próximos pasos

- [Control de flujo](control-flow.md) - if, while, for, match
- [Funciones](functions.md) - Definición de funciones y lambdas
- [Variables y tipos](variables-and-types.md) - Visión general del sistema de tipos
