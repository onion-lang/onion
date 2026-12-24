<!-- en: 04553006dd -->
# Clases de tipos

Las clases de tipos dan a Onion *polimorfismo ad hoc*: puedes restringir un genérico según las operaciones que un tipo debe admitir, y el compilador aporta la implementación adecuada en cada llamada. Se declaran al estilo de los traits de Rust, con `trait`, `instance` y una cota de contexto `[T: Trait]`.

<!-- en: 0115bf3540 -->
## Declarar un trait

Un `trait` describe operaciones sobre un parámetro de tipo:

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
```

Un trait puede tener métodos por defecto, igual que una interfaz:

```onion
trait Greeter {
  def name(): String
  def greet(): String = "Hi " + name()
}
```

<!-- en: 9f695a7b96 -->
## Proporcionar instancias

Una `instance` implementa un trait para un tipo concreto:

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def zero(): Integer = 0
  def plus(a: Integer, b: Integer): Integer = a + b
}
instance Numeric[Long] {
  def zero(): Long = 0L
  def plus(a: Long, b: Long): Long = a + b
}
```

Hay como máximo **una instancia por `(trait, type)`** (coherencia). Las formas primitiva y envuelta son el mismo tipo, así que `Numeric[Int]` y `Numeric[Integer]` son una sola instancia, y declarar ambas es un error. La regla vale para todo el programa: una segunda `instance Numeric[Int]` en otro `module` u otro archivo es el mismo error (E0097).

Una instancia se encuentra cuando está declarada en el módulo del código que la necesita, en el módulo del trait, en el del tipo o en un archivo sin línea `module`.

<!-- en: 2584ee1414 -->
## Genéricos restringidos

Escribe `[T: Numeric]` para exigir que `T` tenga una instancia de `Numeric`. Dentro del cuerpo, llama a los métodos del trait mediante `Numeric[T]::method(...)`:

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def zero(): Integer = 0
  def plus(a: Integer, b: Integer): Integer = a + b
}
instance Numeric[Double] {
  def zero(): Double = 0.0
  def plus(a: Double, b: Double): Double = a + b
}

def sum[T: Numeric](xs: List[T]): T {
  var acc: T = Numeric[T]::zero()
  foreach x: T in xs { acc = Numeric[T]::plus(acc, x) }
  return acc
}

def main(args: String[]): void {
  println(sum([1, 2, 3, 4]))     // => 10
  println(sum([1.5, 2.5, 3.0]))  // => 7.0
}
```

El compilador busca en cada llamada la instancia para el `T` inferido y la pasa por ti; nunca tienes que mencionarla. Llamar a una función restringida con un tipo sin instancia es un error de compilación, no un fallo en ejecución.

Puedes combinar una cota de contexto con una cota superior `extends` y usar varias: `[T extends Comparable[T]: Numeric]` o `[T: Numeric, U: Numeric]`.

<!-- en: c16344623f -->
## Acceso directo a la instancia de un tipo concreto

`Trait[ConcreteType]::method(...)` funciona directamente, fuera de cualquier genérico:

```onion
trait Numeric[T] {
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def plus(a: Integer, b: Integer): Integer = a + b
}

def main(args: String[]): void {
  println(Numeric[Integer]::plus(3, 4))  // => 7
}
```

<!-- en: b35da45612 -->
## Funciones restringidas que llaman a otras

Una función restringida puede llamar a otra con el mismo parámetro de tipo abstracto; la instancia se transmite automáticamente:

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def zero(): Integer = 0
  def plus(a: Integer, b: Integer): Integer = a + b
}

def sum[T: Numeric](xs: List[T]): T {
  var acc: T = Numeric[T]::zero()
  foreach x: T in xs { acc = Numeric[T]::plus(acc, x) }
  return acc
}
def sumTwice[T: Numeric](xs: List[T]): T = Numeric[T]::plus(sum(xs), sum(xs))

def main(args: String[]): void {
  println(sumTwice([1, 2, 3]))  // => 12
}
```

<!-- en: 7fe042adf9 -->
## El `Numeric` incorporado

Onion incluye un trait, `onion.typeclass.Numeric[T]`, con `zero`, `one`, `plus` y `times`. Impórtalo, y las instancias siguientes no necesitan ninguna declaración `instance`:

| Tipo | Instancia | Nota |
|---|---|---|
| `Int`, `Long` | exacta | un desbordamiento lanza `ArithmeticException` |
| `Double`, `Float` | coma flotante | `Float` suma con precisión float |
| `BigInteger`, `BigDecimal` | precisión arbitraria | `BigDecimal` nunca redondea |

```onion
import { onion.typeclass.Numeric }

def total[T: Numeric](xs: List[T]): T {
  var acc = Numeric[T]::zero()
  foreach x in xs { acc = Numeric[T]::plus(acc, x) }
  return acc
}

def main(args: String[]): void {
  println(total([3, 4]))        // => 7, an Int
  println(total([1.5, 2.0]))    // => 3.5
}
```

- Para otro tipo, escribe tu propia `instance Numeric[Short] { ... }` con los cuatro métodos.
- Una segunda instancia para un tipo de la tabla, como `instance Numeric[Int]`, es E0097.
- El código Java obtiene una instancia de `Numeric.forInt()`, `forLong()`, `forDouble()`, `forFloat()`, `forBigInteger()` o `forBigDecimal()`.
- `Stats::sum` todavía no lo usa (RFC #2760).

<!-- en: 1811f71962 -->
## Tus propios traits

Las clases de tipos no se limitan a los números: define cualquier trait que necesites:

```onion
trait Eq[T] {
  def eq(a: T, b: T): Boolean
}
instance Eq[Integer] {
  def eq(a: Integer, b: Integer): Boolean = a == b
}

def allSame[T: Eq](xs: List[T]): Boolean {
  if xs.size() < 2 { return true }
  val head: T = xs.get(0)
  foreach x: T in xs {
    if !Eq[T]::eq(head, x) { return false }
  }
  return true
}

def main(args: String[]): void {
  println(allSame([7, 7, 7]))  // => true
  println(allSame([7, 8, 7]))  // => false
}
```

<!-- en: dfd359a4ec -->
## Limitaciones actuales

La primera versión se centra en los casos comunes:

- Traits con un solo parámetro (`trait C[T]`).
- Cotas de contexto en funciones y métodos (`def f[T: C]`); una cota en una *clase* genérica (`class Box[T: C]`) se analiza, pero todavía no se hace cumplir.
- Los métodos de un trait se llaman explícitamente con `Trait[T]::method(...)`; la forma UFCS `value.method(...)` aún no está disponible.
- Las instancias son para tipos concretos (`instance Numeric[Integer]`), no parametrizados (`instance Numeric[List[T]]`).
- `Numeric` es el único trait incorporado; todavía no hay `Eq`/`Ord` incorporados.
- El acceso directo a un trait de otro paquete, como `Numeric[Int]::zero()` para el incorporado, es E0003 por ahora (#2962). Llámalo desde una función restringida.
