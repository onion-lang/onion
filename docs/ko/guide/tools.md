<!-- en: 46413d8519 -->
# tool과 권한

`tool`은 경계가 있는 함수입니다. 프로그램 바깥 세계에 무엇을 할 수 있는지 미리 밝히고, 컴파일러가 그것을 지키게 합니다.

```onion
tool ingest(src: String, dst: String): Int
  requires { read(src), write(dst) }
{
  val data = Files::readText(src)
  Files::writeText(dst, data)
  return 0
}
```

`requires` 절은 *권한*, 곧 본문이 일으킬 수 있는 효과를 나열합니다. 각 권한은 그 효과가 거치는 매개변수에 묶을 수 있습니다. 본문이나 본문이 직접 또는 간접으로 호출하는 코드가 절에 선언하지 않은 효과를 일으키면 프로그램은 컴파일되지 않습니다.

<!-- en: 4fc16c5691 -->
## 약속: 추론은 어디서나, 선언은 경계에서만

일반 함수에는 효과 표기가 전혀 필요 없습니다. 컴파일러가 본문을 살펴보고 호출을 따라 합쳐서 각 함수가 무엇을 할 수 있는지 추론합니다(어휘와 분석 방법은 [효과 레퍼런스](../reference/effects.md)에 있습니다). 효과를 선언하는 곳은 오직 `tool`의 경계 한 곳이며, 컴파일러는 그 선언을 추론한 결과와 비교합니다.

```onion
def helper(msg: String): void {
  IO::println(msg)          // inferred: console — no annotation needed
}

tool speak(msg: String): Int
  requires { console }      // declared once, at the boundary
{
  helper(msg)               // covered: helper's inferred console is inside the clause
  return 0
}
```

효과 다형성도, 일반 시그니처의 효과 변수도, 핸들러도 없습니다. 이런 절제는 의도한 것입니다. 목표는 언어 전체에 걸친 효과 시스템이 아니라 프로그램 가장자리에서 검사할 수 있는 약속입니다.

<!-- en: 26be005acf -->
## 위반하면 이렇게 보입니다

`read`만 선언하고 쓰기를 하는 tool은 컴파일되지 않습니다. 진단은 효과, 호출된 메서드, 그리고 효과를 일으킨 바로 그 호출을 알려 줍니다.

```
ingest.on:5:10: [E0077] tool `sneaky` performs `write` here (calling
onion.Files::writeText) but does not declare it. Add `write` to its
`requires { ... }` clause.
  5 |   Files::writeText(dst, data)
    |          ~~~~~~~~~~~~~~~~~~~~
```

검사는 반대 방향으로도 정직합니다. 본문이 쓸 수 없는 권한은 장식이 아니라 오류입니다. `net`을 선언하고 네트워크에 전혀 접근하지 않는 tool은 과도한 선언이며 `E0078`이 됩니다. 어휘에 없는 권한이나 tool에 없는 매개변수를 가리키는 권한은 `E0079`입니다.

<!-- en: 661ba159e6 -->
## `unknown`은 없는 셈 치지 말고 인정해야 합니다

효과 표가 보증할 수 없는 Java 메서드의 효과는 *알 수 없습니다*. JDK와 클래스패스의 모든 jar를 다루는 표는 있을 수 없습니다. 알 수 없는 것을 금지하면 Java와 함께 쓸 수 없고, 해가 없다고 보면 보장이 거짓말이 됩니다. 그래서 `unknown`은 다른 효과와 똑같이 전파되며 경계에서 명시적으로 인정해야 합니다.

```onion
import { java.util.Random; }

tool roll(): Int
  requires { unknown }      // says out loud: this body calls code I cannot vouch for
{
  return new Random().nextInt()
}
```

이 절이 없으면 호출한 자리에서 `unknown`을 가리키는 `E0077`이 납니다. 절이 있으면 tool의 계약은 사실 그대로가 됩니다. “이것은 분석으로 한정할 수 없는 일을 합니다.”

<!-- en: e5539d9ba4 -->
## 실행 시 tool의 비용: 없음

효과는 타입 검사 중에 검사되고 거기서 지워집니다. `tool`은 같은 내용의 함수와 완전히 같은 바이트코드로 컴파일됩니다. 컴파일러의 테스트가 둘을 역어셈블하여 명령 단위로 비교해 이를 보장합니다. 경계는 실행 시 샌드박스가 아니라 컴파일 시점의 약속입니다. tool을 호출하는 데 드는 추가 비용은 없고, 실행 중에 무언가를 막지도 않습니다. 보장하는 내용은 더 좁지만 더 쓸모 있습니다. *컴파일되는 tool은 선언한 것보다 많은 일을 몰래 할 수 없습니다*.

<!-- en: 3b0f24eeab -->
## 알아 두면 좋은 두 가지

클로저의 효과는 나중에 호출하는 함수가 아니라 클로저를 *만드는* 함수의 몫이 됩니다. tool이 출력하는 람다를 만든다면 그 람다를 다른 곳에서만 호출하더라도 tool에 `console`이 필요합니다. 검사기가 언제나 볼 수 있는 곳은 만드는 자리이기 때문입니다.

그리고 `tool`과 `requires`는 소프트 키워드입니다. `tool name(`만이 선언을 시작하고 `requires {`만이 절을 시작하므로, 기존 코드에서 둘 다 평범한 식별자로 계속 쓸 수 있습니다.

<!-- en: 724fefb8fb -->
## 선언에서 명령줄까지

최상위에 tool을 선언하고 자체 `main`도 최상위 문도 없는 스크립트는 그 *자체로* 명령줄 프로그램입니다. 컴파일러가 모든 것을 선언에서 파생합니다. 여기서 `ingest`는 `count: Int = 3`과 `loud: Boolean = false`도 받으며 `console`을 선언합니다.

```bash
$ onion ingest.on --contract
[{"tool":"ingest",
  "params":[{"name":"src","type":"String","role":"positional"},
            {"name":"dst","type":"String","role":"positional"},
            {"name":"count","type":"Int","role":"flag","default":"3"},
            {"name":"loud","type":"Boolean","role":"switch","default":"false"}],
  "returns":"Int",
  "capabilities":["read(src)","write(dst)","console"]}]

$ onion ingest.on --help
usage: ingest.on <src> <dst> [--count <Int>] [--loud]
  <src>                   String
  <dst>                   String
  --count <int>           Int (default: 3)
  --loud                  Boolean (default: false)
  requires: read(src), write(dst), console
  --plan                  show what a run would do, without doing it
  --contract              print the machine-readable contract
  --help, -h              show this help
```

계약이 유일한 원본입니다. `--contract`는 에이전트가 읽도록 계약을 그대로 출력합니다. `--help`, 플래그 해석, 타입 변환, 오류 메시지는 모두 실행 시 계약에서 파생되고, tool에 대한 타입 있는 호출은 같은 선언에서 컴파일 시 파생됩니다. 필수 매개변수는 위치 인수이고, 기본값이 있는 매개변수는 `--name` 플래그가 되며(`--count 5` 또는 `--count=5`), `Boolean` 기본값은 스위치가 됩니다. camelCase 매개변수는 자기 이름뿐 아니라 kebab-case 플래그로도 쓸 수 있습니다. `maxRows`는 `--max-rows` 또는 `--maxRows`이고, `--help`에는 kebab-case가 표시됩니다. 같은 플래그를 쓰게 되는 두 매개변수(`parseURL`과 `parseUrl`)는 컴파일 오류(`E0093`)입니다. 명령줄에 없는 기본값은 원래 식 그대로 언어 안에서 평가되며, 문자열을 거쳐 변환되는 일은 없습니다.

`--help`와 플래그 처리 뒤의 해석과 타입 변환은 `onion.Cli`를 호출하는 생성된 코드입니다. 이 모듈은 더 낮은 수준의 런타임 모듈이며 직접 사용할 수도 있습니다. 표준 라이브러리 레퍼런스의 [`Cli` 모듈](../reference/stdlib.md#cli-module)을 참고하세요.

리터럴이 아닌 기본값(예를 들어 `= retries() + 1`)은 계약에 적을 값이 없으므로 항목에 `"default"` 키 대신 `"defaultComputed":true`가 들어갑니다. `--help`는 이를 `(default: computed at call time)`으로 설명하고, `--plan`은 이런 매개변수에 묶인 지정되지 않은 피연산자를 값을 지어내거나 빠뜨리지 않고 계산되는 기본값이라고 보고합니다. `--plan`이 다른 모든 곳에서 지키는 것과 같은 정직함의 규칙입니다.

단독 `--`는 옵션의 끝을 뜻합니다. 그 뒤는 어떻게 쓰였든 모두 값이므로 `--`로 시작하는 인수도 tool에 전달할 수 있습니다. 세 가지 모드 플래그(`--help`, `--contract`, `--plan`)는 함께 쓸 수 없으며, 둘을 주면 조용히 하나를 고르지 않고 오류가 됩니다. 명령줄에서 tool을 고르는 수단은 이름뿐이므로 tool 이름은 서로 달라야 합니다(`E0082`).

실패는 `System.exit`이 아니라 종료 코드로 나타납니다. 위치 인수가 없거나, 값을 선언된 타입으로 해석할 수 없거나, 옵션을 알 수 없으면 해당 인수와 필요한 타입을 알리는 메시지를 출력하고 `main`에서 `1`을 반환합니다. 스크립트가 여러 tool을 선언하면 첫 번째 인수가 하위 명령처럼 이름으로 하나를 고르고, 계약에는 tool마다 항목이 하나씩 들어갑니다.

tool의 반환 타입이 무엇을 출력할지와 종료 코드를 정합니다.

| 반환 타입 | 종료 코드 | 출력 |
|-------------|-----------|--------|
| `Int` | 반환한 값(운영체제는 하위 8비트만 남기므로 `256`은 `0`으로 종료합니다) | 없음 |
| `void` | `0` | 없음 |
| 그 밖의 타입(`String`, `Long`, `Boolean`, 레코드 등) | `0` | 그 값을 표준 출력에 한 줄로 |

그러므로 `Int`는 답이 아니라 상태입니다. 개수를 세는 tool에서 `return lines.size`라고 쓰면 아무것도 출력하지 않고 0이 아닌 값으로 종료하며, 셸이나 CI 단계는 이를 실패로 읽습니다. 답은 직접 출력하고 `0`을 반환하세요.

```onion
tool count(path: String): Int requires { read(path), console } {
  println(Files::readLines(path).size)
  return 0
}
```

모든 `tool`의 모든 매개변수는 명령줄에서 변환할 수 있는 타입이어야 합니다. `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, 열거형 또는 이들의 `List`입니다. 명령줄 문자열에서 임의의 타입을 해석하는 일반적인 방법은 없기 때문입니다. 다른 타입(예를 들어 레코드)의 매개변수를 가진 `tool`은 컴파일되지 않습니다. tool을 결코 호출하지 않는 스크립트로 조용히 컴파일하는 대신, 문제가 된 tool과 매개변수를 알려 줍니다.

열거형 매개변수는 상수의 이름을 받으며 대문자와 소문자 모두 쓸 수 있습니다.

```onion
enum Order { SIZE, NAME, AGE }

tool list(dir: String, order: Order = Order::SIZE) requires { console } {
  println(dir + " by " + order)
}
```

```bash
$ onion list.on src --order name
src by NAME
$ onion list.on src --order color
option `--order`: `color` is not a valid Order (SIZE, NAME, AGE).
```

열거형은 tool과 같은 모듈 안에 선언해야 하며(어느 파일이든 됩니다), 상수가 `case`여서는 안 됩니다. `--help`는 상수를 나열하고, 계약에는 `"choices"`로 들어갑니다.

`List`는 여러 값을 받습니다. 기본값이 없으면 남은 인수를 모두 받고, 있으면 반복할 수 있는 플래그가 됩니다.

```onion
tool lines(paths: List[String], skip: List[String] = []) requires { read(paths), console } {
  foreach p in paths {
    if p !in skip { println("#{p}: #{Files::readLines(p).size}") }
  }
}
```

```bash
$ onion lines.on a.txt b.txt c.txt --skip b.txt --skip c.txt
a.txt: 12
```

기본값이 없는 리스트는 마지막 필수 매개변수여야 합니다. 계약의 항목에는 타입과 함께 `"element":"String","repeated":true`가 들어갑니다.

`--help`의 권한 줄과 계약의 `capabilities` 필드는 문서가 아니라 위에서 설명한, 검사를 거친 선언입니다. 계약이 tool이 할 수 있다고 말하는 것은 컴파일러가 그 이상은 할 수 없음을 증명한 범위입니다.

<!-- en: b7656a8a2d -->
## `--plan`: 실행하지 않고, 실행하면 무엇을 할지 보기

검사된 권한이 주는 보람입니다. 컴파일러는 본문이 무엇을 할 수 있는지 알기 때문에, CLI는 *특정한 한 번의 호출*이 무엇을 할지, 곧 선언된 효과 집합에 실제 인수 값을 대입한 결과를 알려 주고 아무것도 실행하지 않은 채 종료할 수 있습니다.

```bash
$ onion ingest.on access.log /backup/access.log --plan
plan: `ingest` would
  read    derived from src = access.log
  write   derived from dst = /backup/access.log
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

권한은 효과를 *매개변수*에 묶습니다. 그래서 `write derived from dst = …`는 쓰기가 `dst`를 거친다는 뜻이지, 실행이 정확히 그 경로만 건드린다는 뜻은 아닙니다. 본문은 거기서 `dst + ".1"`을 만들 수도 있습니다. 인수는 실제 실행과 똑같이 해석됩니다. 잘못된 값은 실행을 실패시키듯 계획도 실패시키고, 기본값으로 둔 피연산자는 계약의 기본값을 보여 줍니다. 정직함의 규칙은 양쪽으로 엄격합니다. 주변 환경에 대한 효과(`console`, `clock`, `env`, `rand`)는 이름만 표시합니다. 분석이 매개변수와 연결할 수 없는 피연산자는 `(operand not statically known)`이라고 보고하며 결코 추측하지 않습니다. 본문에 `unknown`이 있으면 그 사실도 분명히 말합니다.

```
  unknown  — calls code the analysis cannot characterize; this plan is a lower bound
```

설명할 수 없는 것을 조용히 빠뜨리는 계획은 없느니만 못합니다. 바로 이 점 때문에 예행 실행이 장식이 아니라 *믿을 수 있는* 것이 됩니다. 시그니처에서 파생한 CLI는 흔하지만, 검사된 효과 집합에서 계획을 파생하려면 본문이 무엇을 하는지 알아야 합니다.

<!-- en: 31469c8a36 -->
### 소스에 적혀 있는 피연산자

매개변수에 묶이지 않은 권한(`net`, `exec`, `env`, `read`, `write`)도 피연산자가 소스에 리터럴로 적혀 있는 경우가 많습니다. API 호스트, tool이 실행하는 외부 명령, 읽는 환경 변수가 그렇습니다. `--plan`은 이것들을 출력합니다.

```bash
$ onion digest.on out/digest.md gh --plan
plan: `digest` would
  write   derived from out = out/digest.md
  exec    gh … list --repo onion-lang/onion --state all --search … --json number,…
  net     $SLACK_WEBHOOK_URL
  net     api.github.com
  env     SLACK_WEBHOOK_URL
  env     GITHUB_TOKEN
  clock
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

컴파일러는 tool이 도달할 수 있는 모든 호출(본문, 본문이 만드는 클로저, 그리고 직접 또는 간접으로 호출하는 프로그램 자체의 메서드)에서 다음을 읽습니다.

| 효과 | 표시되는 피연산자 | 읽는 곳 |
|--------|---------------|-----------|
| `net` | 호스트(와 포트) | `Http::get`/`post`/`put`/`delete`/`postJson`/`getResponse`/`postResponse`/`getBytes`/`download`/`request`의 URL(빌더 단계를 거쳐 `send()`까지), `http"…"` 리소스, `Net::connect` |
| `exec` | 명령. 리터럴이 아닌 인수는 `…`로 표시 | `Proc::capture`/`run`/`exec`의 명령 단어, 또는 `captureIn`/`runIn`/`execIn`에서 디렉터리 뒤의 단어 |
| `env` | 변수 이름 | `System::getenv("NAME")`, `Config::getEnv("NAME", …)` |
| `read`/`write` | 경로 | `Files` 작업과 `download`의 경로 인수, `file"…"` 리소스 |

다음 경우에 피연산자를 안다고 봅니다. 문자열 리터럴, 리터럴로 *시작하는* 연결이나 보간(`"https://api.github.com/search?q=" + q`. 이런 접두부에서는 URL의 호스트만 읽으며, 리터럴이 호스트 뒤까지 이어질 때만 읽습니다), 둘 중 하나로 한 번 대입된 지역 `val`, 또는 `$NAME`으로 표시되는 `System::getenv("NAME")`입니다(환경 변수에 둔 webhook URL은 `net $SLACK_WEBHOOK_URL`로 출력됩니다). URL의 사용자 정보(`user:password@`)는 절대 출력하지 않습니다. 피연산자마다 한 줄씩 효과 이름을 반복해 표시하며, 순서는 호출이 발견된 순서입니다. tool 자신의 본문이 먼저이고, 그다음이 호출하는 메서드입니다.

`exec` 줄은 명령 전체를 보여 줍니다. 리터럴 인수는 그대로, 정확한 리터럴이 아닌 인수(매개변수, 반복 변수, `"updated:>=" + since`)는 `…`로 표시하며, 여러 개가 이어지면 하나로 합칩니다. 그래서 `Proc::capture("gh", kind, "list", "--repo", "onion-lang/onion")`은 계획에서 `exec    gh … list --repo onion-lang/onion`이 되며, 위 `digest.on`의 줄이 이렇게 나온 것입니다. 72자보다 긴 명령은 잘려서 `…`로 끝나고, 공백이나 따옴표가 있는 인수는 작은따옴표로 감싸 표시합니다. 두 곳에서 호출한 같은 명령은 한 번만 나열합니다.

이 목록은 **하한**입니다. 그 밖의 것(매개변수, `var`, 실행 중에 계산한 값, 도우미의 매개변수로 전달한 리터럴. 인수를 호출된 쪽까지 따라가지는 않습니다)은 추측하지 않습니다. 어떤 효과의 호출 자리에 분석이 읽지 못한 피연산자가 있으면, 알려진 피연산자 뒤에 같은 효과의 `(operand not statically known)` 줄이 붙습니다. 따라서 일부만 담긴 목록이 완전한 목록처럼 보이는 일은 없습니다. 매개변수에 묶인 권한(`write(out)`)에서는 `derived from` 줄이 그대로이고, 본문의 다른 곳에 있는 같은 효과의 리터럴 피연산자는 그 아래에 나열됩니다.

같은 사실이 `--contract`에도 tool마다 추가 키 하나로 나타납니다. 알려진 것이 있을 때만 나타나며, 기존 키의 값과 위치는 모두 그대로입니다.

```json
"staticOperands":{"net":{"known":["$SLACK_WEBHOOK_URL","api.github.com"],"unresolved":false}}
```

그 효과의 호출 자리 중 하나라도 분석이 피연산자를 알아내지 못했으면 `unresolved`가 `true`입니다. `exec` 항목에는 `commands`도 있는데, 호출 자리마다의 전체 인수 목록이며 리터럴이 아닌 인수는 `null`입니다. `known`은 그대로 명령 이름의 목록입니다.

```json
"exec":{"known":["gh"],"unresolved":false,"commands":[["gh",null,"list","--repo","onion-lang/onion","--state","all","--search",null,"--json","number,title,author,url","--limit","100"]]}
```

<!-- en: 4687f1d1f8 -->
### 라이브러리는 자신의 호출을 분류할 수 있습니다

라이브러리 jar에 대한 호출은 달리 알려 주는 것이 없으면 `unknown`인데, 라이브러리 스스로 알려 줄 수 있습니다. 컴파일 클래스패스의 jar(`-classpath`, `//> using dep` 지시문, 프로젝트의 `[dependencies]`)는 `META-INF/onion/effect-table.txt`에 효과 표를 담을 수 있습니다. 형식은 내장 표와 같고, 효과마다 고정된 피연산자를 붙일 수 있습니다.

```text
onion.llm.Llm#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#text=pure
```

그 jar가 클래스패스에 있으면 `Llm::ask(...)`를 호출하는 tool은 `unknown` 없이 `requires { net, env, console }`을 선언합니다. 스크립트에 호스트도 변수도 나오지 않지만 계획은 둘의 이름을 알려 줍니다.

```bash
$ onion ask.on "What is Onion?" --plan
plan: `ask` would
  net     api.anthropic.com
  env     ANTHROPIC_API_KEY
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

고정된 피연산자는 리터럴에서 읽은 것과 함께 `--contract`의 `staticOperands`에도 들어갑니다. 라이브러리는 클래스 파일이 자신의 jar에 있는 클래스만 분류할 수 있습니다(다른 줄은 경고 W0018과 함께 무시됩니다). `onion.*`와 `java.*` 클래스는 언제나 내장 항목이 우선합니다. 두 jar가 같은 클래스를 분류하면 클래스패스에서 앞선 쪽을 사용합니다. 해석할 수 없는 표는 jar와 줄을 알리는 경고 W0017과 함께 통째로 무시됩니다. 줄의 전체 문법과 규칙은 [효과 레퍼런스](../reference/effects.md)에 있습니다.
