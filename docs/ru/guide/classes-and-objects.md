<!-- en: 338998e867 -->
# Классы и объекты

Onion — объектно-ориентированный язык с полной поддержкой классов, наследования и интерфейсов.

<!-- en: fa0ccdd31c -->
## Определение классов

<!-- en: 1e0ee94abc -->
### Простой класс

Класс определяется с помощью ключевого слова `class`:

```onion
class Person {
  val name: String
  var age: Int

  public:
    def this(n: String, a: Int) {
      this.name = n
      this.age = a
    }

    def greet: String = "Hello, I'm " + this.name
}
```

<!-- en: f0d329579c -->
### Создание объектов

Объекты создаются с помощью ключевого слова `new`:

```onion
val person: Person = new Person("Alice", 30)
println(person.greet())  // "Hello, I'm Alice"
```

<!-- en: 4d281c26a9 -->
## Первичные конструкторы

Краткий способ объявить класс: параметры после имени класса образуют первичный конструктор. Параметры `val`/`var` становятся открытыми полями (неизменяемыми или изменяемыми), которые заполняются автоматически. Обычные параметры существуют только в конструкторе: их могут читать аргументы суперкласса и инициализаторы полей, но не методы. Значения по умолчанию и именованные аргументы работают так же, как везде.

```onion
class Point(val x: Int, val y: Int) {
public:
  def dist(): Int { return this.x * this.x + this.y * this.y }
}

class Conf(val host: String = "localhost", var port: Int = 8080)

class Animal(val name: String)
class Dog(name: String, val breed: String) extends Animal(name)   // body-less is fine

val p = new Point(3, 4)        // p.x, p.y readable; p.x = 9 is an error (val)
val c = new Conf(port = 9090)  // host defaults to "localhost"
```

Поставьте `private`, `protected` или `internal` перед `val`/`var`, чтобы поле не было видно снаружи:

```onion
class Session(val user: String, private val key: String, private var hits: Int = 0) {
public:
  def touch(): Int { hits++; return hits }
}

val s = new Session("ann", "k1")
println(s.user)      // s.key is an error (E0014)
```

В классе с первичным конструктором можно объявить и другие конструкторы через `def this`; каждый из них **передаёт работу первичному** с помощью `: this(...)`. См. [Конструкторы](#constructors) ниже.

<!-- en: 6d56162552 -->
## Поля

<!-- en: 17cac7b0ec -->
### Поля экземпляра

Объявляйте поля экземпляра с `val` (неизменяемые) или `var` (изменяемые) и обращайтесь к ним через `this.field`:

```onion
class Counter {
  var count: Int

  public:
    def this {
      this.count = 0
    }

    def increment: void {
      this.count = this.count + 1
    }

    def getCount: Int = this.count
}
```

<!-- en: b63710411c -->
### Модификаторы доступа

Члены **по умолчанию закрыты**. Открытые члены отмечаются с помощью `public:`:

```onion
class BankAccount {
  var balance: Double  // Private (default)
  val accountNumber: String  // Private

  public:
    val owner: String  // Public

    def this(owner: String, initial: Double) {
      this.owner = owner
      this.balance = initial
      this.accountNumber = "UNKNOWN"
    }

    def deposit(amount: Double): void {  // Public method
      this.balance = this.balance + amount
    }

    def getBalance: Double = this.balance  // Public method
}
```

Член `internal` виден только в своём модуле, в каком бы разделе он ни был записан:

```onion
module app.core
class Cache {
  internal var hits: Int                  // any class of app.core reads and writes it
public:
  def this { hits = 0 }
  internal def reset(): void { hits = 0 } // not callable from another module: E0013
}
```

- Он компилируется в член с доступом уровня пакета, поэтому его может использовать и код Java из того же пакета.
- `internal class` можно назвать только в его модуле (в других местах — E0015).
- Член или класс Java без модификатора доступа подчиняется тому же правилу: он доступен из модуля, имя которого совпадает с именем пакета.

<!-- en: 2e56c3dcde -->
### Статические члены

Статические члены принадлежат классу, а не экземплярам:

```onion
class MathUtils {
  public:
    static val PI: Double = 3.14159

    static def square(x: Double): Double = x * x

    static def circleArea(radius: Double): Double = MathUtils::PI * radius * radius
}

// Access static members with ::
val pi: Double = MathUtils::PI
val area: Double = MathUtils::circleArea(5.0)
```

<!-- en: b6db85d169 -->
## Конструкторы

В Onion, как в Scala и Kotlin, есть первичный и вторичные конструкторы.

- **Первичный конструктор** — это список параметров после имени класса вместе с аргументами в `extends`. Здесь вызывается конструктор суперкласса, и здесь каждый параметр `val`/`var` сохраняется в своё поле.
- **Вторичный конструктор** — это `def this(...)` в теле класса. В классе с первичным конструктором каждый вторичный вызывает его через `: this(...)`, напрямую или через другой вторичный. Это правило гарантирует, что поле `val` первичного конструктора никогда не будет видно до инициализации, а суперкласс всегда создаётся так, как указано в `extends`.

```onion
class Point(val x: Int, val y: Int) {
public:
  def this(x: Int) : this(x, 0) { }      // secondary: delegates to the primary
  def this : this(0) { }                 // secondaries may chain
  def dist(): Int { return x * x + y * y }
}

val a = new Point(3, 4)
val b = new Point(3)                     // y == 0
val c = new Point()                      // x == 0, y == 0
```

Любой другой `def this` с параметрами в классе с первичным конструктором — ошибка (`E0087`).

<!-- en: 8b3a6bfaf1 -->
### Код, который выполняется при создании

`def this { ... }` без параметров рядом с первичным конструктором выполняется при каждом `new`:

```onion
class Grid(val rows: Int, val cols: Int, fill: (Int, Int) -> Int) {
  val cells: Int[][] = new Int[rows][cols]
public:
  def this {
    if rows < 1 { throw new IllegalArgumentException("rows: #{rows}") }
    foreach r in 0..<rows { foreach c in 0..<cols { cells[r][c] = fill(r, c) } }
  }
  def at(r: Int, c: Int): Int = cells[r][c]
}

println(new Grid(2, 3, (r, c) -> r * 10 + c).at(1, 2))   // 12
```

- Он выполняется после того, как сохранены параметры и отработали инициализаторы полей.
- Он читает все параметры первичного конструктора. Присваивание имени параметра `val`/`var` меняет поле.
- В классе он может быть только один. `throws` ставится перед телом, как у метода.
- `def this : this(0) { }`, который делегирует, остаётся обычным конструктором.

<!-- en: 71a1f4e000 -->
### Аргументы суперкласса

Аргументы конструктора суперкласса пишутся в `extends`, и только там. Вторичный конструктор передаёт их через первичный:

```onion
class Animal(val name: String)

class Dog(name: String, val breed: String) extends Animal(name) {
public:
  def this(name: String) : this(name, "mixed") { }
}
```

У класса без списка параметров, но с аргументами в `extends` есть первичный конструктор без параметров, который их передаёт, как в Kotlin и Scala:

```onion
class Rex extends Animal("Rex") { }      // new Rex().name == "Rex"
```

<!-- en: a237939e50 -->
### Классы без первичного конструктора

У класса без списка параметров и без аргументов в `extends` нет первичного конструктора. Его конструкторы `def this` неявно вызывают конструктор суперкласса без параметров и могут вызывать друг друга:

```onion
class Rectangle {
  val width: Int
  val height: Int
public:
  def this(w: Int, h: Int) {
    this.width = w
    this.height = h
  }
  def this(size: Int) : this(size, size) { }
  def this : this(0) { }
}
```

Такой класс не может передать аргументы суперклассу; если это нужно, напишите первичный конструктор. (Раньше для этого была форма `def this(x) : (x) { }`, но её больше нет; встретив её, компилятор укажет на `extends`.)

<!-- en: 6c16e968b3 -->
### Инициализаторы полей

Инициализаторы полей выполняются после того, как первичный конструктор сохранит свои параметры. Они могут читать все его параметры, с `val`/`var` или без них:

```onion
class Account(val opening: Int) {
public:
  var balance: Int = opening        // reads the field the primary just stored
  var history: List[Int] = [opening]
}

class Timer(seconds: Int) {
public:
  val millis: Long = seconds * 1000L   // reads the constructor's parameter
}
```

Они выполняются один раз, в первичном конструкторе, через какой бы конструктор ни прошёл `new`. Обычный параметр (без `val`/`var`) всё равно не является полем:

- Если его читает метод или `static`-инициализатор, это ошибка (`E0002`). Чтобы использовать его там, объявите его как `val` или `var`.
- В инициализаторе он имеет приоритет над одноимённым полем.
- Лямбда в инициализаторе сохраняет его значение и после завершения конструктора.

Тип поля можно опустить, если он назван в самом значении: `new T(...)`, литерал или `(e as T)`:

```onion
class Cache {
  val lock = new java.util.concurrent.locks.ReentrantLock()
  val seen = new java.util.HashSet[String]()
  var hits = 0
}
```

- Для любого другого значения, например вызова или литерала списка, тип нужен: `val history: List[Int] = []`.
- `new T(...)` даёт именно `T`. Чтобы сохранить более широкий тип, укажите его: `val seen: Set[String] = ...`.

<!-- en: bde9a8f719 -->
### Проверяемые исключения

Конструктор объявляет проверяемые исключения так же, как метод: с помощью `throws` перед телом. Onion их не проверяет, но вызывающий код на Java должен их перехватить или объявить.

```onion
import { java.io.IOException }

class Source(val path: String) {
public:
  def this(dir: String, name: String) : this(dir + "/" + name) throws IOException {
    if name == "" { throw new IOException("no name") }
  }
}
```

<!-- en: ceb863bd54 -->
### Чего нельзя делать в аргументах конструктора

Пока вычисляются аргументы такого вызова, объекта ещё нет, поэтому внутри `: this(...)` или `extends B(...)` нельзя читать ни `this`, ни поля (`E0090`); передайте параметр или константу. Замыкание в этом месте допустимо: оно захватывает `this` и выполняется позже. Два конструктора, вызывающие друг друга по кругу, отвергаются (`E0088`), а не переполняют стек при `new`. У записей и перечислений есть канонический конструктор, и объявить другой нельзя (`E0089`).

Запись может проверить свои компоненты в `def this` без параметров:

```onion
record Interval(lo: Int, hi: Int) {
public:
  def this {
    if lo > hi { throw new IllegalArgumentException("lo > hi") }
  }
}
```

- Он выполняется при каждом создании, включая `copy`, до сохранения компонентов.
- Компоненты в нём — это переменные. Присваивание меняет то, что будет сохранено.
- В нём нельзя писать `return`, и в записи он может быть только один (`E0089`).

Первичный конструктор всегда открыт. Класс, которому нужен закрытый конструктор (шаблон «фабричный метод»), не объявляет первичный и использует `def this` в разделе по умолчанию (закрытом).

<!-- en: f10f482f08 -->
## Методы

<!-- en: 8464c07e21 -->
### Методы экземпляра

Методы, которые работают с данными экземпляра:

```onion
class Circle {
  val radius: Double

  public:
    def this(r: Double) {
      this.radius = r
    }

    def area: Double = 3.14159 * this.radius * this.radius

    def circumference: Double = 2.0 * 3.14159 * this.radius
}

val circle: Circle = new Circle(5.0)
println("Area: " + circle.area())
```

<!-- en: 14768d1997 -->
### Перегрузка методов

Несколько методов с одним именем и разными параметрами:

```onion
class Printer {
  public:
    def print(value: Int): void {
      println("Int: " + value)
    }

    def print(value: String): void {
      println("String: " + value)
    }

    def print(value: Double): void {
      println("Double: " + value)
    }
}

val printer: Printer = new Printer
printer.print(42)
printer.print("Hello")
printer.print(3.14)
```

<!-- en: ab85b944a7 -->
### Геттеры и сеттеры

```onion
class Person {
  var name: String = ""
  var age: Int

  public:
    def getName: String = this.name

    def setName(name: String): void {
      this.name = name
    }

    def getAge: Int = this.age

    def setAge(age: Int): void {
      if age >= 0 {
        this.age = age
      }
    }
}
```

<!-- en: 3f4a46f79a -->
## Ссылка `this`

На текущий экземпляр указывает `this`:

```onion
import {
  javax.swing.JButton;
  java.awt.event.ActionEvent;
  java.awt.event.ActionListener;
}

class ButtonHandler conforms ActionListener {
  public:
    def actionPerformed(event: ActionEvent): void {
      val button: JButton = event.getSource() as JButton
      button.addActionListener(this)  // Reference to this instance
    }
}
```

`this` доступен только в контексте экземпляра; статические методы и поля не могут на него ссылаться.

Раньше Onion принимал `self` как другую запись `this`. Теперь она упразднена: `self` даёт ошибку E0117, а `onion migrate` её переписывает (см. [руководство по миграции](../migration/pre-1.0.md)).

<!-- en: 4610565bc0 -->
## Записи

Записи (`record`) — это краткие неизменяемые классы данных, для которых создаются `equals`, `hashCode`, `toString` и `copy`:

```onion
record Point(x: Int, y: Int)

val p = new Point(1, 2)
p.x()                       // component access (methods)
p.copy(y = 9)               // partial copy with named arguments
p.copy()                    // full clone
p.copy(5, 6)                // positional copy
```

Вместе с sealed-интерфейсами записи можно разбирать в `match`; у них могут быть параметры типа:

```onion
record Pair[A, B](first: A, second: B)

val p = new Pair[String, Integer]("gen", 9)
val (s, n) = p                 // destructuring declaration
p.copy(second = 42)            // named-argument copy
```

У записи, как у класса или перечисления, может быть тело `{ ... }` с методами: методами экземпляра, статическими фабриками, закрытыми вспомогательными методами и операторами. Методам доступны автоматически созданные методы чтения компонентов:

```onion
record Fraction(num: Int, den: Int) {
public:
  static def of(n: Int, d: Int): Fraction {
    val g = gcd(Math::abs(n), d)
    return new Fraction(n / g, d / g)
  }
  def plus(o: Fraction): Fraction =         // backs the `+` operator
    Fraction::of(num() * o.den() + o.num() * den(), den() * o.den())
  def toDouble(): Double = (num() as Double) / (den() as Double)
private:
  static def gcd(a: Int, b: Int): Int { ... }
}

val third = Fraction::of(1, 3)
val one = third + third + third            // exactly 1/1
```

В теле можно объявить и поля. `static val` — это константа типа записи, а поле экземпляра вычисляется из компонентов при создании записи:

```onion
record Circle(radius: Double) {
  val squared: Double = radius * radius      // private: before the first section
public:
  static val UNIT: Circle = new Circle(1.0)
  def area(): Double = squared * 3.14
}

println(Circle::UNIT.area())   // 3.14
```

В `==`, `toString`, `copy` и образцах участвуют только компоненты.

Тело не может переопределить метод чтения компонента: `def num(): Int` в `Fraction` даёт E0010. Переименуйте метод; перегрузка с параметрами, например `num(scale: Int)`, допустима.

<!-- en: 244abc2729 -->
## Обобщённые классы

У класса могут быть параметры типа в `[]`. Во всём теле параметр используется как обычный тип:

```onion
class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}
```

Конструктор выводит свои аргументы типа, поэтому в `new Box(...)` не нужен `[T]` («ромб»). Они выводятся из ожидаемого типа, если он есть, а иначе — из аргументов конструктора, как и при вызове обобщённого метода. Явные аргументы типа тоже работают, и все формы равнозначны:

```onion
val b: Box[String] = new Box("x")           // T inferred from the expected type
val n: Box[Integer] = new Box(9)            // T inferred as Integer
val b2: Box[String] = new Box[String]("y")  // explicit — same result
val b3 = new Box("z")                       // T inferred from the argument
```

Если типы аргументов различаются, выбирается общий для них тип — и в функции, и в конструкторе:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

def pick[T](a: T, b: T): T = a

val shape: Shape = pick(new Circle(1), new Square(2))   // T is Shape
val n: Double = pick(1, 2.5)                            // T is Double
// pick("a", 1)                                         // ERROR E0000: nothing in common
```

- Литерал списка или словаря подстраивается под другие аргументы: рядом с `Shape` литерал `[new Square(2)]` становится `List[Shape]`.
- Список в переменной сохраняет свой тип, поэтому подходить к нему должен другой аргумент.

Учитывается и лямбда, если типы её параметров указаны:

```onion
class Loader[K, V](val load: K -> V) {}
val lengths = new Loader((k: String) -> k.length())     // Loader[String, Int]
```

Для вывода по аргументам каждый параметр типа должен определяться каким-нибудь аргументом. Если определить его нечем, обобщённый тип без аргументов отвергается; укажите ожидаемый тип или явные аргументы типа:

```onion
class Empty[T] { public: def this {} }

// val bad = new Empty()    // ERROR E0066: raw generic type Empty — nothing to
                            // infer T from; write `new Empty[String]()` or
                            // annotate the target
```

Аргументы типа инвариантны (`Box[Dog]` — это не `Box[Animal]`); см. [Переменные и типы](variables-and-types.md#generic-types-java-generics).

<!-- en: 1976b78634 -->
## Перегрузка операторов

Бинарные операторы вызывают методы с условленными именами у левого операнда (как в Kotlin): `a + b` вызывает `a.plus(b)`, и точно так же `-` → `minus`, `*` → `times`, `/` → `div`, `%` → `rem`. Составное присваивание (`a += b`) использует тот же метод. Если участвует `String`, `+` остаётся конкатенацией, а для чисел сохраняется обычная арифметика примитивных типов.

```onion
class Vec {
  val x: Int
  val y: Int
public:
  def this(x: Int, y: Int) { this.x = x; this.y = y }
  def plus(o: Vec): Vec { return new Vec(this.x + o.x, this.y + o.y) }
  def times(k: Int): Vec { return new Vec(this.x * k, this.y * k) }
}

val v = new Vec(1, 2) + new Vec(3, 4)   // Vec(4, 6)
val w = new Vec(1, 2) * 3               // Vec(3, 6)
```

Унарный `-a` вызывает `a.negate()`.

<!-- en: 9c2499c1cf -->
### Деньги и большие числа

У `BigDecimal` и `BigInteger` эти операторы есть без отдельного импорта:

```onion
import { java.math.BigDecimal }

val price = new BigDecimal("19.99")
var total = price * 3 + new BigDecimal("4.50")   // 64.47, exactly
total -= new BigDecimal("0.47")
println(-total / 7)                              // -9.142857142857142857142857142857143
```

- Другой операнд — того же типа, `Int` или `Long`. `Double` даёт E0001: он не точен.
- `/` для `BigDecimal` сохраняет 34 значащие цифры, а ровно половину округляет до чётной цифры. Чтобы выбрать самому, вызовите `a.divide(b, 2, RoundingMode::HALF_UP)`.
- `==`, как и `equals`, сравнивает и число знаков после запятой: `1.0` не равно `1.00`. Используйте `a.compareTo(b) == 0`.

<!-- en: 60d92cf7d1 -->
## Перечисления

Перечисления компилируются в обычные перечисления JVM. У констант есть `name()` / `ordinal()`; `values()` и `valueOf(String)` работают как в Java. С параметрами, как у записи, перечисление хранит данные: каждый параметр становится final-полем с методом чтения, а константы передают аргументы конструктора.

```onion
enum Color { RED, GREEN, BLUE }

enum Planet(mass: Double) {
  MERCURY(3.3e23),
  EARTH(5.97e24)
}

println("" + Planet::EARTH.mass())
foreach p: Planet in Planet::values() {
  println(p.name() + " = " + p.mass())
}
Planet::valueOf("EARTH")     // works with java.lang.Enum.valueOf
```

После списка констант перечисление может объявить методы в разделах доступа: методам экземпляра доступны данные константы, статическим — `values()`. Там же работает `static val`; он получает значение после констант:

```onion
enum Planet(mass: Double) {
  MERCURY(3.3e23),
  EARTH(5.97e24)
public:
  def heavierThan(other: Planet): Boolean {
    return this.mass() > other.mass()
  }
}
```

<!-- en: deb8787400 -->
### Алгебраические типы данных (варианты с `case`)

С ключевым словом `case` у каждого варианта могут быть **собственные** поля. Перечисление становится полноценной суммой произведений, и для алгебраического типа данных больше не нужно вручную писать `sealed interface` и набор `record`:

```onion
enum Shape {
  case Circle(radius: Double)
  case Square(side: Double)
  case Origin
public:
  def area(): Double = this match {
    case c: Circle => c.radius() * c.radius() * 3.14
    case s: Square => s.side() * s.side()
    case o: Origin => 0.0
  }
}

val c: Shape = new Circle(2.0)
c.area()                      // 12.56
```

У варианта с данными (`case Circle(radius: Double)`) есть типизированные поля с методами чтения; одиночный вариант (`case Origin`) полей не имеет и записывается как `new Origin()`. Перечисление преобразуется в `sealed interface` с одним `record` на вариант, поэтому проверка полноты (`E0042`) и разбор в `match` достаются даром.

Вариант можно записать и с именем его enum: `new Shape.Circle(2.0)`, `case Shape.Circle(r) =>`. Оба имени означают один и тот же класс.

Перечисление с `case` — это sealed-иерархия, а не `java.lang.Enum`, поэтому у него нет `values()`/`valueOf()`/`ordinal()`. Если они нужны, используйте форму с константами, описанную выше.

Поскольку это sealed-иерархия, у перечисления с `case` могут быть параметры типа, и так можно выразить типы вроде `Option`:

```onion
enum Opt[T] {
  case Some(value: T)
  case Nothing
}

def describe(o: Opt[String]): String = o match {
  case s: Some => "some: " + s.value()   // s is a Some[String] here
  case n: Nothing => "none"
}
```

Параметры переходят к созданному интерфейсу и к записи каждого варианта, а образец типа восстанавливает аргумент типа проверяемого значения: `Some` из `Opt[String]` даёт `Some[String]`, поэтому `s.value()` — это `String`, а не просто `T`. У формы с константами параметров типа быть не может: она компилируется в `java.lang.Enum`, а JVM не позволяет ему быть обобщённым.

<!-- en: 19cedbd737 -->
### Вариант, которому нужны собственные части

В строке `case` не может быть ни тела, ни `derive!`, ни `from`. Если варианту нужен метод, предикат с проверкой при сборке, собственное кодирование в JSON или разбор регулярным выражением, уберите `case` и объявите рядом с перечислением `record`, связанный с ним через `conforms`:

```onion
enum Msg {
  case Ping(id: Int)
  case Pong(id: Int)
}

record Pang(id: Int) derive!(Json) conforms Msg {   // derive!/from go before conforms
public:
  static def idIsKept(): Boolean
    ensures result
    = new Pang(3).id() == 3
  def label(): String = "pang " + id()   // methods go under public:
}

def kind(m: Msg): String = m match {
  case p: Ping => "ping"
  case p: Pong => "pong"
  case p: Pang => Pang::toJson(p)   // leave this out and match reports E0042
}
```

Запись входит в sealed-набор перечисления, поэтому `match` всё равно должен её учитывать. Для обобщённого перечисления повторите параметры типа с обеих сторон: `record Some[T](value: T) conforms Opt[T]`.

<!-- en: 3bf4439c99 -->
## Вложенные типы

В теле класса, записи или перечисления можно объявлять типы: `class`, `record`, `interface` или `enum`.

```onion
class Parser {
  record Pending(name: String, at: Int)      // before the first section: private

public:
  final class Result {
    val count: Int
  public:
    def this(count: Int) { this.count = count }
  }
  enum Mode { STRICT, LOOSE }

  static def run(mode: Mode): Result = new Result(new Pending("x", 1).at())
}

val r: Parser.Result = Parser::run(Parser.Mode::STRICT)
```

- **Имя.** Внутри внешнего типа используйте простое имя (`Result`). Снаружи — полное (`Parser.Result`).
- **Нет внешнего экземпляра.** Вложенный тип похож на `static`-вложенный класс Java. Он не видит полей и параметров типа внешнего типа.
- **Доступ.** Его определяет раздел. Вложенный тип в разделе `private:` или до первого раздела можно назвать только внутри самого внешнего типа, который его содержит (иначе E0015).
- **Члены внешнего типа.** Его статические члены пишутся с именем типа (`Parser::run(...)`). Член `private` закрыт для всех, кроме собственного типа: внешний и вложенный типы не видят закрытых членов друг друга.
- **Глубина.** Вложенные типы сами могут объявлять вложенные типы (`A.B.C`).
- **Перечисления с case.** Варианты вложенного `case`-перечисления стоят рядом с ним: вместе с `Draw.Shape` есть `Draw.Circle`.
- **Java.** Имя в JVM — `Parser$Result`; в коде на Java пишется `Parser.Result`.

В теле интерфейса или трейта тоже можно объявлять типы. Они открыты и стоят между методами:

```onion
sealed interface Res[T, E] {
  record Ok[T, E](value: T) conforms Res[T, E]
  record Err[T, E](error: E) conforms Res[T, E]
  def isOk(): Boolean = this is Ok
}

val r: Res[Int, String] = new Res.Ok[Int, String](3)
```

<!-- en: de84845990 -->
## Что дальше

- [Наследование](inheritance.md) - Расширение классов и реализация интерфейсов
- [Взаимодействие с Java](java-interop.md) - Работа с классами Java
- [Примеры](../examples/oop.md) - Объектно-ориентированные примеры
