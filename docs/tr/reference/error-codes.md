<!-- en: 00bf233eb5 -->
# Onion Derleyicisi Hata Kodları

Onion derleme hatalarını değişmeyen kodlarla bildirir. Bu sayfa en yaygın kodları açıklar ve nasıl düzeltileceklerini önerir.

<!-- en: 5524f9afb0 -->
## İç hatalar

<!-- en: 3314a98f47 -->
### `I0000` — Derleyici iç hatası

Derleyicinin bir aşamasından beklenmeyen bir istisna çıktı. Bu, programınızda değil derleyicide bir hatadır. Lütfen kaynağı, hatayı yeniden üreten en küçük örneğe indirin ve bildirin.

<!-- en: c0a3d9009b -->
## Tip hataları

<!-- en: 2ad12e0615 -->
### `E0000` — Uyumsuz tip

Bir tip beklenen yerde başka tipte bir değer kullanıldı.

```onion
val x: Int = "hello"   // E0000: String where Int expected
```

Düzeltme: değeri açıkça dönüştürün, örneğin `Integer::parseInt(s)` ile. `T` beklenen yerde kullanılan null olabilen bir değer (`T?`) [`E0070`](#e0070--nullable-value-used-without-a-null-check) olur.

<!-- en: 1b63cbafde -->
### `E0001` — Uyumsuz işlenen tipi

Bir işleç, desteklemediği bir tipe uygulandı.

```onion
val b = true + 1   // E0001
```

<!-- en: b1b5297577 -->
### `E0066` — Ham genel tipe izin verilmez

Genel bir tip, tip argümanları olmadan kullanıldı. Onion ham genel tipleri yasaklar; tip argümanlarını açıkça yazın.

```onion
val xs: List = [1]        // E0066: raw List
val ok: List[Int] = [1]   // fixed
```

<!-- en: 1776eed498 -->
### `E0067` — Eksik return

Değer döndüren bir metodun blok gövdesi, değer döndürmeden bitebiliyor. Her yolda bir değer döndürün veya ifade gövdesi kullanın.

```onion
class C {
public:
  static def f(): Int { 5 + 10 }   // E0067: value is never returned
}
```

Düzeltmeler:
- Açık bir `return` ekleyin: `{ return 5 + 10 }`.
- İfade gövdesi kullanın: `def f(): Int = 5 + 10`.

<!-- en: 5dbc166ad4 -->
### `E0027` — Tip kutulanamaz

`void` tipinde bir ifade (`void` bir metodu çağırmanın sonucu), değer gereken bir yerde, örneğin dize birleştirmenin işleneni olarak kullanıldı. `void` tipinin kutulanmış biçimi yoktur; kutulanacak bir şey de yoktur.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a" + IO::println("b")   // E0027: IO::println returns void
    return 0
  }
}
```

Düzeltme: `void` bir çağrının sonucunu değer olarak kullanmayın; onu ayrı bir deyim olarak yazın.

<!-- en: 80a2a545f6 -->
### `E0028` — Atanabilir bir konum (lvalue) gerekir

Atamanın sol tarafı atanabilir bir konum (yerel değişken, alan veya dizi öğesi) değil; örneğin bir metot çağrısının sonucu ya da bir sabit.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    "a".length() = 3   // E0028: the left side isn't an assignable location
    return 0
  }
}
```

Düzeltme: bir değişkene, alana veya dizi öğesine atayın.

<!-- en: 2b86ccbae6 -->
### `E0036` — val değerine atama yapılamaz

`val` ile bildirilen bir ad, ilk atamasından sonra yeniden atandı (veya artırıldı ya da azaltıldı). Bu, bir yerel değişken veya kurucusunun dışından yazılan bir örnek alanı olabilir.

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

Düzeltme: değişmesi gerekiyorsa `var` olarak bildirin veya örnek `val` alanına yalnızca bir kez, kurucunun içinde atama yapın.

<!-- en: a9e08f9a7c -->
### `E0030` — Tip genel değil

Tip argümanı almayan bir tipe tip argümanları verildi.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String[Int] = null   // E0030: String takes no type arguments
    return 0
  }
}
```

Düzeltme: tip argümanlarını kaldırın (`String[Int]` değil, `String`).

<!-- en: 7506e97078 -->
### `E0031` — Tip argümanı sayısı uyuşmuyor

Genel bir tip, yanlış sayıda tip argümanıyla kullanıldı.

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

Uyuşmazlık null olabilen bir tip belirtiminin içinde yazıldığında da bildirilir, örneğin `val b: Box[String, String]? = null`.

<!-- en: 8e26e72290 -->
### `E0032` — Tip argümanı bir başvuru tipi olmalıdır

`void` tip argümanı olamaz. Şu anki söz dizimiyle bunu yazmanın yolu yoktur: `new Box[void]()` ve `type T = void` söz dizimi hatasıdır; bu yüzden bu kodu görmemeniz gerekir.

<!-- en: ca4fbcf9fb -->
### `E0033` — Metot genel değil

Bir çağrıda, tip argümanı almayan bir metoda tip argümanları verildi.

```onion
class Test {
public:
  static def main(args: String[]): Int { return "abc".length[String]() }   // E0033
}
```

Düzeltme: çağrıdan tip argümanlarını kaldırın (`"abc".length()`).

<!-- en: 6e26d4585f -->
### `E0034` — Metodun tip argümanı sayısı uyuşmuyor

Genel bir metodun çağrısı, yanlış sayıda açık tip argümanı verdi.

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
### `E0035` — Tip silme sonrası JVM imzası çakışması

İki aşırı yüklemenin parametre tipleri Onion'da farklı, JVM'de ise aynı. Genel tipler silinir; bu yüzden `List[String]` ve `List[Integer]` orada aynı tiptir.

```onion
class C {
public:
  def this {}
  def f(x: java.util.List[String]): Int = 1
  def f(x: java.util.List[Integer]): Int = 2   // E0035: both erase to f(List)I
}
```

Düzeltme: aşırı yüklemelerden birine farklı sayıda parametre veya başka bir sınıf verin ya da ikisini tek bir metotta birleştirin.

<!-- en: 9e66fdcb0d -->
## Çözümleme hataları

<!-- en: 0631ffd10c -->
### `E0002` — Değişken bulunamadı

Kullanılan yerel değişken kapsamda yok. Derleyici, mümkünse benzer adlar önerir.

```onion
val userName = "ok"
println(usrName)   // E0002, suggests userName
```

<!-- en: 515520e2e5 -->
### `E0003` — Sınıf bulunamadı

Bir tip adı çözümlenemedi. Yazımı ve içe aktarmaları denetleyin.

```onion
val xs = new ArrayLst[String]()   // E0003, suggests ArrayList
```

Bir `extension` bloğu, tip parametrelerini anahtar sözcükten sonra bildirir. Orada bildirilmeyen bir tip argümanı, sıradan bir tip başvurusu olarak çözümlenir:

```onion
extension List[T] {               // E0003: T is not declared
  def second: T = this[1]
}

extension[T] List[T] {            // OK
  def second: T = this[1]
}
```

Tanılama, iki yazımı da gösteren bir ipucu ekler: her `List` için `extension[T] List[T] { ... }`, tek bir somut örnekleme için `extension List[Int] { ... }`.

<!-- en: 5a05a09e39 -->
### `E0004` — Alan bulunamadı

Hedef tipte bu adda bir alan yok. Yazımı ve alanın görünürlüğünü denetleyin.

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
### `E0005` — Metot bulunamadı

Çağrıya uyan metot yok. Ad başka argüman tipleriyle varsa, ileti kullanılabilir imzaları listeler. Çağrının ulaşabileceği bir metodun adı benziyorsa, ileti onu önerir.

Yalnızca tek bir imza kastedilmiş olabilirse bir ipucu, hangi argümanın tipinin yanlış olduğunu, hangisinin eksik olduğunu veya argümanların fazla olduğunu söyler. `E0021` aynısını kurucu için yapar.

<!-- en: 08969cb260 -->
### `E0006` — Belirsiz metot

İki aşırı yükleme çağrıya eşit derecede uygulanabiliyor ve hiçbiri diğerinden daha özgül değil. Bunun nedeni çoğu zaman, bir argümanın statik tipinin (örneğin `null` veya ortak bir üst tip) birbiriyle ilgisiz birden çok parametre tipine uymasıdır.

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

Düzeltme: argümanı dönüştürerek aşırı yüklemeyi belirleyin (`foo(null as A)`) veya aşırı yüklemelerden birini yeniden adlandırıp ya da birleştirip tek aday bırakın.

<!-- en: f878bac269 -->
### `E0011` — Genel değişken iki kez tanımlandı

`static` gibi bir belirteç olsun olmasın, iki üst düzey `var`/`val` bildirimi aynı adı taşıyor.

```onion
static var x: Int = 1
static var x: Int = 2   // E0011: x already defined
```

<!-- en: a54b867d99 -->
### `E0012` — Fonksiyon iki kez tanımlandı

İki üst düzey `def` fonksiyonunun hem adı hem parametre tipleri aynı. Farklı parametre tipleriyle aşırı yükleme yine serbesttir.

```onion
def foo(x: Int): Int { return x }
def foo(x: Int): Int { return x + 1 }   // E0012: foo(Int) already defined

def bar(x: Int): Int { return x }
def bar(x: String): String { return x }   // fine: different parameter types
```

<!-- en: bd86b73700 -->
### `E0013` — Metoda erişilemiyor

`private` (veya görünürlüğü yetersiz olan) bir metot, kurucu ya da statik metot, onu görebilen sınıfın dışından çağrıldı.

```onion
class C {
private:
  static def s(): Int = 1
}
def main(args: String[]): void { IO::println(C::s()) }   // E0013
```

`internal` bir metot yalnızca kendi modülünde, erişim belirteci olmayan bir Java metodu ise yalnızca paketinin adını taşıyan modülden çağrılabilir. Başka her yerden ikisi de E0013 olur.

<!-- en: 63f2415443 -->
### `E0014` — Alana erişilemiyor

Genel olmayan bir alan, onu bildiren sınıfın dışından okundu veya yazıldı.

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
### `E0015` — Sınıfa erişilemiyor

Statik tipi başka bir modülde bildirilmiş `internal` bir sınıf olan bir değerin üyesi seçildi. Erişim modül düzeyindedir: `internal` bir sınıf yalnızca onu bildiren modülde (sınıf adından önceki noktalı önek) görünür.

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

Böyle bir sınıfın adını yazmak da E0015 olur (`new Hidden()`, `val h: Hidden`); genel olmayan bir Java sınıfının adını başka bir paketten yazmak da öyledir.

Aynı kod, `private:` bölümündeki iç içe bir tipin, onu çevreleyen en dıştaki tipin dışında adlandırılmasını da bildirir:

```onion
class Outer {
private:
  record Secret(n: Int)
}
val s = new Outer.Secret(1)   // E0015: Secret is private to Outer
```

<!-- en: eee40cc424 -->
### `E0016` — Döngüsel kalıtım

Bir sınıfın veya arayüzün üst tip zinciri (`extends`/`conforms`), doğrudan ya da ara bir tip üzerinden kendine dönüyor.

```onion
class A extends B {
}
class B extends A {   // E0016: A -> B -> A cyclicity
}
```

Düzeltme: döngüyü kırın; ikisinden biri diğerini genişletmemelidir.

<!-- en: ac45a89506 -->
### `E0018` — Geçersiz kalıtım

Bir sınıf veya arayüz, `extends`/`conforms` ile kullanmasına izin verilmeyen bir üst tip belirtiyor: üst tip `final` olabilir, arayüz konumunda bir sınıf (veya tersi) bulunabilir ya da üst tip `sealed` olup başka yerde derlenmiş olabilir. Bir lambda da sealed bir arayüzü gerçekleyemez.

```onion
class A extends java.lang.String { public: def this {} }   // E0018: String is final
```

Düzeltme: `final` olmayan bir sınıfı genişletin ya da `conforms` sözcüğünü yalnızca arayüzlerle, `extends` sözcüğünü yalnızca bir sınıfla kullanın.

<!-- en: c3265b83e1 -->
### `E0019` — Geçersiz metot çağrısı

`static` bir metot, sınıfın kendisi yerine bir örnek üzerinden (`obj.m(...)` veya `obj?.m(...)`) çağrıldı.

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

Düzeltme: sınıf üzerinden çağırın: `A::s()`.

<!-- en: d20cdcdd83 -->
### `E0071` — Örnek üzerinde statik çağrı

`s` bir tip değil yerel bir değişkenken `s::m()` yazıldı; bu, Java ve Kotlin'deki `::` söz dizimini örneklerde kullanma alışkanlığıdır. Derleyici, genel bir "tip bulunamadı" iletisi yerine düzeltmeyi gösterir.

```onion
class Test {
public:
  static def main(args: String[]): void {
    val s: String = "hi"
    IO::println(s::length())   // E0071: s is a variable, not a type
  }
}
```

Düzeltme: örnek çağrısı için `.` kullanın (`s.length()`); `::` yalnızca bir tipin statik üyeleri içindir. Bir yerel değişkenle aynı adı taşıyan gerçek bir tip yine doğru çözümlenir; bu hata yalnızca `::` bir değişkene uygulandığında verilir.

<!-- en: d28529afef -->
### `E0091` — Sınıf değer olarak kullanıldı

Değer beklenen bir yerde, genellikle bir `.` öncesinde, sınıf adı kullanıldı. `E0071` hatasının tersidir.

```onion
static def main(args: String[]): void {
  IO::println(System.currentTimeMillis())   // E0091: System is a class, not a variable
}
```

Düzeltme: statik bir üye için `::` kullanın (`System::currentTimeMillis()`). `.` bir örneğin üyeleri içindir.

<!-- en: 910411e56c -->
### `E0092` — İlkel tipin örneği oluşturulamaz

`new`, ilkel bir tipe (`Int`, `Long`, `Double`, `Boolean`, `Byte`, `Short`, `Char`, `Float`) uygulandı.

```onion
static def main(args: String[]): void {
  val d = new Double(1.5)   // E0092: Double is primitive, not a class
}
```

Düzeltme: sabiti yazın (`val d = 1.5`). Nesne gereken yerde kutulama otomatiktir. Sarmalayıcı sınıflar `JByte`, `JShort`, `JCharacter`, `JInteger`, `JLong`, `JFloat`, `JDouble` ve `JBoolean` sınıflarıdır.

<!-- en: e2c59631e7 -->
### `E0020` — Değer döndürülemez

Dönüş tipi `void` olmayan bir metotta yalın bir `return;` var veya değer beklenen yerde bir `return`, `void` tipinde bir ifade veriyor.

```onion
class Test {
public:
  static def f(): Int { return }   // E0020: f must return an Int
  static def main(args: String[]): Int { return 0 }
}
```

Düzeltme: bildirilen tipte bir değer döndürün (`return 0`) veya metodun dönüş tipini `void` yapın.

<!-- en: 945c18c891 -->
### `E0021` — Kurucu bulunamadı

Argümanlara uyan kurucu yok. Derleyici, kullanılabilir kurucuları listeler.

<!-- en: 8cd040d089 -->
### `E0022` — Belirsiz kurucu

İki kurucu aşırı yüklemesi bir `new` çağrısına eşit derecede uygulanabiliyor. Bunun nedeni çoğu zaman, bir argümanın statik tipinin (örneğin `null`) birbiriyle ilgisiz birden çok parametre tipine uymasıdır.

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

Düzeltme: argümanı dönüştürerek aşırı yüklemeyi belirleyin (`new C(null as String)`) veya kuruculardan birini değiştirip ya da birleştirip tek aday bırakın.

<!-- en: a77751308b -->
### `E0023` — Arayüz gerekir

Arayüz tipi gerektiren bir konuma (`forward` ile devredilen bir alanın bildirilen tipi veya `{ ... }` kapanış sabitinin hedef tipi) arayüz olmayan bir tip, örneğin bir sınıf verildi.

```onion
class A {
  forward val x: String   // E0023: String is a class, not an interface
public:
  def this { x = "a" }
}
```

Düzeltme: alanı veya hedefi bir arayüz tipiyle bildirin ya da devretme gerçekten gerekmiyorsa `forward` sözcüğünü kaldırın.

<!-- en: 6e193d5afd -->
### `E0037` — Gerçeklenmemiş soyut metot

Bir sınıf, `conforms` ile uyduğu arayüzün (veya `extends` ile genişlettiği soyut sınıfın) bildirdiği soyut bir metodu gerçeklemiyor ve kendisi de `abstract` olarak bildirilmemiş.

```onion
interface I { def m(): Int }
class A conforms I {   // E0037: A must implement m() or be declared abstract
public:
  def this {}
}
```

Düzeltme: eksik metotları gerçekleyin veya sınıfı `abstract` olarak bildirin.

<!-- en: 17173b592d -->
### `E0038` — Soyut sınıfın örneği oluşturulamaz

Bir `new` ifadesi, kendi soyut metotları olsun olmasın `abstract` olarak bildirilmiş bir sınıfı hedefliyor.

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

Düzeltme: bunun yerine somut bir alt sınıfın örneğini oluşturun.

<!-- en: 6ffe46f5a9 -->
### `E0039` — final metot geçersiz kılınamaz

`override` ile işaretlenen bir metot, üst sınıfının `final` olarak bildirdiği bir metodu hedefliyor.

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

Düzeltme: `override` sözcüğünü kaldırın veya geçersiz kılmak gerçekten isteniyorsa üst sınıfın metodundan `final` sözcüğünü kaldırın.

<!-- en: 2cc5877bd4 -->
### `E0068` — Geçersiz kılınacak metot bulunamadı

`override` ile işaretlenen bir metot aslında hiçbir şeyi geçersiz kılmıyor: üst tip zincirindeki hiçbir sınıf veya arayüz o adda (ve imzada) bir metot bildirmiyor.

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

Düzeltme: metodun adını veya imzasını geçersiz kılınana uyacak biçimde düzeltin ya da yeni bir metotsa `override` sözcüğünü kaldırın.

<!-- en: 739ae71fad -->
### `E0072` — Gövdesi olan soyut metot

Açıkça `abstract` olarak bildirilen bir metodun gövdesi de var. `abstract` ile gövde birbiriyle çelişir; derleyici gövdeyi sessizce atmak yerine bunu reddeder.

```onion
abstract class B {
public:
  abstract def foo(): Int { return 99 }   // E0072: abstract method cannot have a body
}
```

Düzeltme: gövdeyi korumak için `abstract` sözcüğünü kaldırın (somut metot) veya soyut bırakmak için gövdeyi kaldırın. Bir arayüzün varsayılan metodu (`abstract` sözcüğü olmayan, gövdeli metot) bundan etkilenmez.

<!-- en: 125af1186a -->
### `E0040` — İlkel tip üzerinde metot çağrılamaz

Metot çağrısının hedef ifadesi `void` tipinde; genellikle hiçbir şey döndürmeyen bir çağrının sonucuna doğrudan başka bir çağrı eklenmiştir.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    IO::println("a").toString()   // E0040: println returns void
    return 0
  }
}
```

Düzeltme: iki çağrıyı ayrı deyimlere bölün.

<!-- en: 100a2c6d31 -->
### `E0041` — Geçersiz metot çağrısı hedefi

Bir metot çağrısının (veya `[...]` ile indekslemenin) hedefi, tipi alıcı olamayacak bir ifade: örneğin açılmamış, null olabilen sınıf tipinde bir değer (`T?`) veya somut üst sınırı olmayan bir joker tip.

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

Düzeltme: önce `null` olasılığını dışlayın (`if b != null { ... }`, `b ?: default` veya `b?.method()`/`b?[...]`); böylece alıcının belirli ve null olamayan bir tipi olur.

<!-- en: 87d02d73c4 -->
### `E0061` — `from re"..."` veya `shape` yan tümcesinin desteklemediği record bileşeni tipi

Metni record'a okuyan bir yan tümce, okuyamadığı bir bileşen tipiyle karşılaştı.

```onion
record Inner(x: Int)
record R(a: String, b: Inner) from re"(\S+) (\S+)"   // E0061: Inner is not a supported component type
```

| Yan tümce | Okuduğu bileşen tipleri |
|---|---|
| `from re"..."`, `shape name = re"..."`, `shape name = config` | `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`; bir enum; bir `java.time` değeri; `BigDecimal`, `BigInteger`, `UUID`, `URI`; ve bunların `T?` biçimi |
| `shape name = json`, `yaml`, `toml` | aynıları; kendi böyle bir shape'i olan bir record; bunların `List[T]` ve `Map[String, T]` biçimleri; ve bunların `T?` biçimi |

Bulunmayan bir `T?` bileşeni `null` olur. Şunlar her yan tümcede E0061 olur: başka anahtarları olan bir `Map`, bir dizi, `List[List[S]]`, `List[S?]` ve shape'i olmayan bir record:

```onion
record Inner(x: Int)                                   // no json shape
record R(a: String, b: Inner) { shape doc = json }     // E0061: shape doc = json cannot read Inner
```

Bir record'un bütün shape'leri aynı bileşenleri okur. Bu yüzden `List[String]` içeren bir record'un regex shape'i de olamaz. İleti, başarısız olan yan tümceyi belirtir.

Düzeltme: tablodaki bir tipi kullanın veya iç içe record'a kendi `shape doc = json` yan tümcesini verin.

<!-- en: 060bb28f85 -->
### `E0062` — `derive!` için desteklenmeyen record bileşeni tipi

`derive!(Json)` ve `derive!(Yaml)`, tek bir değer olan bileşenleri okur ve yazar: `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, bir enum, bir `java.time` değeri, `BigDecimal`, `BigInteger`, `UUID`, `URI` ve bunların `T?` biçimi.

```onion
record Inner(z: Int)
record Bad(a: String, b: Inner) derive!(Json)   // E0062: Inner cannot be serialized
```

Bir `T?` bileşeni, eksik bir anahtarı veya `null` değerini `null` olarak okur ve geri `null` yazar. Yanlış tipteki bir değer yine bütün record'u başarısız kılar:

```onion
record Person(name: String, nickname: String?) derive!(Json)
Person::fromJson("{\"name\": \"Ko\"}")                 // ok: nickname() is null
Person::fromJson("{\"name\": \"Ko\", \"nickname\": 5}") // null: nickname present as a number
```

Düzeltme: yukarıdaki listeden bir tip kullanın. Listeler ve iç içe record'lar için `derive!` yerine `shape doc = json` kullanın.

<!-- en: 9f1941d6d1 -->
### `E0063` — Bilinmeyen `derive!` işareti

`derive!(...)`, derleyicinin gerçeklemediği bir biçimi adlandırıyor. Desteklenen işaretler `Json` ve `Yaml`; tek başlarına veya birlikte `derive!(Json, Yaml)` olarak yazılabilir.

```onion
record U(a: String) derive!(Bogus)   // E0063: unknown derive! marker Bogus
```

Düzeltme: `derive!(Json)`, `derive!(Yaml)` veya `derive!(Json, Yaml)` kullanın ya da yan tümceyi kaldırın.

<!-- en: 473176fc53 -->
### `E0086` — Yinelenen record bileşeni

Bir record'un iki bileşeni aynı adı taşıyor.

```onion
record R(a: Int, a: Int)   // E0086: duplicated record component a in R
```

Düzeltme: birini yeniden adlandırın.

<!-- en: 2378ff4fa3 -->
### `E0073` — Map doğrudan gezilemez

`foreach`, bir diziyi veya `iterator()` metodu olan bir şeyi gezer; `Map` ikisi de değildir.

```onion
val m = ["a": 1]
foreach k: String in m { println(k) }   // E0073
```

Girdileri parçalama biçimiyle gezin veya bir görünüm seçin:

```onion
foreach (k, v) in m { println(k + "=" + v) }
foreach k: String in m.keySet() { println(k) }
```

<!-- en: 530349b5f7 -->
### `E0076` — Bilinmeyen shape biçimi

Bir `shape name = <format>` yan tümcesi, derleyicinin bilmediği bir belge biçimini adlandırıyor. Tahmin etmek, sessizce hiçbir şey okumayan bir shape üretirdi; bu yüzden desteklenenleri listeleyen bir hatadır.

```onion
record Pt(x: Int, y: Int) {
  shape doc = xml      // E0076: supported formats are json, yaml, toml, config
}
```

Satır içi bir örüntü için `shape name = re"..."` yazın.

<!-- en: bd1e29e83a -->
## Yetenek hataları

Bir `tool` bildirimi, `requires { ... }` yan tümcesiyle bir sınır çizer. Derleyici bütün gövdenin etkilerini (sıradan fonksiyonlar üzerinden dolaylı olanlar dahil) çıkarır ve bildirimle karşılaştırır.

<!-- en: 506f57cf61 -->
### `E0077` — Tool, bildirilmemiş bir etki yapıyor

Gövde, `requires` yan tümcesinin kapsamadığı bir etki yapıyor. Tanılama eksik etkiyi, çağrılanı ve çağrının yerini belirtir.

```onion
tool sneaky(src: String, dst: String): void
  requires { read(src) }
{
  Files::writeText(dst, Files::readText(src))   // E0077: performs `write` (writeText)
}
```

Etkiyi programın daha derindeki bir fonksiyonu yapıyorsa, ileti ona giden çağrıları gösterir; örneğin `calling app.Report.save -> onion.Files::writeText`.

Düzeltme: eksik yeteneği ekleyin: `requires { read(src), write(dst) }`.

<!-- en: 426bd26ef8 -->
### `E0078` — Gövdenin yapamayacağı bir yetenek bildirildi

`requires` içindeki bir yetenek kullanılmıyor: gövdede onu yapan hiçbir şey yok. Dürüst bir sınır yalnızca gerçekten olanı listeler.

```onion
tool overclaim(src: String): String
  requires { read(src), net }   // E0078: `net` is unused
{
  return Files::readText(src)
}
```

Düzeltme: kullanılmayan yeteneği kaldırın.

<!-- en: 124a0adf71 -->
### `E0079` — Geçersiz yetenek girdisi

Bir `requires` girdisi geçerli bir yetenek değil: bilinmeyen bir etki adı, argüman almayan bir etkiye verilen argüman veya tool'un parametrelerinden birinin adı olmayan bir argüman.

```onion
tool t(): Int requires { teleport } { return 0 }
  // E0079: `teleport` is not an effect

tool t2(x: String): Int requires { console(x) } { IO::println(x); return 0 }
  // E0079: `console` does not take a parameter argument

tool t3(src: String): String requires { read(nope) } { return Files::readText(src) }
  // E0079: `nope` does not name a parameter
```

Etki sözlüğü `read write net exec env clock rand console unknown` sözcüklerinden oluşur; yalnızca `read`, `write`, `net` ve `exec` parametre argümanı alır.

<!-- en: 9d132cf860 -->
## Null güvenliği hataları

<!-- en: 9cbdf1d028 -->
### `E0057` — Tip parametresi null olabilir

Yalın bir `[T]` tip parametresi, null olabilen bir tiple örneklenebilir; bu yüzden null denetimi veya null olamayan bir sınır olmadan üyelerine doğrudan erişilemez.

```onion
class Box[T] {
public:
  def size(x: T): Int = x.toString().length()   // E0057
}
```

Düzeltmeler:
- `?.` / `?:` / `if x != null` kullanın.
- Null olamayan bir sınır bildirin: `class Box[T extends Object]`.

<!-- en: 8124d25ebf -->
### `E0070` — Null olabilen değer, null denetimi olmadan kullanıldı

Null olabilen tipte bir değer (`T?`), `null` kabul edilmeyen bir yerde null denetimi yapılmadan kullanıldı.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String? = "abc"
    return x.length   // E0070: x may be null
  }
}
```

Şu yollardan biriyle düzeltin:

- güvenli erişim için `?.` veya `?[`
- varsayılan vermek için `?:`
- null olmadığını ileri sürmek için `!!`
- önce bir denetim: `if x != null { ... }`

Bu kod, null olabilen bir değerin şu kullanımlarını kapsar:

| Kullanım | Örnek |
|---|---|
| üye erişimi, indeksleme | `x.length`, `b[i]`, `b[i] = v` |
| bir işlenen | `n + 1`, `-n`, `n++`, `n += 1` |
| bir koşul veya `match` koruması | `Boolean?` ile `if flag { }` |
| bir `foreach` koleksiyonu, bir aralık sınırı, bir dizi boyutu | `foreach x in xs { }`, `1..n`, `new Int[n]` |
| parçalama | `val (a, b) = p` |
| her şeyi kabul eden bir örüntü yoksa, bir `match` değeri | `s match { case "a" => 1 }` |
| `throw` veya bir `try` kaynağı | `throw e`, `try (val r = res) { }` |
| tipin null olamadığı yerde atama, ilklendirme veya döndürme | `val s: String = name` |

`catch e: E?` de E0070 olur. Yakalanan bir istisna asla null değildir; `?` işaretini kaldırın.

**Üst düzey bir `var`:** değişkene bir fonksiyon veya lambda da atama yapıyorsa null denetimi işe yaramaz. Denetimden sonra yeniden `null` olabilir:

```onion
var s: String? = "hi"
def clear(): void { s = null }
if s != null {
  IO::println(s.length)   // E0070
}
```

Önce onu bir `val` değerine kopyalayın (`val t = s`) ve `t` değerini denetleyin.

<!-- en: 3efb4700d6 -->
### `E0081` — Tool parametresi komut satırından okunamıyor

Bir `tool`'un komut satırı parametrelerinden gelir; bu yüzden her biri bir argümandan okunabilmelidir.

```onion
record P(x: Int)

tool takeRec(p: P): Int requires { console } { IO::println("" + p.x()); return 0 }
// E0081: parameter `p` has type P, which cannot be read from an argument.
//        Supported: String, Int, Long, Double, Float, Boolean, Short, Byte,
//        an enum of the same module, or a List of these.
```

`String[]` de E0081 olur: `List[String]` yazın. Varsayılanı olmayan bir liste kalan bütün argümanları alır, bu yüzden son zorunlu parametre olmalıdır. Varsayılanı varsa yinelenebilen bir seçenektir:

```onion
tool greet(names: List[String], titles: List[String] = []) requires { console } {
  foreach n in names { println("Hello, " + (titles + [n]).join(" ")) }
}
// $ onion greet.on ann bob --titles Dr.
```

<!-- en: 0fed4b0d9c -->
### `E0082` — Yinelenen tool adı

İki `tool` aynı adı taşıyor. Fonksiyonların aşırı yüklenmesi sorun değildir, ama komut satırı bir tool'u **yalnızca adıyla** seçer. Bu yüzden ikincisi asla çağrılamaz ve `--contract` ikisini de ayırt edilemeyecek biçimde aynı adla listeler.

```onion
tool same(a: Int): Int requires { console } { IO::println("A"); return 0 }
tool same(b: String): Int requires { console } { IO::println("B"); return 0 }
// E0082: duplicate tool name `same`.
```

<!-- en: f0f707e8c3 -->
### `E0093` — İki parametre aynı komut satırı bayrağına yanıt veriyor

Bir `def main` otomatik CLI'sinin veya bir `tool`'un bayrak parametresi, hem kendi adıyla hem kebab-case olarak kabul edilir (`makeSample`, `--makeSample` ve `--make-sample` ile verilebilir). İki bayrak parametresinin bir yazımı ortaksa, biri asla ayarlanamaz; bu yüzden ikincisi derleme zamanında bildirilir.

```onion
def main(parseURL: Int = 1, parseUrl: Int = 2): void { IO::println(parseURL + parseUrl) }
// E0093: parameters `parseURL` and `parseUrl` of `main` would both answer to the
//        command-line flag `--parse-url`.
```

Birini yeniden adlandırın. Konumsal parametrelerin (varsayılanı olmayanların) bayrağı yoktur ve denetlenmezler.

<!-- en: e855469fd9 -->
### `E0094` — `main` parametresinin tipi otomatik CLI tarafından okunamıyor

Otomatik CLI kullanan üst düzey bir `main` parametresinin tipi; desteklenen bir skaler (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`), aynı modülün bir enum'u veya bunların bir `List`'i değil. `String[]` son parametre olarak kabul edilir.

```onion
def main(name: String, count: Int = 3, opts: Map[String, String] = [:]): Int {
  return 0
}
// E0094: `main` cannot derive a command line: parameter `opts` has type
//        Map[String,String], which cannot be read from an argument.
```

Bir skaler kullanın veya sondaki argümanları toplamak için `List[String]` kullanın (örneğin `def main(cmd: String, files: List[String])`).

Değişken sayıda argüman alan bir parametre (`files: String...`) de E0094 olur: `files: String[]` yazın. Bir `tool` aynı hatayı `E0081` olarak bildirir.

<!-- en: bc27e069e1 -->
### `E0095` — `main` metodunun `String[]` veya `List` parametresi yanlış yerde

`String[]` veya varsayılanı olmayan bir `List` kalan bütün argümanları alır. Burada başka bir parametrenin de argümana ihtiyacı vardır veya bir `String[]` bir seçeneğin yanında durmaktadır.

```onion
def main(args: String[], flag: Boolean = false): void {
  IO::println("BODY RAN")
}
// E0095: `main` has a String[] or List parameter, `args`, that is not in a
//        supported position.
```

| Parametre | Nerede durabilir |
|---|---|
| `args: String[]` | tek başına veya zorunlu parametrelerden sonra en sonda |
| `files: List[String]` | zorunlu parametrelerin sonuncusu; yanında seçenekler bulunabilir |
| `tags: List[String] = []` | her yerde: yinelenebilen bir seçenektir |

Örnek, `args: List[String]` ile derlenir.

<!-- en: b00b3a1a24 -->
## Try/catch hataları

<!-- en: d68ad4965a -->
### `E0083` — Ulaşılamayan catch yan tümcesi

İstisna tipi önceki bir yan tümcenin tipiyle aynı veya onun alt tipi olan sonraki bir `catch` yan tümcesi asla çalışamaz; onu önce önceki yan tümce yakalar.

```onion
try {
  risky()
} catch e: RuntimeException {
  handle(e)
} catch e: IllegalArgumentException {
  // E0083: IllegalArgumentException is a RuntimeException, already caught above
}
```

Daha özgül tip önce gelecek biçimde sıralayın veya ulaşılamayan yan tümceyi kaldırın. Tek bir çoklu catch yan tümcesinin (`catch e: A | B`) seçenekleri birbirine karşı denetlenmez.

<!-- en: d1efabd4d9 -->
## Uzantı metodu hataları

<!-- en: 33b32a0268 -->
### `E0084` — Yinelenen uzantı metodu

Bir `extension` bloğunda adı ve parametre tipleri aynı olan iki metot var.

```onion
extension Double {
  def pct(): String = "" + this
  def pct(): String = "" + this   // E0084: duplicated extension method pct() on Double
}
```

Düzeltme: birini kaldırın veya yeniden adlandırın. Parametre tipleri farklı metotlar sıradan aşırı yüklemelerdir.

<!-- en: bfa6cf332b -->
### `E0102` — Aynı alıcı tipi için yinelenen `extension` bloğu

Bir dosyada tam olarak aynı alıcı tipi için iki `extension` bloğu var.

```onion
extension List[Int] { def foo(): Int = 1 }
extension List[Int] { def bar(): Int = 2 }   // E0102: an extension block for List[int] is already defined
```

Düzeltme: metotları tek blokta toplayın. `extension List[Int]` ve `extension List[String]` farklı tiplerdir ve yan yana durabilir.

<!-- en: e5ecf3c965 -->
### `E0103` — Parçalanamayan öğeler üzerinde `foreach (a, b)`

`foreach (a, b) in xs`, bir `Map`'in (veya kendi `entrySet()` metodu olan herhangi bir sınıfın) girdilerini gezer. Başka her şeyde, `val (a, b) = p` gibi her öğeyi parçalar: bir record, bir `Map.Entry`, bir `List` veya dizi. Başka tipte öğeler bu hatayı verir.

```onion
record P(x: Int, y: Int)
foreach (x, y) in [new P(1, 2), new P(3, 4)] { println(x + y) }   // 3, 7
foreach (a, b) in [1, 2, 3] { println(a) }                        // E0103: List[Int]
```

Düzeltme: öğenin tamamına bir ad verin.

```onion
foreach a in [1, 2, 3] { println(a) }
```

<!-- en: 4ded780655 -->
### `E0104` — Geçersiz kılma, ilkel bir dönüş tipini değiştiriyor

Bir metot veya record bileşeninin erişim metodu, devralınan bir metodu başka bir dönüş tipiyle geçersiz kılıyor ve iki tipten biri ilkel. JVM'de bu bir geçersiz kılma değildir; üst tip üzerinden yapılan bir çağrı devralınan metodu çalıştırırdı.

```onion
interface Shape { def area(): JInteger }
record Circle(area: Int) conforms Shape   // E0104: area(): Int cannot override Shape.area(): JInteger
```

Düzeltme: devralınan tipi kullanın (`area: JInteger`) veya bileşeni ya da metodu yeniden adlandırın.

<!-- en: 1c11eaf1bd -->
### `E0105` — Sözleşmeler kapalıyken bir sözleşme yan tümcesi

Programda `requires`, `ensures`, `invariant` veya `history` yan tümcesi var ve `--contracts off` ile derlendi. Sessizce yok sayılan bir sözleşme yanıltıcı olurdu; bu yüzden hatadır.

```onion
class Counter {
  var n: Int
public:
  def get(): Int ensures result == n { return n }   // E0105: contracts are off
}
```

Düzeltme: `--contracts check` (varsayılan) ile derleyin veya yan tümceyi kaldırın.

<!-- en: fd5bfdefd8 -->
### `E0106` — Saf olmayan bir sözleşme

Bir sözleşme ifadesi, G/Ç yapan, belleğe yazan veya etki çıkarımının güvence veremediği bir şeyi çağırıyor. Sözleşme neyin geçerli olduğunu söyler; hiçbir şeyi değiştiremez. Programın bir metodu safsa çağrılmasına izin verilir.

```onion
import { java.util.* }
class A {
public:
  def f(xs: List[Int]): Int requires xs.add(1) { return 0 }   // E0106: List.add writes to memory
}
```

Düzeltme: saf bir metot çağırın (`xs.size`, `xs.get(0)`) veya işi sözleşmenin dışına taşıyın.

<!-- en: b0cd559f54 -->
### `E0107` — Yersiz `old(...)`

`old(e)`, `e` ifadesinin metoda girişteki değeridir. Bu anlamı yalnızca bir `ensures` veya `history` içinde taşır. Bir `requires` veya `invariant` içinde bakılacak daha önceki bir durum yoktur.

```onion
class A {
  var n: Int
public:
  def f(): void requires old(n) > 0 { }   // E0107
}
```

Düzeltme: `requires` içinde değeri yalın olarak kullanın veya koşulu bir `ensures` içine taşıyın.

Bir lambda içinde `old(...)`, `ensures` veya `history` içinde bile E0107 olur: metot girişteki değeri kendi yığın çerçevesinde tutar ve lambda onu okuyamaz (`result` ve parametreler yakalanabilir, `old(...)` yakalanamaz). Bunun yerine değeri argüman olarak verin:

```onion
def f(): void ensures ((o: Int) -> n >= o).call(old(n)) { n = n + 1 }
```

<!-- en: 88145b496c -->
### `E0108` — Ön sıralama olmayan bir `history`

Bir `history`, bir nesnenin iki durumunu ilişkilendirir. Yansımalı (`h(a, a)` geçerli) ve geçişli olmalıdır; böylece çağrıları tek tek denetlemek nesnenin bütün ömrünü denetler. `n == old(n) + 1` ikisi de değildir; `n > old(n)` yansımalı değildir.

```onion
class A {
  var n: Int
  history n == old(n) + 1   // E0108
  history n >= old(n)       // ok
}
```

Düzeltme: `x >= old(x)`, `x <= old(x)` veya `x == old(x)` kullanın.

<!-- en: 4d6f2af2be -->
### `E0109` — Bir `history` yan tümcesini bozabilecek bir yazma

`history n >= old(n)`, `n` değerinin asla azalmadığını söyler. `n` değerini düşüren bir metot bunu bozabilir. Başka bir metot onu artırırken `n` değerini bir sabite ayarlayan metot da bozabilir.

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

Düzeltme: yazmayı kaldırın veya history yan tümcesini gevşetin.

- Lambda içindeki bir yazma da sayılır.
- Alt sınıftaki bir history, devraldığı metotları da bağlar. Böyle bir metodu geçersiz kılın veya history yan tümcesini üst sınıfta bildirin.
- Derleyici bir yazmanın history yan tümcesini koruyup korumadığını anlayamazsa `W0024` uyarısını verir.
- Başka bir nesne üzerinden yazma (`o.n = 0`) `E0110` olur.

<!-- en: cc05e7944c -->
### `E0110` — Değişebilir bir nesne üzerinde `invariant` veya `history` ya da alanının başka bir nesne üzerinden yazılması

Bir yan tümce yalnızca ilkel, `String`, enum veya record tipindeki alanları adlandırabilir. Bir `List` veya başka bir nesne, bu sınıf fark etmeden değişebilir.

```onion
class A {
  var items: java.util.List
  invariant items != null   // E0110
}
```

Düzeltme: böyle bir tipte bir alan adlandırın veya nesneyi okuyan saf bir metot çağırın.

Bir yan tümcenin adlandırdığı alan yalnızca `this` üzerinden yazılabilir (`n` veya `this.n`):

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

Düzeltme: öteki nesnenin bir metodunu çağırın veya değeri bir kurucuda ayarlayın (`def this(k: Int) { n = k }`).

<!-- en: a6a2b36498 -->
### `E0111` — Üst sınıfı Java sınıfı olan bir sınıfta `invariant` veya `history`

Bir Java üst sınıfının durumu değiştiren metotları olabilir ve derleyici bunları ne kanıtlayabilir ne de koruyabilir. Yalnızca `Object` sınıfını veya bir Onion sınıfını genişletin.

```onion
class A extends java.util.ArrayList[String] {
  invariant size >= 0   // E0111
}
```

<!-- en: 0df14b9433 -->
### `E0112` — Kod çalıştığında bozulan bir history

Çözücü, bir metodun `history` yan tümcesini bozduğu bir durum buldu ve derlenmiş kodu o durumdan çalıştırmak bunu doğruladı. `history n >= old(n)` karşısında `n = n + 1`, `n + 1` değerinin negatif bir sayıya döndüğü `n = 2147483647` için bunu bozar.

Düzeltme: o durumu dışlayan bir `invariant` veya `requires` ekleyin ya da history yan tümcesini gevşetin. Çalıştırıldığında bozmayan bir karşı örnek `W0021` uyarısı olarak kalır.

<!-- en: f355a3fad5 -->
### `E0113` — Yanlış çıkan kapalı bir yüklem

`Boolean` döndüren ve `ensures result` belirten bir `static def` veya üst düzey `def`, derleme sırasında çalıştırılır. `true` döndürmelidir. Parametreleri varsa bunu her örnek değer için yapmalıdır.

```onion
def sums(): Boolean
  ensures result
  = 1 + 1 == 3   // E0113: false when the build runs it
```

Düzeltme: ifadeyi veya denetlediği kodu düzeltin.

Derleme; yazdıran, G/Ç yapan veya etkileri bilinmeyen bir şeyi çağıran bir yüklemi ve 10 saniyeden uzun süren bir yüklemi çalıştırmaz. Bunun yerine, etkinin yerini belirten `W0023` uyarısını verir. Çalışmanın ulaşabileceği her şey sayılır: geçersiz kılmalar, statik ilklendiriciler ve kütüphanenin çağırdığı `toString` gibi metotlar.

<!-- en: 6faa6b6a0a -->
### `E0114` — Gidiş dönüşü tutmayan bir `Shape`

Her `onion.Shape` bir sözleşme taşır: shape'in yazdırabildiği her değer için `parse(print(v))`, `v` değerine eşit olmalıdır. Derleme, shape'in değer tipinden örnekler alıp bunu denetler. Geri gelmeyen bir değer E0114 olur; ileti değeri ve onu yeniden üreten `--contract-seed` / `--contract-samples` seçeneklerini verir.

```onion
class FixedWidth conforms Shape[Person] {
public:
  // ... print pads `name` to 10 columns and does not cut it ...
  def printable(v: Person): Boolean =   // states the domain; the default admits every value
    v.name().length() <= 10 && v.name() == v.name().trim()
}
```

Düzeltme: shape'in hangi değerleri yazdırabildiğini söylemek için `printable` metodunu geçersiz kılın veya `print` / `parse` metotlarını düzeltin. `canPrint() == false` olan bir shape'in yükümlülüğü yoktur. Örneklenemeyen bir değer tipi `W0022` uyarısıdır, asla sessizce geçilmez.

<!-- en: 5d6c0701a7 -->
### `E0115` — Soyut bir metoda `super` çağrısı

`super.f()`, üst sınıfın kendi gövdesini çalıştırır. `f` orada soyutsa veya bir arayüzü gerçekleyen soyut bir sınıf onu açık bırakmışsa, çalıştırılacak gövde yoktur. Bu hata olmadan çağrı derleniyor ve `AbstractMethodError` fırlatıyordu.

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

Düzeltme: geçersiz kılan metodu `this` üzerinde çağırın (`f()`) veya üst sınıfın metoduna bir gövde verin.

<!-- en: 9c1a85e213 -->
### `E0116` — Bir metot için birbiriyle ilgisiz arayüz varsayılanları

Bir sınıf, aynı metoda gövde veren iki arayüze uyuyor ve arayüzlerden hiçbiri diğerini genişletmiyor. JVM birini seçemez; bu hatadan önce çağrı derleniyor ve `AbstractMethodError` fırlatıyordu. Java da böyle bir sınıfı reddeder.

```onion
interface A { def g(): Int = 1 }
interface B { def g(): Int = 2 }
class C conforms A, B {   // E0116
public:
  def this {}
}
```

Düzeltme: metodu sınıfta geçersiz kılın (`override def g(): Int = 1`). Sınıfın bir üst sınıftan devraldığı metot da, diğerlerini genişleten bir arayüzdeki varsayılan da sorunu çözer.

<!-- en: ab9821e3d9 -->
## Bildirim hataları

<!-- en: f3e4cdb6aa -->
### `E0007` — Yinelenen yerel değişken

Aynı ad, aynı kapsamda iki kez yerel değişken olarak bildirildi.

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

Düzeltme: değişkenlerden birini yeniden adlandırın veya gereksiz bildirimi kaldırın.

<!-- en: ca95c1581d -->
### `E0008` — Yinelenen sınıf

İki üst düzey sınıf (veya arayüz, record, enum) aynı adı taşıyor.

```onion
class A { public: def this {} }
class A { public: def this {} }   // E0008: A is already declared
```

Düzeltme: bildirimlerden birini yeniden adlandırın veya kaldırın.

<!-- en: 9ffbc65ab5 -->
### `E0009` — Yinelenen alan

Bir sınıfta aynı alan adı iki kez bildirildi.

```onion
class A {
  var x: Int
  var x: Int   // E0009: x is already declared on A
public:
  def this {}
}
```

Düzeltme: yinelenen alanı kaldırın veya ona başka bir ad verin.

<!-- en: f23ac022c7 -->
### `E0010` — Yinelenen metot

Bir sınıfta adı ve parametre tipleri aynı olan iki metot var.

```onion
class Test {
public:
  def m(): Int = 1
  def m(): Int = 2   // E0010: m() is already declared on Test
  static def main(args: String[]): Int { return 0 }
}
```

Düzeltme: birini yeniden adlandırın veya ona başka parametre tipleri verin.

Bir record bileşeninin zaten bir erişim metodu vardır; bu yüzden bir record o adda parametresiz bir metot tanımlayamaz:

```onion
record R(a: Int) {
public:
  def a(): Int = 42   // E0010: component a: Int already generates a(): Int
}
```

Bir record'da ayrıca `equals(Object)`, `hashCode()` ve `toString()` bulunur. Genel veya korumalı bir örnek metodu, üretilenin yerini alır. Özel veya `static` olan ise E0010 olur:

```onion
record R(name: String) {
public:
  static def toString(): String = "s"   // E0010: clashes with the generated toString()
}
```

<!-- en: 8c4552d33a -->
### `E0025` — Yinelenen kurucu

Aynı sınıfın iki kurucusunun parametre tipleri aynı; bu yüzden hiçbiri diğerinin geçerli bir aşırı yüklemesi değil.

```onion
class A {
public:
  def this(x: Int) {}
  def this(y: Int) {}   // E0025: this(Int) is already declared on A
}
```

Düzeltme: kuruculardan birine farklı parametre tipleri verin veya yineleneni kaldırın.

<!-- en: c148f3113b -->
### `E0026` — Yinelenen üretilmiş metot

`shape doc = json` gibi bir yan tümce, kendi adını taşıyan bir metot üretir; burada `doc()`. Bu ad zaten alınmış: bir bileşenin erişim metodu veya başka bir yan tümce tarafından.

```onion
record Point(x: Int, doc: String) {
  shape doc = json   // E0026
}
```

Düzeltme: yan tümceyi veya bileşeni yeniden adlandırın.

<!-- en: efb4c3767e -->
### `E0029` — Yinelenen tip parametresi

Bir sınıfın, arayüzün veya metodun tip parametresi listesinde aynı ad iki kez geçiyor.

```onion
class Box[T, T] { public: def this {} }   // E0029: T is already declared
```

Düzeltme: tip parametrelerine farklı adlar verin.

<!-- en: 662b63bee2 -->
### `E0051` — Dönüş tipi gerekir

Üst düzey bir fonksiyonun veya uzantı metodunun bildirilmiş dönüş tipi yok ve derleyici onu çıkaramıyor. Bunun nedeni genellikle fonksiyonun kendini çağırmasıdır; tipi çıkarmak için tipi belirlenmiş bir gövde yoktur.

```onion
def f(n: Int) = f(n)   // E0051: f needs an explicit return type
def main(): void { }
```

Düzeltme: fonksiyona açık bir dönüş tipi verin, örneğin `def f(n: Int): Int = f(n)`.

<!-- en: f566943dbf -->
### `E0052` — Lambda parametresi bir tip belirtmelidir

Bir lambda parametresinin tip belirtimi yok ve lambda'nın bulunduğu bağlam, derleyiciye parametrenin tipini çıkaracağı bir fonksiyon tipi vermiyor.

```onion
val f = (x) -> x + 1   // E0052: x's type can't be inferred here
def main(): void { }
```

Düzeltme: parametreye açıkça tip yazın (`(x: Int) -> x + 1`) veya lambda'yı hedef tipinin bilindiği yerde kullanın; örneğin parametresi fonksiyon tipinde bildirilmiş bir metoda doğrudan argüman olarak verin.

<!-- en: 58e1e5abe8 -->
### `E0053` — Döngüsel tip takma adı

İki veya daha çok `type` takma adı birbirine başvuruyor; herhangi birini çözümlemek sonsuza dek özyinelerdi.

```onion
type A = B
type B = A   // E0053: A -> B -> A
```

Düzeltme: en az bir takma adı somut bir tipe yönelterek döngüyü kırın.

<!-- en: 0d11da177b -->
### `E0054` — Yinelenen tip takma adı

Aynı `type` takma adı aynı kapsamda iki kez bildirildi.

```onion
type A = java.lang.String
type A = java.lang.Integer   // E0054: A is already declared
```

Düzeltme: bildirimlerden birini yeniden adlandırın veya kaldırın.

<!-- en: b1e2d4b6dd -->
### `E0055` — Fonksiyonun gövdesi olmalıdır

Üst düzey bir fonksiyon gövdesiz bildirildi (ne `{ ... }` ne `= expr` var). Sınıf metodundan farklı olarak üst düzey bir fonksiyon asla soyut olamaz; bu yüzden her zaman bir gerçeklemesi olmalıdır.

```onion
def f(): Int;   // E0055: f requires a body
def main(): void { }
```

Düzeltme: fonksiyona bir gövde verin.

<!-- en: 7a8cf9c07e -->
### `E0085` — Gövdesi olmayan statik metot

`static` bir metodun gövdesi yok. Soyut da olamaz, çünkü statik bir metot asla geçersiz kılınmaz.

```onion
class LineFilter {
public:
  static def main(args: String[]): void
  // E0085: static method main must have a body
}
```

Düzeltme: bir gövde ekleyin veya soyut bir örnek metodu bildirmek için `static` sözcüğünü kaldırın.

<!-- en: 5f469477f0 -->
### `E0120` — Geçersiz annotation bildirimi

Bir `annotation` bildirimi, sınıf dosyasının tutamayacağı bir şey istiyor: başka tipte bir bileşen, bileşenin tipinde sabit olmayan bir varsayılan veya bilinmeyen bir `on` ya da `retention` adı.

```onion
annotation Route(path: Object)            // E0120: a component cannot be an Object
annotation Retry(times: Int = "three")    // E0120: the default is not an Int
```

Düzeltme: ilkel bir tip, `String`, `Class`, bir enum, bir annotation veya bunların bir dizisini kullanın; varsayılan olarak da o tipte bir sabit yazın.

<!-- en: fb56dad59e -->
### `E0096` — Özel soyut metot

Soyut bir metot (gövdesiz bir `def`) özel. Herhangi bir `public:`/`protected:` bölümünden önce bildirilen üye özeldir, `private:` altındakiler de öyledir. Özel bir metot geçersiz kılınamaz; bu yüzden hiçbir alt sınıf onu gerçekleyemez. JVM, `ACC_PRIVATE|ACC_ABSTRACT` birleşimini reddeder.

```onion
abstract class Shape {
  abstract def area(): Double
  // E0096: abstract method area cannot be private ...
}
```

Düzeltme: onu `public:` veya `protected:` altında bildirin.

<!-- en: 6aa09c0bb3 -->
### `E0097` — Aynı (trait, tip) için yinelenen `instance`

İki `instance` bildirimi, aynı tip için aynı trait'i veriyor.

```onion
trait Numeric[T] { def zero(): T }
instance Numeric[Integer] { def zero(): Integer = 0 }
instance Numeric[Integer] { def zero(): Integer = 1 }
// E0097: instance Numeric[Integer] is already defined ...
```

Düzeltme: birini kaldırın veya ikisini birleştirin. İlkel bir tip ile kutulanmış biçimi (`Int` ve `Integer`) aynı tip sayılır.

<!-- en: 5ac0e0255f -->
### `E0098` — ADT enum'u ortak parametreleri `case` durumlarıyla karıştırıyor

`case` durumları olan bir enum'un kendi parametreleri de var. Böyle bir enum'da her durum kendi alanlarını bildirir.

```onion
enum Mixed(tag: String) {
  case A(x: Int)
  case B
}
// E0098: enum Mixed mixes shared parameters with `case` cases ...
```

Düzeltme: ortak verileri durumlara taşıyın veya `case` anahtar sözcüğünü kaldırın (`enum Mixed(tag: String) { A("a"), B("b") }`).

<!-- en: 4f100b179e -->
### `E0121` — `case` enum'unun gövdesinde alan veya kurucu

`case` durumları olan bir enum'un gövdesi `val`, `var` veya `def this` bildiriyor. Böyle bir enum, yalnızca metot içerebilen sealed bir arayüze dönüşür. Önceden bu üye hata verilmeden atılıyordu.

```onion
enum Shape {
  case Circle(radius: Double)
  case Origin
public:
  static val PI: Double = 3.14
}
// E0121: enum Shape has `case` cases, so its body can declare only methods ...
```

Düzeltme: sabiti bir `static def` yapın (`static def pi(): Double = 3.14`) ve duruma özgü verileri durumun kendisine koyun.

<!-- en: 60272777b2 -->
### `E0122` — Bir enum'un taşıyamayacağı shape yan tümcesi

`case` durumları olan bir enum'un `json` shape'i olabilir. `type` anahtarı durumun adını tutar. Şunlar bu yolla ifade edilemez:

- `shape doc = yaml` veya `shape line = re"..."` gibi başka bir biçim
- `case` durumu olmayan bir enum
- tip parametreleri olan bir enum
- `type` adlı bir alanı olan durum

```onion
enum Event {
  shape doc = yaml
  case Closed(reason: String)
}
// E0122: enum Event can only have a json shape ...
```

Düzeltme: `shape doc = json` yazın. Yalın sabitlerden oluşan bir enum için bir `String` okuyup `Color::valueOf(name)` kullanın. `type` adlı alanı yeniden adlandırın.

<!-- en: 2e83a4d051 -->
### `E0123` — Kullanım söz dizimine uymuyor

Bir kullanımın parçalarının söz dizimi tipi veya biçimi yanlış.

```onion
import syntax { timing.* }

val a = "3"s                 // E0123: expected Expr[Int] here, but this is Literal[String]
retry!(3 time) { poll() }    // E0123: expected "times" here, but this is `time`
```

Düzeltme: iletinin gösterdiği biçimi yazın. Bkz. [Makrolar](../guide/macros.md).

<!-- en: bdc843681e -->
### `E0124` — Söz dizimi içe aktarılmamış

`1s` veya `retry!(...)` gibi bir kullanımın içe aktarılmış bir söz dizimi yok ya da kullanım, onu tanımlayan dosyada duruyor.

```onion
println(1s)
// E0124: `s` is not imported. Add this line after `module`: import syntax { timing.seconds }
```

Düzeltme: `import syntax` satırını ekleyin. Bir söz dizimini, kullanıldığı dosyalardan başka bir dosyada tanımlayın.

<!-- en: 87417a6960 -->
### `E0125` — Yanlış `import syntax`

Bir `import syntax`, var olmayan bir modülü veya söz dizimini adlandırıyor ya da iki içe aktarma aynı biçimi veriyor.

```onion
import syntax { timing.*; other.* }

val t = 1s    // E0125: `s` could be timing.seconds or other.sec
```

Düzeltme: birini adıyla içe aktarın. Adla yapılan içe aktarma `.*` biçiminden önce gelir.

<!-- en: d072237a41 -->
### `E0126` — Çalışması mümkün olmayan söz dizimi tanımı

Örüntü okunamıyor veya şablon, kullanımın çevresindeki kodu etkilerdi.

```onion
module lib

syntax(days) n:Expr[Int] "d" : Int = n                 // E0126: `3d` is already a Double
syntax(now)[T] now!() body:Block[T] : T = { return body }  // E0126: a template cannot use `return`
```

Düzeltme: iletiyi izleyin. Kurallar [Makrolar](../guide/macros.md#rules-for-a-definition) sayfasında listelenir.

<!-- en: a89eddaeab -->
### `E0127` — Kullanım, söz dizimi tarafından reddedildi

Tanım bu kullanımı, `error("...")` ile yazılmış kendi iletisiyle reddediyor.

```onion
within!(3) { poll() }    // E0127: write 3s or 500ms (from syntax timing.within)
```

Düzeltme: iletinin söylediğini yapın.

<!-- en: ba259976ac -->
### `E0128` — Arayüz metodunun gerçeklemesi genel değil

Bir arayüzün metodunu gerçekleyen metot `protected` veya `internal`. Arayüz üzerinden yapılan bir çağrı ona ulaşamazdı.

```onion
interface Greeter { def greet(): String }
class Impl conforms Greeter {
public:
  def this {}
protected:
  def greet(): String = "hi"   // E0128: greet() implements a method of Greeter, so it must be public
}
```

Düzeltme: metodu bir `public:` bölümüne taşıyın veya `internal` sözcüğünü kaldırın. Her somut alt sınıf onu genel bir metotla geçersiz kılıyorsa, soyut bir sınıf onu olduğu gibi tutabilir.

<!-- en: 9ba45f8e94 -->
### `E0129` — Değer olarak kullanılan bir `match` varsayılan içermiyor

Sonucu kullanılan (atanan, döndürülen, argüman verilen) bir `match` içinde `case _ =>` yok. Hiçbir durum eşleşmezse ortada değer olmazdı.

```onion
val r: String = v match { case 1 => "a" }   // E0129
```

Düzeltme: `case _ => ...` ekleyin. Sealed bir tip üzerinde her durumu listeleyen bir `match` buna gerek duymaz (aksi hâlde E0042).

Bir bileşenin içine bakan record örüntüsü yalnızca kabul ettiği değerleri kapsar. İleti, dışarıda kalan birini belirtir:

```onion
record Flags(a: Boolean, b: Boolean)

val n: Int = flags match {     // E0129: not covered: Flags(false, _)
  case Flags(true, _) => 1
}
```

<!-- en: e463b90a6f -->
### `E0130` — Bir alan değersiz kalıyor

Bir kurucu, alana değer vermeden bitebiliyor. O zaman alan `null` olarak, bir `val` için `0` olarak okunurdu.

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

Denetim her `val` alanını ve tipi `null` kabul etmeyen her `var` alanını kapsar. `static` bir alanın değeri bildiriminde verilmelidir.

Şu yollardan biriyle düzeltin:

- Değeri bildirimde verin: `var name: String = ""`.
- Alanı her kurucunun her yolunda ayarlayın. İstisna fırlatan yol sayılmaz.
- `null`, alanın gerçek bir değeriyse tipi `T?` olarak bildirin.

<!-- en: fbd5976025 -->
### `E0099` — Tip parametreleri olan homojen enum

Homojen bir enum (`case` durumu olmayan) tip parametreleri bildiriyor. Homojen enum, JVM'nin genel olmasına izin vermediği `java.lang.Enum` olarak derlenir; yalnızca ADT enum'u (`case` durumları olan, sealed arayüz ve record'lara açılan) genel olabilir.

```onion
enum Color[T] { RED, GREEN }
// E0099: enum Color cannot take type parameters ...
```

Düzeltme: tip parametrelerini kaldırın veya her durumun gerçekten kendi tip argümanına ihtiyacı varsa enum'u ADT (`case`) olarak yeniden düzenleyin.

<!-- en: 1f468a4d41 -->
### `E0100` — Tek bir `case` içinde ad bağlayan seçenekler

Bir `case`, örüntüleri `|` ile ayırıyor ve biri bir ad bağlıyor: tip, parçalama veya düzenli ifade örüntüsü ya da yalın bir ad. Başka bir seçenek o adı değersiz bırakırdı.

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

Düzeltme: her biri için ayrı bir `case` yazın:

```onion
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square => false
    case t: Triangle => false
  }
}
```

Yalın değerler (`case 1 | 2 | 3 =>`) sorun değildir.

<!-- en: ff76f126c4 -->
### `E0101` — Lambda'nın parametre sayısı yanlış

Bir lambda'nın parametre sayısı, ondan beklenen fonksiyon tipininkinden farklı. İleti iki sayıyı ve beklenen tipi verir.

```onion
val m = ["a": 1, "b": 2]
m.filter { e -> e.getValue() > 0 }      // E0101: Map's filter takes (key, value)
[1, 2].fold(0) { acc -> acc }           // E0101: fold's function takes (acc, element)
```

Düzeltme: lambda'yı fonksiyon tipinin aldığı parametrelerle yazın: `m.filter { k, v -> v > 0 }`, `[1, 2].fold(0) { acc, x -> acc + x }`.

<!-- en: fe5818d017 -->
### `E0069` — Yerel val bir ilk değer gerektirir

Yerel bir `val`, ilk değer olmadan bildirildi (`= expr` yok). `var` değişkeninden farklı olarak bir `val` sonradan atanamaz; bu yüzden ilk değeri olmayan bir `val` yalnızca JVM'nin sıfır varsayılanını verebilirdi; bu bir değer değil, hatadır.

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

Düzeltme: bildirimde ilk değer verin (`val x: String = ...`) veya değerin gerçekten sonradan atanması gerekiyorsa `var` kullanın. Kurucuda ilklendirilen bir `val` alanı bundan etkilenmez.

<!-- en: a1d1642401 -->
## Kurucu hataları

<!-- en: 99d650a73b -->
### `E0087` — İkincil kurucu birincil kurucuya devretmelidir

Sınıfın birincil bir kurucusu var: bir parametre listesi veya `extends` üzerinde argümanlar. İçindeki bir `def this` o kurucuya devretmiyor. Üst sınıfı yalnızca birincil kurucu çağırır ve `val`/`var` parametrelerini yalnızca o saklar.

```onion
class Point(val x: Int, val y: Int) {
public:
  def this(x: Int) { }   // E0087: must delegate — write `: this(x, 0)`
}
```

Düzeltme: devretmeyi ekleyin: `def this(x: Int) : this(x, 0) { }`.

Parametresiz tek bir `def this { ... }` serbesttir. Alanlar ayarlandıktan sonra çalışır; ikincisi E0087 olur.

<!-- en: f19b908d54 -->
### `E0088` — Kurucu devretme döngüsü

İki veya daha çok kurucu birbirine döngüsel olarak devrediyor; bu yüzden hiçbir yol, üst sınıfı çağıran bir kurucuya ulaşmıyor. `new` sırasında bu bir `StackOverflowError` olur.

```onion
class C {
public:
  def this(a: Int) : this("s") { }   // E0088
  def this(s: String) : this(1) { }
}
```

Düzeltme: döngüdeki bir kurucuyu devretmeyen kurucu yapın (veya birincil kurucusu olan bir sınıfta ona devredin).

<!-- en: 37275f48d7 -->
### `E0089` — Record veya enum gövdesinde kurucu

Bir record'un veya enum'un, bileşen ya da parametre listesinden oluşan tek bir kurucusu vardır. Gövdesi başka bir kurucu bildiremez.

```onion
record R(a: Int, b: Int) {
public:
  def this(a: Int) { }   // E0089
}
```

Düzeltme: statik bir fabrika metodu kullanın (`static def of(a: Int): R = new R(a, 0)`). Bir record'un bileşenlerini denetlemek için parametresiz ve `return` içermeyen tek bir `def this { ... }` yazın.

<!-- en: d18f2f6611 -->
### `E0090` — Kurucu devretmeden önce `this`

`: this(...)` veya `extends B(...)` argümanları `this` nesnesini veya bir alanı kullanıyor. O noktada nesne henüz yoktur.

```onion
class F(val x: Int) {
public:
  var seed: Int = 3
  def this : this(seed) { }   // E0090: `seed` is a field of the not-yet-built object
}
```

Düzeltme: bir parametre veya sabit verin. Oradaki bir lambda `this` kullanabilir, çünkü daha sonra çalışır.

<!-- en: 1c587532f1 -->
## Denetim akışı hataları

<!-- en: 8b356543ec -->
### `E0048` — Döngü dışında break

Bir `break` (etiketli veya etiketsiz) herhangi bir döngünün dışında bulunuyor.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    break   // E0048: no enclosing loop
    return 0
  }
}
```

Düzeltme: `break` deyimini yalnızca `while`, `for` veya `foreach` döngüsünün içinde kullanın.

<!-- en: 2f5b35350f -->
### `E0049` — Döngü dışında continue

Bir `continue` (etiketli veya etiketsiz) herhangi bir döngünün dışında bulunuyor.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    continue   // E0049: no enclosing loop
    return 0
  }
}
```

Düzeltme: `continue` deyimini yalnızca `while`, `for` veya `foreach` döngüsünün içinde kullanın.

<!-- en: 4ea1d1bd5b -->
### `E0050` — Statik bağlamda geçerli örnek yoktur

`this`, alıcı örneği bulunmayan `static` bir metodun içinde kullanıldı.

```onion
class Test {
public:
  static def s(): Int { return this.hashCode() }   // E0050: s is static
  static def main(args: String[]): Int { return 0 }
}
```

Düzeltme: `static` sözcüğünü kaldırın veya örneği açıkça parametre olarak verin.

Bir `extension` metodundaki `super` de, kendi iletisiyle, E0050 olur: alıcı `this` nesnesidir, metodu onun üzerinde çağırın.

<!-- en: 6545da5cd9 -->
### `E0117` — `self` kullanımdan kalktı

`self`, `this` için ikinci bir yazımdı. Kullanımdan kaldırıldı (RFC #2788); bu yüzden her `self` bu hatayı verir. Bir dosya bütün `self` kullanımlarını bir kerede bildirir. Statik kodda E0117, E0050 yerine geçer.

```onion
class Counter {
  var n: Int
public:
  def this { self.n = 0 }   // E0117: write this.n
}
```

Düzeltme: `this` yazın. `onion migrate <path>`, verdiğiniz dosyalardaki her `self` sözcüğünü, dizelerdeki `#{...}` içindekiler dahil, yeniden yazar.

<!-- en: 346985323d -->
### `E0118` — Bir do bloğu adımı, monadın bir değeri değil

Bir `do[M]` bloğunda her `x <- e` ifadesinin sağ tarafı ve her yalın deyim `M` tipinde bir değer olmalıdır. Adımın tipi ne olursa olsun kod aynıdır (önceden `void` bir adım E0040, başka her tip E0005 oluyordu).

```onion
val r = do[Option] { x <- 42; yield x }   // E0118: 42 is an Int, not an Option
val s = do[Option] { x <- [1, 2]; yield x } // E0118: a List is another monad, not an Option
```

Başka bir monadın adımı da E0118 olur: her `do` bloğu tek bir monadla çalışır.

Düzeltme: değeri sarın (`x <- Option::some(42)`) veya yalın bir değeri blok dışında `val` ile bağlayın. Yan etkiyi `yield` bloğuna koyun: `yield { println(".."); x }`.

<!-- en: c83cdcd676 -->
### `E0119` — `sum`, öğe tipi için bir `Numeric` örneği gerektirir

`sum`, öğe tipinin `Numeric` örneği olan listelerde çalışır: `Int`, `Long`, `Double`, `Float`, `BigInteger` ve `BigDecimal`. Başka bir öğe tipi (`Short`, `Number`, kullanıcı tipi) E0119 olur. Önceden ileti, `instance` adlı eksik bir tipten söz ediyordu.

```onion
val xs: List[Short] = [1 as Short]
xs.sum()   // E0119: sum needs a Numeric instance for Short
```

Düzeltme: `Double` toplam için `xs.sumBy { x -> x.doubleValue() }` kullanın veya `import { onion.typeclass.Numeric }` sonrasında `instance Numeric[Short] { ... }` bildirin.

<!-- en: 4e7aefe4e0 -->
### `E0058` — Etiket bulunamadı

Etiketli bir `break`/`continue`, onu çevreleyen hiçbir döngüye bağlı olmayan bir etiketi adlandırıyor.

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

Düzeltme: hedef döngüyü etiketleyin (`outer: foreach ... { break outer }`) veya etiketin yazımını düzeltin.

<!-- en: 166a136a77 -->
## Örüntü eşleme hataları

<!-- en: 53afec7fee -->
### `E0042` — Bütün durumları kapsamayan örüntü eşleme

Sealed bir tip üzerindeki `match` bütün durumları kapsamıyor.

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
### `E0043` — Bilinmeyen adlandırılmış argüman

Bir çağrı, çözümlenen metodun, kurucunun veya fonksiyonun hiçbir parametresine uymayan bir argüman adı için `name = value` söz dizimini kullandı.

```onion
class T {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, nope = 2) }   // E0043: f has no parameter named nope
}
```

Düzeltme: argüman adının yazımını hedefin bildirimiyle karşılaştırın.

<!-- en: 31235725fc -->
### `E0044` — Yinelenen argüman

Bir çağrıda aynı parametre iki kez bağlandı; örneğin adlandırılmış bir argüman, aynı çağrıda daha önce kullanılan bir adı yineliyor.

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, x = 2) }   // E0044: x is already bound
}
```

Düzeltme: yinelenen bağlamayı kaldırın.

<!-- en: eca6d47e80 -->
### `E0045` — Adlandırılmış argümandan sonra konumsal argüman

Bir çağrı, adlandırılmış bir argümandan sonra konumsal bir argüman veriyor. Bir çağrı argümanları adlandırmaya başladığında ondan sonraki her argüman da adlandırılmalıdır; yoksa konumsal değerin hangi parametreyi doldurduğu belirsiz olur.

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, 2) }   // E0045: 2 comes after a named argument
}
```

Düzeltme: kalan bütün argümanları adlandırın veya konumsal olanları öne alın.

<!-- en: 82b28f7ae2 -->
### `E0046` — Parçalama örüntüsünde yanlış sayıda bağlama

Parçalayan bir `val`/`var (a, b, ...)` bildirimi (veya iç içe bir parçalama örüntüsü), record'un bileşen sayısından farklı sayıda değişken adlandırıyor.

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

Düzeltme: bağlama sayısını record'un bileşen sayısına eşitleyin.

<!-- en: cfe613d755 -->
### `E0047` — Record tipi değil

Parçalayan bir `val`/`var (a, b, ...) = expr`, tipi record olmayan bir değerle kullanıldı; bu yüzden konuma göre bağlanacak bileşen yok.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b) = "not a record"   // E0047: String is not a record type
    return 0
  }
}
```

Düzeltme: bir record değerini parçalayın veya değerin tamamını yalın bir `val`/`var` ile bağlayın.

<!-- en: 642ae5ef31 -->
### `E0059` — Geçersiz düzenli ifade sabiti

Bir `re"..."` sabiti (tek başına, `match case` içinde veya `from re"..."` yan tümcesinde) doğru biçimli bir düzenli ifade değil. Derleme zamanında doğrulanır; böylece hatalı örüntü çalışma zamanında `PatternSyntaxException` fırlatmak yerine orada yakalanır.

```onion
val p = re"(unclosed"   // E0059: invalid regular expression literal
```

Düzeltme: örüntüyü düzeltin.

<!-- en: ccfba498e0 -->
### `E0131` — Geçersiz süre sabiti

Bir `duration"..."` sabitinin metni bir süre değil.

```onion
val limit = duration"5 minutes"   // E0131
```

Düzeltme: sayıları `w`, `d`, `h`, `m`, `s` ve `ms` birimleriyle, büyükten küçüğe yazın: `duration"5m"`, `duration"1h30m"`.

<!-- en: eb89a48646 -->
### `E0060` — Yakalama grubu ile bağlama sayısı uyuşmuyor

Bir `case re"..." (b1, b2, ...)` örüntüsü (veya `record ... from re"..."` yan tümcesi), örüntüdeki yakalama gruplarından farklı sayıda bağlama ya da bileşen adlandırıyor.

```onion
"x" match {
  case re"(\d+)-(\d+)" (a) => a   // E0060: pattern has 2 groups, 1 binding given
  case _ => "no"
}
```

Düzeltme: bağlama (veya record bileşeni) sayısını örüntünün yakalama grubu sayısına eşitleyin.

<!-- en: c5e26879b8 -->
## Ayrıştırıcı hataları

Ayrıştırıcı hataları `E` kodu taşımaz; karşılaşılan sözcük birimini ve beklenen sözcük birimlerini bildirir.

```
Test.on:2:10: Syntax error. Encountered "{", but expecting ";"
```

<!-- en: 4bd6ecef53 -->
## Uyarılar

`E` kodlarından farklı olarak `W` kodları varsayılan durumda derlemeyi başarısız kılmaz (`--warn error` onları hataya çevirir) ve `--Wno` ile tek tek bastırılabilir (her kodun `--Wno` adı için bkz. [Derleyici](../tools/compiler.md#-wno-codes)).

**(reserved)** (ayrılmış) olarak işaretlenen bir kod bildirilmiştir ve `--Wno` ile adlandırılabilir, ama henüz hiçbir derleyici aşaması onu bildirmez; bir derleme çıktısında asla görünemez.

| Kod | Anlamı |
|------|---------|
| `W0001` | kullanılmayan değişken |
| `W0002` | kullanılmayan içe aktarma (ayrılmış) |
| `W0003` | ulaşılamayan kod |
| `W0004` | kullanımdan kalkmakta olan özellik (ayrılmış) |
| `W0005` | başka bir değişkeni gölgeleyen değişken |
| `W0006` | kullanılmayan parametre |
| `W0007` | boş blok (ayrılmış) |
| `W0008` | gereksiz dönüştürme (ayrılmış) |
| `W0009` | olası null erişimi (ayrılmış) |
| `W0010` | gereksiz tip dönüşümü (ayrılmış) |
| `W0011` | denetlenmeyen dönüştürme: çalışma zamanı denetiminin D'nin tip argümanlarını (`o as List[String]`) veya tip değişkeni olan D'yi (`o as T`) sınayamadığı `e as D`; üst tipe dönüştürme, tamamı `Object` olan argümanlar ve argümanları kaynaktan belli olan alt tipe dönüştürme (`ls as ArrayList[String]`) uyarı vermez |
| `W0012` | null olamayan bir tipe null atandı |
| `W0013` | kuşkulu dize ara değerleme söz dizimi |
| `W0014` | bir main tanımlandığı için üst düzey deyimler yok sayıldı |
| `W0015` | kutulanmış platform değeri örtük olarak null olamayan bir ilkel tipe açıldı |
| `W0016` | `@TailRecursive` belirtimi var, ama metot veya karşılıklı özyineleme grubu eniyilenemedi |
| `W0017` | bir kütüphane jar'ının `META-INF/onion/effect-table.txt` dosyası bozuk ve tümüyle yok sayıldı (jar ve satırla bildirilir) |
| `W0018` | bir kütüphane jar'ının etki tablosu jar dışındaki sınıfları adlandırıyor; o girdiler yok sayıldı |
| `W0019` | değişmez bir oluşturucu metodunun (`Http.Request.header`, ...) sonucu deyim olarak atılıyor; bu yüzden çağrı hiçbir şey yapmaz. Bir `String`, `List`, `java.time` değeri veya `BigDecimal` değerinin değiştirilmiş kopyası için de böyledir: `xs.sort()` ve `s.trim()`, `xs` ve `s` değerlerini olduğu gibi bırakır |
| `W0020` | bir `extension` metodunun adı ve parametre sayısı var olan bir üyeyle (kendi veya devralınan) tam olarak aynı; var olan üye her zaman önce gelir, bu yüzden uzantı metodu asla çağrılmaz |
| `W0021` | bir metot `history` yan tümcesini bozabilir: çözücü bir karşı örnek buldu (programın hiç ulaşmadığı bir tam sayı taşmasına dayanabileceği için uyarıdır) |
| `W0022` | bir Shape'in sözleşmesi denetlenmedi: değer tipi örneklenemiyor |
| `W0023` | derleme bir sözleşme yüklemini çalıştırmadı: etkileri `mutate` ötesine geçiyor (yazdırıyor, G/Ç yapıyor veya `unknown` bir şey çağırıyor) ya da 10 saniye içinde bitmedi; gidiş dönüş denetimi (`E0114`) böyle etkisi olan bir kodu çalıştıracak olan veya zamanında bitmeyen bir `Shape` için de verilir |
| `W0024` | bir metot, bir `history` yan tümcesinin adlandırdığı alana yazıyor ve hiçbir denetim onun hâlâ geçerli olup olmadığını belirleyemedi: alan `Int` değil, çözücü metodun gövdesini modelleyemiyor, yazma bir lambda içinde, kanıt bir sınıf `invariant` yan tümcesi gerektiriyor (derleme zamanında henüz hiçbir şey bir invariant'ı kanıtlamaz, bu yüzden bir kurucu onu bozabilir) veya history `x >= old(x)`, `x <= old(x)`, `x == old(x)` biçiminde değil. Orada history için hiçbir güvence yoktur |
| `W0025` | bir geçersiz kılma, devraldığı sözleşmeyi bozabilir: çözücü bir karşı örnek buldu (programın hiç ulaşmadığı bir tam sayı taşmasına dayanabileceği için uyarıdır) |
| `W0026` | bir sözleşme yan tümcesi `--contracts runtime` ile çalışma zamanında uygulanmıyor; nedeni belirtilir (korunmayan bir yan tümce asla sessiz kalmasın diye uyarıdır) |
| `W0027` | bir metodun sözleşmesine doğrulanmadan güveniliyor (`@Trusted`): gövdesi denetlenmez ve çağıranlar ona dayanır; her kullanım listelenir |
| `W0028` | bir metot `ensures` yan tümcesini bozabilir: çözücü, gövdenin yan tümce yanlış durumdayken bittiği değerler buldu |
| `W0030` | `override` içermeyen bir metot, devralınan somut bir metottan yalnızca `?` veya kutulama bakımından farklı (`Base.dec(k: Int)` yanında `dec(k: Int?)` veya tersi); bu yüzden ayrı bir aşırı yüklemedir ve temel tip üzerinden yapılan çağrı temel metodu çalıştırır. Geçersiz kılan metot temel metodun parametre tiplerini aynen alır: `override` sözcüğünü o tiplerle ekleyin (`override def dec(k: Int)`) veya ayrı tutmak için metodu yeniden adlandırın |
| `W0031` | jokerli bir içe aktarma (`import { totally.nonexistent.pkg.* }`), JDK'da, sınıf yolunda veya kaynaklarda hiç sınıfı olmayan bir paketi adlandırıyor. Yazımı denetleyin veya jar'ı sınıf yoluna ekleyin. |
| `W0032` | artık bildirilmiyor. Üst düzey bir `val` okuyan bir sınıf, program hangi dosyadan başlarsa başlasın onu ayarlanmış bulur. |
| `W0033` | bir fonksiyon tipi, tip konumunda `Function1[A, B]` (veya `Function0[R]`, `Function2[A, B, R]`, ...) olarak yazılmış. `A -> B`, `() -> R`, `(A, B) -> R` ile aynı tiptir; ok biçimini yazın. `onion migrate` her yeri yeniden yazar. Nitelenmiş `onion.Function1[...]` için ve `import` içinde bildirilmez. |
| `W0034` | bir `String`'in `split` metodu düzenli ifade alır, ona ise tek bir özel karakter verilmiş: `path.split(".")` hiç parça vermez, `split("\|")` ise her iki harfin arasından keser. Karakterin kendisinden bölmek için, yine `List` veren `path.split(re"\.")` yazın. |

<!-- en: bf2566f419 -->
## Bütün tanılama kodları

Yukarıdaki bölümler, karşılaşma olasılığınız en yüksek kodları örneklerle açıklar. Bu tablo bütün `E` ve `I` kodlarını listeler; böylece derleme çıktısında görülen bir kod her zaman aranabilir. `W` kodları için yukarıdaki [Uyarılar](#warnings) bölümüne bakın.

| Kod | Anlamı |
|------|---------|
| `I0000` | derleyici iç hatası: programınızda değil, derleyicide bir hata |
| `E0000` | … tipi bekleniyor, ama … tipi kullanıldı |
| `E0001` | … işleci … tipine uygulanamaz |
| `E0002` | değişken bulunamadı |
| `E0003` | sınıf bulunamadı |
| `E0004` | ….… alanı bulunamadı |
| `E0005` | ….…(…) için uygulanabilir bir metot bulunamadı |
| `E0006` | belirsiz metot |
| `E0007` | … yerel değişkeni iki kez tanımlandı |
| `E0008` | … sınıfı iki kez tanımlandı |
| `E0009` | ….… alanı iki kez tanımlandı |
| `E0010` | ….…(…) metodu iki kez tanımlandı |
| `E0011` | … genel değişkeni iki kez tanımlandı |
| `E0012` | …(…) fonksiyonu iki kez tanımlandı |
| `E0013` | ….…(…) metoduna … sınıfından erişilemez |
| `E0014` | ….… alanına … sınıfından erişilemez |
| `E0015` | … sınıfına … sınıfından erişilemez |
| `E0016` | … içeren kalıtım ilişkileri döngüsel |
| `E0018` | … sınıfının kalıtımı geçersiz: … |
| `E0019` | ….… metodu çağrılamaz |
| `E0020` | bu metot değer döndüremez |
| `E0021` | …(…) için uygulanabilir bir kurucu bulunamadı |
| `E0022` | belirsiz kurucu |
| `E0023` | bir arayüz gerekir, ama … tipi kullanıldı |
| `E0025` | …(…) kurucusu iki kez tanımlandı |
| `E0026` | üretilen ….…(…) metodu yineleniyor |
| `E0027` | … tipi kutulanabilir bir tip değil |
| `E0028` | atanabilir bir konum (lvalue) gerekir |
| `E0029` | … tip parametresi iki kez tanımlandı |
| `E0030` | … tipi tip argümanı almaz |
| `E0031` | … tipi … tip argümanı bekliyor, ama … verildi |
| `E0032` | … tip argümanı bir başvuru tipi olmalıdır |
| `E0033` | ….… metodu tip argümanı almaz |
| `E0034` | ….… metodu … tip argümanı bekliyor, ama … verildi |
| `E0035` | tip silme sonrası JVM imzası çakışması: ….…… |
| `E0036` | … val değerine atama yapılamaz |
| `E0037` | … sınıfı …(…) soyut metodunu gerçeklemeli veya abstract olarak bildirilmelidir |
| `E0038` | … soyut sınıfının örneği oluşturulamaz |
| `E0039` | …(…) metodu, … içindeki final metodu geçersiz kılamaz |
| `E0040` | … metodu … ilkel tipi üzerinde çağrılamaz |
| `E0041` | … tipi geçerli bir metot çağrısı hedefi değil |
| `E0042` | bütün durumları kapsamayan örüntü eşleme |
| `E0043` | bilinmeyen parametre adı: … |
| `E0044` | yinelenen argüman: … |
| `E0045` | adlandırılmış argümandan sonra konumsal argümana izin verilmez |
| `E0046` | parçalama örüntüsünde yanlış sayıda bağlama |
| `E0047` | … bir record tipi değil veya yok |
| `E0048` | break yalnızca döngü içinde kullanılabilir |
| `E0049` | continue yalnızca döngü içinde kullanılabilir |
| `E0050` | geçerli örnek, statik bağlamda kullanılamaz |
| `E0051` | … metodu için dönüş tipi gerekir |
| `E0052` | … lambda parametresi bir tip belirtmelidir |
| `E0053` | döngüsel tip takma adı bulundu: … |
| `E0054` | yinelenen tip takma adı: … |
| `E0055` | … fonksiyonunun gövdesi olmalıdır |
| `E0057` | … tip parametresinin değeri null olabilir ve üyelerine doğrudan erişilemez |
| `E0058` | … etiketi, çevreleyen hiçbir döngüde tanımlı değil |
| `E0059` | geçersiz düzenli ifade sabiti: … |
| `E0060` | düzenli ifade örüntüsünde … yakalama grubu var, ama … bağlama verildi |
| `E0061` | … record bileşeninin tipi …; bu tip `…` yan tümcesinden türetilemez |
| `E0062` | … record bileşeninin tipi …; derive! bunu serileştiremez |
| `E0063` | bilinmeyen derive! işareti `…` |
| `E0066` | … ham tipine izin verilmez; tip argümanlarını yazın (örn. |
| `E0067` | … metodu, … döndürmeden gövdesinin sonuna ulaşabilir |
| `E0068` | …(…) metodu override ile işaretli, ama … tipinin hiçbir temel sınıfında veya arayüzünde bir metodu geçersiz kılmıyor |
| `E0069` | yerel … val değeri bildiriminde ilklendirilmelidir |
| `E0070` | … tipindeki değer null olabilir ve üyelerine doğrudan erişilemez |
| `E0071` | … bir tip değil, değişkendir |
| `E0072` | … soyut metodunun gövdesi olamaz (gövde sessizce yok sayılırdı) |
| `E0073` | bir Map (…) foreach ile doğrudan gezilemez |
| `E0076` | bilinmeyen shape biçimi `…` |
| `E0077` | `…` tool'u burada `…` yapıyor (… çağrısıyla), ama bunu bildirmiyor |
| `E0078` | `…` tool'u `…` yeteneğini bildiriyor, ama gövdesinde bunu yapabilecek bir şey yok |
| `E0079` | `…` tool'unun `…` yeteneği geçersiz: … |
| `E0081` | tool parametresi CLI'dan dönüştürülemiyor |
| `E0082` | yinelenen tool adı `…` |
| `E0083` | … için bu catch yan tümcesine asla ulaşılamaz: … için önceki bir catch yan tümcesi onu zaten yakalıyor |
| `E0084` | … üzerinde …(…) uzantı metodu yineleniyor |
| `E0085` | … statik metodunun gövdesi olmalıdır |
| `E0086` | … record bileşeni … içinde yineleniyor |
| `E0087` | … sınıfının birincil kurucusu var; bu yüzden her `def this` ona devretmelidir |
| `E0088` | … içindeki kurucu devretmeleri, üst sınıfı çağıran bir kurucuya asla ulaşmıyor |
| `E0089` | bir record / enum `def this` bildiremez: … zaten kanonik kurucusuna sahip |
| `E0090` | `this`, … nesnesi var olmadan önce bir kurucunun devretme argümanlarında kullanıldı |
| `E0091` | … bir değişken değil, sınıftır |
| `E0092` | … ilkel tipinin örneği `new` ile oluşturulamaz |
| `E0093` | `…` ve `…` parametreleri (`…` içinde) aynı `--…` komut satırı bayrağına yanıt verirdi |
| `E0094` | `main` parametresi `…`, bir argümandan okunamayan … tipinde |
| `E0095` | `main` metodunun String[] veya List tipindeki `…` parametresi desteklenen bir konumda değil |
| `E0096` | … soyut metodu özel olamaz |
| `E0097` | … örneği zaten tanımlı (her (trait, tip) için en çok bir örneğe izin verilir) |
| `E0098` | … enum'u ortak parametreleri `case` durumlarıyla karıştırıyor |
| `E0099` | … enum'u tip parametresi alamaz |
| `E0100` | bu `case`, birden çok tip/parçalama/düzenli ifade/bağlama örüntüsünü `,` ile birleştiriyor |
| `E0101` | bu lambda … parametre alıyor, ama beklenen … fonksiyon tipi … alır |
| `E0102` | … için bir extension bloğu zaten tanımlı (aynı tipin metotlarını tek blokta toplayın) |
| `E0103` | `foreach (a, b) in ...`, bir Map'in girdilerini gezer veya record, girdi, liste ya da dizi olan öğeleri parçalar, ama bu … |
| `E0104` | …(): …, ….…(): … metodunu geçersiz kılamaz (dönüş tiplerinden biri ilkelse ikisi aynı tip olmalıdır) |
| `E0105` | `…` yan tümcesi bir sözleşmedir ve sözleşmeler kapalı (`--contracts check` ile derleyin) |
| `E0106` | bu sözleşme … çağırıyor ve o … (bir sözleşme G/Ç yapamaz ve belleğe yazamaz) |
| `E0107` | `old(...)` yalnızca bir `ensures` veya `history` içinde kullanılabilir |
| `E0108` | bu `history` bir ön sıralama değil: … hem yansımalı hem geçişli değil |
| `E0109` | bu yazma, … üzerindeki … history yan tümcesini bozabilir |
| `E0110` | bir `invariant` veya `history`, değişebilir bir nesne tutan bir alanı adlandırıyor ya da böyle bir alan başka bir nesne üzerinden yazılıyor |
| `E0111` | `invariant` veya `history` içeren bir sınıf, bir Java sınıfını genişletiyor |
| `E0112` | bu metot, … durumundan çalıştırıldığında … history yan tümcesini bozuyor |
| `E0113` | derleme çalıştırdığında … kapalı yüklemi … oluyor |
| `E0114` | … Shape'i gidiş dönüş sözleşmesini bozuyor |
| `E0115` | `super.…(...)`, … tipinin soyut bir metodunu çağırıyor |
| `E0116` | … sınıfı, … arayüzlerinin her birinden varsayılan bir …(…) devralıyor ve hiçbiri diğerlerininkini geçersiz kılmıyor |
| `E0117` | `self` kullanımdan kalktı; `this` yazın |
| `E0118` | bir do bloğunda `<-` işaretinin sağ tarafı (veya bir deyim) monadın bir değeri olmalıdır, ama bu … |
| `E0119` | `sum`, öğe tipi için bir `Numeric` örneği gerektirir: Int, Long, Double, Float, BigInteger ve BigDecimal çalışır; diğerleri için `xs.sumBy { x -> x.doubleValue() }` yazın |
| `E0120` | … annotation bildirimi: bilinmeyen hedef, bilinmeyen retention ya da izin verilmeyen bir bileşen tipi veya varsayılan |
| `E0121` | … enum'unun `case` durumları var; bu yüzden gövdesi yalnızca metot bildirebilir |
| `E0122` | … enum'unun yalnızca json shape'i olabilir |
| `E0123` | burada … bekleniyordu, ama bu …. Biçim şudur: … |
| `E0124` | … içe aktarılmamış; `import syntax { … }` ekleyin |
| `E0125` | içe aktarılacak böyle bir söz dizimi yok veya …, … ya da … olabilir |
| `E0126` | söz dizimi tanımı: örüntü veya şablon çalışamaz |
| `E0127` | bir söz dizimi tanımının `error("...")` ile verdiği ileti |
| `E0128` | … içindeki …(…) metodu … arayüzünün bir metodunu gerçekliyor; bu yüzden genel olmalıdır |
| `E0129` | bu `match` değer olarak kullanılıyor; bu yüzden bir `case _ =>` gerekir |
| `E0130` | … alanı değersiz kalıyor |
| `E0131` | "…" bir süre değil |

<!-- en: 73c9499ed9 -->
## Ayrıca bakın

- [Dil belirtimi](specification.md)
- [Standart kütüphane](stdlib.md)
