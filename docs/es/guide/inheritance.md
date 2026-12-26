<!-- en: 5336e49af1 -->
# Herencia

Onion admite tanto la herencia de clases como la implementación de interfaces, lo que permite construir jerarquías de tipos.

<!-- en: 0fcb752b85 -->
## Extender clases

<!-- en: 0a4be6e101 -->
### Herencia básica

Usa `extends` para extender una clase padre:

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
### Llamar al constructor del padre

Los argumentos del constructor del padre se escriben en la cláusula `extends`, donde puedes usar los parámetros de la propia clase:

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
### Redefinir métodos

Las clases hijas pueden redefinir los métodos del padre:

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
## Implementar interfaces

<!-- en: d07627773d -->
### Una sola interfaz

Usa `conforms` para implementar una interfaz:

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
### Métodos por defecto

Un método de interfaz con cuerpo se compila como método por defecto de la JVM: las clases que implementan la interfaz lo heredan y pueden redefinirlo, y la llamada a través del tipo de la interfaz sigue siendo virtual. También sirven los cuerpos de expresión.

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

Una redefinición puede llamar al método por defecto que sustituye con `super.m()` (en Java, `Greeter.super.greet()`). Un método de la superclase con el mismo nombre tiene prioridad. Si dos interfaces dan métodos por defecto distintos, `super.m()` es ambiguo (E0006).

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
### Varias interfaces

Implementa varias interfaces con una lista separada por comas:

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
### Implementar en el acto

`new L { ... }` implementa una interfaz, o extiende una clase, allí donde se crea el objeto. Úsalo cuando la implementación haga falta una sola vez y una lambda no baste: varios métodos, o estado.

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

- El cuerpo contiene miembros `def`, `override def`, `val` y `var`. Son públicos, y todos los métodos tienen cuerpo.
- El cuerpo lee y asigna las variables locales que lo rodean, y usa los miembros privados de la clase que lo rodea.
- `this` es el objeto nuevo. Para llegar al objeto que lo rodea, dale antes un nombre: `val outer = this`.
- Una clase recibe los argumentos de su constructor: `new Thread("worker") { override def run(): void { ... } }`.
- Los argumentos de tipo salen del tipo esperado: `val it: Iterator[Int] = new Iterator { ... }`.
- El valor tiene el tipo `L`, así que un método que `L` no declara solo se ve dentro del cuerpo.
- Después de `if`, `while`, `foreach` o `match`, pon la expresión entre paréntesis; si no, su `{` inicia el bloque.
- Un campo no puede llamarse como una variable local que lo rodea (E0007). Un campo `protected` de una clase de otro paquete queda fuera de alcance (E0014).

Para una interfaz con un solo método abstracto, una lambda es más corta.

En cambio, una `{` seguida de parámetros y una flecha es una lambda: el último argumento del constructor. `new Handler("log") { event -> println(event) }` significa `new Handler("log", (event) -> println(event))`.

<!-- en: d0b831eebc -->
## Combinar herencia e interfaces

Usa a la vez `extends` (extender una clase) y `conforms` (implementar una interfaz):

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

Sintaxis:
```onion
class Child extends ParentClass conforms Interface1, Interface2 {
  // ...
}
```

<!-- en: a55d3abbb6 -->
## Patrón de delegación

<!-- en: d03ba2e55b -->
### La directiva forward

Usa `forward` para delegar los métodos de una interfaz en un miembro:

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

La directiva `forward` implementa automáticamente los métodos de la interfaz (`log`/`count`) pasando las llamadas al miembro `delegate`, así que `PrefixLogger` solo tiene que añadir su propio comportamiento.

<!-- en: 9534505a43 -->
### Delegar una interfaz genérica

`forward` también funciona con una **interfaz genérica con argumentos de tipo**, no solo con las no genéricas. Delega en un miembro `List[String]` y la clase cumple `List[String]` sin más:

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

Lo mismo vale para una **interfaz genérica definida por ti**: delega en un miembro `Container[Int]` y la clase implementa `Container[Int]`:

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
### Sustitución de tipos

Los objetos de una clase hija se pueden asignar a variables del tipo padre:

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
### Polimorfismo con interfaces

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
## Conceptos abstractos

<!-- en: d78e8cdfaf -->
### Nota sobre los métodos abstractos

El compilador comprueba al compilar que los métodos abstractos estén implementados. Las subclases concretas deben implementar los miembros abstractos o declararse `abstract`:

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
## Buenas prácticas de herencia

<!-- en: b5efaad03c -->
### Prefiere la composición a la herencia

Usa la delegación cuando sea posible:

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
### Mantén jerarquías poco profundas

Evita las cadenas de herencia largas:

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
### Redefine con coherencia

Al redefinir métodos, respeta el contrato del padre:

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
## Próximos pasos

- [Interoperabilidad con Java](java-interop.md) - Trabajar con clases de Java
- [Expresiones lambda](lambda-expressions.md) - Programación funcional
- [Ejemplos](../examples/oop.md) - Ejemplos orientados a objetos
