<!-- en: 2b9b93955e -->
# Spesifikasi Bahasa

Halaman ini merangkum sintaks dan semantik Onion seperti yang diimplementasikan kompilator saat ini. Untuk sintaks, acuan resminya adalah parser, `OnionFastParser.on`.

<!-- en: fe2f18f744 -->
## Struktur Leksikal

<!-- en: aacfefb60c -->
### Kata Kunci

```
abstract     and          as           break        case         catch
class        const        continue     def          do           else
enum         extends      extension    false        final        finally
for          foreach      forward      goto         if           import
instance     interface    internal     is           module       new
null         or           override     private      protected    public
record       return       sealed       self         static       super
synchronized this         throw        throws       trait        true
try          type         val          var          volatile     while
yield
```

Kata kunci dapat dipakai sebagai pengenal dengan mengapitnya dengan backtick: `` `class` ``.

Dua kelompok tidak memerlukan backtick di tempat yang tidak memungkinkannya menjadi kata kunci:

- `type`, `record`, `instance`, dan `forward` adalah nama kecuali diikuti sebuah deklarasi: `val type = 1`, `record Token(type: Kind)`, `foreach record in rows { }`.
- Kata kunci apa pun selain `class`, `this`, `super`, dan `new` adalah nama setelah `.`, `?.`, atau `::`, dan setelah `def` yang punya tanda tangan: `p.or(q)`, `token.type()`, `Thread::yield()`, `def is(kind: Kind): Boolean`.

`self` dicadangkan tetapi sudah ditiadakan: itu kesalahan E0117. Tulis `this` untuk instans saat ini.

<!-- en: aac8b38130 -->
### Pengenal

- Diawali huruf atau garis bawah, diikuti huruf, angka, garis bawah
- Membedakan huruf besar dan kecil

<!-- en: 4149cd9a83 -->
### Literal

**Literal bilangan bulat** (garis bawah boleh mengelompokkan digit di semua literal angka):
- Desimal: `42`, `1_000_000`
- Heksadesimal: `0xFF`, `0xFF_FF`
- Biner: `0b1010`, `0b1010_1010`
- Oktal: `077`

Akhiran menentukan tipe: `B` (Byte), `S` (Short), `L` (Long); bilangan bulat tanpa akhiran adalah `Int`.

**Titik mengambang:** `3.14`, `1.23e10`, `1_234.5`: bawaannya `Double`, `f`/`F` untuk `Float`, `D` untuk `Double` yang eksplisit.

**String:** `"text"` dengan escape yang lazim; `"""..."""` untuk banyak baris. Interpolasi menyisipkan ekspresi dengan `#{expr}` (literal string bersarang boleh ada di dalamnya). `#{expr,8}` mengisi nilai hingga 8 kolom, rata kanan; `#{expr,-8}` rata kiri. `#{expr:.2f}` memformat angka: lihat [Format](stdlib.md#format-module).

**Karakter:** `'A'`, `'\n'`. **Boolean:** `true`, `false`. **Null:** `null`.

**Literal koleksi:** `[1, 2, 3]` membuat `List`; `["a": 1, "b": 2]` membuat `Map` yang mempertahankan urutan penyisipan; `[:]` adalah map kosong.

**Rentang:** `a..b` (termasuk ujungnya) dan `a..<b` (tanpa ujungnya): dapat diiterasi dengan `foreach` tanpa membuat koleksi. Dua `Int` membentuk `onion.Range`; rentang dengan batas `Long`, `Char`, dan `LocalDate` juga dapat diiterasi, sedangkan rentang dari tipe berurutan lainnya hanya menjawab `in`: lihat [rentang nilai lain](stdlib.md#ranges-of-other-values).

<!-- en: 81438b58a8 -->
## Sistem Tipe

<!-- en: 40440dd8d8 -->
### Tipe Primitif

| Tipe | Ukuran |
|------|------|
| `Byte` / `Short` / `Int` / `Long` | bilangan bulat 8/16/32/64 bit |
| `Float` / `Double` | IEEE 754 |
| `Char` | Unicode 16 bit |
| `Boolean` | `true`/`false` |

Nama berawalan huruf besar menunjuk tipe primitif; kelas pembungkusnya tersedia sebagai `JByte`, `JInteger`, `JDouble`, dan seterusnya. Boxing ke konteks `Object`/ `Number` berlangsung otomatis.

<!-- en: 698272662e -->
### Tipe Referensi

- **Tipe kelas / antarmuka**, termasuk generik yang sudah diberi argumen: `List[String]`, `Box[T]`
- **Tipe array**: `T[]`, `T?[]` (elemen yang boleh null), multidimensi `T[][]`
- **Tipe fungsi**: `Int -> Int`, `(Int, Int) -> String`
- **Tipe yang boleh null**: `T?`, lihat di bawah
- **Tipe null** (tipe dari `null`) dan **tipe bottom** (ekspresi yang tidak kembali, seperti `return`/`throw`/`break`/`continue`)

<!-- en: 2d97681940 -->
### Tipe yang Boleh Null dan Keamanan Null

`T` tidak dapat memuat `null`; `T?` dapat. `T → T?` melebar secara implisit; `T? → T` perlu dibuka:

- `x?.member`: pemanggilan aman, hasilnya melebar menjadi tipe yang boleh null
- `xs?[i]`, `xs?[1..3]`: pengindeksan aman
- `x ?: default`: Elvis; bila nilai cadangannya tidak boleh null, tipe hasilnya juga tidak lagi boleh null
- `x!!`: menegaskan bukan null (melempar `NullPointerException` bila null)
- Smart cast: `if x != null { ... }` menyempitkan variabel lokal yang tidak dapat diubah dan parameter yang tidak pernah diberi nilai ulang; pemeriksaan `is` menyempitkan dengan cara serupa, dan `!(cond)` menukar cabang yang disempitkan
- Hal yang sama berlaku untuk jalur yang selalu memberi nilai yang sama, seperti `task.due()`: komponen record dan field `val`, mulai dari variabel lokal yang tidak dapat diubah, `this`, atau `val` statis. `a?.b() != null` menyempitkan `a` sekaligus `a.b()`
- Memberikan literal `null` ke tipe yang tidak boleh null menimbulkan peringatan (W0012)
- `Object` menerima nilai apa pun yang boleh null (ia tipe teratas, seperti `Any` di Scala)

<!-- en: 2d0155a2ca -->
### Generik

Generik berbasis penghapusan tipe dengan sintaks `[]`: `class Box[T]`, `def first[T](xs: List[T]): T`, `record Pair[A, B](first: A, second: B)`. Wildcard `?`, `? extends T`, `? super T` diterima dalam argumen tipe.

Tipe primitif boleh dipakai sebagai argumen tipe. Di dalam, tipe itu di-boxing (`Int` -> `Integer`), sehingga kode Onion dapat mengimplementasikan antarmuka generik Java seperti `Comparator[Int]` dengan parameter bertipe primitif. Kompilator menghasilkan metode jembatan yang diperlukan antara kontrak ber-boxing yang tipenya terhapus dan implementasi primitifnya.

```onion
class IntComparator conforms Comparator[Int] {
public:
  def compare(a: Int, b: Int): Int {
    return a - b
  }
}

val nums: List[Int] = [5, 1, 3]
Collections::sort(nums, new IntComparator())
```

Aturan null pada parameter tipe mengikuti Kotlin:

- `[T]` polos menerima argumen tipe yang boleh null (`Box[String?]`); di badan generik, anggota nilai bertipe `T` tidak dapat diakses langsung (E0057) sampai disempitkan dengan `?.`, `?:`, `!!`, atau pemeriksaan null
- `[T extends B]` membatasi `T` pada tipe yang tidak boleh null dan mengizinkan akses langsung; `[T extends B?]` kembali mengizinkan null dengan batas `B`
- Variabel tipe dari kelas Java adalah tipe *platform*: longgar ke dua arah

<!-- en: 0faf91adc8 -->
### Konversi Tipe

Pelebaran (`Byte → Short → Int → Long → Float → Double`, `Char → Int`) berlangsung otomatis. Penyempitan memerlukan `as`:

```onion
val i: Int = (3.14 as Int)
```

`as` juga dipakai untuk cast referensi: `(obj as JButton).getText()`. `expr is Type` menguji tipe saat program berjalan.

<!-- en: bd0612b2e9 -->
## Deklarasi

<!-- en: f56d9f4804 -->
### Variabel

```onion
val name: Type = expr     // immutable
var name: Type = expr     // mutable
val inferred = expr       // local type inference
val (a, b) = recordValue  // destructuring (records / Map.Entry / a List or array by index)
```

<!-- en: 057c4286e1 -->
### Fungsi

```onion
def name(param: Type, opt: Type = default): ReturnType { body }
def name(param: Type): ReturnType = expression      // expression body
def vararg(parts: String...): String { ... }        // varargs
def generic[T](x: T): T { ... }                     // method type params
```

Pemanggilan boleh memakai argumen bernama (`f(b = 2, a = 1)`); parameter yang dihilangkan diisi dari nilai bawaannya. Metode, konstruktor, dan record semuanya mendukung argumen bernama dan nilai bawaan. Argumen dievaluasi sesuai urutan penulisannya.

<!-- en: 1b62c73e46 -->
### Kelas

```onion
class Name [TypeParams] [(primary params)] [extends Super[(args)]] [conforms I1, I2] {
  sections
}
```

**Konstruktor primer:** parameter `val`/`var` mendeklarasikan field publik (final/dapat diubah) yang diisi otomatis, atau field dengan akses yang ditulis di depannya (`private val key: String`); parameter biasa hanya ada di konstruktor: `extends Super(args)` dan inisialisasi field instans dapat membacanya, metode tidak dapat (E0002). Badan kelas opsional.

```onion
class Point(val x: Int, val y: Int)
class Dog(name: String, val breed: String) extends Animal(name)
```

**Konstruktor sekunder** dideklarasikan dengan `def this` dan mendelegasikan ke konstruktor lain di kelas itu dengan `: this(...)`. Pada kelas yang punya konstruktor primer (daftar parameter, atau argumen pada `extends`, atau keduanya), setiap konstruktor sekunder harus mendelegasikan kepadanya (E0087), kecuali satu `def this { ... }` tanpa parameter yang berjalan setelah inisialisasi field pada setiap pembuatan objek; hanya konstruktor primer yang memanggil konstruktor superkelas dan menyimpan field dari parameter `val`/`var`. Kelas tanpa konstruktor primer boleh mendeklarasikan konstruktor `def this` yang secara implisit memanggil konstruktor tanpa argumen milik superkelas.

```onion
def this(params) : this(args) { body }   // delegate to a sibling constructor
def this(params) { body }                // only in a class with no primary
def this(params) throws E1, E2 { body }  // `throws` as on a method, after any `: this(args)`
```

Anggota bersifat privat secara bawaan; bagian `public:` / `protected:` / `private:` menentukan aksesnya. Anggota `internal` tidak mengikuti akses bagiannya: ia hanya terlihat di modulnya sendiri dan bersifat package-private di JVM, begitu pula tipe `internal`. Anggota atau kelas Java tanpa pengubah akses juga hanya dapat dipakai dari modul yang bernama sama dengan paketnya. `static def` mendeklarasikan metode statis; `static val` konstanta. Inisialisasi field berjalan menurut urutan deklarasi, setelah konstruktor primer menyimpan parameternya, dan hanya di konstruktor primer. Baik `this` maupun field tidak dapat dibaca di dalam argumen `: this(...)` atau `extends B(...)` (E0090); siklus delegasi ditolak (E0088); record dan enum tidak dapat mendeklarasikan konstruktor lain (E0089). Record boleh mendeklarasikan satu `def this { ... }` tanpa parameter dan tanpa `return`: ia berjalan di konstruktor kanonis, pada komponen-komponennya, sebelum disimpan.

<!-- en: 4afc9a3101 -->
### Antarmuka

```onion
interface Greeter {
  def name(): String                                  // abstract
  def greet(): String { return "Hello, " + this.name() }  // default method
  def shout(): String = "HEY " + this.name()          // expression body
  static def polite(name: String): String = "Dear " + name  // Greeter::polite("Ann")
}
```

Metode yang punya badan dikompilasi menjadi metode default JVM. `sealed interface` membatasi implementasi pada unit kompilasi dan mengaktifkan pemeriksaan kelengkapan di `match`. Berkas class mencantumkan subtipenya, seperti pada Java. Karena itu `match` di modul lain juga diperiksa, dan kelas atau lambda di sana tidak dapat mengimplementasikan antarmuka itu (E0018).

<!-- en: 61a9ad3897 -->
### Tipe Anotasi

```onion
annotation Route(path: String, method: String = "GET") on METHOD, TYPE retention RUNTIME
```

Ini mendeklarasikan tipe anotasi untuk dipakai kode Java dan refleksi.

- Komponennya berupa tipe primitif, `String`, `Class`, enum, anotasi lain, atau array satu dimensi dari tipe-tipe itu.
- Nilai bawaan berupa literal, atau daftar literal untuk array.
- `on` mencantumkan nama-nama `java.lang.annotation.ElementType`. Hilangkan untuk mengizinkan semua deklarasi.
- `retention` berisi `SOURCE`, `CLASS`, atau `RUNTIME` (bawaan).

Selain itu E0120. Kode Onion belum dapat menulis anotasi seperti itu pada deklarasinya sendiri.

<!-- en: df3af3af3e -->
### Tipe Bersarang

Badan kelas, record, atau enum boleh mendeklarasikan tipe `class`, `record`, `interface`, dan `enum`, di bagian akses mana pun. Badan antarmuka atau trait juga boleh; tipe bersarangnya publik:

```onion
class Parser {
public:
  record Result(n: Int)
  static def run(): Result = new Result(1)
}
val r: Parser.Result = Parser::run()
```

Tipe bersarang bersifat statis: ia tidak menyimpan instans induknya dan tidak melihat parameter tipenya. Di dalam induk (dan di dalam tipe yang bersarang di dalamnya), nama sederhananya dicari lebih dulu; di luar, namanya `Host.Name`. Ia dikompilasi menjadi kelas anggota `Host$Name`. Tipe bersarang yang ditulis di bagian `private:`, atau sebelum bagian pertama, hanya dapat disebut di dalam tipe terluar yang melingkupinya (E0015). Kasus-kasus enum `case` yang bersarang berada di induk yang sama dengan enumnya.

<!-- en: 646182625b -->
### Record

```onion
record Point(x: Int, y: Int)
record Pair[A, B](first: A, second: B) conforms SomeInterface
```

Komponen menjadi field private final dengan *metode* pengakses publik (`p.x()`); `equals`/`hashCode`/`toString`/`copy` dihasilkan. `copy` mendukung salinan penuh, salinan sebagian menurut posisi, dan menurut nama (`p.copy(y = 9)`). Record diurai dalam `val (a, b) = p` dan dalam pola `match`.

Record juga boleh punya badan `{ ... }` berisi metode (metode instans, factory statis, pembantu privat, dan metode operator), sama seperti kelas atau enum. Anggota sebelum bagian akses pertama bersifat privat, seperti di kelas. Metode melihat pengakses yang dihasilkan untuk komponennya:

```onion
record Fraction(num: Int, den: Int) {
public:
  static def of(n: Int, d: Int): Fraction { ... }
  def plus(o: Fraction): Fraction =            // backs the `+` operator
    Fraction::of(num() * o.den() + o.num() * den(), den() * o.den())
}
```

Badannya juga boleh mendeklarasikan field. `static val` adalah konstanta tipe record itu (`Fraction::ZERO`). Field instans diinisialisasi setelah komponen disimpan, pada setiap pembuatan, termasuk `copy`. Ia bukan komponen: `equals`, `hashCode`, `toString`, `copy`, dan pola mengabaikannya, dan field yang bernama sama dengan komponen adalah E0009.

<!-- en: 6a7068fd9d -->
#### Record berpola (`from re"..."`)

Record dapat menurunkan parser bertipe dari bentuknya dengan menambahkan literal ekspresi reguler tepat setelah daftar komponen (sebelum supertipe `conforms`, bila ada). `from` adalah kata kunci lunak, hanya dikenali bila langsung diikuti literal ekspresi reguler, sehingga tetap dapat dipakai sebagai pengenal biasa:

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"
```

Dua metode statis dihasilkan:

- `Access::parse(s: String): Access?`: pencocokan **berjangkar** pada seluruh string. Setiap grup tangkapan dikonversi ke tipe komponennya yang dideklarasikan; bila berhasil, record dikembalikan. Bila tidak cocok **atau** ada konversi yang gagal (misalnya `status` yang bukan angka), ia mengembalikan `null`, yang cocok dipadukan dengan smart cast dan operator Elvis.
- `Access::parseAll(text: String): List[Access]`: memecah `text` menjadi baris, mengurai masing-masing, membuang yang `null`, dan mengembalikan yang cocok.

Tipe komponen yang didukung adalah skalar `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, enum, nilai `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, dan `T?` dari semuanya. Jumlah grup tangkapan harus sama dengan jumlah komponen dan ekspresi regulernya harus sah: keduanya diperiksa saat kompilasi (jumlah yang tidak sama adalah **E0060**, ekspresi reguler yang salah bentuk **E0059**), dan tipe komponen yang tidak didukung adalah **E0061**.

<!-- en: ec0302bea4 -->
#### `shape`: batas bernama untuk record

Klausa `shape name = re"..."`, ditulis di badan record yang berkurung kurawal, menghasilkan metode statis yang mengembalikan `Shape[R]`: korespondensi kelas satu, yang bisa dua arah, antara teks dan record. `shape` adalah kata kunci lunak, hanya dikenali di posisi ini, sehingga tetap dapat dipakai sebagai pengenal biasa.

```onion
record Access(time: String, method: String, path: String, status: Int) {
  shape v1 = re"(\S+) (\w+) (\S+) (\d+)"
  shape v2 = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
}

val rows = Access::v1().eachLine(logText)
```

Shape juga dapat membaca dokumen terstruktur alih-alih sebuah baris, dengan menyebut format di tempat polanya:

```onion
record Person(name: String, age: Int) {
  shape doc = json
  shape cfg = yaml
}
```

Di sini nama komponen adalah kunci dokumen. Kunci yang hilang dan nilai bertipe salah adalah cacat, dan dokumen yang salah bentuk melaporkan baris tempat ia gagal. Nama format yang tidak dikenal adalah **E0076**.

Komponen shape `json`, `yaml`, atau `toml` boleh melampaui skalar: enum, nilai `java.time`, `BigDecimal`, `BigInteger`, `UUID`, atau `URI`, record atau enum `case` yang mendeklarasikan shape sejenis miliknya (dibaca lewat shape json pertamanya, atau bila tidak ada lewat yaml atau toml pertamanya), `List[T]` dan `Map[String, T]` dari tipe-tipe ini, serta `T?` dari semuanya, artinya kuncinya boleh tidak ada atau bernilai `null`. Kunci yang tidak ada mengambil nilai bawaan komponen bila punya, juga di `config`. Cacat di dalam suatu struktur membawa jalurnya (`actions[2].owner`), dan `jsonSchema()` menjelaskan dokumen yang dibaca shape `json` sebagai JSON Schema. Shape `config` atau regex tidak punya daftar, map, atau record bersarang (**E0061**, yang menyebut klausanya).

Sebuah record boleh punya **beberapa** shape, dengan format apa pun. Untuk shape regex, tipe komponen, jumlah grup (**E0060**), dan ekspresi reguler (**E0059**) diperiksa seperti pada `from`.

Yang diberikan shape tetapi tidak oleh `from`:

- **Kegagalan adalah nilai yang punya lokasi.** `parse` mengembalikan `Outcome[R]`, dan setiap cacat menyebut asalnya. Bila seluruh teks tidak cocok, `path` cacatnya kosong. `parse` milik `from` mengembalikan `null` untuk kegagalan apa pun.
- **Semua field yang salah sekaligus.** Membaca `"abc,def"` sebagai dua `Int` melaporkan dua cacat.
- **Tidak ada baris yang hilang.** `eachLine` mengembalikan satu `Outcome` per baris. `Outcome::values` memberi baris yang terbaca, dan `Outcome::defects` baris yang gagal beserta nomornya. `parseAll` membuang baris-baris itu.
- **Ia menyebut apakah bisa mencetak.** `canPrint()` bernilai `false` bila polanya tidak punya satu bentuk tulisan tunggal, misalnya dengan pemisah `\s+`.

Shape dibangun ulang pada setiap pemanggilan, jadi simpan di sebuah `val` saat membaca banyak masukan. `onion.Shapes::regex` adalah konstruksi yang sama sebagai API biasa, untuk shape atas tipe yang tidak Anda deklarasikan.

<!-- en: be44eff58f -->
#### `derive!`: menurunkan serialisasi record

`derive!(Format, ...)` setelah daftar komponen record membuat kompilator menulis metode serialisasinya. Letaknya setelah klausa `from re"..."` dan sebelum `conforms`.

```onion
record User(name: String, age: Int) derive!(Json)
record Config(host: String, port: Int, debug: Boolean) derive!(Json, Yaml)
record Point(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json, Yaml)
  conforms Printable
```

Penanda yang didukung adalah **`Json`** dan **`Yaml`**; penanda yang tidak dikenal adalah **E0063**. Untuk setiap penanda, kompilator menghasilkan dua metode statis pada record:

| Penanda | Metode yang dihasilkan | Metode yang dihasilkan |
|--------|-------------------|-------------------|
| `Json` | `R::fromJson(s: String): R?` | `R::toJson(v: R): String` |
| `Yaml` | `R::fromYaml(s: String): R?` | `R::toYaml(v: R): String` |

Metode turunan bersifat statis. Pemanggilan pada nilainya, `v.toJson()`, menjalankan `R::toJson(v)`, begitu pula `toYaml` dan `toMap`. Metode, komponen, atau ekstensi dengan nama itu didahulukan. Dalam `record P(toJson: Int, n: Int) derive!(Json)`, `p.toJson()` adalah pengakses komponen dan `P::toJson(p)` adalah serialisatornya.

`Json` juga memberi `R::fromJsonList(s: String): List[R]`, dan `Yaml` memberi `R::fromYamlList(s: String): List[R]`. Masing-masing membaca daftar di tingkat teratas. Elemen yang tidak cocok dilewati. Teks yang salah bentuk, atau tingkat teratas yang bukan daftar, menghasilkan daftar kosong.

- `fromJson` dan `fromYaml` mengembalikan `null` bila teksnya tidak dapat diurai atau suatu nilai tidak dapat dikonversi. Keduanya tidak pernah melempar exception.
- Untuk komponen NaN atau tak hingga, `toYaml` melempar `IllegalArgumentException`, karena YAML tidak dapat membacanya kembali. `toJson` menulis `null` di sana, dan `fromJson` atas hasilnya mengembalikan `null`.
- Untuk nilai berhingga, perjalanan bolak-balik memberi nilai yang sama: `fromJson(toJson(v)) == v`.

Tipe komponen yang didukung adalah skalar `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, enum, nilai `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, dan `T?` dari semuanya. Tanggal atau enum ditulis sebagai string, `BigDecimal` sebagai angka dengan semua digitnya. Komponen bertipe lain adalah **E0062**. `derive!` dapat berdampingan dengan `from re"..."` pada record yang sama; kedua fitur itu saling bebas.

<!-- en: 2869c2b6ee -->
#### Predikat kontrak: pemeriksaan spesifikasi saat kompilasi

`static def` yang mengembalikan `Boolean` dan mendeklarasikan `ensures result` adalah **predikat kontrak**. Kompilator menjalankannya selama kompilasi (setelah pemeriksaan tipe, dengan `--contracts check`, yaitu bawaannya). Predikat yang gagal adalah **kesalahan kompilasi**, bukan kesalahan saat berjalan. Di tingkat teratas, predikat yang sama adalah `def` biasa.

```onion
record Pt(x: Int, y: Int) from re"(-?\d+),(-?\d+)" {
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::parse(Pt::format(p)) == p
  static def parsesThreeFour(): Boolean
    ensures result
    = Pt::parse("3,4") == new Pt(3, 4)
}
```

**Tanpa parameter**: pernyataan konkret. Kompilator mengevaluasinya dan mensyaratkan `true`. Bila `false`, atau melempar exception, kompilasi gagal dengan **E0113**.

**Dengan parameter**: sebuah sifat. Kompilator menghasilkan sekumpulan nilai sampel untuk setiap parameter (nilai batas, negatif, dan kasus acak) lalu menjalankan predikat atasnya. Bila ada sampel yang membantahnya, kompilasi gagal dengan **E0113** dan laporan yang memuat contoh penyangkal serta `--contract-seed` / `--contract-samples` yang mereproduksinya. Parameter boleh bertipe skalar yang didukung `derive!` (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`) atau tipe record itu sendiri. Tipe parameter yang tidak dapat disampel juga E0113, tidak pernah dilewati diam-diam.

Hanya `ensures result` itu sendiri yang menandai predikat. Fungsi `Boolean` dengan pascakondisi lain, seperti `ensures result == (x > 0)`, menjelaskan fungsinya dan tidak dijalankan.

Badan blok diakhiri `return`; badan ekspresi memakai `= expr`:

```onion
record R(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json) {
public:
  static def textRoundtrip(r: R): Boolean
    ensures result
    = R::parse(R::format(r)) == r
  static def jsonRoundtrip(r: R): Boolean
    ensures result
    = R::fromJson(R::toJson(r)) == r
}
```

Sifat itu diperiksa pada setiap kompilasi. Perubahan pola yang merusak perjalanan bolak-balik membuat kompilasi gagal.

<!-- en: 2eca2ac649 -->
### Enum

```onion
enum Color { RED, GREEN, BLUE }

enum Planet(mass: Double) {
  MERCURY(3.3e23),
  EARTH(5.97e24)
public:
  def heavierThan(other: Planet): Boolean = this.mass() > other.mass()
}
```

Enum dikompilasi menjadi enum JVM: `name()`, `ordinal()`, `values()`, `valueOf(String)` berfungsi. Parameter bergaya record menjadi field final dengan pengakses. Anggota setelah daftar konstanta mendeklarasikan metode dan field; yang berada sebelum bagian akses pertama bersifat privat. `static val` diinisialisasi setelah konstanta, dan yang bertipe enum itu sendiri (`static val first: Color = Color::RED`) bukan konstanta enum: `values()` dan `match` tidak menyertakannya. Parameter boleh mendeklarasikan nilai bawaan (`enum Level(code: Int, tag: String = "")`); konstanta yang menghilangkan argumennya mendapat nilai itu (`LOW(1)`), seperti pada record. Argumen boleh bernama, seperti pada `new R(...)`: `HIGH(9, tag = "!")`. `match` atas enum diperiksa kelengkapannya bila tidak ada `case _`.

<!-- en: 58a5e1f5c5 -->
#### Tipe data aljabar (kasus `case`)

Bila kasus-kasusnya memakai kata kunci `case`, masing-masing mendeklarasikan field sendiri, sehingga `enum` menjadi jumlah dari hasil kali (ADT bergaya Scala 3) alih-alih `java.lang.Enum` yang seragam:

```onion
enum Shape {
  case Circle(radius: Double)
  case Square(side: Double)
  case Origin
public:
  def area(): Double = this match {
    case c: Circle => c.radius() * c.radius() * 3.14
    case s: Square => s.side() * s.side()
    case o: Origin => 0.0
  }
}
```

Enum bergaya `case` diterjemahkan menjadi `sealed interface` dengan satu `record` per kasus (metode di badan enum menjadi metode default antarmuka), sehingga kelengkapan (`E0042`) dan pencocokan pola `match` berlaku. Kasus hasil kali punya field bertipe dengan pengakses; kasus tunggal (`case Origin`) adalah record tanpa field yang dipakai dengan `new Origin()`. `Shape.Circle` menunjuk record yang sama dengan `Circle`. Enum seperti ini adalah hierarki sealed, bukan `java.lang.Enum`, jadi tidak punya `values()`/`valueOf()`/`ordinal()`. Mencampur parameter bersama di tingkat enum dengan kasus `case` adalah kesalahan kompilasi (E0098), begitu pula field atau `def this` di badannya (E0121).

Sebelum kasus pertamanya, enum seperti ini boleh mendeklarasikan shape JSON. Kunci `type` memuat nama kasus, dan field kasus itu berada di sampingnya:

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Closed
}

Event::doc().print(new Renamed("Plan"))      // {"type":"Renamed","title":"Plan"}
Event::doc().parse("{\"type\":\"Closed\"}")    // Ok(value=Closed())
```

- Setiap kasus mengikuti aturan record dengan shape `json`, dan juga mendapat shape itu.
- Shape `json` suatu record boleh memuat enum itu, daftarnya, atau `Event?`.
- Record yang bergabung dengan enum dari luar badannya (`conforms Event`) tidak termasuk dalam shape: `printable` bernilai `false` untuknya, dan `print` melempar exception.
- Format lain, enum generik, enum tanpa kasus, dan field bernama `type` adalah **E0122**.

<!-- en: 0506654ac7 -->
### Ekstensi

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}
```

Sebuah blok boleh mendeklarasikan parameter tipe setelah kata kuncinya; parameter itu berlaku di tipe penerima dan di setiap metode, dan disimpulkan dari penerima saat pemanggilan:

```onion
extension[T extends Comparable[T]] List[T] {
  def biggest(): T { ... }
}
```

Berkas yang dikompilasi bersama saling melihat ekstensinya. Ekstensi pustaka yang sudah dikompilasi menjangkau berkas yang mengimpor modulnya dengan wildcard, atau yang termasuk modul yang sama:

```onion
import { geo.text.* }        // every extension of module geo.text
println("a".shout())
```

- `import { geo.text.Point }` hanya membawa kelas itu.
- Berkas tanpa modul melihat ekstensi dari berkas class yang juga tanpa modul. Karena itu, test suatu proyek melihat yang ada di `src/`-nya.
- Ekstensi Anda sendiri menggantikan ekstensi pustaka dengan penerima dan parameter yang sama.
- Dua pustaka dengan ekstensi yang sama membuat pemanggilannya ambigu (E0006).

<!-- en: 36a46c4ddb -->
### Definisi Sintaks

`syntax(name)` di tingkat teratas sebuah berkas mendefinisikan makro. Polanya memberi setiap bagian sebuah tipe sintaktis, dan pemakaiannya diperiksa terhadap itu sebelum diekspansi. Aturannya ada di [Makro](../guide/macros.md).

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = { ... }
```

- Berkas lain mengimpornya dengan `import syntax { timing.seconds }` atau `import syntax { timing.* }`, setelah `import { ... }` miliknya. Pemakaian di berkas yang mendefinisikannya, atau tanpa impor, adalah E0124.
- Pemakaian yang tidak cocok dengan polanya adalah E0123, atau E0127 dengan pesan dari definisinya sendiri.
- `import syntax` mencari modul di antara berkas yang dikompilasi, di samping berkas yang mengimpor, atau di classpath.
- Templat berbentuk `x match { case k: Literal[Int] if k.value < 0 => ...; case _ => ... }` memilih cabangnya selama kompilasi. `x.text` adalah teks sumber sebuah argumen.
- Definisi yang tidak mungkin berfungsi adalah E0126. Impor yang salah atau ambigu adalah E0125.

<!-- en: 37387f7b6e -->
### Alias Tipe

```onion
type Names = List[String]
type Table[K, V] = Map[K, List[V]]
```

Alias tetap berfungsi setelah kompilasi. `import { geo.* }` membawa alias milik modul `geo`, dan `import { geo.Names }` atau `import { geo.Names as N }` membawa satu alias.

<!-- en: 4d1da67d22 -->
### Fungsi dan Nilai Tingkat Teratas dari Pustaka

`import { geo.* }` juga membawa fungsi dan nilai tingkat teratas modul `geo`. Berkas dari modul yang sama tidak memerlukan impor. Nama di berkas ini, impor statis, dan berkas yang dikompilasi bersama didahulukan daripada milik pustaka. `internal def` hanya terlihat di modulnya sendiri.

<!-- en: afb7f8ab93 -->
### Delegasi

```onion
class MyClass conforms Interface {
  forward val member: Interface
  ...
}
```

`forward` otomatis mendelegasikan metode antarmuka ke anggota itu.

<!-- en: 8e2e58b817 -->
## Pernyataan dan Ekspresi

Bentuk alur kendali adalah ekspresi: blok bernilai ekspresi terakhirnya, `if`/`match`/`try` menghasilkan nilai, perulangan bernilai `void`, dan `return`/`throw`/`break`/`continue` bertipe bottom.

<!-- en: c2177e8939 -->
### Kondisional

```onion
if cond { ... } else if cond2 { ... } else { ... }
val label = if ok { "yes" } else { "no" }
```

Penugasan di dalam kondisi berkurung diizinkan: `while (line = reader.readLine()) != null { ... }`.

<!-- en: 7dd6f0297f -->
### Perulangan

```onion
while cond { ... }
do { ... } while cond                  // body-first
for var i = 0; i < n; i += 1 { ... }
foreach x in collection { ... }        // type inferred from the collection
foreach x: Type in collection { ... }
foreach i: Int in 0..<n { ... }
foreach (k, v) in map { ... }
break / continue
```

<!-- en: cad1b9dcf4 -->
### Match (Pencocokan Pola)

```onion
expr match {
case 1 | 2 => ...                    // value cases (any expressions)
case Color::RED => ...               // enum constants (exhaustiveness-checked)
case s: String => ...                // type pattern, binds s narrowed
case Circle(r) if r > 9 => ...       // record destructuring + guard
case Rect(w, _) => ...               // _ ignores a component
case re"(\w+)@(\w+)" (u, h) => ...   // regex pattern: binds capture groups
case other => ...                    // a small-letter name binds the value
case _ => ...                        // anything else
}
```

- `match` mengikuti nilainya: `value match { ... }`. Ikatannya lebih longgar daripada semua operator, jadi `a + b match { ... }` mencocokkan `a + b`.
- `|` memisahkan alternatif. Alternatif tidak dapat mengikat nama (E0100). Satu penjaga berlaku untuk semuanya. Beri tanda kurung pada nilai yang memakai `|` sendiri: `case (A | B) =>`.
- Nama yang diawali huruf kecil mengikat nilai. Nama berawalan huruf besar, atau yang diapit backtick (`` case `limit` => ``), dibandingkan dengannya. Dalam match atas enum, nama konstanta selalu berarti konstanta itu.
- Badan suatu kasus berlanjut sampai `case` berikutnya; tidak ada fall-through.
- `match` hanya menjadi kata kunci di posisi ini, sehingga metode atau variabel tetap boleh bernama `match`.

Match atas antarmuka `sealed` dan enum diperiksa kelengkapannya (E0042) bila tidak ada `case _`; match yang lengkap dapat dipakai sebagai ekspresi.

Pola ekspresi reguler mencocokkan nilai `String` dengan literal ekspresi reguler yang **berjangkar** (seluruh nilainya harus cocok) dan mengikat grup tangkapannya sebagai variabel lokal `String`; penjaga dapat memakai grup yang terikat. Karena polanya literal, ia divalidasi saat kompilasi: ekspresi reguler yang salah bentuk adalah E0059, dan jumlah grup yang tidak sama dengan jumlah ikatan adalah E0060.

<!-- en: f67298ebfe -->
### Exception

```onion
try { ... }
catch e: IllegalArgumentException | IllegalStateException { ... }  // multi-catch
catch e: Exception { ... }
finally { ... }

try (val r = open(); val w = openOther()) { ... }   // try-with-resources
throw new IllegalStateException("message")
```

Sumber daya ditutup otomatis dengan urutan terbalik dari deklarasinya.

<!-- en: 0296fc406f -->
### Lambda dan Nilai Fungsi

```onion
val f: Int -> Int = x -> x * 2          // bare param, expression body
val g = (a: Int, b: Int) -> a + b
list.map { x -> x * 2 }                 // trailing lambda
Future::async { compute() }             // no parameters: no arrow needed
val r: Runnable = () -> println("hi")   // SAM conversion
```

<!-- en: 283770eb67 -->
### Notasi Do

```onion
do[Option] { a <- getA(); b <- getB(); yield a + b }
do[Future] { x <- fetch(); yield x.size() }
do[List]   { x <- [1, 2]; y <- ["a", "b"]; yield x + y }   // comprehension
```

`x <- e; rest` diterjemahkan menjadi `e.bind((x) -> rest)`; ikatan yang langsung diikuti `yield e2` terakhir menjadi `e.map((x) -> e2)`. Ini berfungsi dengan tipe apa pun yang punya `bind`/`map` (metode instans atau ekstensi): `Option`, `Result`, `Future`, `List` (list comprehension), dan tipe buatan pengguna. Ini juga berfungsi di tingkat teratas skrip.

<!-- en: 6ba7d2ba8f -->
### Literal Berawalan

```onion
val p    = re"\d+-\d+"                        // compiled Pattern (RAW: no \\ escaping)
val text = file"notes.txt".text()             // FileResource: text/lines/csv/csvRows/json/yaml/toml/xml/write/append
val rows = file"data.csv".csvRows()           // List of Map (header -> value), RFC 4180
val body = http"https://api.example.com".get() // HttpResource: get/getJson/post/postJson/put/delete
```

`prefix"raw"` berarti pemanggilan `prefix("raw")`, untuk **pengenal apa pun**. `re`, `file`, `http`, dan `duration` adalah fungsi `onion.Resources`, yang diimpor secara bawaan. Definisikan sebuah fungsi untuk membuat awalan Anda sendiri: `sql"SELECT ..."` memanggil `sql("SELECT ...")`. Untuk nilai yang bukan literal, panggil fungsinya: `file(path)`.

- Isinya mentah: garis miring terbalik berarti dirinya sendiri. `\"` adalah tanda kutip, dan garis miring terbaliknya tetap ada.
- Tidak boleh ada spasi antara awalan dan tanda kutip.
- Kata kunci tidak pernah menjadi awalan: `return"x"` berarti `return "x"`.
- Awalan yang tidak didefinisikan adalah kesalahan biasa: metode tidak ditemukan.

<!-- en: 398cc22331 -->
#### Membaca sumber daya lewat shape

`file"…"` punya metode baca yang tetap: `text`, `lines`, `json`, `yaml`, `toml`, `xml`, `csv`, dan `csvRows`. `http"…"` punya `get`, `getJson`, `post`, `postJson`, `put`, dan `delete`. Untuk membaca sumber daya sebagai tipe Anda sendiri, berikan sebuah shape ke `read`:

```onion
record Pt(x: Int, y: Int) {
  shape doc = json
  shape line = re"(-?\d+),(-?\d+)"
}

val one  = file"point.json".read(Pt::doc())        // Outcome[Pt]
val many = file"points.txt".eachLine(Pt::line())   // List[Outcome[Pt]]
val api  = http"https://example.com/p".read(Pt::doc())
```

Setiap cacat menyebut berkas atau URL-nya. Berkas yang tidak dapat dibaca, atau permintaan yang gagal, juga merupakan cacat, bukan exception.

<!-- en: 7887b6d6d7 -->
### Operator Pipeline

```onion
5 |> double               // double(5)
5 |> add(3)               // add(5, 3) — first-argument injection
xs.map { x -> x * 2 }
  |> println              // a newline before |> continues the pipeline
```

`e |> f(args...)` menyisipkan `e` sebagai argumen pertama; sisi kanannya boleh berupa nama fungsi saja, pemanggilan tanpa kualifikasi, atau pemanggilan metode/statis. Prioritasnya di antara penugasan dan `||`.

<!-- en: 7854909652 -->
### Operator

Prioritas (dari yang tertinggi):

1. Akses anggota / akses statis / pengindeksan: `.` `?.` `::` `[]` `?[]`
2. Akhiran: `++` `--` `!!` / cast `as`
3. Uner: `!` `-` `+` `~`
4. Perkalian: `*` `/` `%`
5. Penjumlahan: `+` `-`
6. Geser: `<<` `>>` `>>>` (`<<` pada koleksi menambahkan elemen)
7. Rentang: `..` `..<`
8. Relasional: `<` `>` `<=` `>=` `is` `in` `!in`
9. Kesamaan: `==` `!=` (nilai), `===` `!==` (referensi)
10. AND bit: `&`
11. XOR bit: `^`
12. OR bit: `|`
13. AND logika: `&&`
14. OR logika / Elvis: `||` `?:` (setingkat, dari kiri ke kanan)
15. Penugasan: `=` dan gabungan `+=` `-=` `*=` `/=` `%=` `&=` `|=` `^=` `<<=` `>>=` `>>>=`

Setiap baris mengikat lebih erat daripada baris di bawahnya: `6 | 1 & 2` adalah `6 | (1 & 2)`, bukan `(6 | 1) & 2`, dan `a || b && c` adalah `a || (b && c)`, bukan `(a || b) && c`.

`==` pada objek adalah kesamaan nilai (`equals`), dan `null` hanya sama dengan `null`; `===` membandingkan referensi. Dua angka dibandingkan menurut nilainya apa pun tipenya, juga bila salah satunya boleh null: `Long?` yang memuat `1L` sama dengan `1`. `<` `<=` `>` `>=` pada `Comparable` yang tidak boleh null (String, BigDecimal, LocalDate, kelas yang mengikuti `Comparable`) berarti `a.compareTo(b) < 0`, dan seterusnya. `x in xs` berarti `xs.contains(x)`, dan `x !in xs` berarti `!xs.contains(x)`; pada map, `contains` mencari sebuah kunci. `+` menggabungkan string bila salah satu operannya `String`.

<!-- en: 1fd3a8c68a -->
## Impor dan Modul

```onion
module my.pkg

import {
  java.util.*
  java.lang.Long as JLong;
}
```

`onion.*`, `java.lang.*`, `java.io.*`, `java.util.*` diimpor secara bawaan. Mengimpor satu kelas yang tidak dikenal adalah kesalahan kompilasi.

Bila beberapa impor menawarkan nama sederhana yang sama, yang dimaksud adalah yang pertama dari daftar ini:

1. kelas dari impor kelas tunggal (`import { geo.Server }`)
2. kelas Onion dari modul berkas itu sendiri, atau dari modul yang diimpor dengan wildcard (`import { geo.* }`)
3. impor bawaan, `onion.*` lebih dulu
4. impor wildcard lainnya

Jadi `Server` adalah `geo.Server` setelah `import { geo.* }`. Paket Java tidak menyembunyikan impor bawaan: setelah `import { java.nio.file.* }`, `Files` tetap `onion.Files`. Impor `java.nio.file.Files as JFiles` untuk memakai yang lain itu.

<!-- en: 28b757ac7b -->
## Titik Masuk

Untuk `onion`/`runScript`, titik masuknya secara berurutan adalah: kelas eksplisit yang punya metode `main`; metode `main` milik kelas teratas; selain itu, pernyataan tingkat teratas yang pertama. Pernyataan tingkat teratas, fungsi `def`, dan deklarasi `val`/ `var` membentuk skrip implisit; `args: String[]` tersedia.

<!-- en: 884d62f8fd -->
### CLI Otomatis

`main` tingkat teratas yang semua parameternya bertipe yang dapat dikonversi dari CLI (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, atau enum dari modul yang sama, dibaca menurut nama konstanta) dipanggil otomatis dengan argumen yang diurai dari baris perintah:

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void { ... }
// $ onion greet.on world --count 5 --loud
```

- Parameter tanpa nilai bawaan bersifat posisional. Yang punya nilai bawaan menjadi flag `--name`, dan yang `Boolean` menjadi sakelar.
- Nama camelCase juga berfungsi dalam kebab-case: `makeSample` menerima `--make-sample` dan `--makeSample`. Dua parameter dengan flag yang sama, seperti `parseURL` dan `parseUrl`, adalah **E0093**.
- Nilai dikonversi ke tipe yang dideklarasikan. Nilai bawaan dihitung bila flagnya tidak ada. Kesalahan mencetak baris cara pakai.
- Bila `main` mengembalikan `Int`, itulah kode keluarnya. `onion run` dan jar yang dikemas keluar dengan `1` untuk nilai apa pun selain nol.
- Semua yang ada setelah berkas skrip di baris perintah `onion` diteruskan ke skrip.

Dua bentuk lain menerima array:

```onion
def main(args: String[]): void { ... }              // raw argv, unparsed
def main(cmd: String, files: String[]): void { ... } // scalar prefix + rest collector
```

- Satu `String[]` menerima baris perintah apa adanya.
- `String[]` di akhir mengumpulkan semua argumen setelah yang wajib.
- Keduanya boleh ditulis `List[String]`, dan hasilnya berupa daftar.
- `String[]` seperti itu di tempat lain, atau dengan nilai bawaan, adalah **E0095**.

`List[T]` dari tipe apa pun yang dapat dikonversi juga boleh berada di samping flag, di dalam `main` maupun `tool`:

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void { ... }
// $ onion index.on a.md b.md --tags x --tags y
```

- Tanpa nilai bawaan, ia mengambil semua argumen posisional yang tersisa, yang mungkin tidak ada. Ia harus menjadi parameter terakhir tanpa nilai bawaan; jika tidak, hasilnya **E0095** (`main`) atau **E0081** (`tool`).
- Dengan nilai bawaan, ia menjadi flag yang boleh diulang. Nilai yang diberikan menggantikan nilai bawaan.

<!-- en: 5a3be1b8df -->
## Berkas Class

<!-- en: b146e05378 -->
### Nama Parameter dan Nilai Bawaan

Kelas yang sudah dikompilasi menyimpan nama parameternya dan nilai bawaannya. Pemanggilannya boleh menyebut nama argumen dan menghilangkan yang punya nilai bawaan:

```onion
// geo.on, compiled first
record Endpoint(host: String, port: Int = 8080)
```

```onion
// use.on, run with the class files of geo.on
println(new Endpoint("a"))                  // Endpoint(host=a, port=8080)
println(new Endpoint("a").copy(port = 9))   // Endpoint(host=a, port=9)
```

Pustakalah yang menghitung nilai bawaan itu. Nilai bawaan yang berubah berlaku tanpa mengompilasi ulang program yang memakainya.

<!-- en: 16d3742361 -->
### Atribut OnionSignature

Kelas yang sudah dikompilasi menyimpan tipe-tipenya yang boleh null. `T?` pada tipe hasil, parameter, field, atau argumen tipe tetap `T?` saat kompilasi lain membaca berkas class itu.

```onion
// Lib.on, compiled first with `onionc -d out Lib.on`
class Lib {
public:
  static def maybe(s: String): String? = if s == "" { null } else { s }
}
```

```onion
// use.on, run with `-classpath out`
println(Lib::maybe("a").length())   // E0070, as in one compilation
```

Deskriptor JVM dan atribut `Signature` JVM tidak dapat menyatakan `T?`. Karena itu kompilator menulis atribut berkas class bernama `OnionSignature`:

- **Di mana:** pada metode, konstruktor, atau field.
- **Kapan:** hanya bila tipe anggotanya memuat `?`. Anggota lain tidak mendapat atribut ini.
- **Isi:** teks tanda tangan dalam UTF-8, mengisi seluruh atribut. Tidak ada indeks constant pool di dalamnya.

Teksnya berupa versi, titik dua, lalu tipe anggotanya:

```
OnionSignature ::= Version ':' ( MethodType | Type )
Version        ::= digit+
MethodType     ::= '(' Type* ')' Type
Type           ::= '?' NonNull | NonNull
NonNull        ::= Primitive | 'V' | 'N' | ClassType | TypeVariable | ArrayType
Primitive      ::= 'Z' | 'B' | 'S' | 'C' | 'I' | 'J' | 'F' | 'D'
ClassType      ::= 'L' BinaryName ( '<' TypeArgument+ '>' )? ';'
TypeVariable   ::= '!'? 'T' Name ';'
ArrayType      ::= '[' Type
TypeArgument   ::= '*' | '+' Type | '-' Type | Type
```

| Teks | Arti |
|------|---------|
| `?` sebelum sebuah tipe | boleh null (`T?`) |
| `Z B S C I J F D` | `Boolean Byte Short Char Int Long Float Double` |
| `V`, `N` | `void`, `Nothing` |
| `Lpkg/Outer$Inner;` | sebuah kelas, menurut nama internal JVM-nya |
| `<...>` setelah nama kelas | argumen tipenya |
| `TName;` | variabel tipe; `!` di depannya berarti disempitkan menjadi bukan null |
| `[` | satu dimensi array |
| `*`, `+T`, `-T` | wildcard `?`, `? extends T`, `? super T` |

Selain `?`, `!`, dan `N`, ini adalah tata bahasa tanda tangan JVM. `?I` adalah `Int?`.

| Deklarasi | Teks atribut |
|-------------|----------------|
| `def maybe(s: String): String?` | `1:(Ljava/lang/String;)?Ljava/lang/String;` |
| `def f(xs: List[String?], n: Int): Map[String, T?]?` | `1:(Ljava/util/List<?Ljava/lang/String;>;I)?Ljava/util/Map<Ljava/lang/String;?TT;>;` |
| `var note: String?` | `1:?Ljava/lang/String;` |

Versinya `1`. Perubahan yang tidak dapat dipahami pembaca lama mendapat nomor baru.

**Aturan cadangan.** Atribut ini memberi tipe anggota hanya bila semua hal berikut terpenuhi:

1. teksnya dapat diurai dan versinya dikenal;
2. setiap kelas dan variabel tipe di dalamnya dapat ditemukan;
3. bentuk terhapusnya sama dengan deskriptor anggota itu.

Selain itu, anggota dibaca dari deskriptor dan `Signature`-nya, persis seperti pada kelas Java. Atribut yang rusak tidak pernah menggagalkan kompilasi.

Berkas class dari kompilator Onion yang lebih lama tidak punya atribut ini. Parameternya yang boleh null tetap dibaca dari anotasi parameter `onion.internal.Nullable` yang ditulis kompilator itu.

<!-- en: 7713322f88 -->
## Peringatan

`--warn off|on|error` menentukan tingkatnya; `--Wno codes` menekan peringatan tertentu. Yang penting: W0006 parameter tidak terpakai, W0012 literal null yang masuk ke tipe yang tidak boleh null.

<!-- en: 38ff31d105 -->
## Batasan Saat Ini

1. Generik dihapus tipenya: tidak ada informasi tipe saat program berjalan. Argumen tipe bersifat invarian, dan wildcard menggantikan peran variansi
2. Optimisasi pemanggilan ekor mencakup rekursi diri langsung dan rekursi timbal balik; tidak mencakup CPS umum
3. Sebagian diagnostik masih dilaporkan lebih lambat dari yang ideal di dalam pipeline

Kompilator menjaga standar "tidak crash, tidak salah kompilasi" dengan fuzzer mutasi, kumpulan contoh yang mereproduksi crash, dan test kebenaran pembuatan kode. Bila Anda tetap menemukan crash atau salah kompilasi, kirimkan contoh minimal yang mereproduksinya.

<!-- en: d521277095 -->
## Acuan Tata Bahasa

`docs/grammar.txt` memberi garis besar tata bahasanya. Parsernya adalah `src/main/onion-late/onion/compiler/parser/OnionFastParser.on`.

<!-- en: 56746b62df -->
## Langkah Berikutnya

- [Pustaka standar](stdlib.md) - Fungsi dan kelas bawaan
- [Arsitektur Kompilator](compiler-architecture.md) - Cara kerja kompilator
- [Contoh](../examples/overview.md) - Contoh kode
