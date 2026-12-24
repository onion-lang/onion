<!-- en: 6904097b73 -->
# Fonctions

Les fonctions d'Onion permettent de regrouper du code réutilisable. Onion prend en charge les fonctions nommées (méthodes) et les fonctions anonymes (lambdas).

<!-- en: 9d24e45942 -->
## Définition de fonctions

<!-- en: 2de40987e8 -->
### Fonction simple

Définissez une fonction avec le mot-clé `def` :

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("Alice")
println(message)  // "Hello, Alice!"
```

<!-- en: dcbbbac98e -->
### Fonction à plusieurs paramètres

```onion
def add(a: Int, b: Int): Int = a + b

val sum: Int = add(5, 3)
println(sum)  // 8
```

Une longue liste de paramètres peut s'étendre sur plusieurs lignes : après `(`, après une `,` et avant `)`.

```onion
def volume(
  width: Int,
  height: Int,
  depth: Int
): Int = width * height * depth

println(volume(2, 3, 4))  // 24
```

<!-- en: 00409adc3c -->
### Fonction sans paramètre

```onion
def getCurrentTime: String = "#{System::currentTimeMillis()}"

println(getCurrentTime())
```

<!-- en: 27000ce52e -->
### Fonction sans valeur de retour

Une fonction qui ne renvoie aucune valeur a le type de retour `void` :

```onion
def printMessage(msg: String): void {
  println("Message: " + msg)
}

printMessage("Hello")
```

<!-- en: adf6d2eb25 -->
### Valeurs par défaut et arguments nommés

Les paramètres peuvent avoir une valeur par défaut ; l'appel peut alors les omettre, ou passer les arguments par leur nom (dans n'importe quel ordre). Cela vaut pour les méthodes et les constructeurs :

```onion
def greet(name: String, greeting: String = "Hello"): String {
  return greeting + ", " + name
}

greet("kota")                  // Hello, kota
greet("kota", "Yo")            // Yo, kota
greet(greeting = "Hi", name = "kota")
```

Une valeur par défaut est évaluée dans la méthode appelée, chaque fois que l'argument est omis. Elle peut utiliser :
- les paramètres déclarés avant elle : `def range(from: Int, to: Int = from + 10)`
- les champs et méthodes du receveur, même privés : `def f(n: Int, m: Int = this.limit)`

Une valeur par défaut qui cite son propre paramètre ou un paramètre suivant donne `E0002`.

La valeur par défaut appartient à la méthode que l'appel désigne à la compilation, et non à la classe de l'objet à l'exécution :

```onion
class A {
public:
  def this {}
  def f(n: Int = 5): Int = n
}
class B extends A {
public:
  def this {}
  override def f(n: Int = 9): Int = n * 100
}

val b = new B()
val a: A = b
a.f()   // 500: A's default (5), then B's f
b.f()   // 900: B's default (9)
```

Une méthode de sous-classe portant le même nom ne remplace jamais une valeur par défaut héritée.

<!-- en: 8d2888d715 -->
### Arguments variables

Un dernier paramètre `Type...` rassemble les arguments restants dans un tableau ; on peut aussi passer directement un tableau :

```onion
def join(parts: String...): String {
  var r = ""
  foreach p: String in parts { r = r + p }
  return r
}

join("a", "b", "c")   // "abc"
join(existingArray)   // array passes through
```

Une lambda à la place d'un argument variable est convertie vers le type de l'élément, comme partout ailleurs :

```onion
def runAll(tasks: Runnable...): void {
  foreach t: Runnable in tasks { t.run() }
}

runAll(() -> println("first"), () -> println("second"))
```

<!-- en: 209b493212 -->
### Méthodes d'extension

Les blocs `extension` ajoutent des méthodes à des types existants, y compris des classes Java ; elles sont résolues statiquement à l'endroit de l'appel :

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}

println("hello".shout())   // HELLO!
```

Un bloc déclare ses propres paramètres de type après le mot-clé. Ils sont visibles dans le type du receveur et dans chaque méthode, et l'appel les déduit du receveur :

```onion
extension[K, V] Map[K, V] {
  def firstKey(): K? {
    foreach e in this.entrySet() { return e.getKey() }
    return null
  }
}

val ages: Map[String, Int] = ["ann": 31]
val name: String? = ages.firstKey()   // K is String
```

- Une borne s'écrit comme pour une classe : `extension[T extends Comparable[T]] List[T]`.
- Une méthode peut ajouter les siens : `def pairWith[U](u: U): Map[T, U]`.
- `extension[T] List[T]` à côté de `extension List[Int]` rend ambigu un appel sur une `List[Int]` (E0006), tout comme à côté de `extension List`.
- Les extensions d'une bibliothèque arrivent avec son module : `import { geo.text.* }`. Les tests d'un projet voient celles de son `src/` sans importation, sauf si `src/` déclare un module.

Ces méthodes d'extension sont fournies avec Onion et ne demandent aucune importation. Elles sont écrites en Onion (`src/main/onion/onion/prelude/Prelude.on`) :

| Appel | Résultat |
|---|---|
| `(0..<10).step(3)` | `[0, 3, 6, 9]` : une valeur sur n d'un intervalle |
| `m.toList` sur une `Map[K, V]` | `List[Map.Entry[K, V]]`, dans l'ordre de la map |
| `arr.toList` sur un `Int[]`, `Double[]`, etc. | `List[Int]`, `List[Double]`, ... |
| `m.mapValues { ... }`, `m.filter { k, v -> ... }`, etc. sur une `Map[K, V]` | voir [Méthodes de Map](../reference/stdlib.md#map-methods) |
| `xs.groupBy { ... }`, `xs.countBy { ... }` sur une `List[T]` | une `Map` de chaque clé vers ses éléments, ou vers leur nombre |
| `a.union(b)`, `a.filter { ... }`, etc. sur un `Set[T]` | voir [Méthodes de Set](../reference/stdlib.md#set-methods) |
| `(1..5).map { ... }`, `it.foldl(0) { acc, x -> ... }`, etc. sur un `Iterable[T]` | voir [Méthodes d'Iterable](../reference/stdlib.md#iterable-methods) |

Une `extension` à vous portant le même nom a priorité sur elles.

<!-- en: 7473bfa133 -->
## Instructions return

<!-- en: 5500bc572e -->
### Retour explicite

Utilisez `return` pour quitter une fonction avant la fin :

```onion
def max(a: Int, b: Int): Int {
  if a > b {
    return a
  }
  return b
}
```

<!-- en: a8303a19c0 -->
### Corps réduit à une expression

Pour les fonctions courtes, préférez un corps réduit à une expression, avec `=` :

```onion
def square(x: Int): Int = x * x
```

<!-- en: 140bbbf7d8 -->
## Fonctions locales

Un `def` placé dans une méthode, ou dans n'importe quel bloc, déclare une fonction visible de ce seul bloc :

```onion
def total(xs: List[Int]): Int {
  var sum = 0
  def add(x: Int): void { sum += x }
  def fact(k: Int): Int {
    if k <= 1 { return 1 }
    return k * fact(k - 1)
  }
  foreach x in xs { add(fact(x)) }
  return sum
}
```

- Elle lit et modifie les variables locales qui l'entourent (`sum` ci-dessus).
- Elle peut s'appeler elle-même. Elle est visible de sa déclaration à la fin du bloc.
- Des fonctions déclarées juste l'une après l'autre peuvent s'appeler dans n'importe quel ordre ([exemple](#local-functions-that-call-each-other)).
- Dans le bloc, elle masque toute fonction ou méthode du même nom. Lui passer des arguments qu'elle n'accepte pas est une erreur de compilation ; la fonction externe n'est pas essayée.
- C'est une valeur de fonction, elle peut donc être transmise : `val f: (Int) -> Int = fact`.
- Les parenthèses sont obligatoires, même sans paramètre : `def now(): Long = ...`.
- Ses derniers paramètres peuvent avoir une valeur par défaut : `def log(text: String, level: Int = 1): void { ... }`. La valeur par défaut est calculée à chaque appel qui l'omet.
- Ses arguments sont donnés dans l'ordre, pas par nom. Elle n'accepte ni varargs ni paramètres de type, mais ceux de la méthode englobante sont accessibles.
- Un appel à elle-même en position de retour devient [une boucle](#tail-recursion), comme dans une méthode : la pile ne grandit pas.

<!-- en: da65e290b9 -->
### Des fonctions locales qui s'appellent entre elles

`sum` appelle `atom`, déclarée après elle :

```onion
def value(s: String): Int {
  var at = 0
  def sum(): Int {
    var n = atom()
    while at < s.length() && s[at] == '+' { at++; n += atom() }
    return n
  }
  def atom(): Int {
    if s[at] == '(' { at++; val n = sum(); at++; return n }
    at++
    return s[at - 1] - '0'
  }
  return sum()
}

println(value("1+(2+3)+4"))   // 10
```

Cela marche pour des fonctions déclarées juste l'une après l'autre. Une autre instruction entre elles, comme un `val`, met fin au groupe : une fonction placée avant ne voit pas celle placée après.

<!-- en: d0b7621d36 -->
## Expressions lambda

<!-- en: f7478270b5 -->
### Syntaxe des lambdas

Les fonctions anonymes utilisent la syntaxe `(params) -> { body }`. Une valeur de fonction s'appelle comme toute fonction, avec `f(args)` :

```onion
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

val result: Int = double(5)  // 10
```

Si le type de fonction attendu est connu, les types des paramètres peuvent être omis :

```onion
val double: (Int) -> Int = (x) -> { return x * 2; }
```

Sans type de fonction explicite, le type de retour est déduit :

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

<!-- en: 7fdd9b70b0 -->
### Lambda à plusieurs paramètres

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val sum: Int = add(3, 7)  // 10
```

<!-- en: 334fecef6e -->
### Lambda sans paramètre

```onion
val sayHello: () -> String = () -> { println("Hello!"); return "done"; }

sayHello()
```

<!-- en: 07680e65a0 -->
### Une lambda qui s'appelle elle-même

Un `val` de type fonction peut utiliser son propre nom dans la lambda :

```onion
val fact: (Int) -> Int = n -> if n <= 1 { 1 } else { n * fact(n - 1) }

println(fact(5))  // 120
```

Le type est obligatoire. Si une fonction nommée `fact` est déjà accessible, c'est elle qui est appelée.

<!-- en: 176abfa0c9 -->
## Fermetures

Les lambdas peuvent capturer les variables de la portée englobante :

```onion
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1
    return count;
  };
}

val counter: () -> Int = makeCounter()
println(counter())  // 1
println(counter())  // 2
println(counter())  // 3
```

<!-- en: ff8688f098 -->
### Capturer des variables de boucle

```onion
var i: Int = 0
val filter: (String) -> String = (line: String) -> {
  i = i + 1
  return line + " (line " + i + ")";
}

println(filter("First"))   // "First (line 1)"
println(filter("Second"))  // "Second (line 2)"
```

<!-- en: 57dfc6c85f -->
## Types fonction

Vous pouvez utiliser les interfaces `Function0` à `Function10`, ou la notation fléchée `(A, B) -> R` (avec un seul paramètre, les parenthèses sont facultatives : `A -> R`) :

```onion
// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

// Function with no parameters
val func0: () -> Int = () -> { return 42; }
```

Le nombre indique la quantité de paramètres :
- `Function0` - Aucun paramètre
- `Function1` - Un paramètre
- `Function2` - Deux paramètres
- ... jusqu'à `Function10` - Dix paramètres

<!-- en: 4438d4847c -->
## Fonctions d'ordre supérieur

Fonctions qui prennent ou renvoient d'autres fonctions :

```onion
def applyTwice(f: (Int) -> Int, value: Int): Int {
  val temp: Int = f(value)
  return f(temp)
}

val increment: (Int) -> Int = (x: Int) -> { return x + 1; }
val result: Int = applyTwice(increment, 5)  // 7
```

<!-- en: 073e300c63 -->
## Fonctions récursives

Une fonction peut s'appeler elle-même :

```onion
def factorial(n: Int): Int {
  if n <= 1 {
    return 1
  }
  return n * factorial(n - 1)
}

println(factorial(5))  // 120
```

<!-- en: b5735f3c4d -->
### Récursion terminale

**Optimisation des appels terminaux :** Onion transforme automatiquement en boucles les fonctions à récursion terminale. Une récursion profonde ne fait donc pas déborder la pile.

Avec `--verbose`, le compilateur indique quelles méthodes sont optimisées pour la récursion terminale.

Les fonctions à récursion terminale supportent de grandes profondeurs sans débordement de pile :

```onion
// Tail-recursive factorial with accumulator
def factorialTail(n: Int, acc: Int): Int {
  if (n <= 1) {
    return acc
  }
  return factorialTail(n - 1, n * acc)  // Tail call - optimized to loop
}

def factorial(n: Int): Int {
  return factorialTail(n, 1)
}

println(factorial(5))     // 120
println(factorial(1000))  // Works without stack overflow!
```

**Qu'est-ce que la récursion terminale ?** Un appel récursif est en « position terminale » quand il est la dernière opération avant le retour. Le compilateur repère ce schéma et transforme la récursion en une boucle efficace.

**Avantages :**
- Évite `StackOverflowError` en cas de récursion profonde
- Utilisation constante de la pile
- Performances équivalentes à celles d'une boucle

**Limites :**
- L'autorécursion directe est optimisée automatiquement ; la récursion mutuelle (plusieurs méthodes qui s'appellent entre elles en position terminale) n'est *pas* détectée automatiquement
- L'appel récursif doit être en position de retour (aucune opération après l'appel)
- Une [fonction locale](#local-functions) est optimisée aussi, de même qu'une [lambda qui s'appelle elle-même](#lambda-that-calls-itself)

<!-- en: 4bd7b91da8 -->
### Récursion mutuelle

La détection automatique ne repère pas deux méthodes qui s'appellent l'une l'autre en position terminale : chaque appel vise une *autre* méthode, ce qui ne ressemble jamais à « une méthode qui s'appelle elle-même ». Marquez chaque méthode du groupe avec `@TailRecursive` pour activer l'optimisation ; le compilateur les fusionne en une seule méthode à machine à états, au lieu d'une boucle :

```onion
class Parity {
private:
  @TailRecursive
  def isEven(n: Int): Boolean {
    if n == 0 { return true }
    return isOdd(n - 1)
  }

  @TailRecursive
  def isOdd(n: Int): Boolean {
    if n == 0 { return false }
    return isEven(n - 1)
  }
public:
  def check(n: Int): Boolean = isEven(n)
}

println(new Parity().check(100000))  // true, no stack overflow
```

Le groupe n'est optimisé que si chaque membre est `private`, si tous ont le même type de retour et les mêmes types de paramètres, et si chaque appel terminal dans le groupe vise un autre membre. Un groupe annoté qui ne remplit pas ces conditions n'est pas une erreur : l'annotation reste simplement sans effet, et le compilateur émet l'avertissement `W0016` pour le signaler dès la compilation, avant un éventuel `StackOverflowError`. Voir les conditions complètes dans [Optimisation des appels terminaux](../compiler/tail-call-optimization.md#mutual-recursion-with-tailrecursive).

<!-- en: d80357b363 -->
## Surcharge de méthodes

Une classe peut avoir plusieurs méthodes de même nom, avec des types de paramètres différents :

```onion
class Calculator {
  public:
    def add(a: Int, b: Int): Int = a + b

    def add(a: Double, b: Double): Double = a + b

    def add(a: String, b: String): String = a + b
}

val calc: Calculator = new Calculator
println(calc.add(5, 3))           // 8
println(calc.add(2.5, 3.7))       // 6.2
println(calc.add("Hello", "!"))   // "Hello!"
```

<!-- en: 7fe1b3439e -->
## Méthodes statiques

Une méthode peut être statique (propre à la classe) plutôt que liée à une instance :

```onion
class MathUtils {
  public:
    static def square(x: Int): Int = x * x

    static def cube(x: Int): Int = x * x * x
}

// Call static methods with ::
println(MathUtils::square(5))  // 25
println(MathUtils::cube(3))    // 27
```

<!-- en: 24c1feb7d8 -->
## Exemples de fonctions

<!-- en: 542dbb6421 -->
### Fonction de filtrage

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def filterLines(lines: List[String], predicate: (String) -> Boolean): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach line: String in lines {
    if predicate(line) {
      result << line
    }
  }

  return result
}

val startsWithError: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

val lines: List[String] = ["INFO: OK", "ERROR: Failed", "ERROR: Timeout"]
val errors: List[String] = filterLines(lines, startsWithError)
```

<!-- en: 569c06a01e -->
### Fonction de transformation

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def mapLines(lines: List[String], transform: (String) -> String): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach line: String in lines {
    result << transform(line)
  }

  return result
}

val toUpper: (String) -> String = (s: String) -> { return s.toUpperCase(); }

val lines: List[String] = ["hello", "world"]
val upper: List[String] = mapLines(lines, toUpper)
```

<!-- en: 0f443fd6dc -->
## Bonnes pratiques

<!-- en: 4cdee96386 -->
### Responsabilité unique

Chaque fonction doit bien faire une seule chose :

```onion
// Good: Each function has a single purpose
def readFile(path: String): String { ... }
def parseData(content: String): Data { ... }
def validateData(data: Data): Boolean { ... }

// Bad: Function does too much
def processFile(path: String): Boolean {
  // Reads, parses, validates, and saves
  ...
}
```

<!-- en: 44f668c5d2 -->
### Des noms parlants

Choisissez des noms de fonction clairs et parlants :

```onion
// Good
def calculateTotalPrice(items: Item[]): Double { ... }
def isValidEmail(email: String): Boolean { ... }

// Bad
def calc(arr: Item[]): Double { ... }
def check(s: String): Boolean { ... }
```

<!-- en: 65833d821b -->
### Des fonctions courtes

Visez des fonctions qui tiennent sur un écran :

```onion
def processOrder(order: Order): Boolean {
  if !validateOrder(order) {
    return false
  }

  if !chargePayment(order) {
    return false
  }

  if !shipOrder(order) {
    return false
  }

  true
}
```

<!-- en: ba2a621d7a -->
## Étapes suivantes

- [Classes et objets](classes-and-objects.md) - Les méthodes dans les classes
- [Expressions lambda](lambda-expressions.md) - Les lambdas en détail
- [Exemples](../examples/functional.md) - Exemples de programmation fonctionnelle
