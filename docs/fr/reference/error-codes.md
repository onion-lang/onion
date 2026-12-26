<!-- en: 00bf233eb5 -->
# Codes d'erreur du compilateur Onion

Onion signale les erreurs de compilation avec des codes stables. Cette page explique les plus courants et propose des corrections.

<!-- en: 5524f9afb0 -->
## Erreurs internes

<!-- en: 3314a98f47 -->
### `I0000` : erreur interne du compilateur

Une exception inattendue s'est échappée d'une phase du compilateur. C'est un bogue du compilateur, pas de votre programme. Réduisez le code à un exemple minimal qui le reproduit et ouvrez une issue.

<!-- en: c0a3d9009b -->
## Erreurs de types

<!-- en: 2ad12e0615 -->
### `E0000` : type incompatible

Une valeur d'un type a été utilisée là où un autre était attendu.

```onion
val x: Int = "hello"   // E0000: String where Int expected
```

Correction : convertissez la valeur explicitement, par exemple avec `Integer::parseInt(s)`. Utiliser une valeur nullable (`T?`) là où `T` est attendu donne [`E0070`](#e0070--nullable-value-used-without-a-null-check).

<!-- en: 1b63cbafde -->
### `E0001` : type d'opérande incompatible

Un opérateur a été appliqué à un type qui ne l'accepte pas.

```onion
val b = true + 1   // E0001
```

<!-- en: b1b5297577 -->
### `E0066` : type générique sans arguments interdit

Un type générique a été utilisé sans arguments de type. Onion n'autorise pas ces types bruts ; écrivez les arguments de type.

```onion
val xs: List = [1]        // E0066: raw List
val ok: List[Int] = [1]   // fixed
```

<!-- en: 1776eed498 -->
### `E0067` : return manquant

Une méthode qui renvoie une valeur a un corps en bloc qui peut se terminer sans rien renvoyer. Renvoyez une valeur sur tous les chemins ou utilisez un corps sous forme d'expression.

```onion
class C {
public:
  static def f(): Int { 5 + 10 }   // E0067: value is never returned
}
```

Corrections :
- Ajoutez un `return` explicite : `{ return 5 + 10 }`.
- Utilisez un corps sous forme d'expression : `def f(): Int = 5 + 10`.

<!-- en: 5dbc166ad4 -->
### `E0027` : le type n'accepte pas le boxing

Une expression de type `void` (le résultat d'un appel à une méthode `void`) a été utilisée là où il faut une valeur, par exemple dans une concaténation de chaînes. `void` n'a pas de forme objet.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a" + IO::println("b")   // E0027: IO::println returns void
    return 0
  }
}
```

Correction : n'utilisez pas le résultat d'un appel `void` comme valeur ; écrivez-le comme une instruction séparée.

<!-- en: 80a2a545f6 -->
### `E0028` : cible d'affectation requise

Le côté gauche d'une affectation n'est pas une cible possible (une variable locale, un champ ou un élément de tableau), mais par exemple le résultat d'une méthode ou un littéral.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    "a".length() = 3   // E0028: the left side isn't an assignable location
    return 0
  }
}
```

Correction : affectez à une variable, un champ ou un élément de tableau.

<!-- en: 2b86ccbae6 -->
### `E0036` : impossible d'affecter un val

Un `val` a été réaffecté (ou incrémenté, ou décrémenté) après son affectation initiale. C'est soit une variable locale, soit un champ d'instance écrit hors de son constructeur.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: Int = 1
    x = 2   // E0036: x is a val, not a var
    return x
  }
}
```

Correction : déclarez-le `var` s'il doit changer, ou affectez le champ `val` une seule fois, dans le constructeur.

<!-- en: a9e08f9a7c -->
### `E0030` : le type n'est pas générique

Des arguments de type ont été donnés à un type qui n'en accepte pas.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String[Int] = null   // E0030: String takes no type arguments
    return 0
  }
}
```

Correction : retirez les arguments de type (`String`, pas `String[Int]`).

<!-- en: 7506e97078 -->
### `E0031` : nombre incorrect d'arguments de type

Un type générique a été appliqué avec un nombre incorrect d'arguments de type.

```onion
class Box[T] { public: def this {} }
class Test {
public:
  static def main(args: String[]): Int {
    val b = new Box[String, String]()   // E0031: Box takes 1, not 2
    return 0
  }
}
```

L'erreur est aussi signalée à l'intérieur d'une annotation de type nullable, par exemple `val b: Box[String, String]? = null`.

<!-- en: 8e26e72290 -->
### `E0032` : l'argument de type doit être un type référence

`void` ne peut pas être un argument de type. La syntaxe actuelle ne permet pas de l'écrire : `new Box[void]()` et `type T = void` sont des erreurs de syntaxe, vous ne devriez donc pas voir ce code.

<!-- en: ca4fbcf9fb -->
### `E0033` : la méthode n'est pas générique

Des arguments de type ont été donnés à l'appel d'une méthode qui n'en accepte pas.

```onion
class Test {
public:
  static def main(args: String[]): Int { return "abc".length[String]() }   // E0033
}
```

Correction : retirez les arguments de type de l'appel (`"abc".length()`).

<!-- en: 6e26d4585f -->
### `E0034` : nombre incorrect d'arguments de type pour une méthode

L'appel d'une méthode générique a donné un nombre incorrect d'arguments de type explicites.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val l = java.util.Collections::emptyList[String, String]()   // E0034: expects 1, not 2
    return 0
  }
}
```

<!-- en: 7073727327 -->
### `E0035` : collision de signatures JVM après effacement

Deux surcharges ont des paramètres de types différents en Onion, mais identiques sur la JVM. Les génériques sont effacés : là, `List[String]` et `List[Integer]` sont le même type.

```onion
class C {
public:
  def this {}
  def f(x: java.util.List[String]): Int = 1
  def f(x: java.util.List[Integer]): Int = 2   // E0035: both erase to f(List)I
}
```

Correction : donnez à une surcharge un autre nombre de paramètres ou une autre classe, ou fusionnez les deux en une seule méthode.

<!-- en: 9e66fdcb0d -->
## Erreurs de résolution

<!-- en: 0631ffd10c -->
### `E0002` : variable introuvable

Une variable locale absente de la portée a été utilisée. Le compilateur suggère des noms proches quand il le peut.

```onion
val userName = "ok"
println(usrName)   // E0002, suggests userName
```

<!-- en: 515520e2e5 -->
### `E0003` : classe introuvable

Un nom de type n'a pas pu être résolu. Vérifiez l'orthographe et les importations.

```onion
val xs = new ArrayLst[String]()   // E0003, suggests ArrayList
```

Un bloc `extension` déclare ses paramètres de type juste après le mot-clé. Un argument de type qui n'y est pas déclaré est résolu comme une référence ordinaire à un type :

```onion
extension List[T] {               // E0003: T is not declared
  def second: T = this[1]
}

extension[T] List[T] {            // OK
  def second: T = this[1]
}
```

Le message ajoute un indice avec les deux formes : `extension[T] List[T] { ... }` pour toute `List`, et `extension List[Int] { ... }` pour une instanciation concrète.

<!-- en: 5a05a09e39 -->
### `E0004` : champ introuvable

Le type n'a aucun champ de ce nom. Vérifiez l'orthographe et la visibilité du champ.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a".noSuchField   // E0004
    return 0
  }
}
```

<!-- en: 913dd27f9e -->
### `E0005` : méthode introuvable

Aucune méthode ne correspond à l'appel. Si le nom existe avec d'autres types d'arguments, le message liste les signatures disponibles. Si une méthode accessible a un nom proche, le message la suggère.

Quand une seule signature peut être visée, une indication précise quel argument a le mauvais type, lequel manque, ou qu'il y en a trop. `E0021` fait de même pour un constructeur.

<!-- en: 08969cb260 -->
### `E0006` : méthode ambiguë

Deux surcharges conviennent aussi bien l'une que l'autre et aucune n'est plus spécifique. Cela arrive souvent quand le type statique d'un argument (comme `null` ou un supertype commun) convient à plusieurs types de paramètres sans lien entre eux.

```onion
class A {}
class B {}
class Test {
public:
  static def foo(x: A): Int = 1
  static def foo(x: B): Int = 2
  static def main(args: String[]): Int {
    foo(null)   // E0006: applicable to both foo(A) and foo(B)
    return 0
  }
}
```

Correction : convertissez l'argument pour choisir la surcharge (`foo(null as A)`), ou renommez ou fusionnez l'une d'elles pour qu'il ne reste qu'une candidate.

<!-- en: f878bac269 -->
### `E0011` : variable globale en double

Deux déclarations `var`/`val` de premier niveau ont le même nom, avec ou sans modificateur comme `static`.

```onion
static var x: Int = 1
static var x: Int = 2   // E0011: x already defined
```

<!-- en: a54b867d99 -->
### `E0012` : fonction en double

Deux fonctions `def` de premier niveau ont le même nom et les mêmes types de paramètres. Une surcharge avec des types différents est permise.

```onion
def foo(x: Int): Int { return x }
def foo(x: Int): Int { return x + 1 }   // E0012: foo(Int) already defined

def bar(x: Int): Int { return x }
def bar(x: String): String { return x }   // fine: different parameter types
```

<!-- en: bd86b73700 -->
### `E0013` : méthode inaccessible

Une méthode, un constructeur ou une méthode statique `private` (ou de visibilité insuffisante) est appelé hors de la classe qui peut le voir.

```onion
class C {
private:
  static def s(): Int = 1
}
def main(args: String[]): void { IO::println(C::s()) }   // E0013
```

Une méthode `internal` ne peut être appelée que dans son module, et une méthode Java sans modificateur d'accès, que depuis le module qui porte le nom de son paquet. De partout ailleurs, les deux donnent E0013.

<!-- en: 63f2415443 -->
### `E0014` : champ inaccessible

Un champ non public est lu ou écrit hors de la classe qui le déclare.

```onion
class Plain {
  var value: String
public:
  def this(v: String) { value = v }
}
val p = new Plain("orig")
p.value = "changed"   // E0014: value is not public
```

<!-- en: 2aab41ba18 -->
### `E0015` : classe inaccessible

On accède à un membre d'une valeur dont le type statique est une classe `internal` d'un autre module. Une classe `internal` n'est visible que dans le module qui la déclare (le préfixe à points devant le nom de la classe).

```onion
module pkg.a
internal class Hidden {
public:
  var n: Int
  def this { n = 1 }
}
```

```onion
module pkg.b
import { pkg.a.Hidden }
class UseIt {
public:
  static def main(args: String[]): Int {
    val h: Hidden = null
    return h.n   // E0015: Hidden is internal to pkg.a
  }
}
```

Nommer une telle classe donne aussi E0015 (`new Hidden()`, `val h: Hidden`), tout comme nommer depuis un autre paquet une classe Java qui n'est pas publique.

Le même code signale un type imbriqué d'une section `private:` nommé hors du type englobant le plus externe :

```onion
class Outer {
private:
  record Secret(n: Int)
}
val s = new Outer.Secret(1)   // E0015: Secret is private to Outer
```

<!-- en: eee40cc424 -->
### `E0016` : héritage cyclique

La chaîne de supertypes (`extends`/`conforms`) d'une classe ou d'une interface revient à elle-même, directement ou en passant par un autre type.

```onion
class A extends B {
}
class B extends A {   // E0016: A -> B -> A cyclicity
}
```

Correction : rompez le cycle ; l'une des deux ne doit pas étendre l'autre.

<!-- en: ac45a89506 -->
### `E0018` : héritage non valide

Une classe ou une interface utilise avec `extends`/`conforms` un supertype interdit : il est `final`, c'est une classe à la place d'une interface (ou l'inverse), ou il est `sealed` et a été compilé ailleurs. Une lambda ne peut pas non plus implémenter une interface sealed.

```onion
class A extends java.lang.String { public: def this {} }   // E0018: String is final
```

Correction : étendez une classe qui n'est pas `final`, et n'utilisez `conforms` qu'avec des interfaces et `extends` qu'avec une classe.

<!-- en: c3265b83e1 -->
### `E0019` : appel de méthode non valide

Une méthode `static` a été appelée par une instance (`obj.m(...)` ou `obj?.m(...)`) et non par la classe.

```onion
class A {
public:
  def this {}
  static def s(): Int = 1
}
class Test {
public:
  static def main(args: String[]): Int { return new A().s() }   // E0019
}
```

Correction : appelez-la par la classe, `A::s()`.

<!-- en: d20cdcdd83 -->
### `E0071` : appel statique sur une instance

`s::m()` a été écrit, mais `s` est une variable locale, pas un type. C'est l'habitude de Java et de Kotlin d'utiliser `::` sur une instance. Plutôt qu'un simple « type introuvable », le compilateur indique la correction.

```onion
class Test {
public:
  static def main(args: String[]): void {
    val s: String = "hi"
    IO::println(s::length())   // E0071: s is a variable, not a type
  }
}
```

Correction : utilisez `.` pour un appel sur une instance (`s.length()`) ; `::` est réservé aux membres statiques d'un type. Un vrai type qui porte le même nom qu'une variable locale reste bien résolu : l'erreur n'apparaît que si `::` est appliqué à une variable.

<!-- en: d28529afef -->
### `E0091` : classe utilisée comme valeur

Le nom d'une classe a été utilisé là où une valeur est attendue, en général devant un `.`. C'est l'inverse de `E0071`.

```onion
static def main(args: String[]): void {
  IO::println(System.currentTimeMillis())   // E0091: System is a class, not a variable
}
```

Correction : utilisez `::` pour un membre statique (`System::currentTimeMillis()`). Le `.` sert aux membres d'une instance.

<!-- en: 910411e56c -->
### `E0092` : impossible d'instancier un type primitif

`new` a été appliqué à un type primitif (`Int`, `Long`, `Double`, `Boolean`, `Byte`, `Short`, `Char`, `Float`).

```onion
static def main(args: String[]): void {
  val d = new Double(1.5)   // E0092: Double is primitive, not a class
}
```

Correction : écrivez le littéral (`val d = 1.5`). Le boxing est automatique là où il faut un objet. Les classes enveloppes sont `JByte`, `JShort`, `JCharacter`, `JInteger`, `JLong`, `JFloat`, `JDouble` et `JBoolean`.

<!-- en: e2c59631e7 -->
### `E0020` : impossible de renvoyer une valeur

Un `return;` sans valeur se trouve dans une méthode dont le type de retour n'est pas `void`, ou un `return` renvoie une expression `void` là où une valeur était attendue.

```onion
class Test {
public:
  static def f(): Int { return }   // E0020: f must return an Int
  static def main(args: String[]): Int { return 0 }
}
```

Correction : renvoyez une valeur du type déclaré (`return 0`), ou changez le type de retour de la méthode en `void`.

<!-- en: 945c18c891 -->
### `E0021` : constructeur introuvable

Aucun constructeur ne correspond aux arguments. Le compilateur liste les constructeurs disponibles.

<!-- en: 8cd040d089 -->
### `E0022` : constructeur ambigu

Deux constructeurs conviennent aussi bien l'un que l'autre à un appel `new`. Cela arrive souvent quand le type statique d'un argument (comme `null`) convient à plusieurs types de paramètres sans lien entre eux.

```onion
class C {
public:
  def this(a: String) {}
  def this(b: StringBuilder) {}
}
class Test {
public:
  static def main(args: String[]): Int { val c = new C(null); return 0 }   // E0022
}
```

Correction : convertissez l'argument pour choisir la surcharge (`new C(null as String)`), ou modifiez ou fusionnez un des constructeurs pour qu'il ne reste qu'un candidat.

<!-- en: a77751308b -->
### `E0023` : interface requise

Un type qui n'est pas une interface (une classe, par exemple) a été donné là où il en faut une : le type d'un champ délégué avec `forward`, ou le type cible d'une closure `{ ... }`.

```onion
class A {
  forward val x: String   // E0023: String is a class, not an interface
public:
  def this { x = "a" }
}
```

Correction : déclarez le champ ou la cible avec un type interface, ou retirez `forward` si vous n'avez pas besoin de la délégation.

<!-- en: 6e193d5afd -->
### `E0037` : méthode abstraite non implémentée

Une classe n'implémente pas une méthode abstraite d'une interface citée dans `conforms` (ou d'une classe abstraite citée dans `extends`), et n'est pas elle-même déclarée `abstract`.

```onion
interface I { def m(): Int }
class A conforms I {   // E0037: A must implement m() or be declared abstract
public:
  def this {}
}
```

Correction : implémentez les méthodes manquantes, ou déclarez la classe `abstract`.

<!-- en: 17173b592d -->
### `E0038` : impossible d'instancier une classe abstraite

Une expression `new` utilise une classe déclarée `abstract`, qu'elle ait ou non ses propres méthodes abstraites.

```onion
abstract class Shape {
public:
  abstract def area(): Int
}
class Test {
public:
  static def main(args: String[]): Int {
    val s: Shape = new Shape();   // E0038: Shape is abstract
    return 0
  }
}
```

Correction : instanciez une sous-classe concrète.

<!-- en: 6ffe46f5a9 -->
### `E0039` : impossible de redéfinir une méthode final

Une méthode marquée `override` tente de redéfinir une méthode que sa superclasse a déclarée `final`.

```onion
class A {
public:
  def this {}
  final def m(): Int = 1
}
class B extends A {
public:
  def this {}
  override def m(): Int = 2   // E0039: A.m is final
}
```

Correction : retirez `override`, ou retirez `final` de la méthode de la superclasse si vous vouliez vraiment la redéfinir.

<!-- en: 2cc5877bd4 -->
### `E0068` : rien à redéfinir

Une méthode marquée `override` ne redéfinit rien : aucune classe de base ni interface ne déclare de méthode de ce nom (et de cette signature).

```onion
class Base {
public:
  def helper(): Int { return 1; }
}
class Sub extends Base {
public:
  override def notInBase(): Int { return 2; }   // E0068: no such method on Base
}
```

Correction : corrigez le nom ou la signature pour correspondre à la méthode d'origine, ou retirez `override` si la méthode est nouvelle.

<!-- en: 739ae71fad -->
### `E0072` : méthode abstraite avec un corps

Une méthode déclarée `abstract` a aussi un corps. Les deux se contredisent : le compilateur la refuse au lieu de jeter le corps en silence.

```onion
abstract class B {
public:
  abstract def foo(): Int { return 99 }   // E0072: abstract method cannot have a body
}
```

Correction : retirez `abstract` pour garder le corps (une méthode concrète), ou retirez le corps pour la garder abstraite. Les méthodes par défaut d'une interface (avec un corps et sans le mot-clé `abstract`) ne sont pas concernées.

<!-- en: 125af1186a -->
### `E0040` : impossible d'appeler une méthode sur un type primitif

La cible de l'appel est de type `void`. Cela arrive souvent quand on enchaîne un appel sur le résultat d'un autre qui ne renvoie rien.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    IO::println("a").toString()   // E0040: println returns void
    return 0
  }
}
```

Correction : séparez les deux appels en instructions distinctes.

<!-- en: 100a2c6d31 -->
### `E0041` : cible d'appel non valide

Un appel de méthode (ou une indexation `[...]`) utilise une expression dont le type ne peut pas servir de récepteur : par exemple une valeur nullable (`T?`) non déballée, ou un joker sans borne supérieure concrète.

```onion
class Box {
public:
  def this {}
}
class Test {
public:
  static def main(args: String[]): Int {
    val b: Box? = null;
    val v = b[0];   // E0041: Box? is not a valid method call target
    return 0
  }
}
```

Correction : écartez d'abord `null` (`if b != null { ... }`, `b ?: default`, ou `b?.method()`/`b?[...]`) pour que le récepteur ait un type précis et non nullable.

<!-- en: 87d02d73c4 -->
### `E0061` : type de composant non pris en charge par `from re"..."` ou une clause `shape`

Une clause qui lit du texte et crée un enregistrement a rencontré un composant d'un type qu'elle ne sait pas lire.

```onion
record Inner(x: Int)
record R(a: String, b: Inner) from re"(\S+) (\S+)"   // E0061: Inner is not a supported component type
```

| Clause | Types de composants qu'elle lit |
|---|---|
| `from re"..."`, `shape name = re"..."`, `shape name = config` | `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte` ; un enum ; une valeur de `java.time` ; `BigDecimal`, `BigInteger`, `UUID`, `URI` ; et la forme `T?` de chacun |
| `shape name = json`, `yaml`, `toml` | les mêmes ; un enregistrement avec son propre shape de ce type ; `List[T]` et `Map[String, T]` de tous ceux-ci ; et la forme `T?` de chacun |

Un composant `T?` absent vaut `null`. Voici ce qui donne E0061 dans toute clause : une `Map` avec d'autres clés, un tableau, `List[List[S]]`, `List[S?]` et un enregistrement sans shape :

```onion
record Inner(x: Int)                                   // no json shape
record R(a: String, b: Inner) { shape doc = json }     // E0061: shape doc = json cannot read Inner
```

Tous les shapes d'un enregistrement lisent les mêmes composants. Un enregistrement avec une `List[String]` ne peut donc pas avoir aussi un shape à expression régulière. Le message nomme la clause en échec.

Correction : utilisez un type du tableau, ou donnez à l'enregistrement imbriqué son propre `shape doc = json`.

<!-- en: 060bb28f85 -->
### `E0062` : type de composant non pris en charge par `derive!`

`derive!(Json)` et `derive!(Yaml)` lisent et écrivent les composants formés d'une seule valeur : `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, un enum, une valeur de `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, et la forme `T?` de chacun.

```onion
record Inner(z: Int)
record Bad(a: String, b: Inner) derive!(Json)   // E0062: Inner cannot be serialized
```

Un composant `T?` lit une clé absente ou un `null` comme `null`, et réécrit `null`. Une valeur du mauvais type fait toujours échouer l'enregistrement entier :

```onion
record Person(name: String, nickname: String?) derive!(Json)
Person::fromJson("{\"name\": \"Ko\"}")                 // ok: nickname() is null
Person::fromJson("{\"name\": \"Ko\", \"nickname\": 5}") // null: nickname present as a number
```

Correction : utilisez un type de la liste ci-dessus. Pour des listes et des enregistrements imbriqués, utilisez `shape doc = json` au lieu de `derive!`.

<!-- en: 9f1941d6d1 -->
### `E0063` : marqueur `derive!` inconnu

`derive!(...)` cite un format que le compilateur n'implémente pas. Les marqueurs pris en charge sont `Json` et `Yaml`, seuls ou ensemble : `derive!(Json, Yaml)`.

```onion
record U(a: String) derive!(Bogus)   // E0063: unknown derive! marker Bogus
```

Correction : utilisez `derive!(Json)`, `derive!(Yaml)` ou `derive!(Json, Yaml)`, ou retirez la clause.

<!-- en: 473176fc53 -->
### `E0086` : composant d'enregistrement en double

Deux composants d'un enregistrement ont le même nom.

```onion
record R(a: Int, a: Int)   // E0086: duplicated record component a in R
```

Correction : renommez l'un des deux.

<!-- en: 2378ff4fa3 -->
### `E0073` : une Map ne se parcourt pas directement

`foreach` parcourt un tableau ou un objet qui a un `iterator()` ; une `Map` n'est ni l'un ni l'autre.

```onion
val m = ["a": 1]
foreach k: String in m { println(k) }   // E0073
```

Parcourez les entrées avec la forme qui déstructure, ou choisissez une vue :

```onion
foreach (k, v) in m { println(k + "=" + v) }
foreach k: String in m.keySet() { println(k) }
```

<!-- en: 530349b5f7 -->
### `E0076` : format de shape inconnu

Une clause `shape name = <format>` cite un format de document que le compilateur ne connaît pas. Deviner donnerait un shape qui ne lit rien sans prévenir : c'est donc une erreur, qui liste les formats pris en charge.

```onion
record Pt(x: Int, y: Int) {
  shape doc = xml      // E0076: supported formats are json, yaml, toml, config
}
```

Pour un motif en ligne, écrivez `shape name = re"..."`.

<!-- en: bd1e29e83a -->
## Erreurs de capacités

Une déclaration `tool` trace une limite avec une clause `requires { ... }`. Le compilateur infère les effets du corps entier (y compris à travers des fonctions ordinaires) et les compare à la déclaration.

<!-- en: 506f57cf61 -->
### `E0077` : le tool produit un effet non déclaré

Le corps produit un effet que la clause `requires` ne couvre pas. Le message nomme l'effet manquant, la fonction appelée et l'endroit de l'appel.

```onion
tool sneaky(src: String, dst: String): void
  requires { read(src) }
{
  Files::writeText(dst, Files::readText(src))   // E0077: performs `write` (writeText)
}
```

Si l'effet est produit par une fonction plus profonde du programme, le message montre les appels qui y mènent, par exemple `calling app.Report.save -> onion.Files::writeText`.

Correction : ajoutez la capacité manquante : `requires { read(src), write(dst) }`.

<!-- en: 426bd26ef8 -->
### `E0078` : capacité déclarée que le corps ne peut pas utiliser

Une capacité de `requires` ne sert pas : rien dans le corps n'en a besoin. Une limite honnête ne liste que ce qui se passe vraiment.

```onion
tool overclaim(src: String): String
  requires { read(src), net }   // E0078: `net` is unused
{
  return Files::readText(src)
}
```

Correction : retirez la capacité inutilisée.

<!-- en: 124a0adf71 -->
### `E0079` : capacité non valide

Une entrée de `requires` n'est pas une capacité valide : le nom de l'effet n'existe pas, un paramètre est donné à un effet qui n'en accepte pas, ou l'argument ne nomme pas un paramètre du tool.

```onion
tool t(): Int requires { teleport } { return 0 }
  // E0079: `teleport` is not an effect

tool t2(x: String): Int requires { console(x) } { IO::println(x); return 0 }
  // E0079: `console` does not take a parameter argument

tool t3(src: String): String requires { read(nope) } { return Files::readText(src) }
  // E0079: `nope` does not name a parameter
```

Les effets sont `read write net exec env clock rand console unknown` ; seuls `read`, `write`, `net` et `exec` acceptent un paramètre.

<!-- en: 9d132cf860 -->
## Erreurs de sûreté face à null

<!-- en: 9cbdf1d028 -->
### `E0057` : le paramètre de type peut être null

Un paramètre de type `[T]` sans borne peut être instancié avec un type nullable. On ne peut donc pas accéder directement à ses membres sans vérifier null ni donner de borne non nullable.

```onion
class Box[T] {
public:
  def size(x: T): Int = x.toString().length()   // E0057
}
```

Corrections :
- Utilisez `?.` / `?:` / `if x != null`.
- Déclarez une borne non nullable : `class Box[T extends Object]`.

<!-- en: 8124d25ebf -->
### `E0070` : valeur nullable utilisée sans vérifier null

Une valeur de type nullable (`T?`) a été utilisée là où `null` n'est pas permis, sans vérification préalable.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String? = "abc"
    return x.length   // E0070: x may be null
  }
}
```

Corrigez de l'une de ces façons :

- `?.` ou `?[` pour un accès sûr
- `?:` pour donner une valeur par défaut
- `!!` pour affirmer que ce n'est pas null
- une vérification avant : `if x != null { ... }`

Le code couvre ces usages d'une valeur nullable :

| Usage | Exemple |
|---|---|
| accès à un membre, indexation | `x.length`, `b[i]`, `b[i] = v` |
| un opérande | `n + 1`, `-n`, `n++`, `n += 1` |
| une condition ou une garde de `match` | `if flag { }` avec un `Boolean?` |
| la collection d'un `foreach`, la borne d'un intervalle, la taille d'un tableau | `foreach x in xs { }`, `1..n`, `new Int[n]` |
| déstructuration | `val (a, b) = p` |
| la valeur d'un `match`, sauf si un motif accepte tout | `s match { case "a" => 1 }` |
| `throw`, ou une ressource de `try` | `throw e`, `try (val r = res) { }` |
| affecter, initialiser ou renvoyer là où le type n'est pas nullable | `val s: String = name` |

`catch e: E?` donne aussi E0070. Une exception capturée n'est jamais null : retirez le `?`.

**Un `var` de premier niveau :** la vérification de null ne suffit pas si une fonction ou une lambda affecte aussi la variable. Elle pourrait redevenir `null` après la vérification :

```onion
var s: String? = "hi"
def clear(): void { s = null }
if s != null {
  IO::println(s.length)   // E0070
}
```

Copiez-la d'abord dans un `val` (`val t = s`) et vérifiez `t`.

<!-- en: 3efb4700d6 -->
### `E0081` : un paramètre du tool ne peut pas être lu depuis la ligne de commande

La ligne de commande d'un `tool` vient de ses paramètres : chacun doit pouvoir être lu depuis un argument.

```onion
record P(x: Int)

tool takeRec(p: P): Int requires { console } { IO::println("" + p.x()); return 0 }
// E0081: parameter `p` has type P, which cannot be read from an argument.
//        Supported: String, Int, Long, Double, Float, Boolean, Short, Byte,
//        an enum of the same module, or a List of these.
```

Un `String[]` donne aussi E0081 : écrivez `List[String]`. Une liste sans valeur par défaut prend tous les arguments restants ; elle doit donc être le dernier paramètre obligatoire. Avec une valeur par défaut, c'est une option qui peut être répétée :

```onion
tool greet(names: List[String], titles: List[String] = []) requires { console } {
  foreach n in names { println("Hello, " + (titles + [n]).join(" ")) }
}
// $ onion greet.on ann bob --titles Dr.
```

<!-- en: 0fed4b0d9c -->
### `E0082` : nom de tool en double

Deux `tool` ont le même nom. Surcharger des fonctions est permis, mais la ligne de commande choisit un tool **par son seul nom**. Le second ne pourrait jamais être appelé, et `--contract` en montrerait deux du même nom sans moyen de les distinguer.

```onion
tool same(a: Int): Int requires { console } { IO::println("A"); return 0 }
tool same(b: String): Int requires { console } { IO::println("B"); return 0 }
// E0082: duplicate tool name `same`.
```

<!-- en: f0f707e8c3 -->
### `E0093` : deux paramètres répondent à la même option

Un paramètre à option d'un `def main` à CLI automatique ou d'un `tool` est accepté sous son propre nom et en kebab-case (`makeSample` répond à `--makeSample` et à `--make-sample`). Si deux paramètres partagent une forme, l'un d'eux ne pourrait jamais être défini : le second est donc signalé à la compilation.

```onion
def main(parseURL: Int = 1, parseUrl: Int = 2): void { IO::println(parseURL + parseUrl) }
// E0093: parameters `parseURL` and `parseUrl` of `main` would both answer to the
//        command-line flag `--parse-url`.
```

Renommez l'un des deux. Les paramètres positionnels (ceux sans valeur par défaut) n'ont pas d'option et ne sont pas vérifiés.

<!-- en: e855469fd9 -->
### `E0094` : la CLI automatique ne sait pas lire le type d'un paramètre de `main`

Le type d'un paramètre du `main` de premier niveau n'est ni un scalaire pris en charge (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`), ni un enum du même module, ni une `List` de ceux-ci. Un `String[]` est accepté en dernier paramètre.

```onion
def main(name: String, count: Int = 3, opts: Map[String, String] = [:]): Int {
  return 0
}
// E0094: `main` cannot derive a command line: parameter `opts` has type
//        Map[String,String], which cannot be read from an argument.
```

Utilisez un scalaire, ou une `List[String]` pour recueillir les arguments finaux (par exemple `def main(cmd: String, files: List[String])`).

Un paramètre varargs (`files: String...`) donne aussi E0094 : écrivez `files: String[]`. Un `tool` signale la même erreur comme `E0081`.

<!-- en: bc27e069e1 -->
### `E0095` — Le paramètre `String[]` ou `List` de `main` est mal placé

Un `String[]` ou une `List` sans valeur par défaut prend tous les arguments restants. Ici, un autre paramètre en attend encore un, ou un `String[]` côtoie une option.

```onion
def main(args: String[], flag: Boolean = false): void {
  IO::println("BODY RAN")
}
// E0095: `main` has a String[] or List parameter, `args`, that is not in a
//        supported position.
```

| Paramètre | Où il peut se trouver |
|---|---|
| `args: String[]` | seul, ou en dernier après des paramètres obligatoires |
| `files: List[String]` | le dernier des paramètres obligatoires ; des options peuvent l'accompagner |
| `tags: List[String] = []` | n'importe où : c'est une option qui peut être répétée |

L'exemple compile avec `args: List[String]`.

<!-- en: b00b3a1a24 -->
## Erreurs de try/catch

<!-- en: d68ad4965a -->
### `E0083` : clause catch inatteignable

Une clause `catch` capture le même type qu'une clause précédente, ou un de ses sous-types, et ne s'exécute jamais : la précédente le traite d'abord.

```onion
try {
  risky()
} catch e: RuntimeException {
  handle(e)
} catch e: IllegalArgumentException {
  // E0083: IllegalArgumentException is a RuntimeException, already caught above
}
```

Placez le type le plus spécifique en premier, ou retirez la clause inatteignable. Les alternatives d'une même clause multiple (`catch e: A | B`) ne sont pas comparées entre elles.

<!-- en: d1efabd4d9 -->
## Erreurs de méthodes d'extension

<!-- en: 33b32a0268 -->
### `E0084` : méthode d'extension en double

Un bloc `extension` a deux méthodes de même nom et de mêmes types de paramètres.

```onion
extension Double {
  def pct(): String = "" + this
  def pct(): String = "" + this   // E0084: duplicated extension method pct() on Double
}
```

Correction : retirez ou renommez l'une des deux. Des méthodes aux types de paramètres différents sont des surcharges ordinaires.

<!-- en: bfa6cf332b -->
### `E0102` : bloc `extension` en double pour le même type récepteur

Un fichier a deux blocs `extension` pour exactement le même type récepteur.

```onion
extension List[Int] { def foo(): Int = 1 }
extension List[Int] { def bar(): Int = 2 }   // E0102: an extension block for List[int] is already defined
```

Correction : placez les méthodes dans un seul bloc. `extension List[Int]` et `extension List[String]` sont des types différents et peuvent coexister.

<!-- en: e5ecf3c965 -->
### `E0103` : `foreach (a, b)` sur des éléments qui ne se décomposent pas

`foreach (a, b) in xs` parcourt les entrées d'une `Map` (ou de toute classe qui a son propre `entrySet()`). Pour tout le reste, il décompose chaque élément, comme `val (a, b) = p` : un enregistrement, une `Map.Entry`, une `List` ou un tableau. Des éléments d'un autre type donnent cette erreur.

```onion
record P(x: Int, y: Int)
foreach (x, y) in [new P(1, 2), new P(3, 4)] { println(x + y) }   // 3, 7
foreach (a, b) in [1, 2, 3] { println(a) }                        // E0103: List[Int]
```

Correction : donnez un seul nom à l'élément entier.

```onion
foreach a in [1, 2, 3] { println(a) }
```

<!-- en: 4ded780655 -->
### `E0104` : la redéfinition change un type de retour primitif

Une méthode, ou l'accesseur d'un composant d'enregistrement, redéfinit une méthode héritée avec un autre type de retour, et l'un des deux types est primitif. Sur la JVM, ce n'est pas une redéfinition : un appel par le supertype exécuterait la méthode héritée.

```onion
interface Shape { def area(): JInteger }
record Circle(area: Int) conforms Shape   // E0104: area(): Int cannot override Shape.area(): JInteger
```

Correction : utilisez le type hérité (`area: JInteger`), ou renommez le composant ou la méthode.

<!-- en: 1c11eaf1bd -->
### `E0105` : une clause de contrat alors que les contrats sont désactivés

Le programme a une clause `requires`, `ensures`, `invariant` ou `history` et a été compilé avec `--contracts off`. Un contrat ignoré en silence serait trompeur, c'est donc une erreur.

```onion
class Counter {
  var n: Int
public:
  def get(): Int ensures result == n { return n }   // E0105: contracts are off
}
```

Correction : compilez avec `--contracts check` (la valeur par défaut), ou retirez la clause.

<!-- en: fd5bfdefd8 -->
### `E0106` : un contrat qui n'est pas pur

Une expression de contrat appelle du code qui fait des E/S, écrit en mémoire ou que l'analyse des effets ne peut pas garantir. Un contrat dit ce qui est vrai ; il ne peut rien changer. On peut appeler une méthode du programme si elle est pure.

```onion
import { java.util.* }
class A {
public:
  def f(xs: List[Int]): Int requires xs.add(1) { return 0 }   // E0106: List.add writes to memory
}
```

Correction : appelez une méthode pure (`xs.size`, `xs.get(0)`), ou sortez ce travail du contrat.

<!-- en: b0cd559f54 -->
### `E0107` : `old(...)` mal placé

`old(e)` est la valeur de `e` à l'entrée d'une méthode. Il n'a ce sens que dans un `ensures` ou un `history`. Dans un `requires` ou un `invariant`, il n'y a pas d'état antérieur à regarder.

```onion
class A {
  var n: Int
public:
  def f(): void requires old(n) > 0 { }   // E0107
}
```

Correction : utilisez la valeur directement dans un `requires`, ou déplacez la condition dans un `ensures`.

Dans une lambda, `old(...)` donne E0107 même dans un `ensures` ou un `history` : la valeur d'entrée est rangée dans le cadre de la méthode, et une lambda ne peut pas la lire (elle peut capturer `result` et les paramètres, mais pas `old(...)`). Passez la valeur en argument :

```onion
def f(): void ensures ((o: Int) -> n >= o).call(old(n)) { n = n + 1 }
```

<!-- en: 88145b496c -->
### `E0108` : un `history` qui n'est pas un préordre

Un `history` relie deux états d'un objet. Il doit être réflexif (`h(a, a)` est vrai) et transitif, pour que vérifier chaque appel séparément vérifie toute la vie de l'objet. `n == old(n) + 1` n'est ni l'un ni l'autre ; `n > old(n)` n'est pas réflexif.

```onion
class A {
  var n: Int
  history n == old(n) + 1   // E0108
  history n >= old(n)       // ok
}
```

Correction : utilisez `x >= old(x)`, `x <= old(x)` ou `x == old(x)`.

<!-- en: 4d6f2af2be -->
### `E0109` : une écriture qui peut violer un `history`

`history n >= old(n)` dit que `n` ne diminue jamais. Une méthode qui réduit `n` peut le violer. Une méthode qui affecte une constante à `n` alors qu'une autre l'augmente le peut aussi.

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def inc(): void requires n < 2147483647 { n = n + 1 }
}
class ResettableCounter extends Counter {
public:
  def reset(): void { n = 0 }   // E0109: inc raises n, so n can be above 0
}
```

Correction : retirez l'écriture, ou affaiblissez le history.

- Une écriture dans une lambda compte aussi.
- Un history d'une sous-classe oblige aussi les méthodes dont elle hérite. Redéfinissez cette méthode, ou déclarez le history dans la superclasse.
- Quand le compilateur ne sait pas si une écriture respecte le history, il donne l'avertissement `W0024`.
- Une écriture par un autre objet (`o.n = 0`) donne `E0110`.

<!-- en: cc05e7944c -->
### `E0110` : un `invariant` ou `history` sur un objet mutable, ou son champ écrit par un autre objet

Une clause ne peut nommer que des champs de type primitif, `String`, enum ou enregistrement. Une `List` ou un autre objet peut changer à l'insu de cette classe.

```onion
class A {
  var items: java.util.List
  invariant items != null   // E0110
}
```

Correction : nommez un champ de l'un de ces types, ou appelez une méthode pure qui lit l'objet.

Un champ nommé par une clause ne peut être écrit que par `this` (`n` ou `this.n`) :

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def copyFrom(o: Counter): void { o.n = n }                      // E0110
  static def at(k: Int): Counter { val c = new Counter(); c.n = k; return c }   // E0110
}
```

Correction : appelez une méthode de l'autre objet, ou fixez la valeur dans un constructeur (`def this(k: Int) { n = k }`).

<!-- en: a6a2b36498 -->
### `E0111` : un `invariant` ou `history` dans une classe dont la superclasse est en Java

Une superclasse Java peut avoir des méthodes qui changent l'état, et le compilateur ne peut ni les prouver ni les surveiller. N'étendez que `Object` ou une classe Onion.

```onion
class A extends java.util.ArrayList[String] {
  invariant size >= 0   // E0111
}
```

<!-- en: 0df14b9433 -->
### `E0112` : un history violé quand le code s'exécute

Le solveur a trouvé un état dans lequel une méthode viole un `history`, et exécuter le code compilé depuis cet état le confirme. `n = n + 1` avec `history n >= old(n)` échoue pour `n = 2147483647`, où `n + 1` devient un nombre négatif.

Correction : ajoutez un `invariant` ou un `requires` qui exclut cet état, ou affaiblissez le history. Un contre-exemple qui n'échoue pas à l'exécution reste l'avertissement `W0021`.

<!-- en: f355a3fad5 -->
### `E0113` : un prédicat clos qui est faux

La compilation exécute tout `static def` ou `def` de premier niveau qui renvoie `Boolean` et déclare `ensures result`. Il doit renvoyer `true`. S'il a des paramètres, il doit le faire pour chaque valeur échantillonnée.

```onion
def sums(): Boolean
  ensures result
  = 1 + 1 == 3   // E0113: false when the build runs it
```

Correction : corrigez l'expression, ou le code qu'elle vérifie.

La compilation n'exécute pas un prédicat qui affiche, fait des E/S, appelle du code aux effets inconnus ou dure plus de 10 secondes. Elle donne à la place l'avertissement `W0023`, qui indique où se trouve l'effet. Tout ce que l'exécution peut atteindre compte : redéfinitions, initialiseurs statiques et méthodes comme `toString` que la bibliothèque appelle.

<!-- en: 6faa6b6a0a -->
### `E0114` : un `Shape` qui ne fait pas l'aller-retour

Tout `onion.Shape` a un contrat : `parse(print(v))` doit être égal à `v` pour chaque valeur que le shape peut écrire. La compilation échantillonne le type de la valeur et le vérifie. Une valeur qui ne revient pas identique donne E0114, avec la valeur et les `--contract-seed` / `--contract-samples` pour la reproduire.

```onion
class FixedWidth conforms Shape[Person] {
public:
  // ... print pads `name` to 10 columns and does not cut it ...
  def printable(v: Person): Boolean =   // states the domain; the default admits every value
    v.name().length() <= 10 && v.name() == v.name().trim()
}
```

Correction : redéfinissez `printable` pour dire quelles valeurs le shape peut écrire, ou corrigez `print` / `parse`. Un shape avec `canPrint() == false` ne doit rien. Un type impossible à échantillonner donne l'avertissement `W0022`, jamais une réussite silencieuse.

<!-- en: 5d6c0701a7 -->
### `E0115` : appel `super` d'une méthode abstraite

`super.f()` exécute le corps de la superclasse. Si `f` y est abstraite, ou si une classe abstraite qui implémente une interface ne l'implémente pas, il n'y a pas de corps à exécuter. Sans cette erreur, l'appel compilait et lançait `AbstractMethodError`.

```onion
abstract class Base {
public:
  abstract def f(): Int
}
class Child extends Base {
public:
  override def f(): Int = 2
  def g(): Int = super.f()   // E0115
}
```

Correction : appelez la redéfinition sur `this` (`f()`), ou donnez un corps à la méthode de la superclasse.

<!-- en: 9c1a85e213 -->
### `E0116` : implémentations par défaut sans lien pour une même méthode

Une classe se conforme à deux interfaces qui donnent un corps à la même méthode, et aucune n'étend l'autre. La JVM ne peut pas choisir : avant cette erreur, l'appel compilait et lançait `AbstractMethodError`. Java refuse aussi une telle classe.

```onion
interface A { def g(): Int = 1 }
interface B { def g(): Int = 2 }
class C conforms A, B {   // E0116
public:
  def this {}
}
```

Correction : redéfinissez la méthode dans la classe (`override def g(): Int = 1`). Une méthode héritée d'une superclasse, ou une implémentation par défaut dans une interface qui étend les autres, règle aussi le problème.

<!-- en: ab9821e3d9 -->
## Erreurs de déclaration

<!-- en: f3e4cdb6aa -->
### `E0007` : variable locale en double

La même variable locale a été déclarée deux fois dans la même portée.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x = 1
    val x = 2   // E0007: x is already declared in this scope
    return 0
  }
}
```

Correction : renommez l'une des variables, ou retirez la déclaration en trop.

<!-- en: ca95c1581d -->
### `E0008` : classe en double

Deux classes (ou interfaces, enregistrements ou enums) de premier niveau ont le même nom.

```onion
class A { public: def this {} }
class A { public: def this {} }   // E0008: A is already declared
```

Correction : renommez ou retirez l'une des déclarations.

<!-- en: 9ffbc65ab5 -->
### `E0009` : champ en double

Une classe déclare deux fois le même champ.

```onion
class A {
  var x: Int
  var x: Int   // E0009: x is already declared on A
public:
  def this {}
}
```

Correction : retirez le champ en double, ou donnez-lui un autre nom.

<!-- en: f23ac022c7 -->
### `E0010` : méthode en double

Une classe a deux méthodes de même nom et de mêmes types de paramètres.

```onion
class Test {
public:
  def m(): Int = 1
  def m(): Int = 2   // E0010: m() is already declared on Test
  static def main(args: String[]): Int { return 0 }
}
```

Correction : renommez l'une d'elles, ou donnez-lui d'autres types de paramètres.

Un composant d'enregistrement a déjà un accesseur : un enregistrement ne peut donc pas définir une méthode de ce nom sans paramètres :

```onion
record R(a: Int) {
public:
  def a(): Int = 42   // E0010: component a: Int already generates a(): Int
}
```

Un enregistrement a aussi `equals(Object)`, `hashCode()` et `toString()`. Une méthode d'instance publique ou protégée remplace celle qui est générée. Une méthode privée ou `static` donne E0010 :

```onion
record R(name: String) {
public:
  static def toString(): String = "s"   // E0010: clashes with the generated toString()
}
```

<!-- en: 8c4552d33a -->
### `E0025` : constructeur en double

Deux constructeurs d'une classe ont les mêmes types de paramètres : aucun n'est une surcharge valide de l'autre.

```onion
class A {
public:
  def this(x: Int) {}
  def this(y: Int) {}   // E0025: this(Int) is already declared on A
}
```

Correction : donnez à l'un d'eux d'autres types de paramètres, ou retirez le doublon.

<!-- en: c148f3113b -->
### `E0026` : méthode générée en double

Une clause comme `shape doc = json` génère une méthode de son nom, ici `doc()`. Ce nom est déjà pris par l'accesseur d'un composant ou par une autre clause.

```onion
record Point(x: Int, doc: String) {
  shape doc = json   // E0026
}
```

Correction : renommez la clause ou le composant.

<!-- en: efb4c3767e -->
### `E0029` : paramètre de type en double

Le même nom apparaît deux fois dans la liste de paramètres de type d'une classe, d'une interface ou d'une méthode.

```onion
class Box[T, T] { public: def this {} }   // E0029: T is already declared
```

Correction : donnez des noms différents aux paramètres de type.

<!-- en: 662b63bee2 -->
### `E0051` : type de retour requis

Une fonction de premier niveau ou une méthode d'extension n'a pas de type de retour, et le compilateur ne peut pas l'inférer. Cela arrive souvent quand la fonction s'appelle elle-même et qu'il n'y a pas encore de corps typé d'où l'inférer.

```onion
def f(n: Int) = f(n)   // E0051: f needs an explicit return type
def main(): void { }
```

Correction : écrivez le type de retour, par exemple `def f(n: Int): Int = f(n)`.

<!-- en: f566943dbf -->
### `E0052` : le paramètre d'une lambda doit indiquer son type

Un paramètre de lambda n'a pas d'annotation de type, et le contexte ne donne pas au compilateur de type de fonction d'où l'inférer.

```onion
val f = (x) -> x + 1   // E0052: x's type can't be inferred here
def main(): void { }
```

Correction : annotez le paramètre (`(x: Int) -> x + 1`), ou utilisez la lambda là où son type cible est connu, par exemple en argument d'une méthode dont le paramètre est de type fonction.

<!-- en: 58e1e5abe8 -->
### `E0053` : alias de type cyclique

Deux alias `type` ou plus se réfèrent les uns aux autres, et en résoudre un ne finirait jamais.

```onion
type A = B
type B = A   // E0053: A -> B -> A
```

Correction : rompez le cycle en faisant pointer au moins un alias vers un type concret.

<!-- en: 0d11da177b -->
### `E0054` : alias de type en double

Le même alias `type` est déclaré deux fois dans la même portée.

```onion
type A = java.lang.String
type A = java.lang.Integer   // E0054: A is already declared
```

Correction : renommez ou retirez l'une des déclarations.

<!-- en: b1e2d4b6dd -->
### `E0055` : la fonction a besoin d'un corps

Une fonction de premier niveau a été déclarée sans corps (ni `{ ... }` ni `= expr`). Contrairement à une méthode de classe, elle ne peut jamais être abstraite : il lui faut toujours une implémentation.

```onion
def f(): Int;   // E0055: f requires a body
def main(): void { }
```

Correction : donnez un corps à la fonction.

<!-- en: 7a8cf9c07e -->
### `E0085` : méthode statique sans corps

Une méthode `static` n'a pas de corps. Elle ne peut pas non plus être abstraite, car une méthode statique n'est jamais redéfinie.

```onion
class LineFilter {
public:
  static def main(args: String[]): void
  // E0085: static method main must have a body
}
```

Correction : ajoutez un corps, ou retirez `static` pour déclarer une méthode d'instance abstraite.

<!-- en: 5f469477f0 -->
### `E0120` : déclaration d'annotation non valide

Une déclaration `annotation` demande ce qu'un fichier de classe ne peut pas contenir : un composant d'un autre type, une valeur par défaut qui n'est pas un littéral de ce type, ou un nom inconnu dans `on` ou `retention`.

```onion
annotation Route(path: Object)            // E0120: a component cannot be an Object
annotation Retry(times: Int = "three")    // E0120: the default is not an Int
```

Correction : utilisez un primitif, `String`, `Class`, un enum, une annotation ou un tableau de ceux-ci, et un littéral de ce type comme valeur par défaut.

<!-- en: fb56dad59e -->
### `E0096` : méthode abstraite privée

Une méthode abstraite (un `def` sans corps) est privée. C'est le cas de tout membre déclaré avant une section `public:`/`protected:`, et de tout ce qui est sous `private:`. Une méthode privée ne peut pas être redéfinie : aucune sous-classe ne pourrait l'implémenter. La JVM refuse la combinaison `ACC_PRIVATE|ACC_ABSTRACT`.

```onion
abstract class Shape {
  abstract def area(): Double
  // E0096: abstract method area cannot be private ...
}
```

Correction : déclarez-la sous `public:` ou `protected:`.

<!-- en: 6aa09c0bb3 -->
### `E0097` : `instance` en double pour le même (trait, type)

Deux déclarations `instance` donnent le même trait au même type.

```onion
trait Numeric[T] { def zero(): T }
instance Numeric[Integer] { def zero(): Integer = 0 }
instance Numeric[Integer] { def zero(): Integer = 1 }
// E0097: instance Numeric[Integer] is already defined ...
```

Correction : retirez-en une, ou fusionnez-les. Un primitif et son enveloppe (`Int` et `Integer`) comptent comme le même type.

<!-- en: 5ac0e0255f -->
### `E0098` : un enum ADT mélange paramètres partagés et cas `case`

Un enum avec des cas `case` a aussi ses propres paramètres. Dans un tel enum, chaque cas déclare ses propres champs.

```onion
enum Mixed(tag: String) {
  case A(x: Int)
  case B
}
// E0098: enum Mixed mixes shared parameters with `case` cases ...
```

Correction : déplacez les données partagées dans les cas, ou retirez le mot-clé `case` (`enum Mixed(tag: String) { A("a"), B("b") }`).

<!-- en: 4f100b179e -->
### `E0121` : champ ou constructeur dans le corps d'un enum `case`

Le corps d'un enum avec des cas `case` déclare un `val`, un `var` ou un `def this`. Un tel enum devient une interface sealed, qui ne contient que des méthodes. Avant, ce membre était jeté sans erreur.

```onion
enum Shape {
  case Circle(radius: Double)
  case Origin
public:
  static val PI: Double = 3.14
}
// E0121: enum Shape has `case` cases, so its body can declare only methods ...
```

Correction : faites de la constante un `static def` (`static def pi(): Double = 3.14`), et placez les données propres à un cas dans ce cas.

<!-- en: 60272777b2 -->
### `E0122` : clause shape qu'un enum ne peut pas avoir

Un enum avec des cas `case` peut avoir un shape `json`. La clé `type` contient le nom du cas. Ceci ne peut pas s'exprimer ainsi :

- un autre format, comme `shape doc = yaml` ou `shape line = re"..."`
- un enum sans cas `case`
- un enum avec des paramètres de type
- un cas avec un champ nommé `type`

```onion
enum Event {
  shape doc = yaml
  case Closed(reason: String)
}
// E0122: enum Event can only have a json shape ...
```

Correction : écrivez `shape doc = json`. Pour un enum de simples constantes, lisez une `String` et utilisez `Color::valueOf(name)`. Renommez le champ nommé `type`.

<!-- en: 2e83a4d051 -->
### `E0123` : l'usage ne correspond pas à la syntaxe

Une partie de l'usage a un type syntaxique ou une forme incorrects.

```onion
import syntax { timing.* }

val a = "3"s                 // E0123: expected Expr[Int] here, but this is Literal[String]
retry!(3 time) { poll() }    // E0123: expected "times" here, but this is `time`
```

Correction : écrivez la forme que montre le message. Voir [Macros](../guide/macros.md).

<!-- en: bdc843681e -->
### `E0124` : syntaxe non importée

Un usage comme `1s` ou `retry!(...)` n'a pas de syntaxe importée, ou se trouve dans le fichier même qui la définit.

```onion
println(1s)
// E0124: `s` is not imported. Add this line after `module`: import syntax { timing.seconds }
```

Correction : ajoutez la ligne `import syntax`. Définissez une syntaxe dans un autre fichier que celui qui l'utilise.

<!-- en: 87417a6960 -->
### `E0125` : `import syntax` incorrect

Un `import syntax` cite un module ou une syntaxe qui n'existe pas, ou deux importations donnent la même forme.

```onion
import syntax { timing.*; other.* }

val t = 1s    // E0125: `s` could be timing.seconds or other.sec
```

Correction : importez l'une d'elles par son nom. Une importation par nom l'emporte sur `.*`.

<!-- en: d072237a41 -->
### `E0126` : définition de syntaxe qui ne peut pas fonctionner

Le motif est illisible, ou le modèle agirait sur le code qui entoure l'usage.

```onion
module lib

syntax(days) n:Expr[Int] "d" : Int = n                 // E0126: `3d` is already a Double
syntax(now)[T] now!() body:Block[T] : T = { return body }  // E0126: a template cannot use `return`
```

Correction : suivez le message. Les règles sont dans [Macros](../guide/macros.md#rules-for-a-definition).

<!-- en: a89eddaeab -->
### `E0127` : usage refusé par la syntaxe

La définition refuse cet usage avec son propre message, écrit avec `error("...")`.

```onion
within!(3) { poll() }    // E0127: write 3s or 500ms (from syntax timing.within)
```

Correction : faites ce que dit le message.

<!-- en: ba259976ac -->
### `E0128` : l'implémentation d'une méthode d'interface n'est pas publique

Une méthode qui implémente celle d'une interface est `protected` ou `internal`. Un appel par l'interface ne pourrait pas l'atteindre.

```onion
interface Greeter { def greet(): String }
class Impl conforms Greeter {
public:
  def this {}
protected:
  def greet(): String = "hi"   // E0128: greet() implements a method of Greeter, so it must be public
}
```

Correction : déplacez la méthode dans une section `public:`, ou retirez `internal`. Une classe abstraite peut la garder si chaque sous-classe concrète la redéfinit avec une méthode publique.

<!-- en: 9ba45f8e94 -->
### `E0129` : un `match` utilisé comme valeur n'a pas de cas par défaut

Le résultat d'un `match` est utilisé (affecté, renvoyé ou passé), mais il n'y a pas de `case _ =>`. Si aucun cas ne correspondait, il n'y aurait pas de valeur.

```onion
val r: String = v match { case 1 => "a" }   // E0129
```

Correction : ajoutez `case _ => ...`. Un `match` sur un type sealed qui liste tous les cas n'en a pas besoin (s'il en manque un, c'est E0042).

Un motif d'enregistrement qui regarde dans un composant ne couvre que les valeurs qu'il accepte. Le message en nomme une qui manque :

```onion
record Flags(a: Boolean, b: Boolean)

val n: Int = flags match {     // E0129: not covered: Flags(false, _)
  case Flags(true, _) => 1
}
```

<!-- en: e463b90a6f -->
### `E0130` : un champ reste sans valeur

Un constructeur peut se terminer sans donner de valeur au champ. Il serait ensuite lu comme `null`, ou comme `0` pour un `val`.

```onion
class User {
  val name: String        // E0130 when a constructor does not set it
  var nickname: String?   // fine: null is a value of String?
  var visits: Int         // fine: starts at 0
public:
  def this(name: String) {
    if name != "" { this.name = name }   // not set when name is ""
  }
}
```

La vérification couvre chaque `val`, et chaque `var` dont le type n'accepte pas `null`. Un champ `static` a besoin de sa valeur dans la déclaration.

Corrigez de l'une de ces façons :

- Donnez la valeur dans la déclaration : `var name: String = ""`.
- Affectez le champ sur tous les chemins de tous les constructeurs. Un chemin qui lance une exception ne compte pas.
- Déclarez le type `T?` quand `null` est vraiment une valeur du champ.

<!-- en: fbd5976025 -->
### `E0099` : enum homogène avec des paramètres de type

Un enum homogène (sans cas `case`) déclare des paramètres de type. Il est compilé en `java.lang.Enum`, que la JVM n'autorise pas à être générique. Seul un enum ADT peut l'être (avec des cas `case`, il devient une interface sealed et des enregistrements).

```onion
enum Color[T] { RED, GREEN }
// E0099: enum Color cannot take type parameters ...
```

Correction : retirez les paramètres de type, ou passez à un enum ADT (`case`) si chaque cas a vraiment besoin de son propre argument de type.

<!-- en: 1f468a4d41 -->
### `E0100` : alternatives qui lient un nom dans un même `case`

Un `case` sépare des motifs par `|`, et l'un d'eux lie un nom : un motif de type, de déstructuration ou d'expression régulière, ou un simple nom. Si une autre alternative correspondait, ce nom n'aurait pas de valeur.

```onion
enum Shape { case Circle(radius: Double); case Square(side: Double); case Triangle(base: Double, height: Double) }
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square | t: Triangle => false   // E0100: only Triangle's binding survives
    case _ => false
  }
}
isRound(new Square(2.0))   // would throw: class Square cannot be cast to class Triangle
```

Correction : écrivez un `case` pour chacune :

```onion
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square => false
    case t: Triangle => false
  }
}
```

Les simples valeurs (`case 1 | 2 | 3 =>`) ne posent pas de problème.

<!-- en: ff76f126c4 -->
### `E0101` : la lambda a un nombre incorrect de paramètres

Le nombre de paramètres de la lambda n'est pas celui du type de fonction attendu. Le message donne les deux nombres et le type attendu.

```onion
val m = ["a": 1, "b": 2]
m.filter { e -> e.getValue() > 0 }      // E0101: Map's filter takes (key, value)
[1, 2].fold(0) { acc -> acc }           // E0101: fold's function takes (acc, element)
```

Correction : écrivez la lambda avec les paramètres que prend le type de fonction : `m.filter { k, v -> v > 0 }`, `[1, 2].fold(0) { acc, x -> acc + x }`.

<!-- en: fe5818d017 -->
### `E0069` : un val local a besoin d'une valeur initiale

Un `val` local a été déclaré sans valeur initiale (sans `= expr`). Contrairement à un `var`, il ne peut pas être affecté plus tard : on ne lirait que le zéro par défaut de la JVM, un bogue et non une valeur.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String   // E0069: x is never initialized
    IO::println(x)
    return 0
  }
}
```

Correction : donnez-lui une valeur initiale à la déclaration (`val x: String = ...`), ou utilisez `var` s'il doit vraiment être affecté plus tard. Un champ `val` initialisé dans le constructeur n'est pas concerné.

<!-- en: a1d1642401 -->
## Erreurs de constructeurs

<!-- en: 99d650a73b -->
### `E0087` : le constructeur secondaire doit déléguer au constructeur primaire

La classe a un constructeur primaire : une liste de paramètres, ou des arguments dans `extends`. Un `def this` de la classe ne lui délègue pas. Seul le constructeur primaire appelle la superclasse et range les paramètres `val`/`var`.

```onion
class Point(val x: Int, val y: Int) {
public:
  def this(x: Int) { }   // E0087: must delegate — write `: this(x, 0)`
}
```

Correction : ajoutez la délégation : `def this(x: Int) : this(x, 0) { }`.

Un seul `def this { ... }` sans paramètre est permis. Il s'exécute une fois les champs définis ; un second est E0087.

<!-- en: f19b908d54 -->
### `E0088` : cycle de délégation entre constructeurs

Deux constructeurs ou plus se délèguent les uns aux autres en cycle, et aucun chemin n'atteint celui qui appelle la superclasse. Un `new` donnerait une `StackOverflowError`.

```onion
class C {
public:
  def this(a: Int) : this("s") { }   // E0088
  def this(s: String) : this(1) { }
}
```

Correction : faites qu'un constructeur du cycle ne délègue plus (ou, si la classe a un constructeur primaire, qu'il lui délègue).

<!-- en: 37275f48d7 -->
### `E0089` : constructeur dans le corps d'un enregistrement ou d'un enum

Un enregistrement ou un enum a un seul constructeur, créé à partir de sa liste de composants ou de paramètres. Son corps ne peut pas en déclarer un autre.

```onion
record R(a: Int, b: Int) {
public:
  def this(a: Int) { }   // E0089
}
```

Correction : utilisez une fabrique statique (`static def of(a: Int): R = new R(a, 0)`). Pour vérifier les composants d'un enregistrement, écrivez un seul `def this { ... }` sans paramètres ni `return`.

<!-- en: d18f2f6611 -->
### `E0090` : `this` avant la délégation à un autre constructeur

Les arguments de `: this(...)` ou de `extends B(...)` utilisent `this` ou un champ. À ce moment, l'objet n'existe pas encore.

```onion
class F(val x: Int) {
public:
  var seed: Int = 3
  def this : this(seed) { }   // E0090: `seed` is a field of the not-yet-built object
}
```

Correction : passez un paramètre ou une constante. Une lambda peut utiliser `this` à cet endroit, car elle s'exécute plus tard.

<!-- en: 1c587532f1 -->
## Erreurs de flux de contrôle

<!-- en: 8b356543ec -->
### `E0048` : break hors d'une boucle

Un `break` (avec ou sans étiquette) se trouve hors de toute boucle.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    break   // E0048: no enclosing loop
    return 0
  }
}
```

Correction : n'utilisez `break` que dans une boucle `while`, `for` ou `foreach`.

<!-- en: 2f5b35350f -->
### `E0049` : continue hors d'une boucle

Un `continue` (avec ou sans étiquette) se trouve hors de toute boucle.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    continue   // E0049: no enclosing loop
    return 0
  }
}
```

Correction : n'utilisez `continue` que dans une boucle `while`, `for` ou `foreach`.

<!-- en: 4ea1d1bd5b -->
### `E0050` : pas d'instance courante dans un contexte statique

`this` a été utilisé dans une méthode `static`, où il n'y a pas d'instance réceptrice.

```onion
class Test {
public:
  static def s(): Int { return this.hashCode() }   // E0050: s is static
  static def main(args: String[]): Int { return 0 }
}
```

Correction : retirez `static`, ou passez l'instance en paramètre.

`super` dans une méthode d'`extension` donne aussi E0050, avec son propre message : le récepteur est `this`, appelez donc la méthode sur lui.

<!-- en: 6545da5cd9 -->
### `E0117` : `self` est retiré

`self` était une autre façon d'écrire `this`. Il est retiré (RFC #2788) : tout `self` donne cette erreur. Tous les `self` d'un fichier sont signalés en une fois. Dans du code statique, E0117 remplace E0050.

```onion
class Counter {
  var n: Int
public:
  def this { self.n = 0 }   // E0117: write this.n
}
```

Correction : écrivez `this`. `onion migrate <path>` réécrit tous les `self` des fichiers que vous indiquez, y compris ceux qui sont dans `#{...}` à l'intérieur de chaînes.

<!-- en: 346985323d -->
### `E0118` : une étape d'un bloc do n'est pas une valeur de la monade

Dans un bloc `do[M]`, le côté droit de chaque `x <- e` et chaque instruction seule doivent être une valeur de `M`. Le code est le même quel que soit le type de l'étape (avant, une étape `void` donnait E0040 et tout autre type, E0005).

```onion
val r = do[Option] { x <- 42; yield x }   // E0118: 42 is an Int, not an Option
val s = do[Option] { x <- [1, 2]; yield x } // E0118: a List is another monad, not an Option
```

Une étape d'une autre monade donne aussi E0118 : un bloc `do` travaille dans une seule monade.

Correction : enveloppez la valeur (`x <- Option::some(42)`), ou liez une valeur ordinaire avec `val` hors du bloc. Placez un effet de bord dans le bloc `yield` : `yield { println(".."); x }`.

<!-- en: c83cdcd676 -->
### `E0119` : `sum` a besoin d'une instance `Numeric` pour le type des éléments

`sum` fonctionne sur les listes dont les éléments ont une instance `Numeric` : `Int`, `Long`, `Double`, `Float`, `BigInteger` et `BigDecimal`. Un autre type (`Short`, `Number`, un des vôtres) donne E0119. Avant, le message parlait d'un type inexistant nommé `instance`.

```onion
val xs: List[Short] = [1 as Short]
xs.sum()   // E0119: sum needs a Numeric instance for Short
```

Correction : `xs.sumBy { x -> x.doubleValue() }` pour un total `Double`, ou déclarez `instance Numeric[Short] { ... }` après `import { onion.typeclass.Numeric }`.

<!-- en: 4e7aefe4e0 -->
### `E0058` : étiquette introuvable

Un `break`/`continue` avec étiquette en nomme une qui n'appartient à aucune boucle englobante.

```onion
class Test {
public:
  static def main(args: String[]): void {
    foreach i: Int in 0..3 {
      break nosuch   // E0058: no enclosing loop labeled nosuch
    }
  }
}
```

Correction : donnez une étiquette à la boucle visée (`outer: foreach ... { break outer }`), ou corrigez l'orthographe de l'étiquette.

<!-- en: 166a136a77 -->
## Erreurs de filtrage par motif

<!-- en: 53afec7fee -->
### `E0042` : match non exhaustif

Un `match` sur un type sealed ne couvre pas tous les cas.

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape

shape match {
  case Circle(r) => println("circle")
  // missing Rect case → E0042
}
```

<!-- en: 00f71d3d40 -->
### `E0043` : argument nommé inconnu

Un appel a utilisé `name = value` avec un nom qui ne correspond à aucun paramètre de la méthode, du constructeur ou de la fonction.

```onion
class T {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, nope = 2) }   // E0043: f has no parameter named nope
}
```

Correction : comparez l'orthographe du nom avec la déclaration.

<!-- en: 31235725fc -->
### `E0044` : argument en double

Le même paramètre a reçu deux valeurs dans un appel, par exemple avec un argument nommé qui en répète un déjà donné.

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, x = 2) }   // E0044: x is already bound
}
```

Correction : retirez l'argument répété.

<!-- en: eca6d47e80 -->
### `E0045` : argument positionnel après un argument nommé

Un appel place un argument positionnel après un argument nommé. À partir du premier argument nommé, tous les suivants doivent l'être ; sinon, on ne sait pas à quel paramètre correspond l'argument positionnel.

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, 2) }   // E0045: 2 comes after a named argument
}
```

Correction : nommez tous les arguments restants, ou déplacez les arguments positionnels au début.

<!-- en: 82b28f7ae2 -->
### `E0046` : nombre incorrect de noms dans la déstructuration

Une déclaration `val`/`var (a, b, ...)` (ou un motif imbriqué) cite un nombre de variables différent du nombre de composants de l'enregistrement.

```onion
record Point(x: Int, y: Int)
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b, c) = new Point(1, 2)   // E0046: Point has 2 fields, 3 bindings given
    return 0
  }
}
```

Correction : donnez autant de noms que l'enregistrement a de composants.

<!-- en: cfe613d755 -->
### `E0047` : pas un type enregistrement

`val`/`var (a, b, ...) = expr` a été utilisé avec une valeur dont le type n'est pas un enregistrement : il n'y a pas de composants à lier par position.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b) = "not a record"   // E0047: String is not a record type
    return 0
  }
}
```

Correction : déstructurez un enregistrement, ou liez la valeur entière avec un `val`/`var` ordinaire.

<!-- en: 642ae5ef31 -->
### `E0059` : littéral d'expression régulière non valide

Un littéral `re"..."` (seul, dans un `match case` ou dans une clause `from re"..."`) n'est pas une expression régulière correcte. Il est vérifié à la compilation : un motif incorrect n'attend donc pas l'exécution pour lancer `PatternSyntaxException`.

```onion
val p = re"(unclosed"   // E0059: invalid regular expression literal
```

Correction : corrigez le motif.

<!-- en: ccfba498e0 -->
### `E0131` — Littéral de durée invalide

Le texte d'un littéral `duration"..."` n'est pas une durée.

```onion
val limit = duration"5 minutes"   // E0131
```

Correction : écrivez des nombres avec les unités `w`, `d`, `h`, `m`, `s` et `ms`, de la plus grande à la plus petite : `duration"5m"`, `duration"1h30m"`.

<!-- en: eb89a48646 -->
### `E0060` : les groupes de capture ne correspondent pas aux noms

Un motif `case re"..." (b1, b2, ...)` (ou une clause `record ... from re"..."`) a un nombre de noms ou de composants différent du nombre de groupes de capture.

```onion
"x" match {
  case re"(\d+)-(\d+)" (a) => a   // E0060: pattern has 2 groups, 1 binding given
  case _ => "no"
}
```

Correction : donnez autant de noms (ou de composants d'enregistrement) que le motif a de groupes de capture.

<!-- en: c5e26879b8 -->
## Erreurs de l'analyseur syntaxique

Les erreurs de syntaxe n'ont pas de code `E` ; elles indiquent le jeton trouvé et ceux qui étaient attendus.

```
Test.on:2:10: Syntax error. Encountered "{", but expecting ";"
```

<!-- en: 4bd6ecef53 -->
## Avertissements

Contrairement aux codes `E`, les codes `W` ne font pas échouer la compilation par défaut (`--warn error` en fait des erreurs). On peut les faire taire un par un avec `--Wno` (le nom de chaque code pour `--Wno` est dans [Outils du compilateur](../tools/compiler.md#-wno-codes)).

Un code marqué **(reserved)** (réservé) est déclaré et peut être cité dans `--Wno`, mais aucune phase du compilateur ne l'émet encore : il ne peut pas apparaître dans un journal de compilation.

| Code | Signification |
|------|---------|
| `W0001` | variable inutilisée |
| `W0002` | importation inutilisée (réservé) |
| `W0003` | code inatteignable |
| `W0004` | fonctionnalité obsolète (réservé) |
| `W0005` | variable masquée |
| `W0006` | paramètre inutilisé |
| `W0007` | bloc vide (réservé) |
| `W0008` | conversion redondante (réservé) |
| `W0009` | accès possible à null (réservé) |
| `W0010` | conversion de type inutile (réservé) |
| `W0011` | conversion non vérifiée : `e as D` où la vérification à l'exécution ne peut pas contrôler les arguments de type de D (`o as List[String]`) ou une variable de type D (`o as T`). Pas d'avertissement pour une conversion vers un supertype, des arguments qui sont tous `Object`, ni une conversion vers un sous-type dont les arguments découlent de la source (`ls as ArrayList[String]`) |
| `W0012` | null affecté à un type non nullable |
| `W0013` | syntaxe d'interpolation de chaînes suspecte |
| `W0014` | instructions de premier niveau ignorées parce qu'un main est défini |
| `W0015` | valeur de plateforme avec boxing convertie implicitement en primitif non nullable |
| `W0016` | une annotation `@TailRecursive` est présente, mais la méthode ou son groupe de récursion mutuelle n'a pas pu être optimisé |
| `W0017` | le `META-INF/onion/effect-table.txt` d'un jar de bibliothèque est mal formé et a été ignoré en entier (le jar et la ligne sont indiqués) |
| `W0018` | la table d'effets d'un jar de bibliothèque nomme des classes absentes du jar ; ces entrées ont été ignorées |
| `W0019` | le résultat d'une méthode de construction immuable (`Http.Request.header`, ...) est jeté en tant qu'instruction : l'appel ne fait rien. Il en va de même pour la copie modifiée d'une `String`, d'une `List`, d'une valeur de `java.time` ou d'un `BigDecimal` : `xs.sort()` et `s.trim()` laissent `xs` et `s` tels quels |
| `W0020` | le nom et le nombre de paramètres d'une méthode d'`extension` sont ceux d'un membre existant (propre ou hérité) ; le membre existant gagne toujours, la méthode d'extension n'est donc jamais appelée |
| `W0021` | une méthode peut violer un `history` : le solveur a trouvé un contre-exemple (c'est un avertissement, car il peut dépendre d'un dépassement d'entier que le programme n'atteint jamais) |
| `W0022` | le contrat d'un Shape n'a pas été vérifié : son type de valeur ne peut pas être échantillonné |
| `W0023` | la compilation n'a pas exécuté un prédicat de contrat : ses effets vont au-delà de `mutate` (il affiche, fait des E/S ou appelle du code `unknown`), ou il n'a pas fini en 10 secondes. De même pour un `Shape` dont la vérification d'aller-retour (`E0114`) exécuterait du code avec un tel effet, ou n'a pas fini à temps |
| `W0024` | une méthode écrit un champ nommé par un `history`, et aucune vérification n'a établi si le history reste vrai : le champ n'est pas un `Int`, le solveur ne modélise pas le corps de la méthode, l'écriture est dans une lambda, la preuve a besoin d'un `invariant` de la classe (à la compilation, aucun n'est encore prouvé : un constructeur pourrait donc le violer), ou le history n'est pas de la forme `x >= old(x)`, `x <= old(x)`, `x == old(x)`. À cet endroit, rien ne garantit le history |
| `W0025` | une redéfinition peut violer le contrat dont elle hérite : le solveur a trouvé un contre-exemple (c'est un avertissement, car il peut dépendre d'un dépassement d'entier que le programme n'atteint jamais) |
| `W0026` | `--contracts runtime` ne fait pas respecter une clause de contrat à l'exécution, et la raison est donnée (c'est un avertissement, pour qu'une clause non surveillée ne passe jamais en silence) |
| `W0027` | le contrat d'une méthode est admis sans vérification (`@Trusted`) : son corps n'est pas vérifié et ses appelants s'y fient ; chaque usage est listé |
| `W0028` | une méthode peut violer son `ensures` : le solveur a trouvé des valeurs pour lesquelles le corps se termine avec la clause fausse |
| `W0030` | une méthode sans `override` ne diffère d'une méthode concrète héritée que par un `?` ou par le boxing (`dec(k: Int?)` à côté de `Base.dec(k: Int)`, ou l'inverse). C'est une surcharge séparée, et un appel par le type de base exécute la méthode de base. Une redéfinition utilise exactement les types de paramètres de la base : ajoutez `override` avec eux (`override def dec(k: Int)`), ou renommez la méthode pour la garder séparée |
| `W0031` | une importation avec joker (`import { totally.nonexistent.pkg.* }`) nomme un paquet sans classes dans le JDK, le classpath ou les sources. Vérifiez l'orthographe, ou ajoutez le jar au classpath. |
| `W0032` | n'est plus émis. Une classe qui lit un `val` de premier niveau le trouve maintenant avec sa valeur, quel que soit le fichier où le programme démarre. |
| `W0033` | un type de fonction est écrit `Function1[A, B]` (ou `Function0[R]`, `Function2[A, B, R]`, ...) à la place d'un type. C'est le même type que `A -> B`, `() -> R`, `(A, B) -> R` ; écrivez la forme avec flèche. `onion migrate` réécrit tous les cas. Rien n'est signalé pour le nom complet `onion.Function1[...]` ni dans un `import`. |
| `W0034` | `split` d'une `String` prend une expression régulière, et reçoit ici un seul caractère spécial : `path.split(".")` ne donne aucune partie, et `split("\|")` coupe entre deux lettres quelconques. Pour couper au caractère lui-même, écrivez `path.split(re"\.")`, qui donne aussi une `List`. |

<!-- en: bf2566f419 -->
## Tous les codes de diagnostic

Les sections précédentes expliquent avec des exemples les codes que vous avez le plus de chances de rencontrer. Ce tableau liste tous les codes `E` et `I` : vous pouvez toujours y chercher celui qui apparaît dans un journal de compilation. Pour les codes `W`, voir [Avertissements](#warnings).

| Code | Signification |
|------|---------|
| `I0000` | erreur interne du compilateur : un bogue du compilateur, pas de votre programme |
| `E0000` | type … attendu, mais type … utilisé |
| `E0001` | l'opérateur … ne peut pas s'appliquer au type … |
| `E0002` | variable introuvable |
| `E0003` | classe introuvable |
| `E0004` | champ ….… introuvable |
| `E0005` | aucune méthode applicable ….…(…) trouvée |
| `E0006` | méthode ambiguë |
| `E0007` | variable locale … définie deux fois |
| `E0008` | classe … définie deux fois |
| `E0009` | champ ….… défini deux fois |
| `E0010` | méthode ….…(…) définie deux fois |
| `E0011` | variable globale … définie deux fois |
| `E0012` | fonction …(…) définie deux fois |
| `E0013` | la méthode ….…(…) n'est pas accessible depuis la classe … |
| `E0014` | le champ ….… n'est pas accessible depuis la classe … |
| `E0015` | la classe … n'est pas accessible depuis la classe … |
| `E0016` | les relations d'héritage qui comprennent … forment un cycle |
| `E0018` | la classe … a un héritage non valide : … |
| `E0019` | impossible d'appeler la méthode ….… |
| `E0020` | cette méthode ne peut pas renvoyer de valeur |
| `E0021` | aucun constructeur applicable …(…) trouvé |
| `E0022` | constructeur ambigu |
| `E0023` | une interface est requise, mais le type … a été utilisé |
| `E0025` | constructeur …(…) défini deux fois |
| `E0026` | méthode générée ….…(…) définie deux fois |
| `E0027` | le type … n'accepte pas le boxing |
| `E0028` | cible d'affectation requise |
| `E0029` | paramètre de type … défini deux fois |
| `E0030` | le type … n'accepte pas d'arguments de type |
| `E0031` | le type … attend … argument(s) de type, mais en a reçu … |
| `E0032` | l'argument de type … doit être un type référence |
| `E0033` | la méthode ….… n'accepte pas d'arguments de type |
| `E0034` | la méthode ….… attend … argument(s) de type, mais en a reçu … |
| `E0035` | collision de signatures JVM après effacement : ….…… |
| `E0036` | impossible d'affecter le val … |
| `E0037` | la classe … doit implémenter la méthode abstraite …(…) ou être déclarée abstract |
| `E0038` | impossible d'instancier la classe abstraite … |
| `E0039` | la méthode …(…) ne peut pas redéfinir la méthode final de … |
| `E0040` | impossible d'appeler la méthode … sur le type primitif … |
| `E0041` | le type … n'est pas une cible d'appel valide |
| `E0042` | match non exhaustif |
| `E0043` | nom de paramètre inconnu : … |
| `E0044` | argument en double : … |
| `E0045` | un argument positionnel n'est pas permis après un argument nommé |
| `E0046` | nombre incorrect de noms dans le motif de déstructuration |
| `E0047` | … n'est pas un type enregistrement ou n'existe pas |
| `E0048` | break n'est permis que dans une boucle |
| `E0049` | continue n'est permis que dans une boucle |
| `E0050` | pas d'instance courante dans un contexte statique |
| `E0051` | la méthode … a besoin d'un type de retour |
| `E0052` | le paramètre … de la lambda doit indiquer un type |
| `E0053` | alias de type cyclique : … |
| `E0054` | alias de type en double : … |
| `E0055` | la fonction … a besoin d'un corps |
| `E0057` | une valeur du paramètre de type … peut être null et n'est pas accessible directement |
| `E0058` | aucune boucle englobante ne définit l'étiquette … |
| `E0059` | littéral d'expression régulière non valide : … |
| `E0060` | le motif a … groupe(s) de capture, mais … nom(s) ont été donnés |
| `E0061` | le composant … est de type …, qui ne peut pas être obtenu d'une clause `…` |
| `E0062` | le composant … est de type …, que derive! ne sait pas sérialiser |
| `E0063` | marqueur derive! inconnu : `…` |
| `E0066` | le type brut … n'est pas permis ; indiquez les arguments de type (p. ex. |
| `E0067` | la méthode … peut atteindre la fin de son corps sans renvoyer de … |
| `E0068` | la méthode …(…) est marquée override, mais ne redéfinit aucune méthode d'une classe de base ou d'une interface de … |
| `E0069` | le val local … doit être initialisé à sa déclaration |
| `E0070` | une valeur de type … peut être null et n'est pas accessible directement |
| `E0071` | … est une variable, pas un type |
| `E0072` | la méthode abstraite … ne peut pas avoir de corps (il serait ignoré en silence) |
| `E0073` | foreach ne peut pas parcourir directement une Map (…) |
| `E0076` | format de shape inconnu : `…` |
| `E0077` | le tool `…` produit `…` ici (en appelant …), mais ne le déclare pas |
| `E0078` | le tool `…` déclare la capacité `…`, mais rien dans son corps ne peut l'utiliser |
| `E0079` | le tool `…` a une capacité non valide `…` : … |
| `E0081` | le paramètre du tool ne peut pas être converti depuis la ligne de commande |
| `E0082` | nom de tool en double : `…` |
| `E0083` | cette clause catch pour … n'est jamais atteinte : une clause précédente pour … le traite déjà |
| `E0084` | méthode d'extension …(…) en double sur … |
| `E0085` | la méthode statique … doit avoir un corps |
| `E0086` | composant d'enregistrement … en double dans … |
| `E0087` | la classe … a un constructeur primaire : chaque `def this` doit lui déléguer |
| `E0088` | la délégation de constructeurs dans … n'atteint jamais un constructeur qui appelle la superclasse |
| `E0089` | un enregistrement ou un enum ne peut pas déclarer `def this` : … a déjà son constructeur canonique |
| `E0090` | `this` est utilisé dans les arguments de délégation d'un constructeur avant que l'objet … n'existe |
| `E0091` | … est une classe, pas une variable |
| `E0092` | impossible d'instancier le type primitif … avec `new` |
| `E0093` | les paramètres `…` et `…` de `…` répondraient à la même option `--…` |
| `E0094` | le paramètre `…` de `main` est de type …, qui ne peut pas être lu depuis un argument |
| `E0095` | `main` a un paramètre String[] ou List, `…`, à une position non prise en charge |
| `E0096` | la méthode abstraite … ne peut pas être privée |
| `E0097` | l'instance … est déjà définie (une au plus par (trait, type)) |
| `E0098` | l'enum … mélange paramètres partagés et cas `case` |
| `E0099` | l'enum … ne peut pas avoir de paramètres de type |
| `E0100` | ce `case` combine par `,` plusieurs motifs de type, de déstructuration, d'expression régulière ou de nom |
| `E0101` | cette lambda prend … paramètre(s), mais le type de fonction attendu … en prend … |
| `E0102` | il existe déjà un bloc extension pour … (regroupez dans un seul bloc les méthodes d'un même type) |
| `E0103` | `foreach (a, b) in ...` parcourt les entrées d'une Map ou décompose des éléments qui sont des enregistrements, des entrées, des listes ou des tableaux, mais ceci est … |
| `E0104` | …() : … ne peut pas redéfinir ….…() : … (si l'un des types de retour est primitif, les deux doivent être identiques) |
| `E0105` | la clause `…` est un contrat, et les contrats sont désactivés (compilez avec `--contracts check`) |
| `E0106` | ce contrat appelle …, qui … (un contrat ne peut ni faire d'E/S ni écrire en mémoire) |
| `E0107` | `old(...)` n'est permis que dans un `ensures` ou un `history` |
| `E0108` | ce `history` n'est pas un préordre : … n'est pas à la fois réflexif et transitif |
| `E0109` | cette écriture peut violer le history … de … |
| `E0110` | un `invariant` ou `history` nomme un champ qui contient un objet mutable, ou ce champ est écrit par un autre objet |
| `E0111` | une classe avec un `invariant` ou un `history` étend une classe Java |
| `E0112` | cette méthode viole le history … quand elle s'exécute depuis … |
| `E0113` | le prédicat clos … vaut … quand la compilation l'exécute |
| `E0114` | le Shape … viole son contrat d'aller-retour |
| `E0115` | `super.…(...)` appelle une méthode abstraite de … |
| `E0116` | la classe … hérite d'un …(…) par défaut de chacune de …, et aucune ne redéfinit les autres |
| `E0117` | `self` est retiré ; écrivez `this` |
| `E0118` | le côté droit de `<-` (ou une instruction) dans un bloc do doit être une valeur de la monade, mais ceci est … |
| `E0119` | `sum` a besoin d'une instance `Numeric` pour le type des éléments : Int, Long, Double, Float, BigInteger et BigDecimal conviennent ; pour les autres, écrivez `xs.sumBy { x -> x.doubleValue() }` |
| `E0120` | annotation … : cible inconnue, retention inconnue, ou type de composant ou valeur par défaut non permis |
| `E0121` | l'enum … a des cas `case` : son corps ne peut déclarer que des méthodes |
| `E0122` | l'enum … ne peut avoir qu'un shape json |
| `E0123` | … était attendu ici, mais ceci est …. La forme est : … |
| `E0124` | … n'est pas importée ; ajoutez `import syntax { … }` |
| `E0125` | cette syntaxe à importer n'existe pas, ou … pourrait être … ou … |
| `E0126` | définition de syntaxe : le motif ou le modèle ne peut pas fonctionner |
| `E0127` | le message qu'une définition de syntaxe donne avec `error("...")` |
| `E0128` | la méthode …(…) de … implémente une méthode de l'interface … : elle doit donc être publique |
| `E0129` | ce `match` est utilisé comme valeur : il lui faut un `case _ =>` |
| `E0130` | le champ … reste sans valeur |
| `E0131` | « … » n'est pas une durée |

<!-- en: 73c9499ed9 -->
## Voir aussi

- [Spécification du langage](specification.md)
- [Bibliothèque standard](stdlib.md)
