<!-- en: cb639ffce9 -->
# Betik Çalıştırıcı (onion)

`onion` komutu, Onion kaynak dosyalarını `.class` dosyası oluşturmadan doğrudan bellekte derler ve çalıştırır.

<!-- en: 8129b272ec -->
## Kullanım

```bash
onion [options] source_file [program arguments]
```

<!-- en: d3ad6f781e -->
## Seçenekler

<!-- en: 6825b00600 -->
### `-classpath <classpath>`

Derleme ve çalıştırma için classpath'i belirler.

```bash
onion -classpath lib/mylib.jar MyScript.on
```

<!-- en: e6054f2b3f -->
### `-encoding <encoding>`

Kaynak dosyaların karakter kodlamasını belirtir. Varsayılan UTF-8'dir.

```bash
onion -encoding UTF-8 MyScript.on
```

<!-- en: 44d2ab6d1c -->
### `-maxErrorReport <count>`

Bildirilen derleme hatalarının sayısını sınırlar.

```bash
onion -maxErrorReport 10 MyScript.on
```

<!-- en: af606d3650 -->
### `-super <super class>`

Üst düzey bir betik için üretilen sınıfın genişleteceği sınıfı belirtir. Yalnızca kaynakta açık bir sınıf bildirimi yoksa anlamlıdır.

```bash
onion -super java.lang.Object MyScript.on
```

<!-- en: a4fef9621a -->
### `--verbose`

Betik çalışmadan önce her derleme aşamasının (ayrıştırma, yeniden yazma, tip denetimi, kod üretimi) süresini gösterir.

```bash
onion --verbose MyScript.on
```

<!-- en: 54431641ab -->
### `--dump-ast`

Betiği çalıştırmadan önce ayrıştırılmış AST'yi stderr'e yazar.

```bash
onion --dump-ast MyScript.on
```

<!-- en: a28a04f91c -->
### `--dump-typed-ast`

Betiği çalıştırmadan önce tipli AST'nin özetini (sınıflar, alanlar, metotlar) stderr'e yazar.

```bash
onion --dump-typed-ast MyScript.on
```

<!-- en: 91664f11f1 -->
### `--profile-compile`

Betik çalıştırılmadan önce bir derleme profili üretir.

```bash
onion --profile-compile MyScript.on
```

<!-- en: fba10e21f5 -->
### `--profile-format <text|json>`

Profil çıktısının metin mi JSON mu olacağını seçer.

```bash
onion --profile-compile --profile-format json MyScript.on
```

<!-- en: 059a245730 -->
### `--profile-output <target>`

Derleme profilini `stderr`'e, `stdout`'a veya bir dosya yoluna yazar.

```bash
onion --profile-compile --profile-format json \
      --profile-output target/script-profile.json \
      MyScript.on
```

<!-- en: 64fc08097a -->
### `--warn <off|on|error>`

Uyarıların bildirilmesini denetler. `error`, uyarıları derleme hatası sayar.

```bash
onion --warn error MyScript.on
```

<!-- en: 5c09e574d1 -->
### `--Wno <codes>`

Belirli uyarı türlerini koda veya ada göre bastırır.

```bash
onion --Wno W0001,unused-parameter MyScript.on
```

<!-- en: 54583c1024 -->
### `--contract-seed <n>` / `--contract-samples <n>`

Parametreli bir yüklemin (`ensures result` belirten bir `static def`) nasıl örnekleneceğini denetler. Başarısız bir örnek, onu üreten ayarları bildirir; böylece çalıştırma birebir yinelenebilir. Örnek sayısını artırmak aramayı genişletir.

```bash
onion --contract-samples 500 MyScript.on
```

<!-- en: 6b57343456 -->
### `--contracts <off|check|runtime>`

Sözleşme bölümlerini (metotta `requires` ve `ensures`, sınıfta `invariant` ve `history`) kabul eder ve statik olarak denetler. Bu bir önizleme özelliğidir (RFC #2557). Varsayılan `check`'tir. `--contracts off` ile bir bölüm, bu bayrağı belirten bir hatadır; böylece sözleşme asla sessizce yok sayılmaz.

`check`, bölümlerin tiplerini denetler ve statik denetimleri çalıştırır. **Program çalışırken hiçbir şey zorunlu kılınmaz.** `runtime` aynısını yapar, ayrıca her `requires` bölümü için bir koruma tutar: biri yanlışsa metot, gövdesi çalışmadan önce iletisinde bölüm ve metotla birlikte `onion.ContractViolation` (bir `AssertionError`) fırlatır. `ensures`, `invariant` ve `history` korumaları henüz yapılmadı. `verify` (kanıtlar) ayrılmış bir addır: bir şey denetleyene kadar komut satırı onu reddeder.

```bash
onion --contracts check MyScript.on
```

<!-- en: 11520ca541 -->
### `--effects`

Derlenen her metodun çıkarılan etki kümesini (`read write net exec env clock rand console unknown`; boş küme saf demektir) stderr'e yazar.

```bash
onion --effects MyScript.on
```

<!-- en: 97bd1080ae -->
### `--stacktrace`

Yakalanmamış bir çalışma zamanı hatası için biçimlendirilmiş tanı raporu yerine ham JVM izini yazar.

```bash
onion --stacktrace MyScript.on
```

<!-- en: b66d7dacbc -->
### `--watch`

Betiği çalıştırır, sonra dosyası her değiştiğinde kendiliğinden yeniden çalıştırır. Derleme hataları ve çalışma zamanı istisnaları izleme döngüsünü durdurmadan yazılır; durdurmak için Ctrl-C'ye basın.

```bash
onion --watch MyScript.on
```

<!-- en: f8f8c53976 -->
## Bağımlılıklar (`//> using dep`)

Betik, gereksindiği Maven kütüphanelerini `-classpath`'ten almak yerine kendi başlığında scala-cli sözdizimiyle bildirir:

```onion
//> using dep "org.apache.poi:poi-ooxml:5.5.1"

import { org.apache.poi.xssf.usermodel.XSSFWorkbook }

tool book(dst: String): Int requires { write(dst), unknown } {
  val wb = new XSSFWorkbook()
  wb.createSheet("report").createRow(0).createCell(0).setCellValue("hello")
  val bytes = new java.io.ByteArrayOutputStream()
  wb.write(bytes)
  wb.close()
  Files::writeBytes(dst, bytes.toByteArray())   // the `write(dst)` the tool declares
  return 0
}
```

```bash
onion book.on report.xlsx --plan
```

Maven Central'da olmayan bir kütüphane, deposunu da gerektirir:

```onion
//> using repository "https://nexus.example.com/repository/maven-public"   // optional
//> using dep "com.example.internal:ledger:2.3.0"
```

- `using dep` bir veya daha çok `"group:artifact:version"` koordinatı, `using repository` ise bir veya daha çok mutlak `http`, `https` ya da `file` URL'si alır. Değerler tırnaklı veya tırnaksız olabilir ve sonda `// comment` bulunabilir. Çoğul yazımlar `deps` ve `repositories` de kabul edilir.
- Depolar, projenin `[[repositories]]` bölümünde olduğu gibi yazılış sırasıyla ve Maven Central'dan **önce** aranır. Çözümleme, projenin kullandığı Apache Ivy çözümleyicisiyle aynıdır.
- Çözümlenen jar'lar, dolaylı olanlar da dahil, hem derleme hem çalıştırma için classpath'tedir; `--effects`, bir tool'un `--plan`/`--help`'i, `--watch` ve `ONION_DAEMON=1` ile de (daemon aynı jar'larla derler) böyledir.
- Yönergeler yalnızca **baştaki yorum bloğundan** okunur: isteğe bağlı bir `#!` satırı, ardından her koddan önceki boş satırlar ve yorumlar. Oradaki bir `//>` satırı düzgün biçimli bir yönerge olmalıdır; koddan sonraki bir `//> using` satırı ise yok sayılan bir yorum değil, hatadır. Bozuk bir yönerge betiği, satırı ve sütunu belirtir ve derlemeden önce çalıştırmayı durdurur.
- Sürümler kesin olmalıdır: bir aralık (`[1.0,2.0)`), `latest.*`, `LATEST`, `RELEASE` veya `1.+` reddedilir; aynı modülün iki sürümü de öyle. Bu, `onion.toml`'un `[dependencies]` bölümünün aynı kodla uyguladığı kuraldır; bu yüzden projenin kabul ettiği koordinatı betik de kabul eder. Scala'nın `group::artifact` biçimi desteklenmez; artifact'ın tam adını yazın.
- İndirme ilerlemesi stderr'e yazılır.
- `onionc`, aynı yönergeleri derlediği dosyalardan aynı ayrıştırıcı ve önbellekle okur ([derleyici](compiler.md) sayfasına bakın); `onionc --print-classpath` ise onların çözümlendiği classpath'i yazar.
- Dil sunucusu da onları okur: tek başına bir betik, yönergelerinin çözümlendiği jar'larla doğrulanır ([dil sunucusu](language-server.md) sayfasına bakın).

**Betiğin kilit dosyası yoktur.** Yönergeler her doğrudan bağımlılığı sabitler, ama dolaylı sürümler o anda çözümlemenin seçtiğidir; bu yüzden iki makine aynı betiği farklı dolaylı jar'larla çalıştırabilir. Bu önemliyse onu bir [projeye](project-cli.md) dönüştürün: `onion.toml` içinde `[dependencies]` ve commit edilmiş bir `onion.lock`.

Bağımlılık çözümlemesini yinelememek için Onion, classpath'i her yönerge kümesi için (sıralanmış bağımlılıkların ve sırasıyla depoların bir özeti) Onion'ın önbellek dizini altındaki `script-deps/`'te saklar ve listelediği her jar var olduğu sürece yeniden kullanır. Önbellek dizini, ayarlanmışsa `$ONION_CACHE_DIR`'dır (veya `-Donion.cache.dir`); değilse Windows'ta `%LOCALAPPDATA%\onion\cache`, macOS'ta `~/Library/Caches/onion`, diğer yerlerde `$XDG_CACHE_HOME/onion`'dır (`~/.cache/onion`). Onu silmek her zaman güvenlidir; sonraki çalıştırma baştan çözümler.

<!-- en: 634634929b -->
## Program Argümanları

Kaynak dosyadan sonraki argümanlar programınıza geçirilir:

```bash
onion MyScript.on arg1 arg2 arg3
```

Onlara kodunuzda erişin:

```onion
class MyScript {
  public:
    static def main(args: String[]): void {
      foreach arg: String in args {
        println("Argument: " + arg)
      }
    }
}
```

<!-- en: a6d93a28d8 -->
## Giriş Noktası

Betik çalıştırıcı giriş noktasını kendiliğinden belirler:

<!-- en: 0fee08590f -->
### 1. Açık main Metodu

Bir sınıfın `main` metodu varsa giriş noktası odur:

```onion
class MyProgram {
  public:
    static def main(args: String[]): void {
      println("Hello from main method")
    }
}
```

<!-- en: b2b4fb5fbc -->
### 2. main'i Olan İlk Sınıf

Birden çok sınıfın `main` metodu varsa ilki kullanılır:

```onion
class First {
  public:
    static def main(args: String[]): void {
      println("This will run")
    }
}

class Second {
  public:
    static def main(args: String[]): void {
      println("This won't run")
    }
}
```

<!-- en: 22b76fffc3 -->
### 3. Üst Düzey Bildirimler ve İfadeler

Açık bir `main` metodu yoksa ilk üst düzey bildirim veya ifade giriş noktasıdır:

```onion
println("Hello, World!")

val x: Int = 10
println("x = " + x)

// These block elements execute immediately
```

<!-- en: 0d19ab4631 -->
## Örnekler

<!-- en: 7625fa73c2 -->
### Basit Betik

**hello.on:**
```onion
println("Hello, World!")
```

Çalıştırma:
```bash
$ onion hello.on
Hello, World!
```

<!-- en: a9d9a864ee -->
### Argümanlarla

**greet.on:**
```onion
class Greeter {
  public:
    static def main(args: String[]): void {
      if args.length > 0 {
        println("Hello, " + args[0] + "!")
      } else {
        println("Hello, stranger!")
      }
    }
}
```

Çalıştırma:
```bash
$ onion greet.on Alice
Hello, Alice!

$ onion greet.on
Hello, stranger!
```

<!-- en: 76b5802a43 -->
### Hızlı Hesaplamalar

**calc.on:**
```onion
val a: Int = 10
val b: Int = 20
println("Sum: " + (a + b))
println("Product: " + (a * b))
```

Çalıştırma:
```bash
$ onion calc.on
Sum: 30
Product: 200
```

<!-- en: dbf454e581 -->
### Dosya İşleme

**count_lines.on:**
```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

class LineCounter {
  public:
    static def main(args: String[]): void {
      if args.length == 0 {
        println("Usage: onion count_lines.on <filename>")
        return
      }

      val filename: String = args[0]
      val reader: BufferedReader = new BufferedReader(
        new FileReader(filename)
      )

      var count: Int = 0
      var line: String? = null
      while (line = reader.readLine()) != null {
        count = count + 1
      }

      reader.close()
      println("Lines: " + count)
    }
}
```

Çalıştırma:
```bash
$ onion count_lines.on data.txt
Lines: 42
```

<!-- en: 1a2005bf4e -->
## Bellekte Derleme

`onion` komutu:

1. Kaynak dosyaları bytecode'a derler
2. Sınıfları belleğe yükler
3. Giriş noktasını çalıştırır
4. `.class` dosyası oluşturmaz

Şunlar için idealdir:
- Hızlı betikler
- Kod parçalarını deneme
- Otomasyon işleri
- Tek seferlik programlar

<!-- en: 18d4e59b02 -->
### İkinci çalıştırma derlemez

`onion`, betiğin derlenmiş sınıflarını [Onion'ın önbellek dizini](#dependencies-using-dep) altındaki `scripts/`'te tutar. Değişmemiş bir betik onlardan, yaklaşık yarı sürede başlar.

- Betiğin metni, seçenekleri, Onion, JDK veya kullandığı bir jar ya da sınıf dosyası değiştiğinde betik yeniden derlenir.
- Uyarılar, derleme olsun olmasın her çalıştırmada yazılır.
- `ensures result` belirten bir `static def` gibi bir sözleşme, betik derlenirken denetlenir; bu yüzden sınıfları yeniden kullanan bir çalıştırmada denetlenmez.
- `--verbose` ve derleme hakkında bir şey yazan seçenekler her zaman derler.
- `ONION_SCRIPT_CACHE=off` bunu kapatır. Dizini silmek her zaman güvenlidir.

<!-- en: 607dcb0e59 -->
## Birden Çok Kaynak Dosya

`onion` tek bir dosya çalıştırır; ondan sonra gelenler programa geçirilir. Önce diğer dosyaları derleyin ve sınıflarını classpath'e koyun:

```bash
onionc -d classes Utils.on Helper.on
onion -classpath classes Main.on
```

Birkaç dosyadan fazlası için bir [proje](project-cli.md) oluşturun: `onion run` onları birlikte derler.

<!-- en: 660ef21289 -->
## Hata Yönetimi

<!-- en: 1e391359c0 -->
### Derleme Hataları

```text
$ onion bad_syntax.on
bad_syntax.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "a"
    |              ~~~
1 error to fix.
```

<!-- en: fde959d9ec -->
### Çalışma Zamanı Hataları

```text
$ onion runtime_error.on
runtime_error.on:1: error: division by zero
  1 | def f(n: Int): Int = 10 / n
  (run with --stacktrace for the full JVM trace)
```

[`onion debug`](../guide/debugging.md) betiği çalıştırır ve başarısız olduğu yerdeki değişkenleri gösterir.

<!-- en: 7ef9265f9f -->
## Kesme Noktalarıyla Hata Ayıklama

Bunu sizin için bir düzenleyici yapabilir: [Hata Ayıklama](language-server.md#debugging) bölümüne bakın. Bu bölüm `jdb` kullanır.

Her JVM hata ayıklayıcısı bir betiği durdurabilir, adım adım ilerletebilir ve değişkenlerini gösterebilir. Betiği, 5005 portunda hata ayıklayıcı bekleyecek biçimde başlatın:

```bash
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005" \
  onion script.on
```

Sonra başka bir terminalden bağlanın. `jdb`, JDK ile birlikte gelir:

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at scriptMain:5
main[1] run
Breakpoint hit: "thread=main", scriptMain.total(), line=5 bci=56
main[1] locals
xs = instance of java.util.ArrayList(id=1438)
sum = 0.0
part = 1.5
main[1] next
```

- Sınıf, dosya adına `Main` eklenmiş halidir: `script.on`, `scriptMain` olur.
- Lambda'nın kodu `scriptMain$Closure1` gibi kendi sınıfındadır.
- Hata ayıklarken `ONION_DAEMON`'ı ayarlamayın.

<!-- en: 8887b6ee99 -->
## onionc ile Karşılaştırma

| Özellik | onion | onionc |
|---------|-------|--------|
| .class dosyası oluşturur | Hayır | Evet |
| Çalıştırma | Hemen | `java` komutu gerekir |
| Kullanım alanı | Betikler, denemeler | Canlı ortam, kütüphaneler |
| Hız | Küçük programlarda hızlı | İlk çalıştırmadan sonra aynı |
| Dağıtım | Kaynak gerekir | .class/.jar dağıtılabilir |

<!-- en: f36216fd38 -->
## Betik Yazmada İyi Uygulamalar

<!-- en: 10122aff01 -->
### Shebang Satırı (Unix benzeri sistemler)

Betikleri çalıştırılabilir yapma:

**hello.on:**
```onion
#!/usr/bin/env onion
println("Hello from script!")
```

Çalıştırılabilir yapın:
```bash
chmod +x hello.on
./hello.on
```

<!-- en: 10c1c14871 -->
### Hata İletileri

Yararlı hata iletileri verin:

```onion
class Script {
  public:
    static def main(args: String[]): void {
      if args.length < 2 {
        println("Error: Missing arguments")
        println("Usage: onion script.on <input> <output>")
        return
      }

      // Process arguments...
    }
}
```

<!-- en: cb32a268aa -->
### Çıkış Kodları

Uygun çıkış kodları döndürün:

```onion
class Script {
  public:
    static def main(args: String[]): void {
      if args.length == 0 {
        System::exit(1)  // Error
      }

      // Success
      System::exit(0)
    }
}
```

<!-- en: 53810067c8 -->
## Sonraki Adımlar

- [Derleyici (onionc)](compiler.md) - Sınıf dosyalarına derleme
- [REPL](repl.md) - Etkileşimli programlama
- [Örnekler](../examples/basic.md) - Örnek betikler
