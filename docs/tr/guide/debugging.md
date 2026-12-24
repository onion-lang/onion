<!-- en: 6e6b808c1d -->
# Hata Ayıklama

Hata raporunun söylediğiyle başlayın. Sonra yazdırın; programı hata ayıklayıcıyla ancak ondan sonra durdurun.

<!-- en: cd37de43b2 -->
## Raporu okuyun

Betik, başarısız olan satırı belirtir ve gösterir. `onion run` da öyle yapar, oraya götüren çağrılarla birlikte:

```console
$ onion cart.on
cart.on:6: error: IllegalArgumentException: negative count: ink
  6 |     if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
  (run with --stacktrace for the full JVM trace)
```

| Çalıştırdığınız | İzin tamamı için |
|---|---|
| `onion script.on` | `onion --stacktrace script.on` |
| `onion run` | `onion run --verbose` |
| `onion test` | başarısız satır rapordadır; `--verbose` testlerin yazdırdıklarını da gösterir |
| `java -jar app.jar` | her zaman yazdırılır |

Bir izde kendi dosyalarınızı arayın:

```text
	at cartMain.total(cart.on:6)
	at mainMain.main(main.on:3)
```

`cart.on`'un fonksiyonları `cartMain` sınıfındadır. Bir lambda'nın kodunun kendi sınıfı vardır, örneğin `cartMain$Closure1`.

<!-- en: 55d5e50cdc -->
## Yazdırma ve günlük tutma

- **`println(x)`** hızlıdır. Record'lar, listeler ve map'ler içeriklerini gösterir.
- **`Log::debug("cache", ["size": n])`** programda kalabilir. Yalnızca `ONION_LOG=debug` ile yazdırır.

<!-- en: 1b3274d04f -->
## Tipi sorma

Derleyici bir tip konusunda sizinle anlaşamıyorsa ona sorun. REPL'deki `:type` kodu çalıştırmaz:

```text
$ onion repl
onion> val x = [1, 2]
onion> :type x.map { y -> y * 2.0 }
x.map { y -> y * 2.0 }: List[Double]
```

[Dil sunucusu](../tools/language-server.md) olan bir düzenleyici, bir adın üzerine geldiğinizde tipi gösterir.

<!-- en: 3df8af2856 -->
## Adımlamadan değişkenleri görme

`onion debug` programı bir kez çalıştırır ve rapor yazar. Kimsenin hata ayıklayıcı başında oturması gerekmez; bu yüzden bir yapay zekâ ajanına, bir günlüğe ve aceleniz olduğunda uygundur. İstisna, her çağrının değişkenleriyle gelir:

```console
$ onion debug cart.on
[1] exception java.lang.IllegalArgumentException: negative count: ink  (not caught)
  at cart.on:6 in cartMain.total
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    sum: Int = 240
    i: Item = Item(name=ink, price=80, count=-1)
  at cart.on:11 in cartMain.start
    11 | println(total([new Item("pen", 120, 2), new Item("ink", 80, -1)]))
    args: String[] = []
exit code: 1
```

Bir değerin nasıl oluştuğunu görmek için bir fonksiyonu izleyin. Her satır neyi değiştirdiğini gösterir:

```console
$ onion debug --trace total cart.on
[1] trace of cartMain.total, called from cart.on:11
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    4 | var sum = 0    # sum = 0
    5 | foreach i in items {    # i = Item(name=pen, price=120, count=2)
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    7 | sum += i.price() * i.count()    # sum: 0 -> 240
    5 | foreach i in items {    # i = Item(name=ink, price=80, count=-1)
```

| İstediğiniz | Seçenek |
|---|---|
| Bir satırdaki veya fonksiyondaki değişkenler | `--at 7`, `--at cart.on:7`, `--at total`, `--at Cart.total` |
| Yalnızca ilgilendiğiniz geçiş | `--at "7 if sum > 100"` |
| Tüm değişkenler yerine bazı ifadeler | `--at 7 --show "i.name()" --show "sum / 2"` |
| Bir fonksiyonun her satırı | `--trace total` |
| Programın yakaladığı istisnalar da | `--caught` |
| Bir yerin ilk 5 geçişinden fazlası | `--hits 50` |
| 60 saniyeden önce bir yanıt | `--timeout 5` |

- Bir betikte, `onion debug run -- <arguments>` ile bir projede ve `onion debug test <name>` ile onun testlerinde **çalışır**. Seçenekler bu sözcüklerden önce gelir.
- **Bitmeyen bir program** sınırda durdurulur. Rapor o zaman her iş parçacığının nerede olduğunu değişkenleriyle, kilitlenmede ise kilidi kimin tuttuğunu söyler.
- **Programın yazdırdıkları**, duruşlar arasında kendi yerinde, `out|` veya `err|` ardından görünür. Uzun bir çıktının ilk ve son satırları tutulur.
- **Bir değeri göstermek** onun `toString()`'ini çalıştırır. Bir `--show` veya `if` de programın metotlarını çağırabilir.
- **Çıkış kodu**, program çalıştırılabildiyse `0`'dır. Programın kendi kodu son satırdadır.

<!-- en: 10c394a06e -->
## Bir satırda durma

[Onion uzantısı](../tools/language-server.md#vscode-integration) olan VS Code'da satırın yanındaki kenar boşluğuna tıklayıp F5'e basın. Program orada durur ve değişkenlerini gösterir.

Neovim veya Emacs gibi, Debug Adapter Protocol konuşan başka düzenleyiciler de aynısını yapabilir. `onion-lsp --debug-adapter` ile [kurun](../tools/language-server.md#debugging).

<!-- en: e2ddc75f1f -->
### jdb ile

Her JVM hata ayıklayıcısı bir Onion programını durdurup değişkenlerini gösterebilir. Programı, birini bekleyecek biçimde başlatın:

```bash
export ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005"
onion run                 # or: onion script.on
```

Başka bir terminalden bağlanın. `jdb`, JDK ile gelir:

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at cartMain:7
main[1] run
Breakpoint hit: "thread=main", cartMain.total(), line=7 bci=83
main[1] locals
Method arguments:
items = instance of java.util.ArrayList(id=1237)
Local variables:
sum = 0
i = instance of Item(id=1238)
main[1] print i
 i = "Item(name=pen, price=120, count=2)"
main[1] where
  [1] cartMain.total (cart.on:7)
  [2] mainMain.main (main.on:3)
```

| Komut | Yaptığı |
|---|---|
| `stop at cartMain:7`, `stop in Item.name` | satıra veya metoda göre kesme noktası koyar |
| `locals`, `print i` | değişkenleri veya tek bir değeri gösterir |
| `next`, `step`, `cont` | sonraki satıra gider, bir çağrıya girer veya devam eder |
| `catch java.lang.IllegalArgumentException` | fırlatıldığı yerde durur |

- Bir jar için aynı seçeneği Java'ya geçirin: `java -agentlib:jdwp=... -jar app.jar`.
- İşiniz bitince `unset ONION_JAVA_OPTS` çalıştırın. Yoksa her `onion` komutu bir hata ayıklayıcı bekler.
- **Adresi `127.0.0.1` olarak bırakın.** Porta ulaşabilen herkes sizin adınıza kod çalıştırabilir.

<!-- en: 6fdef30d5e -->
## Takılan veya yavaş bir program

JDK'nın araçları, çalışan bir Onion programında işe yarar:

```bash
jps -l                                   # the process id
jcmd <pid> Thread.print                  # what every thread is doing now
jcmd <pid> GC.class_histogram            # which objects fill the memory
```

`Thread.print`, bir iz gibi fonksiyonlarınızı ve satırlarınızı adlandırır. Birkaç saniye arayla iki kez alın: ikisinde de bulunan satır, programın beklediği yerdir.

Zamanın nereye gittiğini görmek için Flight Recorder ile kaydedin ve dosyayı [JDK Mission Control](https://jdk.java.net/jmc/)'de açın:

```bash
ONION_JAVA_OPTS="-XX:StartFlightRecording=filename=run.jfr" onion report.on
jfr summary run.jfr
```

Tek bir parçanın süresini ölçmek için `Timing::measure("load") { load() }` kullanın.

<!-- en: 488a45c01d -->
## Yalnızca canlı ortamda

- Arayabilmek için alanlarla günlük tutun: `Log::error("could not save", ["id": id], e)`.
- `server.accessLog()` her isteğe bir `id` verir. Bir istisnanın satırında da aynısı bulunur.
- [Canlı Ortamda Çalıştırma](production.md); günlükleri, ölçümleri ve sağlık denetimlerini anlatır.

<!-- en: e5c4aa8ce5 -->
## Derleyici yanılıyor

Çökerse veya bir program, kaynağının söylediğinden başka bir şey yaparsa bu Onion'daki bir hatadır. Programı olabildiğince kısaltın ve [bildirin](https://github.com/onion-lang/onion/issues/new?template=friction.md).

<!-- en: 9904d3f4ca -->
## Sonraki Adımlar

- [Betik Çalıştırıcı](../tools/script-runner.md) - `onion`'ın tüm seçenekleri
- [Hata Kodları](../reference/error-codes.md) - Bir derleme hatasının anlamı
