<!-- en: ab924c8e2d -->
# Java 프로그래머를 위한 Onion

Onion은 Java와 같은 클래스 파일로 컴파일되고 Java 라이브러리를 직접 호출합니다. 이 페이지는 다르게 쓰는 것과 뜻밖일 수 있는 것을 정리합니다.

<!-- en: 8fb0c7f463 -->
## 같은 프로그램

```onion
record Order(customer: String, amount: Int)

def totals(orders: List[Order]): Map[String, Int] {
  val result: Map[String, Int] = [:]
  foreach o in orders {
    result[o.customer()] = result.getOrDefault(o.customer(), 0) + o.amount()
  }
  return result
}

val orders = [new Order("ann", 30), new Order("bob", 5), new Order("ann", 12)]
foreach (name, total) in totals(orders) { println("#{name}: #{total}") }
```
```text
ann: 42
bob: 5
```

`public static void main`도, 세미콜론도, 감싸는 클래스도 없습니다. `totals.on`으로 저장하고 `onion totals.on`으로 실행하세요.

<!-- en: 642f8f234e -->
## 표기

| Java | Onion |
|---|---|
| `final int n = 1;` / `int n = 1;` | `val n = 1` / `var n = 1` |
| `int`, `long`, `boolean` | `Int`, `Long`, `Boolean` |
| `List<String>` | `List[String]` |
| `String[] a = new String[3]` | `val a: String[] = new String[3]` |
| `int add(int a, int b) { return a + b; }` | `def add(a: Int, b: Int): Int = a + b` |
| `if (x > 0) { ... }` | `if x > 0 { ... }` |
| `for (var x : xs) { ... }` | `foreach x in xs { ... }` |
| `switch (v) { case 1 -> ...; default -> ... }` | `v match { case 1 => ... case _ => ... }` |
| `cond ? a : b` | `if cond { a } else { b }` |
| `(Dog) animal` | `animal as Dog` |
| `animal instanceof Dog` | `animal is Dog` |
| `Math.max(1, 2)`, `System.out` | `Math::max(1, 2)`, `System::out` |
| `String.class` | `String::class` |
| 함수로 쓰는 `String::trim` | `String::trim` |
| `"a" + x + "b"` | 같음, 또는 `"a#{x}b"` |
| `import java.util.*;` | `import { java.util.* }` |
| `catch (IOException e)` | `catch e: IOException` |
| `try (var in = open()) { ... }` | `try (val in = open()) { ... }` |
| `class A extends B implements C` | `class A extends B conforms C` |

<!-- en: 8b3cfff351 -->
## 클래스

```onion
interface Greeter {
  def greet(name: String): String
}

class Polite(title: String) conforms Greeter {
  val prefix: String = "Dear " + title
  var count: Int = 0
public:
  def greet(name: String): String {
    count += 1
    return "#{prefix} #{name} (#{count})"
  }
  static def formal(): Polite = new Polite("Dr.")
}

val g = Polite::formal()
println(g.greet("Ito"))
println(g.greet("Sato"))
```
```text
Dear Dr. Ito (1)
Dear Dr. Sato (2)
```

- **접근 범위는 멤버마다 붙이는 단어가 아니라 구역입니다.** `public:` 뒤는 모두 공개입니다. 첫 구역 앞의 멤버는 비공개입니다.
- **클래스 이름 뒤의 매개변수**가 생성자입니다. 생성자를 더 만들려면 `def this(...) { ... }`를 씁니다.
- **getter를 쓸 필요가 없습니다.** `class Point(val x: Int)`는 `x`를 공개 필드로 만듭니다. 단순한 데이터에는 `record`를 쓰세요.

<!-- en: 4ed66fb801 -->
## 뜻밖일 수 있는 것

| Java에서는 | Onion에서는 |
|---|---|
| `==`는 참조를 비교합니다 | `==`는 값을 비교하며 `null`이어도 안전합니다. `===`는 참조를 비교합니다 |
| 모든 참조가 `null`일 수 있습니다 | `String?`만 그럴 수 있습니다. 컴파일러가 먼저 확인하게 합니다 |
| 검사 예외는 선언해야 합니다 | 어떤 예외도 선언하거나 잡을 필요가 없습니다 |
| `[1, 2]`는 식이 아닙니다 | 변경할 수 있는 `List[Int]`입니다. `["a": 1]`은 `Map`입니다 |
| `list.get(0)`, `map.get("a")` | `list[0]`, `map["a"]` |
| `list.stream().map(f).toList()` | `list.map(f)` |
| `if`와 `switch`는 할 일을 고릅니다 | `if`, `match`, `try`는 값이기도 합니다 |
| 람다에는 `BiFunction` 같은 인터페이스가 필요합니다 | `(Int, Int) -> Int`도 타입입니다 |
| `? extends T` | 와일드카드가 없습니다. `List[Dog]`는 `List[Animal]`이 아닙니다 |

```onion
def lookup(id: Int): String? = if id == 1 { "ann" } else { null }

val name = lookup(2)
println(name ?: "nobody")            // a default
println(name?.length() ?: 0)         // a call only when it is there

val found = lookup(1)
if found != null { println(found.toUpperCase()) }   // found is a String in here

val words = ["pear", "fig", "apple"]
println(words.filter { w -> w.length > 3 }.map(String::toUpperCase).sorted())
```
```text
nobody
0
ANN
[APPLE, PEAR]
```

`name`을 null일 수 없는 값처럼 쓰면 컴파일 오류입니다:

```onion
def lookup(id: Int): String? = if id == 1 { "ann" } else { null }
val name: String = lookup(2)
```

<!-- en: e08cb1f124 -->
## Java 라이브러리 쓰기

라이브러리를 적고, 클래스를 임포트하고, 호출하면 됩니다. 래퍼를 만들 필요가 없습니다:

```onion
import {
  java.time.LocalDate
  java.util.concurrent.Executors
}

println(LocalDate::of(2026, 1, 31).plusMonths(1L))

val pool = Executors::newFixedThreadPool(2)
val answer = pool.submit(() -> 6 * 7)     // a lambda is a Callable where Java wants one
println(answer.get())
pool.shutdown()
```
```text
2026-02-28
42
```

Java 메서드가 돌려주는 값이 null일 수 있는지 Onion은 알지 못합니다. Java에서처럼 바로 쓸 수 있습니다. null일 수 있다는 것을 안다면 타입에 `?`를 붙이세요.

<!-- en: cf5ff95241 -->
## 도구

| 쓰던 것 | 여기서는 |
|---|---|
| `javac`, `java` | `onionc`, `onion` |
| Maven 또는 Gradle | `onion.toml`과 `onion build`, `onion test`, `onion package` |
| `mvn dependency:tree`, 잠금 플러그인 | 빌드가 기록하는 `onion.lock` |
| JUnit | `onion.test.FunSuite`. [테스트](testing.md) 참고 |
| IDE | [언어 서버](../tools/language-server.md) |
| 디버거 | JVM 디버거라면 무엇이든. [디버깅](debugging.md) 참고 |

<!-- en: 7b1485e12e -->
## 다음 단계

- [널 안전성](null-safety.md)과 [클래스와 객체](classes-and-objects.md)
- [Shape](shapes.md) - JSON, 로그, 설정을 레코드로 읽기
- [Java 상호 운용](java-interop.md)
