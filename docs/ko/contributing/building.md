<!-- en: 5688e59e83 -->
# 소스에서 빌드하기

Git과 JDK 17 이상이 필요합니다. 그 밖에 설치할 것은 없습니다.

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
./build.on build
target/standalone/dist/bin/onion run/Hello.on
```

빌드는 Onion 스크립트인 `build.on`입니다. 저장소에 들어 있는 시드 컴파일러 `bootstrap/seed/onion-seed.jar`가 이 스크립트를 실행합니다.

Windows에서는 Java로 시작합니다.

```powershell
java -jar bootstrap/seed/onion-seed.jar build.on build
target\standalone\dist\bin\onion.bat run\Hello.on
```

<!-- en: bd7e1c7cac -->
## 작업

체크아웃의 루트에서 `./build.on <task>`를 실행합니다.

| 작업 | 하는 일 | `target/standalone/`에 생기는 결과 |
|---|---|---|
| `build` | 컴파일러, 라이브러리, 도구를 빌드합니다 | `dist/onion.jar`, `dist/lib/`, `dist/bin/` |
| `test` | `test-onion`, `test-llm`, `test-scripts`를 실행합니다 | `onion-tests.xml`, `llm-tests.xml` |
| `test-onion` | 컴파일러, 라이브러리, 도구를 테스트합니다 | `onion-tests.xml` |
| `test-bootstrap` | 컴파일러가 자기 자신을 바이트 단위로 재현하는지만 검사합니다. `test-onion`에 포함되어 있습니다 |  |
| `test-llm` | [LLM 배터리](../batteries/llm.md)를 빌드하고 테스트합니다 | `onion-llm.jar`, `llm-tests.xml` |
| `test-scripts` | 저장소의 스크립트를 테스트하고 이 사이트를 빌드합니다 |  |
| `assembly` | 컴파일러와 의존 라이브러리를 JAR 하나로 묶습니다 | `onion-assembly.jar` |
| `dist` | 배포판을 묶습니다 | `onion-dist.zip` |
| `maven` | 릴리스가 Maven Central에 올리는 파일을 준비합니다 | `maven/` |
| `release` | `test`, `assembly`, `dist`를 함께 실행합니다 | `maven/`을 제외한 위의 모든 것 |
| `update-seed` | 시드를 방금 빌드한 컴파일러로 바꿉니다 | `bootstrap/seed/onion-seed.jar` |

빌드에는 약 15초가 걸립니다. 전체 테스트에는 4코어에서 약 8분이 걸립니다.

| 옵션 | 의미 |
|---|---|
| `--language en` 또는 `--language ja` | 테스트를 실행할 로캘입니다. 기본값은 컴퓨터의 로캘입니다 |
| `--offline` | 없는 의존 라이브러리를 내려받지 않고 실패합니다 |
| `--with-maven` | `test`와 함께 쓰면 `maven`이 하는 일도 합니다 |
| `--version X.Y.Z` | `maven`이 기록하는 버전입니다. 기본값은 `0.0.0-local`입니다 |

첫 빌드는 Maven Central에서 의존 라이브러리를 내려받습니다. `project/dependencies.lock`이 각각을 체크섬으로 고정합니다.

모든 빌드는 소스에서 시작하므로 정리할 것이 없습니다. `target`을 지우면 내려받은 의존 라이브러리를 포함해 모든 출력이 사라집니다.

<!-- en: c7fed0a915 -->
## 빌드의 동작 방식

1. 시드가 `src/main/onion`을 컴파일합니다.
2. 시드가 그 클래스들을 참조해 `src/main/onion-late`를 컴파일합니다.
3. 새 컴파일러가 두 트리를 다시 컴파일합니다. 결과물에는 이 클래스들만 들어갑니다.

두 Onion 트리에는 시드가 이해하는 구문만 써야 합니다. 순서는 [`src/main/onion/README.md`](https://github.com/onion-lang/onion/blob/main/src/main/onion/README.md)에서 설명합니다.

<!-- en: df42b71eff -->
## 결과 사용하기

`target/standalone/dist`는 그대로 쓸 수 있는 설치본입니다.

```bash
export PATH="$PWD/target/standalone/dist/bin:$PATH"
onion run/Hello.on           # run a script
onionc -d /tmp run/Hello.on  # compile to class files
onion repl                   # start the REPL
```

`onion-assembly.jar`는 단독으로 실행됩니다. `java -jar`는 컴파일러 `onionc`를 시작합니다. 스크립트를 실행하려면 진입점을 지정합니다.

```bash
./build.on assembly
java -jar target/standalone/onion-assembly.jar -d /tmp run/Hello.on
java -cp target/standalone/onion-assembly.jar onion.tools.OnionCli run/Hello.on
```

<!-- en: fc4b6fa5ef -->
## 테스트 스위트 하나만 실행하기 {#one-suite}

먼저 빌드합니다. 그다음 공통 테스트 도우미를 한 번 컴파일하면, 어떤 테스트 파일이든 스크립트로 실행할 수 있습니다.

```bash
./build.on build
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/HelloWorld_test.on
```

- `src/test/onion`에서 실행하세요. 테스트는 그곳을 기준으로 저장소를 찾습니다.
- 컴파일러를 바꾼 뒤에는 루트에서 `./build.on build`를 다시 실행하세요.
- 일본어 로캘로 실행하려면 `ONION_JAVA_OPTS=-Duser.language=ja`를 설정하세요.
- `Db_test.on`에는 H2 데이터베이스 드라이버도 필요합니다. `./build.on test-onion`이 `target/standalone/dependencies`에 내려받는 `h2-*.jar`를 `CLASSPATH`에 설정하세요.

<!-- en: 6e1d173384 -->
## 벤치마크

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner
```

보고서는 `target/readiness/benchmark-v3.json`에 저장됩니다. 벤치마크가 동작하는지만 빨리 확인하려면 가장 작은 설정을 쓰세요.

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner --warmups 0 --iterations 1
```

측정하는 항목은 다음과 같습니다.

- 예열된 JVM에서 `run/Hello.on`, `run/TodoManager.on`, `run/StatsApp.on`을 컴파일하기
- JVM의 시작과 종료를 포함한 새 `onion run/Hello.on` 프로세스
- 계속 커지는 REPL 세션 하나에 입력하기
- `benchmarks/fixtures/automation-project/`에 있는 파일 20개를 함께 컴파일하기

각각 25번 측정하며 제한 시간은 30초입니다. 예열은 새 프로세스가 3번, 나머지가 8번입니다. `--warmups N`은 모든 항목의 횟수를 바꿉니다. 보고서에는 측정한 시간 그대로의 값, 중앙값, p95, 측정할 때의 설정과 컴퓨터 정보가 남습니다.

다음 한계는 첫 번째 실용화 이정표입니다.

| 측정 항목 | 중앙값 | p95 |
|---|---:|---:|
| 새 `onion Hello.on` 프로세스 | 1.5 s | 2.5 s |
| `Hello.on` 컴파일(예열됨) | 150 ms | 300 ms |
| `StatsApp.on` 컴파일(예열됨) | 750 ms | 1.2 s |
| REPL의 다음 입력 | 100 ms | 250 ms |
| 파일 20개, 약 2,000줄인 프로젝트 | 2.0 s | 3.0 s |

이 한계는 기준 컴퓨터에서만 적용됩니다. 조건은 Ubuntu 24.04 x86-64, Eclipse Adoptium Temurin JDK 21, 프로세서 2개, 메모리 4 GiB, 최대 힙 2 GiB, G1입니다. 그곳에서는 결과가 한계를 넘으면 벤치마크가 실패합니다. 다른 곳에서는 보고서에 `informational`이라고 표시됩니다.

컴파일 한 번의 시간이 어디에 쓰이는지 보려면 `--profile-compile`을 쓰세요.

```bash
target/standalone/dist/bin/onionc -d /tmp --profile-compile run/Hello.on
```

`benchmarks/runtime/Idioms.on`은 생성된 코드를 측정합니다. 자연스러운 작성 방식을 손으로 쓴 루프와 비교하며, 비율이 1에 가까우면 자연스러운 방식에 추가 비용이 없다는 뜻입니다.

```bash
target/standalone/dist/bin/onion benchmarks/runtime/Idioms.on
```

웹 서버에는 nginx와 속도를 비교하고 몇 시간 동안 부하를 거는 전용 스크립트가 있습니다. [benchmarks/server](https://github.com/onion-lang/onion/blob/main/benchmarks/server/README.md)를 참고하세요.

[benchmarks/languages](https://github.com/onion-lang/onion/blob/main/benchmarks/languages/README.md)는 작은 프로그램을 Go와 Rust로 쓴 같은 프로그램과 비교합니다.

<!-- en: b0d46fb087 -->
## 문제 해결

| 메시지 | 해결 방법 |
|---|---|
| `run this from the root of the checkout` | `build.on`이 있는 디렉터리로 `cd`합니다 |
| `Missing offline dependency` | `--offline` 없이 한 번 실행합니다 |
| `HTTP 429 fetching ...` | Maven Central이 여러분의 주소를 제한하고 있습니다. 나중에 다시 시도하세요 |
| `Unexpected contents: ...` | 메시지에 나온 파일을 지우고 다시 빌드합니다 |
| `UnsupportedClassVersionError` | `java -version`에 17보다 오래된 JDK가 나옵니다. macOS에서는 `export JAVA_HOME=$(/usr/libexec/java_home -v 17)`을 실행합니다 |

<!-- en: ec0a5212cc -->
## 다음 단계

- [개발 가이드](development.md) - Onion에 기여하기
- [컴파일러 구조](../reference/compiler-architecture.md) - 내부 구조
- [테스트](development.md#testing-strategy) - 테스트 작성하기
