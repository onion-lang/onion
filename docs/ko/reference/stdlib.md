<!-- en: 1e31a587ce -->
# 표준 라이브러리

Onion의 표준 라이브러리는 자주 쓰는 기능을 담은 내장 모듈과 인터페이스로 이루어져 있습니다.

<!-- en: 614d36526c -->
## 모듈 한눈에 보기

| 분야 | 모듈 |
|------|---------|
| **입출력과 시스템** | `IO`(콘솔), `Terminal`(질문, 색, 진행 상황), `Files`(파일과 경로), `FileResource`(`file"…"` 리터럴), `Resources`(`file"…"`/`http"…"`/`re"…"` 리터럴을 일반 함수로 제공), `System`, `Proc`(하위 프로세스), `Args`(명령줄), `Cli`(자동 CLI 런타임) |
| **네트워크** | `Http`(HTTP 클라이언트), `Url`(주소를 부분별로 다루기), `HttpResource`(`http"…"` 리터럴), `Net`(TCP 소켓), `Server`(HTTP 서버), `WebApi`(단일 페이지 앱을 위한 타입 있는 JSON API), `Sessions`(누가 로그인했는지), `RateLimit`(얼마나 자주 시도할 수 있는지) |
| **데이터 저장소** | `Db`(JDBC를 통한 SQL) |
| **압축 파일** | `Archive`(zip, gzip) |
| **동시성** | `Future`, `Concurrent`(풀, 반복 작업, 카운터, 잠금, 채널) |
| **컬렉션** | [컬렉션 메서드](#collection-methods)(map/filter/fold, chunked/windowed, sumBy/maxBy), [`Iterable` 메서드](#iterable-methods), [`Map` 메서드](#map-methods), [`Set` 메서드](#set-methods), `Range`(`a..b`/`a..<b` 리터럴의 타입), [`Lazy`](#lazy)(한 번에 값 하나씩), `Pair`(각자 타입이 있는 두 값) |
| **텍스트** | `Strings`(대소문자, 분할, 채우기, 파싱), `Text`(줄바꿈/들여쓰기/표), `Regex` |
| **숫자** | [숫자 메서드](#number-methods)(`n.abs()`, `d.round(2)`), `Math`, `OnionMath`(쌍곡선 함수, `clamp`, `hypot`), `Stats`(합계/평균/중앙값/표준편차), `Format`(자릿수 구분, 바이트, 시간 길이) |
| **데이터 형식** | `Json`, `Yaml`, `Toml`, `Xml`, `Csv`, `Config`(점으로 구분한 경로로 설정 읽기) |
| **인코딩** | `Codec`(base64/hex/url), `Hash`(md5/sha256/…) |
| **함수형** | `Option`, `Result`, `Future`, `Outcome` + `Defect`(외부 데이터 읽기) |
| **위치** | `Origin`(값이 원문의 어디에서 왔는지) |
| **경계** | `Shape` + `Shapes`(텍스트 <-> 타입 있는 값), `Scalars`, `Lossless` + `Residue`(무손실 shape 위에서 원문을 보존하며 다시 쓰는 렌즈) |
| **날짜와 난수** | `DateTime`, `Rand`(choice/shuffle/sample/uuid) |
| **테스트와 시간 측정** | `Assert`, `Timing` |
| **로그** | `Log`(수준, 시각, 텍스트 또는 JSON 줄) |

대부분의 함수는 정적인 `Module::` 호출뿐 아니라 메서드 체인으로도 쓸 수 있습니다. 컬렉션(`list.filter { ... }.map { ... }`, `m.mapValues { ... }`), 문자열(`"s".capitalize()`), 해시와 인코딩(`"pw".sha256()`, `"x".base64Encode()`), 텍스트 배치(`text.wrap(40)`), 숫자 집계(`nums.sum()`, `nums.average()`), 숫자 서식(`(1536L).bytes()`, `(21L).ordinal()`)이 그렇습니다.

<!-- en: 2bafa4604c -->
## IO 모듈

콘솔 입력과 출력입니다.

표준 입력이 파이프나 파일이면 어느 JDK에서든 UTF-8로 디코딩합니다. Windows 콘솔은 콘솔 자신의 코드 페이지로 디코딩합니다([콘솔 인코딩](../getting-started/installation.md#console-encoding-windows) 참고).

<!-- en: 39ad26599b -->
### IO::println

표준 출력에 한 줄을 출력합니다.

```onion
IO::println("Hello, World!")
IO::println("Value: " + value)
IO::println()                          // an empty line
```

<!-- en: 7369e3ff67 -->
### IO::print

줄바꿈 없이 출력합니다.

```onion
IO::print("Enter name: ")
val name: String = IO::readln()
```

<!-- en: 25a8c9f1e5 -->
### IO::readln

사용자가 입력한 한 줄을 읽습니다.

```onion
val name: String = IO::readln("What's your name? ")
IO::println("Hello, " + name)
```

`IO::input(prompt)`은 같은 동작의 다른 이름이며, `readln(prompt)`은 이것으로 구현되어 있습니다.

```onion
val name: String = IO::input("What's your name? ")
```

<!-- en: 3b065dfa09 -->
### IO::readLine

표준 입력에서 한 줄을 읽습니다. 입력이 끝나면 `null`입니다. 프롬프트가 없는 `IO::readln()`은 이 함수의 별칭입니다.

```onion
val line: String? = IO::readLine()
```

<!-- en: 2420f4df18 -->
### IO::readAll

표준 입력에 남은 내용을 모두 하나의 문자열로 읽습니다.

```onion
val everything: String = IO::readAll()
```

<!-- en: 996f79017c -->
### 서식 있는 출력

```onion
IO::printf("%s is %d\n", "age", 30)
val s: String = IO::format("%.2f", 3.14159)
```

<!-- en: 5370d55985 -->
### 오류 출력(stderr)

```onion
IO::eprint("warning: ")
IO::eprintln("disk almost full")
IO::eprintf("failed after %d retries\n", 3)
```

<!-- en: fbb924f535 -->
### 타입 안전한 입력

한 줄을 읽어 지정한 타입으로 변환하고, 입력이 올바르지 않으면 예외를 던집니다. 각 함수에는 프롬프트를 먼저 출력하는 오버로드가 있습니다.

```onion
val age: Int = IO::readInt("Age: ")
val price: Long = IO::readLong("Price: ")
val ratio: Double = IO::readDouble("Ratio: ")
val ok: Boolean = IO::readBoolean("Continue? ")  // accepts true/yes/1, false/no/0
```

<!-- en: 11de23a8dc -->
### 안전한 입력

위의 함수와 같지만, 입력이 올바르지 않거나 끝났을 때 예외를 던지는 대신 `null`을 반환합니다.

```onion
val n: Int? = IO::tryReadInt("N: ")
val d: Double? = IO::tryReadDouble("D: ")
val l: Long? = IO::tryReadLong("L: ")
```

<!-- en: 07a1cb0ca9 -->
### 줄 단위 입출력

```onion
val lines: List[String] = IO::readLines()  // reads until end of input
IO::eachLine { line -> IO::println(line) } // applies a callback to each remaining line
IO::printLines(["a", "b", "c"])            // one item per line
IO::printAll("a", "b", "c")                // varargs form of printLines
```

<!-- en: d34c4c4667 -->
### 유틸리티

```onion
IO::flush()    // flushes standard output
IO::newline()  // prints a blank line
IO::clear()    // clears the terminal screen (ANSI escape codes)
```

<!-- en: 47446c8cba -->
## Terminal 모듈

명령을 실행하는 사람과 대화하는 데 씁니다. 질문, 색, 진행 상황을 다룹니다(`onion.Terminal`).

```onion
val name = Terminal::ask("Project name?", "demo")            // an empty answer is "demo"
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }   // Int; asks again until it is one
val plan = Terminal::choose("Which plan?", ["free", "pro"])  // by number or by text
if Terminal::confirm("Delete 3 files?", false) { println("deleted") }
val key = Terminal::password("API key?")                     // not shown while typing
```

| 질문 | 결과 |
|---|---|
| `Terminal::ask(q)` | 비어 있지 않은 텍스트 |
| `Terminal::ask(q, preset)` | 입력한 텍스트 또는 `preset` |
| `Terminal::ask(q) { s -> ... }` | 블록이 내는 값. `null`이나 `IllegalArgumentException`이면 다시 묻습니다 |
| `Terminal::confirm(q)`, `Terminal::confirm(q, preset)` | `y`/`yes`/`n`/`no`에서 얻은 `Boolean` |
| `Terminal::choose(q, choices)`, `Terminal::choose(q, choices) { c -> label }` | 선택지 가운데 하나 |
| `Terminal::password(q)` | 입력한 그대로의 텍스트 |

- 질문과 진행 상황은 표준 오류로 나가므로 `tool > out.txt`에는 결과만 남습니다.
- 파이프에서도 동작합니다: `yes | tool`. 입력이 끝나면 미리 정한 답이 있는 질문은 그 답을 씁니다. 나머지는 `UncheckedIOException`을 던집니다.
- 입력이나 출력이 파이프 또는 파일이면 `Terminal::isInteractive()`는 false입니다.

<!-- en: 9351fd6a07 -->
### 색

```onion
println(Terminal::green("ok") + " " + Terminal::bold("3 files") + " " + Terminal::gray("(1.2 s)"))
println(Text::table([[Terminal::red("failed"), "2"], [Terminal::green("passed"), "40"]]))   // columns still line up
```

- `Terminal::red`, `Terminal::green`, `Terminal::yellow`, `Terminal::blue`, `Terminal::magenta`, `Terminal::cyan`, `Terminal::gray`, `Terminal::bold`, `Terminal::dim`, `Terminal::underline`는 어떤 값이든 받아 `String`을 돌려줍니다.
- 터미널에서만 색을 입힙니다. `NO_COLOR=1`은 색을 끄고, `FORCE_COLOR=1`은 파이프에서도 색을 켭니다.
- `Terminal::useColor(false)`는 직접 만든 `--no-color` 플래그에 쓰고, `Terminal::useColor(null)`은 다시 환경에 따르게 합니다. `Terminal::usesColor()`는 현재 색을 쓰는지 알려 줍니다.
- `Terminal::plain(text)`는 색을 다시 없앱니다.

<!-- en: 6a4e21f2b6 -->
### 진행 상황

```onion
val files = ["a.txt", "b.txt"]
Terminal::progress("Copying", files) { f -> Thread::sleep(10L) }

try (val bar = Terminal::progress("Fetching", files.size)) {
  files.parallelMap(8) { f -> bar.step(); f.length() }
  bar.println("all fetched")              // a line above the bar
}
```

`Terminal::progress`는 남은 시간이 표시되는 막대를 그립니다. CI처럼 터미널이 없으면 아무것도 그리지 않습니다. 여러 스레드가 `step()`이나 `step(n)`을 호출할 수 있습니다. `done()`은 지금까지의 개수입니다.

<!-- en: 3ab4d7333a -->
## System 모듈

Java의 `System` 클래스를 통해 시스템 수준의 기능을 씁니다.

<!-- en: 22479f92d5 -->
### System::out

표준 출력 스트림입니다.

```onion
System::out.println("Direct system output")
System::out.print("No newline")
```

<!-- en: 0382e99349 -->
### System::in

표준 입력 스트림입니다.

```onion
import {
  java.io.BufferedReader;
  java.io.InputStreamReader;
}

val reader: BufferedReader = new BufferedReader(
  new InputStreamReader(System::in)
)
```

<!-- en: d7aee0d3a2 -->
### System::currentTimeMillis

현재 시각을 밀리초로 얻습니다.

```onion
val time: Long = System::currentTimeMillis()
IO::println("Current time: " + time)
```

<!-- en: 0aec2e9e43 -->
### System::getProperty

시스템 속성을 얻습니다.

```onion
val os: String = System::getProperty("os.name")
val user: String = System::getProperty("user.name")
val home: String = System::getProperty("user.home")
```

<!-- en: 9be5228b6f -->
### System::exit

프로그램을 종료합니다.

```onion
System::exit(0)  // Success
System::exit(1)  // Error
```

<!-- en: 3574ea9dc5 -->
## Math 모듈

Java의 `Math` 클래스를 통한 수학 연산입니다.

<!-- en: b89dd99611 -->
### Math::random

0.0과 1.0 사이의 난수를 만듭니다.

```onion
val r: Double = Math::random()
val randomInt: Int = (Math::random() * 100) as Int
```

<!-- en: 9f62a0c5e7 -->
### Math::sqrt

제곱근입니다.

```onion
val result: Double = Math::sqrt(16.0)  // 4.0
```

<!-- en: 57f8e9631d -->
### Math::pow

거듭제곱입니다.

```onion
val result: Double = Math::pow(2.0, 3.0)  // 8.0
```

<!-- en: 2829065d3a -->
### Math::abs

절댓값입니다.

```onion
val abs1: Int = Math::abs(-10)     // 10
val abs2: Double = Math::abs(-3.14)  // 3.14
```

<!-- en: 26e83fdde1 -->
### Math::max / Math::min

최댓값과 최솟값입니다.

```onion
val max: Int = Math::max(10, 20)    // 20
val min: Int = Math::min(10, 20)    // 10
```

<!-- en: ba671f31a5 -->
### Math::floor / Math::ceil / Math::round

반올림 함수입니다.

```onion
val floor: Double = Math::floor(3.7)  // 3.0
val ceil: Double = Math::ceil(3.2)    // 4.0
val round: Long = Math::round(3.5)    // 4
```

<!-- en: 6efee13ef6 -->
### Math::sin / Math::cos / Math::tan

삼각 함수입니다(라디안).

```onion
val sine: Double = Math::sin(Math::PI / 2)    // 1.0
val cosine: Double = Math::cos(0.0)           // 1.0
val tangent: Double = Math::tan(Math::PI / 4) // 1.0
```

<!-- en: 8c5fb05fb7 -->
### Math 상수

```onion
val pi: Double = Math::PI       // 3.14159...
val e: Double = Math::E         // 2.71828...
```

<!-- en: afc061556d -->
## 숫자 메서드 {: #number-methods }

`Int`, `Long`, `Double`는 자주 쓰는 산술 연산을 메서드로 제공하므로 체인으로 쓸 수 있습니다.

```onion
(-3).abs()              // 3
10.max(3)               // 10, also min
120.clamp(0, 100)       // 100, the nearest value of the range
2.pow(10)               // 1024, an Int
255.toRadix(16)         // "ff"; the other way is "ff".toInt(16)
12.gcd(18)              // 6, the greatest common divisor
2.345.round(2)          // 2.35, a half away from zero
2.5.round()             // 3, a Long
2.0.sqrt()              // 1.4142135623730951, also floor, ceil, pow
2.9.toInt()             // 2, also toLong, toDouble
```

- `Int`나 `Long`의 `abs`와 `pow`는 결과가 타입에 들어가지 않으면 `ArithmeticException`을 던집니다.
- 두 타입 사이의 `min`과 `max`는 더 넓은 타입을 돌려줍니다. `5.max(2.5)`는 `Double`입니다.
- `-3.abs()`는 `-(3.abs())`입니다. 음수 리터럴은 괄호로 감싸세요.
- `toInt`와 `toLong`은 소수부를 버리고, 타입이 값을 담을 수 없으면 `ArithmeticException`을 던집니다. `(n as Int)`는 예외를 던지지 않고 가장 가까운 값이나 넘쳐서 돌아온 값을 줍니다.
- 금액에는 `BigDecimal`을 쓰세요. `round(2)`의 결과도 여전히 이진 `Double`입니다.

<!-- en: dc00fb8fd5 -->
## OnionMath 모듈

JDK의 `Math`와는 다른 `onion.*` 수치 모듈입니다. 쌍곡선 함수, 안전한 반올림과 범위 제한, 무작위 `Double`을 제공합니다. 범위 안의 무작위 `Int`에는 `Rand::nextInt(min, max)`를 쓰세요. 표준 라이브러리의 나머지와 마찬가지로 기본으로 임포트되므로 따로 임포트할 필요가 없습니다.

<!-- en: c582da3262 -->
### OnionMath::sin / OnionMath::cos / OnionMath::tan / OnionMath::asin / OnionMath::acos / OnionMath::atan / OnionMath::atan2

삼각 함수와 역삼각 함수입니다(라디안).

```onion
val sine: Double = OnionMath::sin(OnionMath::PI / 2)     // 1.0
val angle: Double = OnionMath::atan2(1.0, 1.0)           // pi/4
```

<!-- en: ffb5ceb401 -->
### OnionMath::sinh / OnionMath::cosh / OnionMath::tanh

쌍곡선 함수입니다.

```onion
val h: Double = OnionMath::sinh(1.0)
```

<!-- en: 535e2ac67c -->
### OnionMath::exp / OnionMath::log / OnionMath::log10

지수와 로그입니다.

```onion
val e2: Double = OnionMath::exp(1.0)     // e
val l: Double = OnionMath::log(OnionMath::E)   // 1.0
val l10: Double = OnionMath::log10(100.0)      // 2.0
```

<!-- en: 5daa5fdadd -->
### OnionMath::pow / OnionMath::sqrt / OnionMath::cbrt

거듭제곱과 근입니다.

```onion
val cube: Double = OnionMath::pow(2.0, 3.0)  // 8.0
val root: Double = OnionMath::sqrt(16.0)     // 4.0
val croot: Double = OnionMath::cbrt(27.0)    // 3.0
```

<!-- en: 823bd1e65e -->
### OnionMath::abs / OnionMath::absFloat / OnionMath::absInt / OnionMath::absLong

기본 타입별 절댓값입니다.

```onion
val a1: Double = OnionMath::abs(-3.14)
val a2: Int = OnionMath::absInt(-10)      // 10
val a3: Long = OnionMath::absLong(-10L)   // 10
```

<!-- en: 49afda629a -->
### OnionMath::min / OnionMath::minInt / OnionMath::minLong / OnionMath::max / OnionMath::maxInt / OnionMath::maxLong

기본 타입별 최솟값과 최댓값입니다.

```onion
val lo: Int = OnionMath::minInt(10, 20)   // 10
val hi: Int = OnionMath::maxInt(10, 20)   // 20
```

<!-- en: b06231bf12 -->
### OnionMath::floor / OnionMath::ceil / OnionMath::round / OnionMath::roundFloat

반올림 함수입니다.

```onion
val f: Double = OnionMath::floor(3.7)     // 3.0
val c: Double = OnionMath::ceil(3.2)      // 4.0
val r: Long = OnionMath::round(3.5)       // 4
val rf: Int = OnionMath::roundFloat(3.5f) // 4
```

<!-- en: 688d0a61ab -->
### OnionMath::random

무작위 `Double`이며, 효과 검사기는 이를 `Rand` 효과로 기록합니다. 범위 안의 무작위 `Int`에는 아래의 `Rand::nextInt(min, max)`를 쓰세요. 그 `max`는 포함되지 않습니다.

```onion
val r: Double = OnionMath::random()          // [0.0, 1.0)
val n: Int = Rand::nextInt(1, 11)            // 1 to 10
```

<!-- en: 09882c8a58 -->
### OnionMath::signum / OnionMath::signumFloat

수의 부호입니다(`-1.0`, `0.0`, `1.0`).

```onion
val s: Double = OnionMath::signum(-5.0)   // -1.0
```

<!-- en: d6ff0e3f1b -->
### OnionMath::toRadians / OnionMath::toDegrees

각도 단위 변환입니다.

```onion
val rad: Double = OnionMath::toRadians(180.0)  // pi
val deg: Double = OnionMath::toDegrees(OnionMath::PI)  // 180.0
```

<!-- en: e6af130688 -->
### OnionMath::clamp / OnionMath::clampInt

값을 범위 안으로 제한합니다.

```onion
val c1: Double = OnionMath::clamp(15.0, 0.0, 10.0)  // 10.0
val c2: Int = OnionMath::clampInt(-5, 0, 10)        // 0
```

경계가 뒤바뀌면(`min > max`) `IllegalArgumentException`을 던집니다.

<!-- en: deff618c53 -->
### OnionMath::hypot

중간 계산에서 오버플로나 언더플로가 없는 빗변의 길이입니다.

```onion
val h: Double = OnionMath::hypot(3.0, 4.0)  // 5.0
```

<!-- en: 7281490c57 -->
### OnionMath 상수

```onion
val pi: Double = OnionMath::PI  // 3.14159...
val e: Double = OnionMath::E    // 2.71828...
```

<!-- en: 8828aa5fd1 -->
## Origin

텍스트 안의 한 위치입니다(`onion.Origin`). 오류가 어디에서 났는지 알려 줄 수 있게 합니다.

- `source`는 파일 경로, URL, `"<stdin>"` 등 어떤 텍스트든 됩니다.
- 줄과 열은 1부터 시작합니다. 열이 `0`이면 줄만 안다는 뜻입니다.

```onion
import { onion.Origin; }

val o = Origin::at("access.log", 12, 5)
println(o.describe())          // access.log:12:5

val lineOnly = Origin::atLine("data.json", 4)
println(lineOnly.describe())   // data.json:4
println(lineOnly.hasColumn())  // false
```

<!-- en: 1594158736 -->
### Origin::at / Origin::atLine / Origin::spanning

- `at(source, line, column)`: 한 문자
- `atLine(source, line)`: 열이 없는 한 줄
- `spanning(source, line, column, span)`: `span`개의 문자

<!-- en: bbffcf46bf -->
### origin.onLine / origin.inSource

텍스트를 한 줄씩 읽으면 위치는 그 줄 안의 것이 됩니다. `onLine`은 그것을 전체 텍스트에서의 줄로 바꾸고, `inSource`는 다른 소스로 바꿉니다.

```onion
Origin::at("log.txt", 1, 3).onLine(40).describe()   // log.txt:40:3
```

<!-- en: e36b7dfd41 -->
### origin.describe

`file:line:column`을 주고, 줄만 알 때는 `file:line`을 줍니다. 편집기에서 그 위치로 이동할 수 있습니다. `toString`도 같은 것을 줍니다.

<!-- en: 5cbb1dbc18 -->
## Pair

`onion.Pair[A, B]`는 각자 타입이 있는 두 값의 레코드입니다: `record Pair[A, B](first: A, second: B)`. `xs.zip(ys)`가 이것의 리스트를 돌려줍니다.

```onion
def minMax(xs: List[Int]): Pair[Int, Int] = new Pair(xs.min(), xs.max())

val (low, high) = minMax([3, 1, 2])
println(high - low)                              // 2

foreach (name, age) in ["Ann", "Bob"].zip([30, 25]) {
  println(name + " " + (age + 1))                // Ann 31, Bob 26
}
```

두 값에 각각 의미가 있다면, 이름을 붙인 레코드를 선언하세요.

<!-- en: 0c293c152f -->
## Outcome과 Defect

외부 데이터를 읽은 결과입니다. 값이거나, 읽을 수 없었던 **모든** 이유입니다. `Outcome[T]`는 값 또는 `Defect`(결함)의 리스트이고, `isOk()`와 `isBad()`가 어느 쪽인지 알려 줍니다.

`Defect`는 세 가지를 알려 줍니다.

- 텍스트의 어디인지: `origin()`. `hasOrigin()`이 true일 때 쓸 수 있음
- 값의 어디인지: `path()`
- 기대한 것과 실제로 있던 것

```onion
import { onion.Outcome; onion.Defect; onion.Origin; }

val d = Defect::at(Origin::atLine("config.json", 4), "port", "Int", "\"http\"")
println(d.describe())     // config.json:4: port: expected Int, found "http"
println(d.hasOrigin())    // true -- it knows where in config.json

val missing = Defect::of("name", "String", "absent")
println(missing.describe())     // name: expected String, found absent
println(missing.hasOrigin())    // false -- a missing key has no position to point at
```

<!-- en: e30da5af93 -->
### 왜 Result가 아닌가요?

`Result`는 첫 오류에서 멈춥니다. 레코드의 세 필드가 잘못되었으면 `Outcome`의 `zip`은 셋 모두를 보고합니다.

```
Ok(f)   zip Ok(x)   = Ok(f(x))
Bad(d1) zip Ok(_)   = Bad(d1)
Ok(_)   zip Bad(d2) = Bad(d2)
Bad(d1) zip Bad(d2) = Bad(d1 ++ d2)     <- the reason this type exists
```

```onion
val a: Outcome[JInteger] = Outcome::bad(Defect::of("x", "Int", "p"))
val b: Outcome[JInteger] = Outcome::bad(Defect::of("y", "Int", "q"))
println(a.zip(b) { p, q -> p + q }.defects().size)   // 2, not 1
```

다음 단계에 값이 필요할 수 있으므로 `bind`는 첫 오류에서 멈춥니다. `do[Outcome]`은 `bind`를 씁니다.

<!-- en: f3f7dd11e0 -->
### 여러 값 읽기

`all`은 모든 값을 주거나 모든 결함을 줍니다. 로그 파일처럼 잘 읽힌 값만으로도 쓸모가 있으면 `values`와 `defects`를 쓰세요.

```onion
val os: List[Outcome[JInteger]] =
  [Outcome::ok(1), Outcome::bad(Defect::of("a", "Int", "x")), Outcome::ok(3)]

println(Outcome::values(os).size)    // 2
println(Outcome::defects(os).size)   // 1
println(Outcome::all(os).isOk())     // false
```

<!-- en: d53554cffa -->
### 중첩된 읽기와 줄 단위 읽기의 위치

`under`는 모든 결함의 경로 앞에 접두어를 붙입니다. `onLine`은 한 줄 안의 위치를 전체 텍스트에서의 줄로 바꿉니다.

```onion
o.under("address")     // "city" becomes "address.city"
o.onLine(40)           // a defect at line 1 of a fragment becomes line 40 of the file
```

<!-- en: de35329e5b -->
## Shape

텍스트와 타입 있는 값의 대응입니다(`onion.Shape`). `Shape[T]`는 텍스트를 `T`로 읽고, 대부분의 shape는 다시 쓸 수도 있습니다. [가이드](../guide/shapes.md)는 처음부터 설명합니다.

```onion
import { onion.Shape; onion.Shapes; onion.Outcome; }

val r = pointShape.parse("3,4")
if r.isOk() { println(r.get()) }
println(pointShape.print(pt))
```

<!-- en: 4846e113ac -->
### 일부러 구분한 두 가지 법칙

```
L1  round-trip      parse(print(v)) == Ok(v)     guaranteed wherever print exists
L2  normalization   print(parse(t)) == t         false in general
```

두 번째 법칙은 자주 깨집니다. `"007"`은 올바른 `Int`이지만 `"7"`로 출력됩니다. 둘 다 지키는 shape를 *무손실*이라고 합니다.

<!-- en: 2979458d6c -->
### canPrint

`print`를 쓸 수 있는지 알려 줍니다. 그룹 사이에 `\s+`가 있는 정규식은 읽기만 할 수 있습니다. 공백을 쓰는 방법이 여러 가지이기 때문입니다.

<!-- en: 4a5b67dfc0 -->
### printable

`printable(v)`는 shape가 `v`를 써서 똑같이 다시 읽을 수 있는지 알려 줍니다. 기본적으로 모든 값이 가능합니다. 열보다 긴 이름처럼 안 되는 값이 있으면 재정의하세요.

빌드는 `printable`이 받아들이는 표본 값을 시험합니다. 똑같이 다시 읽히지 않는 값은 **E0114**입니다.

<!-- en: 9ea621455a -->
### describe

`describe()`는 shape가 무엇을 읽는지 `re"\d+-\d+"`처럼 알려 줍니다. 오류 메시지는 이것으로 shape를 가리킵니다.

<!-- en: 9fab0260a2 -->
### 구성 요소의 실패는 쌓입니다

`"abc,def"`에서 `Int` 구성 요소 두 개를 읽으면 첫 번째만이 아니라 **두 개**의 결함을 보고합니다.

<!-- en: 4ec23a3029 -->
### 무손실 shape와 렌즈

무손실 shape는 파일의 값 하나를 바꾸고 나머지 바이트는 모두 그대로 둡니다. `isLossless()`가 무손실인지 알려 줍니다.

```onion
val r   = file"app.conf".readLossless(configShape).get()
val out = r.edit { v -> v.copy(port = 9090) }.render()
// diff app.conf out  ->  one changed line
```

| 호출 | 결과 |
|---|---|
| `shape.parseLossless(text)` | `Lossless[T]`: 값과, 그 주위의 `Residue`(주석, 공백, 키의 순서) |
| `r.value()`, `r.residue()` | 두 부분 |
| `r.withValue(v)`, `r.edit { v -> ... }` | 다른 값으로 바꾼 것 |
| `r.render()` | 다시 텍스트로. 바꾼 곳만 새로 씀 |
| `shape.printLossless(value, residue)` | 이 둘로 만든 텍스트. residue는 같은 shape에서 나온 것이어야 함 |

파일 맨 앞의 바이트 순서 표시(BOM)도 유지됩니다.

`Shapes::config`와 `Shapes::yaml`은 `shape name = config`와 `shape name = yaml` 뒤에 있는 무손실 shape를 만듭니다. `Shapes::regex`와 `Shapes::json`은 `shape name = re"..."`와 `shape name = json` 뒤에 있는 shape를 만듭니다.

`config` 텍스트는 한 줄에 `key = value` 하나입니다.

- 첫 번째 `=`이 줄을 나눕니다. 그 주위의 공백은 자유롭고, 빈 줄은 무시합니다.
- `#`으로 시작하는 줄은 주석입니다. 값 뒤에는 주석을 쓸 수 없습니다. `host = a.com  # main`은 `host`를 `"a.com  # main"`으로 읽습니다.
- 값의 앞뒤 공백은 없앱니다. 큰따옴표로 감싸면 공백이 남습니다: `name = "  padded  "`. 따옴표 안에서는 `\"`와 `\\`만 이스케이프이므로 `\n`은 두 문자 그대로입니다.
- `print`는 앞뒤에 공백이 있거나 `"`로 시작하는 텍스트에만 따옴표를 붙입니다.
- 닫는 `"`가 없거나 안에 이스케이프하지 않은 `"`가 있는 값은 `Defect`입니다.

<!-- en: 20c2177991 -->
### 구조화된 JSON과 JSON Schema

json shape의 구성 요소로는 다음을 쓸 수 있습니다.

- 스칼라, enum, `java.time` 값, `BigDecimal`, `BigInteger`, `UUID`, `URI`
- json shape를 선언한 레코드
- 이들의 `List[T]`나 `Map[String, T]`
- 이 모두의 `T?`: 키가 없거나 `null`이어도 됨

안쪽의 결함에는 `actions[2].owner` 같은 경로가 있습니다.

`jsonSchema()`는 json shape의 JSON Schema를 텍스트로 줍니다. LLM의 구조화된 출력에 맞습니다. 객체는 정해진 키만 받고, `required`에는 `T?`도 아니고 기본값도 없는 구성 요소가 모두 들어갑니다.

```onion
val schema = Json::parse(summaryShape.jsonSchema())   // embed in a request body
```

- `hasJsonSchema()`는 json shape에서만 true입니다. 다른 shape의 `jsonSchema()`는 `UnsupportedOperationException`을 던집니다.
- `shape.describe("owner", "Who does it")`은 스키마에 구성 요소 하나의 설명을 더합니다. shape에 없는 이름은 `IllegalArgumentException`입니다.
- `Shapes::ofClass(type)`은 클래스가 선언한 shape나, enum과 날짜 등의 내장 shape를 줍니다.
- `Shapes::json(names, tags, nested, build, explode)`는 레코드 없이 shape를 만듭니다. 컴파일러가 씁니다.

<!-- en: 5e3c5fd15e -->
### 결합 메서드

| 호출 | 결과 |
|---|---|
| `shape.eachLine(text)` | 좋든 나쁘든 줄마다 `Outcome[T]` 하나. `Outcome::values`와 `Outcome::defects`로 나눔 |
| `shape.lines()` | 한 줄에 값 하나인 `Shape[List[T]]`. 한 줄이라도 잘못되면 실패 |
| `shape.sepBy(separator)` | 구분자 사이에 있는 값의 `Shape[List[T]]`. 값 하나라도 잘못되면 실패 |
| `shape.list()` | JSON 배열의 `Shape[List[T]]`. json shape에만 있음 |
| `shape.xmap(forward, backward)` | 양방향의 함수로 만드는 다른 타입의 shape |
| `shape.orElse(other)` | 이 shape가 실패하면 `other`로 읽고, 쓸 때는 이 shape를 씀 |

<!-- en: adffaadfc7 -->
## Scalars 모듈

숫자와 불리언을 엄격하게 읽습니다(`onion.Scalars`). Onion이 `from re"..."`와 `shape`를 위해 만드는 파서가 씁니다.

<!-- en: 84b77bd3ee -->
### 왜 `Boolean::parseBoolean`이 아닌가요?

`Boolean::parseBoolean`은 `"yes"`와 `"1"`을 포함해 `"true"`가 아닌 모든 것을 `false`로 바꿉니다. `Scalars::toBoolean`은 대신 예외를 던집니다.

```onion
Scalars::toBoolean("TRUE")     // true
Scalars::toBoolean("false")    // false
Scalars::toBoolean("yes")      // throws IllegalArgumentException
Scalars::isBoolean("yes")      // false -- check before you call toBoolean
```

<!-- en: 4fe91e5b29 -->
### Scalars::read

태그가 가리키는 타입으로 텍스트를 읽습니다. 태그는 `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`입니다. 잘못된 텍스트는 예외가 아니라 `Defect`가 됩니다.

```onion
import { onion.Scalars; onion.Outcome; }

val port: Outcome[Object] = Scalars::read("Int", "8080", null, "port")
println(port.get())                                    // 8080

val bad: Outcome[Object] = Scalars::read("Int", "http", null, "port")
println(bad.defects().get(0).describe())                // port: expected Int, found http
```

세 번째 인수는 텍스트의 `Origin` 또는 `null`입니다. 네 번째는 결함이 알려 주는 경로입니다.

<!-- en: 276dbd6898 -->
### Scalars::coerce

`Json`이나 `Yaml`에서 온 것처럼 이미 읽은 값에 같은 일을 합니다. 종류가 다른 값은 결함입니다.

```onion
Scalars::coerce("Int", 8080, null, "port")        // Outcome::ok(8080)
Scalars::coerce("Int", "8080", null, "port")      // Outcome::ok(8080) -- numeric string still parses
Scalars::coerce("Int", [1, 2], null, "port")      // a defect: expected Int, found an array
```

<!-- en: fb4e7c0cc6 -->
### Scalars::isStrictDecimal과 Scalars::integral

`read`와 `coerce`의 바탕이 되는 두 가지 검사입니다.

```onion
Scalars::isStrictDecimal("1.5e3")   // true: sign, digits, fraction, exponent
Scalars::isStrictDecimal("NaN")     // false, like "Infinity", "1.5f" and "0x1p3"
Scalars::integral(42, 0L, 255L)     // 42
Scalars::integral(42.5, 0L, 255L)   // null: not a whole number
Scalars::integral(300, 0L, 255L)    // null: outside the range
```

- `isStrictDecimal(text)`: 보통의 십진수나 과학적 표기법의 수면 true. `null`은 false입니다.
- `integral(n, min, max)`: `n`이 `[min, max]` 안의 정수면 `Long`으로 반환하고, 아니면 `null`입니다. 넘치거나 잘려서 다른 수가 되는 일은 없습니다.

<!-- en: 799dd66e80 -->
## 함수 인터페이스

람다와 클로저를 위한 내장 함수 타입입니다. 화살표로 씁니다: `Int -> Int`, `(Int, Int) -> Int`, `() -> Int`, null을 허용하면 `(Int -> Int)?`. Java에서는 `onion.Function0`부터 `Function10`까지의 인터페이스로 보입니다. 값은 `f.call(args)`를 줄인 `f(args)`로 호출할 수 있습니다.

<!-- en: 4f105d636d -->
### Function0

매개변수가 없는 함수:

```onion
val func: () -> Int = () -> { return 42; }
val result: Int = func()
```

<!-- en: c262a3065c -->
### Function1

매개변수가 하나인 함수:

```onion
val double: Int -> Int = (x: Int) -> { return x * 2; }
val result: Int = double(5)
```

<!-- en: cfe8a39d0b -->
### Function2

매개변수가 둘인 함수:

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val result: Int = add(3, 7)
```

<!-- en: ca6227d2c9 -->
### Function3부터 Function10까지

매개변수가 3~10개인 함수도 같은 방식입니다.

<!-- en: 774910e20e -->
## 래퍼 클래스

기본 타입에 대응하는 Java의 클래스이며, 이름이 `J`로 시작합니다.

<!-- en: 59ee7071bd -->
### JInteger

Integer 연산:

```onion
val i: Int = JInteger::parseInt("42")
val s: String = JInteger::toString(42)
val max: Int = JInteger::MAX_VALUE
val min: Int = JInteger::MIN_VALUE
```

<!-- en: 2b119dbffa -->
### JLong

Long 연산:

```onion
val l: Long = JLong::parseLong("1234567890")
val s: String = JLong::toString(1234567890L)
```

<!-- en: 0ac454b1e9 -->
### JDouble

Double 연산:

```onion
val d: Double = JDouble::parseDouble("3.14")
val s: String = JDouble::toString(3.14)
```

<!-- en: 99c111638e -->
### JBoolean

Boolean 연산:

```onion
val b: Boolean = JBoolean::parseBoolean("true")
val s: String = JBoolean::toString(true)
```

<!-- en: 019b45d330 -->
## 자주 쓰는 Java 클래스

자주 쓰이는 Java 표준 라이브러리의 클래스입니다.

<!-- en: cd55abbab6 -->
### String

문자열 연산(가져오기 없이 사용 가능):

```onion
val text: String = "Hello, World!"
val upper: String = text.toUpperCase()
val lower: String = text.toLowerCase()
val length: Int = text.length()
val sub: String = text.substring(0, 5)
val contains: Boolean = text.contains("World")
val starts: Boolean = text.startsWith("Hello")
val ends: Boolean = text.endsWith("!")
val first: Char = text[0]            // the character at an index
foreach c in text { print(c) }       // walks the characters
```

<!-- en: d88112b478 -->
### StringBuilder

문자열을 효율적으로 만들기:

```onion
import { java.lang.StringBuilder; }

val builder: StringBuilder = new StringBuilder()
builder.append("Hello")
builder.append(" ")
builder.append("World")
val result: String = builder.toString()
```

<!-- en: 58f7c59c99 -->
### ArrayList

동적 배열:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]
list.add("First")
list << "Second"  // Using << operator
val size: Int = list.size()
val item: Object = list.get(0)
list.remove(0)
val empty: Boolean = list.isEmpty()
```

<!-- en: 7a23a7504c -->
### HashMap

키-값 맵:

```onion
import { java.util.HashMap; }

val map: HashMap[String, String] = new HashMap[String, String]
map.put("key1", "value1")
map.put("key2", "value2")
val value: Object = map.get("key1")
val has: Boolean = map.containsKey("key1")
val size: Int = map.size()
```

<!-- en: f4f635fdd3 -->
### File

파일 작업:

```onion
import { java.io.File; }

val file: File = new File("data.txt")
val exists: Boolean = file.exists()
val isFile: Boolean = file.isFile()
val isDir: Boolean = file.isDirectory()
val name: String = file.getName()
val path: String = file.getPath()
val length: Long = file.length()
```

<!-- en: 327916afe8 -->
### BufferedReader

텍스트 읽기:

```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

val reader: BufferedReader = new BufferedReader(
  new FileReader("file.txt")
)

var line: String? = null
while (line = reader.readLine()) != null {
  IO::println(line)
}

reader.close()
```

<!-- en: 4ececc4c8f -->
### BufferedWriter

텍스트 쓰기:

```onion
import {
  java.io.BufferedWriter;
  java.io.FileWriter;
}

val writer: BufferedWriter = new BufferedWriter(
  new FileWriter("output.txt")
)

writer.write("Hello, World!")
writer.newLine()
writer.close()
```

<!-- en: 9a75f1a219 -->
## Range

범위 리터럴 `a..b`(끝 포함)와 `a..<b`(끝 제외) 뒤에 있는 런타임 타입인 `onion.Range`입니다. `Iterable[Int]`이므로 `foreach`에서 바로 쓸 수 있고 [`Iterable` 메서드](#iterable-methods)도 쓸 수 있습니다. 자체 멤버도 몇 개 있습니다.

```onion
val r = 2..5                 // Range(2..<6), inclusive endpoint folded in
r.start()                    // 2, the first value
r.endExclusive()             // 6, one past the last value (works the same for a..<b)
r.isEmpty()                  // false
r.size()                     // 4
r.contains(3)                // true
r.contains(9)                // false
r.toString()                 // "Range(2..<6)"; empty ranges print "Range(empty)"

foreach i: Int in r { IO::println(i) }   // 2 3 4 5

val evens = (1..10).filter { x -> x % 2 == 0 }   // a List[Int]: [2, 4, 6, 8, 10]
evens.size                   // 5
```

<!-- en: 50f8371691 -->
### 다른 값의 범위

양 끝이 모두 `Int`가 아니면 `onion.Interval`의 클래스가 됩니다.

| 작성한 것 | 타입 | `foreach`에서 |
|---|---|---|
| `1L..n`(`Long`과 함께 쓴 `Int`는 넓혀집니다) | `Interval.Longs` | 가능 |
| `'a'..'z'` | `Interval.Chars` | 가능 |
| `from..to`, `LocalDate` 두 개 | `Interval.Days` | 가능, 하루씩 |
| `0.0..<1.0` | `Interval.Doubles` | 불가능 |
| 그 밖의 `Comparable` 값 두 개 | `Interval[T]` | 불가능 |

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 01-31, 02-01
(from..<from.plusDays(15)).step(7)      // once a week: a List of 01-30, 02-06, 02-13
(from..<from.plusDays(15)).size         // 15
0.5 in 0.0..<1.0                        // true
"m" in "a".."n"                         // true: any Comparable
```

- 모두 `start()`, `end()`, `isInclusive()`, `isEmpty()`, 그리고 `in`이 호출하는 `contains(x)`를 가지고 있습니다.
- `foreach`에 쓸 수 있는 것에는 `size`, `step(n)`과 아래의 메서드도 있습니다.
- `1.."x"`처럼 양 끝 사이에 순서가 없으면 E0000입니다.
- 컴파일러는 이를 위해 `Interval::longs`, `Interval::doubles`, `Interval::chars`, `Interval::days`, `Interval::of`를 호출합니다. `Interval::of(a, b, true)`는 `a..b`이고, `false`이면 끝을 제외합니다.

<!-- en: a485820ff8 -->
## Lazy

`xs.lazy`는 `Iterable`의 값을, 다음 값이 필요할 때 하나씩 내놓습니다(`onion.Lazy`). 어떤 단계가 느리거나, 값이 많거나, 값에 끝이 없을 때 사용하세요.

```onion
val hit = (1..1000).lazy.map { id -> id * id }.find { n -> n > 50 }   // 64, after 8 steps
Lazy::iterate(1) { n -> n * 2 }.takeWhile { n -> n < 100 }.toList     // [1, 2, 4, 8, 16, 32, 64]
val fib = Lazy::iterate(new Pair(0, 1)) { (a, b) -> new Pair(b, a + b) }.map { (a, _) -> a }
fib.take(6).toList                                                    // [0, 1, 1, 2, 3, 5]

var page = 0
val rows = Lazy::generate { page++; if page > 3 { null } else { [page, page * 10] } }.flatMap { p -> p }
rows.toList                                                           // [1, 10, 2, 20, 3, 30]
```

- 다음 단계는 다른 `Lazy`를 돌려주며, 아직 아무 일도 하지 않습니다: `map`, `filter`, `filterNot`, `mapNotNull`, `flatMap`, `take`, `drop`, `takeWhile`, `dropWhile`, `distinct`, `chunked`, `zip`, `onEach`.
- `foreach`와 `Iterable`의 나머지 모든 메서드가 실제로 일을 하며, 매번 처음부터 시작합니다. `toList`는 결과를 보관합니다.
- `Lazy::iterate(first) { x -> next }`에는 끝이 없습니다. `Lazy::generate { ... }`는 첫 번째 `null`에서 끝납니다. `Lazy::of(xs)`는 `xs.lazy`와 같습니다.
- 끝이 없는 것에는 답이 있는 것만 요청하세요: `take(n)`, `find`, `first`, `any`. `toList`나 `sum`은 영원히 끝나지 않습니다.

<!-- en: cd2c65da63 -->
## Iterable 메서드

모든 `Iterable`에 있는 메서드입니다. 범위, `Deque`, `m.values()`, `List`, `Set`이 해당합니다. prelude에 Onion으로 작성되어 있으며 임포트가 필요 없습니다. 수신 객체는 `null`이면 안 됩니다. 이 메서드들은 `onion.Iterables` 클래스를 대체했습니다. [1.0으로 옮기기](../migration/pre-1.0.md)를 참고하세요.

```onion
val r = 1..5
r.toList()                                  // [1, 2, 3, 4, 5]; a new mutable List
r.map((x: Int) -> x * 2)                    // [2, 4, 6, 8, 10]; a new mutable List
r.filter((x: Int) -> x % 2 == 0)            // [2, 4]; a new mutable List
r.foldl(0, (acc: Int, x: Int) -> acc + x)   // 15; the start value when there are no elements
r.exists((x: Int) -> x > 4)                 // true if at least one element is accepted
r.forAll((x: Int) -> x > 0)                 // true if every element is accepted (true when empty)
```

- `foldl`은 왼쪽에서 오른쪽으로 진행합니다: `f(f(f(init, x1), x2), x3)`.
- `exists`와 `forAll`은 답을 정하는 첫 요소에서 멈춥니다.
- `filter`, `exists`, `forAll`에서 `null`을 반환하는 조건 함수는 `false`로 칩니다.
- 후행 람다도 쓸 수 있습니다: `r.map { x -> x * 2 }`, `r.foldl(0) { acc, x -> acc + x }`.

<!-- en: 02b1369ce9 -->
### 묶기, 정렬, 그 밖의 메서드

이름이 같은 `List` 메서드와 같은 일을 합니다. 수신 객체는 그대로입니다.

```onion
val r = 1..5
r.groupBy(x -> x % 2)                               // {1=[1, 3, 5], 0=[2, 4]}
r.groupBy(x -> x % 2, x -> x * 10)                  // {1=[10, 30, 50], 0=[20, 40]}; what each element adds
r.countBy(x -> x % 2)                               // {1=3, 0=2}
r.partition(x -> x > 3)                             // [[4, 5], [1, 2, 3]]
r.sortedBy(x -> -x)                                 // [5, 4, 3, 2, 1]
r.sortedByDescending(x -> x)                        // [5, 4, 3, 2, 1]
r.sortedWith((a, b) -> b - a)                       // [5, 4, 3, 2, 1]
r.maxBy(x -> x % 4)                                 // 3
r.minBy(x -> x % 4)                                 // 4
r.sumBy(x -> x * 2)                                 // 30
r.count(x -> x > 3)                                 // 2
r.find(x -> x > 3)                                  // 4
r.flatMap(x -> [x, x])                              // [1, 1, 2, 2, ...]
r.mapNotNull(x -> if x > 3 { x } else { null })     // [4, 5]
r.associateBy(x -> "k" + x)                         // {k1=1, k2=2, ...}
r.associateWith(x -> x * x)                         // {1=1, 2=4, ...}
r.toMap(x -> new Pair(x, x * x))                    // {1=1, 2=4, ...}
r.join(", ")                                        // "1, 2, 3, 4, 5"
r.reduce((a, b) -> a * b)                           // 120
r.fold(100, (a, x) -> a + x)                        // 115; the same as foldl
r.first()                                           // 1
r.last()                                            // 5
r.take(2)                                           // [1, 2]
r.drop(2)                                           // [3, 4, 5]
r.takeLast(2)                                       // [4, 5]
r.dropLast(2)                                       // [1, 2, 3]
r.scan(0, (a, x) -> a + x)                          // [0, 1, 3, 6, 10, 15]
r.takeWhile(x -> x < 3)                             // [1, 2]
r.dropWhile(x -> x < 3)                             // [3, 4, 5]
r.chunked(2)                                        // [[1, 2], [3, 4], [5]]
r.windowed(4)                                       // [[1, 2, 3, 4], [2, 3, 4, 5]]
r.windowed(3, 2)                                    // [[1, 2, 3], [3, 4, 5]]; each window starts 2 later
r.zipWithNext((a, b) -> b - a)                      // [1, 1, 1, 1]; without a function, pairs of neighbours
r.splitAt(2)                                        // Pair([1, 2], [3, 4, 5])
r.zip(["a", "b"]).size                              // 2 pairs: Pair(1, a), Pair(2, b)
r.zip(["a", "b"], (n, s) -> s + n)                  // [a1, b2]
r.withIndex()                                       // {0=1, 1=2, ...}
r.mapIndexed((i, x) -> i * x)                       // [0, 2, 6, 12, 20]
r.forEachIndexed((i, x) -> println(i + ": " + x))
r.onEach(x -> println(x))                           // calls the function, then gives the elements on
r.indexOfFirst(x -> x > 3)                          // 3
r.lazy()                                            // the same values, one at a time: see Lazy above
r.indexOfLast(x -> x < 3)                           // 1; -1 when no element is accepted
r.findLast(x -> x < 3)                              // 2; null when no element is accepted
r.reverse()                                         // [5, 4, 3, 2, 1]
r.reversed()                                        // the same; works on Java 17 too
r.filterIsInstance(Circle::class)                   // the elements that are a Circle, as a List[Circle]
r.distinct()                                        // [1, 2, 3, 4, 5]
r.distinctBy(x -> x % 2)                            // [1, 2]; the first element for each key
r.parallelMap(x -> x * x)                           // [1, 4, 9, 16, 25]; as map, several at a time
r.filterNot(x -> x > 3)                             // [1, 2, 3]
r.chunkWhile((a, b) -> b % 3 != 0)                  // [[1, 2], [3, 4, 5]]; a new list starts where it is false
r.combinations(2)                                   // [[1, 2], [1, 3], ...]; each way to choose 2, 10 in all
r.permutations()                                    // each order of the elements; n! lists, so for a few elements only
r.maxOf(x -> x * 2)                                 // 10; the value, where maxBy gives the element
r.minOf(x -> x * 2)                                 // 2; null when there are no elements, as for maxOf
r.toSet()                                           // the elements as a Set
r.any(x -> x > 4)                                   // true; the same as exists
r.all(x -> x > 4)                                   // false; the same as forAll
r.none(x -> x > 9)                                  // true
r.averageBy(x -> x * 2)                             // 6.0
r.mkString("-")                                     // "1-2-3-4-5"
r.contains(3)                                       // true
r.isEmpty()                                         // false
r.isNotEmpty()                                      // true
```

여기서 `maxBy`, `minBy`, `find`, `first`, `last`, `reduce`는 `T?`를 반환하며, 그런 요소가 없으면 null입니다. `take`, `takeWhile`, `first`는 필요한 만큼만 읽습니다.

자연스러운 순서가 있는 요소는 정렬할 수 있고, 숫자는 평균을 구할 수 있습니다. 요소가 없으면 `min`과 `max`는 `NoSuchElementException`을 던지고 `average`는 `0.0`입니다.

```onion
val r = 1..5
r.sorted()              // [1, 2, 3, 4, 5]
r.sortedDescending()    // [5, 4, 3, 2, 1]
r.min()                 // 1
r.max()                 // 5
r.minOrNull()           // 1
r.maxOrNull()           // 5
r.isSorted()            // true; false when an element is greater than the next
r.average()             // 3.0
```

null일 수 있는 요소와 표의 행:

```onion
val found: List[Int?] = [1, null, 3]
val known: List[Int] = found.filterNotNull()    // [1, 3]
[[1, 2], [3, 4]].transpose()                    // [[1, 3], [2, 4]]; rows of different lengths throw
```

<!-- en: 649832d2be -->
### List나 Set의 `map`, `filter`, `toList`

`List`와 `Set`에는 자체 `map`, `filter`, `toList`가 있습니다. 어느 것이 불리는지는 수신 객체의 선언된 타입에 따라 정해집니다.

| 선언된 타입 | `map`, `filter` | `toList` |
|---------------|-----------------|----------|
| `Set`, `HashSet`, `TreeSet` 등의 Set 클래스 | 새 `Set` | 새 `List` |
| 그 밖의 모든 타입: `List`, `ArrayList`, `Range`, `ArrayDeque`, `Iterable` 등 | 새 `List` | 새 `List` |

<!-- en: e20263a5ab -->
### 컬렉션 메서드는 변경할 수 있는 새 컬렉션을 반환합니다

값에 대해 호출하는 모든 컬렉션 메서드가 그렇습니다: `xs.take(2)`, `m.keys()`, `s.union(t)`. 수신 객체는 절대 바뀌지 않습니다. 중첩된 결과(`groupBy`, `partition`, `zip`, `chunked`)도 새것이며 변경할 수 있습니다.

```onion
val xs: List[Int] = [1, 2, 3]
val ys = xs.map { x -> x * 2 }
ys.add(8)                           // ys is [2, 4, 6, 8]; xs is unchanged
```

- **Java 자체의 불변 팩토리는 예외입니다.** 그것이 반환한 컬렉션은 변경할 수 없습니다.
- **읽기 전용 결과가 필요하면** 감싸세요: `java.util.Collections::unmodifiableList(xs.take(2))`.

`exists`, `forAll`, `foldl`은 어떤 수신 객체에서든 같습니다.

<!-- en: d371f72d27 -->
### `fold`, `reduce`, `foldl`은 넘겨준 값에서 시작합니다

`xs.fold(init, f)`, `xs.reduce(init, f)`, `foldl`의 결과는 시작 값이거나 `f`가 반환한 값입니다. 시작 값이 null이 아닌 기본 타입이고 람다가 기본 타입만 반환하면 결과는 null이 아니므로, `Int`에 대입해도 `[W0015]`가 나오지 않습니다.

```onion
val total: Int = xs.fold(0) { a, b -> a + b }        // no warning
val t: Int = keys.fold(0) { a, k -> m.get(k) }      // [W0015]: Map.get can return null
```

`null`을 반환하는 람다에는 여전히 `[W0012]`가 나오고, null이 가능한 초깃값(`Int?`)은 여전히 `E0070`입니다. `m.get(k)` 같은 Java 값을 반환하는 람다, 람다가 아닌 함수 값, `Objects::requireNonNullElse` 같은 다른 제네릭 정적 메서드에는 `[W0015]`가 그대로 나옵니다.

<!-- en: d9ec230867 -->
### List 정렬

```onion
val xs: List[Int] = [3, 1, 2]
xs.sort()                             // [1, 2, 3]; a new mutable List, xs is unchanged
xs.sort((a, b) -> b - a)              // xs is now [3, 2, 1]: java.util.List's own method, in place
val ys = xs.sort((a, b) -> a - b)     // [E0000]: that method returns void
```

- `xs.sort()`는 요소의 자연스러운 순서를 씁니다. 요소는 `Comparable`이어야 하며, `[new Object()].sort()`는 컴파일 오류입니다.
- 키로 정렬한 사본이 필요하면 `xs.sortedBy { x -> key }`를 쓰세요.

<!-- en: 6106aa0628 -->
## Option 모듈

`onion.Option`이 제공합니다.

- `Option::some(value)` / `Option::none()` / `Option::of(value)`
- `opt.isDefined()` / `opt.isEmpty()` / `opt.get()`: `get()`은 `None`에서 `NoSuchElementException`을 던집니다
- `opt.getOrElse(defaultValue)` / `opt.orElseGet(() -> default)` / `opt.orNull()`
- `opt.orElseThrow()` / `opt.orElseThrow(() -> customException)`
- `opt.orElse(otherOption)`
- `opt.map(f)` / `opt.flatMap(f)` / `opt.filter(predicate)` / `opt.forEach(action)`
- `opt.contains(value)` / `opt.exists(predicate)`
- `opt.fold(() -> ifEmpty, v -> ifPresent)`: 하나의 값으로 만듭니다
- `opt.toList()`: 요소가 없거나 하나인 리스트

<!-- en: 49fd21b570 -->
## Result 모듈

`onion.Result`가 제공합니다.

- `Result::ok(value)` / `Result::err(error)`
- `Result::ofNullable(value, errorIfNull)` / `Result::trying(operation)`
- `Result::all(results)`: 모든 값을 순서대로 담은 `Ok`, 또는 첫 번째 `Err`: `Result::all(lines.map(parse))`
- `res.isOk()` / `res.isErr()` / `res.get()` / `res.getError()`: `get()`은 `Err`에서, `getError()`는 `Ok`에서 예외를 던집니다
- `res.map(f)` / `res.mapError(f)` / `res.flatMap(f)` / `res.toOption()`
- `res.getOrElse(default)` / `res.orElseGet(() -> default)` / `res.orNull()`
- `res.getOrThrow()` / `res.getOrThrow(e -> customException)`: 오류를 던지거나(`Throwable`이 아니면 감싸서) 변환한 예외를 던집니다
- `res.forEach(action)` / `res.forEachError(action)`
- `res.fold(e -> ifErr, v -> ifOk)`: 하나의 값으로 만듭니다
- `res.recover(e -> value)` / `res.recoverWith(e -> otherResult)`: `Err`에서 복구합니다
- `res.exists(predicate)` / `res.toList()`
- 경우별로 매칭합니다. `case o: Result.Ok` / `case e: Result.Err`로 받고 `o.value()` / `e.error()`를 쓰면, 매칭하는 값의 타입 인수가 그대로 적용됩니다. 두 case가 모두 있는 `match`는 빠짐없는 것으로 인정됩니다([중첩된 Java 타입 매칭](../guide/control-flow.md#matching-nested-java-types) 참고). `Option.Some`/`Option.None`과 `Outcome.Ok`/`Outcome.Bad`도 같은 방식입니다.

<!-- en: fd906bcfc4 -->
## Future 모듈

`onion.Future`가 제공하며, 비동기 계산을 나타냅니다.

<!-- en: 53885aa99e -->
### Future 만들기

```onion
// Already completed with a value
val done: Future[Int] = Future::successful(42)

// Already failed
val fail: Future[Int] = Future::failed(new RuntimeException("error"))

// Run async on background thread
val async: Future[String] = Future::async { compute() }

// Async with exception handling
val safe: Future[Int] = Future::asyncThrowing {
  riskyOperation()
}

// Delay
val delayed: Future[Void] = Future::delay(1000L)  // 1 second
```

지연 시간이 0이거나 음수이면 바로 완료되므로, 기한이 지난 뒤에도 `Future::delay(deadline - Timing::millis())`는 안전합니다.

**Java 21 이상에서는 `Future::async`의 작업마다 가상 스레드가 있습니다.** 수만 개의 작업이 동시에 기다릴 수 있고, 작업이 자신이 시작한 다른 작업을 `await`해도 됩니다.

- Java 21 이전에는 작업들이 코어당 하나인 스레드를 함께 씁니다. 그런 환경에서는 서로를 기다리는 작업을 적게 두거나 `Concurrent::pool`을 쓰세요.
- `ONION_JAVA_OPTS=-Donion.future.virtualThreads=false`를 쓰면 공유 스레드로 돌아갑니다.
- `Future::delay`는 어느 버전에서든 기다리는 동안 스레드를 차지하지 않습니다.

<!-- en: b949229f49 -->
### 변환 메서드

```onion
val f: Future[Int] = Future::successful(10)

// Transform the value
f.map((x: Int) -> { return x * 2; })  // Future[Int] = 20

// Chain async operations
f.flatMap((x: Int) -> { return Future::successful(x + 1); })

// Filter (fails if predicate false)
f.filter((x: Int) -> { return x > 0; })

// Alias for flatMap (used by do notation)
f.bind((x: Int) -> { return Future::successful(x); })
```

<!-- en: 248f8a1954 -->
### 오류 처리

```onion
val f: Future[Int] = Future::failed(new RuntimeException("oops"))

// Recover with value
f.recover((e: Throwable) -> { return 0; })

// Recover with another Future
f.recoverWith((e: Throwable) -> { return Future::successful(42); })

// Transform error
f.mapError((e: Throwable) -> { return new CustomException(e); })
```

<!-- en: 0ccd2f943c -->
### 콜백

```onion
val f: Future[String] = Future::async { "result" }

f.onSuccess((value: String) -> { IO::println(value); })
f.onFailure((error: Throwable) -> { IO::println(error); })
f.onComplete(
  (value: String) -> { IO::println("ok: " + value); },
  (error: Throwable) -> { IO::println("err: " + error); }
)
```

<!-- en: bd61b33385 -->
### 블로킹 연산

```onion
val f: Future[Int] = Future::successful(42)

f.await()              // Block and get result (throws on failure)
f.awaitTimeout(5000L)  // Block with timeout in ms
f.getOrElse(0)         // Get result or default on failure
```

<!-- en: 8dcb41015d -->
### 시간제한

`f.timeout(limit)`은 `f`의 결과가 제때 나오지 않으면 `TimeoutException`으로 실패하는 Future입니다. `awaitTimeout`과 달리 아무것도 막지 않으므로, 대응을 체인 안에 쓸 수 있습니다.

```onion
val price: Future[Int] = Future::async { askShop() }
  .timeout(duration"2s")          // or timeout(2000L), in milliseconds
  .recover { e -> 0 }
```

작업 자체는 멈추지 않습니다. 결과를 더 기다리지 않을 뿐입니다.

<!-- en: aa8c88ab94 -->
### 상태 조회

```onion
f.isCompleted()  // true if done (success or failure)
f.isSuccess()    // true if completed successfully
f.isFailure()    // true if completed with error
```

이 메서드들은 **블로킹하지 않으며** future의 *현재* 상태를 알려 줍니다. 그래서 아직 실행 중인 future는 `isSuccess()`와 `isFailure()`가 모두 `false`입니다. 결과를 기다리려면 `isFailure()`를 반복해서 확인하지 말고 `await()`/`getOrElse()`(또는 `onSuccess`/`onFailure`/`recover`)를 쓰세요.

<!-- en: 0c0dba28b0 -->
### Future 결합하기

```onion
val f1: Future[Int] = Future::successful(1)
val f2: Future[Int] = Future::successful(2)

// Zip into tuple-like array
f1.zip(f2)  // Future[List[Object]] = [1, 2]

// Race: first to complete wins
f1.race(f2)

// Wait for all
Future::all(f1, f2, f3)  // Future[List[Int]] = [1, 2, 3]
Future::all([f1, f2, f3])  // same, but takes a List[Future[T]] built at runtime

// First to complete
Future::first(f1, f2, f3)  // or a List[Future[T]]
```

<!-- en: 1458b55daf -->
### 변환

```onion
val f: Future[Int] = Future::successful(42)

f.toOption()  // Option[Int] - Some(42) or None (blocks)
f.toResult()  // Result[Int, Throwable] (blocks)
f.underlying() // Java CompletableFuture for interop

// The reverse direction: wrap a Java CompletableFuture as a Future
val cf: java.util.concurrent.CompletableFuture[Int] = someJavaApi()
val wrapped: Future[Int] = Future::fromCompletableFuture(cf)
```

<!-- en: f3f2542bf9 -->
### do 표기법 지원

Future는 do 표기법과 함께 써서 비동기 작업을 차례로 이을 수 있습니다.

```onion
val result: Future[Int] = do[Future] {
  x <- Future::async { fetchA() }
  y <- Future::async { fetchB(x) }
  yield x + y
}
```

<!-- en: 9a0e5bb037 -->
## Rand 모듈

난수를 만드는 유틸리티로, `onion.Rand`에 있습니다.

<!-- en: fd0b8e8a06 -->
### Rand::nextInt / nextLong / nextDouble / nextBoolean

난수를 만듭니다.

```onion
val randomInt: Int = Rand::nextInt()            // Random Int
val randomLong: Long = Rand::nextLong()         // Random Long
val randomDouble: Double = Rand::nextDouble()   // 0.0 to 1.0
val randomBool: Boolean = Rand::nextBoolean()   // Random Boolean
```

<!-- en: 260ca54a1c -->
### Rand::nextInt(범위 지정)

범위 안의 무작위 정수를 만듭니다.

```onion
val dice: Int = Rand::nextInt(6) + 1      // 1 to 6
val percent: Int = Rand::nextInt(100)     // 0 to 99
val d20: Int = Rand::nextInt(1, 21)       // 1 to 20 (min, exclusive max)
```

`max`는 포함되지 않습니다. `a..<b`, Java의 `ThreadLocalRandom`, Kotlin의 `Random.nextInt(from, until)`과 같습니다. 따라서 `Rand::nextInt(0, xs.size)`는 `xs`의 올바른 인덱스입니다. `max`를 포함하던 `OnionMath`의 `randomInt`는 제거되었습니다(`docs/migration/pre-1.0.md` 참고).

<!-- en: 5ccd910845 -->
### Rand::nextLong(범위 지정)

범위 안의 무작위 Long을 만듭니다.

```onion
val bigId: Long = Rand::nextLong(1000000L)   // 0 to 999999
```

<!-- en: 5ef452e222 -->
### Rand::nextDouble(범위 지정)

```onion
val small: Double = Rand::nextDouble(10.0)         // 0.0 to 10.0
val ranged: Double = Rand::nextDouble(1.0, 2.0)    // 1.0 to 2.0
```

<!-- en: d933328eb5 -->
### Rand::choice

리스트에서 무작위로 요소 하나를 고릅니다.

```onion
val colors: List[String] = ["red", "green", "blue"]
val picked: String = Rand::choice(colors)
```

<!-- en: ad08dd44ae -->
### Rand::shuffle

순서를 섞은 리스트 사본을 반환합니다.

```onion
val cards: List[String] = ["A", "B", "C", "D"]
val shuffled: List[String] = Rand::shuffle(cards)
```

<!-- en: 9f6d727c0c -->
### Rand::sample

리스트에서 서로 다른 요소 `n`개를 중복 없이 무작위로 고릅니다.

```onion
val deck: List[String] = ["A", "B", "C", "D", "E"]
val hand: List[String] = Rand::sample(deck, 3)   // 3 distinct cards
```

`choice`, `shuffle`, `sample`은 마지막 인수로 `java.util.Random`을 받습니다. 시드가 같으면 실행할 때마다 똑같이 고릅니다.

```onion
val random = new java.util.Random(42L)
val order = Rand::shuffle(["A", "B", "C"], random)
```

<!-- en: 125e1f55e5 -->
### Rand::uuid

무작위 UUID 문자열을 만듭니다.

```onion
val id: String = Rand::uuid()   // e.g. "3fa85f64-5717-4562-b3fc-2c963f66afa6"
```

<!-- en: 439935e02b -->
### Rand::token

재설정 링크나 API 키에 쓸, 아무도 추측할 수 없는 비밀 값을 만듭니다.

```onion
val token: String = Rand::token()      // 43 characters, safe in a URL; 256 random bits
val short: String = Rand::token(16)    // from 16 random bytes, the least it accepts
```

<!-- en: a84aa96b84 -->
## Assert 모듈

테스트용 단언으로, `onion.Assert`에 있습니다. 실패하면 `AssertionError`를 던집니다.

<!-- en: 281ddcbb66 -->
### 기본 단언

```onion
Assert::isTrue(x > 0)
Assert::isFalse(list.isEmpty())
Assert::equals(expected, actual)
Assert::notEquals(a, b)
```

각 단언에는 마지막 인수로 직접 정한 실패 메시지를 받는 오버로드도 있습니다.

```onion
Assert::isTrue(x > 0, "x must be positive")
Assert::isFalse(hasErrors, "must not have errors")
Assert::equals(expected, actual, "expected and actual should match")
Assert::notEquals(a, b, "a and b should differ")
```

여러 줄의 텍스트에 `Assert::equals`를 쓰면 어느 줄이 다른지 보여 줍니다.

```text
The texts differ from line 4 on (- expected, + actual):
    ...
    b
    c
  - d
  + D
    e
```

<!-- en: 20506b35a2 -->
### null 단언

```onion
Assert::notNull(result)
Assert::isNull(errorMessage)
```

이들도 직접 정한 실패 메시지를 받습니다.

```onion
Assert::notNull(result, "result must not be null")
Assert::isNull(errorMessage, "errorMessage should be null")
```

<!-- en: 444763b0ee -->
### 명시적인 실패

```onion
if invalidState {
  Assert::fail("Should not reach here")
}
```

<!-- en: 88e3f657bb -->
## Timing 모듈

시간을 재는 유틸리티로, `onion.Timing`에 있습니다.

<!-- en: a906f44dcf -->
### 현재 시각 얻기

```onion
val startNanos: Long = Timing::nanos()     // High-precision (System.nanoTime)
val startMillis: Long = Timing::millis()   // Wall clock (System.currentTimeMillis)
```

<!-- en: 1c33f4b282 -->
### 경과 시간 재기

```onion
val start: Long = Timing::nanos()
// ... some operation ...
val elapsedNs: Long = Timing::elapsedNanos(start)      // Elapsed in nanoseconds
val elapsedMs: Double = Timing::elapsedMs(start)       // Elapsed in milliseconds (double, sub-ms precision)
val elapsedMillis: Long = Timing::elapsedMillis(start) // Elapsed in milliseconds since a Timing::millis() start
```

<!-- en: 8e9a6bc8b7 -->
### 시간 서식

```onion
val nanos: Long = 1234567890L
val formatted: String = Timing::formatNanos(nanos)   // "1.23s"
// Output formats: "123ns", "45.67us", "12.34ms", "1.23s"

val millis: Long = 125000L
val formattedMs: String = Timing::formatMillis(millis)  // "2m5s"
// Output formats: "500ms", "1.23s", "2m30s"
```

<!-- en: 209b21562f -->
### 잠시 멈추기

```onion
Timing::sleep(1000L)        // Sleep for 1000 milliseconds
Timing::sleepNanos(500000L) // Sleep for 500,000 nanoseconds
```

시간이 0이거나 음수이면 바로 돌아오므로, 기한이 지난 뒤에도 `Timing::sleep(deadline - Timing::millis())`는 안전합니다.

<!-- en: 21faf9bec4 -->
### 함수 실행 시간 재기

```onion
// Measure and print execution time, return result
val result: Int = Timing::measure { expensiveOperation() }
// Prints: "Elapsed: 123.45ms"
val result2: Int = Timing::measure("task") { expensiveOperation() }
// Prints: "task: 123.45ms"

// Same, but for a function that returns nothing
Timing::measureVoid { expensiveOperation() }
// Prints: "Elapsed: 123.45ms"
Timing::measureVoid("task") { expensiveOperation() }
// Prints: "task: 123.45ms"

// Get execution time in nanoseconds without printing
val timeNanos: Long = Timing::time { expensiveOperation() }
```

<!-- en: ce3d5cd8bf -->
## Log 모듈

표준 오류에 로그를 출력하며, 줄마다 시각과 수준이 붙습니다(`onion.Log`).

```onion
Log::info("listening", ["port": 8080])
Log::warn("slow answer", ["ms": 1240, "path": path])
Log::error("could not save " + id, e)      // the stack trace follows
Log::debug("cache: " + cache)              // hidden unless asked for
```

```text
2026-12-22T09:25:23.120+09:00 INFO  listening port=8080
```

모든 수준은 메시지 하나, 또는 메시지와 필드의 `Map`을 받습니다. `warn`과 `error`는 예외도 받고, `error`는 필드와 예외를 함께 받습니다.

무엇을 보여 줄지는 환경 변수가 정하므로 프로그램을 고칠 필요가 없습니다.

| 변수 | 값 | 기본값 |
|---|---|---|
| `ONION_LOG` | `debug`, `info`, `warn`, `error`, `off` | `info` |
| `ONION_LOG_FORMAT` | `text`, `json`(한 줄에 객체 하나) | `text` |

- 프로그램에서 `Log::setLevel("debug")`과 `Log::setFormat("json")`을 부르면 같은 일을 하며, 이쪽이 우선합니다.
- `Log::isEnabled("debug")`은 그 줄이 출력될지 알려 줍니다. 비용이 큰 작업을 건너뛸 때 쓰세요.
- 메시지나 필드의 줄바꿈은 `\n`으로 쓰이므로, 외부에서 온 텍스트가 로그 줄을 위조할 수 없습니다.
- JSON에서 줄 자체의 키는 `time`, `level`, `message`, `error`입니다. 이와 이름이 같은 필드는 `field.<name>`으로 씁니다.

<!-- en: ba6138c321 -->
## Strings 모듈

문자열 유틸리티입니다(`onion.Strings`, 자동으로 임포트됨).

```onion
Strings::split("a,b,c", ",")          // List[String] ["a","b","c"]
"a, b;c".split(re"[,;]\s*")         // List[String] ["a","b","c"]: the parts between the matches
Strings::splitRegex("a1b2c", "[0-9]") // List[String] ["a","b","c"]
Strings::split("a,b,,", ",")          // ["a","b","",""]: trailing empty fields are kept
Strings::join(parts, "-")             // arrays or Lists
Strings::upper(s)
Strings::lower(s)
Strings::trim(s)
Strings::replace(s, "a", "b")
Strings::replaceRegex(s, "[0-9]+", "#")
Strings::startsWith(s, p)
Strings::endsWith(s, p)
Strings::contains(s, sub)      // sub may be one character
Strings::padLeft(s, 8, '0')
Strings::padRight(s, 8, ' ')
Strings::repeat(s, 3)
Strings::times("=", 40)     // the same as "=" * 40
```

대소문자와 검사 함수입니다.

```onion
Strings::capitalize("hello")             // "Hello"
Strings::decapitalize("Hello")           // "hello"
Strings::capitalizeWords("a b c")        // "A B C"
Strings::toCamelCase("user_name")        // "userName"; also from `user-name`, `user name`, `UserName`
Strings::toPascalCase("user_name")       // "UserName"
Strings::toSnakeCase("HTTPServerPort")   // "http_server_port"
Strings::toKebabCase("userName")         // "user-name"
Strings::equalsIgnoreCase(a, b)
Strings::containsIgnoreCase(s, sub)
Strings::count("banana", "a")            // 3
Strings::count("a1b2", (c) -> c.isDigit()) // 2, also `"a1b2".count { c -> c.isDigit() }`
Strings::filter("a1b2", (c) -> c.isDigit()) // "12"
Strings::map("ab", (c) -> c.toUpperCase()) // [A, B], a List
Strings::all("42", (c) -> c.isDigit())    // true: every character passes; also `any`
Strings::any("a1", (c) -> c.isDigit())    // true
Strings::isEmpty("")  // true
Strings::isBlank("   ")  // true
Strings::reverse("abc")                  // "cba"
Strings::lines("a\nb\r\nc")              // List[String] ["a","b","c"]
```

텍스트의 네 메서드는 정규식 리터럴을 받습니다.

```onion
Strings::matches("a1", re"\w+")                       // true: the whole text; also "a1".matches(re"\w+")
Strings::findAll("a1b22", re"\d+")                    // ["1", "22"]
Strings::replaceAll("a1b22", re"\d+", "#")            // "a#b#"; `$1` is the first group
Strings::replaceAll("a1b22", re"\d+", (m) -> "<" + m[0] + ">")   // "a<1>b<22>"
```

문자에는 자체 검사 메서드가 있습니다. `c.isDigit()`, `c.isLetter()`, `c.isLetterOrDigit()`, `c.isWhitespace()`, `c.isUpperCase()`, `c.isLowerCase()`, `c.toUpperCase()`, `c.toLowerCase()`, 그리고 `'7'`의 값을 `Int`로 돌려주는 `c.digit()`입니다(숫자가 아니면 -1). `'a'.code()`는 97입니다.

모양 다듬기와 분해입니다.

```onion
Strings::removePrefix("unhappy", "un")   // "happy"
Strings::substringBefore("a.tar.gz", ".")      // "a", also "a.tar.gz".substringBefore("."); the whole text when there is no separator
Strings::substringAfter("a.tar.gz", ".")       // "tar.gz"
Strings::substringBeforeLast("a.tar.gz", ".")  // "a.tar"
Strings::substringAfterLast("a.tar.gz", ".")   // "gz"
Strings::take("2026-12-24", 4)           // "2026", also "2026-12-24".take(4); n is clamped
Strings::drop("2026-12-24", 5)           // "12-24"
Strings::takeLast("2026-12-24", 2)       // "24"
Strings::dropLast("2026-12-24", 3)       // "2026-12"
Strings::takeWhile("12px", (c) -> c.isDigit()) // "12", also "12px".takeWhile { c -> c.isDigit() }
Strings::dropWhile("12px", (c) -> c.isDigit()) // "px"
Strings::toList("abc")                   // ['a', 'b', 'c'], a List[Char]
Strings::removeSuffix("running", "ing")  // "runn"
Strings::truncate("hello world", 8, "...")   // "hello..."
Strings::center("hi", 6, '*')            // "**hi**"
Strings::ifBlank("   ", "default")       // "default"
Strings::words("  a  b  c ")             // List[String] ["a","b","c"]
Strings::chars("abc")                    // List ["a","b","c"]
Strings::substring("hello", 1)  // "ello"
Strings::substring("hello", 1, 3)  // "el"
Strings::slice("hello", 1..3)            // "ell", what "hello"[1..3] calls; throws outside the string
Strings::indexOf("hello", "l")  // 2
Strings::lastIndexOf("hello", "l")  // 3
```

올바르지 않은 입력에 `NumberFormatException`(`"not an integer: \"abc\""`)을 던지는 변환입니다. 규칙은 아래의 null 안전한 형태와 같고, `"42".toInt()`처럼 쓸 수도 있습니다.

```onion
Strings::toInt("42")
Strings::toLong("100")
Strings::toDouble("3.14")
```

null 안전한 변환입니다(예외를 던지는 대신 `null`이나 대체 값을 반환).

```onion
Strings::toIntOrNull("42")               // 42, or null if not an int
Strings::toLongOrNull("100")
Strings::toDoubleOrNull("3.14")
Strings::toIntOr("nope", 0)              // 0
```

`toDoubleOrNull`은 일반 십진수나 지수 표기(`3.14`, `-2.5e10`)만 받습니다. `1d`, `0x1p3`, `NaN`, `Infinity` 같은 Java 리터럴 형태는 `null`입니다.

대부분은 문자열의 메서드이기도 합니다: `s.capitalize()`, `s.padLeft(8, '0')`. Java의 `String`에는 이름이 같은 메서드가 몇 개 있습니다. 값에 대해 호출하면 Java의 메서드가 실행됩니다.

| 값에 대한 호출 | 동작 | `Strings::` 형태 |
|---|---|---|
| `s.split(",")` | 정규식을 받아 `String[]`을 반환하고, 끝의 빈 필드를 버림 | 일반 텍스트를 받아 `List`를 반환하고, 빈 필드를 남김 |
| 끝을 넘어선 `s.substring(10)` | 예외를 던짐 | `""`를 반환 |
| `s.lines()`, `s.chars()` | Java 스트림을 반환 | `List`를 반환 |
| `s.repeat(-1)` | 예외를 던짐 | `""`를 반환 |
| `s.isBlank()` | U+2003 등 모든 유니코드 공백을 공백으로 봄 | `trim()`이 없애는 것만 공백으로 봄 |
| `s.isEmpty()`, `s.trim()`, `s.contains(x)`, `s.startsWith(x)`, `s.endsWith(x)`, `s.indexOf(x)`, `s.lastIndexOf(x)`, `s.replace(a, b)`, `s.equalsIgnoreCase(x)` | `s`가 Java에서 온 `null`이면 `NullPointerException`을 던짐 | `null`을 비어 있거나 없는 텍스트로 다룸 |

`parts.join("-")`은 `null` 요소를 `null`이라고 씁니다. `Strings::join(parts, "-")`은 이때 `NullPointerException`을 던집니다.

<!-- en: ca51fe9223 -->
## Files 모듈

파일 입출력입니다(`onion.Files`). 텍스트는 모든 JDK와 플랫폼에서 UTF-8로 읽고 씁니다. 다른 인코딩을 쓰려면 `Files::readText(path, charset)`와 `Files::writeText(path, content, charset)`에 `java.nio.charset.Charset`을 넘깁니다.

```onion
Files::readText("path.txt")            // whole file as String
Files::readLines("path.txt")           // List[String]
Files::eachLine("big.log") { line -> count(line) }   // for a large file: one line in memory at a time
Files::writeText("out.txt", content)
Files::writeLines("out.txt", lines)    // List[String] -> one line per entry
Files::appendText("out.txt", content)  // appends, creating the file if needed
Files::readBytes(path) / Files::writeBytes(path, bytes)
Files::list("dir")                     // List of entry names
Files::listFiles("dir")                // List of java.io.File entries
Files::glob("dir", "*.on")             // glob-matched names
Files::walk("dir")                     // every file under dir, recursively: relative paths, sorted
Files::delete(path) / Files::exists(path)
Files::isFile(path) / Files::isDirectory(path)
Files::mkdirs(path)                    // creates dir + missing parents
Files::withTempDir { dir -> build(dir) } // a temporary directory for the block, deleted afterwards
Files::replaceText(path, text)         // replaces the file in one step: no reader sees half of it
Files::createTempDir("report")         // a new, empty temporary directory; returns its path
Files::deleteDir(path)                 // deletes the directory and everything in it
Files::size(path)                      // Long, size in bytes (0 if missing)
Files::lastModified(path)              // Long, epoch milliseconds for DateTime (0 if missing)
Files::copy(src, dst)                  // replaces dst if it exists
Files::move(src, dst)                  // rename; replaces dst if it exists
Files::copyDir(src, dst)               // recursive directory copy; rejects dst inside/equal to src
```

경로를 다루는 함수입니다. 파일 이름, 상위 디렉터리, 결합, 확장자를 다룹니다.

```onion
Files::getFileName("a/b/c.txt")        // "c.txt"
Files::getParent("a/b/c.txt")          // "a/b"
Files::getAbsolutePath("a/b/c.txt")    // absolute path resolved against the cwd
Files::joinPath("a/b", "c.txt")        // "a/b/c.txt"
Files::ext("report.txt")               // "txt"   (extension, keyword-safe name)
Files::stem("report.txt")              // "report"
Files::withExtension("report.txt", "md")   // "report.md"
```

<!-- en: d6828b2a70 -->
### 파일 감시

`Files::watch(path)`는 어떤 파일이 바뀌는지 알려 줍니다. 디렉터리와 그 아래 전체, 또는 파일 하나를 볼 수 있습니다.

```onion
Files::watch("src") { changes ->       // runs for each group of changes, and does not return
  println("changed: " + changes)       // changed: [main.on, util/text.on]
}
```

동작을 주지 않으면 `FileWatcher`를 주며, 이것은 요청할 때 기다립니다.

```onion
try (val watcher = Files::watch("src")) {
  val changes = watcher.next()         // waits; the changed files, sorted
  val more = watcher.next(1000L)       // an empty list when nothing changes in a second
}
```

- 리스트에는 추가, 변경, 삭제된 파일이 `Files::walk`가 붙이는 것과 같은 이름으로 들어 있습니다.
- 함께 저장된 파일은 한 리스트로 옵니다.
- 점으로 시작하는 것은 빠집니다: `.git`, 편집기의 스왑 파일.
- `watcher.close()`는 다른 스레드의 `next()`를 빈 리스트로 끝냅니다.
- 네트워크 드라이브와 컨테이너의 마운트된 디렉터리에서도 동작합니다. 파일을 1초에 약 열 번 살펴보며, 파일이 많으면 횟수가 줄어듭니다.

<!-- en: 477fe20f4b -->
## Resources 모듈

Onion의 접두사 문자열 리터럴 뒤에 있는 함수들입니다(`onion.Resources`). 기본 정적 임포트 목록에 있으므로, 이 함수들은 모두 대응하는 리터럴처럼 한정자 없이 부를 수 있습니다.

```onion
Resources::file(path)                  // same as file"path" / file(path), a FileResource
Resources::http(url)                   // same as http"url" / http(url), an HttpResource
Resources::re(pattern)                 // same as re"pattern" / re(pattern), a compiled Pattern
Resources::duration(text)              // same as duration"text" / duration(text), a java.time.Duration
```

`file"x"`는 한정자 없는 호출 `file("x")`로 바뀝니다. 경로가 변수이면 함수 형태(`file(pathVariable)`)를 바로 씁니다. 리터럴과 함수는 완전히 같습니다. `http"…"` / `http(url)`과 `re"…"` / `re(pattern)`도 마찬가지입니다.

`duration"1h30m"`은 단위 `w`, `d`, `h`, `m`, `s`, `ms`로 쓰는 시간의 길이입니다. 시간의 길이가 아닌 리터럴은 컴파일 오류(E0131)입니다. 외부에서 온 텍스트는 `Format::parseDuration`으로 읽으며, 이것은 예외를 던지는 대신 `null`을 줍니다. 다음 호출은 시간의 길이를 받습니다.

```onion
Timing::sleep(duration"1.5s")
val cleanup = Concurrent::every(duration"1m") { store.purge() }
Future::delay(duration"200ms")
f.timeout(duration"2s")
f.awaitTimeout(duration"2s")
Http::request("GET", url).timeout(duration"5s")
```

<!-- en: f6463ae8a4 -->
## FileResource

`file"…"` 리터럴(동적 형태는 `file(path)`) 뒤에 있는 객체로, `onion.Resources::file`이 반환합니다. 경로 하나와 그 파일의 읽기·쓰기 동작을 묶은 것이며, 어떤 메서드를 부르느냐에 따라 해석 방법이 정해집니다.

```onion
val f = file"data.csv"
f.path()                               // the underlying path string, "data.csv"
f.exists()                             // Boolean

f.text()                               // whole file as String (UTF-8)
f.lines()                              // List[String]
f.eachLine { line -> println(line) }   // each line, without loading the whole file
f.json()                               // parsed JSON value (see Json::parse)
f.csv()                                // List of List of String (see Csv::parse)
f.xml()                                // Xml::parseBytes of the file
f.toml()                               // Toml::parse of the text
f.yaml()                               // Yaml::parse of the text
f.csvRows()                            // List of Map, header -> value (see Csv::parseWithHeader)

f.write("new content")                 // replaces the file's contents
f.append("more\n")                     // appends, creating the file if needed
```

위의 메서드는 파일을 정해진 몇 가지 형태로만 읽습니다. `read(shape)`에는 그 제한이 없습니다. 해석 방법은 넘겨준 `Shape[T]`가 정하고, 읽기에 실패하면 결과 `Defect`에 이 파일의 경로가 들어가므로 *어느 파일*인지 알 수 있습니다.

```onion
val o: Outcome[Config] = file"app.json".read(shape)     // Outcome[T], not an exception
```

`readLossless(shape)`는 무손실 버전으로, 설정 렌즈의 읽기 부분입니다. `Lossless::edit`/`render`와 함께 쓰면 주석, 공백, 키 순서를 보존하면서 값 하나를 제자리에서 고쳐 씁니다.

```onion
val lossless: Outcome[Lossless[Config]] = file"app.conf".readLossless(shape)
```

`eachLine(shape)`는 한 줄에 값 하나를 읽습니다. 성공한 줄과 실패한 줄의 `Defect`를 모두 남기며, 각 `Defect`에는 파일에서의 줄 위치가 있습니다.

```onion
val results: List[Outcome[Row]] = file"data.log".eachLine(shape)
```

<!-- en: 3c6d2b71f4 -->
## Json 모듈

JSON을 파싱하고 생성합니다(`onion.Json`). 중간 표현은 평범한 Java `Map`/`List`/스칼라(`String`/`Long`/`Double`/`Boolean`/`null`)입니다.

```onion
val obj = Json::parse("{\"name\": \"kota\"}")
Json::getString(obj, "name")           // a String?: null if absent; also getInt/getDouble/getBoolean
Json::stringify(obj)
Json::stringifyPretty(obj)

// Building a value to stringify
val m = Json::object()                 // empty Map
m.put("x", 1)
Json::stringify(m)                     // {"x":1}
val a = Json::array()                  // empty List, for JSON array values

// A non-finite Double/Float (NaN, +/-Infinity) stringifies as the JSON literal `null` --
// JSON has no token for one, and Json::parse can never produce one either
Json::stringify(0.0d / 0.0d)           // "null"

// A record serializes as a JSON object of its components, in declaration order,
// recursing into nested records/Lists/Maps the same way a Map's values already do.
record Point(x: Int, y: Int)
Json::stringify(new Point(1, 2))       // {"x":1,"y":2}

// A Set or a Java array is a JSON array too, in iteration order
Json::stringify(args.toList)           // ["a","b"]; Json::stringify(args) gives the same

// Navigable wrapper: index with [] and convert with as-methods
val v = Json::value(jsonText)
v["users"][0]["name"].asString()
```

`getString`/`getInt`/`getLong`/`getDouble`/`getFloat`/`getBoolean`/`getShort`/`getByte`는 박싱된 값을 반환하며, 키가 없거나 타입이 맞지 않으면 `null`입니다. 이것을 null이 아닌 기본 타입에 바로 대입하면 `NullPointerException`이 발생합니다. `getStringOr`/`getIntOr`/`getLongOr`/`getDoubleOr`/`getFloatOr`/`getBooleanOr(obj, key, default)`는 명시한 대체 값과 함께 기본 타입을 반환합니다.

```onion
val obj = Json::parse("{}")
Json::getIntOr(obj, "missing", 42)     // 42, no NPE
Json::getStringOr(obj, "name", "anon") // "anon"
```

`Json::value`가 주는 래퍼에서는 키가 없거나 인덱스가 범위를 벗어나도 예외 대신 null을 담은 `Value`가 나옵니다. 그래서 `v["users"][99]["name"]` 같은 체인은 변환하기 전까지 안전하고, 마지막의 `asString()`/`asInt()` 등은 `null`/`0`/`false`를 반환합니다. `asInt()`/`asLong()`은 소수(`3.7`)나 타입 범위를 벗어난 수에도 `0`을 주며, 잘리거나 넘친 값을 주지 않습니다. `Value`에는 `isNull()`(안의 값이 `null`인지), `size()`(배열이나 객체의 요소 수, 그 밖에는 `0`), `raw()`(안의 `Map`/`List`/스칼라/`null`)도 있습니다.

`Json::parseOrNull(json)`은 `Json::parse(json)`과 같지만, 형식이 잘못된 입력에 `Json.JsonParseException`을 던지는 대신 `null`을 반환합니다. 파싱 실패를 따로 처리할 오류가 아니라 "값이 없는" 경우로 다룰 때 편리합니다.

```onion
val obj = Json::parseOrNull("not json")   // null, no exception
```

중첩은 512단계까지입니다. 더 깊은 입력은 `Json.JsonParseException`("Nesting too deep")이며, 따라서 `parseOrNull`은 `null`을 반환합니다.

잘못된 입력을 직접 처리하려면, `Json.JsonParseException`에는 보통의 `message()` 외에 파싱이 멈춘 문자 위치인 `getPosition()`이 있습니다.

```onion
try {
  Json::parse("{bad json")
} catch e: Json.JsonParseException {
  IO::println(e.message() + " at offset " + e.getPosition())
}
```

`Json::asObject(obj)`와 `Json::asArray(obj)`는 평범한 `Map`/`List` 표현에 대한 타입 안전한 변환입니다. 런타임 타입이 맞으면 인수를 `Map`/`List`로 반환하고, 아니면 `null`을 반환합니다. `Json::get`, `Json::parse`, `Json::parseOrNull`이 반환한 `Object`를 Map이나 List로 순회하고 싶을 때 편리합니다.

```onion
val obj = Json::parse("{\"tags\": [\"a\", \"b\"]}")
val tags = Json::asArray(Json::get(obj, "tags"))   // List, or null if "tags" wasn't an array
```

<!-- en: 0e54a302f9 -->
## Yaml 모듈

설정 파일에서 쓰는 YAML 1.2를 읽고 씁니다(`onion.Yaml`). 값은 `Json`과 같습니다. 매핑은 `LinkedHashMap`, 시퀀스는 `ArrayList`이고, 스칼라는 같은 Java 타입이 됩니다. `Long`을 넘는 정수는 `BigInteger`입니다.

| 읽을 수 있는 것 | 예제 |
|---|---|
| 중첩된 매핑과 시퀀스 | `services:` 아래의 `web:`, `- name: a` |
| 괄호로 쓴 컬렉션. 여러 줄에 걸쳐도 됨 | `[a, b]`, `{x: 1}`, 따라서 JSON도 |
| 블록 텍스트 | `run: \|`는 줄바꿈을 유지하고, `>`는 줄을 이음. 뒤에 `-`와 `+`도 쓸 수 있음 |
| 앵커, 별칭, 병합 | `&base`, `*base`, `<<: *base` |
| 한 스트림에 든 여러 문서 | `Yaml::parseAll` |

읽지 못하는 것은 데이터를 잃는 대신 줄 번호가 있는 오류가 됩니다. 태그(`!!str 5`, `!Ref x`), 키에 붙은 앵커, 키로 쓴 매핑이나 시퀀스, 두 번 쓴 키, 스칼라 하나뿐인 문서입니다.

<!-- en: 263ecad1bc -->
### Yaml::parse

```onion
val data = Yaml::parse("name: Alice\nage: 30\ntags: [admin, dev]\n") as Map[String, Object]
println(data["age"])                     // 30, a Long
println(data["tags"])                    // [admin, dev], an ArrayList
val text = Yaml::parse(Files::readText("compose.yaml"))
val same = file"compose.yaml".yaml()     // the same, shorter
```

`Yaml::parse`는 문서 하나를 읽으며, 두 번째 문서가 있으면 오류입니다. 빈 텍스트는 빈 맵이 됩니다. `Yaml::parseAll(text)`는 모든 문서를 `List`로 읽고, 내용이 없는 문서는 뺍니다.

```onion
val manifests = Yaml::parseAll("kind: Service\n---\nkind: Deployment\n")   // two maps
```

| 값 | 타입 |
|---|---|
| 빈 값, `null`, `~` | `null` |
| `true`, `false` | `Boolean` |
| `42`, `-7` | `Long` |
| `3.14`, `1e3` | `Double` |
| `"..."` | `String`. `\n`과 `\u00e9` 같은 이스케이프 사용 가능 |
| `'...'` | `String`. 쓴 그대로이며, `''`는 `'` 하나 |
| 그 밖의 모든 응답 | `String` |

- 공백 뒤의 `#`부터는 주석이지만, 따옴표 안에서는 아닙니다. `a: 1 # note`는 숫자 1이고, `b: 'q # no'`는 텍스트 `q # no`입니다.
- 키도 같은 방법으로 감쌀 수 있습니다. `'a: b': 1`의 키는 `a: b`입니다.
- YAML이 아닌 텍스트는 `Yaml.YamlParseException`을 던집니다. `getLine()`은 1부터 시작하는 줄 번호입니다. `Yaml::parseOrNull(text)`는 대신 `null`을 줍니다.

```onion
try {
  Yaml::parse("no colon here")
} catch e: Yaml.YamlParseException {
  IO::println(e.message() + " at line " + e.getLine())
}
```

<!-- en: 395609b69d -->
### Yaml::stringify

`Map`이나 `List`를 씁니다. 중첩된 것은 두 칸 더 들어가고, 빈 것은 `{}`나 `[]`입니다.

```onion
val service: Map[String, Object] = ["image": "nginx", "ports": ["80:80"], "env": ["DEBUG": true]]
println(Yaml::stringify(service))
// image: nginx
// ports:
//   - "80:80"
// env:
//   DEBUG: true
```

다른 값으로 다시 읽힐 키나 텍스트에는 따옴표를 붙입니다. `:`이나 `#`이 있는 것, 숫자나 불리언처럼 보이는 것, `[`나 `*` 같은 지시자로 시작하는 것입니다. 최상위 스칼라, `null`, NaN, 무한대는 `IllegalArgumentException`을 던집니다.

<!-- en: 658cbd029b -->
### 왕복 보장

`Yaml::parse`가 준 모든 `Map`과 `List`에서 `Yaml::parse(Yaml::stringify(m))`은 `m`과 같습니다. `derive!(Yaml)`이 붙은 레코드에서는 `fromYaml(toYaml(v)) == v`입니다.

<!-- en: 420b91fc2a -->
### `derive!(Yaml)`과 함께 쓰기

`derive!(Yaml)`은 평평한 레코드에 `toYaml`과 `fromYaml`을 더합니다. `fromYaml`은 맞지 않는 텍스트에 `null`을 줍니다. [레코드 — derive!](specification.md#derive-record-serde-derivation)를 참고하세요.

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val cfg = new ServerConfig("localhost", 8080, false)
val yaml = cfg.toYaml()
// "host: localhost\nport: 8080\ndebug: false\n"

val cfg2 = ServerConfig::fromYaml(yaml)   // ServerConfig? — null on parse/convert failure
```

- `fromYamlList(text)`는 레코드의 리스트를 읽습니다. 맞지 않는 요소는 건너뜁니다.
- `derive!(Json, Yaml)`은 두 형식을 모두 더합니다.

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

val u = new User("ko", 3)
val viaJson = User::fromJson(u.toJson())   // == u
val viaYaml = User::fromYaml(u.toYaml())  // == u
```

<!-- en: b30db183f3 -->
## Toml 모듈

`onion.toml`, `Cargo.toml`, `pyproject.toml`의 형식인 TOML 1.0을 읽고 씁니다(`onion.Toml`). 여러 줄에 걸친 인라인 테이블처럼 TOML 1.1에서 추가된 것도 읽습니다.

| TOML | Onion |
|---|---|
| 테이블, 인라인 테이블 | `LinkedHashMap[String, Object]` |
| 리스트, `[[tables]]` | `ArrayList[Object]` |
| 텍스트, 정수, 부동소수점, 불리언 | `String`, `Long`, `Double`, `Boolean` |
| 날짜, 시각, 둘 다, 시차가 있는 둘 다 | `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime` |

```onion
val data = Toml::parse("title = \"x\"\n[server]\nport = 8080\n")
val server = data["server"] as Map[String, Object]
println(server["port"])                     // 8080, a Long
val project = file"onion.toml".toml()       // reads a file
```

- TOML이 아닌 텍스트는 `Toml.TomlParseException`을 던지며, `getLine()`이 줄 번호입니다. `Toml::parseOrNull(text)`는 대신 `null`을 줍니다.
- 파일을 레코드로 읽고 모든 실수를 보고받으려면 [`shape doc = toml`](../guide/shapes.md)을 쓰세요.

`Toml::stringify(table)`은 `Map`을 씁니다. 중첩된 맵은 `[tables]`가 되고, 맵의 리스트는 `[[tables]]`가 됩니다.

```onion
val table: Map[String, Object] = ["name": "x", "server": ["port": 8080], "jobs": [["id": 1], ["id": 2]]]
println(Toml::stringify(table))
// name = "x"
//
// [server]
// port = 8080
//
// [[jobs]]
// id = 1
//
// [[jobs]]
// id = 2
```

TOML에는 null이 없습니다. 값이 `null`인 항목은 빠지고, 리스트 안의 `null`은 `IllegalArgumentException`을 던집니다.

<!-- en: dc1c197032 -->
## Xml 모듈

피드, 청구서, `pom.xml` 같은 XML을 읽고 씁니다(`onion.Xml`).

```onion
val feed = Xml::parse("<feed><item id=\"1\"><title>First</title></item></feed>")
foreach item in feed.all("item") {
  println("" + item.attribute("id") + ": " + item.textOf("title"))     // 1: First
}
val pom = file"pom.xml".xml()                   // reads a file, in the encoding it names
```

`Xml::parse`는 루트인 `Xml.Element`를 줍니다.

| 메서드 | 주는 것 |
|---|---|
| `e.name()` | `svg:rect`처럼 접두어가 있는 이름 |
| `e.attribute(name)`, `e.attributes()` | 속성 하나(또는 `null`), 또는 전체의 `Map` |
| `e.child(name)` | 바로 안에 있는, 이 이름의 첫 요소 또는 `null` |
| `e.children()`, `e.children(name)` | 바로 안에 있는 요소. 전체 또는 이 이름의 것 |
| `e.all(name)` | 깊이에 관계없이 안에 있는, 이 이름의 모든 요소 |
| `e.text()` | 안에 있는 모든 텍스트 |
| `e.textOf(name)` | `child(name)`의 텍스트 또는 `null` |
| `e.nodes()` | 바로 안에 있는 요소와 텍스트. 순서대로 |

XML을 쓰려면 요소를 만드세요. 속성과 노드는 어떤 값이든 되며, `&`와 `<`는 이스케이프됩니다.

```onion
val order = new Xml.Element("order", ["id": 7], [new Xml.Element("note", ["fast & safe"])])
println(Xml::stringify(order))      // <order id="7"><note>fast &amp; safe</note></order>
println(Xml::pretty(order))         // the same over several lines
```

- 모르는 사람이 준 XML도 안전하게 읽을 수 있습니다. `Xml::parse`는 텍스트가 가리키는 파일이나 주소를 절대 열지 않고, 텍스트가 정의한 엔티티를 거부합니다.
- XML이 아닌 텍스트는 `Xml.XmlParseException`을 던지며, `getLine()`이 줄 번호입니다. `Xml::parseOrNull(text)`는 대신 `null`을 줍니다.
- `Xml::parseBytes(bytes)`는 Shift_JIS처럼 문서가 밝힌 인코딩으로 바이트를 읽습니다.
- `Xml::escape(text)`는 프로그램이 직접 조립하는 XML에 넣을 텍스트를 이스케이프합니다.
- 주석과 처리 명령은 빠집니다.

<!-- en: 522157c278 -->
## Config 모듈

점으로 구분한 경로로 JSON 설정을 읽고, 환경 변수로 덮어쓸 수 있습니다(`onion.Config`). YAML이나 TOML에는 [`Yaml`](#yaml-module)이나 [`Toml`](#toml-module)을 쓰세요.

```onion
val config = Config::loadJson("config.json")          // reads + parses a JSON file
val config2 = Config::parseJson("{\"port\": 8080}")   // parses a JSON string directly

Config::get(config, "database.host")                   // raw value, or null if not found
Config::getString(config, "database.host", "localhost")
Config::getInt(config, "database.port", 5432)         // the default if the number is a fraction or out of Int range
Config::getLong(config, "database.maxConnections", 10L)
Config::getDouble(config, "database.timeout", 30.0)
Config::getBoolean(config, "database.ssl", false)
```

경로는 객체와 리스트를 따라갑니다. 경로의 숫자는 리스트의 인덱스입니다.

```onion
val config = Config::parseJson("{\"users\": [{\"name\": \"Alice\"}, {\"name\": \"Bob\"}]}")
Config::getString(config, "users.0.name", "unknown")   // "Alice"
```

설정은 파싱한 JSON뿐 아니라 어떤 `Map`과 `List`든 됩니다. 맵 리터럴이나 Java의 `HashMap`으로 만든 맵도 똑같이 쓸 수 있습니다.

키가 없거나, 인덱스가 범위를 벗어나거나, 값의 타입이 다르면 모두 기본값을 줍니다. 숫자 메서드는 텍스트로 쓰인 숫자도 읽습니다. `hasPath`는 경로가 있는지 알려 줍니다.

```onion
Config::hasPath(config, "database.host")   // true / false
```

`getEnv`는 환경 변수를 읽습니다. `getWithEnvOverride`는 경로를 읽지만, 환경 변수가 설정되어 있으면 그 값을 씁니다.

```onion
Config::getEnv("PORT", "3000")
Config::getWithEnvOverride(config, "database.host", "DB_HOST", "localhost")
```

`Config::env`는 JSON shape에 따라 여러 환경 변수를 레코드로 읽습니다.

```onion
record Settings(databaseUrl: String, workers: Int = 4) { shape doc = json }

val settings = Config::env(Settings::doc())   // DATABASE_URL and WORKERS
```

- 필드는 스칼라, 날짜, enum, `BigDecimal`이며 리스트나 레코드는 쓸 수 없습니다. `T?`이거나 기본값이 있는 필드만 생략할 수 있고, 빈 환경 변수는 설정되지 않은 것으로 봅니다.
- `IllegalStateException`이 없거나 맞지 않는 변수를 모두 알려 줍니다.
- `Config::env(shape, variables)`는 대신 맵을 읽으며, 테스트에 씁니다.

<!-- en: 3779ad846f -->
## Csv 모듈

RFC 4180에 따른 자체 CSV 파싱과 생성입니다(`onion.Csv`, 자동으로 임포트됨). 따옴표로 묶은 필드, 필드 안의 쉼표와 줄바꿈, 두 번 쓴 따옴표를 처리합니다. 따옴표가 닫히지 않은 필드는 나머지 입력을 삼키지 않고, 따옴표가 열린 줄을 알려 주는 `IllegalArgumentException`을 던집니다.

```onion
val rows = Csv::parse(text)                  // List of List of String
val recs = Csv::parseWithHeader(text)        // List of Map (header -> value)
                                             // a repeated header keeps its last column;
                                             // a different value in an earlier one throws

Csv::column(rows, 0)                          // one positional column
Csv::columnByName(recs, "age")                // one header-named column

val out  = Csv::stringify(rows)               // rows -> CSV text
val out2 = Csv::stringifyWithHeader(recs)     // records -> CSV (inverse of parseWithHeader)
```

<!-- en: 73c797b55d -->
## Hash 모듈

암호학적 해시와 체크섬입니다(`onion.Hash`). 각 함수는 문자열의 UTF-8 바이트를 해시하고 소문자 16진수 다이제스트를 반환합니다.

```onion
Hash::sha256("password")   // 64-char hex
Hash::sha512(text)         // 128-char hex
Hash::md5(text) / Hash::sha1(text)   // checksums / interop (not collision-safe)
Hash::crc32("123456789")   // "cbf43926", the checksum in a ZIP; it finds accidents, not forgeries
```

파일 내용 같은 바이트를 그대로 해시하려면 `...Bytes` 함수를 쓰세요. UTF-8 텍스트가 아닌 파일이라도 다이제스트가 `sha256sum`과 같습니다.

```onion
Hash::sha256Bytes(Files::readBytes("photo.jpg"))   // 64-char hex
Hash::crc32Bytes(Files::readBytes("photo.jpg"))    // 8 hex digits
Hash::md5Bytes(bytes) / Hash::sha1Bytes(bytes) / Hash::sha512Bytes(bytes)
```

비밀번호에는 대신 이 두 함수를 쓰세요. 일부러 느리게 만들었고, 비밀번호마다 솔트를 더합니다.

```onion
val stored = Hash::password("open sesame")       // the text to keep
Hash::checkPassword("open sesame", stored)       // true; false when stored is null
```

웹훅처럼 공유 키로 메시지에 서명하려면 `Hash::hmacSha256(key, text)`를 쓰세요. 서명은 `Hash::same`으로 비교합니다. 두 텍스트가 어디서 다르든 걸리는 시간이 같습니다.

```onion
def isFromPartner(body: String, signature: String, key: String): Boolean =
  Hash::same(Hash::hmacSha256(key, body), signature)
```

`Hash::hmacSha256Bytes(key, bytes)`는 바이트로 된 키로 바이트에 서명합니다.

각 다이제스트 함수는 `String`의 내장 확장 메서드이기도 하므로, 정적 호출 대신 메서드 체인으로 쓸 수 있습니다.

```onion
"password".sha256()        // same as Hash::sha256("password")
"x".base64Encode().sha256().substring(0, 8)   // chains with Codec below
```

`Hash::sha256(text)`와 다른 다이제스트 함수는 `null` 텍스트를 빈 텍스트로 다룹니다.

<!-- en: f990c6bc26 -->
## Codec 모듈

텍스트 인코딩과 디코딩입니다(`onion.Codec`). Base64, 16진수, URL(퍼센트) 형태를 지원합니다.

```onion
val enc = Codec::base64Encode("Hello")    // "SGVsbG8="
Codec::base64Decode(enc)                  // "Hello"
Codec::hexEncode("Hi")
Codec::hexDecode("4869")
Codec::urlEncode("a b&c")
Codec::urlDecode(s)
Codec::htmlEscape("<b>T&J</b>")           // "&lt;b&gt;T&amp;J&lt;/b&gt;"; for what a user wrote, shown in a page
Codec::base64UrlEncode("a?b>")            // "YT9iPg", as in a JWT; Codec::base64UrlDecode reads it
```

그림 같은 바이트에는 형태마다 `Bytes`로 끝나는 함수 한 쌍이 있습니다.

| 바이트를 텍스트로 | 텍스트를 바이트로 |
|---|---|
| `Codec::base64EncodeBytes(bytes)` | `Codec::base64DecodeBytes(text)` |
| `Codec::base64UrlEncodeBytes(bytes)` | `Codec::base64UrlDecodeBytes(text)` |
| `Codec::hexEncodeBytes(bytes)` | `Codec::hexDecodeBytes(text)` |

- `base64Decode`는 공백을 건너뛰므로, 파일 끝의 줄바꿈이나 `base64`가 76열마다 넣는 줄바꿈이 있어도 그대로 디코딩됩니다. 맨 앞의 바이트 순서 표시("UTF-8 with BOM"으로 저장한 파일)도 건너뜁니다.
- 디코더에 잘못된 입력을 주면 문제를 알려 주는 `IllegalArgumentException`을 던집니다. 예를 들면 `invalid Base64 character '!' at index 10`(보이지 않거나 ASCII가 아닌 문자는 `U+00A0`처럼 표시)이나 `invalid % escape at index 3 in "100%zz"`입니다.

이들은 `String`의 내장 확장 메서드이기도 합니다.

```onion
"Hello".base64Encode().base64Decode()   // "Hello"
"Hi".hexEncode()
"4869".hexDecode()
"a b&c".urlEncode()
s.urlDecode()
```

<!-- en: 532ef96087 -->
## Url 모듈

웹 주소를 부분으로 나누고, 텍스트를 이어 붙이지 않고 조립합니다(`onion.Url`).

```onion
val api = Url::of("https://api.example.com/v1")
val page = api.child("users").child("Ann Lee").withQuery("page", 2)
println(page)                    // https://api.example.com/v1/users/Ann%20Lee?page=2

page.host()                      // "api.example.com"
page.port()                      // 443, the scheme's own when none is written
page.segments()                  // ["v1", "users", "Ann Lee"]
page.query("page")               // "2", or null when it is absent
page.resolve("../groups")        // https://api.example.com/v1/groups
```

| 호출 | 결과 |
|---|---|
| `Url::parse(text)` | 주소. 텍스트가 스킴과 호스트를 갖춘 주소가 아니면 `null` |
| `Url::of(text)` | 같지만 `IllegalArgumentException`을 던짐 |
| `u.scheme()`, `u.path()`, `u.fragment()` | 나머지 부분. `path`는 이스케이프된 그대로 |
| `u.query()`, `u.queryAll(name)` | 쿼리를 `Map`으로 줌. 반복된 이름의 모든 값 |
| `u.child(name)` | 쿼리를 뺀 한 단계 아래. 이름의 `/`는 이스케이프되고 `..`는 거부됨 |
| `u.withPath(path)`, `u.withFragment(text)` | 다른 경로나 프래그먼트로 바꿈 |
| `u.withQuery(name, value)`, `u.addQuery(name, value)`, `u.withoutQuery(name)` | 쿼리 값을 바꾸거나 더하거나 없앰 |
| `u.resolve(link)` | 그 페이지의 링크가 가리키는 곳 |

`Url`은 바뀌지 않습니다. 위의 메서드는 저마다 다른 `Url`을 줍니다. `Http`에는 텍스트로 넘기세요: `Http::get(u.toString())`.

<!-- en: b5a6d5288a -->
## Crypt 모듈

양쪽이 함께 가진 키로 텍스트나 바이트를 암호화합니다(`onion.Crypt`, AES-256-GCM).

```onion
val key = Crypt::newKey()                       // make it once, keep it in the environment
val hidden = Crypt::encrypt(key, "4111-1111")   // "v1.l40MPCTK..."
Crypt::decrypt(key, hidden)                     // "4111-1111"
```

- 키가 다르거나 텍스트의 한 글자라도 바뀌었으면 `Crypt::decrypt`는 `null`을 줍니다.
- `Crypt::encrypt`는 부를 때마다 다른 텍스트를 주므로, 같은 비밀 두 개가 같아 보이지 않습니다.
- 결과에는 글자, 숫자, `.`, `-`, `_`만 있으므로 쿠키, URL, 데이터베이스 열에 넣을 수 있습니다.
- 바이트에는 `Crypt::encryptBytes(key, bytes)`와 `Crypt::decryptBytes(key, hidden)`을 쓰세요.
- 키가 아닌 텍스트는 `IllegalArgumentException`을 던집니다.
- 로그인용 비밀번호에는 `Hash::password`를 쓰세요. 이것은 되돌릴 수 없습니다.

<!-- en: 9c08332662 -->
## Stats 모듈

숫자 리스트의 집계입니다(`onion.Stats`). `sum`은 요소 타입에 맞게 정확히 계산합니다. 다른 집계는 `List[Int]`, `List[Long]`, `List[Double]`을 받아 배정밀도로 계산합니다.

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.sum()             // 100   (an Int; Stats::sum(xs) is the same call)
Stats::average(xs)   // 25.0       Stats::median(xs)   // 25.0
Stats::min(xs) / Stats::max(xs)    // 10.0 / 40.0
Stats::variance(xs) / Stats::stddev(xs)
Stats::percentile(xs, 95.0)          // 38.5, which 95 % of the numbers do not exceed; 50.0 is the median
Stats::mode(["a", "b", "b"])         // "b", the most frequent value; null for an empty list
Stats::correlation([1, 2, 3], [2.0, 4.0, 6.0])   // 1.0; -1.0 when one falls as the other grows
```

`sum`은 `Int`, `Long`, `Double`, `Float`, `BigInteger`, `BigDecimal`의 리스트에 쓸 수 있습니다(`onion.typeclass.Numeric`을 통해). `Int`와 `Long`은 오버플로 시 `ArithmeticException`을 던지고, `BigDecimal`은 정확하며, `null` 요소는 건너뜁니다. 다른 요소 타입(`Short`, `Number`)의 리스트는 E0119이므로 `xs.sumBy { x -> x.doubleValue() }`라고 쓰세요. `Int` 리스트의 합계를 `Double`로 받으려면 `(xs.sum() as Double)`이라고 씁니다.

`xs.min()`과 `xs.max()`는 다른 메서드로, 리스트 자체의 것입니다. 요소 타입을 돌려주고, 빈 리스트에는 `NoSuchElementException`을 던집니다. `Stats::min`과 `Stats::max`는 `Double`을 돌려주고, 빈 리스트에는 `0.0`입니다.

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.min()             // 10   (Int — the list's own min, not onion.Stats::min)
Stats::min(xs)       // 10.0 (Double, and 0.0 rather than a throw for [])
```

<!-- en: 09e6753e9f -->
## Format 모듈

로캘과 관계없이 읽기 좋은 서식입니다(`onion.Format`). 자릿수 구분, 소수, 크기, 시간 길이를 다룹니다. 정수의 천 단위 구분에는 `Format::integer`를 쓰세요. `Format::number`는 `Double`을 자릿수로 구분하고 정해진 소수 자리로 반올림합니다.

```onion
Format::integer(1234567)          // "1,234,567"  (thousands separator / digit grouping)
Format::number(1234.5678, 2)      // "1,234.57"
Format::fixed(3.14159, 2)         // "3.14"
Format::percent(0.756, 1)         // "75.6%"; percent(0.756) is "76%"
Format::bytes(1536)               // "1.5 KB"  (1024-based)
Format::duration(3661)            // "1h 1m 1s"
Format::duration(java.time.Duration::ofMillis(2500))   // "2s 500ms"
Format::parseDuration("1h30m")    // a java.time.Duration; also "2d 4h", "1.5s", "250ms", "PT1H30M"; null for "90"
Format::ordinal(21)               // "21st"
Format::format(java.time.LocalDate::of(2026, 12, 24), "d MMM yyyy")   // "24 Dec 2026"; any java.time value; also date.format("...")
```

문자열 안에서는 콜론 뒤에 형식을 씁니다. `printf`의 형식에서 `%`를 뺀 것입니다.

```onion
val price = 1234.5
val n = 42
println("#{price:.2f}")       // 1234.50
println("#{price:,.2f}")      // 1,234.50
println("#{price:,}")         // 1,234.5: the decimals stay as they are
println("#{n:05d}")           // 00042
println("#{n:x}")             // 2a
println("#{0.1256:.1%}")      // 12.6%
println("[#{price,12:.1f}]")  // [      1234.5]: 12 columns wide
```

| 문자 | 대상 |
|---|---|
| `f`, `e`, `%` | 모든 수. `%`는 100을 곱합니다 |
| `d`, `x`, `X`, `o` | 정수. 다른 수는 `IllegalArgumentException`을 던집니다 |

`Format::number(price, ",.2f")`는 변수에 담은 형식으로 같은 일을 합니다. 소수점은 로캘과 상관없이 항상 `.`입니다.

각 함수는 해당 숫자 타입의 내장 확장 메서드이기도 합니다(`integer`/`bytes`/`duration`/`ordinal`은 `Long`, `number`/`fixed`/`percent`는 `Double`).

```onion
(1536L).bytes()                   // "1.5 KB"
(3661L).duration()                // "1h 1m 1s"
(21L).ordinal()                   // "21st"
(0.756).percent(1)                // "75.6%"
(3.14159).fixed(2)                // "3.14"
```

<!-- en: 9afda27306 -->
## Text 모듈

콘솔 텍스트 배치입니다(`onion.Text`). 줄바꿈, 들여쓰기, 정렬된 표를 다룹니다.

```onion
Text::wrap("a long sentence ...", 40)   // List of wrapped lines
Text::indent("a\nb", "> ")              // "> a\n> b"
Text::dedent("    a\n    b")            // "a\nb"

Text::table([["Name", "Dept"], ["Alice", "Eng"], ["Bob", "Sales"]])
// Name   Dept
// Alice  Eng
// Bob    Sales

// With a header, cells may be of any type, and numbers line up on the right.
Text::table(["Item", "Qty"], [["Apple", 5], ["Melon", 12]])
// Item   Qty
// -----  ---
// Apple    5
// Melon   12
```

`wrap`과 `table`은 너비를 터미널 열 수로 셉니다. 전각 문자(일본어, 중국어, 한국어)는 두 열입니다. `wrap`은 공백에서, 그리고 전각 문자 사이에서도 줄을 바꾸므로 공백이 없는 텍스트도 줄바꿈됩니다.

```onion
Text::wrap("吾輩は猫である。名前はまだ無い。", 10)
// ["吾輩は猫で", "ある。名前", "はまだ無", "い。"]
```

닫는 문장 부호(`。`, `」`)는 줄 첫머리에 오지 않고, 여는 괄호(`「`)는 줄 끝에 오지 않습니다. 한국어는 단어를 공백으로 구분하므로 한국어 단어는 나뉘지 않습니다. `Text::wrap("나는 학교에 갑니다", 10)`은 `["나는", "학교에", "갑니다"]`입니다.

각 함수는 해당 타입의 내장 확장 메서드이기도 합니다(`wrap`/`indent`/`dedent`는 `String`, `table`은 `List`).

```onion
"a long sentence ...".wrap(40)    // List of wrapped lines
"a\nb".indent("> ")                // "> a\n> b"
[["Name", "Dept"], ["Alice", "Eng"]].table()
```

<!-- en: 0033bf8ce0 -->
## Proc 모듈

스크립트에서 프로세스를 실행합니다(`onion.Proc`).

```onion
val r = Proc::capture("git", "status")  // r.status() / r.stdout() / r.stderr() / r.succeeded() / r.failed()
r.lines()                               // stdout as a List[String]
Proc::run("ls", "-la")                  // stdout as String (throws on failure)
Proc::exec("make", "build")             // exit code, output passes through
Proc::run(["git", "log"] + options)     // each of them also takes the command as a List
Proc::captureIn("/tmp", "ls")           // ...In variants set the working directory
Proc::runIn("/tmp", "ls")               // like run, but in the given working directory
Proc::execIn("/tmp", "make", "build")   // like exec, but in the given working directory
```

각 명령은 셸 없이 직접 실행됩니다. 파이프, 리디렉션, `&&`가 든 문자열은 해석되지 않고 그대로 운영체제에 전달됩니다. 셸 문법이 필요하면 셸을 직접 실행하세요: `Proc::capture("sh", "-c", "ls | wc -l")`.

`Proc::command`는 인수 외에 다른 설정이 필요한 명령을 만듭니다.

```onion
val sorted = Proc::command("sort", "-r")
  .input("b\na\n")              // its standard input; without it, the input is empty
  .env("LC_ALL", "C")           // on top of the inherited variables; null removes one
  .dir("/tmp")                  // working directory
  .timeoutSeconds(5)            // or timeoutMillis(n)
  .run()                        // or capture() or exec(), as above
```

- 각 단계는 새 명령을 반환하므로, 하나를 보관해 두고 다시 실행할 수 있습니다.
- 제한 시간을 넘긴 명령은 그 명령이 시작한 프로세스와 함께 중지됩니다. 이때 `run()`과 `exec()`는 예외를 던지고, `capture()`는 `timedOut()`이 true인 결과를 반환합니다.

끝날 때까지 기다리지 않는 실행 방법이 두 가지 더 있습니다.

```onion
val status = Proc::command("make", "test").eachLine { line -> println("> " + line) }

try (val api = Proc::command("node", "api.js").start()) {
  println(Http::get("http://localhost:3000/health"))
}                                       // stopped here
```

- `eachLine`은 표준 출력의 줄이 나올 때마다 블록을 실행하고 종료 상태를 반환합니다. 블록에서 예외가 나면 명령이 중지됩니다.
- `start()`는 `Proc.Running`을 반환합니다: `isRunning()`, `pid()`, `await()`(종료 상태), `stop()`, `timedOut()`. `stop()`은 명령이 시작한 프로세스도 끝내며, 5초 뒤에도 남아 있는 것은 강제로 종료합니다.
- `start { line -> ... }`는 표준 출력의 각 줄에 대해 다른 스레드에서 블록도 실행합니다. 서버의 "listening"을 여기서 기다리세요.
- 표준 오류는 콘솔로 나가며, `start()`의 표준 출력도 마찬가지입니다.

<!-- en: a8fa4fa521 -->
## Args 모듈

명령줄 인수를 파싱합니다(`onion.Args`).

```onion
val parsed = Args::parse(args)
parsed.flag("verbose")                  // --verbose
parsed.option("out", "a.out")           // --out path (with default)
parsed.option("out")                    // --out path, or null if absent
parsed.intOption("level", 3)              // default only when absent; "--level x" throws
parsed.positional()                     // List of non-option arguments
```

`flag`/`option`을 `positional()`보다 먼저 부르세요. `--name value`는 옵션일 수도 있고, 플래그와 위치 인수일 수도 있으며, 물어보는 시점에 정해집니다. 먼저 읽은 `positional()`에는 그 값이 없습니다.

<!-- en: 15efa2a1fc -->
## Cli 모듈

최상위 `def main(...)`과 `tool`이 인수를 읽을 때 쓰는 것입니다(`onion.Cli`, [tool과 권한](../guide/tools.md) 참고). 인수를 직접 읽으려면 위의 `Args`를 쓰세요. `Cli`는 생성된 코드와 같은 규칙이 필요한 스크립트를 위한 것입니다.

```onion
import { onion.Cli; }

// spec entries: "name" (positional), "name=" (--name VALUE), "name?" (--name switch)
val args: String[] = Cli::parse(rawArgs, "path,top=,verbose?")

// "name*" takes every argument left, "name*=" is a flag that may be repeated
val more: String[] = Cli::parse(rawArgs, "files*,tag*=")
val files = Cli::listOf("<files>", "String", more[0])       // a List of its values
val levels = Cli::constants("tag", Level::class, Cli::listOf("tag", "String", more[1]))  // of an enum

Cli::parseInt("count", "5")             // typed conversion; exits with a usage
Cli::parseLong("size", "100")           // message (not an exception) on a bad value
Cli::parseDouble("ratio", "3.14")
Cli::parseBoolean("loud", "true")       // accepts true/false only, unlike Boolean::parseBoolean

Cli::rest(rawArgs, 2)                   // trailing positionals from index 2 on, for a String[] rest param
Cli::requireArgs(rawArgs, 1, "<name> [more...]")  // usage-and-exit if fewer than 1 argument given

Cli::kebab("makeSample")                // "make-sample": the flag spelling usage shows
```

플래그 항목은 자기 이름과 kebab-case 표기에 모두 일치하므로, `"makeSample?"`은 `--make-sample`과 `--makeSample`을 받습니다.

`Cli::tryParse(args, specString)`은 `Outcome[String[]]`을 반환합니다. 아무것도 출력하지 않고 종료하지도 않습니다.

<!-- en: 33da8b06c7 -->
## 컬렉션 메서드

리스트, 집합, 맵, 배열에는 임포트 없이 쓸 수 있는 다음 메서드가 있습니다.

```onion
xs.map { x -> x * 2 }.filter { x -> x > 0 }
people.sortedBy { p -> p.age() }        // a new List, youngest first
people.sortedBy { p -> [-p.age(), p.name()] }   // oldest first, then by name
```

키가 List나 `Pair`이면 부분별로 차례로 비교합니다. null 키가 맨 앞에 옵니다.

배열도 `List`를 돌려주며, `Int[]`나 `Byte[]`도 그렇습니다. `bytes.map { b -> b & 0xff }`는 `List[Int]`입니다.

<!-- en: c6b033e6dc -->
### 컬렉션 만들기

| 만들 것 | 쓰는 법 |
|---|---|
| 리스트 | `[1, 2, 3]`, 또는 타입을 선언한 `[]` |
| 맵 | `["a": 1]`, 또는 타입을 선언한 `[:]` |
| 집합 | `[1, 2].toSet`, 또는 `new HashSet[Int]()` |
| 연속된 정수 | `0..<5`(리스트는 `(0..<5).toList`) |
| 간격이 있는 정수 | `(0..<10).step(2)`, 즉 `[0, 2, 4, 6, 8]` |
| 맵 항목 | `new AbstractMap.SimpleEntry[String, String]("name", "Alice")` |
| 배열로 만든 리스트 | `args.toList` |
| 변경할 수 없는 리스트 | `Collections::unmodifiableList(xs)` |

호출할 수 있는 `Colls::` 클래스는 없습니다. `Colls::map(xs, f)`는 E0003이므로 `xs.map(f)`라고 쓰세요.

<!-- en: e802a289f3 -->
### 리스트, 집합, 맵 유틸리티

모두 체인으로 이어 쓸 수 있습니다.

```onion
xs.concat(ys)                     // elements of xs followed by elements of ys
xs + ys                           // same as concat (also xs.plus(ys), xs += ys); a new List
xs.associateBy { x -> key(x) }    // Map key -> element; a later element wins a shared key
xs.associateWith { x -> f(x) }    // Map element -> f(element), in order
xs.toMap { x -> new Pair(k, v) }  // Map of the pairs, in order; the later one wins
xs.indexOfFirst { x -> x > 6 }    // index of the first match, or -1
xs.maxOrNull()  // like max()/min(), but null for an empty list
xs.minOrNull()
foreach (i, x) in xs.withIndex() { ... }   // withIndex(): ordered Map index -> element
xs.mapNotNull { x -> f(x) }       // map, without the nulls f gives
xs.filterIsInstance(Circle::class) // the elements that are a Circle, as a List[Circle]
xs.reversed()                     // from the last to the first; also (1..3).reversed()
xs.mapIndexed { i, x -> x + i }   // map with each element's index
xs.forEachIndexed { i, x -> ... } // forEach with each element's index
[[1, 2], [3, 4]].flatten()        // [1, 2, 3, 4] - one level of nesting removed
xs.flatMap { x -> [x, x] }        // maps each element to a list, a set or a range (`1..x`), then flattens one level
                                   // (bind is an alias, used by do[List] { x <- xs; ... })
xs.partition { x -> x > 1 }       // [matching, nonMatching] - two Lists
xs.zip(ys)                        // a List[Pair[A, B]]: `foreach (x, y) in xs.zip(ys)`
xs.zip(ys) { x, y -> x * y }      // the function of each pair
xs.toSet()                        // Set built from xs's elements
xs.distinct()                     // duplicates removed, first-seen order preserved
xs.slice(0, 2)                    // sublist [0, 2), clamped into range
xs.sorted()                       // new List, ascending (elements must be Comparable)
xs.sortedDescending()             // new List, descending
xs.sortedByDescending { x -> x }  // like sortedBy, but descending
xs.head()                         // first element, or null if empty (alias for first)
xs.first()                        // first element, or null if empty
xs.last()                         // last element, or null if empty
xs.tail()                         // all but the first element (throws on an empty list)
xs.take(2) / xs.drop(1)           // first n elements / all but the first n; n is clamped
xs.takeLast(2) / xs.dropLast(1)   // last n elements / all but the last n; n is clamped
xs.takeWhile { x -> x < 3 }       // longest leading run matching the predicate
xs.dropWhile { x -> x < 3 }       // xs with that leading run removed
xs.zip(ys)                        // Pair(x0, y0), Pair(x1, y1), ... - as many as the shorter list has
xs.zip(ys).toMap()                // Map x0 -> y0, ...: from a list of Pair or of Map.Entry; the later one wins
xs.groupBy { x -> x % 2 }         // Map from key to the List of elements with that key
xs.join(", ", "[", "]")           // "[1, 2, 3]" - with a prefix and a suffix
xs.mkString(", ")                 // "1, 2, 3" - joins elements into a String (join is an alias)
xs.isNotEmpty()                   // true - the negation of isEmpty
m.filterMap { k, v -> k == "name" }   // Map with only the matching entries
xs.any { x -> x > 1 }             // true if some element matches
xs.all { x -> x > 0 }             // true if every element matches
xs.none { x -> x > 5 }            // true if no element matches
xs.find { x -> x > 1 }            // first matching element, or null
xs.reduce { a, b -> a + b }       // combined from the left; null for an empty list
xs.forEach { x -> println(x) }    // runs an action per element, returns nothing
xs.count { x -> x > 1 }           // how many elements match
xs.scan(0) { acc, x -> acc + x }  // [0, x0, x0 + x1, ...] - fold that keeps every step
xs.reverse()                      // new List, elements in reverse order
xs.contains(2)                    // true if some element equals 2
xs.isEmpty()                      // true if xs has no elements
xs.size()                         // element count
m.get("key")                      // value for "key", or null if absent
m.containsKey("key")              // true if the map has a "key" entry
args.toList                       // a Java array (e.g. main's String[]) as a List
xs.toIntArray                     // a List[Int] as an Int[]; also toLongArray, toDoubleArray, toByteArray
```

`contains`, `isEmpty`, `size`, `get`, `containsKey`, `forEach`는 컬렉션 자체의 Java 메서드입니다. Java에서 온 리스트가 `null`일 수 있으면 `xs?.forEach(action)`이라고 쓰세요.

<!-- en: d7d4f5d98b -->
### 나누기, 윈도, 선택 함수로 집계하기

이것들도 체인으로 이어 쓸 수 있습니다.

```onion
xs.chunked(3)                     // [[1,2,3],[4,5,6],[7]] - batches of at most 3, last may be smaller
xs.windowed(3)                    // [[1,2,3],[2,3,4],[3,4,5]] - sliding windows, one step at a time
ps.sumBy((p) -> p.age())          // Int - sum of the selector, typed by it as sum is (Long, Double, ...)
ps.averageBy((p) -> p.age())      // Double - average of the selector, 0.0 if empty
ps.maxBy((p) -> p.age())          // the element with the greatest key, null if empty
ps.minBy((p) -> p.born())         // the element with the smallest key: a number, a date, an amount, a string

xs.chunked(2).map { b -> (b as List).size() }   // chains like any other pipeline stage
```

<!-- en: 1895f1992e -->
## Http

HTTP 클라이언트 유틸리티입니다(Java 11 이상의 HttpClient 사용).

<!-- en: badaf40bdc -->
### GET 요청

```
Http::get(url): String
Http::get(url, headers): String    // headers: ["Name1", "Value1", ...]
```

<!-- en: 65b7cc1e2b -->
### POST 요청

```
Http::post(url, body): String
Http::postJson(url, jsonBody): String    // Sets Content-Type: application/json
Http::post(url, body, headers): String   // headers: as for get
```

<!-- en: 3cc72fd353 -->
### 응답 객체

```
Http::getResponse(url): Response                  // status/body/headers, instead of just the body
Http::getResponse(url, headers): Response         // headers: as for get
Http::postResponse(url, body): Response
Http::postResponse(url, body, headers): Response
```

`Response`에는 접근자 `status(): Int`, `body(): String`, `headers(): List`가 있습니다(괄호 없는 `r.status`도 같은 메서드를 부릅니다). `isOk(): Boolean`(2xx), `isError(): Boolean`(4xx/5xx), `header(name): String?`(대소문자를 가리지 않고 그 헤더의 첫 값)도 있습니다. 본문뿐 아니라 상태 코드나 헤더가 필요할 때 쓰세요.

<!-- en: 77893e94cb -->
### 요청 만들기

임의의 메서드, 사용자 지정 헤더, 본문, 제한 시간이 필요하면 요청을 만들어 `send()`로 보냅니다. `send()`는 `Result[Http.Response, Http.HttpFailure]`(위의 Result 모듈 참고)를 반환하며, 두 결과를 구분합니다.

- **`Ok(response)`**: *상태 코드가 무엇이든* 서버가 응답했습니다. 404나 500도 `Ok`이므로, `Response`의 `status`, `isOk()`, `isError()`를 확인하세요.
- **`Err(failure)`**: 응답이 오지 않았습니다. `Http.HttpFailure`가 이유를 알려 줍니다.

```
val r = Http::request("POST", "https://api.example.com/v1/messages")
  .header("content-type", "application/json")
  .header("x-api-key", key)
  .body(json)
  .timeoutSeconds(120)
  .send()                                  // Result[Http.Response, Http.HttpFailure]

if r.isOk() {
  val res = r.get()
  if res.isError() {
    IO::println("the API said no: #{res.status} #{res.body}")
  } else {
    IO::println(res.body)
  }
} else {
  val f = r.getError()
  f.kind() match {
    case "timeout" => IO::println("gave up after 120 s")
    case "connect" => IO::println("could not reach #{f.url()}: #{f.message()}")
    case _ => IO::println("connection broke: #{f.message()}")
  }
}
```

두 결과를 경우별로 매칭할 수도 있습니다. 바인딩의 타입은 `Result`의 타입 인수에서 오므로 `ok.value()`는 `Http.Response`, `no.error()`는 `Http.HttpFailure`이고, `match`에 `case _`가 필요 없습니다.

```
Http::request("GET", url).send() match {
  case ok: Result.Ok => IO::println("HTTP #{ok.value().status}")
  case no: Result.Err => IO::println("no response (#{no.error().kind()})")
}
```

`Result`의 일반적인 결합 메서드를 쓸 수 있습니다. `fold`는 두 결과를 하나의 값으로 만들고, `map`은 응답을 다루며, `do[Result]`는 요청을 이어 가다가 응답을 받지 못한 첫 요청에서 멈춥니다.

```
val line = r.fold((f) -> "no response: #{f.kind()}", (res) -> "HTTP #{res.status}")
val body = r.map { res -> res.body }.getOrElse("")
val both = do[Result] {
  a <- Http::request("GET", urlA).send()
  b <- Http::request("GET", urlB).send()
  yield a.status + b.status
}
```

응답이 없으면 그냥 멈춰도 되는 스크립트에는 `sendOrThrow()`를 쓰세요. `Response`를 반환하고, 원래 예외인 `java.net.http.HttpTimeoutException`이나 다른 `java.io.IOException`을 그대로 던집니다. 반면 `send().getOrThrow()`는 실패의 텍스트를 `RuntimeException`으로 감쌉니다.

```
Http::request(method, url): Http.Request   // method sent as written: "GET", "PUT", "PATCH", ...
  .header(name, value)                     // adds a header (a repeated name is sent twice)
  .headers(pairs)                          // adds ["Name1", "Value1", ...]
  .body(text)                              // UTF-8 body; without one, no body is sent
  .bodyBytes(bytes)                        // a body that is not text
  .timeoutSeconds(n) / .timeoutMillis(n)   // per-request timeout (default: none)
  .send(): Result[Http.Response, Http.HttpFailure]
  .sendOrThrow(): Http.Response            // throws on no response
  .download(path): Long                    // writes the body to a file; its size

Http.HttpFailure                           // a value, never thrown
  .kind(): String                          // "timeout" | "connect" | "io"
  .isTimeout() / .isConnect(): Boolean
  .method() / .url() / .message(): String
  .cause(): Throwable                      // the underlying exception
```

- `kind`는 다음 중 하나입니다.
  - `"timeout"`: 요청의 제한 시간이 지났습니다.
  - `"connect"`: 연결되지 않았습니다. 거부, 알 수 없는 호스트, 도달 불가, 30초 연결 제한 시간, TLS 핸드셰이크 실패가 해당합니다.
  - `"io"`: 보내거나 받는 도중에 연결이 끊어졌습니다.
- 요청에 제한 시간이 있든 없든 연결은 30초로 제한됩니다.
- `Request`는 불변입니다. 각 단계가 새 요청을 반환하므로, 인증 헤더가 있는 기본 요청을 공유하고 확장할 수 있습니다.
- 프로그래밍 오류는 결과로 다루지 않습니다. 그래서 `send()`가 아니라 잘못을 적은 단계에서 `IllegalArgumentException`을 던집니다. 다음이 해당합니다.
  - 형식이 잘못된 URL이나 메서드
  - null인 헤더 이름이나 값
  - JDK 클라이언트가 직접 관리하는 헤더(`Host`, `Content-Length` 등)
  - 양수가 아닌 제한 시간
- 사용자 입력처럼 프로그램 밖에서 온 URL은 프로그래밍 오류가 아닙니다. 먼저 확인하세요: `if !Http::isUrl(text) { ... }`. 이것은 텍스트만 보므로, 호스트가 여러분의 내부 네트워크에 있을 수도 있습니다.
- 효과: 요청을 만드는 것은 순수합니다. `send()`/`sendOrThrow()`는 `net`이고, `download`는 `net`과 `write`입니다. `--plan`은 만드는 단계를 거슬러 리터럴 URL을 찾아 그 호스트를 보여 줍니다(`net api.example.com`).

<!-- en: 8762da3d53 -->
### 바이너리 본문과 내려받기

```
Http::getBytes(url): byte[]
Http::download(url, path): Long          // streams to disk; returns the size in bytes
response.bytes(): byte[]                 // on any Http.Response
```

- 상태 코드가 2xx가 아니면 `getBytes`와 `download`는 `IOException`을 던집니다. 오류 페이지가 파일로 저장되는 일은 없습니다.
- `download`는 본문 전체를 메모리에 두지 않습니다. 모두 도착한 뒤에야 파일이 나타나므로, 연결이 끊겨도 이전 파일은 그대로입니다.
- 헤더가 필요한 내려받기에는 요청을 만드세요: `Http::request("GET", url).header("Authorization", "Bearer t").download("report.pdf")`.
- `response.body()`는 서버가 알려 준 문자 집합으로 디코딩하고, 알려 주지 않으면 UTF-8을 씁니다.

<!-- en: 304bc77c80 -->
### 그 밖의 메서드

```
Http::put(url, body): String
Http::delete(url): String
```

<!-- en: 4e94fc105a -->
### WebSocket 클라이언트

`Http::webSocket(url)`은 양쪽이 원할 때 언제든 보낼 수 있는 연결을 엽니다.

```onion
import { onion.Http }

try (val socket = Http::webSocket("wss://example.com/feed", ["Authorization", "Bearer t"])) {
  socket.send("subscribe")
  socket.eachText { text -> println(text) }
}
```

| 메서드 | 하는 일 |
|---|---|
| `send(text)`, `send(bytes)` | 메시지를 보냄 |
| `receive()` | 다음 메시지를 텍스트로 기다림. 연결이 닫혔으면 null |
| `receive(millis)` | 그 시간이 지나면 포기하고 null을 줌. `isOpen()`으로 두 경우를 구별함 |
| `receiveBytes()` | 다음 메시지를 바이트로 줌 |
| `eachText { text -> }` | 연결이 닫힐 때까지 메시지마다 실행 |
| `close()`, `isOpen()`, `closeStatus()` | 연결을 끝냄, 열려 있는지, 상대가 닫을 때 준 상태 코드 |

- 헤더는 선택 사항이며, 이름과 값을 번갈아 씁니다.
- 연결할 수 없으면 `IOException`이고, 서버가 거부했으면 상태 코드가 들어 있습니다(`the server answered 404`).
- 연결이 끊기면 `receive()`가 `IOException`을 던집니다. 정상적으로 끝나면 null을 줍니다.
- 메시지는 가져갈 때까지 순서대로 기다립니다. 기다리는 메시지가 1000개가 되면 보내는 쪽도 기다려야 합니다.

<!-- en: c27a663dfd -->
### URL 유틸리티

```
Http::isUrl(str): Boolean                // an absolute http or https URL
Http::encodeUrl(str): String
Http::decodeUrl(str): String            // same as Codec::urlDecode
Http::buildQuery(params): String        // params: alternating keys and values
Http::buildUrl(baseUrl, params): String // appends "?"/"&" + buildQuery(params)
```

<!-- en: 696d5ce6dd -->
### 예제

```
val response: String = Http::get("https://api.example.com/data");
val data: Object = Json::parse(response);

val postResponse: String = Http::postJson(
  "https://api.example.com/users",
  "{\"name\": \"Bob\"}"
);
```

<!-- en: 3cc1c0c1a1 -->
## HttpResource

`http"…"` 리터럴(동적 형태는 `http(url)`) 뒤에 있는 객체로, `onion.Resources::http`가 반환합니다. URL 하나와 그 엔드포인트에 대한 요청 메서드를 묶은 것이므로, 가져와서 해석하는 일을 식 하나로 쓸 수 있습니다.

```onion
val h = http"https://api.example.com/users"
h.url()                                // the underlying URL string

h.get()                                // GET, response body as String
h.get(["Authorization", "Bearer t"])   // GET with headers (alternating names/values)
h.getJson()                            // GET, body parsed as JSON (see Json::parse)
h.bytes()                              // GET, response body as byte[]; throws unless 2xx
h.download("users.zip")                // GET to a file, streamed; throws unless 2xx

h.post("body text")                    // POST, response body as String
h.postJson("{\"name\": \"Bob\"}")      // POST with Content-Type: application/json
h.put("body text")                     // PUT, response body as String
h.delete()                             // DELETE, response body as String
```

`read(shape)`는 GET 요청을 보내고, 넘겨준 `Shape[T]`로 본문을 해석합니다. 전송이나 해석에 실패하면 결과 `Defect`에 이 URL이 들어가므로 *어느 엔드포인트*인지 알 수 있습니다.

```onion
val o: Outcome[Config] = http"https://api.example.com/config".read(shape)   // Outcome[T], not an exception
```

`eachLine(shape)`는 GET 요청을 보내고 응답 본문의 한 줄에서 값 하나를 읽습니다. 성공한 줄과 실패한 줄의 `Defect`를 모두 남기며, 각각 응답에서의 줄 위치가 있습니다. 전송 실패는 예외가 아니라 결함 하나입니다.

```onion
val results: List[Outcome[Row]] = http"https://api.example.com/feed".eachLine(shape)
```

`request(method)`는 이 리소스의 URL이 채워진 `Http::request`의 요청 만들기를 돌려줍니다. 헤더, 제한 시간, 임의의 메서드의 본문, 응답 상태 코드처럼 위의 메서드로 안 되는 일에 쓰세요.

```onion
val res = http"https://api.example.com/x".request("GET")
  .header("Authorization", "Bearer t")
  .timeoutSeconds(5)
  .send()                                // Result[Http.Response, Http.HttpFailure]
```

---

<!-- en: 6d1a0c8fca -->
## DateTime

에포크 밀리초를 쓰는 날짜와 시간 유틸리티입니다.

<!-- en: 0a1db92965 -->
### 현재 시각

```
DateTime::now(): Long              // Current epoch milliseconds
DateTime::nowString(): String      // ISO format (local timezone)
DateTime::nowString(pattern): String
```

<!-- en: b7a8ecfb8a -->
### 파싱

```
DateTime::parse(isoString): Long
DateTime::parse(dateTime, pattern): Long
```

`parse(isoString)`은 `2026-11-11`, `2026-11-11T10:00[:00]`(현지 시간대), 그리고 `Z`나 시차가 붙은 값(`2026-11-11T10:00:00+09:00`)을 받습니다. 마지막 것은 정확한 시점입니다.

<!-- en: 86885d20b2 -->
### 서식

```
DateTime::format(epochMillis): String
DateTime::format(epochMillis, pattern): String
```

<!-- en: 2e46e64276 -->
### 구성 요소

```
DateTime::year(epochMillis): Int
DateTime::month(epochMillis): Int       // 1-12
DateTime::day(epochMillis): Int         // 1-31
DateTime::hour(epochMillis): Int        // 0-23
DateTime::minute(epochMillis): Int      // 0-59
DateTime::second(epochMillis): Int      // 0-59
DateTime::dayOfWeek(epochMillis): Int   // 1=Monday, 7=Sunday
DateTime::dayOfYear(epochMillis): Int   // 1-366
```

<!-- en: 7bb9322309 -->
### 계산

```
DateTime::addDays(epochMillis, days): Long
DateTime::addHours(epochMillis, hours): Long
DateTime::addMinutes(epochMillis, minutes): Long
DateTime::addSeconds(epochMillis, seconds): Long
DateTime::addMonths(epochMillis, months): Long
DateTime::addYears(epochMillis, years): Long
```

`addDays`, `addMonths`, `addYears`는 달력의 날짜를 옮기고, 서머타임이 바뀌는 시기를 지나더라도 현지 시각을 유지합니다. `addHours`, `addMinutes`, `addSeconds`는 실제 경과 시간을 더합니다.

<!-- en: 453bd32ab3 -->
### 비교

```
DateTime::diff(time1, time2): Long        // Difference in milliseconds
DateTime::diffDays(time1, time2): Int
DateTime::diffHours(time1, time2): Long   // whole hours / minutes / seconds
DateTime::diffMinutes(time1, time2): Long
DateTime::diffSeconds(time1, time2): Long
DateTime::isBefore(time1, time2): Boolean
DateTime::isAfter(time1, time2): Boolean
DateTime::dayName(epochMillis): String    // "Friday"  (English, locale-independent)
DateTime::monthName(epochMillis): String  // "March"
```

<!-- en: 8e0293152e -->
### 만들기

```
DateTime::of(year, month, day): Long
DateTime::of(year, month, day, hour, minute, second): Long
DateTime::today(): Long                 // = startOfDay(now())
DateTime::startOfDay(epochMillis): Long
DateTime::endOfDay(epochMillis): Long
```

<!-- en: d7fed8272b -->
### 예제

```
val now: Long = DateTime::now();
IO::println("Today: " + DateTime::format(now, "yyyy-MM-dd"));

val tomorrow: Long = DateTime::addDays(now, 1);
IO::println("Tomorrow: " + DateTime::format(tomorrow));

val birthday: Long = DateTime::of(1990, 5, 15);
val age: Int = DateTime::diffDays(now, birthday) / 365;
```

---

<!-- en: 37ba999a73 -->
## Net

TCP 소켓입니다. `Http`는 요청을 보내지만, 이 모듈은 어떤 프로토콜이든 쓸 수 있고 연결도 받습니다.

<!-- en: 76959cd1ea -->
### Net::connect

```onion
val conn = Net::connect("example.com", 80)
conn.writeLine("GET / HTTP/1.0")
conn.writeLine("Host: example.com")
conn.writeLine("")
IO::println(conn.readAll())
conn.close()
```

`Net::connect(host, port, timeoutMillis)`는 그 시간이 지나면 포기합니다. 운영체제의 기본 제한 시간은 패킷이 유실되면 1분을 넘기도 합니다.

연결은 `readLine()`(스트림이 끝나면 null), `readAll()`(UTF-8, 상대가 닫을 때까지), `readBytes()`로 읽고, `write(text)`, `writeLine(text)`(줄 단위 프로토콜이 기대하는 CRLF를 덧붙임), `writeBytes(bytes)`로 씁니다. 쓸 때마다 바로 보내므로 버퍼에 남는 것이 없습니다. `timeout(millis)`는 읽기의 대기 시간을 제한하고, `closeWrite()`는 쓰기만 닫아 끝을 알리면서 계속 읽을 수 있게 합니다. `close()`는 여러 번 불러도 되고, `conn.isClosed()`는 이미 닫혔는지 알려 줍니다.

<!-- en: 9b6c3e30e0 -->
### Net::listen

```onion
val listener = Net::listen("localhost", 0, 4)   // 0 asks the OS for a free port
IO::println("listening on " + listener.port())

val peer = listener.accept()
peer.writeLine("hello " + peer.remoteAddress())
peer.close()
listener.close()
```

포트 0은 운영체제에 빈 포트를 요청하며, `port()`가 선택된 포트를 알려 줍니다. 덕분에 번호를 추측하지 않고 서버를 테스트할 수 있습니다. `"localhost"`에 바인딩하면 네트워크에 노출되지 않고, 호스트로 `null`을 넘기면 모든 로컬 주소에 바인딩합니다. `accept()`에서 기다리는 스레드를 풀어 주려면 리스너를 닫으세요. `listener.isClosed()`는 닫혔는지 알려 줍니다.

`Net::listen(port)`는 마지막 경우의 줄임꼴입니다. 기본 대기열 50으로 모든 로컬 주소에 바인딩하며, `Net::listen(null, port, 50)`과 같습니다.

실패에는 실패한 주소가 들어 있으므로, Onion의 `catch`에서는 "connection refused"뿐 아니라 호스트도 알 수 있습니다.

---

<!-- en: 1568392534 -->
## Server

Onion으로 작성된, 의존성이 없는 HTTP/1.1 및 WebSocket 서버입니다.

<!-- en: 1151ded1ef -->
### Server::start

```onion
val server = Server::start("localhost", 8080)
server.get("/hello/:name") { req -> Server::text("hi " + req.param("name")) }
server.await()
```

`Server::start(port)`는 모든 로컬 주소에, `Server::start(host, port)`는 한 주소에 바인딩합니다. 포트 0은 운영체제에 빈 포트를 요청하며, 그 뒤 `port()`가 번호를 알려 줍니다. `await()`는 프로세스가 끝날 때까지 기다립니다. `stop()`은 서버를 멈춥니다([서버 멈추기](#stopping) 참고).

<!-- en: 728911f4e7 -->
### 라우팅

라우트는 메서드와 경로입니다. `:name`으로 쓴 구간은 어떤 구간과도 일치하며, `req.param("name")`이 디코딩된 값을 반환합니다.

```onion
server
  .get("/todos/:id") { req -> Server::text("todo " + req.param("id")) }
  .post("/todos") { req -> Server::text(req.body()).withStatus(201) }
  .delete("/todos/:id") { req -> Server::status(204, "") }
```

| 메서드 | 처리하는 요청 |
|---|---|
| `get`, `post`, `put`, `delete`, `patch` | 해당 HTTP 메서드. `get`은 HEAD에도 응답 |
| `route(method, path, handler)` | `"OPTIONS"` 같은 그 밖의 메서드 |
| `handle(path, handler)` | 모든 메서드 |
| `files(prefix, directory)` | 디렉터리 아래의 파일(아래 참고) |
| `spa(directory)` | 단일 페이지 앱: 앱의 파일과, 앱이 직접 처리하는 주소를 위한 `index.html` |
| `handleAll(handler)` | 다른 무엇과도 일치하지 않은 요청 |

- **더 구체적인 라우트가 우선합니다.** 추가한 순서와 관계없이 `/todos/:id`보다 `/todos/new`가 선택됩니다.
- **`handleAll`이 없으면**, 아는 경로에 다른 메서드로 온 요청은 `Allow` 헤더가 있는 405이고, 모르는 경로는 404입니다.
- **핸들러가 예외를 던지면** 500입니다. 서버는 계속 동작합니다.

경로를 패턴으로 골라야 할 때는 `handleAll`에서 `match`로 나눌 수도 있습니다.

```onion
server.handleAll((req) -> req.path() match {
  case re"/users/(\d+)" (id) => Server::json("{\"id\":" + id + "}")
  case "/health" => Server::text("ok")
  case _ => Server::notFound()
})
```

<!-- en: 30ab5ba745 -->
### 정적 파일

```onion
server.files("/assets", "public")      // GET /assets/app.css is public/app.css
```

- 콘텐츠 타입은 확장자로 정해집니다.
- 디렉터리는 그 안의 `index.html`로 응답합니다.
- 파일은 디스크에서 바로 보내므로 큰 파일도 메모리를 채우지 않습니다.
- 디렉터리 밖의 것은 제공하지 않습니다. `..`로도, 심볼릭 링크로도 나갈 수 없습니다.
- `.env`처럼 점으로 시작하는 이름은 404입니다. `.well-known`은 예외입니다.

`files`, `spa`, `Server::file`은 클라이언트에 필요한 만큼만 보냅니다.

| 클라이언트 | 받는 것 |
|---|---|
| 이미 파일을 가지고 있음(`If-None-Match`, `If-Modified-Since`) | 내용 없는 304 |
| 비디오 플레이어나 `curl -C -`처럼 일부(`Range`)를 요청 | 그 부분이 든 206. 없으면 416 |
| 여러 부분을 한꺼번에 요청 | 파일 전체 |

- 파일에는 시각과 크기로 만든 `ETag`와 `Last-Modified`가 붙습니다.
- `Cache-Control: no-cache`와 함께 보냅니다. 브라우저가 파일을 보관하지만, 바뀌었는지 매번 묻습니다.
- 날짜가 1981년 이전인 파일에는 이 모두가 붙지 않습니다. 재현 가능한 빌드는 모든 파일에 그런 날짜를 주므로, 날짜가 버전을 알려 주지 않습니다.

Vite 빌드처럼 내용에 따라 이름이 바뀌는 파일이라면 묻는 것조차 생략할 수 있습니다.

```onion
server.use { req, next ->
  val answer = next.handle(req)
  if req.path().startsWith("/assets/") && answer.status() == 200 {
    answer.withHeader("Cache-Control", "public, max-age=31536000, immutable")
  } else { answer }
}
```

<!-- en: 12063746ae -->
### 압축

텍스트, JSON, 스크립트, SVG, WebAssembly는 gzip을 받는 클라이언트에 gzip으로 나갑니다. 파일, 핸들러, `WebApi` 모두 그렇습니다. 1KiB보다 작은 응답은 그대로 보냅니다.

- `server.compress(false)`는 압축을 끕니다.
- `withHeader("Cache-Control", "no-transform")`은 응답 하나를 그대로 둡니다. 한 응답에 비밀과 외부인이 고를 수 있는 텍스트가 함께 있을 때 쓰세요. 압축된 길이가 비밀에 대해 무언가를 알려 주기 때문입니다.
- 200 응답에 `ETag`나 `Last-Modified`를 설정한 핸들러도 304를 얻습니다.

<!-- en: 08b380d1cc -->
### 요청

| 메서드 | 반환값 |
|---|---|
| `method()`, `path()` | 경로에는 쿼리 문자열이 없음 |
| `param(name)` | `:name`과 일치한 내용. 라우트에 그 이름이 없으면 오류 |
| `longParam(name)` | 같은 값을 `Long`으로. 정수가 아니면 404 |
| `params(shape)` | 쿼리 매개변수를 `json` shape에 따라 레코드로. 맞지 않으면 422 |
| `params()`, `query()` | 쿼리 매개변수를 `Map`으로. 원래 쿼리 문자열, 없으면 `""` |
| `body()`, `bytes()` | 본문을 UTF-8 텍스트로, 또는 보낸 그대로 |
| `header(name)`, `headers()` | 헤더 하나 또는 null. 전체는 `Map`으로 |
| `cookie(name)`, `cookies()` | 쿠키 하나 또는 null. 전체는 `Map`으로 |

본문은 핸들러가 실행되기 전에 모두 읽습니다. 10MiB를 넘는 본문은 413이고 어떤 핸들러에도 도달하지 않습니다. `server.maxBodySize(bytes)`는 한도를, `server.maxBodySize("/videos", bytes)`는 한 경로의 한도를 바꿉니다.

<!-- en: 9b7ca06022 -->
### 폼과 업로드

```onion
server.maxBodySize("/photos", 100L * 1024L * 1024L)
server.post("/photos") { req ->
  val form = req.form()
  val photo = form.file("photo")
  if photo == null { throw Server::failure(422, "no photo") }
  photo.saveTo("photos/" + newId() + ".jpg")
  Server::text("saved " + (form.value("title") ?: "it")).withStatus(201)
}
```

| 메서드 | 반환값 |
|---|---|
| `form.value(name)`, `form.values(name)`, `form.names()` | 필드의 첫 텍스트 또는 null. 모든 텍스트. 필드 이름들 |
| `form.file(name)`, `form.files(name)` | 필드의 첫 파일 또는 null. 모든 파일 |
| `upload.saveTo(path)` | 없음. 새 파일을 씀 |
| `upload.open()`, `upload.bytes()`, `upload.size()` | 스트림이나 메모리에 담은 내용. 그 길이 |
| `upload.fileName()`, `upload.contentType()` | 클라이언트가 하는 말. 둘 다 믿지 마세요 |

- `req.form()`은 `multipart/form-data`와 `application/x-www-form-urlencoded`를 읽습니다. 그 밖에는 415입니다.
- **긴 본문이 메모리를 채우지 않습니다.** 1MiB를 넘으면 임시 파일에서 기다리고, 요청에 응답하면 지워집니다. 모든 요청의 파일은 합쳐서 남은 디스크 공간의 절반까지만 차지합니다.
- `req.open()`은 어떤 본문이든 스트림으로 읽고, `req.size()`는 그 길이입니다.
- 업로드된 파일은 직접 정한 이름으로 저장하세요. 클라이언트가 준 이름은 무엇이든 될 수 있습니다.

<!-- en: 311acb82b8 -->
### 긴 응답

`Server::stream`은 본문을 조금씩 쓰므로 전체가 메모리에 들어갈 필요가 없습니다.

```onion
server.get("/numbers.csv") { req ->
  Server::stream("text/csv") { out ->
    foreach i in 1..1000000 { out.write((i + "\n").getBytes("UTF-8")) }
  }
}
```

- 핸들러가 반환된 뒤에 쓰므로, 느린 클라이언트가 핸들러의 차례를 차지하지 않습니다.
- 예외를 던지면 연결이 끊깁니다. 그래서 클라이언트는 본문이 온전하지 않다는 것을 알 수 있습니다.
- `out.flush()`는 지금까지의 내용을 보냅니다.

<!-- en: e9a6bab46e -->
### 서버 멈추기

`stop()`은 더 이상 연결을 받지 않고, 처리 중인 요청을 기다린 다음 나머지를 닫습니다. 피드와 WebSocket은 먼저 닫힙니다.

- 최대 5초를 기다리며, `server.graceSeconds(n)`으로 바꿀 수 있습니다. 그때까지 끝나지 않은 것은 끊깁니다.
- `await()` 중인 서버는 프로세스가 SIGTERM이나 Ctrl-C를 받을 때도 똑같이 멈춥니다.
- `server.onStop { db.close() }`는 그 일이 끝난 뒤 실행됩니다. 여러 동작은 추가한 순서대로 실행되고, 예외를 던진 동작은 로그에 남을 뿐 다른 동작을 막지 않습니다.
- 시스템이 프로세스를 강제로 끝내기 전까지 허용하는 시간보다 짧게 두세요. Docker는 10초, Kubernetes는 30초입니다.

<!-- en: 4ce277ea2e -->
### HTTPS

```onion
val server = Server::startHttps(443, Server::certificate("fullchain.pem", "privkey.pem"))
server.redirectHttp(80)          // sends plain HTTP to HTTPS
server.strictTransport(300L)     // tells browsers to use HTTPS only
```

- 파일은 certbot, acme.sh, mkcert가 쓰는 것과 같은 PEM입니다. 암호가 걸린 키는 거부합니다.
- **갱신된 인증서에 재시작이 필요 없습니다.** 파일을 1분마다 살펴봅니다. 새 파일을 읽을 수 없는 동안에는 이전 인증서를 계속 쓰고, 로그에 이유를 남깁니다.
- TLS 1.3과, 순방향 비밀성이 있는 암호를 쓰는 TLS 1.2를 지원합니다.
- **브라우저는 알아서 HTTP/2를 쓰며**, 핸들러에서 바뀌는 것은 없습니다. 한 연결이 동시에 요청을 100개까지 나릅니다. `server.http2(false)`는 이를 끕니다. WebSocket과 일반 HTTP는 HTTP/1.1에 머뭅니다.
- `redirectHttp`는 다른 포트의 리스너를 반환하며, 서버와 함께 멈춥니다.
- `strictTransport(seconds)`는 그 시간이 지날 때까지 되돌릴 수 없습니다. 짧은 시간으로 시작하세요.
- `req.isSecure()`는 클라이언트가 HTTPS를 썼는지 알려 주며, 그 경우 `Sessions`는 쿠키에 `Secure`를 붙입니다.
- `metrics()`에는 만료되기 전에 경고를 받을 수 있도록 `tls_certificate_expires_timestamp_seconds`가 있습니다.
- 이름이 여러 개일 때: `Server::certificate(...) + Server::certificate(...)`. 각 클라이언트는 요청한 이름의 인증서를 받고, 없으면 첫 번째 것을 받습니다.

<!-- en: b4bbf416fb -->
### Let's Encrypt 인증서

```onion
val server = Server::startHttps(443, Server::letsEncrypt("you@example.com", ["example.com"], "certificates"))
server.redirectHttp(80)          // needed: Let's Encrypt looks here for the proof
```

서버가 스스로 인증서를 받고, 유효 기간이 3분의 1 남았을 때 갱신합니다.

- 이름들은 이미 이 컴퓨터를 가리켜야 하고, 포트 80이 인터넷에 열려 있어야 합니다.
- 첫 인증서가 올 때까지(보통 몇 초) HTTPS 연결은 거부됩니다.
- **배포를 새로 해도 이 디렉터리**(여기서는 `certificates`)**를 유지하세요.** 계정의 키와 인증서가 들어 있고, Let's Encrypt는 같은 이름에 일주일 동안 발급하는 수를 제한합니다.
- 실패하면 로그에 이유가 남습니다. 15분 뒤에 다시 시도하고, 그 뒤로는 점점 드물게 시도합니다.
- 별표가 있는 이름(`*.example.com`)은 거부합니다. 포트 80으로는 증명할 수 없습니다.
- 이것을 호출하면 Let's Encrypt의 약관에 동의하는 것입니다.
- `Server::acme(directoryUrl, email, names, directory)`는 다른 인증 기관을 씁니다. 먼저 Let's Encrypt의 시험용 기관 `https://acme-staging-v02.api.letsencrypt.org/directory`로 시험해 보세요.
- 한 이름 뒤에 서버가 여러 대 있으면 인증서를 다른 곳에서 받고 `Server::certificate`를 쓰세요.

<!-- en: 025b4bf048 -->
### 접근 로그

`server.accessLog()`는 요청마다 응답한 뒤에 [`Log`](#log-module)로 한 줄을 씁니다.

```text
2026-12-22T09:25:23.120+09:00 INFO  request id=5f0c2a91b3d4e687 method=GET path=/todos/7 status=200 ms=3 bytes=41 client=127.0.0.1
```

- `ONION_LOG_FORMAT=json`이면 로그 수집기를 위해 각 줄이 JSON 객체가 됩니다.
- 상태 코드가 500 이상이면 경고이므로, `ONION_LOG=warn`은 그것만 보여 줍니다.
- 핸들러가 던진 예외는 스택 트레이스와 같은 `id`가 있는 오류 줄이 됩니다.
- `req.id()`가 그 `id`를 주므로 직접 쓰는 줄에도 넣을 수 있습니다: `Log::info("paid", ["id": req.id()])`. `server.behindProxy(true)` 뒤에는, 있으면 프록시의 `X-Request-Id`입니다.
- `cut=true`는 응답이 다 나가기 전에 클라이언트가 떠났다는 뜻입니다. `refused` 줄은 유효한 요청을 보내지 않은 연결입니다.
- 쿼리, 헤더, 쿠키에는 비밀이 있을 수 있으므로 쓰지 않습니다.

<!-- en: ef024d7ddd -->
### 메트릭

`server.metrics()`는 횟수와 소요 시간을 Prometheus가 읽는 텍스트로 반환합니다. `localhost`의 두 번째 서버처럼 모니터링만 닿을 수 있는 곳에서 제공하세요.

```onion
Server::start("localhost", 9100).get("/metrics") { req -> Server::text(server.metrics()) }
```

| 메트릭 | 뜻 |
|---|---|
| `http_requests_total` | 응답 수. `method`, `route`, `status`별 |
| `http_request_duration_seconds` | 걸린 시간의 히스토그램. `method`와 `route`별 |
| `http_requests_refused_total`, `http_requests_cut_total` | 형식이 잘못되었거나 느린 요청. 너무 일찍 떠난 클라이언트 |
| `http_requests_in_flight`, `http_requests_waiting` | 지금의 요청. `maxConcurrent`를 기다리는 요청 |
| `http_connections_open`, `http_websockets_open` | 지금의 연결 |
| `jvm_heap_used_bytes`, `jvm_heap_max_bytes` | 메모리 |

`route`는 `/todos/:id` 같은 라우트의 패턴이므로, 시계열이 라우트보다 많아지지 않습니다. 파일은 `(file)`, `spa`의 페이지는 `(app)`, `handleAll`은 `(other)`, 나머지는 모두 `(none)`입니다.

<!-- en: f7dd44497a -->
### 제한

| 제한 | 넘으면 일어나는 일 |
|---|---|
| 동시에 핸들러 64개. `server.maxConcurrent(n)`으로 바꿈 | 나머지 요청은 차례를 기다림 |
| 열린 연결 10,000개 | 새 연결이 닫힘 |
| 그중 한 클라이언트에 2500개. `server.maxConnectionsPerClient(n)`으로 바꿈 | 새 연결이 닫힘 |
| 요청 수에는 제한 없음. `server.limitRequests(600, 60L)`은 클라이언트마다 1분에 600개를 허용 | `Retry-After`가 있는 429 |
| 요청 줄과 헤더 64KiB | 431 |
| TLS 핸드셰이크 10초 | 연결이 닫힘 |
| 헤더 30초, 한 연결에서 요청과 요청 사이도 30초 | 408, 또는 연결이 닫힘 |
| 처음 1분이 지난 뒤 초당 1000바이트보다 느리게 오는 본문 | 408 |
| 받고 있는 요청 본문이 힙의 4분의 1을 채움 | 503 |
| 긴 응답에서 1분 동안 64KiB보다 적게 받는 클라이언트 | 연결이 닫힘 |

- 핸들러가 주로 데이터베이스나 다른 서비스를 기다린다면 `maxConcurrent`를 올리세요.
- 느린 클라이언트는 연결 하나를 차지하지만, 핸들러의 차례를 차지하지는 않습니다.
- **Java 24 이상에서는 수천 개의 동시 연결도 비용이 적습니다.** 가상 스레드를 쓰기 때문입니다.
  - 짧은 핸들러도 가상 스레드에서 실행됩니다. 적어도 프로세서 하나는 항상 핸들러가 쓰지 않으므로, 긴 계산이 누구도 막지 않습니다.
  - `Future::async` 같은 다른 곳의 계산이 모든 프로세서를 차지하면, 서버가 약 0.5초 안에 스레드를 추가합니다.
  - `ONION_JAVA_OPTS=-Donion.server.virtualThreads=false`는 이를 끕니다. Java 21~23에서는 `=true`로 켤 수 있지만, 그때는 `Future::async`의 계산이 서버를 막을 수 있습니다.
- 클라이언트는 IPv4 주소 하나 또는 IPv6 /64 네트워크 하나입니다. 사무실이나 휴대전화 네트워크는 주소 하나를 함께 쓸 수 있으니 여유를 두세요.
- `server.behindProxy(true)` 뒤에는 연결을 클라이언트별로 세지 않고, `limitRequests`는 `X-Forwarded-For`를 따릅니다.
- 연결 수 제한은 직접 정하지 않는 한 이 컴퓨터 자신에는 적용되지 않습니다.

<!-- en: 5a48f7bf29 -->
### 응답

| 함수 | 응답 |
|---|---|
| `Server::text`, `Server::json`, `Server::html` | 그 타입의 텍스트가 든 200 |
| `Server::bytes(content, contentType)` | 바이트가 든 200 |
| `Server::file(path)` | 디스크에서 보내는 파일 하나가 든 200 |
| `Server::notFound()` | 404 |
| `Server::status(code, body)` | 그 밖의 모든 응답 |
| `throw Server::failure(code, message)` | 오류. 핸들러 안 아무리 깊은 곳에서도 쓸 수 있고, problem JSON으로 나감 |

`Server::file`은 받은 경로를 그대로 제공합니다. 클라이언트가 파일을 고르게 하려면 `files`를 쓰세요.

응답은 불변이므로 `withStatus`, `withHeader`, `withCookie`는 새 응답을 돌려줍니다.

```onion
val r = Server::json("{\"a\":1}").withStatus(201).withHeader("X-Test", "yes")
```

응답을 만드는 일은 소켓을 건드리지 않으므로 핸들러만 따로 테스트할 수 있습니다. 응답은 `status()`, `body()`, `bytes()`, `header(name)`으로 읽습니다.

<!-- en: fbaa30d251 -->
### 쿠키

```onion
val signedIn = Server::text("hi").withCookie("sid", token)
val forAnHour = Server::text("hi").withCookie(Server::cookie("sid", token).maxAgeSeconds(3600).secure(true))
val signedOut = Server::text("bye").withoutCookie("sid")
```

- 기본적으로 쿠키는 브라우저를 닫을 때까지 유지되고, 모든 경로에 적용되며, `HttpOnly`와 `SameSite=Lax`입니다.
- `Server::cookie`는 `Server.Cookie`를 반환합니다. 단계는 `maxAgeSeconds`, `path`, `domain`, `secure`, `httpOnly`, `sameSite`입니다.
- `Response`를 반환하지 않는 핸들러에서는 `req.setCookie(cookie)`로 설정합니다.
- 값은 어떤 텍스트든 됩니다. 쿠키에 담을 수 없는 문자는 퍼센트 인코딩되고, `req.cookie`가 디코딩합니다.

<!-- en: f1042f4b6c -->
### WebSocket

`server.webSocket(path) { socket -> ... }`은 양쪽이 언제든 보낼 수 있는 연결을 라우팅합니다.

```onion
server.webSocket("/rooms/:id") { socket ->
  if !rooms.contains(socket.param("id")) { throw Server::failure(404, "no such room") }
  socket.send("welcome")
  socket.onText { text -> socket.send("you said " + text) }
  socket.onClose { println("gone") }
}
```

| 메서드 | 하는 일 |
|---|---|
| `send(text)`, `send(bytes)` | 메시지를 보내고 바로 반환. 따라오지 못할 만큼 느린 클라이언트는 연결이 끊김 |
| `onText { text -> }`, `onBytes { bytes -> }` | 메시지마다 하나씩 차례로 실행 |
| `onClose { }` | 연결이 어떻게 끝났든 한 번 실행 |
| `close()`, `isOpen()` | 연결을 끝냄. 아직 메시지를 받는지 여부 |
| `request()`, `param(name)` | 연결을 연 요청 |

- 핸들러는 연결이 열리기 전에 실행되며, `Server::failure`를 던져 거부할 수 있습니다.
- 다른 오리진의 페이지는 403으로 거부합니다. 그 브라우저가 사용자의 쿠키도 함께 보내기 때문입니다.
- 메시지의 길이는 `maxBodySize`가 허용하는 만큼입니다.
- 타입 있는 값을 페이지로 보내려면 이 모두를 대신해 주는 `WebApi`의 `events`를 쓰세요.

<!-- en: ce1baec548 -->
### 필터

`server.use { req, next -> ... next.handle(req) ... }`는 모든 요청을 감싸서 실행됩니다. 처음 추가한 것이 가장 바깥쪽입니다. 필터는 직접 응답하거나, `next`의 응답을 바꿀 수 있습니다.

<!-- en: f798451c45 -->
### WebApi

`server.api("/api")`는 핸들러가 레코드를 다루는 JSON API인 `WebApi`를 반환합니다.

```onion
val api = server.api("/api")
api.get("/todos").returns(Todo::doc().list()) { req -> store.all() }
api.post("/todos").takes(Draft::doc()).returns(Todo::doc()) { req, draft -> store.add(draft) }
api.delete("/todos/:id").runs { req -> store.remove(req.longParam("id")) }
```

| 메서드 | 하는 일 |
|---|---|
| `get`, `post`, `put`, `patch`, `delete` | 라우트를 시작. `takes`, `returns`, `runs`로 완성 |
| `query(shape)` | `get(path)` 등의 뒤에서: 쿼리 매개변수를 레코드로 핸들러에 넘김 |
| `events(path, shape)` | 피드. `send(value)`는 듣고 있는 모든 페이지로 보내고, `listeners()`는 그 수를 셈. 끝에 붙인 `{ req -> ... }`는 예외를 던져 청취자를 거부할 수 있음 |
| `events(path, shape, query)` | 같지만, 타입 있는 쿼리 매개변수를 보내는 페이지용. 검사는 `{ req, query -> ... }` |
| `feed.send(value) { page -> ... }` | 조건이 고른 페이지에만 보냄. 예: `page.param("id")`로 고르기 |
| `feed.onOpen { page -> ... }`, `feed.onClose { page -> ... }` | 페이지가 듣기 시작할 때와 떠난 뒤에 실행. `page.send(value)`는 그 페이지에만 보내고, `page.request()`는 그 요청 |
| `typescript()`, `javascript()` | 브라우저용 클라이언트. 타입이 있는 것과 없는 것 |
| `allowOrigin(origin)` | 다른 오리진에서 제공되는 앱이 API를 호출할 수 있게 함 |

클라이언트는 접두 경로 아래의 `client.js`로도 제공됩니다. 가이드는 [웹 앱](../guide/web-apps.md)입니다.

<!-- en: 9937bd624b -->
### Sessions

`Sessions[T]`는 쿠키로 누가 로그인했는지 기억합니다. `T`는 사용자의 id처럼 세션이 담는 값입니다.

```onion
val logins = new Sessions[String]()
logins.start(req, "ali")                 // signs in, and sets the cookie
val name: String? = logins.find(req)     // null when nobody is signed in
val sure: String = logins.require(req)   // or answers 401
logins.end(req)                          // signs out
```

| 메서드 | 정하는 것 |
|---|---|
| `lifetimeSeconds(n)` | 쓰이지 않는 세션이 유지되는 시간. 정하지 않으면 2주 |
| `cookieName(name)` | 쿠키의 이름. 정하지 않으면 `sid` |
| `secure(true)` | HTTPS 뒤에서뿐 아니라 항상 쿠키에 `Secure`를 붙임 |

저장소를 주지 않으면 세션은 메모리에 보관됩니다.

- `new Sessions[String](Sessions::database(db))`는 세션을 데이터베이스에 보관하므로 재시작해도 남습니다.
- `Sessions::database(db, shape)`는 레코드를 보관하고, 세 번째 인수로 테이블 이름을 정합니다.
- 직접 만든 `Sessions.Store`로 다른 어디에든 보관할 수 있습니다.

<!-- en: 45b6797439 -->
### RateLimit

`new RateLimit(times, seconds)`는 어떤 일을 얼마나 자주 시도할 수 있는지를 키마다 세어 제한합니다.

| 메서드 | 하는 일 |
|---|---|
| `take(key)` | 시도를 한 번 셈. 한도를 넘으면 `Retry-After`가 있는 429 |
| `tryTake(key)` | 같지만 대신 `false`를 반환 |
| `clear(key)` | 그 키를 처음부터 다시 셈 |

`req.clientAddress()`는 좋은 키입니다. `server.behindProxy(true)` 뒤에는 프록시 자신의 주소가 아니라 프록시가 알려 준 주소입니다.

---

<!-- en: b4431a7a99 -->
## Archive

zip과 gzip을 다룹니다(`onion.Archive`). tar는 없습니다.

```onion
Archive::zip("out.zip", ["a.txt", "b.txt"])
Archive::zipDir("site.zip", "site")          // keeps paths relative to "site"
val names = Archive::entries("out.zip")      // without extracting
val written = Archive::unzip("out.zip", "extracted")

Archive::gzipFile("big.log", "big.log.gz")   // streams, rather than reading it all in
Archive::gunzipFile("big.log.gz", "big.log") // and the reverse
val bytes = Archive::gunzip(Archive::gzip(text.getBytes()))
```

- **`unzip`은 대상 디렉터리 밖에 아무것도 쓰지 않습니다.** `../../.ssh/authorized_keys` 같은 이름의 항목("zip slip" 공격)이 있으면 예외를 던지고, 메시지에 그 항목을 밝힙니다.
- `targetDir`이 상대 경로여도 `unzip`은 절대 경로를 반환합니다.
- 항목의 시각이 고정되어 있으므로 같은 파일에서는 항상 같은 바이트가 나옵니다. 압축 파일의 체크섬을 구하거나 캐시할 수 있습니다.

---

<!-- en: c0aaf2d667 -->
## Concurrent

스레드와, 스레드끼리 작업을 안전하게 나누는 데 필요한 도구입니다(`onion.Concurrent`).

풀에는 정해진 수의 일반 스레드가 있습니다. 동시에 실행되는 양을 제한할 때 쓰세요. 주로 기다리는 작업이 많으면 [`Future::async`](#future-module)를 쓰세요.

<!-- en: 711b488ebb -->
### 여러 요소를 동시에

`parallelMap`은 여러 요소를 동시에 처리하는 `map`입니다.

```onion
val thumbs = files.parallelMap { f -> resize(f) }          // one for each processor
val pages = urls.parallelMap(16) { u -> Http::get(u) }     // at most 16; good for work that waits
```

- 결과는 리스트의 순서를 따릅니다.
- 함수가 예외를 던지면 더 이상 새 요소를 시작하지 않으며, 그 예외가 호출한 쪽에 전달됩니다.

<!-- en: defc5db665 -->
### Pool

```onion
val pool = Concurrent::pool(4)                     // or Concurrent::pool() for one per CPU
val bodies = pool.mapAll(urls, (u) -> Http::get(u))
pool.close()
```

- `mapAll`은 무엇이 먼저 끝나든 **입력 순서대로** 결과를 줍니다. 실패한 요소가 있으면 나머지를 기다린 다음 예외를 던집니다.
- 다 쓴 풀은 닫으세요. 닫는 것을 잊은 풀이 프로그램의 종료를 막지는 않습니다.

전체 API:

- `Concurrent::cpus()`: 이 컴퓨터에서 쓸 수 있는 프로세서 수(인수 없는 `Concurrent::pool()`이 쓰는 크기)
- `pool.size()`: 이 풀의 스레드 수
- `pool.submit(f)`: 작업 스레드에서 `f`를 실행하고 `Future`를 반환
- `pool.mapAll(items, f)`: 위 참고
- `pool.close()`: 새 작업을 받지 않고, 실행 중인 작업을 중단
- `pool.awaitClose(timeoutMillis)`: 새 작업을 받지 않고, 실행 중인 작업을 기다림. 모두 제한 시간 안에 끝났는지를 반환

<!-- en: 93c890d766 -->
### 반복 작업

```onion
val cleanup = Concurrent::every(60000L) { store.purge() }   // now, then a minute after each run ends
cleanup.close()                                             // waits for the run in progress
```

- 모든 실행이 한 스레드에서 이루어지므로 두 실행이 겹치지 않습니다.
- 예외를 던진 실행은 오류로 로그에 남고, 다음 실행은 그대로 이루어집니다.
- `close()`는 실행 중인 것을 중단하지 않습니다. `awaitClose(timeoutMillis)`는 지정한 시간까지만 기다리고, 작업이 끝났는지를 반환합니다.
- 본문에서 직접 `close()`를 불러도 됩니다. 그러면 그 실행이 마지막입니다.
- `isClosed()`는 닫혔는지 알려 줍니다. 이 스레드는 데몬이므로 프로그램을 계속 살려 두지 않습니다.

<!-- en: c7f51a8fe6 -->
### Counter, Lock, Channel

```onion
val hits = Concurrent::counter()
hits.increment()

val lock = Concurrent::lock()
lock.withLock { /* … */ }         // releases even if the body throws

val chan: Concurrent.Channel[String] = Concurrent::channel(16)   // bounded on purpose
chan.send("work")                   // chan.send(42) is a compile error
val item = chan.receiveTimeout(1000) // a String?, null rather than blocking forever
```

- `acquire`와 `release`보다 `withLock`을 쓰세요. 둘 사이의 코드가 예외를 던지면 잠금이 풀리지 않아 다른 스레드가 영원히 기다립니다.
- 채널에는 항상 한도가 있으므로 빠르게 보내도 메모리가 가득 차지 않습니다. `null`은 "아무것도 오지 않음"을 뜻하므로 보낼 수 없습니다.

전체 API:

- `Concurrent::counter()` / `Concurrent::counter(initial)`
- `counter.get()` / `counter.increment()` / `counter.decrement()` / `counter.add(delta)` / `counter.set(next)`
- `counter.compareAndSet(expected, next)`: 값이 아직 `expected`와 같을 때만 설정
- `Concurrent::lock()`
- `lock.withLock(body)`: 위 참고
- `lock.acquire()` / `lock.release()`: 잠금을 직접 얻고 돌려줌
- `lock.tryAcquire()`: 비어 있을 때만 잠금을 얻고, 얻었는지를 반환
- `lock.isHeld()`: 지금 잠겨 있는지
- `Concurrent::channel(capacity)`: `Channel[T]`를 반환. `T`는 선언한 타입(`val c: Concurrent.Channel[String] = ...`)이나 `Concurrent::channel[String](capacity)`로 지정. 지정하지 않으면 어떤 값이든 받고 `receive()`는 `Object`를 줌
- `chan.send(item)` / `chan.trySend(item)`: 가득 찼을 때 앞의 것은 기다리고, 뒤의 것은 false를 반환
- `chan.receive()` / `chan.receiveTimeout(timeoutMillis)`: 앞의 것은 무언가 올 때까지 기다리고(채널이 닫히고 비면 null), 뒤의 것은 제한 시간이 지나면 null을 반환
- `chan.size()` / `chan.isEmpty()`
- `chan.close()` / `chan.isClosed()`: 이후의 전송을 거부하며, 자리를 기다리던 전송도 거부. 이미 대기열에 있는 것은 받을 수 있고, 그다음 `receive()`는 null을 반환
- `chan.drain()`: 지금 대기열에 있는 것을 모두 꺼내 채널을 비움

---

<!-- en: 6094fc3998 -->
## Retry

네트워크 호출처럼 가끔 실패하는 일을 다시 시도합니다(`onion.Retry`).

```onion
val page = new Retry(3).run { download(url) }        // three tries at most
```

- 마지막 시도도 실패하면 그 예외를 던집니다.
- 두 번째 시도 전에 200ms를 기다리고, 그 뒤로는 매번 두 배씩 기다리되 30초를 넘지 않습니다.
- 각 대기 시간은 무작위로 최대 절반까지 줄어들므로, 많은 프로그램이 같은 순간에 몰리지 않습니다.
- `new Retry(5, 100L)`은 100ms부터 시작합니다. `new Retry(5, 100L, 2000L)`은 최대 2초를 기다립니다.

`onlyIf`는 어떤 예외에 다시 시도할지 정합니다. 다른 예외는 바로 던집니다.

```onion
val text = new Retry(3).onlyIf((e) -> e is java.io.IOException).run { download(url) }
```

`runUntil`은 실패를 값으로 반환하는 호출을 위한 것입니다. 마지막 시도 뒤에는 돌아온 값을 그대로 줍니다.

```onion
val reply = new Retry(3).runUntil(() -> Http::request("GET", url).send()) { r -> r.isOk() }
```

두 번 실행해도 안전한 일만 다시 시도하세요. 응답이 오지 않았어도 주문은 도착했을 수 있습니다.

<!-- en: 83ca616e75 -->
## Cache

얻는 데 오래 걸리는 결과를 정해진 개수까지, 정해진 시간 동안 보관합니다(`onion.Cache`).

```onion
val users = new Cache[Long, String](1000, 60000L)    // 1000 entries, each for a minute
val name = users.get(42L) { loadName(42L) }          // loads it only when it is not there
```

- 여러 스레드가 캐시를 함께 써도 됩니다. 없는 키를 여럿이 동시에 요청하면 하나가 불러오고 나머지는 그 결과를 기다립니다.
- 가득 차면 가장 오래 쓰이지 않은 항목이 나갑니다.
- 시간을 정하지 않은 `new Cache[K, V](1000)`은 밀려날 때까지 항목을 보관합니다.
- 불러오다가 예외가 나면 보관하지 않으므로, 다음 `get`이 다시 시도합니다.

| 메서드 | 동작 |
|---|---|
| `cache.get(key) { ... }` | 값. 없거나 너무 오래되었으면 불러옴 |
| `cache.find(key)` | 값. 없으면 `null` |
| `cache.put(key, value)` | 값을 보관 |
| `cache.remove(key)`, `cache.clear()` | 키 하나 또는 전부를 잊음 |
| `cache.size` | 보관 중인 항목 수 |

<!-- en: 01a17a5ecd -->
## Db

JDBC로 SQL을 씁니다. 드라이버는 들어 있지 않으며, 프로젝트가 선언한 것을 씁니다.

```toml
[dependencies]
"org.postgresql:postgresql" = "42.7.3"
```

```onion
val db = Db::connect("jdbc:postgresql://localhost/app", "user", "secret")

val rows = db.query("SELECT id, name FROM users WHERE age > ?", 18)
val one  = db.queryOne("SELECT * FROM users WHERE id = ?", 7)   // Map[String, Object]?: null when nothing matches
val n    = db.queryValue("SELECT COUNT(*) FROM users")          // Object?: first column of first row, null when none or SQL NULL
db.update("INSERT INTO users VALUES (?, ?)", 8, "ada")
val id   = db.insert("INSERT INTO notes(title) VALUES (?)", "x") // the generated key, a Long

db.transaction((conn) -> {
  conn.update("UPDATE accounts SET balance = balance - ? WHERE id = ?", 100, 1)
  conn.update("UPDATE accounts SET balance = balance + ? WHERE id = ?", 100, 2)
})

db.isClosed()   // false until db.close() is called
db.close()
```

자격 증명이 필요 없는 데이터베이스(SQLite, H2)를 위해 인수가 하나인 `Db::connect(url)`도 있습니다. `Db::connect("jdbc:sqlite:local.db")`는 `Db::connect(url, null, null)`입니다.

값은 항상 **바인딩**되며 SQL에 이어 붙이지 않습니다. 그래서 `WHERE name = ?`는 어떤 이름에도 안전하고, 실수로 문자열을 조립할 길도 없습니다.

- List는 `in (?)`를 채웁니다. `db.query("... WHERE id IN (?)", ids)`는 `IN (?, ?, ?)`가 됩니다. 빈 List는 어떤 행과도 일치하지 않습니다. `not in (?)`에 빈 List를 주거나 다른 위치에 List를 쓰면 오류입니다.
- enum 상수는 이름으로 기록되며, `queryAs`도 이름으로 다시 읽습니다.

트랜잭션은 본문이 반환되면 커밋하고, 예외를 던지면 롤백한 뒤 다시 던집니다. 본문이 반환한 값을 반환합니다: `val id = db.transaction { t -> t.insert("...") }`. `Result.Err`를 반환하는 본문도 롤백되며, 호출은 그 `Err`를 반환합니다. 잊어버릴 `begin`/`commit` 쌍이 없습니다. 직접 쓴 쌍 사이에서 예외가 나면 연결에 열린 트랜잭션이 남고, 다음에 오는 관계없는 문이 거기에 들어갑니다.

행은 열 레이블에서 값으로 가는 `Map`이며, 조회한 순서를 따릅니다. 레이블이므로 `SELECT x AS y`는 `y`를 줍니다. 두 열의 레이블이 같으면 하나를 조용히 잃는 대신 오류가 됩니다. `AS`로 한쪽에 별칭을 붙이세요. 열은 대소문자를 가리지 않고 찾습니다. H2는 `select id`에 `ID`를 돌려주지만 `row["id"]`로 읽을 수 있습니다.

<!-- en: dfe5e761c4 -->
### 행을 레코드로 읽기

`queryAs`는 각 행을 레코드로 읽고, `queryOneAs`는 첫 행을 읽거나 null을 반환합니다.

```onion
record User(id: Long, name: String, age: Int?, createdAt: java.time.LocalDate)

val users: List[User] = db.queryAs(User::class, "SELECT * FROM users")
val one: User?        = db.queryOneAs(User::class, "SELECT * FROM users WHERE id = ?", 7)
```

- 구성 요소는 대소문자와 `_`를 무시하고 같은 이름의 열을 읽습니다. `createdAt`은 `created_at`을 읽습니다. 다른 열은 무시합니다.
- 열이 없는 구성 요소는 기본값을 가집니다: `tags: List[String] = []`.
- 다음은 열과 구성 요소를 알려 주는 오류입니다. 그런 열도 기본값도 없음, `T?`가 아닌 구성 요소에 온 NULL, 타입에 맞지 않는 값(`Int`에 3000000000).
- 구성 요소로는 숫자, `String`, `Boolean`(SQLite를 위해 0과 1도 됨), 이름으로 읽는 열거형, `LocalDate`, `LocalDateTime`, `Instant`, 드라이버 고유의 타입을 쓸 수 있습니다.

<!-- en: 406eb23575 -->
### 연결 풀

`Conn`은 한 스레드에 속합니다. 서버나 여러 스레드에서 도는 코드에는 풀을 쓰세요.

```onion
val db = Db::pool("jdbc:postgresql://localhost/app", "user", "secret", 20)   // at most 20 connections

db.query("SELECT * FROM users")                    // borrows a connection for this call
db.transaction { conn -> conn.update("...") }      // one connection for the whole body
val n = db.withConnection { conn -> conn.queryValue("SELECT 1") }
db.close()
```

- `transaction`이나 `withConnection`의 본문 안에서는 넘겨받은 연결을 쓰세요. 거기서 풀을 호출하면 트랜잭션 밖의 두 번째 연결을 얻습니다.
- 모든 연결이 30초 동안 계속 사용 중이면 호출이 실패합니다.
- 크기를 정하지 않으면 `Db::pool(url)`과 `Db::pool(url, user, password)`는 최대 10개입니다.

<!-- en: 87d5b6dded -->
### 스키마 마이그레이션

마이그레이션은 `Migration`을 확장하는 클래스입니다. 프로젝트는 `db/migrate`의 파일마다 하나씩 두고, [`onion db:migrate`](../tools/project-cli.md#onion-generate-migration-onion-db)가 실행합니다. [데이터베이스 가이드](../guide/database.md#change-the-schema)는 처음부터 설명합니다.

```onion
class CreateOrders extends Migration {
public:
  override def change(): void {
    createTable("orders") { t ->
      t.string("code", limit = 20, nullable = false, unique = true)
      t.decimal("total", precision = 12, scale = 2, default = 0)
      t.references("user", foreignKey = true)
      t.timestamps()
    }
    addIndex("orders", ["user_id", "created_at"])
  }
}
```

`createTable`은 키 열 `id`를 스스로 더합니다. `createTableWithoutId`는 더하지 않습니다.

| `createTable`의 블록에서 | 열 |
|---|---|
| `string`(`limit`, 기본값 255), `text` | 텍스트 |
| `integer`, `bigint`, `float`, `decimal` (`precision`, `scale`) | 숫자 |
| `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` | 그에 해당하는 데이터베이스 고유의 타입 |
| `column(name, "tsvector")` | 데이터베이스의 표기로 쓴 타입 |
| `references("user")` | `user_id`와 그 인덱스. `foreignKey = true`는 사용자가 존재하는지 검사 |
| `timestamps()` | `created_at`과 `updated_at`. 행을 삽입할 때 설정됨 |
| `index(["a", "b"])` | 열이 아니라 인덱스 |
| `foreignKey("boss_id", "users")` | 위에 있는 열의 외래 키 |
| `primaryKey(["a", "b"])` | `createTableWithoutId`로 만든 테이블의 키 |

- 모든 열에 `nullable = false`를 쓸 수 있습니다. 대부분 `default = ...`도 되며, 기본값으로 쓴 `sql("...")`은 SQL입니다.
- `string`, `integer`, `bigint`, `uuid`, `column`에는 `unique = true`를 쓸 수 있습니다.

| `change`에서 | 롤백하면 |
|---|---|
| `createTable`, `createTableWithoutId` | 테이블을 삭제 |
| `renameTable`, `renameColumn` | 이전 이름으로 되돌림 |
| `addColumn(table, name, type, ...)`, `addTimestamps(table)` | 열을 제거 |
| `addIndex(table, columns)`, `addReference(table, name)`, `addForeignKey(table, toTable)` | 제거 |
| `removeIndex`, `removeReference`, `removeForeignKey` | 주어진 옵션으로 다시 추가 |
| `removeColumn(table, name, type, ...)`, `dropTable(table) { t -> ... }` | 데이터 없이 다시 만듦 |
| `changeColumnNull(table, name, nullable)`, `changeColumnDefault(table, name, from, to)` | 이전 값으로 설정 |
| `reversible { dir -> dir.up { ... }; dir.down { ... } }` | `down`을 실행 |
| `removeColumn(table, name)`, `dropTable(table)`, `changeColumn`, `execute(sql)`, `db()` | 무엇이든 바뀌기 전에 오류 |

마지막 행의 경우에는 `change` 대신 `up`과 `down`을 쓰거나 `reversible`을 쓰세요. `db()`는 행을 읽거나 바꾸기 위한 연결입니다.

- **마이그레이션 하나가 트랜잭션 하나입니다.** 실패하면 PostgreSQL과 SQLite는 전부 되돌립니다. MySQL, MariaDB, H2는 스키마 변경을 되돌릴 수 없으니, 거기서는 마이그레이션 하나에 변경 하나만 두세요.
- PostgreSQL의 `CREATE INDEX CONCURRENTLY`처럼 **트랜잭션을 거부하는 문**은 `override def transactional(): Boolean = false`를 쓴 별도의 마이그레이션에 넣습니다.
- **`schema_migrations` 테이블**에는 실행한 버전이 있습니다. 병합한 브랜치와 함께 온, 마지막 것보다 오래된 마이그레이션도 실행됩니다.
- **SQLite는 열을 바꾸거나** 이미 있는 테이블에 외래 키를 더할 수 없습니다. 거기서 `changeColumn`, `changeColumnNull`, `changeColumnDefault`, `addForeignKey`는 오류입니다. MySQL에는 `changeColumnNull`이 없으니 `changeColumn`을 쓰세요.

프로그램은 함께 빌드된 마이그레이션이나 스스로 가진 마이그레이션을 실행합니다.

```onion
db.migrate()                                                    // the project's, on a Conn or a Pool
db.migrate(["20261223093000_create_orders": new CreateOrders()])

val migrations = new Migrations(conn)                           // or new Migrations(conn, [...])
migrations.onProgress { line -> Log::info(line) }
migrations.migrate()                                            // the names of what ran
migrations.rollback(2)
migrations.redo()
migrations.migrateTo("20261223093000")
migrations.status()                                             // up(), version() and name() of each
```

<!-- en: 5283c1715b -->
### 스키마와 시드

`db/schema.on`에는 `Schema`를 확장하는 클래스 `DbSchema`가 있습니다. `onion db:migrate`, `db:rollback`, `db:migrate:redo`가 데이터베이스의 테이블을 보고 씁니다. `db/seeds.on`에는 `Seeds`를 확장하는 여러분의 클래스 `DbSeeds`가 있습니다.

```onion
db.loadSchema()                            // the tables of db/schema.on, on a Conn or a Pool
db.migrate()                               // only what is newer than the schema
db.seed()                                  // db/seeds.on

new Migrations(conn).schema()              // the source of db/schema.on, from the tables now
```

- **`loadSchema`에는 빈 데이터베이스가 필요합니다.** 테이블을 삭제하는 일은 없습니다.
- **시드는 트랜잭션 하나입니다.** `run`에서 `db()`는 연결이고, `insertOnce(table, key, others)`는 `key`의 열을 가진 행이 이미 있지 않으면 행을 더합니다.
- **스키마에 있는 것:** 테이블, 열, 키, 외래 키, 인덱스(조건이나 식이 있는 것 포함)입니다. 뷰, 트리거, 체크 제약, 계산된 열, PostgreSQL의 열거형과 확장은 빠집니다. 이런 것이 필요한 프로젝트는 마이그레이션을 실행합니다: `onion db:migrate --no-dump`.
- **스키마가 나온 것과 같은 종류의 데이터베이스에 불러오세요.** Onion에 이름이 없는 타입은 그 데이터베이스의 표기로 적힙니다.

<!-- en: d4f8d0d53b -->
### 둘 모두를 위한 타입

`Db.Session`은 `Conn`과 `Pool`의 공통 인터페이스입니다. 문을 실행하기만 하는 클래스에서 `Db.Session`을 받으면, 테스트에서 연결 하나를 넘길 수 있습니다.

---

<!-- en: 089c53ed06 -->
## Regex

정규식 유틸리티입니다.

<!-- en: 7d6132c571 -->
### 매칭

```
Regex::matches(input, pattern): Boolean   // Entire string matches
Regex::find(input, pattern): Boolean      // Pattern found anywhere
```

<!-- en: f854518a7e -->
### 추출

```
Regex::findAll(input, pattern): List[String]
Regex::findFirst(input, pattern): String
Regex::groups(input, pattern): List[String]   // First match groups
Regex::groupsAll(input, pattern): List[List[String]]  // All matches groups
```

<!-- en: c784f67561 -->
### 치환

```
Regex::replace(input, pattern, replacement): String
Regex::replaceFirst(input, pattern, replacement): String
```

`replacement`는 일반 텍스트가 아니라 `java.util.regex.Matcher`의 치환 문법을 따릅니다. `$1`, `$2` 등은 캡처 그룹을 넣고, 문자 그대로의 `$`는 Java에 `\$`로 전달되어야 합니다. Onion 문자열 리터럴에서는 그 백슬래시도 이스케이프해야 하므로 `\\$`라고 쓰세요. (`"\$"`만 쓰면 컴파일 오류입니다. `\$`라는 이스케이프는 없습니다.)

```
Regex::replace("2024-05", "(\\d+)-(\\d+)", "$2/$1")   // "05/2024"
Regex::replace("a.b", ".", "\\$")                      // "$$$"  -- literal dollar signs
```

함수로 치환할 내용을 매번 계산할 수도 있습니다. 함수는 매칭된 그룹을 받으며(인덱스 0이 매칭 전체), 그 결과가 그대로 들어갑니다.

```
Regex::replace("a1b22", re"\d+") { g -> "<" + g[0].length() + ">" }        // "a<1>b<2>"
Regex::replace("x **b** y", re"\*\*(.+?)\*\*") { g -> "<b>" + g[1] + "</b>" }   // "x <b>b</b> y"
```

<!-- en: 202d2c88b3 -->
### 분할

```
Regex::split(input, pattern): List[String]   // trailing empty fields are kept: ("x;y;;", ";") is 4 fields
Regex::split(input, pattern, limit): List[String]
```

<!-- en: d4c4cdd840 -->
### 유틸리티

```
Regex::quote(literal): String    // Escape special characters
Regex::isValid(pattern): Boolean
```

<!-- en: 6ace1c672b -->
### 문자열에 대한 호출

`Regex`는 문자열에 메서드를 추가하지 않습니다. `s.findAll(p)`이 아니라 `Regex::findAll(s, p)`이라고 쓰세요. Java의 `String`에는 여기의 함수와 이름이 같은 메서드가 네 개 있고, 동작이 다릅니다.

| 값에 대한 호출 | 동작 | `Regex::` 형태 |
|---|---|---|
| `s.replace(a, b)` | `a`를 일반 텍스트로 다룸 | `a`를 정규식으로 다룸 |
| `s.split(p)` | `String[]`을 반환하고, 끝의 빈 필드를 버림 | `List`를 반환하고, 빈 필드를 남김 |
| `s.matches(p)`, `s.replaceFirst(p, r)` | `s`가 Java에서 온 `null`이면 `NullPointerException`을 던짐 | `false`와 `""`를 반환 |

```
"a1b22c333".replace("\\d+", "-")          // "a1b22c333": there is no text \d+ in it
Regex::replace("a1b22c333", "\\d+", "-")  // "a-b-c-"
```

<!-- en: 46cc5f0e26 -->
### 전체 매칭

```
Regex::matchGroups(input, pattern): List[String]
```

`input` **전체**가 매칭되면 그룹들을, 아니면 `null`을 반환합니다. 인덱스 0이 그룹 1이고, 매칭에 참여하지 않은 그룹은 `""`입니다. 패턴 `case re"..." (a, b) =>`가 이것을 씁니다.

```
Regex::captureGroup(input, pattern, group): String?
```

그룹 하나의 텍스트, 또는 `null`입니다. 첫 그룹의 번호는 1입니다. 입력이 매칭되지 않을 때도, 패턴의 그 부분이 없을 때도 `null`이므로 없는 것과 빈 것을 구별할 수 있습니다. `record ... from re"..."`의 `T?` 구성 요소가 이것을 씁니다.

<!-- en: d0e52ee92d -->
### Pattern 리터럴을 받는 오버로드

`re"..."` 리터럴은 `java.util.regex.Pattern`입니다. 위의 모든 메서드는 텍스트 대신 이것을 받을 수 있습니다.

```
Regex::matches(input, pattern: Pattern): Boolean
Regex::find(input, pattern: Pattern): Boolean
Regex::findAll(input, pattern: Pattern): List[String]
Regex::findFirst(input, pattern: Pattern): String
Regex::groups(input, pattern: Pattern): List[String]
Regex::groupsAll(input, pattern: Pattern): List[List[String]]
Regex::replace(input, pattern: Pattern, replacement): String
Regex::replaceFirst(input, pattern: Pattern, replacement): String
Regex::split(input, pattern: Pattern): List[String]
Regex::split(input, pattern: Pattern, limit): List[String]
```

```
val p = re"[\w.]+@[\w.]+";
val emails: List[String] = Regex::findAll("alice@example.com", p);
```

<!-- en: a7547721c6 -->
### 예제

```
val text: String = "Email: alice@example.com, bob@test.org";
val emails: List[String] = Regex::findAll(text, "[\\w.]+@[\\w.]+");
// ["alice@example.com", "bob@test.org"]

val masked: String = Regex::replace(text, "@[\\w.]+", "@***");
// "Email: alice@***, bob@***"

if (Regex::matches("hello123", "[a-z]+\\d+")) {
  IO::println("Pattern matched!");
}
```

---

<!-- en: 909e920b00 -->
## Map 메서드

`java.util.Map` 자체의 메서드 외에 `Map`에 있는 메서드와, 맵을 만드는 `List` 메서드 두 개입니다. prelude에 Onion으로 작성되어 있으며 임포트가 필요 없습니다. 수신 객체는 `null`이면 안 됩니다. 이 메서드들은 `onion.Maps` 클래스를 대체했습니다. [1.0으로 옮기기](../migration/pre-1.0.md)를 참고하세요.

<!-- en: 325e0125f8 -->
### 만들기

```onion
val m: Map[String, Int] = ["a": 1, "b": 2]   // a LinkedHashMap: insertion order, mutable
val empty: Map[String, Int] = [:]            // empty, mutable
```

<!-- en: 0877de1944 -->
### 접근

| 호출 | 결과 |
|------|--------|
| `m.getOrElse("x") { compute() }` | 키의 값. 블록은 키가 없을 때만 실행됩니다 |
| `m.getOrPut("x") { make() }` | 키의 값. 없으면 블록을 실행하고 그 결과를 저장합니다. 재귀 메모이제이션처럼 블록에서 맵 자신을 써도 됩니다 |
| `m.keys()` | 순서대로 나열한 키의 `List`. 맵과 분리된 사본입니다 |
| `m.toList()` | 순서대로 나열한 항목의 `List[Map.Entry[K, V]]` |
| `m.getOrDefault("x", 0)` | `java.util.Map` 자체의 메서드 |
| `m.values()` | `java.util.Map` 자체의 메서드. 사본이 아니라 맵을 그대로 비추는 뷰입니다 |

<!-- en: 0dba842083 -->
### 변환

결과 맵은 수신 객체의 순회 순서를 유지합니다.

```onion
m.mapValues((v: Int) -> v * 2)                 // same keys, new values; mutable
m.mapKeys((k: String) -> k.toUpperCase())      // new keys; mutable. Equal new keys: the later entry wins
m.filter((k: String, v: Int) -> v > 0)         // the accepted entries; mutable
m.filterKeys((k: String) -> k.startsWith("a")) // by key; mutable
m.filterValues((v: Int) -> v > 0)              // by value; mutable
m.invert()                                     // keys and values swapped; mutable
m.sortedByKey()                                // in the order of the keys; mutable
m.mapMap((e) -> new AbstractMap.SimpleEntry[Int, String](e.getValue(), e.getKey()))   // a new Map of what f makes of each entry; mutable
m.map((k: String, v: Int) -> k + "=" + v)      // one value per entry, as a mutable List
m.toList((k: String, v: Int) -> k + "=" + v)   // the same as map
m.forEach((k: String, v: Int) -> println(k))   // java.util.Map's own method
```

후행 람다에는 매개변수 타입이 필요 없습니다: `m.map { k, v -> k + "=" + v }`.

<!-- en: dd34263ba5 -->
### 조회

```onion
m.count((k: String, v: Int) -> v > 0)          // how many entries are accepted
m.anyEntry((k: String, v: Int) -> v < 0)       // true if at least one is accepted
m.allEntries((k: String, v: Int) -> v >= 0)    // true if every one is accepted (true when empty)
m.any((k: String, v: Int) -> v < 0)            // `any`, `all` and `none`, as on a list
m.all((k: String, v: Int) -> v >= 0)
m.none((k: String, v: Int) -> v < 0)
m.contains("a")                                // true if the map has the key; also `"a" in m`
```

<!-- en: a02ae82f24 -->
### 리스트로 만들기

```onion
xs.groupBy((x: Item) -> x.category())   // Map[K, List[Item]]; the map and its lists are mutable
xs.countBy((x: Item) -> x.category())   // Map[K, Int] of frequencies; mutable
xs.addFirst(item)                       // these four change xs itself
xs.addLast(item)
xs.removeFirst()                        // gives the element; NoSuchElementException when xs is empty
xs.removeLast()
xs.getOrNull(9)                         // null outside the list, where xs[9] throws
foreach i in xs.indices() { ... }       // the positions, 0..<xs.size
xs.lastIndex()                          // the last position; -1 for an empty list
```

키는 처음 나온 순서대로 놓입니다. 둘 다 배열에도 쓸 수 있습니다.

<!-- en: 52e528e4fd -->
### 결합

모두 변경할 수 있는 새 맵을 반환하고, 수신 객체는 그대로 둡니다.

```onion
m.merge(other)                                 // other's value wins for a key in both
m + other                                      // the same; also m.plus(other), and m += other for a var
m.mergeWith(other, (x: Int, y: Int) -> x + y)  // a key in both gets combine(m's, other's)
m.maxBy((k: String, v: Int) -> v)              // the entry with the greatest value; null for an empty map
m.minBy((k: String, v: Int) -> v)              // the entry with the smallest
m.sumBy((k: String, v: Int) -> v)              // the sum over the entries
m.sortedBy((k: String, v: Int) -> -v)          // a copy in that order; mutable
m.update("a", (v: Int) -> v + 1)               // one value replaced; a plain copy when the key is absent
```

인수가 세 개인 `m.merge(key, value, f)`는 `java.util.Map` 자체의 메서드이며 `m`을 변경합니다.

---

<!-- en: a59d3c15c1 -->
## Set 메서드

`java.util.Set` 자체의 메서드 외에 `Set`에 있는 메서드입니다. prelude에 Onion으로 작성되어 있으며 임포트가 필요 없습니다. 수신 객체는 `null`이면 안 됩니다. 이 메서드들은 `onion.Sets` 클래스를 대체했습니다. [1.0으로 옮기기](../migration/pre-1.0.md)를 참고하세요.

<!-- en: 6b62b8521f -->
### 만들기

```onion
val a = Set::of(1, 2, 3)               // unmodifiable (java.util.Set)
val b = new HashSet[Int]()             // empty, mutable
val c = [1, 1, 2, 3].toSet()           // distinct, first-seen order, mutable
a.toList()                             // back to a List: mutable, iteration order
```

<!-- en: e01a39acf5 -->
### 집합 연산

결과 집합은 수신 객체의 순회 순서를 유지합니다.

| 호출 | 결과 |
|------|--------|
| `a.union(b)`, `a + b`, `a.plus(b)` | 둘 중 어느 하나에라도 있는 모든 요소. 변경 가능 |
| `a.intersection(b)` | 양쪽에 모두 있는 요소. 변경 가능 |
| `a.difference(b)`, `a - b`, `a.minus(b)` | `a`에 있고 `b`에 없는 요소. 변경 가능 |
| `a.symmetricDifference(b)` | 둘 중 한쪽에만 있는 요소. 변경 가능 |
| `a.isSubsetOf(b)` | `a`의 모든 요소가 `b`에 있으면 `true` |
| `a.isSupersetOf(b)` | `b`의 모든 요소가 `a`에 있으면 `true` |
| `a.isDisjoint(b)` | 둘에 공통된 요소가 없으면 `true` |
| `a.containsAll(b)` | `java.util.Set` 자체의 메서드. 인수가 `null`이면 `NullPointerException`을 던집니다 |

<!-- en: ba79cbbc59 -->
### 함수형 연산

```onion
a.map((x: Int) -> x * 2)               // Set of the distinct results; mutable
a.filter((x: Int) -> x > 1)            // Set of the accepted elements; mutable
a.count((x: Int) -> x > 1)             // how many elements are accepted
a.any((x: Int) -> x > 2)               // true if at least one is accepted
a.all((x: Int) -> x > 0)               // true if every one is accepted (true when empty)
a.find((x: Int) -> x > 2)              // the first accepted element, or null
a.forEach((x: Int) -> println(x))      // java.lang.Iterable's own method
```

`map`과 `filter`는 결과를 `LinkedHashSet`에 모으므로, 요소가 처음 만들어진 순서가 유지됩니다.

---

<!-- en: 24a9b9c84c -->
## 다음 단계

- [언어 명세](specification.md): 공식 언어 명세
- [컴파일러 구조](compiler-architecture.md): 컴파일러의 내부
- [Java 상호 운용](../guide/java-interop.md): Java 라이브러리 사용
