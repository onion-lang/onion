<!-- en: 2b9b93955e -->
# Sprachspezifikation

Diese Seite fasst Syntax und Semantik von Onion zusammen, wie sie der aktuelle Compiler umsetzt. Maßgeblich für die Syntax ist der Parser, `OnionFastParser.on`.

<!-- en: fe2f18f744 -->
## Lexikalische Struktur

<!-- en: aacfefb60c -->
### Schlüsselwörter

```
abstract     and          as           break        case         catch
class        const        continue     def          do           else
enum         extends      extension    false        final        finally
for          foreach      forward      goto         if           import
instance     interface    internal     is           module       new
null         or           override     private      protected    public
record       return       sealed       self         static       super
synchronized this         throw        throws       trait        true
try          type         val          var          volatile     while
yield
```

Ein Schlüsselwort lässt sich als Bezeichner verwenden, wenn es in Backticks steht: `` `class` ``.

Zwei Gruppen brauchen dort keine Backticks, wo sie keine Schlüsselwörter sein können:

- `type`, `record`, `instance` und `forward` sind Namen, sofern keine Deklaration folgt: `val type = 1`, `record Token(type: Kind)`, `foreach record in rows { }`.
- Jedes Schlüsselwort außer `class`, `this`, `super` und `new` ist nach `.`, `?.` oder `::` ein Name, ebenso nach `def` mit einer Signatur: `p.or(q)`, `token.type()`, `Thread::yield()`, `def is(kind: Kind): Boolean`.

`self` ist weiterhin reserviert, aber abgeschafft: Es ergibt den Fehler E0117. Schreiben Sie `this` für die aktuelle Instanz.

<!-- en: aac8b38130 -->
### Bezeichner

- Sie beginnen mit einem Buchstaben oder Unterstrich, gefolgt von Buchstaben, Ziffern und Unterstrichen
- Groß- und Kleinschreibung wird unterschieden

<!-- en: 4149cd9a83 -->
### Literale

**Ganzzahlliterale** (Unterstriche dürfen in jedem Zahlenliteral Ziffern gruppieren):
- Dezimal: `42`, `1_000_000`
- Hexadezimal: `0xFF`, `0xFF_FF`
- Binär: `0b1010`, `0b1010_1010`
- Oktal: `077`

Suffixe wählen den Typ: `B` (Byte), `S` (Short), `L` (Long); Ganzzahlen ohne Suffix sind `Int`.

**Gleitkomma:** `3.14`, `1.23e10`, `1_234.5`. Der Standardtyp ist `Double`; `f`/`F` steht für `Float`, `D` ausdrücklich für `Double`.

**Strings:** `"text"` mit den üblichen Escapes; `"""..."""` für mehrere Zeilen. Die String-Interpolation bettet Ausdrücke mit `#{expr}` ein (darin sind verschachtelte String-Literale erlaubt). `#{expr,8}` füllt den Wert rechtsbündig auf 8 Spalten auf; `#{expr,-8}` richtet ihn links aus. `#{expr:.2f}` formatiert eine Zahl: siehe [Format](stdlib.md#format-module).

**Zeichen:** `'A'`, `'\n'`. **Wahrheitswerte:** `true`, `false`. **Null:** `null`.

**Collection-Literale:** `[1, 2, 3]` erzeugt eine `List`; `["a": 1, "b": 2]` erzeugt eine `Map`, die die Einfügereihenfolge behält; `[:]` ist die leere Map.

**Bereiche:** `a..b` (Ende eingeschlossen) und `a..<b` (Ende ausgeschlossen). `foreach` durchläuft sie, ohne eine Collection anzulegen. Zwei `Int` ergeben einen `onion.Range`; auch Bereiche mit den Grenzen `Long`, `Char` und `LocalDate` lassen sich durchlaufen, und solche mit jedem anderen geordneten Typ beantworten nur `in`: siehe [Bereiche anderer Werte](stdlib.md#ranges-of-other-values).

<!-- en: 81438b58a8 -->
## Typsystem

<!-- en: 40440dd8d8 -->
### Primitive Typen

| Typ | Größe |
|------|------|
| `Byte` / `Short` / `Int` / `Long` | Ganzzahlen mit 8/16/32/64 Bit |
| `Float` / `Double` | IEEE 754 |
| `Char` | 16-Bit-Unicode |
| `Boolean` | `true`/`false` |

Großgeschriebene Namen bezeichnen die primitiven Typen; die Wrapper-Klassen heißen `JByte`, `JInteger`, `JDouble` usw. Wo ein `Object`/`Number` erwartet wird, geschieht das Boxing automatisch.

<!-- en: 698272662e -->
### Referenztypen

- **Klassen- und Interface-Typen**, auch angewandte Generics: `List[String]`, `Box[T]`
- **Array-Typen**: `T[]`, `T?[]` (nullbare Elemente), mehrdimensional `T[][]`
- **Funktionstypen**: `Int -> Int`, `(Int, Int) -> String`
- **Nullbare Typen**: `T?`, siehe unten
- **Null-Typ** (der Typ von `null`) und **Bottom-Typ** (Ausdrücke, die nicht zurückkehren, etwa `return`/`throw`/`break`/`continue`)

<!-- en: 2d97681940 -->
### Nullbare Typen und Null-Sicherheit

`T` kann kein `null` enthalten, `T?` schon. `T → T?` wird implizit erweitert; für `T? → T` müssen Sie den Wert auspacken:

- `x?.member`: sicherer Aufruf, das Ergebnis wird nullbar
- `xs?[i]`, `xs?[1..3]`: sicherer Indexzugriff
- `x ?: default`: Elvis; kann der Ersatzwert nicht null sein, ist auch der Ergebnistyp nicht mehr nullbar
- `x!!`: Zusicherung, dass der Wert nicht null ist (wirft bei null eine `NullPointerException`)
- Smart Casts: `if x != null { ... }` engt unveränderliche lokale Variablen und nie neu zugewiesene Parameter ein; `is`-Prüfungen engen ebenso ein, und `!(cond)` vertauscht den eingeengten Zweig
- Dasselbe gilt für einen Weg, der jedes Mal denselben Wert ergibt, etwa `task.due()`: Record-Komponenten und `val`-Felder, ausgehend von einer unveränderlichen lokalen Variable, von `this` oder einem statischen `val`. `a?.b() != null` engt sowohl `a` als auch `a.b()` ein
- Wird das Literal `null` einem nicht nullbaren Typ zugewiesen, gibt es eine Warnung (W0012)
- `Object` nimmt jeden nullbaren Wert an (es ist der oberste Typ, wie `Any` in Scala)

<!-- en: 2d0155a2ca -->
### Generics

Generics beruhen auf Type Erasure und verwenden die Syntax `[]`: `class Box[T]`, `def first[T](xs: List[T]): T`, `record Pair[A, B](first: A, second: B)`. In Typargumenten sind die Wildcards `?`, `? extends T` und `? super T` erlaubt.

Primitive Typen können Typargumente sein. Intern werden sie geboxt (`Int` -> `Integer`); Onion-Code kann daher generische Java-Interfaces wie `Comparator[Int]` mit primitiven Parametertypen implementieren. Der Compiler erzeugt die nötigen Brückenmethoden zwischen der gelöschten, geboxten Signatur und der primitiven Implementierung.

```onion
class IntComparator conforms Comparator[Int] {
public:
  def compare(a: Int, b: Int): Int {
    return a - b
  }
}

val nums: List[Int] = [5, 1, 3]
Collections::sort(nums, new IntComparator())
```

Die Nullbarkeit von Typparametern folgt Kotlin:

- Ein bloßes `[T]` nimmt nullbare Typargumente an (`Box[String?]`); auf Member eines Werts vom Typ `T` können Sie im generischen Rumpf nicht direkt zugreifen (E0057), bis er mit `?.`, `?:`, `!!` oder einer Null-Prüfung eingeengt ist
- `[T extends B]` beschränkt `T` auf nicht nullbare Typen und erlaubt den direkten Zugriff; `[T extends B?]` lässt mit der Schranke `B` wieder nullbare Typen zu
- Typvariablen aus Java-Klassen sind *Plattformtypen*: in beide Richtungen großzügig

<!-- en: 0faf91adc8 -->
### Typumwandlungen

Erweiternde Umwandlungen (`Byte → Short → Int → Long → Float → Double`, `Char → Int`) geschehen automatisch. Verengende brauchen `as`:

```onion
val i: Int = (3.14 as Int)
```

`as` ist auch der Referenz-Cast: `(obj as JButton).getText()`. `expr is Type` prüft den Typ zur Laufzeit.

<!-- en: bd0612b2e9 -->
## Deklarationen

<!-- en: f56d9f4804 -->
### Variablen

```onion
val name: Type = expr     // immutable
var name: Type = expr     // mutable
val inferred = expr       // local type inference
val (a, b) = recordValue  // destructuring (records / Map.Entry / a List or array by index)
```

<!-- en: 057c4286e1 -->
### Funktionen

```onion
def name(param: Type, opt: Type = default): ReturnType { body }
def name(param: Type): ReturnType = expression      // expression body
def vararg(parts: String...): String { ... }        // varargs
def generic[T](x: T): T { ... }                     // method type params
```

Beim Aufruf dürfen Argumente benannt werden (`f(b = 2, a = 1)`); ausgelassene Parameter erhalten ihren Standardwert. Methoden, Konstruktoren und Records unterstützen alle benannte Argumente und Standardwerte. Argumente werden in der Reihenfolge ausgewertet, in der sie dastehen.

<!-- en: 1b62c73e46 -->
### Klassen

```onion
class Name [TypeParams] [(primary params)] [extends Super[(args)]] [conforms I1, I2] {
  sections
}
```

**Primäre Konstruktoren:** `val`/`var`-Parameter deklarieren öffentliche Felder (final oder veränderlich), die automatisch zugewiesen werden, oder Felder mit dem davor geschriebenen Zugriff (`private val key: String`). Einfache Parameter gibt es nur im Konstruktor: `extends Super(args)` und die Initialisierer der Instanzfelder lesen sie, Methoden nicht (E0002). Der Klassenrumpf ist optional.

```onion
class Point(val x: Int, val y: Int)
class Dog(name: String, val breed: String) extends Animal(name)
```

**Sekundäre Konstruktoren** werden mit `def this` deklariert und delegieren mit `: this(...)` an einen anderen Konstruktor der Klasse. Hat eine Klasse einen primären Konstruktor (eine Parameterliste, Argumente bei `extends` oder beides), muss jeder sekundäre an ihn delegieren (E0087), außer einem einzigen `def this { ... }` ohne Parameter, das bei jeder Erzeugung nach den Initialisierern der Felder läuft; nur der primäre ruft den Konstruktor der Oberklasse auf und speichert die Felder der `val`/`var`-Parameter. Eine Klasse ohne primären Konstruktor darf `def this`-Konstruktoren deklarieren, die implizit den argumentlosen Konstruktor der Oberklasse aufrufen.

```onion
def this(params) : this(args) { body }   // delegate to a sibling constructor
def this(params) { body }                // only in a class with no primary
def this(params) throws E1, E2 { body }  // `throws` as on a method, after any `: this(args)`
```

Member sind standardmäßig privat; die Abschnitte `public:` / `protected:` / `private:` legen den Zugriff fest. Für einen `internal`-Member gilt der Abschnitt nicht: Er ist nur in seinem Modul sichtbar und auf der JVM paketprivat, ebenso wie ein `internal`-Typ. Auch ein Java-Member oder eine Java-Klasse ohne Zugriffsmodifikator lässt sich nur aus dem Modul verwenden, das so heißt wie ihr Paket. `static def` deklariert statische Methoden, `static val` Konstanten. Feldinitialisierer laufen in der Reihenfolge der Deklaration, nachdem der primäre Konstruktor seine Parameter gespeichert hat, und nur in ihm. In den Argumenten von `: this(...)` oder `extends B(...)` dürfen weder `this` noch ein Feld gelesen werden (E0090); eine Delegation im Kreis wird abgelehnt (E0088); Records und Enums können keinen weiteren Konstruktor deklarieren (E0089). Ein Record darf ein einziges `def this { ... }` ohne Parameter und ohne `return` deklarieren: Es läuft im kanonischen Konstruktor auf den Komponenten, bevor sie gespeichert werden.

<!-- en: 4afc9a3101 -->
### Interfaces

```onion
interface Greeter {
  def name(): String                                  // abstract
  def greet(): String { return "Hello, " + this.name() }  // default method
  def shout(): String = "HEY " + this.name()          // expression body
  static def polite(name: String): String = "Dear " + name  // Greeter::polite("Ann")
}
```

Methoden mit Rumpf werden zu Default-Methoden der JVM. `sealed interface` beschränkt Implementierungen auf die Übersetzungseinheit und schaltet in `match` die Prüfung auf Vollständigkeit ein. Die Klassendatei führt die Untertypen auf, wie bei Java. Deshalb wird auch ein `match` in einem anderen Modul geprüft, und eine Klasse oder ein Lambda dort kann das Interface nicht implementieren (E0018).

<!-- en: 61a9ad3897 -->
### Annotationstypen

```onion
annotation Route(path: String, method: String = "GET") on METHOD, TYPE retention RUNTIME
```

Das deklariert einen Annotationstyp für Java-Code und Reflection.

- Eine Komponente ist ein primitiver Typ, `String`, `Class`, ein Enum, eine andere Annotation oder ein eindimensionales Array davon.
- Ein Standardwert ist ein Literal oder, bei einem Array, eine Liste von Literalen.
- `on` zählt Namen aus `java.lang.annotation.ElementType` auf. Lassen Sie es weg, um jede Deklaration zu erlauben.
- `retention` ist `SOURCE`, `CLASS` oder `RUNTIME` (der Standard).

Alles andere ist E0120. Onion-Code kann eine solche Annotation noch nicht an eigene Deklarationen schreiben.

<!-- en: df3af3af3e -->
### Verschachtelte Typen

Der Rumpf einer Klasse, eines Records oder eines Enums darf in jedem Zugriffsabschnitt `class`-, `record`-, `interface`- und `enum`-Typen deklarieren. Der Rumpf eines Interfaces oder Traits darf das auch; seine verschachtelten Typen sind öffentlich:

```onion
class Parser {
public:
  record Result(n: Int)
  static def run(): Result = new Result(1)
}
val r: Parser.Result = Parser::run()
```

Ein verschachtelter Typ ist statisch: Er hält keine Instanz des umgebenden Typs und sieht dessen Typparameter nicht. Innerhalb des umgebenden Typs (und der darin verschachtelten Typen) wird sein einfacher Name zuerst aufgelöst, außerhalb heißt er `Host.Name`. Er wird zur Member-Klasse `Host$Name`. Ein verschachtelter Typ in einem `private:`-Abschnitt oder vor dem ersten Abschnitt lässt sich nur innerhalb des äußersten umgebenden Typs nennen (E0015). Die Fälle eines verschachtelten `case`-Enums liegen im selben umgebenden Typ wie das Enum.

<!-- en: 646182625b -->
### Records

```onion
record Point(x: Int, y: Int)
record Pair[A, B](first: A, second: B) conforms SomeInterface
```

Komponenten werden zu privaten finalen Feldern mit öffentlichen Zugriffs*methoden* (`p.x()`); `equals`/`hashCode`/`toString`/`copy` werden erzeugt. `copy` kann vollständige Kopien sowie Teilkopien nach Position oder Name anlegen (`p.copy(y = 9)`). Records lassen sich in `val (a, b) = p` und in `match`-Mustern zerlegen.

Ein Record kann auch einen Rumpf `{ ... }` mit Methoden haben, wie eine Klasse oder ein Enum: Instanzmethoden, statische Fabrikmethoden, private Hilfsmethoden und Operatormethoden. Ein Member vor dem ersten Zugriffsabschnitt ist privat, wie in einer Klasse. Die Methoden sehen die erzeugten Zugriffsmethoden der Komponenten:

```onion
record Fraction(num: Int, den: Int) {
public:
  static def of(n: Int, d: Int): Fraction { ... }
  def plus(o: Fraction): Fraction =            // backs the `+` operator
    Fraction::of(num() * o.den() + o.num() * den(), den() * o.den())
}
```

Der Rumpf darf auch Felder deklarieren. Ein `static val` ist eine Konstante des Record-Typs (`Fraction::ZERO`). Ein Instanzfeld wird initialisiert, nachdem die Komponenten gespeichert sind, und zwar bei jeder Erzeugung, auch durch `copy`. Es ist keine Komponente: `equals`, `hashCode`, `toString`, `copy` und Muster ignorieren es, und ein Feld mit dem Namen einer Komponente ist E0009.

<!-- en: 6a7068fd9d -->
#### Records mit Muster (`from re"..."`)

Ein Record erhält einen typisierten Parser, wenn direkt nach der Komponentenliste (vor den Obertypen bei `conforms`) ein Regex-Literal steht. `from` ist ein weiches Schlüsselwort: Es wird nur erkannt, wenn unmittelbar ein Regex-Literal folgt, und bleibt sonst ein gewöhnlicher Bezeichner:

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"
```

Zwei statische Methoden werden erzeugt:

- `Access::parse(s: String): Access?`: VERANKERTER Vergleich mit dem ganzen String. Jede Fanggruppe wird in den deklarierten Typ ihrer Komponente umgewandelt; bei Erfolg kommt der Record zurück. Passt der Text nicht **oder** scheitert eine Umwandlung (etwa bei einem nicht numerischen `status`), ist das Ergebnis `null`, was gut mit Smart Casts und dem Elvis-Operator zusammenspielt.
- `Access::parseAll(text: String): List[Access]`: zerlegt `text` in Zeilen, parst jede, lässt die `null`-Werte weg und liefert die Treffer.

Erlaubte Komponententypen sind die Skalare `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, ein Enum, ein Wert aus `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI` und `T?` von jedem davon. Es muss so viele Fanggruppen wie Komponenten geben, und der Regex muss gültig sein. Beides wird beim Kompilieren geprüft (eine falsche Anzahl ist **E0060**, ein fehlerhafter Regex **E0059**); ein nicht unterstützter Komponententyp ist **E0061**.

<!-- en: ec0302bea4 -->
#### `shape`: eine benannte Grenze für einen Record

Eine Klausel `shape name = re"..."` im geschweiften Rumpf eines Records erzeugt eine statische Methode, die ein `Shape[R]` liefert: eine Entsprechung zwischen Text und Record, die selbst ein Wert ist und in beide Richtungen gehen kann. `shape` ist ein weiches Schlüsselwort, das nur an dieser Stelle erkannt wird, und bleibt sonst ein gewöhnlicher Bezeichner.

```onion
record Access(time: String, method: String, path: String, status: Int) {
  shape v1 = re"(\S+) (\w+) (\S+) (\d+)"
  shape v2 = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
}

val rows = Access::v1().eachLine(logText)
```

Ein Shape kann statt einer Zeile auch ein strukturiertes Dokument lesen, wenn Sie statt eines Musters ein Format nennen:

```onion
record Person(name: String, age: Int) {
  shape doc = json
  shape cfg = yaml
}
```

Hier sind die Komponentennamen die Schlüssel des Dokuments. Ein fehlender Schlüssel und ein Wert vom falschen Typ sind Defekte, und ein fehlerhaftes Dokument meldet die Zeile, an der es scheiterte. Ein unbekannter Formatname ist **E0076**.

Bei einem `json`-, `yaml`- oder `toml`-Shape sind mehr als Skalare erlaubt: ein Enum; ein Wert aus `java.time`, `BigDecimal`, `BigInteger`, `UUID` oder `URI`; ein Record oder `case`-Enum, der selbst ein solches Shape deklariert (gelesen über sein erstes json-Shape, sonst über sein erstes yaml- oder toml-Shape); `List[T]` und `Map[String, T]` davon; und `T?` von alledem, was heißt, dass der Schlüssel fehlen oder `null` sein darf. Ein fehlender Schlüssel nimmt den Standardwert der Komponente an, falls es einen gibt, auch bei `config`. Ein Defekt innerhalb einer Struktur trägt seinen Pfad (`actions[2].owner`), und `jsonSchema()` beschreibt die Dokumente, die ein `json`-Shape liest, als JSON Schema. Ein `config`- oder Regex-Shape kennt keine Listen, Maps oder verschachtelten Records (**E0061**, mit dem Namen der Klausel).

Ein Record kann **mehrere** Shapes in beliebigen Formaten haben. Bei einem Regex-Shape werden Komponententypen, Gruppenzahl (**E0060**) und Regex (**E0059**) wie bei `from` geprüft.

Was ein Shape bietet und `from` nicht:

- **Ein Fehlschlag ist ein Wert mit Position.** `parse` liefert `Outcome[R]`, und jeder Defekt sagt, woher er kommt. Passt der ganze Text nicht, ist der `path` des Defekts leer. Das `parse` von `from` liefert bei jedem Fehlschlag `null`.
- **Alle falschen Felder auf einmal.** Wird `"abc,def"` als zwei `Int`s gelesen, werden zwei Defekte gemeldet.
- **Keine verlorenen Zeilen.** `eachLine` liefert ein `Outcome` je Zeile. `Outcome::values` gibt die gelesenen Zeilen, `Outcome::defects` die gescheiterten mit ihrer Nummer. `parseAll` lässt solche Zeilen weg.
- **Es sagt, ob es ausgeben kann.** `canPrint()` ist `false`, wenn das Muster keine eindeutige Schreibweise hat, etwa bei einem Trenner `\s+`.

Das Shape wird bei jedem Aufruf neu gebaut; binden Sie es an ein `val`, wenn Sie viele Eingaben lesen. `onion.Shapes::regex` ist dieselbe Konstruktion als gewöhnliche API, für ein Shape über einen Typ, den Sie nicht selbst deklariert haben.

<!-- en: be44eff58f -->
#### `derive!`: abgeleitete Serialisierung für Records

`derive!(Format, ...)` nach der Komponentenliste eines Records lässt den Compiler die Serialisierungsmethoden schreiben. Es steht nach einer Klausel `from re"..."` und vor `conforms`.

```onion
record User(name: String, age: Int) derive!(Json)
record Config(host: String, port: Int, debug: Boolean) derive!(Json, Yaml)
record Point(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json, Yaml)
  conforms Printable
```

Unterstützte Marker sind **`Json`** und **`Yaml`**; ein unbekannter Marker ist **E0063**. Für jeden Marker erzeugt der Compiler zwei statische Methoden am Record:

| Marker | Erzeugte Methode | Erzeugte Methode |
|--------|-------------------|-------------------|
| `Json` | `R::fromJson(s: String): R?` | `R::toJson(v: R): String` |
| `Yaml` | `R::fromYaml(s: String): R?` | `R::toYaml(v: R): String` |

Die abgeleiteten Methoden sind statisch. Ein Aufruf am Wert, `v.toJson()`, führt `R::toJson(v)` aus; dasselbe gilt für `toYaml` und `toMap`. Eine Methode, eine Komponente oder eine Erweiterung dieses Namens hat Vorrang. In `record P(toJson: Int, n: Int) derive!(Json)` ist `p.toJson()` die Zugriffsmethode der Komponente und `P::toJson(p)` die Serialisierung.

`Json` liefert außerdem `R::fromJsonList(s: String): List[R]` und `Yaml` liefert `R::fromYamlList(s: String): List[R]`. Beide lesen eine Liste auf oberster Ebene. Ein Element, das nicht passt, wird übersprungen. Fehlerhafter Text oder eine oberste Ebene, die keine Liste ist, ergibt eine leere Liste.

- `fromJson` und `fromYaml` liefern `null`, wenn sich der Text nicht parsen oder ein Wert nicht umwandeln lässt. Sie werfen nie eine Ausnahme.
- Bei einer Komponente, die NaN oder unendlich ist, wirft `toYaml` eine `IllegalArgumentException`, weil YAML sie nicht zurücklesen kann. `toJson` schreibt dort `null`, und `fromJson` liefert für das Ergebnis `null`.
- Bei endlichen Werten ergibt Hin und Zurück denselben Wert: `fromJson(toJson(v)) == v`.

Erlaubte Komponententypen sind die Skalare `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, ein Enum, ein Wert aus `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI` und `T?` von jedem davon. Ein Datum oder ein Enum wird als String geschrieben, ein `BigDecimal` als Zahl mit allen Ziffern. Eine Komponente mit einem anderen Typ ist **E0062**. `derive!` darf neben `from re"..."` am selben Record stehen; beide sind voneinander unabhängig.

<!-- en: 2869c2b6ee -->
#### Vertragsprädikate: Prüfung der Spezifikation beim Kompilieren

Ein `static def`, das `Boolean` liefert und `ensures result` angibt, ist ein **Vertragsprädikat**. Der Compiler führt es beim Bauen aus (nach der Typprüfung, mit `--contracts check`, dem Standard). Ein gescheitertes Prädikat ist ein **Kompilierfehler**, kein Laufzeitfehler. Auf oberster Ebene ist dasselbe Prädikat ein einfaches `def`.

```onion
record Pt(x: Int, y: Int) from re"(-?\d+),(-?\d+)" {
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::parse(Pt::format(p)) == p
  static def parsesThreeFour(): Boolean
    ensures result
    = Pt::parse("3,4") == new Pt(3, 4)
}
```

**Ohne Parameter**: eine konkrete Behauptung. Der Compiler wertet sie aus und verlangt `true`. Ist sie `false` oder wirft sie eine Ausnahme, scheitert das Kompilieren mit **E0113**.

**Mit Parametern**: eine Eigenschaft. Der Compiler erzeugt für jeden Parameter Stichproben (Grenzwerte, negative Werte und Zufallswerte) und führt das Prädikat damit aus. Widerlegt eine Stichprobe das Prädikat, scheitert das Kompilieren mit **E0113**; der Bericht nennt das Gegenbeispiel und die Werte für `--contract-seed` / `--contract-samples`, die es reproduzieren. Parameter dürfen die von `derive!` unterstützten skalaren Typen haben (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`) oder den Record-Typ selbst. Ein Parametertyp, für den es keine Stichproben gibt, ist ebenfalls E0113 und wird nie stillschweigend übersprungen.

Nur `ensures result` selbst kennzeichnet ein Prädikat. Eine `Boolean`-Funktion mit einer anderen Nachbedingung wie `ensures result == (x > 0)` beschreibt die Funktion und wird nicht ausgeführt.

Ein Blockrumpf endet mit `return`; ein Ausdrucksrumpf verwendet `= expr`:

```onion
record R(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json) {
public:
  static def textRoundtrip(r: R): Boolean
    ensures result
    = R::parse(R::format(r)) == r
  static def jsonRoundtrip(r: R): Boolean
    ensures result
    = R::fromJson(R::toJson(r)) == r
}
```

Die Eigenschaft wird bei jedem Kompilieren geprüft. Eine Änderung am Muster, nach der Hin und Zurück nicht mehr aufgeht, lässt den Build scheitern.

<!-- en: 2eca2ac649 -->
### Enums

```onion
enum Color { RED, GREEN, BLUE }

enum Planet(mass: Double) {
  MERCURY(3.3e23),
  EARTH(5.97e24)
public:
  def heavierThan(other: Planet): Boolean = this.mass() > other.mass()
}
```

Enums werden zu JVM-Enums: `name()`, `ordinal()`, `values()` und `valueOf(String)` funktionieren. Parameter im Stil eines Records werden zu finalen Feldern mit Zugriffsmethoden. Member nach der Konstantenliste deklarieren Methoden und Felder; solche vor dem ersten Zugriffsabschnitt sind privat. Ein `static val` wird nach den Konstanten initialisiert, und eines vom Typ des Enums selbst (`static val first: Color = Color::RED`) ist keine Konstante: `values()` und `match` lassen es aus. Ein Parameter darf einen Standardwert haben (`enum Level(code: Int, tag: String = "")`); lässt eine Konstante das Argument weg, erhält sie ihn (`LOW(1)`), wie bei einem Record. Argumente dürfen wie in `new R(...)` benannt sein: `HIGH(9, tag = "!")`. Fehlt `case _`, prüft `match` über ein Enum die Vollständigkeit.

<!-- en: 58a5e1f5c5 -->
#### Algebraische Datentypen (Fälle mit `case`)

Mit dem Schlüsselwort `case` deklariert jeder Fall seine eigenen Felder. Das `enum` wird dadurch zu einer Summe von Produkten (einem ADT im Stil von Scala 3) statt zu einem gleichförmigen `java.lang.Enum`:

```onion
enum Shape {
  case Circle(radius: Double)
  case Square(side: Double)
  case Origin
public:
  def area(): Double = this match {
    case c: Circle => c.radius() * c.radius() * 3.14
    case s: Square => s.side() * s.side()
    case o: Origin => 0.0
  }
}
```

Ein `case`-Enum wird in ein `sealed interface` mit einem `record` je Fall übersetzt (die Methoden im Enum-Rumpf werden zu Default-Methoden des Interfaces); Vollständigkeitsprüfung (`E0042`) und `match`-Muster gelten also. Fälle mit Daten haben typisierte Felder mit Zugriffsmethoden; ein einzelner Fall (`case Origin`) ist ein Record ohne Felder, erzeugt mit `new Origin()`. `Shape.Circle` bezeichnet denselben Record wie `Circle`. Ein solches Enum ist eine versiegelte Hierarchie und kein `java.lang.Enum`, hat also kein `values()`/`valueOf()`/`ordinal()`. Gemeinsame Enum-Parameter zusammen mit `case`-Fällen sind ein Kompilierfehler (E0098), ebenso ein Feld oder ein `def this` im Rumpf (E0121).

Vor seinem ersten Fall darf ein solches Enum ein JSON-Shape deklarieren. Der Schlüssel `type` enthält den Namen des Falls, und die Felder des Falls stehen daneben:

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Closed
}

Event::doc().print(new Renamed("Plan"))      // {"type":"Renamed","title":"Plan"}
Event::doc().parse("{\"type\":\"Closed\"}")    // Ok(value=Closed())
```

- Für jeden Fall gelten die Regeln eines Records mit `json`-Shape, und er erhält dieses Shape ebenfalls.
- Das `json`-Shape eines Records darf das Enum, eine Liste davon oder `Event?` enthalten.
- Ein Record, der sich außerhalb des Rumpfs anschließt (`conforms Event`), gehört nicht zum Shape: `printable` ist für ihn `false`, und `print` wirft eine Ausnahme.
- Andere Formate, generische Enums, Enums ohne Fälle und ein Feld namens `type` sind **E0122**.

<!-- en: 0506654ac7 -->
### Erweiterungen

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}
```

Ein Block darf nach dem Schlüsselwort Typparameter deklarieren; sie gelten für den Empfängertyp und jede Methode und werden beim Aufruf aus dem Empfänger hergeleitet:

```onion
extension[T extends Comparable[T]] List[T] {
  def biggest(): T { ... }
}
```

Gemeinsam kompilierte Dateien sehen die Erweiterungen der jeweils anderen. Die einer kompilierten Bibliothek erreichen eine Datei, die deren Modul mit einem Wildcard importiert oder zum selben Modul gehört:

```onion
import { geo.text.* }        // every extension of module geo.text
println("a".shout())
```

- `import { geo.text.Point }` bringt nur die Klasse.
- Dateien ohne Modul sehen die Erweiterungen von Klassendateien ohne Modul. Die Tests eines Projekts sehen also die aus seinem `src/`.
- Ihre eigene Erweiterung ersetzt die einer Bibliothek mit demselben Empfänger und denselben Parametern.
- Haben zwei Bibliotheken dieselbe Erweiterung, ist der Aufruf mehrdeutig (E0006).

<!-- en: 36a46c4ddb -->
### Syntaxdefinitionen

`syntax(name)` auf oberster Ebene einer Datei definiert ein Makro. Sein Muster gibt jedem Teil einen syntaktischen Typ, und jede Verwendung wird dagegen geprüft, bevor sie expandiert wird. Die Regeln stehen unter [Makros](../guide/macros.md).

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = { ... }
```

- Eine andere Datei holt es mit `import syntax { timing.seconds }` oder `import syntax { timing.* }`, nach ihrem `import { ... }`. Eine Verwendung in der definierenden Datei oder ohne den Import ist E0124.
- Eine Verwendung, die nicht zum Muster passt, ist E0123, oder E0127 mit der eigenen Meldung der Definition.
- `import syntax` findet ein Modul unter den kompilierten Dateien, neben der importierenden Datei oder im Klassenpfad.
- Eine Vorlage der Form `x match { case k: Literal[Int] if k.value < 0 => ...; case _ => ... }` wählt ihren Zweig beim Kompilieren. `x.text` ist der Quelltext eines Arguments.
- Eine Definition, die nicht funktionieren kann, ist E0126. Ein falscher oder mehrdeutiger Import ist E0125.

<!-- en: 37387f7b6e -->
### Typaliase

```onion
type Names = List[String]
type Table[K, V] = Map[K, List[V]]
```

Aliase funktionieren auch nach dem Kompilieren. `import { geo.* }` bringt die des Moduls `geo`, `import { geo.Names }` oder `import { geo.Names as N }` bringt einen einzelnen.

<!-- en: 4d1da67d22 -->
### Funktionen und Werte einer Bibliothek auf oberster Ebene

`import { geo.* }` bringt auch die Funktionen und Werte, die im Modul `geo` auf oberster Ebene stehen. Eine Datei desselben Moduls braucht keinen Import. Namen dieser Datei, statische Importe und die mit ihr kompilierten Dateien gehen denen einer Bibliothek vor. Ein `internal def` ist nur in seinem Modul sichtbar.

<!-- en: afb7f8ab93 -->
### Delegation

```onion
class MyClass conforms Interface {
  forward val member: Interface
  ...
}
```

`forward` delegiert die Methoden des Interfaces automatisch an den Member.

<!-- en: 8e2e58b817 -->
## Anweisungen und Ausdrücke

Kontrollstrukturen sind Ausdrücke: Ein Block hat den Wert seines letzten Ausdrucks, `if`/`match`/`try` liefern Werte, Schleifen ergeben `void`, und `return`/`throw`/`break`/`continue` haben den Bottom-Typ.

<!-- en: c2177e8939 -->
### Bedingungen

```onion
if cond { ... } else if cond2 { ... } else { ... }
val label = if ok { "yes" } else { "no" }
```

In einer geklammerten Bedingung ist eine Zuweisung erlaubt: `while (line = reader.readLine()) != null { ... }`.

<!-- en: 7dd6f0297f -->
### Schleifen

```onion
while cond { ... }
do { ... } while cond                  // body-first
for var i = 0; i < n; i += 1 { ... }
foreach x in collection { ... }        // type inferred from the collection
foreach x: Type in collection { ... }
foreach i: Int in 0..<n { ... }
foreach (k, v) in map { ... }
break / continue
```

<!-- en: cad1b9dcf4 -->
### Match (Mustervergleich)

```onion
expr match {
case 1 | 2 => ...                    // value cases (any expressions)
case Color::RED => ...               // enum constants (exhaustiveness-checked)
case s: String => ...                // type pattern, binds s narrowed
case Circle(r) if r > 9 => ...       // record destructuring + guard
case Rect(w, _) => ...               // _ ignores a component
case re"(\w+)@(\w+)" (u, h) => ...   // regex pattern: binds capture groups
case other => ...                    // a small-letter name binds the value
case _ => ...                        // anything else
}
```

- `match` folgt auf den Wert: `value match { ... }`. Es bindet schwächer als jeder Operator; `a + b match { ... }` vergleicht also `a + b`.
- `|` trennt Alternativen. Eine Alternative kann keinen Namen binden (E0100). Ein Guard gilt für alle. Setzen Sie einen Wert, der selbst `|` verwendet, in Klammern: `case (A | B) =>`.
- Ein Name mit kleinem Anfangsbuchstaben bindet den Wert. Ein großgeschriebener Name oder einer in Backticks (`` case `limit` => ``) wird mit ihm verglichen. In einem match über ein Enum ist der Name einer Konstante immer die Konstante.
- Der Rumpf eines Falls reicht bis zum nächsten `case`; es wird nicht in den nächsten Fall weitergelaufen.
- `match` ist nur an dieser Stelle ein Schlüsselwort; eine Methode oder Variable darf also `match` heißen.

Bei einem match über `sealed` Interfaces und Enums wird ohne `case _` die Vollständigkeit geprüft (E0042); ein vollständiges match kann als Ausdruck dienen.

Regex-Muster vergleichen einen `String` mit einem **verankerten** Regex-Literal (der ganze String muss passen) und binden die Fanggruppen als lokale `String`-Variablen; Guards dürfen sie verwenden. Da das Muster ein Literal ist, wird es beim Kompilieren geprüft: Ein fehlerhafter Regex ist E0059, eine abweichende Zahl von Fanggruppen und Namen ist E0060.

<!-- en: f67298ebfe -->
### Ausnahmen

```onion
try { ... }
catch e: IllegalArgumentException | IllegalStateException { ... }  // multi-catch
catch e: Exception { ... }
finally { ... }

try (val r = open(); val w = openOther()) { ... }   // try-with-resources
throw new IllegalStateException("message")
```

Ressourcen werden automatisch in umgekehrter Reihenfolge ihrer Deklaration geschlossen.

<!-- en: 0296fc406f -->
### Lambdas und Funktionswerte

```onion
val f: Int -> Int = x -> x * 2          // bare param, expression body
val g = (a: Int, b: Int) -> a + b
list.map { x -> x * 2 }                 // trailing lambda
Future::async { compute() }             // no parameters: no arrow needed
val r: Runnable = () -> println("hi")   // SAM conversion
```

<!-- en: 283770eb67 -->
### do-Notation

```onion
do[Option] { a <- getA(); b <- getB(); yield a + b }
do[Future] { x <- fetch(); yield x.size() }
do[List]   { x <- [1, 2]; y <- ["a", "b"]; yield x + y }   // comprehension
```

`x <- e; rest` wird in `e.bind((x) -> rest)` übersetzt; eine Bindung direkt vor dem abschließenden `yield e2` wird zu `e.map((x) -> e2)`. Jeder Typ mit `bind`/`map` (als Instanz- oder Erweiterungsmethoden) eignet sich: `Option`, `Result`, `Future`, `List` (Comprehension) und eigene Typen. Das geht auch auf der obersten Ebene eines Skripts.

<!-- en: 6ba7d2ba8f -->
### Literale mit Präfix

```onion
val p    = re"\d+-\d+"                        // compiled Pattern (RAW: no \\ escaping)
val text = file"notes.txt".text()             // FileResource: text/lines/csv/csvRows/json/yaml/toml/xml/write/append
val rows = file"data.csv".csvRows()           // List of Map (header -> value), RFC 4180
val body = http"https://api.example.com".get() // HttpResource: get/getJson/post/postJson/put/delete
```

`prefix"raw"` bedeutet den Aufruf `prefix("raw")`, und zwar für **jeden Bezeichner**. `re`, `file`, `http` und `duration` sind Funktionen aus `onion.Resources`, das standardmäßig importiert ist. Definieren Sie eine Funktion, und Sie haben ein eigenes Präfix: `sql"SELECT ..."` ruft `sql("SELECT ...")` auf. Für einen Wert, der kein Literal ist, rufen Sie die Funktion auf: `file(path)`.

- Der Inhalt ist roh: Ein Backslash steht für sich selbst. `\"` ist ein Anführungszeichen und behält seinen Backslash.
- Zwischen Präfix und Anführungszeichen darf kein Leerzeichen stehen.
- Ein Schlüsselwort ist nie ein Präfix: `return"x"` bedeutet `return "x"`.
- Ein nicht definiertes Präfix ergibt den üblichen Fehler, dass die Methode nicht gefunden wurde.

<!-- en: 398cc22331 -->
#### Eine Ressource über ein Shape lesen

`file"…"` hat feste Lesemethoden: `text`, `lines`, `json`, `yaml`, `toml`, `xml`, `csv` und `csvRows`. `http"…"` hat `get`, `getJson`, `post`, `postJson`, `put` und `delete`. Um eine Ressource als eigenen Typ zu lesen, übergeben Sie `read` ein Shape:

```onion
record Pt(x: Int, y: Int) {
  shape doc = json
  shape line = re"(-?\d+),(-?\d+)"
}

val one  = file"point.json".read(Pt::doc())        // Outcome[Pt]
val many = file"points.txt".eachLine(Pt::line())   // List[Outcome[Pt]]
val api  = http"https://example.com/p".read(Pt::doc())
```

Jeder Defekt nennt die Datei oder URL. Auch eine unlesbare Datei oder eine gescheiterte Anfrage ist ein Defekt, keine Ausnahme.

<!-- en: 7887b6d6d7 -->
### Pipeline-Operator

```onion
5 |> double               // double(5)
5 |> add(3)               // add(5, 3) — first-argument injection
xs.map { x -> x * 2 }
  |> println              // a newline before |> continues the pipeline
```

`e |> f(args...)` setzt `e` als erstes Argument ein; rechts darf ein bloßer Funktionsname, ein unqualifizierter Aufruf oder ein Methoden- bzw. statischer Aufruf stehen. Der Vorrang liegt zwischen Zuweisung und `||`.

<!-- en: 7854909652 -->
### Operatoren

Vorrang (höchster zuerst):

1. Member-Zugriff / statischer Zugriff / Index: `.` `?.` `::` `[]` `?[]`
2. Postfix: `++` `--` `!!` / Cast `as`
3. Unär: `!` `-` `+` `~`
4. Multiplikativ: `*` `/` `%`
5. Additiv: `+` `-`
6. Verschiebung: `<<` `>>` `>>>` (`<<` hängt bei Collections an)
7. Bereich: `..` `..<`
8. Vergleich: `<` `>` `<=` `>=` `is` `in` `!in`
9. Gleichheit: `==` `!=` (Wert), `===` `!==` (Referenz)
10. Bitweises UND: `&`
11. Bitweises XOR: `^`
12. Bitweises ODER: `|`
13. Logisches UND: `&&`
14. Logisches ODER / Elvis: `||` `?:` (gleiche Stufe, von links nach rechts)
15. Zuweisung: `=` und zusammengesetzt `+=` `-=` `*=` `/=` `%=` `&=` `|=` `^=` `<<=` `>>=` `>>>=`

Jede Zeile bindet stärker als die darunter: `6 | 1 & 2` ist `6 | (1 & 2)`, nicht `(6 | 1) & 2`, und `a || b && c` ist `a || (b && c)`, nicht `(a || b) && c`.

`==` auf Objekten ist Wertgleichheit (`equals`), und `null` ist nur gleich `null`; `===` vergleicht Referenzen. Zwei Zahlen werden unabhängig von ihren Typen nach Wert verglichen, auch wenn eine null sein kann: Ein `Long?`, das `1L` enthält, ist gleich `1`. `<` `<=` `>` `>=` auf einem nicht nullbaren `Comparable` (String, BigDecimal, LocalDate, eine Klasse mit `conforms Comparable`) bedeuten `a.compareTo(b) < 0` usw. `x in xs` bedeutet `xs.contains(x)`, und `x !in xs` bedeutet `!xs.contains(x)`; bei einer Map fragt `contains` nach einem Schlüssel. `+` verkettet Strings, wenn einer der Operanden ein `String` ist.

<!-- en: 1fd3a8c68a -->
## Importe und Module

```onion
module my.pkg

import {
  java.util.*
  java.lang.Long as JLong;
}
```

`onion.*`, `java.lang.*`, `java.io.*` und `java.util.*` sind standardmäßig importiert. Der Einzelimport einer unbekannten Klasse ist ein Kompilierfehler.

Bieten mehrere Importe denselben einfachen Namen, ist der erste aus dieser Liste gemeint:

1. eine Klasse aus einem Einzelimport (`import { geo.Server }`)
2. eine Onion-Klasse aus dem Modul der Datei oder aus einem mit Wildcard importierten Modul (`import { geo.* }`)
3. ein Standardimport, `onion.*` zuerst
4. jeder andere Wildcard-Import

Nach `import { geo.* }` ist `Server` also `geo.Server`. Ein Java-Paket verdeckt keinen Standardimport: Nach `import { java.nio.file.* }` ist `Files` weiterhin `onion.Files`. Importieren Sie `java.nio.file.Files as JFiles`, um die andere Klasse zu verwenden.

<!-- en: 28b757ac7b -->
## Einstiegspunkte

Der Einstiegspunkt für `onion`/`runScript` ist, in dieser Reihenfolge: eine explizite Klasse mit einer `main`-Methode; die `main`-Methode der obersten Klasse; sonst die erste Anweisung auf oberster Ebene. Anweisungen, `def`-Funktionen und `val`/`var`-Deklarationen auf oberster Ebene bilden ein implizites Skript; `args: String[]` steht darin bereit.

<!-- en: 884d62f8fd -->
### Automatische Kommandozeile

Ein `main` auf oberster Ebene, dessen Parametertypen sich aus der Kommandozeile umwandeln lassen (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte` oder ein Enum desselben Moduls, gelesen nach Konstantennamen), wird automatisch mit den Argumenten der Kommandozeile aufgerufen:

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void { ... }
// $ onion greet.on world --count 5 --loud
```

- Ein Parameter ohne Standardwert ist positional. Einer mit Standardwert wird zur Option `--name`, bei `Boolean` zu einem Schalter.
- Ein Name in camelCase geht auch in kebab-case: `makeSample` hört auf `--make-sample` und `--makeSample`. Zwei Parameter mit derselben Option, etwa `parseURL` und `parseUrl`, sind **E0093**.
- Werte werden in die deklarierten Typen umgewandelt. Ein Standardwert wird berechnet, wenn die Option fehlt. Bei einem Fehler erscheint eine Zeile zur Verwendung.
- Liefert `main` ein `Int`, ist das der Exit-Code. `onion run` und ein gepacktes Jar enden bei jedem Wert ungleich null mit `1`.
- Alles, was in der `onion`-Kommandozeile nach der Skriptdatei steht, geht an das Skript.

Zwei weitere Formen nehmen Arrays:

```onion
def main(args: String[]): void { ... }              // raw argv, unparsed
def main(cmd: String, files: String[]): void { ... } // scalar prefix + rest collector
```

- Ein einzelnes `String[]` erhält die Kommandozeile, wie sie ist.
- Ein `String[]` am Ende sammelt alle Argumente nach den erforderlichen.
- Beide dürfen als `List[String]` geschrieben sein und sind dann eine Liste.
- Ein solches `String[]` an anderer Stelle oder mit einem Standardwert ist **E0095**.

Eine `List[T]` eines beliebigen umwandelbaren Typs darf auch neben Optionen stehen, in einem `main` und in einem `tool`:

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void { ... }
// $ onion index.on a.md b.md --tags x --tags y
```

- Ohne Standardwert nimmt sie alle übrigen Positionsargumente, möglicherweise auch keines. Sie muss der letzte Parameter ohne Standardwert sein, sonst ist das **E0095** (`main`) oder **E0081** (`tool`).
- Mit einem Standardwert ist sie eine Option, die sich wiederholen lässt. Die angegebenen Werte ersetzen den Standardwert.

<!-- en: 5a3be1b8df -->
## Klassendateien

<!-- en: b146e05378 -->
### Parameternamen und Standardwerte

Eine kompilierte Klasse behält die Namen und Standardwerte ihrer Parameter. Ein Aufruf darf die Argumente benennen und die mit Standardwert weglassen:

```onion
// geo.on, compiled first
record Endpoint(host: String, port: Int = 8080)
```

```onion
// use.on, run with the class files of geo.on
println(new Endpoint("a"))                  // Endpoint(host=a, port=8080)
println(new Endpoint("a").copy(port = 9))   // Endpoint(host=a, port=9)
```

Den Standardwert berechnet die Bibliothek. Ein geänderter Standardwert wirkt, ohne dass das Programm, das ihn nutzt, neu kompiliert wird.

<!-- en: 16d3742361 -->
### Das Attribut OnionSignature

Eine kompilierte Klasse behält ihre nullbaren Typen. `T?` in einem Rückgabetyp, Parameter, Feld oder Typargument ist weiterhin `T?`, wenn eine andere Kompilierung die Klassendatei liest.

```onion
// Lib.on, compiled first with `onionc -d out Lib.on`
class Lib {
public:
  static def maybe(s: String): String? = if s == "" { null } else { s }
}
```

```onion
// use.on, run with `-classpath out`
println(Lib::maybe("a").length())   // E0070, as in one compilation
```

Weder ein JVM-Deskriptor noch das JVM-Attribut `Signature` kann `T?` ausdrücken. Der Compiler schreibt deshalb ein Klassendatei-Attribut namens `OnionSignature`:

- **Wo:** an einer Methode, einem Konstruktor oder einem Feld.
- **Wann:** nur wenn im Typ des Members `?` vorkommt. Andere Member erhalten kein Attribut.
- **Inhalt:** der Signaturtext in UTF-8, der das ganze Attribut füllt. Er enthält keinen Index in den Konstantenpool.

Der Text besteht aus einer Version, einem Doppelpunkt und dem Typ des Members:

```
OnionSignature ::= Version ':' ( MethodType | Type )
Version        ::= digit+
MethodType     ::= '(' Type* ')' Type
Type           ::= '?' NonNull | NonNull
NonNull        ::= Primitive | 'V' | 'N' | ClassType | TypeVariable | ArrayType
Primitive      ::= 'Z' | 'B' | 'S' | 'C' | 'I' | 'J' | 'F' | 'D'
ClassType      ::= 'L' BinaryName ( '<' TypeArgument+ '>' )? ';'
TypeVariable   ::= '!'? 'T' Name ';'
ArrayType      ::= '[' Type
TypeArgument   ::= '*' | '+' Type | '-' Type | Type
```

| Text | Bedeutung |
|------|---------|
| `?` vor einem Typ | nullbar (`T?`) |
| `Z B S C I J F D` | `Boolean Byte Short Char Int Long Float Double` |
| `V`, `N` | `void`, `Nothing` |
| `Lpkg/Outer$Inner;` | eine Klasse, mit ihrem internen JVM-Namen |
| `<...>` nach einem Klassennamen | ihre Typargumente |
| `TName;` | eine Typvariable; `!` davor heißt: auf nicht nullbar eingeengt |
| `[` | eine Array-Dimension |
| `*`, `+T`, `-T` | die Wildcards `?`, `? extends T`, `? super T` |

Abgesehen von `?`, `!` und `N` ist das die Grammatik einer JVM-Signatur. `?I` ist `Int?`.

| Deklaration | Attributtext |
|-------------|----------------|
| `def maybe(s: String): String?` | `1:(Ljava/lang/String;)?Ljava/lang/String;` |
| `def f(xs: List[String?], n: Int): Map[String, T?]?` | `1:(Ljava/util/List<?Ljava/lang/String;>;I)?Ljava/util/Map<Ljava/lang/String;?TT;>;` |
| `var note: String?` | `1:?Ljava/lang/String;` |

Die Version ist `1`. Eine Änderung, die ein älterer Leser nicht verstehen könnte, erhält eine neue Nummer.

**Ausweichregel.** Das Attribut bestimmt die Typen des Members nur, wenn all dies gilt:

1. der Text lässt sich parsen, und seine Version ist bekannt;
2. jede Klasse und jede Typvariable darin lässt sich auflösen;
3. seine Erasure entspricht dem Deskriptor des Members.

Andernfalls wird der Member aus Deskriptor und `Signature` gelesen, genau wie bei einer Java-Klasse. Ein fehlerhaftes Attribut lässt nie eine Kompilierung scheitern.

Eine Klassendatei eines älteren Onion-Compilers hat kein Attribut. Ihre nullbaren Parameter werden weiterhin aus der Parameterannotation `onion.internal.Nullable` gelesen, die dieser Compiler schrieb.

<!-- en: 7713322f88 -->
## Warnungen

`--warn off|on|error` legt die Stufe fest; `--Wno codes` unterdrückt einzelne Warnungen. Erwähnenswert: W0006, unbenutzter Parameter, und W0012, ein null-Literal für einen nicht nullbaren Typ.

<!-- en: 38ff31d105 -->
## Aktuelle Einschränkungen

1. Generics werden gelöscht: Zur Laufzeit gibt es keine Typinformation. Typargumente sind invariant, und Wildcards ersetzen die Varianz
2. Die Endaufrufoptimierung deckt direkte und wechselseitige Rekursion ab, nicht allgemeines CPS
3. Manche Diagnosen kommen noch später in der Verarbeitung als ideal

Der Compiler soll weder abstürzen noch falschen Code erzeugen; darüber wachen ein Mutations-Fuzzer, eine Sammlung reproduzierbarer Abstürze und Tests auf korrekten Code. Falls Sie doch auf einen Absturz oder falsch übersetzten Code stoßen, melden Sie bitte ein minimales Beispiel.

<!-- en: d521277095 -->
## Grammatikreferenz

`docs/grammar.txt` skizziert die Grammatik. Der Parser ist `src/main/onion-late/onion/compiler/parser/OnionFastParser.on`.

<!-- en: 56746b62df -->
## Nächste Schritte

- [Standardbibliothek](stdlib.md) - Eingebaute Funktionen und Klassen
- [Aufbau des Compilers](compiler-architecture.md) - So arbeitet der Compiler
- [Beispiele](../examples/overview.md) - Codebeispiele
