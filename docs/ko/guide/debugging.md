<!-- en: 6e6b808c1d -->
# 디버깅

먼저 오류 보고서를 읽으세요. 그다음에 출력해 보고, 디버거로 프로그램을 멈추는 것은 마지막입니다.

<!-- en: cd37de43b2 -->
## 보고서 읽기

스크립트는 실패한 줄을 알려 주고 보여 줍니다. `onion run`도 마찬가지이며, 거기까지 이어진 호출도 함께 보여 줍니다.

```console
$ onion cart.on
cart.on:6: error: IllegalArgumentException: negative count: ink
  6 |     if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
  (run with --stacktrace for the full JVM trace)
```

| 실행한 명령 | 전체 스택 트레이스를 보려면 |
|---|---|
| `onion script.on` | `onion --stacktrace script.on` |
| `onion run` | `onion run --verbose` |
| `onion test` | 실패한 줄은 보고서에 있습니다. `--verbose`는 테스트가 출력한 내용도 보여 줍니다 |
| `java -jar app.jar` | 항상 출력됩니다 |

스택 트레이스에서는 자신의 파일을 찾으세요.

```text
	at cartMain.total(cart.on:6)
	at mainMain.main(main.on:3)
```

`cart.on`의 함수는 `cartMain` 클래스에 있습니다. 람다의 코드는 `cartMain$Closure1`처럼 별도의 클래스를 가집니다.

<!-- en: 55d5e50cdc -->
## 출력과 로그

- **`println(x)`** 가 가장 빠릅니다. 레코드, 리스트, 맵은 내용을 보여 줍니다.
- **`Log::debug("cache", ["size": n])`** 는 프로그램에 남겨 두어도 됩니다. `ONION_LOG=debug`일 때만 출력합니다.

<!-- en: 1b3274d04f -->
## 타입 물어보기

컴파일러와 타입에 대한 생각이 다르면 컴파일러에 물어보세요. REPL의 `:type`은 코드를 실행하지 않습니다.

```text
$ onion repl
onion> val x = [1, 2]
onion> :type x.map { y -> y * 2.0 }
x.map { y -> y * 2.0 }: List[Double]
```

[언어 서버](../tools/language-server.md)를 쓰는 편집기에서는 이름을 가리키면 타입이 보입니다.

<!-- en: 3df8af2856 -->
## 한 단계씩 실행하지 않고 변수 보기

`onion debug`는 프로그램을 한 번 실행하고 보고서를 씁니다. 디버거 앞에 앉아 있을 필요가 없으므로 AI 에이전트, 로그, 급한 상황에 알맞습니다. 예외에는 모든 호출의 변수가 함께 나옵니다.

```console
$ onion debug cart.on
[1] exception java.lang.IllegalArgumentException: negative count: ink  (not caught)
  at cart.on:6 in cartMain.total
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    sum: Int = 240
    i: Item = Item(name=ink, price=80, count=-1)
  at cart.on:11 in cartMain.start
    11 | println(total([new Item("pen", 120, 2), new Item("ink", 80, -1)]))
    args: String[] = []
exit code: 1
```

값이 어떻게 만들어졌는지 보려면 함수를 따라가세요. 줄마다 무엇이 바뀌었는지 나옵니다.

```console
$ onion debug --trace total cart.on
[1] trace of cartMain.total, called from cart.on:11
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    4 | var sum = 0    # sum = 0
    5 | foreach i in items {    # i = Item(name=pen, price=120, count=2)
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    7 | sum += i.price() * i.count()    # sum: 0 -> 240
    5 | foreach i in items {    # i = Item(name=ink, price=80, count=-1)
```

| 원하는 것 | 옵션 |
|---|---|
| 특정 줄이나 함수에서의 변수 | `--at 7`, `--at cart.on:7`, `--at total`, `--at Cart.total` |
| 관심 있는 순간만 | `--at "7 if sum > 100"` |
| 모든 변수 대신 몇 가지 식 | `--at 7 --show "i.name()" --show "sum / 2"` |
| 함수의 모든 줄 | `--trace total` |
| 프로그램이 잡는 예외도 포함 | `--caught` |
| 같은 위치를 처음 5번보다 더 많이 | `--hits 50` |
| 60초보다 빨리 결과 얻기 | `--timeout 5` |

- **쓸 수 있는 대상**은 스크립트, 프로젝트(`onion debug run -- <arguments>`), 프로젝트의 테스트(`onion debug test <name>`)입니다. 옵션은 이 단어들보다 앞에 씁니다.
- **끝나지 않는 프로그램**은 제한 시간이 되면 중지됩니다. 보고서는 각 스레드가 어디에 있는지와 그 변수를 알려 주고, 교착 상태라면 누가 잠금을 쥐고 있는지도 알려 줍니다.
- **프로그램의 출력**은 멈춘 지점들 사이의 제자리에 `out|` 또는 `err|` 뒤에 나옵니다. 출력이 길면 처음과 마지막 줄들만 남깁니다.
- **값을 표시할 때**는 그 값의 `toString()`이 실행됩니다. `--show`나 `if`에서도 프로그램의 메서드를 호출할 수 있습니다.
- **종료 코드**는 프로그램을 실행할 수 있었다면 `0`입니다. 프로그램 자체의 종료 코드는 마지막 줄에 있습니다.

<!-- en: 10c394a06e -->
## 특정 줄에서 멈추기

[Onion 확장](../tools/language-server.md#vscode-integration)을 설치한 VS Code에서 줄 옆의 여백을 클릭하고 F5를 누르세요. 프로그램이 그곳에서 멈추고 변수를 보여 줍니다.

Neovim이나 Emacs처럼 Debug Adapter Protocol을 지원하는 다른 편집기에서도 할 수 있습니다. `onion-lsp --debug-adapter`로 [설정하세요](../tools/language-server.md#debugging).

<!-- en: e2ddc75f1f -->
### jdb 사용하기

모든 JVM 디버거는 Onion 프로그램을 멈추고 변수를 보여 줄 수 있습니다. 디버거를 기다리도록 프로그램을 시작하세요.

```bash
export ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005"
onion run                 # or: onion script.on
```

다른 터미널에서 연결하세요. `jdb`는 JDK에 들어 있습니다.

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at cartMain:7
main[1] run
Breakpoint hit: "thread=main", cartMain.total(), line=7 bci=83
main[1] locals
Method arguments:
items = instance of java.util.ArrayList(id=1237)
Local variables:
sum = 0
i = instance of Item(id=1238)
main[1] print i
 i = "Item(name=pen, price=120, count=2)"
main[1] where
  [1] cartMain.total (cart.on:7)
  [2] mainMain.main (main.on:3)
```

| 명령 | 하는 일 |
|---|---|
| `stop at cartMain:7`, `stop in Item.name` | 줄이나 메서드로 중단점을 설정합니다 |
| `locals`, `print i` | 모든 변수 또는 값 하나를 보여 줍니다 |
| `next`, `step`, `cont` | 다음 줄로 가거나, 호출 안으로 들어가거나, 계속 실행합니다 |
| `catch java.lang.IllegalArgumentException` | 예외가 던져지는 곳에서 멈춥니다 |

- jar라면 같은 옵션을 Java에 넘기세요: `java -agentlib:jdwp=... -jar app.jar`.
- 끝나면 `unset ONION_JAVA_OPTS`를 실행하세요. 그러지 않으면 모든 `onion` 명령이 디버거를 기다립니다.
- **주소는 `127.0.0.1`로 유지하세요.** 이 포트에 접근할 수 있는 사람은 누구나 당신의 권한으로 코드를 실행할 수 있습니다.

<!-- en: 6fdef30d5e -->
## 멈춰 있거나 느린 프로그램

JDK의 도구는 실행 중인 Onion 프로그램에도 쓸 수 있습니다.

```bash
jps -l                                   # the process id
jcmd <pid> Thread.print                  # what every thread is doing now
jcmd <pid> GC.class_histogram            # which objects fill the memory
```

`Thread.print`는 스택 트레이스처럼 함수와 줄을 알려 줍니다. 몇 초 간격으로 두 번 실행하세요. 두 번 모두 나오는 줄이 프로그램이 기다리는 곳입니다.

시간이 어디에 쓰이는지 보려면 Flight Recorder로 기록하고 [JDK Mission Control](https://jdk.java.net/jmc/)에서 파일을 여세요.

```bash
ONION_JAVA_OPTS="-XX:StartFlightRecording=filename=run.jfr" onion report.on
jfr summary run.jfr
```

한 부분의 시간만 재려면 `Timing::measure("load") { load() }`를 쓰세요.

<!-- en: 488a45c01d -->
## 운영 환경에서만 생기는 문제

- 검색할 수 있도록 필드와 함께 로그를 남기세요: `Log::error("could not save", ["id": id], e)`.
- `server.accessLog()`는 모든 요청에 `id`를 붙입니다. 예외의 로그 줄에도 같은 id가 있습니다.
- [운영 환경](production.md)에서 로그, 메트릭, 상태 확인을 다룹니다.

<!-- en: e5c4aa8ce5 -->
## 컴파일러가 틀렸을 때

컴파일러가 비정상 종료하거나 프로그램이 소스와 다르게 동작하면 Onion의 버그입니다. 프로그램을 최대한 짧게 줄여서 [알려 주세요](https://github.com/onion-lang/onion/issues/new?template=friction.md).

<!-- en: 9904d3f4ca -->
## 다음 단계

- [스크립트 실행기](../tools/script-runner.md) - `onion`의 모든 옵션
- [오류 코드](../reference/error-codes.md) - 컴파일 오류의 의미
