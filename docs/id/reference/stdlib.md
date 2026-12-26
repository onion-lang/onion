<!-- en: 1e31a587ce -->
# Pustaka standar

Pustaka standar Onion terdiri dari modul dan antarmuka bawaan untuk kebutuhan umum.

<!-- en: 614d36526c -->
## Sekilas tentang modul

| Bidang | Modul |
|------|---------|
| **I/O dan sistem** | `IO` (konsol), `Terminal` (pertanyaan, warna, kemajuan), `Files` (berkas dan path), `FileResource` (literal `file"…"`), `Resources` (fungsi tanpa nama kelas di balik literal `file"…"`/`http"…"`/`re"…"`), `System`, `Proc` (subproses), `Args` (baris perintah), `Cli` (runtime auto-CLI) |
| **Jaringan** | `Http` (klien HTTP), `Url` (alamat, bagian demi bagian), `HttpResource` (literal `http"…"`), `Net` (soket TCP), `Server` (server HTTP), `WebApi` (API JSON bertipe untuk aplikasi satu halaman), `Sessions` (siapa yang sedang masuk), `RateLimit` (seberapa sering sesuatu boleh dicoba) |
| **Penyimpanan data** | `Db` (SQL lewat JDBC) |
| **Arsip** | `Archive` (zip, gzip) |
| **Konkurensi** | `Future`, `Concurrent` (pool, pekerjaan berulang, penghitung, kunci, kanal) |
| **Koleksi** | [metode koleksi](#collection-methods) (map/filter/fold, chunked/windowed, sumBy/maxBy), [metode `Iterable`](#iterable-methods), [metode `Map`](#map-methods), [metode `Set`](#set-methods), `Range` (tipe literal `a..b`/`a..<b`), [`Lazy`](#lazy) (satu nilai setiap kali), `Pair` (dua nilai bertipe) |
| **Teks** | `Strings` (huruf besar/kecil, pisah, isi, urai), `Text` (lipat baris/indentasi/tabel), `Regex` |
| **Angka** | [metode angka](#number-methods) (`n.abs()`, `d.round(2)`), `Math`, `OnionMath` (trigonometri hiperbolik, `clamp`, `hypot`), `Stats` (jumlah/rata-rata/median/simpangan baku), `Format` (pengelompokan digit, byte, durasi) |
| **Format data** | `Json`, `Yaml`, `Toml`, `Xml`, `Csv`, `Config` (akses konfigurasi dengan path bertitik) |
| **Pengodean** | `Codec` (base64/hex/url), `Hash` (md5/sha256/…) |
| **Fungsional** | `Option`, `Result`, `Future`, `Outcome` + `Defect` (membaca data dari luar) |
| **Posisi** | `Origin` (dari mana sebuah nilai berasal di teks tempat ia dibaca) |
| **Batas** | `Shape` + `Shapes` (teks <-> nilai bertipe), `Scalars`, `Lossless` + `Residue` (lensa di atas shape tanpa kehilangan, yang utuh setelah dibaca dan ditulis lagi) |
| **Tanggal dan acak** | `DateTime`, `Rand` (pilih/kocok/sampel/uuid) |
| **Pengujian dan pengukuran waktu** | `Assert`, `Timing` |
| **Log** | `Log` (tingkat, waktu, baris teks atau JSON) |

Sebagian besar fungsi bantu juga bisa dipakai sebagai rantai metode, bukan hanya panggilan statis `Module::`: koleksi (`list.filter { ... }.map { ... }`, `m.mapValues { ... }`), string (`"s".capitalize()`), hash dan pengodean (`"pw".sha256()`, `"x".base64Encode()`), tata letak teks (`text.wrap(40)`), agregasi angka (`nums.sum()`, `nums.average()`), dan pemformatan angka (`(1536L).bytes()`, `(21L).ordinal()`).

<!-- en: 2bafa4604c -->
## Modul IO

Operasi masukan dan keluaran konsol.

Masukan standar didekode sebagai UTF-8 bila berupa pipe atau berkas, di setiap JDK; konsol Windows didekode dengan code page-nya sendiri (lihat [Pengodean konsol](../getting-started/installation.md#console-encoding-windows)).

<!-- en: 39ad26599b -->
### IO::println

Mencetak satu baris ke keluaran standar:

```onion
IO::println("Hello, World!")
IO::println("Value: " + value)
IO::println()                          // an empty line
```

<!-- en: 7369e3ff67 -->
### IO::print

Mencetak tanpa baris baru:

```onion
IO::print("Enter name: ")
val name: String = IO::readln()
```

<!-- en: 25a8c9f1e5 -->
### IO::readln

Membaca satu baris masukan dari pengguna:

```onion
val name: String = IO::readln("What's your name? ")
IO::println("Hello, " + name)
```

`IO::input(prompt)` adalah operasi yang sama, dipanggil langsung dengan nama itu; `readln(prompt)` dibangun di atasnya:

```onion
val name: String = IO::input("What's your name? ")
```

<!-- en: 3b065dfa09 -->
### IO::readLine

Membaca satu baris dari masukan standar, atau `null` di akhir masukan. `IO::readln()` (tanpa prompt) adalah alias untuk ini:

```onion
val line: String? = IO::readLine()
```

<!-- en: 2420f4df18 -->
### IO::readAll

Membaca seluruh sisa masukan standar sebagai satu string:

```onion
val everything: String = IO::readAll()
```

<!-- en: 996f79017c -->
### Keluaran berformat

```onion
IO::printf("%s is %d\n", "age", 30)
val s: String = IO::format("%.2f", 3.14159)
```

<!-- en: 5370d55985 -->
### Keluaran kesalahan (stderr)

```onion
IO::eprint("warning: ")
IO::eprintln("disk almost full")
IO::eprintf("failed after %d retries\n", 3)
```

<!-- en: fbb924f535 -->
### Masukan bertipe

Membaca satu baris dan mengurainya sebagai tipe tertentu, dan melempar exception bila masukannya tidak sah. Masing-masing punya overload yang lebih dulu mencetak prompt:

```onion
val age: Int = IO::readInt("Age: ")
val price: Long = IO::readLong("Price: ")
val ratio: Double = IO::readDouble("Ratio: ")
val ok: Boolean = IO::readBoolean("Continue? ")  // accepts true/yes/1, false/no/0
```

<!-- en: 11de23a8dc -->
### Masukan aman

Seperti pembaca bertipe di atas, tetapi mengembalikan `null` alih-alih melempar exception bila masukan tidak sah atau aliran sudah habis:

```onion
val n: Int? = IO::tryReadInt("N: ")
val d: Double? = IO::tryReadDouble("D: ")
val l: Long? = IO::tryReadLong("L: ")
```

<!-- en: 07a1cb0ca9 -->
### I/O per baris

```onion
val lines: List[String] = IO::readLines()  // reads until end of input
IO::eachLine { line -> IO::println(line) } // applies a callback to each remaining line
IO::printLines(["a", "b", "c"])            // one item per line
IO::printAll("a", "b", "c")                // varargs form of printLines
```

<!-- en: d34c4c4667 -->
### Utilitas

```onion
IO::flush()    // flushes standard output
IO::newline()  // prints a blank line
IO::clear()    // clears the terminal screen (ANSI escape codes)
```

<!-- en: 47446c8cba -->
## Modul Terminal

Untuk perintah yang berdialog dengan orang yang menjalankannya: pertanyaan, warna, dan kemajuan (`onion.Terminal`).

```onion
val name = Terminal::ask("Project name?", "demo")            // an empty answer is "demo"
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }   // Int; asks again until it is one
val plan = Terminal::choose("Which plan?", ["free", "pro"])  // by number or by text
if Terminal::confirm("Delete 3 files?", false) { println("deleted") }
val key = Terminal::password("API key?")                     // not shown while typing
```

| Pertanyaan | Hasil |
|---|---|
| `Terminal::ask(q)` | teks yang tidak kosong |
| `Terminal::ask(q, preset)` | teksnya, atau `preset` |
| `Terminal::ask(q) { s -> ... }` | yang diberikan blok. Jika `null` atau `IllegalArgumentException`, pertanyaan diulang |
| `Terminal::confirm(q)`, `Terminal::confirm(q, preset)` | sebuah `Boolean`, dari `y`/`yes`/`n`/`no` |
| `Terminal::choose(q, choices)`, `Terminal::choose(q, choices) { c -> label }` | salah satu pilihan |
| `Terminal::password(q)` | teks, persis seperti yang diketik |

- Pertanyaan dan kemajuan ditulis ke standard error, jadi `tool > out.txt` hanya menyimpan hasilnya.
- Semuanya juga bekerja dari pipe: `yes | tool`. Ketika masukan habis, pertanyaan yang punya jawaban siap pakai memakai jawaban itu. Yang lain melempar `UncheckedIOException`.
- `Terminal::isInteractive()` bernilai false ketika masukan atau keluarannya berupa pipe atau berkas.

<!-- en: 9351fd6a07 -->
### Warna

```onion
println(Terminal::green("ok") + " " + Terminal::bold("3 files") + " " + Terminal::gray("(1.2 s)"))
println(Text::table([[Terminal::red("failed"), "2"], [Terminal::green("passed"), "40"]]))   // columns still line up
```

- `Terminal::red`, `Terminal::green`, `Terminal::yellow`, `Terminal::blue`, `Terminal::magenta`, `Terminal::cyan`, `Terminal::gray`, `Terminal::bold`, `Terminal::dim`, `Terminal::underline` menerima nilai apa pun dan memberikan `String`.
- Warna hanya muncul di terminal. `NO_COLOR=1` mematikannya, `FORCE_COLOR=1` menyalakannya untuk pipe.
- `Terminal::useColor(false)` dipakai untuk flag `--no-color` milik Anda sendiri; `Terminal::useColor(null)` kembali mengikuti lingkungan. `Terminal::usesColor()` memberi tahu mana yang berlaku.
- `Terminal::plain(text)` membuang warnanya lagi.

<!-- en: 6a4e21f2b6 -->
### Kemajuan

```onion
val files = ["a.txt", "b.txt"]
Terminal::progress("Copying", files) { f -> Thread::sleep(10L) }

try (val bar = Terminal::progress("Fetching", files.size)) {
  files.parallelMap(8) { f -> bar.step(); f.length() }
  bar.println("all fetched")              // a line above the bar
}
```

`Terminal::progress` menggambar bilah beserta sisa waktunya. Tanpa terminal, seperti di CI, tidak ada yang digambar. Beberapa thread boleh memanggil `step()` atau `step(n)`. `done()` adalah hitungan sejauh ini.

<!-- en: 3ab4d7333a -->
## Modul System

Akses ke operasi tingkat sistem lewat kelas `System` milik Java.

<!-- en: 22479f92d5 -->
### System::out

Aliran keluaran standar:

```onion
System::out.println("Direct system output")
System::out.print("No newline")
```

<!-- en: 0382e99349 -->
### System::in

Aliran masukan standar:

```onion
import {
  java.io.BufferedReader;
  java.io.InputStreamReader;
}

val reader: BufferedReader = new BufferedReader(
  new InputStreamReader(System::in)
)
```

<!-- en: d7aee0d3a2 -->
### System::currentTimeMillis

Mengambil waktu saat ini dalam milidetik:

```onion
val time: Long = System::currentTimeMillis()
IO::println("Current time: " + time)
```

<!-- en: 0aec2e9e43 -->
### System::getProperty

Mengambil properti sistem:

```onion
val os: String = System::getProperty("os.name")
val user: String = System::getProperty("user.name")
val home: String = System::getProperty("user.home")
```

<!-- en: 9be5228b6f -->
### System::exit

Keluar dari program:

```onion
System::exit(0)  // Success
System::exit(1)  // Error
```

<!-- en: 3574ea9dc5 -->
## Modul Math

Operasi matematika lewat kelas `Math` milik Java.

<!-- en: b89dd99611 -->
### Math::random

Menghasilkan angka acak antara 0.0 dan 1.0:

```onion
val r: Double = Math::random()
val randomInt: Int = (Math::random() * 100) as Int
```

<!-- en: 9f62a0c5e7 -->
### Math::sqrt

Akar kuadrat:

```onion
val result: Double = Math::sqrt(16.0)  // 4.0
```

<!-- en: 57f8e9631d -->
### Math::pow

Perpangkatan:

```onion
val result: Double = Math::pow(2.0, 3.0)  // 8.0
```

<!-- en: 2829065d3a -->
### Math::abs

Nilai mutlak:

```onion
val abs1: Int = Math::abs(-10)     // 10
val abs2: Double = Math::abs(-3.14)  // 3.14
```

<!-- en: 26e83fdde1 -->
### Math::max / Math::min

Maksimum dan minimum:

```onion
val max: Int = Math::max(10, 20)    // 20
val min: Int = Math::min(10, 20)    // 10
```

<!-- en: ba671f31a5 -->
### Math::floor / Math::ceil / Math::round

Fungsi pembulatan:

```onion
val floor: Double = Math::floor(3.7)  // 3.0
val ceil: Double = Math::ceil(3.2)    // 4.0
val round: Long = Math::round(3.5)    // 4
```

<!-- en: 6efee13ef6 -->
### Math::sin / Math::cos / Math::tan

Fungsi trigonometri (radian):

```onion
val sine: Double = Math::sin(Math::PI / 2)    // 1.0
val cosine: Double = Math::cos(0.0)           // 1.0
val tangent: Double = Math::tan(Math::PI / 4) // 1.0
```

<!-- en: 8c5fb05fb7 -->
### Konstanta Math

```onion
val pi: Double = Math::PI       // 3.14159...
val e: Double = Math::E         // 2.71828...
```

<!-- en: afc061556d -->
## Metode angka {: #number-methods }

`Int`, `Long`, dan `Double` punya aritmetika umum sebagai metode, sehingga bisa dibaca dalam satu rantai.

```onion
(-3).abs()              // 3
10.max(3)               // 10, also min
120.clamp(0, 100)       // 100, the nearest value of the range
2.pow(10)               // 1024, an Int
255.toRadix(16)         // "ff"; the other way is "ff".toInt(16)
12.gcd(18)              // 6, the greatest common divisor
2.345.round(2)          // 2.35, a half away from zero
2.5.round()             // 3, a Long
2.0.sqrt()              // 1.4142135623730951, also floor, ceil, pow
2.9.toInt()             // 2, also toLong, toDouble
```

- `abs` dan `pow` dari `Int` atau `Long` melempar `ArithmeticException` bila hasilnya tidak muat.
- `min` dan `max` dari dua tipe menghasilkan tipe yang lebih lebar: `5.max(2.5)` adalah `Double`.
- `-3.abs()` berarti `-(3.abs())`. Tulislah literal negatif di dalam tanda kurung.
- `toInt` dan `toLong` membuang bagian pecahan, dan melempar `ArithmeticException` bila tipenya tidak bisa menampung nilainya. `(n as Int)` tidak pernah melempar exception: hasilnya nilai terdekat atau nilai yang berputar.
- Untuk uang, pakailah `BigDecimal`: `round(2)` tetap menghasilkan `Double` biner.

<!-- en: dc00fb8fd5 -->
## Modul OnionMath

Modul numerik di `onion.*`, terpisah dari `Math` milik JDK. Isinya trigonometri hiperbolik, pembulatan dan pembatasan yang aman, serta `Double` acak. Untuk `Int` acak dalam suatu rentang, pakailah `Rand::nextInt(min, max)`. Modul ini diimpor secara bawaan seperti bagian pustaka standar lainnya, jadi tidak perlu import tersendiri.

<!-- en: c582da3262 -->
### OnionMath::sin / OnionMath::cos / OnionMath::tan / OnionMath::asin / OnionMath::acos / OnionMath::atan / OnionMath::atan2

Fungsi trigonometri dan inversnya (radian):

```onion
val sine: Double = OnionMath::sin(OnionMath::PI / 2)     // 1.0
val angle: Double = OnionMath::atan2(1.0, 1.0)           // pi/4
```

<!-- en: ffb5ceb401 -->
### OnionMath::sinh / OnionMath::cosh / OnionMath::tanh

Fungsi trigonometri hiperbolik:

```onion
val h: Double = OnionMath::sinh(1.0)
```

<!-- en: 535e2ac67c -->
### OnionMath::exp / OnionMath::log / OnionMath::log10

Eksponensial dan logaritma:

```onion
val e2: Double = OnionMath::exp(1.0)     // e
val l: Double = OnionMath::log(OnionMath::E)   // 1.0
val l10: Double = OnionMath::log10(100.0)      // 2.0
```

<!-- en: 5daa5fdadd -->
### OnionMath::pow / OnionMath::sqrt / OnionMath::cbrt

Pangkat dan akar:

```onion
val cube: Double = OnionMath::pow(2.0, 3.0)  // 8.0
val root: Double = OnionMath::sqrt(16.0)     // 4.0
val croot: Double = OnionMath::cbrt(27.0)    // 3.0
```

<!-- en: 823bd1e65e -->
### OnionMath::abs / OnionMath::absFloat / OnionMath::absInt / OnionMath::absLong

Nilai mutlak, menurut tipe primitif:

```onion
val a1: Double = OnionMath::abs(-3.14)
val a2: Int = OnionMath::absInt(-10)      // 10
val a3: Long = OnionMath::absLong(-10L)   // 10
```

<!-- en: 49afda629a -->
### OnionMath::min / OnionMath::minInt / OnionMath::minLong / OnionMath::max / OnionMath::maxInt / OnionMath::maxLong

Minimum dan maksimum, menurut tipe primitif:

```onion
val lo: Int = OnionMath::minInt(10, 20)   // 10
val hi: Int = OnionMath::maxInt(10, 20)   // 20
```

<!-- en: b06231bf12 -->
### OnionMath::floor / OnionMath::ceil / OnionMath::round / OnionMath::roundFloat

Fungsi pembulatan:

```onion
val f: Double = OnionMath::floor(3.7)     // 3.0
val c: Double = OnionMath::ceil(3.2)      // 4.0
val r: Long = OnionMath::round(3.5)       // 4
val rf: Int = OnionMath::roundFloat(3.5f) // 4
```

<!-- en: 688d0a61ab -->
### OnionMath::random

Sebuah `Double` acak, yang dilacak pemeriksa efek sebagai efek `Rand`. Untuk `Int` acak dalam suatu rentang, pakailah `Rand::nextInt(min, max)` (di bawah); `max`-nya tidak termasuk.

```onion
val r: Double = OnionMath::random()          // [0.0, 1.0)
val n: Int = Rand::nextInt(1, 11)            // 1 to 10
```

<!-- en: 09882c8a58 -->
### OnionMath::signum / OnionMath::signumFloat

Tanda sebuah angka (`-1.0`, `0.0`, atau `1.0`):

```onion
val s: Double = OnionMath::signum(-5.0)   // -1.0
```

<!-- en: d6ff0e3f1b -->
### OnionMath::toRadians / OnionMath::toDegrees

Konversi satuan sudut:

```onion
val rad: Double = OnionMath::toRadians(180.0)  // pi
val deg: Double = OnionMath::toDegrees(OnionMath::PI)  // 180.0
```

<!-- en: e6af130688 -->
### OnionMath::clamp / OnionMath::clampInt

Membatasi sebuah nilai pada suatu rentang:

```onion
val c1: Double = OnionMath::clamp(15.0, 0.0, 10.0)  // 10.0
val c2: Int = OnionMath::clampInt(-5, 0, 10)        // 0
```

Batas yang tertukar (`min > max`) melempar `IllegalArgumentException`.

<!-- en: deff618c53 -->
### OnionMath::hypot

Sisi miring tanpa overflow atau underflow di tengah perhitungan:

```onion
val h: Double = OnionMath::hypot(3.0, 4.0)  // 5.0
```

<!-- en: 7281490c57 -->
### Konstanta OnionMath

```onion
val pi: Double = OnionMath::PI  // 3.14159...
val e: Double = OnionMath::E    // 2.71828...
```

<!-- en: 8828aa5fd1 -->
## Origin

Suatu tempat di dalam teks (`onion.Origin`), agar kesalahan bisa menyebutkan letaknya.

- `source` adalah teks apa saja: path berkas, URL, `"<stdin>"`.
- Baris dan kolom dimulai dari 1. Kolom `0` berarti hanya barisnya yang diketahui.

```onion
import { onion.Origin; }

val o = Origin::at("access.log", 12, 5)
println(o.describe())          // access.log:12:5

val lineOnly = Origin::atLine("data.json", 4)
println(lineOnly.describe())   // data.json:4
println(lineOnly.hasColumn())  // false
```

<!-- en: 1594158736 -->
### Origin::at / Origin::atLine / Origin::spanning

- `at(source, line, column)`: satu karakter
- `atLine(source, line)`: satu baris, tanpa kolom
- `spanning(source, line, column, span)`: `span` karakter

<!-- en: bbffcf46bf -->
### origin.onLine / origin.inSource

Teks yang dibaca baris demi baris menghasilkan tempat di dalam satu baris. `onLine` memberi tempat yang sama nomor barisnya di seluruh teks, dan `inSource` memberinya sumber lain.

```onion
Origin::at("log.txt", 1, 3).onLine(40).describe()   // log.txt:40:3
```

<!-- en: e36b7dfd41 -->
### origin.describe

Menghasilkan `file:line:column`, atau `file:line` bila hanya barisnya yang diketahui. Editor bisa melompat ke sana. `toString` menghasilkan hal yang sama.

<!-- en: 5cbb1dbc18 -->
## Pair

`onion.Pair[A, B]` adalah record berisi dua nilai, masing-masing dengan tipenya sendiri: `record Pair[A, B](first: A, second: B)`. `xs.zip(ys)` menghasilkan daftarnya.

```onion
def minMax(xs: List[Int]): Pair[Int, Int] = new Pair(xs.min(), xs.max())

val (low, high) = minMax([3, 1, 2])
println(high - low)                              // 2

foreach (name, age) in ["Ann", "Bob"].zip([30, 25]) {
  println(name + " " + (age + 1))                // Ann 31, Bob 26
}
```

Bila kedua nilai punya makna tersendiri, deklarasikan record yang menamainya.

<!-- en: 0c293c152f -->
## Outcome dan Defect

Hasil membaca data dari luar: sebuah nilai, atau **semua** alasan mengapa data itu tidak bisa dibaca. `Outcome[T]` adalah nilainya atau daftar `Defect`; `isOk()` dan `isBad()` memberi tahu yang mana.

Sebuah `Defect` menyatakan tiga hal:

- letaknya di teks: `origin()`, bila `hasOrigin()` benar
- letaknya di nilai: `path()`
- apa yang diharapkan, dan apa yang ditemukan

```onion
import { onion.Outcome; onion.Defect; onion.Origin; }

val d = Defect::at(Origin::atLine("config.json", 4), "port", "Int", "\"http\"")
println(d.describe())     // config.json:4: port: expected Int, found "http"
println(d.hasOrigin())    // true -- it knows where in config.json

val missing = Defect::of("name", "String", "absent")
println(missing.describe())     // name: expected String, found absent
println(missing.hasOrigin())    // false -- a missing key has no position to point at
```

<!-- en: e30da5af93 -->
### Mengapa bukan Result?

`Result` berhenti di kesalahan pertama. Bila tiga bidang sebuah record salah, `zip` milik `Outcome` melaporkan ketiganya:

```
Ok(f)   zip Ok(x)   = Ok(f(x))
Bad(d1) zip Ok(_)   = Bad(d1)
Ok(_)   zip Bad(d2) = Bad(d2)
Bad(d1) zip Bad(d2) = Bad(d1 ++ d2)     <- the reason this type exists
```

```onion
val a: Outcome[JInteger] = Outcome::bad(Defect::of("x", "Int", "p"))
val b: Outcome[JInteger] = Outcome::bad(Defect::of("y", "Int", "q"))
println(a.zip(b) { p, q -> p + q }.defects().size)   // 2, not 1
```

`bind` berhenti di kesalahan pertama, karena langkah berikutnya mungkin membutuhkan nilainya. `do[Outcome]` memakai `bind`.

<!-- en: f3f7dd11e0 -->
### Membaca banyak nilai

`all` menghasilkan semua nilai, atau semua cacat. Bila nilai yang baik sudah berguna dengan sendirinya, seperti di berkas log, pakailah `values` dan `defects`:

```onion
val os: List[Outcome[JInteger]] =
  [Outcome::ok(1), Outcome::bad(Defect::of("a", "Int", "x")), Outcome::ok(3)]

println(Outcome::values(os).size)    // 2
println(Outcome::defects(os).size)   // 1
println(Outcome::all(os).isOk())     // false
```

<!-- en: d53554cffa -->
### Posisi pada pembacaan bersarang atau per baris

`under` menaruh awalan di depan path setiap cacat. `onLine` memberi suatu tempat di dalam satu baris nomor barisnya di seluruh teks.

```onion
o.under("address")     // "city" becomes "address.city"
o.onLine(40)           // a defect at line 1 of a fragment becomes line 40 of the file
```

<!-- en: de35329e5b -->
## Shape

Bagaimana teks dan nilai bertipe saling bersesuaian (`onion.Shape`). `Shape[T]` membaca teks menjadi `T`, dan sebagian besar shape juga menuliskannya kembali. [Panduan](../guide/shapes.md) memulainya dari awal.

```onion
import { onion.Shape; onion.Shapes; onion.Outcome; }

val r = pointShape.parse("3,4")
if r.isOk() { println(r.get()) }
println(pointShape.print(pt))
```

<!-- en: 4846e113ac -->
### Dua hukum, sengaja dipisahkan

```
L1  round-trip      parse(print(v)) == Ok(v)     guaranteed wherever print exists
L2  normalization   print(parse(t)) == t         false in general
```

Hukum kedua sering tidak berlaku: `"007"` adalah `Int` yang baik, tetapi dicetak sebagai `"7"`. Shape yang memenuhi keduanya disebut *tanpa kehilangan*.

<!-- en: 2979458d6c -->
### canPrint

Memberi tahu apakah `print` bisa dipakai. Regex dengan `\s+` di antara grup-grupnya hanya bisa membaca, sebab ada banyak cara menulis spasi itu.

<!-- en: 4a5b67dfc0 -->
### printable

`printable(v)` memberi tahu apakah shape bisa menulis `v` sehingga terbaca kembali sama. Secara bawaan semua nilai bisa. Timpalah metode ini bila ada yang tidak bisa, misalnya nama yang lebih panjang dari kolomnya.

Build mencoba nilai contoh yang diterima `printable`. Nilai yang tidak terbaca kembali sama adalah **E0114**.

<!-- en: 9ea621455a -->
### describe

`describe()` menyebutkan apa yang dibaca shape, misalnya `re"\d+-\d+"`. Pesan kesalahan menyebut shape dengan teks ini.

<!-- en: 9fab0260a2 -->
### Kegagalan komponen dikumpulkan

Membaca dua komponen `Int` dari `"abc,def"` melaporkan **dua** cacat, bukan hanya yang pertama.

<!-- en: 4ec23a3029 -->
### Shape tanpa kehilangan dan lensa

Shape tanpa kehilangan mengubah satu nilai di sebuah berkas dan membiarkan semua byte lain. `isLossless()` memberi tahu apakah sebuah shape demikian.

```onion
val r   = file"app.conf".readLossless(configShape).get()
val out = r.edit { v -> v.copy(port = 9090) }.render()
// diff app.conf out  ->  one changed line
```

| Panggilan | Hasil |
|---|---|
| `shape.parseLossless(text)` | Sebuah `Lossless[T]`: nilainya, dan `Residue` di sekitarnya (komentar, spasi, urutan kunci) |
| `r.value()`, `r.residue()` | Kedua bagian itu |
| `r.withValue(v)`, `r.edit { v -> ... }` | Hal yang sama dengan nilai lain |
| `r.render()` | Teksnya kembali. Hanya yang Anda ubah yang ditulis baru |
| `shape.printLossless(value, residue)` | Teks dari keduanya. Residue harus berasal dari shape yang sama |

Tanda urutan byte (BOM) di awal berkas juga dipertahankan.

`Shapes::config` dan `Shapes::yaml` membuat shape tanpa kehilangan di balik `shape name = config` dan `shape name = yaml`. `Shapes::regex` dan `Shapes::json` membuat yang di balik `shape name = re"..."` dan `shape name = json`.

Teks `config` memuat satu `key = value` per baris:

- `=` pertama membelah baris. Spasi di sekitarnya bebas, dan baris kosong diabaikan.
- Baris yang diawali `#` adalah komentar. Tidak ada komentar setelah nilai: `host = a.com  # main` membaca `host` sebagai `"a.com  # main"`.
- Spasi di awal dan akhir nilai dibuang. Tanda kutip ganda mempertahankannya: `name = "  padded  "`. Di dalamnya hanya `\"` dan `\\` yang merupakan escape, jadi `\n` tetap dua karakter.
- `print` memberi tanda kutip pada teks hanya bila teks itu berspasi di awal atau akhir, atau diawali `"`.
- Nilai berkutip tanpa `"` penutup, atau dengan `"` telanjang di dalamnya, adalah sebuah `Defect`.

<!-- en: 20c2177991 -->
### JSON terstruktur dan JSON Schema

Komponen sebuah shape json boleh berupa:

- skalar, enum, nilai `java.time`, `BigDecimal`, `BigInteger`, `UUID`, atau `URI`
- record yang mendeklarasikan shape json
- `List[T]` atau `Map[String, T]` dari semua itu
- `T?` dari yang mana pun: kuncinya boleh tidak ada atau `null`

Cacat di dalamnya membawa path-nya, misalnya `actions[2].owner`.

`jsonSchema()` menghasilkan JSON Schema dari shape json sebagai teks. Ini cocok untuk keluaran terstruktur LLM: objeknya tertutup, dan `required` mendaftar setiap komponen yang bukan `T?` dan tidak punya nilai bawaan.

```onion
val schema = Json::parse(summaryShape.jsonSchema())   // embed in a request body
```

- `hasJsonSchema()` hanya benar untuk shape json. Untuk shape lain, `jsonSchema()` melempar `UnsupportedOperationException`.
- `shape.describe("owner", "Who does it")` menambahkan keterangan satu komponen ke skema. Nama yang tidak dimiliki shape menjadi `IllegalArgumentException`.
- `Shapes::ofClass(type)` menghasilkan shape yang dideklarasikan sebuah kelas, atau shape bawaan untuk enum, tanggal, dan sejenisnya.
- `Shapes::json(names, tags, nested, build, explode)` membangun shape tanpa record. Kompilator memakainya.

<!-- en: 5e3c5fd15e -->
### Kombinator

| Panggilan | Hasil |
|---|---|
| `shape.eachLine(text)` | Satu `Outcome[T]` untuk setiap baris, baik atau buruk. `Outcome::values` dan `Outcome::defects` memisahkannya |
| `shape.lines()` | `Shape[List[T]]` dengan satu nilai per baris; satu baris buruk menggagalkan semuanya |
| `shape.sepBy(separator)` | `Shape[List[T]]` dari nilai di antara pemisah; satu nilai buruk menggagalkan semuanya |
| `shape.list()` | `Shape[List[T]]` dari array JSON, hanya untuk shape json |
| `shape.xmap(forward, backward)` | Shape dari tipe lain, dengan satu fungsi untuk tiap arah |
| `shape.orElse(other)` | Membaca dengan `other` bila yang ini gagal, dan mencetak dengan yang ini |

<!-- en: adffaadfc7 -->
## Modul Scalars

Membaca angka dan boolean secara ketat (`onion.Scalars`). Pengurai yang diturunkan Onion untuk `from re"..."` dan `shape` memakainya.

<!-- en: 84b77bd3ee -->
### Mengapa bukan `Boolean::parseBoolean`?

`Boolean::parseBoolean` mengubah semua selain `"true"` menjadi `false`, termasuk `"yes"` dan `"1"`. `Scalars::toBoolean` melempar exception:

```onion
Scalars::toBoolean("TRUE")     // true
Scalars::toBoolean("false")    // false
Scalars::toBoolean("yes")      // throws IllegalArgumentException
Scalars::isBoolean("yes")      // false -- check before you call toBoolean
```

<!-- en: 4fe91e5b29 -->
### Scalars::read

Membaca teks sebagai tipe yang disebut tag: `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, atau `Byte`. Teks yang buruk menghasilkan `Defect`, bukan exception:

```onion
import { onion.Scalars; onion.Outcome; }

val port: Outcome[Object] = Scalars::read("Int", "8080", null, "port")
println(port.get())                                    // 8080

val bad: Outcome[Object] = Scalars::read("Int", "http", null, "port")
println(bad.defects().get(0).describe())                // port: expected Int, found http
```

Argumen ketiga adalah `Origin` teks itu, atau `null`. Yang keempat adalah path yang disebut cacatnya.

<!-- en: 276dbd6898 -->
### Scalars::coerce

Sama, tetapi untuk nilai yang sudah dibaca, misalnya dari `Json` atau `Yaml`. Nilai dari jenis lain adalah cacat:

```onion
Scalars::coerce("Int", 8080, null, "port")        // Outcome::ok(8080)
Scalars::coerce("Int", "8080", null, "port")      // Outcome::ok(8080) -- numeric string still parses
Scalars::coerce("Int", [1, 2], null, "port")      // a defect: expected Int, found an array
```

<!-- en: fb4e7c0cc6 -->
### Scalars::isStrictDecimal dan Scalars::integral

Dua pemeriksaan yang mendasari `read` dan `coerce`.

```onion
Scalars::isStrictDecimal("1.5e3")   // true: sign, digits, fraction, exponent
Scalars::isStrictDecimal("NaN")     // false, like "Infinity", "1.5f" and "0x1p3"
Scalars::integral(42, 0L, 255L)     // 42
Scalars::integral(42.5, 0L, 255L)   // null: not a whole number
Scalars::integral(300, 0L, 255L)    // null: outside the range
```

- `isStrictDecimal(text)`: benar untuk angka desimal biasa atau notasi ilmiah. `null` menghasilkan salah.
- `integral(n, min, max)`: `n` sebagai `Long` bila merupakan bilangan bulat di dalam `[min, max]`, selain itu `null`. Sebuah angka tidak pernah berputar atau terpotong menjadi angka lain.

<!-- en: 799dd66e80 -->
## Antarmuka fungsi

Tipe fungsi bawaan untuk lambda dan closure. Tulislah sebagai panah: `Int -> Int`, `(Int, Int) -> Int`, `() -> Int`, dan `(Int -> Int)?` untuk yang boleh null. Bagi Java, semuanya adalah antarmuka `onion.Function0` sampai `Function10`. Anda bisa memanggil sebuah nilai dengan `f(args)` sebagai singkatan dari `f.call(args)`.

<!-- en: 4f105d636d -->
### Function0

Fungsi tanpa parameter:

```onion
val func: () -> Int = () -> { return 42; }
val result: Int = func()
```

<!-- en: c262a3065c -->
### Function1

Fungsi dengan satu parameter:

```onion
val double: Int -> Int = (x: Int) -> { return x * 2; }
val result: Int = double(5)
```

<!-- en: cfe8a39d0b -->
### Function2

Fungsi dengan dua parameter:

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val result: Int = add(3, 7)
```

<!-- en: ca6227d2c9 -->
### Function3 sampai Function10

Fungsi dengan 3 sampai 10 parameter mengikuti pola yang sama.

<!-- en: 774910e20e -->
## Kelas pembungkus

Kelas Java untuk tipe primitif, dengan nama yang diawali `J`.

<!-- en: 59ee7071bd -->
### JInteger

Operasi Integer:

```onion
val i: Int = JInteger::parseInt("42")
val s: String = JInteger::toString(42)
val max: Int = JInteger::MAX_VALUE
val min: Int = JInteger::MIN_VALUE
```

<!-- en: 2b119dbffa -->
### JLong

Operasi Long:

```onion
val l: Long = JLong::parseLong("1234567890")
val s: String = JLong::toString(1234567890L)
```

<!-- en: 0ac454b1e9 -->
### JDouble

Operasi Double:

```onion
val d: Double = JDouble::parseDouble("3.14")
val s: String = JDouble::toString(3.14)
```

<!-- en: 99c111638e -->
### JBoolean

Operasi Boolean:

```onion
val b: Boolean = JBoolean::parseBoolean("true")
val s: String = JBoolean::toString(true)
```

<!-- en: 019b45d330 -->
## Kelas Java yang umum

Kelas pustaka standar Java yang sering dipakai.

<!-- en: cd55abbab6 -->
### String

Operasi string (langsung tersedia):

```onion
val text: String = "Hello, World!"
val upper: String = text.toUpperCase()
val lower: String = text.toLowerCase()
val length: Int = text.length()
val sub: String = text.substring(0, 5)
val contains: Boolean = text.contains("World")
val starts: Boolean = text.startsWith("Hello")
val ends: Boolean = text.endsWith("!")
val first: Char = text[0]            // the character at an index
foreach c in text { print(c) }       // walks the characters
```

<!-- en: d88112b478 -->
### StringBuilder

Membangun string secara efisien:

```onion
import { java.lang.StringBuilder; }

val builder: StringBuilder = new StringBuilder()
builder.append("Hello")
builder.append(" ")
builder.append("World")
val result: String = builder.toString()
```

<!-- en: 58f7c59c99 -->
### ArrayList

Array dinamis:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]
list.add("First")
list << "Second"  // Using << operator
val size: Int = list.size()
val item: Object = list.get(0)
list.remove(0)
val empty: Boolean = list.isEmpty()
```

<!-- en: 7a23a7504c -->
### HashMap

Map kunci-nilai:

```onion
import { java.util.HashMap; }

val map: HashMap[String, String] = new HashMap[String, String]
map.put("key1", "value1")
map.put("key2", "value2")
val value: Object = map.get("key1")
val has: Boolean = map.containsKey("key1")
val size: Int = map.size()
```

<!-- en: f4f635fdd3 -->
### File

Operasi berkas:

```onion
import { java.io.File; }

val file: File = new File("data.txt")
val exists: Boolean = file.exists()
val isFile: Boolean = file.isFile()
val isDir: Boolean = file.isDirectory()
val name: String = file.getName()
val path: String = file.getPath()
val length: Long = file.length()
```

<!-- en: 327916afe8 -->
### BufferedReader

Membaca teks:

```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

val reader: BufferedReader = new BufferedReader(
  new FileReader("file.txt")
)

var line: String? = null
while (line = reader.readLine()) != null {
  IO::println(line)
}

reader.close()
```

<!-- en: 4ececc4c8f -->
### BufferedWriter

Menulis teks:

```onion
import {
  java.io.BufferedWriter;
  java.io.FileWriter;
}

val writer: BufferedWriter = new BufferedWriter(
  new FileWriter("output.txt")
)

writer.write("Hello, World!")
writer.newLine()
writer.close()
```

<!-- en: 9a75f1a219 -->
## Range

Tipe runtime di balik literal rentang `a..b` (termasuk ujungnya) dan `a..<b` (tanpa ujungnya), `onion.Range`. Tipe ini adalah `Iterable[Int]`, jadi langsung bisa dipakai di `foreach` dan dengan [metode `Iterable`](#iterable-methods), dan juga punya beberapa anggota sendiri:

```onion
val r = 2..5                 // Range(2..<6), inclusive endpoint folded in
r.start()                    // 2, the first value
r.endExclusive()             // 6, one past the last value (works the same for a..<b)
r.isEmpty()                  // false
r.size()                     // 4
r.contains(3)                // true
r.contains(9)                // false
r.toString()                 // "Range(2..<6)"; empty ranges print "Range(empty)"

foreach i: Int in r { IO::println(i) }   // 2 3 4 5

val evens = (1..10).filter { x -> x % 2 == 0 }   // a List[Int]: [2, 4, 6, 8, 10]
evens.size                   // 5
```

<!-- en: 50f8371691 -->
### Rentang nilai lain

Batas yang tidak keduanya `Int` menghasilkan sebuah kelas dari `onion.Interval`:

| Ditulis | Tipe | Dalam `foreach` |
|---|---|---|
| `1L..n` (`Int` di samping `Long` dilebarkan) | `Interval.Longs` | ya |
| `'a'..'z'` | `Interval.Chars` | ya |
| `from..to`, dua `LocalDate` | `Interval.Days` | ya, sehari demi sehari |
| `0.0..<1.0` | `Interval.Doubles` | tidak |
| dua nilai dari `Comparable` lain apa pun | `Interval[T]` | tidak |

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 01-31, 02-01
(from..<from.plusDays(15)).step(7)      // once a week: a List of 01-30, 02-06, 02-13
(from..<from.plusDays(15)).size         // 15
0.5 in 0.0..<1.0                        // true
"m" in "a".."n"                         // true: any Comparable
```

- Semuanya punya `start()`, `end()`, `isInclusive()`, `isEmpty()`, dan `contains(x)`, yang dipanggil oleh `in`.
- Yang diterima `foreach` juga punya `size`, `step(n)`, dan metode-metode di bawah.
- Batas yang tidak punya urutan satu sama lain, seperti `1.."x"`, adalah E0000.
- Untuk itu kompilator memanggil `Interval::longs`, `Interval::doubles`, `Interval::chars`, `Interval::days`, dan `Interval::of`. `Interval::of(a, b, true)` adalah `a..b`, dan `false` mengecualikan ujungnya.

<!-- en: a485820ff8 -->
## Lazy

`xs.lazy` memberikan nilai dari `Iterable` apa pun satu per satu, ketika ada yang meminta nilai berikutnya (`onion.Lazy`). Gunakan ketika sebuah langkah lambat, ketika nilainya banyak, atau ketika nilainya tidak berujung:

```onion
val hit = (1..1000).lazy.map { id -> id * id }.find { n -> n > 50 }   // 64, after 8 steps
Lazy::iterate(1) { n -> n * 2 }.takeWhile { n -> n < 100 }.toList     // [1, 2, 4, 8, 16, 32, 64]
val fib = Lazy::iterate(new Pair(0, 1)) { (a, b) -> new Pair(b, a + b) }.map { (a, _) -> a }
fib.take(6).toList                                                    // [0, 1, 1, 2, 3, 5]

var page = 0
val rows = Lazy::generate { page++; if page > 3 { null } else { [page, page * 10] } }.flatMap { p -> p }
rows.toList                                                           // [1, 10, 2, 20, 3, 30]
```

- Langkah yang memberikan `Lazy` lain dan belum mengerjakan apa pun: `map`, `filter`, `filterNot`, `mapNotNull`, `flatMap`, `take`, `drop`, `takeWhile`, `dropWhile`, `distinct`, `chunked`, `zip`, `onEach`.
- `foreach` dan semua metode lain milik `Iterable` yang mengerjakannya, setiap kali dari awal. `toList` menyimpan hasilnya.
- `Lazy::iterate(first) { x -> next }` tidak berujung. `Lazy::generate { ... }` berakhir pada `null` pertama. `Lazy::of(xs)` adalah `xs.lazy`.
- Dari yang tidak berujung, mintalah hanya hal yang ada jawabannya: `take(n)`, `find`, `first`, `any`. `toList` atau `sum` tidak akan pernah selesai.

<!-- en: cd2c65da63 -->
## Metode Iterable

Metode yang dimiliki setiap `Iterable`: rentang, `Deque`, `m.values()`, `List`, `Set`. Semuanya ditulis dalam Onion, di prelude, dan tidak memerlukan import. Penerimanya tidak boleh `null`. Metode ini menggantikan kelas `onion.Iterables`: lihat [Migrasi ke 1.0](../migration/pre-1.0.md).

```onion
val r = 1..5
r.toList()                                  // [1, 2, 3, 4, 5]; a new mutable List
r.map((x: Int) -> x * 2)                    // [2, 4, 6, 8, 10]; a new mutable List
r.filter((x: Int) -> x % 2 == 0)            // [2, 4]; a new mutable List
r.foldl(0, (acc: Int, x: Int) -> acc + x)   // 15; the start value when there are no elements
r.exists((x: Int) -> x > 4)                 // true if at least one element is accepted
r.forAll((x: Int) -> x > 0)                 // true if every element is accepted (true when empty)
```

- `foldl` berjalan dari kiri ke kanan: `f(f(f(init, x1), x2), x3)`.
- `exists` dan `forAll` berhenti di elemen pertama yang menentukan jawabannya.
- Predikat yang mengembalikan `null` dihitung sebagai `false` di `filter`, `exists`, dan `forAll`.
- Lambda di akhir juga bisa: `r.map { x -> x * 2 }`, `r.foldl(0) { acc, x -> acc + x }`.

<!-- en: 02b1369ce9 -->
### Pengelompokan, pengurutan, dan lainnya

Metode ini melakukan hal yang sama dengan metode `List` yang bernama sama. Penerimanya tetap seperti semula.

```onion
val r = 1..5
r.groupBy(x -> x % 2)                               // {1=[1, 3, 5], 0=[2, 4]}
r.groupBy(x -> x % 2, x -> x * 10)                  // {1=[10, 30, 50], 0=[20, 40]}; what each element adds
r.countBy(x -> x % 2)                               // {1=3, 0=2}
r.partition(x -> x > 3)                             // [[4, 5], [1, 2, 3]]
r.sortedBy(x -> -x)                                 // [5, 4, 3, 2, 1]
r.sortedByDescending(x -> x)                        // [5, 4, 3, 2, 1]
r.sortedWith((a, b) -> b - a)                       // [5, 4, 3, 2, 1]
r.maxBy(x -> x % 4)                                 // 3
r.minBy(x -> x % 4)                                 // 4
r.sumBy(x -> x * 2)                                 // 30
r.count(x -> x > 3)                                 // 2
r.find(x -> x > 3)                                  // 4
r.flatMap(x -> [x, x])                              // [1, 1, 2, 2, ...]
r.mapNotNull(x -> if x > 3 { x } else { null })     // [4, 5]
r.associateBy(x -> "k" + x)                         // {k1=1, k2=2, ...}
r.associateWith(x -> x * x)                         // {1=1, 2=4, ...}
r.toMap(x -> new Pair(x, x * x))                    // {1=1, 2=4, ...}
r.join(", ")                                        // "1, 2, 3, 4, 5"
r.reduce((a, b) -> a * b)                           // 120
r.fold(100, (a, x) -> a + x)                        // 115; the same as foldl
r.first()                                           // 1
r.last()                                            // 5
r.take(2)                                           // [1, 2]
r.drop(2)                                           // [3, 4, 5]
r.takeLast(2)                                       // [4, 5]
r.dropLast(2)                                       // [1, 2, 3]
r.scan(0, (a, x) -> a + x)                          // [0, 1, 3, 6, 10, 15]
r.takeWhile(x -> x < 3)                             // [1, 2]
r.dropWhile(x -> x < 3)                             // [3, 4, 5]
r.chunked(2)                                        // [[1, 2], [3, 4], [5]]
r.windowed(4)                                       // [[1, 2, 3, 4], [2, 3, 4, 5]]
r.windowed(3, 2)                                    // [[1, 2, 3], [3, 4, 5]]; each window starts 2 later
r.zipWithNext((a, b) -> b - a)                      // [1, 1, 1, 1]; without a function, pairs of neighbours
r.splitAt(2)                                        // Pair([1, 2], [3, 4, 5])
r.zip(["a", "b"]).size                              // 2 pairs: Pair(1, a), Pair(2, b)
r.zip(["a", "b"], (n, s) -> s + n)                  // [a1, b2]
r.withIndex()                                       // {0=1, 1=2, ...}
r.mapIndexed((i, x) -> i * x)                       // [0, 2, 6, 12, 20]
r.forEachIndexed((i, x) -> println(i + ": " + x))
r.onEach(x -> println(x))                           // calls the function, then gives the elements on
r.indexOfFirst(x -> x > 3)                          // 3
r.lazy()                                            // the same values, one at a time: see Lazy above
r.indexOfLast(x -> x < 3)                           // 1; -1 when no element is accepted
r.findLast(x -> x < 3)                              // 2; null when no element is accepted
r.reverse()                                         // [5, 4, 3, 2, 1]
r.reversed()                                        // the same; works on Java 17 too
r.filterIsInstance(Circle::class)                   // the elements that are a Circle, as a List[Circle]
r.distinct()                                        // [1, 2, 3, 4, 5]
r.distinctBy(x -> x % 2)                            // [1, 2]; the first element for each key
r.parallelMap(x -> x * x)                           // [1, 4, 9, 16, 25]; as map, several at a time
r.filterNot(x -> x > 3)                             // [1, 2, 3]
r.chunkWhile((a, b) -> b % 3 != 0)                  // [[1, 2], [3, 4, 5]]; a new list starts where it is false
r.combinations(2)                                   // [[1, 2], [1, 3], ...]; each way to choose 2, 10 in all
r.permutations()                                    // each order of the elements; n! lists, so for a few elements only
r.maxOf(x -> x * 2)                                 // 10; the value, where maxBy gives the element
r.minOf(x -> x * 2)                                 // 2; null when there are no elements, as for maxOf
r.toSet()                                           // the elements as a Set
r.any(x -> x > 4)                                   // true; the same as exists
r.all(x -> x > 4)                                   // false; the same as forAll
r.none(x -> x > 9)                                  // true
r.averageBy(x -> x * 2)                             // 6.0
r.mkString("-")                                     // "1-2-3-4-5"
r.contains(3)                                       // true
r.isEmpty()                                         // false
r.isNotEmpty()                                      // true
```

`maxBy`, `minBy`, `find`, `first`, `last`, dan `reduce` di sini mengembalikan `T?`: null bila elemen seperti itu tidak ada. `take`, `takeWhile`, dan `first` tidak membaca lebih jauh dari yang diperlukan.

Elemen dengan urutan alami bisa diurutkan, dan angka punya rata-rata. Tanpa elemen, `min` dan `max` melempar `NoSuchElementException`, dan `average` adalah `0.0`:

```onion
val r = 1..5
r.sorted()              // [1, 2, 3, 4, 5]
r.sortedDescending()    // [5, 4, 3, 2, 1]
r.min()                 // 1
r.max()                 // 5
r.minOrNull()           // 1
r.maxOrNull()           // 5
r.isSorted()            // true; false when an element is greater than the next
r.average()             // 3.0
```

Elemen yang mungkin null, dan baris sebuah tabel:

```onion
val found: List[Int?] = [1, null, 3]
val known: List[Int] = found.filterNotNull()    // [1, 3]
[[1, 2], [3, 4]].transpose()                    // [[1, 3], [2, 4]]; rows of different lengths throw
```

<!-- en: 649832d2be -->
### `map`, `filter`, dan `toList` pada List atau Set

`List` dan `Set` punya `map`, `filter`, atau `toList` sendiri. Yang mana yang dicapai sebuah panggilan bergantung pada tipe penerima yang dideklarasikan:

| Tipe yang dideklarasikan | `map`, `filter` | `toList` |
|---------------|-----------------|----------|
| `Set`, `HashSet`, `TreeSet`, kelas Set lain | `Set` baru | `List` baru |
| Selain itu: `List`, `ArrayList`, `Range`, `ArrayDeque`, `Iterable`, ... | `List` baru | `List` baru |

<!-- en: e20263a5ab -->
### Metode koleksi mengembalikan koleksi baru yang bisa Anda ubah

Ini berlaku untuk setiap metode koleksi yang dipanggil pada sebuah nilai: `xs.take(2)`, `m.keys()`, `s.union(t)`. Penerimanya tidak pernah berubah. Hasil bersarang (`groupBy`, `partition`, `zip`, `chunked`) juga baru dan bisa diubah.

```onion
val xs: List[Int] = [1, 2, 3]
val ys = xs.map { x -> x * 2 }
ys.add(8)                           // ys is [2, 4, 6, 8]; xs is unchanged
```

- **Pembuat koleksi tetap milik Java adalah pengecualiannya.** Yang dikembalikannya tidak bisa diubah.
- **Untuk hasil yang hanya bisa dibaca,** bungkuslah: `java.util.Collections::unmodifiableList(xs.take(2))`.

`exists`, `forAll`, dan `foldl` sama untuk setiap penerima.

<!-- en: d371f72d27 -->
### `fold`, `reduce`, dan `foldl` mulai dari nilai Anda

Hasil `xs.fold(init, f)`, `xs.reduce(init, f)`, dan `foldl` adalah nilai awal atau nilai yang dikembalikan `f`. Bila nilai awalnya primitif yang tidak null dan lambda hanya mengembalikan primitif, hasilnya tidak null, dan memasukkannya ke `Int` tidak memunculkan `[W0015]`:

```onion
val total: Int = xs.fold(0) { a, b -> a + b }        // no warning
val t: Int = keys.fold(0) { a, k -> m.get(k) }      // [W0015]: Map.get can return null
```

Lambda yang mengembalikan `null` tetap mendapat `[W0012]`, dan nilai awal yang boleh null (`Int?`) adalah `E0070`, seperti sebelumnya. `[W0015]` tetap ada untuk lambda yang mengembalikan nilai Java seperti `m.get(k)`, untuk nilai fungsi yang bukan lambda, dan untuk metode statis generik lain seperti `Objects::requireNonNullElse`.

<!-- en: d9ec230867 -->
### Mengurutkan List

```onion
val xs: List[Int] = [3, 1, 2]
xs.sort()                             // [1, 2, 3]; a new mutable List, xs is unchanged
xs.sort((a, b) -> b - a)              // xs is now [3, 2, 1]: java.util.List's own method, in place
val ys = xs.sort((a, b) -> a - b)     // [E0000]: that method returns void
```

- `xs.sort()` memakai urutan alami elemennya. Elemen itu harus `Comparable`: `[new Object()].sort()` adalah kesalahan kompilasi.
- Untuk salinan yang terurut menurut sebuah kunci, pakailah `xs.sortedBy { x -> key }`.

<!-- en: 6106aa0628 -->
## Modul Option

Tersedia lewat `onion.Option`.

- `Option::some(value)` / `Option::none()` / `Option::of(value)`
- `opt.isDefined()` / `opt.isEmpty()` / `opt.get()` — `get()` melempar `NoSuchElementException` pada `None`
- `opt.getOrElse(defaultValue)` / `opt.orElseGet(() -> default)` / `opt.orNull()`
- `opt.orElseThrow()` / `opt.orElseThrow(() -> customException)`
- `opt.orElse(otherOption)`
- `opt.map(f)` / `opt.flatMap(f)` / `opt.filter(predicate)` / `opt.forEach(action)`
- `opt.contains(value)` / `opt.exists(predicate)`
- `opt.fold(() -> ifEmpty, v -> ifPresent)` — meringkas menjadi satu nilai
- `opt.toList()` — daftar dengan nol atau satu elemen

<!-- en: 49fd21b570 -->
## Modul Result

Tersedia lewat `onion.Result`.

- `Result::ok(value)` / `Result::err(error)`
- `Result::ofNullable(value, errorIfNull)` / `Result::trying(operation)`
- `Result::all(results)`: `Ok` berisi semua nilai secara berurutan, atau `Err` pertama: `Result::all(lines.map(parse))`
- `res.isOk()` / `res.isErr()` / `res.get()` / `res.getError()` — `get()` melempar exception pada `Err`, `getError()` pada `Ok`
- `res.map(f)` / `res.mapError(f)` / `res.flatMap(f)` / `res.toOption()`
- `res.getOrElse(default)` / `res.orElseGet(() -> default)` / `res.orNull()`
- `res.getOrThrow()` / `res.getOrThrow(e -> customException)` — melempar kesalahannya (dibungkus bila bukan `Throwable`) atau exception hasil fungsi itu
- `res.forEach(action)` / `res.forEachError(action)`
- `res.fold(e -> ifErr, v -> ifOk)` — meringkas menjadi satu nilai
- `res.recover(e -> value)` / `res.recoverWith(e -> otherResult)` — menyelamatkan sebuah `Err`
- `res.exists(predicate)` / `res.toList()`
- Cocokkan menurut kasus: `case o: Result.Ok` / `case e: Result.Err`, lalu `o.value()` / `e.error()` dengan argumen tipe dari nilai yang diperiksa; `match` dengan kedua kasus sudah lengkap (lihat [Mencocokkan tipe Java bersarang](../guide/control-flow.md#matching-nested-java-types)). `Option.Some`/`Option.None` dan `Outcome.Ok`/`Outcome.Bad` dicocokkan dengan cara yang sama.

<!-- en: fd906bcfc4 -->
## Modul Future

Tersedia lewat `onion.Future`. Mewakili komputasi asinkron.

<!-- en: 53885aa99e -->
### Membuat Future

```onion
// Already completed with a value
val done: Future[Int] = Future::successful(42)

// Already failed
val fail: Future[Int] = Future::failed(new RuntimeException("error"))

// Run async on background thread
val async: Future[String] = Future::async { compute() }

// Async with exception handling
val safe: Future[Int] = Future::asyncThrowing {
  riskyOperation()
}

// Delay
val delayed: Future[Void] = Future::delay(1000L)  // 1 second
```

Jeda nol atau negatif selesai seketika, jadi `Future::delay(deadline - Timing::millis())` aman setelah tenggatnya lewat.

**Di Java 21 atau lebih baru, setiap tugas `Future::async` punya virtual thread.** Puluhan ribu tugas boleh menunggu pada saat yang sama, dan sebuah tugas boleh melakukan `await` pada tugas lain yang dimulainya.

- Sebelum Java 21, tugas-tugas berbagi satu thread per inti. Di sana, batasi tugas yang saling menunggu, atau pakailah `Concurrent::pool`.
- `ONION_JAVA_OPTS=-Donion.future.virtualThreads=false` kembali ke thread bersama.
- `Future::delay` tidak menahan thread selama menunggu, di versi mana pun.

<!-- en: b949229f49 -->
### Metode transformasi

```onion
val f: Future[Int] = Future::successful(10)

// Transform the value
f.map((x: Int) -> { return x * 2; })  // Future[Int] = 20

// Chain async operations
f.flatMap((x: Int) -> { return Future::successful(x + 1); })

// Filter (fails if predicate false)
f.filter((x: Int) -> { return x > 0; })

// Alias for flatMap (used by do notation)
f.bind((x: Int) -> { return Future::successful(x); })
```

<!-- en: 248f8a1954 -->
### Penanganan kesalahan

```onion
val f: Future[Int] = Future::failed(new RuntimeException("oops"))

// Recover with value
f.recover((e: Throwable) -> { return 0; })

// Recover with another Future
f.recoverWith((e: Throwable) -> { return Future::successful(42); })

// Transform error
f.mapError((e: Throwable) -> { return new CustomException(e); })
```

<!-- en: 0ccd2f943c -->
### Callback

```onion
val f: Future[String] = Future::async { "result" }

f.onSuccess((value: String) -> { IO::println(value); })
f.onFailure((error: Throwable) -> { IO::println(error); })
f.onComplete(
  (value: String) -> { IO::println("ok: " + value); },
  (error: Throwable) -> { IO::println("err: " + error); }
)
```

<!-- en: bd61b33385 -->
### Operasi yang memblokir

```onion
val f: Future[Int] = Future::successful(42)

f.await()              // Block and get result (throws on failure)
f.awaitTimeout(5000L)  // Block with timeout in ms
f.getOrElse(0)         // Get result or default on failure
```

<!-- en: 8dcb41015d -->
### Batas waktu

`f.timeout(limit)` adalah Future yang gagal dengan `TimeoutException` bila `f` tidak menghasilkan apa pun tepat waktu. Berbeda dengan `awaitTimeout`, metode ini tidak memblokir apa pun, jadi jawabannya bisa diberikan di dalam rantai:

```onion
val price: Future[Int] = Future::async { askShop() }
  .timeout(duration"2s")          // or timeout(2000L), in milliseconds
  .recover { e -> 0 }
```

Tugasnya sendiri tidak dihentikan. Hanya hasilnya yang tidak lagi ditunggu.

<!-- en: aa8c88ab94 -->
### Menanyakan status

```onion
f.isCompleted()  // true if done (success or failure)
f.isSuccess()    // true if completed successfully
f.isFailure()    // true if completed with error
```

Metode ini **tidak memblokir**: yang dilaporkan adalah keadaan future *saat ini*, jadi future yang masih berjalan memberi `false` untuk `isSuccess()` maupun `isFailure()`. Untuk menunggu hasilnya, pakailah `await()`/`getOrElse()` (atau `onSuccess`/`onFailure`/`recover`), bukan memeriksa `isFailure()` berulang-ulang.

<!-- en: 0c0dba28b0 -->
### Menggabungkan Future

```onion
val f1: Future[Int] = Future::successful(1)
val f2: Future[Int] = Future::successful(2)

// Zip into tuple-like array
f1.zip(f2)  // Future[List[Object]] = [1, 2]

// Race: first to complete wins
f1.race(f2)

// Wait for all
Future::all(f1, f2, f3)  // Future[List[Int]] = [1, 2, 3]
Future::all([f1, f2, f3])  // same, but takes a List[Future[T]] built at runtime

// First to complete
Future::first(f1, f2, f3)  // or a List[Future[T]]
```

<!-- en: 1458b55daf -->
### Konversi

```onion
val f: Future[Int] = Future::successful(42)

f.toOption()  // Option[Int] - Some(42) or None (blocks)
f.toResult()  // Result[Int, Throwable] (blocks)
f.underlying() // Java CompletableFuture for interop

// The reverse direction: wrap a Java CompletableFuture as a Future
val cf: java.util.concurrent.CompletableFuture[Int] = someJavaApi()
val wrapped: Future[Int] = Future::fromCompletableFuture(cf)
```

<!-- en: f3f2542bf9 -->
### Dukungan notasi do

Future bekerja dengan notasi do untuk menyusun langkah asinkron secara berurutan:

```onion
val result: Future[Int] = do[Future] {
  x <- Future::async { fetchA() }
  y <- Future::async { fetchB(x) }
  yield x + y
}
```

<!-- en: 9a0e5bb037 -->
## Modul Rand

Utilitas pembuat angka acak lewat `onion.Rand`.

<!-- en: fd0b8e8a06 -->
### Rand::nextInt / nextLong / nextDouble / nextBoolean

Menghasilkan angka acak:

```onion
val randomInt: Int = Rand::nextInt()            // Random Int
val randomLong: Long = Rand::nextLong()         // Random Long
val randomDouble: Double = Rand::nextDouble()   // 0.0 to 1.0
val randomBool: Boolean = Rand::nextBoolean()   // Random Boolean
```

<!-- en: 260ca54a1c -->
### Rand::nextInt (berbatas)

Menghasilkan bilangan bulat acak dalam suatu rentang:

```onion
val dice: Int = Rand::nextInt(6) + 1      // 1 to 6
val percent: Int = Rand::nextInt(100)     // 0 to 99
val d20: Int = Rand::nextInt(1, 21)       // 1 to 20 (min, exclusive max)
```

`max` tidak termasuk, seperti pada `a..<b`, `ThreadLocalRandom` milik Java, dan `Random.nextInt(from, until)` milik Kotlin. Jadi `Rand::nextInt(0, xs.size)` adalah indeks yang sah untuk `xs`. `randomInt` milik `OnionMath`, yang `max`-nya termasuk, sudah dihapus (lihat `docs/migration/pre-1.0.md`).

<!-- en: 5ccd910845 -->
### Rand::nextLong (berbatas)

Menghasilkan long acak dalam suatu rentang:

```onion
val bigId: Long = Rand::nextLong(1000000L)   // 0 to 999999
```

<!-- en: 5ef452e222 -->
### Rand::nextDouble (berbatas)

```onion
val small: Double = Rand::nextDouble(10.0)         // 0.0 to 10.0
val ranged: Double = Rand::nextDouble(1.0, 2.0)    // 1.0 to 2.0
```

<!-- en: d933328eb5 -->
### Rand::choice

Memilih satu elemen acak dari sebuah daftar:

```onion
val colors: List[String] = ["red", "green", "blue"]
val picked: String = Rand::choice(colors)
```

<!-- en: ad08dd44ae -->
### Rand::shuffle

Menghasilkan salinan daftar yang sudah dikocok:

```onion
val cards: List[String] = ["A", "B", "C", "D"]
val shuffled: List[String] = Rand::shuffle(cards)
```

<!-- en: 9f6d727c0c -->
### Rand::sample

Memilih `n` elemen acak yang berbeda dari sebuah daftar, tanpa pengembalian:

```onion
val deck: List[String] = ["A", "B", "C", "D", "E"]
val hand: List[String] = Rand::sample(deck, 3)   // 3 distinct cards
```

`choice`, `shuffle`, dan `sample` menerima `java.util.Random` sebagai argumen terakhir. Dengan seed yang sama, pilihannya sama di setiap kali jalan:

```onion
val random = new java.util.Random(42L)
val order = Rand::shuffle(["A", "B", "C"], random)
```

<!-- en: 125e1f55e5 -->
### Rand::uuid

Menghasilkan string UUID acak:

```onion
val id: String = Rand::uuid()   // e.g. "3fa85f64-5717-4562-b3fc-2c963f66afa6"
```

<!-- en: 439935e02b -->
### Rand::token

Membuat rahasia yang tidak bisa ditebak siapa pun, untuk tautan reset atau kunci API:

```onion
val token: String = Rand::token()      // 43 characters, safe in a URL; 256 random bits
val short: String = Rand::token(16)    // from 16 random bytes, the least it accepts
```

<!-- en: a84aa96b84 -->
## Modul Assert

Asersi pengujian lewat `onion.Assert`. Melempar `AssertionError` bila gagal.

<!-- en: 281ddcbb66 -->
### Asersi dasar

```onion
Assert::isTrue(x > 0)
Assert::isFalse(list.isEmpty())
Assert::equals(expected, actual)
Assert::notEquals(a, b)
```

Masing-masing juga punya overload yang menerima pesan kegagalan sendiri sebagai argumen terakhir:

```onion
Assert::isTrue(x > 0, "x must be positive")
Assert::isFalse(hasErrors, "must not have errors")
Assert::equals(expected, actual, "expected and actual should match")
Assert::notEquals(a, b, "a and b should differ")
```

`Assert::equals` pada teks beberapa baris menunjukkan baris mana yang berbeda:

```text
The texts differ from line 4 on (- expected, + actual):
    ...
    b
    c
  - d
  + D
    e
```

<!-- en: 20506b35a2 -->
### Asersi null

```onion
Assert::notNull(result)
Assert::isNull(errorMessage)
```

Metode ini juga menerima pesan kegagalan sendiri:

```onion
Assert::notNull(result, "result must not be null")
Assert::isNull(errorMessage, "errorMessage should be null")
```

<!-- en: 444763b0ee -->
### Kegagalan eksplisit

```onion
if invalidState {
  Assert::fail("Should not reach here")
}
```

<!-- en: 88e3f657bb -->
## Modul Timing

Utilitas pengukur waktu lewat `onion.Timing`.

<!-- en: a906f44dcf -->
### Mengambil waktu saat ini

```onion
val startNanos: Long = Timing::nanos()     // High-precision (System.nanoTime)
val startMillis: Long = Timing::millis()   // Wall clock (System.currentTimeMillis)
```

<!-- en: 1c33f4b282 -->
### Mengukur waktu yang berlalu

```onion
val start: Long = Timing::nanos()
// ... some operation ...
val elapsedNs: Long = Timing::elapsedNanos(start)      // Elapsed in nanoseconds
val elapsedMs: Double = Timing::elapsedMs(start)       // Elapsed in milliseconds (double, sub-ms precision)
val elapsedMillis: Long = Timing::elapsedMillis(start) // Elapsed in milliseconds since a Timing::millis() start
```

<!-- en: 8e9a6bc8b7 -->
### Memformat waktu

```onion
val nanos: Long = 1234567890L
val formatted: String = Timing::formatNanos(nanos)   // "1.23s"
// Output formats: "123ns", "45.67us", "12.34ms", "1.23s"

val millis: Long = 125000L
val formattedMs: String = Timing::formatMillis(millis)  // "2m5s"
// Output formats: "500ms", "1.23s", "2m30s"
```

<!-- en: 209b21562f -->
### Tidur

```onion
Timing::sleep(1000L)        // Sleep for 1000 milliseconds
Timing::sleepNanos(500000L) // Sleep for 500,000 nanoseconds
```

Durasi nol atau negatif langsung selesai, jadi `Timing::sleep(deadline - Timing::millis())` aman setelah tenggatnya lewat.

<!-- en: 21faf9bec4 -->
### Mengukur lama jalannya fungsi

```onion
// Measure and print execution time, return result
val result: Int = Timing::measure { expensiveOperation() }
// Prints: "Elapsed: 123.45ms"
val result2: Int = Timing::measure("task") { expensiveOperation() }
// Prints: "task: 123.45ms"

// Same, but for a function that returns nothing
Timing::measureVoid { expensiveOperation() }
// Prints: "Elapsed: 123.45ms"
Timing::measureVoid("task") { expensiveOperation() }
// Prints: "task: 123.45ms"

// Get execution time in nanoseconds without printing
val timeNanos: Long = Timing::time { expensiveOperation() }
```

<!-- en: ce3d5cd8bf -->
## Modul Log

Menulis baris log ke kesalahan standar, masing-masing dengan waktu dan tingkatnya (`onion.Log`).

```onion
Log::info("listening", ["port": 8080])
Log::warn("slow answer", ["ms": 1240, "path": path])
Log::error("could not save " + id, e)      // the stack trace follows
Log::debug("cache: " + cache)              // hidden unless asked for
```

```text
2026-12-22T09:25:23.120+09:00 INFO  listening port=8080
```

Setiap tingkat menerima pesan, atau pesan dan `Map` berisi bidang. `warn` dan `error` juga menerima exception; `error` menerima bidang dan exception sekaligus.

Lingkungan mengatur apa yang ditampilkan, jadi program tidak perlu diubah:

| Variabel | Nilai | Bawaan |
|---|---|---|
| `ONION_LOG` | `debug`, `info`, `warn`, `error`, `off` | `info` |
| `ONION_LOG_FORMAT` | `text`, `json` (satu objek per baris) | `text` |

- `Log::setLevel("debug")` dan `Log::setFormat("json")` melakukan hal yang sama dari program, dan lebih diutamakan.
- `Log::isEnabled("debug")` memberi tahu apakah sebuah baris akan ditampilkan. Pakailah untuk melewati pekerjaan yang mahal.
- Ganti baris di pesan atau bidang ditulis sebagai `\n`, jadi teks dari luar tidak bisa memalsukan sebuah baris.
- Di JSON, kunci milik baris itu sendiri adalah `time`, `level`, `message`, dan `error`. Bidang dengan salah satu nama itu ditulis sebagai `field.<name>`.

<!-- en: ba6138c321 -->
## Modul Strings

Utilitas string (`onion.Strings`, diimpor otomatis):

```onion
Strings::split("a,b,c", ",")          // List[String] ["a","b","c"]
"a, b;c".split(re"[,;]\s*")         // List[String] ["a","b","c"]: the parts between the matches
Strings::splitRegex("a1b2c", "[0-9]") // List[String] ["a","b","c"]
Strings::split("a,b,,", ",")          // ["a","b","",""]: trailing empty fields are kept
Strings::join(parts, "-")             // arrays or Lists
Strings::upper(s)
Strings::lower(s)
Strings::trim(s)
Strings::replace(s, "a", "b")
Strings::replaceRegex(s, "[0-9]+", "#")
Strings::startsWith(s, p)
Strings::endsWith(s, p)
Strings::contains(s, sub)      // sub may be one character
Strings::padLeft(s, 8, '0')
Strings::padRight(s, 8, ' ')
Strings::repeat(s, 3)
Strings::times("=", 40)     // the same as "=" * 40
```

Fungsi huruf besar/kecil dan pemeriksaan:

```onion
Strings::capitalize("hello")             // "Hello"
Strings::decapitalize("Hello")           // "hello"
Strings::capitalizeWords("a b c")        // "A B C"
Strings::toCamelCase("user_name")        // "userName"; also from `user-name`, `user name`, `UserName`
Strings::toPascalCase("user_name")       // "UserName"
Strings::toSnakeCase("HTTPServerPort")   // "http_server_port"
Strings::toKebabCase("userName")         // "user-name"
Strings::equalsIgnoreCase(a, b)
Strings::containsIgnoreCase(s, sub)
Strings::count("banana", "a")            // 3
Strings::count("a1b2", (c) -> c.isDigit()) // 2, also `"a1b2".count { c -> c.isDigit() }`
Strings::filter("a1b2", (c) -> c.isDigit()) // "12"
Strings::map("ab", (c) -> c.toUpperCase()) // [A, B], a List
Strings::all("42", (c) -> c.isDigit())    // true: every character passes; also `any`
Strings::any("a1", (c) -> c.isDigit())    // true
Strings::isEmpty("")  // true
Strings::isBlank("   ")  // true
Strings::reverse("abc")                  // "cba"
Strings::lines("a\nb\r\nc")              // List[String] ["a","b","c"]
```

Empat metode teks menerima literal regex:

```onion
Strings::matches("a1", re"\w+")                       // true: the whole text; also "a1".matches(re"\w+")
Strings::findAll("a1b22", re"\d+")                    // ["1", "22"]
Strings::replaceAll("a1b22", re"\d+", "#")            // "a#b#"; `$1` is the first group
Strings::replaceAll("a1b22", re"\d+", (m) -> "<" + m[0] + ">")   // "a<1>b<22>"
```

Karakter punya pemeriksaan sendiri: `c.isDigit()`, `c.isLetter()`, `c.isLetterOrDigit()`, `c.isWhitespace()`, `c.isUpperCase()`, `c.isLowerCase()`, `c.toUpperCase()`, `c.toLowerCase()`, dan `c.digit()`, yaitu nilai `'7'` sebagai `Int` (-1 bila bukan digit). `'a'.code()` adalah 97.

Membentuk dan mengurai string:

```onion
Strings::removePrefix("unhappy", "un")   // "happy"
Strings::substringBefore("a.tar.gz", ".")      // "a", also "a.tar.gz".substringBefore("."); the whole text when there is no separator
Strings::substringAfter("a.tar.gz", ".")       // "tar.gz"
Strings::substringBeforeLast("a.tar.gz", ".")  // "a.tar"
Strings::substringAfterLast("a.tar.gz", ".")   // "gz"
Strings::take("2026-12-24", 4)           // "2026", also "2026-12-24".take(4); n is clamped
Strings::drop("2026-12-24", 5)           // "12-24"
Strings::takeLast("2026-12-24", 2)       // "24"
Strings::dropLast("2026-12-24", 3)       // "2026-12"
Strings::takeWhile("12px", (c) -> c.isDigit()) // "12", also "12px".takeWhile { c -> c.isDigit() }
Strings::dropWhile("12px", (c) -> c.isDigit()) // "px"
Strings::toList("abc")                   // ['a', 'b', 'c'], a List[Char]
Strings::removeSuffix("running", "ing")  // "runn"
Strings::truncate("hello world", 8, "...")   // "hello..."
Strings::center("hi", 6, '*')            // "**hi**"
Strings::ifBlank("   ", "default")       // "default"
Strings::words("  a  b  c ")             // List[String] ["a","b","c"]
Strings::chars("abc")                    // List ["a","b","c"]
Strings::substring("hello", 1)  // "ello"
Strings::substring("hello", 1, 3)  // "el"
Strings::slice("hello", 1..3)            // "ell", what "hello"[1..3] calls; throws outside the string
Strings::indexOf("hello", "l")  // 2
Strings::lastIndexOf("hello", "l")  // 3
```

Penguraian yang melempar `NumberFormatException` (`"not an integer: \"abc\""`) pada masukan yang buruk, dengan aturan yang sama seperti bentuk aman terhadap null di bawah; bisa juga dipanggil sebagai `"42".toInt()`:

```onion
Strings::toInt("42")
Strings::toLong("100")
Strings::toDouble("3.14")
```

Penguraian aman terhadap null (mengembalikan `null` atau nilai cadangan alih-alih melempar exception):

```onion
Strings::toIntOrNull("42")               // 42, or null if not an int
Strings::toLongOrNull("100")
Strings::toDoubleOrNull("3.14")
Strings::toIntOr("nope", 0)              // 0
```

`toDoubleOrNull` hanya menerima angka desimal biasa atau notasi ilmiah (`3.14`, `-2.5e10`); bentuk literal Java seperti `1d`, `0x1p3`, `NaN`, dan `Infinity` menghasilkan `null`.

Sebagian besar juga merupakan metode string: `s.capitalize()`, `s.padLeft(8, '0')`. `String` milik Java punya beberapa metode bernama sama. Panggilan pada nilai menjalankan milik Java:

| Panggilan pada nilai | Yang dilakukannya | Bentuk `Strings::` |
|---|---|---|
| `s.split(",")` | menerima regex, menghasilkan `String[]`, membuang bidang kosong di akhir | menerima teks biasa, menghasilkan `List`, mempertahankannya |
| `s.substring(10)` melewati akhir string | melempar exception | menghasilkan `""` |
| `s.lines()`, `s.chars()` | menghasilkan stream Java | menghasilkan `List` |
| `s.repeat(-1)` | melempar exception | menghasilkan `""` |
| `s.isBlank()` | menganggap setiap spasi Unicode kosong, misalnya U+2003 | hanya menghitung yang dibuang `trim()` |
| `s.isEmpty()`, `s.trim()`, `s.contains(x)`, `s.startsWith(x)`, `s.endsWith(x)`, `s.indexOf(x)`, `s.lastIndexOf(x)`, `s.replace(a, b)`, `s.equalsIgnoreCase(x)` | melempar `NullPointerException` bila `s` berasal dari Java dan bernilai `null` | menganggap `null` sebagai teks kosong atau tidak ada |

`parts.join("-")` menulis elemen `null` sebagai `null`. `Strings::join(parts, "-")` melempar `NullPointerException` untuk elemen itu.

<!-- en: ca51fe9223 -->
## Modul Files

I/O berkas (`onion.Files`). Teks dibaca dan ditulis sebagai UTF-8 di setiap JDK dan platform; `Files::readText(path, charset)` dan `Files::writeText(path, content, charset)` menerima `java.nio.charset.Charset` untuk pengodean lain:

```onion
Files::readText("path.txt")            // whole file as String
Files::readLines("path.txt")           // List[String]
Files::eachLine("big.log") { line -> count(line) }   // for a large file: one line in memory at a time
Files::writeText("out.txt", content)
Files::writeLines("out.txt", lines)    // List[String] -> one line per entry
Files::appendText("out.txt", content)  // appends, creating the file if needed
Files::readBytes(path) / Files::writeBytes(path, bytes)
Files::list("dir")                     // List of entry names
Files::listFiles("dir")                // List of java.io.File entries
Files::glob("dir", "*.on")             // glob-matched names
Files::walk("dir")                     // every file under dir, recursively: relative paths, sorted
Files::delete(path) / Files::exists(path)
Files::isFile(path) / Files::isDirectory(path)
Files::mkdirs(path)                    // creates dir + missing parents
Files::withTempDir { dir -> build(dir) } // a temporary directory for the block, deleted afterwards
Files::replaceText(path, text)         // replaces the file in one step: no reader sees half of it
Files::createTempDir("report")         // a new, empty temporary directory; returns its path
Files::deleteDir(path)                 // deletes the directory and everything in it
Files::size(path)                      // Long, size in bytes (0 if missing)
Files::lastModified(path)              // Long, epoch milliseconds for DateTime (0 if missing)
Files::copy(src, dst)                  // replaces dst if it exists
Files::move(src, dst)                  // rename; replaces dst if it exists
Files::copyDir(src, dst)               // recursive directory copy; rejects dst inside/equal to src
```

Fungsi path: nama berkas, direktori induk, penggabungan, dan ekstensi nama:

```onion
Files::getFileName("a/b/c.txt")        // "c.txt"
Files::getParent("a/b/c.txt")          // "a/b"
Files::getAbsolutePath("a/b/c.txt")    // absolute path resolved against the cwd
Files::joinPath("a/b", "c.txt")        // "a/b/c.txt"
Files::ext("report.txt")               // "txt"   (extension, keyword-safe name)
Files::stem("report.txt")              // "report"
Files::withExtension("report.txt", "md")   // "report.md"
```

<!-- en: d6828b2a70 -->
### Mengamati berkas

`Files::watch(path)` memberi tahu berkas mana yang berubah, di sebuah direktori beserta semua isinya, atau di satu berkas:

```onion
Files::watch("src") { changes ->       // runs for each group of changes, and does not return
  println("changed: " + changes)       // changed: [main.on, util/text.on]
}
```

Tanpa tindakan, hasilnya `FileWatcher`, yang menunggu ketika Anda memintanya:

```onion
try (val watcher = Files::watch("src")) {
  val changes = watcher.next()         // waits; the changed files, sorted
  val more = watcher.next(1000L)       // an empty list when nothing changes in a second
}
```

- Daftarnya memuat berkas yang ditambahkan, diubah, atau dihapus, dengan nama seperti yang diberikan `Files::walk`.
- Berkas yang disimpan bersamaan datang dalam satu daftar.
- Yang diawali titik dilewati: `.git`, berkas swap editor.
- `watcher.close()` mengakhiri `next()` milik thread lain, dengan daftar kosong.
- Fungsi ini bekerja di drive jaringan dan di direktori yang di-mount ke container. Berkas diperiksa sekitar sepuluh kali per detik, dan lebih jarang bila jumlahnya banyak.

<!-- en: 477fe20f4b -->
## Modul Resources

Titik masuk di balik literal string berawalan skema milik Onion (`onion.Resources`). Modul ini ada di daftar import statis bawaan, jadi semua fungsi pembuat ini bisa dipanggil tanpa nama kelas, persis seperti literal yang didukungnya:

```onion
Resources::file(path)                  // same as file"path" / file(path), a FileResource
Resources::http(url)                   // same as http"url" / http(url), an HttpResource
Resources::re(pattern)                 // same as re"pattern" / re(pattern), a compiled Pattern
Resources::duration(text)              // same as duration"text" / duration(text), a java.time.Duration
```

`file"x"` diterjemahkan menjadi panggilan tanpa nama kelas `file("x")`; untuk path dinamis, pakailah bentuk fungsinya langsung (`file(pathVariable)`). Literal dan fungsinya setara sepenuhnya. Begitu pula `http"…"` / `http(url)` dan `re"…"` / `re(pattern)`.

`duration"1h30m"` adalah lama waktu, ditulis dengan satuan `w`, `d`, `h`, `m`, `s`, dan `ms`. Literal yang bukan lama waktu adalah kesalahan kompilasi (E0131). Teks dari luar melewati `Format::parseDuration`, yang menghasilkan `null` alih-alih melempar exception. Yang berikut menerima lama waktu:

```onion
Timing::sleep(duration"1.5s")
val cleanup = Concurrent::every(duration"1m") { store.purge() }
Future::delay(duration"200ms")
f.timeout(duration"2s")
f.awaitTimeout(duration"2s")
Http::request("GET", url).timeout(duration"5s")
```

<!-- en: f6463ae8a4 -->
## FileResource

Objek di balik literal `file"…"` (bentuk dinamis: `file(path)`), dikembalikan oleh `onion.Resources::file`. Objek ini menyatukan sebuah path dengan operasi baca dan tulis untuk satu berkas itu; langkah penguraian ditentukan oleh metode baca yang Anda panggil:

```onion
val f = file"data.csv"
f.path()                               // the underlying path string, "data.csv"
f.exists()                             // Boolean

f.text()                               // whole file as String (UTF-8)
f.lines()                              // List[String]
f.eachLine { line -> println(line) }   // each line, without loading the whole file
f.json()                               // parsed JSON value (see Json::parse)
f.csv()                                // List of List of String (see Csv::parse)
f.xml()                                // Xml::parseBytes of the file
f.toml()                               // Toml::parse of the text
f.yaml()                               // Yaml::parse of the text
f.csvRows()                            // List of Map, header -> value (see Csv::parseWithHeader)

f.write("new content")                 // replaces the file's contents
f.append("more\n")                     // appends, creating the file if needed
```

Metode tetap di atas membatasi sebuah berkas bisa dibaca sebagai apa saja. `read(shape)` membukanya: langkah penguraian datang dari `Shape[T]` yang Anda berikan, dan kegagalan membaca membawa path berkas ke dalam `Defect` hasilnya (jadi jelas *berkas mana*):

```onion
val o: Outcome[Config] = file"app.json".read(shape)     // Outcome[T], not an exception
```

`readLossless(shape)` adalah padanannya yang tanpa kehilangan: paruh baca dari lensa konfigurasi. Bersama `Lossless::edit`/`render`, satu nilai ditulis ulang di tempatnya, sedangkan komentar, spasi, dan urutan kunci dipertahankan:

```onion
val lossless: Outcome[Lossless[Config]] = file"app.conf".readLossless(shape)
```

`eachLine(shape)` membaca satu nilai per baris, dan menyimpan baris yang berhasil diurai maupun `Defect` dari yang tidak, masing-masing dengan barisnya sendiri di berkas:

```onion
val results: List[Outcome[Row]] = file"data.log".eachLine(shape)
```

<!-- en: 3c6d2b71f4 -->
## Modul Json

Penguraian dan penulisan JSON (`onion.Json`). Bentuk perantaranya adalah `Map`/`List`/skalar Java biasa (`String`/`Long`/`Double`/`Boolean`/`null`):

```onion
val obj = Json::parse("{\"name\": \"kota\"}")
Json::getString(obj, "name")           // a String?: null if absent; also getInt/getDouble/getBoolean
Json::stringify(obj)
Json::stringifyPretty(obj)

// Building a value to stringify
val m = Json::object()                 // empty Map
m.put("x", 1)
Json::stringify(m)                     // {"x":1}
val a = Json::array()                  // empty List, for JSON array values

// A non-finite Double/Float (NaN, +/-Infinity) stringifies as the JSON literal `null` --
// JSON has no token for one, and Json::parse can never produce one either
Json::stringify(0.0d / 0.0d)           // "null"

// A record serializes as a JSON object of its components, in declaration order,
// recursing into nested records/Lists/Maps the same way a Map's values already do.
record Point(x: Int, y: Int)
Json::stringify(new Point(1, 2))       // {"x":1,"y":2}

// A Set or a Java array is a JSON array too, in iteration order
Json::stringify(args.toList)           // ["a","b"]; Json::stringify(args) gives the same

// Navigable wrapper: index with [] and convert with as-methods
val v = Json::value(jsonText)
v["users"][0]["name"].asString()
```

Fungsi biasa `getString`/`getInt`/`getLong`/`getDouble`/`getFloat`/`getBoolean`/`getShort`/`getByte` mengembalikan nilai terkotak yang bernilai `null` bila kuncinya tidak ada atau tipenya salah; memasukkannya langsung ke primitif yang tidak boleh null melempar `NullPointerException`. `getStringOr`/`getIntOr`/ `getLongOr`/`getDoubleOr`/`getFloatOr`/`getBooleanOr(obj, key, default)` mengembalikan primitif dengan nilai cadangan yang eksplisit:

```onion
val obj = Json::parse("{}")
Json::getIntOr(obj, "missing", 42)     // 42, no NPE
Json::getStringOr(obj, "name", "anon") // "anon"
```

Kunci yang tidak ada atau indeks di luar batas pada pembungkus `Json::value` menghasilkan `Value` berisi null alih-alih melempar exception. Jadi rantai seperti `v["users"][99]["name"]` tetap aman sampai Anda mengonversinya: di ujung rantai, `asString()`/`asInt()`/dan lainnya mengembalikan `null`/`0`/`false`. `asInt()`/`asLong()` juga menghasilkan `0` untuk pecahan (`3.7`) atau angka di luar jangkauan tipenya, tidak pernah angka yang terpotong atau berputar. `Value` juga punya `isNull()` (apakah nilai di dalamnya `null`?), `size()` (jumlah elemen untuk Value berupa array atau objek, selain itu `0`), dan `raw()` (`Map`/`List`/skalar/`null` di dalamnya).

`Json::parseOrNull(json)` bekerja seperti `Json::parse(json)`, tetapi mengembalikan `null` pada masukan yang rusak alih-alih melempar `Json.JsonParseException`. Ini berguna bila kegagalan mengurai hanyalah kasus "tidak ada" yang lain, bukan kesalahan yang ditangani tersendiri:

```onion
val obj = Json::parseOrNull("not json")   // null, no exception
```

Sarang dibatasi 512 tingkat. Masukan yang lebih dalam adalah `Json.JsonParseException` ("Nesting too deep"), jadi `parseOrNull` mengembalikan `null` untuknya.

Bila Anda ingin menangani kegagalan karena masukan rusak, `Json.JsonParseException` membawa `getPosition()`, yaitu posisi karakter di masukan tempat penguraian berhenti, selain `message()` yang biasa:

```onion
try {
  Json::parse("{bad json")
} catch e: Json.JsonParseException {
  IO::println(e.message() + " at offset " + e.getPosition())
}
```

`Json::asObject(obj)` dan `Json::asArray(obj)` adalah konversi tipe yang aman pada bentuk `Map`/`List` biasa: masing-masing mengembalikan argumennya sebagai `Map`/`List` bila tipe runtime-nya cocok, atau `null` bila tidak. Keduanya berguna setelah `Json::get`, `Json::parse`, atau `Json::parseOrNull` mengembalikan `Object` dan Anda membutuhkan Map/List lagi untuk ditelusuri:

```onion
val obj = Json::parse("{\"tags\": [\"a\", \"b\"]}")
val tags = Json::asArray(Json::get(obj, "tags"))   // List, or null if "tags" wasn't an array
```

<!-- en: 0e54a302f9 -->
## Modul Yaml

Membaca dan menulis YAML 1.2 sebagaimana dipakai berkas konfigurasi (`onion.Yaml`). Nilainya sama dengan milik `Json`: mapping adalah `LinkedHashMap`, sequence adalah `ArrayList`, dan skalar menjadi tipe Java yang sama. Bilangan bulat yang melampaui `Long` adalah `BigInteger`.

| Yang dibacanya | Contoh |
|---|---|
| Mapping dan sequence bersarang | `services:` dengan `web:` di bawahnya, `- name: a` |
| Koleksi dalam kurung, juga di beberapa baris | `[a, b]`, `{x: 1}`, dan dengan demikian JSON |
| Teks blok | `run: \|` mempertahankan ganti baris, `>` menggabungkan baris; `-` dan `+` setelahnya juga bisa |
| Anchor, alias, dan merge | `&base`, `*base`, `<<: *base` |
| Beberapa dokumen dalam satu aliran | `Yaml::parseAll` |

Yang tidak bisa dibacanya adalah kesalahan dengan nomor barisnya, tidak pernah data yang hilang: tag (`!!str 5`, `!Ref x`), anchor pada kunci, mapping atau sequence sebagai kunci, kunci yang ditulis dua kali, dan dokumen yang hanya berupa satu skalar.

<!-- en: 263ecad1bc -->
### Yaml::parse

```onion
val data = Yaml::parse("name: Alice\nage: 30\ntags: [admin, dev]\n") as Map[String, Object]
println(data["age"])                     // 30, a Long
println(data["tags"])                    // [admin, dev], an ArrayList
val text = Yaml::parse(Files::readText("compose.yaml"))
val same = file"compose.yaml".yaml()     // the same, shorter
```

`Yaml::parse` membaca satu dokumen; dokumen kedua adalah kesalahan. Teks kosong menghasilkan map kosong. `Yaml::parseAll(text)` membaca semuanya ke dalam `List`, dan melewati dokumen yang tidak berisi apa pun:

```onion
val manifests = Yaml::parseAll("kind: Service\n---\nkind: Deployment\n")   // two maps
```

| Nilai | Tipe |
|---|---|
| kosong, `null`, `~` | `null` |
| `true`, `false` | `Boolean` |
| `42`, `-7` | `Long` |
| `3.14`, `1e3` | `Double` |
| `"..."` | `String`, dengan escape seperti `\n` dan `\u00e9` |
| `'...'` | `String`, apa adanya; `''` adalah satu `'` |
| selain itu | `String` |

- `#` setelah spasi memulai komentar, tetapi tidak di dalam tanda kutip: `a: 1 # note` adalah angka 1, dan `b: 'q # no'` adalah teks `q # no`.
- Kunci boleh diberi tanda kutip dengan cara yang sama: `'a: b': 1` punya kunci `a: b`.
- Teks yang bukan YAML melempar `Yaml.YamlParseException`; `getLine()` adalah barisnya, mulai dari 1. `Yaml::parseOrNull(text)` menghasilkan `null`.

```onion
try {
  Yaml::parse("no colon here")
} catch e: Yaml.YamlParseException {
  IO::println(e.message() + " at line " + e.getLine())
}
```

<!-- en: 395609b69d -->
### Yaml::stringify

Menulis `Map` atau `List`. Yang bersarang masuk dua kolom lebih dalam, dan yang kosong menjadi `{}` atau `[]`:

```onion
val service: Map[String, Object] = ["image": "nginx", "ports": ["80:80"], "env": ["DEBUG": true]]
println(Yaml::stringify(service))
// image: nginx
// ports:
//   - "80:80"
// env:
//   DEBUG: true
```

Kunci atau teks yang akan terbaca kembali sebagai hal lain diberi tanda kutip: yang memuat `:` atau `#`, yang tampak seperti angka atau boolean, yang diawali penanda seperti `[` atau `*`. Skalar di tingkat teratas, `null`, NaN, atau tak hingga melempar `IllegalArgumentException`.

<!-- en: 658cbd029b -->
### Jaminan bolak-balik

`Yaml::parse(Yaml::stringify(m))` sama dengan `m` untuk setiap `Map` atau `List` yang dihasilkan `Yaml::parse`. Untuk record dengan `derive!(Yaml)`, `fromYaml(toYaml(v)) == v`.

<!-- en: 420b91fc2a -->
### Pemakaian dengan `derive!(Yaml)`

`derive!(Yaml)` memberi record datar `toYaml` dan `fromYaml`, yang menghasilkan `null` untuk teks yang tidak cocok. Lihat [Record — derive!](specification.md#derive-record-serde-derivation).

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val cfg = new ServerConfig("localhost", 8080, false)
val yaml = cfg.toYaml()
// "host: localhost\nport: 8080\ndebug: false\n"

val cfg2 = ServerConfig::fromYaml(yaml)   // ServerConfig? — null on parse/convert failure
```

- `fromYamlList(text)` membaca daftar record. Elemen yang tidak cocok dilewati.
- `derive!(Json, Yaml)` memberi kedua format:

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

val u = new User("ko", 3)
val viaJson = User::fromJson(u.toJson())   // == u
val viaYaml = User::fromYaml(u.toYaml())  // == u
```

<!-- en: b30db183f3 -->
## Modul Toml

Membaca dan menulis TOML 1.0, format `onion.toml`, `Cargo.toml`, dan `pyproject.toml` (`onion.Toml`). Tambahan dari TOML 1.1 juga dibaca, misalnya tabel sebaris yang memakan beberapa baris.

| TOML | Onion |
|---|---|
| tabel, tabel sebaris | `LinkedHashMap[String, Object]` |
| daftar, `[[tables]]` | `ArrayList[Object]` |
| teks, bilangan bulat, bilangan pecahan, boolean | `String`, `Long`, `Double`, `Boolean` |
| tanggal, jam, keduanya, keduanya dengan selisih zona waktu | `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime` |

```onion
val data = Toml::parse("title = \"x\"\n[server]\nport = 8080\n")
val server = data["server"] as Map[String, Object]
println(server["port"])                     // 8080, a Long
val project = file"onion.toml".toml()       // reads a file
```

- Teks yang bukan TOML melempar `Toml.TomlParseException`; `getLine()` adalah barisnya. `Toml::parseOrNull(text)` menghasilkan `null`.
- Untuk membaca berkas menjadi record, dengan semua kesalahan dilaporkan, pakailah [`shape doc = toml`](../guide/shapes.md).

`Toml::stringify(table)` menulis `Map`. Map bersarang menjadi `[tables]`, dan daftar map menjadi `[[tables]]`:

```onion
val table: Map[String, Object] = ["name": "x", "server": ["port": 8080], "jobs": [["id": 1], ["id": 2]]]
println(Toml::stringify(table))
// name = "x"
//
// [server]
// port = 8080
//
// [[jobs]]
// id = 1
//
// [[jobs]]
// id = 2
```

TOML tidak punya null. Entri yang nilainya `null` dilewati, dan `null` di dalam daftar melempar `IllegalArgumentException`.

<!-- en: dc1c197032 -->
## Modul Xml

Membaca dan menulis XML (`onion.Xml`), misalnya feed, faktur, atau `pom.xml`.

```onion
val feed = Xml::parse("<feed><item id=\"1\"><title>First</title></item></feed>")
foreach item in feed.all("item") {
  println("" + item.attribute("id") + ": " + item.textOf("title"))     // 1: First
}
val pom = file"pom.xml".xml()                   // reads a file, in the encoding it names
```

`Xml::parse` menghasilkan akarnya, sebuah `Xml.Element`:

| Metode | Hasilnya |
|---|---|
| `e.name()` | Namanya, beserta awalannya, seperti pada `svg:rect` |
| `e.attribute(name)`, `e.attributes()` | Satu atribut (atau `null`), atau `Map` berisi semuanya |
| `e.child(name)` | Elemen pertama yang langsung di dalamnya dengan nama ini, atau `null` |
| `e.children()`, `e.children(name)` | Elemen yang langsung di dalamnya, semua atau yang bernama ini |
| `e.all(name)` | Setiap elemen bernama ini di dalamnya, sedalam apa pun |
| `e.text()` | Semua teks di dalamnya |
| `e.textOf(name)` | Teks dari `child(name)`, atau `null` |
| `e.nodes()` | Elemen dan teks yang langsung di dalamnya, secara berurutan |

Untuk menulis XML, bangunlah elemen. Atribut atau node boleh berupa nilai apa saja; `&` dan `<` di-escape:

```onion
val order = new Xml.Element("order", ["id": 7], [new Xml.Element("note", ["fast & safe"])])
println(Xml::stringify(order))      // <order id="7"><note>fast &amp; safe</note></order>
println(Xml::pretty(order))         // the same over several lines
```

- XML dari orang tak dikenal aman dibaca. `Xml::parse` tidak pernah membuka berkas atau alamat yang disebut teks itu, dan menolak entity yang didefinisikan teks itu.
- Teks yang bukan XML melempar `Xml.XmlParseException`; `getLine()` adalah barisnya. `Xml::parseOrNull(text)` menghasilkan `null`.
- `Xml::parseBytes(bytes)` membaca byte dengan pengodean yang disebut dokumennya, misalnya Shift_JIS.
- `Xml::escape(text)` meng-escape teks untuk XML yang dirangkai sendiri oleh program.
- Komentar dan instruksi pemrosesan dilewati.

<!-- en: 522157c278 -->
## Modul Config

Membaca pengaturan dari JSON dengan path bertitik, yang bisa ditimpa variabel lingkungan (`onion.Config`). Untuk YAML atau TOML, pakailah [`Yaml`](#yaml-module) atau [`Toml`](#toml-module):

```onion
val config = Config::loadJson("config.json")          // reads + parses a JSON file
val config2 = Config::parseJson("{\"port\": 8080}")   // parses a JSON string directly

Config::get(config, "database.host")                   // raw value, or null if not found
Config::getString(config, "database.host", "localhost")
Config::getInt(config, "database.port", 5432)         // the default if the number is a fraction or out of Int range
Config::getLong(config, "database.maxConnections", 10L)
Config::getDouble(config, "database.timeout", 30.0)
Config::getBoolean(config, "database.ssl", false)
```

Path menembus objek dan daftar. Angka di dalamnya adalah indeks sebuah daftar:

```onion
val config = Config::parseJson("{\"users\": [{\"name\": \"Alice\"}, {\"name\": \"Bob\"}]}")
Config::getString(config, "users.0.name", "unknown")   // "Alice"
```

Konfigurasinya boleh `Map` dan `List` apa saja, bukan hanya JSON yang sudah diurai. Map yang dibuat dengan literal map atau `HashMap` Java bekerja dengan cara yang sama.

Kunci yang tidak ada, indeks di luar batas, dan nilai bertipe lain semuanya menghasilkan nilai bawaan. Metode untuk angka juga membaca angka yang ditulis sebagai teks. `hasPath` memberi tahu apakah sebuah path ada:

```onion
Config::hasPath(config, "database.host")   // true / false
```

`getEnv` membaca variabel lingkungan. `getWithEnvOverride` membaca sebuah path, tetapi variabelnya menang bila diatur:

```onion
Config::getEnv("PORT", "3000")
Config::getWithEnvOverride(config, "database.host", "DB_HOST", "localhost")
```

`Config::env` membaca beberapa variabel ke dalam record, menurut shape JSON-nya:

```onion
record Settings(databaseUrl: String, workers: Int = 4) { shape doc = json }

val settings = Config::env(Settings::doc())   // DATABASE_URL and WORKERS
```

- Sebuah bidang berupa skalar, tanggal, enum, atau `BigDecimal`, bukan daftar atau record. Hanya `T?` atau bidang dengan nilai bawaan yang boleh tidak ada, dan variabel kosong dianggap tidak diatur.
- Sebuah `IllegalStateException` menyebut semua variabel yang tidak ada atau tidak cocok.
- `Config::env(shape, variables)` membaca sebuah map, untuk pengujian.

<!-- en: 3779ad846f -->
## Modul Csv

Penguraian dan penulisan CSV menurut RFC 4180, tanpa dependensi (`onion.Csv`, diimpor otomatis). Bidang berkutip, koma dan ganti baris di dalamnya, serta tanda kutip ganda berlipat semuanya ditangani. Bidang berkutip yang tidak ditutup melempar `IllegalArgumentException` yang menyebut baris tempat kutipnya dibuka, alih-alih menelan sisa masukan.

```onion
val rows = Csv::parse(text)                  // List of List of String
val recs = Csv::parseWithHeader(text)        // List of Map (header -> value)
                                             // a repeated header keeps its last column;
                                             // a different value in an earlier one throws

Csv::column(rows, 0)                          // one positional column
Csv::columnByName(recs, "age")                // one header-named column

val out  = Csv::stringify(rows)               // rows -> CSV text
val out2 = Csv::stringifyWithHeader(recs)     // records -> CSV (inverse of parseWithHeader)
```

<!-- en: 73c797b55d -->
## Modul Hash

Digest kriptografis dan checksum (`onion.Hash`). Masing-masing menghitung hash dari byte UTF-8 sebuah string dan mengembalikan digest heksadesimal huruf kecil.

```onion
Hash::sha256("password")   // 64-char hex
Hash::sha512(text)         // 128-char hex
Hash::md5(text) / Hash::sha1(text)   // checksums / interop (not collision-safe)
Hash::crc32("123456789")   // "cbf43926", the checksum in a ZIP; it finds accidents, not forgeries
```

Untuk menghitung hash byte apa adanya, misalnya milik berkas, pakailah varian `...Bytes`. Digest-nya cocok dengan `sha256sum`, juga untuk berkas yang bukan teks UTF-8:

```onion
Hash::sha256Bytes(Files::readBytes("photo.jpg"))   // 64-char hex
Hash::crc32Bytes(Files::readBytes("photo.jpg"))    // 8 hex digits
Hash::md5Bytes(bytes) / Hash::sha1Bytes(bytes) / Hash::sha512Bytes(bytes)
```

Untuk kata sandi, pakailah dua fungsi ini. Keduanya sengaja lambat, dan memberi salt pada setiap kata sandi:

```onion
val stored = Hash::password("open sesame")       // the text to keep
Hash::checkPassword("open sesame", stored)       // true; false when stored is null
```

Untuk menandatangani pesan dengan kunci bersama, seperti pada webhook, pakailah `Hash::hmacSha256(key, text)`. Bandingkan tanda tangan dengan `Hash::same`, yang memakan waktu sama di mana pun kedua teks berbeda:

```onion
def isFromPartner(body: String, signature: String, key: String): Boolean =
  Hash::same(Hash::hmacSha256(key, body), signature)
```

`Hash::hmacSha256Bytes(key, bytes)` menandatangani byte mentah dengan kunci mentah.

Setiap digest juga merupakan metode ekstensi bawaan pada `String`, jadi bisa ditulis sebagai rantai metode alih-alih panggilan statis:

```onion
"password".sha256()        // same as Hash::sha256("password")
"x".base64Encode().sha256().substring(0, 8)   // chains with Codec below
```

`Hash::sha256(text)` dan digest lainnya menganggap teks `null` sebagai teks kosong.

<!-- en: f990c6bc26 -->
## Modul Codec

Pengodean dan pendekodean teks (`onion.Codec`): Base64, heksadesimal, dan bentuk URL/persen.

```onion
val enc = Codec::base64Encode("Hello")    // "SGVsbG8="
Codec::base64Decode(enc)                  // "Hello"
Codec::hexEncode("Hi")
Codec::hexDecode("4869")
Codec::urlEncode("a b&c")
Codec::urlDecode(s)
Codec::htmlEscape("<b>T&J</b>")           // "&lt;b&gt;T&amp;J&lt;/b&gt;"; for what a user wrote, shown in a page
Codec::base64UrlEncode("a?b>")            // "YT9iPg", as in a JWT; Codec::base64UrlDecode reads it
```

Untuk byte, misalnya milik gambar, setiap bentuk punya pasangan yang berakhiran `Bytes`:

| Byte ke teks | Teks ke byte |
|---|---|
| `Codec::base64EncodeBytes(bytes)` | `Codec::base64DecodeBytes(text)` |
| `Codec::base64UrlEncodeBytes(bytes)` | `Codec::base64UrlDecodeBytes(text)` |
| `Codec::hexEncodeBytes(bytes)` | `Codec::hexDecodeBytes(text)` |

- `base64Decode` melewati spasi putih, jadi baris baru di akhir berkas atau baris 76 kolom dari `base64` langsung bisa didekode. Tanda urutan byte di awal (berkas yang disimpan sebagai "UTF-8 with BOM") juga dilewati.
- Masukan yang buruk ke dekoder melempar `IllegalArgumentException` yang menyebut masalahnya, misalnya `invalid Base64 character '!' at index 10` (karakter tak terlihat atau non-ASCII tampil sebagai `U+00A0`) atau `invalid % escape at index 3 in "100%zz"`.

Semua ini juga merupakan metode ekstensi bawaan pada `String`:

```onion
"Hello".base64Encode().base64Decode()   // "Hello"
"Hi".hexEncode()
"4869".hexDecode()
"a b&c".urlEncode()
s.urlDecode()
```

<!-- en: 532ef96087 -->
## Modul Url

Alamat web yang diuraikan, dan dirangkai tanpa menempel-nempelkan teks (`onion.Url`).

```onion
val api = Url::of("https://api.example.com/v1")
val page = api.child("users").child("Ann Lee").withQuery("page", 2)
println(page)                    // https://api.example.com/v1/users/Ann%20Lee?page=2

page.host()                      // "api.example.com"
page.port()                      // 443, the scheme's own when none is written
page.segments()                  // ["v1", "users", "Ann Lee"]
page.query("page")               // "2", or null when it is absent
page.resolve("../groups")        // https://api.example.com/v1/groups
```

| Panggilan | Hasil |
|---|---|
| `Url::parse(text)` | Alamatnya, atau `null` bila teksnya bukan alamat dengan skema dan host |
| `Url::of(text)` | Sama, tetapi melempar `IllegalArgumentException` |
| `u.scheme()`, `u.path()`, `u.fragment()` | Bagian lainnya. `path` tetap dalam bentuk ter-escape |
| `u.query()`, `u.queryAll(name)` | Query sebagai `Map`; semua nilai dari nama yang berulang |
| `u.child(name)` | Satu tingkat ke bawah, tanpa query. `/` di dalam nama di-escape; `..` ditolak |
| `u.withPath(path)`, `u.withFragment(text)` | Path atau fragmen lain |
| `u.withQuery(name, value)`, `u.addQuery(name, value)`, `u.withoutQuery(name)` | Mengganti, menambah, atau menghapus sebuah nilai query |
| `u.resolve(link)` | Ke mana sebuah tautan di halaman itu mengarah |

`Url` tidak pernah berubah: masing-masing menghasilkan yang baru. Berikan ke `Http` sebagai teks: `Http::get(u.toString())`.

<!-- en: b5a6d5288a -->
## Modul Crypt

Mengenkripsi teks atau byte dengan kunci yang dipegang kedua pihak (`onion.Crypt`, AES-256-GCM).

```onion
val key = Crypt::newKey()                       // make it once, keep it in the environment
val hidden = Crypt::encrypt(key, "4111-1111")   // "v1.l40MPCTK..."
Crypt::decrypt(key, hidden)                     // "4111-1111"
```

- `Crypt::decrypt` menghasilkan `null` bila kuncinya lain, atau bila satu karakter teksnya sudah diubah.
- Setiap panggilan `Crypt::encrypt` menghasilkan teks yang berbeda, jadi dua rahasia yang sama tidak tampak sama.
- Hasilnya hanya memuat huruf, angka, `.`, `-`, dan `_`. Cocok untuk cookie, URL, atau kolom.
- Untuk byte, pakailah `Crypt::encryptBytes(key, bytes)` dan `Crypt::decryptBytes(key, hidden)`.
- Teks yang bukan kunci melempar `IllegalArgumentException`.
- Untuk kata sandi yang dipakai orang untuk masuk, pakailah `Hash::password`. Hasilnya tidak bisa dikembalikan.

<!-- en: 9c08332662 -->
## Modul Stats

Agregasi numerik atas daftar angka (`onion.Stats`). `sum` eksak menurut tipe elemennya; agregat lain menerima `List[Int]`, `List[Long]`, atau `List[Double]` dan bekerja dengan presisi ganda.

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.sum()             // 100   (an Int; Stats::sum(xs) is the same call)
Stats::average(xs)   // 25.0       Stats::median(xs)   // 25.0
Stats::min(xs) / Stats::max(xs)    // 10.0 / 40.0
Stats::variance(xs) / Stats::stddev(xs)
Stats::percentile(xs, 95.0)          // 38.5, which 95 % of the numbers do not exceed; 50.0 is the median
Stats::mode(["a", "b", "b"])         // "b", the most frequent value; null for an empty list
Stats::correlation([1, 2, 3], [2.0, 4.0, 6.0])   // 1.0; -1.0 when one falls as the other grows
```

`sum` bekerja pada daftar `Int`, `Long`, `Double`, `Float`, `BigInteger`, dan `BigDecimal` (lewat `onion.typeclass.Numeric`). `Int` dan `Long` melempar `ArithmeticException` bila overflow, `BigDecimal` eksak, dan elemen `null` dilewati. Daftar dengan tipe elemen lain (`Short`, `Number`) adalah E0119; tulislah `xs.sumBy { x -> x.doubleValue() }`. Untuk jumlah `Double` dari daftar `Int`, tulislah `(xs.sum() as Double)`.

`xs.min()` dan `xs.max()` adalah metode lain, milik daftarnya sendiri. Keduanya menghasilkan tipe elemennya, dan melempar `NoSuchElementException` untuk daftar kosong. `Stats::min` dan `Stats::max` menghasilkan `Double`, dan `0.0` untuk daftar kosong:

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.min()             // 10   (Int — the list's own min, not onion.Stats::min)
Stats::min(xs)       // 10.0 (Double, and 0.0 rather than a throw for [])
```

<!-- en: 09e6753e9f -->
## Modul Format

Pemformatan yang mudah dibaca dan tidak bergantung pada locale (`onion.Format`): pemisah digit, desimal, ukuran, dan durasi. Untuk pemisah ribuan pada bilangan bulat, pakailah `Format::integer`; `Format::number` mengelompokkan digit sebuah `Double` dan membulatkannya ke jumlah desimal tetap.

```onion
Format::integer(1234567)          // "1,234,567"  (thousands separator / digit grouping)
Format::number(1234.5678, 2)      // "1,234.57"
Format::fixed(3.14159, 2)         // "3.14"
Format::percent(0.756, 1)         // "75.6%"; percent(0.756) is "76%"
Format::bytes(1536)               // "1.5 KB"  (1024-based)
Format::duration(3661)            // "1h 1m 1s"
Format::duration(java.time.Duration::ofMillis(2500))   // "2s 500ms"
Format::parseDuration("1h30m")    // a java.time.Duration; also "2d 4h", "1.5s", "250ms", "PT1H30M"; null for "90"
Format::ordinal(21)               // "21st"
Format::format(java.time.LocalDate::of(2026, 12, 24), "d MMM yyyy")   // "24 Dec 2026"; any java.time value; also date.format("...")
```

Di dalam string, tulislah formatnya setelah titik dua. Formatnya milik `printf`, tanpa `%`:

```onion
val price = 1234.5
val n = 42
println("#{price:.2f}")       // 1234.50
println("#{price:,.2f}")      // 1,234.50
println("#{price:,}")         // 1,234.5: the decimals stay as they are
println("#{n:05d}")           // 00042
println("#{n:x}")             // 2a
println("#{0.1256:.1%}")      // 12.6%
println("[#{price,12:.1f}]")  // [      1234.5]: 12 columns wide
```

| Huruf | Untuk |
|---|---|
| `f`, `e`, `%` | angka apa saja; `%` mengalikan dengan 100 |
| `d`, `x`, `X`, `o` | bilangan bulat; angka lain melempar `IllegalArgumentException` |

`Format::number(price, ",.2f")` sama saja, dengan format yang disimpan di variabel. Tanda desimalnya selalu `.`, apa pun locale-nya.

Masing-masing juga merupakan metode ekstensi bawaan pada angka penerimanya (`Long` untuk `integer`/`bytes`/`duration`/`ordinal`, `Double` untuk `number`/`fixed`/`percent`):

```onion
(1536L).bytes()                   // "1.5 KB"
(3661L).duration()                // "1h 1m 1s"
(21L).ordinal()                   // "21st"
(0.756).percent(1)                // "75.6%"
(3.14159).fixed(2)                // "3.14"
```

<!-- en: 9afda27306 -->
## Modul Text

Tata letak teks konsol (`onion.Text`): lipat kata, indentasi, dan tabel yang rata.

```onion
Text::wrap("a long sentence ...", 40)   // List of wrapped lines
Text::indent("a\nb", "> ")              // "> a\n> b"
Text::dedent("    a\n    b")            // "a\nb"

Text::table([["Name", "Dept"], ["Alice", "Eng"], ["Bob", "Sales"]])
// Name   Dept
// Alice  Eng
// Bob    Sales

// With a header, cells may be of any type, and numbers line up on the right.
Text::table(["Item", "Qty"], [["Apple", 5], ["Melon", 12]])
// Item   Qty
// -----  ---
// Apple    5
// Melon   12
```

`wrap` dan `table` mengukur lebar dalam kolom terminal: satu karakter lebar penuh (Jepang, Tionghoa, Korea) dihitung dua. `wrap` memotong di spasi, dan juga di antara karakter lebar penuh, jadi teks tanpa spasi pun terlipat:

```onion
Text::wrap("吾輩は猫である。名前はまだ無い。", 10)
// ["吾輩は猫で", "ある。名前", "はまだ無", "い。"]
```

Tanda baca penutup (`。`, `」`) tidak pernah mengawali baris, dan kurung pembuka (`「`) tidak pernah mengakhirinya. Bahasa Korea memisahkan kata dengan spasi, jadi kata Korea tidak pernah terpotong: `Text::wrap("나는 학교에 갑니다", 10)` adalah `["나는", "학교에", "갑니다"]`.

Masing-masing juga merupakan metode ekstensi bawaan pada penerimanya (`String` untuk `wrap`/`indent`/`dedent`, `List` untuk `table`):

```onion
"a long sentence ...".wrap(40)    // List of wrapped lines
"a\nb".indent("> ")                // "> a\n> b"
[["Name", "Dept"], ["Alice", "Eng"]].table()
```

<!-- en: 0033bf8ce0 -->
## Modul Proc

Menjalankan proses dari skrip (`onion.Proc`):

```onion
val r = Proc::capture("git", "status")  // r.status() / r.stdout() / r.stderr() / r.succeeded() / r.failed()
r.lines()                               // stdout as a List[String]
Proc::run("ls", "-la")                  // stdout as String (throws on failure)
Proc::exec("make", "build")             // exit code, output passes through
Proc::run(["git", "log"] + options)     // each of them also takes the command as a List
Proc::captureIn("/tmp", "ls")           // ...In variants set the working directory
Proc::runIn("/tmp", "ls")               // like run, but in the given working directory
Proc::execIn("/tmp", "make", "build")   // like exec, but in the given working directory
```

Setiap perintah berjalan langsung, tanpa shell: satu string yang memuat pipe, pengalihan, atau `&&` diteruskan ke OS apa adanya, tidak ditafsirkan. Untuk sintaks shell, jalankan shell secara eksplisit: `Proc::capture("sh", "-c", "ls | wc -l")`.

`Proc::command` membangun perintah yang butuh lebih dari sekadar argumennya:

```onion
val sorted = Proc::command("sort", "-r")
  .input("b\na\n")              // its standard input; without it, the input is empty
  .env("LC_ALL", "C")           // on top of the inherited variables; null removes one
  .dir("/tmp")                  // working directory
  .timeoutSeconds(5)            // or timeoutMillis(n)
  .run()                        // or capture() or exec(), as above
```

- Setiap langkah mengembalikan perintah baru, jadi satu perintah bisa disimpan dan dijalankan lagi.
- Perintah yang melewati batas waktunya dihentikan, bersama proses yang dimulainya. `run()` dan `exec()` kemudian melempar exception. `capture()` mengembalikan hasil yang `timedOut()`-nya benar.

Ada dua cara lain untuk menjalankannya tanpa menunggu selesai:

```onion
val status = Proc::command("make", "test").eachLine { line -> println("> " + line) }

try (val api = Proc::command("node", "api.js").start()) {
  println(Http::get("http://localhost:3000/health"))
}                                       // stopped here
```

- `eachLine` menjalankan blok pada setiap baris stdout begitu tiba, dan mengembalikan status keluar. Exception dari blok menghentikan perintah.
- `start()` mengembalikan `Proc.Running`: `isRunning()`, `pid()`, `await()` (status keluar), `stop()`, dan `timedOut()`. `stop()` juga mengakhiri proses yang dimulai perintah itu, dan setelah lima detik mematikan paksa yang tersisa.
- `start { line -> ... }` juga menjalankan blok pada setiap baris stdout, di thread lain: tunggulah "listening" dari server di sana.
- Stderr ditampilkan di konsol, begitu pula stdout dari `start()`.

<!-- en: a8fa4fa521 -->
## Modul Args

Penguraian argumen baris perintah (`onion.Args`):

```onion
val parsed = Args::parse(args)
parsed.flag("verbose")                  // --verbose
parsed.option("out", "a.out")           // --out path (with default)
parsed.option("out")                    // --out path, or null if absent
parsed.intOption("level", 3)              // default only when absent; "--level x" throws
parsed.positional()                     // List of non-option arguments
```

Panggillah `flag`/`option` sebelum `positional()`: `--name value` bisa berarti sebuah opsi, atau sebuah flag dan satu argumen posisional, dan itu diputuskan saat Anda bertanya. `positional()` yang dibaca lebih awal kehilangan nilai itu.

<!-- en: 15efa2a1fc -->
## Modul Cli

Yang dipakai `def main(...)` tingkat atas dan `tool` untuk membaca argumennya (`onion.Cli`; lihat [Tool dan Kapabilitas](../guide/tools.md)). Untuk membaca argumen sendiri, pakailah `Args` di atas. `Cli` adalah untuk skrip yang menginginkan aturan yang sama dengan kode yang dihasilkan:

```onion
import { onion.Cli; }

// spec entries: "name" (positional), "name=" (--name VALUE), "name?" (--name switch)
val args: String[] = Cli::parse(rawArgs, "path,top=,verbose?")

// "name*" takes every argument left, "name*=" is a flag that may be repeated
val more: String[] = Cli::parse(rawArgs, "files*,tag*=")
val files = Cli::listOf("<files>", "String", more[0])       // a List of its values
val levels = Cli::constants("tag", Level::class, Cli::listOf("tag", "String", more[1]))  // of an enum

Cli::parseInt("count", "5")             // typed conversion; exits with a usage
Cli::parseLong("size", "100")           // message (not an exception) on a bad value
Cli::parseDouble("ratio", "3.14")
Cli::parseBoolean("loud", "true")       // accepts true/false only, unlike Boolean::parseBoolean

Cli::rest(rawArgs, 2)                   // trailing positionals from index 2 on, for a String[] rest param
Cli::requireArgs(rawArgs, 1, "<name> [more...]")  // usage-and-exit if fewer than 1 argument given

Cli::kebab("makeSample")                // "make-sample": the flag spelling usage shows
```

Entri flag cocok dengan namanya sendiri maupun ejaan kebab-case-nya, jadi `"makeSample?"` menerima `--make-sample` dan `--makeSample`.

`Cli::tryParse(args, specString)` mengembalikan `Outcome[String[]]`. Fungsi ini tidak mencetak apa pun dan tidak keluar dari program.

<!-- en: 33da8b06c7 -->
## Metode koleksi

Daftar, himpunan, map, dan array punya metode berikut tanpa import:

```onion
xs.map { x -> x * 2 }.filter { x -> x > 0 }
people.sortedBy { p -> p.age() }        // a new List, youngest first
people.sortedBy { p -> [-p.age(), p.name()] }   // oldest first, then by name
```

List atau `Pair` sebagai kunci dibandingkan bagian demi bagian. Kunci null berada paling depan.

Array menghasilkan `List`, begitu pula `Int[]` atau `Byte[]`: `bytes.map { b -> b & 0xff }` adalah `List[Int]`.

<!-- en: c6b033e6dc -->
### Membuat koleksi

| Untuk membuat | Tulislah |
|---|---|
| sebuah daftar | `[1, 2, 3]`, atau `[]` dengan tipe yang dideklarasikan |
| sebuah map | `["a": 1]`, atau `[:]` dengan tipe yang dideklarasikan |
| sebuah himpunan | `[1, 2].toSet`, atau `new HashSet[Int]()` |
| bilangan bulat berurutan | `0..<5` (`(0..<5).toList` untuk daftar) |
| bilangan bulat dengan langkah | `(0..<10).step(2)`, yaitu `[0, 2, 4, 6, 8]` |
| sebuah entri map | `new AbstractMap.SimpleEntry[String, String]("name", "Alice")` |
| daftar dari array | `args.toList` |
| daftar yang tidak bisa berubah | `Collections::unmodifiableList(xs)` |

Tidak ada kelas `Colls::` untuk dipanggil. `Colls::map(xs, f)` adalah E0003: tulislah `xs.map(f)`.

<!-- en: e802a289f3 -->
### Utilitas daftar, himpunan, dan map

Masing-masing bisa dirangkai dalam pipeline:

```onion
xs.concat(ys)                     // elements of xs followed by elements of ys
xs + ys                           // same as concat (also xs.plus(ys), xs += ys); a new List
xs.associateBy { x -> key(x) }    // Map key -> element; a later element wins a shared key
xs.associateWith { x -> f(x) }    // Map element -> f(element), in order
xs.toMap { x -> new Pair(k, v) }  // Map of the pairs, in order; the later one wins
xs.indexOfFirst { x -> x > 6 }    // index of the first match, or -1
xs.maxOrNull()  // like max()/min(), but null for an empty list
xs.minOrNull()
foreach (i, x) in xs.withIndex() { ... }   // withIndex(): ordered Map index -> element
xs.mapNotNull { x -> f(x) }       // map, without the nulls f gives
xs.filterIsInstance(Circle::class) // the elements that are a Circle, as a List[Circle]
xs.reversed()                     // from the last to the first; also (1..3).reversed()
xs.mapIndexed { i, x -> x + i }   // map with each element's index
xs.forEachIndexed { i, x -> ... } // forEach with each element's index
[[1, 2], [3, 4]].flatten()        // [1, 2, 3, 4] - one level of nesting removed
xs.flatMap { x -> [x, x] }        // maps each element to a list, a set or a range (`1..x`), then flattens one level
                                   // (bind is an alias, used by do[List] { x <- xs; ... })
xs.partition { x -> x > 1 }       // [matching, nonMatching] - two Lists
xs.zip(ys)                        // a List[Pair[A, B]]: `foreach (x, y) in xs.zip(ys)`
xs.zip(ys) { x, y -> x * y }      // the function of each pair
xs.toSet()                        // Set built from xs's elements
xs.distinct()                     // duplicates removed, first-seen order preserved
xs.slice(0, 2)                    // sublist [0, 2), clamped into range
xs.sorted()                       // new List, ascending (elements must be Comparable)
xs.sortedDescending()             // new List, descending
xs.sortedByDescending { x -> x }  // like sortedBy, but descending
xs.head()                         // first element, or null if empty (alias for first)
xs.first()                        // first element, or null if empty
xs.last()                         // last element, or null if empty
xs.tail()                         // all but the first element (throws on an empty list)
xs.take(2) / xs.drop(1)           // first n elements / all but the first n; n is clamped
xs.takeLast(2) / xs.dropLast(1)   // last n elements / all but the last n; n is clamped
xs.takeWhile { x -> x < 3 }       // longest leading run matching the predicate
xs.dropWhile { x -> x < 3 }       // xs with that leading run removed
xs.zip(ys)                        // Pair(x0, y0), Pair(x1, y1), ... - as many as the shorter list has
xs.zip(ys).toMap()                // Map x0 -> y0, ...: from a list of Pair or of Map.Entry; the later one wins
xs.groupBy { x -> x % 2 }         // Map from key to the List of elements with that key
xs.join(", ", "[", "]")           // "[1, 2, 3]" - with a prefix and a suffix
xs.mkString(", ")                 // "1, 2, 3" - joins elements into a String (join is an alias)
xs.isNotEmpty()                   // true - the negation of isEmpty
m.filterMap { k, v -> k == "name" }   // Map with only the matching entries
xs.any { x -> x > 1 }             // true if some element matches
xs.all { x -> x > 0 }             // true if every element matches
xs.none { x -> x > 5 }            // true if no element matches
xs.find { x -> x > 1 }            // first matching element, or null
xs.reduce { a, b -> a + b }       // combined from the left; null for an empty list
xs.forEach { x -> println(x) }    // runs an action per element, returns nothing
xs.count { x -> x > 1 }           // how many elements match
xs.scan(0) { acc, x -> acc + x }  // [0, x0, x0 + x1, ...] - fold that keeps every step
xs.reverse()                      // new List, elements in reverse order
xs.contains(2)                    // true if some element equals 2
xs.isEmpty()                      // true if xs has no elements
xs.size()                         // element count
m.get("key")                      // value for "key", or null if absent
m.containsKey("key")              // true if the map has a "key" entry
args.toList                       // a Java array (e.g. main's String[]) as a List
xs.toIntArray                     // a List[Int] as an Int[]; also toLongArray, toDoubleArray, toByteArray
```

`contains`, `isEmpty`, `size`, `get`, `containsKey`, dan `forEach` adalah metode Java milik koleksinya sendiri. Bila sebuah daftar datang dari Java dan mungkin `null`, tulislah `xs?.forEach(action)`.

<!-- en: d7d4f5d98b -->
### Pembagian kelompok, jendela geser, dan agregasi dengan pemilih

Metode ini juga bisa dirangkai dalam pipeline:

```onion
xs.chunked(3)                     // [[1,2,3],[4,5,6],[7]] - batches of at most 3, last may be smaller
xs.windowed(3)                    // [[1,2,3],[2,3,4],[3,4,5]] - sliding windows, one step at a time
ps.sumBy((p) -> p.age())          // Int - sum of the selector, typed by it as sum is (Long, Double, ...)
ps.averageBy((p) -> p.age())      // Double - average of the selector, 0.0 if empty
ps.maxBy((p) -> p.age())          // the element with the greatest key, null if empty
ps.minBy((p) -> p.born())         // the element with the smallest key: a number, a date, an amount, a string

xs.chunked(2).map { b -> (b as List).size() }   // chains like any other pipeline stage
```

<!-- en: 1895f1992e -->
## Http

Utilitas klien HTTP (memakai HttpClient dari Java 11+).

<!-- en: badaf40bdc -->
### Permintaan GET

```
Http::get(url): String
Http::get(url, headers): String    // headers: ["Name1", "Value1", ...]
```

<!-- en: 65b7cc1e2b -->
### Permintaan POST

```
Http::post(url, body): String
Http::postJson(url, jsonBody): String    // Sets Content-Type: application/json
Http::post(url, body, headers): String   // headers: as for get
```

<!-- en: 3cc72fd353 -->
### Objek Response

```
Http::getResponse(url): Response                  // status/body/headers, instead of just the body
Http::getResponse(url, headers): Response         // headers: as for get
Http::postResponse(url, body): Response
Http::postResponse(url, body, headers): Response
```

`Response` punya pengakses `status(): Int`, `body(): String`, dan `headers(): List` (`r.status` tanpa tanda kurung memanggil metode yang sama), serta `isOk(): Boolean` (2xx), `isError(): Boolean` (4xx/5xx), dan `header(name): String?` (nilai pertama header itu, tanpa membedakan huruf besar dan kecil). Pakailah bila kode status atau header penting, bukan hanya isinya.

<!-- en: 77893e94cb -->
### Menyusun permintaan

Untuk metode HTTP apa saja, header sendiri, isi, dan batas waktu, susunlah permintaannya lalu `send()`. `send()` mengembalikan `Result[Http.Response, Http.HttpFailure]` (lihat modul Result di atas), yang memisahkan dua hasil:

- **`Ok(response)`**: server menjawab, *apa pun statusnya*. 404 atau 500 juga `Ok`; periksalah `status`, `isOk()`, atau `isError()` pada `Response`.
- **`Err(failure)`**: tidak ada respons yang datang. `Http.HttpFailure` menyebutkan alasannya.

```
val r = Http::request("POST", "https://api.example.com/v1/messages")
  .header("content-type", "application/json")
  .header("x-api-key", key)
  .body(json)
  .timeoutSeconds(120)
  .send()                                  // Result[Http.Response, Http.HttpFailure]

if r.isOk() {
  val res = r.get()
  if res.isError() {
    IO::println("the API said no: #{res.status} #{res.body}")
  } else {
    IO::println(res.body)
  }
} else {
  val f = r.getError()
  f.kind() match {
    case "timeout" => IO::println("gave up after 120 s")
    case "connect" => IO::println("could not reach #{f.url()}: #{f.message()}")
    case _ => IO::println("connection broke: #{f.message()}")
  }
}
```

Kedua hasil itu juga bisa dicocokkan menurut kasus. Tipe nama yang diikat berasal dari argumen tipe `Result`, jadi `ok.value()` adalah `Http.Response` dan `no.error()` adalah `Http.HttpFailure`, dan `match`-nya tidak memerlukan `case _`:

```
Http::request("GET", url).send() match {
  case ok: Result.Ok => IO::println("HTTP #{ok.value().status}")
  case no: Result.Err => IO::println("no response (#{no.error().kind()})")
}
```

Kombinator `Result` yang biasa tetap berlaku. `fold` meringkas kedua hasil, `map` menjangkau isi responsnya, dan `do[Result]` merangkai permintaan dan berhenti di yang pertama tanpa respons:

```
val line = r.fold((f) -> "no response: #{f.kind()}", (res) -> "HTTP #{res.status}")
val body = r.map { res -> res.body }.getOrElse("")
val both = do[Result] {
  a <- Http::request("GET", urlA).send()
  b <- Http::request("GET", urlB).send()
  yield a.status + b.status
}
```

Untuk skrip yang cukup berhenti bila "tidak ada respons", pakailah `sendOrThrow()`. Metode ini mengembalikan `Response` dan melempar ulang exception aslinya: `java.net.http.HttpTimeoutException`, atau `java.io.IOException` lain. `send().getOrThrow()` akan membungkus teks kegagalannya dalam `RuntimeException`.

```
Http::request(method, url): Http.Request   // method sent as written: "GET", "PUT", "PATCH", ...
  .header(name, value)                     // adds a header (a repeated name is sent twice)
  .headers(pairs)                          // adds ["Name1", "Value1", ...]
  .body(text)                              // UTF-8 body; without one, no body is sent
  .bodyBytes(bytes)                        // a body that is not text
  .timeoutSeconds(n) / .timeoutMillis(n)   // per-request timeout (default: none)
  .send(): Result[Http.Response, Http.HttpFailure]
  .sendOrThrow(): Http.Response            // throws on no response
  .download(path): Long                    // writes the body to a file; its size

Http.HttpFailure                           // a value, never thrown
  .kind(): String                          // "timeout" | "connect" | "io"
  .isTimeout() / .isConnect(): Boolean
  .method() / .url() / .message(): String
  .cause(): Throwable                      // the underlying exception
```

- `kind` adalah salah satu dari:
  - `"timeout"`: batas waktu permintaan habis.
  - `"connect"`: tidak ada koneksi yang terbentuk. Ini mencakup koneksi yang ditolak, host yang tidak dikenal atau tidak terjangkau, batas waktu koneksi 30 detik, dan handshake TLS yang gagal.
  - `"io"`: koneksi putus saat mengirim atau menerima.
- Penyambungan dibatasi 30 detik, dengan atau tanpa batas waktu permintaan.
- `Request` tidak bisa diubah: setiap langkah mengembalikan yang baru, jadi permintaan dasar dengan header autentikasi bisa dibagi dan diperluas.
- Kesalahan pemrograman bukan hasil, jadi tetap melempar `IllegalArgumentException` di langkah yang memuatnya, bukan di `send()`. Ini mencakup:
  - URL atau metode HTTP yang cacat bentuknya
  - nama atau nilai header yang null
  - header yang diatur sendiri oleh klien JDK (`Host`, `Content-Length`, ...)
  - batas waktu yang tidak positif
- URL dari luar program, misalnya masukan pengguna, bukan kesalahan pemrograman. Periksalah lebih dulu: `if !Http::isUrl(text) { ... }`. Ini hanya melihat teksnya, jadi host-nya masih mungkin berada di dalam jaringan Anda sendiri.
- Efek: menyusun permintaan itu murni. `send()`/`sendOrThrow()` adalah `net`, dan `download` adalah `net` dan `write`. `--plan` menelusuri langkah penyusunan sampai ke URL literal dan menampilkan host-nya (`net api.example.com`).

<!-- en: 8762da3d53 -->
### Isi biner dan unduhan

```
Http::getBytes(url): byte[]
Http::download(url, path): Long          // streams to disk; returns the size in bytes
response.bytes(): byte[]                 // on any Http.Response
```

- `getBytes` dan `download` melempar `IOException` pada status selain 2xx. Halaman kesalahan tidak pernah disimpan sebagai berkasnya.
- `download` tidak pernah menyimpan seluruh isi di memori. Berkasnya baru muncul setelah semuanya tiba, jadi koneksi yang putus membiarkan berkas lama seperti semula.
- Untuk unduhan yang memerlukan header, susunlah permintaannya: `Http::request("GET", url).header("Authorization", "Bearer t").download("report.pdf")`.
- `response.body()` mendekode dengan charset yang disebut server, dan UTF-8 bila server tidak menyebutnya.

<!-- en: 304bc77c80 -->
### Metode HTTP lain

```
Http::put(url, body): String
Http::delete(url): String
```

<!-- en: 4e94fc105a -->
### Klien WebSocket

`Http::webSocket(url)` membuka koneksi yang kedua sisinya boleh mengirim kapan saja:

```onion
import { onion.Http }

try (val socket = Http::webSocket("wss://example.com/feed", ["Authorization", "Bearer t"])) {
  socket.send("subscribe")
  socket.eachText { text -> println(text) }
}
```

| Metode | Yang dilakukan |
|---|---|
| `send(text)`, `send(bytes)` | mengirim pesan |
| `receive()` | menunggu pesan berikutnya, sebagai teks; null setelah koneksi ditutup |
| `receive(millis)` | menyerah setelah waktu itu, dengan null; `isOpen()` membedakan keduanya |
| `receiveBytes()` | pesan berikutnya sebagai byte |
| `eachText { text -> }` | berjalan untuk setiap pesan sampai koneksi ditutup |
| `close()`, `isOpen()`, `closeStatus()` | mengakhirinya; apakah masih terbuka; status yang dipakai sisi lain saat menutup |

- Header bersifat opsional: nama dan nilai berselang-seling.
- Koneksi yang gagal adalah `IOException`, dengan statusnya bila server menolak (`the server answered 404`).
- Koneksi yang putus membuat `receive()` melempar `IOException`. Penutupan yang normal menghasilkan null.
- Pesan menunggu berurutan sampai Anda mengambilnya. Setelah 1000 pesan menunggu, pengirimnya juga harus menunggu.

<!-- en: c27a663dfd -->
### Utilitas URL

```
Http::isUrl(str): Boolean                // an absolute http or https URL
Http::encodeUrl(str): String
Http::decodeUrl(str): String            // same as Codec::urlDecode
Http::buildQuery(params): String        // params: alternating keys and values
Http::buildUrl(baseUrl, params): String // appends "?"/"&" + buildQuery(params)
```

<!-- en: 696d5ce6dd -->
### Contoh

```
val response: String = Http::get("https://api.example.com/data");
val data: Object = Json::parse(response);

val postResponse: String = Http::postJson(
  "https://api.example.com/users",
  "{\"name\": \"Bob\"}"
);
```

<!-- en: 3cc1c0c1a1 -->
## HttpResource

Objek di balik literal `http"…"` (bentuk dinamis: `http(url)`), dikembalikan oleh `onion.Resources::http`. Objek ini menyatukan sebuah URL dengan metode permintaan untuk satu endpoint itu, jadi mengambil lalu mengurai cukup satu ekspresi:

```onion
val h = http"https://api.example.com/users"
h.url()                                // the underlying URL string

h.get()                                // GET, response body as String
h.get(["Authorization", "Bearer t"])   // GET with headers (alternating names/values)
h.getJson()                            // GET, body parsed as JSON (see Json::parse)
h.bytes()                              // GET, response body as byte[]; throws unless 2xx
h.download("users.zip")                // GET to a file, streamed; throws unless 2xx

h.post("body text")                    // POST, response body as String
h.postJson("{\"name\": \"Bob\"}")      // POST with Content-Type: application/json
h.put("body text")                     // PUT, response body as String
h.delete()                             // DELETE, response body as String
```

`read(shape)` mengirim GET ke endpoint dan mengurai isinya lewat `Shape[T]` yang Anda berikan. Langkah penguraian datang dari shape, dan kegagalan (pengiriman atau penguraian) membawa URL ini ke dalam `Defect` hasilnya (jadi jelas *endpoint mana*):

```onion
val o: Outcome[Config] = http"https://api.example.com/config".read(shape)   // Outcome[T], not an exception
```

`eachLine(shape)` mengirim GET ke endpoint dan membaca satu nilai per baris isi respons. Baris yang berhasil diurai maupun `Defect` dari yang tidak sama-sama disimpan, masing-masing dengan barisnya sendiri di respons. Kegagalan pengiriman adalah satu cacat, bukan exception:

```onion
val results: List[Outcome[Row]] = http"https://api.example.com/feed".eachLine(shape)
```

`request(method)` beralih ke penyusun lengkap `Http::request`, yang sudah berisi URL sumber daya ini, untuk apa pun yang tidak dicakup metode tetap di atas: header, batas waktu, isi dengan metode HTTP apa saja, atau status responsnya:

```onion
val res = http"https://api.example.com/x".request("GET")
  .header("Authorization", "Bearer t")
  .timeoutSeconds(5)
  .send()                                // Result[Http.Response, Http.HttpFailure]
```

---

<!-- en: 6d1a0c8fca -->
## DateTime

Utilitas tanggal dan waktu dengan milidetik epoch.

<!-- en: 0a1db92965 -->
### Waktu saat ini

```
DateTime::now(): Long              // Current epoch milliseconds
DateTime::nowString(): String      // ISO format (local timezone)
DateTime::nowString(pattern): String
```

<!-- en: b7a8ecfb8a -->
### Penguraian

```
DateTime::parse(isoString): Long
DateTime::parse(dateTime, pattern): Long
```

`parse(isoString)` menerima `2026-11-11`, `2026-11-11T10:00[:00]` (zona lokal), dan nilai dengan `Z` atau selisih zona (`2026-11-11T10:00:00+09:00`), yang merupakan saat yang pasti.

<!-- en: 86885d20b2 -->
### Pemformatan

```
DateTime::format(epochMillis): String
DateTime::format(epochMillis, pattern): String
```

<!-- en: 2e46e64276 -->
### Komponen

```
DateTime::year(epochMillis): Int
DateTime::month(epochMillis): Int       // 1-12
DateTime::day(epochMillis): Int         // 1-31
DateTime::hour(epochMillis): Int        // 0-23
DateTime::minute(epochMillis): Int      // 0-59
DateTime::second(epochMillis): Int      // 0-59
DateTime::dayOfWeek(epochMillis): Int   // 1=Monday, 7=Sunday
DateTime::dayOfYear(epochMillis): Int   // 1-366
```

<!-- en: 7bb9322309 -->
### Aritmetika

```
DateTime::addDays(epochMillis, days): Long
DateTime::addHours(epochMillis, hours): Long
DateTime::addMinutes(epochMillis, minutes): Long
DateTime::addSeconds(epochMillis, seconds): Long
DateTime::addMonths(epochMillis, months): Long
DateTime::addYears(epochMillis, years): Long
```

`addDays`, `addMonths`, dan `addYears` menggeser tanggal kalender dan mempertahankan jam lokal, juga melewati pergantian waktu musim panas. `addHours`, `addMinutes`, dan `addSeconds` menambahkan waktu yang berlalu.

<!-- en: 453bd32ab3 -->
### Perbandingan

```
DateTime::diff(time1, time2): Long        // Difference in milliseconds
DateTime::diffDays(time1, time2): Int
DateTime::diffHours(time1, time2): Long   // whole hours / minutes / seconds
DateTime::diffMinutes(time1, time2): Long
DateTime::diffSeconds(time1, time2): Long
DateTime::isBefore(time1, time2): Boolean
DateTime::isAfter(time1, time2): Boolean
DateTime::dayName(epochMillis): String    // "Friday"  (English, locale-independent)
DateTime::monthName(epochMillis): String  // "March"
```

<!-- en: 8e0293152e -->
### Pembuatan

```
DateTime::of(year, month, day): Long
DateTime::of(year, month, day, hour, minute, second): Long
DateTime::today(): Long                 // = startOfDay(now())
DateTime::startOfDay(epochMillis): Long
DateTime::endOfDay(epochMillis): Long
```

<!-- en: d7fed8272b -->
### Contoh

```
val now: Long = DateTime::now();
IO::println("Today: " + DateTime::format(now, "yyyy-MM-dd"));

val tomorrow: Long = DateTime::addDays(now, 1);
IO::println("Tomorrow: " + DateTime::format(tomorrow));

val birthday: Long = DateTime::of(1990, 5, 15);
val age: Int = DateTime::diffDays(now, birthday) / 365;
```

---

<!-- en: 37ba999a73 -->
## Net

Soket TCP. `Http` mengirim permintaan; modul ini berbicara protokol apa saja, dan menerima koneksi.

<!-- en: 76959cd1ea -->
### Net::connect

```onion
val conn = Net::connect("example.com", 80)
conn.writeLine("GET / HTTP/1.0")
conn.writeLine("Host: example.com")
conn.writeLine("")
IO::println(conn.readAll())
conn.close()
```

`Net::connect(host, port, timeoutMillis)` menyerah alih-alih menunggu batas bawaan OS, yang pada paket yang hilang bisa satu menit atau lebih.

Koneksi membaca dengan `readLine()` (null di akhir aliran), `readAll()` (UTF-8, sampai sisi lain menutup), dan `readBytes()`; menulis dengan `write(text)`, `writeLine(text)` (menambahkan CRLF, sesuai harapan protokol per baris), dan `writeBytes(bytes)`. Setiap penulisan langsung dikirim, jadi tidak ada yang tertinggal di penyangga. `timeout(millis)` membatasi pembacaan yang memblokir, `closeWrite()` menutup arah tulis saja untuk menandai akhir sambil tetap membaca, `close()` boleh diulang, dan `conn.isClosed()` melaporkan apakah koneksi sudah ditutup.

<!-- en: 9b6c3e30e0 -->
### Net::listen

```onion
val listener = Net::listen("localhost", 0, 4)   // 0 asks the OS for a free port
IO::println("listening on " + listener.port())

val peer = listener.accept()
peer.writeLine("hello " + peer.remoteAddress())
peer.close()
listener.close()
```

Port 0 meminta port kosong ke OS, dan `port()` melaporkan yang dipilih; dengan begitu sebuah server bisa diuji tanpa memilih angka dan berharap. Mengikat ke `"localhost"` menjauhkannya dari jaringan; memberikan `null` sebagai host mengikat semua alamat lokal. Menutup listener adalah cara melepaskan thread yang menunggu di `accept()`, dan `listener.isClosed()` melaporkan apakah itu sudah terjadi.

`Net::listen(port)` adalah singkatan untuk kasus terakhir itu: mengikat semua alamat lokal dengan antrean bawaan 50, setara dengan `Net::listen(null, port, 50)`.

Kegagalan membawa alamat yang gagal, jadi `catch` di Onion menyebut host-nya, bukan sekadar "connection refused".

---

<!-- en: 1568392534 -->
## Server

Server HTTP/1.1 dan WebSocket yang ditulis dalam Onion, tanpa dependensi.

<!-- en: 1151ded1ef -->
### Server::start

```onion
val server = Server::start("localhost", 8080)
server.get("/hello/:name") { req -> Server::text("hi " + req.param("name")) }
server.await()
```

`Server::start(port)` mengikat semua alamat lokal; `Server::start(host, port)` mengikat satu. Port 0 meminta port kosong ke OS, yang kemudian dilaporkan `port()`. `await()` memblokir sampai proses berakhir. `stop()` menghentikan server; lihat [Penghentian](#stopping).

<!-- en: 728911f4e7 -->
### Perutean

Rute adalah metode HTTP dan path. Segmen yang ditulis `:name` cocok dengan satu segmen apa saja, dan `req.param("name")` mengembalikannya dalam bentuk terdekode:

```onion
server
  .get("/todos/:id") { req -> Server::text("todo " + req.param("id")) }
  .post("/todos") { req -> Server::text(req.body()).withStatus(201) }
  .delete("/todos/:id") { req -> Server::status(204, "") }
```

| Metode | Yang dirutekan |
|---|---|
| `get`, `post`, `put`, `delete`, `patch` | metode HTTP itu; `get` juga menjawab HEAD |
| `route(method, path, handler)` | metode lain apa saja, misalnya `"OPTIONS"` |
| `handle(path, handler)` | semua metode |
| `files(prefix, directory)` | berkas di bawah sebuah direktori (lihat di bawah) |
| `spa(directory)` | aplikasi satu halaman: berkasnya, dan `index.html` untuk alamat yang dirutekannya sendiri |
| `handleAll(handler)` | apa pun yang tidak cocok dengan yang lain |

- **Rute yang lebih harfiah menang.** `/todos/new` dipilih daripada `/todos/:id`, dalam urutan apa pun keduanya ditambahkan.
- **Tanpa `handleAll`**, path yang dikenal dengan metode lain adalah 405 dengan header `Allow`, dan path yang tidak dikenal adalah 404.
- **Handler yang melempar exception** menjadi 500. Server tetap berjalan.

`handleAll` juga tempat merutekan dengan `match`, bila path memerlukan pola:

```onion
server.handleAll((req) -> req.path() match {
  case re"/users/(\d+)" (id) => Server::json("{\"id\":" + id + "}")
  case "/health" => Server::text("ok")
  case _ => Server::notFound()
})
```

<!-- en: 30ab5ba745 -->
### Berkas statis

```onion
server.files("/assets", "public")      // GET /assets/app.css is public/app.css
```

- Tipe isinya ditentukan dari ekstensi nama berkas.
- Direktori menjawab dengan `index.html`-nya.
- Berkas dikirim dari disk, jadi berkas besar tidak memenuhi memori.
- Tidak ada yang di luar direktori itu yang disajikan: tidak lewat `..`, dan tidak lewat tautan simbolis.
- Nama yang diawali titik, seperti `.env`, adalah 404. `.well-known` adalah pengecualiannya.

`files`, `spa`, dan `Server::file` tidak mengirim lebih dari yang dibutuhkan klien:

| Klien | Mendapat |
|---|---|
| sudah punya berkasnya (`If-None-Match`, `If-Modified-Since`) | 304 tanpa isinya |
| meminta sebagian (`Range`), seperti pemutar video atau `curl -C -` | 206 dengan bagian itu, atau 416 bila tidak ada |
| meminta beberapa bagian sekaligus | seluruh berkas |

- Berkas membawa `ETag` dan `Last-Modified`, yang dibuat dari waktu dan ukurannya.
- Berkas dikirim dengan `Cache-Control: no-cache`: peramban menyimpannya, tetapi setiap kali bertanya apakah berkas itu berubah.
- Berkas bertanggal sebelum 1981 tidak mendapat semua ini. Build yang bisa diulang memberi setiap berkas tanggal seperti itu, jadi tanggalnya tidak menyatakan apa pun tentang versinya.

Untuk berkas yang namanya berubah bersama isinya, seperti pada build Vite, hematlah pertanyaan itu juga:

```onion
server.use { req, next ->
  val answer = next.handle(req)
  if req.path().startsWith("/assets/") && answer.status() == 200 {
    answer.withHeader("Cache-Control", "public, max-age=31536000, immutable")
  } else { answer }
}
```

<!-- en: 12063746ae -->
### Kompresi

Teks, JSON, skrip, SVG, dan WebAssembly dikirim sebagai gzip ke klien yang menerimanya. Ini berlaku sama untuk berkas, handler, dan `WebApi`. Jawaban di bawah 1 KiB dikirim apa adanya.

- `server.compress(false)` mematikannya.
- `withHeader("Cache-Control", "no-transform")` membiarkan satu jawaban apa adanya. Lakukan itu bila satu jawaban memuat rahasia sekaligus teks yang bisa dipilih orang asing: panjangnya setelah dikompres membocorkan sesuatu tentang rahasia itu.
- Handler yang mengatur `ETag` atau `Last-Modified` pada jawaban 200 juga mendapat 304.

<!-- en: 08b380d1cc -->
### Permintaan

| Metode | Mengembalikan |
|---|---|
| `method()`, `path()` | path tanpa string query |
| `param(name)` | yang cocok dengan `:name`; kesalahan bila rutenya tidak punya nama itu |
| `longParam(name)` | sama, sebagai `Long`; selain bilangan bulat adalah 404 |
| `params(shape)` | parameter query sebagai record, menurut shape `json`-nya; yang tidak cocok adalah 422 |
| `params()`, `query()` | parameter query sebagai `Map`; string query mentah, `""` bila tidak ada |
| `body()`, `bytes()` | isi sebagai teks UTF-8, atau sebagaimana dikirim |
| `header(name)`, `headers()` | satu header atau null; semuanya sebagai `Map` |
| `cookie(name)`, `cookies()` | satu cookie atau null; semuanya sebagai `Map` |

Isi dibaca seluruhnya sebelum handler berjalan. Isi di atas 10 MiB adalah 413 dan tidak mencapai handler mana pun. `server.maxBodySize(bytes)` mengubah batasnya, dan `server.maxBodySize("/videos", bytes)` mengubah batas satu path.

<!-- en: 9b7ca06022 -->
### Formulir dan unggahan

```onion
server.maxBodySize("/photos", 100L * 1024L * 1024L)
server.post("/photos") { req ->
  val form = req.form()
  val photo = form.file("photo")
  if photo == null { throw Server::failure(422, "no photo") }
  photo.saveTo("photos/" + newId() + ".jpg")
  Server::text("saved " + (form.value("title") ?: "it")).withStatus(201)
}
```

| Metode | Mengembalikan |
|---|---|
| `form.value(name)`, `form.values(name)`, `form.names()` | teks pertama sebuah bidang atau null; semuanya; nama-nama bidangnya |
| `form.file(name)`, `form.files(name)` | berkas pertama sebuah bidang atau null; semuanya |
| `upload.saveTo(path)` | tidak ada; menulis berkas baru |
| `upload.open()`, `upload.bytes()`, `upload.size()` | isinya sebagai aliran atau di memori; panjangnya |
| `upload.fileName()`, `upload.contentType()` | yang dikatakan klien. Jangan percayai keduanya |

- `req.form()` membaca `multipart/form-data` dan `application/x-www-form-urlencoded`. Selain itu adalah 415.
- **Isi yang panjang tidak memenuhi memori.** Di atas 1 MiB, isi menunggu di berkas sementara, yang dihapus setelah permintaan dijawab. Berkas dari semua permintaan memakai paling banyak setengah ruang disk yang kosong.
- `req.open()` membaca isi apa saja sebagai aliran, dan `req.size()` adalah panjangnya.
- Simpanlah unggahan dengan nama pilihan Anda. Nama dari klien bisa berupa apa saja.

<!-- en: 311acb82b8 -->
### Jawaban panjang

`Server::stream` menulis isi sedikit demi sedikit, jadi tidak pernah harus muat di memori:

```onion
server.get("/numbers.csv") { req ->
  Server::stream("text/csv") { out ->
    foreach i in 1..1000000 { out.write((i + "\n").getBytes("UTF-8")) }
  }
}
```

- Isinya ditulis setelah handler selesai, jadi klien yang lambat tidak mengambil giliran handler mana pun.
- Bila ia melempar exception, koneksinya diputus. Dengan begitu klien tahu bahwa isinya tidak utuh.
- `out.flush()` mengirim yang sudah ada sejauh ini.

<!-- en: e9a6bab46e -->
### Penghentian

`stop()` tidak lagi menerima koneksi, menunggu permintaan yang sedang berjalan, lalu menutup sisanya. Feed dan WebSocket ditutup lebih dulu.

- Waktu tunggunya paling lama 5 detik. `server.graceSeconds(n)` mengubahnya. Yang belum selesai saat itu diputus.
- Server di dalam `await()` berhenti dengan cara yang sama ketika prosesnya menerima SIGTERM atau Ctrl-C.
- `server.onStop { db.close() }` berjalan setelah itu selesai. Beberapa tindakan berjalan menurut urutan ditambahkannya, dan yang melempar exception dicatat di log tanpa menahan yang lain.
- Jagalah waktunya di bawah batas yang diberikan sistem sebelum proses dimatikan: 10 detik di Docker, 30 di Kubernetes.

<!-- en: 4ce277ea2e -->
### HTTPS

```onion
val server = Server::startHttps(443, Server::certificate("fullchain.pem", "privkey.pem"))
server.redirectHttp(80)          // sends plain HTTP to HTTPS
server.strictTransport(300L)     // tells browsers to use HTTPS only
```

- Berkasnya berformat PEM, seperti yang ditulis certbot, acme.sh, dan mkcert. Kunci dengan passphrase ditolak.
- **Sertifikat yang diperbarui tidak memerlukan mulai ulang.** Berkasnya diperiksa setiap menit. Selama yang baru belum bisa dibaca, sertifikat lama tetap dipakai, dan log menyebutkan alasannya.
- Server ini memakai TLS 1.3, dan TLS 1.2 dengan cipher yang punya forward secrecy.
- **Peramban memakai HTTP/2 dengan sendirinya**, dan tidak ada yang berubah untuk handler Anda. Satu koneksi membawa sampai 100 permintaan sekaligus. `server.http2(false)` mematikannya. WebSocket dan HTTP biasa tetap di HTTP/1.1.
- `redirectHttp` mengembalikan listener di port lainnya, yang berhenti bersama server.
- `strictTransport(seconds)` tidak bisa ditarik kembali sampai waktunya habis. Mulailah dengan waktu yang pendek.
- `req.isSecure()` memberi tahu apakah klien memakai HTTPS, dan bila ya, `Sessions` menandai cookie-nya `Secure`.
- `metrics()` memuat `tls_certificate_expires_timestamp_seconds`, agar Anda diperingatkan sebelum masa berlakunya habis.
- Beberapa nama: `Server::certificate(...) + Server::certificate(...)`. Setiap klien mendapat sertifikat untuk nama yang dimintanya, dan yang pertama bila tidak ada.

<!-- en: b4bbf416fb -->
### Sertifikat dari Let's Encrypt

```onion
val server = Server::startHttps(443, Server::letsEncrypt("you@example.com", ["example.com"], "certificates"))
server.redirectHttp(80)          // needed: Let's Encrypt looks here for the proof
```

Server mengambil sertifikatnya sendiri, dan memperbaruinya ketika sepertiga masa berlakunya tersisa.

- Nama-namanya harus sudah mengarah ke mesin ini, dan port 80 harus terbuka ke internet.
- Sampai sertifikat pertama ada, biasanya beberapa detik, koneksi HTTPS ditolak.
- **Pertahankan direktorinya**, di sini `certificates`, dari satu deployment ke deployment berikutnya. Isinya kunci akun dan sertifikat, dan Let's Encrypt membatasi berapa banyak yang diberikannya untuk nama yang sama dalam seminggu.
- Bila gagal, log menyebutkan alasannya. Percobaan berikutnya setelah 15 menit, lalu makin lama makin jarang.
- Nama dengan bintang (`*.example.com`) ditolak: port 80 tidak bisa membuktikannya.
- Memanggil fungsi ini berarti menyetujui ketentuan Let's Encrypt.
- `Server::acme(directoryUrl, email, names, directory)` memakai otoritas lain. Cobalah punya Anda lebih dulu dengan otoritas staging Let's Encrypt, `https://acme-staging-v02.api.letsencrypt.org/directory`.
- Dengan beberapa server di balik satu nama, ambillah sertifikatnya di tempat lain, dan pakailah `Server::certificate`.

<!-- en: 025b4bf048 -->
### Log akses

`server.accessLog()` menulis satu baris lewat [`Log`](#log-module) untuk setiap permintaan, setelah dijawab:

```text
2026-12-22T09:25:23.120+09:00 INFO  request id=5f0c2a91b3d4e687 method=GET path=/todos/7 status=200 ms=3 bytes=41 client=127.0.0.1
```

- `ONION_LOG_FORMAT=json` menjadikan setiap baris objek JSON, untuk pengumpul log.
- Status 500 atau lebih adalah peringatan, jadi `ONION_LOG=warn` hanya menampilkan yang itu.
- Exception dari handler adalah baris kesalahan dengan stack trace dan `id` yang sama.
- `req.id()` menghasilkan `id` itu, untuk ditaruh di baris Anda sendiri: `Log::info("paid", ["id": req.id()])`. Setelah `server.behindProxy(true)`, nilainya adalah `X-Request-Id` dari proxy, bila ada.
- `cut=true` berarti kliennya sudah pergi sebelum jawabannya selesai. Baris `refused` adalah koneksi yang tidak mengirim permintaan yang sah.
- Query, header, dan cookie tidak disertakan, karena mungkin memuat rahasia.

<!-- en: ef024d7ddd -->
### Metrik

`server.metrics()` mengembalikan hitungan dan waktu sebagai teks yang dibaca Prometheus. Sajikan hanya di tempat yang bisa dicapai pemantauan Anda, misalnya server kedua di `localhost`:

```onion
Server::start("localhost", 9100).get("/metrics") { req -> Server::text(server.metrics()) }
```

| Metrik | Menyatakan |
|---|---|
| `http_requests_total` | jawaban, menurut `method`, `route`, dan `status` |
| `http_request_duration_seconds` | histogram lamanya, menurut `method` dan `route` |
| `http_requests_refused_total`, `http_requests_cut_total` | permintaan yang cacat atau lambat; klien yang pergi terlalu cepat |
| `http_requests_in_flight`, `http_requests_waiting` | permintaan saat ini; yang menunggu `maxConcurrent` |
| `http_connections_open`, `http_websockets_open` | koneksi saat ini |
| `jvm_heap_used_bytes`, `jvm_heap_max_bytes` | memori |

`route` adalah pola rutenya, misalnya `/todos/:id`, jadi deretnya tidak pernah lebih banyak daripada rutenya. Berkas adalah `(file)`, halaman `spa` `(app)`, `handleAll` `(other)`, dan selain itu `(none)`.

<!-- en: f7dd44497a -->
### Batas

| Batas | Yang terjadi bila terlampaui |
|---|---|
| 64 handler sekaligus; `server.maxConcurrent(n)` mengubahnya | permintaan selanjutnya menunggu giliran |
| 10.000 koneksi terbuka | koneksi baru ditutup |
| 2500 di antaranya untuk satu klien; `server.maxConnectionsPerClient(n)` mengubahnya | koneksi baru ditutup |
| tanpa batas permintaan; `server.limitRequests(600, 60L)` mengizinkan satu klien 600 per menit | 429 dengan `Retry-After` |
| 64 KiB untuk baris permintaan dan header | 431 |
| 10 dtk untuk handshake TLS | koneksinya ditutup |
| 30 dtk untuk header, dan di antara permintaan pada satu koneksi | 408, atau koneksinya ditutup |
| isi yang datang lebih lambat dari 1000 byte per detik, setelah kelonggaran satu menit | 408 |
| isi permintaan yang sedang diterima dan memenuhi seperempat heap | 503 |
| klien yang dalam satu menit mengambil kurang dari 64 KiB dari jawaban yang lebih panjang | koneksinya ditutup |

- Naikkan `maxConcurrent` bila handler lebih banyak menunggu basis data atau layanan lain.
- Klien yang lambat menahan satu koneksi, tetapi tidak pernah giliran handler.
- **Di Java 24 atau lebih baru, ribuan koneksi sekaligus hanya berbiaya kecil:** semuanya mendapat virtual thread.
  - Handler yang singkat juga berjalan di sana. Paling sedikit satu prosesor selalu dibiarkan bebas dari handler, jadi perhitungan panjang tidak menahan siapa pun.
  - Bila perhitungan di tempat lain, misalnya di `Future::async`, memakai semua prosesor, server menambah thread dalam waktu sekitar setengah detik.
  - `ONION_JAVA_OPTS=-Donion.server.virtualThreads=false` mematikannya. Di Java 21 sampai 23, `=true` menyalakannya, tetapi perhitungan di `Future::async` kemudian bisa menahan server.
- Satu klien adalah satu alamat IPv4, atau satu jaringan IPv6 /64. Sebuah kantor atau jaringan seluler mungkin berbagi satu alamat, jadi sisakan ruang.
- Setelah `server.behindProxy(true)`, koneksi tidak dihitung per klien, dan `limitRequests` mengikuti `X-Forwarded-For`.
- Batas koneksi tidak berlaku untuk mesin ini sendiri, kecuali Anda mengaturnya.

<!-- en: 5a48f7bf29 -->
### Respons

| Fungsi | Respons |
|---|---|
| `Server::text`, `Server::json`, `Server::html` | 200 dengan teks bertipe itu |
| `Server::bytes(content, contentType)` | 200 dengan byte |
| `Server::file(path)` | 200 dengan satu berkas, dikirim dari disk |
| `Server::notFound()` | 404 |
| `Server::status(code, body)` | selain itu |
| `throw Server::failure(code, message)` | kesalahan, dari sedalam apa pun di dalam handler, sebagai problem JSON |

`Server::file` menyajikan tepat path yang diberikan. Agar klien bisa memilih berkasnya, pakailah `files`.

Respons tidak bisa diubah, jadi `withStatus`, `withHeader`, dan `withCookie` memberikan yang baru:

```onion
val r = Server::json("{\"a\":1}").withStatus(201).withHeader("X-Test", "yes")
```

Menyusun respons tidak menyentuh soket apa pun, jadi handler bisa diuji sendirian: baca kembali jawabannya dengan `status()`, `body()`, `bytes()`, dan `header(name)`.

<!-- en: fbaa30d251 -->
### Cookie

```onion
val signedIn = Server::text("hi").withCookie("sid", token)
val forAnHour = Server::text("hi").withCookie(Server::cookie("sid", token).maxAgeSeconds(3600).secure(true))
val signedOut = Server::text("bye").withoutCookie("sid")
```

- Secara bawaan, cookie bertahan sampai peramban ditutup, mencakup semua path, dan bersifat `HttpOnly` serta `SameSite=Lax`.
- `Server::cookie` mengembalikan `Server.Cookie`. Langkahnya adalah `maxAgeSeconds`, `path`, `domain`, `secure`, `httpOnly`, dan `sameSite`.
- `req.setCookie(cookie)` memasang cookie dari handler yang tidak mengembalikan `Response`.
- Nilainya boleh teks apa saja. Yang tidak bisa dimuat cookie dikodekan dengan persen, dan `req.cookie` mendekodenya.

<!-- en: f1042f4b6c -->
### WebSocket

`server.webSocket(path) { socket -> ... }` merutekan koneksi yang kedua sisinya boleh mengirim kapan saja:

```onion
server.webSocket("/rooms/:id") { socket ->
  if !rooms.contains(socket.param("id")) { throw Server::failure(404, "no such room") }
  socket.send("welcome")
  socket.onText { text -> socket.send("you said " + text) }
  socket.onClose { println("gone") }
}
```

| Metode | Yang dilakukan |
|---|---|
| `send(text)`, `send(bytes)` | mengirim pesan dan langsung selesai; klien yang terlalu lambat untuk mengikuti diputus |
| `onText { text -> }`, `onBytes { bytes -> }` | berjalan untuk setiap pesan, satu demi satu |
| `onClose { }` | berjalan sekali, bagaimanapun koneksinya berakhir |
| `close()`, `isOpen()` | mengakhirinya; apakah masih menerima pesan |
| `request()`, `param(name)` | permintaan yang membukanya |

- Handler berjalan sebelum koneksi terbuka, dan boleh menolaknya dengan melempar `Server::failure`.
- Halaman dari origin lain ditolak dengan 403, sebab perambannya akan ikut mengirim cookie pengguna.
- Panjang pesan paling banyak sebesar yang diizinkan `maxBodySize`.
- Untuk mendorong nilai bertipe ke sebuah halaman, pakailah `events` dari `WebApi`, yang mengerjakan semua ini untuk Anda.

<!-- en: ce1baec548 -->
### Filter

`server.use { req, next -> ... next.handle(req) ... }` berjalan di sekeliling setiap permintaan. Yang pertama ditambahkan berada paling luar. Filter boleh menjawab sendiri, atau mengubah jawaban `next`.

<!-- en: f798451c45 -->
### WebApi

`server.api("/api")` mengembalikan `WebApi`, sebuah API JSON yang handler-nya bekerja dengan record:

```onion
val api = server.api("/api")
api.get("/todos").returns(Todo::doc().list()) { req -> store.all() }
api.post("/todos").takes(Draft::doc()).returns(Todo::doc()) { req, draft -> store.add(draft) }
api.delete("/todos/:id").runs { req -> store.remove(req.longParam("id")) }
```

| Metode | Yang dilakukan |
|---|---|
| `get`, `post`, `put`, `patch`, `delete` | memulai rute; `takes`, `returns`, dan `runs` menyelesaikannya |
| `query(shape)` | setelah `get(path)` dan sejenisnya: menyerahkan parameter query ke handler sebagai record |
| `events(path, shape)` | sebuah feed; `send(value)` mendorong ke setiap halaman yang mendengarkan, `listeners()` menghitungnya. `{ req -> ... }` di akhir boleh menolak pendengar dengan melempar exception |
| `events(path, shape, query)` | sama, untuk halaman yang mengirim parameter query bertipe; pemeriksaannya adalah `{ req, query -> ... }` |
| `feed.send(value) { page -> ... }` | mendorong hanya ke halaman yang dipilih syaratnya, misalnya menurut `page.param("id")` |
| `feed.onOpen { page -> ... }`, `feed.onClose { page -> ... }` | berjalan ketika sebuah halaman mulai mendengarkan, dan setelah halaman itu pergi; `page.send(value)` hanya mengirim ke halaman itu, `page.request()` adalah permintaannya |
| `typescript()`, `javascript()` | klien untuk peramban, dengan dan tanpa tipe |
| `allowOrigin(origin)` | mengizinkan aplikasi yang disajikan dari origin lain memanggil API |

Klien itu juga disajikan sebagai `client.js` di bawah awalannya. Panduannya adalah [Aplikasi Web](../guide/web-apps.md).

<!-- en: 9937bd624b -->
### Sessions

`Sessions[T]` mengingat siapa yang sedang masuk, dengan cookie. `T` adalah isi sebuah sesi, misalnya id pengguna:

```onion
val logins = new Sessions[String]()
logins.start(req, "ali")                 // signs in, and sets the cookie
val name: String? = logins.find(req)     // null when nobody is signed in
val sure: String = logins.require(req)   // or answers 401
logins.end(req)                          // signs out
```

| Metode | Mengatur |
|---|---|
| `lifetimeSeconds(n)` | berapa lama sesi yang tidak dipakai bertahan; dua minggu bila tidak diatur |
| `cookieName(name)` | nama cookie-nya; `sid` bila tidak diatur |
| `secure(true)` | `Secure` pada cookie selalu, bukan hanya di balik HTTPS |

Sesi disimpan di memori kecuali diberi tempat penyimpanan:

- `new Sessions[String](Sessions::database(db))` menyimpannya di basis data, jadi sesi bertahan setelah mulai ulang.
- `Sessions::database(db, shape)` menyimpan sebuah record; argumen ketiga menamai tabelnya.
- `Sessions.Store` buatan Anda sendiri menyimpannya di tempat lain mana pun.

<!-- en: 45b6797439 -->
### RateLimit

`new RateLimit(times, seconds)` membatasi seberapa sering sesuatu boleh dicoba, dihitung untuk setiap kunci:

| Metode | Yang dilakukan |
|---|---|
| `take(key)` | menghitung satu percobaan; kelebihan satu adalah 429 dengan `Retry-After` |
| `tryTake(key)` | sama, tetapi mengembalikan `false` |
| `clear(key)` | memulai hitungan kunci itu dari awal |

`req.clientAddress()` adalah kunci yang baik. Setelah `server.behindProxy(true)`, nilainya alamat yang dilaporkan proxy, bukan alamat proxy itu sendiri.

---

<!-- en: b4431a7a99 -->
## Archive

Zip dan gzip (`onion.Archive`). Tidak ada tar.

```onion
Archive::zip("out.zip", ["a.txt", "b.txt"])
Archive::zipDir("site.zip", "site")          // keeps paths relative to "site"
val names = Archive::entries("out.zip")      // without extracting
val written = Archive::unzip("out.zip", "extracted")

Archive::gzipFile("big.log", "big.log.gz")   // streams, rather than reading it all in
Archive::gunzipFile("big.log.gz", "big.log") // and the reverse
val bytes = Archive::gunzip(Archive::gzip(text.getBytes()))
```

- **`unzip` tidak menulis apa pun di luar direktori tujuan.** Entri bernama `../../.ssh/authorized_keys` (serangan "zip slip") melempar exception, dan pesannya menyebut entri itu.
- `unzip` mengembalikan path absolut, juga untuk `targetDir` yang relatif.
- Waktu entri-entrinya tetap, jadi berkas yang sama selalu menghasilkan byte yang sama. Arsipnya bisa dihitung checksum-nya dan disimpan di cache.

---

<!-- en: c0aaf2d667 -->
## Concurrent

Thread, dan yang dibutuhkannya untuk berbagi pekerjaan dengan aman (`onion.Concurrent`).

Sebuah pool punya thread biasa dalam jumlah tetap: pakailah untuk membatasi berapa banyak yang berjalan sekaligus. Untuk banyak tugas yang kebanyakan menunggu, pakailah [`Future::async`](#future-module).

<!-- en: 711b488ebb -->
### Beberapa elemen sekaligus

`parallelMap` adalah `map` yang mengerjakan beberapa elemen sekaligus:

```onion
val thumbs = files.parallelMap { f -> resize(f) }          // one for each processor
val pages = urls.parallelMap(16) { u -> Http::get(u) }     // at most 16; good for work that waits
```

- Hasilnya menurut urutan daftarnya.
- Bila fungsinya melempar exception, tidak ada elemen lain yang dimulai, dan exception itu sampai ke pemanggil.

<!-- en: defc5db665 -->
### Pool

```onion
val pool = Concurrent::pool(4)                     // or Concurrent::pool() for one per CPU
val bodies = pool.mapAll(urls, (u) -> Http::get(u))
pool.close()
```

- `mapAll` memberikan hasil **menurut urutan masukan**, yang mana pun selesai lebih dulu. Bila sebuah elemen gagal, metode ini menunggu yang lain lalu melempar exception.
- Tutuplah pool setelah selesai. Pool yang terlupa tidak membuat program tetap hidup.

API lengkap:

- `Concurrent::cpus()` - prosesor yang tersedia di mesin ini (ukuran yang dipakai `Concurrent::pool()` tanpa argumen)
- `pool.size()` - berapa thread yang dimiliki pool ini
- `pool.submit(f)` - menjalankan `f` di sebuah worker, mengembalikan `Future`
- `pool.mapAll(items, f)` - lihat di atas
- `pool.close()` - berhenti menerima pekerjaan dan menginterupsi yang sedang berjalan
- `pool.awaitClose(timeoutMillis)` - berhenti menerima pekerjaan dan menunggu yang sedang berjalan; mengembalikan apakah semuanya selesai dalam batas waktu

<!-- en: 93c890d766 -->
### Pekerjaan berulang

```onion
val cleanup = Concurrent::every(60000L) { store.purge() }   // now, then a minute after each run ends
cleanup.close()                                             // waits for the run in progress
```

- Semua putaran berlangsung di satu thread, jadi dua putaran tidak pernah tumpang tindih.
- Putaran yang melempar exception dicatat sebagai kesalahan, dan putaran berikutnya tetap berlangsung.
- `close()` tidak pernah menginterupsi sebuah putaran. `awaitClose(timeoutMillis)` menunggu tidak lebih lama dari batas waktunya, dan mengembalikan apakah pekerjaannya sudah berakhir.
- Bloknya boleh memanggil `close()` sendiri: putaran itu lalu menjadi yang terakhir.
- `isClosed()` memberi tahu apakah sudah ditutup. Thread-nya adalah daemon dan tidak membuat program tetap hidup.

<!-- en: c7f51a8fe6 -->
### Counter, Lock, Channel

```onion
val hits = Concurrent::counter()
hits.increment()

val lock = Concurrent::lock()
lock.withLock { /* … */ }         // releases even if the body throws

val chan: Concurrent.Channel[String] = Concurrent::channel(16)   // bounded on purpose
chan.send("work")                   // chan.send(42) is a compile error
val item = chan.receiveTimeout(1000) // a String?, null rather than blocking forever
```

- Utamakan `withLock` daripada `acquire` dan `release`. Bila kode di antara keduanya melempar exception, kuncinya tetap terpegang dan thread lain menunggu selamanya.
- Kanal selalu punya batas, jadi pengirim yang cepat tidak bisa memenuhi memori. Kanal menolak `null`, yang berarti "tidak ada yang datang".

API lengkap:

- `Concurrent::counter()` / `Concurrent::counter(initial)`
- `counter.get()` / `counter.increment()` / `counter.decrement()` / `counter.add(delta)` / `counter.set(next)`
- `counter.compareAndSet(expected, next)` - mengatur nilainya hanya bila masih sama dengan `expected`
- `Concurrent::lock()`
- `lock.withLock(body)` - lihat di atas
- `lock.acquire()` / `lock.release()` - mengambil dan mengembalikan kunci secara manual
- `lock.tryAcquire()` - mengambil kunci hanya bila bebas; mengembalikan apakah kuncinya terambil
- `lock.isHeld()` - apakah kuncinya sedang dipegang
- `Concurrent::channel(capacity)` - sebuah `Channel[T]`; sebutkan `T` dengan tipe yang dideklarasikan (`val c: Concurrent.Channel[String] = ...`) atau `Concurrent::channel[String](capacity)`. Bila tidak disebutkan, kanalnya menerima nilai apa saja dan `receive()` menghasilkan `Object`
- `chan.send(item)` / `chan.trySend(item)` - bila kanal penuh, yang pertama menunggu dan yang kedua mengembalikan false
- `chan.receive()` / `chan.receiveTimeout(timeoutMillis)` - yang pertama menunggu sampai sesuatu datang (null setelah kanal ditutup dan kosong), yang kedua mengembalikan null setelah batas waktunya
- `chan.size()` / `chan.isEmpty()`
- `chan.close()` / `chan.isClosed()` - menolak pengiriman berikutnya, juga yang sedang menunggu tempat; yang sudah mengantre masih bisa diterima, lalu `receive()` mengembalikan null
- `chan.drain()` - semua yang sedang mengantre saat ini, dan kanalnya menjadi kosong

---

<!-- en: 6094fc3998 -->
## Retry

Mencoba lagi yang kadang-kadang gagal, misalnya panggilan lewat jaringan (`onion.Retry`).

```onion
val page = new Retry(3).run { download(url) }        // three tries at most
```

- Bila percobaan terakhir gagal, exception-nya dilempar.
- Jedanya 200 ms sebelum percobaan kedua, lalu dua kali lipat setiap kali, tetapi tidak pernah lebih dari 30 detik.
- Setiap jeda dipendekkan secara acak sampai setengahnya, jadi banyak program tidak kembali pada saat yang sama.
- `new Retry(5, 100L)` mulai dengan 100 ms. `new Retry(5, 100L, 2000L)` menunggu paling lama dua detik.

`onlyIf` menentukan exception mana yang layak dicoba lagi. Yang lain langsung dilempar:

```onion
val text = new Retry(3).onlyIf((e) -> e is java.io.IOException).run { download(url) }
```

`runUntil` adalah untuk panggilan yang mengembalikan kegagalannya. Setelah percobaan terakhir, hasilnya adalah yang diterima:

```onion
val reply = new Retry(3).runUntil(() -> Http::request("GET", url).send()) { r -> r.isOk() }
```

Cobalah lagi hanya yang aman dijalankan dua kali. Sebuah pesanan mungkin sudah sampai walaupun jawabannya tidak.

<!-- en: 83ca616e75 -->
## Cache

Menyimpan hasil yang lambat didapat (`onion.Cache`), sampai sejumlah entri dan selama waktu terbatas.

```onion
val users = new Cache[Long, String](1000, 60000L)    // 1000 entries, each for a minute
val name = users.get(42L) { loadName(42L) }          // loads it only when it is not there
```

- Beberapa thread boleh berbagi satu cache. Bila beberapa thread meminta kunci yang belum ada pada saat yang sama, satu memuat dan yang lain menunggu hasilnya.
- Bila penuh, entri yang paling lama tidak dipakai dikeluarkan.
- `new Cache[K, V](1000)`, tanpa waktu, menyimpan entri sampai terdesak keluar.
- Pemuatan yang melempar exception tidak disimpan, jadi `get` berikutnya mencoba lagi.

| Metode | Yang dilakukannya |
|---|---|
| `cache.get(key) { ... }` | Nilainya, dimuat bila tidak ada atau terlalu lama |
| `cache.find(key)` | Nilainya, atau `null` bila tidak ada |
| `cache.put(key, value)` | Menyimpan sebuah nilai |
| `cache.remove(key)`, `cache.clear()` | Melupakan satu kunci, atau semuanya |
| `cache.size` | Berapa banyak entri yang disimpannya |

<!-- en: 01a17a5ecd -->
## Db

SQL lewat JDBC. Driver-nya tidak disertakan: yang dipakai adalah yang dideklarasikan proyek:

```toml
[dependencies]
"org.postgresql:postgresql" = "42.7.3"
```

```onion
val db = Db::connect("jdbc:postgresql://localhost/app", "user", "secret")

val rows = db.query("SELECT id, name FROM users WHERE age > ?", 18)
val one  = db.queryOne("SELECT * FROM users WHERE id = ?", 7)   // Map[String, Object]?: null when nothing matches
val n    = db.queryValue("SELECT COUNT(*) FROM users")          // Object?: first column of first row, null when none or SQL NULL
db.update("INSERT INTO users VALUES (?, ?)", 8, "ada")
val id   = db.insert("INSERT INTO notes(title) VALUES (?)", "x") // the generated key, a Long

db.transaction((conn) -> {
  conn.update("UPDATE accounts SET balance = balance - ? WHERE id = ?", 100, 1)
  conn.update("UPDATE accounts SET balance = balance + ? WHERE id = ?", 100, 2)
})

db.isClosed()   // false until db.close() is called
db.close()
```

`Db::connect(url)` juga punya bentuk satu argumen tanpa kredensial, untuk basis data yang tidak memerlukannya (SQLite, H2): `Db::connect("jdbc:sqlite:local.db")` adalah `Db::connect(url, null, null)`.

Nilai selalu **diikat**, tidak pernah ditempelkan ke SQL, jadi `WHERE name = ?` aman dengan nama apa pun dan tidak ada cara untuk tak sengaja merangkai string-nya.

- List mengisi `in (?)`: `db.query("... WHERE id IN (?)", ids)` menjadi `IN (?, ?, ?)`. List kosong tidak cocok dengan baris mana pun. List kosong untuk `not in (?)`, dan List di tempat lain mana pun, adalah kesalahan.
- Konstanta enum ditulis dengan namanya, sebagaimana `queryAs` membacanya kembali.

Transaksi di-commit ketika bloknya selesai, dan di-rollback ketika melempar exception, yang lalu dilempar ulang. Hasilnya adalah yang dikembalikan bloknya: `val id = db.transaction { t -> t.insert("...") }`. Blok yang mengembalikan `Result.Err` juga di-rollback, dan panggilannya mengembalikan `Err` itu. Tidak ada pasangan `begin`/`commit` yang bisa terlupa: bila kode di antara pasangan manual melempar exception, koneksinya tertinggal dengan transaksi terbuka, dan pernyataan berikutnya yang tidak terkait ikut masuk ke dalamnya.

Sebuah baris adalah `Map` dari label kolom ke nilai, menurut urutan pemilihannya. Yang dipakai adalah labelnya, jadi `SELECT x AS y` menghasilkan `y`. Dua kolom dengan label yang sama ditolak alih-alih diam-diam kehilangan satu; beri alias salah satunya dengan `AS`. Kolom ditemukan menurut nama tanpa membedakan huruf besar dan kecil: H2 melaporkan `ID` untuk `select id`, dan `row["id"]` tetap membacanya.

<!-- en: dfe5e761c4 -->
### Baris sebagai record

`queryAs` membaca setiap baris ke dalam record, dan `queryOneAs` membaca yang pertama atau mengembalikan null:

```onion
record User(id: Long, name: String, age: Int?, createdAt: java.time.LocalDate)

val users: List[User] = db.queryAs(User::class, "SELECT * FROM users")
val one: User?        = db.queryOneAs(User::class, "SELECT * FROM users WHERE id = ?", 7)
```

- Komponen membaca kolom bernama sama, dengan mengabaikan besar-kecil huruf dan `_`: `createdAt` membaca `created_at`. Kolom lain diabaikan.
- Komponen tanpa kolom memakai nilai bawaannya: `tags: List[String] = []`.
- Yang berikut adalah kesalahan, dan kesalahannya menyebut kolom serta komponennya: kolomnya tidak ada dan nilai bawaan juga tidak ada, NULL untuk komponen yang bukan `T?`, dan nilai yang tidak muat di tipenya (3000000000 untuk `Int`).
- Komponen boleh berupa angka, `String`, `Boolean` (0 dan 1 juga berlaku, untuk SQLite), enum yang dibaca menurut nama, `LocalDate`, `LocalDateTime`, `Instant`, atau tipe milik driver sendiri.

<!-- en: 406eb23575 -->
### Pool koneksi

Sebuah `Conn` milik satu thread. Untuk server, atau kode apa pun di beberapa thread, pakailah pool:

```onion
val db = Db::pool("jdbc:postgresql://localhost/app", "user", "secret", 20)   // at most 20 connections

db.query("SELECT * FROM users")                    // borrows a connection for this call
db.transaction { conn -> conn.update("...") }      // one connection for the whole body
val n = db.withConnection { conn -> conn.queryValue("SELECT 1") }
db.close()
```

- Di dalam blok `transaction` atau `withConnection`, pakailah koneksi yang diberikan. Panggilan pada pool di sana mengambil koneksi kedua, di luar transaksi.
- Bila semua koneksi terus terpakai selama 30 detik, panggilannya gagal.
- Tanpa ukuran, `Db::pool(url)` dan `Db::pool(url, user, password)` menampung paling banyak 10.

<!-- en: 87d5b6dded -->
### Migrasi skema

Migrasi adalah kelas yang mewarisi `Migration`. Proyek menyimpan satu migrasi di setiap berkas `db/migrate`, dan [`onion db:migrate`](../tools/project-cli.md#onion-generate-migration-onion-db) menjalankannya. [Panduan basis data](../guide/database.md#change-the-schema) memulainya dari awal.

```onion
class CreateOrders extends Migration {
public:
  override def change(): void {
    createTable("orders") { t ->
      t.string("code", limit = 20, nullable = false, unique = true)
      t.decimal("total", precision = 12, scale = 2, default = 0)
      t.references("user", foreignKey = true)
      t.timestamps()
    }
    addIndex("orders", ["user_id", "created_at"])
  }
}
```

`createTable` menambahkan sendiri kolom kunci `id`. `createTableWithoutId` tidak.

| Di dalam blok `createTable` | Kolom |
|---|---|
| `string` (`limit`, bawaannya 255), `text` | teks |
| `integer`, `bigint`, `float`, `decimal` (`precision`, `scale`) | angka |
| `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` | tipe milik basis data itu sendiri untuknya |
| `column(name, "tsvector")` | tipe yang ditulis seperti ejaan basis datanya |
| `references("user")` | `user_id` dan indeks padanya; `foreignKey = true` memeriksa bahwa penggunanya ada |
| `timestamps()` | `created_at` dan `updated_at`, diisi ketika barisnya disisipkan |
| `index(["a", "b"])` | indeks, bukan kolom |
| `foreignKey("boss_id", "users")` | kunci asing untuk kolom di atasnya |
| `primaryKey(["a", "b"])` | kunci tabel yang dibuat dengan `createTableWithoutId` |

- Setiap kolom menerima `nullable = false`. Sebagian besar menerima `default = ...`; `sql("...")` sebagai nilai bawaan adalah SQL.
- `string`, `integer`, `bigint`, `uuid`, dan `column` menerima `unique = true`.

| Di dalam `change` | Rollback |
|---|---|
| `createTable`, `createTableWithoutId` | menghapus tabelnya |
| `renameTable`, `renameColumn` | mengembalikan nama lamanya |
| `addColumn(table, name, type, ...)`, `addTimestamps(table)` | menghapus kolomnya |
| `addIndex(table, columns)`, `addReference(table, name)`, `addForeignKey(table, toTable)` | menghapusnya |
| `removeIndex`, `removeReference`, `removeForeignKey` | menambahkannya lagi, dengan opsi yang diberikan |
| `removeColumn(table, name, type, ...)`, `dropTable(table) { t -> ... }` | membuatnya lagi, tanpa datanya |
| `changeColumnNull(table, name, nullable)`, `changeColumnDefault(table, name, from, to)` | memasang yang lama |
| `reversible { dir -> dir.up { ... }; dir.down { ... } }` | menjalankan `down` |
| `removeColumn(table, name)`, `dropTable(table)`, `changeColumn`, `execute(sql)`, `db()` | adalah kesalahan, sebelum apa pun berubah |

Untuk baris terakhir itu, tulislah `up` dan `down` sebagai ganti `change`, atau pakailah `reversible`. `db()` adalah koneksinya, untuk membaca atau mengubah baris.

- **Setiap migrasi adalah satu transaksi.** Bila gagal, PostgreSQL dan SQLite membatalkan semuanya. MySQL, MariaDB, dan H2 tidak bisa membatalkan perubahan skema: di sana, simpan satu perubahan per migrasi.
- **Pernyataan yang menolak transaksi**, misalnya `CREATE INDEX CONCURRENTLY` milik PostgreSQL, ditaruh di migrasi tersendiri dengan `override def transactional(): Boolean = false`.
- **Tabel `schema_migrations`** memuat versi yang sudah dijalankan. Migrasi yang lebih lama dari yang terakhir, yang datang bersama cabang yang digabungkan, tetap dijalankan.
- **SQLite tidak bisa mengubah kolom** atau menambahkan kunci asing ke tabel yang sudah ada. Di sana `changeColumn`, `changeColumnNull`, `changeColumnDefault`, dan `addForeignKey` adalah kesalahan. MySQL tidak punya `changeColumnNull`: pakailah `changeColumn`.

Program menjalankan migrasi yang ikut di-build bersamanya, atau yang dipegangnya sendiri:

```onion
db.migrate()                                                    // the project's, on a Conn or a Pool
db.migrate(["20261223093000_create_orders": new CreateOrders()])

val migrations = new Migrations(conn)                           // or new Migrations(conn, [...])
migrations.onProgress { line -> Log::info(line) }
migrations.migrate()                                            // the names of what ran
migrations.rollback(2)
migrations.redo()
migrations.migrateTo("20261223093000")
migrations.status()                                             // up(), version() and name() of each
```

<!-- en: 5283c1715b -->
### Skema dan data awal

`db/schema.on` memuat kelas `DbSchema`, yang mewarisi `Schema`. `onion db:migrate`, `db:rollback`, dan `db:migrate:redo` menulisnya dari tabel-tabel basis data. `db/seeds.on` memuat kelas `DbSeeds` Anda, yang mewarisi `Seeds`.

```onion
db.loadSchema()                            // the tables of db/schema.on, on a Conn or a Pool
db.migrate()                               // only what is newer than the schema
db.seed()                                  // db/seeds.on

new Migrations(conn).schema()              // the source of db/schema.on, from the tables now
```

- **`loadSchema` menginginkan basis data kosong.** Fungsi ini tidak pernah menghapus tabel.
- **Data awal adalah satu transaksi.** Di dalam `run`, `db()` adalah koneksinya dan `insertOnce(table, key, others)` menambahkan baris kecuali sudah ada yang berisi kolom-kolom `key`.
- **Isi skemanya:** tabel, kolom, kunci, kunci asing, dan indeks, termasuk yang memakai syarat atau ekspresi. View, trigger, check, kolom terhitung, serta enum dan ekstensi PostgreSQL tidak disertakan. Proyek yang membutuhkannya menjalankan migrasinya: `onion db:migrate --no-dump`.
- **Muatlah ke jenis basis data asalnya.** Tipe yang tidak punya nama di Onion ditulis seperti ejaan basis data itu.

<!-- en: d4f8d0d53b -->
### Satu tipe untuk keduanya

`Db.Session` adalah antarmuka bagi `Conn` maupun `Pool`: terimalah `Db.Session` di kelas yang hanya menjalankan pernyataan, dan pengujian bisa memberikan satu koneksi saja.

---

<!-- en: 089c53ed06 -->
## Regex

Utilitas ekspresi reguler.

<!-- en: 7d6132c571 -->
### Pencocokan

```
Regex::matches(input, pattern): Boolean   // Entire string matches
Regex::find(input, pattern): Boolean      // Pattern found anywhere
```

<!-- en: f854518a7e -->
### Pengambilan

```
Regex::findAll(input, pattern): List[String]
Regex::findFirst(input, pattern): String
Regex::groups(input, pattern): List[String]   // First match groups
Regex::groupsAll(input, pattern): List[List[String]]  // All matches groups
```

<!-- en: c784f67561 -->
### Penggantian

```
Regex::replace(input, pattern, replacement): String
Regex::replaceFirst(input, pattern, replacement): String
```

`replacement` mengikuti sintaks penggantian `java.util.regex.Matcher`, bukan teks biasa: `$1`, `$2`, ... menyisipkan grup tangkapan, dan `$` harfiah harus sampai ke Java sebagai `\$`. Di literal string Onion, garis miring terbalik itu sendiri perlu di-escape, jadi tulislah `\\$`. (`"\$"` saja adalah kesalahan kompilasi: `\$` bukan escape yang didukung.)

```
Regex::replace("2024-05", "(\\d+)-(\\d+)", "$2/$1")   // "05/2024"
Regex::replace("a.b", ".", "\\$")                      // "$$$"  -- literal dollar signs
```

Sebuah fungsi menghitung setiap pengganti. Fungsi itu menerima grup hasil pencocokan, dengan indeks 0 sebagai seluruh kecocokan, dan hasilnya disisipkan apa adanya:

```
Regex::replace("a1b22", re"\d+") { g -> "<" + g[0].length() + ">" }        // "a<1>b<2>"
Regex::replace("x **b** y", re"\*\*(.+?)\*\*") { g -> "<b>" + g[1] + "</b>" }   // "x <b>b</b> y"
```

<!-- en: 202d2c88b3 -->
### Pemisahan

```
Regex::split(input, pattern): List[String]   // trailing empty fields are kept: ("x;y;;", ";") is 4 fields
Regex::split(input, pattern, limit): List[String]
```

<!-- en: d4c4cdd840 -->
### Utilitas

```
Regex::quote(literal): String    // Escape special characters
Regex::isValid(pattern): Boolean
```

<!-- en: 6ace1c672b -->
### Panggilan pada string

`Regex` tidak menambahkan metode ke string: tulislah `Regex::findAll(s, p)`, bukan `s.findAll(p)`. `String` milik Java punya empat metode yang namanya sama dengan fungsi di sini, dan keduanya berbeda:

| Panggilan pada nilai | Yang dilakukannya | Bentuk `Regex::` |
|---|---|---|
| `s.replace(a, b)` | menganggap `a` sebagai teks biasa | menganggap `a` sebagai regex |
| `s.split(p)` | menghasilkan `String[]`, membuang bidang kosong di akhir | menghasilkan `List`, mempertahankannya |
| `s.matches(p)`, `s.replaceFirst(p, r)` | melempar `NullPointerException` bila `s` berasal dari Java dan bernilai `null` | menghasilkan `false` dan `""` |

```
"a1b22c333".replace("\\d+", "-")          // "a1b22c333": there is no text \d+ in it
Regex::replace("a1b22c333", "\\d+", "-")  // "a-b-c-"
```

<!-- en: 46cc5f0e26 -->
### Kecocokan utuh

```
Regex::matchGroups(input, pattern): List[String]
```

Grup-grupnya bila **seluruh** `input` cocok, selain itu `null`. Indeks 0 adalah grup 1, dan grup yang tidak ikut dalam kecocokan adalah `""`. Pola `case re"..." (a, b) =>` memakainya.

```
Regex::captureGroup(input, pattern, group): String?
```

Teks satu grup, atau `null`. Yang pertama bernomor 1. Hasilnya `null` bila masukannya tidak cocok, dan juga bila bagian pola itu tidak hadir, jadi tidak hadir berbeda dengan kosong. Komponen `T?` dari `record ... from re"..."` memakainya.

<!-- en: d0e52ee92d -->
### Overload dengan literal Pattern

Literal `re"..."` adalah `java.util.regex.Pattern`. Setiap metode di atas menerimanya sebagai ganti teksnya:

```
Regex::matches(input, pattern: Pattern): Boolean
Regex::find(input, pattern: Pattern): Boolean
Regex::findAll(input, pattern: Pattern): List[String]
Regex::findFirst(input, pattern: Pattern): String
Regex::groups(input, pattern: Pattern): List[String]
Regex::groupsAll(input, pattern: Pattern): List[List[String]]
Regex::replace(input, pattern: Pattern, replacement): String
Regex::replaceFirst(input, pattern: Pattern, replacement): String
Regex::split(input, pattern: Pattern): List[String]
Regex::split(input, pattern: Pattern, limit): List[String]
```

```
val p = re"[\w.]+@[\w.]+";
val emails: List[String] = Regex::findAll("alice@example.com", p);
```

<!-- en: a7547721c6 -->
### Contoh

```
val text: String = "Email: alice@example.com, bob@test.org";
val emails: List[String] = Regex::findAll(text, "[\\w.]+@[\\w.]+");
// ["alice@example.com", "bob@test.org"]

val masked: String = Regex::replace(text, "@[\\w.]+", "@***");
// "Email: alice@***, bob@***"

if (Regex::matches("hello123", "[a-z]+\\d+")) {
  IO::println("Pattern matched!");
}
```

---

<!-- en: 909e920b00 -->
## Metode Map

Metode yang dimiliki `Map` di luar milik `java.util.Map` sendiri, dan dua metode `List` yang membangun map. Semuanya ditulis dalam Onion, di prelude, dan tidak memerlukan import. Penerimanya tidak boleh `null`. Metode ini menggantikan kelas `onion.Maps`: lihat [Migrasi ke 1.0](../migration/pre-1.0.md).

<!-- en: 325e0125f8 -->
### Pembuatan

```onion
val m: Map[String, Int] = ["a": 1, "b": 2]   // a LinkedHashMap: insertion order, mutable
val empty: Map[String, Int] = [:]            // empty, mutable
```

<!-- en: 0877de1944 -->
### Akses

| Panggilan | Hasil |
|------|--------|
| `m.getOrElse("x") { compute() }` | nilai pada kunci itu; bloknya berjalan hanya bila kuncinya tidak ada |
| `m.getOrPut("x") { make() }` | nilai pada kunci itu; bila tidak ada, bloknya berjalan dan hasilnya disimpan. Bloknya boleh memakai map itu sendiri, seperti pada memo rekursif |
| `m.keys()` | kunci-kuncinya sebagai `List`, berurutan; salinan sesaat yang terpisah dari map |
| `m.toList()` | entri-entrinya sebagai `List[Map.Entry[K, V]]`, berurutan |
| `m.getOrDefault("x", 0)` | metode milik `java.util.Map` sendiri |
| `m.values()` | metode milik `java.util.Map` sendiri: tampilan hidup atas map, bukan salinan sesaat |

<!-- en: 0dba842083 -->
### Transformasi

Map hasilnya mempertahankan urutan iterasi penerimanya.

```onion
m.mapValues((v: Int) -> v * 2)                 // same keys, new values; mutable
m.mapKeys((k: String) -> k.toUpperCase())      // new keys; mutable. Equal new keys: the later entry wins
m.filter((k: String, v: Int) -> v > 0)         // the accepted entries; mutable
m.filterKeys((k: String) -> k.startsWith("a")) // by key; mutable
m.filterValues((v: Int) -> v > 0)              // by value; mutable
m.invert()                                     // keys and values swapped; mutable
m.sortedByKey()                                // in the order of the keys; mutable
m.mapMap((e) -> new AbstractMap.SimpleEntry[Int, String](e.getValue(), e.getKey()))   // a new Map of what f makes of each entry; mutable
m.map((k: String, v: Int) -> k + "=" + v)      // one value per entry, as a mutable List
m.toList((k: String, v: Int) -> k + "=" + v)   // the same as map
m.forEach((k: String, v: Int) -> println(k))   // java.util.Map's own method
```

Lambda di akhir tidak memerlukan tipe parameter: `m.map { k, v -> k + "=" + v }`.

<!-- en: dd34263ba5 -->
### Kueri

```onion
m.count((k: String, v: Int) -> v > 0)          // how many entries are accepted
m.anyEntry((k: String, v: Int) -> v < 0)       // true if at least one is accepted
m.allEntries((k: String, v: Int) -> v >= 0)    // true if every one is accepted (true when empty)
m.any((k: String, v: Int) -> v < 0)            // `any`, `all` and `none`, as on a list
m.all((k: String, v: Int) -> v >= 0)
m.none((k: String, v: Int) -> v < 0)
m.contains("a")                                // true if the map has the key; also `"a" in m`
```

<!-- en: a02ae82f24 -->
### Membangun dari daftar

```onion
xs.groupBy((x: Item) -> x.category())   // Map[K, List[Item]]; the map and its lists are mutable
xs.countBy((x: Item) -> x.category())   // Map[K, Int] of frequencies; mutable
xs.addFirst(item)                       // these four change xs itself
xs.addLast(item)
xs.removeFirst()                        // gives the element; NoSuchElementException when xs is empty
xs.removeLast()
xs.getOrNull(9)                         // null outside the list, where xs[9] throws
foreach i in xs.indices() { ... }       // the positions, 0..<xs.size
xs.lastIndex()                          // the last position; -1 for an empty list
```

Kunci muncul menurut urutan pertama kali terlihat. Keduanya juga bekerja pada array.

<!-- en: 52e528e4fd -->
### Penggabungan

Masing-masing mengembalikan map baru yang bisa diubah dan membiarkan penerimanya.

```onion
m.merge(other)                                 // other's value wins for a key in both
m + other                                      // the same; also m.plus(other), and m += other for a var
m.mergeWith(other, (x: Int, y: Int) -> x + y)  // a key in both gets combine(m's, other's)
m.maxBy((k: String, v: Int) -> v)              // the entry with the greatest value; null for an empty map
m.minBy((k: String, v: Int) -> v)              // the entry with the smallest
m.sumBy((k: String, v: Int) -> v)              // the sum over the entries
m.sortedBy((k: String, v: Int) -> -v)          // a copy in that order; mutable
m.update("a", (v: Int) -> v + 1)               // one value replaced; a plain copy when the key is absent
```

`m.merge(key, value, f)` dengan tiga argumen adalah metode milik `java.util.Map` sendiri, yang mengubah `m`.

---

<!-- en: a59d3c15c1 -->
## Metode Set

Metode yang dimiliki `Set` di luar milik `java.util.Set` sendiri. Semuanya ditulis dalam Onion, di prelude, dan tidak memerlukan import. Penerimanya tidak boleh `null`. Metode ini menggantikan kelas `onion.Sets`: lihat [Migrasi ke 1.0](../migration/pre-1.0.md).

<!-- en: 6b62b8521f -->
### Pembuatan

```onion
val a = Set::of(1, 2, 3)               // unmodifiable (java.util.Set)
val b = new HashSet[Int]()             // empty, mutable
val c = [1, 1, 2, 3].toSet()           // distinct, first-seen order, mutable
a.toList()                             // back to a List: mutable, iteration order
```

<!-- en: e01a39acf5 -->
### Aljabar himpunan

Himpunan hasilnya mempertahankan urutan iterasi penerimanya.

| Panggilan | Hasil |
|------|--------|
| `a.union(b)`, `a + b`, `a.plus(b)` | setiap elemen dari salah satu himpunan; bisa diubah |
| `a.intersection(b)` | elemen yang ada di keduanya; bisa diubah |
| `a.difference(b)`, `a - b`, `a.minus(b)` | elemen `a` yang tidak ada di `b`; bisa diubah |
| `a.symmetricDifference(b)` | elemen yang ada di tepat satu dari keduanya; bisa diubah |
| `a.isSubsetOf(b)` | `true` bila setiap elemen `a` ada di `b` |
| `a.isSupersetOf(b)` | `true` bila setiap elemen `b` ada di `a` |
| `a.isDisjoint(b)` | `true` bila keduanya tidak punya elemen yang sama |
| `a.containsAll(b)` | metode milik `java.util.Set` sendiri; melempar `NullPointerException` untuk argumen `null` |

<!-- en: ba79cbbc59 -->
### Operasi fungsional

```onion
a.map((x: Int) -> x * 2)               // Set of the distinct results; mutable
a.filter((x: Int) -> x > 1)            // Set of the accepted elements; mutable
a.count((x: Int) -> x > 1)             // how many elements are accepted
a.any((x: Int) -> x > 2)               // true if at least one is accepted
a.all((x: Int) -> x > 0)               // true if every one is accepted (true when empty)
a.find((x: Int) -> x > 2)              // the first accepted element, or null
a.forEach((x: Int) -> println(x))      // java.lang.Iterable's own method
```

`map` dan `filter` mengumpulkan ke `LinkedHashSet`, jadi hasilnya mempertahankan urutan elemen pertama kali dihasilkan.

---

<!-- en: 24a9b9c84c -->
## Langkah Berikutnya

- [Spesifikasi bahasa](specification.md) - Spesifikasi formal bahasanya
- [Arsitektur Kompilator](compiler-architecture.md) - Bagian dalam kompilator
- [Interoperabilitas Java](../guide/java-interop.md) - Memakai pustaka Java
