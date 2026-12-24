<!-- en: 8520e57242 -->
# LLM-Batterie (`onion-llm`)

`onion-llm` ist Onions erste *Batterie*: eine optionale Bibliothek, die als eigenes Maven-Artefakt neben `onion.jar` veröffentlicht wird und nicht darin steckt. Sie ruft Claude über die Messages API von Anthropic auf und liest die Antwort als typisierten Record ein, mit demselben `Shape`, der schon Ihre JSON-Dateien liest:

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

Der Record ist die einzige Beschreibung der Antwort. `Summary::doc().jsonSchema()` wird als Format der strukturierten Ausgabe gesendet, das Modell ist also an diese Form gebunden. `Summary::doc().parse(...)` liest die Antwort. Was dann immer noch nicht passt, kommt als Liste von Defekten mit Pfaden wie `actions[1].owner` zurück, nicht als Exception.

<!-- en: 7f2ba5e6dd -->
## Installation

Releases erscheinen auf Maven Central als `org.onion-lang:onion-llm`, mit derselben Versionsnummer wie Onion selbst. Ein Skript braucht nur die Zeile `//> using dep` (siehe [Skriptstarter](../tools/script-runner.md)):

```onion
//> using dep "org.onion-lang:onion-llm:<version>"
```

Ein Projekt führt sie in `onion.toml` auf:

```toml
[dependencies]
"org.onion-lang:onion-llm" = "<version>"
```

| | |
|---|---|
| Koordinaten | `org.onion-lang:onion-llm:<version>` |
| Paket | `onion.llm` (`Llm`, `Claude`, `LlmError`) |
| Hängt ab von | `com.anthropic:anthropic-java` 2.68.0 (das offizielle Java-SDK) |
| Onion-Laufzeit | `org.onion-lang:onion`, `provided`: Skripte laufen bereits mit `onion.jar`, die Batterie bringt also keine zweite Kopie mit |

Die Onion-Laufzeit ist absichtlich `provided`. `//> using dep` und `[dependencies]` legen alle transitiven Abhängigkeiten in den Klassenpfad. Eine normale Abhängigkeit würde daher neben dem Compiler, der das Skript ausführt, einen zweiten laden (samt ASM, JLine und LSP4J), womöglich in einer anderen Version. Ein Java- oder Kotlin-Programm, das die Batterie direkt verwendet, deklariert `org.onion-lang:onion` selbst, in derselben Version.

<!-- en: 7ed3376294 -->
### Ein unveröffentlichter Build

Um eine noch nicht veröffentlichte Batterie auszuprobieren, bauen Sie aus einem Checkout von Onion ein Maven-Repository:

```bash
./build.on maven --version 0.135.0-local
```

Dabei laufen auch die Tests der Batterie. Das Repository liegt im Checkout unter `target/standalone/maven` und enthält nur die Version, die Sie angeben.

Geben Sie dieses Repository dann neben der Abhängigkeit an, als absolute `file:`-URL. Verwenden Sie `//> using repository` in einem Skript oder `[[repositories]]` in `onion.toml`:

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

Unter Windows sieht die URL so aus: `file:///C:/Users/you/onion/target/standalone/maven`.

`onion.jar` selbst ändert sich nicht: Die Batterie und das SDK liegen nur im Klassenpfad der Skripte und Projekte, die sie anfordern.

<!-- en: 3ce6432584 -->
## Die API

`Llm::claude()` gibt einen `Claude` zurück: die unveränderliche Beschreibung eines Clients. Jeder Builder-Schritt gibt einen neuen `Claude` zurück und lässt den alten, wie er war. So können Sie einen Basis-Client gemeinsam nutzen und anpassen. Das Bauen hat keine Effekte; nur `ask` und `text` rufen die API auf.

| Methode | Bedeutung |
|---|---|
| `Llm::claude()` | Die Vorgaben von unten |
| `Llm::claude(model)` | Die Vorgaben mit einem anderen Modell |
| `.model(id)` | Die Modell-ID, z. B. `"claude-sonnet-5-5"` |
| `.effort(level)` | `output_config.effort`: `"low"`, `"medium"`, `"high"`, `"xhigh"`, `"max"` |
| `.maxTokens(n)` | `max_tokens`, die Obergrenze der Ausgabe |
| `.system(text)` | Der System-Prompt (`null` entfernt ihn) |
| `.fallbacks(on)` | Das serverseitige Ausweichmodell bei Ablehnungen, standardmäßig an |
| `.baseUrl(url)` | Sendet Anfragen woandershin: an ein Gateway, einen Proxy, einen lokalen Ersatzserver in Tests |
| `.apiKey(key)` | Verwendet diesen Schlüssel, statt einen aus der Umgebung zu ermitteln |
| `.ask(shape, prompt)` | `Result[T, LlmError]`: eine Antwort, gelesen mit einem `json`-Shape |
| `.text(prompt)` | `Result[String, LlmError]`: eine Antwort als freier Text |

Ein Builder-Schritt mit einem falschen Wert (`effort("extreme")`, `maxTokens(0)`, eine relative `baseUrl`) wirft `IllegalArgumentException` dort, wo er steht. Das tut auch `ask` bei einem Shape ohne JSON Schema: Nur ein Shape der Form `shape name = json` hat eines (`Shape.hasJsonSchema()`), und einen Regex- oder config-Shape zu übergeben ist ein Programmierfehler, den man nicht erst an einer Antwort bemerken sollte. Für den Builder von `Http::request` gelten dieselben Regeln.

<!-- en: bd992bc019 -->
### Vorgaben

| Einstellung | Vorgabe | Ändern mit |
|---|---|---|
| Modell | `claude-opus-5-5` | `.model(...)` |
| Aufwand (effort) | `"medium"` | `.effort(...)` |
| `max_tokens` | 16000 | `.maxTokens(...)` |
| Ausweichen bei Ablehnung | **an**: `fallbacks: "default"` mit dem Beta-Header `server-side-fallback-2026-07-01` | `.fallbacks(false)` |
| Zugangsdaten | `ANTHROPIC_API_KEY` oder ein Profil von `ant auth login` | `.apiKey(...)` |
| Wiederholungen | die des SDK: 2 Wiederholungen mit wachsenden Pausen bei 429, 5xx und Verbindungsfehlern | — |

Das Ausweichen bei Ablehnung ist standardmäßig an. Wenn ein Sicherheitsklassifikator eine Anfrage ablehnt, führt die API sie serverseitig mit dem Ausweichmodell erneut aus, das Anthropic für diese Kategorie empfiehlt, statt Ihnen die Ablehnung zurückzugeben. `LlmError.Refusal` sehen Sie nur, wenn jedes Modell der Kette abgelehnt hat. `.fallbacks(false)` sendet weder das Feld `fallbacks` noch den Beta-Header; eine abgelehnte Anfrage kommt dann direkt als Ablehnung zurück.

Die Batterie sendet nie einen Parameter `thinking`. Claude Opus 5.5 denkt immer nach und beantwortet sowohl `thinking: {type: "disabled"}` als auch ein Token-Budget mit 400. Gesteuert wird über den Aufwand: Weniger Aufwand bedeutet weniger Nachdenken. Anfragen verwenden kein Streaming.

Zugangsdaten werden wie bei `fromEnv()` des SDK ermittelt: `ANTHROPIC_API_KEY` (oder `ANTHROPIC_AUTH_TOKEN`), sonst ein Profil von `ant auth login`. `ANTHROPIC_BASE_URL` wird beachtet, und `.baseUrl(...)` hat Vorrang davor. Ganz ohne Zugangsdaten geht die Anfrage trotzdem hinaus, nicht authentifiziert, und kommt als `LlmError.Api` 401 `authentication_error` zurück.

<!-- en: f4a5c69ac9 -->
### Wie eine Antwort gelesen wird

Jeder Aufruf prüft die Antwort in einer festen Reihenfolge:

1. `stop_reason: "refusal"` wird zu `LlmError.Refusal`, mit Kategorie und Erklärung aus `stop_details`, sofern die API sie liefert. Eine Ablehnung ist ein HTTP 200; deshalb wird sie geprüft, bevor irgendetwas den Inhalt liest.
2. `stop_reason: "max_tokens"` (oder `"model_context_window_exceeded"`) wird zu `LlmError.Truncated` und behält den Teiltext.
3. Andernfalls ist die Antwort der Text der Textblöcke; Denkblöcke werden übersprungen. `text` gibt ihn zurück. `ask` liest ihn mit `shape.parse`, und ein `Outcome.Bad` wird zu `LlmError.Invalid` mit allen Defekten und dem Rohtext.

<!-- en: 411b743897 -->
## Fehler

`LlmError` ist ein versiegeltes Interface mit fünf verschachtelten Records. Ein Muster nennt einen verschachtelten Typ mit einem Punkt, und ein `match` über einen versiegelten Typ wird auf Vollständigkeit geprüft. Das `match` am Anfang dieser Seite braucht also kein `case _`, und ein vergessener Fall ist ein Kompilierfehler (E0042).

| Fall | Komponenten | Wann |
|---|---|---|
| `LlmError.Transport` | `message()`, `cause()` | Keine HTTP-Antwort: Die Verbindung schlug fehl oder brach ab, die Antwort war nicht lesbar, oder eine konfigurierte Quelle für Zugangsdaten ließ sich nicht auflösen |
| `LlmError.Api` | `status()`, `errorType()`, `message()`, `retryable()` | Die API antwortete mit einem Fehlerstatus. `errorType()` ist der Fehlertyp der API (`"invalid_request_error"`, `"rate_limit_error"`, `"overloaded_error"`, ...). `retryable()` ist true bei 429 und 5xx; das SDK hat diese bereits wiederholt |
| `LlmError.Refusal` | `category()`, `explanation()` | `stop_reason: "refusal"`. Beide Komponenten können null sein |
| `LlmError.Truncated` | `stopReason()`, `partialText()` | Die Ausgabe hat `max_tokens` erreicht: Erhöhen Sie `.maxTokens(...)` |
| `LlmError.Invalid` | `defects()`, `rawText()` | Die Antwort lässt sich mit dem Shape nicht lesen |

Jeder Fall hat außerdem `describe()`, eine einzeilige Beschreibung.

Der Typ des API-Fehlers heißt `errorType()`, nicht `type()`: `type` ist in Onion ein reserviertes Wort, `e.type()` ließe sich also nicht parsen.

Fehler sind Werte: `ask` und `text` geben sie in einem `Err` zurück und werfen sie nie. Ausnahmen sind die oben genannten Programmierfehler (`IllegalArgumentException`) und ein unterbrochener Thread.

<!-- en: 90ba1f8fa3 -->
## Effekte und `--plan`

Das Jar der Batterie enthält unter `META-INF/onion/effect-table.txt` eine Effekttabelle:

```
onion.llm.Llm#*=pure
onion.llm.Claude#*=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Claude#text=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.LlmError#*=pure
```

Einen Client zu bauen ist `pure`. `ask` und `text` sind `net` (zu `api.anthropic.com`) und `env` (sie lesen `ANTHROPIC_API_KEY`). Die Fehlerwerte sind `pure`.

Der Compiler liest diese Tabelle aus dem Jar im Klassenpfad (siehe [Effektreferenz](../reference/effects.md)). Ein `tool`, das Claude aufruft, deklariert also die echten Effekte, und `net` oder `env` wegzulassen ist ein Fehler (E0077):

```onion
tool summarize(notes: String, out: String): Int
  requires { read(notes), write(out), net, env, console } {
  Llm::claude().ask(Summary::doc(), Files::readText(notes)) match {
    case Result.Ok(s) => Files::writeText(out, s.title()); return 0
    case Result.Err(e) => println(e.describe()); return 1
  }
}
```

`--plan` zeigt, was das Tool berühren würde, ohne die API aufzurufen:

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
## Testen ohne API-Schlüssel

Richten Sie den Client auf einen lokalen Server, der wie die Messages API antwortet. Dafür gibt es `baseUrl` und `apiKey`. Ein Test, der nie ins Netz gehen soll, kann einen `onion.Server` starten, eine vorbereitete Antwort ausliefern und ihn danach beenden:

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

Eine vorbereitete Antwort hat die Form der Messages API: `content` mit einem Denkblock und danach einem Textblock, dazu ein `stop_reason`. Bei einer Ablehnung ist `content` leer, `stop_reason` ist `"refusal"`, und `stop_details` enthält `category` und `explanation`.

<!-- en: 9bbc546767 -->
## Die Batterie bauen

Die Batterie liegt in `batteries/llm`. Sie ist nie Teil von `onion.jar`. Eine einzige Aufgabe baut und testet sie:

```bash
./build.on test-llm   # writes target/standalone/onion-llm.jar
```

Die Tests gehen nie ins Netz. Sie richten den Client auf einen lokalen `com.sun.net.httpserver.HttpServer`, der vorbereitetes JSON der Messages API zurückgibt und jede Anfrage aufzeichnet. So können sie prüfen, was gesendet wurde: das Modell, `output_config.effort`, das JSON Schema des Shapes als `output_config.format`, `fallbacks: "default"` und den Beta-Header.
