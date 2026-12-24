<!-- en: 1466db9c49 -->
# Onion 프로그래밍 언어

![Build Status](https://github.com/onion-lang/onion/actions/workflows/build.yml/badge.svg?branch=main)

**스크립트로 시작해 프로그램으로 자랍니다.** Onion은 JVM에서 실행되고 Java를 직접 호출하는 정적 타입 언어입니다.

- **파일 하나로 시작하세요.** `onion hello.on`이 타입을 검사하고 실행합니다. 타입이 있는 `main`은 그대로 `--help`가 달린 명령줄 프로그램이 됩니다.
- **프로젝트로 키우세요.** `onion init`이 매니페스트와 테스트를 추가하고, `onion add`가 Maven 라이브러리를 가져옵니다. 언어는 그대로입니다.
- **그대로 전달하세요.** [`onion package`](tools/project-cli.md#onion-package)가 Java만 있으면 실행되는 jar 하나를 만듭니다.

<!-- en: 31c2a15e2b -->
## 주요 특징

- **정적 타입** - 지역 타입 추론으로 컴파일 시점에 오류를 찾습니다
- **널 안전성** - 널 허용 타입(`T?`), 안전 호출(`?.`)과 안전 인덱싱(`?[]`), 엘비스 연산자(`?:`), 널 아님 단언(`!!`), 스마트 캐스트, 널 허용 여부를 구분하는 제네릭
- **데이터 타입** - 레코드(제네릭, 구조 분해), 데이터를 담는 enum, 봉인된 계층에 대한 완전성 검사가 있는 패턴 매칭
- **양방향 레코드** - `record ... from re"..." derive!(Json, Yaml)` 선언 하나로 읽기와 쓰기, JSON/YAML 변환을 *양방향* 모두 얻습니다
- **컴파일 시점 명세** - 컴파일러가 빌드할 때 `ensures result` 술어를 실행하므로 `parse∘format == id` 같은 불변 조건을 기계가 검사합니다
- **간결한 클래스** - 주 생성자: `class Point(val x: Int, val y: Int)`
- **타입 클래스** - `trait` / `instance`와, 제약이 있는 제네릭을 위한 딕셔너리 전달(`sum[T: Numeric]`)
- **객체 지향** - 클래스, 상속, 인터페이스, 메서드 오버로딩
- **함수형 요소** - 람다 표현식, 클로저, 일급 함수
- **모나드 합성** - Option, Result, Future 타입을 위한 do 표기법
- **비동기 프로그래밍** - 함수형 조합자를 갖춘 내장 Future 타입
- **Java 상호 운용** - Java 라이브러리와 프레임워크를 직접 사용
- **JVM 대상** - 효율적인 JVM 바이트코드로 컴파일
- **간결한 문법** - 후행 람다를 지원하는 깔끔하고 읽기 쉬운 코드

<!-- en: a82f5f74c7 -->
## 간단한 예제

```onion
// Hello World
println("Hello, World!")

// Class definition with inheritance
class Calculator extends JFrame conforms ActionListener {
  var result: Long

  public:
    def this {
      // Constructor logic
      this.result = 0L;
    }

    def calculate(x: Long, y: Long): Long {
      return x + y;
    }
}

// Lambda expressions
val filter: String -> Boolean = (line: String) -> {
  return line.startsWith("ERROR");
}

// Pattern matching with match
val value = 3
value match {
  case 0 | 1 | 2 =>
    println("Low")
  case 3 | 4 | 5 =>
    println("Medium")
  case _ =>
    println("High")
}

// Do notation for monadic composition
val result: Option[Int] = do[Option] {
  x <- parseNumber("42")
  y <- parseNumber("10")
  yield x + y
}

// Async programming with Future
val future: Future[String] = Future::async { fetchData() }
future.map { data -> processData(data) }
      .onSuccess { result -> println(result) }

// Null safety with safe call operator
val name: String? = getUserName()  // Nullable type
val upper: Object? = name?.toUpperCase()  // Safe call - returns null if name is null
val display: String = name ?: "unknown"  // Elvis operator for default value
```

<!-- en: 8db648a689 -->
## 시작하기

- [설치 안내](getting-started/installation.md) - 시스템에 Onion 설치하기
- [Hello World 튜토리얼](getting-started/hello-world.md) - 첫 Onion 프로그램
- [빠른 시작](getting-started/quick-start.md) - 언어의 핵심 기능
- [Java](guide/from-java.md), [Kotlin](guide/from-kotlin.md), [Python](guide/from-python.md)에서 오셨다면 - 무엇을 다르게 쓰는지

<!-- en: 19d98fe2b1 -->
## 언어 가이드

- [개요](guide/overview.md) - 언어의 철학과 설계
- [기본 문법](guide/basic-syntax.md) - 변수, 연산자, 표현식
- [변수와 타입](guide/variables-and-types.md) - 타입 시스템과 타입 표기
- [널 안전성](guide/null-safety.md) - 널 허용 타입(`T?`)과 안전 호출 연산자(`?.`)
- [제어 흐름](guide/control-flow.md) - if, while, for, foreach, match, do 표기법
- [함수](guide/functions.md) - 함수 정의와 람다 표현식
- [람다 표현식](guide/lambda-expressions.md) - 클로저와 후행 람다 문법
- [클래스와 객체](guide/classes-and-objects.md) - 객체 지향 프로그래밍
- [상속](guide/inheritance.md) - 하위 클래스와 인터페이스 구현
- [컬렉션](guide/collections.md) - 리스트, 맵, 내장 파이프라인
- [타입 클래스](guide/type-classes.md) - `trait`, `instance`, 제약이 있는 제네릭
- [Java 상호 운용](guide/java-interop.md) - Java 라이브러리 사용하기
- [Shape](guide/shapes.md) - 이름 있는 경계: 읽기, 쓰기, 그리고 읽기에 실패한 모든 이유
- [스크립팅](guide/scripting.md) - re""/file"" 리터럴, derive!, 빌드 시점 검사, 파이프라인, 자동 CLI

<!-- en: 88af174a84 -->
## 실무에서 쓰기

- [테스트](guide/testing.md) - 테스트, 대역, 서버, 빌드할 때 검사하는 규칙
- [디버깅](guide/debugging.md) - 오류 보고, 중단점, 멈춰 버린 프로그램
- [데이터베이스](guide/database.md) - SQL에서 레코드로, 트랜잭션, 풀, 테스트
- [운영 환경](guide/production.md) - Docker, 설정, 로그, 지표, 상태 확인, 깔끔한 종료
- [코딩 스타일](guide/style.md) - 이름, 배치, 어떤 형태를 고를지

<!-- en: 43798aeac5 -->
## 예제

- [개요](examples/overview.md) - 예제 프로그램 모음
- [기본 프로그램](examples/basic.md) - Hello World, 배열, 반복문, 입출력
- [객체 지향 예제](examples/oop.md) - 클래스, 상속, 인터페이스, 위임
- [함수형 프로그래밍](examples/functional.md) - 람다, 클로저, 재귀, do 표기법, Future
- [스크립팅과 CLI](examples/scripting.md) - 명령줄 인수, 프로세스 실행, 파일 입출력
- [JSON과 HTTP](examples/json-http.md) - JSON/YAML 읽기, HTTP 클라이언트 기초
- [비동기와 동시성](examples/async.md) - Future, 비동기 합성, do 표기법
- [오류 처리](examples/error-handling.md) - Option, Result, 검증 패턴

<!-- en: e584aa913b -->
## 도구

- [컴파일러(onionc)](tools/compiler.md) - Onion 소스 파일을 .class 파일로 컴파일
- [스크립트 실행기(onion)](tools/script-runner.md) - Onion 스크립트를 바로 실행(컴파일 후 실행)
- [프로젝트 CLI(onion new/build/run/test/clean)](tools/project-cli.md) - 설정보다 관례를 따르는 다중 파일 프로젝트
- [REPL](tools/repl.md) - 실험용 대화형 환경
- [지속적 통합](tools/github-actions.md) - GitHub Actions에 Onion을 설치하고 푸시마다 검사

<!-- en: 7fb9521d8b -->
## 레퍼런스

- [언어 명세](reference/specification.md) - Onion 언어의 전체 명세
- [표준 라이브러리](reference/stdlib.md) - IO, Option, Result, Future 등
- [컴파일러 구조](reference/compiler-architecture.md) - 컴파일러의 동작 방식
- [오류 코드](reference/error-codes.md) - 흔한 컴파일 오류와 고치는 방법
- [효과](reference/effects.md) - 효과의 어휘, 효과 표, `--effects`
- [컴파일러 내부](compiler/tail-call-optimization.md) - 꼬리 호출 최적화

<!-- en: f6a55f6c84 -->
## 기여하기

- [개발 가이드](contributing/development.md) - Onion에 기여하는 방법
- [소스에서 빌드하기](contributing/building.md) - 소스에서 컴파일러 빌드하기
- [릴리스](RELEASING.md) - 릴리스 절차

<!-- en: bc9b663c75 -->
## 설계 노트

- [타입 클래스](design/type-classes.md) - `trait`/`instance`, 일관성, 딕셔너리 전달
- [제네릭 설계](GENERICS_DESIGN.md) - 타입 소거 기반 제네릭 설계
- [품질 기준](quality-bar.md) - 측정할 수 있는 실용 품질 지표

<!-- en: 8aff2b2923 -->
## 프로젝트의 역사

Onion은 2005년에 Java로 시작했습니다. 지금은 컴파일러, 도구, 테스트, 빌드가 모두 Onion으로 작성되어 있고, 컴파일러가 자기 소스를 컴파일합니다. 런타임 라이브러리도 Onion입니다.

1. **구문 분석** - 직접 작성한 Onion 파서가 타입 없는 AST를 만듭니다.
2. **재작성** - AST 정규화와 변환
3. **타입 검사** - 타입 추론, 이름 해석, 오버로드 해석, 타입이 있는 AST 구성
4. **꼬리 호출 최적화** - 자기 재귀를 반복문으로 변환
5. **상호 재귀 최적화** - `@TailRecursive` 그룹을 상태 기계로 변환
6. **코드 생성** - ASM으로 타입이 있는 AST에서 바이트코드를 직접 생성
7. **계약 검사** - 표본을 사용하는 술어 같은 검사를 생성된 클래스에 실행

<!-- en: dbec3506a8 -->
## 커뮤니티

- [GitHub 저장소](https://github.com/onion-lang/onion)
- [이슈 트래커](https://github.com/onion-lang/onion/issues)
- [기여 안내](contributing/development.md)

<!-- en: 37b54a9e16 -->
## 라이선스

Onion은 오픈 소스 소프트웨어입니다. 자세한 내용은 [LICENSE](https://github.com/onion-lang/onion/blob/main/LICENSE)를 참고하세요.

이 소프트웨어에는 [Apache Software Foundation](http://www.apache.org/)이 개발한 소프트웨어가 포함되어 있습니다.
