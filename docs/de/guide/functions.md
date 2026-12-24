<!-- en: 6904097b73 -->
# Funktionen

Mit Funktionen kapseln Sie in Onion wiederverwendbaren Code. Onion kennt benannte Funktionen (Methoden) und anonyme Funktionen (Lambdas).

<!-- en: 9d24e45942 -->
## Funktionen definieren

<!-- en: 2de40987e8 -->
### Einfache Funktion

Funktionen definieren Sie mit dem Schlüsselwort `def`:

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("Alice")
println(message)  // "Hello, Alice!"
```

<!-- en: dcbbbac98e -->
### Funktion mit mehreren Parametern

```onion
def add(a: Int, b: Int): Int = a + b

val sum: Int = add(5, 3)
println(sum)  // 8
```

Eine lange Parameterliste darf umbrochen werden: nach `(`, nach einem `,` und vor `)`.

```onion
def volume(
  width: Int,
  height: Int,
  depth: Int
): Int = width * height * depth

println(volume(2, 3, 4))  // 24
```

<!-- en: 00409adc3c -->
### Funktion ohne Parameter

```onion
def getCurrentTime: String = "#{System::currentTimeMillis()}"

println(getCurrentTime())
```

<!-- en: 27000ce52e -->
### Funktion ohne Rückgabewert

Eine Funktion, die keinen Wert zurückgibt, hat den Rückgabetyp `void`:

```onion
def printMessage(msg: String): void {
  println("Message: " + msg)
}

printMessage("Hello")
```

<!-- en: adf6d2eb25 -->
### Vorgabewerte und benannte Argumente

Parameter können Vorgabewerte haben; beim Aufruf dürfen sie dann entfallen, oder man übergibt Argumente mit Namen (in beliebiger Reihenfolge). Beides geht bei Methoden und Konstruktoren:

```onion
def greet(name: String, greeting: String = "Hello"): String {
  return greeting + ", " + name
}

greet("kota")                  // Hello, kota
greet("kota", "Yo")            // Yo, kota
greet(greeting = "Hi", name = "kota")
```

Ein Vorgabewert wird in der aufgerufenen Methode ausgewertet, jedes Mal, wenn das Argument fehlt. Er darf verwenden:
- die vor ihm deklarierten Parameter: `def range(from: Int, to: Int = from + 10)`
- Felder und Methoden des Empfängers, auch private: `def f(n: Int, m: Int = this.limit)`

Ein Vorgabewert, der den eigenen oder einen späteren Parameter nennt, ist `E0002`.

Der Vorgabewert gehört zu der Methode, die beim Kompilieren für den Aufruf bestimmt wird, nicht zur Klasse des Objekts zur Laufzeit:

```onion
class A {
public:
  def this {}
  def f(n: Int = 5): Int = n
}
class B extends A {
public:
  def this {}
  override def f(n: Int = 9): Int = n * 100
}

val b = new B()
val a: A = b
a.f()   // 500: A's default (5), then B's f
b.f()   // 900: B's default (9)
```

Eine gleichnamige Methode einer Unterklasse ersetzt nie einen geerbten Vorgabewert.

<!-- en: 8d2888d715 -->
### Variable Argumente

Ein letzter Parameter `Type...` sammelt die übrigen Argumente in einem Array; auch ein Array lässt sich direkt übergeben:

```onion
def join(parts: String...): String {
  var r = ""
  foreach p: String in parts { r = r + p }
  return r
}

join("a", "b", "c")   // "abc"
join(existingArray)   // array passes through
```

Ein Lambda an der Stelle eines variablen Arguments wird wie überall in den Elementtyp umgewandelt:

```onion
def runAll(tasks: Runnable...): void {
  foreach t: Runnable in tasks { t.run() }
}

runAll(() -> println("first"), () -> println("second"))
```

<!-- en: 209b493212 -->
### Erweiterungsmethoden

`extension`-Blöcke fügen vorhandenen Typen, auch Java-Klassen, Methoden hinzu; aufgelöst wird statisch an der Aufrufstelle:

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}

println("hello".shout())   // HELLO!
```

Ein Block deklariert seine eigenen Typparameter nach dem Schlüsselwort. Sie gelten im Empfängertyp und in jeder Methode, und der Aufruf leitet sie aus dem Empfänger ab:

```onion
extension[K, V] Map[K, V] {
  def firstKey(): K? {
    foreach e in this.entrySet() { return e.getKey() }
    return null
  }
}

val ages: Map[String, Int] = ["ann": 31]
val name: String? = ages.firstKey()   // K is String
```

- Eine Schranke schreibt man wie bei einer Klasse: `extension[T extends Comparable[T]] List[T]`.
- Eine Methode kann eigene hinzufügen: `def pairWith[U](u: U): Map[T, U]`.
- `extension[T] List[T]` neben `extension List[Int]` macht einen Aufruf auf einer `List[Int]` mehrdeutig (E0006), ebenso neben `extension List`.
- Die Erweiterungen einer Bibliothek kommen mit ihrem Modul: `import { geo.text.* }`. Die Tests eines Projekts sehen die aus `src/` ohne Import, es sei denn, `src/` deklariert ein Modul.

Diese Erweiterungsmethoden gehören zu Onion und brauchen keinen Import. Sie sind in Onion geschrieben (`src/main/onion/onion/prelude/Prelude.on`):

| Aufruf | Ergebnis |
|---|---|
| `(0..<10).step(3)` | `[0, 3, 6, 9]`: jeder n-te Wert eines Bereichs |
| `m.toList` auf einer `Map[K, V]` | `List[Map.Entry[K, V]]`, in der Reihenfolge der Map |
| `arr.toList` auf einem `Int[]`, `Double[]` usw. | `List[Int]`, `List[Double]`, ... |
| `m.mapValues { ... }`, `m.filter { k, v -> ... }` usw. auf einer `Map[K, V]` | siehe [Methoden von Map](../reference/stdlib.md#map-methods) |
| `xs.groupBy { ... }`, `xs.countBy { ... }` auf einer `List[T]` | eine `Map` von jedem Schlüssel zu seinen Elementen oder zu deren Anzahl |
| `a.union(b)`, `a.filter { ... }` usw. auf einem `Set[T]` | siehe [Methoden von Set](../reference/stdlib.md#set-methods) |
| `(1..5).map { ... }`, `it.foldl(0) { acc, x -> ... }` usw. auf einem `Iterable[T]` | siehe [Methoden von Iterable](../reference/stdlib.md#iterable-methods) |

Eine eigene `extension` mit demselben Namen hat Vorrang vor ihnen.

<!-- en: 7473bfa133 -->
## return-Anweisungen

<!-- en: 5500bc572e -->
### Ausdrückliche Rückgabe

Mit `return` verlassen Sie eine Funktion vorzeitig:

```onion
def max(a: Int, b: Int): Int {
  if a > b {
    return a
  }
  return b
}
```

<!-- en: a8303a19c0 -->
### Ausdruck als Rumpf

Für kurze Funktionen eignet sich ein Ausdruck als Rumpf, mit `=`:

```onion
def square(x: Int): Int = x * x
```

<!-- en: 140bbbf7d8 -->
## Lokale Funktionen

Ein `def` in einer Methode oder einem beliebigen Block deklariert eine Funktion, die nur dieser Block sieht:

```onion
def total(xs: List[Int]): Int {
  var sum = 0
  def add(x: Int): void { sum += x }
  def fact(k: Int): Int {
    if k <= 1 { return 1 }
    return k * fact(k - 1)
  }
  foreach x in xs { add(fact(x)) }
  return sum
}
```

- Sie liest und ändert die lokalen Variablen ringsum (oben `sum`).
- Sie kann sich selbst aufrufen. Sichtbar ist sie von ihrer Deklaration bis zum Ende des Blocks.
- Funktionen, die direkt nacheinander deklariert sind, dürfen einander in beliebiger Reihenfolge aufrufen ([Beispiel](#local-functions-that-call-each-other)).
- Im Block verdeckt sie jede gleichnamige Funktion oder Methode. Argumente, die sie nicht annimmt, sind ein Kompilierfehler; die äußere Funktion wird nicht versucht.
- Sie ist ein Funktionswert und lässt sich weitergeben: `val f: (Int) -> Int = fact`.
- Die Klammern sind Pflicht, auch ohne Parameter: `def now(): Long = ...`.
- Ihre letzten Parameter dürfen Standardwerte haben: `def log(text: String, level: Int = 1): void { ... }`. Ein Standardwert wird bei jedem Aufruf berechnet, der ihn weglässt.
- Ihre Argumente werden der Reihe nach angegeben, nicht mit Namen. Sie nimmt weder Varargs noch Typparameter, aber die Typparameter der umgebenden Methode sind sichtbar.
- Ein Selbstaufruf in Rückgabeposition ist wie bei einer Methode [eine Schleife](#tail-recursion): Der Stack wächst nicht.

<!-- en: da65e290b9 -->
### Lokale Funktionen, die einander aufrufen

`sum` ruft `atom` auf, das danach deklariert ist:

```onion
def value(s: String): Int {
  var at = 0
  def sum(): Int {
    var n = atom()
    while at < s.length() && s[at] == '+' { at++; n += atom() }
    return n
  }
  def atom(): Int {
    if s[at] == '(' { at++; val n = sum(); at++; return n }
    at++
    return s[at - 1] - '0'
  }
  return sum()
}

println(value("1+(2+3)+4"))   // 10
```

Das geht mit Funktionen, die direkt nacheinander deklariert sind. Eine andere Anweisung dazwischen, etwa ein `val`, beendet die Gruppe: Eine Funktion darüber sieht keine darunter.

<!-- en: d0b7621d36 -->
## Lambda-Ausdrücke

<!-- en: f7478270b5 -->
### Lambda-Syntax

Anonyme Funktionen haben die Syntax `(params) -> { body }`. Einen Funktionswert ruft man wie jede Funktion auf, mit `f(args)`:

```onion
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

val result: Int = double(5)  // 10
```

Ist der erwartete Funktionstyp bekannt, können die Parametertypen entfallen:

```onion
val double: (Int) -> Int = (x) -> { return x * 2; }
```

Ohne ausdrücklichen Funktionstyp wird der Rückgabetyp abgeleitet:

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

<!-- en: 7fdd9b70b0 -->
### Lambda mit mehreren Parametern

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val sum: Int = add(3, 7)  // 10
```

<!-- en: 334fecef6e -->
### Lambda ohne Parameter

```onion
val sayHello: () -> String = () -> { println("Hello!"); return "done"; }

sayHello()
```

<!-- en: 07680e65a0 -->
### Ein Lambda, das sich selbst aufruft

Ein `val` mit einem Funktionstyp darf im Lambda seinen eigenen Namen verwenden:

```onion
val fact: (Int) -> Int = n -> if n <= 1 { 1 } else { n * fact(n - 1) }

println(fact(5))  // 120
```

Der Typ ist Pflicht. Ist bereits eine Funktion namens `fact` erreichbar, geht der Aufruf an diese.

<!-- en: 176abfa0c9 -->
## Closures

Lambdas können Variablen aus dem umgebenden Gültigkeitsbereich einfangen:

```onion
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1
    return count;
  };
}

val counter: () -> Int = makeCounter()
println(counter())  // 1
println(counter())  // 2
println(counter())  // 3
```

<!-- en: ff8688f098 -->
### Schleifenvariablen einfangen

```onion
var i: Int = 0
val filter: (String) -> String = (line: String) -> {
  i = i + 1
  return line + " (line " + i + ")";
}

println(filter("First"))   // "First (line 1)"
println(filter("Second"))  // "Second (line 2)"
```

<!-- en: 57dfc6c85f -->
## Funktionstypen

Sie können die Interfaces `Function0` bis `Function10` verwenden oder die Pfeilschreibweise `(A, B) -> R` (bei nur einem Parameter sind die Klammern freiwillig: `A -> R`):

```onion
// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

// Function with no parameters
val func0: () -> Int = () -> { return 42; }
```

Die Zahl gibt die Anzahl der Parameter an:
- `Function0` - Kein Parameter
- `Function1` - Ein Parameter
- `Function2` - Zwei Parameter
- ... bis `Function10` - Zehn Parameter

<!-- en: 4438d4847c -->
## Funktionen höherer Ordnung

Funktionen, die andere Funktionen annehmen oder zurückgeben:

```onion
def applyTwice(f: (Int) -> Int, value: Int): Int {
  val temp: Int = f(value)
  return f(temp)
}

val increment: (Int) -> Int = (x: Int) -> { return x + 1; }
val result: Int = applyTwice(increment, 5)  // 7
```

<!-- en: 073e300c63 -->
## Rekursive Funktionen

Funktionen können sich selbst aufrufen:

```onion
def factorial(n: Int): Int {
  if n <= 1 {
    return 1
  }
  return n * factorial(n - 1)
}

println(factorial(5))  // 120
```

<!-- en: b5735f3c4d -->
### Endrekursion

**Optimierung von Endaufrufen:** Onion wandelt endrekursive Funktionen automatisch in Schleifen um. So läuft der Stack auch bei tiefer Rekursion nicht über.

Mit `--verbose` protokolliert der Compiler, welche Methoden als Endrekursion optimiert werden.

Endrekursive Funktionen bewältigen große Rekursionstiefen ohne Stapelüberlauf:

```onion
// Tail-recursive factorial with accumulator
def factorialTail(n: Int, acc: Int): Int {
  if (n <= 1) {
    return acc
  }
  return factorialTail(n - 1, n * acc)  // Tail call - optimized to loop
}

def factorial(n: Int): Int {
  return factorialTail(n, 1)
}

println(factorial(5))     // 120
println(factorial(1000))  // Works without stack overflow!
```

**Was ist Endrekursion?** Ein rekursiver Aufruf steht in „Endposition“, wenn er die letzte Operation vor der Rückkehr ist. Der Compiler erkennt dieses Muster und macht aus der Rekursion eine effiziente Schleife.

**Vorteile:**
- Kein `StackOverflowError` bei tiefer Rekursion
- Gleichbleibender Stack-Verbrauch
- Leistung wie bei einer Schleife

**Einschränkungen:**
- Direkte Selbstrekursion wird automatisch optimiert; wechselseitige Rekursion (mehrere Methoden rufen einander in Endposition auf) wird *nicht* automatisch erkannt
- Der rekursive Aufruf muss in Rückgabeposition stehen (keine Operation nach dem Aufruf)
- Auch eine [lokale Funktion](#local-functions) wird optimiert, ebenso ein [Lambda, das sich selbst aufruft](#lambda-that-calls-itself)

<!-- en: 4bd7b91da8 -->
### Wechselseitige Rekursion

Zwei Methoden, die einander in Endposition aufrufen, findet die automatische Erkennung nicht: Jeder Aufruf gilt einer *anderen* Methode und sieht daher nie aus wie „eine Methode, die sich selbst aufruft“. Kennzeichnen Sie jede Methode der Gruppe mit `@TailRecursive`, um die Optimierung einzuschalten; der Compiler fasst sie statt zu einer Schleife zu einer einzigen Methode mit Zustandsautomat zusammen:

```onion
class Parity {
private:
  @TailRecursive
  def isEven(n: Int): Boolean {
    if n == 0 { return true }
    return isOdd(n - 1)
  }

  @TailRecursive
  def isOdd(n: Int): Boolean {
    if n == 0 { return false }
    return isEven(n - 1)
  }
public:
  def check(n: Int): Boolean = isEven(n)
}

println(new Parity().check(100000))  // true, no stack overflow
```

Optimiert wird die Gruppe nur, wenn alle Mitglieder `private` sind, denselben Rückgabetyp und dieselben Parametertypen haben und jeder Endaufruf innerhalb der Gruppe einem anderen Mitglied gilt. Eine gekennzeichnete Gruppe, die das nicht erfüllt, ist kein Fehler: Die Annotation bleibt nur wirkungslos, und der Compiler meldet das beim Kompilieren mit der Warnung `W0016`, statt dass es erst als `StackOverflowError` auffällt. Alle Bedingungen stehen unter [Optimierung von Endaufrufen](../compiler/tail-call-optimization.md#mutual-recursion-with-tailrecursive).

<!-- en: d80357b363 -->
## Methoden überladen

Klassen können mehrere Methoden mit demselben Namen, aber verschiedenen Parametertypen haben:

```onion
class Calculator {
  public:
    def add(a: Int, b: Int): Int = a + b

    def add(a: Double, b: Double): Double = a + b

    def add(a: String, b: String): String = a + b
}

val calc: Calculator = new Calculator
println(calc.add(5, 3))           // 8
println(calc.add(2.5, 3.7))       // 6.2
println(calc.add("Hello", "!"))   // "Hello!"
```

<!-- en: 7fe1b3439e -->
## Statische Methoden

Methoden können statisch sein, also zur Klasse statt zur Instanz gehören:

```onion
class MathUtils {
  public:
    static def square(x: Int): Int = x * x

    static def cube(x: Int): Int = x * x * x
}

// Call static methods with ::
println(MathUtils::square(5))  // 25
println(MathUtils::cube(3))    // 27
```

<!-- en: 24c1feb7d8 -->
## Beispiele für Funktionen

<!-- en: 542dbb6421 -->
### Filterfunktion

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def filterLines(lines: List[String], predicate: (String) -> Boolean): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach line: String in lines {
    if predicate(line) {
      result << line
    }
  }

  return result
}

val startsWithError: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

val lines: List[String] = ["INFO: OK", "ERROR: Failed", "ERROR: Timeout"]
val errors: List[String] = filterLines(lines, startsWithError)
```

<!-- en: 569c06a01e -->
### Abbildungsfunktion

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def mapLines(lines: List[String], transform: (String) -> String): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach line: String in lines {
    result << transform(line)
  }

  return result
}

val toUpper: (String) -> String = (s: String) -> { return s.toUpperCase(); }

val lines: List[String] = ["hello", "world"]
val upper: List[String] = mapLines(lines, toUpper)
```

<!-- en: 0f443fd6dc -->
## Bewährte Vorgehensweisen

<!-- en: 4cdee96386 -->
### Eine Aufgabe pro Funktion

Jede Funktion sollte eine Sache gut machen:

```onion
// Good: Each function has a single purpose
def readFile(path: String): String { ... }
def parseData(content: String): Data { ... }
def validateData(data: Data): Boolean { ... }

// Bad: Function does too much
def processFile(path: String): Boolean {
  // Reads, parses, validates, and saves
  ...
}
```

<!-- en: 44f668c5d2 -->
### Aussagekräftige Namen

Verwenden Sie klare, aussagekräftige Funktionsnamen:

```onion
// Good
def calculateTotalPrice(items: Item[]): Double { ... }
def isValidEmail(email: String): Boolean { ... }

// Bad
def calc(arr: Item[]): Double { ... }
def check(s: String): Boolean { ... }
```

<!-- en: 65833d821b -->
### Funktionen kurz halten

Eine Funktion sollte möglichst auf einen Bildschirm passen:

```onion
def processOrder(order: Order): Boolean {
  if !validateOrder(order) {
    return false
  }

  if !chargePayment(order) {
    return false
  }

  if !shipOrder(order) {
    return false
  }

  true
}
```

<!-- en: ba2a621d7a -->
## Nächste Schritte

- [Klassen und Objekte](classes-and-objects.md) - Methoden in Klassen
- [Lambda-Ausdrücke](lambda-expressions.md) - Lambdas im Detail
- [Beispiele](../examples/functional.md) - Beispiele zur funktionalen Programmierung
