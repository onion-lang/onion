<!-- en: 611c736645 -->
# Zusammenspiel mit Java

Das nahtlose Zusammenspiel mit Java ist eine der großen Stärken von Onion. Sie können jede Java-Bibliothek direkt in Ihrem Onion-Code verwenden.

<!-- en: 1d70900ba9 -->
## Java-Klassen importieren

<!-- en: fb11bb5b50 -->
### Die import-Anweisung

Mit der `import`-Anweisung importieren Sie Java-Klassen:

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

<!-- en: 593d0191d3 -->
### Mehrere Importe

Fassen Sie zusammengehörige Importe zusammen:

```onion
import {
  java.io.File;
  java.io.FileReader;
  java.io.BufferedReader;
  java.io.IOException;
}
```

<!-- en: ff0cb2be36 -->
### Vollqualifizierte Namen

Vollqualifizierte Namen können Sie ohne Import verwenden:

```onion
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
val file: java.io.File = new java.io.File("data.txt")
```

Das gilt auch für statische Member und Methoden: Rufen Sie sie mit `::` direkt am Klassennamen mit Punkten auf, ein Import ist nicht nötig:

```onion
val m: Int = java.lang.Math::max(3, 7)             // 7
val s: String = java.lang.Integer::toString(255)   // "255"
val mx: Int = java.lang.Integer::MAX_VALUE         // 2147483647
```

Auch das Schlüsselwort eines Basistyps (`Long`, `Int`, `Double` usw.) kann statische Aufrufe entgegennehmen; es steht für die zugehörige Wrapper-Klasse:

```onion
val s: String = Long::toString(42L)     // "42"  (java.lang.Long)
val n: Int = Int::parseInt("7")         // 7     (java.lang.Integer)
val mx: Long = Long::MAX_VALUE          // 9223372036854775807
```

**Achtung:** Das funktioniert nur mit dem Schlüsselwort allein. Ein *vollqualifizierter* Pfad, der auf ein Schlüsselwort endet, also `java.lang.Long::toString(42L)`, ist ein Syntaxfehler (das Segment `Long` ist ein Schlüsselwort und kein Bezeichner). Verwenden Sie die Form `Long::` von oben, oder importieren Sie die Klasse unter einem Alias:

```onion
import { java.lang.Long as JLong; }

val s: String = JLong::toString(42L)  // "42"
```

<!-- en: 0f4779a485 -->
## Statische Importe

Importieren Sie statische Methoden aus Java-Klassen, um sie ohne den Klassennamen aufzurufen:

```onion
import { java.lang.Math::max; }

println(max(10, 20))  // 20
```

Sie können auch alle statischen Member einer Klasse importieren:

```onion
import { java.lang.Math }

println(max(10, 20))
println(min(10, 20))
println(abs(-7))
```

Typimporte und statische Importe einzelner Methoden dürfen im selben Block stehen:

```onion
import {
  java.util.ArrayList;
  java.lang.Math::abs;
}

val xs = new ArrayList[Int]()
xs.add(abs(-5))
```

<!-- en: a3d142eeaa -->
## Java-Objekte erzeugen

<!-- en: 654aef2501 -->
### Konstruktoraufrufe

Java-Objekte erzeugen Sie mit dem Schlüsselwort `new`:

```onion
import {
  java.util.ArrayList;
  java.util.Date;
  java.lang.StringBuilder;
}

val list: ArrayList[String] = new ArrayList[String]()
val date: Date = new Date
val builder: StringBuilder = new StringBuilder("Hello")
```

<!-- en: b752b22082 -->
### Konstruktor mit Parametern

```onion
import {
  java.io.File;
  java.awt.Dimension;
}

val file: File = new File("/path/to/file.txt")
val size: Dimension = new Dimension(800, 600)
```

<!-- en: 7682ce1c33 -->
## Java-Methoden aufrufen

<!-- en: 12e2e8e781 -->
### Instanzmethoden

Methoden von Java-Objekten rufen Sie wie gewohnt auf:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list.add("First")
list.add("Second")
list.add("Third")

val size: Int = list.size()  // 3
val item: Object = list.get(0)  // "First"
val exists: Boolean = list.contains("Second")  // true
```

<!-- en: a4414195d3 -->
### Statische Methoden

Statische Methoden rufen Sie mit `::` auf:

```onion
// Math class
val random: Double = Math::random()
val sqrt: Double = Math::sqrt(16.0)
val max: Int = Math::max(10, 20)

// System class
val time: Long = System::currentTimeMillis()
val property: String = System::getProperty("os.name")

// Integer parsing
val number: Int = JInteger::parseInt("42")
```

<!-- en: 79d0f9f177 -->
### Klassenliterale

`Type::class` ist das `java.lang.Class`-Objekt des Typs, wie `String.class` in Java:

```onion
val c: Class[String] = String::class
println(c.getName())                        // "java.lang.String"
println(java.util.ArrayList::class)         // "class java.util.ArrayList"
println(Map.Entry::class.getName())         // "java.util.Map$Entry"
```

- Der Typ ist `Class[T]`. Eine generische Klasse ergibt ihre rohe Klasse: `List::class` ist `List.class` in Java.
- Ein Basistyp ergibt seine Wrapper-Klasse: `Int::class` ist `java.lang.Integer`. Für die primitive Klasse (`int.class`) verwenden Sie `JInteger::TYPE`.
- Der Wert ist eine Konstante (eine einzige `ldc`-Anweisung), zur Laufzeit wird also keine Klasse über ihren Namen gesucht.

<!-- en: 6d9d531eb2 -->
### Methodenverkettung

```onion
import { java.lang.StringBuilder; }

val result: String = new StringBuilder("Hello")
  .append(" ")
  .append("World")
  .append("!")
  .toString()

println(result)  // "Hello World!"
```

<!-- en: bfd71b29fd -->
## Mit Java-Collections arbeiten

<!-- en: a64a38458a -->
### ArrayList

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "Apple"     // << operator for add()
list << "Banana"
list << "Cherry"

foreach fruit: String in list {
  println(fruit)
}

val first: String = list.get(0) as String
val size: Int = list.size()
```

<!-- en: 578d2ca279 -->
### HashMap

```onion
import { java.util.HashMap; }

val map: HashMap[String, Object] = new HashMap[String, Object]()
map.put("name", "Alice")
map.put("age", 30)
map.put("city", "Tokyo")

val name: String = map.get("name") as String
val age: Int = map.get("age") as Int

val hasKey: Boolean = map.containsKey("name")
```

<!-- en: 62910892f1 -->
### HashSet

```onion
import { java.util.HashSet; }

val set: HashSet[String] = new HashSet[String]()
set.add("red")
set.add("green")
set.add("blue")
set.add("red")  // Duplicate, won't be added

println(set.size())  // 3
```

<!-- en: 1e715f23e9 -->
## Java-Interfaces implementieren

<!-- en: 666f847c5f -->
### Beispiel: ActionListener

```onion
import {
  java.awt.event.ActionListener;
  java.awt.event.ActionEvent;
  javax.swing.JButton;
}

class MyButtonHandler conforms ActionListener {
  public:
    def actionPerformed(event: ActionEvent): void {
      println("Button clicked!")
      val source: JButton = event.getSource() as JButton
      println("Button text: " + source.getText())
    }
}

val button: JButton = new JButton("Click me")
val handler: MyButtonHandler = new MyButtonHandler
button.addActionListener(handler)
```

<!-- en: 9ba35cfcf5 -->
### Beispiel: Runnable

```onion
import { java.lang.Runnable; }

class MyTask conforms Runnable {
  val name: String

  public:
    def this(n: String) {
      this.name = n
    }

    def run: void {
      println("Task " + this.name + " is running")
    }
}

val task: MyTask = new MyTask("Background Task")
val thread: Thread = new Thread(task)
thread.start()
```

Für ein Interface mit einer einzigen abstrakten Methode genügt ein Lambda:

```onion
val thread: Thread = new Thread(() -> println("Task is running"))
thread.start()
```

Bei mehreren Methoden, oder um eine Java-Klasse zu erweitern, implementieren Sie an Ort und Stelle, wie es anonyme Klassen in Java tun ([Einzelheiten](inheritance.md#implementing-on-the-spot)):

```onion
import { java.util.* }

val recent = new LinkedHashMap[String, Int](16, 0.75f, true) {
  override def removeEldestEntry(e: Map.Entry[String, Int]): Boolean = size() > 2
}
recent["a"] = 1
recent["b"] = 2
recent["c"] = 3
println(recent)   // {b=2, c=3}
```

<!-- en: 100381a548 -->
### Beispiel: Comparable

```onion
import { java.lang.Comparable; }

class Person conforms Comparable[Object] {
  val name: String
  val age: Int

  public:
    def this(n: String, a: Int) {
      this.name = n
      this.age = a
    }

    def compareTo(other: Object): Int {
      val otherPerson: Person = (other as Person)
      return this.age - otherPerson.age
    }
}
```

<!-- en: d5af1247f1 -->
### Ein Ergebnis, das null sein kann

Eine Java-Methode sagt nicht, ob sie null zurückgeben kann; Ihre Methode darf es also sagen:

```onion
class Lookup conforms java.util.concurrent.Callable[String] {
public:
  override def call(): String? = System::getenv("EDITOR")
}
```

<!-- en: 42a6f908f0 -->
## Java-Klassen erweitern

<!-- en: 1e8bb86c06 -->
### Beispiel: JFrame

```onion
import {
  javax.swing.JFrame;
  javax.swing.JButton;
  java.awt.FlowLayout;
}

class MyWindow extends JFrame {
  public:
    def this {
      setTitle("My Window")
      setSize(400, 300)
      setLayout(new FlowLayout())

      val button: JButton = new JButton("Click me")
      add(button)

      setDefaultCloseOperation(JFrame::EXIT_ON_CLOSE)
      setVisible(true)
    }
}

val window: MyWindow = new MyWindow
```

<!-- en: f3e2d2b3fb -->
## Ein- und Ausgabe mit Java

<!-- en: c0ac54c090 -->
### Dateien lesen

```onion
import {
  java.io.File;
  java.io.FileReader;
  java.io.BufferedReader;
  java.io.IOException;
}

def readFile(filename: String): void {
  try {
    val reader: BufferedReader = new BufferedReader(
      new FileReader(filename)
    )

    var line: String? = null
    while (line = reader.readLine()) != null {
      println(line)
    }

    reader.close()
  } catch e: IOException {
    println("Error reading file: " + e.getMessage())
  }
}

readFile("data.txt")
```

<!-- en: ae6456e407 -->
### Dateien schreiben

```onion
import {
  java.io.FileWriter;
  java.io.BufferedWriter;
  java.io.IOException;
}

def writeFile(filename: String, content: String): void {
  try {
    val writer: BufferedWriter = new BufferedWriter(
      new FileWriter(filename)
    )

    writer.write(content)
    writer.newLine()
    writer.close()

    println("File written successfully")
  } catch e: IOException {
    println("Error writing file: " + e.getMessage())
  }
}

writeFile("output.txt", "Hello, World!")
```

<!-- en: c6fbc295e3 -->
## Oberflächen mit Java Swing

<!-- en: 67081a5376 -->
### Vollständige GUI-Anwendung

```onion
import {
  javax.swing.JFrame;
  javax.swing.JButton;
  javax.swing.JTextField;
  javax.swing.JPanel;
  java.awt.BorderLayout;
  java.awt.event.ActionListener;
  java.awt.event.ActionEvent;
}

class CalculatorApp extends JFrame conforms ActionListener {
  val textField: JTextField
  var currentValue: Double

  public:
    def this {
      setTitle("Simple Calculator")
      setSize(300, 200)
      setLayout(new BorderLayout())

      this.textField = new JTextField()
      add(this.textField, BorderLayout::NORTH)

      val panel: JPanel = new JPanel()
      val button: JButton = new JButton("Calculate")
      button.addActionListener(this)
      panel.add(button)

      add(panel, BorderLayout::CENTER)

      this.currentValue = 0.0
      setDefaultCloseOperation(JFrame::EXIT_ON_CLOSE)
      setVisible(true)
    }

    def actionPerformed(event: ActionEvent): void {
      val text: String = this.textField.getText()
      println("Calculating: " + text)
    }
}

val app: CalculatorApp = new CalculatorApp
```

<!-- en: 9fe479f218 -->
## Typumwandlung

<!-- en: dca195f942 -->
### Objekte umwandeln

Mit dem Operator `as` wandeln Sie Java-Objekte um:

```onion
val obj: Object = "Hello"
val str: String = (obj as String)

val list: ArrayList[String] = new ArrayList[String]()
list.add("Item")
val item: String = list.get(0) as String
```

<!-- en: 4e2e08d0f8 -->
### Zahlen umwandeln

```onion
val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int

val longValue: Long = 123456789L
val intValue: Int = (longValue as Int)
```

<!-- en: 97670967f1 -->
## Häufig verwendete Java-Klassen

<!-- en: 11023d046a -->
### Zeichenkettenoperationen

```onion
val text: String = "Hello, World!"
val upper: String = text.toUpperCase()
val lower: String = text.toLowerCase()
val length: Int = text.length()
val sub: String = text.substring(0, 5)
val contains: Boolean = text.contains("World")
```

<!-- en: 3b501dc3a9 -->
### Integer und Long

```onion
// Parsing
val i: Int = JInteger::parseInt("42")
val l: Long = JLong::parseLong("1234567890")

// Conversion
val iStr: String = JInteger::toString(42)
val lStr: String = JLong::toString(1234567890L)

// Min/Max
val max: Int = JInteger::MAX_VALUE
val min: Int = JInteger::MIN_VALUE
```

<!-- en: c4a44df7c1 -->
### Mathematische Operationen

```onion
val abs: Int = Math::abs(-10)        // 10
val ceil: Double = Math::ceil(3.14)   // 4.0
val floor: Double = Math::floor(3.14) // 3.0
val round: Long = Math::round(3.14)   // 3
val pow: Double = Math::pow(2.0, 3.0) // 8.0
```

<!-- en: 11e01bf87e -->
## Nächste Schritte

- [Klassen und Objekte](classes-and-objects.md) - Objektorientierung in Onion
- [Vererbung](inheritance.md) - Java-Klassen erweitern
- [Objektorientierte Beispiele](../examples/oop.md) - Beispiele aus der Praxis
