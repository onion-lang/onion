<!-- en: 5336e49af1 -->
# 继承

Onion 既支持类的继承，也支持接口的实现，可以用来构建有层次的类型体系。

<!-- en: 0fcb752b85 -->
## 扩展类

<!-- en: 0a4be6e101 -->
### 基本继承

用 `extends` 扩展父类：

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
### 调用父类构造函数

父类构造函数的实参写在 `extends` 子句中，其中可以使用本类自己的参数：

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
### 重写方法

子类可以重写父类的方法：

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
## 实现接口

<!-- en: d07627773d -->
### 单个接口

用 `conforms` 实现接口：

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
### 默认方法

带有方法体的接口方法会编译成 JVM 的默认方法：实现它的类会继承这个方法，也可以重写它；通过接口类型调用时仍是虚分派。也可以用表达式作方法体。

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

重写的方法可以用 `super.m()` 调用被它取代的默认方法（Java 写作 `Greeter.super.greet()`）。父类中的同名方法优先。如果两个接口给出不同的默认方法，`super.m()` 就有歧义（E0006）。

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
### 多个接口

用逗号分隔的列表实现多个接口：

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
### 就地实现

`new L { ... }` 在创建对象的地方直接实现接口或扩展类。当实现只用一次、而 lambda 又不够用（需要多个方法或状态）时，可以使用它。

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

- 主体中可以写 `def`、`override def`、`val` 和 `var` 成员。它们都是公有的，每个方法都要有方法体。
- 主体可以读取和修改外围的局部变量，也可以使用外围类的私有成员。
- `this` 是新对象。要访问外围的对象，请先给它起个名字：`val outer = this`。
- 类可以接受构造函数的实参：`new Thread("worker") { override def run(): void { ... } }`。
- 类型实参来自预期类型：`val it: Iterator[Int] = new Iterator { ... }`。
- 这个值的类型是 `L`，所以 `L` 没有声明的方法只在主体内可见。
- 在 `if`、`while`、`foreach` 或 `match` 之后，要给这个表达式加上圆括号，否则它的 `{` 会被当作语句块的开头。
- 字段不能与外围的局部变量同名（E0007）。其他包中的类的 `protected` 字段无法访问（E0014）。

如果接口只有一个抽象方法，用 lambda 更简短。

如果 `{` 后面是参数和箭头，它就是 lambda，也就是构造函数的最后一个参数。`new Handler("log") { event -> println(event) }` 的意思是 `new Handler("log", (event) -> println(event))`。

<!-- en: d0b831eebc -->
## 同时使用继承和接口

可以同时使用 `extends`（扩展类）和 `conforms`（实现接口）：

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

语法：
```onion
class Child extends ParentClass conforms Interface1, Interface2 {
  // ...
}
```

<!-- en: a55d3abbb6 -->
## 委托模式

<!-- en: d03ba2e55b -->
### forward 指令

用 `forward` 把接口的方法委托给一个成员：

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

`forward` 指令会自动实现接口的方法（`log`/`count`），把调用转发给成员 `delegate`，所以 `PrefixLogger` 只需添加自己的行为。

<!-- en: 9534505a43 -->
### 转发泛型接口

`forward` 也适用于**带类型实参的泛型接口**，不限于非泛型接口。委托给一个 `List[String]` 成员，这个类就直接满足 `List[String]`：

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

**自己定义的泛型接口**也一样：转发给 `Container[Int]` 成员，这个类就实现了 `Container[Int]`：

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
## 多态

<!-- en: 05bab37ed8 -->
### 类型替换

子类的对象可以赋给父类类型的变量：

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
### 接口多态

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
## 抽象

<!-- en: d78e8cdfaf -->
### 关于抽象方法

编译器会在编译时检查抽象方法是否已经实现。具体的子类必须实现抽象成员，否则就要声明为 `abstract`：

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
## 使用继承的最佳实践

<!-- en: b5efaad03c -->
### 优先使用组合，而不是继承

尽可能使用委托：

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
### 保持层次较浅

避免很深的继承链：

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
### 重写时保持一致

重写方法时，要遵守父类的约定：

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

- [与 Java 互操作](java-interop.md) - 使用 Java 类
- [Lambda 表达式](lambda-expressions.md) - 函数式编程
- [示例](../examples/oop.md) - 面向对象的示例
