<!-- en: 5336e49af1 -->
# Kế thừa

Onion hỗ trợ cả kế thừa lớp lẫn hiện thực interface, cho phép bạn xây dựng hệ thống kiểu có phân cấp.

<!-- en: 0fcb752b85 -->
## Mở rộng lớp

<!-- en: 0a4be6e101 -->
### Kế thừa cơ bản

Dùng `extends` để mở rộng lớp cha:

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
### Gọi hàm khởi tạo của lớp cha

Truyền đối số cho hàm khởi tạo của lớp cha ở mệnh đề `extends`. Chúng có thể dùng tham số của chính lớp đó:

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
### Ghi đè phương thức

Lớp con có thể ghi đè phương thức của lớp cha:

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
## Hiện thực interface

<!-- en: d07627773d -->
### Một interface

Dùng `conforms` để hiện thực một interface:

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
### Phương thức mặc định

Phương thức interface có thân được biên dịch thành phương thức default của JVM: các lớp hiện thực kế thừa nó, có thể ghi đè nó, và lời gọi qua kiểu interface vẫn là lời gọi ảo. Thân dạng biểu thức cũng dùng được.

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

Bản ghi đè có thể gọi phương thức mặc định mà nó thay thế bằng `super.m()` (Java viết `Greeter.super.greet()`). Phương thức cùng tên của lớp cha được ưu tiên. Nếu hai interface đưa ra mặc định khác nhau, `super.m()` là mơ hồ (E0006).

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
### Nhiều interface

Hiện thực nhiều interface bằng danh sách phân tách bởi dấu phẩy:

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
### Hiện thực tại chỗ

`new L { ... }` hiện thực một interface, hoặc mở rộng một lớp, ngay nơi tạo đối tượng. Hãy dùng nó khi chỉ cần bản hiện thực một lần mà lambda không đủ: nhiều phương thức, hoặc có trạng thái.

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

- Thân chứa các thành viên `def`, `override def`, `val` và `var`. Chúng công khai, và mọi phương thức đều có thân.
- Thân đọc và gán được các biến cục bộ xung quanh, và dùng được thành viên riêng tư của lớp bao quanh.
- `this` là đối tượng mới. Để tới được đối tượng bao quanh, hãy đặt tên cho nó trước: `val outer = this`.
- Lớp nhận đối số cho hàm khởi tạo của nó: `new Thread("worker") { override def run(): void { ... } }`.
- Đối số kiểu đến từ kiểu mong đợi: `val it: Iterator[Int] = new Iterator { ... }`.
- Giá trị có kiểu `L`, nên phương thức mà `L` không khai báo chỉ nhìn thấy được trong thân.
- Sau `if`, `while`, `foreach` hoặc `match`, hãy đặt biểu thức trong dấu ngoặc, nếu không dấu `{` của nó sẽ mở khối.
- Trường không được trùng tên với biến cục bộ xung quanh (E0007). Không truy cập được trường `protected` của lớp thuộc package khác (E0014).

Với interface chỉ có một phương thức trừu tượng, lambda ngắn hơn.

Còn `{` theo sau là tham số và mũi tên thì là lambda: đối số cuối cùng của hàm khởi tạo. `new Handler("log") { event -> println(event) }` có nghĩa là `new Handler("log", (event) -> println(event))`.

<!-- en: d0b831eebc -->
## Kết hợp kế thừa và interface

Dùng cả `extends` (mở rộng lớp) lẫn `conforms` (hiện thực interface):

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

Cú pháp:
```onion
class Child extends ParentClass conforms Interface1, Interface2 {
  // ...
}
```

<!-- en: a55d3abbb6 -->
## Mẫu ủy quyền

<!-- en: d03ba2e55b -->
### Chỉ thị forward

Dùng `forward` để ủy quyền các phương thức của interface cho một thành viên:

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

Chỉ thị `forward` tự động hiện thực các phương thức của interface (`log`/`count`) bằng cách chuyển lời gọi tới thành viên `delegate`, nên `PrefixLogger` chỉ cần thêm hành vi của riêng nó.

<!-- en: 9534505a43 -->
### Chuyển tiếp interface generic

`forward` cũng dùng được với **interface generic có tham số**, không chỉ với interface không generic. Ủy quyền cho một thành viên `List[String]` và lớp tự nhiên thỏa mãn `List[String]`:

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

Với **interface generic do bạn tự định nghĩa** cũng vậy: chuyển tiếp tới một thành viên `Container[Int]` và lớp sẽ hiện thực `Container[Int]`:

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
## Đa hình

<!-- en: 05bab37ed8 -->
### Thay thế kiểu

Đối tượng của lớp con gán được cho biến kiểu lớp cha:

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
### Đa hình qua interface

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
## Khái niệm trừu tượng

<!-- en: d78e8cdfaf -->
### Lưu ý về phương thức trừu tượng

Trình biên dịch bắt buộc hiện thực phương thức trừu tượng ngay khi biên dịch. Lớp con cụ thể phải hiện thực các thành viên trừu tượng hoặc được khai báo là `abstract`:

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
## Cách làm tốt khi kế thừa

<!-- en: b5efaad03c -->
### Ưu tiên kết hợp hơn kế thừa

Dùng ủy quyền khi có thể:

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
### Giữ phân cấp nông

Tránh chuỗi kế thừa sâu:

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
### Ghi đè một cách nhất quán

Khi ghi đè phương thức, hãy giữ đúng hợp đồng của lớp cha:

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
## Bước tiếp theo

- [Tương tác với Java](java-interop.md) - Làm việc với lớp Java
- [Biểu thức lambda](lambda-expressions.md) - Lập trình hàm
- [Ví dụ](../examples/oop.md) - Ví dụ hướng đối tượng
