<!-- en: cd444f31cc -->
# Grundlegende Syntax

Diese Anleitung behandelt die grundlegenden Syntaxelemente der Programmiersprache Onion.

<!-- en: 5adaacd267 -->
## Kommentare

Kommentare schreibt man wie in C und Java:

```onion
// Single-line comment

/*
 * Multi-line comment
 * Spans multiple lines
 */
```

<!-- en: e68ef70099 -->
## Variablen

<!-- en: cec8d298e8 -->
### Variablen deklarieren

Variablen werden mit `val` (unveränderlich) oder `var` (veränderlich) deklariert. Bei lokalen Deklarationen mit Anfangswert kann der Typ entfallen; sonst muss er angegeben werden:

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val price: Double = 19.99
val isActive: Boolean = true
```

Zuweisungen ändern vorhandene Variablen; sie deklarieren keine neuen.

<!-- en: 539baab165 -->
### Namenskonventionen

- Variablennamen stehen in camelCase: `firstName`, `totalCount`
- Klassennamen stehen in PascalCase: `Person`, `Calculator`
- Auf Felder greift man mit `this.field` zu

<!-- en: 0ecddfbb00 -->
## Primitive Typen

Onion unterstützt die üblichen primitiven Typen der JVM:

| Typ | Beschreibung | Beispiel |
|------|-------------|---------|
| `Int` | 32-Bit-Ganzzahl | `42` |
| `Long` | 64-Bit-Ganzzahl | `42L` |
| `Double` | 64-Bit-Gleitkommazahl | `3.14` |
| `Float` | 32-Bit-Gleitkommazahl | `3.14f` |
| `Boolean` | wahr oder falsch | `true`, `false` |
| `Char` | Ein einzelnes Zeichen | `'A'` |
| `Byte` | 8-Bit-Ganzzahl | `127` |
| `Short` | 16-Bit-Ganzzahl | `1000` |

<!-- en: 21c8d3ed4c -->
## Literale

<!-- en: 8f0a5f2ffa -->
### String-Literale

```onion
val greeting: String = "Hello, World!"
val multiline: String = "Line 1\nLine 2\nLine 3"
val withQuotes: String = "She said \"Hello\""
```

<!-- en: f10f5ce3bc -->
### Zahlenliterale

```onion
val decimal: Int = 42
val hex: Int = 0xFF
val binary: Int = 0b1010
val octal: Int = 077
val longValue: Long = 100L
val byteValue: Byte = 5B
val shortValue: Short = 5S
val doubleValue: Double = 3.14
val floatValue: Float = 3.14f
val scientific: Double = 1.23e10
```

Unterstriche gruppieren die Ziffern in jedem Zahlenliteral:

```onion
val million = 1_000_000
val mask = 0xFF_FF
val flags = 0b1010_1010
val precise = 1_234.5
```

<!-- en: 19b7c161e6 -->
### Zeichenliterale

```onion
val letter: Char = 'A'
val newline: Char = '\n'
val tab: Char = '\t'
```

<!-- en: c9c81d809b -->
### Boolesche Literale

```onion
val isTrue: Boolean = true
val isFalse: Boolean = false
```

<!-- en: 9b8083ba20 -->
### Null-Literal

```onion
val nullable: String? = null   // null needs a nullable type (W0012 otherwise)
```

<!-- en: e844bf426f -->
## Operatoren

<!-- en: d827676d34 -->
### Arithmetische Operatoren

```onion
val a: Int = 10
val b: Int = 3

val sum: Int = a + b        // 13
val diff: Int = a - b       // 7
val product: Int = a * b    // 30
val quotient: Int = a / b   // 3
val remainder: Int = a % b  // 1
```

<!-- en: 179f176bec -->
### Vergleichsoperatoren

```onion
val x: Int = 5
val y: Int = 10

x == y  // false (equal)
x != y  // true  (not equal)
x < y   // true  (less than)
x > y   // false (greater than)
x <= y  // true  (less than or equal)
x >= y  // false (greater than or equal)
```

<!-- en: 6da96c262f -->
### Logische Operatoren

```onion
val a: Boolean = true
val b: Boolean = false

a && b  // false (logical AND)
a || b  // true  (logical OR)
!a      // false (logical NOT)
```

<!-- en: 9f815a4008 -->
### Zuweisungsoperatoren

```onion
var x: Int = 10

x = 20       // Simple assignment
x += 5       // Add and assign
x -= 3       // Subtract and assign
x *= 2       // Multiply and assign
```

<!-- en: 960869a9b6 -->
### Inkrement und Dekrement

```onion
var count: Int = 0
count++      // 1
count--      // 0
```

<!-- en: 49522c30ca -->
### Operator zur Typumwandlung

Das Schlüsselwort `as` wandelt Typen um. Soll direkt ein Methodenaufruf folgen, sind Klammern nötig:

```onion
val x: Double = 3.14
val y: Int = x as Int  // Cast to Int (3)

val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int

// When chaining method calls, parentheses are required
val btn: Object = getButton()
val text: String = (btn as JButton).getText()
```

<!-- en: 2bbb3ae3c8 -->
### Operator zum Anhängen an Listen

Der Operator `<<` hängt Elemente an eine Liste an:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"
```

Bei einem `StringBuilder` ist `sb << "text"` dasselbe wie `sb.append("text")`.

<!-- en: 370d505098 -->
## Listen und Maps

Eine Liste schreibt man in eckigen Klammern. Das ist es, was Sie meistens verwenden: Die Standardbibliothek nimmt und liefert Listen, niemals Arrays.

```onion
val colors = ["red", "green", "blue"]
val scores = [95.5, 87.3, 91.0]
val empty: List[String] = []          // annotate when there is nothing to infer from
```

Elemente liest und schreibt man mit `[]`, die Größe liefert `.size`:

```onion
val first = colors[0]      // "red"
val n = colors.size        // 3
```

Ein Map-Literal ordnet Schlüsseln Werte zu:

```onion
val ages = ["alice": 30, "bob": 25]
val lookup = ages["alice"]            // 30
val nothing: Map[String, Int] = [:]   // the empty map
```

Listen bringen verkettbare Operationen mit, daher brauchen Sie selten einen Index:

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

Alles Weitere steht unter [Collections](collections.md).

<!-- en: 38e2caa951 -->
### Arrays

Arrays gibt es, aber Sie brauchen sie nur an einer Stelle: im Umgang mit Java. Übliche Fälle sind `main(args: String[])`, `byte[]` für binäre Ein- und Ausgabe sowie variable Argumente.

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val length: Int = buffer.length   // .length, not .size — arrays are the Java type
```

`args.toList` macht aus einem Array eine Liste, wenn Sie die verkettbaren Operationen wieder nutzen möchten.

<!-- en: 0c077656c3 -->
## Ausdrücke

<!-- en: de218e72f2 -->
### Arithmetische Ausdrücke

```onion
val result: Int = (10 + 5) * 2 - 3  // 27
val average: Double = (10 + 20 + 30) / 3.0
```

<!-- en: 3e077f50a5 -->
### Strings verketten

```onion
val firstName: String = "Alice"
val lastName: String = "Smith"
val fullName: String = firstName + " " + lastName

val age: Int = 30
val message: String = "I am " + age + " years old"
```

<!-- en: 908c534a10 -->
### Methodenaufrufe

```onion
// Static method call
println("Hello")

// Instance method call
val text: String = "hello"
val upper: String = text.toUpperCase()
val len: Int = text.length
```

<!-- en: dc8be68e44 -->
### Objekte erzeugen

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
val array: String[] = new String[10]
val grid: Int[][] = new Int[2][3]    // 2 rows of 3
val rows: Int[][] = new Int[3][]     // 3 rows, each null until assigned
rows[0] = new Int[5]
```

<!-- en: 8f9ed94d94 -->
## Elemente eines Blocks

<!-- en: 3696e3efff -->
### Ausdrücke in Blöcken

Jeder Ausdruck kann direkt in einem Block stehen:

```onion
println("Hello")
var x: Int = 10
x = x + 1
```

<!-- en: e3a0c4c627 -->
### Blockausdrücke

Blöcke stehen in geschweiften Klammern:

```onion
{
  val temp: Int = 5
  println(temp)
  // temp is only visible in this block
}
```

<!-- en: e46e696e3c -->
## Gültigkeitsbereich und Sichtbarkeit

<!-- en: 8b461c4c61 -->
### Lokale Variablen

In einer Methode oder einem Block deklarierte Variablen gelten nur dort:

```onion
def method: void {
  val local: Int = 10
  // local is only visible here
}
```

<!-- en: f21919d478 -->
### Felder

Felder werden mit `val` / `var` deklariert und mit `this.field` angesprochen:

```onion
class Example {
  var count: Int
  val name: String = "default"

  public:
    def increment: void {
      this.count = this.count + 1
    }
}
```

<!-- en: 372ecccc04 -->
### Zugriffsmodifikatoren

Mitglieder sind standardmäßig privat. Öffentliche Mitglieder kennzeichnet `public:`:

```onion
class Person {
  val ssn: String = "000-00-0000"  // Private by default

  public:
    val name: String = "Alice"  // Public

    def getName: String = this.name  // Public method
}
```

<!-- en: 2354489eaa -->
## Interfaces

Ein Interface deklariert Methodensignaturen ohne Rumpf. Ein ganzes Interface passt in eine einzige Zeile, und nach einer Methode ohne Rumpf darf die schließende `}` in derselben Zeile stehen:

```onion
interface Shape { def area(): Double }

class Circle extends Object conforms Shape {
  val r: Double
public:
  def this(r: Double) { this.r = r }
  override def area(): Double = 3.14 * this.r * this.r
}

val s: Shape = new Circle(2.0)
println(s.area())   // 12.56
```

<!-- en: e29c4f55b3 -->
## Modulsystem

<!-- en: ad86c77e93 -->
### Import-Anweisungen

Importieren Sie Java-Klassen, um sie in Ihrem Onion-Code zu verwenden:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val map: HashMap[String, String] = new HashMap[String, String]()
val file: File = new File("data.txt")
```

<!-- en: ccc8759435 -->
### Voll qualifizierte Namen

Sie können auch ohne Import voll qualifizierte Namen verwenden:

```onion
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
```

<!-- en: c5077a3cc8 -->
## Nächste Schritte

- [Variablen und Typen](variables-and-types.md) - Das Typsystem im Detail
- [Kontrollfluss](control-flow.md) - Bedingungen und Schleifen
- [Funktionen](functions.md) - Funktionsdefinitionen und Lambdas
