<!-- en: 6904097b73 -->
# Funzioni

Le funzioni di Onion racchiudono codice riutilizzabile. Onion supporta sia funzioni con nome (metodi) sia funzioni anonime (lambda).

<!-- en: 9d24e45942 -->
## Definizioni di funzioni

<!-- en: 2de40987e8 -->
### Funzione di base

Definisci le funzioni con la parola chiave `def`:

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("Alice")
println(message)  // "Hello, Alice!"
```

<!-- en: dcbbbac98e -->
### Funzione con più parametri

```onion
def add(a: Int, b: Int): Int = a + b

val sum: Int = add(5, 3)
println(sum)  // 8
```

Un elenco di parametri lungo può andare a capo: dopo `(`, dopo una `,` e prima di `)`.

```onion
def volume(
  width: Int,
  height: Int,
  depth: Int
): Int = width * height * depth

println(volume(2, 3, 4))  // 24
```

<!-- en: 00409adc3c -->
### Funzione senza parametri

```onion
def getCurrentTime: String = "#{System::currentTimeMillis()}"

println(getCurrentTime())
```

<!-- en: 27000ce52e -->
### Funzione senza valore di ritorno

Una funzione che non restituisce valori ha tipo di ritorno `void`:

```onion
def printMessage(msg: String): void {
  println("Message: " + msg)
}

printMessage("Hello")
```

<!-- en: adf6d2eb25 -->
### Valori predefiniti dei parametri e argomenti con nome

I parametri possono dichiarare valori predefiniti; chi chiama può ometterli, o passare gli argomenti per nome (in qualsiasi ordine). Entrambe le cose valgono per metodi e costruttori:

```onion
def greet(name: String, greeting: String = "Hello"): String {
  return greeting + ", " + name
}

greet("kota")                  // Hello, kota
greet("kota", "Yo")            // Yo, kota
greet(greeting = "Hi", name = "kota")
```

Un valore predefinito viene calcolato nel metodo chiamato, ogni volta che un argomento è omesso. Può usare:
- i parametri dichiarati prima: `def range(from: Int, to: Int = from + 10)`
- i campi e i metodi del ricevente, anche privati: `def f(n: Int, m: Int = this.limit)`

Un valore predefinito che nomina il proprio parametro o uno successivo è `E0002`.

Un valore predefinito appartiene al metodo a cui la chiamata si riferisce in compilazione, non alla classe dell'oggetto in esecuzione:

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

Un metodo di una sottoclasse con lo stesso nome non sostituisce mai un valore predefinito ereditato.

<!-- en: 8d2888d715 -->
### Varargs

Un parametro finale `Type...` raccoglie gli argomenti in più in un array; puoi anche passare direttamente un array:

```onion
def join(parts: String...): String {
  var r = ""
  foreach p: String in parts { r = r + p }
  return r
}

join("a", "b", "c")   // "abc"
join(existingArray)   // array passes through
```

Una lambda in posizione varargs si converte nel tipo dell'elemento, come in ogni altro punto:

```onion
def runAll(tasks: Runnable...): void {
  foreach t: Runnable in tasks { t.run() }
}

runAll(() -> println("first"), () -> println("second"))
```

<!-- en: 209b493212 -->
### Metodi di estensione

I blocchi `extension` aggiungono metodi a tipi esistenti, comprese le classi Java, risolti staticamente nel punto di chiamata:

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}

println("hello".shout())   // HELLO!
```

Un blocco dichiara i propri parametri di tipo dopo la parola chiave. Sono visibili nel tipo del ricevente e in ogni metodo, e una chiamata li ricava dal ricevente:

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

- Un limite si scrive come in una classe: `extension[T extends Comparable[T]] List[T]`.
- Un metodo può aggiungerne di propri: `def pairWith[U](u: U): Map[T, U]`.
- `extension[T] List[T]` accanto a `extension List[Int]` rende ambigua una chiamata su una `List[Int]` (E0006), come accade con `extension List`.
- Le estensioni di una libreria arrivano con il suo modulo: `import { geo.text.* }`. I test di un progetto vedono quelle di `src/` senza importarle, a meno che `src/` dichiari un modulo.

Questi metodi di estensione sono inclusi in Onion e non vanno importati. Sono scritti in Onion (`src/main/onion/onion/prelude/Prelude.on`):

| Chiamata | Risultato |
|---|---|
| `(0..<10).step(3)` | `[0, 3, 6, 9]`: un valore ogni n di un intervallo |
| `m.toList` su una `Map[K, V]` | `List[Map.Entry[K, V]]`, nell'ordine della mappa |
| `arr.toList` su un `Int[]`, `Double[]`, ... | `List[Int]`, `List[Double]`, ... |
| `m.mapValues { ... }`, `m.filter { k, v -> ... }`, ... su una `Map[K, V]` | vedi [Metodi delle mappe](../reference/stdlib.md#map-methods) |
| `xs.groupBy { ... }`, `xs.countBy { ... }` su una `List[T]` | una `Map` da ogni chiave ai suoi elementi, o al loro numero |
| `a.union(b)`, `a.filter { ... }`, ... su un `Set[T]` | vedi [Metodi degli insiemi](../reference/stdlib.md#set-methods) |
| `(1..5).map { ... }`, `it.foldl(0) { acc, x -> ... }`, ... su un `Iterable[T]` | vedi [Metodi di Iterable](../reference/stdlib.md#iterable-methods) |

Una tua `extension` con lo stesso nome ha la precedenza su di essi.

<!-- en: 7473bfa133 -->
## Istruzioni return

<!-- en: 5500bc572e -->
### Return esplicito

Usa `return` per uscire da una funzione in anticipo:

```onion
def max(a: Int, b: Int): Int {
  if a > b {
    return a
  }
  return b
}
```

<!-- en: a8303a19c0 -->
### Corpo come espressione

Per le funzioni brevi, preferisci un corpo scritto come espressione con `=`:

```onion
def square(x: Int): Int = x * x
```

<!-- en: 140bbbf7d8 -->
## Funzioni locali

Un `def` dentro un metodo, o dentro qualsiasi blocco, dichiara una funzione visibile solo in quel blocco:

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

- Legge e assegna le variabili locali che la circondano (`sum` qui sopra).
- Può chiamare sé stessa. È visibile dalla sua dichiarazione fino alla fine del blocco.
- Le funzioni dichiarate subito una dopo l'altra possono chiamarsi tra loro in qualsiasi ordine ([esempio](#local-functions-that-call-each-other)).
- Dentro il blocco nasconde qualsiasi funzione o metodo con lo stesso nome. Argomenti che non può accettare sono un errore di compilazione; la funzione esterna non viene provata.
- È un valore funzione, quindi si può passare: `val f: (Int) -> Int = fact`.
- Le parentesi sono obbligatorie, anche senza parametri: `def now(): Long = ...`.
- I suoi ultimi parametri possono avere valori predefiniti: `def log(text: String, level: Int = 1): void { ... }`. Un valore predefinito viene calcolato a ogni chiamata che lo omette.
- I suoi argomenti si danno in ordine, non per nome. Non accetta varargs né parametri di tipo, ma quelli del metodo che la contiene sono visibili.
- Una chiamata a sé stessa in posizione di ritorno è [un ciclo](#tail-recursion), come in un metodo: non fa crescere lo stack.

<!-- en: da65e290b9 -->
### Funzioni locali che si chiamano tra loro

`sum` chiama `atom`, dichiarata dopo:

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

Funziona per le funzioni dichiarate subito una dopo l'altra. Un'altra istruzione in mezzo, come un `val`, chiude il gruppo: una funzione che sta sopra non vede quella che sta sotto.

<!-- en: d0b7621d36 -->
## Espressioni lambda

<!-- en: f7478270b5 -->
### Sintassi delle lambda

Le funzioni anonime usano la sintassi `(params) -> { body }`. Un valore funzione si chiama come qualsiasi funzione, con `f(args)`:

```onion
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

val result: Int = double(5)  // 10
```

Se il tipo di funzione atteso è noto, i tipi dei parametri si possono omettere:

```onion
val double: (Int) -> Int = (x) -> { return x * 2; }
```

Quando il tipo di funzione non è indicato, il tipo di ritorno viene dedotto:

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

<!-- en: 7fdd9b70b0 -->
### Lambda con più parametri

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val sum: Int = add(3, 7)  // 10
```

<!-- en: 334fecef6e -->
### Lambda senza parametri

```onion
val sayHello: () -> String = () -> { println("Hello!"); return "done"; }

sayHello()
```

<!-- en: 07680e65a0 -->
### Lambda che chiama sé stessa

Un `val` con un tipo di funzione può usare il proprio nome dentro la lambda:

```onion
val fact: (Int) -> Int = n -> if n <= 1 { 1 } else { n * fact(n - 1) }

println(fact(5))  // 120
```

Il tipo è obbligatorio. Se una funzione di nome `fact` è già raggiungibile, la chiamata va a quella.

<!-- en: 176abfa0c9 -->
## Closure

Le lambda possono catturare le variabili dell'ambito che le contiene:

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
### Catturare le variabili di un ciclo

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
## Tipi funzione

Puoi usare le interfacce da `Function0` a `Function10`, oppure la sintassi con la freccia `(A, B) -> R` (con un solo parametro le parentesi sono facoltative: `A -> R`):

```onion
// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

// Function with no parameters
val func0: () -> Int = () -> { return 42; }
```

Il numero indica quanti sono i parametri:
- `Function0` - Nessun parametro
- `Function1` - Un parametro
- `Function2` - Due parametri
- ... fino a `Function10` - Dieci parametri

<!-- en: 4438d4847c -->
## Funzioni di ordine superiore

Funzioni che ricevono o restituiscono altre funzioni:

```onion
def applyTwice(f: (Int) -> Int, value: Int): Int {
  val temp: Int = f(value)
  return f(temp)
}

val increment: (Int) -> Int = (x: Int) -> { return x + 1; }
val result: Int = applyTwice(increment, 5)  // 7
```

<!-- en: 073e300c63 -->
## Funzioni ricorsive

Le funzioni possono chiamare sé stesse:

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
### Ricorsione in coda

**Ottimizzazione delle chiamate in coda:** Onion trasforma da solo in cicli le funzioni ricorsive in coda. Così una ricorsione profonda non esaurisce lo stack.

Con `--verbose`, il compilatore annota quali metodi vengono ottimizzati per la ricorsione in coda.

Le funzioni ricorsive in coda reggono grandi profondità di ricorsione senza esaurire lo stack:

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

**Che cos'è la ricorsione in coda?** Una chiamata ricorsiva è «in coda» quando è l'ultima operazione prima del ritorno. Il compilatore riconosce questo schema e trasforma la ricorsione in un ciclo efficiente.

**Vantaggi:**
- Evita `StackOverflowError` nelle ricorsioni profonde
- Uso costante dello stack
- Prestazioni pari a quelle di un ciclo

**Limiti:**
- La ricorsione diretta è ottimizzata in automatico; quella mutua (due o più metodi che si chiamano in coda) *non* viene riconosciuta da sola
- La chiamata ricorsiva deve essere in posizione di ritorno (nessuna operazione dopo la chiamata)
- Anche una [funzione locale](#local-functions) viene ottimizzata, e così una [lambda che chiama sé stessa](#lambda-that-calls-itself)

<!-- en: 4bd7b91da8 -->
### Ricorsione mutua

Due metodi che si chiamano in coda a vicenda sfuggono al riconoscimento automatico descritto sopra: ogni chiamata va a un metodo *diverso*, quindi non sembra mai «un metodo che chiama sé stesso». Segna ogni metodo del gruppo con `@TailRecursive` per attivarla; il compilatore li unisce in un solo metodo a macchina a stati invece che in un ciclo:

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

Il gruppo è ottimizzato solo quando tutti i membri sono `private`, hanno lo stesso tipo di ritorno e gli stessi tipi di parametri, e ogni chiamata in coda nel gruppo va a un altro membro del gruppo. Un gruppo annotato che non rispetta questi requisiti non è un errore: l'annotazione semplicemente non ha effetto, e il compilatore emette l'avviso `W0016` per segnalarlo subito, invece di lasciarti un futuro `StackOverflowError`. Tutti i requisiti sono in [Ottimizzazione delle chiamate in coda](../compiler/tail-call-optimization.md#mutual-recursion-with-tailrecursive).

<!-- en: d80357b363 -->
## Overload dei metodi

Una classe può avere più metodi con lo stesso nome ma con tipi di parametri diversi:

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
## Metodi statici

I metodi possono essere statici (della classe) invece che dell'istanza:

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
## Esempi di funzioni

<!-- en: 542dbb6421 -->
### Funzione filter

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
### Funzione map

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
## Buone pratiche

<!-- en: 4cdee96386 -->
### Una sola responsabilità

Ogni funzione dovrebbe fare bene una cosa sola:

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
### Nomi descrittivi

Usa nomi di funzione chiari e descrittivi:

```onion
// Good
def calculateTotalPrice(items: Item[]): Double { ... }
def isValidEmail(email: String): Boolean { ... }

// Bad
def calc(arr: Item[]): Double { ... }
def check(s: String): Boolean { ... }
```

<!-- en: 65833d821b -->
### Mantieni brevi le funzioni

Punta a funzioni che stiano in una schermata:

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
## Passi successivi

- [Classi e oggetti](classes-and-objects.md) - I metodi nelle classi
- [Espressioni lambda](lambda-expressions.md) - Le lambda in dettaglio
- [Esempi](../examples/functional.md) - Esempi di programmazione funzionale
