<!-- en: cc47cf2bc1 -->
# Ikhtisar Bahasa

**Skrip yang tumbuh menjadi program.** Onion adalah bahasa bertipe statis yang berjalan di JVM dan memanggil Java secara langsung.

Jika Anda pernah menulis Java, Kotlin, atau Scala, sebagian besar halaman ini akan terasa akrab: kelas, antarmuka, generik, dan lambda bekerja seperti yang Anda harapkan. Halaman ini membahasnya dengan cepat agar Anda segera sampai ke bagian yang berbeda.

<!-- en: a4292f086d -->
## Untuk apa Onion

Onion ditujukan untuk program yang dimulai kecil dan mungkin tidak akan tetap kecil. Bahasanya sama pada setiap ukuran:

| Tahap | Yang Anda lakukan | Yang Anda dapatkan |
|---|---|---|
| Skrip | `onion report.on` | Satu berkas yang diperiksa tipenya; `main` yang bertipe memberinya opsi dan `--help` |
| Proyek | `onion init`, `onion test`, `onion add` | Beberapa berkas, tes, pustaka Maven |
| Rilis | `onion package` | Satu jar yang berjalan hanya dengan Java |

Lihat [Penulisan Skrip](scripting.md) untuk tahap pertama dan [CLI Proyek](../tools/project-cli.md) untuk dua tahap lainnya.

<!-- en: 161115a6e2 -->
## Membaca data dari luar

Skrip maupun layanan sama-sama membaca teks dari luar. Kebanyakan bahasa hanya menyerahkan sebuah `String` di perbatasan (satu baris log, isi JSON, argumen baris perintah) dan menyerahkan sisanya kepada Anda. Onion meminta Anda menggambarkan perbatasan itu satu kali, lalu menurunkan pembacaan, penulisan, pelaporan kegagalan, dan CLI dari satu gambaran tersebut.

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}

val each = file"access.log".eachLine(Access::common())
val rows = Outcome::values(each)      // the lines that read
val bad  = Outcome::defects(each)     // the ones that didn't, with line numbers
```

Log seribu baris dengan lima baris rusak memberi Anda 995 baris **dan** kelima baris yang tidak terbaca. Kebanyakan alat memberi Anda 995 baris tanpa tanda bahwa lima lainnya pernah ada.

Gagasan itu dibahas dalam [Shape](shapes.md). Semua yang ada di bawah ini adalah bagian bahasa yang biasa.

<!-- en: acae06ca32 -->
## Tujuan rancangan

1. **Satu bahasa untuk setiap ukuran** - skrip menjadi proyek tanpa ditulis ulang
2. **Keamanan tipe statis** - temukan kesalahan saat kompilasi sambil tetap ringkas
3. **Batas yang jujur** - kegagalan membaca data dari luar adalah nilai yang menyatakan di mana dan mengapa
4. **Interoperabilitas Java** - gunakan pustaka Java apa pun tanpa pembungkus
5. **Diperiksa saat build** - predikat bertanda `ensures result` dijalankan selama kompilasi
6. **Kinerja JVM** - lingkungan yang matang, tanpa mesin virtual lain yang perlu dipasang

<!-- en: 151398199e -->
## Karakteristik Bahasa

<!-- en: aafcba754a -->
### Bertipe Statis

Setiap variabel dan ekspresi memiliki tipe yang diketahui saat kompilasi:

```onion
val name = "Alice"          // inferred as String
val age: Int = 30
val scores = [95, 87, 91]   // inferred as List[Int]
```

Sistem tipenya mencakup:
- Tipe primitif: `Int`, `Long`, `Double`, `Float`, `Boolean`, `Byte`, `Short`, `Char`
- Tipe referensi: kelas dan antarmuka
- Tipe array: `Type[]`
- Tipe null: penanganan khusus untuk nilai `null`
- Tipe dasar terbawah: `Nothing` untuk ekspresi yang tidak kembali

<!-- en: 1c93b55d80 -->
### Berorientasi Objek

Onion sepenuhnya mendukung pemrograman berorientasi objek:

```onion
class Animal {
  val name: String

  public:
    def this(n: String) {
      this.name = n
    }

    def speak: String {
      return "Some sound"
    }
}

class Dog(n: String) extends Animal(n) {
  public:
    def speak: String {
      return "Woof!"
    }
}
```

Fitur:
- **Kelas** - Pembungkusan data dan perilaku
- **Pewarisan** - Pewarisan dari satu kelas, implementasi banyak antarmuka
- **Polimorfisme** - Overriding dan overloading metode
- **Kendali akses** - Visibilitas publik atau privat
- **Antarmuka** - Kontrak abstrak

<!-- en: 9a23d6d805 -->
### Unsur Fungsional

Meskipun terutama berorientasi objek, Onion memiliki fitur pemrograman fungsional:

```onion
// Lambda expressions
val filter: (Int) -> Boolean = (x: Int) -> { return x > 10; }

// Closures
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1;
    return count;
  };
}

val counter: () -> Int = makeCounter()
println(counter())  // 1
println(counter())  // 2
```

Fitur:
- **Ekspresi lambda** - Fungsi anonim dengan sintaks `(params) -> { body }`
- **Closure** - Fungsi yang menangkap variabel dari cakupan yang melingkupinya
- **Fungsi kelas satu** - Fungsi sebagai nilai melalui antarmuka `Function0` sampai `Function10`

<!-- en: cfb1f49d72 -->
### Target JVM

Onion dikompilasi langsung menjadi bytecode JVM:

- Berkas `.class` hasil kompilasi adalah kelas JVM standar
- Dapat dikemas dalam JAR bersama kelas Java
- Mewarisi karakteristik kinerja JVM
- Akses ke seluruh ekosistem Java

<!-- en: fe13ae686a -->
### Interoperabilitas Java

Akses langsung dan mulus ke Java:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
  javax.swing.JFrame;
}

val list: ArrayList[String] = new ArrayList[String]()
val map: HashMap[String, String] = new HashMap[String, String]()
val window: JFrame = new JFrame("Title")
```

Poin penting:
- Impor kelas Java dengan `import { }`
- Buat objek Java dengan `new`
- Panggil metode Java seperti biasa
- Implementasikan antarmuka Java
- Perluas kelas Java
- Gunakan `::` untuk mengakses metode statis

<!-- en: 497e26b67d -->
## Model Kompilasi

Kompilator Onion memakai arsitektur bertahap:

```
Source Code (.on)
    ↓
[Parsing] - Tokens and grammar → Untyped AST
    ↓
[Rewriting] - Normalization → Transformed AST
    ↓
[Type Checking] - Type inference & validation → Typed AST
    ↓
[Code Generation] - ASM bytecode generation → .class files
```

<!-- en: 85c0c2ea0f -->
### Cara Kompilasi

1. **Kompilasi berkas** (`onionc`) - Menghasilkan berkas `.class`
2. **Menjalankan skrip** (`onion`) - Mengompilasi ke memori dan langsung menjalankannya
3. **REPL interaktif** (`onion repl`) - Mengevaluasi ekspresi secara interaktif

<!-- en: 05a2f2643c -->
## Sorotan Sintaks

<!-- en: 9ef152a93b -->
### Field dengan `val` / `var`

Deklarasikan field dengan `val` (tidak dapat diubah) atau `var` (dapat diubah) dan akses melalui `this.field`:

```onion
class Counter {
  var count: Int

  public:
    def increment: void {
      this.count = this.count + 1
    }
}
```

<!-- en: 70c2006c7e -->
### Anotasi Tipe dengan `:`

Tipe ditulis setelah titik dua. Deklarasi lokal boleh menghilangkan tipe jika ada nilai awal:

```onion
val variable: Type = value
val inferred = value
def method(param: Type): ReturnType { }
```

<!-- en: a903e9c544 -->
### Akses Statis dengan `::`

Metode dan field statis memakai `::`:

```onion
println("Hello")
Math::random()
System::out.println("Java style")
```

Impor statis bawaan membuat anggota beberapa kelas tersedia tanpa `::` (misalnya `println("Hello")` dari `onion.IO`). Kumpulan bawaan ini sengaja dibuat sempit: hanya fungsi pembantu murni, ditambah `onion.IO` sebagai satu-satunya pengecualian untuk konsol. Dengan begitu, baris yang memiliki efek langsung terlihat: `Files::readText`, `Http::get`, `DateTime::now`, dan `System::exit` harus ditulis dengan nama kelasnya, atau diimpor secara eksplisit dengan `import { onion.Files::* }` (seluruh kelas) atau `import { java.lang.System::exit }` (satu anggota). Daftarnya ada di `src/main/resources/onion/default-static-imports.txt`.

<!-- en: 96a9e816ba -->
### Konversi Tipe dengan `as`

Ekspresi konversi tipe memakai operator `as`:

```onion
val x: Double = 3.14
val y: Int = (x as Int)  // Cast to Int

val obj: Object = "string"
val str: String = (obj as String)  // Cast to String
```

<!-- en: 21722a4357 -->
### Pencocokan Pola dengan `match`

Pencocokan pola bergaya switch:

```onion
value match {
  case 1 | 2 | 3 =>
    println("Small")
  case 4 | 5 | 6 =>
    println("Medium")
  case _ =>
    println("Large")
}
```

<!-- en: 52ac9e56ee -->
## Apa Bedanya dengan Java?

| Fitur | Java | Onion |
|---------|------|-------|
| Deklarasi field | `Type field` | `val/var field: Type` |
| Deklarasi variabel | `Type variable` | `val/var variable[: Type] = value` |
| Akses statis | `Class.method()` | `Class::method()` |
| Konversi tipe | `(Type) value` | `value as Type` |
| Sintaks lambda | `(x) -> x + 1` | `x -> x + 1` |
| Pencocokan pola | `switch` (Java 14+) | `match` |
| Menambahkan ke list | `list.add(x)` | `list << x` |

<!-- en: f479f095ff -->
## Batasan Saat Ini

1. **Ketangguhan** - Kompilator menjaga standar tanpa crash dan tanpa salah kompilasi melalui fuzzer mutasi, kumpulan contoh yang pernah menyebabkan crash, dan tes kebenaran kode yang dihasilkan; jika Anda tetap menemukan crash atau salah kompilasi, laporkan dengan contoh sekecil mungkin
2. **Generik dengan penghapusan tipe** - Tidak ada informasi tipe saat program berjalan; argumen tipe bersifat invarian (tanpa variansi atau wildcard)
3. **Optimisasi panggilan ekor** - Mencakup rekursi langsung dan rekursi timbal balik, bukan gaya continuation-passing secara umum
4. **Diagnostik** - Beberapa kesalahan dilaporkan lebih lambat daripada idealnya

Contoh di direktori `run/` sudah diverifikasi dapat dikompilasi dan berjalan dengan benar.

<!-- en: 09b2a7b422 -->
## Langkah Berikutnya

- [Sintaks Dasar](basic-syntax.md) - Pelajari dasar-dasarnya
- [Kelas dan Objek](classes-and-objects.md) - Pemrograman berorientasi objek
- [Interoperabilitas Java](java-interop.md) - Bekerja dengan pustaka Java
