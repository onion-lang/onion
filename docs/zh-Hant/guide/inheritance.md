<!-- en: 5336e49af1 -->
# 繼承

Onion 同時支援類別繼承與介面實作，讓您建立有階層的型別系統。

<!-- en: 0fcb752b85 -->
## 擴展類別

<!-- en: 0a4be6e101 -->
### 基本繼承

用 `extends` 擴展父類別：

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
### 呼叫父類別建構子

在 `extends` 子句中傳入父類別建構子的引數。這些引數可以使用該類別自己的參數：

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
### 方法覆寫

子類別可以覆寫父類別的方法：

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
## 實作介面

<!-- en: d07627773d -->
### 單一介面

用 `conforms` 實作介面：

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
### 預設方法

有主體的介面方法會編譯成 JVM 的預設方法：實作的類別會繼承它，也可以覆寫它，透過介面型別呼叫時仍是虛擬分派。運算式主體也可以用。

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

覆寫的方法可以用 `super.m()` 呼叫它所取代的預設方法（Java 寫成 `Greeter.super.greet()`）。同名的父類別方法優先。若兩個介面提供不同的預設方法，`super.m()` 就有歧義（E0006）。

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
### 多個介面

以逗號分隔的清單實作多個介面：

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
### 就地實作

`new L { ... }` 在建立物件的地方直接實作介面或擴展類別。當實作只需要一次，而 lambda 又不夠用（有多個方法或狀態）時，請使用它。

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

- 主體可放 `def`、`override def`、`val` 和 `var` 成員。它們都是公開的，且每個方法都有主體。
- 主體可以讀取並指派周圍的區域變數，也能使用所在類別的私有成員。
- `this` 是新物件。要存取外層的物件，請先為它命名：`val outer = this`。
- 類別可以帶建構子引數：`new Thread("worker") { override def run(): void { ... } }`。
- 型別引數由預期型別而來：`val it: Iterator[Int] = new Iterator { ... }`。
- 值的型別是 `L`，因此 `L` 沒有宣告的方法只在主體中看得到。
- 在 `if`、`while`、`foreach` 或 `match` 之後，請把運算式放進括號，否則它的 `{` 會被當成區塊的開頭。
- 欄位不能與周圍的區域變數同名（E0007）。來自其他套件的類別，其 `protected` 欄位無法存取（E0014）。

對只有一個抽象方法的介面，lambda 更簡短。

如果 `{` 後面是參數與箭頭，它就是 lambda，也就是建構子的最後一個引數。`new Handler("log") { event -> println(event) }` 的意思是 `new Handler("log", (event) -> println(event))`。

<!-- en: d0b831eebc -->
## 結合繼承與介面

同時使用 `extends`（擴展類別）與 `conforms`（實作介面）：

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

語法：
```onion
class Child extends ParentClass conforms Interface1, Interface2 {
  // ...
}
```

<!-- en: a55d3abbb6 -->
## 委派模式

<!-- en: d03ba2e55b -->
### Forward 指示

用 `forward` 把介面方法委派給成員：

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

`forward` 指示會自動實作介面方法（`log`/`count`），把呼叫轉給 `delegate` 成員，因此 `PrefixLogger` 只需加上自己的行為。

<!-- en: 9534505a43 -->
### 轉送泛型介面

`forward` 也適用於**參數化的泛型介面**，不限於非泛型介面。委派給 `List[String]` 成員，類別就自動滿足 `List[String]`：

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

**自訂的泛型介面**也一樣：轉送給 `Container[Int]` 成員，類別就實作了 `Container[Int]`：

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
## 多型

<!-- en: 05bab37ed8 -->
### 型別替換

子物件可以指派給父型別的變數：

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
### 介面多型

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
## 抽象概念

<!-- en: d78e8cdfaf -->
### 關於抽象方法

編譯器在編譯時確保抽象方法都已實作。具體的子類別必須實作抽象成員，否則要宣告為 `abstract`：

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
## 繼承的最佳做法

<!-- en: b5efaad03c -->
### 組合優於繼承

盡可能使用委派：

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
### 保持階層淺

避免過深的繼承鏈：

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
### 一致地覆寫

覆寫方法時，請遵守父類別的契約：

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
## 下一步

- [Java 互通](java-interop.md) - 使用 Java 類別
- [Lambda 運算式](lambda-expressions.md) - 函數式程式設計
- [範例](../examples/oop.md) - 物件導向範例
