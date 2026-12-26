<!-- en: 91544410c9 -->
# 제어 흐름

Onion은 조건, 반복, 패턴 매칭을 위한 여러 제어 구조를 제공합니다.

<!-- en: f00e805083 -->
## 조건문

<!-- en: 4fad95e061 -->
### 표현식으로서의 제어 구조

제어 구조는 모두 표현식입니다. 블록의 값은 마지막 표현식의 값이고, `return`/`throw`/`break`/`continue`는 바닥 타입입니다(값을 만들지 않습니다). 반복문의 값은 `void`입니다.

```onion
val label: String = if age >= 18 { "Adult" } else { "Minor" }

val word: String = {
  val base = "a"
  base + "!"
}
```

<!-- en: 4f3f76b076 -->
### if-else

기본적인 조건 실행입니다.

```onion
val age: Int = 18

if age >= 18 {
  println("Adult")
} else {
  println("Minor")
}
```

<!-- en: 6ebcea8014 -->
### if-else if-else

여러 조건을 검사합니다.

```onion
val score: Int = 85

if score >= 90 {
  println("Grade: A")
} else if score >= 80 {
  println("Grade: B")
} else if score >= 70 {
  println("Grade: C")
} else if score >= 60 {
  println("Grade: D")
} else {
  println("Grade: F")
}
```

<!-- en: f8ea4708df -->
### 조건 안의 대입

한 표현식 안에서 대입과 검사를 함께 할 수 있습니다.

```onion
import {
  java.io.BufferedReader;
  java.io.InputStreamReader;
}

val reader: BufferedReader = new BufferedReader(
  new InputStreamReader(System::in)
)

var line: String? = null
while (line = reader.readLine()) != null {
  println("Read: " + line)
}
```

<!-- en: 98a40227ba -->
## 반복문

<!-- en: 5247c5dcb1 -->
### while 반복문

조건이 참인 동안 실행합니다.

```onion
var count: Int = 0
while count < 5 {
  println("Count: " + count)
  count = count + 1
}
```

출력:
```
Count: 0
Count: 1
Count: 2
Count: 3
Count: 4
```

<!-- en: 72fb5a5fe9 -->
### for 반복문

전통적인 C 스타일의 for 반복문입니다.

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println(i)
}
```

문법: `for init; condition; update { body }`

<!-- en: d4e41addba -->
### do-while 반복문

본문을 적어도 한 번 실행하고 나서 조건을 검사합니다. `continue`는 조건 검사로 건너뛰고, `break`는 반복문을 빠져나갑니다.

```onion
var i = 0
do {
  i = i + 1
} while i < 3
```

<!-- en: aa9b70dd48 -->
### foreach 반복문

리스트, 배열, 문자열의 문자, 그리고 `iterator()`가 있는 모든 것을 차례로 처리합니다.

```onion
val fruits = ["apple", "banana", "cherry"]

foreach fruit: String in fruits {
  println("Fruit: " + fruit)
}
```

컬렉션과 함께 쓰는 예입니다.

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"

foreach item: Object in list {
  println((item as String))
}
```

범위는 배열을 만들지 않고 반복합니다. `a..b`는 끝을 포함하고 `a..<b`는 포함하지 않습니다. 맵은 키와 값의 쌍으로 분해됩니다.

```onion
foreach i: Int in 0..<5 { println("" + i) }     // 0 1 2 3 4

val ages = ["alice": 30, "bob": 25]
foreach (name, age) in ages {
  println(name + " is " + age)
}
```

날짜, `Long`, 문자에도 범위가 있으며, `in`은 값이 범위 안에 있는지 묻습니다.

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 2026-01-31, 2026-02-01
foreach c in 'a'..'e' { print(c) }                       // abcde
println(0.5 in 0.0..<1.0)                                // true
```

다른 요소도 레코드, 맵 엔트리, 리스트, 배열이면 분해할 수 있습니다.

```onion
record Point(x: Int, y: Int, z: Int)
foreach (x, y, z) in [new Point(1, 2, 3)] { println(x + y + z) }   // 6
foreach (key, value) in ["a=1", "b=2"].map { s -> s.split("=") } { println(key) }
```

<!-- en: 7de67cf867 -->
## 패턴 매칭

<!-- en: 788164a69b -->
### match

switch와 비슷한 패턴 매칭으로, case 하나에 값을 여러 개 쓸 수 있습니다.

```onion
val day: Int = 3

day match {
  case 1 =>
    println("Monday")
  case 2 =>
    println("Tuesday")
  case 3 =>
    println("Wednesday")
  case 4 =>
    println("Thursday")
  case 5 =>
    println("Friday")
  case 6 | 7 =>
    println("Weekend")
  case _ =>
    println("Invalid day")
}
```

`match`는 값을 만들 수도 있습니다.

```onion
val grade: String = score match {
  case 90..100 =>
    "A"
  case 80..<90 =>
    "B"
  case _ =>
    "F"
}
```

<!-- en: 3c7bb213c3 -->
### 범위

`case 90..100 =>`는 양 끝을 포함해 그 사이의 모든 값과 일치합니다. `80..<90`은 끝을 제외합니다.

```onion
def kind(c: Char): String = c match {
  case 'a'..'z' | 'A'..'Z' => "letter"
  case '0'..'9' => "digit"
  case _ => "other"
}

def level(load: Double): String = load match {
  case 0.0..<0.5 => "low"
  case 0.5..<0.9 => "busy"
  case _ => "full"
}
```

- 경계는 `<=`와 `<`처럼 비교하므로 `String`이나 `LocalDate`도 쓸 수 있습니다: `case start..end =>`.
- `null`은 어떤 범위에도 속하지 않습니다.
- 범위는 어떤 타입도 완전히 덮지 못하므로, 값으로 쓰는 `match`에는 여전히 `case _ =>`가 필요합니다.

<!-- en: 9b7f23766e -->
### null일 수 있는 값

`case null =>`은 `T?`의 null을 받습니다. 나머지 case는 `T`일 때처럼 남은 경우를 모두 다뤄야 합니다.

```onion
def label(n: Int?): String = n match {
  case null => "none"
  case 0 => "zero"
  case k => "#{k + 1}"      // k is an Int here, not an Int?
}

def show(p: Pair[Int, String]?): String = p match {
  case null => "none"
  case Pair(id, name) => "#{id}: #{name.trim()}"
}
```

`case null =>`도 `case _ =>`도 없으면 `T?`에 대한 `match`는 E0070입니다.

<!-- en: 2ed8f76c66 -->
### case 하나에 여러 값

여러 값을 하나의 case로 묶습니다.

```onion
val num: Int = (Math::random() * 10) as Int

num match {
  case 0 | 1 | 2 | 3 =>
    println("Low")
  case 4 | 5 | 6 =>
    println("Medium")
  case 7 | 8 | 9 =>
    println("High")
  case _ =>
    println("Other")
}
```

<!-- en: 0189587d1d -->
### 표현식과 함께 쓰는 match

```onion
val score: Int = 85
var grade: String? = null

score match {
  case 90..100 =>
    grade = "A"
  case 80..<90 =>
    grade = "B"
  case 70..<80 =>
    grade = "C"
  case _ =>
    grade = "F"
}

println("Grade: " + grade)
```

<!-- en: d85e2e5ab3 -->
### 타입 패턴, 구조 분해, 가드

`match`는 타입과 레코드의 구조로도 매칭합니다. 타입 패턴은 해당 분기 안에서 좁혀진 타입을 갖는 새 이름을 만듭니다.

```onion
o match {
  case s: String => println("string of length " + s.length())
  case i: Integer => println("int " + i)
  case _ => println("something else")
}
```

레코드는 위치 순서대로 분해됩니다(`_`는 구성 요소를 무시합니다). `if`로 어떤 패턴에든 가드를 붙일 수 있습니다.

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape

val shape: Shape = new Circle(12)
shape match {
  case Circle(r) if r > 10 => println("big circle")
  case Circle(r) => println("circle " + r)
  case Rect(w, _) => println("rect of width " + w)
}
```

패턴은 타입 패턴을 포함해 중첩할 수 있습니다. 그래서 구성 요소를 그 자리에서 좁히고, 좁혀진 타입으로 사용할 수 있습니다.

```onion
sealed interface E {}
record Num(v: Int) conforms E
record Add(l: E, r: E) conforms E
record Wrap(x: Object)

e match {
  case Add(l, n: Num) => println("added " + n.v())  // n is a Num here
  case Add(l, r) => println("added something else")
  case n: Num => println("just " + n.v())
}

// Works for a component whose declared type is not a record, which a
// nested constructor pattern cannot express:
w match {
  case Wrap(s: String) => println(s.toUpperCase())
  case Wrap(o) => println("not a string")
}
```

구성 요소 자리에는 `==`로 비교할 값도 쓸 수 있습니다. 리터럴, `null`, `Color::RED`, 또는 `limit + 1` 같은 표현식입니다.

```onion
sealed interface Expr {}
record Lit(n: Int) conforms Expr
record Bin(op: String, l: Expr, r: Expr) conforms Expr

def eval(e: Expr): Int = e match {
  case Lit(n) => n
  case Bin("+", l, r) => eval(l) + eval(r)
  case Bin("*", l, r) => eval(l) * eval(r)
  case Bin(op, _, _) => throw new Exception("unknown operator: " + op)
}
```

- 이런 case는 레코드 전체를 덮지 않습니다. 마지막 `case`가 없으면 이 `match`는 E0042입니다.
- 여러 case가 함께 레코드를 덮을 수 있습니다. `F(true, _)`, `F(false, true)`, `F(false, false)`가 있으면 `case _`가 필요 없습니다.
- 이름만 쓰면 항상 변수로 묶이므로, 상수는 한정된 이름으로 쓰세요: `Color::RED`.

매칭할 값의 타입이 `sealed` 인터페이스이면 컴파일러가 모든 경우를 다루었는지 검사하고(E0042) 빠진 하위 타입을 알려 줍니다. 모든 경우를 다루었다면 `case _`는 필요 없습니다.

<!-- en: 472410891e -->
### 중첩된 Java 타입 매칭

타입 패턴에서는 Java 소스처럼 점을 써서 중첩된 Java 클래스를 가리킬 수 있습니다: `Result.Ok`, `onion.Result.Ok`, `Map.Entry`. 표준 라이브러리의 합 타입도 이렇게 경우별로 매칭합니다. `onion.Result`(`Ok`/`Err`), `onion.Outcome`(`Ok`/`Bad`), `onion.Option`(`Some`/`None`)이 그렇습니다.

```onion
def describe(r: Result[Int, String]): String = r match {
  case o: Result.Ok => "ok " + (o.value() + 1)    // o: Result.Ok[Int, String]
  case e: Result.Err => "failed: " + e.error()
}
```

묶인 변수는 Onion의 `enum`과 마찬가지로 매칭 대상의 타입 인자를 되찾습니다. 그래서 `o.value()`는 `Int`, `e.error()`는 `String`입니다. 세 인터페이스는 모두 `sealed` Java 인터페이스이며, 완전성 검사는 Java 클래스의 `permits` 목록도 읽습니다. 위에서 `Result.Err`를 빼면 E0042가 되고, 두 경우가 모두 있으면 `case _`는 필요 없습니다. 여러분의 jar에 있는 sealed 계층도 마찬가지입니다.

중첩 클래스는 점이 있는 이름으로 임포트할 수도 있습니다. 별칭을 붙여도 되고 안 붙여도 되며, 그 뒤에는 짧은 이름으로 씁니다.

```onion
import {
  onion.Result.Ok
  onion.Result.Err as Failed
}
```

점이 있는 이름은 Java와 같은 방식으로 읽습니다. 최상위 클래스를 가리키는 가장 긴 앞부분을 고르고, 나머지는 그 안의 멤버 클래스로 봅니다. 그래서 `a.b.C.D`는 먼저 클래스 `a.b.C` 안의 `D`이고, 그다음이 클래스 `a.b` 안의 `C.D`입니다. 알 수 없는 멤버(`Result.Okk`)는 E0003이며, 바깥 클래스의 멤버 중에서 후보를 제안합니다(`did you mean: Result.Ok`).

컴파일된 라이브러리의 것을 포함해 어떤 레코드든 점이 있는 이름으로 분해할 수 있습니다: `case Result.Ok(v) => v`.

<!-- en: 93dbef94cc -->
### 정규식 패턴

정규식 리터럴은 그 자체로 패턴입니다. `case re"..." (g1, g2)`는 `String`을 **전체가 일치해야 하는** 정규식과 비교하고, 캡처 그룹을 `String` 지역 변수로 묶습니다. 가드에서 그 그룹을 쓸 수 있습니다.

```onion
request match {
  case re"GET (\S+) HTTP/(\S+)" (path, ver) => handleGet(path, ver)
  case re"POST (\S+)" (path) => handlePost(path)
  case re"(\d+)-(\d+)" (lo, hi) if Integer::parseInt(lo) < 20 => low(lo, hi)
  case re"PING" => pong()   // exact-match test
  case _ => bad()
}
```

패턴이 리터럴이므로 컴파일 시점에 검사합니다. 잘못된 정규식은 E0059, 캡처 그룹과 변수의 개수가 다르면 E0060입니다. 본문은 원시 문자열이라 `\d`를 이중으로 이스케이프할 필요가 없습니다.

<!-- en: 2a48c18871 -->
## do 표기법(모나드 합성)

do 표기법은 `Option`, `Result`, `Future` 같은 모나드 타입의 연산을 깔끔하게 이어 줍니다. `flatMap`/`map` 호출로 바뀝니다.

<!-- en: 64e9a022f0 -->
### 기본 문법

```onion
do[MonadType] {
  x <- expr1   // Bind: extract value from monad
  y <- expr2   // Chain multiple bindings
  yield result   // Return: wrap result in monad
}
```

<!-- en: ee371df477 -->
### Option과 함께

실패할 수 있는 연산을 잇습니다.

```onion
def findUser(id: Int): Option[User] { /* ... */ }
def getEmail(user: User): Option[String] { /* ... */ }

val email: Option[String] = do[Option] {
  user <- findUser(42)
  email <- getEmail(user)
  yield email
}

// Equivalent to:
// findUser(42).flatMap((user) -> getEmail(user).map((email) -> email))
```

<!-- en: 4a4c792ba2 -->
### Result와 함께

오류를 깔끔하게 처리합니다.

```onion
def parseNumber(s: String): Result[Int, String] { /* ... */ }
def divide(a: Int, b: Int): Result[Int, String] { /* ... */ }

val result: Result[Int, String] = do[Result] {
  x <- parseNumber("10")
  y <- parseNumber("2")
  z <- divide(x, y)
  yield z
}
```

<!-- en: 247211eded -->
### Future와 함께

비동기 연산을 합성합니다.

```onion
def fetchUser(id: Int): Future[User] { /* ... */ }
def fetchPosts(user: User): Future[List[String]] { /* ... */ }

val posts: Future[List[String]] = do[Future] {
  user <- fetchUser(42)
  posts <- fetchPosts(user)
  yield posts
}
```

<!-- en: d55f381280 -->
### List와 함께(리스트 컴프리헨션)

`do[List]`는 바인딩의 모든 조합을 차례로 처리합니다. 즉 리스트 컴프리헨션입니다.

```onion
val pairs = do[List] {
  x <- [1, 2]
  y <- ["a", "b"]
  yield x + y
}
// [1a, 1b, 2a, 2b]
```

<!-- en: f6d7b5825a -->
### 중간 값과 부수 효과

do 블록에는 `x <- expr` 바인딩과 마지막 `yield`만 들어갑니다. `val`/`var`도, 단독 문장도 쓸 수 없습니다.

- 중간 값에 이름을 붙이려면 바인딩하세요: `doubled <- Option::some(x * 2)`.
- `do[Result]`에서 `y <- Result::ok(e)`(또는 `Result::successful(e)`)는 `val y = e`와 같습니다. 이때 블록의 오류 타입은 다른 바인딩에서 정해집니다. 이것은 `onion.Result`에만 해당하며, 여러분이 만든 `Result`라는 이름의 클래스에는 적용되지 않습니다.
- 부수 효과를 실행하려면 `yield` 블록에서 결과 앞에 두세요.

```onion
def parseNumber(s: String): Option[Int] = Option::some(JInteger::parseInt(s))
def validateRange(n: Int): Option[Int] = if n < 100 { Option::some(n) } else { Option::none() }

val result: Option[Int] = do[Option] {
  x <- parseNumber("21")
  doubled <- Option::some(x * 2)   // an intermediate value
  y <- validateRange(doubled)
  yield {
    println("Valid: " + y)         // a side effect
    y
  }
}
println(result.get())
```

출력:
```
Valid: 42
42
```

<!-- en: a22c073db5 -->
### 오류 시 단락

어느 단계든 실패하면 do 블록 전체가 바로 끝납니다.

```onion
val result: Option[Int] = do[Option] {
  x <- Option::some(10)    // Success
  y <- Option::none()      // Fails here - short circuits
  z <- Option::some(30)    // Never executed
  yield x + y + z
}
// result is Option::none()
```

<!-- en: 589f10c26d -->
## break와 continue

<!-- en: 27e7f3b3b4 -->
### break 문

반복문을 일찍 빠져나갑니다.

```onion
var i: Int = 0
while true {
  if i >= 5 {
    break
  }
  println(i)
  i = i + 1
}
```

<!-- en: 80fb453194 -->
### continue 문

다음 반복으로 건너뜁니다.

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  if i % 2 == 0 {
    continue  // Skip even numbers
  }
  println(i)  // Print odd numbers only
}
```

출력: `1 3 5 7 9`

<!-- en: 1837eea4d8 -->
### 레이블이 있는 break와 continue

반복문에는 레이블을 붙일 수 있습니다: `name: while ...`, `name: for ...`, `name: foreach ...`, `name: do { ... } while ...`. `break name` / `continue name`(레이블은 `break`/`continue`와 같은 줄에 있어야 합니다)은 가장 안쪽 반복문이 아니라 그 레이블의 반복문에 적용됩니다. 중첩된 반복문 안에서 바깥 반복문을 빠져나가거나 계속하는 방법은 이것뿐입니다. 바깥 반복문 어디에도 없는 레이블을 쓰면 `[E0058]`입니다.

`break name`은 레이블이 있는 반복문을 완전히 빠져나갑니다.

```onion
outer: for var i: Int = 0; i < 3; i = i + 1 {
  for var j: Int = 0; j < 3; j = j + 1 {
    if i == 1 && j == 1 {
      break outer
    }
    println(i + "," + j)
  }
}
```

출력:
```
0,0
0,1
0,2
1,0
```

`continue name`은 두 반복문 본문의 나머지를 건너뛰고 레이블이 있는 반복문의 다음 반복으로 바로 갑니다.

```onion
outer: for var i: Int = 0; i < 3; i = i + 1 {
  for var j: Int = 0; j < 3; j = j + 1 {
    if j == 1 {
      continue outer
    }
    println(i + "," + j)
  }
}
```

출력:
```
0,0
1,0
2,0
```

레이블이 있는 `break`/`continue`는 그 반복문과의 사이에 있는 `synchronized` 블록과 `try`(try-with-resources 포함)도 올바르게 빠져나갑니다. 정상적으로 벗어난 것과 똑같이 모니터가 해제되고 리소스가 닫힙니다.

<!-- en: f1798268cb -->
## 예외 처리

<!-- en: db5b2636c7 -->
### try-catch

try-catch 블록으로 예외를 처리합니다.

```onion
import { java.lang.NumberFormatException; }

val input: String = "not a number"

try {
  val number: Int = JInteger::parseInt(input)
  println("Parsed: " + number)
} catch e: NumberFormatException {
  println("Invalid number: " + e.getMessage())
}
```

<!-- en: 26deef558d -->
### 여러 catch 블록

```onion
import {
  java.io.FileReader;
  java.io.FileNotFoundException;
  java.io.IOException;
}

try {
  val reader: FileReader = new FileReader("file.txt")
  // Use reader...
} catch e: FileNotFoundException {
  println("File not found: " + e.getMessage())
} catch e: IOException {
  println("IO error: " + e.getMessage())
}
```

<!-- en: 60df600088 -->
### 여러 예외를 한 번에 잡기

여러 예외 타입을 하나의 처리 블록으로 다룹니다.

```onion
try {
  risky()
} catch e: IllegalArgumentException | IllegalStateException {
  println("bad state or argument: " + e.getMessage())
} catch e: Exception {
  println("anything else")
}
```

<!-- en: 82485388b8 -->
### try-with-resources

`try` 뒤의 괄호 안에서 선언한 리소스는 블록을 벗어날 때 자동으로 닫힙니다. 정상 종료든 예외든 같습니다. 리소스가 여러 개면 선언의 역순으로 닫히며, `catch`/`finally`도 평소처럼 함께 쓸 수 있습니다.

```onion
import { java.io.* }

try (val reader = new BufferedReader(new FileReader("file.txt"))) {
  println(reader.readLine())
} catch e: IOException {
  println("IO error: " + e.getMessage())
}

try (val a = openA(); val b = openB()) {
  // b closes first, then a
}
```

리소스의 타입에는 `close(): void` 메서드가 있어야 합니다(Java의 `AutoCloseable` / `Closeable`은 그대로 쓸 수 있습니다).

<!-- en: d81e833c93 -->
### 예외 정보 얻기

```onion
try {
  val result: Int = 10 / 0
} catch e: ArithmeticException {
  println("Error: " + e.getMessage())
  println("Type: " + e.getClass().getName())
}
```

<!-- en: aae7097a88 -->
## 제어 흐름의 모범 사례

<!-- en: 9d3767a844 -->
### 일찍 반환하기

일찍 반환해서 중첩을 줄입니다.

```onion
def processData(data: String): Int {
  if data == null {
    return 0
  }

  if data.length() == 0 {
    return 0
  }

  // Process data...
  return data.length()
}
```

<!-- en: 26721a7557 -->
### 가드 절

전제 조건을 먼저 검사합니다.

```onion
def divide(a: Int, b: Int): Int {
  if b == 0 {
    println("Error: Division by zero")
    return 0
  }

  return a / b
}
```

<!-- en: ebc8d9eadc -->
### 깊은 중첩 피하기

깊게 중첩된 조건보다 평평한 코드를 쓰세요.

```onion
// Bad: Deep nesting
if condition1 {
  if condition2 {
    if condition3 {
      // Code here
    }
  }
}

// Good: Early returns or guard clauses
if !condition1 { return }
if !condition2 { return }
if !condition3 { return }
// Code here
```

<!-- en: cd577e93da -->
## 다음 단계

- [함수](functions.md) - 함수 정의와 람다
- [클래스와 객체](classes-and-objects.md) - Onion의 객체 지향 프로그래밍
- [예제](../examples/basic.md) - 제어 흐름의 실제 사용 보기
