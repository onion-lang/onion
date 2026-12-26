<!-- en: 5336e49af1 -->
# 상속

Onion은 클래스 상속과 인터페이스 구현을 모두 지원하므로 계층적인 타입 체계를 만들 수 있습니다.

<!-- en: 0fcb752b85 -->
## 클래스 확장하기

<!-- en: 0a4be6e101 -->
### 기본 상속

부모 클래스를 확장하려면 `extends`를 씁니다.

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
### 부모 생성자 호출

부모 생성자의 인자는 `extends` 절에 씁니다. 거기서 이 클래스의 매개변수를 쓸 수 있습니다.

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
### 메서드 재정의

자식 클래스는 부모의 메서드를 재정의할 수 있습니다.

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
## 인터페이스 구현하기

<!-- en: d07627773d -->
### 인터페이스 하나

인터페이스를 구현하려면 `conforms`를 씁니다.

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
### 기본 메서드

본문이 있는 인터페이스 메서드는 JVM의 기본 메서드로 컴파일됩니다. 구현하는 클래스는 이를 상속하고 재정의할 수도 있으며, 인터페이스 타입을 통한 호출도 가상 호출입니다. 식 본문도 쓸 수 있습니다.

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

재정의한 메서드는 자신이 대체한 기본 메서드를 `super.m()`으로 호출할 수 있습니다(Java에서는 `Greeter.super.greet()`). 슈퍼클래스에 같은 이름의 메서드가 있으면 그쪽이 우선합니다. 두 인터페이스의 기본 메서드가 서로 다르면 `super.m()`은 모호합니다(E0006).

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
### 인터페이스 여러 개

쉼표로 구분해 여러 인터페이스를 구현합니다.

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
### 그 자리에서 구현하기

`new L { ... }`은 객체를 만드는 자리에서 인터페이스를 구현하거나 클래스를 확장합니다. 구현이 한 번만 필요하고 람다로는 부족할 때, 즉 메서드가 여러 개이거나 상태가 필요할 때 쓰세요.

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

- 본문에는 `def`, `override def`, `val`, `var` 멤버를 둡니다. 모두 공개이고, 모든 메서드에 본문이 있어야 합니다.
- 본문은 바깥의 지역 변수를 읽고 대입할 수 있으며, 바깥 클래스의 비공개 멤버도 쓸 수 있습니다.
- `this`는 새 객체입니다. 바깥 객체를 가리키려면 먼저 이름을 붙이세요. `val outer = this`
- 클래스에는 생성자 인자를 넘깁니다. `new Thread("worker") { override def run(): void { ... } }`
- 타입 인자는 기대 타입에서 옵니다. `val it: Iterator[Int] = new Iterator { ... }`
- 값의 타입은 `L`이므로 `L`에 선언되지 않은 메서드는 본문 안에서만 보입니다.
- `if`, `while`, `foreach`, `match` 뒤에서는 식을 괄호로 감싸세요. 그러지 않으면 `{`가 블록의 시작이 됩니다.
- 필드 이름은 바깥 지역 변수와 같을 수 없습니다(E0007). 다른 패키지에 있는 클래스의 `protected` 필드에는 접근할 수 없습니다(E0014).

추상 메서드가 하나뿐인 인터페이스라면 람다가 더 짧습니다.

`{` 뒤에 매개변수와 화살표가 오면 그것은 람다이며, 생성자의 마지막 인수가 됩니다. `new Handler("log") { event -> println(event) }`는 `new Handler("log", (event) -> println(event))`라는 뜻입니다.

<!-- en: d0b831eebc -->
## 상속과 인터페이스 함께 쓰기

`extends`(클래스 확장)와 `conforms`(인터페이스 구현)를 함께 쓸 수 있습니다.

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

문법:
```onion
class Child extends ParentClass conforms Interface1, Interface2 {
  // ...
}
```

<!-- en: a55d3abbb6 -->
## 위임 패턴

<!-- en: d03ba2e55b -->
### forward 지시어

인터페이스의 메서드를 멤버에 위임하려면 `forward`를 씁니다.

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

`forward` 지시어는 호출을 `delegate` 멤버로 넘겨 인터페이스의 메서드(`log`/`count`)를 자동으로 구현합니다. 그래서 `PrefixLogger`에는 고유한 동작만 추가하면 됩니다.

<!-- en: 9534505a43 -->
### 제네릭 인터페이스 전달하기

`forward`는 제네릭이 아닌 인터페이스뿐 아니라 **타입 인자를 지정한 제네릭 인터페이스**에도 쓸 수 있습니다. `List[String]` 멤버에 위임하면 클래스는 그것만으로 `List[String]`을 충족합니다.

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

**직접 정의한 제네릭 인터페이스**도 마찬가지입니다. `Container[Int]` 멤버로 전달하면 클래스는 `Container[Int]`를 구현합니다.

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
## 다형성

<!-- en: 05bab37ed8 -->
### 타입 치환

자식 객체를 부모 타입의 변수에 대입할 수 있습니다.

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
### 인터페이스 다형성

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
## 추상 개념

<!-- en: d78e8cdfaf -->
### 추상 메서드에 대해

컴파일러는 추상 메서드가 구현되었는지 컴파일할 때 검사합니다. 구체적인 하위 클래스는 추상 멤버를 구현하거나 `abstract`로 선언해야 합니다.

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
## 상속을 잘 쓰는 방법

<!-- en: b5efaad03c -->
### 상속보다 합성을 우선하기

가능하면 위임을 쓰세요.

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
### 계층을 얕게 유지하기

깊은 상속 사슬은 피하세요.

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
### 일관되게 재정의하기

메서드를 재정의할 때는 부모의 약속을 지키세요.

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
## 다음 단계

- [Java 상호 운용](java-interop.md) - Java 클래스 다루기
- [람다 표현식](lambda-expressions.md) - 함수형 프로그래밍
- [예제](../examples/oop.md) - 객체 지향 예제
