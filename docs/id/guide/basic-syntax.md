<!-- en: cd444f31cc -->
# Sintaks Dasar

Panduan ini membahas unsur sintaks dasar bahasa pemrograman Onion.

<!-- en: 5adaacd267 -->
## Komentar

Komentar ditulis seperti di C dan Java:

```onion
// Single-line comment

/*
 * Multi-line comment
 * Spans multiple lines
 */
```

<!-- en: e68ef70099 -->
## Variabel

<!-- en: cec8d298e8 -->
### Deklarasi Variabel

Variabel dideklarasikan dengan `val` (tidak dapat diubah) atau `var` (dapat diubah). Deklarasi lokal boleh menghilangkan tipe jika ada nilai awal; jika tidak, tulis tipenya:

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val price: Double = 19.99
val isActive: Boolean = true
```

Penugasan memperbarui variabel yang sudah ada; ia tidak mendeklarasikan variabel baru.

<!-- en: 539baab165 -->
### Konvensi Penamaan

- Nama variabel memakai camelCase: `firstName`, `totalCount`
- Nama kelas memakai PascalCase: `Person`, `Calculator`
- Field diakses melalui `this.field`

<!-- en: 0ecddfbb00 -->
## Tipe Primitif

Onion mendukung tipe primitif standar JVM:

| Tipe | Keterangan | Contoh |
|------|-------------|---------|
| `Int` | Bilangan bulat 32 bit | `42` |
| `Long` | Bilangan bulat 64 bit | `42L` |
| `Double` | Bilangan titik mengambang 64 bit | `3.14` |
| `Float` | Bilangan titik mengambang 32 bit | `3.14f` |
| `Boolean` | true atau false | `true`, `false` |
| `Char` | Satu karakter | `'A'` |
| `Byte` | Bilangan bulat 8 bit | `127` |
| `Short` | Bilangan bulat 16 bit | `1000` |

<!-- en: 21c8d3ed4c -->
## Literal

<!-- en: 8f0a5f2ffa -->
### Literal String

```onion
val greeting: String = "Hello, World!"
val multiline: String = "Line 1\nLine 2\nLine 3"
val withQuotes: String = "She said \"Hello\""
```

<!-- en: f10f5ce3bc -->
### Literal Numerik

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

Garis bawah mengelompokkan digit dalam literal numerik apa pun:

```onion
val million = 1_000_000
val mask = 0xFF_FF
val flags = 0b1010_1010
val precise = 1_234.5
```

<!-- en: 19b7c161e6 -->
### Literal Karakter

```onion
val letter: Char = 'A'
val newline: Char = '\n'
val tab: Char = '\t'
```

<!-- en: c9c81d809b -->
### Literal Boolean

```onion
val isTrue: Boolean = true
val isFalse: Boolean = false
```

<!-- en: 9b8083ba20 -->
### Literal Null

```onion
val nullable: String? = null   // null needs a nullable type (W0012 otherwise)
```

<!-- en: e844bf426f -->
## Operator

<!-- en: d827676d34 -->
### Operator Aritmetika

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
### Operator Perbandingan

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
### Operator Logika

```onion
val a: Boolean = true
val b: Boolean = false

a && b  // false (logical AND)
a || b  // true  (logical OR)
!a      // false (logical NOT)
```

<!-- en: 9f815a4008 -->
### Operator Penugasan

```onion
var x: Int = 10

x = 20       // Simple assignment
x += 5       // Add and assign
x -= 3       // Subtract and assign
x *= 2       // Multiply and assign
```

<!-- en: 960869a9b6 -->
### Penambahan/Pengurangan Satu

```onion
var count: Int = 0
count++      // 1
count--      // 0
```

<!-- en: 49522c30ca -->
### Operator Konversi Tipe

Kata kunci `as` melakukan konversi tipe. Jika dilanjutkan dengan panggilan metode, gunakan tanda kurung:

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
### Operator Penambahan List

Operator `<<` menambahkan elemen ke list:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"
```

Pada `StringBuilder`, `sb << "text"` sama dengan `sb.append("text")`.

<!-- en: 370d505098 -->
## List dan Map

Tulis list di antara kurung siku. Inilah yang paling sering Anda pakai: pustaka standar menerima dan mengembalikan list, tidak pernah array.

```onion
val colors = ["red", "green", "blue"]
val scores = [95.5, 87.3, 91.0]
val empty: List[String] = []          // annotate when there is nothing to infer from
```

Baca dan tulis elemen dengan `[]`, dan tanyakan ukurannya dengan `.size`:

```onion
val first = colors[0]      // "red"
val n = colors.size        // 3
```

Literal map memasangkan kunci dengan nilai:

```onion
val ages = ["alice": 30, "bob": 25]
val lookup = ages["alice"]            // 30
val nothing: Map[String, Int] = [:]   // the empty map
```

List sudah dilengkapi pipeline, jadi Anda jarang memerlukan indeks:

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

Lihat [Koleksi](collections.md) untuk selengkapnya.

<!-- en: 38e2caa951 -->
### Array

Array memang ada, tetapi Anda hanya memerlukannya di satu tempat: berbicara dengan Java. Kasus yang umum adalah `main(args: String[])`, `byte[]` untuk I/O biner, dan varargs.

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val length: Int = buffer.length   // .length, not .size — arrays are the Java type
```

`args.toList` mengubah array menjadi list ketika Anda ingin memakai pipeline lagi.

<!-- en: 0c077656c3 -->
## Ekspresi

<!-- en: de218e72f2 -->
### Ekspresi Aritmetika

```onion
val result: Int = (10 + 5) * 2 - 3  // 27
val average: Double = (10 + 20 + 30) / 3.0
```

<!-- en: 3e077f50a5 -->
### Penggabungan String

```onion
val firstName: String = "Alice"
val lastName: String = "Smith"
val fullName: String = firstName + " " + lastName

val age: Int = 30
val message: String = "I am " + age + " years old"
```

<!-- en: 908c534a10 -->
### Pemanggilan Metode

```onion
// Static method call
println("Hello")

// Instance method call
val text: String = "hello"
val upper: String = text.toUpperCase()
val len: Int = text.length
```

<!-- en: dc8be68e44 -->
### Pembuatan Objek

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
val array: String[] = new String[10]
val grid: Int[][] = new Int[2][3]    // 2 rows of 3
val rows: Int[][] = new Int[3][]     // 3 rows, each null until assigned
rows[0] = new Int[5]
```

<!-- en: 8f9ed94d94 -->
## Unsur Blok

<!-- en: 3696e3efff -->
### Ekspresi di Dalam Blok

Ekspresi apa pun dapat muncul langsung di dalam blok:

```onion
println("Hello")
var x: Int = 10
x = x + 1
```

<!-- en: e3a0c4c627 -->
### Ekspresi Blok

Blok diapit kurung kurawal:

```onion
{
  val temp: Int = 5
  println(temp)
  // temp is only visible in this block
}
```

<!-- en: e46e696e3c -->
## Cakupan dan Visibilitas

<!-- en: 8b461c4c61 -->
### Variabel Lokal

Variabel yang dideklarasikan dalam metode atau blok hanya berlaku di cakupan itu:

```onion
def method: void {
  val local: Int = 10
  // local is only visible here
}
```

<!-- en: f21919d478 -->
### Field

Field dideklarasikan dengan `val` / `var` dan diakses melalui `this.field`:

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
### Pengubah Akses

Secara bawaan, anggota bersifat privat. Gunakan `public:` untuk menandai anggota publik:

```onion
class Person {
  val ssn: String = "000-00-0000"  // Private by default

  public:
    val name: String = "Alice"  // Public

    def getName: String = this.name  // Public method
}
```

<!-- en: 2354489eaa -->
## Antarmuka

Antarmuka mendeklarasikan tanda tangan metode tanpa isi. Seluruh antarmuka dapat ditulis pada satu baris, dan metode tanpa isi boleh diikuti `}` penutup pada baris yang sama:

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
## Sistem Modul

<!-- en: ad86c77e93 -->
### Pernyataan Impor

Impor kelas Java untuk dipakai dalam kode Onion Anda:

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
### Nama Lengkap

Anda juga dapat memakai nama lengkap tanpa mengimpor:

```onion
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
```

<!-- en: c5077a3cc8 -->
## Langkah Berikutnya

- [Variabel dan Tipe](variables-and-types.md) - Sistem tipe secara mendalam
- [Alur Kendali](control-flow.md) - Kondisi dan perulangan
- [Fungsi](functions.md) - Definisi fungsi dan lambda
