<!-- en: 611c736645 -->
# Interoperabilitas Java

Salah satu kekuatan utama Onion adalah bekerja mulus dengan Java. Anda dapat memakai pustaka Java apa pun langsung di kode Onion.

<!-- en: 1d70900ba9 -->
## Mengimpor Kelas Java

<!-- en: fb11bb5b50 -->
### Pernyataan import

Gunakan pernyataan `import` untuk mengimpor kelas Java:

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
### Beberapa Impor

Kelompokkan impor yang berkaitan:

```onion
import {
  java.io.File;
  java.io.FileReader;
  java.io.BufferedReader;
  java.io.IOException;
}
```

<!-- en: ff0cb2be36 -->
### Nama Lengkap

Anda dapat memakai nama lengkap tanpa mengimpor:

```onion
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
val file: java.io.File = new java.io.File("data.txt")
```

Ini juga berlaku untuk anggota dan metode statis: panggil langsung pada nama kelas bertitik dengan `::`, tanpa impor:

```onion
val m: Int = java.lang.Math::max(3, 7)             // 7
val s: String = java.lang.Integer::toString(255)   // "255"
val mx: Int = java.lang.Integer::MAX_VALUE         // 2147483647
```

Kata kunci tipe dasar (`Long`, `Int`, `Double`, dan seterusnya) juga boleh dipakai sebagai penerima statis; kata kunci itu mewakili kelas hasil boxing-nya:

```onion
val s: String = Long::toString(42L)     // "42"  (java.lang.Long)
val n: Int = Int::parseInt("7")         // 7     (java.lang.Integer)
val mx: Long = Long::MAX_VALUE          // 9223372036854775807
```

**Perhatian:** ini hanya berlaku untuk bentuk kata kunci sederhana. Jalur *lengkap* yang diakhiri kata kunci, seperti `java.lang.Long::toString(42L)`, tidak dapat diurai (bagian `Long` adalah kata kunci, bukan pengenal). Gunakan bentuk sederhana `Long::` di atas, atau impor kelasnya dengan alias:

```onion
import { java.lang.Long as JLong; }

val s: String = JLong::toString(42L)  // "42"
```

<!-- en: 0f4779a485 -->
## Impor Statis

Impor metode statis dari kelas Java agar dapat dipanggil tanpa kualifikasi:

```onion
import { java.lang.Math::max; }

println(max(10, 20))  // 20
```

Anda juga dapat mengimpor semua anggota statis sebuah kelas:

```onion
import { java.lang.Math }

println(max(10, 20))
println(min(10, 20))
println(abs(-7))
```

Campurkan impor tipe dan impor statis satu metode dalam blok yang sama:

```onion
import {
  java.util.ArrayList;
  java.lang.Math::abs;
}

val xs = new ArrayList[Int]()
xs.add(abs(-5))
```

<!-- en: a3d142eeaa -->
## Membuat Objek Java

<!-- en: 654aef2501 -->
### Memanggil Konstruktor

Buat objek Java dengan kata kunci `new`:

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
### Konstruktor dengan Parameter

```onion
import {
  java.io.File;
  java.awt.Dimension;
}

val file: File = new File("/path/to/file.txt")
val size: Dimension = new Dimension(800, 600)
```

<!-- en: 7682ce1c33 -->
## Memanggil Metode Java

<!-- en: 12e2e8e781 -->
### Metode Instans

Panggil metode pada objek Java seperti biasa:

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
### Metode Statis

Gunakan `::` untuk memanggil metode statis:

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
### Literal Kelas

`Type::class` adalah objek `java.lang.Class` dari tipe itu, seperti `String.class` di Java:

```onion
val c: Class[String] = String::class
println(c.getName())                        // "java.lang.String"
println(java.util.ArrayList::class)         // "class java.util.ArrayList"
println(Map.Entry::class.getName())         // "java.util.Map$Entry"
```

- Tipenya adalah `Class[T]`. Kelas generik memberikan kelas mentahnya: `List::class` adalah `List.class` di Java.
- Tipe dasar merujuk ke kelas hasil boxing-nya: `Int::class` adalah `java.lang.Integer`. Untuk kelas primitif (`int.class`), gunakan `JInteger::TYPE`.
- Nilainya berupa konstanta (satu instruksi `ldc`), jadi tidak ada kelas yang dicari berdasarkan nama saat program berjalan.

<!-- en: 6d9d531eb2 -->
### Merangkai Metode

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
## Bekerja dengan Koleksi Java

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
## Mengimplementasikan Antarmuka Java

<!-- en: 666f847c5f -->
### Contoh ActionListener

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
### Contoh Runnable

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

Untuk antarmuka dengan satu metode abstrak, lambda sudah cukup:

```onion
val thread: Thread = new Thread(() -> println("Task is running"))
thread.start()
```

Untuk beberapa metode, atau untuk memperluas kelas Java, implementasikan di tempat seperti kelas anonim Java ([rincian](inheritance.md#implementing-on-the-spot)):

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
### Contoh Comparable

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
### Hasil yang Mungkin Null

Metode Java tidak menyatakan apakah ia dapat mengembalikan null, jadi metode Anda boleh menyatakannya:

```onion
class Lookup conforms java.util.concurrent.Callable[String] {
public:
  override def call(): String? = System::getenv("EDITOR")
}
```

<!-- en: 42a6f908f0 -->
## Memperluas Kelas Java

<!-- en: 1e8bb86c06 -->
### Contoh JFrame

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
## I/O Java

<!-- en: c0ac54c090 -->
### Membaca Berkas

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
### Menulis Berkas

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
## GUI Java Swing

<!-- en: 67081a5376 -->
### Aplikasi GUI Lengkap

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
## Konversi Tipe

<!-- en: dca195f942 -->
### Mengonversi Objek

Gunakan operator `as` untuk mengonversi objek Java:

```onion
val obj: Object = "Hello"
val str: String = (obj as String)

val list: ArrayList[String] = new ArrayList[String]()
list.add("Item")
val item: String = list.get(0) as String
```

<!-- en: 4e2e08d0f8 -->
### Konversi Numerik

```onion
val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int

val longValue: Long = 123456789L
val intValue: Int = (longValue as Int)
```

<!-- en: 97670967f1 -->
## Kelas Java yang Umum

<!-- en: 11023d046a -->
### Operasi String

```onion
val text: String = "Hello, World!"
val upper: String = text.toUpperCase()
val lower: String = text.toLowerCase()
val length: Int = text.length()
val sub: String = text.substring(0, 5)
val contains: Boolean = text.contains("World")
```

<!-- en: 3b501dc3a9 -->
### Integer dan Long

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
### Operasi Matematika

```onion
val abs: Int = Math::abs(-10)        // 10
val ceil: Double = Math::ceil(3.14)   // 4.0
val floor: Double = Math::floor(3.14) // 3.0
val round: Long = Math::round(3.14)   // 3
val pow: Double = Math::pow(2.0, 3.0) // 8.0
```

<!-- en: 11e01bf87e -->
## Langkah Berikutnya

- [Kelas dan Objek](classes-and-objects.md) - Pemrograman berorientasi objek di Onion
- [Pewarisan](inheritance.md) - Memperluas kelas Java
- [Contoh](../examples/oop.md) - Contoh dunia nyata
