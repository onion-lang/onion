<!-- en: 1f23c807b4 -->
# Migrare alla 1.0

Onion mette in ordine la sintassi e la libreria prima della 1.0, finché rompere qualche programma costa ancora poco. Questa pagina elenca ogni modifica di questo tipo e che cosa scrivere al suo posto.

Dopo la 1.0 Onion mantiene una promessa: un programma che compila con una 1.x continua a compilare, e ha lo stesso significato, nelle versioni 1.x successive.

<!-- en: bb325f2331 -->
## Come aggiornare

1. Esegui `onion migrate src/ tests/`. Fa le modifiche della [prima tabella](#what-onion-migrate-rewrites).
2. Compila. Quasi tutte le altre modifiche sono errori che dicono che cosa scrivere. Le tabelle qui sotto le elencano per argomento.
3. Leggi [Modifiche senza un errore](#changes-without-an-error). Il compilatore non le segnala.
4. Ricompila i vecchi file di classe. Uno che chiama un metodo della libreria rimosso o modificato fallisce quando viene eseguito.

<!-- en: d3f715da7d -->
## Che cosa riscrive `onion migrate`

| Prima | Ora |
|---|---|
| `select x { case 1, 2: a; else: b }` | `x match { case 1 \| 2 => a; case _ => b }` |
| `case s is String:` | `case s: String =>` |
| `case n when n > 0:` | `case n if n > 0 =>` |
| `case limit:`, per confrontare con una variabile | `` case `limit` => `` |
| `do[Option] { a <- f(); ret a }` | `do[Option] { a <- f(); yield a }` |
| `self.name` | `this.name` |
| `law same(p: Pt) { e }` | `static def same(p: Pt): Boolean ensures result = e` |
| `example { e }` | `static def example1(): Boolean ensures result = e` |
| `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)`, la cui fine è esclusa |

- Riscrive anche il codice dentro `#{...}`, e non tocca i commenti e il testo semplice.
- Ciò che non può decidere resta com'è, e il comando indica la riga.
- `yield` ora è una parola riservata. Chiama il metodo di Java con ``Thread::`yield`()``.
- A mano: `--law-seed` e `--law-samples` ora sono `--contract-seed` e `--contract-samples`, e `--no-check-laws` è `--contracts off`.

<!-- en: ab70ec31e2 -->
## Numeri

| Prima | Ora | Scrivi |
|---|---|---|
| `1 - 2147483648` | fuori intervallo; prima il valore traboccava | `1 - 2147483648L` |
| `-2147483648 as Long` | fuori intervallo, perché `as` ha la precedenza su `-` | `-2147483648L` |
| `val m: Byte = 255B` | fuori intervallo | `0b11111111B` |
| `val p: Short = 40000S` | fuori intervallo | `val p: Int = 40000` |
| `val n: Byte = -b`, con un `Byte` `b` | E0000: `-b` è un `Int` | `(-b) as Byte` |

<!-- en: 227b1d3810 -->
## Null

| Prima | Ora | Scrivi |
|---|---|---|
| `xs.add(null)`, con `xs: List[Int]` | E0000 | `List[Int?]` come tipo |
| `["a", null][0].length()` | E0070: la lista è una `List[String?]` | `?.length()` |
| `total([1, null])`, con `total(xs: List[Int])` | E0005 | `total(xs: List[Int?])` |
| `val n: String = names.find { ... }` | E0070 | `names.find { ... } ?: "nobody"` |
| `val n: Int = xs.reduce { a, b -> a + b }` | E0070 | `xs.reduce(0) { a, b -> a + b }` |
| `val n: Int = Json::getInt(obj, "n")` | E0070 | `Json::getIntOr(obj, "n", 0)` |
| `req.header("X").trim()` | E0070 | `req.header("X")?.trim()` |
| `db.queryOne(sql).size()` | E0070 | `db.queryOne(sql)?.size() ?: 0` |
| `var name: String` che nessun costruttore imposta | E0130 | `var name: String = ""`, oppure `String?` |

- Anche `first`, `last`, `head`, `maxBy` e `minBy` di una lista possono dare null. Quando il valore c'è di sicuro, scrivi `xs[0]` o aggiungi `!!`.
- `db.queryValue` è un `Object?`. Altre chiamate di questo tipo sono nella [guida alla sicurezza rispetto a null](../guide/null-safety.md#library-calls-that-can-return-null).

<!-- en: 3ffd2a33cc -->
## Tipi determinati con più precisione

| Prima | Ora | Scrivi |
|---|---|---|
| `val adj = [[1, 2], []]`, poi `adj.add("x")` | E0005: a `List[List[Int]]` | `val adj: List[Object] = ...` |
| `val xs = [new Circle(1), new Square(2)]`, usato come `List[Object]` | E0000: a `List[Shape]` | `val xs: List[Object] = ...` |
| `val xs = [[1], ["a"]]`, usato come `List[Object]` | E0000: a `List[List[Object]]` | `val xs: List[Object] = ...` |
| `var xs = (1..3).map { ... }`, poi un `TreeSet` in `xs` | E0000: a `List[Int]` | `var xs: Iterable[Int] = ...` |
| `val c: Option[Int] = if b { some } else { other }`, dove `other` è un `Option[String]` | E0000 su quel ramo | un solo tipo in entrambi i rami |
| `val r: P[Object, Int] = p.copy(y = 3)`, con `p: P[String, Int]` | E0000 | `new P[Object, Int](p.x(), 3)` |
| `t = u` in una classe generica, con `t: T` e `u: U` | E0000 | `t = (u as T)`, se è davvero un `T` |
| `get().toString()` in `class Mid[U] extends Box[U]` | E0057: `U` può essere null | `get()?.toString()` |
| `val l = [t.due()]` dopo `if t.due() != null`, usato come `List[String?]` | E0000: a `List[String]` | `val l: List[String?] = ...` |
| `val l = [k]` in `case k =>` dopo `case null =>`, usato come `List[Int?]` | E0000: a `List[Int]` | `val l: List[Int?] = ...` |
| `w match { case W(s: String) => 5 }`, con altri valori in `W` | E0129, oppure E0042 su un tipo sealed | un caso per il resto, oppure `case _ =>` |

<!-- en: e365a04b9a -->
## Classi, record ed enum

| Prima | Ora | Scrivi |
|---|---|---|
| `override def dec(k: Int?)` su `dec(k: Int)` | E0068 | gli stessi tipi di parametro della base |
| `def n(x: Int)` per un `n(x: JInteger)` astratto | E0037 | `def n(x: JInteger)` |
| `abstract def f(n: Int = "x")` | E0000: il valore predefinito viene controllato | un valore predefinito del tipo giusto |
| `new A(9)` o `a.f(b = 3, a = 7)` su un membro `protected` | E0013, come quando si passano tutti gli argomenti | il membro sotto `public:` |
| `record R(hashCode: Long)`, e anche `toString` e `getClass` | E0010 | un altro nome |
| `def toString(): String?` in un record | E0000, oppure E0104 per un `Int` | `def toString(): String` |
| `val unit: Int = 1` in un enum con casi `case` | E0121; prima veniva ignorato | `static def unit(): Int = 1` |
| due `instance Show[Int]` in un programma, in qualsiasi modulo | E0097 | una sola delle due |
| `internal def helper()` al primo livello, chiamata da un altro modulo | E0005 o E0013 | senza `internal` |

<!-- en: 797ea3ae40 -->
## Chiamate adatte a più metodi

Una chiamata ora può dare E0006, perché vengono considerati più overload, come in Java. Indica quale intendi.

| Prima | Ora | Scrivi |
|---|---|---|
| `g("a")`, con `g(c: CharSequence)` e `g[T](c: Comparable[T])` | E0006 | `g("a" as CharSequence)` |
| `f(1)`, con `f(n: Long)` e due `f(n: Int, ...)` con valori predefiniti | E0006 | `f(1L)` |
| `f(x = 1)`, con `f(x: Int)` e `f(x: Int, y: Int = 2)` | E0006 | `f(x = 1, y = 2)` |
| `"a".k { "v" }`, con un overload per `Supplier` e uno per `Callable` | E0006 | un valore con il tipo: `val s: Supplier[String] = ...` |
| `b(arg0 = 1, arg1 = 2)` | E0043 | i veri nomi dei parametri |
| `val n: List[String[]] = JList::of(sa)`, con `sa: String[]` | E0000 | `JList::of[String[]](sa)` |

<!-- en: 9d2b5f94a1 -->
## Contratti e tool

| Prima | Ora | Scrivi |
|---|---|---|
| `c.t = 5`, quando un `invariant` o un `history` della sua classe nomina `t` | E0110 | un metodo o un costruttore di quella classe |
| `old(n)` dentro una lambda di un `ensures` o di un `history` | E0107 | `((o: Int) -> n >= o).call(old(n))` |
| un `tool` il cui codice chiamato ha un effetto che `requires` non elenca | E0077 | la capacità indicata dall'errore |
| un `tool` che elenca una capacità che nulla usa | E0078 | `requires` senza di essa |

Un `tool` ora conta anche i metodi che sovrascrivono, gli inizializzatori statici e il `close()` di un `try (val r = ...)`.

<!-- en: 26d9fd6afe -->
## Libreria

| Prima | Ora |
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
| `pair[0]`, `pair[1]` di uno `zip` | `pair.first()`, `pair.second()` |
| `Stats::sumInt(xs)`, `Stats::sumLong(xs)` | `Stats::sum(xs)` |
| `xs.sum()` usato come `Double` | `(xs.sum() as Double)` |
| `sum` di una `List[Short]` o `List[Number]` (E0119) | `xs.sumBy { x -> x.doubleValue() }` |
| `val h: Map[String, Object] = req.headers()` | `val h: Map[String, String] = req.headers()` |

- `Colls`, `Iterables`, `Maps` e `Sets` non esistono più: nominarne uno è E0003. Chiamare un metodo su `null` lancia un'eccezione, mentre queste classi leggevano una collezione vuota.
- **Da Java:** leggi `Http.Response` con `status()`, `body()` e `headers()`; i suoi campi sono privati. `Result.Ok` e gli altri record della libreria sono classi normali, quindi usa `value()` al posto di un pattern di record.

<!-- en: 85d398deea -->
## Modifiche senza un errore

Questi programmi compilano ancora e ora possono fare qualcosa di diverso. Cercali nel tuo codice.

| Programma | Prima | Ora | Per il vecchio risultato |
|---|---|---|---|
| `0x1B`: `B` è una cifra esadecimale | 1 | 27 | `1B` |
| `[1, 2].sumBy { x -> x } / 2` | 1.5 | 1, perché si dividono interi | `[1, 2].averageBy { x -> x }` |
| `Strings::split("a,b,", ",").size` | 2 | 3: la fine vuota viene conservata | `Regex::split(s, ",", 0)`, oppure `Strings::lines(s)` per le righe |
| `xs.take(2)`, `xs.map(f)` e simili | alcune non modificabili, o `xs` stessa | sempre una nuova lista modificabile | `java.util.Collections::unmodifiableList(...)` |
| `foreach p: Object in xs.zip(ys)`, poi `p as List` | una lista | `ClassCastException` | `p as Pair` |
| `f("a")`, con `f(o: Object)` e `f[T](c: Comparable[T])` | il primo | il secondo | `f("a" as Object)` |
| `pick()` sopra `pick()` e `pick(n: Int = 1)` | il primo | il secondo, come quando sta sotto | un altro nome per uno dei due |
| `JList::of(sa).size()`, con tre stringhe in `sa: String[]` | 1 | 3 | `JList::of[String[]](sa)` |
| `def dec(k: Int?)` accanto a un `dec(k: Int)` ereditato | una sovrascrittura | un overload (W0030) | `override def dec(k: Int)` |
| `val m: Int = n` in `class C(n: Int) extends P(n + 1)`, dove `P` ha un campo `n` | il campo | il parametro | `this.n` |
| una funzione locale che ne chiama una locale successiva con il nome di una funzione esterna | quella esterna | quella locale | un altro nome per quella locale |
| `Server` dopo `import { geo.* }`, dove il modulo `geo` ha un `Server` | `onion.Server` | `geo.Server` | `import { onion.Server }` |
| `def main(path: String): Int { return 1 }` | codice di uscita 0 | codice di uscita 1 | `void` come tipo restituito |
| `name = "Alice"` in un file `config` | le virgolette restano | `Alice` | `name = "\"Alice\""` |
| un documento `json`, `yaml` o `config` senza una chiave il cui componente ha un valore predefinito | un difetto, oppure `null` | il valore predefinito | un componente senza valore predefinito |
| `opts.intOption("count", 3)` per `--count abc` | 3 | `IllegalArgumentException` | un `catch` che dia 3 |
| un blocco `db.transaction` che restituisce `Result.Err` | i suoi aggiornamenti restano | vengono annullati | aggiornamenti fuori dalla transazione |
| un corpo di richiesta oltre 10 MiB inviato a `Server` | letto | rifiutato con 413 | `server.maxBodySize(...)` |
| `:id` in un percorso passato a `server.handle` | solo sé stesso | qualsiasi segmento | un percorso senza `:` |
