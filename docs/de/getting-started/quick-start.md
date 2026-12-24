<!-- en: 1b80019c20 -->
# Schnellstart

Diese Anleitung zeigt das Wesentliche von Onion, damit Sie schnell produktiv werden.

<!-- en: 60cd8713c2 -->
## Variablen und Typen

Onion ist statisch typisiert. Lokale `val`- / `var`-Deklarationen können eine Typangabe tragen oder sie weglassen, wenn es einen Anfangswert gibt:

```onion
// Type annotation
val name: String = "Alice"
val age: Int = 30
val price: Double = 19.99

// Type inference (local only)
val count = 42         // Inferred as Int
var greeting = "Hello" // Inferred as String
```

<!-- en: a4f7c290de -->
## Kontrollfluss

<!-- en: f5f0d312b7 -->
### If-Else

```onion
val x: Int = 10

if x > 5 {
  println("x is greater than 5")
} else {
  println("x is 5 or less")
}
```

<!-- en: 5a5f1ae0bd -->
### While-Schleife

```onion
var i: Int = 0
while i < 5 {
  println(i)
  i = i + 1
}
```

<!-- en: 387dcc6b5a -->
### For-Schleife

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println("Count: " + i)
}
```

<!-- en: e8f96be3f1 -->
### Foreach-Schleife

```onion
val names: java.util.List[String] = ["Alice", "Bob", "Charlie"]
foreach name: String in names {
  println("Hello, " + name)
}
```

<!-- en: 8ad39685c3 -->
### Match (Pattern Matching)

```onion
val score: Int = 85

score match {
  case 90..100 =>
    println("Grade: A")
  case 80..<90 =>
    println("Grade: B")
  case 70..<80 =>
    println("Grade: C")
  case _ =>
    println("Grade: F")
}
```

<!-- en: 98c1a37df1 -->
## Funktionen

<!-- en: 5551b8c5bd -->
### Einfache Funktion

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("World")
println(message)
```

<!-- en: ef684bfe77 -->
### Lambda-Ausdrücke

```onion
// Lambda syntax: (params) -> { body }
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val result: Int = add(5, 3)  // 8
println(result)
```

<!-- en: 6700d53fb5 -->
### Funktion mit mehreren Parametern

```onion
def multiply(a: Int, b: Int): Int = a * b

println(multiply(6, 7))  // 42
```

<!-- en: 6985cd4223 -->
## Listen und Maps

```onion
val colors = ["red", "green", "blue"]
val ages = ["alice": 30, "bob": 25]

println(colors[0])        // "red"
println(colors.size)      // 3
println(ages["alice"])    // 30

foreach color: String in colors {
  println(color)
}
```

Verarbeitungsketten sind eingebaut, deshalb brauchen Sie selten einen Index:

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

Die Standardbibliothek nimmt Listen entgegen und gibt Listen zurück. Arrays gibt es für den Austausch mit Java (`main(args: String[])`, `byte[]`). Sie verwenden `.length`, wo eine Liste `.size` verwendet.

<!-- en: 42b1456afd -->
## Klassen und Objekte

<!-- en: 68d284783b -->
### Einfache Klasse

```onion
class Person {
  val name: String
  var age: Int

  public:
    def this(n: String, a: Int) {
      this.name = n
      this.age = a
    }

    def greet: String = "Hello, I'm " + this.name
}

val person: Person = new Person("Alice", 30)
println(person.greet)
```

Das Wichtigste:
- Auf Felder greift man mit `this.field` zu
- Mitglieder sind standardmäßig privat
- `public:` kennzeichnet öffentliche Mitglieder
- `def this` deklariert einen Konstruktor

<!-- en: 7f72ddf620 -->
### Vererbung

```onion
interface Logger {
  def log(message: String): void
  def count(): Int
}

class BasicLogger conforms Logger {
  var n: Int

  public:
    def this { this.n = 0 }
    def log(message: String): void {
      this.n = this.n + 1
      println(message)
    }
    def count(): Int = n
}

// `forward` auto-implements the Logger interface by delegating to `delegate`.
class PrefixLogger conforms Logger {
  forward val delegate: Logger

  public:
    def this(delegate: Logger) {
      this.delegate = delegate
    }
}
```

Syntax:
- `class Child extends Parent` - erweitert eine Klasse
- `class Impl conforms Interface` - implementiert ein Interface
- `class Multi extends Parent conforms Interface` - beides
- `forward val m: Interface` - implementiert `Interface` automatisch, indem es an `m` delegiert

<!-- en: b5ca04976f -->
## Zusammenspiel mit Java

Onion nutzt Java-Bibliotheken ohne Umwege:

```onion
import {
  java.io.File;
  javax.swing.JFrame;
  javax.swing.JButton;
}

val frame: JFrame = new JFrame("My Window")
frame.setSize(400, 300)
frame.setVisible(true)

val file: File = new File("data.txt")
if file.exists {
  println("File exists!")
}
```

<!-- en: a67cc138b0 -->
### Häufige Java-Klassen

```onion
// Math operations
val random: Double = Math::random()
val sqrt: Double = Math::sqrt(16.0)

// String operations
val upper: String = "hello".toUpperCase()
val length: Int = "hello".length

// Parsing
val num: Int = JInteger::parseInt("42")
```

<!-- en: d45c27e5f4 -->
## Ausnahmebehandlung

```onion
try {
  val value: Int = JInteger::parseInt("not a number")
  println(value)
} catch e: NumberFormatException {
  println("Invalid number format: " + e.getMessage)
}
```

<!-- en: 7d8adcd05c -->
## Typumwandlung

Typen wandelt man mit dem Schlüsselwort `as` um. Folgt darauf ein Methodenaufruf, setzen Sie Klammern:

```onion
val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int

val obj: Object = "Hello"
val str: String = obj as String

// When chaining method calls, parentheses are required
val btn: Object = getButton()
val text: String = (btn as JButton).getText()
```

<!-- en: c3a530ad0a -->
## Modulsystem

```onion
// Import Java classes
import {
  java.util.ArrayList;
  java.util.HashMap;
  java.io.File;
}

// Use fully qualified names without import
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
```

<!-- en: c148b716b0 -->
## Shapes: unordentliche Daten lesen

Dieser Teil von Onion unterscheidet sich von den oben genannten Sprachen. Eine `shape`-Klausel beschreibt, wie Text und Record einander entsprechen, und beide Richtungen ergeben sich aus dieser einen Beschreibung:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
  shape doc  = json
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

Das Lesen liefert ein `Outcome`: einen Wert oder **jeden** Grund, warum es keinen gibt:

```onion
val o = Pt::text().parse("3,x")
if o.isOk() { println(o.get().x()) }
else        { println(o.describe()) }
// <input>:1: : expected match of /(-?\d+),(-?\d+)/, found 3,x
```

Ein Fehlschlag weiß, woher er kommt und was er erwartet hat. `null` kann Ihnen beides nicht sagen.

Und beim Lesen vieler Zeilen bleiben die fehlgeschlagenen erhalten, statt verworfen zu werden:

```onion
val each = file"points.txt".eachLine(Pt::text())
println(Outcome::values(each).size + " read, " + Outcome::defects(each).size + " not")
```

Das `ensures result` oben ist kein Kommentar. Der Compiler führt `roundtrip` beim Bauen mit Beispielwerten aus, und ein falsches Ergebnis ist ein Kompilierfehler. Siehe den [Leitfaden zu Shapes](../guide/shapes.md).

<!-- en: 3985b147e9 -->
## Nächste Schritte

- [Shapes](../guide/shapes.md) - Das Besondere: Grenzen, `Outcome`, Umkehrbarkeit
- [Sprachführer](../guide/overview.md) - Die Sprache im Detail
- [Beispiele](../examples/overview.md) - Vollständigere Beispielprogramme
- [Werkzeugreferenz](../tools/compiler.md) - Die Optionen des Compilers
