<!-- en: cd444f31cc -->
# 기본 문법

이 가이드는 Onion 프로그래밍 언어의 기본 문법 요소를 다룹니다.

<!-- en: 5adaacd267 -->
## 주석

주석은 C나 Java와 같은 방식으로 씁니다.

```onion
// Single-line comment

/*
 * Multi-line comment
 * Spans multiple lines
 */
```

<!-- en: e68ef70099 -->
## 변수

<!-- en: cec8d298e8 -->
### 변수 선언

변수는 `val`(불변) 또는 `var`(가변)로 선언합니다. 지역 선언에 초깃값이 있으면 타입을 생략할 수 있고, 없으면 타입을 명시해야 합니다.

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val price: Double = 19.99
val isActive: Boolean = true
```

대입은 이미 있는 변수의 값을 바꿀 뿐, 새 변수를 선언하지 않습니다.

<!-- en: 539baab165 -->
### 이름 짓기 관례

- 변수 이름은 camelCase를 씁니다: `firstName`, `totalCount`
- 클래스 이름은 PascalCase를 씁니다: `Person`, `Calculator`
- 필드는 `this.field`로 접근합니다

<!-- en: 0ecddfbb00 -->
## 기본 타입

Onion은 표준 JVM 기본 타입을 지원합니다.

| 타입 | 설명 | 예 |
|------|-------------|---------|
| `Int` | 32비트 정수 | `42` |
| `Long` | 64비트 정수 | `42L` |
| `Double` | 64비트 부동소수점 | `3.14` |
| `Float` | 32비트 부동소수점 | `3.14f` |
| `Boolean` | 참 또는 거짓 | `true`, `false` |
| `Char` | 문자 하나 | `'A'` |
| `Byte` | 8비트 정수 | `127` |
| `Short` | 16비트 정수 | `1000` |

<!-- en: 21c8d3ed4c -->
## 리터럴

<!-- en: 8f0a5f2ffa -->
### 문자열 리터럴

```onion
val greeting: String = "Hello, World!"
val multiline: String = "Line 1\nLine 2\nLine 3"
val withQuotes: String = "She said \"Hello\""
```

<!-- en: f10f5ce3bc -->
### 숫자 리터럴

```onion
val decimal: Int = 42
val hex: Int = 0xFF
val binary: Int = 0b1010
val octal: Int = 077
val longValue: Long = 100L
val byteValue: Byte = 5B
val shortValue: Short = 5S
val doubleValue: Double = 3.14
val floatValue: Float = 3.14f
val scientific: Double = 1.23e10
```

모든 숫자 리터럴에서 밑줄로 자릿수를 묶을 수 있습니다.

```onion
val million = 1_000_000
val mask = 0xFF_FF
val flags = 0b1010_1010
val precise = 1_234.5
```

<!-- en: 19b7c161e6 -->
### 문자 리터럴

```onion
val letter: Char = 'A'
val newline: Char = '\n'
val tab: Char = '\t'
```

<!-- en: c9c81d809b -->
### 불리언 리터럴

```onion
val isTrue: Boolean = true
val isFalse: Boolean = false
```

<!-- en: 9b8083ba20 -->
### 널 리터럴

```onion
val nullable: String? = null   // null needs a nullable type (W0012 otherwise)
```

<!-- en: e844bf426f -->
## 연산자

<!-- en: d827676d34 -->
### 산술 연산자

```onion
val a: Int = 10
val b: Int = 3

val sum: Int = a + b        // 13
val diff: Int = a - b       // 7
val product: Int = a * b    // 30
val quotient: Int = a / b   // 3
val remainder: Int = a % b  // 1
```

<!-- en: 179f176bec -->
### 비교 연산자

```onion
val x: Int = 5
val y: Int = 10

x == y  // false (equal)
x != y  // true  (not equal)
x < y   // true  (less than)
x > y   // false (greater than)
x <= y  // true  (less than or equal)
x >= y  // false (greater than or equal)
```

<!-- en: 6da96c262f -->
### 논리 연산자

```onion
val a: Boolean = true
val b: Boolean = false

a && b  // false (logical AND)
a || b  // true  (logical OR)
!a      // false (logical NOT)
```

<!-- en: 9f815a4008 -->
### 대입 연산자

```onion
var x: Int = 10

x = 20       // Simple assignment
x += 5       // Add and assign
x -= 3       // Subtract and assign
x *= 2       // Multiply and assign
```

<!-- en: 960869a9b6 -->
### 증가/감소

```onion
var count: Int = 0
count++      // 1
count--      // 0
```

<!-- en: 49522c30ca -->
### 타입 변환 연산자

`as` 키워드는 타입을 변환합니다. 이어서 메서드를 호출하려면 괄호를 쓰세요.

```onion
val x: Double = 3.14
val y: Int = x as Int  // Cast to Int (3)

val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int

// When chaining method calls, parentheses are required
val btn: Object = getButton()
val text: String = (btn as JButton).getText()
```

<!-- en: 2bbb3ae3c8 -->
### 리스트 추가 연산자

`<<` 연산자는 리스트에 요소를 추가합니다.

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"
```

`StringBuilder`에서 `sb << "text"`는 `sb.append("text")`입니다.

<!-- en: 370d505098 -->
## 리스트와 맵

리스트는 대괄호 사이에 씁니다. 대부분의 경우 이것을 쓰게 됩니다. 표준 라이브러리는 배열이 아니라 언제나 리스트를 받고 돌려줍니다.

```onion
val colors = ["red", "green", "blue"]
val scores = [95.5, 87.3, 91.0]
val empty: List[String] = []          // annotate when there is nothing to infer from
```

요소는 `[]`로 읽고 쓰며, 크기는 `.size`로 얻습니다.

```onion
val first = colors[0]      // "red"
val n = colors.size        // 3
```

맵 리터럴은 키와 값을 짝짓습니다.

```onion
val ages = ["alice": 30, "bob": 25]
val lookup = ages["alice"]            // 30
val nothing: Map[String, Int] = [:]   // the empty map
```

리스트에는 파이프라인이 내장되어 있어 인덱스가 필요한 일이 거의 없습니다.

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

전체 내용은 [컬렉션](collections.md)을 참고하세요.

<!-- en: 38e2caa951 -->
### 배열

배열도 있지만 필요한 곳은 하나, Java와 주고받을 때입니다. `main(args: String[])`, 바이너리 I/O용 `byte[]`, 가변 인자가 흔한 경우입니다.

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val length: Int = buffer.length   // .length, not .size — arrays are the Java type
```

다시 파이프라인을 쓰고 싶으면 `args.toList`로 배열을 리스트로 바꾸세요.

<!-- en: 0c077656c3 -->
## 표현식

<!-- en: de218e72f2 -->
### 산술 표현식

```onion
val result: Int = (10 + 5) * 2 - 3  // 27
val average: Double = (10 + 20 + 30) / 3.0
```

<!-- en: 3e077f50a5 -->
### 문자열 연결

```onion
val firstName: String = "Alice"
val lastName: String = "Smith"
val fullName: String = firstName + " " + lastName

val age: Int = 30
val message: String = "I am " + age + " years old"
```

<!-- en: 908c534a10 -->
### 메서드 호출

```onion
// Static method call
println("Hello")

// Instance method call
val text: String = "hello"
val upper: String = text.toUpperCase()
val len: Int = text.length
```

<!-- en: dc8be68e44 -->
### 객체 생성

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
val array: String[] = new String[10]
val grid: Int[][] = new Int[2][3]    // 2 rows of 3
val rows: Int[][] = new Int[3][]     // 3 rows, each null until assigned
rows[0] = new Int[5]
```

<!-- en: 8f9ed94d94 -->
## 블록의 요소

<!-- en: 3696e3efff -->
### 블록 안의 표현식

어떤 표현식이든 블록 안에 바로 쓸 수 있습니다.

```onion
println("Hello")
var x: Int = 10
x = x + 1
```

<!-- en: e3a0c4c627 -->
### 블록 표현식

블록은 중괄호로 감쌉니다.

```onion
{
  val temp: Int = 5
  println(temp)
  // temp is only visible in this block
}
```

<!-- en: e46e696e3c -->
## 스코프와 가시성

<!-- en: 8b461c4c61 -->
### 지역 변수

메서드나 블록 안에서 선언한 변수는 그 스코프에서만 쓸 수 있습니다.

```onion
def method: void {
  val local: Int = 10
  // local is only visible here
}
```

<!-- en: f21919d478 -->
### 필드

필드는 `val` / `var`로 선언하고 `this.field`로 접근합니다.

```onion
class Example {
  var count: Int
  val name: String = "default"

  public:
    def increment: void {
      this.count = this.count + 1
    }
}
```

<!-- en: 372ecccc04 -->
### 접근 제한자

멤버는 기본적으로 비공개입니다. 공개 멤버에는 `public:`을 씁니다.

```onion
class Person {
  val ssn: String = "000-00-0000"  // Private by default

  public:
    val name: String = "Alice"  // Public

    def getName: String = this.name  // Public method
}
```

<!-- en: 2354489eaa -->
## 인터페이스

인터페이스는 본문 없는 메서드 시그니처를 선언합니다. 인터페이스 전체를 한 줄에 쓸 수 있고, 본문 없는 메서드 뒤에 닫는 `}`를 같은 줄에 써도 됩니다.

```onion
interface Shape { def area(): Double }

class Circle extends Object conforms Shape {
  val r: Double
public:
  def this(r: Double) { this.r = r }
  override def area(): Double = 3.14 * this.r * this.r
}

val s: Shape = new Circle(2.0)
println(s.area())   // 12.56
```

<!-- en: e29c4f55b3 -->
## 모듈 시스템

<!-- en: ad86c77e93 -->
### import 문

Onion 코드에서 쓸 Java 클래스를 임포트합니다.

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val map: HashMap[String, String] = new HashMap[String, String]()
val file: File = new File("data.txt")
```

<!-- en: ccc8759435 -->
### 전체 한정 이름

임포트하지 않고 전체 한정 이름을 쓸 수도 있습니다.

```onion
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
```

<!-- en: c5077a3cc8 -->
## 다음 단계

- [변수와 타입](variables-and-types.md) - 타입 시스템 자세히 알아보기
- [제어 흐름](control-flow.md) - 조건문과 반복문
- [함수](functions.md) - 함수 정의와 람다
