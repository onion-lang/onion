<!-- en: d8db6f0429 -->
# Kotlin 프로그래머를 위한 Onion

널 안전성, `val`과 `var`, 후행 람다, 확장, 봉인된 타입은 알고 있는 그대로 동작합니다. 이 페이지는 다르게 쓰는 것과 없는 것을 정리합니다.

<!-- en: 0cfbef362d -->
## 같은 프로그램

```onion
sealed interface Event {}
record Joined(name: String) conforms Event
record Left(name: String, reason: String?) conforms Event

def describe(e: Event): String = e match {
  case Joined(name) => "#{name} joined"
  case l: Left => "#{l.name()} left: #{l.reason() ?: "no reason"}"
}

val events: List[Event] = [new Joined("ann"), new Left("bob", null)]
foreach e in events { println(describe(e)) }
```
```text
ann joined
bob left: no reason
```

<!-- en: 7d46ae9b62 -->
## 표기

| Kotlin | Onion |
|---|---|
| `fun add(a: Int, b: Int) = a + b` | `def add(a: Int, b: Int): Int = a + b` |
| `fun f() { ... }` | `def f(): void { ... }` |
| `List<String>`, `Box<Int>(1)` | `List[String]`, `new Box[Int](1)` |
| `Point(1, 2)` | `new Point(1, 2)` |
| `data class Point(val x: Int, val y: Int)` | `record Point(x: Int, y: Int)` |
| 데이터 클래스의 `p.x` | `p.x()` |
| `p.copy(y = 9)` | 같음 |
| `when (v) { 1 -> a; else -> b }` | `v match { case 1 => a case _ => b }` |
| `when (v) { in 1..9 -> a }` | `v match { case 1..9 => a }` |
| `when (e) { is Joined -> ... }` | `e match { case j: Joined => ... }` |
| `x as Dog`, `x is Dog` | 같음. `x as Dog`는 해당 타입이 아니면 예외를 던집니다 |
| `"$name ${a + b}"` | `"#{name} #{a + b}"` |
| `for (x in xs)`, `for ((k, v) in map)` | `foreach x in xs`, `foreach (k, v) in map` |
| `0..9`, `0 until 10` | `0..9`, `0..<10` |
| `listOf(1, 2)`, `mapOf("a" to 1)` | `[1, 2]`, `["a": 1]`. 둘 다 변경할 수 있습니다 |
| `xs.map { it * 2 }` | `xs.map { x -> x * 2 }` |
| `xs.asSequence().map { f(it) }`, `generateSequence(1) { it * 2 }` | `xs.lazy.map { x -> f(x) }`, `Lazy::iterate(1) { n -> n * 2 }` |
| `pairs.map { (a, b) -> a + b }` | 같습니다. 맵에서는 괄호 없이 `m.map { k, v -> ... }`라고 씁니다 |
| `val (a, b) = pair` | 같음. 레코드, 리스트, 맵 항목에 쓸 수 있습니다 |
| `a?.b()`, `a ?: b`, `a!!` | 같음 |
| `class A : B(), C` | `class A extends B conforms C` |
| `companion object { fun of() ... }` | 클래스 안의 `static def of() ...` |
| `object Registry { ... }` | `static` 멤버가 있는 클래스, 또는 최상위 함수 |
| 값으로 쓰는 `throw`, `try`, `if` | 같음 |
| `x.let { f(it) }` | `x \|> f` |
| `import a.b.C as D` | `import { a.b.C as D }` |

<!-- en: bc9097011f -->
## 확장

한 타입의 확장은 한 블록에 모아 씁니다:

```onion
extension String {
  def shout(): String = this.toUpperCase() + "!"
}

extension[T] List[T] {
  def second(): T = this[1]
}

println("hello".shout())
println(["a", "b", "c"].second())
```
```text
HELLO!
b
```

<!-- en: faea57f7dd -->
## 클래스

```onion
class Account(val owner: String) {
  var balance: Int = 0
public:
  def deposit(amount: Int): void {
    if amount <= 0 { throw new IllegalArgumentException("amount must be positive") }
    balance += amount
  }
  def total(): Int = balance
}

val a = new Account("ann")
a.deposit(30)
println("#{a.owner}: #{a.total()}")
```
```text
ann: 30
```

- **`public:` 전까지 멤버는 비공개입니다.** Kotlin에서는 따로 적지 않으면 공개입니다.
- **클래스는 열려 있습니다.** 닫으려면 `final class`라고 씁니다.
- **사용자 정의 `get()`이 있는 프로퍼티는 없습니다.** 메서드를 쓰세요. 인수가 없는 호출은 괄호를 생략할 수 있습니다.

<!-- en: 7630778d42 -->
## 없는 것

| Kotlin | 대신 쓰는 것 |
|---|---|
| 값으로 쓰는 함수 이름, `::describe` | `describe`. 클래스의 메서드는 `String::trim` |
| 코루틴, `suspend` | `Future`, `Concurrent::pool`, 또는 Java의 executor |
| `it` | 매개변수에 이름을 붙입니다 |
| `out T`, `in T` | 제네릭은 불변입니다. `List[Dog]`는 `List[Animal]`이 아닙니다 |
| `by lazy`, 위임 | 처음 쓸 때 채우는 필드 |
| `inline`, `reified` | `db.queryAs(User::class, ...)`처럼 `Class[T]`를 넘깁니다 |
| 멀티플랫폼 | JVM 전용 |

<!-- en: 2ccec64056 -->
## Kotlin에 없는 것

- **Shape**는 JSON, 로그, 설정을 레코드로 읽고, 맞지 않은 이유를 하나도 빠짐없이 남깁니다. [Shape](shapes.md)를 참고하세요.
- **타입이 있는 `main`**은 스크립트에 옵션과 `--help`를 만들어 줍니다:

```onion
def main(name: String, times: Int = 1, loud: Boolean = false): void {
  val text = if loud { "HELLO " + name } else { "hello " + name }
  foreach i in 1..times { println(text) }
}
```

```console
$ onion hello.on ann --times 2
hello ann
hello ann
```

- **명령 하나로 모두 해결합니다:** `onion test`, `onion add`, `onion package`. Gradle 파일은 없습니다.

<!-- en: ea0f8e4519 -->
## 다음 단계

- [널 안전성](null-safety.md) - Kotlin과 규칙이 다른 부분
- [테스트](testing.md)와 [디버깅](debugging.md)
- [Java 상호 운용](java-interop.md)
