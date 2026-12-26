<!-- en: 5336e49af1 -->
# Pewarisan

Onion mendukung pewarisan kelas maupun implementasi antarmuka, sehingga Anda dapat membangun sistem tipe yang berhierarki.

<!-- en: 0fcb752b85 -->
## Memperluas Kelas

<!-- en: 0a4be6e101 -->
### Pewarisan Dasar

Gunakan `extends` untuk memperluas kelas induk:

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
### Memanggil Konstruktor Induk

Berikan argumen konstruktor induk pada klausa `extends`. Argumen itu dapat memakai parameter kelas itu sendiri:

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
### Overriding Metode

Kelas anak dapat menimpa metode induknya:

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
## Mengimplementasikan Antarmuka

<!-- en: d07627773d -->
### Satu Antarmuka

Gunakan `conforms` untuk mengimplementasikan antarmuka:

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
### Metode Bawaan

Metode antarmuka yang memiliki isi dikompilasi menjadi metode default JVM: kelas yang mengimplementasikannya mewarisinya, boleh menimpanya, dan pemanggilan lewat tipe antarmuka tetap virtual. Isi berupa ekspresi juga bisa.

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

Metode yang menimpa dapat memanggil metode bawaan yang digantikannya dengan `super.m()` (Java menulis `Greeter.super.greet()`). Metode superkelas dengan nama yang sama didahulukan. Jika dua antarmuka memberikan metode bawaan yang berbeda, `super.m()` menjadi ambigu (E0006).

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
### Beberapa Antarmuka

Implementasikan beberapa antarmuka dengan daftar yang dipisahkan koma:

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
### Mengimplementasikan di Tempat

`new L { ... }` mengimplementasikan antarmuka, atau memperluas kelas, di tempat objek dibuat. Gunakan ini jika implementasinya hanya diperlukan sekali dan lambda tidak cukup: beberapa metode, atau ada keadaan.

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

- Isinya memuat anggota `def`, `override def`, `val`, dan `var`. Semuanya publik, dan setiap metode memiliki isi.
- Isinya membaca dan mengisi variabel lokal di sekitarnya, dan memakai anggota privat dari kelas yang melingkupinya.
- `this` adalah objek baru. Untuk mencapai objek yang melingkupinya, beri nama dahulu: `val outer = this`.
- Kelas menerima argumen konstruktornya: `new Thread("worker") { override def run(): void { ... } }`.
- Argumen tipe berasal dari tipe yang diharapkan: `val it: Iterator[Int] = new Iterator { ... }`.
- Nilainya bertipe `L`, jadi metode yang tidak dideklarasikan `L` hanya terlihat di dalam isinya.
- Setelah `if`, `while`, `foreach`, atau `match`, letakkan ekspresinya dalam tanda kurung, jika tidak `{`-nya akan memulai blok.
- Field tidak boleh bernama sama dengan variabel lokal di sekitarnya (E0007). Field `protected` dari kelas di paket lain tidak dapat dijangkau (E0014).

Untuk antarmuka dengan satu metode abstrak, lambda lebih pendek.

Sebaliknya, `{` yang diikuti parameter dan panah adalah lambda: argumen terakhir konstruktor. `new Handler("log") { event -> println(event) }` berarti `new Handler("log", (event) -> println(event))`.

<!-- en: d0b831eebc -->
## Menggabungkan Pewarisan dan Antarmuka

Gunakan `extends` (memperluas kelas) sekaligus `conforms` (mengimplementasikan antarmuka):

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

Sintaks:
```onion
class Child extends ParentClass conforms Interface1, Interface2 {
  // ...
}
```

<!-- en: a55d3abbb6 -->
## Pola Delegasi

<!-- en: d03ba2e55b -->
### Direktif Forward

Gunakan `forward` untuk mendelegasikan metode antarmuka ke sebuah anggota:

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

Direktif `forward` otomatis mengimplementasikan metode antarmuka (`log`/`count`) dengan meneruskan panggilan ke anggota `delegate`, jadi `PrefixLogger` hanya perlu menambahkan perilakunya sendiri.

<!-- en: 9534505a43 -->
### Meneruskan Antarmuka Generik

`forward` juga bekerja pada **antarmuka generik berparameter**, bukan hanya yang non-generik. Delegasikan ke anggota `List[String]` dan kelas itu langsung memenuhi `List[String]`:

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

Hal yang sama berlaku untuk **antarmuka generik buatan Anda**: teruskan ke anggota `Container[Int]` dan kelas itu mengimplementasikan `Container[Int]`:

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
## Polimorfisme

<!-- en: 05bab37ed8 -->
### Substitusi Tipe

Objek anak dapat diberikan ke variabel bertipe induk:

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
### Polimorfisme Antarmuka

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
## Konsep Abstrak

<!-- en: d78e8cdfaf -->
### Catatan tentang Metode Abstrak

Kompilator memastikan metode abstrak diimplementasikan saat kompilasi. Subkelas konkret harus mengimplementasikan anggota abstrak atau dideklarasikan `abstract`:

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
## Praktik Terbaik Pewarisan

<!-- en: b5efaad03c -->
### Utamakan Komposisi daripada Pewarisan

Gunakan delegasi jika memungkinkan:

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
### Jaga Hierarki Tetap Dangkal

Hindari rantai pewarisan yang dalam:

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
### Timpa Secara Konsisten

Saat menimpa metode, pertahankan kontrak induknya:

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
## Langkah Berikutnya

- [Interoperabilitas Java](java-interop.md) - Bekerja dengan kelas Java
- [Ekspresi Lambda](lambda-expressions.md) - Pemrograman fungsional
- [Contoh](../examples/oop.md) - Contoh berorientasi objek
