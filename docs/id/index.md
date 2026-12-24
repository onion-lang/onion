<!-- en: ad4656d842 -->
# Bahasa Pemrograman Onion

**Skrip yang tumbuh menjadi program.** Onion adalah bahasa bertipe statis yang berjalan di JVM dan memanggil Java secara langsung.

- **Mulai dengan satu berkas.** `onion hello.on` memeriksa tipenya lalu menjalankannya. Sebuah `main` yang bertipe sudah menjadi program baris perintah dengan `--help`.
- **Kembangkan menjadi proyek.** `onion init` menambahkan berkas manifes dan tes, dan `onion add` membawa pustaka Maven. Bahasanya tetap sama.
- **Serahkan hasilnya.** [`onion package`](tools/project-cli.md#onion-package) menulis satu jar yang berjalan hanya dengan Java.

<!-- en: 31c2a15e2b -->
## Fitur Utama

- **Bertipe Statis** - Temukan kesalahan saat kompilasi, dengan inferensi tipe lokal
- **Aman terhadap Null** - Tipe nullable (`T?`), panggilan aman (`?.`) dan indeks aman (`?[]`), Elvis (`?:`), penegasan bukan null (`!!`), smart cast, dan generik yang membedakan null
- **Tipe Data** - Record (generik, dapat diurai), enum yang membawa data, dan pencocokan pola yang diperiksa kelengkapannya atas hierarki sealed
- **Record Dua Arah** - Satu deklarasi `record ... from re"..." derive!(Json, Yaml)` menghasilkan penguraian dan pemformatan serta baca-tulis JSON/YAML dalam *kedua* arah
- **Spesifikasi Saat Kompilasi** - Kompilator menjalankan predikat `ensures result` saat build, sehingga invarian seperti `parse∘format == id` diperiksa oleh mesin
- **Kelas Ringkas** - Konstruktor utama: `class Point(val x: Int, val y: Int)`
- **Kelas Tipe** - `trait` / `instance` dengan pengoperan kamus untuk generik berkendala (`sum[T: Numeric]`)
- **Berorientasi Objek** - Kelas, pewarisan, antarmuka, dan overloading metode
- **Unsur Fungsional** - Ekspresi lambda, closure, dan fungsi sebagai nilai kelas satu
- **Komposisi Monadik** - Notasi do untuk tipe Option, Result, dan Future
- **Pemrograman Asinkron** - Tipe Future bawaan dengan kombinator fungsional
- **Interoperabilitas Java** - Akses langsung ke pustaka dan framework Java
- **Target JVM** - Dikompilasi menjadi bytecode JVM yang efisien
- **Sintaks Ringkas** - Kode yang bersih dan mudah dibaca, dengan dukungan trailing lambda

<!-- en: a82f5f74c7 -->
## Contoh Singkat

```onion
// Hello World
println("Hello, World!")

// Class definition with inheritance
class Calculator extends JFrame conforms ActionListener {
  var result: Long

  public:
    def this {
      // Constructor logic
      this.result = 0L;
    }

    def calculate(x: Long, y: Long): Long {
      return x + y;
    }
}

// Lambda expressions
val filter: String -> Boolean = (line: String) -> {
  return line.startsWith("ERROR");
}

// Pattern matching with match
val value = 3
value match {
  case 0 | 1 | 2 =>
    println("Low")
  case 3 | 4 | 5 =>
    println("Medium")
  case _ =>
    println("High")
}

// Do notation for monadic composition
val result: Option[Int] = do[Option] {
  x <- parseNumber("42")
  y <- parseNumber("10")
  yield x + y
}

// Async programming with Future
val future: Future[String] = Future::async { fetchData() }
future.map { data -> processData(data) }
      .onSuccess { result -> println(result) }

// Null safety with safe call operator
val name: String? = getUserName()  // Nullable type
val upper: Object? = name?.toUpperCase()  // Safe call - returns null if name is null
val display: String = name ?: "unknown"  // Elvis operator for default value
```

<!-- en: 8db648a689 -->
## Memulai

- [Panduan Instalasi](getting-started/installation.md) - Siapkan Onion di sistem Anda
- [Tutorial Hello World](getting-started/hello-world.md) - Program Onion pertama Anda
- [Mulai Cepat](getting-started/quick-start.md) - Fitur penting bahasa ini
- Berasal dari [Java](guide/from-java.md), [Kotlin](guide/from-kotlin.md), atau [Python](guide/from-python.md) - Apa saja yang ditulis berbeda

<!-- en: 19d98fe2b1 -->
## Panduan Bahasa

- [Ikhtisar](guide/overview.md) - Filosofi dan rancangan bahasa
- [Sintaks Dasar](guide/basic-syntax.md) - Variabel, operator, dan ekspresi
- [Variabel dan Tipe](guide/variables-and-types.md) - Sistem tipe dan anotasi tipe
- [Keamanan Null](guide/null-safety.md) - Tipe nullable (`T?`) dan operator panggilan aman (`?.`)
- [Alur Kendali](guide/control-flow.md) - if, while, for, foreach, match, dan notasi do
- [Fungsi](guide/functions.md) - Definisi fungsi dan ekspresi lambda
- [Ekspresi Lambda](guide/lambda-expressions.md) - Closure dan sintaks trailing lambda
- [Kelas dan Objek](guide/classes-and-objects.md) - Pemrograman berorientasi objek
- [Pewarisan](guide/inheritance.md) - Membuat subkelas dan mengimplementasikan antarmuka
- [Koleksi](guide/collections.md) - List, map, dan pipeline bawaan
- [Kelas Tipe](guide/type-classes.md) - `trait`, `instance`, dan generik berkendala
- [Interoperabilitas Java](guide/java-interop.md) - Menggunakan pustaka Java
- [Shape](guide/shapes.md) - Batas yang bernama: mengurai, mencetak, dan setiap alasan pembacaan gagal
- [Penulisan Skrip](guide/scripting.md) - literal re""/file"", derive!, pemeriksaan saat build, pipeline, CLI otomatis

<!-- en: 88af174a84 -->
## Bekerja dengan Onion

- [Pengujian](guide/testing.md) - Tes, objek tiruan, server, dan aturan yang diperiksa saat build
- [Debugging](guide/debugging.md) - Laporan kesalahan, breakpoint, dan program yang macet
- [Basis Data](guide/database.md) - Record dari SQL, transaksi, pool, dan tes
- [Berjalan di Produksi](guide/production.md) - Docker, pengaturan, log, metrik, pemeriksaan kesehatan, dan penghentian yang rapi
- [Panduan Gaya](guide/style.md) - Penamaan, tata letak, dan bentuk mana yang dipilih

<!-- en: 43798aeac5 -->
## Contoh

- [Ikhtisar](examples/overview.md) - Kumpulan program contoh
- [Program Dasar](examples/basic.md) - Hello World, array, perulangan, I/O
- [Contoh Berorientasi Objek](examples/oop.md) - Kelas, pewarisan, antarmuka, delegasi
- [Pemrograman Fungsional](examples/functional.md) - Lambda, closure, rekursi, notasi do, Future
- [Skrip & CLI](examples/scripting.md) - Argumen baris perintah, menjalankan proses, I/O berkas
- [JSON & HTTP](examples/json-http.md) - Mengurai JSON/YAML, dasar klien HTTP
- [Asinkron & Konkurensi](examples/async.md) - Future, komposisi asinkron, notasi do
- [Penanganan Kesalahan](examples/error-handling.md) - Option, Result, pola validasi

<!-- en: e584aa913b -->
## Alat

- [Kompilator (onionc)](tools/compiler.md) - Kompilasi berkas sumber Onion menjadi berkas .class
- [Penjalan Skrip (onion)](tools/script-runner.md) - Jalankan skrip Onion secara langsung (kompilasi dan eksekusi)
- [CLI Proyek (onion new/build/run/test/clean)](tools/project-cli.md) - Proyek multiberkas yang mengutamakan konvensi daripada konfigurasi
- [REPL](tools/repl.md) - REPL interaktif untuk bereksperimen
- [Integrasi Berkelanjutan](tools/github-actions.md) - Pasang Onion di GitHub Actions dan periksa setiap push

<!-- en: 7fb9521d8b -->
## Referensi

- [Spesifikasi Bahasa](reference/specification.md) - Spesifikasi lengkap bahasa Onion
- [Pustaka Standar](reference/stdlib.md) - IO, Option, Result, Future, dan lainnya
- [Arsitektur Kompilator](reference/compiler-architecture.md) - Cara kerja kompilator
- [Kode Kesalahan](reference/error-codes.md) - Kesalahan kompilasi yang umum dan perbaikannya
- [Efek](reference/effects.md) - Kosakata efek, tabel efek, dan `--effects`
- [Bagian Dalam Kompilator](compiler/tail-call-optimization.md) - Optimasi tail call

<!-- en: f6a55f6c84 -->
## Berkontribusi

- [Panduan Pengembangan](contributing/development.md) - Cara berkontribusi ke Onion
- [Build dari Kode Sumber](contributing/building.md) - Build kompilator dari kode sumber
- [Perilisan](RELEASING.md) - Proses rilis

<!-- en: bc9b663c75 -->
## Catatan Desain

- [Kelas Tipe](design/type-classes.md) - `trait`/`instance`, koherensi, dan pengoperan kamus
- [Desain Generik](GENERICS_DESIGN.md) - Desain generik berbasis penghapusan tipe
- [Standar Mutu](quality-bar.md) - Indikator mutu praktis yang terukur

<!-- en: 8aff2b2923 -->
## Sejarah Proyek

Onion dimulai pada tahun 2005 dalam Java. Kini kompilator, alat, tes, dan build ditulis dalam Onion, dan kompilator mengompilasi kode sumbernya sendiri. Pustaka runtime juga ditulis dalam Onion.

1. **Penguraian** - Parser Onion yang ditulis tangan menghasilkan AST tanpa tipe.
2. **Penulisan Ulang** - Normalisasi dan transformasi AST
3. **Pemeriksaan Tipe** - Inferensi tipe, resolusi nama, resolusi overload, dan pembentukan AST bertipe
4. **Optimasi Tail Call** - Mengubah rekursi diri menjadi perulangan
5. **Optimasi Rekursi Timbal Balik** - Mengubah kelompok `@TailRecursive` menjadi mesin status
6. **Pembuatan Kode** - Membuat bytecode langsung dari AST bertipe melalui ASM
7. **Pemeriksaan kontrak** - Menjalankan pemeriksaan pada kelas yang dihasilkan, misalnya predikat dengan nilai sampel

<!-- en: dbec3506a8 -->
## Komunitas

- [Repositori GitHub](https://github.com/onion-lang/onion)
- [Pelacak Isu](https://github.com/onion-lang/onion/issues)
- [Panduan Kontribusi](contributing/development.md)

<!-- en: 37b54a9e16 -->
## Lisensi

Onion adalah perangkat lunak sumber terbuka. Lihat [LICENSE](https://github.com/onion-lang/onion/blob/main/LICENSE) untuk detailnya.

Perangkat lunak ini mencakup perangkat lunak yang dikembangkan oleh [Apache Software Foundation](http://www.apache.org/).
