<!-- en: 30948890a4 -->
# 스크립팅과 CLI 예제

Onion은 명령줄 스크립트와 작은 자동화 작업에 잘 맞습니다. 이 페이지에서는 인수 해석, 프로세스 실행, 파일 입출력의 실용적인 패턴을 보여 줍니다.

<!-- en: cc857aecb2 -->
## 명령줄 인수 해석하기

`Args` 모듈로 플래그, 옵션, 위치 인수를 해석합니다.

```onion
val parsed = Args::parse(args)

val name: String = parsed.option("name", "World")
val count: Int = parsed.intOption("count", 1)
val verbose: Boolean = parsed.flag("verbose")
val rest: List[String] = parsed.positional()

if verbose {
  println("name=" + name + " count=" + count)
}

for var i: Int = 0; i < count; i = i + 1 {
  println("Hello, " + name + "!")
}
```

다음과 같이 실행합니다.

```bash
onion greet.on --name Alice --count 3 --verbose
```

<!-- en: 251f0aaa47 -->
## 파일 읽고 쓰기

`file"..."` 리소스 리터럴을 쓰고, 경로가 동적이면 `file(...)` 함수를 씁니다.

```onion
val content: String = file("input.txt").text()
println("Read " + content.length() + " characters")

file("output.txt").write("Hello from Onion\n")
```

CSV 파일도 지원합니다.

```onion
val rows: List[Map[String, String]] = file("data.csv").csvRows()
foreach row: Object in rows {
  val m = row as Map
  println("name=" + m.get("name") + " age=" + m.get("age"))
}
```

<!-- en: d7aed3cb24 -->
## 셸 명령 실행하기

`Proc` 모듈을 쓰면 외부 프로그램을 실행하고 출력을 캡처하기 쉽습니다.

```onion
val result = Proc::capture("git", "status")
if result.succeeded() {
  println(result.stdout())
} else {
  println("failed: " + result.stderr())
}
```

셸을 거쳐 파이프라인을 실행할 수도 있습니다.

```onion
val sorted = Proc::capture("sh", "-c", "cat words.txt | sort | uniq -c")
println(sorted.stdout())
```

<!-- en: 223a3c8ce8 -->
## 정적 임포트로 스크립트 깔끔하게 쓰기

정적 메서드를 하나씩 임포트하면 클래스 이름을 되풀이하지 않아도 됩니다.

```onion
import { java.lang.Math::max; java.lang.Math::min; }

println(max(10, 20))
println(min(10, 20))
```

클래스의 정적 멤버 전체를 임포트할 수도 있습니다.

```onion
import { java.lang.Math }

println(max(10, 20))
println(Math::PI)
```

<!-- en: 6c7c37b0c4 -->
## 완성 예제: CLI와 설정 파일

**`ConfigApp.on`** 은 인수 해석과 YAML 설정 파일을 결합합니다.

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

def defaultConfig(): ServerConfig {
  return new ServerConfig("localhost", 8080, false)
}

val parsed = Args::parse(args)
val configPath: String = parsed.option("config", "")
val portOverride: Int = parsed.intOption("port", -1)
val debugFlag: Boolean = parsed.flag("debug")

val base: ServerConfig =
  if configPath.length() > 0 {
    val loaded = ServerConfig::fromYaml(file(configPath).text())
    if loaded != null { loaded } else { defaultConfig() }
  } else {
    defaultConfig()
  }

val port = if portOverride >= 0 { portOverride } else { base.port() }
val debug = if debugFlag { true } else { base.debug() }

println("host=" + base.host())
println("port=" + port)
println("debug=" + debug)
```

다음과 같이 실행합니다.

```bash
onion ConfigApp.on --config server.yaml --port 9000 --debug
```

<!-- en: 6b3779d669 -->
## 프로세스 파이프라인 예제

**`ShellPipeline.on`** 은 `wc`, `sort`, `head`를 파이프라인으로 실행합니다.

```onion
val inputPath = "words.txt"

val countResult = Proc::capture("wc", "-l", inputPath)
println("wc exit=" + countResult.status() + " out=" + countResult.stdout().trim())

val pipelineResult = Proc::capture("sh", "-c", "sort " + inputPath + " | head -n 3")
println(pipelineResult.stdout())
```

<!-- en: b5a512c21c -->
## 확장 메서드로 만드는 단위 변환기

**`UnitConverter.on`** 은 확장 메서드로 `Double`에 단위 변환을 추가합니다.

```onion
extension Double {
  def celsiusToFahrenheit(): Double {
    return this * 9.0 / 5.0 + 32.0
  }
  def kilometersToMiles(): Double {
    return this * 0.621371
  }
  def rounded(decimals: Int): Double {
    val factor = Math::pow(10.0, decimals as Double)
    return (Math::round(this * factor) as Double) / factor
  }
}

val celsius = 25.0
println(celsius + "C = " + celsius.celsiusToFahrenheit().rounded(2) + "F")
```

<!-- en: 841fe08d68 -->
## 로그를 읽고, 읽지 못한 줄 알리기

`parseAll`은 형식이 잘못된 줄을 흔적 없이 버립니다. shape는 줄마다 `Outcome`을 하나씩 반환하므로, 읽은 행과 나머지가 실패한 이유를 줄 번호와 함께 모두 얻습니다.

**`LogLines.on`**

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}

def main(): void {
  val log = "10.0.0.1 GET /a 200\nbroken line\n10.0.0.2 GET /b 404"
  val each = Access::common().eachLine(log, Origin::atLine("access.log", 1))

  val rows = Outcome::values(each)
  val bad = Outcome::defects(each)

  println(rows.size + " read, " + bad.size + " not read")
  foreach d: Defect in bad {
    println("  line " + d.origin().line() + ": " + d.expected())
  }

  val first = rows[0] as Access
  println(Access::common().print(first))
}
```

<!-- en: 722b67310f -->
## 설정을 망가뜨리지 않고 편집하기

**ConfigEdit.on**

```onion
record Server(host: String, port: Int, debug: Boolean) {
  shape cfg = config
}

tool setport(path: String, port: Int): Int
  requires { read(path), write(path), console }
{
  val read = file(path).readLossless(Server::cfg())
  if read.isBad() { return 1 }
  val out = read.get().edit { v -> v.copy(port = port) }.render()
  Files::writeText(path, out)
  IO::println("port -> " + port)
  return 0
}
```

주석, 빈 줄, 키 순서, 간격, 알 수 없는 키가 모두 그대로 남고, `diff`에는 한 줄만 나타납니다. `--plan`은 아무 일도 일어나기 전에 읽기와 쓰기를 보여 줍니다.

<!-- en: 33ccf282a7 -->
## 다음 단계

- [JSON과 HTTP](json-http.md) - 네트워크와 데이터 형식 스크립팅
- [오류 처리](error-handling.md) - 입력을 검증하고 실패 처리하기
- [스크립트 실행기](../tools/script-runner.md) - 스크립트 바로 실행하기
