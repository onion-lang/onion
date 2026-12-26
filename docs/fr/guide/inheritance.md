<!-- en: 5336e49af1 -->
# Héritage

Onion prend en charge l'héritage de classes et l'implémentation d'interfaces, ce qui permet de construire des hiérarchies de types.

<!-- en: 0fcb752b85 -->
## Étendre des classes

<!-- en: 0a4be6e101 -->
### Héritage simple

Utilisez `extends` pour étendre une classe parente :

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
### Appeler le constructeur parent

Les arguments du constructeur parent s'écrivent dans la clause `extends`, où vous pouvez utiliser les paramètres de la classe elle-même :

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
### Redéfinition de méthodes

Les classes filles peuvent redéfinir les méthodes du parent :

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
## Implémenter des interfaces

<!-- en: d07627773d -->
### Une seule interface

Utilisez `conforms` pour implémenter une interface :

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
### Méthodes par défaut

Une méthode d'interface dotée d'un corps est compilée en méthode par défaut de la JVM : les classes qui implémentent l'interface en héritent et peuvent la redéfinir, et l'appel par le type de l'interface reste virtuel. Les corps d'expression conviennent aussi.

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

Une redéfinition peut appeler la méthode par défaut qu'elle remplace avec `super.m()` (en Java, `Greeter.super.greet()`). Une méthode de la superclasse portant le même nom l'emporte. Si deux interfaces fournissent des méthodes par défaut différentes, `super.m()` est ambigu (E0006).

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
### Plusieurs interfaces

Implémentez plusieurs interfaces avec une liste séparée par des virgules :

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
### Implémenter sur place

`new L { ... }` implémente une interface, ou étend une classe, à l'endroit où l'objet est créé. Utilisez cette forme quand l'implémentation ne sert qu'une fois et qu'une lambda ne suffit pas : plusieurs méthodes, ou un état.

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

- Le corps contient des membres `def`, `override def`, `val` et `var`. Ils sont publics, et chaque méthode a un corps.
- Le corps lit et modifie les variables locales qui l'entourent, et utilise les membres privés de la classe qui l'entoure.
- `this` est le nouvel objet. Pour atteindre l'objet qui l'entoure, donnez-lui d'abord un nom : `val outer = this`.
- Une classe reçoit les arguments de son constructeur : `new Thread("worker") { override def run(): void { ... } }`.
- Les arguments de type viennent du type attendu : `val it: Iterator[Int] = new Iterator { ... }`.
- La valeur a le type `L` : une méthode que `L` ne déclare pas n'est donc visible que dans le corps.
- Après `if`, `while`, `foreach` ou `match`, mettez l'expression entre parenthèses ; sinon, son `{` ouvre le bloc.
- Un champ ne peut pas porter le nom d'une variable locale qui l'entoure (E0007). Un champ `protected` d'une classe d'un autre paquet est hors de portée (E0014).

Pour une interface à une seule méthode abstraite, une lambda est plus courte.

En revanche, une `{` suivie de paramètres et d'une flèche est une lambda : le dernier argument du constructeur. `new Handler("log") { event -> println(event) }` signifie `new Handler("log", (event) -> println(event))`.

<!-- en: d0b831eebc -->
## Combiner héritage et interfaces

Utilisez à la fois `extends` (étendre une classe) et `conforms` (implémenter une interface) :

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

Syntaxe :
```onion
class Child extends ParentClass conforms Interface1, Interface2 {
  // ...
}
```

<!-- en: a55d3abbb6 -->
## Patron de délégation

<!-- en: d03ba2e55b -->
### La directive forward

Utilisez `forward` pour déléguer les méthodes d'une interface à un membre :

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

La directive `forward` implémente automatiquement les méthodes de l'interface (`log`/`count`) en transmettant les appels au membre `delegate` ; `PrefixLogger` n'a donc qu'à ajouter son propre comportement.

<!-- en: 9534505a43 -->
### Déléguer une interface générique

`forward` fonctionne aussi avec une **interface générique munie d'arguments de type**, et pas seulement avec les interfaces non génériques. Déléguez à un membre `List[String]`, et la classe satisfait `List[String]` sans rien d'autre :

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

Il en va de même pour une **interface générique que vous définissez** : déléguez à un membre `Container[Int]`, et la classe implémente `Container[Int]` :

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
## Polymorphisme

<!-- en: 05bab37ed8 -->
### Substitution de types

Les objets d'une classe fille peuvent être affectés à des variables du type parent :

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
### Polymorphisme par interface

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
## Notions abstraites

<!-- en: d78e8cdfaf -->
### À propos des méthodes abstraites

Le compilateur vérifie à la compilation que les méthodes abstraites sont implémentées. Les sous-classes concrètes doivent implémenter les membres abstraits ou être déclarées `abstract` :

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
## Bonnes pratiques d'héritage

<!-- en: b5efaad03c -->
### Préférer la composition à l'héritage

Utilisez la délégation quand c'est possible :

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
### Garder des hiérarchies peu profondes

Évitez les longues chaînes d'héritage :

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
### Redéfinir de façon cohérente

Quand vous redéfinissez des méthodes, respectez le contrat du parent :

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
## Étapes suivantes

- [Interopérabilité avec Java](java-interop.md) - Travailler avec des classes Java
- [Expressions lambda](lambda-expressions.md) - Programmation fonctionnelle
- [Exemples](../examples/oop.md) - Exemples orientés objet
