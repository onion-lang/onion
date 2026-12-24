# 1.0 への移行

Onion は、まだ影響が小さいうちに、1.0 の前に構文と API を整理しています。
互換性を壊す変更を、コードの直し方と一緒にここにまとめます。

1.0 以降は互換性を約束します。1.x でコンパイルできるプログラムは、
その後の 1.x でもコンパイルでき、意味も変わりません。

## `select` は `match` になりました

パターンマッチは Scala と同じ形で書きます。値、`match`、`=>` を使うケースの順です。

```onion
// 以前
select shape {
  case c is Circle when c.r() > 10: println("big")
  case 1, 2: println("small")
  else: println("other")
}

// 現在
shape match {
  case c: Circle if c.r() > 10 => println("big")
  case 1 | 2 => println("small")
  case _ => println("other")
}
```

| 以前 | 現在 |
|---|---|
| `select x { ... }` | `x match { ... }` |
| `case 1, 2:` | `case 1 \| 2 =>` |
| `case s is String:` | `case s: String =>` |
| `case n when n > 0:` | `case n if n > 0 =>` |
| `else:` | `case _ =>` |

- **プロジェクト全体を書き換える:** `onion migrate src/ tests/` がすべての `select` を書き換えます。`#{...}` の中も対象です。
- **表示されるもの:** 古い `select` は構文エラーになり、新しい書き方が示されます。
- **`case` に書く名前:** 小文字で始まる名前は値を束縛します。変数と比べるときはバッククォートで囲みます: `` case `limit` => ``。`onion migrate` が自動で囲みます。
- **使えるようになった名前:** `select` と `when` は普通の名前に戻りました。`match` がキーワードになるのは、値と `{` の間だけです。

## `ret` は `yield` になりました

`do` ブロックの最後の値は `yield` で書きます。

```onion
// 以前
val sum = do[Option] { a <- getA(); b <- getB(); ret a + b }

// 現在
val sum = do[Option] { a <- getA(); b <- getB(); yield a + b }
```

- **変わったこと:** `yield` は予約語になりました。`ret` は普通の識別子に戻りました。
- **表示されるもの:** 古いコードでは「ローカル変数 ret が見つかりません」と表示され、`yield` を使うようヒントが出ます。
- **`yield` という名前の Java メソッド:** バッククォートで呼び出します（例: ``Thread::`yield`()``）。
- **プロジェクト全体を書き換える:** `onion migrate src/ tests/`（ファイルやディレクトリを任意に指定できます）。
  書き換えるのは `do` ブロックの `ret` だけです。`ret` という名前の変数・文字列・コメントは変えません。

## `Byte`・`Short`・`Char` への単項 `-` と `+` は `Int` になります

以前は `Byte` の `-b` が `Byte` のままで、値が一周していました。そのため `-b` と `0 - b` の結果が食い違っていました。今は `-x` と `+x` は `Int` です。Java と同じで、`~x` や二項演算子とも揃います。

| 書いたもの | 以前 | 今 |
|---|---|---|
| `val n: Byte = -b` | `Byte`（値が一周する） | E0000。`(-b) as Byte` と書いてください |
| `Char` への `-c` | `-97` を持つ `Char` | `Int` の `-97` |
| `val h: Byte = -128B` | 動く | 動く（リテラルは型を保つ） |


## `2147483648` の直前には `-` が必要になりました

リテラル `2147483648`（と `9223372036854775808L`）は、`-2147483648` のように単項 `-` のオペランドそのものである場合だけ有効です。
それ以外の場所では、以前は黙って最小値に化けていました。

```onion
// 以前: コンパイルでき、意外な値になっていた
val a = 1 - 2147483648          // -2147483647（ラップアラウンドによる）
val b = -2147483648 as Long     // 2147483648: `as` は `-` より強く結合する
val c = -2147483648 / 2         // 1073741824: `/` は `-` より強く結合する

// 現在
val a = 1 - 2147483648L         // または 1L - 2147483648L
val b = -2147483648L            // または (-2147483648) as Long
val c = (-2147483648) / 2       // -1073741824
```

- **変わったこと:** 最小値の絶対値は、トークンではなく、それを符号反転する場所で検査します。
- **表示されるもの:** リテラルの位置に「整数リテラルがIntの範囲(-2147483648..2147483647)を超えています -- Long型リテラルにするには末尾にLを付けてください。」と表示されます（`L` 付きなら Long の範囲のメッセージです）。
- **引き続き使えるもの:** `-2147483648`、`x + -2147483648`、`3 * -2147483648`、`-9223372036854775808L`、`0x80000000` のような 16 進数・2 進数のビットパターン。

## 10進数の `B`/`S` リテラルは符号付きの範囲に収める必要があります

10進数の `Byte` リテラルは -128..127、10進数の `Short` リテラルは -32768..32767 の範囲になりました。
Java と同じです。以前は、範囲外の値が黙って桁あふれしていました。

```onion
// 以前: コンパイルが通り、意外な値になる
val mask: Byte = 255B           // -1
val port: Short = 40000S        // -25536
val n = -128B as Int            // 128: `as` は `-` より強く結合する

// 現在
val mask: Byte = 0b11111111B    // -1。ビットパターンとして書く
val port: Int = 40000           // Short には 40000 は入らない
val n = (-128B) as Int          // -128
```

- **変更点:** `2147483648` と同じく、`128B` と `32768S` は `-` のオペランドそのものである場合だけ有効です。
- **表示されるエラー:** リテラルの位置に「整数リテラルがByteの範囲(-128..127、またはビットパターンとして0b11111111まで)を超えています -- ...」が出ます（`S` サフィックスなら Short）。
- **引き続き使えるもの:** `0b11111111B` のような2進数のビットパターンと、`0xFFFFS` のように `S` を付けた16進数。
- **16進数と `B`:** 16進数リテラルの `B` は数字であり、接尾辞ではありません。`0xAB` は Int の 171、`0xFFB` は Int の 4091 です。Byte にしたいときは `0b11111111B` か `-1B` と書いてください。
  - そのようなリテラルが Byte に収まらなくなった箇所（`val x: Byte = 0xFFB`、Byte 引数への `f(0xFFB)`）では、エラーにその理由を示すヒントが付きます。
  - まだ収まる箇所では何も報告されず、値だけが変わります。`bs[0] = 0x1B` は 27 を格納し（以前は 1）、`val y = 0x7FB` は 2043 です（以前は Byte の 127）。末尾が `B` の16進数リテラル（`0x...B`）をコードから検索してください。

## `config` ファイルの引用符付き `String` は、引用符を外して読むようになりました

`shape name = config` のレコードは、二重引用符で囲まれた `String` の値を、引用された文字列として読みます。
これで、前後の空白を持つ値も `print` と `parse` を往復できます。

```text
# 以前: 引用符も値の一部だった
name = "Alice"          # "Alice" と読む（7 文字）

# 現在
name = "Alice"          # Alice と読む（5 文字）
name = "  Alice  "      #   Alice   と読む（空白を保つ）
name =   Alice          # Alice と読む（引用符のない値はこれまでどおり trim）
name = "\"Alice\""      # "Alice" と読む（引用符を文字として残す書き方）
```

- **変わったこと:** 引用符の中では、`\"` が引用符、`\\` がバックスラッシュです。
  それ以外のバックスラッシュはそのまま残るので、`"C:\temp"` は `C:\temp` と読みます。
- **表示されるもの:** 引用符を文字として使っていたファイルもそのまま parse に成功します。
  そのため、エラーもヒントも出ません。値の外側の引用符が消えるだけです。
  設定ファイルの中から `"` で始まる値を探してください。
  閉じる `"` のない値や、中に裸の `"` がある値（`"a" and "b"`）は、行番号付きの `Defect` になります。
- **対象は `String` 成分だけです:** `Int` や `Boolean` などのスカラーは、これまでどおりに読みます。

## 型 `T` の場所には `T` しか入らなくなりました

ジェネリッククラスの中で、型パラメータ `T` で型付けしたフィールド・ローカル変数・引数への代入と初期化、
`: T` と宣言したメソッドの戻り値には、型 `T` の値だけが入ります。Java と同じです。
以前は `T` の上限に合う値なら何でも入り、次に読んだところで `ClassCastException` が出ていました。

```onion
class S[T, U] {
  var t: T
  var u: U
public:
  def this(x: T, y: U) { t = x; u = y }

  // 以前: コンパイルが通り、new S[String, Integer]("a", 1) で t を次に読むと例外になる
  def f(): void { t = u }

  // 現在: 値が本当に T なら、検査なしのキャストを自分で書く
  def g(): void { t = (u as T) }
}
```

- **変わったこと:** 無関係な型変数（`U`）、上限の型（`Object`、`CharSequence`）、
  具体的な型（`"x"`）の値は、`T` の場所に入らなくなりました。
- **表示されるエラー:** 値の位置に「E0000 型 T が期待されている箇所に、型 U を使用しました。」が出ます。
- **引き続き使えるもの:** `T` の値、`T` を上限に持つ型変数（`[T, U extends T]` での `t = u`）、`null`、
  raw な Java の受け手に対する Java メソッドの引数（`(o as ArrayList).add(u)`）。
  そこから読み戻した値（`t = (o as ArrayList).get(0)`）は `T` ではないので、キャストが必要です。
- **同じ名前 `T` の型パラメータが二つある場合:** `class K[T]` の中のメソッドの `[T]` は、別の `T` です。
  このときエラーにはその旨のヒントが付きます。クラスの `T` を使うなら、メソッドの `[T]` を外してください。
- **呼び出し:** 継承したメソッド（`Mid[U] extends Box[U]` の中の `set(o)`）と、
  型変数で型付けした受け手（`xs: List[T]` に対する `xs.add(o)`、`b: Box[T]` に対する `b.set(o)`）では、引数も検査します。
- **`T?` の場所:** `T` の場所に入るものに加えて、`null` と `T?` が入ります。
  そのため `o: T?` への `o = u`、`o = uo`（`uo: U?`）、`o = "x"` も `E0000` になります（#2332）。
  `T?` 型のコンストラクタ引数（`def this(x: T?)` に対する `new Box[T](u)`）は、`T` 型の引数と同じく `E0021` になります。
- **添字代入とリテラル:** `List[T]` や `Map[K, T]` への `xs[0] = u`、`m["k"] = u` は、`xs.set(0, u)` と同じく `E0000` になります（#2332）。
  `List[T]` や `Map[K, T]` として使うリテラル `[u]`、`[t, u]`、`["k": u]` も `E0000` です。
  エラーにはリテラルの型（`List[U]`、型が混ざる場合は `List[Object?]`）が出ます。
  `List[Object]` が期待される場所では、`[t, u]` は今も使えます。値が本当に `T` なら `[(u as T)]` と書いてください。
- **継承したメンバーは `U` になりました:** `class Mid[U] extends Box[U]` の中で、継承した `get(): T` は `U` です（以前は `Object`）。
  `U` は null になりうるので、`get().toString()` は `E0057` になります。`Box` の中では以前からそうでした。
  `get()?.toString()` や `get() ?: 代わりの値` と書くか、`class Mid[U extends Object]` のように null でない上限を付けてください。
  Java のスーパークラスでも同じです。`class MyList[T] extends ArrayList[T]` の中の `get(0).toString()` も `E0057` になります。
- **`this` は `Mid[U]` です:** `class Mid[U]` の中の `this` は `U` を保ちます。
  `val me = this`、`id(this)`、`[this]`、`() -> this` を通しても同じです。
  そのため `same(this)` は継承した `same(o: Box[T])` に渡せ、`me.get()` は `U` です（以前は raw な `Mid` で、`me.get()` は `Object` でした）。
- **型引数が異なる分岐:** `if b { [t] } else { [u] }` は `List[?]` になります (#3255)。
  `Object` が期待される場所ではコンパイルできます。`List[T]` が期待される場所では、`[u]` の分岐が `E0000` になります。
- **`onion migrate` の書き換え規則はありません（意図的です）:** 機械的にできる書き換えは `(u as T)` の挿入だけです。
  それでは、この検査が見つけるバグをそのまま隠してしまいます。エラーを一つずつ読んで判断してください。
## 空の `[]` / `[:]` は、隣の要素の型になりました

リストリテラル、またはマップリテラルの値に空の `[]` / `[:]` があると、他の要素が揃っている型として扱います。
以前は、リテラル全体が `Object` に広がっていました。

```onion
val adj = [[1, 2], []]

// 以前: List[Object] なので、adj[1].add(5) は E0005 で、次の行はコンパイルできた
adj.add("header")

// 現在: List[List[Int]] なので、adj[1].add(5) はコンパイルでき、次の行は E0005
adj.add("header")

// 以前の型を保つには、型を注釈する
val xs: List[Object] = [[1, 2], []]
```

- **変わったこと:** 空のリテラルは、隣の要素の後に、その型で型付けされます。要素の評価順は、これまでどおりソースの順です。
- **表示されるもの:** 異なる種類の要素を混ぜたコードや、`List[Object]` の引数に渡したコードで、`List[List[Int]].add(String)`（または `Map[String, List[Int]].set(...)`）を示す `E0005` が出ます。
- **そのまま動くもの:** 明示した型注釈が優先されます。型の分かる隣の要素がないリテラル（`[[], []]`）は、これまでどおりです。

## 多重定義された拡張メソッドにラムダを渡したとき、宣言の順番で結果が変わらなくなりました

`extension` で同じ名前のメソッドを複数宣言した場合、ラムダ引数で選ばれる多重定義は、宣言の順番によらず同じになりました。
以前は、最初または最後に宣言された多重定義が実行されることがよくありました。
全体として、次のように変わります。

- **コンパイルできていた呼び出しで、別の多重定義が実行されることがあります。** クラスのメソッドが選ぶもの（下記の 1 点を除く）です。主に、引数の型を書いていないラムダが対象です。
- **コンパイルできていた呼び出しが E0006 になることがあります。** 2 つの多重定義が同じ程度に当てはまる場合です。
- **以前の多重定義を保つには:** ラムダの引数に型を書く、ほかの引数を `as` で渡す（`5 as Object`、`2 as Double`）、ラムダを型付きの値として渡す、またはどちらかのメソッド名を変えてください。

例:

| 多重定義 | 呼び出し | 以前 | 現在 | 以前の結果を保つには |
|---|---|---|---|---|
| `Object` 上の `z(f: (Object) -> void)`、`String` 上の `z(o: Object)` | `"abc".z((x: Object) -> …)` | `String` の `z(Object)` | E0006 | どちらかのメソッド名を変える |
| `c(n: Long, g: (Long) -> Long)`、`c(n: Object, g: (Long) -> Long)` | `"a".c(5, (x: Long) -> x * 2L)` | 順番により `obj` または `long:10` | E0006 | `long:10` には `"a".c(5L, …)`、`obj` には `"a".c(5 as Object, …)` |
| `k(s: Supplier[String])`、`k(c: Callable[String])` | `"a".k { "v" }` | 順番により `call` または `sup` | E0006 | `call` には `val c: Callable[String] = () -> "v"` として `"a".k(c)`、`sup` には同様に `val s: Supplier[String]` |
| `String` 上の `f(o: Object, g)`、`CharSequence` 上の `f(s: String, g)` | `"a".f("q", (x: Int) -> x)` | `strobj1` | E0006 | `"a".f("q" as Object, …)` |
| `outer(f: (Int) -> Int)`、`outer(f: Function[String, String])`（`import { java.util.function.Function }`） | `"a".outer { p -> ((q: Int) -> p).call(1) }` | 順番により `os:s` または `oi:1` | `oi:1` | `val g: Function[String, String] = (p: String) -> …` として `"a".outer(g)` |
| `r(f: () -> void)`、`r(o: Object)` | `"a".r { IO::print("") }` | 順番により `obj` または `fn` | `fn` | `val h: () -> void = () -> …` として `"a".r(h as Object)` |
| `m(n: Int, f: (Int) -> Int)`、`m(n: Object, f: (Object) -> Object)` | `"a".m(1, { x -> x })` | 順番により `obj:1` または `int:1` | `int:1` | `"a".m(1 as Object, { x -> x })` |
| `k(n: Int, f: (Int) -> Int): Int`、`k(n: Double, f: (Double) -> Double): Double` | `"a".k(2, { x -> x * 2 })` | `4.0`（`Double` のほう） | `4` | `"a".k(2, (x: Double) -> x * 2.0)` |
| `run(r: Runnable)`、`run(c: Callable[Object])` | `"a".run { IO::print("") }` | `callable:null` | `runnable` | 型付きの `Callable[Object]` の値を渡す |

- **変わったこと:** ラムダが当てはまる多重定義を、issue #2447 に書かれた 1 つの規則で順位付けします。
  これはクラスのメソッドの規則に、1 点を加えたものです。関数型の引数は、`Function` や `Comparator` のような SAM インターフェース（抽象メソッドが 1 つのインターフェース）より優先されます（`outer` の行）。
  クラスのメソッドでは、ここはまだ E0006 になります。クラスを同じ規則にそろえる作業は #2472 で扱います。
- **表示されるもの:** `E0006`（2 つのメソッドのどちらにも当てはまるという意味のエラー）が出ます。最後の列の直し方を示すヒントが付きます。
- **そのまま動くもの:** 当てはまる多重定義が 1 つだけの呼び出しと、ラムダ引数のない呼び出しです。

## 任意の Iterable に対する `map` / `filter` は `List` を返すようになりました

範囲、`map.values()`、その他 `List` でも `Set` でもない `Iterable` に対する `map` と `filter` は、`List` を返すようになりました。
以前は、結果はすでにリストでしたが、型は `Iterable` でした。

```onion
val evens = (1..10).filter { x -> x % 2 == 0 }
evens.size                         // 以前: E0004。現在: 5

var xs = (1..3).map { x -> x + 1 }
xs = new java.util.TreeSet[Int]()  // 以前: コンパイルできた。現在: E0000

// どの Iterable も保持できる変数にするには、型を宣言する
var ys: Iterable[Int] = (1..3).map { x -> x + 1 }
ys = new java.util.TreeSet[Int]()
```

- **変わったこと:** `Iterable` に対する `map(f)` と `filter(p)` は `List[T]` を返します。リストやセット自身の `map` / `filter` は変わりません。
- **表示されるもの:** `E0000`（型が合わないという意味のエラー）が出ます。`var xs: Iterable[Int] = ...` と宣言するよう促すヒントが付きます。
- **動作が変わるもの:** `Iterable` と `List` の両方に多重定義や拡張メソッドがある場合、結果に対する呼び出しは `List` の方を選びます。以前の選択を保つには、どちらかの名前を変えてください。
- **再コンパイルが必要なもの:** 古い `onion.jar` に対してコンパイルしたクラスがこれらのメソッドを呼ぶと、再コンパイルするまで `NoSuchMethodError` を投げます。
- **そのまま動くもの:** このようなパイプラインの後の `.toList()` は、これまでどおり動きます。結果は `Iterable` の引数や変数にもそのまま渡せます。

## `example` と `law` は契約の述語になりました

ビルド時に実行される検査は、`Boolean` を返して `ensures result` と述べる `static def` で書きます。
引数のある述語は、`law` と同じようにサンプリングして実行されます。

```onion
// Before
record Pt(x: Int, y: Int) from re"(-?\d+),(-?\d+)" {
  law roundtrip(p: Pt) { Pt::parse(Pt::format(p)) == p }
  example { Pt::parse("3,4") == new Pt(3, 4) }
}

// Now
record Pt(x: Int, y: Int) from re"(-?\d+),(-?\d+)" {
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::parse(Pt::format(p)) == p
  static def parsesThreeFour(): Boolean
    ensures result
    = Pt::parse("3,4") == new Pt(3, 4)
}
```

- **変わったこと:** `example` と `law` を削除しました。トップレベルでは `def name(): Boolean ensures result = expr`
  と書きます（`static` は付けません）。複数文の本体は、最後に `return` を置くブロックにします。
- **見えるもの:** 偽の述語は **E0113** になります。サンプルを作れない引数の型も、黙って通さず E0113 です。
  `--contracts` は既定で有効（`check`）です。
- **シードとサンプル数:** `--law-seed` と `--law-samples` は `--contract-seed` と `--contract-samples` になり、`--no-check-laws` は無くなりました（`--contracts off` を使います）。
- **`onion.Shape`:** 実装するクラスのファイルに述語は不要になりました（E0080 は廃止です）。
- **プロジェクト全体の更新:** `onion migrate src/` は、`law` と `example` をこの形に書き換えます。
  - 式1つの本体は `= expr` になります。それより長い本体はブロックのまま残し、最後の文の前に `return` を置きます。
  - 名前のない `example` は `example1`、`example2`、... と名付けます。名前は自由に変えてかまいません。
  - 書き換えてもコンパイルできないファイルは元のまま残し、その行を表示します。

## `invariant` や `history` が名指すフィールドは `this` を通してしか書けなくなりました

契約はプレビュー機能です（RFC #2557）。クラスの `invariant` や `history` が名指すフィールドは、
そのクラス自身のコードから `this` を通してだけ書けます。ほかのオブジェクトを通した書き込みは E0110 です。

```onion
class Clock {
public:
  var t: Int
  history t >= old(t)
  def this { t = 0 }
  def this(start: Int) { t = start }
  def advanceTo(k: Int): void { if k > t { t = k } }
}

// Before: compiled. Now: E0110 at `c`
//   val c = new Clock(); c.t = 5
// Now: pass the value to a constructor
val c = new Clock(5)

// Before: compiled. Now: E0110 at `o`
//   def sync(o: Clock): void { o.t = 9 }
// Now: call a method of that object; its own writes are checked
def sync(o: Clock): void { o.advanceTo(9) }
sync(c)
println(c.t)   // 9
```

- **変わったこと:** 各オブジェクトは自分の `invariant` と `history` を持ち、呼び出し1回ごとに検査されます。
  そのオブジェクトのメソッドの外からの書き込みは、この検査では追えません。
- **見えるもの:** `E0110`（契約フィールドへの書き込みを禁じるエラー）が出ます。キャレットは受け手（`o`、`c`、`cs[0]`）を指します。
  メッセージは、そのオブジェクトのメソッドを呼ぶか、コンストラクタで値を設定するよう促します。
- **そのまま動くもの:** クラス自身のメソッドでの `t = v`、`this.t = v`、`t++`、`t += 1` です。ラムダの中でも同じです。
  `o.t` を読むことは、どこからでもできます。
- **`onion migrate` の書き換え規則はありません（意図的です）:** 直すには受け手のクラスにメソッドかコンストラクタを足します。
  どれが合うかは設計の判断です。

## `tool` の `requires` が、本体の実行内容をより多く数えるようになりました

`onionc` は `tool` の `requires { ... }` を、本体が持つ効果（外の世界への作用）と照らし合わせます。
これまで見落としていた4つを数えるようになりました。
見落としに頼っていた tool は `E0077`（`requires` に足りない効果）か `E0078`（使われない能力）になります。

```onion
class Base {
public:
  def this {}
  def run(): Int = 1
}
class Loud extends Base {
public:
  def this {}
  override def run(): Int { IO::println("loud"); return 2 }
}

// Before: compiled. Now: E0077 at `b.run()`, "calling Loud.run"
//   tool go(): Int { val b: Base = new Base(); return b.run() }
// Now: declare what an override can do
tool go(): Int requires { console } {
  val b: Base = new Base()
  return b.run()
}
```

| tool がすること | 以前 | 今 |
|---|---|---|
| プログラムのクラスがオーバーライドするメソッドを呼ぶ（上の `b.run()`） | 呼んだメソッドだけを数えた | プログラム中のオーバーライドもすべて数える（`E0077`） |
| static 初期化子に効果があるクラスを使う | 数えなかった | 数える（`E0077`） |
| `R` がプログラムのクラスである `try (val r = new R()) { }` | `close()` を数えなかった | `R::close` を数える（`E0077`） |
| プログラムのジェネリッククラスの `new Box[String]()` | `unknown` | コンストラクタ自身の効果。これのためだけの `unknown` は `E0078` |

- **見えるもの:** `E0077` は呼び出しと、足すべき能力を示します。`E0078` は、外すべき能力を示します。
- **影響しないもの:** 渡したオブジェクトに対してライブラリが呼び返すかもしれないもの（`list.add(item)` と `Item::toString`）は数えません。
  これを数えるのは、ビルドが契約の述語を実行してよいかの検査だけです。
- **`onion migrate` の書き換え規則はありません（意図的です）:** 直し方は、呼ばれるコードが何をするかで決まります。
  エラーがそれぞれ直し方を示します。その能力を足すか、使われない能力を外してください。

## `hashCode` / `toString` / `getClass` という名前の成分は、そのメソッドの型を変えられなくなりました

`record R(hashCode: Long)` は、1つのオブジェクトが `hashCode()` に2通りの答えを返していました。アクセサの値と、`HashMap` が使う `Int` の値です。`getClass: Int` も `getClass()` で同じことが起きていました。`hashCode: Int`、`toString: String`、`getClass: Class` と同じく、どちらもエラーになりました。

```onion
// 以前: コンパイルでき、r.hashCode() は 5、(r as Object).hashCode() は 36
record R(hashCode: Long)

// 現在: E0010。成分の名前を変えてください。
record R(code: Long)
```

- **表示されるもの:** `hashCode`、`toString`、`getClass` の成分は、型にかかわらず成分の位置で **E0010** になります。レコードでも `enum` の case でも同じです。
- **`onion migrate` の規則はありません:** 新しい名前と、それを読むコードは利用者が決めるためです。

## 抽象メソッドとインターフェースのメソッドのデフォルト値が型検査されるようになりました

`abstract def` やインターフェースのメソッドのデフォルト値が使えるようになりました。呼び出しでその引数を省略できます。そのため、ほかのデフォルト値と同じく型検査されます。以前は使われることがなかったので、誤ったデフォルト値でもコンパイルできていました。

```onion
// 以前: デフォルト値が使われないので、コンパイルできていました
abstract class A {
public:
  def this {}
  abstract def f(n: Int = "x"): Int
}

// 現在: "x" の位置で E0000。引数の型のデフォルト値を書いてください。
abstract class A {
public:
  def this {}
  abstract def f(n: Int = 0): Int
}
```

- **表示されるもの:** デフォルト値の位置で **E0000**（型が違う）または **E0002**（名前が見つからない）になります。
- **`onion migrate` の規則はありません:** どのデフォルト値のつもりだったかは利用者にしかわからないためです。直すか、取り除いてください。

## `toString` / `hashCode` / `equals` を上書きするレコードのメソッドは、型を変えられなくなりました

これまでレコードの本体では、`Object` のメソッドを別の戻り値の型で定義し直せました。クラスではできません。`toString(): Int` は生成された `toString()` を黙って消していました。`toString(): String?` は `null` を `println` まで届けていました。レコードもクラスと同じ規則に従うようになりました。

```onion
// 以前: コンパイルでき、println(new R("")) は null を表示
record R(name: String) {
public:
  def toString(): String? = if name == "" { null } else { name }
}

// 現在: toString の位置で E0000。String を返してください。
record R(name: String) {
public:
  def toString(): String = if name == "" { "(none)" } else { name }
}
```

- **表示されるもの:**
  - 戻り値の型が別の参照型（`String?`、`Object`、`CharSequence`）のときは、メソッドの位置で **E0000** になります。ヒントは、null になりうる値に `?:` を使うよう勧めます。
  - どちらかの戻り値の型がプリミティブ型（`toString(): Int`、`hashCode(): Long`）のときは **E0104** になります。
- **`onion migrate` の規則はありません:** `null` の代わりに何を返すかは利用者が決めるためです。

## `Http.Response` は `status()` / `body()` / `headers()` だけで読むようになりました

`Http.Response` には、同じ名前の公開フィールドとアクセサメソッドがありました。フィールドは非公開になりました。`Server.Response` や `Proc.Result` と同じです。

```onion
val r = Http::getResponse("https://example.com")
println(r.status)     // これまでどおりコンパイルできる: status() を呼ぶ
println(r.status())   // 同じ呼び出し
```

- **Onion のソース:** 変更は不要です。読めるフィールドがないので、`r.status` は `status()` を呼びます。
- **表示されるもの:** 古い `onionc` がフィールドを読むように生成した `.class` ファイルを実行すると、`IllegalAccessError` になります。再コンパイルしてください。
- **Java のコード:** `r.status()`、`r.body()`、`r.headers()` と書いてください。
- **`onion migrate` の規則はありません:** Onion の書き方はどれもそのままコンパイルできるため、書き換えるものがありません。

## 1つの trait と型に対するインスタンスは、モジュールをまたいでも1つだけになりました

ある trait のある型に対する `instance` は、プログラム全体で1回だけ宣言できます。
これまでは、別の `module` に2つ目を書いてもコンパイルでき、`module` 行のないファイルのものだけが使われていました。
今は2つ目がエラーになります。

```onion
// shapes.on
module shapes;
trait Show[T] {
  def show(x: T): String
}
instance Show[Int] {
  def show(x: Int): String = "lib " + x
}

// app.on: 以前はコンパイルできた。今は E0097。このインスタンスか shapes.on のものを削除する。
module app;
import { shapes.Show }
instance Show[Int] {
  def show(x: Int): String = "app " + x
}
```

- **表示されるもの:** 2つ目のインスタンスで **E0097** `instance shapes.Show[java.lang.Integer] is already defined`。
- **直し方:** インスタンスを1つだけ残し、もう1つを削除してください。
- **同じパッケージの2つのファイル**（どちらも `module` 行なし）でも、同じ **E0097** になります。
- **型の型引数:** E0097 は外側の型だけを比べます。そのため `Show[List[String]]` と `Show[List[Integer]]` は同じインスタンスとみなされ、衝突します。
- **`onion migrate` の規則はありません:** どちらのインスタンスを残すかは、あなたが決めることです。

## デフォルト値を持つオーバーロードより上にある呼び出しは、下にある呼び出しと同じものを選ぶようになりました

ファイルの後ろで宣言されたデフォルト値も、呼び出しで省略できるようになりました (#2653)。
そのため、オーバーロードより上に書いた呼び出しにもデフォルト値が見えます。
その結果、下に書いた呼び出しと同じオーバーロードを選びます。

```onion
def run(): String = pick()
def pick(): String = "zero"
def pick(n: Int = 1): String = "one"
println(run())   // 以前: zero。今: one。run() を pick より下に書いたときと同じ
```

| オーバーロード（呼び出しより下で宣言） | 呼び出し | 以前 | 今 | 以前の結果を保つには |
|---|---|---|---|---|
| `pick()`、`pick(n: Int = 1)` | `pick()` | `zero` | `one` | どちらかのメソッドの名前を変える |
| `f(n: Long)`、`f(n: Int, a: Int = 1)`、`f(n: Int, b: String = "")` | `f(1)` | `long` | E0006 | `f(1L)` |

- **表示されるもの:** メッセージなしで別のオーバーロードが実行されます。または呼び出しで **E0006** `method call is applicable for both …` になります。
- **これまでどおり動くもの:** オーバーロードより下にある呼び出しと、すべての引数を渡す呼び出しです。
- **`onion migrate` の規則はありません:** どのオーバーロードを呼ぶつもりだったかは、書いた人にしか分かりません。引数を渡す（`f(1L)`、`f(1, 1)`）か、どちらかのメソッドの名前を変えてください。

## `protected` なコンストラクタは、どの呼び方でも同じようにアクセス検査されるようになりました

デフォルト値を省略する呼び出し、名前付き引数を渡す呼び出し、型を書かないラムダ引数を渡す呼び出し（`new A((x) -> x + 1)`）も、すべての引数を渡す呼び出しと同じアクセス検査を受けるようになりました (#2827)。
そのため、無関係なクラスからこの方法で `protected` なコンストラクタを呼ぶことはできなくなりました。

```onion
class A {
protected:
  def this(a: Int, b: Int = 2) { }
}
class Other {
public:
  def mk(): A = new A(9)          // 以前: コンパイルでき、実行できた。今: E0013
  def all(): A = new A(9, 2)      // 以前も今も E0013
}
```

- **表示されるもの:** `new` の位置で **E0013** `method A.new(Int, Int) is not accessible from class Other.` になります。
- **これまでどおり動くもの:** `A` の中や、`A` のサブクラスからの同じ呼び出しです。
- **直し方:** コンストラクタを `public:` の下に移すか、`A` に `public` なファクトリメソッドを追加してください。
- **`onion migrate` の規則はありません:** コンストラクタのアクセスを広げるかどうかは、書いた人にしか決められない設計上の判断です。そのため、ヒントが直し方を示します。

## `Strings::split` と `Regex::split` は末尾の空のフィールドを残すようになりました

分割には Java の `String.split` を使っていました。これは末尾の空のフィールドを捨てます。今は Python や JavaScript と同じく残します。そのため、最後の列が空の行でも、その列が残ります。

```onion
val row = Strings::split("alice,30,", ",")
println(row.size)   // これまで: 2 で、row[2] は例外になった。今: 3
println(row[2])     // 今: ""（空文字列）
```

- **変わったこと:** `Strings::split`、`Strings::splitRegex`、`String` または `Pattern` を渡す `Regex::split` は、最後の区切り文字の後のフィールドをすべて残します。
- **変わらないもの:** 区切り文字で終わらない入力。空の区切り文字（`Strings::split("abc", "")` はこれまでどおり `[a, b, c]` です）。`Regex::split(s, p, limit)`。Java の `s.split(",")`。これは今も末尾の空のフィールドを捨てます。
- **表示されるもの:** エラーは出ません。区切り文字で終わるテキストでは、末尾の区切り文字1つにつき `""` が1つ増えます。よくあるのは行への分割です。`"\n"` で終わるテキストに `Strings::split(text, "\n")` を使うと、最後に空の行が付くようになりました。
- **以前の結果を保つには:**
  - 行に分けるときは `Strings::lines(text)` を呼びます。`Strings::lines("l1\nl2\n")` は、以前の `split` と同じく `[l1, l2]` を返します。
  - ほかの区切り文字では `Regex::split(s, pattern, 0)` を呼びます。以前と同じく、末尾の空のフィールドをすべて捨てます。区切り文字は正規表現なので、`.` や `|` はエスケープします。`Regex::split("a.b..", "\\.", 0)` は `[a, b]` を返します。
- **`onion migrate` の規則はありません:** ほとんどの呼び出しは区切り文字で終わらないテキストを分割するので、結果は変わりません。末尾の空のフィールドがデータ（CSV の列）なのか、不要なもの（最後の改行）なのかは、書いた人にしか分かりません。そのため、書き換えはどちらかの場合に必ず誤ります。

## プリミティブの型引数への `null` はエラーになりました

Onion の `Int` は `null` になりません。型引数がプリミティブの総称的な引数（`List[Int]`、`(Int) -> T`、`Map[String, Int]`）は、`null` を受け付けなくなりました。`Int` のメソッド引数がこれまでずっとそうだったのと同じです（#2872）。

```onion
val f: (Int) -> String = (i) -> "v"
f(null)                     // 以前: W0012 の後、実行時にクラッシュした。今: E0000

val xs: List[Int] = [1]
xs.add(null)                // 以前: W0012。null が格納された。今: E0000

val ys: List[Int?] = [1]
ys.add(null)                // 問題なし: 型引数が null を許すと書いている

val zs: List[Int] = [5, null]   // 以前: コンパイルでき、zs[1] の読み出しでクラッシュした。今: E0000（#2895）
```

- **表示されるもの:** `null` の位置で **E0000** `type Int is expected, but type null is used.` になります。型引数を `Int?` と書くよう促すヒントが付きます。
- **対象:** クラスの型変数で宣言されたメソッド引数です。関数値への `f(null)` と `f.call(null)`、`List` と `Map` の `add`/`set`/`put`、Java の関数型インタフェースの `apply`、自分で書いた総称クラスのメソッド（`Box[Int].put(null)`）が該当します。そのような型として書いたリストやマップのリテラルの中の `null` の要素も該当します（`val zs: List[Int] = [5, null]`、`val m: Map[String, Int] = ["b": null]`）。同じ枠に届くほかの書き方も該当します（#2991）。コンストラクタ（`new Box[Int](null)`、`new R[Int](null)`）、添字への代入（`xs[0] = null`、`m["b"] = null`）です。
- **直し方:** `null` を格納するつもりなら、型引数を null 許容にしてください。`List[Int?]`、`Map[String, Int?]`、`(Int?) -> T` です。読み出した値は `Int?` になるので、そこで `null` を扱います（`?:` か `!!`）。そうでなければ、`null` ではなく実際の値を渡してください。
- **`onion migrate` の規則はありません:** 直し方は、宣言する型を変えるか、渡す値を変えるかのどちらかです。どちらが正しいかは、書いた人にしか分かりません。

## `protected` なメソッドは、どの呼び方でも同じようにアクセス検査されるようになりました

名前付き引数を渡すメソッド呼び出しと、型を書かないラムダ引数を渡すメソッド呼び出し（`a.lam((x) -> x + 1)`、`a.lam { x -> x + 1 }`）も、すべての引数を位置で渡す呼び出しと同じアクセス検査を受けるようになりました (#2916)。
そのため、無関係なクラスからこの方法で `protected` なメソッドを呼ぶことはできなくなりました。
これは、上のコンストラクタの変更のメソッド版です。

```onion
class A {
public:
  def this() { }
protected:
  def pim(a: Int, b: Int = 2): Int = a + b
}
println(new A().pim(b = 3, a = 7))   // 以前: 10 と表示された。今: E0013
println(new A().pim(7, 3))           // 以前も今も E0013
```

- **表示されるもの:** 呼び出しの位置で **E0013** `method A.pim(Int, Int) is not accessible from class ...` になります。
- **これまでどおり動くもの:** `A` の中や、`A` のサブクラスからの同じ呼び出しです。
- **直し方:** メソッドを `public:` の下に移すか、サブクラスから呼んでください。
- **`onion migrate` の規則はありません:** メソッドのアクセスを広げるかどうかは、書いた人にしか決められない設計上の判断です。そのため、ヒントが直し方を示します。

## `Yaml::stringify` は `Yaml::parse` が読み戻せるものだけを書くようになりました

`Yaml::stringify` は、スカラーのリスト、空の Map の要素、NaN を書いていました。その一部は他の YAML ツールなら読めます。しかし `Yaml::parse` では読み戻せませんでした。今は、入れ子の Map と同じく、`Yaml::stringify` が例外を投げます (#2806)。

```onion
import { onion.Yaml; onion.Json }
Yaml::stringify(["apple", "banana"])   // 以前: "- apple\n- banana\n"。今: 例外
Json::stringify(["apple", "banana"])   // ["apple","banana"]。JSON は YAML 1.2 としても正しい
Yaml::stringify(["apple", "banana"].map { x -> ["v": x] })   // - v: apple ...
```

- **表示されるもの:** 実行時の `IllegalArgumentException` です。メッセージが問題を示し、直し方を提案します。
- **対象:**
  - Map でないリストの要素: String、数値、`null`、List
  - 空の Map の要素 (`[[:]]`)
  - 値のどこかにある、NaN または無限大の `Double` や `Float`
  - NaN または無限大の成分を持つレコードの `toYaml` (`derive!(Yaml)`) と、`shape ... = yaml` の `print`
- **これまでどおり動くもの:** フラットな Map と、空でないフラットな Map のリストです。どちらも以前と同じように書かれます。
- **直し方:**
  - スカラーのリストには `Json::stringify` を使ってください (YAML 1.2 のツールは JSON を読めます)。または、各要素を Map で包んでください: `xs.map { x -> ["v": x] }`。
  - 空の Map はリストから除いてください。
  - 書く前に、NaN や無限大を自分で選んだ値 (`null` や番兵値) に置き換えてください。
- **`onion migrate` の規則はありません:** 拒否される入力はソースの書き方ではなく実行時の値です。そのため、書き換えでは見つけられません。代わりに例外のメッセージが直し方を示します。

## `Args` の `intOption` は `Int` でない値を拒否するようになりました

`opts.intOption(name, default)` は、値が整数でないときに既定値を返していました。そのため、`--count 10O`（英字の O）のような打ち間違いも、何事もなかったように動いていました。今は例外を投げます。自動 CLI（`def main(count: Int = 3)`）は、同じ入力をすでに拒否していました（#2881）。

```onion
import { onion.Args }
def main(args: String[]): void {
  val opts = Args::parse(args)
  println(opts.intOption("count", 3))   // --count abc  以前: 3。今: 例外
}
```

- **表示されるもの:** 実行時に `IllegalArgumentException: invalid value for --count: 'abc' (expected Int)` が出て、終了コードは 1 です。メッセージはオプション名と値を示します。
- **変わらないもの:** オプションがなければ、これまでどおり既定値を返します。正しい値（`--count 7`、`--count -5`）もこれまでどおり読み取れます。
- **以前の結果を保つには:** 例外を捕まえて既定値を使います。
  `val n = try { opts.intOption("count", 3) } catch e: IllegalArgumentException { 3 }`
- **`onion migrate` の規則はありません:** 以前の動作は、実行時のエラーを握りつぶしていただけです。ソースには書き換えるものがありません。不正な値でプログラムを止めるべきかどうかは、書いた人にしか分かりません。

## `self` は `this` になりました

`self` は `this` の別の書き方でした。Onion は書き方を `this` の一つにします（RFC #2788）。

```onion
// 以前
def this(name: String) { self.name = name }
def greet(): String = "Hi, #{self.name}"

// 今
def this(name: String) { this.name = name }
def greet(): String = "Hi, #{this.name}"
```

- **表示されるもの:** すべての `self` で、一度に `E0117: `self` は廃止されました。`this` と書いてください。` が出ます。static なコードでは E0050 の代わりに出ます。
- **予約語のままです:** `self` は自由な名前にはなりません。`` `self` `` と書いたフィールドはこれまでどおり使えます。
- **プロジェクト全体を更新するには:** `onion migrate src/ tests/` を実行します。コード中の `self` と、文字列の `#{...}` の中の `self` をすべて書き換えます。コメント、文字列の地の文、`\#{self}`、`` `self` `` はそのままです。

## オーバーライドは基底メソッドのパラメータ型をそのまま使うようになりました

`Int`、`Int?`、`JInteger` は別々のパラメータ型です。継承したメソッドと `?` かボックス化だけが違うメソッドは、別のオーバーロードです。オーバーライドにはなりません（#3291、#3282）。オーバーライドするには、基底のシグネチャをそのまま書いてください。

```onion
class Base {
public:
  def this {}
  def dec(k: Int): void { println("Base") }
}
class Up extends Base {
public:
  def this {}
  override def dec(k: Int?): void { println("Up") }   // 以前: オーバーライド。現在: E0068
}
```

| 書いたコード | 以前 | 現在 |
|---|---|---|
| `dec(k: Int)` に対する `override def dec(k: Int?)`（逆向きも） | オーバーライド | **E0068**。ヒントが基底のシグネチャを示します |
| 具象の `dec(k: Int)` に対する `def dec(k: Int?)`（`override` なし） | オーバーライド、**W0029** | オーバーロード。`Base` を通した呼び出しは `Base` のメソッドを実行します。**W0030** |
| 抽象の `f(k: Int)` に対する `def f(k: Int?)` | 実装した | **E0037**。ヒントが書くべき型を示します |
| Java の `Function[JInteger, R]` に対する `def apply(k: Int?)` | E0000 と E0006 | **E0037**。`def apply(k: JInteger)` と書きます |
| `Thread` のサブクラスでの `override def setDaemon(on: Boolean?)` | E0039 | **E0068** |

- **警告だけで変わる場合:** 具象の `dec(k: Int)` の横にある `override` なしの `dec(k: Int?)` は、今もコンパイルできます。ただし `Base` を通した `b.dec(1)` は `Base.dec` を実行するようになります。これを示すのは **W0030** だけです。
- **W0029 は廃止しました。** `--Wno W0029` と `--Wno unmarked-nullable-override` は W0030 を指します。
- **変わらないもの:** Java の参照型パラメータは今も `?` を受け付けます（`equals(o: Object?)`）。総称型（ジェネリック型）の上位型は、型引数への橋渡しを今も行います（`G[JInteger].n(x: T)` に対する `n(x: Int)`）。
- **直し方:** 基底のパラメータ型を書きます（`override def dec(k: Int)`）。本体にあるそのパラメータの `null` 検査は不要になるので、削除してください。
- **`onion migrate` の規則はありません:** この修正は本体から見える型を変えます（`Int?` が `Int` になる）。機械的な書き換えではありません。E0068、E0037、W0030 が書くべきシグネチャを示します。

## プリミティブ型のパラメータは、ボックス型の抽象メソッドを実装しなくなりました

総称型でないインターフェースや抽象クラスが `JInteger` を取るところで、`Int` を取るクラスのメソッドが実装として受け入れられていました（逆も同じです）。
二つをつなぐブリッジはないので、上位型を通した呼び出しは `AbstractMethodError` を投げていました。
今は、そのクラスが **E0037** になります (#2922)。

```onion
interface I { def n(x: JInteger): String }
class C conforms I {            // 以前: コンパイルできた。今: E0037
public:
  def this {}
  def n(x: Int): String = "int " + x
}
val i: I = new C; println(i.n(4))   // 以前: AbstractMethodError
```

- **表示されるもの:** **E0037** `クラス C は抽象メソッド n(java.lang.Integer) を実装するか、...` と、`n(Int) はこのメソッドを実装しません。... 実装するには n(JInteger) と宣言してください。` です。
- **これまでどおり動くもの:** 総称型の上位型（`n(x: T)` を持つ `G[JInteger]`）では、`n(x: Int)` にブリッジが作られます。`?` だけ違うパラメータも、実装にはならなくなりました（上の節を参照）。
- **直し方:** 上位型のパラメータ型を書いてください（`def n(x: JInteger)`）。ほかのコードが `Int` のメソッドを呼んでいるなら、並べて残してかまいません。
- **`onion migrate` の規則はありません:** これに当たるプログラムは、上位型を通した呼び出しを一度も実行できていません。また、二つのメソッドのどちらを実行すべきかは、書いた人にしか分かりません。そのため、ヒントが正しい書き方を示します。

## `OnionMath::randomInt` は削除されました。`Rand::nextInt` を使ってください

範囲内のランダムな `Int` を得る方法が二つあり、上限の扱いが逆でした（#3069）。
残るのは `Rand::nextInt(min, max)` です。`max` は含まれません。`a..<b`、Java、Kotlin と同じです。

```onion
val die = OnionMath::randomInt(1, 6)   // 以前: 1から6。現在: E0005
val die = Rand::nextInt(1, 7)          // 1から6
```

- **表示されるもの:** `E0005` と、`Rand::nextInt(min, max + 1)` を示すヒントです。
- **変わらないもの:** `Rand::nextInt(min, max)` と `OnionMath::random()` です。
- **`onion migrate` が書き換えます。** `Rand::nextInt(min, max + 1)` と書くので、以前の呼び出しが返せた値はすべて出ます。
  - `OnionMath::randomInt(1, 6)` は `Rand::nextInt(1, 7)` になります。
  - `OnionMath::randomInt(0, xs.size - 1)` は `Rand::nextInt(0, xs.size)` になります。
  - `OnionMath::randomInt(a, b)` は `Rand::nextInt(a, b + 1)` になります。
  - `"#{...}"` の中の呼び出しと、別の呼び出しの引数の中の呼び出しも書き換えます。
  - インポート経由の呼び出しも書き換えます。`import { onion.OnionMath::* }` の後の `randomInt(1, 6)` や、`import { onion.OnionMath as OM; }` の後の `OM::randomInt(1, 6)` です。インポート自体はそのままでもコンパイルできるので、書き換えません。
  - ファイル自身、または一緒に渡したファイルに独自の `Rand`（クラス、インポート、変数）があるときは、`onion.Rand::nextInt` と書きます。呼び出しが Onion の `Rand` を指したままになります。
- **書き換えるのは、コンパイラがエラーを報告した呼び出しだけです。** コンパイルできる `randomInt` はあなた自身のもの（`OnionMath` という名前の自作クラスや、継承したメソッド）なので、そのまま残します。
- **`+ 1` を付ける `max`:** `Int.MAX_VALUE` より小さい数字そのもの（`6`）か、変数、引数、フィールド、呼び出しを読む `max`（`n`、`xs.size`、`Math::abs(n)`）です。
- **それ以外の定数の max は知らせるだけです。手で直してください。** `2147483647` や、定数の式（`1 << 4`、`Integer::MAX_VALUE`）が該当します。migrate はファイルをそのまま残します。`Rand::nextInt(min, (max) + 1)` と書いてから、もう一度 migrate を実行してください。max が `Int.MAX_VALUE` のときは、代わりに `Rand::nextInt(min - 1, max) + 1` と書いてください。
- **独自の `randomInt` も持つファイルの、修飾なしの `randomInt(a, b)`** はどちらを指すかわからないので、migrate は知らせるだけで書き換えません。
- **`import { onion.OnionMath::* }` のないファイルの `randomInt(a, b)`** は削除されたメソッドではないので、migrate は書き換えません。ヒントが手で直す書き換えを示します。
- **変数に入った max は確認してください。** migrate にはその値がわかりません。実行時に `Int.MAX_VALUE` になりうるなら、そこで `max + 1` が桁あふれし、呼び出しは `IllegalArgumentException` を投げます。その場合は `Rand::nextInt(min - 1, max) + 1` と書いてください。
- **`Rand::nextInt()` で置き換えられるのは、min が `Int.MIN_VALUE` で max が `Int.MAX_VALUE` の呼び出しだけです。** 負の数も含むあらゆる `Int` を返すので、`randomInt(0, Int.MAX_VALUE)` の代わりにはなりません。
- **プログラムは一つずつ migrate してください。** 無関係なスクリプトを一緒に渡すと、互いのエラーが隠れることがあります。その場合、呼び出しは書き換えられずに残ります。

## 総称メソッドの多重定義が、Java と同じように通常の多重定義と競合するようになりました

通常のクラスは、実装しているインタフェースを通じて総称メソッドの引数に当てはまるようになりました（#2845）。
`String` は `Comparable[String]` なので、`g[T](c: Comparable[T])` は `g("a")` に当てはまります。
通常の多重定義も当てはまる場合は、Java の規則でどちらかを選びます。

```onion
import { java.lang.CharSequence }
def g(c: CharSequence): String = "charseq"
def g[T](c: Comparable[T]): String = "generic"
IO::println(g("a"))                    // 以前: charseq。現在: E0006
IO::println(g("a" as CharSequence))    // 以前も現在も charseq
```

| 多重定義 | 呼び出し | 以前 | 現在 | 以前の結果を保つには |
|---|---|---|---|---|
| `g(CharSequence)`、`g[T](Comparable[T])` | `g("a")` | `charseq` | E0006 | `g("a" as CharSequence)` |
| `f(Serializable)`、`f[T](Comparable[T])` | `f("a")` | `serializable` | E0006 | `f("a" as Serializable)` |
| `f(Object)`、`f[T](Comparable[T])` | `f("a")` | `object` | `generic` | `f("a" as Object)` |
| `show(Int)`、`show[T](Comparable[T])`、`xs = [1, 2, 3]` | `show(xs[0])` | `int 1` | `comparable` | `show(xs[0] as Int)` |
| `log(String, CharSequence)`、`log[T](T, Comparable[T])` | `log("t", "m")` | `plain` | E0006 | `log("t", "m" as CharSequence)` |

- **表示されるもの:** **E0006** `method call is applicable for both …` と、`as` による変換を示すヒントです。
  `f(Object)` や `show(Int)` と並ぶ場合は、メッセージなしで総称メソッドの方が実行されます。
- **ヒントが示す引数:** 変換すると総称メソッドが当てはまらなくなる、最初の引数です（`log("t", "m")` では第 2 引数）。
  可変長引数は要素の型に変換します。`g(c: CharSequence...)` なら `g("a" as CharSequence)` です。
- **今までどおり動くもの:** 引数のクラスが総称メソッドの引数のインタフェースを実装していない呼び出しと、
  どちらか一方の多重定義しか当てはまらない呼び出しです。
- **`onion migrate` の規則はありません:** 影響を受ける呼び出しを見つけるには多重定義の解決が必要です。
  また、どの多重定義を意図したかは書いた人にしか分かりません。代わりにヒントが `as` を示します。

## `null` 要素を含むリストリテラルは、nullable 要素のリストになりました (#2998)

期待される型がない `[x, null]` は、以前は non-null 型のリストでした。
現在は nullable 型のリストになり、`null` がチェッカーから見えるようになりました。

```onion
val ys = ["a", null]
IO::println(ys[0].length())     // 以前: 1。現在: E0070
IO::println(ys[0]?.length())    // 以前も現在も 1
```

| プログラム | 以前 | 現在 | 直し方 |
|---|---|---|---|
| `val ys = ["a", null]; ys[0].length()` | `1` | E0070 | `ys[0]?.length()` または `ys[0]!!.length()` |
| `total(xs: List[Int])` に対する `total([1, null])` | コンパイルでき、`null` で実行時エラー | E0005 | `List[Int?]` を受け取り、各 `null` を処理する |
| `xs = [1, null]` のとき `val n: Int = xs[1]` | コンパイルでき、`null` で実行時エラー | E0070 | `xs[1] ?: 0` |
| `String::join(",", ["a", null, "c"])` | `a,null,c` | E0005 | `String::join(",", ["a", null, "c"].map { s -> s ?: "null" })` |
| `[[1, null], [2]]` | `List[List[Int]]` | `List[Object]` | 内側のリストの要素型をそろえる |
| `["a", null] + ["b"]` | コンパイルできた | E0001 | 両方を `List[String?]` にそろえる |
| `xs = ["b", null, "a"]` のとき `xs.sort(Comparator::nullsFirst(Comparator::naturalOrder()))` | `[null, a, b]` | E0005 | 要素型を一度だけ書く: `Comparator::naturalOrder[String?]()` |
| 同じ `xs` で `xs.sort(Comparator::nullsFirst(String::CASE_INSENSITIVE_ORDER))` | `[null, a, b]` | E0005 | `String?` を比べる比較器にする: `Comparator::nullsFirst[String?]((a, b) -> a!!.compareToIgnoreCase(b!!))` |

- **表示されるもの:** E0070（`may be null and cannot be dereferenced directly`）です。`List[Int]` の変数に代入した場合は E0000 です。`List[Int]` の引数や、`xs.sort(comparator)`・`Collections::sort(xs, comparator)`・`String::join` などの Java のジェネリックメソッドに渡した場合は E0005 です。原因はリテラル中の `null` です。
- **要素型に対する Java の比較器:** `nullsFirst` は、包んだ比較器に `null` を渡しません。しかし、そのシグネチャではそれを表せません。上の二つの `sort` の行のように、型引数 `String?` を一度だけ書きます。そこでの `!!` が失敗することはありません。
- **型を明示すれば今までどおり書けます:** `val ys: List[Int?] = [1, null]`。`null` が入らないため `List[Int]` は拒否されます。
- **変わらないもの:** `[null]`、`[null, null]`、期待される型が分かっているリテラルです。
- **マップリテラルも同じです (#3201):** 期待される型がないとき、`["a": "x", "b": null]` は `Map[String, String?]` になります。`t(m: Map[String, Int])` に `t(["a": 1, "b": null])` を渡すと、以前はコンパイルが通って読み取りで落ちていました。今は E0005 です。引数を `Map[String, Int?]` にするか、`null` を取り除きます。
- **`onion migrate` の規則はありません:** `null` をどう扱うか（飛ばす、既定値にする、拒否する）はプログラムごとに違います。上の表が選択肢ごとの直し方を示します。

## `f(x)` と `f(xs...)` に配列を渡すと、Java と同じメソッドが選ばれるようになりました (#2955)

配列に `f(x)` と `f(xs...)` の両方が当てはまるとき、以前の Onion は可変長引数の方を外していました。
Java はその配列を可変長引数の配列そのものとして扱い、`f(xs...)` を選びます。
Onion も同じ動作になりました。

```onion
import { java.util.List as JList }
val sa: String[] = ["a", "b", "c"].toArray(new String[0])
IO::println(JList::of(sa).size())             // 以前: 1。現在: 3
IO::println(JList::of[String[]](sa).size())   // 以前も現在も 1
```

| 呼び出し | 以前 | 現在 | 以前の結果を保つには |
|---|---|---|---|
| `JList::of(sa).size()`、`JSet::of(sa).size()` | `1` | `3` | `JList::of[String[]](sa)` |
| `Stream::of(sa).count()` | `1` | `3` | `Stream::of[String[]](sa)` |
| `val n: List[String[]] = JList::of(sa)` | コンパイルできた | E0000 | `JList::of[String[]](sa)` |
| `s(o: Object)` と `s(xs: Object...)` がある `H::s(sa)` | `s(Object)` | `s(Object...)` | `H::s(sa as Object)` |
| `ia: Int[]` と、`a(o: Object)`・`a(xs: Object...)` がある `h.a(ia)` | `a(Object...)` | `a(Object)` | `ia` を入れた `Object[]` を渡す: `val w: Object[] = new Object[1]; w[0] = ia; h.a(w)` |

- **表示されるもの:** 多くの場合は何も表示されず、別のメソッドが実行されます。
  `List[String[]]` と宣言した変数では E0000（`type List[String[]] is expected, but type List[String] is used`）になります。
- **`Int[]` が逆向きに変わる理由:** `Int[]` は `Object[]` ではありません。
  そのため Java と同じく、`a(o: Object)` にしか当てはまりません。
- **今までどおり動くもの:** 配列でない引数 1 個（`s("x")` は `s(Object)`）、引数が複数の呼び出し
  （`s("x", "y")` は `s(Object...)`）、`s(null)` です。
- **`onion migrate` の規則はありません:** 影響を受ける呼び出しを見つけるには多重定義の解決が必要です。
  また、要素 1 個のつもりか配列全体のつもりかは書いた人にしか分かりません。表に各書き換えを示します。

## 総称レコードのコピーが型引数を保つようになりました (#3101)

以前は、総称レコードの `copy(..)` が裸の型変数のレコードを返していました。
そのため、コピーから読んだ要素は型 `A` でした。
現在のコピーは、`this` と同じく受け手自身の型を持ちます。

```onion
record P[A, B](x: A, y: B)
val q = new P[String, Int]("s", 1).copy(y = 2)
val s: String = q.x()   // 以前: E0000。現在: s
```

| プログラム | 以前 | 現在 | 以前の結果を保つには |
|---|---|---|---|
| `f(o: Object)` と `f(s: String)` がある `f(q.x())` | `f(Object)` | `f(String)` | `f(q.x() as Object)` |
| `p: P[String, Int]` での `val r: P[Object, Int] = p.copy(y = 3)` | コンパイルできた | E0000 | `new P[Object, Int](p.x(), 3)` |
| `take(r: P[Object, Int])` がある `take(p.copy())` | コンパイルできた | E0005 | `take(new P[Object, Int](p.x(), p.y()))` |

- **表示されるもの:** E0000（`type P[Object, Int] is expected, but type P[String, Int] is used`）、
  引数なら E0005 です。多重定義の呼び出しでは何も表示されず、別のメソッドが実行されます。
- **代入が拒否される理由:** 型引数は不変（invariant: 型引数が違えば別の型）です。
  `copy` を使わない `val r: P[Object, Int] = p` も、もともと E0000 でした。コピーも同じ規則に従います。
- **今までどおり動くもの:** バイトコード、総称でないレコード、利用者が定義した `copy` メソッドです。
- **`onion migrate` の規則はありません:** 影響を受ける呼び出しを見つけるには多重定義の解決が必要です。
  また、どのメソッドのつもりかは書いた人にしか分かりません。表に各書き換えを示します。

## ラムダ式の中の `old(...)` はエラーになりました (#2732)

`old(n)` は、メソッドに入ったときの `n` の値です。この値はメソッド自身のフレーム（局所変数の置き場所）に保存されます。
ラムダ式には別のフレームがあります。そのため、`ensures` や `history` の中のラムダ式に書いた `old(...)` は E0107 になりました。
以前は、既定の `--contracts check` ではコンパイルされて実行できました。`--contracts runtime` では `NoSuchFieldError` で落ちていました。

```onion
// 以前: コンパイルできた。現在: E0107
def raise(k: Int): void ensures ((x: Int) -> x >= old(n)).call(n) { n = n + k }
// 現在: 値を引数として渡す
def raise(k: Int): void ensures ((o: Int) -> n >= o).call(old(n)) { n = n + k }
```

- **表示されるもの:** `[E0107] old(...) はラムダ式の中では使えません` と、引数とその型から作ったヒントです。たとえば `((o: Int) -> ...).call(old(n))` と表示されます。
- **今までどおり動くもの:** ラムダ式の外の `old(...)`、ラムダ式の `call` に引数として渡す `old(...)`、`old(...)` を使わない契約の中のラムダ式です。
- **`onion migrate` の規則はありません:** 書き換えには、`old(...)` ごとに新しいラムダ式の引数と、その型と名前が必要です。ヒントに書き換えを示します。

## 型引数の違う分岐が、期待される型で検査されるようになりました (#3241)

同じ総称クラスで型引数だけが違う二つの分岐は、原型（raw: 型引数のないクラス）に合流します。
以前は、原型の値がどの期待される型にも合っていました。
現在は、`if`・`match`・`try` に型引数つきの期待される型があれば、各分岐をその型で検査します。

```onion
val other: Option[String] = Option::some("str")
val tail: Option[Int] = Option::none()
val c: Option[Int] = if b { other } else { tail }   // 以前: コンパイルできた。現在: `other` で E0000
```

| プログラム | 以前 | 現在 | コンパイルを通すには |
|---|---|---|---|
| `val c: Option[Int] = if b { other } else { tail }` | コンパイルでき、`c.get() + 1` が `ClassCastException` を投げた | E0000 | 分岐を期待される型にそろえるか、`Object` のような広い型にする |
| `def f(b: Boolean): Option[Int] = if b { other } else { tail }` | コンパイルできた | E0000 | 同上 |
| `val lo: List[Object] = ch2(() -> if b { objs } else { strs })`（総称の `() -> U` 引数に渡すラムダ） | コンパイルでき、動いた（`List` は不変なので、もともと型安全ではなかった） | `strs` で E0000 | 分岐を `List[Object]` にそろえるか、広い型にする |

- **表示されるもの:** E0000（`type Option[Int] is expected, but type Option[String] is used`）です。
  キャレットは型の合わない分岐を指します。
- **今までどおり動くもの:** 期待される型に合う分岐、`Object` のような期待される型、
  期待される型のない合流です（`val c = if b { other } else { tail }` は `Option[?]` です。下の #3255 を参照）。
- **`onion migrate` の規則はありません:** プログラムが間違った型の値を持っています。
  どの分岐が間違いかは書いた人にしか分かりません。エラーがその分岐を指します。

## 型引数が異なる分岐の合流は、生の `Option` ではなく `Option[?]` になります (#3255, #3247)

同じジェネリッククラスで型引数が異なる分岐は、生のクラスに合流していました。
生の値はどの `Option[Int]` にも入ります。今後の合流は `Option[?]` で、`Object` にだけ入ります。
#3241 が対象にしなかった位置も塞ぎます。

```onion
val x = if b { other } else { tail }   // Option[?]
val c: Option[Int] = x                 // 以前: コンパイルできた。今後: E0000
```

| プログラム | 以前 | 今後 | コンパイルを保つには |
|---|---|---|---|
| `f(x: Option[Int])` に `f(if b { other } else { tail })` | コンパイルでき、読み出しで `ClassCastException` | `other` で E0000 | 両方の分岐を引数の型に合わせます |
| `chk(f: () -> Option[Int])` に `chk { if b { other } else { tail } }` | コンパイルできた | `other` で E0000 | 同上 |
| `val x = if b { other } else { tail }; val c: Option[Int] = x` | コンパイルできた | E0000 | `x` に型を付けるか、分岐の型をそろえます |

- **表示:** 期待される型があれば、型の合わない分岐で E0000 になり、その型（`Option[String]`）を示します。
  期待される型がなければ、値を使う所で `Option[?]` を示す E0000 になります。
  多重定義された関数の呼び出しでは、`Option[?]` を示す E0005 になります。
- **変わらないもの:** `Object` などの対象、合流した値のメソッド呼び出し（`j.map { x -> .. }` の要素は `Object` です）、型が合う分岐です。
- **空の分岐はもう一方の型になります:** `f(if b { some(1) } else { none() })`、
  `g(if b { [1, 2] } else { [] })`、`val x = if b { some(1) } else { none() }` は今もコンパイルできます。
  `none()`・`[]`・`[:]` は引数の型か、もう一方の分岐の型になります。
- **`onion migrate` の規則はありません:** 値の型が誤っているため、どの分岐を直すかは書いた人にしか分かりません。

## 後で宣言された呼び出し先にも、名前付き引数が名前で結び付くようになりました (#3110)

名前付き引数の呼び出しが、ファイル内で後に宣言された関数やメソッドに届くようになりました。
以前は、後の多重定義にはまだ引数名がありませんでした。
そのため、名前付き引数の解決から外れるか、仮の引数名に一致していました。
現在、多重定義より上にある名前付きの呼び出しは、下にある呼び出しと同じ多重定義を選びます。

```onion
def a(): Int = f(x = 1)
def f(x: Int): Int = 100
def f(x: Long, y: Int = 2): Int = 200
println(a())   // 以前: 200。現在: 100（a() を f の下に書いたときと同じ）
```

| 呼び出し先（呼び出しより下で宣言） | 呼び出し | 以前 | 現在 | 以前の結果を保つには |
|---|---|---|---|---|
| `f(x: Int)`, `f(x: Long, y: Int = 2)` | `f(x = 1)` | `200` | `100` | `f(x = 1L)` |
| `f(x: Int)`, `f(x: Int, y: Int = 2)` | `f(x = 1)` | `200` | E0006 | `f(x = 1, y = 2)` |
| `b(x: Int, y: Int)` | `b(arg0 = 1, arg1 = 2)` | `12` | E0043 | `b(x = 1, y = 2)` |

- **表示されるもの:** メッセージなしで別の多重定義が実行されます。
  または **E0006**（`method call is applicable for both …`）か、
  **E0043**（`不明なパラメータ名: arg0`）が表示されます。
- **今までどおり動くもの:** 呼び出し先より下にある名前付きの呼び出しと、位置引数だけの呼び出しです。
- **`onion migrate` の規則はありません:** 黙って結果が変わる呼び出しは、以前の方法で解決しないと見つかりません。
  また、どの多重定義のつもりかは書いた人にしか分かりません。表に各書き換えを示します。

## `onion.Sets` は削除されました。メソッドは Set に対して呼びます

`Set` のメソッドは Onion で書かれるようになりました。Java のクラス `onion.Sets` はなくなりました（#3320）。

```onion
val u = Sets::union(a, b)              // 以前。現在: コンパイルエラー
val u = a.union(b)                     // 現在
```

- **表示されるもの:** `Sets::` の呼び出しごとに、コンパイルエラーが出ます。
- **直し方:** `Sets::name(a, ...)` を `a.name(...)` と書きます。レシーバのない呼び出しが三つあります。

| 以前 | 現在 |
|--------|-----|
| `Sets::of(1, 2, 3)` | `Set::of(1, 2, 3)` または `[1, 2, 3].toSet()`（どちらも変更不可） |
| `Sets::newSet[Int]()` | `new HashSet[Int]()`（挿入順を保つなら `new LinkedHashSet[Int]()`） |
| `Sets::fromList(xs)` | `xs.toSet()`（変更不可。変更可能なコピーは `new LinkedHashSet[Int](xs)`） |

- **変更不可の結果:** `a.union(b)`、`a.intersection(b)`、`a.difference(b)`、`a.toList()` は変更不可のコレクションを返します。これらの呼び出しは以前からそうでした。`Sets::` の形は変更可能なものを返していました。結果を変更したいときはコピーします: `new LinkedHashSet[Int](a.union(b))`。
- **`null`:** `Sets::` は `null` の Set を空の Set として扱っていました。`null` に対するメソッド呼び出しは `NullPointerException` を投げます。
- **`a.containsAll(b)` と `a.forEach(f)`** は、以前と同じく JDK 自身のメソッドです。
- **`onion migrate` の規則はありません。**

## `onion.Maps` は削除されました。メソッドは Map に対して呼びます

`Map` のメソッドは Onion で書かれるようになりました。Java のクラス `onion.Maps` はなくなりました（#3320）。

```onion
val big = Maps::filter(m, (k: String, v: Int) -> v > 1)   // 以前。現在: コンパイルエラー
val big = m.filter { k, v -> v > 1 }                      // 現在
```

- **表示されるもの:** `Maps::` の呼び出しごとに、コンパイルエラーが出ます。
- **直し方:** `Maps::name(m, ...)` を `m.name(...)` と書きます。`Maps::groupBy(xs, f)` と `Maps::countBy(xs, f)` は `xs.groupBy(f)` と `xs.countBy(f)` と書きます。レシーバのない呼び出しが一つあります。

| 以前 | 現在 |
|--------|-----|
| `Maps::newMap()` | 型を宣言した `[:]`: `val m: Map[String, Int] = [:]` |

- **四つの呼び出しは、`Maps::` の形とは違うものを返します。** メソッド呼び出しそのものは変わっていません。以前からこの結果を返していました。

| 以前 | 現在 | 違い |
|--------|-----|------------|
| `Maps::keys(m)` | `m.keys()` | 変更不可のリスト。以前は変更可能でした |
| `Maps::mapValues(m, f)` | `m.mapValues(f)` | 変更不可の Map。以前は変更可能でした |
| `Maps::groupBy(xs, f)` | `xs.groupBy(f)` | 変更不可の Map と変更不可のリスト。以前は変更可能でした |
| `Maps::values(m)` | `m.values()` | `java.util.Map` の、Map に連動するビュー。以前は変更可能なリストでした |

  結果を変更したいときはコピーします: `new LinkedHashMap[String, Int](m.mapValues(f))`、`new ArrayList[Int](m.values())`。
- **`null`:** `Maps::` は `null` の Map やリストを空として扱っていました。`null` に対するメソッド呼び出しは `NullPointerException` を投げます。`merge` と `mergeWith` の引数が `null` のときも同じです。
- **`m.getOrDefault(k, d)`、`m.values()`、`m.forEach(f)`** は、以前と同じく JDK 自身のメソッドです。
- **`onion migrate` の規則はありません。**

## `onion.Iterables` は削除されました。メソッドは値に対して呼びます

`Iterable` のメソッドは Onion で書かれるようになりました。Java のクラス `onion.Iterables` はなくなりました（#3320）。

```onion
val evens = Iterables::filter(1..10, (x: Int) -> x % 2 == 0)   // 以前。現在: コンパイルエラー
val evens = (1..10).filter { x -> x % 2 == 0 }                 // 現在
```

- **表示されるもの:** `Iterables::` の呼び出しごとに、コンパイルエラーが出ます。`foldl(xs, 0, f)`、`listOf(1, 2)`、`first(xs)` のようにクラス名を付けない呼び出しも同じです。`onion.Iterables` は既定の static インポート（何も書かなくても使える static メソッド）でした。
- **直し方:** `Iterables::name(x, ...)` を `x.name(...)` と書きます。レシーバのない呼び出しが二つあります。

| 以前 | 現在 |
|--------|-----|
| `Iterables::listOf(1, 2, 3)` | `[1, 2, 3]` |
| `Iterables::newList(n)` | 型を宣言した `[]`: `val xs: List[Int] = []` |

- **`List` に対する三つの呼び出しは、`Iterables::` の形とは違うものを返します。**

| 以前 | 現在 | 違い |
|--------|-----|------------|
| `Iterables::filter(xs, p)` | `xs.filter(p)` | `p` が `null` を返すと `NullPointerException` を投げます。以前は `false` 扱いでした |
| `Iterables::reduce(xs, init, f)` | `xs.reduce(init, f)` | `init` の型になります。以前は `Object` でした |
| `Iterables::sort(xs, comparator)` | `xs.sortedBy { x -> key }` | `xs.sort(comparator)` は `java.util.List` のメソッドです。その場で並べ替え、何も返しません |

- **`map`、`filter`、`toList`、`foldl`、`exists`、`forAll`、`mapMap`、`xs.sort()`** は、メソッド呼び出しが以前返していたものを返します。変わった呼び出しが一つあります。Set クラス（`HashSet`、`TreeSet`）として宣言された値の `filter` は、`Set` のときと同じく `Set` を返します。以前は `List` を返していました。
- **`null`:** `Iterables::toList(null)` は空のリストでした。`null` に対するメソッド呼び出しは `NullPointerException` を投げます。
- **`onion migrate` の規則はありません。**

## `sum` は要素型で返ります（#2760）

| 以前 | 今 |
|---|---|
| `[1, 2, 4].sum()` は `7.0` | `7`（`Int`）。`Int` と `Long` はオーバーフローで `ArithmeticException` を投げます |
| `Stats::sumInt(xs)`、`Stats::sumLong(ys)` | `Stats::sum(xs)`、`Stats::sum(ys)` |
| `xs.sum()` を `Double` として使う | `(xs.sum() as Double)` |
| `List[Short]` や `List[Number]` の `sum` | E0119。`xs.sumBy { x -> x.doubleValue() }` と書きます |

## `sumBy` は `sum` と同じく、セレクタの型で返ります（#3914）

| 以前 | 現在 |
|---|---|
| `[1, 2].sumBy { x -> x }` は `3.0` | `3`（`Int`）。`Int` と `Long` はオーバーフローで `ArithmeticException` を投げます |
| `xs.sumBy { x -> x } as Int` | `xs.sumBy { x -> x }` |
| `xs.sumBy { x -> x } / xs.size`（平均） | `xs.averageBy { x -> x }`。こちらは `Double` のままです |
| `xs.sumBy { x -> x } / n`（ほかの `n`） | `(xs.sumBy { x -> x } as Double) / n` |
| セレクタが `Short` や `Number` | E0119。セレクタで `x.doubleValue()` と書きます |

- **見えるもの:** `Int` の `sumBy` のあとの `/` は、黙って整数の割り算になります。`sumBy` のあとに `/` がある箇所を探してください。
- **`onion migrate` のルールはありません。** 古い書き方も新しい書き方もコンパイルできます。`onion migrate` が書き換えるのは、コンパイルできなくなったコードだけです。

## コレクションのメソッドは、変更できる新しいコレクションを返します

```onion
val ys = xs.take(2)
ys.add(9)            // 以前: UnsupportedOperationException。現在: 追加でき、xs は変わりません
```

- **変わったこと:** `map`、`filter`、`take`、`drop`、`reverse`、`sorted`、`groupBy`、`keys`、`mapValues`、`union` などは、新しい変更可能なコレクションを返します。以前は変更不可のものがありました。
- **`take` と `drop` は常にコピーします。** 以前は、何も削らないときに `xs` そのものを返していました。
- **直し方:** 例外に頼るコードでなければ、何もしなくて構いません。読み取り専用にしたいときは包みます: `java.util.Collections::unmodifiableList(xs.take(2))`。
- **`onion migrate` の規則もヒントもありません。** どのプログラムもそのままコンパイルできます。

## `Colls::` は廃止されました。メソッドは値に対して呼びます（#3284）

- **変更前:** `Colls::map(xs, f)`、`Colls::listOf(1, 2)`、`import { onion.Colls::* }`
- **変更後:** どれも E0003 です。下の表のファクトリを呼ぶコンパイル済みのプログラムは、再コンパイルするまで動きません。

| 変更前 | 変更後 |
|---|---|
| `Colls::map(xs, f)` など、コレクションを受け取る関数すべて | `xs.map(f)` |
| `Colls::listOf(1, 2)`、`mutableListOf(1, 2)`、`emptyList()` | `[1, 2]`、`[]` |
| `Colls::mapOf(Colls::entry("a", 1))`、`mutableMapOf(..)`、`emptyMap()` | `["a": 1]`、`[:]` |
| `Colls::setOf(1, 2)`、`mutableSetOf(1, 2)` | `[1, 2].toSet` |
| `Colls::entry(k, v)` | `Map::entry(k, v)`（null は不可） |
| `Colls::range(0, 5)` | `0..<5` |
| `Colls::rangeWithStep(0, 10, 2)` | `(0..<10).step(2)` |
| `Colls::rangeWithStep(10, 0, -3)` | `for var i = 10; i > 0; i -= 3 { .. }` |
| `Colls::toList(args)` | `args.toList` |

リテラルは変更できます。`listOf`、`setOf`、`mapOf` の結果は変更できませんでした。

- **`onion migrate` の規則はまだありません。** E0003 のメッセージが、呼び出しごとに書き換え方を示します。

## `Server` は 10 MiB を超えるリクエスト本文を拒否します

以前は、どんな大きさの本文もメモリに読み込んでいました。リクエスト 1 つでメモリを使い切れました。

```onion
// もっと大きなアップロードを受けるには、上限を指定します
server.maxBodySize(100L * 1024L * 1024L)
```

- **見える変化:** クライアントには 413 が返り、ハンドラは実行されません。
- **もう 1 つの変更:** `handle` に渡すパスで `:` から始まる区切りは、パラメータになりました。以前は
  その文字列だけに一致していました。
- **`onion migrate` の規則とヒントはありません:** プログラムはそのままコンパイルできます。どの大きさの本文を受けるかは、書いた人にしか決められません。

## フィールドの初期化式では、プライマリコンストラクタの普通の引数が優先されます

フィールドの初期化式でプライマリコンストラクタの引数の名前を書くと、その引数を読むようになりました。Scala や Kotlin と同じです。
以前は、継承した同じ名前のフィールドを読んでいました。

```onion
class P(val n: Int) { }
class C(n: Int) extends P(n + 1) {
public:
  val m: Int = n        // new C(1) では 1: 引数
  val f: Int = this.n   // new C(1) では 2: P が宣言するフィールド
}
```

- **見える変化:** エラーは出ません。引数とフィールドの値が違うと、結果が変わります。
- **直し方:** フィールドを読みたいところでは `this.n` と書いてください。
- **`onion migrate`:** 規則はありません。どちらを意図したかは、書いた人にしか分からないためです。

## `Server.Request.headers()` と `params()` は `Map[String, String]` を返します

以前は型引数のない `Map` を返していました。そのため `Map[String, Object]` にも代入できました。

- **見える変化:** `val h: Map[String, Object] = req.headers()` は E0000 です
  （「type Map[String, Object] is expected, but type Map[String, String] is used」）。
- **直し方:** `Map[String, String]` と宣言するか、型を省いてください。
- **`onion migrate`:** 規則はありません。直すのは書いた型で、コンパイラがその型を示します。

## ライブラリのレコードは `java.lang.Record` を継承しなくなりました

`Result.Ok`、`Option.Some`、`Outcome.Ok` など `onion.jar` のレコードは、Java からは普通のクラスに見えます。

- **Onion のコード:** 変わりません。`case Result.Ok(v)` で分解できます。
- **Java のコード:** レコードパターン（`if (r instanceof Result.Ok(var v))`）はコンパイルできなくなりました。
  アクセサで値を読んでください: `((Result.Ok) r).value()`。

## `case` を持つ enum の本体のフィールドと `def this` は E0121 です

以前は、エラーにならずに捨てられていました。つまり、そのフィールドは存在しませんでした。

```onion
enum Shape {
  case Circle(r: Double)
  case Dot
public:
  static def unit(): Int = 1   // 以前: val unit: Int = 1
}
```

- **見える変化:** E0121 です。`val`、`var`、`def this` の位置を指します。
- **直し方:** 定数は `static def` にしてください。case ごとのデータは case に書きます: `case Circle(r: Double)`。
- **`onion migrate`:** 規則はありません。データを共有するか case ごとに持つかは、設計の判断だからです。

## `db.queryOne` と `db.queryValue` は null になりえます（#3943）

どちらも、行がないときや SQL の NULL のときは、以前から null を返していました。型がそれを表すようになりました。

| 以前 | 現在 |
|---|---|
| `db.queryOne(sql)` は `Map[String, Object]` | `Map[String, Object]?` |
| `db.queryValue(sql)` は `Object` | `Object?` |
| `db.queryOne(sql).size()` | E0070 になります。`db.queryOne(sql)?.size() ?: 0` と書きます |

- **対象:** `Db`、`Db.Session`、`Conn`、`Pool` のすべてです。
- **見える変化:** null を確かめずに結果を使う箇所が E0070 になります。以前は、行がないとその行で
  `NullPointerException` が投げられました。
- **直し方:** `?.`、既定値付きの `?:`、または行が必ずあるなら `!!` を使います。
- **`onion migrate` の規則はありません:** 行がないときにどうすべきかはプログラムごとに違います。そのため、ツールでは選べません。

## null を返し得るライブラリの呼び出しは、nullable な型を返します

以前から、「何もない」ときは null を返していました。型がそれを表すようになりました。

| 以前 | 現在 |
|---|---|
| `req.header("X").trim()` は、ヘッダーがないと例外になる | E0070 になります。`req.header("X")?.trim()` と書きます |
| `val n: Int = Json::getInt(obj, "n")` は警告 W0015 | E0070 になります。`Json::getInt(obj, "n") ?: 0` か `Json::getIntOr(obj, "n", 0)` と書きます |
| `val s: String = Json::getString(obj, "s")` | E0070 になります。`String?` と宣言するか、既定値を付けます |

- **対象:** [null 安全のガイド](../guide/null-safety.md#null-を返し得るライブラリの呼び出し)にある呼び出しです。
- **直し方:** `?.`、既定値付きの `?:`、null チェック、または値が必ずあるなら `!!` を使います。
- **`onion migrate` の規則はありません:** 値がないときにどうすべきかはプログラムごとに違います。そのため、ツールでは選べません。

## トップレベルの `internal def` は、モジュールの中でだけ使えるようになりました

トップレベルの関数に付けた `internal` は、これまで効いていませんでした。今はメソッドに付けたときと同じ意味になります。

- **変わったこと:** ほかのモジュールからは、その関数を呼べません。
- **表示されるエラー:** `helper()` は E0005、`geoMain::helper()` は E0013 になります。
- **直し方:** ほかのモジュールからも呼ばせるなら、`internal` を外してください。

## 自分のモジュールのクラスが、標準ライブラリのクラスより優先されます

ライブラリのクラスが標準のクラスと同じ名前だと、これまでは黙って標準のほうが使われていました。

- **変わったこと:** `geo` が Onion のモジュールなら、`import { geo.* }` のあとの `Server` は `geo.Server` です。
  以前は `onion.Server` でした。プロジェクトのテストでも、同じように `src/` のクラスを優先します。
- **表示されるエラー:** 標準のクラスのつもりで書いた箇所が、E0005 などになります。
- **直し方:** 標準のクラスを名前で取り込みます。`import { onion.Server }` と書きます。
- **変わらないこと:** Java のパッケージです。`import { java.nio.file.* }` のあとの `Files` は、今も `onion.Files` です。

## shape がレコードの既定値を使います

`record Service(host: String, port: Int = 8080) { shape doc = json }` は、文書を読むときに既定値を無視していました。

| キーがない文書 | 以前 | 現在 |
|---|---|---|
| `port: Int = 8080` | 欠陥（"expected Int, found absent"） | 8080 |
| `note: String? = "none"` | `null` | `"none"` |

- **対象:** `json`・`yaml`・`config` の shape です。型付き API の本文とクエリにも当てはまります。
- **JSON Schema:** 既定値のある成分は `required` に入らなくなります。
- **キーを必須のままにするには:** その成分から既定値を外してください。
- **変わらないこと:** 正規表現の shape と `derive!` です。

## 複数の部分型を並べたリストは、共通の親のリストになります

`val shapes = [new Circle(1), new Square(2)]` は `List[Object]` でした。今は `List[Shape]` になります。

- **対象:** 期待される型がない、リストとマップのリテラルです。要素に共通のクラスかインタフェースがあり、
  それが Java のものでない場合に限ります。
- **表示されるエラー:** そのリストを `List[Object]` に渡すと E0000、`Shape` でないものを加えると E0005 になります。
- **直し方:** 型を書きます。`val shapes: List[Object] = [new Circle(1), new Square(2)]` とします。

## 型付きの `main` が返す `Int` は、終了コードになります

`def main(path: String): Int { return 1 }` は、これまで 0 で終了していました。今は `def main(args: String[]): Int` と同じく、1 で終了します。

- **対象:** `onion`、`onion run`、`onion test` と、パッケージした jar です。後ろの3つは、0 以外のどの値でも 1 で終了します。
- **気づき方:** 件数などの結果を返しているスクリプトは、シェルや CI のジョブから失敗に見えます。
- **直し方:** 戻り値を `void` にするか、成功したときに 0 を返してください。

## `match` は、入れ子のパターンが扱わない値も網羅する必要があります

`w match { case W(s: String) => 5 }` は、これまでコンパイルできました。成分が `String` でないときは、0 や null になっていました。

- **対象:** 値として使う `match` と、sealed 型に対する `match` です。`W(s: String)` や `Add(Num(a), r)` のように、レコードのパターンが成分を絞り込む場合に当てはまります。
- **表示されるエラー:** E0129 です。sealed 型では E0042 です。扱っていない値の例も表示します。
- **直し方:** 足りない case か、`case _ => ...` を加えます。

## リストの `find`・`first`・`last`・`maxBy`・`minBy` は、null があり得る型になります

`xs.find { ... }` は、見つからないときに `null` を返します。これまでは型に表れず、`xs.find { ... }.length()` が実行時に失敗していました。
今は結果が `T?` になります。範囲や `Set` では、以前から `T?` でした。

```onion
// 以前
val name: String = names.find { n -> n.startsWith("a") }

// 現在
val name = names.find { n -> n.startsWith("a") } ?: "nobody"
```

- **対象:** これらのメソッドと `head` です。`xs.first` のように括弧を省いた書き方も含みます。Java 21 では、空のリストの `xs.first` が例外を投げていました。今は `xs.first()` と同じく `null` です。
- **表示されるエラー:** null にならない値が必要な場所で E0070 になります。
- **直し方:** 既定値は `?:`、メソッド呼び出しは `?.`、場合分けは `if x != null` で書きます。必ず値があるときは `xs[0]` と書くか、`!!` を付けます。
- **変わらないこと:** `min()` と `max()` は、空のリストで例外を投げます。

## リストの `reduce` は、null があり得る型になります

`xs.reduce { a, b -> ... }` は、空のリストで `null` を返します。これまでは型に表れませんでした。今は `T?` です。範囲や `Set` では、以前から `T?` でした。

```onion
// 以前
val total: Int = xs.reduce { a, b -> a + b }

// 現在
val total = xs.reduce(0) { a, b -> a + b }
```

- **表示されるエラー:** null にならない値が必要な場所で E0070 になります。
- **直し方:** 上のように初期値を渡します。初期値がなければ、`?:`、`?.`、`!!` を使います。
- **変わらないこと:** `xs.reduce(start) { ... }` と `xs.fold(start) { ... }` は、今までどおりです。

## `zip` は、型の付いた組を返します

`xs.zip(ys)` は `List[List[Object]]` を返していたので、使うたびに型の変換が必要でした。今は `List[Pair[A, B]]` を返します。`Pair` は `first()` と `second()` を持つレコードです。

```onion
// 以前
foreach pair: List[Object] in names.zip(ages) {
  println((pair[0] as String) + ((pair[1] as Int) + 1))
}

// 現在
foreach (name, age) in names.zip(ages) { println(name + (age + 1)) }
```

- **表示されるエラー:** `List[Object]` が必要な場所では E0000、`pair[0]` は E0005 になります。
- **実行時だけのエラー:** `foreach p: Object in ...` の中で `p as List` と書いたコードは、今もコンパイルできます。実行すると `ClassCastException` になります。`.zip(` を検索して見つけてください。
- **直し方:** 組を分解します。または、`p[0]` を `p.first()`、`p[1]` を `p.second()` に書き換えます。
- **変わらないこと:** `xs.zip(ys) { x, y -> ... }` と、自分で定義した `Pair` です。自分の `Pair` は `onion.Pair` より優先されます。

## 値を入れ忘れたフィールドはエラーになります

どのコンストラクタも値を入れないフィールドは、型が `String` でも `null` として読めていました。今は E0130 になります。

```onion
// 以前: new User().name.length() は実行時に失敗
class User {
  var name: String        // null
public:
  def this { }
}

// 現在
class User {
  var name: String = ""
public:
  def this { }
}
```

- **対象:** すべての `val` と、型が `null` を許さない `var` です。
- **表示されるエラー:** フィールド名を示す E0130 です。
- **直し方:** 宣言で値を入れるか、すべてのコンストラクタのすべての経路で値を入れます。または、型を `T?` にします。
- **変わらないこと:** `var n: Int` は `0`、`var b: Boolean` は `false` で始まります。ローカル変数は検査しません。

## 型の違うリテラルを並べたリストは、リストのリストのままになります

`val xs = [[1], ["a"]]` は `List[Object]` でした。今は `List[List[Object]]` になり、`xs[0].size` と書けます。

- **対象:** 期待される型がなく、型の違うリストかマップのリテラルを並べた場合です。
- **表示されるエラー:** 変数に入れたその値を `List[Object]` に渡すと、E0005 か E0000 になります。リテラルを直接渡す場合は、これまでどおり通ります。
- **直し方:** 型を書きます。`val xs: List[Object] = [[1], ["a"]]` とします。

## `t.due()` の確認は、次に読むときも有効です

`if t.due() != null` の中では、`t.due()` の型が `String?` ではなく `String` になります。
ローカル変数と `val` フィールドは、以前からこの動作です。

- **対象:** 変わることのない値を通して読む、レコードの要素と `val` フィールドです。
- **表示されるエラー:** `val l = [t.due()]` は `List[String]` になります。これを `List[String?]` に渡すと E0000 か E0005 です。その中で `Int?` の `t.count() == null` をもう一度書くと E0001 です。
- **直し方:** `val l: List[String?] = [t.due()]` のように型を書きます。二度目の確認は消します。

## ローカル関数は、直後に宣言したローカル関数を呼びます

続けて宣言したローカル関数は、互いに見えます。以前は、後ろの関数を呼ぶと、外側の同名の関数に届いていました。

```onion
def b(): String = "outer"
def run(): String {
  def a(): String = b()
  def b(): String = "local"
  return a()              // 以前は "outer"、現在は "local"
}
```

- **表示されるもの:** 型が同じなら、コンパイル時には何も出ません。影響するのは、外側の関数と同じ名前のローカル関数だけです。
- **直し方:** 外側の関数を呼ぶには、ローカル関数の名前を変えます。

## `case null =>` の後の名前は null になりません

`case null =>` の後では、`case k =>` の `k` の型が `T?` ではなく `T` になります。

- **対象:** `if` の付かない `case null =>` が先にある、`T?` の `match` です。
- **表示されるエラー:** `val l = [k]` は `List[Int]` になります。これを `List[Int?]` に渡すと E0000 か E0005 です。`Int` の `k` を `null` と比べると E0001 です。
- **直し方:** `val l: List[Int?] = [k]` のように型を書きます。`null` との比較は消します。

## `Result.Err` を返すトランザクションはロールバックします

`db.transaction { ... }` は、ブロックが `Result.Err` を返すと更新を取り消します。例外を投げたときと同じです。

```onion
import { onion.Db }

def take(db: Db.Conn, id: Int): Result[Int, String] = db.transaction { t ->
  t.update("insert into log values (?)", id)      // 以前は残りました。現在は Err を返すと取り消します
  if t.update("update stock set n = n - 1 where id = ? and n > 0", id) == 0 {
    return Result::err("out of stock")
  }
  Result::ok(id)
}
```

- **表示されるもの:** コンパイル時には何も出ません。呼び出しは、これまでどおり `Err` を返します。
- **直し方:** 残したい更新は、トランザクションの外で実行します。または `Result.Err` ではない値を返します。
