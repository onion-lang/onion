<!-- en: 5336e49af1 -->
# Ereditarietà

Onion supporta sia l'ereditarietà delle classi sia l'implementazione delle interfacce, così puoi costruire gerarchie di tipi.

<!-- en: 0fcb752b85 -->
## Estendere le classi

<!-- en: 0a4be6e101 -->
### Ereditarietà di base

Usa `extends` per estendere una classe base:

```onion
class Animal {
protected:
  val name: String

  public:
    def this(n: String) {
      this.name = n
    }

    def speak: String = "Some sound"
}

class Dog(n: String) extends Animal(n) {
  public:
    def speak: String = "Woof!"
}

val dog: Dog = new Dog("Buddy")
println(dog.speak())  // "Woof!"
```

<!-- en: 0351ab73d2 -->
### Chiamare il costruttore della classe base

Passa gli argomenti del costruttore della classe base nella clausola `extends`. Possono usare i parametri della classe stessa:

```onion
class Vehicle {
  val brand: String

  public:
    def this(b: String) {
      this.brand = b
    }
}

class Car(b: String, val model: String) extends Vehicle(b) { }
```

<!-- en: 6379304f41 -->
### Override dei metodi

Le classi derivate possono ridefinire i metodi della classe base:

```onion
class Shape {
  public:
    def area: Double = 0.0

    def describe: String = "A shape"
}

class Circle extends Shape {
  val radius: Double

  public:
    def this(r: Double) {
      this.radius = r
    }

    def area: Double = 3.14159 * this.radius * this.radius  // Override

    def describe: String = "A circle with radius " + this.radius  // Override
}
```

<!-- en: b146c5539b -->
## Implementare interfacce

<!-- en: d07627773d -->
### Una sola interfaccia

Usa `conforms` per implementare un'interfaccia:

```onion
import { java.lang.Comparable; }

class Person conforms Comparable[Object] {
  val name: String
  val age: Int

  public:
    def this(n: String, a: Int) {
      this.name = n
      this.age = a
    }

    def compareTo(other: Object): Int {
      val otherPerson: Person = (other as Person)
      return this.age - otherPerson.age
    }
}
```

<!-- en: 292c9e3a51 -->
### Metodi predefiniti

Il metodo di un'interfaccia che ha un corpo diventa un metodo default della JVM: le classi che la implementano lo ereditano, possono ridefinirlo, e la chiamata tramite il tipo dell'interfaccia resta virtuale. Va bene anche un corpo scritto come espressione.

```onion
interface Greeter {
  def name(): String
  def greet(): String { return "Hello, " + this.name() }
  def shout(): String = "HEY " + this.name()
}

class K conforms Greeter {
public:
  def this {}
  def name(): String { return "kota" }
}

println(new K().greet())   // Hello, kota — no override needed
```

Un override può chiamare il metodo predefinito che sostituisce con `super.m()` (in Java si scrive `Greeter.super.greet()`). Un metodo della superclasse con lo stesso nome ha la precedenza. Se due interfacce danno metodi predefiniti diversi, `super.m()` è ambiguo (E0006).

```onion
class Loud conforms Greeter {
public:
  def this {}
  def name(): String { return "kota" }
  override def greet(): String = super.greet().toUpperCase()
}

println(new Loud().greet())   // HELLO, KOTA
```

<!-- en: 6eef18355a -->
### Più interfacce

Implementa più interfacce con un elenco separato da virgole:

```onion
import {
  java.io.Serializable;
  java.lang.Comparable;
}

class Student conforms Serializable, Comparable[Object] {
  val id: Int
  val name: String

  public:
    def this(i: Int, n: String) {
      this.id = i
      this.name = n
    }

    def compareTo(other: Object): Int {
      val otherStudent: Student = (other as Student)
      return this.id - otherStudent.id
    }
}
```

<!-- en: 167c206c12 -->
### Implementare sul posto

`new L { ... }` implementa un'interfaccia, o estende una classe, nel punto in cui si crea l'oggetto. Usalo quando l'implementazione serve una volta sola e una lambda non basta: più metodi, oppure uno stato.

```onion
interface Counter {
  def add(n: Int): void
  def total(): Int
}

def startingAt(start: Int): Counter = new Counter {
  var sum: Int = start
  def add(n: Int): void { sum += n }
  def total(): Int = sum
}

val c = startingAt(10)
c.add(5)
println(c.total())   // 15
```

- Il corpo contiene membri `def`, `override def`, `val` e `var`. Sono pubblici, e ogni metodo ha un corpo.
- Il corpo legge e assegna le variabili locali che lo circondano, e usa i membri privati della classe in cui si trova.
- `this` è il nuovo oggetto. Per raggiungere quello che lo circonda, dagli prima un nome: `val outer = this`.
- Una classe riceve gli argomenti del costruttore: `new Thread("worker") { override def run(): void { ... } }`.
- Gli argomenti di tipo vengono dal tipo atteso: `val it: Iterator[Int] = new Iterator { ... }`.
- Il valore ha tipo `L`, quindi un metodo che `L` non dichiara è visibile solo nel corpo.
- Dopo `if`, `while`, `foreach` o `match`, metti l'espressione tra parentesi, altrimenti la sua `{` apre il blocco.
- Un campo non può avere il nome di una variabile locale che lo circonda (E0007). Un campo `protected` di una classe di un altro package non è raggiungibile (E0014).

Per un'interfaccia con un solo metodo astratto, una lambda è più breve.

Una `{` seguita da parametri e una freccia è invece una lambda: l'ultimo argomento del costruttore. `new Handler("log") { event -> println(event) }` significa `new Handler("log", (event) -> println(event))`.

<!-- en: d0b831eebc -->
## Combinare ereditarietà e interfacce

Usa sia `extends` (estendere una classe) sia `conforms` (implementare un'interfaccia):

```onion
import {
  javax.swing.JFrame;
  java.awt.event.ActionListener;
  java.awt.event.ActionEvent;
}

class Calculator extends JFrame conforms ActionListener {
  var result: Long

  public:
    def this {
      // JFrame constructor
      this.result = 0L
    }

    def actionPerformed(event: ActionEvent): void {
      // Implement ActionListener interface
      println("Button clicked")
    }
}
```

Sintassi:
```onion
class Child extends ParentClass conforms Interface1, Interface2 {
  // ...
}
```

<!-- en: a55d3abbb6 -->
## Delega

<!-- en: d03ba2e55b -->
### La direttiva forward

Usa `forward` per delegare i metodi di un'interfaccia a un membro:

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

class PrefixLogger conforms Logger {
  forward val delegate: Logger

  public:
    def this(delegate: Logger) {
      this.delegate = delegate
    }

    // Custom method
    def logAll(items: String[]): void {
      foreach item: String in items {
        this.delegate.log("[app] " + item)
      }
    }
}

val logger: PrefixLogger = new PrefixLogger(new BasicLogger())
logger.logAll(new String[]{"First", "Second"})
println(logger.count())   // count() is forwarded to BasicLogger -> 2
```

La direttiva `forward` implementa da sola i metodi dell'interfaccia (`log`/`count`) inoltrando le chiamate al membro `delegate`, quindi `PrefixLogger` deve solo aggiungere il proprio comportamento.

<!-- en: 9534505a43 -->
### Inoltrare un'interfaccia generica

`forward` funziona anche con un'**interfaccia generica con parametri**, non solo con quelle non generiche. Delega a un membro `List[String]` e la classe soddisfa gratis `List[String]`:

```onion
import {
  java.util.List;
  java.util.ArrayList;
}

class MyList conforms List[String] {
  forward val backing: List[String]

  public:
    def this(xs: List[String]) { backing = xs }
}

def main(args: String[]): void {
  val base: List[String] = new ArrayList[String]()
  base.add("a")
  base.add("b")

  // MyList is usable anywhere a List[String] is expected
  val list: List[String] = new MyList(base)
  list.add("c")
  println("size=" + list.size())   // size=3
  foreach s: String in list {
    println(s)                      // a, b, c
  }
}
```

Lo stesso vale per un'**interfaccia generica definita da te**: inoltra a un membro `Container[Int]` e la classe implementa `Container[Int]`:

```onion
interface Container[T] {
  def first(): T
  def count(): Int
}

class IntBox conforms Container[Int] {
  public:
    def this {}
    def first(): Int { return 42 }
    def count(): Int { return 3 }
}

class Wrapper conforms Container[Int] {
  forward val inner: Container[Int]

  public:
    def this(c: Container[Int]) { inner = c }
}

def main(args: String[]): void {
  val w: Container[Int] = new Wrapper(new IntBox())
  println("count=" + w.count())   // count=3
  println("first=" + w.first())   // first=42
}
```

<!-- en: 3d5fc07591 -->
## Polimorfismo

<!-- en: 05bab37ed8 -->
### Sostituzione dei tipi

Un oggetto derivato si può assegnare a una variabile del tipo base:

```onion
class Animal {
  public:
    def speak: String = "Generic sound"
}

class Dog extends Animal {
  public:
    def speak: String = "Woof!"
}

class Cat extends Animal {
  public:
    def speak: String = "Meow!"
}

val animals: Animal[] = new Animal[3]
animals[0] = new Dog
animals[1] = new Cat
animals[2] = new Animal

foreach animal: Animal in animals {
  println(animal.speak())
}
// Output:
// Woof!
// Meow!
// Generic sound
```

<!-- en: 08e153650d -->
### Polimorfismo con le interfacce

```onion
import {
  java.util.List;
  java.util.ArrayList;
  java.util.LinkedList;
}

val list1: List[String] = new ArrayList[String]()  // ArrayList implements List
val list2: List[String] = new LinkedList[String]()  // LinkedList implements List

val lists: java.util.List[List[String]] = [list1, list2]
foreach list: List[String] in lists {
  list.add("Item")
  println("Size: " + list.size())
}
```

<!-- en: 50b16f1869 -->
## Concetti astratti

<!-- en: d78e8cdfaf -->
### Nota sui metodi astratti

Il compilatore verifica che i metodi astratti siano implementati. Le sottoclassi concrete devono implementare i membri astratti, oppure essere dichiarate `abstract`:

```onion
abstract class Shape {
  public:
    abstract def area(): Double;
}

class Circle extends Shape {
  val radius: Double

  public:
    def this(r: Double) {
      this.radius = r
    }

    def area(): Double = 3.14159 * this.radius * this.radius
}
```

<!-- en: bd01feea3f -->
## Buone pratiche per l'ereditarietà

<!-- en: b5efaad03c -->
### Preferisci la composizione all'ereditarietà

Quando puoi, usa la delega:

```onion
interface Logger {
  def log(message: String): void
  def count(): Int
}

// Instead of inheriting from a concrete BasicLogger...
// class PrefixLogger extends BasicLogger { ... }

// ...prefer delegating to the Logger interface.
class PrefixLogger conforms Logger {
  forward val delegate: Logger

  public:
    def this(delegate: Logger) {
      this.delegate = delegate
    }
}
```

<!-- en: 611f397962 -->
### Mantieni basse le gerarchie

Evita lunghe catene di ereditarietà:

```text
// Good: Shallow hierarchy
Animal
  ├─ Dog
  └─ Cat

// Bad: Deep hierarchy
Vehicle
  └─ MotorVehicle
      └─ Car
          └─ Sedan
              └─ LuxurySedan
```

<!-- en: 05677a4f45 -->
### Ridefinisci in modo coerente

Quando ridefinisci un metodo, rispetta il contratto della classe base:

```onion
class Parent {
  public:
    def process(value: Int): Int {
      if value < 0 {
        return 0
      }
      return value * 2
    }
}

class Child extends Parent {
  public:
    def process(value: Int): Int {
      // Maintain parent's behavior
      if value < 0 {
        return 0
      }
      return value * 3  // Different implementation, same contract
    }
}
```

<!-- en: 1c0087a308 -->
## Passi successivi

- [Interoperabilità con Java](java-interop.md) - Lavorare con le classi Java
- [Espressioni lambda](lambda-expressions.md) - Programmazione funzionale
- [Esempi](../examples/oop.md) - Esempi orientati agli oggetti
