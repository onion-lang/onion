<!-- en: 91544410c9 -->
# Structures de contrôle

Onion propose plusieurs structures de contrôle pour les conditions, les boucles et le filtrage par motif.

<!-- en: f00e805083 -->
## Instructions conditionnelles

<!-- en: 4fad95e061 -->
### Les structures de contrôle sont des expressions

Les structures de contrôle sont des expressions. Un bloc vaut sa dernière expression, et `return`/`throw`/`break`/`continue` ont le type vide (ils ne produisent jamais de valeur). Les boucles valent `void`.

```onion
val label: String = if age >= 18 { "Adult" } else { "Minor" }

val word: String = {
  val base = "a"
  base + "!"
}
```

<!-- en: 4f3f76b076 -->
### if-else

Exécution conditionnelle simple :

```onion
val age: Int = 18

if age >= 18 {
  println("Adult")
} else {
  println("Minor")
}
```

<!-- en: 6ebcea8014 -->
### if-else if-else

Plusieurs conditions :

```onion
val score: Int = 85

if score >= 90 {
  println("Grade: A")
} else if score >= 80 {
  println("Grade: B")
} else if score >= 70 {
  println("Grade: C")
} else if score >= 60 {
  println("Grade: D")
} else {
  println("Grade: F")
}
```

<!-- en: f8ea4708df -->
### Affectation dans une condition

Vous pouvez affecter et tester dans une même expression :

```onion
import {
  java.io.BufferedReader;
  java.io.InputStreamReader;
}

val reader: BufferedReader = new BufferedReader(
  new InputStreamReader(System::in)
)

var line: String? = null
while (line = reader.readLine()) != null {
  println("Read: " + line)
}
```

<!-- en: 98a40227ba -->
## Boucles

<!-- en: 5247c5dcb1 -->
### Boucle while

S'exécute tant que la condition est vraie :

```onion
var count: Int = 0
while count < 5 {
  println("Count: " + count)
  count = count + 1
}
```

Sortie :
```
Count: 0
Count: 1
Count: 2
Count: 3
Count: 4
```

<!-- en: 72fb5a5fe9 -->
### Boucle for

La boucle for classique, à la manière de C :

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println(i)
}
```

Syntaxe : `for init; condition; update { body }`

<!-- en: d4e41addba -->
### Boucle do-while

Exécute le corps au moins une fois, puis vérifie la condition. `continue` saute à la vérification, `break` quitte la boucle :

```onion
var i = 0
do {
  i = i + 1
} while i < 3
```

<!-- en: aa9b70dd48 -->
### Boucle foreach

Parcourt une liste, un tableau, les caractères d'une String ou tout objet doté d'un `iterator()` :

```onion
val fruits = ["apple", "banana", "cherry"]

foreach fruit: String in fruits {
  println("Fruit: " + fruit)
}
```

Avec des collections :

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"

foreach item: Object in list {
  println((item as String))
}
```

Les intervalles se parcourent sans créer de tableau (`a..b` inclut la fin, `a..<b` l'exclut), et les maps se décomposent en paires clé-valeur :

```onion
foreach i: Int in 0..<5 { println("" + i) }     // 0 1 2 3 4

val ages = ["alice": 30, "bob": 25]
foreach (name, age) in ages {
  println(name + " is " + age)
}
```

Les dates, les `Long` et les caractères ont aussi des intervalles, et `in` demande si une valeur se trouve dedans :

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 2026-01-31, 2026-02-01
foreach c in 'a'..'e' { print(c) }                       // abcde
println(0.5 in 0.0..<1.0)                                // true
```

Les autres éléments se décomposent aussi, s'il s'agit d'enregistrements, d'entrées, de listes ou de tableaux :

```onion
record Point(x: Int, y: Int, z: Int)
foreach (x, y, z) in [new Point(1, 2, 3)] { println(x + y + z) }   // 6
foreach (key, value) in ["a=1", "b=2"].map { s -> s.split("=") } { println(key) }
```

<!-- en: 7de67cf867 -->
## Filtrage par motif

<!-- en: 788164a69b -->
### match

Un filtrage par motif dans le style de switch, avec plusieurs valeurs par cas :

```onion
val day: Int = 3

day match {
  case 1 =>
    println("Monday")
  case 2 =>
    println("Tuesday")
  case 3 =>
    println("Wednesday")
  case 4 =>
    println("Thursday")
  case 5 =>
    println("Friday")
  case 6 | 7 =>
    println("Weekend")
  case _ =>
    println("Invalid day")
}
```

`match` peut aussi produire une valeur :

```onion
val grade: String = score match {
  case 90..100 =>
    "A"
  case 80..<90 =>
    "B"
  case _ =>
    "F"
}
```

<!-- en: 3c7bb213c3 -->
### Intervalles

`case 90..100 =>` accepte toutes les valeurs entre les bornes, toutes deux comprises. `80..<90` exclut la fin.

```onion
def kind(c: Char): String = c match {
  case 'a'..'z' | 'A'..'Z' => "letter"
  case '0'..'9' => "digit"
  case _ => "other"
}

def level(load: Double): String = load match {
  case 0.0..<0.5 => "low"
  case 0.5..<0.9 => "busy"
  case _ => "full"
}
```

- Les bornes se comparent comme avec `<=` et `<` ; une `String` ou une `LocalDate` convient donc aussi : `case start..end =>`.
- Un `null` n'est dans aucun intervalle.
- Les intervalles ne couvrent aucun type en entier : un `match` utilisé comme valeur a donc toujours besoin de `case _ =>`.

<!-- en: 9b7f23766e -->
### Des valeurs qui peuvent être null

`case null =>` prend le null d'un `T?`. Les autres cas doivent couvrir le reste, comme pour un `T` :

```onion
def label(n: Int?): String = n match {
  case null => "none"
  case 0 => "zero"
  case k => "#{k + 1}"      // k is an Int here, not an Int?
}

def show(p: Pair[Int, String]?): String = p match {
  case null => "none"
  case Pair(id, name) => "#{id}: #{name.trim()}"
}
```

Sans `case null =>` ni `case _ =>`, un `match` sur un `T?` est E0070.

<!-- en: 2ed8f76c66 -->
### Plusieurs valeurs par cas

Regroupez plusieurs valeurs dans un seul cas :

```onion
val num: Int = (Math::random() * 10) as Int

num match {
  case 0 | 1 | 2 | 3 =>
    println("Low")
  case 4 | 5 | 6 =>
    println("Medium")
  case 7 | 8 | 9 =>
    println("High")
  case _ =>
    println("Other")
}
```

<!-- en: 0189587d1d -->
### match avec des expressions

```onion
val score: Int = 85
var grade: String? = null

score match {
  case 90..100 =>
    grade = "A"
  case 80..<90 =>
    grade = "B"
  case 70..<80 =>
    grade = "C"
  case _ =>
    grade = "F"
}

println("Grade: " + grade)
```

<!-- en: d85e2e5ab3 -->
### Motifs de type, déstructuration et gardes

`match` porte aussi sur les types et sur la structure des enregistrements. Un motif de type introduit un nouveau nom qui possède, dans sa branche, le type plus précis :

```onion
o match {
  case s: String => println("string of length " + s.length())
  case i: Integer => println("int " + i)
  case _ => println("something else")
}
```

Les enregistrements se déstructurent selon la position (`_` ignore un composant), et `if` ajoute une garde à n'importe quel motif :

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape

val shape: Shape = new Circle(12)
shape match {
  case Circle(r) if r > 10 => println("big circle")
  case Circle(r) => println("circle " + r)
  case Rect(w, _) => println("rect of width " + w)
}
```

Les motifs s'imbriquent, y compris les motifs de type : le type d'un composant peut donc être précisé sur place, et le composant utilisé avec ce type :

```onion
sealed interface E {}
record Num(v: Int) conforms E
record Add(l: E, r: E) conforms E
record Wrap(x: Object)

e match {
  case Add(l, n: Num) => println("added " + n.v())  // n is a Num here
  case Add(l, r) => println("added something else")
  case n: Num => println("just " + n.v())
}

// Works for a component whose declared type is not a record, which a
// nested constructor pattern cannot express:
w match {
  case Wrap(s: String) => println(s.toUpperCase())
  case Wrap(o) => println("not a string")
}
```

Un composant peut aussi être une valeur, comparée avec `==` : un littéral, `null`, `Color::RED` ou une expression comme `limit + 1` :

```onion
sealed interface Expr {}
record Lit(n: Int) conforms Expr
record Bin(op: String, l: Expr, r: Expr) conforms Expr

def eval(e: Expr): Int = e match {
  case Lit(n) => n
  case Bin("+", l, r) => eval(l) + eval(r)
  case Bin("*", l, r) => eval(l) * eval(r)
  case Bin(op, _, _) => throw new Exception("unknown operator: " + op)
}
```

- Un tel cas ne couvre pas son enregistrement : sans le dernier `case`, ce `match` donne E0042.
- Plusieurs cas peuvent couvrir ensemble un enregistrement : `F(true, _)`, `F(false, true)` et `F(false, false)` se passent de `case _`.
- Un nom seul crée toujours une variable ; écrivez donc une constante avec sa classe : `Color::RED`.

Quand le type de la valeur est une interface `sealed`, le compilateur vérifie que tous les cas sont couverts (E0042) et énumère les sous-types manquants. Un `case _` est inutile dès que tous les cas sont traités.

<!-- en: 472410891e -->
### Filtrer sur des types Java imbriqués

Un motif de type peut nommer une classe Java imbriquée avec des points, comme dans du code Java : `Result.Ok`, `onion.Result.Ok`, `Map.Entry`. C'est ainsi que l'on distingue les cas des types somme de la bibliothèque standard : `onion.Result` (`Ok`/`Err`), `onion.Outcome` (`Ok`/`Bad`) et `onion.Option` (`Some`/`None`) :

```onion
def describe(r: Result[Int, String]): String = r match {
  case o: Result.Ok => "ok " + (o.value() + 1)    // o: Result.Ok[Int, String]
  case e: Result.Err => "failed: " + e.error()
}
```

La variable retrouve les arguments de type de la valeur filtrée, comme pour un `enum` d'Onion : `o.value()` est donc un `Int` et `e.error()` une `String`. Ces trois interfaces sont des interfaces Java `sealed`, et la vérification lit aussi la liste `permits` d'une classe Java : sans le `Result.Err` ci-dessus, le match donne E0042 ; avec les deux cas, `case _` est inutile. Il en va de même pour une hiérarchie scellée d'un jar à vous.

Une classe imbriquée peut aussi être importée par son nom à points, avec ou sans alias, puis utilisée par son nom simple :

```onion
import {
  onion.Result.Ok
  onion.Result.Err as Failed
}
```

Un nom à points se lit comme en Java : le plus long préfixe qui désigne une classe de premier niveau l'emporte, et le reste désigne des classes membres à l'intérieur. Ainsi, `a.b.C.D` est d'abord `D` dans la classe `a.b.C`, puis `C.D` dans la classe `a.b`. Un membre inconnu (`Result.Okk`) donne E0003, avec une suggestion tirée des membres de la classe englobante (`did you mean: Result.Ok`).

La déstructuration accepte tout enregistrement, y compris celui d'une bibliothèque compilée, écrit avec son nom à points : `case Result.Ok(v) => v`.

<!-- en: 93dbef94cc -->
### Motifs d'expression régulière

Un littéral d'expression régulière est un motif à part entière : `case re"..." (g1, g2)` compare une `String` à une expression régulière **ancrée** (la chaîne entière doit correspondre) et associe ses groupes de capture à des variables locales `String`. Les gardes peuvent utiliser ces groupes :

```onion
request match {
  case re"GET (\S+) HTTP/(\S+)" (path, ver) => handleGet(path, ver)
  case re"POST (\S+)" (path) => handlePost(path)
  case re"(\d+)-(\d+)" (lo, hi) if Integer::parseInt(lo) < 20 => low(lo, hi)
  case re"PING" => pong()   // exact-match test
  case _ => bad()
}
```

Comme le motif est un littéral, il est validé à la compilation : une expression régulière mal formée donne E0059, et un nombre de groupes différent du nombre de variables donne E0060. Le contenu est du texte brut : `\d` n'a pas besoin de double échappement.

<!-- en: 2a48c18871 -->
## Notation do (composition monadique)

La notation do offre une syntaxe claire pour enchaîner des opérations sur des types monadiques comme `Option`, `Result` et `Future`. Elle se traduit en appels à `flatMap`/`map`.

<!-- en: 64e9a022f0 -->
### Syntaxe de base

```onion
do[MonadType] {
  x <- expr1   // Bind: extract value from monad
  y <- expr2   // Chain multiple bindings
  yield result   // Return: wrap result in monad
}
```

<!-- en: ee371df477 -->
### Avec Option

Enchaînez des opérations qui peuvent échouer :

```onion
def findUser(id: Int): Option[User] { /* ... */ }
def getEmail(user: User): Option[String] { /* ... */ }

val email: Option[String] = do[Option] {
  user <- findUser(42)
  email <- getEmail(user)
  yield email
}

// Equivalent to:
// findUser(42).flatMap((user) -> getEmail(user).map((email) -> email))
```

<!-- en: 4a4c792ba2 -->
### Avec Result

Traitez les erreurs avec élégance :

```onion
def parseNumber(s: String): Result[Int, String] { /* ... */ }
def divide(a: Int, b: Int): Result[Int, String] { /* ... */ }

val result: Result[Int, String] = do[Result] {
  x <- parseNumber("10")
  y <- parseNumber("2")
  z <- divide(x, y)
  yield z
}
```

<!-- en: 247211eded -->
### Avec Future

Composez des opérations asynchrones :

```onion
def fetchUser(id: Int): Future[User] { /* ... */ }
def fetchPosts(user: User): Future[List[String]] { /* ... */ }

val posts: Future[List[String]] = do[Future] {
  user <- fetchUser(42)
  posts <- fetchPosts(user)
  yield posts
}
```

<!-- en: d55f381280 -->
### Avec List (compréhensions)

`do[List]` parcourt toutes les combinaisons de ses variables ; c'est une compréhension de liste :

```onion
val pairs = do[List] {
  x <- [1, 2]
  y <- ["a", "b"]
  yield x + y
}
// [1a, 1b, 2a, 2b]
```

<!-- en: f6d7b5825a -->
### Valeurs intermédiaires et effets de bord

Un bloc do ne contient que des liaisons `x <- expr` et un `yield` final. Il n'admet ni `val`/`var` ni instruction isolée.

- Pour nommer une valeur intermédiaire, liez-la : `doubled <- Option::some(x * 2)`.
- Dans `do[Result]`, `y <- Result::ok(e)` (ou `Result::successful(e)`) équivaut à `val y = e` ; le type d'erreur du bloc vient alors de ses autres liaisons. Cela ne vaut que pour `onion.Result`, pas pour une classe à vous nommée `Result`.
- Pour exécuter un effet de bord, placez-le dans le bloc `yield`, avant le résultat.

```onion
def parseNumber(s: String): Option[Int] = Option::some(JInteger::parseInt(s))
def validateRange(n: Int): Option[Int] = if n < 100 { Option::some(n) } else { Option::none() }

val result: Option[Int] = do[Option] {
  x <- parseNumber("21")
  doubled <- Option::some(x * 2)   // an intermediate value
  y <- validateRange(doubled)
  yield {
    println("Valid: " + y)         // a side effect
    y
  }
}
println(result.get())
```

Sortie :
```
Valid: 42
42
```

<!-- en: a22c073db5 -->
### Arrêt à la première erreur

Si une étape échoue, tout le bloc do s'arrête là :

```onion
val result: Option[Int] = do[Option] {
  x <- Option::some(10)    // Success
  y <- Option::none()      // Fails here - short circuits
  z <- Option::some(30)    // Never executed
  yield x + y + z
}
// result is Option::none()
```

<!-- en: 589f10c26d -->
## break et continue

<!-- en: 27e7f3b3b4 -->
### L'instruction break

Quitte une boucle avant la fin :

```onion
var i: Int = 0
while true {
  if i >= 5 {
    break
  }
  println(i)
  i = i + 1
}
```

<!-- en: 80fb453194 -->
### L'instruction continue

Passe à l'itération suivante :

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  if i % 2 == 0 {
    continue  // Skip even numbers
  }
  println(i)  // Print odd numbers only
}
```

Sortie : `1 3 5 7 9`

<!-- en: 1837eea4d8 -->
### break et continue avec étiquette

Une boucle peut porter une étiquette (`name: while ...`, `name: for ...`, `name: foreach ...` ou `name: do { ... } while ...`), et `break name` / `continue name` (l'étiquette doit être sur la même ligne que `break`/`continue`) vise cette boucle englobante plutôt que la plus proche. C'est le seul moyen de quitter ou de poursuivre une boucle externe depuis une boucle imbriquée. Une étiquette qui n'appartient à aucune boucle englobante donne `[E0058]`.

`break name` quitte complètement la boucle étiquetée :

```onion
outer: for var i: Int = 0; i < 3; i = i + 1 {
  for var j: Int = 0; j < 3; j = j + 1 {
    if i == 1 && j == 1 {
      break outer
    }
    println(i + "," + j)
  }
}
```

Sortie :
```
0,0
0,1
0,2
1,0
```

`continue name` saute le reste des deux corps et passe directement à l'itération suivante de la boucle étiquetée :

```onion
outer: for var i: Int = 0; i < 3; i = i + 1 {
  for var j: Int = 0; j < 3; j = j + 1 {
    if j == 1 {
      continue outer
    }
    println(i + "," + j)
  }
}
```

Sortie :
```
0,0
1,0
2,0
```

Un `break`/`continue` avec étiquette sort aussi correctement des blocs `synchronized` et `try` (try-with-resources compris) situés entre lui et la boucle étiquetée : les moniteurs sont libérés et les ressources fermées, exactement comme lors d'une sortie normale.

<!-- en: f1798268cb -->
## Gestion des exceptions

<!-- en: db5b2636c7 -->
### try-catch

Gérez les exceptions avec des blocs try-catch :

```onion
import { java.lang.NumberFormatException; }

val input: String = "not a number"

try {
  val number: Int = JInteger::parseInt(input)
  println("Parsed: " + number)
} catch e: NumberFormatException {
  println("Invalid number: " + e.getMessage())
}
```

<!-- en: 26deef558d -->
### Plusieurs blocs catch

```onion
import {
  java.io.FileReader;
  java.io.FileNotFoundException;
  java.io.IOException;
}

try {
  val reader: FileReader = new FileReader("file.txt")
  // Use reader...
} catch e: FileNotFoundException {
  println("File not found: " + e.getMessage())
} catch e: IOException {
  println("IO error: " + e.getMessage())
}
```

<!-- en: 60df600088 -->
### Capture multiple

Un seul bloc pour plusieurs types d'exception :

```onion
try {
  risky()
} catch e: IllegalArgumentException | IllegalStateException {
  println("bad state or argument: " + e.getMessage())
} catch e: Exception {
  println("anything else")
}
```

<!-- en: 82485388b8 -->
### try-with-resources

Les ressources déclarées entre parenthèses après `try` sont fermées automatiquement à la sortie du bloc, normale ou par exception. Plusieurs ressources se ferment dans l'ordre inverse de leur déclaration ; `catch`/`finally` se combinent comme d'habitude :

```onion
import { java.io.* }

try (val reader = new BufferedReader(new FileReader("file.txt"))) {
  println(reader.readLine())
} catch e: IOException {
  println("IO error: " + e.getMessage())
}

try (val a = openA(); val b = openB()) {
  // b closes first, then a
}
```

Le type de la ressource doit avoir une méthode `close(): void` (les `AutoCloseable` / `Closeable` de Java fonctionnent directement).

<!-- en: d81e833c93 -->
### Accéder aux informations de l'exception

```onion
try {
  val result: Int = 10 / 0
} catch e: ArithmeticException {
  println("Error: " + e.getMessage())
  println("Type: " + e.getClass().getName())
}
```

<!-- en: aae7097a88 -->
## Bonnes pratiques

<!-- en: 9d3767a844 -->
### Retour anticipé

Utilisez les retours anticipés pour réduire l'imbrication :

```onion
def processData(data: String): Int {
  if data == null {
    return 0
  }

  if data.length() == 0 {
    return 0
  }

  // Process data...
  return data.length()
}
```

<!-- en: 26721a7557 -->
### Clauses de garde

Vérifiez les préconditions au plus tôt :

```onion
def divide(a: Int, b: Int): Int {
  if b == 0 {
    println("Error: Division by zero")
    return 0
  }

  return a / b
}
```

<!-- en: ebc8d9eadc -->
### Éviter l'imbrication profonde

Préférez un code plat à des conditions très imbriquées :

```onion
// Bad: Deep nesting
if condition1 {
  if condition2 {
    if condition3 {
      // Code here
    }
  }
}

// Good: Early returns or guard clauses
if !condition1 { return }
if !condition2 { return }
if !condition3 { return }
// Code here
```

<!-- en: cd577e93da -->
## Étapes suivantes

- [Fonctions](functions.md) - Définition de fonctions et lambdas
- [Classes et objets](classes-and-objects.md) - La programmation objet en Onion
- [Exemples](../examples/basic.md) - Les structures de contrôle en action
