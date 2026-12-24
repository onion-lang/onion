<!-- en: 81688c829f -->
# Variablen und Typen

Onion ist statisch typisiert: Der Typ jeder Variablen steht beim Kompilieren fest.

<!-- en: a8bc8d5ab9 -->
## Typangaben

Lokale `val`- / `var`-Deklarationen und solche auf oberster Ebene können den Typ weglassen, wenn sie einen Anfangswert haben. Bei einem Feld einer Klasse geht das nur, wenn der Wert selbst den Typ nennt, wie `new T(...)` oder ein Literal. Eine Deklaration ohne Anfangswert braucht immer einen Typ:

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val height: Double = 5.8
```

<!-- en: 81438b58a8 -->
## Typsystem

<!-- en: 6833dbbb5d -->
### Primitive Typen

Onion unterstützt alle primitiven Typen der JVM:

```onion
val byteVal: Byte = 127
val shortVal: Short = 32767
val intVal: Int = 2147483647
val longVal: Long = 9223372036854775807L
val floatVal: Float = 3.14f
val doubleVal: Double = 3.14159
val charVal: Char = 'A'
val boolVal: Boolean = true
```

<!-- en: 54d1c6256f -->
### Referenztypen

<!-- en: b952a1cbbd -->
#### Der Typ String

```onion
val message: String = "Hello, World!"
val empty: String = ""
val multiline: String = "Line 1\nLine 2"
```

<!-- en: fcd6f4e79d -->
#### Klassentypen

Jede Java- oder Onion-Klasse kann als Typ dienen:

```onion
import {
  java.util.ArrayList;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val file: File = new File("data.txt")
```

<!-- en: f70bc322ae -->
#### Interface-Typen

```onion
import {
  java.util.List;
  java.util.ArrayList;
}

val list: List[String] = new ArrayList[String]()  // Interface type
```

<!-- en: 24f58be676 -->
### Listen- und Map-Typen

Am häufigsten brauchen Sie `List[T]` und `Map[K, V]`. Für beide gibt es eine Literalform, daher schreiben Sie den Typ nur selten aus:

```onion
val names = ["ann", "bo"]              // List[String], inferred
val ages  = ["ann": 30, "bo": 25]      // Map[String, Int], inferred

val empty: List[String] = []           // annotate when there is nothing to infer from
val blank: Map[String, Int] = [:]
```

Die Standardbibliothek nimmt und liefert Listen, also sind das die Typen, die durch Ihr Programm fließen.

<!-- en: f0536133f2 -->
### Array-Typen

Arrays werden mit `Type[]` deklariert und dienen vor allem dem Umgang mit Java: `main(args: String[])`, `byte[]` für binäre Ein- und Ausgabe, variable Argumente:

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val n = buffer.length     // .length for an array, .size for a list
```

`args.toList` macht aus einem Array eine Liste, wenn Sie die verkettbaren Operationen wieder nutzen möchten.

<!-- en: ca815a5208 -->
### Null-Typ und Nullable-Typen

Das Literal `null` lässt sich Referenztypen zuweisen. Sicherer im Umgang mit null sind Nullable-Typen (`T?`):

```onion
// Traditional (allows null implicitly)
val maybeString: String = null
val maybeObject: Object = null

// Recommended: Explicit nullable types
val safeName: String? = null        // Clearly nullable
val definite: String = "hello"      // Cannot be null
val upper: Object? = safeName?.toUpperCase()  // Safe call
```

Einzelheiten zu Nullable-Typen und zum sicheren Aufruf (`?.`) stehen unter [Null-Sicherheit](null-safety.md).

<!-- en: 7dba8e4c01 -->
### Bottom-Typ (Nothing)

`Nothing` ist Untertyp aller Typen und steht für Ausdrücke, die nie zurückkehren, etwa `return`, `throw`, `break` und `continue`.

<!-- en: 9fe479f218 -->
## Typumwandlung

<!-- en: 7a55f9b963 -->
### Der Operator `as`

Mit dem Operator `as` wandeln Sie Typen ineinander um:

```onion
// Numeric casting
val x: Double = 3.14
val y: Int = (x as Int)  // 3

// Object casting
val obj: Object = "Hello"
val str: String = (obj as String)

// Random number to Int
val random: Int = (Math::random() * 100) as Int
```

<!-- en: 4e39a8e450 -->
### Automatische Erweiterung

Kleinere Zahlentypen werden automatisch zu größeren erweitert:

```onion
val i: Int = 42
val l: Long = i  // Int → Long (automatic)
val d: Double = l  // Long → Double (automatic)
```

<!-- en: 328f1e44ee -->
### Ausdrückliche Verengung

Verengende Umwandlungen müssen ausdrücklich hingeschrieben werden:

```onion
val d: Double = 3.14
val i: Int = (d as Int)  // Must use an explicit cast
```

<!-- en: df1b6d5baa -->
## Typkompatibilität

<!-- en: d5897ab911 -->
### Kompatibilität bei Zuweisungen

Ein Wert lässt sich einer Variablen zuweisen, wenn:

1. die Typen genau gleich sind
2. der Typ des Werts ein Untertyp des Variablentyps ist
3. die automatische Erweiterung greift (bei primitiven Typen)

```onion
import { java.util.ArrayList; java.util.List; }

// Same type
val s1: String = "Hello"
val s2: String = s1  // OK

// Subtype
val arrayList: ArrayList[String] = new ArrayList[String]()
val list: List[String] = arrayList  // OK (ArrayList implements List)

// Widening
val i: Int = 42
val l: Long = i  // OK (Int → Long)
```

<!-- en: af0a3486c8 -->
## Gültigkeitsbereich von Variablen

<!-- en: 73b57e1291 -->
### Lokale Variablen

Variablen, die in Methoden oder Blöcken deklariert sind:

```onion
def method: void {
  val local: Int = 10
  if true {
    val nested: Int = 20
    println(local)   // OK
    println(nested)  // OK
  }
  // println(nested)  // ERROR: nested not in scope
}
```

<!-- en: a39d4e674d -->
### Felder

Deklarieren Sie Felder mit `val` / `var` und greifen Sie mit `this.field` darauf zu:

```onion
class Counter {
  var count: Int

  public:
    def this {
      this.count = 0  // Initialize member
    }

    def increment: void {
      this.count = this.count + 1  // Access member
    }

    def getCount: Int = this.count  // Return member value
}
```

<!-- en: 5f7e91f0c4 -->
### Statische Variablen

Statische Mitglieder gehören zur Klasse, nicht zu den Instanzen:

```onion
class MathUtils {
  public:
    static val PI: Double = 3.14159

    static def square(x: Double): Double = x * x
}

// Access static members
val pi: Double = MathUtils::PI
val result: Double = MathUtils::square(5.0)
```

<!-- en: aa5fc1d117 -->
### Werte auf oberster Ebene in mehreren Dateien

Die Dateien eines Projekts sehen gegenseitig ihre `val`s und `var`s auf oberster Ebene beim Namen, so wie Funktionen:

```onion
// src/config.on
val names = ["a", "b"]
def size(): Int = names.size
```

```onion
// src/main.on
println(names[0])   // a
println(size())     // 2
```

- **Die ausgeführte Datei** belegt ihre Werte der Reihe nach, zwischen ihren anderen Anweisungen.
- **Jede andere Datei** belegt alle ihre Werte auf einmal, kurz bevor eine Funktion, Methode oder Klasse benutzt wird, die einen davon liest. Ihre anderen Anweisungen laufen nicht, und `args` ist dort leer.
- Die eigenen Namen einer Datei haben Vorrang. Ein Name, den zwei andere Dateien deklarieren, ist E0002.
- Ein `var` lässt sich aus einer anderen Datei in `src/` ändern. Ein Test in `tests/` kann ihn nur lesen.
- Brauchen zwei Werte in verschiedenen Dateien jeweils den Typ des anderen, geben Sie bei einem den Typ an: `val limit: Int = ...`.

Die Funktionen und Werte einer kompilierten Bibliothek kommen mit ihrem Modul. Ihre `var`s sind nur lesbar:

```onion
import { geo.* }          // the library has `module geo`

println(area(3, 2))       // a top-level function of geo
println(names.size)       // a top-level value of geo
```

- Die eigenen Namen Ihres Projekts haben Vorrang, statische Importe ebenso. `max(1, 2)` bleibt `Math::max`, das jede Datei importiert; für das der Bibliothek schreiben Sie `geoMain::max(1, 2)`.
- Ein Name, den zwei importierte Bibliotheken haben, wird nicht gefunden. Schreiben Sie die Klasse dazu: `geoMain::area(3, 2)` für `area` aus `geo.on`.
- `internal def` hält eine Funktion innerhalb ihres Moduls.

<!-- en: 16601c5aae -->
## Typinferenz

Onion leitet den Typ eines `val` / `var`, ob lokal oder auf oberster Ebene, aus dem Anfangswert ab. Bei einem Feld einer Klasse muss der Typ dastehen, außer der Wert nennt ihn selbst, wie `new T(...)` oder ein Literal:

```onion
// With explicit type
val name: String = "Alice"

// Inferred from the initializer
val age = 30         // Int
var greeting = "Hi"  // String
```

<!-- en: debba09019 -->
## Zerlegende Deklarationen

`val (a, b) = expr` bindet Namen der Reihe nach an die Komponenten eines Records (oder an einen `Map.Entry` über getKey/getValue). Mit `var` sind die Variablen veränderlich. Der Anfangswert wird einmal ausgewertet; stimmt die Anzahl nicht, ist das ein Kompilierfehler.

```onion
record Point(x: Int, y: Int)

val (a, b) = new Point(1, 2)   // a = 1, b = 2
var (mx, my) = new Point(7, 8)
mx = mx + 1
```

Eine `List` und ein Array werden nach Index zerlegt. Gibt es weniger Elemente als Namen, wird eine Exception geworfen:

```onion
val (key, value) = "name=Alice".split("=", 2)   // key = "name", value = "Alice"
```

`_` ignoriert einen Wert, so oft wie nötig: `val (_, _, year) = date.split("/")`. Ein `foreach` ([Kontrollfluss](control-flow.md)) und ein [nachgestelltes Lambda](lambda-expressions.md#trailing-lambdas) zerlegen einen Wert auf dieselbe Weise.

<!-- en: 770dc7d410 -->
## Generische Typen (Java Generics)

Bei generischen Java-Typen stehen die Typparameter in `[]`:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
}

val list: ArrayList[String] = new ArrayList[String]
val map: HashMap[String, Int] = new HashMap[String, Int]
```

<!-- en: b3a86918f8 -->
### Primitive Typargumente

Typargumente dürfen primitive Typen sein (z. B. `Int`). Onion nutzt die Type Erasure der JVM, daher werden primitive Typargumente an den Aufrufgrenzen verpackt und wieder ausgepackt (Boxing/Unboxing):

```onion
val list: ArrayList[Int] = new ArrayList[Int]
list.add(1)
val x: Int = list.get(0)
```

<!-- en: 87b300482b -->
### Invarianz von Typargumenten

Typargumente sind **invariant**: `Box[Dog]` lässt sich *nicht* an `Box[Animal]` zuweisen, obwohl `Dog` ein Untertyp von `Animal` ist. Das verhindert Heap Pollution (über `Box[Animal]` ließe sich sonst etwas ablegen, das kein `Dog` ist). Kompatibel sind nur gleiche Typargumente:

```onion
class Animal { public: def this {} }
class Dog extends Animal { public: def this {} }

class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}

val bd: Box[Dog] = new Box(new Dog())
val same: Box[Dog] = bd        // OK: identical parameterization
// val wide: Box[Animal] = bd  // ERROR E0000: Box[Dog] is not a Box[Animal]
```

Die Invarianz gilt für die *Argumente*; für die generische Klasse selbst gilt weiterhin die normale Untertypbeziehung (z. B. ist `ArrayList[String]` eine `List[String]`).

<!-- en: 7cf480db6d -->
## Funktionstypen

Funktionen werden durch die Interfaces `Function0` bis `Function10` dargestellt:

```onion
val func: (Int) -> Int = (x: Int) -> { return x * 2; }
val result: Int = func(5)  // 10
```

Ist der erwartete Funktionstyp bekannt, können Lambda-Parameter ihre Typen weglassen. Ohne ausdrücklichen Funktionstyp wird der Rückgabetyp aus dem Rumpf abgeleitet.

- `Function0` - Kein Parameter
- `Function1` - Ein Parameter
- `Function2` - Zwei Parameter
- ... bis `Function10`

<!-- en: 13405cb5bd -->
## Nächste Schritte

- [Null-Sicherheit](null-safety.md) - Nullable-Typen und sicherer Aufruf
- [Kontrollfluss](control-flow.md) - if, while, for, match
- [Funktionen](functions.md) - Funktionsdefinitionen und Lambdas
- [Klassen und Objekte](classes-and-objects.md) - Objektorientierte Programmierung
