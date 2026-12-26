<!-- en: 1f23c807b4 -->
# Umstieg auf 1.0

Onion räumt Syntax und Bibliothek vor 1.0 auf, solange es noch wenig kostet, ein paar Programme zu brechen. Diese Seite nennt jede solche Änderung und was Sie stattdessen schreiben.

Nach 1.0 hält Onion ein Versprechen: Ein Programm, das sich mit 1.x kompilieren lässt, lässt sich auch mit späteren 1.x-Versionen kompilieren und bedeutet dasselbe.

<!-- en: bb325f2331 -->
## So aktualisieren Sie

1. Führen Sie `onion migrate src/ tests/` aus. Der Befehl nimmt die Änderungen der [ersten Tabelle](#what-onion-migrate-rewrites) vor.
2. Kompilieren Sie. Die meisten anderen Änderungen sind Fehler, die sagen, was zu schreiben ist. Die Tabellen unten ordnen sie nach Thema.
3. Lesen Sie [Änderungen ohne Fehlermeldung](#changes-without-an-error). Auf diese weist der Compiler nicht hin.
4. Kompilieren Sie alte Klassendateien neu. Eine, die eine entfernte oder geänderte Bibliotheksmethode aufruft, scheitert bei der Ausführung.

<!-- en: d3f715da7d -->
## Was `onion migrate` umschreibt

| Vorher | Jetzt |
|---|---|
| `select x { case 1, 2: a; else: b }` | `x match { case 1 \| 2 => a; case _ => b }` |
| `case s is String:` | `case s: String =>` |
| `case n when n > 0:` | `case n if n > 0 =>` |
| `case limit:` beim Vergleich mit einer Variablen | `` case `limit` => `` |
| `do[Option] { a <- f(); ret a }` | `do[Option] { a <- f(); yield a }` |
| `self.name` | `this.name` |
| `law same(p: Pt) { e }` | `static def same(p: Pt): Boolean ensures result = e` |
| `example { e }` | `static def example1(): Boolean ensures result = e` |
| `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)`, dessen Ende nicht dazugehört |

- Der Befehl schreibt auch Code in `#{...}` um und lässt Kommentare und einfachen Text in Ruhe.
- Was er nicht entscheiden kann, bleibt unverändert, und er nennt die Zeile.
- `yield` ist jetzt ein reserviertes Wort. Rufen Sie Javas Methode als ``Thread::`yield`()`` auf.
- Von Hand: `--law-seed` und `--law-samples` heißen jetzt `--contract-seed` und `--contract-samples`, und `--no-check-laws` heißt `--contracts off`.

<!-- en: ab70ec31e2 -->
## Zahlen

| Vorher | Jetzt | Schreiben Sie |
|---|---|---|
| `1 - 2147483648` | außerhalb des Bereichs; der Wert lief über | `1 - 2147483648L` |
| `-2147483648 as Long` | außerhalb des Bereichs, da `as` stärker bindet als `-` | `-2147483648L` |
| `val m: Byte = 255B` | außerhalb des Bereichs | `0b11111111B` |
| `val p: Short = 40000S` | außerhalb des Bereichs | `val p: Int = 40000` |
| `val n: Byte = -b` mit einem `Byte` `b` | E0000: `-b` ist ein `Int` | `(-b) as Byte` |

<!-- en: 227b1d3810 -->
## Null

| Vorher | Jetzt | Schreiben Sie |
|---|---|---|
| `xs.add(null)` mit `xs: List[Int]` | E0000 | `List[Int?]` als Typ |
| `["a", null][0].length()` | E0070: Die Liste ist eine `List[String?]` | `?.length()` |
| `total([1, null])` mit `total(xs: List[Int])` | E0005 | `total(xs: List[Int?])` |
| `val n: String = names.find { ... }` | E0070 | `names.find { ... } ?: "nobody"` |
| `val n: Int = xs.reduce { a, b -> a + b }` | E0070 | `xs.reduce(0) { a, b -> a + b }` |
| `val n: Int = Json::getInt(obj, "n")` | E0070 | `Json::getIntOr(obj, "n", 0)` |
| `req.header("X").trim()` | E0070 | `req.header("X")?.trim()` |
| `db.queryOne(sql).size()` | E0070 | `db.queryOne(sql)?.size() ?: 0` |
| `var name: String`, das kein Konstruktor setzt | E0130 | `var name: String = ""` oder `String?` |

- Auch `first`, `last`, `head`, `maxBy` und `minBy` einer Liste können null liefern. Ist der Wert sicher vorhanden, schreiben Sie `xs[0]` oder hängen Sie `!!` an.
- `db.queryValue` ist ein `Object?`. Weitere solche Aufrufe stehen im [Leitfaden zur Nullsicherheit](../guide/null-safety.md#library-calls-that-can-return-null).

<!-- en: 3ffd2a33cc -->
## Genauer bestimmte Typen

| Vorher | Jetzt | Schreiben Sie |
|---|---|---|
| `val adj = [[1, 2], []]`, danach `adj.add("x")` | E0005: a `List[List[Int]]` | `val adj: List[Object] = ...` |
| `val xs = [new Circle(1), new Square(2)]`, verwendet als `List[Object]` | E0000: a `List[Shape]` | `val xs: List[Object] = ...` |
| `val xs = [[1], ["a"]]`, verwendet als `List[Object]` | E0000: a `List[List[Object]]` | `val xs: List[Object] = ...` |
| `var xs = (1..3).map { ... }`, danach ein `TreeSet` in `xs` | E0000: a `List[Int]` | `var xs: Iterable[Int] = ...` |
| `val c: Option[Int] = if b { some } else { other }`, wobei `other` eine `Option[String]` ist | E0000 an diesem Zweig | ein gemeinsamer Typ in beiden Zweigen |
| `val r: P[Object, Int] = p.copy(y = 3)` mit `p: P[String, Int]` | E0000 | `new P[Object, Int](p.x(), 3)` |
| `t = u` in einer generischen Klasse mit `t: T` und `u: U` | E0000 | `t = (u as T)`, wenn es wirklich ein `T` ist |
| `get().toString()` in `class Mid[U] extends Box[U]` | E0057: `U` kann null sein | `get()?.toString()` |
| `val l = [t.due()]` nach `if t.due() != null`, verwendet als `List[String?]` | E0000: a `List[String]` | `val l: List[String?] = ...` |
| `val l = [k]` in `case k =>` nach `case null =>`, verwendet als `List[Int?]` | E0000: a `List[Int]` | `val l: List[Int?] = ...` |
| `w match { case W(s: String) => 5 }`, wenn `W` auch andere Werte enthält | E0129, bei einem versiegelten Typ E0042 | ein Fall für den Rest oder `case _ =>` |

<!-- en: e365a04b9a -->
## Klassen, Records und Enums

| Vorher | Jetzt | Schreiben Sie |
|---|---|---|
| `override def dec(k: Int?)` über `dec(k: Int)` | E0068 | dieselben Parametertypen wie in der Basis |
| `def n(x: Int)` für ein abstraktes `n(x: JInteger)` | E0037 | `def n(x: JInteger)` |
| `abstract def f(n: Int = "x")` | E0000: Der Standardwert wird geprüft | ein Standardwert des richtigen Typs |
| `new A(9)` oder `a.f(b = 3, a = 7)` bei einem Mitglied unter `protected` | E0013, wie bei Angabe aller Argumente | das Mitglied unter `public:` |
| `record R(hashCode: Long)`, ebenso `toString` und `getClass` | E0010 | ein anderer Name |
| `def toString(): String?` in einem Record | E0000, bei einem `Int` E0104 | `def toString(): String` |
| `val unit: Int = 1` in einem Enum mit `case`-Fällen | E0121; es wurde ignoriert | `static def unit(): Int = 1` |
| zwei `instance Show[Int]` in einem Programm, egal in welchen Modulen | E0097 | nur eine davon |
| `internal def helper()` auf oberster Ebene, aus einem anderen Modul aufgerufen | E0005 oder E0013 | kein `internal` |

<!-- en: 797ea3ae40 -->
## Aufrufe, die zu mehreren Methoden passen

Ein Aufruf kann jetzt E0006 ergeben, weil wie in Java mehr Überladungen berücksichtigt werden. Sagen Sie, welche Sie meinen.

| Vorher | Jetzt | Schreiben Sie |
|---|---|---|
| `g("a")` mit `g(c: CharSequence)` und `g[T](c: Comparable[T])` | E0006 | `g("a" as CharSequence)` |
| `f(1)` mit `f(n: Long)` und zwei `f(n: Int, ...)` mit Standardwerten | E0006 | `f(1L)` |
| `f(x = 1)` mit `f(x: Int)` und `f(x: Int, y: Int = 2)` | E0006 | `f(x = 1, y = 2)` |
| `"a".k { "v" }` mit einer Überladung für `Supplier` und einer für `Callable` | E0006 | ein Wert mit Typ: `val s: Supplier[String] = ...` |
| `b(arg0 = 1, arg1 = 2)` | E0043 | die eigenen Namen der Parameter |
| `val n: List[String[]] = JList::of(sa)` mit `sa: String[]` | E0000 | `JList::of[String[]](sa)` |

<!-- en: 9d2b5f94a1 -->
## Verträge und Tools

| Vorher | Jetzt | Schreiben Sie |
|---|---|---|
| `c.t = 5`, wenn eine `invariant` oder `history` der Klasse `t` nennt | E0110 | eine Methode oder ein Konstruktor dieser Klasse |
| `old(n)` in einem Lambda einer `ensures` oder `history` | E0107 | `((o: Int) -> n >= o).call(old(n))` |
| ein `tool`, dessen aufgerufener Code einen Effekt hat, den `requires` nicht nennt | E0077 | die Berechtigung, die der Fehler nennt |
| ein `tool`, das eine ungenutzte Berechtigung nennt | E0078 | `requires` ohne sie |

Ein `tool` zählt jetzt auch überschreibende Methoden, statische Initialisierungen und das `close()` eines `try (val r = ...)`.

<!-- en: 26d9fd6afe -->
## Bibliothek

| Vorher | Jetzt |
|---|---|
| `Colls::map(xs, f)`, `Iterables::map(xs, f)` | `xs.map(f)` |
| `Maps::filter(m, f)`, `Sets::union(a, b)` | `m.filter(f)`, `a.union(b)` |
| `Colls::listOf(1, 2)`, `Iterables::listOf(1, 2)` | `[1, 2]` |
| `Colls::mapOf(Colls::entry("a", 1))` | `["a": 1]` |
| `Colls::setOf(1, 2)`, `Sets::of(1, 2)` | `[1, 2].toSet` |
| `Colls::emptyList()`, `Iterables::newList(n)` | `[]` |
| `Colls::emptyMap()`, `Maps::newMap()` | `[:]` |
| `Colls::entry(k, v)` | `Map::entry(k, v)` |
| `Colls::range(0, 5)`, `Colls::rangeWithStep(0, 10, 2)` | `0..<5`, `(0..<10).step(2)` |
| `Iterables::sort(xs, comparator)` | `xs.sortedBy { x -> key }` |
| `foreach p: List[Object] in xs.zip(ys)` | `foreach (x, y) in xs.zip(ys)` |
| `pair[0]`, `pair[1]` eines `zip` | `pair.first()`, `pair.second()` |
| `Stats::sumInt(xs)`, `Stats::sumLong(xs)` | `Stats::sum(xs)` |
| `xs.sum()`, verwendet als `Double` | `(xs.sum() as Double)` |
| `sum` einer `List[Short]` oder `List[Number]` (E0119) | `xs.sumBy { x -> x.doubleValue() }` |
| `val h: Map[String, Object] = req.headers()` | `val h: Map[String, String] = req.headers()` |

- `Colls`, `Iterables`, `Maps` und `Sets` gibt es nicht mehr: Sie zu nennen ist E0003. Ein Methodenaufruf auf `null` wirft eine Ausnahme, während diese Klassen eine leere Collection lasen.
- **Aus Java:** Lesen Sie `Http.Response` mit `status()`, `body()` und `headers()`; die Felder sind privat. `Result.Ok` und die anderen Records der Bibliothek sind einfache Klassen. Verwenden Sie daher `value()` statt eines Record-Musters.

<!-- en: 85d398deea -->
## Änderungen ohne Fehlermeldung

Diese Programme lassen sich weiterhin kompilieren und können jetzt etwas anderes tun. Suchen Sie in Ihrem Code danach.

| Programm | Vorher | Jetzt | Für das alte Ergebnis |
|---|---|---|---|
| `0x1B`: `B` ist eine Hexadezimalziffer | 1 | 27 | `1B` |
| `[1, 2].sumBy { x -> x } / 2` | 1.5 | 1, da ganze Zahlen geteilt werden | `[1, 2].averageBy { x -> x }` |
| `Strings::split("a,b,", ",").size` | 2 | 3: Das leere Ende bleibt erhalten | `Regex::split(s, ",", 0)` oder für Zeilen `Strings::lines(s)` |
| `xs.take(2)`, `xs.map(f)` und Ähnliches | teils unveränderlich oder `xs` selbst | immer eine neue, veränderbare Liste | `java.util.Collections::unmodifiableList(...)` |
| `foreach p: Object in xs.zip(ys)`, danach `p as List` | eine Liste | `ClassCastException` | `p as Pair` |
| `f("a")` mit `f(o: Object)` und `f[T](c: Comparable[T])` | die erste | die zweite | `f("a" as Object)` |
| `pick()` oberhalb von `pick()` und `pick(n: Int = 1)` | die erste | die zweite, wie unterhalb davon | ein anderer Name für eine davon |
| `JList::of(sa).size()` mit drei Strings in `sa: String[]` | 1 | 3 | `JList::of[String[]](sa)` |
| `def dec(k: Int?)` neben einem geerbten `dec(k: Int)` | eine Überschreibung | eine Überladung (W0030) | `override def dec(k: Int)` |
| `val m: Int = n` in `class C(n: Int) extends P(n + 1)`, wobei `P` ein Feld `n` hat | das Feld | der Parameter | `this.n` |
| eine lokale Funktion, die eine spätere lokale mit dem Namen einer äußeren Funktion aufruft | die äußere | die lokale | ein anderer Name für die lokale |
| `Server` nach `import { geo.* }`, wobei das Modul `geo` einen `Server` hat | `onion.Server` | `geo.Server` | `import { onion.Server }` |
| `def main(path: String): Int { return 1 }` | Exit-Code 0 | Exit-Code 1 | `void` als Rückgabetyp |
| `name = "Alice"` in einer `config`-Datei | die Anführungszeichen bleiben | `Alice` | `name = "\"Alice\""` |
| ein `json`-, `yaml`- oder `config`-Dokument ohne einen Schlüssel, dessen Komponente einen Standardwert hat | ein Defekt oder `null` | der Standardwert | eine Komponente ohne Standardwert |
| `opts.intOption("count", 3)` bei `--count abc` | 3 | `IllegalArgumentException` | ein `catch`, das 3 liefert |
| ein `db.transaction`-Block, der `Result.Err` zurückgibt | seine Änderungen bleiben | sie werden zurückgerollt | Änderungen außerhalb der Transaktion |
| ein Anfragerumpf über 10 MiB an `Server` | gelesen | mit 413 abgelehnt | `server.maxBodySize(...)` |
| `:id` in einem Pfad für `server.handle` | nur sich selbst | jedes Segment | ein Pfad ohne `:` |
