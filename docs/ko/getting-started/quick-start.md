<!-- en: 1b80019c20 -->
# 빠른 시작

이 문서는 Onion을 금방 쓸 수 있도록 핵심 기능을 다룹니다.

<!-- en: 60cd8713c2 -->
## 변수와 타입

Onion은 정적 타입 언어입니다. 지역 `val` / `var` 선언에는 타입을 적을 수 있고, 초깃값이 있으면 생략할 수 있습니다:

```onion
// Type annotation
val name: String = "Alice"
val age: Int = 30
val price: Double = 19.99

// Type inference (local only)
val count = 42         // Inferred as Int
var greeting = "Hello" // Inferred as String
```

<!-- en: a4f7c290de -->
## 제어 흐름

<!-- en: f5f0d312b7 -->
### If-Else

```onion
val x: Int = 10

if x > 5 {
  println("x is greater than 5")
} else {
  println("x is 5 or less")
}
```

<!-- en: 5a5f1ae0bd -->
### While 반복문

```onion
var i: Int = 0
while i < 5 {
  println(i)
  i = i + 1
}
```

<!-- en: 387dcc6b5a -->
### For 반복문

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println("Count: " + i)
}
```

<!-- en: e8f96be3f1 -->
### Foreach 반복문

```onion
val names: java.util.List[String] = ["Alice", "Bob", "Charlie"]
foreach name: String in names {
  println("Hello, " + name)
}
```

<!-- en: 8ad39685c3 -->
### Match(패턴 매칭)

```onion
val score: Int = 85

score match {
  case 90..100 =>
    println("Grade: A")
  case 80..<90 =>
    println("Grade: B")
  case 70..<80 =>
    println("Grade: C")
  case _ =>
    println("Grade: F")
}
```

<!-- en: 98c1a37df1 -->
## 함수

<!-- en: 5551b8c5bd -->
### 기본 함수

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("World")
println(message)
```

<!-- en: ef684bfe77 -->
### 람다 표현식

```onion
// Lambda syntax: (params) -> { body }
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val result: Int = add(5, 3)  // 8
println(result)
```

<!-- en: 6700d53fb5 -->
### 매개변수가 여러 개인 함수

```onion
def multiply(a: Int, b: Int): Int = a * b

println(multiply(6, 7))  // 42
```

<!-- en: 6985cd4223 -->
## 리스트와 맵

```onion
val colors = ["red", "green", "blue"]
val ages = ["alice": 30, "bob": 25]

println(colors[0])        // "red"
println(colors.size)      // 3
println(ages["alice"])    // 30

foreach color: String in colors {
  println(color)
}
```

파이프라인이 내장되어 있어 인덱스가 필요한 일은 드뭅니다:

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

표준 라이브러리는 리스트를 받고 리스트를 돌려줍니다. 배열은 Java와 주고받기 위한 것(`main(args: String[])`, `byte[]`)이며, 리스트의 `.size` 대신 `.length`를 씁니다.

<!-- en: 42b1456afd -->
## 클래스와 객체

<!-- en: 68d284783b -->
### 기본 클래스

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

val person: Person = new Person("Alice", 30)
println(person.greet)
```

핵심:
- 필드는 `this.field`로 접근합니다
- 멤버는 기본적으로 비공개입니다
- 공개 멤버는 `public:`으로 표시합니다
- `def this`는 생성자를 선언합니다

<!-- en: 7f72ddf620 -->
### 상속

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

// `forward` auto-implements the Logger interface by delegating to `delegate`.
class PrefixLogger conforms Logger {
  forward val delegate: Logger

  public:
    def this(delegate: Logger) {
      this.delegate = delegate
    }
}
```

문법:
- `class Child extends Parent` - 클래스를 확장합니다
- `class Impl conforms Interface` - 인터페이스를 구현합니다
- `class Multi extends Parent conforms Interface` - 둘 다 합니다
- `forward val m: Interface` - `m`에 위임해 `Interface`를 자동으로 구현합니다

<!-- en: b5ca04976f -->
## Java 상호 운용

Onion에서는 Java 라이브러리를 그대로 쓸 수 있습니다:

```onion
import {
  java.io.File;
  javax.swing.JFrame;
  javax.swing.JButton;
}

val frame: JFrame = new JFrame("My Window")
frame.setSize(400, 300)
frame.setVisible(true)

val file: File = new File("data.txt")
if file.exists {
  println("File exists!")
}
```

<!-- en: a67cc138b0 -->
### 자주 쓰는 Java 클래스

```onion
// Math operations
val random: Double = Math::random()
val sqrt: Double = Math::sqrt(16.0)

// String operations
val upper: String = "hello".toUpperCase()
val length: Int = "hello".length

// Parsing
val num: Int = JInteger::parseInt("42")
```

<!-- en: d45c27e5f4 -->
## 예외 처리

```onion
try {
  val value: Int = JInteger::parseInt("not a number")
  println(value)
} catch e: NumberFormatException {
  println("Invalid number format: " + e.getMessage)
}
```

<!-- en: 7d8adcd05c -->
## 타입 변환

타입 변환에는 `as` 키워드를 씁니다. 이어서 메서드를 호출할 때는 괄호로 묶습니다:

```onion
val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int

val obj: Object = "Hello"
val str: String = obj as String

// When chaining method calls, parentheses are required
val btn: Object = getButton()
val text: String = (btn as JButton).getText()
```

<!-- en: c3a530ad0a -->
## 모듈 시스템

```onion
// Import Java classes
import {
  java.util.ArrayList;
  java.util.HashMap;
  java.io.File;
}

// Use fully qualified names without import
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
```

<!-- en: c148b716b0 -->
## Shape: 지저분한 데이터 읽기

여기가 Onion이 위의 언어들과 다른 부분입니다. `shape` 절은 텍스트와 레코드가 어떻게 대응하는지 기술하고, 그 하나의 기술에서 양방향이 모두 나옵니다:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
  shape doc  = json
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

읽기는 `Outcome`을 돌려줍니다. 값이거나, 값이 없는 **모든** 이유입니다:

```onion
val o = Pt::text().parse("3,x")
if o.isOk() { println(o.get().x()) }
else        { println(o.describe()) }
// <input>:1: : expected match of /(-?\d+),(-?\d+)/, found 3,x
```

실패는 어디에서 왔고 무엇을 기대했는지 알고 있습니다. `null`은 둘 다 알려 주지 못합니다.

여러 줄을 읽을 때는 실패한 줄을 버리지 않고 남겨 둡니다:

```onion
val each = file"points.txt".eachLine(Pt::text())
println(Outcome::values(each).size + " read, " + Outcome::defects(each).size + " not")
```

위의 `ensures result`는 주석이 아닙니다. 컴파일러가 빌드 중에 `roundtrip`을 표본 값으로 실행하고, 결과가 거짓이면 컴파일 오류로 처리합니다. [Shape 가이드](../guide/shapes.md)를 참고하세요.

<!-- en: 3985b147e9 -->
## 다음 단계

- [Shape](../guide/shapes.md) - 다른 언어와 다른 부분: 경계, `Outcome`, 가역성
- [언어 가이드](../guide/overview.md) - 언어 기능 자세히 보기
- [예제](../examples/overview.md) - 더 완성된 예제 프로그램
- [도구 레퍼런스](../tools/compiler.md) - 컴파일러 옵션 알아보기
