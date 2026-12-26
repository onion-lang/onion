<!-- en: a8d8d8ed39 -->
# 널 안전성

Onion은 Kotlin에서 영감을 받은 null 안전 기능을 제공하여 `NullPointerException`을 컴파일할 때 피하도록 돕습니다.

<!-- en: 13e59bea01 -->
## 널 허용 타입

Onion의 타입은 기본적으로 `null`을 담을 수 없습니다. `null`을 허용하려면 `?`를 뒤에 붙입니다.

```onion
// Non-nullable: not meant to hold null
val name: String = "Alice"
// val name: String = null  // W0012 warning — see "Null Literal Checking" below

// Nullable: can be null
val maybeName: String? = null  // OK
val anotherName: String? = "Bob"  // Also OK
```

널 비허용 타입에 `null` 리터럴을 대입하면 오류가 아니라 **경고**입니다. 그래서 `val anything: Object = null`처럼 `null`이 평범한 JVM 코드인 곳에서는 계속 쓸 수 있습니다. 이렇게 정한 이유와 자신의 빌드에서 오류로 바꾸는 방법은 [null 리터럴 검사](#null-literal-checking-w0012)에서 설명합니다.

<!-- en: c8678c83ac -->
### 타입 호환성

- `T`에서 `T?`로는 허용됩니다(확대)
- `T?`에서 `T`로는 허용되지 **않습니다**(명시적으로 처리해야 합니다)

```onion
val s: String = "hello"
val nullable: String? = s  // OK: String → String?

val maybeS: String? = "world"
// val nonNull: String = maybeS  // Compile error: String? → String
```

<!-- en: 9b752e24eb -->
## 안전 호출 연산자(`?.`)

안전 호출 연산자를 쓰면 널 허용 값의 메서드나 속성에 안전하게 접근할 수 있습니다. 대상이 `null`이면 예외를 던지지 않고 식 전체가 `null`을 반환합니다.

<!-- en: 71bac31eb8 -->
### 기본 사용법

```onion
val s: String? = null
val upper: Object? = s?.toUpperCase()  // Returns null, no exception!

val s2: String? = "hello"
val upper2: Object? = s2?.toUpperCase()  // Returns "HELLO"
```

<!-- en: 80bcb9f4c4 -->
### 인자가 있는 메서드 호출

```onion
val s: String? = "hello world"
val sub: Object? = s?.substring(0, 5)  // Returns "hello"

val nullS: String? = null
val nullSub: Object? = nullS?.substring(0, 5)  // Returns null
```

<!-- en: 6b8bf7b61a -->
### 널 비허용 타입의 안전 호출

`?.`는 널 비허용 타입에도 쓸 수 있습니다(`null`일 수 없으므로 쓸모는 적습니다).

```onion
val s: String = "hello"
val upper: Object? = s?.toUpperCase()  // Works, returns "HELLO"
```

<!-- en: 1923018995 -->
## 엘비스 연산자(`?:`)와 함께 쓰기

안전 호출 연산자는 엘비스 연산자와 함께 쓰면 기본값을 주기에 좋습니다.

```onion
val name: String? = null

// If name is null, use "unknown"
val displayName: String = name ?: "unknown"

// Chain safe call with Elvis
val s: String? = null
val upper: String = s?.toUpperCase() ?: "DEFAULT"  // Returns "DEFAULT"

val s2: String? = "hello"
val upper2: String = s2?.toUpperCase() ?: "DEFAULT"  // Returns "HELLO"
```

<!-- en: e455a1c483 -->
### 널 허용 기본 타입과 엘비스

엘비스 연산자는 널 허용 *기본* 타입에도 쓸 수 있습니다. 결과는 언박싱된 기본 타입 값이므로 널 비허용 `Int`, `Long`, `Double` 등에 바로 대입할 수 있습니다.

```onion
val n: Int? = null
val v: Int = n ?: -1        // -1

val m: Int? = 42
val w: Int = m ?: -1        // 42
```

기본 타입을 반환하는 메서드의 안전 호출과 자연스럽게 어울립니다. 호출은 박싱된 `Integer?`를 내고, 수신 객체가 `null`이면 `?:`가 기본 타입의 대체 값을 제공합니다.

```onion
val s: String? = null
val len: Int = s?.length() ?: -1    // -1 (s is null)

val s2: String? = "hello"
val len2: Int = s2?.length() ?: -1  // 5
```

<!-- en: a7cf810943 -->
### 다른 타입의 대체 값

값과 대체 값은 둘의 공통 타입으로 정해집니다.

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

val circles: Map[String, Circle] = [:]
val shape: Shape = circles["a"] ?: new Square(2)

val found: Option[Circle] = Option::none()
val other: Shape = found.getOrElse(new Square(2))
```

- `Option`, `Result`, `Outcome`, `Future`의 `orElse`, `orElseGet`, `recover`, `recoverWith`도 마찬가지입니다.
- 빈 리터럴은 값의 타입을 따릅니다. `Map[String, List[Int]]`에서 `m[key] ?: []`는 `List[Int]`입니다.
- 두 타입의 공통점이 `Object`뿐이면 오류입니다. `?:`는 E0001, 메서드는 E0005입니다.

<!-- en: 68d181a7ae -->
### 오른쪽에 제어 식을 쓰는 엘비스

`?:`의 오른쪽에는 `throw`나 `return` 같은 제어 흐름 식을 포함해 어떤 식이든 올 수 있습니다. 그래서 값이 없을 때 바로 실패하거나 일찍 빠져나가는 코드를 간결하게 쓸 수 있습니다.

```onion
def firstName(s: String?): String {
  // If s is null, throw instead of producing a value
  val name: String = s ?: throw new RuntimeException("nil")
  return name
}

def lenOrDefault(s: String?, default: Int): Int {
  // If s is null, return early from the method
  val v: String = s ?: return default
  return v.length()
}
```

반복문에서 `continue`는 없는 값을 건너뛰고 `break`는 반복문을 끝냅니다.

```onion
def total(prices: List[Int?]): Int {
  var sum = 0
  foreach p in prices {
    val price = p ?: continue
    sum += price
  }
  return sum
}
```

<!-- en: 52352b7af3 -->
## `if`로 null 검사하기

평범한 `if` 문으로 `null`을 검사할 수 있습니다.

```onion
val name: String? = getUserName()

if name != null {
  // Inside this block, we know name is not null
  println("Hello, " + name)
} else {
  println("Hello, guest")
}
```

<!-- en: b2942c4ee0 -->
### 부정 조건

`!(cond)`는 타입이 좁혀지는 분기를 바꿉니다. 일찍 빠져나가는 방식에 유용합니다.

```onion
def f(s: String?): String {
  if !(s != null) {
    return "nil"
  } else {
    return "n" + s.length()   // s narrowed to String here
  }
}

if !(o is String) { return "not a string" }
```

<!-- en: 6b01bf0b7b -->
### 널 허용 필드의 스마트 캐스트

null 검사는 지역 변수뿐 아니라 불변(`val`)인 널 허용 필드의 타입도 좁힙니다. `if field != null { ... }` 블록 안에서 타입이 `T?`인 `val` 필드는 `T`로 취급되므로 메서드를 바로 호출할 수 있습니다.

```onion
class Person {
  val name: String?
public:
  def this(name: String?) { this.name = name }
  def nameLength(): Int {
    if name != null {
      return name.length()   // name narrowed to String here
    } else {
      return -1
    }
  }
}

println(new Person("Alice").nameLength())  // 5
println(new Person(null).nameLength())     // -1
```

가변(`var`) 필드는 좁혀지지 **않습니다**. 검사와 사용 사이에 값이 바뀔 수 있기 때문입니다(시도하면 E0041). 먼저 지역 `val`에 담으세요. 지역 변수는 항상 좁혀집니다.

```onion
class Counter {
  var label: String?
public:
  def this(label: String?) { this.label = label }
  def show(): Int {
    val l = label            // snapshot into a local val
    if l != null {
      return l.length()      // l narrowed to String
    } else {
      return -1
    }
  }
}

println(new Counter("hi").show())   // 2
println(new Counter(null).show())   // -1
```

가변(`var`) **지역 변수**도 검사와 사용 사이에 다시 대입되지 않으면 좁혀집니다. 그래서 한 번만 대입하거나 다른 곳에서만 다시 대입하는 `var`는 필요한 곳에서 좁혀집니다.

```onion
def firstNonEmpty(lines: List[String]): String {
  var found: String? = null
  foreach line: String in lines {
    if found == null && line.length() > 0 {
      found = line
    }
  }
  if found != null {
    return found            // found (a var) narrowed to String here
  }
  return "(none)"
}
```

검사한 분기 안에서 좁혀진 타입은 변수가 다시 대입될 때까지 유지됩니다. 변수에 다시 대입할 수 있는 문(중첩된 `if`, 반복문)이 나오면 그 뒤로는 유지되지 않습니다.

```onion
var shortest: String? = null
foreach s: String in words {
  if shortest == null {
    shortest = s
  } else {
    if shortest.length() > s.length() { shortest = s }   // narrowed in the condition
    // shortest is String? again here: the `if` above may have reassigned it
  }
}
```

읽기 반복의 관용구 `while (line = next()) != null { ... }`에도 적용되어, 반복 본문의 시작에서 `line`이 좁혀집니다. 사용한 *뒤*의 재대입은 영향을 주지 않습니다. 다만 클로저가 캡처한 `var`는 클로저 안에서 계속 널을 허용합니다. 변수가 바뀐 뒤에 클로저가 실행될 수 있기 때문입니다.

<!-- en: 8944988a39 -->
### 다른 값 안에 있는 값 검사하기

바뀔 수 없는 값을 거쳐 도달하는 레코드의 구성 요소와 `val` 필드에도 검사가 유효합니다.

```onion
record Address(city: String?)
record User(name: String, address: Address?)

def label(u: User): String {
  if u.address()?.city() != null {
    return u.address().city().toUpperCase()   // neither is null here
  }
  return "unknown"
}

println(label(new User("Ann", new Address("Oslo"))))   // OSLO
println(label(new User("Bob", null)))                  // unknown
```

- `x?.a() != null`은 `x`도 null이 아님을 알려 줍니다.
- `is`도 똑같이 동작합니다. `if e.left() is Num` 뒤에서 `e.left()`는 `Num`입니다.
- 경로는 다시 대입되지 않는 지역 변수, `this`, 최상위 `val` 중 하나에서 시작합니다.
- 경로에 `var`나 직접 작성한 메서드가 있으면 거기서 끝납니다. 두 번째로 읽은 값이 다를 수 있기 때문입니다. 값을 `val`에 담고 그것을 검사하세요.

<!-- en: 4078164b5b -->
### null 검사로 타입이 좁혀지는 곳

null 검사는 `if`의 `then` 분기뿐 아니라 제어 흐름상 값이 null이 아님이 보장되는 모든 곳에서 타입을 좁힙니다. 다음은 모두 `x`를 좁힙니다.

```onion
if x != null && x.length() > 0 { ... }   // right operand of && (x is non-null there)
val ok = x == null || x.length() == 0    // right operand of || (x is non-null when the left is false)
while x != null { x.length() }           // while body (runs only when x != null)
for var i: Int = 0; x != null; i = i + 1 { x.length() }   // for body, same reason
v match { case s if s != null => s.length() ... }        // a case body, guarded by its `if`
```

`while`/`for`에서는 실행 흐름을 따라 좁혀지므로 포인터를 전진시키는 흔한 반복문도 동작합니다. 전진하기 *전*의 사용은 좁혀지고, 재대입한 지점부터는 해제됩니다.

```onion
var cur: Node? = head
while cur != null {
  visit(cur.value)   // cur narrowed to Node here
  cur = cur.next     // advance; narrowing cleared past this point
}
```

`if x == null || cond { return }`으로 막아 두면 그다음으로 이어지는 경로에서 `x`가 좁혀집니다. 따라서 일찍 반환하는 검사 뒤에서 `x`는 null이 아닙니다.

<!-- en: 80f3035ead -->
## 안전 호출의 반환 타입

안전 호출 식의 반환 타입은 항상 널을 허용합니다(`T?`). 대상이 `null`이면 `null`을 반환하기 때문입니다.

```onion
val s: String? = "hello"

// toUpperCase() returns String, but s?.toUpperCase() returns String?
val upper: Object? = s?.toUpperCase()
```

기본 타입을 반환하면 박싱됩니다(예: `Int`는 `Integer?`가 됩니다).

```onion
val s: String? = "hello"
val len: Object? = s?.length()  // Returns boxed Integer (5), not primitive int
```

<!-- en: b60765a699 -->
## 전체 예제

```onion
class Main {
public:
  static def main(args: String[]): void {
    // Nullable type declaration
    val maybeString: String? = null
    println("maybeString is null: " + (maybeString == null))

    val definiteString: String? = "hello"
    println("definiteString is null: " + (definiteString == null))

    // Safe call returns nullable result
    val upper: Object? = definiteString?.toUpperCase()
    if upper != null {
      println("Upper: " + upper)
    }

    // Safe call on null returns null
    val nullResult: Object? = maybeString?.toUpperCase()
    if nullResult == null {
      println("nullResult is null as expected")
    }

    // Safe call with arguments
    val sub: Object? = definiteString?.substring(0, 3)
    if sub != null {
      println("Substring: " + sub)
    }
  }
}
```

출력:
```
maybeString is null: true
definiteString is null: false
Upper: HELLO
nullResult is null as expected
Substring: hel
```

<!-- en: 91bed560e6 -->
## 모범 사례

1. **널 비허용 타입을 우선하기** - `null`이 의미 있는 값일 때만 `T?`를 쓰세요
2. **연쇄에는 `?.` 쓰기** - 중첩된 null 검사 대신 안전 호출을 이어 쓰세요
3. **`?:`로 기본값 주기** - 엘비스 연산자로 알맞은 기본값을 주세요
4. **일찍 검사하기** - 널 허용 입력은 함수의 경계에서 검증하세요

<!-- en: 8795fd3e66 -->
## 다른 언어와의 비교

| 기능 | Onion | Kotlin | Java |
|---------|-------|--------|------|
| 널 허용 타입 | `T?` | `T?` | `@Nullable T` |
| 안전 호출 | `?.` | `?.` | N/A |
| 안전 인덱싱 | `?[i]` | N/A | N/A |
| 엘비스 연산자 | `?:` | `?:` | N/A |
| null 아님 단언 | `!!` | `!!` | N/A |

<!-- en: c277914bf8 -->
## null 리터럴 검사(W0012)

널 비허용 타입에 `null` 리터럴을 대입하면 경고가 나옵니다.

```onion
val s: String = null     // W0012: declare as String? or avoid null
val ok: String? = null   // fine
```

이 경고는 선언, 대입, 인자, 반환에 적용됩니다. `--warn error`로 오류로 올리거나 `--Wno null-to-non-nullable`로 끌 수 있습니다.

Java API는 검사하지 않습니다. 컴파일러가 null 여부를 알 수 없기 때문입니다.

- Java 메서드가 반환한 값.
- Java 메서드에 넘기는 `null` 인자. `String::format("%s", null)`과 `Http::encodeUrl(null)`은 경고하지 않습니다.
- 단, 매개변수가 수신 객체 자신의 타입 인자일 때는 예외입니다. `List[String]`에 대한 `xs.add(null)`은 경고합니다. 거기에 `String`을 고른 것은 여러분이기 때문입니다. 그 타입 인자가 기본 타입이면 경고가 아니라 오류(E0000)입니다. `List[Int]`에 대한 `xs.add(null)`이나 `(Int) -> T`에 대한 `f(null)`이 그렇습니다. `Int`는 절대 null이 아닙니다. `null`을 담으려면 타입 인자를 `Int?`로 쓰세요(`List[Int?]`).

Onion으로 작성한 메서드는 따로 컴파일되었더라도 경고합니다(프로젝트의 `tests/`가 `src/`를 호출하거나, Onion 라이브러리 jar를 쓰는 경우).

<!-- en: db52893ae6 -->
### 오류가 아니라 경고인 이유

여기에 쓰인 값은 정적으로 `null`임이 분명하므로 나중에 역참조하면 반드시 `NullPointerException`이 발생합니다. 그러니 오류가 더 나아 보입니다. 그래도 경고인 것은, 같은 검사가 다루는 여러 곳에서 `null`이 *정당한* 값이기도 하기 때문입니다.

- `val anything: Object = null`. 평범한 JVM 코드입니다.
- 타입이 제약 없는 타입 변수 `T`인 필드나 지역 변수. 인스턴스가 없으면 쓸 수 있는 값이 `null`뿐입니다(이슈 #283 참고).

오류로 바꾸는 것도 시도했지만 채택하지 않았습니다. 12개 스위트에서 테스트 23개가 깨졌는데, 거의 모두 잠재적인 NPE가 아니라 위와 같은 정당한 사용이었습니다. 자신의 코드에 그런 경우가 없다면 `--warn error`로 Java 연동에는 영향을 주지 않고 자신의 빌드만 엄격하게 만들 수 있습니다.

가장 중요한 곳에서만 엄격하게 하려면 널 비허용 *선언*에 `null`을 쓰지 마세요(`val s: String = null`). 나중에 뜻밖의 NPE가 되는 것이 바로 이 형태입니다. `null`은 이를 받는다고 문서화된 API의 인자에만 쓰세요.

<!-- en: 9114c028bc -->
## 널 허용 타입의 `==`는 null에 안전한 값 비교입니다

피연산자가 정적으로 널을 허용하더라도 `==`는 **값 비교**입니다(`java.util.Objects.equals`와 같습니다). 둘 다 null이면 같고, 하나만 null이면 다르며, 그 밖에는 `equals`로 비교합니다. **먼저 null을 검사할 필요가 없습니다.**

```onion
def compute(): String? = null

class Test {
public:
  static def main(args: String[]): void {
    val a: String? = compute()
    if a == "expected" { println("match") } else { println("no match") }
  }
}
```

출력:
```
no match
```

타입에 `?`가 없을 때도 마찬가지입니다. `Map`은 없는 키에 `null`을 내며, Java 메서드도 그럴 수 있습니다.

```onion
val ages: Map[String, Int] = ["ann": 30]
println(ages["bob"] == 30)        // false
println(ages["bob"] != 30)        // true
```

값이 아니라 참조가 같은지 비교하려면 `===`를 쓰세요.

<!-- en: 8ead6d8f65 -->
## 안전 인덱싱(`?[]`)과 null 아님 단언(`!!`)

`xs?[i]`는 널 허용 수신 객체를 인덱싱합니다. `xs`가 null이면 null, 아니면 요소(널 허용으로 확대)입니다. 배열, `List`, 맵에 쓸 수 있고 `?.`와 이어 쓸 수 있습니다.

```onion
val xs: List[String]? = loadOrNull()
val first = xs?[0]
val rest = xs?[1..]       // a slice works the same way
val len = names?[0]?.length()
```

`expr!!`는 값이 null이 아니라고 단언합니다. 정적 타입에서 널 허용이 한 단계 벗겨지고, 값이 실제로 null이면 단언한 곳에서 `NullPointerException`이 발생합니다. `?.`, `?:`, null 검사를 우선하고, 타입 시스템보다 잘 알고 있을 때만 `!!`를 쓰세요.

```onion
val s: String? = definitelyThere()
println(s!!.length())
```

<!-- en: 79d0d76a16 -->
## 널을 고려하는 제네릭

타입 매개변수와 널 허용의 관계는 Kotlin과 같습니다.

<!-- en: 0c5f5f41e0 -->
### 제약 없는 `[T]`는 널 허용 타입도 포함합니다

상한 없이 선언한 타입 매개변수는 `String`과 `String?`를 모두 타입 인자로 받습니다.

```onion
class Box[T] {
  val item: T
public:
  def this(item: T) { this.item = item }
  def get(): T { return this.item }
}

val maybe: String? = null
val box = new Box[String?](maybe)   // OK: T := String?
val out: String? = box.get()
```

`T`가 널 허용 타입으로 인스턴스화될 수 있으므로 제네릭 본문 안에서는 타입이 `T`인 값을 바로 역참조할 수 없습니다(E0057).

```onion
def show(): String {
  return this.item.toString()       // E0057: item may be null
}
```

안전 호출, 엘비스 연산자, null 검사를 쓰세요. `T?`에 쓰는 것과 같은 도구입니다.

```onion
def safe(): String? { return this.item?.toString() }
def fallback(): String { return (this.item ?: "fb").toString() }
def checked(): String {
  val it = this.item
  if it != null { return it.toString() } else { return "<null>" }
}
```

<!-- en: a44d492030 -->
### `[T extends B]`는 T를 널 비허용으로 유지합니다

상한을 선언하면 매개변수가 널 비허용 타입으로 제한됩니다. 널 허용 타입 인자는 거부되고, 본문에서 `T`의 값을 자유롭게 역참조할 수 있습니다.

```onion
class Sorted[T extends Comparable] {
  val item: T
public:
  def this(item: T) { this.item = item }
  def show(): String { return this.item.toString() }  // OK
}

new Sorted[String]("ok")      // OK
new Sorted[String?](maybe)    // E0000: String? does not satisfy the bound
```

`[T extends Object]`도 마찬가지입니다. 제약 없는 `[T]`와 달리 널 허용 인자를 거부합니다.

<!-- en: 7c8dbbb534 -->
### `[T extends B?]`는 상한을 두면서 다시 널을 허용합니다

```onion
class Cache[T extends Comparable?] { ... }   // accepts String and String?
```

<!-- en: 9a1ed86a39 -->
### 추론

타입 인자 추론은 인자에 필요하면 널 허용 타입으로 정하고, 섞인 널 허용 여부를 합칩니다.

```onion
static def first[T](a: T, b: T): T { return a }

first(maybe, "solid")   // T := String?  (String? + String merge)
```

Java 클래스에서 온 타입 변수는 *플랫폼* 매개변수입니다. 널 허용 여부를 알 수 없으므로 널 허용 인자를 받으면서도 역참조할 수 있습니다(다른 곳에서 Java 값을 다루는 방식과 같습니다).

<!-- en: ca7fb99e77 -->
### null일 수 있는 값의 언박싱(W0015)

null을 `Int`로 언박싱하면 예외가 발생합니다. 그래서 그 값이나 그 값을 꺼낸 컬렉션을 Onion이 만든 경우가 아니면 경고합니다.

```onion
def f(n: Int): Int = n
val made = [1, 2]
val java = Arrays::asList(new Integer[2])   // holds two nulls

f(made[0])          // no warning
f(java[0])          // W0015: Java made the list
f(["a": 1]["b"])    // W0015: a lookup that finds nothing is null
```

기본값이나 검사로 해결하세요.

```onion
f(java[0] ?: 0)
val n = java[0]
if n != null { f(n) }
```

- 항상 경고: “여기에 없음”을 null로 답하는 조회(`map[k]`, `Map.get`, `Deque.poll()`).
- 요소 읽기(`xs[i]`, `List.get`, `Iterator.next`, `Map.Entry.getValue`)는 컬렉션에 따라 달라집니다. 타입 표기로는 바뀌지 않습니다. `val l: List[Int] = Arrays::asList(..)`는 여전히 Java가 만든 리스트입니다.
- `List[Int]`로 선언된 매개변수, 필드, 메서드 결과에서 요소를 바로 읽을 때는 신뢰합니다. Java 리스트는 넘기기 전에 검사하세요.
- 지역 변수는 검사로 해결됩니다. 필드나 최상위 `var`는 먼저 `val`에 읽어 두세요.
- `List[Int]`에 대한 `xs.add(null)`은 컴파일되지 않습니다. 그 리스트를 넘겨받은 Java 코드는 여전히 null을 넣을 수 있으며, `xs`에서 읽을 때 이에 대한 경고는 나오지 않습니다.

<!-- en: f39894bfc6 -->
### null을 반환할 수 있는 라이브러리 호출

“여기에 없음”을 null로 답하는 표준 라이브러리 호출의 타입은 널을 허용합니다. 그 결과를 검사하지 않고 쓰면 E0070입니다.

```onion
def agent(req: Server.Request): String = req.header("User-Agent") ?: "unknown"

def port(config: Object): Int = Json::getInt(config, "port") ?: 8080
```

| null이 되는 경우 | 호출 |
|---|---|
| 헤더, 옵션, 경로가 없을 때 | 서버 요청이나 응답의 `header(name)`, `Args`의 `option(name)`, `Config::get` |
| 키가 없거나 다른 타입이 들어 있을 때 | `Json::get`, `getString`, `getInt` 등의 조회 메서드, `asObject`, `asArray` |
| 텍스트를 해석할 수 없을 때 | `Json::parseOrNull`, `Yaml::parseOrNull`, `Toml::parseOrNull`, `Xml::parseOrNull` |
| 더 읽을 것이 없을 때 | `Net`의 `readLine()`, 채널의 `receive()`와 `receiveTimeout(n)` |
| 값이 없을 때 | `orNull()`, `minOrNull()`, `maxOrNull()`, `Json::value`의 `asString()`과 `raw()` |

`Json::parse`의 타입은 평범한 `Object`이지만, 문서 `null`을 해석하면 null이 됩니다.

<!-- en: d073f7005b -->
## 다음 단계

- [제어 흐름](control-flow.md) - if, while, for, match
- [함수](functions.md) - 함수 정의와 람다
- [변수와 타입](variables-and-types.md) - 타입 시스템 개요
