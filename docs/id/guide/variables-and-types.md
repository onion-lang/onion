<!-- en: 81688c829f -->
# Variabel dan Tipe

Onion adalah bahasa bertipe statis, artinya tipe setiap variabel ditentukan saat kompilasi.

<!-- en: a8bc8d5ab9 -->
## Anotasi Tipe

Deklarasi `val` / `var` lokal dan tingkat atas boleh menghilangkan tipe jika memiliki nilai awal. Field sebuah kelas hanya boleh menghilangkannya jika nilainya menyebutkan tipe, seperti `new T(...)` atau sebuah literal. Deklarasi tanpa nilai awal selalu memerlukan tipe:

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val height: Double = 5.8
```

<!-- en: 81438b58a8 -->
## Sistem Tipe

<!-- en: 6833dbbb5d -->
### Tipe Primitif

Onion mendukung semua tipe primitif JVM:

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
### Tipe Referensi

<!-- en: b952a1cbbd -->
#### Tipe String

```onion
val message: String = "Hello, World!"
val empty: String = ""
val multiline: String = "Line 1\nLine 2"
```

<!-- en: fcd6f4e79d -->
#### Tipe Kelas

Kelas Java atau Onion apa pun dapat dipakai sebagai tipe:

```onion
import {
  java.util.ArrayList;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val file: File = new File("data.txt")
```

<!-- en: f70bc322ae -->
#### Tipe Antarmuka

```onion
import {
  java.util.List;
  java.util.ArrayList;
}

val list: List[String] = new ArrayList[String]()  // Interface type
```

<!-- en: 24f58be676 -->
### Tipe List dan Map

Yang biasa Anda pakai adalah `List[T]` dan `Map[K, V]`; keduanya memiliki bentuk literal, jadi Anda jarang menulis tipenya:

```onion
val names = ["ann", "bo"]              // List[String], inferred
val ages  = ["ann": 30, "bo": 25]      // Map[String, Int], inferred

val empty: List[String] = []           // annotate when there is nothing to infer from
val blank: Map[String, Int] = [:]
```

Pustaka standar menerima dan mengembalikan list, jadi inilah tipe-tipe yang mengalir dalam program Anda.

<!-- en: f0536133f2 -->
### Tipe Array

Array dideklarasikan dengan `Type[]` dan terutama ada untuk berbicara dengan Java: `main(args: String[])`, `byte[]` untuk I/O biner, varargs:

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val n = buffer.length     // .length for an array, .size for a list
```

`args.toList` mengubahnya menjadi list ketika Anda ingin memakai pipeline lagi.

<!-- en: ca815a5208 -->
### Tipe Null dan Tipe Nullable

Literal `null` dapat diberikan ke tipe referensi. Agar lebih aman terhadap null, gunakan tipe nullable (`T?`):

```onion
// Traditional (allows null implicitly)
val maybeString: String = null
val maybeObject: Object = null

// Recommended: Explicit nullable types
val safeName: String? = null        // Clearly nullable
val definite: String = "hello"      // Cannot be null
val upper: Object? = safeName?.toUpperCase()  // Safe call
```

Lihat [Keamanan Null](null-safety.md) untuk penjelasan rinci tentang tipe nullable dan operator panggilan aman (`?.`).

<!-- en: 7dba8e4c01 -->
### Tipe Terbawah (Nothing)

`Nothing` adalah subtipe dari semua tipe dan dipakai untuk ekspresi yang tidak pernah kembali, seperti `return`, `throw`, `break`, dan `continue`.

<!-- en: 9fe479f218 -->
## Konversi Tipe

<!-- en: 7a55f9b963 -->
### Menggunakan Operator `as`

Ubah dari satu tipe ke tipe lain dengan operator `as`:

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
### Pelebaran Otomatis

Tipe numerik yang lebih kecil otomatis melebar ke yang lebih besar:

```onion
val i: Int = 42
val l: Long = i  // Int → Long (automatic)
val d: Double = l  // Long → Double (automatic)
```

<!-- en: 328f1e44ee -->
### Penyempitan Eksplisit

Konversi yang menyempitkan harus ditulis secara eksplisit:

```onion
val d: Double = 3.14
val i: Int = (d as Int)  // Must use an explicit cast
```

<!-- en: df1b6d5baa -->
## Kesesuaian Tipe

<!-- en: d5897ab911 -->
### Kesesuaian Penugasan

Sebuah nilai dapat diberikan ke variabel jika:

1. Tipenya persis sama
2. Tipe nilai adalah subtipe dari tipe variabel
3. Pelebaran otomatis berlaku (untuk tipe primitif)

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
## Cakupan Variabel

<!-- en: 73b57e1291 -->
### Variabel Lokal

Variabel yang dideklarasikan dalam metode atau blok:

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
### Field

Deklarasikan field dengan `val` / `var` dan akses melalui `this.field`:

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
### Variabel Statis

Anggota statis dimiliki oleh kelas, bukan oleh instans:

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
### Nilai Tingkat Atas dalam Beberapa Berkas

Berkas-berkas dalam satu proyek melihat `val` dan `var` tingkat atas satu sama lain lewat namanya, seperti halnya fungsi:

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

- **Berkas yang dijalankan** menghitung nilainya secara berurutan, di antara pernyataan lainnya.
- **Berkas lain** menghitung semua nilainya sekaligus, tepat sebelum fungsi, metode, atau kelas yang membaca salah satunya dipakai. Pernyataan lainnya tidak dijalankan, dan `args` kosong di sana.
- Nama milik berkas itu sendiri didahulukan. Nama yang dideklarasikan oleh dua berkas lain adalah E0002.
- Sebuah `var` dapat diubah dari berkas lain di `src/`. Tes di `tests/` hanya dapat membacanya.
- Jika dua nilai di berkas berbeda saling membutuhkan tipe, tulis tipe salah satunya: `val limit: Int = ...`.

Fungsi dan nilai dari pustaka yang sudah dikompilasi datang bersama modulnya. `var` miliknya hanya dapat dibaca:

```onion
import { geo.* }          // the library has `module geo`

println(area(3, 2))       // a top-level function of geo
println(names.size)       // a top-level value of geo
```

- Nama dari proyek Anda sendiri didahulukan, begitu pula impor statis. `max(1, 2)` tetap `Math::max`, yang diimpor setiap berkas; untuk milik pustaka, tulis `geoMain::max(1, 2)`.
- Nama yang dimiliki dua pustaka yang diimpor tidak akan ditemukan. Tulis kelasnya: `geoMain::area(3, 2)` untuk `area` di `geo.on`.
- `internal def` menjaga fungsi tetap berada di dalam modulnya.

<!-- en: 16601c5aae -->
## Inferensi Tipe

Onion menyimpulkan tipe `val` / `var` lokal atau tingkat atas dari nilai awalnya. Field sebuah kelas perlu ditulis tipenya, kecuali nilainya menyebutkan tipe, seperti `new T(...)` atau sebuah literal:

```onion
// With explicit type
val name: String = "Alice"

// Inferred from the initializer
val age = 30         // Int
var greeting = "Hi"  // String
```

<!-- en: debba09019 -->
## Deklarasi Penguraian

`val (a, b) = expr` mengikat nama ke komponen record menurut posisinya (atau ke `Map.Entry` melalui getKey/getValue). `var` membuat nama-nama itu dapat diubah. Nilai awal dievaluasi satu kali; jumlah yang tidak cocok adalah kesalahan kompilasi.

```onion
record Point(x: Int, y: Int)

val (a, b) = new Point(1, 2)   // a = 1, b = 2
var (mx, my) = new Point(7, 8)
mx = mx + 1
```

`List` dan array diuraikan menurut indeks. Jika lebih pendek daripada jumlah nama, exception dilempar:

```onion
val (key, value) = "name=Alice".split("=", 2)   // key = "name", value = "Alice"
```

`_` mengabaikan sebuah nilai, sesering yang diperlukan: `val (_, _, year) = date.split("/")`. `foreach` ([Alur Kendali](control-flow.md)) dan [trailing lambda](lambda-expressions.md#trailing-lambdas) menguraikan nilai dengan cara yang sama.

<!-- en: 770dc7d410 -->
## Tipe Generik (Generik Java)

Saat memakai tipe generik Java, tentukan parameter tipe dengan `[]`:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
}

val list: ArrayList[String] = new ArrayList[String]
val map: HashMap[String, Int] = new HashMap[String, Int]
```

<!-- en: b3a86918f8 -->
### Argumen Tipe Primitif

Argumen tipe boleh berupa tipe primitif (misalnya `Int`). Onion memakai penghapusan tipe JVM, sehingga argumen tipe primitif di-boxing dan di-unboxing pada batas panggilan:

```onion
val list: ArrayList[Int] = new ArrayList[Int]
list.add(1)
val x: Int = list.get(0)
```

<!-- en: 87b300482b -->
### Invariansi Argumen Tipe

Argumen tipe bersifat **invarian**: `Box[Dog]` *tidak* dapat diberikan ke `Box[Animal]` meskipun `Dog` adalah subtipe `Animal`. Ini mencegah pencemaran heap (jika tidak, lewat `Box[Animal]` bisa tersimpan sesuatu yang bukan `Dog`). Hanya parameterisasi yang identik yang sesuai:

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

Invariansi berlaku untuk *argumen* tipe; kelas generiknya sendiri tetap mengikuti aturan subtipe biasa (misalnya `ArrayList[String]` adalah `List[String]`).

<!-- en: 7cf480db6d -->
## Tipe Fungsi

Fungsi diwakili oleh antarmuka `Function0` sampai `Function10`:

```onion
val func: (Int) -> Int = (x: Int) -> { return x * 2; }
val result: Int = func(5)  // 10
```

Jika tipe fungsi yang dituju sudah diketahui, parameter lambda boleh menghilangkan tipe. Jika tipe fungsi tidak ditulis, tipe kembaliannya disimpulkan dari isinya.

- `Function0` - Tanpa parameter
- `Function1` - Satu parameter
- `Function2` - Dua parameter
- ... sampai `Function10`

<!-- en: 13405cb5bd -->
## Langkah Berikutnya

- [Keamanan Null](null-safety.md) - Tipe nullable dan operator panggilan aman
- [Alur Kendali](control-flow.md) - if, while, for, match
- [Fungsi](functions.md) - Definisi fungsi dan lambda
- [Kelas dan Objek](classes-and-objects.md) - Pemrograman berorientasi objek
