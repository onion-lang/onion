<!-- en: ad4656d842 -->
# Onion Programlama Dili

**Programa dönüşen betikler.** Onion, JVM üzerinde çalışan ve Java'yı doğrudan çağıran, statik tipli bir dildir.

- **Tek bir dosyayla başlayın.** `onion hello.on` dosyanın tiplerini denetler ve onu çalıştırır. Tipleri yazılmış bir `main`, `--help` desteği olan bir komut satırı programıdır.
- **Projeye dönüştürün.** `onion init` bir proje dosyası ve testler ekler, `onion add` ise Maven kütüphanelerini getirir. Dil aynı kalır.
- **Teslim edin.** [`onion package`](tools/project-cli.md#onion-package) yalnızca Java ile çalışan tek bir jar yazar.

<!-- en: 31c2a15e2b -->
## Temel Özellikler

- **Statik Tipli** - Yerel tip çıkarımıyla hataları derleme sırasında yakalayın
- **Null Güvenliği** - Null olabilen tipler (`T?`), güvenli çağrı (`?.`) ve güvenli indeksleme (`?[]`), Elvis (`?:`), null olmadığını belirtme (`!!`), akıllı tip dönüşümleri ve null'ı ayırt eden jenerikler
- **Veri Tipleri** - Record'lar (jenerik, parçalanabilir), veri taşıyan enum'lar ve kapalı hiyerarşilerde eksiksizliği denetlenen desen eşleştirme
- **Çift Yönlü Record'lar** - Tek bir `record ... from re"..." derive!(Json, Yaml)` bildirimi, ayrıştırma ve biçimlendirmeyi, ayrıca JSON/YAML okuma ve yazmayı *iki* yönde de sağlar
- **Derleme Zamanı Belirtimleri** - Derleyici, `ensures result` yüklemini derleme sırasında çalıştırır; böylece `parse∘format == id` gibi değişmezleri makine denetler
- **Kısa Sınıflar** - Birincil kurucular: `class Point(val x: Int, val y: Int)`
- **Tip Sınıfları** - Kısıtlı jenerikler için sözlük aktarımlı `trait` / `instance` (`sum[T: Numeric]`)
- **Nesne Yönelimli** - Sınıflar, kalıtım, arayüzler ve metot aşırı yükleme
- **Fonksiyonel Öğeler** - Lambda ifadeleri, kapanışlar ve birinci sınıf fonksiyonlar
- **Monadik Birleştirme** - Option, Result ve Future tipleri için do gösterimi
- **Asenkron Programlama** - Fonksiyonel birleştiricileri olan yerleşik Future tipi
- **Java ile Birlikte Çalışma** - Java kütüphanelerine ve çatılarına doğrudan erişim
- **JVM Hedefi** - Verimli JVM bayt koduna derlenir
- **Kısa Sözdizimi** - Sondaki lambda desteğiyle temiz, okunaklı kod

<!-- en: a82f5f74c7 -->
## Kısa Örnek

```onion
// Hello World
println("Hello, World!")

// Class definition with inheritance
class Calculator extends JFrame conforms ActionListener {
  var result: Long

  public:
    def this {
      // Constructor logic
      this.result = 0L;
    }

    def calculate(x: Long, y: Long): Long {
      return x + y;
    }
}

// Lambda expressions
val filter: String -> Boolean = (line: String) -> {
  return line.startsWith("ERROR");
}

// Pattern matching with match
val value = 3
value match {
  case 0 | 1 | 2 =>
    println("Low")
  case 3 | 4 | 5 =>
    println("Medium")
  case _ =>
    println("High")
}

// Do notation for monadic composition
val result: Option[Int] = do[Option] {
  x <- parseNumber("42")
  y <- parseNumber("10")
  yield x + y
}

// Async programming with Future
val future: Future[String] = Future::async { fetchData() }
future.map { data -> processData(data) }
      .onSuccess { result -> println(result) }

// Null safety with safe call operator
val name: String? = getUserName()  // Nullable type
val upper: Object? = name?.toUpperCase()  // Safe call - returns null if name is null
val display: String = name ?: "unknown"  // Elvis operator for default value
```

<!-- en: 8db648a689 -->
## Başlarken

- [Kurulum Kılavuzu](getting-started/installation.md) - Onion'ı sisteminize kurun
- [Hello World Eğitimi](getting-started/hello-world.md) - İlk Onion programınız
- [Hızlı Başlangıç](getting-started/quick-start.md) - Dilin temel özellikleri
- [Java](guide/from-java.md), [Kotlin](guide/from-kotlin.md) veya [Python](guide/from-python.md) bilenler için - Farklı yazılanlar

<!-- en: 19d98fe2b1 -->
## Dil Kılavuzu

- [Genel Bakış](guide/overview.md) - Dilin felsefesi ve tasarımı
- [Temel Sözdizimi](guide/basic-syntax.md) - Değişkenler, işleçler ve ifadeler
- [Değişkenler ve Tipler](guide/variables-and-types.md) - Tip sistemi ve tip bildirimleri
- [Null Güvenliği](guide/null-safety.md) - Null olabilen tipler (`T?`) ve güvenli çağrı işleci (`?.`)
- [Denetim Akışı](guide/control-flow.md) - if, while, for, foreach, match ve do gösterimi
- [Fonksiyonlar](guide/functions.md) - Fonksiyon tanımları ve lambda ifadeleri
- [Lambda İfadeleri](guide/lambda-expressions.md) - Kapanışlar ve sondaki lambda sözdizimi
- [Sınıflar ve Nesneler](guide/classes-and-objects.md) - Nesne yönelimli programlama
- [Kalıtım](guide/inheritance.md) - Alt sınıf oluşturma ve arayüz gerçekleştirme
- [Koleksiyonlar](guide/collections.md) - Listeler, map'ler ve yerleşik işlem hatları
- [Tip Sınıfları](guide/type-classes.md) - `trait`, `instance` ve kısıtlı jenerikler
- [Java ile Birlikte Çalışma](guide/java-interop.md) - Java kütüphanelerini kullanma
- [Shape'ler](guide/shapes.md) - Adlandırılmış sınırlar: ayrıştırma, yazdırma ve bir okumanın başarısız olmasının her nedeni
- [Betik Yazma](guide/scripting.md) - re""/file"" sabitleri, derive!, derleme sırasındaki denetimler, işlem hatları, otomatik komut satırı

<!-- en: 88af174a84 -->
## Onion ile Çalışmak

- [Test](guide/testing.md) - Testler, sahte nesneler, sunucular ve derleme sırasında denetlenen kurallar
- [Hata Ayıklama](guide/debugging.md) - Hata raporları, kesme noktaları ve takılıp kalan program
- [Veritabanları](guide/database.md) - SQL'den record'lar, işlemler, havuzlar ve testler
- [Üretim Ortamında Çalıştırma](guide/production.md) - Docker, ayarlar, günlükler, metrikler, sağlık denetimleri ve düzgün durdurma
- [Stil Kılavuzu](guide/style.md) - Adlar, düzen ve hangi biçimin seçileceği

<!-- en: 43798aeac5 -->
## Örnekler

- [Genel Bakış](examples/overview.md) - Örnek programlar derlemesi
- [Temel Programlar](examples/basic.md) - Hello World, diziler, döngüler, giriş/çıkış
- [Nesne Yönelimli Örnekler](examples/oop.md) - Sınıflar, kalıtım, arayüzler, yetki devri
- [Fonksiyonel Programlama](examples/functional.md) - Lambda'lar, kapanışlar, özyineleme, do gösterimi, Future
- [Betikler ve Komut Satırı](examples/scripting.md) - Komut satırı argümanları, süreç çalıştırma, dosya giriş/çıkışı
- [JSON ve HTTP](examples/json-http.md) - JSON/YAML ayrıştırma, HTTP istemcisinin temelleri
- [Asenkron ve Eşzamanlılık](examples/async.md) - Future'lar, asenkron birleştirme, do gösterimi
- [Hata Yönetimi](examples/error-handling.md) - Option, Result, doğrulama kalıpları

<!-- en: e584aa913b -->
## Araçlar

- [Derleyici (onionc)](tools/compiler.md) - Onion kaynak dosyalarını .class dosyalarına derleyin
- [Betik Çalıştırıcı (onion)](tools/script-runner.md) - Onion betiklerini doğrudan çalıştırın (derle ve yürüt)
- [Proje Komutları (onion new/build/run/test/clean)](tools/project-cli.md) - Yapılandırma yerine kurallara dayanan çok dosyalı projeler
- [REPL](tools/repl.md) - Denemeler için etkileşimli REPL
- [Sürekli Entegrasyon](tools/github-actions.md) - Onion'ı GitHub Actions'a kurun ve her push'u denetleyin

<!-- en: 7fb9521d8b -->
## Başvuru

- [Dil Belirtimi](reference/specification.md) - Onion dilinin eksiksiz belirtimi
- [Standart Kütüphane](reference/stdlib.md) - IO, Option, Result, Future ve daha fazlası
- [Derleyici Mimarisi](reference/compiler-architecture.md) - Derleyici nasıl çalışır
- [Hata Kodları](reference/error-codes.md) - Sık görülen derleme hataları ve çözümleri
- [Etkiler](reference/effects.md) - Etki sözlüğü, etki tablosu ve `--effects`
- [Derleyicinin İç Yapısı](compiler/tail-call-optimization.md) - Kuyruk çağrısı eniyilemesi

<!-- en: f6a55f6c84 -->
## Katkıda Bulunma

- [Geliştirme Kılavuzu](contributing/development.md) - Onion'a nasıl katkıda bulunulur
- [Kaynaktan Derleme](contributing/building.md) - Derleyiciyi kaynaktan derleyin
- [Sürüm Yayımlama](RELEASING.md) - Yayımlama süreci

<!-- en: bc9b663c75 -->
## Tasarım Notları

- [Tip Sınıfları](design/type-classes.md) - `trait`/`instance`, tutarlılık ve sözlük aktarımı
- [Jenerik Tasarımı](GENERICS_DESIGN.md) - Tip silmeye dayalı jenerik tasarımı
- [Kalite Ölçütü](quality-bar.md) - Ölçülebilir pratik kalite göstergeleri

<!-- en: 8aff2b2923 -->
## Projenin Geçmişi

Onion 2005'te Java ile başladı. Bugün derleyici, araçlar, testler ve derleme düzeni Onion ile yazılmıştır ve derleyici kendi kaynaklarını derler. Çalışma zamanı kütüphanesi de Onion ile yazılmıştır.

1. **Ayrıştırma** - Elle yazılmış Onion ayrıştırıcısı tipsiz bir AST üretir.
2. **Yeniden Yazma** - AST'nin normalleştirilmesi ve dönüştürülmesi
3. **Tip Denetimi** - Tip çıkarımı, ad çözümleme, aşırı yükleme çözümleme ve tipli AST'nin oluşturulması
4. **Kuyruk Çağrısı Eniyilemesi** - Kendini çağıran özyinelemeyi döngüye çevirme
5. **Karşılıklı Özyineleme Eniyilemesi** - `@TailRecursive` gruplarını durum makinesine çevirme
6. **Kod Üretimi** - Tipli AST'den ASM ile doğrudan bayt kodu üretimi
7. **Sözleşme denetimleri** - Üretilen sınıflarda denetimler çalıştırma, örneğin yüklemleri örnek değerlerle sınama

<!-- en: dbec3506a8 -->
## Topluluk

- [GitHub Deposu](https://github.com/onion-lang/onion)
- [Sorun Takibi](https://github.com/onion-lang/onion/issues)
- [Katkı Kılavuzu](contributing/development.md)

<!-- en: 37b54a9e16 -->
## Lisans

Onion açık kaynaklı bir yazılımdır. Ayrıntılar için [LICENSE](https://github.com/onion-lang/onion/blob/main/LICENSE) dosyasına bakın.

Bu yazılım, [Apache Software Foundation](http://www.apache.org/) tarafından geliştirilen yazılımları içerir.
