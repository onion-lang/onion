# ラムダ式

ラムダ式は匿名関数を簡潔に書く手段です。

## 基本的な構文

`(parameters) -> body` の形式で書きます。ボディは式でもブロックでも使えます：

```onion
// 式ボディ
val double = (x: Int) -> x * 2

// 型推論（期待される関数型が分かる場合）
val triple: Int -> Int = x -> x * 3

// 複数パラメータ
val add = (a: Int, b: Int) -> a + b

// ブロックボディ
val greet: () -> String = () -> { println("Hello!"); return "done"; }
```

### トレイリングラムダ

ラムダが呼び出しの最後の引数なら、呼び出しの後ろに波括弧ブロックとして書けます。
パラメータは波括弧の中の `->` の前に置き、パラメータがなければ矢印も不要です。
ブロック最後の式がラムダの値になります。インスタンス呼び出し・static 呼び出し・
非修飾呼び出しのいずれにも、間に引数リストがあってもなくても付けられます：

```onion
list.map { x -> x * 2 }
list.fold(0) { acc, x -> acc + x }
val f: Future[Int] = Future::async { compute() }
val g: Future[Int] = Future::async { -> compute() }   // 同じ意味（矢印を明示）
Timing::measure("step") { expensiveOperation() }
```

デフォルト値のある引数は、ラムダの前で省略できます。ラムダの前の引数には、名前も付けられます。

```onion
def retry(times: Int, wait: Int = 100, body: () -> Int): Int = body()

retry(3) { 5 }               // retry(3, body = () -> 5)
retry(times = 3) { 5 }
```

書いた順のまま引数を受け取れるオーバーロードがあれば、そちらが優先されます。

パラメータがレコード、`Map.Entry`、リスト、配列なら、その場で分解できます。
分解する部分を丸括弧で囲みます。`_` は、その値を使わないという意味です。

```onion
val prices = ["tea", "milk"].zip([300, 200])
println(prices.map { (name, yen) -> "#{name}: #{yen}" })       // [tea: 300, milk: 200]
println(prices.fold(0) { total, (_, yen) -> total + yen })     // 500
println([1, 2].zip(prices).map { (n, (name, _)) -> "#{n}. #{name}" })   // [1. tea, 2. milk]
```

- `{ (a, b) -> ... }` は、2つの部分を持つ値を**1つ**受け取ります。`{ a, b -> ... }` は、値を**2つ**
  受け取ります。マップのメソッドは後者です: `ages.filter { name, age -> age > 20 }`。
- 取り違えると E0101 になり、正しい書き方のヒントが出ます。
- 使わないパラメータそのものも `_` と書けます。何個あってもかまいません: `pages.map { _, _ -> 1 }`。

条件位置 ── `if`・`while`・`do ... while` の条件、`foreach ... in` の反復対象、
`match` の被検査式、`for` ヘッダ ── では裸の `{` は従来どおり文ブロックです。
`if flag { ... }` や `foreach x in xs { ... }` の意味は変わりません。そこでラムダに
なるのは矢印付きの形だけで、矢印なしのラムダを条件の中で渡したいときは呼び出しを
括弧で囲みます：

```onion
if xs.any { x -> x > 0 } { println("positive") }   // 矢印付き：ラムダ
if (once { 1 }) == 1 { println("one") }             // 括弧付き：ラムダ
if ready { println("go") }                          // if のブロック
```

引数リストの中など、値を置く位置では、波括弧のラムダに矢印が必要です。
そこでは `{ -> body }` がパラメータなしのラムダになります。
そのため、ラムダを二つ受け取る呼び出しでも、両方を波括弧の形で書けます。
矢印のない `{ "c" }` は、値が `"c"` のブロックです。ラムダではありません：

```onion
opt.fold({ -> "none" }, { s -> s.toUpperCase() })
val h: () -> Int = { -> 7 }
twice({ "c" })     // E0005：引数は文字列 "c"
```

## 型推論

ターゲットの関数型が分かっている場合、パラメータの型を省略できます：

```onion
val add: (Int, Int) -> Int = (x, y) -> { return x + y; }
```

`m[key] = ...`、`xs[i] = ...`、`xs << ...` では、コレクションの要素の型がターゲットになります：

```onion
val commands: Map[String, (Int) -> Int] = [:]
commands["square"] = x -> x * x
val steps: List[(Int) -> Int] = []
steps << (x -> x + 1)
steps << { x -> x * 2 }     // 波かっこでも書けます
```

呼び出しに渡すリストやマップの中のラムダも同じです。別のラムダと並べても書けます：

```onion
def run(steps: List[(Int) -> Int], last: (Int) -> Int): Int =
  last(steps.fold(1) { n, step -> step(n) })

run([x -> x + 1, x -> x * 5], x -> x * 2)   // 20
```

隣に関数の値があるときも、ラムダの引数の型はそこから決まります。`?:` の後、`if` や `match` の別の枝、同じリテラルの中で使えます：

```onion
val filters: Map[String, (String) -> String] = ["upper": s -> s.toUpperCase()]
val filter = filters["trim"] ?: s -> s
println(filter("ok"))   // ok
```

同じ型引数を返す2つのラムダは、`if` の枝と同じように型を合わせます。

```onion
val r: Result[List[Int], String] = Result::ok([1, 2])
val xs = r.fold(e -> [], xs -> xs)              // List[Int]
val first = r.fold(e -> null, xs -> xs[0])      // Int?
val mean = r.fold(e -> 0, xs -> xs.sum() / 2.0) // Double
```

型が与えられていない場合はパラメータ型を明示する必要があります：

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

ラムダの引数の型は、ほかの引数からも決まります。どの位置にあってもかまいません。

```onion
def check[T](test: T -> Boolean, make: () -> T): Boolean = test.call(make.call())
def chain[T, U](x: T, f: T -> U, g: U -> Boolean): Boolean = g.call(f.call(x))

check((n) -> n > 2) { 3 }                  // `make` が Int を返すので、`n` は Int です
chain(3, (x) -> "n" + x) { s -> s.length() == 2 }   // `f` が String を返すので、`s` は String です
```

引数は、これまでどおり書いた順に実行されます。

## ラムダの呼び出し

関数値は直接、関数呼び出し構文で呼べます：

```onion
val double = (x: Int) -> x * 2
println(double(21))       // 42
```

内部的には、関数値は `onion.Function0` 〜 `onion.Function10` を実装したオブジェクトで、
唯一のメソッドが `call` です。`double(21)` は `double.call(21)` にコンパイルされます。
Java のコードはこの名前で呼び出します。

`andThen` と `compose` は、2つの関数を1つにつなぎます。

```onion
val trim: String -> String = s -> s.trim()
val size: String -> Int = s -> s.length()

println(trim.andThen(size)("  ab "))   // 2: trim のあとに size
println(size.compose(trim)("  ab "))   // 2: 同じことを逆の順で書いたもの
```

関数を持つ引数やローカル変数は、同じ名前の関数やメソッドより優先されます。
クラスの中では、`this.f()` と書けばメソッドを呼びます。

関数である値は、どれも同じ形で呼べます。`(` は同じ行に書きます。

```onion
def adder(n: Int): Int -> Int = x -> x + n
val steps: List[Int -> Int] = [adder(1), adder(10)]

println(adder(1)(2))             // 3
println(steps[1](5))             // 15
println(((x: Int) -> x * x)(7))  // 49

val table: Map[String, Int -> Int] = ["inc": adder(1)]
val name = "inc"
println(table[name](5))          // 6
```

関数を持つフィールドも同じです。同じ名前のメソッドや拡張メソッドがあれば、そちらが先です。

```onion
class Rule(val check: Int -> Boolean) { }

val even = new Rule(n -> n % 2 == 0)
println(even.check(4))           // true
```

レコードの要素が関数のときも、`task.run(3)` と書けます。nullかもしれない値には `?.` を使います。

```onion
record Task(name: String, run: Int -> Int)

def ask(task: Task?): Int? = task?.run(3)
println(ask(new Task("double", n -> n * 2)))   // 6
println(ask(null))                             // null
```

## 関数型

矢印型構文 `(A, B) -> R` でラムダの型を書きます。引数が1つの場合は括弧を省略できます（`A -> R`）：

```onion
val func0: () -> Int = () -> { return 42; }
val func1: Int -> Int = (x: Int) -> { return x * 2; }
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
```

関数型は括弧で囲めます。`(Int -> Int)` は `Int -> Int` と同じ型で、`as` の後ろで読みやすくなります：

```onion
val stored: Object = (x: Int) -> x * 2
val twice = stored as (Int -> Int)
println(twice(21))   // 42
```

### void/Unit を返す関数型

副作用のみのラムダでは、返り型を `void` または `Unit` と書けます。実行時には `Object` に消去され、ラムダ本体は `null` を返します：

```onion
def repeat(n: Int, block: () -> Unit): void {
  for var i: Int = 0; i < n; i = i + 1 {
    block()
  }
}

repeat(3, () -> { println("tick") })
```

このようなラムダの値は誰も使いません。そのため、末尾の `try`、`if`、`match` の各分岐に
共通の型は要りません。`void` を返すメソッドを持つ Java インターフェースでも同じです：

<!-- onion-example: fragment reason="Uses the function defined above" -->
```onion
repeat(1) { try { Integer::parseInt("x") } catch e: Exception { println("not a number") } }
```

結果が使われる場所では、これまでどおりすべての分岐に値が必要です（`E0000`）。

## 関数やメソッドを渡す

関数が求められる場所では、関数の名前だけを書けば渡せます。

```onion
def twice(n: Int): Int = n * 2

println([1, 2].map(twice))        // [2, 4]
val f: Int -> Int = twice
[1, 2].forEach(println)
```

使える名前は、同じファイルの関数、別のファイルや import したライブラリの関数、今いるクラスのメソッド、import した static メソッドです。同じ名前の変数があれば、変数が優先されます。

ほかのクラスのメソッドは `型::メソッド` と書きます。

```onion
val nums = ["1", "2"].map(Json::parse)       // s -> Json::parse(s)
val names = [" a ", "b "].map(String::trim)  // (s: String) -> s.trim()
val ages = ["31", "7"].map(String::toInt)    // 組み込みや自作の拡張メソッドも使えます
["x", "y"].forEach(IO::println)
val larger: (Int, Int) -> Int = Math::max
```

手元のオブジェクトのメソッドは、`::` の前にそのオブジェクトの名前か `this` を書きます。

```onion
val seen: List[Int] = []
[1, 2, 3].forEach(seen::add)                 // n -> seen.add(n)

class Greeter(val greeting: String) {
public:
  def greet(name: String): String = greeting + ", " + name
  def all(names: List[String]): List[String] = names.map(this::greet)
}
```

`Type::new` はオブジェクトを、`Type[]::new` は配列を作ります。

```onion
import { java.util.*; java.util.stream.Collectors }

record User(name: String)

val users = ["ann", "bob"].map(User::new)                      // s -> new User(s)
val sorted = ["b", "a"].stream().collect(Collectors::toCollection(TreeSet::new))
val array: String[] = ["b", "a"].stream().toArray(String[]::new)
```

- static メソッドは、関数の引数をそのまま受け取ります。インスタンスメソッドと拡張メソッドは、最初の引数をレシーバ(呼び出す対象)にします。
- 同じ名前のメソッドが両方にあるときは、static メソッドを選びます。
- 呼び出しの引数では、引数の数が最も少ないオーバーロードを使います。ほかのものを使うときはラムダを書きます。
- オブジェクトに使える名前は、`val`、引数、変わらないフィールドです。`var` のときはラムダを書きます。
- static フィールドは、これまでどおりその値になります。
- 引数のない関数は、値が合う場所では呼び出され、関数が必要な場所ではそのまま渡されます。
  例は `retry(3, load)` と `val f: () -> Int = load` です。
- `val f = String::trim` は E0004、`val f = twice` は E0002 になります。どの関数型か決まらないためです。

## JavaのSAM変換

シングルアブストラクトメソッド（SAM）を持つJavaインターフェースにラムダを渡せます：

```onion
val r: Runnable = () -> println("ran")
new Thread(r).start()

val cmp: Comparator[Integer] = (a, b) -> (b as Int) - (a as Int)
Collections::sort(xs, cmp)

// 引数の位置でも使える
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

関数を入れた変数も、同じように変換されます。

```onion
val size: String -> Int = s -> s.length()
val sizes: Map[String, Int] = [:]
sizes.computeIfAbsent("abc", size)
val asJava: java.util.function.Function[String, Int] = size
```

変数は、`val` か、一度も代入しない引数に限ります。`var` のときは `s -> f(s)` と書きます。

### 引数として渡す呼び出しの中のラムダ

`Comparator::comparing(p -> p.age())` だけでは、`p` の型は分かりません。渡す先のメソッドから決まるので、
型は書かなくて済みます。

```onion
import { java.util.Comparator; java.util.stream.Collectors }

record Person(name: String, age: Int)

val people = [new Person("Ann", 41), new Person("Bob", 29)]
val oldest = Collections::max(people, Comparator::comparing(p -> p.age()))
val names = people.stream().collect(
  Collectors::groupingBy(p -> p.age() / 10, Collectors::mapping(p -> p.name(), Collectors::toList())))
```

引数のない呼び出しの型も、外側の呼び出しから決まります。
`val evens = [1, 2].stream().collect(Collectors::toList())` は `List[Int]` です。

関数の名前は型を自分で示すので、このような呼び出しのどこにでも書けます。
`Collectors::toMap(Person::name, Person::age, (a, b) -> a + b)`

Javaは、数の引数にnullを渡すことがあります。いつもどおり確かめられます。
`counts.compute(word, (key, n) -> (n ?: 0) + 1)`

メソッドをつなげるときは、最初の呼び出しの型を決めるものがありません。そこにだけ型を書きます。
`Comparator::comparing((p: Person) -> p.age()).thenComparing(p -> p.name())`

### プリミティブな型引数

Onionはジェネリックインターフェースの型引数をボックス化するため、
`Comparator[Int]` は内部的に `Comparator[Integer]` として表現されます。
それでもラムダのパラメータはプリミティブ型のまま書けます：

```onion
import { java.util.Comparator }

val cmp: Comparator[Int] = (a: Int, b: Int) -> a - b
Collections::sort(xs, cmp)

// 同じラムダを引数の位置に直接書くこともできます。
Collections::sort(xs, (a: Int, b: Int) -> a - b)
```

コンパイラはプリミティブなパラメータ型をボックス化されたインターフェース
シグネチャと照合し、必要なブリッジメソッドを自動生成します。戻り値型が
プリミティブな場合も同様です：

```onion
import { java.util.function.Supplier }

val s: Supplier[Int] = () -> 42
```

## クロージャ

ラムダはエンクロージングスコープの変数をキャプチャできます：

```onion
val multiplier: Int = 10
val multiply: (Int) -> Int = (x: Int) -> { return x * multiplier; }

println(multiply(5))  // 50
```

可変変数もキャプチャして変更できます：

```onion
var count: Int = 0
val increment: () -> Int = () -> {
  count = count + 1
  return count;
}

println(increment())  // 1
println(increment())  // 2
```

## 高階関数

ラムダを引数として受け取る関数の例です：

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def filter(items: List[String], predicate: (String) -> Boolean): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach item: String in items {
    if predicate(item) {
      result << item
    }
  }

  return result
}

val lines: List[String] = [
  "INFO: System started",
  "ERROR: Connection failed",
  "ERROR: Timeout"
]

val isError: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }
val errors: List[String] = filter(lines, isError)
```

## リストのパイプライン

`List` と `Iterable` にはトレイリングラムダ（`{ x -> ... }` 構文）でチェインできるヘルパーメソッドがあります：

```onion
val lengths = lines
  .filter { s -> s.contains("ERROR") }
  .map { s -> s.length() }
```

## 次のステップ

- [関数](functions.md) - 名前付き関数とメソッド
- [コレクション](collections.md) - リスト・マップとパイプライン
- [クラスとオブジェクト](classes-and-objects.md) - オブジェクト指向プログラミング
