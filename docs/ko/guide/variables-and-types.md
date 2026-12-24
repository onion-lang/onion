<!-- en: 81688c829f -->
# 변수와 타입

Onion은 정적 타입 언어입니다. 모든 변수의 타입이 컴파일 시점에 정해집니다.

<!-- en: a8bc8d5ab9 -->
## 타입 표기

지역 및 최상위 `val` / `var` 선언은 초깃값이 있으면 타입을 생략할 수 있습니다. 클래스의 필드는 `new T(...)`나 리터럴처럼 값이 타입을 드러낼 때만 생략할 수 있습니다. 초깃값이 없는 선언에는 항상 타입이 필요합니다.

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val height: Double = 5.8
```

<!-- en: 81438b58a8 -->
## 타입 시스템

<!-- en: 6833dbbb5d -->
### 기본 타입

Onion은 JVM의 모든 기본 타입을 지원합니다.

```onion
val byteVal: Byte = 127
val shortVal: Short = 32767
val intVal: Int = 2147483647
val longVal: Long = 9223372036854775807L
val floatVal: Float = 3.14f
val doubleVal: Double = 3.14159
val charVal: Char = 'A'
val boolVal: Boolean = true
```

<!-- en: 54d1c6256f -->
### 참조 타입

<!-- en: b952a1cbbd -->
#### 문자열 타입

```onion
val message: String = "Hello, World!"
val empty: String = ""
val multiline: String = "Line 1\nLine 2"
```

<!-- en: fcd6f4e79d -->
#### 클래스 타입

Java나 Onion의 모든 클래스를 타입으로 쓸 수 있습니다.

```onion
import {
  java.util.ArrayList;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val file: File = new File("data.txt")
```

<!-- en: f70bc322ae -->
#### 인터페이스 타입

```onion
import {
  java.util.List;
  java.util.ArrayList;
}

val list: List[String] = new ArrayList[String]()  // Interface type
```

<!-- en: 24f58be676 -->
### 리스트와 맵 타입

가장 많이 쓰는 것은 `List[T]`와 `Map[K, V]`입니다. 둘 다 리터럴이 있어 타입을 직접 쓸 일이 거의 없습니다.

```onion
val names = ["ann", "bo"]              // List[String], inferred
val ages  = ["ann": 30, "bo": 25]      // Map[String, Int], inferred

val empty: List[String] = []           // annotate when there is nothing to infer from
val blank: Map[String, Int] = [:]
```

표준 라이브러리는 리스트를 받고 돌려주므로, 프로그램 안에서 오가는 것은 주로 이 타입들입니다.

<!-- en: f0536133f2 -->
### 배열 타입

배열은 `Type[]`로 선언하며 주로 Java와 주고받을 때 씁니다. `main(args: String[])`, 바이너리 I/O용 `byte[]`, 가변 인자가 그 예입니다.

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val n = buffer.length     // .length for an array, .size for a list
```

다시 파이프라인을 쓰고 싶으면 `args.toList`로 배열을 리스트로 바꾸세요.

<!-- en: ca815a5208 -->
### 널 타입과 널 허용 타입

`null` 리터럴은 참조 타입에 대입할 수 있습니다. 널을 더 안전하게 다루려면 널 허용 타입(`T?`)을 쓰세요.

```onion
// Traditional (allows null implicitly)
val maybeString: String = null
val maybeObject: Object = null

// Recommended: Explicit nullable types
val safeName: String? = null        // Clearly nullable
val definite: String = "hello"      // Cannot be null
val upper: Object? = safeName?.toUpperCase()  // Safe call
```

널 허용 타입과 안전 호출 연산자(`?.`)는 [널 안전성](null-safety.md)에서 자세히 설명합니다.

<!-- en: 7dba8e4c01 -->
### 바닥 타입(Nothing)

`Nothing`은 모든 타입의 하위 타입이며, `return`, `throw`, `break`, `continue`처럼 값을 돌려주지 않는 표현식에 쓰입니다.

<!-- en: 9fe479f218 -->
## 타입 변환

<!-- en: 7a55f9b963 -->
### `as` 연산자 사용하기

`as` 변환 연산자로 타입을 바꿉니다.

```onion
// Numeric casting
val x: Double = 3.14
val y: Int = (x as Int)  // 3

// Object casting
val obj: Object = "Hello"
val str: String = (obj as String)

// Random number to Int
val random: Int = (Math::random() * 100) as Int
```

<!-- en: 4e39a8e450 -->
### 자동 확대

작은 숫자 타입은 더 큰 타입으로 자동으로 확대됩니다.

```onion
val i: Int = 42
val l: Long = i  // Int → Long (automatic)
val d: Double = l  // Long → Double (automatic)
```

<!-- en: 328f1e44ee -->
### 명시적 축소

축소 변환은 명시적으로 써야 합니다.

```onion
val d: Double = 3.14
val i: Int = (d as Int)  // Must use an explicit cast
```

<!-- en: df1b6d5baa -->
## 타입 호환성

<!-- en: d5897ab911 -->
### 대입 호환성

다음 중 하나에 해당하면 값을 변수에 대입할 수 있습니다.

1. 타입이 완전히 같다
2. 값의 타입이 변수 타입의 하위 타입이다
3. 자동 확대가 적용된다(기본 타입)

```onion
import { java.util.ArrayList; java.util.List; }

// Same type
val s1: String = "Hello"
val s2: String = s1  // OK

// Subtype
val arrayList: ArrayList[String] = new ArrayList[String]()
val list: List[String] = arrayList  // OK (ArrayList implements List)

// Widening
val i: Int = 42
val l: Long = i  // OK (Int → Long)
```

<!-- en: af0a3486c8 -->
## 변수의 스코프

<!-- en: 73b57e1291 -->
### 지역 변수

메서드나 블록 안에서 선언한 변수입니다.

```onion
def method: void {
  val local: Int = 10
  if true {
    val nested: Int = 20
    println(local)   // OK
    println(nested)  // OK
  }
  // println(nested)  // ERROR: nested not in scope
}
```

<!-- en: a39d4e674d -->
### 필드

필드는 `val` / `var`로 선언하고 `this.field`로 접근합니다.

```onion
class Counter {
  var count: Int

  public:
    def this {
      this.count = 0  // Initialize member
    }

    def increment: void {
      this.count = this.count + 1  // Access member
    }

    def getCount: Int = this.count  // Return member value
}
```

<!-- en: 5f7e91f0c4 -->
### 정적 변수

정적 멤버는 인스턴스가 아니라 클래스에 속합니다.

```onion
class MathUtils {
  public:
    static val PI: Double = 3.14159

    static def square(x: Double): Double = x * x
}

// Access static members
val pi: Double = MathUtils::PI
val result: Double = MathUtils::square(5.0)
```

<!-- en: aa5fc1d117 -->
### 여러 파일의 최상위 값

프로젝트의 파일들은 함수와 마찬가지로 서로의 최상위 `val`과 `var`를 이름으로 참조할 수 있습니다.

```onion
// src/config.on
val names = ["a", "b"]
def size(): Int = names.size
```

```onion
// src/main.on
println(names[0])   // a
println(size())     // 2
```

- **실행되는 파일**은 다른 문장들과 함께 순서대로 값을 정합니다.
- **그 밖의 파일**은 값을 읽는 함수, 메서드, 클래스가 쓰이기 직전에 모든 값을 한꺼번에 정합니다. 그 파일의 다른 문장은 실행되지 않으며, 거기서 `args`는 비어 있습니다.
- 파일 자신의 이름이 우선합니다. 다른 두 파일이 함께 선언한 이름은 E0002입니다.
- `var`는 `src/`의 다른 파일에서 값을 바꿀 수 있습니다. `tests/`의 테스트는 읽기만 할 수 있습니다.
- 서로 다른 파일의 두 값이 상대의 타입을 필요로 하면 한쪽의 타입을 쓰세요: `val limit: Int = ...`.

컴파일된 라이브러리의 함수와 값은 모듈과 함께 들어옵니다. 라이브러리의 `var`는 읽기 전용입니다.

```onion
import { geo.* }          // the library has `module geo`

println(area(3, 2))       // a top-level function of geo
println(names.size)       // a top-level value of geo
```

- 프로젝트 자신의 이름이 우선하고, 정적 임포트도 우선합니다. `max(1, 2)`는 모든 파일이 임포트하는 `Math::max`로 남습니다. 라이브러리의 것을 쓰려면 `geoMain::max(1, 2)`라고 쓰세요.
- 임포트한 두 라이브러리에 모두 있는 이름은 찾지 못합니다. 클래스를 함께 쓰세요: `geo.on`의 `area`는 `geoMain::area(3, 2)`입니다.
- `internal def`는 함수를 모듈 안에서만 보이게 합니다.

<!-- en: 16601c5aae -->
## 타입 추론

Onion은 지역 및 최상위 `val` / `var`의 타입을 초깃값에서 추론합니다. 클래스의 필드에는 타입을 써야 합니다. 다만 `new T(...)`나 리터럴처럼 값이 타입을 드러내면 생략할 수 있습니다.

```onion
// With explicit type
val name: String = "Alice"

// Inferred from the initializer
val age = 30         // Int
var greeting = "Hi"  // String
```

<!-- en: debba09019 -->
## 구조 분해 선언

`val (a, b) = expr`는 레코드의 구성 요소에 위치 순서대로 이름을 붙입니다(`Map.Entry`는 getKey/getValue를 씁니다). `var`를 쓰면 바꿀 수 있는 변수가 됩니다. 초깃값은 한 번만 평가되며, 개수가 맞지 않으면 컴파일 오류입니다.

```onion
record Point(x: Int, y: Int)

val (a, b) = new Point(1, 2)   // a = 1, b = 2
var (mx, my) = new Point(7, 8)
mx = mx + 1
```

`List`와 배열은 인덱스 순서로 분해됩니다. 요소가 이름보다 적으면 예외가 발생합니다.

```onion
val (key, value) = "name=Alice".split("=", 2)   // key = "name", value = "Alice"
```

`_`는 값을 무시하며 몇 번이든 쓸 수 있습니다: `val (_, _, year) = date.split("/")`. `foreach`([제어 흐름](control-flow.md))와 [후행 람다](lambda-expressions.md#trailing-lambdas)도 같은 방식으로 값을 분해합니다.

<!-- en: 770dc7d410 -->
## 제네릭 타입(Java 제네릭)

Java 제네릭 타입을 쓸 때는 `[]`로 타입 매개변수를 지정합니다.

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
}

val list: ArrayList[String] = new ArrayList[String]
val map: HashMap[String, Int] = new HashMap[String, Int]
```

<!-- en: b3a86918f8 -->
### 기본 타입을 타입 인자로 쓰기

타입 인자는 기본 타입(예: `Int`)이어도 됩니다. Onion은 JVM의 타입 소거를 쓰므로 기본 타입 인자는 호출 경계에서 박싱/언박싱됩니다.

```onion
val list: ArrayList[Int] = new ArrayList[Int]
list.add(1)
val x: Int = list.get(0)
```

<!-- en: 87b300482b -->
### 타입 인자의 무공변성

타입 인자는 **무공변**입니다. `Dog`가 `Animal`의 하위 타입이어도 `Box[Dog]`를 `Box[Animal]`에 대입할 수 *없습니다*. 이렇게 해서 힙 오염을 막습니다(그렇지 않으면 `Box[Animal]`을 통해 `Dog`가 아닌 것을 넣을 수 있습니다). 타입 인자가 똑같을 때만 호환됩니다.

```onion
class Animal { public: def this {} }
class Dog extends Animal { public: def this {} }

class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}

val bd: Box[Dog] = new Box(new Dog())
val same: Box[Dog] = bd        // OK: identical parameterization
// val wide: Box[Animal] = bd  // ERROR E0000: Box[Dog] is not a Box[Animal]
```

무공변성은 타입 *인자*에 적용됩니다. 제네릭 클래스 자체는 여전히 일반적인 하위 타입 관계를 따릅니다(예: `ArrayList[String]`은 `List[String]`입니다).

<!-- en: 7cf480db6d -->
## 함수 타입

함수는 `Function0`부터 `Function10`까지의 인터페이스로 표현됩니다.

```onion
val func: (Int) -> Int = (x: Int) -> { return x * 2; }
val result: Int = func(5)  // 10
```

대상 함수 타입을 알 수 있으면 람다 매개변수의 타입을 생략할 수 있습니다. 함수 타입을 명시하지 않으면 반환 타입은 본문에서 추론됩니다.

- `Function0` - 매개변수 없음
- `Function1` - 매개변수 하나
- `Function2` - 매개변수 둘
- ... `Function10`까지

<!-- en: 13405cb5bd -->
## 다음 단계

- [널 안전성](null-safety.md) - 널 허용 타입과 안전 호출 연산자
- [제어 흐름](control-flow.md) - if, while, for, match
- [함수](functions.md) - 함수 정의와 람다
- [클래스와 객체](classes-and-objects.md) - 객체 지향 프로그래밍
