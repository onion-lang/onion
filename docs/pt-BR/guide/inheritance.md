<!-- en: 5336e49af1 -->
# Herança

Onion oferece tanto herança de classes quanto implementação de interfaces, o que permite construir hierarquias de tipos.

<!-- en: 0fcb752b85 -->
## Estendendo classes

<!-- en: 0a4be6e101 -->
### Herança básica

Use `extends` para estender uma classe pai:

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
### Chamando o construtor do pai

Os argumentos do construtor do pai ficam na cláusula `extends`, onde você pode usar os parâmetros da própria classe:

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
### Sobrescrita de métodos

As classes filhas podem sobrescrever os métodos do pai:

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
## Implementando interfaces

<!-- en: d07627773d -->
### Uma interface

Use `conforms` para implementar uma interface:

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
### Métodos padrão

Um método de interface com corpo é compilado como método padrão da JVM: as classes que implementam a interface o herdam e podem sobrescrevê-lo, e a chamada pelo tipo da interface continua virtual. Corpos de expressão também funcionam.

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

Uma sobrescrita pode chamar o método padrão que ela substitui com `super.m()` (em Java, `Greeter.super.greet()`). Um método da superclasse com o mesmo nome tem prioridade. Se duas interfaces dão métodos padrão diferentes, `super.m()` é ambíguo (E0006).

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
### Várias interfaces

Implemente várias interfaces com uma lista separada por vírgulas:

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
### Implementando na hora

`new L { ... }` implementa uma interface, ou estende uma classe, no lugar em que o objeto é criado. Use quando a implementação é necessária uma única vez e uma lambda não basta: vários métodos, ou estado.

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

- O corpo contém membros `def`, `override def`, `val` e `var`. Eles são públicos, e todo método tem corpo.
- O corpo lê e altera as variáveis locais ao redor e usa os membros privados da classe ao redor.
- `this` é o objeto novo. Para alcançar o objeto ao redor, dê um nome a ele antes: `val outer = this`.
- Uma classe recebe os argumentos do construtor: `new Thread("worker") { override def run(): void { ... } }`.
- Os argumentos de tipo vêm do tipo esperado: `val it: Iterator[Int] = new Iterator { ... }`.
- O valor tem o tipo `L`, então um método que `L` não declara só é visível dentro do corpo.
- Depois de `if`, `while`, `foreach` ou `match`, coloque a expressão entre parênteses; caso contrário, o `{` dela inicia o bloco.
- Um campo não pode ter o nome de uma variável local ao redor (E0007). Um campo `protected` de uma classe de outro pacote fica fora de alcance (E0014).

Para uma interface com um único método abstrato, uma lambda é mais curta.

Já uma `{` seguida de parâmetros e uma seta é uma lambda: o último argumento do construtor. `new Handler("log") { event -> println(event) }` significa `new Handler("log", (event) -> println(event))`.

<!-- en: d0b831eebc -->
## Combinando herança e interfaces

Use `extends` (estender uma classe) e `conforms` (implementar uma interface) juntos:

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

Sintaxe:
```onion
class Child extends ParentClass conforms Interface1, Interface2 {
  // ...
}
```

<!-- en: a55d3abbb6 -->
## Padrão de delegação

<!-- en: d03ba2e55b -->
### A diretiva forward

Use `forward` para delegar os métodos de uma interface a um membro:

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

A diretiva `forward` implementa automaticamente os métodos da interface (`log`/`count`), repassando as chamadas ao membro `delegate`. Assim, `PrefixLogger` só precisa acrescentar o próprio comportamento.

<!-- en: 9534505a43 -->
### Delegando uma interface genérica

`forward` também funciona com uma **interface genérica com argumentos de tipo**, não só com as não genéricas. Delegue a um membro `List[String]` e a classe atende a `List[String]` sem mais nada:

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

O mesmo vale para uma **interface genérica definida por você**: delegue a um membro `Container[Int]` e a classe implementa `Container[Int]`:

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
### Substituição de tipos

Objetos de uma classe filha podem ser atribuídos a variáveis do tipo pai:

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
### Polimorfismo com interfaces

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
## Conceitos abstratos

<!-- en: d78e8cdfaf -->
### Nota sobre métodos abstratos

O compilador verifica, na compilação, se os métodos abstratos foram implementados. Subclasses concretas precisam implementar os membros abstratos ou ser declaradas `abstract`:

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
## Boas práticas de herança

<!-- en: b5efaad03c -->
### Prefira composição a herança

Use delegação sempre que possível:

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
### Mantenha hierarquias rasas

Evite cadeias de herança profundas:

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
### Sobrescreva com coerência

Ao sobrescrever métodos, respeite o contrato do pai:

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
## Próximos passos

- [Interoperabilidade com Java](java-interop.md) - Trabalhando com classes Java
- [Expressões lambda](lambda-expressions.md) - Programação funcional
- [Exemplos](../examples/oop.md) - Exemplos orientados a objetos
