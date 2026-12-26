<!-- en: a8d8d8ed39 -->
# Null Güvenliği

Onion, Kotlin'den esinlenen null güvenliği özellikleri sunar ve `NullPointerException`'dan daha derleme sırasında kaçınmanıza yardım eder.

<!-- en: 13e59bea01 -->
## Null Olabilen Tipler

Onion'daki tipler varsayılan olarak `null` tutamaz. `null`'a izin vermek için `?` son ekini kullanın:

```onion
// Non-nullable: not meant to hold null
val name: String = "Alice"
// val name: String = null  // W0012 warning — see "Null Literal Checking" below

// Nullable: can be null
val maybeName: String? = null  // OK
val anotherName: String? = "Bob"  // Also OK
```

`null` sabitini null olamayan bir tipe atamak hata değil, **uyarıdır**; böylece `null`, `val anything: Object = null` gibi sıradan JVM kodunda kullanılabilir kalır. Bu ödünleşim ve kendi derlemenizde bunu nasıl hataya çevireceğiniz [Null Sabiti Denetimi](#null-literal-checking-w0012) bölümünde anlatılır.

<!-- en: c8678c83ac -->
### Tip Uyumluluğu

- `T`'den `T?`'ye geçişe izin verilir (genişletme)
- `T?`'den `T`'ye geçişe izin **verilmez** (açıkça ele alınmalıdır)

```onion
val s: String = "hello"
val nullable: String? = s  // OK: String → String?

val maybeS: String? = "world"
// val nonNull: String = maybeS  // Compile error: String? → String
```

<!-- en: 9b752e24eb -->
## Güvenli Çağrı İşleci (`?.`)

Güvenli çağrı işleci, null olabilen bir değerin metotlarına veya özelliklerine güvenle erişmenizi sağlar. Hedef `null` ise ifadenin tamamı istisna fırlatmak yerine `null` döndürür.

<!-- en: 71bac31eb8 -->
### Temel Kullanım

```onion
val s: String? = null
val upper: Object? = s?.toUpperCase()  // Returns null, no exception!

val s2: String? = "hello"
val upper2: Object? = s2?.toUpperCase()  // Returns "HELLO"
```

<!-- en: 80bcb9f4c4 -->
### Argümanlı Metot Çağrıları

```onion
val s: String? = "hello world"
val sub: Object? = s?.substring(0, 5)  // Returns "hello"

val nullS: String? = null
val nullSub: Object? = nullS?.substring(0, 5)  // Returns null
```

<!-- en: 6b8bf7b61a -->
### Null Olamayan Tiplerde Güvenli Çağrı

`?.` işlecini null olamayan tiplerde de kullanabilirsiniz (ancak `null` olamadıkları için pek işe yaramaz):

```onion
val s: String = "hello"
val upper: Object? = s?.toUpperCase()  // Works, returns "HELLO"
```

<!-- en: 1923018995 -->
## Elvis İşleciyle (`?:`) Birlikte

Güvenli çağrı işleci, varsayılan değer vermek için Elvis işleciyle çok iyi çalışır:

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
### Null Olabilen İlkel Tiplerle Elvis

Elvis işleci null olabilen *ilkel* tiplerde de çalışır. Sonuç kutudan çıkarılmış bir ilkel değerdir; bu yüzden null olamayan bir `Int`, `Long`, `Double` vb. tipe doğrudan atanabilir:

```onion
val n: Int? = null
val v: Int = n ?: -1        // -1

val m: Int? = 42
val w: Int = m ?: -1        // 42
```

Bu, ilkel tip döndüren bir metodun güvenli çağrısıyla iyi gider: çağrı kutulanmış bir `Integer?` verir, alıcı `null` olduğunda ise `?:` ilkel yedek değeri sağlar:

```onion
val s: String? = null
val len: Int = s?.length() ?: -1    // -1 (s is null)

val s2: String? = "hello"
val len2: Int = s2?.length() ?: -1  // 5
```

<!-- en: a7cf810943 -->
### Başka Tipte Bir Yedek Değer

Değer ile yedeği, ortak oldukları tipte buluşur:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

val circles: Map[String, Circle] = [:]
val shape: Shape = circles["a"] ?: new Square(2)

val found: Option[Circle] = Option::none()
val other: Shape = found.getOrElse(new Square(2))
```

- `orElse`, `orElseGet`, `recover` ve `recoverWith` de `Option`, `Result`, `Outcome` veya `Future` üzerinde aynısını yapar.
- Boş bir sabit, değerin tipini alır: `Map[String, List[Int]]` üzerinde `m[key] ?: []` bir `List[Int]`'tir.
- Yalnızca `Object`'i paylaşan iki tip hatadır: `?:` için E0001, metot için E0005.

<!-- en: 68d181a7ae -->
### Sağında Denetim İfadesi Olan Elvis

`?:` işlecinin sağında, `throw` ve `return` gibi denetim akışı ifadeleri dahil her ifade bulunabilir. Bu yüzden `?:`, bir değer eksik olduğunda hemen hata vermenin veya erken çıkmanın kısa bir yoludur:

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

Bir döngüde `continue` eksik bir değeri atlar, `break` ise döngüyü bitirir:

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
## `if` ile Null Denetimi

`null` olup olmadığını olağan `if` deyimleriyle denetleyebilirsiniz:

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
### Olumsuzlanmış Koşullar

`!(cond)`, tipin hangi dalda daraldığını tersine çevirir; erken çıkış tarzında işe yarar:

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
### Null Olabilen Alanlarda Akıllı Dönüşüm

Null denetimi yalnızca yerel değişkenleri değil, null olabilen değişmez (`val`) alanları da daraltır. Bir `if field != null { ... }` bloğunda `T?` tipli bir `val` alanı `T` sayılır, bu yüzden metotlarını doğrudan çağırabilirsiniz:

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

Değişebilir (`var`) bir alan **daraltılmaz**, çünkü değeri denetim ile kullanım arasında değişebilir (denerseniz E0041). Önce yerel bir `val`'e kopyalayın; yerel değişkenler her zaman daraltılır:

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

Değişebilir (`var`) bir **yerel değişken** de, denetim ile kullanım arasında yeniden atanmadığı sürece daraltılır. Yani bir kez atadığınız veya yalnızca başka yerde yeniden atadığınız bir `var`, gereken yerde yine daralır:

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

Denetlenen dalın içinde daraltma, değişken yeniden atanana kadar sürer. Onu yeniden atayabilecek bir deyim (iç içe bir `if`, bir döngü) sonrası için daraltmayı bitirir:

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

Bu, `line`'ın döngü gövdesinin başında daraltıldığı `while (line = next()) != null { ... }` okuma döngüsü kalıbını da kapsar. Kullanımdan *sonraki* bir atama daraltmayı geri almaz; ama bir kapanışın yakaladığı `var`, kapanışın içinde null olabilir kalır, çünkü kapanış değişken değiştikten sonra çalışabilir.

<!-- en: 8944988a39 -->
### Başka bir değerin içindeki değeri denetleme

Denetim, değişemeyen değerler üzerinden ulaşılan bir record bileşeni ve bir `val` alanı için de geçerlidir:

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

- `x?.a() != null`, `x`'in de null olmadığını söyler.
- `is` de aynı biçimde çalışır: `if e.left() is Num` sonrasında `e.left()` bir `Num`'dır.
- Yol; hiç yeniden atanmayan bir yerel değişkenden, `this`'ten veya üst düzey bir `val`'den başlar.
- Yoldaki bir `var` veya sizin yazdığınız bir metot yolu bitirir, çünkü ikinci okuma farklı olabilir. Değeri bir `val`'e koyup onu denetleyin.

<!-- en: 4078164b5b -->
### Null denetimi nerede daraltır

Null denetimi, denetlenen değerin null olmadığını denetim akışının güvence altına aldığı her yerde daraltır; yalnızca bir `if`'in `then` dalında değil. Aşağıdakilerin hepsi `x`'i daraltır:

```onion
if x != null && x.length() > 0 { ... }   // right operand of && (x is non-null there)
val ok = x == null || x.length() == 0    // right operand of || (x is non-null when the left is false)
while x != null { x.length() }           // while body (runs only when x != null)
for var i: Int = 0; x != null; i = i + 1 { x.length() }   // for body, same reason
v match { case s if s != null => s.length() ... }        // a case body, guarded by its `if`
```

`while`/`for` daraltması akışı izler; bu yüzden alışılmış ilerleyen işaretçi döngüsü çalışır: ilerletmeden *önceki* kullanım daralmıştır, yeniden atama ise o noktadan sonra daraltmayı kaldırır:

```onion
var cur: Node? = head
while cur != null {
  visit(cur.value)   // cur narrowed to Node here
  cur = cur.next     // advance; narrowing cleared past this point
}
```

`if x == null || cond { return }` ile koruma, devam eden yolda `x`'i daraltır; erken dönüşten sonra `x` null değildir.

<!-- en: 80f3035ead -->
## Güvenli Çağrıların Dönüş Tipi

Güvenli çağrı ifadesinin dönüş tipi her zaman null olabilir (`T?`), çünkü hedef `null` olduğunda `null` döndürebilir:

```onion
val s: String? = "hello"

// toUpperCase() returns String, but s?.toUpperCase() returns String?
val upper: Object? = s?.toUpperCase()
```

İlkel dönüş tipleri kutulanır (örneğin `Int`, `Integer?` olur):

```onion
val s: String? = "hello"
val len: Object? = s?.length()  // Returns boxed Integer (5), not primitive int
```

<!-- en: b60765a699 -->
## Tam Örnek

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

Çıktı:
```
maybeString is null: true
definiteString is null: false
Upper: HELLO
nullResult is null as expected
Substring: hel
```

<!-- en: 91bed560e6 -->
## İyi Uygulamalar

1. **Null olamayan tipleri yeğleyin** - `T?`'yi yalnızca `null` anlamlı bir değer olduğunda kullanın
2. **Zincirler için `?.` kullanın** - Güvenli çağrı zincirleriyle iç içe null denetimlerinden kaçının
3. **`?:` ile varsayılan değer verin** - Makul varsayılanlar için Elvis işlecini kullanın
4. **Erken denetleyin** - Null olabilen girdileri fonksiyon sınırlarında doğrulayın

<!-- en: 8795fd3e66 -->
## Diğer Dillerle Karşılaştırma

| Özellik | Onion | Kotlin | Java |
|---------|-------|--------|------|
| Null olabilen tip | `T?` | `T?` | `@Nullable T` |
| Güvenli çağrı | `?.` | `?.` | N/A |
| Güvenli indeksleme | `?[i]` | N/A | N/A |
| Elvis işleci | `?:` | `?:` | N/A |
| Null olmadığını belirtme | `!!` | `!!` | N/A |

<!-- en: c277914bf8 -->
## Null Sabiti Denetimi (W0012)

`null` sabitini null olamayan bir tipe atamak uyarı verir:

```onion
val s: String = null     // W0012: declare as String? or avoid null
val ok: String? = null   // fine
```

Uyarı bildirimleri, atamaları, argümanları ve dönüş değerlerini kapsar. `--warn error` ile hataya yükseltin veya `--Wno null-to-non-nullable` ile bastırın.

Java API'leri denetlenmez, çünkü derleyici null kabul edip etmediklerini bilmez:

- Bir Java metodunun döndürdüğü değer.
- Bir Java metoduna verilen `null` argümanı: `String::format("%s", null)` ve `Http::encodeUrl(null)` uyarı vermez.
- Parametrenin, alıcının kendi tip argümanı olduğu durum bunun dışındadır: `List[String]` üzerinde `xs.add(null)` uyarı verir, çünkü `String`'i orada siz seçtiniz. O tip argümanı ilkel ise bu uyarı değil, hatadır (E0000): `List[Int]` üzerinde `xs.add(null)`, `(Int) -> T` üzerinde `f(null)`. Bir `Int` hiçbir zaman null olmaz; `null` saklamak için tip argümanını `Int?` yazın (`List[Int?]`).

Onion ile yazılmış bir metot, ayrı derlenmiş olsa bile uyarı verir (`src/`'yi çağıran bir projenin `tests/`'i veya bir Onion kütüphanesinin jar'ı).

<!-- en: db52893ae6 -->
### Neden hata değil de uyarı

Buraya yazılan değerin `null` olduğu derleme sırasında kesindir; sonraki bir kullanım kesinlikle `NullPointerException` demektir ve hata daha iyi görünebilir. Uyarı olmasının nedeni, aynı denetimin kapsadığı birkaç yerde `null`'ın *geçerli* bir değer de olmasıdır:

- `val anything: Object = null`; bu sıradan JVM kodudur.
- Tipi yalın bir tip değişkeni `T` olan alan veya yerel değişken; orada bir örnek olmadan kullanılabilecek tek değer `null`'dır (bkz. issue #283).

Hata yapmak denendi ve vazgeçildi: 12 test takımında 23 test bozuldu; neredeyse hepsi gizli NPE değil, yukarıdaki gibi geçerli kullanımlardı. Kendi kodunuzda böyle durumlar yoksa `--warn error`, bunu Java ile birlikte çalışmaya dayatmadan derlemenize katı davranışı verir.

Katılığı yalnızca en önemli yerde istiyorsanız `null`'ı null olamayan *bildirimlerden* (`val s: String = null`) uzak tutun; sonradan beklenmedik bir NPE'ye dönüşen biçim budur. `null`'ı, onu kabul ettiği belgelenmiş API'lerin argümanlarına ayırın.

<!-- en: 9114c028bc -->
## Null Olabilen Tiplerde `==`, Null Güvenli Değer Eşitliğidir

Bir işlenen statik olarak null olabilse bile `==` **değer eşitliğidir** (`java.util.Objects.equals` ile aynı). İkisi de null ise eşittir, yalnızca biri null ise eşit değildir, aksi halde `equals` ile karşılaştırılır. **Önce null denetimi gerekmez:**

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

Çıktı:
```
no match
```

Tip `?` demese de aynısı geçerlidir. `Map`, olmayan bir anahtar için `null` verir; bir Java metodu da verebilir:

```onion
val ages: Map[String, Int] = ["ann": 30]
println(ages["bob"] == 30)        // false
println(ages["bob"] != 30)        // true
```

Değer eşitliği yerine referans özdeşliği gerektiğinde `===` kullanın.

<!-- en: 8ead6d8f65 -->
## Güvenli İndeksleme (`?[]`) ve Null Olmadığını Belirtme (`!!`)

`xs?[i]`, null olabilen bir alıcıyı indeksler: `xs` null ise null, değilse öğeyi (null olabilir tipe genişletilmiş olarak) verir. Diziler, `List` ve map'lerde çalışır ve `?.` ile zincirlenir:

```onion
val xs: List[String]? = loadOrNull()
val first = xs?[0]
val rest = xs?[1..]       // a slice works the same way
val len = names?[0]?.length()
```

`expr!!`, değerin null olmadığını öne sürer: statik tip bir düzey null olabilirliği kaybeder ve değer aslında null ise tam o noktada `NullPointerException` fırlatılır. `?.`, `?:` veya null denetimini yeğleyin; `!!`'ı tip sisteminden daha iyi bildiğinizde kullanın:

```onion
val s: String? = definitelyThere()
println(s!!.length())
```

<!-- en: 79d0d76a16 -->
## Null'ı Ayırt Eden Jenerikler

Tip parametreleri, null olabilirlik karşısında Kotlin'dekiler gibi davranır.

<!-- en: 0c5f5f41e0 -->
### Yalın `[T]`, null olabilen tipleri de kapsar

Sınırsız bildirilen bir tip parametresi, tip argümanı olarak hem `String`'i hem `String?`'yi kabul eder:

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

`T` null olabilen bir tip olabileceği için, jenerik gövdede `T` tipli değerlerin üyelerine doğrudan erişilemez (E0057):

```onion
def show(): String {
  return this.item.toString()       // E0057: item may be null
}
```

Güvenli çağrıyı, Elvis işlecini veya null denetimini kullanın; yani `T?` için geçerli olan aynı araçları:

```onion
def safe(): String? { return this.item?.toString() }
def fallback(): String { return (this.item ?: "fb").toString() }
def checked(): String {
  val it = this.item
  if it != null { return it.toString() } else { return "<null>" }
}
```

<!-- en: a44d492030 -->
### `[T extends B]`, T'yi null olamaz tutar

Sınır bildirmek, parametreyi null olamayan tiplerle kısıtlar: null olabilen tip argümanları reddedilir ve gövdede `T` değerleri serbestçe kullanılabilir:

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

Bu `[T extends Object]` için de geçerlidir; yalın `[T]`'den farklı olarak null olabilen argümanları reddeder.

<!-- en: 7c8dbbb534 -->
### `[T extends B?]`, sınırla birlikte null'a yeniden izin verir

```onion
class Cache[T extends Comparable?] { ... }   // accepts String and String?
```

<!-- en: 9a1ed86a39 -->
### Çıkarım

Tip argümanı çıkarımı, argümanlar gerektirdiğinde null olabilen tipleri bağlar ve karışık durumları birleştirir:

```onion
static def first[T](a: T, b: T): T { return a }

first(maybe, "solid")   // T := String?  (String? + String merge)
```

Java sınıflarından gelen tip değişkenleri *platform* parametreleridir: null olabilirlikleri bilinmez; bu yüzden null olabilen argümanları kabul eder ve doğrudan kullanılabilir kalırlar (Java değerlerine başka yerlerde davranıldığı gibi).

<!-- en: ca7fb99e77 -->
### Null olabilecek bir değeri kutudan çıkarma (W0015)

Bir null'ı `Int`'e çıkarmak istisna fırlatır; bu yüzden değeri veya okunduğu koleksiyonu Onion oluşturmadıysa uyarı verilir:

```onion
def f(n: Int): Int = n
val made = [1, 2]
val java = Arrays::asList(new Integer[2])   // holds two nulls

f(made[0])          // no warning
f(java[0])          // W0015: Java made the list
f(["a": 1]["b"])    // W0015: a lookup that finds nothing is null
```

Bunu varsayılan bir değerle veya bir denetimle çözün:

```onion
f(java[0] ?: 0)
val n = java[0]
if n != null { f(n) }
```

- Her zaman uyarılır: «burada bir şey yok» için null yanıtı veren aramalar (`map[k]`, `Map.get`, `Deque.poll()`).
- Öğe okuma (`xs[i]`, `List.get`, `Iterator.next`, `Map.Entry.getValue`) koleksiyona bağlıdır. Tip bildirimi bunu değiştirmez: `val l: List[Int] = Arrays::asList(..)` yine Java'nın oluşturduğu bir listedir.
- `List[Int]` olarak bildirilen bir parametreye, alana veya metot sonucuna, öğe doğrudan ondan okunduğunda güvenilir. Bir Java listesini başkasına geçirmeden önce denetleyin.
- Denetim, yerel bir değişken için geçerlidir. Bir alanı veya üst düzey bir `var`'ı önce bir `val`'e okuyun.
- `List[Int]` üzerinde `xs.add(null)` derlenmez. Listeyi alan Java kodu yine de içine null koyabilir ve `xs`'ten okumak bu konuda uyarmaz.

<!-- en: f39894bfc6 -->
### Null döndürebilen kütüphane çağrıları

«Burada bir şey yok» için null yanıtı veren bir standart kütüphane çağrısının tipi null olabilir. Sonucunu denetlemeden kullanmak E0070'tir:

```onion
def agent(req: Server.Request): String = req.header("User-Agent") ?: "unknown"

def port(config: Object): Int = Json::getInt(config, "port") ?: 8080
```

| Ne zaman null | Çağrılar |
|---|---|
| başlık, seçenek veya yol yoksa | bir sunucu isteğinin veya yanıtının `header(name)`'i, `Args`'ın `option(name)`'i, `Config::get` |
| anahtar yoksa veya başka bir tip tutuyorsa | `Json::get`, `getString`, `getInt` ve diğer okuyucular, `asObject`, `asArray` |
| metin ayrıştırılamıyorsa | `Json::parseOrNull`, `Yaml::parseOrNull`, `Toml::parseOrNull`, `Xml::parseOrNull` |
| okunacak başka bir şey yoksa | `Net`'in `readLine()`'ı, bir kanalın `receive()` ve `receiveTimeout(n)`'i |
| değer yoksa | `orNull()`, `minOrNull()`, `maxOrNull()` ve bir `Json::value`'nun `asString()` ile `raw()`'ı |

`null` belgesi null olarak ayrıştırılsa da `Json::parse`'ın tipi yalın `Object`'tir.

<!-- en: d073f7005b -->
## Sonraki Adımlar

- [Denetim Akışı](control-flow.md) - if, while, for, match
- [Fonksiyonlar](functions.md) - Fonksiyon tanımları ve lambda'lar
- [Değişkenler ve Tipler](variables-and-types.md) - Tip sistemine genel bakış
