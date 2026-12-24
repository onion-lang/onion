<!-- en: 1b80019c20 -->
# Avvio rapido

Questa guida presenta le funzioni essenziali di Onion per renderti presto produttivo.

<!-- en: 60cd8713c2 -->
## Variabili e tipi

Onion è a tipizzazione statica. Le dichiarazioni locali `val` / `var` possono avere un'annotazione di tipo, oppure ometterla quando c'è un valore iniziale:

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
## Flusso di controllo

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
### Ciclo while

```onion
var i: Int = 0
while i < 5 {
  println(i)
  i = i + 1
}
```

<!-- en: 387dcc6b5a -->
### Ciclo for

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println("Count: " + i)
}
```

<!-- en: e8f96be3f1 -->
### Ciclo foreach

```onion
val names: java.util.List[String] = ["Alice", "Bob", "Charlie"]
foreach name: String in names {
  println("Hello, " + name)
}
```

<!-- en: 8ad39685c3 -->
### Match (pattern matching)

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
## Funzioni

<!-- en: 5551b8c5bd -->
### Funzione di base

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("World")
println(message)
```

<!-- en: ef684bfe77 -->
### Espressioni lambda

```onion
// Lambda syntax: (params) -> { body }
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val result: Int = add(5, 3)  // 8
println(result)
```

<!-- en: 6700d53fb5 -->
### Funzione con più parametri

```onion
def multiply(a: Int, b: Int): Int = a * b

println(multiply(6, 7))  // 42
```

<!-- en: 6985cd4223 -->
## Liste e mappe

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

Le pipeline sono integrate, quindi raramente ti serve un indice:

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

La libreria standard accetta e restituisce liste. Gli array esistono per dialogare con Java, come `main(args: String[])` e `byte[]`, e usano `.length` dove una lista usa `.size`.

<!-- en: 42b1456afd -->
## Classi e oggetti

<!-- en: 68d284783b -->
### Classe di base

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

Punti chiave:
- Ai campi si accede con `this.field`
- I membri sono privati per impostazione predefinita
- Usa `public:` per indicare i membri pubblici
- `def this` dichiara un costruttore

<!-- en: 7f72ddf620 -->
### Ereditarietà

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

Sintassi:
- `class Child extends Parent` - estende una classe
- `class Impl conforms Interface` - implementa un'interfaccia
- `class Multi extends Parent conforms Interface` - entrambe le cose
- `forward val m: Interface` - implementa automaticamente `Interface` delegando a `m`

<!-- en: b5ca04976f -->
## Interoperabilità con Java

Onion usa le librerie Java senza passaggi intermedi:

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
### Classi Java comuni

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
## Gestione delle eccezioni

```onion
try {
  val value: Int = JInteger::parseInt("not a number")
  println(value)
} catch e: NumberFormatException {
  println("Invalid number format: " + e.getMessage)
}
```

<!-- en: 7d8adcd05c -->
## Conversione di tipo

Usa la parola chiave `as` per convertire un tipo. Se poi chiami un metodo, usa le parentesi:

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
## Sistema di moduli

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
## Shape: leggere dati disordinati

Questa è la parte di Onion che non somiglia ai linguaggi citati sopra. Una clausola `shape` descrive come si corrispondono un testo e un record, ed entrambe le direzioni vengono da quell'unica descrizione:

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

La lettura restituisce un `Outcome`: un valore, oppure **ogni** motivo per cui non c'è:

```onion
val o = Pt::text().parse("3,x")
if o.isOk() { println(o.get().x()) }
else        { println(o.describe()) }
// <input>:1: : expected match of /(-?\d+),(-?\d+)/, found 3,x
```

Un fallimento sa da dove viene e che cosa si aspettava. `null` non può dirti nessuna delle due cose.

E quando leggi molte righe, quelle fallite vengono conservate invece che scartate:

```onion
val each = file"points.txt".eachLine(Pt::text())
println(Outcome::values(each).size + " read, " + Outcome::defects(each).size + " not")
```

L'`ensures result` qui sopra non è un commento. Il compilatore esegue `roundtrip` con valori campione durante la build, e una risposta false è un errore di compilazione. Vedi la [guida alle Shape](../guide/shapes.md).

<!-- en: 3985b147e9 -->
## Passi successivi

- [Shape](../guide/shapes.md) - La parte diversa: confini, `Outcome`, reversibilità
- [Guida al linguaggio](../guide/overview.md) - Le funzioni del linguaggio in profondità
- [Esempi](../examples/overview.md) - Altri programmi di esempio completi
- [Riferimento degli strumenti](../tools/compiler.md) - Scopri le opzioni del compilatore
