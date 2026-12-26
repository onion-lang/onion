<!-- en: 58942a6267 -->
# 효과

효과란 파일을 읽거나 네트워크를 쓰는 것처럼, 호출이 프로그램 바깥 세계에 할 수 있는 일입니다. 컴파일러는 모든 메서드의 효과를 알아내며, `--effects`를 붙이면 출력합니다.

```bash
$ onionc --effects Report.on
Report#main(java.lang.String[]): console,read
Report#readCfg(java.lang.String): read
Report#<init>(): pure
```

`onionc --effects`는 컴파일하고 출력합니다. `onion --effects`는 출력한 다음 스크립트를 실행합니다.

이 페이지는 효과의 목록과 정보의 출처, 그리고 분석이 보장하는 것과 보장하지 않는 것을 설명합니다. `tool`은 자신이 해도 되는 일을 효과로 선언합니다. [tool 가이드](../guide/tools.md)를 참고하세요.

<!-- en: a3866f3c85 -->
## 어휘

메서드는 효과의 집합을 가집니다. 빈 집합은 `pure`로 출력됩니다.

| 효과 | 호출이 할 수 있는 일 |
|---|---|
| `read` | 파일 시스템을 읽습니다 |
| `write` | 파일 시스템에 씁니다. `Files::copy`는 `read`와 `write`를 모두 가집니다 |
| `net` | 네트워크를 방향에 관계없이 씁니다 |
| `exec` | 프로세스를 시작, 교체, 종료합니다: `Proc::run`, 그리고 `System::exit`도 해당합니다 |
| `env` | 프로세스 환경을 읽습니다: 환경 변수, 시스템 속성, 작업 디렉터리, JVM 통계 |
| `clock` | 시계를 읽거나 시간을 기다립니다: `DateTime::now`, `Timing::sleep` |
| `rand` | 난수원에서 값을 뽑습니다 |
| `console` | 표준 입력, 표준 출력, 표준 오류를 씁니다 |
| `unknown` | 무엇이든 가능: 컴파일러에 이 호출에 대한 정보가 없습니다 |

아무도 분류하지 않은 Java 메서드는 `pure`가 아니라 `unknown`입니다. 그런 호출을 하는 `tool`은 `unknown`을 명시적으로 허용해야 합니다.

내부에서만 쓰는 효과가 하나 더 있는데, `mutate`입니다. 호출이 끝난 뒤에도 남아 있는 메모리, 즉 필드, 배열 요소, 컬렉션, `StringBuilder`에 쓴다는 뜻입니다. 프로그램 자신의 상태에 관한 것이므로 `tool`은 이것을 선언하지 않습니다(`requires { mutate }`는 E0079입니다). [계약](specification.md) 표현식에는 이 효과가 없어야 합니다.

```
$ onionc --effects Counter.on
Counter#set(int): mutate
Counter#get(): pure
Counter#<init>(int): pure
```

생성자가 자신의 `this`를 채우는 것은 변경이 아닙니다. 아직 아무도 그 객체를 가지고 있지 않기 때문입니다. 그래서 `new Counter(1)`은 `pure`입니다.

<!-- en: 69fa931ead -->
## 정보의 출처

컴파일러에는 `onion/effect-table.txt`라는 표가 들어 있습니다. 한 줄이 메서드 하나를 분류하며, `*`를 쓰면 클래스 전체를 분류합니다. 메서드 하나에 대한 줄이 클래스에 대한 줄보다 우선합니다.

```
onion.DateTime#*=pure
onion.DateTime#now=clock
onion.Files#copy=read,write
onion.Cli#parse=console,exec
```

이 표가 다루는 것은 다음과 같습니다.

- **표준 라이브러리 전체.** 효과가 있는 클래스는 `Files`, `FileWatcher`, `FileResource`, `Proc`, `Http`, `HttpResource`, `Config`, `IO`, `Terminal`, `Cli`, `DateTime`, `Timing`, `Rand`, `OnionMath`, `Archive`, `Db`, `Migration`, `Migrations`, `Schema`, `Seeds`, `Net`, `Server`, `WebApi`, `Sessions`, `RateLimit`, `Hash`, `Crypt`, `Retry`, `Cache`, `Future`, `Concurrent`, `Log`, `ToolCli`입니다. 내장 확장 메서드 중에서는 `Map`의 `getOrPut`(`onion.prelude.Extension$Map_K_V`)이 `mutate`입니다.
- **자주 쓰는 JDK의 값과 컬렉션**, 그리고 `java.time`. `java.time`의 `now` 메서드는 `clock`입니다.
- **JDK의 파일 접근**: `java.io`의 파일 스트림과 `File`, 그리고 `java.nio.file.Files`. `BufferedReader` 같은 래퍼는 소켓이나 `System.in`을 감쌀 수 있으므로 `unknown`으로 남습니다.
- **효과가 있다고 잘 알려진 JDK 호출**: `System::getenv`, `System::exit`, `Runtime::exec`, `Thread::sleep`, 그리고 `System::out`의 타입인 `PrintStream`.

`List`, `Map`, `Set`, `StringBuilder`, `Iterator`, `Matcher`, `StringJoiner`처럼 바뀔 수 있는 상태를 가진 클래스는 기본값이 `mutate`입니다. 객체를 바꾸지 않는다고 알려진 메서드와 생성자만 `pure`로 올라 있습니다. 그래서 나중의 JDK에 추가된 메서드가 실수로 `pure`가 되는 일은 없습니다.

이 표가 구별하는 것은 타입이지 객체가 아닙니다. `PrintStream`은 파일에 쓸 때도 `console`로 칩니다. 이 차이가 중요하다면 `Files`와 `IO`를 쓰세요.

<!-- en: da175cbc5d -->
## 라이브러리는 자신의 호출을 분류할 수 있습니다

라이브러리의 jar는 같은 형식의 표를 다음 위치에 담을 수 있습니다.

```text
META-INF/onion/effect-table.txt
```

컴파일러는 컴파일 클래스패스에 있는 모든 jar에서 이 표를 읽습니다. `-classpath`, 스크립트의 `//> using dep` 줄, 프로젝트의 `[dependencies]`가 대상입니다. 그러면 그 라이브러리를 호출하는 `tool`은 `unknown` 대신 `requires { net, env }`처럼 실제 효과를 선언합니다.

효과에는 `effect:operand` 형태로 고정된 피연산자를 적을 수 있습니다.

```text
# Class#method=effect[:operand][,effect[:operand]...]   or   Class#method=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#claude=pure
```

- 피연산자는 첫 번째 `:`부터 다음 `,`까지의 전부이며, 앞뒤 공백은 뺍니다.
- 비워 둘 수 없고, `pure`와 `unknown`에는 붙일 수 없습니다.
- 그 메서드를 호출할 때마다 `--plan`이 이를 보여 주고, `--contract`가 `staticOperands`에 올립니다. 호출 자체에서 읽어 낸 피연산자에 더해집니다([소스에 적혀 있는 피연산자](../guide/tools.md#operands-the-source-spells-out) 참고).

라이브러리의 표에는 다음 규칙이 적용됩니다.

- **자신의 클래스만.** 클래스 파일이 같은 jar에 있을 때만 그 줄이 유효합니다. 다른 줄은 무시되고, jar마다 한 번 경고 **W0018**이 나옵니다.
- **`onion.*`과 `java.*`에서는 내장 표가 우선합니다.** 그래도 `onion.llm.Llm`처럼 내장 표가 다루지 않는 `onion.*` 클래스는 라이브러리가 분류할 수 있습니다.
- **클래스패스에서 먼저 나오는 jar가 클래스를 차지합니다.** 두 jar가 같은 클래스를 분류하면 첫 번째 jar의 줄만 유효합니다.
- **형식이 잘못된 표는 통째로 무시됩니다.** 경고 **W0017**이 jar와 줄을 알려 줍니다. 그 jar에 대한 호출은 다시 `unknown`이 되므로, 그것을 쓰는 `tool`은 E0077로 실패합니다.

컴파일러는 프로그램이 `tool`을 선언했거나 `--effects`를 붙였을 때만 이 표들을 읽습니다. 클래스패스의 디렉터리는 보지 않습니다. `--Wno W0017,W0018`로 두 경고를 모두 끌 수 있습니다.

<!-- en: 3b1b297eb1 -->
## 메서드의 집합을 계산하는 방법

컴파일러는 본문의 모든 호출을 보고 그 효과를 합칩니다.

- 라이브러리 호출은 표에 있는 효과를 가집니다.
- 자기 프로그램의 메서드나 생성자를 호출하면, 그 대상에 대해 계산된 효과를 가집니다. 호출이 몇 단계를 거치든, 재귀가 있든 같습니다.
- 둘 다로 설명되지 않는 호출은 `unknown`입니다.

뜻밖일 수 있는 경우가 두 가지 있습니다.

- **람다**의 효과는 람다를 호출하는 메서드가 아니라 만드는 메서드에 포함됩니다.
- **기본 인수**의 효과는 그 인수를 생략한 호출자마다 포함됩니다. `def f(n: Long = System::currentTimeMillis())`라면 `f`는 `pure`이고, `f()`를 호출하는 쪽이 `clock`을 가집니다.

결과는 메서드가 *할 수 있는* 일을 말하며, 한 번의 실행에서 실제로 할 일을 말하지 않습니다. 실행되지 않는 분기도 포함됩니다. 답하려는 질문은 "이것을 실행할 때 나는 무엇을 허용하는가?"입니다. 그래서 효과가 하나 더 있는 것은 해롭지 않지만, 빠진 것은 해롭습니다.

<!-- en: 5e3e6e11ef -->
## 보장하지 않는 것

- **샌드박스가 아닙니다.** 프로그램의 실행을 막는 것은 없습니다. 효과는 실행해도 되는지를 여러분이나 `tool`이 판단할 수 있게 해 줄 뿐입니다.
- **리플렉션, 클래스 로더, 네이티브 코드는 추적하지 않습니다.** 거기에 이르는 호출은 `unknown`입니다.
- **표가 설명하는 것은 배포된 표준 라이브러리입니다.** `onion.Files`라는 이름의 클래스를 직접 제공해도 표의 내용이 그대로 쓰입니다.
- **피연산자는 완전하지 않습니다.** `--plan`은 소스에서 읽을 수 있는 피연산자도 보여 줍니다. 리터럴 URL의 호스트, `Proc` 명령, `System::getenv`에 준 이름, 리터럴 경로가 그렇습니다. 리터럴이 아닌 피연산자는 `(operand not statically known)`으로 출력되며 결코 추측하지 않습니다.
