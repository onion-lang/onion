<!-- en: 1a8b405e5b -->
# Collections

Onion utilise directement les classes de collections de Java et y ajoute des littéraux, des opérations à enchaîner et le parcours d'intervalles.

<!-- en: f7a0dbce65 -->
## Littéraux de liste

```onion
val xs = [1, 2, 3]          // java.util.List (mutable ArrayList)
val empty = []
xs[0]                        // indexed read
xs[1] = 42                   // indexed write
xs[2] += 1                   // compound assignment
xs + [4, 5]                  // a new list; xs itself stays as it is
```

`+` accepte aussi une liste d'un sous-type : une `List[Shape]` et une `List[Circle]` donnent une `List[Shape]`. Une `List[Circle]` et une `List[Square]` donnent une liste de leur type commun, là encore une `List[Shape]`.

Un littéral qui mélange des types que vous avez déclarés contient ce qu'ils partagent : `[new Circle(1), new Square(2)]` est une `List[Shape]`. S'ils ne partagent que `Object` ou un type Java, comme dans `["a", 1]`, c'est une `List[Object]`.

Des littéraux placés côte à côte partagent un même type d'élément : `[["a", 1], ["b", null]]` est une `List[List[Object?]]`, et `xs[1].size` fonctionne donc. Une liste contenue dans une variable garde son propre type.

Un type déclaré élargit aussi les nombres contenus : `val xs: List[Double] = [1, 2.5]` contient `1.0` et `2.5`, et `xs.add(3)` ajoute `3.0`. Sans la déclaration, `[1, 2.5]` est une `List[Object]`.

Une virgule peut suivre le dernier élément. Sur plusieurs lignes, chacune a alors la même forme, et en ajouter une ne modifie qu'une ligne. Les arguments, les paramètres, les composants d'enregistrement, les entrées de map et les arguments de type l'acceptent aussi :

```onion
record Server(
  host: String,
  port: Int = 80,
)

val servers = [
  new Server("a"),
  new Server("b", port = 8080),
]
println(servers.size)   // 2
```

<!-- en: 757361882a -->
## Littéraux de map

```onion
val ages = ["alice": 12, "bob": 34]   // insertion-ordered LinkedHashMap
val none = [:]                        // empty map
ages.get("alice")                     // 12
ages["alice"]                         // 12  — index read (same as get)
ages["carol"] = 9                     // index assignment (compiles to put)
ages["alice"] += 1                    // compound assignment through the index
foreach k: String in ages.keySet() { println(k) }
```

<!-- en: 6749903d0c -->
## Littéraux vides

`[]` et `[:]` n'ont pas de type d'élément propre : le compilateur prend donc le type dans le contexte, c'est-à-dire les déclarations `val`, les retours, les initialiseurs de champs et la **position d'argument**, où le type attendu du paramètre fournit les types des éléments :

```onion
import {
  java.util.List
  java.util.Map
}

def size(xs: List[String]): Int = xs.size()
def count(m: Map[String, Integer]): Int = m.size()

size([])      // 0  - [] takes the List[String] parameter type
count([:])    // 0  - [:] takes the Map[String, Integer] parameter type
```

Le type attendu atteint aussi les **branches et les opérandes** : un littéral vide dans une branche de `if`/`else` ou de `match`, dans une branche de `try`/`catch`, à droite de `?:` ou dans le `yield` d'un bloc `do` voit son type d'élément déduit, au lieu d'échouer :

```onion
def pick(b: Boolean): List[Int] = if b { [] } else { [1] }   // [] is List[Int]
def orEmpty(o: List[Int]?): List[Int] = o ?: []              // [] is List[Int]
```

Un `fold` peut aussi partir d'un littéral vide. La lambda dit ce qu'il contient :

```onion
val doubled = [1, 2].fold([]) { acc, x -> acc + [x * 2] }                 // List[Int]
val sizes = ["a", "bc"].fold([:]) { acc, w -> acc + [w: w.length()] }    // Map[String, Int]
```

Une lambda qui ne fait qu'appeler des méthodes de `acc`, comme `acc.add(x)`, ne le dit pas : déclarez alors le type.

<!-- en: 42714ca89b -->
## Opérations à enchaîner

`java.util.List` et `java.lang.Iterable` sont étendus par des méthodes utilitaires (intégrées, sans importation) ; les transformations s'enchaînent donc avec des lambdas finales :

```onion
val lines = ["alpha beta", "gamma", "alpha delta"]

val lengths = lines
  .filter { s -> s.contains("alpha") }
  .map { s -> s.length() }       // [10, 11]
```

Les méthodes de découpage en lots et en fenêtres s'enchaînent de la même façon :

```onion
val nums = [1, 2, 3, 4, 5, 6, 7]
nums.chunked(3)      // [[1,2,3], [4,5,6], [7]]  — fixed-size batches
nums.windowed(3)     // [[1,2,3], [2,3,4], ...]  — sliding windows
nums.slice(1, 4)     // [2, 3, 4]                — bounds-clamping sublist
```

<!-- en: 966d928610 -->
## Est-ce dedans ?

`x in xs` est vrai quand `xs` contient `x`, et `x !in xs` quand il ne le contient pas :

```onion
val fruits = ["apple", "fig"]
val prices = ["apple": 120]

println("fig" in fruits)       // true
println("pear" !in fruits)     // true
println("apple" in prices)     // true: a map is asked for its keys
println(5 in 1..10)            // true
println('e' in "hello")        // true
```

Cela signifie `xs.contains(x)`, et fonctionne donc aussi sur votre propre classe dès qu'elle a une méthode `contains`.

<!-- en: f87f2d7117 -->
## Intervalles

`a..b` (fin comprise) et `a..<b` (fin exclue) créent des intervalles d'entiers que l'on peut parcourir :

```onion
foreach i: Int in 1..5 { println(i) }          // 1 2 3 4 5
foreach i: Int in 0..<xs.size() { use(xs[i]) }     // index iteration

val r = 2..4
r.size()        // 3
r.contains(3)   // true
```

Un intervalle comme indice prend une partie d'une `String`, d'une `List` ou d'un tableau :

```onion
val s = "hello"
s[1..3]              // "ell"
s[0..<2]             // "he"
s[2..]               // "llo": to the end
s[..1]               // "he": from the start
[10, 20, 30][1..2]   // [20, 30], a new List
s.getBytes()[0..3]   // a new Byte[] of four
```

Une position hors limites lève `IndexOutOfBoundsException`, comme `s[9]`. Pour s'arrêter aux limites, utilisez `xs.slice(from, to)` ou `Strings::substring(s, from, to)`.

<!-- en: 101ae5e1c7 -->
## Tri

Passez une lambda là où un `Comparator` est attendu :

```onion
val xs = [3, 1, 2]
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 62785f6284 -->
## Parcourir une map

Les noms de classes imbriquées s'utilisent comme types :

```onion
foreach (name, age) in ages {            // entry destructuring
  println(name + " is " + age)
}

foreach e: Map.Entry[String, Integer] in ages.entrySet() { // explicit entry form
  println(e.getKey() + " is " + e.getValue())
}
```
