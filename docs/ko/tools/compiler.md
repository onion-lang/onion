<!-- en: 2c45f0b593 -->
# 컴파일러(onionc)

`onionc` 명령은 Onion 소스 파일을 JVM 클래스 파일로 컴파일합니다.

<!-- en: 27f0dd6101 -->
## 사용법

```bash
onionc [options] source files...
```

<!-- en: d3ad6f781e -->
## 옵션

<!-- en: 9c709abea3 -->
### `-classpath <classpath>`

컴파일할 때의 classpath를 설정합니다. 코드가 외부 Java 라이브러리나 이미 컴파일된 다른 Onion 클래스를 참조할 때 씁니다.

```bash
onionc -classpath lib/mylib.jar:lib/other.jar MyProgram.on
```

<!-- en: fd3f230e4a -->
### `-encoding <encoding>`

소스 파일의 문자 인코딩을 지정합니다. 모든 플랫폼과 JDK에서 기본값은 UTF-8입니다(일본어 Windows 로캘에서 플랫폼 기본값이 MS932인 JDK 17에서도 마찬가지입니다).

```bash
onionc -encoding UTF-8 MyProgram.on
```

<!-- en: 807e35d023 -->
### `-d <output directory>`

생성되는 클래스 파일의 출력 디렉터리를 설정합니다. 지정하지 않으면 현재 디렉터리에 씁니다.

```bash
onionc -d build/classes MyProgram.on
```

클래스 파일은 모듈 이름에 따라 배치됩니다.
- 유닉스 계열: `org/onion_lang/MyClass.class`
- Windows: `org\onion_lang\MyClass.class`

<!-- en: d78d211caf -->
### `-maxErrorReport <count>`

보고할 컴파일 오류의 수를 제한합니다. 오류가 많은 큰 프로젝트에서 유용합니다.

```bash
onionc -maxErrorReport 10 MyProgram.on
```

<!-- en: f3aebf03d5 -->
### `-super <super class>`

최상위 스크립트에서 합성되는 클래스가 확장할 클래스를 지정합니다. 소스에 명시적인 클래스 선언이 없을 때만 의미가 있습니다.

```bash
onionc -super java.lang.Object MyScript.on
```

<!-- en: 5c30ebce3c -->
### `--verbose`

컴파일하면서 각 단계(구문 분석, 재작성, 타입 검사, 코드 생성)에 걸린 시간을 보여 줍니다.

```bash
onionc --verbose MyProgram.on
```

<!-- en: 90b350455c -->
### `--dump-ast`

구문 분석한 AST를 stderr에 출력합니다. 문법과 구문 분석을 디버깅할 때 유용합니다.

```bash
onionc --dump-ast MyProgram.on
```

<!-- en: c919c4df01 -->
### `--dump-typed-ast`

타입이 붙은 AST의 요약(클래스, 필드, 메서드)을 stderr에 출력합니다.

```bash
onionc --dump-typed-ast MyProgram.on
```

<!-- en: 42853dd708 -->
### `--profile-compile`

단계별 시간, 소스 수, classpath 크기, 생성된 클래스 수를 담은 컴파일 프로파일을 출력합니다.

```bash
onionc --profile-compile MyProgram.on
```

<!-- en: 4640442a00 -->
### `--profile-format <text|json>`

컴파일 프로파일의 표시 형식을 고릅니다.

```bash
onionc --profile-compile --profile-format json MyProgram.on
```

<!-- en: 3bc02f59e2 -->
### `--profile-output <target>`

컴파일 프로파일을 `stderr`, `stdout` 또는 파일 경로에 씁니다.

```bash
onionc --profile-compile --profile-format json \
       --profile-output target/profile.json \
       MyProgram.on
```

<!-- en: 80d3dabfcc -->
### `--warn <off|on|error>`

경고 보고를 제어합니다. `error`는 경고를 컴파일 오류로 취급합니다.

```bash
onionc --warn error MyProgram.on
```

<!-- en: 5cc26906b7 -->
### `--Wno <codes>`

특정 종류의 경고를 코드나 이름으로 끕니다.

```bash
onionc --Wno W0001,unused-parameter MyProgram.on
```

모든 코드는 `W####` 형식이나 아래에 나오는 `--Wno` 이름으로 쓸 수 있습니다. 설명에 **(예약됨)** 이 있는 것은 컴파일러가 여기서 받아들이지만 실제로는 보고하지 않는 코드입니다. 아직 이를 찾아내는 처리가 없으므로 꺼도 아무 효과가 없습니다.

| 코드 | 이름 | 설명 |
|------|------|--------------|
| `W0001` | `unused-variable` | 쓰이지 않는 변수 |
| `W0002` | `unused-import` | 쓰이지 않는 임포트(예약됨) |
| `W0003` | `unreachable-code` | 도달할 수 없는 코드 |
| `W0004` | `deprecated`, `deprecated-feature` | 사용 중단된 기능(예약됨) |
| `W0005` | `shadowed-variable` | 가려진 변수 |
| `W0006` | `unused-parameter` | 쓰이지 않는 매개변수 |
| `W0007` | `empty-block` | 빈 블록(예약됨) |
| `W0008` | `redundant-cast` | 불필요한 캐스트(예약됨) |
| `W0009` | `possible-null-deref`, `null-deref` | 널 역참조 가능성(예약됨) |
| `W0010` | `unnecessary-conversion` | 불필요한 타입 변환(예약됨) |
| `W0011` | `unchecked-cast` | 검사되지 않는 캐스트: 실행 시점 검사로 타입 인수를 확인할 수 없는 캐스트 |
| `W0012` | `null-to-non-nullable` | 널 비허용 타입에 null 대입 |
| `W0013` | `suspicious-interpolation` | 의심스러운 문자열 보간 문법 |
| `W0014` | `discarded-toplevel` | main이 정의되어 있어 최상위 문장이 무시됨 |
| `W0015` | `platform-unboxing` | 박싱된 플랫폼 값이 널이 아닌 기본 타입으로 암묵적으로 언박싱됨 |
| `W0016` | `ineffective-tail-recursive` | `@TailRecursive` 애너테이션이 있지만 그 메서드나 상호 재귀 그룹을 최적화할 수 없음 |
| `W0017` | `malformed-effect-table` | 라이브러리 jar의 효과 표 형식이 잘못되어 무시됨 |
| `W0018` | `foreign-effect-entry` | 라이브러리 jar의 효과 표가 jar 밖의 클래스를 언급해 그 항목이 무시됨 |
| `W0019` | `discarded-builder-result` | 불변 빌더 메서드의 결과나 `xs.sort()`, `s.trim()` 같은 바뀐 사본을 버려서 호출에 효과가 없음 |
| `W0020` | `extension-method-shadowed` | 확장 메서드의 이름과 인수 개수가 기존 멤버와 똑같아 확장이 호출되지 않음 |
| `W0021` | `history-not-proved` | 메서드가 history를 깰 수 있음. 솔버가 반례를 찾음 |
| `W0022` | `shape-not-sampled` | Shape의 계약을 검사하지 못함: 값 타입의 표본을 만들 수 없음 |
| `W0023` | `predicate-not-run` | 빌드가 계약 술어나 Shape의 왕복 검사를 실행하지 않음: 외부 세계에 닿거나 제시간에 끝나지 않음 |
| `W0024` | `history-not-checked` | 메서드가 history에 나오는 필드에 쓰는데, 그 history가 여전히 성립하는지 어떤 검사로도 정하지 못함 |
| `W0025` | `override-breaks-contract` | 재정의가 상속한 계약을 깰 수 있음. 솔버가 반례를 찾음 |
| `W0026` | `contract-not-enforced` | 계약 절이 `--contracts runtime`에서 실행 시점에 강제되지 않음 |
| `W0028` | `ensures-not-proved` | 메서드가 자신의 `ensures`를 깰 수 있음. 솔버가 반례를 찾음 |
| `W0030` | `unmarked-nullable-overload` | `override`가 없는 메서드가 상속한 메서드와 `?`나 박싱만 다르므로 재정의가 아니라 오버로드임 |
| `W0031` | `unknown-import-package` | 와일드카드 임포트가 클래스가 없는 패키지를 가리킴 |
| `W0032` | `top-level-val-other-entry` | 더는 보고되지 않음: 최상위 `val`을 읽는 클래스는 이미 설정된 값을 봄 |
| `W0033` | `function-type-spelling` | 함수 타입이 `Function1[A, B]`로 쓰임. `A -> B`로 쓸 것(`onion migrate`가 고쳐 줌) |
| `W0034` | `split-by-pattern` | `split(".")`은 `.`을 정규식으로 읽음. `split(re"\.")`이라고 쓸 것 |
| `W0027` | `contract-trusted` | 검증되지 않은 계약에 의존함(`@Trusted`) |

<!-- en: e6b545160f -->
### `--contract-seed <n>` / `--contract-samples <n>`

매개변수가 있는 술어(`ensures result`를 쓴 `static def`)의 표본을 만드는 방법을 제어합니다. 실패한 표본은 그것을 만든 설정을 알려 주므로 실행을 똑같이 되풀이할 수 있습니다. 표본 수를 늘리면 탐색 범위가 넓어집니다.

```bash
onionc --contract-samples 500 MyProgram.on
onionc --contract-seed 7 MyProgram.on
```

<!-- en: a118d76069 -->
### `--contracts <off|check|runtime>`

계약 절(메서드의 `requires`와 `ensures`, 클래스의 `invariant`와 `history`)을 받아들이고 정적으로 검사합니다. 미리 보기 기능입니다(RFC #2557). 기본값은 `check`입니다. `--contracts off`에서는 계약 절이 이 플래그를 알려 주는 오류가 되므로, 계약이 조용히 무시되는 일은 없습니다.

`check`는 절의 타입을 검사하고 정적 검사를 실행합니다. **프로그램을 실행할 때는 아무것도 강제하지 않습니다.** `runtime`은 여기에 더해 각 `requires` 절에 가드를 둡니다. 절이 거짓이면 메서드는 본문을 실행하기 전에 절과 메서드를 메시지에 담아 `onion.ContractViolation`(`AssertionError`의 일종)을 던집니다. `ensures`, `invariant`, `history`의 가드는 아직 없습니다. `verify`(증명)는 예약된 이름이며, 실제로 무언가를 검사하게 될 때까지 명령줄이 거부합니다.

```bash
onionc --contracts check MyProgram.on
```

<!-- en: f1e7ca0739 -->
### `--effects`

컴파일된 메서드마다 추론된 효과 집합(`read write net exec env clock rand console unknown`, 비어 있으면 순수)을 stderr에 출력합니다.

```bash
onionc --effects MyProgram.on
```

<!-- en: 773f227052 -->
### `-g:none`

지역 변수의 이름을 클래스 파일에서 빼서 파일을 작게 만듭니다. 디버거로 소스를 한 단계씩 실행할 수는 있지만 변수는 보이지 않습니다.

```bash
onionc -g:none MyProgram.on
```

<!-- en: ce5269c1b7 -->
### `--print-classpath`

컴파일된 클래스를 실행할 때 쓸 classpath를 출력하고, 아무것도 컴파일하지 않고 끝냅니다. 이 한 줄은 stdout에 나오며, 플랫폼의 경로 구분자(`:`, Windows에서는 `;`)로 나뉘고, 다음 순서로 각 항목을 한 번씩 담습니다.

1. 출력 디렉터리: `-d`의 값, 없으면 `.`. `onionc`가 클래스를 쓰는 곳입니다.
2. `-classpath`를 주었다면 그 항목들
3. 주어진 파일의 `//> using dep` 지시어로 얻은 jar. 전이 의존성을 포함합니다(아래 "의존성" 참고).

지시어는 컴파일할 때와 똑같이, 같은 캐시를 통해 해석하므로 나중에 추가 비용이 들지 않습니다. 다운로드 진행 상황과 오류는 stderr에 나옵니다. 지시어 형식이 잘못되었거나 파일을 읽을 수 없으면 classpath를 출력하지 않고 0이 아닌 코드로 끝냅니다.

```bash
onionc -d out Main.on
java -cp "$(onionc --print-classpath -d out Main.on)" Main
```

<!-- en: 214334d3e4 -->
## 의존성(`//> using dep`)

`onionc`는 컴파일하는 파일의 `//> using dep`와 `//> using repository` 지시어를 [스크립트 실행기](script-runner.md)와 똑같이 읽습니다. 구문 분석기, 정확한 버전 규칙, 의존성 해석, classpath 캐시가 모두 같습니다. 얻은 jar는 전이 의존성까지 포함해 `-classpath` 항목 뒤에 컴파일 classpath로 들어갑니다.

```onion
//> using dep "com.google.code.gson:gson:2.11.0"

import { com.google.gson.Gson }

class ToJson {
public:
  static def of(value: Object): String { return new Gson().toJson(value) }
}
```

```bash
onionc -d out ToJson.on
```

여러 파일을 함께 컴파일하면 지시어를 **합칩니다**. 어느 한 파일이 선언한 라이브러리는 모든 파일의 classpath에 들어가고, 저장소는 파일과 줄에 나온 순서대로 찾습니다. 같은 모듈의 두 버전은 선언이 한 파일에 있든 두 파일에 있든 오류이며, 오류는 두 파일을 알려 줍니다. 지시어에 오류가 있으면 `onionc`는 아무것도 컴파일하지 않고 멈춥니다.

`onionc`는 컴파일만 합니다. 클래스를 실행하려면 `java`의 classpath에도 같은 jar가 있어야 합니다. [`--print-classpath`](#--print-classpath)가 그 classpath를 출력합니다. [프로젝트](project-cli.md)(`onion run`)나 스크립트 실행기는 알아서 넣어 줍니다.

<!-- en: 0d19ab4631 -->
## 예제

<!-- en: 05cbdf832f -->
### 기본 컴파일

파일 하나를 컴파일합니다.

```bash
onionc Hello.on
```

클래스 파일은 현재 디렉터리에 만들어집니다. `class Hello`를 선언한 파일은 `Hello.class`가 되고, 자체 문장이 있는 파일은 `HelloMain.class`가 됩니다.

<!-- en: e97095ba33 -->
### 여러 파일

여러 소스 파일을 컴파일합니다.

```bash
onionc Person.on Employee.on Manager.on
```

<!-- en: 9d0fb69d31 -->
### 출력 디렉터리 지정

출력을 정리합니다.

```bash
onionc -d out/classes src/Main.on src/Utils.on
```

클래스 파일은 `out/classes/`에 만들어집니다.

<!-- en: d481e44220 -->
### classpath 지정

외부 라이브러리를 참조합니다.

```bash
onionc -classpath lib/gson-2.8.jar:lib/commons-lang.jar \
       src/JsonParser.on
```

<!-- en: 769828c3cc -->
### 완성 예제

```bash
onionc \
  -d build/classes \
  -classpath lib/external.jar \
  -encoding UTF-8 \
  -maxErrorReport 20 \
  src/*.on
```

<!-- en: 32e8559e3a -->
## 컴파일한 프로그램 실행하기

컴파일한 뒤 Java로 실행합니다. 프로그램에는 `onion.jar`가 필요하며, Onion을 설치한 디렉터리에 있습니다. Windows에서는 `:` 대신 `;`을 쓰세요.

```bash
# Compile
onionc -d build Main.on

# Run with Java
java -cp "/path/to/onion.jar:build" Main
```

`java -jar`로 실행되는 JAR 하나를 나누어 주려면 [프로젝트](project-cli.md)를 만들고 `onion package`를 쓰세요. 라이브러리와 Onion 런타임이 JAR에 함께 들어갑니다.

<!-- en: b44dc46271 -->
## 모듈 구성

Onion은 Java와 비슷한 모듈 이름(패키지)을 씁니다.

**MyClass.on:**
```onion
module com.example.myapp

class MyClass {
  public:
    static def main(args: String[]): void {
      println("Hello")
    }
}
```

컴파일:
```bash
onionc -d build MyClass.on
```

출력:
```
build/com/example/myapp/MyClass.class
```

실행:
```bash
java -cp "/path/to/onion.jar:build" com.example.myapp.MyClass
```

<!-- en: 83f09968e4 -->
## 컴파일 오류

오류마다 파일, 줄과 열, 코드, 소스의 해당 줄이 나옵니다. 힌트가 붙는 경우도 많습니다.

```text
$ onionc BadProgram.on
BadProgram.on:5:18: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  5 |     val n: Int = "a"
    |                  ~~~
BadProgram.on:6:13: [E0002] local variable count is not found.
  hint: `count` is a function. Call it with its arguments, or use it where a function type is written: `val f: A -> B = count`, `xs.map(count)`.
  6 |     println(count)
    |             ~~~~~
BadProgram.on:7:13: [E0005] a method applicable for P.getValue() is not found. Check spelling and argument types.
  7 |     new P().getValue()
    |             ~~~~~~~~~~
3 errors. Start with the first one.
```

`onion explain E0000`은 코드를 예제와 함께 설명합니다. [오류 코드](../reference/error-codes.md)도 참고하세요.

<!-- en: 6ee4e3b64f -->
## 증분 컴파일

`onionc`는 매번 지정한 파일을 모두 컴파일합니다. 큰 프로젝트라면 다음을 고려하세요.

1. [프로젝트](project-cli.md)로 만들기: `onion build`가 소스와 라이브러리를 알아서 찾습니다
2. 부분별로 따로 컴파일하기([아래에서 설명](#separate-compilation-and-linking))

<!-- en: 872cba92fc -->
## 빌드 도구와 통합

<!-- en: 3d5bf82102 -->
### Makefile 예제

```makefile
SRC_DIR = src
OUT_DIR = build/classes
SOURCES = $(wildcard $(SRC_DIR)/*.on)

all: compile

compile:
	mkdir -p $(OUT_DIR)
	onionc -d $(OUT_DIR) $(SOURCES)

clean:
	rm -rf $(OUT_DIR)

run: compile
	java -cp "/path/to/onion.jar:$(OUT_DIR)" Main
```

<!-- en: de0889b17a -->
### 셸 스크립트 예제

```bash
#!/bin/bash

SRC_DIR="src"
OUT_DIR="build/classes"
LIBRARY="lib/gson-2.11.0.jar"
ONION_JAR="/path/to/onion.jar"

mkdir -p "$OUT_DIR"

echo "Compiling Onion sources..."
onionc -d "$OUT_DIR" -classpath "$LIBRARY" "$SRC_DIR"/*.on

if [ $? -eq 0 ]; then
    echo "Compilation successful"
    echo "Running program..."
    java -cp "$ONION_JAR:$OUT_DIR:$LIBRARY" Main
else
    echo "Compilation failed"
    exit 1
fi
```

<!-- en: fded8ae9ad -->
## 컴파일러 출력

<!-- en: 90080937b7 -->
### 컴파일 성공

보통 아무 출력이 없으면 성공입니다.

```bash
$ onionc Hello.on
$ ls
HelloMain.class  Hello.on
```

<!-- en: def7f6bd54 -->
### 컴파일 오류

오류와 경고는 표준 오류에 나오고 종료 코드는 0이 아닙니다. 오류가 있으면 클래스 파일을 쓰지 않습니다.

<!-- en: c7a3b6f9d1 -->
## 분리 컴파일과 링크

Onion의 단위는 따로 컴파일하고 로드할 때 classpath를 통해 링크할 수 있습니다. 모든 소스를 `onionc` 한 번에 넘길 필요가 없습니다. 라이브러리를 먼저 컴파일한 다음, 만들어진 `.class` 파일을 대상으로 클라이언트를 컴파일하세요.

먼저 라이브러리를 컴파일합니다.

```onion
// greeter/Greeter.on
class Greeter {
public:
  def this {}
  def greet(name: String): String = "Hello, " + name
}
```

```bash
onionc -d out/lib greeter/Greeter.on
```

그런 다음 라이브러리의 출력을 classpath에 두고 클라이언트를 컴파일합니다.

```onion
// app/Main.on
class Main {
public:
  static def main(args: String[]): void {
    IO::println((new Greeter()).greet("Onion"))
  }
}
```

```bash
onionc -d out/app -classpath out/lib app/Main.on
```

링크는 JVM이 합니다. 모든 출력 디렉터리(그리고 런타임인 `onion.jar`)를 classpath에 두고 실행하세요.

```bash
java -cp onion.jar:out/lib:out/app Main   # prints: Hello, Onion
```

클래스, 인터페이스, 레코드, 열거형, 상속, 정적 멤버 **그리고 제네릭 타입** 모두 단위의 경계를 넘을 수 있습니다. `onionc`가 JVM 제네릭 시그니처를 `.class` 파일에 쓰므로 제네릭 타입은 타입 매개변수를 유지합니다.

```bash
onionc -d out/lib Container.on            # class Container[T]
onionc -d out/app -classpath out/lib App.on   # new Container[String](x) resolves
```

단위는 의존 순서대로 컴파일하세요(참조하는 단위를 먼저 컴파일해야 합니다). 증분 빌드 캐시는 없으므로, 어떤 단위의 공개 API가 바뀌면 그것에 의존하는 단위를 다시 컴파일하세요.

<!-- en: 5ad690b57d -->
## 다음 단계

- [스크립트 실행기](script-runner.md) - Onion 스크립트 바로 실행하기
- [REPL](repl.md) - 대화형 프로그래밍
- [소스에서 빌드하기](../contributing/building.md) - 컴파일러 빌드하기
