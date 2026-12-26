<!-- en: 5688e59e83 -->
# Kaynaktan Derleme

Git'e ve 17 veya daha yeni bir JDK'ye ihtiyacınız var. Başka bir şey kurmanız gerekmez.

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
./build.on build
target/standalone/dist/bin/onion run/Hello.on
```

Derleme işini `build.on` adlı bir Onion betiği yapar. Bu betiği, depoda hazır duran tohum derleyici `bootstrap/seed/onion-seed.jar` çalıştırır.

Windows'ta Java üzerinden başlatın:

```powershell
java -jar bootstrap/seed/onion-seed.jar build.on build
target\standalone\dist\bin\onion.bat run\Hello.on
```

<!-- en: bd7e1c7cac -->
## Görevler

Deponun kök dizininde `./build.on <task>` komutunu çalıştırın.

| Görev | Ne yapar | `target/standalone/` içindeki sonuç |
|---|---|---|
| `build` | Derleyiciyi, kütüphaneyi ve araçları derler | `dist/onion.jar`, `dist/lib/`, `dist/bin/` |
| `test` | `test-onion`, `test-llm` ve `test-scripts` görevlerini çalıştırır | `onion-tests.xml`, `llm-tests.xml` |
| `test-onion` | Derleyiciyi, kütüphaneyi ve araçları test eder | `onion-tests.xml` |
| `test-bootstrap` | Yalnızca derleyicinin kendisini baytı baytına yeniden ürettiğini denetler. `test-onion` bunu da içerir |  |
| `test-llm` | [LLM ek kütüphanesini](../batteries/llm.md) derler ve test eder | `onion-llm.jar`, `llm-tests.xml` |
| `test-scripts` | Deponun kendi betiklerini test eder ve bu siteyi oluşturur |  |
| `assembly` | Derleyiciyi ve bağımlılıklarını tek bir JAR'da paketler | `onion-assembly.jar` |
| `dist` | Dağıtımı paketler | `onion-dist.zip` |
| `maven` | Bir sürümün Maven Central'da yayımladığı dosyaları hazırlar | `maven/` |
| `release` | `test`, `assembly` ve `dist` görevlerini birlikte çalıştırır | `maven/` dışında yukarıdakilerin tümü |
| `update-seed` | Tohumu, yeni derlenen derleyiciyle değiştirir | `bootstrap/seed/onion-seed.jar` |

Bir derleme yaklaşık 15 saniye sürer. Testlerin tamamı 4 çekirdekte yaklaşık 8 dakika sürer.

| Seçenek | Anlamı |
|---|---|
| `--language en` veya `--language ja` | Testlerin çalıştığı yerel ayar. Varsayılanı makinenin ayarıdır |
| `--offline` | Eksik bir bağımlılığı indirmek yerine hata verir |
| `--with-maven` | `test` ile birlikte, `maven` görevinin yaptığını da yapar |
| `--version X.Y.Z` | `maven` görevinin yazdığı sürüm; varsayılanı `0.0.0-local` |

İlk derleme, bağımlılıkları Maven Central'dan indirir. `project/dependencies.lock` her birini sağlama toplamıyla sabitler.

Her derleme kaynaktan başlar, bu yüzden temizlenecek bir şey yoktur. İndirilen bağımlılıklar dahil tüm çıktıyı kaldırmak için `target` dizinini silin.

<!-- en: c7fed0a915 -->
## Derleme Nasıl İşler

1. Tohum, `src/main/onion` ağacını derler.
2. Tohum, `src/main/onion-late` ağacını bu sınıflara dayanarak derler.
3. Yeni derleyici iki ağacı da yeniden derler. Sonuçta yalnızca bu sınıflar bulunur.

İki Onion ağacı da yalnızca tohumun anladığı söz dizimini kullanmalıdır. Sırayı [`src/main/onion/README.md`](https://github.com/onion-lang/onion/blob/main/src/main/onion/README.md) açıklar.

<!-- en: df42b71eff -->
## Sonucu Kullanma

`target/standalone/dist` eksiksiz bir kurulumdur:

```bash
export PATH="$PWD/target/standalone/dist/bin:$PATH"
onion run/Hello.on           # run a script
onionc -d /tmp run/Hello.on  # compile to class files
onion repl                   # start the REPL
```

`onion-assembly.jar` tek başına çalışır. `java -jar` derleyiciyi, yani `onionc` komutunu başlatır. Betik çalıştırmak için giriş noktasını belirtin:

```bash
./build.on assembly
java -jar target/standalone/onion-assembly.jar -d /tmp run/Hello.on
java -cp target/standalone/onion-assembly.jar onion.tools.OnionCli run/Hello.on
```

<!-- en: fc4b6fa5ef -->
## Tek Bir Test Takımını Çalıştırma {#one-suite}

Önce derleyin. Ardından ortak test yardımcılarını bir kez derleyin ve istediğiniz test dosyasını betik olarak çalıştırın:

```bash
./build.on build
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/HelloWorld_test.on
```

- `src/test/onion` dizininde çalıştırın; testler depoyu oradan bulur.
- Derleyicide bir değişiklik yaptıktan sonra kök dizinde `./build.on build` komutunu yeniden çalıştırın.
- Japonca yerel ayar için `ONION_JAVA_OPTS=-Duser.language=ja` ayarını yapın.
- `Db_test.on` ayrıca H2 veritabanı sürücüsünü gerektirir. `CLASSPATH` değişkenini, `./build.on test-onion` komutunun indirdiği `target/standalone/dependencies` içindeki `h2-*.jar` dosyasına ayarlayın.

<!-- en: 6e1d173384 -->
## Başarım Ölçümleri

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner
```

Rapor `target/readiness/benchmark-v3.json` dosyasına yazılır. Ölçümün çalıştığını hızlıca denetlemek için en küçük ayarları kullanın:

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner --warmups 0 --iterations 1
```

Şunlar ölçülür:

- ısınmış bir JVM'de `run/Hello.on`, `run/TodoManager.on` ve `run/StatsApp.on` dosyalarını derleme;
- JVM'in açılışı ve kapanışı dahil, yeni bir `onion run/Hello.on` süreci;
- sürekli büyüyen tek bir REPL oturumuna yapılan girişler;
- `benchmarks/fixtures/automation-project/` altındaki 20 dosyayı birlikte derleme.

Her biri 30 saniyelik zaman aşımıyla 25 kez ölçülür. Yeni süreç için 3, ötekiler için 8 ısınma turu yapılır; `--warmups N` hepsini değiştirir. Raporda ham süreler, ortanca, p95, ölçümün ayarları ve yapıldığı makine yer alır.

Şu sınırlar ilk pratik kilometre taşıdır:

| Ölçüm | Ortanca | p95 |
|---|---:|---:|
| Yeni `onion Hello.on` süreci | 1.5 s | 2.5 s |
| `Hello.on` derleme, ısınmış | 150 ms | 300 ms |
| `StatsApp.on` derleme, ısınmış | 750 ms | 1.2 s |
| Sonraki REPL girişi | 100 ms | 250 ms |
| 20 dosyalı, yaklaşık 2.000 satırlık proje | 2.0 s | 3.0 s |

Sınırlar yalnızca referans makinede uygulanır: Ubuntu 24.04 x86-64, Eclipse Adoptium Temurin JDK 21, iki işlemci, 4 GiB bellek, en fazla 2 GiB heap ve G1. Orada sınırı aşan bir sonuç ölçümü başarısız kılar. Başka yerlerde raporda `informational` yazar.

Tek bir derlemenin zamanını nerede harcadığını görmek için `--profile-compile` kullanın:

```bash
target/standalone/dist/bin/onionc -d /tmp --profile-compile run/Hello.on
```

`benchmarks/runtime/Idioms.on` ise üretilen kodu ölçer. Bir şeyi yazmanın doğal yolunu elle yazılmış bir döngüyle karşılaştırır; 1'e yakın bir oran, doğal yolun ek maliyeti olmadığını gösterir:

```bash
target/standalone/dist/bin/onion benchmarks/runtime/Idioms.on
```

Web sunucusunun kendi betikleri vardır; hızını nginx ile karşılaştırır ve onu saatlerce yük altında dener: bkz. [benchmarks/server](https://github.com/onion-lang/onion/blob/main/benchmarks/server/README.md).

[benchmarks/languages](https://github.com/onion-lang/onion/blob/main/benchmarks/languages/README.md) küçük programları Go ve Rust'taki eşleriyle karşılaştırır.

<!-- en: b0d46fb087 -->
## Sorun Giderme

| İleti | Ne yapmalı |
|---|---|
| `run this from the root of the checkout` | `cd` ile `build.on` dosyasının bulunduğu dizine geçin |
| `Missing offline dependency` | Bir kez `--offline` olmadan çalıştırın |
| `HTTP 429 fetching ...` | Maven Central adresinizi sınırlıyor; daha sonra yeniden deneyin |
| `Unexpected contents: ...` | Adı verilen dosyayı silip yeniden derleyin |
| `UnsupportedClassVersionError` | `java -version` 17'den eski bir JDK gösteriyor; macOS'ta `export JAVA_HOME=$(/usr/libexec/java_home -v 17)` komutunu çalıştırın |

<!-- en: ec0a5212cc -->
## Sonraki Adımlar

- [Geliştirme Kılavuzu](development.md) - Onion'a katkıda bulunma
- [Derleyici Mimarisi](../reference/compiler-architecture.md) - İç yapı
- [Test](development.md#testing-strategy) - Test yazma
