<!-- en: cc47cf2bc1 -->
# 언어 개요

**스크립트가 자라 프로그램이 됩니다.** Onion은 JVM에서 실행되고 Java를 직접 호출하는 정적 타입 언어입니다.

Java, Kotlin, Scala를 써 봤다면 이 페이지는 대부분 익숙할 것입니다. 클래스, 인터페이스, 제네릭, 람다가 모두 예상대로 동작합니다. 이 페이지는 그런 내용을 빠르게 훑어, 다른 부분으로 바로 넘어갈 수 있게 합니다.

<!-- en: a4292f086d -->
## Onion의 용도

Onion은 작게 시작하지만 계속 작지는 않을 수도 있는 프로그램을 위한 언어입니다. 크기가 달라져도 언어는 같습니다.

| 단계 | 하는 일 | 얻는 것 |
|---|---|---|
| 스크립트 | `onion report.on` | 타입 검사를 거친 파일 하나. 타입이 있는 `main`이 플래그와 `--help`를 제공합니다 |
| 프로젝트 | `onion init`, `onion test`, `onion add` | 여러 파일, 테스트, Maven 라이브러리 |
| 릴리스 | `onion package` | Java만 있으면 실행되는 jar 하나 |

첫 단계는 [스크립팅](scripting.md)을, 나머지 두 단계는 [프로젝트 CLI](../tools/project-cli.md)를 참고하세요.

<!-- en: 161115a6e2 -->
## 외부 데이터 읽기

스크립트든 서비스든 외부에서 텍스트를 읽습니다. 대부분의 언어는 경계에서 로그 한 줄, JSON 본문, 명령줄 인자를 `String`으로 건네주고 나머지는 여러분에게 맡깁니다. Onion에서는 그 경계를 한 번만 기술하면 읽기, 쓰기, 실패 보고, CLI가 모두 그 기술에서 만들어집니다.

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}

val each = file"access.log".eachLine(Access::common())
val rows = Outcome::values(each)      // the lines that read
val bad  = Outcome::defects(each)     // the ones that didn't, with line numbers
```

천 줄짜리 로그에 손상된 줄이 다섯 개 있으면 995개의 행**과** 읽지 못한 다섯 줄을 함께 얻습니다. 대부분의 도구는 995개의 행만 주고 나머지 다섯 줄이 있었다는 사실조차 알려 주지 않습니다.

이 개념은 [Shape](shapes.md)에서 다룹니다. 아래 내용은 모두 언어의 일반적인 부분입니다.

<!-- en: acae06ca32 -->
## 설계 목표

1. **크기와 상관없이 하나의 언어** - 스크립트를 다시 쓰지 않고 프로젝트로 키웁니다
2. **정적 타입 안전성** - 간결함을 유지하면서 컴파일 시점에 오류를 잡습니다
3. **정직한 경계** - 외부 데이터를 읽지 못하면 어디서 왜 실패했는지 알려 주는 값이 됩니다
4. **Java 상호 운용성** - 어떤 Java 라이브러리든 래퍼 없이 사용합니다
5. **빌드 시점 검사** - `ensures result`가 붙은 술어는 컴파일 중에 실행됩니다
6. **JVM 성능** - 성숙한 런타임이며, 별도의 VM을 설치할 필요가 없습니다

<!-- en: 151398199e -->
## 언어의 특징

<!-- en: aafcba754a -->
### 정적 타입

모든 변수와 표현식의 타입은 컴파일 시점에 정해집니다.

```onion
val name = "Alice"          // inferred as String
val age: Int = 30
val scores = [95, 87, 91]   // inferred as List[Int]
```

타입 시스템의 구성 요소:
- 기본 타입: `Int`, `Long`, `Double`, `Float`, `Boolean`, `Byte`, `Short`, `Char`
- 참조 타입: 클래스와 인터페이스
- 배열 타입: `Type[]`
- 널 타입: `null` 값을 위한 특별한 처리
- 바닥 타입: 값을 돌려주지 않는 표현식을 위한 `Nothing`

<!-- en: 1c93b55d80 -->
### 객체 지향

Onion은 객체 지향 프로그래밍을 완전히 지원합니다.

```onion
class Animal {
  val name: String

  public:
    def this(n: String) {
      this.name = n
    }

    def speak: String {
      return "Some sound"
    }
}

class Dog(n: String) extends Animal(n) {
  public:
    def speak: String {
      return "Woof!"
    }
}
```

기능:
- **클래스** - 데이터와 동작의 캡슐화
- **상속** - 클래스는 단일 상속, 인터페이스는 여러 개 구현
- **다형성** - 메서드 오버라이딩과 오버로딩
- **접근 제어** - 공개/비공개 가시성
- **인터페이스** - 추상적인 계약

<!-- en: 9a23d6d805 -->
### 함수형 요소

Onion은 주로 객체 지향 언어이지만 함수형 프로그래밍 기능도 갖추고 있습니다.

```onion
// Lambda expressions
val filter: (Int) -> Boolean = (x: Int) -> { return x > 10; }

// Closures
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1;
    return count;
  };
}

val counter: () -> Int = makeCounter()
println(counter())  // 1
println(counter())  // 2
```

기능:
- **람다 표현식** - `(params) -> { body }` 문법으로 쓰는 익명 함수
- **클로저** - 바깥 스코프의 변수를 캡처하는 함수
- **일급 함수** - `Function0`부터 `Function10`까지의 인터페이스를 통해 값으로 다루는 함수

<!-- en: cfb1f49d72 -->
### JVM 타깃

Onion은 JVM 바이트코드로 직접 컴파일됩니다.

- 컴파일된 `.class` 파일은 표준 JVM 클래스입니다
- Java 클래스와 함께 JAR로 묶을 수 있습니다
- JVM의 성능 특성을 그대로 이어받습니다
- Java 생태계 전체를 이용할 수 있습니다

<!-- en: fe13ae686a -->
### Java 상호 운용성

Java를 매끄럽게 직접 사용할 수 있습니다.

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
  javax.swing.JFrame;
}

val list: ArrayList[String] = new ArrayList[String]()
val map: HashMap[String, String] = new HashMap[String, String]()
val window: JFrame = new JFrame("Title")
```

요점:
- `import { }`로 Java 클래스를 가져옵니다
- `new`로 Java 객체를 만듭니다
- Java 메서드를 평소처럼 호출합니다
- Java 인터페이스를 구현합니다
- Java 클래스를 상속합니다
- 정적 메서드에는 `::`로 접근합니다

<!-- en: 497e26b67d -->
## 컴파일 모델

Onion 컴파일러는 여러 단계로 이루어져 있습니다.

```
Source Code (.on)
    ↓
[Parsing] - Tokens and grammar → Untyped AST
    ↓
[Rewriting] - Normalization → Transformed AST
    ↓
[Type Checking] - Type inference & validation → Typed AST
    ↓
[Code Generation] - ASM bytecode generation → .class files
```

<!-- en: 85c0c2ea0f -->
### 컴파일 방식

1. **파일 컴파일**(`onionc`) - `.class` 파일을 만듭니다
2. **스크립트 실행**(`onion`) - 메모리에 컴파일하고 바로 실행합니다
3. **대화형 REPL**(`onion repl`) - 표현식을 대화식으로 평가합니다

<!-- en: 05a2f2643c -->
## 문법 살펴보기

<!-- en: 9ef152a93b -->
### `val` / `var`로 선언하는 필드

필드는 `val`(불변) 또는 `var`(가변)로 선언하고 `this.field`로 접근합니다.

```onion
class Counter {
  var count: Int

  public:
    def increment: void {
      this.count = this.count + 1
    }
}
```

<!-- en: 70c2006c7e -->
### `:`를 쓰는 타입 표기

타입은 콜론 뒤에 씁니다. 지역 선언에 초깃값이 있으면 타입을 생략할 수 있습니다.

```onion
val variable: Type = value
val inferred = value
def method(param: Type): ReturnType { }
```

<!-- en: a903e9c544 -->
### `::`를 쓰는 정적 접근

정적 메서드와 정적 필드에는 `::`를 씁니다.

```onion
println("Hello")
Math::random()
System::out.println("Java style")
```

기본 정적 임포트 덕분에 일부 클래스 멤버는 `::` 없이 쓸 수 있습니다(예: `onion.IO`의 `println("Hello")`). 기본 집합은 일부러 좁게 잡았습니다. 순수한 도우미 함수와, 유일한 콘솔 예외인 `onion.IO`뿐입니다. 그래서 부수 효과가 있는 줄은 그렇게 보입니다. `Files::readText`, `Http::get`, `DateTime::now`, `System::exit`는 한정된 이름으로 쓰거나 `import { onion.Files::* }`(클래스 전체) 또는 `import { java.lang.System::exit }`(멤버 하나)로 명시적으로 임포트해야 합니다. 목록은 `src/main/resources/onion/default-static-imports.txt`에 있습니다.

<!-- en: 96a9e816ba -->
### `as`를 쓰는 타입 변환

타입 변환 표현식에는 `as` 연산자를 씁니다.

```onion
val x: Double = 3.14
val y: Int = (x as Int)  // Cast to Int

val obj: Object = "string"
val str: String = (obj as String)  // Cast to String
```

<!-- en: 21722a4357 -->
### `match`를 쓰는 패턴 매칭

switch와 비슷한 패턴 매칭입니다.

```onion
value match {
  case 1 | 2 | 3 =>
    println("Small")
  case 4 | 5 | 6 =>
    println("Medium")
  case _ =>
    println("Large")
}
```

<!-- en: 52ac9e56ee -->
## Java와 무엇이 다른가요?

| 기능 | Java | Onion |
|---------|------|-------|
| 필드 선언 | `Type field` | `val/var field: Type` |
| 변수 선언 | `Type variable` | `val/var variable[: Type] = value` |
| 정적 접근 | `Class.method()` | `Class::method()` |
| 타입 변환 | `(Type) value` | `value as Type` |
| 람다 문법 | `(x) -> x + 1` | `x -> x + 1` |
| 패턴 매칭 | `switch`(Java 14+) | `match` |
| 리스트에 추가 | `list.add(x)` | `list << x` |

<!-- en: f479f095ff -->
## 현재의 제한 사항

1. **견고성** - 변이 퍼저, 크래시 재현 모음, 코드 생성 정확성 테스트로 크래시와 잘못된 컴파일이 없다는 기준을 지킵니다. 그래도 크래시나 잘못된 컴파일을 만나면 최소 재현 예제를 제보해 주세요
2. **타입이 소거되는 제네릭** - 런타임에는 타입 인자 정보가 없습니다. 타입 인자는 무공변입니다(변성이나 와일드카드가 없습니다)
3. **꼬리 호출 최적화** - 직접 자기 재귀와 상호 재귀를 다루며, 일반적인 연속 전달 스타일은 다루지 않습니다
4. **진단 메시지** - 일부 오류는 이상적인 시점보다 늦은 단계에서 보고됩니다

`run/` 디렉터리의 예제는 올바르게 컴파일되고 실행되는 것을 확인했습니다.

<!-- en: 09b2a7b422 -->
## 다음 단계

- [기본 문법](basic-syntax.md) - 기초 배우기
- [클래스와 객체](classes-and-objects.md) - 객체 지향 프로그래밍
- [Java 상호 운용성](java-interop.md) - Java 라이브러리 사용하기
