<!-- en: cb639ffce9 -->
# 스크립트 실행기(onion)

`onion` 명령은 `.class` 파일을 만들지 않고 Onion 소스 파일을 메모리에서 바로 컴파일해 실행합니다.

<!-- en: 8129b272ec -->
## 사용법

```bash
onion [options] source_file [program arguments]
```

<!-- en: d3ad6f781e -->
## 옵션

<!-- en: 6825b00600 -->
### `-classpath <classpath>`

컴파일하고 실행할 때의 classpath를 설정합니다.

```bash
onion -classpath lib/mylib.jar MyScript.on
```

<!-- en: e6054f2b3f -->
### `-encoding <encoding>`

소스 파일의 문자 인코딩을 지정합니다. 기본값은 UTF-8입니다.

```bash
onion -encoding UTF-8 MyScript.on
```

<!-- en: 44d2ab6d1c -->
### `-maxErrorReport <count>`

보고할 컴파일 오류의 수를 제한합니다.

```bash
onion -maxErrorReport 10 MyScript.on
```

<!-- en: af606d3650 -->
### `-super <super class>`

최상위 스크립트에서 합성되는 클래스가 확장할 클래스를 지정합니다. 소스에 명시적인 클래스 선언이 없을 때만 의미가 있습니다.

```bash
onion -super java.lang.Object MyScript.on
```

<!-- en: a4fef9621a -->
### `--verbose`

스크립트를 실행하기 전에 컴파일 각 단계(구문 분석, 재작성, 타입 검사, 코드 생성)에 걸린 시간을 보여 줍니다.

```bash
onion --verbose MyScript.on
```

<!-- en: 54431641ab -->
### `--dump-ast`

스크립트를 실행하기 전에 구문 분석한 AST를 stderr에 출력합니다.

```bash
onion --dump-ast MyScript.on
```

<!-- en: a28a04f91c -->
### `--dump-typed-ast`

스크립트를 실행하기 전에 타입이 붙은 AST의 요약(클래스, 필드, 메서드)을 stderr에 출력합니다.

```bash
onion --dump-typed-ast MyScript.on
```

<!-- en: 91664f11f1 -->
### `--profile-compile`

스크립트를 실행하기 전에 컴파일 프로파일을 출력합니다.

```bash
onion --profile-compile MyScript.on
```

<!-- en: fba10e21f5 -->
### `--profile-format <text|json>`

프로파일 출력을 텍스트나 JSON 중에서 고릅니다.

```bash
onion --profile-compile --profile-format json MyScript.on
```

<!-- en: 059a245730 -->
### `--profile-output <target>`

컴파일 프로파일을 `stderr`, `stdout` 또는 파일 경로에 씁니다.

```bash
onion --profile-compile --profile-format json \
      --profile-output target/script-profile.json \
      MyScript.on
```

<!-- en: 64fc08097a -->
### `--warn <off|on|error>`

경고 보고를 제어합니다. `error`는 경고를 컴파일 오류로 취급합니다.

```bash
onion --warn error MyScript.on
```

<!-- en: 5c09e574d1 -->
### `--Wno <codes>`

특정 종류의 경고를 코드나 이름으로 끕니다.

```bash
onion --Wno W0001,unused-parameter MyScript.on
```

<!-- en: 54583c1024 -->
### `--contract-seed <n>` / `--contract-samples <n>`

매개변수가 있는 술어(`ensures result`를 쓴 `static def`)의 표본을 만드는 방법을 제어합니다. 실패한 표본은 그것을 만든 설정을 알려 주므로 실행을 똑같이 되풀이할 수 있습니다. 표본 수를 늘리면 탐색 범위가 넓어집니다.

```bash
onion --contract-samples 500 MyScript.on
```

<!-- en: 6b57343456 -->
### `--contracts <off|check|runtime>`

계약 절(메서드의 `requires`와 `ensures`, 클래스의 `invariant`와 `history`)을 받아들이고 정적으로 검사합니다. 미리 보기 기능입니다(RFC #2557). 기본값은 `check`입니다. `--contracts off`에서는 계약 절이 이 플래그를 알려 주는 오류가 되므로, 계약이 조용히 무시되는 일은 없습니다.

`check`는 절의 타입을 검사하고 정적 검사를 실행합니다. **프로그램을 실행할 때는 아무것도 강제하지 않습니다.** `runtime`은 여기에 더해 각 `requires` 절에 가드를 둡니다. 절이 거짓이면 메서드는 본문을 실행하기 전에 절과 메서드를 메시지에 담아 `onion.ContractViolation`(`AssertionError`의 일종)을 던집니다. `ensures`, `invariant`, `history`의 가드는 아직 없습니다. `verify`(증명)는 예약된 이름이며, 실제로 무언가를 검사하게 될 때까지 명령줄이 거부합니다.

```bash
onion --contracts check MyScript.on
```

<!-- en: 11520ca541 -->
### `--effects`

컴파일된 메서드마다 추론된 효과 집합(`read write net exec env clock rand console unknown`, 비어 있으면 순수)을 stderr에 출력합니다.

```bash
onion --effects MyScript.on
```

<!-- en: 97bd1080ae -->
### `--stacktrace`

잡히지 않은 실행 오류에 대해 정리된 진단 보고 대신 원래의 JVM 추적을 출력합니다.

```bash
onion --stacktrace MyScript.on
```

<!-- en: b66d7dacbc -->
### `--watch`

스크립트를 실행하고, 파일이 바뀔 때마다 자동으로 다시 실행합니다. 컴파일 오류와 실행 예외는 감시를 멈추지 않고 출력합니다. 멈추려면 Ctrl-C를 누르세요.

```bash
onion --watch MyScript.on
```

<!-- en: f8f8c53976 -->
## 의존성(`//> using dep`)

스크립트는 필요한 Maven 라이브러리를 `-classpath`로 받는 대신, scala-cli의 문법으로 자신의 머리 부분에 선언합니다.

```onion
//> using dep "org.apache.poi:poi-ooxml:5.5.1"

import { org.apache.poi.xssf.usermodel.XSSFWorkbook }

tool book(dst: String): Int requires { write(dst), unknown } {
  val wb = new XSSFWorkbook()
  wb.createSheet("report").createRow(0).createCell(0).setCellValue("hello")
  val bytes = new java.io.ByteArrayOutputStream()
  wb.write(bytes)
  wb.close()
  Files::writeBytes(dst, bytes.toByteArray())   // the `write(dst)` the tool declares
  return 0
}
```

```bash
onion book.on report.xlsx --plan
```

Maven Central에 없는 라이브러리에는 저장소도 필요합니다.

```onion
//> using repository "https://nexus.example.com/repository/maven-public"   // optional
//> using dep "com.example.internal:ledger:2.3.0"
```

- `using dep`에는 `"group:artifact:version"` 좌표를 하나 이상, `using repository`에는 절대 `http`, `https`, `file` URL을 하나 이상 씁니다. 값에는 따옴표를 붙여도 되고 안 붙여도 되며, 줄 끝에 `// comment`를 쓸 수 있습니다. 복수형 `deps`와 `repositories`도 됩니다.
- 저장소는 프로젝트의 `[[repositories]]`와 똑같이, 적힌 순서대로 Maven Central보다 **먼저** 찾습니다. 프로젝트와 같은 Apache Ivy 해석기를 씁니다.
- 얻은 jar는 전이 의존성까지 포함해 컴파일할 때와 실행할 때 모두 classpath에 있습니다. `--effects`, tool의 `--plan`/`--help`, `--watch`, `ONION_DAEMON=1`에서도 마찬가지입니다(데몬도 같은 jar로 컴파일합니다).
- 지시어는 **맨 앞의 주석 블록**에서만 읽습니다. 선택적인 `#!` 줄 다음, 코드가 나오기 전의 빈 줄과 주석입니다. 그곳의 `//>` 줄은 올바른 형식의 지시어여야 하며, 코드 뒤의 `//> using` 줄은 무시되는 주석이 아니라 오류입니다. 형식이 잘못된 지시어는 스크립트, 줄, 열을 알려 주고 컴파일 전에 실행을 멈춥니다.
- 버전은 정확해야 합니다. 범위(`[1.0,2.0)`), `latest.*`, `LATEST`, `RELEASE`, `1.+`는 거부되고, 같은 모듈의 두 버전도 거부됩니다. `onion.toml`의 `[dependencies]`와 같은 코드의 같은 규칙이므로 프로젝트가 받는 좌표는 스크립트도 받습니다. Scala의 `group::artifact` 형식은 지원하지 않으므로 아티팩트의 전체 이름을 쓰세요.
- 다운로드 진행 상황은 stderr에 출력됩니다.
- `onionc`도 컴파일하는 파일에서 같은 구문 분석기와 캐시로 같은 지시어를 읽습니다([컴파일러](compiler.md) 참고). `onionc --print-classpath`는 지시어로 얻은 classpath를 출력합니다.
- 언어 서버도 읽습니다. 독립 스크립트는 지시어로 얻은 jar를 대상으로 검사합니다([언어 서버](language-server.md) 참고).

**스크립트에는 잠금 파일이 없습니다.** 지시어는 직접 의존성을 고정하지만 전이 의존성의 버전은 그때의 해석 결과에 달려 있으므로, 같은 스크립트라도 컴퓨터마다 다른 전이 jar로 실행될 수 있습니다. 그것이 문제가 된다면 [프로젝트](project-cli.md)로 만드세요. `onion.toml`에 `[dependencies]`를 쓰고 `onion.lock`을 커밋합니다.

의존성 해석을 되풀이하지 않도록, Onion은 지시어 묶음(정렬한 의존성과 순서대로 나열한 저장소의 해시)마다 classpath를 Onion 캐시 디렉터리의 `script-deps/`에 저장하고, 거기 적힌 jar가 모두 있는 한 다시 씁니다. 캐시 디렉터리는 `$ONION_CACHE_DIR`(또는 `-Donion.cache.dir`)이 설정되어 있으면 그곳이고, 아니면 Windows에서는 `%LOCALAPPDATA%\onion\cache`, macOS에서는 `~/Library/Caches/onion`, 그 밖에서는 `$XDG_CACHE_HOME/onion`(`~/.cache/onion`)입니다. 언제든 지워도 안전하며, 다음 실행 때 새로 해석합니다.

<!-- en: 634634929b -->
## 프로그램 인수

소스 파일 뒤의 인수는 프로그램에 전달됩니다.

```bash
onion MyScript.on arg1 arg2 arg3
```

코드에서는 다음과 같이 접근합니다.

```onion
class MyScript {
  public:
    static def main(args: String[]): void {
      foreach arg: String in args {
        println("Argument: " + arg)
      }
    }
}
```

<!-- en: a6d93a28d8 -->
## 진입점

스크립트 실행기는 진입점을 자동으로 정합니다.

<!-- en: 0fee08590f -->
### 1. 명시적인 main 메서드

클래스에 `main` 메서드가 있으면 그것이 진입점입니다.

```onion
class MyProgram {
  public:
    static def main(args: String[]): void {
      println("Hello from main method")
    }
}
```

<!-- en: b2b4fb5fbc -->
### 2. main이 있는 첫 번째 클래스

여러 클래스에 `main` 메서드가 있으면 첫 번째 것을 씁니다.

```onion
class First {
  public:
    static def main(args: String[]): void {
      println("This will run")
    }
}

class Second {
  public:
    static def main(args: String[]): void {
      println("This won't run")
    }
}
```

<!-- en: 22b76fffc3 -->
### 3. 최상위 선언과 식

명시적인 `main` 메서드가 없으면 첫 번째 최상위 선언이나 식이 진입점입니다.

```onion
println("Hello, World!")

val x: Int = 10
println("x = " + x)

// These block elements execute immediately
```

<!-- en: 0d19ab4631 -->
## 예제

<!-- en: 7625fa73c2 -->
### 간단한 스크립트

**hello.on:**
```onion
println("Hello, World!")
```

실행:
```bash
$ onion hello.on
Hello, World!
```

<!-- en: a9d9a864ee -->
### 인수 받기

**greet.on:**
```onion
class Greeter {
  public:
    static def main(args: String[]): void {
      if args.length > 0 {
        println("Hello, " + args[0] + "!")
      } else {
        println("Hello, stranger!")
      }
    }
}
```

실행:
```bash
$ onion greet.on Alice
Hello, Alice!

$ onion greet.on
Hello, stranger!
```

<!-- en: 76b5802a43 -->
### 빠른 계산

**calc.on:**
```onion
val a: Int = 10
val b: Int = 20
println("Sum: " + (a + b))
println("Product: " + (a * b))
```

실행:
```bash
$ onion calc.on
Sum: 30
Product: 200
```

<!-- en: dbf454e581 -->
### 파일 처리

**count_lines.on:**
```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

class LineCounter {
  public:
    static def main(args: String[]): void {
      if args.length == 0 {
        println("Usage: onion count_lines.on <filename>")
        return
      }

      val filename: String = args[0]
      val reader: BufferedReader = new BufferedReader(
        new FileReader(filename)
      )

      var count: Int = 0
      var line: String? = null
      while (line = reader.readLine()) != null {
        count = count + 1
      }

      reader.close()
      println("Lines: " + count)
    }
}
```

실행:
```bash
$ onion count_lines.on data.txt
Lines: 42
```

<!-- en: 1a2005bf4e -->
## 메모리에서 컴파일

`onion` 명령은 다음과 같이 동작합니다.

1. 소스 파일을 바이트코드로 컴파일
2. 클래스를 메모리에 로드
3. 진입점 실행
4. `.class` 파일은 만들지 않음

다음 용도에 알맞습니다.
- 간단한 스크립트
- 코드 조각 시험
- 자동화 작업
- 한 번 쓰고 버리는 프로그램

<!-- en: 18d4e59b02 -->
### 두 번째 실행부터는 컴파일하지 않음

`onion`은 스크립트의 컴파일된 클래스를 [Onion 캐시 디렉터리](#dependencies-using-dep)의 `scripts/`에 보관합니다. 바뀌지 않은 스크립트는 여기서 바로 시작하며, 시간이 절반쯤 걸립니다.

- 스크립트의 내용, 옵션, Onion, JDK, 사용하는 jar나 클래스 파일이 바뀌면 다시 컴파일합니다.
- 경고는 컴파일하든 하지 않든 실행할 때마다 출력합니다.
- `ensures result`를 쓴 `static def` 같은 계약은 스크립트를 컴파일할 때 검사하므로, 클래스를 재사용하는 실행에서는 검사하지 않습니다.
- `--verbose`나 컴파일에 관한 것을 출력하는 옵션을 쓰면 항상 컴파일합니다.
- `ONION_SCRIPT_CACHE=off`로 끌 수 있습니다. 디렉터리는 언제 지워도 안전합니다.

<!-- en: 607dcb0e59 -->
## 여러 소스 파일

`onion`은 파일 하나를 실행하고, 그 뒤에 오는 것은 프로그램에 전달합니다. 다른 파일을 먼저 컴파일하고 그 클래스를 classpath에 두세요.

```bash
onionc -d classes Utils.on Helper.on
onion -classpath classes Main.on
```

파일이 여러 개로 늘어나면 [프로젝트](project-cli.md)를 만드세요. `onion run`이 함께 컴파일합니다.

<!-- en: 660ef21289 -->
## 오류 처리

<!-- en: 1e391359c0 -->
### 컴파일 오류

```text
$ onion bad_syntax.on
bad_syntax.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "a"
    |              ~~~
1 error to fix.
```

<!-- en: fde959d9ec -->
### 실행 오류

```text
$ onion runtime_error.on
runtime_error.on:1: error: division by zero
  1 | def f(n: Int): Int = 10 / n
  (run with --stacktrace for the full JVM trace)
```

[`onion debug`](../guide/debugging.md)는 스크립트를 실행하고 실패한 곳의 변수를 보여 줍니다.

<!-- en: 7ef9265f9f -->
## 중단점으로 디버깅하기

편집기에서도 할 수 있습니다. [디버깅](language-server.md#debugging)을 참고하세요. 이 절에서는 `jdb`를 씁니다.

JVM 디버거라면 무엇이든 스크립트를 멈추고, 한 단계씩 실행하고, 변수를 보여 줄 수 있습니다. 5005번 포트에서 디버거를 기다리도록 스크립트를 시작하세요.

```bash
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005" \
  onion script.on
```

그런 다음 다른 터미널에서 연결합니다. `jdb`는 JDK에 들어 있습니다.

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at scriptMain:5
main[1] run
Breakpoint hit: "thread=main", scriptMain.total(), line=5 bci=56
main[1] locals
xs = instance of java.util.ArrayList(id=1438)
sum = 0.0
part = 1.5
main[1] next
```

- 클래스 이름은 파일 이름에 `Main`을 붙인 것입니다. `script.on`은 `scriptMain`이 됩니다.
- 람다의 코드는 `scriptMain$Closure1`처럼 별도의 클래스에 있습니다.
- 디버깅하는 동안에는 `ONION_DAEMON`을 설정하지 마세요.

<!-- en: 8887b6ee99 -->
## onionc와 비교

| 기능 | onion | onionc |
|---------|-------|--------|
| .class 파일 생성 | 아니요 | 예 |
| 실행 | 즉시 | `java` 명령 필요 |
| 용도 | 스크립트, 테스트 | 운영 환경, 라이브러리 |
| 속도 | 작은 프로그램에서 빠름 | 첫 실행 이후에는 같음 |
| 배포 | 소스 필요 | .class/.jar 배포 가능 |

<!-- en: f36216fd38 -->
## 스크립트 작성 모범 사례

<!-- en: 10122aff01 -->
### 셔뱅 줄(유닉스 계열 시스템)

스크립트를 바로 실행할 수 있게 만듭니다.

**hello.on:**
```onion
#!/usr/bin/env onion
println("Hello from script!")
```

실행 권한을 줍니다.
```bash
chmod +x hello.on
./hello.on
```

<!-- en: 10c1c14871 -->
### 오류 메시지

도움이 되는 오류 메시지를 제공하세요.

```onion
class Script {
  public:
    static def main(args: String[]): void {
      if args.length < 2 {
        println("Error: Missing arguments")
        println("Usage: onion script.on <input> <output>")
        return
      }

      // Process arguments...
    }
}
```

<!-- en: cb32a268aa -->
### 종료 코드

알맞은 종료 코드를 반환하세요.

```onion
class Script {
  public:
    static def main(args: String[]): void {
      if args.length == 0 {
        System::exit(1)  // Error
      }

      // Success
      System::exit(0)
    }
}
```

<!-- en: 53810067c8 -->
## 다음 단계

- [컴파일러(onionc)](compiler.md) - 클래스 파일로 컴파일하기
- [REPL](repl.md) - 대화형 프로그래밍
- [예제](../examples/basic.md) - 예제 스크립트
