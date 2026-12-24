<!-- en: 611c736645 -->
# Interopérabilité avec Java

L'intégration directe avec Java est l'un des grands atouts d'Onion. Vous pouvez utiliser n'importe quelle bibliothèque Java dans votre code Onion.

<!-- en: 1d70900ba9 -->
## Importer des classes Java

<!-- en: fb11bb5b50 -->
### L'instruction import

Utilisez l'instruction `import` pour importer des classes Java :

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
### Plusieurs importations

Regroupez les importations liées :

```onion
import {
  java.io.File;
  java.io.FileReader;
  java.io.BufferedReader;
  java.io.IOException;
}
```

<!-- en: ff0cb2be36 -->
### Noms complets

Vous pouvez utiliser des noms complets sans rien importer :

```onion
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
val file: java.io.File = new java.io.File("data.txt")
```

Cela vaut aussi pour les membres et méthodes statiques : appelez-les directement avec `::` sur le nom de classe pointé, sans importation :

```onion
val m: Int = java.lang.Math::max(3, 7)             // 7
val s: String = java.lang.Integer::toString(255)   // "255"
val mx: Int = java.lang.Integer::MAX_VALUE         // 2147483647
```

Un mot-clé de type de base (`Long`, `Int`, `Double`, etc.) peut aussi recevoir un appel statique ; il désigne sa classe enveloppe :

```onion
val s: String = Long::toString(42L)     // "42"  (java.lang.Long)
val n: Int = Int::parseInt("7")         // 7     (java.lang.Integer)
val mx: Long = Long::MAX_VALUE          // 9223372036854775807
```

**Attention :** cela ne fonctionne qu'avec le mot-clé seul. Un chemin *complet* terminé par un mot-clé, `java.lang.Long::toString(42L)`, n'est pas accepté par la syntaxe (le segment `Long` est un mot-clé, et non un identificateur). Utilisez la forme `Long::` ci-dessus, ou importez la classe sous un alias :

```onion
import { java.lang.Long as JLong; }

val s: String = JLong::toString(42L)  // "42"
```

<!-- en: 0f4779a485 -->
## Importations statiques

Importez des méthodes statiques de classes Java pour les appeler sans le nom de la classe :

```onion
import { java.lang.Math::max; }

println(max(10, 20))  // 20
```

Vous pouvez aussi importer tous les membres statiques d'une classe :

```onion
import { java.lang.Math }

println(max(10, 20))
println(min(10, 20))
println(abs(-7))
```

Combinez dans un même bloc des importations de types et de méthodes statiques précises :

```onion
import {
  java.util.ArrayList;
  java.lang.Math::abs;
}

val xs = new ArrayList[Int]()
xs.add(abs(-5))
```

<!-- en: a3d142eeaa -->
## Créer des objets Java

<!-- en: 654aef2501 -->
### Appels de constructeur

Créez des objets Java avec le mot-clé `new` :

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
### Constructeur avec paramètres

```onion
import {
  java.io.File;
  java.awt.Dimension;
}

val file: File = new File("/path/to/file.txt")
val size: Dimension = new Dimension(800, 600)
```

<!-- en: 7682ce1c33 -->
## Appeler des méthodes Java

<!-- en: 12e2e8e781 -->
### Méthodes d'instance

Appelez normalement les méthodes des objets Java :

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
### Méthodes statiques

Utilisez `::` pour appeler des méthodes statiques :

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
### Littéraux de classe

`Type::class` est l'objet `java.lang.Class` du type, comme `String.class` en Java :

```onion
val c: Class[String] = String::class
println(c.getName())                        // "java.lang.String"
println(java.util.ArrayList::class)         // "class java.util.ArrayList"
println(Map.Entry::class.getName())         // "java.util.Map$Entry"
```

- Son type est `Class[T]`. Une classe générique donne sa classe brute : `List::class` est `List.class` en Java.
- Un type de base donne sa classe enveloppe : `Int::class` est `java.lang.Integer`. Pour la classe primitive (`int.class`), utilisez `JInteger::TYPE`.
- La valeur est une constante (une instruction `ldc`) ; aucune classe n'est donc recherchée par son nom à l'exécution.

<!-- en: 6d9d531eb2 -->
### Chaîner les appels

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
## Travailler avec les collections Java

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
## Implémenter des interfaces Java

<!-- en: 666f847c5f -->
### Exemple avec ActionListener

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
### Exemple avec Runnable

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

Pour une interface à une seule méthode abstraite, une lambda suffit :

```onion
val thread: Thread = new Thread(() -> println("Task is running"))
thread.start()
```

Pour plusieurs méthodes, ou pour étendre une classe Java, implémentez-la sur place, comme le font les classes anonymes de Java ([détails](inheritance.md#implementing-on-the-spot)) :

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
### Exemple avec Comparable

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
### Un résultat qui peut être null

Une méthode Java ne dit pas si elle peut renvoyer null ; la vôtre peut donc le dire :

```onion
class Lookup conforms java.util.concurrent.Callable[String] {
public:
  override def call(): String? = System::getenv("EDITOR")
}
```

<!-- en: 42a6f908f0 -->
## Étendre des classes Java

<!-- en: 1e8bb86c06 -->
### Exemple avec JFrame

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
## Entrées-sorties Java

<!-- en: c0ac54c090 -->
### Lire un fichier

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
### Écrire un fichier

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
## Interfaces graphiques avec Java Swing

<!-- en: 67081a5376 -->
### Application graphique complète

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
## Conversion de types

<!-- en: dca195f942 -->
### Convertir des objets

Utilisez l'opérateur `as` pour convertir des objets Java :

```onion
val obj: Object = "Hello"
val str: String = (obj as String)

val list: ArrayList[String] = new ArrayList[String]()
list.add("Item")
val item: String = list.get(0) as String
```

<!-- en: 4e2e08d0f8 -->
### Conversion numérique

```onion
val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int

val longValue: Long = 123456789L
val intValue: Int = (longValue as Int)
```

<!-- en: 97670967f1 -->
## Classes Java courantes

<!-- en: 11023d046a -->
### Opérations sur les chaînes

```onion
val text: String = "Hello, World!"
val upper: String = text.toUpperCase()
val lower: String = text.toLowerCase()
val length: Int = text.length()
val sub: String = text.substring(0, 5)
val contains: Boolean = text.contains("World")
```

<!-- en: 3b501dc3a9 -->
### Integer et Long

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
### Opérations mathématiques

```onion
val abs: Int = Math::abs(-10)        // 10
val ceil: Double = Math::ceil(3.14)   // 4.0
val floor: Double = Math::floor(3.14) // 3.0
val round: Long = Math::round(3.14)   // 3
val pow: Double = Math::pow(2.0, 3.0) // 8.0
```

<!-- en: 11e01bf87e -->
## Étapes suivantes

- [Classes et objets](classes-and-objects.md) - La programmation objet en Onion
- [Héritage](inheritance.md) - Étendre des classes Java
- [Exemples orientés objet](../examples/oop.md) - Des exemples concrets
