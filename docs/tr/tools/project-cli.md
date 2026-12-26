<!-- en: 4e04d60125 -->
# Proje CLI

`onion` komutu projeleri oluşturur, derler, çalıştırır, test eder ve paylaşır. Proje; içinde bir `onion.toml`, `src/` altında kaynakları ve `tests/` altında testleri olan bir dizindir. Kurulacak başka bir şey yoktur.

Tek bir dosya için proje gerekmez: `onion file.on` [onu çalıştırır](script-runner.md).

<!-- en: 3513672f8c -->
## Hızlı Başlangıç

```bash
onion new hello
cd hello
onion run
onion test
```

`onion new hello` şunları oluşturur:

```text
hello/
├── onion.toml
├── src/
│   └── main.on
└── tests/
    └── main_test.on
```

Üretilen çıktılar `hello/target/` altındadır ve `onion clean` onları siler. Git deposu başlatılmaz ve var olan hiçbir yolun üzerine yazılmaz.

Üretilen bildirim dosyası:

```toml
[package]
name = "hello"
version = "0.1.0"
```

Üretilen program:

```onion
def main(): void {
  println("Hello, hello!")
}
```

Üretilen test:

```onion
import { onion.test.FunSuite }

class MainSuite extends FunSuite {
public:
  def this {
    test("addition") {
      assertEquals(2 + 2, 4)
    }
  }
}

new MainSuite().run()
```

<!-- en: a7ddca3b26 -->
## Komutlar

```text
onion help [<command>]
onion new [--web] <name>
onion init [--web] [<name>]
onion build [--verbose]
onion run [--verbose] [-- <arguments...>]
onion test [--verbose] [--coverage] [--report-xml <path>] [<name>...]
onion check [--format text|json|github] [--deny-warnings] [<path>...]
onion debug [--at <place>] [--trace <function>] [...] <source.on> | run | test
onion explain <code>
onion mcp [--read-only]
onion search [<word>...]
onion add [--test] <group:artifact[:version]>
onion add --path <dir>
onion add --git <url> [--tag <tag> | --rev <commit>]
onion remove <name>...
onion outdated
onion update [--major] [<name>...]
onion generate migration <Name> [<column>:<type>...]
onion generate seeds
onion db:migrate [--to <version>] [--no-dump] [--database <url>]
onion db:rollback [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:redo [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:status [--database <url>]
onion db:schema:load [--database <url>]
onion db:schema:dump [--database <url>]
onion db:seed [--database <url>]
onion db:setup [--database <url>]
onion package [--native] [-o <file>]
onion publish [--dry-run | --release]
onion clean
onion doc [-d <dir>] [<source.on>...]
onion fmt [--check] [<path>...]
onion migrate [--check] [-classpath <path>] <path>...
```

<!-- en: 2653884428 -->
### `onion help`

`onion help` her komutu birer satırlık açıklamayla listeler. `onion help <command>` veya `onion <command> --help` komutun nasıl yazıldığını ve seçeneklerinin ne anlama geldiğini gösterir:

```text
$ onion help package
Write one jar that runs with java -jar, or one native program.

Usage:
  onion package [--native] [-o <file>]

Options:
  --native             Write a program that needs no Java and starts in milliseconds (needs GraalVM)
  -o <file>            Where to write it
```

Yanlış yazılan bir komut için öneri verilir ve çıkış kodu `2` olur:

```text
$ onion buidl
error: `buidl` is neither an onion command nor a file.
Did you mean `onion build`?
`onion help` lists the commands.
```

`--` işaretinden sonrası programa aittir: `onion run -- --help` programın kendi yardımını gösterir.

<!-- en: 1f5f4633be -->
### `onion init`

Bulunulan dizini projeye dönüştürür:

```text
$ cd notes
$ onion init
Created /home/me/notes/src/main.on
Created /home/me/notes/tests/main_test.on
Created /home/me/notes/onion.toml
```

- **Ad**, dizinin adıdır; diğer karakterler `-` olur. `onion init <name>` adı belirler.
- **Var olan hiçbir şey değiştirilmez.** `src/main.on` yalnızca `src/` içinde hiç `.on` dosyası yoksa, `tests/main_test.on` ise yalnızca `tests/` içinde hiç test yoksa yazılır.
- **`src/` dışındaki `.on` dosyaları** taşınmaz, listelenir. Projeye ait olanları siz taşıyın.

<!-- en: 787cf7ca44 -->
### `onion new --web`

Bunun yerine bir web uygulaması oluşturur: tipli bir JSON API'si, onu kullanan bir sayfa ve bir test. Bkz. [Web Uygulamaları](../guide/web-apps.md).

- `onion init --web` onu bulunulan dizinde oluşturur.
- `src/`, `tests/` veya `web/` varsa hiçbir şey yazmadan reddeder.

<!-- en: 9b0bc14b4d -->
### `onion run` başarısız olduğunda

Yakalanmamış bir istisna; dosyası, satırı ve oraya götüren çağrılarla bildirilir. Çıkış kodu `1` olur:

```text
$ onion run
src/ink.on:2: error: IllegalArgumentException: negative count: ink
  2 |   if n < 0 { throw new IllegalArgumentException("negative count: " + name) }
  called from src/main.on:2 (main)
  (onion run --verbose shows the full JVM trace)
```

`--verbose` Java'nın yığın izini ekler.

<!-- en: 60fca02759 -->
### `onion test <name>...`

Yalnızca adı verilen metinlerden birini içeren testleri çalıştırır:

```text
$ onion test "adds two"
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
```

- **Aranan yer**, `onion test` komutunun yazdırdığı addır: `<file> / <suite> / <test>`. Büyük ve küçük harf farklıdır.
- **Bir dosyanın yolu** dosyanın tamamını çalıştırır: `onion test math_test`.
- **Test takımı olmayan dosyalar** yalnızca yolları eşleştiğinde çalışır.
- **Eşleşme olmaması bir hatadır** ve çıkış kodu `1` olur; böylece yanlış yazılmış bir ad başarı gibi görünmez.
- Yine de her test dosyası derlenir. Derlenemeyen bir dosya, yolu eşleşmedikçe yalnızca not edilir.
- Test takımı bildiren bir dosya, testlerini bulmak için başlatılır; bu yüzden kendi üst düzey kodu çalışır.

<!-- en: 3e48279e8b -->
### `onion test --report-xml`

Sonuçları JUnit XML olarak yazar; böylece CI hangi testlerin başarısız olduğunu gösterebilir:

```bash
onion test --report-xml target/test-reports/junit.xml
```

Özet ve çıkış kodu aynı kalır. Yazılamayan bir rapor başlı başına bir hatadır.

<!-- en: d5878a8ef2 -->
### `onion test --coverage`

Testlerin `src/` içindeki hangi satırları çalıştırdığını gösterir:

```text
$ onion test --coverage
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
Line coverage: 83.3% (35 of 42 lines)
Wrote /home/me/calc/target/coverage/index.html and /home/me/calc/target/coverage/cobertura.xml
```

| Dosya | Kimin için |
|---|---|
| `target/coverage/index.html` | İnsanlar: her dosyanın oranı ve çalışan ile çalışmayan satırları gösteren kaynağı |
| `target/coverage/cobertura.xml` | CI: GitLab, Jenkins, Azure DevOps ve Codecov'un okuduğu Cobertura biçimi |

- **Yalnızca kod içeren satırlar sayılır.** Boş satırlar, yorumlar ve kapanış ayraçları sayılmaz.
- **Bir satır, kodunun herhangi bir parçası çalıştığında çalışmış sayılır.** Tek satırdaki `if a { b() } else { c() }` hangi dalın çalıştığını söylemez.
- **Test adları verildiğinde** rapor yalnızca o testleri kapsar. Her çalıştırma raporu değiştirir.
- **Ölçülmeyenler:** testlerin kendileri, bağımlılıklar, alan ilklendiricileri ve bir testin ayrı süreç olarak başlattığı programlar.
- Çıkış kodu yine yalnızca testlerin geçip geçmediğini söyler.

<!-- en: 44bb7890e0 -->
### `onion check`

Hiçbir şey çalıştırmadan hataları ve uyarıları bulur:

```text
$ onion check
src/main.on:3:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  3 | val x: Int = "s"
    |              ~~~
Checked 12 file(s): 1 error(s), 0 warning(s)
```

- **Bir projede** `src/` ve `tests/` altındaki her dosyayı denetler. `onion build` testleri derlemez.
- **Yollar verildiğinde** o betikleri ve dizinleri denetler. Bir projenin dosyası tüm projesiyle birlikte, bir betik ise tek başına denetlenir.
- **Kodunuz çalışmaz** ve projeye hiçbir şey yazılmaz. Derlemenin değerlendirdiği sözleşme yüklemleri de değerlendirilmez: `onion build` yine de `E0113` bildirebilir. Projenin yol veya git ile bağımlı olduğu diğer Onion projeleri istisnadır: derlemede olduğu gibi önce onlar derlenir.
- **Çıkış kodu** hata olduğunda `1` olur. `--deny-warnings` uyarı için de `1` yapar.
- **`--hook`**, bir düzenlemeden sonra kodlama ajanı içindir: [Yapay Zekâ Ajanıyla Onion](ai-agents.md#checking-from-another-agent).

| `--format` | Kimin için |
|---|---|
| `text` | İnsanlar. Varsayılan budur |
| `json` | Programlar: `diagnostics` her birinin dosyasını, konumunu, önem derecesini, kodunu ve iletisini içerir |
| `github` | GitHub Actions; her iletiyi pull request'in ilgili satırında gösterir |

<!-- en: bc6826affa -->
### `onion debug`

Projeyi (`onion debug run`), testlerini (`onion debug test <name>`) veya bir betiği çalıştırır ve istisnalarda, satırlarda ve fonksiyonlarda değişkenleri bildirir. Bkz. [Hata Ayıklama](../guide/debugging.md#see-the-variables-without-stepping).

<!-- en: 16ffc11f1b -->
### `onion explain`

Bir hata veya uyarı kodunun ne anlama geldiğini, kurulu sürümün belgelerinden söyler:

```text
$ onion explain E0066
`E0066` — Raw generic type not allowed

A generic type was used without type arguments. ...
```

Ağ gerektirmez. Japonca yerel ayarda metin Japoncadır.

<!-- en: 600cb420d4 -->
### `onion mcp`

Bir Model Context Protocol sunucusu başlatır; böylece bir yapay zekâ ajanı Onion kodunu denetleyip çalıştırabilir ve bilgi arayabilir. Bkz. [Yapay Zekâ Ajanıyla Onion](ai-agents.md).

<!-- en: 996cf12e09 -->
### `onion search`

Herkese açık bir listede Onion kütüphanelerini bulur ve her birini ekleyen komutu yazdırır:

```text
$ onion search claude
onion-llm - Calls Claude and reads the answer back as a typed record
  https://github.com/onion-lang/onion
  onion add org.onion-lang:onion-llm
```

- **Her sözcük** ad, açıklama veya adresle **eşleşmelidir**. Büyük ve küçük harf aynıdır. Sözcük verilmezse listenin tamamı yazdırılır.
- **Yalnızca Onion kütüphaneleri listelenir.** Java kütüphaneleri için [central.sonatype.com](https://central.sonatype.com) adresinde arama yapın.
- **Kütüphanenizi eklemek için** [libraries.toml](https://github.com/onion-lang/onion/blob/main/libraries.toml) dosyasına birkaç satır ekleyen bir pull request açın. Kütüphane Maven Central'da veya sürüm etiketi olan bir git deposunda olmalıdır. Listede yer almak, kodun incelendiği anlamına gelmez.

<!-- en: 43cd83827d -->
### `onion add`

`onion.toml` dosyasına bir bağımlılık ekler:

```text
$ onion add com.google.code.gson:gson
Resolving com.google.code.gson:gson:2.15.0
Added "com.google.code.gson:gson" = "2.15.0"
$ onion add --path ../greeter
Added greeter = { path = "../greeter" }
```

- **Sürüm verilmezse** ön sürüm olmayan en yeni sürümü alır; önce projenin depolarına, sonra Maven Central'a bakar. `group:artifact:version` bir sürüm belirtir.
- **Önce denetler.** Çözümlenemeyen bir kütüphane hiçbir şeyi değiştirmez.
- **Zaten orada olan bir kütüphane** yerinde yeni sürüme geçer.
- **`--test`** onu [yalnızca testler için](#test-dependencies) ekler.
- **`--path <dir>`** [başka bir Onion projesini](#another-project-by-path) kendi adıyla ekler.
- **`--git <url>`** [git deposundaki bir Onion projesini](#a-project-from-git) kendi adıyla ekler. `v1.2.0` gibi en yeni sürüm etiketini alır; `--tag` ve `--rev` belirli birini seçer.
- **Dosyanın geri kalanı**, yorumlar dahil, **olduğu gibi kalır**.

`onion.lock` bir sonraki `build`, `run` veya `test` ile güncellenir.

<!-- en: 3205442b29 -->
### `onion outdated`, `onion update`

`outdated` daha yeni sürümü olan bağımlılıkları listeler. `update` kodunuzu bozmaması beklenenleri alır:

```text
$ onion outdated
Library                    Now       Compatible  Newest
com.google.code.gson:gson  2.10.1    2.15.0      2.15.0
com.google.guava:guava     31.1-jre  -           33.8.0-jre
$ onion update
Changed com.google.code.gson:gson from 2.10.1 to 2.15.0
com.google.guava:guava 33.8.0-jre may break your code. To take it: onion update --major com.google.guava:guava
```

- **Uyumlu**, ilk sayının aynı olması demektir: 2.10'dan 2.15'e. 1.0'dan önce ilk iki sayının aynı olması demektir: 0.4.1'den 0.4.9'a. Bu bir gelenektir; bir kütüphane buna uymayabilir, bu yüzden testlerinizi çalıştırın.
- **`--major`** sayısı ne olursa olsun en yeni sürümü alır.
- **Adlar** güncellemeyi sınırlar: `onion update gson`. İki kütüphanenin kısa adı aynıysa `group:artifact` yazın.
- **Ya hepsi ya hiçbiri.** Yeni sürümler birlikte çözümlenemezse `onion.toml` olduğu gibi kalır.
- **Bir git bağımlılığı** daha yeni bir sürüm etiketine geçer. `rev` veya `path` kullanan bağımlılıklara dokunulmaz.
- **Ön sürümler atlanır**; zaten bir ön sürüm kullanıyorsanız atlanmaz. Bir varyant kendisi olarak kalır: `-jre` asla `-android` olmaz.

<!-- en: 2a9c845e1d -->
### `onion remove`

`onion.toml` dosyasından bağımlılık çıkarır:

```text
$ onion remove gson
Removed "com.google.code.gson:gson" = "2.15.0"
```

<!-- en: 74f9f7421d -->
### `onion generate migration`, `onion db:`

Bir veritabanının tablolarını adım adım değiştirir. [Veritabanı kılavuzu](../guide/database.md#change-the-schema) bunların nasıl kullanıldığını, [başvuru](../reference/stdlib.md#schema-migrations) ise bir geçişte neler yazılabileceğini gösterir.

```text
$ onion generate migration AddEmailToUsers email:string:uniq
Created db/migrate/20261223093000_add_email_to_users.on
$ onion db:migrate --database jdbc:sqlite:app.db
```

- **Ne yazılacağını ad söyler.** `Create<Table>`, `Add<What>To<Table>` ve `Remove<What>From<Table>` sütunları kullanır. Başka her ad boş bir `change` verir.
- **Bir sütun** `<name>:<type>` biçimindedir. Tipten sonraki `!` NULL'u yasaklar. Sondaki `:index` veya `:uniq` bir dizin ekler. Tipler şunlardır: `string`, `text`, `integer`, `bigint`, `float`, `decimal`, `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` ve `references`.
- **Dosyanın adı** UTC saati ile sınıfın adından oluşur. Sınıfın adı farklıysa derleme başarısız olur.
- **Veritabanı** `--database <url>` ile, yoksa `DATABASE_URL` ile verilir. İkisi de JDBC adresi, `postgres://user:password@host/name`, `mysql://...`, `mariadb://...` veya `sqlite:<file>` kabul eder. Sürücüsü `[dependencies]` içinde olmalıdır.
- `db:migrate --to <version>` ileriye veya geriye doğru bir sürüme gider. `--to 0` her şeyi geri alır.
- `db:rollback` ve `db:migrate:redo`, `--steps <n>` kabul eder.
- **`db/schema.on`**, tablolar değiştiyse bu üç komutun her birinden sonra yazılır. `--no-dump` ona dokunmaz; kaynak ağacı olmayan bir sunucu içindir. `db:schema:dump` onu istenen her an yazar.
- `db:schema:load`, `db/schema.on` dosyasındaki tabloları boş bir veritabanında oluşturur. `db:seed`, `onion generate seeds` komutunun oluşturduğu `db/seeds.on` dosyasını çalıştırır. `db:setup` ikisini de yapar.
- `--verbose` bir hataya Java'nın yığın izini ekler.

<!-- en: 6ad80e04ef -->
### `onion package`

Projeyi, yalnızca Java 17 veya sonrasıyla çalışan tek bir jar olarak yazar. Orada Onion'un kurulu olması gerekmez:

```text
$ onion package
Packaged /home/me/hello/target/hello-0.1.0.jar
$ java -jar target/hello-0.1.0.jar
Hello, hello!
```

- **Dosya** `target/<name>-<version>.jar` yolundadır. `-o <file.jar>` onu, bulunulan dizine göre başka bir yere yazar.
- **Jar'ın içinde** projenin sınıfları, çözümlenmiş bağımlılıkları ve Onion'un çalışma zamanı kütüphanesi vardır. Derleyici dışarıda bırakılır.
- **`onion run` neyi başlatıyorsa onu başlatır**; bu yüzden projenin tam olarak bir [giriş noktası](#entrypoint-convention) olmalıdır. Argümanlar doğrudan programa gider: `java -jar app.jar --help`.
- **Çıkış kodu**, `main` sıfırdan farklı bir sayı döndürdüğünde veya istisna fırlattığında `1` olur. Yakalanmamış bir istisna Java'nın yığın izini yazdırır.
- **Aynı girdiler aynı baytları verir.** Girişlerin zamanı ve sırası sabittir.

Bağımlılıkların jar'ları tek jar'da birleştirilir:

| Birden çok jar'da bulunan | Ne olur |
|---|---|
| `META-INF/services/*` | Sağlayıcı listeleri birleştirilir |
| Diğer her dosya | Sınıf yolu sırasına göre ilki kazanır |
| Bir jar'ın imzası, bildirimi veya `module-info.class` dosyası | Dışarıda bırakılır |

<!-- en: bfd8c085e9 -->
#### Yerel program

`onion package --native`, Java gerektirmeyen ve milisaniyeler içinde başlayan tek bir çalıştırılabilir dosya yazar:

```text
$ onion package --native
Building hello with native-image. This takes a minute or two.
Packaged /home/me/hello/target/hello
$ ./target/hello
Hello, hello!
```

JDK 21 veya sonrası için [GraalVM](https://www.graalvm.org/downloads/) ile gelen `native-image` gerekir. Onion önce `GRAALVM_HOME`, sonra `JAVA_HOME`, sonra `PATH` içine bakar.

|  | `onion package` | `onion package --native` |
|---|---|---|
| Çalıştığı yer | Java 17 olan her sistem | Derlendiği sistem ve işlemci |
| Başlangıç | Yaklaşık 0,1 saniye veya daha fazla | Birkaç milisaniye |
| Uzun hesaplamalar | Daha hızlı: JVM çalışırken eniyiler | Çoğu zaman daha yavaş |
| Uygun olduğu işler | Sunucular, veri işleri | Komut satırı araçları, küçük kapsayıcılar |

**Sınıfları adlarıyla bulan bir kütüphane çalışma zamanında başarısız olabilir.** Birçok kütüphane `native-image` için gereken listeleri içerir. İçermeyen biri için [kılavuzuna](https://www.graalvm.org/latest/reference-manual/native-image/metadata/) bakın. Onion'un kendi kütüphanesi, record'lar ve JSON hiçbir şey gerektirmez.

<!-- en: f17562d822 -->
### `onion publish`

Bir kütüphaneyi Maven Central'a koyar; orada herkes onu `onion add group:name` ile ekleyebilir. Hesap açmadan paylaşmak için [bir git deposu](#a-project-from-git) yeterlidir.

**Bir kez:**

1. [central.sonatype.com](https://central.sonatype.com) adresinde oturum açın ve bir ad alanını doğrulayın. GitHub ile oturum açmak size `io.github.<user>` verir.
2. [central.sonatype.com/usertoken](https://central.sonatype.com/usertoken) adresinde bir kullanıcı belirteci oluşturun. `CENTRAL_USERNAME` ve `CENTRAL_PASSWORD` değişkenlerini onun iki yarısına ayarlayın.
3. `gpg --gen-key` ile bir GPG anahtarı oluşturun ve açık yarısını bir anahtar sunucusuna gönderin: `gpg --keyserver keyserver.ubuntu.com --send-keys <key id>`. `gpg` parolayı sorar; CI gibi soramayacağı yerlerde `PGP_PASSPHRASE` değişkenini ayarlayın.
4. Kütüphanenin ne olduğunu `onion.toml` içinde yazın. Bütün anahtarlar zorunludur:

```toml
[publish]
group = "io.github.someone"
description = "Greets people"
license = "MIT"                      # an SPDX name; "MIT OR Apache-2.0" for a choice
repository = "https://github.com/someone/greeter"
developer = "Some One"
```

**Her sürüm için:**

```text
$ onion publish --dry-run
Checked io.github.someone:greeter:1.0.0. Nothing was signed or uploaded:
  target/publish/io/github/someone/greeter/1.0.0/greeter-1.0.0.jar
  ...
$ onion publish
Uploaded io.github.someone:greeter:1.0.0 as deployment 2f6c...
Maven Central accepted io.github.someone:greeter:1.0.0. Press Publish to release it, for good: https://central.sonatype.com/publishing/deployments
```

- **Yayımlanan sürüm kalıcıdır.** Değiştirilemez ve silinemez. Bu yüzden `onion publish` son adımdan önce durur ve sayfadaki Publish düğmesine siz basarsınız. `--release` onu da yapar.
- **`--dry-run`** hesap da anahtar da gerektirmez. Sonrasında `target/publish` bir Maven deposudur: kütüphaneyi denemek için onun `file:` URL'sini başka bir projenin [`[[repositories]]`](#repositories) bölümüne yazın.
- **Yayımlananlar:** sınıflar, bağımlılıkları içeren bir POM, kaynaklar ve `onion doc` komutunun oluşturduğu sayfalar. Kullananlar kütüphanenin üst düzey fonksiyonlarını adıyla çağırabilir.
- **Her dosyanın bir `module` bildirimi olmalıdır.** Olmazsa bir sınıf başka bir kütüphanenin sınıfıyla çakışabilir.
- **Projenin kendi programı dışarıda bırakılır:** yani `onion run` komutunun başlattığı dosya. Kütüphane onu kullanmamalıdır.
- **Bağımlılıklar da yayımlanmış olmalıdır.** `path` ve `git` bağımlılıkları ile anlık sürümler reddedilir.

<!-- en: db99ae7e8c -->
### `onion fmt`

Boşlukları düzenler. Bir projede `src/` ve `tests/` altındaki her şeyi biçimlendirir:

```bash
onion fmt
```

Yollar verildiğinde o dosyaları ve dizinleri, proje dışında da biçimlendirir:

```bash
onion fmt scripts/
```

`--check` hiçbir şey yazmaz, değişecek dosyaları listeler ve varsa `1` ile çıkar. Bunu CI'da kullanın:

```bash
onion fmt --check
```

| Neyi değiştirir | Önce | Sonra |
|---|---|---|
| Virgül veya noktadan önceki boşluk | `f(a , b)` | `f(a, b)` |
| Eksi işaretinden sonraki boşluk | `f(- 1)` | `f(-1)` |
| Dosya sonunda eksik olan satır sonu |  | eklenir |

Geri kalan her şey baytı baytına aynı kalır:

- **Girintiler.** Bir satır, parantez olmadan üstündeki satırı sürdürebilir; bu yüzden doğru girinti süslü ayraçlardan anlaşılamaz.
- **Satır sonları.** Bir satır sonu bir deyimi bitirebilir; bu yüzden onu taşımak programı değiştirebilir.
- **Parantezlerin çevresindeki boşluklar.** Çoğu zaman sütunları hizalarlar.

Bir dosyayı yazmadan önce, yeni metnin eskisiyle aynı simgelere ve yorumlara sahip olduğunu denetler. Değilse dosya olduğu gibi kalır ve komut bir hata bildirir.

<!-- en: c649cc5f66 -->
### `onion migrate`

Eski bir Onion'un kabul ettiği kodu bugün derlenecek biçimde yeniden yazar. Dosyaları yerinde değiştirir ve her değişikliği yazdırır:

```bash
onion migrate scripts/
```

```text
scripts/old.on:5:3: ret -> yield
Migrated 1 of 4 file(s)
```

| Ne | Önce | Sonra |
|---|---|---|
| Örüntü eşleme | `select n { case 1, 2: a() else: b() }` | `n match { case 1 \| 2 => a() case _ => b() }` |
| Nesnenin kendisi | `self` | `this` |
| Bir fonksiyon tipi | `Function1[Int, Int]` | `Int -> Int` |
| Bir `do` bloğunun son değeri | `ret a + b` | `yield a + b` |
| Rastgele bir tamsayı | `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)` |
| Bir record'un `law` yan tümcesi | `law rt(p: Pt) { e }` | `public: static def rt(p: Pt): Boolean ensures result = e` |
| Bir `example` | `example { e }` | `static def example1(): Boolean ensures result = e` |

- **Bir programın dosyalarını birlikte verin:** `onion migrate src/ tests/`. Birbiriyle ilgisiz betikleri teker teker dönüştürün. Bir dizinde `.on` dosyaları aranır.
- **`--check`** hiçbir şey yazmaz, neyin değişeceğini yazdırır ve değişecek bir şey varsa `1` ile çıkar.
- **Yalnızca kod değişir.** Dizeler, yorumlar ve boşluklar olduğu gibi kalır. Bir dizenin `#{...}` bölümündeki kod da değiştirilir.
- **Kararı derleyici verir.** `ret` veya `self` gibi eski bir sözcük sizin verdiğiniz bir ad olabilecekse, dosya yalnızca yazıldığı hâliyle derlenmiyor ve değişiklikten sonra derleniyorsa değiştirilir.
- **Tahmin etmez.** Karar veremediği şeyi satırı ve derleyicinin hatasıyla birlikte yazdırır; dosya olduğu gibi kalır. Bu durumda çıkış kodu `1` olur. O hatayı giderin veya satırı elle değiştirin.
- **`-classpath <path>`** bir kütüphanenin jar'ı gibi başka yerden gelen sınıfları belirtir.

[1.0'a geçiş](../migration/pre-1.0.md), otomatik yeniden yazımı olmayanlar dahil her değişikliği açıklar.

<!-- en: 535f6fe38b -->
### `onion doc`

API belgelerini HTML olarak yazar. Bir projede `src/` belgelerini `target/doc` içine yazar:

```bash
onion doc
```

`-d <dir>` başka bir yere yazar. Kaynak dosyalar verildiğinde proje dışında da çalışır:

```bash
onion doc -d api src/main.on src/util.on
```

Sayfalar sınıfların, arayüzlerin, record'ların, enum'ların ve metotların `/** … */` yorumlarını gösterir.

<!-- en: 41bb212611 -->
### Komutların çalıştığı yerler ve çıkış kodları

Proje komutları `onion.toml` dosyasını önce bulunulan dizinde, sonra sırayla üst dizinlerde arar. Bu yüzden `src/` içinden veya projenin başka herhangi bir dizininden de çalışırlar.

| Çıkış kodu | Anlamı |
|---|---|
| `0` | Başarılı oldu |
| `1` | Proje, bildirim dosyası, derleme, bir test veya program başarısız oldu |
| `2` | Komut satırı yanlış |

<!-- en: 7cea14741c -->
## Bildirim dosyası

`onion.toml` için iki anahtarlı `[package]` gerekir:

- `name`: bir harf, ardından harfler, rakamlar, `_` ve `-`.
- `version`: `0.1.0` gibi bir [SemVer 2.0](https://semver.org/spec/v2.0.0.html) sürümü.

Onion'un bilmediği bir anahtar veya tablo hatadır; böylece yanlış yazılan bir ad gözden kaçmaz.

<!-- en: 08007a2308 -->
### `[dependencies]`

Maven'dan gelen kütüphaneler, her satırda bir tane, `"group:artifact" = "version"` biçiminde:

```toml
[package]
name = "report"
version = "0.1.0"

[dependencies]
"org.postgresql:postgresql" = "42.7.3"
"com.fasterxml.jackson.core:jackson-databind" = "2.17.0"
```

- **Adı tırnak içine alın,** çünkü iki nokta içerir.
- **Sürümler kesindir.** Aralıklar (`[1.0,2.0)`), `1.+`, `LATEST`, `RELEASE` ve `latest.*` hatadır. `-SNAPSHOT` sürümü kabul edilir.
- **Bir kütüphanenin ihtiyaç duyduğu kütüphaneler** hem derlemede hem çalıştırmada birlikte gelir.
- **Bulunamayan bir kütüphane**, onu adıyla belirten bir iletiyle derlemeyi başarısız kılar.

Tek bir betik bunun yerine en başına `//> using dep "group:artifact:version"` yazar: bkz. [Betik Çalıştırıcı](script-runner.md).

<!-- en: 8ac4858a26 -->
### `[test-dependencies]`

Yalnızca testlerin kullandığı kütüphaneler; `[dependencies]` içindeki gibi yazılır:

```toml
[test-dependencies]
"com.h2database:h2" = "2.3.232"
```

`onion add --test com.h2database:h2` bu girişi sizin için yazar.

- **`onion test` ve `onion check`** bunları `tests/` içindeki dosyalar için kullanır; düzenleyici de öyle.
- **`build`, `run`, `package` ve `publish`** bunları yok sayar. İndirilmezler, paketlenen jar'da yer almazlar ve kütüphanenizi kullananlardan istenmezler.
- **Programın sürümleri kazanır.** İkisi de bir kütüphaneye ihtiyaç duyduğunda, testler programın çalıştığı sürümle çalışır. Bu sizin yazdığınız sürüm değilse ilk çalıştırma bir not yazdırır.
- **`onion.lock` bunları** kendi bölümü olan `[test]` içinde **sabitler**. `[dependencies]` değiştiğinde o bölüm atılır; bu yüzden dosyayı commit etmeden önce `onion test` çalıştırın.
- Bir kütüphanenin iki tabloda birden olması hatadır. Yol veya git ile verilen bir proje de öyledir: onu `[dependencies]` içine yazın.

<!-- en: bc5451d4ac -->
### Yolla verilen başka bir proje

`[dependencies]` başka bir Onion projesini diziniyle de belirtebilir:

```toml
[dependencies]
greeter = { path = "../greeter" }
```

Anahtar, o projenin `onion.toml` dosyasındaki `name` değeridir. Yol, bu projenin `onion.toml` dosyasına göredir.

```onion
// greeter/src/greet.on
def shout(s: String): String = s.toUpperCase()

// app/src/main.on
println(shout("hello"))
```

- **Kullanabilecekleriniz:** sınıfları ve adıyla üst düzey fonksiyonları. Kendi programındaki (`onion run` komutunun başlatacağı dosyadaki) fonksiyonlar dışarıda bırakılır.
- **Ne zaman derlenir:** `build`, `run`, `test` ve `package`, kendi dizininde `onion build` çalıştırılmış gibi önce onu derler. Oradaki bir değişiklik bu projeyi de yeniden derletir.
- **Kendi bağımlılıkları birlikte gelir**; hem yollar hem Maven koordinatları. Maven olanları bu projenin `onion.lock` dosyası kaydeder. İki proje bir kütüphanenin farklı sürümlerini isterse yenisi kullanılır.
- **Sınıf adları farklı olmalıdır.** İki projede birden bulunan bir sınıf, onu adıyla belirten bir hatadır. Bir dosyanın üst düzey kodu bir sınıf sayılır: iki projede birden bulunan `util.on`, `utilMain` olarak çakışır. Birinin adını değiştirin veya onu `module <name>` ile başlatın. İki `src/main.on` programı, kütüphaneninkini başka bir şey kullanmadıkça sorun olmaz.
- Birbirine döngüsel olarak bağımlı projeler hatadır.

<!-- en: 78750e408d -->
### Git'ten bir proje

Git deposundaki bir Onion projesi de bağımlılık olabilir. Kimsenin onu bir yerde yayımlaması gerekmez:

```toml
[dependencies]
greeter = { git = "https://github.com/someone/greeter", tag = "v1.0.0" }
```

```text
$ onion run
Fetching https://github.com/someone/greeter v1.0.0
Hello, app
```

[Yolla verilen bir proje](#another-project-by-path) gibi kullanılır. Bir kütüphaneyi bu yolla paylaşmak için `onion.toml` deponun en üstünde olacak şekilde push edin ve commit'i etiketleyin.

- **`tag` veya `rev`:** birini verin. `rev` tam bir commit'tir, 40 onaltılık rakam. Dallar hareket ettiği için kabul edilmez.
- **URL** `https://`, `ssh://`, `git@host:path` veya `file://` biçimindedir. Özel depolar kendi ssh anahtarlarınız ve git kimlik bilgisi yardımcınızla çalışır. URL içindeki parola reddedilir.
- **`onion.lock`** her etiketin **commit'ini kaydeder**. Sonradan taşınan bir etiket, siz `onion.lock` dosyasını silene kadar hiçbir şeyi değiştirmez.
- **`git` komutu kurulu olmalıdır.** Yalnızca bu makinede henüz olmayan bir commit için kullanılır. Dosyalar Onion'un önbellek dizininde tutulur; bu yüzden `onion clean` yeniden indirmeye yol açmaz.
- **İki kütüphanenin** üçüncü birinin **farklı sürümlerini istemesi** hatadır. Kullanılacak olanı kendi `[dependencies]` bölümünüze ekleyin; sizin girişiniz kazanır. Kendi değişikliğinizi denemek için bu bir `path` de olabilir.
- Bir kütüphane başka projeleri yolla yalnızca kendi deposunun içinde belirtebilir. Git alt modülleri indirilmez ve sembolik bağlantılar izlenmez.

<!-- en: 60f921ed58 -->
### `[[repositories]]`

Ek Maven depoları. Yazıldıkları sırayla, Maven Central'dan **önce** aranırlar:

```toml
[[repositories]]
url = "https://nexus.example.com/repository/maven-public"
```

URL mutlaktır ve `http`, `https` veya `file` ile başlar. Her biri için bir `[[repositories]]` yazın.

<!-- en: 8794df4ab6 -->
### Kütüphaneler nerede tutulur

İndirilen kütüphaneler Onion'un önbellek dizini altındaki `ivy/` içinde tutulur ve bütün projeler onları kullanır. `ONION_CACHE_DIR` o dizini taşır. `file` deposundan gelen bir kütüphane bulunduğu yerde kullanılır.

<!-- en: 59a8163c6b -->
### `onion.lock`

Derleme, `onion.toml` yanına `onion.lock` yazar. **Onu commit edin**; böylece herkes aynı kütüphanelerle derler.

- Kütüphanelerinizin ihtiyaç duydukları dahil, her kütüphanenin sürümünü ve SHA-256 değerini **kaydeder**.
- `[dependencies]` içindeki bir sürümü veya bir depoyu değiştirdiğinizde **yeniden yazılır**. Satırların sırasını değiştirmek sayılmaz.
- **Bir [git bağımlılığı](#a-project-from-git) için** etiketin gösterdiği commit'i tutar.
- **`onion clean` ona dokunmaz.**
- Bir derleme kütüphaneleri bulduktan sonra **ağ gerekmez**; ta ki kilit değişene, bir kütüphane dosyası eksik olana veya siz `onion clean` çalıştırana kadar.

Bir dosyanın içeriği kilitte yazandan farklıysa derleme durur:

```text
error: Resolved dependencies do not match onion.lock:
different bytes for the same file:
  postgresql-42.7.3.jar
    locked 8f3a...
    found  1c90...
A published version's bytes should never change. Check the repository, or delete onion.lock
to accept what it is serving now.
```

Sürümler farklı olduğunda da durur:

```text
error: Resolved dependencies do not match onion.lock:
not in the lock: lib-2.0.0.jar
missing: lib-1.0.0.jar
resolved versions differ from the lock:
  com.example:lib  locked 1.0.0  resolved 2.0.0
The artifacts resolved differently from the ones the lock records; no file's bytes changed.
Delete onion.lock to resolve again and record the new answer.
```

<!-- en: a698bd8575 -->
## Kaynak Düzeni

| Dosyalar | Nedir |
|---|---|
| `src/**/*.on` | Program. En az bir tane gerekir |
| `db/migrate/`, `db/schema.on`, `db/seeds.on` | Bu da programın parçasıdır: [veritabanı](../guide/database.md) |
| `tests/**/*_test.on` | Testler. Hiç olmaması da sorun değildir |

Sembolik bağlantılar izlenmez.

<!-- en: d647ebb9d6 -->
## Derleme Önbelleği

`onion build` projeyi bir kez derler ve sonucu `target/` içinde tutar. `run` ve `test` de onu kullanır:

```text
$ onion build
Built hello (1 classes)
$ onion build
Built hello (cached)
```

- Bir kaynak, `onion.toml`, bir kütüphane, Java sürümü veya Onion'un kendisi değiştiğinde **her şey yeniden derlenir**. Bunun için asla `onion clean` gerekmez.
- **Başarısız olan bir derleme**, son başarılı derlemenin sınıflarını korur.

<!-- en: 11ca4b4626 -->
## Giriş Noktası Kuralı

`onion run`, `src/` içinde program olan tek dosyayı başlatır:

1. Üst düzeyinde `println("hi")` veya `val n = 1` gibi bir deyim varsa `src/main.on`.
2. Üst düzey bir `main` fonksiyonu bildiren dosya.
3. Üst düzey bir `tool` bildiren ve üst düzeyinde ne `main` ne de deyim bulunan dosya.

Böyle bir dosya yoksa veya birden çoksa durur ve ne bulduğunu söyler.

`--` işaretinden sonraki argümanlar programa gider. Bir [tool](../guide/tools.md) o zaman betikteki gibi yanıt verir:

```text
$ onion run -- --help
usage: meeting-summary <notes> <out>
  ...
$ onion run -- samples/notes.md out.json --plan
plan: `summarize` would
  read    derived from notes = samples/notes.md
  write   derived from out = out.json
  ...
```

Kullanım satırı projenin adını gösterir.

<!-- en: 58c0e45301 -->
## Test Etme

<!-- en: 4448331518 -->
### Onion'da adlandırılmış testler

Bunu `tests/math_test.on` olarak kaydedip `onion test` çalıştırın. Standart kütüphane `onion.test.FunSuite` sınıfını içerir. Dışarıdan bir test çatısı gerekmez.

```onion
import { onion.test.FunSuite }

class MathSuite extends FunSuite {
public:
  def this {
    test("adds two integers") {
      assertEquals(2 + 3, 5)
    }

    test("rejects invalid input") {
      val error = intercept(IllegalArgumentException::class) {
        throw new IllegalArgumentException("negative size")
      }
      assertEquals(error.getMessage(), "negative size")
    }
  }
}

new MathSuite().run()
```

Kurucu, test durumlarını kaydeder. `run()` onları bildirildikleri sırayla çalıştırır. Başarısız bir doğrulama, sonraki durumun çalışmasını engellemez. Her durumun terminalde ve `--report-xml` çıktısında kendi sonucu olur. Dosya tek bir çıktı yakalamasını paylaşır; bu, başarısızlıkta veya `--verbose` ile bir kez gösterilir.

- `assert(condition)` isteğe bağlı bir ileti kabul eder. `fail(message)` hemen başarısız olur.
- `assertEquals(actual, expected)` ve `assertNotEquals(actual, expected)`, diziler dahil değerleri karşılaştırır.
- `intercept(ExceptionType::class) { ... }` eşleşen istisnayı döndürür. Farklı bir istisna veya hiç istisna olmaması testi başarısız kılar.
- Hazırlık ve temizlik için `beforeAll()`, `beforeEach()`, `afterEach()` veya `afterAll()` metotlarını geçersiz kılın. Temizlik başarısızlıkta bile çalışır.
- `evaluate()` tek tek sonuçları yazdırmadan döndürür. CLI için `run()` kullanın.
- Tek bir dosyayı `onion tests/math_test.on` ile çalıştırın. Bütün durumlar çalıştıktan sonra ilk başarısızlığı fırlatır.
- Bir başarısızlık, iletisini ve kaynağınızdaki satırı gösterir. Tam JVM izi için `onion` komutuna `--stacktrace` verin.

<!-- en: 893f229005 -->
### Dosya tabanlı testler

Bir test dosyasının test takımına ihtiyacı yoktur. Sonuna kadar çalışırsa geçer:

```onion
// src/main.on
def twice(n: Int): Int = n * 2

// tests/main_test.on
Assert::equals(42, twice(21))
```

Bir test, projenin sınıflarını ve üst düzey fonksiyonlarını adıyla çağırır:

- Test dosyasının bildirdiği bir fonksiyon, projeninkine üstün gelir.
- Projenin iki dosyası uygun bir fonksiyon bildiriyorsa çağrı E0005 olur.
- Projenin üst düzey deyimleri testte çalışmaz. Bu yüzden, çağrılan bir fonksiyon üst düzey bir `var` okuduğunda `0`, `false` veya `null` bulur. Değeri `val limit = 10` gibi bir sabit olmadıkça `val` okuyan için de aynısı geçerlidir.
- Bir test, başka bir test dosyasının fonksiyonlarını görmez.

Dosyalar adlarının sırasıyla birbiri ardına çalışır. Başarısız olan biri diğerlerini durdurmaz. Bir testin yazdırdıkları, başarısız olduğunda veya `--verbose` ile gösterilir. Başarısızlık satırı belirtir:

```text
$ onion test
test tests/summary_test.on ... FAILED

1 tests, 0 passed, 1 failed
error: tests/summary_test.on:4: AssertionError: Expected true but was false
  4 | Assert::isTrue(words.size == 4)
```

<!-- en: 47585c308f -->
## Temizleme

`onion clean` projenin `target/` dizinini siler, başka hiçbir şeyi silmez:

```text
$ onion clean
Cleaned target
```

`target` sembolik bağlantıysa reddeder.

<!-- en: de49c232a8 -->
## Betik ve REPL Uyumluluğu

Bir komutun adı yalnızca ilk argüman olarak ve tam yazıldığında geçerlidir. `onion build.on`, `build.on` betiğini çalıştırır; `onion repl` ise [REPL](repl.md) başlatır.

<!-- en: 281edc49a2 -->
## Ertelenenler

Bir proje henüz şunları yapamaz:

- tek projede birden çok modül veya çalışma alanı; bunun yerine [bir yol](#another-project-by-path) kullanın
- `src/` ve `tests/` dışındaki dizinler
- yalnızca değişen dosyaları derlemek
- bir dosya her değiştiğinde yeniden çalıştırmak; bir betik bunu `onion --watch` ile yapabilir
- `onion.toml` içinde betikler veya kancalar

<!-- en: 1c65830e39 -->
## Sonraki Adımlar

- [Betik Çalıştırıcı (onion)](script-runner.md) - Tek bir Onion dosyasını doğrudan çalıştırma
- [Derleyici (onionc)](compiler.md) - Sınıf dosyalarına derleme
- [REPL Kabuğu](repl.md) - Etkileşimli programlama
