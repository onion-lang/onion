<!-- en: 4e04d60125 -->
# 프로젝트 CLI

`onion` 명령으로 프로젝트를 만들고, 빌드하고, 실행하고, 테스트하고, 공유할 수 있습니다. 프로젝트는 `onion.toml`이 있고 소스를 `src/`에, 테스트를 `tests/`에 두는 디렉터리입니다. 그 밖의 설정은 필요 없습니다.

파일 하나에는 프로젝트가 필요 없습니다. `onion file.on`으로 [실행합니다](script-runner.md).

<!-- en: 3513672f8c -->
## 빠른 시작

```bash
onion new hello
cd hello
onion run
onion test
```

`onion new hello`는 다음을 만듭니다.

```text
hello/
├── onion.toml
├── src/
│   └── main.on
└── tests/
    └── main_test.on
```

생성된 결과물은 `hello/target/`에 놓이며 `onion clean`이 지웁니다. Git 저장소는 초기화하지 않고, 이미 있는 경로는 절대 덮어쓰지 않습니다.

생성되는 매니페스트:

```toml
[package]
name = "hello"
version = "0.1.0"
```

생성되는 프로그램:

```onion
def main(): void {
  println("Hello, hello!")
}
```

생성되는 테스트:

```onion
import { onion.test.FunSuite }

class MainSuite extends FunSuite {
public:
  def this {
    test("addition") {
      assertEquals(2 + 2, 4)
    }
  }
}

new MainSuite().run()
```

<!-- en: a7ddca3b26 -->
## 명령

```text
onion help [<command>]
onion new [--web] <name>
onion init [--web] [<name>]
onion build [--verbose]
onion run [--verbose] [-- <arguments...>]
onion test [--verbose] [--coverage] [--report-xml <path>] [<name>...]
onion check [--format text|json|github] [--deny-warnings] [<path>...]
onion debug [--at <place>] [--trace <function>] [...] <source.on> | run | test
onion explain <code>
onion mcp [--read-only]
onion search [<word>...]
onion add [--test] <group:artifact[:version]>
onion add --path <dir>
onion add --git <url> [--tag <tag> | --rev <commit>]
onion remove <name>...
onion outdated
onion update [--major] [<name>...]
onion generate migration <Name> [<column>:<type>...]
onion generate seeds
onion db:migrate [--to <version>] [--no-dump] [--database <url>]
onion db:rollback [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:redo [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:status [--database <url>]
onion db:schema:load [--database <url>]
onion db:schema:dump [--database <url>]
onion db:seed [--database <url>]
onion db:setup [--database <url>]
onion package [--native] [-o <file>]
onion publish [--dry-run | --release]
onion clean
onion doc [-d <dir>] [<source.on>...]
onion fmt [--check] [<path>...]
onion migrate [--check] [-classpath <path>] <path>...
```

<!-- en: 2653884428 -->
### `onion help`

`onion help`는 모든 명령을 한 줄씩 보여 줍니다. `onion help <command>` 또는 `onion <command> --help`는 쓰는 방법과 옵션의 뜻을 보여 줍니다.

```text
$ onion help package
Write one jar that runs with java -jar, or one native program.

Usage:
  onion package [--native] [-o <file>]

Options:
  --native             Write a program that needs no Java and starts in milliseconds (needs GraalVM)
  -o <file>            Where to write it
```

명령을 잘못 입력하면 비슷한 명령을 제안하고 `2`로 종료합니다.

```text
$ onion buidl
error: `buidl` is neither an onion command nor a file.
Did you mean `onion build`?
`onion help` lists the commands.
```

`--` 뒤의 내용은 프로그램의 것입니다. `onion run -- --help`는 프로그램 자신의 도움말을 보여 줍니다.

<!-- en: 1f5f4633be -->
### `onion init`

현재 디렉터리를 프로젝트로 만듭니다.

```text
$ cd notes
$ onion init
Created /home/me/notes/src/main.on
Created /home/me/notes/tests/main_test.on
Created /home/me/notes/onion.toml
```

- **이름**은 디렉터리 이름이며, 다른 문자는 `-`로 바뀝니다. `onion init <name>`으로 정할 수 있습니다.
- **이미 있는 것은 바꾸지 않습니다.** `src/main.on`은 `src/`에 `.on` 파일이 없을 때만, `tests/main_test.on`은 `tests/`에 테스트가 없을 때만 씁니다.
- **`src/` 밖의 `.on` 파일**은 옮기지 않고 목록으로 보여 줍니다. 프로젝트에 속하는 파일은 직접 옮기세요.

<!-- en: 787cf7ca44 -->
### `onion new --web`

대신 웹 앱을 만듭니다. 타입이 있는 JSON API, 그것을 쓰는 페이지, 테스트가 들어 있습니다. [웹 앱](../guide/web-apps.md)을 참고하세요.

- `onion init --web`은 현재 디렉터리에 만듭니다.
- `src/`, `tests/`, `web/` 중 하나라도 있으면 아무것도 쓰지 않고 거부합니다.

<!-- en: 9b0bc14b4d -->
### `onion run`이 실패할 때

아무도 잡지 않은 예외는 파일, 줄, 그곳에 이른 호출과 함께 보고됩니다. 종료 코드는 `1`입니다.

```text
$ onion run
src/ink.on:2: error: IllegalArgumentException: negative count: ink
  2 |   if n < 0 { throw new IllegalArgumentException("negative count: " + name) }
  called from src/main.on:2 (main)
  (onion run --verbose shows the full JVM trace)
```

`--verbose`는 Java의 스택 트레이스를 덧붙입니다.

<!-- en: 60fca02759 -->
### `onion test <name>...`

이름에 주어진 텍스트 중 하나가 들어 있는 테스트만 실행합니다.

```text
$ onion test "adds two"
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
```

- **검색 대상**은 `onion test`가 출력하는 이름 `<file> / <suite> / <test>`입니다. 대소문자를 구분합니다.
- **파일의 경로**를 주면 파일 전체를 실행합니다: `onion test math_test`.
- **스위트가 없는 파일**은 경로가 일치할 때만 실행됩니다.
- **일치하는 것이 없으면 오류**이고 종료 코드는 `1`입니다. 그래서 잘못 쓴 이름이 성공처럼 보이지 않습니다.
- 모든 테스트 파일은 여전히 컴파일됩니다. 컴파일되지 않는 파일은 경로가 일치하지 않는 한 알리기만 합니다.
- 스위트를 선언한 파일은 테스트를 찾기 위해 시작되므로, 그 파일의 최상위 코드가 실행됩니다.

<!-- en: 3e48279e8b -->
### `onion test --report-xml`

결과를 JUnit XML로 써서 CI가 어떤 테스트가 실패했는지 보여 줄 수 있게 합니다.

```bash
onion test --report-xml target/test-reports/junit.xml
```

요약과 종료 코드는 그대로입니다. 보고서를 쓰지 못하면 그 자체가 오류입니다.

<!-- en: d5878a8ef2 -->
### `onion test --coverage`

테스트가 `src/`의 어느 줄을 실행했는지 보여 줍니다.

```text
$ onion test --coverage
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
Line coverage: 83.3% (35 of 42 lines)
Wrote /home/me/calc/target/coverage/index.html and /home/me/calc/target/coverage/cobertura.xml
```

| 파일 | 용도 |
|---|---|
| `target/coverage/index.html` | 사람용: 파일마다의 비율, 그리고 실행된 줄과 실행되지 않은 줄을 표시한 소스 |
| `target/coverage/cobertura.xml` | CI용: GitLab, Jenkins, Azure DevOps, Codecov가 읽는 Cobertura 형식 |

- **코드가 있는 줄만 셉니다.** 빈 줄, 주석, 닫는 중괄호는 세지 않습니다.
- **줄에 있는 코드가 일부라도 실행되면 실행된 것으로 셉니다.** 한 줄에 쓴 `if a { b() } else { c() }`는 어느 분기가 실행됐는지 알려 주지 않습니다.
- **테스트 이름을 주면** 보고서는 그 테스트만 다룹니다. 실행할 때마다 보고서를 새로 씁니다.
- **측정하지 않는 것:** 테스트 자체, 의존성, 필드 초기화 식, 테스트가 다른 프로세스로 시작한 프로그램.
- 종료 코드는 여전히 테스트가 통과했는지만 나타냅니다.

<!-- en: 44bb7890e0 -->
### `onion check`

아무것도 실행하지 않고 오류와 경고를 찾습니다.

```text
$ onion check
src/main.on:3:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  3 | val x: Int = "s"
    |              ~~~
Checked 12 file(s): 1 error(s), 0 warning(s)
```

- **프로젝트에서는** `src/`와 `tests/`의 모든 파일을 검사합니다. `onion build`는 테스트를 컴파일하지 않습니다.
- **경로를 주면** 그 스크립트와 디렉터리를 검사합니다. 프로젝트의 파일은 프로젝트 전체와 함께, 스크립트는 따로 검사합니다.
- **여러분의 코드는 실행되지 않으며,** 프로젝트에 아무것도 쓰지 않습니다. 빌드가 계산하는 계약 술어도 계산하지 않으므로 `onion build`가 여전히 `E0113`을 보고할 수 있습니다. 경로나 git으로 의존하는 다른 Onion 프로젝트는 예외입니다. 빌드할 때처럼 먼저 빌드됩니다.
- **종료 코드**는 오류가 있으면 `1`입니다. `--deny-warnings`를 붙이면 경고가 있어도 `1`입니다.
- **`--hook`**은 코딩 에이전트가 편집한 뒤에 쓰는 옵션입니다: [AI 에이전트와 Onion](ai-agents.md#checking-from-another-agent).

| `--format` | 용도 |
|---|---|
| `text` | 사람용. 기본값 |
| `json` | 프로그램용: `diagnostics`에 각 항목의 파일, 위치, 심각도, 코드, 메시지가 들어 있습니다 |
| `github` | GitHub Actions용. 각 메시지를 풀 리퀘스트의 해당 줄에 보여 줍니다 |

<!-- en: bc6826affa -->
### `onion debug`

프로젝트(`onion debug run`), 그 테스트(`onion debug test <name>`), 또는 스크립트를 실행하고, 예외, 줄, 함수에서의 변수를 보고합니다. [디버깅](../guide/debugging.md#see-the-variables-without-stepping)을 참고하세요.

<!-- en: 16ffc11f1b -->
### `onion explain`

오류나 경고 코드의 뜻을 설치된 버전의 문서에서 가져와 알려 줍니다.

```text
$ onion explain E0066
`E0066` — Raw generic type not allowed

A generic type was used without type arguments. ...
```

네트워크가 필요 없습니다. 일본어 로캘에서는 텍스트가 일본어입니다.

<!-- en: 600cb420d4 -->
### `onion mcp`

AI 에이전트가 Onion 코드를 검사하고 실행하고 자료를 찾아볼 수 있도록 Model Context Protocol 서버를 시작합니다. [AI 에이전트와 Onion](ai-agents.md)을 참고하세요.

<!-- en: 996cf12e09 -->
### `onion search`

공개 목록에서 Onion 라이브러리를 찾고, 각각을 추가하는 명령을 출력합니다.

```text
$ onion search claude
onion-llm - Calls Claude and reads the answer back as a typed record
  https://github.com/onion-lang/onion
  onion add org.onion-lang:onion-llm
```

- **모든 단어가** 이름, 설명, 주소 중 하나와 **일치해야 합니다.** 대소문자는 구분하지 않습니다. 단어가 없으면 목록 전체를 출력합니다.
- **Onion 라이브러리만 나옵니다.** Java 라이브러리는 [central.sonatype.com](https://central.sonatype.com)에서 찾으세요.
- **여러분의 라이브러리를 추가하려면** [libraries.toml](https://github.com/onion-lang/onion/blob/main/libraries.toml)에 몇 줄을 더하는 풀 리퀘스트를 여세요. Maven Central에 있거나, 버전 태그가 있는 git 저장소에 있어야 합니다. 목록에 있다고 해서 코드가 검토된 것은 아닙니다.

<!-- en: 43cd83827d -->
### `onion add`

`onion.toml`에 의존성을 추가합니다.

```text
$ onion add com.google.code.gson:gson
Resolving com.google.code.gson:gson:2.15.0
Added "com.google.code.gson:gson" = "2.15.0"
$ onion add --path ../greeter
Added greeter = { path = "../greeter" }
```

- **버전을 쓰지 않으면** 프로젝트의 저장소, 그다음 Maven Central에서 시험판이 아닌 가장 새로운 버전을 고릅니다. `group:artifact:version`으로 버전을 지정합니다.
- **먼저 확인합니다.** 찾을 수 없는 라이브러리는 아무것도 바꾸지 않습니다.
- **이미 있는 라이브러리**는 그 자리에서 새 버전으로 바뀝니다.
- **`--test`**는 [테스트 전용](#test-dependencies)으로 추가합니다.
- **`--path <dir>`**는 [다른 Onion 프로젝트](#another-project-by-path)를 그 이름으로 추가합니다.
- **`--git <url>`**는 [git 저장소에 있는 Onion 프로젝트](#a-project-from-git)를 그 이름으로 추가합니다. `v1.2.0` 같은 가장 새로운 버전 태그를 고르며, `--tag`와 `--rev`로 지정할 수 있습니다.
- **파일의 나머지는** 주석까지 **그대로 둡니다.**

`onion.lock`은 다음 `build`, `run`, `test` 때 갱신됩니다.

<!-- en: 3205442b29 -->
### `onion outdated`, `onion update`

`outdated`는 더 새로운 버전이 있는 의존성을 보여 줍니다. `update`는 여러분의 코드를 깨뜨리지 않을 버전으로 올립니다.

```text
$ onion outdated
Library                    Now       Compatible  Newest
com.google.code.gson:gson  2.10.1    2.15.0      2.15.0
com.google.guava:guava     31.1-jre  -           33.8.0-jre
$ onion update
Changed com.google.code.gson:gson from 2.10.1 to 2.15.0
com.google.guava:guava 33.8.0-jre may break your code. To take it: onion update --major com.google.guava:guava
```

- **호환(Compatible)**은 첫 번째 숫자가 같다는 뜻입니다: 2.10에서 2.15. 1.0 이전에는 앞의 두 숫자가 같다는 뜻입니다: 0.4.1에서 0.4.9. 이것은 관례일 뿐이고 지키지 않는 라이브러리도 있으므로 테스트를 실행하세요.
- **`--major`**는 숫자와 상관없이 가장 새로운 버전을 고릅니다.
- **이름을 주면** 그것만 갱신합니다: `onion update gson`. 두 라이브러리의 짧은 이름이 같으면 `group:artifact`로 쓰세요.
- **전부 아니면 전무입니다.** 새 버전들을 함께 쓸 수 없으면 `onion.toml`은 그대로입니다.
- **git 의존성**은 더 새로운 버전 태그로 옮겨 갑니다. `rev`나 `path`로 쓴 것은 건드리지 않습니다.
- **시험판은 건너뜁니다.** 이미 시험판을 쓰고 있을 때는 예외입니다. 변형은 그대로 유지됩니다. `-jre`가 `-android`로 바뀌는 일은 없습니다.

<!-- en: 2a9c845e1d -->
### `onion remove`

`onion.toml`에서 의존성을 뺍니다.

```text
$ onion remove gson
Removed "com.google.code.gson:gson" = "2.15.0"
```

<!-- en: 74f9f7421d -->
### `onion generate migration`, `onion db:`

데이터베이스의 테이블을 단계별로 바꿉니다. 사용법은 [데이터베이스 안내](../guide/database.md#change-the-schema)에, 마이그레이션에 쓸 수 있는 내용은 [레퍼런스](../reference/stdlib.md#schema-migrations)에 있습니다.

```text
$ onion generate migration AddEmailToUsers email:string:uniq
Created db/migrate/20261223093000_add_email_to_users.on
$ onion db:migrate --database jdbc:sqlite:app.db
```

- **이름이 쓸 내용을 정합니다.** `Create<Table>`, `Add<What>To<Table>`, `Remove<What>From<Table>`은 주어진 열을 씁니다. 다른 이름이면 빈 `change`가 만들어집니다.
- **열**은 `<name>:<type>`입니다. 타입 뒤의 `!`는 NULL을 금지합니다. 끝에 `:index`나 `:uniq`를 붙이면 인덱스를 추가합니다. 타입은 `string`, `text`, `integer`, `bigint`, `float`, `decimal`, `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid`, `references`입니다.
- **파일 이름**은 UTC 시각과 클래스 이름입니다. 클래스의 이름이 다르면 빌드가 실패합니다.
- **데이터베이스**는 `--database <url>`이고, 없으면 `DATABASE_URL`입니다. 둘 다 JDBC 주소, `postgres://user:password@host/name`, `mysql://...`, `mariadb://...`, `sqlite:<file>`을 받습니다. 드라이버가 `[dependencies]`에 있어야 합니다.
- `db:migrate --to <version>`은 앞이나 뒤로 그 버전까지 이동합니다. `--to 0`은 모두 되돌립니다.
- `db:rollback`과 `db:migrate:redo`는 `--steps <n>`을 받습니다.
- **`db/schema.on`**은 이 세 명령이 테이블을 바꾸면 그 뒤에 쓰입니다. `--no-dump`는 이를 건드리지 않으며, 소스 트리가 없는 서버에 알맞습니다. `db:schema:dump`는 언제든지 씁니다.
- `db:schema:load`는 `db/schema.on`의 테이블을 빈 데이터베이스에 만듭니다. `db:seed`는 `onion generate seeds`가 만드는 `db/seeds.on`을 실행합니다. `db:setup`은 둘 다 합니다.
- `--verbose`는 오류에 Java의 스택 트레이스를 덧붙입니다.

<!-- en: 6ad80e04ef -->
### `onion package`

프로젝트를 17 이상의 Java만으로 실행되는 jar 하나로 만듭니다. 그곳에 Onion을 설치할 필요는 없습니다.

```text
$ onion package
Packaged /home/me/hello/target/hello-0.1.0.jar
$ java -jar target/hello-0.1.0.jar
Hello, hello!
```

- **파일**은 `target/<name>-<version>.jar`입니다. `-o <file.jar>`로 다른 곳에 쓸 수 있으며, 현재 디렉터리를 기준으로 합니다.
- **jar에는** 프로젝트의 클래스, 의존성, Onion의 런타임 라이브러리가 들어 있습니다. 컴파일러는 들어가지 않습니다.
- **`onion run`이 시작하는 것을 시작합니다.** 그래서 프로젝트에 [진입점](#entrypoint-convention)이 정확히 하나 있어야 합니다. 인수는 프로그램에 그대로 전달됩니다: `java -jar app.jar --help`.
- **종료 코드**는 `main`이 0이 아닌 수를 반환하거나 예외를 던지면 `1`입니다. 잡지 않은 예외는 Java의 스택 트레이스를 출력합니다.
- **입력이 같으면 바이트도 같습니다.** 항목의 시각과 순서가 고정되어 있습니다.

의존성 jar는 하나의 jar로 합쳐집니다.

| 여러 jar에 있는 것 | 처리 |
|---|---|
| `META-INF/services/*` | 제공자 목록을 합칩니다 |
| 그 밖의 파일 | classpath 순서로 첫 번째 것을 씁니다 |
| jar의 서명, 매니페스트, `module-info.class` | 제외합니다 |

<!-- en: bfd8c085e9 -->
#### 네이티브 프로그램

`onion package --native`는 Java가 필요 없고 몇 밀리초 만에 시작하는 실행 파일 하나를 만듭니다.

```text
$ onion package --native
Building hello with native-image. This takes a minute or two.
Packaged /home/me/hello/target/hello
$ ./target/hello
Hello, hello!
```

JDK 21 이상용 [GraalVM](https://www.graalvm.org/downloads/)의 `native-image`가 필요합니다. Onion은 `GRAALVM_HOME`, `JAVA_HOME`, `PATH` 순으로 찾습니다.

|  | `onion package` | `onion package --native` |
|---|---|---|
| 실행되는 곳 | Java 17이 있는 모든 시스템 | 빌드한 시스템과 프로세서 |
| 시작 | 약 0.1초 이상 | 몇 밀리초 |
| 긴 계산 | 더 빠름: JVM이 실행 중에 최적화합니다 | 느린 경우가 많음 |
| 알맞은 용도 | 서버, 데이터 작업 | 명령줄 도구, 작은 컨테이너 |

**이름으로 클래스를 찾는 라이브러리는 실행 중에 실패할 수 있습니다.** 많은 라이브러리가 `native-image`에 필요한 목록을 함께 제공합니다. 그렇지 않은 라이브러리는 [관련 안내](https://www.graalvm.org/latest/reference-manual/native-image/metadata/)를 보세요. Onion 자체 라이브러리, 레코드, JSON에는 아무것도 필요 없습니다.

<!-- en: f17562d822 -->
### `onion publish`

라이브러리를 Maven Central에 올려 누구나 `onion add group:name`으로 추가할 수 있게 합니다. 계정 없이 공유하려면 [git 저장소](#a-project-from-git)로 충분합니다.

**한 번만:**

1. [central.sonatype.com](https://central.sonatype.com)에 로그인해 네임스페이스를 인증합니다. GitHub로 로그인하면 `io.github.<user>`를 받습니다.
2. [central.sonatype.com/usertoken](https://central.sonatype.com/usertoken)에서 사용자 토큰을 만듭니다. 토큰의 두 부분을 `CENTRAL_USERNAME`과 `CENTRAL_PASSWORD`에 설정합니다.
3. `gpg --gen-key`로 GPG 키를 만들고 공개 키를 키 서버로 보냅니다: `gpg --keyserver keyserver.ubuntu.com --send-keys <key id>`. `gpg`가 암호를 묻습니다. CI처럼 물을 수 없는 곳에서는 `PGP_PASSPHRASE`를 설정하세요.
4. 라이브러리의 정보를 `onion.toml`에 씁니다. 모든 키가 필요합니다.

```toml
[publish]
group = "io.github.someone"
description = "Greets people"
license = "MIT"                      # an SPDX name; "MIT OR Apache-2.0" for a choice
repository = "https://github.com/someone/greeter"
developer = "Some One"
```

**버전마다:**

```text
$ onion publish --dry-run
Checked io.github.someone:greeter:1.0.0. Nothing was signed or uploaded:
  target/publish/io/github/someone/greeter/1.0.0/greeter-1.0.0.jar
  ...
$ onion publish
Uploaded io.github.someone:greeter:1.0.0 as deployment 2f6c...
Maven Central accepted io.github.someone:greeter:1.0.0. Press Publish to release it, for good: https://central.sonatype.com/publishing/deployments
```

- **릴리스는 영구적입니다.** 바꾸거나 지울 수 없습니다. 그래서 `onion publish`는 마지막 단계 앞에서 멈추고, 여러분이 페이지에서 Publish를 누릅니다. `--release`는 그 단계까지 합니다.
- **`--dry-run`**에는 계정도 키도 필요 없습니다. 이때 `target/publish`는 Maven 저장소입니다. 그 `file:` URL을 다른 프로젝트의 [`[[repositories]]`](#repositories)에 쓰면 라이브러리를 시험해 볼 수 있습니다.
- **공개되는 것:** 클래스, 의존성을 담은 POM, 소스, `onion doc`이 만드는 페이지. 사용자는 라이브러리의 최상위 함수를 이름으로 호출할 수 있습니다.
- **모든 파일에 `module`이 필요합니다.** 없으면 클래스가 다른 라이브러리의 클래스와 충돌할 수 있습니다.
- **프로젝트 자신의 프로그램은 빠집니다.** 즉 `onion run`이 시작하는 파일입니다. 라이브러리가 그 파일을 써서는 안 됩니다.
- **의존성도 공개되어 있어야 합니다.** `path`와 `git` 의존성, 스냅샷은 거부됩니다.

<!-- en: db99ae7e8c -->
### `onion fmt`

공백을 정리합니다. 프로젝트에서는 `src/`와 `tests/`의 모든 파일을 정리합니다.

```bash
onion fmt
```

경로를 주면 그 파일과 디렉터리를 정리하며, 프로젝트 밖에서도 쓸 수 있습니다.

```bash
onion fmt scripts/
```

`--check`는 아무것도 쓰지 않고 바뀔 파일을 보여 주며, 하나라도 있으면 `1`로 종료합니다. CI에서 쓰세요.

```bash
onion fmt --check
```

| 바꾸는 것 | 이전 | 이후 |
|---|---|---|
| 쉼표나 점 앞의 공백 | `f(a , b)` | `f(a, b)` |
| 마이너스 기호 뒤의 공백 | `f(- 1)` | `f(-1)` |
| 파일 끝에 줄 바꿈이 없음 |  | 추가합니다 |

나머지는 한 바이트도 바꾸지 않습니다.

- **들여쓰기.** 괄호 없이도 윗줄을 이어받는 줄이 있어서, 중괄호만으로는 올바른 들여쓰기를 알 수 없습니다.
- **줄 바꿈.** 줄 바꿈은 문장을 끝낼 수 있으므로, 옮기면 프로그램이 바뀔 수 있습니다.
- **괄호 주변의 공백.** 열을 맞추려고 넣은 경우가 많습니다.

파일을 쓰기 전에 새 텍스트의 토큰과 주석이 이전과 같은지 확인합니다. 다르면 파일을 그대로 두고 버그로 보고합니다.

<!-- en: c649cc5f66 -->
### `onion migrate`

예전 Onion이 받아들이던 코드를 지금 컴파일되도록 고쳐 씁니다. 파일을 직접 바꾸고 변경을 하나씩 출력합니다.

```bash
onion migrate scripts/
```

```text
scripts/old.on:5:3: ret -> yield
Migrated 1 of 4 file(s)
```

| 대상 | 이전 | 이후 |
|---|---|---|
| 패턴 매칭 | `select n { case 1, 2: a() else: b() }` | `n match { case 1 \| 2 => a() case _ => b() }` |
| 객체 자신 | `self` | `this` |
| 함수 타입 | `Function1[Int, Int]` | `Int -> Int` |
| `do` 블록의 마지막 값 | `ret a + b` | `yield a + b` |
| 임의의 정수 | `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)` |
| 레코드의 `law` | `law rt(p: Pt) { e }` | `public: static def rt(p: Pt): Boolean ensures result = e` |
| `example` | `example { e }` | `static def example1(): Boolean ensures result = e` |

- **한 프로그램의 파일은 함께 지정하세요:** `onion migrate src/ tests/`. 서로 관계없는 스크립트는 하나씩 옮기세요. 디렉터리를 주면 그 안의 `.on` 파일을 찾습니다.
- **`--check`**는 아무것도 쓰지 않고 바뀔 내용을 출력하며, 바뀔 것이 있으면 `1`로 종료합니다.
- **코드만 바꿉니다.** 문자열, 주석, 공백은 그대로 둡니다. 문자열의 `#{...}` 안에 있는 코드는 바꿉니다.
- **컴파일러가 판단합니다.** `ret`이나 `self` 같은 옛 단어가 여러분이 붙인 이름일 수도 있을 때는, 그대로는 컴파일되지 않고 고치면 컴파일되는 파일만 바꿉니다.
- **추측하지 않습니다.** 판단할 수 없는 곳은 줄 번호와 컴파일러의 오류를 출력하고 파일은 그대로 둡니다. 이때 종료 코드는 `1`입니다. 그 오류를 고치거나 해당 줄을 직접 바꾸세요.
- **`-classpath <path>`**는 라이브러리의 jar처럼 다른 곳에서 오는 클래스를 지정합니다.

[1.0으로 옮기기](../migration/pre-1.0.md)가 모든 변경을 설명합니다. 자동으로 고칠 수 없는 변경도 있습니다.

<!-- en: 535f6fe38b -->
### `onion doc`

API 문서를 HTML로 씁니다. 프로젝트에서는 `src/`의 문서를 `target/doc`에 만듭니다.

```bash
onion doc
```

`-d <dir>`는 다른 곳에 씁니다. 소스 파일을 주면 프로젝트 밖에서도 쓸 수 있습니다.

```bash
onion doc -d api src/main.on src/util.on
```

페이지에는 클래스, 인터페이스, 레코드, 열거형, 메서드에 붙인 `/** … */` 주석이 나옵니다.

<!-- en: 41bb212611 -->
### 명령을 쓸 수 있는 곳과 종료 코드

프로젝트 명령은 현재 디렉터리에서 `onion.toml`을 찾고, 없으면 한 단계씩 위로 올라가며 찾습니다. 그래서 `src/`나 프로젝트의 다른 디렉터리에서도 쓸 수 있습니다.

| 종료 코드 | 의미 |
|---|---|
| `0` | 성공했습니다 |
| `1` | 프로젝트, 매니페스트, 빌드, 테스트, 프로그램 중 하나가 실패했습니다 |
| `2` | 명령줄이 잘못됐습니다 |

<!-- en: 7cea14741c -->
## 매니페스트

`onion.toml`에는 `[package]`와 두 개의 키가 필요합니다.

- `name`: 영문자로 시작하고, 이어서 영문자, 숫자, `_`, `-`를 씁니다.
- `version`: `0.1.0` 같은 [SemVer 2.0](https://semver.org/spec/v2.0.0.html) 버전입니다.

Onion이 모르는 키나 테이블은 오류입니다. 그래서 잘못 쓴 것을 놓치지 않습니다.

<!-- en: 08007a2308 -->
### `[dependencies]`

Maven의 라이브러리를 한 줄에 하나씩 `"group:artifact" = "version"`으로 씁니다.

```toml
[package]
name = "report"
version = "0.1.0"

[dependencies]
"org.postgresql:postgresql" = "42.7.3"
"com.fasterxml.jackson.core:jackson-databind" = "2.17.0"
```

- **이름은 따옴표로 묶습니다.** 콜론이 들어 있기 때문입니다.
- **버전은 정확히 씁니다.** 범위(`[1.0,2.0)`), `1.+`, `LATEST`, `RELEASE`, `latest.*`는 오류입니다. `-SNAPSHOT` 버전은 쓸 수 있습니다.
- **라이브러리가 필요로 하는 라이브러리**도 컴파일할 때와 실행할 때 함께 따라옵니다.
- **찾을 수 없는 라이브러리**가 있으면 빌드가 실패하고, 메시지가 그 이름을 알려 줍니다.

스크립트 하나라면 대신 맨 위에 `//> using dep "group:artifact:version"`을 씁니다. [스크립트 실행기](script-runner.md)를 참고하세요.

<!-- en: 8ac4858a26 -->
### `[test-dependencies]`

테스트만 쓰는 라이브러리를 `[dependencies]`처럼 씁니다.

```toml
[test-dependencies]
"com.h2database:h2" = "2.3.232"
```

`onion add --test com.h2database:h2`가 항목을 대신 써 줍니다.

- **`onion test`와 `onion check`**가 `tests/`의 파일에 이것을 쓰고, 편집기도 마찬가지입니다.
- **`build`, `run`, `package`, `publish`**는 이것을 무시합니다. 내려받지 않고, 패키징한 jar에 넣지 않으며, 라이브러리 사용자에게 요구하지도 않습니다.
- **프로그램의 버전이 우선합니다.** 둘 다 같은 라이브러리가 필요하면 테스트는 프로그램이 쓰는 버전으로 실행됩니다. 그것이 여러분이 쓴 버전이 아니면 첫 실행에서 알려 줍니다.
- **`onion.lock`이** 별도의 `[test]` 부분에 **고정합니다.** `[dependencies]`를 바꾸면 이 부분이 지워지므로, 커밋하기 전에 `onion test`를 실행하세요.
- 두 테이블에 같은 라이브러리가 있으면 오류입니다. 경로나 git으로 지정한 프로젝트도 오류이니 `[dependencies]`에 쓰세요.

<!-- en: bc5451d4ac -->
### 경로로 지정한 다른 프로젝트

`[dependencies]`에는 다른 Onion 프로젝트를 디렉터리로 쓸 수도 있습니다.

```toml
[dependencies]
greeter = { path = "../greeter" }
```

키는 그 프로젝트의 `onion.toml`에 있는 `name`입니다. 경로는 이 프로젝트의 `onion.toml`을 기준으로 합니다.

```onion
// greeter/src/greet.on
def shout(s: String): String = s.toUpperCase()

// app/src/main.on
println(shout("hello"))
```

- **쓸 수 있는 것:** 그 프로젝트의 클래스와, 이름으로 호출하는 최상위 함수입니다. 그 프로젝트 자신의 프로그램(`onion run`이 시작할 파일)에 있는 함수는 빠집니다.
- **빌드 시점:** `build`, `run`, `test`, `package`가 그 디렉터리에서 `onion build`를 하듯 먼저 빌드합니다. 그쪽이 바뀌면 이 프로젝트도 다시 빌드됩니다.
- **그 프로젝트의 의존성도** 경로와 Maven 좌표 모두 **따라옵니다.** Maven 쪽은 이 프로젝트의 `onion.lock`이 기록합니다. 두 프로젝트가 한 라이브러리의 다른 버전을 요구하면 더 새로운 것을 씁니다.
- **클래스 이름은 달라야 합니다.** 두 프로젝트에 모두 있는 클래스는 오류이며, 메시지가 이름을 알려 줍니다. 파일의 최상위 코드도 클래스로 칩니다. 두 프로젝트에 `util.on`이 있으면 `utilMain`이 충돌합니다. 한쪽 이름을 바꾸거나 맨 앞에 `module <name>`을 쓰세요. `src/main.on` 프로그램이 둘 있는 것은 괜찮습니다. 단, 라이브러리 쪽의 것을 다른 코드가 쓰지 않아야 합니다.
- 서로 순환해서 의존하는 프로젝트는 오류입니다.

<!-- en: 78750e408d -->
### git에서 가져오는 프로젝트

git 저장소에 있는 Onion 프로젝트도 의존성이 됩니다. 어디에도 공개 등록할 필요가 없습니다.

```toml
[dependencies]
greeter = { git = "https://github.com/someone/greeter", tag = "v1.0.0" }
```

```text
$ onion run
Fetching https://github.com/someone/greeter v1.0.0
Hello, app
```

쓰는 방법은 [경로로 지정한 프로젝트](#another-project-by-path)와 같습니다. 이 방법으로 라이브러리를 공유하려면 `onion.toml`을 저장소 맨 위에 두고 푸시한 다음 커밋에 태그를 붙이세요.

- **`tag` 또는 `rev`:** 하나를 씁니다. `rev`는 16진수 40자리의 전체 커밋입니다. 브랜치는 움직이므로 받지 않습니다.
- **URL**은 `https://`, `ssh://`, `git@host:path`, `file://` 중 하나입니다. 비공개 저장소는 여러분의 ssh 키와 git 자격 증명 도우미로 쓸 수 있습니다. URL에 넣은 비밀번호는 거부됩니다.
- **`onion.lock`이** 각 태그의 **커밋을 기록합니다.** 태그가 나중에 옮겨져도 `onion.lock`을 지울 때까지는 아무것도 바뀌지 않습니다.
- **`git` 명령이 설치되어 있어야 합니다.** 이 컴퓨터에 아직 없는 커밋이 필요할 때만 호출합니다. 파일은 Onion의 캐시 디렉터리에 보관되므로 `onion clean` 뒤에도 다시 가져오지 않습니다.
- **두 라이브러리가** 세 번째 라이브러리의 **다른 버전을 요구하면** 오류입니다. 쓸 것을 여러분의 `[dependencies]`에 추가하면 그것이 우선합니다. 직접 고친 것을 시험하려면 `path`로 써도 됩니다.
- 라이브러리는 자기 저장소 안에서만 다른 프로젝트를 경로로 지정할 수 있습니다. git 서브모듈은 가져오지 않고, 심볼릭 링크는 따라가지 않습니다.

<!-- en: 60f921ed58 -->
### `[[repositories]]`

추가 Maven 저장소입니다. 쓴 순서대로, Maven Central**보다 먼저** 찾습니다.

```toml
[[repositories]]
url = "https://nexus.example.com/repository/maven-public"
```

URL은 `http`, `https`, `file`로 시작하는 절대 주소입니다. 저장소마다 `[[repositories]]`를 하나씩 쓰세요.

<!-- en: 8794df4ab6 -->
### 라이브러리가 저장되는 곳

내려받은 라이브러리는 Onion 캐시 디렉터리의 `ivy/`에 보관되고 모든 프로젝트가 함께 씁니다. `ONION_CACHE_DIR`로 이 디렉터리를 옮길 수 있습니다. `file` 저장소의 라이브러리는 있는 자리에서 그대로 씁니다.

<!-- en: 59a8163c6b -->
### `onion.lock`

빌드는 `onion.toml` 옆에 `onion.lock`을 씁니다. **커밋하세요.** 그러면 모두가 같은 라이브러리로 빌드합니다.

- **기록하는 것**은 모든 라이브러리의 버전과 SHA-256이며, 라이브러리가 필요로 하는 라이브러리도 포함합니다.
- **다시 쓰는 때**는 `[dependencies]`의 버전이나 저장소를 바꿨을 때입니다. 줄의 순서만 바꾸는 것은 해당하지 않습니다.
- **[git 의존성](#a-project-from-git)의 경우** 태그가 가리키던 커밋을 담습니다.
- **`onion clean`은 건드리지 않습니다.**
- **네트워크는** 빌드가 라이브러리를 한 번 찾고 나면 **필요 없습니다.** 잠금 파일이 바뀌거나, 라이브러리 파일이 없어지거나, `onion clean`을 실행하기 전까지입니다.

파일의 내용이 잠금 파일에 적힌 것과 다르면 빌드가 멈춥니다.

```text
error: Resolved dependencies do not match onion.lock:
different bytes for the same file:
  postgresql-42.7.3.jar
    locked 8f3a...
    found  1c90...
A published version's bytes should never change. Check the repository, or delete onion.lock
to accept what it is serving now.
```

버전이 다를 때도 멈춥니다.

```text
error: Resolved dependencies do not match onion.lock:
not in the lock: lib-2.0.0.jar
missing: lib-1.0.0.jar
resolved versions differ from the lock:
  com.example:lib  locked 1.0.0  resolved 2.0.0
The artifacts resolved differently from the ones the lock records; no file's bytes changed.
Delete onion.lock to resolve again and record the new answer.
```

<!-- en: a698bd8575 -->
## 소스 배치

| 파일 | 역할 |
|---|---|
| `src/**/*.on` | 프로그램. 적어도 하나는 필요합니다 |
| `db/migrate/`, `db/schema.on`, `db/seeds.on` | 이것도 프로그램의 일부입니다: [데이터베이스](../guide/database.md) |
| `tests/**/*_test.on` | 테스트. 없어도 됩니다 |

심볼릭 링크는 따라가지 않습니다.

<!-- en: d647ebb9d6 -->
## 빌드 캐시

`onion build`는 프로젝트를 한 번 컴파일하고 결과를 `target/`에 보관합니다. `run`과 `test`도 이것을 씁니다.

```text
$ onion build
Built hello (1 classes)
$ onion build
Built hello (cached)
```

- **모두 다시 컴파일하는 때**는 소스, `onion.toml`, 라이브러리, Java 버전, Onion 자체 중 하나가 바뀌었을 때입니다. 이를 위해 `onion clean`을 할 필요는 없습니다.
- **빌드가 실패해도** 마지막으로 성공한 빌드의 클래스는 남습니다.

<!-- en: 11ca4b4626 -->
## 진입점 규칙

`onion run`은 `src/`에서 프로그램인 파일 하나를 시작합니다.

1. `src/main.on`. `println("hi")`나 `val n = 1` 같은 문장이 최상위에 있을 때입니다.
2. 최상위 함수 `main`을 선언한 파일.
3. 최상위 `tool`을 선언하고, `main`도 최상위 문장도 없는 파일.

그런 파일이 없거나 둘 이상이면 멈추고 무엇을 찾았는지 알려 줍니다.

`--` 뒤의 인수는 프로그램으로 갑니다. 그러면 [도구](../guide/tools.md)는 스크립트에서와 똑같이 답합니다.

```text
$ onion run -- --help
usage: meeting-summary <notes> <out>
  ...
$ onion run -- samples/notes.md out.json --plan
plan: `summarize` would
  read    derived from notes = samples/notes.md
  write   derived from out = out.json
  ...
```

사용법 줄에는 프로젝트의 이름이 나옵니다.

<!-- en: 58c0e45301 -->
## 테스트

<!-- en: 4448331518 -->
### Onion으로 쓰는 이름 있는 테스트

다음을 `tests/math_test.on`으로 저장하고 `onion test`를 실행하세요. 표준 라이브러리에 `onion.test.FunSuite`가 있어 외부 테스트 프레임워크가 필요 없습니다.

```onion
import { onion.test.FunSuite }

class MathSuite extends FunSuite {
public:
  def this {
    test("adds two integers") {
      assertEquals(2 + 3, 5)
    }

    test("rejects invalid input") {
      val error = intercept(IllegalArgumentException::class) {
        throw new IllegalArgumentException("negative size")
      }
      assertEquals(error.getMessage(), "negative size")
    }
  }
}

new MathSuite().run()
```

생성자가 테스트를 등록합니다. `run()`은 선언한 순서대로 실행합니다. 단언이 실패해도 다음 테스트는 실행됩니다. 테스트마다 터미널과 `--report-xml`에 결과가 따로 나옵니다. 출력은 파일 단위로 모아 두었다가 실패했을 때나 `--verbose`를 붙였을 때 한 번 보여 줍니다.

- `assert(condition)`에는 메시지를 덧붙일 수 있습니다. `fail(message)`는 곧바로 실패합니다.
- `assertEquals(actual, expected)`와 `assertNotEquals(actual, expected)`는 배열을 포함해 값을 비교합니다.
- `intercept(ExceptionType::class) { ... }`는 일치하는 예외를 반환합니다. 다른 예외가 나거나 예외가 없으면 테스트가 실패합니다.
- 준비와 정리를 하려면 `beforeAll()`, `beforeEach()`, `afterEach()`, `afterAll()`을 재정의하세요. 실패해도 정리는 실행됩니다.
- `evaluate()`는 출력하지 않고 각각의 결과를 반환합니다. 명령줄에서는 `run()`을 쓰세요.
- 파일 하나는 `onion tests/math_test.on`으로 실행합니다. 모든 테스트를 실행한 뒤 첫 번째 실패를 던집니다.
- 실패하면 메시지와 소스의 줄을 보여 줍니다. JVM 트레이스 전체를 보려면 `onion`에 `--stacktrace`를 붙이세요.

<!-- en: 893f229005 -->
### 파일 단위 테스트

테스트 파일에 스위트가 꼭 있어야 하는 것은 아닙니다. 끝까지 실행되면 통과입니다.

```onion
// src/main.on
def twice(n: Int): Int = n * 2

// tests/main_test.on
Assert::equals(42, twice(21))
```

테스트는 프로젝트의 클래스와 최상위 함수를 이름으로 호출합니다.

- 테스트 파일이 선언한 함수가 프로젝트의 함수보다 우선합니다.
- 두 프로젝트 파일이 호출에 맞는 함수를 선언하면 그 호출은 E0005입니다.
- 프로젝트의 최상위 문장은 테스트에서 실행되지 않습니다. 그래서 호출된 함수가 최상위 `var`를 읽으면 `0`, `false`, `null`이 나옵니다. `val`을 읽을 때도 마찬가지입니다. 단, `val limit = 10`처럼 값이 상수이면 읽을 수 있습니다.
- 테스트는 다른 테스트 파일의 함수를 볼 수 없습니다.

파일은 이름 순서대로 하나씩 실행됩니다. 하나가 실패해도 나머지는 계속됩니다. 테스트가 출력한 내용은 실패했을 때나 `--verbose`를 붙였을 때 보여 줍니다. 실패하면 해당 줄을 알려 줍니다.

```text
$ onion test
test tests/summary_test.on ... FAILED

1 tests, 0 passed, 1 failed
error: tests/summary_test.on:4: AssertionError: Expected true but was false
  4 | Assert::isTrue(words.size == 4)
```

<!-- en: 47585c308f -->
## 정리

`onion clean`은 프로젝트의 `target/` 디렉터리만 지웁니다.

```text
$ onion clean
Cleaned target
```

`target`이 심볼릭 링크이면 거부합니다.

<!-- en: de49c232a8 -->
## 스크립트 및 REPL과의 호환성

명령 이름은 첫 번째 인수로 정확히 썼을 때만 명령으로 칩니다. `onion build.on`은 스크립트 `build.on`을 실행하고, `onion repl`은 [REPL](repl.md)을 시작합니다.

<!-- en: 281edc49a2 -->
## 아직 지원하지 않는 것

프로젝트에서 아직 할 수 없는 일입니다.

- 한 프로젝트에 여러 모듈이나 워크스페이스 두기. 대신 [경로](#another-project-by-path)를 쓰세요
- `src/`와 `tests/` 이외의 디렉터리 쓰기
- 바뀐 파일만 컴파일하기
- 파일이 바뀔 때마다 다시 실행하기. 스크립트는 `onion --watch`로 할 수 있습니다
- `onion.toml`에 스크립트나 훅 쓰기

<!-- en: 1c65830e39 -->
## 다음 단계

- [스크립트 실행기(onion)](script-runner.md) - Onion 파일 하나를 바로 실행
- [컴파일러(onionc)](compiler.md) - 클래스 파일로 컴파일
- [REPL](repl.md) - 대화형 프로그래밍
