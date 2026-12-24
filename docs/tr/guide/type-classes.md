<!-- en: 04553006dd -->
# Tip Sınıfları

Tip sınıfları Onion'a *geçici (ad hoc) çok biçimlilik* kazandırır: bir jeneriği, tipin desteklemesi gereken işlemlerle kısıtlayabilirsiniz; derleyici her çağrıda doğru gerçekleştirmeyi sağlar. Rust'ın trait'lerine benzer biçimde `trait`, `instance` ve `[T: Trait]` bağlam sınırıyla bildirilirler.

<!-- en: 0115bf3540 -->
## Trait bildirme

Bir `trait`, tip parametresi üzerindeki işlemleri tanımlar:

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
```

Trait, arayüz gibi varsayılan metotlar içerebilir:

```onion
trait Greeter {
  def name(): String
  def greet(): String = "Hi " + name()
}
```

<!-- en: 9f695a7b96 -->
## Örnek sağlama

Bir `instance`, somut bir tip için trait'i gerçekleştirir:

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

Her `(trait, type)` için en çok **bir örnek** vardır (tutarlılık). İlkel ve kutulanmış biçimler aynı tiptir; bu yüzden `Numeric[Int]` ile `Numeric[Integer]` tek örnektir ve ikisini de bildirmek hatadır. Kural tüm program için geçerlidir: başka bir `module` veya dosyadaki ikinci bir `instance Numeric[Int]` aynı hatadır (E0097).

Bir örnek; ona ihtiyaç duyan kodun modülünde, trait'in modülünde, tipin modülünde veya `module` satırı olmayan bir dosyada bildirilmişse bulunur.

<!-- en: 2584ee1414 -->
## Kısıtlı jenerikler

`T`'nin bir `Numeric` örneği olmasını istemek için `[T: Numeric]` yazın. Gövdede trait'in metotlarını `Numeric[T]::method(...)` ile çağırın:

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

Derleyici her çağrıda, çıkarılan `T` için örneği bulur ve sizin yerinize geçirir; ondan hiç söz etmezsiniz. Örneği olmayan bir tiple kısıtlı fonksiyon çağırmak, çalışma zamanı arızası değil, derleme hatasıdır.

Bağlam sınırını `extends` üst sınırıyla birleştirebilir ve birden çoğunu kullanabilirsiniz: `[T extends Comparable[T]: Numeric]` veya `[T: Numeric, U: Numeric]`.

<!-- en: c16344623f -->
## Somut örneğe doğrudan erişim

`Trait[ConcreteType]::method(...)`, jeneriklerin dışında da doğrudan çalışır:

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
## Kısıtlı fonksiyonları çağıran kısıtlı fonksiyonlar

Kısıtlı bir fonksiyon, aynı soyut tip parametresiyle bir başkasını çağırabilir; örnek kendiliğinden iletilir:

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
## Yerleşik `Numeric`

Onion; `zero`, `one`, `plus` ve `times` içeren tek bir trait'le gelir: `onion.typeclass.Numeric[T]`. Onu içe aktarın; aşağıdaki örnekler `instance` bildirimi istemez:

| Tip | Örnek | Not |
|---|---|---|
| `Int`, `Long` | kesin | taşma `ArithmeticException` fırlatır |
| `Double`, `Float` | kayan nokta | `Float`, float duyarlığında toplar |
| `BigInteger`, `BigDecimal` | sınırsız duyarlık | `BigDecimal` hiç yuvarlamaz |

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

- Başka bir tip için dört metodun tümünü içeren kendi `instance Numeric[Short] { ... }`'ınızı yazın.
- Tablodaki bir tip için ikinci bir örnek, örneğin `instance Numeric[Int]`, E0097'dir.
- Java kodu örneği `Numeric.forInt()`, `forLong()`, `forDouble()`, `forFloat()`, `forBigInteger()` veya `forBigDecimal()`'den alır.
- `Stats::sum` onu henüz kullanmıyor (RFC #2760).

<!-- en: 1811f71962 -->
## Kendi trait'leriniz

Tip sınıfları sayılarla sınırlı değildir; ihtiyaç duyduğunuz her trait'i tanımlayın:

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
## Şimdiki sınırlamalar

İlk sürüm yaygın durumlara odaklanır:

- Tek parametreli trait'ler (`trait C[T]`).
- Fonksiyon ve metotlarda bağlam sınırları (`def f[T: C]`); jenerik bir *sınıftaki* sınır (`class Box[T: C]`) ayrıştırılır ama henüz uygulanmaz.
- Trait metotları `Trait[T]::method(...)` ile açıkça çağrılır; UFCS biçimi `value.method(...)` henüz yoktur.
- Örnekler somut tipler içindir (`instance Numeric[Integer]`), parametreli tipler için değil (`instance Numeric[List[T]]`).
- `Numeric` tek yerleşik trait'tir; henüz yerleşik `Eq`/`Ord` yoktur.
- Başka paketteki bir trait'e doğrudan erişim, örneğin yerleşik olan için `Numeric[Int]::zero()`, şimdilik E0003'tür (#2962). Onu kısıtlı bir fonksiyondan çağırın.
