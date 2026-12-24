<!-- en: 04553006dd -->
# Type Class

Type class memberi Onion *polimorfisme ad hoc*: Anda dapat membatasi generik pada operasi yang harus didukung sebuah tipe, dan kompilator menyediakan implementasi yang tepat pada setiap panggilan. Deklarasinya bergaya trait Rust, dengan `trait`, `instance`, dan batas konteks `[T: Trait]`.

<!-- en: 0115bf3540 -->
## Mendeklarasikan trait

`trait` menjelaskan operasi atas sebuah parameter tipe:

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
```

Trait boleh memiliki metode bawaan, sama seperti antarmuka:

```onion
trait Greeter {
  def name(): String
  def greet(): String = "Hi " + name()
}
```

<!-- en: 9f695a7b96 -->
## Menyediakan instance

`instance` mengimplementasikan trait untuk tipe konkret:

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def zero(): Integer = 0
  def plus(a: Integer, b: Integer): Integer = a + b
}
instance Numeric[Long] {
  def zero(): Long = 0L
  def plus(a: Long, b: Long): Long = a + b
}
```

Ada paling banyak **satu instance per `(trait, type)`** (koherensi). Bentuk primitif dan bentuk hasil boxing adalah tipe yang sama, jadi `Numeric[Int]` dan `Numeric[Integer]` adalah satu instance; mendeklarasikan keduanya adalah kesalahan. Aturan ini berlaku di seluruh program: `instance Numeric[Int]` kedua di `module` lain atau berkas lain adalah kesalahan yang sama (E0097).

Instance ditemukan jika dideklarasikan di modul kode yang memerlukannya, di modul trait, di modul tipe, atau di berkas tanpa baris `module`.

<!-- en: 2584ee1414 -->
## Generik dengan batasan

Tulis `[T: Numeric]` untuk mensyaratkan `T` memiliki instance `Numeric`. Di dalam isinya, panggil metode trait lewat `Numeric[T]::method(...)`:

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def zero(): Integer = 0
  def plus(a: Integer, b: Integer): Integer = a + b
}
instance Numeric[Double] {
  def zero(): Double = 0.0
  def plus(a: Double, b: Double): Double = a + b
}

def sum[T: Numeric](xs: List[T]): T {
  var acc: T = Numeric[T]::zero()
  foreach x: T in xs { acc = Numeric[T]::plus(acc, x) }
  return acc
}

def main(args: String[]): void {
  println(sum([1, 2, 3, 4]))     // => 10
  println(sum([1.5, 2.5, 3.0]))  // => 7.0
}
```

Pada setiap panggilan, kompilator menemukan instance untuk `T` yang disimpulkan dan meneruskannya untuk Anda; Anda tidak pernah perlu menyebutnya. Memanggil fungsi berbatasan untuk tipe tanpa instance adalah kesalahan kompilasi, bukan kegagalan saat berjalan.

Batas konteks dapat digabungkan dengan batas atas `extends`, dan boleh lebih dari satu: `[T extends Comparable[T]: Numeric]` atau `[T: Numeric, U: Numeric]`.

<!-- en: c16344623f -->
## Akses langsung ke instance konkret

`Trait[ConcreteType]::method(...)` dapat dipakai langsung, di luar generik mana pun:

```onion
trait Numeric[T] {
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def plus(a: Integer, b: Integer): Integer = a + b
}

def main(args: String[]): void {
  println(Numeric[Integer]::plus(3, 4))  // => 7
}
```

<!-- en: b35da45612 -->
## Fungsi berbatasan yang memanggil fungsi berbatasan

Fungsi berbatasan dapat memanggil fungsi lain dengan parameter tipe abstrak yang sama; instance-nya diteruskan otomatis:

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def zero(): Integer = 0
  def plus(a: Integer, b: Integer): Integer = a + b
}

def sum[T: Numeric](xs: List[T]): T {
  var acc: T = Numeric[T]::zero()
  foreach x: T in xs { acc = Numeric[T]::plus(acc, x) }
  return acc
}
def sumTwice[T: Numeric](xs: List[T]): T = Numeric[T]::plus(sum(xs), sum(xs))

def main(args: String[]): void {
  println(sumTwice([1, 2, 3]))  // => 12
}
```

<!-- en: 7fe042adf9 -->
## `Numeric` bawaan

Onion menyertakan satu trait, `onion.typeclass.Numeric[T]`, dengan `zero`, `one`, `plus`, dan `times`. Impor trait itu, dan instance di bawah ini tidak memerlukan deklarasi `instance`:

| Tipe | Instance | Catatan |
|---|---|---|
| `Int`, `Long` | eksak | luapan melempar `ArithmeticException` |
| `Double`, `Float` | titik mengambang | `Float` menjumlahkan dengan presisi float |
| `BigInteger`, `BigDecimal` | presisi sembarang | `BigDecimal` tidak pernah membulatkan |

```onion
import { onion.typeclass.Numeric }

def total[T: Numeric](xs: List[T]): T {
  var acc = Numeric[T]::zero()
  foreach x in xs { acc = Numeric[T]::plus(acc, x) }
  return acc
}

def main(args: String[]): void {
  println(total([3, 4]))        // => 7, an Int
  println(total([1.5, 2.0]))    // => 3.5
}
```

- Untuk tipe lain, tulis sendiri `instance Numeric[Short] { ... }` dengan keempat metodenya.
- Instance kedua untuk tipe dalam tabel, seperti `instance Numeric[Int]`, adalah E0097.
- Kode Java memperoleh instance dari `Numeric.forInt()`, `forLong()`, `forDouble()`, `forFloat()`, `forBigInteger()`, atau `forBigDecimal()`.
- `Stats::sum` belum memakainya (RFC #2760).

<!-- en: 1811f71962 -->
## Trait buatan Anda

Type class tidak terbatas pada bilangan; definisikan trait apa pun yang Anda perlukan:

```onion
trait Eq[T] {
  def eq(a: T, b: T): Boolean
}
instance Eq[Integer] {
  def eq(a: Integer, b: Integer): Boolean = a == b
}

def allSame[T: Eq](xs: List[T]): Boolean {
  if xs.size() < 2 { return true }
  val head: T = xs.get(0)
  foreach x: T in xs {
    if !Eq[T]::eq(head, x) { return false }
  }
  return true
}

def main(args: String[]): void {
  println(allSame([7, 7, 7]))  // => true
  println(allSame([7, 8, 7]))  // => false
}
```

<!-- en: dfd359a4ec -->
## Keterbatasan saat ini

Rilis pertama berfokus pada kasus yang umum:

- Trait dengan satu parameter (`trait C[T]`).
- Batas konteks pada fungsi dan metode (`def f[T: C]`); batas pada *kelas* generik (`class Box[T: C]`) dapat diurai tetapi belum diberlakukan.
- Metode trait dipanggil secara eksplisit lewat `Trait[T]::method(...)`; bentuk UFCS `value.method(...)` belum tersedia.
- Instance hanya untuk tipe konkret (`instance Numeric[Integer]`), bukan tipe berparameter (`instance Numeric[List[T]]`).
- `Numeric` adalah satu-satunya trait bawaan; belum ada `Eq`/`Ord` bawaan.
- Akses langsung ke trait dari paket lain, seperti `Numeric[Int]::zero()` untuk trait bawaan, saat ini adalah E0003 (#2962). Panggil dari fungsi berbatasan sebagai gantinya.
