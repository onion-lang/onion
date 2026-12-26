<!-- en: 2b9b93955e -->
# Dil Belirtimi

Bu sayfa, Onion'un söz dizimini ve anlamını şu anki derleyicinin gerçeklediği biçimiyle özetler. Söz diziminde esas olan ayrıştırıcıdır: `OnionFastParser.on`.

<!-- en: fe2f18f744 -->
## Sözcüksel Yapı

<!-- en: aacfefb60c -->
### Anahtar Sözcükler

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

Anahtar sözcükler, ters tırnak içine alınarak tanımlayıcı olarak kullanılabilir: `` `class` ``.

İki grup, anahtar sözcük olamayacakları yerlerde ters tırnak gerektirmez:

- `type`, `record`, `instance` ve `forward`, ardından bir bildirim gelmedikçe addır: `val type = 1`, `record Token(type: Kind)`, `foreach record in rows { }`.
- `class`, `this`, `super` ve `new` dışındaki her anahtar sözcük; `.`, `?.` veya `::` işaretinden sonra ve imzası olan bir `def` sözcüğünden sonra addır: `p.or(q)`, `token.type()`, `Thread::yield()`, `def is(kind: Kind): Boolean`.

`self` ayrılmıştır ama kullanımdan kalkmıştır: E0117 hatasıdır. Geçerli örnek için `this` yazın.

<!-- en: aac8b38130 -->
### Tanımlayıcılar

- Bir harf veya alt çizgiyle başlar, ardından harfler, rakamlar ve alt çizgiler gelir
- Büyük ve küçük harf ayrılır

<!-- en: 4149cd9a83 -->
### Sabitler

**Tam sayı sabitleri** (her sayı sabitinde alt çizgiler rakamları gruplayabilir):
- Onluk: `42`, `1_000_000`
- Onaltılık: `0xFF`, `0xFF_FF`
- İkilik: `0b1010`, `0b1010_1010`
- Sekizlik: `077`

Tipi sonekler belirler: `B` (Byte), `S` (Short), `L` (Long); soneksiz tam sayılar `Int` olur.

**Kayan noktalı sayılar:** `3.14`, `1.23e10`, `1_234.5`. Varsayılan `Double` tipidir; `f`/`F` `Float`, `D` ise açıkça `Double` demektir.

**Dizeler:** olağan kaçış dizileriyle `"text"`; çok satır için `"""..."""`. Ara değerleme, ifadeleri `#{expr}` ile yerleştirir (içinde iç içe dize sabitleri kullanılabilir). `#{expr,8}` değeri sağa yaslayarak 8 sütuna tamamlar; `#{expr,-8}` sola yaslar. `#{expr:.2f}` bir sayıyı biçimlendirir: bkz. [Format](stdlib.md#format-module).

**Karakterler:** `'A'`, `'\n'`. **Mantıksal değerler:** `true`, `false`. **Null:** `null`.

**Koleksiyon sabitleri:** `[1, 2, 3]` bir `List` oluşturur; `["a": 1, "b": 2]` ekleme sırasını koruyan bir `Map` oluşturur; `[:]` boş map'tir.

**Aralıklar:** `a..b` (sonu dahil) ve `a..<b` (sonu hariç). Bir koleksiyon oluşturmadan `foreach` ile gezilebilir. İki `Int` bir `onion.Range` oluşturur; sınırları `Long`, `Char` ve `LocalDate` olan aralıklar da gezilebilir, sıralı başka her tipin aralıkları ise yalnızca `in` sorusunu yanıtlar: bkz. [başka değerlerin aralıkları](stdlib.md#ranges-of-other-values).

<!-- en: 81438b58a8 -->
## Tip Sistemi

<!-- en: 40440dd8d8 -->
### İlkel Tipler

| Tip | Boyut |
|------|------|
| `Byte` / `Short` / `Int` / `Long` | 8/16/32/64 bit tam sayılar |
| `Float` / `Double` | IEEE 754 |
| `Char` | 16 bit Unicode |
| `Boolean` | `true`/`false` |

Büyük harfle başlayan adlar ilkel tipleri gösterir; kutulanmış sarmalayıcı sınıflar `JByte`, `JInteger`, `JDouble` gibi adlarla kullanılabilir. `Object`/ `Number` bağlamlarında kutulama otomatiktir.

<!-- en: 698272662e -->
### Başvuru Tipleri

- **Sınıf / arayüz tipleri**, tip argümanı verilmiş genel tipler dahil: `List[String]`, `Box[T]`
- **Dizi tipleri**: `T[]`, `T?[]` (null olabilen öğeler), çok boyutlu `T[][]`
- **Fonksiyon tipleri**: `Int -> Int`, `(Int, Int) -> String`
- **Null olabilen tipler**: `T?`, aşağıya bakın
- **Null tipi** (`null` değerinin tipi) ve **alt tip (bottom)** (`return`/`throw`/`break`/`continue` gibi geri dönmeyen ifadeler)

<!-- en: 2d97681940 -->
### Null Olabilen Tipler ve Null Güvenliği

`T`, `null` tutamaz; `T?` tutabilir. `T → T?` örtük olarak genişler; `T? → T` için değeri açmak gerekir:

- `x?.member`: güvenli çağrı, sonuç null olabilen tipe genişler
- `xs?[i]`, `xs?[1..3]`: güvenli indeksleme
- `x ?: default`: Elvis; yedek değer null olamıyorsa sonuç tipi artık null olamaz
- `x!!`: null olmadığını ileri sürer (null ise `NullPointerException` fırlatır)
- Akıllı dönüştürmeler: `if x != null { ... }`, değişmez yerel değişkenleri ve hiç atama yapılmayan parametreleri daraltır; `is` denetimleri de benzer biçimde daraltır, `!(cond)` ise hangi dalın daraldığını değiştirir
- Aynısı, `task.due()` gibi her seferinde aynı değeri veren bir yol için de geçerlidir: değişmez bir yerel değişkenden, `this` nesnesinden veya statik bir `val` değerinden başlayan record bileşenleri ve `val` alanları. `a?.b() != null` hem `a` değerini hem `a.b()` değerini daraltır
- `null` sabitini null olamayan bir tipe atamak uyarı verir (W0012)
- `Object`, null olabilen her değeri kabul eder (Scala'nın `Any` tipi gibi en üst tiptir)

<!-- en: 2d0155a2ca -->
### Genel Tipler

`[]` söz dizimiyle yazılan, tip silmeye dayalı genel tipler: `class Box[T]`, `def first[T](xs: List[T]): T`, `record Pair[A, B](first: A, second: B)`. Tip argümanlarında `?`, `? extends T`, `? super T` jokerleri kabul edilir.

İlkel tipler tip argümanı olarak kullanılabilir. İçeride kutulanırlar (`Int` -> `Integer`); böylece Onion kodu, `Comparator[Int]` gibi genel Java arayüzlerini ilkel parametre tipleriyle gerçekleyebilir. Derleyici, silinmiş kutulu sözleşme ile ilkel gerçekleme arasında gereken köprü metotlarını üretir.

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

Tip parametrelerinin null olabilirliği Kotlin'i izler:

- Yalın `[T]`, null olabilen tip argümanlarını kabul eder (`Box[String?]`); genel gövdede `T` tipindeki değerlerin üyelerine, `?.`, `?:`, `!!` veya bir null denetimiyle daraltılana kadar doğrudan erişilemez (E0057)
- `[T extends B]`, `T` tipini null olamayan tiplerle sınırlar ve doğrudan erişime izin verir; `[T extends B?]`, `B` sınırıyla null olabilmeye yeniden izin verir
- Java sınıflarından gelen tip değişkenleri *platform* tipidir: iki yönde de hoşgörülüdür

<!-- en: 0faf91adc8 -->
### Tip Dönüşümleri

Genişletme (`Byte → Short → Int → Long → Float → Double`, `Char → Int`) otomatiktir. Daraltma için `as` gerekir:

```onion
val i: Int = (3.14 as Int)
```

`as`, başvuru dönüştürmesi için de kullanılır: `(obj as JButton).getText()`. `expr is Type` çalışma zamanındaki tipi sınar.

<!-- en: bd0612b2e9 -->
## Bildirimler

<!-- en: f56d9f4804 -->
### Değişkenler

```onion
val name: Type = expr     // immutable
var name: Type = expr     // mutable
val inferred = expr       // local type inference
val (a, b) = recordValue  // destructuring (records / Map.Entry / a List or array by index)
```

<!-- en: 057c4286e1 -->
### Fonksiyonlar

```onion
def name(param: Type, opt: Type = default): ReturnType { body }
def name(param: Type): ReturnType = expression      // expression body
def vararg(parts: String...): String { ... }        // varargs
def generic[T](x: T): T { ... }                     // method type params
```

Çağrılarda argümanlar adla verilebilir (`f(b = 2, a = 1)`); yazılmayan parametreler varsayılanlarla doldurulur. Metotlar, kurucular ve record'lar adlandırılmış argümanları ve varsayılanları destekler. Argümanlar yazıldıkları sırayla değerlendirilir.

<!-- en: 1b62c73e46 -->
### Sınıflar

```onion
class Name [TypeParams] [(primary params)] [extends Super[(args)]] [conforms I1, I2] {
  sections
}
```

**Birincil kurucular:** `val`/`var` parametreleri, otomatik atanan genel (final/değişebilir) alanlar veya önlerine yazılan erişime sahip alanlar (`private val key: String`) bildirir; düz parametreler yalnızca kurucuda vardır: onları `extends Super(args)` ve örnek alanı ilklendiricileri okur, metotlar okuyamaz (E0002). Sınıf gövdeleri isteğe bağlıdır.

```onion
class Point(val x: Int, val y: Int)
class Dog(name: String, val breed: String) extends Animal(name)
```

**İkincil kurucular** `def this` ile bildirilir ve `: this(...)` ile sınıfın başka bir kurucusuna devreder. Birincil kurucusu olan bir sınıfta (parametre listesi, `extends` üzerinde argümanlar veya ikisi birden) her ikincil kurucu ona devretmelidir (E0087); tek ayrıksı durum, her kurulumda alan ilklendiricilerinden sonra çalışan parametresiz tek bir `def this { ... }` kurucusudur. Üst sınıfın kurucusunu yalnızca birincil kurucu çağırır ve `val`/`var` parametre alanlarını yalnızca o saklar. Birincil kurucusu olmayan bir sınıf, üst sınıfın argümansız kurucusunu örtük olarak çağıran `def this` kurucuları bildirebilir.

```onion
def this(params) : this(args) { body }   // delegate to a sibling constructor
def this(params) { body }                // only in a class with no primary
def this(params) throws E1, E2 { body }  // `throws` as on a method, after any `: this(args)`
```

Üyeler varsayılan olarak özeldir; erişimi `public:` / `protected:` / `private:` bölümleri belirler. `internal` bir üye bölümün erişimini almaz: yalnızca kendi modülünde görünür ve JVM'de pakete özeldir; `internal` bir tip de öyledir. Erişim belirteci olmayan bir Java üyesi veya sınıfı da yalnızca paketinin adını taşıyan modülden kullanılır. `static def` statik metotlar, `static val` sabitler bildirir. Alan ilklendiricileri, birincil kurucu parametrelerini sakladıktan sonra, bildirim sırasıyla ve yalnızca birincil kurucuda çalışır. `: this(...)` veya `extends B(...)` argümanlarında ne `this` ne de bir alan okunabilir (E0090); devretme döngüsü reddedilir (E0088); record'lar ve enum'lar başka bir kurucu bildiremez (E0089). Bir record, parametresiz ve `return` içermeyen tek bir `def this { ... }` bildirebilir: kanonik kurucuda, bileşenler saklanmadan önce onların üzerinde çalışır.

<!-- en: 4afc9a3101 -->
### Arayüzler

```onion
interface Greeter {
  def name(): String                                  // abstract
  def greet(): String { return "Hello, " + this.name() }  // default method
  def shout(): String = "HEY " + this.name()          // expression body
  static def polite(name: String): String = "Dear " + name  // Greeter::polite("Ann")
}
```

Gövdesi olan metotlar JVM varsayılan metotlarına derlenir. `sealed interface`, gerçeklemeleri derleme birimiyle sınırlar ve `match` içinde bütünlük denetimini açar. Sınıf dosyası, Java'nınki gibi alt tipleri listeler. Bu yüzden başka bir modüldeki `match` de denetlenir ve oradaki bir sınıf veya lambda arayüzü gerçekleyemez (E0018).

<!-- en: 61a9ad3897 -->
### Annotation Tipleri

```onion
annotation Route(path: String, method: String = "GET") on METHOD, TYPE retention RUNTIME
```

Bu, Java kodunun ve yansımanın kullanacağı bir annotation tipi tanımlar.

- Bir bileşen; ilkel tip, `String`, `Class`, bir enum, başka bir annotation veya bunların tek boyutlu bir dizisidir.
- Varsayılan değer bir sabittir; dizi için sabitlerin listesidir.
- `on`, `java.lang.annotation.ElementType` adlarını listeler. Her bildirime izin vermek için onu yazmayın.
- `retention`; `SOURCE`, `CLASS` veya `RUNTIME` (varsayılan) olur.

Başka her şey E0120 olur. Onion kodu henüz kendi bildirimlerine böyle bir annotation yazamaz.

<!-- en: df3af3af3e -->
### İç İçe Tipler

Bir sınıf, record veya enum gövdesi, herhangi bir erişim bölümünde `class`, `record`, `interface` ve `enum` tipleri bildirebilir. Bir arayüz veya trait gövdesi de bildirebilir; onun iç içe tipleri geneldir:

```onion
class Parser {
public:
  record Result(n: Int)
  static def run(): Result = new Result(1)
}
val r: Parser.Result = Parser::run()
```

İç içe bir tip statiktir: barındıranının bir örneğini tutmaz ve onun tip parametrelerini görmez. Barındıranın içinde (ve onun içindeki tiplerin içinde) önce yalın adı çözümlenir; dışarıda `Host.Name` olur. `Host$Name` üye sınıfına derlenir. `private:` bölümünde veya ilk bölümden önce yazılan iç içe bir tip, yalnızca onu çevreleyen en dıştaki tipin içinde adlandırılabilir (E0015). İç içe bir `case` enum'unun durumları, enum ile aynı barındıranın içindedir.

<!-- en: 646182625b -->
### Record'lar

```onion
record Point(x: Int, y: Int)
record Pair[A, B](first: A, second: B) conforms SomeInterface
```

Bileşenler, genel erişim *metotları* olan özel final alanlar olur (`p.x()`); `equals`/`hashCode`/`toString`/`copy` üretilir. `copy`, tam kopyaları, konumla ve adla yapılan kısmi kopyaları destekler (`p.copy(y = 9)`). Record'lar `val (a, b) = p` ile ve `match` örüntülerinde parçalanır.

Bir record, sınıf veya enum gibi, metotlardan oluşan bir `{ ... }` gövdesi de taşıyabilir: örnek metotları, statik fabrikalar, özel yardımcılar ve işleç metotları. İlk erişim bölümünden önceki bir üye, sınıftaki gibi özeldir. Metotlar, bileşenler için üretilen erişim metotlarını görür:

```onion
record Fraction(num: Int, den: Int) {
public:
  static def of(n: Int, d: Int): Fraction { ... }
  def plus(o: Fraction): Fraction =            // backs the `+` operator
    Fraction::of(num() * o.den() + o.num() * den(), den() * o.den())
}
```

Gövde alan da bildirebilir. `static val`, record tipinin bir sabitidir (`Fraction::ZERO`). Örnek alanı, `copy` dahil her kurulumda bileşenler saklandıktan sonra ilklendirilir. Bileşen değildir: `equals`, `hashCode`, `toString`, `copy` ve örüntüler onu yok sayar; bir bileşenle aynı adı taşıyan alan E0009 olur.

<!-- en: 6a7068fd9d -->
#### Örüntü eklenmiş record'lar (`from re"..."`)

Bir record, bileşen listesinin hemen ardına (varsa `conforms` üst tiplerinden önce) bir düzenli ifade sabiti eklenerek kendi biçiminden tipli bir ayrıştırıcı türetebilir. `from` esnek bir anahtar sözcüktür; yalnızca hemen ardından düzenli ifade sabiti geldiğinde tanınır, bu yüzden sıradan bir tanımlayıcı olarak kullanılabilir:

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"
```

İki statik metot üretilir:

- `Access::parse(s: String): Access?`: dizenin tamamında **çapalı** eşleme yapar. Her yakalama grubu, bileşeninin bildirilen tipine dönüştürülür; başarılı olursa record döndürülür. Eşleşme yoksa **veya** bir dönüştürme başarısız olursa (örneğin sayı olmayan bir `status`) `null` döndürür; bu, akıllı dönüştürmelerle ve Elvis işleciyle birlikte kullanılabilir.
- `Access::parseAll(text: String): List[Access]`: `text` metnini satırlara böler, her birini ayrıştırır, `null` olanları atar ve eşleşmeleri döndürür.

Desteklenen bileşen tipleri; `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte` skaler tipleri, bir enum, bir `java.time` değeri, `BigDecimal`, `BigInteger`, `UUID`, `URI` ve bunların `T?` biçimidir. Yakalama gruplarının sayısı bileşen sayısına eşit olmalı ve düzenli ifade geçerli olmalıdır. İkisi de derleme zamanında denetlenir (sayı uyuşmazlığı **E0060**, bozuk düzenli ifade **E0059**); desteklenmeyen bir bileşen tipi ise **E0061** olur.

<!-- en: ec0302bea4 -->
#### `shape`: bir record için adlandırılmış sınır

Bir record'un süslü parantezli gövdesine yazılan `shape name = re"..."` yan tümcesi, `Shape[R]` döndüren statik bir metot üretir. Bu, metin ile record arasında birinci sınıf ve iki yönlü olabilen bir karşılıktır. `shape` esnek bir anahtar sözcüktür; yalnızca bu konumda tanınır, bu yüzden sıradan bir tanımlayıcı olarak kullanılabilir.

```onion
record Access(time: String, method: String, path: String, status: Int) {
  shape v1 = re"(\S+) (\w+) (\S+) (\d+)"
  shape v2 = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
}

val rows = Access::v1().eachLine(logText)
```

Bir shape, örüntü yerine biçim adı verildiğinde, bir satır yerine yapılandırılmış bir belgeyi de okuyabilir:

```onion
record Person(name: String, age: Int) {
  shape doc = json
  shape cfg = yaml
}
```

Burada bileşen adları belgenin anahtarlarıdır. Eksik bir anahtar ve yanlış tipte bir değer kusurdur; bozuk bir belge, başarısız olduğu satırı bildirir. Bilinmeyen bir biçim adı **E0076** olur.

Bir `json`, `yaml` veya `toml` shape'inin bileşenleri skalerlerin ötesine geçebilir: bir enum, bir `java.time` değeri, `BigDecimal`, `BigInteger`, `UUID` veya `URI`; kendi böyle bir shape'ini bildiren bir record veya `case` enum'u (ilk json shape'iyle, yoksa ilk yaml veya toml shape'iyle okunur); bunların `List[T]` ve `Map[String, T]` biçimleri; ve bunlardan herhangi birinin `T?` biçimi, yani anahtar bulunmayabilir veya `null` olabilir. Bulunmayan bir anahtar, varsa bileşenin varsayılanını alır; `config` için de böyledir. Bir yapının içindeki kusur yolunu taşır (`actions[2].owner`) ve `jsonSchema()`, bir `json` shape'inin okuduğu belgeleri JSON Schema olarak tanımlar. Bir `config` veya regex shape'inde listeler, map'ler ve iç içe record'lar yoktur (**E0061**, yan tümceyi belirtir).

Bir record, herhangi biçimlerde **birden çok** shape taşıyabilir. Bir regex shape'i için bileşen tipleri, grup sayısı (**E0060**) ve düzenli ifade (**E0059**), `from` için olduğu gibi denetlenir.

Bir shape'in verip `from` yan tümcesinin vermediği şeyler:

- **Başarısızlık, konumu olan bir değerdir.** `parse`, `Outcome[R]` döndürür ve her kusur nereden geldiğini söyler. Metnin tamamı eşleşmediğinde kusurun `path` değeri boştur. `from` için üretilen `parse` ise her başarısızlıkta `null` döndürür.
- **Bütün hatalı alanlar bir arada.** `"abc,def"` metnini iki `Int` olarak okumak iki kusur bildirir.
- **Kaybolan satır yoktur.** `eachLine` her satır için bir `Outcome` döndürür. `Outcome::values` okunan satırları, `Outcome::defects` ise başarısız satırları numaralarıyla verir. `parseAll` o satırları atar.
- **Yazdırıp yazdıramayacağını söyler.** Örüntünün tek bir yazılışı yoksa, örneğin ayırıcı `\s+` ise, `canPrint()` `false` olur.

Shape her çağrıda yeniden oluşturulur; çok sayıda girdi okurken onu bir `val` değerine bağlayın. `onion.Shapes::regex`, sizin bildirmediğiniz bir tip üzerindeki shape için aynı yapının sıradan API hâlidir.

<!-- en: be44eff58f -->
#### `derive!`: record serileştirmesini türetme

Bir record'un bileşen listesinden sonra yazılan `derive!(Format, ...)`, serileştirme metotlarını derleyiciye yazdırır. `from re"..."` yan tümcesinden sonra, `conforms` öncesinde gelir.

```onion
record User(name: String, age: Int) derive!(Json)
record Config(host: String, port: Int, debug: Boolean) derive!(Json, Yaml)
record Point(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json, Yaml)
  conforms Printable
```

Desteklenen işaretler **`Json`** ve **`Yaml`**; tanınmayan bir işaret **E0063** olur. Derleyici her işaret için record üzerinde iki statik metot üretir:

| İşaret | Üretilen metot | Üretilen metot |
|--------|-------------------|-------------------|
| `Json` | `R::fromJson(s: String): R?` | `R::toJson(v: R): String` |
| `Yaml` | `R::fromYaml(s: String): R?` | `R::toYaml(v: R): String` |

Türetilen metotlar statiktir. Değer üzerindeki `v.toJson()` çağrısı `R::toJson(v)` metodunu çalıştırır; `toYaml` ve `toMap` için de böyledir. O adı taşıyan bir metot, bileşen veya uzantı önce gelir. `record P(toJson: Int, n: Int) derive!(Json)` içinde `p.toJson()` bileşenin erişim metodudur, `P::toJson(p)` ise serileştiricidir.

`Json` ayrıca `R::fromJsonList(s: String): List[R]`, `Yaml` ise `R::fromYamlList(s: String): List[R]` verir. İkisi de en üst düzeydeki bir listeyi okur. Uymayan bir öğe atlanır. Bozuk metin veya en üst düzeyin liste olmaması boş liste verir.

- `fromJson` ve `fromYaml`, metin ayrıştırılamadığında veya bir değer dönüştürülemediğinde `null` döndürür. Asla istisna fırlatmazlar.
- NaN veya sonsuz bir bileşen için `toYaml`, YAML onu geri okuyamadığından `IllegalArgumentException` fırlatır. `toJson` oraya `null` yazar ve sonucun `fromJson` ile okunması `null` döndürür.
- Sonlu değerlerde gidiş dönüş aynı değeri verir: `fromJson(toJson(v)) == v`.

Desteklenen bileşen tipleri; `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte` skaler tipleri, bir enum, bir `java.time` değeri, `BigDecimal`, `BigInteger`, `UUID`, `URI` ve bunların `T?` biçimidir. Tarih veya enum dize olarak, `BigDecimal` ise bütün basamaklarıyla sayı olarak yazılır. Başka tipte bir bileşen **E0062** olur. `derive!`, aynı record üzerinde `from re"..."` ile birlikte bulunabilir; iki özellik birbirinden bağımsızdır.

<!-- en: 2869c2b6ee -->
#### Sözleşme yüklemleri: derleme zamanında belirtim denetimleri

`Boolean` döndüren ve `ensures result` belirten bir `static def`, bir **sözleşme yüklemidir**. Derleyici onu derleme sırasında çalıştırır (tip denetiminden sonra, varsayılan `--contracts check` ile). Başarısız bir yüklem çalışma zamanı hatası değil, **derleme hatasıdır**. En üst düzeyde aynı yüklem düz bir `def` olur.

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

**Parametresiz**: somut bir doğrulama. Derleyici onu değerlendirir ve `true` olmasını ister. `false` olursa veya istisna fırlatırsa derleme **E0113** ile başarısız olur.

**Parametreli**: bir özellik. Derleyici her parametre için örnek değerler (sınır değerleri, negatifler ve rastgele durumlar) üretir ve yüklemi bunlarla çalıştırır. Herhangi bir örnek onu yanlışlarsa derleme **E0113** ile başarısız olur; raporda karşı örnek ve onu yeniden üreten `--contract-seed` / `--contract-samples` bulunur. Parametreler `derive!` ile desteklenen skaler tiplerden (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`) veya record tipinin kendisinden olabilir. Örneklenemeyen bir parametre tipi de E0113 olur, asla sessizce atlanmaz.

Bir yüklemi yalnızca `ensures result` ifadesinin kendisi işaretler. `ensures result == (x > 0)` gibi başka bir son koşulu olan `Boolean` fonksiyon, fonksiyonu betimler ve çalıştırılmaz.

Blok gövde `return` ile biter; ifade gövdesi `= expr` kullanır:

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

Özellik her derlemede denetlenir. Örüntüde gidiş dönüşü bozan bir değişiklik derlemeyi başarısız kılar.

<!-- en: 2eca2ac649 -->
### Enum'lar

```onion
enum Color { RED, GREEN, BLUE }

enum Planet(mass: Double) {
  MERCURY(3.3e23),
  EARTH(5.97e24)
public:
  def heavierThan(other: Planet): Boolean = this.mass() > other.mass()
}
```

Enum'lar JVM enum'larına derlenir: `name()`, `ordinal()`, `values()`, `valueOf(String)` çalışır. Record tarzı parametreler, erişim metotları olan final alanlar olur. Sabit listesinden sonraki üyeler metot ve alan bildirir; ilk erişim bölümünden öncekiler özeldir. `static val`, sabitlerden sonra ilklendirilir; enum'un kendi tipinde olan (`static val first: Color = Color::RED`) bir sabit değildir: `values()` ve `match` onu dışarıda bırakır. Bir parametre varsayılan bildirebilir (`enum Level(code: Int, tag: String = "")`); argümanı yazmayan bir sabit, record'daki gibi onu alır (`LOW(1)`). Argümanlar `new R(...)` içindeki gibi adlandırılabilir: `HIGH(9, tag = "!")`. `case _` yoksa, bir enum üzerindeki `match` bütünlük bakımından denetlenir.

<!-- en: 58a5e1f5c5 -->
#### Cebirsel veri tipleri (`case` durumları)

Durumlar `case` anahtar sözcüğünü kullandığında her durum kendi alanlarını bildirir; böylece bir `enum`, homojen bir `java.lang.Enum` yerine çarpımların toplamı (Scala 3 tarzı bir ADT) olur:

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

`case` tarzı bir enum, durum başına bir `record` içeren bir `sealed interface` yapısına açılır (enum gövdesinin metotları arayüzün varsayılan metotları olur); böylece bütünlük denetimi (`E0042`) ve `match` örüntü eşlemesi geçerlidir. Veri taşıyan durumların erişim metotlu, tipli alanları vardır; tekil bir durum (`case Origin`), `new Origin()` ile kullanılan alansız bir record'dur. `Shape.Circle`, `Circle` ile aynı record'u adlandırır. Böyle bir enum `java.lang.Enum` değil, mühürlü bir hiyerarşidir; bu yüzden `values()`/`valueOf()`/`ordinal()` yoktur. Enum düzeyindeki ortak parametreleri `case` durumlarıyla karıştırmak derleme hatasıdır (E0098); gövdesindeki bir alan veya `def this` de öyledir (E0121).

Böyle bir enum, ilk durumundan önce bir JSON shape'i bildirebilir. `type` anahtarı durumun adını tutar, durumun alanları ise onun yanında yer alır:

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Closed
}

Event::doc().print(new Renamed("Plan"))      // {"type":"Renamed","title":"Plan"}
Event::doc().parse("{\"type\":\"Closed\"}")    // Ok(value=Closed())
```

- Her durum, `json` shape'i olan bir record'un kurallarına uyar ve o shape'i de alır.
- Bir record'un `json` shape'i bu enum'u, onun bir listesini veya `Event?` içerebilir.
- Enum'a gövdesinin dışından katılan bir record (`conforms Event`) shape'te değildir: onun için `printable` `false` olur ve `print` istisna fırlatır.
- Başka biçimler, genel enum'lar, durumu olmayan enum'lar ve `type` adlı bir alan **E0122** olur.

<!-- en: 0506654ac7 -->
### Uzantılar

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}
```

Bir blok, anahtar sözcükten sonra tip parametreleri bildirebilir; bunlar alıcı tipinde ve her metotta geçerlidir ve çağrıda alıcıdan çıkarılır:

```onion
extension[T extends Comparable[T]] List[T] {
  def biggest(): T { ... }
}
```

Birlikte derlenen dosyalar birbirinin uzantılarını görür. Derlenmiş bir kütüphanenin uzantıları, modülünü jokerle içe aktaran veya aynı modüle ait olan bir dosyaya ulaşır:

```onion
import { geo.text.* }        // every extension of module geo.text
println("a".shout())
```

- `import { geo.text.Point }` yalnızca sınıfı getirir.
- Modülü olmayan dosyalar, modülü olmayan sınıf dosyalarının uzantılarını görür. Böylece bir projenin testleri `src/` içindekileri görür.
- Kendi uzantınız, alıcısı ve parametreleri aynı olan bir kütüphane uzantısının yerini alır.
- Aynı uzantıya sahip iki kütüphane çağrıyı belirsiz kılar (E0006).

<!-- en: 36a46c4ddb -->
### Söz Dizimi Tanımları

Bir dosyanın en üst düzeyindeki `syntax(name)` bir makro tanımlar. Örüntüsü her parçaya bir söz dizimi tipi verir ve bir kullanım, açılmadan önce buna göre denetlenir. Kurallar [Makrolar](../guide/macros.md) sayfasındadır.

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = { ... }
```

- Başka bir dosya onu, `import { ... }` bölümünden sonra `import syntax { timing.seconds }` veya `import syntax { timing.* }` ile getirir. Tanımlandığı dosyada veya içe aktarılmadan kullanılması E0124 olur.
- Örüntüye uymayan bir kullanım E0123, tanımın kendi iletisi varsa E0127 olur.
- `import syntax`, modülü derlenen dosyalar arasında, içe aktaran dosyanın yanında veya sınıf yolunda bulur.
- `x match { case k: Literal[Int] if k.value < 0 => ...; case _ => ... }` biçimindeki bir şablon dalını derleme sırasında seçer. `x.text`, bir argümanın kaynak metnidir.
- Çalışması mümkün olmayan bir tanım E0126 olur. Yanlış veya belirsiz bir içe aktarma E0125 olur.

<!-- en: 37387f7b6e -->
### Tip Takma Adları

```onion
type Names = List[String]
type Table[K, V] = Map[K, List[V]]
```

Takma adlar derlemeden sonra da çalışır. `import { geo.* }`, `geo` modülünündekileri getirir; `import { geo.Names }` veya `import { geo.Names as N }` ise birini getirir.

<!-- en: 4d1da67d22 -->
### Bir Kütüphanenin Üst Düzey Fonksiyonları ve Değerleri

`import { geo.* }`, `geo` modülünün üst düzey fonksiyonlarını ve değerlerini de getirir. Aynı modülün bir dosyası içe aktarma gerektirmez. Bu dosyanın adları, statik içe aktarmalar ve birlikte derlenen dosyalar bir kütüphaneninkilerden önce gelir. `internal def` yalnızca kendi modülünde görünür.

<!-- en: afb7f8ab93 -->
### Devretme

```onion
class MyClass conforms Interface {
  forward val member: Interface
  ...
}
```

`forward`, arayüzün metotlarını otomatik olarak üyeye devreder.

<!-- en: 8e2e58b817 -->
## Deyimler ve İfadeler

Denetim akışı biçimleri ifadedir: blokların değeri son ifadeleridir, `if`/`match`/`try` değer üretir, döngülerin değeri `void` olur ve `return`/`throw`/`break`/`continue` alt tiptedir (bottom).

<!-- en: c2177e8939 -->
### Koşullar

```onion
if cond { ... } else if cond2 { ... } else { ... }
val label = if ok { "yes" } else { "no" }
```

Parantez içindeki bir koşulda atamaya izin verilir: `while (line = reader.readLine()) != null { ... }`.

<!-- en: 7dd6f0297f -->
### Döngüler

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
### Match (Örüntü Eşleme)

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

- `match` değerden sonra gelir: `value match { ... }`. Bütün işleçlerden daha gevşek bağlanır; bu yüzden `a + b match { ... }`, `a + b` üzerinde eşleme yapar.
- `|` seçenekleri ayırır. Bir seçenek ad bağlayamaz (E0100). Tek bir koruma hepsine uygulanır. Kendisi `|` kullanan bir değeri parantez içine alın: `case (A | B) =>`.
- Küçük harfle başlayan bir ad değeri bağlar. Büyük harfle başlayan veya ters tırnak içindeki bir ad (`` case `limit` => ``) onunla karşılaştırılır. Bir enum üzerindeki match içinde bir sabitin adı her zaman o sabittir.
- Bir durumun gövdesi sonraki `case` satırına kadar sürer; bir sonrakine geçilmez.
- `match` yalnızca bu konumda anahtar sözcüktür; bu yüzden bir metodun veya değişkenin adı `match` olabilir.

`sealed` arayüzler ve enum'lar üzerindeki match'ler, `case _` yoksa bütünlük bakımından denetlenir (E0042); bütün durumları kapsayan match'ler ifade olarak kullanılabilir.

Düzenli ifade örüntüleri bir `String` değerini **çapalı** bir düzenli ifade sabitiyle eşler (değerin tamamı eşleşmelidir) ve yakalama gruplarını `String` yerel değişkenleri olarak bağlar; korumalar bağlanan grupları kullanabilir. Örüntü bir sabit olduğu için derleme zamanında doğrulanır: bozuk bir düzenli ifade E0059, yakalama grubu ile bağlama sayısının uyuşmaması E0060 olur.

<!-- en: f67298ebfe -->
### İstisnalar

```onion
try { ... }
catch e: IllegalArgumentException | IllegalStateException { ... }  // multi-catch
catch e: Exception { ... }
finally { ... }

try (val r = open(); val w = openOther()) { ... }   // try-with-resources
throw new IllegalStateException("message")
```

Kaynaklar, bildirimin tersi sırayla otomatik olarak kapanır.

<!-- en: 0296fc406f -->
### Lambda'lar ve Fonksiyon Değerleri

```onion
val f: Int -> Int = x -> x * 2          // bare param, expression body
val g = (a: Int, b: Int) -> a + b
list.map { x -> x * 2 }                 // trailing lambda
Future::async { compute() }             // no parameters: no arrow needed
val r: Runnable = () -> println("hi")   // SAM conversion
```

<!-- en: 283770eb67 -->
### Do Gösterimi

```onion
do[Option] { a <- getA(); b <- getB(); yield a + b }
do[Future] { x <- fetch(); yield x.size() }
do[List]   { x <- [1, 2]; y <- ["a", "b"]; yield x + y }   // comprehension
```

`x <- e; rest`, `e.bind((x) -> rest)` biçimine açılır; ardından doğrudan son `yield e2` gelen bir bağlama `e.map((x) -> e2)` olur. `bind`/`map` metotları (örnek veya uzantı) olan her tip kullanılabilir: `Option`, `Result`, `Future`, `List` (liste kavrama) ve kullanıcı tipleri. Betiğin en üst düzeyinde de çalışır.

<!-- en: 6ba7d2ba8f -->
### Önekli Sabitler

```onion
val p    = re"\d+-\d+"                        // compiled Pattern (RAW: no \\ escaping)
val text = file"notes.txt".text()             // FileResource: text/lines/csv/csvRows/json/yaml/toml/xml/write/append
val rows = file"data.csv".csvRows()           // List of Map (header -> value), RFC 4180
val body = http"https://api.example.com".get() // HttpResource: get/getJson/post/postJson/put/delete
```

`prefix"raw"`, **herhangi bir tanımlayıcı** için `prefix("raw")` çağrısı demektir. `re`, `file`, `http` ve `duration`, varsayılan olarak içe aktarılan `onion.Resources` sınıfının fonksiyonlarıdır. Kendi önekinizi yapmak için bir fonksiyon tanımlayın: `sql"SELECT ..."`, `sql("SELECT ...")` çağrısını yapar. Sabit olmayan bir değer için fonksiyonu çağırın: `file(path)`.

- Gövde hamdır: ters bölü kendisini gösterir. `\"` bir tırnaktır ve ters bölüsünü korur.
- Önek ile tırnak arasında boşluk bulunamaz.
- Bir anahtar sözcük asla önek değildir: `return"x"`, `return "x"` demektir.
- Tanımsız bir önek, bilinen "metot bulunamadı" hatasıdır.

<!-- en: 398cc22331 -->
#### Bir kaynağı shape ile okuma

`file"…"` için sabit okuma metotları vardır: `text`, `lines`, `json`, `yaml`, `toml`, `xml`, `csv` ve `csvRows`. `http"…"` için `get`, `getJson`, `post`, `postJson`, `put` ve `delete` vardır. Bir kaynağı kendi tipiniz olarak okumak için `read` metoduna bir shape verin:

```onion
record Pt(x: Int, y: Int) {
  shape doc = json
  shape line = re"(-?\d+),(-?\d+)"
}

val one  = file"point.json".read(Pt::doc())        // Outcome[Pt]
val many = file"points.txt".eachLine(Pt::line())   // List[Outcome[Pt]]
val api  = http"https://example.com/p".read(Pt::doc())
```

Her kusur dosyayı veya URL'yi belirtir. Okunamayan bir dosya veya başarısız bir istek de istisna değil, kusurdur.

<!-- en: 7887b6d6d7 -->
### Boru Hattı İşleci

```onion
5 |> double               // double(5)
5 |> add(3)               // add(5, 3) — first-argument injection
xs.map { x -> x * 2 }
  |> println              // a newline before |> continues the pipeline
```

`e |> f(args...)`, `e` değerini ilk argüman olarak yerleştirir; sağ taraf yalın bir fonksiyon adı, nitelenmemiş bir çağrı veya metot/statik çağrı olabilir. Önceliği atama ile `||` arasındadır.

<!-- en: 7854909652 -->
### İşleçler

Öncelik (en yüksekten başlayarak):

1. Üye erişimi / statik erişim / indeksleme: `.` `?.` `::` `[]` `?[]`
2. Sonek: `++` `--` `!!` / dönüştürme `as`
3. Tekli: `!` `-` `+` `~`
4. Çarpımsal: `*` `/` `%`
5. Toplamsal: `+` `-`
6. Kaydırma: `<<` `>>` `>>>` (koleksiyonlarda `<<` ekler)
7. Aralık: `..` `..<`
8. İlişkisel: `<` `>` `<=` `>=` `is` `in` `!in`
9. Eşitlik: `==` `!=` (değer), `===` `!==` (başvuru)
10. Bit düzeyinde VE: `&`
11. Bit düzeyinde ÖZEL VEYA: `^`
12. Bit düzeyinde VEYA: `|`
13. Mantıksal VE: `&&`
14. Mantıksal VEYA / Elvis: `||` `?:` (aynı düzey, soldan sağa)
15. Atama: `=` ve bileşik `+=` `-=` `*=` `/=` `%=` `&=` `|=` `^=` `<<=` `>>=` `>>>=`

Her satır altındakinden daha sıkı bağlanır: `6 | 1 & 2`, `(6 | 1) & 2` değil, `6 | (1 & 2)` demektir; `a || b && c` ise `(a || b) && c` değil, `a || (b && c)` demektir.

Nesnelerde `==` değer eşitliğidir (`equals`) ve `null` yalnızca `null` değerine eşittir; `===` başvuruları karşılaştırır. İki sayı, tipleri ne olursa olsun değere göre karşılaştırılır; biri null olabildiğinde de böyledir: `1L` tutan bir `Long?`, `1` değerine eşittir. Null olamayan bir `Comparable` (String, BigDecimal, LocalDate, `Comparable` arayüzüne uyan bir sınıf) üzerinde `<` `<=` `>` `>=`, `a.compareTo(b) < 0` vb. demektir. `x in xs`, `xs.contains(x)` demektir; `x !in xs` ise `!xs.contains(x)` demektir. Bir map'te `contains` anahtar arar. İşlenenlerden biri `String` olduğunda `+` dizeleri birleştirir.

<!-- en: 1fd3a8c68a -->
## İçe Aktarmalar ve Modüller

```onion
module my.pkg

import {
  java.util.*
  java.lang.Long as JLong;
}
```

`onion.*`, `java.lang.*`, `java.io.*`, `java.util.*` varsayılan olarak içe aktarılır. Bilinmeyen bir sınıfı tek sınıf olarak içe aktarmak derleme hatasıdır.

Birden çok içe aktarma aynı yalın adı sunduğunda, bunların ilki geçerlidir:

1. tek sınıflık bir içe aktarmanın sınıfı (`import { geo.Server }`)
2. dosyanın kendi modülünün veya jokerle içe aktarılan bir modülün Onion sınıfı (`import { geo.* }`)
3. varsayılan bir içe aktarma, önce `onion.*`
4. jokerli başka herhangi bir içe aktarma

Böylece `import { geo.* }` sonrasında `Server`, `geo.Server` olur. Bir Java paketi varsayılan bir içe aktarmayı gizlemez: `import { java.nio.file.* }` sonrasında `Files` yine `onion.Files` olur. Ötekini kullanmak için `java.nio.file.Files as JFiles` içe aktarın.

<!-- en: 28b757ac7b -->
## Giriş Noktaları

`onion`/`runScript` için giriş noktası sırasıyla şudur: `main` metodu olan açık bir sınıf; en üstteki sınıfın `main` metodu; yoksa ilk üst düzey deyim. Üst düzey deyimler, `def` fonksiyonları ve `val`/ `var` bildirimleri örtük betikler oluşturur; `args: String[]` kullanılabilir.

<!-- en: 884d62f8fd -->
### Otomatik CLI

Parametreleri CLI'dan dönüştürülebilen tiplerde (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte` veya aynı modülün, sabit adıyla okunan bir enum'u) olan üst düzey bir `main`, komut satırından ayrıştırılan argümanlarla otomatik olarak çağrılır:

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void { ... }
// $ onion greet.on world --count 5 --loud
```

- Varsayılanı olmayan bir parametre konumsaldır. Varsayılanı olan bir `--name` bayrağı, `Boolean` olan ise bir anahtar olur.
- camelCase bir ad kebab-case olarak da çalışır: `makeSample`, hem `--make-sample` hem `--makeSample` ile verilebilir. `parseURL` ve `parseUrl` gibi aynı bayrağı veren iki parametre **E0093** olur.
- Değerler bildirilen tiplere dönüştürülür. Varsayılan, bayrak verilmediğinde hesaplanır. Bir hata kullanım satırını yazdırır.
- `main` bir `Int` döndürürse çıkış kodu o olur. `onion run` ve paketlenmiş bir jar, sıfırdan farklı her değer için `1` ile çıkar.
- `onion` komut satırında betik dosyasından sonra gelen her şey betiğe gider.

İki biçim daha dizi alır:

```onion
def main(args: String[]): void { ... }              // raw argv, unparsed
def main(cmd: String, files: String[]): void { ... } // scalar prefix + rest collector
```

- Tek bir `String[]`, komut satırını olduğu gibi alır.
- Sondaki bir `String[]`, zorunlu olanlardan sonraki bütün argümanları toplar.
- İkisi de `List[String]` olarak yazılabilir; o zaman bir liste olur.
- Böyle bir `String[]` parametresinin başka bir yerde veya varsayılanla bulunması **E0095** olur.

Dönüştürülebilen herhangi bir tipin `List[T]` listesi, hem `main` hem `tool` içinde seçeneklerin yanında da durabilir:

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void { ... }
// $ onion index.on a.md b.md --tags x --tags y
```

- Varsayılanı yoksa kalan bütün konumsal argümanları alır; hiç argüman kalmamış da olabilir. Varsayılanı olmayan son parametre olmalıdır, yoksa **E0095** (`main`) veya **E0081** (`tool`) olur.
- Varsayılanı varsa yinelenebilen bir seçenektir. Verilen değerler varsayılanın yerini alır.

<!-- en: 5a3be1b8df -->
## Sınıf Dosyaları

<!-- en: b146e05378 -->
### Parametre Adları ve Varsayılanlar

Derlenmiş bir sınıf, parametrelerinin adlarını ve varsayılanlarını korur. Ona yapılan bir çağrı, argümanlarını adlandırabilir ve varsayılanı olanları yazmayabilir:

```onion
// geo.on, compiled first
record Endpoint(host: String, port: Int = 8080)
```

```onion
// use.on, run with the class files of geo.on
println(new Endpoint("a"))                  // Endpoint(host=a, port=8080)
println(new Endpoint("a").copy(port = 9))   // Endpoint(host=a, port=9)
```

Varsayılanı kütüphane hesaplar. Değiştirilen bir varsayılan, onu kullanan program yeniden derlenmeden geçerli olur.

<!-- en: 16d3742361 -->
### OnionSignature Özniteliği

Derlenmiş bir sınıf, null olabilen tiplerini korur. Dönüş tipindeki, parametredeki, alandaki veya tip argümanındaki `T?`, başka bir derleme sınıf dosyasını okuduğunda yine `T?` olur.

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

Bir JVM tanımlayıcısı ve JVM'nin `Signature` özniteliği `T?` diyemez. Bu yüzden derleyici `OnionSignature` adlı bir sınıf dosyası özniteliği yazar:

- **Nerede:** bir metotta, kurucuda veya alanda.
- **Ne zaman:** yalnızca üyenin tipinde `?` geçtiğinde. Diğer üyeler öznitelik almaz.
- **İçerik:** özniteliğin tamamını dolduran, UTF-8 biçiminde imza metni. Sabit havuzu indeksi içermez.

Metin; bir sürüm, bir iki nokta, ardından üyenin tipidir:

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

| Metin | Anlamı |
|------|---------|
| bir tipten önceki `?` | null olabilir (`T?`) |
| `Z B S C I J F D` | `Boolean Byte Short Char Int Long Float Double` |
| `V`, `N` | `void`, `Nothing` |
| `Lpkg/Outer$Inner;` | bir sınıf, JVM iç adıyla |
| bir sınıf adından sonraki `<...>` | tip argümanları |
| `TName;` | bir tip değişkeni; önündeki `!`, null olamayacak biçimde daraltıldığını gösterir |
| `[` | bir dizi boyutu |
| `*`, `+T`, `-T` | `?`, `? extends T`, `? super T` jokerleri |

`?`, `!` ve `N` dışında bu, bir JVM imzasının dil bilgisidir. `?I`, `Int?` demektir.

| Bildirim | Öznitelik metni |
|-------------|----------------|
| `def maybe(s: String): String?` | `1:(Ljava/lang/String;)?Ljava/lang/String;` |
| `def f(xs: List[String?], n: Int): Map[String, T?]?` | `1:(Ljava/util/List<?Ljava/lang/String;>;I)?Ljava/util/Map<Ljava/lang/String;?TT;>;` |
| `var note: String?` | `1:?Ljava/lang/String;` |

Sürüm `1` değeridir. Eski bir okuyucunun anlayamayacağı bir değişiklik yeni bir numara alır.

**Geri dönüş kuralı.** Öznitelik, üyenin tiplerini yalnızca şunların hepsi sağlandığında verir:

1. metin ayrıştırılabiliyor ve sürümü biliniyor;
2. içindeki her sınıf ve tip değişkeni çözümleniyor;
3. silinmiş hâli üyenin tanımlayıcısına eşit.

Aksi hâlde üye, tıpkı bir Java sınıfı gibi tanımlayıcısından ve `Signature` özniteliğinden okunur. Bozuk bir öznitelik bir derlemeyi asla başarısız kılmaz.

Eski bir Onion derleyicisinin ürettiği sınıf dosyasında bu öznitelik yoktur. Null olabilen parametreleri yine o derleyicinin yazdığı `onion.internal.Nullable` parametre annotation'ından okunur.

<!-- en: 7713322f88 -->
## Uyarılar

`--warn off|on|error` düzeyi belirler; `--Wno codes` belirli uyarıları bastırır. Önemlileri: W0006 kullanılmayan parametre, W0012 null olamayan bir tipe giden null sabiti.

<!-- en: 38ff31d105 -->
## Şu Anki Sınırlamalar

1. Genel tipler silinir: çalışma zamanında tip bilgisi yoktur. Tip argümanları değişmezdir (invariant); varyansın yerini jokerler tutar
2. Kuyruk çağrısı eniyilemesi doğrudan ve karşılıklı özyinelemeyi kapsar; genel CPS'yi kapsamaz
3. Bazı tanılamalar hâlâ boru hattında olması gerekenden geç bildirilir

Derleyici, çökmeme ve yanlış derlememe ölçütünü bir mutasyon fuzzer'ı, çökmeleri yeniden üreten bir örnek derlemi ve kod üretimi doğruluk testleriyle korur. Yine de bir çökme veya yanlış derlemeyle karşılaşırsanız lütfen onu yeniden üreten en küçük örneği bildirin.

<!-- en: d521277095 -->
## Dil Bilgisi Başvurusu

`docs/grammar.txt` dil bilgisinin ana hatlarını verir. Ayrıştırıcı `src/main/onion-late/onion/compiler/parser/OnionFastParser.on` dosyasıdır.

<!-- en: 56746b62df -->
## Sonraki Adımlar

- [Standart Kütüphane](stdlib.md) - Yerleşik fonksiyonlar ve sınıflar
- [Derleyici Mimarisi](compiler-architecture.md) - Derleyicinin çalışma biçimi
- [Örnekler](../examples/overview.md) - Kod örnekleri
