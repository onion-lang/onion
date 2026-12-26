<!-- en: 1a8b405e5b -->
# Collezioni

Onion usa direttamente le classi di collezione di Java e vi aggiunge letterali, pipeline e l'iterazione sugli intervalli.

<!-- en: f7a0dbce65 -->
## Letterali di lista

```onion
val xs = [1, 2, 3]          // java.util.List (mutable ArrayList)
val empty = []
xs[0]                        // indexed read
xs[1] = 42                   // indexed write
xs[2] += 1                   // compound assignment
xs + [4, 5]                  // a new list; xs itself stays as it is
```

`+` accetta anche una lista di un sottotipo: una `List[Shape]` e una `List[Circle]` danno una `List[Shape]`. Una `List[Circle]` e una `List[Square]` danno una lista di ciò che entrambe sono, cioè di nuovo una `List[Shape]`.

Un letterale che mescola tipi dichiarati da te contiene ciò che hanno in comune: `[new Circle(1), new Square(2)]` è una `List[Shape]`. Quando in comune hanno solo `Object` o un tipo Java, come in `["a", 1]`, è una `List[Object]`.

Letterali affiancati condividono un solo tipo di elemento: `[["a", 1], ["b", null]]` è una `List[List[Object?]]`, quindi `xs[1].size` funziona. Una lista in una variabile conserva il proprio tipo.

Il tipo dichiarato amplia anche i numeri all'interno: `val xs: List[Double] = [1, 2.5]` contiene `1.0` e `2.5`, e `xs.add(3)` aggiunge `3.0`. Senza dichiarazione, `[1, 2.5]` è una `List[Object]`.

Dopo l'ultimo elemento può esserci una virgola. Su più righe, così ogni riga ha la stessa forma, e aggiungerne una modifica una riga sola. Vale anche per argomenti, parametri, componenti dei record, voci delle mappe e argomenti di tipo:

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
## Letterali di mappa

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
## Letterali vuoti

`[]` e `[:]` non hanno un proprio tipo di elemento, quindi il compilatore lo prende dal contesto: dichiarazioni `val`, valori restituiti, valori iniziali dei campi e **posizione di argomento**, dove è il tipo atteso del parametro a fornirlo:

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

Il tipo atteso arriva anche nei **rami e negli operandi**, quindi un letterale vuoto in un ramo di `if`/`else` o di `match`, in un ramo di `try`/`catch`, a destra di `?:` o nello `yield` di un blocco `do` deduce il tipo dei suoi elementi invece di fallire:

```onion
def pick(b: Boolean): List[Int] = if b { [] } else { [1] }   // [] is List[Int]
def orEmpty(o: List[Int]?): List[Int] = o ?: []              // [] is List[Int]
```

Anche un `fold` può partire da un letterale vuoto. È la lambda a dire che cosa contiene:

```onion
val doubled = [1, 2].fold([]) { acc, x -> acc + [x * 2] }                 // List[Int]
val sizes = ["a", "bc"].fold([:]) { acc, w -> acc + [w: w.length()] }    // Map[String, Int]
```

Una lambda che si limita a chiamare metodi su `acc`, come `acc.add(x)`, non lo dice: in quel caso dichiara il tipo.

<!-- en: 42714ca89b -->
## Pipeline

`java.util.List` e `java.lang.Iterable` sono estesi con metodi ausiliari (integrati, senza importazioni), così le trasformazioni si concatenano con lambda finali:

```onion
val lines = ["alpha beta", "gamma", "alpha delta"]

val lengths = lines
  .filter { s -> s.contains("alpha") }
  .map { s -> s.length() }       // [10, 11]
```

Anche i metodi per raggruppare a blocchi e a finestre si concatenano allo stesso modo:

```onion
val nums = [1, 2, 3, 4, 5, 6, 7]
nums.chunked(3)      // [[1,2,3], [4,5,6], [7]]  — fixed-size batches
nums.windowed(3)     // [[1,2,3], [2,3,4], ...]  — sliding windows
nums.slice(1, 4)     // [2, 3, 4]                — bounds-clamping sublist
```

<!-- en: 966d928610 -->
## È lì dentro?

`x in xs` è vero quando `xs` contiene `x`, e `x !in xs` quando non lo contiene:

```onion
val fruits = ["apple", "fig"]
val prices = ["apple": 120]

println("fig" in fruits)       // true
println("pear" !in fruits)     // true
println("apple" in prices)     // true: a map is asked for its keys
println(5 in 1..10)            // true
println('e' in "hello")        // true
```

Significa `xs.contains(x)`, quindi funziona anche con una tua classe, se ha un metodo `contains`.

<!-- en: f87f2d7117 -->
## Intervalli

`a..b` (fine compresa) e `a..<b` (fine esclusa) creano intervalli di interi percorribili:

```onion
foreach i: Int in 1..5 { println(i) }          // 1 2 3 4 5
foreach i: Int in 0..<xs.size() { use(xs[i]) }     // index iteration

val r = 2..4
r.size()        // 3
r.contains(3)   // true
```

Un intervallo usato come indice prende una parte di una `String`, di una `List` o di un array:

```onion
val s = "hello"
s[1..3]              // "ell"
s[0..<2]             // "he"
s[2..]               // "llo": to the end
s[..1]               // "he": from the start
[10, 20, 30][1..2]   // [20, 30], a new List
s.getBytes()[0..3]   // a new Byte[] of four
```

Una posizione fuori dai limiti lancia `IndexOutOfBoundsException`, come `s[9]`. Per limitarti invece ai bordi, usa `xs.slice(from, to)` o `Strings::substring(s, from, to)`.

<!-- en: 101ae5e1c7 -->
## Ordinamento

Passa una lambda dove è atteso un `Comparator`:

```onion
val xs = [3, 1, 2]
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 62785f6284 -->
## Percorrere una mappa

I nomi delle classi annidate si possono usare come tipi:

```onion
foreach (name, age) in ages {            // entry destructuring
  println(name + " is " + age)
}

foreach e: Map.Entry[String, Integer] in ages.entrySet() { // explicit entry form
  println(e.getKey() + " is " + e.getValue())
}
```
