<!-- en: 3e830ef17f -->
# Geliştirme Kılavuzu

Derleyiciyi, kütüphaneyi veya belgeleri nasıl değiştireceğinizi ve değişikliği nasıl denetleyeceğinizi anlatır.

<!-- en: c6144136c5 -->
## Başlarken

<!-- en: 7d19e7915b -->
### Gerekenler

- JDK 17 veya daha yenisi
- Git
- Bir metin düzenleyici. `vscode-onion/` içindeki VS Code uzantısı `.on` dosyalarını renklendirir

<!-- en: f915ecbf92 -->
### Depoyu Klonlama

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
```

<!-- en: a8f178ac89 -->
### Projeyi Derleme

```bash
./build.on build
```

Bu komut bağımlılıkları indirir ve derleyiciyi `target/standalone/dist` içine derler. Windows'ta `java -jar bootstrap/seed/onion-seed.jar build.on build` komutunu çalıştırın. Bütün görevler [Kaynaktan Derleme](building.md) sayfasındadır.

<!-- en: 0beceb94d8 -->
## Proje Yapısı

```
onion/
├── build.on                 # The build, an Onion script
├── bootstrap/seed/          # The compiler that starts the build
├── src/
│   ├── main/
│   │   ├── onion/           # Trees, scanner, standard library and other early sources
│   │   └── onion-late/      # Compiler phases, CLI entry points and other late sources
│   └── test/
│       ├── onion/
│       │   ├── src/         # Shared test helpers
│       │   └── tests/       # Test suites, *_test.on
│       └── run/             # Programs the tests use
├── batteries/               # Optional libraries
├── tools/site/              # The documentation site generator
├── run/                     # Example Onion programs
└── docs/                    # Documentation
```

<!-- en: e6944ed08e -->
## Geliştirme Akışı

<!-- en: 36218d9ec0 -->
### 1. Bir Özellik Dalı Oluşturun

```bash
git checkout -b feature/my-new-feature
```

<!-- en: 4b9ec5e013 -->
### 2. Değişiklikleri Yapın

Derleyici değişikliklerini ve testleri Onion ile yazın. Değişikliğiniz olmadan başarısız olan bir test ekleyin.

<!-- en: febd6eea24 -->
### 3. Derleyin

```bash
./build.on build
```

<!-- en: 12e523e77c -->
### 4. Testleri Çalıştırın

Çalışırken [ilgili test takımlarını çalıştırın](building.md#one-suite). PR açmadan önce hepsini çalıştırın:

```bash
./build.on test
```

<!-- en: 7077923d57 -->
### 5. Elle Deneyin

```bash
# Run a script
target/standalone/dist/bin/onion run/Hello.on

# Or compile it to class files
target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 6f791bd859 -->
### 6. Üsluba Uyun

Çevredeki koda uyun: girinti 2 boşluk, satırlar en fazla 120 karakter.

<!-- en: 4a5fb4daa1 -->
### 7. Değişiklikleri Commit Edin

```bash
git add .
git commit -m "fix(server): answer HEAD for a file"
```

<!-- en: ccaa147498 -->
### 8. Push Edin ve PR Oluşturun

```bash
git push origin feature/my-new-feature
```

Ardından GitHub'da bir Pull Request oluşturun.

<!-- en: 93e0241dcd -->
## Sık Yapılan Geliştirme İşleri

<!-- en: 567ef6380b -->
### Ayrıştırıcıyı Değiştirme

`src/main/onion-late/onion/compiler/parser/` içinde kuralın bulunduğu dosyayı değiştirin. Sonra derleyin ve `FastPathParserParity_test.on` ile `ErrorRecoveryParity_test.on` testlerini çalıştırın.

<!-- en: e15621b8b6 -->
### Dil Özelliği Ekleme

1. `parser/` içinde kuralın bulunduğu dosyayı değiştirin.
2. `AST.on` dosyasını, gerekirse `TypedAST.on` dosyasını da değiştirin.
3. `Typing.on` ve `typing/` altındaki tip denetimini değiştirin.
4. `backend/BytecodeGenerationPhase.on` ve `backend/asm/` içindeki bayt kodu üretimini değiştirin.
5. Testler ekleyin ve `./build.on test-bootstrap` komutunu çalıştırın.

Yeni bir söz dizimini derleyicinin kendisinde kullanmadan önce, onu destekleyen bir derleyici derleyin ve tohumu `./build.on update-seed` ile yenileyin.

<!-- en: 6a46ef35d0 -->
### Test Ekleme

`src/test/onion/tests/MyFeature_test.on` dosyasını oluşturun. Derleme, o dizindeki her `*_test.on` dosyasını çalıştırır.

```onion
import { regression.ShellSuite }

class MyFeatureSpec extends ShellSuite {
public:
  def this {
    test("returns the result of main") {
      val source = """
class Answer {
public:
  static def main(args: String[]): Int = 42
}
"""
      assertSuccess(42, runScript(source, "Answer.on"))
    }

    test("rejects a String where an Int is expected") {
      val codes = errorCodes("val x: Int = \"hello\"", "Wrong.on", 10)
      assert(codes.contains("E0000"), codes.toString())
    }
  }
}

new MyFeatureSpec().run()
```

Derleyiciyi derleyin, sonra testi çalıştırın:

```bash
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/MyFeature_test.on
```

<!-- en: 9169eb11fc -->
### Derleyicide Hata Ayıklama

Bir aşamanın ne ürettiğine bakın:

| Komut | Ne gösterir |
|---|---|
| `onionc --dump-ast file.on` | Ayrıştırmadan sonraki ağaç |
| `onionc --dump-typed-ast file.on` | Tip denetiminden sonraki ağacın özeti |
| `onionc --profile-compile file.on` | Her aşamanın aldığı süre |
| `javap -c -p Name.class` | Bayt kodu |

Kodu `I0000` olan bir hata, derleyicinin kendi hatasıdır. İletisi, başarısız olan aşamanın adını verir.

Bir JVM hata ayıklayıcısı da bağlayabilirsiniz. Bu komut 5005 numaralı bağlantı noktasında bekler:

```bash
ONION_JAVA_OPTS=-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005 \
  target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 1079f1f0d1 -->
## Kodun Düzeni

[Derleyici Mimarisi](../reference/compiler-architecture.md) aşamaları tek tek ele alır ve her birinin dosyalarını belirtir.

<!-- en: 966372983f -->
## Test Stratejisi

Testler, `onion.test.FunSuite` üzerine kurulu Onion sınıflarıdır. `src/test/onion/src` içindeki yardımcılar onu genişletir:

| Genişletilecek sınıf | Test edilen |
|---|---|
| `ShellSuite` | Bir programın döndürdüğü (`runScript`) veya yazdırdığı (`captureScript`) şey |
| `CompilerSuite` | Tanılar: `errorCodes`, `errorMessages`, `errors` |
| `HintSuite` | İngilizce ve Japonca iletilerdeki bir ipucu |
| `CliSuite` | Bir komut satırı aracı |
| `CorpusSuite` | Bu depodaki dosyalar, örneğin `run/` ve `docs/` |

Hata iletileri yerel ayara göre değişir ve CI testleri İngilizce ve Japonca çalıştırır. İleti metnini değil, `E0000` gibi hata kodlarını denetleyin.

Tam çalıştırma, örnek programları ve belgelerdeki örnekleri de derler.

<!-- en: 060d66a4f3 -->
## Belgeler

<!-- en: db6d50f783 -->
### Kod Belgeleri

Herkese açık Onion API'lerinde belge yorumları kullanın.

```onion
/** Return generated classes or diagnostics for the given files. */
def compile(fileNames: String[]): CompilationOutcome = compileDetailed(fileNames).toOutcome()
```

<!-- en: 0c598335f6 -->
### Kullanıcı Belgeleri

`docs/` içindeki sayfayı ve `docs/ja/` içindeki Japonca sayfayı aynı PR'de değiştirin. İşe yaradığı yerde bir kod örneği verin; testler onu derler.

<!-- en: 966f6ea5e7 -->
### Çeviriler

İngilizce ve Japonca sayfaları düzenleyin, öbür dillere dokunmayın. Onlar İngilizceyi bölüm bölüm izler:

- Çevrilen her bölüm, hangi İngilizce metinden yapıldığını belirtir: `<!-- en: 0123456789 -->`.
- İngilizce bölüm değişince site orada yeni İngilizce metni gösterir.
- Bu yüzden bir çeviri hiçbir zaman eskimiş olmaz ve PR'nizi asla durdurmaz.

Site aracını bir kez derleyin, sonra `translate` komutunu kullanın:

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
alias site='java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main'
site translate                                # what is left to translate, by language
site translate es                             # put the new English text into the Spanish pages
site translate es guide/shapes.md             # start a new page
site build                                    # check and write the site
```

1. `translate`, çevrilecek her bölümü `todo` ile işaretler: `<!-- en: 0123456789 todo -->`.
2. İşaretin altındaki metni çevirin, sonra `todo` sözcüğünü silin. İşaretin geri kalanını koruyun.
3. Kodu, bağlantıları ve başlık düzeylerini olduğu gibi bırakın. Koddaki yorumlar çevrilebilir. Başka her farkı `site build` bildirir.

**Yeni bir dil** için üç şey gerekir: `docs/site.json` içinde `translations` altında dilin kodu; adını, menü sözcüklerini ve sayfa başlıklarını içeren bir `docs/<code>/language.json`; ve bir `docs/<code>/index.md`.

<!-- en: 5eba3c031f -->
## Commit'ler ve Pull Request'ler

[CONTRIBUTING.md](https://github.com/onion-lang/onion/blob/main/CONTRIBUTING.md) bir commit'in nasıl adlandırılacağını, bir Pull Request'in neye ihtiyaç duyduğunu ve sonrasında ne olduğunu anlatır. Güvenlik sorunlarını asla bir issue'da değil, [SECURITY.md](https://github.com/onion-lang/onion/blob/main/SECURITY.md) dosyasında anlatıldığı gibi bildirin.

<!-- en: fe87a5f758 -->
## Sürüm Yayımlama

Adımlar [RELEASING.md](../RELEASING.md) dosyasındadır.

<!-- en: 28b031ee7a -->
## Sonraki Adımlar

- [Kaynaktan Derleme](building.md) - Ayrıntılı derleme yönergeleri
- [Derleyici Mimarisi](../reference/compiler-architecture.md) - Derleyicinin iç yapısı
- [Dil Belirtimi](../reference/specification.md) - Dilin ayrıntıları
