<!-- en: fa95b38a87 -->
# Shape

Una **shape** descrive come si corrispondono un testo e un valore tipizzato. La dichiari una volta sola; lettura, scrittura e segnalazione degli errori derivano tutte da quell'unica descrizione.

<!-- en: 18daa864af -->
## `from re"…"` o `shape`? {#from-re-or-shape}

Entrambi derivano un parser per un record da un'espressione regolare. Cambia ciò che ottieni in caso di errore.

| Ti serve | Scrivi |
|---|---|
| un valore o `null`; saltare le righe errate | `record R(...) from re"…"` → `R::parse`, `R::parseAll` |
| il motivo per cui una riga non è valida, o riscriverla con `print` | `record R(...) { shape name = re"…" }` → `R::name()` |
| più formati per un record | più clausole `shape` (`from` può stare accanto) |

In breve: `from` quando ti interessano solo le corrispondenze; `shape` quando ti interessa anche il resto.

<!-- en: a750fa35e5 -->
## `derive!(Json, Yaml)` o `shape doc = json`? {#derive-or-json-shape}

Entrambi trasformano un record in JSON e viceversa. Cambiano la portata e ciò che ottieni in caso di errore.

|  | `derive!(Json, Yaml)` | `shape doc = json` |
|---|---|---|
| Componenti | scalari, date, enum, `T?` | scalari, date, enum, `T?`, `List`, `Map`, record annidati |
| Errore | `null` | `Outcome` con ogni difetto e il suo percorso |
| Formati | JSON e YAML | JSON; anche `= yaml`, `= toml` |
| Chiamata | `u.toJson()`, `User::fromJson(s)` | `Doc::doc().print(d)`, `Doc::doc().parse(s)` |
| Extra | `toMap` / `fromMap` | `jsonSchema()`, leggi |

- **`derive!(Json, Yaml)`:** un record piatto, vuoi la chiamata in una riga, oppure ti serve YAML.
- **`shape doc = json`:** il record contiene liste o record annidati, devi dire *perché* un input non è valido, oppure ti serve un JSON Schema.

<!-- en: 8a2247b95e -->
## Il problema che risolve

Leggere una riga di log in un record è sempre stato possibile:

```onion
record Access(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val rows = Access::parseAll(logText)
```

Eseguilo su mille righe di cui cinque corrotte e ottieni 995 righe. Le altre cinque sono sparite: non contate, non segnalate e indistinguibili da un file che ha sempre avuto solo 995 righe. Su una di quelle `Access::parse` restituisce `null`, che è anche ciò che restituisce per una riga che non è affatto una voce del log degli accessi.

<!-- en: f7052a78f6 -->
## Dichiarare una shape

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}
```

`shape name = ...` dà un nome al confine, così un record può averne quante ne servono:

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
  shape tabbed = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
  shape doc    = json
}
```

`shape` è una parola chiave soft: resta utilizzabile come normale identificatore.

<!-- en: fadba0313c -->
## Leggere

`parse` restituisce un `Outcome`: un valore, oppure **tutti** i motivi per cui non c'è.

```onion
val o = Access::common().parse(line)
if o.isOk() { println(o.get().path()) }
else        { println(o.describe()) }
```

Un difetto sa da dove viene e che cosa ci si aspettava:

```onion
Access::common().parse("10.0.0.1 GET")
// ip: ... no. The whole line did not match:
//   expected "match of /(\S+) (\w+) (\S+) (\d+)/", found "10.0.0.1 GET"

Access::common().parse("10.0.0.1 GET /x 99999999999")
//   status: expected Int, found 99999999999      <- a broken field, not a non-match
```

È la distinzione che `from re"..."` non può esprimere: restituisce `null` in entrambi i casi.

<!-- en: 01a9d23661 -->
## Leggere molte righe

```onion
val each = Access::common().eachLine(logText)

val rows    = Outcome::values(each)     // the 995 that read
val defects = Outcome::defects(each)    // the 5 that did not, with line numbers

foreach d: Defect in defects {
  println("line " + d.origin().line() + ": " + d.expected())
}
```

Usa invece `lines()` quando un risultato parziale non ha senso: o tutto o niente, e segnala insieme i difetti di ogni riga errata.

<!-- en: 8c2aa9eb3d -->
## Scrivere

Una shape scrive oltre a leggere, e le due direzioni concordano:

```onion
val s = Access::common()
s.parse(s.print(row)).get() == row     // true
```

Non tutti i pattern si possono scrivere. `\s+` come separatore non ha una resa unica (quanti spazi?), quindi una shape simile è di sola lettura e lo dice:

```onion
record Pt(x: Int, y: Int) {
  shape loose = re"(-?\d+)\s+(-?\d+)"
}

Pt::loose().canPrint()     // false
```

È una domanda che puoi porre, non un metodo che in silenzio non esiste.

Alcune shape sanno scrivere ma rifiutano comunque un valore particolare, quando scriverlo romperebbe l'andata e ritorno. `lines()` e `sepBy(separator)` uniscono le rese degli elementi con un delimitatore, un a capo o il testo separatore, così alla rilettura si distingue un vero confine dal contenuto di un elemento. Se la resa di un elemento contiene già quel delimitatore, l'unione creerebbe in silenzio un elemento in più, falso. Entrambi lanciano `IllegalArgumentException` indicando l'indice dell'elemento, invece di scrivere qualcosa di sbagliato:

```onion
val intList: Shape[List[Int]] = intShape.sepBy(",")
intList.print(evilInts)   // throws: element at index 1 contains the separator, ...
```

`shape name = config` ha la stessa protezione un livello più su: una riga `key = value` arriva fino a fine riga, quindi nemmeno un valore il cui testo contiene un a capo è rappresentabile; `print` e `printLossless` lanciano un'eccezione che nomina il campo, invece di inserire una voce falsa.

<!-- en: a0f46e4061 -->
## Documenti

Se indichi un formato al posto di un pattern, viene letto un documento strutturato, con i nomi dei componenti come chiavi:

```onion
record Person(name: String, age: Int) {
  shape doc = json
}

Person::doc().parse("{\"age\": 30}")
//   name: expected String, found absent
```

I formati supportati sono `json`, `yaml`, `toml` e `config`. Un nome non riconosciuto è un errore di compilazione (E0076).

<!-- en: d1e2b8041e -->
### Liste, record annidati e chiavi assenti

Una shape `json`, `yaml` o `toml` legge strutture, non solo scalari. Oltre ai tipi scalari, i suoi componenti possono essere:

- `List[S]` per uno scalare `S`: un array JSON di quello scalare
- `R`, un record che dichiara una propria shape json, yaml o toml: un oggetto annidato
- `List[R]` di un record simile: un array di oggetti
- un enum con dei `case` che dichiara una shape json: [uno tra più oggetti](#one-of-several)
- un enum senza `case`: il nome di una costante
- un valore `java.time`, `BigDecimal`, `BigInteger`, `UUID` o `URI`: [vedi sotto](#dates-money-and-enums)
- `Map[String, T]` di uno qualsiasi di questi: un oggetto con chiavi qualsiasi
- `T?` di uno qualsiasi di questi: la chiave può essere assente o `null`, e il componente è allora `null`

```onion
record Action(owner: String, task: String) {
  shape doc = json
}

record Summary(title: String, decisions: List[String], actions: List[Action], lead: Action?) {
  shape doc = json
public:
  static def nested(): Boolean
    ensures result
  {
    val v = new Summary("sync", ["ship"], [new Action("sato", "review")], null)
    return Summary::doc().parse(Summary::doc().print(v)).get() == v
  }
}
```

Un record annidato viene letto con la sua **prima** shape json in ordine di dichiarazione, o con la prima yaml o toml se non ne ha una json. Il record può essere dichiarato ovunque e può persino contenere se stesso (`record Node(name: String, kids: List[Node])`).

Gli errori si accumulano comunque, e ciascuno indica l'intero percorso del punto in cui è avvenuto. Un elemento errato non nasconde mai gli altri:

```onion
Summary::doc().parse("{\"title\": \"t\", \"decisions\": [\"a\", 3], \"actions\": [{\"owner\": \"o\"}, 5]}")
//   decisions[1]: expected String, found 3
//   actions[0].task: expected String, found absent
//   actions[1]: expected object, found 5
```

Una shape `yaml` legge allo stesso modo un workflow o un file compose, una shape `toml` un `Cargo.toml`, e un difetto indica la riga:

```onion
record Step(name: String?, uses: String?, run: String?) { shape doc = yaml }
record Job(steps: List[Step]) { shape doc = yaml }

val job = Job::doc().parse(Files::readText("job.yaml"))
job.defects().forEach { d -> println(d) }
// <input>:4: steps[1].run: expected String, found 5
```

<!-- en: 65ae96a76b -->
### Date, denaro ed enum

Questi non hanno bisogno di una shape propria:

```onion
import {
  java.math.BigDecimal
  java.time.LocalDate
}

enum State { DRAFT, SENT, PAID }

record Invoice(number: String, due: LocalDate, state: State, amounts: Map[String, BigDecimal]) {
  shape doc = json
}

val text = """{"number": "A-1", "due": "2026-01-31", "state": "SENT", "amounts": {"JPY": 1200, "USD": 19.99}}"""
val invoice = Invoice::doc().parse(text).get()
println(invoice.due().plusDays(30L))       // 2026-03-02
println(invoice.amounts()["USD"])          // 19.99

Invoice::doc().parse(text.replace("SENT", "sent")).defects().forEach { d -> println(d) }
// <input>:1: state: expected "DRAFT" or "SENT" or "PAID", found "sent"
```

| Componente | Nel documento |
|---|---|
| `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime`, `Instant` | testo ISO 8601; in TOML, il suo tipo data |
| `Duration` | `1h30m`, `2d 4h`, `1.5s`, `250ms`, o testo ISO 8601 come `PT1H30M`. Scritto come ISO 8601 |
| `BigDecimal`, `BigInteger` | un numero, letto con tutte le cifre; si legge anche un testo che contiene un numero |
| un enum | il nome della costante, esatto |
| `UUID`, `URI` | testo |

<!-- en: 5c7ade45af -->
### Valori predefiniti

Il valore predefinito di un componente si usa quando la sua chiave è assente, in un documento `json`, `yaml`, `toml` o `config`:

```onion
record Service(host: String, port: Int = 8080, note: String? = "none") {
  shape doc = json
}

println(Service::doc().parse("{\"host\": \"a\"}").get())
println(Service::doc().parse("{\"host\": \"a\", \"note\": null}").get())
// Service(host=a, port=8080, note=none)
// Service(host=a, port=8080, note=null)
```

- Una chiave presente viene letta come sempre. Un valore errato è un difetto e non ricade sul valore predefinito.
- Un `null` esplicito viene conservato per un `T?`. Per qualsiasi altro componente è un difetto.
- Un valore predefinito può leggere un componente precedente: `record Span(from: Int, to: Int = from + 1)`.
- `print` scrive tutti i componenti. `parseLossless` e `printLossless` di una shape `config` non aggiungono righe per un valore predefinito usato. Una shape `config` non può scrivere `null` per un componente con valore predefinito e lancia `IllegalArgumentException`.
- Una shape con espressione regolare e `derive!` non usano i valori predefiniti.

<!-- en: c64a14effd -->
### Che cosa legge ogni formato

Solo `json`, `yaml` e `toml` leggono liste, map e record annidati. Una shape con espressione regolare o `config` legge un valore per componente: uno scalare, una data, un enum, un `BigDecimal`, un `UUID`:

```onion
import { java.time.Instant }

enum Level { INFO, WARN, ERROR }
record Line(at: Instant, level: Level, text: String) from re"(\S+) (\w+) (.*)"

val line = Line::parse("2026-12-24T10:00:00Z WARN disk is full")
println(line?.level())                                        // WARN
println(Line::parse("2026-12-24T10:00:00Z LOUD disk"))        // null: no such Level
```

Poiché tutte le shape di un record leggono gli stessi componenti, lo stesso vale per un record che le mescola: E0061 nomina la clausola che non può leggere il componente.

Una shape con espressione regolare o `config` accetta `T?`, come le altre: una chiave assente, o un gruppo di cattura che non ha partecipato alla corrispondenza, si legge come `null` invece del valore convenzionale non null di un componente mancante che non ammette null (`""` per una `String`). Anche `derive!(Json, Yaml)` accetta `T?`: una chiave mancante o un null JSON si legge come `null`, e un componente `null` viene scritto come vero `null` JSON/YAML, non come chiave omessa. In entrambi i casi, una chiave presente con il tipo sbagliato fa comunque fallire l'intero record.

<!-- en: c74b8c01ce -->
### Uno tra più {#one-of-several}

Un enum con dei `case` legge un oggetto che è uno tra più generi. La chiave `type` dice quale:

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Left(number: Int)
  case Closed
}

Event::doc().parse(text) match {
  case Outcome.Ok(Renamed(title)) => println("now " + title)
  case Outcome.Ok(event) => println("something else: " + event)
  case Outcome.Bad(defects) => foreach d in defects { println(d) }
}
```

| Valore | Testo |
|---|---|
| `new Renamed("Plan")` | `{"type":"Renamed","title":"Plan"}` |
| `new Closed()` | `{"type":"Closed"}` |

- La clausola sta prima del primo `case`.
- Un `type` sconosciuto o assente è un difetto in `type` che elenca i case.
- Il JSON Schema è un `anyOf`, il tipo TypeScript è un'unione.

<!-- en: d62ad7f053 -->
### Un JSON Schema per l'output strutturato

Una shape json può descrivere i documenti che legge come JSON Schema, la forma accettata dalla modalità di output strutturato di un LLM. Il record è allora l'unica descrizione della risposta, invece di un record più uno schema scritto a mano da tenere allineato:

```onion
Summary::doc().jsonSchema()
// {"type":"object",
//  "properties":{"title":{"type":"string"},
//                "decisions":{"type":"array","items":{"type":"string"}},
//                "actions":{"type":"array","items":{"type":"object", ... }},
//                "lead":{"anyOf":[{"type":"object", ... },{"type":"null"}]}},
//  "required":["title","decisions","actions"],
//  "additionalProperties":false}
```

Ogni oggetto è chiuso (`additionalProperties: false`) e richiede tutti i componenti che non ammettono null e non hanno un valore predefinito; uno che ammette null accetta `null`. Gli interi diventano `integer`, `Double`/`Float` diventano `number`. Lo schema è testo JSON; `Json::parse` lo trasforma in una map da inserire nel corpo di una richiesta.

`hasJsonSchema()` dice se una shape può farlo: solo una shape json può, e `jsonSchema()` di ogni altra shape lancia un'eccezione invece di descrivere documenti che non legge.

`describe(component, text)` aggiunge una `"description"` a un componente, cioè le indicazioni sui campi che porta uno schema scritto a mano. La qualità dell'output strutturato dipende da questo, e non serve alcuna modifica al linguaggio:

```onion
val schema = Summary::doc()
  .describe("title", "a one-line summary of the decision")
  .describe("risk", "1 (low) to 5 (high)")
  .jsonSchema()
```

Restituisce una nuova shape; lettura e scrittura non cambiano, e le chiamate si concatenano. Lancia `UnsupportedOperationException` dove lo farebbe `jsonSchema()`, e `IllegalArgumentException` per un nome di componente che la shape non ha.

<!-- en: 05c294239e -->
## File e URL

```onion
val one  = file"person.json".read(Person::doc())
val many = file"access.log".eachLine(Access::common())
val api  = http"https://example.com/p".read(Person::doc())
```

Ogni difetto porta il percorso o l'URL, quindi un errore dice *quale* risorsa. Anche un file illeggibile è un difetto, non un'eccezione: a un confine, leggere qualcosa che potrebbe non esserci è la normalità.

Il metodo è `read`, non `as`: `as` è la parola chiave per le conversioni.

<!-- en: c690ea02eb -->
## Shape senza perdite: L1 e L2

Ogni shape che sa scrivere garantisce **L1**, la legge dell'andata e ritorno: `parse(print(v)) == Ok(v)`. La legge inversa, **L2**, `print(parse(t)) == t`, in generale è falsa, per ragioni ordinarie: `"007"` è un `Int` perfettamente valido che viene riscritto come `"7"`, e due documenti che differiscono solo negli spazi si leggono allo stesso modo. Una shape che soddisfa anche L2 è **senza perdite**, ed è su questo che si fonda il modificare e riscrivere un file.

`shape name = config` è la prima shape senza perdite: un documento `key = value` con commenti. `parseLossless` restituisce il valore insieme a un `Residue`, tutto ciò che la shape non ha consumato: commenti, righe vuote, ordine delle chiavi, spaziatura, chiavi sconosciute e la grafia originale di ogni valore. `printLossless` ricompone i due:

```onion
record Server(host: String, port: Int, debug: Boolean) {
  shape cfg = config
public:
  static def l2(): Boolean
    ensures result
  {
    val t = "# prod\nhost = h\nport = 007\ndebug = true\n"
    val r = Server::cfg().parseLossless(t).get()
    return Server::cfg().printLossless(r.value(), r.residue()) == t
  }
}
```

Il punto è il predicato `ensures result`: L2 non è un commento, viene verificata dalla macchina durante la build, e una shape che smettesse di soddisfarla non compilerebbe più. La modifica passa per la stessa coppia: cambia un componente e solo il suo valore viene riscritto; un componente *invariato* conserva la grafia originale, quindi `007` resta `007` a meno che il programma non abbia davvero cambiato la porta.

L'assenza di perdite è un'affermazione, non un valore predefinito: `isLossless()` risponde onestamente, una shape con perdite rifiuta `parseLossless` invece di fingere con un residuo vuoto, e un residuo è accettato solo dalla shape che l'ha prodotto.

Un valore `String` in un file config segue una sola regola: il testo tra virgolette doppie è preso alla lettera, tutto il resto viene privato degli spazi ai bordi. `print` mette un valore tra virgolette solo quando serve (spazi ai bordi, inizia con `"` o contiene ` #`), quindi un'andata e ritorno L1 non perde mai uno spazio:

| Nel file | Si legge come |
|---|---|
| `name = "Alice"` | `Alice` |
| `name =   Alice  ` | `Alice` |
| `name = "  Alice  "` | `  Alice  ` |
| `name = Alice   # admin` | `Alice` |
| `name = "A #1"  # admin` | `A #1` |
| `name = a#b` | `a#b` |

Uno spazio seguito da `#` inizia un commento a fine riga, in qualsiasi componente. Metti tra virgolette un valore che ha bisogno di ` #`. Una modifica con `printLossless` conserva il commento della riga.

Tra le virgolette, `\"` è una virgoletta e `\\` una barra inversa; ogni altra barra inversa resta com'è. Un valore tra virgolette senza `"` finale, o con una `"` nuda all'interno, è un `Defect` sulla sua riga.

<!-- en: 3c7a3189b5 -->
### Modificare un file attraverso la lente

`Lossless` è una lente: `edit` concentra la modifica sul valore, `render` ricompone il testo attraverso il residuo. Poiché `file"..."` legge fedelmente ogni byte, "cambiare una chiave nel config senza rovinarlo", il compito che ogni editor di config improvvisato sbaglia, sta in tre righe, e la riscrittura è un effetto dichiarato e controllato quando vive in un `tool`:

```onion
val lens = file(path).readLossless(Server::cfg()).get()
val out  = lens.edit { v -> v.copy(port = 9090) }.render()
Files::writeText(path, out)
```

Dopo, `diff` mostra esattamente una riga cambiata. La demo (`run/ConfigEditDemo.on`) lo esegue come tool, quindi `--plan` mostra la lettura e la scrittura prima che accada qualcosa.

<!-- en: 6023207c41 -->
## Controllare una shape durante la build

Una `static def` che restituisce `Boolean` e dichiara `ensures result` viene eseguita in compilazione, quindi la proprietà di andata e ritorno può essere verificata dalla macchina. Con parametri, si usano valori di esempio:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

Un predicato con un tipo di parametro per cui non si possono generare esempi è un errore (E0113), non viene saltato in silenzio: un controllo che non viene eseguito non deve sembrare uno superato.

<!-- en: 13975a5aed -->
## Scrivere la propria shape

Le derivazioni incluse (`re""`, `json`, `yaml`, `toml`, `config`) sono volutamente un insieme chiuso: le loro leggi arrivano insieme a loro. Per un formato di cui il compilatore non ha mai sentito parlare (record a larghezza fissa, framing binario, un protocollo su misura) implementa direttamente `onion.Shape[T]`:

```onion
class FixedWidth conforms Shape[Person] {
public:
  def this {}
  def parse(text: String, origin: Origin): Outcome[Person] { ... }
  def canPrint(): Boolean = true
  def print(v: Person): String { ... }
  def describe(): String = "fixed-width Person"
}

def fixedWidthL1(): Boolean
  ensures result
{
  val s = new FixedWidth()
  val v = new Person("KOTA", 42)
  return s.parse(s.print(v)).get() == v
}
```

I combinatori `eachLine`, `sepBy`, `xmap`, `orElse` sono già pronti, e gli errori parlano lo stesso vocabolario `Outcome`/`Defect` di ogni shape inclusa.

La build controlla l'andata e ritorno di una shape scritta da te, senza che tu lo chieda. Genera valori di esempio e richiede che `parse(print(v))` restituisca `v`:

- Un valore che non torna è un errore di compilazione (**E0114**), e il messaggio lo mostra.
- Ridefinisci `printable(v)` quando la shape può scrivere solo alcuni valori.
- Un tipo di valore per cui non si possono generare esempi dà l'avviso W0022, e una shape che esegue I/O dà W0023.
- Una shape di sola lettura lo dice con `canPrint(): false` e non viene controllata.

Un predicato come `fixedWidthL1` aggiunge un valore scelto da te. Se è falso, è E0113.

<!-- en: 7b40655664 -->
## Quando usare direttamente `Shapes`

`onion.Shapes` offre come normale API le stesse quattro costruzioni che `shape name = ...` deriva, per una shape su un tipo che non hai dichiarato tu:

- `Shapes::regex`: la forma `re"..."`
- `Shapes::json`: la forma `json`; il suo overload a cinque argomenti accetta i tag estesi dei componenti (`List[Int]`, `Nested`, un `?` finale) e un thunk di shape annidata per ogni componente
- `Shapes::yaml`: la forma `yaml`
- `Shapes::toml`: la forma `toml`
- `Shapes::config`: la forma `config`, senza perdite (`parseLossless`/`printLossless`) come `shape name = config`

<!-- en: 357ead54ab -->
## Vedi anche

- [Script](scripting.md): letterali con prefisso, `|>`, CLI automatica
- [Specifica del linguaggio](../reference/specification.md#records)
- `run/BrokenLogDemo.on`: tutto quanto in un solo programma
