<!-- en: 00bf233eb5 -->
# Códigos de error del compilador de Onion

Onion informa de los errores de compilación con códigos estables. Esta página explica los más comunes y propone cómo corregirlos.

<!-- en: 5524f9afb0 -->
## Errores internos

<!-- en: 3314a98f47 -->
### `I0000`: error interno del compilador

Una excepción inesperada escapó de una fase del compilador. Es un fallo del compilador, no de tu programa. Reduce el código a un ejemplo mínimo que lo reproduzca y abre una issue.

<!-- en: c0a3d9009b -->
## Errores de tipos

<!-- en: 2ad12e0615 -->
### `E0000`: tipo incompatible

Se usó un valor de un tipo donde se esperaba otro.

```onion
val x: Int = "hello"   // E0000: String where Int expected
```

Solución: convierte el valor de forma explícita, por ejemplo con `Integer::parseInt(s)`. Usar un valor anulable (`T?`) donde se espera `T` es [`E0070`](#e0070--nullable-value-used-without-a-null-check).

<!-- en: 1b63cbafde -->
### `E0001`: tipo de operando incompatible

Se aplicó un operador a un tipo que no lo admite.

```onion
val b = true + 1   // E0001
```

<!-- en: b1b5297577 -->
### `E0066`: tipo genérico sin argumentos no permitido

Se usó un tipo genérico sin argumentos de tipo. Onion no permite tipos genéricos así; escribe los argumentos de tipo.

```onion
val xs: List = [1]        // E0066: raw List
val ok: List[Int] = [1]   // fixed
```

<!-- en: 1776eed498 -->
### `E0067`: falta un return

Un método que devuelve un valor tiene un cuerpo de bloque que puede terminar sin devolver nada. Devuelve un valor en todos los caminos o usa un cuerpo de expresión.

```onion
class C {
public:
  static def f(): Int { 5 + 10 }   // E0067: value is never returned
}
```

Soluciones:
- Añade un `return` explícito: `{ return 5 + 10 }`.
- Usa un cuerpo de expresión: `def f(): Int = 5 + 10`.

<!-- en: 5dbc166ad4 -->
### `E0027`: el tipo no admite boxing

Se usó una expresión de tipo `void` (el resultado de llamar a un método `void`) donde hace falta un valor, por ejemplo al concatenar cadenas. `void` no tiene forma de objeto.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a" + IO::println("b")   // E0027: IO::println returns void
    return 0
  }
}
```

Solución: no uses como valor el resultado de una llamada `void`; escríbela como una instrucción aparte.

<!-- en: 80a2a545f6 -->
### `E0028`: se requiere un lugar asignable

El lado izquierdo de una asignación no es un lugar al que se pueda asignar (una variable local, un campo o un elemento de un array), sino por ejemplo el resultado de un método o un literal.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    "a".length() = 3   // E0028: the left side isn't an assignable location
    return 0
  }
}
```

Solución: asigna a una variable, un campo o un elemento de un array.

<!-- en: 2b86ccbae6 -->
### `E0036`: no se puede asignar a un val

Se volvió a asignar (o se incrementó o decrementó) un `val` después de su asignación inicial. Puede ser una variable local, o un campo de instancia escrito fuera de su constructor.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: Int = 1
    x = 2   // E0036: x is a val, not a var
    return x
  }
}
```

Solución: decláralo como `var` si tiene que cambiar, o asigna el campo `val` una sola vez, dentro del constructor.

<!-- en: a9e08f9a7c -->
### `E0030`: el tipo no es genérico

Se dieron argumentos de tipo a un tipo que no los admite.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String[Int] = null   // E0030: String takes no type arguments
    return 0
  }
}
```

Solución: quita los argumentos de tipo (`String`, no `String[Int]`).

<!-- en: 7506e97078 -->
### `E0031`: número incorrecto de argumentos de tipo

Se aplicó un tipo genérico con un número incorrecto de argumentos de tipo.

```onion
class Box[T] { public: def this {} }
class Test {
public:
  static def main(args: String[]): Int {
    val b = new Box[String, String]()   // E0031: Box takes 1, not 2
    return 0
  }
}
```

También aparece si el error está dentro de una anotación de tipo anulable, por ejemplo `val b: Box[String, String]? = null`.

<!-- en: 8e26e72290 -->
### `E0032`: el argumento de tipo debe ser un tipo de referencia

`void` no puede ser un argumento de tipo. La sintaxis actual no permite escribirlo: `new Box[void]()` y `type T = void` son errores de sintaxis, así que no deberías ver este código.

<!-- en: ca4fbcf9fb -->
### `E0033`: el método no es genérico

Se dieron argumentos de tipo al llamar a un método que no los admite.

```onion
class Test {
public:
  static def main(args: String[]): Int { return "abc".length[String]() }   // E0033
}
```

Solución: quita los argumentos de tipo de la llamada (`"abc".length()`).

<!-- en: 6e26d4585f -->
### `E0034`: número incorrecto de argumentos de tipo en un método

La llamada a un método genérico dio un número incorrecto de argumentos de tipo explícitos.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val l = java.util.Collections::emptyList[String, String]()   // E0034: expects 1, not 2
    return 0
  }
}
```

<!-- en: 7073727327 -->
### `E0035`: choque de firmas de la JVM tras el borrado

Dos sobrecargas tienen parámetros de tipos distintos en Onion, pero iguales en la JVM. Los genéricos se borran, así que allí `List[String]` y `List[Integer]` son el mismo tipo.

```onion
class C {
public:
  def this {}
  def f(x: java.util.List[String]): Int = 1
  def f(x: java.util.List[Integer]): Int = 2   // E0035: both erase to f(List)I
}
```

Solución: da a una sobrecarga otro número de parámetros u otra clase, o une las dos en un solo método.

<!-- en: 9e66fdcb0d -->
## Errores de resolución

<!-- en: 0631ffd10c -->
### `E0002`: variable no encontrada

Se usó una variable local que no existe en el ámbito. El compilador sugiere nombres parecidos cuando puede.

```onion
val userName = "ok"
println(usrName)   // E0002, suggests userName
```

<!-- en: 515520e2e5 -->
### `E0003`: clase no encontrada

No se pudo resolver el nombre de un tipo. Revisa la ortografía y las importaciones.

```onion
val xs = new ArrayLst[String]()   // E0003, suggests ArrayList
```

Un bloque `extension` declara sus parámetros de tipo después de la palabra clave. Un argumento de tipo que no se declare ahí se resuelve como una referencia normal a un tipo:

```onion
extension List[T] {               // E0003: T is not declared
  def second: T = this[1]
}

extension[T] List[T] {            // OK
  def second: T = this[1]
}
```

El mensaje añade una pista con las dos formas: `extension[T] List[T] { ... }` para cualquier `List`, y `extension List[Int] { ... }` para una instanciación concreta.

<!-- en: 5a05a09e39 -->
### `E0004`: campo no encontrado

El tipo no tiene ningún campo con ese nombre. Revisa la ortografía y la visibilidad del campo.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a".noSuchField   // E0004
    return 0
  }
}
```

<!-- en: 913dd27f9e -->
### `E0005`: método no encontrado

Ningún método coincide con la llamada. Si el nombre existe con otros tipos de argumentos, el mensaje enumera las firmas disponibles. Si hay un método accesible con un nombre parecido, el mensaje lo sugiere.

Cuando solo puede tratarse de una firma, una pista dice qué argumento tiene un tipo incorrecto, cuál falta o que hay demasiados. `E0021` hace lo mismo con un constructor.

<!-- en: 08969cb260 -->
### `E0006`: método ambiguo

Dos sobrecargas sirven igual para la llamada y ninguna es más específica. Suele pasar cuando el tipo estático de un argumento (como `null` o un supertipo común) encaja en varios tipos de parámetro sin relación entre sí.

```onion
class A {}
class B {}
class Test {
public:
  static def foo(x: A): Int = 1
  static def foo(x: B): Int = 2
  static def main(args: String[]): Int {
    foo(null)   // E0006: applicable to both foo(A) and foo(B)
    return 0
  }
}
```

Solución: convierte el argumento para elegir la sobrecarga (`foo(null as A)`), o renombra o une una de ellas para que quede una sola candidata.

<!-- en: f878bac269 -->
### `E0011`: variable global duplicada

Dos declaraciones `var`/`val` de nivel superior tienen el mismo nombre, con o sin un modificador como `static`.

```onion
static var x: Int = 1
static var x: Int = 2   // E0011: x already defined
```

<!-- en: a54b867d99 -->
### `E0012`: función duplicada

Dos funciones `def` de nivel superior tienen el mismo nombre y los mismos tipos de parámetros. La sobrecarga con tipos distintos sí se permite.

```onion
def foo(x: Int): Int { return x }
def foo(x: Int): Int { return x + 1 }   // E0012: foo(Int) already defined

def bar(x: Int): Int { return x }
def bar(x: String): String { return x }   // fine: different parameter types
```

<!-- en: bd86b73700 -->
### `E0013`: método no accesible

Se llama a un método, constructor o método estático `private` (o con visibilidad insuficiente) desde fuera de la clase que puede verlo.

```onion
class C {
private:
  static def s(): Int = 1
}
def main(args: String[]): void { IO::println(C::s()) }   // E0013
```

Un método `internal` solo se puede llamar en su módulo, y un método de Java sin modificador de acceso, solo desde el módulo que se llama como su paquete. Desde cualquier otro lugar, ambos son E0013.

<!-- en: 63f2415443 -->
### `E0014`: campo no accesible

Se lee o se escribe un campo no público desde fuera de la clase que lo declara.

```onion
class Plain {
  var value: String
public:
  def this(v: String) { value = v }
}
val p = new Plain("orig")
p.value = "changed"   // E0014: value is not public
```

<!-- en: 2aab41ba18 -->
### `E0015`: clase no accesible

Se accede a un miembro de un valor cuyo tipo estático es una clase `internal` de otro módulo. Una clase `internal` solo es visible en el módulo que la declara (el prefijo con puntos delante del nombre de la clase).

```onion
module pkg.a
internal class Hidden {
public:
  var n: Int
  def this { n = 1 }
}
```

```onion
module pkg.b
import { pkg.a.Hidden }
class UseIt {
public:
  static def main(args: String[]): Int {
    val h: Hidden = null
    return h.n   // E0015: Hidden is internal to pkg.a
  }
}
```

Nombrar una clase así también es E0015 (`new Hidden()`, `val h: Hidden`), igual que nombrar desde otro paquete una clase de Java que no es pública.

El mismo código señala un tipo anidado de una sección `private:` que se nombra fuera del tipo más externo que lo contiene:

```onion
class Outer {
private:
  record Secret(n: Int)
}
val s = new Outer.Secret(1)   // E0015: Secret is private to Outer
```

<!-- en: eee40cc424 -->
### `E0016`: herencia cíclica

La cadena de supertipos (`extends`/`conforms`) de una clase o interfaz vuelve a sí misma, directamente o a través de otro tipo.

```onion
class A extends B {
}
class B extends A {   // E0016: A -> B -> A cyclicity
}
```

Solución: rompe el ciclo; una de las dos no debe extender a la otra.

<!-- en: ac45a89506 -->
### `E0018`: herencia no válida

Una clase o interfaz usa con `extends`/`conforms` un supertipo que no puede usar: es `final`, hay una clase donde va una interfaz (o al revés), o es `sealed` y se compiló en otro lugar. Una lambda tampoco puede implementar una interfaz sealed.

```onion
class A extends java.lang.String { public: def this {} }   // E0018: String is final
```

Solución: extiende una clase que no sea `final`, y usa `conforms` solo con interfaces y `extends` solo con una clase.

<!-- en: c3265b83e1 -->
### `E0019`: llamada a método no válida

Se llamó a un método `static` a través de una instancia (`obj.m(...)` u `obj?.m(...)`) y no de la clase.

```onion
class A {
public:
  def this {}
  static def s(): Int = 1
}
class Test {
public:
  static def main(args: String[]): Int { return new A().s() }   // E0019
}
```

Solución: llámalo a través de la clase, `A::s()`.

<!-- en: d20cdcdd83 -->
### `E0071`: llamada estática sobre una instancia

Se escribió `s::m()`, pero `s` es una variable local, no un tipo. Es la costumbre de Java y Kotlin de usar `::` sobre una instancia. En vez de un simple "tipo no encontrado", el compilador indica la solución.

```onion
class Test {
public:
  static def main(args: String[]): void {
    val s: String = "hi"
    IO::println(s::length())   // E0071: s is a variable, not a type
  }
}
```

Solución: usa `.` para llamar sobre una instancia (`s.length()`); `::` es solo para los miembros estáticos de un tipo. Un tipo real que se llame igual que una variable local se sigue resolviendo bien: el error solo aparece cuando `::` se aplica a una variable.

<!-- en: d28529afef -->
### `E0091`: clase usada como valor

Se usó el nombre de una clase donde se espera un valor, normalmente delante de un `.`. Es lo contrario de `E0071`.

```onion
static def main(args: String[]): void {
  IO::println(System.currentTimeMillis())   // E0091: System is a class, not a variable
}
```

Solución: usa `::` para un miembro estático (`System::currentTimeMillis()`). El `.` es para los miembros de una instancia.

<!-- en: 910411e56c -->
### `E0092`: no se puede instanciar un tipo primitivo

Se aplicó `new` a un tipo primitivo (`Int`, `Long`, `Double`, `Boolean`, `Byte`, `Short`, `Char`, `Float`).

```onion
static def main(args: String[]): void {
  val d = new Double(1.5)   // E0092: Double is primitive, not a class
}
```

Solución: escribe el literal (`val d = 1.5`). El boxing es automático donde hace falta un objeto. Las clases envoltorio son `JByte`, `JShort`, `JCharacter`, `JInteger`, `JLong`, `JFloat`, `JDouble` y `JBoolean`.

<!-- en: e2c59631e7 -->
### `E0020`: no se puede devolver un valor

Hay un `return;` sin valor en un método cuyo tipo de retorno no es `void`, o un `return` con una expresión `void` donde se esperaba un valor.

```onion
class Test {
public:
  static def f(): Int { return }   // E0020: f must return an Int
  static def main(args: String[]): Int { return 0 }
}
```

Solución: devuelve un valor del tipo declarado (`return 0`), o cambia el tipo de retorno del método a `void`.

<!-- en: 945c18c891 -->
### `E0021`: constructor no encontrado

Ningún constructor coincide con los argumentos. El compilador enumera los constructores disponibles.

<!-- en: 8cd040d089 -->
### `E0022`: constructor ambiguo

Dos constructores sirven igual para una llamada `new`. Suele pasar cuando el tipo estático de un argumento (como `null`) encaja en varios tipos de parámetro sin relación entre sí.

```onion
class C {
public:
  def this(a: String) {}
  def this(b: StringBuilder) {}
}
class Test {
public:
  static def main(args: String[]): Int { val c = new C(null); return 0 }   // E0022
}
```

Solución: convierte el argumento para elegir la sobrecarga (`new C(null as String)`), o cambia o une uno de los constructores para que quede un solo candidato.

<!-- en: a77751308b -->
### `E0023`: se requiere una interfaz

Se dio un tipo que no es una interfaz (por ejemplo, una clase) donde hace falta una: el tipo de un campo delegado con `forward`, o el tipo de destino de una clausura `{ ... }`.

```onion
class A {
  forward val x: String   // E0023: String is a class, not an interface
public:
  def this { x = "a" }
}
```

Solución: declara el campo o el destino con un tipo de interfaz, o quita `forward` si no necesitas la delegación.

<!-- en: 6e193d5afd -->
### `E0037`: método abstracto sin implementar

Una clase no implementa un método abstracto de una interfaz indicada en `conforms` (o de una clase abstracta indicada en `extends`), y ella misma no está declarada `abstract`.

```onion
interface I { def m(): Int }
class A conforms I {   // E0037: A must implement m() or be declared abstract
public:
  def this {}
}
```

Solución: implementa los métodos que faltan, o declara la clase `abstract`.

<!-- en: 17173b592d -->
### `E0038`: no se puede instanciar una clase abstracta

Una expresión `new` usa una clase declarada `abstract`, tenga o no métodos abstractos propios.

```onion
abstract class Shape {
public:
  abstract def area(): Int
}
class Test {
public:
  static def main(args: String[]): Int {
    val s: Shape = new Shape();   // E0038: Shape is abstract
    return 0
  }
}
```

Solución: instancia una subclase concreta.

<!-- en: 6ffe46f5a9 -->
### `E0039`: no se puede sobrescribir un método final

Un método marcado con `override` intenta sobrescribir uno que su superclase declaró `final`.

```onion
class A {
public:
  def this {}
  final def m(): Int = 1
}
class B extends A {
public:
  def this {}
  override def m(): Int = 2   // E0039: A.m is final
}
```

Solución: quita `override`, o quita `final` del método de la superclase si de verdad querías sobrescribirlo.

<!-- en: 2cc5877bd4 -->
### `E0068`: no hay nada que sobrescribir

Un método marcado con `override` no sobrescribe nada: ninguna clase base ni interfaz declara un método con ese nombre (y esa firma).

```onion
class Base {
public:
  def helper(): Int { return 1; }
}
class Sub extends Base {
public:
  override def notInBase(): Int { return 2; }   // E0068: no such method on Base
}
```

Solución: corrige el nombre o la firma para que coincida con el método original, o quita `override` si es un método nuevo.

<!-- en: 739ae71fad -->
### `E0072`: método abstracto con cuerpo

Un método declarado `abstract` también tiene cuerpo. Las dos cosas se contradicen, así que el compilador lo rechaza en vez de descartar el cuerpo en silencio.

```onion
abstract class B {
public:
  abstract def foo(): Int { return 99 }   // E0072: abstract method cannot have a body
}
```

Solución: quita `abstract` para conservar el cuerpo (un método concreto), o quita el cuerpo para dejarlo abstracto. No afecta a los métodos por defecto de una interfaz (con cuerpo y sin la palabra `abstract`).

<!-- en: 125af1186a -->
### `E0040`: no se puede llamar a un método sobre un tipo primitivo

El destino de la llamada tiene tipo `void`. Suele pasar al encadenar una llamada al resultado de otra que no devuelve nada.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    IO::println("a").toString()   // E0040: println returns void
    return 0
  }
}
```

Solución: separa las dos llamadas en instrucciones distintas.

<!-- en: 100a2c6d31 -->
### `E0041`: destino de llamada no válido

Una llamada a un método (o una indexación `[...]`) usa una expresión cuyo tipo no sirve como receptor: por ejemplo, un valor anulable (`T?`) sin desenvolver, o un comodín sin una cota superior concreta.

```onion
class Box {
public:
  def this {}
}
class Test {
public:
  static def main(args: String[]): Int {
    val b: Box? = null;
    val v = b[0];   // E0041: Box? is not a valid method call target
    return 0
  }
}
```

Solución: descarta antes el `null` (`if b != null { ... }`, `b ?: default`, o `b?.method()`/`b?[...]`) para que el receptor tenga un tipo definido y no nulo.

<!-- en: 87d02d73c4 -->
### `E0061`: tipo de componente no admitido por `from re"..."` o una cláusula `shape`

Una cláusula que lee texto y crea un registro encontró un componente de un tipo que no puede leer.

```onion
record Inner(x: Int)
record R(a: String, b: Inner) from re"(\S+) (\S+)"   // E0061: Inner is not a supported component type
```

| Cláusula | Tipos de componente que lee |
|---|---|
| `from re"..."`, `shape name = re"..."`, `shape name = config` | `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`; un enum; un valor de `java.time`; `BigDecimal`, `BigInteger`, `UUID`, `URI`; y `T?` de cualquiera |
| `shape name = json`, `yaml`, `toml` | los mismos; un registro con un shape propio de este tipo; `List[T]` y `Map[String, T]` de todos ellos; y `T?` de cualquiera |

Un componente `T?` ausente es `null`. Esto es E0061 en cualquier cláusula: un `Map` con otras claves, un array, `List[List[S]]`, `List[S?]` y un registro sin shape:

```onion
record Inner(x: Int)                                   // no json shape
record R(a: String, b: Inner) { shape doc = json }     // E0061: shape doc = json cannot read Inner
```

Todos los shapes de un registro leen los mismos componentes. Por eso un registro con un `List[String]` no puede tener además un shape de expresión regular. El mensaje nombra la cláusula que falló.

Solución: usa un tipo de la tabla, o da al registro anidado su propio `shape doc = json`.

<!-- en: 060bb28f85 -->
### `E0062`: tipo de componente no admitido por `derive!`

`derive!(Json)` y `derive!(Yaml)` leen y escriben componentes que son un solo valor: `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, un enum, un valor de `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, y `T?` de cualquiera de ellos.

```onion
record Inner(z: Int)
record Bad(a: String, b: Inner) derive!(Json)   // E0062: Inner cannot be serialized
```

Un componente `T?` lee una clave ausente o un `null` como `null`, y vuelve a escribir `null`. Un valor del tipo equivocado sigue haciendo fallar el registro entero:

```onion
record Person(name: String, nickname: String?) derive!(Json)
Person::fromJson("{\"name\": \"Ko\"}")                 // ok: nickname() is null
Person::fromJson("{\"name\": \"Ko\", \"nickname\": 5}") // null: nickname present as a number
```

Solución: usa un tipo de la lista anterior. Para listas y registros anidados, usa `shape doc = json` en lugar de `derive!`.

<!-- en: 9f1941d6d1 -->
### `E0063`: marcador de `derive!` desconocido

`derive!(...)` nombra un formato que el compilador no implementa. Los marcadores admitidos son `Json` y `Yaml`, por separado o juntos: `derive!(Json, Yaml)`.

```onion
record U(a: String) derive!(Bogus)   // E0063: unknown derive! marker Bogus
```

Solución: usa `derive!(Json)`, `derive!(Yaml)` o `derive!(Json, Yaml)`, o quita la cláusula.

<!-- en: 473176fc53 -->
### `E0086`: componente de registro duplicado

Dos componentes de un registro tienen el mismo nombre.

```onion
record R(a: Int, a: Int)   // E0086: duplicated record component a in R
```

Solución: renombra uno de ellos.

<!-- en: 2378ff4fa3 -->
### `E0073`: un Map no se puede recorrer directamente

`foreach` recorre un array o algo con un `iterator()`; un `Map` no es ninguna de las dos cosas.

```onion
val m = ["a": 1]
foreach k: String in m { println(k) }   // E0073
```

Recorre las entradas con la forma que desestructura, o elige una vista:

```onion
foreach (k, v) in m { println(k + "=" + v) }
foreach k: String in m.keySet() { println(k) }
```

<!-- en: 530349b5f7 -->
### `E0076`: formato de shape desconocido

Una cláusula `shape name = <format>` nombra un formato de documento que el compilador no conoce. Adivinar daría un shape que no lee nada sin avisar, así que es un error que enumera los formatos admitidos.

```onion
record Pt(x: Int, y: Int) {
  shape doc = xml      // E0076: supported formats are json, yaml, toml, config
}
```

Para un patrón en línea, escribe `shape name = re"..."`.

<!-- en: bd1e29e83a -->
## Errores de capacidades

Una declaración `tool` traza un límite con una cláusula `requires { ... }`. El compilador deduce los efectos de todo el cuerpo (también a través de funciones normales) y los compara con la declaración.

<!-- en: 506f57cf61 -->
### `E0077`: la tool realiza un efecto no declarado

El cuerpo realiza un efecto que la cláusula `requires` no cubre. El mensaje nombra el efecto que falta, la función llamada y el lugar de la llamada.

```onion
tool sneaky(src: String, dst: String): void
  requires { read(src) }
{
  Files::writeText(dst, Files::readText(src))   // E0077: performs `write` (writeText)
}
```

Si el efecto lo realiza una función más interna del programa, el mensaje muestra las llamadas que llevan hasta él, por ejemplo `calling app.Report.save -> onion.Files::writeText`.

Solución: añade la capacidad que falta: `requires { read(src), write(dst) }`.

<!-- en: 426bd26ef8 -->
### `E0078`: capacidad declarada que el cuerpo no puede usar

Una capacidad de `requires` no se usa: nada del cuerpo la necesita. Un límite honesto enumera solo lo que de verdad ocurre.

```onion
tool overclaim(src: String): String
  requires { read(src), net }   // E0078: `net` is unused
{
  return Files::readText(src)
}
```

Solución: quita la capacidad que no se usa.

<!-- en: 124a0adf71 -->
### `E0079`: capacidad no válida

Una entrada de `requires` no es una capacidad válida: el nombre del efecto no existe, se dio un parámetro a un efecto que no lo admite, o el argumento no nombra un parámetro de la tool.

```onion
tool t(): Int requires { teleport } { return 0 }
  // E0079: `teleport` is not an effect

tool t2(x: String): Int requires { console(x) } { IO::println(x); return 0 }
  // E0079: `console` does not take a parameter argument

tool t3(src: String): String requires { read(nope) } { return Files::readText(src) }
  // E0079: `nope` does not name a parameter
```

Los efectos son `read write net exec env clock rand console unknown`; solo `read`, `write`, `net` y `exec` admiten un parámetro.

<!-- en: 9d132cf860 -->
## Errores de seguridad frente a null

<!-- en: 9cbdf1d028 -->
### `E0057`: el parámetro de tipo puede ser null

Un parámetro de tipo `[T]` sin cota puede instanciarse con un tipo anulable. Por eso no se puede acceder directamente a sus miembros sin una comprobación de null o una cota no nula.

```onion
class Box[T] {
public:
  def size(x: T): Int = x.toString().length()   // E0057
}
```

Soluciones:
- Usa `?.` / `?:` / `if x != null`.
- Declara una cota no nula: `class Box[T extends Object]`.

<!-- en: 8124d25ebf -->
### `E0070`: valor anulable usado sin comprobar null

Se usó un valor de tipo anulable (`T?`) donde no se permite `null`, sin comprobarlo antes.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String? = "abc"
    return x.length   // E0070: x may be null
  }
}
```

Corrígelo de una de estas formas:

- `?.` o `?[` para acceder de forma segura
- `?:` para dar un valor por defecto
- `!!` para afirmar que no es null
- una comprobación previa: `if x != null { ... }`

El código cubre estos usos de un valor anulable:

| Uso | Ejemplo |
|---|---|
| acceso a un miembro, indexación | `x.length`, `b[i]`, `b[i] = v` |
| un operando | `n + 1`, `-n`, `n++`, `n += 1` |
| una condición o una guarda de `match` | `if flag { }` con un `Boolean?` |
| la colección de un `foreach`, el límite de un rango, el tamaño de un array | `foreach x in xs { }`, `1..n`, `new Int[n]` |
| desestructuración | `val (a, b) = p` |
| el valor de un `match`, salvo que un patrón lo acepte todo | `s match { case "a" => 1 }` |
| `throw`, o un recurso de `try` | `throw e`, `try (val r = res) { }` |
| asignar, inicializar o devolver donde el tipo no es anulable | `val s: String = name` |

`catch e: E?` también es E0070. Una excepción capturada nunca es null, así que quita el `?`.

**Un `var` de nivel superior:** la comprobación de null no sirve si una función o una lambda también asigna la variable. Podría volver a ser `null` después de comprobarla:

```onion
var s: String? = "hi"
def clear(): void { s = null }
if s != null {
  IO::println(s.length)   // E0070
}
```

Cópiala antes a un `val` (`val t = s`) y comprueba `t`.

<!-- en: 3efb4700d6 -->
### `E0081`: un parámetro de la tool no se puede leer de la línea de comandos

La línea de comandos de una `tool` sale de sus parámetros, así que cada uno debe poder leerse de un argumento.

```onion
record P(x: Int)

tool takeRec(p: P): Int requires { console } { IO::println("" + p.x()); return 0 }
// E0081: parameter `p` has type P, which cannot be read from an argument.
//        Supported: String, Int, Long, Double, Float, Boolean, Short, Byte,
//        an enum of the same module, or a List of these.
```

Un `String[]` también es E0081: escribe `List[String]`. Una lista sin valor por defecto toma todos los argumentos que quedan, así que debe ser el último parámetro obligatorio. Con valor por defecto, es una opción que se puede repetir:

```onion
tool greet(names: List[String], titles: List[String] = []) requires { console } {
  foreach n in names { println("Hello, " + (titles + [n]).join(" ")) }
}
// $ onion greet.on ann bob --titles Dr.
```

<!-- en: 0fed4b0d9c -->
### `E0082`: nombre de tool duplicado

Dos `tool` tienen el mismo nombre. Sobrecargar funciones está bien, pero la línea de comandos elige una tool **solo por su nombre**. La segunda nunca se podría invocar, y `--contract` mostraría dos con el mismo nombre sin forma de distinguirlas.

```onion
tool same(a: Int): Int requires { console } { IO::println("A"); return 0 }
tool same(b: String): Int requires { console } { IO::println("B"); return 0 }
// E0082: duplicate tool name `same`.
```

<!-- en: f0f707e8c3 -->
### `E0093`: dos parámetros responden a la misma opción

Un parámetro con opción de un `def main` con CLI automática o de una `tool` se acepta con su propio nombre y en kebab-case (`makeSample` responde a `--makeSample` y a `--make-sample`). Si dos parámetros comparten una forma, uno nunca se podría establecer, así que el segundo se señala al compilar.

```onion
def main(parseURL: Int = 1, parseUrl: Int = 2): void { IO::println(parseURL + parseUrl) }
// E0093: parameters `parseURL` and `parseUrl` of `main` would both answer to the
//        command-line flag `--parse-url`.
```

Renombra uno de ellos. Los parámetros posicionales (los que no tienen valor por defecto) no tienen opción y no se comprueban.

<!-- en: e855469fd9 -->
### `E0094`: la CLI automática no puede leer el tipo de un parámetro de `main`

El tipo de un parámetro del `main` de nivel superior no es un escalar admitido (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`), ni un enum del mismo módulo, ni una `List` de estos. Un `String[]` se acepta como último parámetro.

```onion
def main(name: String, count: Int = 3, opts: Map[String, String] = [:]): Int {
  return 0
}
// E0094: `main` cannot derive a command line: parameter `opts` has type
//        Map[String,String], which cannot be read from an argument.
```

Usa un escalar, o una `List[String]` para recoger los argumentos finales (por ejemplo, `def main(cmd: String, files: List[String])`).

Un parámetro varargs (`files: String...`) también es E0094: escribe `files: String[]`. Una `tool` señala el mismo error como `E0081`.

<!-- en: bc27e069e1 -->
### `E0095` — El parámetro `String[]` o `List` de `main` está mal situado

Un `String[]` o una `List` sin valor por defecto toma todos los argumentos que quedan. Aquí otro parámetro todavía necesita uno, o hay un `String[]` junto a una opción.

```onion
def main(args: String[], flag: Boolean = false): void {
  IO::println("BODY RAN")
}
// E0095: `main` has a String[] or List parameter, `args`, that is not in a
//        supported position.
```

| Parámetro | Dónde puede estar |
|---|---|
| `args: String[]` | solo, o el último tras los parámetros obligatorios |
| `files: List[String]` | el último de los parámetros obligatorios; puede haber opciones a su lado |
| `tags: List[String] = []` | en cualquier lugar: es una opción que se puede repetir |

El ejemplo compila con `args: List[String]`.

<!-- en: b00b3a1a24 -->
## Errores de try/catch

<!-- en: d68ad4965a -->
### `E0083`: cláusula catch inalcanzable

Una cláusula `catch` posterior captura el mismo tipo que una anterior, o un subtipo de él, y nunca se ejecuta: la anterior lo maneja primero.

```onion
try {
  risky()
} catch e: RuntimeException {
  handle(e)
} catch e: IllegalArgumentException {
  // E0083: IllegalArgumentException is a RuntimeException, already caught above
}
```

Pon antes el tipo más específico, o quita la cláusula inalcanzable. Las alternativas de una misma cláusula múltiple (`catch e: A | B`) no se comparan entre sí.

<!-- en: d1efabd4d9 -->
## Errores de métodos de extensión

<!-- en: 33b32a0268 -->
### `E0084`: método de extensión duplicado

Un bloque `extension` tiene dos métodos con el mismo nombre y los mismos tipos de parámetros.

```onion
extension Double {
  def pct(): String = "" + this
  def pct(): String = "" + this   // E0084: duplicated extension method pct() on Double
}
```

Solución: quita o renombra uno. Los métodos con tipos de parámetros distintos son sobrecargas normales.

<!-- en: bfa6cf332b -->
### `E0102`: bloque `extension` duplicado para el mismo tipo receptor

Un archivo tiene dos bloques `extension` para exactamente el mismo tipo receptor.

```onion
extension List[Int] { def foo(): Int = 1 }
extension List[Int] { def bar(): Int = 2 }   // E0102: an extension block for List[int] is already defined
```

Solución: pon los métodos en un solo bloque. `extension List[Int]` y `extension List[String]` son tipos distintos y pueden convivir.

<!-- en: e5ecf3c965 -->
### `E0103`: `foreach (a, b)` sobre elementos que no se pueden descomponer

`foreach (a, b) in xs` recorre las entradas de un `Map` (o de cualquier clase con su propio `entrySet()`). Con cualquier otra cosa descompone cada elemento, igual que `val (a, b) = p`: un registro, un `Map.Entry`, un `List` o un array. Los elementos de otro tipo dan este error.

```onion
record P(x: Int, y: Int)
foreach (x, y) in [new P(1, 2), new P(3, 4)] { println(x + y) }   // 3, 7
foreach (a, b) in [1, 2, 3] { println(a) }                        // E0103: List[Int]
```

Solución: da un nombre al elemento entero.

```onion
foreach a in [1, 2, 3] { println(a) }
```

<!-- en: 4ded780655 -->
### `E0104`: la sobrescritura cambia un tipo de retorno primitivo

Un método, o el método de acceso de un componente de registro, sobrescribe un método heredado con otro tipo de retorno, y uno de los dos tipos es primitivo. En la JVM eso no es una sobrescritura, así que una llamada a través del supertipo ejecutaría el método heredado.

```onion
interface Shape { def area(): JInteger }
record Circle(area: Int) conforms Shape   // E0104: area(): Int cannot override Shape.area(): JInteger
```

Solución: usa el tipo heredado (`area: JInteger`), o renombra el componente o el método.

<!-- en: 1c11eaf1bd -->
### `E0105`: una cláusula de contrato con los contratos desactivados

El programa tiene una cláusula `requires`, `ensures`, `invariant` o `history` y se compiló con `--contracts off`. Un contrato ignorado en silencio engañaría, por eso es un error.

```onion
class Counter {
  var n: Int
public:
  def get(): Int ensures result == n { return n }   // E0105: contracts are off
}
```

Solución: compila con `--contracts check` (el valor por defecto), o quita la cláusula.

<!-- en: fd5bfdefd8 -->
### `E0106`: un contrato que no es puro

Una expresión de contrato llama a algo que hace E/S, escribe en memoria o que el análisis de efectos no puede garantizar. Un contrato dice qué se cumple; no puede cambiar nada. Se puede llamar a un método del programa si es puro.

```onion
import { java.util.* }
class A {
public:
  def f(xs: List[Int]): Int requires xs.add(1) { return 0 }   // E0106: List.add writes to memory
}
```

Solución: llama a un método puro (`xs.size`, `xs.get(0)`), o saca ese trabajo del contrato.

<!-- en: b0cd559f54 -->
### `E0107`: `old(...)` fuera de lugar

`old(e)` es el valor de `e` al entrar en un método. Solo significa eso en un `ensures` o un `history`. En un `requires` o un `invariant` no hay un estado anterior que mirar.

```onion
class A {
  var n: Int
public:
  def f(): void requires old(n) > 0 { }   // E0107
}
```

Solución: usa el valor directamente en un `requires`, o lleva la condición a un `ensures`.

Dentro de una lambda, `old(...)` es E0107 incluso en un `ensures` o un `history`: el valor de entrada se guarda en el marco del método, y una lambda no puede leerlo (puede capturar `result` y los parámetros, pero no `old(...)`). Pasa el valor como argumento:

```onion
def f(): void ensures ((o: Int) -> n >= o).call(old(n)) { n = n + 1 }
```

<!-- en: 88145b496c -->
### `E0108`: un `history` que no es un preorden

Un `history` relaciona dos estados de un objeto. Debe ser reflexivo (`h(a, a)` se cumple) y transitivo, para que comprobar cada llamada por separado compruebe toda la vida del objeto. `n == old(n) + 1` no es ninguna de las dos cosas; `n > old(n)` no es reflexivo.

```onion
class A {
  var n: Int
  history n == old(n) + 1   // E0108
  history n >= old(n)       // ok
}
```

Solución: usa `x >= old(x)`, `x <= old(x)` o `x == old(x)`.

<!-- en: 4d6f2af2be -->
### `E0109`: una escritura que puede romper un `history`

`history n >= old(n)` dice que `n` nunca disminuye. Un método que reduce `n` puede romperlo. También uno que asigna a `n` una constante mientras otro método lo aumenta.

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def inc(): void requires n < 2147483647 { n = n + 1 }
}
class ResettableCounter extends Counter {
public:
  def reset(): void { n = 0 }   // E0109: inc raises n, so n can be above 0
}
```

Solución: quita la escritura, o debilita el history.

- Una escritura dentro de una lambda también cuenta.
- Un history de una subclase obliga también a los métodos que hereda. Sobrescribe ese método, o declara el history en la superclase.
- Cuando el compilador no sabe si una escritura respeta el history, da la advertencia `W0024`.
- Una escritura a través de otro objeto (`o.n = 0`) es `E0110`.

<!-- en: cc05e7944c -->
### `E0110`: un `invariant` o `history` sobre un objeto mutable, o su campo escrito a través de otro objeto

Una cláusula solo puede nombrar campos de tipo primitivo, `String`, enum o registro. Un `List` u otro objeto puede cambiar sin que esta clase se entere.

```onion
class A {
  var items: java.util.List
  invariant items != null   // E0110
}
```

Solución: nombra un campo de uno de esos tipos, o llama a un método puro que lea el objeto.

Un campo que nombra una cláusula solo se puede escribir a través de `this` (`n` o `this.n`):

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def copyFrom(o: Counter): void { o.n = n }                      // E0110
  static def at(k: Int): Counter { val c = new Counter(); c.n = k; return c }   // E0110
}
```

Solución: llama a un método del otro objeto, o fija el valor en un constructor (`def this(k: Int) { n = k }`).

<!-- en: a6a2b36498 -->
### `E0111`: un `invariant` o `history` en una clase con una superclase de Java

Una superclase de Java puede tener métodos que cambien el estado, y el compilador no puede ni demostrarlos ni vigilarlos. Extiende solo `Object` o una clase de Onion.

```onion
class A extends java.util.ArrayList[String] {
  invariant size >= 0   // E0111
}
```

<!-- en: 0df14b9433 -->
### `E0112`: un history que se rompe al ejecutar el código

El solucionador encontró un estado en el que un método rompe un `history`, y ejecutar el código compilado desde ese estado lo confirma. `n = n + 1` con `history n >= old(n)` falla en `n = 2147483647`, donde `n + 1` pasa a ser un número negativo.

Solución: añade un `invariant` o un `requires` que descarte ese estado, o debilita el history. Un contraejemplo que no falla al ejecutarse se queda en la advertencia `W0021`.

<!-- en: f355a3fad5 -->
### `E0113`: un predicado cerrado que es falso

La compilación ejecuta todo `static def` o `def` de nivel superior que devuelve `Boolean` y declara `ensures result`. Debe devolver `true`. Si tiene parámetros, debe hacerlo para cada valor de muestra.

```onion
def sums(): Boolean
  ensures result
  = 1 + 1 == 3   // E0113: false when the build runs it
```

Solución: corrige la expresión, o el código que comprueba.

La compilación no ejecuta un predicado que imprime, hace E/S, llama a algo de efectos desconocidos o tarda más de 10 segundos. En su lugar da la advertencia `W0023`, que indica dónde está el efecto. Cuenta todo lo que la ejecución puede alcanzar: sobrescrituras, inicializadores estáticos y métodos como `toString` que llama la biblioteca.

<!-- en: 6faa6b6a0a -->
### `E0114`: un `Shape` que no hace el viaje de ida y vuelta

Todo `onion.Shape` tiene un contrato: `parse(print(v))` debe ser igual a `v` para cada valor que el shape puede imprimir. La compilación toma muestras del tipo del valor y lo comprueba. Un valor que no vuelve igual es E0114, con el valor y los `--contract-seed` / `--contract-samples` para reproducirlo.

```onion
class FixedWidth conforms Shape[Person] {
public:
  // ... print pads `name` to 10 columns and does not cut it ...
  def printable(v: Person): Boolean =   // states the domain; the default admits every value
    v.name().length() <= 10 && v.name() == v.name().trim()
}
```

Solución: sobrescribe `printable` para decir qué valores puede imprimir el shape, o corrige `print` / `parse`. Un shape con `canPrint() == false` no debe nada. Un tipo del que no se pueden tomar muestras da la advertencia `W0022`, nunca un aprobado silencioso.

<!-- en: 5d6c0701a7 -->
### `E0115`: llamada `super` a un método abstracto

`super.f()` ejecuta el cuerpo de la superclase. Si `f` es abstracto allí, o lo deja sin implementar una clase abstracta que implementa una interfaz, no hay cuerpo que ejecutar. Sin este error, la llamada compilaba y lanzaba `AbstractMethodError`.

```onion
abstract class Base {
public:
  abstract def f(): Int
}
class Child extends Base {
public:
  override def f(): Int = 2
  def g(): Int = super.f()   // E0115
}
```

Solución: llama a la sobrescritura sobre `this` (`f()`), o da un cuerpo al método de la superclase.

<!-- en: 9c1a85e213 -->
### `E0116`: implementaciones por defecto sin relación para un mismo método

Una clase cumple dos interfaces que dan un cuerpo al mismo método, y ninguna extiende a la otra. La JVM no puede elegir, así que antes de este error la llamada compilaba y lanzaba `AbstractMethodError`. Java también rechaza una clase así.

```onion
interface A { def g(): Int = 1 }
interface B { def g(): Int = 2 }
class C conforms A, B {   // E0116
public:
  def this {}
}
```

Solución: sobrescribe el método en la clase (`override def g(): Int = 1`). También lo resuelve un método heredado de una superclase, o una implementación por defecto en una interfaz que extienda a las otras.

<!-- en: ab9821e3d9 -->
## Errores de declaración

<!-- en: f3e4cdb6aa -->
### `E0007`: variable local duplicada

Se declaró dos veces la misma variable local en el mismo ámbito.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x = 1
    val x = 2   // E0007: x is already declared in this scope
    return 0
  }
}
```

Solución: renombra una de las variables, o quita la declaración que sobra.

<!-- en: ca95c1581d -->
### `E0008`: clase duplicada

Dos clases (o interfaces, registros o enums) de nivel superior tienen el mismo nombre.

```onion
class A { public: def this {} }
class A { public: def this {} }   // E0008: A is already declared
```

Solución: renombra o quita una de las declaraciones.

<!-- en: 9ffbc65ab5 -->
### `E0009`: campo duplicado

Una clase declara dos veces el mismo campo.

```onion
class A {
  var x: Int
  var x: Int   // E0009: x is already declared on A
public:
  def this {}
}
```

Solución: quita el campo duplicado, o dale otro nombre.

<!-- en: f23ac022c7 -->
### `E0010`: método duplicado

Una clase tiene dos métodos con el mismo nombre y los mismos tipos de parámetros.

```onion
class Test {
public:
  def m(): Int = 1
  def m(): Int = 2   // E0010: m() is already declared on Test
  static def main(args: String[]): Int { return 0 }
}
```

Solución: renombra uno, o dale otros tipos de parámetros.

Un componente de registro ya tiene un método de acceso, así que un registro no puede definir un método con ese nombre sin parámetros:

```onion
record R(a: Int) {
public:
  def a(): Int = 42   // E0010: component a: Int already generates a(): Int
}
```

Un registro también tiene `equals(Object)`, `hashCode()` y `toString()`. Un método de instancia público o protegido sustituye al generado. Uno privado o `static` es E0010:

```onion
record R(name: String) {
public:
  static def toString(): String = "s"   // E0010: clashes with the generated toString()
}
```

<!-- en: 8c4552d33a -->
### `E0025`: constructor duplicado

Dos constructores de una clase tienen los mismos tipos de parámetros, así que ninguno es una sobrecarga válida del otro.

```onion
class A {
public:
  def this(x: Int) {}
  def this(y: Int) {}   // E0025: this(Int) is already declared on A
}
```

Solución: da a uno de ellos otros tipos de parámetros, o quita el duplicado.

<!-- en: c148f3113b -->
### `E0026`: método generado duplicado

Una cláusula como `shape doc = json` genera un método con su nombre, aquí `doc()`. Ese nombre ya lo usa el método de acceso de un componente u otra cláusula.

```onion
record Point(x: Int, doc: String) {
  shape doc = json   // E0026
}
```

Solución: renombra la cláusula o el componente.

<!-- en: efb4c3767e -->
### `E0029`: parámetro de tipo duplicado

El mismo nombre aparece dos veces en la lista de parámetros de tipo de una clase, interfaz o método.

```onion
class Box[T, T] { public: def this {} }   // E0029: T is already declared
```

Solución: da nombres distintos a los parámetros de tipo.

<!-- en: 662b63bee2 -->
### `E0051`: se requiere el tipo de retorno

Una función de nivel superior o un método de extensión no declara su tipo de retorno, y el compilador no puede deducirlo. Suele pasar porque la función se llama a sí misma y no hay un cuerpo ya tipado del que deducirlo.

```onion
def f(n: Int) = f(n)   // E0051: f needs an explicit return type
def main(): void { }
```

Solución: escribe el tipo de retorno, por ejemplo `def f(n: Int): Int = f(n)`.

<!-- en: f566943dbf -->
### `E0052`: el parámetro de una lambda debe indicar su tipo

Un parámetro de una lambda no tiene anotación de tipo, y el contexto no da al compilador un tipo de función del que deducirlo.

```onion
val f = (x) -> x + 1   // E0052: x's type can't be inferred here
def main(): void { }
```

Solución: anota el parámetro (`(x: Int) -> x + 1`), o usa la lambda donde se conozca su tipo de destino, por ejemplo como argumento de un método con un parámetro de tipo función.

<!-- en: 58e1e5abe8 -->
### `E0053`: alias de tipo cíclico

Dos o más alias `type` se refieren entre sí, y resolver cualquiera de ellos no terminaría nunca.

```onion
type A = B
type B = A   // E0053: A -> B -> A
```

Solución: rompe el ciclo haciendo que al menos un alias apunte a un tipo concreto.

<!-- en: 0d11da177b -->
### `E0054`: alias de tipo duplicado

El mismo alias `type` se declara dos veces en el mismo ámbito.

```onion
type A = java.lang.String
type A = java.lang.Integer   // E0054: A is already declared
```

Solución: renombra o quita una de las declaraciones.

<!-- en: b1e2d4b6dd -->
### `E0055`: la función necesita un cuerpo

Se declaró una función de nivel superior sin cuerpo (ni `{ ... }` ni `= expr`). A diferencia de un método de clase, nunca puede ser abstracta, así que siempre necesita una implementación.

```onion
def f(): Int;   // E0055: f requires a body
def main(): void { }
```

Solución: da un cuerpo a la función.

<!-- en: 7a8cf9c07e -->
### `E0085`: método estático sin cuerpo

Un método `static` no tiene cuerpo. Tampoco puede ser abstracto, porque un método estático nunca se sobrescribe.

```onion
class LineFilter {
public:
  static def main(args: String[]): void
  // E0085: static method main must have a body
}
```

Solución: añade un cuerpo, o quita `static` para declarar un método de instancia abstracto.

<!-- en: 5f469477f0 -->
### `E0120`: declaración de anotación no válida

Una declaración `annotation` pide algo que un archivo de clase no puede guardar: un componente de otro tipo, un valor por defecto que no es un literal de ese tipo, o un nombre desconocido en `on` o `retention`.

```onion
annotation Route(path: Object)            // E0120: a component cannot be an Object
annotation Retry(times: Int = "three")    // E0120: the default is not an Int
```

Solución: usa un primitivo, `String`, `Class`, un enum, una anotación o un array de ellos, y un literal de ese tipo como valor por defecto.

<!-- en: fb56dad59e -->
### `E0096`: método abstracto privado

Un método abstracto (un `def` sin cuerpo) es privado. Lo es todo miembro declarado antes de una sección `public:`/`protected:`, y también todo lo que está bajo `private:`. Un método privado no se puede sobrescribir, así que ninguna subclase podría implementarlo. La JVM rechaza la combinación `ACC_PRIVATE|ACC_ABSTRACT`.

```onion
abstract class Shape {
  abstract def area(): Double
  // E0096: abstract method area cannot be private ...
}
```

Solución: decláralo bajo `public:` o `protected:`.

<!-- en: 6aa09c0bb3 -->
### `E0097`: `instance` duplicada para el mismo (trait, tipo)

Dos declaraciones `instance` dan el mismo trait para el mismo tipo.

```onion
trait Numeric[T] { def zero(): T }
instance Numeric[Integer] { def zero(): Integer = 0 }
instance Numeric[Integer] { def zero(): Integer = 1 }
// E0097: instance Numeric[Integer] is already defined ...
```

Solución: quita una, o únelas. Un primitivo y su envoltorio (`Int` e `Integer`) cuentan como el mismo tipo.

<!-- en: 5ac0e0255f -->
### `E0098`: un enum ADT mezcla parámetros compartidos con casos `case`

Un enum con casos `case` también tiene parámetros propios. En un enum así, cada caso declara sus propios campos.

```onion
enum Mixed(tag: String) {
  case A(x: Int)
  case B
}
// E0098: enum Mixed mixes shared parameters with `case` cases ...
```

Solución: lleva los datos compartidos a los casos, o quita la palabra clave `case` (`enum Mixed(tag: String) { A("a"), B("b") }`).

<!-- en: 4f100b179e -->
### `E0121`: campo o constructor en el cuerpo de un enum `case`

El cuerpo de un enum con casos `case` declara un `val`, un `var` o un `def this`. Un enum así se convierte en una interfaz sealed, que solo contiene métodos. Antes, ese miembro se descartaba sin error.

```onion
enum Shape {
  case Circle(radius: Double)
  case Origin
public:
  static val PI: Double = 3.14
}
// E0121: enum Shape has `case` cases, so its body can declare only methods ...
```

Solución: convierte la constante en un `static def` (`static def pi(): Double = 3.14`), y pon los datos de cada caso en el propio caso.

<!-- en: 60272777b2 -->
### `E0122`: cláusula shape que un enum no puede tener

Un enum con casos `case` puede tener un shape `json`. La clave `type` contiene el nombre del caso. Esto no se puede expresar así:

- otro formato, como `shape doc = yaml` o `shape line = re"..."`
- un enum sin casos `case`
- un enum con parámetros de tipo
- un caso con un campo llamado `type`

```onion
enum Event {
  shape doc = yaml
  case Closed(reason: String)
}
// E0122: enum Event can only have a json shape ...
```

Solución: escribe `shape doc = json`. Para un enum de simples constantes, lee un `String` y usa `Color::valueOf(name)`. Renombra el campo llamado `type`.

<!-- en: 2e83a4d051 -->
### `E0123`: el uso no encaja en la sintaxis

Alguna parte del uso tiene un tipo sintáctico o una forma incorrectos.

```onion
import syntax { timing.* }

val a = "3"s                 // E0123: expected Expr[Int] here, but this is Literal[String]
retry!(3 time) { poll() }    // E0123: expected "times" here, but this is `time`
```

Solución: escribe la forma que muestra el mensaje. Consulta [Macros](../guide/macros.md).

<!-- en: bdc843681e -->
### `E0124`: sintaxis no importada

Un uso como `1s` o `retry!(...)` no tiene una sintaxis importada, o está en el mismo archivo que la define.

```onion
println(1s)
// E0124: `s` is not imported. Add this line after `module`: import syntax { timing.seconds }
```

Solución: añade la línea `import syntax`. Define una sintaxis en un archivo distinto de donde la usas.

<!-- en: 87417a6960 -->
### `E0125`: `import syntax` incorrecto

Un `import syntax` nombra un módulo o una sintaxis que no existe, o dos importaciones dan la misma forma.

```onion
import syntax { timing.*; other.* }

val t = 1s    // E0125: `s` could be timing.seconds or other.sec
```

Solución: importa una de ellas por su nombre. Una importación por nombre gana a `.*`.

<!-- en: d072237a41 -->
### `E0126`: definición de sintaxis que no puede funcionar

El patrón no se puede leer, o la plantilla actuaría sobre el código que rodea al uso.

```onion
module lib

syntax(days) n:Expr[Int] "d" : Int = n                 // E0126: `3d` is already a Double
syntax(now)[T] now!() body:Block[T] : T = { return body }  // E0126: a template cannot use `return`
```

Solución: sigue el mensaje. Las reglas están en [Macros](../guide/macros.md#rules-for-a-definition).

<!-- en: a89eddaeab -->
### `E0127`: uso rechazado por la sintaxis

La definición rechaza este uso con su propio mensaje, escrito con `error("...")`.

```onion
within!(3) { poll() }    // E0127: write 3s or 500ms (from syntax timing.within)
```

Solución: haz lo que dice el mensaje.

<!-- en: ba259976ac -->
### `E0128`: la implementación de un método de interfaz no es pública

Un método que implementa el de una interfaz es `protected` o `internal`. Una llamada a través de la interfaz no podría llegar a él.

```onion
interface Greeter { def greet(): String }
class Impl conforms Greeter {
public:
  def this {}
protected:
  def greet(): String = "hi"   // E0128: greet() implements a method of Greeter, so it must be public
}
```

Solución: lleva el método a una sección `public:`, o quita `internal`. Una clase abstracta puede conservarlo si cada subclase concreta lo sobrescribe con uno público.

<!-- en: 9ba45f8e94 -->
### `E0129`: un `match` usado como valor no tiene caso por defecto

Se usa el resultado de un `match` (se asigna, se devuelve o se pasa), pero no hay un `case _ =>`. Si ningún caso coincide, no habría valor.

```onion
val r: String = v match { case 1 => "a" }   // E0129
```

Solución: añade `case _ => ...`. Un `match` sobre un tipo sealed que enumera todos los casos no lo necesita (si falta alguno, es E0042).

Un patrón de registro que mira dentro de un componente cubre solo los valores que acepta. El mensaje nombra uno que se queda fuera:

```onion
record Flags(a: Boolean, b: Boolean)

val n: Int = flags match {     // E0129: not covered: Flags(false, _)
  case Flags(true, _) => 1
}
```

<!-- en: e463b90a6f -->
### `E0130`: un campo se queda sin valor

Un constructor puede terminar sin dar un valor al campo. Después se leería como `null`, o como `0` en un `val`.

```onion
class User {
  val name: String        // E0130 when a constructor does not set it
  var nickname: String?   // fine: null is a value of String?
  var visits: Int         // fine: starts at 0
public:
  def this(name: String) {
    if name != "" { this.name = name }   // not set when name is ""
  }
}
```

La comprobación cubre cada `val`, y cada `var` cuyo tipo no admite `null`. Un campo `static` necesita su valor en la declaración.

Corrígelo de una de estas formas:

- Da el valor en la declaración: `var name: String = ""`.
- Asigna el campo en todos los caminos de todos los constructores. Un camino que lanza una excepción no cuenta.
- Declara el tipo como `T?` cuando `null` sea de verdad un valor del campo.

<!-- en: fbd5976025 -->
### `E0099`: enum homogéneo con parámetros de tipo

Un enum homogéneo (sin casos `case`) declara parámetros de tipo. Se compila a un `java.lang.Enum`, y la JVM no permite que sea genérico. Solo puede serlo un enum ADT (con casos `case`, que se convierte en una interfaz sealed y registros).

```onion
enum Color[T] { RED, GREEN }
// E0099: enum Color cannot take type parameters ...
```

Solución: quita los parámetros de tipo, o pásalo a un enum ADT (`case`) si cada caso necesita de verdad su propio argumento de tipo.

<!-- en: 1f468a4d41 -->
### `E0100`: alternativas que ligan un nombre en un mismo `case`

Un `case` separa patrones con `|`, y uno de ellos liga un nombre: un patrón de tipo, de desestructuración o de expresión regular, o un simple nombre. Si coincidiera otra alternativa, ese nombre no tendría valor.

```onion
enum Shape { case Circle(radius: Double); case Square(side: Double); case Triangle(base: Double, height: Double) }
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square | t: Triangle => false   // E0100: only Triangle's binding survives
    case _ => false
  }
}
isRound(new Square(2.0))   // would throw: class Square cannot be cast to class Triangle
```

Solución: escribe un `case` para cada una:

```onion
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square => false
    case t: Triangle => false
  }
}
```

Los valores simples (`case 1 | 2 | 3 =>`) no dan problema.

<!-- en: ff76f126c4 -->
### `E0101`: la lambda tiene un número incorrecto de parámetros

El número de parámetros de la lambda no es el del tipo de función esperado. El mensaje da ambos números y el tipo esperado.

```onion
val m = ["a": 1, "b": 2]
m.filter { e -> e.getValue() > 0 }      // E0101: Map's filter takes (key, value)
[1, 2].fold(0) { acc -> acc }           // E0101: fold's function takes (acc, element)
```

Solución: escribe la lambda con los parámetros que toma el tipo de función: `m.filter { k, v -> v > 0 }`, `[1, 2].fold(0) { acc, x -> acc + x }`.

<!-- en: fe5818d017 -->
### `E0069`: un val local necesita un valor inicial

Se declaró un `val` local sin valor inicial (sin `= expr`). A diferencia de un `var`, no se puede asignar más tarde, así que solo se leería el cero por defecto de la JVM: un fallo, no un valor.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String   // E0069: x is never initialized
    IO::println(x)
    return 0
  }
}
```

Solución: dale un valor inicial en la declaración (`val x: String = ...`), o usa `var` si de verdad hay que asignarlo después. No afecta a un campo `val` inicializado en el constructor.

<!-- en: a1d1642401 -->
## Errores de constructores

<!-- en: 99d650a73b -->
### `E0087`: el constructor secundario debe delegar en el primario

La clase tiene un constructor primario: una lista de parámetros, o argumentos en `extends`. Un `def this` de la clase no delega en él. Solo el primario llama a la superclase y guarda los parámetros `val`/`var`.

```onion
class Point(val x: Int, val y: Int) {
public:
  def this(x: Int) { }   // E0087: must delegate — write `: this(x, 0)`
}
```

Solución: añade la delegación: `def this(x: Int) : this(x, 0) { }`.

Se permite un `def this { ... }` sin parámetros. Se ejecuta después de asignar los campos; un segundo es E0087.

<!-- en: f19b908d54 -->
### `E0088`: ciclo de delegación entre constructores

Dos o más constructores delegan unos en otros en un ciclo, y ningún camino llega a uno que llame a la superclase. Al hacer `new` sería un `StackOverflowError`.

```onion
class C {
public:
  def this(a: Int) : this("s") { }   // E0088
  def this(s: String) : this(1) { }
}
```

Solución: haz que un constructor del ciclo no delegue (o, si la clase tiene un primario, que delegue en él).

<!-- en: 37275f48d7 -->
### `E0089`: constructor en el cuerpo de un registro o enum

Un registro o un enum tiene un solo constructor, creado a partir de su lista de componentes o parámetros. Su cuerpo no puede declarar otro.

```onion
record R(a: Int, b: Int) {
public:
  def this(a: Int) { }   // E0089
}
```

Solución: usa un método de fábrica estático (`static def of(a: Int): R = new R(a, 0)`). Para comprobar los componentes de un registro, escribe un único `def this { ... }` sin parámetros ni `return`.

<!-- en: d18f2f6611 -->
### `E0090`: `this` antes de delegar en otro constructor

Los argumentos de `: this(...)` o de `extends B(...)` usan `this` o un campo. En ese momento el objeto todavía no existe.

```onion
class F(val x: Int) {
public:
  var seed: Int = 3
  def this : this(seed) { }   // E0090: `seed` is a field of the not-yet-built object
}
```

Solución: pasa un parámetro o una constante. Una lambda sí puede usar `this` ahí, porque se ejecuta más tarde.

<!-- en: 1c587532f1 -->
## Errores de flujo de control

<!-- en: 8b356543ec -->
### `E0048`: break fuera de un bucle

Hay un `break` (con o sin etiqueta) fuera de cualquier bucle.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    break   // E0048: no enclosing loop
    return 0
  }
}
```

Solución: usa `break` solo dentro de un bucle `while`, `for` o `foreach`.

<!-- en: 2f5b35350f -->
### `E0049`: continue fuera de un bucle

Hay un `continue` (con o sin etiqueta) fuera de cualquier bucle.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    continue   // E0049: no enclosing loop
    return 0
  }
}
```

Solución: usa `continue` solo dentro de un bucle `while`, `for` o `foreach`.

<!-- en: 4ea1d1bd5b -->
### `E0050`: no hay instancia actual en un contexto estático

Se usó `this` dentro de un método `static`, donde no hay una instancia receptora.

```onion
class Test {
public:
  static def s(): Int { return this.hashCode() }   // E0050: s is static
  static def main(args: String[]): Int { return 0 }
}
```

Solución: quita `static`, o pasa la instancia como parámetro.

`super` dentro de un método de `extension` también es E0050, con su propio mensaje: el receptor es `this`, así que llama al método sobre él.

<!-- en: 6545da5cd9 -->
### `E0117`: `self` está retirado

`self` era otra forma de escribir `this`. Está retirado (RFC #2788), así que todo `self` da este error. Se señalan de una vez todos los `self` de un archivo. En código estático, E0117 sustituye a E0050.

```onion
class Counter {
  var n: Int
public:
  def this { self.n = 0 }   // E0117: write this.n
}
```

Solución: escribe `this`. `onion migrate <path>` reescribe todos los `self` de los archivos que indiques, también los que están en `#{...}` dentro de cadenas.

<!-- en: 346985323d -->
### `E0118`: un paso de un bloque do no es un valor de la mónada

En un bloque `do[M]`, el lado derecho de cada `x <- e` y cada instrucción suelta deben ser un valor de `M`. El código es el mismo sea cual sea el tipo del paso (antes, un paso `void` era E0040 y cualquier otro tipo, E0005).

```onion
val r = do[Option] { x <- 42; yield x }   // E0118: 42 is an Int, not an Option
val s = do[Option] { x <- [1, 2]; yield x } // E0118: a List is another monad, not an Option
```

Un paso de otra mónada también es E0118: cada bloque `do` trabaja en una sola mónada.

Solución: envuelve el valor (`x <- Option::some(42)`), o liga un valor normal con `val` fuera del bloque. Pon un efecto secundario en el bloque `yield`: `yield { println(".."); x }`.

<!-- en: c83cdcd676 -->
### `E0119`: `sum` necesita una instancia `Numeric` para el tipo de los elementos

`sum` funciona con listas cuyos elementos tienen una instancia `Numeric`: `Int`, `Long`, `Double`, `Float`, `BigInteger` y `BigDecimal`. Otro tipo (`Short`, `Number`, uno tuyo) es E0119. Antes, el mensaje hablaba de un tipo inexistente llamado `instance`.

```onion
val xs: List[Short] = [1 as Short]
xs.sum()   // E0119: sum needs a Numeric instance for Short
```

Solución: `xs.sumBy { x -> x.doubleValue() }` para un total `Double`, o declara `instance Numeric[Short] { ... }` después de `import { onion.typeclass.Numeric }`.

<!-- en: 4e7aefe4e0 -->
### `E0058`: etiqueta no encontrada

Un `break`/`continue` con etiqueta nombra una que no pertenece a ningún bucle que lo contenga.

```onion
class Test {
public:
  static def main(args: String[]): void {
    foreach i: Int in 0..3 {
      break nosuch   // E0058: no enclosing loop labeled nosuch
    }
  }
}
```

Solución: etiqueta el bucle de destino (`outer: foreach ... { break outer }`), o corrige la ortografía de la etiqueta.

<!-- en: 166a136a77 -->
## Errores de coincidencia de patrones

<!-- en: 53afec7fee -->
### `E0042`: match no exhaustivo

Un `match` sobre un tipo sealed no cubre todos los casos.

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape

shape match {
  case Circle(r) => println("circle")
  // missing Rect case → E0042
}
```

<!-- en: 00f71d3d40 -->
### `E0043`: argumento con nombre desconocido

Una llamada usó `name = value` con un nombre que no coincide con ningún parámetro del método, constructor o función.

```onion
class T {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, nope = 2) }   // E0043: f has no parameter named nope
}
```

Solución: compara la ortografía del nombre con la declaración.

<!-- en: 31235725fc -->
### `E0044`: argumento duplicado

El mismo parámetro recibió dos valores en una llamada, por ejemplo con un argumento con nombre que repite otro ya usado.

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, x = 2) }   // E0044: x is already bound
}
```

Solución: quita el argumento repetido.

<!-- en: eca6d47e80 -->
### `E0045`: argumento posicional después de uno con nombre

Una llamada pone un argumento posicional después de uno con nombre. Desde el primer argumento con nombre, todos los siguientes deben llevarlo; si no, no está claro a qué parámetro corresponde el posicional.

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, 2) }   // E0045: 2 comes after a named argument
}
```

Solución: pon nombre a todos los argumentos restantes, o lleva los posicionales al principio.

<!-- en: 82b28f7ae2 -->
### `E0046`: número incorrecto de nombres al desestructurar

Una declaración `val`/`var (a, b, ...)` (o un patrón anidado) nombra un número de variables distinto del de componentes del registro.

```onion
record Point(x: Int, y: Int)
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b, c) = new Point(1, 2)   // E0046: Point has 2 fields, 3 bindings given
    return 0
  }
}
```

Solución: iguala el número de nombres al de componentes del registro.

<!-- en: cfe613d755 -->
### `E0047`: no es un tipo registro

Se usó `val`/`var (a, b, ...) = expr` con un valor cuyo tipo no es un registro, y no hay componentes que ligar por posición.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b) = "not a record"   // E0047: String is not a record type
    return 0
  }
}
```

Solución: desestructura un registro, o liga el valor entero con un `val`/`var` normal.

<!-- en: 642ae5ef31 -->
### `E0059`: literal de expresión regular no válido

Un literal `re"..."` (suelto, en un `match case` o en una cláusula `from re"..."`) no es una expresión regular correcta. Se valida al compilar, así que un patrón incorrecto no espera a la ejecución para lanzar `PatternSyntaxException`.

```onion
val p = re"(unclosed"   // E0059: invalid regular expression literal
```

Solución: corrige el patrón.

<!-- en: ccfba498e0 -->
### `E0131` — Literal de duración no válido

El texto de un literal `duration"..."` no es una duración.

```onion
val limit = duration"5 minutes"   // E0131
```

Solución: escribe números con las unidades `w`, `d`, `h`, `m`, `s` y `ms`, de mayor a menor: `duration"5m"`, `duration"1h30m"`.

<!-- en: eb89a48646 -->
### `E0060`: los grupos de captura no coinciden con los nombres

Un patrón `case re"..." (b1, b2, ...)` (o una cláusula `record ... from re"..."`) tiene un número de nombres o componentes distinto del de grupos de captura.

```onion
"x" match {
  case re"(\d+)-(\d+)" (a) => a   // E0060: pattern has 2 groups, 1 binding given
  case _ => "no"
}
```

Solución: iguala el número de nombres (o de componentes del registro) al de grupos de captura del patrón.

<!-- en: c5e26879b8 -->
## Errores del analizador sintáctico

Los errores de sintaxis no llevan código `E`; indican el token encontrado y los que se esperaban.

```
Test.on:2:10: Syntax error. Encountered "{", but expecting ";"
```

<!-- en: 4bd6ecef53 -->
## Advertencias

A diferencia de los códigos `E`, los `W` no hacen fallar la compilación por defecto (`--warn error` los convierte en errores). Se pueden silenciar uno a uno con `--Wno` (el nombre de cada código para `--Wno` está en [Herramientas del compilador](../tools/compiler.md#-wno-codes)).

Un código marcado como **(reserved)** (reservado) está declarado y se puede nombrar con `--Wno`, pero ninguna fase del compilador lo emite todavía, así que no puede aparecer en un registro de compilación.

| Código | Significado |
|------|---------|
| `W0001` | variable sin usar |
| `W0002` | importación sin usar (reservado) |
| `W0003` | código inalcanzable |
| `W0004` | función obsoleta (reservado) |
| `W0005` | variable ocultada |
| `W0006` | parámetro sin usar |
| `W0007` | bloque vacío (reservado) |
| `W0008` | conversión redundante (reservado) |
| `W0009` | posible acceso a null (reservado) |
| `W0010` | conversión de tipo innecesaria (reservado) |
| `W0011` | conversión no comprobada: `e as D` donde la comprobación en ejecución no puede verificar los argumentos de tipo de D (`o as List[String]`) o una variable de tipo D (`o as T`). No avisan las conversiones a un supertipo, los argumentos que son todos `Object`, ni las conversiones a un subtipo cuyos argumentos se deducen del origen (`ls as ArrayList[String]`) |
| `W0012` | null asignado a un tipo no anulable |
| `W0013` | sintaxis de interpolación de cadenas sospechosa |
| `W0014` | instrucciones de nivel superior ignoradas porque hay un main definido |
| `W0015` | valor de plataforma envuelto que se convierte implícitamente en un primitivo no nulo |
| `W0016` | hay una anotación `@TailRecursive`, pero no se pudo optimizar el método o su grupo de recursión mutua |
| `W0017` | el `META-INF/onion/effect-table.txt` de un jar de biblioteca está mal formado y se ignoró entero (se indican el jar y la línea) |
| `W0018` | la tabla de efectos de un jar de biblioteca nombra clases que no están en el jar; esas entradas se ignoraron |
| `W0019` | el resultado de un método constructor inmutable (`Http.Request.header`, ...) se descarta como instrucción, así que la llamada no hace nada. Lo mismo ocurre con la copia modificada de un `String`, una `List`, un valor de `java.time` o un `BigDecimal`: `xs.sort()` y `s.trim()` dejan `xs` y `s` como están |
| `W0020` | el nombre y el número de parámetros de un método de `extension` coinciden con los de un miembro existente (propio o heredado); siempre gana el miembro existente, así que el de extensión nunca se llama |
| `W0021` | un método puede romper un `history`: el solucionador encontró un contraejemplo (es una advertencia porque puede depender de un desbordamiento de enteros al que el programa nunca llega) |
| `W0022` | no se comprobó el contrato de un Shape: no se pueden tomar muestras de su tipo de valor |
| `W0023` | la compilación no ejecutó un predicado de contrato: sus efectos van más allá de `mutate` (imprime, hace E/S o llama a algo `unknown`), o no terminó en 10 segundos. También un `Shape` cuya comprobación de ida y vuelta (`E0114`) ejecutaría código con un efecto así, o no terminó a tiempo |
| `W0024` | un método escribe un campo que nombra un `history`, y ninguna comprobación determinó si el history se sigue cumpliendo: el campo no es un `Int`, el solucionador no modela el cuerpo del método, la escritura está en una lambda, la demostración necesita un `invariant` de la clase (al compilar aún no se demuestra ninguno, así que un constructor podría romperlo), o el history no tiene la forma `x >= old(x)`, `x <= old(x)`, `x == old(x)`. Ahí nada garantiza el history |
| `W0025` | una sobrescritura puede romper el contrato que hereda: el solucionador encontró un contraejemplo (es una advertencia porque puede depender de un desbordamiento de enteros al que el programa nunca llega) |
| `W0026` | `--contracts runtime` no hace cumplir una cláusula de contrato en ejecución, y se da el motivo (es una advertencia, para que una cláusula sin vigilar nunca pase en silencio) |
| `W0027` | el contrato de un método se da por bueno, sin verificar (`@Trusted`): no se comprueba su cuerpo y quien lo llama confía en él; se enumera cada uso |
| `W0028` | un método puede romper su `ensures`: el solucionador encontró valores con los que el cuerpo termina con la cláusula falsa |
| `W0030` | un método sin `override` se diferencia de un método concreto heredado solo en un `?` o en el boxing (`dec(k: Int?)` junto a `Base.dec(k: Int)`, o al revés). Es una sobrecarga aparte, y una llamada a través del tipo base ejecuta el método base. Una sobrescritura usa exactamente los tipos de parámetros de la base: añade `override` con ellos (`override def dec(k: Int)`), o renombra el método para mantenerlo aparte |
| `W0031` | una importación con comodín (`import { totally.nonexistent.pkg.* }`) nombra un paquete sin clases en el JDK, en el classpath ni en el código fuente. Revisa la ortografía, o añade el jar al classpath. |
| `W0032` | ya no se emite. Una clase que lee un `val` de nivel superior ahora lo encuentra con su valor, sea cual sea el archivo en que empieza el programa. |
| `W0033` | un tipo de función está escrito como `Function1[A, B]` (o `Function0[R]`, `Function2[A, B, R]`, ...) en la posición de un tipo. Es el mismo tipo que `A -> B`, `() -> R`, `(A, B) -> R`; escribe la forma con flecha. `onion migrate` reescribe todos los casos. No se señala con el nombre completo `onion.Function1[...]` ni en un `import`. |
| `W0034` | `split` de un `String` toma una expresión regular, y se le da un único carácter especial: `path.split(".")` no da ninguna parte, y `split("\|")` corta entre dos letras cualesquiera. Para separar por el propio carácter, escribe `path.split(re"\.")`, que también da una `List`. |

<!-- en: bf2566f419 -->
## Todos los códigos de diagnóstico

Las secciones anteriores explican con ejemplos los códigos que es más probable que encuentres. Esta tabla enumera todos los códigos `E` e `I`, para que siempre puedas buscar el que aparezca en un registro de compilación. Para los códigos `W`, consulta [Advertencias](#warnings).

| Código | Significado |
|------|---------|
| `I0000` | error interno del compilador: un fallo del compilador, no de tu programa |
| `E0000` | se esperaba el tipo …, pero se usó el tipo … |
| `E0001` | el operador … no se puede aplicar al tipo … |
| `E0002` | variable no encontrada |
| `E0003` | clase no encontrada |
| `E0004` | no se encuentra el campo ….… |
| `E0005` | no se encuentra un método aplicable a ….…(…) |
| `E0006` | método ambiguo |
| `E0007` | variable local … definida dos veces |
| `E0008` | clase … definida dos veces |
| `E0009` | campo ….… definido dos veces |
| `E0010` | método ….…(…) definido dos veces |
| `E0011` | variable global … definida dos veces |
| `E0012` | función …(…) definida dos veces |
| `E0013` | el método ….…(…) no es accesible desde la clase … |
| `E0014` | el campo ….… no es accesible desde la clase … |
| `E0015` | la clase … no es accesible desde la clase … |
| `E0016` | las relaciones de herencia que incluyen … forman un ciclo |
| `E0018` | la clase … tiene una herencia no válida: … |
| `E0019` | no se puede llamar al método ….… |
| `E0020` | este método no puede devolver un valor |
| `E0021` | no se encuentra un constructor aplicable a …(…) |
| `E0022` | constructor ambiguo |
| `E0023` | se requiere una interfaz, pero se usó el tipo … |
| `E0025` | constructor …(…) definido dos veces |
| `E0026` | método generado ….…(…) definido dos veces |
| `E0027` | el tipo … no admite boxing |
| `E0028` | se requiere un lugar asignable |
| `E0029` | parámetro de tipo … definido dos veces |
| `E0030` | el tipo … no admite argumentos de tipo |
| `E0031` | el tipo … espera … argumento(s) de tipo, pero se dieron … |
| `E0032` | el argumento de tipo … debe ser un tipo de referencia |
| `E0033` | el método ….… no admite argumentos de tipo |
| `E0034` | el método ….… espera … argumento(s) de tipo, pero se dieron … |
| `E0035` | choque de firmas de la JVM tras el borrado: ….…… |
| `E0036` | no se puede asignar al val … |
| `E0037` | la clase … debe implementar el método abstracto …(…) o declararse abstract |
| `E0038` | no se puede instanciar la clase abstracta … |
| `E0039` | el método …(…) no puede sobrescribir el método final de … |
| `E0040` | no se puede llamar al método … sobre el tipo primitivo … |
| `E0041` | el tipo … no es un destino de llamada válido |
| `E0042` | match no exhaustivo |
| `E0043` | nombre de parámetro desconocido: … |
| `E0044` | argumento duplicado: … |
| `E0045` | no se permite un argumento posicional después de uno con nombre |
| `E0046` | número incorrecto de nombres en el patrón de desestructuración |
| `E0047` | … no es un tipo registro o no existe |
| `E0048` | break solo se permite dentro de un bucle |
| `E0049` | continue solo se permite dentro de un bucle |
| `E0050` | no hay instancia actual en un contexto estático |
| `E0051` | el método … necesita un tipo de retorno |
| `E0052` | el parámetro … de la lambda debe indicar un tipo |
| `E0053` | alias de tipo cíclico: … |
| `E0054` | alias de tipo duplicado: … |
| `E0055` | la función … necesita un cuerpo |
| `E0057` | un valor del parámetro de tipo … puede ser null y no se puede acceder a él directamente |
| `E0058` | ningún bucle que lo contenga define la etiqueta … |
| `E0059` | literal de expresión regular no válido: … |
| `E0060` | el patrón tiene … grupo(s) de captura, pero se dieron … nombre(s) |
| `E0061` | el componente … tiene el tipo …, que no se puede obtener de una cláusula `…` |
| `E0062` | el componente … tiene el tipo …, que derive! no puede serializar |
| `E0063` | marcador de derive! desconocido: `…` |
| `E0066` | no se permite el tipo … sin argumentos; indica los argumentos de tipo (p. ej. |
| `E0067` | el método … puede llegar al final de su cuerpo sin devolver un … |
| `E0068` | el método …(…) lleva override, pero no sobrescribe ningún método de una clase base o interfaz de … |
| `E0069` | el val local … se debe inicializar en su declaración |
| `E0070` | un valor de tipo … puede ser null y no se puede acceder a él directamente |
| `E0071` | … es una variable, no un tipo |
| `E0072` | el método abstracto … no puede tener cuerpo (se ignoraría en silencio) |
| `E0073` | foreach no puede recorrer directamente un Map (…) |
| `E0076` | formato de shape desconocido: `…` |
| `E0077` | la tool `…` realiza `…` aquí (al llamar a …), pero no lo declara |
| `E0078` | la tool `…` declara la capacidad `…`, pero nada en su cuerpo puede usarla |
| `E0079` | la tool `…` tiene una capacidad no válida `…`: … |
| `E0081` | el parámetro de la tool no se puede convertir desde la línea de comandos |
| `E0082` | nombre de tool duplicado: `…` |
| `E0083` | esta cláusula catch para … nunca se alcanza: una anterior para … ya lo maneja |
| `E0084` | método de extensión …(…) duplicado en … |
| `E0085` | el método estático … debe tener un cuerpo |
| `E0086` | componente de registro … duplicado en … |
| `E0087` | la clase … tiene un constructor primario, así que cada `def this` debe delegar en él |
| `E0088` | la delegación de constructores en … nunca llega a uno que llame a la superclase |
| `E0089` | un registro o un enum no puede declarar `def this`: … ya tiene su constructor canónico |
| `E0090` | se usa `this` en los argumentos de delegación de un constructor antes de que exista el objeto de … |
| `E0091` | … es una clase, no una variable |
| `E0092` | no se puede instanciar el tipo primitivo … con `new` |
| `E0093` | los parámetros `…` y `…` de `…` responderían a la misma opción `--…` |
| `E0094` | el parámetro `…` de `main` tiene el tipo …, que no se puede leer de un argumento |
| `E0095` | `main` tiene un parámetro String[] o List, `…`, en una posición no admitida |
| `E0096` | el método abstracto … no puede ser privado |
| `E0097` | la instancia … ya está definida (se permite como máximo una por (trait, tipo)) |
| `E0098` | el enum … mezcla parámetros compartidos con casos `case` |
| `E0099` | el enum … no puede tener parámetros de tipo |
| `E0100` | este `case` combina con `,` más de un patrón de tipo, desestructuración, expresión regular o nombre |
| `E0101` | esta lambda toma … parámetro(s), pero el tipo de función esperado … toma … |
| `E0102` | ya hay un bloque extension para … (une en un bloque los métodos del mismo tipo) |
| `E0103` | `foreach (a, b) in ...` recorre las entradas de un Map o descompone elementos que son registros, entradas, listas o arrays, pero esto es … |
| `E0104` | …(): … no puede sobrescribir ….…(): … (si uno de los tipos de retorno es primitivo, ambos deben ser el mismo) |
| `E0105` | la cláusula `…` es un contrato, y los contratos están desactivados (compila con `--contracts check`) |
| `E0106` | este contrato llama a …, que … (un contrato no puede hacer E/S ni escribir en memoria) |
| `E0107` | `old(...)` solo se permite en un `ensures` o un `history` |
| `E0108` | este `history` no es un preorden: … no es a la vez reflexivo y transitivo |
| `E0109` | esta escritura puede romper el history … de … |
| `E0110` | un `invariant` o `history` nombra un campo que contiene un objeto mutable, o ese campo se escribe a través de otro objeto |
| `E0111` | una clase con un `invariant` o `history` extiende una clase de Java |
| `E0112` | este método rompe el history … cuando se ejecuta desde … |
| `E0113` | el predicado cerrado … es … cuando lo ejecuta la compilación |
| `E0114` | el Shape … rompe su contrato de ida y vuelta |
| `E0115` | `super.…(...)` llama a un método abstracto de … |
| `E0116` | la clase … hereda un …(…) por defecto de cada una de …, y ninguna sobrescribe a las demás |
| `E0117` | `self` está retirado; escribe `this` |
| `E0118` | el lado derecho de `<-` (o una instrucción) en un bloque do debe ser un valor de la mónada, pero este es … |
| `E0119` | `sum` necesita una instancia `Numeric` para el tipo de los elementos: sirven Int, Long, Double, Float, BigInteger y BigDecimal; para otros, escribe `xs.sumBy { x -> x.doubleValue() }` |
| `E0120` | anotación …: destino desconocido, retention desconocida, o un tipo de componente o valor por defecto no permitido |
| `E0121` | el enum … tiene casos `case`, así que su cuerpo solo puede declarar métodos |
| `E0122` | el enum … solo puede tener un shape json |
| `E0123` | aquí se esperaba …, pero esto es …. La forma es: … |
| `E0124` | … no está importada; añade `import syntax { … }` |
| `E0125` | no existe esa sintaxis para importar, o … podría ser … o … |
| `E0126` | definición de sintaxis: el patrón o la plantilla no pueden funcionar |
| `E0127` | el mensaje que una definición de sintaxis da con `error("...")` |
| `E0128` | el método …(…) de … implementa un método de la interfaz …, así que debe ser público |
| `E0129` | este `match` se usa como valor, así que necesita un `case _ =>` |
| `E0130` | el campo … se queda sin valor |
| `E0131` | «…» no es una duración |

<!-- en: 73c9499ed9 -->
## Véase también

- [Especificación del lenguaje](specification.md)
- [Biblioteca estándar](stdlib.md)
