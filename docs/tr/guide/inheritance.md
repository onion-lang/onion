<!-- en: 5336e49af1 -->
# Kalıtım

Onion hem sınıf kalıtımını hem arayüz gerçekleştirmeyi destekler; böylece hiyerarşik tip sistemleri kurabilirsiniz.

<!-- en: 0fcb752b85 -->
## Sınıfları Genişletme

<!-- en: 0a4be6e101 -->
### Temel Kalıtım

Bir üst sınıfı genişletmek için `extends` kullanın:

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
### Üst Sınıfın Kurucusunu Çağırma

Üst sınıf kurucusunun argümanlarını `extends` bölümünde geçirin. Sınıfın kendi parametrelerini kullanabilirler:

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
### Metotları Geçersiz Kılma

Alt sınıflar üst sınıfın metotlarını geçersiz kılabilir:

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
## Arayüz Gerçekleştirme

<!-- en: d07627773d -->
### Tek Arayüz

Bir arayüzü gerçekleştirmek için `conforms` kullanın:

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
### Varsayılan Metotlar

Gövdesi olan bir arayüz metodu, JVM varsayılan metoduna derlenir: gerçekleştiren sınıflar onu miras alır, geçersiz kılabilir ve arayüz tipi üzerinden çağrı sanal kalır. İfade gövdesi de olur.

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

Geçersiz kılan metot, yerini aldığı varsayılanı `super.m()` ile çağırabilir (Java'da `Greeter.super.greet()`). Aynı adlı bir üst sınıf metodu önceliklidir. İki arayüz farklı varsayılanlar veriyorsa `super.m()` belirsizdir (E0006).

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
### Birden Çok Arayüz

Virgülle ayrılmış bir listeyle birden çok arayüzü gerçekleştirin:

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
### Yerinde Gerçekleştirme

`new L { ... }`, nesnenin oluşturulduğu yerde bir arayüzü gerçekleştirir veya bir sınıfı genişletir. Gerçekleştirme bir kez gerektiğinde ve lambda yetmediğinde (birden çok metot veya durum) kullanın.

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

- Gövde `def`, `override def`, `val` ve `var` üyelerini içerir. Hepsi herkese açıktır ve her metodun gövdesi vardır.
- Gövde, çevresindeki yerel değişkenleri okur ve onlara atama yapar; çevreleyen sınıfın özel üyelerini de kullanır.
- `this` yeni nesnedir. Çevreleyen nesneye ulaşmak için önce ona ad verin: `val outer = this`.
- Sınıf, kurucu argümanlarını alır: `new Thread("worker") { override def run(): void { ... } }`.
- Tip argümanları beklenen tipten gelir: `val it: Iterator[Int] = new Iterator { ... }`.
- Değerin tipi `L`'dir; bu yüzden `L`'nin bildirmediği bir metot yalnızca gövdede görünür.
- `if`, `while`, `foreach` veya `match`'ten sonra ifadeyi parantez içine alın, yoksa `{` işareti bloğu başlatır.
- Bir alan, çevresindeki yerel bir değişkenin adını taşıyamaz (E0007). Başka paketteki bir sınıfın `protected` alanına erişilemez (E0014).

Tek soyut metodu olan bir arayüz için lambda daha kısadır.

Parametreler ve bir okla devam eden `{` ise bir lambda'dır: kurucunun son argümanı. `new Handler("log") { event -> println(event) }`, `new Handler("log", (event) -> println(event))` demektir.

<!-- en: d0b831eebc -->
## Kalıtım ile Arayüzleri Birleştirme

Hem `extends` (sınıf genişletme) hem `conforms` (arayüz gerçekleştirme) kullanın:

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

Sözdizimi:
```onion
class Child extends ParentClass conforms Interface1, Interface2 {
  // ...
}
```

<!-- en: a55d3abbb6 -->
## Yetki Devri Kalıbı

<!-- en: d03ba2e55b -->
### Forward Yönergesi

Arayüz metotlarını bir üyeye devretmek için `forward` kullanın:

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

`forward` yönergesi, çağrıları `delegate` üyesine ileterek arayüz metotlarını (`log`/`count`) kendiliğinden gerçekleştirir; `PrefixLogger`'ın yalnızca kendi davranışını eklemesi yeter.

<!-- en: 9534505a43 -->
### Jenerik Bir Arayüzü İletme

`forward`, yalnızca jenerik olmayanlarda değil, **parametreli jenerik bir arayüzde** de çalışır. Bir `List[String]` üyesine devredin; sınıf `List[String]`'i kendiliğinden karşılar:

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

Aynısı **kendi tanımladığınız jenerik arayüz** için de geçerlidir: bir `Container[Int]` üyesine iletin; sınıf `Container[Int]`'i gerçekleştirir:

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
## Çok Biçimlilik

<!-- en: 05bab37ed8 -->
### Tip Yerine Koyma

Alt sınıf nesneleri üst sınıf değişkenlerine atanabilir:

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
### Arayüzlerle Çok Biçimlilik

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
## Soyut Kavramlar

<!-- en: d78e8cdfaf -->
### Soyut Metotlar Hakkında

Derleyici, soyut metotların gerçekleştirildiğini derleme sırasında denetler. Somut alt sınıflar soyut üyeleri gerçekleştirmeli veya `abstract` olarak bildirilmelidir:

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
## Kalıtımda İyi Uygulamalar

<!-- en: b5efaad03c -->
### Kalıtım Yerine Birleştirmeyi Yeğleyin

Mümkün olduğunda yetki devri kullanın:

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
### Hiyerarşileri Sığ Tutun

Derin kalıtım zincirlerinden kaçının:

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
### Tutarlı Biçimde Geçersiz Kılın

Metotları geçersiz kılarken üst sınıfın sözleşmesine uyun:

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
## Sonraki Adımlar

- [Java ile Birlikte Çalışma](java-interop.md) - Java sınıflarıyla çalışma
- [Lambda İfadeleri](lambda-expressions.md) - Fonksiyonel programlama
- [Örnekler](../examples/oop.md) - Nesne yönelimli örnekler
