<!-- en: fa95b38a87 -->
# Shapes

Ein **Shape** beschreibt, wie ein Text und ein typisierter Wert einander entsprechen. Sie deklarieren ihn einmal; Parsen, Ausgeben und die Meldung von Fehlern ergeben sich alle aus dieser einen Beschreibung.

<!-- en: 18daa864af -->
## `from re"…"` oder `shape`? {#from-re-or-shape}

Beide leiten aus einem regulären Ausdruck einen Parser für einen Record ab. Sie unterscheiden sich darin, was Sie bei einem Fehlschlag erhalten.

| Sie brauchen | Schreiben Sie |
|---|---|
| einen Wert oder `null`; fehlerhafte Zeilen überspringen | `record R(...) from re"…"` → `R::parse`, `R::parseAll` |
| den Grund, warum eine Zeile scheiterte, oder das Zurückschreiben mit `print` | `record R(...) { shape name = re"…" }` → `R::name()` |
| mehrere Formate für einen Record | mehrere `shape`-Klauseln (`from` darf danebenstehen) |

Kurz gesagt: `from`, wenn Sie nur die Treffer interessieren; `shape`, wenn auch der Rest zählt.

<!-- en: a750fa35e5 -->
## `derive!(Json, Yaml)` oder `shape doc = json`? {#derive-or-json-shape}

Beide wandeln einen Record in JSON um und zurück. Sie unterscheiden sich im Umfang und darin, was Sie bei einem Fehlschlag erhalten.

|  | `derive!(Json, Yaml)` | `shape doc = json` |
|---|---|---|
| Komponenten | Skalare, Datumswerte, Enums, `T?` | Skalare, Datumswerte, Enums, `T?`, `List`, `Map`, verschachtelte Records |
| Fehlschlag | `null` | `Outcome` mit jedem Defekt und seinem Pfad |
| Formate | JSON und YAML | JSON; auch `= yaml`, `= toml` |
| Aufruf | `u.toJson()`, `User::fromJson(s)` | `Doc::doc().print(d)`, `Doc::doc().parse(s)` |
| Extras | `toMap` / `fromMap` | `jsonSchema()`, Gesetze |

- **`derive!(Json, Yaml)`:** Der Record ist flach, Sie wollen den einzeiligen Aufruf oder brauchen YAML.
- **`shape doc = json`:** Der Record enthält Listen oder verschachtelte Records, Sie müssen angeben, *warum* eine Eingabe scheiterte, oder Sie brauchen ein JSON Schema.

<!-- en: 8a2247b95e -->
## Das Problem dahinter

Eine Logzeile in einen Record zu lesen war schon immer möglich:

```onion
record Access(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val rows = Access::parseAll(logText)
```

Wenden Sie das auf tausend Zeilen an, von denen fünf beschädigt sind, erhalten Sie 995 Ergebnisse. Die übrigen fünf sind weg: nicht gezählt, nicht gemeldet und nicht zu unterscheiden von einer Datei, die nie mehr als 995 Zeilen hatte. `Access::parse` liefert für eine davon `null`, genau wie für eine Zeile, die gar kein Eintrag eines Zugriffslogs ist.

<!-- en: f7052a78f6 -->
## Einen Shape deklarieren

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}
```

`shape name = ...` gibt dieser Grenze einen Namen, sodass ein Record beliebig viele davon tragen kann:

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
  shape tabbed = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
  shape doc    = json
}
```

`shape` ist ein kontextabhängiges Schlüsselwort und bleibt als gewöhnlicher Bezeichner verwendbar.

<!-- en: fadba0313c -->
## Lesen

`parse` liefert ein `Outcome`: einen Wert oder **jeden** Grund, warum es keinen gibt.

```onion
val o = Access::common().parse(line)
if o.isOk() { println(o.get().path()) }
else        { println(o.describe()) }
```

Ein Defekt weiß, woher er stammt und was erwartet wurde:

```onion
Access::common().parse("10.0.0.1 GET")
// ip: ... no. The whole line did not match:
//   expected "match of /(\S+) (\w+) (\S+) (\d+)/", found "10.0.0.1 GET"

Access::common().parse("10.0.0.1 GET /x 99999999999")
//   status: expected Int, found 99999999999      <- a broken field, not a non-match
```

Genau diesen Unterschied kann `from re"..."` nicht ausdrücken: Es liefert in beiden Fällen `null`.

<!-- en: 01a9d23661 -->
## Viele Zeilen lesen

```onion
val each = Access::common().eachLine(logText)

val rows    = Outcome::values(each)     // the 995 that read
val defects = Outcome::defects(each)    // the 5 that did not, with line numbers

foreach d: Defect in defects {
  println("line " + d.origin().line() + ": " + d.expected())
}
```

Verwenden Sie stattdessen `lines()`, wenn ein Teilergebnis sinnlos ist: Es gilt alles oder nichts, und die Defekte aller fehlerhaften Zeilen werden gemeinsam gemeldet.

<!-- en: 8c2aa9eb3d -->
## Schreiben

Ein Shape gibt Werte auch aus, und beide Richtungen passen zusammen:

```onion
val s = Access::common()
s.parse(s.print(row)).get() == row     // true
```

Nicht jedes Muster kann ausgeben. `\s+` als Trenner hat keine eindeutige Schreibweise (wie viele Leerzeichen?), daher ist ein solcher Shape nur lesbar und sagt das auch:

```onion
record Pt(x: Int, y: Int) {
  shape loose = re"(-?\d+)\s+(-?\d+)"
}

Pt::loose().canPrint()     // false
```

Das ist eine Frage, die Sie stellen können, und keine Methode, die stillschweigend fehlt.

Manche Shapes können ausgeben und lehnen einen bestimmten Wert trotzdem ab, wenn seine Ausgabe den Hin- und Rückweg brechen würde. `lines()` und `sepBy(separator)` verbinden die Texte der Elemente mit einem Trennzeichen (Zeilenumbruch oder Trenntext), damit sich beim Zurücklesen eine echte Grenze vom Inhalt eines Elements unterscheiden lässt. Enthält der Text eines Elements dieses Trennzeichen bereits, entstünde beim Verbinden stillschweigend ein falsches zusätzliches Element. Statt falsch auszugeben, werfen beide `IllegalArgumentException` und nennen den Index des Elements:

```onion
val intList: Shape[List[Int]] = intShape.sepBy(",")
intList.print(evilInts)   // throws: element at index 1 contains the separator, ...
```

`shape name = config` hat denselben Schutz eine Ebene höher: Eine Zeile `key = value` reicht bis zum Zeilenende, daher lässt sich auch ein Wert, dessen Text einen Zeilenumbruch enthält, nicht darstellen. `print` und `printLossless` werfen eine Exception, die das Feld nennt, statt einen falschen Eintrag einzuschleusen.

<!-- en: a0f46e4061 -->
## Dokumente

Nennen Sie statt eines Musters ein Format, wird ein strukturiertes Dokument gelesen, mit den Namen der Komponenten als Schlüsseln:

```onion
record Person(name: String, age: Int) {
  shape doc = json
}

Person::doc().parse("{\"age\": 30}")
//   name: expected String, found absent
```

Unterstützt werden die Formate `json`, `yaml`, `toml` und `config`. Ein unbekannter Name ist ein Kompilierfehler (E0076).

<!-- en: d1e2b8041e -->
### Listen, verschachtelte Records und fehlende Schlüssel

Ein `json`-, `yaml`- oder `toml`-Shape liest Struktur und nicht nur Skalare. Neben den skalaren Typen dürfen seine Komponenten sein:

- `List[S]` für einen Skalar `S`: ein JSON-Array dieses Skalars
- `R`, ein Record mit eigenem json-, yaml- oder toml-Shape: ein verschachteltes Objekt
- `List[R]` eines solchen Records: ein Array von Objekten
- ein Enum mit `case`, das einen json-Shape deklariert: [eines von mehreren Objekten](#one-of-several)
- ein Enum ohne `case`: der Name einer Konstante
- ein Wert aus `java.time`, `BigDecimal`, `BigInteger`, `UUID` oder `URI`: [siehe unten](#dates-money-and-enums)
- `Map[String, T]` von alledem: ein Objekt mit beliebigen Schlüsseln
- `T?` von all diesen: Der Schlüssel darf fehlen oder `null` sein, und die Komponente ist dann `null`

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

Ein verschachtelter Record wird über seinen **ersten** json-Shape in Deklarationsreihenfolge gelesen, oder über seinen ersten yaml- oder toml-Shape, wenn er keinen json-Shape hat. Der Record darf überall deklariert sein und sich sogar selbst enthalten (`record Node(name: String, kids: List[Node])`).

Fehlschläge sammeln sich weiterhin, und jeder nennt den ganzen Pfad zu seiner Stelle. Ein fehlerhaftes Element verdeckt nie seine Nachbarn:

```onion
Summary::doc().parse("{\"title\": \"t\", \"decisions\": [\"a\", 3], \"actions\": [{\"owner\": \"o\"}, 5]}")
//   decisions[1]: expected String, found 3
//   actions[0].task: expected String, found absent
//   actions[1]: expected object, found 5
```

Ein `yaml`-Shape liest einen Workflow oder eine Compose-Datei genauso, ein `toml`-Shape eine `Cargo.toml`, und ein Defekt nennt die Zeile:

```onion
record Step(name: String?, uses: String?, run: String?) { shape doc = yaml }
record Job(steps: List[Step]) { shape doc = yaml }

val job = Job::doc().parse(Files::readText("job.yaml"))
job.defects().forEach { d -> println(d) }
// <input>:4: steps[1].run: expected String, found 5
```

<!-- en: 65ae96a76b -->
### Datumswerte, Geldbeträge und Enums

Diese Typen brauchen kein eigenes Shape:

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

| Komponente | Im Dokument |
|---|---|
| `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime`, `Instant` | Text nach ISO 8601; in TOML ein eigener Datumstyp |
| `Duration` | `1h30m`, `2d 4h`, `1.5s`, `250ms` oder Text nach ISO 8601 wie `PT1H30M`. Geschrieben wird nach ISO 8601 |
| `BigDecimal`, `BigInteger` | eine Zahl, mit allen Stellen gelesen; auch ein Text, der eine Zahl enthält, wird gelesen |
| ein Enum | der genaue Name der Konstante |
| `UUID`, `URI` | Text |

<!-- en: 5c7ade45af -->
### Vorgabewerte

Der Vorgabewert einer Komponente gilt, wenn ihr Schlüssel in einem `json`-, `yaml`-, `toml`- oder `config`-Dokument fehlt:

```onion
record Service(host: String, port: Int = 8080, note: String? = "none") {
  shape doc = json
}

println(Service::doc().parse("{\"host\": \"a\"}").get())
println(Service::doc().parse("{\"host\": \"a\", \"note\": null}").get())
// Service(host=a, port=8080, note=none)
// Service(host=a, port=8080, note=null)
```

- Ein vorhandener Schlüssel wird wie immer gelesen. Ein falscher Wert ist ein Defekt und wird nicht durch den Vorgabewert ersetzt.
- Ein ausdrückliches `null` bleibt bei einem `T?` erhalten. Bei jeder anderen Komponente ist es ein Defekt.
- Ein Vorgabewert darf eine frühere Komponente lesen: `record Span(from: Int, to: Int = from + 1)`.
- `print` schreibt jede Komponente. `parseLossless` und `printLossless` eines `config`-Shapes fügen für einen verwendeten Vorgabewert keine Zeile hinzu. Ein `config`-Shape kann für eine Komponente mit Vorgabewert kein `null` schreiben und wirft `IllegalArgumentException`.
- Ein Regex-Shape und `derive!` verwenden keine Vorgabewerte.

<!-- en: c64a14effd -->
### Was jedes Format liest

Nur `json`, `yaml` und `toml` lesen Listen, Maps und verschachtelte Records. Ein Regex- oder `config`-Shape liest einen Wert pro Komponente: einen Skalar, ein Datum, ein Enum, ein `BigDecimal`, eine `UUID`:

```onion
import { java.time.Instant }

enum Level { INFO, WARN, ERROR }
record Line(at: Instant, level: Level, text: String) from re"(\S+) (\w+) (.*)"

val line = Line::parse("2026-12-24T10:00:00Z WARN disk is full")
println(line?.level())                                        // WARN
println(Line::parse("2026-12-24T10:00:00Z LOUD disk"))        // null: no such Level
```

Da alle Shapes eines Records dieselben Komponenten lesen, gilt das auch für einen Record, der sie mischt. E0061 nennt die Klausel, die die Komponente nicht lesen kann.

`T?` nimmt ein Regex- oder `config`-Shape ebenso an wie die anderen: Ein fehlender Schlüssel oder eine Fanggruppe, die am Treffer nicht beteiligt war, wird als `null` gelesen und nicht als der Ersatzwert, den eine fehlende nicht nullbare Komponente erhält (`""` bei einem `String`). Auch `derive!(Json, Yaml)` nimmt `T?` an: Ein fehlender Schlüssel oder ein JSON-null wird als `null` gelesen, und eine `null`-Komponente wird als echtes JSON-/YAML-`null` geschrieben, ohne den Schlüssel wegzulassen. In beiden Fällen lässt ein vorhandener Schlüssel mit falschem Typ den ganzen Record scheitern.

<!-- en: c74b8c01ce -->
### Eines von mehreren {#one-of-several}

Ein Enum mit `case` liest ein Objekt, das von einer von mehreren Arten ist. Der Schlüssel `type` sagt, von welcher:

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

| Wert | Text |
|---|---|
| `new Renamed("Plan")` | `{"type":"Renamed","title":"Plan"}` |
| `new Closed()` | `{"type":"Closed"}` |

- Die Klausel steht vor dem ersten `case`.
- Ein unbekannter oder fehlender `type` ist ein Defekt bei `type`, der die Fälle aufzählt.
- Das JSON Schema ist ein `anyOf`, und der TypeScript-Typ ist eine Union.

<!-- en: d62ad7f053 -->
### Ein JSON Schema für strukturierte Ausgabe

Ein json-Shape kann die Dokumente, die er liest, als JSON Schema beschreiben, also in der Form, die der Modus für strukturierte Ausgabe eines LLM erwartet. Der Record ist dann die einzige Beschreibung der Antwort, statt eines Records samt handgeschriebenem Schema, das synchron gehalten werden muss:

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

Jedes Objekt ist geschlossen (`additionalProperties: false`) und verlangt jede nicht nullbare Komponente ohne Vorgabewert; eine nullbare lässt `null` zu. Ganzzahlen werden zu `integer`, `Double`/`Float` zu `number`. Das Schema ist JSON-Text; `Json::parse` macht daraus eine Map, die Sie in einen Anfragerumpf einbetten können.

`hasJsonSchema()` beantwortet, ob ein Shape das kann. Nur ein json-Shape kann es; das `jsonSchema()` jedes anderen wirft eine Exception, statt Dokumente zu beschreiben, die er nicht liest.

`describe(component, text)` versieht eine Komponente mit einer `"description"`, für die Hinweise zu Feldern, die ein handgeschriebenes Schema enthält. Die Qualität strukturierter Ausgabe hängt davon ab, und eine Änderung der Sprache ist dafür nicht nötig:

```onion
val schema = Summary::doc()
  .describe("title", "a one-line summary of the decision")
  .describe("risk", "1 (low) to 5 (high)")
  .jsonSchema()
```

Es liefert einen neuen Shape; Parsen und Ausgeben bleiben unverändert, und Aufrufe lassen sich verketten. Es wirft `UnsupportedOperationException`, wo `jsonSchema()` scheitern würde, und `IllegalArgumentException` bei einem Komponentennamen, den der Shape nicht hat.

<!-- en: 05c294239e -->
## Dateien und URLs

```onion
val one  = file"person.json".read(Person::doc())
val many = file"access.log".eachLine(Access::common())
val api  = http"https://example.com/p".read(Person::doc())
```

Jeder Defekt trägt den Pfad oder die URL, sodass ein Fehlschlag sagt, *welche* Ressource betroffen ist. Auch eine unlesbare Datei ist ein Defekt und keine Exception: Etwas zu lesen, das vielleicht nicht da ist, ist an einer Grenze der Normalfall.

Die Methode heißt `read` und nicht `as`, denn `as` ist das Schlüsselwort für Typumwandlungen.

<!-- en: c690ea02eb -->
## Verlustfreie Shapes: L1 und L2

Jeder Shape, der ausgeben kann, garantiert **L1**, das Gesetz des Hin- und Rückwegs: `parse(print(v)) == Ok(v)`. Das umgekehrte Gesetz **L2**, `print(parse(t)) == t`, gilt im Allgemeinen nicht, und zwar aus gewöhnlichen Gründen: `"007"` ist ein völlig gültiges `Int`, das als `"7"` ausgegeben wird, und zwei Dokumente, die sich nur im Leerraum unterscheiden, werden gleich geparst. Ein Shape, der auch L2 erfüllt, ist **verlustfrei**, und darauf baut das Bearbeiten und Zurückschreiben auf.

`shape name = config` ist der erste verlustfreie Shape: ein kommentiertes `key = value`-Dokument. `parseLossless` liefert den Wert zusammen mit einem `Residue`, also allem, was der Shape nicht verbraucht hat: Kommentare, Leerzeilen, Reihenfolge der Schlüssel, Abstände, unbekannte Schlüssel und die ursprüngliche Schreibweise jedes Werts. `printLossless` setzt beides wieder zusammen:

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

Entscheidend ist das Prädikat `ensures result`: L2 ist kein Kommentar, sondern wird beim Bauen maschinell geprüft, und ein Shape, der es nicht mehr erfüllt, ließe sich nicht mehr kompilieren. Bearbeitet wird über dasselbe Paar: Ändern Sie eine Komponente, wird nur die Stelle ihres Werts neu ausgegeben; eine *unveränderte* Komponente behält ihre ursprüngliche Schreibweise. `007` bleibt also `007`, solange das Programm den Port nicht wirklich ändert.

Verlustfreiheit ist eine Behauptung und kein Normalzustand: `isLossless()` antwortet ehrlich, ein verlustbehafteter Shape lehnt `parseLossless` ab, statt sie mit leerem Rest vorzutäuschen, und einen Rest nimmt nur der Shape an, der ihn erzeugt hat.

Ein `String`-Wert in einer Konfigurationsdatei folgt einer einzigen Regel: Text in doppelten Anführungszeichen gilt wörtlich, bei allem anderen wird Leerraum am Rand entfernt. `print` setzt Anführungszeichen nur, wenn es nötig ist (Leerraum am Rand, `"` am Anfang oder ` #` im Text), daher geht auf einem L1-Hin- und Rückweg nie ein Leerzeichen verloren:

| In der Datei | Gelesen als |
|---|---|
| `name = "Alice"` | `Alice` |
| `name =   Alice  ` | `Alice` |
| `name = "  Alice  "` | `  Alice  ` |
| `name = Alice   # admin` | `Alice` |
| `name = "A #1"  # admin` | `A #1` |
| `name = a#b` | `a#b` |

Leerraum gefolgt von `#` beginnt in jeder Komponente einen Kommentar am Zeilenende. Setzen Sie einen Wert, der ` #` braucht, in Anführungszeichen. Eine Bearbeitung über `printLossless` behält den Kommentar der Zeile.

Innerhalb der Anführungszeichen ist `\"` ein Anführungszeichen und `\\` ein Backslash; jeder andere Backslash bleibt, wie er ist. Ein Wert ohne schließendes `"` oder mit einem bloßen `"` im Inneren ist ein `Defect` in seiner Zeile.

<!-- en: 3c7a3189b5 -->
### Eine Datei durch die Linse bearbeiten

`Lossless` ist eine Linse: `edit` richtet die Änderung auf den Wert, `render` setzt den Text mithilfe des Rests wieder zusammen. Da `file"..."` bytegetreu liest, sind für „einen Schlüssel in der Konfiguration ändern, ohne sie zu zerstören“ nur drei Zeilen nötig, eine Aufgabe, an der jeder improvisierte Konfigurationseditor scheitert. In einem `tool` ist das Zurückschreiben ein deklarierter, geprüfter Effekt:

```onion
val lens = file(path).readLossless(Server::cfg()).get()
val out  = lens.edit { v -> v.copy(port = 9090) }.render()
Files::writeText(path, out)
```

Danach zeigt `diff` genau eine geänderte Zeile. Die Demo (`run/ConfigEditDemo.on`) führt das als Tool aus, sodass `--plan` das Lesen und Schreiben anzeigt, bevor irgendetwas geschieht.

<!-- en: 6023207c41 -->
## Einen Shape beim Bauen prüfen

Ein `static def`, das `Boolean` liefert und `ensures result` angibt, läuft beim Kompilieren. So lässt sich der Hin- und Rückweg maschinell prüfen. Mit Parametern wird stichprobenartig geprüft:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

Ein Prädikat, für dessen Parametertyp sich keine Stichproben erzeugen lassen, ist ein Fehler (E0113) und wird nicht stillschweigend übersprungen: Eine Prüfung, die nicht läuft, darf nicht wie eine bestandene aussehen.

<!-- en: 13975a5aed -->
## Einen eigenen Shape schreiben

Die mitgelieferten Ableitungen (`re""`, `json`, `yaml`, `toml`, `config`) sind absichtlich eine geschlossene Menge, und ihre Gesetze gehören dazu. Für ein Format, das der Compiler nicht kennt (Datensätze fester Breite, binäre Frames, ein eigenes Übertragungsprotokoll), implementieren Sie `onion.Shape[T]` direkt:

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

Die Kombinatoren `eachLine`, `sepBy`, `xmap` und `orElse` gibt es gratis dazu, und Fehlschläge verwenden dasselbe Vokabular `Outcome`/`Defect` wie alle mitgelieferten Shapes.

Den Hin- und Rückweg eines selbst geschriebenen Shapes prüft der Build von sich aus. Er erzeugt Stichproben und verlangt, dass `parse(print(v))` wieder `v` ergibt:

- Ein Wert, der nicht unverändert zurückkommt, ist ein Kompilierfehler (**E0114**), und die Meldung zeigt ihn.
- Überschreiben Sie `printable(v)`, wenn der Shape nur manche Werte ausgeben kann.
- Ein Werttyp ohne mögliche Stichproben ergibt die Warnung W0022, ein Shape mit Ein- oder Ausgabe die Warnung W0023.
- Ein Shape, der nur parst, sagt das mit `canPrint(): false` und wird nicht geprüft.

Ein Prädikat wie `fixedWidthL1` ergänzt einen Wert, den Sie selbst gewählt haben. Ist es falsch, ist das E0113.

<!-- en: 7b40655664 -->
## Wann Sie `Shapes` direkt verwenden

`onion.Shapes` bietet als gewöhnliche API dieselben vier Konstruktionen, die `shape name = ...` ableitet, für einen Shape über einem Typ, den Sie nicht deklariert haben:

- `Shapes::regex`: die Form `re"..."`
- `Shapes::json`: die Form `json`; ihre Überladung mit fünf Argumenten nimmt die erweiterten Komponentenangaben (`List[Int]`, `Nested`, ein `?` am Ende) und je Komponente eine Funktion, die den verschachtelten Shape liefert
- `Shapes::yaml`: die Form `yaml`
- `Shapes::toml`: die Form `toml`
- `Shapes::config`: die Form `config`, verlustfrei (`parseLossless`/`printLossless`) wie `shape name = config`

<!-- en: 357ead54ab -->
## Siehe auch

- [Skripte](scripting.md): Literale mit Schema, `|>`, automatische CLI
- [Sprachspezifikation](../reference/specification.md#records)
- `run/BrokenLogDemo.on`: alles zusammen in einem Programm
