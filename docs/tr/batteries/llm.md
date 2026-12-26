<!-- en: 8520e57242 -->
# LLM ek kütüphanesi (`onion-llm`)

`onion-llm`, Onion'un ilk *ek kütüphanesidir* (battery): isteğe bağlıdır ve `onion.jar` içinde değil, onun yanında kendi Maven yapıtı olarak yayımlanır. Claude'u Anthropic Messages API üzerinden çağırır ve yanıtı, JSON dosyalarınızı zaten okuyan aynı `Shape` ile tipli bir record olarak okur:

```onion
//> using dep "org.onion-lang:onion-llm:<version>"
import { onion.llm.Llm; onion.llm.LlmError }

record Action(owner: String, task: String) { shape doc = json }
record Summary(title: String, actions: List[Action], risk: Int?) { shape doc = json }

val claude = Llm::claude().effort("low").system("You summarize meetings.")
val r: Result[Summary, LlmError] = claude.ask(Summary::doc(), "Summarize: " + notes)
r match {
  case ok: Result.Ok => println(ok.value().title())
  case err: Result.Err =>
    err.error() match {
      case e: LlmError.Refusal => println("declined: " + e.category())
      case e: LlmError.Invalid => foreach d: Defect in e.defects() { println(d.describe()) }
      case e: LlmError.Truncated => println("output cut at max_tokens")
      case e: LlmError.Api => println("api " + e.status() + ": " + e.message())
      case e: LlmError.Transport => println("network: " + e.message())
    }
}

val t: Result[String, LlmError] = claude.text("Say hi in Japanese")
```

Record, yanıtın tek tanımıdır. `Summary::doc().jsonSchema()` yapılandırılmış çıktı biçimi olarak gönderilir; böylece model o biçimle sınırlanır. `Summary::doc().parse(...)` yanıtı okur; bu yüzden hâlâ uymayan bir şey istisna olarak değil, `actions[1].owner` gibi yollar taşıyan kusurlar olarak döner.

<!-- en: 7f2ba5e6dd -->
## Kurulum

Sürümler Maven Central'da, Onion'un kendisiyle aynı sürüm numarasıyla `org.onion-lang:onion-llm` olarak yayımlanır. Bir betik için yalnızca `//> using dep` satırı yeterlidir (bkz. [Betik Çalıştırıcı](../tools/script-runner.md)):

```onion
//> using dep "org.onion-lang:onion-llm:<version>"
```

Bir proje onu `onion.toml` içinde listeler:

```toml
[dependencies]
"org.onion-lang:onion-llm" = "<version>"
```

| | |
|---|---|
| Koordinatlar | `org.onion-lang:onion-llm:<version>` |
| Paket | `onion.llm` (`Llm`, `Claude`, `LlmError`) |
| Bağımlılıkları | `com.anthropic:anthropic-java` 2.68.0 (resmî Java SDK'sı) |
| Onion çalışma zamanı | `org.onion-lang:onion`, `provided`: betikler zaten `onion.jar` ile çalışır, bu yüzden ek kütüphane ikinci bir kopya getirmez |

Onion çalışma zamanı bilerek `provided` yapılmıştır. `//> using dep` ve `[dependencies]` dolaylı bağımlılıkların tümünü sınıf yoluna koyar; bu yüzden sıradan bir bağımlılık, betiği çalıştıran derleyicinin yanına, belki başka bir sürümde, ikinci bir derleyici (ve onun ASM, JLine ve LSP4J kütüphanelerini) yüklerdi. Ek kütüphaneyi doğrudan kullanan bir Java veya Kotlin programı, `org.onion-lang:onion` bağımlılığını aynı sürümle kendisi bildirir.

<!-- en: 7ed3376294 -->
### Yayımlanmamış bir derleme

Henüz yayımlanmamış bir ek kütüphaneyi denemek için Onion kaynak kopyasından bir Maven deposu oluşturun:

```bash
./build.on maven --version 0.135.0-local
```

Bu, ek kütüphanenin testlerini de çalıştırır. Depo, kaynak kopyasındaki `target/standalone/maven` dizinidir ve yalnızca belirttiğiniz sürümü içerir.

Sonra o depoyu, bağımlılığın yanında mutlak bir `file:` URL'si olarak belirtin. Betikte `//> using repository`, `onion.toml` içinde `[[repositories]]` kullanın:

```onion
//> using dep "org.onion-lang:onion-llm:0.135.0-local"
//> using repository "file:///home/you/onion/target/standalone/maven"
```

```toml
[dependencies]
"org.onion-lang:onion-llm" = "0.135.0-local"

[[repositories]]
url = "file:///home/you/onion/target/standalone/maven"
```

Windows'ta URL `file:///C:/Users/you/onion/target/standalone/maven` biçimindedir.

`onion.jar` dosyasının kendisi değişmez: ek kütüphane ve SDK yalnızca onları isteyen betiklerin ve projelerin sınıf yolundadır.

<!-- en: 3ce6432584 -->
## API

`Llm::claude()` bir `Claude` döndürür: bir istemcinin değişmez tanımı. Her oluşturucu adımı yeni bir `Claude` döndürür ve alıcıyı olduğu gibi bırakır; böylece temel bir istemci paylaşılıp özelleştirilebilir. Oluşturmanın etkisi yoktur; API'yi yalnızca `ask` ve `text` çağırır.

| Metot | Anlamı |
|---|---|
| `Llm::claude()` | Aşağıdaki varsayılanlar |
| `Llm::claude(model)` | Başka bir modelle varsayılanlar |
| `.model(id)` | Model kimliği, örneğin `"claude-sonnet-5-5"` |
| `.effort(level)` | `output_config.effort`: `"low"`, `"medium"`, `"high"`, `"xhigh"`, `"max"` |
| `.maxTokens(n)` | `max_tokens`, çıktının üst sınırı |
| `.system(text)` | Sistem istemi (`null` onu kaldırır) |
| `.fallbacks(on)` | Sunucu tarafındaki ret yedeği, varsayılan olarak açık |
| `.baseUrl(url)` | İstekleri başka bir yere gönderir: bir ağ geçidi, bir vekil sunucu, testlerde yerel bir sahte sunucu |
| `.apiKey(key)` | Ortamdan bir anahtar aramak yerine bu anahtarı kullanır |
| `.ask(shape, prompt)` | `Result[T, LlmError]`: `json` shape'iyle okunan bir yanıt |
| `.text(prompt)` | `Result[String, LlmError]`: serbest metin yanıtı |

Hatalı bir değer verilen oluşturucu adımı (`effort("extreme")`, `maxTokens(0)`, göreli bir `baseUrl`), yazıldığı yerde `IllegalArgumentException` fırlatır. JSON Schema'sı olmayan bir shape verilen `ask` da öyle yapar: yalnızca `shape name = json` shape'inin şeması vardır (`Shape.hasJsonSchema()`) ve regex ya da config shape'i vermek, bir yanıttan öğrenilecek bir şey değil, programlama hatasıdır. Bunlar `Http::request` oluşturucusuyla aynı kurallardır.

<!-- en: bd992bc019 -->
### Varsayılanlar

| Ayar | Varsayılan | Değiştirmek için |
|---|---|---|
| Model | `claude-opus-5-5` | `.model(...)` |
| Çaba düzeyi | `"medium"` | `.effort(...)` |
| `max_tokens` | 16000 | `.maxTokens(...)` |
| Ret yedeği | **açık**: `server-side-fallback-2026-07-01` beta başlığıyla birlikte `fallbacks: "default"` | `.fallbacks(false)` |
| Kimlik bilgileri | `ANTHROPIC_API_KEY` veya bir `ant auth login` profili | `.apiKey(...)` |
| Yeniden denemeler | SDK'nınkiler: 429, 5xx ve bağlantı hataları için artan beklemelerle 2 yeniden deneme | — |

Ret yedeği varsayılan olarak açıktır. Bir güvenlik sınıflandırıcısı bir isteği geri çevirdiğinde API, reddi size döndürmek yerine isteği sunucu tarafında, Anthropic'in o ret türü için önerdiği yedek modelde yeniden çalıştırır. `LlmError.Refusal` değerini yalnızca zincirdeki her model geri çevirdiğinde görürsünüz. `.fallbacks(false)` ne `fallbacks` alanını ne de beta başlığını gönderir; bu yüzden geri çevrilen bir istek doğrudan ret olarak döner.

Ek kütüphane asla `thinking` parametresi göndermez. Claude Opus 5.5 her zaman düşünür ve hem `thinking: {type: "disabled"}` değerini hem de token bütçesini 400 ile reddeder. Denetim, çaba düzeyidir: daha düşük çaba, daha az düşünme demektir. İstekler akışsızdır.

Kimlik bilgileri SDK'nın `fromEnv()` çağrısındaki gibi çözümlenir: `ANTHROPIC_API_KEY` (veya `ANTHROPIC_AUTH_TOKEN`), yoksa bir `ant auth login` profili. `ANTHROPIC_BASE_URL` dikkate alınır, `.baseUrl(...)` ise onu geçersiz kılar. Hiç kimlik bilgisi yoksa istek yine de kimlik doğrulaması olmadan gider ve `LlmError.Api` 401 `authentication_error` olarak döner.

<!-- en: f4a5c69ac9 -->
### Bir yanıt nasıl okunur

Her çağrı yanıtı sabit bir sırayla denetler:

1. `stop_reason: "refusal"`, API verdiyse `stop_details` içindeki kategori ve açıklamayla birlikte `LlmError.Refusal` olur. Ret bir HTTP 200'dür; bu yüzden içerik okunmadan önce denetlenir.
2. `stop_reason: "max_tokens"` (veya `"model_context_window_exceeded"`), kısmi metni koruyarak `LlmError.Truncated` olur.
3. Aksi hâlde yanıt, metin bloklarının metnidir; düşünme blokları atlanır. `text` onu döndürür. `ask` onu `shape.parse` ile okur; `Outcome.Bad` ise her kusuru ve ham metni taşıyan `LlmError.Invalid` olur.

<!-- en: 411b743897 -->
## Hatalar

`LlmError`, içinde beş record bulunan mühürlü (sealed) bir arayüzdür. Bir örüntü iç içe bir tipi noktayla adlandırır ve mühürlü bir tip üzerindeki `match`, bütün durumları kapsayıp kapsamadığı bakımından denetlenir. Bu yüzden bu sayfanın başındaki `match` için `case _` gerekmez ve bir durumu atlamak derleme hatasıdır (E0042).

| Durum | Bileşenler | Ne zaman |
|---|---|---|
| `LlmError.Transport` | `message()`, `cause()` | HTTP yanıtı yok: bağlantı kurulamadı veya koptu, yanıt okunamadı ya da ayarlanmış bir kimlik bilgisi kaynağı çözümlenemedi |
| `LlmError.Api` | `status()`, `errorType()`, `message()`, `retryable()` | API bir hata durumuyla yanıt verdi. `errorType()` API'nin hata türüdür (`"invalid_request_error"`, `"rate_limit_error"`, `"overloaded_error"`, ...). `retryable()` 429 ve 5xx için true olur; SDK bunları zaten yeniden denemiştir |
| `LlmError.Refusal` | `category()`, `explanation()` | `stop_reason: "refusal"`. İki bileşen de null olabilir |
| `LlmError.Truncated` | `stopReason()`, `partialText()` | Çıktı `max_tokens` sınırına ulaştı: `.maxTokens(...)` değerini yükseltin |
| `LlmError.Invalid` | `defects()`, `rawText()` | Yanıt, shape olarak okunamıyor |

Her durumun, onu tek satırda anlatan bir `describe()` metodu da vardır.

API hatasının türü `type()` değil, `errorType()` metodudur: `type` Onion'da ayrılmış bir sözcüktür, bu yüzden `e.type()` ayrıştırılamaz.

Hatalar birer değerdir: `ask` ve `text` onları `Err` içinde döndürür, asla fırlatmaz. İstisnalar, yukarıdaki programlama hataları (`IllegalArgumentException`) ve kesilen bir iş parçacığıdır.

<!-- en: 90ba1f8fa3 -->
## Etkiler ve `--plan`

Ek kütüphanenin jar'ı, `META-INF/onion/effect-table.txt` konumunda bir etki tablosu taşır:

```
onion.llm.Llm#*=pure
onion.llm.Claude#*=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Claude#text=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.LlmError#*=pure
```

İstemci oluşturmak `pure` sayılır. `ask` ve `text`, `net` (`api.anthropic.com` adresine) ve `env` (`ANTHROPIC_API_KEY` okurlar) etkilerine sahiptir. Hata değerleri `pure` sayılır.

Derleyici bu tabloyu sınıf yolundaki jar'dan okur (bkz. [etki başvurusu](../reference/effects.md)). Bu yüzden Claude'u çağıran bir `tool` gerçek etkileri bildirir ve `net` veya `env` yazmamak hatadır (E0077):

```onion
tool summarize(notes: String, out: String): Int
  requires { read(notes), write(out), net, env, console } {
  Llm::claude().ask(Summary::doc(), Files::readText(notes)) match {
    case Result.Ok(s) => Files::writeText(out, s.title()); return 0
    case Result.Err(e) => println(e.describe()); return 1
  }
}
```

`--plan`, API'yi çağırmadan tool'un nelere dokunacağını gösterir:

```
$ onion summarize.on --plan notes.txt summary.txt
plan: `summarize` would
  read    derived from notes = notes.txt
  write   derived from out = summary.txt
  net     api.anthropic.com
  env     ANTHROPIC_API_KEY
  console
```

<!-- en: 43b81c73e9 -->
## API anahtarı olmadan test etme

İstemciyi, Messages API gibi yanıt veren yerel bir sunucuya yöneltin. `baseUrl` ve `apiKey` bunun için vardır. Ağa hiç ulaşmaması gereken bir test, bir `onion.Server` başlatabilir, hazır bir yanıt sunabilir ve sonunda onu durdurabilir:

```onion
import { onion.llm.Llm; onion.llm.Claude; onion.llm.LlmError }

def summarizeAgainst(fixture: String): Result[Summary, LlmError] {
  val body = Files::readText("tests/fixtures/" + fixture)
  val server = Server::start("127.0.0.1", 0).handleAll { req ->
    Server::status(200, body).withHeader("Content-Type", "application/json")
  }
  try {
    val claude: Claude = Llm::claude().baseUrl("http://127.0.0.1:" + server.port()).apiKey("test-key")
    return claude.ask(Summary::doc(), "notes")
  } finally {
    server.stop()
  }
}
```

Hazır bir yanıt Messages API'nin biçimindedir: önce bir düşünme bloğu, sonra bir metin bloğu içeren `content` ve bir `stop_reason`. Ret için `content` boştur, `stop_reason` `"refusal"` olur ve `stop_details`, `category` ile `explanation` değerlerini taşır.

<!-- en: 9bbc546767 -->
## Ek kütüphaneyi derleme

Ek kütüphane `batteries/llm` içindedir. Asla `onion.jar` dosyasının parçası olmaz. Tek bir görev onu derler ve test eder:

```bash
./build.on test-llm   # writes target/standalone/onion-llm.jar
```

Testler ağa asla ulaşmaz. İstemciyi, hazır Messages API JSON'u döndüren ve her isteği kaydeden yerel bir `com.sun.net.httpserver.HttpServer` sunucusuna yöneltirler; böylece neyin gönderildiğini denetleyebilirler: model, `output_config.effort`, `output_config.format` olarak shape'in JSON Schema'sı, `fallbacks: "default"` ve beta başlığı.
