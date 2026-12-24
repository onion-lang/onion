<!-- en: fa95b38a87 -->
# Shape

**shape**는 텍스트와 타입이 있는 값이 어떻게 대응하는지 기술합니다. 한 번만 선언하면 해석, 출력, 실패 보고가 모두 그 하나의 기술에서 나옵니다.

<!-- en: 18daa864af -->
## `from re"…"`인가 `shape`인가? {#from-re-or-shape}

둘 다 정규식에서 레코드의 파서를 만들어 냅니다. 차이는 실패했을 때 무엇을 주는가입니다.

| 필요한 것 | 쓰는 법 |
|---|---|
| 값 또는 `null`. 잘못된 줄은 건너뜀 | `record R(...) from re"…"` → `R::parse`, `R::parseAll` |
| 줄이 실패한 이유, 또는 `print`로 되돌려 쓰기 | `record R(...) { shape name = re"…" }` → `R::name()` |
| 레코드 하나에 여러 형식 | `shape` 절 여러 개(`from`과 나란히 둘 수 있음) |

요약하면, 일치한 결과만 필요하면 `from`, 나머지도 중요하면 `shape`입니다.

<!-- en: a750fa35e5 -->
## `derive!(Json, Yaml)`인가 `shape doc = json`인가? {#derive-or-json-shape}

둘 다 레코드를 JSON으로 바꾸고 되돌립니다. 차이는 다룰 수 있는 범위와 실패했을 때 주는 것입니다.

|  | `derive!(Json, Yaml)` | `shape doc = json` |
|---|---|---|
| 구성 요소 | 스칼라, 날짜, enum, `T?` | 스칼라, 날짜, enum, `T?`, `List`, `Map`, 중첩된 레코드 |
| 실패 | `null` | 모든 결함과 그 경로를 담은 `Outcome` |
| 형식 | JSON과 YAML | JSON. `= yaml`, `= toml`도 가능 |
| 호출 | `u.toJson()`, `User::fromJson(s)` | `Doc::doc().print(d)`, `Doc::doc().parse(s)` |
| 추가 기능 | `toMap` / `fromMap` | `jsonSchema()`, 법칙 |

- **`derive!(Json, Yaml)`:** 평평한 레코드이고, 한 줄짜리 호출을 원하거나 YAML이 필요할 때.
- **`shape doc = json`:** 레코드에 리스트나 중첩된 레코드가 있거나, 입력이 *왜* 실패했는지 알려야 하거나, JSON Schema가 필요할 때.

<!-- en: 8a2247b95e -->
## 해결하려는 문제

로그 한 줄을 레코드로 읽는 일은 전부터 가능했습니다.

```onion
record Access(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val rows = Access::parseAll(logText)
```

천 줄 중 다섯 줄이 깨진 로그에 실행하면 995행이 나옵니다. 나머지 다섯은 사라집니다. 세지도 알리지도 않으며, 처음부터 995줄뿐이던 파일과 구별할 수도 없습니다. 그중 한 줄에 `Access::parse`를 쓰면 `null`이 나오는데, 애초에 접근 로그가 아닌 줄에도 똑같이 `null`이 나옵니다.

<!-- en: f7052a78f6 -->
## shape 선언하기

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}
```

`shape name = ...`은 경계에 이름을 붙이므로 레코드 하나에 필요한 만큼 둘 수 있습니다.

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
  shape tabbed = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
  shape doc    = json
}
```

`shape`는 소프트 키워드이므로 평범한 식별자로도 계속 쓸 수 있습니다.

<!-- en: fadba0313c -->
## 읽기

`parse`는 `Outcome`을 반환합니다. 값이거나, 값이 없는 **모든** 이유입니다.

```onion
val o = Access::common().parse(line)
if o.isOk() { println(o.get().path()) }
else        { println(o.describe()) }
```

결함은 자신이 어디서 왔고 무엇이 기대되었는지 압니다.

```onion
Access::common().parse("10.0.0.1 GET")
// ip: ... no. The whole line did not match:
//   expected "match of /(\S+) (\w+) (\S+) (\d+)/", found "10.0.0.1 GET"

Access::common().parse("10.0.0.1 GET /x 99999999999")
//   status: expected Int, found 99999999999      <- a broken field, not a non-match
```

`from re"..."`로는 이 구별을 표현할 수 없습니다. 두 경우 모두 `null`을 반환합니다.

<!-- en: 01a9d23661 -->
## 여러 줄 읽기

```onion
val each = Access::common().eachLine(logText)

val rows    = Outcome::values(each)     // the 995 that read
val defects = Outcome::defects(each)    // the 5 that did not, with line numbers

foreach d: Defect in defects {
  println("line " + d.origin().line() + ": " + d.expected())
}
```

일부만 있는 결과가 의미 없다면 대신 `lines()`를 쓰세요. 전부 성공하거나 전부 실패하며, 잘못된 모든 줄의 결함을 함께 알려 줍니다.

<!-- en: 8c2aa9eb3d -->
## 쓰기

shape는 해석뿐 아니라 출력도 하며, 둘은 서로 일치합니다.

```onion
val s = Access::common()
s.parse(s.print(row)).get() == row     // true
```

모든 패턴이 출력할 수 있는 것은 아닙니다. 구분자 `\s+`는 쓰는 방법이 하나로 정해지지 않으므로(공백 몇 개?) 이런 shape는 읽기 전용이며, 그렇다고 알려 줍니다.

```onion
record Pt(x: Int, y: Int) {
  shape loose = re"(-?\d+)\s+(-?\d+)"
}

Pt::loose().canPrint()     // false
```

메서드가 말없이 없는 것이 아니라, 물어볼 수 있는 질문입니다.

출력할 수 있는 shape라도 왕복 일치가 깨지는 값은 거부합니다. `lines()`와 `sepBy(separator)`는 다시 읽을 때 진짜 경계와 요소의 내용을 구별할 수 있도록 각 요소의 출력을 구분자(줄바꿈 또는 구분 문자열)로 잇습니다. 요소의 출력에 이미 그 구분자가 들어 있으면 이었을 때 가짜 요소가 말없이 하나 더 생깁니다. 그래서 둘 다 잘못 출력하지 않고, 문제가 된 요소의 인덱스를 밝히며 `IllegalArgumentException`을 던집니다.

```onion
val intList: Shape[List[Int]] = intShape.sepBy(",")
intList.print(evilInts)   // throws: element at index 1 contains the separator, ...
```

`shape name = config`도 한 단계 위에서 같은 보호를 합니다. `key = value` 줄은 줄 끝까지 이어지므로 텍스트에 줄바꿈이 든 값도 표현할 수 없습니다. `print`와 `printLossless`는 가짜 항목을 끼워 넣는 대신 문제가 된 필드를 밝히며 예외를 던집니다.

<!-- en: a0f46e4061 -->
## 문서

패턴 대신 형식 이름을 쓰면 구성 요소의 이름을 키로 하여 구조화된 문서를 읽습니다.

```onion
record Person(name: String, age: Int) {
  shape doc = json
}

Person::doc().parse("{\"age\": 30}")
//   name: expected String, found absent
```

지원하는 형식은 `json`, `yaml`, `toml`, `config`입니다. 알 수 없는 이름은 컴파일 오류입니다(E0076).

<!-- en: d1e2b8041e -->
### 리스트, 중첩된 레코드, 없는 키

`json`, `yaml`, `toml` shape는 스칼라뿐 아니라 구조도 읽습니다. 스칼라 타입 외에 구성 요소로 쓸 수 있는 것은 다음과 같습니다.

- 스칼라 `S`의 `List[S]`: 그 스칼라의 JSON 배열
- 자신의 json, yaml 또는 toml shape를 선언한 레코드 `R`: 중첩된 객체
- 그런 레코드의 `List[R]`: 객체의 배열
- `case`가 있고 json shape를 선언한 열거형: [여러 객체 중 하나](#one-of-several)
- `case`가 없는 enum: 상수의 이름
- `java.time`의 값, `BigDecimal`, `BigInteger`, `UUID`, `URI`: [아래 참고](#dates-money-and-enums)
- 이들의 `Map[String, T]`: 키가 정해지지 않은 객체
- 이들의 `T?`: 키가 없거나 `null`일 수 있으며, 그러면 구성 요소는 `null`입니다

```onion
record Action(owner: String, task: String) {
  shape doc = json
}

record Summary(title: String, decisions: List[String], actions: List[Action], lead: Action?) {
  shape doc = json
public:
  static def nested(): Boolean
    ensures result
  {
    val v = new Summary("sync", ["ship"], [new Action("sato", "review")], null)
    return Summary::doc().parse(Summary::doc().print(v)).get() == v
  }
}
```

중첩된 레코드는 선언 순서로 **첫 번째** json shape를 통해 읽고, json shape가 없으면 첫 번째 yaml 또는 toml shape를 씁니다. 레코드는 어디에 선언해도 되고, 자기 자신을 포함할 수도 있습니다(`record Node(name: String, kids: List[Node])`).

실패는 여기서도 누적되며, 각각 발생한 위치의 전체 경로를 알려 줍니다. 잘못된 요소가 옆의 요소를 가리는 일은 없습니다.

```onion
Summary::doc().parse("{\"title\": \"t\", \"decisions\": [\"a\", 3], \"actions\": [{\"owner\": \"o\"}, 5]}")
//   decisions[1]: expected String, found 3
//   actions[0].task: expected String, found absent
//   actions[1]: expected object, found 5
```

`yaml` shape는 워크플로나 compose 파일을, `toml` shape는 `Cargo.toml`을 같은 방법으로 읽고, 결함은 줄 번호를 알려 줍니다.

```onion
record Step(name: String?, uses: String?, run: String?) { shape doc = yaml }
record Job(steps: List[Step]) { shape doc = yaml }

val job = Job::doc().parse(Files::readText("job.yaml"))
job.defects().forEach { d -> println(d) }
// <input>:4: steps[1].run: expected String, found 5
```

<!-- en: 65ae96a76b -->
### 날짜, 금액, enum

이 타입들은 따로 shape가 필요하지 않습니다.

```onion
import {
  java.math.BigDecimal
  java.time.LocalDate
}

enum State { DRAFT, SENT, PAID }

record Invoice(number: String, due: LocalDate, state: State, amounts: Map[String, BigDecimal]) {
  shape doc = json
}

val text = """{"number": "A-1", "due": "2026-01-31", "state": "SENT", "amounts": {"JPY": 1200, "USD": 19.99}}"""
val invoice = Invoice::doc().parse(text).get()
println(invoice.due().plusDays(30L))       // 2026-03-02
println(invoice.amounts()["USD"])          // 19.99

Invoice::doc().parse(text.replace("SENT", "sent")).defects().forEach { d -> println(d) }
// <input>:1: state: expected "DRAFT" or "SENT" or "PAID", found "sent"
```

| 구성 요소 | 문서에서의 표현 |
|---|---|
| `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime`, `Instant` | ISO 8601 텍스트. TOML에서는 전용 날짜 타입 |
| `Duration` | `1h30m`, `2d 4h`, `1.5s`, `250ms` 또는 `PT1H30M` 같은 ISO 8601 텍스트. 쓸 때는 ISO 8601 |
| `BigDecimal`, `BigInteger` | 숫자. 모든 자릿수를 그대로 읽습니다. 숫자가 적힌 텍스트도 읽습니다 |
| enum | 상수의 이름과 정확히 일치해야 함 |
| `UUID`, `URI` | 텍스트 |

<!-- en: 5c7ade45af -->
### 기본값

`json`, `yaml`, `toml`, `config` 문서에서 키가 없으면 구성 요소의 기본값이 쓰입니다.

```onion
record Service(host: String, port: Int = 8080, note: String? = "none") {
  shape doc = json
}

println(Service::doc().parse("{\"host\": \"a\"}").get())
println(Service::doc().parse("{\"host\": \"a\", \"note\": null}").get())
// Service(host=a, port=8080, note=none)
// Service(host=a, port=8080, note=null)
```

- 키가 있으면 평소대로 읽습니다. 잘못된 값은 결함이며 기본값으로 대체되지 않습니다.
- 명시한 `null`은 `T?`에서는 그대로 유지됩니다. 다른 구성 요소에서는 결함입니다.
- 기본값은 앞의 구성 요소를 읽을 수 있습니다: `record Span(from: Int, to: Int = from + 1)`.
- `print`는 모든 구성 요소를 씁니다. `config` shape의 `parseLossless`와 `printLossless`는 쓰인 기본값에 대해 줄을 추가하지 않습니다. 기본값이 있는 구성 요소에는 `config` shape가 `null`을 쓸 수 없으며 `IllegalArgumentException`을 던집니다.
- 정규식 shape와 `derive!`는 기본값을 쓰지 않습니다.

<!-- en: c64a14effd -->
### 각 형식이 읽을 수 있는 것

리스트, 맵, 중첩된 레코드를 읽는 것은 `json`, `yaml`, `toml`뿐입니다. 정규식과 `config` shape는 구성 요소마다 값 하나를 읽습니다. 스칼라, 날짜, enum, `BigDecimal`, `UUID`입니다.

```onion
import { java.time.Instant }

enum Level { INFO, WARN, ERROR }
record Line(at: Instant, level: Level, text: String) from re"(\S+) (\w+) (.*)"

val line = Line::parse("2026-12-24T10:00:00Z WARN disk is full")
println(line?.level())                                        // WARN
println(Line::parse("2026-12-24T10:00:00Z LOUD disk"))        // null: no such Level
```

레코드의 모든 shape는 같은 구성 요소를 읽으므로 이들을 섞은 레코드도 마찬가지입니다. E0061이 그 구성 요소를 읽을 수 없는 절을 알려 줍니다.

정규식과 `config` shape도 다른 형식처럼 `T?`를 받습니다. 키가 없거나 캡처 그룹이 일치에 참여하지 않았으면 `null`로 읽습니다. 널 비허용 구성 요소가 없을 때 얻는 null이 아닌 대체 값(`String`이면 `""`)이 아닙니다. `derive!(Json, Yaml)`도 `T?`를 받습니다. 없는 키나 JSON null은 `null`로 읽고, `null`인 구성 요소는 키를 생략하지 않고 실제 JSON/YAML `null`로 씁니다. 어느 쪽이든 키가 있는데 타입이 틀리면 레코드 전체가 실패합니다.

<!-- en: c74b8c01ce -->
### 여러 객체 중 하나 {#one-of-several}

`case`가 있는 열거형은 여러 종류 중 하나인 객체를 읽습니다. 어느 것인지는 키 `type`이 알려 줍니다.

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Left(number: Int)
  case Closed
}

Event::doc().parse(text) match {
  case Outcome.Ok(Renamed(title)) => println("now " + title)
  case Outcome.Ok(event) => println("something else: " + event)
  case Outcome.Bad(defects) => foreach d in defects { println(d) }
}
```

| 값 | 텍스트 |
|---|---|
| `new Renamed("Plan")` | `{"type":"Renamed","title":"Plan"}` |
| `new Closed()` | `{"type":"Closed"}` |

- 절은 첫 번째 `case` 앞에 둡니다.
- `type`이 없거나 알 수 없는 값이면 `type` 위치의 결함이며, 가능한 case가 나열됩니다.
- JSON Schema는 `anyOf`이고 TypeScript 타입은 유니언입니다.

<!-- en: d62ad7f053 -->
### 구조화된 출력을 위한 JSON Schema

json shape는 자신이 읽는 문서를 JSON Schema로 기술할 수 있습니다. LLM의 구조화된 출력 모드가 받는 형식입니다. 그러면 레코드가 답에 대한 유일한 기술이 되고, 레코드와 맞춰 유지해야 하는 스키마를 따로 쓸 필요가 없습니다.

```onion
Summary::doc().jsonSchema()
// {"type":"object",
//  "properties":{"title":{"type":"string"},
//                "decisions":{"type":"array","items":{"type":"string"}},
//                "actions":{"type":"array","items":{"type":"object", ... }},
//                "lead":{"anyOf":[{"type":"object", ... },{"type":"null"}]}},
//  "required":["title","decisions","actions"],
//  "additionalProperties":false}
```

모든 객체는 닫혀 있고(`additionalProperties: false`), 기본값이 없는 널 비허용 구성 요소를 모두 요구합니다. 널 허용 구성 요소는 `null`을 받습니다. 정수는 `integer`, `Double`/`Float`는 `number`가 됩니다. 스키마는 JSON 텍스트이며, `Json::parse`로 맵으로 바꿔 요청 본문에 넣을 수 있습니다.

`hasJsonSchema()`는 shape가 이 일을 할 수 있는지 답합니다. json shape만 가능하며, 다른 shape의 `jsonSchema()`는 읽지도 않는 문서를 기술하는 대신 예외를 던집니다.

`describe(component, text)`는 구성 요소 하나에 `"description"`을 붙입니다. 직접 쓴 스키마에 넣는 필드 안내와 같습니다. 구조화된 출력의 품질은 이것에 달려 있으며, 언어를 바꿀 필요도 없습니다.

```onion
val schema = Summary::doc()
  .describe("title", "a one-line summary of the decision")
  .describe("risk", "1 (low) to 5 (high)")
  .jsonSchema()
```

새 shape를 반환하며, 해석과 출력은 그대로이고 호출을 이어 쓸 수 있습니다. `jsonSchema()`가 예외를 던지는 곳에서는 `UnsupportedOperationException`을, shape에 없는 구성 요소 이름에는 `IllegalArgumentException`을 던집니다.

<!-- en: 05c294239e -->
## 파일과 URL

```onion
val one  = file"person.json".read(Person::doc())
val many = file"access.log".eachLine(Access::common())
val api  = http"https://example.com/p".read(Person::doc())
```

모든 결함에 경로나 URL이 있으므로 *어느* 자원에서 실패했는지 알 수 있습니다. 읽을 수 없는 파일도 예외가 아니라 결함입니다. 없을 수도 있는 것을 읽는 일은 경계에서 흔한 경우이기 때문입니다.

메서드 이름은 `as`가 아니라 `read`입니다. `as`는 캐스트 키워드입니다.

<!-- en: c690ea02eb -->
## 무손실 shape: L1과 L2

출력할 수 있는 모든 shape는 왕복 법칙인 **L1**, 즉 `parse(print(v)) == Ok(v)`를 보장합니다. 반대 방향의 법칙 **L2**, 즉 `print(parse(t)) == t`는 일반적으로 성립하지 않습니다. 이유는 평범합니다. `"007"`은 온전한 `Int`이지만 `"7"`로 출력되고, 공백만 다른 두 문서는 똑같이 해석됩니다. L2까지 충족하는 shape를 **무손실**이라고 하며, 편집해서 되돌려 쓰는 일은 이 무손실성 위에 세워집니다.

`shape name = config`는 첫 번째 무손실 shape로, 주석이 있는 `key = value` 문서입니다. `parseLossless`는 값과 함께 `Residue`를 반환합니다. shape가 쓰지 않은 모든 것, 즉 주석, 빈 줄, 키 순서, 간격, 알 수 없는 키, 각 값의 원래 표기입니다. `printLossless`가 둘을 다시 조립합니다.

```onion
record Server(host: String, port: Int, debug: Boolean) {
  shape cfg = config
public:
  static def l2(): Boolean
    ensures result
  {
    val t = "# prod\nhost = h\nport = 007\ndebug = true\n"
    val r = Server::cfg().parseLossless(t).get()
    return Server::cfg().printLossless(r.value(), r.residue()) == t
  }
}
```

핵심은 술어 `ensures result`입니다. L2는 주석이 아니라 빌드할 때 기계가 검사하며, 이를 충족하지 못하게 된 shape는 컴파일되지 않습니다. 편집도 같은 한 쌍을 거칩니다. 구성 요소 하나를 바꾸면 그 값의 자리만 다시 출력되고, *바꾸지 않은* 구성 요소는 원래 표기를 유지합니다. 그래서 프로그램이 실제로 포트를 바꾸지 않는 한 `007`은 `007`로 남습니다.

무손실성은 기본 성질이 아니라 주장입니다. `isLossless()`는 정직하게 답하고, 손실이 있는 shape는 빈 residue로 꾸미지 않고 `parseLossless`를 거부하며, residue는 그것을 만든 shape만 받아들입니다.

설정 파일의 `String` 값은 한 가지 규칙을 따릅니다. 큰따옴표 안의 텍스트는 그대로 읽고, 나머지는 앞뒤 공백을 제거합니다. `print`는 필요할 때만 값을 따옴표로 감싸므로(앞뒤에 공백이 있거나, `"`로 시작하거나, ` #`을 포함할 때) L1 왕복에서 공백이 사라지지 않습니다.

| 파일에서 | 읽은 값 |
|---|---|
| `name = "Alice"` | `Alice` |
| `name =   Alice  ` | `Alice` |
| `name = "  Alice  "` | `  Alice  ` |
| `name = Alice   # admin` | `Alice` |
| `name = "A #1"  # admin` | `A #1` |
| `name = a#b` | `a#b` |

공백 뒤의 `#`은 어떤 구성 요소에서든 줄 끝 주석을 시작합니다. ` #`이 필요한 값은 따옴표로 감싸세요. `printLossless`를 통한 편집은 그 줄의 주석을 유지합니다.

따옴표 안에서 `\"`는 따옴표, `\\`는 역슬래시입니다. 다른 역슬래시는 그대로 남습니다. 닫는 `"`가 없거나 안에 이스케이프하지 않은 `"`가 있으면 그 줄의 `Defect`입니다.

<!-- en: 3c7a3189b5 -->
### 렌즈로 파일 편집하기

`Lossless`는 렌즈입니다. `edit`는 값에만 초점을 맞춰 바꾸고, `render`는 residue를 통해 텍스트를 다시 조립합니다. `file"..."`이 바이트 그대로 읽어 주므로, 즉석에서 만든 설정 편집기가 늘 틀리는 "설정을 망가뜨리지 않고 키 하나 바꾸기"가 세 줄로 끝납니다. `tool` 안에 두면 되돌려 쓰기도 선언되고 검사되는 효과가 됩니다.

```onion
val lens = file(path).readLossless(Server::cfg()).get()
val out  = lens.edit { v -> v.copy(port = 9090) }.render()
Files::writeText(path, out)
```

이후 `diff`에는 바뀐 줄이 정확히 하나 나옵니다. 데모(`run/ConfigEditDemo.on`)는 이를 tool로 실행하므로, `--plan`이 실제로 실행하기 전에 읽기와 쓰기를 보여 줍니다.

<!-- en: 6023207c41 -->
## 빌드할 때 shape 검사하기

`Boolean`을 반환하고 `ensures result`를 명시한 `static def`는 컴파일할 때 실행되므로 왕복 성질을 기계로 검사할 수 있습니다. 매개변수가 있으면 표본을 뽑아 검사합니다.

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

표본을 뽑을 수 없는 매개변수 타입의 술어는 말없이 건너뛰지 않고 오류(E0113)가 됩니다. 실행되지 않은 검사가 통과한 것처럼 보여서는 안 되기 때문입니다.

<!-- en: 13975a5aed -->
## 직접 shape 작성하기

제공되는 파생 방식(`re""`, `json`, `yaml`, `toml`, `config`)은 일부러 닫힌 집합으로 두었으며 법칙이 함께 따라옵니다. 고정 폭 레코드, 바이너리 프레임, 전용 통신 프로토콜처럼 컴파일러가 모르는 형식에는 `onion.Shape[T]`를 직접 구현하세요.

```onion
class FixedWidth conforms Shape[Person] {
public:
  def this {}
  def parse(text: String, origin: Origin): Outcome[Person] { ... }
  def canPrint(): Boolean = true
  def print(v: Person): String { ... }
  def describe(): String = "fixed-width Person"
}

def fixedWidthL1(): Boolean
  ensures result
{
  val s = new FixedWidth()
  val v = new Person("KOTA", 42)
  return s.parse(s.print(v)).get() == v
}
```

조합자 `eachLine`, `sepBy`, `xmap`, `orElse`는 그대로 쓸 수 있고, 실패는 제공되는 모든 shape와 똑같이 `Outcome`/`Defect`로 표현됩니다.

직접 작성한 shape의 왕복은 따로 요청하지 않아도 빌드가 검사합니다. 값을 표본으로 생성해 `parse(print(v))`가 `v`로 돌아오는지 확인합니다.

- 돌아오지 않는 값이 있으면 컴파일 오류(**E0114**)이며, 메시지에 그 값이 표시됩니다.
- 일부 값만 출력할 수 있는 shape라면 `printable(v)`를 재정의하세요.
- 표본을 만들 수 없는 값 타입은 경고 W0022, 입출력을 하는 shape는 경고 W0023입니다.
- 파싱 전용 shape는 `canPrint(): false`로 그 사실을 알리며, 검사하지 않습니다.

`fixedWidthL1` 같은 술어는 직접 고른 값의 검사를 더합니다. 거짓이면 E0113입니다.

<!-- en: 7b40655664 -->
## `Shapes`를 직접 쓸 때

`onion.Shapes`는 `shape name = ...`이 만들어 내는 네 가지 방식을 평범한 API로 제공합니다. 직접 선언하지 않은 타입의 shape를 만들 때 씁니다.

- `Shapes::regex`: `re"..."` 형태
- `Shapes::json`: `json` 형태. 인자 다섯 개짜리 오버로드는 확장된 구성 요소 태그(`List[Int]`, `Nested`, 끝의 `?`)와, 구성 요소마다 중첩된 shape를 돌려주는 함수를 하나씩 받습니다
- `Shapes::yaml`: `yaml` 형태
- `Shapes::toml`: `toml` 형태
- `Shapes::config`: `config` 형태. `shape name = config`처럼 무손실입니다(`parseLossless`/`printLossless`)

<!-- en: 357ead54ab -->
## 함께 보기

- [스크립팅](scripting.md): 스킴 리터럴, `|>`, 자동 CLI
- [언어 명세](../reference/specification.md#records)
- `run/BrokenLogDemo.on`: 전체를 한 프로그램에 담은 예제
