<!-- en: 8520e57242 -->
# LLM 배터리(`onion-llm`)

`onion-llm`은 Onion의 첫 번째 *배터리*입니다. 배터리는 `onion.jar` 안에 들어 있지 않고, 별도의 Maven 아티팩트로 나란히 배포되는 선택적 라이브러리입니다. Anthropic Messages API로 Claude를 호출하고, JSON 파일을 읽을 때 쓰는 것과 같은 `Shape`로 답을 타입이 있는 레코드로 읽어 옵니다.

```onion
//> using dep "org.onion-lang:onion-llm:<version>"
import { onion.llm.Llm; onion.llm.LlmError }

record Action(owner: String, task: String) { shape doc = json }
record Summary(title: String, actions: List[Action], risk: Int?) { shape doc = json }

val claude = Llm::claude().effort("low").system("You summarize meetings.")
val r: Result[Summary, LlmError] = claude.ask(Summary::doc(), "Summarize: " + notes)
r match {
  case ok: Result.Ok => println(ok.value().title())
  case err: Result.Err =>
    err.error() match {
      case e: LlmError.Refusal => println("declined: " + e.category())
      case e: LlmError.Invalid => foreach d: Defect in e.defects() { println(d.describe()) }
      case e: LlmError.Truncated => println("output cut at max_tokens")
      case e: LlmError.Api => println("api " + e.status() + ": " + e.message())
      case e: LlmError.Transport => println("network: " + e.message())
    }
}

val t: Result[String, LlmError] = claude.text("Say hi in Japanese")
```

답의 모양은 레코드 하나로만 기술합니다. `Summary::doc().jsonSchema()`가 구조화된 출력 형식으로 전송되므로 모델은 그 모양을 따라야 합니다. 응답은 `Summary::doc().parse(...)`로 읽으므로, 그래도 맞지 않는 부분은 예외가 아니라 `actions[1].owner` 같은 경로가 붙은 결함으로 돌아옵니다.

<!-- en: 7f2ba5e6dd -->
## 설치

릴리스는 Maven Central에 `org.onion-lang:onion-llm`으로, Onion과 같은 버전으로 배포됩니다. 스크립트에는 `//> using dep` 줄만 있으면 됩니다([스크립트 실행기](../tools/script-runner.md) 참고).

```onion
//> using dep "org.onion-lang:onion-llm:<version>"
```

프로젝트에서는 `onion.toml`에 적습니다.

```toml
[dependencies]
"org.onion-lang:onion-llm" = "<version>"
```

| | |
|---|---|
| 좌표 | `org.onion-lang:onion-llm:<version>` |
| 패키지 | `onion.llm` (`Llm`, `Claude`, `LlmError`) |
| 의존 대상 | `com.anthropic:anthropic-java` 2.68.0(공식 Java SDK) |
| Onion 런타임 | `org.onion-lang:onion`, `provided`: 스크립트는 이미 `onion.jar`와 함께 실행되므로 배터리가 사본을 하나 더 가져오지 않습니다 |

Onion 런타임은 일부러 `provided`로 두었습니다. `//> using dep`과 `[dependencies]`는 전이 의존성을 모두 클래스패스에 올립니다. 그래서 일반 의존성이라면 스크립트를 실행하는 컴파일러 옆에 두 번째 컴파일러(와 그 ASM, JLine, LSP4J)가, 어쩌면 다른 버전으로 올라오게 됩니다. 배터리를 직접 쓰는 Java나 Kotlin 프로그램은 같은 버전의 `org.onion-lang:onion`을 스스로 선언합니다.

<!-- en: 7ed3376294 -->
### 릴리스되지 않은 빌드

아직 릴리스되지 않은 배터리를 써 보려면 Onion 체크아웃에서 Maven 저장소를 빌드하세요.

```bash
./build.on maven --version 0.135.0-local
```

이때 배터리의 테스트도 실행됩니다. 저장소는 체크아웃의 `target/standalone/maven`이며, 지정한 버전만 들어 있습니다.

그런 다음 의존성 옆에 그 저장소를 절대 `file:` URL로 적습니다. 스크립트에서는 `//> using repository`를, `onion.toml`에서는 `[[repositories]]`를 씁니다.

```onion
//> using dep "org.onion-lang:onion-llm:0.135.0-local"
//> using repository "file:///home/you/onion/target/standalone/maven"
```

```toml
[dependencies]
"org.onion-lang:onion-llm" = "0.135.0-local"

[[repositories]]
url = "file:///home/you/onion/target/standalone/maven"
```

Windows에서는 URL이 `file:///C:/Users/you/onion/target/standalone/maven`과 같은 모양입니다.

`onion.jar` 자체는 바뀌지 않습니다. 배터리와 SDK는 그것을 요청한 스크립트와 프로젝트의 클래스패스에만 올라갑니다.

<!-- en: 3ce6432584 -->
## API

`Llm::claude()`는 클라이언트를 기술하는 불변 값인 `Claude`를 돌려줍니다. 빌더의 각 단계는 새 `Claude`를 돌려주고 원래 값은 그대로 두므로, 기본 클라이언트를 공유하면서 필요에 맞게 바꿔 쓸 수 있습니다. 만드는 일에는 효과가 없으며, `ask`와 `text`만 API를 호출합니다.

| 메서드 | 의미 |
|---|---|
| `Llm::claude()` | 아래의 기본값 |
| `Llm::claude(model)` | 모델만 바꾼 기본값 |
| `.model(id)` | 모델 ID, 예: `"claude-sonnet-5-5"` |
| `.effort(level)` | `output_config.effort`: `"low"`, `"medium"`, `"high"`, `"xhigh"`, `"max"` |
| `.maxTokens(n)` | `max_tokens`, 출력의 상한 |
| `.system(text)` | 시스템 프롬프트(`null`이면 없앱니다) |
| `.fallbacks(on)` | 서버 쪽 거절 대체, 기본으로 켜져 있음 |
| `.baseUrl(url)` | 요청을 다른 곳으로 보냅니다: 게이트웨이, 프록시, 테스트용 로컬 가짜 서버 |
| `.apiKey(key)` | 환경에서 찾는 대신 이 키를 씁니다 |
| `.ask(shape, prompt)` | `Result[T, LlmError]`: `json` shape로 읽은 답 |
| `.text(prompt)` | `Result[String, LlmError]`: 자유로운 텍스트 답 |

빌더 단계에 잘못된 값을 주면(`effort("extreme")`, `maxTokens(0)`, 상대 `baseUrl`) 그 코드가 적힌 자리에서 `IllegalArgumentException`이 발생합니다. JSON Schema가 없는 shape를 `ask`에 넘겨도 마찬가지입니다. JSON Schema는 `shape name = json` shape에만 있고(`Shape.hasJsonSchema()`), 정규식이나 config shape를 넘기는 것은 프로그래밍 오류이지 응답을 받고서야 알게 될 일이 아닙니다. `Http::request`의 빌더도 같은 규칙을 따릅니다.

<!-- en: bd992bc019 -->
### 기본값

| 설정 | 기본값 | 바꾸는 방법 |
|---|---|---|
| 모델 | `claude-opus-5-5` | `.model(...)` |
| 노력 수준(effort) | `"medium"` | `.effort(...)` |
| `max_tokens` | 16000 | `.maxTokens(...)` |
| 거절 대체 | **켜짐**: 베타 헤더 `server-side-fallback-2026-07-01`과 함께 `fallbacks: "default"` | `.fallbacks(false)` |
| 자격 증명 | `ANTHROPIC_API_KEY` 또는 `ant auth login` 프로필 | `.apiKey(...)` |
| 재시도 | SDK의 방식: 429, 5xx, 연결 실패에 대해 간격을 늘려 가며 2번 재시도 | — |

거절 대체는 기본으로 켜져 있습니다. 안전 분류기가 요청을 거절하면, API는 거절을 돌려주는 대신 그 거절 범주에 대해 Anthropic이 권장하는 대체 모델로 서버에서 요청을 다시 실행합니다. 이어진 모델이 모두 거절했을 때만 `LlmError.Refusal`을 보게 됩니다. `.fallbacks(false)`는 `fallbacks` 필드도 베타 헤더도 보내지 않으므로, 거절된 요청은 곧바로 거절로 돌아옵니다.

배터리는 `thinking` 매개변수를 보내지 않습니다. Claude Opus 5.5는 항상 사고하며, `thinking: {type: "disabled"}`와 토큰 예산에는 모두 400으로 답합니다. 조절은 effort로 합니다. effort가 낮을수록 사고가 줄어듭니다. 요청은 스트리밍을 쓰지 않습니다.

자격 증명은 SDK의 `fromEnv()`와 같은 방식으로 찾습니다. `ANTHROPIC_API_KEY`(또는 `ANTHROPIC_AUTH_TOKEN`)를 먼저 보고, 없으면 `ant auth login` 프로필을 씁니다. `ANTHROPIC_BASE_URL`도 적용되며, `.baseUrl(...)`이 이보다 우선합니다. 자격 증명이 전혀 없어도 요청은 인증 없이 전송되고, `LlmError.Api` 401 `authentication_error`로 돌아옵니다.

<!-- en: f4a5c69ac9 -->
### 응답을 읽는 방법

호출할 때마다 정해진 순서로 응답을 확인합니다.

1. `stop_reason: "refusal"`은 `LlmError.Refusal`이 되며, API가 준 경우 `stop_details`의 범주와 설명도 담깁니다. 거절은 HTTP 200이므로 내용을 읽기 전에 확인합니다.
2. `stop_reason: "max_tokens"`(또는 `"model_context_window_exceeded"`)는 `LlmError.Truncated`가 되며, 그때까지의 텍스트를 간직합니다.
3. 그 밖의 경우 답은 응답에 있는 텍스트 블록의 텍스트이며, 사고 블록은 건너뜁니다. `text`는 이를 그대로 돌려줍니다. `ask`는 `shape.parse`로 읽고, `Outcome.Bad`는 모든 결함과 원문을 담은 `LlmError.Invalid`가 됩니다.

<!-- en: 411b743897 -->
## 오류

`LlmError`는 레코드 다섯 개가 중첩된 봉인 인터페이스입니다. 패턴에서는 중첩 타입을 점으로 적고, 봉인 타입에 대한 `match`는 빠진 경우가 없는지 검사합니다. 그래서 이 페이지 첫머리의 `match`에는 `case _`가 필요 없고, 경우를 하나 빠뜨리면 컴파일 오류(E0042)입니다.

| 경우 | 구성 요소 | 언제 |
|---|---|---|
| `LlmError.Transport` | `message()`, `cause()` | HTTP 응답 없음: 연결이 실패했거나 끊겼거나, 응답을 읽을 수 없었거나, 설정된 자격 증명 출처를 해석할 수 없었습니다 |
| `LlmError.Api` | `status()`, `errorType()`, `message()`, `retryable()` | API가 오류 상태로 답했습니다. `errorType()`은 API의 오류 종류입니다(`"invalid_request_error"`, `"rate_limit_error"`, `"overloaded_error"` 등). `retryable()`은 429와 5xx에서 true이며, SDK가 이미 재시도한 뒤입니다 |
| `LlmError.Refusal` | `category()`, `explanation()` | `stop_reason: "refusal"`. 두 구성 요소 모두 null일 수 있습니다 |
| `LlmError.Truncated` | `stopReason()`, `partialText()` | 출력이 `max_tokens`에 이르렀습니다: `.maxTokens(...)`를 늘리세요 |
| `LlmError.Invalid` | `defects()`, `rawText()` | 답을 shape로 읽을 수 없습니다 |

모든 경우에는 한 줄로 설명해 주는 `describe()`도 있습니다.

API 오류의 종류는 `type()`이 아니라 `errorType()`입니다. `type`은 Onion의 예약어이므로 `e.type()`은 구문 분석이 되지 않습니다.

오류는 값입니다. `ask`와 `text`는 오류를 `Err`에 담아 돌려주고 던지지 않습니다. 예외가 되는 것은 위에서 말한 프로그래밍 오류(`IllegalArgumentException`)와 스레드가 중단된 경우뿐입니다.

<!-- en: 90ba1f8fa3 -->
## 효과와 `--plan`

배터리의 jar에는 `META-INF/onion/effect-table.txt`에 효과 표가 들어 있습니다.

```
onion.llm.Llm#*=pure
onion.llm.Claude#*=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Claude#text=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.LlmError#*=pure
```

클라이언트를 만드는 것은 `pure`입니다. `ask`와 `text`는 `net`(`api.anthropic.com`에 접속)과 `env`(`ANTHROPIC_API_KEY`를 읽음)입니다. 오류 값은 `pure`입니다.

컴파일러는 클래스패스에 있는 jar에서 이 표를 읽습니다([효과 레퍼런스](../reference/effects.md) 참고). 그래서 Claude를 호출하는 `tool`은 실제 효과를 선언하며, `net`이나 `env`를 빠뜨리면 오류(E0077)입니다.

```onion
tool summarize(notes: String, out: String): Int
  requires { read(notes), write(out), net, env, console } {
  Llm::claude().ask(Summary::doc(), Files::readText(notes)) match {
    case Result.Ok(s) => Files::writeText(out, s.title()); return 0
    case Result.Err(e) => println(e.describe()); return 1
  }
}
```

`--plan`은 API를 호출하지 않고 이 tool이 무엇을 건드릴지 보여 줍니다.

```
$ onion summarize.on --plan notes.txt summary.txt
plan: `summarize` would
  read    derived from notes = notes.txt
  write   derived from out = summary.txt
  net     api.anthropic.com
  env     ANTHROPIC_API_KEY
  console
```

<!-- en: 43b81c73e9 -->
## API 키 없이 테스트하기

클라이언트가 Messages API처럼 답하는 로컬 서버를 가리키게 하세요. `baseUrl`과 `apiKey`는 이를 위한 것입니다. 네트워크에 절대 접속하면 안 되는 테스트는 `onion.Server`를 띄워 준비한 응답을 보내고, 끝나면 멈출 수 있습니다.

```onion
import { onion.llm.Llm; onion.llm.Claude; onion.llm.LlmError }

def summarizeAgainst(fixture: String): Result[Summary, LlmError] {
  val body = Files::readText("tests/fixtures/" + fixture)
  val server = Server::start("127.0.0.1", 0).handleAll { req ->
    Server::status(200, body).withHeader("Content-Type", "application/json")
  }
  try {
    val claude: Claude = Llm::claude().baseUrl("http://127.0.0.1:" + server.port()).apiKey("test-key")
    return claude.ask(Summary::doc(), "notes")
  } finally {
    server.stop()
  }
}
```

준비한 응답은 Messages API의 모양을 따릅니다. `content`에는 사고 블록 다음에 텍스트 블록이 오고, `stop_reason`이 있습니다. 거절이라면 `content`는 비어 있고, `stop_reason`은 `"refusal"`이며, `stop_details`에 `category`와 `explanation`이 들어갑니다.

<!-- en: 9bbc546767 -->
## 배터리 빌드하기

배터리는 `batteries/llm`에 있으며 `onion.jar`에는 절대 들어가지 않습니다. 작업 하나로 빌드하고 테스트합니다.

```bash
./build.on test-llm   # writes target/standalone/onion-llm.jar
```

테스트는 네트워크에 접속하지 않습니다. 준비한 Messages API JSON을 돌려주고 요청을 하나하나 기록하는 로컬 `com.sun.net.httpserver.HttpServer`로 클라이언트를 향하게 합니다. 그래서 보낸 내용, 즉 모델, `output_config.effort`, `output_config.format`에 담긴 shape의 JSON Schema, `fallbacks: "default"`, 베타 헤더를 확인할 수 있습니다.
