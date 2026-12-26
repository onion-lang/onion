<!-- en: cd444f31cc -->
# Syntaxe de base

Ce guide présente les éléments de syntaxe fondamentaux du langage de programmation Onion.

<!-- en: 5adaacd267 -->
## Commentaires

Les commentaires s'écrivent comme en C et en Java :

```onion
// Single-line comment

/*
 * Multi-line comment
 * Spans multiple lines
 */
```

<!-- en: e68ef70099 -->
## Variables

<!-- en: cec8d298e8 -->
### Déclaration de variables

Les variables se déclarent avec `val` (immuable) ou `var` (modifiable). Les déclarations locales peuvent omettre le type quand une valeur initiale est donnée ; sinon, écrivez le type explicitement :

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val price: Double = 19.99
val isActive: Boolean = true
```

Une affectation met à jour une variable existante ; elle n'en déclare pas de nouvelle.

<!-- en: 539baab165 -->
### Conventions de nommage

- Les noms de variables sont en camelCase : `firstName`, `totalCount`
- Les noms de classes sont en PascalCase : `Person`, `Calculator`
- On accède aux champs par `this.field`

<!-- en: 0ecddfbb00 -->
## Types primitifs

Onion prend en charge les types primitifs habituels de la JVM :

| Type | Description | Exemple |
|------|-------------|---------|
| `Int` | Entier sur 32 bits | `42` |
| `Long` | Entier sur 64 bits | `42L` |
| `Double` | Virgule flottante sur 64 bits | `3.14` |
| `Float` | Virgule flottante sur 32 bits | `3.14f` |
| `Boolean` | vrai ou faux | `true`, `false` |
| `Char` | Un seul caractère | `'A'` |
| `Byte` | Entier sur 8 bits | `127` |
| `Short` | Entier sur 16 bits | `1000` |

<!-- en: 21c8d3ed4c -->
## Littéraux

<!-- en: 8f0a5f2ffa -->
### Littéraux de chaîne

```onion
val greeting: String = "Hello, World!"
val multiline: String = "Line 1\nLine 2\nLine 3"
val withQuotes: String = "She said \"Hello\""
```

<!-- en: f10f5ce3bc -->
### Littéraux numériques

```onion
val decimal: Int = 42
val hex: Int = 0xFF
val binary: Int = 0b1010
val octal: Int = 077
val longValue: Long = 100L
val byteValue: Byte = 5B
val shortValue: Short = 5S
val doubleValue: Double = 3.14
val floatValue: Float = 3.14f
val scientific: Double = 1.23e10
```

Le tiret bas regroupe les chiffres dans tout littéral numérique :

```onion
val million = 1_000_000
val mask = 0xFF_FF
val flags = 0b1010_1010
val precise = 1_234.5
```

<!-- en: 19b7c161e6 -->
### Littéraux de caractère

```onion
val letter: Char = 'A'
val newline: Char = '\n'
val tab: Char = '\t'
```

<!-- en: c9c81d809b -->
### Littéraux booléens

```onion
val isTrue: Boolean = true
val isFalse: Boolean = false
```

<!-- en: 9b8083ba20 -->
### Littéral nul

```onion
val nullable: String? = null   // null needs a nullable type (W0012 otherwise)
```

<!-- en: e844bf426f -->
## Opérateurs

<!-- en: d827676d34 -->
### Opérateurs arithmétiques

```onion
val a: Int = 10
val b: Int = 3

val sum: Int = a + b        // 13
val diff: Int = a - b       // 7
val product: Int = a * b    // 30
val quotient: Int = a / b   // 3
val remainder: Int = a % b  // 1
```

<!-- en: 179f176bec -->
### Opérateurs de comparaison

```onion
val x: Int = 5
val y: Int = 10

x == y  // false (equal)
x != y  // true  (not equal)
x < y   // true  (less than)
x > y   // false (greater than)
x <= y  // true  (less than or equal)
x >= y  // false (greater than or equal)
```

<!-- en: 6da96c262f -->
### Opérateurs logiques

```onion
val a: Boolean = true
val b: Boolean = false

a && b  // false (logical AND)
a || b  // true  (logical OR)
!a      // false (logical NOT)
```

<!-- en: 9f815a4008 -->
### Opérateurs d'affectation

```onion
var x: Int = 10

x = 20       // Simple assignment
x += 5       // Add and assign
x -= 3       // Subtract and assign
x *= 2       // Multiply and assign
```

<!-- en: 960869a9b6 -->
### Incrémentation et décrémentation

```onion
var count: Int = 0
count++      // 1
count--      // 0
```

<!-- en: 49522c30ca -->
### Opérateur de conversion de type

Le mot-clé `as` convertit un type. Pour enchaîner un appel de méthode, ajoutez des parenthèses :

```onion
val x: Double = 3.14
val y: Int = x as Int  // Cast to Int (3)

val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int

// When chaining method calls, parentheses are required
val btn: Object = getButton()
val text: String = (btn as JButton).getText()
```

<!-- en: 2bbb3ae3c8 -->
### Opérateur d'ajout à une liste

L'opérateur `<<` ajoute des éléments à une liste :

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"
```

Sur un `StringBuilder`, `sb << "text"` équivaut à `sb.append("text")`.

<!-- en: 370d505098 -->
## Listes et maps

Écrivez une liste entre crochets. C'est ce que vous utiliserez la plupart du temps : la bibliothèque standard prend et renvoie des listes, jamais des tableaux.

```onion
val colors = ["red", "green", "blue"]
val scores = [95.5, 87.3, 91.0]
val empty: List[String] = []          // annotate when there is nothing to infer from
```

Lisez et écrivez les éléments avec `[]`, et obtenez la taille avec `.size` :

```onion
val first = colors[0]      // "red"
val n = colors.size        // 3
```

Un littéral de map associe des clés à des valeurs :

```onion
val ages = ["alice": 30, "bob": 25]
val lookup = ages["alice"]            // 30
val nothing: Map[String, Int] = [:]   // the empty map
```

Les listes disposent d'opérations à enchaîner, si bien qu'un indice est rarement nécessaire :

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

Voir [Collections](collections.md) pour l'ensemble complet.

<!-- en: 38e2caa951 -->
### Tableaux

Les tableaux existent, mais vous n'en avez besoin qu'à un seul endroit : pour dialoguer avec Java. Les cas habituels sont `main(args: String[])`, `byte[]` pour les E/S binaires et les arguments variables.

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val length: Int = buffer.length   // .length, not .size — arrays are the Java type
```

`args.toList` transforme un tableau en liste quand vous voulez retrouver ces opérations.

<!-- en: 0c077656c3 -->
## Expressions

<!-- en: de218e72f2 -->
### Expressions arithmétiques

```onion
val result: Int = (10 + 5) * 2 - 3  // 27
val average: Double = (10 + 20 + 30) / 3.0
```

<!-- en: 3e077f50a5 -->
### Concaténation de chaînes

```onion
val firstName: String = "Alice"
val lastName: String = "Smith"
val fullName: String = firstName + " " + lastName

val age: Int = 30
val message: String = "I am " + age + " years old"
```

<!-- en: 908c534a10 -->
### Appels de méthode

```onion
// Static method call
println("Hello")

// Instance method call
val text: String = "hello"
val upper: String = text.toUpperCase()
val len: Int = text.length
```

<!-- en: dc8be68e44 -->
### Création d'objets

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
val array: String[] = new String[10]
val grid: Int[][] = new Int[2][3]    // 2 rows of 3
val rows: Int[][] = new Int[3][]     // 3 rows, each null until assigned
rows[0] = new Int[5]
```

<!-- en: 8f9ed94d94 -->
## Éléments d'un bloc

<!-- en: 3696e3efff -->
### Expressions dans les blocs

Toute expression peut apparaître directement dans un bloc :

```onion
println("Hello")
var x: Int = 10
x = x + 1
```

<!-- en: e3a0c4c627 -->
### Expressions de bloc

Les blocs sont délimités par des accolades :

```onion
{
  val temp: Int = 5
  println(temp)
  // temp is only visible in this block
}
```

<!-- en: e46e696e3c -->
## Portée et visibilité

<!-- en: 8b461c4c61 -->
### Variables locales

Les variables déclarées dans une méthode ou un bloc sont locales à cette portée :

```onion
def method: void {
  val local: Int = 10
  // local is only visible here
}
```

<!-- en: f21919d478 -->
### Champs

Les champs se déclarent avec `val` / `var` et on y accède par `this.field` :

```onion
class Example {
  var count: Int
  val name: String = "default"

  public:
    def increment: void {
      this.count = this.count + 1
    }
}
```

<!-- en: 372ecccc04 -->
### Modificateurs d'accès

Par défaut, les membres sont privés. Utilisez `public:` pour marquer les membres publics :

```onion
class Person {
  val ssn: String = "000-00-0000"  // Private by default

  public:
    val name: String = "Alice"  // Public

    def getName: String = this.name  // Public method
}
```

<!-- en: 2354489eaa -->
## Interfaces

Une interface déclare des signatures de méthodes sans corps. Une interface entière peut tenir sur une seule ligne, et une méthode sans corps peut être suivie de l'accolade fermante `}` sur la même ligne :

```onion
interface Shape { def area(): Double }

class Circle extends Object conforms Shape {
  val r: Double
public:
  def this(r: Double) { this.r = r }
  override def area(): Double = 3.14 * this.r * this.r
}

val s: Shape = new Circle(2.0)
println(s.area())   // 12.56
```

<!-- en: e29c4f55b3 -->
## Système de modules

<!-- en: ad86c77e93 -->
### Instructions d'importation

Importez des classes Java pour les utiliser dans votre code Onion :

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val map: HashMap[String, String] = new HashMap[String, String]()
val file: File = new File("data.txt")
```

<!-- en: ccc8759435 -->
### Noms pleinement qualifiés

Vous pouvez aussi utiliser des noms pleinement qualifiés sans importation :

```onion
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
```

<!-- en: c5077a3cc8 -->
## Étapes suivantes

- [Variables et types](variables-and-types.md) - Le système de types en détail
- [Structures de contrôle](control-flow.md) - Conditions et boucles
- [Fonctions](functions.md) - Définition de fonctions et lambdas
