# 1.0 への移行

Onion は 1.0 の前に、構文とライブラリを整理しています。影響を受けるプログラムがまだ少ないうちに済ませるためです。このページに、その変更と新しい書き方をすべて載せています。

1.0 以降は互換性を約束します。1.x でコンパイルできるプログラムは、その後の 1.x でもコンパイルでき、意味も変わりません。

## 更新の手順

1. `onion migrate src/ tests/` を実行します。[最初の表](#what-onion-migrate-rewrites)の書き換えを行います。
2. コンパイルします。ほかの変更のほとんどはエラーになり、書き方が示されます。下の表に分野ごとに載せています。
3. [エラーの出ない変更](#changes-without-an-error)を読みます。コンパイラはこれらの場所を示しません。
4. 古いクラスファイルをコンパイルし直します。削除または変更されたライブラリのメソッドを呼ぶものは、実行時に失敗します。

## `onion migrate` が書き換えるもの {#what-onion-migrate-rewrites}

| 以前 | 現在 |
|---|---|
| `select x { case 1, 2: a; else: b }` | `x match { case 1 \| 2 => a; case _ => b }` |
| `case s is String:` | `case s: String =>` |
| `case n when n > 0:` | `case n if n > 0 =>` |
| 変数と比べる `case limit:` | `` case `limit` => `` |
| `do[Option] { a <- f(); ret a }` | `do[Option] { a <- f(); yield a }` |
| `self.name` | `this.name` |
| `law same(p: Pt) { e }` | `static def same(p: Pt): Boolean ensures result = e` |
| `example { e }` | `static def example1(): Boolean ensures result = e` |
| `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)`（終わりの値を含みません） |

- `#{...}` の中のコードも書き換えます。コメントとただの文字列は変えません。
- 判断できない場所は元のまま残し、その行を表示します。
- `yield` は予約語になりました。Java のメソッドは ``Thread::`yield`()`` と呼びます。
- 手で直すもの: `--law-seed` と `--law-samples` は `--contract-seed` と `--contract-samples` に、`--no-check-laws` は `--contracts off` に変わりました。

次の変更には書き換えの規則がありません。直し方を選べるのはあなただけだからです。

- **`var` は最初に決まった型を保ちます**（後の代入で E0000）。`var r: Result[Object, String]` のように、広い型を宣言してください。どの型が正しいかは、後で何を代入するかで決まります。
- **`null` に対する `match` は例外を投げます**（`NullPointerException`。コンパイルエラーは出ません）。`case null => ...` を足してください。値がないときに何を返すかは、あなたが決めることです。`null` は実行時にしか現れないので、コンパイラには見えません。
- **絞り込み（narrowing、条件で型を狭めること）と `is` は、使う場所で効きます**（絞り込んだ値を広い型のリストや変数に入れると E0000）。表「[より正確に決まるようになった型](#types-that-are-found-more-exactly)」のとおり、広い型を宣言してください。
- **トップレベルの `internal def` は、そのモジュールの中だけで使えます**（ほかのモジュールから呼ぶと E0005 か E0013）。`internal` を外すか、外から呼ぶのをやめてください。その関数を共有するつもりだったかは、あなたにしか分かりません。
- **自分のモジュールのクラスが、onion のクラスより先に選ばれます**（`import { geo.* }` の後の `Server` は `geo.Server` です。エラーが出ないことも多いです）。`import { onion.Server }` を足すか、自分のクラスの名前を変えてください。どのファイルがどちらの `Server` を指すかは、あなたにしか分かりません。

## 数値

| 以前 | 現在 | 書き方 |
|---|---|---|
| `1 - 2147483648` | 範囲外のエラー。以前は値が一周していました | `1 - 2147483648L` |
| `-2147483648 as Long` | 範囲外のエラー。`as` は `-` より強く結び付きます | `-2147483648L` |
| `val m: Byte = 255B` | 範囲外のエラー | `0b11111111B` |
| `val p: Short = 40000S` | 範囲外のエラー | `val p: Int = 40000` |
| `Byte` の `b` に対する `val n: Byte = -b` | E0000。`-b` は `Int` です | `(-b) as Byte` |

## null

| 以前 | 現在 | 書き方 |
|---|---|---|
| `xs: List[Int]` への `xs.add(null)` | E0000 | 型を `List[Int?]` にする |
| `["a", null][0].length()` | E0070。リストは `List[String?]` です | `?.length()` |
| `total(xs: List[Int])` への `total([1, null])` | E0005 | `total(xs: List[Int?])` |
| `val n: String = names.find { ... }` | E0070 | `names.find { ... } ?: "nobody"` |
| `val n: Int = xs.reduce { a, b -> a + b }` | E0070 | `xs.reduce(0) { a, b -> a + b }` |
| `val n: Int = Json::getInt(obj, "n")` | E0070 | `Json::getIntOr(obj, "n", 0)` |
| `req.header("X").trim()` | E0070 | `req.header("X")?.trim()` |
| `db.queryOne(sql).size()` | E0070 | `db.queryOne(sql)?.size() ?: 0` |
| どのコンストラクタも値を入れない `var name: String` | E0130 | `var name: String = ""`、または `String?` |

- リストの `first`・`last`・`head`・`maxBy`・`minBy` も null になることがあります。値が必ずあるときは `xs[0]` と書くか、`!!` を付けます。
- `db.queryValue` は `Object?` です。ほかの呼び出しは [null 安全のガイド](../guide/null-safety.md#library-calls-that-can-return-null)にあります。

## より正確に決まるようになった型 {#types-that-are-found-more-exactly}

| 以前 | 現在 | 書き方 |
|---|---|---|
| `val adj = [[1, 2], []]` のあとの `adj.add("x")` | E0005。`List[List[Int]]` です | `val adj: List[Object] = ...` |
| `val xs = [new Circle(1), new Square(2)]` を `List[Object]` として使う | E0000。`List[Shape]` です | `val xs: List[Object] = ...` |
| `val xs = [[1], ["a"]]` を `List[Object]` として使う | E0000。`List[List[Object]]` です | `val xs: List[Object] = ...` |
| `var xs = (1..3).map { ... }` のあと、`xs` に `TreeSet` を入れる | E0000。`List[Int]` です | `var xs: Iterable[Int] = ...` |
| `val c: Option[Int] = if b { some } else { other }`（`other` は `Option[String]`） | その分岐で E0000 | 両方の分岐を同じ型にする |
| `p: P[String, Int]` に対する `val r: P[Object, Int] = p.copy(y = 3)` | E0000 | `new P[Object, Int](p.x(), 3)` |
| ジェネリックなクラスの中の `t = u`（`t: T`、`u: U`） | E0000 | 本当に `T` なら `t = (u as T)` |
| `class Mid[U] extends Box[U]` の中の `get().toString()` | E0057。`U` は null かもしれません | `get()?.toString()` |
| `String?` の `var` である `s` に `s = "a"` と代入したあとの `val l = [s]` を `List[String?]` として使う | E0000。`List[String]` です | `val l: List[String?] = ...` |
| `if t.due() != null` のあとの `val l = [t.due()]` を `List[String?]` として使う | E0000。`List[String]` です | `val l: List[String?] = ...` |
| `case null =>` のあとの `case k =>` で、`val l = [k]` を `List[Int?]` として使う | E0000。`List[Int]` です | `val l: List[Int?] = ...` |
| `var r = if b { Result::ok(1) } else { Result::err("no") }` のあとの `r = Result::ok("x")` | E0000。`Result[Int, String]` です | `var r: Result[Object, String] = ...` |
| `val rs = [Result::ok(1), Result::err("no")]` を `List[Object]` として使う | E0000。`List[Result[Int, String]]` です | `val rs: List[Object] = ...` |
| `w match { case W(s: String) => 5 }` で、`W` がほかの値も持てる | E0129。sealed な型では E0042 | 残りのケース、または `case _ =>` |
| `case Pair(null, _) =>` のあとの `case Pair(a, _) =>` で、`val l = [a]` を `List[String?]` として使う | E0000。`List[String]` です | `val l: List[String?] = ...` |
| `if c { ints } else { log(); [] }` の結果を `List[Object]` として使う | E0005 か E0000。`List[Int]` です | `val r: List[Object] = ...` |
| `String?` の `s` で `val l = [Option::of(s)]` とし、`List[Option[String?]]` として使う | E0000。`List[Option[String]]` になる（`Result::ofNullable` も同じ） | `val l: List[Option[String?]] = ...` |
| `var t: Tree` を `if t is Node` で確かめたあとの `val l = [t]` を `List[Tree]` として使う | E0000。`List[Node]` です | `val l: List[Tree] = [t]` |
| `xs: List[Int]` の `val s = xs.stream().collect(Collectors::toList())` を `List[Object]` として使う | E0000。`List[Int]` です | `val s: List[Object] = ...` |
| `val xs = [1, 2.5]` を `List[Object]` として使う | E0000。`List[Double]` です | `val xs: List[Object] = ...` |
| 型の違う `Result` を並べた `[a, b]` を `List[Object]` として使う | E0000。`List[Result[Object, String]]` です | `val xs: List[Object] = ...` |
| `if s == "a"` の中や `if s?.isEmpty() ?: true { return }` のあとの `val l = [s]` を `List[String?]` として使う | E0000。`List[String]` です | `val l: List[String?] = ...` |

## クラス・レコード・enum

| 以前 | 現在 | 書き方 |
|---|---|---|
| `dec(k: Int)` に対する `override def dec(k: Int?)` | E0068 | 親と同じ引数の型 |
| 抽象メソッド `n(x: JInteger)` に対する `def n(x: Int)` | E0037 | `def n(x: JInteger)` |
| `abstract def f(n: Int = "x")` | E0000。デフォルト値も検査されます | 正しい型のデフォルト値 |
| `protected` なメンバーへの `new A(9)` や `a.f(b = 3, a = 7)` | E0013。引数をすべて渡したときと同じです | メンバーを `public:` に移す |
| `record R(hashCode: Long)`。`toString` と `getClass` も同じ | E0010 | 別の名前 |
| レコードの `def toString(): String?` | E0000。`Int` なら E0104 | `def toString(): String` |
| `case` を持つ enum の `val unit: Int = 1` | E0121。以前は無視されていました | `static def unit(): Int = 1` |
| 1つのプログラムに2つの `instance Show[Int]`（モジュールが違っても同じ） | E0097 | どちらか1つ |
| トップレベルの `internal def helper()` を別のモジュールから呼ぶ | E0005 または E0013 | `internal` を外す |
| `val b: B = () -> 1`（`B` に実装すべきメソッドが2つあり、片方は継承したもの） | E0005 | `new B { def f() = 1; def g() = 2 }` |

## 複数のメソッドに当てはまる呼び出し

Java と同じように、より多くのオーバーロードが候補になりました。そのため、呼び出しが E0006 になることがあります。どれを呼ぶのかを書いてください。

| 以前 | 現在 | 書き方 |
|---|---|---|
| `g(c: CharSequence)` と `g[T](c: Comparable[T])` への `g("a")` | E0006 | `g("a" as CharSequence)` |
| `f(n: Long)` と、デフォルト値のある2つの `f(n: Int, ...)` への `f(1)` | E0006 | `f(1L)` |
| `Supplier` を取るものと `Callable` を取るものへの `"a".k { "v" }` | E0006 | 型を付けた値: `val s: Supplier[String] = ...` |
| `b(arg0 = 1, arg1 = 2)` | E0043 | 引数の本当の名前 |
| `sa: String[]` に対する `val n: List[String[]] = JList::of(sa)` | E0000 | `JList::of[String[]](sa)` |

## 契約とツール

| 以前 | 現在 | 書き方 |
|---|---|---|
| クラスの `invariant` か `history` が `t` を使うときの `c.t = 5` | E0110 | そのクラスのメソッドかコンストラクタ |
| `history` のラムダの中の `old(n)` | E0107 | `((o: Int) -> n >= o).call(old(n))` |
| 呼び出すコードの効果が `requires` にない `tool` | E0077 | エラーが示す権限 |
| 使われない権限を並べた `tool` | E0078 | その権限を除いた `requires` |

`tool` は、オーバーライドしたメソッド、static な初期化、`try (val r = ...)` の `close()` の効果も数えるようになりました。

## ライブラリ

| 以前 | 現在 |
|---|---|
| `Colls::map(xs, f)`、`Iterables::map(xs, f)` | `xs.map(f)` |
| `Maps::filter(m, f)`、`Sets::union(a, b)` | `m.filter(f)`、`a.union(b)` |
| `Colls::listOf(1, 2)`、`Iterables::listOf(1, 2)` | `[1, 2]` |
| `Colls::mapOf(Colls::entry("a", 1))` | `["a": 1]` |
| `Colls::setOf(1, 2)`、`Sets::of(1, 2)` | `[1, 2].toSet` |
| `Colls::emptyList()`、`Iterables::newList(n)` | `[]` |
| `Colls::emptyMap()`、`Maps::newMap()` | `[:]` |
| `Colls::entry(k, v)` | `Map::entry(k, v)` |
| `Colls::range(0, 5)`、`Colls::rangeWithStep(0, 10, 2)` | `0..<5`、`(0..<10).step(2)` |
| `Iterables::sort(xs, comparator)` | `xs.sortedBy { x -> key }` |
| `foreach p: List[Object] in xs.zip(ys)` | `foreach (x, y) in xs.zip(ys)` |
| `zip` の結果の `pair[0]`、`pair[1]` | `pair.first()`、`pair.second()` |
| `Stats::sumInt(xs)`、`Stats::sumLong(xs)` | `Stats::sum(xs)` |
| `Double` として使う `xs.sum()` | `(xs.sum() as Double)` |
| `List[Short]` や `List[Number]` の `sum`（E0119） | `xs.sumBy { x -> x.doubleValue() }` |
| `val h: Map[String, Object] = req.headers()` | `val h: Map[String, String] = req.headers()` |

- `Colls`・`Iterables`・`Maps`・`Sets` はなくなりました。名前を書くと E0003 です。これらは `null` を空のコレクションとして扱いましたが、`null` に対するメソッド呼び出しは例外になります。
- **Java から使うとき:** `Http.Response` は `status()`・`body()`・`headers()` で読みます。フィールドは private です。`Result.Ok` などのライブラリのレコードは普通のクラスなので、レコードパターンの代わりに `value()` を使います。

## エラーの出ない変更 {#changes-without-an-error}

次のプログラムは今もコンパイルできますが、動作が変わることがあります。自分のコードを検索してください。

| プログラム | 以前 | 現在 | 以前の結果にするには |
|---|---|---|---|
| `0x1B`。`B` は16進の数字です | 1 | 27 | `1B` |
| `[1, 2].sumBy { x -> x } / 2` | 1.5 | 1。整数の割り算です | `[1, 2].averageBy { x -> x }` |
| `Strings::split("a,b,", ",").size` | 2 | 3。末尾の空も残ります | `Regex::split(s, ",", 0)`。行に分けるなら `Strings::lines(s)` |
| `xs.take(2)`、`xs.map(f)` など | 変更できないものや、`xs` 自身のことがありました | いつも、変更できる新しいリスト | `java.util.Collections::unmodifiableList(...)` |
| `foreach p: Object in xs.zip(ys)` のあとの `p as List` | リスト | `ClassCastException` | `p as Pair` |
| `f(o: Object)` と `f[T](c: Comparable[T])` への `f("a")` | 1つ目 | 2つ目 | `f("a" as Object)` |
| `sa: String[]` に文字列が3つあるときの `JList::of(sa).size()` | 1 | 3 | `JList::of[String[]](sa)` |
| 継承した `dec(k: Int)` と並ぶ `def dec(k: Int?)` | オーバーライド | オーバーロード（W0030） | `override def dec(k: Int)` |
| `P` にフィールド `n` があるときの、`class C(n: Int) extends P(n + 1)` の `val m: Int = n` | フィールド | 引数 | `this.n` |
| 外側の関数と同じ名前の、後ろのローカル関数を呼ぶローカル関数 | 外側の関数 | ローカル関数 | ローカル関数を別の名前にする |
| モジュール `geo` に `Server` があるときの、`import { geo.* }` のあとの `Server` | `onion.Server` | `geo.Server` | `import { onion.Server }` |
| `def main(path: String): Int { return 1 }` | 終了コード 0 | 終了コード 1 | 戻り値の型を `void` にする |
| `config` ファイルの `name = "Alice"` | 引用符も値に入る | `Alice` | `name = "\"Alice\""` |
| デフォルト値のある要素のキーがない `json`・`yaml`・`config` の文書 | 欠陥、または `null` | デフォルト値 | デフォルト値のない要素 |
| `--count abc` に対する `opts.intOption("count", 3)` | 3 | `IllegalArgumentException` | 3 を返す `catch` |
| `Result.Err` を返す `db.transaction` のブロック | 更新が残る | 更新が取り消される | トランザクションの外で更新する |
| `Server` に送られた、10 MiB を超える本文 | 読む | 413 で断る | `server.maxBodySize(...)` |
| `server.handle` に渡すパスの `:id` | その文字だけ | どの区切りにも一致する | `:` のないパス |
| `Json::parse("{\"n\": 3}") as Map[String, Object?]` のあとの `m["n"] == 3` や、`match` の `case 3` | `false`。JSONの3は `Long` です | `true` | `java.util.Objects::equals(m["n"], 3)` |
| `case Paint(RED, n)`。`RED` は定数、値、フィールドのないケースのどれかです | 新しい変数 `RED` として、どの値にも合う | `RED` と等しい値にだけ合う | 小文字で始まる名前 |
| `case [a, b]`。`a` と `b` はスコープにあります | その値と比べる | 要素が2つのリストすべてに合い、新しい変数になる | `` case [`a`, `b`] `` |
| `parse(line)`（プロジェクトの別のファイルに `def parse` がある） | `Csv::parse` | プロジェクトの関数 | `Csv::parse(line)` |
| キーがないときの `shapes[name] match { case Circle(r) => r; case Square(s) => s }` | 0 か `null` | `NullPointerException` | `case null => 0` |
| ファイルかクラスに `def f(): Int` があるときの、`def run(f: () -> Int)` の中の `f()` | `def` の関数 | 引数 | 別の名前にするか、`this.f()` |
| `new BigDecimal("1.0") == new BigDecimal("1.00")` | false | true。`==` は値を比べます | `a.equals(b)` |
| `show[T](x: T)` と `show[E](xs: List[? extends E])` があるときの `show([1, 2])` | 前者を呼ぶ | より具体的な、`List` の方を呼ぶ | `show([1, 2] as Object)` |
| `f(x: Object)` と `f(x: Supplier[String])` があるときの `f(() -> "a")`。拡張メソッドでも同じです | 前者を呼ぶ | 後者を呼ぶ | `f((() -> "a") as Object)` |
| `pick(a: Int)` と `pick(a: Int, b: Int = 2)` があるときの `pick(1)`。前者が継承したものでも同じです | メソッドと関数では後者を呼ぶ | デフォルト値の要らない前者を呼ぶ | `pick(1, 2)` |
