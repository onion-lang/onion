<!-- en: 04553006dd -->
# Type class

Le type class danno a Onion il *polimorfismo ad hoc*: puoi vincolare un generico alle operazioni che un tipo deve supportare, e il compilatore fornisce l'implementazione giusta a ogni chiamata. Si dichiarano nello stile dei trait di Rust, con `trait`, `instance` e un vincolo di contesto `[T: Trait]`.

<!-- en: 0115bf3540 -->
## Dichiarare un trait

Un `trait` descrive operazioni su un parametro di tipo:

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
```

Un trait può avere metodi predefiniti, proprio come un'interfaccia:

```onion
trait Greeter {
  def name(): String
  def greet(): String = "Hi " + name()
}
```

<!-- en: 9f695a7b96 -->
## Fornire istanze

Una `instance` implementa un trait per un tipo concreto:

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

C'è al massimo **un'istanza per `(trait, type)`** (coerenza). La forma primitiva e quella wrapper sono lo stesso tipo, quindi `Numeric[Int]` e `Numeric[Integer]` sono una sola istanza: dichiararle entrambe è un errore. La regola vale per tutto il programma: una seconda `instance Numeric[Int]` in un altro `module` o in un altro file è lo stesso errore (E0097).

Un'istanza viene trovata se è dichiarata nel modulo del codice che ne ha bisogno, in quello del trait, in quello del tipo o in un file senza riga `module`.

<!-- en: 2584ee1414 -->
## Generici vincolati

Scrivi `[T: Numeric]` per richiedere che `T` abbia un'istanza di `Numeric`. Nel corpo, chiama i metodi del trait con `Numeric[T]::method(...)`:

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

A ogni chiamata il compilatore trova l'istanza per il `T` dedotto e la passa al posto tuo: non devi mai nominarla. Chiamare una funzione vincolata con un tipo senza istanza è un errore di compilazione, non durante l'esecuzione.

Puoi combinare un vincolo di contesto con un limite superiore `extends` e usarne più d'uno: `[T extends Comparable[T]: Numeric]` o `[T: Numeric, U: Numeric]`.

<!-- en: c16344623f -->
## Accesso diretto a un'istanza concreta

`Trait[ConcreteType]::method(...)` funziona direttamente, fuori da qualsiasi generico:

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
## Funzioni vincolate che chiamano funzioni vincolate

Una funzione vincolata può chiamarne un'altra con lo stesso parametro di tipo astratto; l'istanza viene inoltrata automaticamente:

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
## `Numeric`, il trait incluso

Onion include un trait, `onion.typeclass.Numeric[T]`, con `zero`, `one`, `plus` e `times`. Importalo, e le istanze qui sotto non richiedono alcuna dichiarazione `instance`:

| Tipo | Istanza | Nota |
|---|---|---|
| `Int`, `Long` | esatto | l'overflow lancia `ArithmeticException` |
| `Double`, `Float` | virgola mobile | `Float` somma con precisione float |
| `BigInteger`, `BigDecimal` | precisione arbitraria | `BigDecimal` non arrotonda mai |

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

- Per un altro tipo, scrivi la tua `instance Numeric[Short] { ... }` con tutti e quattro i metodi.
- Una seconda istanza per un tipo della tabella, come `instance Numeric[Int]`, è E0097.
- Il codice Java ottiene un'istanza da `Numeric.forInt()`, `forLong()`, `forDouble()`, `forFloat()`, `forBigInteger()` o `forBigDecimal()`.
- `Stats::sum` non lo usa ancora (RFC #2760).

<!-- en: 1811f71962 -->
## I tuoi trait

Le type class non si limitano ai numeri: definisci qualsiasi trait ti serva:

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
## Limiti attuali

La prima versione si concentra sui casi comuni:

- Trait con un solo parametro (`trait C[T]`).
- Vincoli di contesto su funzioni e metodi (`def f[T: C]`); un vincolo su una *classe* generica (`class Box[T: C]`) viene riconosciuto ma non ancora applicato.
- I metodi dei trait si chiamano esplicitamente con `Trait[T]::method(...)`; la forma UFCS `value.method(...)` non è ancora disponibile.
- Le istanze sono per tipi concreti (`instance Numeric[Integer]`), non parametrizzati (`instance Numeric[List[T]]`).
- `Numeric` è l'unico trait incluso; non ci sono ancora `Eq`/`Ord`.
- L'accesso diretto a un trait di un altro package, come `Numeric[Int]::zero()` per quello incluso, per ora è E0003 (#2962). Chiamalo invece da una funzione vincolata.
