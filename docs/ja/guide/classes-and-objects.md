# クラスとオブジェクト

Onion はクラス、継承、インターフェースを完全にサポートします。Java や Kotlin を書いたことがあれば、ほぼそのままの感覚で使えます。

## クラス定義

`class` キーワードでクラスを定義します：

```onion
class Person {
  val name: String
  var age: Int

  public:
    def this(n: String, a: Int) {
      this.name = n
      this.age = a
    }

    def greet: String = "Hello, I'm " + this.name
}
```

`new` でオブジェクトを生成します：

```onion
val person: Person = new Person("Alice", 30)
println(person.greet())  // "Hello, I'm Alice"
```

## プライマリコンストラクタ

クラス名の後ろにパラメータを書くと、プライマリコンストラクタになります。`val`/`var` パラメータはそのままパブリックフィールドになります。何も付けないパラメータはコンストラクタの中だけにあり、親クラスへの引数とフィールド初期化子からは読めますが、メソッドからは読めません：

```onion
class Point(val x: Int, val y: Int) {
public:
  def dist(): Int { return this.x * this.x + this.y * this.y }
}

class Conf(val host: String = "localhost", var port: Int = 8080)

class Animal(val name: String)
class Dog(name: String, val breed: String) extends Animal(name)

val p = new Point(3, 4)        // p.x、p.y が使える
val c = new Conf(port = 9090)  // host はデフォルト値 "localhost"
```

`val`/`var` の前に `private`、`protected`、`internal` を書くと、フィールドを外から隠せます。

```onion
class Session(val user: String, private val key: String, private var hits: Int = 0) {
public:
  def touch(): Int { hits++; return hits }
}

val s = new Session("ann", "k1")
println(s.user)      // s.key はエラー（E0014）
```

プライマリコンストラクタを持つクラスにも `def this` でコンストラクタを追加できます。
その場合、各 `def this` は `: this(...)` で**プライマリコンストラクタに委譲**します。
詳しくは次節を参照してください。

## コンストラクタ

Onion のコンストラクタは Scala / Kotlin と同じ primary / secondary モデルです。

- **プライマリコンストラクタ**は、クラス名の後ろのパラメータリストと `extends` 節の
  引数を合わせたものです。親クラスのコンストラクタを呼ぶのはここだけで、`val`/`var`
  パラメータをフィールドに格納するのもここです。
- **セカンダリコンストラクタ**はクラス本体の `def this(...)` です。プライマリ
  コンストラクタを持つクラスでは、すべてのセカンダリは `: this(...)` で（直接、または
  別のセカンダリ経由で）プライマリに委譲します。この規則があるおかげで、プライマリの
  `val` フィールドが未初期化のまま観測されることはなく、親クラスは常に `extends` 節に
  書いた通りに構築されます。

```onion
class Point(val x: Int, val y: Int) {
public:
  def this(x: Int) : this(x, 0) { }      // セカンダリ: プライマリに委譲
  def this : this(0) { }                 // セカンダリ同士でチェインしてもよい
  def dist(): Int { return x * x + y * y }
}

val a = new Point(3, 4)
val b = new Point(3)                     // y == 0
val c = new Point()                      // x == 0, y == 0
```

プライマリコンストラクタを持つクラスでは、引数があるのに委譲しない `def this` はエラーです（`E0087`）。

### 生成時に動くコード

プライマリコンストラクタのあるクラスに引数のない `def this { ... }` を書くと、`new` のたびに動きます。

```onion
class Grid(val rows: Int, val cols: Int, fill: (Int, Int) -> Int) {
  val cells: Int[][] = new Int[rows][cols]
public:
  def this {
    if rows < 1 { throw new IllegalArgumentException("rows: #{rows}") }
    foreach r in 0..<rows { foreach c in 0..<cols { cells[r][c] = fill(r, c) } }
  }
  def at(r: Int, c: Int): Int = cells[r][c]
}

println(new Grid(2, 3, (r, c) -> r * 10 + c).at(1, 2))   // 12
```

- パラメータの格納とフィールド初期化子が済んだ後に動きます。
- プライマリコンストラクタのパラメータをすべて読めます。`val`/`var` パラメータの名前に代入すると、フィールドが変わります。
- 書けるのは1つのクラスに1つだけです。`throws` は、メソッドと同じく本体の前に書きます。
- 委譲する `def this : this(0) { }` は、これまでどおり普通のコンストラクタです。

### 親クラスへの引数

親クラスのコンストラクタ引数は `extends` 節に書き、書けるのはそこだけです。
セカンダリコンストラクタはプライマリに委譲することで親に到達します。

```onion
class Animal(val name: String)

class Dog(name: String, val breed: String) extends Animal(name) {
public:
  def this(name: String) : this(name, "mixed") { }
}
```

パラメータリストが無くても `extends` に引数があれば、それを親に渡す引数なしの
プライマリコンストラクタになります（Kotlin / Scala と同じ読み方です）。

```onion
class Rex extends Animal("Rex") { }      // new Rex().name == "Rex"
```

### プライマリコンストラクタを持たないクラス

パラメータリストも `extends` の引数も無いクラスにはプライマリコンストラクタがありません。
その `def this` は暗黙に親クラスの引数なしコンストラクタを呼び、互いに委譲できます。

```onion
class Rectangle {
  val width: Int
  val height: Int
public:
  def this(w: Int, h: Int) {
    this.width = w
    this.height = h
  }
  def this(size: Int) : this(size, size) { }
  def this : this(0) { }
}
```

このようなクラスから親クラスに引数を渡すことはできません。必要ならプライマリ
コンストラクタを書いてください。（以前は `def this(x) : (x) { }` という形でそれが
できましたが、この形はもうありません。コンパイラは `extends` 節を書くよう案内します。）

### フィールド初期化子

フィールド初期化子は、プライマリコンストラクタがパラメータを格納した**後**に実行されます。
`val`/`var` の有無に関係なく、プライマリのパラメータをすべて読めます。

```onion
class Account(val opening: Int) {
public:
  var balance: Int = opening        // プライマリが格納したばかりのフィールドを読む
  var history: List[Int] = [opening]
}

class Timer(seconds: Int) {
public:
  val millis: Long = seconds * 1000L   // コンストラクタのパラメータを読む
}
```

初期化子は `new` がどのコンストラクタを通ったかに関係なく、プライマリの中で 1 回だけ
実行されます。`val`/`var` の付かないパラメータは、フィールドになるわけではありません。

- メソッドや `static` の初期化子から読むとエラーです（`E0002`）。そこで使うなら `val` か
  `var` を付けて宣言します。
- 初期化子の中では、同じ名前のフィールドより優先されます。
- 初期化子の中のラムダは、コンストラクタが終わった後もその値を保持します。

値が型を示すときは、フィールドの型を省けます。`new T(...)`、`1` や `re"\d+"` のようなリテラル、`(e as T)` の場合です。

```onion
class Cache {
  val lock = new java.util.concurrent.locks.ReentrantLock()
  val seen = new java.util.HashSet[String]()
  val word = re"\w+"
  var hits = 0
}
```

- リストやマップのリテラルは、値がすべて同じ種類なら型を省けます: `val weights = ["a": 1, "b": 2]`。
- 呼び出しや空のリストなど、ほかの値では型が必要です: `val history: List[Int] = []`。
- enum の定数でも型を省けます: `var state = State::IDLE`。
- ライブラリの定数や静的な呼び出しでも省けます: `val pool = Executors::newFixedThreadPool(4)`。
  同じプログラムの中のクラスを呼ぶときは、型が必要です（`E0135`）。`Math::abs(x)` のように、結果の型が引数で変わるときも同じです。
- コンストラクタの引数をそのまま入れるフィールドは、引数の型になります: `class Lru(limit: Int) { val max = limit }`。
- `new T(...)` の型はちょうど `T` です。より広い型にしたいときは型を書きます: `val seen: Set[String] = ...`。

### 検査例外

コンストラクタが投げる検査例外は、メソッドと同じく本体の前の `throws` で宣言します。
Onion は検査しません。Java の呼び出し側は、捕捉するか宣言する必要があります。

```onion
import { java.io.IOException }

class Source(val path: String) {
public:
  def this(dir: String, name: String) : this(dir + "/" + name) throws IOException {
    if name == "" { throw new IOException("no name") }
  }
}
```

### 自作の例外

メッセージと原因を、親クラスにそのまま渡します。原因は省略できます。

```onion
class DeployFailed(msg: String, cause: Throwable? = null) extends RuntimeException(msg, cause)

try {
  throw new DeployFailed("no space left")
} catch e: DeployFailed {
  println(e.getMessage())
}
```

### コンストラクタ引数の中でできないこと

委譲引数を評価している時点ではオブジェクトがまだ存在しないので、`: this(...)` や
`extends B(...)` の引数の中で `this` やフィールドを読むことはできません（`E0090`）。
パラメータか定数を渡してください。クロージャは `this` を捕捉して後で実行されるので
問題ありません。互いに委譲し合って循環するコンストラクタは、`new` でスタックオーバー
フローする代わりに拒否されます（`E0088`）。record と enum は正準コンストラクタを持つため、
別のコンストラクタは宣言できません（`E0089`）。

record は、パラメータのない `def this` で成分を検査できます。

```onion
record Interval(lo: Int, hi: Int) {
public:
  def this {
    if lo > hi { throw new IllegalArgumentException("lo > hi") }
  }
}
```

- `copy` も含めて、生成のたびに実行されます。成分が格納される前に動きます。
- 成分は変数として見えます。代入すると、格納される値が変わります。
- `return` は書けません。また、1 つの record に 1 つだけです（`E0089`）。

プライマリコンストラクタは常に public です。private なコンストラクタ（ファクトリメソッド
パターン）が欲しいクラスは、プライマリを宣言せず、デフォルト（private）セクションに
`def this` を書きます。

## フィールドとアクセス修飾子

フィールドは**デフォルトでprivate**です。`public:` セクションで公開します：

```onion
class BankAccount {
  var balance: Double    // private
  val accountNumber: String  // private

  public:
    val owner: String  // public

    def this(owner: String, initial: Double) {
      this.owner = owner
      this.balance = initial
      this.accountNumber = "UNKNOWN"
    }

    def deposit(amount: Double): void {
      this.balance = this.balance + amount
    }

    def getBalance: Double = this.balance
}
```

`internal` を付けたメンバーは、書いたセクションに関係なく、同じモジュールの中でだけ見えます：

```onion
module app.core
class Cache {
  internal var hits: Int                  // app.core のどのクラスからも読み書きできる
public:
  def this { hits = 0 }
  internal def reset(): void { hits = 0 } // 別のモジュールからは呼べない: E0013
}
```

- JVM 上ではパッケージプライベート（アクセス修飾子なし）のメンバーになります。同じパッケージの Java コードからも使えます。
- `internal class` は、同じモジュールの中でだけ名前を書けます（外では E0015）。
- アクセス修飾子のない Java のメンバーやクラスも同じ規則です。パッケージと同じ名前のモジュールからだけ使えます。

## メソッド

### インスタンスメソッド

インスタンスのデータを操作するメソッド：

```onion
class Circle {
  val radius: Double

  public:
    def this(r: Double) {
      this.radius = r
    }

    def area: Double = 3.14159 * this.radius * this.radius

    def circumference: Double = 2.0 * 3.14159 * this.radius
}

val circle: Circle = new Circle(5.0)
println("Area: " + circle.area())
```

### メソッドのオーバーロード

同じ名前で引数の異なる複数のメソッドを定義できます：

```onion
class Printer {
  public:
    def print(value: Int): void {
      println("Int: " + value)
    }

    def print(value: String): void {
      println("String: " + value)
    }

    def print(value: Double): void {
      println("Double: " + value)
    }
}

val printer: Printer = new Printer
printer.print(42)
printer.print("Hello")
printer.print(3.14)
```

### ゲッターとセッターメソッド

```onion
class Person {
  var name: String = ""
  var age: Int

  public:
    def getName: String = this.name

    def setName(name: String): void {
      this.name = name
    }

    def getAge: Int = this.age

    def setAge(age: Int): void {
      if age >= 0 {
        this.age = age
      }
    }
}
```

## `this` 参照

現在のインスタンスは `this` で参照します：

```onion
import {
  javax.swing.JButton;
  java.awt.event.ActionEvent;
  java.awt.event.ActionListener;
}

class ButtonHandler conforms ActionListener {
  public:
    def actionPerformed(event: ActionEvent): void {
      val button: JButton = event.getSource() as JButton
      button.addActionListener(this)  // このインスタンスへの参照
    }
}
```

`this` が使えるのはインスタンスのコンテキストだけです。static メソッドや static フィールドから参照することはできません。

以前の Onion は `this` の別の書き方として `self` も受け付けていました。`self` は廃止されました。今はエラー E0117 になり、`onion migrate` が書き換えます（[移行ガイド](../migration/pre-1.0.md)を参照）。

## staticメンバー

`static` キーワードでクラスレベルのメンバーを宣言します。アクセスには `::` を使います：

```onion
class MathUtils {
  public:
    static val PI: Double = 3.14159

    static def square(x: Double): Double = x * x
}

val area: Double = MathUtils::PI * MathUtils::square(5.0)
```

## Records

Recordsは`equals`、`hashCode`、`toString`、`copy`が自動生成される不変データクラスです：

```onion
record Point(x: Int, y: Int)

val p = new Point(1, 2)
p.x()            // コンポーネントアクセス（メソッド呼び出し）
p.copy(y = 9)    // 名前付き引数で部分コピー
p.copy()         // フルクローン
```

型パラメータも使えます：

```onion
record Pair[A, B](first: A, second: B)

val p = new Pair[String, Integer]("gen", 9)
val (s, n) = p              // 分割代入
p.copy(second = 42)         // 名前付き引数でコピー
```

recordはクラスやenumと同じく、`{ ... }` のメソッド本体——インスタンスメソッド・静的
ファクトリ・privateヘルパー・演算子メソッド——を持てます。メソッドは自動生成された
コンポーネントアクセサを参照できます：

```onion
record Fraction(num: Int, den: Int) {
public:
  static def of(n: Int, d: Int): Fraction {
    val g = gcd(Math::abs(n), d)
    return new Fraction(n / g, d / g)
  }
  def plus(o: Fraction): Fraction =         // `+` 演算子を実装
    Fraction::of(num() * o.den() + o.num() * den(), den() * o.den())
private:
  static def gcd(a: Int, b: Int): Int { ... }
}

val third = Fraction::of(1, 3)
val one = third + third + third            // ちょうど 1/1
```

本体にはフィールドも宣言できます。`static val` は record 型の定数です。インスタンス
フィールドは、record を作るときにコンポーネントから計算されます：

```onion
record Circle(radius: Double) {
  val squared: Double = radius * radius      // 最初のセクションより前: private
public:
  static val UNIT: Circle = new Circle(1.0)
  def area(): Double = squared * 3.14
}

println(Circle::UNIT.area())   // 3.14
```

`==`、`toString`、`copy`、パターンの対象になるのはコンポーネントだけです。

本体で成分のアクセサを定義し直すことはできません。`Fraction` に `def num(): Int` を書くと
E0010 になります。メソッド名を変えてください。`num(scale: Int)` のように引数のある
オーバーロードは書けます。

## 演算子オーバーロード

二項演算子は左オペランドのメソッドにディスパッチされます（Kotlinスタイル）：`a + b` は `a.plus(b)` を呼び出します：

```onion
class Vec {
  val x: Int
  val y: Int
public:
  def this(x: Int, y: Int) { this.x = x; this.y = y }
  def plus(o: Vec): Vec { return new Vec(this.x + o.x, this.y + o.y) }
  def times(k: Int): Vec { return new Vec(this.x * k, this.y * k) }
}

val v = new Vec(1, 2) + new Vec(3, 4)   // Vec(4, 6)
val w = new Vec(1, 2) * 3               // Vec(3, 6)
```

単項の `-a` は `a.negate()` を呼び出します。

### 金額と大きな数

`BigDecimal` と `BigInteger` では、これらの演算子をそのまま使えます：

```onion
import { java.math.BigDecimal }

val price = new BigDecimal("19.99")
var total = price * 3 + new BigDecimal("4.50")   // ちょうど 64.47
total -= new BigDecimal("0.47")
println(-total / 7)                              // -9.142857142857142857142857142857143
println(total > 0)                               // true
println(100 - total)                             // 36.00
```

- 相手は同じ型か、`Int`、`Long` です。左右どちらに書いてもかまいません。`Double` は正確な値ではないため E0001 になります。
- `BigDecimal` の `/` は有効数字34桁を残し、端数は偶数丸めにします。丸め方を選ぶときは
  `a.divide(b, 2, RoundingMode::HALF_UP)` を呼びます。
- `==` は値を比べます。`1.0` と `1.00` は等しく、`0.00` に対する `a == 0` も成り立ちます。
- `equals` は小数点以下の桁数も比べます。金額を持つコレクションやレコードも同じです。
  `1.0` と `1.00` では `[a].contains(b)` は false です。先に `a.setScale(2)` で桁数をそろえます。

## Enums

Enumsは標準JVM enumにコンパイルされます。データを持つenumも定義できます：

```onion
enum Color { RED, GREEN, BLUE }

enum Planet(mass: Double) {
  MERCURY(3.3e23),
  EARTH(5.97e24)
}

println("" + Planet::EARTH.mass())
foreach p: Planet in Planet::values() {
  println(p.name() + " = " + p.mass())
}
Planet::valueOf("EARTH")                  // その名前の定数がなければ例外
"PLUTO".toEnumOrNull(Planet::class)       // こちらは null
```

Enumsは定数リストの後のアクセスセクションでメソッドを宣言できます——
インスタンスメソッドは各定数のデータを、staticメソッドは `values()` を参照できます。
`static val` も宣言でき、定数の後に初期化されます：

```onion
enum Planet(mass: Double) {
  MERCURY(3.3e23),
  EARTH(5.97e24)
public:
  def heavierThan(other: Planet): Boolean {
    return this.mass() > other.mass()
  }
}
```

### 代数的データ型（`case` case）

case が `case` キーワードを使うと、各 case は**自分自身の**フィールドを持てます。
enum が積の和（sum-of-products）になり、代数的データ型を書くのに `sealed
interface` ＋ `record` を手書きする必要がなくなります：

```onion
enum Shape {
  case Circle(radius: Double)
  case Square(side: Double)
  case Origin
public:
  def area(): Double = this match {
    case c: Circle => c.radius() * c.radius() * 3.14
    case s: Square => s.side() * s.side()
    case o: Origin => 0.0
  }
}

val c: Shape = new Circle(2.0)
c.area()                      // 12.56
```

product case（`case Circle(radius: Double)`）はアクセサ付きの型付きフィールドを
持ち、singleton case（`case Origin`）は `new Origin()` で使う 0 フィールド case です。
enum は case ごとに `record` を持つ `sealed interface` に desugar されるので、
網羅性チェック（`E0042`）と `match` パターンマッチが自動で効きます。

case は enum の名前を付けて書くこともできます。`new Shape.Circle(2.0)` や
`case Shape.Circle(r) =>` です。どちらの名前も同じクラスを指します。フィールドのない case は、
名前だけでも（`case Origin =>`）、enum の名前を付けても（`case Shape.Origin =>`）調べられます。

1つのモジュールの2つの enum が、同じ名前の case を持てます。その case は enum の名前を付けて
書きます。`match` の中では、調べる値の型から決まるので付けません。

```onion
enum Request { case Text(body: String); case Close }
enum Reply { case Text(status: Int, body: String); case Close }

def body(r: Reply): String = r match {
  case Text(_, b) => b
  case Close => ""
}

body(new Reply.Text(200, "ok"))      // new Text(..) だけでは E0003
```

`case` 形式の enum は `java.lang.Enum` ではなく sealed 階層なので、
`values()`/`valueOf()`/`ordinal()` は付きません。それらが必要なときは上の定数形式を
使ってください。

sealed 階層であるがゆえに、`case` 形式の enum は型パラメータを取れます。
`Option` 相当の型が書けるのはこのためです。

```onion
enum Opt[T] {
  case Some(value: T)
  case Nothing
}

def describe(o: Opt[String]): String = o match {
  case s: Some => "some: " + s.value()   // ここでの s は Some[String]
  case n: Nothing => "none"
}
```

型パラメータは生成される interface と各 case の record に引き継がれます。また型
パターンはスクルーティニーの型引数を復元するので、`Opt[String]` から `Some` を
マッチすると `Some[String]` に束縛され、`s.value()` は裸の `T` ではなく `String` に
なります。定数形式の enum は型パラメータを取れません（`java.lang.Enum` になり、
JVM がジェネリックな enum を許さないためです）。

### 独自の節が必要な case

`case` 行には本体も `derive!` も `from` も付けられません。ある case だけにメソッド、
ビルド時に検査する述語、独自の JSON 変換、正規表現パーサが必要なときは、その case を削除します。
代わりに、enum に `conforms` する `record` を enum の外で宣言してください。

```onion
enum Msg {
  case Ping(id: Int)
  case Pong(id: Int)
}

record Pang(id: Int) derive!(Json) conforms Msg {
public:
  static def idIsKept(): Boolean
    ensures result
    = new Pang(3).id() == 3
  def label(): String = "pang " + id()   // メソッドは public: の下に書きます
}

def kind(m: Msg): String = m match {
  case p: Ping => "ping"
  case p: Pong => "pong"
  case p: Pang => Pang::toJson(p)   // この行を省くと match は E0042 になります
}
```

この record も enum の sealed 集合に加わります。そのため `match` には引き続き列挙が必要です。
ジェネリックな enum では、型パラメータを両側に書きます:
`record Some[T](value: T) conforms Opt[T]`。

## ジェネリッククラス {: #generic-classes }

クラスは `[]` で型パラメータを取れます。型パラメータは本体で通常の型として使えます：

```onion
class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}
```

コンストラクタは型引数を推論するので `new Box(...)` に `[T]` は不要です（ダイヤモンド）。期待される型があればそこから、無ければコンストラクタ引数から推論されます（ジェネリックメソッド呼び出しが引数から推論するのと同じ仕組みです）。明示指定も可能で、いずれも同じ結果になります：

<!-- onion-example: fragment reason="Uses the class defined above" -->
```onion
val b: Box[String] = new Box("x")           // 期待型から T を推論
val b2: Box[String] = new Box[String]("y")  // 明示指定 — 同じ結果
val b3 = new Box("z")                       // 引数から T を推論
```

Javaのクラスも、引数から型引数が決まります：

```onion
import { java.util.* }

record Job(id: Int, priority: Int)

val ages = ["bob": 27, "ann": 41]
val sorted = new TreeMap(ages)                                        // TreeMap[String, Int]
val copy = new ArrayList([1, 2, 3])                                   // ArrayList[Int]
val queue = new PriorityQueue((a: Job, b: Job) -> b.priority() - a.priority())   // PriorityQueue[Job]
```

引数の型が違うときは、共通の型に決まります。関数でもコンストラクタでも同じです：

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

def pick[T](a: T, b: T): T = a

val shape: Shape = pick(new Circle(1), new Square(2))   // T は Shape
val n: Double = pick(1, 2.5)                            // T は Double
// pick("a", 1)                                         // E0000: 共通の型が無い
```

- リストやマップのリテラルは、ほかの引数に合わせます。`Shape` と並ぶ `[new Square(2)]` は `List[Shape]` になります。
- 変数に入ったリストの型は変わりません。ほかの引数がそのリストに合う必要があります。

ラムダも手がかりになります。パラメータの型は、クラスやほかの引数から決まらないときだけ書きます：

```onion
class Loader[K, V](val load: K -> V) {}
val lengths = new Loader((k: String) -> k.length())     // Loader[String, Int]

class Grid[T](val rows: Int, val cols: Int, val fill: (Int, Int) -> T) {}
val grid = new Grid(2, 3, (r, c) -> r * 3 + c)          // Grid[Int]

def size(s: String): Int = s.length()
val sizes = new Loader(size)                            // Loader[String, Int]
```

ラムダとほかの引数の型が違うときは、ほかの引数で決まります。ラムダは、サブタイプや、より小さい数の型を返せます：

```onion
interface Clock { def now(): Long }
class FixedClock(val at: Long) conforms Clock { public: def now(): Long = at }

def bind[T](kind: Class[T], make: () -> T): T = make()

val clock = bind(Clock::class) { new FixedClock(42L) }  // T は Clock
// bind(Clock::class) { "x" }                           // E0000: Clock ではない
```

引数からの推論は、すべての型パラメータが引数によって決まる場合にのみ働きます。決め手が無い場合、raw なジェネリック型は従来どおりエラーになります（E0066）。期待型を注釈するか、型引数を明示してください：

```onion
class Empty[T] { public: def this {} }

// val bad = new Empty()    // E0066: T を推論する材料が無い。
                            // `new Empty[String]()` と書くか、期待型を注釈する
```

型引数は不変です（`Box[Dog]` は `Box[Animal]` ではありません。[変数と型](variables-and-types.md)を参照）。

## 入れ子の型

クラス、レコード、enum の本体の中で、型を宣言できます。宣言できるのは `class`、`record`、`interface`、`enum` です。

```onion
class Parser {
  record Pending(name: String, at: Int)      // 最初のセクションより前: private

public:
  final class Result {
    val count: Int
  public:
    def this(count: Int) { this.count = count }
  }
  enum Mode { STRICT, LOOSE }

  static def run(mode: Mode): Result = new Result(new Pending("x", 1).at())
}

val r: Parser.Result = Parser::run(Parser.Mode::STRICT)
```

- **名前。** 外側の型（ホスト）の中では単純名（`Result`）で書きます。外では修飾します（`Parser.Result`）。
- **外側のインスタンスは持ちません。** 入れ子の型は Java の `static` な入れ子クラスと同じです。ホストのフィールドや型パラメータは見えません。
- **アクセス。** 書いたセクションで決まります。`private:` セクション、または最初のセクションより前に書いた型は、それを囲む最も外側の型の中でだけ名前を書けます（外では E0015）。
- **ホストのメンバー。** ホストの static メンバーは修飾して書きます（`Parser::run(...)`）。`private` なメンバーは、その型だけのものです。ホストと入れ子の型は、互いの private なメンバーを見られません。
- **深さ。** 入れ子の型の中に、さらに型を宣言できます（`A.B.C`）。
- **case enum。** 入れ子の `case` enum のケースは、その enum の隣に置かれます。`Draw.Shape` のケースは `Draw.Circle` です。
- **Java。** JVM 上の名前は `Parser$Result` です。Java からは `Parser.Result` と書きます。

インターフェースの本体でも、トレイトの本体でも型を宣言できます。その型は public で、メソッドの間に書きます。

```onion
sealed interface Res[T, E] {
  record Ok[T, E](value: T) conforms Res[T, E]
  record Err[T, E](error: E) conforms Res[T, E]
  def isOk(): Boolean = this is Ok
}

val r: Res[Int, String] = new Res.Ok[Int, String](3)
```

## 次のステップ

- [継承](inheritance.md) - クラスの拡張とインターフェースの実装
- [Javaとの相互運用](java-interop.md) - Javaクラスの活用
- [関数](functions.md) - メソッドと関数の詳細
