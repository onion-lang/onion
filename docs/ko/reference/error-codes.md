<!-- en: 00bf233eb5 -->
# Onion 컴파일러 오류 코드

Onion은 컴파일 오류를 변하지 않는 코드로 알려 줍니다. 이 페이지는 자주 보는 코드를 설명하고 고치는 방법을 제안합니다.

<!-- en: 5524f9afb0 -->
## 내부 오류

<!-- en: 3314a98f47 -->
### `I0000`: 컴파일러 내부 오류

컴파일러의 한 단계에서 예상하지 못한 예외가 빠져나왔습니다. 여러분의 프로그램이 아니라 컴파일러의 버그입니다. 코드를 재현되는 최소 예제로 줄여서 이슈를 올려 주세요.

<!-- en: c0a3d9009b -->
## 타입 오류

<!-- en: 2ad12e0615 -->
### `E0000`: 타입 불일치

어떤 타입의 값이 다른 타입이 필요한 곳에 쓰였습니다.

```onion
val x: Int = "hello"   // E0000: String where Int expected
```

해결: 값을 명시적으로 변환하세요. 예를 들면 `Integer::parseInt(s)`입니다. `T`가 필요한 곳에 널 가능 값(`T?`)을 쓰면 [`E0070`](#e0070--nullable-value-used-without-a-null-check)입니다.

<!-- en: 1b63cbafde -->
### `E0001`: 피연산자 타입 불일치

연산자를 지원하지 않는 타입에 적용했습니다.

```onion
val b = true + 1   // E0001
```

<!-- en: b1b5297577 -->
### `E0066`: 타입 인자 없는 제네릭 타입은 쓸 수 없음

제네릭 타입을 타입 인자 없이 썼습니다. Onion은 로(raw) 타입을 허용하지 않으므로 타입 인자를 쓰세요.

```onion
val xs: List = [1]        // E0066: raw List
val ok: List[Int] = [1]   // fixed
```

<!-- en: 1776eed498 -->
### `E0067`: return 누락

값을 반환하는 메서드의 블록 본문이 아무것도 반환하지 않고 끝날 수 있습니다. 모든 경로에서 값을 반환하거나 식 본문을 쓰세요.

```onion
class C {
public:
  static def f(): Int { 5 + 10 }   // E0067: value is never returned
}
```

해결 방법:
- `return`을 명시합니다: `{ return 5 + 10 }`.
- 식 본문을 씁니다: `def f(): Int = 5 + 10`.

<!-- en: 5dbc166ad4 -->
### `E0027`: 박싱할 수 없는 타입

`void` 타입의 식(`void` 메서드를 호출한 결과)을 값이 필요한 곳, 예를 들어 문자열 연결에 썼습니다. `void`에는 객체 형태가 없습니다.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a" + IO::println("b")   // E0027: IO::println returns void
    return 0
  }
}
```

해결: `void` 호출의 결과를 값으로 쓰지 말고 별도의 문장으로 쓰세요.

<!-- en: 80a2a545f6 -->
### `E0028`: 대입할 수 있는 대상이 필요함

대입의 왼쪽이 대입할 수 있는 대상(지역 변수, 필드, 배열 요소)이 아닙니다. 메서드의 결과나 리터럴 같은 것입니다.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    "a".length() = 3   // E0028: the left side isn't an assignable location
    return 0
  }
}
```

해결: 변수, 필드 또는 배열 요소에 대입하세요.

<!-- en: 2b86ccbae6 -->
### `E0036`: val에는 대입할 수 없음

처음 대입한 뒤의 `val`에 다시 대입했습니다(또는 증가·감소시켰습니다). 지역 변수이거나, 생성자 밖에서 쓴 인스턴스 필드입니다.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: Int = 1
    x = 2   // E0036: x is a val, not a var
    return x
  }
}
```

해결: 값이 바뀌어야 하면 `var`로 선언하세요. `val` 필드라면 생성자 안에서 한 번만 대입하세요.

<!-- en: a9e08f9a7c -->
### `E0030`: 제네릭이 아닌 타입

타입 인자를 받지 않는 타입에 타입 인자를 주었습니다.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String[Int] = null   // E0030: String takes no type arguments
    return 0
  }
}
```

해결: 타입 인자를 지우세요(`String[Int]`가 아니라 `String`).

<!-- en: 7506e97078 -->
### `E0031`: 타입 인자 개수가 맞지 않음

제네릭 타입에 준 타입 인자의 개수가 틀렸습니다.

```onion
class Box[T] { public: def this {} }
class Test {
public:
  static def main(args: String[]): Int {
    val b = new Box[String, String]()   // E0031: Box takes 1, not 2
    return 0
  }
}
```

널 가능 타입 표기 안에서 틀렸을 때도 나옵니다. 예를 들면 `val b: Box[String, String]? = null`입니다.

<!-- en: 8e26e72290 -->
### `E0032`: 타입 인자는 참조 타입이어야 함

`void`는 타입 인자가 될 수 없습니다. 지금의 문법으로는 쓸 수도 없습니다. `new Box[void]()`와 `type T = void`는 구문 오류이므로 이 코드를 볼 일은 없을 것입니다.

<!-- en: ca4fbcf9fb -->
### `E0033`: 제네릭이 아닌 메서드

타입 인자를 받지 않는 메서드를 호출하면서 타입 인자를 주었습니다.

```onion
class Test {
public:
  static def main(args: String[]): Int { return "abc".length[String]() }   // E0033
}
```

해결: 호출에서 타입 인자를 지우세요(`"abc".length()`).

<!-- en: 6e26d4585f -->
### `E0034`: 메서드의 타입 인자 개수가 맞지 않음

제네릭 메서드를 호출하면서 명시한 타입 인자의 개수가 틀렸습니다.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val l = java.util.Collections::emptyList[String, String]()   // E0034: expects 1, not 2
    return 0
  }
}
```

<!-- en: 7073727327 -->
### `E0035`: 소거 후 JVM 시그니처 충돌

두 오버로드의 매개변수 타입이 Onion에서는 다르지만 JVM에서는 같습니다. 제네릭은 소거되므로 JVM에서 `List[String]`과 `List[Integer]`는 같은 타입입니다.

```onion
class C {
public:
  def this {}
  def f(x: java.util.List[String]): Int = 1
  def f(x: java.util.List[Integer]): Int = 2   // E0035: both erase to f(List)I
}
```

해결: 한쪽 오버로드의 매개변수 개수나 클래스를 바꾸거나, 둘을 하나의 메서드로 합치세요.

<!-- en: 9e66fdcb0d -->
## 이름 해석 오류

<!-- en: 0631ffd10c -->
### `E0002`: 변수를 찾을 수 없음

현재 스코프에 없는 지역 변수를 썼습니다. 가능하면 컴파일러가 비슷한 이름을 제안합니다.

```onion
val userName = "ok"
println(usrName)   // E0002, suggests userName
```

<!-- en: 515520e2e5 -->
### `E0003`: 클래스를 찾을 수 없음

타입 이름을 해석하지 못했습니다. 철자와 import를 확인하세요.

```onion
val xs = new ArrayLst[String]()   // E0003, suggests ArrayList
```

`extension` 블록은 키워드 바로 뒤에 타입 매개변수를 선언합니다. 거기에 선언하지 않은 타입 인자는 일반 타입 참조로 해석됩니다:

```onion
extension List[T] {               // E0003: T is not declared
  def second: T = this[1]
}

extension[T] List[T] {            // OK
  def second: T = this[1]
}
```

메시지에는 두 가지 형태가 힌트로 나옵니다. 모든 `List`에는 `extension[T] List[T] { ... }`, 구체적인 인스턴스화 하나에는 `extension List[Int] { ... }`입니다.

<!-- en: 5a05a09e39 -->
### `E0004`: 필드를 찾을 수 없음

그 타입에는 그런 이름의 필드가 없습니다. 철자와 필드의 가시성을 확인하세요.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a".noSuchField   // E0004
    return 0
  }
}
```

<!-- en: 913dd27f9e -->
### `E0005`: 메서드를 찾을 수 없음

호출에 맞는 메서드가 없습니다. 같은 이름이 다른 인자 타입으로 존재하면 메시지에 쓸 수 있는 시그니처가 나열됩니다. 접근할 수 있는 비슷한 이름의 메서드가 있으면 메시지가 그것을 제안합니다.

후보가 될 시그니처가 하나뿐이면, 어느 인수의 타입이 틀렸는지, 어느 인수가 빠졌는지, 또는 인수가 너무 많은지를 힌트로 알려 줍니다. 생성자에 대한 `E0021`도 마찬가지입니다.

<!-- en: 08969cb260 -->
### `E0006`: 모호한 메서드

두 오버로드가 호출에 똑같이 잘 맞고, 어느 쪽도 더 구체적이지 않습니다. 인자의 정적 타입(`null`이나 공통 상위 타입 등)이 서로 관계없는 여러 매개변수 타입에 맞을 때 자주 생깁니다.

```onion
class A {}
class B {}
class Test {
public:
  static def foo(x: A): Int = 1
  static def foo(x: B): Int = 2
  static def main(args: String[]): Int {
    foo(null)   // E0006: applicable to both foo(A) and foo(B)
    return 0
  }
}
```

해결: 인자를 캐스트해서 오버로드를 고르거나(`foo(null as A)`), 하나의 이름을 바꾸거나 합쳐서 후보를 하나만 남기세요.

<!-- en: f878bac269 -->
### `E0011`: 중복된 전역 변수

최상위 `var`/`val` 선언 두 개의 이름이 같습니다. `static` 같은 수식어가 있든 없든 마찬가지입니다.

```onion
static var x: Int = 1
static var x: Int = 2   // E0011: x already defined
```

<!-- en: a54b867d99 -->
### `E0012`: 중복된 함수

최상위 `def` 함수 두 개의 이름과 매개변수 타입이 같습니다. 타입이 다른 오버로드는 허용됩니다.

```onion
def foo(x: Int): Int { return x }
def foo(x: Int): Int { return x + 1 }   // E0012: foo(Int) already defined

def bar(x: Int): Int { return x }
def bar(x: String): String { return x }   // fine: different parameter types
```

<!-- en: bd86b73700 -->
### `E0013`: 접근할 수 없는 메서드

`private`(또는 가시성이 부족한) 메서드, 생성자, 정적 메서드를 그것을 볼 수 있는 클래스 밖에서 호출했습니다.

```onion
class C {
private:
  static def s(): Int = 1
}
def main(args: String[]): void { IO::println(C::s()) }   // E0013
```

`internal` 메서드는 자기 모듈 안에서만 호출할 수 있습니다. 접근 제한자가 없는 Java 메서드는 그 패키지와 이름이 같은 모듈에서만 호출할 수 있습니다. 다른 곳에서 호출하면 둘 다 E0013입니다.

<!-- en: 63f2415443 -->
### `E0014`: 접근할 수 없는 필드

공개되지 않은 필드를 선언한 클래스 밖에서 읽거나 썼습니다.

```onion
class Plain {
  var value: String
public:
  def this(v: String) { value = v }
}
val p = new Plain("orig")
p.value = "changed"   // E0014: value is not public
```

<!-- en: 2aab41ba18 -->
### `E0015`: 접근할 수 없는 클래스

정적 타입이 다른 모듈의 `internal` 클래스인 값의 멤버에 접근했습니다. `internal` 클래스는 선언한 모듈(클래스 이름 앞의 점으로 이어진 접두사) 안에서만 보입니다.

```onion
module pkg.a
internal class Hidden {
public:
  var n: Int
  def this { n = 1 }
}
```

```onion
module pkg.b
import { pkg.a.Hidden }
class UseIt {
public:
  static def main(args: String[]): Int {
    val h: Hidden = null
    return h.n   // E0015: Hidden is internal to pkg.a
  }
}
```

그런 클래스의 이름을 쓰는 것도 E0015입니다(`new Hidden()`, `val h: Hidden`). 공개되지 않은 Java 클래스의 이름을 다른 패키지에서 쓰는 것도 같습니다.

`private:` 섹션에 있는 중첩 타입의 이름을 가장 바깥 타입의 밖에서 써도 같은 코드가 나옵니다:

```onion
class Outer {
private:
  record Secret(n: Int)
}
val s = new Outer.Secret(1)   // E0015: Secret is private to Outer
```

<!-- en: eee40cc424 -->
### `E0016`: 순환 상속

클래스나 인터페이스의 상위 타입 사슬(`extends`/`conforms`)이 직접 또는 다른 타입을 거쳐 자기 자신으로 돌아옵니다.

```onion
class A extends B {
}
class B extends A {   // E0016: A -> B -> A cyclicity
}
```

해결: 순환을 끊으세요. 둘 중 하나는 다른 쪽을 확장하지 않아야 합니다.

<!-- en: ac45a89506 -->
### `E0018`: 잘못된 상속

클래스나 인터페이스가 쓸 수 없는 상위 타입을 `extends`/`conforms`에 썼습니다. `final`이거나, 인터페이스 자리에 클래스가 있거나(또는 그 반대), `sealed`인데 다른 곳에서 컴파일된 경우입니다. 람다도 sealed 인터페이스를 구현할 수 없습니다.

```onion
class A extends java.lang.String { public: def this {} }   // E0018: String is final
```

해결: `final`이 아닌 클래스를 확장하고, `conforms`에는 인터페이스만, `extends`에는 클래스만 쓰세요.

<!-- en: c3265b83e1 -->
### `E0019`: 잘못된 메서드 호출

`static` 메서드를 클래스가 아니라 인스턴스를 통해 호출했습니다(`obj.m(...)` 또는 `obj?.m(...)`).

```onion
class A {
public:
  def this {}
  static def s(): Int = 1
}
class Test {
public:
  static def main(args: String[]): Int { return new A().s() }   // E0019
}
```

해결: 클래스를 통해 `A::s()`로 호출하세요.

<!-- en: d20cdcdd83 -->
### `E0071`: 인스턴스에 대한 정적 호출

`s::m()`이라고 썼지만 `s`는 타입이 아니라 지역 변수입니다. 인스턴스에 `::`를 쓰는 Java와 Kotlin의 습관입니다. 컴파일러는 단순히 "타입을 찾을 수 없음"이라고 하지 않고 고치는 방법을 알려 줍니다.

```onion
class Test {
public:
  static def main(args: String[]): void {
    val s: String = "hi"
    IO::println(s::length())   // E0071: s is a variable, not a type
  }
}
```

해결: 인스턴스에는 `.`을 쓰세요(`s.length()`). `::`는 타입의 정적 멤버에만 씁니다. 지역 변수와 이름이 같은 실제 타입은 그대로 올바르게 해석됩니다. 이 오류는 `::`를 변수에 적용했을 때만 나옵니다.

<!-- en: d28529afef -->
### `E0091`: 클래스를 값으로 사용

값이 필요한 곳에 클래스 이름을 썼습니다. 보통 `.` 앞에서 생깁니다. `E0071`의 반대입니다.

```onion
static def main(args: String[]): void {
  IO::println(System.currentTimeMillis())   // E0091: System is a class, not a variable
}
```

해결: 정적 멤버에는 `::`를 쓰세요(`System::currentTimeMillis()`). `.`은 인스턴스의 멤버에 씁니다.

<!-- en: 910411e56c -->
### `E0092`: 원시 타입은 인스턴스화할 수 없음

원시 타입(`Int`, `Long`, `Double`, `Boolean`, `Byte`, `Short`, `Char`, `Float`)에 `new`를 적용했습니다.

```onion
static def main(args: String[]): void {
  val d = new Double(1.5)   // E0092: Double is primitive, not a class
}
```

해결: 리터럴을 쓰세요(`val d = 1.5`). 객체가 필요한 곳에서는 자동으로 박싱됩니다. 래퍼 클래스는 `JByte`, `JShort`, `JCharacter`, `JInteger`, `JLong`, `JFloat`, `JDouble`, `JBoolean`입니다.

<!-- en: e2c59631e7 -->
### `E0020`: 값을 반환할 수 없음

반환 타입이 `void`가 아닌 메서드에 값 없는 `return;`이 있거나, 값이 필요한 곳에서 `return`이 `void` 식을 반환합니다.

```onion
class Test {
public:
  static def f(): Int { return }   // E0020: f must return an Int
  static def main(args: String[]): Int { return 0 }
}
```

해결: 선언한 타입의 값을 반환하거나(`return 0`), 메서드의 반환 타입을 `void`로 바꾸세요.

<!-- en: 945c18c891 -->
### `E0021`: 생성자를 찾을 수 없음

인자에 맞는 생성자가 없습니다. 컴파일러가 쓸 수 있는 생성자를 나열합니다.

<!-- en: 8cd040d089 -->
### `E0022`: 모호한 생성자

두 생성자가 `new` 호출에 똑같이 잘 맞습니다. 인자의 정적 타입(`null` 등)이 서로 관계없는 여러 매개변수 타입에 맞을 때 자주 생깁니다.

```onion
class C {
public:
  def this(a: String) {}
  def this(b: StringBuilder) {}
}
class Test {
public:
  static def main(args: String[]): Int { val c = new C(null); return 0 }   // E0022
}
```

해결: 인자를 캐스트해서 오버로드를 고르거나(`new C(null as String)`), 생성자 하나를 바꾸거나 합쳐서 후보를 하나만 남기세요.

<!-- en: a77751308b -->
### `E0023`: 인터페이스가 필요함

인터페이스가 필요한 곳에 인터페이스가 아닌 타입(예: 클래스)을 주었습니다. `forward`로 위임하는 필드의 타입이나 `{ ... }` 클로저의 대상 타입이 그런 곳입니다.

```onion
class A {
  forward val x: String   // E0023: String is a class, not an interface
public:
  def this { x = "a" }
}
```

해결: 필드나 대상을 인터페이스 타입으로 선언하거나, 위임이 필요 없으면 `forward`를 지우세요.

<!-- en: 6e193d5afd -->
### `E0037`: 구현하지 않은 추상 메서드

클래스가 `conforms`에 쓴 인터페이스(또는 `extends`에 쓴 추상 클래스)의 추상 메서드를 구현하지 않았고, 자신도 `abstract`로 선언되지 않았습니다.

```onion
interface I { def m(): Int }
class A conforms I {   // E0037: A must implement m() or be declared abstract
public:
  def this {}
}
```

해결: 빠진 메서드를 구현하거나 클래스를 `abstract`로 선언하세요.

<!-- en: 17173b592d -->
### `E0038`: 추상 클래스는 인스턴스화할 수 없음

`new` 식이 `abstract`로 선언된 클래스를 씁니다. 그 클래스에 추상 메서드가 있든 없든 마찬가지입니다.

```onion
abstract class Shape {
public:
  abstract def area(): Int
}
class Test {
public:
  static def main(args: String[]): Int {
    val s: Shape = new Shape();   // E0038: Shape is abstract
    return 0
  }
}
```

해결: 구체적인 하위 클래스를 인스턴스화하세요.

<!-- en: 6ffe46f5a9 -->
### `E0039`: final 메서드는 오버라이드할 수 없음

`override`를 붙인 메서드가 상위 클래스에서 `final`로 선언한 메서드를 오버라이드하려고 합니다.

```onion
class A {
public:
  def this {}
  final def m(): Int = 1
}
class B extends A {
public:
  def this {}
  override def m(): Int = 2   // E0039: A.m is final
}
```

해결: `override`를 지우세요. 정말 오버라이드하려는 것이라면 상위 클래스의 메서드에서 `final`을 지우세요.

<!-- en: 2cc5877bd4 -->
### `E0068`: 오버라이드할 대상이 없음

`override`를 붙인 메서드가 아무것도 오버라이드하지 않습니다. 그런 이름(과 시그니처)의 메서드를 선언한 상위 클래스나 인터페이스가 없습니다.

```onion
class Base {
public:
  def helper(): Int { return 1; }
}
class Sub extends Base {
public:
  override def notInBase(): Int { return 2; }   // E0068: no such method on Base
}
```

해결: 이름이나 시그니처를 원래 메서드에 맞추거나, 새 메서드라면 `override`를 지우세요.

<!-- en: 739ae71fad -->
### `E0072`: 본문이 있는 추상 메서드

`abstract`로 선언한 메서드에 본문도 있습니다. 둘은 모순되므로 컴파일러는 본문을 조용히 버리지 않고 거부합니다.

```onion
abstract class B {
public:
  abstract def foo(): Int { return 99 }   // E0072: abstract method cannot have a body
}
```

해결: 본문을 남기려면 `abstract`를 지우고(구체 메서드), 추상으로 두려면 본문을 지우세요. 인터페이스의 기본 메서드(본문이 있고 `abstract` 키워드가 없음)는 해당하지 않습니다.

<!-- en: 125af1186a -->
### `E0040`: 원시 타입에는 메서드를 호출할 수 없음

호출 대상의 타입이 `void`입니다. 아무것도 반환하지 않는 호출의 결과에 다른 호출을 이어 붙일 때 자주 생깁니다.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    IO::println("a").toString()   // E0040: println returns void
    return 0
  }
}
```

해결: 두 호출을 별도의 문장으로 나누세요.

<!-- en: 100a2c6d31 -->
### `E0041`: 잘못된 호출 대상

메서드 호출(또는 `[...]` 인덱싱)에 쓴 식의 타입이 수신 객체로 쓸 수 없는 것입니다. 예를 들면 풀지 않은 널 가능 값(`T?`)이나 구체적인 상한이 없는 와일드카드입니다.

```onion
class Box {
public:
  def this {}
}
class Test {
public:
  static def main(args: String[]): Int {
    val b: Box? = null;
    val v = b[0];   // E0041: Box? is not a valid method call target
    return 0
  }
}
```

해결: 먼저 `null`을 제외해서(`if b != null { ... }`, `b ?: default`, `b?.method()`/`b?[...]`) 수신 객체가 확실한 널 불가 타입을 갖게 하세요.

<!-- en: 87d02d73c4 -->
### `E0061`: `from re"..."`나 `shape` 절이 지원하지 않는 구성 요소 타입

텍스트를 읽어 레코드를 만드는 절에 그 절이 읽을 수 없는 타입의 구성 요소가 있습니다.

```onion
record Inner(x: Int)
record R(a: String, b: Inner) from re"(\S+) (\S+)"   // E0061: Inner is not a supported component type
```

| 절 | 읽을 수 있는 구성 요소 타입 |
|---|---|
| `from re"..."`, `shape name = re"..."`, `shape name = config` | `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, enum, `java.time` 값, `BigDecimal`, `BigInteger`, `UUID`, `URI`, 그리고 어느 것이든 그 `T?` |
| `shape name = json`, `yaml`, `toml` | 위와 같은 타입, 이 종류의 shape를 직접 선언한 레코드, 이 모두의 `List[T]`와 `Map[String, T]`, 그리고 어느 것이든 그 `T?` |

빠진 `T?` 구성 요소는 `null`입니다. 다음은 어느 절에서나 E0061입니다: 키가 다른 타입인 `Map`, 배열, `List[List[S]]`, `List[S?]`, shape가 없는 레코드.

```onion
record Inner(x: Int)                                   // no json shape
record R(a: String, b: Inner) { shape doc = json }     // E0061: shape doc = json cannot read Inner
```

한 레코드의 모든 shape는 같은 구성 요소를 읽습니다. 그래서 `List[String]`이 있는 레코드는 정규식 shape를 함께 가질 수 없습니다. 메시지에 실패한 절의 이름이 나옵니다.

해결: 표에 있는 타입을 쓰거나, 중첩된 레코드에 자체 `shape doc = json`을 선언하세요.

<!-- en: 060bb28f85 -->
### `E0062`: `derive!`가 지원하지 않는 구성 요소 타입

`derive!(Json)`과 `derive!(Yaml)`은 값 하나로 된 구성 요소를 읽고 씁니다: `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, enum, `java.time` 값, `BigDecimal`, `BigInteger`, `UUID`, `URI`, 그리고 어느 것이든 그 `T?`.

```onion
record Inner(z: Int)
record Bad(a: String, b: Inner) derive!(Json)   // E0062: Inner cannot be serialized
```

`T?` 구성 요소는 없는 키나 `null`을 `null`로 읽고, 쓸 때도 `null`로 씁니다. 타입이 틀린 값은 여전히 레코드 전체를 실패시킵니다:

```onion
record Person(name: String, nickname: String?) derive!(Json)
Person::fromJson("{\"name\": \"Ko\"}")                 // ok: nickname() is null
Person::fromJson("{\"name\": \"Ko\", \"nickname\": 5}") // null: nickname present as a number
```

해결: 위 목록에 있는 타입을 쓰세요. 리스트와 중첩된 레코드에는 `derive!` 대신 `shape doc = json`을 쓰세요.

<!-- en: 9f1941d6d1 -->
### `E0063`: 알 수 없는 `derive!` 마커

`derive!(...)`에 컴파일러가 구현하지 않은 형식이 있습니다. 지원하는 마커는 `Json`과 `Yaml`이며, 하나만 쓰거나 함께 씁니다: `derive!(Json, Yaml)`.

```onion
record U(a: String) derive!(Bogus)   // E0063: unknown derive! marker Bogus
```

해결: `derive!(Json)`, `derive!(Yaml)`, `derive!(Json, Yaml)` 중 하나를 쓰거나 절을 지우세요.

<!-- en: 473176fc53 -->
### `E0086`: 중복된 레코드 구성 요소

한 레코드의 구성 요소 두 개의 이름이 같습니다.

```onion
record R(a: Int, a: Int)   // E0086: duplicated record component a in R
```

해결: 하나의 이름을 바꾸세요.

<!-- en: 2378ff4fa3 -->
### `E0073`: Map은 직접 순회할 수 없음

`foreach`는 배열이나 `iterator()`가 있는 것을 순회합니다. `Map`은 둘 다 아닙니다.

```onion
val m = ["a": 1]
foreach k: String in m { println(k) }   // E0073
```

구조 분해 형태로 엔트리를 순회하거나 뷰를 고르세요:

```onion
foreach (k, v) in m { println(k + "=" + v) }
foreach k: String in m.keySet() { println(k) }
```

<!-- en: 530349b5f7 -->
### `E0076`: 알 수 없는 shape 형식

`shape name = <format>` 절에 컴파일러가 모르는 문서 형식이 있습니다. 짐작으로 처리하면 아무것도 읽지 못하는 shape가 조용히 만들어지므로, 지원하는 형식을 나열하는 오류로 처리합니다.

```onion
record Pt(x: Int, y: Int) {
  shape doc = xml      // E0076: supported formats are json, yaml, toml, config
}
```

인라인 패턴에는 `shape name = re"..."`를 쓰세요.

<!-- en: bd1e29e83a -->
## 권한 오류

`tool` 선언은 `requires { ... }` 절로 경계를 정합니다. 컴파일러는 본문 전체의 효과를 추론하고(일반 함수를 거치는 것도 포함) 선언과 비교합니다.

<!-- en: 506f57cf61 -->
### `E0077`: tool이 선언하지 않은 효과를 수행함

본문이 `requires` 절에 없는 효과를 수행합니다. 메시지에는 빠진 효과, 호출한 함수, 호출 위치가 나옵니다.

```onion
tool sneaky(src: String, dst: String): void
  requires { read(src) }
{
  Files::writeText(dst, Files::readText(src))   // E0077: performs `write` (writeText)
}
```

프로그램의 더 깊은 함수가 효과를 수행하면 메시지가 거기까지 이르는 호출을 보여 줍니다. 예를 들면 `calling app.Report.save -> onion.Files::writeText`입니다.

해결: 빠진 권한을 추가하세요: `requires { read(src), write(dst) }`.

<!-- en: 426bd26ef8 -->
### `E0078`: 본문이 쓸 수 없는 권한을 선언함

`requires`의 권한 하나가 쓰이지 않습니다. 본문에 그것이 필요한 부분이 없습니다. 정직한 경계는 실제로 일어나는 일만 나열합니다.

```onion
tool overclaim(src: String): String
  requires { read(src), net }   // E0078: `net` is unused
{
  return Files::readText(src)
}
```

해결: 쓰지 않는 권한을 지우세요.

<!-- en: 124a0adf71 -->
### `E0079`: 잘못된 권한

`requires`의 항목이 올바른 권한이 아닙니다. 효과 이름이 없거나, 매개변수를 받지 않는 효과에 매개변수를 주었거나, 인자가 tool 매개변수의 이름이 아닙니다.

```onion
tool t(): Int requires { teleport } { return 0 }
  // E0079: `teleport` is not an effect

tool t2(x: String): Int requires { console(x) } { IO::println(x); return 0 }
  // E0079: `console` does not take a parameter argument

tool t3(src: String): String requires { read(nope) } { return Files::readText(src) }
  // E0079: `nope` does not name a parameter
```

효과는 `read write net exec env clock rand console unknown`입니다. 매개변수를 받는 것은 `read`, `write`, `net`, `exec`뿐입니다.

<!-- en: 9d132cf860 -->
## 널 안전성 오류

<!-- en: 9cbdf1d028 -->
### `E0057`: 타입 매개변수가 null일 수 있음

경계가 없는 타입 매개변수 `[T]`는 널 가능 타입으로 인스턴스화될 수 있습니다. 그래서 null 검사나 널 불가 경계 없이는 멤버에 직접 접근할 수 없습니다.

```onion
class Box[T] {
public:
  def size(x: T): Int = x.toString().length()   // E0057
}
```

해결 방법:
- `?.` / `?:` / `if x != null`을 씁니다.
- 널 불가 경계를 선언합니다: `class Box[T extends Object]`.

<!-- en: 8124d25ebf -->
### `E0070`: null 검사 없이 쓴 널 가능 값

`null`이 허용되지 않는 곳에 널 가능 타입(`T?`)의 값을 검사 없이 썼습니다.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String? = "abc"
    return x.length   // E0070: x may be null
  }
}
```

다음 중 하나로 고치세요:

- 안전하게 접근하는 `?.` 또는 `?[`
- 기본값을 주는 `?:`
- null이 아니라고 단언하는 `!!`
- 먼저 하는 검사: `if x != null { ... }`

이 코드는 널 가능 값의 다음 사용을 다룹니다:

| 사용 | 예 |
|---|---|
| 멤버 접근, 인덱싱 | `x.length`, `b[i]`, `b[i] = v` |
| 피연산자 | `n + 1`, `-n`, `n++`, `n += 1` |
| 조건 또는 `match` 가드 | `Boolean?`에 대한 `if flag { }` |
| `foreach`의 컬렉션, 범위의 끝, 배열의 크기 | `foreach x in xs { }`, `1..n`, `new Int[n]` |
| 구조 분해 | `val (a, b) = p` |
| 모든 것을 받는 패턴이 없는 `match`의 대상 값 | `s match { case "a" => 1 }` |
| `throw` 또는 `try`의 리소스 | `throw e`, `try (val r = res) { }` |
| 널 불가 타입에 하는 대입, 초기화, 반환 | `val s: String = name` |

`catch e: E?`도 E0070입니다. 잡은 예외는 결코 null이 아니므로 `?`를 지우세요.

**최상위 `var`:** 함수나 람다도 그 변수에 대입한다면 null 검사가 통하지 않습니다. 검사한 뒤에 다시 `null`이 될 수 있기 때문입니다:

```onion
var s: String? = "hi"
def clear(): void { s = null }
if s != null {
  IO::println(s.length)   // E0070
}
```

먼저 `val`에 복사하고(`val t = s`) `t`를 검사하세요.

<!-- en: 3efb4700d6 -->
### `E0081`: tool 매개변수를 명령줄에서 읽을 수 없음

`tool`의 명령줄은 매개변수에서 만들어지므로, 매개변수마다 인자 하나에서 읽을 수 있어야 합니다.

```onion
record P(x: Int)

tool takeRec(p: P): Int requires { console } { IO::println("" + p.x()); return 0 }
// E0081: parameter `p` has type P, which cannot be read from an argument.
//        Supported: String, Int, Long, Double, Float, Boolean, Short, Byte,
//        an enum of the same module, or a List of these.
```

`String[]`도 E0081입니다. `List[String]`이라고 쓰세요. 기본값이 없는 리스트는 남은 인수를 모두 받으므로 마지막 필수 매개변수여야 합니다. 기본값이 있으면 반복할 수 있는 플래그가 됩니다.

```onion
tool greet(names: List[String], titles: List[String] = []) requires { console } {
  foreach n in names { println("Hello, " + (titles + [n]).join(" ")) }
}
// $ onion greet.on ann bob --titles Dr.
```

<!-- en: 0fed4b0d9c -->
### `E0082`: 중복된 tool 이름

`tool` 두 개의 이름이 같습니다. 함수 오버로드는 괜찮지만, 명령줄은 tool을 **이름만으로** 고릅니다. 두 번째는 결코 호출할 수 없고, `--contract`에는 같은 이름이 두 번 나와 구별할 수 없습니다.

```onion
tool same(a: Int): Int requires { console } { IO::println("A"); return 0 }
tool same(b: String): Int requires { console } { IO::println("B"); return 0 }
// E0082: duplicate tool name `same`.
```

<!-- en: f0f707e8c3 -->
### `E0093`: 두 매개변수가 같은 옵션에 응답함

자동 CLI `def main`이나 `tool`의 옵션 매개변수는 자기 이름과 케밥 케이스로 받습니다(`makeSample`은 `--makeSample`과 `--make-sample`에 응답합니다). 두 매개변수의 표기가 하나라도 같으면 한쪽은 결코 설정할 수 없으므로, 두 번째 매개변수를 컴파일할 때 알립니다.

```onion
def main(parseURL: Int = 1, parseUrl: Int = 2): void { IO::println(parseURL + parseUrl) }
// E0093: parameters `parseURL` and `parseUrl` of `main` would both answer to the
//        command-line flag `--parse-url`.
```

하나의 이름을 바꾸세요. 위치 매개변수(기본값이 없는 것)는 옵션이 없으므로 검사하지 않습니다.

<!-- en: e855469fd9 -->
### `E0094`: 자동 CLI가 `main` 매개변수의 타입을 읽을 수 없음

최상위 `main`의 매개변수 타입이 지원하는 스칼라(`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`)도, 같은 모듈의 enum도, 이들의 `List`도 아닙니다. `String[]`은 마지막 매개변수로 쓸 수 있습니다.

```onion
def main(name: String, count: Int = 3, opts: Map[String, String] = [:]): Int {
  return 0
}
// E0094: `main` cannot derive a command line: parameter `opts` has type
//        Map[String,String], which cannot be read from an argument.
```

스칼라를 쓰거나, 뒤에 남은 인수를 모으려면 `List[String]`을 쓰세요(예: `def main(cmd: String, files: List[String])`).

가변 인자 매개변수(`files: String...`)도 E0094입니다. `files: String[]`로 쓰세요. `tool`에서는 같은 잘못이 `E0081`로 나옵니다.

<!-- en: bc27e069e1 -->
### `E0095` — `main`의 `String[]` 또는 `List` 매개변수의 위치가 잘못됨

`String[]`이나 기본값이 없는 `List`는 남은 인수를 모두 받습니다. 여기서는 다른 매개변수에도 아직 인수가 필요하거나, `String[]`이 플래그와 함께 있습니다.

```onion
def main(args: String[], flag: Boolean = false): void {
  IO::println("BODY RAN")
}
// E0095: `main` has a String[] or List parameter, `args`, that is not in a
//        supported position.
```

| 매개변수 | 둘 수 있는 곳 |
|---|---|
| `args: String[]` | 단독으로, 또는 필수 매개변수 뒤의 마지막 자리 |
| `files: List[String]` | 필수 매개변수 중 마지막 자리. 플래그와 함께 둘 수 있음 |
| `tags: List[String] = []` | 어디든 가능: 반복할 수 있는 플래그 |

이 예제는 `args: List[String]`으로 바꾸면 컴파일됩니다.

<!-- en: b00b3a1a24 -->
## try/catch 오류

<!-- en: d68ad4965a -->
### `E0083`: 도달할 수 없는 catch 절

뒤의 `catch` 절이 앞의 절과 같은 타입이나 그 하위 타입을 잡으므로 결코 실행되지 않습니다. 앞의 절이 먼저 처리합니다.

```onion
try {
  risky()
} catch e: RuntimeException {
  handle(e)
} catch e: IllegalArgumentException {
  // E0083: IllegalArgumentException is a RuntimeException, already caught above
}
```

더 구체적인 타입을 앞에 두거나, 도달할 수 없는 절을 지우세요. 한 다중 catch 절의 대안(`catch e: A | B`)끼리는 비교하지 않습니다.

<!-- en: d1efabd4d9 -->
## 확장 메서드 오류

<!-- en: 33b32a0268 -->
### `E0084`: 중복된 확장 메서드

한 `extension` 블록에 이름과 매개변수 타입이 같은 메서드가 두 개 있습니다.

```onion
extension Double {
  def pct(): String = "" + this
  def pct(): String = "" + this   // E0084: duplicated extension method pct() on Double
}
```

해결: 하나를 지우거나 이름을 바꾸세요. 매개변수 타입이 다른 메서드는 일반적인 오버로드입니다.

<!-- en: bfa6cf332b -->
### `E0102`: 같은 수신 타입에 대한 중복된 `extension` 블록

한 파일에 정확히 같은 수신 타입의 `extension` 블록이 두 개 있습니다.

```onion
extension List[Int] { def foo(): Int = 1 }
extension List[Int] { def bar(): Int = 2 }   // E0102: an extension block for List[int] is already defined
```

해결: 메서드를 한 블록에 모으세요. `extension List[Int]`와 `extension List[String]`은 다른 타입이므로 함께 있어도 됩니다.

<!-- en: e5ecf3c965 -->
### `E0103`: 분해할 수 없는 요소에 대한 `foreach (a, b)`

`foreach (a, b) in xs`는 `Map`(또는 자체 `entrySet()`이 있는 클래스)의 엔트리를 순회합니다. 그 밖에는 `val (a, b) = p`처럼 각 요소를 분해합니다. 레코드, `Map.Entry`, `List`, 배열이 됩니다. 다른 타입의 요소에서는 이 오류가 나옵니다.

```onion
record P(x: Int, y: Int)
foreach (x, y) in [new P(1, 2), new P(3, 4)] { println(x + y) }   // 3, 7
foreach (a, b) in [1, 2, 3] { println(a) }                        // E0103: List[Int]
```

해결: 요소 전체에 이름 하나를 붙이세요.

```onion
foreach a in [1, 2, 3] { println(a) }
```

<!-- en: 4ded780655 -->
### `E0104`: 오버라이드가 원시 반환 타입을 바꿈

메서드나 레코드 구성 요소의 접근자가 상속한 메서드를 다른 반환 타입으로 오버라이드하는데, 두 타입 중 하나가 원시 타입입니다. JVM에서는 이것이 오버라이드가 아니므로, 상위 타입을 통한 호출은 상속한 메서드를 실행하게 됩니다.

```onion
interface Shape { def area(): JInteger }
record Circle(area: Int) conforms Shape   // E0104: area(): Int cannot override Shape.area(): JInteger
```

해결: 상속한 타입을 쓰거나(`area: JInteger`), 구성 요소나 메서드의 이름을 바꾸세요.

<!-- en: 1c11eaf1bd -->
### `E0105`: 계약을 끈 상태의 계약 절

프로그램에 `requires`, `ensures`, `invariant` 또는 `history` 절이 있는데 `--contracts off`로 컴파일했습니다. 조용히 무시되는 계약은 오해를 부르므로 오류입니다.

```onion
class Counter {
  var n: Int
public:
  def get(): Int ensures result == n { return n }   // E0105: contracts are off
}
```

해결: `--contracts check`(기본값)로 컴파일하거나 절을 지우세요.

<!-- en: fd5bfdefd8 -->
### `E0106`: 순수하지 않은 계약

계약 식이 입출력을 하거나, 메모리에 쓰거나, 효과 분석이 보증할 수 없는 것을 호출합니다. 계약은 무엇이 성립하는지를 말할 뿐 아무것도 바꿀 수 없습니다. 프로그램의 메서드는 순수하면 호출할 수 있습니다.

```onion
import { java.util.* }
class A {
public:
  def f(xs: List[Int]): Int requires xs.add(1) { return 0 }   // E0106: List.add writes to memory
}
```

해결: 순수한 메서드를 호출하거나(`xs.size`, `xs.get(0)`), 그 작업을 계약 밖으로 옮기세요.

<!-- en: b0cd559f54 -->
### `E0107`: 잘못된 위치의 `old(...)`

`old(e)`는 메서드에 들어올 때의 `e` 값입니다. 이 뜻은 `ensures`나 `history`에서만 성립합니다. `requires`나 `invariant`에는 돌아볼 이전 상태가 없습니다.

```onion
class A {
  var n: Int
public:
  def f(): void requires old(n) > 0 { }   // E0107
}
```

해결: `requires`에서는 값을 그대로 쓰거나, 조건을 `ensures`로 옮기세요.

람다 안에서는 `ensures`나 `history`에서도 `old(...)`가 E0107입니다. 들어올 때의 값은 메서드의 프레임에 저장되는데 람다는 그것을 읽을 수 없습니다(`result`와 매개변수는 캡처할 수 있지만 `old(...)`는 안 됩니다). 값을 인자로 넘기세요:

```onion
def f(): void ensures ((o: Int) -> n >= o).call(old(n)) { n = n + 1 }
```

<!-- en: 88145b496c -->
### `E0108`: 원순서(preorder)가 아닌 `history`

`history`는 한 객체의 두 상태를 연결합니다. 반사적(`h(a, a)`가 성립)이고 추이적이어야 합니다. 그래야 호출을 하나씩 검사하는 것으로 객체의 일생 전체를 검사할 수 있습니다. `n == old(n) + 1`은 둘 다 아니고, `n > old(n)`은 반사적이지 않습니다.

```onion
class A {
  var n: Int
  history n == old(n) + 1   // E0108
  history n >= old(n)       // ok
}
```

해결: `x >= old(x)`, `x <= old(x)`, `x == old(x)` 중 하나를 쓰세요.

<!-- en: 4d6f2af2be -->
### `E0109`: `history`를 깨뜨릴 수 있는 쓰기

`history n >= old(n)`은 `n`이 결코 줄지 않는다는 뜻입니다. `n`을 줄이는 메서드는 이것을 깨뜨릴 수 있습니다. 다른 메서드가 `n`을 늘리는데 `n`에 상수를 대입하는 메서드도 마찬가지입니다.

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def inc(): void requires n < 2147483647 { n = n + 1 }
}
class ResettableCounter extends Counter {
public:
  def reset(): void { n = 0 }   // E0109: inc raises n, so n can be above 0
}
```

해결: 그 쓰기를 지우거나 history를 약하게 하세요.

- 람다 안의 쓰기도 포함됩니다.
- 하위 클래스의 history는 상속한 메서드에도 적용됩니다. 그 메서드를 오버라이드하거나 history를 상위 클래스에 선언하세요.
- 쓰기가 history를 지키는지 컴파일러가 판단할 수 없으면 경고 `W0024`를 냅니다.
- 다른 객체를 통한 쓰기(`o.n = 0`)는 `E0110`입니다.

<!-- en: cc05e7944c -->
### `E0110`: 가변 객체에 대한 `invariant`나 `history`, 또는 다른 객체를 통해 쓴 그 필드

절에는 원시 타입, `String`, enum, 레코드 타입의 필드만 쓸 수 있습니다. `List`나 다른 객체는 이 클래스가 모르는 사이에 바뀔 수 있습니다.

```onion
class A {
  var items: java.util.List
  invariant items != null   // E0110
}
```

해결: 그런 타입의 필드를 쓰거나, 객체를 읽는 순수한 메서드를 호출하세요.

절에 나온 필드는 `this`를 통해서만 쓸 수 있습니다(`n` 또는 `this.n`):

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def copyFrom(o: Counter): void { o.n = n }                      // E0110
  static def at(k: Int): Counter { val c = new Counter(); c.n = k; return c }   // E0110
}
```

해결: 다른 객체의 메서드를 호출하거나, 생성자에서 값을 정하세요(`def this(k: Int) { n = k }`).

<!-- en: a6a2b36498 -->
### `E0111`: 상위 클래스가 Java인 클래스의 `invariant`나 `history`

Java 상위 클래스에는 상태를 바꾸는 메서드가 있을 수 있고, 컴파일러는 그것을 증명하지도 감시하지도 못합니다. `Object`나 Onion 클래스만 확장하세요.

```onion
class A extends java.util.ArrayList[String] {
  invariant size >= 0   // E0111
}
```

<!-- en: 0df14b9433 -->
### `E0112`: 코드를 실행하면 깨지는 history

솔버가 메서드가 `history`를 깨뜨리는 상태를 찾았고, 그 상태에서 컴파일된 코드를 실행해 확인했습니다. `history n >= old(n)`에서 `n = n + 1`은 `n = 2147483647`일 때 실패합니다. `n + 1`이 음수가 되기 때문입니다.

해결: 그 상태를 배제하는 `invariant`나 `requires`를 추가하거나 history를 약하게 하세요. 실행해도 실패하지 않는 반례는 경고 `W0021`로 남습니다.

<!-- en: f355a3fad5 -->
### `E0113`: 거짓인 닫힌 술어

`Boolean`을 반환하고 `ensures result`를 선언한 `static def`나 최상위 `def`는 모두 빌드가 실행합니다. 결과는 `true`여야 합니다. 매개변수가 있으면 모든 표본 값에서 그래야 합니다.

```onion
def sums(): Boolean
  ensures result
  = 1 + 1 == 3   // E0113: false when the build runs it
```

해결: 식을 고치거나, 그 식이 검사하는 코드를 고치세요.

출력하거나, 입출력을 하거나, 효과를 알 수 없는 것을 호출하거나, 10초를 넘기는 술어는 빌드가 실행하지 않습니다. 대신 효과가 어디에 있는지 알려 주는 경고 `W0023`을 냅니다. 실행이 닿을 수 있는 모든 것이 포함됩니다. 오버라이드, 정적 초기화, 라이브러리가 호출하는 `toString` 같은 메서드도 그렇습니다.

<!-- en: 6faa6b6a0a -->
### `E0114`: 왕복이 성립하지 않는 `Shape`

모든 `onion.Shape`에는 계약이 하나 있습니다. shape가 출력할 수 있는 모든 값에서 `parse(print(v))`가 `v`와 같아야 합니다. 빌드는 값 타입의 표본을 만들어 이것을 검사합니다. 같은 값으로 돌아오지 않으면 E0114이며, 그 값과 재현에 필요한 `--contract-seed` / `--contract-samples`가 함께 나옵니다.

```onion
class FixedWidth conforms Shape[Person] {
public:
  // ... print pads `name` to 10 columns and does not cut it ...
  def printable(v: Person): Boolean =   // states the domain; the default admits every value
    v.name().length() <= 10 && v.name() == v.name().trim()
}
```

해결: `printable`을 오버라이드해서 출력할 수 있는 값을 밝히거나, `print` / `parse`를 고치세요. `canPrint() == false`인 shape에는 의무가 없습니다. 표본을 만들 수 없는 타입은 조용히 통과시키지 않고 경고 `W0022`를 냅니다.

<!-- en: 5d6c0701a7 -->
### `E0115`: 추상 메서드에 대한 `super` 호출

`super.f()`는 상위 클래스의 본문을 실행합니다. `f`가 거기서 추상이거나, 인터페이스를 구현하는 추상 클래스가 구현하지 않고 남겨 두었다면 실행할 본문이 없습니다. 이 오류가 없던 때에는 컴파일된 뒤 `AbstractMethodError`가 발생했습니다.

```onion
abstract class Base {
public:
  abstract def f(): Int
}
class Child extends Base {
public:
  override def f(): Int = 2
  def g(): Int = super.f()   // E0115
}
```

해결: `this`의 오버라이드를 호출하거나(`f()`), 상위 클래스의 메서드에 본문을 주세요.

<!-- en: 9c1a85e213 -->
### `E0116`: 한 메서드에 대한 관계없는 기본 구현

클래스가 따르는 두 인터페이스가 같은 메서드에 본문을 주는데, 어느 쪽도 다른 쪽을 확장하지 않습니다. JVM은 고를 수 없으므로, 이 오류가 생기기 전에는 컴파일된 뒤 `AbstractMethodError`가 발생했습니다. Java도 이런 클래스를 거부합니다.

```onion
interface A { def g(): Int = 1 }
interface B { def g(): Int = 2 }
class C conforms A, B {   // E0116
public:
  def this {}
}
```

해결: 클래스에서 메서드를 오버라이드하세요(`override def g(): Int = 1`). 상위 클래스에서 상속한 메서드나, 나머지를 확장하는 인터페이스의 기본 구현으로도 해결됩니다.

<!-- en: ab9821e3d9 -->
## 선언 오류

<!-- en: f3e4cdb6aa -->
### `E0007`: 중복된 지역 변수

같은 지역 변수를 같은 스코프에서 두 번 선언했습니다.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x = 1
    val x = 2   // E0007: x is already declared in this scope
    return 0
  }
}
```

해결: 하나의 이름을 바꾸거나 남는 선언을 지우세요.

<!-- en: ca95c1581d -->
### `E0008`: 중복된 클래스

최상위 클래스(또는 인터페이스, 레코드, enum) 두 개의 이름이 같습니다.

```onion
class A { public: def this {} }
class A { public: def this {} }   // E0008: A is already declared
```

해결: 하나의 이름을 바꾸거나 지우세요.

<!-- en: 9ffbc65ab5 -->
### `E0009`: 중복된 필드

클래스가 같은 필드를 두 번 선언합니다.

```onion
class A {
  var x: Int
  var x: Int   // E0009: x is already declared on A
public:
  def this {}
}
```

해결: 중복된 필드를 지우거나 다른 이름을 주세요.

<!-- en: f23ac022c7 -->
### `E0010`: 중복된 메서드

클래스에 이름과 매개변수 타입이 같은 메서드가 두 개 있습니다.

```onion
class Test {
public:
  def m(): Int = 1
  def m(): Int = 2   // E0010: m() is already declared on Test
  static def main(args: String[]): Int { return 0 }
}
```

해결: 하나의 이름을 바꾸거나 매개변수 타입을 다르게 하세요.

레코드 구성 요소에는 이미 접근자가 있으므로, 레코드는 그 이름으로 매개변수 없는 메서드를 정의할 수 없습니다:

```onion
record R(a: Int) {
public:
  def a(): Int = 42   // E0010: component a: Int already generates a(): Int
}
```

레코드에는 `equals(Object)`, `hashCode()`, `toString()`도 있습니다. public이나 protected 인스턴스 메서드는 생성된 것을 대신합니다. private이나 `static`이면 E0010입니다:

```onion
record R(name: String) {
public:
  static def toString(): String = "s"   // E0010: clashes with the generated toString()
}
```

<!-- en: 8c4552d33a -->
### `E0025`: 중복된 생성자

한 클래스의 생성자 두 개의 매개변수 타입이 같아서, 어느 쪽도 다른 쪽의 올바른 오버로드가 아닙니다.

```onion
class A {
public:
  def this(x: Int) {}
  def this(y: Int) {}   // E0025: this(Int) is already declared on A
}
```

해결: 하나의 매개변수 타입을 다르게 하거나 중복된 것을 지우세요.

<!-- en: c148f3113b -->
### `E0026`: 중복된 생성 메서드

`shape doc = json` 같은 절은 그 이름의 메서드를 만듭니다. 여기서는 `doc()`입니다. 그 이름을 구성 요소의 접근자나 다른 절이 이미 쓰고 있습니다.

```onion
record Point(x: Int, doc: String) {
  shape doc = json   // E0026
}
```

해결: 절이나 구성 요소의 이름을 바꾸세요.

<!-- en: efb4c3767e -->
### `E0029`: 중복된 타입 매개변수

클래스, 인터페이스, 메서드의 타입 매개변수 목록에 같은 이름이 두 번 나옵니다.

```onion
class Box[T, T] { public: def this {} }   // E0029: T is already declared
```

해결: 타입 매개변수에 서로 다른 이름을 주세요.

<!-- en: 662b63bee2 -->
### `E0051`: 반환 타입이 필요함

최상위 함수나 확장 메서드에 반환 타입이 없고 컴파일러가 추론할 수도 없습니다. 함수가 자기 자신을 호출해서 추론에 쓸, 이미 타입이 정해진 본문이 없을 때 자주 생깁니다.

```onion
def f(n: Int) = f(n)   // E0051: f needs an explicit return type
def main(): void { }
```

해결: 반환 타입을 쓰세요. 예를 들면 `def f(n: Int): Int = f(n)`입니다.

<!-- en: f566943dbf -->
### `E0052`: 람다 매개변수의 타입이 필요함

람다의 매개변수에 타입 표기가 없고, 추론에 쓸 함수 타입을 문맥에서도 얻을 수 없습니다.

```onion
val f = (x) -> x + 1   // E0052: x's type can't be inferred here
def main(): void { }
```

해결: 매개변수에 타입을 쓰거나(`(x: Int) -> x + 1`), 대상 타입을 알 수 있는 곳에서 람다를 쓰세요. 예를 들면 함수 타입 매개변수가 있는 메서드의 인자입니다.

<!-- en: 58e1e5abe8 -->
### `E0053`: 순환하는 타입 별칭

둘 이상의 `type` 별칭이 서로를 가리켜서, 어느 것을 해석해도 끝나지 않습니다.

```onion
type A = B
type B = A   // E0053: A -> B -> A
```

해결: 적어도 하나의 별칭이 구체적인 타입을 가리키게 해서 순환을 끊으세요.

<!-- en: 0d11da177b -->
### `E0054`: 중복된 타입 별칭

같은 `type` 별칭을 같은 스코프에서 두 번 선언했습니다.

```onion
type A = java.lang.String
type A = java.lang.Integer   // E0054: A is already declared
```

해결: 하나의 이름을 바꾸거나 지우세요.

<!-- en: b1e2d4b6dd -->
### `E0055`: 함수에 본문이 필요함

최상위 함수를 본문 없이 선언했습니다(`{ ... }`도 `= expr`도 없음). 클래스의 메서드와 달리 추상일 수 없으므로 언제나 구현이 필요합니다.

```onion
def f(): Int;   // E0055: f requires a body
def main(): void { }
```

해결: 함수에 본문을 주세요.

<!-- en: 7a8cf9c07e -->
### `E0085`: 본문 없는 정적 메서드

`static` 메서드에 본문이 없습니다. 정적 메서드는 오버라이드되지 않으므로 추상일 수도 없습니다.

```onion
class LineFilter {
public:
  static def main(args: String[]): void
  // E0085: static method main must have a body
}
```

해결: 본문을 추가하거나, `static`을 지워서 추상 인스턴스 메서드로 선언하세요.

<!-- en: 5f469477f0 -->
### `E0120`: 잘못된 애너테이션 선언

`annotation` 선언이 클래스 파일에 담을 수 없는 것을 요구합니다. 다른 타입의 구성 요소, 그 타입의 리터럴이 아닌 기본값, `on`이나 `retention`의 알 수 없는 이름입니다.

```onion
annotation Route(path: Object)            // E0120: a component cannot be an Object
annotation Retry(times: Int = "three")    // E0120: the default is not an Int
```

해결: 원시 타입, `String`, `Class`, enum, 애너테이션 또는 이들의 배열을 쓰고, 기본값은 그 타입의 리터럴로 하세요.

<!-- en: fb56dad59e -->
### `E0096`: private 추상 메서드

추상 메서드(본문 없는 `def`)가 private입니다. `public:`/`protected:` 섹션 앞에 선언한 멤버는 모두 그렇고, `private:` 아래의 것도 모두 그렇습니다. private 메서드는 오버라이드할 수 없으므로 어떤 하위 클래스도 구현할 수 없습니다. JVM은 `ACC_PRIVATE|ACC_ABSTRACT` 조합을 거부합니다.

```onion
abstract class Shape {
  abstract def area(): Double
  // E0096: abstract method area cannot be private ...
}
```

해결: `public:`이나 `protected:` 아래에 선언하세요.

<!-- en: 6aa09c0bb3 -->
### `E0097`: 같은 (trait, 타입)에 대한 중복된 `instance`

`instance` 선언 두 개가 같은 타입에 같은 trait를 줍니다.

```onion
trait Numeric[T] { def zero(): T }
instance Numeric[Integer] { def zero(): Integer = 0 }
instance Numeric[Integer] { def zero(): Integer = 1 }
// E0097: instance Numeric[Integer] is already defined ...
```

해결: 하나를 지우거나 합치세요. 원시 타입과 그 래퍼(`Int`와 `Integer`)는 같은 타입으로 봅니다.

<!-- en: 5ac0e0255f -->
### `E0098`: 공유 매개변수와 `case`를 섞은 ADT enum

`case`가 있는 enum에 자체 매개변수도 있습니다. 이런 enum에서는 각 case가 자기 필드를 선언합니다.

```onion
enum Mixed(tag: String) {
  case A(x: Int)
  case B
}
// E0098: enum Mixed mixes shared parameters with `case` cases ...
```

해결: 공유 데이터를 각 case로 옮기거나, `case` 키워드를 지우세요(`enum Mixed(tag: String) { A("a"), B("b") }`).

<!-- en: 4f100b179e -->
### `E0121`: `case` enum 본문의 필드나 생성자

`case`가 있는 enum의 본문에 `val`, `var` 또는 `def this`가 있습니다. 이런 enum은 메서드만 담는 sealed 인터페이스가 됩니다. 예전에는 그런 멤버가 오류 없이 버려졌습니다.

```onion
enum Shape {
  case Circle(radius: Double)
  case Origin
public:
  static val PI: Double = 3.14
}
// E0121: enum Shape has `case` cases, so its body can declare only methods ...
```

해결: 상수는 `static def`로 바꾸고(`static def pi(): Double = 3.14`), case별 데이터는 그 case에 넣으세요.

<!-- en: 60272777b2 -->
### `E0122`: enum이 가질 수 없는 shape 절

`case`가 있는 enum은 `json` shape를 가질 수 있습니다. `type` 키에 case의 이름이 들어갑니다. 다음은 이 방식으로 표현할 수 없습니다:

- `shape doc = yaml`이나 `shape line = re"..."` 같은 다른 형식
- `case`가 없는 enum
- 타입 매개변수가 있는 enum
- `type`이라는 필드가 있는 case

```onion
enum Event {
  shape doc = yaml
  case Closed(reason: String)
}
// E0122: enum Event can only have a json shape ...
```

해결: `shape doc = json`을 쓰세요. 단순한 상수로 된 enum이라면 `String`으로 읽고 `Color::valueOf(name)`을 쓰세요. `type`이라는 필드는 이름을 바꾸세요.

<!-- en: 2e83a4d051 -->
### `E0123`: 구문에 맞지 않는 사용

사용한 부분의 구문 타입이나 형태가 틀렸습니다.

```onion
import syntax { timing.* }

val a = "3"s                 // E0123: expected Expr[Int] here, but this is Literal[String]
retry!(3 time) { poll() }    // E0123: expected "times" here, but this is `time`
```

해결: 메시지가 보여 주는 형태로 쓰세요. [매크로](../guide/macros.md)를 참고하세요.

<!-- en: bdc843681e -->
### `E0124`: import하지 않은 구문

`1s`나 `retry!(...)` 같은 사용에 import한 구문이 없거나, 그것을 정의한 파일과 같은 파일에 있습니다.

```onion
println(1s)
// E0124: `s` is not imported. Add this line after `module`: import syntax { timing.seconds }
```

해결: `import syntax` 줄을 추가하세요. 구문은 사용하는 파일과 다른 파일에 정의하세요.

<!-- en: 87417a6960 -->
### `E0125`: 잘못된 `import syntax`

`import syntax`에 없는 모듈이나 구문이 있거나, 두 import가 같은 형태를 가져옵니다.

```onion
import syntax { timing.*; other.* }

val t = 1s    // E0125: `s` could be timing.seconds or other.sec
```

해결: 그중 하나를 이름으로 import하세요. 이름으로 한 import가 `.*`보다 우선합니다.

<!-- en: d072237a41 -->
### `E0126`: 동작할 수 없는 구문 정의

패턴을 읽을 수 없거나, 템플릿이 사용 위치 주변의 코드에 작용하게 됩니다.

```onion
module lib

syntax(days) n:Expr[Int] "d" : Int = n                 // E0126: `3d` is already a Double
syntax(now)[T] now!() body:Block[T] : T = { return body }  // E0126: a template cannot use `return`
```

해결: 메시지를 따르세요. 규칙은 [매크로](../guide/macros.md#rules-for-a-definition)에 있습니다.

<!-- en: a89eddaeab -->
### `E0127`: 구문이 거부한 사용

정의가 `error("...")`로 쓴 자체 메시지로 이 사용을 거부합니다.

```onion
within!(3) { poll() }    // E0127: write 3s or 500ms (from syntax timing.within)
```

해결: 메시지가 말하는 대로 하세요.

<!-- en: ba259976ac -->
### `E0128`: 인터페이스 메서드의 구현이 public이 아님

인터페이스의 메서드를 구현하는 메서드가 `protected`나 `internal`입니다. 인터페이스를 통한 호출이 거기에 닿을 수 없습니다.

```onion
interface Greeter { def greet(): String }
class Impl conforms Greeter {
public:
  def this {}
protected:
  def greet(): String = "hi"   // E0128: greet() implements a method of Greeter, so it must be public
}
```

해결: 메서드를 `public:` 섹션으로 옮기거나 `internal`을 지우세요. 구체 하위 클래스가 모두 public 메서드로 오버라이드한다면 추상 클래스는 그대로 두어도 됩니다.

<!-- en: 9ba45f8e94 -->
### `E0129`: 값으로 쓴 `match`에 기본 case가 없음

`match`의 결과를 쓰는데(대입, 반환, 전달) `case _ =>`가 없습니다. 맞는 case가 없으면 값이 없게 됩니다.

```onion
val r: String = v match { case 1 => "a" }   // E0129
```

해결: `case _ => ...`를 추가하세요. sealed 타입의 모든 경우를 나열한 `match`에는 필요 없습니다(빠진 것이 있으면 E0042입니다).

구성 요소 안을 들여다보는 레코드 패턴은 그 패턴이 받는 값만 다룹니다. 메시지에 빠진 값의 예가 나옵니다:

```onion
record Flags(a: Boolean, b: Boolean)

val n: Int = flags match {     // E0129: not covered: Flags(false, _)
  case Flags(true, _) => 1
}
```

<!-- en: e463b90a6f -->
### `E0130`: 값을 받지 못한 필드

생성자가 필드에 값을 주지 않고 끝날 수 있습니다. 그러면 나중에 `null`로, `val`이라면 `0`으로 읽힐 수 있습니다.

```onion
class User {
  val name: String        // E0130 when a constructor does not set it
  var nickname: String?   // fine: null is a value of String?
  var visits: Int         // fine: starts at 0
public:
  def this(name: String) {
    if name != "" { this.name = name }   // not set when name is ""
  }
}
```

모든 `val`과, `null`을 허용하지 않는 타입의 모든 `var`를 검사합니다. `static` 필드는 선언할 때 값이 필요합니다.

다음 중 하나로 고치세요:

- 선언할 때 값을 줍니다: `var name: String = ""`.
- 모든 생성자의 모든 경로에서 필드에 대입합니다. 예외를 던지는 경로는 세지 않습니다.
- `null`이 정말 그 필드의 값이라면 타입을 `T?`로 선언합니다.

<!-- en: fbd5976025 -->
### `E0099`: 타입 매개변수가 있는 균일 enum

균일 enum(`case`가 없는 것)에 타입 매개변수가 있습니다. 이것은 `java.lang.Enum`으로 컴파일되는데, JVM은 그것이 제네릭인 것을 허용하지 않습니다. 제네릭이 될 수 있는 것은 ADT enum(`case`가 있고 sealed 인터페이스와 레코드가 되는 것)뿐입니다.

```onion
enum Color[T] { RED, GREEN }
// E0099: enum Color cannot take type parameters ...
```

해결: 타입 매개변수를 지우세요. case마다 정말 자체 타입 인자가 필요하면 ADT(`case`) enum으로 바꾸세요.

<!-- en: 1f468a4d41 -->
### `E0100`: 한 `case`에서 이름을 바인딩하는 대안

`case`가 `|`로 패턴을 나누는데 그중 하나가 이름을 바인딩합니다. 타입 패턴, 구조 분해 패턴, 정규식 패턴, 또는 단순한 이름입니다. 다른 대안이 맞으면 그 이름에는 값이 없게 됩니다.

```onion
enum Shape { case Circle(radius: Double); case Square(side: Double); case Triangle(base: Double, height: Double) }
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square | t: Triangle => false   // E0100: only Triangle's binding survives
    case _ => false
  }
}
isRound(new Square(2.0))   // would throw: class Square cannot be cast to class Triangle
```

해결: 각각 별도의 `case`로 쓰세요:

```onion
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square => false
    case t: Triangle => false
  }
}
```

단순한 값(`case 1 | 2 | 3 =>`)은 괜찮습니다.

<!-- en: ff76f126c4 -->
### `E0101`: 람다의 매개변수 개수가 맞지 않음

람다의 매개변수 개수가 기대하는 함수 타입과 다릅니다. 메시지에 두 개수와 기대하는 타입이 나옵니다.

```onion
val m = ["a": 1, "b": 2]
m.filter { e -> e.getValue() > 0 }      // E0101: Map's filter takes (key, value)
[1, 2].fold(0) { acc -> acc }           // E0101: fold's function takes (acc, element)
```

해결: 함수 타입이 받는 매개변수로 람다를 쓰세요: `m.filter { k, v -> v > 0 }`, `[1, 2].fold(0) { acc, x -> acc + x }`.

<!-- en: fe5818d017 -->
### `E0069`: 지역 val에 초깃값이 필요함

지역 `val`을 초깃값 없이 선언했습니다(`= expr`가 없음). `var`와 달리 나중에 대입할 수 없으므로 JVM의 기본값 0만 읽히게 됩니다. 그것은 값이 아니라 버그입니다.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String   // E0069: x is never initialized
    IO::println(x)
    return 0
  }
}
```

해결: 선언할 때 초깃값을 주거나(`val x: String = ...`), 정말 나중에 대입해야 하면 `var`를 쓰세요. 생성자에서 초기화하는 `val` 필드는 해당하지 않습니다.

<!-- en: a1d1642401 -->
## 생성자 오류

<!-- en: 99d650a73b -->
### `E0087`: 보조 생성자는 주 생성자에 위임해야 함

클래스에 주 생성자가 있습니다. 매개변수 목록이 있거나 `extends`에 인자가 있는 경우입니다. 그런데 클래스의 `def this`가 주 생성자에 위임하지 않습니다. 상위 클래스를 호출하고 `val`/`var` 매개변수를 저장하는 것은 주 생성자뿐입니다.

```onion
class Point(val x: Int, val y: Int) {
public:
  def this(x: Int) { }   // E0087: must delegate — write `: this(x, 0)`
}
```

해결: 위임을 추가하세요: `def this(x: Int) : this(x, 0) { }`.

매개변수 없는 `def this { ... }`는 하나까지 허용됩니다. 필드가 설정된 뒤에 실행되며, 두 번째는 E0087입니다.

<!-- en: f19b908d54 -->
### `E0088`: 생성자 위임의 순환

둘 이상의 생성자가 서로 위임하며 순환하고, 상위 클래스를 호출하는 생성자에 이르는 경로가 없습니다. `new`를 하면 `StackOverflowError`가 됩니다.

```onion
class C {
public:
  def this(a: Int) : this("s") { }   // E0088
  def this(s: String) : this(1) { }
}
```

해결: 순환 속의 생성자 하나가 위임하지 않게 하세요(클래스에 주 생성자가 있으면 그것에 위임하세요).

<!-- en: 37275f48d7 -->
### `E0089`: 레코드나 enum 본문의 생성자

레코드와 enum에는 구성 요소나 매개변수 목록으로 만든 생성자가 하나만 있습니다. 본문에 다른 생성자를 선언할 수 없습니다.

```onion
record R(a: Int, b: Int) {
public:
  def this(a: Int) { }   // E0089
}
```

해결: 정적 팩터리를 쓰세요(`static def of(a: Int): R = new R(a, 0)`). 레코드의 구성 요소를 검사하려면 매개변수도 `return`도 없는 `def this { ... }`를 하나만 쓰세요.

<!-- en: d18f2f6611 -->
### `E0090`: 다른 생성자에 위임하기 전의 `this`

`: this(...)`나 `extends B(...)`의 인자가 `this`나 필드를 씁니다. 그 시점에는 객체가 아직 없습니다.

```onion
class F(val x: Int) {
public:
  var seed: Int = 3
  def this : this(seed) { }   // E0090: `seed` is a field of the not-yet-built object
}
```

해결: 매개변수나 상수를 넘기세요. 람다는 나중에 실행되므로 거기서 `this`를 써도 됩니다.

<!-- en: 1c587532f1 -->
## 제어 흐름 오류

<!-- en: 8b356543ec -->
### `E0048`: 루프 밖의 break

`break`(레이블이 있든 없든)가 어떤 루프에도 들어 있지 않습니다.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    break   // E0048: no enclosing loop
    return 0
  }
}
```

해결: `break`는 `while`, `for`, `foreach` 루프 안에서만 쓰세요.

<!-- en: 2f5b35350f -->
### `E0049`: 루프 밖의 continue

`continue`(레이블이 있든 없든)가 어떤 루프에도 들어 있지 않습니다.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    continue   // E0049: no enclosing loop
    return 0
  }
}
```

해결: `continue`는 `while`, `for`, `foreach` 루프 안에서만 쓰세요.

<!-- en: 4ea1d1bd5b -->
### `E0050`: 정적 문맥에는 현재 인스턴스가 없음

수신 인스턴스가 없는 `static` 메서드 안에서 `this`를 썼습니다.

```onion
class Test {
public:
  static def s(): Int { return this.hashCode() }   // E0050: s is static
  static def main(args: String[]): Int { return 0 }
}
```

해결: `static`을 지우거나 인스턴스를 매개변수로 넘기세요.

`extension` 메서드 안의 `super`도 E0050이며, 메시지는 따로 있습니다. 수신 객체가 `this`이므로 거기에 메서드를 호출하세요.

<!-- en: 6545da5cd9 -->
### `E0117`: 폐지된 `self`

`self`는 `this`를 쓰는 다른 방법이었습니다. 폐지되었으므로(RFC #2788) 모든 `self`에서 이 오류가 나옵니다. 한 파일의 `self`는 한 번에 모두 알려 줍니다. 정적 코드에서는 E0050 대신 E0117이 나옵니다.

```onion
class Counter {
  var n: Int
public:
  def this { self.n = 0 }   // E0117: write this.n
}
```

해결: `this`를 쓰세요. `onion migrate <path>`는 지정한 파일의 모든 `self`를 고칩니다. 문자열의 `#{...}` 안에 있는 것도 포함됩니다.

<!-- en: 346985323d -->
### `E0118`: do 블록의 단계가 모나드의 값이 아님

`do[M]` 블록에서 각 `x <- e`의 오른쪽과 단독 문장은 모두 `M`의 값이어야 합니다. 단계의 타입이 무엇이든 코드는 같습니다(예전에는 `void` 단계가 E0040, 다른 타입이 E0005였습니다).

```onion
val r = do[Option] { x <- 42; yield x }   // E0118: 42 is an Int, not an Option
val s = do[Option] { x <- [1, 2]; yield x } // E0118: a List is another monad, not an Option
```

다른 모나드의 단계도 E0118입니다. `do` 블록 하나는 모나드 하나에서만 동작합니다.

해결: 값을 감싸거나(`x <- Option::some(42)`), 일반 값은 블록 밖에서 `val`로 바인딩하세요. 부수 효과는 `yield` 블록에 넣으세요: `yield { println(".."); x }`.

<!-- en: c83cdcd676 -->
### `E0119`: `sum`에는 요소 타입의 `Numeric` 인스턴스가 필요함

`sum`은 요소 타입에 `Numeric` 인스턴스가 있는 리스트에서 동작합니다: `Int`, `Long`, `Double`, `Float`, `BigInteger`, `BigDecimal`. 다른 타입(`Short`, `Number`, 직접 만든 타입)은 E0119입니다. 예전에는 메시지가 `instance`라는 존재하지 않는 타입을 말했습니다.

```onion
val xs: List[Short] = [1 as Short]
xs.sum()   // E0119: sum needs a Numeric instance for Short
```

해결: 합계가 `Double`이면 `xs.sumBy { x -> x.doubleValue() }`를 쓰거나, `import { onion.typeclass.Numeric }` 뒤에 `instance Numeric[Short] { ... }`를 선언하세요.

<!-- en: 4e7aefe4e0 -->
### `E0058`: 레이블을 찾을 수 없음

레이블이 있는 `break`/`continue`가 바깥 루프 어디에도 없는 레이블을 가리킵니다.

```onion
class Test {
public:
  static def main(args: String[]): void {
    foreach i: Int in 0..3 {
      break nosuch   // E0058: no enclosing loop labeled nosuch
    }
  }
}
```

해결: 대상 루프에 레이블을 붙이거나(`outer: foreach ... { break outer }`), 레이블의 철자를 고치세요.

<!-- en: 166a136a77 -->
## 패턴 매칭 오류

<!-- en: 53afec7fee -->
### `E0042`: 모든 경우를 다루지 않는 match

sealed 타입에 대한 `match`가 모든 경우를 다루지 않습니다.

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape

shape match {
  case Circle(r) => println("circle")
  // missing Rect case → E0042
}
```

<!-- en: 00f71d3d40 -->
### `E0043`: 알 수 없는 이름 있는 인자

호출에 쓴 `name = value`의 이름이 메서드, 생성자, 함수의 어떤 매개변수와도 맞지 않습니다.

```onion
class T {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, nope = 2) }   // E0043: f has no parameter named nope
}
```

해결: 인자 이름의 철자를 선언과 비교하세요.

<!-- en: 31235725fc -->
### `E0044`: 중복된 인자

한 호출에서 같은 매개변수에 값을 두 번 주었습니다. 예를 들면 이미 쓴 것을 이름 있는 인자로 되풀이한 경우입니다.

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, x = 2) }   // E0044: x is already bound
}
```

해결: 되풀이한 인자를 지우세요.

<!-- en: eca6d47e80 -->
### `E0045`: 이름 있는 인자 뒤의 위치 인자

호출에서 이름 있는 인자 뒤에 위치 인자가 있습니다. 첫 이름 있는 인자부터는 뒤의 인자에 모두 이름이 있어야 합니다. 그렇지 않으면 위치 인자가 어느 매개변수에 해당하는지 분명하지 않습니다.

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, 2) }   // E0045: 2 comes after a named argument
}
```

해결: 나머지 인자에 모두 이름을 붙이거나, 위치 인자를 앞으로 옮기세요.

<!-- en: 82b28f7ae2 -->
### `E0046`: 구조 분해의 이름 개수가 맞지 않음

`val`/`var (a, b, ...)` 선언(또는 중첩 패턴)의 변수 개수가 레코드의 구성 요소 개수와 다릅니다.

```onion
record Point(x: Int, y: Int)
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b, c) = new Point(1, 2)   // E0046: Point has 2 fields, 3 bindings given
    return 0
  }
}
```

해결: 이름의 개수를 레코드의 구성 요소 개수에 맞추세요.

<!-- en: cfe613d755 -->
### `E0047`: 레코드 타입이 아님

`val`/`var (a, b, ...) = expr`를 레코드 타입이 아닌 값에 썼습니다. 위치로 바인딩할 구성 요소가 없습니다.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b) = "not a record"   // E0047: String is not a record type
    return 0
  }
}
```

해결: 레코드를 구조 분해하거나, 값 전체를 일반 `val`/`var`로 바인딩하세요.

<!-- en: 642ae5ef31 -->
### `E0059`: 잘못된 정규식 리터럴

`re"..."` 리터럴(단독, `match case`, `from re"..."` 절)이 올바른 정규식이 아닙니다. 컴파일할 때 검사하므로, 잘못된 패턴이 실행 중에 `PatternSyntaxException`을 던질 때까지 기다리지 않습니다.

```onion
val p = re"(unclosed"   // E0059: invalid regular expression literal
```

해결: 패턴을 고치세요.

<!-- en: ccfba498e0 -->
### `E0131` — 잘못된 시간 길이 리터럴

`duration"..."` 리터럴의 텍스트가 시간의 길이가 아닙니다.

```onion
val limit = duration"5 minutes"   // E0131
```

해결: 숫자에 단위 `w`, `d`, `h`, `m`, `s`, `ms`를 붙여 큰 것부터 작은 것 순으로 쓰세요: `duration"5m"`, `duration"1h30m"`.

<!-- en: eb89a48646 -->
### `E0060`: 캡처 그룹과 이름의 개수가 맞지 않음

`case re"..." (b1, b2, ...)` 패턴(또는 `record ... from re"..."` 절)의 이름이나 구성 요소 개수가 캡처 그룹의 개수와 다릅니다.

```onion
"x" match {
  case re"(\d+)-(\d+)" (a) => a   // E0060: pattern has 2 groups, 1 binding given
  case _ => "no"
}
```

해결: 이름(또는 레코드 구성 요소)의 개수를 패턴의 캡처 그룹 개수에 맞추세요.

<!-- en: c5e26879b8 -->
## 구문 분석 오류

구문 오류에는 `E` 코드가 없습니다. 발견한 토큰과 기대한 토큰을 알려 줍니다.

```
Test.on:2:10: Syntax error. Encountered "{", but expecting ";"
```

<!-- en: 4bd6ecef53 -->
## 경고

`E` 코드와 달리 `W` 코드는 기본적으로 컴파일을 실패시키지 않습니다(`--warn error`로 오류로 바꿀 수 있습니다). `--Wno`로 하나씩 끌 수 있습니다(각 코드의 `--Wno` 이름은 [컴파일러 도구](../tools/compiler.md#-wno-codes)에 있습니다).

**(reserved)**(예약됨)로 표시한 코드는 선언되어 있고 `--Wno`에 쓸 수 있지만, 아직 어떤 컴파일러 단계도 내지 않습니다. 그래서 빌드 로그에 나올 수 없습니다.

| 코드 | 의미 |
|------|---------|
| `W0001` | 쓰지 않은 변수 |
| `W0002` | 쓰지 않은 import(예약됨) |
| `W0003` | 도달할 수 없는 코드 |
| `W0004` | 사용이 권장되지 않는 기능(예약됨) |
| `W0005` | 가려진 변수 |
| `W0006` | 쓰지 않은 매개변수 |
| `W0007` | 빈 블록(예약됨) |
| `W0008` | 중복된 캐스트(예약됨) |
| `W0009` | null 접근 가능성(예약됨) |
| `W0010` | 불필요한 타입 변환(예약됨) |
| `W0011` | 검사되지 않는 캐스트: 실행 시 검사가 D의 타입 인자(`o as List[String]`)나 타입 변수 D(`o as T`)를 확인할 수 없는 `e as D`. 상위 타입으로의 캐스트, 모두 `Object`인 인자, 원본에서 인자가 정해지는 하위 타입으로의 캐스트(`ls as ArrayList[String]`)에는 경고하지 않습니다 |
| `W0012` | 널 불가 타입에 null을 대입함 |
| `W0013` | 의심스러운 문자열 보간 구문 |
| `W0014` | main이 정의되어 있어 최상위 문장이 무시됨 |
| `W0015` | 박싱된 플랫폼 값이 널 불가 원시 타입으로 암시적으로 언박싱됨 |
| `W0016` | `@TailRecursive` 애너테이션이 있지만 메서드나 그 상호 재귀 그룹을 최적화하지 못함 |
| `W0017` | 라이브러리 jar의 `META-INF/onion/effect-table.txt` 형식이 잘못되어 전체를 무시함(jar와 줄을 알려 줍니다) |
| `W0018` | 라이브러리 jar의 효과 테이블에 그 jar에 없는 클래스가 있어 해당 항목을 무시함 |
| `W0019` | 불변 빌더 메서드(`Http.Request.header` 등)의 결과를 문장으로 버려서 호출이 아무 일도 하지 않음. `String`, `List`, `java.time` 값, `BigDecimal`의 바뀐 사본도 마찬가지입니다. `xs.sort()`와 `s.trim()`은 `xs`와 `s`를 그대로 둡니다 |
| `W0020` | `extension` 메서드의 이름과 매개변수 개수가 기존 멤버(자체 또는 상속)와 같음. 언제나 기존 멤버가 우선하므로 확장 메서드는 결코 호출되지 않습니다 |
| `W0021` | 메서드가 `history`를 깨뜨릴 수 있음: 솔버가 반례를 찾았습니다(프로그램이 결코 이르지 않는 정수 오버플로에 기댄 것일 수 있어 경고입니다) |
| `W0022` | Shape의 계약을 검사하지 않음: 값 타입의 표본을 만들 수 없습니다 |
| `W0023` | 빌드가 계약 술어를 실행하지 않음: 효과가 `mutate`를 넘거나(출력, 입출력, `unknown` 호출), 10초 안에 끝나지 않았습니다. 왕복 검사(`E0114`)가 그런 효과가 있는 코드를 실행하게 되거나 제시간에 끝나지 않은 `Shape`도 해당합니다 |
| `W0024` | 메서드가 `history`에 나온 필드에 쓰는데, history가 계속 성립하는지 어떤 검사로도 정하지 못함: 필드가 `Int`가 아니거나, 솔버가 메서드 본문을 모델링하지 못하거나, 쓰기가 람다 안에 있거나, 증명에 클래스의 `invariant`가 필요하거나(컴파일 시점에는 아직 증명된 것이 없으므로 생성자가 깨뜨릴 수 있습니다), history가 `x >= old(x)`, `x <= old(x)`, `x == old(x)` 형태가 아닙니다. 그곳에서는 아무것도 history를 보장하지 않습니다 |
| `W0025` | 오버라이드가 상속한 계약을 깨뜨릴 수 있음: 솔버가 반례를 찾았습니다(프로그램이 결코 이르지 않는 정수 오버플로에 기댄 것일 수 있어 경고입니다) |
| `W0026` | `--contracts runtime`이 계약 절 하나를 실행 시 강제하지 않으며, 이유를 알려 줌(감시되지 않는 절이 조용히 지나가지 않도록 하는 경고입니다) |
| `W0027` | 메서드의 계약을 검증 없이 믿음(`@Trusted`): 본문을 검사하지 않고 호출하는 쪽은 계약에 기댑니다. 사용한 곳을 모두 나열합니다 |
| `W0028` | 메서드가 자신의 `ensures`를 깨뜨릴 수 있음: 솔버가 본문이 끝났을 때 절이 거짓이 되는 값을 찾았습니다 |
| `W0030` | `override`가 없는 메서드가 상속한 구체 메서드와 `?`나 박싱만 다름(`Base.dec(k: Int)` 옆의 `dec(k: Int?)`, 또는 그 반대). 이것은 별도의 오버로드이고, 기반 타입을 통한 호출은 기반 메서드를 실행합니다. 오버라이드는 기반의 매개변수 타입을 그대로 씁니다. 그 타입으로 `override`를 붙이거나(`override def dec(k: Int)`), 따로 두려면 메서드 이름을 바꾸세요 |
| `W0031` | 와일드카드 import(`import { totally.nonexistent.pkg.* }`)가 JDK, 클래스패스, 소스 어디에도 클래스가 없는 패키지를 가리킴. 철자를 확인하거나 jar를 클래스패스에 추가하세요. |
| `W0032` | 더는 나오지 않음. 이제 최상위 `val`을 읽는 클래스는 프로그램이 어느 파일에서 시작하든 그 값을 봅니다. |
| `W0033` | 타입 위치에 함수 타입을 `Function1[A, B]`(또는 `Function0[R]`, `Function2[A, B, R]` 등)로 씀. `A -> B`, `() -> R`, `(A, B) -> R`와 같은 타입이므로 화살표 형태로 쓰세요. `onion migrate`가 모두 고쳐 줍니다. 전체 이름 `onion.Function1[...]`이나 `import` 안에서는 알리지 않습니다. |
| `W0034` | `String`의 `split`은 정규식을 받는데, 특수 문자 하나가 주어졌습니다. `path.split(".")`은 아무 부분도 주지 않고, `split("\|")`은 모든 글자 사이를 자릅니다. 그 문자 자체에서 나누려면 `path.split(re"\.")`이라고 쓰세요. 이것도 `List`를 줍니다. |

<!-- en: bf2566f419 -->
## 모든 진단 코드

앞의 절들은 가장 만나기 쉬운 코드를 예제와 함께 설명합니다. 이 표에는 모든 `E`와 `I` 코드가 있으므로 빌드 로그에 나온 코드를 언제든 찾아볼 수 있습니다. `W` 코드는 [경고](#warnings)를 참고하세요.

| 코드 | 의미 |
|------|---------|
| `I0000` | 컴파일러 내부 오류: 여러분의 프로그램이 아니라 컴파일러의 버그 |
| `E0000` | … 타입이 필요하지만 … 타입이 쓰임 |
| `E0001` | 연산자 …를 … 타입에 적용할 수 없음 |
| `E0002` | 변수를 찾을 수 없음 |
| `E0003` | 클래스를 찾을 수 없음 |
| `E0004` | 필드 ….…를 찾을 수 없음 |
| `E0005` | 적용할 수 있는 메서드 ….…(…)를 찾을 수 없음 |
| `E0006` | 모호한 메서드 |
| `E0007` | 지역 변수 …가 두 번 정의됨 |
| `E0008` | 클래스 …가 두 번 정의됨 |
| `E0009` | 필드 ….…가 두 번 정의됨 |
| `E0010` | 메서드 ….…(…)가 두 번 정의됨 |
| `E0011` | 전역 변수 …가 두 번 정의됨 |
| `E0012` | 함수 …(…)가 두 번 정의됨 |
| `E0013` | 클래스 …에서 메서드 ….…(…)에 접근할 수 없음 |
| `E0014` | 클래스 …에서 필드 ….…에 접근할 수 없음 |
| `E0015` | 클래스 …에 클래스 …에서 접근할 수 없음 |
| `E0016` | …를 포함하는 상속 관계가 순환함 |
| `E0018` | 클래스 …의 상속이 잘못됨: … |
| `E0019` | 메서드 ….…를 호출할 수 없음 |
| `E0020` | 이 메서드는 값을 반환할 수 없음 |
| `E0021` | 적용할 수 있는 생성자 …(…)를 찾을 수 없음 |
| `E0022` | 모호한 생성자 |
| `E0023` | 인터페이스가 필요하지만 … 타입이 쓰임 |
| `E0025` | 생성자 …(…)가 두 번 정의됨 |
| `E0026` | 생성된 메서드 ….…(…)가 두 번 정의됨 |
| `E0027` | … 타입은 박싱할 수 없음 |
| `E0028` | 대입할 수 있는 대상이 필요함 |
| `E0029` | 타입 매개변수 …가 두 번 정의됨 |
| `E0030` | … 타입은 타입 인자를 받지 않음 |
| `E0031` | … 타입은 타입 인자 …개가 필요하지만 …개를 받음 |
| `E0032` | 타입 인자 …는 참조 타입이어야 함 |
| `E0033` | 메서드 ….…는 타입 인자를 받지 않음 |
| `E0034` | 메서드 ….…는 타입 인자 …개가 필요하지만 …개를 받음 |
| `E0035` | 소거 후 JVM 시그니처 충돌: ….…… |
| `E0036` | val …에 대입할 수 없음 |
| `E0037` | 클래스 …는 추상 메서드 …(…)를 구현하거나 abstract로 선언해야 함 |
| `E0038` | 추상 클래스 …를 인스턴스화할 수 없음 |
| `E0039` | 메서드 …(…)는 …의 final 메서드를 오버라이드할 수 없음 |
| `E0040` | 메서드 …를 원시 타입 …에 호출할 수 없음 |
| `E0041` | … 타입은 올바른 호출 대상이 아님 |
| `E0042` | 모든 경우를 다루지 않는 match |
| `E0043` | 알 수 없는 매개변수 이름: … |
| `E0044` | 중복된 인자: … |
| `E0045` | 이름 있는 인자 뒤에는 위치 인자를 쓸 수 없음 |
| `E0046` | 구조 분해 패턴의 이름 개수가 맞지 않음 |
| `E0047` | …는 레코드 타입이 아니거나 존재하지 않음 |
| `E0048` | break는 루프 안에서만 쓸 수 있음 |
| `E0049` | continue는 루프 안에서만 쓸 수 있음 |
| `E0050` | 정적 문맥에는 현재 인스턴스가 없음 |
| `E0051` | 메서드 …에 반환 타입이 필요함 |
| `E0052` | 람다 매개변수 …에 타입이 필요함 |
| `E0053` | 순환하는 타입 별칭: … |
| `E0054` | 중복된 타입 별칭: … |
| `E0055` | 함수 …에 본문이 필요함 |
| `E0057` | 타입 매개변수 …의 값은 null일 수 있어 직접 접근할 수 없음 |
| `E0058` | 바깥 루프 중에 레이블 …을 정의한 것이 없음 |
| `E0059` | 잘못된 정규식 리터럴: … |
| `E0060` | 패턴의 캡처 그룹은 …개인데 이름은 …개임 |
| `E0061` | 구성 요소 …의 타입 …는 `…` 절에서 만들 수 없음 |
| `E0062` | 구성 요소 …의 타입 …는 derive!가 직렬화할 수 없음 |
| `E0063` | 알 수 없는 derive! 마커: `…` |
| `E0066` | 로 타입 …는 쓸 수 없음. 타입 인자를 지정하세요(예: |
| `E0067` | 메서드 …가 …를 반환하지 않고 본문의 끝에 이를 수 있음 |
| `E0068` | 메서드 …(…)에 override가 있지만 …의 상위 클래스나 인터페이스의 메서드를 오버라이드하지 않음 |
| `E0069` | 지역 val …은 선언할 때 초기화해야 함 |
| `E0070` | … 타입의 값은 null일 수 있어 직접 접근할 수 없음 |
| `E0071` | …는 타입이 아니라 변수임 |
| `E0072` | 추상 메서드 …는 본문을 가질 수 없음(본문이 조용히 무시됩니다) |
| `E0073` | foreach는 Map(…)을 직접 순회할 수 없음 |
| `E0076` | 알 수 없는 shape 형식: `…` |
| `E0077` | tool `…`이 여기서 `…`을 수행하지만(… 호출) 선언하지 않음 |
| `E0078` | tool `…`이 권한 `…`을 선언하지만 본문에 그것을 쓸 수 있는 것이 없음 |
| `E0079` | tool `…`의 권한 `…`이 잘못됨: … |
| `E0081` | tool 매개변수를 명령줄에서 변환할 수 없음 |
| `E0082` | 중복된 tool 이름: `…` |
| `E0083` | …에 대한 이 catch 절에는 도달할 수 없음: 앞의 … 절이 이미 처리함 |
| `E0084` | …에 중복된 확장 메서드 …(…) |
| `E0085` | 정적 메서드 …에 본문이 필요함 |
| `E0086` | …에 중복된 레코드 구성 요소 … |
| `E0087` | 클래스 …에 주 생성자가 있으므로 모든 `def this`가 그것에 위임해야 함 |
| `E0088` | …의 생성자 위임이 상위 클래스를 호출하는 생성자에 이르지 않음 |
| `E0089` | 레코드나 enum은 `def this`를 선언할 수 없음: …에는 이미 표준 생성자가 있음 |
| `E0090` | … 객체가 생기기 전에 생성자 위임 인자에서 `this`를 씀 |
| `E0091` | …는 변수가 아니라 클래스임 |
| `E0092` | 원시 타입 …를 `new`로 인스턴스화할 수 없음 |
| `E0093` | 매개변수 `…`과 `…`(`…`의 것)가 같은 옵션 `--…`에 응답하게 됨 |
| `E0094` | `main`의 매개변수 `…`은 … 타입이고, 인자에서 읽을 수 없음 |
| `E0095` | `main`의 String[] 또는 List 매개변수 `…`이 지원하지 않는 위치에 있음 |
| `E0096` | 추상 메서드 …는 private일 수 없음 |
| `E0097` | 인스턴스 …가 이미 정의됨((trait, 타입)마다 최대 하나) |
| `E0098` | enum …이 공유 매개변수와 `case`를 섞음 |
| `E0099` | enum …은 타입 매개변수를 가질 수 없음 |
| `E0100` | 이 `case`는 타입, 구조 분해, 정규식, 바인딩 패턴을 `,`로 둘 이상 묶음 |
| `E0101` | 이 람다는 매개변수가 …개인데, 기대하는 함수 타입 …는 …개를 받음 |
| `E0102` | …에 대한 extension 블록이 이미 있음(같은 타입의 메서드는 한 블록으로 합치세요) |
| `E0103` | `foreach (a, b) in ...`은 Map의 엔트리를 순회하거나 레코드, 엔트리, 리스트, 배열인 요소를 분해하지만, 이것은 …임 |
| `E0104` | …(): …는 ….…(): …를 오버라이드할 수 없음(반환 타입 중 하나가 원시 타입이면 둘이 같아야 합니다) |
| `E0105` | `…` 절은 계약인데 계약이 꺼져 있음(`--contracts check`로 컴파일하세요) |
| `E0106` | 이 계약이 호출하는 …는 …(계약은 입출력을 하거나 메모리에 쓸 수 없습니다) |
| `E0107` | `old(...)`는 `ensures`나 `history`에서만 쓸 수 있음 |
| `E0108` | 이 `history`는 원순서(preorder)가 아님: …는 반사적이면서 추이적이지 않음 |
| `E0109` | 이 쓰기는 history …(…의 것)를 깨뜨릴 수 있음 |
| `E0110` | `invariant`나 `history`가 가변 객체를 담는 필드를 쓰거나, 그 필드를 다른 객체를 통해 씀 |
| `E0111` | `invariant`나 `history`가 있는 클래스가 Java 클래스를 확장함 |
| `E0112` | 이 메서드는 history …를 깨뜨림. 실행을 시작한 상태는 … |
| `E0113` | 닫힌 술어 …는 빌드가 실행하면 …임 |
| `E0114` | Shape …가 왕복 계약을 깨뜨림 |
| `E0115` | `super.…(...)`가 …의 추상 메서드를 호출함 |
| `E0116` | 클래스 …가 기본 …(…)를 … 각각에서 상속하는데, 어느 것도 다른 것을 오버라이드하지 않음 |
| `E0117` | `self`는 폐지됨. `this`를 쓰세요 |
| `E0118` | do 블록에서 `<-`의 오른쪽(또는 문장)은 모나드의 값이어야 하지만, 이것은 …임 |
| `E0119` | `sum`에는 요소 타입의 `Numeric` 인스턴스가 필요함: Int, Long, Double, Float, BigInteger, BigDecimal은 됩니다. 다른 타입에는 `xs.sumBy { x -> x.doubleValue() }`를 쓰세요 |
| `E0120` | 애너테이션 …: 알 수 없는 대상, 알 수 없는 retention, 또는 허용되지 않는 구성 요소 타입이나 기본값 |
| `E0121` | enum …에는 `case`가 있으므로 본문에는 메서드만 선언할 수 있음 |
| `E0122` | enum …은 json shape만 가질 수 있음 |
| `E0123` | 여기에는 …가 필요하지만 이것은 …임. 형태: … |
| `E0124` | …를 import하지 않음. `import syntax { … }`를 추가하세요 |
| `E0125` | import할 그런 구문이 없거나, …가 …일 수도 …일 수도 있음 |
| `E0126` | 구문 정의: 패턴이나 템플릿이 동작할 수 없음 |
| `E0127` | 구문 정의가 `error("...")`로 내는 메시지 |
| `E0128` | 메서드 …(…)(…의 것)는 인터페이스 …의 메서드를 구현하므로 public이어야 함 |
| `E0129` | 이 `match`는 값으로 쓰이므로 `case _ =>`가 필요함 |
| `E0130` | 필드 …가 값을 받지 못함 |
| `E0131` | "…"은 시간의 길이가 아닙니다 |

<!-- en: 73c9499ed9 -->
## 참고

- [언어 명세](specification.md)
- [표준 라이브러리](stdlib.md)
