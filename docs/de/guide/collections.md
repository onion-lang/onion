<!-- en: 1a8b405e5b -->
# Collections

Onion verwendet die Collection-Klassen von Java direkt und ergänzt sie um Literale, verkettbare Operationen und das Durchlaufen von Bereichen.

<!-- en: f7a0dbce65 -->
## Listenliterale

```onion
val xs = [1, 2, 3]          // java.util.List (mutable ArrayList)
val empty = []
xs[0]                        // indexed read
xs[1] = 42                   // indexed write
xs[2] += 1                   // compound assignment
xs + [4, 5]                  // a new list; xs itself stays as it is
```

`+` nimmt auch eine Liste eines Untertyps an: Eine `List[Shape]` und eine `List[Circle]` ergeben eine `List[Shape]`. Eine `List[Circle]` und eine `List[Square]` ergeben eine Liste ihres gemeinsamen Typs, wieder eine `List[Shape]`.

Ein Literal, das von Ihnen deklarierte Typen mischt, enthält deren gemeinsamen Typ: `[new Circle(1), new Square(2)]` ist eine `List[Shape]`. Haben sie nur `Object` oder einen Java-Typ gemeinsam, wie in `["a", 1]`, ist es eine `List[Object]`.

Nebeneinander geschriebene Literale teilen sich einen Elementtyp: `[["a", 1], ["b", null]]` ist eine `List[List[Object?]]`, daher funktioniert `xs[1].size`. Eine Liste in einer Variablen behält ihren eigenen Typ.

Ein angegebener Typ erweitert auch die Zahlen darin: `val xs: List[Double] = [1, 2.5]` enthält `1.0` und `2.5`, und `xs.add(3)` fügt `3.0` hinzu. Ohne die Angabe ist `[1, 2.5]` eine `List[Object]`.

Nach dem letzten Element darf ein Komma stehen. Über mehrere Zeilen hat dann jede Zeile dieselbe Form, und eine weitere ändert nur eine Zeile. Auch Argumente, Parameter, Record-Komponenten, Map-Einträge und Typargumente erlauben es:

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
## Map-Literale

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
## Leere Literale

`[]` und `[:]` haben keine eigenen Elementtypen, daher übernimmt der Compiler den Typ aus dem Zusammenhang: aus `val`-Deklarationen, Rückgaben, Feldinitialisierern und der **Argumentposition**, wo der erwartete Parametertyp die Elementtypen liefert:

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

Der erwartete Typ reicht auch in **Zweige und Operanden** hinein. Ein leeres Literal in einem Zweig von `if`/`else` oder `match`, in einem Zweig von `try`/`catch`, rechts von `?:` oder im `yield` eines `do`-Blocks bekommt so seinen Elementtyp, statt einen Fehler auszulösen:

```onion
def pick(b: Boolean): List[Int] = if b { [] } else { [1] }   // [] is List[Int]
def orEmpty(o: List[Int]?): List[Int] = o ?: []              // [] is List[Int]
```

Auch ein `fold` darf mit einem leeren Literal beginnen. Das Lambda sagt, was es enthält:

```onion
val doubled = [1, 2].fold([]) { acc, x -> acc + [x * 2] }                 // List[Int]
val sizes = ["a", "bc"].fold([:]) { acc, w -> acc + [w: w.length()] }    // Map[String, Int]
```

Ein Lambda, das nur Methoden von `acc` aufruft, etwa `acc.add(x)`, sagt es nicht: Geben Sie dann den Typ an.

<!-- en: 42714ca89b -->
## Verkettbare Operationen

`java.util.List` und `java.lang.Iterable` sind um Hilfsmethoden erweitert (eingebaut, ohne Import), sodass sich Umwandlungen mit nachgestellten Lambdas verketten lassen:

```onion
val lines = ["alpha beta", "gamma", "alpha delta"]

val lengths = lines
  .filter { s -> s.contains("alpha") }
  .map { s -> s.length() }       // [10, 11]
```

Hilfsmethoden für Blöcke und gleitende Fenster lassen sich ebenso verketten:

```onion
val nums = [1, 2, 3, 4, 5, 6, 7]
nums.chunked(3)      // [[1,2,3], [4,5,6], [7]]  — fixed-size batches
nums.windowed(3)     // [[1,2,3], [2,3,4], ...]  — sliding windows
nums.slice(1, 4)     // [2, 3, 4]                — bounds-clamping sublist
```

<!-- en: 966d928610 -->
## Ist es enthalten?

`x in xs` ist wahr, wenn `xs` den Wert `x` enthält, und `x !in xs`, wenn nicht:

```onion
val fruits = ["apple", "fig"]
val prices = ["apple": 120]

println("fig" in fruits)       // true
println("pear" !in fruits)     // true
println("apple" in prices)     // true: a map is asked for its keys
println(5 in 1..10)            // true
println('e' in "hello")        // true
```

Es bedeutet `xs.contains(x)` und funktioniert daher auch mit Ihrer eigenen Klasse, sobald sie eine Methode `contains` hat.

<!-- en: f87f2d7117 -->
## Bereiche

`a..b` (mit Ende) und `a..<b` (ohne Ende) erzeugen ganzzahlige Bereiche, die sich durchlaufen lassen:

```onion
foreach i: Int in 1..5 { println(i) }          // 1 2 3 4 5
foreach i: Int in 0..<xs.size() { use(xs[i]) }     // index iteration

val r = 2..4
r.size()        // 3
r.contains(3)   // true
```

Ein Bereich als Index liefert einen Teil eines `String`, einer `List` oder eines Arrays:

```onion
val s = "hello"
s[1..3]              // "ell"
s[0..<2]             // "he"
s[2..]               // "llo": to the end
s[..1]               // "he": from the start
[10, 20, 30][1..2]   // [20, 30], a new List
s.getBytes()[0..3]   // a new Byte[] of four
```

Eine Position außerhalb wirft wie `s[9]` eine `IndexOutOfBoundsException`. Soll stattdessen an den Grenzen abgeschnitten werden, verwenden Sie `xs.slice(from, to)` oder `Strings::substring(s, from, to)`.

<!-- en: 101ae5e1c7 -->
## Sortieren

Übergeben Sie ein Lambda, wo ein `Comparator` erwartet wird:

```onion
val xs = [3, 1, 2]
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 62785f6284 -->
## Maps durchlaufen

Namen verschachtelter Klassen lassen sich als Typen verwenden:

```onion
foreach (name, age) in ages {            // entry destructuring
  println(name + " is " + age)
}

foreach e: Map.Entry[String, Integer] in ages.entrySet() { // explicit entry form
  println(e.getKey() + " is " + e.getValue())
}
```
