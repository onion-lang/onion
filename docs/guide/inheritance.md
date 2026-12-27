# Inheritance

Onion supports both class inheritance and interface implementation, allowing you to build hierarchical type systems.

## Extending Classes

### Basic Inheritance

Use `extends` to extend a parent class:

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

### Calling Parent Constructor

Pass the parent constructor's arguments in the `extends` clause. They can use the class's own parameters:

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

### Method Overriding

Child classes can override parent methods:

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

A method that overrides or implements another may leave out its return type. It then has the
type of the method above it, whatever its body gives:

```onion
interface Priced { def price(): Double }

class Book(title: String, cost: Double) conforms Priced {
  val title = title
  val cost = cost
public:
  def price() = cost * 1.1          // Double, from Priced
  def toString() = "Book: " + title // String, from Object
}
```

A method that overrides nothing still needs its return type (E0051).

## Implementing Interfaces

### Single Interface

Use `conforms` to implement an interface:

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

### Default Methods

An interface method with a body compiles to a JVM default method:
implementing classes inherit it, may override it, and dispatch stays
virtual through the interface type. Expression bodies work too.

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

An override can call the default it replaces with `super.m()`. A superclass method with the same name wins. If two
interfaces give different defaults, `super.m()` is ambiguous (E0006): name one,
as in `Greeter.super.greet()`.

```onion
class Loud conforms Greeter {
public:
  def this {}
  def name(): String { return "kota" }
  override def greet(): String = super.greet().toUpperCase()
}

println(new Loud().greet())   // HELLO, KOTA
```

`private def` keeps a method to the interface's own methods. It needs a body.

```onion
interface Report {
  def daily(): String = line("daily")
  def weekly(): String = line("weekly")
  private def line(kind: String): String = "[" + kind + "]"
}

class Sales conforms Report {}

println(new Sales().weekly())   // [weekly]
```

### Multiple Interfaces

Implement multiple interfaces with a comma-separated list:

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

### Implementing on the Spot

`new L { ... }` implements an interface, or extends a class, where the object is made. Use it
when the implementation is needed once and a lambda is not enough: several methods, or state.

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

- The body holds `def`, `override def`, `val` and `var` members. They are public, and every method has a body.
- The body reads and assigns the locals around it, and uses the private members of the class around it.
- `this` is the new object. To reach the object around it, name that one first: `val outer = this`.
- A class takes its constructor arguments: `new Thread("worker") { override def run(): void { ... } }`.
- A method that `L` declares may leave out its return type: `new Comparator[String] { def compare(a: String, b: String) = a.length() - b.length() }`.
- Type arguments come from the expected type: `val it: Iterator[Int] = new Iterator { ... }`.
- The value has the type `L`, so a method that `L` does not declare is visible only in the body.
- After `if`, `while`, `foreach` or `match`, put the expression in parentheses, or its `{` starts the block.
- A field cannot have the name of a local around it (E0007). A `protected` field of a class from another package is out of reach (E0014).

For an interface with one abstract method, a lambda is shorter.

A `{` followed by parameters and an arrow is a lambda instead: the last argument of the constructor.
`new Handler("log") { event -> println(event) }` means `new Handler("log", (event) -> println(event))`.

## Combining Inheritance and Interfaces

Use both `extends` (extend a class) and `conforms` (implement an interface):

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

## Delegation Pattern

### Forward Directive

Use `forward` to delegate interface methods to a member:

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

The `forward` directive automatically implements the interface methods (`log`/`count`) by forwarding calls to the `delegate` member, so `PrefixLogger` only needs to add its own behaviour.

### Forwarding a Generic Interface

`forward` also works over a **parameterized generic interface**, not just non-generic ones. Delegate to a `List[String]` member and the class satisfies `List[String]` for free:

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

The same works for a **user-defined generic interface** — forward to a `Container[Int]` member and the class implements `Container[Int]`:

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

## Polymorphism

### Type Substitution

Child objects can be assigned to parent variables:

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

### Interface Polymorphism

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

## Abstract Concepts

### Note on Abstract Methods

The compiler enforces abstract method implementation at compile time. Concrete subclasses must implement abstract members or be declared `abstract`:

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

## Inheritance Best Practices

### Favor Composition Over Inheritance

Use delegation when possible:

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

### Keep Hierarchies Shallow

Avoid deep inheritance chains:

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

### Override Consistently

When overriding methods, maintain the parent's contract:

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

## Next Steps

- [Java Interoperability](java-interop.md) - Working with Java classes
- [Lambda Expressions](lambda-expressions.md) - Functional programming
- [Examples](../examples/oop.md) - Object-oriented examples
