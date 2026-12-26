<!-- en: 91544410c9 -->
# Kontrollfluss

Onion bietet verschiedene Kontrollstrukturen für Bedingungen, Schleifen und Pattern Matching.

<!-- en: f00e805083 -->
## Bedingte Anweisungen

<!-- en: 4fad95e061 -->
### Kontrollstrukturen als Ausdrücke

Kontrollstrukturen sind Ausdrücke. Ein Block hat den Wert seines letzten Ausdrucks, und `return`/`throw`/`break`/`continue` haben den Bottom-Typ (sie liefern nie einen Wert). Schleifen haben den Wert `void`.

```onion
val label: String = if age >= 18 { "Adult" } else { "Minor" }

val word: String = {
  val base = "a"
  base + "!"
}
```

<!-- en: 4f3f76b076 -->
### if-else

Einfache bedingte Ausführung:

```onion
val age: Int = 18

if age >= 18 {
  println("Adult")
} else {
  println("Minor")
}
```

<!-- en: 6ebcea8014 -->
### if-else if-else

Mehrere Bedingungen:

```onion
val score: Int = 85

if score >= 90 {
  println("Grade: A")
} else if score >= 80 {
  println("Grade: B")
} else if score >= 70 {
  println("Grade: C")
} else if score >= 60 {
  println("Grade: D")
} else {
  println("Grade: F")
}
```

<!-- en: f8ea4708df -->
### Zuweisung in Bedingungen

Zuweisen und Prüfen geht in einem Ausdruck:

```onion
import {
  java.io.BufferedReader;
  java.io.InputStreamReader;
}

val reader: BufferedReader = new BufferedReader(
  new InputStreamReader(System::in)
)

var line: String? = null
while (line = reader.readLine()) != null {
  println("Read: " + line)
}
```

<!-- en: 98a40227ba -->
## Schleifen

<!-- en: 5247c5dcb1 -->
### while-Schleife

Läuft, solange eine Bedingung wahr ist:

```onion
var count: Int = 0
while count < 5 {
  println("Count: " + count)
  count = count + 1
}
```

Ausgabe:
```
Count: 0
Count: 1
Count: 2
Count: 3
Count: 4
```

<!-- en: 72fb5a5fe9 -->
### for-Schleife

Die klassische for-Schleife im Stil von C:

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println(i)
}
```

Syntax: `for init; condition; update { body }`

<!-- en: d4e41addba -->
### do-while-Schleife

Führt den Rumpf mindestens einmal aus und prüft die Bedingung danach. `continue` springt zur Prüfung, `break` verlässt die Schleife:

```onion
var i = 0
do {
  i = i + 1
} while i < 3
```

<!-- en: aa9b70dd48 -->
### foreach-Schleife

Durchläuft eine Liste, ein Array, die Zeichen eines Strings oder alles, was einen `iterator()` hat:

```onion
val fruits = ["apple", "banana", "cherry"]

foreach fruit: String in fruits {
  println("Fruit: " + fruit)
}
```

Mit Collections:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"

foreach item: Object in list {
  println((item as String))
}
```

Bereiche werden durchlaufen, ohne ein Array anzulegen (`a..b` schließt das Ende ein, `a..<b` schließt es aus), und Maps zerfallen in Schlüssel-Wert-Paare:

```onion
foreach i: Int in 0..<5 { println("" + i) }     // 0 1 2 3 4

val ages = ["alice": 30, "bob": 25]
foreach (name, age) in ages {
  println(name + " is " + age)
}
```

Auch Datumswerte, `Long` und Zeichen haben Bereiche, und `in` fragt, ob ein Wert darin liegt:

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 2026-01-31, 2026-02-01
foreach c in 'a'..'e' { print(c) }                       // abcde
println(0.5 in 0.0..<1.0)                                // true
```

Auch andere Elemente werden zerlegt, wenn sie Records, Map-Einträge, Listen oder Arrays sind:

```onion
record Point(x: Int, y: Int, z: Int)
foreach (x, y, z) in [new Point(1, 2, 3)] { println(x + y + z) }   // 6
foreach (key, value) in ["a=1", "b=2"].map { s -> s.split("=") } { println(key) }
```

<!-- en: 7de67cf867 -->
## Pattern Matching

<!-- en: 788164a69b -->
### match

Pattern Matching im Stil von switch, mit mehreren Werten je Fall:

```onion
val day: Int = 3

day match {
  case 1 =>
    println("Monday")
  case 2 =>
    println("Tuesday")
  case 3 =>
    println("Wednesday")
  case 4 =>
    println("Thursday")
  case 5 =>
    println("Friday")
  case 6 | 7 =>
    println("Weekend")
  case _ =>
    println("Invalid day")
}
```

`match` kann auch einen Wert liefern:

```onion
val grade: String = score match {
  case 90..100 =>
    "A"
  case 80..<90 =>
    "B"
  case _ =>
    "F"
}
```

<!-- en: 3c7bb213c3 -->
### Bereiche

`case 90..100 =>` nimmt jeden Wert zwischen den Grenzen, beide eingeschlossen. `80..<90` lässt das Ende aus.

```onion
def kind(c: Char): String = c match {
  case 'a'..'z' | 'A'..'Z' => "letter"
  case '0'..'9' => "digit"
  case _ => "other"
}

def level(load: Double): String = load match {
  case 0.0..<0.5 => "low"
  case 0.5..<0.9 => "busy"
  case _ => "full"
}
```

- Die Grenzen werden wie mit `<=` und `<` verglichen, daher geht auch ein `String` oder ein `LocalDate`: `case start..end =>`.
- `null` liegt in keinem Bereich.
- Bereiche decken keinen Typ vollständig ab, daher braucht ein `match`, das als Wert dient, weiterhin `case _ =>`.

<!-- en: 9b7f23766e -->
### Werte, die null sein können

`case null =>` nimmt das null eines `T?`. Die übrigen Fälle müssen den Rest abdecken, wie bei einem `T`:

```onion
def label(n: Int?): String = n match {
  case null => "none"
  case 0 => "zero"
  case k => "#{k + 1}"      // k is an Int here, not an Int?
}

def show(p: Pair[Int, String]?): String = p match {
  case null => "none"
  case Pair(id, name) => "#{id}: #{name.trim()}"
}
```

Ohne `case null =>` und ohne `case _ =>` ist ein `match` auf einem `T?` ein E0070.

<!-- en: 2ed8f76c66 -->
### Mehrere Werte je Fall

Fassen Sie mehrere Werte in einem Fall zusammen:

```onion
val num: Int = (Math::random() * 10) as Int

num match {
  case 0 | 1 | 2 | 3 =>
    println("Low")
  case 4 | 5 | 6 =>
    println("Medium")
  case 7 | 8 | 9 =>
    println("High")
  case _ =>
    println("Other")
}
```

<!-- en: 0189587d1d -->
### match mit Ausdrücken

```onion
val score: Int = 85
var grade: String? = null

score match {
  case 90..100 =>
    grade = "A"
  case 80..<90 =>
    grade = "B"
  case 70..<80 =>
    grade = "C"
  case _ =>
    grade = "F"
}

println("Grade: " + grade)
```

<!-- en: d85e2e5ab3 -->
### Typmuster, Zerlegung und Guards

`match` prüft auch Typen und den Aufbau von Records. Ein Typmuster führt einen neuen Namen ein, der in seinem Zweig den engeren Typ hat:

```onion
o match {
  case s: String => println("string of length " + s.length())
  case i: Integer => println("int " + i)
  case _ => println("something else")
}
```

Records werden nach Position zerlegt (`_` übergeht eine Komponente), und `if` fügt jedem Muster einen Guard hinzu:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape

val shape: Shape = new Circle(12)
shape match {
  case Circle(r) if r > 10 => println("big circle")
  case Circle(r) => println("circle " + r)
  case Rect(w, _) => println("rect of width " + w)
}
```

Muster lassen sich verschachteln, auch Typmuster. So kann man den Typ einer Komponente an Ort und Stelle einengen und sie mit dem engeren Typ verwenden:

```onion
sealed interface E {}
record Num(v: Int) conforms E
record Add(l: E, r: E) conforms E
record Wrap(x: Object)

e match {
  case Add(l, n: Num) => println("added " + n.v())  // n is a Num here
  case Add(l, r) => println("added something else")
  case n: Num => println("just " + n.v())
}

// Works for a component whose declared type is not a record, which a
// nested constructor pattern cannot express:
w match {
  case Wrap(s: String) => println(s.toUpperCase())
  case Wrap(o) => println("not a string")
}
```

Eine Komponente kann auch ein Wert sein, der mit `==` verglichen wird: ein Literal, `null`, `Color::RED` oder ein Ausdruck wie `limit + 1`:

```onion
sealed interface Expr {}
record Lit(n: Int) conforms Expr
record Bin(op: String, l: Expr, r: Expr) conforms Expr

def eval(e: Expr): Int = e match {
  case Lit(n) => n
  case Bin("+", l, r) => eval(l) + eval(r)
  case Bin("*", l, r) => eval(l) * eval(r)
  case Bin(op, _, _) => throw new Exception("unknown operator: " + op)
}
```

- Ein solcher Fall deckt seinen Record nicht ab: Ohne den letzten `case` ist dieses `match` E0042.
- Fälle können einen Record gemeinsam abdecken: `F(true, _)`, `F(false, true)` und `F(false, false)` brauchen kein `case _`.
- Ein Name allein bindet immer eine Variable. Schreiben Sie Konstanten daher mit ihrer Klasse: `Color::RED`.

Ist der Typ des geprüften Werts ein `sealed` Interface, prüft der Compiler die Vollständigkeit (E0042) und nennt die fehlenden Untertypen. Sind alle Fälle behandelt, ist `case _` unnötig.

<!-- en: 472410891e -->
### Verschachtelte Java-Typen

Ein Typmuster kann eine verschachtelte Java-Klasse mit Punkten benennen, so wie im Java-Quelltext: `Result.Ok`, `onion.Result.Ok`, `Map.Entry`. So unterscheidet man auch die Fälle der Summentypen aus der Standardbibliothek: `onion.Result` (`Ok`/`Err`), `onion.Outcome` (`Ok`/`Bad`) und `onion.Option` (`Some`/`None`):

```onion
def describe(r: Result[Int, String]): String = r match {
  case o: Result.Ok => "ok " + (o.value() + 1)    // o: Result.Ok[Int, String]
  case e: Result.Err => "failed: " + e.error()
}
```

Die Variable erhält die Typargumente des geprüften Werts zurück, wie bei einem `enum` in Onion. `o.value()` ist also ein `Int` und `e.error()` ein `String`. Die drei sind `sealed` Java-Interfaces, und die Prüfung liest auch die `permits`-Liste einer Java-Klasse: Ohne das `Result.Err` oben ist das match E0042; stehen beide Fälle da, ist kein `case _` nötig. Dasselbe gilt für eine sealed-Hierarchie in Ihrem eigenen jar.

Eine verschachtelte Klasse lässt sich auch mit ihrem Punktnamen importieren, mit oder ohne Alias, und danach mit dem einfachen Namen verwenden:

```onion
import {
  onion.Result.Ok
  onion.Result.Err as Failed
}
```

Ein Name mit Punkten wird wie in Java gelesen: Der längste Anfang, der eine Klasse auf oberster Ebene benennt, gewinnt; der Rest sind Klassen darin. `a.b.C.D` ist also zuerst `D` in der Klasse `a.b.C` und erst dann `C.D` in der Klasse `a.b`. Ein unbekanntes Mitglied (`Result.Okk`) ist E0003, mit einem Vorschlag aus den Mitgliedern der äußeren Klasse (`did you mean: Result.Ok`).

Zerlegen lässt sich jeder Record, auch einer aus einer kompilierten Bibliothek, geschrieben mit seinem Punktnamen: `case Result.Ok(v) => v`.

<!-- en: 93dbef94cc -->
### Muster mit regulären Ausdrücken

Ein Regex-Literal ist ein vollwertiges Muster: `case re"..." (g1, g2)` vergleicht einen `String` mit einem **verankerten** regulären Ausdruck (der ganze String muss passen) und bindet die Gruppen an lokale `String`-Variablen. Guards können diese Gruppen verwenden:

```onion
request match {
  case re"GET (\S+) HTTP/(\S+)" (path, ver) => handleGet(path, ver)
  case re"POST (\S+)" (path) => handlePost(path)
  case re"(\d+)-(\d+)" (lo, hi) if Integer::parseInt(lo) < 20 => low(lo, hi)
  case re"PING" => pong()   // exact-match test
  case _ => bad()
}
```

Weil das Muster ein Literal ist, wird es beim Kompilieren geprüft: Ein fehlerhafter regulärer Ausdruck ist E0059, eine abweichende Zahl von Gruppen und Variablen ist E0060. Der Inhalt ist unverarbeiteter Text: `\d` braucht keinen doppelten Backslash.

<!-- en: 2a48c18871 -->
## do-Notation (monadische Komposition)

Die do-Notation ist eine übersichtliche Schreibweise, um Operationen auf monadischen Typen wie `Option`, `Result` und `Future` zu verketten. Sie wird in Aufrufe von `flatMap`/`map` übersetzt.

<!-- en: 64e9a022f0 -->
### Grundform

```onion
do[MonadType] {
  x <- expr1   // Bind: extract value from monad
  y <- expr2   // Chain multiple bindings
  yield result   // Return: wrap result in monad
}
```

<!-- en: ee371df477 -->
### Mit Option

Operationen verketten, die fehlschlagen können:

```onion
def findUser(id: Int): Option[User] { /* ... */ }
def getEmail(user: User): Option[String] { /* ... */ }

val email: Option[String] = do[Option] {
  user <- findUser(42)
  email <- getEmail(user)
  yield email
}

// Equivalent to:
// findUser(42).flatMap((user) -> getEmail(user).map((email) -> email))
```

<!-- en: 4a4c792ba2 -->
### Mit Result

Fehler elegant behandeln:

```onion
def parseNumber(s: String): Result[Int, String] { /* ... */ }
def divide(a: Int, b: Int): Result[Int, String] { /* ... */ }

val result: Result[Int, String] = do[Result] {
  x <- parseNumber("10")
  y <- parseNumber("2")
  z <- divide(x, y)
  yield z
}
```

<!-- en: 247211eded -->
### Mit Future

Asynchrone Operationen kombinieren:

```onion
def fetchUser(id: Int): Future[User] { /* ... */ }
def fetchPosts(user: User): Future[List[String]] { /* ... */ }

val posts: Future[List[String]] = do[Future] {
  user <- fetchUser(42)
  posts <- fetchPosts(user)
  yield posts
}
```

<!-- en: d55f381280 -->
### Mit List (Comprehensions)

`do[List]` durchläuft jede Kombination seiner Bindungen, ist also eine List Comprehension:

```onion
val pairs = do[List] {
  x <- [1, 2]
  y <- ["a", "b"]
  yield x + y
}
// [1a, 1b, 2a, 2b]
```

<!-- en: f6d7b5825a -->
### Zwischenwerte und Nebenwirkungen

Ein do-Block enthält nur Bindungen der Form `x <- expr` und ein abschließendes `yield`. `val`/`var` und einzelne Anweisungen gibt es darin nicht.

- Um einen Zwischenwert zu benennen, binden Sie ihn: `doubled <- Option::some(x * 2)`.
- In `do[Result]` bedeutet `y <- Result::ok(e)` (oder `Result::successful(e)`) dasselbe wie `val y = e`; der Fehlertyp des Blocks ergibt sich dann aus den anderen Bindungen. Das gilt nur für `onion.Result`, nicht für eine eigene Klasse namens `Result`.
- Eine Nebenwirkung gehört in den `yield`-Block, vor das Ergebnis.

```onion
def parseNumber(s: String): Option[Int] = Option::some(JInteger::parseInt(s))
def validateRange(n: Int): Option[Int] = if n < 100 { Option::some(n) } else { Option::none() }

val result: Option[Int] = do[Option] {
  x <- parseNumber("21")
  doubled <- Option::some(x * 2)   // an intermediate value
  y <- validateRange(doubled)
  yield {
    println("Valid: " + y)         // a side effect
    y
  }
}
println(result.get())
```

Ausgabe:
```
Valid: 42
42
```

<!-- en: a22c073db5 -->
### Abbruch beim ersten Fehler

Schlägt ein Schritt fehl, endet der ganze do-Block sofort:

```onion
val result: Option[Int] = do[Option] {
  x <- Option::some(10)    // Success
  y <- Option::none()      // Fails here - short circuits
  z <- Option::some(30)    // Never executed
  yield x + y + z
}
// result is Option::none()
```

<!-- en: 589f10c26d -->
## break und continue

<!-- en: 27e7f3b3b4 -->
### Die Anweisung break

Eine Schleife vorzeitig verlassen:

```onion
var i: Int = 0
while true {
  if i >= 5 {
    break
  }
  println(i)
  i = i + 1
}
```

<!-- en: 80fb453194 -->
### Die Anweisung continue

Zum nächsten Durchlauf springen:

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  if i % 2 == 0 {
    continue  // Skip even numbers
  }
  println(i)  // Print odd numbers only
}
```

Ausgabe: `1 3 5 7 9`

<!-- en: 1837eea4d8 -->
### break und continue mit Label

Eine Schleife kann ein Label tragen (`name: while ...`, `name: for ...`, `name: foreach ...` oder `name: do { ... } while ...`), und `break name` / `continue name` (das Label muss in derselben Zeile stehen wie `break`/`continue`) wirkt auf genau diese umgebende Schleife statt auf die innerste. Nur so lässt sich eine äußere Schleife aus einer inneren heraus verlassen oder fortsetzen. Ein Label, das zu keiner umgebenden Schleife gehört, ist `[E0058]`.

`break name` verlässt die Schleife mit dem Label ganz:

```onion
outer: for var i: Int = 0; i < 3; i = i + 1 {
  for var j: Int = 0; j < 3; j = j + 1 {
    if i == 1 && j == 1 {
      break outer
    }
    println(i + "," + j)
  }
}
```

Ausgabe:
```
0,0
0,1
0,2
1,0
```

`continue name` überspringt den Rest beider Rümpfe und geht direkt zum nächsten Durchlauf der Schleife mit dem Label:

```onion
outer: for var i: Int = 0; i < 3; i = i + 1 {
  for var j: Int = 0; j < 3; j = j + 1 {
    if j == 1 {
      continue outer
    }
    println(i + "," + j)
  }
}
```

Ausgabe:
```
0,0
1,0
2,0
```

Ein `break`/`continue` mit Label verlässt auch alle dazwischenliegenden `synchronized`-Blöcke und `try` (samt try-with-resources) korrekt: Monitore werden freigegeben und Ressourcen geschlossen, genau wie beim normalen Verlassen.

<!-- en: f1798268cb -->
## Ausnahmebehandlung

<!-- en: db5b2636c7 -->
### try-catch

Exceptions behandeln Sie mit try-catch-Blöcken:

```onion
import { java.lang.NumberFormatException; }

val input: String = "not a number"

try {
  val number: Int = JInteger::parseInt(input)
  println("Parsed: " + number)
} catch e: NumberFormatException {
  println("Invalid number: " + e.getMessage())
}
```

<!-- en: 26deef558d -->
### Mehrere catch-Blöcke

```onion
import {
  java.io.FileReader;
  java.io.FileNotFoundException;
  java.io.IOException;
}

try {
  val reader: FileReader = new FileReader("file.txt")
  // Use reader...
} catch e: FileNotFoundException {
  println("File not found: " + e.getMessage())
} catch e: IOException {
  println("IO error: " + e.getMessage())
}
```

<!-- en: 60df600088 -->
### Mehrere Typen auf einmal fangen

Ein Block für mehrere Exception-Typen:

```onion
try {
  risky()
} catch e: IllegalArgumentException | IllegalStateException {
  println("bad state or argument: " + e.getMessage())
} catch e: Exception {
  println("anything else")
}
```

<!-- en: 82485388b8 -->
### try-with-resources

Ressourcen, die in Klammern nach `try` deklariert sind, werden beim Verlassen des Blocks automatisch geschlossen, ob normal oder durch eine Exception. Mehrere Ressourcen schließen in umgekehrter Reihenfolge ihrer Deklaration; `catch`/`finally` lassen sich wie gewohnt kombinieren:

```onion
import { java.io.* }

try (val reader = new BufferedReader(new FileReader("file.txt"))) {
  println(reader.readLine())
} catch e: IOException {
  println("IO error: " + e.getMessage())
}

try (val a = openA(); val b = openB()) {
  // b closes first, then a
}
```

Der Typ der Ressource braucht eine Methode `close(): void` (`AutoCloseable` / `Closeable` aus Java funktionieren direkt).

<!-- en: d81e833c93 -->
### Informationen zur Exception abfragen

```onion
try {
  val result: Int = 10 / 0
} catch e: ArithmeticException {
  println("Error: " + e.getMessage())
  println("Type: " + e.getClass().getName())
}
```

<!-- en: aae7097a88 -->
## Bewährte Vorgehensweisen

<!-- en: 9d3767a844 -->
### Früh zurückkehren

Frühe Rücksprünge verringern die Verschachtelung:

```onion
def processData(data: String): Int {
  if data == null {
    return 0
  }

  if data.length() == 0 {
    return 0
  }

  // Process data...
  return data.length()
}
```

<!-- en: 26721a7557 -->
### Guard-Klauseln

Prüfen Sie Vorbedingungen gleich am Anfang:

```onion
def divide(a: Int, b: Int): Int {
  if b == 0 {
    println("Error: Division by zero")
    return 0
  }

  return a / b
}
```

<!-- en: ebc8d9eadc -->
### Tiefe Verschachtelung vermeiden

Flacher Code ist besser als tief verschachtelte Bedingungen:

```onion
// Bad: Deep nesting
if condition1 {
  if condition2 {
    if condition3 {
      // Code here
    }
  }
}

// Good: Early returns or guard clauses
if !condition1 { return }
if !condition2 { return }
if !condition3 { return }
// Code here
```

<!-- en: cd577e93da -->
## Nächste Schritte

- [Funktionen](functions.md) - Funktionsdefinitionen und Lambdas
- [Klassen und Objekte](classes-and-objects.md) - Objektorientierung in Onion
- [Beispiele](../examples/basic.md) - Kontrollfluss in Aktion
