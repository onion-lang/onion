<!-- en: e8ec7d6bd8 -->
# Espressioni lambda

Le espressioni lambda sono un modo conciso di creare funzioni anonime in Onion.

<!-- en: db4ac7975e -->
## Sintassi delle lambda

Una lambda si scrive `(parameters) -> body`, dove il corpo è un'espressione o un blocco:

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
### Lambda finali

Quando una lambda è l'ultimo argomento di una chiamata, può seguirla come blocco tra graffe. I parametri vanno prima di `->` dentro le graffe, e una lambda senza parametri non ha bisogno della freccia: l'ultima espressione del blocco è il suo valore. Funziona con chiamate di istanza, statiche e senza qualificatore, con o senza un elenco di argomenti in mezzo:

```onion
list.map { x -> x * 2 }
list.fold(0) { acc, x -> acc + x }
val f: Future[Int] = Future::async { compute() }
val g: Future[Int] = Future::async { -> compute() }   // same, with an explicit arrow
Timing::measure("step") { expensiveOperation() }
```

I parametri con un valore predefinito si possono omettere prima della lambda, e gli argomenti che la precedono possono avere un nome:

```onion
def retry(times: Int, wait: Int = 100, body: () -> Int): Int = body()

retry(3) { 5 }               // retry(3, body = () -> 5)
retry(times = 3) { 5 }
```

Ha la precedenza un overload che accetta gli argomenti nell'ordine in cui sono scritti.

Un parametro che è un record, una `Map.Entry`, una lista o un array si può scomporre sul posto. Le parentesi indicano le parti, e `_` ne ignora una:

```onion
val prices = ["tea", "milk"].zip([300, 200])
println(prices.map { (name, yen) -> "#{name}: #{yen}" })       // [tea: 300, milk: 200]
println(prices.fold(0) { total, (_, yen) -> total + yen })     // 500
```

- `{ (a, b) -> ... }` prende **un** valore di due parti. `{ a, b -> ... }` prende **due** valori, come li danno i metodi propri di una mappa: `ages.filter { name, age -> age > 20 }`.
- Usare uno dove serve l'altro è E0101, con un suggerimento che mostra la forma giusta.

In posizione di condizione (la condizione di `if`, `while` e `do ... while`, la collezione di `foreach ... in`, il valore di `match`, l'intestazione di `for`), una `{` da sola è il blocco di istruzioni, quindi `if flag { ... }` e `foreach x in xs { ... }` significano ciò che hanno sempre significato. Lì solo la forma con la freccia è una lambda; per passare in una condizione una lambda senza freccia, metti la chiamata tra parentesi:

```onion
if xs.any { x -> x > 0 } { println("positive") }   // arrow form: a lambda
if (once { 1 }) == 1 { println("one") }             // parenthesized: a lambda
if ready { println("go") }                          // block of the if
```

In un elenco di argomenti, o in qualsiasi altro punto in cui serve un valore, una lambda tra graffe ha bisogno della freccia. `{ -> body }` è lì una lambda senza parametri, quindi una chiamata che riceve due lambda può usare le graffe per entrambe. Senza freccia, `{ "c" }` è un blocco che vale `"c"`, non una lambda:

```onion
opt.fold({ -> "none" }, { s -> s.toUpperCase() })
val h: () -> Int = { -> 7 }
twice({ "c" })     // E0005: the argument is the String "c"
```

<!-- en: 3046f6048b -->
## Inferenza dei tipi

Quando il tipo di funzione atteso è noto, i tipi dei parametri si possono omettere:

```onion
val add: (Int, Int) -> Int = (x, y) -> { return x + y; }
```

Se la lambda non ha un tipo di funzione esplicito, il tipo di ritorno si deduce dal corpo:

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

Quando non c'è un tipo di funzione atteso, i tipi dei parametri vanno scritti.

Una lambda prende i tipi dei parametri anche dagli altri argomenti, ovunque si trovino:

```onion
def check[T](test: T -> Boolean, make: () -> T): Boolean = test.call(make.call())
def chain[T, U](x: T, f: T -> U, g: U -> Boolean): Boolean = g.call(f.call(x))

check((n) -> n > 2) { 3 }                  // `make` gives an Int, so `n` is an Int
chain(3, (x) -> "n" + x) { s -> s.length() == 2 }   // `f` gives a String, so `s` is a String
```

Gli argomenti vengono comunque eseguiti nell'ordine in cui sono scritti.

<!-- en: 9386a1368a -->
## Chiamare le lambda

I valori funzione si chiamano direttamente con la sintassi delle chiamate:

```onion
val double = (x: Int) -> x * 2
println(double(21))   // 42
```

Sotto sotto, un valore funzione è un oggetto che implementa `onion.Function0` .. `onion.Function10`, il cui unico metodo è `call`; `double(21)` diventa `double.call(21)`. Il codice Java lo chiama con quel nome.

Qualsiasi valore che è una funzione si chiama allo stesso modo, con la `(` sulla stessa riga:

```onion
def adder(n: Int): Int -> Int = x -> x + n
val steps: List[Int -> Int] = [adder(1), adder(10)]

println(adder(1)(2))             // 3
println(steps[1](5))             // 15
println(((x: Int) -> x * x)(7))  // 49
```

Lo stesso vale per un campo che contiene una funzione. Un metodo o un metodo di estensione con quel nome ha la precedenza:

```onion
class Rule(val check: Int -> Boolean) { }

val even = new Rule(n -> n % 2 == 0)
println(even.check(4))           // true
```

<!-- en: dce76680e1 -->
## Tipi funzione

Il tipo di una lambda si può scrivere con la freccia: `(A, B) -> R`. Con un solo parametro le parentesi sono facoltative (`A -> R`):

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

Un tipo funzione si può mettere tra parentesi. `(Int -> Int)` è `Int -> Int`, e dopo `as` si legge meglio:

```onion
val stored: Object = (x: Int) -> x * 2
val twice = stored as (Int -> Int)
println(twice(21))   // 42
```

<!-- en: bd66163707 -->
### Funzioni che non restituiscono nulla

Per le lambda che servono solo per i loro effetti, il tipo di ritorno si può scrivere `void` o `Unit`. In esecuzione diventano `Object`, quindi il corpo della lambda restituisce `null`:

```onion
def repeat(n: Int, block: () -> Unit): void {
  for var i: Int = 0; i < n; i = i + 1 {
    block()
  }
}

repeat(3, () -> { println("tick") })
```

Nessuno usa il valore di una lambda del genere, quindi i rami di un `try`, `if` o `match` finale non hanno bisogno di un tipo comune. Vale anche per un'interfaccia Java il cui metodo restituisce `void`:

```onion
repeat(1) { try { Integer::parseInt("x") } catch e: Exception { println("not a number") } }
```

Dove il risultato viene usato, ogni ramo deve comunque dare un valore (`E0000`).

<!-- en: c9a26fadc8 -->
## Passare una funzione o un metodo

Dove è attesa una funzione, basta il suo nome:

```onion
def twice(n: Int): Int = n * 2

println([1, 2].map(twice))        // [2, 4]
val f: Int -> Int = twice
[1, 2].forEach(println)
```

Il nome può essere una funzione di questo file, di un altro file o di una libreria importata, un metodo della classe in cui ti trovi, o un metodo statico importato. Una variabile con lo stesso nome ha la precedenza.

Per il metodo di un'altra classe, scrivi `Type::method`:

```onion
val nums = ["1", "2"].map(Json::parse)       // s -> Json::parse(s)
val names = [" a ", "b "].map(String::trim)  // (s: String) -> s.trim()
["x", "y"].forEach(IO::println)
val larger: (Int, Int) -> Int = Math::max
```

- Un metodo statico riceve gli argomenti della funzione. Un metodo di istanza riceve per primo il ricevente.
- Se esistono entrambi con lo stesso nome, si sceglie il metodo statico.
- Come argomento di una chiamata si usa l'overload con meno parametri. Per un altro, scrivi una lambda.
- Un campo statico, o una funzione che restituisce un valore senza argomenti, resta quel valore.
- `val f = String::trim` è E0004 e `val f = twice` è E0002, perché nulla dice quale tipo di funzione si intende.

<!-- en: 8a805bdc18 -->
## Interfacce funzionali di Java (conversione SAM)

Le lambda si convertono in qualsiasi interfaccia Java con un solo metodo astratto:

```onion
val r: Runnable = () -> println("ran")
new Thread(r).start()

val cmp: Comparator[Integer] = (a, b) -> (b as Int) - (a as Int)
Collections::sort(xs, cmp)

// Argument position works too
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 7d154db864 -->
### Argomenti di tipo primitivi

Onion impacchetta gli argomenti di tipo primitivi a livello dell'interfaccia generica, quindi `Comparator[Int]` è rappresentato internamente come `Comparator[Integer]`. Puoi comunque scrivere i parametri della lambda con i tipi primitivi:

```onion
import { java.util.Comparator }

val cmp: Comparator[Int] = (a: Int, b: Int) -> a - b
Collections::sort(xs, cmp)

// The same lambda can be written directly at argument position.
Collections::sort(xs, (a: Int, b: Int) -> a - b)
```

Il compilatore fa corrispondere i tipi primitivi dei parametri alla firma impacchettata dell'interfaccia e genera da solo il metodo ponte necessario. Funziona anche con i tipi di ritorno primitivi:

```onion
import { java.util.function.Supplier }

val s: Supplier[Int] = () -> 42
```

<!-- en: c2cb8346fe -->
## Closure

Le lambda possono catturare le variabili dell'ambito che le contiene:

<!-- en: c509e36649 -->
### Closure semplice

```onion
val multiplier: Int = 10
val multiply: (Int) -> Int = (x: Int) -> { return x * multiplier; }

println(multiply(5))  // 50
```

<!-- en: 4b554d65fb -->
### Closure che modificano

Le closure possono modificare le variabili catturate:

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
### Fabbrica di contatori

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
## Funzioni di ordine superiore

Funzioni che accettano lambda come parametri:

<!-- en: 6310b98a8f -->
### Funzione filter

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
### Funzione map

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
### Funzione reduce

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
## Esempi pratici

<!-- en: 8231e5035b -->
### Filtrare righe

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
### Comparatore di ordinamento personalizzato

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
### Gestori di eventi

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
## Buone pratiche per le lambda

<!-- en: 297e99483a -->
### Mantieni brevi le lambda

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
### Usa nomi di variabili descrittivi

```onion
// Good
val filterErrors: (String) -> Boolean = (logLine: String) -> { return logLine.startsWith("ERROR"); }

// Bad
val f: (String) -> Boolean = (x: String) -> { return x.startsWith("ERROR"); }
```

<!-- en: fb012a786b -->
### Evita gli effetti collaterali quando puoi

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
## Passi successivi

- [Funzioni](functions.md) - Funzioni con nome e metodi
- [Classi e oggetti](classes-and-objects.md) - Programmazione orientata agli oggetti
- [Esempi](../examples/functional.md) - Esempi di programmazione funzionale
