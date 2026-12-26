<!-- en: 69d107ead3 -->
# Ikhtisar Contoh

Bagian ini memuat contoh praktis program Onion yang menunjukkan berbagai fitur bahasa dan pola pemrograman.

<!-- en: 2a2ceffcb7 -->
## Contoh program

Semua contoh ada di direktori `run/` pada repositori Onion.

<!-- en: 19d2911712 -->
### Program Dasar

- [Hello World](basic.md#hello-world) - Keluaran sederhana
- [Array](basic.md#arrays) - Mengolah array
- [Masukan Pengguna](basic.md#user-input) - Membaca masukan

<!-- en: 08d4ee40f5 -->
### Contoh Berorientasi Objek

- [Kelas dan Objek](oop.md#classes-and-objects) - Dasar OOP
- [Pewarisan](oop.md#inheritance) - Memperluas kelas
- [Antarmuka](oop.md#interfaces) - Mengimplementasikan antarmuka

<!-- en: 84f18d4ab0 -->
### Pemrograman Fungsional

- [Ekspresi Lambda](functional.md#lambda-expressions) - Fungsi anonim
- [Closure](functional.md#closures) - Menangkap variabel
- [Rekursi](functional.md#recursion) - Algoritma rekursif

<!-- en: 27c761c8b3 -->
### Penggunaan Praktis

- [Skrip dan CLI](scripting.md) - Argumen baris perintah, menjalankan proses, I/O berkas
- [JSON dan HTTP](json-http.md) - Mengurai JSON/YAML, dasar klien HTTP
- [Asinkron dan Konkurensi](async.md) - Future, komposisi asinkron, notasi do
- [Penanganan Kesalahan](error-handling.md) - Option, Result, pola validasi

<!-- en: cc749e2e5d -->
## Menjalankan Contoh

<!-- en: 428f5d09ae -->
### Dengan Penjalan Skrip

```bash
cd run
onion Hello.on
```

<!-- en: 17daae6b3b -->
### Mengompilasi dan Menjalankan

```bash
onionc Hello.on
java -cp "/path/to/onion.jar:." HelloMain
```

Pernyataan di `Hello.on` menjadi kelas `HelloMain`. `onion.jar` ada di direktori tempat Onion dipasang. Di Windows, tulis `;` sebagai ganti `:`.

<!-- en: 1a6edeabfd -->
## Indeks Contoh

| Berkas | Deskripsi | Topik yang Dibahas |
|------|-------------|----------------|
| `Hello.on` | Hello World | I/O dasar |
| `Array.on` | Operasi array | Array, perulangan |
| `StringCat.on` | Penggabungan string | String, array |
| `ReadLine.on` | Masukan pengguna | I/O, string |
| `List.on` | Daftar dinamis | ArrayList, operator `<<` |
| `Foreach.on` | Perulangan foreach | Iterasi, koleksi |
| `Match.on` | Pencocokan pola | Ekspresi `match` |
| `LineFilter.on` | Menyaring dengan lambda | Lambda, closure |
| `LineCounter.on` | Pemrosesan berkas | Rekursi, I/O |
| `Factorial.on` | Rekursi | Fungsi rekursif |
| `Primes.on` | Saringan Eratosthenes dan faktorisasi | Array boolean, perulangan for/while |
| `Delegation.on` | Pola delegasi | Antarmuka, forward |
| `Calculator.on` | Kalkulator GUI | Swing, penanganan peristiwa |
| `Bean.on` | Pola JavaBean | Serialisasi, getter/setter |
| `OrderReport.on` | Pipeline data yang lebih besar | Record, enum, pipeline koleksi |
| `DeptReport.on` | Pipeline pengelompokan dan agregasi CSV | Csv, record, `groupBy`, Stats |
| `ExprEval.on` | Evaluator ekspresi | Antarmuka, polimorfisme |
| `AdtExpr.on` | Evaluator ekspresi, sebagai enum ADT | `case` pada `enum`, `match`, kelengkapan |
| `StatsApp.on` | Pemrosesan statistik | Generik, metode ekstensi |
| `TodoManager.on` | Pengelola tugas | Record, enum, metode ekstensi |
| `ShapeProcessor.on` | Bentuk geometri | Pewarisan, metode ekstensi |
| `TextAnalyzer.on` | Statistik teks | Metode ekstensi String/List |
| `WordStats.on` | Statistik teks berdasarkan frekuensi kata | String, `countBy`, record |
| `LogSummary.on` | Analisis log yang bertumpu pada shape | `record ... from re"..."`, `countBy` |
| `ConfigApp.on` | CLI dan berkas konfigurasi | Args, YAML, `derive!(Yaml)` |
| `JsonApiClient.on` | JSON dan klien HTTP | Http, Json, record |
| `AsyncDownloader.on` | Future konkuren | Future, notasi do |
| `ShellPipeline.on` | Pipeline proses shell | Proc, I/O berkas |
| `ResultValidation.on` | Validasi dengan kesalahan | Option, Result |
| `StaticImports.on` | Impor metode statis | `import { Class::method }` |
| `UnitConverter.on` | Pengonversi satuan CLI | Metode ekstensi, Args |
| `SetOperations.on` | Aljabar himpunan | Metode `Set` (gabungan, irisan, selisih) |
| `PrimitivePredicate.on` | Menyaring dengan predikat primitif | `java.util.function.Predicate[Int]`, `removeIf` |
| `PrimitiveFunctionalInterfaces.on` | Antarmuka fungsional Java bertipe primitif | `Predicate`, `Supplier`, `Function` dengan argumen tipe primitif |
| `SortWithPrimitiveComparator.on` | Mengurutkan dengan komparator primitif | `java.util.Comparator[Int]`, penjembatanan lambda primitif |
| `CollectionUtilities.on` | Utilitas map/daftar | Metode `Map` (`mapValues`), pengurutan khusus |
| `FizzBuzz.on` | FizzBuzz klasik | Perulangan, modulo, kondisi |
| `Fibonacci.on` | Fibonacci rekursif dan iteratif | Rekursi, perulangan, `Timing` |
| `DataClass.on` | Demo `equals`/`hashCode`/`copy` pada record | Record, `toString`, `copy` |
| `Bidirectional.on` | Satu record, segala arah | `from re"..."`, `derive!(Json, Yaml)`, `ensures result` |
| `CsvProcessor.on` | Penguraian header CSV dan agregasi | `Csv::parseWithHeader` |
| `CliArgsDemo.on` | Penguraian argumen CLI secara manual | `onion.Args` |
| `FileWordCounter.on` | Menghitung kata dari berkas | I/O berkas, `BufferedReader` |
| `Generics.on` | Kelas kotak generik | Kelas generik, parameter tipe |
| `PairSample.on` | Kelas pasangan generik | Kelas generik, beberapa parameter tipe |
| `Extension.on` | Metode ekstensi pada tipe bawaan | Blok `extension` |
| `NullSafety.on` | Tipe nullable dan navigasi aman | `T?`, operator pemanggilan aman `?.` |
| `ValVarInference.on` | Inferensi tipe `val`/`var` | Inferensi tipe lokal, dapat diubah dan tidak dapat diubah |
| `PrimitivePrint.on` | Mencetak nilai primitif | `IO::println`/`IO::print` |
| `FunctionTypesSample.on` | Parameter bertipe fungsi | Tipe fungsi, lambda |
| `JavaCollectionsSample.on` | Interoperabilitas dengan koleksi Java | `java.util.ArrayList`, `Collections` |
| `JavaGenerics.on` | Interoperabilitas dengan generik Java | `java.util.ArrayList[String]` |
| `GuessNumber.on` | Permainan tebak angka | `BufferedReader`, alur kendali |
| `TodoApp.on` | Daftar tugas CLI interaktif | `ArrayList`, I/O konsol |
| `HttpJsonClient.on` | Klien HTTP dan JSON | `onion.Http` |
| `RegexLogParser.on` | Penguraian baris log | Pola pencocokan regex `re"..."` |
| `RecordLaws.on` | Aturan record, diperiksa saat kompilasi | `ensures result` pada `static def` |
| `SchemePrefix.on` | Literal berawalan yang dapat ditentukan pengguna | Literal string mentah `prefix"..."` |
| `ShapeFirst.on` | Tur skrip yang bertumpu pada shape | `re"..."`, pipeline, notasi do, CLI otomatis |
| `FixedWidthDemo.on` | Instans `Shape` buatan pengguna | `onion.Shape`, Outcome/Defect, `printable` |
| `JsonYamlShapeDemo.on` | Shape JSON/YAML bernama pada record | `shape name = json`/`yaml` |
| `ConfigEditDemo.on` | Penyuntingan konfigurasi tanpa kehilangan | Lens, `Residue`, mempertahankan komentar dan urutan |
| `BrokenLogDemo.on` | Penguraian log yang dapat gagal sebagian | `onion.Shape`, `Outcome::values`/`defects` |
| `ToolDemo.on` | CLI yang diturunkan dari deklarasi `tool` | `tool`, kapabilitas, `--help`/`--contract`/`--plan` |
| `ArchiveDemo.on` | Membuat zip, mengekstraknya, dan bolak-balik gzip | `onion.Archive` |

<!-- en: 64374b13fb -->
## Jalur Belajar

<!-- en: 352073fab0 -->
### Pemula

1. Mulai dengan `Hello.on` - Sintaks dasar
2. Coba `Array.on` - Struktur data
3. Jelajahi `Foreach.on` - Iterasi

<!-- en: 339f59edb9 -->
### Menengah

1. Pelajari `Factorial.on` - Rekursi
2. Belajar dari `LineFilter.on` - Lambda
3. Tinjau `Bean.on` - Pola OOP
4. Coba `UnitConverter.on` - Metode ekstensi dan argumen CLI

<!-- en: 750008ab2d -->
### Lanjutan

1. Analisis `Calculator.on` - Pemrograman GUI
2. Pahami `Delegation.on` - Pola desain
3. Periksa `LineCounter.on` - Pemrosesan berkas

<!-- en: 5c60492c7e -->
### Praktis

1. `ConfigApp.on` - Membangun pemuat konfigurasi yang digerakkan CLI
2. `JsonApiClient.on` - Mengurai JSON dan memanggil API HTTP
3. `AsyncDownloader.on` - Menjalankan tugas secara konkuren
4. `ShellPipeline.on` - Mengatur perintah shell
5. `ResultValidation.on` - Menangani kesalahan secara fungsional

<!-- en: f428f63719 -->
## Langkah Berikutnya

- [Contoh Dasar](basic.md) - Program sederhana
- [Contoh OOP](oop.md) - Kode berorientasi objek
- [Contoh Fungsional](functional.md) - Pemrograman fungsional
- [Contoh Skrip](scripting.md) - CLI dan otomatisasi proses
- [Contoh JSON dan HTTP](json-http.md) - Jaringan dan format data
- [Contoh Asinkron](async.md) - Pemrograman konkuren
- [Contoh Penanganan Kesalahan](error-handling.md) - Validasi dan kesalahan
