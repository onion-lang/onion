<!-- en: b887ec83ad -->
# 컴파일러 구조

Onion 컴파일러는 일곱 단계를 거쳐 `.on` 파일을 JVM 바이트코드로 바꿉니다. 컴파일러도 Onion으로 작성되어 있습니다.

<!-- en: c2585966fd -->
## 개요

```
.on files
    ↓
[1] Parsing                      → untyped AST
    ↓
[2] Rewriting                    → simpler untyped AST
    ↓
[3] Typing                       → typed AST
    ↓
[4] TailCallOptimization         → typed AST
    ↓
[5] MutualRecursionOptimization  → typed AST
    ↓
[6] BytecodeGeneration           → class files
    ↓
[7] ContractChecks
```

`pipeline/PipelineRunner.on`이 단계를 차례로 실행합니다. 어떤 단계가 오류를 찾으면 컴파일이 멈춥니다. 단계가 비정상 종료하면 그 단계의 이름과 함께 `I0000`으로 보고됩니다.

단계마다 걸리는 시간을 보려면 `--profile-compile`을 붙여 컴파일하세요.

<!-- en: 88821731d4 -->
## 소스의 위치

컴파일러는 두 트리로 나뉘어 있습니다. [빌드](../contributing/building.md#how-the-build-works)가 하나를 다른 하나보다 먼저 컴파일하기 때문입니다.

| 트리 | 들어 있는 것 |
|---|---|
| `src/main/onion/onion/compiler/` | 스캐너, 두 가지 구문 트리, 클래스 조회, 오류 값 |
| `src/main/onion-late/onion/compiler/` | 단계 자체 |

아래의 경로는 둘 중 한 트리의 `onion/compiler/`에서 시작합니다.

<!-- en: 9fd482972c -->
## 1단계: 구문 분석

파서는 손으로 작성한 재귀 하강 파서입니다. `parser/OnionScanner.on`의 토큰을 읽어, `AST.on`에 정의된 타입 없는 AST를 만듭니다.

문법은 `parser/`의 여러 파일에 나뉘어 있습니다.

| 파일 | 분석하는 것 |
|---|---|
| `TypeParser.on` | 타입과 매개변수 |
| `LiteralParser.on` | 숫자와 문자열 |
| `ExpressionParser.on` | 연산자, 호출, 람다 |
| `StatementParser.on` | 블록, 제어 흐름, 패턴 |
| `DeclarationParser.on` | 함수, 타입, 멤버 |
| `OnionFastParser.on` | 파일 전체와 가져오기 |

파서가 실패하면 `OnionSourceParsing.on`이 복구 모드로 다시 실행합니다. 이때 첫 번째 오류만이 아니라 여러 구문 오류를 모읍니다.

<!-- en: 9676dbb48f -->
## 2단계: 재작성

`rewrite/OnionRewriting.on`은 아직 타입을 모르는 상태에서 편리한 구문을 더 단순한 구문으로 바꿉니다.

| 작성한 것 | 변환하는 파일 |
|---|---|
| 매개변수가 있는 `main`, `tool` | `CommandLineRewriting.on` |
| `from re"..."`, `derive!`, `shape` | `RecordRewriting.on` |
| `do[M] { ... }` | `DoRewriting.on` |
| trait 인스턴스 | `TraitRewriting.on` |
| `case`가 있는 `enum` | `AdtEnumLowering.on` |

<!-- en: 5f9abc45ca -->
## 3단계: 타입 검사

`typing/TypingRun.on`은 모든 파일을 네 번 훑습니다.

1. `OnionHeaderPass.on`은 클래스, 인터페이스, 레코드, 열거형, 별칭을 등록합니다.
2. `OnionOutlinePass.on`은 멤버, 상위 타입, 타입 매개변수를 해석합니다.
3. `TypingBodyPass.on`은 메서드와 생성자의 본문을 검사하고 타입을 추론합니다.
4. `OnionDuplicationPass.on`은 중복된 멤버와, 타입 소거로 같아지는 메서드를 찾습니다.

그다음 효과와 계약을 검사합니다. 결과는 `TypedAST.on`에 정의된 타입 있는 AST입니다. 모든 식에 타입이 있고, 모든 이름이 자기가 뜻하는 것을 가리킵니다.

`typing/`에서 알아 둘 파일은 다음과 같습니다.

| 파일 | 하는 일 |
|---|---|
| `OnionExpressionDispatch.on` | 식의 종류마다 타입을 정하는 코드로 보냅니다 |
| `OnionNameResolution.on` | 이름이 뜻하는 타입을 찾습니다 |
| `MethodResolution.on` | 오버로드 가운데 하나를 고릅니다 |
| `GenericMethodTypeArguments.on` | 호출의 타입 인수를 추론합니다 |
| `OnionMethodCalls.on` | 메서드 호출의 타입을 정합니다 |

클래스는 `ClassTable.on`으로, 지역 변수는 `LocalContext.on`으로 찾습니다.

<!-- en: 67be83bc16 -->
## 4단계: 꼬리 호출 최적화

`optimization/OnionTailCallOptimization.on`은 꼬리 위치에서 자기 자신을 호출하는 메서드를 루프로 바꿉니다. 아무것도 재정의할 수 없는 메서드여야 합니다. private, static, final이거나, 확장할 수 없는 클래스의 메서드입니다.

<!-- en: 2afd6b3975 -->
## 5단계: 상호 재귀 최적화

`optimization/OnionMutualRecursionOptimization.on`은 서로를 호출하는 `@TailRecursive` 메서드 묶음을 루프 하나로 바꿉니다. 조건에 맞지 않는 묶음에는 `W0016` 경고를 냅니다.

<!-- en: 1b7f753a7e -->
## 6단계: 코드 생성

`backend/asm/OnionCodeGeneration.on`은 [ASM](https://asm.ow2.io/) 라이브러리로 클래스 파일을 씁니다. 클래스 파일은 Java 17 이상에서 실행됩니다.

| `backend/asm/`의 파일 | 하는 일 |
|---|---|
| `OnionCodeVisitor.on` | 타입 있는 AST의 각 노드를 그것을 출력하는 코드로 보냅니다 |
| `MethodEmitter.on` | 메서드를 씁니다 |
| `OnionLocalSlots.on` | 지역 변수에 슬롯을 배정합니다 |
| `AsmUtil.on` | Onion 타입을 JVM 타입에 대응시킵니다 |

<!-- en: 4a30e2176c -->
## 7단계: 계약 검사

`verification/OnionContractChecks.on`은 방금 컴파일한 프로그램의 일부를 실행합니다.

- `history` 절에 대한 반례
- `ensures result`가 있는 술어(표본 값으로 실행)
- 각 `Shape`: 출력한 것을 다시 읽으면 같은 값이어야 합니다

외부에 효과를 미치지 않는 코드만 실행합니다.

<!-- en: 162a4d4b9f -->
## 결과와 오류

도구는 `OnionCompiler.on`을 통해 컴파일러를 사용합니다. `compile`은 `CompilationOutcome`을 반환합니다.

- `Success(classes)`: 메모리에 있는 클래스 파일
- `Failure(errors)`: `CompileError`의 리스트

`compileDetailed`는 경고, 시간, 트리도 줍니다.

`CompilationReporter.on`은 오류를 코드와 위치, 그리고 많은 경우 힌트와 함께 출력합니다.

```
Wrong.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "hello"
    |              ~~~~~~~
1 error to fix.
```

[오류 코드](error-codes.md)에서 모든 코드를 설명합니다.

<!-- en: dc785b21c2 -->
## 도구

명령들은 같은 컴파일러를 함께 씁니다. 진입점은 `src/main/onion-late/onion/tools/`에 있습니다.

| 명령 | 파일 |
|---|---|
| `onionc` | `OnionCompilerFrontend.on` |
| `onion` | `OnionShell.on`. 스크립트는 `OnionScriptRunner.on`을 통해 실행합니다 |
| `onion repl` | `Repl.on` |

`onion`은 스크립트의 클래스를 메모리에 두고 `OnionClassLoader.on`으로 불러옵니다.

<!-- en: dbdbc5822d -->
## 셀프 호스팅

자기 언어로 작성된 컴파일러를 시작하려면 자신의 이전 사본이 필요합니다. 그 사본이 시드 `bootstrap/seed/onion-seed.jar`입니다. `./build.on test-bootstrap`은 새 컴파일러가 자신의 클래스 파일을 바이트 단위로 재현하는지 검사합니다.

<!-- en: 83ffe8871c -->
## 다음 단계

- [언어 명세](specification.md) - 언어의 세부 사항
- [소스에서 빌드하기](../contributing/building.md) - 컴파일러 빌드하기
- [개발 가이드](../contributing/development.md) - 컴파일러 바꾸기
