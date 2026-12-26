<!-- en: 592c9d6056 -->
# 스크립팅

Onion은 bash로 감당하기 어려울 만큼 커진 셸 스크립트를 대신하도록 만들어졌습니다. 이 페이지에서는 스크립트 작성에 쓰는 도구를 처음부터 끝까지 둘러봅니다.

<!-- en: 275a0da261 -->
## 스크립트 실행

```bash
onion script.on arg1 arg2     # compile in memory and run
onion --watch script.on       # rerun on every save
onion repl                    # interactive REPL
```

스크립트에 shebang을 쓸 수 있습니다.

```onion
#!/usr/bin/env onion
println("hello")
```

최상위 문은 순서대로 실행되며, `args`에 명령줄 인수가 들어 있습니다. 컴파일 오류가 있으면 0이 아닌 상태로 종료합니다.

<!-- en: fa4e5194d6 -->
## 명령줄 인수

```onion
val opts = Args::parse(args)

if opts.flag("verbose") { ... }          // --verbose (-v is flag("v"))
val out = opts.option("output", "a.txt") // --output=x or --output x
val n = opts.intOption("count", 1)       // numeric with default
val files = opts.positional()            // everything else
```

`flag(..)`와 `option(..)`은 `positional()`보다 **먼저** 호출하세요. `--verbose a.txt`는 플래그와 파일일 수도, 값이 있는 옵션일 수도 있습니다. 파서는 여러분이 물어볼 때 결정합니다. `flag("verbose")`만 물었다면 `a.txt`는 `positional()`로 돌아갑니다. `positional()`을 먼저 읽으면 `a.txt`는 아직 거기에 없습니다.

<!-- en: c64dc96ceb -->
## 외부 명령 실행

```onion
val branch = Proc::run("git", "branch", "--show-current")  // capture stdout, throw on failure

val r = Proc::capture("sh", "-c", "ls missing")            // never throws
if r.failed() { println(r.stderr()) }

val code = Proc::exec("make", "build")                     // inherit console, exit status
```

`Proc::runIn(dir, ...)` 같은 변형은 작업 디렉터리를 받습니다. `Proc::command("make").eachLine { l -> ... }`는 출력이 나오는 대로 넘겨주고, `Proc::command("node", "api.js").start()`는 명령을 [스크립트와 나란히](../reference/stdlib.md#proc-module) 실행합니다.

<!-- en: 5c0426ca91 -->
## 질문, 색, 진행 상황

```onion
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }
if Terminal::confirm("Start on #{port}?", true) { println(Terminal::green("started")) }
Terminal::progress("Copying", Files::glob(".", "*.txt")) { f -> Files::copy(f, f + ".bak") }
```

파이프와 CI에서도 알맞게 동작합니다. 색과 막대가 나오지 않고, 미리 정한 답이 있는 질문은 그 답을 씁니다. [Terminal 모듈](../reference/stdlib.md#terminal-module)을 참고하세요.

<!-- en: fcc4af613c -->
## 파일과 글로브

```onion
val text = Files::readText("config.txt")
Files::writeText("out.txt", text.toUpperCase())

foreach f: String in Files::glob(".", "*.on") {
  println(f)
}
Files::glob("src", "**/*.java")    // recursive
```

<!-- en: 74f8e50199 -->
## JSON과 HTTP

```onion
val body = Http::get("https://api.github.com/repos/onion-lang/onion")
val v = Json::value(body)
println(v["name"].asString() + " stars=" + v["stargazers_count"].asInt())
```

`Json::value`는 안으로 찾아 들어갈 수 있는 값을 반환합니다. 객체와 배열을 인덱스로 따라간 뒤 `asString` / `asInt` / `asDouble` / `asBoolean`으로 변환하세요. 없는 경로는 예외를 던지지 않고 `isNull()`로 알려 줍니다.

<!-- en: ebf03e4cff -->
## 접두사가 붙은 리터럴

`re"..."` / `file"..."` / `http"..."`는 원시 문자열 리터럴입니다. 백슬래시가 그대로 전달되므로 `\\d`처럼 이스케이프할 필요가 없으며, 각각 `re(...)`, `file(...)`, `http(...)` 호출로 바뀝니다.

```onion
val p    = re"\d+-\d+"                        // compiled Pattern
val rows = file"data.csv".csvRows()           // read + RFC 4180 parse, header-mapped
val text = file"notes.txt".text()             // also: lines() / json() / write() / append()
val body = http"https://api.example.com".get() // also: getJson() / post() / postJson()
```

리터럴과 함수 형태는 동등하므로 동적인 값에는 `file(path)`를 쓰면 됩니다.

접두사는 `re`/`file`/`http`에 한정되지 않습니다. **어떤 식별자든** 바로 뒤에 원시 문자열이 오면 `prefix("...")`로 바뀌는 리터럴이 됩니다. 따라서 그 이름의 함수를 정의하기만 하면 별도의 장치 없이 자신만의 리터럴을 만들 수 있습니다.

```onion
def sql(query: String): String = "[SQL] " + query.trim()
def money(raw: String): Double = Double::parseDouble(raw.substring(1))

sql"SELECT * FROM users WHERE id = 5"   // -> sql("SELECT ...")
money"$19.99"                            // -> money("$19.99") -> 19.99
```

식별자는 따옴표에 바로 붙어 있어야 합니다(`prefix"..."`). 공백이 있으면(`prefix "..."`) 평범한 식별자 뒤에 문자열이 온 것입니다. 예약어 바로 뒤의 문자열은 영향을 받지 않습니다. `return"x"`는 호출이 아니라 그대로 `return "x"`입니다. 정의되지 않은 접두사는 어휘 분석 오류가 아니라 일반적인 “메서드를 찾을 수 없음” 오류입니다.

<!-- en: d2171cc26b -->
## 패턴이 붙은 레코드

레코드에 정규식을 붙이면 그 형태에서 타입이 있는 파서가 파생되고, 캡처 그룹은 구성 요소의 타입으로 변환됩니다.

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val hits = Access::parseAll(file"access.log".text())   // List[Access], bad lines skipped
val one  = Access::parse(line)                          // Access? (null on no match)
```

`null` 대신 어떤 줄이 왜 실패했는지 알고 싶다면 `shape` 절을 쓰세요. Shape 가이드에 [무엇을 쓸지](shapes.md#from-re-or-shape) 정리한 표가 있습니다.

<!-- en: 6014fea5de -->
## `derive!`로 직렬화 파생하기

`derive!(Json)` / `derive!(Yaml)`은 레코드의 형태에서 한 형식의 양방향 변환을 모두 만들어 줍니다. 직렬화 코드를 손으로 쓸 필요가 없습니다. `derive!`는 타입 클래스가 아니라 매크로입니다(`!`는 사용하는 자리에서 전개된다는 표시입니다). 쓸 때는 `u.toJson()`, 읽을 때는 `User::fromJson(s)`를 사용합니다.

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

u.toJson()                   // {"name":"ko","age":3}
val a = User::fromJson(s)    // User?  (null on bad input)
u.toYaml()                   // name: ko\nage: 3
val b = User::fromYaml(s)    // User?
```

모든 형식이 하나의 `toMap` / `fromMap` 핵심을 공유합니다. 그래서 형식을 추가하려면 공유하는 `Map`에 대해 `parse` / `stringify`를 갖춘 표준 라이브러리 타입만 있으면 되고, 매크로는 바뀌지 않습니다. 한 레코드에 `derive!(...)`와 `from re"..."` 절을 함께 쓸 수 있습니다. 지원하는 구성 요소 타입은 스칼라 String / Int / Long / Double / Float / Boolean / Short / Byte, enum, `java.time` 값, `BigDecimal`, `BigInteger`, `UUID`, `URI`와 그 `T?`이며, 리스트나 중첩된 레코드는 컴파일 오류(E0062)입니다. 알 수 없는 마커는 E0063입니다.

<!-- en: 57c99ab3eb -->
## 빌드가 실행하는 검사

`Boolean`을 반환하고 `ensures result`라고 쓴 `static def`는 스크립트를 빌드할 때마다 컴파일러가 실행합니다. 명세가 별도의 테스트 모음이 아니라 코드 바로 옆에 있게 됩니다.

```onion
record Pt(x: Int, y: Int) from re"(-?\d+),(-?\d+)" {
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::parse(Pt::format(p)) == p
  static def parsesThreeFour(): Boolean
    ensures result
    = Pt::parse("3,4") == new Pt(3, 4)
}
```

- **매개변수가 없으면:** 메서드는 `true`를 반환해야 합니다.
- **매개변수가 있으면:** 컴파일러가 표본 값을 생성하고, 메서드는 그 모두에 대해 `true`를 반환해야 합니다. `roundtrip`은 `format`이 쓴 것을 `parse`가 다시 읽어 내는지 검사합니다.
- **실패한 검사**는 컴파일 오류(E0113)입니다. 메시지에 실패한 값이 표시됩니다.
- **표본을 만들 수 없는 매개변수 타입**도 E0113이며, 조용히 건너뛰지 않습니다.

<!-- en: 3ba22ea000 -->
## 파이프라인 연산자

`e |> f`는 `f(e)`를 호출하고, `e |> f(a)`는 `e`를 첫 번째 인수로 넣습니다. `|>` 앞에서 줄을 바꾸면 파이프라인이 이어집니다.

```onion
file"access.log".lines()
  .map { l -> classify(l) }
  .groupBy { c -> c }
  .mapValues { xs -> xs.size }
  |> println
```

<!-- en: 12f5a57859 -->
## 자동 CLI

타입이 있는 매개변수를 가진 최상위 `main`에서 명령줄 인터페이스 전체가 파생됩니다. 필수 매개변수는 위치 인수가 되고, 기본값이 있는 매개변수는 `--name` 플래그가 되며(`Boolean` 기본값은 스위치), 오류가 나면 사용법이 자동으로 표시됩니다.

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void {
  var msg = "hello " + name + " x" + count
  if loud { msg = msg.toUpperCase() }
  println(msg)
}
```

```console
$ onion greet.on world --count 5 --loud
HELLO WORLD X5
$ onion greet.on world --count=5 --loud     # --name=value form works too
HELLO WORLD X5
$ onion greet.on --help                      # prints usage and exits 0
usage: greet.on <name> [--count VALUE] [--loud] [--help]
$ onion greet.on
error: missing argument: name
usage: greet.on <name> [--count VALUE] [--loud] [--help]
```

플래그는 `--name value`와 `--name=value`를 모두 받습니다. `--help`(또는 `-h`)는 생성된 사용법을 출력하고 종료합니다. camelCase 매개변수는 kebab-case 플래그로도 쓸 수 있습니다. `def main(makeSample: Boolean = false)`는 `--make-sample`(사용법에 표시되는 형태)과 `--makeSample`을 모두 받습니다.

`List`는 여러 값을 받습니다. 기본값이 없으면 남은 인수를 모으고, 있으면 반복할 수 있는 플래그가 됩니다.

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void {
  println("#{files.size} files, tags #{tags}, depth #{depth}")
}
```

```console
$ onion index.on a.md b.md --tags x --tags y
2 files, tags [x, y], depth 3
```

`main`이 반환하는 `Int`는 종료 코드이므로 셸이나 CI 작업이 실패를 알아챌 수 있습니다.

```onion
def main(path: String): Int {
  if !Files::exists(path) {
    System::err.println("no such file: " + path)
    return 1
  }
  println(Files::readLines(path).size)
  return 0
}
```

<!-- en: eccfe8ed0f -->
## 모두 합치기

```onion
#!/usr/bin/env onion
record Hit(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

def main(log: String, minStatus: Int = 500): void {
  Hit::parseAll(file(log).text())
    .filter { h -> h.status() >= minStatus }
    .groupBy { h -> h.path() }
    .mapValues { xs -> xs.size }
    |> println
}
```
