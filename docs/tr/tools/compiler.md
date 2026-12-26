<!-- en: 2c45f0b593 -->
# Derleyici (onionc)

`onionc` komutu Onion kaynak dosyalarını JVM sınıf dosyalarına derler.

<!-- en: 27f0dd6101 -->
## Kullanım

```bash
onionc [options] source files...
```

<!-- en: d3ad6f781e -->
## Seçenekler

<!-- en: 9c709abea3 -->
### `-classpath <classpath>`

Derleme için sınıf yolunu belirler. Kodunuz dış Java kütüphanelerine veya derlenmiş başka Onion sınıflarına başvurduğunda kullanılır.

```bash
onionc -classpath lib/mylib.jar:lib/other.jar MyProgram.on
```

<!-- en: fd3f230e4a -->
### `-encoding <encoding>`

Kaynak dosyaların karakter kodlamasını belirtir. Her platformda ve JDK'da varsayılan UTF-8'dir (Japonca Windows yerel ayarında platform varsayılanı MS932 olan JDK 17'de de).

```bash
onionc -encoding UTF-8 MyProgram.on
```

<!-- en: 807e35d023 -->
### `-d <output directory>`

Üretilen sınıf dosyaları için çıktı dizinini belirler. Belirtilmezse sınıflar bulunulan dizine yazılır.

```bash
onionc -d build/classes MyProgram.on
```

Sınıf dosyaları modül adına göre düzenlenir:
- Unix benzeri: `org/onion_lang/MyClass.class`
- Windows: `org\onion_lang\MyClass.class`

<!-- en: d78d211caf -->
### `-maxErrorReport <count>`

Bildirilen derleme hatalarının sayısını sınırlar. Çok sayıda hatası olan büyük projelerde yararlıdır.

```bash
onionc -maxErrorReport 10 MyProgram.on
```

<!-- en: f3aebf03d5 -->
### `-super <super class>`

Üst düzey bir betik için üretilen sınıfın genişleteceği sınıfı belirtir. Yalnızca kaynakta açık bir sınıf bildirimi yoksa anlamlıdır.

```bash
onionc -super java.lang.Object MyScript.on
```

<!-- en: 5c30ebce3c -->
### `--verbose`

Her derleme aşamasının (ayrıştırma, yeniden yazma, tip denetimi, kod üretimi) süresini çalışırken gösterir.

```bash
onionc --verbose MyProgram.on
```

<!-- en: 90b350455c -->
### `--dump-ast`

Ayrıştırılmış AST'yi stderr'e yazdırır. Söz dizimi ve ayrıştırma hatalarını ayıklarken yararlıdır.

```bash
onionc --dump-ast MyProgram.on
```

<!-- en: c919c4df01 -->
### `--dump-typed-ast`

Tipli AST'nin özetini (sınıflar, alanlar, metotlar) stderr'e yazdırır.

```bash
onionc --dump-typed-ast MyProgram.on
```

<!-- en: 42853dd708 -->
### `--profile-compile`

Aşama süreleri, kaynak sayısı, sınıf yolu büyüklüğü ve üretilen sınıf sayısını içeren bir derleme profili çıkarır.

```bash
onionc --profile-compile MyProgram.on
```

<!-- en: 4640442a00 -->
### `--profile-format <text|json>`

Derleme profilinin hangi biçimde gösterileceğini seçer.

```bash
onionc --profile-compile --profile-format json MyProgram.on
```

<!-- en: 3bc02f59e2 -->
### `--profile-output <target>`

Derleme profilini `stderr`, `stdout` veya bir dosya yoluna yazar.

```bash
onionc --profile-compile --profile-format json \
       --profile-output target/profile.json \
       MyProgram.on
```

<!-- en: 80d3dabfcc -->
### `--warn <off|on|error>`

Uyarıların bildirilmesini denetler. `error` uyarıları derleme hatası sayar.

```bash
onionc --warn error MyProgram.on
```

<!-- en: 5cc26906b7 -->
### `--Wno <codes>`

Belirli uyarı türlerini koduyla veya adıyla bastırır.

```bash
onionc --Wno W0001,unused-parameter MyProgram.on
```

Her kod, `W####` biçimini de aşağıda gösterilen `--Wno` adını da kabul eder. **(ayrılmış)** işaretli açıklamalar, derleyicinin burada kabul ettiği ama hiçbir zaman bildirmediği kodlardır; bunları saptayan bir aşama henüz yoktur, bu yüzden bastırmanın bir etkisi olmaz.

| Kod | Ad | Açıklama |
|------|------|--------------|
| `W0001` | `unused-variable` | Kullanılmayan değişken |
| `W0002` | `unused-import` | Kullanılmayan içe aktarma (ayrılmış) |
| `W0003` | `unreachable-code` | Erişilemeyen kod |
| `W0004` | `deprecated`, `deprecated-feature` | Kullanımdan kaldırılmış özellik (ayrılmış) |
| `W0005` | `shadowed-variable` | Gölgelenmiş değişken |
| `W0006` | `unused-parameter` | Kullanılmayan parametre |
| `W0007` | `empty-block` | Boş blok (ayrılmış) |
| `W0008` | `redundant-cast` | Gereksiz tip dönüştürme (ayrılmış) |
| `W0009` | `possible-null-deref`, `null-deref` | Olası null başvurusu (ayrılmış) |
| `W0010` | `unnecessary-conversion` | Gerekmeyen tip dönüşümü (ayrılmış) |
| `W0011` | `unchecked-cast` | Denetlenmeyen dönüştürme: tip argümanları çalışma zamanındaki denetimle sınanamayan bir dönüştürme |
| `W0012` | `null-to-non-nullable` | Null olamayan bir tipe null atanması |
| `W0013` | `suspicious-interpolation` | Kuşkulu dize ara değerleme söz dizimi |
| `W0014` | `discarded-toplevel` | Bir main tanımlandığı için yok sayılan üst düzey deyimler |
| `W0015` | `platform-unboxing` | Platformdan gelen kutulanmış bir değerin, null olamayan bir ilkel tipe örtük olarak açılması |
| `W0016` | `ineffective-tail-recursive` | `@TailRecursive` bildirimi var, ancak metot veya karşılıklı özyineleme grubu eniyilenemedi |
| `W0017` | `malformed-effect-table` | Bir kütüphane jar'ının etki tablosu bozuk olduğu için yok sayıldı |
| `W0018` | `foreign-effect-entry` | Bir kütüphane jar'ının etki tablosu jar dışındaki sınıfları adlandırıyor; o girişler yok sayıldı |
| `W0019` | `discarded-builder-result` | Değişmez bir oluşturucu metodun sonucu veya `xs.sort()` ya da `s.trim()` gibi değiştirilmiş bir kopya atılıyor; bu yüzden çağrının etkisi yok |
| `W0020` | `extension-method-shadowed` | Bir uzantı metodunun adı ve parametre sayısı var olan bir üyeyle tam olarak aynı; bu yüzden uzantı hiç çağrılmaz |
| `W0021` | `history-not-proved` | Bir metot bir history'yi bozabilir; çözücü bir karşı örnek buldu |
| `W0022` | `shape-not-sampled` | Bir Shape'in sözleşmesi denetlenmedi: değer tipi örneklenemiyor |
| `W0023` | `predicate-not-run` | Derleme, bir sözleşme yüklemini veya bir Shape'in gidiş dönüş denetimini çalıştırmadı: dış dünyaya erişiyor ya da zamanında bitmedi |
| `W0024` | `history-not-checked` | Bir metot, bir history'nin adını verdiği bir alana yazıyor ve hiçbir denetim history'nin hâlâ geçerli olup olmadığını belirleyemedi |
| `W0025` | `override-breaks-contract` | Geçersiz kılan bir metot, devraldığı sözleşmeyi bozabilir; çözücü bir karşı örnek buldu |
| `W0026` | `contract-not-enforced` | Bir sözleşme yan tümcesi `--contracts runtime` ile çalışma zamanında zorunlu kılınmıyor |
| `W0028` | `ensures-not-proved` | Bir metot kendi `ensures` yan tümcesini bozabilir; çözücü bir karşı örnek buldu |
| `W0030` | `unmarked-nullable-overload` | `override` içermeyen bir metot, devralınan metottan yalnızca `?` veya kutulama bakımından farklı; bu yüzden geçersiz kılma değil, aşırı yüklemedir |
| `W0031` | `unknown-import-package` | Joker karakterli bir içe aktarma, hiç sınıf içermeyen bir paketi adlandırıyor |
| `W0032` | `top-level-val-other-entry` | Artık bildirilmiyor: üst düzey bir `val` okuyan sınıf onu ayarlanmış olarak bulur |
| `W0033` | `function-type-spelling` | Bir fonksiyon tipi `Function1[A, B]` olarak yazılmış; `A -> B` yazın (`onion migrate` bunu yeniden yazar) |
| `W0034` | `split-by-pattern` | `split(".")`, `.` karakterini düzenli ifade olarak okur; `split(re"\.")` yazın |
| `W0027` | `contract-trusted` | Bir sözleşmeye doğrulanmadan güveniliyor (`@Trusted`) |

<!-- en: e6b545160f -->
### `--contract-seed <n>` / `--contract-samples <n>`

Parametreli bir yüklemin (`ensures result` belirten bir `static def`) nasıl örnekleneceğini denetler. Başarısız bir örnek, onu üreten ayarları bildirir; böylece çalıştırma tam olarak yinelenebilir. Örnek sayısını artırmak aramayı genişletir.

```bash
onionc --contract-samples 500 MyProgram.on
onionc --contract-seed 7 MyProgram.on
```

<!-- en: a118d76069 -->
### `--contracts <off|check|runtime>`

Sözleşme yan tümcelerini (bir metotta `requires` ve `ensures`, bir sınıfta `invariant` ve `history`) kabul eder ve statik olarak denetler. Bu bir önizleme özelliğidir (RFC #2557). Varsayılan `check` değeridir. `--contracts off` ile bir yan tümce, bu bayrağın adını veren bir hatadır; böylece bir sözleşme asla sessizce yok sayılmaz.

`check` yan tümcelerin tiplerini denetler ve statik denetimleri çalıştırır. **Program çalışırken hiçbir şey zorunlu kılınmaz.** `runtime` aynısını yapar ve her `requires` yan tümcesi için bir koruma da bırakır: biri yanlış olduğunda metot, gövdesi çalışmadan önce, iletisinde yan tümceyi ve metodu belirten `onion.ContractViolation` (bir `AssertionError`) fırlatır. `ensures`, `invariant` ve `history` için korumalar henüz yoktur. `verify` (ispatlar) ayrılmış bir addır: komut satırı, bir şey denetleyene kadar onu reddeder.

```bash
onionc --contracts check MyProgram.on
```

<!-- en: f1e7ca0739 -->
### `--effects`

Derlenen her metodun çıkarılan etki kümesini (`read write net exec env clock rand console unknown`; boş olması saf demektir) stderr'e yazdırır.

```bash
onionc --effects MyProgram.on
```

<!-- en: 773f227052 -->
### `-g:none`

Sınıf dosyalarını küçültmek için yerel değişkenlerin adlarını dışarıda bırakır. Bir hata ayıklayıcı yine de kaynakta adım adım ilerleyebilir, ama değişkenleri göstermez.

```bash
onionc -g:none MyProgram.on
```

<!-- en: ce5269c1b7 -->
### `--print-classpath`

Derlenmiş sınıfları çalıştırmak için gereken sınıf yolunu yazdırır ve hiçbir şey derlemeden çıkar. Satır stdout'a gider, platformun yol ayırıcısıyla (`:`, Windows'ta `;`) ayrılır ve her giriş bir kez olmak üzere sırasıyla şunları içerir:

1. çıktı dizini: `-d` değeri, yoksa `.`; çünkü `onionc` sınıfları oraya yazar;
2. `-classpath` verildiyse onun girişleri;
3. verilen dosyaların `//> using dep` yönergelerinin, dolaylı olanlar dahil, çözümlendiği jar'lar (aşağıdaki Bağımlılıklar bölümüne bakın).

Yönergeler tam olarak bir derlemedeki gibi ve aynı önbellekle çözümlenir; bu yüzden önceden sormak sonradan ek süreye mal olmaz. İndirme ilerlemesi ve hatalar stderr'e gider; bozuk bir yönerge veya okunamayan bir dosya, sınıf yolu yazdırılmadan sıfırdan farklı bir kodla çıkar.

```bash
onionc -d out Main.on
java -cp "$(onionc --print-classpath -d out Main.on)" Main
```

<!-- en: 214334d3e4 -->
## Bağımlılıklar (`//> using dep`)

`onionc`, derlediği dosyaların `//> using dep` ve `//> using repository` yönergelerini tam olarak [betik çalıştırıcı](script-runner.md) gibi okur: aynı ayrıştırıcı, aynı kesin sürüm kuralı, aynı çözümleyici ve aynı sınıf yolu önbelleği. Çözümlenen jar'lar, dolaylı olanlar dahil, varsa `-classpath` girişlerinden sonra derleme sınıf yoluna eklenir.

```onion
//> using dep "com.google.code.gson:gson:2.11.0"

import { com.google.gson.Gson }

class ToJson {
public:
  static def of(value: Object): String { return new Gson().toJson(value) }
}
```

```bash
onionc -d out ToJson.on
```

Birden çok dosya birlikte derlendiğinde yönergeleri **birleştirilir**: herhangi birinin bildirdiği bir kütüphane hepsi için sınıf yolundadır ve depolar, dosyaların ve satırlarının onları adlandırdığı sırayla aranır. Aynı modülün iki sürümü, iki bildirim ister bir dosyada ister iki dosyada olsun, hatadır ve hata iki dosyayı da belirtir. Bir yönerge hatası `onionc` komutunu herhangi bir şey derlenmeden durdurur.

`onionc` yalnızca derler: sınıfları çalıştırmak için aynı jar'lar `java` sınıf yolunda olmalıdır. [`--print-classpath`](#--print-classpath) o sınıf yolunu yazdırır; bir [proje](project-cli.md) (`onion run`) veya betik çalıştırıcı onu sizin yerinize ekler.

<!-- en: 0d19ab4631 -->
## Örnekler

<!-- en: 05cbdf832f -->
### Temel Derleme

Tek bir dosyayı derleyin:

```bash
onionc Hello.on
```

Bu, sınıf dosyasını bulunulan dizine yazar. `class Hello` bildiren bir dosya `Hello.class` verir. Kendi deyimleri olan bir dosya `HelloMain.class` verir.

<!-- en: e97095ba33 -->
### Birden Çok Dosya

Birden çok kaynak dosyayı derleyin:

```bash
onionc Person.on Employee.on Manager.on
```

<!-- en: 9d0fb69d31 -->
### Çıktı Diziniyle

Çıktıyı düzenleyin:

```bash
onionc -d out/classes src/Main.on src/Utils.on
```

Sınıf dosyaları `out/classes/` içinde oluşur.

<!-- en: d481e44220 -->
### Sınıf Yoluyla

Dış kütüphanelere başvurun:

```bash
onionc -classpath lib/gson-2.8.jar:lib/commons-lang.jar \
       src/JsonParser.on
```

<!-- en: 769828c3cc -->
### Eksiksiz Örnek

```bash
onionc \
  -d build/classes \
  -classpath lib/external.jar \
  -encoding UTF-8 \
  -maxErrorReport 20 \
  src/*.on
```

<!-- en: 32e8559e3a -->
## Derlenmiş Programları Çalıştırma

Derledikten sonra Java ile çalıştırın. Program, Onion'un kurulu olduğu dizindeki `onion.jar` dosyasına ihtiyaç duyar. Windows'ta `:` yerine `;` yazın.

```bash
# Compile
onionc -d build Main.on

# Run with Java
java -cp "/path/to/onion.jar:build" Main
```

`java -jar` ile çalışan tek bir JAR dağıtmak için bir [proje](project-cli.md) oluşturup `onion package` kullanın. Kütüphaneleri ve Onion çalışma zamanını JAR'a koyar.

<!-- en: b44dc46271 -->
## Modül Düzeni

Onion, Java'dakine benzer modül adları (paketler) kullanır:

**MyClass.on:**
```onion
module com.example.myapp

class MyClass {
  public:
    static def main(args: String[]): void {
      println("Hello")
    }
}
```

Derleyin:
```bash
onionc -d build MyClass.on
```

Çıktı:
```
build/com/example/myapp/MyClass.class
```

Çalıştırın:
```bash
java -cp "/path/to/onion.jar:build" com.example.myapp.MyClass
```

<!-- en: 83f09968e4 -->
## Derleme Hataları

Her hata; dosyayı, satırı ve sütunu, kodunu ve kaynak satırını belirtir. Çoğu zaman bir ipucu da vardır:

```text
$ onionc BadProgram.on
BadProgram.on:5:18: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  5 |     val n: Int = "a"
    |                  ~~~
BadProgram.on:6:13: [E0002] local variable count is not found.
  hint: `count` is a function. Call it with its arguments, or use it where a function type is written: `val f: A -> B = count`, `xs.map(count)`.
  6 |     println(count)
    |             ~~~~~
BadProgram.on:7:13: [E0005] a method applicable for P.getValue() is not found. Check spelling and argument types.
  7 |     new P().getValue()
    |             ~~~~~~~~~~
3 errors. Start with the first one.
```

`onion explain E0000` bir kodu örnekle açıklar. Ayrıca [hata kodlarına](../reference/error-codes.md) bakın.

<!-- en: 6ee4e3b64f -->
## Artımlı Derleme

`onionc` her seferinde belirtilen bütün dosyaları derler. Büyük projeler için şunları düşünün:

1. Onu bir [proje](project-cli.md) yapın: `onion build` kaynakları ve kütüphaneleri kendisi bulur
2. Parçaları [aşağıda anlatıldığı](#separate-compilation-and-linking) gibi ayrı ayrı derleyin

<!-- en: 872cba92fc -->
## Derleme Araçlarıyla Bütünleştirme

<!-- en: 3d5bf82102 -->
### Makefile Örneği

```makefile
SRC_DIR = src
OUT_DIR = build/classes
SOURCES = $(wildcard $(SRC_DIR)/*.on)

all: compile

compile:
	mkdir -p $(OUT_DIR)
	onionc -d $(OUT_DIR) $(SOURCES)

clean:
	rm -rf $(OUT_DIR)

run: compile
	java -cp "/path/to/onion.jar:$(OUT_DIR)" Main
```

<!-- en: de0889b17a -->
### Kabuk Betiği Örneği

```bash
#!/bin/bash

SRC_DIR="src"
OUT_DIR="build/classes"
LIBRARY="lib/gson-2.11.0.jar"
ONION_JAR="/path/to/onion.jar"

mkdir -p "$OUT_DIR"

echo "Compiling Onion sources..."
onionc -d "$OUT_DIR" -classpath "$LIBRARY" "$SRC_DIR"/*.on

if [ $? -eq 0 ]; then
    echo "Compilation successful"
    echo "Running program..."
    java -cp "$ONION_JAR:$OUT_DIR:$LIBRARY" Main
else
    echo "Compilation failed"
    exit 1
fi
```

<!-- en: fded8ae9ad -->
## Derleyici Çıktısı

<!-- en: 90080937b7 -->
### Başarılı Derleme

Çıktı olmaması genellikle başarı demektir:

```bash
$ onionc Hello.on
$ ls
HelloMain.class  Hello.on
```

<!-- en: def7f6bd54 -->
### Derleme Hataları

Hatalar ve uyarılar standart hataya yazılır ve çıkış kodu 0 olmaz. Hata varsa hiçbir sınıf dosyası yazılmaz.

<!-- en: c7a3b6f9d1 -->
## Ayrı Derleme ve Bağlama

Onion birimleri bağımsız olarak derlenip yükleme sırasında sınıf yolu üzerinden bağlanabilir; bütün kaynaklar tek bir `onionc` çağrısında gerekmez. Bir kütüphaneyi derleyin, sonra istemcileri üretilen `.class` dosyalarına göre derleyin.

Önce kütüphaneyi derleyin:

```onion
// greeter/Greeter.on
class Greeter {
public:
  def this {}
  def greet(name: String): String = "Hello, " + name
}
```

```bash
onionc -d out/lib greeter/Greeter.on
```

Sonra kütüphanenin çıktısını sınıf yoluna koyarak onu kullanan bir istemci derleyin:

```onion
// app/Main.on
class Main {
public:
  static def main(args: String[]): void {
    IO::println((new Greeter()).greet("Onion"))
  }
}
```

```bash
onionc -d out/app -classpath out/lib app/Main.on
```

Bağlama JVM'nin işidir: her çıktı dizini (ve çalışma zamanı için `onion.jar`) sınıf yolunda olacak şekilde çalıştırın:

```bash
java -cp onion.jar:out/lib:out/app Main   # prints: Hello, Onion
```

Sınıflar, arayüzler, record'lar, enum'lar, kalıtım, statik üyeler **ve genel tipler** birim sınırlarını aşar. Genel bir tip, tip parametrelerini korur; çünkü `onionc`, JVM genel tip imzalarını `.class` dosyasına yazar:

```bash
onionc -d out/lib Container.on            # class Container[T]
onionc -d out/app -classpath out/lib App.on   # new Container[String](x) resolves
```

Birimleri bağımlılık sırasına göre derleyin (bir birim, başvurduğu birimlerden sonra derlenmelidir). Artımlı derleme önbelleği yoktur; bir birimin genel API'si değiştiğinde ona bağımlı olanları yeniden derleyin.

<!-- en: 5ad690b57d -->
## Sonraki Adımlar

- [Betik Çalıştırıcı](script-runner.md) - Onion betiklerini doğrudan çalıştırma
- [REPL Kabuğu](repl.md) - Etkileşimli programlama
- [Kaynaktan Derleme](../contributing/building.md) - Derleyiciyi derleme
