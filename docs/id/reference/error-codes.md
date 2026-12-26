<!-- en: 00bf233eb5 -->
# Kode Kesalahan Kompilator Onion

Onion melaporkan kesalahan kompilasi dengan kode yang tetap. Halaman ini menjelaskan kode yang paling umum dan menyarankan cara memperbaikinya.

<!-- en: 5524f9afb0 -->
## Kesalahan internal

<!-- en: 3314a98f47 -->
### `I0000` — Kesalahan internal kompilator

Sebuah exception tak terduga lolos dari salah satu fase kompilator. Ini bug di kompilator, bukan di program Anda. Perkecil sumbernya menjadi contoh minimal yang mereproduksi masalah, lalu buat laporan.

<!-- en: c0a3d9009b -->
## Kesalahan tipe

<!-- en: 2ad12e0615 -->
### `E0000` — Tipe tidak cocok

Nilai dari satu tipe dipakai di tempat yang mengharapkan tipe lain.

```onion
val x: Int = "hello"   // E0000: String where Int expected
```

Perbaikan: konversikan nilainya secara eksplisit, misalnya dengan `Integer::parseInt(s)`. Nilai yang boleh null (`T?`) yang dipakai di tempat `T` diharapkan adalah [`E0070`](#e0070--nullable-value-used-without-a-null-check).

<!-- en: 1b63cbafde -->
### `E0001` — Tipe operan tidak cocok

Operator diterapkan pada tipe yang tidak didukungnya.

```onion
val b = true + 1   // E0001
```

<!-- en: b1b5297577 -->
### `E0066` — Tipe generik mentah tidak diizinkan

Tipe generik dipakai tanpa argumen tipe. Onion melarang tipe generik mentah; tuliskan argumen tipenya secara eksplisit.

```onion
val xs: List = [1]        // E0066: raw List
val ok: List[Int] = [1]   // fixed
```

<!-- en: 1776eed498 -->
### `E0067` — return tidak ada

Metode yang mengembalikan nilai punya badan blok yang dapat selesai tanpa mengembalikan nilai. Kembalikan nilai di setiap jalur, atau pakai badan ekspresi.

```onion
class C {
public:
  static def f(): Int { 5 + 10 }   // E0067: value is never returned
}
```

Perbaikan:
- Tambahkan `return` yang eksplisit: `{ return 5 + 10 }`.
- Pakai badan ekspresi: `def f(): Int = 5 + 10`.

<!-- en: 5dbc166ad4 -->
### `E0027` — Tipe tidak dapat di-boxing

Ekspresi bertipe `void` (hasil pemanggilan metode `void`) dipakai di tempat yang memerlukan nilai, misalnya sebagai operan penggabungan string. `void` tidak punya bentuk boxed, jadi tidak ada yang bisa di-boxing.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a" + IO::println("b")   // E0027: IO::println returns void
    return 0
  }
}
```

Perbaikan: jangan pakai hasil pemanggilan `void` sebagai nilai; tulis sebagai pernyataan tersendiri.

<!-- en: 80a2a545f6 -->
### `E0028` — Diperlukan lvalue

Sisi kiri penugasan bukan lokasi yang dapat diberi nilai (variabel lokal, field, atau elemen array), misalnya hasil pemanggilan metode atau sebuah literal.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    "a".length() = 3   // E0028: the left side isn't an assignable location
    return 0
  }
}
```

Perbaikan: berikan nilainya ke variabel, field, atau elemen array.

<!-- en: 2b86ccbae6 -->
### `E0036` — Tidak dapat memberi nilai ke val

Nama yang dideklarasikan dengan `val` diberi nilai lagi (atau dinaikkan/diturunkan) setelah pemberian nilai awalnya. Itu bisa berupa variabel lokal, atau field instans yang ditulis dari luar konstruktornya.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: Int = 1
    x = 2   // E0036: x is a val, not a var
    return x
  }
}
```

Perbaikan: deklarasikan sebagai `var` bila memang perlu berubah, atau beri nilai ke field `val` instans hanya sekali, di dalam konstruktor.

<!-- en: a9e08f9a7c -->
### `E0030` — Tipe bukan generik

Argumen tipe diberikan kepada tipe yang tidak menerimanya.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String[Int] = null   // E0030: String takes no type arguments
    return 0
  }
}
```

Perbaikan: hapus argumen tipenya (`String`, bukan `String[Int]`).

<!-- en: 7506e97078 -->
### `E0031` — Jumlah argumen tipe tidak sesuai

Tipe generik dipakai dengan jumlah argumen tipe yang salah.

```onion
class Box[T] { public: def this {} }
class Test {
public:
  static def main(args: String[]): Int {
    val b = new Box[String, String]()   // E0031: Box takes 1, not 2
    return 0
  }
}
```

Ini juga muncul bila ketidaksesuaiannya ditulis di dalam anotasi tipe yang boleh null, misalnya `val b: Box[String, String]? = null`.

<!-- en: 8e26e72290 -->
### `E0032` — Argumen tipe harus berupa tipe referensi

`void` tidak dapat menjadi argumen tipe. Sintaks saat ini tidak punya cara untuk menulisnya: `new Box[void]()` dan `type T = void` adalah kesalahan sintaks, jadi Anda seharusnya tidak melihat kode ini.

<!-- en: ca4fbcf9fb -->
### `E0033` — Metode bukan generik

Pada pemanggilan, argumen tipe diberikan kepada metode yang tidak menerimanya.

```onion
class Test {
public:
  static def main(args: String[]): Int { return "abc".length[String]() }   // E0033
}
```

Perbaikan: hapus argumen tipe dari pemanggilannya (`"abc".length()`).

<!-- en: 6e26d4585f -->
### `E0034` — Jumlah argumen tipe metode tidak sesuai

Pemanggilan metode generik memberi jumlah argumen tipe eksplisit yang salah.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val l = java.util.Collections::emptyList[String, String]()   // E0034: expects 1, not 2
    return 0
  }
}
```

<!-- en: 7073727327 -->
### `E0035` — Tabrakan tanda tangan JVM setelah penghapusan tipe

Dua overload punya tipe parameter yang berbeda di Onion, tetapi sama di JVM. Generik dihapus tipenya, jadi `List[String]` dan `List[Integer]` adalah tipe yang sama di sana.

```onion
class C {
public:
  def this {}
  def f(x: java.util.List[String]): Int = 1
  def f(x: java.util.List[Integer]): Int = 2   // E0035: both erase to f(List)I
}
```

Perbaikan: beri salah satu overload jumlah parameter lain atau kelas lain, atau gabungkan keduanya menjadi satu metode.

<!-- en: 9e66fdcb0d -->
## Kesalahan pencarian nama

<!-- en: 0631ffd10c -->
### `E0002` — Variabel tidak ditemukan

Variabel lokal yang dirujuk tidak ada dalam cakupan. Bila mungkin, kompilator menyarankan nama yang mirip.

```onion
val userName = "ok"
println(usrName)   // E0002, suggests userName
```

<!-- en: 515520e2e5 -->
### `E0003` — Kelas tidak ditemukan

Sebuah nama tipe tidak dapat ditemukan. Periksa ejaan dan impornya.

```onion
val xs = new ArrayLst[String]()   // E0003, suggests ArrayList
```

Blok `extension` mendeklarasikan parameter tipenya setelah kata kunci. Argumen tipe yang tidak dideklarasikan di sana dicari sebagai rujukan tipe biasa:

```onion
extension List[T] {               // E0003: T is not declared
  def second: T = this[1]
}

extension[T] List[T] {            // OK
  def second: T = this[1]
}
```

Diagnostiknya menambahkan petunjuk yang menunjukkan kedua penulisan: `extension[T] List[T] { ... }` untuk semua `List`, dan `extension List[Int] { ... }` untuk satu instansiasi konkret.

<!-- en: 5a05a09e39 -->
### `E0004` — Field tidak ditemukan

Tidak ada field bernama itu pada tipe tujuan. Periksa ejaan dan visibilitas field-nya.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a".noSuchField   // E0004
    return 0
  }
}
```

<!-- en: 913dd27f9e -->
### `E0005` — Metode tidak ditemukan

Tidak ada metode yang cocok dengan pemanggilannya. Bila nama itu ada dengan tipe argumen lain, pesannya mencantumkan tanda tangan yang tersedia. Bila metode yang dapat dijangkau pemanggilan itu punya nama yang mirip, pesannya menyarankannya.

Bila hanya satu signature yang mungkin dimaksud, sebuah petunjuk menyebutkan argumen mana yang salah tipe, mana yang kurang, atau bahwa argumennya terlalu banyak. `E0021` melakukan hal yang sama untuk konstruktor.

<!-- en: 08969cb260 -->
### `E0006` — Metode ambigu

Dua overload sama-sama dapat diterapkan pada pemanggilan dan tidak ada yang lebih spesifik. Sering kali penyebabnya adalah tipe statis suatu argumen (misalnya `null`, atau supertipe bersama) cocok dengan beberapa tipe parameter yang tidak berkaitan.

```onion
class A {}
class B {}
class Test {
public:
  static def foo(x: A): Int = 1
  static def foo(x: B): Int = 2
  static def main(args: String[]): Int {
    foo(null)   // E0006: applicable to both foo(A) and foo(B)
    return 0
  }
}
```

Perbaikan: cast argumennya untuk menentukan overload (`foo(null as A)`), atau ganti nama atau gabungkan salah satu overload agar hanya satu kandidat yang tersisa.

<!-- en: f878bac269 -->
### `E0011` — Definisi variabel global ganda

Dua deklarasi `var`/`val` tingkat teratas bernama sama, dengan atau tanpa pengubah seperti `static`.

```onion
static var x: Int = 1
static var x: Int = 2   // E0011: x already defined
```

<!-- en: a54b867d99 -->
### `E0012` — Definisi fungsi ganda

Dua fungsi `def` tingkat teratas punya nama dan tipe parameter yang sama. Overloading dengan tipe parameter berbeda tetap diizinkan.

```onion
def foo(x: Int): Int { return x }
def foo(x: Int): Int { return x + 1 }   // E0012: foo(Int) already defined

def bar(x: Int): Int { return x }
def bar(x: String): String { return x }   // fine: different parameter types
```

<!-- en: bd86b73700 -->
### `E0013` — Metode tidak dapat diakses

Metode, konstruktor, atau metode statis `private` (atau yang visibilitasnya kurang) dipanggil dari luar kelas yang dapat melihatnya.

```onion
class C {
private:
  static def s(): Int = 1
}
def main(args: String[]): void { IO::println(C::s()) }   // E0013
```

Metode `internal` hanya dapat dipanggil di modulnya, dan metode Java tanpa pengubah akses hanya dari modul yang bernama sama dengan paketnya. Dari tempat lain, keduanya E0013.

<!-- en: 63f2415443 -->
### `E0014` — Field tidak dapat diakses

Field yang tidak publik dibaca atau ditulis dari luar kelas yang mendeklarasikannya.

```onion
class Plain {
  var value: String
public:
  def this(v: String) { value = v }
}
val p = new Plain("orig")
p.value = "changed"   // E0014: value is not public
```

<!-- en: 2aab41ba18 -->
### `E0015` — Kelas tidak dapat diakses

Sebuah anggota dipilih pada nilai yang tipe statisnya kelas `internal` yang dideklarasikan di modul lain. Akses berlaku per modul: kelas `internal` hanya terlihat di modul (awalan bertitik sebelum nama kelas) yang mendeklarasikannya.

```onion
module pkg.a
internal class Hidden {
public:
  var n: Int
  def this { n = 1 }
}
```

```onion
module pkg.b
import { pkg.a.Hidden }
class UseIt {
public:
  static def main(args: String[]): Int {
    val h: Hidden = null
    return h.n   // E0015: Hidden is internal to pkg.a
  }
}
```

Menyebut nama kelas seperti itu juga E0015 (`new Hidden()`, `val h: Hidden`), begitu pula menyebut kelas Java yang tidak publik dari paket lain.

Kode yang sama melaporkan tipe bersarang dari bagian `private:` yang disebut di luar tipe terluar yang melingkupinya:

```onion
class Outer {
private:
  record Secret(n: Int)
}
val s = new Outer.Secret(1)   // E0015: Secret is private to Outer
```

<!-- en: eee40cc424 -->
### `E0016` — Pewarisan siklis

Rantai supertipe sebuah kelas atau antarmuka (`extends`/`conforms`) kembali ke dirinya sendiri, langsung atau lewat tipe perantara.

```onion
class A extends B {
}
class B extends A {   // E0016: A -> B -> A cyclicity
}
```

Perbaikan: putuskan siklusnya; salah satu dari keduanya tidak boleh memperluas yang lain.

<!-- en: ac45a89506 -->
### `E0018` — Pewarisan tidak sah

Sebuah kelas atau antarmuka memakai `extends`/`conforms` dengan supertipe yang tidak boleh dipakainya: supertipenya `final`, atau posisi antarmuka berisi kelas (atau sebaliknya), atau supertipenya `sealed` dan dikompilasi di tempat lain. Lambda juga tidak dapat mengimplementasikan antarmuka sealed.

```onion
class A extends java.lang.String { public: def this {} }   // E0018: String is final
```

Perbaikan: perluas kelas yang bukan `final`, atau pakai `conforms` hanya dengan antarmuka dan `extends` hanya dengan kelas.

<!-- en: c3265b83e1 -->
### `E0019` — Pemanggilan metode tidak sah

Metode `static` dipanggil lewat instans (`obj.m(...)` atau `obj?.m(...)`), bukan lewat kelasnya.

```onion
class A {
public:
  def this {}
  static def s(): Int = 1
}
class Test {
public:
  static def main(args: String[]): Int { return new A().s() }   // E0019
}
```

Perbaikan: panggil lewat kelasnya, `A::s()`.

<!-- en: d20cdcdd83 -->
### `E0071` — Pemanggilan statis pada instans

`s::m()` dipakai padahal `s` adalah variabel lokal, bukan tipe; ini kebiasaan dari Java dan Kotlin memakai `::` pada instans. Alih-alih pesan umum "tipe tidak ditemukan", kompilator menunjukkan perbaikannya.

```onion
class Test {
public:
  static def main(args: String[]): void {
    val s: String = "hi"
    IO::println(s::length())   // E0071: s is a variable, not a type
  }
}
```

Perbaikan: pakai `.` untuk pemanggilan pada instans (`s.length()`); `::` hanya untuk anggota statis sebuah tipe. Tipe sungguhan yang bernama sama dengan variabel lokal tetap ditemukan dengan benar; kesalahan ini hanya muncul bila `::` diterapkan pada variabel.

<!-- en: d28529afef -->
### `E0091` — Kelas dipakai sebagai nilai

Nama kelas dipakai di tempat yang mengharapkan nilai, biasanya sebelum `.`. Ini kebalikan dari `E0071`.

```onion
static def main(args: String[]): void {
  IO::println(System.currentTimeMillis())   // E0091: System is a class, not a variable
}
```

Perbaikan: pakai `::` untuk anggota statis (`System::currentTimeMillis()`). `.` untuk anggota sebuah instans.

<!-- en: 910411e56c -->
### `E0092` — Tidak dapat membuat instans tipe primitif

`new` diterapkan pada tipe primitif (`Int`, `Long`, `Double`, `Boolean`, `Byte`, `Short`, `Char`, `Float`).

```onion
static def main(args: String[]): void {
  val d = new Double(1.5)   // E0092: Double is primitive, not a class
}
```

Perbaikan: tulis literalnya (`val d = 1.5`). Boxing otomatis di tempat yang memerlukan objek. Kelas pembungkusnya adalah `JByte`, `JShort`, `JCharacter`, `JInteger`, `JLong`, `JFloat`, `JDouble`, dan `JBoolean`.

<!-- en: e2c59631e7 -->
### `E0020` — Tidak dapat mengembalikan nilai

Ada `return;` polos di metode yang tipe hasilnya bukan `void`, atau sebuah `return` memberi ekspresi bertipe `void` di tempat yang mengharapkan nilai.

```onion
class Test {
public:
  static def f(): Int { return }   // E0020: f must return an Int
  static def main(args: String[]): Int { return 0 }
}
```

Perbaikan: kembalikan nilai bertipe yang dideklarasikan (`return 0`), atau ubah tipe hasil metodenya menjadi `void`.

<!-- en: 945c18c891 -->
### `E0021` — Konstruktor tidak ditemukan

Tidak ada konstruktor yang cocok dengan argumennya. Kompilator mencantumkan konstruktor yang tersedia.

<!-- en: 8cd040d089 -->
### `E0022` — Konstruktor ambigu

Dua overload konstruktor sama-sama dapat diterapkan pada pemanggilan `new`. Sering kali penyebabnya adalah tipe statis suatu argumen (misalnya `null`) cocok dengan beberapa tipe parameter yang tidak berkaitan.

```onion
class C {
public:
  def this(a: String) {}
  def this(b: StringBuilder) {}
}
class Test {
public:
  static def main(args: String[]): Int { val c = new C(null); return 0 }   // E0022
}
```

Perbaikan: cast argumennya untuk menentukan overload (`new C(null as String)`), atau ubah atau gabungkan salah satu konstruktor agar hanya satu kandidat yang tersisa.

<!-- en: a77751308b -->
### `E0023` — Diperlukan antarmuka

Posisi yang memerlukan tipe antarmuka (tipe field yang didelegasikan dengan `forward`, atau tipe tujuan literal closure `{ ... }`) diberi tipe yang bukan antarmuka, misalnya kelas.

```onion
class A {
  forward val x: String   // E0023: String is a class, not an interface
public:
  def this { x = "a" }
}
```

Perbaikan: deklarasikan field atau tujuannya dengan tipe antarmuka, atau hapus `forward` bila delegasi sebenarnya tidak diperlukan.

<!-- en: 6e193d5afd -->
### `E0037` — Metode abstrak belum diimplementasikan

Sebuah kelas tidak mengimplementasikan metode abstrak yang dideklarasikan antarmuka yang diikutinya dengan `conforms` (atau kelas abstrak yang diperluasnya dengan `extends`), dan kelas itu sendiri tidak dideklarasikan `abstract`.

```onion
interface I { def m(): Int }
class A conforms I {   // E0037: A must implement m() or be declared abstract
public:
  def this {}
}
```

Perbaikan: implementasikan metode yang kurang, atau deklarasikan kelasnya `abstract`.

<!-- en: 17173b592d -->
### `E0038` — Tidak dapat membuat instans kelas abstrak

Ekspresi `new` menunjuk kelas yang dideklarasikan `abstract`, baik kelas itu punya metode abstrak sendiri maupun tidak.

```onion
abstract class Shape {
public:
  abstract def area(): Int
}
class Test {
public:
  static def main(args: String[]): Int {
    val s: Shape = new Shape();   // E0038: Shape is abstract
    return 0
  }
}
```

Perbaikan: buat instans dari subkelas yang konkret.

<!-- en: 6ffe46f5a9 -->
### `E0039` — Tidak dapat menimpa metode final

Metode bertanda `override` menimpa metode yang dideklarasikan `final` oleh superkelasnya.

```onion
class A {
public:
  def this {}
  final def m(): Int = 1
}
class B extends A {
public:
  def this {}
  override def m(): Int = 2   // E0039: A.m is final
}
```

Perbaikan: hapus `override`, atau hapus `final` dari metode superkelas bila memang ingin menimpanya.

<!-- en: 2cc5877bd4 -->
### `E0068` — Metode yang akan ditimpa tidak ditemukan

Metode bertanda `override` sebenarnya tidak menimpa apa pun: tidak ada kelas dasar atau antarmuka dalam rantai supertipenya yang mendeklarasikan metode dengan nama (dan tanda tangan) itu.

```onion
class Base {
public:
  def helper(): Int { return 1; }
}
class Sub extends Base {
public:
  override def notInBase(): Int { return 2; }   // E0068: no such method on Base
}
```

Perbaikan: betulkan nama atau tanda tangannya agar cocok dengan metode yang ditimpa, atau hapus `override` bila itu metode baru.

<!-- en: 739ae71fad -->
### `E0072` — Metode abstrak dengan badan

Metode yang dideklarasikan `abstract` secara eksplisit juga punya badan. `abstract` dan badan saling bertentangan, jadi kompilator menolaknya alih-alih membuang badannya diam-diam.

```onion
abstract class B {
public:
  abstract def foo(): Int { return 99 }   // E0072: abstract method cannot have a body
}
```

Perbaikan: hapus `abstract` untuk mempertahankan badannya (metode konkret), atau hapus badannya agar tetap abstrak. Metode default antarmuka (punya badan, tanpa kata kunci `abstract`) tidak terpengaruh.

<!-- en: 125af1186a -->
### `E0040` — Tidak dapat memanggil metode pada tipe primitif

Ekspresi tujuan pemanggilan metode bertipe `void`; biasanya karena pemanggilan dirangkai langsung pada hasil pemanggilan lain yang tidak mengembalikan apa pun.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    IO::println("a").toString()   // E0040: println returns void
    return 0
  }
}
```

Perbaikan: pisahkan kedua pemanggilan menjadi pernyataan tersendiri.

<!-- en: 100a2c6d31 -->
### `E0041` — Tujuan pemanggilan metode tidak sah

Pemanggilan metode (atau pengindeksan `[...]`) ditujukan pada ekspresi yang tipenya tidak dapat menjadi penerima: misalnya nilai bertipe kelas yang boleh null (`T?`) dan belum dibuka, atau tipe wildcard tanpa batas atas yang konkret.

```onion
class Box {
public:
  def this {}
}
class Test {
public:
  static def main(args: String[]): Int {
    val b: Box? = null;
    val v = b[0];   // E0041: Box? is not a valid method call target
    return 0
  }
}
```

Perbaikan: singkirkan `null` lebih dulu (`if b != null { ... }`, `b ?: default`, atau `b?.method()`/`b?[...]`) agar penerimanya punya tipe pasti yang tidak boleh null.

<!-- en: 87d02d73c4 -->
### `E0061` — Tipe komponen record tidak didukung `from re"..."` atau klausa `shape`

Klausa yang membaca teks menjadi record menemui tipe komponen yang tidak dapat dibacanya.

```onion
record Inner(x: Int)
record R(a: String, b: Inner) from re"(\S+) (\S+)"   // E0061: Inner is not a supported component type
```

| Klausa | Tipe komponen yang dibacanya |
|---|---|
| `from re"..."`, `shape name = re"..."`, `shape name = config` | `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`; enum; nilai `java.time`; `BigDecimal`, `BigInteger`, `UUID`, `URI`; dan `T?` dari semuanya |
| `shape name = json`, `yaml`, `toml` | sama dengan di atas; record yang punya shape sejenis miliknya sendiri; `List[T]` dan `Map[String, T]` dari semuanya; dan `T?` dari semuanya |

Komponen `T?` yang tidak ada bernilai `null`. Yang berikut ini E0061 di setiap klausa: `Map` dengan kunci lain, array, `List[List[S]]`, `List[S?]`, dan record tanpa shape:

```onion
record Inner(x: Int)                                   // no json shape
record R(a: String, b: Inner) { shape doc = json }     // E0061: shape doc = json cannot read Inner
```

Semua shape sebuah record membaca komponen yang sama. Karena itu record dengan `List[String]` tidak dapat sekaligus punya shape regex. Pesannya menyebut klausa yang gagal.

Perbaikan: pakai tipe dari tabel, atau beri record yang bersarang `shape doc = json` miliknya sendiri.

<!-- en: 060bb28f85 -->
### `E0062` — Tipe komponen record tidak didukung `derive!`

`derive!(Json)` dan `derive!(Yaml)` membaca dan menulis komponen yang berupa satu nilai: `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, enum, nilai `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, dan `T?` dari semuanya.

```onion
record Inner(z: Int)
record Bad(a: String, b: Inner) derive!(Json)   // E0062: Inner cannot be serialized
```

Komponen `T?` membaca kunci yang hilang atau `null` sebagai `null`, dan menulis `null` kembali. Nilai bertipe salah tetap menggagalkan seluruh record:

```onion
record Person(name: String, nickname: String?) derive!(Json)
Person::fromJson("{\"name\": \"Ko\"}")                 // ok: nickname() is null
Person::fromJson("{\"name\": \"Ko\", \"nickname\": 5}") // null: nickname present as a number
```

Perbaikan: pakai tipe dari daftar di atas. Untuk daftar dan record bersarang, pakai `shape doc = json` sebagai ganti `derive!`.

<!-- en: 9f1941d6d1 -->
### `E0063` — Penanda `derive!` tidak dikenal

`derive!(...)` menyebut format yang tidak diimplementasikan kompilator. Penanda yang didukung adalah `Json` dan `Yaml`, sendiri-sendiri atau bersama sebagai `derive!(Json, Yaml)`.

```onion
record U(a: String) derive!(Bogus)   // E0063: unknown derive! marker Bogus
```

Perbaikan: pakai `derive!(Json)`, `derive!(Yaml)`, atau `derive!(Json, Yaml)`, atau hapus klausanya.

<!-- en: 473176fc53 -->
### `E0086` — Komponen record ganda

Dua komponen sebuah record bernama sama.

```onion
record R(a: Int, a: Int)   // E0086: duplicated record component a in R
```

Perbaikan: ganti nama salah satunya.

<!-- en: 2378ff4fa3 -->
### `E0073` — Map tidak dapat diiterasi langsung

`foreach` menelusuri array atau sesuatu yang punya `iterator()`; `Map` bukan keduanya.

```onion
val m = ["a": 1]
foreach k: String in m { println(k) }   // E0073
```

Iterasi entrinya dengan bentuk penguraian, atau pilih sebuah tampilan:

```onion
foreach (k, v) in m { println(k + "=" + v) }
foreach k: String in m.keySet() { println(k) }
```

<!-- en: 530349b5f7 -->
### `E0076` — Format shape tidak dikenal

Klausa `shape name = <format>` menyebut format dokumen yang tidak dikenal kompilator. Menebak akan menghasilkan shape yang diam-diam tidak membaca apa pun, jadi ini kesalahan yang mencantumkan format yang didukung.

```onion
record Pt(x: Int, y: Int) {
  shape doc = xml      // E0076: supported formats are json, yaml, toml, config
}
```

Untuk pola yang ditulis langsung, tulis `shape name = re"..."`.

<!-- en: bd1e29e83a -->
## Kesalahan kapabilitas

Deklarasi `tool` menarik batas dengan klausa `requires { ... }`. Kompilator menyimpulkan efek seluruh badannya (termasuk yang tidak langsung, lewat fungsi biasa) dan membandingkannya dengan deklarasi.

<!-- en: 506f57cf61 -->
### `E0077` — Tool melakukan efek yang tidak dideklarasikan

Badannya melakukan efek yang tidak dicakup klausa `requires`. Diagnostiknya menyebut efek yang kurang, yang dipanggil, dan lokasi pemanggilannya.

```onion
tool sneaky(src: String, dst: String): void
  requires { read(src) }
{
  Files::writeText(dst, Files::readText(src))   // E0077: performs `write` (writeText)
}
```

Bila efek itu dilakukan fungsi program yang lebih dalam, pesannya menunjukkan rangkaian pemanggilan menuju ke sana, misalnya `calling app.Report.save -> onion.Files::writeText`.

Perbaikan: tambahkan kapabilitas yang kurang, `requires { read(src), write(dst) }`.

<!-- en: 426bd26ef8 -->
### `E0078` — Mendeklarasikan kapabilitas yang tidak dapat dilakukan badannya

Sebuah kapabilitas di `requires` tidak dipakai: tidak ada apa pun di badan yang melakukannya. Batas yang jujur hanya mencantumkan yang benar-benar terjadi.

```onion
tool overclaim(src: String): String
  requires { read(src), net }   // E0078: `net` is unused
{
  return Files::readText(src)
}
```

Perbaikan: hapus kapabilitas yang tidak dipakai.

<!-- en: 124a0adf71 -->
### `E0079` — Entri kapabilitas tidak sah

Sebuah entri `requires` bukan kapabilitas yang sah: nama efek yang tidak dikenal, argumen untuk efek yang tidak menerimanya, atau argumen yang bukan nama salah satu parameter tool.

```onion
tool t(): Int requires { teleport } { return 0 }
  // E0079: `teleport` is not an effect

tool t2(x: String): Int requires { console(x) } { IO::println(x); return 0 }
  // E0079: `console` does not take a parameter argument

tool t3(src: String): String requires { read(nope) } { return Files::readText(src) }
  // E0079: `nope` does not name a parameter
```

Kosakata efeknya adalah `read write net exec env clock rand console unknown`; hanya `read`, `write`, `net`, dan `exec` yang menerima argumen parameter.

<!-- en: 9d132cf860 -->
## Kesalahan keamanan null

<!-- en: 9cbdf1d028 -->
### `E0057` — Parameter tipe mungkin null

Parameter tipe polos `[T]` dapat diisi tipe yang boleh null, jadi anggotanya tidak boleh diakses langsung tanpa pemeriksaan null atau batas yang tidak boleh null.

```onion
class Box[T] {
public:
  def size(x: T): Int = x.toString().length()   // E0057
}
```

Perbaikan:
- Pakai `?.` / `?:` / `if x != null`.
- Deklarasikan batas yang tidak boleh null: `class Box[T extends Object]`.

<!-- en: 8124d25ebf -->
### `E0070` — Nilai yang boleh null dipakai tanpa pemeriksaan null

Nilai bertipe yang boleh null (`T?`) dipakai di tempat yang tidak mengizinkan `null`, tanpa pemeriksaan null.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String? = "abc"
    return x.length   // E0070: x may be null
  }
}
```

Perbaiki dengan salah satu cara ini:

- `?.` atau `?[` untuk mengaksesnya dengan aman
- `?:` untuk memberi nilai bawaan
- `!!` untuk menegaskan bahwa nilainya bukan null
- pemeriksaan lebih dulu: `if x != null { ... }`

Kode ini mencakup pemakaian nilai yang boleh null berikut:

| Pemakaian | Contoh |
|---|---|
| akses anggota, pengindeksan | `x.length`, `b[i]`, `b[i] = v` |
| sebuah operan | `n + 1`, `-n`, `n++`, `n += 1` |
| kondisi atau penjaga `match` | `if flag { }` dengan `Boolean?` |
| koleksi `foreach`, batas rentang, ukuran array | `foreach x in xs { }`, `1..n`, `new Int[n]` |
| penguraian | `val (a, b) = p` |
| nilai `match`, kecuali ada pola yang menerima segalanya | `s match { case "a" => 1 }` |
| `throw`, atau sumber daya `try` | `throw e`, `try (val r = res) { }` |
| memberi nilai, menginisialisasi, atau mengembalikan di tempat tipenya tidak boleh null | `val s: String = name` |

`catch e: E?` juga E0070. Exception yang ditangkap tidak pernah null, jadi hapus `?`.

**`var` tingkat teratas:** pemeriksaan null tidak membantu bila fungsi atau lambda juga memberi nilai ke variabel itu. Setelah pemeriksaan, nilainya bisa menjadi `null` lagi:

```onion
var s: String? = "hi"
def clear(): void { s = null }
if s != null {
  IO::println(s.length)   // E0070
}
```

Salin dulu ke `val` (`val t = s`), lalu periksa `t`.

<!-- en: 3efb4700d6 -->
### `E0081` — Parameter tool tidak dapat dibaca dari baris perintah

Baris perintah sebuah `tool` berasal dari parameternya, jadi masing-masing harus dapat dibaca dari sebuah argumen.

```onion
record P(x: Int)

tool takeRec(p: P): Int requires { console } { IO::println("" + p.x()); return 0 }
// E0081: parameter `p` has type P, which cannot be read from an argument.
//        Supported: String, Int, Long, Double, Float, Boolean, Short, Byte,
//        an enum of the same module, or a List of these.
```

`String[]` juga E0081: tulislah `List[String]`. Daftar tanpa nilai bawaan mengambil semua argumen yang tersisa, jadi harus menjadi parameter wajib yang terakhir. Dengan nilai bawaan, ia menjadi flag yang boleh diulang:

```onion
tool greet(names: List[String], titles: List[String] = []) requires { console } {
  foreach n in names { println("Hello, " + (titles + [n]).join(" ")) }
}
// $ onion greet.on ann bob --titles Dr.
```

<!-- en: 0fed4b0d9c -->
### `E0082` — Nama tool ganda

Dua `tool` bernama sama. Overloading fungsi tidak masalah, tetapi baris perintah memilih tool **hanya menurut namanya**, jadi yang kedua tidak pernah dapat dipanggil dan `--contract` mencantumkan keduanya dengan nama yang sama tanpa cara untuk membedakannya.

```onion
tool same(a: Int): Int requires { console } { IO::println("A"); return 0 }
tool same(b: String): Int requires { console } { IO::println("B"); return 0 }
// E0082: duplicate tool name `same`.
```

<!-- en: f0f707e8c3 -->
### `E0093` — Dua parameter menjawab flag baris perintah yang sama

Parameter flag pada CLI otomatis `def main` atau pada `tool` diterima dengan namanya sendiri maupun dalam kebab-case (`makeSample` menerima `--makeSample` dan `--make-sample`). Bila dua parameter flag punya penulisan yang sama, salah satunya tidak akan pernah dapat diisi, jadi yang kedua dilaporkan saat kompilasi.

```onion
def main(parseURL: Int = 1, parseUrl: Int = 2): void { IO::println(parseURL + parseUrl) }
// E0093: parameters `parseURL` and `parseUrl` of `main` would both answer to the
//        command-line flag `--parse-url`.
```

Ganti nama salah satunya. Parameter posisional (yang tanpa nilai bawaan) tidak punya flag dan tidak diperiksa.

<!-- en: e855469fd9 -->
### `E0094` — Parameter `main` bertipe yang tidak dapat dibaca CLI otomatis

Tipe parameter `main` tingkat teratas dengan CLI otomatis bukan skalar yang didukung (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`), bukan enum dari modul yang sama, dan bukan pula `List` dari tipe-tipe ini. `String[]` diterima sebagai parameter terakhir.

```onion
def main(name: String, count: Int = 3, opts: Map[String, String] = [:]): Int {
  return 0
}
// E0094: `main` cannot derive a command line: parameter `opts` has type
//        Map[String,String], which cannot be read from an argument.
```

Gunakan skalar, atau `List[String]` untuk mengumpulkan argumen di bagian akhir (misalnya `def main(cmd: String, files: List[String])`).

Parameter varargs (`files: String...`) juga E0094: tulis `files: String[]`. `tool` melaporkan kesalahan yang sama sebagai `E0081`.

<!-- en: bc27e069e1 -->
### `E0095` — Parameter `String[]` atau `List` milik `main` salah tempat

`String[]` atau `List` tanpa nilai bawaan mengambil semua argumen yang tersisa. Di sini parameter lain masih memerlukan argumen, atau sebuah `String[]` berada di samping flag.

```onion
def main(args: String[], flag: Boolean = false): void {
  IO::println("BODY RAN")
}
// E0095: `main` has a String[] or List parameter, `args`, that is not in a
//        supported position.
```

| Parameter | Tempat yang diperbolehkan |
|---|---|
| `args: String[]` | sendirian, atau terakhir setelah parameter wajib |
| `files: List[String]` | terakhir di antara parameter wajib; boleh ada flag di sampingnya |
| `tags: List[String] = []` | di mana saja: ini flag yang boleh diulang |

Contoh ini dapat dikompilasi dengan `args: List[String]`.

<!-- en: b00b3a1a24 -->
## Kesalahan try/catch

<!-- en: d68ad4965a -->
### `E0083` — Klausa catch tidak terjangkau

Klausa `catch` yang belakangan, yang tipe exception-nya sudah merupakan subtipe dari (atau sama dengan) tipe klausa sebelumnya, tidak pernah dapat berjalan; klausa sebelumnya menanganinya lebih dulu.

```onion
try {
  risky()
} catch e: RuntimeException {
  handle(e)
} catch e: IllegalArgumentException {
  // E0083: IllegalArgumentException is a RuntimeException, already caught above
}
```

Urutkan ulang agar tipe yang lebih spesifik didahulukan, atau hapus klausa yang tidak terjangkau. Alternatif di dalam satu klausa multi-catch (`catch e: A | B`) tidak diperiksa satu sama lain.

<!-- en: d1efabd4d9 -->
## Kesalahan metode ekstensi

<!-- en: 33b32a0268 -->
### `E0084` — Metode ekstensi ganda

Sebuah blok `extension` punya dua metode dengan nama dan tipe parameter yang sama.

```onion
extension Double {
  def pct(): String = "" + this
  def pct(): String = "" + this   // E0084: duplicated extension method pct() on Double
}
```

Perbaikan: hapus atau ganti nama salah satunya. Metode dengan tipe parameter berbeda adalah overload biasa.

<!-- en: bfa6cf332b -->
### `E0102` — Blok `extension` ganda untuk tipe penerima yang sama

Sebuah berkas punya dua blok `extension` untuk tipe penerima yang persis sama.

```onion
extension List[Int] { def foo(): Int = 1 }
extension List[Int] { def bar(): Int = 2 }   // E0102: an extension block for List[int] is already defined
```

Perbaikan: taruh metodenya dalam satu blok. `extension List[Int]` dan `extension List[String]` adalah tipe yang berbeda dan boleh berdampingan.

<!-- en: e5ecf3c965 -->
### `E0103` — `foreach (a, b)` atas elemen yang tidak dapat diurai

`foreach (a, b) in xs` menelusuri entri `Map` (atau kelas apa pun yang punya `entrySet()` sendiri). Pada yang lain, ia mengurai setiap elemen seperti `val (a, b) = p`: record, `Map.Entry`, `List`, atau array. Elemen bertipe lain menimbulkan kesalahan ini.

```onion
record P(x: Int, y: Int)
foreach (x, y) in [new P(1, 2), new P(3, 4)] { println(x + y) }   // 3, 7
foreach (a, b) in [1, 2, 3] { println(a) }                        // E0103: List[Int]
```

Perbaikan: beri nama untuk elemennya secara utuh.

```onion
foreach a in [1, 2, 3] { println(a) }
```

<!-- en: 4ded780655 -->
### `E0104` — Penimpaan mengubah tipe hasil primitif

Metode, atau pengakses komponen record, menimpa metode warisan dengan tipe hasil lain, dan salah satu dari kedua tipe itu primitif. Di JVM itu bukan penimpaan, jadi pemanggilan lewat supertipe akan menjalankan metode warisannya.

```onion
interface Shape { def area(): JInteger }
record Circle(area: Int) conforms Shape   // E0104: area(): Int cannot override Shape.area(): JInteger
```

Perbaikan: pakai tipe warisannya (`area: JInteger`), atau ganti nama komponen atau metodenya.

<!-- en: 1c11eaf1bd -->
### `E0105` — Klausa kontrak saat kontrak dimatikan

Program punya klausa `requires`, `ensures`, `invariant`, atau `history` dan dikompilasi dengan `--contracts off`. Kontrak yang diabaikan diam-diam akan menyesatkan, jadi ini kesalahan.

```onion
class Counter {
  var n: Int
public:
  def get(): Int ensures result == n { return n }   // E0105: contracts are off
}
```

Perbaikan: kompilasi dengan `--contracts check` (bawaan), atau hapus klausanya.

<!-- en: fd5bfdefd8 -->
### `E0106` — Kontrak yang tidak murni

Ekspresi kontrak memanggil sesuatu yang melakukan I/O, menulis memori, atau yang tidak dapat dijamin oleh inferensi efek. Kontrak menyatakan apa yang berlaku; ia tidak boleh mengubah apa pun. Pemanggilan metode milik program diizinkan bila metode itu murni.

```onion
import { java.util.* }
class A {
public:
  def f(xs: List[Int]): Int requires xs.add(1) { return 0 }   // E0106: List.add writes to memory
}
```

Perbaikan: panggil metode murni (`xs.size`, `xs.get(0)`), atau pindahkan pekerjaannya ke luar kontrak.

<!-- en: b0cd559f54 -->
### `E0107` — `old(...)` salah tempat

`old(e)` adalah nilai `e` saat metode dimasuki. Artinya demikian hanya di `ensures` atau `history`. Di `requires` atau `invariant` tidak ada keadaan sebelumnya untuk dilihat.

```onion
class A {
  var n: Int
public:
  def f(): void requires old(n) > 0 { }   // E0107
}
```

Perbaikan: pakai nilai biasa di `requires`, atau pindahkan kondisinya ke `ensures`.

Di dalam lambda, `old(...)` adalah E0107 bahkan di `ensures` atau `history`: metode menyimpan nilai saat masuk di stack frame-nya sendiri, yang tidak dapat dibaca lambda (`result` dan parameter dapat ditangkap, `old(...)` tidak). Berikan nilainya sebagai argumen:

```onion
def f(): void ensures ((o: Int) -> n >= o).call(old(n)) { n = n + 1 }
```

<!-- en: 88145b496c -->
### `E0108` — `history` yang bukan praurutan

`history` menghubungkan dua keadaan dari satu objek. Ia harus refleksif (`h(a, a)` berlaku) dan transitif, agar memeriksa satu pemanggilan demi satu berarti memeriksa seluruh masa hidup objek. `n == old(n) + 1` bukan keduanya; `n > old(n)` tidak refleksif.

```onion
class A {
  var n: Int
  history n == old(n) + 1   // E0108
  history n >= old(n)       // ok
}
```

Perbaikan: pakai `x >= old(x)`, `x <= old(x)`, atau `x == old(x)`.

<!-- en: 4d6f2af2be -->
### `E0109` — Penulisan yang dapat melanggar `history`

`history n >= old(n)` menyatakan bahwa `n` tidak pernah turun. Metode yang menurunkan `n` dapat melanggarnya. Begitu pula metode yang mengisi `n` dengan konstanta sementara metode lain menaikkannya.

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def inc(): void requires n < 2147483647 { n = n + 1 }
}
class ResettableCounter extends Counter {
public:
  def reset(): void { n = 0 }   // E0109: inc raises n, so n can be above 0
}
```

Perbaikan: hapus penulisannya, atau longgarkan history-nya.

- Penulisan di dalam lambda juga dihitung.
- History di subkelas juga mengikat metode yang diwarisinya. Timpa metode seperti itu, atau deklarasikan history di superkelas.
- Bila kompilator tidak dapat memastikan apakah suatu penulisan mematuhi history, ia memberi peringatan `W0024`.
- Penulisan lewat objek lain (`o.n = 0`) adalah `E0110`.

<!-- en: cc05e7944c -->
### `E0110` — `invariant` atau `history` pada objek yang dapat diubah, atau field-nya ditulis lewat objek lain

Klausa hanya boleh menyebut field bertipe primitif, `String`, enum, atau record. `List` atau objek lain dapat berubah tanpa diketahui kelas ini.

```onion
class A {
  var items: java.util.List
  invariant items != null   // E0110
}
```

Perbaikan: sebut field bertipe seperti itu, atau panggil metode murni yang membaca objeknya.

Field yang disebut klausa hanya boleh ditulis lewat `this` (`n` atau `this.n`):

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def copyFrom(o: Counter): void { o.n = n }                      // E0110
  static def at(k: Int): Counter { val c = new Counter(); c.n = k; return c }   // E0110
}
```

Perbaikan: panggil metode milik objek lain itu, atau isi nilainya di konstruktor (`def this(k: Int) { n = k }`).

<!-- en: a6a2b36498 -->
### `E0111` — `invariant` atau `history` pada kelas dengan superkelas Java

Superkelas Java dapat punya metode yang mengubah keadaan, dan kompilator tidak dapat membuktikan maupun menjaganya. Perluas hanya `Object` atau kelas Onion.

```onion
class A extends java.util.ArrayList[String] {
  invariant size >= 0   // E0111
}
```

<!-- en: 0df14b9433 -->
### `E0112` — History yang dilanggar saat kode dijalankan

Pemecah menemukan keadaan di mana sebuah metode melanggar `history`, dan menjalankan kode terkompilasi dari keadaan itu membenarkannya. `n = n + 1` dengan `history n >= old(n)` melanggarnya pada `n = 2147483647`, ketika `n + 1` berputar menjadi bilangan negatif.

Perbaikan: tambahkan `invariant` atau `requires` yang menyingkirkan keadaan itu, atau longgarkan history-nya. Contoh penyangkal yang tidak melanggar saat dijalankan tetap menjadi peringatan `W0021`.

<!-- en: f355a3fad5 -->
### `E0113` — Predikat tertutup yang salah

`static def` atau `def` tingkat teratas yang mengembalikan `Boolean` dan menyatakan `ensures result` dijalankan saat kompilasi. Ia harus mengembalikan `true`. Bila punya parameter, itu harus berlaku untuk setiap nilai sampel.

```onion
def sums(): Boolean
  ensures result
  = 1 + 1 == 3   // E0113: false when the build runs it
```

Perbaikan: betulkan ekspresinya, atau kode yang diperiksanya.

Kompilasi tidak menjalankan predikat yang mencetak, melakukan I/O, atau memanggil sesuatu dengan efek yang tidak diketahui, dan juga tidak yang memakan waktu lebih dari 10 detik. Sebagai gantinya muncul peringatan `W0023`, yang menyebut lokasi efeknya. Semua yang dapat dijangkau saat dijalankan ikut dihitung: penimpaan, inisialisasi statis, dan metode seperti `toString` yang dipanggil pustaka.

<!-- en: 6faa6b6a0a -->
### `E0114` — `Shape` yang tidak pulang-pergi dengan utuh

Setiap `onion.Shape` punya kontrak: `parse(print(v))` harus sama dengan `v` untuk setiap nilai yang dapat dicetak shape itu. Kompilasi mengambil sampel nilai dari tipe nilai shape dan memeriksanya. Nilai yang tidak kembali sama adalah E0114, disertai nilainya dan `--contract-seed` / `--contract-samples` untuk mereproduksinya.

```onion
class FixedWidth conforms Shape[Person] {
public:
  // ... print pads `name` to 10 columns and does not cut it ...
  def printable(v: Person): Boolean =   // states the domain; the default admits every value
    v.name().length() <= 10 && v.name() == v.name().trim()
}
```

Perbaikan: timpa `printable` untuk menyebut nilai mana yang dapat dicetak shape, atau betulkan `print` / `parse`. Shape dengan `canPrint() == false` tidak punya kewajiban ini. Tipe nilai yang tidak dapat disampel adalah peringatan `W0022`, tidak pernah lolos diam-diam.

<!-- en: 5d6c0701a7 -->
### `E0115` — Pemanggilan `super` ke metode abstrak

`super.f()` menjalankan badan milik superkelas. Bila `f` abstrak di sana, atau dibiarkan terbuka oleh kelas abstrak yang mengimplementasikan antarmuka, tidak ada badan untuk dijalankan. Tanpa kesalahan ini, pemanggilannya terkompilasi lalu melempar `AbstractMethodError`.

```onion
abstract class Base {
public:
  abstract def f(): Int
}
class Child extends Base {
public:
  override def f(): Int = 2
  def g(): Int = super.f()   // E0115
}
```

Perbaikan: panggil metode penimpanya pada `this` (`f()`), atau beri metode superkelas sebuah badan.

<!-- en: 9c1a85e213 -->
### `E0116` — Metode default antarmuka yang tidak berkaitan untuk satu metode

Sebuah kelas mengikuti dua antarmuka yang masing-masing memberi badan pada metode yang sama, dan tidak satu pun memperluas yang lain. JVM tidak dapat memilih, jadi sebelum ada kesalahan ini pemanggilannya terkompilasi lalu melempar `AbstractMethodError`. Java juga menolak kelas seperti itu.

```onion
interface A { def g(): Int = 1 }
interface B { def g(): Int = 2 }
class C conforms A, B {   // E0116
public:
  def this {}
}
```

Perbaikan: timpa metodenya di kelas itu (`override def g(): Int = 1`). Metode yang diwarisi kelas itu dari superkelas juga menyelesaikannya, begitu pula metode default di antarmuka yang memperluas antarmuka lainnya.

<!-- en: ab9821e3d9 -->
## Kesalahan deklarasi

<!-- en: f3e4cdb6aa -->
### `E0007` — Variabel lokal ganda

Nama yang sama dideklarasikan dua kali sebagai variabel lokal dalam cakupan yang sama.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x = 1
    val x = 2   // E0007: x is already declared in this scope
    return 0
  }
}
```

Perbaikan: ganti nama salah satu variabel, atau hapus deklarasi yang berlebih.

<!-- en: ca95c1581d -->
### `E0008` — Kelas ganda

Dua kelas tingkat teratas (atau antarmuka, record, enum) bernama sama.

```onion
class A { public: def this {} }
class A { public: def this {} }   // E0008: A is already declared
```

Perbaikan: ganti nama atau hapus salah satu deklarasi.

<!-- en: 9ffbc65ab5 -->
### `E0009` — Field ganda

Nama field yang sama dideklarasikan dua kali pada sebuah kelas.

```onion
class A {
  var x: Int
  var x: Int   // E0009: x is already declared on A
public:
  def this {}
}
```

Perbaikan: hapus field yang ganda, atau beri nama lain.

<!-- en: f23ac022c7 -->
### `E0010` — Metode ganda

Sebuah kelas punya dua metode dengan nama dan tipe parameter yang sama.

```onion
class Test {
public:
  def m(): Int = 1
  def m(): Int = 2   // E0010: m() is already declared on Test
  static def main(args: String[]): Int { return 0 }
}
```

Perbaikan: ganti nama salah satunya, atau beri tipe parameter lain.

Komponen record sudah punya pengakses, jadi record tidak dapat mendefinisikan metode bernama itu tanpa parameter:

```onion
record R(a: Int) {
public:
  def a(): Int = 42   // E0010: component a: Int already generates a(): Int
}
```

Record juga punya `equals(Object)`, `hashCode()`, dan `toString()`. Metode instans yang publik atau protected menggantikan yang dihasilkan. Yang privat atau `static` adalah E0010:

```onion
record R(name: String) {
public:
  static def toString(): String = "s"   // E0010: clashes with the generated toString()
}
```

<!-- en: 8c4552d33a -->
### `E0025` — Konstruktor ganda

Dua konstruktor pada kelas yang sama punya tipe parameter yang identik, jadi tidak satu pun merupakan overload sah dari yang lain.

```onion
class A {
public:
  def this(x: Int) {}
  def this(y: Int) {}   // E0025: this(Int) is already declared on A
}
```

Perbaikan: beri salah satu konstruktor tipe parameter yang berbeda, atau hapus yang ganda.

<!-- en: c148f3113b -->
### `E0026` — Metode hasil pembuatan ganda

Klausa seperti `shape doc = json` menghasilkan metode dengan namanya, di sini `doc()`. Nama itu sudah terpakai: oleh pengakses sebuah komponen, atau oleh klausa lain.

```onion
record Point(x: Int, doc: String) {
  shape doc = json   // E0026
}
```

Perbaikan: ganti nama klausa atau komponennya.

<!-- en: efb4c3767e -->
### `E0029` — Parameter tipe ganda

Nama parameter tipe yang sama muncul dua kali dalam daftar parameter tipe sebuah kelas, antarmuka, atau metode.

```onion
class Box[T, T] { public: def this {} }   // E0029: T is already declared
```

Perbaikan: beri parameter tipenya nama yang berbeda-beda.

<!-- en: 662b63bee2 -->
### `E0051` — Tipe hasil diperlukan

Fungsi tingkat teratas atau metode ekstensi tidak punya tipe hasil yang dideklarasikan, dan kompilator tidak dapat menyimpulkannya. Biasanya karena fungsi itu memanggil dirinya sendiri, sehingga tidak ada badan yang tipenya sudah diketahui untuk menyimpulkannya.

```onion
def f(n: Int) = f(n)   // E0051: f needs an explicit return type
def main(): void { }
```

Perbaikan: beri fungsi itu tipe hasil yang eksplisit, misalnya `def f(n: Int): Int = f(n)`.

<!-- en: f566943dbf -->
### `E0052` — Parameter lambda harus menyebut tipe

Parameter lambda tidak punya anotasi tipe, dan konteks lambda itu tidak memberi kompilator tipe fungsi untuk menyimpulkan tipe parameternya.

```onion
val f = (x) -> x + 1   // E0052: x's type can't be inferred here
def main(): void { }
```

Perbaikan: tulis tipe parameternya secara eksplisit (`(x: Int) -> x + 1`), atau pakai lambda di tempat tipe tujuannya diketahui, misalnya diberikan langsung sebagai argumen ke metode yang parameternya dideklarasikan bertipe fungsi.

<!-- en: 58e1e5abe8 -->
### `E0053` — Alias tipe siklis

Dua atau lebih alias `type` saling merujuk, jadi mencari salah satunya akan berulang tanpa akhir.

```onion
type A = B
type B = A   // E0053: A -> B -> A
```

Perbaikan: putuskan siklusnya dengan mengarahkan setidaknya satu alias ke tipe konkret.

<!-- en: 0d11da177b -->
### `E0054` — Alias tipe ganda

Nama alias `type` yang sama dideklarasikan dua kali dalam cakupan yang sama.

```onion
type A = java.lang.String
type A = java.lang.Integer   // E0054: A is already declared
```

Perbaikan: ganti nama atau hapus salah satu deklarasi.

<!-- en: b1e2d4b6dd -->
### `E0055` — Fungsi memerlukan badan

Fungsi tingkat teratas dideklarasikan tanpa badan (tanpa `{ ... }` dan tanpa `= expr`). Berbeda dengan metode kelas, fungsi tingkat teratas tidak pernah bisa abstrak, jadi harus selalu punya implementasi.

```onion
def f(): Int;   // E0055: f requires a body
def main(): void { }
```

Perbaikan: beri fungsi itu sebuah badan.

<!-- en: 7a8cf9c07e -->
### `E0085` — Metode statis tanpa badan

Metode `static` tidak punya badan. Ia juga tidak bisa abstrak, karena metode statis tidak pernah ditimpa.

```onion
class LineFilter {
public:
  static def main(args: String[]): void
  // E0085: static method main must have a body
}
```

Perbaikan: tambahkan badan, atau hapus `static` untuk mendeklarasikan metode instans abstrak.

<!-- en: 5f469477f0 -->
### `E0120` — Deklarasi anotasi tidak sah

Deklarasi `annotation` meminta sesuatu yang tidak dapat dimuat berkas class: komponen bertipe lain, nilai bawaan yang bukan literal bertipe komponennya, atau nama `on` atau `retention` yang tidak dikenal.

```onion
annotation Route(path: Object)            // E0120: a component cannot be an Object
annotation Retry(times: Int = "three")    // E0120: the default is not an Int
```

Perbaikan: pakai tipe primitif, `String`, `Class`, enum, anotasi, atau array dari semuanya, dan literal bertipe itu sebagai nilai bawaannya.

<!-- en: fb56dad59e -->
### `E0096` — Metode abstrak privat

Metode abstrak (`def` tanpa badan) bersifat privat. Anggota yang dideklarasikan sebelum bagian `public:`/`protected:` mana pun bersifat privat, begitu pula semua di bawah `private:`, dan metode privat tidak dapat ditimpa, jadi tidak ada subkelas yang bisa mengimplementasikannya. JVM menolak kombinasi `ACC_PRIVATE|ACC_ABSTRACT`.

```onion
abstract class Shape {
  abstract def area(): Double
  // E0096: abstract method area cannot be private ...
}
```

Perbaikan: deklarasikan di bawah `public:` atau `protected:`.

<!-- en: 6aa09c0bb3 -->
### `E0097` — `instance` ganda untuk (trait, tipe) yang sama

Dua deklarasi `instance` memberi trait yang sama untuk tipe yang sama.

```onion
trait Numeric[T] { def zero(): T }
instance Numeric[Integer] { def zero(): Integer = 0 }
instance Numeric[Integer] { def zero(): Integer = 1 }
// E0097: instance Numeric[Integer] is already defined ...
```

Perbaikan: hapus salah satunya, atau gabungkan. Tipe primitif dan tipe boxed-nya (`Int` dan `Integer`) dihitung sebagai tipe yang sama.

<!-- en: 5ac0e0255f -->
### `E0098` — Enum ADT mencampur parameter bersama dengan kasus `case`

Enum dengan kasus `case` juga punya parameter sendiri. Dalam enum seperti itu, setiap kasus mendeklarasikan field-nya sendiri.

```onion
enum Mixed(tag: String) {
  case A(x: Int)
  case B
}
// E0098: enum Mixed mixes shared parameters with `case` cases ...
```

Perbaikan: pindahkan data bersama ke dalam kasus-kasusnya, atau hapus kata kunci `case` (`enum Mixed(tag: String) { A("a"), B("b") }`).

<!-- en: 4f100b179e -->
### `E0121` — Field atau konstruktor di badan enum `case`

Badan enum dengan kasus `case` mendeklarasikan `val`, `var`, atau `def this`. Enum seperti itu menjadi antarmuka sealed, yang hanya memuat metode. Dulu anggota itu dibuang tanpa kesalahan.

```onion
enum Shape {
  case Circle(radius: Double)
  case Origin
public:
  static val PI: Double = 3.14
}
// E0121: enum Shape has `case` cases, so its body can declare only methods ...
```

Perbaikan: jadikan konstanta sebagai `static def` (`static def pi(): Double = 3.14`), dan taruh data per kasus di kasusnya sendiri.

<!-- en: 60272777b2 -->
### `E0122` — Klausa shape yang tidak dapat dimiliki enum

Enum dengan kasus `case` dapat punya shape `json`. Kunci `type` memuat nama kasusnya. Yang berikut tidak dapat dinyatakan dengan cara itu:

- format lain, seperti `shape doc = yaml` atau `shape line = re"..."`
- enum tanpa kasus `case`
- enum dengan parameter tipe
- kasus dengan field bernama `type`

```onion
enum Event {
  shape doc = yaml
  case Closed(reason: String)
}
// E0122: enum Event can only have a json shape ...
```

Perbaikan: tulis `shape doc = json`. Untuk enum yang hanya berisi konstanta, baca `String` dan pakai `Color::valueOf(name)`. Ganti nama field yang bernama `type`.

<!-- en: 2e83a4d051 -->
### `E0123` — Pemakaian tidak cocok dengan sintaksnya

Bagian-bagian dari suatu pemakaian punya tipe sintaktis atau bentuk yang salah.

```onion
import syntax { timing.* }

val a = "3"s                 // E0123: expected Expr[Int] here, but this is Literal[String]
retry!(3 time) { poll() }    // E0123: expected "times" here, but this is `time`
```

Perbaikan: tulis bentuk yang ditunjukkan pesannya. Lihat [Makro](../guide/macros.md).

<!-- en: bdc843681e -->
### `E0124` — Sintaks belum diimpor

Pemakaian seperti `1s` atau `retry!(...)` tidak punya sintaks yang diimpor, atau berada di berkas yang mendefinisikannya.

```onion
println(1s)
// E0124: `s` is not imported. Add this line after `module`: import syntax { timing.seconds }
```

Perbaikan: tambahkan baris `import syntax`. Definisikan sintaks di berkas yang berbeda dari pemakaiannya.

<!-- en: 87417a6960 -->
### `E0125` — `import syntax` salah

Sebuah `import syntax` menyebut modul atau sintaks yang tidak ada, atau dua impor memberi bentuk yang sama.

```onion
import syntax { timing.*; other.* }

val t = 1s    // E0125: `s` could be timing.seconds or other.sec
```

Perbaikan: impor salah satunya menurut nama. Impor menurut nama mengalahkan `.*`.

<!-- en: d072237a41 -->
### `E0126` — Definisi sintaks yang tidak dapat berfungsi

Polanya tidak dapat dibaca, atau templatnya akan memengaruhi kode di sekitar pemakaian.

```onion
module lib

syntax(days) n:Expr[Int] "d" : Int = n                 // E0126: `3d` is already a Double
syntax(now)[T] now!() body:Block[T] : T = { return body }  // E0126: a template cannot use `return`
```

Perbaikan: ikuti pesannya. [Makro](../guide/macros.md#rules-for-a-definition) mencantumkan aturannya.

<!-- en: a89eddaeab -->
### `E0127` — Pemakaian ditolak oleh sintaksnya

Definisinya menolak pemakaian ini dengan pesannya sendiri, yang ditulis sebagai `error("...")`.

```onion
within!(3) { poll() }    // E0127: write 3s or 500ms (from syntax timing.within)
```

Perbaikan: lakukan yang dikatakan pesannya.

<!-- en: ba259976ac -->
### `E0128` — Implementasi metode antarmuka tidak publik

Metode yang mengimplementasikan metode antarmuka bersifat `protected` atau `internal`. Pemanggilan lewat antarmuka tidak akan bisa mencapainya.

```onion
interface Greeter { def greet(): String }
class Impl conforms Greeter {
public:
  def this {}
protected:
  def greet(): String = "hi"   // E0128: greet() implements a method of Greeter, so it must be public
}
```

Perbaikan: pindahkan metodenya ke bagian `public:`, atau hapus `internal`. Kelas abstrak boleh mempertahankannya bila setiap subkelas konkret menimpanya dengan metode publik.

<!-- en: 9ba45f8e94 -->
### `E0129` — `match` yang dipakai sebagai nilai tidak punya kasus bawaan

`match` yang hasilnya dipakai (disimpan, dikembalikan, diteruskan) tidak punya `case _ =>`. Bila tidak ada kasus yang cocok, tidak akan ada nilai.

```onion
val r: String = v match { case 1 => "a" }   // E0129
```

Perbaikan: tambahkan `case _ => ...`. `match` atas tipe sealed yang mencantumkan semua kasus tidak memerlukannya (bila tidak lengkap, E0042).

Pola record yang melihat ke dalam komponen hanya mencakup nilai yang diterimanya. Pesannya menyebut satu yang terlewat:

```onion
record Flags(a: Boolean, b: Boolean)

val n: Int = flags match {     // E0129: not covered: Flags(false, _)
  case Flags(true, _) => 1
}
```

<!-- en: e463b90a6f -->
### `E0130` — Sebuah field dibiarkan tanpa nilai

Konstruktor dapat selesai tanpa memberi nilai pada field itu. Field itu kemudian akan terbaca sebagai `null`, atau sebagai `0` untuk `val`.

```onion
class User {
  val name: String        // E0130 when a constructor does not set it
  var nickname: String?   // fine: null is a value of String?
  var visits: Int         // fine: starts at 0
public:
  def this(name: String) {
    if name != "" { this.name = name }   // not set when name is ""
  }
}
```

Pemeriksaan ini mencakup setiap `val`, dan setiap `var` yang tipenya tidak mengizinkan `null`. Field `static` memerlukan nilainya pada deklarasi.

Perbaiki dengan salah satu cara ini:

- Beri nilainya pada deklarasi: `var name: String = ""`.
- Isi field-nya di setiap jalur setiap konstruktor. Jalur yang melempar exception tidak dihitung.
- Deklarasikan tipenya sebagai `T?` bila `null` memang nilai yang wajar bagi field itu.

<!-- en: fbd5976025 -->
### `E0099` — Enum homogen dengan parameter tipe

Enum homogen (tanpa kasus `case`) mendeklarasikan parameter tipe. Enum homogen dikompilasi menjadi `java.lang.Enum`, yang tidak boleh generik menurut JVM; hanya enum ADT (dengan kasus `case`, diterjemahkan menjadi antarmuka sealed dan record) yang boleh generik.

```onion
enum Color[T] { RED, GREEN }
// E0099: enum Color cannot take type parameters ...
```

Perbaikan: hapus parameter tipenya, atau susun ulang sebagai enum ADT (`case`) bila setiap kasus memang memerlukan argumen tipe sendiri.

<!-- en: 1f468a4d41 -->
### `E0100` — Alternatif yang mengikat nama dalam satu `case`

Sebuah `case` memisahkan pola dengan `|`, dan salah satunya mengikat nama: pola tipe, pola penguraian, pola ekspresi reguler, atau nama biasa. Alternatif lain akan membuat nama itu tanpa nilai.

```onion
enum Shape { case Circle(radius: Double); case Square(side: Double); case Triangle(base: Double, height: Double) }
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square | t: Triangle => false   // E0100: only Triangle's binding survives
    case _ => false
  }
}
isRound(new Square(2.0))   // would throw: class Square cannot be cast to class Triangle
```

Perbaikan: tulis satu `case` untuk masing-masing:

```onion
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square => false
    case t: Triangle => false
  }
}
```

Nilai biasa (`case 1 | 2 | 3 =>`) tidak masalah.

<!-- en: ff76f126c4 -->
### `E0101` — Jumlah parameter lambda salah

Jumlah parameter lambda berbeda dari jumlah pada tipe fungsi yang diharapkan. Pesannya memberi kedua jumlah dan tipe yang diharapkan.

```onion
val m = ["a": 1, "b": 2]
m.filter { e -> e.getValue() > 0 }      // E0101: Map's filter takes (key, value)
[1, 2].fold(0) { acc -> acc }           // E0101: fold's function takes (acc, element)
```

Perbaikan: tulis lambda dengan parameter yang diterima tipe fungsinya: `m.filter { k, v -> v > 0 }`, `[1, 2].fold(0) { acc, x -> acc + x }`.

<!-- en: fe5818d017 -->
### `E0069` — val lokal memerlukan nilai awal

`val` lokal dideklarasikan tanpa nilai awal (tanpa `= expr`). Berbeda dengan `var`, `val` tidak dapat diberi nilai belakangan, jadi `val` tanpa nilai awal hanya bisa membaca nilai nol bawaan JVM: itu bug, bukan nilai.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String   // E0069: x is never initialized
    IO::println(x)
    return 0
  }
}
```

Perbaikan: beri nilai awal pada deklarasinya (`val x: String = ...`), atau pakai `var` bila nilainya memang perlu diberikan belakangan. Field `val` yang diinisialisasi di konstruktor tidak terpengaruh.

<!-- en: a1d1642401 -->
## Kesalahan konstruktor

<!-- en: 99d650a73b -->
### `E0087` — Konstruktor sekunder harus mendelegasikan ke yang primer

Kelas ini punya konstruktor primer: daftar parameter, atau argumen pada `extends`. Sebuah `def this` di dalamnya tidak mendelegasikan ke konstruktor itu. Hanya konstruktor primer yang memanggil superkelas dan menyimpan parameter `val`/`var`.

```onion
class Point(val x: Int, val y: Int) {
public:
  def this(x: Int) { }   // E0087: must delegate — write `: this(x, 0)`
}
```

Perbaikan: tambahkan delegasinya: `def this(x: Int) : this(x, 0) { }`.

Satu `def this { ... }` tanpa parameter diizinkan. Ia berjalan setelah field diisi; yang kedua adalah E0087.

<!-- en: f19b908d54 -->
### `E0088` — Siklus delegasi konstruktor

Dua atau lebih konstruktor saling mendelegasikan dalam siklus, jadi tidak ada jalur yang mencapai konstruktor yang memanggil superkelas. Saat `new`, ini menjadi `StackOverflowError`.

```onion
class C {
public:
  def this(a: Int) : this("s") { }   // E0088
  def this(s: String) : this(1) { }
}
```

Perbaikan: buat satu konstruktor dalam siklus itu tidak mendelegasikan (atau, di kelas yang punya konstruktor primer, delegasikan ke yang primer).

<!-- en: 37275f48d7 -->
### `E0089` — Konstruktor di badan record atau enum

Record atau enum punya satu konstruktor, yang dibuat dari daftar komponen atau parameternya. Badannya tidak dapat mendeklarasikan yang lain.

```onion
record R(a: Int, b: Int) {
public:
  def this(a: Int) { }   // E0089
}
```

Perbaikan: pakai metode factory statis (`static def of(a: Int): R = new R(a, 0)`). Untuk memeriksa komponen record, tulis satu `def this { ... }` tanpa parameter dan tanpa `return`.

<!-- en: d18f2f6611 -->
### `E0090` — `this` sebelum delegasi konstruktor

Argumen `: this(...)` atau `extends B(...)` memakai `this` atau sebuah field. Pada saat itu objeknya belum ada.

```onion
class F(val x: Int) {
public:
  var seed: Int = 3
  def this : this(seed) { }   // E0090: `seed` is a field of the not-yet-built object
}
```

Perbaikan: berikan parameter atau konstanta. Lambda di sana boleh memakai `this`, karena ia berjalan belakangan.

<!-- en: 1c587532f1 -->
## Kesalahan alur kendali

<!-- en: 8b356543ec -->
### `E0048` — Break di luar perulangan

Sebuah `break` (berlabel atau tidak) berada di luar perulangan mana pun.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    break   // E0048: no enclosing loop
    return 0
  }
}
```

Perbaikan: pakai `break` hanya di dalam perulangan `while`, `for`, atau `foreach`.

<!-- en: 2f5b35350f -->
### `E0049` — Continue di luar perulangan

Sebuah `continue` (berlabel atau tidak) berada di luar perulangan mana pun.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    continue   // E0049: no enclosing loop
    return 0
  }
}
```

Perbaikan: pakai `continue` hanya di dalam perulangan `while`, `for`, atau `foreach`.

<!-- en: 4ea1d1bd5b -->
### `E0050` — Instans saat ini tidak tersedia dalam konteks statis

`this` dipakai di dalam metode `static`, yang tidak punya instans penerima.

```onion
class Test {
public:
  static def s(): Int { return this.hashCode() }   // E0050: s is static
  static def main(args: String[]): Int { return 0 }
}
```

Perbaikan: hapus `static`, atau berikan instansnya secara eksplisit sebagai parameter.

`super` di dalam metode `extension` juga E0050, dengan pesannya sendiri: penerimanya adalah `this`, jadi panggil metodenya pada `this`.

<!-- en: 6545da5cd9 -->
### `E0117` — `self` sudah ditiadakan

`self` dulu adalah ejaan kedua dari `this`. Ia sudah ditiadakan (RFC #2788), jadi setiap `self` adalah kesalahan ini. Sebuah berkas melaporkan semua pemakaian `self`-nya sekaligus. Dalam kode statis, E0117 menggantikan E0050.

```onion
class Counter {
  var n: Int
public:
  def this { self.n = 0 }   // E0117: write this.n
}
```

Perbaikan: tulis `this`. `onion migrate <path>` menulis ulang setiap `self` di berkas yang Anda sebutkan, termasuk yang di dalam `#{...}` pada string.

<!-- en: 346985323d -->
### `E0118` — Langkah blok do bukan nilai dari monad

Dalam blok `do[M]`, sisi kanan setiap `x <- e` dan setiap pernyataan biasa harus berupa nilai `M`. Kode ini sama apa pun tipe langkahnya (dulu langkah `void` adalah E0040 dan tipe lain E0005).

```onion
val r = do[Option] { x <- 42; yield x }   // E0118: 42 is an Int, not an Option
val s = do[Option] { x <- [1, 2]; yield x } // E0118: a List is another monad, not an Option
```

Langkah dari monad lain juga E0118: setiap blok `do` bekerja dalam satu monad.

Perbaikan: bungkus nilainya (`x <- Option::some(42)`), atau ikat nilai biasa dengan `val` di luar blok. Taruh efek samping di blok `yield`: `yield { println(".."); x }`.

<!-- en: c83cdcd676 -->
### `E0119` — `sum` memerlukan instans `Numeric` untuk tipe elemennya

`sum` berfungsi pada daftar yang tipe elemennya punya instans `Numeric`: `Int`, `Long`, `Double`, `Float`, `BigInteger`, dan `BigDecimal`. Tipe elemen lain (`Short`, `Number`, tipe buatan pengguna) adalah E0119. Dulu pesannya menyebut tipe bernama `instance` yang tidak ada.

```onion
val xs: List[Short] = [1 as Short]
xs.sum()   // E0119: sum needs a Numeric instance for Short
```

Perbaikan: `xs.sumBy { x -> x.doubleValue() }` untuk jumlah bertipe `Double`, atau deklarasikan `instance Numeric[Short] { ... }` setelah `import { onion.typeclass.Numeric }`.

<!-- en: 4e7aefe4e0 -->
### `E0058` — Label tidak ditemukan

`break`/`continue` berlabel menyebut label yang tidak terikat pada perulangan mana pun yang melingkupinya.

```onion
class Test {
public:
  static def main(args: String[]): void {
    foreach i: Int in 0..3 {
      break nosuch   // E0058: no enclosing loop labeled nosuch
    }
  }
}
```

Perbaikan: beri label pada perulangan tujuannya (`outer: foreach ... { break outer }`), atau betulkan ejaan labelnya.

<!-- en: 166a136a77 -->
## Kesalahan pencocokan pola

<!-- en: 53afec7fee -->
### `E0042` — Pencocokan pola tidak lengkap

`match` atas tipe sealed tidak mencakup semua kasus.

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape

shape match {
  case Circle(r) => println("circle")
  // missing Rect case → E0042
}
```

<!-- en: 00f71d3d40 -->
### `E0043` — Argumen bernama tidak dikenal

Pemanggilan memakai sintaks `name = value` untuk nama argumen yang tidak cocok dengan parameter mana pun dari metode, konstruktor, atau fungsi yang ditemukan.

```onion
class T {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, nope = 2) }   // E0043: f has no parameter named nope
}
```

Perbaikan: cocokkan ejaan nama argumennya dengan deklarasi tujuannya.

<!-- en: 31235725fc -->
### `E0044` — Argumen ganda

Parameter yang sama diikat dua kali dalam satu pemanggilan: misalnya oleh argumen bernama yang mengulang nama yang sudah dipakai sebelumnya dalam pemanggilan itu.

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, x = 2) }   // E0044: x is already bound
}
```

Perbaikan: hapus ikatan yang ganda.

<!-- en: eca6d47e80 -->
### `E0045` — Argumen posisional setelah argumen bernama

Pemanggilan menaruh argumen posisional setelah argumen bernama. Begitu pemanggilan mulai menamai argumen, setiap argumen sesudahnya juga harus bernama; bila tidak, tidak jelas parameter mana yang diisi nilai posisional itu.

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, 2) }   // E0045: 2 comes after a named argument
}
```

Perbaikan: beri nama semua argumen yang tersisa, atau pindahkan yang posisional ke depan.

<!-- en: 82b28f7ae2 -->
### `E0046` — Jumlah ikatan salah dalam pola penguraian

Deklarasi pengurai `val`/`var (a, b, ...)` (atau pola penguraian yang bersarang) menyebut jumlah variabel yang berbeda dari jumlah komponen record.

```onion
record Point(x: Int, y: Int)
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b, c) = new Point(1, 2)   // E0046: Point has 2 fields, 3 bindings given
    return 0
  }
}
```

Perbaikan: samakan jumlah ikatan dengan jumlah komponen record.

<!-- en: cfe613d755 -->
### `E0047` — Bukan tipe record

Deklarasi pengurai `val`/`var (a, b, ...) = expr` dipakai pada nilai yang tipenya bukan record, jadi tidak ada komponen untuk diikat menurut posisi.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b) = "not a record"   // E0047: String is not a record type
    return 0
  }
}
```

Perbaikan: uraikan nilai record, atau ikat seluruh nilainya dengan `val`/`var` biasa.

<!-- en: 642ae5ef31 -->
### `E0059` — Literal ekspresi reguler tidak sah

Literal `re"..."` (berdiri sendiri, dalam `match case`, atau dalam klausa `from re"..."`) bukan ekspresi reguler yang benar bentuknya. Literal ini divalidasi saat kompilasi, jadi pola yang salah tertangkap di sana alih-alih melempar `PatternSyntaxException` saat berjalan.

```onion
val p = re"(unclosed"   // E0059: invalid regular expression literal
```

Perbaikan: betulkan polanya.

<!-- en: ccfba498e0 -->
### `E0131` — Literal durasi tidak sah

Teks literal `duration"..."` bukan lama waktu.

```onion
val limit = duration"5 minutes"   // E0131
```

Perbaikan: tulis angka dengan satuan `w`, `d`, `h`, `m`, `s`, dan `ms`, dari besar ke kecil: `duration"5m"`, `duration"1h30m"`.

<!-- en: eb89a48646 -->
### `E0060` — Jumlah grup tangkapan dan ikatan tidak sama

Pola `case re"..." (b1, b2, ...)` (atau klausa `record ... from re"..."`) menyebut jumlah ikatan atau komponen yang berbeda dari jumlah grup tangkapan polanya.

```onion
"x" match {
  case re"(\d+)-(\d+)" (a) => a   // E0060: pattern has 2 groups, 1 binding given
  case _ => "no"
}
```

Perbaikan: samakan jumlah ikatan (atau komponen record) dengan jumlah grup tangkapan polanya.

<!-- en: c5e26879b8 -->
## Kesalahan parser

Kesalahan parser tidak membawa kode `E`; ia melaporkan token yang ditemui dan token yang diharapkan.

```
Test.on:2:10: Syntax error. Encountered "{", but expecting ";"
```

<!-- en: 4bd6ecef53 -->
## Peringatan

Berbeda dengan kode `E`, kode `W` secara bawaan tidak menggagalkan kompilasi (`--warn error` mengubahnya menjadi kesalahan) dan dapat ditekan satu per satu dengan `--Wno` (lihat [Kompilator](../tools/compiler.md#-wno-codes) untuk nama `--Wno` tiap kode).

Kode bertanda **(reserved)** (dicadangkan) sudah dideklarasikan dan dapat disebut dengan `--Wno`, tetapi belum ada fase kompilator yang melaporkannya, jadi ia tidak akan pernah muncul di log kompilasi.

| Kode | Arti |
|------|---------|
| `W0001` | variabel tidak dipakai |
| `W0002` | impor tidak dipakai (dicadangkan) |
| `W0003` | kode tidak terjangkau |
| `W0004` | fitur yang tidak dianjurkan lagi (dicadangkan) |
| `W0005` | variabel yang membayangi variabel lain |
| `W0006` | parameter tidak dipakai |
| `W0007` | blok kosong (dicadangkan) |
| `W0008` | cast yang berlebih (dicadangkan) |
| `W0009` | kemungkinan akses lewat null (dicadangkan) |
| `W0010` | konversi tipe yang tidak perlu (dicadangkan) |
| `W0011` | cast yang tidak diperiksa: `e as D` yang pemeriksaan saat berjalannya tidak dapat menguji argumen tipe D (`o as List[String]`) atau D yang berupa variabel tipe (`o as T`); cast ke atas, argumen yang semuanya `Object`, dan cast ke bawah yang argumennya mengikuti sumbernya (`ls as ArrayList[String]`) tidak menimbulkan peringatan |
| `W0012` | null diberikan ke tipe yang tidak boleh null |
| `W0013` | sintaks interpolasi string yang mencurigakan |
| `W0014` | pernyataan tingkat teratas diabaikan karena sebuah main didefinisikan |
| `W0015` | nilai platform yang boxed dibuka secara implisit menjadi primitif yang tidak boleh null |
| `W0016` | ada anotasi `@TailRecursive`, tetapi metode atau grup rekursi timbal baliknya tidak dapat dioptimalkan |
| `W0017` | `META-INF/onion/effect-table.txt` milik jar pustaka salah bentuk dan diabaikan seluruhnya (dilaporkan dengan jar dan barisnya) |
| `W0018` | tabel efek milik jar pustaka menyebut kelas di luar jar itu; entri-entri tersebut diabaikan |
| `W0019` | hasil metode builder yang tidak dapat diubah (`Http.Request.header`, ...) dibuang karena ditulis sebagai pernyataan, jadi pemanggilannya tidak melakukan apa-apa. Begitu pula salinan yang diubah dari `String`, `List`, nilai `java.time`, atau `BigDecimal`: `xs.sort()` dan `s.trim()` membiarkan `xs` dan `s` apa adanya |
| `W0020` | nama dan jumlah parameter metode `extension` persis sama dengan anggota yang sudah ada (milik sendiri atau warisan); anggota yang sudah ada selalu menang, jadi metode ekstensinya tidak pernah dipanggil |
| `W0021` | sebuah metode dapat melanggar `history`: pemecah menemukan contoh penyangkal (berupa peringatan, karena bisa bergantung pada bilangan bulat yang berputar, yang tidak pernah dicapai programnya) |
| `W0022` | kontrak sebuah Shape tidak diperiksa: tipe nilainya tidak dapat disampel |
| `W0023` | kompilasi tidak menjalankan sebuah predikat kontrak: efeknya melampaui `mutate` (ia mencetak, melakukan I/O, atau memanggil sesuatu yang `unknown`), atau ia tidak selesai dalam 10 detik; juga untuk `Shape` yang pemeriksaan pulang-perginya (`E0114`) akan menjalankan kode dengan efek seperti itu, atau tidak selesai tepat waktu |
| `W0024` | sebuah metode menulis field yang disebut `history`, dan tidak ada pemeriksaan yang memastikan apakah history itu masih berlaku: field-nya bukan `Int`, pemecah tidak memodelkan badan metodenya, penulisannya di dalam lambda, buktinya memerlukan `invariant` kelas (belum ada yang membuktikan invarian saat kompilasi, jadi konstruktor dapat melanggarnya), atau history-nya tidak berbentuk `x >= old(x)`, `x <= old(x)`, `x == old(x)`. Di sana tidak ada yang menjamin history itu |
| `W0025` | metode penimpa dapat melanggar kontrak yang diwarisinya: pemecah menemukan contoh penyangkal (berupa peringatan, karena bisa bergantung pada bilangan bulat yang berputar, yang tidak pernah dicapai programnya) |
| `W0026` | sebuah klausa kontrak tidak ditegakkan saat berjalan oleh `--contracts runtime`, beserta alasannya (berupa peringatan, agar klausa yang tidak dijaga tidak pernah luput diam-diam) |
| `W0027` | kontrak sebuah metode dipercaya, bukan diverifikasi (`@Trusted`): badannya tidak diperiksa dan pemanggilnya mengandalkannya; setiap pemakaian dicantumkan |
| `W0028` | sebuah metode dapat melanggar `ensures`-nya: pemecah menemukan nilai yang membuat badannya berakhir dengan klausa itu salah |
| `W0030` | metode tanpa `override` berbeda dari metode konkret warisan hanya pada `?` atau boxing (`dec(k: Int?)` di samping `Base.dec(k: Int)`, atau sebaliknya), jadi ia overload terpisah dan pemanggilan lewat tipe dasar menjalankan metode dasarnya. Penimpaan memakai tipe parameter yang persis sama dengan metode dasar: tambahkan `override` dengan tipe itu (`override def dec(k: Int)`), atau ganti nama metodenya agar tetap terpisah |
| `W0031` | impor wildcard (`import { totally.nonexistent.pkg.* }`) menyebut paket yang tidak berisi kelas apa pun di JDK, di classpath, atau di sumber. Periksa ejaannya, atau tambahkan jar-nya ke classpath. |
| `W0032` | tidak dilaporkan lagi. Kelas yang membaca `val` tingkat teratas kini selalu mendapatinya sudah terisi, dari berkas mana pun programnya dimulai. |
| `W0033` | tipe fungsi ditulis `Function1[A, B]` (atau `Function0[R]`, `Function2[A, B, R]`, ...) di posisi tipe. Tipenya sama dengan `A -> B`, `() -> R`, `(A, B) -> R`; tulis bentuk panahnya. `onion migrate` menulis ulang semuanya. Tidak dilaporkan untuk `onion.Function1[...]` yang ditulis lengkap atau di dalam `import`. |
| `W0034` | `split` milik `String` menerima ekspresi reguler, dan di sini diberi satu karakter khusus: `path.split(".")` tidak menghasilkan bagian apa pun, dan `split("\|")` memotong di antara dua huruf mana pun. Untuk memecah pada karakter itu sendiri, tulis `path.split(re"\.")`, yang juga menghasilkan `List`. |

<!-- en: bf2566f419 -->
## Semua kode diagnostik

Bagian-bagian di atas menjelaskan, dengan contoh, kode yang paling mungkin Anda temui. Tabel ini mencantumkan setiap kode `E` dan `I`, jadi kode yang terlihat di log kompilasi selalu dapat dicari; untuk kode `W`, lihat [Peringatan](#warnings) di atas.

| Kode | Arti |
|------|---------|
| `I0000` | kesalahan internal kompilator: bug di kompilator, bukan di program Anda |
| `E0000` | tipe … diharapkan, tetapi tipe … yang dipakai |
| `E0001` | operator … tidak dapat diterapkan pada tipe … |
| `E0002` | variabel tidak ditemukan |
| `E0003` | kelas tidak ditemukan |
| `E0004` | field ….… tidak ditemukan |
| `E0005` | metode yang dapat diterapkan untuk ….…(…) tidak ditemukan |
| `E0006` | metode ambigu |
| `E0007` | definisi variabel lokal … ganda |
| `E0008` | definisi kelas … ganda |
| `E0009` | definisi field ….… ganda |
| `E0010` | definisi metode ….…(…) ganda |
| `E0011` | definisi variabel global … ganda |
| `E0012` | definisi fungsi …(…) ganda |
| `E0013` | metode ….…(…) tidak dapat diakses dari kelas … |
| `E0014` | field ….… tidak dapat diakses dari kelas … |
| `E0015` | kelas … tidak dapat diakses dari kelas … |
| `E0016` | hubungan pewarisan yang memuat … bersifat siklis |
| `E0018` | kelas … punya pewarisan yang tidak sah: … |
| `E0019` | metode ….… tidak dapat dipanggil |
| `E0020` | metode ini tidak dapat mengembalikan nilai |
| `E0021` | konstruktor yang dapat diterapkan untuk …(…) tidak ditemukan |
| `E0022` | konstruktor ambigu |
| `E0023` | antarmuka diperlukan, tetapi tipe … yang dipakai |
| `E0025` | definisi konstruktor …(…) ganda |
| `E0026` | metode hasil pembuatan ….…(…) ganda |
| `E0027` | tipe … bukan tipe yang dapat di-boxing |
| `E0028` | diperlukan lvalue |
| `E0029` | definisi parameter tipe … ganda |
| `E0030` | tipe … tidak menerima argumen tipe |
| `E0031` | tipe … mengharapkan … argumen tipe, tetapi diberi … |
| `E0032` | argumen tipe … harus berupa tipe referensi |
| `E0033` | metode ….… tidak menerima argumen tipe |
| `E0034` | metode ….… mengharapkan … argumen tipe, tetapi diberi … |
| `E0035` | tabrakan tanda tangan JVM setelah penghapusan tipe: ….…… |
| `E0036` | tidak dapat memberi nilai ke val … |
| `E0037` | kelas … harus mengimplementasikan metode abstrak …(…) atau dideklarasikan abstract |
| `E0038` | tidak dapat membuat instans kelas abstrak … |
| `E0039` | metode …(…) tidak dapat menimpa metode final di … |
| `E0040` | tidak dapat memanggil metode … pada tipe primitif … |
| `E0041` | tipe … bukan tujuan pemanggilan metode yang sah |
| `E0042` | pencocokan pola tidak lengkap |
| `E0043` | nama parameter tidak dikenal: … |
| `E0044` | argumen ganda: … |
| `E0045` | argumen posisional setelah argumen bernama tidak diizinkan |
| `E0046` | jumlah ikatan salah dalam pola penguraian |
| `E0047` | … bukan tipe record atau tidak ada |
| `E0048` | break hanya diizinkan di dalam perulangan |
| `E0049` | continue hanya diizinkan di dalam perulangan |
| `E0050` | instans saat ini tidak tersedia dalam konteks statis |
| `E0051` | tipe hasil diperlukan untuk metode … |
| `E0052` | parameter lambda … harus menyebut tipe |
| `E0053` | alias tipe siklis terdeteksi: … |
| `E0054` | alias tipe ganda: … |
| `E0055` | fungsi … memerlukan badan |
| `E0057` | nilai parameter tipe … mungkin null dan anggotanya tidak dapat diakses langsung |
| `E0058` | label … tidak didefinisikan pada perulangan mana pun yang melingkupinya |
| `E0059` | literal ekspresi reguler tidak sah: … |
| `E0060` | pola ekspresi regulernya punya … grup tangkapan, tetapi diberi … ikatan |
| `E0061` | komponen record … bertipe …, yang tidak dapat diturunkan dari klausa `…` |
| `E0062` | komponen record … bertipe …, yang tidak dapat diserialisasi derive! |
| `E0063` | penanda derive! tidak dikenal `…` |
| `E0066` | tipe mentah … tidak diizinkan; tuliskan argumen tipenya (misalnya |
| `E0067` | metode … dapat mencapai akhir badannya tanpa mengembalikan … |
| `E0068` | metode …(…) bertanda override tetapi tidak menimpa metode apa pun di kelas dasar atau antarmuka milik … |
| `E0069` | val lokal … harus diinisialisasi pada deklarasinya |
| `E0070` | nilai bertipe … mungkin null dan anggotanya tidak dapat diakses langsung |
| `E0071` | … adalah variabel, bukan tipe |
| `E0072` | metode abstrak … tidak boleh punya badan (badannya akan diabaikan diam-diam) |
| `E0073` | Map (…) tidak dapat diiterasi langsung dengan foreach |
| `E0076` | format shape tidak dikenal `…` |
| `E0077` | tool `…` melakukan `…` di sini (memanggil …) tetapi tidak mendeklarasikannya |
| `E0078` | tool `…` mendeklarasikan kapabilitas `…` tetapi tidak ada apa pun di badannya yang dapat melakukannya |
| `E0079` | tool `…` punya kapabilitas tidak sah `…`: … |
| `E0081` | parameter tool tidak dapat dikonversi dari CLI |
| `E0082` | nama tool ganda `…` |
| `E0083` | klausa catch untuk … ini tidak pernah terjangkau: klausa catch sebelumnya untuk … sudah menanganinya |
| `E0084` | metode ekstensi …(…) ganda pada … |
| `E0085` | metode statis … harus punya badan |
| `E0086` | komponen record … ganda di … |
| `E0087` | kelas … punya konstruktor primer, jadi setiap `def this` harus mendelegasikan kepadanya |
| `E0088` | delegasi konstruktor di … tidak pernah mencapai konstruktor yang memanggil superkelas |
| `E0089` | record / enum tidak dapat mendeklarasikan `def this`: … sudah punya konstruktor kanonisnya |
| `E0090` | `this` dipakai dalam argumen delegasi konstruktor sebelum objek … ada |
| `E0091` | … adalah kelas, bukan variabel |
| `E0092` | tidak dapat membuat instans tipe primitif … dengan `new` |
| `E0093` | parameter `…` dan `…` milik `…` akan sama-sama menjawab flag baris perintah `--…` |
| `E0094` | parameter `…` milik `main` bertipe … yang tidak dapat dibaca dari argumen |
| `E0095` | `main` punya parameter String[] atau List, `…`, yang tidak berada di posisi yang didukung |
| `E0096` | metode abstrak … tidak boleh privat |
| `E0097` | instans … sudah didefinisikan (paling banyak satu instans diizinkan per (trait, tipe)) |
| `E0098` | enum … mencampur parameter bersama dengan kasus `case` |
| `E0099` | enum … tidak dapat menerima parameter tipe |
| `E0100` | `case` ini menggabungkan lebih dari satu pola tipe/penguraian/ekspresi reguler/ikatan dengan `,` |
| `E0101` | lambda ini menerima … parameter, tetapi tipe fungsi yang diharapkan … menerima … |
| `E0102` | blok extension untuk … sudah didefinisikan (gabungkan metode untuk tipe yang sama dalam satu blok) |
| `E0103` | `foreach (a, b) in ...` menelusuri entri Map, atau mengurai elemen yang berupa record, entri, daftar, atau array, tetapi ini … |
| `E0104` | …(): … tidak dapat menimpa ….…(): … (bila salah satu tipe hasilnya primitif, keduanya harus bertipe sama) |
| `E0105` | klausa `…` adalah kontrak, dan kontrak sedang dimatikan (kompilasi dengan `--contracts check`) |
| `E0106` | kontrak ini memanggil …, yang … (kontrak tidak boleh melakukan I/O atau menulis memori) |
| `E0107` | `old(...)` hanya diizinkan di `ensures` atau `history` |
| `E0108` | `history` ini bukan praurutan: … tidak sekaligus refleksif dan transitif |
| `E0109` | penulisan ini dapat melanggar history … pada … |
| `E0110` | `invariant` atau `history` menyebut field yang memuat objek yang dapat diubah, atau field seperti itu ditulis lewat objek lain |
| `E0111` | kelas dengan `invariant` atau `history` memperluas kelas Java |
| `E0112` | metode ini melanggar history … saat dijalankan dari … |
| `E0113` | predikat tertutup … bernilai … saat kompilasi menjalankannya |
| `E0114` | Shape … melanggar kontrak pulang-perginya |
| `E0115` | `super.…(...)` memanggil metode abstrak milik … |
| `E0116` | kelas … mewarisi metode default …(…) dari masing-masing …, dan tidak satu pun menimpa yang lain |
| `E0117` | `self` sudah ditiadakan; tulis `this` |
| `E0118` | sisi kanan `<-` (atau sebuah pernyataan) dalam blok do harus berupa nilai dari monad, tetapi ini … |
| `E0119` | `sum` memerlukan instans `Numeric` untuk tipe elemennya: Int, Long, Double, Float, BigInteger, dan BigDecimal berfungsi; untuk yang lain tulis `xs.sumBy { x -> x.doubleValue() }` |
| `E0120` | anotasi …: target tidak dikenal, retention tidak dikenal, atau tipe komponen atau nilai bawaan yang tidak diizinkan |
| `E0121` | enum … punya kasus `case`, jadi badannya hanya dapat mendeklarasikan metode |
| `E0122` | enum … hanya dapat punya shape json |
| `E0123` | di sini diharapkan …, tetapi ini …. Bentuknya: … |
| `E0124` | … belum diimpor; tambahkan `import syntax { … }` |
| `E0125` | tidak ada sintaks seperti itu untuk diimpor, atau … bisa berarti … atau … |
| `E0126` | definisi sintaks: pola atau templatnya tidak dapat berfungsi |
| `E0127` | pesan yang diberikan definisi sintaks dengan `error("...")` |
| `E0128` | metode …(…) di … mengimplementasikan metode antarmuka …, jadi harus publik |
| `E0129` | `match` ini dipakai sebagai nilai, jadi memerlukan `case _ =>` |
| `E0130` | field … dibiarkan tanpa nilai |
| `E0131` | "…" bukan lama waktu |

<!-- en: 73c9499ed9 -->
## Lihat juga

- [Spesifikasi bahasa](specification.md)
- [Pustaka standar](stdlib.md)
