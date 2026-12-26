<!-- en: 3e830ef17f -->
# 개발 가이드

컴파일러, 라이브러리, 문서를 바꾸는 방법과 바꾼 것을 확인하는 방법을 설명합니다.

<!-- en: c6144136c5 -->
## 시작하기

<!-- en: 7d19e7915b -->
### 준비물

- JDK 17 이상
- Git
- 텍스트 편집기. `vscode-onion/`에 있는 VS Code 확장이 `.on` 파일을 강조해 줍니다

<!-- en: f915ecbf92 -->
### 저장소 복제하기

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
```

<!-- en: a8f178ac89 -->
### 프로젝트 빌드하기

```bash
./build.on build
```

의존 라이브러리를 내려받고 컴파일러를 `target/standalone/dist`에 빌드합니다. Windows에서는 `java -jar bootstrap/seed/onion-seed.jar build.on build`를 실행합니다. 모든 작업은 [소스에서 빌드하기](building.md)에 있습니다.

<!-- en: 0beceb94d8 -->
## 프로젝트 구조

```
onion/
├── build.on                 # The build, an Onion script
├── bootstrap/seed/          # The compiler that starts the build
├── src/
│   ├── main/
│   │   ├── onion/           # Trees, scanner, standard library and other early sources
│   │   └── onion-late/      # Compiler phases, CLI entry points and other late sources
│   └── test/
│       ├── onion/
│       │   ├── src/         # Shared test helpers
│       │   └── tests/       # Test suites, *_test.on
│       └── run/             # Programs the tests use
├── batteries/               # Optional libraries
├── tools/site/              # The documentation site generator
├── run/                     # Example Onion programs
└── docs/                    # Documentation
```

<!-- en: e6944ed08e -->
## 개발 흐름

<!-- en: 36218d9ec0 -->
### 1. 기능 브랜치 만들기

```bash
git checkout -b feature/my-new-feature
```

<!-- en: 4b9ec5e013 -->
### 2. 변경하기

컴파일러 변경과 테스트는 Onion으로 작성합니다. 변경이 없으면 실패하는 테스트를 추가하세요.

<!-- en: febd6eea24 -->
### 3. 빌드하기

```bash
./build.on build
```

<!-- en: 12e523e77c -->
### 4. 테스트 실행하기

작업하는 동안에는 [관련된 스위트만 실행](building.md#one-suite)하세요. PR을 열기 전에는 전부 실행하세요.

```bash
./build.on test
```

<!-- en: 7077923d57 -->
### 5. 직접 확인하기

```bash
# Run a script
target/standalone/dist/bin/onion run/Hello.on

# Or compile it to class files
target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 6f791bd859 -->
### 6. 스타일 맞추기

주변 코드를 따릅니다. 들여쓰기는 공백 2칸, 한 줄은 120자 이하입니다.

<!-- en: 4a5fb4daa1 -->
### 7. 변경 사항 커밋하기

```bash
git add .
git commit -m "fix(server): answer HEAD for a file"
```

<!-- en: ccaa147498 -->
### 8. 푸시하고 PR 만들기

```bash
git push origin feature/my-new-feature
```

그다음 GitHub에서 Pull Request를 만듭니다.

<!-- en: 93e0241dcd -->
## 자주 하는 개발 작업

<!-- en: 567ef6380b -->
### 파서 수정하기

`src/main/onion-late/onion/compiler/parser/`에서 해당 규칙이 있는 파일을 고칩니다. 그다음 빌드하고 `FastPathParserParity_test.on`과 `ErrorRecoveryParity_test.on`을 실행합니다.

<!-- en: e15621b8b6 -->
### 언어 기능 추가하기

1. `parser/`에서 해당 규칙이 있는 파일을 고칩니다.
2. `AST.on`을 고치고, 필요하면 `TypedAST.on`도 고칩니다.
3. `Typing.on`과 `typing/`의 타입 검사를 고칩니다.
4. `backend/BytecodeGenerationPhase.on`과 `backend/asm/`의 바이트코드 생성을 고칩니다.
5. 테스트를 추가하고 `./build.on test-bootstrap`을 실행합니다.

새 구문을 컴파일러 자체에 쓰기 전에, 그 구문을 지원하는 컴파일러를 빌드하고 `./build.on update-seed`로 시드를 갱신하세요.

<!-- en: 6a46ef35d0 -->
### 테스트 추가하기

`src/test/onion/tests/MyFeature_test.on`을 만듭니다. 빌드는 그 디렉터리의 `*_test.on` 파일을 모두 실행합니다.

```onion
import { regression.ShellSuite }

class MyFeatureSpec extends ShellSuite {
public:
  def this {
    test("returns the result of main") {
      val source = """
class Answer {
public:
  static def main(args: String[]): Int = 42
}
"""
      assertSuccess(42, runScript(source, "Answer.on"))
    }

    test("rejects a String where an Int is expected") {
      val codes = errorCodes("val x: Int = \"hello\"", "Wrong.on", 10)
      assert(codes.contains("E0000"), codes.toString())
    }
  }
}

new MyFeatureSpec().run()
```

컴파일러를 빌드한 다음 테스트를 실행합니다.

```bash
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/MyFeature_test.on
```

<!-- en: 9169eb11fc -->
### 컴파일러 디버깅하기

각 단계가 만든 결과를 살펴보세요.

| 명령 | 보여 주는 것 |
|---|---|
| `onionc --dump-ast file.on` | 구문 분석 직후의 트리 |
| `onionc --dump-typed-ast file.on` | 타입 검사 후 트리의 요약 |
| `onionc --profile-compile file.on` | 단계마다 걸린 시간 |
| `javap -c -p Name.class` | 바이트코드 |

코드가 `I0000`인 오류는 컴파일러의 버그입니다. 메시지에 실패한 단계의 이름이 나옵니다.

JVM 디버거를 연결할 수도 있습니다. 다음 명령은 포트 5005에서 연결을 기다립니다.

```bash
ONION_JAVA_OPTS=-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005 \
  target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 1079f1f0d1 -->
## 코드 구성

[컴파일러 구조](../reference/compiler-architecture.md)에서 단계를 하나씩 설명하고 각 단계의 파일을 알려 줍니다.

<!-- en: 966372983f -->
## 테스트 전략

테스트는 `onion.test.FunSuite`를 바탕으로 한 Onion 클래스입니다. `src/test/onion/src`의 도우미가 이를 확장합니다.

| 확장할 클래스 | 테스트 대상 |
|---|---|
| `ShellSuite` | 프로그램이 반환하는 값(`runScript`)이나 출력하는 내용(`captureScript`) |
| `CompilerSuite` | 진단 메시지: `errorCodes`, `errorMessages`, `errors` |
| `HintSuite` | 영어와 일본어 메시지에 있는 힌트 |
| `CliSuite` | 명령줄 도구 |
| `CorpusSuite` | `run/`, `docs/` 등 이 저장소의 파일 |

오류 메시지는 로캘을 따르며, CI는 영어와 일본어로 스위트를 실행합니다. 메시지 문구가 아니라 `E0000` 같은 오류 코드를 검사하세요.

전체 실행에서는 예제 프로그램과 문서의 예제도 컴파일합니다.

<!-- en: 060d66a4f3 -->
## 문서

<!-- en: db6d50f783 -->
### 코드 문서

공개된 Onion API에는 문서 주석을 다세요.

```onion
/** Return generated classes or diagnostics for the given files. */
def compile(fileNames: String[]): CompilationOutcome = compileDetailed(fileNames).toOutcome()
```

<!-- en: 0c598335f6 -->
### 사용자 문서

`docs/`의 페이지와 `docs/ja/`의 일본어 페이지를 같은 PR에서 바꾸세요. 도움이 되는 곳에는 코드 예제를 넣으세요. 테스트가 예제를 컴파일합니다.

<!-- en: 966f6ea5e7 -->
### 번역

영어와 일본어 페이지만 편집하고 다른 언어는 그대로 두세요. 다른 언어는 절 단위로 영어를 따라갑니다.

- 번역된 절에는 원본이 된 영어 텍스트가 표시되어 있습니다: `<!-- en: 0123456789 -->`.
- 영어 절이 바뀌면 사이트는 그 자리에 새 영어 텍스트를 보여 줍니다.
- 그래서 번역이 낡은 채로 보이는 일도, 여러분의 PR을 막는 일도 없습니다.

사이트 도구를 한 번 컴파일한 다음 `translate` 명령을 사용합니다.

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
alias site='java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main'
site translate                                # what is left to translate, by language
site translate es                             # put the new English text into the Spanish pages
site translate es guide/shapes.md             # start a new page
site build                                    # check and write the site
```

1. `translate`는 번역할 절마다 `todo`를 표시합니다: `<!-- en: 0123456789 todo -->`.
2. 표시 아래의 텍스트를 번역한 다음 `todo`라는 단어를 지웁니다. 표시의 나머지는 그대로 둡니다.
3. 코드, 링크, 제목 수준은 그대로 두세요. 코드의 주석은 번역해도 됩니다. 그 밖의 차이는 `site build`가 알려 줍니다.

**새 언어**에는 세 가지가 필요합니다. `docs/site.json`의 `translations`에 넣을 언어 코드, 언어 이름과 메뉴 문구와 페이지 제목을 담은 `docs/<code>/language.json`, 그리고 `docs/<code>/index.md`입니다.

<!-- en: 5eba3c031f -->
## 커밋과 Pull Request

커밋 이름을 짓는 방법, Pull Request에 필요한 것, 그 뒤의 과정은 [CONTRIBUTING.md](https://github.com/onion-lang/onion/blob/main/CONTRIBUTING.md)에 있습니다. 보안 문제는 이슈에 올리지 말고 [SECURITY.md](https://github.com/onion-lang/onion/blob/main/SECURITY.md)에 적힌 대로 알려 주세요.

<!-- en: fe87a5f758 -->
## 릴리스 절차

절차는 [RELEASING.md](../RELEASING.md)에 있습니다.

<!-- en: 28b031ee7a -->
## 다음 단계

- [소스에서 빌드하기](building.md) - 자세한 빌드 방법
- [컴파일러 구조](../reference/compiler-architecture.md) - 컴파일러의 내부
- [언어 명세](../reference/specification.md) - 언어의 세부 사항
