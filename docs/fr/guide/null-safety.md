<!-- en: a8d8d8ed39 -->
# Sûreté face à null

Onion offre des mécanismes de sûreté face à null inspirés de Kotlin, qui vous aident à éviter `NullPointerException` dès la compilation.

<!-- en: 13e59bea01 -->
## Types nullables

Par défaut, les types d'Onion ne peuvent pas contenir `null`. Pour l'autoriser, utilisez le suffixe `?` :

```onion
// Non-nullable: not meant to hold null
val name: String = "Alice"
// val name: String = null  // W0012 warning — see "Null Literal Checking" below

// Nullable: can be null
val maybeName: String? = null  // OK
val anotherName: String? = "Bob"  // Also OK
```

Affecter le littéral `null` à un type non nullable donne un **avertissement**, et non une erreur, afin que `null` reste utilisable là où c'est du code JVM ordinaire, comme `val anything: Object = null`. La section [Vérification du littéral null](#null-literal-checking-w0012) explique ce choix et comment en faire une erreur dans votre propre compilation.

<!-- en: c8678c83ac -->
### Compatibilité des types

- De `T` vers `T?` : autorisé (élargissement)
- De `T?` vers `T` : **interdit** (il faut un traitement explicite)

```onion
val s: String = "hello"
val nullable: String? = s  // OK: String → String?

val maybeS: String? = "world"
// val nonNull: String = maybeS  // Compile error: String? → String
```

<!-- en: 9b752e24eb -->
## Opérateur d'appel sûr (`?.`)

L'opérateur d'appel sûr permet d'accéder sans risque aux méthodes ou aux propriétés d'une valeur nullable. Si la cible est `null`, toute l'expression renvoie `null` au lieu de lever une exception.

<!-- en: 71bac31eb8 -->
### Utilisation simple

```onion
val s: String? = null
val upper: Object? = s?.toUpperCase()  // Returns null, no exception!

val s2: String? = "hello"
val upper2: Object? = s2?.toUpperCase()  // Returns "HELLO"
```

<!-- en: 80bcb9f4c4 -->
### Appels de méthodes avec arguments

```onion
val s: String? = "hello world"
val sub: Object? = s?.substring(0, 5)  // Returns "hello"

val nullS: String? = null
val nullSub: Object? = nullS?.substring(0, 5)  // Returns null
```

<!-- en: 6b8bf7b61a -->
### Appel sûr sur des types non nullables

Vous pouvez aussi utiliser `?.` sur des types non nullables (c'est moins utile, puisqu'ils ne peuvent pas être `null`) :

```onion
val s: String = "hello"
val upper: Object? = s?.toUpperCase()  // Works, returns "HELLO"
```

<!-- en: 1923018995 -->
## Combinaison avec l'opérateur Elvis (`?:`)

L'opérateur d'appel sûr se combine très bien avec l'opérateur Elvis pour fournir des valeurs par défaut :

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
### Elvis avec des primitifs nullables

L'opérateur Elvis fonctionne aussi avec les types *primitifs* nullables. Le résultat est un primitif déballé, que l'on peut donc affecter directement à un `Int`, `Long`, `Double`, etc. non nullable :

```onion
val n: Int? = null
val v: Int = n ?: -1        // -1

val m: Int? = 42
val w: Int = m ?: -1        // 42
```

Cela se marie bien avec l'appel sûr d'une méthode qui renvoie un primitif : l'appel donne un `Integer?` emballé, et `?:` fournit le primitif de repli quand le receveur est `null` :

```onion
val s: String? = null
val len: Int = s?.length() ?: -1    // -1 (s is null)

val s2: String? = "hello"
val len2: Int = s2?.length() ?: -1  // 5
```

<!-- en: a7cf810943 -->
### Une valeur de repli d'un autre type

La valeur et son repli prennent le type qu'ils partagent :

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

val circles: Map[String, Circle] = [:]
val shape: Shape = circles["a"] ?: new Square(2)

val found: Option[Circle] = Option::none()
val other: Shape = found.getOrElse(new Square(2))
```

- `orElse`, `orElseGet`, `recover` et `recoverWith` font de même sur un `Option`, un `Result`, un `Outcome` ou un `Future`.
- Un littéral vide prend le type de la valeur : `m[key] ?: []` sur une `Map[String, List[Int]]` est une `List[Int]`.
- Deux types qui ne partagent que `Object` donnent une erreur : E0001 pour `?:`, E0005 pour une méthode.

<!-- en: 68d181a7ae -->
### Elvis avec une expression de contrôle à droite

Le côté droit de `?:` peut être n'importe quelle expression, y compris une expression de contrôle comme `throw` ou `return`. `?:` offre ainsi une façon concise d'échouer ou de sortir tôt quand une valeur manque :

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

Dans une boucle, `continue` saute une valeur absente et `break` termine la boucle :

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
## Tester null avec `if`

Vous pouvez tester `null` avec une instruction `if` ordinaire :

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
### Conditions inversées

`!(cond)` échange la branche où le type est affiné, ce qui est utile pour sortir tôt :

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
### Conversion intelligente des champs nullables

Un test de null affine le type des variables locales, mais aussi celui des champs nullables immuables (`val`). Dans un bloc `if field != null { ... }`, un champ `val` de type `T?` est traité comme un `T` : vous pouvez donc appeler directement ses méthodes :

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

Un champ modifiable (`var`) n'est **pas** affiné, car sa valeur pourrait changer entre le test et l'utilisation (E0041 si vous essayez). Copiez-le d'abord dans un `val` local ; les variables locales sont toujours affinées :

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

Une variable **locale** modifiable (`var`) est affinée elle aussi, tant qu'elle n'est pas réaffectée entre le test et l'utilisation. Un `var` affecté une seule fois, ou réaffecté seulement ailleurs, est donc affiné là où cela compte :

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

Dans la branche testée, l'affinement dure jusqu'à la réaffectation de la variable. Une instruction susceptible de la réaffecter (un `if` imbriqué, une boucle) y met fin pour la suite :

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

Cela couvre aussi la boucle de lecture classique `while (line = next()) != null { ... }`, où `line` est affinée au début du corps. Une réaffectation *après* l'utilisation n'annule pas l'affinement, mais un `var` capturé par une fermeture y reste nullable, car la fermeture peut s'exécuter après la modification de la variable.

<!-- en: 8944988a39 -->
### Vérifier une valeur à l'intérieur d'une autre

Une vérification vaut aussi pour un composant d'un enregistrement et pour un champ `val`, atteints par des valeurs qui ne peuvent pas changer :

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

- `x?.a() != null` dit aussi que `x` n'est pas null.
- `is` fonctionne de même : après `if e.left() is Num`, `e.left()` est un `Num`.
- Le chemin part d'une variable locale jamais réaffectée, de `this` ou d'un `val` de premier niveau.
- Un `var` sur le chemin, ou une méthode que vous avez écrite, y met fin, car la seconde lecture peut différer. Rangez la valeur dans un `val` et vérifiez celui-ci.

<!-- en: 4078164b5b -->
### Où un test de null affine le type

Un test de null affine le type partout où le flux de contrôle garantit que la valeur n'est pas null, et pas seulement dans la branche `then` d'un `if`. Toutes ces formes affinent `x` :

```onion
if x != null && x.length() > 0 { ... }   // right operand of && (x is non-null there)
val ok = x == null || x.length() == 0    // right operand of || (x is non-null when the left is false)
while x != null { x.length() }           // while body (runs only when x != null)
for var i: Int = 0; x != null; i = i + 1 { x.length() }   // for body, same reason
v match { case s if s != null => s.length() ... }        // a case body, guarded by its `if`
```

L'affinement dans `while`/`for` suit le flux d'exécution, si bien que la boucle classique qui avance un pointeur fonctionne : une utilisation *avant* l'avancée est affinée, et la réaffectation y met fin à partir de ce point :

```onion
var cur: Node? = head
while cur != null {
  visit(cur.value)   // cur narrowed to Node here
  cur = cur.next     // advance; narrowing cleared past this point
}
```

Une garde `if x == null || cond { return }` affine `x` sur le chemin qui continue : après ce retour anticipé, `x` n'est donc pas null.

<!-- en: 80f3035ead -->
## Type de retour des appels sûrs

Le type de retour d'un appel sûr est toujours nullable (`T?`), puisqu'il peut renvoyer `null` quand la cible est `null` :

```onion
val s: String? = "hello"

// toUpperCase() returns String, but s?.toUpperCase() returns String?
val upper: Object? = s?.toUpperCase()
```

Les types de retour primitifs sont emballés (par exemple, `Int` devient `Integer?`) :

```onion
val s: String? = "hello"
val len: Object? = s?.length()  // Returns boxed Integer (5), not primitive int
```

<!-- en: b60765a699 -->
## Exemple complet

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

Sortie :
```
maybeString is null: true
definiteString is null: false
Upper: HELLO
nullResult is null as expected
Substring: hel
```

<!-- en: 91bed560e6 -->
## Bonnes pratiques

1. **Préférez les types non nullables** - N'utilisez `T?` que si `null` est une valeur qui a un sens
2. **Utilisez `?.` pour enchaîner** - Évitez les tests de null imbriqués grâce aux chaînes d'appels sûrs
3. **Donnez des valeurs par défaut avec `?:`** - Utilisez l'opérateur Elvis pour fournir des valeurs par défaut raisonnables
4. **Vérifiez tôt** - Validez les entrées nullables à l'entrée des fonctions

<!-- en: 8795fd3e66 -->
## Comparaison avec d'autres langages

| Fonctionnalité | Onion | Kotlin | Java |
|---------|-------|--------|------|
| Type nullable | `T?` | `T?` | `@Nullable T` |
| Appel sûr | `?.` | `?.` | N/A |
| Indexation sûre | `?[i]` | N/A | N/A |
| Opérateur Elvis | `?:` | `?:` | N/A |
| Assertion de non-nullité | `!!` | `!!` | N/A |

<!-- en: c277914bf8 -->
## Vérification du littéral null (W0012)

Affecter le littéral `null` à un type non nullable donne un avertissement :

```onion
val s: String = null     // W0012: declare as String? or avoid null
val ok: String? = null   // fine
```

L'avertissement couvre les déclarations, les affectations, les arguments et les retours. Transformez-le en erreur avec `--warn error`, ou supprimez-le avec `--Wno null-to-non-nullable`.

Les API Java ne sont pas vérifiées, car le compilateur ne sait pas si elles admettent null :

- Une valeur renvoyée par une méthode Java.
- Un argument `null` passé à une méthode Java : `String::format("%s", null)` et `Http::encodeUrl(null)` ne donnent pas d'avertissement.
- Sauf quand le paramètre est l'argument de type du receveur lui-même : `xs.add(null)` sur une `List[String]` donne un avertissement, car c'est vous qui y avez choisi `String`. Quand cet argument de type est un primitif, c'est une erreur (E0000) et non un avertissement : `xs.add(null)` sur une `List[Int]`, `f(null)` sur un `(Int) -> T`. Un `Int` n'est jamais null ; pour ranger `null`, écrivez l'argument de type `Int?` (`List[Int?]`).

Une méthode écrite en Onion donne un avertissement, même si elle a été compilée séparément (les `tests/` d'un projet qui appellent `src/`, ou le jar d'une bibliothèque Onion).

<!-- en: db52893ae6 -->
### Pourquoi un avertissement et non une erreur

On sait statiquement que la valeur écrite ici est `null` : la déréférencer ensuite provoque à coup sûr une `NullPointerException`, et une erreur semblerait nettement préférable. C'est un avertissement parce que `null` est aussi une valeur *légitime* à plusieurs endroits couverts par la même vérification :

- `val anything: Object = null`, qui est du code JVM ordinaire.
- Un champ ou une variable locale dont le type est une variable de type sans borne `T`, où `null` est la seule valeur disponible sans instance (voir le ticket #283).

En faire une erreur a été essayé puis rejeté : 23 tests de 12 suites échouaient, presque tous des usages légitimes comme ceux ci-dessus, et non des NPE latentes. Si votre code ne contient pas de tels cas, `--warn error` donne le comportement strict à votre compilation sans l'imposer à l'interopérabilité avec Java.

Si vous ne voulez cette rigueur que là où elle compte le plus, n'écrivez pas `null` dans les *déclarations* non nullables (`val s: String = null`), car c'est cette forme qui devient plus tard une NPE inattendue, et réservez-le aux arguments des API dont la documentation dit qu'elles l'acceptent.

<!-- en: 9114c028bc -->
## `==` sur des types nullables est une égalité de valeur sûre face à null

`==` est une **égalité de valeur** (équivalente à `java.util.Objects.equals`), même quand un opérande est statiquement nullable. Deux null sont égaux, un seul null donne une inégalité, et sinon les opérandes sont comparés avec `equals`. **Inutile de tester null auparavant :**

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

Sortie :
```
no match
```

Il en va de même quand le type ne porte pas de `?`. Une `Map` donne `null` pour une clé absente, et une méthode Java peut aussi le faire :

```onion
val ages: Map[String, Int] = ["ann": 30]
println(ages["bob"] == 30)        // false
println(ages["bob"] != 30)        // true
```

Utilisez `===` quand il vous faut l'identité de référence plutôt que l'égalité de valeur.

<!-- en: 8ead6d8f65 -->
## Indexation sûre (`?[]`) et assertion de non-nullité (`!!`)

`xs?[i]` indexe un receveur nullable : null quand `xs` est null, sinon l'élément (élargi en nullable). Cela fonctionne avec les tableaux, les `List` et les maps, et s'enchaîne avec `?.` :

```onion
val xs: List[String]? = loadOrNull()
val first = xs?[0]
val rest = xs?[1..]       // a slice works the same way
val len = names?[0]?.length()
```

`expr!!` affirme que la valeur n'est pas null : le type statique perd un niveau de nullabilité, et une `NullPointerException` est levée à cet endroit si la valeur est en fait null. Préférez `?.`, `?:` ou un test de null ; utilisez `!!` quand vous en savez plus que le système de types :

```onion
val s: String? = definitelyThere()
println(s!!.length())
```

<!-- en: 79d0d76a16 -->
## Génériques et nullabilité

Les paramètres de type se comportent vis-à-vis de la nullabilité comme en Kotlin.

<!-- en: 0c5f5f41e0 -->
### Un `[T]` sans borne couvre les types nullables

Un paramètre de type déclaré sans borne accepte aussi bien `String` que `String?` comme argument de type :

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

Comme `T` peut être un type nullable, une valeur de type `T` ne peut pas être déréférencée directement dans le corps générique (E0057) :

```onion
def show(): String {
  return this.item.toString()       // E0057: item may be null
}
```

Utilisez l'appel sûr, l'opérateur Elvis ou un test de null, les mêmes outils que pour `T?` :

```onion
def safe(): String? { return this.item?.toString() }
def fallback(): String { return (this.item ?: "fb").toString() }
def checked(): String {
  val it = this.item
  if it != null { return it.toString() } else { return "<null>" }
}
```

<!-- en: a44d492030 -->
### `[T extends B]` garde T non nullable

Déclarer une borne restreint le paramètre aux types non nullables : les arguments de type nullables sont refusés, et les valeurs de `T` se déréférencent librement dans le corps :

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

Cela vaut aussi pour `[T extends Object]` : contrairement à un `[T]` sans borne, il refuse les arguments nullables.

<!-- en: 7c8dbbb534 -->
### `[T extends B?]` admet à nouveau null avec une borne

```onion
class Cache[T extends Comparable?] { ... }   // accepts String and String?
```

<!-- en: 9a1ed86a39 -->
### Inférence

L'inférence des arguments de type choisit des types nullables quand les arguments l'exigent, et fusionne les nullabilités mélangées :

```onion
static def first[T](a: T, b: T): T { return a }

first(maybe, "solid")   // T := String?  (String? + String merge)
```

Les variables de type issues de classes Java sont des paramètres de *plateforme* : leur nullabilité est inconnue ; elles acceptent donc des arguments nullables et restent déréférençables (comme les valeurs Java partout ailleurs).

<!-- en: ca7fb99e77 -->
### Déballer une valeur qui peut être null (W0015)

Déballer un null en `Int` lève une exception ; il y a donc un avertissement, sauf si Onion a créé la valeur ou la collection dont elle provient :

```onion
def f(n: Int): Int = n
val made = [1, 2]
val java = Arrays::asList(new Integer[2])   // holds two nulls

f(made[0])          // no warning
f(java[0])          // W0015: Java made the list
f(["a": 1]["b"])    // W0015: a lookup that finds nothing is null
```

Réglez la question avec une valeur par défaut ou un test :

```onion
f(java[0] ?: 0)
val n = java[0]
if n != null { f(n) }
```

- Toujours un avertissement : une recherche qui répond null pour « rien ici » (`map[k]`, `Map.get`, `Deque.poll()`).
- La lecture d'un élément (`xs[i]`, `List.get`, `Iterator.next`, `Map.Entry.getValue`) dépend de la collection. Une annotation n'y change rien : `val l: List[Int] = Arrays::asList(..)` reste une liste créée par Java.
- Un paramètre, un champ ou un résultat de méthode déclaré `List[Int]` est jugé fiable quand un élément y est lu directement. Vérifiez une liste Java avant de la transmettre.
- Un test règle le cas d'une variable locale. Lisez d'abord dans un `val` un champ ou un `var` de premier niveau.
- `xs.add(null)` sur une `List[Int]` ne compile pas. Du code Java qui reçoit la liste peut encore y mettre un null, et une lecture de `xs` n'en avertit pas.

<!-- en: f39894bfc6 -->
### Appels de la bibliothèque qui peuvent renvoyer null

Un appel de la bibliothèque standard qui répond null pour « rien ici » a un type nullable. Utiliser son résultat sans le vérifier donne E0070 :

```onion
def agent(req: Server.Request): String = req.header("User-Agent") ?: "unknown"

def port(config: Object): Int = Json::getInt(config, "port") ?: 8080
```

| Null quand | Appels |
|---|---|
| l'en-tête, l'option ou le chemin est absent | `header(name)` d'une requête du serveur ou d'une réponse, `option(name)` de `Args`, `Config::get` |
| la clé est absente ou contient un autre type | `Json::get`, `getString`, `getInt` et les autres méthodes de lecture, `asObject`, `asArray` |
| le texte ne peut pas être analysé | `Json::parseOrNull`, `Yaml::parseOrNull`, `Toml::parseOrNull`, `Xml::parseOrNull` |
| il n'y a plus rien à lire | `readLine()` de `Net`, `receive()` et `receiveTimeout(n)` d'un canal |
| il n'y a pas de valeur | `orNull()`, `minOrNull()`, `maxOrNull()`, `asString()` et `raw()` d'un `Json::value` |

`Json::parse` a simplement le type `Object`, bien que le document `null` soit lu comme null.

<!-- en: d073f7005b -->
## Étapes suivantes

- [Structures de contrôle](control-flow.md) - if, while, for, match
- [Fonctions](functions.md) - Définition de fonctions et lambdas
- [Variables et types](variables-and-types.md) - Vue d'ensemble du système de types
