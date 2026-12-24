<!-- en: 0adba3b5cc -->
# AI 에이전트와 함께 쓰는 Onion

Claude Code나 Codex 같은 AI 에이전트는 Java, Scala, Kotlin을 바탕으로 Onion을 짐작하고, 자주 틀립니다. `onion mcp`를 쓰면 짐작하는 대신 물어볼 수 있습니다. 코드를 검사하고, 메서드를 찾아보고, 설치된 버전의 문서를 읽습니다.

<!-- en: 8b91556a0a -->
## 설정하기

0.170.0보다 새로운 Onion을 설치한 다음, 사용하는 에이전트의 플러그인을 설치하세요.

| 에이전트 | 할 일 |
|---|---|
| Claude Code | `claude plugin marketplace add onion-lang/onion`, 그다음 `claude plugin install onion@onion-lang` |
| Codex | `codex plugin marketplace add onion-lang/onion`, 그다음 `codex plugin add onion@onion-lang` |
| Antigravity | `git clone --depth 1 https://github.com/onion-lang/onion`, 그다음 `agy plugin install ./onion/plugins/onion` |
| 그 밖의 에이전트 | `onion`을 인수 `mcp`와 함께 시작하고 표준 입력과 표준 출력으로 통신합니다 |

플러그인에는 다음이 들어 있습니다.

| 구성 요소 | 하는 일 | 대상 |
|---|---|---|
| 스킬 | 에이전트가 Onion을 작성할 때만, 언어를 한 페이지로 가르칩니다 | 셋 모두 |
| MCP 서버 | 아래의 도구 | 셋 모두 |
| 편집할 때마다 검사 | 프로젝트에 `onion check`를 실행하고 오류를 에이전트에게 넘기면, 에이전트가 묻지 않고 고칩니다 | Claude Code, Codex |
| 언어 서버 | 정의로 이동, 참조 찾기 | Claude Code |

- **Codex는** 이 검사를 신뢰할지 **한 번 묻습니다**. `/hooks`로 내용을 볼 수 있습니다.
- 오류가 없으면 **검사는 아무 말도 하지 않으며**, `.on`이 아닌 파일에는 아무것도 시작하지 않습니다.
- **플러그인 없이** `claude mcp add onion -- onion mcp` 또는 `codex mcp add onion -- onion mcp`를 쓰면 도구만 추가됩니다.

프로젝트에서 함께 일하는 모두와 도구를 공유하려면 프로젝트 맨 위에 `.mcp.json`을 커밋하세요.

```json
{
  "mcpServers": {
    "onion": { "command": "onion", "args": ["mcp"] }
  }
}
```

`onion`이 `PATH`에 있어야 합니다. 그렇지 않으면 전체 경로를 적으세요.

<!-- en: 5e963057cd -->
## 에이전트가 얻는 것

| 도구 | 하는 일 |
|---|---|
| `check` | 코드 조각, 파일 또는 프로젝트 전체의 오류와 경고. 아무것도 실행하지 않습니다 |
| `run` | 코드 조각, 스크립트 또는 프로젝트를 실행하고 종료 코드와 출력을 돌려줍니다 |
| `test` | 프로젝트의 테스트 전부 또는 이름을 지정한 테스트를 실행합니다 |
| `debug` | 실행하면서 변수를 보여 줍니다: 예외가 났을 때, 특정 줄에서, 또는 함수의 줄마다 |
| `members` | 어떤 타입의 메서드와 시그니처. 예를 들어 `List[Int]`의 메서드 |
| `docs` | 이 문서를 검색해 답이 되는 부분을 돌려줍니다. 페이지 전체나 그 안의 한 절도 가능합니다 |
| `explain` | 오류 코드의 의미 |

- **상대 경로**는 서버를 시작한 디렉터리를 기준으로 합니다.
- **`run`, `test`, `debug`는 여러분의 권한으로 코드를 실행합니다.** 에이전트는 보통 호출하기 전에 묻습니다. `onion mcp --read-only`는 이 도구들을 제외합니다.
- **스스로 멈춥니다:** 60초 뒤, 또는 에이전트가 지정한 제한 시간(최대 10분)이 지나면 멈춥니다. 출력은 스트림마다 30,000바이트에서 잘립니다.
- **`check`는** 프로젝트나 `//> using dep` 줄에 적힌 라이브러리를 **내려받을 수 있습니다**.

<!-- en: 6e2185b66c -->
## 프로젝트용 지침

에이전트는 `AGENTS.md`나 `CLAUDE.md` 같은 파일을 먼저 읽습니다. 몇 줄이면 충분합니다.

```markdown
This project is written in Onion. Before writing it, load the onion skill, or read
the page tools/ai-agents, section "The language on one page", with the `docs` tool of the onion MCP server.
After each edit run `onion check`. Before you finish run `onion test`.
When a result is wrong, look at the variables with `onion debug` instead of adding println.
```

<!-- en: 4c4c33ec92 -->
## 프로그램 안을 들여다보기

에이전트는 디버거를 클릭하며 다룰 수 없습니다. 대신 `debug`는 한 번의 호출로 답합니다. 프로그램을 실행하고, 지정한 곳에서 변수를 기록한 뒤 계속 진행합니다.

| 질문 | 인수 |
|---|---|
| 왜 예외가 나는가? | `{"path": "cart.on"}` |
| 여기서 값은 무엇인가? | `{"path": "cart.on", "at": ["7 if sum > 100"]}` |
| 어느 줄이 결과를 틀리게 하는가? | `{"path": "cart.on", "trace": ["total"]}` |
| 이 테스트는 왜 실패하는가? | `{"tests": ["empty cart"], "at": ["cart.on:7"]}` |
| 어디서 멈춰 있는가? | `{"path": "cart.on", "timeoutSeconds": 5}` |

명령줄에도 같은 기능이 있습니다: [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).

<!-- en: a5489367f7 -->
## 한 페이지로 보는 언어

이 프로그램은 그대로 실행됩니다. Java, Scala, Kotlin과 가장 많이 다른 부분을 보여 줍니다.

```onion
import {
  java.time.LocalDate
  java.util.concurrent.ConcurrentHashMap as Table
}

// Values. Types are inferred; `var` can change.
val name: String = "Onion"
var count = 0
val big = 42L
val maybe: String? = System::getenv("HOME")       // `?`: may be null
val home = maybe ?: "/tmp"                        // a default instead of null
val length = maybe?.length()                      // null when maybe is null
println("#{name} has #{count + 1} user in #{home}, #{length}")

// Control flow: no parentheses around the condition. `if` and `match` are also expressions.
val size = if big > 10L { "large" } else if big > 5L { "medium" } else { "small" }
foreach i in 1..3 { count += i }
for var i: Int = 0; i < 3; i++ { if i == 1 { continue } }
while count > 0 { count -= 1 }

// Collections. A List and a Map read and write with [].
val xs = [3, 1, 2]
val ages = ["ann": 31, "bob": 25]
val none: Map[String, Int] = [:]
println(xs[0] + xs.size)
println(xs.map { x -> x * 2 }.filter { x -> x > 2 }.sorted())
foreach (person, age) in ages { println(person + " " + age) }
val table = new Table[String, Int]()

// Functions. The last expression is returned only from an expression body and a lambda.
def add(a: Int, b: Int = 1): Int = a + b
def sign(n: Int): String {
  if n < 0 { return "-" }
  return "+"
}
val twice: Int -> Int = x -> x * 2
println(add(b = 5, a = twice(2)) + sign(-1))

// Types. A member section starts with `public:` or `private:`; before it, members are private.
interface Greeter { def greet(who: String): String }
class Polite(val prefix: String) conforms Greeter {
  var used: Int = 0
public:
  def greet(who: String): String {
    used += 1
    return prefix + ", " + who
  }
  static def standard(): Polite = new Polite("Hello")
}
println(Polite::standard().greet("Ann"))

// Records have accessor methods. An enum with `case`s is a closed set of records.
record Point(x: Int, y: Int)
println(new Point(1, 2).copy(y = 9).y())
enum Shape {
  case Circle(radius: Double)
  case Square(side: Double)
}
def area(s: Shape): Double = s match {
  case Circle(r) => 3.14 * r * r
  case q: Square => q.side() * q.side()
}
def word(n: Int): String = n match {
  case 1 | 2 => "few"
  case _ => "many"
}
def kind(v: Object?): String = v match {
  case s: String if s.isEmpty() => "empty"
  case s: String => s
  case _ => "other"
}
println(area(new Circle(1.0)) + kind("text") + word(2))

// Errors.
try {
  println(Integer::parseInt("x"))
} catch e: NumberFormatException {
  println("not a number: " + e.getMessage())
} finally { println(LocalDate::of(2026, 1, 2)) }

// JSON, read into a typed value.
record User(name: String, tags: List[String]) { shape doc = json }
User::doc().parse("{\"name\": \"ann\", \"tags\": [\"a\"]}") match {
  case ok: Outcome.Ok => println(ok.value().name())
  case bad: Outcome.Bad => println(bad.defects())
}

// Files. The other modules are listed in reference/stdlib.
if Files::exists("data.csv") { println(file"data.csv".csvRows()) }
```

<!-- en: 24b4f64f7a -->
### 흔한 실수

| 잘못된 코드 | Onion |
|---|---|
| `if (x > 0) { }`, `switch`, `x ? a : b` | `if x > 0 { }`, `x match { case ... => ... }`, `if x { a } else { b }` |
| `List<String>`, `int`, `String \| null` | `List[String]`, `Int`, `String?` |
| `Files.readText(p)`, `System.out` | `Files::readText(p)`, `System::out` |
| `(String) x`, `x as String.length()` | `(x as String).length()` |
| 람다 안의 `x => x * 2` | `x -> x * 2`. `=>`는 `case`에 씁니다 |
| `list.stream().map(f).collect(...)` | `list.map(f)` |
| `"$name"`, `"${name}"` | `"#{name}"` |
| `class A : B`, `implements I` | `class A extends B conforms I` |
| 생성자로 쓴 `A(int x) { }` | `def this(x: Int) { }` |
| 레코드에 쓴 `point.x` | `point.x()` |
| `x ?? y` | `x ?: y` |
| `import java.util.*;` | `import { java.util.* }` |

<!-- en: e5c5a1cc5b -->
## 다른 에이전트에서 검사하기

`onion check --hook`은 에이전트가 방금 한 일을 표준 입력에서 JSON으로 읽고, 거기에 나온 `.on` 파일을 검사합니다. 오류가 있으면 표준 오류로 출력하고 `2`로 종료합니다.

| 에이전트 | 읽는 이벤트 |
|---|---|
| Claude Code | `{"tool_input": {"file_path": "/work/cart.on"}}` |
| Codex | `{"cwd": "/work", "tool_input": {"command": "*** Update File: cart.on ..."}}` |

<!-- en: e0d1c58e29 -->
## MCP 없이

명령줄에서도 같은 답을 얻을 수 있습니다: `--format json`을 붙인 [`onion check`](project-cli.md#onion-check), [`onion explain`](project-cli.md#onion-explain), 그리고 [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).
