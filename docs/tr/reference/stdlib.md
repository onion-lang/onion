<!-- en: 1e31a587ce -->
# Standart kütüphane

Onion'ın standart kütüphanesi, sık gereken işler için yerleşik modüllerden ve arayüzlerden oluşur.

<!-- en: 614d36526c -->
## Modüllere genel bakış

| Alan | Modüller |
|------|---------|
| **G/Ç ve sistem** | `IO` (konsol), `Terminal` (sorular, renkler, ilerleme), `Files` (dosyalar ve yollar), `FileResource` (`file"…"` sabiti), `Resources` (`file"…"`/`http"…"`/`re"…"` sabitlerinin arkasındaki yalın fonksiyonlar), `System`, `Proc` (alt süreçler), `Args` (komut satırı), `Cli` (auto-CLI çalışma zamanı) |
| **Ağ** | `Http` (HTTP istemcisi), `Url` (parça parça adresler), `HttpResource` (`http"…"` sabiti), `Net` (TCP soketleri), `Server` (HTTP sunucusu), `WebApi` (tek sayfalı uygulama için tipli JSON API'si), `Sessions` (kimin oturum açtığı), `RateLimit` (bir şeyin ne sıklıkta denenebileceği) |
| **Veri depoları** | `Db` (JDBC üzerinden SQL) |
| **Arşivler** | `Archive` (zip, gzip) |
| **Eşzamanlılık** | `Future`, `Concurrent` (havuzlar, yinelenen işler, sayaçlar, kilitler, kanallar) |
| **Koleksiyonlar** | [koleksiyon metotları](#collection-methods) (map/filter/fold, chunked/windowed, sumBy/maxBy), [`Iterable` metotları](#iterable-methods), [`Map` metotları](#map-methods), [`Set` metotları](#set-methods), `Range` (`a..b`/`a..<b` sabitinin tipi), [`Lazy`](#lazy) (her seferinde bir değer), `Pair` (tipli iki değer) |
| **Metin** | `Strings` (büyük/küçük harf, bölme, doldurma, ayrıştırma), `Text` (satır kaydırma/girinti/tablo), `Regex` |
| **Sayılar** | [sayı metotları](#number-methods) (`n.abs()`, `d.round(2)`), `Math`, `OnionMath` (hiperbolik trigonometri, `clamp`, `hypot`), `Stats` (toplam/ortalama/medyan/standart sapma), `Format` (basamak gruplama, bayt, süre) |
| **Veri biçimleri** | `Json`, `Yaml`, `Toml`, `Xml`, `Csv`, `Config` (noktalı yollarla ayarlara erişim) |
| **Kodlama** | `Codec` (base64/hex/url), `Hash` (md5/sha256/…) |
| **Fonksiyonel** | `Option`, `Result`, `Future`, `Outcome` + `Defect` (dış veriyi okuma) |
| **Konumlar** | `Origin` (bir değerin, okunduğu metinde nereden geldiği) |
| **Sınırlar** | `Shape` + `Shapes` (metin <-> tipli değer), `Scalars`, `Lossless` + `Residue` (kayıpsız bir shape üzerinde, gidiş dönüşü koruyan mercek) |
| **Tarih ve rastgelelik** | `DateTime`, `Rand` (seçme/karıştırma/örnekleme/uuid) |
| **Test ve zamanlama** | `Assert`, `Timing` |
| **Günlük** | `Log` (düzeyler, zamanlar, metin veya JSON satırları) |

Yardımcıların çoğu yalnızca statik `Module::` çağrısı olarak değil, metot zinciri olarak da kullanılabilir: koleksiyonlar (`list.filter { ... }.map { ... }`, `m.mapValues { ... }`), metinler (`"s".capitalize()`), özet ve kodlama (`"pw".sha256()`, `"x".base64Encode()`), metin düzeni (`text.wrap(40)`), sayısal toplulaştırma (`nums.sum()`, `nums.average()`) ve sayı biçimlendirme (`(1536L).bytes()`, `(21L).ordinal()`).

<!-- en: 2bafa4604c -->
## IO modülü

Konsolda girdi ve çıktı işlemleri.

Standart girdi bir boru veya dosyaysa her JDK'da UTF-8 olarak çözülür; Windows konsolu kendi kod sayfasıyla çözülür (bkz. [Konsol kodlaması](../getting-started/installation.md#console-encoding-windows)).

<!-- en: 39ad26599b -->
### IO::println

Standart çıktıya bir satır yazar:

```onion
IO::println("Hello, World!")
IO::println("Value: " + value)
IO::println()                          // an empty line
```

<!-- en: 7369e3ff67 -->
### IO::print

Satır sonu olmadan yazar:

```onion
IO::print("Enter name: ")
val name: String = IO::readln()
```

<!-- en: 25a8c9f1e5 -->
### IO::readln

Kullanıcıdan bir satır okur:

```onion
val name: String = IO::readln("What's your name? ")
IO::println("Hello, " + name)
```

`IO::input(prompt)` aynı işlemin doğrudan bu adla çağrılabilen biçimidir; `readln(prompt)` onun üzerine kuruludur:

```onion
val name: String = IO::input("What's your name? ")
```

<!-- en: 3b065dfa09 -->
### IO::readLine

Standart girdiden bir satır okur; girdi bittiyse `null` verir. İstem metni almayan `IO::readln()` bunun takma adıdır:

```onion
val line: String? = IO::readLine()
```

<!-- en: 2420f4df18 -->
### IO::readAll

Standart girdinin kalanını tek bir metin olarak okur:

```onion
val everything: String = IO::readAll()
```

<!-- en: 996f79017c -->
### Biçimli çıktı

```onion
IO::printf("%s is %d\n", "age", 30)
val s: String = IO::format("%.2f", 3.14159)
```

<!-- en: 5370d55985 -->
### Hata çıktısı (stderr)

```onion
IO::eprint("warning: ")
IO::eprintln("disk almost full")
IO::eprintf("failed after %d retries\n", 3)
```

<!-- en: fbb924f535 -->
### Tipli girdi

Bir satırı okuyup belirli bir tipe ayrıştırır; geçersiz girdide istisna fırlatır. Her birinin önce istem metni yazan bir aşırı yüklemesi vardır:

```onion
val age: Int = IO::readInt("Age: ")
val price: Long = IO::readLong("Price: ")
val ratio: Double = IO::readDouble("Ratio: ")
val ok: Boolean = IO::readBoolean("Continue? ")  // accepts true/yes/1, false/no/0
```

<!-- en: 11de23a8dc -->
### Güvenli girdi

Yukarıdaki tipli okuyucular gibidir, ama geçersiz girdide veya akışın sonunda istisna fırlatmak yerine `null` döndürür:

```onion
val n: Int? = IO::tryReadInt("N: ")
val d: Double? = IO::tryReadDouble("D: ")
val l: Long? = IO::tryReadLong("L: ")
```

<!-- en: 07a1cb0ca9 -->
### Satır satır G/Ç

```onion
val lines: List[String] = IO::readLines()  // reads until end of input
IO::eachLine { line -> IO::println(line) } // applies a callback to each remaining line
IO::printLines(["a", "b", "c"])            // one item per line
IO::printAll("a", "b", "c")                // varargs form of printLines
```

<!-- en: d34c4c4667 -->
### Yardımcılar

```onion
IO::flush()    // flushes standard output
IO::newline()  // prints a blank line
IO::clear()    // clears the terminal screen (ANSI escape codes)
```

<!-- en: 47446c8cba -->
## Terminal modülü

Kendisini çalıştıran kişiyle konuşan bir komut için: sorular, renkler ve ilerleme (`onion.Terminal`).

```onion
val name = Terminal::ask("Project name?", "demo")            // an empty answer is "demo"
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }   // Int; asks again until it is one
val plan = Terminal::choose("Which plan?", ["free", "pro"])  // by number or by text
if Terminal::confirm("Delete 3 files?", false) { println("deleted") }
val key = Terminal::password("API key?")                     // not shown while typing
```

| Soru | Verdiği |
|---|---|
| `Terminal::ask(q)` | boş olmayan bir metin |
| `Terminal::ask(q, preset)` | metin veya `preset` |
| `Terminal::ask(q) { s -> ... }` | bloğun verdiği değer. `null` veya bir `IllegalArgumentException` olursa yeniden sorar |
| `Terminal::confirm(q)`, `Terminal::confirm(q, preset)` | `y`/`yes`/`n`/`no` yanıtından bir `Boolean` |
| `Terminal::choose(q, choices)`, `Terminal::choose(q, choices) { c -> label }` | seçeneklerden biri |
| `Terminal::password(q)` | yazıldığı haliyle metin |

- Sorular ve ilerleme standart hataya yazılır; bu yüzden `tool > out.txt` yalnızca sonuçları saklar.
- Bir boru hattından da çalışırlar: `yes | tool`. Girdi bitince, hazır yanıtı olan bir soru o yanıtı alır. Ötekiler `UncheckedIOException` fırlatır.
- Girdi veya çıktı bir boru hattı ya da dosyaysa `Terminal::isInteractive()` false olur.

<!-- en: 9351fd6a07 -->
### Renkler

```onion
println(Terminal::green("ok") + " " + Terminal::bold("3 files") + " " + Terminal::gray("(1.2 s)"))
println(Text::table([[Terminal::red("failed"), "2"], [Terminal::green("passed"), "40"]]))   // columns still line up
```

- `Terminal::red`, `Terminal::green`, `Terminal::yellow`, `Terminal::blue`, `Terminal::magenta`, `Terminal::cyan`, `Terminal::gray`, `Terminal::bold`, `Terminal::dim`, `Terminal::underline` her değeri alır ve bir `String` verir.
- Yalnızca bir terminalde renklendirirler. `NO_COLOR=1` renkleri kapatır, `FORCE_COLOR=1` boru hattı için de açar.
- `Terminal::useColor(false)` kendi `--no-color` seçeneğiniz içindir; `Terminal::useColor(null)` yeniden ortama uyar. `Terminal::usesColor()` hangisinin geçerli olduğunu söyler.
- `Terminal::plain(text)` renkleri yeniden çıkarır.

<!-- en: 6a4e21f2b6 -->
### İlerleme

```onion
val files = ["a.txt", "b.txt"]
Terminal::progress("Copying", files) { f -> Thread::sleep(10L) }

try (val bar = Terminal::progress("Fetching", files.size)) {
  files.parallelMap(8) { f -> bar.step(); f.length() }
  bar.println("all fetched")              // a line above the bar
}
```

`Terminal::progress` kalan süreyi gösteren bir çubuk çizer. CI'da olduğu gibi terminal yoksa hiçbir şey çizmez. Birden çok iş parçacığı `step()` veya `step(n)` çağırabilir. `done()` o ana kadarki sayıdır.

<!-- en: 3ab4d7333a -->
## System modülü

Java'nın `System` sınıfı üzerinden sistem düzeyindeki işlemlere erişim.

<!-- en: 22479f92d5 -->
### System::out

Standart çıktı akışı:

```onion
System::out.println("Direct system output")
System::out.print("No newline")
```

<!-- en: 0382e99349 -->
### System::in

Standart girdi akışı:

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

Geçerli zamanı milisaniye olarak verir:

```onion
val time: Long = System::currentTimeMillis()
IO::println("Current time: " + time)
```

<!-- en: 0aec2e9e43 -->
### System::getProperty

Sistem özelliklerini okur:

```onion
val os: String = System::getProperty("os.name")
val user: String = System::getProperty("user.name")
val home: String = System::getProperty("user.home")
```

<!-- en: 9be5228b6f -->
### System::exit

Programdan çıkar:

```onion
System::exit(0)  // Success
System::exit(1)  // Error
```

<!-- en: 3574ea9dc5 -->
## Math modülü

Java'nın `Math` sınıfı üzerinden matematik işlemleri.

<!-- en: b89dd99611 -->
### Math::random

0.0 ile 1.0 arasında rastgele bir sayı üretir:

```onion
val r: Double = Math::random()
val randomInt: Int = (Math::random() * 100) as Int
```

<!-- en: 9f62a0c5e7 -->
### Math::sqrt

Karekök:

```onion
val result: Double = Math::sqrt(16.0)  // 4.0
```

<!-- en: 57f8e9631d -->
### Math::pow

Üs alma:

```onion
val result: Double = Math::pow(2.0, 3.0)  // 8.0
```

<!-- en: 2829065d3a -->
### Math::abs

Mutlak değer:

```onion
val abs1: Int = Math::abs(-10)     // 10
val abs2: Double = Math::abs(-3.14)  // 3.14
```

<!-- en: 26e83fdde1 -->
### Math::max / Math::min

En büyük ve en küçük:

```onion
val max: Int = Math::max(10, 20)    // 20
val min: Int = Math::min(10, 20)    // 10
```

<!-- en: ba671f31a5 -->
### Math::floor / Math::ceil / Math::round

Yuvarlama fonksiyonları:

```onion
val floor: Double = Math::floor(3.7)  // 3.0
val ceil: Double = Math::ceil(3.2)    // 4.0
val round: Long = Math::round(3.5)    // 4
```

<!-- en: 6efee13ef6 -->
### Math::sin / Math::cos / Math::tan

Trigonometrik fonksiyonlar (radyan):

```onion
val sine: Double = Math::sin(Math::PI / 2)    // 1.0
val cosine: Double = Math::cos(0.0)           // 1.0
val tangent: Double = Math::tan(Math::PI / 4) // 1.0
```

<!-- en: 8c5fb05fb7 -->
### Math sabitleri

```onion
val pi: Double = Math::PI       // 3.14159...
val e: Double = Math::E         // 2.71828...
```

<!-- en: afc061556d -->
## Sayı metotları {: #number-methods }

`Int`, `Long` ve `Double` sık kullanılan aritmetiği metot olarak sunar; böylece bir zincir içinde okunur.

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

- Bir `Int` veya `Long` üzerindeki `abs` ve `pow`, sonuç sığmadığında `ArithmeticException` fırlatır.
- İki farklı tipin `min` ve `max` sonucu daha geniş olan tiptedir: `5.max(2.5)` bir `Double` değeridir.
- `-3.abs()`, `-(3.abs())` demektir. Negatif bir sabiti paranteze alın.
- `toInt` ve `toLong` kesirli kısmı atar ve tip değeri tutamıyorsa `ArithmeticException` fırlatır. `(n as Int)` hiçbir zaman istisna fırlatmaz: en yakın veya başa sarmış değeri verir.
- Para için `BigDecimal` kullanın: `round(2)` yine ikili bir `Double` verir.

<!-- en: dc00fb8fd5 -->
## OnionMath modülü

JDK'nın `Math` sınıfından ayrı, `onion.*` içindeki sayısal modül. Hiperbolik trigonometriyi, güvenli yuvarlamayı ve sınırlamayı ve rastgele `Double` üretmeyi kapsar. Bir aralıkta rastgele `Int` için `Rand::nextInt(min, max)` kullanın. Standart kütüphanenin geri kalanı gibi varsayılan olarak içe aktarılır; ayrıca import gerekmez.

<!-- en: c582da3262 -->
### OnionMath::sin / OnionMath::cos / OnionMath::tan / OnionMath::asin / OnionMath::acos / OnionMath::atan / OnionMath::atan2

Trigonometrik ve ters trigonometrik fonksiyonlar (radyan):

```onion
val sine: Double = OnionMath::sin(OnionMath::PI / 2)     // 1.0
val angle: Double = OnionMath::atan2(1.0, 1.0)           // pi/4
```

<!-- en: ffb5ceb401 -->
### OnionMath::sinh / OnionMath::cosh / OnionMath::tanh

Hiperbolik trigonometrik fonksiyonlar:

```onion
val h: Double = OnionMath::sinh(1.0)
```

<!-- en: 535e2ac67c -->
### OnionMath::exp / OnionMath::log / OnionMath::log10

Üstel fonksiyon ve logaritmalar:

```onion
val e2: Double = OnionMath::exp(1.0)     // e
val l: Double = OnionMath::log(OnionMath::E)   // 1.0
val l10: Double = OnionMath::log10(100.0)      // 2.0
```

<!-- en: 5daa5fdadd -->
### OnionMath::pow / OnionMath::sqrt / OnionMath::cbrt

Üsler ve kökler:

```onion
val cube: Double = OnionMath::pow(2.0, 3.0)  // 8.0
val root: Double = OnionMath::sqrt(16.0)     // 4.0
val croot: Double = OnionMath::cbrt(27.0)    // 3.0
```

<!-- en: 823bd1e65e -->
### OnionMath::abs / OnionMath::absFloat / OnionMath::absInt / OnionMath::absLong

İlkel tiplere göre mutlak değer:

```onion
val a1: Double = OnionMath::abs(-3.14)
val a2: Int = OnionMath::absInt(-10)      // 10
val a3: Long = OnionMath::absLong(-10L)   // 10
```

<!-- en: 49afda629a -->
### OnionMath::min / OnionMath::minInt / OnionMath::minLong / OnionMath::max / OnionMath::maxInt / OnionMath::maxLong

İlkel tiplere göre en küçük ve en büyük:

```onion
val lo: Int = OnionMath::minInt(10, 20)   // 10
val hi: Int = OnionMath::maxInt(10, 20)   // 20
```

<!-- en: b06231bf12 -->
### OnionMath::floor / OnionMath::ceil / OnionMath::round / OnionMath::roundFloat

Yuvarlama fonksiyonları:

```onion
val f: Double = OnionMath::floor(3.7)     // 3.0
val c: Double = OnionMath::ceil(3.2)      // 4.0
val r: Long = OnionMath::round(3.5)       // 4
val rf: Int = OnionMath::roundFloat(3.5f) // 4
```

<!-- en: 688d0a61ab -->
### OnionMath::random

Rastgele bir `Double`; etki denetleyicisi bunu `Rand` etkisi olarak izler. Bir aralıkta rastgele `Int` için aşağıdaki `Rand::nextInt(min, max)` fonksiyonunu kullanın; onun `max` değeri aralığa dahil değildir.

```onion
val r: Double = OnionMath::random()          // [0.0, 1.0)
val n: Int = Rand::nextInt(1, 11)            // 1 to 10
```

<!-- en: 09882c8a58 -->
### OnionMath::signum / OnionMath::signumFloat

Bir sayının işareti (`-1.0`, `0.0` veya `1.0`):

```onion
val s: Double = OnionMath::signum(-5.0)   // -1.0
```

<!-- en: d6ff0e3f1b -->
### OnionMath::toRadians / OnionMath::toDegrees

Açı birimi dönüşümü:

```onion
val rad: Double = OnionMath::toRadians(180.0)  // pi
val deg: Double = OnionMath::toDegrees(OnionMath::PI)  // 180.0
```

<!-- en: e6af130688 -->
### OnionMath::clamp / OnionMath::clampInt

Bir değeri bir aralıkla sınırlar:

```onion
val c1: Double = OnionMath::clamp(15.0, 0.0, 10.0)  // 10.0
val c2: Int = OnionMath::clampInt(-5, 0, 10)        // 0
```

Ters verilmiş sınırlar (`min > max`) `IllegalArgumentException` fırlatır.

<!-- en: deff618c53 -->
### OnionMath::hypot

Ara adımlarda üstten veya alttan taşma olmadan hipotenüs:

```onion
val h: Double = OnionMath::hypot(3.0, 4.0)  // 5.0
```

<!-- en: 7281490c57 -->
### OnionMath sabitleri

```onion
val pi: Double = OnionMath::PI  // 3.14159...
val e: Double = OnionMath::E    // 2.71828...
```

<!-- en: 8828aa5fd1 -->
## Origin

Bir metindeki yer (`onion.Origin`); bir hatanın nerede olduğunu söyleyebilmesi içindir.

- `source` herhangi bir metindir: dosya yolu, URL, `"<stdin>"`.
- Satırlar ve sütunlar 1'den başlar. `0` sütunu, yalnızca satırın bilindiği anlamına gelir.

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

- `at(source, line, column)`: tek bir karakter
- `atLine(source, line)`: sütunsuz bir satır
- `spanning(source, line, column, span)`: `span` karakter

<!-- en: bbffcf46bf -->
### origin.onLine / origin.inSource

Satır satır okunan bir metin, tek bir satır içindeki yerleri verir. `onLine` aynı yere metnin bütünündeki satırını, `inSource` ise başka bir kaynak verir.

```onion
Origin::at("log.txt", 1, 3).onLine(40).describe()   // log.txt:40:3
```

<!-- en: e36b7dfd41 -->
### origin.describe

`file:line:column` verir; yalnızca satır biliniyorsa `file:line`. Düzenleyiciler bu yere atlayabilir. `toString` aynısını verir.

<!-- en: 5cbb1dbc18 -->
## Pair

`onion.Pair[A, B]`, her biri kendi tipinde iki değerden oluşan bir record'dur: `record Pair[A, B](first: A, second: B)`. `xs.zip(ys)` bunların listesini verir.

```onion
def minMax(xs: List[Int]): Pair[Int, Int] = new Pair(xs.min(), xs.max())

val (low, high) = minMax([3, 1, 2])
println(high - low)                              // 2

foreach (name, age) in ["Ann", "Bob"].zip([30, 25]) {
  println(name + " " + (age + 1))                // Ann 31, Bob 26
}
```

İki değerin kendi anlamı varsa, onları adlandıran bir record bildirin.

<!-- en: 0c293c152f -->
## Outcome ve Defect

Dış veri okumanın sonucu: bir değer ya da okunamamasının **bütün** nedenleri. `Outcome[T]` ya değerdir ya da bir `Defect` listesidir; hangisi olduğunu `isOk()` ve `isBad()` söyler.

Bir `Defect` üç şey söyler:

- metnin neresinde: `hasOrigin()` doğruysa `origin()`
- değerin neresinde: `path()`
- ne beklendiği ve ne bulunduğu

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
### Neden Result değil?

`Result` ilk hatada durur. Bir record'un üç alanı yanlışsa `Outcome` üzerindeki `zip` üçünü de bildirir:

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

`bind` ilk hatada durur, çünkü sonraki adım değere ihtiyaç duyabilir. `do[Outcome]`, `bind` kullanır.

<!-- en: f3f7dd11e0 -->
### Birçok değeri okuma

`all` ya bütün değerleri ya da bütün kusurları verir. Bir günlük dosyasında olduğu gibi sağlam değerler tek başına işe yarıyorsa `values` ve `defects` kullanın:

```onion
val os: List[Outcome[JInteger]] =
  [Outcome::ok(1), Outcome::bad(Defect::of("a", "Int", "x")), Outcome::ok(3)]

println(Outcome::values(os).size)    // 2
println(Outcome::defects(os).size)   // 1
println(Outcome::all(os).isOk())     // false
```

<!-- en: d53554cffa -->
### İç içe veya satır satır okumada konum

`under`, her kusurun yolunun başına bir önek koyar. `onLine`, bir satır içindeki yere metnin bütünündeki satırını verir.

```onion
o.under("address")     // "city" becomes "address.city"
o.onLine(40)           // a defect at line 1 of a fragment becomes line 40 of the file
```

<!-- en: de35329e5b -->
## Shape

Bir metin ile tipli bir değerin nasıl karşılık geldiği (`onion.Shape`). `Shape[T]` bir metni `T` olarak okur; shape'lerin çoğu değeri geri de yazar. [Rehber](../guide/shapes.md) baştan başlar.

```onion
import { onion.Shape; onion.Shapes; onion.Outcome; }

val r = pointShape.parse("3,4")
if r.isOk() { println(r.get()) }
println(pointShape.print(pt))
```

<!-- en: 4846e113ac -->
### Bilerek ayrı tutulan iki yasa

```
L1  round-trip      parse(print(v)) == Ok(v)     guaranteed wherever print exists
L2  normalization   print(parse(t)) == t         false in general
```

İkinci yasa sıkça bozulur: `"007"` geçerli bir `Int` değeridir, ama `"7"` olarak yazılır. İkisini de koruyan bir shape *kayıpsızdır*.

<!-- en: 2979458d6c -->
### canPrint

`print` metodunun çalışıp çalışmadığını söyler. Grupları arasında `\s+` olan bir düzenli ifade yalnızca okuyabilir, çünkü boşluğu yazmanın birçok yolu vardır.

<!-- en: 4a5b67dfc0 -->
### printable

`printable(v)`, shape'in `v` değerini aynısı geri okunacak biçimde yazıp yazamadığını söyler. Varsayılan olarak her değer yazılabilir. Bazıları yazılamıyorsa, örneğin bir ad sütunundan uzunsa, bu metodu geçersiz kılın.

Derleme, `printable` metodunun kabul ettiği örnek değerleri dener. Aynısı geri okunmayan bir değer **E0114** hatasıdır.

<!-- en: 9ea621455a -->
### describe

`describe()`, shape'in ne okuduğunu söyler; örneğin `re"\d+-\d+"`. Hata iletileri shape'i bununla adlandırır.

<!-- en: 9fab0260a2 -->
### Bileşen hataları birikir

`"abc,def"` metninden iki `Int` bileşeni okumak yalnızca ilkini değil, **iki** kusuru birden bildirir.

<!-- en: 4ec23a3029 -->
### Kayıpsız shape'ler ve mercekler

Kayıpsız bir shape, bir dosyada tek bir değeri değiştirir ve diğer her baytı olduğu gibi bırakır. Bir shape'in böyle olup olmadığını `isLossless()` söyler.

```onion
val r   = file"app.conf".readLossless(configShape).get()
val out = r.edit { v -> v.copy(port = 9090) }.render()
// diff app.conf out  ->  one changed line
```

| Çağrı | Verdiği |
|---|---|
| `shape.parseLossless(text)` | Bir `Lossless[T]`: değer ve çevresindeki `Residue` (yorumlar, boşluklar, anahtarların sırası) |
| `r.value()`, `r.residue()` | İki parça |
| `r.withValue(v)`, `r.edit { v -> ... }` | Aynısı, başka bir değerle |
| `r.render()` | Yeniden metin. Yalnızca değiştirdiğiniz kısım yeni yazılır |
| `shape.printLossless(value, residue)` | Bu ikisinin metni. Residue aynı shape'ten gelmelidir |

Dosyanın başındaki bayt sırası işareti (BOM) de korunur.

`Shapes::config` ve `Shapes::yaml`, `shape name = config` ve `shape name = yaml` arkasındaki kayıpsız shape'leri oluşturur. `Shapes::regex` ve `Shapes::json` ise `shape name = re"..."` ve `shape name = json` arkasındakileri oluşturur.

Bir `config` metninde her satırda bir `key = value` bulunur:

- Satırı ilk `=` böler. Çevresindeki boşluk serbesttir, boş satırlar yok sayılır.
- `#` ile başlayan satır yorumdur. Değerden sonra yorum olmaz: `host = a.com  # main`, `host` değerini `"a.com  # main"` olarak okur.
- Değerin başındaki ve sonundaki boşluklar atılır. Çift tırnak boşlukları korur: `name = "  padded  "`. Tırnak içinde yalnızca `\"` ve `\\` kaçış dizisidir; `\n` iki karakter olarak kalır.
- `print`, bir metni yalnızca başında veya sonunda boşluk varsa ya da `"` ile başlıyorsa tırnağa alır.
- Kapanış `"` işareti olmayan veya içinde yalın bir `"` bulunan tırnaklı değer bir `Defect` olur.

<!-- en: 20c2177991 -->
### Yapılı JSON ve JSON Schema

Bir json shape'inin bileşeni şunlardan biri olabilir:

- bir skaler, bir enum, bir `java.time` değeri, `BigDecimal`, `BigInteger`, `UUID` veya `URI`
- json shape'i bildiren bir record
- bunların bir `List[T]` veya `Map[String, T]` koleksiyonu
- bunlardan herhangi birinin `T?` biçimi: anahtar eksik veya `null` olabilir

İçerideki bir kusur `actions[2].owner` gibi yolunu taşır.

`jsonSchema()`, bir json shape'inin JSON Schema'sını metin olarak verir. Bir LLM'nin yapılı çıktısına uygundur: nesneler kapalıdır ve `required`, `T?` olmayan ve varsayılan değeri bulunmayan her bileşeni sıralar.

```onion
val schema = Json::parse(summaryShape.jsonSchema())   // embed in a request body
```

- `hasJsonSchema()` yalnızca json shape'leri için doğrudur. Başka bir shape'te `jsonSchema()`, `UnsupportedOperationException` fırlatır.
- `shape.describe("owner", "Who does it")` şemaya bir bileşenin açıklamasını ekler. Shape'te bulunmayan bir ad `IllegalArgumentException` olur.
- `Shapes::ofClass(type)`, bir sınıfın bildirdiği shape'i ya da bir enum'un, bir tarihin ve benzerlerinin yerleşik shape'ini verir.
- `Shapes::json(names, tags, nested, build, explode)` record olmadan bir shape kurar. Bunu derleyici kullanır.

<!-- en: 5e3c5fd15e -->
### Birleştiriciler

| Çağrı | Verdiği |
|---|---|
| `shape.eachLine(text)` | Sağlam ya da bozuk, her satır için bir `Outcome[T]`. Bunları `Outcome::values` ve `Outcome::defects` ayırır |
| `shape.lines()` | Her satırda bir değer olan bir `Shape[List[T]]`; tek bir bozuk satır tümünü başarısız kılar |
| `shape.sepBy(separator)` | Ayırıcılar arasındaki değerlerden bir `Shape[List[T]]`; tek bir bozuk değer tümünü başarısız kılar |
| `shape.list()` | Bir JSON dizisinden `Shape[List[T]]`, yalnızca json shape'leri için |
| `shape.xmap(forward, backward)` | Her yön için bir fonksiyonla, başka bir tipin shape'i |
| `shape.orElse(other)` | Bu başarısız olduğunda `other` ile okur, bununla yazar |

<!-- en: adffaadfc7 -->
## Scalars modülü

Sayıları ve boolean değerleri katı kurallarla okur (`onion.Scalars`). Onion'ın `from re"..."` ve `shape` için türettiği ayrıştırıcılar bunu kullanır.

<!-- en: 84b77bd3ee -->
### Neden `Boolean::parseBoolean` değil?

`Boolean::parseBoolean`, `"true"` dışındaki her şeyi `false` yapar; `"yes"` ve `"1"` de buna dahildir. `Scalars::toBoolean` ise istisna fırlatır:

```onion
Scalars::toBoolean("TRUE")     // true
Scalars::toBoolean("false")    // false
Scalars::toBoolean("yes")      // throws IllegalArgumentException
Scalars::isBoolean("yes")      // false -- check before you call toBoolean
```

<!-- en: 4fe91e5b29 -->
### Scalars::read

Bir metni, etiketin adlandırdığı tipte okur: `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short` veya `Byte`. Bozuk bir metin istisna değil, bir `Defect` verir:

```onion
import { onion.Scalars; onion.Outcome; }

val port: Outcome[Object] = Scalars::read("Int", "8080", null, "port")
println(port.get())                                    // 8080

val bad: Outcome[Object] = Scalars::read("Int", "http", null, "port")
println(bad.defects().get(0).describe())                // port: expected Int, found http
```

Üçüncü argüman metnin `Origin` değeridir veya `null` olur. Dördüncüsü, kusurun adlandırdığı yoldur.

<!-- en: 276dbd6898 -->
### Scalars::coerce

Aynısının, `Json` veya `Yaml` sonucu gibi zaten okunmuş bir değer için olanı. Başka türden bir değer kusurdur:

```onion
Scalars::coerce("Int", 8080, null, "port")        // Outcome::ok(8080)
Scalars::coerce("Int", "8080", null, "port")      // Outcome::ok(8080) -- numeric string still parses
Scalars::coerce("Int", [1, 2], null, "port")      // a defect: expected Int, found an array
```

<!-- en: fb4e7c0cc6 -->
### Scalars::isStrictDecimal ve Scalars::integral

`read` ve `coerce` fonksiyonlarının dayandığı iki denetim.

```onion
Scalars::isStrictDecimal("1.5e3")   // true: sign, digits, fraction, exponent
Scalars::isStrictDecimal("NaN")     // false, like "Infinity", "1.5f" and "0x1p3"
Scalars::integral(42, 0L, 255L)     // 42
Scalars::integral(42.5, 0L, 255L)   // null: not a whole number
Scalars::integral(300, 0L, 255L)    // null: outside the range
```

- `isStrictDecimal(text)`: düz ondalık veya bilimsel gösterimdeki bir sayı için doğrudur. `null` için yanlıştır.
- `integral(n, min, max)`: `n`, `[min, max]` içinde bir tam sayıysa `Long` olarak kendisi, değilse `null`. Bir sayı asla başa sararak veya kırpılarak başka bir sayıya dönüşmez.

<!-- en: 799dd66e80 -->
## Fonksiyon arayüzleri

Lambdalar ve closure'lar için yerleşik fonksiyon tipleri. Okla yazın: `Int -> Int`, `(Int, Int) -> Int`, `() -> Int`; null olabilen biri için `(Int -> Int)?`. Bunlar Java'nın gördüğü `onion.Function0` ile `Function10` arasındaki arayüzlerdir. Bir değeri `f.call(args)` yerine kısaca `f(args)` ile çağırabilirsiniz.

<!-- en: 4f105d636d -->
### Function0

Parametresiz fonksiyon:

```onion
val func: () -> Int = () -> { return 42; }
val result: Int = func()
```

<!-- en: c262a3065c -->
### Function1

Tek parametreli fonksiyon:

```onion
val double: Int -> Int = (x: Int) -> { return x * 2; }
val result: Int = double(5)
```

<!-- en: cfe8a39d0b -->
### Function2

İki parametreli fonksiyon:

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val result: Int = add(3, 7)
```

<!-- en: ca6227d2c9 -->
### Function3 ile Function10 arası

3 ile 10 arasında parametre alan fonksiyonlar aynı düzeni izler.

<!-- en: 774910e20e -->
## Sarmalayıcı sınıflar

Java'nın ilkel tipler için sınıfları, `J` ile başlayan adlarla.

<!-- en: 59ee7071bd -->
### JInteger

Integer işlemleri:

```onion
val i: Int = JInteger::parseInt("42")
val s: String = JInteger::toString(42)
val max: Int = JInteger::MAX_VALUE
val min: Int = JInteger::MIN_VALUE
```

<!-- en: 2b119dbffa -->
### JLong

Long işlemleri:

```onion
val l: Long = JLong::parseLong("1234567890")
val s: String = JLong::toString(1234567890L)
```

<!-- en: 0ac454b1e9 -->
### JDouble

Double işlemleri:

```onion
val d: Double = JDouble::parseDouble("3.14")
val s: String = JDouble::toString(3.14)
```

<!-- en: 99c111638e -->
### JBoolean

Boolean işlemleri:

```onion
val b: Boolean = JBoolean::parseBoolean("true")
val s: String = JBoolean::toString(true)
```

<!-- en: 019b45d330 -->
## Sık kullanılan Java sınıfları

Java standart kütüphanesinin sık kullanılan sınıfları.

<!-- en: cd55abbab6 -->
### String

Metin işlemleri (kendiliğinden kullanılabilir):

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

Verimli metin oluşturma:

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

Dinamik diziler:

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

Anahtar-değer eşlemeleri:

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

Dosya işlemleri:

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

Metin okuma:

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

Metin yazma:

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

`a..b` (sonu dahil) ve `a..<b` (sonu hariç) aralık sabitlerinin çalışma zamanı tipi, `onion.Range`. `Iterable[Int]` olduğundan doğrudan `foreach` içinde ve [`Iterable` metotlarıyla](#iterable-methods) çalışır; ayrıca kendine ait birkaç üyesi vardır:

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
### Başka değerlerin aralıkları

İkisi birden `Int` olmayan sınırlar bir `onion.Interval` sınıfı verir:

| Yazılan | Tip | `foreach` içinde |
|---|---|---|
| `1L..n` (`Long` yanındaki bir `Int` genişletilir) | `Interval.Longs` | evet |
| `'a'..'z'` | `Interval.Chars` | evet |
| `from..to`, iki `LocalDate` | `Interval.Days` | evet, birer gün |
| `0.0..<1.0` | `Interval.Doubles` | hayır |
| başka herhangi bir `Comparable` tipinden iki değer | `Interval[T]` | hayır |

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 01-31, 02-01
(from..<from.plusDays(15)).step(7)      // once a week: a List of 01-30, 02-06, 02-13
(from..<from.plusDays(15)).size         // 15
0.5 in 0.0..<1.0                        // true
"m" in "a".."n"                         // true: any Comparable
```

- Hepsinde `start()`, `end()`, `isInclusive()`, `isEmpty()` ve `in` işlecinin çağırdığı `contains(x)` vardır.
- `foreach` ile gezilebilenlerde ayrıca `size`, `step(n)` ve aşağıdaki metotlar bulunur.
- Aralarında sıra olmayan sınırlar, örneğin `1.."x"`, E0000 olur.
- Derleyici bunlar için `Interval::longs`, `Interval::doubles`, `Interval::chars`, `Interval::days` ve `Interval::of` metotlarını çağırır. `Interval::of(a, b, true)`, `a..b` demektir; `false` sonu dışarıda bırakır.

<!-- en: a485820ff8 -->
## Lazy

`xs.lazy`, herhangi bir `Iterable` değerlerini, bir sonraki istendiğinde birer birer verir (`onion.Lazy`). Bir adım yavaşsa, değerler çoksa veya sonları yoksa bunu kullanın:

```onion
val hit = (1..1000).lazy.map { id -> id * id }.find { n -> n > 50 }   // 64, after 8 steps
Lazy::iterate(1) { n -> n * 2 }.takeWhile { n -> n < 100 }.toList     // [1, 2, 4, 8, 16, 32, 64]
val fib = Lazy::iterate(new Pair(0, 1)) { (a, b) -> new Pair(b, a + b) }.map { (a, _) -> a }
fib.take(6).toList                                                    // [0, 1, 1, 2, 3, 5]

var page = 0
val rows = Lazy::generate { page++; if page > 3 { null } else { [page, page * 10] } }.flatMap { p -> p }
rows.toList                                                           // [1, 10, 2, 20, 3, 30]
```

- Başka bir `Lazy` veren ve henüz hiçbir iş yapmayan adımlar: `map`, `filter`, `filterNot`, `mapNotNull`, `flatMap`, `take`, `drop`, `takeWhile`, `dropWhile`, `distinct`, `chunked`, `zip`, `onEach`.
- İşi `foreach` ve bir `Iterable` üzerindeki öteki bütün metotlar yapar, her seferinde baştan. `toList` sonucu saklar.
- `Lazy::iterate(first) { x -> next }` sonsuzdur. `Lazy::generate { ... }` ilk `null` değerinde biter. `Lazy::of(xs)`, `xs.lazy` ile aynıdır.
- Sonu olmayan birinden yalnızca yanıtı olan şeyleri isteyin: `take(n)`, `find`, `first`, `any`. `toList` veya `sum` hiçbir zaman dönmez.

<!-- en: cd2c65da63 -->
## Iterable metotları

Her `Iterable` değerinin sahip olduğu metotlar: bir aralık, bir `Deque`, `m.values()`, bir `List`, bir `Set`. Prelude'de Onion ile yazılmışlardır ve import gerektirmezler. Alıcı `null` olmamalıdır. `onion.Iterables` sınıfının yerini aldılar: bkz. [1.0'a geçiş](../migration/pre-1.0.md).

```onion
val r = 1..5
r.toList()                                  // [1, 2, 3, 4, 5]; a new mutable List
r.map((x: Int) -> x * 2)                    // [2, 4, 6, 8, 10]; a new mutable List
r.filter((x: Int) -> x % 2 == 0)            // [2, 4]; a new mutable List
r.foldl(0, (acc: Int, x: Int) -> acc + x)   // 15; the start value when there are no elements
r.exists((x: Int) -> x > 4)                 // true if at least one element is accepted
r.forAll((x: Int) -> x > 0)                 // true if every element is accepted (true when empty)
```

- `foldl` soldan sağa gider: `f(f(f(init, x1), x2), x3)`.
- `exists` ve `forAll`, yanıtı belirleyen ilk elemanda durur.
- `null` döndüren bir yüklem `filter`, `exists` ve `forAll` içinde `false` sayılır.
- Sondaki lambda da çalışır: `r.map { x -> x * 2 }`, `r.foldl(0) { acc, x -> acc + x }`.

<!-- en: 02b1369ce9 -->
### Gruplama, sıralama ve diğerleri

Bunlar aynı adlı `List` metodunun yaptığını yapar. Alıcı olduğu gibi kalır.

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

`maxBy`, `minBy`, `find`, `first`, `last` ve `reduce` burada `T?` döndürür: böyle bir eleman yoksa null. `take`, `takeWhile` ve `first` gerekenden fazlasını okumaz.

Doğal sırası olan elemanlar sıralanabilir, sayıların ortalaması alınabilir. Hiç eleman yoksa `min` ve `max`, `NoSuchElementException` fırlatır; `average` ise `0.0` olur:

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

Null olabilen elemanlar ve bir tablonun satırları:

```onion
val found: List[Int?] = [1, null, 3]
val known: List[Int] = found.filterNotNull()    // [1, 3]
[[1, 2], [3, 4]].transpose()                    // [[1, 3], [2, 4]]; rows of different lengths throw
```

<!-- en: 649832d2be -->
### Bir List veya Set üzerinde `map`, `filter` ve `toList`

`List` ve `Set` kendi `map`, `filter` veya `toList` metotlarına sahiptir. Bir çağrının hangisine ulaşacağı, alıcının bildirilen tipine bağlıdır:

| Bildirilen tip | `map`, `filter` | `toList` |
|---------------|-----------------|----------|
| `Set`, `HashSet`, `TreeSet`, başka bir Set sınıfı | yeni bir `Set` | yeni bir `List` |
| Geri kalan her şey: `List`, `ArrayList`, `Range`, `ArrayDeque`, `Iterable`, ... | yeni bir `List` | yeni bir `List` |

<!-- en: e20263a5ab -->
### Bir koleksiyon metodu, değiştirebileceğiniz yeni bir koleksiyon döndürür

Bu, bir değer üzerinde çağrılan her koleksiyon metodu için geçerlidir: `xs.take(2)`, `m.keys()`, `s.union(t)`. Alıcı hiç değişmez. İç içe sonuçlar da (`groupBy`, `partition`, `zip`, `chunked`) yeni ve değiştirilebilirdir.

```onion
val xs: List[Int] = [1, 2, 3]
val ys = xs.map { x -> x * 2 }
ys.add(8)                           // ys is [2, 4, 6, 8]; xs is unchanged
```

- **Java'nın kendi değişmez fabrikaları istisnadır.** Onların döndürdüğü değiştirilemez.
- **Salt okunur bir sonuç için** onu sarmalayın: `java.util.Collections::unmodifiableList(xs.take(2))`.

`exists`, `forAll` ve `foldl` her alıcı için aynıdır.

<!-- en: d371f72d27 -->
### `fold`, `reduce` ve `foldl` sizin verdiğiniz değerden başlar

`xs.fold(init, f)`, `xs.reduce(init, f)` ve `foldl` sonucu ya başlangıç değeridir ya da `f` tarafından döndürülmüş bir değerdir. Başlangıç değeri null olmayan bir ilkel değerse ve lambda yalnızca ilkel değerler döndürüyorsa sonuç null değildir; onu bir `Int` değişkenine atamak `[W0015]` vermez:

```onion
val total: Int = xs.fold(0) { a, b -> a + b }        // no warning
val t: Int = keys.fold(0) { a, k -> m.get(k) }      // [W0015]: Map.get can return null
```

`null` döndüren bir lambda yine `[W0012]` alır, null olabilen bir başlangıç değeri (`Int?`) ise önceki gibi `E0070` olur. `[W0015]` şunlar için kalır: `m.get(k)` gibi bir Java değeri döndüren lambda, lambda olmayan bir fonksiyon değeri ve `Objects::requireNonNullElse` gibi diğer genel statik metotlar.

<!-- en: d9ec230867 -->
### Bir List'i sıralama

```onion
val xs: List[Int] = [3, 1, 2]
xs.sort()                             // [1, 2, 3]; a new mutable List, xs is unchanged
xs.sort((a, b) -> b - a)              // xs is now [3, 2, 1]: java.util.List's own method, in place
val ys = xs.sort((a, b) -> a - b)     // [E0000]: that method returns void
```

- `xs.sort()` elemanların doğal sırasını kullanır. Elemanlar `Comparable` olmalıdır: `[new Object()].sort()` bir derleme hatasıdır.
- Bir anahtara göre sıralı kopya için `xs.sortedBy { x -> key }` kullanın.

<!-- en: 6106aa0628 -->
## Option modülü

`onion.Option` ile sağlanır.

- `Option::some(value)` / `Option::none()` / `Option::of(value)`
- `opt.isDefined()` / `opt.isEmpty()` / `opt.get()` — `get()`, `None` üzerinde `NoSuchElementException` fırlatır
- `opt.getOrElse(defaultValue)` / `opt.orElseGet(() -> default)` / `opt.orNull()`
- `opt.orElseThrow()` / `opt.orElseThrow(() -> customException)`
- `opt.orElse(otherOption)`
- `opt.map(f)` / `opt.flatMap(f)` / `opt.filter(predicate)` / `opt.forEach(action)`
- `opt.contains(value)` / `opt.exists(predicate)`
- `opt.fold(() -> ifEmpty, v -> ifPresent)` — tek bir değere indirger
- `opt.toList()` — sıfır veya bir elemanlı liste

<!-- en: 49fd21b570 -->
## Result modülü

`onion.Result` ile sağlanır.

- `Result::ok(value)` / `Result::err(error)`
- `Result::ofNullable(value, errorIfNull)` / `Result::trying(operation)`
- `Result::all(results)`: bütün değerleri sırayla içeren `Ok` veya ilk `Err`: `Result::all(lines.map(parse))`
- `res.isOk()` / `res.isErr()` / `res.get()` / `res.getError()` — `get()`, `Err` üzerinde; `getError()`, `Ok` üzerinde istisna fırlatır
- `res.map(f)` / `res.mapError(f)` / `res.flatMap(f)` / `res.toOption()`
- `res.getOrElse(default)` / `res.orElseGet(() -> default)` / `res.orNull()`
- `res.getOrThrow()` / `res.getOrThrow(e -> customException)` — hatayı (`Throwable` değilse sarmalayarak) veya eşlenen istisnayı fırlatır
- `res.forEach(action)` / `res.forEachError(action)`
- `res.fold(e -> ifErr, v -> ifOk)` — tek bir değere indirger
- `res.recover(e -> value)` / `res.recoverWith(e -> otherResult)` — bir `Err` sonucunu kurtarır
- `res.exists(predicate)` / `res.toList()`
- Duruma göre eşleştirin: `case o: Result.Ok` / `case e: Result.Err`, ardından incelenen değerin tip argümanlarıyla `o.value()` / `e.error()`; iki durumu da içeren bir `match` eksiksizdir (bkz. [İç içe Java tiplerini eşleştirme](../guide/control-flow.md#matching-nested-java-types)). `Option.Some`/`Option.None` ve `Outcome.Ok`/`Outcome.Bad` aynı biçimde eşleşir.

<!-- en: fd906bcfc4 -->
## Future modülü

`onion.Future` ile sağlanır. Eşzamansız hesaplamaları temsil eder.

<!-- en: 53885aa99e -->
### Future oluşturma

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

Sıfır veya negatif bir gecikme hemen tamamlanır; bu yüzden `Future::delay(deadline - Timing::millis())` son an geçtikten sonra da güvenlidir.

**Java 21 veya sonrasında `Future::async` görevlerinin her birinin bir sanal iş parçacığı vardır.** On binlerce görev aynı anda bekleyebilir ve bir görev, kendi başlattığı diğerlerini `await` ile bekleyebilir.

- Java 21 öncesinde görevler, çekirdek başına bir iş parçacığını paylaşır. Orada birbirini bekleyen görevleri az tutun veya bir `Concurrent::pool` kullanın.
- `ONION_JAVA_OPTS=-Donion.future.virtualThreads=false` paylaşılan iş parçacıklarına geri döner.
- `Future::delay`, hiçbir sürümde beklerken iş parçacığı tutmaz.

<!-- en: b949229f49 -->
### Dönüştürme metotları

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
### Hata işleme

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
### Geri çağrılar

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
### Engelleyen işlemler

```onion
val f: Future[Int] = Future::successful(42)

f.await()              // Block and get result (throws on failure)
f.awaitTimeout(5000L)  // Block with timeout in ms
f.getOrElse(0)         // Get result or default on failure
```

<!-- en: 8dcb41015d -->
### Süre sınırı

`f.timeout(limit)`, `f` zamanında sonuç vermezse `TimeoutException` ile başarısız olan bir Future'dır. `awaitTimeout` metodunun tersine hiçbir şeyi engellemez, bu yüzden yanıt zincirin içinde verilebilir:

```onion
val price: Future[Int] = Future::async { askShop() }
  .timeout(duration"2s")          // or timeout(2000L), in milliseconds
  .recover { e -> 0 }
```

Görevin kendisi durdurulmaz. Yalnızca sonucu artık beklenmez.

<!-- en: aa8c88ab94 -->
### Durum sorguları

```onion
f.isCompleted()  // true if done (success or failure)
f.isSuccess()    // true if completed successfully
f.isFailure()    // true if completed with error
```

Bunlar **engellemez**: future'ın *o anki* durumunu bildirirler; hâlâ çalışan bir future hem `isSuccess()` hem `isFailure()` için `false` verir. Sonucu beklemek için `isFailure()` metodunu tekrar tekrar yoklamak yerine `await()`/`getOrElse()` (veya `onSuccess`/`onFailure`/`recover`) kullanın.

<!-- en: 0c0dba28b0 -->
### Future'ları birleştirme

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
### Dönüşümler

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
### do gösterimi desteği

Future, eşzamansız adımları sırayla birleştirmek için do gösterimiyle çalışır:

```onion
val result: Future[Int] = do[Future] {
  x <- Future::async { fetchA() }
  y <- Future::async { fetchB(x) }
  yield x + y
}
```

<!-- en: 9a0e5bb037 -->
## Rand modülü

`onion.Rand` ile rastgele sayı üretme yardımcıları.

<!-- en: fd0b8e8a06 -->
### Rand::nextInt / nextLong / nextDouble / nextBoolean

Rastgele sayılar üretir:

```onion
val randomInt: Int = Rand::nextInt()            // Random Int
val randomLong: Long = Rand::nextLong()         // Random Long
val randomDouble: Double = Rand::nextDouble()   // 0.0 to 1.0
val randomBool: Boolean = Rand::nextBoolean()   // Random Boolean
```

<!-- en: 260ca54a1c -->
### Rand::nextInt (sınırlı)

Bir aralıkta rastgele tam sayı üretir:

```onion
val dice: Int = Rand::nextInt(6) + 1      // 1 to 6
val percent: Int = Rand::nextInt(100)     // 0 to 99
val d20: Int = Rand::nextInt(1, 21)       // 1 to 20 (min, exclusive max)
```

`max` aralığa dahil değildir; `a..<b`, Java'nın `ThreadLocalRandom` sınıfı ve Kotlin'in `Random.nextInt(from, until)` metodu gibi. Böylece `Rand::nextInt(0, xs.size)`, `xs` için geçerli bir indekstir. `max` değeri dahil olan `OnionMath` içindeki `randomInt` kaldırıldı (bkz. `docs/migration/pre-1.0.md`).

<!-- en: 5ccd910845 -->
### Rand::nextLong (sınırlı)

Bir aralıkta rastgele long üretir:

```onion
val bigId: Long = Rand::nextLong(1000000L)   // 0 to 999999
```

<!-- en: 5ef452e222 -->
### Rand::nextDouble (sınırlı)

```onion
val small: Double = Rand::nextDouble(10.0)         // 0.0 to 10.0
val ranged: Double = Rand::nextDouble(1.0, 2.0)    // 1.0 to 2.0
```

<!-- en: d933328eb5 -->
### Rand::choice

Bir listeden rastgele bir eleman seçer:

```onion
val colors: List[String] = ["red", "green", "blue"]
val picked: String = Rand::choice(colors)
```

<!-- en: ad08dd44ae -->
### Rand::shuffle

Bir listenin karıştırılmış kopyasını verir:

```onion
val cards: List[String] = ["A", "B", "C", "D"]
val shuffled: List[String] = Rand::shuffle(cards)
```

<!-- en: 9f6d727c0c -->
### Rand::sample

Bir listeden, yerine koymadan, `n` farklı rastgele eleman seçer:

```onion
val deck: List[String] = ["A", "B", "C", "D", "E"]
val hand: List[String] = Rand::sample(deck, 3)   // 3 distinct cards
```

`choice`, `shuffle` ve `sample` son argüman olarak bir `java.util.Random` alır. Aynı tohumla her çalıştırmada aynı seçimi yaparlar:

```onion
val random = new java.util.Random(42L)
val order = Rand::shuffle(["A", "B", "C"], random)
```

<!-- en: 125e1f55e5 -->
### Rand::uuid

Rastgele bir UUID metni üretir:

```onion
val id: String = Rand::uuid()   // e.g. "3fa85f64-5717-4562-b3fc-2c963f66afa6"
```

<!-- en: 439935e02b -->
### Rand::token

Sıfırlama bağlantısı veya API anahtarı için kimsenin tahmin edemeyeceği bir gizli değer oluşturur:

```onion
val token: String = Rand::token()      // 43 characters, safe in a URL; 256 random bits
val short: String = Rand::token(16)    // from 16 random bytes, the least it accepts
```

<!-- en: a84aa96b84 -->
## Assert modülü

`onion.Assert` ile test doğrulamaları. Başarısızlıkta `AssertionError` fırlatır.

<!-- en: 281ddcbb66 -->
### Temel doğrulamalar

```onion
Assert::isTrue(x > 0)
Assert::isFalse(list.isEmpty())
Assert::equals(expected, actual)
Assert::notEquals(a, b)
```

Her birinin, son argüman olarak özel bir hata iletisi alan bir aşırı yüklemesi de vardır:

```onion
Assert::isTrue(x > 0, "x must be positive")
Assert::isFalse(hasErrors, "must not have errors")
Assert::equals(expected, actual, "expected and actual should match")
Assert::notEquals(a, b, "a and b should differ")
```

Çok satırlı metinlerde `Assert::equals` hangi satırların farklı olduğunu gösterir:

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
### Null doğrulamaları

```onion
Assert::notNull(result)
Assert::isNull(errorMessage)
```

Bunlar da özel bir hata iletisi kabul eder:

```onion
Assert::notNull(result, "result must not be null")
Assert::isNull(errorMessage, "errorMessage should be null")
```

<!-- en: 444763b0ee -->
### Açıkça başarısız kılma

```onion
if invalidState {
  Assert::fail("Should not reach here")
}
```

<!-- en: 88e3f657bb -->
## Timing modülü

`onion.Timing` ile zaman ölçme yardımcıları.

<!-- en: a906f44dcf -->
### Geçerli zamanı alma

```onion
val startNanos: Long = Timing::nanos()     // High-precision (System.nanoTime)
val startMillis: Long = Timing::millis()   // Wall clock (System.currentTimeMillis)
```

<!-- en: 1c33f4b282 -->
### Geçen süreyi ölçme

```onion
val start: Long = Timing::nanos()
// ... some operation ...
val elapsedNs: Long = Timing::elapsedNanos(start)      // Elapsed in nanoseconds
val elapsedMs: Double = Timing::elapsedMs(start)       // Elapsed in milliseconds (double, sub-ms precision)
val elapsedMillis: Long = Timing::elapsedMillis(start) // Elapsed in milliseconds since a Timing::millis() start
```

<!-- en: 8e9a6bc8b7 -->
### Süreyi biçimlendirme

```onion
val nanos: Long = 1234567890L
val formatted: String = Timing::formatNanos(nanos)   // "1.23s"
// Output formats: "123ns", "45.67us", "12.34ms", "1.23s"

val millis: Long = 125000L
val formattedMs: String = Timing::formatMillis(millis)  // "2m5s"
// Output formats: "500ms", "1.23s", "2m30s"
```

<!-- en: 209b21562f -->
### Uyku

```onion
Timing::sleep(1000L)        // Sleep for 1000 milliseconds
Timing::sleepNanos(500000L) // Sleep for 500,000 nanoseconds
```

Sıfır veya negatif bir süre hemen döner; bu yüzden `Timing::sleep(deadline - Timing::millis())` son an geçtikten sonra da güvenlidir.

<!-- en: 21faf9bec4 -->
### Bir fonksiyonun çalışma süresini ölçme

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
## Log modülü

Standart hataya, her biri zamanı ve düzeyiyle günlük satırları yazar (`onion.Log`).

```onion
Log::info("listening", ["port": 8080])
Log::warn("slow answer", ["ms": 1240, "path": path])
Log::error("could not save " + id, e)      // the stack trace follows
Log::debug("cache: " + cache)              // hidden unless asked for
```

```text
2026-12-22T09:25:23.120+09:00 INFO  listening port=8080
```

Her düzey bir ileti ya da bir ileti ile alanlardan oluşan bir `Map` alır. `warn` ve `error` bir istisna da alır; `error` alanları ve istisnayı birlikte alabilir.

Neyin gösterileceğini ortam belirler, böylece programın değişmesi gerekmez:

| Değişken | Değerler | Varsayılan |
|---|---|---|
| `ONION_LOG` | `debug`, `info`, `warn`, `error`, `off` | `info` |
| `ONION_LOG_FORMAT` | `text`, `json` (satır başına bir nesne) | `text` |

- `Log::setLevel("debug")` ve `Log::setFormat("json")` aynısını programdan yapar ve önceliklidir.
- `Log::isEnabled("debug")` bir satırın gösterilip gösterilmeyeceğini söyler. Pahalı işi atlamak için kullanın.
- İletideki veya alandaki satır sonu `\n` olarak yazılır; böylece dışarıdan gelen metin sahte satır oluşturamaz.
- JSON'da satırın kendi anahtarları `time`, `level`, `message` ve `error`'dır. Bu adlardan birini taşıyan alan `field.<name>` olarak yazılır.

<!-- en: ba6138c321 -->
## Strings modülü

Metin yardımcıları (`onion.Strings`, kendiliğinden içe aktarılır):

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

Büyük/küçük harf ve inceleme yardımcıları:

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

Bir metnin dört metodu düzenli ifade sabiti alır:

```onion
Strings::matches("a1", re"\w+")                       // true: the whole text; also "a1".matches(re"\w+")
Strings::findAll("a1b22", re"\d+")                    // ["1", "22"]
Strings::replaceAll("a1b22", re"\d+", "#")            // "a#b#"; `$1` is the first group
Strings::replaceAll("a1b22", re"\d+", (m) -> "<" + m[0] + ">")   // "a<1>b<22>"
```

Karakterlerin kendi denetimleri vardır: `c.isDigit()`, `c.isLetter()`, `c.isLetterOrDigit()`, `c.isWhitespace()`, `c.isUpperCase()`, `c.isLowerCase()`, `c.toUpperCase()`, `c.toLowerCase()` ve `'7'` karakterinin değerini `Int` olarak veren `c.digit()` (rakam değilse -1). `'a'.code()` 97'dir.

Biçimlendirme ve parçalama:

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

Bozuk girdide `NumberFormatException` (`"not an integer: \"abc\""`) fırlatan ayrıştırma; kuralları aşağıdaki null güvenli biçimlerle aynıdır ve `"42".toInt()` olarak da çağrılabilir:

```onion
Strings::toInt("42")
Strings::toLong("100")
Strings::toDouble("3.14")
```

Null güvenli ayrıştırma (istisna fırlatmak yerine `null` veya yedek değer döndürür):

```onion
Strings::toIntOrNull("42")               // 42, or null if not an int
Strings::toLongOrNull("100")
Strings::toDoubleOrNull("3.14")
Strings::toIntOr("nope", 0)              // 0
```

`toDoubleOrNull` yalnızca düz ondalık veya bilimsel gösterimdeki bir sayıyı kabul eder (`3.14`, `-2.5e10`); `1d`, `0x1p3`, `NaN` ve `Infinity` gibi Java sabit biçimleri `null` verir.

Bunların çoğu aynı zamanda metnin metodudur: `s.capitalize()`, `s.padLeft(8, '0')`. Java'nın `String` sınıfında aynı adı taşıyan bazı metotlar vardır. Değer üzerindeki çağrı Java'nınkini çalıştırır:

| Değer üzerindeki çağrı | Yaptığı | `Strings::` biçimi |
|---|---|---|
| `s.split(",")` | düzenli ifade alır, `String[]` verir, sondaki boş alanları atar | düz metin alır, `List` verir, onları korur |
| sonu aşan `s.substring(10)` | istisna fırlatır | `""` verir |
| `s.lines()`, `s.chars()` | Java stream'i verir | `List` verir |
| `s.repeat(-1)` | istisna fırlatır | `""` verir |
| `s.isBlank()` | U+2003 gibi her Unicode boşluğunu boş sayar | yalnızca `trim()` metodunun attıklarını sayar |
| `s.isEmpty()`, `s.trim()`, `s.contains(x)`, `s.startsWith(x)`, `s.endsWith(x)`, `s.indexOf(x)`, `s.lastIndexOf(x)`, `s.replace(a, b)`, `s.equalsIgnoreCase(x)` | `s` Java'dan geldiyse ve `null` ise `NullPointerException` fırlatır | `null` değerini boş veya eksik metin sayar |

`parts.join("-")`, `null` elemanı `null` olarak yazar. `Strings::join(parts, "-")` onun için `NullPointerException` fırlatır.

<!-- en: ca51fe9223 -->
## Files modülü

Dosya G/Ç (`onion.Files`). Metin her JDK ve platformda UTF-8 olarak okunup yazılır; `Files::readText(path, charset)` ve `Files::writeText(path, content, charset)` başka bir kodlama için `java.nio.charset.Charset` alır:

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

Yol yardımcıları: dosya adları, üst dizinler, birleştirme ve uzantılar:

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
### Dosyaları izleme

`Files::watch(path)`, bir dizinde altındaki her şeyle birlikte veya tek bir dosyada, hangi dosyaların değiştiğini söyler:

```onion
Files::watch("src") { changes ->       // runs for each group of changes, and does not return
  println("changed: " + changes)       // changed: [main.on, util/text.on]
}
```

Eylem verilmezse, siz istediğinizde bekleyen bir `FileWatcher` verir:

```onion
try (val watcher = Files::watch("src")) {
  val changes = watcher.next()         // waits; the changed files, sorted
  val more = watcher.next(1000L)       // an empty list when nothing changes in a second
}
```

- Liste, eklenen, değişen veya silinen dosyaları içerir; adlar `Files::walk` içindeki gibidir.
- Birlikte kaydedilen dosyalar tek bir listede gelir.
- Noktayla başlayanlar dışarıda bırakılır: `.git`, bir düzenleyicinin takas dosyaları.
- `watcher.close()`, başka bir iş parçacığının `next()` çağrısını boş bir listeyle sonlandırır.
- Ağ sürücüsünde ve bir kapsayıcıya bağlanmış dizinde de çalışır. Dosyalara saniyede yaklaşık on kez, çok dosya varsa daha seyrek bakar.

<!-- en: 477fe20f4b -->
## Resources modülü

Onion'ın şema önekli metin sabitlerinin arkasındaki giriş noktaları (`onion.Resources`). Varsayılan statik import listesinde yer alır; bu yüzden bu fabrika fonksiyonlarının hepsi, arkasında durdukları sabitler gibi, sınıf adı yazılmadan çözümlenir:

```onion
Resources::file(path)                  // same as file"path" / file(path), a FileResource
Resources::http(url)                   // same as http"url" / http(url), an HttpResource
Resources::re(pattern)                 // same as re"pattern" / re(pattern), a compiled Pattern
Resources::duration(text)              // same as duration"text" / duration(text), a java.time.Duration
```

`file"x"`, `file("x")` çağrısına açılır; değişken bir yol için doğrudan fonksiyon biçimi kullanılır (`file(pathVariable)`). Sabit ve fonksiyon tam olarak eşdeğerdir. `http"…"` / `http(url)` ve `re"…"` / `re(pattern)` için de aynıdır.

`duration"1h30m"`, `w`, `d`, `h`, `m`, `s` ve `ms` birimleriyle yazılan bir süredir. Süre olmayan bir sabit derleme hatasıdır (E0131). Dışarıdan gelen metin için, istisna fırlatmak yerine `null` veren `Format::parseDuration` kullanılır. Şunlar süre alır:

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

`file"…"` sabitinin arkasındaki nesne (dinamik biçimi: `file(path)`), `onion.Resources::file` tarafından döndürülür. Bir yolu, o tek dosyanın okuma ve yazma işlemleriyle bir araya getirir; ayrıştırma adımını hangi okuma metodunu çağırdığınız belirler:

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

Yukarıdaki sabit metotlar, bir dosyanın ne olarak okunabileceğini sınırlar. `read(shape)` bu sınırı kaldırır: ayrıştırma adımı verdiğiniz `Shape[T]` değerinden gelir ve bir okuma hatası, dosyanın yolunu ortaya çıkan `Defect` içine taşır (böylece *hangi dosya* olduğunu söyler):

```onion
val o: Outcome[Config] = file"app.json".read(shape)     // Outcome[T], not an exception
```

`readLossless(shape)` kayıpsız karşılığıdır: ayar merceğinin okuyan yarısı. `Lossless::edit`/`render` ile birlikte, yorumları, boşlukları ve anahtar sırasını koruyarak tek bir değeri yerinde yeniden yazar:

```onion
val lossless: Outcome[Lossless[Config]] = file"app.conf".readLossless(shape)
```

`eachLine(shape)` her satırda bir değer okur. Hem ayrıştırılan satırları hem ayrıştırılamayanların `Defect` değerlerini, her biri dosyadaki kendi satırıyla, saklar:

```onion
val results: List[Outcome[Row]] = file"data.log".eachLine(shape)
```

<!-- en: 3c6d2b71f4 -->
## Json modülü

JSON ayrıştırma ve yazma (`onion.Json`). Ara gösterim, düz Java `Map`/`List`/skalerleridir (`String`/`Long`/`Double`/`Boolean`/`null`):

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

Düz `getString`/`getInt`/`getLong`/`getDouble`/`getFloat`/`getBoolean`/`getShort`/`getByte`, anahtar eksikse veya tipi yanlışsa `null` olan kutulanmış bir değer döndürür; bunu doğrudan null olamayan bir ilkel değişkene atamak `NullPointerException` fırlatır. `getStringOr`/`getIntOr`/ `getLongOr`/`getDoubleOr`/`getFloatOr`/`getBooleanOr(obj, key, default)` ise açık bir yedek değerle ilkel değer döndürür:

```onion
val obj = Json::parse("{}")
Json::getIntOr(obj, "missing", 42)     // 42, no NPE
Json::getStringOr(obj, "name", "anon") // "anon"
```

`Json::value` sarmalayıcısında eksik bir anahtar veya sınır dışı bir indeks istisna fırlatmaz, null tutan bir `Value` verir. Böylece `v["users"][99]["name"]` gibi bir zincir, siz dönüştürene kadar güvenlidir; zincirin sonunda `asString()`/`asInt()`/vb. `null`/`0`/`false` döndürür. `asInt()`/`asLong()`, kesirli (`3.7`) veya tipin aralığı dışındaki bir sayı için de `0` verir; asla kırpılmış veya başa sarmış bir sayı vermez. `Value` ayrıca `isNull()` (alttaki değer `null` muydu?), `size()` (dizi veya nesne için eleman sayısı, aksi halde `0`) ve `raw()` (alttaki `Map`/`List`/skaler/`null`) metotlarına sahiptir.

`Json::parseOrNull(json)`, `Json::parse(json)` gibi davranır, ama bozuk girdide `Json.JsonParseException` fırlatmak yerine `null` döndürür. Ayrıştırma hatası ayrıca ele alınacak bir hata değil de yalnızca başka bir "yok" durumuysa kullanışlıdır:

```onion
val obj = Json::parseOrNull("not json")   // null, no exception
```

İç içelik 512 düzeyle sınırlıdır. Daha derin girdi `Json.JsonParseException` ("Nesting too deep") olur; `parseOrNull` onun için `null` döndürür.

Bozuk girdi hatasını ele almak istediğinizde `Json.JsonParseException`, alışılmış `message()` metoduna ek olarak `getPosition()` taşır: ayrıştırmanın girdide durduğu karakterin konumu:

```onion
try {
  Json::parse("{bad json")
} catch e: Json.JsonParseException {
  IO::println(e.message() + " at offset " + e.getPosition())
}
```

`Json::asObject(obj)` ve `Json::asArray(obj)`, düz `Map`/`List` gösterimi üzerinde güvenli tip dönüşümleridir: çalışma zamanı tipi uyuyorsa argümanı `Map`/`List` olarak, uymuyorsa `null` döndürürler. `Json::get`, `Json::parse` veya `Json::parseOrNull` bir `Object` döndürdüğünde ve üzerinde dolaşmak için Map/List görünümü gerektiğinde işe yararlar:

```onion
val obj = Json::parse("{\"tags\": [\"a\", \"b\"]}")
val tags = Json::asArray(Json::get(obj, "tags"))   // List, or null if "tags" wasn't an array
```

<!-- en: 0e54a302f9 -->
## Yaml modülü

YAML 1.2'yi yapılandırma dosyalarında kullanıldığı biçimiyle okur ve yazar (`onion.Yaml`). Değerler `Json` ile aynıdır: bir eşleme `LinkedHashMap`, bir dizi `ArrayList` olur, skalerler aynı Java tiplerine karşılık gelir. `Long` sınırını aşan bir tam sayı `BigInteger` olur.

| Okudukları | Örnek |
|---|---|
| İç içe eşlemeler ve diziler | `services:` ve altında `web:`, `- name: a` |
| Parantezli koleksiyonlar, birden çok satırda da | `[a, b]`, `{x: 1}`, dolayısıyla JSON da |
| Blok metinler | `run: \|` satır sonlarını korur, `>` satırları birleştirir; arkalarına gelen `-` ve `+` da çalışır |
| Çapalar, takma adlar ve birleştirmeler | `&base`, `*base`, `<<: *base` |
| Tek akışta birden çok belge | `Yaml::parseAll` |

Okuyamadığı şey, satırı belirtilen bir hatadır, asla sessizce kaybolan veri değildir: bir etiket (`!!str 5`, `!Ref x`), bir anahtar üzerindeki çapa, anahtar olarak bir eşleme veya dizi, iki kez yazılmış bir anahtar ve tek bir skalerden oluşan bir belge.

<!-- en: 263ecad1bc -->
### Yaml::parse

```onion
val data = Yaml::parse("name: Alice\nage: 30\ntags: [admin, dev]\n") as Map[String, Object]
println(data["age"])                     // 30, a Long
println(data["tags"])                    // [admin, dev], an ArrayList
val text = Yaml::parse(Files::readText("compose.yaml"))
val same = file"compose.yaml".yaml()     // the same, shorter
```

`Yaml::parse` tek belge okur; ikincisi hatadır. Boş metin boş bir map verir. `Yaml::parseAll(text)` hepsini bir `List` içine okur ve içinde hiçbir şey olmayan belgeyi atlar:

```onion
val manifests = Yaml::parseAll("kind: Service\n---\nkind: Deployment\n")   // two maps
```

| Değer | Tip |
|---|---|
| hiçbir şey, `null`, `~` | `null` |
| `true`, `false` | `Boolean` |
| `42`, `-7` | `Long` |
| `3.14`, `1e3` | `Double` |
| `"..."` | `String`; `\n` ve `\u00e9` gibi kaçış dizileriyle |
| `'...'` | `String`, olduğu gibi; `''` tek bir `'` demektir |
| diğer her şey | `String` |

- Boşluktan sonraki `#` yorum başlatır, ama tırnak içinde başlatmaz: `a: 1 # note` 1 sayısıdır, `b: 'q # no'` ise `q # no` metnidir.
- Bir anahtar da aynı biçimlerde tırnağa alınabilir: `'a: b': 1` satırının anahtarı `a: b` olur.
- YAML olmayan bir metin `Yaml.YamlParseException` fırlatır; `getLine()` 1'den başlayan satır numarasıdır. `Yaml::parseOrNull(text)` bunun yerine `null` verir.

```onion
try {
  Yaml::parse("no colon here")
} catch e: Yaml.YamlParseException {
  IO::println(e.message() + " at line " + e.getLine())
}
```

<!-- en: 395609b69d -->
### Yaml::stringify

Bir `Map` veya `List` yazar. İç içe olan iki sütun içeri girer, boş olan `{}` veya `[]` olur:

```onion
val service: Map[String, Object] = ["image": "nginx", "ports": ["80:80"], "env": ["DEBUG": true]]
println(Yaml::stringify(service))
// image: nginx
// ports:
//   - "80:80"
// env:
//   DEBUG: true
```

Geri okunduğunda başka bir şeye dönüşecek bir anahtar veya metin tırnağa alınır: içinde `:` veya `#` olan, sayıya ya da boolean'a benzeyen, `[` veya `*` gibi bir göstergeyle başlayan. En üst düzeyde bir skaler, `null`, NaN veya sonsuz `IllegalArgumentException` fırlatır.

<!-- en: 658cbd029b -->
### Gidiş dönüş garantisi

`Yaml::parse(Yaml::stringify(m))`, `Yaml::parse` sonucu olan her `Map` veya `List` için `m` değerine eşittir. `derive!(Yaml)` içeren bir record için `fromYaml(toYaml(v)) == v`.

<!-- en: 420b91fc2a -->
### `derive!(Yaml)` ile kullanım

`derive!(Yaml)`, düz bir record'a `toYaml` ve `fromYaml` kazandırır; `fromYaml` uymayan bir metin için `null` verir. Bkz. [Record'lar — derive!](specification.md#derive-record-serde-derivation).

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val cfg = new ServerConfig("localhost", 8080, false)
val yaml = cfg.toYaml()
// "host: localhost\nport: 8080\ndebug: false\n"

val cfg2 = ServerConfig::fromYaml(yaml)   // ServerConfig? — null on parse/convert failure
```

- `fromYamlList(text)` bir record listesi okur. Uymayan elemanı atlar.
- `derive!(Json, Yaml)` iki biçimi de verir:

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

val u = new User("ko", 3)
val viaJson = User::fromJson(u.toJson())   // == u
val viaYaml = User::fromYaml(u.toYaml())  // == u
```

<!-- en: b30db183f3 -->
## Toml modülü

`onion.toml`, `Cargo.toml` ve `pyproject.toml` dosyalarının biçimi olan TOML 1.0'ı okur ve yazar (`onion.Toml`). TOML 1.1'in ekledikleri de okunur; örneğin birden çok satıra yayılan satır içi tablo.

| TOML | Onion |
|---|---|
| tablo, satır içi tablo | `LinkedHashMap[String, Object]` |
| liste, `[[tables]]` | `ArrayList[Object]` |
| metin, tam sayı, kayan noktalı sayı, boolean | `String`, `Long`, `Double`, `Boolean` |
| tarih, saat, ikisi birden, saat farkıyla ikisi birden | `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime` |

```onion
val data = Toml::parse("title = \"x\"\n[server]\nport = 8080\n")
val server = data["server"] as Map[String, Object]
println(server["port"])                     // 8080, a Long
val project = file"onion.toml".toml()       // reads a file
```

- TOML olmayan bir metin `Toml.TomlParseException` fırlatır; `getLine()` satır numarasıdır. `Toml::parseOrNull(text)` bunun yerine `null` verir.
- Bir dosyayı, her yanlışı bildirerek record'lara okumak için [`shape doc = toml`](../guide/shapes.md) kullanın.

`Toml::stringify(table)` bir `Map` yazar. İç içe map'ler `[tables]`, map listeleri `[[tables]]` olur:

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

TOML'da null yoktur. Değeri `null` olan bir girdi atlanır, listedeki bir `null` ise `IllegalArgumentException` fırlatır.

<!-- en: dc1c197032 -->
## Xml modülü

Bir besleme, bir fatura veya bir `pom.xml` gibi XML'leri okur ve yazar (`onion.Xml`).

```onion
val feed = Xml::parse("<feed><item id=\"1\"><title>First</title></item></feed>")
foreach item in feed.all("item") {
  println("" + item.attribute("id") + ": " + item.textOf("title"))     // 1: First
}
val pom = file"pom.xml".xml()                   // reads a file, in the encoding it names
```

`Xml::parse` kökü, yani bir `Xml.Element` verir:

| Metot | Verdiği |
|---|---|
| `e.name()` | `svg:rect` örneğindeki gibi önekiyle birlikte ad |
| `e.attribute(name)`, `e.attributes()` | Tek bir öznitelik (veya `null`), ya da hepsinin bir `Map` koleksiyonu |
| `e.child(name)` | Doğrudan içerideki, bu adı taşıyan ilk eleman veya `null` |
| `e.children()`, `e.children(name)` | Doğrudan içerideki elemanlar; hepsi ya da bu adı taşıyanlar |
| `e.all(name)` | İçeride, ne kadar derinde olursa olsun, bu adı taşıyan her eleman |
| `e.text()` | İçerideki metnin tamamı |
| `e.textOf(name)` | `child(name)` metni veya `null` |
| `e.nodes()` | Doğrudan içerideki elemanlar ve metinler, sırayla |

XML yazmak için elemanlar oluşturun. Bir öznitelik veya düğüm herhangi bir değer olabilir; `&` ve `<` kaçış dizisine çevrilir:

```onion
val order = new Xml.Element("order", ["id": 7], [new Xml.Element("note", ["fast & safe"])])
println(Xml::stringify(order))      // <order id="7"><note>fast &amp; safe</note></order>
println(Xml::pretty(order))         // the same over several lines
```

- Bir yabancıdan gelen XML'i okumak güvenlidir. `Xml::parse`, metnin adını verdiği bir dosyayı veya adresi asla açmaz ve metnin tanımladığı varlıkları (entity) reddeder.
- XML olmayan bir metin `Xml.XmlParseException` fırlatır; `getLine()` satır numarasıdır. `Xml::parseOrNull(text)` bunun yerine `null` verir.
- `Xml::parseBytes(bytes)`, baytları belgenin adını verdiği kodlamayla okur; örneğin Shift_JIS.
- `Xml::escape(text)`, bir programın kendi birleştirdiği XML için metindeki özel karakterleri kaçış dizisine çevirir.
- Yorumlar ve işleme yönergeleri atlanır.

<!-- en: 522157c278 -->
## Config modülü

Ayarları JSON'dan noktalı yollarla okur; ortam değişkenleri bunları geçersiz kılabilir (`onion.Config`). YAML veya TOML için [`Yaml`](#yaml-module) veya [`Toml`](#toml-module) kullanın:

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

Bir yol nesnelerin ve listelerin içinden geçer. İçindeki sayı, listedeki indekstir:

```onion
val config = Config::parseJson("{\"users\": [{\"name\": \"Alice\"}, {\"name\": \"Bob\"}]}")
Config::getString(config, "users.0.name", "unknown")   // "Alice"
```

Yapılandırma yalnızca ayrıştırılmış JSON değil, herhangi bir `Map` ve `List` olabilir. Map sabitiyle veya Java'nın `HashMap` sınıfıyla kurulan bir map aynı biçimde çalışır.

Eksik bir anahtar, sınır dışı bir indeks ve başka tipte bir değer hep varsayılanı verir. Sayı metotları, metin olarak yazılmış bir sayıyı da okur. `hasPath` bir yolun var olup olmadığını söyler:

```onion
Config::hasPath(config, "database.host")   // true / false
```

`getEnv` bir ortam değişkenini okur. `getWithEnvOverride` bir yolu okur, ama değişken ayarlıysa o kazanır:

```onion
Config::getEnv("PORT", "3000")
Config::getWithEnvOverride(config, "database.host", "DB_HOST", "localhost")
```

`Config::env`, birkaç değişkeni JSON shape'ine göre bir record'a okur:

```onion
record Settings(databaseUrl: String, workers: Int = 4) { shape doc = json }

val settings = Config::env(Settings::doc())   // DATABASE_URL and WORKERS
```

- Bir alan skaler, tarih, enum veya `BigDecimal` olabilir; liste veya record olamaz. Yalnızca `T?` olan veya varsayılanı bulunan bir alan eksik olabilir; boş bir değişken ayarlanmamış sayılır.
- Eksik olan veya uymayan her değişkenin adını bir `IllegalStateException` verir.
- `Config::env(shape, variables)`, testler için, bunun yerine bir map okur.

<!-- en: 3779ad846f -->
## Csv modülü

RFC 4180'e uygun, bağımlılıksız CSV okuma ve yazma (`onion.Csv`, kendiliğinden içe aktarılır). Tırnaklı alanlar, içlerindeki virgüller ve satır sonları ile çift yazılmış tırnaklar işlenir. Kapanmamış tırnaklı bir alan, girdinin kalanını yutmak yerine, tırnağın açıldığı satırı belirten bir `IllegalArgumentException` fırlatır.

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
## Hash modülü

Kriptografik özetler ve sağlama toplamları (`onion.Hash`). Her biri bir metnin UTF-8 baytlarının özetini alır ve küçük harfli onaltılık bir özet döndürür.

```onion
Hash::sha256("password")   // 64-char hex
Hash::sha512(text)         // 128-char hex
Hash::md5(text) / Hash::sha1(text)   // checksums / interop (not collision-safe)
Hash::crc32("123456789")   // "cbf43926", the checksum in a ZIP; it finds accidents, not forgeries
```

Bir dosyanınkiler gibi baytların özetini oldukları gibi almak için `...Bytes` biçimlerini kullanın. Özetleri, dosya UTF-8 metin olmasa bile `sha256sum` ile aynıdır:

```onion
Hash::sha256Bytes(Files::readBytes("photo.jpg"))   // 64-char hex
Hash::crc32Bytes(Files::readBytes("photo.jpg"))    // 8 hex digits
Hash::md5Bytes(bytes) / Hash::sha1Bytes(bytes) / Hash::sha512Bytes(bytes)
```

Parola için bunun yerine şu ikisini kullanın. Bilerek yavaştırlar ve her parolaya tuz eklerler:

```onion
val stored = Hash::password("open sesame")       // the text to keep
Hash::checkPassword("open sesame", stored)       // true; false when stored is null
```

Webhook'ların yaptığı gibi bir iletiyi ortak anahtarla imzalamak için `Hash::hmacSha256(key, text)` kullanın. İmzaları `Hash::same` ile karşılaştırın; iki metin nerede farklı olursa olsun aynı süreyi alır:

```onion
def isFromPartner(body: String, signature: String, key: String): Boolean =
  Hash::same(Hash::hmacSha256(key, body), signature)
```

`Hash::hmacSha256Bytes(key, bytes)` ham baytları ham bir anahtarla imzalar.

Her özet aynı zamanda `String` üzerinde yerleşik bir uzantı metodudur; bu yüzden statik çağrı yerine metot zinciri olarak yazılabilir:

```onion
"password".sha256()        // same as Hash::sha256("password")
"x".base64Encode().sha256().substring(0, 8)   // chains with Codec below
```

`Hash::sha256(text)` ve diğer özetler `null` metni boş metin sayar.

<!-- en: f990c6bc26 -->
## Codec modülü

Metin kodlama ve çözme (`onion.Codec`): Base64, onaltılık ve URL/yüzde biçimi.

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

Bir resminkiler gibi baytlar için her biçimin `Bytes` ile biten bir çifti vardır:

| Bayttan metne | Metinden bayta |
|---|---|
| `Codec::base64EncodeBytes(bytes)` | `Codec::base64DecodeBytes(text)` |
| `Codec::base64UrlEncodeBytes(bytes)` | `Codec::base64UrlDecodeBytes(text)` |
| `Codec::hexEncodeBytes(bytes)` | `Codec::hexDecodeBytes(text)` |

- `base64Decode` boşlukları atlar; böylece bir dosyanın sonundaki satır sonu veya `base64` komutunun 76 sütunluk satırları olduğu gibi çözülür. Baştaki bayt sırası işareti ("UTF-8 with BOM" olarak kaydedilmiş dosya) de atlanır.
- Bir çözücüye verilen bozuk girdi, sorunu adlandıran bir `IllegalArgumentException` fırlatır; örneğin `invalid Base64 character '!' at index 10` (görünmez veya ASCII dışı bir karakter `U+00A0` gibi gösterilir) ya da `invalid % escape at index 3 in "100%zz"`.

Bunlar da `String` üzerinde yerleşik uzantı metotlarıdır:

```onion
"Hello".base64Encode().base64Decode()   // "Hello"
"Hi".hexEncode()
"4869".hexDecode()
"a b&c".urlEncode()
s.urlDecode()
```

<!-- en: 532ef96087 -->
## Url modülü

Metin yapıştırmadan parçalarına ayrılan ve yeniden kurulan bir web adresi (`onion.Url`).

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

| Çağrı | Sonuç |
|---|---|
| `Url::parse(text)` | Adres; metin, şeması ve ana makinesi olan bir adres değilse `null` |
| `Url::of(text)` | Aynısı, ama `IllegalArgumentException` fırlatır |
| `u.scheme()`, `u.path()`, `u.fragment()` | Diğer parçalar. `path` kaçış dizileriyle kalır |
| `u.query()`, `u.queryAll(name)` | Sorgu, `Map` olarak; yinelenen bir adın her değeri |
| `u.child(name)` | Sorgusuz olarak bir basamak aşağısı. Addaki `/` kaçış dizisine çevrilir; `..` reddedilir |
| `u.withPath(path)`, `u.withFragment(text)` | Başka bir yol veya parça (fragment) |
| `u.withQuery(name, value)`, `u.addQuery(name, value)`, `u.withoutQuery(name)` | Bir sorgu değerini değiştirir, ekler veya kaldırır |
| `u.resolve(link)` | O sayfadaki bir bağlantının nereye gittiği |

Bir `Url` asla değişmez: bunların her biri yeni bir tane verir. `Http` modülüne metin olarak geçirin: `Http::get(u.toString())`.

<!-- en: b5a6d5288a -->
## Crypt modülü

Bir metni veya baytları iki tarafın da elinde olan bir anahtarla şifreler (`onion.Crypt`, AES-256-GCM).

```onion
val key = Crypt::newKey()                       // make it once, keep it in the environment
val hidden = Crypt::encrypt(key, "4111-1111")   // "v1.l40MPCTK..."
Crypt::decrypt(key, hidden)                     // "4111-1111"
```

- `Crypt::decrypt`, anahtar başkaysa veya metnin tek bir karakteri değiştirilmişse `null` verir.
- `Crypt::encrypt` her çağrıda başka bir metin verir; böylece eşit iki gizli değer eşit görünmez.
- Sonuçta yalnızca harfler, rakamlar, `.`, `-` ve `_` bulunur. Bir çereze, URL'ye veya sütuna uygundur.
- Baytlar için `Crypt::encryptBytes(key, bytes)` ve `Crypt::decryptBytes(key, hidden)` kullanın.
- Anahtar olmayan bir metin `IllegalArgumentException` fırlatır.
- Bir kişinin oturum açtığı parola için `Hash::password` kullanın. Geri çevrilemez.

<!-- en: 9c08332662 -->
## Stats modülü

Bir sayı listesi üzerinde sayısal toplulaştırma (`onion.Stats`). `sum`, eleman tipi için kesindir; diğerleri `List[Int]`, `List[Long]` veya `List[Double]` kabul eder ve çift duyarlıkla çalışır.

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

`sum`; `Int`, `Long`, `Double`, `Float`, `BigInteger` ve `BigDecimal` listelerinde çalışır (`onion.typeclass.Numeric` aracılığıyla). `Int` ve `Long` taşmada `ArithmeticException` fırlatır, `BigDecimal` kesindir ve `null` eleman atlanır. Başka eleman tipli bir liste (`Short`, `Number`) E0119 olur; `xs.sumBy { x -> x.doubleValue() }` yazın. `Int` listesinin `Double` toplamı için `(xs.sum() as Double)` yazın.

`xs.min()` ve `xs.max()` başka metotlardır; listenin kendisine aittir. Eleman tipini verirler ve boş listede `NoSuchElementException` fırlatırlar. `Stats::min` ve `Stats::max` bir `Double`, boş listede ise `0.0` verir:

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.min()             // 10   (Int — the list's own min, not onion.Stats::min)
Stats::min(xs)       // 10.0 (Double, and 0.0 rather than a throw for [])
```

<!-- en: 09e6753e9f -->
## Format modülü

Yerel ayardan bağımsız, okunaklı biçimlendirme (`onion.Format`): basamak ayırıcıları, ondalıklar, boyutlar ve süreler. Tam sayıda binlik ayırıcı için `Format::integer` kullanın; `Format::number` bir `Double` değerini gruplar ve sabit sayıda ondalığa yuvarlar.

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

Bir metnin içinde biçimi iki noktadan sonra yazın. `printf` biçimidir, ama `%` olmadan:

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

| Harf | Ne için |
|---|---|
| `f`, `e`, `%` | herhangi bir sayı; `%` 100 ile çarpar |
| `d`, `x`, `X`, `o` | tam sayılar; başka her sayı `IllegalArgumentException` fırlatır |

`Format::number(price, ",.2f")`, bir değişkende tutulan biçimle aynısını yapar. Yerel ayar ne olursa olsun ondalık işareti hep `.` olur.

Her biri, sayısal alıcısı üzerinde yerleşik bir uzantı metodudur (`integer`/`bytes`/`duration`/`ordinal` için `Long`, `number`/`fixed`/`percent` için `Double`):

```onion
(1536L).bytes()                   // "1.5 KB"
(3661L).duration()                // "1h 1m 1s"
(21L).ordinal()                   // "21st"
(0.756).percent(1)                // "75.6%"
(3.14159).fixed(2)                // "3.14"
```

<!-- en: 9afda27306 -->
## Text modülü

Konsolda metin düzeni (`onion.Text`): sözcük kaydırma, girinti ve hizalı tablolar.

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

`wrap` ve `table`, genişliği terminal sütunuyla ölçer: tam genişlikli bir karakter (Japonca, Çince, Korece) iki sayılır. `wrap` boşluklarda ve tam genişlikli karakterlerin arasında da böler; böylece boşluksuz metin de kaydırılır:

```onion
Text::wrap("吾輩は猫である。名前はまだ無い。", 10)
// ["吾輩は猫で", "ある。名前", "はまだ無", "い。"]
```

Kapanış noktalaması (`。`, `」`) asla satır başına gelmez, açılış parantezi (`「`) asla satır sonunda kalmaz. Korece sözcükleri boşlukla ayırır, bu yüzden Korece bir sözcük asla bölünmez: `Text::wrap("나는 학교에 갑니다", 10)` sonucu `["나는", "학교에", "갑니다"]` olur.

Her biri, alıcısı üzerinde yerleşik bir uzantı metodudur (`wrap`/`indent`/`dedent` için `String`, `table` için `List`):

```onion
"a long sentence ...".wrap(40)    // List of wrapped lines
"a\nb".indent("> ")                // "> a\n> b"
[["Name", "Dept"], ["Alice", "Eng"]].table()
```

<!-- en: 0033bf8ce0 -->
## Proc modülü

Betikler için süreç çalıştırma (`onion.Proc`):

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

Her komut kabuk olmadan doğrudan çalışır: boru, yönlendirme veya `&&` içeren tek bir metin yorumlanmadan, olduğu gibi işletim sistemine geçirilir. Kabuk söz dizimi için kabuğu açıkça çalıştırın: `Proc::capture("sh", "-c", "ls | wc -l")`.

`Proc::command`, argümanlarından fazlasına ihtiyaç duyan bir komut kurar:

```onion
val sorted = Proc::command("sort", "-r")
  .input("b\na\n")              // its standard input; without it, the input is empty
  .env("LC_ALL", "C")           // on top of the inherited variables; null removes one
  .dir("/tmp")                  // working directory
  .timeoutSeconds(5)            // or timeoutMillis(n)
  .run()                        // or capture() or exec(), as above
```

- Her adım yeni bir komut döndürür; bu yüzden biri saklanıp yeniden çalıştırılabilir.
- Süre sınırını aşan bir komut, başlattığı süreçlerle birlikte durdurulur. O durumda `run()` ve `exec()` istisna fırlatır. `capture()` ise `timedOut()` değeri doğru olan bir sonuç döndürür.

Çalıştırmanın iki yolu daha vardır ve bunlar sonu beklemez:

```onion
val status = Proc::command("make", "test").eachLine { line -> println("> " + line) }

try (val api = Proc::command("node", "api.js").start()) {
  println(Http::get("http://localhost:3000/health"))
}                                       // stopped here
```

- `eachLine`, standart çıktının her satırı geldikçe bloğu çalıştırır ve çıkış kodunu döndürür. Bloktan gelen bir istisna komutu durdurur.
- `start()` bir `Proc.Running` döndürür: `isRunning()`, `pid()`, `await()` (çıkış kodu), `stop()` ve `timedOut()`. `stop()` komutun başlattığı süreçleri de bitirir ve beş saniye sonra geride kalanları zorla sonlandırır.
- `start { line -> ... }` ayrıca bloğu standart çıktının her satırı için başka bir iş parçacığında çalıştırır: bir sunucunun "listening" yazmasını orada bekleyin.
- Standart hata konsola gider; `start()` ile başlatılanın standart çıktısı da öyle.

<!-- en: a8fa4fa521 -->
## Args modülü

Komut satırı argümanlarını ayrıştırma (`onion.Args`):

```onion
val parsed = Args::parse(args)
parsed.flag("verbose")                  // --verbose
parsed.option("out", "a.out")           // --out path (with default)
parsed.option("out")                    // --out path, or null if absent
parsed.intOption("level", 3)              // default only when absent; "--level x" throws
parsed.positional()                     // List of non-option arguments
```

`flag`/`option` metotlarını `positional()` metodundan önce çağırın: `--name value` bir seçenek ya da bir bayrak ve ardından bir konumsal argüman olabilir; buna sorduğunuzda karar verilir. Daha önce okunan bir `positional()` sonucunda o değer eksik olur.

<!-- en: 15efa2a1fc -->
## Cli modülü

En üst düzeydeki `def main(...)` ve `tool` bildirimlerinin argümanlarını okumak için kullandığı modül (`onion.Cli`; bkz. [Tool'lar ve Yetenekler](../guide/tools.md)). Argümanları elle okumak için yukarıdaki `Args` modülünü kullanın. `Cli`, üretilen kodla aynı kuralları isteyen bir betik içindir:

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

Bir bayrak girdisi hem kendi adıyla hem kebab-case yazımıyla eşleşir; böylece `"makeSample?"`, `--make-sample` ve `--makeSample` kabul eder.

`Cli::tryParse(args, specString)` bir `Outcome[String[]]` döndürür. Ne bir şey yazar ne de programdan çıkar.

<!-- en: 33da8b06c7 -->
## Koleksiyon metotları

Bir liste, küme, map ve dizi şu metotlara import olmadan sahiptir:

```onion
xs.map { x -> x * 2 }.filter { x -> x > 0 }
people.sortedBy { p -> p.age() }        // a new List, youngest first
people.sortedBy { p -> [-p.age(), p.name()] }   // oldest first, then by name
```

Anahtar bir List veya `Pair` ise parça parça karşılaştırılır. null anahtar en başta gelir.

Bir dizi `List` verir; `Int[]` veya `Byte[]` da öyle: `bytes.map { b -> b & 0xff }` bir `List[Int]` olur.

<!-- en: c6b033e6dc -->
### Koleksiyon oluşturma

| Oluşturulacak | Yazılacak |
|---|---|
| bir liste | `[1, 2, 3]` veya bildirilen bir tiple `[]` |
| bir map | `["a": 1]` veya bildirilen bir tiple `[:]` |
| bir küme | `[1, 2].toSet` veya `new HashSet[Int]()` |
| ardışık tam sayılar | `0..<5` (liste için `(0..<5).toList`) |
| adımlı tam sayılar | `(0..<10).step(2)`, yani `[0, 2, 4, 6, 8]` |
| bir map girdisi | `new AbstractMap.SimpleEntry[String, String]("name", "Alice")` |
| bir diziden liste | `args.toList` |
| değişemeyen bir liste | `Collections::unmodifiableList(xs)` |

Çağrılacak bir `Colls::` sınıfı yoktur. `Colls::map(xs, f)` E0003 olur: `xs.map(f)` yazın.

<!-- en: e802a289f3 -->
### Liste, küme ve map yardımcıları

Her biri bir işlem zincirine eklenir:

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

`contains`, `isEmpty`, `size`, `get`, `containsKey` ve `forEach`, koleksiyonun kendi Java metotlarıdır. Liste Java'dan geldiyse ve `null` olabiliyorsa `xs?.forEach(action)` yazın.

<!-- en: d7d4f5d98b -->
### Gruplara bölme, kayan pencere ve seçiciyle toplulaştırma

Bunlar da bir işlem zincirine eklenir:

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

HTTP istemcisi yardımcıları (Java 11+ HttpClient kullanır).

<!-- en: badaf40bdc -->
### GET istekleri

```
Http::get(url): String
Http::get(url, headers): String    // headers: ["Name1", "Value1", ...]
```

<!-- en: 65b7cc1e2b -->
### POST istekleri

```
Http::post(url, body): String
Http::postJson(url, jsonBody): String    // Sets Content-Type: application/json
Http::post(url, body, headers): String   // headers: as for get
```

<!-- en: 3cc72fd353 -->
### Response nesnesi

```
Http::getResponse(url): Response                  // status/body/headers, instead of just the body
Http::getResponse(url, headers): Response         // headers: as for get
Http::postResponse(url, body): Response
Http::postResponse(url, body, headers): Response
```

`Response`, `status(): Int`, `body(): String` ve `headers(): List` erişim metotlarına (parantezsiz `r.status` aynı metodu çağırır), ayrıca `isOk(): Boolean` (2xx), `isError(): Boolean` (4xx/5xx) ve `header(name): String?` (o başlığın ilk değeri, büyük/küçük harf fark etmez) metotlarına sahiptir. Yalnızca gövde değil, durum kodu veya başlıklar da önemliyse bunları kullanın.

<!-- en: 77893e94cb -->
### İstek kurma

Herhangi bir HTTP metodu, özel başlıklar, gövde ve zaman aşımı için isteği kurup `send()` ile gönderin. `send()` bir `Result[Http.Response, Http.HttpFailure]` döndürür (yukarıdaki Result modülüne bakın) ve iki sonucu birbirinden ayırır:

- **`Ok(response)`**: sunucu yanıt verdi, *durum ne olursa olsun*. 404 veya 500 de bir `Ok` sonucudur; `Response` üzerinde `status`, `isOk()` veya `isError()` değerine bakın.
- **`Err(failure)`**: hiç yanıt gelmedi. Nedenini `Http.HttpFailure` söyler.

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

İki sonuç, duruma göre de eşleştirilebilir. Bağlanan adlar tiplerini `Result` tip argümanlarından alır: `ok.value()` bir `Http.Response`, `no.error()` bir `Http.HttpFailure` olur ve `match` için `case _` gerekmez:

```
Http::request("GET", url).send() match {
  case ok: Result.Ok => IO::println("HTTP #{ok.value().status}")
  case no: Result.Err => IO::println("no response (#{no.error().kind()})")
}
```

Bilinen `Result` birleştiricileri geçerlidir. `fold` iki sonucu tek değere indirger, `map` yanıtın içine uzanır, `do[Result]` ise istekleri zincirler ve yanıt alamayan ilk istekte durur:

```
val line = r.fold((f) -> "no response: #{f.kind()}", (res) -> "HTTP #{res.status}")
val body = r.map { res -> res.body }.getOrElse("")
val both = do[Result] {
  a <- Http::request("GET", urlA).send()
  b <- Http::request("GET", urlB).send()
  yield a.status + b.status
}
```

"Yanıt yok" durumunun programı durdurmasının yettiği bir betik için `sendOrThrow()` kullanın. `Response` döndürür ve özgün istisnayı yeniden fırlatır: `java.net.http.HttpTimeoutException` veya başka bir `java.io.IOException`. `send().getOrThrow()` ise hatanın metnini bir `RuntimeException` içine sarardı.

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

- `kind` şunlardan biridir:
  - `"timeout"`: isteğin zaman aşımı doldu.
  - `"connect"`: bağlantı kurulamadı. Reddedilme, bilinmeyen veya erişilemeyen ana makine, 30 saniyelik bağlantı zaman aşımı ve başarısız TLS el sıkışması buna dahildir.
  - `"io"`: gönderirken veya alırken bağlantı koptu.
- Bağlanma, isteğin zaman aşımı olsun olmasın, 30 saniyeyle sınırlıdır.
- Bir `Request` değişmezdir: her adım yenisini döndürür. Böylece kimlik doğrulama başlıklarını taşıyan bir temel istek paylaşılabilir ve genişletilebilir.
- Programlama hataları sonuç sayılmaz; `send()` sırasında değil, hatayı içeren adımda yine `IllegalArgumentException` fırlatırlar. Bunlar şunlardır:
  - bozuk bir URL veya HTTP metodu
  - null bir başlık adı veya değeri
  - JDK istemcisinin kendi yönettiği bir başlık (`Host`, `Content-Length`, ...)
  - pozitif olmayan bir zaman aşımı
- Kullanıcı girdisi gibi programın dışından gelen bir URL programlama hatası değildir. Önce denetleyin: `if !Http::isUrl(text) { ... }`. Bu yalnızca metne bakar; ana makine yine de kendi ağınızın içinde olabilir.
- Etkiler: kurmak saftır. `send()`/`sendOrThrow()` `net`, `download` ise `net` ve `write` etkisine sahiptir. `--plan`, kurma adımlarını sabit bir URL'ye kadar geri izler ve ana makinesini gösterir (`net api.example.com`).

<!-- en: 8762da3d53 -->
### İkili gövdeler ve indirmeler

```
Http::getBytes(url): byte[]
Http::download(url, path): Long          // streams to disk; returns the size in bytes
response.bytes(): byte[]                 // on any Http.Response
```

- `getBytes` ve `download`, 2xx dışındaki bir durumda `IOException` fırlatır. Bir hata sayfası asla dosya olarak kaydedilmez.
- `download` gövdenin tamamını asla bellekte tutmaz. Dosya ancak hepsi geldiğinde ortaya çıkar; kopan bir bağlantı eski dosyayı olduğu gibi bırakır.
- Başlık gerektiren bir indirme için isteği kurun: `Http::request("GET", url).header("Authorization", "Bearer t").download("report.pdf")`.
- `response.body()`, sunucunun belirttiği karakter kümesiyle çözer; belirtilmemişse UTF-8 kullanır.

<!-- en: 304bc77c80 -->
### Diğer HTTP metotları

```
Http::put(url, body): String
Http::delete(url): String
```

<!-- en: 4e94fc105a -->
### WebSocket istemcisi

`Http::webSocket(url)`, iki tarafın da istediği zaman gönderebildiği bir bağlantı açar:

```onion
import { onion.Http }

try (val socket = Http::webSocket("wss://example.com/feed", ["Authorization", "Bearer t"])) {
  socket.send("subscribe")
  socket.eachText { text -> println(text) }
}
```

| Metot | Yaptığı |
|---|---|
| `send(text)`, `send(bytes)` | bir ileti gönderir |
| `receive()` | sonraki iletiyi metin olarak bekler; bağlantı kapandıysa null |
| `receive(millis)` | o süreden sonra null ile vazgeçer; iki durumu `isOpen()` ayırt eder |
| `receiveBytes()` | sonraki ileti, bayt olarak |
| `eachText { text -> }` | bağlantı kapanana kadar her ileti için çalışır |
| `close()`, `isOpen()`, `closeStatus()` | bağlantıyı bitirir; açık olup olmadığı; karşı tarafın kapatırken verdiği durum |

- Başlıklar isteğe bağlıdır: sırayla adlar ve değerler.
- Bağlantı kurulamaması bir `IOException` olur; sunucu reddettiyse durumu da içerir (`the server answered 404`).
- Kopan bir bağlantı `receive()` metodunun `IOException` fırlatmasına yol açar. Olağan bir kapanış null verir.
- İletiler siz alana kadar sırayla bekler. 1000 bekleyen iletiden sonra gönderen de beklemek zorundadır.

<!-- en: c27a663dfd -->
### URL yardımcıları

```
Http::isUrl(str): Boolean                // an absolute http or https URL
Http::encodeUrl(str): String
Http::decodeUrl(str): String            // same as Codec::urlDecode
Http::buildQuery(params): String        // params: alternating keys and values
Http::buildUrl(baseUrl, params): String // appends "?"/"&" + buildQuery(params)
```

<!-- en: 696d5ce6dd -->
### Örnek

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

`http"…"` sabitinin arkasındaki nesne (dinamik biçimi: `http(url)`), `onion.Resources::http` tarafından döndürülür. Bir URL'yi o tek uç noktanın istek metotlarıyla bir araya getirir; böylece getirme ve ayrıştırma tek bir ifadedir:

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

`read(shape)` uç noktaya GET gönderir ve gövdeyi verdiğiniz `Shape[T]` ile ayrıştırır. Ayrıştırma adımı shape'ten gelir; bir hata (aktarım veya ayrıştırma) bu URL'yi ortaya çıkan `Defect` içine taşır (böylece *hangi uç nokta* olduğunu söyler):

```onion
val o: Outcome[Config] = http"https://api.example.com/config".read(shape)   // Outcome[T], not an exception
```

`eachLine(shape)` uç noktaya GET gönderir ve yanıt gövdesinin her satırından bir değer okur. Hem ayrıştırılan satırları hem ayrıştırılamayanların `Defect` değerlerini, her biri yanıttaki kendi satırıyla, saklar. Aktarım hatası istisna değil, tek bir kusurdur:

```onion
val results: List[Outcome[Row]] = http"https://api.example.com/feed".eachLine(shape)
```

`request(method)`, bu kaynağın URL'siyle başlayan tam `Http::request` kurucusuna geçer. Yukarıdaki sabit metotların karşılamadığı her şey içindir: bir başlık, zaman aşımı, herhangi bir HTTP metoduyla gövde veya yanıtın durumu:

```onion
val res = http"https://api.example.com/x".request("GET")
  .header("Authorization", "Bearer t")
  .timeoutSeconds(5)
  .send()                                // Result[Http.Response, Http.HttpFailure]
```

---

<!-- en: 6d1a0c8fca -->
## DateTime

Epoch milisaniyelerini kullanan tarih ve saat yardımcıları.

<!-- en: 0a1db92965 -->
### Geçerli zaman

```
DateTime::now(): Long              // Current epoch milliseconds
DateTime::nowString(): String      // ISO format (local timezone)
DateTime::nowString(pattern): String
```

<!-- en: b7a8ecfb8a -->
### Ayrıştırma

```
DateTime::parse(isoString): Long
DateTime::parse(dateTime, pattern): Long
```

`parse(isoString)` şunları kabul eder: `2026-11-11`, `2026-11-11T10:00[:00]` (yerel saat dilimi) ve kesin bir an olan, `Z` veya saat farkı içeren bir değer (`2026-11-11T10:00:00+09:00`).

<!-- en: 86885d20b2 -->
### Biçimlendirme

```
DateTime::format(epochMillis): String
DateTime::format(epochMillis, pattern): String
```

<!-- en: 2e46e64276 -->
### Bileşenler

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
### Aritmetik

```
DateTime::addDays(epochMillis, days): Long
DateTime::addHours(epochMillis, hours): Long
DateTime::addMinutes(epochMillis, minutes): Long
DateTime::addSeconds(epochMillis, seconds): Long
DateTime::addMonths(epochMillis, months): Long
DateTime::addYears(epochMillis, years): Long
```

`addDays`, `addMonths` ve `addYears` takvim tarihini kaydırır ve yaz saati değişiminde bile yerel saati korur. `addHours`, `addMinutes` ve `addSeconds` geçen süreyi ekler.

<!-- en: 453bd32ab3 -->
### Karşılaştırma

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
### Oluşturma

```
DateTime::of(year, month, day): Long
DateTime::of(year, month, day, hour, minute, second): Long
DateTime::today(): Long                 // = startOfDay(now())
DateTime::startOfDay(epochMillis): Long
DateTime::endOfDay(epochMillis): Long
```

<!-- en: d7fed8272b -->
### Örnek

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

TCP soketleri. `Http` istek gönderir; bu modül her protokolü konuşur ve bağlantı kabul eder.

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

`Net::connect(host, port, timeoutMillis)`, işletim sisteminin varsayılanını beklemek yerine vazgeçer; o süre, kaybolan bir pakette bir dakika veya daha uzun olabilir.

Bir bağlantı `readLine()` (akışın sonunda null), `readAll()` (UTF-8, karşı taraf kapatana kadar) ve `readBytes()` ile okur; `write(text)`, `writeLine(text)` (satır tabanlı protokollerin beklediği CRLF'yi ekler) ve `writeBytes(bytes)` ile yazar. Her yazma hemen gönderilir; arabellekte bir şey kalmaz. `timeout(millis)` engelleyen bir okumayı sınırlar, `closeWrite()` okumaya devam ederken sonu bildirmek için yalnızca yazma yönünü kapatır, `close()` yinelenebilir ve `conn.isClosed()` bağlantının zaten kapanıp kapanmadığını bildirir.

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

0 numaralı port, işletim sisteminden boş bir port ister ve `port()` seçileni bildirir; böylece bir sunucu, numara seçip boş olmasını ummadan test edilebilir. `"localhost"` adresine bağlanmak onu ağa kapalı tutar; ana makine olarak `null` vermek bütün yerel adreslere bağlar. `accept()` içinde bekleyen bir iş parçacığını serbest bırakmanın yolu dinleyiciyi kapatmaktır; bunun olup olmadığını `listener.isClosed()` bildirir.

`Net::listen(port)` bu son durumun kısa biçimidir: 50'lik varsayılan kuyrukla bütün yerel adreslere bağlanır; `Net::listen(null, port, 50)` ile eşdeğerdir.

Hatalar başarısız olan adresi taşır; böylece Onion'daki bir `catch` yalnızca "connection refused" demek yerine ana makineyi adlandırır.

---

<!-- en: 1568392534 -->
## Server

Onion ile yazılmış, bağımlılıksız bir HTTP/1.1 ve WebSocket sunucusu.

<!-- en: 1151ded1ef -->
### Server::start

```onion
val server = Server::start("localhost", 8080)
server.get("/hello/:name") { req -> Server::text("hi " + req.param("name")) }
server.await()
```

`Server::start(port)` bütün yerel adreslere, `Server::start(host, port)` tek bir adrese bağlanır. 0 numaralı port, işletim sisteminden boş bir port ister; onu `port()` bildirir. `await()` süreç bitene kadar bekletir. `stop()` sunucuyu durdurur; bkz. [Durdurma](#stopping).

<!-- en: 728911f4e7 -->
### Yönlendirme

Bir rota, bir HTTP metodu ve bir yoldur. `:name` olarak yazılan bir bölüm herhangi tek bir bölümle eşleşir; `req.param("name")` onu çözülmüş olarak döndürür:

```onion
server
  .get("/todos/:id") { req -> Server::text("todo " + req.param("id")) }
  .post("/todos") { req -> Server::text(req.body()).withStatus(201) }
  .delete("/todos/:id") { req -> Server::status(204, "") }
```

| Metot | Yönlendirdiği |
|---|---|
| `get`, `post`, `put`, `delete`, `patch` | o HTTP metodu; `get`, HEAD isteğine de yanıt verir |
| `route(method, path, handler)` | `"OPTIONS"` gibi başka herhangi bir metot |
| `handle(path, handler)` | her metot |
| `files(prefix, directory)` | bir dizinin altındaki dosyalar (aşağıya bakın) |
| `spa(directory)` | tek sayfalı bir uygulama: dosyaları ve kendi yönlendirdiği adresler için `index.html` |
| `handleAll(handler)` | başka hiçbir şeyin eşleşmediği her istek |

- **Daha sabit olan rota kazanır.** Hangi sırayla eklenmiş olurlarsa olsunlar, `/todos/new`, `/todos/:id` yerine seçilir.
- **`handleAll` yoksa** bilinen bir yola başka bir metotla gelen istek, `Allow` başlığı taşıyan bir 405, bilinmeyen bir yol ise 404 alır.
- **İstisna fırlatan bir işleyici** 500 verir. Sunucu çalışmaya devam eder.

Yollar bir örüntü gerektiriyorsa `match` ile yönlendirmenin yeri de `handleAll` olur:

```onion
server.handleAll((req) -> req.path() match {
  case re"/users/(\d+)" (id) => Server::json("{\"id\":" + id + "}")
  case "/health" => Server::text("ok")
  case _ => Server::notFound()
})
```

<!-- en: 30ab5ba745 -->
### Statik dosyalar

```onion
server.files("/assets", "public")      // GET /assets/app.css is public/app.css
```

- İçerik tipi uzantıdan belirlenir.
- Bir dizin kendi `index.html` dosyasıyla yanıt verir.
- Dosyalar diskten gönderilir; bu yüzden büyük bir dosya belleği doldurmaz.
- Dizinin dışındaki hiçbir şey sunulmaz: ne `..` ile ne de sembolik bir bağlantıyla.
- `.env` gibi noktayla başlayan bir ad 404 olur. `.well-known` istisnadır.

`files`, `spa` ve `Server::file`, istemcinin gerektirdiğinden fazlasını göndermez:

| İstemci | Aldığı |
|---|---|
| dosyaya zaten sahip (`If-None-Match`, `If-Modified-Since`) | içeriksiz bir 304 |
| bir video oynatıcı veya `curl -C -` gibi bir parça istiyor (`Range`) | o parçayla bir 206, öyle bir parça yoksa 416 |
| aynı anda birkaç parça istiyor | dosyanın tamamı |

- Bir dosya, zamanından ve boyutundan oluşturulan `ETag` ve `Last-Modified` taşır.
- `Cache-Control: no-cache` ile gönderilir: tarayıcı onu saklar, ama her seferinde değişip değişmediğini sorar.
- 1981'den eski tarihli bir dosya bunların hiçbirini almaz. Yinelenebilir derlemeler her dosyaya böyle bir tarih verir; bu tarih sürüm hakkında bir şey söylemez.

Vite derlemesinde olduğu gibi adı içeriğiyle birlikte değişen dosyalarda bu soruyu da ortadan kaldırın:

```onion
server.use { req, next ->
  val answer = next.handle(req)
  if req.path().startsWith("/assets/") && answer.status() == 200 {
    answer.withHeader("Cache-Control", "public, max-age=31536000, immutable")
  } else { answer }
}
```

<!-- en: 12063746ae -->
### Sıkıştırma

Metin, JSON, betikler, SVG ve WebAssembly, kabul eden istemcilere gzip olarak gider. Bu, dosyalar, işleyiciler ve `WebApi` için aynıdır. 1 KiB'tan küçük yanıtlar olduğu gibi gönderilir.

- `server.compress(false)` bunu kapatır.
- `withHeader("Cache-Control", "no-transform")` tek bir yanıtı olduğu gibi bırakır. Bir yanıt hem gizli bir bilgi hem de bir yabancının seçebildiği metin içeriyorsa bunu yapın: sıkıştırılmış uzunluğu gizli bilgi hakkında bir şey ele verir.
- 200 yanıtına `ETag` veya `Last-Modified` koyan bir işleyici de 304'ten yararlanır.

<!-- en: 08b380d1cc -->
### İstek

| Metot | Döndürdüğü |
|---|---|
| `method()`, `path()` | yolda sorgu metni bulunmaz |
| `param(name)` | `:name` ile eşleşen; rotada böyle bir ad yoksa hata |
| `longParam(name)` | aynısı, `Long` olarak; tam sayı olmayan her şey 404 olur |
| `params(shape)` | sorgu parametreleri, `json` shape'ine göre bir record olarak; uymayan 422 olur |
| `params()`, `query()` | sorgu parametreleri, `Map` olarak; ham sorgu metni, yoksa `""` |
| `body()`, `bytes()` | gövde, UTF-8 metin olarak ya da gönderildiği gibi |
| `header(name)`, `headers()` | tek bir başlık veya null; hepsi, `Map` olarak |
| `cookie(name)`, `cookies()` | tek bir çerez veya null; hepsi, `Map` olarak |

Gövde, işleyici çalışmadan önce bütünüyle okunur. 10 MiB'ı aşan bir gövde 413 olur ve hiçbir işleyiciye ulaşmaz. Sınırı `server.maxBodySize(bytes)`, tek bir yolunkini `server.maxBodySize("/videos", bytes)` değiştirir.

<!-- en: 9b7ca06022 -->
### Formlar ve yüklemeler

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

| Metot | Döndürdüğü |
|---|---|
| `form.value(name)`, `form.values(name)`, `form.names()` | bir alanın ilk metni veya null; hepsi; alanların adları |
| `form.file(name)`, `form.files(name)` | bir alanın ilk dosyası veya null; hepsi |
| `upload.saveTo(path)` | hiçbir şey; yeni bir dosya yazar |
| `upload.open()`, `upload.bytes()`, `upload.size()` | içerik, akış olarak veya bellekte; uzunluğu |
| `upload.fileName()`, `upload.contentType()` | istemcinin söylediği. İkisine de güvenmeyin |

- `req.form()`, `multipart/form-data` ve `application/x-www-form-urlencoded` okur. Başka her şey 415 olur.
- **Uzun bir gövde belleği doldurmaz.** 1 MiB'ı aşınca, istek yanıtlandığında silinen geçici bir dosyada bekler. Bütün isteklerin dosyaları boş disk alanının en çok yarısını kaplar.
- `req.open()` herhangi bir gövdeyi akış olarak okur; `req.size()` uzunluğudur.
- Yüklenen dosyayı kendi seçtiğiniz bir adla kaydedin. İstemcinin verdiği ad herhangi bir şey olabilir.

<!-- en: 311acb82b8 -->
### Uzun yanıtlar

`Server::stream` bir gövdeyi parça parça yazar; böylece hiçbir zaman belleğe sığması gerekmez:

```onion
server.get("/numbers.csv") { req ->
  Server::stream("text/csv") { out ->
    foreach i in 1..1000000 { out.write((i + "\n").getBytes("UTF-8")) }
  }
}
```

- İşleyici döndükten sonra yazılır; bu yüzden yavaş bir istemci hiçbir işleyicinin sırasını almaz.
- İstisna fırlatırsa bağlantı kesilir. İstemci böylece gövdenin tam olmadığını anlar.
- `out.flush()` o ana kadar yazılanı gönderir.

<!-- en: e9a6bab46e -->
### Durdurma

`stop()` yeni bağlantı kabul etmez, süren istekleri bekler, sonra kalanları kapatır. Önce beslemeler ve WebSocket'ler kapatılır.

- En çok 5 saniye bekler. Bunu `server.graceSeconds(n)` değiştirir. O zamana kadar bitmeyenler kesilir.
- Süreç SIGTERM veya Ctrl-C aldığında `await()` içindeki bir sunucu aynı biçimde durur.
- `server.onStop { db.close() }` bundan sonra çalışır. Birden çok eylem eklendikleri sırayla çalışır; istisna fırlatan biri günlüğe yazılır ve diğerlerini alıkoymaz.
- Süreyi, sistemin süreci öldürmeden önce tanıdığı sürenin altında tutun: Docker'da 10, Kubernetes'te 30 saniye.

<!-- en: 4ce277ea2e -->
### HTTPS

```onion
val server = Server::startHttps(443, Server::certificate("fullchain.pem", "privkey.pem"))
server.redirectHttp(80)          // sends plain HTTP to HTTPS
server.strictTransport(300L)     // tells browsers to use HTTPS only
```

- Dosyalar certbot, acme.sh ve mkcert araçlarının yazdığı PEM biçimindedir. Parola korumalı bir anahtar reddedilir.
- **Yenilenen bir sertifika yeniden başlatma gerektirmez.** Dosyalara her dakika bakılır. Yenileri okunamadığı sürece eski sertifika kalır ve günlük nedenini söyler.
- TLS 1.3 ve ileri gizlilik sağlayan şifre takımlarıyla TLS 1.2 konuşur.
- **Tarayıcılar HTTP/2'yi kendiliğinden kullanır** ve işleyicileriniz için hiçbir şey değişmez. Tek bağlantı aynı anda 100'e kadar istek taşır. `server.http2(false)` bunu kapatır. WebSocket'ler ve düz HTTP, HTTP/1.1'de kalır.
- `redirectHttp`, diğer porttaki dinleyiciyi döndürür; o da sunucuyla birlikte durur.
- `strictTransport(seconds)` süresi dolmadan geri alınamaz. Kısa bir süreyle başlayın.
- `req.isSecure()` istemcinin HTTPS kullanıp kullanmadığını söyler; kullandıysa `Sessions` çerezini `Secure` olarak işaretler.
- `metrics()`, süresi bitmeden uyarı alabilmeniz için `tls_certificate_expires_timestamp_seconds` içerir.
- Birden çok ad: `Server::certificate(...) + Server::certificate(...)`. Her istemci istediği adın sertifikasını, öyle biri yoksa ilkini alır.

<!-- en: b4bbf416fb -->
### Let's Encrypt sertifikaları

```onion
val server = Server::startHttps(443, Server::letsEncrypt("you@example.com", ["example.com"], "certificates"))
server.redirectHttp(80)          // needed: Let's Encrypt looks here for the proof
```

Sunucu sertifikayı kendisi alır ve süresinin üçte biri kaldığında yeniler.

- Adlar zaten bu makineye çıkmalı ve 80 numaralı port internete açık olmalıdır.
- İlk sertifika gelene kadar, genellikle birkaç saniye, HTTPS bağlantıları reddedilir.
- **Dizini**, burada `certificates`, bir dağıtımdan diğerine **koruyun**. Hesabın anahtarını ve sertifikayı içerir; Let's Encrypt aynı adlar için bir haftada verdiği sertifika sayısını sınırlar.
- Başarısız olursa günlük nedenini söyler. 15 dakika sonra, ardından giderek daha seyrek yeniden dener.
- Yıldızlı bir ad (`*.example.com`) reddedilir: 80 numaralı port onu kanıtlayamaz.
- Bunu çağırmak Let's Encrypt koşullarını kabul etmek demektir.
- `Server::acme(directoryUrl, email, names, directory)` başka bir sertifika otoritesi kullanır. Kendi kurulumunuzu önce Let's Encrypt'in deneme otoritesiyle deneyin: `https://acme-staging-v02.api.letsencrypt.org/directory`.
- Tek adın arkasında birkaç sunucu varsa sertifikayı başka yerden alın ve `Server::certificate` kullanın.

<!-- en: 025b4bf048 -->
### Erişim günlüğü

`server.accessLog()`, yanıtlanan her istek için [`Log`](#log-module) ile bir satır yazar:

```text
2026-12-22T09:25:23.120+09:00 INFO  request id=5f0c2a91b3d4e687 method=GET path=/todos/7 status=200 ms=3 bytes=41 client=127.0.0.1
```

- `ONION_LOG_FORMAT=json`, bir günlük toplayıcısı için her satırı JSON nesnesi yapar.
- 500 veya üstü bir durum uyarıdır; bu yüzden `ONION_LOG=warn` yalnızca onları gösterir.
- Bir işleyiciden gelen istisna, yığın izini ve aynı `id` değerini taşıyan bir hata satırıdır.
- `req.id()`, kendi satırlarınıza koymanız için `id` değerini verir: `Log::info("paid", ["id": req.id()])`. `server.behindProxy(true)` sonrasında, varsa, vekil sunucunun `X-Request-Id` değeridir.
- `cut=true`, yanıt tamamlanmadan istemcinin gittiği anlamına gelir. `refused` satırı, geçerli bir istek göndermeyen bir bağlantıdır.
- Sorgu, başlıklar ve çerezler gizli bilgi içerebileceği için dışarıda bırakılır.

<!-- en: ef024d7ddd -->
### Metrikler

`server.metrics()`, sayıları ve süreleri Prometheus'un okuduğu metin olarak döndürür. Bunu yalnızca izleme sisteminizin erişebildiği bir yerden sunun; örneğin `localhost` üzerindeki ikinci bir sunucudan:

```onion
Server::start("localhost", 9100).get("/metrics") { req -> Server::text(server.metrics()) }
```

| Metrik | Söylediği |
|---|---|
| `http_requests_total` | `method`, `route` ve `status` değerlerine göre yanıtlar |
| `http_request_duration_seconds` | `method` ve `route` değerlerine göre ne kadar sürdüklerinin histogramı |
| `http_requests_refused_total`, `http_requests_cut_total` | bozuk veya yavaş istekler; çok erken giden istemciler |
| `http_requests_in_flight`, `http_requests_waiting` | şu andaki istekler; `maxConcurrent` için bekleyenler |
| `http_connections_open`, `http_websockets_open` | şu andaki bağlantılar |
| `jvm_heap_used_bytes`, `jvm_heap_max_bytes` | bellek |

`route`, `/todos/:id` gibi rotanın örüntüsüdür; bu yüzden seri sayısı asla rota sayısını aşmaz. Dosyalar `(file)`, `spa` sayfaları `(app)`, `handleAll` `(other)`, geri kalan her şey `(none)` olur.

<!-- en: f7dd44497a -->
### Sınırlar

| Sınır | Aşıldığında ne olur |
|---|---|
| aynı anda 64 işleyici; `server.maxConcurrent(n)` değiştirir | sonraki istekler sırasını bekler |
| 10.000 açık bağlantı | yeni bağlantı kapatılır |
| bunların tek istemci için 2500'ü; `server.maxConnectionsPerClient(n)` değiştirir | yeni bağlantı kapatılır |
| isteklerde sınır yoktur; `server.limitRequests(600, 60L)` bir istemciye dakikada 600 istek tanır | `Retry-After` ile 429 |
| istek satırı ve başlıklar için 64 KiB | 431 |
| TLS el sıkışması için 10 sn | bağlantı kapatılır |
| başlıklar için ve aynı bağlantıdaki istekler arasında 30 sn | 408 ya da bağlantı kapatılır |
| bir dakikalık hoşgörüden sonra, saniyede 1000 bayttan yavaş gelen bir gövde | 408 |
| alınmakta olan istek gövdelerinin yığın belleğin (heap) dörtte birini doldurması | 503 |
| daha uzun bir yanıtın bir dakikada 64 KiB'tan azını alan bir istemci | bağlantı kapatılır |

- İşleyiciler çoğunlukla bir veritabanını veya başka bir servisi bekliyorsa `maxConcurrent` değerini yükseltin.
- Yavaş bir istemci bir bağlantıyı tutar, ama asla bir işleyicinin sırasını tutmaz.
- **Java 24 veya sonrasında aynı anda binlerce bağlantının maliyeti düşüktür:** sanal iş parçacıkları alırlar.
  - Kısa işleyiciler de onlarda çalışır. En az bir işlemci her zaman işleyicilerden boş tutulur; böylece uzun bir hesaplama kimseyi bekletmez.
  - `Future::async` gibi başka yerlerdeki hesaplamalar bütün işlemcileri kapladığında, sunucu yaklaşık yarım saniye içinde iş parçacığı ekler.
  - `ONION_JAVA_OPTS=-Donion.server.virtualThreads=false` bunları kapatır. Java 21 ile 23 arasında `=true` açar, ama o zaman `Future::async` içindeki hesaplamalar sunucuyu bekletebilir.
- İstemci, bir IPv4 adresi veya IPv6 /64 ağıdır. Bir ofis veya telefon ağı tek bir adresi paylaşabilir; bu yüzden biraz pay bırakın.
- `server.behindProxy(true)` sonrasında bağlantılar istemciye göre sayılmaz ve `limitRequests`, `X-Forwarded-For` değerine göre çalışır.
- Bağlantı sınırı, siz ayarlamadıkça bu makinenin kendisine uygulanmaz.

<!-- en: 5a48f7bf29 -->
### Yanıt

| Fonksiyon | Yanıt |
|---|---|
| `Server::text`, `Server::json`, `Server::html` | o tipte metinle 200 |
| `Server::bytes(content, contentType)` | baytlarla 200 |
| `Server::file(path)` | diskten gönderilen tek bir dosyayla 200 |
| `Server::notFound()` | 404 |
| `Server::status(code, body)` | diğer her şey |
| `throw Server::failure(code, message)` | bir işleyicinin ne kadar derininden olursa olsun, problem JSON biçiminde bir hata |

`Server::file` tam olarak verilen yolu sunar. Dosyayı istemcinin seçmesi için `files` kullanın.

Yanıtlar değişmezdir; bu yüzden `withStatus`, `withHeader` ve `withCookie` yeni bir yanıt verir:

```onion
val r = Server::json("{\"a\":1}").withStatus(201).withHeader("X-Test", "yes")
```

Yanıt kurmak hiçbir sokete dokunmaz; bu yüzden bir işleyici tek başına test edilebilir: yanıtı `status()`, `body()`, `bytes()` ve `header(name)` ile geri okuyun.

<!-- en: fbaa30d251 -->
### Çerezler

```onion
val signedIn = Server::text("hi").withCookie("sid", token)
val forAnHour = Server::text("hi").withCookie(Server::cookie("sid", token).maxAgeSeconds(3600).secure(true))
val signedOut = Server::text("bye").withoutCookie("sid")
```

- Varsayılan olarak bir çerez tarayıcı kapanana kadar yaşar, her yolu kapsar, `HttpOnly` ve `SameSite=Lax` özelliklidir.
- `Server::cookie` bir `Server.Cookie` döndürür. Adımları `maxAgeSeconds`, `path`, `domain`, `secure`, `httpOnly` ve `sameSite`'tır.
- `req.setCookie(cookie)`, `Response` döndürmeyen bir işleyiciden çerez koyar.
- Değer herhangi bir metin olabilir. Çerezin taşıyamadığı karakterler yüzde kodlamasıyla yazılır, `req.cookie` onları çözer.

<!-- en: f1042f4b6c -->
### WebSocket

`server.webSocket(path) { socket -> ... }`, iki tarafın da istediği zaman gönderebildiği bir bağlantı için rota ekler:

```onion
server.webSocket("/rooms/:id") { socket ->
  if !rooms.contains(socket.param("id")) { throw Server::failure(404, "no such room") }
  socket.send("welcome")
  socket.onText { text -> socket.send("you said " + text) }
  socket.onClose { println("gone") }
}
```

| Metot | Yaptığı |
|---|---|
| `send(text)`, `send(bytes)` | bir ileti gönderir ve hemen döner; yetişemeyecek kadar yavaş bir istemcinin bağlantısı kesilir |
| `onText { text -> }`, `onBytes { bytes -> }` | her ileti için, birbiri ardına çalışır |
| `onClose { }` | bağlantı nasıl biterse bitsin bir kez çalışır |
| `close()`, `isOpen()` | bağlantıyı bitirir; hâlâ ileti alıp almadığı |
| `request()`, `param(name)` | bağlantıyı açan istek |

- İşleyici, bağlantı açılmadan önce çalışır ve `Server::failure` fırlatarak onu reddedebilir.
- Başka bir kaynaktaki (origin) sayfa 403 ile reddedilir, çünkü tarayıcısı kullanıcının çerezlerini de gönderirdi.
- Bir ileti en çok `maxBodySize` değerinin izin verdiği uzunlukta olabilir.
- Bir sayfaya tipli değerler göndermek için, bütün bunları sizin yerinize yapan `WebApi` içindeki `events` metodunu kullanın.

<!-- en: ce1baec548 -->
### Filtreler

`server.use { req, next -> ... next.handle(req) ... }` her isteğin çevresinde çalışır. İlk eklenen en dıştakidir. Bir filtre kendisi yanıt verebilir veya `next` yanıtını değiştirebilir.

<!-- en: f798451c45 -->
### WebApi

`server.api("/api")`, işleyicileri record'larla çalışan bir JSON API'si olan `WebApi` döndürür:

```onion
val api = server.api("/api")
api.get("/todos").returns(Todo::doc().list()) { req -> store.all() }
api.post("/todos").takes(Draft::doc()).returns(Todo::doc()) { req, draft -> store.add(draft) }
api.delete("/todos/:id").runs { req -> store.remove(req.longParam("id")) }
```

| Metot | Yaptığı |
|---|---|
| `get`, `post`, `put`, `patch`, `delete` | bir rota başlatır; onu `takes`, `returns` ve `runs` tamamlar |
| `query(shape)` | `get(path)` ve benzerlerinden sonra: sorgu parametrelerini işleyiciye record olarak verir |
| `events(path, shape)` | bir besleme; `send(value)` dinleyen her sayfaya gönderir, `listeners()` onları sayar. Sondaki `{ req -> ... }`, istisna fırlatarak bir dinleyiciyi reddedebilir |
| `events(path, shape, query)` | tipli sorgu parametreleri gönderen sayfalar için aynısı; denetim `{ req, query -> ... }` biçimindedir |
| `feed.send(value) { page -> ... }` | yalnızca koşulun seçtiği sayfalara gönderir; örneğin `page.param("id")` değerine göre |
| `feed.onOpen { page -> ... }`, `feed.onClose { page -> ... }` | bir sayfa dinlemeye başladığında ve gittiğinde çalışır; `page.send(value)` yalnızca o sayfaya gönderir, `page.request()` onun isteğidir |
| `typescript()`, `javascript()` | tarayıcının istemcisi, tiplerle ve tipsiz |
| `allowOrigin(origin)` | başka bir kaynaktan sunulan uygulamanın API'yi çağırmasına izin verir |

İstemci, önekin altında `client.js` olarak da sunulur. Rehberi: [Web Uygulamaları](../guide/web-apps.md).

<!-- en: 9937bd624b -->
### Sessions

`Sessions[T]`, kimin oturum açtığını bir çerezle hatırlar. `T`, oturumun tuttuğu şeydir; örneğin bir kullanıcının kimliği:

```onion
val logins = new Sessions[String]()
logins.start(req, "ali")                 // signs in, and sets the cookie
val name: String? = logins.find(req)     // null when nobody is signed in
val sure: String = logins.require(req)   // or answers 401
logins.end(req)                          // signs out
```

| Metot | Ayarladığı |
|---|---|
| `lifetimeSeconds(n)` | kullanılmayan bir oturumun ne kadar yaşadığı; ayarlanmazsa iki hafta |
| `cookieName(name)` | çerezin adı; ayarlanmazsa `sid` |
| `secure(true)` | çerezde yalnızca HTTPS arkasında değil, her zaman `Secure` |

Bir depo verilmedikçe oturumlar bellekte tutulur:

- `new Sessions[String](Sessions::database(db))` onları veritabanında tutar; böylece yeniden başlatmada kaybolmazlar.
- `Sessions::database(db, shape)` bir record saklar; üçüncü argüman tablonun adıdır.
- Kendi yazdığınız bir `Sessions.Store` onları başka herhangi bir yerde saklar.

<!-- en: 45b6797439 -->
### RateLimit

`new RateLimit(times, seconds)`, bir şeyin ne sıklıkta denenebileceğini her anahtar için ayrı sayarak sınırlar:

| Metot | Yaptığı |
|---|---|
| `take(key)` | bir denemeyi sayar; bir fazlası `Retry-After` ile 429 olur |
| `tryTake(key)` | aynısı, ama `false` döndürür |
| `clear(key)` | anahtarı baştan başlatır |

`req.clientAddress()` iyi bir anahtardır. `server.behindProxy(true)` sonrasında vekil sunucunun kendi adresi değil, bildirdiği adrestir.

---

<!-- en: b4431a7a99 -->
## Archive

Zip ve gzip (`onion.Archive`). Tar yoktur.

```onion
Archive::zip("out.zip", ["a.txt", "b.txt"])
Archive::zipDir("site.zip", "site")          // keeps paths relative to "site"
val names = Archive::entries("out.zip")      // without extracting
val written = Archive::unzip("out.zip", "extracted")

Archive::gzipFile("big.log", "big.log.gz")   // streams, rather than reading it all in
Archive::gunzipFile("big.log.gz", "big.log") // and the reverse
val bytes = Archive::gunzip(Archive::gzip(text.getBytes()))
```

- **`unzip`, hedef dizinin dışına hiçbir şey yazmaz.** `../../.ssh/authorized_keys` adlı bir girdi ("zip slip" saldırısı) istisna fırlatır ve ileti girdinin adını verir.
- `unzip`, göreli bir `targetDir` için bile mutlak yollar döndürür.
- Girdilerin zamanı sabittir; bu yüzden aynı dosyalar hep aynı baytları verir. Arşivin sağlama toplamı alınabilir ve arşiv önbelleğe konabilir.

---

<!-- en: c0aaf2d667 -->
## Concurrent

İş parçacıkları ve işi güvenle paylaşmaları için gerekenler (`onion.Concurrent`).

Bir havuzda sabit sayıda sıradan iş parçacığı bulunur: aynı anda ne kadar iş çalışacağını sınırlamak için kullanın. Çoğunlukla bekleyen çok sayıda görev için [`Future::async`](#future-module) kullanın.

<!-- en: 711b488ebb -->
### Aynı anda birkaç eleman

`parallelMap`, aynı anda birkaç eleman üzerinde çalışan `map` metodudur:

```onion
val thumbs = files.parallelMap { f -> resize(f) }          // one for each processor
val pages = urls.parallelMap(16) { u -> Http::get(u) }     // at most 16; good for work that waits
```

- Sonuçlar listenin sırasındadır.
- Fonksiyon istisna fırlattığında başka elemana başlanmaz ve o istisna çağırana ulaşır.

<!-- en: defc5db665 -->
### Havuz

```onion
val pool = Concurrent::pool(4)                     // or Concurrent::pool() for one per CPU
val bodies = pool.mapAll(urls, (u) -> Http::get(u))
pool.close()
```

- `mapAll`, hangisi önce biterse bitsin sonuçları **girdinin sırasıyla** verir. Bir eleman başarısız olursa diğerlerini bekler, sonra istisna fırlatır.
- İşiniz bitince havuzu kapatın. Unutulan bir havuz programı ayakta tutmaz.

Bütün API:

- `Concurrent::cpus()` - bu makinede kullanılabilen işlemciler (argümansız `Concurrent::pool()` kendi boyutunu buna göre belirler)
- `pool.size()` - bu havuzun kaç iş parçacığı olduğu
- `pool.submit(f)` - `f` fonksiyonunu bir işçide çalıştırır, `Future` döndürür
- `pool.mapAll(items, f)` - yukarıya bakın
- `pool.close()` - iş kabul etmeyi bırakır ve çalışanı keser
- `pool.awaitClose(timeoutMillis)` - iş kabul etmeyi bırakır ve çalışanı bekler; her şeyin süre içinde bitip bitmediğini döndürür

<!-- en: 93c890d766 -->
### Yinelenen iş

```onion
val cleanup = Concurrent::every(60000L) { store.purge() }   // now, then a minute after each run ends
cleanup.close()                                             // waits for the run in progress
```

- Çalıştırmalar tek bir iş parçacığında yapılır; bu yüzden ikisi asla çakışmaz.
- İstisna fırlatan bir çalıştırma hata olarak günlüğe yazılır, sıradaki yine yapılır.
- `close()` bir çalıştırmayı asla yarıda kesmez. `awaitClose(timeoutMillis)` verilen süreden uzun beklemez ve işin bitip bitmediğini döndürür.
- Gövde `close()` metodunu kendisi çağırabilir: o çalıştırma o zaman sonuncusudur.
- `isClosed()` kapatılıp kapatılmadığını söyler. İş parçacığı bir daemon'dur ve programı ayakta tutmaz.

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

- `acquire` ve `release` yerine `withLock` kullanmayı yeğleyin. Bu ikisi arasındaki kod istisna fırlatırsa kilit alınmış kalır ve diğer iş parçacıkları sonsuza kadar bekler.
- Bir kanalın her zaman sınırı vardır; bu yüzden hızlı bir gönderici belleği dolduramaz. "Hiçbir şey gelmedi" anlamına gelen `null` değerini reddeder.

Bütün API:

- `Concurrent::counter()` / `Concurrent::counter(initial)`
- `counter.get()` / `counter.increment()` / `counter.decrement()` / `counter.add(delta)` / `counter.set(next)`
- `counter.compareAndSet(expected, next)` - değeri yalnızca hâlâ `expected` ile eşitse değiştirir
- `Concurrent::lock()`
- `lock.withLock(body)` - yukarıya bakın
- `lock.acquire()` / `lock.release()` - kilidi elle alır ve geri verir
- `lock.tryAcquire()` - kilidi yalnızca boştaysa alır; alınıp alınmadığını döndürür
- `lock.isHeld()` - kilidin şu anda alınmış olup olmadığı
- `Concurrent::channel(capacity)` - bir `Channel[T]`; `T` tipini bildirilen tiple (`val c: Concurrent.Channel[String] = ...`) veya `Concurrent::channel[String](capacity)` ile belirtin. Belirtilmezse kanal her değeri alır ve `receive()` bir `Object` verir
- `chan.send(item)` / `chan.trySend(item)` - kanal doluyken ilki bekler, ikincisi false döndürür
- `chan.receive()` / `chan.receiveTimeout(timeoutMillis)` - ilki bir şey gelene kadar bekler (kanal kapanıp boşaldıysa null), ikincisi süre dolunca null döndürür
- `chan.size()` / `chan.isEmpty()`
- `chan.close()` / `chan.isClosed()` - yer bekleyen dahil, sonraki göndermeleri reddeder; kuyruktakiler yine alınabilir, sonra `receive()` null döndürür
- `chan.drain()` - şu anda kuyrukta olan her şey; kanalı boş bırakır

---

<!-- en: 6094fc3998 -->
## Retry

Ağ üzerinden bir çağrı gibi ara sıra başarısız olan işi yeniden dener (`onion.Retry`).

```onion
val page = new Retry(3).run { download(url) }        // three tries at most
```

- Son deneme de başarısız olursa onun istisnası fırlatılır.
- İkinci denemeden önce 200 ms, sonra her seferinde iki katı bekler, ama asla 30 saniyeden uzun beklemez.
- Her bekleme rastgele olarak yarısına kadar kısalır; böylece birçok program aynı anda geri gelmez.
- `new Retry(5, 100L)` 100 ms ile başlar. `new Retry(5, 100L, 2000L)` en çok iki saniye bekler.

`onlyIf`, hangi istisnaların bir deneme daha hak ettiğini söyler. Diğerleri hemen fırlatılır:

```onion
val text = new Retry(3).onlyIf((e) -> e is java.io.IOException).run { download(url) }
```

`runUntil`, başarısızlığını döndüren bir çağrı içindir. Son denemeden sonra geleni verir:

```onion
val reply = new Retry(3).runUntil(() -> Http::request("GET", url).send()) { r -> r.isOk() }
```

Yalnızca iki kez çalışması güvenli olanı yeniden deneyin. Bir sipariş, yanıtı gelmese bile ulaşmış olabilir.

<!-- en: 83ca616e75 -->
## Cache

Elde edilmesi yavaş olan sonuçları (`onion.Cache`), belirli sayıda girdiye kadar ve sınırlı bir süre saklar.

```onion
val users = new Cache[Long, String](1000, 60000L)    // 1000 entries, each for a minute
val name = users.get(42L) { loadName(42L) }          // loads it only when it is not there
```

- İş parçacıkları bir önbelleği paylaşabilir. Birkaçı eksik bir anahtarı aynı anda isterse biri yükler, diğerleri onun sonucunu bekler.
- Dolduğunda, en uzun süredir kullanılmayan girdi çıkar.
- Süre verilmeyen `new Cache[K, V](1000)`, bir girdiyi yer açmak için atılana kadar saklar.
- İstisna fırlatan bir yükleme saklanmaz; sonraki `get` yeniden dener.

| Metot | Yaptığı |
|---|---|
| `cache.get(key) { ... }` | Değer; eksikse veya çok eskiyse yüklenir |
| `cache.find(key)` | Değer veya eksikse `null` |
| `cache.put(key, value)` | Bir değer saklar |
| `cache.remove(key)`, `cache.clear()` | Bir anahtarı veya hepsini unutur |
| `cache.size` | Kaç girdi tuttuğu |

<!-- en: 01a17a5ecd -->
## Db

JDBC üzerinden SQL. Sürücü pakete dahil değildir; proje hangisini bildirirse odur:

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

Kimlik bilgisi gerektirmeyen veritabanları (SQLite, H2) için `Db::connect(url)` tek argümanla da kullanılabilir: `Db::connect("jdbc:sqlite:local.db")`, `Db::connect(url, null, null)` demektir.

Değerler her zaman **bağlanır**, asla SQL'e yapıştırılmaz. Bu yüzden `WHERE name = ?` her adla güvenlidir ve metni yanlışlıkla birleştirmenin bir yolu yoktur.

- Bir List, `in (?)` yerini doldurur: `db.query("... WHERE id IN (?)", ids)`, `IN (?, ?, ?)` olur. Boş bir List hiçbir satırla eşleşmez. `not in (?)` için boş bir List ve başka herhangi bir yerdeki List hatadır.
- Bir enum sabiti adıyla yazılır; `queryAs` onu öyle geri okur.

Gövde döndüğünde işlem onaylanır; istisna fırlattığında geri alınır ve istisna yeniden fırlatılır. Gövdenin döndürdüğünü döndürür: `val id = db.transaction { t -> t.insert("...") }`. `Result.Err` döndüren bir gövde de geri alınır ve çağrı o `Err` değerini döndürür. Unutulacak bir `begin`/`commit` çifti yoktur: elle yazılmış bir çiftin arasında istisna fırlatan kod, bağlantıyı açık bir işlemle bırakır ve ilgisiz bir sonraki deyim ona katılır.

Bir satır, seçilme sırasıyla sütun etiketinden değere bir `Map` koleksiyonudur. Etiket kullanıldığı için `SELECT x AS y`, `y` verir. Aynı etiketi taşıyan iki sütun, biri sessizce kaybolmasın diye reddedilir; birine `AS` ile takma ad verin. Sütun adla, büyük/küçük harfe bakılmadan bulunur: H2, `select id` için `ID` bildirir, `row["id"]` yine de onu okur.

<!-- en: dfe5e761c4 -->
### Satırları record olarak okuma

`queryAs` her satırı bir record'a okur; `queryOneAs` ilkini okur veya null döndürür:

```onion
record User(id: Long, name: String, age: Int?, createdAt: java.time.LocalDate)

val users: List[User] = db.queryAs(User::class, "SELECT * FROM users")
val one: User?        = db.queryOneAs(User::class, "SELECT * FROM users WHERE id = ?", 7)
```

- Bir bileşen, büyük/küçük harfe ve `_` işaretine bakmadan aynı adlı sütunu okur: `createdAt`, `created_at` sütununu okur. Diğer sütunlar yok sayılır.
- Sütunu olmayan bir bileşen varsayılan değerini alır: `tags: List[String] = []`.
- Şunlar, sütunu ve bileşeni adlandıran hatalardır: öyle bir sütunun ve varsayılan değerin olmaması, `T?` olmayan bir bileşen için NULL ve tipe uymayan bir değer (bir `Int` için 3000000000).
- Bir bileşen şunlardan biri olabilir: sayı, `String`, `Boolean` (SQLite için 0 ve 1 de geçerlidir), adıyla okunan bir enum, `LocalDate`, `LocalDateTime`, `Instant` veya sürücünün kendi tipi.

<!-- en: 406eb23575 -->
### Bağlantı havuzları

Bir `Conn` tek bir iş parçacığına aittir. Bir sunucu veya birden çok iş parçacığındaki herhangi bir kod için havuz kullanın:

```onion
val db = Db::pool("jdbc:postgresql://localhost/app", "user", "secret", 20)   // at most 20 connections

db.query("SELECT * FROM users")                    // borrows a connection for this call
db.transaction { conn -> conn.update("...") }      // one connection for the whole body
val n = db.withConnection { conn -> conn.queryValue("SELECT 1") }
db.close()
```

- Bir `transaction` veya `withConnection` gövdesinde, size verilen bağlantıyı kullanın. Orada havuz üzerinden yapılan bir çağrı, işlemin dışında ikinci bir bağlantı alır.
- Bütün bağlantılar 30 saniye boyunca kullanımda kalırsa çağrı başarısız olur.
- Boyut verilmezse `Db::pool(url)` ve `Db::pool(url, user, password)` en çok 10 bağlantı tutar.

<!-- en: 87d5b6dded -->
### Şema migration'ları

Bir migration, `Migration` sınıfını genişleten bir sınıftır. Proje, `db/migrate` altındaki her dosyada bir tane tutar; bunları [`onion db:migrate`](../tools/project-cli.md#onion-generate-migration-onion-db) çalıştırır. [Veritabanı rehberi](../guide/database.md#change-the-schema) baştan başlar.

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

`createTable`, anahtar sütunu `id`'yi kendisi ekler. `createTableWithoutId` eklemez.

| `createTable` bloğunda | Sütun |
|---|---|
| `string` (`limit`, varsayılan 255), `text` | metin |
| `integer`, `bigint`, `float`, `decimal` (`precision`, `scale`) | sayılar |
| `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` | veritabanının bunun için kendi tipi |
| `column(name, "tsvector")` | veritabanının yazdığı biçimde yazılan bir tip |
| `references("user")` | `user_id` ve üzerinde bir dizin; `foreignKey = true` kullanıcının var olduğunu denetler |
| `timestamps()` | satır eklendiğinde ayarlanan `created_at` ve `updated_at` |
| `index(["a", "b"])` | sütun değil, bir dizin |
| `foreignKey("boss_id", "users")` | yukarıdaki bir sütunun yabancı anahtarı |
| `primaryKey(["a", "b"])` | `createTableWithoutId` ile oluşturulan bir tablonun anahtarı |

- Her sütun `nullable = false` alır. Çoğu `default = ...` alır; varsayılan olarak verilen `sql("...")` SQL'dir.
- `string`, `integer`, `bigint`, `uuid` ve `column`, `unique = true` alır.

| `change` içinde | Geri alma |
|---|---|
| `createTable`, `createTableWithoutId` | tabloyu siler |
| `renameTable`, `renameColumn` | eski adı geri verir |
| `addColumn(table, name, type, ...)`, `addTimestamps(table)` | sütunu kaldırır |
| `addIndex(table, columns)`, `addReference(table, name)`, `addForeignKey(table, toTable)` | onu kaldırır |
| `removeIndex`, `removeReference`, `removeForeignKey` | verilen seçeneklerle yeniden ekler |
| `removeColumn(table, name, type, ...)`, `dropTable(table) { t -> ... }` | verileri olmadan yeniden oluşturur |
| `changeColumnNull(table, name, nullable)`, `changeColumnDefault(table, name, from, to)` | eskisini ayarlar |
| `reversible { dir -> dir.up { ... }; dir.down { ... } }` | `down` metodunu çalıştırır |
| `removeColumn(table, name)`, `dropTable(table)`, `changeColumn`, `execute(sql)`, `db()` | hiçbir şey değişmeden önce verilen bir hatadır |

Son satır için `change` yerine `up` ve `down` yazın ya da `reversible` kullanın. `db()`, satırları okumak veya değiştirmek için bağlantıdır.

- **Her migration tek bir işlemdir.** Başarısız olduğunda PostgreSQL ve SQLite hepsini geri alır. MySQL, MariaDB ve H2 bir şema değişikliğini geri alamaz: orada her migration'da tek değişiklik tutun.
- **İşlem içinde çalışmayı reddeden bir deyim**, örneğin PostgreSQL'in `CREATE INDEX CONCURRENTLY` deyimi, `override def transactional(): Boolean = false` ile kendi migration'ına konur.
- **`schema_migrations` tablosu** çalıştırılmış sürümleri tutar. Birleştirilen bir dalla gelen, sonuncudan eski bir migration yine çalıştırılır.
- **SQLite bir sütunu değiştiremez** ve var olan bir tabloya yabancı anahtar ekleyemez. `changeColumn`, `changeColumnNull`, `changeColumnDefault` ve `addForeignKey` orada hatadır. MySQL'de `changeColumnNull` yoktur: `changeColumn` kullanın.

Bir program, birlikte derlendiği migration'ları veya kendi içinde tuttuklarını çalıştırır:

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
### Şema ve başlangıç verileri

`db/schema.on`, `Schema` sınıfını genişleten `DbSchema` sınıfını tutar. `onion db:migrate`, `db:rollback` ve `db:migrate:redo` onu veritabanının tablolarından yazar. `db/seeds.on`, `Seeds` sınıfını genişleten kendi `DbSeeds` sınıfınızı tutar.

```onion
db.loadSchema()                            // the tables of db/schema.on, on a Conn or a Pool
db.migrate()                               // only what is newer than the schema
db.seed()                                  // db/seeds.on

new Migrations(conn).schema()              // the source of db/schema.on, from the tables now
```

- **`loadSchema` boş bir veritabanı ister.** Asla tablo silmez.
- **Başlangıç verileri tek bir işlemdir.** `run` içinde `db()` bağlantıdır; `insertOnce(table, key, others)`, `key` sütunlarına sahip bir satır yoksa bir satır ekler.
- **Şemanın içerdikleri:** tablolar, sütunlar, anahtarlar, yabancı anahtarlar ve koşullu veya ifadeli olanlar dahil dizinler. Görünümleri, tetikleyicileri, denetim kısıtlarını, hesaplanan sütunları ve PostgreSQL'in enum'ları ile uzantılarını dışarıda bırakır. Bunlara ihtiyaç duyan bir proje onun yerine migration'larını çalıştırır: `onion db:migrate --no-dump`.
- **Şemayı, geldiği veritabanı türüne yükleyin.** Onion'da adı olmayan bir tip, o veritabanının yazdığı biçimde yazılır.

<!-- en: d4f8d0d53b -->
### İkisi için tek tip

`Db.Session`, hem `Conn` hem `Pool` için arayüzdür: yalnızca deyim çalıştıran bir sınıfta `Db.Session` alın; böylece bir test tek bir bağlantı geçirebilir.

---

<!-- en: 089c53ed06 -->
## Regex

Düzenli ifade yardımcıları.

<!-- en: 7d6132c571 -->
### Eşleştirme

```
Regex::matches(input, pattern): Boolean   // Entire string matches
Regex::find(input, pattern): Boolean      // Pattern found anywhere
```

<!-- en: f854518a7e -->
### Çıkarma

```
Regex::findAll(input, pattern): List[String]
Regex::findFirst(input, pattern): String
Regex::groups(input, pattern): List[String]   // First match groups
Regex::groupsAll(input, pattern): List[List[String]]  // All matches groups
```

<!-- en: c784f67561 -->
### Değiştirme

```
Regex::replace(input, pattern, replacement): String
Regex::replaceFirst(input, pattern, replacement): String
```

`replacement` düz metin değildir, `java.util.regex.Matcher` sınıfının değiştirme söz dizimini izler: `$1`, `$2`, ... yakalanan grupları ekler; olduğu gibi yazılacak bir `$`, Java'ya `\$` olarak ulaşmalıdır. Onion metin sabitinde o ters eğik çizginin de kaçışı gerekir, bu yüzden `\\$` yazın. (Yalın `"\$"` bir derleme hatasıdır: `\$` desteklenen bir kaçış dizisi değildir.)

```
Regex::replace("2024-05", "(\\d+)-(\\d+)", "$2/$1")   // "05/2024"
Regex::replace("a.b", ".", "\\$")                      // "$$$"  -- literal dollar signs
```

Her değiştirmeyi bir fonksiyon hesaplar. Fonksiyon eşleşmenin gruplarını alır, 0 indeksi eşleşmenin tamamıdır; sonucu olduğu gibi eklenir:

```
Regex::replace("a1b22", re"\d+") { g -> "<" + g[0].length() + ">" }        // "a<1>b<2>"
Regex::replace("x **b** y", re"\*\*(.+?)\*\*") { g -> "<b>" + g[1] + "</b>" }   // "x <b>b</b> y"
```

<!-- en: 202d2c88b3 -->
### Bölme

```
Regex::split(input, pattern): List[String]   // trailing empty fields are kept: ("x;y;;", ";") is 4 fields
Regex::split(input, pattern, limit): List[String]
```

<!-- en: d4c4cdd840 -->
### Yardımcılar

```
Regex::quote(literal): String    // Escape special characters
Regex::isValid(pattern): Boolean
```

<!-- en: 6ace1c672b -->
### Metin üzerindeki çağrılar

`Regex` bir metne metot eklemez: `s.findAll(p)` değil, `Regex::findAll(s, p)` yazın. Java'nın `String` sınıfında buradaki fonksiyonlarla aynı adı taşıyan dört metot vardır ve bunlar farklı davranır:

| Değer üzerindeki çağrı | Yaptığı | `Regex::` biçimi |
|---|---|---|
| `s.replace(a, b)` | `a` değerini düz metin sayar | `a` değerini düzenli ifade sayar |
| `s.split(p)` | `String[]` verir, sondaki boş alanları atar | `List` verir, onları korur |
| `s.matches(p)`, `s.replaceFirst(p, r)` | `s` Java'dan geldiyse ve `null` ise `NullPointerException` fırlatır | `false` ve `""` verir |

```
"a1b22c333".replace("\\d+", "-")          // "a1b22c333": there is no text \d+ in it
Regex::replace("a1b22c333", "\\d+", "-")  // "a-b-c-"
```

<!-- en: 46cc5f0e26 -->
### Tam eşleşme

```
Regex::matchGroups(input, pattern): List[String]
```

`input` **bütünüyle** eşleşiyorsa gruplar, değilse `null`. 0 indeksi 1. gruptur; eşleşmede yer almayan bir grup `""` olur. Bunu `case re"..." (a, b) =>` örüntüsü kullanır.

```
Regex::captureGroup(input, pattern, group): String?
```

Tek bir grubun metni veya `null`. İlk grubun numarası 1'dir. Girdi eşleşmediğinde de örüntünün o parçası bulunmadığında da `null` olur; böylece bulunmamak boş olmaktan ayrılır. Bunu `record ... from re"..."` içindeki `T?` bileşeni kullanır.

<!-- en: d0e52ee92d -->
### Pattern sabiti alan aşırı yüklemeler

`re"..."` sabiti bir `java.util.regex.Pattern` nesnesidir. Yukarıdaki her metot, metin yerine onu da alır:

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
### Örnek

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
## Map metotları

Bir `Map` değerinin `java.util.Map` metotlarının ötesinde sahip olduğu metotlar ve bir map kuran iki `List` metodu. Prelude'de Onion ile yazılmışlardır ve import gerektirmezler. Alıcı `null` olmamalıdır. `onion.Maps` sınıfının yerini aldılar: bkz. [1.0'a geçiş](../migration/pre-1.0.md).

<!-- en: 325e0125f8 -->
### Oluşturma

```onion
val m: Map[String, Int] = ["a": 1, "b": 2]   // a LinkedHashMap: insertion order, mutable
val empty: Map[String, Int] = [:]            // empty, mutable
```

<!-- en: 0877de1944 -->
### Erişim

| Çağrı | Sonuç |
|------|--------|
| `m.getOrElse("x") { compute() }` | anahtardaki değer; blok yalnızca anahtar yoksa çalışır |
| `m.getOrPut("x") { make() }` | anahtardaki değer; yoksa blok çalışır ve sonucu saklanır. Blok, özyinelemeli bir memo'nun yaptığı gibi map'in kendisini kullanabilir |
| `m.keys()` | anahtarlar, sırayla bir `List` olarak; map'ten ayrı bir anlık kopya |
| `m.toList()` | girdiler, sırayla bir `List[Map.Entry[K, V]]` olarak |
| `m.getOrDefault("x", 0)` | `java.util.Map` sınıfının kendi metodu |
| `m.values()` | `java.util.Map` sınıfının kendi metodu: anlık kopya değil, map'in canlı bir görünümü |

<!-- en: 0dba842083 -->
### Dönüştürme

Sonuç map'i alıcının dolaşım sırasını korur.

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

Sondaki lambda parametre tipi gerektirmez: `m.map { k, v -> k + "=" + v }`.

<!-- en: dd34263ba5 -->
### Sorgulama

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
### Listelerden oluşturma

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

Anahtarlar ilk görüldükleri sırayla yer alır. İkisi de dizi üzerinde de çalışır.

<!-- en: 52e528e4fd -->
### Birleştirme

Her biri değiştirilebilir yeni bir map döndürür ve alıcıyı değiştirmez.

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

Üç argümanlı `m.merge(key, value, f)`, `java.util.Map` sınıfının kendi metodudur ve `m` değerini değiştirir.

---

<!-- en: a59d3c15c1 -->
## Set metotları

Bir `Set` değerinin `java.util.Set` metotlarının ötesinde sahip olduğu metotlar. Prelude'de Onion ile yazılmışlardır ve import gerektirmezler. Alıcı `null` olmamalıdır. `onion.Sets` sınıfının yerini aldılar: bkz. [1.0'a geçiş](../migration/pre-1.0.md).

<!-- en: 6b62b8521f -->
### Oluşturma

```onion
val a = Set::of(1, 2, 3)               // unmodifiable (java.util.Set)
val b = new HashSet[Int]()             // empty, mutable
val c = [1, 1, 2, 3].toSet()           // distinct, first-seen order, mutable
a.toList()                             // back to a List: mutable, iteration order
```

<!-- en: e01a39acf5 -->
### Küme cebri

Sonuç kümesi alıcının dolaşım sırasını korur.

| Çağrı | Sonuç |
|------|--------|
| `a.union(b)`, `a + b`, `a.plus(b)` | iki kümeden herhangi birinin her elemanı; değiştirilebilir |
| `a.intersection(b)` | ikisinde de bulunan elemanlar; değiştirilebilir |
| `a.difference(b)`, `a - b`, `a.minus(b)` | `a` içinde olup `b` içinde olmayan elemanlar; değiştirilebilir |
| `a.symmetricDifference(b)` | ikisinden yalnızca birinde bulunan elemanlar; değiştirilebilir |
| `a.isSubsetOf(b)` | `a` kümesinin her elemanı `b` içindeyse `true` |
| `a.isSupersetOf(b)` | `b` kümesinin her elemanı `a` içindeyse `true` |
| `a.isDisjoint(b)` | iki kümenin ortak elemanı yoksa `true` |
| `a.containsAll(b)` | `java.util.Set` sınıfının kendi metodu; `null` argümanda `NullPointerException` fırlatır |

<!-- en: ba79cbbc59 -->
### Fonksiyonel işlemler

```onion
a.map((x: Int) -> x * 2)               // Set of the distinct results; mutable
a.filter((x: Int) -> x > 1)            // Set of the accepted elements; mutable
a.count((x: Int) -> x > 1)             // how many elements are accepted
a.any((x: Int) -> x > 2)               // true if at least one is accepted
a.all((x: Int) -> x > 0)               // true if every one is accepted (true when empty)
a.find((x: Int) -> x > 2)              // the first accepted element, or null
a.forEach((x: Int) -> println(x))      // java.lang.Iterable's own method
```

`map` ve `filter` sonucu bir `LinkedHashSet` içinde toplar; böylece elemanların ilk üretildiği sıra korunur.

---

<!-- en: 24a9b9c84c -->
## Sonraki Adımlar

- [Dil belirtimi](specification.md) - Dilin resmî belirtimi
- [Derleyici Mimarisi](compiler-architecture.md) - Derleyicinin iç yapısı
- [Java ile Birlikte Çalışma](../guide/java-interop.md) - Java kütüphanelerini kullanma
