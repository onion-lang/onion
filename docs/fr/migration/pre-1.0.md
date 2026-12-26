<!-- en: 1f23c807b4 -->
# Migrer vers la 1.0

Onion met de l'ordre dans sa syntaxe et sa bibliothèque avant la 1.0, tant que casser quelques programmes coûte encore peu. Cette page liste chacun de ces changements et ce qu'il faut écrire à la place.

Après la 1.0, Onion tient une promesse : un programme qui compile en 1.x continue de compiler, et garde le même sens, dans les versions 1.x suivantes.

<!-- en: bb325f2331 -->
## Comment mettre à jour

1. Lancez `onion migrate src/ tests/`. La commande fait les modifications du [premier tableau](#what-onion-migrate-rewrites).
2. Compilez. La plupart des autres changements sont des erreurs qui disent quoi écrire. Les tableaux ci-dessous les classent par sujet.
3. Lisez [Changements sans erreur](#changes-without-an-error). Le compilateur ne les signale pas.
4. Recompilez les anciens fichiers de classe. Celui qui appelle une méthode supprimée ou modifiée de la bibliothèque échoue à l'exécution.

<!-- en: d3f715da7d -->
## Ce que `onion migrate` réécrit

| Avant | Maintenant |
|---|---|
| `select x { case 1, 2: a; else: b }` | `x match { case 1 \| 2 => a; case _ => b }` |
| `case s is String:` | `case s: String =>` |
| `case n when n > 0:` | `case n if n > 0 =>` |
| `case limit:`, pour comparer avec une variable | `` case `limit` => `` |
| `do[Option] { a <- f(); ret a }` | `do[Option] { a <- f(); yield a }` |
| `self.name` | `this.name` |
| `law same(p: Pt) { e }` | `static def same(p: Pt): Boolean ensures result = e` |
| `example { e }` | `static def example1(): Boolean ensures result = e` |
| `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)`, dont la fin est exclue |

- La commande réécrit aussi le code dans `#{...}`, et ne touche ni aux commentaires ni au texte simple.
- Ce qu'elle ne peut pas trancher reste tel quel, et elle indique la ligne.
- `yield` est désormais un mot réservé. Appelez la méthode de Java avec ``Thread::`yield`()``.
- À la main : `--law-seed` et `--law-samples` deviennent `--contract-seed` et `--contract-samples`, et `--no-check-laws` devient `--contracts off`.

<!-- en: ab70ec31e2 -->
## Nombres

| Avant | Maintenant | À écrire |
|---|---|---|
| `1 - 2147483648` | hors limites ; la valeur bouclait | `1 - 2147483648L` |
| `-2147483648 as Long` | hors limites, car `as` est prioritaire sur `-` | `-2147483648L` |
| `val m: Byte = 255B` | hors limites | `0b11111111B` |
| `val p: Short = 40000S` | hors limites | `val p: Int = 40000` |
| `val n: Byte = -b`, avec un `Byte` `b` | E0000 : `-b` est un `Int` | `(-b) as Byte` |

<!-- en: 227b1d3810 -->
## Null

| Avant | Maintenant | À écrire |
|---|---|---|
| `xs.add(null)`, avec `xs: List[Int]` | E0000 | `List[Int?]` comme type |
| `["a", null][0].length()` | E0070 : la liste est une `List[String?]` | `?.length()` |
| `total([1, null])`, avec `total(xs: List[Int])` | E0005 | `total(xs: List[Int?])` |
| `val n: String = names.find { ... }` | E0070 | `names.find { ... } ?: "nobody"` |
| `val n: Int = xs.reduce { a, b -> a + b }` | E0070 | `xs.reduce(0) { a, b -> a + b }` |
| `val n: Int = Json::getInt(obj, "n")` | E0070 | `Json::getIntOr(obj, "n", 0)` |
| `req.header("X").trim()` | E0070 | `req.header("X")?.trim()` |
| `db.queryOne(sql).size()` | E0070 | `db.queryOne(sql)?.size() ?: 0` |
| `var name: String` qu'aucun constructeur ne définit | E0130 | `var name: String = ""`, ou `String?` |

- `first`, `last`, `head`, `maxBy` et `minBy` d'une liste peuvent aussi donner null. Quand la valeur existe à coup sûr, écrivez `xs[0]` ou ajoutez `!!`.
- `db.queryValue` est un `Object?`. D'autres appels de ce genre figurent dans [le guide sur la sûreté face à null](../guide/null-safety.md#library-calls-that-can-return-null).

<!-- en: 3ffd2a33cc -->
## Types déterminés plus précisément

| Avant | Maintenant | À écrire |
|---|---|---|
| `val adj = [[1, 2], []]`, puis `adj.add("x")` | E0005: a `List[List[Int]]` | `val adj: List[Object] = ...` |
| `val xs = [new Circle(1), new Square(2)]`, utilisé comme `List[Object]` | E0000: a `List[Shape]` | `val xs: List[Object] = ...` |
| `val xs = [[1], ["a"]]`, utilisé comme `List[Object]` | E0000: a `List[List[Object]]` | `val xs: List[Object] = ...` |
| `var xs = (1..3).map { ... }`, puis un `TreeSet` dans `xs` | E0000: a `List[Int]` | `var xs: Iterable[Int] = ...` |
| `val c: Option[Int] = if b { some } else { other }`, où `other` est un `Option[String]` | E0000 sur cette branche | un même type dans les deux branches |
| `val r: P[Object, Int] = p.copy(y = 3)`, avec `p: P[String, Int]` | E0000 | `new P[Object, Int](p.x(), 3)` |
| `t = u` dans une classe générique, avec `t: T` et `u: U` | E0000 | `t = (u as T)`, si c'est vraiment un `T` |
| `get().toString()` dans `class Mid[U] extends Box[U]` | E0057 : `U` peut être null | `get()?.toString()` |
| `val l = [t.due()]` après `if t.due() != null`, utilisé comme `List[String?]` | E0000: a `List[String]` | `val l: List[String?] = ...` |
| `val l = [k]` dans `case k =>` après `case null =>`, utilisé comme `List[Int?]` | E0000: a `List[Int]` | `val l: List[Int?] = ...` |
| `w match { case W(s: String) => 5 }`, avec d'autres valeurs dans `W` | E0129, ou E0042 pour un type scellé | un cas pour le reste, ou `case _ =>` |

<!-- en: e365a04b9a -->
## Classes, records et énumérations

| Avant | Maintenant | À écrire |
|---|---|---|
| `override def dec(k: Int?)` sur `dec(k: Int)` | E0068 | les mêmes types de paramètres que la base |
| `def n(x: Int)` pour un `n(x: JInteger)` abstrait | E0037 | `def n(x: JInteger)` |
| `abstract def f(n: Int = "x")` | E0000 : la valeur par défaut est vérifiée | une valeur par défaut du bon type |
| `new A(9)` ou `a.f(b = 3, a = 7)` sur un membre `protected` | E0013, comme avec tous les arguments | le membre sous `public:` |
| `record R(hashCode: Long)`, ainsi que `toString` et `getClass` | E0010 | un autre nom |
| `def toString(): String?` dans un record | E0000, ou E0104 pour un `Int` | `def toString(): String` |
| `val unit: Int = 1` dans une énumération avec des cas `case` | E0121 ; c'était ignoré | `static def unit(): Int = 1` |
| deux `instance Show[Int]` dans un même programme, quels que soient les modules | E0097 | une seule des deux |
| `internal def helper()` au premier niveau, appelée depuis un autre module | E0005 ou E0013 | pas de `internal` |

<!-- en: 797ea3ae40 -->
## Appels qui conviennent à plusieurs méthodes

Un appel peut maintenant donner E0006, car davantage de surcharges sont prises en compte, comme en Java. Dites laquelle vous voulez.

| Avant | Maintenant | À écrire |
|---|---|---|
| `g("a")`, avec `g(c: CharSequence)` et `g[T](c: Comparable[T])` | E0006 | `g("a" as CharSequence)` |
| `f(1)`, avec `f(n: Long)` et deux `f(n: Int, ...)` à valeurs par défaut | E0006 | `f(1L)` |
| `f(x = 1)`, avec `f(x: Int)` et `f(x: Int, y: Int = 2)` | E0006 | `f(x = 1, y = 2)` |
| `"a".k { "v" }`, avec une surcharge pour `Supplier` et une pour `Callable` | E0006 | une valeur typée : `val s: Supplier[String] = ...` |
| `b(arg0 = 1, arg1 = 2)` | E0043 | les vrais noms des paramètres |
| `val n: List[String[]] = JList::of(sa)`, avec `sa: String[]` | E0000 | `JList::of[String[]](sa)` |

<!-- en: 9d2b5f94a1 -->
## Contrats et tools

| Avant | Maintenant | À écrire |
|---|---|---|
| `c.t = 5`, quand un `invariant` ou un `history` de sa classe nomme `t` | E0110 | une méthode ou un constructeur de cette classe |
| `old(n)` dans une lambda d'un `ensures` ou d'un `history` | E0107 | `((o: Int) -> n >= o).call(old(n))` |
| un `tool` dont le code appelé a un effet que `requires` ne liste pas | E0077 | la capacité que nomme l'erreur |
| un `tool` qui liste une capacité que rien n'utilise | E0078 | `requires` sans elle |

Un `tool` compte maintenant aussi les méthodes redéfinies, les initialiseurs statiques et le `close()` d'un `try (val r = ...)`.

<!-- en: 26d9fd6afe -->
## Bibliothèque

| Avant | Maintenant |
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
| `pair[0]`, `pair[1]` d'un `zip` | `pair.first()`, `pair.second()` |
| `Stats::sumInt(xs)`, `Stats::sumLong(xs)` | `Stats::sum(xs)` |
| `xs.sum()` utilisé comme `Double` | `(xs.sum() as Double)` |
| `sum` d'une `List[Short]` ou d'une `List[Number]` (E0119) | `xs.sumBy { x -> x.doubleValue() }` |
| `val h: Map[String, Object] = req.headers()` | `val h: Map[String, String] = req.headers()` |

- `Colls`, `Iterables`, `Maps` et `Sets` n'existent plus : les nommer donne E0003. Appeler une méthode sur `null` lève une exception, alors que ces classes lisaient une collection vide.
- **Depuis Java :** lisez `Http.Response` avec `status()`, `body()` et `headers()` ; ses champs sont privés. `Result.Ok` et les autres records de la bibliothèque sont des classes ordinaires : utilisez `value()` à la place d'un motif de record.

<!-- en: 85d398deea -->
## Changements sans erreur

Ces programmes compilent toujours et peuvent maintenant faire autre chose. Cherchez-les dans votre code.

| Programme | Avant | Maintenant | Pour l'ancien résultat |
|---|---|---|---|
| `0x1B` : `B` est un chiffre hexadécimal | 1 | 27 | `1B` |
| `[1, 2].sumBy { x -> x } / 2` | 1.5 | 1, car on divise des entiers | `[1, 2].averageBy { x -> x }` |
| `Strings::split("a,b,", ",").size` | 2 | 3 : la fin vide est conservée | `Regex::split(s, ",", 0)`, ou `Strings::lines(s)` pour des lignes |
| `xs.take(2)`, `xs.map(f)` et semblables | certaines non modifiables, ou `xs` elle-même | toujours une nouvelle liste modifiable | `java.util.Collections::unmodifiableList(...)` |
| `foreach p: Object in xs.zip(ys)`, puis `p as List` | une liste | `ClassCastException` | `p as Pair` |
| `f("a")`, avec `f(o: Object)` et `f[T](c: Comparable[T])` | la première | la seconde | `f("a" as Object)` |
| `pick()` au-dessus de `pick()` et `pick(n: Int = 1)` | la première | la seconde, comme en dessous | un autre nom pour l'une d'elles |
| `JList::of(sa).size()`, avec trois chaînes dans `sa: String[]` | 1 | 3 | `JList::of[String[]](sa)` |
| `def dec(k: Int?)` à côté d'un `dec(k: Int)` hérité | une redéfinition | une surcharge (W0030) | `override def dec(k: Int)` |
| `val m: Int = n` dans `class C(n: Int) extends P(n + 1)`, où `P` a un champ `n` | le champ | le paramètre | `this.n` |
| une fonction locale qui en appelle une autre, déclarée plus loin et portant le nom d'une fonction externe | la fonction externe | la fonction locale | un autre nom pour la fonction locale |
| `Server` après `import { geo.* }`, où le module `geo` a un `Server` | `onion.Server` | `geo.Server` | `import { onion.Server }` |
| `def main(path: String): Int { return 1 }` | code de sortie 0 | code de sortie 1 | `void` comme type de retour |
| `name = "Alice"` dans un fichier `config` | les guillemets sont gardés | `Alice` | `name = "\"Alice\""` |
| un document `json`, `yaml` ou `config` sans une clé dont le composant a une valeur par défaut | un défaut signalé, ou `null` | la valeur par défaut | un composant sans valeur par défaut |
| `opts.intOption("count", 3)` pour `--count abc` | 3 | `IllegalArgumentException` | un `catch` qui donne 3 |
| un bloc `db.transaction` qui renvoie `Result.Err` | ses mises à jour sont gardées | elles sont annulées | des mises à jour hors de la transaction |
| un corps de requête de plus de 10 MiB envoyé à `Server` | lu | refusé avec 413 | `server.maxBodySize(...)` |
| `:id` dans un chemin donné à `server.handle` | seulement lui-même | n'importe quel segment | un chemin sans `:` |
