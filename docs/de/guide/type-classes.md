<!-- en: 04553006dd -->
# Typklassen

Typklassen geben Onion *Ad-hoc-Polymorphie*: Sie schränken einen generischen Typ durch die Operationen ein, die er unterstützen muss, und der Compiler liefert bei jedem Aufruf die passende Implementierung. Deklariert werden sie im Stil von Rust-Traits, mit `trait`, `instance` und einer Kontextschranke `[T: Trait]`.

<!-- en: 0115bf3540 -->
## Einen Trait deklarieren

Ein `trait` beschreibt Operationen über einem Typparameter:

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
```

Ein Trait darf Default-Methoden haben, genau wie ein Interface:

```onion
trait Greeter {
  def name(): String
  def greet(): String = "Hi " + name()
}
```

<!-- en: 9f695a7b96 -->
## Instanzen bereitstellen

Eine `instance` implementiert einen Trait für einen konkreten Typ:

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

Es gibt höchstens **eine Instanz je `(trait, type)`** (Kohärenz). Primitive und verpackte Form sind derselbe Typ, also sind `Numeric[Int]` und `Numeric[Integer]` eine einzige Instanz, und beide zu deklarieren ist ein Fehler. Die Regel gilt im ganzen Programm: Eine zweite `instance Numeric[Int]` in einem anderen `module` oder einer anderen Datei ist derselbe Fehler (E0097).

Eine Instanz wird gefunden, wenn sie im Modul des Codes deklariert ist, der sie braucht, im Modul des Traits, im Modul des Typs oder in einer Datei ohne `module`-Zeile.

<!-- en: 2584ee1414 -->
## Eingeschränkte generische Funktionen

Mit `[T: Numeric]` verlangen Sie, dass `T` eine `Numeric`-Instanz hat. Im Rumpf rufen Sie die Methoden des Traits über `Numeric[T]::method(...)` auf:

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

Der Compiler ermittelt bei jedem Aufruf die Instanz für das abgeleitete `T` und übergibt sie für Sie; Sie müssen sie nie erwähnen. Eine eingeschränkte Funktion für einen Typ ohne Instanz aufzurufen ist ein Kompilierfehler und kein Fehlschlag zur Laufzeit.

Eine Kontextschranke lässt sich mit einer oberen Schranke `extends` kombinieren, und mehrere sind möglich: `[T extends Comparable[T]: Numeric]` oder `[T: Numeric, U: Numeric]`.

<!-- en: c16344623f -->
## Direkter Zugriff auf die Instanz eines konkreten Typs

`Trait[ConcreteType]::method(...)` funktioniert direkt, außerhalb jeder generischen Funktion:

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
## Eingeschränkte Funktionen, die andere aufrufen

Eine eingeschränkte Funktion kann eine andere mit demselben abstrakten Typparameter aufrufen; die Instanz wird automatisch weitergereicht:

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
## Das eingebaute `Numeric`

Onion bringt einen Trait mit, `onion.typeclass.Numeric[T]`, mit `zero`, `one`, `plus` und `times`. Importieren Sie ihn, brauchen die folgenden Instanzen keine `instance`-Deklaration:

| Typ | Instanz | Hinweis |
|---|---|---|
| `Int`, `Long` | exakt | ein Überlauf wirft `ArithmeticException` |
| `Double`, `Float` | Gleitkomma | `Float` addiert mit float-Genauigkeit |
| `BigInteger`, `BigDecimal` | beliebige Genauigkeit | `BigDecimal` rundet nie |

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

- Für einen anderen Typ schreiben Sie eine eigene `instance Numeric[Short] { ... }` mit allen vier Methoden.
- Eine zweite Instanz für einen Typ aus der Tabelle, etwa `instance Numeric[Int]`, ist E0097.
- Java-Code erhält eine Instanz über `Numeric.forInt()`, `forLong()`, `forDouble()`, `forFloat()`, `forBigInteger()` oder `forBigDecimal()`.
- `Stats::sum` verwendet es noch nicht (RFC #2760).

<!-- en: 1811f71962 -->
## Eigene Traits

Typklassen sind nicht auf Zahlen beschränkt. Definieren Sie jeden Trait, den Sie brauchen:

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
## Derzeitige Einschränkungen

Die erste Version konzentriert sich auf die häufigen Fälle:

- Traits mit einem einzigen Parameter (`trait C[T]`).
- Kontextschranken an Funktionen und Methoden (`def f[T: C]`); eine Schranke an einer generischen *Klasse* (`class Box[T: C]`) wird geparst, aber noch nicht durchgesetzt.
- Methoden eines Traits werden ausdrücklich über `Trait[T]::method(...)` aufgerufen; die UFCS-Form `value.method(...)` gibt es noch nicht.
- Instanzen gelten für konkrete Typen (`instance Numeric[Integer]`), nicht für parametrisierte (`instance Numeric[List[T]]`).
- `Numeric` ist der einzige eingebaute Trait; ein eingebautes `Eq`/`Ord` gibt es noch nicht.
- Der direkte Zugriff auf einen Trait aus einem anderen Paket, etwa `Numeric[Int]::zero()` beim eingebauten, ist vorerst E0003 (#2962). Rufen Sie ihn stattdessen aus einer eingeschränkten Funktion auf.
