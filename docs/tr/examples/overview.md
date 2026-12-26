<!-- en: 69d107ead3 -->
# Örneklere Genel Bakış

Bu bölüm, dilin çeşitli özelliklerini ve programlama kalıplarını gösteren uygulamalı Onion programları sunar.

<!-- en: 2a2ceffcb7 -->
## Örnek programlar

Tüm örnekler Onion deposunun `run/` dizinindedir.

<!-- en: 19d2911712 -->
### Temel Programlar

- [Hello World](basic.md#hello-world) - Basit çıktı
- [Diziler](basic.md#arrays) - Dizilerle çalışma
- [Kullanıcı Girdisi](basic.md#user-input) - Girdi okuma

<!-- en: 08d4ee40f5 -->
### Nesne Yönelimli Örnekler

- [Sınıflar ve Nesneler](oop.md#classes-and-objects) - Temel nesne yönelimi
- [Kalıtım](oop.md#inheritance) - Sınıfları genişletme
- [Arayüzler](oop.md#interfaces) - Arayüz gerçekleştirme

<!-- en: 84f18d4ab0 -->
### Fonksiyonel Programlama

- [Lambda İfadeleri](functional.md#lambda-expressions) - Anonim fonksiyonlar
- [Closure'lar](functional.md#closures) - Değişken yakalama
- [Özyineleme](functional.md#recursion) - Özyinelemeli algoritmalar

<!-- en: 27c761c8b3 -->
### Pratik Kullanımlar

- [Betik Yazma ve CLI](scripting.md) - Komut satırı argümanları, süreç çalıştırma, dosya G/Ç
- [JSON ve HTTP](json-http.md) - JSON/YAML ayrıştırma, HTTP istemcisinin temelleri
- [Asenkron ve Eşzamanlılık](async.md) - Future'lar, asenkron birleştirme, do gösterimi
- [Hata Yönetimi](error-handling.md) - Option, Result, doğrulama kalıpları

<!-- en: cc749e2e5d -->
## Örnekleri Çalıştırma

<!-- en: 428f5d09ae -->
### Betik Çalıştırıcıyla

```bash
cd run
onion Hello.on
```

<!-- en: 17daae6b3b -->
### Derleyip Çalıştırma

```bash
onionc Hello.on
java -cp "/path/to/onion.jar:." HelloMain
```

`Hello.on` dosyasının deyimleri `HelloMain` sınıfı olur. `onion.jar`, Onion'ın kurulu olduğu dizindedir. Windows'ta `:` yerine `;` yazın.

<!-- en: 1a6edeabfd -->
## Örnek Dizini

| Dosya | Açıklama | İşlenen Konular |
|------|-------------|----------------|
| `Hello.on` | Hello World | Temel G/Ç |
| `Array.on` | Dizi işlemleri | Diziler, döngüler |
| `StringCat.on` | String birleştirme | String'ler, diziler |
| `ReadLine.on` | Kullanıcı girdisi | G/Ç, string'ler |
| `List.on` | Dinamik listeler | ArrayList, `<<` işleci |
| `Foreach.on` | foreach döngüsü | Yineleme, koleksiyonlar |
| `Match.on` | Kalıp eşleme | `match` ifadesi |
| `LineFilter.on` | Lambda ile süzme | Lambda'lar, closure'lar |
| `LineCounter.on` | Dosya işleme | Özyineleme, G/Ç |
| `Factorial.on` | Özyineleme | Özyinelemeli fonksiyonlar |
| `Primes.on` | Eratosten kalburu ve çarpanlara ayırma | Boolean dizileri, for/while döngüleri |
| `Delegation.on` | Delegasyon kalıbı | Arayüzler, forward |
| `Calculator.on` | GUI hesap makinesi | Swing, olay işleme |
| `Bean.on` | JavaBean kalıbı | Serileştirme, getter/setter'lar |
| `OrderReport.on` | Daha büyük bir veri hattı | Record'lar, enum'lar, koleksiyon işlem hatları |
| `DeptReport.on` | CSV gruplama ve toplama hattı | Csv, record'lar, `groupBy`, Stats |
| `ExprEval.on` | İfade değerlendirici | Arayüzler, çok biçimlilik |
| `AdtExpr.on` | ADT enum'u olarak ifade değerlendirici | `enum`'un `case`'leri, `match`, tamlık |
| `StatsApp.on` | İstatistik işleme | Jenerikler, uzantı metotları |
| `TodoManager.on` | Görev yöneticisi | Record'lar, enum'lar, uzantı metotları |
| `ShapeProcessor.on` | Geometrik şekiller | Kalıtım, uzantı metotları |
| `TextAnalyzer.on` | Metin istatistikleri | String/List uzantı metotları |
| `WordStats.on` | Kelime sıklığına dayalı metin istatistikleri | String'ler, `countBy`, record'lar |
| `LogSummary.on` | Shape odaklı günlük çözümleme | `record ... from re"..."`, `countBy` |
| `ConfigApp.on` | CLI ve yapılandırma dosyası | Args, YAML, `derive!(Yaml)` |
| `JsonApiClient.on` | JSON ve HTTP istemcisi | Http, Json, record'lar |
| `AsyncDownloader.on` | Eşzamanlı future'lar | Future, do gösterimi |
| `ShellPipeline.on` | Kabuk süreç hattı | Proc, dosya G/Ç |
| `ResultValidation.on` | Hatalarla doğrulama | Option, Result |
| `StaticImports.on` | Statik metot içe aktarma | `import { Class::method }` |
| `UnitConverter.on` | CLI birim dönüştürücü | Uzantı metotları, Args |
| `SetOperations.on` | Küme cebri | `Set` metotları (birleşim, kesişim, fark) |
| `PrimitivePredicate.on` | İlkel tipli bir yüklemle süzme | `java.util.function.Predicate[Int]`, `removeIf` |
| `PrimitiveFunctionalInterfaces.on` | İlkel tipli Java fonksiyonel arayüzleri | Tip argümanları ilkel olan `Predicate`, `Supplier`, `Function` |
| `SortWithPrimitiveComparator.on` | İlkel tipli bir karşılaştırıcıyla sıralama | `java.util.Comparator[Int]`, ilkel lambda köprüsü |
| `CollectionUtilities.on` | Map/liste yardımcıları | `Map` metotları (`mapValues`), özel sıralama |
| `FizzBuzz.on` | Klasik FizzBuzz | Döngüler, kalan, koşullar |
| `Fibonacci.on` | Özyinelemeli ve yinelemeli Fibonacci | Özyineleme, döngüler, `Timing` |
| `DataClass.on` | Record'un `equals`/`hashCode`/`copy` gösterimi | Record'lar, `toString`, `copy` |
| `Bidirectional.on` | Tek record, her yön | `from re"..."`, `derive!(Json, Yaml)`, `ensures result` |
| `CsvProcessor.on` | CSV başlığı ayrıştırma ve toplama | `Csv::parseWithHeader` |
| `CliArgsDemo.on` | CLI argümanlarını elle ayrıştırma | `onion.Args` |
| `FileWordCounter.on` | Bir dosyadaki kelimeleri sayma | Dosya G/Ç, `BufferedReader` |
| `Generics.on` | Jenerik kutu sınıfı | Jenerik sınıflar, tip parametreleri |
| `PairSample.on` | Jenerik çift sınıfı | Jenerik sınıflar, birden çok tip parametresi |
| `Extension.on` | Yerleşik bir tipte uzantı metotları | `extension` blokları |
| `NullSafety.on` | Null olabilen tipler ve güvenli gezinme | `T?`, `?.` güvenli çağrı işleci |
| `ValVarInference.on` | `val`/`var` tip çıkarımı | Yerel tip çıkarımı, değişebilir ve değişmez |
| `PrimitivePrint.on` | İlkel değerleri yazdırma | `IO::println`/`IO::print` |
| `FunctionTypesSample.on` | Fonksiyon tipli parametreler | Fonksiyon tipleri, lambda'lar |
| `JavaCollectionsSample.on` | Java koleksiyonlarıyla birlikte çalışma | `java.util.ArrayList`, `Collections` |
| `JavaGenerics.on` | Java jenerikleriyle birlikte çalışma | `java.util.ArrayList[String]` |
| `GuessNumber.on` | Sayı tahmin oyunu | `BufferedReader`, kontrol akışı |
| `TodoApp.on` | Etkileşimli CLI yapılacaklar listesi | `ArrayList`, konsol G/Ç |
| `HttpJsonClient.on` | HTTP ve JSON istemcisi | `onion.Http` |
| `RegexLogParser.on` | Günlük satırı ayrıştırma | `re"..."` düzenli ifade eşleme kalıpları |
| `RecordLaws.on` | Derleme zamanında denetlenen record kuralları | `static def` üzerinde `ensures result` |
| `SchemePrefix.on` | Kullanıcının tanımlayabildiği önekli sabitler | `prefix"..."` ham string sabitleri |
| `ShapeFirst.on` | Shape odaklı betik turu | `re"..."`, işlem hatları, do gösterimi, otomatik CLI |
| `FixedWidthDemo.on` | Kullanıcının yazdığı `Shape` örneği | `onion.Shape`, Outcome/Defect, `printable` |
| `JsonYamlShapeDemo.on` | Record üzerinde adlandırılmış JSON/YAML shape'i | `shape name = json`/`yaml` |
| `ConfigEditDemo.on` | Kayıpsız yapılandırma düzenleme | Lens, `Residue`, yorumları ve sırayı koruma |
| `BrokenLogDemo.on` | Kısmen başarısız olabilen günlük ayrıştırma | `onion.Shape`, `Outcome::values`/`defects` |
| `ToolDemo.on` | `tool` bildiriminden türetilen CLI | `tool`, yetenekler, `--help`/`--contract`/`--plan` |
| `ArchiveDemo.on` | Zip oluşturma, açma ve gzip gidiş dönüşleri | `onion.Archive` |

<!-- en: 64374b13fb -->
## Öğrenme Yolu

<!-- en: 352073fab0 -->
### Başlangıç

1. `Hello.on` ile başlayın - Temel sözdizimi
2. `Array.on`'u deneyin - Veri yapıları
3. `Foreach.on`'u keşfedin - Yineleme

<!-- en: 339f59edb9 -->
### Orta

1. `Factorial.on`'u inceleyin - Özyineleme
2. `LineFilter.on`'dan öğrenin - Lambda'lar
3. `Bean.on`'u gözden geçirin - Nesne yönelimli kalıplar
4. `UnitConverter.on`'u deneyin - Uzantı metotları ve CLI argümanları

<!-- en: 750008ab2d -->
### İleri

1. `Calculator.on`'u çözümleyin - GUI programlama
2. `Delegation.on`'u anlayın - Tasarım kalıpları
3. `LineCounter.on`'a bakın - Dosya işleme

<!-- en: 5c60492c7e -->
### Pratik

1. `ConfigApp.on` - CLI ile yönetilen bir yapılandırma yükleyici
2. `JsonApiClient.on` - JSON ayrıştırma ve HTTP API çağırma
3. `AsyncDownloader.on` - Görevleri eşzamanlı çalıştırma
4. `ShellPipeline.on` - Kabuk komutlarını düzenleme
5. `ResultValidation.on` - Hataları fonksiyonel biçimde ele alma

<!-- en: f428f63719 -->
## Sonraki Adımlar

- [Temel Örnekler](basic.md) - Basit programlar
- [Nesne Yönelimli Örnekler](oop.md) - Nesne yönelimli kod
- [Fonksiyonel Örnekler](functional.md) - Fonksiyonel programlama
- [Betik Örnekleri](scripting.md) - CLI ve süreç otomasyonu
- [JSON ve HTTP Örnekleri](json-http.md) - Ağ ve veri biçimleri
- [Asenkron Örnekler](async.md) - Eşzamanlı programlama
- [Hata Yönetimi Örnekleri](error-handling.md) - Doğrulama ve hatalar
