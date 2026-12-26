<!-- en: 58942a6267 -->
# Etkiler

Etki, bir çağrının programın dışındaki dünyaya yapabileceği bir şeydir; örneğin dosya okumak veya ağı kullanmak. Derleyici her metodun etkilerini hesaplar, `--effects` ise onları yazdırır:

```bash
$ onionc --effects Report.on
Report#main(java.lang.String[]): console,read
Report#readCfg(java.lang.String): read
Report#<init>(): pure
```

`onionc --effects` derler ve yazdırır. `onion --effects` yazdırır, sonra betiği çalıştırır.

Bu sayfa etkileri listeler, nereden geldiklerini anlatır ve çözümlemenin neyi garanti edip neyi etmediğini söyler. Bir `tool`, ne yapabileceğini bildirmek için onları kullanır: bkz. [tool kılavuzu](../guide/tools.md).

<!-- en: a3866f3c85 -->
## Etki sözcükleri

Bir metodun bir etki kümesi vardır. Boş küme `pure` olarak yazdırılır.

| Etki | Çağrının yapabileceği |
|---|---|
| `read` | Dosya sistemini okumak |
| `write` | Dosya sistemine yazmak. `Files::copy` hem `read` hem `write` etkisine sahiptir |
| `net` | Ağı, iki yönden herhangi birinde kullanmak |
| `exec` | Bir süreci başlatmak, değiştirmek veya bitirmek: `Proc::run`, ayrıca `System::exit` |
| `env` | Süreç ortamını okumak: ortam değişkenleri, sistem özellikleri, çalışma dizini, JVM istatistikleri |
| `clock` | Saati okumak veya beklemek: `DateTime::now`, `Timing::sleep` |
| `rand` | Rastgele bir kaynaktan değer almak |
| `console` | stdin, stdout veya stderr kullanmak |
| `unknown` | Her şey: derleyicinin bu çağrı hakkında bilgisi yok |

Kimsenin sınıflandırmadığı bir Java metodu `pure` değil, `unknown` olur. Böyle bir çağrı yapan bir `tool`, `unknown` etkisine açıkça izin vermelidir.

Bir etki daha, `mutate`, içseldir. Çağrının, kendisinden uzun yaşayan belleğe yazdığı anlamına gelir: bir alan, bir dizi öğesi, bir koleksiyon, bir `StringBuilder`. Programın kendi durumuyla ilgilidir; bu yüzden bir `tool` onu asla bildirmez (`requires { mutate }` E0079 olur). Bir [sözleşme](specification.md) ifadesinde bulunmamalıdır.

```
$ onionc --effects Counter.on
Counter#set(int): mutate
Counter#get(): pure
Counter#<init>(int): pure
```

Kendi `this` nesnesini dolduran bir kurucu hiçbir şeyi değiştirmiş sayılmaz, çünkü nesne henüz başka kimsenin elinde değildir. Bu yüzden `new Counter(1)` `pure` sayılır.

<!-- en: 69fa931ead -->
## Bilgiler nereden gelir

Derleyici `onion/effect-table.txt` adlı bir tabloyla gelir. Her satır bir metodu veya `*` ile bütün bir sınıfı sınıflandırır. Tek bir metodun satırı, sınıfının satırına üstün gelir:

```
onion.DateTime#*=pure
onion.DateTime#now=clock
onion.Files#copy=read,write
onion.Cli#parse=console,exec
```

Tablonun kapsadıkları:

- **Standart kütüphanenin tamamı.** Etkisi olan sınıflar şunlardır: `Files`, `FileWatcher`, `FileResource`, `Proc`, `Http`, `HttpResource`, `Config`, `IO`, `Terminal`, `Cli`, `DateTime`, `Timing`, `Rand`, `OnionMath`, `Archive`, `Db`, `Migration`, `Migrations`, `Schema`, `Seeds`, `Net`, `Server`, `WebApi`, `Sessions`, `RateLimit`, `Hash`, `Crypt`, `Retry`, `Cache`, `Future`, `Concurrent`, `Log` ve `ToolCli`. Yerleşik uzantı metotları arasında, `Map` üzerindeki `getOrPut` (`onion.prelude.Extension$Map_K_V`) `mutate` etkisine sahiptir.
- **Yaygın JDK değerleri ve koleksiyonları** ile `now` metotları `clock` olan `java.time`.
- **JDK dosya erişimi**: `java.io` içindeki dosya akışları ve `File` ile `java.nio.file.Files`. `BufferedReader` gibi sarmalayıcılar `unknown` kalır, çünkü bir soketi veya `System.in` akışını sarıyor olabilirler.
- **Etkisi olan, iyi bilinen JDK çağrıları**: `System::getenv`, `System::exit`, `Runtime::exec`, `Thread::sleep` ve `System::out` alanının tipi olan `PrintStream`.

`List`, `Map`, `Set`, `StringBuilder`, `Iterator`, `Matcher` ve `StringJoiner` gibi değişebilir durum tutan sınıflar için varsayılan `mutate` değeridir. Yalnızca nesneye dokunmadığı bilinen metotlar `pure` olarak listelenir; kurucular da öyle. Böylece sonraki bir JDK'nın eklediği bir metot asla yanlışlıkla `pure` sayılmaz.

Tablo nesneleri değil, tipleri bilir. Bir `PrintStream`, dosyaya yazdığında bile `console` sayılır. Bu önemliyse `Files` ve `IO` kullanın.

<!-- en: da175cbc5d -->
## Kütüphaneler kendi çağrılarını sınıflandırabilir

Bir kütüphanenin jar'ı, aynı biçimde kendi tablosunu şurada taşıyabilir:

```text
META-INF/onion/effect-table.txt
```

Derleyici onu derleme sınıf yolundaki her jar'dan okur: `-classpath`, bir betiğin `//> using dep` satırları ve bir projenin `[dependencies]` bölümü. Böylece kütüphaneyi çağıran bir `tool`, `unknown` yerine `requires { net, env }` gibi gerçek etkileri bildirir.

Bir etki sabit bir işlenen belirtebilir, `effect:operand`:

```text
# Class#method=effect[:operand][,effect[:operand]...]   or   Class#method=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#claude=pure
```

- İşlenen, çevresindeki boşluklar hariç, ilk `:` ile sonraki `,` arasındaki her şeydir.
- Boş olamaz; `pure` ve `unknown` işlenen kabul etmez.
- O metodun her çağrısı için `--plan` onu gösterir, `--contract` ise `staticOperands` içinde listeler. Çağrının kendisinden okunan işlenenlere eklenir (bkz. [Kaynakta açıkça yazılan işlenenler](../guide/tools.md#operands-the-source-spells-out)).

Derleyici bir kütüphanenin tablosuna şu kuralları uygular:

- **Yalnızca kendi sınıfları.** Bir satır ancak sınıfın dosyası aynı jar'daysa sayılır. Diğer satırlar, jar başına bir uyarıyla, **W0018**, yok sayılır.
- **`onion.*` ve `java.*` için yerleşik tablo kazanır.** Bir kütüphane yine de `onion.llm.Llm` gibi, yerleşik tablonun kapsamadığı bir `onion.*` sınıfını sınıflandırabilir.
- **Bir sınıf, sınıf yolundaki ilk jar'a aittir.** İki jar aynı sınıfı sınıflandırdığında yalnızca ilkinin satırları sayılır.
- **Bozuk bir tablo tümüyle yok sayılır.** **W0017** uyarısı jar'ı ve satırı belirtir. Jar'a yapılan çağrılar yeniden `unknown` olur; bu yüzden onu kullanan bir `tool` E0077 ile başarısız olur.

Derleyici bu tabloları yalnızca `tool` bildiren bir program için veya `--effects` ile okur. Sınıf yolundaki dizinlere bakmaz. `--Wno W0017,W0018` iki uyarıyı da susturur.

<!-- en: 3b1b297eb1 -->
## Bir metodun kümesi nasıl hesaplanır

Derleyici gövdedeki her çağrıya bakar ve etkilerini birleştirir:

- Bir kütüphane çağrısı, etkilerini tablodan alır.
- Programınızdaki bir metoda veya kurucuya yapılan çağrı, özyineleme dahil kaç çağrıdan geçerse geçsin, onun için hesaplanan etkileri alır.
- İkisinin de açıklamadığı bir çağrı `unknown` olur.

İki durum sizi şaşırtabilir:

- **Bir lambda**, onu çağıran metoda değil, onu oluşturan metoda sayılır.
- **Varsayılan bir argüman**, onu yazmayan her çağırana sayılır. `def f(n: Long = System::currentTimeMillis())` için `f` `pure` olur, `f()` çağıran ise `clock` etkisine sahiptir.

Sonuç, bir metodun tek bir çalıştırmada ne yapacağını değil, ne *yapabileceğini* söyler. Hiç çalışmayan bir dal da sayılır. Soru «bunu çalıştırdığımda neye izin veriyorum?» sorusudur; bu yüzden fazladan bir etki zararsızdır, eksik bir etki ise değildir.

<!-- en: 5e3e6e11ef -->
## Bunun garanti etmedikleri

- **Bir korumalı alan (sandbox) değildir.** Hiçbir şey bir programın çalışmasını engellemez. Etkiler, çalışması gerekip gerekmediğine sizin veya bir `tool`'un karar verebilmesi için vardır.
- **Yansıma (reflection), sınıf yükleyiciler ve yerel kod izlenmez.** Onlara ulaşan çağrı `unknown` olur.
- **Tablo, standart kütüphaneyi dağıtıldığı hâliyle tanımlar.** `onion.Files` adında kendi sınıfınızı sağlarsanız onun için yine tablo yanıt verir.
- **İşlenenler eksiktir.** `--plan`, kaynakta okuyabildiği işlenenleri de gösterir: sabit bir URL'nin sunucusu, bir `Proc` komutu, `System::getenv` çağrısına verilen ad, sabit bir yol. Sabit olmayan bir işlenen `(operand not statically known)` olarak yazdırılır, asla tahmin edilmez.
