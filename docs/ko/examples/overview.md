<!-- en: 69d107ead3 -->
# 예제 개요

이 장은 여러 언어 기능과 프로그래밍 패턴을 보여 주는 실용적인 Onion 프로그램 예제를 제공합니다.

<!-- en: 2a2ceffcb7 -->
## 예제 프로그램

모든 예제는 Onion 저장소의 `run/` 디렉터리에 있습니다.

<!-- en: 19d2911712 -->
### 기본 프로그램

- [Hello World](basic.md#hello-world) - 간단한 출력
- [배열](basic.md#arrays) - 배열 다루기
- [사용자 입력](basic.md#user-input) - 입력 읽기

<!-- en: 08d4ee40f5 -->
### 객체 지향 예제

- [클래스와 객체](oop.md#classes-and-objects) - 객체 지향의 기본
- [상속](oop.md#inheritance) - 클래스 확장
- [인터페이스](oop.md#interfaces) - 인터페이스 구현

<!-- en: 84f18d4ab0 -->
### 함수형 프로그래밍

- [람다 표현식](functional.md#lambda-expressions) - 익명 함수
- [클로저](functional.md#closures) - 변수 캡처
- [재귀](functional.md#recursion) - 재귀 알고리즘

<!-- en: 27c761c8b3 -->
### 실용적인 사용 사례

- [스크립팅과 CLI](scripting.md) - 명령줄 인수, 프로세스 실행, 파일 입출력
- [JSON과 HTTP](json-http.md) - JSON/YAML 해석, HTTP 클라이언트 기초
- [비동기와 동시성](async.md) - Future, 비동기 조합, do 표기법
- [오류 처리](error-handling.md) - Option, Result, 검증 패턴

<!-- en: cc749e2e5d -->
## 예제 실행하기

<!-- en: 428f5d09ae -->
### 스크립트 실행기 사용하기

```bash
cd run
onion Hello.on
```

<!-- en: 17daae6b3b -->
### 컴파일해서 실행하기

```bash
onionc Hello.on
java -cp "/path/to/onion.jar:." HelloMain
```

`Hello.on`의 문장들은 `HelloMain` 클래스가 됩니다. `onion.jar`는 Onion을 설치한 디렉터리에 있습니다. Windows에서는 `:` 대신 `;`을 쓰세요.

<!-- en: 1a6edeabfd -->
## 예제 목록

| 파일 | 설명 | 다루는 주제 |
|------|-------------|----------------|
| `Hello.on` | Hello World | 기본 입출력 |
| `Array.on` | 배열 연산 | 배열, 반복문 |
| `StringCat.on` | 문자열 연결 | 문자열, 배열 |
| `ReadLine.on` | 사용자 입력 | 입출력, 문자열 |
| `List.on` | 동적 리스트 | ArrayList, `<<` 연산자 |
| `Foreach.on` | foreach 반복문 | 반복, 컬렉션 |
| `Match.on` | 패턴 매칭 | `match` 식 |
| `LineFilter.on` | 람다로 거르기 | 람다, 클로저 |
| `LineCounter.on` | 파일 처리 | 재귀, 입출력 |
| `Factorial.on` | 재귀 | 재귀 함수 |
| `Primes.on` | 에라토스테네스의 체와 소인수분해 | 불리언 배열, for/while 반복문 |
| `Delegation.on` | 위임 패턴 | 인터페이스, forward |
| `Calculator.on` | GUI 계산기 | Swing, 이벤트 처리 |
| `Bean.on` | JavaBean 패턴 | 직렬화, getter/setter |
| `OrderReport.on` | 더 큰 데이터 파이프라인 | 레코드, 열거형, 컬렉션 파이프라인 |
| `DeptReport.on` | CSV 그룹화·집계 파이프라인 | Csv, 레코드, `groupBy`, Stats |
| `ExprEval.on` | 식 계산기 | 인터페이스, 다형성 |
| `AdtExpr.on` | ADT 열거형으로 만든 식 계산기 | `enum`의 `case`, `match`, 완전성 검사 |
| `StatsApp.on` | 통계 처리 | 제네릭, 확장 메서드 |
| `TodoManager.on` | 작업 관리자 | 레코드, 열거형, 확장 메서드 |
| `ShapeProcessor.on` | 기하 도형 | 상속, 확장 메서드 |
| `TextAnalyzer.on` | 텍스트 통계 | String/List 확장 메서드 |
| `WordStats.on` | 단어 빈도 통계 | 문자열, `countBy`, 레코드 |
| `LogSummary.on` | shape에서 출발하는 로그 분석 | `record ... from re"..."`, `countBy` |
| `ConfigApp.on` | CLI와 설정 파일 | Args, YAML, `derive!(Yaml)` |
| `JsonApiClient.on` | JSON과 HTTP 클라이언트 | Http, Json, 레코드 |
| `AsyncDownloader.on` | 동시에 실행되는 Future | Future, do 표기법 |
| `ShellPipeline.on` | 셸 프로세스 파이프라인 | Proc, 파일 입출력 |
| `ResultValidation.on` | 오류를 알려 주는 검증 | Option, Result |
| `StaticImports.on` | 정적 메서드 임포트 | `import { Class::method }` |
| `UnitConverter.on` | CLI 단위 변환기 | 확장 메서드, Args |
| `SetOperations.on` | 집합 연산 | `Set`의 메서드(합집합, 교집합, 차집합) |
| `PrimitivePredicate.on` | 기본 타입 술어로 거르기 | `java.util.function.Predicate[Int]`, `removeIf` |
| `PrimitiveFunctionalInterfaces.on` | 기본 타입을 쓰는 Java 함수형 인터페이스 | 기본 타입 인수를 가진 `Predicate`, `Supplier`, `Function` |
| `SortWithPrimitiveComparator.on` | 기본 타입 비교자로 정렬하기 | `java.util.Comparator[Int]`, 기본 타입 람다의 브리지 |
| `CollectionUtilities.on` | 맵/리스트 유틸리티 | `Map`의 메서드(`mapValues`), 사용자 정의 정렬 |
| `FizzBuzz.on` | 고전적인 FizzBuzz | 반복문, 나머지 연산, 조건문 |
| `Fibonacci.on` | 재귀와 반복으로 구하는 피보나치 수 | 재귀, 반복문, `Timing` |
| `DataClass.on` | 레코드의 `equals`/`hashCode`/`copy` 시연 | 레코드, `toString`, `copy` |
| `Bidirectional.on` | 레코드 하나로 모든 방향 | `from re"..."`, `derive!(Json, Yaml)`, `ensures result` |
| `CsvProcessor.on` | CSV 머리글 해석과 집계 | `Csv::parseWithHeader` |
| `CliArgsDemo.on` | CLI 인수를 직접 해석하기 | `onion.Args` |
| `FileWordCounter.on` | 파일의 단어 수 세기 | 파일 입출력, `BufferedReader` |
| `Generics.on` | 제네릭 Box 클래스 | 제네릭 클래스, 타입 매개변수 |
| `PairSample.on` | 제네릭 Pair 클래스 | 제네릭 클래스, 여러 타입 매개변수 |
| `Extension.on` | 내장 타입에 확장 메서드 추가 | `extension` 블록 |
| `NullSafety.on` | 널 허용 타입과 안전한 접근 | `T?`, `?.` 안전 호출 연산자 |
| `ValVarInference.on` | `val`/`var` 타입 추론 | 지역 타입 추론, 가변과 불변 |
| `PrimitivePrint.on` | 기본 타입 출력 | `IO::println`/`IO::print` |
| `FunctionTypesSample.on` | 함수 타입 매개변수 | 함수 타입, 람다 |
| `JavaCollectionsSample.on` | Java 컬렉션 상호 운용 | `java.util.ArrayList`, `Collections` |
| `JavaGenerics.on` | Java 제네릭 상호 운용 | `java.util.ArrayList[String]` |
| `GuessNumber.on` | 숫자 맞히기 게임 | `BufferedReader`, 제어 흐름 |
| `TodoApp.on` | 대화형 CLI 할 일 목록 | `ArrayList`, 콘솔 입출력 |
| `HttpJsonClient.on` | HTTP와 JSON 클라이언트 | `onion.Http` |
| `RegexLogParser.on` | 로그 줄 해석 | `re"..."` 정규식 매치 패턴 |
| `RecordLaws.on` | 컴파일할 때 검사하는 레코드의 규칙 | `static def`의 `ensures result` |
| `SchemePrefix.on` | 사용자가 정의하는 접두사 리터럴 | `prefix"..."` 원시 문자열 리터럴 |
| `ShapeFirst.on` | shape에서 출발하는 스크립팅 둘러보기 | `re"..."`, 파이프라인, do 표기법, 자동 CLI |
| `FixedWidthDemo.on` | 사용자가 작성한 `Shape` 인스턴스 | `onion.Shape`, Outcome/Defect, `printable` |
| `JsonYamlShapeDemo.on` | 레코드에 이름을 붙여 둔 JSON/YAML shape | `shape name = json`/`yaml` |
| `ConfigEditDemo.on` | 무손실 설정 편집 | Lens, `Residue`, 주석과 순서 보존 |
| `BrokenLogDemo.on` | 일부 실패를 허용하는 로그 해석 | `onion.Shape`, `Outcome::values`/`defects` |
| `ToolDemo.on` | `tool` 선언에서 파생된 CLI | `tool`, 권한, `--help`/`--contract`/`--plan` |
| `ArchiveDemo.on` | zip 압축과 해제, gzip 왕복 | `onion.Archive` |

<!-- en: 64374b13fb -->
## 학습 경로

<!-- en: 352073fab0 -->
### 초급

1. `Hello.on`부터 시작 - 기본 문법
2. `Array.on` 해 보기 - 자료 구조
3. `Foreach.on` 살펴보기 - 반복

<!-- en: 339f59edb9 -->
### 중급

1. `Factorial.on` 공부하기 - 재귀
2. `LineFilter.on` 배우기 - 람다
3. `Bean.on` 읽어 보기 - 객체 지향 패턴
4. `UnitConverter.on` 해 보기 - 확장 메서드와 CLI 인수

<!-- en: 750008ab2d -->
### 고급

1. `Calculator.on` 분석하기 - GUI 프로그래밍
2. `Delegation.on` 이해하기 - 디자인 패턴
3. `LineCounter.on` 살펴보기 - 파일 처리

<!-- en: 5c60492c7e -->
### 실용

1. `ConfigApp.on` - CLI로 움직이는 설정 로더 만들기
2. `JsonApiClient.on` - JSON을 해석하고 HTTP API 호출하기
3. `AsyncDownloader.on` - 작업을 동시에 실행하기
4. `ShellPipeline.on` - 셸 명령 엮기
5. `ResultValidation.on` - 함수형으로 오류 처리하기

<!-- en: f428f63719 -->
## 다음 단계

- [기본 프로그램](basic.md) - 간단한 프로그램
- [객체 지향 예제](oop.md) - 객체 지향 코드
- [함수형 프로그래밍](functional.md) - 함수형 프로그래밍
- [스크립팅과 CLI](scripting.md) - CLI와 프로세스 자동화
- [JSON과 HTTP](json-http.md) - 네트워크와 데이터 형식
- [비동기와 동시성](async.md) - 동시성 프로그래밍
- [오류 처리](error-handling.md) - 검증과 오류
