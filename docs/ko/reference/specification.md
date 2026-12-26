<!-- en: 2b9b93955e -->
# 언어 명세

이 페이지는 현재 컴파일러가 구현한 Onion의 구문과 의미를 요약합니다. 구문의 기준은 파서인 `OnionFastParser.on`입니다.

<!-- en: fe2f18f744 -->
## 어휘 구조

<!-- en: aacfefb60c -->
### 키워드

```
abstract     and          as           break        case         catch
class        const        continue     def          do           else
enum         extends      extension    false        final        finally
for          foreach      forward      goto         if           import
instance     interface    internal     is           module       new
null         or           override     private      protected    public
record       return       sealed       self         static       super
synchronized this         throw        throws       trait        true
try          type         val          var          volatile     while
yield
```

키워드는 백틱으로 감싸면 식별자로 쓸 수 있습니다: `` `class` ``.

다음 두 부류는 키워드일 수 없는 자리에서 백틱이 필요 없습니다.

- `type`, `record`, `instance`, `forward`는 뒤에 선언이 오지 않으면 이름입니다: `val type = 1`, `record Token(type: Kind)`, `foreach record in rows { }`.
- `class`, `this`, `super`, `new`를 제외한 모든 키워드는 `.`, `?.`, `::` 뒤에서, 그리고 시그니처가 있는 `def` 뒤에서 이름입니다: `p.or(q)`, `token.type()`, `Thread::yield()`, `def is(kind: Kind): Boolean`.

`self`는 여전히 예약어이지만 폐지되었습니다. 쓰면 오류 E0117입니다. 현재 인스턴스는 `this`로 적으세요.

<!-- en: aac8b38130 -->
### 식별자

- 문자나 밑줄로 시작하고, 문자, 숫자, 밑줄이 이어집니다
- 대소문자를 구별합니다

<!-- en: 4149cd9a83 -->
### 리터럴

**정수 리터럴**(모든 숫자 리터럴에서 밑줄로 자릿수를 묶을 수 있습니다):
- 10진수: `42`, `1_000_000`
- 16진수: `0xFF`, `0xFF_FF`
- 2진수: `0b1010`, `0b1010_1010`
- 8진수: `077`

접미사가 타입을 정합니다: `B`(Byte), `S`(Short), `L`(Long). 접미사가 없는 정수는 `Int`입니다.

**부동소수점:** `3.14`, `1.23e10`, `1_234.5`. 기본은 `Double`이고, `f`/`F`는 `Float`, `D`는 명시적인 `Double`입니다.

**문자열:** 일반적인 이스케이프를 쓰는 `"text"`, 여러 줄에는 `"""..."""`. 문자열 보간은 `#{expr}`로 표현식을 넣습니다(그 안에 문자열 리터럴을 중첩할 수 있습니다). `#{expr,8}`은 값을 8칸으로 채워 오른쪽 정렬하고, `#{expr,-8}`은 왼쪽 정렬합니다. `#{expr:.2f}`는 수의 형식을 지정합니다. [Format](stdlib.md#format-module)을 참고하세요.

**문자:** `'A'`, `'\n'`. **불리언:** `true`, `false`. **널:** `null`.

**컬렉션 리터럴:** `[1, 2, 3]`은 `List`를, `["a": 1, "b": 2]`는 삽입 순서를 지키는 `Map`을 만듭니다. `[:]`는 빈 맵입니다.

**범위:** `a..b`(끝 포함)와 `a..<b`(끝 제외). 컬렉션을 실제로 만들지 않고 `foreach`로 순회할 수 있습니다. `Int` 두 개는 `onion.Range`가 됩니다. 양 끝이 `Long`, `Char`, `LocalDate`인 범위도 순회할 수 있고, 순서가 있는 그 밖의 타입은 `in`에만 답합니다. [다른 값의 범위](stdlib.md#ranges-of-other-values)를 참고하세요.

<!-- en: 81438b58a8 -->
## 타입 시스템

<!-- en: 40440dd8d8 -->
### 기본 타입

| 타입 | 크기 |
|------|------|
| `Byte` / `Short` / `Int` / `Long` | 8/16/32/64비트 정수 |
| `Float` / `Double` | IEEE 754 |
| `Char` | 16비트 유니코드 |
| `Boolean` | `true`/`false` |

대문자로 시작하는 이름은 기본 타입을 가리킵니다. 박싱된 래퍼 클래스는 `JByte`, `JInteger`, `JDouble` 등으로 쓸 수 있습니다. `Object`/`Number`가 필요한 자리에서는 자동으로 박싱됩니다.

<!-- en: 698272662e -->
### 참조 타입

- **클래스/인터페이스 타입**, 타입 인수를 적용한 제네릭 포함: `List[String]`, `Box[T]`
- **배열 타입**: `T[]`, `T?[]`(널 가능 요소), 다차원 `T[][]`
- **함수 타입**: `Int -> Int`, `(Int, Int) -> String`
- **널 가능 타입**: `T?`, 아래에서 설명합니다
- **널 타입**(`null`의 타입)과 **바닥 타입**(`return`/`throw`/`break`/`continue`처럼 돌아오지 않는 표현식)

<!-- en: 2d97681940 -->
### 널 가능 타입과 널 안전성

`T`는 `null`을 담을 수 없고 `T?`는 담을 수 있습니다. `T → T?`는 암시적으로 넓혀지고, `T? → T`는 값을 꺼내야 합니다.

- `x?.member`: 안전한 호출, 결과는 널 가능으로 넓혀집니다
- `xs?[i]`, `xs?[1..3]`: 안전한 인덱싱
- `x ?: default`: 엘비스 연산자. 대체 값이 널일 수 없으면 결과 타입은 널 가능이 아니게 됩니다
- `x!!`: 널이 아님을 단언합니다(널이면 `NullPointerException` 발생)
- 스마트 캐스트: `if x != null { ... }`은 불변 지역 변수와 대입된 적이 없는 매개변수를 좁힙니다. `is` 검사도 비슷하게 좁히고, `!(cond)`는 좁혀지는 분기를 맞바꿉니다
- `task.due()`처럼 매번 같은 값을 주는 경로도 마찬가지입니다. 불변 지역 변수, `this`, 정적 `val`에서 시작하는 레코드 구성 요소와 `val` 필드입니다. `a?.b() != null`은 `a`와 `a.b()`를 모두 좁힙니다
- 널 가능이 아닌 타입에 `null` 리터럴을 대입하면 경고(W0012)가 나옵니다
- `Object`는 널 가능한 값을 모두 받습니다(Scala의 `Any`처럼 최상위 타입입니다)

<!-- en: 2d0155a2ca -->
### 제네릭

타입 소거 기반의 제네릭이며 `[]` 구문을 씁니다: `class Box[T]`, `def first[T](xs: List[T]): T`, `record Pair[A, B](first: A, second: B)`. 타입 인수에는 와일드카드 `?`, `? extends T`, `? super T`를 쓸 수 있습니다.

기본 타입을 타입 인수로 쓸 수 있습니다. 내부에서는 박싱되므로(`Int` -> `Integer`), Onion 코드는 `Comparator[Int]` 같은 Java 제네릭 인터페이스를 기본 타입 매개변수로 구현할 수 있습니다. 컴파일러는 소거된 박싱 시그니처와 기본 타입 구현 사이에 필요한 브리지 메서드를 만듭니다.

```onion
class IntComparator conforms Comparator[Int] {
public:
  def compare(a: Int, b: Int): Int {
    return a - b
  }
}

val nums: List[Int] = [5, 1, 3]
Collections::sort(nums, new IntComparator())
```

타입 매개변수의 널 가능성은 Kotlin을 따릅니다.

- 그냥 `[T]`는 널 가능한 타입 인수를 받습니다(`Box[String?]`). 제네릭 본문 안에서 타입이 `T`인 값의 멤버에는 바로 접근할 수 없고(E0057), `?.`, `?:`, `!!`나 널 검사로 먼저 좁혀야 합니다
- `[T extends B]`는 `T`를 널 가능이 아닌 타입으로 제한하고 바로 접근할 수 있게 합니다. `[T extends B?]`는 상한 `B`를 유지하면서 다시 널 가능을 허용합니다
- Java 클래스에서 온 타입 변수는 *플랫폼* 타입이며, 양쪽 방향 모두 너그럽습니다

<!-- en: 0faf91adc8 -->
### 타입 변환

넓히는 변환(`Byte → Short → Int → Long → Float → Double`, `Char → Int`)은 자동입니다. 좁히는 변환에는 `as`가 필요합니다.

```onion
val i: Int = (3.14 as Int)
```

`as`는 참조 캐스트이기도 합니다: `(obj as JButton).getText()`. `expr is Type`은 런타임 타입을 검사합니다.

<!-- en: bd0612b2e9 -->
## 선언

<!-- en: f56d9f4804 -->
### 변수

```onion
val name: Type = expr     // immutable
var name: Type = expr     // mutable
val inferred = expr       // local type inference
val (a, b) = recordValue  // destructuring (records / Map.Entry / a List or array by index)
```

<!-- en: 057c4286e1 -->
### 함수

```onion
def name(param: Type, opt: Type = default): ReturnType { body }
def name(param: Type): ReturnType = expression      // expression body
def vararg(parts: String...): String { ... }        // varargs
def generic[T](x: T): T { ... }                     // method type params
```

호출할 때 인수를 이름으로 줄 수 있습니다(`f(b = 2, a = 1)`). 생략한 매개변수에는 기본값이 들어갑니다. 메서드, 생성자, 레코드 모두 이름 붙인 인수와 기본값을 지원합니다. 인수는 적힌 순서대로 평가됩니다.

<!-- en: 1b62c73e46 -->
### 클래스

```onion
class Name [TypeParams] [(primary params)] [extends Super[(args)]] [conforms I1, I2] {
  sections
}
```

**주 생성자:** `val`/`var` 매개변수는 자동으로 대입되는 공개 필드(final 또는 변경 가능)를 선언합니다. 앞에 접근 수준을 쓰면 그 접근 수준의 필드가 됩니다(`private val key: String`). 일반 매개변수는 생성자 안에만 존재합니다. `extends Super(args)`와 인스턴스 필드 초기화 식은 읽을 수 있지만 메서드는 읽을 수 없습니다(E0002). 클래스 본문은 생략할 수 있습니다.

```onion
class Point(val x: Int, val y: Int)
class Dog(name: String, val breed: String) extends Animal(name)
```

**보조 생성자**는 `def this`로 선언하고 `: this(...)`로 같은 클래스의 다른 생성자에 위임합니다. 주 생성자가 있는 클래스(매개변수 목록이나 `extends`의 인수, 또는 둘 다 있는 클래스)에서는 모든 보조 생성자가 주 생성자에 위임해야 합니다(E0087). 매개변수 없는 `def this { ... }` 하나만 예외이며, 생성할 때마다 필드 초기화 식 다음에 실행됩니다. 상위 클래스의 생성자를 호출하고 `val`/`var` 매개변수 필드를 저장하는 것은 주 생성자뿐입니다. 주 생성자가 없는 클래스는 `def this` 생성자를 선언할 수 있으며, 이들은 상위 클래스의 인수 없는 생성자를 암시적으로 호출합니다.

```onion
def this(params) : this(args) { body }   // delegate to a sibling constructor
def this(params) { body }                // only in a class with no primary
def this(params) throws E1, E2 { body }  // `throws` as on a method, after any `: this(args)`
```

멤버는 기본적으로 비공개이며, `public:` / `protected:` / `private:` 섹션이 접근 범위를 정합니다. `internal` 멤버는 섹션의 영향을 받지 않습니다. 자기 모듈에서만 보이고 JVM에서는 패키지 전용이며, `internal` 타입도 같습니다. 접근 제한자가 없는 Java 멤버나 클래스도 마찬가지로 그 패키지와 이름이 같은 모듈에서만 쓸 수 있습니다. `static def`는 정적 메서드를, `static val`은 상수를 선언합니다. 필드 초기화 식은 주 생성자가 매개변수를 저장한 뒤 선언 순서대로, 주 생성자 안에서만 실행됩니다. `: this(...)`나 `extends B(...)`의 인수 안에서는 `this`도 필드도 읽을 수 없습니다(E0090). 위임이 순환하면 거부됩니다(E0088). 레코드와 enum은 다른 생성자를 선언할 수 없습니다(E0089). 레코드는 매개변수도 `return`도 없는 `def this { ... }`를 하나 선언할 수 있습니다. 이것은 정규 생성자 안에서, 구성 요소가 저장되기 전에 그 값을 대상으로 실행됩니다.

<!-- en: 4afc9a3101 -->
### 인터페이스

```onion
interface Greeter {
  def name(): String                                  // abstract
  def greet(): String { return "Hello, " + this.name() }  // default method
  def shout(): String = "HEY " + this.name()          // expression body
  static def polite(name: String): String = "Dear " + name  // Greeter::polite("Ann")
}
```

본문이 있는 메서드는 JVM의 기본 메서드로 컴파일됩니다. `sealed interface`는 구현을 컴파일 단위 안으로 제한하고 `match`의 완전성 검사를 켭니다. 클래스 파일에는 Java처럼 하위 타입이 나열됩니다. 그래서 다른 모듈의 `match`도 검사되고, 그곳의 클래스나 람다는 이 인터페이스를 구현할 수 없습니다(E0018).

<!-- en: 61a9ad3897 -->
### 애너테이션 타입

```onion
annotation Route(path: String, method: String = "GET") on METHOD, TYPE retention RUNTIME
```

Java 코드와 리플렉션에서 쓸 애너테이션 타입을 선언합니다.

- 구성 요소는 기본 타입, `String`, `Class`, enum, 다른 애너테이션, 또는 이들의 1차원 배열입니다.
- 기본값은 리터럴이며, 배열이라면 리터럴의 리스트입니다.
- `on`은 `java.lang.annotation.ElementType`의 이름을 나열합니다. 모든 선언에 허용하려면 생략하세요.
- `retention`은 `SOURCE`, `CLASS`, `RUNTIME`(기본값) 중 하나입니다.

그 밖의 것은 E0120입니다. Onion 코드는 아직 자신의 선언에 이런 애너테이션을 붙일 수 없습니다.

<!-- en: df3af3af3e -->
### 중첩 타입

클래스, 레코드, enum의 본문은 어느 접근 섹션에서든 `class`, `record`, `interface`, `enum` 타입을 선언할 수 있습니다. 인터페이스나 trait의 본문도 가능하며, 그 중첩 타입은 공개입니다.

```onion
class Parser {
public:
  record Result(n: Int)
  static def run(): Result = new Result(1)
}
val r: Parser.Result = Parser::run()
```

중첩 타입은 정적입니다. 자신을 담은 타입의 인스턴스를 가지지 않고, 그 타입 매개변수도 보지 못합니다. 담은 타입의 안(과 그 안에 중첩된 타입의 안)에서는 단순한 이름이 먼저 해석되고, 밖에서는 `Host.Name`입니다. 멤버 클래스 `Host$Name`으로 컴파일됩니다. `private:` 섹션이나 첫 섹션 앞에 적은 중첩 타입의 이름은 이를 감싸는 가장 바깥 타입 안에서만 쓸 수 있습니다(E0015). 중첩된 `case` enum의 각 경우는 그 enum과 같은 타입 안에 중첩됩니다.

<!-- en: 646182625b -->
### 레코드

```onion
record Point(x: Int, y: Int)
record Pair[A, B](first: A, second: B) conforms SomeInterface
```

구성 요소는 공개 접근자 *메서드*(`p.x()`)가 있는 비공개 final 필드가 되고, `equals`/`hashCode`/`toString`/`copy`가 만들어집니다. `copy`는 전체 복제와, 위치나 이름을 지정한 부분 복사(`p.copy(y = 9)`)를 지원합니다. 레코드는 `val (a, b) = p`와 `match` 패턴에서 구조 분해됩니다.

레코드는 클래스나 enum처럼 메서드를 담은 `{ ... }` 본문도 가질 수 있습니다. 인스턴스 메서드, 정적 팩터리, 비공개 보조 메서드, 연산자 메서드가 들어갑니다. 첫 접근 섹션 앞의 멤버는 클래스와 마찬가지로 비공개입니다. 메서드에서는 생성된 접근자를 쓸 수 있습니다.

```onion
record Fraction(num: Int, den: Int) {
public:
  static def of(n: Int, d: Int): Fraction { ... }
  def plus(o: Fraction): Fraction =            // backs the `+` operator
    Fraction::of(num() * o.den() + o.num() * den(), den() * o.den())
}
```

본문에는 필드도 선언할 수 있습니다. `static val`은 레코드 타입의 상수입니다(`Fraction::ZERO`). 인스턴스 필드는 구성 요소가 저장된 뒤 초기화되며, `copy`를 포함해 만들 때마다 실행됩니다. 이것은 구성 요소가 아니므로 `equals`, `hashCode`, `toString`, `copy`, 패턴은 이를 무시하고, 구성 요소와 이름이 같은 필드는 E0009입니다.

<!-- en: 6a7068fd9d -->
#### 패턴이 붙은 레코드(`from re"..."`)

구성 요소 목록 바로 뒤(`conforms` 상위 타입 앞)에 정규식 리터럴을 붙이면, 레코드가 그 모양에서 타입이 있는 파서를 얻습니다. `from`은 소프트 키워드이며 바로 뒤에 정규식 리터럴이 올 때만 인식되므로, 평소에는 일반 식별자로 쓸 수 있습니다.

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"
```

정적 메서드 두 개가 만들어집니다.

- `Access::parse(s: String): Access?`: 문자열 전체에 대한 고정 매치. 각 캡처 그룹은 해당 구성 요소에 선언된 타입으로 변환되고, 성공하면 레코드를 돌려줍니다. 매치하지 않거나 **또는** 변환에 실패하면(예: 숫자가 아닌 `status`) `null`을 돌려주며, 이는 스마트 캐스트나 엘비스 연산자와 잘 어울립니다.
- `Access::parseAll(text: String): List[Access]`: `text`를 줄로 나누어 각각 파싱하고, `null`을 버린 뒤 매치한 결과를 돌려줍니다.

지원하는 구성 요소 타입은 스칼라 `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, enum, `java.time` 값, `BigDecimal`, `BigInteger`, `UUID`, `URI`, 그리고 어느 것이든 그 `T?`입니다. 캡처 그룹의 수는 구성 요소의 수와 같아야 하고 정규식은 유효해야 합니다. 둘 다 컴파일할 때 검사합니다(수가 다르면 **E0060**, 정규식이 잘못되면 **E0059**). 지원하지 않는 구성 요소 타입은 **E0061**입니다.

<!-- en: ec0302bea4 -->
#### `shape`: 레코드의 이름 붙은 경계

레코드의 중괄호 본문 안에 적은 `shape name = re"..."` 절은 `Shape[R]`을 돌려주는 정적 메서드를 만듭니다. `Shape[R]`은 텍스트와 레코드 사이의 대응이며, 그 자체가 값이고 양방향일 수 있습니다. `shape`는 이 위치에서만 인식되는 소프트 키워드이므로, 평소에는 일반 식별자로 쓸 수 있습니다.

```onion
record Access(time: String, method: String, path: String, status: Int) {
  shape v1 = re"(\S+) (\w+) (\S+) (\d+)"
  shape v2 = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
}

val rows = Access::v1().eachLine(logText)
```

패턴 대신 형식의 이름을 적으면, 한 줄이 아니라 구조화된 문서를 읽을 수도 있습니다.

```onion
record Person(name: String, age: Int) {
  shape doc = json
  shape cfg = yaml
}
```

여기서는 구성 요소의 이름이 문서의 키입니다. 빠진 키와 타입이 틀린 값은 결함이며, 형식이 잘못된 문서는 실패한 줄을 알려 줍니다. 알 수 없는 형식 이름은 **E0076**입니다.

`json`, `yaml`, `toml` shape의 구성 요소는 스칼라에 그치지 않습니다. enum, `java.time`의 값, `BigDecimal`, `BigInteger`, `UUID`, `URI`, 스스로 이런 shape를 선언한 레코드나 `case` enum(첫 번째 json shape로, 없으면 첫 번째 yaml이나 toml shape로 읽습니다), 그것들의 `List[T]`와 `Map[String, T]`, 그리고 이 모든 것의 `T?`(키가 없거나 `null`이어도 됨)를 쓸 수 있습니다. 키가 없으면 구성 요소의 기본값이 있을 때 그것을 쓰며, `config`도 같습니다. 구조 안쪽의 결함에는 경로가 붙고(`actions[2].owner`), `jsonSchema()`는 `json` shape가 읽는 문서를 JSON Schema로 기술합니다. `config`와 정규식 shape에는 리스트, 맵, 중첩된 레코드를 쓸 수 없습니다(절의 이름을 알려 주는 **E0061**).

레코드 하나에 **여러** shape를 둘 수 있고 형식은 무엇이든 됩니다. 정규식 shape에서는 구성 요소의 타입, 그룹 수(**E0060**), 정규식(**E0059**)을 `from`과 똑같이 검사합니다.

shape에는 있고 `from`에는 없는 것:

- **실패가 위치를 가진 값입니다.** `parse`는 `Outcome[R]`을 돌려주고, 모든 결함은 자신이 어디서 왔는지 말해 줍니다. 텍스트 전체가 매치하지 않으면 결함의 `path`는 비어 있습니다. `from`의 `parse`는 어떤 실패든 `null`을 돌려줍니다.
- **잘못된 필드를 한꺼번에 알려 줍니다.** `"abc,def"`를 `Int` 두 개로 읽으면 결함 두 개가 보고됩니다.
- **줄을 잃지 않습니다.** `eachLine`은 줄마다 `Outcome`을 하나씩 돌려줍니다. `Outcome::values`는 읽은 행을, `Outcome::defects`는 실패한 줄을 줄 번호와 함께 줍니다. `parseAll`은 그런 줄을 버립니다.
- **출력할 수 있는지 알려 줍니다.** `\s+` 구분자처럼 패턴을 적는 방법이 하나로 정해지지 않으면 `canPrint()`는 `false`입니다.

shape는 호출할 때마다 다시 만들어지므로, 입력을 많이 읽을 때는 `val`에 담아 두세요. 직접 선언하지 않은 타입에 대한 shape는 일반 API인 `onion.Shapes::regex`로 똑같이 만들 수 있습니다.

<!-- en: be44eff58f -->
#### `derive!`: 레코드의 직렬화 파생

레코드의 구성 요소 목록 뒤에 `derive!(Format, ...)`를 적으면 컴파일러가 직렬화 메서드를 작성합니다. `from re"..."` 절 뒤, `conforms` 앞에 옵니다.

```onion
record User(name: String, age: Int) derive!(Json)
record Config(host: String, port: Int, debug: Boolean) derive!(Json, Yaml)
record Point(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json, Yaml)
  conforms Printable
```

지원하는 표시는 **`Json`**과 **`Yaml`**이며, 알 수 없는 표시는 **E0063**입니다. 컴파일러는 표시마다 레코드에 정적 메서드 두 개를 만듭니다.

| 표시 | 만들어지는 메서드 | 만들어지는 메서드 |
|--------|-------------------|-------------------|
| `Json` | `R::fromJson(s: String): R?` | `R::toJson(v: R): String` |
| `Yaml` | `R::fromYaml(s: String): R?` | `R::toYaml(v: R): String` |

파생된 메서드는 정적입니다. 값에 대한 호출 `v.toJson()`은 `R::toJson(v)`를 실행하며, `toYaml`과 `toMap`도 같습니다. 같은 이름의 메서드, 구성 요소, 확장이 있으면 그쪽이 우선합니다. `record P(toJson: Int, n: Int) derive!(Json)`에서 `p.toJson()`은 구성 요소의 접근자이고 `P::toJson(p)`는 직렬화 메서드입니다.

`Json`은 `R::fromJsonList(s: String): List[R]`도, `Yaml`은 `R::fromYamlList(s: String): List[R]`도 제공합니다. 둘 다 최상위 리스트를 읽습니다. 맞지 않는 요소는 건너뜁니다. 텍스트의 형식이 잘못되었거나 최상위가 리스트가 아니면 빈 리스트가 됩니다.

- `fromJson`과 `fromYaml`은 텍스트를 파싱할 수 없거나 값을 변환할 수 없으면 `null`을 돌려줍니다. 예외를 던지지 않습니다.
- 구성 요소가 NaN이나 무한대이면 `toYaml`은 `IllegalArgumentException`을 던집니다. YAML로는 다시 읽을 수 없기 때문입니다. `toJson`은 그 자리에 `null`을 쓰고, 그 결과를 `fromJson`으로 읽으면 `null`이 돌아옵니다.
- 유한한 값이라면 갔다가 돌아와도 같은 값입니다: `fromJson(toJson(v)) == v`.

지원하는 구성 요소 타입은 스칼라 `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, enum, `java.time` 값, `BigDecimal`, `BigInteger`, `UUID`, `URI`, 그리고 어느 것이든 그 `T?`입니다. 날짜와 enum은 문자열로, `BigDecimal`은 모든 자릿수를 갖춘 수로 씁니다. 다른 타입의 구성 요소는 **E0062**입니다. `derive!`는 같은 레코드에서 `from re"..."`와 함께 쓸 수 있으며, 두 기능은 서로 독립적입니다.

<!-- en: 2869c2b6ee -->
#### 계약 술어: 컴파일할 때의 명세 검사

`Boolean`을 돌려주고 `ensures result`라고 적은 `static def`는 **계약 술어**입니다. 컴파일러는 빌드할 때 이를 실행합니다(타입 검사 뒤, 기본값인 `--contracts check`일 때). 실패한 술어는 런타임 오류가 아니라 **컴파일 오류**입니다. 최상위에서는 같은 술어를 일반 `def`로 적습니다.

```onion
record Pt(x: Int, y: Int) from re"(-?\d+),(-?\d+)" {
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::parse(Pt::format(p)) == p
  static def parsesThreeFour(): Boolean
    ensures result
    = Pt::parse("3,4") == new Pt(3, 4)
}
```

**매개변수가 없으면** 구체적인 단언입니다. 컴파일러가 평가해서 `true`를 요구합니다. `false`이거나 예외가 발생하면 **E0113**으로 컴파일에 실패합니다.

**매개변수가 있으면** 성질입니다. 컴파일러는 매개변수마다 표본 값(경계값, 음수, 무작위 값)을 만들어 술어를 실행합니다. 거짓이 되는 표본이 있으면 **E0113**으로 컴파일에 실패하고, 반례와 이를 재현하는 `--contract-seed` / `--contract-samples`를 보고합니다. 매개변수는 `derive!`가 지원하는 스칼라 타입(`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`)이나 레코드 타입 자신일 수 있습니다. 표본을 만들 수 없는 매개변수 타입도 E0113이며, 말없이 건너뛰지 않습니다.

술어의 표시는 `ensures result` 그 자체뿐입니다. `ensures result == (x > 0)`처럼 다른 사후 조건을 가진 `Boolean` 함수는 함수를 설명하는 것이며 실행되지 않습니다.

블록 본문은 `return`으로 끝나고, 표현식 본문은 `= expr`를 씁니다.

```onion
record R(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json) {
public:
  static def textRoundtrip(r: R): Boolean
    ensures result
    = R::parse(R::format(r)) == r
  static def jsonRoundtrip(r: R): Boolean
    ensures result
    = R::fromJson(R::toJson(r)) == r
}
```

이 성질은 컴파일할 때마다 검사됩니다. 패턴을 바꿔서 왕복이 깨지면 빌드가 실패합니다.

<!-- en: 2eca2ac649 -->
### Enum

```onion
enum Color { RED, GREEN, BLUE }

enum Planet(mass: Double) {
  MERCURY(3.3e23),
  EARTH(5.97e24)
public:
  def heavierThan(other: Planet): Boolean = this.mass() > other.mass()
}
```

enum은 JVM의 enum으로 컴파일되며 `name()`, `ordinal()`, `values()`, `valueOf(String)`이 동작합니다. 레코드 방식의 매개변수는 접근자가 있는 final 필드가 됩니다. 상수 목록 뒤의 멤버는 메서드와 필드를 선언하며, 첫 접근 섹션 앞의 멤버는 비공개입니다. `static val`은 상수들 다음에 초기화되고, 타입이 그 enum 자신인 것(`static val first: Color = Color::RED`)은 상수가 아니어서 `values()`와 `match`에 포함되지 않습니다. 매개변수는 기본값을 선언할 수 있고(`enum Level(code: Int, tag: String = "")`), 인수를 생략한 상수는 레코드처럼 기본값을 받습니다(`LOW(1)`). `new R(...)`처럼 인수에 이름을 붙일 수도 있습니다: `HIGH(9, tag = "!")`. `case _`가 없으면 enum에 대한 `match`는 빠진 경우가 없는지 검사합니다.

<!-- en: 58a5e1f5c5 -->
#### 대수적 데이터 타입(`case` 경우)

`case` 키워드를 쓰면 경우마다 자신의 필드를 선언하므로, `enum`은 동질적인 `java.lang.Enum`이 아니라 곱의 합(Scala 3 방식의 ADT)이 됩니다.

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
```

`case` 방식의 enum은 경우마다 `record`가 하나씩 있는 `sealed interface`로 변환됩니다(enum 본문의 메서드는 인터페이스의 기본 메서드가 됩니다). 그래서 완전성 검사(`E0042`)와 `match` 패턴이 적용됩니다. 값을 가진 경우에는 타입이 있는 필드와 접근자가 있고, 단일 경우(`case Origin`)는 필드가 없는 레코드로 `new Origin()`으로 만듭니다. `Shape.Circle`은 `Circle`과 같은 레코드를 가리킵니다. 이런 enum은 `java.lang.Enum`이 아니라 봉인된 계층이므로 `values()`/`valueOf()`/`ordinal()`이 없습니다. enum 전체의 공유 매개변수와 `case` 경우를 섞으면 컴파일 오류(E0098)이고, 본문에 필드나 `def this`를 두어도 오류(E0121)입니다.

이런 enum은 첫 번째 case 앞에 JSON shape를 선언할 수 있습니다. `type` 키에 경우의 이름이 들어가고, 그 옆에 해당 경우의 필드가 놓입니다.

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Closed
}

Event::doc().print(new Renamed("Plan"))      // {"type":"Renamed","title":"Plan"}
Event::doc().parse("{\"type\":\"Closed\"}")    // Ok(value=Closed())
```

- 각 경우는 `json` shape가 있는 레코드의 규칙을 따르며, 자신도 그 shape를 얻습니다.
- 레코드의 `json` shape는 이 enum, 그 리스트, 또는 `Event?`를 담을 수 있습니다.
- enum의 본문 밖에서 합류한 레코드(`conforms Event`)는 shape에 포함되지 않습니다. 그런 값에 대해 `printable`은 `false`이고 `print`는 예외를 던집니다.
- 다른 형식, 제네릭 enum, case가 없는 enum, 이름이 `type`인 필드는 **E0122**입니다.

<!-- en: 0506654ac7 -->
### 확장

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}
```

블록은 키워드 뒤에 타입 매개변수를 선언할 수 있습니다. 이들은 수신자 타입과 모든 메서드에서 쓸 수 있고, 호출할 때 수신자로부터 추론됩니다.

```onion
extension[T extends Comparable[T]] List[T] {
  def biggest(): T { ... }
}
```

함께 컴파일하는 파일은 서로의 확장을 봅니다. 컴파일된 라이브러리의 확장은, 그 모듈을 와일드카드로 가져오거나 같은 모듈에 속한 파일에서 보입니다.

```onion
import { geo.text.* }        // every extension of module geo.text
println("a".shout())
```

- `import { geo.text.Point }`는 그 클래스만 가져옵니다.
- 모듈이 없는 파일은 모듈이 없는 클래스 파일의 확장을 봅니다. 그래서 프로젝트의 테스트는 `src/`의 확장을 봅니다.
- 직접 만든 확장은 수신자와 매개변수가 같은 라이브러리의 확장을 대신합니다.
- 두 라이브러리에 같은 확장이 있으면 호출이 모호해집니다(E0006).

<!-- en: 36a46c4ddb -->
### 구문 정의

파일의 최상위에 있는 `syntax(name)`은 매크로를 정의합니다. 패턴은 각 부분에 구문 타입을 주며, 사용한 곳은 전개되기 전에 그에 맞는지 검사됩니다. 규칙은 [매크로](../guide/macros.md)에 있습니다.

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = { ... }
```

- 다른 파일은 `import { ... }` 뒤에 `import syntax { timing.seconds }`나 `import syntax { timing.* }`로 가져옵니다. 정의한 파일에서 쓰거나 가져오지 않고 쓰면 E0124입니다.
- 패턴에 맞지 않는 사용은 E0123이며, 정의에 자체 메시지가 있으면 E0127입니다.
- `import syntax`는 함께 컴파일하는 파일, 가져오는 파일의 옆, 클래스패스에서 모듈을 찾습니다.
- `x match { case k: Literal[Int] if k.value < 0 => ...; case _ => ... }` 형태의 템플릿은 컴파일하는 동안 분기를 정합니다. `x.text`는 인수의 소스 텍스트입니다.
- 동작할 수 없는 정의는 E0126입니다. 잘못되었거나 모호한 가져오기는 E0125입니다.

<!-- en: 37387f7b6e -->
### 타입 별칭

```onion
type Names = List[String]
type Table[K, V] = Map[K, List[V]]
```

별칭은 컴파일한 뒤에도 동작합니다. `import { geo.* }`는 모듈 `geo`의 별칭을 가져오고, `import { geo.Names }`나 `import { geo.Names as N }`는 하나만 가져옵니다.

<!-- en: 4d1da67d22 -->
### 라이브러리의 최상위 함수와 값

`import { geo.* }`는 모듈 `geo`의 최상위 함수와 값도 가져옵니다. 같은 모듈의 파일은 가져올 필요가 없습니다. 이 파일의 이름, 정적 가져오기, 함께 컴파일하는 파일이 라이브러리보다 우선합니다. `internal def`는 자기 모듈에서만 보입니다.

<!-- en: afb7f8ab93 -->
### 위임

```onion
class MyClass conforms Interface {
  forward val member: Interface
  ...
}
```

`forward`는 인터페이스의 메서드를 그 멤버에 자동으로 위임합니다.

<!-- en: 8e2e58b817 -->
## 문장과 표현식

제어 흐름 구문은 표현식입니다. 블록의 값은 마지막 표현식의 값이고, `if`/`match`/`try`는 값을 내며, 반복문의 값은 `void`이고, `return`/`throw`/`break`/`continue`는 바닥 타입입니다.

<!-- en: c2177e8939 -->
### 조건문

```onion
if cond { ... } else if cond2 { ... } else { ... }
val label = if ok { "yes" } else { "no" }
```

괄호로 감싼 조건 안에서는 대입할 수 있습니다: `while (line = reader.readLine()) != null { ... }`.

<!-- en: 7dd6f0297f -->
### 반복문

```onion
while cond { ... }
do { ... } while cond                  // body-first
for var i = 0; i < n; i += 1 { ... }
foreach x in collection { ... }        // type inferred from the collection
foreach x: Type in collection { ... }
foreach i: Int in 0..<n { ... }
foreach (k, v) in map { ... }
break / continue
```

<!-- en: cad1b9dcf4 -->
### match(패턴 매칭)

```onion
expr match {
case 1 | 2 => ...                    // value cases (any expressions)
case Color::RED => ...               // enum constants (exhaustiveness-checked)
case s: String => ...                // type pattern, binds s narrowed
case Circle(r) if r > 9 => ...       // record destructuring + guard
case Rect(w, _) => ...               // _ ignores a component
case re"(\w+)@(\w+)" (u, h) => ...   // regex pattern: binds capture groups
case other => ...                    // a small-letter name binds the value
case _ => ...                        // anything else
}
```

- `match`는 값 뒤에 옵니다: `value match { ... }`. 어떤 연산자보다 느슨하게 결합하므로 `a + b match { ... }`는 `a + b`를 대상으로 합니다.
- `|`는 대안을 나눕니다. 대안에서는 이름을 묶을 수 없습니다(E0100). 가드 하나가 모든 대안에 적용됩니다. `|`를 쓰는 값은 괄호로 감싸세요: `case (A | B) =>`.
- 소문자로 시작하는 이름은 값을 묶습니다. 대문자로 시작하는 이름이나 백틱으로 감싼 이름(`` case `limit` => ``)은 값과 비교됩니다. enum에 대한 match 안에서 상수의 이름은 언제나 그 상수입니다.
- case의 본문은 다음 `case`까지이며, 다음 경우로 이어서 실행되지 않습니다.
- `match`는 이 위치에서만 키워드이므로, 메서드나 변수의 이름이 `match`여도 됩니다.

`sealed` 인터페이스와 enum에 대한 match는 `case _`가 없으면 완전성을 검사합니다(E0042). 빠짐없는 match는 표현식으로 쓸 수 있습니다.

정규식 패턴은 `String`을 **고정된** 정규식 리터럴과 매치하고(문자열 전체가 맞아야 합니다) 캡처 그룹을 `String` 지역 변수로 묶습니다. 가드에서 이 변수를 쓸 수 있습니다. 패턴이 리터럴이므로 컴파일할 때 검증합니다. 정규식이 잘못되면 E0059, 캡처 그룹과 묶는 이름의 수가 다르면 E0060입니다.

<!-- en: f67298ebfe -->
### 예외

```onion
try { ... }
catch e: IllegalArgumentException | IllegalStateException { ... }  // multi-catch
catch e: Exception { ... }
finally { ... }

try (val r = open(); val w = openOther()) { ... }   // try-with-resources
throw new IllegalStateException("message")
```

자원은 선언의 역순으로 자동으로 닫힙니다.

<!-- en: 0296fc406f -->
### 람다와 함수 값

```onion
val f: Int -> Int = x -> x * 2          // bare param, expression body
val g = (a: Int, b: Int) -> a + b
list.map { x -> x * 2 }                 // trailing lambda
Future::async { compute() }             // no parameters: no arrow needed
val r: Runnable = () -> println("hi")   // SAM conversion
```

<!-- en: 283770eb67 -->
### do 표기법

```onion
do[Option] { a <- getA(); b <- getB(); yield a + b }
do[Future] { x <- fetch(); yield x.size() }
do[List]   { x <- [1, 2]; y <- ["a", "b"]; yield x + y }   // comprehension
```

`x <- e; rest`는 `e.bind((x) -> rest)`로 변환되고, 바로 뒤에 마지막 `yield e2`가 오는 묶기는 `e.map((x) -> e2)`가 됩니다. `bind`/`map`(인스턴스 메서드나 확장 메서드)이 있는 타입이면 무엇이든 쓸 수 있습니다: `Option`, `Result`, `Future`, `List`(컴프리헨션), 사용자 타입. 스크립트의 최상위에서도 동작합니다.

<!-- en: 6ba7d2ba8f -->
### 접두사가 붙은 리터럴

```onion
val p    = re"\d+-\d+"                        // compiled Pattern (RAW: no \\ escaping)
val text = file"notes.txt".text()             // FileResource: text/lines/csv/csvRows/json/yaml/toml/xml/write/append
val rows = file"data.csv".csvRows()           // List of Map (header -> value), RFC 4180
val body = http"https://api.example.com".get() // HttpResource: get/getJson/post/postJson/put/delete
```

`prefix"raw"`는 `prefix("raw")`라는 호출을 뜻하며, **어떤 식별자든** 됩니다. `re`, `file`, `http`, `duration`은 기본으로 가져오는 `onion.Resources`의 함수입니다. 함수를 정의하면 자신만의 접두사가 됩니다. `sql"SELECT ..."`는 `sql("SELECT ...")`를 호출합니다. 리터럴이 아닌 값에는 함수를 호출하세요: `file(path)`.

- 본문은 원시 텍스트이므로 백슬래시는 그냥 백슬래시입니다. `\"`는 따옴표이며 백슬래시도 남습니다.
- 접두사와 따옴표 사이에는 공백을 둘 수 없습니다.
- 키워드는 접두사가 되지 않습니다: `return"x"`는 `return "x"`를 뜻합니다.
- 정의되지 않은 접두사는 평범한 메서드를 찾을 수 없다는 오류입니다.

<!-- en: 398cc22331 -->
#### shape로 자원 읽기

`file"…"`에는 정해진 읽기 메서드가 있습니다: `text`, `lines`, `json`, `yaml`, `toml`, `xml`, `csv`, `csvRows`. `http"…"`에는 `get`, `getJson`, `post`, `postJson`, `put`, `delete`가 있습니다. 자원을 자신의 타입으로 읽으려면 `read`에 shape를 넘기세요.

```onion
record Pt(x: Int, y: Int) {
  shape doc = json
  shape line = re"(-?\d+),(-?\d+)"
}

val one  = file"point.json".read(Pt::doc())        // Outcome[Pt]
val many = file"points.txt".eachLine(Pt::line())   // List[Outcome[Pt]]
val api  = http"https://example.com/p".read(Pt::doc())
```

모든 결함은 파일이나 URL을 알려 줍니다. 읽을 수 없는 파일이나 실패한 요청도 예외가 아니라 결함입니다.

<!-- en: 7887b6d6d7 -->
### 파이프라인 연산자

```onion
5 |> double               // double(5)
5 |> add(3)               // add(5, 3) — first-argument injection
xs.map { x -> x * 2 }
  |> println              // a newline before |> continues the pipeline
```

`e |> f(args...)`는 `e`를 첫 번째 인수로 넣습니다. 오른쪽에는 함수 이름만 오거나, 한정하지 않은 호출, 메서드나 정적 멤버의 호출이 올 수 있습니다. 우선순위는 대입과 `||` 사이입니다.

<!-- en: 7854909652 -->
### 연산자

우선순위(높은 것부터):

1. 멤버 접근 / 정적 접근 / 인덱싱: `.` `?.` `::` `[]` `?[]`
2. 후위: `++` `--` `!!` / 캐스트 `as`
3. 단항: `!` `-` `+` `~`
4. 곱셈: `*` `/` `%`
5. 덧셈: `+` `-`
6. 시프트: `<<` `>>` `>>>`(컬렉션에 대한 `<<`는 추가)
7. 범위: `..` `..<`
8. 관계: `<` `>` `<=` `>=` `is` `in` `!in`
9. 동등: `==` `!=`(값), `===` `!==`(참조)
10. 비트 AND: `&`
11. 비트 XOR: `^`
12. 비트 OR: `|`
13. 논리 AND: `&&`
14. 논리 OR / 엘비스: `||` `?:`(같은 수준, 왼쪽에서 오른쪽으로)
15. 대입: `=`과 복합 대입 `+=` `-=` `*=` `/=` `%=` `&=` `|=` `^=` `<<=` `>>=` `>>>=`

각 줄은 아래 줄보다 강하게 결합합니다. `6 | 1 & 2`는 `(6 | 1) & 2`가 아니라 `6 | (1 & 2)`이고, `a || b && c`는 `(a || b) && c`가 아니라 `a || (b && c)`입니다.

객체에 대한 `==`는 값의 동등(`equals`)이며 `null`은 `null`하고만 같습니다. `===`는 참조를 비교합니다. 두 수는 타입과 상관없이 값으로 비교하며, 한쪽이 null일 수 있을 때도 마찬가지입니다. `1L`을 담은 `Long?`은 `1`과 같습니다. 널 가능이 아닌 `Comparable`(String, BigDecimal, LocalDate, `Comparable`을 따르는 클래스)에 대한 `<` `<=` `>` `>=`는 `a.compareTo(b) < 0` 등을 뜻합니다. `x in xs`는 `xs.contains(x)`를, `x !in xs`는 `!xs.contains(x)`를 뜻합니다. 맵에서 `contains`는 키를 찾습니다. 피연산자 중 하나가 `String`이면 `+`는 문자열을 이어 붙입니다.

<!-- en: 1fd3a8c68a -->
## 가져오기와 모듈

```onion
module my.pkg

import {
  java.util.*
  java.lang.Long as JLong;
}
```

`onion.*`, `java.lang.*`, `java.io.*`, `java.util.*`는 기본으로 가져옵니다. 알 수 없는 클래스를 하나만 지정해 가져오면 컴파일 오류입니다.

여러 가져오기가 같은 단순 이름을 제공하면 다음 중 첫 번째 것이 쓰입니다.

1. 클래스 하나를 지정한 가져오기의 클래스(`import { geo.Server }`)
2. 파일 자신의 모듈이나 와일드카드로 가져온 모듈의 Onion 클래스(`import { geo.* }`)
3. 기본 가져오기, 그중 `onion.*`가 먼저
4. 그 밖의 와일드카드 가져오기

그래서 `import { geo.* }` 뒤에서 `Server`는 `geo.Server`입니다. Java 패키지는 기본 가져오기를 가리지 않습니다. `import { java.nio.file.* }` 뒤에도 `Files`는 `onion.Files`입니다. 다른 쪽을 쓰려면 `java.nio.file.Files as JFiles`를 가져오세요.

<!-- en: 28b757ac7b -->
## 진입점

`onion`/`runScript`의 진입점은 차례로, `main` 메서드가 있는 명시적인 클래스, 맨 위 클래스의 `main` 메서드, 둘 다 없으면 최상위의 첫 문장입니다. 최상위의 문장, `def` 함수, `val`/`var` 선언은 암시적인 스크립트를 이루며, `args: String[]`를 쓸 수 있습니다.

<!-- en: 884d62f8fd -->
### 자동 CLI

매개변수가 명령줄에서 변환할 수 있는 타입(`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, 또는 상수 이름으로 읽는 같은 모듈의 enum)인 최상위 `main`은, 명령줄에서 파싱한 인수로 자동으로 호출됩니다.

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void { ... }
// $ onion greet.on world --count 5 --loud
```

- 기본값이 없는 매개변수는 위치 인수입니다. 기본값이 있으면 `--name` 플래그가 되고, `Boolean`이면 스위치가 됩니다.
- camelCase 이름은 kebab-case로도 쓸 수 있습니다. `makeSample`은 `--make-sample`과 `--makeSample`을 모두 받습니다. `parseURL`과 `parseUrl`처럼 플래그가 같아지는 두 매개변수는 **E0093**입니다.
- 값은 선언된 타입으로 변환됩니다. 플래그가 없을 때 기본값을 계산합니다. 오류가 나면 사용법을 한 줄로 출력합니다.
- `main`이 `Int`를 돌려주면 그것이 종료 코드입니다. `onion run`과 패키징된 jar는 0이 아닌 어떤 값이든 `1`로 끝납니다.
- `onion` 명령줄에서 스크립트 파일 뒤에 오는 것은 모두 스크립트에 전달됩니다.

배열을 받는 형태가 두 가지 더 있습니다.

```onion
def main(args: String[]): void { ... }              // raw argv, unparsed
def main(cmd: String, files: String[]): void { ... } // scalar prefix + rest collector
```

- 유일한 `String[]`은 명령줄을 있는 그대로 받습니다.
- 끝에 있는 `String[]`은 필수 인수 뒤의 모든 인수를 모읍니다.
- 둘 다 `List[String]`으로 적을 수 있으며, 그러면 리스트가 됩니다.
- 그런 `String[]`이 다른 위치에 있거나 기본값이 있으면 **E0095**입니다.

변환할 수 있는 타입의 `List[T]`는 `main`과 `tool`에서 플래그와 함께 둘 수도 있습니다.

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void { ... }
// $ onion index.on a.md b.md --tags x --tags y
```

- 기본값이 없으면 남은 위치 인수를 모두 받으며, 하나도 없을 수도 있습니다. 기본값 없는 매개변수 중 마지막이어야 하고, 그렇지 않으면 **E0095**(`main`) 또는 **E0081**(`tool`)입니다.
- 기본값이 있으면 반복할 수 있는 플래그입니다. 지정한 값이 기본값을 대신합니다.

<!-- en: 5a3be1b8df -->
## 클래스 파일

<!-- en: b146e05378 -->
### 매개변수 이름과 기본값

컴파일된 클래스는 매개변수의 이름과 기본값을 간직합니다. 호출할 때 인수에 이름을 붙이고, 기본값이 있는 인수는 생략할 수 있습니다.

```onion
// geo.on, compiled first
record Endpoint(host: String, port: Int = 8080)
```

```onion
// use.on, run with the class files of geo.on
println(new Endpoint("a"))                  // Endpoint(host=a, port=8080)
println(new Endpoint("a").copy(port = 9))   // Endpoint(host=a, port=9)
```

기본값은 라이브러리가 계산합니다. 기본값을 바꾸면 그것을 쓰는 프로그램을 다시 컴파일하지 않아도 반영됩니다.

<!-- en: 16d3742361 -->
### OnionSignature 속성

컴파일된 클래스는 널 가능 타입을 간직합니다. 반환 타입, 매개변수, 필드, 타입 인수의 `T?`는 다른 컴파일에서 클래스 파일을 읽을 때도 `T?`입니다.

```onion
// Lib.on, compiled first with `onionc -d out Lib.on`
class Lib {
public:
  static def maybe(s: String): String? = if s == "" { null } else { s }
}
```

```onion
// use.on, run with `-classpath out`
println(Lib::maybe("a").length())   // E0070, as in one compilation
```

JVM 디스크립터와 JVM의 `Signature` 속성으로는 `T?`를 나타낼 수 없습니다. 그래서 컴파일러는 `OnionSignature`라는 클래스 파일 속성을 씁니다.

- **어디에:** 메서드, 생성자, 필드에.
- **언제:** 멤버의 타입에 `?`가 있을 때만. 다른 멤버에는 이 속성이 없습니다.
- **내용:** UTF-8로 된 시그니처 텍스트가 속성 전체를 채웁니다. 상수 풀 인덱스는 들어 있지 않습니다.

텍스트는 버전, 콜론, 멤버의 타입 순서입니다.

```
OnionSignature ::= Version ':' ( MethodType | Type )
Version        ::= digit+
MethodType     ::= '(' Type* ')' Type
Type           ::= '?' NonNull | NonNull
NonNull        ::= Primitive | 'V' | 'N' | ClassType | TypeVariable | ArrayType
Primitive      ::= 'Z' | 'B' | 'S' | 'C' | 'I' | 'J' | 'F' | 'D'
ClassType      ::= 'L' BinaryName ( '<' TypeArgument+ '>' )? ';'
TypeVariable   ::= '!'? 'T' Name ';'
ArrayType      ::= '[' Type
TypeArgument   ::= '*' | '+' Type | '-' Type | Type
```

| 텍스트 | 의미 |
|------|---------|
| 타입 앞의 `?` | 널 가능(`T?`) |
| `Z B S C I J F D` | `Boolean Byte Short Char Int Long Float Double` |
| `V`, `N` | `void`, `Nothing` |
| `Lpkg/Outer$Inner;` | 클래스, JVM 내부 이름으로 표기 |
| 클래스 이름 뒤의 `<...>` | 그 타입 인수 |
| `TName;` | 타입 변수. 앞의 `!`는 널 가능이 아닌 것으로 좁혀졌음을 뜻합니다 |
| `[` | 배열의 한 차원 |
| `*`, `+T`, `-T` | 와일드카드 `?`, `? extends T`, `? super T` |

`?`, `!`, `N`을 빼면 JVM 시그니처의 문법과 같습니다. `?I`는 `Int?`입니다.

| 선언 | 속성 텍스트 |
|-------------|----------------|
| `def maybe(s: String): String?` | `1:(Ljava/lang/String;)?Ljava/lang/String;` |
| `def f(xs: List[String?], n: Int): Map[String, T?]?` | `1:(Ljava/util/List<?Ljava/lang/String;>;I)?Ljava/util/Map<Ljava/lang/String;?TT;>;` |
| `var note: String?` | `1:?Ljava/lang/String;` |

버전은 `1`입니다. 이전의 읽는 쪽이 이해할 수 없는 변경에는 새 번호가 붙습니다.

**대체 규칙.** 다음이 모두 성립할 때만 이 속성이 멤버의 타입을 정합니다.

1. 텍스트를 파싱할 수 있고 그 버전을 알고 있다;
2. 그 안의 모든 클래스와 타입 변수가 해석된다;
3. 소거한 결과가 멤버의 디스크립터와 같다.

그렇지 않으면 멤버는 Java 클래스와 똑같이 디스크립터와 `Signature`에서 읽습니다. 잘못된 속성 때문에 컴파일이 실패하는 일은 없습니다.

이전 Onion 컴파일러가 만든 클래스 파일에는 이 속성이 없습니다. 그 널 가능한 매개변수는 당시 컴파일러가 적은 매개변수 애너테이션 `onion.internal.Nullable`에서 계속 읽습니다.

<!-- en: 7713322f88 -->
## 경고

`--warn off|on|error`는 수준을 정하고, `--Wno codes`는 특정 경고를 끕니다. 눈여겨볼 것은 W0006(쓰이지 않는 매개변수)과 W0012(널 가능이 아닌 타입에 들어가는 null 리터럴)입니다.

<!-- en: 38ff31d105 -->
## 현재의 제한

1. 제네릭은 소거되므로 런타임에는 타입 정보가 없습니다. 타입 인수는 불변이며, 변성 대신 와일드카드를 씁니다
2. 꼬리 호출 최적화는 직접 재귀와 상호 재귀를 다루며, 일반적인 CPS는 다루지 않습니다
3. 일부 진단은 아직 이상적인 시점보다 늦은 단계에서 보고됩니다

컴파일러는 변이 퍼저, 비정상 종료 재현 모음, 생성 코드의 정확성 테스트로 비정상 종료와 잘못된 컴파일이 없는지 계속 확인합니다. 그래도 그런 문제를 만나면 최소한의 재현 코드를 보내 주세요.

<!-- en: d521277095 -->
## 문법 참고

`docs/grammar.txt`에 문법의 개요가 있습니다. 파서는 `src/main/onion-late/onion/compiler/parser/OnionFastParser.on`입니다.

<!-- en: 56746b62df -->
## 다음 단계

- [표준 라이브러리](stdlib.md) - 내장 함수와 클래스
- [컴파일러 구조](compiler-architecture.md) - 컴파일러의 동작 방식
- [예제](../examples/overview.md) - 코드 예제
