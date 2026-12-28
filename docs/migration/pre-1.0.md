# Migrating to 1.0

Onion cleans up its syntax and library before 1.0, while breaking a few programs is still cheap. This page lists every such change and what to write instead.

After 1.0, Onion keeps a promise: a program that compiles on 1.x keeps compiling, and means the same, on later 1.x releases.

## How to update

1. Run `onion migrate src/ tests/`. It makes the edits in [the first table](#what-onion-migrate-rewrites).
2. Compile. Most other changes are errors that say what to write. The tables below list them by subject.
3. Read [Changes without an error](#changes-without-an-error). The compiler does not point at those.
4. Recompile old class files. One that calls a removed or changed library method fails when it runs.

## What `onion migrate` rewrites

| Before | Now |
|---|---|
| `select x { case 1, 2: a; else: b }` | `x match { case 1 \| 2 => a; case _ => b }` |
| `case s is String:` | `case s: String =>` |
| `case n when n > 0:` | `case n if n > 0 =>` |
| `case limit:`, comparing with a variable | `` case `limit` => `` |
| `do[Option] { a <- f(); ret a }` | `do[Option] { a <- f(); yield a }` |
| `self.name` | `this.name` |
| `law same(p: Pt) { e }` | `static def same(p: Pt): Boolean ensures result = e` |
| `example { e }` | `static def example1(): Boolean ensures result = e` |
| `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)`, whose end is exclusive |

- It also rewrites code inside `#{...}`, and leaves comments and plain text alone.
- A place it cannot decide is left as written, and the command names the line.
- `yield` is a reserved word now. Call Java's method as ``Thread::`yield`()``.
- By hand: `--law-seed` and `--law-samples` are `--contract-seed` and `--contract-samples`, and `--no-check-laws` is `--contracts off`.

It has no rule for these changes, because the fix is a choice only you can make:

- **A `var` keeps the type it was given** (E0000 at a later assignment). Give it a wider declared type, such as `var r: Result[Object, String]`. Which type is right depends on what you assign later.
- **A `match` on `null` throws** (`NullPointerException`, with no compile error). Add `case null => ...`. What a missing value should give is up to you. The compiler cannot see the `null`, as it comes only when the program runs.
- **Narrowing and `is` count where they are used** (E0000 where a narrowed value goes into a wider list or variable). Declare the wider type, as the table in [Types that are found more exactly](#types-that-are-found-more-exactly) shows.
- **A top-level `internal def` stays in its module** (E0005 or E0013 when another module calls it). Remove `internal`, or keep it and stop calling the function from outside. Only you know whether the function was meant to be shared.
- **Your module's class comes before onion's** (`Server` after `import { geo.* }` is `geo.Server`, often with no error). Add `import { onion.Server }`, or rename your class. Only you know which `Server` each file means.

## Numbers

| Before | Now | Write |
|---|---|---|
| `1 - 2147483648` | out of range; it wrapped around | `1 - 2147483648L` |
| `-2147483648 as Long` | out of range, as `as` binds tighter than `-` | `-2147483648L` |
| `val m: Byte = 255B` | out of range | `0b11111111B` |
| `val p: Short = 40000S` | out of range | `val p: Int = 40000` |
| `val n: Byte = -b`, with a `Byte` `b` | E0000: `-b` is an `Int` | `(-b) as Byte` |

## Null

| Before | Now | Write |
|---|---|---|
| `xs.add(null)`, with `xs: List[Int]` | E0000 | `List[Int?]` as the type |
| `["a", null][0].length()` | E0070: the list is a `List[String?]` | `?.length()` |
| `total([1, null])`, with `total(xs: List[Int])` | E0005 | `total(xs: List[Int?])` |
| `val n: String = names.find { ... }` | E0070 | `names.find { ... } ?: "nobody"` |
| `val n: Int = xs.reduce { a, b -> a + b }` | E0070 | `xs.reduce(0) { a, b -> a + b }` |
| `val n: Int = Json::getInt(obj, "n")` | E0070 | `Json::getIntOr(obj, "n", 0)` |
| `req.header("X").trim()` | E0070 | `req.header("X")?.trim()` |
| `db.queryOne(sql).size()` | E0070 | `db.queryOne(sql)?.size() ?: 0` |
| `var name: String` that no constructor sets | E0130 | `var name: String = ""`, or `String?` |

- A list's `first`, `last`, `head`, `maxBy` and `minBy` are nullable too. When a value must be there, write `xs[0]` or add `!!`.
- `db.queryValue` is an `Object?`. More such calls are in [the null safety guide](../guide/null-safety.md#library-calls-that-can-return-null).

## Types that are found more exactly

| Before | Now | Write |
|---|---|---|
| `val adj = [[1, 2], []]`, then `adj.add("x")` | E0005: a `List[List[Int]]` | `val adj: List[Object] = ...` |
| `val xs = [new Circle(1), new Square(2)]`, used as a `List[Object]` | E0000: a `List[Shape]` | `val xs: List[Object] = ...` |
| `val xs = [[1], ["a"]]`, used as a `List[Object]` | E0000: a `List[List[Object]]` | `val xs: List[Object] = ...` |
| `var xs = (1..3).map { ... }`, then a `TreeSet` in `xs` | E0000: a `List[Int]` | `var xs: Iterable[Int] = ...` |
| `val c: Option[Int] = if b { some } else { other }`, where `other` is an `Option[String]` | E0000 at that branch | one type in both branches |
| `val r: P[Object, Int] = p.copy(y = 3)`, with `p: P[String, Int]` | E0000 | `new P[Object, Int](p.x(), 3)` |
| `t = u` in a generic class, with `t: T` and `u: U` | E0000 | `t = (u as T)`, if it really is a `T` |
| `get().toString()` in `class Mid[U] extends Box[U]` | E0057: `U` may be null | `get()?.toString()` |
| `val l = [s]` after `s = "a"`, where `s` is a `String?` `var`, used as a `List[String?]` | E0000: a `List[String]` | `val l: List[String?] = ...` |
| `val l = [t.due()]` after `if t.due() != null`, used as a `List[String?]` | E0000: a `List[String]` | `val l: List[String?] = ...` |
| `val l = [k]` in `case k =>` after `case null =>`, used as a `List[Int?]` | E0000: a `List[Int]` | `val l: List[Int?] = ...` |
| `var r = if b { Result::ok(1) } else { Result::err("no") }`, then `r = Result::ok("x")` | E0000: a `Result[Int, String]` | `var r: Result[Object, String] = ...` |
| `val rs = [Result::ok(1), Result::err("no")]`, used as a `List[Object]` | E0000: a `List[Result[Int, String]]` | `val rs: List[Object] = ...` |
| `w match { case W(s: String) => 5 }`, with other values in `W` | E0129, or E0042 on a sealed type | a case for the rest, or `case _ =>` |
| `val l = [a]` in `case Pair(a, _) =>` after `case Pair(null, _) =>`, used as a `List[String?]` | E0000: a `List[String]` | `val l: List[String?] = ...` |
| `if c { ints } else { log(); [] }`, used as a `List[Object]` | E0005 or E0000: a `List[Int]` | `val r: List[Object] = ...` |
| `val l = [Option::of(s)]`, where `s` is a `String?`, used as a `List[Option[String?]]` | E0000: a `List[Option[String]]` (likewise `Result::ofNullable`) | `val l: List[Option[String?]] = ...` |
| `if t is Node { val l = [t] }` for a `var t: Tree`, `l` used as a `List[Tree]` | E0000: a `List[Node]` | `val l: List[Tree] = [t]` |
| `val s = xs.stream().collect(Collectors::toList())`, with `xs: List[Int]`, used as a `List[Object]` | E0000: a `List[Int]` | `val s: List[Object] = ...` |
| `val xs = [1, 2.5]`, used as a `List[Object]` | E0000: a `List[Double]` | `val xs: List[Object] = ...` |
| `[a, b]` of two unlike `Result`s, used as a `List[Object]` | E0000: a `List[Result[Object, String]]` | `val xs: List[Object] = ...` |
| `val l = [s]` after `if s == "a"` or `if s?.isEmpty() ?: true { return }`, used as a `List[String?]` | E0000: a `List[String]` | `val l: List[String?] = ...` |

## Classes, records and enums

| Before | Now | Write |
|---|---|---|
| `override def dec(k: Int?)` over `dec(k: Int)` | E0068 | the same parameter types as the base |
| `def n(x: Int)` for an abstract `n(x: JInteger)` | E0037 | `def n(x: JInteger)` |
| `abstract def f(n: Int = "x")` | E0000: the default is checked | a default of the right type |
| `new A(9)` or `a.f(b = 3, a = 7)` on a `protected` member | E0013, as with every argument given | the member under `public:` |
| `record R(hashCode: Long)`, also `toString` and `getClass` | E0010 | another name |
| `def toString(): String?` in a record | E0000, or E0104 for an `Int` | `def toString(): String` |
| `val unit: Int = 1` in an enum with `case` cases | E0121; it was dropped | `static def unit(): Int = 1` |
| two `instance Show[Int]` in one program, in any modules | E0097 | one of them |
| `internal def helper()` at the top level, called from another module | E0005 or E0013 | no `internal` |
| `val b: B = () -> 1`, where `B` has two methods to write and one of them is inherited | E0005 | `new B { def f() = 1; def g() = 2 }` |

## Calls that fit several methods

A call may now be E0006, because more overloads are considered, as in Java. Say which one you mean.

| Before | Now | Write |
|---|---|---|
| `g("a")`, with `g(c: CharSequence)` and `g[T](c: Comparable[T])` | E0006 | `g("a" as CharSequence)` |
| `f(1)`, with `f(n: Long)` and two `f(n: Int, ...)` with defaults | E0006 | `f(1L)` |
| `"a".k { "v" }`, with a `Supplier` and a `Callable` overload | E0006 | a typed value: `val s: Supplier[String] = ...` |
| `b(arg0 = 1, arg1 = 2)` | E0043 | the parameters' own names |
| `val n: List[String[]] = JList::of(sa)`, with `sa: String[]` | E0000 | `JList::of[String[]](sa)` |

## Contracts and tools

| Before | Now | Write |
|---|---|---|
| `c.t = 5`, where an `invariant` or `history` of its class names `t` | E0110 | a method or constructor of that class |
| `old(n)` inside a lambda of a `history` | E0107 | `((o: Int) -> n >= o).call(old(n))` |
| a `tool` whose called code has an effect that `requires` does not list | E0077 | the capability the error names |
| a `tool` that lists a capability nothing uses | E0078 | `requires` without it |

A `tool` now also counts overriding methods, static initializers and the `close()` of a `try (val r = ...)`.

## Library

| Before | Now |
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
| `pair[0]`, `pair[1]` of a `zip` | `pair.first()`, `pair.second()` |
| `Stats::sumInt(xs)`, `Stats::sumLong(xs)` | `Stats::sum(xs)` |
| `xs.sum()` used as a `Double` | `(xs.sum() as Double)` |
| `sum` of a `List[Short]` or `List[Number]` (E0119) | `xs.sumBy { x -> x.doubleValue() }` |
| `val h: Map[String, Object] = req.headers()` | `val h: Map[String, String] = req.headers()` |

- `Colls`, `Iterables`, `Maps` and `Sets` are gone: naming one is E0003. A method call on `null` throws, where these read an empty collection.
- **From Java:** read `Http.Response` with `status()`, `body()` and `headers()`; its fields are private. `Result.Ok` and the library's other records are plain classes, so use `value()` in place of a record pattern.

## Changes without an error

These programs still compile and may now do something else. Search your code for them.

| Program | Before | Now | For the old result |
|---|---|---|---|
| `0x1B`: `B` is a hex digit | 1 | 27 | `1B` |
| `[1, 2].sumBy { x -> x } / 2` | 1.5 | 1, as integers divide | `[1, 2].averageBy { x -> x }` |
| `Strings::split("a,b,", ",").size` | 2 | 3: the empty end is kept | `Regex::split(s, ",", 0)`, or `Strings::lines(s)` for lines |
| `xs.take(2)`, `xs.map(f)` and the like | some unmodifiable, or `xs` itself | always a new list you can change | `java.util.Collections::unmodifiableList(...)` |
| `foreach p: Object in xs.zip(ys)`, then `p as List` | a list | `ClassCastException` | `p as Pair` |
| `f("a")`, with `f(o: Object)` and `f[T](c: Comparable[T])` | the first | the second | `f("a" as Object)` |
| `JList::of(sa).size()`, with three strings in `sa: String[]` | 1 | 3 | `JList::of[String[]](sa)` |
| `def dec(k: Int?)` beside an inherited `dec(k: Int)` | an override | an overload (W0030) | `override def dec(k: Int)` |
| `val m: Int = n` in `class C(n: Int) extends P(n + 1)`, where `P` has a field `n` | the field | the parameter | `this.n` |
| a local function that calls a later local one with an outer function's name | the outer one | the local one | another name for the local one |
| `Server` after `import { geo.* }`, where module `geo` has a `Server` | `onion.Server` | `geo.Server` | `import { onion.Server }` |
| `def main(path: String): Int { return 1 }` | exit code 0 | exit code 1 | `void` as the return type |
| `name = "Alice"` in a `config` file | the quotes are kept | `Alice` | `name = "\"Alice\""` |
| a `json`, `yaml` or `config` document without a key whose component has a default | a defect, or `null` | the default | a component without a default |
| `opts.intOption("count", 3)` for `--count abc` | 3 | `IllegalArgumentException` | a `catch` that gives 3 |
| a `db.transaction` block that returns `Result.Err` | its updates are kept | they are rolled back | updates outside the transaction |
| a request body over 10 MiB sent to `Server` | read | refused with 413 | `server.maxBodySize(...)` |
| `:id` in a path given to `server.handle` | only itself | any segment | a path without `:` |
| `m["n"] == 3`, or `case 3` in a `match`, for `Json::parse("{\"n\": 3}") as Map[String, Object?]` | `false`: JSON's 3 is a `Long` | `true` | `java.util.Objects::equals(m["n"], 3)` |
| `case Paint(RED, n)`, where `RED` is a constant, a value or a case without fields | takes every value, as a new variable `RED` | only a value equal to `RED` | a name with a small letter |
| `case [a, b]`, with `a` and `b` in scope | compares with their values | any list of two, as new variables | `` case [`a`, `b`] `` |
| `parse(line)`, with `def parse` in another file of the project | `Csv::parse` | the function of the project | `Csv::parse(line)` |
| `shapes[name] match { case Circle(r) => r; case Square(s) => s }` for an absent key | 0, or `null` | `NullPointerException` | `case null => 0` |
| `f()` in `def run(f: () -> Int)`, beside a `def f(): Int` of the file or class | the `def` | the parameter | another name, or `this.f()` |
| `new BigDecimal("1.0") == new BigDecimal("1.00")` | false | true: `==` compares the value | `a.equals(b)` |
| `show([1, 2])`, with `show[T](x: T)` and `show[E](xs: List[? extends E])` | the first | the more specific one, with `List` | `show([1, 2] as Object)` |
| `f(() -> "a")`, with `f(x: Object)` and `f(x: Supplier[String])`; also for extension methods | the first | the second | `f((() -> "a") as Object)` |
| `pick(1)`, with `pick(a: Int)` and `pick(a: Int, b: Int = 2)`; also when the first is inherited | the second, for a method or a function | the first, which needs no default | `pick(1, 2)` |
