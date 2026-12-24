<!-- en: 04553006dd -->
# 타입 클래스

타입 클래스는 Onion에 *애드혹 다형성*을 제공합니다. 타입이 지원해야 하는 연산으로 제네릭을 제약하면 컴파일러가 호출마다 알맞은 구현을 넣어 줍니다. 선언은 Rust의 트레이트와 비슷하며 `trait`, `instance`, 컨텍스트 바운드 `[T: Trait]`를 씁니다.

<!-- en: 0115bf3540 -->
## 트레이트 선언하기

`trait`는 타입 매개변수에 대한 연산을 기술합니다.

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
```

인터페이스처럼 트레이트에도 기본 메서드를 둘 수 있습니다.

```onion
trait Greeter {
  def name(): String
  def greet(): String = "Hi " + name()
}
```

<!-- en: 9f695a7b96 -->
## 인스턴스 제공하기

`instance`는 구체적인 타입에 대해 트레이트를 구현합니다.

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def zero(): Integer = 0
  def plus(a: Integer, b: Integer): Integer = a + b
}
instance Numeric[Long] {
  def zero(): Long = 0L
  def plus(a: Long, b: Long): Long = a + b
}
```

인스턴스는 **`(trait, type)`마다 최대 하나**입니다(일관성). 기본 타입과 박싱된 타입은 같은 타입이므로 `Numeric[Int]`와 `Numeric[Integer]`는 하나의 인스턴스이며, 둘 다 선언하면 오류입니다. 이 규칙은 프로그램 전체에 적용됩니다. 다른 `module`이나 다른 파일에 `instance Numeric[Int]`를 또 써도 같은 오류입니다(E0097).

인스턴스는 그것이 필요한 코드의 모듈, 트레이트의 모듈, 타입의 모듈, 또는 `module` 줄이 없는 파일에 선언되어 있으면 찾을 수 있습니다.

<!-- en: 2584ee1414 -->
## 제약이 있는 제네릭

`[T: Numeric]`라고 쓰면 `T`에 `Numeric` 인스턴스가 있어야 합니다. 본문에서는 `Numeric[T]::method(...)`로 트레이트의 메서드를 호출합니다.

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def zero(): Integer = 0
  def plus(a: Integer, b: Integer): Integer = a + b
}
instance Numeric[Double] {
  def zero(): Double = 0.0
  def plus(a: Double, b: Double): Double = a + b
}

def sum[T: Numeric](xs: List[T]): T {
  var acc: T = Numeric[T]::zero()
  foreach x: T in xs { acc = Numeric[T]::plus(acc, x) }
  return acc
}

def main(args: String[]): void {
  println(sum([1, 2, 3, 4]))     // => 10
  println(sum([1.5, 2.5, 3.0]))  // => 7.0
}
```

컴파일러가 호출마다 추론된 `T`의 인스턴스를 찾아 대신 넘겨 주므로 직접 쓸 일이 없습니다. 인스턴스가 없는 타입으로 제약 함수를 호출하면 실행 중 실패가 아니라 컴파일 오류입니다.

컨텍스트 바운드는 `extends` 상한과 함께 쓸 수도, 여러 개 쓸 수도 있습니다: `[T extends Comparable[T]: Numeric]`, `[T: Numeric, U: Numeric]`.

<!-- en: c16344623f -->
## 구체적인 타입의 인스턴스에 직접 접근하기

제네릭 밖에서도 `Trait[ConcreteType]::method(...)`를 바로 쓸 수 있습니다.

```onion
trait Numeric[T] {
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def plus(a: Integer, b: Integer): Integer = a + b
}

def main(args: String[]): void {
  println(Numeric[Integer]::plus(3, 4))  // => 7
}
```

<!-- en: b35da45612 -->
## 제약 함수에서 제약 함수 호출하기

제약 함수는 같은 추상 타입 매개변수로 다른 제약 함수를 호출할 수 있으며, 인스턴스는 자동으로 전달됩니다.

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def zero(): Integer = 0
  def plus(a: Integer, b: Integer): Integer = a + b
}

def sum[T: Numeric](xs: List[T]): T {
  var acc: T = Numeric[T]::zero()
  foreach x: T in xs { acc = Numeric[T]::plus(acc, x) }
  return acc
}
def sumTwice[T: Numeric](xs: List[T]): T = Numeric[T]::plus(sum(xs), sum(xs))

def main(args: String[]): void {
  println(sumTwice([1, 2, 3]))  // => 12
}
```

<!-- en: 7fe042adf9 -->
## 내장 `Numeric`

Onion에는 `zero`, `one`, `plus`, `times`가 있는 트레이트 `onion.typeclass.Numeric[T]`가 하나 들어 있습니다. 임포트하면 아래 인스턴스를 `instance` 선언 없이 쓸 수 있습니다.

| 타입 | 인스턴스 | 비고 |
|---|---|---|
| `Int`, `Long` | 정확 | 오버플로가 나면 `ArithmeticException`이 발생 |
| `Double`, `Float` | 부동 소수점 | `Float`는 float 정밀도로 더함 |
| `BigInteger`, `BigDecimal` | 임의 정밀도 | `BigDecimal`은 반올림하지 않음 |

```onion
import { onion.typeclass.Numeric }

def total[T: Numeric](xs: List[T]): T {
  var acc = Numeric[T]::zero()
  foreach x in xs { acc = Numeric[T]::plus(acc, x) }
  return acc
}

def main(args: String[]): void {
  println(total([3, 4]))        // => 7, an Int
  println(total([1.5, 2.0]))    // => 3.5
}
```

- 다른 타입에는 네 메서드를 모두 갖춘 `instance Numeric[Short] { ... }`를 직접 작성하세요.
- 표에 있는 타입의 인스턴스를 또 선언하면(예: `instance Numeric[Int]`) E0097입니다.
- Java 코드는 `Numeric.forInt()`, `forLong()`, `forDouble()`, `forFloat()`, `forBigInteger()`, `forBigDecimal()`에서 인스턴스를 얻습니다.
- `Stats::sum`은 아직 이를 쓰지 않습니다(RFC #2760).

<!-- en: 1811f71962 -->
## 직접 만드는 트레이트

타입 클래스는 숫자에만 쓰는 것이 아닙니다. 필요한 트레이트를 무엇이든 정의하세요.

```onion
trait Eq[T] {
  def eq(a: T, b: T): Boolean
}
instance Eq[Integer] {
  def eq(a: Integer, b: Integer): Boolean = a == b
}

def allSame[T: Eq](xs: List[T]): Boolean {
  if xs.size() < 2 { return true }
  val head: T = xs.get(0)
  foreach x: T in xs {
    if !Eq[T]::eq(head, x) { return false }
  }
  return true
}

def main(args: String[]): void {
  println(allSame([7, 7, 7]))  // => true
  println(allSame([7, 8, 7]))  // => false
}
```

<!-- en: dfd359a4ec -->
## 현재의 제한

첫 버전은 흔한 경우에 집중합니다.

- 매개변수가 하나인 트레이트(`trait C[T]`).
- 함수와 메서드의 컨텍스트 바운드(`def f[T: C]`). 제네릭 *클래스*의 바운드(`class Box[T: C]`)는 구문으로 받아들이지만 아직 강제하지 않습니다.
- 트레이트의 메서드는 `Trait[T]::method(...)`로 명시적으로 호출합니다. `value.method(...)` 형태의 UFCS는 아직 쓸 수 없습니다.
- 인스턴스는 구체적인 타입용이며(`instance Numeric[Integer]`), 타입 매개변수를 가질 수 없습니다(`instance Numeric[List[T]]`).
- `Numeric`이 유일한 내장 트레이트입니다. 내장 `Eq`/`Ord`는 아직 없습니다.
- 내장 트레이트의 `Numeric[Int]::zero()`처럼 다른 패키지의 트레이트에 직접 접근하면 지금은 E0003입니다(#2962). 대신 제약 함수에서 호출하세요.
