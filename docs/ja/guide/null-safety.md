# Null安全

OnionはKotlin風のnull安全機能を持ち、`NullPointerException` をコンパイル時に防ぎます。

## Nullable型

デフォルトでは型は `null` を保持できません。`?` 接尾辞で `null` を許可します。

```onion
val name: String = "Alice"       // 非null（null を代入すると W0012 警告）
val maybeName: String? = null    // nullable: OK
```

- `T` → `T?` は許可されます（widening）
- `T?` → `T` は許可されません（明示的な処理が必要）

### null リテラルの代入は警告（W0012）

非null型に `null` リテラルを代入するのは**エラーではなく警告**です。静的に
`null` と分かっている以上エラーのほうが厳しくて良さそうに見えますが、同じ検査が
かかる場所には `null` が**正当な値**であるケースが含まれるためです。

- `val anything: Object = null`（ごく普通の JVM コード）
- 型変数 `T` の値。インスタンスなしに得られる値が `null` だけの場合があります（issue #283）

実際にエラーへ格上げする変更を試したところ、12 スイート 23 テストが失敗し、その
ほとんどが潜在的な NPE ではなく上記のような正当な用途でした。自分のコードにこう
した事情が無いなら、`--warn error` でビルド単位で厳格にできます（`--Wno
null-to-non-nullable` で抑制も可能）。

Java の API は検査しません。コンパイラはその null 許容性を知らないためです。

- Java メソッドの戻り値。
- Java メソッドへの `null` 引数。`String::format("%s", null)` や `Http::encodeUrl(null)` は警告しません。
- ただし、引数の型がレシーバの型引数そのものなら警告します。`List[String]` への `xs.add(null)` は警告されます。`String` を選んだのが自分だからです。
  その型引数がプリミティブなら、警告ではなくエラー（E0000）です。`List[Int]` への `xs.add(null)` や、`(Int) -> T` への `f(null)` が該当します。`Int` は null になりません。`null` を入れるには、型引数を `Int?` と書いてください（`List[Int?]`）。

Onion で書いたメソッドは警告します。別にコンパイルしたもの（プロジェクトの `tests/` から `src/` を呼ぶ場合や、Onion ライブラリの jar）も同じです。

厳しくするなら、まず**宣言**（`val s: String = null`）で `null` を避けるのが
効果的です。後から NPE として表面化するのはこの形だからです。

## セーフコール演算子 `?.`

レシーバが `null` のとき、式全体が `null` を返します（例外を投げません）。

```onion
val s: String? = null
val upper = s?.toUpperCase()     // null
```

## Elvis演算子 `?:`

`null` のときのデフォルト値を与えます。セーフコールと組み合わせると便利です。

```onion
val name: String? = null
val display: String = name ?: "unknown"
val u: String = s?.toUpperCase() ?: "DEFAULT"
```

### NullableプリミティブでのElvis

Elvis演算子は nullable な**プリミティブ**型にも使えます。結果はアンボックスされたプリミティブなので、非nullの `Int` / `Long` / `Double` などにそのまま代入できます。

```onion
val n: Int? = null
val v: Int = n ?: -1        // -1

val m: Int? = 42
val w: Int = m ?: -1        // 42
```

プリミティブを返すメソッドへのセーフコールと組み合わせると自然です。呼び出しは `Integer?` を返し、レシーバが `null` のとき `?:` がプリミティブのフォールバックを与えます。

```onion
val s: String? = null
val len: Int = s?.length() ?: -1    // -1（s が null）

val s2: String? = "hello"
val len2: Int = s2?.length() ?: -1  // 5
```

### 型の違うフォールバック

値とフォールバックの型が違うときは、共通の型に決まります。

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

val circles: Map[String, Circle] = [:]
val shape: Shape = circles["a"] ?: new Square(2)

val found: Option[Circle] = Option::none()
val other: Shape = found.getOrElse(new Square(2))
```

- `orElse`、`orElseGet`、`recover`、`recoverWith` も同じです。`Option`、`Result`、`Outcome`、`Future` で使えます。
- 空のリテラルは値の型になります。`Map[String, List[Int]]` に対する `m[key] ?: []` は `List[Int]` です。
- 共通の型が `Object` しかないときはエラーです。`?:` では E0001、メソッドでは E0005 になります。
- 文字列の中では、型が違ってもかまいません。`age` が `Int?` でも `"年齢: #{age ?: "不明"}"` と書けます。
  `val cell: Object = age ?: "不明"` のように、`Object` と宣言した場所でも同じです。

### 右辺に制御式を書けるElvis

`?:` の右辺には `throw` や `return` などの制御式も書けます。値が欠けているときに早期に失敗・脱出する簡潔な書き方になります。

```onion
def firstName(s: String?): String {
  val name: String = s ?: throw new RuntimeException("nil")
  return name
}

def lenOrDefault(s: String?, default: Int): Int {
  val v: String = s ?: return default
  return v.length()
}
```

ループの中では、`continue` で値のない要素を飛ばし、`break` でループを終えられます。

```onion
def total(prices: List[Int?]): Int {
  var sum = 0
  foreach p in prices {
    val price = p ?: continue
    sum += price
  }
  return sum
}
```

代わりの値を求めるのに手順がいるときは、ブロックを書きます。最後の式が値になります。

```onion
def port(given: Int?, env: Map[String, String]): Int = given ?: {
  val text = env["PORT"] ?: "8080"
  text.toIntOrNull() ?: 8080
}
```

## nullチェックとスマートキャスト

`if x != null` のブロック内では `x` が非null型に絞り込まれます（スマートキャスト）。**関数内でもトップレベルの `val` でも効きます。**

```onion
val a: String? = lookup()
if a != null {
  println(a.length)          // a はここでは String に絞られている
}
```

`!(cond)` は絞り込まれる分岐を入れ替えるので、早期リターンに使えます。

```onion
def f(s: String?): String {
  if !(s != null) { return "nil" }
  return "n" + s.length()        // s はここで String
}
```

### 値があるときだけ関数を呼ぶ {#call-with-a-value}

`x?.let(f)` は `f(x)` です。`x` が null なら、結果も null です。

```onion
def label(port: Int): String = "port " + port

val port: Int? = "8080".toIntOrNull()
val a = port?.let(label)                          // String?
val b = port?.let { p -> p + 1 } ?: 80            // Int
```

### 文字列がないか空白だけか {#missing-or-blank-text}

`isNullOrBlank()` と `isNullOrEmpty()` は `String?` にも使えます。確かめた後の文字列は `String` です。

```onion
def greet(name: String?): String {
  if name.isNullOrBlank() { return "Hello, guest" }
  return "Hello, " + name.trim()   // name はここでは String
}
```

### nullableフィールドのスマートキャスト

null チェックはローカル変数だけでなく、イミュータブル（`val`）な nullable フィールドも絞り込みます。`if field != null { ... }` のブロック内では、`T?` 型の `val` フィールドは `T` として扱われ、そのままメソッドを呼べます。

```onion
class Person {
  val name: String?
public:
  def this(name: String?) { this.name = name }
  def nameLength(): Int {
    if name != null {
      return name.length()   // ここで name は String に絞られる
    } else {
      return -1
    }
  }
}

println(new Person("Alice").nameLength())  // 5
println(new Person(null).nameLength())     // -1
```

ミュータブル（`var`）なフィールドは絞り込まれません（チェックと使用の間に値が変わりうるため。使うと E0070）。ローカルの `val` にスナップショットしてから使います。ローカルは常に絞り込まれます。

```onion
class Counter {
  var label: String?
public:
  def this(label: String?) { this.label = label }
  def show(): Int {
    val l = label            // ローカルの val にスナップショット
    if l != null {
      return l.length()      // l は String に絞られる
    } else {
      return -1
    }
  }
}

println(new Counter("hi").show())   // 2
println(new Counter(null).show())   // -1
```

ミュータブル（`var`）な**ローカル変数**も、チェックと使用の間で再代入されない限り絞り込まれます。一度だけ代入する `var` や、別の場所でのみ再代入する `var` は、必要な箇所ではちゃんと絞り込まれます。

```onion
def firstNonEmpty(lines: List[String]): String {
  var found: String? = null
  foreach line: String in lines {
    if found == null && line.length() > 0 {
      found = line
    }
  }
  if found != null {
    return found            // found（var）はここで String に絞られる
  }
  return "(none)"
}
```

代入でも絞り込まれます。`x = new Node(1)` を実行した後の `x` は `Node` です。

```onion
class Node(val value: Int) {}

def valueOf(given: Node?): Int {
  var node = given
  if node == null { node = new Node(1) }
  return node.value       // どちらを通っても null ではない
}

println(valueOf(null))    // 1
```

- `if` の後では、すべての分岐の終わりで成り立つことが、そのまま成り立ちます。`return` や `throw` で終わる分岐は数えません。
- `null` や、null かもしれない値を代入すると、絞り込みは終わります。
- 変数に代入するループ、`try`、`match` の後でも終わります。その部分は実行されなかったかもしれないためです。
- トップレベルの `var` でも同じです。ただし、関数やラムダが代入する `var` は絞り込まれません。

型を確かめたときも、`var` は同じように絞り込まれます。そのため、構造をたどるループを書けます。

```onion
interface Tree {}
record Leaf(value: Int) conforms Tree
record Branch(left: Tree, right: Tree) conforms Tree

def leftmost(root: Tree): Int {
  var tree = root
  while tree is Branch { tree = tree.left() }   // 右辺では Branch です
  return (tree as Leaf).value()
}

println(leftmost(new Branch(new Leaf(1), new Leaf(2))))   // 1
```

定番の読み取りループ `while (line = next()) != null { ... }` も同様で、`line` はループ本体の先頭で絞り込まれます。使用の**後**の再代入は絞り込みを取り消しませんが、クロージャに捕捉された `var` はクロージャ内では nullable のままです（クロージャは変数が変わった後に実行されうるため）。

### 値の中の値を調べる

レコードの要素や `val` フィールドも、変わらない値だけをたどって読むなら絞り込まれます。

```onion
record Address(city: String?)
record User(name: String, address: Address?)

def label(u: User): String {
  if u.address()?.city() != null {
    return u.address().city().toUpperCase()   // ここではどちらも null でない
  }
  return "unknown"
}

println(label(new User("Ann", new Address("Oslo"))))   // OSLO
println(label(new User("Bob", null)))                  // unknown
```

- `x?.a() != null` が成り立てば、`x` も null ではありません。
- `is` も同じです。`if e.left() is Num` の後では、`e.left()` は `Num` です。
- たどり始められるのは、再代入しないローカル変数、`this`、トップレベルの `val` です。
- 途中に `var` や自分で書いたメソッドがあると、2 度目に違う値が返り得るので絞り込みません。
  値を `val` に入れてから調べてください。

### 絞り込みが効く場所

nullチェックは、制御フロー上で値が非nullと保証される場所ならどこでも絞り込みます（`if` の `then` 節だけではありません）。以下はすべて `x` を絞り込みます:

```onion
if x != null && x.length() > 0 { ... }   // && の右オペランド（そこでは x は非null）
val ok = x == null || x.length() == 0    // || の右オペランド（左が false のとき x は非null）
while x != null { x.length() }           // while 本体（x != null のときだけ実行される）
for var i: Int = 0; x != null; i = i + 1 { x.length() }   // for 本体、同じ理由
v match { case s if s != null => s.length() ... }        // `if` でガードされた case 本体
```

`while`/`for` の絞り込みはフロー依存なので、定番のポインタ前進ループが動きます。前進の**前**の使用は絞り込まれ、再代入でその先の絞り込みが解除されます:

```onion
var cur: Node? = head
while cur != null {
  visit(cur.value)   // ここでは cur は Node に絞り込まれる
  cur = cur.next     // 前進。この先は絞り込み解除
}
```

ループの前の検査は、ループの中でも有効です。ただし、どの周回の終わりでも変数が null でないことが条件です。

```onion
class Node(val value: Int) { public: var next: Node? = null }
def lastOf(head: Node?): Int {
  var cur = head
  if cur == null { return -1 }
  while true {
    val after = cur.next          // cur は Node
    if after == null { return cur.value }
    cur = after                   // 次の周回でも Node
  }
}
```

`continue` も含めて、null のままループの先頭に戻る道が1つでもあれば、有効ではなくなります。

デフォルト値を付けたセーフコールや、リテラルとの比較でも絞り込みます。

```onion
def initial(name: String?): String {
  if name?.isEmpty() ?: true { return "?" }
  return name.substring(0, 1)          // name はここでは String
}

def isShort(name: String?): Boolean = name?.length == 3 && name.startsWith("A")
```

`if x == null || cond { return }` でガードすると、フォールスルー側で `x` が絞り込まれるので、早期リターンのガードの後では `x` は非nullになります。`var` では、次に代入するまで続きます。

## nullableに対する `==` はnull安全な値等価

`==` は静的に nullable なレシーバに対しても **値等価**（`java.util.Objects.equals` 相当）です。両方 null なら等しい、片方だけ null なら非等価、それ以外は `equals` で比較します。**事前の null チェックは不要です。**

```onion
val a: String? = compute()
if a == "expected" { println("match") }    // a が null でも安全
```

2つの数は、型が違っても値で比べます。`3L` を持つ `Long?` は `3` と等しくなります。JSON から読んだ数のように、`Object` 型の値が持つ数でも同じです。

型に `?` がない場合も同じです。`Map` はキーがないと `null` を返します。Java のメソッドも `null` を返すことがあります。

```onion
val ages: Map[String, Int] = ["ann": 30]
println(ages["bob"] == 30)        // false
println(ages["bob"] != 30)        // true
```

参照同値が必要なときは `===` を使います。

## 非null表明 `!!` とセーフインデックス `?[]`

```onion
val s: String? = definitelyThere()
println(s!!.length())        // null なら NullPointerException

val xs: List[Int]? = loadOrNull()
val first = xs?[0]               // xs が null なら null
val rest = xs?[1..]              // 範囲での取り出しも同じ
```

`!!` は「型システムより自分が確実に分かっている」ときに使い、通常は `?.` / `?:` / null チェックを優先します。

## Nullable対応ジェネリクス

型パラメータの nullability の扱いは Kotlin と同様です。

### 裸の `[T]` は nullable な型も受け付ける

境界を指定しない型パラメータは、型引数として `String` と `String?` の両方を受け付けます。

```onion
class Box[T] {
  val item: T
public:
  def this(item: T) { this.item = item }
  def get(): T { return this.item }
}

val maybe: String? = null
val box = new Box[String?](maybe)   // OK: T := String?
val out: String? = box.get()
```

`T` が nullable な型でインスタンス化される可能性があるため、ジェネリクスの本体内で `T` 型の値を直接デリファレンスすることはできません（E0057）。

<!-- onion-example: fragment reason="Inside the generic class above" -->
```onion
def show(): String {
  return this.item.toString()       // E0057: item may be null
}
```

`T?` に対するのと同じ手段（セーフコール・Elvis演算子・null チェック）を使ってください。

<!-- onion-example: fragment reason="Inside the generic class above" -->
```onion
def safe(): String? { return this.item?.toString() }
def fallback(): String { return (this.item ?: "fb").toString() }
def checked(): String {
  val it = this.item
  if it != null { return it.toString() } else { return "<null>" }
}
```

### `[T extends B]` は T を非nullに保つ

境界を指定すると、そのパラメータは非nullの型に制限されます。nullable な型引数は拒否され、本体内で `T` 型の値を自由にデリファレンスできます。

```onion
class Sorted[T extends Comparable] {
  val item: T
public:
  def this(item: T) { this.item = item }
  def show(): String { return this.item.toString() }  // OK
}

new Sorted[String]("ok")      // OK
new Sorted[String?](maybe)    // E0000: String? does not satisfy the bound
```

これは `[T extends Object]` にも当てはまります。裸の `[T]` とは違い、nullable な引数を拒否します。

### `[T extends B?]` は境界付きで nullable に戻す

```onion
class Cache[T extends Comparable?] { ... }   // String と String? の両方を受け付ける
```

### 推論

型引数の推論は、引数側が要求する場合は nullable な型を束縛し、混在した nullability をマージします。

```onion
static def first[T](a: T, b: T): T { return a }

first(maybe, "solid")   // T := String?  (String? + String がマージされる)
```

Java のクラス由来の型変数は *プラットフォーム* パラメータとして扱われます。nullability が不明なため、nullable な引数を受け付け、（他の Java の値と同様に）デリファレンス可能なままです。

### null かもしれない値のアンボックス（W0015）

null を `Int` にアンボックスすると例外になります。そのため、値か読み出し元のコレクションを Onion が作った場合を除いて警告します。

```onion
def f(n: Int): Int = n
val made = [1, 2]
val java = Arrays::asList(new Integer[2])   // null が2つ入っている

f(made[0])          // 警告なし
f(java[0])          // W0015: Java が作ったリスト
f(["a": 1]["b"])    // W0015: 見つからない検索は null
```

既定値か null チェックで解消します。

```onion
f(java[0] ?: 0)
val n = java[0]
if n != null { f(n) }
```

- 「何もない」を null で返す検索は、常に警告します（`map[k]`、`Map.get`、`Deque.poll()`）。
- キーを確かめると、`map[k]` の警告は出ません。`if k in map { f(map[k]) }`、`map.containsKey(k)`、`map[k] != null` が使えます。Map とキーは、再代入されないものに限ります。
- 要素の読み出し（`xs[i]`、`List.get`、`Iterator.next`、`Map.Entry.getValue`）は、コレクションの出どころに従います。型注釈を付けても変わりません。`val l: List[Int] = Arrays::asList(..)` は Java が作ったリストのままです。
- `List[Int]` と宣言した引数、フィールド、メソッドの結果から直接読んだ要素は信頼します。Java のリストは、渡す前に確かめてください。
- Onion で書いたジェネリックな関数やクラスは、渡されたものをそのまま返すなら信頼します。`def locked[T](body: () -> T): T = body()` なら、`locked { 1 }` に警告は出ません。`null` や `map[k]` を返し得るものは警告します。戻り値の型を `T?` にしてください。
- null チェックが効くのはローカル変数です。フィールドやトップレベルの `var` は、先に `val` へ読み出してください。
- `List[Int]` への `xs.add(null)` はコンパイルできません。ただし、リストを受け取った Java のコードは null を入れられます。その場合、`xs` からの読み出しは警告しません。

詳細は[仕様](../reference/specification.md)を参照してください。

### 空の Map で数える（W0036）

`counts[w] += 1` は、先に前の値を読みます。新しいキーには前の値がないため、例外になります。

```onion
val counts: Map[String, Int] = [:]
foreach w in ["a", "b", "a"] {
  counts[w] = (counts[w] ?: 0) + 1     // `counts[w] += 1` は W0036
}

val groups: Map[Int, List[String]] = [:]
foreach w in ["a", "bb"] {
  groups.getOrPut(w.length) { [] } << w     // `groups[w.length] << w` は W0036
}
```

`words.countBy { w -> w }` と `words.groupBy { w -> w.length }` は、同じことを1回の呼び出しで行います。
警告が出るのは、その Map をまだほかで使っていない場所だけです。

### null を返し得るライブラリの呼び出し {#library-calls-that-can-return-null}

「何もない」を null で答える標準ライブラリの呼び出しは、nullable な型を返します。
結果を確かめずに使うと E0070 になります。

```onion
def agent(req: Server.Request): String = req.header("User-Agent") ?: "unknown"

def port(config: Object): Int = Json::getInt(config, "port") ?: 8080
```

| null になるとき | 呼び出し |
|---|---|
| ヘッダー、オプション、パスがない | サーバーのリクエストとレスポンスの `header(name)`、`Args` の `option(name)`、`Config::get` |
| キーがない、または別の型の値が入っている | `Json::get`、`getString`、`getInt` などの読み出し、`asObject`、`asArray` |
| テキストを解析できない | `Json::parseOrNull`、`Yaml::parseOrNull`、`Toml::parseOrNull`、`Xml::parseOrNull` |
| もう読むものがない | `Net` の `readLine()`、チャンネルの `receive()` と `receiveTimeout(n)` |
| 値がない | `orNull()`、`minOrNull()`、`maxOrNull()`、`Json::value` の `asString()` と `raw()` |

`Json::parse` の型は `Object` のままです。ただし、文書が `null` なら結果も null です。

## 次のステップ

- [基本構文](basic-syntax.md) - 言語構文の詳細
- [標準ライブラリ](../reference/stdlib.md) - 組み込みモジュールとユーティリティ
