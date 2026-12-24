<!-- en: e8ec7d6bd8 -->
# Expressions lambda

Les expressions lambda offrent une façon concise de créer des fonctions anonymes en Onion.

<!-- en: db4ac7975e -->
## Syntaxe des lambdas

Une lambda s'écrit `(parameters) -> body`, où le corps est une expression ou un bloc :

```onion
// Expression body
val double = (x: Int) -> x * 2

// Bare single parameter (type inferred from the expected function type)
val triple: Int -> Int = x -> x * 3

// Multiple parameters
val add = (a: Int, b: Int) -> a + b

// Block body for multiple statements
val greet: () -> String = () -> { println("Hello!"); return "done"; }
```

<!-- en: 495dc7635d -->
### Lambdas finales

Quand une lambda est le dernier argument d'un appel, elle peut suivre l'appel sous forme de bloc entre accolades. Les paramètres se placent avant `->`, dans les accolades, et une lambda sans paramètre n'a pas besoin de flèche : la dernière expression du bloc est sa valeur. Cela fonctionne pour les appels d'instance, statiques et non qualifiés, avec ou sans liste d'arguments entre les deux :

```onion
list.map { x -> x * 2 }
list.fold(0) { acc, x -> acc + x }
val f: Future[Int] = Future::async { compute() }
val g: Future[Int] = Future::async { -> compute() }   // same, with an explicit arrow
Timing::measure("step") { expensiveOperation() }
```

Les paramètres à valeur par défaut placés avant la lambda peuvent être omis, et les arguments qui la précèdent peuvent être nommés :

```onion
def retry(times: Int, wait: Int = 100, body: () -> Int): Int = body()

retry(3) { 5 }               // retry(3, body = () -> 5)
retry(times = 3) { 5 }
```

Une surcharge qui accepte les arguments dans l'ordre où ils sont écrits est prioritaire.

Un paramètre qui est un enregistrement, une `Map.Entry`, une liste ou un tableau peut être décomposé sur place. Les parenthèses délimitent les parties, et `_` en ignore une :

```onion
val prices = ["tea", "milk"].zip([300, 200])
println(prices.map { (name, yen) -> "#{name}: #{yen}" })       // [tea: 300, milk: 200]
println(prices.fold(0) { total, (_, yen) -> total + yen })     // 500
```

- `{ (a, b) -> ... }` reçoit **une** valeur en deux parties. `{ a, b -> ... }` reçoit **deux** valeurs, comme celles que donnent les méthodes propres à une map : `ages.filter { name, age -> age > 20 }`.
- Utiliser une forme là où il faut l'autre donne E0101, avec une indication qui montre la bonne.

Dans une position de condition (la condition de `if`, `while` et `do ... while`, la collection de `foreach ... in`, la valeur examinée par `match`, l'en-tête de `for`), une `{` seule ouvre le bloc d'instructions : `if flag { ... }` et `foreach x in xs { ... }` gardent donc leur sens habituel. Seule la forme avec flèche y est une lambda ; pour passer une lambda sans flèche dans une condition, mettez l'appel entre parenthèses :

```onion
if xs.any { x -> x > 0 } { println("positive") }   // arrow form: a lambda
if (once { 1 }) == 1 { println("one") }             // parenthesized: a lambda
if ready { println("go") }                          // block of the if
```

Dans une liste d'arguments, ou partout ailleurs où une valeur est attendue, une lambda entre accolades a besoin de sa flèche. `{ -> body }` y est une lambda sans paramètre, si bien qu'un appel qui prend deux lambdas peut utiliser les accolades pour les deux. Sans la flèche, `{ "c" }` est un bloc dont la valeur est `"c"`, et non une lambda :

```onion
opt.fold({ -> "none" }, { s -> s.toUpperCase() })
val h: () -> Int = { -> 7 }
twice({ "c" })     // E0005: the argument is the String "c"
```

<!-- en: 3046f6048b -->
## Inférence de types

Quand le type de fonction attendu est connu, les types des paramètres peuvent être omis :

```onion
val add: (Int, Int) -> Int = (x, y) -> { return x + y; }
```

Si la lambda n'a pas de type de fonction explicite, le type de retour est déduit de son corps :

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

Quand aucun type de fonction n'est attendu, les types des paramètres doivent être explicites.

Une lambda tire aussi les types de ses paramètres des autres arguments, où qu'ils se trouvent :

```onion
def check[T](test: T -> Boolean, make: () -> T): Boolean = test.call(make.call())
def chain[T, U](x: T, f: T -> U, g: U -> Boolean): Boolean = g.call(f.call(x))

check((n) -> n > 2) { 3 }                  // `make` gives an Int, so `n` is an Int
chain(3, (x) -> "n" + x) { s -> s.length() == 2 }   // `f` gives a String, so `s` is a String
```

Les arguments s'exécutent toujours dans l'ordre où ils sont écrits.

<!-- en: 9386a1368a -->
## Appeler des lambdas

Les valeurs de fonction s'appellent directement avec la syntaxe d'appel :

```onion
val double = (x: Int) -> x * 2
println(double(21))   // 42
```

En interne, une valeur de fonction est un objet qui implémente `onion.Function0` .. `onion.Function10`, dont l'unique méthode est `call` ; `double(21)` est compilé en `double.call(21)`. Le code Java l'invoque par ce nom.

Toute valeur qui est une fonction s'appelle de la même façon, avec le `(` sur la même ligne :

```onion
def adder(n: Int): Int -> Int = x -> x + n
val steps: List[Int -> Int] = [adder(1), adder(10)]

println(adder(1)(2))             // 3
println(steps[1](5))             // 15
println(((x: Int) -> x * x)(7))  // 49
```

De même pour un champ qui contient une fonction. Une méthode ou une méthode d'extension de ce nom passe d'abord :

```onion
class Rule(val check: Int -> Boolean) { }

val even = new Rule(n -> n % 2 == 0)
println(even.check(4))           // true
```

<!-- en: dce76680e1 -->
## Types de fonctions

Le type d'une lambda peut s'écrire avec la syntaxe fléchée `(A, B) -> R`. Pour un seul paramètre, les parenthèses sont facultatives (`A -> R`) :

```onion
// Function with 0 parameters
val func0: () -> Int = () -> { return 42; }
val value: Int = func0()

// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }
val doubled: Int = func1(10)

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val sum: Int = func2(3, 7)
```

Un type de fonction peut être mis entre parenthèses. `(Int -> Int)` équivaut à `Int -> Int`, et se lit mieux après `as` :

```onion
val stored: Object = (x: Int) -> x * 2
val twice = stored as (Int -> Int)
println(twice(21))   // 42
```

<!-- en: bd66163707 -->
### Fonctions qui renvoient void

Pour les lambdas qui n'ont que des effets de bord, le type de retour peut s'écrire `void` ou `Unit`. À l'exécution, ces types sont effacés en `Object`, et le corps de la lambda renvoie donc `null` :

```onion
def repeat(n: Int, block: () -> Unit): void {
  for var i: Int = 0; i < n; i = i + 1 {
    block()
  }
}

repeat(3, () -> { println("tick") })
```

Personne n'utilise la valeur d'une telle lambda : les branches d'un `try`, `if` ou `match` final n'ont donc pas besoin d'un type commun. Il en va de même pour une interface Java dont la méthode renvoie `void` :

```onion
repeat(1) { try { Integer::parseInt("x") } catch e: Exception { println("not a number") } }
```

Là où le résultat est utilisé, chaque branche doit toujours donner une valeur (`E0000`).

<!-- en: c9a26fadc8 -->
## Passer une fonction ou une méthode

Là où une fonction est attendue, son nom suffit :

```onion
def twice(n: Int): Int = n * 2

println([1, 2].map(twice))        // [2, 4]
val f: Int -> Int = twice
[1, 2].forEach(println)
```

Le nom peut être celui d'une fonction de ce fichier, d'un autre fichier ou d'une bibliothèque importée, d'une méthode de la classe où vous êtes, ou d'une méthode statique que vous importez. Une variable du même nom est prioritaire.

Pour une méthode d'une autre classe, écrivez `Type::method` :

```onion
val nums = ["1", "2"].map(Json::parse)       // s -> Json::parse(s)
val names = [" a ", "b "].map(String::trim)  // (s: String) -> s.trim()
["x", "y"].forEach(IO::println)
val larger: (Int, Int) -> Int = Math::max
```

- Une méthode statique reçoit les arguments de la fonction. Une méthode d'instance reçoit d'abord son receveur.
- Quand les deux sortes de méthodes portent ce nom, la méthode statique est choisie.
- En argument d'un appel, c'est la surcharge ayant le moins de paramètres qui est utilisée. Écrivez une lambda pour en utiliser une autre.
- Un champ statique, ou une fonction qui renvoie une valeur sans argument, reste cette valeur.
- `val f = String::trim` donne E0004 et `val f = twice` donne E0002, car rien n'indique de quel type de fonction il s'agit.

<!-- en: 8a805bdc18 -->
## Interfaces fonctionnelles Java (conversion SAM)

Les lambdas se convertissent en n'importe quelle interface Java à une seule méthode abstraite :

```onion
val r: Runnable = () -> println("ran")
new Thread(r).start()

val cmp: Comparator[Integer] = (a, b) -> (b as Int) - (a as Int)
Collections::sort(xs, cmp)

// Argument position works too
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 7d154db864 -->
### Arguments de type primitifs

Onion emballe les arguments de type primitifs au niveau de l'interface générique : `Comparator[Int]` est donc représenté en interne par `Comparator[Integer]`. Vous pouvez néanmoins écrire les paramètres de la lambda avec leurs types primitifs :

```onion
import { java.util.Comparator }

val cmp: Comparator[Int] = (a: Int, b: Int) -> a - b
Collections::sort(xs, cmp)

// The same lambda can be written directly at argument position.
Collections::sort(xs, (a: Int, b: Int) -> a - b)
```

Le compilateur fait correspondre les types primitifs des paramètres à la signature emballée de l'interface et génère automatiquement la méthode pont nécessaire. Cela fonctionne aussi pour les types de retour primitifs :

```onion
import { java.util.function.Supplier }

val s: Supplier[Int] = () -> 42
```

<!-- en: c2cb8346fe -->
## Fermetures

Les lambdas peuvent capturer des variables de la portée qui les entoure :

<!-- en: c509e36649 -->
### Fermeture simple

```onion
val multiplier: Int = 10
val multiply: (Int) -> Int = (x: Int) -> { return x * multiplier; }

println(multiply(5))  // 50
```

<!-- en: 4b554d65fb -->
### Fermetures qui modifient

Les fermetures peuvent modifier les variables capturées :

```onion
var count: Int = 0
val increment: () -> Int = () -> {
  count = count + 1
  return count;
}

println(increment())  // 1
println(increment())  // 2
println(increment())  // 3
```

<!-- en: 4521bfba4a -->
### Fabrique de compteurs

```onion
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1
    return count;
  };
}

val counter1: () -> Int = makeCounter()
val counter2: () -> Int = makeCounter()

println(counter1())  // 1
println(counter1())  // 2
println(counter2())  // 1
println(counter1())  // 3
```

<!-- en: 3563a451d1 -->
## Fonctions d'ordre supérieur

Fonctions qui acceptent des lambdas en paramètre :

<!-- en: 6310b98a8f -->
### Fonction de filtrage

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def filter(items: List[String], predicate: (String) -> Boolean): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach item: String in items {
    if predicate(item) {
      result << item
    }
  }

  return result
}

val lines: List[String] = [
  "INFO: System started",
  "ERROR: Connection failed",
  "INFO: Processing data",
  "ERROR: Timeout"
]

val isError: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

val errors: List[String] = filter(lines, isError)
foreach error: String in errors {
  println(error)
}
// Output:
// ERROR: Connection failed
// ERROR: Timeout
```

<!-- en: f46926caa9 -->
### Fonction de transformation

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def map(items: List[String], transform: (String) -> String): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach item: String in items {
    result << transform(item)
  }

  return result
}

val words: List[String] = ["hello", "world", "onion"]
val toUpper: (String) -> String = (s: String) -> { return s.toUpperCase(); }

val upper: List[String] = map(words, toUpper)
foreach word: String in upper {
  println(word)
}
// Output:
// HELLO
// WORLD
// ONION
```

<!-- en: a80322774b -->
### Fonction de réduction

```onion
import { java.util.List; }

def reduce(items: List[Int], operation: (Int, Int) -> Int, initial: Int): Int {
  var accumulator: Int = initial

  foreach item: Int in items {
    accumulator = operation(accumulator, item)
  }

  return accumulator
}

val numbers: List[Int] = [1, 2, 3, 4, 5]
val sum: (Int, Int) -> Int = (acc: Int, n: Int) -> { return acc + n; }

val total: Int = reduce(numbers, sum, 0)
println(total)  // 15
```

<!-- en: f818a3ffba -->
## Exemples pratiques

<!-- en: 8231e5035b -->
### Filtrer des lignes

```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

def filterFile(filename: String, predicate: (String) -> Boolean): void {
  val reader: BufferedReader = new BufferedReader(
    new FileReader(filename)
  )

  var line: String? = null
  while (line = reader.readLine()) != null {
    if predicate(line) {
      println(line)
    }
  }

  reader.close()
}

// Filter lines starting with ERROR
val errorFilter: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

filterFile("logfile.txt", errorFilter)
```

<!-- en: 840ee27c53 -->
### Comparateur de tri personnalisé

```onion
import {
  java.util.ArrayList;
  java.util.Collections;
  java.util.Comparator;
}

class LambdaComparator conforms Comparator[Object] {
  val compareFunc: (Object, Object) -> Int

  public:
    def this(func: (Object, Object) -> Int) {
      this.compareFunc = func
    }

    def compare(a: Object, b: Object): Int = compareFunc(a, b)
}

val list: ArrayList[String] = new ArrayList[String]()
list << "banana"
list << "apple"
list << "cherry"

val alphabetical: (Object, Object) -> Int = (a: Object, b: Object) -> {
  val s1: String = (a as String)
  val s2: String = (b as String)
  return s1.compareTo(s2);
}

val comparator: LambdaComparator = new LambdaComparator(alphabetical)
Collections::sort(list, comparator)

foreach item: Object in list {
  println((item as String))
}
// Output:
// apple
// banana
// cherry
```

<!-- en: fa8e633f5d -->
### Gestionnaires d'événements

```onion
import {
  javax.swing.JButton;
  java.awt.event.ActionListener;
  java.awt.event.ActionEvent;
}

class LambdaActionListener conforms ActionListener {
  val handler: (ActionEvent) -> Int

  public:
    def this(h: (ActionEvent) -> Int) {
      this.handler = h
    }

    def actionPerformed(event: ActionEvent): void {
      handler(event)
    }
}

val button: JButton = new JButton("Click me")

val onClick: (ActionEvent) -> Int = (event: ActionEvent) -> {
  println("Button was clicked!")
  return 0
}

val listener: LambdaActionListener = new LambdaActionListener(onClick)
button.addActionListener(listener)
```

<!-- en: b570f1fa73 -->
## Bonnes pratiques pour les lambdas

<!-- en: 297e99483a -->
### Garder les lambdas courtes

```onion
// Good: Simple, focused lambda
val isEven: (Int) -> Boolean = (n: Int) -> { return n % 2 == 0; }

// Bad: Complex lambda (use named function instead)
val complex: (Int) -> Int = (n: Int) -> {
  val temp: Int = n * 2
  val result: Int = temp + 10
  if result > 100 {
    return result / 2;
  } else {
    return result * 3;
  }
}
```

<!-- en: b37fd52d7f -->
### Utiliser des noms de variables parlants

```onion
// Good
val filterErrors: (String) -> Boolean = (logLine: String) -> { return logLine.startsWith("ERROR"); }

// Bad
val f: (String) -> Boolean = (x: String) -> { return x.startsWith("ERROR"); }
```

<!-- en: fb012a786b -->
### Éviter les effets de bord quand c'est possible

```onion
// Good: Pure function
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

// Less ideal: Side effect
var count: Int = 0
val incrementCounter: () -> Int = () -> {
  count = count + 1  // Modifies external state
  return count
}
```

<!-- en: 8968c2b685 -->
## Étapes suivantes

- [Fonctions](functions.md) - Fonctions nommées et méthodes
- [Classes et objets](classes-and-objects.md) - Programmation orientée objet
- [Exemples](../examples/functional.md) - Exemples de programmation fonctionnelle
