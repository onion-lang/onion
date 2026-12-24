<!-- en: fa95b38a87 -->
# Shape'ler

Bir **shape**, metin ile tipli bir değerin birbirine nasıl karşılık geldiğini tanımlar. Onu bir kez bildirirsiniz; ayrıştırma, yazdırma ve hata bildirimi hep bu tek tanımdan gelir.

<!-- en: 18daa864af -->
## `from re"…"` mi, `shape` mi? {#from-re-or-shape}

İkisi de bir düzenli ifadeden record için ayrıştırıcı türetir. Fark, başarısızlıkta size ne verdikleridir.

| İhtiyacınız | Yazın |
|---|---|
| bir değer veya `null`; bozuk satırları atlamak | `record R(...) from re"…"` → `R::parse`, `R::parseAll` |
| bir satırın neden başarısız olduğu veya `print` ile geri yazmak | `record R(...) { shape name = re"…" }` → `R::name()` |
| bir record için birden çok biçim | birden çok `shape` bölümü (`from` yanlarında durabilir) |

Kısaca: yalnızca eşleşmeler önemliyse `from`, geri kalanı da önemliyse `shape`.

<!-- en: a750fa35e5 -->
## `derive!(Json, Yaml)` mi, `shape doc = json` mu? {#derive-or-json-shape}

İkisi de bir record'u JSON'a ve geri dönüştürür. Fark, neleri kapsadıkları ve başarısızlıkta size ne verdikleridir.

|  | `derive!(Json, Yaml)` | `shape doc = json` |
|---|---|---|
| Bileşenler | skalerler, tarihler, enum'lar, `T?` | skalerler, tarihler, enum'lar, `T?`, `List`, `Map`, iç içe record'lar |
| Başarısızlık | `null` | her kusuru ve yolunu içeren `Outcome` |
| Biçimler | JSON ve YAML | JSON; ayrıca `= yaml`, `= toml` |
| Çağrı | `u.toJson()`, `User::fromJson(s)` | `Doc::doc().print(d)`, `Doc::doc().parse(s)` |
| Ekler | `toMap` / `fromMap` | `jsonSchema()`, yasalar |

- **`derive!(Json, Yaml)`:** düz bir record'unuz var, tek satırlık çağrıyı istiyorsunuz veya YAML gerekiyor.
- **`shape doc = json`:** record'da listeler veya iç içe record'lar var, girdinin *neden* başarısız olduğunu söylemeniz gerekiyor veya JSON Schema gerekiyor.

<!-- en: 8a2247b95e -->
## Çözdüğü sorun

Bir günlük satırını record'a okumak hep mümkündü:

```onion
record Access(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val rows = Access::parseAll(logText)
```

Bunu, beşi bozuk bin satır üzerinde çalıştırın; 995 satır alırsınız. Diğer beşi yok olur: sayılmaz, bildirilmez ve baştan beri yalnızca 995 satırı olan bir dosyadan ayırt edilemez. `Access::parse` bunlardan birinde `null` döndürür; erişim günlüğü girdisi bile olmayan bir satır için döndürdüğü de budur.

<!-- en: f7052a78f6 -->
## Shape bildirme

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}
```

`shape name = ...` sınıra bir ad verir; böylece bir record gerektiği kadarını taşıyabilir:

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
  shape tabbed = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
  shape doc    = json
}
```

`shape` esnek bir anahtar sözcüktür: sıradan bir tanımlayıcı olarak kullanılmaya devam eder.

<!-- en: fadba0313c -->
## Okuma

`parse` bir `Outcome` döndürür: bir değer veya değerin olmamasının **bütün** nedenleri.

```onion
val o = Access::common().parse(line)
if o.isOk() { println(o.get().path()) }
else        { println(o.describe()) }
```

Bir kusur, nereden geldiğini ve ne beklendiğini bilir:

```onion
Access::common().parse("10.0.0.1 GET")
// ip: ... no. The whole line did not match:
//   expected "match of /(\S+) (\w+) (\S+) (\d+)/", found "10.0.0.1 GET"

Access::common().parse("10.0.0.1 GET /x 99999999999")
//   status: expected Int, found 99999999999      <- a broken field, not a non-match
```

`from re"..."`'in ifade edemediği ayrım budur: ikisi için de `null` döndürür.

<!-- en: 01a9d23661 -->
## Çok satır okuma

```onion
val each = Access::common().eachLine(logText)

val rows    = Outcome::values(each)     // the 995 that read
val defects = Outcome::defects(each)    // the 5 that did not, with line numbers

foreach d: Defect in defects {
  println("line " + d.origin().line() + ": " + d.expected())
}
```

Kısmi bir sonucun anlamsız olduğu yerde bunun yerine `lines()` kullanın: ya hep ya hiçtir ve her bozuk satırın kusurunu birlikte bildirir.

<!-- en: 8c2aa9eb3d -->
## Yazma

Shape ayrıştırdığı gibi yazdırır da ve ikisi birbiriyle uyuşur:

```onion
val s = Access::common()
s.parse(s.print(row)).get() == row     // true
```

Her desen yazdırılamaz. Ayırıcı olarak `\s+`'nın tek bir yazımı yoktur (kaç boşluk?); bu yüzden böyle bir shape salt okunurdur ve bunu söyler:

```onion
record Pt(x: Int, y: Int) {
  shape loose = re"(-?\d+)\s+(-?\d+)"
}

Pt::loose().canPrint()     // false
```

Bu, sessizce var olmayan bir metot değil, sorabileceğiniz bir sorudur.

Bazı shape'ler yazdırabilir ama yazdırmanın gidiş dönüşü bozacağı belirli bir değeri yine de reddeder. `lines()` ve `sepBy(separator)`, öğelerin yazımlarını bir sınırlayıcıyla (satır sonu veya ayırıcı metin) birleştirir; böylece geri okurken gerçek bir sınır, öğenin kendi içeriğinden ayırt edilir. Bir öğenin yazımı o sınırlayıcıyı zaten içeriyorsa birleştirmek onu sessizce sahte bir fazladan öğeye bölerdi. İkisi de yanlış yazmak yerine, sorunlu öğenin indeksini belirterek `IllegalArgumentException` fırlatır:

```onion
val intList: Shape[List[Int]] = intShape.sepBy(",")
intList.print(evilInts)   // throws: element at index 1 contains the separator, ...
```

`shape name = config`, bir düzey yukarıda aynı korumaya sahiptir: `key = value` satırı satır sonuna kadar gider; bu yüzden metninde satır sonu olan bir değer de temsil edilemez. `print` ve `printLossless`, sahte bir girdi eklemek yerine sorunlu alanı belirterek istisna fırlatır.

<!-- en: a0f46e4061 -->
## Belgeler

Desen yerine bir biçim adı verirseniz, bileşen adlarının anahtar olduğu yapılandırılmış bir belge okunur:

```onion
record Person(name: String, age: Int) {
  shape doc = json
}

Person::doc().parse("{\"age\": 30}")
//   name: expected String, found absent
```

Desteklenen biçimler `json`, `yaml`, `toml` ve `config`'tir. Tanınmayan bir ad derleme hatasıdır (E0076).

<!-- en: d1e2b8041e -->
### Listeler, iç içe record'lar ve olmayan anahtarlar

`json`, `yaml` veya `toml` shape'i yalnızca skalerleri değil, yapıyı okur. Skaler tiplerin ötesinde bileşenleri şunlar olabilir:

- `S` skaler olmak üzere `List[S]`: o skalerin JSON dizisi
- kendi json, yaml veya toml shape'ini bildiren bir record olan `R`: iç içe nesne
- böyle bir record'un `List[R]`'si: nesne dizisi
- json shape'i bildiren, `case`'li bir enum: [birkaç nesneden biri](#one-of-several)
- `case`'siz bir enum: bir sabitin adı
- bir `java.time` değeri, `BigDecimal`, `BigInteger`, `UUID` veya `URI`: [aşağıya bakın](#dates-money-and-enums)
- bunlardan herhangi birinin `Map[String, T]`'si: her anahtarı kabul eden bir nesne
- bunlardan herhangi birinin `T?`'si: anahtar bulunmayabilir veya `null` olabilir; o zaman bileşen `null` olur

```onion
record Action(owner: String, task: String) {
  shape doc = json
}

record Summary(title: String, decisions: List[String], actions: List[Action], lead: Action?) {
  shape doc = json
public:
  static def nested(): Boolean
    ensures result
  {
    val v = new Summary("sync", ["ship"], [new Action("sato", "review")], null)
    return Summary::doc().parse(Summary::doc().print(v)).get() == v
  }
}
```

İç içe bir record, bildirim sırasındaki **ilk** json shape'iyle, json shape'i yoksa ilk yaml veya toml shape'iyle okunur. Record herhangi bir yerde bildirilebilir, hatta kendini içerebilir (`record Node(name: String, kids: List[Node])`).

Hatalar yine birikir ve her biri, oluştuğu yerin tam yolunu belirtir. Bozuk bir öğe diğerlerini asla gizlemez:

```onion
Summary::doc().parse("{\"title\": \"t\", \"decisions\": [\"a\", 3], \"actions\": [{\"owner\": \"o\"}, 5]}")
//   decisions[1]: expected String, found 3
//   actions[0].task: expected String, found absent
//   actions[1]: expected object, found 5
```

Bir `yaml` shape'i bir workflow veya compose dosyasını, bir `toml` shape'i `Cargo.toml`'u aynı şekilde okur ve kusur satırı belirtir:

```onion
record Step(name: String?, uses: String?, run: String?) { shape doc = yaml }
record Job(steps: List[Step]) { shape doc = yaml }

val job = Job::doc().parse(Files::readText("job.yaml"))
job.defects().forEach { d -> println(d) }
// <input>:4: steps[1].run: expected String, found 5
```

<!-- en: 65ae96a76b -->
### Tarihler, para ve enum'lar

Bunların kendi shape'ine ihtiyacı yoktur:

```onion
import {
  java.math.BigDecimal
  java.time.LocalDate
}

enum State { DRAFT, SENT, PAID }

record Invoice(number: String, due: LocalDate, state: State, amounts: Map[String, BigDecimal]) {
  shape doc = json
}

val text = """{"number": "A-1", "due": "2026-01-31", "state": "SENT", "amounts": {"JPY": 1200, "USD": 19.99}}"""
val invoice = Invoice::doc().parse(text).get()
println(invoice.due().plusDays(30L))       // 2026-03-02
println(invoice.amounts()["USD"])          // 19.99

Invoice::doc().parse(text.replace("SENT", "sent")).defects().forEach { d -> println(d) }
// <input>:1: state: expected "DRAFT" or "SENT" or "PAID", found "sent"
```

| Bileşen | Belgede |
|---|---|
| `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime`, `Instant` | ISO 8601 metni; TOML'da kendi tarih tipi |
| `Duration` | `1h30m`, `2d 4h`, `1.5s`, `250ms` veya `PT1H30M` gibi ISO 8601 metni. ISO 8601 olarak yazılır |
| `BigDecimal`, `BigInteger` | bir sayı, tüm basamaklarıyla okunur; içinde sayı olan bir metin de okunur |
| bir enum | sabitin adı, tam olarak |
| `UUID`, `URI` | metin |

<!-- en: 5c7ade45af -->
### Varsayılan değerler

`json`, `yaml`, `toml` veya `config` belgesinde anahtarı bulunmayan bileşen için varsayılanı kullanılır:

```onion
record Service(host: String, port: Int = 8080, note: String? = "none") {
  shape doc = json
}

println(Service::doc().parse("{\"host\": \"a\"}").get())
println(Service::doc().parse("{\"host\": \"a\", \"note\": null}").get())
// Service(host=a, port=8080, note=none)
// Service(host=a, port=8080, note=null)
```

- Bulunan bir anahtar her zamanki gibi okunur. Yanlış bir değer kusurdur ve varsayılana dönülmez.
- Açıkça yazılmış `null`, `T?` için korunur. Başka her bileşen için kusurdur.
- Varsayılan, önceki bir bileşeni okuyabilir: `record Span(from: Int, to: Int = from + 1)`.
- `print` her bileşeni yazar. Bir `config` shape'inin `parseLossless` ve `printLossless`'i, kullanılan bir varsayılan için satır eklemez. `config` shape'i, varsayılanı olan bir bileşen için `null` yazamaz ve `IllegalArgumentException` fırlatır.
- Düzenli ifade shape'i ve `derive!` varsayılanları kullanmaz.

<!-- en: c64a14effd -->
### Her biçim neyi okur

Listeleri, map'leri ve iç içe record'ları yalnızca `json`, `yaml` ve `toml` okur. Düzenli ifade veya `config` shape'i bileşen başına bir değer okur: bir skaler, tarih, enum, `BigDecimal` veya `UUID`:

```onion
import { java.time.Instant }

enum Level { INFO, WARN, ERROR }
record Line(at: Instant, level: Level, text: String) from re"(\S+) (\w+) (.*)"

val line = Line::parse("2026-12-24T10:00:00Z WARN disk is full")
println(line?.level())                                        // WARN
println(Line::parse("2026-12-24T10:00:00Z LOUD disk"))        // null: no such Level
```

Bir record'un tüm shape'leri aynı bileşenleri okuduğundan, bunları karıştıran bir record için de aynısı geçerlidir. E0061, bileşeni okuyamayan bölümü belirtir.

Düzenli ifade veya `config` shape'i de diğerleri gibi `T?` kabul eder: bulunmayan bir anahtar veya eşleşmeye katılmamış bir yakalama grubu, null olamayan eksik bir bileşenin aldığı null olmayan yer tutucu (`String` için `""`) yerine `null` olarak okunur. `derive!(Json, Yaml)` da `T?` kabul eder: eksik veya JSON null olan anahtar `null` okunur ve `null` bir bileşen, atlanmış bir anahtar değil, gerçek bir JSON/YAML `null`'ı olarak yazılır. Her iki durumda da bulunan ama yanlış tipteki bir anahtar tüm record'u başarısız kılar.

<!-- en: c74b8c01ce -->
### Birkaçından biri {#one-of-several}

`case`'li bir enum, birkaç türden biri olan bir nesneyi okur. Hangisi olduğunu `type` anahtarı söyler:

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Left(number: Int)
  case Closed
}

Event::doc().parse(text) match {
  case Outcome.Ok(Renamed(title)) => println("now " + title)
  case Outcome.Ok(event) => println("something else: " + event)
  case Outcome.Bad(defects) => foreach d in defects { println(d) }
}
```

| Değer | Metin |
|---|---|
| `new Renamed("Plan")` | `{"type":"Renamed","title":"Plan"}` |
| `new Closed()` | `{"type":"Closed"}` |

- Bölüm, ilk `case`'ten önce durur.
- Bilinmeyen veya bulunmayan bir `type`, durumları listeleyen ve `type` konumunda olan bir kusurdur.
- JSON Schema bir `anyOf`, TypeScript tipi ise bir birleşimdir.

<!-- en: d62ad7f053 -->
### Yapılandırılmış çıktı için JSON Schema

Bir json shape'i, okuduğu belgeleri JSON Schema olarak tanımlayabilir; bu, bir LLM'in yapılandırılmış çıktı kipinin aldığı biçimdir. Böylece record, onunla uyumlu tutulması gereken elle yazılmış bir şemaya gerek kalmadan yanıtın tek tanımı olur:

```onion
Summary::doc().jsonSchema()
// {"type":"object",
//  "properties":{"title":{"type":"string"},
//                "decisions":{"type":"array","items":{"type":"string"}},
//                "actions":{"type":"array","items":{"type":"object", ... }},
//                "lead":{"anyOf":[{"type":"object", ... },{"type":"null"}]}},
//  "required":["title","decisions","actions"],
//  "additionalProperties":false}
```

Her nesne kapalıdır (`additionalProperties: false`) ve varsayılanı olmayan, null olamayan her bileşeni zorunlu kılar; null olabilen bir bileşen `null` kabul eder. Tam sayılar `integer`, `Double`/`Float` ise `number` olur. Şema JSON metnidir; `Json::parse` onu istek gövdesine yerleştirilecek bir map'e çevirir.

`hasJsonSchema()`, bir shape'in bunu yapıp yapamayacağını yanıtlar: yalnızca json shape'i yapabilir; başka her shape'in `jsonSchema()`'sı, okumadığı belgeleri tanımlamak yerine istisna fırlatır.

`describe(component, text)`, bir bileşene `"description"` ekler; bu, elle yazılmış bir şemanın taşıdığı alan açıklamasıdır. Yapılandırılmış çıktının niteliği buna bağlıdır ve dilde değişiklik gerektirmez:

```onion
val schema = Summary::doc()
  .describe("title", "a one-line summary of the decision")
  .describe("risk", "1 (low) to 5 (high)")
  .jsonSchema()
```

Yeni bir shape döndürür; ayrıştırma ve yazdırma değişmez, çağrılar zincirlenir. `jsonSchema()`'nın istisna fırlatacağı yerde `UnsupportedOperationException`, shape'te bulunmayan bir bileşen adı için `IllegalArgumentException` fırlatır.

<!-- en: 05c294239e -->
## Dosyalar ve URL'ler

```onion
val one  = file"person.json".read(Person::doc())
val many = file"access.log".eachLine(Access::common())
val api  = http"https://example.com/p".read(Person::doc())
```

Her kusur yolu veya URL'yi taşır; böylece hata *hangi* kaynak olduğunu söyler. Okunamayan bir dosya da istisna değil, kusurdur: sınırda, orada olmayabilecek bir şeyi okumak olağan durumdur.

Metodun adı `as` değil, `read`'dir: `as`, tip dönüştürme anahtar sözcüğüdür.

<!-- en: c690ea02eb -->
## Kayıpsız shape'ler: L1 ve L2

Yazdıran her shape **L1**'i, yani gidiş dönüş yasasını güvence altına alır: `parse(print(v)) == Ok(v)`. Ters yasa olan **L2**, `print(parse(t)) == t`, sıradan nedenlerle genelde doğru değildir: `"007"` gayet geçerli bir `Int`'tir ama `"7"` olarak yazılır; yalnızca boşlukları farklı iki belge de aynı ayrıştırılır. L2'yi de sağlayan bir shape **kayıpsızdır**; düzenleyip geri yazma da kayıpsızlık üzerine kurulur.

`shape name = config` ilk kayıpsız shape'tir: yorumlu bir `key = value` belgesi. `parseLossless`, değeri bir `Residue` ile birlikte döndürür; bu, shape'in tüketmediği her şeydir: yorumlar, boş satırlar, anahtar sırası, boşluklar, bilinmeyen anahtarlar ve her değerin özgün yazımı. `printLossless` ikisini yeniden birleştirir:

```onion
record Server(host: String, port: Int, debug: Boolean) {
  shape cfg = config
public:
  static def l2(): Boolean
    ensures result
  {
    val t = "# prod\nhost = h\nport = 007\ndebug = true\n"
    val r = Server::cfg().parseLossless(t).get()
    return Server::cfg().printLossless(r.value(), r.residue()) == t
  }
}
```

Asıl nokta `ensures result` koşuludur: L2 bir yorum değildir, derleme sırasında makine tarafından denetlenir ve onu sağlamayan bir shape artık derlenmez. Düzenleme de aynı çiftten geçer: bir bileşeni değiştirin, yalnızca onun değeri yeniden yazılır; *değişmeyen* bir bileşen özgün yazımını korur, yani program portu gerçekten değiştirmedikçe `007`, `007` kalır.

Kayıpsızlık varsayılan değil, bir iddiadır: `isLossless()` dürüstçe yanıtlar, kayıplı bir shape boş bir residue ile rol yapmak yerine `parseLossless`'i reddeder ve bir residue'yu yalnızca onu üreten shape kabul eder.

Config dosyasındaki bir `String` değeri tek kurala uyar: çift tırnak içindeki metin olduğu gibi alınır, başka her şeyin baştaki ve sondaki boşlukları kırpılır. `print` bir değeri yalnızca gerektiğinde (kenarlarında boşluk varsa, `"` ile başlıyorsa veya ` #` içeriyorsa) tırnaklar; böylece L1 gidiş dönüşü hiçbir boşluğu yitirmez:

| Dosyada | Okunan |
|---|---|
| `name = "Alice"` | `Alice` |
| `name =   Alice  ` | `Alice` |
| `name = "  Alice  "` | `  Alice  ` |
| `name = Alice   # admin` | `Alice` |
| `name = "A #1"  # admin` | `A #1` |
| `name = a#b` | `a#b` |

Boşluğun ardından gelen `#`, her bileşende satır sonu yorumu başlatır. ` #` içermesi gereken değeri tırnaklayın. `printLossless` ile yapılan düzenleme satırın yorumunu korur.

Tırnak içinde `\"` bir tırnak, `\\` bir ters bölüdür; başka her ters bölü olduğu gibi kalır. Kapanış `"`'ı olmayan veya içinde yalın `"` bulunan tırnaklı bir değer, kendi satırında bir `Defect`'tir.

<!-- en: 3c7a3189b5 -->
### Bir dosyayı mercek üzerinden düzenleme

`Lossless` bir mercektir (lens): `edit` güncellemeyi değere odaklar, `render` metni residue üzerinden yeniden kurar. `file"..."` baytlara sadık bir okuma sağladığından, her derme çatma config düzenleyicisinin yanlış yaptığı «config'i bozmadan bir anahtarı değiştir» işi üç satırdır; bir `tool` içinde olduğunda geri yazma da bildirilmiş ve denetlenmiş bir etkidir:

```onion
val lens = file(path).readLossless(Server::cfg()).get()
val out  = lens.edit { v -> v.copy(port = 9090) }.render()
Files::writeText(path, out)
```

Sonrasında `diff` tam olarak tek bir değişen satır gösterir. Örnek (`run/ConfigEditDemo.on`) bunu tool olarak çalıştırır; bu yüzden `--plan`, hiçbir şey olmadan önce okumayı ve yazmayı gösterir.

<!-- en: 6023207c41 -->
## Bir shape'i derleme sırasında denetleme

`Boolean` döndüren ve `ensures result` bildiren bir `static def` derleme sırasında çalışır; böylece gidiş dönüş özelliği makine tarafından denetlenebilir. Parametreliyse örneklerle denetlenir:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

Parametre tipinin örneği üretilemeyen bir koşul, sessizce atlanmaz, hatadır (E0113): çalışmayan bir denetim, geçmiş bir denetim gibi görünmemelidir.

<!-- en: 13975a5aed -->
## Kendi shape'inizi yazma

Hazır türetmeler (`re""`, `json`, `yaml`, `toml`, `config`) bilerek kapalı bir kümedir; yasaları onlarla birlikte gelir. Derleyicinin hiç duymadığı bir biçim için (sabit genişlikli kayıtlar, ikili çerçeveleme, özel bir iletişim protokolü) `onion.Shape[T]`'yi doğrudan gerçekleştirin:

```onion
class FixedWidth conforms Shape[Person] {
public:
  def this {}
  def parse(text: String, origin: Origin): Outcome[Person] { ... }
  def canPrint(): Boolean = true
  def print(v: Person): String { ... }
  def describe(): String = "fixed-width Person"
}

def fixedWidthL1(): Boolean
  ensures result
{
  val s = new FixedWidth()
  val v = new Person("KOTA", 42)
  return s.parse(s.print(v)).get() == v
}
```

`eachLine`, `sepBy`, `xmap`, `orElse` birleştiricileri hazır gelir ve hatalar, tüm hazır shape'lerle aynı `Outcome`/`Defect` diliyle anlatılır.

Derleme, siz istemeden, yazdığınız shape'in gidiş dönüşünü denetler. Örnek değerler üretir ve `parse(print(v))`'nin `v`'yi geri vermesini ister:

- Geri gelmeyen bir değer derleme hatasıdır (**E0114**) ve ileti o değeri gösterir.
- Shape yalnızca bazı değerleri yazdırabiliyorsa `printable(v)`'yi geçersiz kılın.
- Örneği üretilemeyen bir değer tipi W0022 uyarısı, G/Ç yapan bir shape W0023 uyarısıdır.
- Yalnızca ayrıştıran bir shape bunu `canPrint(): false` ile söyler ve denetlenmez.

`fixedWidthL1` gibi bir koşul, kendi seçtiğiniz bir değeri ekler. Yanlış çıkarsa E0113'tür.

<!-- en: 7b40655664 -->
## Ne zaman doğrudan `Shapes` kullanılır

`onion.Shapes`, `shape name = ...`'in türettiği dört kurulumu, sizin bildirmediğiniz bir tip üzerindeki shape için olağan API olarak sunar:

- `Shapes::regex`: `re"..."` biçimi
- `Shapes::json`: `json` biçimi; beş argümanlı aşırı yüklemesi, genişletilmiş bileşen etiketlerini (`List[Int]`, `Nested`, sondaki `?`) ve her bileşen için bir iç shape thunk'ı alır
- `Shapes::yaml`: `yaml` biçimi
- `Shapes::toml`: `toml` biçimi
- `Shapes::config`: `config` biçimi, `shape name = config` gibi kayıpsız (`parseLossless`/`printLossless`)

<!-- en: 357ead54ab -->
## Ayrıca bakın

- [Betik Yazma](scripting.md): ön ekli sabitler, `|>`, otomatik CLI
- [Dil belirtimi](../reference/specification.md#records)
- `run/BrokenLogDemo.on`: hepsi tek bir programda
