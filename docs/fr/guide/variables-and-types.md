<!-- en: 81688c829f -->
# Variables et types

Onion est un langage à typage statique : le type de chaque variable est déterminé à la compilation.

<!-- en: a8bc8d5ab9 -->
## Annotations de type

Les déclarations `val` / `var` locales et de premier niveau peuvent omettre le type quand elles ont une valeur initiale. Un champ de classe ne peut l'omettre que si la valeur elle-même nomme le type, comme `new T(...)` ou un littéral. Une déclaration sans valeur initiale en a toujours besoin :

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val height: Double = 5.8
```

<!-- en: 81438b58a8 -->
## Système de types

<!-- en: 6833dbbb5d -->
### Types primitifs

Onion prend en charge tous les types primitifs de la JVM :

```onion
val byteVal: Byte = 127
val shortVal: Short = 32767
val intVal: Int = 2147483647
val longVal: Long = 9223372036854775807L
val floatVal: Float = 3.14f
val doubleVal: Double = 3.14159
val charVal: Char = 'A'
val boolVal: Boolean = true
```

<!-- en: 54d1c6256f -->
### Types référence

<!-- en: b952a1cbbd -->
#### Le type String

```onion
val message: String = "Hello, World!"
val empty: String = ""
val multiline: String = "Line 1\nLine 2"
```

<!-- en: fcd6f4e79d -->
#### Types classe

Toute classe Java ou Onion peut servir de type :

```onion
import {
  java.util.ArrayList;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val file: File = new File("data.txt")
```

<!-- en: f70bc322ae -->
#### Types interface

```onion
import {
  java.util.List;
  java.util.ArrayList;
}

val list: List[String] = new ArrayList[String]()  // Interface type
```

<!-- en: 24f58be676 -->
### Types liste et map

`List[T]` et `Map[K, V]` sont les plus utilisés, et tous deux ont une forme littérale, si bien que vous écrivez rarement leur type :

```onion
val names = ["ann", "bo"]              // List[String], inferred
val ages  = ["ann": 30, "bo": 25]      // Map[String, Int], inferred

val empty: List[String] = []           // annotate when there is nothing to infer from
val blank: Map[String, Int] = [:]
```

La bibliothèque standard prend et renvoie des listes : ce sont donc ces types qui circulent dans votre programme.

<!-- en: f0536133f2 -->
### Types tableau

Les tableaux se déclarent avec `Type[]` et servent surtout à dialoguer avec Java : `main(args: String[])`, `byte[]` pour les E/S binaires, arguments variables :

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val n = buffer.length     // .length for an array, .size for a list
```

`args.toList` convertit un tableau en liste quand vous voulez retrouver les opérations à enchaîner.

<!-- en: ca815a5208 -->
### Type nul et types acceptant null

Le littéral `null` peut être affecté aux types référence. Pour mieux vous protéger des valeurs nulles, utilisez les types acceptant null (`T?`) :

```onion
// Traditional (allows null implicitly)
val maybeString: String = null
val maybeObject: Object = null

// Recommended: Explicit nullable types
val safeName: String? = null        // Clearly nullable
val definite: String = "hello"      // Cannot be null
val upper: Object? = safeName?.toUpperCase()  // Safe call
```

Voir [Sûreté face à null](null-safety.md) pour le détail des types acceptant null et de l'opérateur d'appel sûr (`?.`).

<!-- en: 7dba8e4c01 -->
### Type vide (Nothing)

`Nothing` est un sous-type de tous les types. Il sert aux expressions qui ne rendent jamais la main, comme `return`, `throw`, `break` et `continue`.

<!-- en: 9fe479f218 -->
## Conversion de type

<!-- en: 7a55f9b963 -->
### Utiliser l'opérateur `as`

Convertissez d'un type à l'autre avec l'opérateur `as` :

```onion
// Numeric casting
val x: Double = 3.14
val y: Int = (x as Int)  // 3

// Object casting
val obj: Object = "Hello"
val str: String = (obj as String)

// Random number to Int
val random: Int = (Math::random() * 100) as Int
```

<!-- en: 4e39a8e450 -->
### Élargissement automatique

Les petits types numériques sont élargis automatiquement vers les plus grands :

```onion
val i: Int = 42
val l: Long = i  // Int → Long (automatic)
val d: Double = l  // Long → Double (automatic)
```

<!-- en: 328f1e44ee -->
### Rétrécissement explicite

Les conversions qui rétrécissent le type doivent être écrites explicitement :

```onion
val d: Double = 3.14
val i: Int = (d as Int)  // Must use an explicit cast
```

<!-- en: df1b6d5baa -->
## Compatibilité des types

<!-- en: d5897ab911 -->
### Compatibilité à l'affectation

Une valeur peut être affectée à une variable si :

1. Les types sont exactement les mêmes
2. Le type de la valeur est un sous-type de celui de la variable
3. L'élargissement automatique s'applique (pour les primitifs)

```onion
import { java.util.ArrayList; java.util.List; }

// Same type
val s1: String = "Hello"
val s2: String = s1  // OK

// Subtype
val arrayList: ArrayList[String] = new ArrayList[String]()
val list: List[String] = arrayList  // OK (ArrayList implements List)

// Widening
val i: Int = 42
val l: Long = i  // OK (Int → Long)
```

<!-- en: af0a3486c8 -->
## Portée des variables

<!-- en: 73b57e1291 -->
### Variables locales

Variables déclarées dans une méthode ou un bloc :

```onion
def method: void {
  val local: Int = 10
  if true {
    val nested: Int = 20
    println(local)   // OK
    println(nested)  // OK
  }
  // println(nested)  // ERROR: nested not in scope
}
```

<!-- en: a39d4e674d -->
### Champs

Déclarez les champs avec `val` / `var` et accédez-y par `this.field` :

```onion
class Counter {
  var count: Int

  public:
    def this {
      this.count = 0  // Initialize member
    }

    def increment: void {
      this.count = this.count + 1  // Access member
    }

    def getCount: Int = this.count  // Return member value
}
```

<!-- en: 5f7e91f0c4 -->
### Variables statiques

Les membres statiques appartiennent à la classe, pas aux instances :

```onion
class MathUtils {
  public:
    static val PI: Double = 3.14159

    static def square(x: Double): Double = x * x
}

// Access static members
val pi: Double = MathUtils::PI
val result: Double = MathUtils::square(5.0)
```

<!-- en: aa5fc1d117 -->
### Valeurs de premier niveau dans plusieurs fichiers

Les fichiers d'un projet voient par leur nom les `val` et `var` de premier niveau des autres, comme les fonctions :

```onion
// src/config.on
val names = ["a", "b"]
def size(): Int = names.size
```

```onion
// src/main.on
println(names[0])   // a
println(size())     // 2
```

- **Le fichier exécuté** donne ses valeurs dans l'ordre, parmi ses autres instructions.
- **Tout autre fichier** donne toutes ses valeurs d'un coup, juste avant l'utilisation d'une fonction, d'une méthode ou d'une classe qui en lit une. Ses autres instructions ne s'exécutent pas, et `args` y est vide.
- Les noms propres au fichier passent en premier. Un nom déclaré par deux autres fichiers donne E0002.
- Un `var` peut être modifié depuis un autre fichier de `src/`. Un test de `tests/` peut seulement le lire.
- Quand deux valeurs de fichiers différents ont chacune besoin du type de l'autre, écrivez le type de l'une : `val limit: Int = ...`.

Les fonctions et valeurs d'une bibliothèque compilée arrivent avec son module. Ses `var` sont en lecture seule :

```onion
import { geo.* }          // the library has `module geo`

println(area(3, 2))       // a top-level function of geo
println(names.size)       // a top-level value of geo
```

- Les noms de votre projet passent en premier, de même que les importations statiques. `max(1, 2)` reste `Math::max`, que chaque fichier importe ; écrivez `geoMain::max(1, 2)` pour celui de la bibliothèque.
- Un nom présent dans deux bibliothèques importées est introuvable. Écrivez sa classe : `geoMain::area(3, 2)` pour `area` de `geo.on`.
- `internal def` garde une fonction à l'intérieur de son module.

<!-- en: 16601c5aae -->
## Inférence de types

Onion déduit le type d'un `val` / `var` local ou de premier niveau de sa valeur initiale. Pour un champ de classe, il faut écrire le type, sauf si la valeur elle-même le nomme, comme `new T(...)` ou un littéral :

```onion
// With explicit type
val name: String = "Alice"

// Inferred from the initializer
val age = 30         // Int
var greeting = "Hi"  // String
```

<!-- en: debba09019 -->
## Déclarations avec déstructuration

`val (a, b) = expr` associe des noms aux composants d'un enregistrement selon leur position (ou à un `Map.Entry` par getKey/getValue). Avec `var`, ces variables sont modifiables. La valeur initiale n'est évaluée qu'une fois ; un nombre différent est une erreur de compilation.

```onion
record Point(x: Int, y: Int)

val (a, b) = new Point(1, 2)   // a = 1, b = 2
var (mx, my) = new Point(7, 8)
mx = mx + 1
```

Une `List` et un tableau se décomposent par indice. S'il y a moins d'éléments que de noms, une exception est levée :

```onion
val (key, value) = "name=Alice".split("=", 2)   // key = "name", value = "Alice"
```

`_` ignore une valeur, autant de fois que nécessaire : `val (_, _, year) = date.split("/")`. Un `foreach` ([Structures de contrôle](control-flow.md)) et une [lambda finale](lambda-expressions.md#trailing-lambdas) décomposent une valeur de la même façon.

<!-- en: 770dc7d410 -->
## Types génériques (génériques Java)

Avec les types génériques Java, indiquez les paramètres de type entre `[]` :

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
}

val list: ArrayList[String] = new ArrayList[String]
val map: HashMap[String, Int] = new HashMap[String, Int]
```

<!-- en: b3a86918f8 -->
### Types primitifs en arguments de type

Un argument de type peut être primitif (par exemple `Int`). Onion utilise l'effacement de types de la JVM : les arguments primitifs sont donc convertis en objet, et inversement, à la frontière des appels :

```onion
val list: ArrayList[Int] = new ArrayList[Int]
list.add(1)
val x: Int = list.get(0)
```

<!-- en: 87b300482b -->
### Invariance des arguments de type

Les arguments de type sont **invariants** : `Box[Dog]` ne peut *pas* être affecté à `Box[Animal]`, même si `Dog` est un sous-type de `Animal`. Cela évite la pollution du tas (sinon, une vue `Box[Animal]` permettrait d'y ranger autre chose qu'un `Dog`). Seul un paramétrage identique est compatible :

```onion
class Animal { public: def this {} }
class Dog extends Animal { public: def this {} }

class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}

val bd: Box[Dog] = new Box(new Dog())
val same: Box[Dog] = bd        // OK: identical parameterization
// val wide: Box[Animal] = bd  // ERROR E0000: Box[Dog] is not a Box[Animal]
```

L'invariance concerne les *arguments* de type ; la classe générique elle-même suit toujours le sous-typage normal (par exemple, `ArrayList[String]` est une `List[String]`).

<!-- en: 7cf480db6d -->
## Types fonction

Les fonctions sont représentées par les interfaces `Function0` à `Function10` :

```onion
val func: (Int) -> Int = (x: Int) -> { return x * 2; }
val result: Int = func(5)  // 10
```

Quand le type de fonction attendu est connu, les paramètres d'une lambda peuvent omettre leur type. Sans type de fonction explicite, le type de retour est déduit du corps.

- `Function0` - Aucun paramètre
- `Function1` - Un paramètre
- `Function2` - Deux paramètres
- ... jusqu'à `Function10`

<!-- en: 13405cb5bd -->
## Étapes suivantes

- [Sûreté face à null](null-safety.md) - Types acceptant null et opérateur d'appel sûr
- [Structures de contrôle](control-flow.md) - if, while, for, match
- [Fonctions](functions.md) - Définition de fonctions et lambdas
- [Classes et objets](classes-and-objects.md) - Programmation orientée objet
