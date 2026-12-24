<!-- en: a17f550543 -->
# 함수형 프로그래밍 예제

Onion의 함수형 프로그래밍 기능을 보여 주는 예제입니다.

<!-- en: 4fd4a40c58 -->
## 람다 표현식

기본적인 람다 문법입니다.

```onion
// Simple lambda
val double: (Int) -> Int = (x: Int) -> { return x * 2; }
println(double(5))  // 10

// Lambda with multiple parameters
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
println(add(3, 7))  // 10

// Lambda with no parameters
val greet: () -> String = () -> { println("Hello!"); return "done"; }
greet()
```

<!-- en: 791fad0582 -->
## 클로저

변수를 캡처하는 람다입니다.

**파일: `LineFilter.on`**
```onion
var i: Int = 0
val filter: (String) -> String = (line: String) -> {
  i = i + 1
  return line + " (" + i + ")"
}

foreach line in "First\nSecond\nThird".split("\n") {
  println(filter(line))
}
```

**출력:**
```
First (1)
Second (2)
Third (3)
```

**주제:**
- 변수 `i`를 캡처하는 클로저
- 바꾼 문자열을 반환하는 람다
- 클로저 안에서 세기

<!-- en: 21180ee0c0 -->
## 카운터 팩터리

서로 독립된 카운터를 여러 개 만듭니다.

```onion
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1
    return count;
  };
}

val counter1: () -> Int = makeCounter()
val counter2: () -> Int = makeCounter()

println(counter1())  // 1
println(counter1())  // 2
println(counter2())  // 1
println(counter1())  // 3
println(counter2())  // 2
```

카운터마다 자신의 `count` 변수를 유지합니다.

<!-- en: 91e5e8c7c1 -->
## 재귀

**파일: `Factorial.on`**
```onion
def fact(n: Int): Int {
  if n < 0 {
    println("Illegal argument")
    return 0
  }
  if n == 0 {
    return 1
  }
  return n * fact(n - 1)
}

def main(): void {
  var line: String? = null
  while (line = IO::readln("Enter number: ")) != null {
    try {
      println("Factorial: " + fact(JInteger::parseInt(line)))
    } catch e: NumberFormatException {
      println("Invalid number")
    }
  }
}
```

**주제:**
- 재귀 함수 호출
- 기저 사례 처리
- 오류 처리를 위한 try-catch

<!-- en: 5491daa825 -->
## 재귀로 파일의 줄 수 세기

**파일: `LineCounter.on`** (simplified)
```onion
import {
  java.io.File;
  java.io.FileReader;
  java.io.BufferedReader;
}

def countLines(file: File): Int {
  if file == null {
    return 0
  }

  if file.isDirectory() {
    var total: Int = 0
    val files: File[] = file.listFiles()

    if files != null {
      foreach f: File in files {
        total = total + countLines(f)
      }
    }

    return total
  }

  if !file.name.endsWith(".on") {
    return 0
  }

  val reader: BufferedReader = new BufferedReader(
    new FileReader(file)
  )

  var count: Int = 0
  var line: String? = null
  while (line = reader.readLine()) != null {
    count = count + 1
  }

  reader.close()
  println(file.name + ": " + count)
  return count
}

// Usage
val dir: File = new File("src")
val total: Int = countLines(dir)
println("Total lines: " + total)
```

**주제:**
- 디렉터리를 재귀로 순회
- 파일 연산
- 조건 논리

<!-- en: b76c41de61 -->
## 필터 함수

리스트를 거르는 고차 함수입니다.

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def filter(items: List[String], predicate: (String) -> Boolean): ArrayList[String] {
  val result: ArrayList[String] = new ArrayList[String]

  foreach item: String in items {
    if predicate(item) {
      result << item
    }
  }

  return result
}

// Usage
val logs: List[String] = [
  "INFO: Started",
  "ERROR: Failed",
  "INFO: Processing",
  "ERROR: Timeout",
  "INFO: Complete"
]

val isError: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

val errors: ArrayList[String] = filter(logs, isError)

foreach error: String in errors {
  println(error)
}
```

**출력:**
```
ERROR: Failed
ERROR: Timeout
```

<!-- en: 282c872d0c -->
## 맵 함수

컬렉션의 각 요소를 변환합니다.

```onion
import { java.util.ArrayList; }

def map(items: java.util.List[String], transform: (String) -> String): ArrayList[String] {
  val result: ArrayList[String] = new ArrayList[String]

  foreach item: String in items {
    result << transform(item)
  }

  return result
}

// Usage
val words: java.util.List[String] = ["hello", "world", "onion"]
val toUpper: (String) -> String = (s: String) -> { return s.toUpperCase(); }

val upper: ArrayList[String] = map(words, toUpper)

foreach word: String in upper {
  println(word)
}
```

**출력:**
```
HELLO
WORLD
ONION
```

<!-- en: 1061261ab3 -->
## 리듀스 함수

값을 누적합니다.

```onion
import { java.util.List; }

def reduce(items: List[Int], operation: (Int, Int) -> Int, initial: Int): Int {
  var accumulator: Int = initial

  foreach item: Int in items {
    accumulator = operation(accumulator, item)
  }

  return accumulator
}

// Sum
val numbers: List[Int] = [1, 2, 3, 4, 5]
val sum: (Int, Int) -> Int = (acc: Int, n: Int) -> { return acc + n; }
val total: Int = reduce(numbers, sum, 0)
println("Sum: " + total)  // 15

// Product
val product: (Int, Int) -> Int = (acc: Int, n: Int) -> { return acc * n; }
val result: Int = reduce(numbers, product, 1)
println("Product: " + result)  // 120
```

<!-- en: fc508a7f22 -->
## 함수 합성

여러 연산을 결합합니다.

```onion
def compose(f: (Int) -> Int, g: (Int) -> Int): (Int) -> Int {
  return (x: Int) -> { return f(g(x)); }
}

// Define functions
val addTen: (Int) -> Int = (x: Int) -> { return x + 10; }
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

// Compose: double then add 10
val composed: (Int) -> Int = compose(addTen, double)

println(composed(5))  // (5 * 2) + 10 = 20
```

<!-- en: 14481d3ccf -->
## 커링

매개변수가 여러 개인 함수를 변환합니다.

```onion
def add(x: Int): (Int) -> Int = (y: Int) -> { return x + y; }

val add5: (Int) -> Int = add(5)
val add10: (Int) -> Int = add(10)

println(add5(3))   // 8
println(add10(3))  // 13
```

<!-- en: 5a02ba32e6 -->
## 실전: 로그 분석기

함수형 개념을 모두 결합한 완성 예제입니다.

```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
  java.util.ArrayList;
}

def analyzeLog(filename: String): void {
  val reader: BufferedReader = new BufferedReader(
    new FileReader(filename)
  )

  var errorCount: Int = 0
  var warningCount: Int = 0
  var infoCount: Int = 0

  val isError: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }
  val isWarning: (String) -> Boolean = (line: String) -> { return line.startsWith("WARNING"); }
  val isInfo: (String) -> Boolean = (line: String) -> { return line.startsWith("INFO"); }

  var line: String? = null
  while (line = reader.readLine()) != null {
    if isError(line) {
      errorCount = errorCount + 1
    } else if isWarning(line) {
      warningCount = warningCount + 1
    } else if isInfo(line) {
      infoCount = infoCount + 1
    }
  }

  reader.close()

  println("Errors: " + errorCount)
  println("Warnings: " + warningCount)
  println("Info: " + infoCount)
}

analyzeLog("app.log")
```

<!-- en: aeea1137e4 -->
## do 표기법

모나드 연산을 깔끔한 문법으로 이어 씁니다.

<!-- en: 1a3893f28d -->
### Option 이어 쓰기

```onion
def parseNumber(s: String): Option[Int] {
  try {
    return Option::some(JInteger::parseInt(s));
  } catch e: NumberFormatException {
    return Option::none();
  }
}

// Without do notation
val result1: Option[Int] = parseNumber("10").flatMap((x: Int) -> {
  return parseNumber("20").map((y: Int) -> {
    return x + y;
  });
})

// With do notation - much cleaner!
val result2: Option[Int] = do[Option] {
  x <- parseNumber("10")
  y <- parseNumber("20")
  yield x + y
}

println(result2.getOrElse(0))  // 30
```

<!-- en: f3baa6a41f -->
### Result 오류 처리

```onion
def divide(a: Int, b: Int): Result[Int, String] {
  if b == 0 {
    return Result::err("Division by zero");
  }
  return Result::ok(a / b);
}

val calculation: Result[Int, String] = do[Result] {
  x <- divide(100, 1)    // 100
  y <- divide(x, 5)      // 20
  z <- divide(y, 4)      // 5
  yield z * 2              // 10
}

if calculation.isOk() {
  println("Result: " + calculation.get())
} else {
  println("Error: " + calculation.getError())
}
```

<!-- en: 2b2aabb358 -->
### 중첩된 do 블록

```onion
val nested: Option[Int] = do[Option] {
  x <- Option::some(10)
  inner <- do[Option] {
    y <- Option::some(20)
    yield y * 2
  }
  yield x + inner  // 10 + 40 = 50
}
```

<!-- en: 2a38444ec9 -->
## Future로 하는 비동기 프로그래밍

<!-- en: f9a1c11086 -->
### Future 만들기

```onion
// Already completed Future
val immediate: Future[Int] = Future::successful(42)

// Async computation
val async: Future[String] = Future::async {
  Thread::sleep(1000L)
  "Hello after 1 second"
}

// From throwing operation
val risky: Future[Int] = Future::asyncThrowing {
  if Math::random() < 0.5 {
    throw new RuntimeException("Bad luck!")
  }
  100
}
```

<!-- en: 73510789aa -->
### Future 변환하기

```onion
val numbers: Future[Int] = Future::successful(10)

// Map: transform the value
val doubled: Future[Int] = numbers.map((x: Int) -> { return x * 2; })

// FlatMap: chain async operations
val chained: Future[String] = numbers.flatMap((x: Int) -> {
  return Future::async {
    "Number is: " + x
  };
})

// Filter: fail if predicate not met
val positive: Future[Int] = numbers.filter((x: Int) -> { return x > 0; })
```

<!-- en: f10353bd8f -->
### 오류 처리

```onion
val failing: Future[Int] = Future::failed(new RuntimeException("Oops!"))

// Recover with a default value
val recovered: Future[Int] = failing.recover((error: Throwable) -> {
  println("Error: " + error.getMessage());
  return 0;
})

// Recover with another Future
val retried: Future[Int] = failing.recoverWith((error: Throwable) -> {
  return Future::successful(42);
})
```

<!-- en: cbd4502370 -->
### Future 결합하기

```onion
val f1: Future[Int] = Future::async { Thread::sleep(100L); 1 }
val f2: Future[Int] = Future::async { Thread::sleep(200L); 2 }

// Wait for all
val all: Future[List[Int]] = Future::all(f1, f2)
all.onSuccess((results: List[Int]) -> {
  println("Results: " + results[0] + ", " + results[1]);
})

// Race: first to complete wins
val race: Future[Int] = f1.race(f2)
race.onSuccess((winner: Int) -> {
  println("Winner: " + winner);  // Usually f1
})

// Zip two futures
val zipped: Future[Object[]] = f1.zip(f2)
```

<!-- en: 7297b722cd -->
### 콜백

```onion
val future: Future[String] = Future::async {
  "Async result"
}

future
  .onSuccess((value: String) -> { println("Success: " + value); })
  .onFailure((error: Throwable) -> { println("Failed: " + error); })
```

<!-- en: 3e81593889 -->
### 블로킹(꼭 필요할 때만)

```onion
val future: Future[Int] = Future::async { 42 }

// Block until complete
val result: Int = future.await()

// Block with timeout (in milliseconds)
val timed: Int = future.awaitTimeout(5000L)

// Get with default on failure
val safe: Int = future.getOrElse(0)
```

<!-- en: d5e685e6d6 -->
### do 표기법과 Future

```onion
def fetchUser(id: Int): Future[String] {
  return Future::async { "User" + id };
}

def fetchProfile(name: String): Future[String] {
  return Future::async { name + "'s profile" };
}

val profile: Future[String] = do[Future] {
  user <- fetchUser(42)
  profile <- fetchProfile(user)
  yield profile.toUpperCase()
}

profile.onSuccess((p: String) -> { println(p); })
// Prints: USER42'S PROFILE
```

<!-- en: 1e3cd161da -->
### 실전: API 병렬 호출

```onion
def fetchFromApi(url: String): Future[String] {
  return Future::async {
    // Simulate network request
    Thread::sleep((Math::random() * 1000L) as Long)
    "Data from " + url
  };
}

// Fire off multiple requests in parallel
val api1: Future[String] = fetchFromApi("/users")
val api2: Future[String] = fetchFromApi("/posts")
val api3: Future[String] = fetchFromApi("/comments")

// Wait for all to complete
Future::all(api1, api2, api3).onSuccess((results: List[String]) -> {
  println("Users: " + results[0])
  println("Posts: " + results[1])
  println("Comments: " + results[2])
})

// Or use do notation with zip
val combined: Future[String] = do[Future] {
  pair1 <- api1.zip(api2)
  data3 <- api3
  yield pair1[0] as String + " | " + pair1[1] as String + " | " + data3
}
```

<!-- en: 74efaa274a -->
## 후행 람다 문법

메서드 호출을 깔끔하게 해 주는 Kotlin 방식의 후행 람다입니다.

```onion
// Traditional syntax
list.map((x: Int) -> { return x * 2; })

// Trailing lambda - more concise
list.map { x -> x * 2 }

// Works with any method taking a function last
future.onSuccess { result ->
  println("Got: " + result)
}

// With other arguments before the trailing lambda
api.request("GET", "/users") { response ->
  println(response.body())
}
```

<!-- en: 6cae6c9830 -->
## Java 함수형 인터페이스와 기본 타입 제네릭

Onion은 타입 인수가 기본 타입일 때도 람다를 Java 함수형 인터페이스로 변환할 수 있습니다. 컴파일러가 내부에서 타입 매개변수를 박싱하고 브리지 메서드를 생성하므로, `Int` 매개변수를 자연스럽게 쓸 수 있습니다.

```onion
import {
  java.util.Comparator
  java.util.function.Predicate
}

val numbers = [3, 1, 4, 1, 5, 9, 2, 6]

// Comparator[Int] with primitive Int parameters
Collections::sort(numbers, (a: Int, b: Int) -> a - b)
println(numbers)

// Predicate[Int] with a primitive parameter
val isEven: Predicate[Int] = (n: Int) -> n % 2 == 0
numbers.removeIf(isEven)
println(numbers)
```

`Supplier[Int]`, `Function[Int, Int]` 등 추상 메서드가 하나인 다른 인터페이스에서도 됩니다.

<!-- en: 179d4c50e3 -->
## 다음 단계

- [람다 표현식](../guide/lambda-expressions.md) - 람다의 자세한 문서
- [함수](../guide/functions.md) - 함수 정의
- [표준 라이브러리](../reference/stdlib.md) - Option, Result, Future 레퍼런스
- [기본 프로그램](basic.md) - 더 간단한 프로그램
