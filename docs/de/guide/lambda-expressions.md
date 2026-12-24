<!-- en: e8ec7d6bd8 -->
# Lambda-Ausdrücke

Mit Lambda-Ausdrücken erzeugen Sie in Onion knapp anonyme Funktionen.

<!-- en: db4ac7975e -->
## Lambda-Syntax

Lambdas schreiben Sie als `(parameters) -> body`, wobei der Rumpf ein Ausdruck oder ein Block ist:

```onion
// Expression body
val double = (x: Int) -> x * 2

// Bare single parameter (type inferred from the expected function type)
val triple: Int -> Int = x -> x * 3

// Multiple parameters
val add = (a: Int, b: Int) -> a + b

// Block body for multiple statements
val greet: () -> String = () -> { println("Hello!"); return "done"; }
```

<!-- en: 495dc7635d -->
### Nachgestellte Lambdas

Ist ein Lambda das letzte Argument eines Aufrufs, kann es dem Aufruf als Block in geschweiften Klammern folgen. Parameter stehen in den Klammern vor `->`, und ein Lambda ohne Parameter braucht gar keinen Pfeil: Der letzte Ausdruck des Blocks ist sein Wert. Das geht bei Instanzaufrufen, statischen und unqualifizierten Aufrufen, mit oder ohne Argumentliste dazwischen:

```onion
list.map { x -> x * 2 }
list.fold(0) { acc, x -> acc + x }
val f: Future[Int] = Future::async { compute() }
val g: Future[Int] = Future::async { -> compute() }   // same, with an explicit arrow
Timing::measure("step") { expensiveOperation() }
```

Parameter mit Vorgabewerten dürfen vor dem Lambda entfallen, und Argumente davor dürfen benannt sein:

```onion
def retry(times: Int, wait: Int = 100, body: () -> Int): Int = body()

retry(3) { 5 }               // retry(3, body = () -> 5)
retry(times = 3) { 5 }
```

Eine Überladung, die die Argumente in der geschriebenen Reihenfolge annimmt, hat Vorrang.

Ein Parameter, der ein Record, ein `Map.Entry`, eine Liste oder ein Array ist, lässt sich an Ort und Stelle zerlegen. Runde Klammern kennzeichnen die Teile, und `_` ignoriert einen:

```onion
val prices = ["tea", "milk"].zip([300, 200])
println(prices.map { (name, yen) -> "#{name}: #{yen}" })       // [tea: 300, milk: 200]
println(prices.fold(0) { total, (_, yen) -> total + yen })     // 500
```

- `{ (a, b) -> ... }` nimmt **einen** Wert aus zwei Teilen. `{ a, b -> ... }` nimmt **zwei** Werte, wie sie die eigenen Methoden einer Map liefern: `ages.filter { name, age -> age > 20 }`.
- Wer die eine Form verwendet, wo die andere nötig ist, erhält E0101 mit einem Hinweis auf die richtige.

An einer Bedingungsposition (Bedingung von `if`, `while` und `do ... while`, Collection von `foreach ... in`, geprüfter Wert von `match`, Kopf von `for`) ist ein bloßes `{` der Anweisungsblock. `if flag { ... }` und `foreach x in xs { ... }` bedeuten also dasselbe wie immer. Nur die Form mit Pfeil ist dort ein Lambda; um in einer Bedingung ein Lambda ohne Pfeil zu übergeben, setzen Sie den Aufruf in runde Klammern:

```onion
if xs.any { x -> x > 0 } { println("positive") }   // arrow form: a lambda
if (once { 1 }) == 1 { println("one") }             // parenthesized: a lambda
if ready { println("go") }                          // block of the if
```

In einer Argumentliste und überall sonst, wo ein Wert erwartet wird, braucht ein Lambda in geschweiften Klammern seinen Pfeil. `{ -> body }` ist dort ein Lambda ohne Parameter, sodass ein Aufruf mit zwei Lambdas für beide diese Form verwenden kann. Ohne Pfeil ist `{ "c" }` ein Block mit dem Wert `"c"` und kein Lambda:

```onion
opt.fold({ -> "none" }, { s -> s.toUpperCase() })
val h: () -> Int = { -> 7 }
twice({ "c" })     // E0005: the argument is the String "c"
```

<!-- en: 3046f6048b -->
## Typableitung

Ist der Ziel-Funktionstyp bekannt, können die Parametertypen entfallen:

```onion
val add: (Int, Int) -> Int = (x, y) -> { return x + y; }
```

Hat das Lambda keinen ausdrücklichen Funktionstyp, wird der Rückgabetyp aus dem Rumpf abgeleitet:

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

Gibt es keinen Ziel-Funktionstyp, müssen die Parametertypen angegeben sein.

Eine Lambda übernimmt ihre Parametertypen auch von den anderen Argumenten, egal an welcher Stelle sie stehen:

```onion
def check[T](test: T -> Boolean, make: () -> T): Boolean = test.call(make.call())
def chain[T, U](x: T, f: T -> U, g: U -> Boolean): Boolean = g.call(f.call(x))

check((n) -> n > 2) { 3 }                  // `make` gives an Int, so `n` is an Int
chain(3, (x) -> "n" + x) { s -> s.length() == 2 }   // `f` gives a String, so `s` is a String
```

Die Argumente werden weiterhin in der geschriebenen Reihenfolge ausgeführt.

<!-- en: 9386a1368a -->
## Lambdas aufrufen

Funktionswerte rufen Sie direkt mit der Syntax für Funktionsaufrufe auf:

```onion
val double = (x: Int) -> x * 2
println(double(21))   // 42
```

Intern ist ein Funktionswert ein Objekt, das `onion.Function0` .. `onion.Function10` implementiert und dessen einzige Methode `call` heißt; `double(21)` wird zu `double.call(21)` kompiliert. Java-Code ruft ihn unter diesem Namen auf.

Jeder Wert, der eine Funktion ist, wird genauso aufgerufen, mit dem `(` in derselben Zeile:

```onion
def adder(n: Int): Int -> Int = x -> x + n
val steps: List[Int -> Int] = [adder(1), adder(10)]

println(adder(1)(2))             // 3
println(steps[1](5))             // 15
println(((x: Int) -> x * x)(7))  // 49
```

Ebenso ein Feld, das eine Funktion enthält. Eine Methode oder Erweiterungsmethode dieses Namens hat Vorrang:

```onion
class Rule(val check: Int -> Boolean) { }

val even = new Rule(n -> n % 2 == 0)
println(even.check(4))           // true
```

<!-- en: dce76680e1 -->
## Funktionstypen

Den Typ eines Lambdas schreiben Sie mit der Pfeilsyntax `(A, B) -> R`. Bei einem einzigen Parameter sind die runden Klammern optional (`A -> R`):

```onion
// Function with 0 parameters
val func0: () -> Int = () -> { return 42; }
val value: Int = func0()

// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }
val doubled: Int = func1(10)

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val sum: Int = func2(3, 7)
```

Ein Funktionstyp darf in runden Klammern stehen. `(Int -> Int)` ist `Int -> Int`, was sich nach `as` besser liest:

```onion
val stored: Object = (x: Int) -> x * 2
val twice = stored as (Int -> Int)
println(twice(21))   // 42
```

<!-- en: bd66163707 -->
### Funktionen mit Rückgabetyp void

Bei Lambdas, die nur Seiteneffekte haben, kann der Rückgabetyp `void` oder `Unit` lauten. Zur Laufzeit wird beides zu `Object`, der Rumpf des Lambdas liefert also `null`:

```onion
def repeat(n: Int, block: () -> Unit): void {
  for var i: Int = 0; i < n; i = i + 1 {
    block()
  }
}

repeat(3, () -> { println("tick") })
```

Den Wert eines solchen Lambdas verwendet niemand, daher brauchen die Zweige eines abschließenden `try`, `if` oder `match` keinen gemeinsamen Typ. Dasselbe gilt für ein Java-Interface, dessen Methode `void` liefert:

```onion
repeat(1) { try { Integer::parseInt("x") } catch e: Exception { println("not a number") } }
```

Wo das Ergebnis verwendet wird, muss weiterhin jeder Zweig einen Wert liefern (`E0000`).

<!-- en: c9a26fadc8 -->
## Eine Funktion oder Methode übergeben

Wo eine Funktion erwartet wird, genügt ihr Name:

```onion
def twice(n: Int): Int = n * 2

println([1, 2].map(twice))        // [2, 4]
val f: Int -> Int = twice
[1, 2].forEach(println)
```

Der Name kann eine Funktion dieser Datei, einer anderen Datei oder einer importierten Bibliothek bezeichnen, eine Methode der Klasse, in der Sie sich befinden, oder eine importierte statische Methode. Eine gleichnamige Variable hat Vorrang.

Für eine Methode einer anderen Klasse schreiben Sie `Type::method`:

```onion
val nums = ["1", "2"].map(Json::parse)       // s -> Json::parse(s)
val names = [" a ", "b "].map(String::trim)  // (s: String) -> s.trim()
["x", "y"].forEach(IO::println)
val larger: (Int, Int) -> Int = Math::max
```

- Eine statische Methode nimmt die Argumente der Funktion. Eine Instanzmethode nimmt zuerst ihren Empfänger.
- Tragen beide Arten von Methoden den Namen, wird die statische gewählt.
- Als Argument eines Aufrufs wird die Überladung mit den wenigsten Parametern verwendet. Für eine andere schreiben Sie ein Lambda.
- Ein statisches Feld oder eine Funktion, die ohne Argumente einen Wert liefert, bleibt dieser Wert.
- `val f = String::trim` ist E0004 und `val f = twice` ist E0002, weil nichts sagt, welcher Funktionstyp gemeint ist.

<!-- en: 8a805bdc18 -->
## Funktionale Interfaces von Java (SAM-Konvertierung)

Lambdas lassen sich in jedes Java-Interface mit einer einzigen abstrakten Methode umwandeln:

```onion
val r: Runnable = () -> println("ran")
new Thread(r).start()

val cmp: Comparator[Integer] = (a, b) -> (b as Int) - (a as Int)
Collections::sort(xs, cmp)

// Argument position works too
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 7d154db864 -->
### Primitive Typargumente

Onion verpackt primitive Typargumente auf der Ebene des generischen Interfaces, daher wird `Comparator[Int]` intern als `Comparator[Integer]` dargestellt. Die Parameter des Lambdas können Sie trotzdem mit ihren primitiven Typen schreiben:

```onion
import { java.util.Comparator }

val cmp: Comparator[Int] = (a: Int, b: Int) -> a - b
Collections::sort(xs, cmp)

// The same lambda can be written directly at argument position.
Collections::sort(xs, (a: Int, b: Int) -> a - b)
```

Der Compiler gleicht die primitiven Parametertypen mit der verpackten Signatur des Interfaces ab und erzeugt die nötige Brückenmethode automatisch. Das geht auch bei primitiven Rückgabetypen:

```onion
import { java.util.function.Supplier }

val s: Supplier[Int] = () -> 42
```

<!-- en: c2cb8346fe -->
## Closures

Lambdas können Variablen aus dem umgebenden Gültigkeitsbereich einfangen:

<!-- en: c509e36649 -->
### Einfache Closure

```onion
val multiplier: Int = 10
val multiply: (Int) -> Int = (x: Int) -> { return x * multiplier; }

println(multiply(5))  // 50
```

<!-- en: 4b554d65fb -->
### Verändernde Closures

Closures können eingefangene Variablen ändern:

```onion
var count: Int = 0
val increment: () -> Int = () -> {
  count = count + 1
  return count;
}

println(increment())  // 1
println(increment())  // 2
println(increment())  // 3
```

<!-- en: 4521bfba4a -->
### Zähler-Fabrik

```onion
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1
    return count;
  };
}

val counter1: () -> Int = makeCounter()
val counter2: () -> Int = makeCounter()

println(counter1())  // 1
println(counter1())  // 2
println(counter2())  // 1
println(counter1())  // 3
```

<!-- en: 3563a451d1 -->
## Funktionen höherer Ordnung

Funktionen, die Lambdas als Parameter annehmen:

<!-- en: 6310b98a8f -->
### Filterfunktion

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def filter(items: List[String], predicate: (String) -> Boolean): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach item: String in items {
    if predicate(item) {
      result << item
    }
  }

  return result
}

val lines: List[String] = [
  "INFO: System started",
  "ERROR: Connection failed",
  "INFO: Processing data",
  "ERROR: Timeout"
]

val isError: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

val errors: List[String] = filter(lines, isError)
foreach error: String in errors {
  println(error)
}
// Output:
// ERROR: Connection failed
// ERROR: Timeout
```

<!-- en: f46926caa9 -->
### Abbildungsfunktion

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def map(items: List[String], transform: (String) -> String): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach item: String in items {
    result << transform(item)
  }

  return result
}

val words: List[String] = ["hello", "world", "onion"]
val toUpper: (String) -> String = (s: String) -> { return s.toUpperCase(); }

val upper: List[String] = map(words, toUpper)
foreach word: String in upper {
  println(word)
}
// Output:
// HELLO
// WORLD
// ONION
```

<!-- en: a80322774b -->
### Reduktionsfunktion

```onion
import { java.util.List; }

def reduce(items: List[Int], operation: (Int, Int) -> Int, initial: Int): Int {
  var accumulator: Int = initial

  foreach item: Int in items {
    accumulator = operation(accumulator, item)
  }

  return accumulator
}

val numbers: List[Int] = [1, 2, 3, 4, 5]
val sum: (Int, Int) -> Int = (acc: Int, n: Int) -> { return acc + n; }

val total: Int = reduce(numbers, sum, 0)
println(total)  // 15
```

<!-- en: f818a3ffba -->
## Praktische Beispiele

<!-- en: 8231e5035b -->
### Zeilen filtern

```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

def filterFile(filename: String, predicate: (String) -> Boolean): void {
  val reader: BufferedReader = new BufferedReader(
    new FileReader(filename)
  )

  var line: String? = null
  while (line = reader.readLine()) != null {
    if predicate(line) {
      println(line)
    }
  }

  reader.close()
}

// Filter lines starting with ERROR
val errorFilter: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

filterFile("logfile.txt", errorFilter)
```

<!-- en: 840ee27c53 -->
### Eigener Comparator zum Sortieren

```onion
import {
  java.util.ArrayList;
  java.util.Collections;
  java.util.Comparator;
}

class LambdaComparator conforms Comparator[Object] {
  val compareFunc: (Object, Object) -> Int

  public:
    def this(func: (Object, Object) -> Int) {
      this.compareFunc = func
    }

    def compare(a: Object, b: Object): Int = compareFunc(a, b)
}

val list: ArrayList[String] = new ArrayList[String]()
list << "banana"
list << "apple"
list << "cherry"

val alphabetical: (Object, Object) -> Int = (a: Object, b: Object) -> {
  val s1: String = (a as String)
  val s2: String = (b as String)
  return s1.compareTo(s2);
}

val comparator: LambdaComparator = new LambdaComparator(alphabetical)
Collections::sort(list, comparator)

foreach item: Object in list {
  println((item as String))
}
// Output:
// apple
// banana
// cherry
```

<!-- en: fa8e633f5d -->
### Ereignisbehandlung

```onion
import {
  javax.swing.JButton;
  java.awt.event.ActionListener;
  java.awt.event.ActionEvent;
}

class LambdaActionListener conforms ActionListener {
  val handler: (ActionEvent) -> Int

  public:
    def this(h: (ActionEvent) -> Int) {
      this.handler = h
    }

    def actionPerformed(event: ActionEvent): void {
      handler(event)
    }
}

val button: JButton = new JButton("Click me")

val onClick: (ActionEvent) -> Int = (event: ActionEvent) -> {
  println("Button was clicked!")
  return 0
}

val listener: LambdaActionListener = new LambdaActionListener(onClick)
button.addActionListener(listener)
```

<!-- en: b570f1fa73 -->
## Empfehlungen für Lambdas

<!-- en: 297e99483a -->
### Lambdas kurz halten

```onion
// Good: Simple, focused lambda
val isEven: (Int) -> Boolean = (n: Int) -> { return n % 2 == 0; }

// Bad: Complex lambda (use named function instead)
val complex: (Int) -> Int = (n: Int) -> {
  val temp: Int = n * 2
  val result: Int = temp + 10
  if result > 100 {
    return result / 2;
  } else {
    return result * 3;
  }
}
```

<!-- en: b37fd52d7f -->
### Aussagekräftige Variablennamen verwenden

```onion
// Good
val filterErrors: (String) -> Boolean = (logLine: String) -> { return logLine.startsWith("ERROR"); }

// Bad
val f: (String) -> Boolean = (x: String) -> { return x.startsWith("ERROR"); }
```

<!-- en: fb012a786b -->
### Seiteneffekte nach Möglichkeit vermeiden

```onion
// Good: Pure function
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

// Less ideal: Side effect
var count: Int = 0
val incrementCounter: () -> Int = () -> {
  count = count + 1  // Modifies external state
  return count
}
```

<!-- en: 8968c2b685 -->
## Nächste Schritte

- [Funktionen](functions.md) - Benannte Funktionen und Methoden
- [Klassen und Objekte](classes-and-objects.md) - Objektorientierte Programmierung
- [Beispiele](../examples/functional.md) - Beispiele zur funktionalen Programmierung
