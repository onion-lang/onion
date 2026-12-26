<!-- en: 5336e49af1 -->
# Наследование

Onion поддерживает и наследование классов, и реализацию интерфейсов, поэтому из типов можно строить иерархии.

<!-- en: 0fcb752b85 -->
## Расширение классов

<!-- en: 0a4be6e101 -->
### Простое наследование

Чтобы расширить родительский класс, используйте `extends`:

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
### Вызов конструктора родителя

Аргументы конструктора родителя пишутся в `extends`. Там можно использовать параметры самого класса:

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
### Переопределение методов

Дочерние классы могут переопределять методы родителя:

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
## Реализация интерфейсов

<!-- en: d07627773d -->
### Один интерфейс

Чтобы реализовать интерфейс, используйте `conforms`:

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
### Методы по умолчанию

Метод интерфейса с телом компилируется в метод по умолчанию JVM: реализующие классы наследуют его и могут переопределить, а вызов через тип интерфейса остаётся виртуальным. Тело-выражение тоже подходит.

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

Переопределяющий метод может вызвать заменённый метод по умолчанию через `super.m()` (в Java — `Greeter.super.greet()`). Одноимённый метод суперкласса имеет приоритет. Если два интерфейса дают разные методы по умолчанию, `super.m()` неоднозначен (E0006).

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
### Несколько интерфейсов

Несколько интерфейсов перечисляются через запятую:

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
### Реализация на месте

`new L { ... }` реализует интерфейс или расширяет класс прямо там, где создаётся объект. Используйте эту форму, когда реализация нужна один раз, а лямбды мало: требуется несколько методов или состояние.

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

- В теле бывают члены `def`, `override def`, `val` и `var`. Они открыты, и у каждого метода есть тело.
- Тело читает и изменяет окружающие локальные переменные и использует закрытые члены окружающего класса.
- `this` — это новый объект. Чтобы обратиться к окружающему объекту, сначала дайте ему имя: `val outer = this`.
- Класс принимает аргументы конструктора: `new Thread("worker") { override def run(): void { ... } }`.
- Аргументы типа берутся из ожидаемого типа: `val it: Iterator[Int] = new Iterator { ... }`.
- Значение имеет тип `L`, поэтому метод, не объявленный в `L`, виден только внутри тела.
- После `if`, `while`, `foreach` или `match` заключите выражение в скобки, иначе его `{` начнёт блок.
- Имя поля не может совпадать с именем окружающей локальной переменной (E0007). Поле `protected` класса из другого пакета недоступно (E0014).

Для интерфейса с одним абстрактным методом лямбда короче.

Если же после `{` идут параметры и стрелка, это лямбда: последний аргумент конструктора. `new Handler("log") { event -> println(event) }` означает `new Handler("log", (event) -> println(event))`.

<!-- en: d0b831eebc -->
## Сочетание наследования и интерфейсов

Можно использовать вместе `extends` (расширить класс) и `conforms` (реализовать интерфейс):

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

Синтаксис:
```onion
class Child extends ParentClass conforms Interface1, Interface2 {
  // ...
}
```

<!-- en: a55d3abbb6 -->
## Шаблон делегирования

<!-- en: d03ba2e55b -->
### Директива forward

Чтобы передать методы интерфейса члену класса, используйте `forward`:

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

Директива `forward` автоматически реализует методы интерфейса (`log`/`count`), передавая вызовы члену `delegate`, поэтому в `PrefixLogger` нужно добавить только собственное поведение.

<!-- en: 9534505a43 -->
### Передача обобщённого интерфейса

`forward` работает и с **обобщённым интерфейсом с аргументами типа**, а не только с необобщёнными. Передайте вызовы члену типа `List[String]`, и класс без лишнего кода будет соответствовать `List[String]`:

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

То же верно для **собственного обобщённого интерфейса**: передайте вызовы члену типа `Container[Int]`, и класс реализует `Container[Int]`:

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
## Полиморфизм

<!-- en: 05bab37ed8 -->
### Подстановка типов

Объекты дочернего класса можно присваивать переменным родительского типа:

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
### Полиморфизм через интерфейсы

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
## Абстрактные понятия

<!-- en: d78e8cdfaf -->
### Об абстрактных методах

Компилятор проверяет реализацию абстрактных методов при компиляции. Конкретные подклассы должны реализовать абстрактные члены или быть объявлены как `abstract`:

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
## Рекомендации по наследованию

<!-- en: b5efaad03c -->
### Предпочитайте композицию наследованию

По возможности используйте делегирование:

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
### Не делайте иерархии глубокими

Избегайте длинных цепочек наследования:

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
### Переопределяйте согласованно

Переопределяя методы, соблюдайте контракт родителя:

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
## Что дальше

- [Взаимодействие с Java](java-interop.md) - Работа с классами Java
- [Лямбда-выражения](lambda-expressions.md) - Функциональное программирование
- [Примеры](../examples/oop.md) - Объектно-ориентированные примеры
