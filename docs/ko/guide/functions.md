<!-- en: 6904097b73 -->
# 함수

Onion의 함수는 재사용할 코드를 묶어 줍니다. Onion은 이름 있는 함수(메서드)와 익명 함수(람다)를 모두 지원합니다.

<!-- en: 9d24e45942 -->
## 함수 정의

<!-- en: 2de40987e8 -->
### 기본 함수

함수는 `def` 키워드로 정의합니다.

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("Alice")
println(message)  // "Hello, Alice!"
```

<!-- en: dcbbbac98e -->
### 매개변수가 여러 개인 함수

```onion
def add(a: Int, b: Int): Int = a + b

val sum: Int = add(5, 3)
println(sum)  // 8
```

긴 매개변수 목록은 줄을 나눌 수 있습니다. `(` 뒤, `,` 뒤, `)` 앞에서 바꿀 수 있습니다.

```onion
def volume(
  width: Int,
  height: Int,
  depth: Int
): Int = width * height * depth

println(volume(2, 3, 4))  // 24
```

<!-- en: 00409adc3c -->
### 매개변수가 없는 함수

```onion
def getCurrentTime: String = "#{System::currentTimeMillis()}"

println(getCurrentTime())
```

<!-- en: 27000ce52e -->
### 반환값이 없는 함수

값을 돌려주지 않는 함수의 반환 타입은 `void`입니다.

```onion
def printMessage(msg: String): void {
  println("Message: " + msg)
}

printMessage("Hello")
```

<!-- en: adf6d2eb25 -->
### 매개변수 기본값과 이름 붙인 인자

매개변수에 기본값을 선언할 수 있습니다. 호출할 때는 생략하거나, 순서와 상관없이 이름으로 인자를 전달할 수 있습니다. 메서드와 생성자 모두에서 쓸 수 있습니다.

```onion
def greet(name: String, greeting: String = "Hello"): String {
  return greeting + ", " + name
}

greet("kota")                  // Hello, kota
greet("kota", "Yo")            // Yo, kota
greet(greeting = "Hi", name = "kota")
```

기본값은 인자를 생략할 때마다 호출된 메서드 안에서 평가됩니다. 다음을 쓸 수 있습니다:
- 앞에 선언된 매개변수: `def range(from: Int, to: Int = from + 10)`
- 비공개를 포함한 수신 객체의 필드와 메서드: `def f(n: Int, m: Int = this.limit)`

자기 자신이나 뒤에 오는 매개변수를 쓰는 기본값은 `E0002`입니다.

기본값은 실행 시점의 객체 클래스가 아니라, 컴파일할 때 호출이 가리키는 메서드의 것을 씁니다.

```onion
class A {
public:
  def this {}
  def f(n: Int = 5): Int = n
}
class B extends A {
public:
  def this {}
  override def f(n: Int = 9): Int = n * 100
}

val b = new B()
val a: A = b
a.f()   // 500: A's default (5), then B's f
b.f()   // 900: B's default (9)
```

하위 클래스의 같은 이름 메서드가 상속된 기본값을 바꾸는 일은 없습니다.

<!-- en: 8d2888d715 -->
### 가변 인자

마지막의 `Type...` 매개변수는 나머지 인자를 배열로 모읍니다. 배열을 직접 전달해도 됩니다.

```onion
def join(parts: String...): String {
  var r = ""
  foreach p: String in parts { r = r + p }
  return r
}

join("a", "b", "c")   // "abc"
join(existingArray)   // array passes through
```

가변 인자 자리에 쓴 람다도 다른 곳과 마찬가지로 요소 타입으로 변환됩니다.

```onion
def runAll(tasks: Runnable...): void {
  foreach t: Runnable in tasks { t.run() }
}

runAll(() -> println("first"), () -> println("second"))
```

<!-- en: 209b493212 -->
### 확장 메서드

`extension` 블록은 Java 클래스를 포함한 기존 타입에 메서드를 추가합니다. 호출하는 곳에서 정적으로 결정됩니다.

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}

println("hello".shout())   // HELLO!
```

블록의 타입 매개변수는 키워드 뒤에 선언합니다. 수신 타입과 모든 메서드에서 쓸 수 있고, 호출할 때 수신 객체에서 추론됩니다.

```onion
extension[K, V] Map[K, V] {
  def firstKey(): K? {
    foreach e in this.entrySet() { return e.getKey() }
    return null
  }
}

val ages: Map[String, Int] = ["ann": 31]
val name: String? = ages.firstKey()   // K is String
```

- 경계는 클래스와 같은 방식으로 씁니다: `extension[T extends Comparable[T]] List[T]`.
- 메서드에 타입 매개변수를 더할 수도 있습니다: `def pairWith[U](u: U): Map[T, U]`.
- `extension[T] List[T]`와 `extension List[Int]`가 함께 있으면 `List[Int]`에 대한 호출이 모호해집니다(E0006). `extension List`가 함께 있을 때도 마찬가지입니다.
- 라이브러리의 확장은 모듈과 함께 들어옵니다: `import { geo.text.* }`. 프로젝트의 테스트는 `src/`가 모듈을 선언하지 않는 한 임포트 없이 `src/`의 확장을 볼 수 있습니다.

다음 확장 메서드는 Onion에 들어 있어 임포트가 필요 없습니다. Onion으로 작성되어 있습니다(`src/main/onion/onion/prelude/Prelude.on`):

| 호출 | 결과 |
|---|---|
| `(0..<10).step(3)` | `[0, 3, 6, 9]`: 범위에서 n번째마다의 값 |
| `Map[K, V]`의 `m.toList` | 맵의 순서대로 된 `List[Map.Entry[K, V]]` |
| `Int[]`, `Double[]` 등의 `arr.toList` | `List[Int]`, `List[Double]`, ... |
| `Map[K, V]`의 `m.mapValues { ... }`, `m.filter { k, v -> ... }` 등 | [맵의 메서드](../reference/stdlib.md#map-methods) 참고 |
| `List[T]`의 `xs.groupBy { ... }`, `xs.countBy { ... }` | 각 키에서 그 요소들 또는 개수로 가는 `Map` |
| `Set[T]`의 `a.union(b)`, `a.filter { ... }` 등 | [집합의 메서드](../reference/stdlib.md#set-methods) 참고 |
| `Iterable[T]`의 `(1..5).map { ... }`, `it.foldl(0) { acc, x -> ... }` 등 | [Iterable의 메서드](../reference/stdlib.md#iterable-methods) 참고 |

같은 이름으로 직접 만든 `extension`이 이들보다 우선합니다.

<!-- en: 7473bfa133 -->
## return 문

<!-- en: 5500bc572e -->
### 명시적 반환

`return`으로 함수를 일찍 빠져나갑니다.

```onion
def max(a: Int, b: Int): Int {
  if a > b {
    return a
  }
  return b
}
```

<!-- en: a8303a19c0 -->
### 표현식 본문

짧은 함수는 `=`를 쓰는 표현식 본문이 좋습니다.

```onion
def square(x: Int): Int = x * x
```

<!-- en: 140bbbf7d8 -->
## 지역 함수

메서드나 블록 안에 쓴 `def`는 그 블록에서만 보이는 함수를 선언합니다.

```onion
def total(xs: List[Int]): Int {
  var sum = 0
  def add(x: Int): void { sum += x }
  def fact(k: Int): Int {
    if k <= 1 { return 1 }
    return k * fact(k - 1)
  }
  foreach x in xs { add(fact(x)) }
  return sum
}
```

- 주변의 지역 변수를 읽고 바꿀 수 있습니다(위의 `sum`).
- 자기 자신을 호출할 수 있습니다. 선언한 곳부터 블록 끝까지 보입니다.
- 바로 이어서 선언한 함수들은 어떤 순서로든 서로 호출할 수 있습니다([예](#local-functions-that-call-each-other)).
- 블록 안에서는 같은 이름의 함수와 메서드를 모두 가립니다. 받을 수 없는 인자를 주면 컴파일 오류이며, 바깥 함수를 대신 찾지 않습니다.
- 함수 값이므로 다른 곳에 넘길 수 있습니다: `val f: (Int) -> Int = fact`.
- 매개변수가 없어도 괄호가 필요합니다: `def now(): Long = ...`.
- 마지막 매개변수들은 기본값을 가질 수 있습니다: `def log(text: String, level: Int = 1): void { ... }`. 기본값은 그것을 생략한 호출마다 계산됩니다.
- 인수는 이름이 아니라 순서대로 줍니다. 가변 인수와 타입 매개변수는 쓸 수 없지만, 바깥 메서드의 타입 매개변수는 쓸 수 있습니다.
- 반환 위치의 자기 호출은 메서드에서처럼 [반복문](#tail-recursion)이 되어 스택이 늘어나지 않습니다.

<!-- en: da65e290b9 -->
### 서로 호출하는 지역 함수

`sum`은 그 뒤에 선언된 `atom`을 호출합니다.

```onion
def value(s: String): Int {
  var at = 0
  def sum(): Int {
    var n = atom()
    while at < s.length() && s[at] == '+' { at++; n += atom() }
    return n
  }
  def atom(): Int {
    if s[at] == '(' { at++; val n = sum(); at++; return n }
    at++
    return s[at - 1] - '0'
  }
  return sum()
}

println(value("1+(2+3)+4"))   // 10
```

이것은 바로 이어서 선언한 함수들에서 됩니다. 사이에 `val` 같은 다른 문이 있으면 묶음이 끝나며, 위의 함수는 아래의 함수를 볼 수 없습니다.

<!-- en: d0b7621d36 -->
## 람다 표현식

<!-- en: f7478270b5 -->
### 람다 문법

익명 함수는 `(params) -> { body }` 문법을 씁니다. 함수 값은 보통 함수처럼 `f(args)`로 호출합니다.

```onion
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

val result: Int = double(5)  // 10
```

대상 함수 타입을 알 수 있으면 매개변수 타입을 생략할 수 있습니다.

```onion
val double: (Int) -> Int = (x) -> { return x * 2; }
```

함수 타입을 명시하지 않으면 반환 타입이 추론됩니다.

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

<!-- en: 7fdd9b70b0 -->
### 매개변수가 여러 개인 람다

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val sum: Int = add(3, 7)  // 10
```

<!-- en: 334fecef6e -->
### 매개변수가 없는 람다

```onion
val sayHello: () -> String = () -> { println("Hello!"); return "done"; }

sayHello()
```

<!-- en: 07680e65a0 -->
### 자신을 호출하는 람다

함수 타입을 가진 `val`은 람다 안에서 자기 이름을 쓸 수 있습니다.

```onion
val fact: (Int) -> Int = n -> if n <= 1 { 1 } else { n * fact(n - 1) }

println(fact(5))  // 120
```

타입은 반드시 써야 합니다. `fact`라는 함수가 이미 보이는 곳에 있으면 그 함수가 호출됩니다.

<!-- en: 176abfa0c9 -->
## 클로저

람다는 바깥 스코프의 변수를 캡처할 수 있습니다.

```onion
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1
    return count;
  };
}

val counter: () -> Int = makeCounter()
println(counter())  // 1
println(counter())  // 2
println(counter())  // 3
```

<!-- en: ff8688f098 -->
### 반복 변수 캡처

```onion
var i: Int = 0
val filter: (String) -> String = (line: String) -> {
  i = i + 1
  return line + " (line " + i + ")";
}

println(filter("First"))   // "First (line 1)"
println(filter("Second"))  // "Second (line 2)"
```

<!-- en: 57dfc6c85f -->
## 함수 타입

`Function0`부터 `Function10`까지의 인터페이스나 화살표 타입 문법 `(A, B) -> R`을 쓸 수 있습니다(매개변수가 하나면 괄호를 생략할 수 있습니다: `A -> R`).

```onion
// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

// Function with no parameters
val func0: () -> Int = () -> { return 42; }
```

숫자는 매개변수의 개수입니다:
- `Function0` - 매개변수 없음
- `Function1` - 매개변수 하나
- `Function2` - 매개변수 둘
- ... `Function10`까지 - 매개변수 열

<!-- en: 4438d4847c -->
## 고차 함수

다른 함수를 받거나 돌려주는 함수입니다.

```onion
def applyTwice(f: (Int) -> Int, value: Int): Int {
  val temp: Int = f(value)
  return f(temp)
}

val increment: (Int) -> Int = (x: Int) -> { return x + 1; }
val result: Int = applyTwice(increment, 5)  // 7
```

<!-- en: 073e300c63 -->
## 재귀 함수

함수는 자기 자신을 호출할 수 있습니다.

```onion
def factorial(n: Int): Int {
  if n <= 1 {
    return 1
  }
  return n * factorial(n - 1)
}

println(factorial(5))  // 120
```

<!-- en: b5735f3c4d -->
### 꼬리 재귀

**꼬리 호출 최적화:** Onion은 꼬리 재귀 함수를 자동으로 반복문으로 바꿉니다. 그래서 깊은 재귀에서도 스택 오버플로가 나지 않습니다.

`--verbose`로 컴파일하면 어떤 메서드가 꼬리 재귀로 최적화되었는지 기록합니다.

꼬리 재귀 함수는 깊은 재귀도 스택 오버플로 없이 처리합니다.

```onion
// Tail-recursive factorial with accumulator
def factorialTail(n: Int, acc: Int): Int {
  if (n <= 1) {
    return acc
  }
  return factorialTail(n - 1, n * acc)  // Tail call - optimized to loop
}

def factorial(n: Int): Int {
  return factorialTail(n, 1)
}

println(factorial(5))     // 120
println(factorial(1000))  // Works without stack overflow!
```

**꼬리 재귀란?** 재귀 호출이 반환 직전의 마지막 연산이면 “꼬리 위치”에 있다고 합니다. 컴파일러는 이 형태를 자동으로 찾아 효율적인 반복문으로 바꿉니다.

**장점:**
- 깊은 재귀에서 `StackOverflowError`를 막습니다
- 스택 사용량이 일정합니다
- 반복문과 같은 수준의 성능입니다

**제한:**
- 직접 자기 재귀는 자동으로 최적화됩니다. 상호 재귀(둘 이상의 메서드가 꼬리 위치에서 서로 호출하는 것)는 자동으로 찾지 *않습니다*
- 재귀 호출은 반환 위치에 있어야 합니다(호출 뒤에 다른 연산이 없어야 합니다)
- [지역 함수](#local-functions)도 최적화되며, [자신을 호출하는 람다](#lambda-that-calls-itself)도 마찬가지입니다

<!-- en: 4bd7b91da8 -->
### 상호 재귀

서로 꼬리 호출하는 두 메서드는 위의 자동 탐지에 걸리지 않습니다. 각 호출의 대상이 *다른* 메서드라서 “자기 자신을 호출하는 메서드”로 보이지 않기 때문입니다. 묶음의 모든 메서드에 `@TailRecursive`를 붙이면 최적화가 켜지고, 컴파일러는 이들을 반복문 대신 하나의 상태 기계 메서드로 합칩니다.

```onion
class Parity {
private:
  @TailRecursive
  def isEven(n: Int): Boolean {
    if n == 0 { return true }
    return isOdd(n - 1)
  }

  @TailRecursive
  def isOdd(n: Int): Boolean {
    if n == 0 { return false }
    return isEven(n - 1)
  }
public:
  def check(n: Int): Boolean = isEven(n)
}

println(new Parity().check(100000))  // true, no stack overflow
```

모든 메서드가 `private`이고, 반환 타입과 매개변수 타입이 같으며, 묶음 안의 모든 꼬리 호출이 묶음의 다른 메서드를 가리킬 때만 최적화됩니다. 애너테이션을 붙인 묶음이 이 조건을 만족하지 않아도 오류는 아닙니다. 애너테이션의 효과가 없을 뿐이며, 나중에 `StackOverflowError`로 드러나기 전에 컴파일러가 경고 `W0016`으로 알려 줍니다. 전체 조건은 [꼬리 호출 최적화](../compiler/tail-call-optimization.md#mutual-recursion-with-tailrecursive)를 참고하세요.

<!-- en: d80357b363 -->
## 메서드 오버로딩

클래스에는 이름이 같고 매개변수 타입이 다른 메서드를 여러 개 둘 수 있습니다.

```onion
class Calculator {
  public:
    def add(a: Int, b: Int): Int = a + b

    def add(a: Double, b: Double): Double = a + b

    def add(a: String, b: String): String = a + b
}

val calc: Calculator = new Calculator
println(calc.add(5, 3))           // 8
println(calc.add(2.5, 3.7))       // 6.2
println(calc.add("Hello", "!"))   // "Hello!"
```

<!-- en: 7fe1b3439e -->
## 정적 메서드

메서드는 인스턴스가 아니라 클래스에 속하는 정적 메서드일 수 있습니다.

```onion
class MathUtils {
  public:
    static def square(x: Int): Int = x * x

    static def cube(x: Int): Int = x * x * x
}

// Call static methods with ::
println(MathUtils::square(5))  // 25
println(MathUtils::cube(3))    // 27
```

<!-- en: 24c1feb7d8 -->
## 함수 예제

<!-- en: 542dbb6421 -->
### 필터 함수

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def filterLines(lines: List[String], predicate: (String) -> Boolean): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach line: String in lines {
    if predicate(line) {
      result << line
    }
  }

  return result
}

val startsWithError: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

val lines: List[String] = ["INFO: OK", "ERROR: Failed", "ERROR: Timeout"]
val errors: List[String] = filterLines(lines, startsWithError)
```

<!-- en: 569c06a01e -->
### 맵 함수

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def mapLines(lines: List[String], transform: (String) -> String): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach line: String in lines {
    result << transform(line)
  }

  return result
}

val toUpper: (String) -> String = (s: String) -> { return s.toUpperCase(); }

val lines: List[String] = ["hello", "world"]
val upper: List[String] = mapLines(lines, toUpper)
```

<!-- en: 0f443fd6dc -->
## 모범 사례

<!-- en: 4cdee96386 -->
### 단일 책임

함수 하나는 한 가지 일만 잘해야 합니다.

```onion
// Good: Each function has a single purpose
def readFile(path: String): String { ... }
def parseData(content: String): Data { ... }
def validateData(data: Data): Boolean { ... }

// Bad: Function does too much
def processFile(path: String): Boolean {
  // Reads, parses, validates, and saves
  ...
}
```

<!-- en: 44f668c5d2 -->
### 설명이 되는 이름

뜻이 분명한 함수 이름을 쓰세요.

```onion
// Good
def calculateTotalPrice(items: Item[]): Double { ... }
def isValidEmail(email: String): Boolean { ... }

// Bad
def calc(arr: Item[]): Double { ... }
def check(s: String): Boolean { ... }
```

<!-- en: 65833d821b -->
### 함수를 짧게

한 화면에 들어오는 함수를 목표로 하세요.

```onion
def processOrder(order: Order): Boolean {
  if !validateOrder(order) {
    return false
  }

  if !chargePayment(order) {
    return false
  }

  if !shipOrder(order) {
    return false
  }

  true
}
```

<!-- en: ba2a621d7a -->
## 다음 단계

- [클래스와 객체](classes-and-objects.md) - 클래스의 메서드
- [람다 표현식](lambda-expressions.md) - 람다 자세히 알아보기
- [예제](../examples/functional.md) - 함수형 프로그래밍 예제
