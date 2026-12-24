<!-- en: 58be0c6754 -->
# 코딩 스타일

다른 사람이 바로 읽을 수 있는 Onion 코드를 쓰는 방법입니다. 공백은 `onion fmt`가 맡고, 나머지는 여기에 있습니다.

<!-- en: da5e860cd5 -->
## 이름

| 대상 | 쓰는 법 | 예 |
|---|---|---|
| 클래스, 레코드, 인터페이스, 열거형, 트레이트 | `UpperCamelCase`, 명사 | `OrderStore` |
| 함수, 메서드, 변수, 매개변수 | `lowerCamelCase` | `findOrder`, `lineCount` |
| 상수(`static val`), 열거형 상수 | `UPPER_CASE` | `MAX_RETRIES` |
| 타입 매개변수 | 대문자 한 글자 | `T`, `K`, `V` |
| 모듈 | 소문자, 점으로 구분 | `shop.orders` |
| 파일 | 소문자. 담긴 내용으로 이름을 짓고, 클래스마다 파일을 나누지 않습니다 | `orders.on` |
| 테스트 파일 | 같은 이름에 `_test`를 붙입니다 | `orders_test.on` |

- 예 또는 아니요로 답하는 함수는 질문처럼 읽히게 하세요: `isEmpty`, `hasNext`.
- 패턴에서 소문자로 시작하면 새 이름을 만들고, 대문자로 시작하면 비교합니다. 그러니 이 규칙을 지키세요. 그러지 않으면 `case limit =>`이 보이는 것과 다르게 동작합니다.

<!-- en: 26de7d6002 -->
## 레이아웃

- 공백 2칸으로 들여씁니다. 한 줄은 120자까지입니다.
- 세미콜론은 쓰지 않습니다.
- `public:`과 `private:`은 클래스와 같은 깊이에 둡니다. 첫 표시보다 앞에 있는 멤버는 비공개입니다.
- `=` 뒤에는 짧은 식 하나만 씁니다. 더 길면 중괄호를 쓰세요.

```onion
module shop.orders

record Line(product: String, price: Int, count: Int) {
public:
  def total(): Int = price * count
}

/** The orders of one day. */
class Orders {
  val lines: List[Line] = []

public:
  def add(line: Line): void { lines << line }

  /** The sum over all lines, before tax. */
  def total(): Int = lines.map { l -> l.total() }.fold(0) { sum, n -> sum + n }

  def largest(): Line? {
    var best: Line? = null
    foreach line in lines {
      if best == null || line.total() > best.total() { best = line }
    }
    return best
  }
}
```

<!-- en: 5150545d85 -->
## 단순한 형태 고르기

| 상황 | 쓰는 법 |
|---|---|
| 바뀌지 않는 값 | `val`. 다시 대입할 때만 `var`를 씁니다 |
| 오른쪽을 보면 타입이 분명할 때 | 타입 없이 `val name = "ann"` |
| 공개 함수 | 매개변수 타입과 반환 타입을 항상 씁니다 |
| 데이터 | 필드가 있는 클래스가 아니라 `record` |
| 여러 종류 중 하나 | `sealed interface` 또는 `case`가 있는 `enum`, 그리고 `match` |
| 리스트를 다른 리스트로 바꾸기 | `map`, `filter`, `fold` |
| 요소마다 무언가 하기 | `foreach` |
| 상태가 필요 없는 보조 함수 | `static` 메서드만 모은 클래스가 아니라 최상위 함수 |
| 값이 들어가는 텍스트 | `+`가 아니라 `"#{name}: #{count}"` |

<!-- en: 7fff87fb20 -->
## 없는 값과 오류

| 상황 | 쓰는 법 |
|---|---|
| 값이 없을 수 있고, 호출하는 쪽이 이유를 알 때 | `T?`를 반환합니다 |
| 무엇이 잘못됐는지 호출하는 쪽이 알아야 할 때 | `Result[T, E]`를 반환합니다 |
| 외부에서 무언가를 읽을 때 | Shape. 모든 이유가 담긴 `Outcome`을 반환합니다 |
| 프로그램 자체가 잘못됐거나 계속할 수 없을 때 | `throw` |

- `!!`는 값이 왜 있는지 설명할 수 있는 곳에서만 쓰세요. 대부분은 `?:`, `?.`, `if x != null`이 더 낫습니다.
- 처리할 수 있는 예외만 잡으세요. `catch e: Exception`은 로그를 남기는 프로그램의 가장자리에 두세요.
- `catch`를 비워 두지 마세요.

```onion
def parsePort(text: String): Result[Int, String] {
  val port = text.toIntOrNull()
  if port == null { return Result::err("not a number: " + text) }
  if port < 1 || port > 65535 { return Result::err("out of range: " + port) }
  return Result::ok(port)
}

foreach text in ["8080", "http", "99999"] {
  parsePort(text) match {
    case Result.Ok(port) => println("port " + port)
    case Result.Err(why) => println(why)
  }
}
```
```text
port 8080
not a number: http
out of range: 99999
```

<!-- en: 75962cf3a8 -->
## 프로젝트

- 프로젝트의 파일이 몇 개를 넘으면 **모든 파일을 `module`로 시작하세요.** 그러면 두 파일에 같은 이름의 클래스가 있어도 충돌하지 않습니다.
- **주제로 나누세요:** `shop.orders`, `shop.billing`. `models`나 `utils`처럼 종류로 나누지 마세요.
- 데이터베이스나 시계처럼 **클래스에 필요한 것은 생성자로 넘기세요.** 그러면 테스트에서 [바꿀 수 있습니다](testing.md#replace-what-a-test-cannot-use).
- **`src/main.on`은 짧게 유지하세요.** 설정을 읽고, 부품을 조립하고, 시작하는 일만 합니다.
- **`internal`** 은 멤버나 클래스를 다른 모듈에서 보이지 않게 합니다.

<!-- en: 06d4d2e255 -->
## 주석

- 무엇이 아니라 왜를 쓰세요. 무엇은 코드가 말해 줍니다.
- 공개 클래스나 함수 앞의 `/** ... */`는 그 문서입니다. `onion doc`과 편집기가 보여 줍니다. 첫 문장은 그것만으로 뜻이 통해야 합니다.

<!-- en: 9a5adedeaa -->
## 도구에 검사 맡기기

```bash
onion fmt                         # tidy the spacing of src/ and tests/
onion fmt --check                 # in CI: fail if something is not tidy
onion check --deny-warnings       # treat every warning as an error
```

경고는 숨기지 말고 고치세요. 경고가 틀린 곳에서는 `--Wno`에 그 코드를 적어 그 종류만 끄세요.

<!-- en: 7cbbafe8aa -->
## 다음 단계

- [테스트](testing.md)
- [널 안전성](null-safety.md)
- [클래스와 객체](classes-and-objects.md)
