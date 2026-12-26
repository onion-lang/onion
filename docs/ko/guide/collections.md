<!-- en: 1a8b405e5b -->
# 컬렉션

Onion은 Java의 컬렉션 클래스를 그대로 쓰고, 그 위에 리터럴, 파이프라인, 범위 반복을 더합니다.

<!-- en: f7a0dbce65 -->
## 리스트 리터럴

```onion
val xs = [1, 2, 3]          // java.util.List (mutable ArrayList)
val empty = []
xs[0]                        // indexed read
xs[1] = 42                   // indexed write
xs[2] += 1                   // compound assignment
xs + [4, 5]                  // a new list; xs itself stays as it is
```

`+`에는 하위 타입의 리스트도 쓸 수 있습니다. `List[Shape]`와 `List[Circle]`을 더하면 `List[Shape]`가 됩니다. `List[Circle]`과 `List[Square]`를 더하면 둘의 공통 타입으로 된 리스트, 역시 `List[Shape]`가 됩니다.

직접 선언한 여러 타입을 섞은 리터럴은 공통 타입을 담습니다. `[new Circle(1), new Square(2)]`는 `List[Shape]`입니다. `["a", 1]`처럼 공통점이 `Object`나 Java 타입뿐이면 `List[Object]`입니다.

나란히 쓴 리터럴은 하나의 요소 타입을 공유합니다. `[["a", 1], ["b", null]]`은 `List[List[Object?]]`이므로 `xs[1].size`를 쓸 수 있습니다. 변수에 든 리스트는 자신의 타입을 유지합니다.

타입을 선언하면 안의 숫자도 확대됩니다. `val xs: List[Double] = [1, 2.5]`에는 `1.0`과 `2.5`가 들어 있고, `xs.add(3)`은 `3.0`을 추가합니다. 선언이 없으면 `[1, 2.5]`는 `List[Object]`입니다.

마지막 요소 뒤에 쉼표를 써도 됩니다. 여러 줄로 쓸 때 모든 줄의 형태가 같아지고, 한 줄을 추가해도 한 줄만 바뀝니다. 인자, 매개변수, 레코드 구성 요소, 맵 엔트리, 타입 인자에도 쓸 수 있습니다:

```onion
record Server(
  host: String,
  port: Int = 80,
)

val servers = [
  new Server("a"),
  new Server("b", port = 8080),
]
println(servers.size)   // 2
```

<!-- en: 757361882a -->
## 맵 리터럴

```onion
val ages = ["alice": 12, "bob": 34]   // insertion-ordered LinkedHashMap
val none = [:]                        // empty map
ages.get("alice")                     // 12
ages["alice"]                         // 12  — index read (same as get)
ages["carol"] = 9                     // index assignment (compiles to put)
ages["alice"] += 1                    // compound assignment through the index
foreach k: String in ages.keySet() { println(k) }
```

<!-- en: 6749903d0c -->
## 빈 리터럴

`[]`와 `[:]`에는 자체 요소 타입이 없으므로 컴파일러가 주변 문맥에서 타입을 가져옵니다. `val` 선언, 반환, 필드 초기화식, 그리고 기대되는 매개변수 타입이 요소 타입을 알려 주는 **인자 위치**가 그렇습니다.

```onion
import {
  java.util.List
  java.util.Map
}

def size(xs: List[String]): Int = xs.size()
def count(m: Map[String, Integer]): Int = m.size()

size([])      // 0  - [] takes the List[String] parameter type
count([:])    // 0  - [:] takes the Map[String, Integer] parameter type
```

기대 타입은 **분기와 피연산자 위치**에도 전달됩니다. 그래서 `if`/`else`나 `match`의 분기, `try`/`catch`의 분기, `?:`의 오른쪽 피연산자, `do` 블록의 `yield`에 쓴 빈 리터럴도 실패하지 않고 요소 타입이 추론됩니다.

```onion
def pick(b: Boolean): List[Int] = if b { [] } else { [1] }   // [] is List[Int]
def orEmpty(o: List[Int]?): List[Int] = o ?: []              // [] is List[Int]
```

`fold`도 빈 리터럴에서 시작할 수 있습니다. 무엇을 담는지는 람다가 알려 줍니다.

```onion
val doubled = [1, 2].fold([]) { acc, x -> acc + [x * 2] }                 // List[Int]
val sizes = ["a", "bc"].fold([:]) { acc, w -> acc + [w: w.length()] }    // Map[String, Int]
```

`acc.add(x)`처럼 `acc`의 메서드만 호출하는 람다로는 알 수 없습니다. 그럴 때는 타입을 선언하세요.

<!-- en: 42714ca89b -->
## 파이프라인

`java.util.List`와 `java.lang.Iterable`에는 도우미 메서드가 확장되어 있습니다(내장이라 임포트가 필요 없습니다). 그래서 후행 람다로 변환을 이어 쓸 수 있습니다.

```onion
val lines = ["alpha beta", "gamma", "alpha delta"]

val lengths = lines
  .filter { s -> s.contains("alpha") }
  .map { s -> s.length() }       // [10, 11]
```

묶음과 윈도 도우미도 같은 방식으로 이어 씁니다.

```onion
val nums = [1, 2, 3, 4, 5, 6, 7]
nums.chunked(3)      // [[1,2,3], [4,5,6], [7]]  — fixed-size batches
nums.windowed(3)     // [[1,2,3], [2,3,4], ...]  — sliding windows
nums.slice(1, 4)     // [2, 3, 4]                — bounds-clamping sublist
```

<!-- en: 966d928610 -->
## 들어 있는지 확인하기

`x in xs`는 `xs`에 `x`가 들어 있으면 true이고, `x !in xs`는 들어 있지 않으면 true입니다.

```onion
val fruits = ["apple", "fig"]
val prices = ["apple": 120]

println("fig" in fruits)       // true
println("pear" !in fruits)     // true
println("apple" in prices)     // true: a map is asked for its keys
println(5 in 1..10)            // true
println('e' in "hello")        // true
```

`xs.contains(x)`와 같은 뜻이므로, 직접 만든 클래스도 `contains` 메서드가 있으면 쓸 수 있습니다.

<!-- en: f87f2d7117 -->
## 범위

`a..b`(끝 포함)와 `a..<b`(끝 제외)는 반복할 수 있는 정수 범위를 만듭니다.

```onion
foreach i: Int in 1..5 { println(i) }          // 1 2 3 4 5
foreach i: Int in 0..<xs.size() { use(xs[i]) }     // index iteration

val r = 2..4
r.size()        // 3
r.contains(3)   // true
```

범위를 인덱스로 쓰면 `String`, `List` 또는 배열의 일부를 꺼냅니다.

```onion
val s = "hello"
s[1..3]              // "ell"
s[0..<2]             // "he"
s[2..]               // "llo": to the end
s[..1]               // "he": from the start
[10, 20, 30][1..2]   // [20, 30], a new List
s.getBytes()[0..3]   // a new Byte[] of four
```

바깥 위치를 쓰면 `s[9]`처럼 `IndexOutOfBoundsException`이 발생합니다. 경계에 맞춰 자르려면 `xs.slice(from, to)`나 `Strings::substring(s, from, to)`를 쓰세요.

<!-- en: 101ae5e1c7 -->
## 정렬

`Comparator`가 필요한 곳에 람다를 넘기세요.

```onion
val xs = [3, 1, 2]
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 62785f6284 -->
## 맵 반복

중첩 클래스의 이름을 타입 자리에 쓸 수 있습니다.

```onion
foreach (name, age) in ages {            // entry destructuring
  println(name + " is " + age)
}

foreach e: Map.Entry[String, Integer] in ages.entrySet() { // explicit entry form
  println(e.getKey() + " is " + e.getValue())
}
```
