<!-- en: fa95b38a87 -->
# Shapes

Un **shape** décrit la correspondance entre un texte et une valeur typée. Vous le déclarez une fois ; l'analyse, l'écriture et le compte rendu des échecs découlent tous de cette seule description.

<!-- en: 18daa864af -->
## `from re"…"` ou `shape` ? {#from-re-or-shape}

Les deux dérivent d'une expression régulière un analyseur pour un enregistrement. Ils diffèrent par ce qu'un échec vous donne.

| Il vous faut | Écrivez |
|---|---|
| une valeur ou `null` ; ignorer les mauvaises lignes | `record R(...) from re"…"` → `R::parse`, `R::parseAll` |
| la raison de l'échec d'une ligne, ou la réécrire avec `print` | `record R(...) { shape name = re"…" }` → `R::name()` |
| plusieurs formats pour un enregistrement | plusieurs clauses `shape` (`from` peut les côtoyer) |

En bref : `from` quand seules les correspondances vous intéressent ; `shape` quand le reste compte aussi.

<!-- en: a750fa35e5 -->
## `derive!(Json, Yaml)` ou `shape doc = json` ? {#derive-or-json-shape}

Les deux transforment un enregistrement en JSON et inversement. Ils diffèrent par leur portée et par ce qu'un échec vous donne.

|  | `derive!(Json, Yaml)` | `shape doc = json` |
|---|---|---|
| Composants | scalaires, dates, enums, `T?` | scalaires, dates, enums, `T?`, `List`, `Map`, enregistrements imbriqués |
| Échec | `null` | `Outcome` avec chaque défaut et son chemin |
| Formats | JSON et YAML | JSON ; aussi `= yaml`, `= toml` |
| Appel | `u.toJson()`, `User::fromJson(s)` | `Doc::doc().print(d)`, `Doc::doc().parse(s)` |
| En plus | `toMap` / `fromMap` | `jsonSchema()`, lois |

- **`derive!(Json, Yaml)` :** un enregistrement plat, vous voulez l'appel en une ligne, ou il vous faut du YAML.
- **`shape doc = json` :** l'enregistrement contient des listes ou des enregistrements imbriqués, vous devez dire *pourquoi* une entrée a échoué, ou il vous faut un JSON Schema.

<!-- en: 8a2247b95e -->
## Le problème résolu

Lire une ligne de journal dans un enregistrement a toujours été possible :

```onion
record Access(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val rows = Access::parseAll(logText)
```

Appliquez cela à mille lignes dont cinq sont abîmées, et vous obtenez 995 résultats. Les cinq autres ont disparu : ni comptées, ni signalées, et rien ne distingue ce cas d'un fichier qui n'a jamais eu que 995 lignes. `Access::parse` sur l'une d'elles renvoie `null`, comme pour une ligne qui n'est pas du tout une entrée de journal d'accès.

<!-- en: f7052a78f6 -->
## Déclarer un shape

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}
```

`shape name = ...` donne un nom à cette frontière ; un enregistrement peut donc en porter autant qu'il lui en faut :

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
  shape tabbed = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
  shape doc    = json
}
```

`shape` est un mot-clé contextuel : il reste utilisable comme identificateur ordinaire.

<!-- en: fadba0313c -->
## Lecture

`parse` renvoie un `Outcome` : une valeur, ou **toutes** les raisons pour lesquelles il n'y en a pas.

```onion
val o = Access::common().parse(line)
if o.isOk() { println(o.get().path()) }
else        { println(o.describe()) }
```

Un défaut sait d'où il vient et ce qui était attendu :

```onion
Access::common().parse("10.0.0.1 GET")
// ip: ... no. The whole line did not match:
//   expected "match of /(\S+) (\w+) (\S+) (\d+)/", found "10.0.0.1 GET"

Access::common().parse("10.0.0.1 GET /x 99999999999")
//   status: expected Int, found 99999999999      <- a broken field, not a non-match
```

C'est cette distinction que `from re"..."` ne peut pas exprimer : il renvoie `null` dans les deux cas.

<!-- en: 01a9d23661 -->
## Lire de nombreuses lignes

```onion
val each = Access::common().eachLine(logText)

val rows    = Outcome::values(each)     // the 995 that read
val defects = Outcome::defects(each)    // the 5 that did not, with line numbers

foreach d: Defect in defects {
  println("line " + d.origin().line() + ": " + d.expected())
}
```

Utilisez plutôt `lines()` quand un résultat partiel n'a pas de sens : c'est tout ou rien, et les défauts de toutes les mauvaises lignes sont signalés ensemble.

<!-- en: 8c2aa9eb3d -->
## Écriture

Un shape écrit aussi bien qu'il analyse, et les deux concordent :

```onion
val s = Access::common()
s.parse(s.print(row)).get() == row     // true
```

Tous les motifs ne peuvent pas écrire. `\s+` comme séparateur n'a pas d'écriture unique (combien d'espaces ?) ; un tel shape est donc en lecture seule, et il le dit :

```onion
record Pt(x: Int, y: Int) {
  shape loose = re"(-?\d+)\s+(-?\d+)"
}

Pt::loose().canPrint()     // false
```

C'est une question que vous pouvez poser, et non une méthode qui manque en silence.

Certains shapes savent écrire mais refusent une valeur donnée quand l'écrire romprait l'aller-retour. `lines()` et `sepBy(separator)` relient le texte de chaque élément par un délimiteur (un saut de ligne ou le séparateur), afin qu'à la relecture une vraie limite se distingue du contenu d'un élément. Si le texte d'un élément contient déjà ce délimiteur, la jonction créerait en silence un faux élément. Plutôt que de mal écrire, les deux lèvent `IllegalArgumentException` en indiquant l'indice de l'élément fautif :

```onion
val intList: Shape[List[Int]] = intShape.sepBy(",")
intList.print(evilInts)   // throws: element at index 1 contains the separator, ...
```

`shape name = config` offre la même protection un niveau plus haut : une ligne `key = value` va jusqu'au bout de la ligne, et une valeur dont le texte contient un saut de ligne ne peut donc pas non plus être représentée. `print` et `printLossless` lèvent une exception qui nomme le champ fautif, au lieu d'introduire une fausse entrée.

<!-- en: a0f46e4061 -->
## Documents

Nommer un format au lieu d'un motif permet de lire un document structuré, avec les noms des composants comme clés :

```onion
record Person(name: String, age: Int) {
  shape doc = json
}

Person::doc().parse("{\"age\": 30}")
//   name: expected String, found absent
```

Les formats pris en charge sont `json`, `yaml`, `toml` et `config`. Un nom inconnu est une erreur de compilation (E0076).

<!-- en: d1e2b8041e -->
### Listes, enregistrements imbriqués et clés absentes

Un shape `json`, `yaml` ou `toml` lit une structure, et pas seulement des scalaires. Outre les types scalaires, ses composants peuvent être :

- `List[S]` d'un scalaire `S` : un tableau JSON de ce scalaire
- `R`, un enregistrement qui déclare son propre shape json, yaml ou toml : un objet imbriqué
- `List[R]` d'un tel enregistrement : un tableau d'objets
- une énumération avec des `case` qui déclare un shape json : [un objet parmi plusieurs](#one-of-several)
- un enum sans `case` : le nom d'une constante
- une valeur de `java.time`, `BigDecimal`, `BigInteger`, `UUID` ou `URI` : [voir plus bas](#dates-money-and-enums)
- `Map[String, T]` de n'importe lequel d'entre eux : un objet aux clés quelconques
- `T?` de n'importe lequel d'entre eux : la clé peut être absente ou `null`, et le composant vaut alors `null`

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

Un enregistrement imbriqué est lu par son **premier** shape json dans l'ordre de déclaration, ou par son premier shape yaml ou toml s'il n'en a pas de json. L'enregistrement peut être déclaré n'importe où, et même se contenir lui-même (`record Node(name: String, kids: List[Node])`).

Les échecs s'accumulent toujours, et chacun donne le chemin complet de l'endroit où il s'est produit. Un mauvais élément ne masque jamais ses voisins :

```onion
Summary::doc().parse("{\"title\": \"t\", \"decisions\": [\"a\", 3], \"actions\": [{\"owner\": \"o\"}, 5]}")
//   decisions[1]: expected String, found 3
//   actions[0].task: expected String, found absent
//   actions[1]: expected object, found 5
```

Un shape `yaml` lit de la même façon un workflow ou un fichier compose, un shape `toml` un `Cargo.toml`, et chaque défaut indique la ligne :

```onion
record Step(name: String?, uses: String?, run: String?) { shape doc = yaml }
record Job(steps: List[Step]) { shape doc = yaml }

val job = Job::doc().parse(Files::readText("job.yaml"))
job.defects().forEach { d -> println(d) }
// <input>:4: steps[1].run: expected String, found 5
```

<!-- en: 65ae96a76b -->
### Dates, montants et enums

Ces types n'ont pas besoin de leur propre shape :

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

| Composant | Dans le document |
|---|---|
| `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime`, `Instant` | texte ISO 8601 ; en TOML, une date propre au format |
| `Duration` | `1h30m`, `2d 4h`, `1.5s`, `250ms`, ou un texte ISO 8601 comme `PT1H30M`. Écrit en ISO 8601 |
| `BigDecimal`, `BigInteger` | un nombre, lu avec tous ses chiffres ; un texte qui contient un nombre est lu aussi |
| un enum | le nom exact de la constante |
| `UUID`, `URI` | texte |

<!-- en: 5c7ade45af -->
### Valeurs par défaut

La valeur par défaut d'un composant est utilisée quand sa clé est absente d'un document `json`, `yaml`, `toml` ou `config` :

```onion
record Service(host: String, port: Int = 8080, note: String? = "none") {
  shape doc = json
}

println(Service::doc().parse("{\"host\": \"a\"}").get())
println(Service::doc().parse("{\"host\": \"a\", \"note\": null}").get())
// Service(host=a, port=8080, note=none)
// Service(host=a, port=8080, note=null)
```

- Une clé présente est lue comme toujours. Une mauvaise valeur est un défaut, et la valeur par défaut ne la remplace pas.
- Un `null` explicite est conservé pour un `T?`. Pour tout autre composant, c'est un défaut.
- Une valeur par défaut peut lire un composant précédent : `record Span(from: Int, to: Int = from + 1)`.
- `print` écrit tous les composants. `parseLossless` et `printLossless` d'un shape `config` n'ajoutent aucune ligne pour une valeur par défaut utilisée. Un shape `config` ne peut pas écrire `null` pour un composant à valeur par défaut, et lève `IllegalArgumentException`.
- Un shape à expression régulière et `derive!` n'utilisent pas les valeurs par défaut.

<!-- en: c64a14effd -->
### Ce que lit chaque format

Seuls `json`, `yaml` et `toml` lisent des listes, des maps et des enregistrements imbriqués. Un shape à expression régulière ou `config` lit une valeur par composant : un scalaire, une date, un enum, un `BigDecimal`, un `UUID` :

```onion
import { java.time.Instant }

enum Level { INFO, WARN, ERROR }
record Line(at: Instant, level: Level, text: String) from re"(\S+) (\w+) (.*)"

val line = Line::parse("2026-12-24T10:00:00Z WARN disk is full")
println(line?.level())                                        // WARN
println(Line::parse("2026-12-24T10:00:00Z LOUD disk"))        // null: no such Level
```

Comme tous les shapes d'un enregistrement lisent les mêmes composants, un enregistrement qui les mélange a la même limite. E0061 nomme la clause qui ne peut pas lire le composant.

Un shape à expression régulière ou `config` accepte néanmoins `T?`, comme les autres : une clé absente, ou un groupe de capture qui n'a pas participé à la correspondance, se lit `null`, et non comme la valeur de substitution non nulle que reçoit un composant non nullable absent (`""` pour une `String`). `derive!(Json, Yaml)` accepte aussi `T?` : une clé absente ou un null JSON se lit `null`, et un composant `null` s'écrit comme un vrai `null` JSON/YAML, sans omettre la clé. Dans les deux cas, une clé présente du mauvais type fait échouer tout l'enregistrement.

<!-- en: c74b8c01ce -->
### Un parmi plusieurs {#one-of-several}

Une énumération avec des `case` lit un objet qui est d'une sorte parmi plusieurs. La clé `type` dit laquelle :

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

| Valeur | Texte |
|---|---|
| `new Renamed("Plan")` | `{"type":"Renamed","title":"Plan"}` |
| `new Closed()` | `{"type":"Closed"}` |

- La clause se place avant le premier `case`.
- Un `type` inconnu ou absent est un défaut situé à `type` qui énumère les cas.
- Le JSON Schema est un `anyOf`, et le type TypeScript est une union.

<!-- en: d62ad7f053 -->
### Un JSON Schema pour une sortie structurée

Un shape json peut décrire les documents qu'il lit sous forme de JSON Schema, la forme qu'attend le mode de sortie structurée d'un LLM. L'enregistrement est alors l'unique description de la réponse, au lieu d'un enregistrement accompagné d'un schéma écrit à la main qu'il faut garder synchronisé :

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

Chaque objet est fermé (`additionalProperties: false`) et exige chaque composant non nullable sans valeur par défaut ; un composant nullable admet `null`. Les entiers deviennent `integer`, et `Double`/`Float` deviennent `number`. Le schéma est un texte JSON ; `Json::parse` en fait une map à inclure dans le corps d'une requête.

`hasJsonSchema()` indique si un shape en est capable. Seul un shape json l'est ; le `jsonSchema()` de tout autre shape lève une exception plutôt que de décrire des documents qu'il ne lit pas.

`describe(component, text)` attache une `"description"` à un composant, pour les consignes par champ que porte un schéma écrit à la main. La qualité d'une sortie structurée en dépend, et cela ne demande aucun changement du langage :

```onion
val schema = Summary::doc()
  .describe("title", "a one-line summary of the decision")
  .describe("risk", "1 (low) to 5 (high)")
  .jsonSchema()
```

Il renvoie un nouveau shape ; l'analyse et l'écriture ne changent pas, et les appels s'enchaînent. Il lève `UnsupportedOperationException` là où `jsonSchema()` échouerait, et `IllegalArgumentException` pour un nom de composant que le shape n'a pas.

<!-- en: 05c294239e -->
## Fichiers et URL

```onion
val one  = file"person.json".read(Person::doc())
val many = file"access.log".eachLine(Access::common())
val api  = http"https://example.com/p".read(Person::doc())
```

Chaque défaut porte le chemin ou l'URL ; un échec dit donc *quelle* ressource est en cause. Un fichier illisible est aussi un défaut, et non une exception : lire quelque chose qui n'est peut-être pas là est le cas ordinaire à une frontière.

La méthode s'appelle `read`, et non `as`, car `as` est le mot-clé de conversion.

<!-- en: c690ea02eb -->
## Shapes sans perte : L1 et L2

Tout shape qui écrit garantit **L1**, la loi d'aller-retour : `parse(print(v)) == Ok(v)`. La loi inverse, **L2**, `print(parse(t)) == t`, est fausse en général, pour des raisons ordinaires : `"007"` est un `Int` tout à fait valable qui s'écrit `"7"`, et deux documents qui ne diffèrent que par les espaces s'analysent de la même façon. Un shape qui respecte aussi L2 est **sans perte**, et c'est sur cette propriété que repose le fait de modifier puis réécrire.

`shape name = config` est le premier shape sans perte : un document `key = value` avec commentaires. `parseLossless` renvoie la valeur accompagnée d'un `Residue`, c'est-à-dire tout ce que le shape n'a pas consommé : commentaires, lignes vides, ordre des clés, espacement, clés inconnues et écriture d'origine de chaque valeur. `printLossless` réassemble les deux :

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

L'essentiel est le prédicat `ensures result` : L2 n'est pas un commentaire, elle est vérifiée automatiquement à la compilation, et un shape qui cesserait de la respecter cesserait de compiler. La modification passe par la même paire : changez un composant, et seul l'emplacement de sa valeur est réécrit ; un composant *inchangé* garde son écriture d'origine, et `007` reste donc `007` à moins que le programme ne change vraiment le port.

L'absence de perte est une affirmation, pas un acquis : `isLossless()` répond honnêtement, un shape avec perte refuse `parseLossless` au lieu de faire semblant avec un résidu vide, et un résidu n'est accepté que par le shape qui l'a produit.

Une valeur `String` dans un fichier de configuration suit une seule règle : le texte entre guillemets doubles est pris tel quel, et tout le reste est débarrassé des espaces aux extrémités. `print` ne met des guillemets que si nécessaire (espaces aux extrémités, `"` au début ou ` #` dans le texte) ; un aller-retour L1 ne perd donc jamais d'espace :

| Dans le fichier | Se lit |
|---|---|
| `name = "Alice"` | `Alice` |
| `name =   Alice  ` | `Alice` |
| `name = "  Alice  "` | `  Alice  ` |
| `name = Alice   # admin` | `Alice` |
| `name = "A #1"  # admin` | `A #1` |
| `name = a#b` | `a#b` |

Un espace suivi de `#` commence un commentaire de fin de ligne, dans tout composant. Mettez entre guillemets une valeur qui a besoin de ` #`. Une modification par `printLossless` conserve le commentaire de la ligne.

Entre les guillemets, `\"` est un guillemet et `\\` une barre oblique inverse ; toute autre barre oblique inverse reste telle quelle. Une valeur entre guillemets sans `"` fermant, ou avec un `"` nu à l'intérieur, est un `Defect` sur sa ligne.

<!-- en: 3c7a3189b5 -->
### Modifier un fichier à travers la lentille

`Lossless` est une lentille : `edit` concentre la modification sur la valeur, et `render` réassemble le texte grâce au résidu. Avec `file"..."` qui fournit une lecture fidèle à l'octet près, « changer une clé de la configuration sans la détruire », la tâche que tout éditeur de configuration improvisé rate, tient en trois lignes ; et dans un `tool`, la réécriture est un effet déclaré et vérifié :

```onion
val lens = file(path).readLossless(Server::cfg()).get()
val out  = lens.edit { v -> v.copy(port = 9090) }.render()
Files::writeText(path, out)
```

Ensuite, `diff` montre exactement une ligne changée. La démonstration (`run/ConfigEditDemo.on`) l'exécute comme un tool ; `--plan` montre donc la lecture et l'écriture avant que quoi que ce soit ne se produise.

<!-- en: 6023207c41 -->
## Vérifier un shape à la compilation

Une `static def` qui renvoie `Boolean` et déclare `ensures result` s'exécute à la compilation ; la propriété d'aller-retour peut donc être vérifiée automatiquement. Avec des paramètres, elle est vérifiée par échantillonnage :

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

Un prédicat dont le type d'un paramètre ne peut pas être échantillonné est une erreur (E0113), et non une omission silencieuse : une vérification qui ne s'exécute pas ne doit pas passer pour une vérification réussie.

<!-- en: 13975a5aed -->
## Écrire votre propre shape

Les dérivations fournies (`re""`, `json`, `yaml`, `toml`, `config`) forment volontairement un ensemble fermé, et leurs lois les accompagnent. Pour un format que le compilateur ne connaît pas (enregistrements à largeur fixe, trames binaires, protocole maison), implémentez directement `onion.Shape[T]` :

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

Les combinateurs `eachLine`, `sepBy`, `xmap` et `orElse` sont offerts, et les échecs parlent le même vocabulaire `Outcome`/`Defect` que tous les shapes fournis.

La compilation vérifie l'aller-retour d'un shape que vous écrivez, sans que vous le demandiez. Elle génère des valeurs d'échantillon et exige que `parse(print(v))` redonne `v` :

- Une valeur qui ne revient pas à l'identique est une erreur de compilation (**E0114**), et le message la montre.
- Redéfinissez `printable(v)` si le shape ne peut écrire que certaines valeurs.
- Un type de valeur impossible à échantillonner donne l'avertissement W0022, et un shape qui fait des entrées-sorties, W0023.
- Un shape qui ne fait qu'analyser le dit par `canPrint(): false`, et n'est pas vérifié.

Un prédicat comme `fixedWidthL1` ajoute une valeur que vous avez choisie. S'il est faux, c'est E0113.

<!-- en: 7b40655664 -->
## Quand utiliser directement `Shapes`

`onion.Shapes` offre, sous forme d'API ordinaire, les quatre mêmes constructions que dérive `shape name = ...`, pour un shape portant sur un type que vous n'avez pas déclaré :

- `Shapes::regex` : la forme `re"..."`
- `Shapes::json` : la forme `json` ; sa surcharge à cinq arguments prend les étiquettes de composant étendues (`List[Int]`, `Nested`, un `?` final) et, pour chaque composant, une fonction qui renvoie le shape imbriqué
- `Shapes::yaml` : la forme `yaml`
- `Shapes::toml` : la forme `toml`
- `Shapes::config` : la forme `config`, sans perte (`parseLossless`/`printLossless`) comme `shape name = config`

<!-- en: 357ead54ab -->
## Voir aussi

- [Scripts](scripting.md) : littéraux à préfixe, `|>`, CLI automatique
- [Spécification du langage](../reference/specification.md#records)
- `run/BrokenLogDemo.on` : le tout dans un seul programme
