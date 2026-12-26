<!-- en: a8d8d8ed39 -->
# Keamanan Null

Onion menyediakan fitur keamanan null yang terinspirasi dari Kotlin, yang membantu Anda menghindari `NullPointerException` sejak kompilasi.

<!-- en: 13e59bea01 -->
## Tipe Nullable

Secara bawaan, tipe di Onion tidak dapat menampung `null`. Untuk mengizinkan `null`, gunakan akhiran `?`:

```onion
// Non-nullable: not meant to hold null
val name: String = "Alice"
// val name: String = null  // W0012 warning — see "Null Literal Checking" below

// Nullable: can be null
val maybeName: String? = null  // OK
val anotherName: String? = "Bob"  // Also OK
```

Memberikan literal `null` ke tipe non-nullable adalah **peringatan**, bukan kesalahan, supaya `null` tetap bisa dipakai di tempat ia merupakan kode JVM biasa, seperti `val anything: Object = null`. Pertimbangannya, dan cara menjadikannya kesalahan dalam build Anda sendiri, dijelaskan di [Pemeriksaan Literal Null](#null-literal-checking-w0012).

<!-- en: c8678c83ac -->
### Kesesuaian Tipe

- `T` ke `T?` diizinkan (pelebaran)
- `T?` ke `T` **tidak** diizinkan (harus ditangani secara eksplisit)

```onion
val s: String = "hello"
val nullable: String? = s  // OK: String → String?

val maybeS: String? = "world"
// val nonNull: String = maybeS  // Compile error: String? → String
```

<!-- en: 9b752e24eb -->
## Operator Panggilan Aman (`?.`)

Operator panggilan aman memungkinkan Anda mengakses metode atau properti nilai nullable dengan aman. Jika sasarannya `null`, seluruh ekspresi mengembalikan `null` alih-alih melempar exception.

<!-- en: 71bac31eb8 -->
### Penggunaan Dasar

```onion
val s: String? = null
val upper: Object? = s?.toUpperCase()  // Returns null, no exception!

val s2: String? = "hello"
val upper2: Object? = s2?.toUpperCase()  // Returns "HELLO"
```

<!-- en: 80bcb9f4c4 -->
### Panggilan Metode dengan Argumen

```onion
val s: String? = "hello world"
val sub: Object? = s?.substring(0, 5)  // Returns "hello"

val nullS: String? = null
val nullSub: Object? = nullS?.substring(0, 5)  // Returns null
```

<!-- en: 6b8bf7b61a -->
### Panggilan Aman pada Tipe Non-Nullable

Anda juga dapat memakai `?.` pada tipe non-nullable (walaupun kurang berguna karena nilainya tidak mungkin `null`):

```onion
val s: String = "hello"
val upper: Object? = s?.toUpperCase()  // Works, returns "HELLO"
```

<!-- en: 1923018995 -->
## Digabung dengan Operator Elvis (`?:`)

Operator panggilan aman cocok dipadukan dengan operator Elvis untuk memberi nilai bawaan:

```onion
val name: String? = null

// If name is null, use "unknown"
val displayName: String = name ?: "unknown"

// Chain safe call with Elvis
val s: String? = null
val upper: String = s?.toUpperCase() ?: "DEFAULT"  // Returns "DEFAULT"

val s2: String? = "hello"
val upper2: String = s2?.toUpperCase() ?: "DEFAULT"  // Returns "HELLO"
```

<!-- en: e455a1c483 -->
### Elvis dengan Primitif Nullable

Operator Elvis juga bekerja pada tipe *primitif* nullable. Hasilnya adalah primitif yang sudah di-unboxing, jadi dapat langsung diberikan ke `Int`, `Long`, `Double`, dan sebagainya yang non-nullable:

```onion
val n: Int? = null
val v: Int = n ?: -1        // -1

val m: Int? = 42
val w: Int = m ?: -1        // 42
```

Ini cocok dengan panggilan aman ke metode yang mengembalikan primitif: panggilannya menghasilkan `Integer?` dalam bentuk boxed, dan `?:` memberikan primitif cadangan saat penerimanya `null`:

```onion
val s: String? = null
val len: Int = s?.length() ?: -1    // -1 (s is null)

val s2: String? = "hello"
val len2: Int = s2?.length() ?: -1  // 5
```

<!-- en: a7cf810943 -->
### Cadangan dengan Tipe Lain

Nilai dan cadangannya bertemu pada tipe yang sama-sama mereka miliki:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

val circles: Map[String, Circle] = [:]
val shape: Shape = circles["a"] ?: new Square(2)

val found: Option[Circle] = Option::none()
val other: Shape = found.getOrElse(new Square(2))
```

- `orElse`, `orElseGet`, `recover`, dan `recoverWith` berlaku sama, pada `Option`, `Result`, `Outcome`, atau `Future`.
- Literal kosong mengambil tipe nilainya: `m[key] ?: []` pada `Map[String, List[Int]]` adalah `List[Int]`.
- Dua tipe yang hanya sama-sama berupa `Object` adalah kesalahan: E0001 untuk `?:`, E0005 untuk metode.

<!-- en: 68d181a7ae -->
### Elvis dengan Ekspresi Kendali di Sebelah Kanan

Sisi kanan `?:` boleh berupa ekspresi apa pun, termasuk ekspresi alur kendali seperti `throw` dan `return`. Jadi `?:` adalah cara ringkas untuk segera gagal atau keluar lebih awal saat nilai tidak ada:

```onion
def firstName(s: String?): String {
  // If s is null, throw instead of producing a value
  val name: String = s ?: throw new RuntimeException("nil")
  return name
}

def lenOrDefault(s: String?, default: Int): Int {
  // If s is null, return early from the method
  val v: String = s ?: return default
  return v.length()
}
```

Di dalam perulangan, `continue` melewati nilai yang tidak ada dan `break` mengakhiri perulangan:

```onion
def total(prices: List[Int?]): Int {
  var sum = 0
  foreach p in prices {
    val price = p ?: continue
    sum += price
  }
  return sum
}
```

<!-- en: 52352b7af3 -->
## Pemeriksaan Null dengan `if`

Anda dapat memeriksa `null` dengan pernyataan `if` biasa:

```onion
val name: String? = getUserName()

if name != null {
  // Inside this block, we know name is not null
  println("Hello, " + name)
} else {
  println("Hello, guest")
}
```

<!-- en: b2942c4ee0 -->
### Kondisi yang Dinegasikan

`!(cond)` menukar cabang mana yang dipersempit, berguna untuk gaya keluar lebih awal:

```onion
def f(s: String?): String {
  if !(s != null) {
    return "nil"
  } else {
    return "n" + s.length()   // s narrowed to String here
  }
}

if !(o is String) { return "not a string" }
```

<!-- en: 6b01bf0b7b -->
### Smart Cast pada Field Nullable

Pemeriksaan null mempersempit bukan hanya variabel lokal, tetapi juga field nullable yang tidak dapat diubah (`val`). Di dalam blok `if field != null { ... }`, field `val` bertipe `T?` diperlakukan sebagai `T`, jadi Anda dapat langsung memanggil metodenya:

```onion
class Person {
  val name: String?
public:
  def this(name: String?) { this.name = name }
  def nameLength(): Int {
    if name != null {
      return name.length()   // name narrowed to String here
    } else {
      return -1
    }
  }
}

println(new Person("Alice").nameLength())  // 5
println(new Person(null).nameLength())     // -1
```

Field yang dapat diubah (`var`) **tidak** dipersempit, karena nilainya bisa berubah antara pemeriksaan dan pemakaian (E0041 jika dicoba). Salin dahulu ke `val` lokal; variabel lokal selalu dipersempit:

```onion
class Counter {
  var label: String?
public:
  def this(label: String?) { this.label = label }
  def show(): Int {
    val l = label            // snapshot into a local val
    if l != null {
      return l.length()      // l narrowed to String
    } else {
      return -1
    }
  }
}

println(new Counter("hi").show())   // 2
println(new Counter(null).show())   // -1
```

**Variabel lokal** yang dapat diubah (`var`) juga dipersempit, selama tidak diberi nilai lagi antara pemeriksaan dan pemakaian. Jadi `var` yang Anda isi sekali saja, atau hanya diisi ulang di tempat lain, tetap dipersempit di tempat yang diperlukan:

```onion
def firstNonEmpty(lines: List[String]): String {
  var found: String? = null
  foreach line: String in lines {
    if found == null && line.length() > 0 {
      found = line
    }
  }
  if found != null {
    return found            // found (a var) narrowed to String here
  }
  return "(none)"
}
```

Di dalam cabang yang diperiksa, penyempitan berlaku sampai variabel diberi nilai lagi. Pernyataan yang mungkin mengisinya ulang (`if` bersarang, perulangan) mengakhiri penyempitan untuk bagian sesudahnya:

```onion
var shortest: String? = null
foreach s: String in words {
  if shortest == null {
    shortest = s
  } else {
    if shortest.length() > s.length() { shortest = s }   // narrowed in the condition
    // shortest is String? again here: the `if` above may have reassigned it
  }
}
```

Ini juga mencakup pola perulangan baca `while (line = next()) != null { ... }`, di mana `line` dipersempit di awal isi perulangan. Pengisian ulang *setelah* pemakaian tidak membatalkan penyempitan, tetapi `var` yang ditangkap closure tetap nullable di dalam closure, karena closure bisa berjalan setelah variabelnya berubah.

<!-- en: 8944988a39 -->
### Memeriksa nilai di dalam nilai lain

Pemeriksaan juga berlaku untuk komponen record dan field `val` yang dicapai melalui nilai yang tidak dapat berubah:

```onion
record Address(city: String?)
record User(name: String, address: Address?)

def label(u: User): String {
  if u.address()?.city() != null {
    return u.address().city().toUpperCase()   // neither is null here
  }
  return "unknown"
}

println(label(new User("Ann", new Address("Oslo"))))   // OSLO
println(label(new User("Bob", null)))                  // unknown
```

- `x?.a() != null` juga menyatakan bahwa `x` bukan null.
- `is` bekerja dengan cara yang sama: setelah `if e.left() is Num`, `e.left()` adalah `Num`.
- Jalurnya dimulai dari variabel lokal yang tidak pernah diisi ulang, dari `this`, atau dari `val` tingkat atas.
- `var` di tengah jalur, atau metode yang Anda tulis, mengakhirinya, karena pembacaan kedua bisa berbeda. Simpan nilainya dalam `val` lalu periksa `val` itu.

<!-- en: 4078164b5b -->
### Di mana pemeriksaan null mempersempit

Pemeriksaan null mempersempit di mana pun alur kendali menjamin nilainya bukan null, bukan hanya di cabang `then` sebuah `if`. Semua ini mempersempit `x`:

```onion
if x != null && x.length() > 0 { ... }   // right operand of && (x is non-null there)
val ok = x == null || x.length() == 0    // right operand of || (x is non-null when the left is false)
while x != null { x.length() }           // while body (runs only when x != null)
for var i: Int = 0; x != null; i = i + 1 { x.length() }   // for body, same reason
v match { case s if s != null => s.length() ... }        // a case body, guarded by its `if`
```

Penyempitan `while`/`for` mengikuti alur, jadi perulangan pemaju penunjuk yang lazim tetap bekerja: pemakaian *sebelum* pemajuan sudah dipersempit, dan pengisian ulang menghapusnya mulai dari titik itu:

```onion
var cur: Node? = head
while cur != null {
  visit(cur.value)   // cur narrowed to Node here
  cur = cur.next     // advance; narrowing cleared past this point
}
```

Penjagaan dengan `if x == null || cond { return }` mempersempit `x` di jalur yang berlanjut, jadi setelah keluar lebih awal, `x` bukan null.

<!-- en: 80f3035ead -->
## Tipe Kembalian Panggilan Aman

Tipe kembalian panggilan aman selalu nullable (`T?`), karena bisa mengembalikan `null` saat sasarannya `null`:

```onion
val s: String? = "hello"

// toUpperCase() returns String, but s?.toUpperCase() returns String?
val upper: Object? = s?.toUpperCase()
```

Tipe kembalian primitif di-boxing (misalnya, `Int` menjadi `Integer?`):

```onion
val s: String? = "hello"
val len: Object? = s?.length()  // Returns boxed Integer (5), not primitive int
```

<!-- en: b60765a699 -->
## Contoh Lengkap

```onion
class Main {
public:
  static def main(args: String[]): void {
    // Nullable type declaration
    val maybeString: String? = null
    println("maybeString is null: " + (maybeString == null))

    val definiteString: String? = "hello"
    println("definiteString is null: " + (definiteString == null))

    // Safe call returns nullable result
    val upper: Object? = definiteString?.toUpperCase()
    if upper != null {
      println("Upper: " + upper)
    }

    // Safe call on null returns null
    val nullResult: Object? = maybeString?.toUpperCase()
    if nullResult == null {
      println("nullResult is null as expected")
    }

    // Safe call with arguments
    val sub: Object? = definiteString?.substring(0, 3)
    if sub != null {
      println("Substring: " + sub)
    }
  }
}
```

Keluaran:
```
maybeString is null: true
definiteString is null: false
Upper: HELLO
nullResult is null as expected
Substring: hel
```

<!-- en: 91bed560e6 -->
## Praktik Terbaik

1. **Utamakan tipe non-nullable** - Gunakan `T?` hanya jika `null` adalah nilai yang bermakna
2. **Gunakan `?.` untuk rangkaian** - Hindari pemeriksaan null bersarang dengan rangkaian panggilan aman
3. **Beri nilai bawaan dengan `?:`** - Gunakan operator Elvis untuk nilai bawaan yang masuk akal
4. **Periksa lebih awal** - Validasi masukan nullable di batas fungsi

<!-- en: 8795fd3e66 -->
## Perbandingan dengan Bahasa Lain

| Fitur | Onion | Kotlin | Java |
|---------|-------|--------|------|
| Tipe nullable | `T?` | `T?` | `@Nullable T` |
| Panggilan aman | `?.` | `?.` | N/A |
| Indeks aman | `?[i]` | N/A | N/A |
| Operator Elvis | `?:` | `?:` | N/A |
| Penegasan bukan null | `!!` | `!!` | N/A |

<!-- en: c277914bf8 -->
## Pemeriksaan Literal Null (W0012)

Memberikan literal `null` ke tipe non-nullable menimbulkan peringatan:

```onion
val s: String = null     // W0012: declare as String? or avoid null
val ok: String? = null   // fine
```

Peringatan ini mencakup deklarasi, penugasan, argumen, dan nilai kembalian. Naikkan menjadi kesalahan dengan `--warn error`, atau matikan dengan `--Wno null-to-non-nullable`.

API Java tidak diperiksa, karena kompilator tidak tahu apakah API itu menerima null:

- Nilai yang dikembalikan metode Java.
- Argumen `null` ke metode Java: `String::format("%s", null)` dan `Http::encodeUrl(null)` tidak menimbulkan peringatan.
- Kecuali jika parameternya adalah argumen tipe milik penerimanya sendiri: `xs.add(null)` pada `List[String]` menimbulkan peringatan, karena Anda sendiri yang memilih `String`. Jika argumen tipe itu primitif, ini kesalahan (E0000), bukan peringatan: `xs.add(null)` pada `List[Int]`, `f(null)` pada `(Int) -> T`. `Int` tidak pernah null; untuk menyimpan `null`, tulis argumen tipenya sebagai `Int?` (`List[Int?]`).

Metode yang ditulis dalam Onion menimbulkan peringatan, juga jika dikompilasi terpisah (`tests/` sebuah proyek yang memanggil `src/`, atau jar pustaka Onion).

<!-- en: db52893ae6 -->
### Mengapa peringatan dan bukan kesalahan

Nilai yang ditulis di sini sudah pasti `null` saat kompilasi, jadi pemakaian berikutnya pasti menghasilkan `NullPointerException`; kesalahan tampaknya lebih baik. Ini tetap peringatan karena `null` juga merupakan nilai yang *sah* di beberapa tempat yang dicakup pemeriksaan yang sama:

- `val anything: Object = null`, yang merupakan kode JVM biasa.
- Field atau variabel lokal yang tipenya hanya variabel tipe `T`, di mana `null` adalah satu-satunya nilai yang tersedia tanpa instans (lihat issue #283).

Menjadikannya kesalahan pernah dicoba lalu ditolak: 23 tes di 12 rangkaian gagal, hampir semuanya pemakaian sah seperti di atas, bukan NPE tersembunyi. Jika kode Anda tidak memiliki kasus seperti itu, `--warn error` memberi build Anda perilaku ketat tanpa memaksakannya pada interoperabilitas Java.

Jika Anda ingin ketat hanya di tempat yang paling penting, jauhkan `null` dari *deklarasi* non-nullable (`val s: String = null`), karena bentuk itulah yang kelak menjadi NPE mengejutkan, dan gunakan `null` hanya untuk argumen API yang dokumentasinya menyatakan menerimanya.

<!-- en: 9114c028bc -->
## `==` pada Tipe Nullable Adalah Kesetaraan Nilai yang Aman terhadap Null

`==` adalah **kesetaraan nilai** (setara dengan `java.util.Objects.equals`) bahkan jika salah satu operannya nullable. Jika keduanya null hasilnya sama, jika hanya satu yang null hasilnya tidak sama, selebihnya dibandingkan dengan `equals`. **Tidak perlu memeriksa null dahulu:**

```onion
def compute(): String? = null

class Test {
public:
  static def main(args: String[]): void {
    val a: String? = compute()
    if a == "expected" { println("match") } else { println("no match") }
  }
}
```

Keluaran:
```
no match
```

Hal yang sama berlaku saat tipenya tidak menyebut `?`. `Map` memberikan `null` untuk kunci yang tidak ada, begitu pula mungkin sebuah metode Java:

```onion
val ages: Map[String, Int] = ["ann": 30]
println(ages["bob"] == 30)        // false
println(ages["bob"] != 30)        // true
```

Gunakan `===` jika Anda memerlukan identitas referensi, bukan kesetaraan nilai.

<!-- en: 8ead6d8f65 -->
## Indeks Aman (`?[]`) dan Penegasan Bukan Null (`!!`)

`xs?[i]` mengindeks penerima nullable: null jika `xs` null, jika tidak elemennya (dilebarkan menjadi nullable). Berlaku untuk array, `List`, dan map, serta dapat dirangkai dengan `?.`:

```onion
val xs: List[String]? = loadOrNull()
val first = xs?[0]
val rest = xs?[1..]       // a slice works the same way
val len = names?[0]?.length()
```

`expr!!` menegaskan bahwa nilainya bukan null: tipe statisnya kehilangan satu tingkat nullable, dan `NullPointerException` dilempar di tempat itu jika nilainya ternyata null. Utamakan `?.`, `?:`, atau pemeriksaan null; gunakan `!!` jika Anda lebih tahu daripada sistem tipe:

```onion
val s: String? = definitelyThere()
println(s!!.length())
```

<!-- en: 79d0d76a16 -->
## Generik yang Membedakan Null

Parameter tipe berinteraksi dengan sifat nullable seperti di Kotlin.

<!-- en: 0c5f5f41e0 -->
### `[T]` polos mencakup tipe nullable

Parameter tipe yang dideklarasikan tanpa batas menerima `String` maupun `String?` sebagai argumen tipe:

```onion
class Box[T] {
  val item: T
public:
  def this(item: T) { this.item = item }
  def get(): T { return this.item }
}

val maybe: String? = null
val box = new Box[String?](maybe)   // OK: T := String?
val out: String? = box.get()
```

Karena `T` bisa diisi dengan tipe nullable, nilai bertipe `T` tidak dapat diakses langsung di dalam isi generik (E0057):

```onion
def show(): String {
  return this.item.toString()       // E0057: item may be null
}
```

Gunakan panggilan aman, operator Elvis, atau pemeriksaan null, yaitu alat yang sama seperti untuk `T?`:

```onion
def safe(): String? { return this.item?.toString() }
def fallback(): String { return (this.item ?: "fb").toString() }
def checked(): String {
  val it = this.item
  if it != null { return it.toString() } else { return "<null>" }
}
```

<!-- en: a44d492030 -->
### `[T extends B]` menjaga T tetap bukan null

Mendeklarasikan batas membatasi parameter pada tipe non-null: argumen tipe nullable ditolak, dan nilai `T` dapat diakses bebas di dalam isinya:

```onion
class Sorted[T extends Comparable] {
  val item: T
public:
  def this(item: T) { this.item = item }
  def show(): String { return this.item.toString() }  // OK
}

new Sorted[String]("ok")      // OK
new Sorted[String?](maybe)    // E0000: String? does not satisfy the bound
```

Ini juga berlaku untuk `[T extends Object]`: tidak seperti `[T]` polos, ia menolak argumen nullable.

<!-- en: 7c8dbbb534 -->
### `[T extends B?]` memiliki batas tetapi kembali mengizinkan null

```onion
class Cache[T extends Comparable?] { ... }   // accepts String and String?
```

<!-- en: 9a1ed86a39 -->
### Inferensi

Inferensi argumen tipe mengikat tipe nullable jika argumennya mengharuskan, dan menggabungkan kasus campuran:

```onion
static def first[T](a: T, b: T): T { return a }

first(maybe, "solid")   // T := String?  (String? + String merge)
```

Variabel tipe yang berasal dari kelas Java adalah parameter *platform*: tidak diketahui apakah nullable, jadi mereka menerima argumen nullable dan tetap dapat diakses langsung (sesuai perlakuan terhadap nilai Java di tempat lain).

<!-- en: ca7fb99e77 -->
### Unboxing nilai yang mungkin null (W0015)

Unboxing null ke `Int` melempar exception, jadi ada peringatan kecuali Onion sendiri yang membuat nilai itu atau koleksi tempat nilai itu dibaca:

```onion
def f(n: Int): Int = n
val made = [1, 2]
val java = Arrays::asList(new Integer[2])   // holds two nulls

f(made[0])          // no warning
f(java[0])          // W0015: Java made the list
f(["a": 1]["b"])    // W0015: a lookup that finds nothing is null
```

Selesaikan dengan nilai bawaan atau pemeriksaan:

```onion
f(java[0] ?: 0)
val n = java[0]
if n != null { f(n) }
```

- Selalu diperingatkan: pencarian yang menjawab null untuk "tidak ada apa-apa di sini" (`map[k]`, `Map.get`, `Deque.poll()`).
- Pembacaan elemen (`xs[i]`, `List.get`, `Iterator.next`, `Map.Entry.getValue`) mengikuti koleksinya. Anotasi tipe tidak mengubahnya: `val l: List[Int] = Arrays::asList(..)` tetap list buatan Java.
- Parameter, field, atau hasil metode yang dideklarasikan `List[Int]` dipercaya jika elemennya dibaca langsung darinya. Periksa list Java sebelum Anda meneruskannya.
- Pemeriksaan berlaku untuk variabel lokal. Baca field atau `var` tingkat atas ke dalam `val` dahulu.
- `xs.add(null)` pada `List[Int]` tidak dapat dikompilasi. Kode Java yang menerima list itu tetap bisa memasukkan null, dan pembacaan dari `xs` tidak memperingatkan hal itu.

<!-- en: f39894bfc6 -->
### Panggilan pustaka yang dapat mengembalikan null

Panggilan pustaka standar yang menjawab null untuk "tidak ada apa-apa di sini" memiliki tipe nullable. Memakai hasilnya tanpa pemeriksaan adalah E0070:

```onion
def agent(req: Server.Request): String = req.header("User-Agent") ?: "unknown"

def port(config: Object): Int = Json::getInt(config, "port") ?: 8080
```

| Null ketika | Panggilan |
|---|---|
| header, opsi, atau jalurnya tidak ada | `header(name)` dari permintaan atau respons server, `option(name)` milik `Args`, `Config::get` |
| kuncinya tidak ada atau berisi tipe lain | `Json::get`, `getString`, `getInt`, dan pembaca lainnya, `asObject`, `asArray` |
| teksnya tidak dapat diurai | `Json::parseOrNull`, `Yaml::parseOrNull`, `Toml::parseOrNull`, `Xml::parseOrNull` |
| tidak ada lagi yang dapat dibaca | `readLine()` milik `Net`, `receive()` dan `receiveTimeout(n)` milik channel |
| tidak ada nilai | `orNull()`, `minOrNull()`, `maxOrNull()`, serta `asString()` dan `raw()` milik `Json::value` |

`Json::parse` bertipe `Object` biasa, walaupun dokumen `null` diurai menjadi null.

<!-- en: d073f7005b -->
## Langkah Berikutnya

- [Alur Kendali](control-flow.md) - if, while, for, match
- [Fungsi](functions.md) - Definisi fungsi dan lambda
- [Variabel dan Tipe](variables-and-types.md) - Ikhtisar sistem tipe
