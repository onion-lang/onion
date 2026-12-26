<!-- en: 2b9b93955e -->
# Especificación del lenguaje

Esta página resume la sintaxis y la semántica de Onion tal como las implementa el compilador actual. La autoridad en materia de sintaxis es el analizador, `OnionFastParser.on`.

<!-- en: fe2f18f744 -->
## Estructura léxica

<!-- en: aacfefb60c -->
### Palabras clave

```
abstract     and          as           break        case         catch
class        const        continue     def          do           else
enum         extends      extension    false        final        finally
for          foreach      forward      goto         if           import
instance     interface    internal     is           module       new
null         or           override     private      protected    public
record       return       sealed       self         static       super
synchronized this         throw        throws       trait        true
try          type         val          var          volatile     while
yield
```

Una palabra clave se puede usar como identificador entre acentos graves: `` `class` ``.

Dos grupos no necesitan acentos graves donde no pueden ser palabras clave:

- `type`, `record`, `instance` y `forward` son nombres salvo que les siga una declaración: `val type = 1`, `record Token(type: Kind)`, `foreach record in rows { }`.
- Cualquier palabra clave excepto `class`, `this`, `super` y `new` es un nombre después de `.`, `?.` o `::`, y después de `def` con una firma: `p.or(q)`, `token.type()`, `Thread::yield()`, `def is(kind: Kind): Boolean`.

`self` sigue reservada, pero está retirada: usarla es el error E0117. Escribe `this` para la instancia actual.

<!-- en: aac8b38130 -->
### Identificadores

- Empiezan por una letra o un guion bajo, seguidos de letras, dígitos o guiones bajos
- Distinguen mayúsculas y minúsculas

<!-- en: 4149cd9a83 -->
### Literales

**Literales enteros** (el guion bajo puede agrupar dígitos en cualquier literal numérico):
- Decimal: `42`, `1_000_000`
- Hexadecimal: `0xFF`, `0xFF_FF`
- Binario: `0b1010`, `0b1010_1010`
- Octal: `077`

El sufijo elige el tipo: `B` (Byte), `S` (Short), `L` (Long); los enteros sin sufijo son `Int`.

**Coma flotante:** `3.14`, `1.23e10`, `1_234.5`. Por defecto son `Double`; `f`/`F` da `Float` y `D` indica `Double` de forma explícita.

**Cadenas:** `"text"` con los escapes habituales; `"""..."""` para varias líneas. La interpolación inserta expresiones con `#{expr}` (dentro se admiten literales de cadena anidados). `#{expr,8}` rellena el valor hasta 8 columnas, alineado a la derecha; `#{expr,-8}` lo alinea a la izquierda. `#{expr:.2f}` da formato a un número: consulta [Format](stdlib.md#format-module).

**Caracteres:** `'A'`, `'\n'`. **Booleanos:** `true`, `false`. **Nulo:** `null`.

**Literales de colección:** `[1, 2, 3]` crea un `List`; `["a": 1, "b": 2]` crea un `Map` que conserva el orden de inserción; `[:]` es el mapa vacío.

**Rangos:** `a..b` (inclusivo) y `a..<b` (exclusivo), que se pueden recorrer con `foreach` sin crear una colección. Dos `Int` forman un `onion.Range`; los rangos con extremos `Long`, `Char` y `LocalDate` también se pueden recorrer, y los de cualquier otro tipo ordenado solo responden a `in`: consulta [rangos de otros valores](stdlib.md#ranges-of-other-values).

<!-- en: 81438b58a8 -->
## Sistema de tipos

<!-- en: 40440dd8d8 -->
### Tipos primitivos

| Tipo | Tamaño |
|------|------|
| `Byte` / `Short` / `Int` / `Long` | Enteros de 8/16/32/64 bits |
| `Float` / `Double` | IEEE 754 |
| `Char` | Unicode de 16 bits |
| `Boolean` | `true`/`false` |

Los nombres con mayúscula inicial designan los primitivos; las clases envoltorio están disponibles como `JByte`, `JInteger`, `JDouble`, etc. La conversión a envoltorio donde se espera `Object`/`Number` es automática.

<!-- en: 698272662e -->
### Tipos de referencia

- **Tipos de clase o interfaz**, incluidos los genéricos aplicados: `List[String]`, `Box[T]`
- **Tipos de array**: `T[]`, `T?[]` (elementos anulables), multidimensionales `T[][]`
- **Tipos de función**: `Int -> Int`, `(Int, Int) -> String`
- **Tipos anulables**: `T?`, descritos más abajo
- **Tipo nulo** (el tipo de `null`) y **tipo vacío** (expresiones que no devuelven el control, como `return`/`throw`/`break`/`continue`)

<!-- en: 2d97681940 -->
### Tipos anulables y seguridad ante null

`T` no puede contener `null`; `T?` sí. `T → T?` se amplía de forma implícita; `T? → T` exige extraer el valor:

- `x?.member`: llamada segura, con el resultado ampliado a anulable
- `xs?[i]`, `xs?[1..3]`: indexación segura
- `x ?: default`: Elvis; cuando la alternativa no puede ser null, el resultado deja de ser anulable
- `x!!`: aserción de no nulo (lanza `NullPointerException` si es null)
- Conversiones inteligentes: `if x != null { ... }` estrecha los locales inmutables y los parámetros a los que nunca se asigna; las comprobaciones con `is` estrechan de forma similar, y `!(cond)` intercambia la rama que se estrecha
- Lo mismo vale para un camino que da siempre el mismo valor, como `task.due()`: componentes de registro y campos `val`, a partir de una variable local inmutable, `this` o un `val` estático. `a?.b() != null` restringe tanto `a` como `a.b()`
- Asignar el literal `null` a un tipo no anulable produce una advertencia (W0012)
- `Object` acepta cualquier valor anulable (es el tipo superior, como `Any` en Scala)

<!-- en: 2d0155a2ca -->
### Genéricos

Genéricos basados en borrado, con la sintaxis `[]`: `class Box[T]`, `def first[T](xs: List[T]): T`, `record Pair[A, B](first: A, second: B)`. En los argumentos de tipo se aceptan los comodines `?`, `? extends T` y `? super T`.

Los tipos primitivos se pueden usar como argumentos de tipo. Internamente se convierten en su envoltorio (`Int` -> `Integer`), así que el código de Onion puede implementar interfaces genéricas de Java como `Comparator[Int]` con parámetros de tipo primitivo. El compilador genera los métodos puente necesarios entre la firma borrada con envoltorios y la implementación primitiva.

```onion
class IntComparator conforms Comparator[Int] {
public:
  def compare(a: Int, b: Int): Int {
    return a - b
  }
}

val nums: List[Int] = [5, 1, 3]
Collections::sort(nums, new IntComparator())
```

La nulabilidad de los parámetros de tipo sigue a Kotlin:

- Un `[T]` sin más acepta argumentos de tipo anulables (`Box[String?]`); dentro del cuerpo genérico no se puede acceder directamente a los miembros de un valor de tipo `T` (E0057) hasta estrecharlo con `?.`, `?:`, `!!` o una comprobación de null
- `[T extends B]` restringe `T` a tipos no anulables y permite el acceso directo; `[T extends B?]` vuelve a admitir anulables con la cota `B`
- Las variables de tipo de las clases de Java son *de plataforma*: permisivas en ambos sentidos

<!-- en: 0faf91adc8 -->
### Conversiones de tipo

La ampliación (`Byte → Short → Int → Long → Float → Double`, `Char → Int`) es automática. La reducción exige `as`:

```onion
val i: Int = (3.14 as Int)
```

`as` es también la conversión de referencias: `(obj as JButton).getText()`. `expr is Type` comprueba el tipo en tiempo de ejecución.

<!-- en: bd0612b2e9 -->
## Declaraciones

<!-- en: f56d9f4804 -->
### Variables

```onion
val name: Type = expr     // immutable
var name: Type = expr     // mutable
val inferred = expr       // local type inference
val (a, b) = recordValue  // destructuring (records / Map.Entry / a List or array by index)
```

<!-- en: 057c4286e1 -->
### Funciones

```onion
def name(param: Type, opt: Type = default): ReturnType { body }
def name(param: Type): ReturnType = expression      // expression body
def vararg(parts: String...): String { ... }        // varargs
def generic[T](x: T): T { ... }                     // method type params
```

En la llamada se pueden pasar argumentos por nombre (`f(b = 2, a = 1)`); los parámetros omitidos toman su valor por defecto. Métodos, constructores y registros admiten argumentos con nombre y valores por defecto. Los argumentos se evalúan en el orden en que están escritos.

<!-- en: 1b62c73e46 -->
### Clases

```onion
class Name [TypeParams] [(primary params)] [extends Super[(args)]] [conforms I1, I2] {
  sections
}
```

**Constructores primarios:** los parámetros `val`/`var` declaran campos públicos (final o mutables) que se asignan automáticamente, o campos con el acceso escrito delante (`private val key: String`). Los parámetros corrientes solo existen en el constructor: los leen `extends Super(args)` y los inicializadores de los campos de instancia, pero no los métodos (E0002). El cuerpo de la clase es opcional.

```onion
class Point(val x: Int, val y: Int)
class Dog(name: String, val breed: String) extends Animal(name)
```

**Los constructores secundarios** se declaran con `def this` y delegan en otro constructor de la clase con `: this(...)`. En una clase con constructor primario (una lista de parámetros, argumentos en `extends` o ambas cosas), todo secundario debe delegar en él (E0087), salvo un único `def this { ... }` sin parámetros, que se ejecuta después de los inicializadores de los campos en cada construcción; solo el primario llama al constructor de la superclase y guarda los campos de los parámetros `val`/`var`. Una clase sin primario puede declarar constructores `def this`, que llaman de forma implícita al constructor sin argumentos de la superclase.

```onion
def this(params) : this(args) { body }   // delegate to a sibling constructor
def this(params) { body }                // only in a class with no primary
def this(params) throws E1, E2 { body }  // `throws` as on a method, after any `: this(args)`
```

Los miembros son privados por defecto; las secciones `public:` / `protected:` / `private:` fijan la accesibilidad. A un miembro `internal` no le afecta la sección: solo es visible en su módulo y en la JVM es privado del paquete, igual que un tipo `internal`. Un miembro o clase de Java sin modificador de acceso también se puede usar solo desde el módulo que tiene el nombre de su paquete. `static def` declara métodos estáticos; `static val`, constantes. Los inicializadores de campos se ejecutan en el orden de declaración, después de que el constructor primario guarde sus parámetros, y solo en el constructor primario. En los argumentos de `: this(...)` o `extends B(...)` no se pueden leer `this` ni un campo (E0090); un ciclo de delegación se rechaza (E0088); los registros y los enums no pueden declarar otro constructor (E0089). Un registro puede declarar un `def this { ... }` sin parámetros ni `return`: se ejecuta en el constructor canónico, sobre los componentes, antes de que se guarden.

<!-- en: 4afc9a3101 -->
### Interfaces

```onion
interface Greeter {
  def name(): String                                  // abstract
  def greet(): String { return "Hello, " + this.name() }  // default method
  def shout(): String = "HEY " + this.name()          // expression body
  static def polite(name: String): String = "Dear " + name  // Greeter::polite("Ann")
}
```

Los métodos con cuerpo se compilan como métodos por defecto de la JVM. `sealed interface` limita las implementaciones a la unidad de compilación y activa la comprobación de exhaustividad en `match`. El archivo de clase enumera los subtipos, como en Java. Por eso también se comprueba un `match` en otro módulo, y una clase o lambda de allí no puede implementar la interfaz (E0018).

<!-- en: 61a9ad3897 -->
### Tipos de anotación

```onion
annotation Route(path: String, method: String = "GET") on METHOD, TYPE retention RUNTIME
```

Esto declara un tipo de anotación para que lo usen el código Java y la reflexión.

- Un componente es un primitivo, `String`, `Class`, un enum, otra anotación o un array unidimensional de cualquiera de ellos.
- Un valor por defecto es un literal, o una lista de literales para un array.
- `on` enumera nombres de `java.lang.annotation.ElementType`. Omítelo para permitir cualquier declaración.
- `retention` es `SOURCE`, `CLASS` o `RUNTIME` (el valor por defecto).

Cualquier otra cosa es E0120. El código de Onion todavía no puede escribir una anotación así en sus propias declaraciones.

<!-- en: df3af3af3e -->
### Tipos anidados

El cuerpo de una clase, un registro o un enum puede declarar tipos `class`, `record`, `interface` y `enum` en cualquier sección de acceso. El cuerpo de una interfaz o de un trait también puede; sus tipos anidados son públicos:

```onion
class Parser {
public:
  record Result(n: Int)
  static def run(): Result = new Result(1)
}
val r: Parser.Result = Parser::run()
```

Un tipo anidado es estático: no guarda ninguna instancia de su anfitrión ni ve sus parámetros de tipo. Dentro del anfitrión (y de los tipos anidados en él), su nombre simple se resuelve primero; fuera, es `Host.Name`. Se compila como la clase miembro `Host$Name`. Un tipo anidado escrito en una sección `private:`, o antes de la primera sección, solo se puede nombrar dentro del tipo más externo que lo contiene (E0015). Los casos de un enum `case` anidado quedan anidados en el mismo anfitrión que el enum.

<!-- en: 646182625b -->
### Registros

```onion
record Point(x: Int, y: Int)
record Pair[A, B](first: A, second: B) conforms SomeInterface
```

Los componentes se convierten en campos final privados con *métodos* de acceso públicos (`p.x()`); se generan `equals`/`hashCode`/`toString`/`copy`. `copy` admite clones completos y copias parciales por posición y por nombre (`p.copy(y = 9)`). Los registros se desestructuran en `val (a, b) = p` y en los patrones de `match`.

Un registro también puede llevar un cuerpo `{ ... }` de métodos (de instancia, factorías estáticas, auxiliares privados y operadores), igual que una clase o un enum. Un miembro anterior a la primera sección de acceso es privado, como en una clase. Los métodos ven los métodos de acceso generados:

```onion
record Fraction(num: Int, den: Int) {
public:
  static def of(n: Int, d: Int): Fraction { ... }
  def plus(o: Fraction): Fraction =            // backs the `+` operator
    Fraction::of(num() * o.den() + o.num() * den(), den() * o.den())
}
```

El cuerpo también puede declarar campos. Un `static val` es una constante del tipo del registro (`Fraction::ZERO`). Un campo de instancia se inicializa después de guardar los componentes, en cada construcción, incluida `copy`. No es un componente: `equals`, `hashCode`, `toString`, `copy` y los patrones lo ignoran, y un campo con el nombre de un componente es E0009.

<!-- en: 6a7068fd9d -->
#### Registros con patrón (`from re"..."`)

Un registro puede obtener un analizador con tipos si se le añade un literal de expresión regular justo después de la lista de componentes (antes de los supertipos de `conforms`). `from` es una palabra clave contextual: solo se reconoce cuando le sigue inmediatamente un literal de expresión regular, así que sirve también como identificador corriente:

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"
```

Se generan dos métodos estáticos:

- `Access::parse(s: String): Access?`: coincidencia ANCLADA de toda la cadena. Cada grupo de captura se convierte al tipo declarado de su componente, y si todo va bien se devuelve el registro. Si no hay coincidencia **o** falla una conversión (por ejemplo, un `status` no numérico), devuelve `null`, que se combina bien con las conversiones inteligentes y el operador Elvis.
- `Access::parseAll(text: String): List[Access]`: divide `text` en líneas, analiza cada una, descarta los `null` y devuelve las coincidencias.

Los tipos de componente admitidos son los escalares `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, un enum, un valor de `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, y `T?` de cualquiera de ellos. El número de grupos de captura debe ser igual al de componentes y la expresión regular debe ser válida. Ambas cosas se comprueban al compilar (un número distinto es **E0060** y una expresión mal formada, **E0059**), y un tipo de componente no admitido es **E0061**.

<!-- en: ec0302bea4 -->
#### `shape`: una frontera con nombre para un registro

Una cláusula `shape name = re"..."`, escrita dentro del cuerpo entre llaves de un registro, genera un método estático que devuelve un `Shape[R]`: una correspondencia entre texto y registro que es un valor más y puede funcionar en los dos sentidos. `shape` es una palabra clave contextual, reconocida solo en esta posición, así que sirve también como identificador corriente.

```onion
record Access(time: String, method: String, path: String, status: Int) {
  shape v1 = re"(\S+) (\w+) (\S+) (\d+)"
  shape v2 = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
}

val rows = Access::v1().eachLine(logText)
```

Un shape también puede leer un documento estructurado en lugar de una línea, si se nombra un formato en vez de un patrón:

```onion
record Person(name: String, age: Int) {
  shape doc = json
  shape cfg = yaml
}
```

Aquí los nombres de los componentes son las claves del documento. Una clave que falta y un valor de tipo incorrecto son defectos, y un documento mal formado indica la línea en la que falló. Un nombre de formato desconocido es **E0076**.

Los componentes de un shape `json`, `yaml` o `toml` pueden ir más allá de los escalares: un enum; un valor de `java.time`, `BigDecimal`, `BigInteger`, `UUID` o `URI`; un registro o enum con `case` que declare un shape así (se lee con su primer shape json o, si no tiene, con el primero yaml o toml); `List[T]` y `Map[String, T]` de todos ellos; y `T?` de cualquiera, lo que significa que la clave puede faltar o ser `null`. Una clave ausente toma el valor por defecto del componente, si lo tiene, también en `config`. Un defecto dentro de una estructura lleva su ruta (`actions[2].owner`), y `jsonSchema()` describe como JSON Schema los documentos que lee un shape `json`. Un shape `config` o de expresión regular no admite listas, mapas ni registros anidados (**E0061**, que nombra la cláusula).

Un registro puede llevar **varios** shapes, de cualquier formato. En un shape de expresión regular, los tipos de los componentes, el número de grupos (**E0060**) y la expresión (**E0059**) se comprueban como en `from`.

Lo que da un shape y no da `from`:

- **Un fallo es un valor con posición.** `parse` devuelve `Outcome[R]`, y cada defecto dice de dónde salió. Cuando no coincide el texto entero, el `path` del defecto está vacío. El `parse` de `from` devuelve `null` ante cualquier fallo.
- **Todos los campos incorrectos a la vez.** Leer `"abc,def"` como dos `Int` da dos defectos.
- **No se pierden líneas.** `eachLine` devuelve un `Outcome` por línea. `Outcome::values` da las filas, y `Outcome::defects`, las líneas que fallaron, con su número. `parseAll` descarta esas líneas.
- **Dice si puede imprimir.** `canPrint()` es `false` cuando el patrón no tiene una única forma de escribirse, como con un separador `\s+`.

El shape se reconstruye en cada llamada, así que guárdalo en un `val` cuando leas muchas entradas. `onion.Shapes::regex` es la misma construcción como API corriente, para un shape sobre un tipo que no has declarado tú.

<!-- en: be44eff58f -->
#### `derive!`: serialización derivada para registros

`derive!(Format, ...)`, después de la lista de componentes de un registro, hace que el compilador escriba sus métodos de serialización. Va después de una cláusula `from re"..."` y antes de `conforms`.

```onion
record User(name: String, age: Int) derive!(Json)
record Config(host: String, port: Int, debug: Boolean) derive!(Json, Yaml)
record Point(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json, Yaml)
  conforms Printable
```

Los marcadores admitidos son **`Json`** y **`Yaml`**; uno desconocido es **E0063**. Por cada marcador, el compilador genera dos métodos estáticos en el registro:

| Marcador | Método generado | Método generado |
|--------|-------------------|-------------------|
| `Json` | `R::fromJson(s: String): R?` | `R::toJson(v: R): String` |
| `Yaml` | `R::fromYaml(s: String): R?` | `R::toYaml(v: R): String` |

Los métodos derivados son estáticos. Una llamada sobre el valor, `v.toJson()`, ejecuta `R::toJson(v)`, y lo mismo vale para `toYaml` y `toMap`. Un método, un componente o una extensión con ese nombre tienen prioridad. En `record P(toJson: Int, n: Int) derive!(Json)`, `p.toJson()` es el método de acceso del componente y `P::toJson(p)` es el serializador.

`Json` da también `R::fromJsonList(s: String): List[R]`, y `Yaml` da `R::fromYamlList(s: String): List[R]`. Cada uno lee una lista en el nivel superior. Un elemento que no encaja se omite. Un texto mal formado, o un nivel superior que no es una lista, da una lista vacía.

- `fromJson` y `fromYaml` devuelven `null` cuando el texto no se puede analizar o un valor no se convierte. Nunca lanzan excepciones.
- Con un componente NaN o infinito, `toYaml` lanza `IllegalArgumentException`, porque YAML no puede volver a leerlo. `toJson` escribe `null` en su lugar, y `fromJson` del resultado devuelve `null`.
- Con valores finitos, la ida y vuelta da el mismo valor: `fromJson(toJson(v)) == v`.

Los tipos de componente admitidos son los escalares `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, un enum, un valor de `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, y `T?` de cualquiera de ellos. Una fecha o un enum se escribe como texto, y un `BigDecimal` como un número con todos sus dígitos. Un componente de otro tipo es **E0062**. `derive!` puede convivir con `from re"..."` en el mismo registro; las dos funciones son independientes.

<!-- en: 2869c2b6ee -->
#### Predicados de contrato: comprobaciones de la especificación al compilar

Un `static def` que devuelve `Boolean` y declara `ensures result` es un **predicado de contrato**. El compilador lo ejecuta durante la compilación (tras la comprobación de tipos, con `--contracts check`, el valor por defecto). Un predicado que falla es un **error de compilación**, no de ejecución. En el nivel superior, el mismo predicado es un `def` corriente.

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

**Sin parámetros**: una aserción concreta. El compilador la evalúa y exige `true`. Si es `false` o lanza una excepción, la compilación falla con **E0113**.

**Con parámetros**: una propiedad. El compilador genera un conjunto de valores de muestra para cada parámetro (valores límite, negativos y casos aleatorios) y ejecuta el predicado con ellos. Si alguna muestra lo desmiente, la compilación falla con **E0113** y un informe que incluye el contraejemplo y los `--contract-seed` / `--contract-samples` que lo reproducen. Los parámetros pueden ser de los tipos escalares que admite `derive!` (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`) o del propio tipo del registro. Un tipo de parámetro del que no se pueden tomar muestras también es E0113; nunca se omite en silencio.

Solo `ensures result` tal cual marca un predicado. Una función `Boolean` con otra poscondición, como `ensures result == (x > 0)`, describe la función y no se ejecuta.

Un cuerpo de bloque termina con `return`; un cuerpo de expresión usa `= expr`:

```onion
record R(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json) {
public:
  static def textRoundtrip(r: R): Boolean
    ensures result
    = R::parse(R::format(r)) == r
  static def jsonRoundtrip(r: R): Boolean
    ensures result
    = R::fromJson(R::toJson(r)) == r
}
```

La propiedad se comprueba en cada compilación. Un cambio en el patrón que rompa la ida y vuelta hace fallar la compilación.

<!-- en: 2eca2ac649 -->
### Enums

```onion
enum Color { RED, GREEN, BLUE }

enum Planet(mass: Double) {
  MERCURY(3.3e23),
  EARTH(5.97e24)
public:
  def heavierThan(other: Planet): Boolean = this.mass() > other.mass()
}
```

Los enums se compilan como enums de la JVM: funcionan `name()`, `ordinal()`, `values()` y `valueOf(String)`. Los parámetros al estilo de los registros se convierten en campos final con métodos de acceso. Los miembros que siguen a la lista de constantes declaran métodos y campos; los anteriores a la primera sección de acceso son privados. Un `static val` se inicializa después de las constantes, y uno del propio tipo del enum (`static val first: Color = Color::RED`) no es una constante: `values()` y `match` no lo incluyen. Un parámetro puede declarar un valor por defecto (`enum Level(code: Int, tag: String = "")`); la constante que omite el argumento lo recibe (`LOW(1)`), como en un registro. Los argumentos pueden llevar nombre, como en `new R(...)`: `HIGH(9, tag = "!")`. Un `match` sobre un enum comprueba la exhaustividad cuando no hay `case _`.

<!-- en: 58a5e1f5c5 -->
#### Tipos de datos algebraicos (casos con `case`)

Cuando se usa la palabra clave `case`, cada caso declara sus propios campos, y el `enum` pasa a ser una suma de productos (un ADT al estilo de Scala 3) en lugar de un `java.lang.Enum` homogéneo:

```onion
enum Shape {
  case Circle(radius: Double)
  case Square(side: Double)
  case Origin
public:
  def area(): Double = this match {
    case c: Circle => c.radius() * c.radius() * 3.14
    case s: Square => s.side() * s.side()
    case o: Origin => 0.0
  }
}
```

Un enum con `case` se traduce a una `sealed interface` con un `record` por caso (los métodos del cuerpo del enum pasan a ser métodos por defecto de la interfaz), así que se aplican la exhaustividad (`E0042`) y los patrones de `match`. Los casos con datos llevan campos con tipo y métodos de acceso; un caso único (`case Origin`) es un registro sin campos que se crea con `new Origin()`. `Shape.Circle` designa el mismo registro que `Circle`. Un enum así es una jerarquía sellada, no un `java.lang.Enum`, por lo que no tiene `values()`/`valueOf()`/`ordinal()`. Mezclar parámetros compartidos del enum con casos `case` es un error de compilación (E0098), y también lo es un campo o un `def this` en su cuerpo (E0121).

Antes de su primer caso, un enum así puede declarar un shape JSON. La clave `type` contiene el nombre del caso, y los campos del caso están a su lado:

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Closed
}

Event::doc().print(new Renamed("Plan"))      // {"type":"Renamed","title":"Plan"}
Event::doc().parse("{\"type\":\"Closed\"}")    // Ok(value=Closed())
```

- Cada caso sigue las reglas de un registro con un shape `json`, y también obtiene ese shape.
- El shape `json` de un registro puede contener el enum, una lista de él o `Event?`.
- Un registro que se une al enum desde fuera de su cuerpo (`conforms Event`) no está en el shape: para él `printable` es `false`, y `print` lanza una excepción.
- Otros formatos, los enums genéricos, los enums sin casos y un campo llamado `type` son **E0122**.

<!-- en: 0506654ac7 -->
### Extensiones

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}
```

Un bloque puede declarar parámetros de tipo después de la palabra clave; son visibles en el tipo receptor y en todos los métodos, y se deducen del receptor en la llamada:

```onion
extension[T extends Comparable[T]] List[T] {
  def biggest(): T { ... }
}
```

Los archivos que se compilan juntos ven las extensiones de los demás. Las de una biblioteca compilada llegan a un archivo que importa su módulo con un comodín o que pertenece al mismo módulo:

```onion
import { geo.text.* }        // every extension of module geo.text
println("a".shout())
```

- `import { geo.text.Point }` trae solo la clase.
- Los archivos sin módulo ven las extensiones de los archivos de clase sin módulo. Así, las pruebas de un proyecto ven las de su `src/`.
- Tu propia extensión sustituye a la de una biblioteca con el mismo receptor y los mismos parámetros.
- Dos bibliotecas con la misma extensión hacen que la llamada sea ambigua (E0006).

<!-- en: 36a46c4ddb -->
### Definiciones de sintaxis

`syntax(name)`, en el nivel superior de un archivo, define una macro. Su patrón da a cada parte un tipo sintáctico, y cada uso se comprueba con él antes de expandirse. Las reglas están en [Macros](../guide/macros.md).

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = { ... }
```

- Otro archivo la trae con `import syntax { timing.seconds }` o `import syntax { timing.* }`, después de su `import { ... }`. Usarla en el archivo que la define, o sin importarla, es E0124.
- Un uso que no encaja en el patrón es E0123, o E0127 con el mensaje propio de la definición.
- `import syntax` busca un módulo entre los archivos compilados, junto al archivo que importa o en el classpath.
- Una plantilla de la forma `x match { case k: Literal[Int] if k.value < 0 => ...; case _ => ... }` elige su rama durante la compilación. `x.text` es el texto fuente de un argumento.
- Una definición que no puede funcionar es E0126. Una importación incorrecta o ambigua es E0125.

<!-- en: 37387f7b6e -->
### Alias de tipos

```onion
type Names = List[String]
type Table[K, V] = Map[K, List[V]]
```

Los alias siguen funcionando después de compilar. `import { geo.* }` trae los del módulo `geo`, y `import { geo.Names }` o `import { geo.Names as N }` trae uno.

<!-- en: 4d1da67d22 -->
### Funciones y valores de nivel superior de una biblioteca

`import { geo.* }` trae también las funciones y los valores de nivel superior del módulo `geo`. Un archivo del mismo módulo no necesita importarlos. Los nombres de este archivo, las importaciones estáticas y los archivos compilados con él tienen prioridad sobre los de una biblioteca. Un `internal def` solo es visible en su módulo.

<!-- en: afb7f8ab93 -->
### Delegación

```onion
class MyClass conforms Interface {
  forward val member: Interface
  ...
}
```

`forward` delega automáticamente en el miembro los métodos de la interfaz.

<!-- en: 8e2e58b817 -->
## Sentencias y expresiones

Las estructuras de control son expresiones: un bloque vale lo que su última expresión, `if`/`match`/`try` producen valores, los bucles valen `void`, y `return`/`throw`/`break`/`continue` tienen el tipo vacío.

<!-- en: c2177e8939 -->
### Condicionales

```onion
if cond { ... } else if cond2 { ... } else { ... }
val label = if ok { "yes" } else { "no" }
```

Se permite asignar dentro de una condición entre paréntesis: `while (line = reader.readLine()) != null { ... }`.

<!-- en: 7dd6f0297f -->
### Bucles

```onion
while cond { ... }
do { ... } while cond                  // body-first
for var i = 0; i < n; i += 1 { ... }
foreach x in collection { ... }        // type inferred from the collection
foreach x: Type in collection { ... }
foreach i: Int in 0..<n { ... }
foreach (k, v) in map { ... }
break / continue
```

<!-- en: cad1b9dcf4 -->
### match (coincidencia de patrones)

```onion
expr match {
case 1 | 2 => ...                    // value cases (any expressions)
case Color::RED => ...               // enum constants (exhaustiveness-checked)
case s: String => ...                // type pattern, binds s narrowed
case Circle(r) if r > 9 => ...       // record destructuring + guard
case Rect(w, _) => ...               // _ ignores a component
case re"(\w+)@(\w+)" (u, h) => ...   // regex pattern: binds capture groups
case other => ...                    // a small-letter name binds the value
case _ => ...                        // anything else
}
```

- `match` va detrás del valor: `value match { ... }`. Se une con menos fuerza que cualquier operador, así que `a + b match { ... }` examina `a + b`.
- `|` separa alternativas. Una alternativa no puede ligar un nombre (E0100). Una sola guarda se aplica a todas. Pon entre paréntesis un valor que use `|`: `case (A | B) =>`.
- Un nombre que empieza por minúscula liga el valor. Un nombre con mayúscula inicial, o entre acentos graves (`` case `limit` => ``), se compara con él. Dentro de un match sobre un enum, el nombre de una constante es siempre la constante.
- El cuerpo de un caso llega hasta el siguiente `case`; no se continúa en el caso siguiente.
- `match` solo es palabra clave en esta posición, así que un método o una variable pueden llamarse `match`.

En los match sobre interfaces `sealed` y enums se comprueba la exhaustividad (E0042) cuando no hay `case _`; un match exhaustivo se puede usar como expresión.

Los patrones de expresión regular comparan un `String` con un literal **anclado** (debe coincidir la cadena entera) y ligan los grupos de captura como locales `String`; las guardas pueden usarlos. Como el patrón es un literal, se valida al compilar: una expresión mal formada es E0059, y un número distinto de grupos y nombres ligados es E0060.

<!-- en: f67298ebfe -->
### Excepciones

```onion
try { ... }
catch e: IllegalArgumentException | IllegalStateException { ... }  // multi-catch
catch e: Exception { ... }
finally { ... }

try (val r = open(); val w = openOther()) { ... }   // try-with-resources
throw new IllegalStateException("message")
```

Los recursos se cierran automáticamente en el orden inverso al de declaración.

<!-- en: 0296fc406f -->
### Lambdas y valores de función

```onion
val f: Int -> Int = x -> x * 2          // bare param, expression body
val g = (a: Int, b: Int) -> a + b
list.map { x -> x * 2 }                 // trailing lambda
Future::async { compute() }             // no parameters: no arrow needed
val r: Runnable = () -> println("hi")   // SAM conversion
```

<!-- en: 283770eb67 -->
### Notación do

```onion
do[Option] { a <- getA(); b <- getB(); yield a + b }
do[Future] { x <- fetch(); yield x.size() }
do[List]   { x <- [1, 2]; y <- ["a", "b"]; yield x + y }   // comprehension
```

`x <- e; rest` se traduce a `e.bind((x) -> rest)`; una ligadura seguida directamente del `yield e2` final pasa a ser `e.map((x) -> e2)`. Sirve cualquier tipo con `bind`/`map` (métodos de instancia o de extensión): `Option`, `Result`, `Future`, `List` (comprensión) y los tipos del usuario. También funciona en el nivel superior de un script.

<!-- en: 6ba7d2ba8f -->
### Literales con prefijo

```onion
val p    = re"\d+-\d+"                        // compiled Pattern (RAW: no \\ escaping)
val text = file"notes.txt".text()             // FileResource: text/lines/csv/csvRows/json/yaml/toml/xml/write/append
val rows = file"data.csv".csvRows()           // List of Map (header -> value), RFC 4180
val body = http"https://api.example.com".get() // HttpResource: get/getJson/post/postJson/put/delete
```

`prefix"raw"` significa la llamada `prefix("raw")`, con **cualquier identificador**. `re`, `file`, `http` y `duration` son funciones de `onion.Resources`, que se importa por defecto. Define una función para tener tu propio prefijo: `sql"SELECT ..."` llama a `sql("SELECT ...")`. Para un valor que no es un literal, llama a la función: `file(path)`.

- El cuerpo es texto sin procesar: una barra invertida es solo eso. `\"` es una comilla, y conserva su barra invertida.
- No puede haber espacios entre el prefijo y la comilla.
- Una palabra clave nunca es un prefijo: `return"x"` significa `return "x"`.
- Un prefijo no definido da el error habitual de método no encontrado.

<!-- en: 398cc22331 -->
#### Leer un recurso con un shape

`file"…"` tiene métodos de lectura fijos: `text`, `lines`, `json`, `yaml`, `toml`, `xml`, `csv` y `csvRows`. `http"…"` tiene `get`, `getJson`, `post`, `postJson`, `put` y `delete`. Para leer un recurso como un tipo tuyo, pasa un shape a `read`:

```onion
record Pt(x: Int, y: Int) {
  shape doc = json
  shape line = re"(-?\d+),(-?\d+)"
}

val one  = file"point.json".read(Pt::doc())        // Outcome[Pt]
val many = file"points.txt".eachLine(Pt::line())   // List[Outcome[Pt]]
val api  = http"https://example.com/p".read(Pt::doc())
```

Cada defecto nombra el archivo o la URL. Un archivo que no se puede leer, o una petición que falla, también es un defecto y no una excepción.

<!-- en: 7887b6d6d7 -->
### Operador de tubería

```onion
5 |> double               // double(5)
5 |> add(3)               // add(5, 3) — first-argument injection
xs.map { x -> x * 2 }
  |> println              // a newline before |> continues the pipeline
```

`e |> f(args...)` inserta `e` como primer argumento; el lado derecho puede ser el nombre de una función, una llamada sin calificar o una llamada a un método o a un miembro estático. Su precedencia está entre la asignación y `||`.

<!-- en: 7854909652 -->
### Operadores

Precedencia (de mayor a menor):

1. Acceso a miembros, acceso estático e indexación: `.` `?.` `::` `[]` `?[]`
2. Posfijos: `++` `--` `!!` y la conversión `as`
3. Unarios: `!` `-` `+` `~`
4. Multiplicativos: `*` `/` `%`
5. Aditivos: `+` `-`
6. Desplazamientos: `<<` `>>` `>>>` (`<<` sobre colecciones añade)
7. Rango: `..` `..<`
8. Relacionales: `<` `>` `<=` `>=` `is` `in` `!in`
9. Igualdad: `==` `!=` (valor), `===` `!==` (referencia)
10. AND de bits: `&`
11. XOR de bits: `^`
12. OR de bits: `|`
13. AND lógico: `&&`
14. OR lógico y Elvis: `||` `?:` (mismo nivel, de izquierda a derecha)
15. Asignación: `=` y las compuestas `+=` `-=` `*=` `/=` `%=` `&=` `|=` `^=` `<<=` `>>=` `>>>=`

Cada fila une con más fuerza que la siguiente: `6 | 1 & 2` es `6 | (1 & 2)`, no `(6 | 1) & 2`, y `a || b && c` es `a || (b && c)`, no `(a || b) && c`.

`==` sobre objetos es igualdad de valor (`equals`), y `null` solo es igual a `null`; `===` compara referencias. Dos números se comparan por valor sean cuales sean sus tipos, también cuando uno puede ser null: un `Long?` que contiene `1L` es igual a `1`. `<` `<=` `>` `>=` sobre un `Comparable` no anulable (String, BigDecimal, LocalDate, una clase que cumple `Comparable`) significan `a.compareTo(b) < 0`, etc. `x in xs` significa `xs.contains(x)`, y `x !in xs` significa `!xs.contains(x)`; en un mapa, `contains` busca una clave. `+` concatena cadenas cuando alguno de los operandos es un `String`.

<!-- en: 1fd3a8c68a -->
## Importaciones y módulos

```onion
module my.pkg

import {
  java.util.*
  java.lang.Long as JLong;
}
```

`onion.*`, `java.lang.*`, `java.io.*` y `java.util.*` se importan por defecto. Importar una clase concreta desconocida es un error de compilación.

Cuando varias importaciones ofrecen el mismo nombre simple, se toma la primera de estas:

1. una clase de una importación individual (`import { geo.Server }`)
2. una clase de Onion del propio módulo del archivo, o de un módulo importado con comodín (`import { geo.* }`)
3. una importación por defecto, primero `onion.*`
4. cualquier otra importación con comodín

Así, `Server` es `geo.Server` después de `import { geo.* }`. Un paquete de Java no oculta una importación por defecto: después de `import { java.nio.file.* }`, `Files` sigue siendo `onion.Files`. Importa `java.nio.file.Files as JFiles` para usar la otra.

<!-- en: 28b757ac7b -->
## Puntos de entrada

Para `onion`/`runScript`, el punto de entrada es, por este orden: una clase explícita con un método `main`; el método `main` de la primera clase; y, si no, la primera sentencia de nivel superior. Las sentencias de nivel superior, las funciones `def` y las declaraciones `val`/`var` forman scripts implícitos; `args: String[]` está disponible.

<!-- en: 884d62f8fd -->
### CLI automática

Un `main` de nivel superior cuyos parámetros son de tipos convertibles desde la línea de comandos (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte` o un enum del mismo módulo, leído por el nombre de la constante) se llama automáticamente con los argumentos leídos de ella:

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void { ... }
// $ onion greet.on world --count 5 --loud
```

- Un parámetro sin valor por defecto es posicional. Uno que lo tiene se convierte en una opción `--name`, y si es `Boolean`, en un interruptor.
- Un nombre en camelCase también funciona en kebab-case: `makeSample` responde a `--make-sample` y a `--makeSample`. Dos parámetros con la misma opción, como `parseURL` y `parseUrl`, son **E0093**.
- Los valores se convierten a los tipos declarados. El valor por defecto se calcula cuando falta la opción. Un error imprime una línea de uso.
- Cuando `main` devuelve un `Int`, ese es el código de salida. `onion run` y un jar empaquetado terminan con `1` ante cualquier valor distinto de cero.
- Todo lo que sigue al archivo del script en la línea de comandos de `onion` va al script.

Otras dos formas reciben arrays:

```onion
def main(args: String[]): void { ... }              // raw argv, unparsed
def main(cmd: String, files: String[]): void { ... } // scalar prefix + rest collector
```

- Un único `String[]` recibe la línea de comandos tal cual.
- Un `String[]` al final recoge todos los argumentos que siguen a los obligatorios.
- Cualquiera de los dos se puede escribir `List[String]`, y entonces es una lista.
- Un `String[]` así en cualquier otra posición, o con un valor por defecto, es **E0095**.

Una `List[T]` de cualquier tipo convertible también puede ir junto a opciones, en un `main` y en un `tool`:

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void { ... }
// $ onion index.on a.md b.md --tags x --tags y
```

- Sin valor por defecto toma todos los argumentos posicionales que quedan, que pueden ser ninguno. Debe ser el último parámetro sin valor por defecto; si no, es **E0095** (`main`) o **E0081** (`tool`).
- Con valor por defecto es una opción que se puede repetir. Los valores dados sustituyen al valor por defecto.

<!-- en: 5a3be1b8df -->
## Archivos de clase

<!-- en: b146e05378 -->
### Nombres de parámetros y valores por defecto

Una clase compilada conserva los nombres de sus parámetros y sus valores por defecto. Una llamada puede nombrar los argumentos y omitir los que tienen un valor por defecto:

```onion
// geo.on, compiled first
record Endpoint(host: String, port: Int = 8080)
```

```onion
// use.on, run with the class files of geo.on
println(new Endpoint("a"))                  // Endpoint(host=a, port=8080)
println(new Endpoint("a").copy(port = 9))   // Endpoint(host=a, port=9)
```

La biblioteca calcula el valor por defecto. Un cambio en él surte efecto sin recompilar el programa que la usa.

<!-- en: 16d3742361 -->
### El atributo OnionSignature

Una clase compilada conserva sus tipos anulables. Un `T?` en un tipo de retorno, un parámetro, un campo o un argumento de tipo sigue siendo `T?` cuando otra compilación lee el archivo de clase.

```onion
// Lib.on, compiled first with `onionc -d out Lib.on`
class Lib {
public:
  static def maybe(s: String): String? = if s == "" { null } else { s }
}
```

```onion
// use.on, run with `-classpath out`
println(Lib::maybe("a").length())   // E0070, as in one compilation
```

Ni un descriptor de la JVM ni su atributo `Signature` pueden expresar `T?`. Por eso el compilador escribe un atributo de archivo de clase llamado `OnionSignature`:

- **Dónde:** en un método, un constructor o un campo.
- **Cuándo:** solo cuando el tipo del miembro contiene `?`. Los demás miembros no llevan el atributo.
- **Contenido:** el texto de la firma en UTF-8, que ocupa todo el atributo. No contiene ningún índice del grupo de constantes.

El texto es una versión, dos puntos y el tipo del miembro:

```
OnionSignature ::= Version ':' ( MethodType | Type )
Version        ::= digit+
MethodType     ::= '(' Type* ')' Type
Type           ::= '?' NonNull | NonNull
NonNull        ::= Primitive | 'V' | 'N' | ClassType | TypeVariable | ArrayType
Primitive      ::= 'Z' | 'B' | 'S' | 'C' | 'I' | 'J' | 'F' | 'D'
ClassType      ::= 'L' BinaryName ( '<' TypeArgument+ '>' )? ';'
TypeVariable   ::= '!'? 'T' Name ';'
ArrayType      ::= '[' Type
TypeArgument   ::= '*' | '+' Type | '-' Type | Type
```

| Texto | Significado |
|------|---------|
| `?` antes de un tipo | anulable (`T?`) |
| `Z B S C I J F D` | `Boolean Byte Short Char Int Long Float Double` |
| `V`, `N` | `void`, `Nothing` |
| `Lpkg/Outer$Inner;` | una clase, por su nombre interno en la JVM |
| `<...>` después del nombre de una clase | sus argumentos de tipo |
| `TName;` | una variable de tipo; `!` delante significa que se ha estrechado a no nulo |
| `[` | una dimensión de array |
| `*`, `+T`, `-T` | los comodines `?`, `? extends T`, `? super T` |

Salvo `?`, `!` y `N`, esta es la gramática de una firma de la JVM. `?I` es `Int?`.

| Declaración | Texto del atributo |
|-------------|----------------|
| `def maybe(s: String): String?` | `1:(Ljava/lang/String;)?Ljava/lang/String;` |
| `def f(xs: List[String?], n: Int): Map[String, T?]?` | `1:(Ljava/util/List<?Ljava/lang/String;>;I)?Ljava/util/Map<Ljava/lang/String;?TT;>;` |
| `var note: String?` | `1:?Ljava/lang/String;` |

La versión es `1`. Un cambio que un lector más antiguo no pudiera entender recibe un número nuevo.

**Regla de respaldo.** El atributo da los tipos del miembro solo cuando se cumple todo esto:

1. el texto se puede analizar y su versión es conocida;
2. todas las clases y variables de tipo que contiene se resuelven;
3. su borrado es igual al descriptor del miembro.

En otro caso, el miembro se lee de su descriptor y de `Signature`, exactamente como una clase de Java. Un atributo incorrecto nunca hace fallar una compilación.

Un archivo de clase de un compilador de Onion más antiguo no tiene el atributo. Sus parámetros anulables se siguen leyendo de la anotación de parámetro `onion.internal.Nullable` que escribía aquel compilador.

<!-- en: 7713322f88 -->
## Advertencias

`--warn off|on|error` fija el nivel; `--Wno codes` silencia advertencias concretas. Destacan W0006, parámetro sin usar, y W0012, un literal null que llega a un tipo no anulable.

<!-- en: 38ff31d105 -->
## Limitaciones actuales

1. Los genéricos se borran: no hay información de tipos en tiempo de ejecución. Los argumentos de tipo son invariantes, y los comodines sustituyen a la varianza
2. La optimización de llamadas de cola cubre la recursión directa y la mutua, no el CPS general
3. Algunos diagnósticos todavía se emiten más tarde de lo ideal en la cadena de compilación

El compilador mantiene la exigencia de no fallar ni generar código incorrecto mediante un fuzzer de mutaciones, una colección de reproducciones de fallos y pruebas de corrección del código generado. Si aun así encuentras un fallo o código mal compilado, envía un ejemplo mínimo que lo reproduzca.

<!-- en: d521277095 -->
## Referencia de la gramática

`docs/grammar.txt` esboza la gramática. El analizador es `src/main/onion-late/onion/compiler/parser/OnionFastParser.on`.

<!-- en: 56746b62df -->
## Próximos pasos

- [Biblioteca estándar](stdlib.md) - Funciones y clases incorporadas
- [Arquitectura del compilador](compiler-architecture.md) - Cómo funciona el compilador
- [Ejemplos](../examples/overview.md) - Ejemplos de código
