<!-- en: 5336e49af1 -->
# Vererbung

Onion unterstützt sowohl die Vererbung von Klassen als auch die Implementierung von Interfaces. Damit lassen sich Typhierarchien aufbauen.

<!-- en: 0fcb752b85 -->
## Klassen erweitern

<!-- en: 0a4be6e101 -->
### Einfache Vererbung

Mit `extends` erweitern Sie eine Elternklasse:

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
### Den Konstruktor der Elternklasse aufrufen

Die Argumente für den Konstruktor der Elternklasse stehen in der `extends`-Klausel. Dort können Sie die Parameter der eigenen Klasse verwenden:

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
### Methoden überschreiben

Kindklassen können Methoden der Elternklasse überschreiben:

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
## Interfaces implementieren

<!-- en: d07627773d -->
### Ein einzelnes Interface

Mit `conforms` implementieren Sie ein Interface:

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
### Default-Methoden

Eine Interface-Methode mit Rumpf wird zu einer Default-Methode der JVM kompiliert: Implementierende Klassen erben sie und dürfen sie überschreiben, und der Aufruf über den Interface-Typ bleibt virtuell. Auch Ausdrucksrümpfe sind möglich.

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

Eine überschreibende Methode kann die ersetzte Default-Methode mit `super.m()` aufrufen (in Java `Greeter.super.greet()`). Eine gleichnamige Methode der Oberklasse hat Vorrang. Liefern zwei Interfaces verschiedene Default-Methoden, ist `super.m()` mehrdeutig (E0006).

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
### Mehrere Interfaces

Mehrere Interfaces implementieren Sie mit einer durch Kommas getrennten Liste:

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
### An Ort und Stelle implementieren

`new L { ... }` implementiert ein Interface oder erweitert eine Klasse genau dort, wo das Objekt entsteht. Verwenden Sie es, wenn die Implementierung nur einmal gebraucht wird und ein Lambda nicht reicht, also bei mehreren Methoden oder bei Zustand.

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

- Der Rumpf enthält Mitglieder mit `def`, `override def`, `val` und `var`. Sie sind öffentlich, und jede Methode hat einen Rumpf.
- Der Rumpf liest und ändert die lokalen Variablen seiner Umgebung und verwendet die privaten Mitglieder der umgebenden Klasse.
- `this` ist das neue Objekt. Um das umgebende Objekt zu erreichen, geben Sie ihm zuerst einen Namen: `val outer = this`.
- Eine Klasse nimmt ihre Konstruktorargumente entgegen: `new Thread("worker") { override def run(): void { ... } }`.
- Typargumente kommen aus dem erwarteten Typ: `val it: Iterator[Int] = new Iterator { ... }`.
- Der Wert hat den Typ `L`. Eine Methode, die `L` nicht deklariert, ist daher nur im Rumpf sichtbar.
- Nach `if`, `while`, `foreach` oder `match` setzen Sie den Ausdruck in Klammern, sonst beginnt mit seinem `{` der Block.
- Ein Feld darf nicht so heißen wie eine lokale Variable der Umgebung (E0007). Ein `protected`-Feld einer Klasse aus einem anderen Paket ist nicht erreichbar (E0014).

Für ein Interface mit nur einer abstrakten Methode ist ein Lambda kürzer.

Folgen auf `{` Parameter und ein Pfeil, ist es dagegen ein Lambda: das letzte Argument des Konstruktors. `new Handler("log") { event -> println(event) }` bedeutet `new Handler("log", (event) -> println(event))`.

<!-- en: d0b831eebc -->
## Vererbung und Interfaces kombinieren

Verwenden Sie `extends` (Klasse erweitern) und `conforms` (Interface implementieren) zusammen:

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

Syntax:
```onion
class Child extends ParentClass conforms Interface1, Interface2 {
  // ...
}
```

<!-- en: a55d3abbb6 -->
## Delegationsmuster

<!-- en: d03ba2e55b -->
### Die forward-Direktive

Mit `forward` delegieren Sie die Methoden eines Interfaces an ein Mitglied:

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

Die `forward`-Direktive implementiert die Methoden des Interfaces (`log`/`count`) automatisch, indem sie Aufrufe an das Mitglied `delegate` weiterleitet. `PrefixLogger` braucht also nur sein eigenes Verhalten zu ergänzen.

<!-- en: 9534505a43 -->
### Ein generisches Interface weiterleiten

`forward` funktioniert auch mit einem **generischen Interface mit Typargumenten**, nicht nur mit nicht generischen. Delegieren Sie an ein Mitglied vom Typ `List[String]`, und die Klasse erfüllt ohne weiteres Zutun `List[String]`:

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

Dasselbe gilt für ein **selbst definiertes generisches Interface**: Leiten Sie an ein Mitglied vom Typ `Container[Int]` weiter, und die Klasse implementiert `Container[Int]`:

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
## Polymorphie

<!-- en: 05bab37ed8 -->
### Ersetzbarkeit von Typen

Objekte einer Kindklasse lassen sich Variablen vom Typ der Elternklasse zuweisen:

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
### Polymorphie über Interfaces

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
## Abstrakte Konzepte

<!-- en: d78e8cdfaf -->
### Hinweis zu abstrakten Methoden

Der Compiler prüft beim Kompilieren, ob abstrakte Methoden implementiert sind. Konkrete Unterklassen müssen abstrakte Mitglieder implementieren oder als `abstract` deklariert sein:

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
## Empfehlungen zur Vererbung

<!-- en: b5efaad03c -->
### Komposition statt Vererbung bevorzugen

Verwenden Sie nach Möglichkeit Delegation:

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
### Hierarchien flach halten

Vermeiden Sie tiefe Vererbungsketten:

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
### Einheitlich überschreiben

Halten Sie beim Überschreiben von Methoden den Vertrag der Elternklasse ein:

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
## Nächste Schritte

- [Zusammenspiel mit Java](java-interop.md) - Mit Java-Klassen arbeiten
- [Lambda-Ausdrücke](lambda-expressions.md) - Funktionale Programmierung
- [Beispiele](../examples/oop.md) - Objektorientierte Beispiele
