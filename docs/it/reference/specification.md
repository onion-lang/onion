<!-- en: 2b9b93955e -->
# Specifica del linguaggio

Questa pagina riassume la sintassi e la semantica di Onion come le implementa il compilatore attuale. L'autorità sulla sintassi è il parser, `OnionFastParser.on`.

<!-- en: fe2f18f744 -->
## Struttura lessicale

<!-- en: aacfefb60c -->
### Parole chiave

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

Le parole chiave si possono usare come identificatori racchiudendole tra apici inversi: `` `class` ``.

Due gruppi non hanno bisogno degli apici inversi dove non possono essere parole chiave:

- `type`, `record`, `instance` e `forward` sono nomi, a meno che non segua una dichiarazione: `val type = 1`, `record Token(type: Kind)`, `foreach record in rows { }`.
- Qualsiasi parola chiave tranne `class`, `this`, `super` e `new` è un nome dopo `.`, `?.` o `::`, e dopo `def` con una firma: `p.or(q)`, `token.type()`, `Thread::yield()`, `def is(kind: Kind): Boolean`.

`self` è riservata ma ritirata: è l'errore E0117. Scrivi `this` per l'istanza corrente.

<!-- en: aac8b38130 -->
### Identificatori

- Iniziano con una lettera o un trattino basso, seguiti da lettere, cifre, trattini bassi
- Distinguono maiuscole e minuscole

<!-- en: 4149cd9a83 -->
### Letterali

**Letterali interi** (i trattini bassi possono raggruppare le cifre in qualsiasi letterale numerico):
- Decimale: `42`, `1_000_000`
- Esadecimale: `0xFF`, `0xFF_FF`
- Binario: `0b1010`, `0b1010_1010`
- Ottale: `077`

I suffissi scelgono il tipo: `B` (Byte), `S` (Short), `L` (Long); gli interi senza suffisso sono `Int`.

**Virgola mobile:** `3.14`, `1.23e10`, `1_234.5`: `Double` per impostazione predefinita, `f`/`F` per `Float`, `D` per un `Double` esplicito.

**Stringhe:** `"text"` con le consuete sequenze di escape; `"""..."""` per più righe. L'interpolazione inserisce espressioni con `#{expr}` (al suo interno sono ammessi letterali stringa annidati). `#{expr,8}` porta il valore a 8 colonne, allineato a destra; `#{expr,-8}` lo allinea a sinistra. `#{expr:.2f}` formatta un numero: vedi [Format](stdlib.md#format-module).

**Caratteri:** `'A'`, `'\n'`. **Booleani:** `true`, `false`. **Null:** `null`.

**Letterali di collezioni:** `[1, 2, 3]` crea una `List`; `["a": 1, "b": 2]` crea una `Map` che conserva l'ordine di inserimento; `[:]` è la mappa vuota.

**Intervalli:** `a..b` (estremo incluso) e `a..<b` (estremo escluso): si possono scorrere con `foreach` senza creare una collezione. Due `Int` formano un `onion.Range`; si possono scorrere anche gli intervalli con estremi `Long`, `Char` e `LocalDate`, mentre quelli di qualsiasi altro tipo ordinato rispondono solo a `in`: vedi [intervalli di altri valori](stdlib.md#ranges-of-other-values).

<!-- en: 81438b58a8 -->
## Sistema dei tipi

<!-- en: 40440dd8d8 -->
### Tipi primitivi

| Tipo | Dimensione |
|------|------|
| `Byte` / `Short` / `Int` / `Long` | interi a 8/16/32/64 bit |
| `Float` / `Double` | IEEE 754 |
| `Char` | Unicode a 16 bit |
| `Boolean` | `true`/`false` |

I nomi con l'iniziale maiuscola indicano i primitivi; le classi wrapper sono disponibili come `JByte`, `JInteger`, `JDouble`, ecc. Il boxing nei contesti `Object`/ `Number` è automatico.

<!-- en: 698272662e -->
### Tipi riferimento

- **Tipi classe / interfaccia**, compresi i generici applicati: `List[String]`, `Box[T]`
- **Tipi array**: `T[]`, `T?[]` (elementi che ammettono null), multidimensionali `T[][]`
- **Tipi funzione**: `Int -> Int`, `(Int, Int) -> String`
- **Tipi che ammettono null**: `T?`, vedi sotto
- **Tipo null** (il tipo di `null`) e **tipo bottom** (espressioni che non ritornano, come `return`/`throw`/`break`/`continue`)

<!-- en: 2d97681940 -->
### Tipi che ammettono null e sicurezza rispetto a null

`T` non può contenere `null`; `T?` sì. `T → T?` si allarga implicitamente; `T? → T` richiede di estrarre il valore:

- `x?.member`: chiamata sicura, il risultato si allarga a un tipo che ammette null
- `xs?[i]`, `xs?[1..3]`: indicizzazione sicura
- `x ?: default`: Elvis; quando il ripiego non può essere null, il tipo del risultato non ammette più null
- `x!!`: asserzione di non null (lancia `NullPointerException` se è null)
- Smart cast: `if x != null { ... }` restringe le variabili locali immutabili e i parametri mai riassegnati; i controlli con `is` restringono allo stesso modo, e `!(cond)` scambia il ramo che viene ristretto
- Lo stesso vale per un percorso che dà ogni volta lo stesso valore, come `task.due()`: componenti di record e campi `val`, a partire da una variabile locale immutabile, da `this` o da un `val` statico. `a?.b() != null` restringe sia `a` sia `a.b()`
- Assegnare il letterale `null` a un tipo che non ammette null dà un avviso (W0012)
- `Object` accetta qualsiasi valore che ammette null (è il tipo più alto, come `Any` di Scala)

<!-- en: 2d0155a2ca -->
### Generici

Generici basati sulla cancellazione dei tipi, con la sintassi `[]`: `class Box[T]`, `def first[T](xs: List[T]): T`, `record Pair[A, B](first: A, second: B)`. Negli argomenti di tipo sono accettati i caratteri jolly `?`, `? extends T`, `? super T`.

I tipi primitivi si possono usare come argomenti di tipo. Internamente subiscono il boxing (`Int` -> `Integer`), quindi il codice Onion può implementare interfacce generiche Java come `Comparator[Int]` usando parametri di tipo primitivo. Il compilatore genera i metodi ponte necessari tra il contratto cancellato con boxing e l'implementazione primitiva.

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

Per i parametri di tipo, l'ammissibilità di null segue Kotlin:

- Un semplice `[T]` accetta argomenti di tipo che ammettono null (`Box[String?]`); nel corpo generico i valori di tipo `T` non si possono dereferenziare direttamente (E0057) finché non vengono ristretti con `?.`, `?:`, `!!` o un controllo su null
- `[T extends B]` limita `T` ai tipi che non ammettono null e permette la dereferenziazione diretta; `[T extends B?]` torna ad ammettere null con il limite `B`
- Le variabili di tipo delle classi Java sono *di piattaforma*: permissive in entrambe le direzioni

<!-- en: 0faf91adc8 -->
### Conversioni di tipo

L'allargamento (`Byte → Short → Int → Long → Float → Double`, `Char → Int`) è automatico. Il restringimento richiede `as`:

```onion
val i: Int = (3.14 as Int)
```

`as` è anche il cast tra riferimenti: `(obj as JButton).getText()`. `expr is Type` verifica il tipo durante l'esecuzione.

<!-- en: bd0612b2e9 -->
## Dichiarazioni

<!-- en: f56d9f4804 -->
### Variabili

```onion
val name: Type = expr     // immutable
var name: Type = expr     // mutable
val inferred = expr       // local type inference
val (a, b) = recordValue  // destructuring (records / Map.Entry / a List or array by index)
```

<!-- en: 057c4286e1 -->
### Funzioni

```onion
def name(param: Type, opt: Type = default): ReturnType { body }
def name(param: Type): ReturnType = expression      // expression body
def vararg(parts: String...): String { ... }        // varargs
def generic[T](x: T): T { ... }                     // method type params
```

Nelle chiamate si possono passare argomenti per nome (`f(b = 2, a = 1)`); i parametri omessi prendono i valori predefiniti. Metodi, costruttori e record supportano tutti argomenti con nome e valori predefiniti. Gli argomenti vengono valutati nell'ordine in cui sono scritti.

<!-- en: 1b62c73e46 -->
### Classi

```onion
class Name [TypeParams] [(primary params)] [extends Super[(args)]] [conforms I1, I2] {
  sections
}
```

**Costruttori primari:** i parametri `val`/`var` dichiarano campi pubblici (final/modificabili) assegnati automaticamente, o campi con l'accesso scritto davanti (`private val key: String`); i parametri semplici esistono solo nel costruttore: li leggono `extends Super(args)` e gli inizializzatori dei campi di istanza, non i metodi (E0002). Il corpo della classe è facoltativo.

```onion
class Point(val x: Int, val y: Int)
class Dog(name: String, val breed: String) extends Animal(name)
```

**I costruttori secondari** si dichiarano con `def this` e delegano a un altro costruttore della classe con `: this(...)`. In una classe con un costruttore primario (un elenco di parametri, o argomenti su `extends`, o entrambi) ogni secondario deve delegare a quello (E0087), tranne un unico `def this { ... }` senza parametri, che viene eseguito dopo gli inizializzatori dei campi a ogni costruzione; solo il primario chiama il costruttore della superclasse e salva i campi dei parametri `val`/`var`. Una classe senza primario può dichiarare costruttori `def this` che chiamano implicitamente il costruttore senza argomenti della superclasse.

```onion
def this(params) : this(args) { body }   // delegate to a sibling constructor
def this(params) { body }                // only in a class with no primary
def this(params) throws E1, E2 { body }  // `throws` as on a method, after any `: this(args)`
```

I membri sono privati per impostazione predefinita; le sezioni `public:` / `protected:` / `private:` ne stabiliscono l'accessibilità. Un membro `internal` non prende l'accesso della sezione: è visibile solo nel suo modulo ed è package-private nella JVM, come un tipo `internal`. Allo stesso modo, un membro o una classe Java senza modificatore di accesso si usa solo dal modulo che ha il nome del suo pacchetto. `static def` dichiara metodi statici; `static val` costanti. Gli inizializzatori dei campi vengono eseguiti nell'ordine di dichiarazione, dopo che il costruttore primario ha salvato i suoi parametri, e solo nel costruttore primario. Né `this` né un campo si possono leggere dentro gli argomenti di `: this(...)` o `extends B(...)` (E0090); un ciclo di deleghe viene rifiutato (E0088); record ed enum non possono dichiarare un altro costruttore (E0089). Un record può dichiarare un solo `def this { ... }` senza parametri né `return`: viene eseguito nel costruttore canonico, sui componenti, prima che vengano salvati.

<!-- en: 4afc9a3101 -->
### Interfacce

```onion
interface Greeter {
  def name(): String                                  // abstract
  def greet(): String { return "Hello, " + this.name() }  // default method
  def shout(): String = "HEY " + this.name()          // expression body
  static def polite(name: String): String = "Dear " + name  // Greeter::polite("Ann")
}
```

I metodi con un corpo si compilano in metodi default della JVM. `sealed interface` limita le implementazioni all'unità di compilazione e abilita il controllo di esaustività in `match`. Il file di classe elenca i sottotipi, come fa quello di Java. Perciò viene controllato anche un `match` in un altro modulo, e lì una classe o una lambda non può implementare l'interfaccia (E0018).

<!-- en: 61a9ad3897 -->
### Tipi di annotazione

```onion
annotation Route(path: String, method: String = "GET") on METHOD, TYPE retention RUNTIME
```

Questo dichiara un tipo di annotazione che il codice Java e la reflection possono usare.

- Un componente è un primitivo, `String`, `Class`, un enum, un'altra annotazione, o un array a una dimensione di questi.
- Un valore predefinito è un letterale, o una lista di letterali per un array.
- `on` elenca nomi di `java.lang.annotation.ElementType`. Omettilo per ammettere ogni dichiarazione.
- `retention` è `SOURCE`, `CLASS` o `RUNTIME` (il valore predefinito).

Qualsiasi altra cosa è E0120. Il codice Onion non può ancora scrivere un'annotazione del genere sulle proprie dichiarazioni.

<!-- en: df3af3af3e -->
### Tipi annidati

Il corpo di una classe, di un record o di un enum può dichiarare tipi `class`, `record`, `interface` ed `enum`, in qualsiasi sezione di accesso. Può farlo anche il corpo di un'interfaccia o di un trait; i suoi tipi annidati sono pubblici:

```onion
class Parser {
public:
  record Result(n: Int)
  static def run(): Result = new Result(1)
}
val r: Parser.Result = Parser::run()
```

Un tipo annidato è statico: non contiene un'istanza del suo ospite e non ne vede i parametri di tipo. Dentro l'ospite (e dentro i tipi annidati in esso) il suo nome semplice viene risolto per primo; fuori è `Host.Name`. Si compila nella classe membro `Host$Name`. Un tipo annidato scritto in una sezione `private:`, o prima della prima sezione, si può nominare solo all'interno del tipo più esterno che lo racchiude (E0015). I casi di un enum `case` annidato sono annidati nello stesso ospite dell'enum.

<!-- en: 646182625b -->
### Record

```onion
record Point(x: Int, y: Int)
record Pair[A, B](first: A, second: B) conforms SomeInterface
```

I componenti diventano campi privati final con *metodi* di accesso pubblici (`p.x()`); `equals`/`hashCode`/`toString`/`copy` vengono generati. `copy` supporta cloni completi e copie parziali per posizione e per nome (`p.copy(y = 9)`). I record si destrutturano in `val (a, b) = p` e nei pattern di `match`.

Un record può anche avere un corpo `{ ... }` di metodi (metodi di istanza, factory statiche, metodi ausiliari privati e metodi operatore), proprio come una classe o un enum. Un membro prima della prima sezione di accesso è privato, come in una classe. I metodi vedono i metodi di accesso generati per i componenti:

```onion
record Fraction(num: Int, den: Int) {
public:
  static def of(n: Int, d: Int): Fraction { ... }
  def plus(o: Fraction): Fraction =            // backs the `+` operator
    Fraction::of(num() * o.den() + o.num() * den(), den() * o.den())
}
```

Il corpo può dichiarare anche campi. Un `static val` è una costante del tipo record (`Fraction::ZERO`). Un campo di istanza viene inizializzato dopo che i componenti sono stati salvati, a ogni costruzione, `copy` compresa. Non è un componente: `equals`, `hashCode`, `toString`, `copy` e i pattern lo ignorano, e un campo con lo stesso nome di un componente è E0009.

<!-- en: 6a7068fd9d -->
#### Record con pattern (`from re"..."`)

Un record può derivare dalla propria forma un parser tipizzato, aggiungendo un letterale di espressione regolare subito dopo l'elenco dei componenti (prima di eventuali supertipi `conforms`). `from` è una parola chiave contestuale, riconosciuta solo quando è seguita immediatamente da un letterale di espressione regolare, quindi resta utilizzabile come normale identificatore:

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"
```

Vengono sintetizzati due metodi statici:

- `Access::parse(s: String): Access?`: corrispondenza **ancorata** sull'intera stringa. Ogni gruppo di cattura viene convertito nel tipo dichiarato del suo componente; in caso di successo viene restituito il record. Se non c'è corrispondenza **o** se una conversione fallisce (per esempio uno `status` non numerico), restituisce `null`, che si combina bene con gli smart cast e l'operatore Elvis.
- `Access::parseAll(text: String): List[Access]`: divide `text` in righe, analizza ciascuna, scarta i `null` e restituisce le corrispondenze.

I tipi di componente supportati sono gli scalari `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, un enum, un valore `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, e `T?` di ciascuno di questi. Il numero di gruppi di cattura deve essere uguale al numero di componenti e l'espressione regolare deve essere valida: entrambe le cose sono controllate in compilazione (un numero diverso è **E0060**, un'espressione regolare malformata è **E0059**), e un tipo di componente non supportato è **E0061**.

<!-- en: ec0302bea4 -->
#### `shape`: un confine con nome per un record

Una clausola `shape name = re"..."`, scritta nel corpo tra graffe di un record, sintetizza un metodo statico che restituisce una `Shape[R]`: una corrispondenza di prima classe, potenzialmente bidirezionale, tra testo e record. `shape` è una parola chiave contestuale, riconosciuta solo in questa posizione, quindi resta utilizzabile come normale identificatore.

```onion
record Access(time: String, method: String, path: String, status: Int) {
  shape v1 = re"(\S+) (\w+) (\S+) (\d+)"
  shape v2 = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
}

val rows = Access::v1().eachLine(logText)
```

Una shape può anche leggere un documento strutturato invece di una riga, indicando un formato al posto di un pattern:

```onion
record Person(name: String, age: Int) {
  shape doc = json
  shape cfg = yaml
}
```

Qui i nomi dei componenti sono le chiavi del documento. Una chiave mancante e un valore del tipo sbagliato sono difetti, e un documento malformato segnala la riga in cui è fallito. Un nome di formato sconosciuto è **E0076**.

I componenti di una shape `json`, `yaml` o `toml` possono andare oltre gli scalari: un enum, un valore `java.time`, `BigDecimal`, `BigInteger`, `UUID` o `URI`, un record o un enum `case` che dichiara una propria shape di questo tipo (letto attraverso la sua prima shape json, o altrimenti la prima yaml o toml), `List[T]` e `Map[String, T]` di questi, e `T?` di ciascuno di questi, nel senso che la chiave può mancare o essere `null`. Una chiave assente prende il valore predefinito del componente se ne ha uno, anche in `config`. Un difetto dentro una struttura porta il suo percorso (`actions[2].owner`), e `jsonSchema()` descrive come JSON Schema i documenti che una shape `json` legge. Una shape `config` o regex non ha liste, mappe o record annidati (**E0061**, che nomina la clausola).

Un record può avere **più** shape, di qualsiasi formato. Per una shape regex, i tipi dei componenti, il numero di gruppi (**E0060**) e l'espressione regolare (**E0059**) vengono controllati come per `from`.

Che cosa dà una shape che `from` non dà:

- **Un fallimento è un valore con una posizione.** `parse` restituisce `Outcome[R]`, e ogni difetto dice da dove viene. Quando l'intero testo non corrisponde, il `path` del difetto è vuoto. Il `parse` di `from` restituisce `null` per qualsiasi fallimento.
- **Tutti i campi errati in una volta.** Leggere `"abc,def"` come due `Int` segnala due difetti.
- **Nessuna riga persa.** `eachLine` restituisce un `Outcome` per riga. `Outcome::values` dà le righe lette, e `Outcome::defects` quelle fallite, con i loro numeri. `parseAll` scarta quelle righe.
- **Dice se sa stampare.** `canPrint()` è `false` quando il pattern non ha un'unica resa, come con un separatore `\s+`.

La shape viene ricostruita a ogni chiamata, quindi assegnala a un `val` quando leggi molti input. `onion.Shapes::regex` è la stessa costruzione come normale API, per una shape su un tipo che non hai dichiarato tu.

<!-- en: be44eff58f -->
#### `derive!`: derivare la serializzazione di un record

`derive!(Format, ...)` dopo l'elenco dei componenti di un record fa scrivere al compilatore i suoi metodi di serializzazione. Va dopo una clausola `from re"..."` e prima di `conforms`.

```onion
record User(name: String, age: Int) derive!(Json)
record Config(host: String, port: Int, debug: Boolean) derive!(Json, Yaml)
record Point(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json, Yaml)
  conforms Printable
```

I marcatori supportati sono **`Json`** e **`Yaml`**; un marcatore non riconosciuto è **E0063**. Per ogni marcatore il compilatore sintetizza due metodi statici sul record:

| Marcatore | Metodo sintetizzato | Metodo sintetizzato |
|--------|-------------------|-------------------|
| `Json` | `R::fromJson(s: String): R?` | `R::toJson(v: R): String` |
| `Yaml` | `R::fromYaml(s: String): R?` | `R::toYaml(v: R): String` |

I metodi derivati sono statici. Una chiamata sul valore, `v.toJson()`, esegue `R::toJson(v)`, e così per `toYaml` e `toMap`. Un metodo, un componente o un'estensione con quel nome ha la precedenza. In `record P(toJson: Int, n: Int) derive!(Json)`, `p.toJson()` è il metodo di accesso del componente e `P::toJson(p)` è il serializzatore.

`Json` dà anche `R::fromJsonList(s: String): List[R]`, e `Yaml` dà `R::fromYamlList(s: String): List[R]`. Ciascuno legge una lista al livello più alto. Un elemento che non corrisponde viene saltato. Un testo malformato, o un livello più alto che non è una lista, dà una lista vuota.

- `fromJson` e `fromYaml` restituiscono `null` quando il testo non si riesce ad analizzare o un valore non si converte. Non lanciano mai.
- Per un componente NaN o infinito, `toYaml` lancia `IllegalArgumentException`, perché YAML non può rileggerlo. `toJson` scrive lì `null`, e `fromJson` del risultato restituisce `null`.
- Per i valori finiti, un'andata e ritorno dà lo stesso valore: `fromJson(toJson(v)) == v`.

I tipi di componente supportati sono gli scalari `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, un enum, un valore `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, e `T?` di ciascuno di questi. Una data o un enum si scrive come stringa, un `BigDecimal` come numero con tutte le cifre. Un componente di qualsiasi altro tipo è **E0062**. `derive!` può coesistere con `from re"..."` sullo stesso record; le due funzionalità sono indipendenti.

<!-- en: 2869c2b6ee -->
#### Predicati di contratto: controlli della specifica in compilazione

Una `static def` che restituisce `Boolean` e dichiara `ensures result` è un **predicato di contratto**. Il compilatore la esegue durante la compilazione (dopo il controllo dei tipi, con `--contracts check`, il valore predefinito). Un predicato che fallisce è un **errore di compilazione**, non un errore in esecuzione. Al livello più alto lo stesso predicato è una semplice `def`.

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

**Senza parametri**: un'asserzione concreta. Il compilatore la valuta e richiede `true`. Se è `false`, o lancia, la compilazione fallisce con **E0113**.

**Con parametri**: una proprietà. Il compilatore genera un insieme di valori campione per ogni parametro (valori limite, negativi e casi casuali) ed esegue il predicato su di essi. Se un campione lo smentisce, la compilazione fallisce con **E0113** e un rapporto che comprende il controesempio e i `--contract-seed` / `--contract-samples` che lo riproducono. I parametri possono essere dei tipi scalari supportati da `derive!` (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`) o del tipo record stesso. Anche un tipo di parametro che non si può campionare è E0113, mai un salto silenzioso.

Solo `ensures result` da solo contrassegna un predicato. Una funzione `Boolean` con un'altra postcondizione, come `ensures result == (x > 0)`, descrive la funzione e non viene eseguita.

Un corpo a blocco finisce con `return`; un corpo a espressione usa `= expr`:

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

La proprietà viene controllata a ogni compilazione. Una modifica al pattern che rompe l'andata e ritorno fa fallire la compilazione.

<!-- en: 2eca2ac649 -->
### Enum

```onion
enum Color { RED, GREEN, BLUE }

enum Planet(mass: Double) {
  MERCURY(3.3e23),
  EARTH(5.97e24)
public:
  def heavierThan(other: Planet): Boolean = this.mass() > other.mass()
}
```

Gli enum si compilano in enum della JVM: `name()`, `ordinal()`, `values()`, `valueOf(String)` funzionano. I parametri in stile record diventano campi final con metodi di accesso. I membri dopo l'elenco delle costanti dichiarano metodi e campi; quelli prima della prima sezione di accesso sono privati. Un `static val` viene inizializzato dopo le costanti, e uno del tipo dell'enum stesso (`static val first: Color = Color::RED`) non è una costante: `values()` e `match` lo escludono. Un parametro può dichiarare un valore predefinito (`enum Level(code: Int, tag: String = "")`); una costante che omette l'argomento lo riceve (`LOW(1)`), come in un record. Gli argomenti possono avere un nome, come in `new R(...)`: `HIGH(9, tag = "!")`. Un `match` su un enum controlla l'esaustività quando non c'è `case _`.

<!-- en: 58a5e1f5c5 -->
#### Tipi di dati algebrici (casi `case`)

Quando i casi usano la parola chiave `case`, ognuno dichiara i propri campi, quindi un `enum` diventa una somma di prodotti (un ADT nello stile di Scala 3) invece di un `java.lang.Enum` omogeneo:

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

Un enum in stile `case` si traduce in una `sealed interface` con un `record` per caso (i metodi del corpo dell'enum diventano metodi default dell'interfaccia), quindi valgono l'esaustività (`E0042`) e il pattern matching di `match`. I casi prodotto hanno campi tipizzati con metodi di accesso; un caso singleton (`case Origin`) è un record senza campi che si usa con `new Origin()`. `Shape.Circle` nomina lo stesso record di `Circle`. Un enum del genere è una gerarchia sealed, non un `java.lang.Enum`, quindi non ha `values()`/`valueOf()`/`ordinal()`. Mescolare parametri condivisi a livello di enum con casi `case` è un errore di compilazione (E0098), e lo è anche un campo o un `def this` nel suo corpo (E0121).

Prima del suo primo caso, un enum del genere può dichiarare una shape JSON. La chiave `type` contiene il nome del caso, e i campi del caso le stanno accanto:

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Closed
}

Event::doc().print(new Renamed("Plan"))      // {"type":"Renamed","title":"Plan"}
Event::doc().parse("{\"type\":\"Closed\"}")    // Ok(value=Closed())
```

- Ogni caso segue le regole di un record con una shape `json`, e riceve anche quella shape.
- La shape `json` di un record può contenere l'enum, una lista di esso, o `Event?`.
- Un record che si unisce all'enum da fuori del suo corpo (`conforms Event`) non è nella shape: per esso `printable` è `false`, e `print` lancia.
- Altri formati, enum generici, enum senza casi e un campo di nome `type` sono **E0122**.

<!-- en: 0506654ac7 -->
### Estensioni

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}
```

Un blocco può dichiarare parametri di tipo dopo la parola chiave; sono visibili nel tipo del ricevente e in ogni metodo, e vengono inferiti dal ricevente nella chiamata:

```onion
extension[T extends Comparable[T]] List[T] {
  def biggest(): T { ... }
}
```

I file compilati insieme vedono le estensioni gli uni degli altri. Quelle di una libreria compilata raggiungono un file che ne importa il modulo con un carattere jolly, o che appartiene allo stesso modulo:

```onion
import { geo.text.* }        // every extension of module geo.text
println("a".shout())
```

- `import { geo.text.Point }` porta solo la classe.
- I file senza modulo vedono le estensioni dei file di classe che non ne hanno uno. Quindi i test di un progetto vedono quelle del suo `src/`.
- La tua estensione sostituisce quella di una libreria con lo stesso ricevente e gli stessi parametri.
- Due librerie con la stessa estensione rendono la chiamata ambigua (E0006).

<!-- en: 36a46c4ddb -->
### Definizioni di sintassi

`syntax(name)` al livello più alto di un file definisce una macro. Il suo pattern dà a ogni parte un tipo sintattico, e un uso viene controllato rispetto a esso prima dell'espansione. Le regole sono in [Macro](../guide/macros.md).

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = { ... }
```

- Un altro file la importa con `import syntax { timing.seconds }` o `import syntax { timing.* }`, dopo il suo `import { ... }`. Un uso nel file che la definisce, o senza l'import, è E0124.
- Un uso che non corrisponde al pattern è E0123, oppure E0127 con il messaggio della definizione.
- `import syntax` trova un modulo tra i file compilati, accanto al file che importa, o nel classpath.
- Un modello della forma `x match { case k: Literal[Int] if k.value < 0 => ...; case _ => ... }` sceglie il suo ramo durante la compilazione. `x.text` è il testo sorgente di un argomento.
- Una definizione che non può funzionare è E0126. Un import sbagliato o ambiguo è E0125.

<!-- en: 37387f7b6e -->
### Alias di tipo

```onion
type Names = List[String]
type Table[K, V] = Map[K, List[V]]
```

Gli alias funzionano ancora dopo la compilazione. `import { geo.* }` porta quelli del modulo `geo`, e `import { geo.Names }` o `import { geo.Names as N }` ne porta uno.

<!-- en: 4d1da67d22 -->
### Funzioni e valori di primo livello di una libreria

`import { geo.* }` porta anche le funzioni e i valori di primo livello del modulo `geo`. Un file dello stesso modulo non ha bisogno di import. I nomi di questo file, gli import statici e i file compilati insieme hanno la precedenza su quelli di una libreria. Una `internal def` è visibile solo nel suo modulo.

<!-- en: afb7f8ab93 -->
### Delega

```onion
class MyClass conforms Interface {
  forward val member: Interface
  ...
}
```

`forward` delega automaticamente al membro i metodi dell'interfaccia.

<!-- en: 8e2e58b817 -->
## Istruzioni ed espressioni

Le forme di controllo di flusso sono espressioni: i blocchi valgono la loro ultima espressione, `if`/`match`/`try` producono valori, i cicli valgono `void`, e `return`/`throw`/`break`/`continue` hanno il tipo bottom.

<!-- en: c2177e8939 -->
### Condizionali

```onion
if cond { ... } else if cond2 { ... } else { ... }
val label = if ok { "yes" } else { "no" }
```

È ammessa un'assegnazione dentro una condizione tra parentesi: `while (line = reader.readLine()) != null { ... }`.

<!-- en: 7dd6f0297f -->
### Cicli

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
### Match (pattern matching)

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

- `match` segue il valore: `value match { ... }`. Lega meno di ogni operatore, quindi `a + b match { ... }` confronta `a + b`.
- `|` separa le alternative. Un'alternativa non può legare un nome (E0100). Una sola guardia vale per tutte. Metti tra parentesi un valore che usa esso stesso `|`: `case (A | B) =>`.
- Un nome che comincia con una lettera minuscola lega il valore. Un nome con l'iniziale maiuscola, o tra apici inversi (`` case `limit` => ``), viene confrontato con esso. In un match su un enum, il nome di una costante è sempre la costante.
- Il corpo di un caso arriva fino al `case` successivo; non si prosegue nel caso seguente.
- `match` è una parola chiave solo in questa posizione, quindi un metodo o una variabile può chiamarsi `match`.

I match su interfacce `sealed` ed enum vengono controllati per esaustività (E0042) quando non c'è `case _`; i match esaustivi si possono usare come espressioni.

I pattern regex confrontano un soggetto `String` con un letterale di espressione regolare **ancorato** (deve corrispondere l'intero soggetto) e ne legano i gruppi di cattura come variabili locali `String`; le guardie possono usare i gruppi legati. Poiché il pattern è un letterale, viene convalidato in compilazione: un'espressione regolare malformata è E0059 e una differenza tra il numero di gruppi e di legami è E0060.

<!-- en: f67298ebfe -->
### Eccezioni

```onion
try { ... }
catch e: IllegalArgumentException | IllegalStateException { ... }  // multi-catch
catch e: Exception { ... }
finally { ... }

try (val r = open(); val w = openOther()) { ... }   // try-with-resources
throw new IllegalStateException("message")
```

Le risorse si chiudono automaticamente nell'ordine inverso di dichiarazione.

<!-- en: 0296fc406f -->
### Lambda e valori funzione

```onion
val f: Int -> Int = x -> x * 2          // bare param, expression body
val g = (a: Int, b: Int) -> a + b
list.map { x -> x * 2 }                 // trailing lambda
Future::async { compute() }             // no parameters: no arrow needed
val r: Runnable = () -> println("hi")   // SAM conversion
```

<!-- en: 283770eb67 -->
### Notazione do

```onion
do[Option] { a <- getA(); b <- getB(); yield a + b }
do[Future] { x <- fetch(); yield x.size() }
do[List]   { x <- [1, 2]; y <- ["a", "b"]; yield x + y }   // comprehension
```

`x <- e; rest` si traduce in `e.bind((x) -> rest)`; un legame seguito direttamente dallo `yield e2` finale diventa `e.map((x) -> e2)`. Funziona con qualsiasi tipo che abbia `bind`/`map` (metodi di istanza o di estensione): `Option`, `Result`, `Future`, `List` (list comprehension) e i tipi dell'utente. Funziona anche al livello più alto di uno script.

<!-- en: 6ba7d2ba8f -->
### Letterali con prefisso

```onion
val p    = re"\d+-\d+"                        // compiled Pattern (RAW: no \\ escaping)
val text = file"notes.txt".text()             // FileResource: text/lines/csv/csvRows/json/yaml/toml/xml/write/append
val rows = file"data.csv".csvRows()           // List of Map (header -> value), RFC 4180
val body = http"https://api.example.com".get() // HttpResource: get/getJson/post/postJson/put/delete
```

`prefix"raw"` significa la chiamata `prefix("raw")`, per **qualsiasi identificatore**. `re`, `file`, `http` e `duration` sono funzioni di `onion.Resources`, importato automaticamente. Definisci una funzione per creare un tuo prefisso: `sql"SELECT ..."` chiama `sql("SELECT ...")`. Per un valore che non è un letterale, chiama la funzione: `file(path)`.

- Il contenuto è grezzo: una barra inversa vale per se stessa. `\"` è una virgoletta, e conserva la barra inversa.
- Tra il prefisso e la virgoletta non può esserci spazio.
- Una parola chiave non è mai un prefisso: `return"x"` significa `return "x"`.
- Un prefisso non definito è il consueto errore di metodo non trovato.

<!-- en: 398cc22331 -->
#### Leggere una risorsa attraverso una shape

`file"…"` ha metodi di lettura fissi: `text`, `lines`, `json`, `yaml`, `toml`, `xml`, `csv` e `csvRows`. `http"…"` ha `get`, `getJson`, `post`, `postJson`, `put` e `delete`. Per leggere una risorsa come un tuo tipo, passa una shape a `read`:

```onion
record Pt(x: Int, y: Int) {
  shape doc = json
  shape line = re"(-?\d+),(-?\d+)"
}

val one  = file"point.json".read(Pt::doc())        // Outcome[Pt]
val many = file"points.txt".eachLine(Pt::line())   // List[Outcome[Pt]]
val api  = http"https://example.com/p".read(Pt::doc())
```

Ogni difetto nomina il file o l'URL. Anche un file che non si può leggere, o una richiesta che fallisce, è un difetto e non un'eccezione.

<!-- en: 7887b6d6d7 -->
### Operatore pipeline

```onion
5 |> double               // double(5)
5 |> add(3)               // add(5, 3) — first-argument injection
xs.map { x -> x * 2 }
  |> println              // a newline before |> continues the pipeline
```

`e |> f(args...)` inserisce `e` come primo argomento; a destra può esserci il solo nome di una funzione, una chiamata non qualificata o una chiamata di metodo/statica. La sua precedenza sta tra l'assegnazione e `||`.

<!-- en: 7854909652 -->
### Operatori

Precedenza (dalla più alta):

1. Accesso a membri / accesso statico / indicizzazione: `.` `?.` `::` `[]` `?[]`
2. Postfissi: `++` `--` `!!` / cast `as`
3. Unari: `!` `-` `+` `~`
4. Moltiplicativi: `*` `/` `%`
5. Additivi: `+` `-`
6. Scorrimenti: `<<` `>>` `>>>` (`<<` sulle collezioni aggiunge)
7. Intervallo: `..` `..<`
8. Relazionali: `<` `>` `<=` `>=` `is` `in` `!in`
9. Uguaglianza: `==` `!=` (valore), `===` `!==` (riferimento)
10. AND bit a bit: `&`
11. XOR bit a bit: `^`
12. OR bit a bit: `|`
13. AND logico: `&&`
14. OR logico / Elvis: `||` `?:` (stesso livello, da sinistra a destra)
15. Assegnazione: `=` e composte `+=` `-=` `*=` `/=` `%=` `&=` `|=` `^=` `<<=` `>>=` `>>>=`

Ogni riga lega più strettamente di quella sotto: `6 | 1 & 2` è `6 | (1 & 2)`, non `(6 | 1) & 2`, e `a || b && c` è `a || (b && c)`, non `(a || b) && c`.

`==` sugli oggetti è l'uguaglianza di valore (`equals`), e `null` è uguale solo a `null`; `===` confronta i riferimenti. Due numeri si confrontano per valore qualunque sia il loro tipo, anche quando uno può essere null: un `Long?` che contiene `1L` è uguale a `1`. `<` `<=` `>` `>=` su un `Comparable` che non ammette null (String, BigDecimal, LocalDate, una classe conforme a `Comparable`) significano `a.compareTo(b) < 0` ecc. `x in xs` significa `xs.contains(x)`, e `x !in xs` significa `!xs.contains(x)`; su una mappa, `contains` cerca una chiave. `+` concatena stringhe quando uno degli operandi è una `String`.

<!-- en: 1fd3a8c68a -->
## Import e moduli

```onion
module my.pkg

import {
  java.util.*
  java.lang.Long as JLong;
}
```

`onion.*`, `java.lang.*`, `java.io.*`, `java.util.*` sono importati automaticamente. Importare singolarmente una classe sconosciuta è un errore di compilazione.

Quando più import offrono lo stesso nome semplice, si intende il primo di questi:

1. la classe di un import di singola classe (`import { geo.Server }`)
2. una classe Onion del modulo del file, o di un modulo importato con un carattere jolly (`import { geo.* }`)
3. un import predefinito, `onion.*` per primo
4. qualsiasi altro import con carattere jolly

Quindi `Server` è `geo.Server` dopo `import { geo.* }`. Un pacchetto Java non nasconde un import predefinito: dopo `import { java.nio.file.* }`, `Files` è ancora `onion.Files`. Importa `java.nio.file.Files as JFiles` per usare l'altro.

<!-- en: 28b757ac7b -->
## Punti di ingresso

Per `onion`/`runScript`, il punto di ingresso è, nell'ordine: una classe esplicita con un metodo `main`; il metodo `main` della prima classe in alto; altrimenti la prima istruzione di primo livello. Le istruzioni di primo livello, le funzioni `def` e le dichiarazioni `val`/ `var` formano script impliciti; è disponibile `args: String[]`.

<!-- en: 884d62f8fd -->
### CLI automatica

Un `main` di primo livello i cui parametri sono di tipi convertibili da CLI (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, o un enum dello stesso modulo, letto per nome della costante) viene chiamato automaticamente con gli argomenti letti dalla riga di comando:

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void { ... }
// $ onion greet.on world --count 5 --loud
```

- Un parametro senza valore predefinito è posizionale. Uno con un valore predefinito diventa un flag `--name`, e uno `Boolean` un interruttore.
- Un nome in camelCase funziona anche in kebab-case: `makeSample` risponde a `--make-sample` e a `--makeSample`. Due parametri con lo stesso flag, come `parseURL` e `parseUrl`, sono **E0093**.
- I valori vengono convertiti nei tipi dichiarati. Un valore predefinito viene calcolato quando il flag manca. Un errore stampa una riga di utilizzo.
- Quando `main` restituisce un `Int`, quello è il codice di uscita. `onion run` e un jar impacchettato terminano con `1` per qualsiasi valore diverso da zero.
- Tutto ciò che segue il file dello script nella riga di comando di `onion` va allo script.

Altre due forme accettano array:

```onion
def main(args: String[]): void { ... }              // raw argv, unparsed
def main(cmd: String, files: String[]): void { ... } // scalar prefix + rest collector
```

- Un unico `String[]` riceve la riga di comando così com'è.
- Un `String[]` alla fine raccoglie tutti gli argomenti dopo quelli obbligatori.
- Entrambi si possono scrivere `List[String]`, e allora si riceve una lista.
- Uno `String[]` del genere in qualsiasi altra posizione, o con un valore predefinito, è **E0095**.

Una `List[T]` di qualsiasi tipo convertibile può stare anche accanto alle opzioni, in un `main` e in un `tool`:

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void { ... }
// $ onion index.on a.md b.md --tags x --tags y
```

- Senza valore predefinito prende tutti gli argomenti posizionali rimasti, che possono anche mancare. Deve essere l'ultimo parametro senza valore predefinito, altrimenti è **E0095** (`main`) o **E0081** (`tool`).
- Con un valore predefinito è un'opzione che si può ripetere. I valori indicati sostituiscono quello predefinito.

<!-- en: 5a3be1b8df -->
## File di classe

<!-- en: b146e05378 -->
### Nomi dei parametri e valori predefiniti

Una classe compilata conserva i nomi dei suoi parametri e i loro valori predefiniti. Una chiamata può indicare gli argomenti per nome e omettere quelli con un valore predefinito:

```onion
// geo.on, compiled first
record Endpoint(host: String, port: Int = 8080)
```

```onion
// use.on, run with the class files of geo.on
println(new Endpoint("a"))                  // Endpoint(host=a, port=8080)
println(new Endpoint("a").copy(port = 9))   // Endpoint(host=a, port=9)
```

È la libreria a calcolare il valore predefinito. Un valore predefinito modificato ha effetto senza ricompilare il programma che la usa.

<!-- en: 16d3742361 -->
### L'attributo OnionSignature

Una classe compilata conserva i suoi tipi che ammettono null. `T?` in un tipo di ritorno, un parametro, un campo o un argomento di tipo è ancora `T?` quando un'altra compilazione legge il file di classe.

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

Un descrittore della JVM e l'attributo `Signature` della JVM non possono esprimere `T?`. Perciò il compilatore scrive un attributo del file di classe chiamato `OnionSignature`:

- **Dove:** su un metodo, un costruttore o un campo.
- **Quando:** solo quando il tipo del membro contiene `?`. Gli altri membri non ricevono l'attributo.
- **Contenuto:** il testo della firma in UTF-8, che riempie l'intero attributo. Non contiene indici del constant pool.

Il testo è una versione, i due punti, poi il tipo del membro:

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

| Testo | Significato |
|------|---------|
| `?` prima di un tipo | ammette null (`T?`) |
| `Z B S C I J F D` | `Boolean Byte Short Char Int Long Float Double` |
| `V`, `N` | `void`, `Nothing` |
| `Lpkg/Outer$Inner;` | una classe, con il suo nome interno JVM |
| `<...>` dopo il nome di una classe | i suoi argomenti di tipo |
| `TName;` | una variabile di tipo; `!` prima di essa significa ristretta a non null |
| `[` | una dimensione di array |
| `*`, `+T`, `-T` | i caratteri jolly `?`, `? extends T`, `? super T` |

A parte `?`, `!` e `N`, questa è la grammatica di una firma JVM. `?I` è `Int?`.

| Dichiarazione | Testo dell'attributo |
|-------------|----------------|
| `def maybe(s: String): String?` | `1:(Ljava/lang/String;)?Ljava/lang/String;` |
| `def f(xs: List[String?], n: Int): Map[String, T?]?` | `1:(Ljava/util/List<?Ljava/lang/String;>;I)?Ljava/util/Map<Ljava/lang/String;?TT;>;` |
| `var note: String?` | `1:?Ljava/lang/String;` |

La versione è `1`. Una modifica che un lettore più vecchio non potrebbe capire riceve un nuovo numero.

**Regola di ripiego.** L'attributo dà i tipi del membro solo quando valgono tutte queste condizioni:

1. il testo si può analizzare e la sua versione è nota;
2. ogni classe e variabile di tipo al suo interno si risolve;
3. la sua cancellazione è uguale al descrittore del membro.

Altrimenti il membro viene letto dal suo descrittore e da `Signature`, esattamente come per una classe Java. Un attributo errato non fa mai fallire una compilazione.

Un file di classe di un compilatore Onion più vecchio non ha l'attributo. I suoi parametri che ammettono null si leggono ancora dall'annotazione di parametro `onion.internal.Nullable` scritta da quel compilatore.

<!-- en: 7713322f88 -->
## Avvisi

`--warn off|on|error` imposta il livello; `--Wno codes` sopprime avvisi specifici. Da notare: W0006 parametro non usato, W0012 letterale null che finisce in un tipo che non ammette null.

<!-- en: 38ff31d105 -->
## Limitazioni attuali

1. I generici vengono cancellati: non ci sono informazioni di tipo in esecuzione. Gli argomenti di tipo sono invarianti, e i caratteri jolly fanno le veci della varianza
2. L'ottimizzazione delle chiamate in coda copre l'autoricorsione diretta e mutua; non il CPS generale
3. Alcune diagnostiche vengono ancora segnalate più tardi del dovuto nella pipeline

Il compilatore mantiene lo standard «nessun crash, nessuna compilazione errata» con un fuzzer a mutazioni, un corpus di casi che riproducono crash e test di correttezza della generazione del codice. Se incontri comunque un crash o una compilazione errata, invia un esempio minimo che lo riproduca.

<!-- en: d521277095 -->
## Riferimento della grammatica

`docs/grammar.txt` abbozza la grammatica. Il parser è `src/main/onion-late/onion/compiler/parser/OnionFastParser.on`.

<!-- en: 56746b62df -->
## Prossimi passi

- [Libreria standard](stdlib.md) - Funzioni e classi predefinite
- [Architettura del compilatore](compiler-architecture.md) - Come funziona il compilatore
- [Esempi](../examples/overview.md) - Esempi di codice
