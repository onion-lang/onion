<!-- en: 46413d8519 -->
# Tool'lar ve Yetenekler

`tool`, sınırı olan bir fonksiyondur: programın dışındaki dünyaya ne yapabileceğini baştan söyler ve derleyici onu buna uymaya zorlar.

```onion
tool ingest(src: String, dst: String): Int
  requires { read(src), write(dst) }
{
  val data = Files::readText(src)
  Files::writeText(dst, data)
  return 0
}
```

`requires` bölümü *yetenekleri* listeler: gövdenin gerçekleştirebileceği etkiler; her biri isteğe bağlı olarak, üzerinden çalıştığı parametreye bağlanır. Gövde veya dolaylı da olsa çağırdığı herhangi bir şey, bölümün bildirmediği bir etki gerçekleştirirse program derlenmez.

<!-- en: 4fc16c5691 -->
## Anlaşma: her yerde çıkarım, sınırda bildirim

Sıradan fonksiyonlar asla etki açıklaması taşımaz. Derleyici, gövdeye bakıp çağrıları birleştirerek her birinin ne yapabileceğini çıkarır ([etki başvurusu](../reference/effects.md) sözcükleri ve çözümlemeyi anlatır). Etkileri tek bir yerde, `tool` sınırında bildirirsiniz; denetim de bildirimi çıkarımla karşılaştırır:

```onion
def helper(msg: String): void {
  IO::println(msg)          // inferred: console — no annotation needed
}

tool speak(msg: String): Int
  requires { console }      // declared once, at the boundary
{
  helper(msg)               // covered: helper's inferred console is inside the clause
  return 0
}
```

Etki çok biçimliliği, sıradan imzalarda etki değişkenleri veya işleyiciler yoktur. Bu ölçülülük bilinçlidir: amaç, tüm dile yayılan bir etki sistemi değil, programın kenarında denetlenebilir bir sözdür.

<!-- en: 26be005acf -->
## Bir ihlal nasıl görünür

Yalnızca `read` bildirip sonra yazan bir tool derlenmez; tanı iletisi etkiyi, çağrılanı ve etkiyi getiren çağrının tam yerini belirtir:

```
ingest.on:5:10: [E0077] tool `sneaky` performs `write` here (calling
onion.Files::writeText) but does not declare it. Add `write` to its
`requires { ... }` clause.
  5 |   Files::writeText(dst, data)
    |          ~~~~~~~~~~~~~~~~~~~~
```

Denetim ters yönde de dürüsttür. Gövdenin kullanamayacağı bir yetenek süs değil, hatadır: `net` bildirip ağa hiç dokunmayan bir tool fazlasını iddia eder ve `E0078` alır. Sözcükler arasında olmayan veya tool'da bulunmayan bir parametreyi anan yetenek ise `E0079`'dur.

<!-- en: 661ba159e6 -->
## `unknown` yok sayılmaz, kabul edilir

Etki tablosunun kefil olamadığı bir Java metodunun etkileri *bilinmez*: hiçbir tablo JDK'yı ve classpath'teki her jar'ı kapsayamaz. Bilinmeyeni yasak saymak birlikte çalışmayı öldürür, zararsız saymak ise güvenceyi yalana çevirir. Bu yüzden `unknown` diğer etkiler gibi yayılır ve sınırda açıkça kabul edilmelidir:

```onion
import { java.util.Random; }

tool roll(): Int
  requires { unknown }      // says out loud: this body calls code I cannot vouch for
{
  return new Random().nextInt()
}
```

Bölüm olmadan çağrı yeri, `unknown`'u belirten `E0077` alır. Bölümle birlikte tool'un sözleşmesi doğrudur: «bu, çözümlemenin sınırlayamadığı bir şey yapar.»

<!-- en: e5539d9ba4 -->
## Bir tool'un çalışma sırasındaki maliyeti: sıfır

Etkiler tip denetimi sırasında denetlenir ve orada silinir. Bir `tool`, eşdeğer fonksiyonun bayt kodunun tıpatıp aynısına derlenir; derleyicinin testleri bunu, ikisini de geri çözüp komut komut karşılaştırarak güvence altına alır. Sınır, çalışma sırasındaki bir korumalı alan değil, derleme sırasındaki bir sözdür: tool çağırmak hiçbir şeye mal olmaz ve çalışma sırasında hiçbir şeyi durdurmaz. Güvencesi daha dar ve daha yararlıdır: *derlenen bir tool, bildirdiğinden fazlasını sessizce yapamaz*.

<!-- en: 3b0f24eeab -->
## Bilmeye değer iki ayrıntı

Bir kapanışın etkileri, sonunda onu çağıran değil, onu *oluşturan* fonksiyona yazılır. Tool, yazdıran bir lambda kurarsa, lambda yalnızca başka yerde çağrılsa bile `console` gerekir; denetleyicinin her zaman görebildiği yer, oluşturulduğu yerdir.

Ayrıca `tool` ve `requires` esnek anahtar sözcüklerdir: yalnızca `tool name(` bir bildirim, yalnızca `requires {` bölümü açar; bu yüzden ikisi de mevcut kodda sıradan tanımlayıcı olarak kullanılabilir.

<!-- en: 724fefb8fb -->
## Bildirimden komut satırına

Üst düzeyinde tool bildiren, kendi `main`'i ve üst düzey deyimi olmayan bir betik, bir komut satırı programının *ta kendisidir*. Derleyici her şeyi bildirimlerden türetir. Burada `ingest` ayrıca `count: Int = 3` ve `loud: Boolean = false` alır ve `console` bildirir:

```bash
$ onion ingest.on --contract
[{"tool":"ingest",
  "params":[{"name":"src","type":"String","role":"positional"},
            {"name":"dst","type":"String","role":"positional"},
            {"name":"count","type":"Int","role":"flag","default":"3"},
            {"name":"loud","type":"Boolean","role":"switch","default":"false"}],
  "returns":"Int",
  "capabilities":["read(src)","write(dst)","console"]}]

$ onion ingest.on --help
usage: ingest.on <src> <dst> [--count <Int>] [--loud]
  <src>                   String
  <dst>                   String
  --count <int>           Int (default: 3)
  --loud                  Boolean (default: false)
  requires: read(src), write(dst), console
  --plan                  show what a run would do, without doing it
  --contract              print the machine-readable contract
  --help, -h              show this help
```

Tek kaynak sözleşmedir. `--contract` onu bir ajanın okuması için olduğu gibi yazdırır; `--help`, bayrak ayrıştırma, tipli dönüştürme ve hata iletileri çalışma sırasında ondan, tool'unuza yapılan tipli çağrı ise derleme sırasında aynı bildirimden türetilir. Zorunlu parametreler konumsaldır; varsayılanı olanlar `--name` bayrağı olur (`--count 5` veya `--count=5`); `Boolean` varsayılanları anahtara dönüşür. camelCase bir parametre kendi adının yanı sıra kebab-case bayrağına da yanıt verir: `maxRows`, `--max-rows` veya `--maxRows`'tur ve `--help` kebab-case olanı gösterir. Aynı bayrağı paylaşacak iki parametre (`parseURL` ve `parseUrl`) derleme hatasıdır (`E0093`). Komut satırında verilmeyen bir varsayılan, dilin içinde özgün ifade olarak hesaplanır; asla metne çevrilip geri dönüştürülmez.

`--help` ve bayrak işlemenin ardındaki ayrıştırma ve tipli dönüştürme, `onion.Cli`'yi çağıran üretilmiş koddur. Bu alt düzey çalışma zamanı modülü doğrudan da kullanılabilir; standart kütüphane başvurusundaki [`Cli` Modülü](../reference/stdlib.md#cli-module) bölümüne bakın.

Sabit olmayan bir varsayılanın (örneğin `= retries() + 1`) sözleşmenin alıntılayabileceği bir değeri yoktur; bu yüzden girdisi `"default"` anahtarı yerine `"defaultComputed":true` taşır. `--help` onu `(default: computed at call time)` diye tanımlar; `--plan` ise böyle bir parametreye bağlı, verilmemiş bir işleneni değer uydurmadan veya atlamadan hesaplanan varsayılan olarak bildirir. Bu, `--plan`'ın her yerde uyguladığı dürüstlük kuralının aynısıdır.

Tek başına `--` seçenekleri bitirir: sonrasındaki her şey, nasıl yazılırsa yazılsın bir değerdir; böylece tool'a `--` ile başlayan bir argüman verilebilir. Üç kip bayrağı (`--help`, `--contract`, `--plan`) birbirini dışlar; ikisini vermek sessiz bir seçim değil, hatadır. Komut satırının tek seçicisi ad olduğundan tool adları farklı olmalıdır (`E0082`).

Başarısızlıklar `System.exit` değil, çıkış kodudur: eksik bir konumsal argüman, bildirilen tipe ayrıştırılamayan bir değer veya bilinmeyen bir seçenek; argümanı ve beklenen tipi belirten bir ileti yazdırır, ardından `main` `1` döndürür. Betik birden çok tool bildiriyorsa ilk argüman, alt komut gibi adla birini seçer ve sözleşme her tool için bir girdi taşır.

Tool'un dönüş tipi, neyi yazdıracağını ve çıkış kodunu belirler:

| Dönüş tipi | Çıkış kodu | Çıktı |
|-------------|-----------|--------|
| `Int` | döndürülen değer (işletim sistemi alt 8 bitini tutar, bu yüzden `256`, `0` ile çıkar) | yok |
| `void` | `0` | yok |
| başka her şey (`String`, `Long`, `Boolean`, bir record, ...) | `0` | değer, stdout'ta tek satırda |

Yani `Int` bir yanıt değil, durumdur: sayan bir tool'daki `return lines.size` hiçbir şey yazdırmaz ve sıfırdan farklı bir kodla çıkar; kabuk veya CI adımı bunu başarısızlık sayar. Yanıtı kendiniz yazdırın ve `0` döndürün:

```onion
tool count(path: String): Int requires { read(path), console } {
  println(Files::readLines(path).size)
  return 0
}
```

Her `tool`'un her parametresi, CLI'nin dönüştürebildiği tiplerden biri olmalıdır: `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, bir enum veya bunların bir `List`'i; çünkü komut satırı metninden rastgele bir tipi ayrıştırmanın genel bir yolu yoktur. Başka tipte parametresi (örneğin bir record) olan `tool`, onu hiç çağırmayan bir betiğe sessizce derlenmek yerine, tool'u ve parametreyi belirten bir hatayla derlenmez.

Enum parametresi, sabitlerinden birinin adını büyük veya küçük harfle alır:

```onion
enum Order { SIZE, NAME, AGE }

tool list(dir: String, order: Order = Order::SIZE) requires { console } {
  println(dir + " by " + order)
}
```

```bash
$ onion list.on src --order name
src by NAME
$ onion list.on src --order color
option `--order`: `color` is not a valid Order (SIZE, NAME, AGE).
```

Enum, tool'un kendi modülünde (herhangi bir dosyasında) bildirilmiş olmalı ve sabitleri `case` olmamalıdır. `--help` sabitleri listeler, sözleşme onları `"choices"` olarak içerir.

`List` birden çok değer alır. Varsayılanı yoksa kalan bütün argümanları alır; varsa yinelenebilen bir seçenek olur:

```onion
tool lines(paths: List[String], skip: List[String] = []) requires { read(paths), console } {
  foreach p in paths {
    if p !in skip { println("#{p}: #{Files::readLines(p).size}") }
  }
}
```

```bash
$ onion lines.on a.txt b.txt c.txt --skip b.txt --skip c.txt
a.txt: 12
```

Varsayılanı olmayan bir liste, son zorunlu parametre olmalıdır. Sözleşmedeki kaydında tipinin yanında `"element":"String","repeated":true` bulunur.

`--help`'teki yetenek satırı ve sözleşmedeki `capabilities` alanı belgeleme değildir; yukarıdaki bölümün denetlenmiş bildirimidir. Sözleşmenin tool'un yapabileceğini söylediği şey, derleyicinin aşılamayacağını kanıtladığı şeydir.

<!-- en: b7656a8a2d -->
## `--plan`: bir çalıştırmanın, yapmadan, ne yapacağı

Denetlenen yeteneklerin karşılığı budur. Derleyici gövdenin ne yapabileceğini bildiğinden, CLI *belirli bir çağrının* ne yapacağını, yani bildirilen etkileri gerçek argüman değerleriyle bildirip hiçbirini gerçekleştirmeden çıkabilir:

```bash
$ onion ingest.on access.log /backup/access.log --plan
plan: `ingest` would
  read    derived from src = access.log
  write   derived from dst = /backup/access.log
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

Yetenek, etkiyi bir *parametreye* bağlar; bu yüzden `write derived from dst = …`, yazmanın `dst` üzerinden geçtiğini söyler, çalıştırmanın tam olarak o yola dokunduğunu değil; çünkü gövde ondan `dst + ".1"` kurmakta serbesttir. Argümanlar gerçek bir çalıştırmadaki gibi ayrıştırılır: bozuk bir değer planı da çalıştırmayı başarısız kıldığı gibi başarısız kılar; varsayılanına bırakılan bir işlenen, sözleşmedeki varsayılanı gösterir. Dürüstlük kuralları iki yönde de katıdır. Ortam etkisi (`console`, `clock`, `env`, `rand`) yalın adıyla yazılır. Çözümlemenin bir parametreye bağlayamadığı işlenen, asla tahmin edilmeden `(operand not statically known)` olarak bildirilir. `unknown` taşıyan bir gövde de bunu açıkça söyler:

```
  unknown  — calls code the analysis cannot characterize; this plan is a lower bound
```

Niteleyemediğini sessizce atlayan bir plan, hiç plan olmamasından kötüdür. Deneme çalıştırmasını süs değil, *güvenilir* kılan budur: imzadan türetilen CLI sıradandır; denetlenmiş etkilerden türetilen plan ise gövdenin ne yaptığını bilmeyi gerektirir.

<!-- en: 31469c8a36 -->
### Kaynakta açıkça yazılan işlenenler

Yalın bir yetenek (`net`, `exec`, `env`, `read`, `write`) parametreye bağlı değildir, ama işleneni çoğu zaman kaynakta sabit olarak durur: API'nin ana makinesi, tool'un çalıştırdığı komut, okuduğu ortam değişkeni. `--plan` bunları yazdırır:

```bash
$ onion digest.on out/digest.md gh --plan
plan: `digest` would
  write   derived from out = out/digest.md
  exec    gh … list --repo onion-lang/onion --state all --search … --json number,…
  net     $SLACK_WEBHOOK_URL
  net     api.github.com
  env     SLACK_WEBHOOK_URL
  env     GITHUB_TOKEN
  clock
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

Derleyici, tool'un ulaşabildiği her çağrıdan (gövdesi, oluşturduğu kapanışlar ve geçişli olarak çağırdığı, programın kendi metotları) şunları okur:

| Etki | Gösterilen işlenen | Okunduğu yer |
|--------|---------------|-----------|
| `net` | ana makine (ve port) | `Http::get`/`post`/`put`/`delete`/`postJson`/`getResponse`/`postResponse`/`getBytes`/`download`/`request`'in URL'si (`send()`'e kadarki kurucu adımları üzerinden), bir `http"…"` kaynağı, `Net::connect` |
| `exec` | komut; sabit olmayan her argüman için `…` | `Proc::capture`/`run`/`exec`'in komut sözcükleri veya `captureIn`/`runIn`/`execIn`'de dizinden sonrakiler |
| `env` | değişken adı | `System::getenv("NAME")`, `Config::getEnv("NAME", …)` |
| `read`/`write` | yol | `Files` işlemlerinin ve `download`'un yol argümanı, bir `file"…"` kaynağı |

Bir işlenen şu durumlarda bilinir sayılır: metin sabiti; sabitle *başlayan* bir birleştirme veya yerleştirme (`"https://api.github.com/search?q=" + q`; böyle bir ön ekten yalnızca URL'nin ana makinesi ve yalnızca sabit onu aşıyorsa okunur); bunlardan biriyle bir kez atanan yerel bir `val`; veya `$NAME` olarak gösterilen `System::getenv("NAME")` (ortam değişkeninde tutulan bir webhook URL'si `net $SLACK_WEBHOOK_URL` olarak yazdırılır). URL'deki kullanıcı bilgisi (`user:password@`) asla yazdırılmaz. Her işlenen, etki adı yinelenerek kendi satırını alır; sıra, çağrıların bulunma sırasıdır: önce tool'un kendi gövdesi, sonra çağırdığı metotlar.

`exec` satırı komutun tamamını gösterir: sabit argümanlar olduğu gibi, tam sabit olmayan her argümanın (parametre, döngü değişkeni, `"updated:>=" + since`) yerine `…`; art arda gelenler tek bir taneye iner. Bu yüzden `Proc::capture("gh", kind, "list", "--repo", "onion-lang/onion")`, planda `exec    gh … list --repo onion-lang/onion` olur; yukarıdaki `digest.on` satırını böyle alır. 72 karakterden uzun bir komut kesilir ve `…` ile biter; boşluk veya tırnak içeren argüman tek tırnak içinde gösterilir. İki çağrı yerinden ulaşılan aynı komut bir kez listelenir.

Liste bir **alt sınırdır**. Başka hiçbir şey tahmin edilmez: parametre, `var`, çalışma sırasında hesaplanan değer, yardımcı bir fonksiyonun parametresine geçirilen sabit (argümanlar çağrılanın içine kadar izlenmez). Bir etkinin çağrı yerinde çözümlemenin okuyamadığı bir işlenen varsa, bilinen işlenenlerin ardından aynı etki için bir `(operand not statically known)` satırı gelir; böylece kısmi bir liste asla tam sanılmaz. Parametreye bağlı bir yetenekte (`write(out)`) `derived from` satırı değişmez; aynı etkinin gövdenin başka yerindeki sabit işlenenleri onun altında listelenir.

Aynı bilgiler `--contract`'ta her tool için fazladan bir anahtar olarak, yalnızca bir şey bilindiğinde görünür; var olan her anahtar değerini ve yerini korur:

```json
"staticOperands":{"net":{"known":["$SLACK_WEBHOOK_URL","api.github.com"],"unresolved":false}}
```

O etkinin en az bir çağrı yerinde çözümlemenin belirleyemediği bir işlenen varsa `unresolved` `true` olur. Bir `exec` girdisi ayrıca `commands` taşır: her çağrı yerinin tam argüman listesi; sabit olmayan argüman için `null`. `known` ise komut adlarının listesi olarak kalır:

```json
"exec":{"known":["gh"],"unresolved":false,"commands":[["gh",null,"list","--repo","onion-lang/onion","--state","all","--search",null,"--json","number,title,author,url","--limit","100"]]}
```

<!-- en: 4687f1d1f8 -->
### Kütüphaneler kendi çağrılarını sınıflandırabilir

Bir kütüphane jar'ına yapılan çağrı, aksini söyleyen bir şey yoksa `unknown`'dur; bunu kütüphanenin kendisi söyleyebilir. Derleme classpath'indeki bir jar (`-classpath`, bir `//> using dep` yönergesi, projenin `[dependencies]`'i), `META-INF/onion/effect-table.txt`'te, yerleşik tablonun biçiminde ve her etki için isteğe bağlı sabit bir işlenenle bir etki tablosu içerebilir:

```text
onion.llm.Llm#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#text=pure
```

O jar classpath'teyken `Llm::ask(...)` çağıran bir tool `requires { net, env, console }` bildirir, `unknown` gerekmez; ikisi de betikte geçmese bile planı ana makineyi ve değişkeni adlandırır:

```bash
$ onion ask.on "What is Onion?" --plan
plan: `ask` would
  net     api.anthropic.com
  env     ANTHROPIC_API_KEY
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

Sabit işlenenler, sabitlerden okunanların yanında `--contract`'ın `staticOperands`'ına da katılır. Bir kütüphane yalnızca sınıf dosyası kendi jar'ında olan sınıfları sınıflandırabilir (diğer satırlar W0018 uyarısıyla yok sayılır); `onion.*` ve `java.*` sınıflarında her zaman yerleşik girdi kazanır; iki jar aynı sınıfı sınıflandırıyorsa classpath'te önce gelen kullanılır; ayrıştırılamayan bir tablo ise jar'ı ve satırı belirten W0017 uyarısıyla tümüyle yok sayılır. Satırların tam dil bilgisi ve kuralları [etki başvurusundadır](../reference/effects.md).
