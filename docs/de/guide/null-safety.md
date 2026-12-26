<!-- en: a8d8d8ed39 -->
# Null-Sicherheit

Onion bietet von Kotlin inspirierte Null-Sicherheit, mit der Sie eine `NullPointerException` schon beim Kompilieren vermeiden.

<!-- en: 13e59bea01 -->
## Nullbare Typen

Typen in Onion können standardmäßig kein `null` enthalten. Mit dem Suffix `?` erlauben Sie es:

```onion
// Non-nullable: not meant to hold null
val name: String = "Alice"
// val name: String = null  // W0012 warning — see "Null Literal Checking" below

// Nullable: can be null
val maybeName: String? = null  // OK
val anotherName: String? = "Bob"  // Also OK
```

Wird das Literal `null` einem nicht nullbaren Typ zugewiesen, ist das eine **Warnung** und kein Fehler. So bleibt `null` dort verwendbar, wo es gewöhnlicher JVM-Code ist, etwa bei `val anything: Object = null`. Die Abwägung dahinter und wie Sie daraus im eigenen Build einen Fehler machen, steht unter [Prüfung des Literals null](#null-literal-checking-w0012).

<!-- en: c8678c83ac -->
### Typkompatibilität

- Von `T` nach `T?` ist erlaubt (Erweiterung)
- Von `T?` nach `T` ist **nicht** erlaubt (muss ausdrücklich behandelt werden)

```onion
val s: String = "hello"
val nullable: String? = s  // OK: String → String?

val maybeS: String? = "world"
// val nonNull: String = maybeS  // Compile error: String? → String
```

<!-- en: 9b752e24eb -->
## Operator für sichere Aufrufe (`?.`)

Mit dem Operator für sichere Aufrufe greifen Sie gefahrlos auf Methoden oder Eigenschaften eines nullbaren Werts zu. Ist das Ziel `null`, ergibt der ganze Ausdruck `null`, statt eine Exception zu werfen.

<!-- en: 71bac31eb8 -->
### Einfache Verwendung

```onion
val s: String? = null
val upper: Object? = s?.toUpperCase()  // Returns null, no exception!

val s2: String? = "hello"
val upper2: Object? = s2?.toUpperCase()  // Returns "HELLO"
```

<!-- en: 80bcb9f4c4 -->
### Methodenaufrufe mit Argumenten

```onion
val s: String? = "hello world"
val sub: Object? = s?.substring(0, 5)  // Returns "hello"

val nullS: String? = null
val nullSub: Object? = nullS?.substring(0, 5)  // Returns null
```

<!-- en: 6b8bf7b61a -->
### Sicherer Aufruf bei nicht nullbaren Typen

`?.` geht auch bei nicht nullbaren Typen (ist dort aber weniger nützlich, da sie nicht `null` sein können):

```onion
val s: String = "hello"
val upper: Object? = s?.toUpperCase()  // Works, returns "HELLO"
```

<!-- en: 1923018995 -->
## Kombination mit dem Elvis-Operator (`?:`)

Der sichere Aufruf passt gut zum Elvis-Operator, um Vorgabewerte zu liefern:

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
### Elvis mit nullbaren primitiven Typen

Der Elvis-Operator funktioniert auch mit nullbaren *primitiven* Typen. Das Ergebnis ist ein ausgepackter primitiver Wert und lässt sich direkt einem nicht nullbaren `Int`, `Long`, `Double` usw. zuweisen:

```onion
val n: Int? = null
val v: Int = n ?: -1        // -1

val m: Int? = 42
val w: Int = m ?: -1        // 42
```

Das ergänzt sich gut mit dem sicheren Aufruf einer Methode, die einen primitiven Wert liefert: Der Aufruf ergibt ein verpacktes `Integer?`, und `?:` liefert den primitiven Ersatzwert, wenn der Empfänger `null` ist:

```onion
val s: String? = null
val len: Int = s?.length() ?: -1    // -1 (s is null)

val s2: String? = "hello"
val len2: Int = s2?.length() ?: -1  // 5
```

<!-- en: a7cf810943 -->
### Ein Ersatzwert von anderem Typ

Der Wert und sein Ersatz einigen sich auf den gemeinsamen Typ:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

val circles: Map[String, Circle] = [:]
val shape: Shape = circles["a"] ?: new Square(2)

val found: Option[Circle] = Option::none()
val other: Shape = found.getOrElse(new Square(2))
```

- `orElse`, `orElseGet`, `recover` und `recoverWith` tun dasselbe bei `Option`, `Result`, `Outcome` oder `Future`.
- Ein leeres Literal übernimmt den Typ des Werts: `m[key] ?: []` bei einer `Map[String, List[Int]]` ist eine `List[Int]`.
- Zwei Typen, die nur `Object` gemeinsam haben, sind ein Fehler: E0001 bei `?:`, E0005 bei einer Methode.

<!-- en: 68d181a7ae -->
### Elvis mit einem Kontrollausdruck auf der rechten Seite

Rechts von `?:` darf jeder Ausdruck stehen, auch Kontrollflussausdrücke wie `throw` und `return`. Damit können Sie knapp formulieren, dass bei einem fehlenden Wert sofort ein Fehler ausgelöst oder früh zurückgekehrt wird:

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

In einer Schleife überspringt `continue` einen fehlenden Wert, und `break` beendet die Schleife:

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
## Prüfung auf null mit `if`

Auf `null` prüfen Sie mit gewöhnlichen `if`-Anweisungen:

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
### Negierte Bedingungen

`!(cond)` vertauscht, in welchem Zweig der Typ eingeengt wird. Das ist beim frühen Verlassen nützlich:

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
### Smart Casts bei nullbaren Feldern

Eine Prüfung auf null engt nicht nur lokale Variablen ein, sondern auch unveränderliche (`val`) nullbare Felder. In einem Block `if field != null { ... }` wird ein `val`-Feld vom Typ `T?` als `T` behandelt, sodass Sie seine Methoden direkt aufrufen können:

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

Ein veränderliches Feld (`var`) wird **nicht** eingeengt, weil sich sein Wert zwischen Prüfung und Verwendung ändern könnte (E0041, wenn Sie es versuchen). Übernehmen Sie es zuerst in ein lokales `val`; lokale Variablen werden immer eingeengt:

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

Auch eine veränderliche (`var`) **lokale Variable** wird eingeengt, solange sie zwischen Prüfung und Verwendung nicht neu zugewiesen wird. Ein `var`, das Sie nur einmal oder nur an anderer Stelle zuweisen, ist also dort eingeengt, wo es darauf ankommt:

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

Im geprüften Zweig hält die Einengung, bis die Variable neu zugewiesen wird. Eine Anweisung, die sie neu zuweisen könnte (ein verschachteltes `if`, eine Schleife), beendet sie für alles Folgende:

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

Das gilt auch für die übliche Leseschleife `while (line = next()) != null { ... }`, in der `line` am Anfang des Rumpfs eingeengt ist. Eine Neuzuweisung *nach* der Verwendung hebt die Einengung nicht auf. Ein von einer Closure eingefangenes `var` bleibt in der Closure jedoch nullbar, da sie erst laufen kann, nachdem sich die Variable geändert hat.

<!-- en: 8944988a39 -->
### Einen Wert in einem anderen Wert prüfen

Eine Prüfung gilt auch für eine Komponente eines Records und für ein `val`-Feld, wenn der Weg dorthin über Werte führt, die sich nicht ändern können:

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

- `x?.a() != null` sagt auch, dass `x` nicht null ist.
- `is` funktioniert genauso: Nach `if e.left() is Num` ist `e.left()` ein `Num`.
- Der Weg beginnt bei einer lokalen Variable, der nie neu zugewiesen wird, bei `this` oder bei einem `val` auf oberster Ebene.
- Ein `var` auf dem Weg oder eine selbst geschriebene Methode beendet ihn, weil das zweite Lesen etwas anderes ergeben kann. Speichern Sie den Wert in einem `val` und prüfen Sie diesen.

<!-- en: 4078164b5b -->
### Wo eine Prüfung auf null einengt

Eine Prüfung auf null engt überall dort ein, wo der Kontrollfluss garantiert, dass der Wert nicht null ist, nicht nur im `then`-Zweig eines `if`. All das engt `x` ein:

```onion
if x != null && x.length() > 0 { ... }   // right operand of && (x is non-null there)
val ok = x == null || x.length() == 0    // right operand of || (x is non-null when the left is false)
while x != null { x.length() }           // while body (runs only when x != null)
for var i: Int = 0; x != null; i = i + 1 { x.length() }   // for body, same reason
v match { case s if s != null => s.length() ... }        // a case body, guarded by its `if`
```

Die Einengung bei `while`/`for` folgt dem Ablauf, daher funktioniert die übliche Schleife, die einen Zeiger weitersetzt: Eine Verwendung *vor* dem Weitersetzen ist eingeengt, und die Neuzuweisung hebt das ab dieser Stelle auf:

```onion
var cur: Node? = head
while cur != null {
  visit(cur.value)   // cur narrowed to Node here
  cur = cur.next     // advance; narrowing cleared past this point
}
```

Die Absicherung `if x == null || cond { return }` engt `x` auf dem weiterlaufenden Pfad ein. Nach einer solchen frühen Rückkehr ist `x` also nicht null.

<!-- en: 80f3035ead -->
## Rückgabetyp sicherer Aufrufe

Der Rückgabetyp eines sicheren Aufrufs ist immer nullbar (`T?`), da er `null` liefern kann, wenn das Ziel `null` ist:

```onion
val s: String? = "hello"

// toUpperCase() returns String, but s?.toUpperCase() returns String?
val upper: Object? = s?.toUpperCase()
```

Primitive Rückgabetypen werden verpackt (z. B. wird `Int` zu `Integer?`):

```onion
val s: String? = "hello"
val len: Object? = s?.length()  // Returns boxed Integer (5), not primitive int
```

<!-- en: b60765a699 -->
## Vollständiges Beispiel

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

Ausgabe:
```
maybeString is null: true
definiteString is null: false
Upper: HELLO
nullResult is null as expected
Substring: hel
```

<!-- en: 91bed560e6 -->
## Empfehlungen

1. **Nicht nullbare Typen bevorzugen** - Verwenden Sie `T?` nur, wenn `null` ein sinnvoller Wert ist
2. **`?.` für Ketten verwenden** - Vermeiden Sie verschachtelte Prüfungen auf null durch Ketten sicherer Aufrufe
3. **Vorgabewerte mit `?:` liefern** - Geben Sie mit dem Elvis-Operator sinnvolle Vorgabewerte an
4. **Früh prüfen** - Prüfen Sie nullbare Eingaben an den Grenzen Ihrer Funktionen

<!-- en: 8795fd3e66 -->
## Vergleich mit anderen Sprachen

| Merkmal | Onion | Kotlin | Java |
|---------|-------|--------|------|
| Nullbarer Typ | `T?` | `T?` | `@Nullable T` |
| Sicherer Aufruf | `?.` | `?.` | N/A |
| Sicherer Indexzugriff | `?[i]` | N/A | N/A |
| Elvis-Operator | `?:` | `?:` | N/A |
| Zusicherung „nicht null“ | `!!` | `!!` | N/A |

<!-- en: c277914bf8 -->
## Prüfung des Literals null (W0012)

Die Zuweisung des Literals `null` an einen nicht nullbaren Typ führt zu einer Warnung:

```onion
val s: String = null     // W0012: declare as String? or avoid null
val ok: String? = null   // fine
```

Die Warnung gilt für Deklarationen, Zuweisungen, Argumente und Rückgaben. Mit `--warn error` machen Sie daraus einen Fehler, mit `--Wno null-to-non-nullable` schalten Sie sie ab.

Java-APIs werden nicht geprüft, weil der Compiler nicht weiß, ob sie null zulassen:

- Ein Wert, den eine Java-Methode zurückgibt.
- Ein `null`-Argument für eine Java-Methode: `String::format("%s", null)` und `Http::encodeUrl(null)` lösen keine Warnung aus.
- Ausgenommen ist der Fall, dass der Parameter das eigene Typargument des Empfängers ist: `xs.add(null)` bei einer `List[String]` löst eine Warnung aus, weil Sie dort `String` gewählt haben. Ist dieses Typargument primitiv, ist es ein Fehler (E0000) und keine Warnung: `xs.add(null)` bei einer `List[Int]`, `f(null)` bei einem `(Int) -> T`. Ein `Int` ist nie null; um `null` abzulegen, schreiben Sie das Typargument als `Int?` (`List[Int?]`).

Eine in Onion geschriebene Methode löst eine Warnung aus, auch wenn sie getrennt kompiliert wurde (`tests/` eines Projekts ruft `src/` auf, oder das Jar einer Onion-Bibliothek).

<!-- en: db52893ae6 -->
### Warum eine Warnung und kein Fehler

Vom hier geschriebenen Wert ist statisch bekannt, dass er `null` ist. Eine spätere Dereferenzierung ergibt also garantiert eine `NullPointerException`, und ein Fehler schiene eindeutig besser. Es ist eine Warnung, weil `null` an mehreren Stellen, die dieselbe Prüfung abdeckt, auch ein *legitimer* Wert ist:

- `val anything: Object = null`, was gewöhnlicher JVM-Code ist.
- Ein Feld oder eine lokale Variable, deren Typ eine unbeschränkte Typvariable `T` ist. Ohne Instanz ist `null` dort der einzige verfügbare Wert (siehe Issue #283).

Ein Fehler wurde ausprobiert und verworfen: 23 Tests in 12 Suiten schlugen fehl, fast alle davon legitime Verwendungen wie die obigen und keine verborgenen NPEs. Enthält Ihr eigener Code keine solchen Fälle, liefert `--warn error` das strenge Verhalten für Ihren Build, ohne es dem Zusammenspiel mit Java aufzuzwingen.

Wollen Sie die Strenge nur dort, wo sie am meisten zählt, halten Sie `null` aus nicht nullbaren *Deklarationen* heraus (`val s: String = null`), denn genau diese Form wird später zur überraschenden NPE. Verwenden Sie es nur als Argument für APIs, die es laut Dokumentation annehmen.

<!-- en: 9114c028bc -->
## `==` bei nullbaren Typen ist null-sichere Wertgleichheit

`==` ist **Wertgleichheit** (entspricht `java.util.Objects.equals`), auch wenn ein Operand statisch nullbar ist. Sind beide null, sind sie gleich; ist nur einer null, sind sie ungleich; sonst werden sie mit `equals` verglichen. **Eine vorherige Prüfung auf null ist nicht nötig:**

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

Ausgabe:
```
no match
```

Dasselbe gilt, wenn der Typ kein `?` trägt. Eine `Map` liefert `null` für einen fehlenden Schlüssel, und eine Java-Methode kann das ebenso tun:

```onion
val ages: Map[String, Int] = ["ann": 30]
println(ages["bob"] == 30)        // false
println(ages["bob"] != 30)        // true
```

Verwenden Sie `===`, wenn Sie Referenzidentität statt Wertgleichheit brauchen.

<!-- en: 8ead6d8f65 -->
## Sicherer Indexzugriff (`?[]`) und Zusicherung „nicht null“ (`!!`)

`xs?[i]` greift per Index auf einen nullbaren Empfänger zu: null, wenn `xs` null ist, sonst das Element (zu nullbar erweitert). Das geht mit Arrays, `List` und Maps und lässt sich mit `?.` verketten:

```onion
val xs: List[String]? = loadOrNull()
val first = xs?[0]
val rest = xs?[1..]       // a slice works the same way
val len = names?[0]?.length()
```

`expr!!` sichert zu, dass der Wert nicht null ist: Der statische Typ verliert eine Stufe der Nullbarkeit, und ist der Wert tatsächlich null, wird an dieser Stelle eine `NullPointerException` geworfen. Bevorzugen Sie `?.`, `?:` oder eine Prüfung auf null; verwenden Sie `!!`, wenn Sie es besser wissen als das Typsystem:

```onion
val s: String? = definitelyThere()
println(s!!.length())
```

<!-- en: 79d0d76a16 -->
## Generische Typen und Nullbarkeit

Typparameter verhalten sich zur Nullbarkeit genauso wie in Kotlin.

<!-- en: 0c5f5f41e0 -->
### Ein unbeschränktes `[T]` umfasst nullbare Typen

Ein ohne Schranke deklarierter Typparameter nimmt sowohl `String` als auch `String?` als Typargument an:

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

Weil `T` ein nullbarer Typ sein kann, lassen sich Werte vom Typ `T` im generischen Rumpf nicht direkt dereferenzieren (E0057):

```onion
def show(): String {
  return this.item.toString()       // E0057: item may be null
}
```

Verwenden Sie den sicheren Aufruf, den Elvis-Operator oder eine Prüfung auf null, also dieselben Mittel wie bei `T?`:

```onion
def safe(): String? { return this.item?.toString() }
def fallback(): String { return (this.item ?: "fb").toString() }
def checked(): String {
  val it = this.item
  if it != null { return it.toString() } else { return "<null>" }
}
```

<!-- en: a44d492030 -->
### `[T extends B]` hält T nicht nullbar

Eine Schranke beschränkt den Parameter auf nicht nullbare Typen: Nullbare Typargumente werden abgelehnt, und Werte vom Typ `T` lassen sich im Rumpf frei dereferenzieren:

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

Das gilt auch für `[T extends Object]`: Anders als ein unbeschränktes `[T]` lehnt es nullbare Argumente ab.

<!-- en: 7c8dbbb534 -->
### `[T extends B?]` lässt null trotz Schranke wieder zu

```onion
class Cache[T extends Comparable?] { ... }   // accepts String and String?
```

<!-- en: 9a1ed86a39 -->
### Typableitung

Die Ableitung von Typargumenten wählt nullbare Typen, wenn die Argumente es verlangen, und führt gemischte Nullbarkeit zusammen:

```onion
static def first[T](a: T, b: T): T { return a }

first(maybe, "solid")   // T := String?  (String? + String merge)
```

Typvariablen aus Java-Klassen sind *Plattform*-Parameter: Ihre Nullbarkeit ist unbekannt, daher nehmen sie nullbare Argumente an und bleiben dereferenzierbar (so wie Java-Werte auch sonst behandelt werden).

<!-- en: ca7fb99e77 -->
### Einen Wert auspacken, der null sein kann (W0015)

Ein null in ein `Int` auszupacken wirft eine Exception. Deshalb gibt es eine Warnung, sofern nicht Onion den Wert oder die Collection erzeugt hat, aus der er gelesen wurde:

```onion
def f(n: Int): Int = n
val made = [1, 2]
val java = Arrays::asList(new Integer[2])   // holds two nulls

f(made[0])          // no warning
f(java[0])          // W0015: Java made the list
f(["a": 1]["b"])    // W0015: a lookup that finds nothing is null
```

Klären Sie das mit einem Vorgabewert oder einer Prüfung:

```onion
f(java[0] ?: 0)
val n = java[0]
if n != null { f(n) }
```

- Immer mit Warnung: ein Nachschlagen, das für „nichts da“ null liefert (`map[k]`, `Map.get`, `Deque.poll()`).
- Beim Lesen eines Elements (`xs[i]`, `List.get`, `Iterator.next`, `Map.Entry.getValue`) kommt es auf die Collection an. Eine Typangabe ändert daran nichts: `val l: List[Int] = Arrays::asList(..)` bleibt eine von Java erzeugte Liste.
- Einem als `List[Int]` deklarierten Parameter, Feld oder Methodenergebnis wird vertraut, wenn ein Element direkt daraus gelesen wird. Prüfen Sie eine Java-Liste, bevor Sie sie weitergeben.
- Bei einer lokalen Variablen genügt eine Prüfung. Lesen Sie ein Feld oder ein `var` der obersten Ebene zuerst in ein `val`.
- `xs.add(null)` bei einer `List[Int]` lässt sich nicht kompilieren. Java-Code, der die Liste erhält, kann trotzdem ein null hineinlegen, und beim Lesen aus `xs` wird davor nicht gewarnt.

<!-- en: f39894bfc6 -->
### Bibliotheksaufrufe, die null liefern können

Ein Aufruf der Standardbibliothek, der für „nichts da“ null liefert, hat einen nullbaren Typ. Sein Ergebnis ungeprüft zu verwenden ist E0070:

```onion
def agent(req: Server.Request): String = req.header("User-Agent") ?: "unknown"

def port(config: Object): Int = Json::getInt(config, "port") ?: 8080
```

| Null, wenn | Aufrufe |
|---|---|
| Header, Option oder Pfad fehlt | `header(name)` einer Serveranfrage oder einer Antwort, `option(name)` von `Args`, `Config::get` |
| der Schlüssel fehlt oder einen anderen Typ enthält | `Json::get`, `getString`, `getInt` und die übrigen Lesemethoden, `asObject`, `asArray` |
| der Text sich nicht parsen lässt | `Json::parseOrNull`, `Yaml::parseOrNull`, `Toml::parseOrNull`, `Xml::parseOrNull` |
| es nichts mehr zu lesen gibt | `readLine()` von `Net`, `receive()` und `receiveTimeout(n)` eines Kanals |
| es keinen Wert gibt | `orNull()`, `minOrNull()`, `maxOrNull()`, `asString()` und `raw()` eines `Json::value` |

`Json::parse` hat schlicht den Typ `Object`, obwohl das Dokument `null` zu null geparst wird.

<!-- en: d073f7005b -->
## Nächste Schritte

- [Kontrollfluss](control-flow.md) - if, while, for, match
- [Funktionen](functions.md) - Funktionsdefinitionen und Lambdas
- [Variablen und Typen](variables-and-types.md) - Überblick über das Typsystem
