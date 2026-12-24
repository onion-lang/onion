<!-- en: aa765fafcc -->
# 매크로

Onion의 매크로는 **구문 정의**입니다. 사용하는 모습, 각 부분의 타입, 그리고 그 의미를 적습니다. 무엇으로 전개되는지 몰라도 사용할 수 있습니다.

```onion
// timing.on
module timing
import { java.time.Duration }

syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)

syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = {
  val start = System::nanoTime()
  val result: T = body
  if System::nanoTime() - start > limit.toNanos() { println("too slow") }
  result
}
```

```onion
// main.on
import syntax { timing.* }

val t = 1s
within!(t.plus(2s)) { println("working") }
```

`onion main.on`으로 실행하세요. 모듈 `timing`은 옆에 있는 `timing.on`에서 찾습니다.

<!-- en: eb071df627 -->
## 정의 읽는 법

`syntax(NAME)[T] PATTERN : RESULT = TEMPLATE`

| 부분 | 의미 |
|---|---|
| `NAME` | 구문의 이름. `import syntax`와 다른 패턴에서 사용합니다 |
| `[T]` | 타입 매개변수. 사용할 때마다 추론합니다 |
| `PATTERN` | 사용하는 모습 그대로 |
| `RESULT` | 사용한 식의 타입 |
| `TEMPLATE` | 그것이 나타내는 식 |

패턴에서 `name:Kind`는 변수이고, `"word"`는 그대로 적는 단어입니다.

| 종류 | 받는 것 |
|---|---|
| `Expr[T]` | 타입이 `T`인 식. 한 번만 평가합니다 |
| `Literal[T]` | 타입이 `T`인 리터럴 |
| `Type[T]` | 타입. `Class[T]`로 전달됩니다: `make!(User)` |
| `Name` | 새 이름. `with`를 통해 블록에 주어집니다 |
| `Block[T]` | 값의 타입이 `T`인 `{ ... }` |
| `Loop[T]` | 템플릿이 반복문에서 실행하는 `{ ... }`: `break`와 `continue`는 그 반복문에 작용합니다 |
| 구문의 이름 | 그 형태만: `limit:seconds`는 `1s`를 받고 변수는 받지 않습니다 |

사용하는 형태는 두 가지입니다.

- **식과 단어**, 예를 들어 `1s`나 `500ms`. 평범한 식이며 `+`보다 강하게 결합합니다. 둘은 한 줄에 있어야 합니다.
- **`name!( ... )`**, 패턴에 블록이 있으면 뒤에 블록이 옵니다.

<!-- en: 406e154b9b -->
## 블록

`timing.on`에 두 번째 구문을 추가합니다. 블록이 예외를 던지면 블록을 다시 실행하는 구문입니다.

```onion
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = {
  var result: T = null
  var done = false
  var left = n
  while !done {
    left -= 1
    try {
      result = body
      done = true
    } catch e: Exception {
      if left <= 0 { throw e }
    }
  }
  result
}
```

블록 안의 `return`, `break`, `continue`는 템플릿이 아니라 **여러분의** 코드에 작용합니다.

```onion
import syntax { timing.retry }

def load(path: String): String {
  retry!(3 times) { return Files::readText(path) }
  return ""
}
```

`with`는 사용하는 사람이 고른 이름으로 블록에 변수를 줍니다.

```onion
syntax(eachLine) eachLine!(line:Name "in" text:Expr[String]) body:Loop[void] with line:String : void = {
  foreach line in text.split("\n") { body }
}
```

```onion
eachLine!(row in "a\nb") { println(row) }
```

템플릿 안의 이름과 사용하는 쪽의 이름은 같더라도 절대 충돌하지 않습니다.

<!-- en: c685e07f86 -->
## 오류

잘못 사용하면 전개되기 전에, 여러분이 쓴 바로 그 자리에서 오류가 납니다.

| 작성한 코드 | 오류 |
|---|---|
| `"3"s` | E0123: Expr[Int]가 필요한데 Literal[String]입니다 |
| `retry!(3 time) { }` | E0123: "times"가 필요한데 `time`입니다 |
| import 없이 쓴 `println(1s)` | E0124. 추가할 줄도 알려 줍니다 |

정의에 자신만의 메시지를 넣을 수 있습니다. 이름이 같은 정의는 위에서부터 차례로 시도합니다.

```onion
syntax(within)[T] within!(limit:Literal[Int]) body:Block[T] : T = error("Write a unit: 3s or 500ms.")
syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = body
```

이제 `within!(3) { ... }`는 “Write a unit: 3s or 500ms.”라고 알려 줍니다(E0127).

<!-- en: a3422decaa -->
## 작성된 내용 살펴보기

템플릿은 인수의 구문 타입에 따라 선택할 수 있습니다. 선택은 컴파일할 때 이루어집니다.

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = n match {
  case k: Literal[Int] if k.value < 0 => error("Write 0 or more seconds.")
  case _ => Duration::ofSeconds(n as Long)
}
```

- case에는 `Literal[T]`, `Name` 또는 구문 이름을 씁니다: `case t: seconds =>`.
- `if` 가드는 리터럴의 값을 비교합니다. 여러분의 함수는 호출할 수 없습니다.
- `case _`는 필수입니다. `error("...")`인 분기는 그 사용을 거부합니다(E0127).

`x.text`는 인수의 소스 텍스트입니다.

```onion
syntax(expect) expect!(cond:Expr[Boolean]) : void =
  if !cond { throw new AssertionError("failed: " + cond.text) }
```

`expect!(xs.size == 3)`가 실패하면 “failed: xs.size == 3”이라고 표시됩니다.

<!-- en: a477da1841 -->
## 가져오기

- `import syntax { timing.seconds }`는 구문 하나를, `timing.*`는 전부를 가져옵니다.
- 이 줄은 `import { ... }` 뒤에 둡니다.
- 모듈 `a.b`는 먼저 컴파일하는 파일들에서, 다음으로 가져오는 파일 옆의 `a/b.on` 또는 `b.on`에서, 그다음 클래스패스에서 찾습니다.
- 컴파일된 모듈은 자신의 구문을 담고 있으므로 jar나 프로젝트 의존성도 똑같이 동작합니다.
- 구문을 정의한 파일 안에서는 그 구문을 사용할 수 없습니다.
- 두 모듈이 같은 형태를 제공하면 사용할 때 오류(E0125)가 납니다. 이름을 지정한 import가 `.*`보다 우선합니다.

<!-- en: f8edea6e06 -->
## 정의의 규칙

아무도 사용하지 않아도 컴파일러는 정의를 검사합니다(E0126 또는 일반적인 타입 오류).

- 식을 끝내는 단어는 식별자 하나입니다. 숫자 접미사는 쓸 수 없습니다. `3d`는 Double입니다.
- 두 변수 사이에는 단어나 쉼표가 있어야 합니다.
- 템플릿에서는 `return`, `this`, `super`, 반복문 레이블을 쓸 수 없습니다.
- 템플릿에는 블록을 한 번만 적습니다. 다시 실행하려면 반복문 안에 넣으세요.
- 템플릿은 public 멤버만 사용할 수 있고 `internal` 클래스는 쓸 수 없습니다. 다른 모듈 안에서 실행되기 때문입니다.
- 템플릿은 자기 파일의 최상위 `val`이나 `var`를 읽을 수 없습니다. 함수는 괜찮습니다.
- `Name`과 `Type`은 `name!( ... )` 안에서만 쓸 수 있습니다.

<!-- en: fd6bff8b87 -->
## 편집기에서

언어 서버는 마우스를 올리면 패턴을 보여 주고, 사용한 곳에서 정의로 이동하며, 가져온 형태와 그 단어를 자동 완성합니다. 구문 자체의 이름은 거기서 바꿀 수 없습니다.
