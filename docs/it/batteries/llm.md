<!-- en: 8520e57242 -->
# Batteria LLM (`onion-llm`)

`onion-llm` è la prima *batteria* di Onion: una libreria opzionale, pubblicata come artefatto Maven a sé, accanto a `onion.jar` e non al suo interno. Chiama Claude attraverso la Messages API di Anthropic e rilegge la risposta come un record tipizzato, tramite la stessa `Shape` che legge già i tuoi file JSON:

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

Il record è l'unica descrizione della risposta. `Summary::doc().jsonSchema()` viene inviato come formato dell'output strutturato, quindi il modello è vincolato a quella forma, e `Summary::doc().parse(...)` legge la risposta, quindi ciò che ancora non corrisponde torna come difetti con percorsi come `actions[1].owner`, non come eccezione.

<!-- en: 7f2ba5e6dd -->
## Installazione

Le release sono pubblicate su Maven Central come `org.onion-lang:onion-llm`, con la stessa versione di Onion. A uno script basta la riga `//> using dep` (vedi [Esecuzione di script](../tools/script-runner.md)):

```onion
//> using dep "org.onion-lang:onion-llm:<version>"
```

Un progetto la elenca in `onion.toml`:

```toml
[dependencies]
"org.onion-lang:onion-llm" = "<version>"
```

| | |
|---|---|
| Coordinate | `org.onion-lang:onion-llm:<version>` |
| Pacchetto | `onion.llm` (`Llm`, `Claude`, `LlmError`) |
| Dipende da | `com.anthropic:anthropic-java` 2.68.0 (l'SDK Java ufficiale) |
| Runtime di Onion | `org.onion-lang:onion`, `provided`: gli script vengono già eseguiti con `onion.jar`, quindi la batteria non ne porta una seconda copia |

Il runtime di Onion è `provided` di proposito. `//> using dep` e `[dependencies]` mettono nel classpath l'intero insieme transitivo, quindi una dipendenza normale caricherebbe un secondo compilatore (con i suoi ASM, JLine e LSP4J), magari in un'altra versione, accanto a quello che esegue lo script. Un programma Java o Kotlin che usa direttamente la batteria dichiara da sé `org.onion-lang:onion`, nella stessa versione.

<!-- en: 7ed3376294 -->
### Una build non ancora rilasciata

Per provare una batteria non ancora rilasciata, crea un repository Maven da un checkout di Onion:

```bash
./build.on maven --version 0.135.0-local
```

Questo esegue anche i test della batteria. Il repository è `target/standalone/maven` nel checkout e contiene solo la versione che indichi.

Poi indica quel repository accanto alla dipendenza, con un URL `file:` assoluto. Usa `//> using repository` in uno script o `[[repositories]]` in `onion.toml`:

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

Su Windows l'URL ha la forma `file:///C:/Users/you/onion/target/standalone/maven`.

`onion.jar` in sé non cambia: la batteria e l'SDK sono solo nel classpath degli script e dei progetti che li richiedono.

<!-- en: 3ce6432584 -->
## L'API

`Llm::claude()` restituisce un `Claude`: la descrizione immutabile di un client. Ogni passo del builder restituisce un nuovo `Claude` e lascia il ricevente com'era, quindi un client di base si può condividere e specializzare. La costruzione non ha effetti; solo `ask` e `text` chiamano l'API.

| Metodo | Significato |
|---|---|
| `Llm::claude()` | I valori predefiniti riportati sotto |
| `Llm::claude(model)` | I valori predefiniti con un altro modello |
| `.model(id)` | L'id del modello, per esempio `"claude-sonnet-5-5"` |
| `.effort(level)` | `output_config.effort`: `"low"`, `"medium"`, `"high"`, `"xhigh"`, `"max"` |
| `.maxTokens(n)` | `max_tokens`, il limite dell'output |
| `.system(text)` | Il prompt di sistema (`null` lo rimuove) |
| `.fallbacks(on)` | Il ripiego lato server in caso di rifiuto, attivo per impostazione predefinita |
| `.baseUrl(url)` | Invia le richieste altrove: un gateway, un proxy, un finto server locale nei test |
| `.apiKey(key)` | Usa questa chiave invece di cercarne una nell'ambiente |
| `.ask(shape, prompt)` | `Result[T, LlmError]`: una risposta letta attraverso una shape `json` |
| `.text(prompt)` | `Result[String, LlmError]`: una risposta in testo libero |

Un passo del builder a cui si dà un valore sbagliato (`effort("extreme")`, `maxTokens(0)`, un `baseUrl` relativo) lancia `IllegalArgumentException` nel punto in cui è scritto. Lo stesso fa `ask` con una shape che non ha un JSON Schema: solo una shape `shape name = json` ne ha uno (`Shape.hasJsonSchema()`), e passare una shape regex o config è un errore di programmazione, non qualcosa da scoprire da una risposta. Sono le stesse regole del builder di `Http::request`.

<!-- en: bd992bc019 -->
### Valori predefiniti

| Impostazione | Predefinito | Si cambia con |
|---|---|---|
| Modello | `claude-opus-5-5` | `.model(...)` |
| Impegno | `"medium"` | `.effort(...)` |
| `max_tokens` | 16000 | `.maxTokens(...)` |
| Ripiego in caso di rifiuto | **attivo**: `fallbacks: "default"` con l'header beta `server-side-fallback-2026-07-01` | `.fallbacks(false)` |
| Credenziali | `ANTHROPIC_API_KEY`, o un profilo di `ant auth login` | `.apiKey(...)` |
| Nuovi tentativi | quelli dell'SDK: 2 tentativi con attese crescenti per 429, 5xx ed errori di connessione | — |

Il ripiego in caso di rifiuto è attivo per impostazione predefinita. Quando un classificatore di sicurezza rifiuta una richiesta, l'API la riesegue lato server sul modello di ripiego che Anthropic consiglia per quella categoria di rifiuto, invece di restituirti il rifiuto. Vedi `LlmError.Refusal` solo quando tutti i modelli della catena hanno rifiutato. `.fallbacks(false)` non invia né il campo `fallbacks` né l'header beta, quindi una richiesta rifiutata torna direttamente come rifiuto.

La batteria non invia mai un parametro `thinking`. Claude Opus 5.5 ragiona sempre, e respinge con un 400 sia `thinking: {type: "disabled"}` sia un budget di token. Il controllo è l'impegno: meno impegno significa meno ragionamento. Le richieste non usano lo streaming.

Le credenziali si risolvono come fa `fromEnv()` dell'SDK: `ANTHROPIC_API_KEY` (o `ANTHROPIC_AUTH_TOKEN`), altrimenti un profilo di `ant auth login`. `ANTHROPIC_BASE_URL` viene rispettato, e `.baseUrl(...)` lo sostituisce. Senza alcuna credenziale la richiesta parte comunque, non autenticata, e torna come `LlmError.Api` 401 `authentication_error`.

<!-- en: f4a5c69ac9 -->
### Come viene letta una risposta

Ogni chiamata controlla la risposta in un ordine fisso:

1. `stop_reason: "refusal"` diventa `LlmError.Refusal`, con la categoria e la spiegazione di `stop_details` quando l'API le ha fornite. Un rifiuto è un HTTP 200, quindi viene controllato prima di leggere qualsiasi contenuto.
2. `stop_reason: "max_tokens"` (o `"model_context_window_exceeded"`) diventa `LlmError.Truncated`, conservando il testo parziale.
3. Altrimenti la risposta è il testo dei blocchi di testo; i blocchi di ragionamento vengono saltati. `text` lo restituisce. `ask` lo legge con `shape.parse`, e un `Outcome.Bad` diventa `LlmError.Invalid` con tutti i difetti e il testo grezzo.

<!-- en: 411b743897 -->
## Errori

`LlmError` è un'interfaccia sealed con cinque record annidati al suo interno. Un pattern nomina un tipo annidato con un punto, e un `match` su un tipo sealed viene controllato per esaustività. Quindi il `match` all'inizio di questa pagina non ha bisogno di `case _`, e omettere un caso è un errore di compilazione (E0042).

| Caso | Componenti | Quando |
|---|---|---|
| `LlmError.Transport` | `message()`, `cause()` | Nessuna risposta HTTP: la connessione è fallita o si è interrotta, la risposta non si è potuta leggere, o una fonte di credenziali configurata non si è potuta risolvere |
| `LlmError.Api` | `status()`, `errorType()`, `message()`, `retryable()` | L'API ha risposto con uno stato di errore. `errorType()` è il tipo di errore dell'API (`"invalid_request_error"`, `"rate_limit_error"`, `"overloaded_error"`, ...). `retryable()` è true per 429 e 5xx; l'SDK li ha già ritentati |
| `LlmError.Refusal` | `category()`, `explanation()` | `stop_reason: "refusal"`. Entrambi i componenti possono essere null |
| `LlmError.Truncated` | `stopReason()`, `partialText()` | L'output ha raggiunto `max_tokens`: aumenta `.maxTokens(...)` |
| `LlmError.Invalid` | `defects()`, `rawText()` | La risposta non si legge come la shape |

Ogni caso ha anche `describe()`, una descrizione in una riga.

Il tipo dell'errore dell'API è `errorType()`, non `type()`: `type` è una parola riservata in Onion, quindi `e.type()` non supererebbe il parsing.

Gli errori sono valori: `ask` e `text` li restituiscono in un `Err` e non lanciano mai. Fanno eccezione gli errori di programmazione visti sopra (`IllegalArgumentException`) e un thread interrotto.

<!-- en: 90ba1f8fa3 -->
## Effetti e `--plan`

Il jar della batteria contiene una tabella degli effetti in `META-INF/onion/effect-table.txt`:

```
onion.llm.Llm#*=pure
onion.llm.Claude#*=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Claude#text=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.LlmError#*=pure
```

Costruire un client è `pure`. `ask` e `text` sono `net` (verso `api.anthropic.com`) ed `env` (leggono `ANTHROPIC_API_KEY`). I valori di errore sono `pure`.

Il compilatore legge questa tabella dal jar nel classpath (vedi il [riferimento degli effetti](../reference/effects.md)). Quindi un `tool` che chiama Claude dichiara gli effetti reali, e omettere `net` o `env` è un errore (E0077):

```onion
tool summarize(notes: String, out: String): Int
  requires { read(notes), write(out), net, env, console } {
  Llm::claude().ask(Summary::doc(), Files::readText(notes)) match {
    case Result.Ok(s) => Files::writeText(out, s.title()); return 0
    case Result.Err(e) => println(e.describe()); return 1
  }
}
```

`--plan` mostra che cosa toccherebbe il tool, senza chiamare l'API:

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
## Testare senza una chiave API

Punta il client a un server locale che risponde come la Messages API. `baseUrl` e `apiKey` esistono per questo. Un test che non deve mai raggiungere la rete può avviare un `onion.Server`, servire una risposta preparata e fermarlo alla fine:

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

Una risposta preparata ha la forma della Messages API: `content` con un blocco di ragionamento e poi un blocco di testo, e uno `stop_reason`. Per un rifiuto, `content` è vuoto, `stop_reason` è `"refusal"`, e `stop_details` porta `category` ed `explanation`.

<!-- en: 9bbc546767 -->
## Compilare la batteria

La batteria si trova in `batteries/llm`. Non fa mai parte di `onion.jar`. Un solo task la compila e la testa:

```bash
./build.on test-llm   # writes target/standalone/onion-llm.jar
```

I test non raggiungono mai la rete. Puntano il client a un `com.sun.net.httpserver.HttpServer` locale che restituisce JSON preparato della Messages API e registra ogni richiesta, così possono controllare che cosa è stato inviato: il modello, `output_config.effort`, il JSON Schema della shape come `output_config.format`, `fallbacks: "default"` e l'header beta.
