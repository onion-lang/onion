<!-- en: 2b9b93955e -->
# Spécification du langage

Cette page résume la syntaxe et la sémantique d'Onion telles que le compilateur actuel les met en œuvre. Pour la syntaxe, l'analyseur `OnionFastParser.on` fait autorité.

<!-- en: fe2f18f744 -->
## Structure lexicale

<!-- en: aacfefb60c -->
### Mots-clés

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

Un mot-clé peut servir d'identificateur entre accents graves : `` `class` ``.

Deux groupes se passent d'accents graves là où ils ne peuvent pas être des mots-clés :

- `type`, `record`, `instance` et `forward` sont des noms, sauf si une déclaration suit : `val type = 1`, `record Token(type: Kind)`, `foreach record in rows { }`.
- Tout mot-clé sauf `class`, `this`, `super` et `new` est un nom après `.`, `?.` ou `::`, et après `def` suivi d'une signature : `p.or(q)`, `token.type()`, `Thread::yield()`, `def is(kind: Kind): Boolean`.

`self` reste réservé, mais il est retiré : l'utiliser donne l'erreur E0117. Écrivez `this` pour l'instance courante.

<!-- en: aac8b38130 -->
### Identificateurs

- Ils commencent par une lettre ou un tiret bas, suivi de lettres, de chiffres ou de tirets bas
- Ils distinguent majuscules et minuscules

<!-- en: 4149cd9a83 -->
### Littéraux

**Littéraux entiers** (le tiret bas peut grouper les chiffres dans tout littéral numérique) :
- Décimal : `42`, `1_000_000`
- Hexadécimal : `0xFF`, `0xFF_FF`
- Binaire : `0b1010`, `0b1010_1010`
- Octal : `077`

Le suffixe choisit le type : `B` (Byte), `S` (Short), `L` (Long) ; un entier sans suffixe est un `Int`.

**Virgule flottante :** `3.14`, `1.23e10`, `1_234.5`. Par défaut, c'est un `Double` ; `f`/`F` donne un `Float`, et `D` indique explicitement un `Double`.

**Chaînes :** `"text"` avec les échappements habituels ; `"""..."""` pour plusieurs lignes. L'interpolation insère des expressions avec `#{expr}` (des littéraux de chaîne imbriqués y sont permis). `#{expr,8}` complète la valeur à 8 colonnes, alignée à droite ; `#{expr,-8}` l'aligne à gauche. `#{expr:.2f}` met en forme un nombre : voir [Format](stdlib.md#format-module).

**Caractères :** `'A'`, `'\n'`. **Booléens :** `true`, `false`. **Nul :** `null`.

**Littéraux de collection :** `[1, 2, 3]` crée une `List` ; `["a": 1, "b": 2]` crée une `Map` qui garde l'ordre d'insertion ; `[:]` est la map vide.

**Intervalles :** `a..b` (borne incluse) et `a..<b` (borne exclue), que `foreach` parcourt sans créer de collection. Deux `Int` forment un `onion.Range` ; les intervalles dont les bornes sont des `Long`, `Char` ou `LocalDate` se parcourent aussi, et ceux de tout autre type ordonné ne répondent qu'à `in` : voir [les intervalles d'autres valeurs](stdlib.md#ranges-of-other-values).

<!-- en: 81438b58a8 -->
## Système de types

<!-- en: 40440dd8d8 -->
### Types primitifs

| Type | Taille |
|------|------|
| `Byte` / `Short` / `Int` / `Long` | Entiers de 8/16/32/64 bits |
| `Float` / `Double` | IEEE 754 |
| `Char` | Unicode sur 16 bits |
| `Boolean` | `true`/`false` |

Les noms à majuscule initiale désignent les primitifs ; les classes enveloppes sont disponibles sous les noms `JByte`, `JInteger`, `JDouble`, etc. Là où un `Object`/`Number` est attendu, la mise en enveloppe est automatique.

<!-- en: 698272662e -->
### Types référence

- **Types de classe ou d'interface**, y compris les génériques appliqués : `List[String]`, `Box[T]`
- **Types de tableau** : `T[]`, `T?[]` (éléments nullables), multidimensionnels `T[][]`
- **Types de fonction** : `Int -> Int`, `(Int, Int) -> String`
- **Types nullables** : `T?`, décrits plus bas
- **Type nul** (le type de `null`) et **type vide** (expressions qui ne rendent pas la main, comme `return`/`throw`/`break`/`continue`)

<!-- en: 2d97681940 -->
### Types nullables et sûreté face à null

`T` ne peut pas contenir `null` ; `T?` le peut. `T → T?` s'élargit implicitement ; `T? → T` demande d'extraire la valeur :

- `x?.member` : appel sûr, dont le résultat devient nullable
- `xs?[i]`, `xs?[1..3]` : indexation sûre
- `x ?: default` : Elvis ; quand la valeur de repli ne peut pas être null, le résultat n'est plus nullable
- `x!!` : assertion de non-nullité (lève `NullPointerException` si la valeur est null)
- Conversions intelligentes : `if x != null { ... }` restreint les variables locales immuables et les paramètres jamais réaffectés ; les tests `is` restreignent de la même façon, et `!(cond)` échange la branche restreinte
- Il en va de même pour un chemin qui donne chaque fois la même valeur, comme `task.due()` : composants d'enregistrement et champs `val`, à partir d'une variable locale immuable, de `this` ou d'un `val` statique. `a?.b() != null` affine à la fois `a` et `a.b()`
- Affecter le littéral `null` à un type non nullable donne un avertissement (W0012)
- `Object` accepte toute valeur nullable (c'est le type le plus général, comme `Any` en Scala)

<!-- en: 2d0155a2ca -->
### Génériques

Génériques par effacement, avec la syntaxe `[]` : `class Box[T]`, `def first[T](xs: List[T]): T`, `record Pair[A, B](first: A, second: B)`. Les jokers `?`, `? extends T` et `? super T` sont acceptés dans les arguments de type.

Les types primitifs peuvent servir d'arguments de type. Ils sont enveloppés en interne (`Int` -> `Integer`) ; du code Onion peut donc implémenter des interfaces génériques Java comme `Comparator[Int]` avec des paramètres de type primitif. Le compilateur génère les méthodes de pont nécessaires entre la signature effacée et enveloppée et l'implémentation primitive.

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

La nullabilité des paramètres de type suit Kotlin :

- Un simple `[T]` accepte des arguments de type nullables (`Box[String?]`) ; dans le corps générique, on ne peut pas accéder directement aux membres d'une valeur de type `T` (E0057) avant de l'avoir restreinte avec `?.`, `?:`, `!!` ou un test de null
- `[T extends B]` limite `T` aux types non nullables et permet l'accès direct ; `[T extends B?]` admet de nouveau les nullables, avec la borne `B`
- Les variables de type des classes Java sont dites *de plateforme* : permissives dans les deux sens

<!-- en: 0faf91adc8 -->
### Conversions de type

L'élargissement (`Byte → Short → Int → Long → Float → Double`, `Char → Int`) est automatique. Le rétrécissement demande `as` :

```onion
val i: Int = (3.14 as Int)
```

`as` est aussi la conversion de référence : `(obj as JButton).getText()`. `expr is Type` teste le type à l'exécution.

<!-- en: bd0612b2e9 -->
## Déclarations

<!-- en: f56d9f4804 -->
### Variables

```onion
val name: Type = expr     // immutable
var name: Type = expr     // mutable
val inferred = expr       // local type inference
val (a, b) = recordValue  // destructuring (records / Map.Entry / a List or array by index)
```

<!-- en: 057c4286e1 -->
### Fonctions

```onion
def name(param: Type, opt: Type = default): ReturnType { body }
def name(param: Type): ReturnType = expression      // expression body
def vararg(parts: String...): String { ... }        // varargs
def generic[T](x: T): T { ... }                     // method type params
```

À l'appel, les arguments peuvent être nommés (`f(b = 2, a = 1)`) ; les paramètres omis prennent leur valeur par défaut. Méthodes, constructeurs et enregistrements acceptent tous les arguments nommés et les valeurs par défaut. Les arguments sont évalués dans l'ordre où ils sont écrits.

<!-- en: 1b62c73e46 -->
### Classes

```onion
class Name [TypeParams] [(primary params)] [extends Super[(args)]] [conforms I1, I2] {
  sections
}
```

**Constructeurs primaires :** les paramètres `val`/`var` déclarent des champs publics (final ou modifiables), affectés automatiquement, ou des champs ayant l'accès écrit devant eux (`private val key: String`). Les paramètres simples n'existent que dans le constructeur : `extends Super(args)` et les initialiseurs des champs d'instance les lisent, pas les méthodes (E0002). Le corps de la classe est facultatif.

```onion
class Point(val x: Int, val y: Int)
class Dog(name: String, val breed: String) extends Animal(name)
```

**Les constructeurs secondaires** se déclarent avec `def this` et délèguent à un autre constructeur de la classe avec `: this(...)`. Dans une classe qui a un constructeur primaire (une liste de paramètres, des arguments sur `extends`, ou les deux), chaque secondaire doit lui déléguer (E0087), sauf un unique `def this { ... }` sans paramètre, qui s'exécute après les initialiseurs des champs à chaque construction ; seul le primaire appelle le constructeur de la superclasse et range les champs des paramètres `val`/`var`. Une classe sans primaire peut déclarer des constructeurs `def this`, qui appellent implicitement le constructeur sans argument de la superclasse.

```onion
def this(params) : this(args) { body }   // delegate to a sibling constructor
def this(params) { body }                // only in a class with no primary
def this(params) throws E1, E2 { body }  // `throws` as on a method, after any `: this(args)`
```

Les membres sont privés par défaut ; les sections `public:` / `protected:` / `private:` fixent l'accès. Un membre `internal` ne suit pas la section : il n'est visible que dans son module et, sur la JVM, il est privé au paquet, comme un type `internal`. Un membre ou une classe Java sans modificateur d'accès ne s'utilise, de même, que depuis le module qui porte le nom de son paquet. `static def` déclare des méthodes statiques, `static val` des constantes. Les initialiseurs de champs s'exécutent dans l'ordre de déclaration, après que le constructeur primaire a rangé ses paramètres, et seulement dans ce constructeur. Dans les arguments de `: this(...)` ou de `extends B(...)`, on ne peut lire ni `this` ni un champ (E0090) ; un cycle de délégation est refusé (E0088) ; enregistrements et enums ne peuvent pas déclarer d'autre constructeur (E0089). Un enregistrement peut déclarer un seul `def this { ... }` sans paramètre ni `return` : il s'exécute dans le constructeur canonique, sur les composants, avant qu'ils soient rangés.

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

Les méthodes qui ont un corps deviennent des méthodes par défaut de la JVM. `sealed interface` limite les implémentations à l'unité de compilation et active la vérification d'exhaustivité dans `match`. Le fichier de classe énumère les sous-types, comme en Java. Un `match` dans un autre module est donc vérifié lui aussi, et une classe ou une lambda de ce module ne peut pas implémenter l'interface (E0018).

<!-- en: 61a9ad3897 -->
### Types d'annotation

```onion
annotation Route(path: String, method: String = "GET") on METHOD, TYPE retention RUNTIME
```

Ceci déclare un type d'annotation destiné au code Java et à la réflexion.

- Un composant est un primitif, `String`, `Class`, un enum, une autre annotation, ou un tableau à une dimension de l'un d'eux.
- Une valeur par défaut est un littéral, ou une liste de littéraux pour un tableau.
- `on` énumère des noms de `java.lang.annotation.ElementType`. Omettez-le pour autoriser toutes les déclarations.
- `retention` vaut `SOURCE`, `CLASS` ou `RUNTIME` (la valeur par défaut).

Tout le reste donne E0120. Le code Onion ne peut pas encore placer une telle annotation sur ses propres déclarations.

<!-- en: df3af3af3e -->
### Types imbriqués

Le corps d'une classe, d'un enregistrement ou d'un enum peut déclarer des types `class`, `record`, `interface` et `enum` dans n'importe quelle section d'accès. Celui d'une interface ou d'un trait aussi ; ses types imbriqués sont publics :

```onion
class Parser {
public:
  record Result(n: Int)
  static def run(): Result = new Result(1)
}
val r: Parser.Result = Parser::run()
```

Un type imbriqué est statique : il ne détient pas d'instance de son hôte et ne voit pas ses paramètres de type. À l'intérieur de l'hôte (et des types qui y sont imbriqués), son nom simple est résolu en premier ; à l'extérieur, c'est `Host.Name`. Il devient la classe membre `Host$Name`. Un type imbriqué écrit dans une section `private:`, ou avant la première section, ne peut être nommé que dans le type le plus externe qui le contient (E0015). Les cas d'un enum `case` imbriqué sont imbriqués dans le même hôte que l'enum.

<!-- en: 646182625b -->
### Enregistrements

```onion
record Point(x: Int, y: Int)
record Pair[A, B](first: A, second: B) conforms SomeInterface
```

Les composants deviennent des champs final privés avec des *méthodes* d'accès publiques (`p.x()`) ; `equals`/`hashCode`/`toString`/`copy` sont générées. `copy` permet les copies complètes et les copies partielles, par position ou par nom (`p.copy(y = 9)`). Les enregistrements se déstructurent dans `val (a, b) = p` et dans les motifs de `match`.

Un enregistrement peut aussi avoir un corps `{ ... }` de méthodes (d'instance, fabriques statiques, auxiliaires privées et opérateurs), comme une classe ou un enum. Un membre placé avant la première section d'accès est privé, comme dans une classe. Les méthodes voient les méthodes d'accès générées :

```onion
record Fraction(num: Int, den: Int) {
public:
  static def of(n: Int, d: Int): Fraction { ... }
  def plus(o: Fraction): Fraction =            // backs the `+` operator
    Fraction::of(num() * o.den() + o.num() * den(), den() * o.den())
}
```

Le corps peut aussi déclarer des champs. Un `static val` est une constante du type de l'enregistrement (`Fraction::ZERO`). Un champ d'instance est initialisé après le rangement des composants, à chaque construction, `copy` comprise. Ce n'est pas un composant : `equals`, `hashCode`, `toString`, `copy` et les motifs l'ignorent, et un champ qui porte le nom d'un composant donne E0009.

<!-- en: 6a7068fd9d -->
#### Enregistrements avec motif (`from re"..."`)

Un enregistrement peut obtenir un analyseur typé si un littéral d'expression régulière suit immédiatement la liste des composants (avant les supertypes de `conforms`). `from` est un mot-clé contextuel, reconnu seulement quand un littéral d'expression régulière le suit immédiatement ; il reste donc utilisable comme identificateur ordinaire :

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"
```

Deux méthodes statiques sont générées :

- `Access::parse(s: String): Access?` : correspondance ANCRÉE sur la chaîne entière. Chaque groupe de capture est converti dans le type déclaré de son composant, et l'enregistrement est renvoyé en cas de succès. Si rien ne correspond **ou** si une conversion échoue (par exemple un `status` non numérique), elle renvoie `null`, qui se combine bien avec les conversions intelligentes et l'opérateur Elvis.
- `Access::parseAll(text: String): List[Access]` : découpe `text` en lignes, analyse chacune, écarte les `null` et renvoie les correspondances.

Les types de composant acceptés sont les scalaires `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, un enum, une valeur de `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, et la forme `T?` de chacun. Le nombre de groupes de capture doit être égal au nombre de composants, et l'expression régulière doit être valide. Les deux sont vérifiés à la compilation (un nombre différent donne **E0060**, une expression mal formée **E0059**), et un type de composant non accepté donne **E0061**.

<!-- en: ec0302bea4 -->
#### `shape` : une frontière nommée pour un enregistrement

Une clause `shape name = re"..."`, écrite dans le corps entre accolades d'un enregistrement, génère une méthode statique qui renvoie un `Shape[R]` : une correspondance entre texte et enregistrement, qui est une valeur comme une autre et peut fonctionner dans les deux sens. `shape` est un mot-clé contextuel, reconnu seulement à cet endroit ; il reste donc utilisable comme identificateur ordinaire.

```onion
record Access(time: String, method: String, path: String, status: Int) {
  shape v1 = re"(\S+) (\w+) (\S+) (\d+)"
  shape v2 = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
}

val rows = Access::v1().eachLine(logText)
```

Un shape peut aussi lire un document structuré plutôt qu'une ligne, si l'on nomme un format au lieu d'un motif :

```onion
record Person(name: String, age: Int) {
  shape doc = json
  shape cfg = yaml
}
```

Ici, les noms des composants sont les clés du document. Une clé absente et une valeur du mauvais type sont des défauts, et un document mal formé indique la ligne en cause. Un nom de format inconnu donne **E0076**.

Les composants d'un shape `json`, `yaml` ou `toml` peuvent aller au-delà des scalaires : un enum ; une valeur de `java.time`, `BigDecimal`, `BigInteger`, `UUID` ou `URI` ; un enregistrement ou un enum `case` qui déclare lui-même un tel shape (lu par son premier shape json ou, à défaut, par le premier yaml ou toml) ; `List[T]` et `Map[String, T]` de ceux-ci ; et `T?` de n'importe lequel, ce qui signifie que la clé peut être absente ou `null`. Une clé absente prend la valeur par défaut du composant s'il en a une, y compris dans `config`. Un défaut à l'intérieur d'une structure porte son chemin (`actions[2].owner`), et `jsonSchema()` décrit sous forme de JSON Schema les documents que lit un shape `json`. Un shape `config` ou d'expression régulière n'accepte ni listes, ni maps, ni enregistrements imbriqués (**E0061**, qui nomme la clause).

Un enregistrement peut porter **plusieurs** shapes, de n'importe quels formats. Pour un shape d'expression régulière, les types des composants, le nombre de groupes (**E0060**) et l'expression (**E0059**) sont vérifiés comme pour `from`.

Ce qu'un shape apporte et que `from` n'a pas :

- **Un échec est une valeur qui a une position.** `parse` renvoie `Outcome[R]`, et chaque défaut dit d'où il vient. Quand le texte entier ne correspond pas, le `path` du défaut est vide. Le `parse` de `from` renvoie `null` pour tout échec.
- **Tous les mauvais champs à la fois.** Lire `"abc,def"` comme deux `Int` signale deux défauts.
- **Aucune ligne perdue.** `eachLine` renvoie un `Outcome` par ligne. `Outcome::values` donne les lignes lues, et `Outcome::defects` celles qui ont échoué, avec leur numéro. `parseAll` écarte ces lignes.
- **Il dit s'il sait écrire.** `canPrint()` vaut `false` quand le motif n'a pas une écriture unique, comme avec un séparateur `\s+`.

Le shape est reconstruit à chaque appel ; gardez-le dans un `val` quand vous lisez beaucoup d'entrées. `onion.Shapes::regex` est la même construction sous forme d'API ordinaire, pour un shape sur un type que vous n'avez pas déclaré.

<!-- en: be44eff58f -->
#### `derive!` : sérialisation dérivée pour les enregistrements

`derive!(Format, ...)`, après la liste des composants d'un enregistrement, fait écrire au compilateur ses méthodes de sérialisation. Il se place après une clause `from re"..."` et avant `conforms`.

```onion
record User(name: String, age: Int) derive!(Json)
record Config(host: String, port: Int, debug: Boolean) derive!(Json, Yaml)
record Point(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json, Yaml)
  conforms Printable
```

Les marqueurs acceptés sont **`Json`** et **`Yaml`** ; un marqueur inconnu donne **E0063**. Pour chaque marqueur, le compilateur génère deux méthodes statiques sur l'enregistrement :

| Marqueur | Méthode générée | Méthode générée |
|--------|-------------------|-------------------|
| `Json` | `R::fromJson(s: String): R?` | `R::toJson(v: R): String` |
| `Yaml` | `R::fromYaml(s: String): R?` | `R::toYaml(v: R): String` |

Les méthodes dérivées sont statiques. Un appel sur la valeur, `v.toJson()`, exécute `R::toJson(v)`, et il en va de même pour `toYaml` et `toMap`. Une méthode, un composant ou une extension de ce nom passe en premier. Dans `record P(toJson: Int, n: Int) derive!(Json)`, `p.toJson()` est la méthode d'accès du composant et `P::toJson(p)` est la sérialisation.

`Json` donne aussi `R::fromJsonList(s: String): List[R]`, et `Yaml` donne `R::fromYamlList(s: String): List[R]`. Chacune lit une liste au premier niveau. Un élément qui ne convient pas est sauté. Un texte mal formé, ou un premier niveau qui n'est pas une liste, donne une liste vide.

- `fromJson` et `fromYaml` renvoient `null` quand le texte ne s'analyse pas ou qu'une valeur ne se convertit pas. Elles ne lèvent jamais d'exception.
- Pour un composant NaN ou infini, `toYaml` lève `IllegalArgumentException`, car YAML ne saurait pas le relire. `toJson` écrit `null` à cet endroit, et `fromJson` du résultat renvoie `null`.
- Pour des valeurs finies, l'aller-retour donne la même valeur : `fromJson(toJson(v)) == v`.

Les types de composant acceptés sont les scalaires `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, un enum, une valeur de `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, et la forme `T?` de chacun. Une date ou un enum s'écrit comme une chaîne, et un `BigDecimal` comme un nombre avec tous ses chiffres. Un composant d'un autre type donne **E0062**. `derive!` peut coexister avec `from re"..."` sur le même enregistrement ; les deux fonctions sont indépendantes.

<!-- en: 2869c2b6ee -->
#### Prédicats de contrat : vérifier la spécification à la compilation

Un `static def` qui renvoie `Boolean` et énonce `ensures result` est un **prédicat de contrat**. Le compilateur l'exécute pendant la compilation (après la vérification des types, avec `--contracts check`, la valeur par défaut). Un prédicat qui échoue est une **erreur de compilation**, pas d'exécution. Au premier niveau, le même prédicat est un simple `def`.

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

**Sans paramètre** : une assertion concrète. Le compilateur l'évalue et exige `true`. Si elle vaut `false` ou lève une exception, la compilation échoue avec **E0113**.

**Avec des paramètres** : une propriété. Le compilateur génère un jeu de valeurs d'essai pour chaque paramètre (valeurs limites, négatives et cas aléatoires) et exécute le prédicat dessus. Si l'une d'elles le contredit, la compilation échoue avec **E0113** et un rapport qui donne le contre-exemple et les `--contract-seed` / `--contract-samples` qui le reproduisent. Les paramètres peuvent être des types scalaires acceptés par `derive!` (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`) ou du type de l'enregistrement lui-même. Un type de paramètre dont on ne sait pas tirer de valeurs donne aussi E0113 ; il n'est jamais sauté en silence.

Seul `ensures result` tel quel marque un prédicat. Une fonction `Boolean` avec une autre postcondition, comme `ensures result == (x > 0)`, décrit la fonction et n'est pas exécutée.

Un corps en bloc se termine par `return` ; un corps en expression utilise `= expr` :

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

La propriété est vérifiée à chaque compilation. Une modification du motif qui casse l'aller-retour fait échouer la compilation.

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

Les enums deviennent des enums de la JVM : `name()`, `ordinal()`, `values()` et `valueOf(String)` fonctionnent. Les paramètres, écrits comme ceux d'un enregistrement, deviennent des champs final avec des méthodes d'accès. Les membres placés après la liste des constantes déclarent des méthodes et des champs ; ceux d'avant la première section d'accès sont privés. Un `static val` est initialisé après les constantes, et celui qui a le type de l'enum lui-même (`static val first: Color = Color::RED`) n'est pas une constante : `values()` et `match` ne le comptent pas. Un paramètre peut déclarer une valeur par défaut (`enum Level(code: Int, tag: String = "")`) ; la constante qui omet l'argument la reçoit (`LOW(1)`), comme pour un enregistrement. Les arguments peuvent être nommés, comme dans `new R(...)` : `HIGH(9, tag = "!")`. Un `match` sur un enum vérifie l'exhaustivité quand il n'y a pas de `case _`.

<!-- en: 58a5e1f5c5 -->
#### Types de données algébriques (cas avec `case`)

Avec le mot-clé `case`, chaque cas déclare ses propres champs, et l'`enum` devient une somme de produits (un ADT à la Scala 3) au lieu d'un `java.lang.Enum` homogène :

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

Un enum avec `case` est traduit en une `sealed interface` avec un `record` par cas (les méthodes du corps de l'enum deviennent des méthodes par défaut de l'interface) ; l'exhaustivité (`E0042`) et les motifs de `match` s'appliquent donc. Les cas avec données ont des champs typés et des méthodes d'accès ; un cas unique (`case Origin`) est un enregistrement sans champ, créé par `new Origin()`. `Shape.Circle` désigne le même enregistrement que `Circle`. Un tel enum est une hiérarchie scellée, pas un `java.lang.Enum`, et n'a donc pas `values()`/`valueOf()`/`ordinal()`. Mélanger des paramètres communs à l'enum avec des cas `case` est une erreur de compilation (E0098), de même qu'un champ ou un `def this` dans son corps (E0121).

Avant son premier cas, un tel enum peut déclarer un shape JSON. La clé `type` contient le nom du cas, et les champs du cas se trouvent à côté :

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Closed
}

Event::doc().print(new Renamed("Plan"))      // {"type":"Renamed","title":"Plan"}
Event::doc().parse("{\"type\":\"Closed\"}")    // Ok(value=Closed())
```

- Chaque cas suit les règles d'un enregistrement doté d'un shape `json`, et reçoit lui aussi ce shape.
- Le shape `json` d'un enregistrement peut contenir l'enum, une liste de celui-ci ou `Event?`.
- Un enregistrement qui rejoint l'enum hors de son corps (`conforms Event`) n'est pas dans le shape : `printable` vaut `false` pour lui, et `print` lève une exception.
- Les autres formats, les enums génériques, les enums sans cas et un champ nommé `type` donnent **E0122**.

<!-- en: 0506654ac7 -->
### Extensions

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}
```

Un bloc peut déclarer des paramètres de type après le mot-clé ; ils sont visibles dans le type receveur et dans chaque méthode, et sont déduits du receveur à l'appel :

```onion
extension[T extends Comparable[T]] List[T] {
  def biggest(): T { ... }
}
```

Les fichiers compilés ensemble voient leurs extensions mutuelles. Celles d'une bibliothèque compilée parviennent à un fichier qui importe son module avec un joker, ou qui appartient au même module :

```onion
import { geo.text.* }        // every extension of module geo.text
println("a".shout())
```

- `import { geo.text.Point }` n'apporte que la classe.
- Les fichiers sans module voient les extensions des fichiers de classe sans module. Les tests d'un projet voient donc celles de son `src/`.
- Votre propre extension remplace celle d'une bibliothèque qui a le même receveur et les mêmes paramètres.
- Deux bibliothèques ayant la même extension rendent l'appel ambigu (E0006).

<!-- en: 36a46c4ddb -->
### Définitions de syntaxe

`syntax(name)`, au premier niveau d'un fichier, définit une macro. Son motif donne à chaque partie un type syntaxique, et chaque utilisation est vérifiée avec lui avant d'être développée. Les règles se trouvent dans [Macros](../guide/macros.md).

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = { ... }
```

- Un autre fichier l'importe par `import syntax { timing.seconds }` ou `import syntax { timing.* }`, après son `import { ... }`. L'utiliser dans le fichier qui la définit, ou sans l'importer, donne E0124.
- Une utilisation qui ne correspond pas au motif donne E0123, ou E0127 avec le message propre à la définition.
- `import syntax` cherche un module parmi les fichiers compilés, à côté du fichier qui importe, ou dans le classpath.
- Un modèle de la forme `x match { case k: Literal[Int] if k.value < 0 => ...; case _ => ... }` choisit sa branche pendant la compilation. `x.text` est le texte source d'un argument.
- Une définition qui ne peut pas fonctionner donne E0126. Un import faux ou ambigu donne E0125.

<!-- en: 37387f7b6e -->
### Alias de types

```onion
type Names = List[String]
type Table[K, V] = Map[K, List[V]]
```

Les alias restent valables après la compilation. `import { geo.* }` apporte ceux du module `geo`, et `import { geo.Names }` ou `import { geo.Names as N }` en apporte un.

<!-- en: 4d1da67d22 -->
### Fonctions et valeurs de premier niveau d'une bibliothèque

`import { geo.* }` apporte aussi les fonctions et les valeurs de premier niveau du module `geo`. Un fichier du même module n'a pas besoin d'import. Les noms de ce fichier, les imports statiques et les fichiers compilés avec lui passent avant ceux d'une bibliothèque. Un `internal def` n'est visible que dans son module.

<!-- en: afb7f8ab93 -->
### Délégation

```onion
class MyClass conforms Interface {
  forward val member: Interface
  ...
}
```

`forward` délègue automatiquement au membre les méthodes de l'interface.

<!-- en: 8e2e58b817 -->
## Instructions et expressions

Les structures de contrôle sont des expressions : un bloc vaut sa dernière expression, `if`/`match`/`try` produisent des valeurs, les boucles valent `void`, et `return`/`throw`/`break`/`continue` ont le type vide.

<!-- en: c2177e8939 -->
### Conditions

```onion
if cond { ... } else if cond2 { ... } else { ... }
val label = if ok { "yes" } else { "no" }
```

L'affectation est permise dans une condition entre parenthèses : `while (line = reader.readLine()) != null { ... }`.

<!-- en: 7dd6f0297f -->
### Boucles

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
### match (filtrage par motif)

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

- `match` suit la valeur : `value match { ... }`. Il lie moins fort que tous les opérateurs ; `a + b match { ... }` examine donc `a + b`.
- `|` sépare des variantes. Une variante ne peut pas lier de nom (E0100). Une seule garde s'applique à toutes. Mettez entre parenthèses une valeur qui utilise elle-même `|` : `case (A | B) =>`.
- Un nom qui commence par une minuscule lie la valeur. Un nom à majuscule initiale, ou entre accents graves (`` case `limit` => ``), lui est comparé. Dans un match sur un enum, le nom d'une constante désigne toujours la constante.
- Le corps d'un cas va jusqu'au `case` suivant ; l'exécution ne passe pas au cas d'après.
- `match` n'est un mot-clé qu'à cet endroit ; une méthode ou une variable peut donc s'appeler `match`.

Dans un match sur une interface `sealed` ou un enum, l'exhaustivité est vérifiée (E0042) quand il n'y a pas de `case _` ; un match exhaustif peut servir d'expression.

Les motifs d'expression régulière comparent une `String` à un littéral **ancré** (la chaîne entière doit correspondre) et lient les groupes de capture à des variables locales `String` ; les gardes peuvent s'en servir. Comme le motif est un littéral, il est validé à la compilation : une expression mal formée donne E0059, et un nombre de groupes différent du nombre de noms donne E0060.

<!-- en: f67298ebfe -->
### Exceptions

```onion
try { ... }
catch e: IllegalArgumentException | IllegalStateException { ... }  // multi-catch
catch e: Exception { ... }
finally { ... }

try (val r = open(); val w = openOther()) { ... }   // try-with-resources
throw new IllegalStateException("message")
```

Les ressources se ferment automatiquement dans l'ordre inverse de leur déclaration.

<!-- en: 0296fc406f -->
### Lambdas et valeurs de fonction

```onion
val f: Int -> Int = x -> x * 2          // bare param, expression body
val g = (a: Int, b: Int) -> a + b
list.map { x -> x * 2 }                 // trailing lambda
Future::async { compute() }             // no parameters: no arrow needed
val r: Runnable = () -> println("hi")   // SAM conversion
```

<!-- en: 283770eb67 -->
### Notation do

```onion
do[Option] { a <- getA(); b <- getB(); yield a + b }
do[Future] { x <- fetch(); yield x.size() }
do[List]   { x <- [1, 2]; y <- ["a", "b"]; yield x + y }   // comprehension
```

`x <- e; rest` est traduit en `e.bind((x) -> rest)` ; une liaison suivie directement du `yield e2` final devient `e.map((x) -> e2)`. Tout type doté de `bind`/`map` (méthodes d'instance ou d'extension) convient : `Option`, `Result`, `Future`, `List` (compréhension) et vos propres types. Cela marche aussi au premier niveau d'un script.

<!-- en: 6ba7d2ba8f -->
### Littéraux préfixés

```onion
val p    = re"\d+-\d+"                        // compiled Pattern (RAW: no \\ escaping)
val text = file"notes.txt".text()             // FileResource: text/lines/csv/csvRows/json/yaml/toml/xml/write/append
val rows = file"data.csv".csvRows()           // List of Map (header -> value), RFC 4180
val body = http"https://api.example.com".get() // HttpResource: get/getJson/post/postJson/put/delete
```

`prefix"raw"` signifie l'appel `prefix("raw")`, pour **n'importe quel identificateur**. `re`, `file`, `http` et `duration` sont des fonctions de `onion.Resources`, importé par défaut. Définissez une fonction pour créer votre propre préfixe : `sql"SELECT ..."` appelle `sql("SELECT ...")`. Pour une valeur qui n'est pas un littéral, appelez la fonction : `file(path)`.

- Le contenu est brut : une barre oblique inverse reste telle quelle. `\"` est un guillemet, et garde sa barre.
- Aucun espace n'est permis entre le préfixe et le guillemet.
- Un mot-clé n'est jamais un préfixe : `return"x"` signifie `return "x"`.
- Un préfixe non défini donne l'erreur habituelle de méthode introuvable.

<!-- en: 398cc22331 -->
#### Lire une ressource avec un shape

`file"…"` a des méthodes de lecture fixes : `text`, `lines`, `json`, `yaml`, `toml`, `xml`, `csv` et `csvRows`. `http"…"` a `get`, `getJson`, `post`, `postJson`, `put` et `delete`. Pour lire une ressource dans un type à vous, passez un shape à `read` :

```onion
record Pt(x: Int, y: Int) {
  shape doc = json
  shape line = re"(-?\d+),(-?\d+)"
}

val one  = file"point.json".read(Pt::doc())        // Outcome[Pt]
val many = file"points.txt".eachLine(Pt::line())   // List[Outcome[Pt]]
val api  = http"https://example.com/p".read(Pt::doc())
```

Chaque défaut nomme le fichier ou l'URL. Un fichier illisible ou une requête qui échoue est aussi un défaut, pas une exception.

<!-- en: 7887b6d6d7 -->
### Opérateur de chaînage

```onion
5 |> double               // double(5)
5 |> add(3)               // add(5, 3) — first-argument injection
xs.map { x -> x * 2 }
  |> println              // a newline before |> continues the pipeline
```

`e |> f(args...)` insère `e` comme premier argument ; le côté droit peut être un simple nom de fonction, un appel non qualifié, ou un appel de méthode ou de membre statique. Sa priorité se situe entre l'affectation et `||`.

<!-- en: 7854909652 -->
### Opérateurs

Priorité (de la plus forte à la plus faible) :

1. Accès à un membre, accès statique, indexation : `.` `?.` `::` `[]` `?[]`
2. Postfixes : `++` `--` `!!`, et la conversion `as`
3. Unaires : `!` `-` `+` `~`
4. Multiplicatifs : `*` `/` `%`
5. Additifs : `+` `-`
6. Décalages : `<<` `>>` `>>>` (`<<` sur une collection ajoute)
7. Intervalle : `..` `..<`
8. Relationnels : `<` `>` `<=` `>=` `is` `in` `!in`
9. Égalité : `==` `!=` (valeur), `===` `!==` (référence)
10. ET bit à bit : `&`
11. OU exclusif bit à bit : `^`
12. OU bit à bit : `|`
13. ET logique : `&&`
14. OU logique et Elvis : `||` `?:` (même niveau, de gauche à droite)
15. Affectation : `=` et les formes composées `+=` `-=` `*=` `/=` `%=` `&=` `|=` `^=` `<<=` `>>=` `>>>=`

Chaque ligne lie plus fort que la suivante : `6 | 1 & 2` est `6 | (1 & 2)`, pas `(6 | 1) & 2`, et `a || b && c` est `a || (b && c)`, pas `(a || b) && c`.

`==` sur des objets est l'égalité de valeur (`equals`), et `null` n'est égal qu'à `null` ; `===` compare les références. Deux nombres sont comparés par valeur quels que soient leurs types, même quand l'un peut être null : un `Long?` qui contient `1L` est égal à `1`. `<` `<=` `>` `>=` sur un `Comparable` non nullable (String, BigDecimal, LocalDate, une classe conforme à `Comparable`) signifient `a.compareTo(b) < 0`, etc. `x in xs` signifie `xs.contains(x)`, et `x !in xs` signifie `!xs.contains(x)` ; sur une map, `contains` cherche une clé. `+` concatène des chaînes quand l'un des opérandes est une `String`.

<!-- en: 1fd3a8c68a -->
## Imports et modules

```onion
module my.pkg

import {
  java.util.*
  java.lang.Long as JLong;
}
```

`onion.*`, `java.lang.*`, `java.io.*` et `java.util.*` sont importés par défaut. Importer individuellement une classe inconnue est une erreur de compilation.

Quand plusieurs imports offrent le même nom simple, le premier de cette liste est retenu :

1. une classe importée individuellement (`import { geo.Server }`)
2. une classe Onion du module du fichier, ou d'un module importé avec un joker (`import { geo.* }`)
3. un import par défaut, `onion.*` en premier
4. tout autre import avec un joker

`Server` est donc `geo.Server` après `import { geo.* }`. Un paquet Java ne masque pas un import par défaut : après `import { java.nio.file.* }`, `Files` est toujours `onion.Files`. Importez `java.nio.file.Files as JFiles` pour utiliser l'autre.

<!-- en: 28b757ac7b -->
## Points d'entrée

Pour `onion`/`runScript`, le point d'entrée est, dans l'ordre : une classe explicite qui a une méthode `main` ; la méthode `main` de la première classe ; sinon, la première instruction de premier niveau. Les instructions de premier niveau, les fonctions `def` et les déclarations `val`/`var` forment des scripts implicites ; `args: String[]` y est disponible.

<!-- en: 884d62f8fd -->
### CLI automatique

Un `main` de premier niveau dont les paramètres ont des types convertibles depuis la ligne de commande (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, ou un enum du même module, lu par nom de constante) est appelé automatiquement avec les arguments lus sur celle-ci :

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void { ... }
// $ onion greet.on world --count 5 --loud
```

- Un paramètre sans valeur par défaut est positionnel. Avec une valeur par défaut, il devient une option `--name`, et un `Boolean` devient un interrupteur.
- Un nom en camelCase marche aussi en kebab-case : `makeSample` répond à `--make-sample` et à `--makeSample`. Deux paramètres qui donnent la même option, comme `parseURL` et `parseUrl`, donnent **E0093**.
- Les valeurs sont converties dans les types déclarés. La valeur par défaut est calculée quand l'option est absente. Une erreur affiche une ligne d'utilisation.
- Quand `main` renvoie un `Int`, c'est le code de sortie. `onion run` et un jar empaqueté se terminent avec `1` pour toute valeur non nulle.
- Tout ce qui suit le fichier du script sur la ligne de commande d'`onion` va au script.

Deux autres formes prennent des tableaux :

```onion
def main(args: String[]): void { ... }              // raw argv, unparsed
def main(cmd: String, files: String[]): void { ... } // scalar prefix + rest collector
```

- Un `String[]` unique reçoit la ligne de commande telle quelle.
- Un `String[]` à la fin recueille tous les arguments qui suivent les obligatoires.
- L'un et l'autre peuvent s'écrire `List[String]`, et c'est alors une liste.
- Un tel `String[]` ailleurs, ou avec une valeur par défaut, donne **E0095**.

Une `List[T]` de n'importe quel type convertible peut aussi côtoyer des options, dans un `main` et dans un `tool` :

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void { ... }
// $ onion index.on a.md b.md --tags x --tags y
```

- Sans valeur par défaut, elle prend tous les arguments positionnels restants, éventuellement aucun. Elle doit être le dernier paramètre sans valeur par défaut, sinon c'est **E0095** (`main`) ou **E0081** (`tool`).
- Avec une valeur par défaut, c'est une option qui peut être répétée. Les valeurs données remplacent la valeur par défaut.

<!-- en: 5a3be1b8df -->
## Fichiers de classe

<!-- en: b146e05378 -->
### Noms des paramètres et valeurs par défaut

Une classe compilée garde les noms de ses paramètres et leurs valeurs par défaut. Un appel peut nommer ses arguments et omettre ceux qui ont une valeur par défaut :

```onion
// geo.on, compiled first
record Endpoint(host: String, port: Int = 8080)
```

```onion
// use.on, run with the class files of geo.on
println(new Endpoint("a"))                  // Endpoint(host=a, port=8080)
println(new Endpoint("a").copy(port = 9))   // Endpoint(host=a, port=9)
```

C'est la bibliothèque qui calcule la valeur par défaut. Une valeur modifiée prend effet sans recompiler le programme qui l'utilise.

<!-- en: 16d3742361 -->
### L'attribut OnionSignature

Une classe compilée garde ses types nullables. Un `T?` dans un type de retour, un paramètre, un champ ou un argument de type est encore `T?` quand une autre compilation lit le fichier de classe.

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

Ni un descripteur de la JVM ni son attribut `Signature` ne savent exprimer `T?`. Le compilateur écrit donc un attribut de fichier de classe nommé `OnionSignature` :

- **Où :** sur une méthode, un constructeur ou un champ.
- **Quand :** seulement si le type du membre contient `?`. Les autres membres n'ont pas l'attribut.
- **Contenu :** le texte de la signature en UTF-8, qui remplit tout l'attribut. Il ne contient aucun index du pool de constantes.

Le texte se compose d'une version, d'un deux-points, puis du type du membre :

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

| Texte | Signification |
|------|---------|
| `?` devant un type | nullable (`T?`) |
| `Z B S C I J F D` | `Boolean Byte Short Char Int Long Float Double` |
| `V`, `N` | `void`, `Nothing` |
| `Lpkg/Outer$Inner;` | une classe, par son nom interne dans la JVM |
| `<...>` après un nom de classe | ses arguments de type |
| `TName;` | une variable de type ; un `!` devant signifie qu'elle est restreinte au non nullable |
| `[` | une dimension de tableau |
| `*`, `+T`, `-T` | les jokers `?`, `? extends T`, `? super T` |

À part `?`, `!` et `N`, c'est la grammaire d'une signature de la JVM. `?I` est `Int?`.

| Déclaration | Texte de l'attribut |
|-------------|----------------|
| `def maybe(s: String): String?` | `1:(Ljava/lang/String;)?Ljava/lang/String;` |
| `def f(xs: List[String?], n: Int): Map[String, T?]?` | `1:(Ljava/util/List<?Ljava/lang/String;>;I)?Ljava/util/Map<Ljava/lang/String;?TT;>;` |
| `var note: String?` | `1:?Ljava/lang/String;` |

La version est `1`. Un changement qu'un lecteur plus ancien ne pourrait pas comprendre reçoit un nouveau numéro.

**Règle de repli.** L'attribut donne les types du membre seulement si tout ceci est vrai :

1. le texte s'analyse et sa version est connue ;
2. chaque classe et chaque variable de type qu'il contient est résolue ;
3. son effacement est égal au descripteur du membre.

Sinon, le membre est lu dans son descripteur et dans `Signature`, exactement comme une classe Java. Un mauvais attribut ne fait jamais échouer une compilation.

Un fichier de classe produit par un compilateur Onion plus ancien n'a pas l'attribut. Ses paramètres nullables sont toujours lus dans l'annotation de paramètre `onion.internal.Nullable` que ce compilateur écrivait.

<!-- en: 7713322f88 -->
## Avertissements

`--warn off|on|error` fixe le niveau ; `--Wno codes` fait taire certains avertissements. À noter : W0006, paramètre inutilisé, et W0012, littéral null affecté à un type non nullable.

<!-- en: 38ff31d105 -->
## Limites actuelles

1. Les génériques sont effacés : il n'y a pas d'information de type à l'exécution. Les arguments de type sont invariants, et les jokers tiennent lieu de variance
2. L'optimisation des appels terminaux couvre la récursion directe et mutuelle, pas le CPS général
3. Certains diagnostics arrivent encore plus tard dans la compilation qu'il ne faudrait

Le compilateur s'impose de ne jamais planter ni produire de code faux, grâce à un fuzzer de mutations, à une collection de plantages reproductibles et à des tests d'exactitude du code généré. Si vous rencontrez malgré tout un plantage ou du code mal compilé, envoyez un exemple minimal qui le reproduit.

<!-- en: d521277095 -->
## Référence de la grammaire

`docs/grammar.txt` esquisse la grammaire. L'analyseur est `src/main/onion-late/onion/compiler/parser/OnionFastParser.on`.

<!-- en: 56746b62df -->
## Pour continuer

- [Bibliothèque standard](stdlib.md) - Fonctions et classes intégrées
- [Architecture du compilateur](compiler-architecture.md) - Comment fonctionne le compilateur
- [Exemples](../examples/overview.md) - Exemples de code
