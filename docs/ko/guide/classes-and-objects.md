<!-- en: 338998e867 -->
# 클래스와 객체

Onion은 클래스, 상속, 인터페이스를 완전히 지원하는 객체 지향 언어입니다.

<!-- en: fa0ccdd31c -->
## 클래스 정의

<!-- en: 1e0ee94abc -->
### 기본 클래스

클래스는 `class` 키워드로 정의합니다.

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
### 객체 만들기

객체는 `new` 키워드로 만듭니다.

```onion
val person: Person = new Person("Alice", 30)
println(person.greet())  // "Hello, I'm Alice"
```

<!-- en: 4d281c26a9 -->
## 주 생성자

클래스를 간결하게 선언하는 방법입니다. 클래스 이름 뒤의 매개변수가 주 생성자가 됩니다. `val`/`var` 매개변수는 자동으로 값이 대입되는 공개 필드(불변/가변)가 됩니다. 아무것도 붙지 않은 매개변수는 생성자 안에만 있습니다. 상위 클래스에 넘기는 인자와 필드 초기화식은 이를 읽을 수 있지만 메서드는 읽을 수 없습니다. 기본값과 이름 붙인 인자는 다른 곳과 똑같이 동작합니다.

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

필드를 밖에서 보이지 않게 하려면 `val`/`var` 앞에 `private`, `protected`, `internal`을 쓰세요.

```onion
class Session(val user: String, private val key: String, private var hits: Int = 0) {
public:
  def touch(): Int { hits++; return hits }
}

val s = new Session("ann", "k1")
println(s.user)      // s.key is an error (E0014)
```

주 생성자가 있는 클래스도 `def this`로 생성자를 더 선언할 수 있으며, 각각은 `: this(...)`로 **주 생성자에 위임합니다**. 아래의 [생성자](#constructors)를 참고하세요.

<!-- en: 6d56162552 -->
## 필드

<!-- en: 17cac7b0ec -->
### 인스턴스 필드

인스턴스 필드는 `val`(불변) 또는 `var`(가변)로 선언하고 `this.field`로 접근합니다.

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
### 접근 제한자

멤버는 **기본적으로 비공개**입니다. 공개 멤버에는 `public:`을 씁니다.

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

`internal` 멤버는 어느 구역에 있든 자기 모듈 안에서만 보입니다.

```onion
module app.core
class Cache {
  internal var hits: Int                  // any class of app.core reads and writes it
public:
  def this { hits = 0 }
  internal def reset(): void { hits = 0 } // not callable from another module: E0013
}
```

- 패키지 전용 멤버로 컴파일되므로 같은 패키지의 Java 코드도 쓸 수 있습니다.
- `internal class`는 자기 모듈 안에서만 이름을 쓸 수 있습니다(다른 곳에서는 E0015).
- 접근 제한자가 없는 Java 멤버나 클래스도 같은 규칙을 따릅니다. 패키지와 이름이 같은 모듈에서 쓸 수 있습니다.

<!-- en: 2e56c3dcde -->
### 정적 멤버

정적 멤버는 인스턴스가 아니라 클래스에 속합니다.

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
## 생성자

Onion의 생성자는 Scala나 Kotlin처럼 주 생성자와 보조 생성자로 나뉩니다.

- **주 생성자**는 클래스 이름 뒤의 매개변수 목록과 `extends` 절의 인자로 이루어집니다. 상위 클래스의 생성자가 여기서 호출되고, 모든 `val`/`var` 매개변수가 여기서 필드에 저장됩니다.
- **보조 생성자**는 클래스 본문의 `def this(...)`입니다. 주 생성자가 있는 클래스에서는 모든 보조 생성자가 `: this(...)`로 직접, 또는 다른 보조 생성자를 거쳐 주 생성자에 위임합니다. 이 규칙 덕분에 주 생성자의 `val` 필드가 초기화되지 않은 채로 보이는 일이 없고, 상위 클래스는 언제나 `extends` 절에 적힌 대로 만들어집니다.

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

주 생성자가 있는 클래스에서 매개변수가 있는 그 밖의 `def this`는 모두 오류입니다(`E0087`).

<!-- en: 8b3a6bfaf1 -->
### 생성할 때 실행되는 코드

주 생성자와 함께 쓴 매개변수 없는 `def this { ... }`는 `new`를 할 때마다 실행됩니다.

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

- 매개변수가 저장되고 필드 초기화 식이 실행된 뒤에 실행됩니다.
- 주 생성자의 모든 매개변수를 읽을 수 있습니다. `val`/`var` 매개변수의 이름에 대입하면 그 필드가 바뀝니다.
- 클래스마다 하나까지만 둘 수 있습니다. `throws`는 메서드처럼 본문 앞에 씁니다.
- 위임하는 `def this : this(0) { }`는 그대로 보통 생성자입니다.

<!-- en: 71a1f4e000 -->
### 상위 클래스에 넘기는 인자

상위 클래스 생성자의 인자는 `extends` 절에, 그리고 거기에만 씁니다. 보조 생성자는 주 생성자에 위임해서 이를 전달합니다.

```onion
class Animal(val name: String)

class Dog(name: String, val breed: String) extends Animal(name) {
public:
  def this(name: String) : this(name, "mixed") { }
}
```

매개변수 목록은 없지만 `extends`에 인자가 있는 클래스에는 그 인자를 전달하는 매개변수 없는 주 생성자가 생깁니다. Kotlin과 Scala에서도 같습니다.

```onion
class Rex extends Animal("Rex") { }      // new Rex().name == "Rex"
```

<!-- en: a237939e50 -->
### 주 생성자가 없는 클래스

매개변수 목록도 `extends`의 인자도 없는 클래스에는 주 생성자가 없습니다. 이런 클래스의 `def this` 생성자는 상위 클래스의 매개변수 없는 생성자를 암묵적으로 호출하며, 서로에게 위임할 수도 있습니다.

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

이런 클래스는 상위 클래스에 인자를 넘길 수 없습니다. 필요하면 주 생성자를 쓰세요. (예전에는 `def this(x) : (x) { }`라는 형식이 있었지만 지금은 없습니다. 컴파일러가 이를 만나면 `extends` 절을 안내합니다.)

<!-- en: 6c16e968b3 -->
### 필드 초기화식

필드 초기화식은 주 생성자가 매개변수를 저장한 뒤에 실행됩니다. `val`/`var`가 붙었든 아니든 주 생성자의 모든 매개변수를 읽을 수 있습니다.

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

`new`가 어떤 생성자를 거쳤든 주 생성자에서 한 번 실행됩니다. `val`/`var`가 없는 매개변수는 여전히 필드가 아닙니다:

- 메서드나 `static` 초기화식에서 읽으면 오류입니다(`E0002`). 거기서 쓰려면 `val`이나 `var`로 선언하세요.
- 초기화식 안에서는 같은 이름의 필드보다 우선합니다.
- 초기화식 안의 람다는 생성자가 끝난 뒤에도 그 값을 유지합니다.

값이 타입을 드러내면 필드의 타입을 생략할 수 있습니다. `new T(...)`, 리터럴, `(e as T)`가 그렇습니다.

```onion
class Cache {
  val lock = new java.util.concurrent.locks.ReentrantLock()
  val seen = new java.util.HashSet[String]()
  var hits = 0
}
```

- 호출이나 리스트 리터럴 같은 다른 값에는 타입이 필요합니다: `val history: List[Int] = []`.
- `new T(...)`의 타입은 정확히 `T`입니다. 더 넓은 타입으로 두려면 타입을 쓰세요: `val seen: Set[String] = ...`.

<!-- en: bde9a8f719 -->
### 검사 예외

생성자는 메서드처럼 본문 앞에 `throws`를 써서 던지는 검사 예외를 선언합니다. Onion은 이를 검사하지 않지만, Java에서 호출할 때는 잡거나 선언해야 합니다.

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
### 생성자의 인자에서 할 수 없는 일

위임 인자를 평가하는 동안에는 객체가 아직 없으므로, `: this(...)`나 `extends B(...)` 안에서는 `this`도 필드도 읽을 수 없습니다(`E0090`). 대신 매개변수나 상수를 넘기세요. 그 자리의 클로저는 괜찮습니다. `this`를 캡처하고 나중에 실행되기 때문입니다. 두 생성자가 서로에게 순환해서 위임하면 `new`에서 스택이 넘치도록 두지 않고 거부합니다(`E0088`). 레코드와 enum에는 정해진 표준 생성자가 있어 다른 생성자를 선언할 수 없습니다(`E0089`).

레코드는 매개변수 없는 `def this`에서 구성 요소를 검사할 수 있습니다.

```onion
record Interval(lo: Int, hi: Int) {
public:
  def this {
    if lo > hi { throw new IllegalArgumentException("lo > hi") }
  }
}
```

- `copy`를 포함해 만들어질 때마다, 구성 요소가 저장되기 전에 실행됩니다.
- 구성 요소를 변수로 봅니다. 값을 대입하면 저장되는 값이 바뀝니다.
- `return`을 쓸 수 없고, 레코드 하나에 하나만 둘 수 있습니다(`E0089`).

주 생성자는 항상 공개입니다. 비공개 생성자가 필요한 클래스(팩토리 메서드 패턴)는 주 생성자를 선언하지 않고 기본(비공개) 구역에서 `def this`를 씁니다.

<!-- en: f10f482f08 -->
## 메서드

<!-- en: 8464c07e21 -->
### 인스턴스 메서드

인스턴스의 데이터를 다루는 메서드입니다.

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
### 메서드 오버로딩

이름은 같고 매개변수가 다른 메서드들입니다.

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
### 게터와 세터 메서드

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
## `this` 참조

현재 인스턴스는 `this`로 가리킵니다.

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

`this`는 인스턴스 문맥에서만 쓸 수 있습니다. 정적 메서드와 정적 필드에서는 참조할 수 없습니다.

예전 Onion은 `this` 대신 `self`도 받아들였습니다. 이제는 폐지되어 `self`는 오류 E0117이며, `onion migrate`가 고쳐 줍니다([마이그레이션 가이드](../migration/pre-1.0.md) 참고).

<!-- en: 4610565bc0 -->
## 레코드

레코드는 `equals`, `hashCode`, `toString`, `copy`가 자동으로 만들어지는 간결한 불변 데이터 클래스입니다.

```onion
record Point(x: Int, y: Int)

val p = new Point(1, 2)
p.x()                       // component access (methods)
p.copy(y = 9)               // partial copy with named arguments
p.copy()                    // full clone
p.copy(5, 6)                // positional copy
```

레코드는 sealed 인터페이스와 함께 쓰면 `match` 패턴 매칭에 쓸 수 있고, 타입 매개변수도 받습니다.

```onion
record Pair[A, B](first: A, second: B)

val p = new Pair[String, Integer]("gen", 9)
val (s, n) = p                 // destructuring declaration
p.copy(second = 42)            // named-argument copy
```

레코드도 클래스나 enum처럼 메서드가 담긴 `{ ... }` 본문을 가질 수 있습니다. 인스턴스 메서드, 정적 팩토리, 비공개 도우미, 연산자 메서드를 넣을 수 있습니다. 이 메서드들은 자동으로 만들어진 구성 요소 접근자를 쓸 수 있습니다.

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

본문에는 필드도 선언할 수 있습니다. `static val`은 그 레코드 타입의 상수이고, 인스턴스 필드는 레코드를 만들 때 구성 요소에서 계산됩니다.

```onion
record Circle(radius: Double) {
  val squared: Double = radius * radius      // private: before the first section
public:
  static val UNIT: Circle = new Circle(1.0)
  def area(): Double = squared * 3.14
}

println(Circle::UNIT.area())   // 3.14
```

`==`, `toString`, `copy`, 패턴에는 구성 요소만 관여합니다.

본문에서 구성 요소의 접근자를 다시 정의할 수 없습니다. `Fraction`에서 `def num(): Int`는 E0010입니다. 메서드 이름을 바꾸세요. `num(scale: Int)`처럼 매개변수가 있는 오버로드는 괜찮습니다.

<!-- en: 244abc2729 -->
## 제네릭 클래스

클래스는 `[]` 안에 타입 매개변수를 받을 수 있습니다. 매개변수는 본문 전체에서 보통 타입처럼 쓸 수 있습니다.

```onion
class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}
```

생성자는 타입 인자를 추론하므로 `new Box(...)`에 `[T]`가 필요 없습니다(“다이아몬드”). 기대 타입이 있으면 거기서, 없으면 생성자 인자에서 추론합니다. 제네릭 메서드 호출이 인자에서 추론하는 것과 같습니다. 타입 인자를 직접 써도 되며, 모든 형식이 같은 뜻입니다.

```onion
val b: Box[String] = new Box("x")           // T inferred from the expected type
val n: Box[Integer] = new Box(9)            // T inferred as Integer
val b2: Box[String] = new Box[String]("y")  // explicit — same result
val b3 = new Box("z")                       // T inferred from the argument
```

인자의 타입이 서로 다르면 공통된 타입으로 정해집니다. 함수도 생성자도 같습니다.

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

def pick[T](a: T, b: T): T = a

val shape: Shape = pick(new Circle(1), new Square(2))   // T is Shape
val n: Double = pick(1, 2.5)                            // T is Double
// pick("a", 1)                                         // ERROR E0000: nothing in common
```

- 리스트나 맵 리터럴은 다른 인자에 맞춰집니다. `[new Square(2)]` 옆에 `Shape`가 있으면 `List[Shape]`가 됩니다.
- 변수에 든 리스트는 자기 타입을 유지하므로 다른 인자가 거기에 맞아야 합니다.

매개변수 타입을 선언한 람다도 추론에 쓰입니다.

```onion
class Loader[K, V](val load: K -> V) {}
val lengths = new Loader((k: String) -> k.length())     // Loader[String, Int]
```

인자로 추론하려면 모든 타입 매개변수가 어떤 인자로든 정해져야 합니다. 정할 것이 없으면 타입 인자 없는 제네릭은 여전히 거부됩니다. 기대 타입이나 타입 인자를 직접 쓰세요.

```onion
class Empty[T] { public: def this {} }

// val bad = new Empty()    // ERROR E0066: raw generic type Empty — nothing to
                            // infer T from; write `new Empty[String]()` or
                            // annotate the target
```

타입 인자는 무공변입니다(`Box[Dog]`는 `Box[Animal]`이 아닙니다). [변수와 타입](variables-and-types.md#generic-types-java-generics)을 참고하세요.

<!-- en: 1976b78634 -->
## 연산자 오버로딩

이항 연산자는 왼쪽 피연산자의 정해진 이름의 메서드를 호출합니다(Kotlin과 비슷합니다). `a + b`는 `a.plus(b)`를 호출하고, 마찬가지로 `-` → `minus`, `*` → `times`, `/` → `div`, `%` → `rem`입니다. 복합 대입(`a += b`)도 같은 메서드를 씁니다. `String`이 끼어 있으면 `+`는 언제나 문자열 연결이고, 숫자 피연산자는 기본 타입 산술을 그대로 씁니다.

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

단항 `-a`는 `a.negate()`를 호출합니다.

<!-- en: 9c2499c1cf -->
### 금액과 큰 수

`BigDecimal`과 `BigInteger`에서는 따로 임포트하지 않아도 이 연산자들을 쓸 수 있습니다.

```onion
import { java.math.BigDecimal }

val price = new BigDecimal("19.99")
var total = price * 3 + new BigDecimal("4.50")   // 64.47, exactly
total -= new BigDecimal("0.47")
println(-total / 7)                              // -9.142857142857142857142857142857143
```

- 다른 쪽 피연산자는 같은 타입이거나 `Int`, `Long`입니다. `Double`은 정확하지 않으므로 E0001입니다.
- `BigDecimal`의 `/`는 유효 숫자 34자리를 유지하고, 정확히 절반이면 짝수 쪽으로 반올림합니다. 직접 정하려면 `a.divide(b, 2, RoundingMode::HALF_UP)`를 호출하세요.
- `==`는 `equals`처럼 소수 자릿수까지 비교합니다. `1.0`은 `1.00`과 다릅니다. `a.compareTo(b) == 0`을 쓰세요.

<!-- en: 60d92cf7d1 -->
## Enum

Enum은 표준 JVM enum으로 컴파일됩니다. 상수에는 `name()` / `ordinal()`이 있고, `values()`와 `valueOf(String)`은 Java와 같습니다. 레코드처럼 매개변수를 쓰면 데이터를 가진 enum이 됩니다. 각 매개변수는 접근자가 있는 final 필드가 되고, 상수는 생성자 인자를 넘깁니다.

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

Enum은 상수 목록 뒤의 접근 구역에 메서드를 선언할 수 있습니다. 인스턴스 메서드는 상수의 데이터를, 정적 메서드는 `values()`를 쓸 수 있습니다. `static val`도 쓸 수 있으며, 상수보다 나중에 값이 정해집니다.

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
### 대수적 데이터 타입(`case`를 쓰는 경우)

`case` 키워드를 쓰면 각 경우가 **자신만의** 필드를 가질 수 있습니다. Enum이 완전한 곱의 합이 되므로, 대수적 데이터 타입을 위해 `sealed interface`와 `record`를 직접 쓸 필요가 없습니다.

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

필드가 있는 경우(`case Circle(radius: Double)`)에는 접근자가 딸린 타입 있는 필드가 있습니다. 단일 값인 경우(`case Origin`)는 필드가 없고 `new Origin()`으로 씁니다. 이 enum은 `sealed interface` 하나와 경우마다 하나씩의 `record`로 바뀌므로, 완전성 검사(`E0042`)와 `match` 패턴 매칭을 그대로 쓸 수 있습니다.

경우는 enum의 이름과 함께 쓸 수도 있습니다: `new Shape.Circle(2.0)`, `case Shape.Circle(r) =>`. 두 이름은 같은 클래스를 뜻합니다.

`case` 방식의 enum은 `java.lang.Enum`이 아니라 sealed 계층이므로 `values()`/`valueOf()`/`ordinal()`이 없습니다. 이들이 필요하면 위의 일반 상수 형식을 쓰세요.

sealed 계층이므로 `case` 방식의 enum은 타입 매개변수를 받을 수 있습니다. 그래서 `Option` 같은 타입도 표현할 수 있습니다.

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

매개변수는 만들어진 인터페이스와 모든 경우의 레코드에 전달되고, 타입 패턴은 매칭 대상의 타입 인자를 되찾습니다. `Opt[String]`에서 `Some`을 매칭하면 `Some[String]`이 묶이므로 `s.value()`는 그냥 `T`가 아니라 `String`입니다. 일반 상수 형식은 타입 매개변수를 받을 수 없습니다. JVM이 제네릭을 허용하지 않는 `java.lang.Enum`으로 컴파일되기 때문입니다.

<!-- en: 19cedbd737 -->
### 자체 절이 필요한 경우

`case` 줄에는 본문도 `derive!`나 `from` 절도 쓸 수 없습니다. 어떤 경우에 메서드, 빌드 시점에 검사하는 술어, 독자적인 JSON 변환, 정규식 파서가 필요하면 그 `case`를 빼고, enum 옆에 그 enum을 `conforms`하는 `record`로 선언하세요.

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

이 레코드는 enum의 sealed 집합에 들어가므로 `match`에서 여전히 다루어야 합니다. 제네릭 enum이면 양쪽에 타입 매개변수를 반복해서 쓰세요: `record Some[T](value: T) conforms Opt[T]`.

<!-- en: 3bf4439c99 -->
## 중첩 타입

클래스, 레코드, enum의 본문에는 `class`, `record`, `interface`, `enum` 타입을 선언할 수 있습니다.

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

- **이름.** 바깥 타입 안에서는 짧은 이름(`Result`)을 씁니다. 밖에서는 한정해서 씁니다(`Parser.Result`).
- **바깥 인스턴스 없음.** 중첩 타입은 Java의 `static` 중첩 클래스와 같습니다. 바깥 타입의 필드나 타입 매개변수를 볼 수 없습니다.
- **접근.** 구역이 결정합니다. `private:` 구역이나 첫 구역보다 앞에 있는 중첩 타입은 그것을 감싸는 가장 바깥 타입 안에서만 이름을 쓸 수 있습니다(아니면 E0015).
- **바깥 타입의 멤버.** 바깥 타입의 정적 멤버는 한정해서 씁니다(`Parser::run(...)`). `private` 멤버는 자기 타입에만 비공개로 남습니다. 바깥 타입과 중첩 타입은 서로의 비공개 멤버를 볼 수 없습니다.
- **깊이.** 중첩 타입 안에 또 중첩 타입을 선언할 수 있습니다(`A.B.C`).
- **case enum.** 중첩된 `case` enum의 경우들은 enum 옆에 놓입니다. `Draw.Shape`가 있으면 `Draw.Circle`이 있습니다.
- **Java.** JVM에서의 이름은 `Parser$Result`이고, Java 코드에서는 `Parser.Result`라고 씁니다.

인터페이스나 트레이트의 본문에도 타입을 선언할 수 있습니다. 이들은 공개이며, 메서드 사이에 씁니다.

```onion
sealed interface Res[T, E] {
  record Ok[T, E](value: T) conforms Res[T, E]
  record Err[T, E](error: E) conforms Res[T, E]
  def isOk(): Boolean = this is Ok
}

val r: Res[Int, String] = new Res.Ok[Int, String](3)
```

<!-- en: de84845990 -->
## 다음 단계

- [상속](inheritance.md) - 클래스 확장과 인터페이스 구현
- [Java 상호 운용](java-interop.md) - Java 클래스 사용하기
- [예제](../examples/oop.md) - 객체 지향 예제
