<!-- en: 1b80019c20 -->
# Mulai Cepat

Panduan ini membahas fitur-fitur penting Onion agar Anda cepat produktif.

<!-- en: 60cd8713c2 -->
## Variabel dan Tipe

Onion bertipe statis. Deklarasi lokal `val` / `var` boleh menyertakan anotasi tipe, atau menghilangkannya jika ada nilai awal:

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
## Alur Kendali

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
### Perulangan While

```onion
var i: Int = 0
while i < 5 {
  println(i)
  i = i + 1
}
```

<!-- en: 387dcc6b5a -->
### Perulangan For

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println("Count: " + i)
}
```

<!-- en: e8f96be3f1 -->
### Perulangan Foreach

```onion
val names: java.util.List[String] = ["Alice", "Bob", "Charlie"]
foreach name: String in names {
  println("Hello, " + name)
}
```

<!-- en: 8ad39685c3 -->
### Match (Pencocokan Pola)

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
## Fungsi

<!-- en: 5551b8c5bd -->
### Fungsi Dasar

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("World")
println(message)
```

<!-- en: ef684bfe77 -->
### Ekspresi Lambda

```onion
// Lambda syntax: (params) -> { body }
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val result: Int = add(5, 3)  // 8
println(result)
```

<!-- en: 6700d53fb5 -->
### Fungsi dengan Beberapa Parameter

```onion
def multiply(a: Int, b: Int): Int = a * b

println(multiply(6, 7))  // 42
```

<!-- en: 6985cd4223 -->
## List dan Map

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

Pipeline sudah tersedia, jadi Anda jarang memerlukan indeks:

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

Pustaka standar menerima dan mengembalikan list. Array ada untuk berkomunikasi dengan Java, seperti `main(args: String[])` dan `byte[]`; array memakai `.length` di tempat list memakai `.size`.

<!-- en: 42b1456afd -->
## Kelas dan Objek

<!-- en: 68d284783b -->
### Kelas Dasar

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

Hal-hal penting:
- Field diakses melalui `this.field`
- Anggota bersifat privat secara bawaan
- Gunakan `public:` untuk menandai anggota publik
- `def this` mendeklarasikan konstruktor

<!-- en: 7f72ddf620 -->
### Pewarisan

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

Sintaks:
- `class Child extends Parent` - memperluas sebuah kelas
- `class Impl conforms Interface` - mengimplementasikan sebuah antarmuka
- `class Multi extends Parent conforms Interface` - keduanya
- `forward val m: Interface` - mengimplementasikan `Interface` secara otomatis dengan mendelegasikannya ke `m`

<!-- en: b5ca04976f -->
## Interoperabilitas Java

Onion dapat memakai pustaka Java dengan mulus:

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
### Kelas Java yang Umum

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
## Penanganan Eksepsi

```onion
try {
  val value: Int = JInteger::parseInt("not a number")
  println(value)
} catch e: NumberFormatException {
  println("Invalid number format: " + e.getMessage)
}
```

<!-- en: 7d8adcd05c -->
## Konversi Tipe

Gunakan kata kunci `as` untuk mengubah tipe. Saat dirangkai dengan panggilan metode, gunakan tanda kurung:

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
## Sistem Modul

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
## Shape: membaca data yang berantakan

Inilah bagian Onion yang tidak seperti bahasa-bahasa di atas. Klausa `shape` menjelaskan bagaimana teks dan record saling berpadanan, dan kedua arah berasal dari satu penjelasan itu:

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

Pembacaan mengembalikan sebuah `Outcome`: sebuah nilai, atau **setiap** alasan mengapa nilai itu tidak ada:

```onion
val o = Pt::text().parse("3,x")
if o.isOk() { println(o.get().x()) }
else        { println(o.describe()) }
// <input>:1: : expected match of /(-?\d+),(-?\d+)/, found 3,x
```

Sebuah kegagalan tahu dari mana asalnya dan apa yang diharapkannya. `null` tidak bisa memberi tahu keduanya.

Saat membaca banyak baris, baris yang gagal disimpan, bukan dibuang:

```onion
val each = file"points.txt".eachLine(Pt::text())
println(Outcome::values(each).size + " read, " + Outcome::defects(each).size + " not")
```

`ensures result` di atas bukan komentar. Kompilator menjalankan `roundtrip` dengan nilai sampel saat build, dan jawaban false adalah kesalahan kompilasi. Lihat [panduan Shape](../guide/shapes.md).

<!-- en: 3985b147e9 -->
## Langkah Berikutnya

- [Shape](../guide/shapes.md) - Bagian yang berbeda: batas, `Outcome`, keterbalikan
- [Panduan Bahasa](../guide/overview.md) - Mendalami fitur-fitur bahasa
- [Contoh](../examples/overview.md) - Program contoh lengkap lainnya
- [Referensi Alat](../tools/compiler.md) - Pelajari opsi-opsi kompilator
