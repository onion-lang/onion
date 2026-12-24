<!-- en: 2d351b7931 -->
# REPL

Onion REPL은 `onion.tools.Repl`로 구현되어 있으며, 이 언어의 주된 대화형 셸입니다.

<!-- en: 38da79ee72 -->
## REPL 시작하기

다음 중 어느 방법으로든 시작할 수 있습니다.

```bash
onion repl
onion-repl

# From a source checkout, after ./build.on build
target/standalone/dist/bin/onion repl
```

<!-- en: c2fe6172ca -->
## 주요 기능

- 이어 쓰기 프롬프트가 있는 여러 줄 입력
- 세션 범위의 `module`, `import`, `val`, `var`, `def`, 클래스 선언
- 평가한 식에 남는 `resN` 바인딩
- JLine 3을 통한 기록과 구문 강조
- 같은 소스 스냅샷을 되풀이해 살펴볼 때의 세션 컴파일 캐시

<!-- en: 49cf5652ad -->
## 명령

```text
:help                 Show help
:quit / :exit / :q    Exit the REPL
:clear                Clear the terminal
:history              Show input history
:imports              Show current module/imports
:type <expr>          Show the inferred type of an expression
:ast <expr>           Dump the parsed AST for an expression
:typed <expr>         Dump the typed AST summary for an expression
:bytecode <expr>      Dump generated JVM bytecode for an expression
:load <file>          Load a file into the current session
:time [on|off]        Toggle compile/eval timing
:classpath            Show the active classpath
:reset                Reset the session
:paste                Enter paste mode
```

<!-- en: 0d19ab4631 -->
## 예제

<!-- en: 9f780d41e4 -->
### 결과와 `resN`

```text
onion> 2 + 2
res0: Int = 4

onion> res0 * 10
res1: Int = 40
```

<!-- en: 34aa1e2dd4 -->
### 여러 줄 정의

```text
onion> def factorial(n: Int): Int {
     |   if n <= 1 {
     |     return 1;
     |   } else {
     |     return n * factorial(n - 1);
     |   }
     | }
```

<!-- en: d2dc29c166 -->
### 타입과 바이트코드 살펴보기

```text
onion> :type Math::max(1, 2)
Math::max(1, 2): Int

onion> :bytecode 1 + 2
== <generated class> ==
...
```

<!-- en: b514895d24 -->
### 파일 불러오기

```text
onion> :load run/Hello.on
Hello
```

<!-- en: 41181e0b1e -->
## 참고

- `onion repl`과 `onion-repl`은 같은 구현을 시작합니다.
- `:time`은 컴파일러 성능 작업을 하면서 REPL의 컴파일·평가 지연 시간을 비교할 때 유용합니다.
- `:bytecode`는 ASM 추적으로 클래스 출력을 보여 주므로, 주로 생성된 클래스와 함께 보조 클래스나 클로저 클래스가 나올 수 있습니다.
