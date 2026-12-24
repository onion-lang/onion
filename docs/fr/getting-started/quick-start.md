<!-- en: 1b80019c20 -->
# Démarrage rapide

Ce guide présente l'essentiel d'Onion pour que vous soyez vite productif.

<!-- en: 60cd8713c2 -->
## Variables et types

Onion est à typage statique. Une déclaration locale `val` / `var` peut porter une annotation de type, ou l'omettre quand il y a une valeur initiale :

```onion
// Type annotation
val name: String = "Alice"
val age: Int = 30
val price: Double = 19.99

// Type inference (local only)
val count = 42         // Inferred as Int
var greeting = "Hello" // Inferred as String
```

<!-- en: a4f7c290de -->
## Structures de contrôle

<!-- en: f5f0d312b7 -->
### If-Else

```onion
val x: Int = 10

if x > 5 {
  println("x is greater than 5")
} else {
  println("x is 5 or less")
}
```

<!-- en: 5a5f1ae0bd -->
### Boucle while

```onion
var i: Int = 0
while i < 5 {
  println(i)
  i = i + 1
}
```

<!-- en: 387dcc6b5a -->
### Boucle for

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println("Count: " + i)
}
```

<!-- en: e8f96be3f1 -->
### Boucle foreach

```onion
val names: java.util.List[String] = ["Alice", "Bob", "Charlie"]
foreach name: String in names {
  println("Hello, " + name)
}
```

<!-- en: 8ad39685c3 -->
### Match (filtrage par motif)

```onion
val score: Int = 85

score match {
  case 90..100 =>
    println("Grade: A")
  case 80..<90 =>
    println("Grade: B")
  case 70..<80 =>
    println("Grade: C")
  case _ =>
    println("Grade: F")
}
```

<!-- en: 98c1a37df1 -->
## Fonctions

<!-- en: 5551b8c5bd -->
### Fonction simple

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("World")
println(message)
```

<!-- en: ef684bfe77 -->
### Expressions lambda

```onion
// Lambda syntax: (params) -> { body }
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val result: Int = add(5, 3)  // 8
println(result)
```

<!-- en: 6700d53fb5 -->
### Fonction à plusieurs paramètres

```onion
def multiply(a: Int, b: Int): Int = a * b

println(multiply(6, 7))  // 42
```

<!-- en: 6985cd4223 -->
## Listes et tables associatives

```onion
val colors = ["red", "green", "blue"]
val ages = ["alice": 30, "bob": 25]

println(colors[0])        // "red"
println(colors.size)      // 3
println(ages["alice"])    // 30

foreach color: String in colors {
  println(color)
}
```

Les opérations en chaîne sont intégrées ; un indice est donc rarement nécessaire :

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

La bibliothèque standard reçoit et renvoie des listes. Les tableaux servent à dialoguer avec Java (`main(args: String[])`, `byte[]`) et utilisent `.length` là où une liste utilise `.size`.

<!-- en: 42b1456afd -->
## Classes et objets

<!-- en: 68d284783b -->
### Classe simple

```onion
class Person {
  val name: String
  var age: Int

  public:
    def this(n: String, a: Int) {
      this.name = n
      this.age = a
    }

    def greet: String = "Hello, I'm " + this.name
}

val person: Person = new Person("Alice", 30)
println(person.greet)
```

À retenir :
- On accède aux champs par `this.field`
- Les membres sont privés par défaut
- `public:` marque les membres publics
- `def this` déclare un constructeur

<!-- en: 7f72ddf620 -->
### Héritage

```onion
interface Logger {
  def log(message: String): void
  def count(): Int
}

class BasicLogger conforms Logger {
  var n: Int

  public:
    def this { this.n = 0 }
    def log(message: String): void {
      this.n = this.n + 1
      println(message)
    }
    def count(): Int = n
}

// `forward` auto-implements the Logger interface by delegating to `delegate`.
class PrefixLogger conforms Logger {
  forward val delegate: Logger

  public:
    def this(delegate: Logger) {
      this.delegate = delegate
    }
}
```

Syntaxe :
- `class Child extends Parent` - étend une classe
- `class Impl conforms Interface` - implémente une interface
- `class Multi extends Parent conforms Interface` - les deux
- `forward val m: Interface` - implémente `Interface` automatiquement en déléguant à `m`

<!-- en: b5ca04976f -->
## Interopérabilité avec Java

Onion utilise les bibliothèques Java sans intermédiaire :

```onion
import {
  java.io.File;
  javax.swing.JFrame;
  javax.swing.JButton;
}

val frame: JFrame = new JFrame("My Window")
frame.setSize(400, 300)
frame.setVisible(true)

val file: File = new File("data.txt")
if file.exists {
  println("File exists!")
}
```

<!-- en: a67cc138b0 -->
### Classes Java courantes

```onion
// Math operations
val random: Double = Math::random()
val sqrt: Double = Math::sqrt(16.0)

// String operations
val upper: String = "hello".toUpperCase()
val length: Int = "hello".length

// Parsing
val num: Int = JInteger::parseInt("42")
```

<!-- en: d45c27e5f4 -->
## Gestion des exceptions

```onion
try {
  val value: Int = JInteger::parseInt("not a number")
  println(value)
} catch e: NumberFormatException {
  println("Invalid number format: " + e.getMessage)
}
```

<!-- en: 7d8adcd05c -->
## Conversion de types

Le mot-clé `as` convertit un type. Pour enchaîner avec un appel de méthode, mettez des parenthèses :

```onion
val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int

val obj: Object = "Hello"
val str: String = obj as String

// When chaining method calls, parentheses are required
val btn: Object = getButton()
val text: String = (btn as JButton).getText()
```

<!-- en: c3a530ad0a -->
## Système de modules

```onion
// Import Java classes
import {
  java.util.ArrayList;
  java.util.HashMap;
  java.io.File;
}

// Use fully qualified names without import
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
```

<!-- en: c148b716b0 -->
## Shapes : lire des données désordonnées

C'est ici qu'Onion se distingue des langages ci-dessus. Une clause `shape` décrit la correspondance entre un texte et un enregistrement, et les deux sens découlent de cette seule description :

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
  shape doc  = json
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

La lecture renvoie un `Outcome` : une valeur, ou **toutes** les raisons de son absence :

```onion
val o = Pt::text().parse("3,x")
if o.isOk() { println(o.get().x()) }
else        { println(o.describe()) }
// <input>:1: : expected match of /(-?\d+),(-?\d+)/, found 3,x
```

Un échec sait d'où il vient et ce qu'il attendait. `null` ne peut vous dire ni l'un ni l'autre.

Et la lecture de nombreuses lignes conserve celles qui ont échoué, au lieu de les écarter :

```onion
val each = file"points.txt".eachLine(Pt::text())
println(Outcome::values(each).size + " read, " + Outcome::defects(each).size + " not")
```

Le `ensures result` ci-dessus n'est pas un commentaire. Le compilateur exécute `roundtrip` sur des valeurs d'échantillon pendant la compilation, et une réponse fausse est une erreur de compilation. Voir le [guide des Shapes](../guide/shapes.md).

<!-- en: 3985b147e9 -->
## Étapes suivantes

- [Shapes](../guide/shapes.md) - Ce qui change : frontières, `Outcome`, réversibilité
- [Guide du langage](../guide/overview.md) - Les fonctions du langage en profondeur
- [Exemples](../examples/overview.md) - Des programmes plus complets
- [Référence des outils](../tools/compiler.md) - Les options du compilateur
