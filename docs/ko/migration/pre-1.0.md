<!-- en: 1f23c807b4 -->
# 1.0으로 옮기기

Onion은 1.0 이전에 구문과 라이브러리를 정리하고 있습니다. 영향을 받는 프로그램이 아직 적을 때 끝내기 위해서입니다. 이 페이지에는 그런 변경과 새로 쓰는 방법이 모두 있습니다.

1.0 이후 Onion은 한 가지를 약속합니다. 1.x에서 컴파일되는 프로그램은 이후의 1.x에서도 컴파일되고 의미도 같습니다.

<!-- en: bb325f2331 -->
## 업데이트하는 방법

1. `onion migrate src/ tests/`를 실행합니다. [첫 번째 표](#what-onion-migrate-rewrites)의 수정을 해 줍니다.
2. 컴파일합니다. 나머지 변경은 대부분 오류이며, 무엇을 써야 하는지 알려 줍니다. 아래 표에 주제별로 정리되어 있습니다.
3. [오류가 나지 않는 변경](#changes-without-an-error)을 읽습니다. 컴파일러는 이런 곳을 알려 주지 않습니다.
4. 오래된 클래스 파일을 다시 컴파일합니다. 삭제되거나 바뀐 라이브러리 메서드를 호출하는 파일은 실행할 때 실패합니다.

<!-- en: d3f715da7d -->
## `onion migrate`가 고쳐 쓰는 것

| 이전 | 현재 |
|---|---|
| `select x { case 1, 2: a; else: b }` | `x match { case 1 \| 2 => a; case _ => b }` |
| `case s is String:` | `case s: String =>` |
| `case n when n > 0:` | `case n if n > 0 =>` |
| 변수와 비교하는 `case limit:` | `` case `limit` => `` |
| `do[Option] { a <- f(); ret a }` | `do[Option] { a <- f(); yield a }` |
| `self.name` | `this.name` |
| `law same(p: Pt) { e }` | `static def same(p: Pt): Boolean ensures result = e` |
| `example { e }` | `static def example1(): Boolean ensures result = e` |
| `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)`. 끝 값은 포함하지 않습니다 |

- `#{...}` 안의 코드도 고쳐 쓰고, 주석과 일반 텍스트는 그대로 둡니다.
- 판단할 수 없는 곳은 그대로 두고, 명령이 그 줄을 알려 줍니다.
- `yield`는 이제 예약어입니다. Java의 메서드는 ``Thread::`yield`()``로 호출하세요.
- 직접 고칠 것: `--law-seed`와 `--law-samples`는 `--contract-seed`와 `--contract-samples`로, `--no-check-laws`는 `--contracts off`로 바뀌었습니다.

<!-- en: ab70ec31e2 -->
## 숫자

| 이전 | 현재 | 쓰는 방법 |
|---|---|---|
| `1 - 2147483648` | 범위를 벗어남. 이전에는 값이 한 바퀴 돌았습니다 | `1 - 2147483648L` |
| `-2147483648 as Long` | 범위를 벗어남. `as`가 `-`보다 먼저 결합합니다 | `-2147483648L` |
| `val m: Byte = 255B` | 범위를 벗어남 | `0b11111111B` |
| `val p: Short = 40000S` | 범위를 벗어남 | `val p: Int = 40000` |
| `val n: Byte = -b` (`b`는 `Byte`) | E0000: `-b`는 `Int`입니다 | `(-b) as Byte` |

<!-- en: 227b1d3810 -->
## null

| 이전 | 현재 | 쓰는 방법 |
|---|---|---|
| `xs.add(null)` (`xs: List[Int]`) | E0000 | 타입을 `List[Int?]`로 |
| `["a", null][0].length()` | E0070: 리스트는 `List[String?]`입니다 | `?.length()` |
| `total([1, null])` (`total(xs: List[Int])`) | E0005 | `total(xs: List[Int?])` |
| `val n: String = names.find { ... }` | E0070 | `names.find { ... } ?: "nobody"` |
| `val n: Int = xs.reduce { a, b -> a + b }` | E0070 | `xs.reduce(0) { a, b -> a + b }` |
| `val n: Int = Json::getInt(obj, "n")` | E0070 | `Json::getIntOr(obj, "n", 0)` |
| `req.header("X").trim()` | E0070 | `req.header("X")?.trim()` |
| `db.queryOne(sql).size()` | E0070 | `db.queryOne(sql)?.size() ?: 0` |
| 어떤 생성자도 값을 넣지 않는 `var name: String` | E0130 | `var name: String = ""` 또는 `String?` |

- 리스트의 `first`, `last`, `head`, `maxBy`, `minBy`도 null이 될 수 있습니다. 값이 반드시 있다면 `xs[0]`로 쓰거나 `!!`를 붙이세요.
- `db.queryValue`는 `Object?`입니다. 이런 호출은 [null 안전 가이드](../guide/null-safety.md#library-calls-that-can-return-null)에 더 있습니다.

<!-- en: 3ffd2a33cc -->
## 더 정확하게 정해지는 타입

| 이전 | 현재 | 쓰는 방법 |
|---|---|---|
| `val adj = [[1, 2], []]` 다음의 `adj.add("x")` | E0005: a `List[List[Int]]` | `val adj: List[Object] = ...` |
| `val xs = [new Circle(1), new Square(2)]`를 `List[Object]`로 사용 | E0000: a `List[Shape]` | `val xs: List[Object] = ...` |
| `val xs = [[1], ["a"]]`를 `List[Object]`로 사용 | E0000: a `List[List[Object]]` | `val xs: List[Object] = ...` |
| `var xs = (1..3).map { ... }` 다음에 `xs`에 `TreeSet`를 대입 | E0000: a `List[Int]` | `var xs: Iterable[Int] = ...` |
| `val c: Option[Int] = if b { some } else { other }` (`other`는 `Option[String]`) | 그 분기에서 E0000 | 두 분기를 같은 타입으로 |
| `val r: P[Object, Int] = p.copy(y = 3)` (`p: P[String, Int]`) | E0000 | `new P[Object, Int](p.x(), 3)` |
| 제네릭 클래스 안의 `t = u` (`t: T`, `u: U`) | E0000 | 정말 `T`라면 `t = (u as T)` |
| `class Mid[U] extends Box[U]` 안의 `get().toString()` | E0057: `U`는 null일 수 있습니다 | `get()?.toString()` |
| `if t.due() != null` 다음의 `val l = [t.due()]`를 `List[String?]`로 사용 | E0000: a `List[String]` | `val l: List[String?] = ...` |
| `case null =>` 다음의 `case k =>`에서 `val l = [k]`를 `List[Int?]`로 사용 | E0000: a `List[Int]` | `val l: List[Int?] = ...` |
| `w match { case W(s: String) => 5 }` (`W`에 다른 값도 있을 때) | E0129, 봉인된 타입이면 E0042 | 나머지를 위한 케이스 또는 `case _ =>` |

<!-- en: e365a04b9a -->
## 클래스, 레코드, 열거형

| 이전 | 현재 | 쓰는 방법 |
|---|---|---|
| `dec(k: Int)`에 대한 `override def dec(k: Int?)` | E0068 | 기반 클래스와 같은 매개변수 타입 |
| 추상 메서드 `n(x: JInteger)`에 대한 `def n(x: Int)` | E0037 | `def n(x: JInteger)` |
| `abstract def f(n: Int = "x")` | E0000: 기본값도 검사합니다 | 올바른 타입의 기본값 |
| `protected` 멤버에 대한 `new A(9)` 또는 `a.f(b = 3, a = 7)` | E0013. 인수를 모두 넘길 때와 같습니다 | 멤버를 `public:` 아래로 |
| `record R(hashCode: Long)`. `toString`와 `getClass`도 같습니다 | E0010 | 다른 이름 |
| 레코드 안의 `def toString(): String?` | E0000, `Int`이면 E0104 | `def toString(): String` |
| `case` 케이스가 있는 열거형의 `val unit: Int = 1` | E0121. 이전에는 무시되었습니다 | `static def unit(): Int = 1` |
| 한 프로그램에 있는 두 개의 `instance Show[Int]` (모듈이 달라도 같음) | E0097 | 둘 중 하나만 |
| 다른 모듈에서 호출하는 최상위 `internal def helper()` | E0005 또는 E0013 | `internal` 없이 |

<!-- en: 797ea3ae40 -->
## 여러 메서드에 맞는 호출

Java처럼 더 많은 오버로드를 고려하므로, 이제 호출이 E0006이 될 수 있습니다. 어느 것을 뜻하는지 쓰세요.

| 이전 | 현재 | 쓰는 방법 |
|---|---|---|
| `g("a")` (`g(c: CharSequence)`와 `g[T](c: Comparable[T])`가 있을 때) | E0006 | `g("a" as CharSequence)` |
| `f(1)` (`f(n: Long)`와, 기본값이 있는 두 개의 `f(n: Int, ...)`가 있을 때) | E0006 | `f(1L)` |
| `f(x = 1)` (`f(x: Int)`와 `f(x: Int, y: Int = 2)`가 있을 때) | E0006 | `f(x = 1, y = 2)` |
| `"a".k { "v" }` (`Supplier` 오버로드와 `Callable` 오버로드가 있을 때) | E0006 | 타입이 있는 값: `val s: Supplier[String] = ...` |
| `b(arg0 = 1, arg1 = 2)` | E0043 | 매개변수의 실제 이름 |
| `val n: List[String[]] = JList::of(sa)` (`sa: String[]`) | E0000 | `JList::of[String[]](sa)` |

<!-- en: 9d2b5f94a1 -->
## 계약과 도구

| 이전 | 현재 | 쓰는 방법 |
|---|---|---|
| 클래스의 `invariant`나 `history`가 `t`를 언급할 때의 `c.t = 5` | E0110 | 그 클래스의 메서드나 생성자 |
| `ensures`나 `history`의 람다 안에 있는 `old(n)` | E0107 | `((o: Int) -> n >= o).call(old(n))` |
| 호출하는 코드에 `requires`에 없는 효과가 있는 `tool` | E0077 | 오류가 알려 주는 권한 |
| 아무도 쓰지 않는 권한을 적은 `tool` | E0078 | 그 권한을 뺀 `requires` |

`tool`는 이제 재정의한 메서드, 정적 초기화, `try (val r = ...)`의 `close()`도 셉니다.

<!-- en: 26d9fd6afe -->
## 라이브러리

| 이전 | 현재 |
|---|---|
| `Colls::map(xs, f)`, `Iterables::map(xs, f)` | `xs.map(f)` |
| `Maps::filter(m, f)`, `Sets::union(a, b)` | `m.filter(f)`, `a.union(b)` |
| `Colls::listOf(1, 2)`, `Iterables::listOf(1, 2)` | `[1, 2]` |
| `Colls::mapOf(Colls::entry("a", 1))` | `["a": 1]` |
| `Colls::setOf(1, 2)`, `Sets::of(1, 2)` | `[1, 2].toSet` |
| `Colls::emptyList()`, `Iterables::newList(n)` | `[]` |
| `Colls::emptyMap()`, `Maps::newMap()` | `[:]` |
| `Colls::entry(k, v)` | `Map::entry(k, v)` |
| `Colls::range(0, 5)`, `Colls::rangeWithStep(0, 10, 2)` | `0..<5`, `(0..<10).step(2)` |
| `Iterables::sort(xs, comparator)` | `xs.sortedBy { x -> key }` |
| `foreach p: List[Object] in xs.zip(ys)` | `foreach (x, y) in xs.zip(ys)` |
| `zip` 결과의 `pair[0]`, `pair[1]` | `pair.first()`, `pair.second()` |
| `Stats::sumInt(xs)`, `Stats::sumLong(xs)` | `Stats::sum(xs)` |
| `Double`로 사용하는 `xs.sum()` | `(xs.sum() as Double)` |
| `List[Short]`나 `List[Number]`의 `sum` (E0119) | `xs.sumBy { x -> x.doubleValue() }` |
| `val h: Map[String, Object] = req.headers()` | `val h: Map[String, String] = req.headers()` |

- `Colls`, `Iterables`, `Maps`, `Sets`는 없어졌습니다. 이름을 쓰면 E0003입니다. 이들은 `null`을 빈 컬렉션으로 읽었지만, `null`에 메서드를 호출하면 예외가 발생합니다.
- **Java에서 쓸 때:** `Http.Response`는 `status()`, `body()`, `headers()`로 읽습니다. 필드는 비공개입니다. `Result.Ok` 같은 라이브러리의 레코드는 일반 클래스이므로, 레코드 패턴 대신 `value()`를 쓰세요.

<!-- en: 85d398deea -->
## 오류가 나지 않는 변경

이 프로그램들은 여전히 컴파일되지만 이제 다르게 동작할 수 있습니다. 코드에서 찾아보세요.

| 프로그램 | 이전 | 현재 | 이전 결과를 얻으려면 |
|---|---|---|---|
| `0x1B`: `B`는 16진수 숫자입니다 | 1 | 27 | `1B` |
| `[1, 2].sumBy { x -> x } / 2` | 1.5 | 1. 정수 나눗셈입니다 | `[1, 2].averageBy { x -> x }` |
| `Strings::split("a,b,", ",").size` | 2 | 3. 끝의 빈 필드도 남습니다 | `Regex::split(s, ",", 0)`, 줄로 나눌 때는 `Strings::lines(s)` |
| `xs.take(2)`, `xs.map(f)` 등 | 일부는 수정할 수 없거나 `xs` 자신 | 항상 수정할 수 있는 새 리스트 | `java.util.Collections::unmodifiableList(...)` |
| `foreach p: Object in xs.zip(ys)` 다음의 `p as List` | 리스트 | `ClassCastException` | `p as Pair` |
| `f("a")` (`f(o: Object)`와 `f[T](c: Comparable[T])`가 있을 때) | 첫 번째 | 두 번째 | `f("a" as Object)` |
| `pick()`와 `pick(n: Int = 1)`보다 위에 쓴 `pick()` | 첫 번째 | 두 번째. 아래에 쓸 때와 같습니다 | 하나를 다른 이름으로 |
| `sa: String[]`에 문자열이 세 개일 때의 `JList::of(sa).size()` | 1 | 3 | `JList::of[String[]](sa)` |
| 상속한 `dec(k: Int)`와 나란히 있는 `def dec(k: Int?)` | 재정의 | 오버로드 (W0030) | `override def dec(k: Int)` |
| `P`에 필드 `n`이 있을 때, `class C(n: Int) extends P(n + 1)` 안의 `val m: Int = n` | 필드 | 매개변수 | `this.n` |
| 바깥 함수와 이름이 같은 뒤쪽 지역 함수를 호출하는 지역 함수 | 바깥 함수 | 지역 함수 | 지역 함수를 다른 이름으로 |
| 모듈 `geo`에 `Server`가 있을 때, `import { geo.* }` 다음의 `Server` | `onion.Server` | `geo.Server` | `import { onion.Server }` |
| `def main(path: String): Int { return 1 }` | 종료 코드 0 | 종료 코드 1 | 반환 타입을 `void`로 |
| `config` 파일의 `name = "Alice"` | 따옴표도 값에 포함 | `Alice` | `name = "\"Alice\""` |
| 기본값이 있는 구성 요소의 키가 없는 `json`, `yaml`, `config` 문서 | 결함 또는 `null` | 기본값 | 기본값이 없는 구성 요소 |
| `--count abc`에 대한 `opts.intOption("count", 3)` | 3 | `IllegalArgumentException` | 3을 주는 `catch` |
| `Result.Err`를 반환하는 `db.transaction` 블록 | 업데이트가 남음 | 업데이트가 롤백됨 | 트랜잭션 밖에서 업데이트 |
| `Server`로 보낸 10 MiB가 넘는 요청 본문 | 읽음 | 413으로 거부 | `server.maxBodySize(...)` |
| `server.handle`에 넘기는 경로의 `:id` | 그 문자열 자체만 | 모든 구간 | `:`이 없는 경로 |
