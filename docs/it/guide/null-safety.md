<!-- en: a8d8d8ed39 -->
# Sicurezza rispetto a null

Onion offre funzioni di sicurezza rispetto a null ispirate a Kotlin, che ti aiutano a evitare `NullPointerException` già in compilazione.

<!-- en: 13e59bea01 -->
## Tipi che ammettono null

Per impostazione predefinita i tipi di Onion non possono contenere `null`. Per ammettere `null`, usa il suffisso `?`:

```onion
// Non-nullable: not meant to hold null
val name: String = "Alice"
// val name: String = null  // W0012 warning — see "Null Literal Checking" below

// Nullable: can be null
val maybeName: String? = null  // OK
val anotherName: String? = "Bob"  // Also OK
```

Assegnare il letterale `null` a un tipo che non ammette null è un **avviso**, non un errore, così `null` resta utilizzabile dove è normale codice JVM, come in `val anything: Object = null`. Il compromesso, e come farne un errore nella tua build, è descritto in [Controllo del letterale null](#null-literal-checking-w0012).

<!-- en: c8678c83ac -->
### Compatibilità dei tipi

- Da `T` a `T?` è permesso (ampliamento)
- Da `T?` a `T` **non** è permesso (va gestito in modo esplicito)

```onion
val s: String = "hello"
val nullable: String? = s  // OK: String → String?

val maybeS: String? = "world"
// val nonNull: String = maybeS  // Compile error: String? → String
```

<!-- en: 9b752e24eb -->
## Operatore di chiamata sicura (`?.`)

L'operatore di chiamata sicura permette di accedere senza rischi a metodi o proprietà di un valore che può essere null. Se il valore è `null`, l'intera espressione restituisce `null` invece di lanciare un'eccezione.

<!-- en: 71bac31eb8 -->
### Uso di base

```onion
val s: String? = null
val upper: Object? = s?.toUpperCase()  // Returns null, no exception!

val s2: String? = "hello"
val upper2: Object? = s2?.toUpperCase()  // Returns "HELLO"
```

<!-- en: 80bcb9f4c4 -->
### Chiamate di metodo con argomenti

```onion
val s: String? = "hello world"
val sub: Object? = s?.substring(0, 5)  // Returns "hello"

val nullS: String? = null
val nullSub: Object? = nullS?.substring(0, 5)  // Returns null
```

<!-- en: 6b8bf7b61a -->
### Chiamata sicura su tipi che non ammettono null

Puoi usare `?.` anche su tipi che non ammettono null (ma è meno utile, perché non possono essere `null`):

```onion
val s: String = "hello"
val upper: Object? = s?.toUpperCase()  // Works, returns "HELLO"
```

<!-- en: 1923018995 -->
## Insieme all'operatore Elvis (`?:`)

L'operatore di chiamata sicura si abbina bene all'operatore Elvis per fornire valori predefiniti:

```onion
val name: String? = null

// If name is null, use "unknown"
val displayName: String = name ?: "unknown"

// Chain safe call with Elvis
val s: String? = null
val upper: String = s?.toUpperCase() ?: "DEFAULT"  // Returns "DEFAULT"

val s2: String? = "hello"
val upper2: String = s2?.toUpperCase() ?: "DEFAULT"  // Returns "HELLO"
```

<!-- en: e455a1c483 -->
### Elvis con primitivi che ammettono null

L'operatore Elvis funziona anche sui tipi *primitivi* che ammettono null. Il risultato è un primitivo già spacchettato, quindi si può assegnare direttamente a un `Int`, `Long`, `Double` e così via che non ammette null:

```onion
val n: Int? = null
val v: Int = n ?: -1        // -1

val m: Int? = 42
val w: Int = m ?: -1        // 42
```

Si abbina in modo naturale alla chiamata sicura di un metodo che restituisce un primitivo: la chiamata dà un `Integer?` impacchettato, e `?:` fornisce il primitivo di riserva quando il ricevente è `null`:

```onion
val s: String? = null
val len: Int = s?.length() ?: -1    // -1 (s is null)

val s2: String? = "hello"
val len2: Int = s2?.length() ?: -1  // 5
```

<!-- en: a7cf810943 -->
### Un valore di riserva di un altro tipo

Il valore e la sua riserva si accordano sul tipo che hanno in comune:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

val circles: Map[String, Circle] = [:]
val shape: Shape = circles["a"] ?: new Square(2)

val found: Option[Circle] = Option::none()
val other: Shape = found.getOrElse(new Square(2))
```

- `orElse`, `orElseGet`, `recover` e `recoverWith` fanno lo stesso, su un `Option`, un `Result`, un `Outcome` o un `Future`.
- Un letterale vuoto prende il tipo del valore: `m[key] ?: []` su una `Map[String, List[Int]]` è una `List[Int]`.
- Due tipi che hanno in comune solo `Object` sono un errore: E0001 per `?:`, E0005 per un metodo.

<!-- en: 68d181a7ae -->
### Elvis con un'espressione di controllo a destra

A destra di `?:` può stare qualsiasi espressione, comprese quelle di controllo come `throw` e `return`. Così `?:` è un modo conciso per fallire subito o uscire in anticipo quando manca un valore:

```onion
def firstName(s: String?): String {
  // If s is null, throw instead of producing a value
  val name: String = s ?: throw new RuntimeException("nil")
  return name
}

def lenOrDefault(s: String?, default: Int): Int {
  // If s is null, return early from the method
  val v: String = s ?: return default
  return v.length()
}
```

In un ciclo, `continue` salta un valore mancante e `break` termina il ciclo:

```onion
def total(prices: List[Int?]): Int {
  var sum = 0
  foreach p in prices {
    val price = p ?: continue
    sum += price
  }
  return sum
}
```

<!-- en: 52352b7af3 -->
## Controllare null con `if`

Puoi controllare `null` con normali istruzioni `if`:

```onion
val name: String? = getUserName()

if name != null {
  // Inside this block, we know name is not null
  println("Hello, " + name)
} else {
  println("Hello, guest")
}
```

<!-- en: b2942c4ee0 -->
### Condizioni negate

`!(cond)` scambia il ramo in cui il tipo si restringe, utile per lo stile con uscita anticipata:

```onion
def f(s: String?): String {
  if !(s != null) {
    return "nil"
  } else {
    return "n" + s.length()   // s narrowed to String here
  }
}

if !(o is String) { return "not a string" }
```

<!-- en: 6b01bf0b7b -->
### Smart cast sui campi che ammettono null

Un controllo di null restringe non solo le variabili locali, ma anche i campi immutabili (`val`) che ammettono null. Dentro un blocco `if field != null { ... }`, un campo `val` di tipo `T?` è trattato come `T`, quindi puoi chiamarne i metodi direttamente:

```onion
class Person {
  val name: String?
public:
  def this(name: String?) { this.name = name }
  def nameLength(): Int {
    if name != null {
      return name.length()   // name narrowed to String here
    } else {
      return -1
    }
  }
}

println(new Person("Alice").nameLength())  // 5
println(new Person(null).nameLength())     // -1
```

Un campo modificabile (`var`) **non** si restringe, perché il suo valore potrebbe cambiare tra il controllo e l'uso (se ci provi è E0041). Copialo prima in un `val` locale: le variabili locali si restringono sempre:

```onion
class Counter {
  var label: String?
public:
  def this(label: String?) { this.label = label }
  def show(): Int {
    val l = label            // snapshot into a local val
    if l != null {
      return l.length()      // l narrowed to String
    } else {
      return -1
    }
  }
}

println(new Counter("hi").show())   // 2
println(new Counter(null).show())   // -1
```

Anche una variabile **locale** modificabile (`var`) si restringe, purché non venga riassegnata tra il controllo e l'uso. Quindi un `var` assegnato una sola volta, o riassegnato solo altrove, si restringe dove serve:

```onion
def firstNonEmpty(lines: List[String]): String {
  var found: String? = null
  foreach line: String in lines {
    if found == null && line.length() > 0 {
      found = line
    }
  }
  if found != null {
    return found            // found (a var) narrowed to String here
  }
  return "(none)"
}
```

Dentro il ramo controllato il restringimento dura finché la variabile non viene riassegnata. Un'istruzione che potrebbe riassegnarla (un `if` annidato, un ciclo) lo interrompe per ciò che segue:

```onion
var shortest: String? = null
foreach s: String in words {
  if shortest == null {
    shortest = s
  } else {
    if shortest.length() > s.length() { shortest = s }   // narrowed in the condition
    // shortest is String? again here: the `if` above may have reassigned it
  }
}
```

Questo copre anche il tipico ciclo di lettura `while (line = next()) != null { ... }`, dove `line` è ristretta all'inizio del corpo del ciclo. Una riassegnazione *dopo* l'uso non annulla il restringimento, ma un `var` catturato da una closure continua ad ammettere null dentro la closure, che potrebbe essere eseguita dopo che la variabile è cambiata.

<!-- en: 8944988a39 -->
### Controllare un valore dentro un altro valore

Un controllo vale anche per un componente di un record e per un campo `val`, raggiunti attraverso valori che non possono cambiare:

```onion
record Address(city: String?)
record User(name: String, address: Address?)

def label(u: User): String {
  if u.address()?.city() != null {
    return u.address().city().toUpperCase()   // neither is null here
  }
  return "unknown"
}

println(label(new User("Ann", new Address("Oslo"))))   // OSLO
println(label(new User("Bob", null)))                  // unknown
```

- `x?.a() != null` dice anche che `x` non è null.
- `is` funziona allo stesso modo: dopo `if e.left() is Num`, `e.left()` è un `Num`.
- Il percorso parte da una variabile locale mai riassegnata, da `this` o da un `val` di primo livello.
- Un `var` lungo il percorso, o un metodo scritto da te, lo interrompe, perché la seconda lettura potrebbe essere diversa. Metti il valore in un `val` e controlla quello.

<!-- en: 4078164b5b -->
### Dove un controllo di null restringe

Un controllo di null restringe ovunque il flusso di controllo garantisca che il valore non è null, non solo nel ramo `then` di un `if`. Tutti questi casi restringono `x`:

```onion
if x != null && x.length() > 0 { ... }   // right operand of && (x is non-null there)
val ok = x == null || x.length() == 0    // right operand of || (x is non-null when the left is false)
while x != null { x.length() }           // while body (runs only when x != null)
for var i: Int = 0; x != null; i = i + 1 { x.length() }   // for body, same reason
v match { case s if s != null => s.length() ... }        // a case body, guarded by its `if`
```

Il restringimento in `while`/`for` segue il flusso, quindi il tipico ciclo che avanza un puntatore funziona: un uso *prima* dell'avanzamento è ristretto, e la riassegnazione lo annulla da quel punto:

```onion
var cur: Node? = head
while cur != null {
  visit(cur.value)   // cur narrowed to Node here
  cur = cur.next     // advance; narrowing cleared past this point
}
```

Una guardia `if x == null || cond { return }` restringe `x` nel percorso che prosegue: dopo un'uscita anticipata, `x` non è null.

<!-- en: 80f3035ead -->
## Tipo di ritorno delle chiamate sicure

Il tipo di una chiamata sicura ammette sempre null (`T?`), perché può restituire `null` quando il valore di partenza è `null`:

```onion
val s: String? = "hello"

// toUpperCase() returns String, but s?.toUpperCase() returns String?
val upper: Object? = s?.toUpperCase()
```

I tipi di ritorno primitivi vengono impacchettati (per esempio, `Int` diventa `Integer?`):

```onion
val s: String? = "hello"
val len: Object? = s?.length()  // Returns boxed Integer (5), not primitive int
```

<!-- en: b60765a699 -->
## Esempio completo

```onion
class Main {
public:
  static def main(args: String[]): void {
    // Nullable type declaration
    val maybeString: String? = null
    println("maybeString is null: " + (maybeString == null))

    val definiteString: String? = "hello"
    println("definiteString is null: " + (definiteString == null))

    // Safe call returns nullable result
    val upper: Object? = definiteString?.toUpperCase()
    if upper != null {
      println("Upper: " + upper)
    }

    // Safe call on null returns null
    val nullResult: Object? = maybeString?.toUpperCase()
    if nullResult == null {
      println("nullResult is null as expected")
    }

    // Safe call with arguments
    val sub: Object? = definiteString?.substring(0, 3)
    if sub != null {
      println("Substring: " + sub)
    }
  }
}
```

Output:
```
maybeString is null: true
definiteString is null: false
Upper: HELLO
nullResult is null as expected
Substring: hel
```

<!-- en: 91bed560e6 -->
## Buone pratiche

1. **Preferisci i tipi che non ammettono null** - Usa `T?` solo quando `null` è un valore che ha un significato
2. **Usa `?.` per le catene** - Evita controlli di null annidati con catene di chiamate sicure
3. **Fornisci valori predefiniti con `?:`** - Usa l'operatore Elvis per dare valori sensati
4. **Controlla presto** - Verifica gli input che possono essere null all'ingresso delle funzioni

<!-- en: 8795fd3e66 -->
## Confronto con altri linguaggi

| Funzionalità | Onion | Kotlin | Java |
|---------|-------|--------|------|
| Tipo che ammette null | `T?` | `T?` | `@Nullable T` |
| Chiamata sicura | `?.` | `?.` | N/A |
| Indicizzazione sicura | `?[i]` | N/A | N/A |
| Operatore Elvis | `?:` | `?:` | N/A |
| Asserzione di non null | `!!` | `!!` | N/A |

<!-- en: c277914bf8 -->
## Controllo del letterale null (W0012)

Assegnare il letterale `null` a un tipo che non ammette null dà un avviso:

```onion
val s: String = null     // W0012: declare as String? or avoid null
val ok: String? = null   // fine
```

L'avviso riguarda dichiarazioni, assegnazioni, argomenti e valori restituiti. Trasformalo in errore con `--warn error`, oppure disattivalo con `--Wno null-to-non-nullable`.

Le API Java non vengono controllate, perché il compilatore non sa se ammettono null:

- Un valore restituito da un metodo Java.
- Un argomento `null` a un metodo Java: `String::format("%s", null)` e `Http::encodeUrl(null)` non danno avvisi.
- Fa eccezione il parametro che è l'argomento di tipo del ricevente: `xs.add(null)` su una `List[String]` dà un avviso, perché `String` lo hai scelto tu. Quando quell'argomento di tipo è un primitivo, è un errore (E0000) e non un avviso: `xs.add(null)` su una `List[Int]`, `f(null)` su una `(Int) -> T`. Un `Int` non è mai null; per conservare `null`, scrivi l'argomento di tipo come `Int?` (`List[Int?]`).

Un metodo scritto in Onion dà un avviso, anche quando è stato compilato a parte (i `tests/` di un progetto che chiamano `src/`, o il jar di una libreria Onion).

<!-- en: db52893ae6 -->
### Perché un avviso e non un errore

Il valore scritto qui è sicuramente `null` già in compilazione, quindi usarlo più avanti porta di certo a una `NullPointerException`: un errore sembrerebbe migliore. È un avviso perché `null` è anche un valore *legittimo* in vari punti coperti dallo stesso controllo:

- `val anything: Object = null`, che è normale codice JVM.
- Un campo o una variabile locale il cui tipo è una semplice variabile di tipo `T`, dove `null` è l'unico valore disponibile senza un'istanza (vedi issue #283).

Si è provato a farne un errore, e l'idea è stata scartata: si rompevano 23 test in 12 suite, quasi tutti usi legittimi come quelli sopra e non NPE nascoste. Se il tuo codice non ha casi del genere, `--warn error` dà alla tua build il comportamento rigoroso senza imporlo all'interoperabilità con Java.

Se vuoi il rigore solo dove conta di più, tieni `null` fuori dalle *dichiarazioni* che non ammettono null (`val s: String = null`), perché è quella la forma che diventa poi una NPE a sorpresa, e riservalo agli argomenti di API la cui documentazione dice che lo accettano.

<!-- en: 9114c028bc -->
## `==` sui tipi che ammettono null è un'uguaglianza di valore sicura

`==` è **uguaglianza di valore** (equivale a `java.util.Objects.equals`) anche quando un operando può essere null. Due null sono uguali, un solo null è diverso, e in ogni altro caso gli operandi si confrontano con `equals`. **Non serve controllare prima null:**

```onion
def compute(): String? = null

class Test {
public:
  static def main(args: String[]): void {
    val a: String? = compute()
    if a == "expected" { println("match") } else { println("no match") }
  }
}
```

Output:
```
no match
```

Vale anche quando il tipo non dice `?`. Una `Map` dà `null` per una chiave assente, e lo stesso può fare un metodo Java:

```onion
val ages: Map[String, Int] = ["ann": 30]
println(ages["bob"] == 30)        // false
println(ages["bob"] != 30)        // true
```

Usa `===` quando ti serve l'identità del riferimento invece dell'uguaglianza di valore.

<!-- en: 8ead6d8f65 -->
## Indicizzazione sicura (`?[]`) e asserzione di non null (`!!`)

`xs?[i]` indicizza un ricevente che ammette null: dà null quando `xs` è null, altrimenti l'elemento (con il tipo ampliato per ammettere null). Funziona con array, `List` e mappe, e si concatena con `?.`:

```onion
val xs: List[String]? = loadOrNull()
val first = xs?[0]
val rest = xs?[1..]       // a slice works the same way
val len = names?[0]?.length()
```

`expr!!` afferma che il valore non è null: il tipo statico perde un livello di null, e se il valore in realtà è null viene lanciata una `NullPointerException` in quel punto. Preferisci `?.`, `?:` o un controllo di null; usa `!!` quando ne sai più del sistema dei tipi:

```onion
val s: String? = definitelyThere()
println(s!!.length())
```

<!-- en: 79d0d76a16 -->
## Generici che distinguono null

I parametri di tipo si comportano rispetto a null come quelli di Kotlin.

<!-- en: 0c5f5f41e0 -->
### Il semplice `[T]` comprende i tipi che ammettono null

Un parametro di tipo dichiarato senza limite accetta come argomenti sia `String` sia `String?`:

```onion
class Box[T] {
  val item: T
public:
  def this(item: T) { this.item = item }
  def get(): T { return this.item }
}

val maybe: String? = null
val box = new Box[String?](maybe)   // OK: T := String?
val out: String? = box.get()
```

Poiché `T` può diventare un tipo che ammette null, nel corpo generico non si possono usare direttamente i membri di un valore di tipo `T` (E0057):

```onion
def show(): String {
  return this.item.toString()       // E0057: item may be null
}
```

Usa la chiamata sicura, l'operatore Elvis o un controllo di null, cioè gli stessi strumenti che valgono per `T?`:

```onion
def safe(): String? { return this.item?.toString() }
def fallback(): String { return (this.item ?: "fb").toString() }
def checked(): String {
  val it = this.item
  if it != null { return it.toString() } else { return "<null>" }
}
```

<!-- en: a44d492030 -->
### `[T extends B]` mantiene T non null

Dichiarare un limite restringe il parametro ai tipi che non ammettono null: gli argomenti di tipo che ammettono null sono rifiutati, e nel corpo i valori di `T` si usano liberamente:

```onion
class Sorted[T extends Comparable] {
  val item: T
public:
  def this(item: T) { this.item = item }
  def show(): String { return this.item.toString() }  // OK
}

new Sorted[String]("ok")      // OK
new Sorted[String?](maybe)    // E0000: String? does not satisfy the bound
```

Vale anche per `[T extends Object]`: a differenza del semplice `[T]`, rifiuta gli argomenti che ammettono null.

<!-- en: 7c8dbbb534 -->
### `[T extends B?]` ha un limite ma ammette di nuovo null

```onion
class Cache[T extends Comparable?] { ... }   // accepts String and String?
```

<!-- en: 9a1ed86a39 -->
### Inferenza

L'inferenza degli argomenti di tipo sceglie tipi che ammettono null quando gli argomenti lo richiedono, e unisce i casi misti:

```onion
static def first[T](a: T, b: T): T { return a }

first(maybe, "solid")   // T := String?  (String? + String merge)
```

Le variabili di tipo delle classi Java sono parametri *di piattaforma*: non si sa se ammettono null, quindi accettano argomenti che lo ammettono e restano utilizzabili direttamente (come i valori Java in ogni altro punto).

<!-- en: ca7fb99e77 -->
### Spacchettare un valore che può essere null (W0015)

Spacchettare un null in `Int` lancia un'eccezione, quindi c'è un avviso, a meno che sia stato Onion a creare il valore o la collezione da cui è stato letto:

```onion
def f(n: Int): Int = n
val made = [1, 2]
val java = Arrays::asList(new Integer[2])   // holds two nulls

f(made[0])          // no warning
f(java[0])          // W0015: Java made the list
f(["a": 1]["b"])    // W0015: a lookup that finds nothing is null
```

Risolvi con un valore predefinito o con un controllo:

```onion
f(java[0] ?: 0)
val n = java[0]
if n != null { f(n) }
```

- Danno sempre un avviso le ricerche che rispondono null per «qui non c'è niente» (`map[k]`, `Map.get`, `Deque.poll()`).
- La lettura di un elemento (`xs[i]`, `List.get`, `Iterator.next`, `Map.Entry.getValue`) dipende dalla collezione. Un'annotazione di tipo non lo cambia: `val l: List[Int] = Arrays::asList(..)` è sempre una lista creata da Java.
- Un parametro, un campo o il risultato di un metodo dichiarato `List[Int]` è considerato affidabile quando ne leggi direttamente un elemento. Controlla una lista Java prima di passarla ad altri.
- Un controllo vale per una variabile locale. Leggi prima in un `val` un campo o un `var` di primo livello.
- `xs.add(null)` su una `List[Int]` non si compila. Il codice Java che riceve la lista può comunque metterci un null, e una lettura da `xs` non avvisa di questo.

<!-- en: f39894bfc6 -->
### Chiamate di libreria che possono restituire null

Una chiamata della libreria standard che risponde null per «qui non c'è niente» ha un tipo che ammette null. Usarne il risultato senza controllo è E0070:

```onion
def agent(req: Server.Request): String = req.header("User-Agent") ?: "unknown"

def port(config: Object): Int = Json::getInt(config, "port") ?: 8080
```

| È null quando | Chiamate |
|---|---|
| l'intestazione, l'opzione o il percorso manca | `header(name)` di una richiesta o risposta del server, `option(name)` di `Args`, `Config::get` |
| la chiave manca o contiene un altro tipo | `Json::get`, `getString`, `getInt` e gli altri metodi di lettura, `asObject`, `asArray` |
| il testo non si può analizzare | `Json::parseOrNull`, `Yaml::parseOrNull`, `Toml::parseOrNull`, `Xml::parseOrNull` |
| non c'è altro da leggere | `readLine()` di `Net`, `receive()` e `receiveTimeout(n)` di un canale |
| non c'è nessun valore | `orNull()`, `minOrNull()`, `maxOrNull()`, e `asString()` e `raw()` di un `Json::value` |

`Json::parse` ha il semplice tipo `Object`, anche se il documento `null` dà come risultato null.

<!-- en: d073f7005b -->
## Passi successivi

- [Flusso di controllo](control-flow.md) - if, while, for, match
- [Funzioni](functions.md) - Definizioni di funzioni e lambda
- [Variabili e tipi](variables-and-types.md) - Panoramica del sistema dei tipi
