<!-- en: e8ec7d6bd8 -->
# 람다 표현식

람다 표현식을 쓰면 Onion에서 익명 함수를 간결하게 만들 수 있습니다.

<!-- en: db4ac7975e -->
## 람다 문법

람다는 `(parameters) -> body`로 쓰며, 본문은 식이거나 블록입니다.

```onion
// Expression body
val double = (x: Int) -> x * 2

// Bare single parameter (type inferred from the expected function type)
val triple: Int -> Int = x -> x * 3

// Multiple parameters
val add = (a: Int, b: Int) -> a + b

// Block body for multiple statements
val greet: () -> String = () -> { println("Hello!"); return "done"; }
```

<!-- en: 495dc7635d -->
### 후행 람다

람다가 호출의 마지막 인자이면 중괄호 블록으로 호출 뒤에 붙일 수 있습니다. 매개변수는 중괄호 안의 `->` 앞에 두고, 매개변수가 없는 람다에는 화살표가 필요 없습니다. 블록의 마지막 식이 람다의 값입니다. 인스턴스 호출, 정적 호출, 한정하지 않은 호출에 모두 쓸 수 있고, 사이에 인자 목록이 있어도 없어도 됩니다.

```onion
list.map { x -> x * 2 }
list.fold(0) { acc, x -> acc + x }
val f: Future[Int] = Future::async { compute() }
val g: Future[Int] = Future::async { -> compute() }   // same, with an explicit arrow
Timing::measure("step") { expensiveOperation() }
```

람다 앞에서 기본값이 있는 매개변수는 생략할 수 있고, 인자에 이름을 붙일 수도 있습니다.

```onion
def retry(times: Int, wait: Int = 100, body: () -> Int): Int = body()

retry(3) { 5 }               // retry(3, body = () -> 5)
retry(times = 3) { 5 }
```

쓴 순서대로 인자를 받는 오버로드가 우선합니다.

매개변수가 레코드, `Map.Entry`, 리스트, 배열이면 그 자리에서 분해할 수 있습니다. 괄호가 각 부분을 나타내고 `_`는 하나를 무시합니다.

```onion
val prices = ["tea", "milk"].zip([300, 200])
println(prices.map { (name, yen) -> "#{name}: #{yen}" })       // [tea: 300, milk: 200]
println(prices.fold(0) { total, (_, yen) -> total + yen })     // 500
```

- `{ (a, b) -> ... }`는 두 부분으로 된 값 **하나**를 받습니다. `{ a, b -> ... }`는 맵 자체의 메서드가 넘기는 것처럼 값 **두 개**를 받습니다: `ages.filter { name, age -> age > 20 }`.
- 한쪽이 필요한 곳에 다른 쪽을 쓰면 E0101이며, 힌트가 올바른 형태를 보여 줍니다.

조건 위치(`if`, `while`, `do ... while`의 조건, `foreach ... in`의 컬렉션, `match`의 대상, `for`의 머리 부분)에서 그냥 쓴 `{`는 문 블록입니다. 그래서 `if flag { ... }`와 `foreach x in xs { ... }`의 의미는 그대로입니다. 거기서는 화살표가 있는 형태만 람다입니다. 조건 안에서 화살표 없는 람다를 넘기려면 호출을 괄호로 감싸세요.

```onion
if xs.any { x -> x > 0 } { println("positive") }   // arrow form: a lambda
if (once { 1 }) == 1 { println("one") }             // parenthesized: a lambda
if ready { println("go") }                          // block of the if
```

인자 목록 안이나 값이 필요한 다른 곳에서는 중괄호 람다에 화살표가 필요합니다. 거기서 `{ -> body }`는 매개변수가 없는 람다이므로, 람다를 두 개 받는 호출에서도 둘 다 중괄호 형태로 쓸 수 있습니다. 화살표가 없으면 `{ "c" }`는 람다가 아니라 값이 `"c"`인 블록입니다.

```onion
opt.fold({ -> "none" }, { s -> s.toUpperCase() })
val h: () -> Int = { -> 7 }
twice({ "c" })     // E0005: the argument is the String "c"
```

<!-- en: 3046f6048b -->
## 타입 추론

목표 함수 타입을 알 수 있으면 매개변수 타입을 생략할 수 있습니다.

```onion
val add: (Int, Int) -> Int = (x, y) -> { return x + y; }
```

람다에 명시적인 함수 타입이 없으면 반환 타입은 본문에서 추론됩니다.

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

목표 함수 타입이 없으면 매개변수 타입을 명시해야 합니다.

람다의 매개변수 타입은 다른 인수로부터도 정해집니다. 그 인수가 어느 위치에 있어도 됩니다.

```onion
def check[T](test: T -> Boolean, make: () -> T): Boolean = test.call(make.call())
def chain[T, U](x: T, f: T -> U, g: U -> Boolean): Boolean = g.call(f.call(x))

check((n) -> n > 2) { 3 }                  // `make` gives an Int, so `n` is an Int
chain(3, (x) -> "n" + x) { s -> s.length() == 2 }   // `f` gives a String, so `s` is a String
```

인수는 여전히 쓰인 순서대로 실행됩니다.

<!-- en: 9386a1368a -->
## 람다 호출하기

함수 값은 함수 호출 문법으로 바로 호출합니다.

```onion
val double = (x: Int) -> x * 2
println(double(21))   // 42
```

내부적으로 함수 값은 `onion.Function0` .. `onion.Function10`을 구현한 객체이고, 유일한 메서드는 `call`입니다. `double(21)`은 `double.call(21)`로 컴파일됩니다. Java 코드는 그 이름으로 호출합니다.

함수인 값은 모두 같은 방식으로 호출하며, `(`는 같은 줄에 씁니다.

```onion
def adder(n: Int): Int -> Int = x -> x + n
val steps: List[Int -> Int] = [adder(1), adder(10)]

println(adder(1)(2))             // 3
println(steps[1](5))             // 15
println(((x: Int) -> x * x)(7))  // 49
```

함수를 담은 필드도 마찬가지입니다. 같은 이름의 메서드나 확장 메서드가 우선합니다.

```onion
class Rule(val check: Int -> Boolean) { }

val even = new Rule(n -> n % 2 == 0)
println(even.check(4))           // true
```

<!-- en: dce76680e1 -->
## 함수 타입

람다의 타입은 화살표 문법 `(A, B) -> R`로 쓸 수 있습니다. 매개변수가 하나이면 괄호를 생략할 수 있습니다(`A -> R`).

```onion
// Function with 0 parameters
val func0: () -> Int = () -> { return 42; }
val value: Int = func0()

// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }
val doubled: Int = func1(10)

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val sum: Int = func2(3, 7)
```

함수 타입을 괄호로 감싸도 됩니다. `(Int -> Int)`는 `Int -> Int`와 같고, `as` 뒤에서 읽기 좋습니다.

```onion
val stored: Object = (x: Int) -> x * 2
val twice = stored as (Int -> Int)
println(twice(21))   // 42
```

<!-- en: bd66163707 -->
### void를 반환하는 함수

부수 효과만 있는 람다의 반환 타입은 `void`나 `Unit`으로 쓸 수 있습니다. 실행할 때는 `Object`로 소거되므로 람다 본문은 `null`을 반환합니다.

```onion
def repeat(n: Int, block: () -> Unit): void {
  for var i: Int = 0; i < n; i = i + 1 {
    block()
  }
}

repeat(3, () -> { println("tick") })
```

이런 람다의 값은 아무도 쓰지 않으므로 마지막 `try`, `if`, `match`의 분기에 공통 타입이 없어도 됩니다. 메서드가 `void`를 반환하는 Java 인터페이스도 마찬가지입니다.

```onion
repeat(1) { try { Integer::parseInt("x") } catch e: Exception { println("not a number") } }
```

결과를 쓰는 곳에서는 여전히 모든 분기가 값을 내야 합니다(`E0000`).

<!-- en: c9a26fadc8 -->
## 함수나 메서드 넘기기

함수가 필요한 곳에는 이름만 쓰면 됩니다.

```onion
def twice(n: Int): Int = n * 2

println([1, 2].map(twice))        // [2, 4]
val f: Int -> Int = twice
[1, 2].forEach(println)
```

이름은 이 파일, 다른 파일, 임포트한 라이브러리의 함수, 현재 클래스의 메서드, 또는 임포트한 정적 메서드일 수 있습니다. 같은 이름의 변수가 우선합니다.

다른 클래스의 메서드는 `Type::method`로 씁니다.

```onion
val nums = ["1", "2"].map(Json::parse)       // s -> Json::parse(s)
val names = [" a ", "b "].map(String::trim)  // (s: String) -> s.trim()
["x", "y"].forEach(IO::println)
val larger: (Int, Int) -> Int = Math::max
```

- 정적 메서드는 함수의 인자를 받습니다. 인스턴스 메서드는 수신 객체를 첫 번째로 받습니다.
- 같은 이름이 두 종류에 모두 있으면 정적 메서드가 선택됩니다.
- 호출의 인자로 쓰면 매개변수가 가장 적은 오버로드가 쓰입니다. 다른 오버로드를 쓰려면 람다로 쓰세요.
- 정적 필드나, 인자 없이 값을 반환하는 함수는 여전히 그 값입니다.
- `val f = String::trim`은 E0004, `val f = twice`는 E0002입니다. 어떤 함수 타입을 뜻하는지 알 수 없기 때문입니다.

<!-- en: 8a805bdc18 -->
## Java 함수형 인터페이스(SAM 변환)

람다는 추상 메서드가 하나인 모든 Java 인터페이스로 변환됩니다.

```onion
val r: Runnable = () -> println("ran")
new Thread(r).start()

val cmp: Comparator[Integer] = (a, b) -> (b as Int) - (a as Int)
Collections::sort(xs, cmp)

// Argument position works too
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 7d154db864 -->
### 기본 타입의 타입 인자

Onion은 제네릭 인터페이스 수준에서 기본 타입의 타입 인자를 박싱하므로 `Comparator[Int]`는 내부적으로 `Comparator[Integer]`로 표현됩니다. 그래도 람다의 매개변수는 기본 타입으로 쓸 수 있습니다.

```onion
import { java.util.Comparator }

val cmp: Comparator[Int] = (a: Int, b: Int) -> a - b
Collections::sort(xs, cmp)

// The same lambda can be written directly at argument position.
Collections::sort(xs, (a: Int, b: Int) -> a - b)
```

컴파일러는 기본 타입 매개변수를 박싱된 인터페이스 시그니처와 맞추고 필요한 브리지 메서드를 자동으로 만듭니다. 기본 타입을 반환할 때도 마찬가지입니다.

```onion
import { java.util.function.Supplier }

val s: Supplier[Int] = () -> 42
```

<!-- en: c2cb8346fe -->
## 클로저

람다는 바깥 스코프의 변수를 캡처할 수 있습니다.

<!-- en: c509e36649 -->
### 간단한 클로저

```onion
val multiplier: Int = 10
val multiply: (Int) -> Int = (x: Int) -> { return x * multiplier; }

println(multiply(5))  // 50
```

<!-- en: 4b554d65fb -->
### 가변 클로저

클로저는 캡처한 변수를 바꿀 수 있습니다.

```onion
var count: Int = 0
val increment: () -> Int = () -> {
  count = count + 1
  return count;
}

println(increment())  // 1
println(increment())  // 2
println(increment())  // 3
```

<!-- en: 4521bfba4a -->
### 카운터 만들기

```onion
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1
    return count;
  };
}

val counter1: () -> Int = makeCounter()
val counter2: () -> Int = makeCounter()

println(counter1())  // 1
println(counter1())  // 2
println(counter2())  // 1
println(counter1())  // 3
```

<!-- en: 3563a451d1 -->
## 고차 함수

람다를 매개변수로 받는 함수입니다.

<!-- en: 6310b98a8f -->
### 필터 함수

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def filter(items: List[String], predicate: (String) -> Boolean): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach item: String in items {
    if predicate(item) {
      result << item
    }
  }

  return result
}

val lines: List[String] = [
  "INFO: System started",
  "ERROR: Connection failed",
  "INFO: Processing data",
  "ERROR: Timeout"
]

val isError: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

val errors: List[String] = filter(lines, isError)
foreach error: String in errors {
  println(error)
}
// Output:
// ERROR: Connection failed
// ERROR: Timeout
```

<!-- en: f46926caa9 -->
### 맵 함수

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def map(items: List[String], transform: (String) -> String): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach item: String in items {
    result << transform(item)
  }

  return result
}

val words: List[String] = ["hello", "world", "onion"]
val toUpper: (String) -> String = (s: String) -> { return s.toUpperCase(); }

val upper: List[String] = map(words, toUpper)
foreach word: String in upper {
  println(word)
}
// Output:
// HELLO
// WORLD
// ONION
```

<!-- en: a80322774b -->
### 리듀스 함수

```onion
import { java.util.List; }

def reduce(items: List[Int], operation: (Int, Int) -> Int, initial: Int): Int {
  var accumulator: Int = initial

  foreach item: Int in items {
    accumulator = operation(accumulator, item)
  }

  return accumulator
}

val numbers: List[Int] = [1, 2, 3, 4, 5]
val sum: (Int, Int) -> Int = (acc: Int, n: Int) -> { return acc + n; }

val total: Int = reduce(numbers, sum, 0)
println(total)  // 15
```

<!-- en: f818a3ffba -->
## 실용 예제

<!-- en: 8231e5035b -->
### 줄 거르기

```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

def filterFile(filename: String, predicate: (String) -> Boolean): void {
  val reader: BufferedReader = new BufferedReader(
    new FileReader(filename)
  )

  var line: String? = null
  while (line = reader.readLine()) != null {
    if predicate(line) {
      println(line)
    }
  }

  reader.close()
}

// Filter lines starting with ERROR
val errorFilter: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

filterFile("logfile.txt", errorFilter)
```

<!-- en: 840ee27c53 -->
### 직접 만든 정렬 비교자

```onion
import {
  java.util.ArrayList;
  java.util.Collections;
  java.util.Comparator;
}

class LambdaComparator conforms Comparator[Object] {
  val compareFunc: (Object, Object) -> Int

  public:
    def this(func: (Object, Object) -> Int) {
      this.compareFunc = func
    }

    def compare(a: Object, b: Object): Int = compareFunc(a, b)
}

val list: ArrayList[String] = new ArrayList[String]()
list << "banana"
list << "apple"
list << "cherry"

val alphabetical: (Object, Object) -> Int = (a: Object, b: Object) -> {
  val s1: String = (a as String)
  val s2: String = (b as String)
  return s1.compareTo(s2);
}

val comparator: LambdaComparator = new LambdaComparator(alphabetical)
Collections::sort(list, comparator)

foreach item: Object in list {
  println((item as String))
}
// Output:
// apple
// banana
// cherry
```

<!-- en: fa8e633f5d -->
### 이벤트 처리기

```onion
import {
  javax.swing.JButton;
  java.awt.event.ActionListener;
  java.awt.event.ActionEvent;
}

class LambdaActionListener conforms ActionListener {
  val handler: (ActionEvent) -> Int

  public:
    def this(h: (ActionEvent) -> Int) {
      this.handler = h
    }

    def actionPerformed(event: ActionEvent): void {
      handler(event)
    }
}

val button: JButton = new JButton("Click me")

val onClick: (ActionEvent) -> Int = (event: ActionEvent) -> {
  println("Button was clicked!")
  return 0
}

val listener: LambdaActionListener = new LambdaActionListener(onClick)
button.addActionListener(listener)
```

<!-- en: b570f1fa73 -->
## 람다를 잘 쓰는 방법

<!-- en: 297e99483a -->
### 람다를 짧게 유지하기

```onion
// Good: Simple, focused lambda
val isEven: (Int) -> Boolean = (n: Int) -> { return n % 2 == 0; }

// Bad: Complex lambda (use named function instead)
val complex: (Int) -> Int = (n: Int) -> {
  val temp: Int = n * 2
  val result: Int = temp + 10
  if result > 100 {
    return result / 2;
  } else {
    return result * 3;
  }
}
```

<!-- en: b37fd52d7f -->
### 뜻이 드러나는 변수 이름 쓰기

```onion
// Good
val filterErrors: (String) -> Boolean = (logLine: String) -> { return logLine.startsWith("ERROR"); }

// Bad
val f: (String) -> Boolean = (x: String) -> { return x.startsWith("ERROR"); }
```

<!-- en: fb012a786b -->
### 가능하면 부수 효과 피하기

```onion
// Good: Pure function
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

// Less ideal: Side effect
var count: Int = 0
val incrementCounter: () -> Int = () -> {
  count = count + 1  // Modifies external state
  return count
}
```

<!-- en: 8968c2b685 -->
## 다음 단계

- [함수](functions.md) - 이름 있는 함수와 메서드
- [클래스와 객체](classes-and-objects.md) - 객체 지향 프로그래밍
- [예제](../examples/functional.md) - 함수형 프로그래밍 예제
