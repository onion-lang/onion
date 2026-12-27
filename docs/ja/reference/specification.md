# 言語仕様

このページでは、現在のコンパイラによって実装されている Onion の構文と意味論を要約します。構文の正本はパーサー（`OnionFastParser.on`）です。

## 字句構造

### キーワード

```
abstract     and          as           break        case         catch
class        const        continue     def          do           else
enum         extends      extension    false        final        finally
for          foreach      forward      goto         if           import
instance     interface    internal     is           module       new
null         or           override     private      protected    public
record       return       sealed       self         static       super
synchronized this         throw        throws       trait        true
try          type         val          var          volatile     while
yield
```

キーワードはバッククォートでエスケープすれば識別子として使えます: `` `class` ``。

次の2つは、キーワードになり得ない場所では、バッククォートなしで名前として使えます。

- `type`、`record`、`instance`、`forward` は、後ろに宣言が続かなければ名前です。`val type = 1`、`record Token(type: Kind)`、`foreach record in rows { }` と書けます。
- `class`、`this`、`super`、`new` 以外のキーワードは、`.`、`?.`、`::` の後と、シグネチャが続く `def` の後では名前です。`p.or(q)`、`token.type()`、`Thread::yield()`、`def is(kind: Kind): Boolean` と書けます。

`self` は予約語のままですが、廃止されました。使うとエラー E0117 になります。現在のインスタンスは `this` と書きます。

### 識別子

- 文字またはアンダースコアで始まり、文字、数字、アンダースコアが続く
- 大文字と小文字を区別

### リテラル

**整数リテラル**（任意の数値リテラルでアンダースコアを桁のグループ化に使えます）:
- 10進数: `42`、`1_000_000`
- 16進数: `0xFF`、`0xFF_FF`
- 2進数: `0b1010`、`0b1010_1010`
- 先頭の 0 は無視されます。`077` は 77 で、警告 W0039 が出ます。8進数は `"77".toInt(8)` と書きます

接尾辞で型を選択: `B` (Byte)、`S` (Short)、`L` (Long)。接尾辞なしの整数は `Int`。

**浮動小数点:** `3.14`、`1.23e10`、`1_234.5` — デフォルトは `Double`。
`f`/`F` で `Float`、`D` で明示的な `Double`。

**文字列:** `"text"`（通常のエスケープ付き。`\u00e9` と `\u{1F600}` も書けます）。`"""..."""` で複数行。
三重引用符の文字列は、引用符で終わることもできます: `"""say "hi""""`。
文字列補間は `#{expr}` で式を埋め込みます（補間内の入れ子文字列リテラルも許可）。
`#{expr,8}` は値を 8 桁に右寄せし、`#{expr,-8}` は左寄せします。
`#{expr:.2f}` は数値の書式を、`#{day:yyyy-MM-dd}` は日付の書式を指定します（[Format](stdlib.md#format-モジュール) を参照）。

**文字:** `'A'`、`'\n'`。**真偽値:** `true`、`false`。**Null:** `null`。

**コレクションリテラル:** `[1, 2, 3]` は `List` を構築。`["a": 1, "b": 2]` は
挿入順の `Map` を構築。`[:]` は空のマップ。

**範囲:** `a..b`（包含）、`a..<b`（排他）— `foreach` で反復可能で、コレクションを
実体化しません。2つの `Int` は `onion.Range` になります。`Long`、`Char`、`LocalDate` の範囲も反復できます。
ほかの大小のある型の範囲では、`in` だけが使えます。[ほかの値の範囲](stdlib.md#ほかの値の範囲)を見てください。

## 型システム

### プリミティブ型

| 型 | サイズ |
|------|------|
| `Byte` / `Short` / `Int` / `Long` | 8/16/32/64ビット整数 |
| `Float` / `Double` | IEEE 754 |
| `Char` | 16ビット Unicode |
| `Boolean` | `true`/`false` |

大文字で始まる名前はプリミティブを表します。ボックス化ラッパークラスは
`JByte`、`JInteger`、`JDouble` などとして利用可能。`Object`/`Number` コンテキストへの
ボックス化は自動です。

### 参照型

- **クラス / インターフェース型**、適用済みジェネリクスを含む: `List[String]`、`Box[T]`
- **配列型**: `T[]`、`T?[]`（nullable 要素）、多次元 `T[][]`
- **関数型**: `Int -> Int`、`(Int, Int) -> String`
- **Nullable 型**: `T?` — 下記参照
- **Null 型**（`null` の型）と **ボトム型**（`return`/`throw`/`break`/`continue` などの
  非返却式）

### Nullable 型と Null 安全

`T` は `null` を保持できません。`T?` は `null` を保持できます。`T → T?` は暗黙に
拡大されます。`T? → T` はアンラップが必要です。

- `x?.member` — 安全呼び出し、結果は nullable に拡大
- `xs?[i]`、`xs?[1..3]` — 安全インデックス
- `x ?: default` — Elvis。フォールバックが null でない場合、結果型から null 性が失われる。フォールバックにはブロック `x ?: { ... }` も書け、最後の式が値になる
- `x!!` — 非 null アサーション（null のとき `NullPointerException` を投げる）
- スマートキャスト: `if x != null { ... }` は不変ローカルと一度も代入されない
  パラメータを狭める。`is` チェックも同様に狭め、`!(cond)` はどちらの分岐が
  狭まるかを入れ替える。`if x is Closeable` の後も、`x: Shape` は `Shape` として使える。
  `Tree[Int]` に対する `x is Node` は `Node[Int]` になる
- `var` は、null のチェックか `is` で確かめるか、null でない値を代入すると狭まり、再び代入され得るところまで続く。
  `if` の後では、すべての分岐の終わりで成り立つことが、そのまま成り立つ。
  変数に代入するループの前で成り立つことは、ループの先頭に戻るどの道でも成り立つなら、ループの中でも成り立つ
- いつも同じ値を返す経路（`task.due()` など）も同じように絞り込まれます。不変ローカル、
  `this`、static な `val` から、レコードの要素と `val` フィールドだけをたどるものです。
  レコードの中の `due()` は `this.due()` のことなので、同じように絞り込まれます。
  `a?.b() != null` は `a` と `a.b()` の両方を絞り込みます
- `null` リテラルを non-null 型に代入すると警告（W0012）
- `Object` はあらゆる nullable 値を受け入れる（Scala の `Any` のようなトップ型）

### ジェネリクス {: #generics }

`[]` 構文の消去ベースジェネリクス: `class Box[T]`、`def first[T](xs: List[T]): T`、
`record Pair[A, B](first: A, second: B)`。ワイルドカード `?`（`_` とも書けます）、`? extends T`、
`? super T` を型引数として受け入れます。

型引数は不変です。例外は2つです。`Option`、`Result`、`Outcome`、`Future`、`Pair` は、各引数が求める型の
派生型なら代入できます。関数型は、結果が派生型で、各パラメータが基底型なら代入できます。数値は変換しません。
`Option[Int]` は `Option[Long]` ではありません。

プリミティブ型も型引数として使えます。内部ではボックス化されます
（`Int` -> `Integer`）ので、`Comparator[Int]` のような Java 汎用インターフェースを
プリミティブなパラメータ型で実装できます。コンパイラは消去されたボックス化された
契約とプリミティブ実装の間のブリッジを生成します。

```onion
class IntComparator conforms Comparator[Int] {
public:
  def compare(a: Int, b: Int): Int {
    return a - b
  }
}

val nums: List[Int] = [5, 1, 3]
Collections::sort(nums, new IntComparator())
```

型パラメータの null 性は Kotlin に従います。

- 裸の `[T]` は nullable 型引数を受け入れ（`Box[String?]`）。ジェネリック本体では
  型 `T` の値を直接デリファレンスできません（E0057）。`?.`、`?:`、`!!` または
  null チェックで狭めるまで
- `[T extends B]` は `T` を非 null に制限し、直接デリファレンスを許可。
  `[T extends B?]` は境界 `B` で nullable に戻す
- Java クラスの型変数は *プラットフォーム*: 両方向で寛容

### 型変換

拡大（`Byte → Short → Int → Long → Float → Double`、`Char → Int`）は自動です。
縮小には `as` が必要です。

```onion
val i: Int = (3.14 as Int)
```

`as` は参照キャストでもあります: `(obj as JButton).getText()`。
`expr is Type` は実行時型をテストします。

## 宣言

### 変数

```onion
val name: Type = expr     // 不変
var name: Type = expr     // 可変
val inferred = expr       // ローカル型推論
val (a, b) = recordValue  // 分解（records / Map.Entry / List と配列は添字順）
val (first, rest...) = xs // 最後の名前は、List や配列の残りを受け取ります
val (a, (b, c)) = nested  // 要素もさらに分解できます。foreach と末尾のラムダでも同じです
```

### 関数

```onion
def name(param: Type, opt: Type = default): ReturnType { body }
def name(param: Type): ReturnType = expression      // 式本体
def vararg(parts: String...): String { ... }        // 可変長引数
def generic[T](x: T): T { ... }                     // メソッド型パラメータ
```

呼び出し側は名前付き引数を渡せます（`f(b = 2, a = 1)`）。省略されたパラメータは
デフォルトから埋められます（`T...` の前のパラメータも同じです）。メソッド、コンストラクタ、records はすべて
名前付き引数とデフォルトをサポートします。
最後の引数には `xs...` と書けます。`Iterable` か配列の要素が、`T...` のパラメータに入ります
（`T...` のパラメータがなければE0133）。
引数は書いた順に評価されます。

### クラス

<!-- onion-example: fragment reason="A template of the syntax" -->
```onion
class Name [TypeParams] [(primary params)] [extends Super[(args)]] [conforms I1, I2] {
  sections
}
```

**プライマリコンストラクタ:** `val`/`var` パラメータは public
（final/mutable）フィールドを自動的に宣言します。プレーンなパラメータは
コンストラクタ内でのみ存在します。`extends Super(args)` とインスタンスフィールドの初期化子
からは読めますが、メソッドからは読めません（E0002）。クラス本体はオプションです。

```onion
class Point(val x: Int, val y: Int)
class Dog(name: String, val breed: String) extends Animal(name)
```

**セカンダリコンストラクタ**は `def this` で宣言し、`: this(...)` で兄弟コンストラクタに
委譲します。プライマリコンストラクタ（パラメータリスト、または `extends` の引数、または
その両方）を持つクラスでは、すべてのセカンダリはプライマリに委譲しなければなりません
（E0087）。例外は、引数のない `def this { ... }` です。1つだけ書けて、フィールド初期化子の後に
毎回動きます。親クラスのコンストラクタを呼び、`val`/`var` パラメータをフィールドに格納するのは
プライマリだけです。プライマリを持たないクラスでは、`def this` は暗黙に親クラスの引数なし
コンストラクタを呼びます。

<!-- onion-example: fragment reason="A template of the syntax" -->
```onion
def this(params) : this(args) { body }   // 兄弟コンストラクタへ委譲
def this(params) { body }                // プライマリを持たないクラスでのみ
def this(params) throws E1, E2 { body }  // `throws` はメソッドと同じ。`: this(args)` があればその後ろ
```

メンバーはデフォルトで private です。`public:` / `protected:` / `private:` セクションで
可視性を設定します。`internal` を付けたメンバーはセクションの可視性を受けません。
同じモジュールの中でだけ見え、JVM 上ではパッケージプライベートになります。`internal` を
付けた型も同じです。アクセス修飾子のない Java のメンバーやクラスも、パッケージと同じ名前の
モジュールからだけ使えます。`static def` で static メソッドを、`static val` で定数を宣言。
フィールドの初期化子は宣言順に、プライマリコンストラクタがパラメータを格納した後に、
プライマリの中でだけ実行されます。`: this(...)` や `extends B(...)` の引数の中で `this` や
フィールドは読めません（E0090）。委譲の循環は拒否され（E0088）、record と enum は
別のコンストラクタを宣言できません（E0089）。record は、パラメータも `return` もない
`def this { ... }` を 1 つ宣言できます。これは正準コンストラクタの中で、成分が格納される前に
実行されます。

### インターフェース

```onion
interface Greeter {
  def name(): String                                  // 抽象
  def greet(): String { return "Hello, " + this.name() }  // デフォルトメソッド
  def shout(): String = "HEY " + this.name()          // 式本体
  static def polite(name: String): String = "Dear " + name  // Greeter::polite("Ann")
}
```

本体を持つメソッドは JVM デフォルトメソッドにコンパイルされます。`sealed interface` は
実装をコンパイル単位内に制限し、`match` での網羅性チェックを有効にします。
Java と同じく、クラスファイルにサブタイプの一覧が入ります。そのため、別のモジュールの
`match` も検査されます。別のモジュールのクラスやラムダは、そのインターフェースを
実装できません（E0018）。

### アノテーション型

```onion
annotation Route(path: String, method: String = "GET") on METHOD, TYPE retention RUNTIME
```

Java のコードやリフレクションから使うアノテーション型を宣言します。

- 要素の型は、プリミティブ、`String`、`Class`、enum、別のアノテーション、またはそれらの
  一次元配列です。
- 既定値は定数です。配列なら定数のリストです。使える定数は
  [アノテーションを付けるとき](#using-annotations)と同じです。
- `on` には `java.lang.annotation.ElementType` の名前を並べます。省略すると、どの宣言にも
  付けられます。
- `retention` は `SOURCE`、`CLASS`、`RUNTIME`（既定）のどれかです。

それ以外は E0120 です。

### アノテーションを付ける {#using-annotations}

`@Name` または `@Name(...)` を、対象の前に書きます。アノテーション型は、Onion で宣言した
ものでも Java のものでも使えます。パッケージ名を付けて書くこともできます
（`@jakarta.persistence.Id`）。

```onion
annotation Route(path: String, method: String = "GET") on METHOD
annotation Param(value: String) on PARAMETER

class Users {
public:
  static val BASE: String = "/users"

  @Route(path = BASE + "/find", method = "POST")
  def find(@Param("id") id: Long): String = "user #{id}"
}
```

クラス、レコード、インタフェース、enum、enum の定数、メソッド、コンストラクタ、フィールド、
引数、トップレベルの関数、別の `annotation` 宣言の前に書けます。修飾子より前に置きます
（`@Route("/") static def index()`）。

| 要素の型 | 値 |
|---|---|
| 数値、`Boolean`、`Char`、`String` | リテラル。または定数を `+`、`-`、`*` でつないだもの |
| 上のどれでも | `static val` か Java の定数。`Users::BASE`、同じクラスの中では `BASE` |
| enum | `RetentionPolicy::RUNTIME`、または `RUNTIME` だけ |
| `Class` | `User::class` |
| 別のアノテーション | `@Column(name = "id")` |
| 配列 | リスト `["a", "b"]`。値を1つだけ書くと、要素が1つのリストになります |

- 名前のない値は `value` に渡ります。名前付きの値と並べて書けます：`@Get("/", codes = 200)`。
- 既定値のない要素には、必ず値を書きます。
- クラスの `val` 引数とレコードの要素では、引数、フィールド、アクセサ、`RECORD_COMPONENT` のうち、
  `on` が許すすべての場所に付きます。
- `@Repeatable` のアノテーションは、2回以上書けます。
- この決まりに反するアノテーションは E0134 です。ただし、メソッドに付けた引数なしの `@Name` は
  警告 W0043 になり、効果がありません。

### 入れ子の型

クラス、レコード、enum の本体では、どのアクセスセクションにも `class`、`record`、
`interface`、`enum` を宣言できます。インターフェースとトレイトの本体でも宣言できます。その型は
public です。

```onion
class Parser {
public:
  record Result(n: Int)
  static def run(): Result = new Result(1)
}
val r: Parser.Result = Parser::run()
```

入れ子の型は static です。ホストのインスタンスを持たず、ホストの型パラメータも
見えません。ホストの中（とその中の入れ子の型の中）では単純名が最初に解決されます。
外では `Host.Name` と書きます。JVM 上はメンバークラス `Host$Name` になります。
`private:` セクション、または最初のセクションより前に書いた入れ子の型は、それを囲む
最も外側の型の中でだけ名前を書けます（E0015）。入れ子の `case` enum のケースは、
その enum と同じホストの中に置かれます。

### Records

```onion
record Point(x: Int, y: Int)
record Pair[A, B](first: A, second: B) conforms SomeInterface
```

コンポーネントは private final フィールドになり、public アクセサ *メソッド* が
生成されます（`p.x()`）。`equals`/`hashCode`/`toString`/`copy` が生成されます。
`copy` は完全なクローン、位置引数と名前付き部分コピーをサポートします
（`p.copy(y = 9)`）。Records は `val (a, b) = p` と `match` パターンで
分解できます。

record は、JVM の上では `java.lang.Record` です。Java のコードや Jackson などの
ライブラリからは、Java の record として扱えます。

record はクラスや enum と同じく `{ ... }` のメソッド本体——インスタンス
メソッド・静的ファクトリ・private ヘルパー・演算子メソッド——を持てます。最初の
アクセスセクションより前のメンバーは、クラスと同じく private です。メソッドは
生成されたコンポーネントアクセサを参照できます：

```onion
record Fraction(num: Int, den: Int) {
public:
  static def of(n: Int, d: Int): Fraction { ... }
  def plus(o: Fraction): Fraction =            // `+` 演算子を実装
    Fraction::of(num() * o.den() + o.num() * den(), den() * o.den())
}
```

本体にはフィールドも宣言できます。`static val` は record 型の定数です
（`Fraction::ZERO`）。インスタンスフィールドは、コンポーネントが格納された後に
初期化されます。`copy` を含め、生成のたびに初期化されます。フィールドは
コンポーネントではありません。`equals`、`hashCode`、`toString`、`copy`、パターンは
フィールドを無視します。コンポーネントと同じ名前のフィールドは E0009 です。

#### パターン付き records (`from re"..."`)

record は、コンポーネントリストの直後（`conforms` スーパータイプの前）に正規表現リテラルを
付けることで、その形状から型付きパーサーを導出できます。`from` はソフトキーワードで、
直後に正規表現リテラルが続く場合にのみ認識されるため、通常の識別子としても使えます。

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"
```

2つの static メソッドが合成されます。

- `Access::parse(s: String): Access?` — 文字列全体の ANCHORED マッチ。
  各キャプチャグループはコンポーネントの宣言型に変換され、成功時に record を
  返します。マッチしない場合 **または** 変換に失敗した場合（例: `status` が非数値）、
  `null` を返します — スマートキャストや elvis 演算子と合成可能です。
- `Access::parseAll(text: String): List[Access]` — `text` を行に分割し、
  各行をパースして `null` を落とし、マッチしたものを返します。

サポートされるコンポーネント型は、スカラーの `String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、
`Short`、`Byte` と、enum、`java.time` の値、`BigDecimal`、`BigInteger`、`UUID`、`URI`、
そしてこれらすべての `T?` です。
キャプチャグループ数はコンポーネント数と等しく、正規表現は有効である必要があります —
両方ともコンパイル時にチェックされます（グループ/数の不一致は **E0060**、
不正な正規表現は **E0059**）。サポートされていないコンポーネント型は **E0061** です。

#### `shape` — レコードに名前付きの境界を与える

`shape name = re"..."` 句は、`Shape[R]` を返す静的メソッドを合成します。テキストと
レコードの、双方向になりうる第一級の対応です。`shape` はこの位置でのみ認識される
ソフトキーワードなので、通常の識別子としても使えます。

```onion
record Access(time: String, method: String, path: String, status: Int) {
  shape v1 = re"(\S+) (\w+) (\S+) (\d+)"
  shape v2 = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
}

val rows = Access::v1().eachLine(logText)
```

パターンの代わりにフォーマット名を書くと、1行のテキストではなく構造化文書を読めます。

```onion
record Person(name: String, age: Int) {
  shape doc = json
  shape cfg = yaml
}
```

この場合、成分名が文書のキーになります。キーがないことも、値の型が違うことも defect です。文書が
壊れているときは、失敗した行を報告します。未知のフォーマット名は **E0076** です。

`json`、`yaml`、`toml` の shape の成分はスカラーを超えられます。enum、`java.time` の値、`BigDecimal`、
`BigInteger`、`UUID`、`URI`、自身もそのような shape を
宣言したレコードか `case` enum（最初の json shape、なければ最初の yaml か toml の shape で読む）、これらの `List[T]`、`Set[T]`、`Map[String, T]`、そして
これらすべての `T?`（キーが欠けても `null` でもよい）です。成分に既定値があれば、キーが欠けたときに
使います（`config` も同じです）。構造の内側の欠陥はパスを持ち
（`actions[2].owner`）、`jsonSchema()` は `json` の shape が読む文書を JSON Schema として
記述します。`config` と正規表現の shape は、リスト、マップ、入れ子のレコードを読めません（句を名指しする **E0061**）。

1つのレコードが**複数の** shape を持てます。形式は混ぜても構いません。正規表現の shape では、
成分の型、グループ数（**E0060**）、正規表現（**E0059**）を `from` と同じように検査します。

`from` にはない利点は次のとおりです。

- **失敗が、位置を持つ値になります。** `parse` は `Outcome[R]` を返し、どの defect も出どころを
  示します。テキスト全体が一致しなかったときは、defect の `path` が空です。`from` の `parse` は、
  どの失敗でも `null` を返します。
- **壊れたフィールドを一度に報告します。** `"abc,def"` を `Int` 2つとして読むと、defect は2件です。
- **行がなくなりません。** `eachLine` は行ごとに `Outcome` を返します。`Outcome::values` で読めた行を、
  `Outcome::defects` で失敗した行を番号つきで取り出せます。`parseAll` は失敗した行を捨てます。
- **書き戻せるかが分かります。** `\s+` 区切りのように書き戻し方が一つに決まらないパターンでは、
  `canPrint()` が `false` になります。

shape は呼び出しごとに再構築されるので、多くの入力を読むときは `val` に束ねてください。
自分で宣言していない型に対する shape は、同じ構築を `onion.Shapes::regex` で書けます。

#### `derive!` — record serde 導出

record のコンポーネントリストの後に `derive!(Format, ...)` を書くと、コンパイラがシリアライズの
メソッドを作ります。`from re"..."`、`derive!`、`conforms` の順序は自由です。

```onion
record User(name: String, age: Int) derive!(Json)
record Config(host: String, port: Int, debug: Boolean) derive!(Json, Yaml)
record Point(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json, Yaml)
  conforms Printable
```

サポートされるマーカーは **`Json`** と **`Yaml`** です。認識できないマーカーは **E0063** です。
各マーカーについて、コンパイラは record に2つの static メソッドを合成します。

| マーカー | 合成されるメソッド | 合成されるメソッド |
|--------|-------------------|-------------------|
| `Json` | `R::fromJson(s: String): R?` | `R::toJson(v: R): String` |
| `Yaml` | `R::fromYaml(s: String): R?` | `R::toYaml(v: R): String` |

合成されるメソッドは static です。値に対する呼び出し `v.toJson()` は `R::toJson(v)` を実行します。`toYaml` と `toMap` も同じです。
同じ名前のメソッド、コンポーネント、拡張メソッドがあれば、そちらが優先されます。
`record P(toJson: Int, n: Int) derive!(Json)` では、`p.toJson()` はコンポーネントのアクセサ、
`P::toJson(p)` はシリアライザです。

`Json` は `R::fromJsonList(s: String): List[R]` も、`Yaml` は `R::fromYamlList(s: String): List[R]` も
作ります。どちらもトップレベルのリストを読みます。合わない要素は読み飛ばします。テキストが壊れているとき、
またはトップレベルがリストでないときは、空のリストを返します。

- `fromJson` と `fromYaml` は、テキストを読めないときや値を変換できないときに `null` を返します。
  例外は投げません。
- NaN または無限大の成分があると、`toYaml` は `IllegalArgumentException` を投げます。YAML では
  読み戻せないためです。`toJson` はその成分を `null` と書き、それを `fromJson` で読むと `null` が返ります。
- 有限の値なら、往復しても同じ値になります: `fromJson(toJson(v)) == v`。

サポートされるコンポーネント型は、スカラーの `String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、
`Short`、`Byte` と、enum、`java.time` の値、`BigDecimal`、`BigInteger`、`UUID`、`URI`、
そしてこれらすべての `T?` です。日付と enum は文字列、
`BigDecimal` は全桁を保った数値として書き出します。それ以外の型の成分は **E0062** です。
`derive!` は `from re"..."` と同じ record で共存できます。2つの機能は独立しています。

#### 契約の述語 — コンパイル時仕様チェック

`Boolean` を返して `ensures result` と述べる `static def` は、**契約の述語**です。
コンパイラは、型検査の後のビルド時に実行します（`--contracts check`、既定）。
失敗した述語は実行時エラーではなく**コンパイルエラー**です。トップレベルでは、同じ述語を
普通の `def` で書きます。

```onion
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

**引数なし** — 具体的な主張。コンパイラは評価して `true` を要求します。`false` か例外なら、
**E0113** でコンパイルに失敗します。

**引数あり** — 性質。コンパイラは各引数のサンプル値（境界値、負数、ランダム）を生成し、述語を
実行します。偽になるサンプルがあれば **E0113** で失敗し、反例と、それを再現する
`--contract-seed` / `--contract-samples` を報告します。引数は `derive!` が扱うスカラー型
（`String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short`、`Byte`）か、その record 自身の
型にできます。サンプルを作れない引数の型も E0113 で、黙って読み飛ばしません。

述語の印は `ensures result` そのものだけです。`ensures result == (x > 0)` のような別の
事後条件を持つ `Boolean` の関数は、関数を説明するもので、実行されません。

複数文の本体では、最後の式が値になります。途中で返すには `return` を使います。式の本体は `= expr` です。

```onion
record R(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json) {
public:
  static def textRoundtrip(r: R): Boolean
    ensures result
    = R::parse(R::format(r)) == r
  static def jsonRoundtrip(r: R): Boolean
    ensures result
    = R::fromJson(R::toJson(r)) == r
}
```

この性質は、コンパイルのたびに検査されます。パターンを変えて往復が壊れると、ビルドが失敗します。

### Enums

```onion
enum Color { RED, GREEN, BLUE }

enum Planet(mass: Double) {
  MERCURY(3.3e23),
  EARTH(5.97e24)
public:
  def heavierThan(other: Planet): Boolean = this.mass() > other.mass()
}
```

Enums は JVM enum にコンパイルされます: `name()`、`ordinal()`、`values()`、
`valueOf(String)` が動作します。record スタイルのパラメータは final フィールドになり、
アクセサが生成されます。定数リストの後にはメソッドとフィールドを宣言できます。最初の
アクセスセクションより前のメンバーは private です。`static val` は定数の後に初期化されます。
enum 自身の型の `static val`（`static val first: Color = Color::RED`）は定数ではなく、
`values()` と `match` の対象になりません。パラメータにはデフォルトを書けます（`enum Level(code: Int, tag: String = "")`）。
引数を省いた定数（`LOW(1)`）にはデフォルトが入ります。record と同じです。
引数は `new R(...)` と同じく名前でも渡せます（`HIGH(9, tag = "!")`）。enum に対する `match` は、`case _` がない場合に網羅性をチェックします。

#### 代数的データ型（`case` case）

case が `case` キーワードを使うと、各 case は自分自身のフィールドを宣言でき、`enum` は
同種の `java.lang.Enum` ではなく積の和（Scala 3 風の ADT）になります：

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
```

`case` 形式の enum は、case ごとに `record` を持つ `sealed interface` に desugar され
（enum 本体のメソッドは interface のデフォルトメソッドになります）、網羅性（`E0042`）と
`match` パターンマッチが効きます。product case はアクセサ付きの型付きフィールドを持ち、
singleton case（`case Origin`）は `new Origin()` で使う 0 フィールド record です。`Shape.Circle` は
`Circle` と同じ record を指します。モジュールに `Circle` という別の型があるときは、`Shape.Circle` だけが
この record を指し、JVM 上の名前は `Shape$Circle` です。どちらの場合も、`Shape` を調べる `match` では
`case Circle(r) =>` や `case Origin =>` と書けます。この形式の
enum は sealed 階層であり `java.lang.Enum` ではないので、`values()`/`valueOf()`/`ordinal()`
はありません。enum レベルの共有パラメータと `case` case の混在はコンパイルエラーです（E0098）。
本体にフィールドや `def this` を書いた場合もエラーです（E0121）。

この形式の enum は、最初のケースの前に JSON の shape を宣言できます。キー `type` にケースの名前が
入り、その隣にケースのフィールドが並びます。

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Closed
}

Event::doc().print(new Renamed("Plan"))      // {"type":"Renamed","title":"Plan"}
Event::doc().parse("{\"type\":\"Closed\"}")    // Ok(value=Closed())
```

- 各ケースは `json` の shape を持つ record と同じ規則に従い、その shape も持ちます。
- record の `json` の shape は、この enum、そのリスト、`Event?` を含められます。
- 本体の外から enum に加わる record（`conforms Event`）は shape に入りません。`printable` は
  `false` になり、`print` は例外を投げます。
- ほかの形式、ジェネリックな enum、ケースのない enum、`type` という名前のフィールドは **E0122** です。

### 拡張

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}
```

ブロックのメソッドの中では、ローカル変数、関数、値、クラスのどれにも当たらない名前は、レシーバーのメンバーです。
`toUpperCase()` は `this.toUpperCase()`、`length` は `this.length` と同じです。

ブロックは、キーワードの直後で型パラメータを宣言できます。型パラメータは、レシーバーの型と
すべてのメソッドで使えます。呼び出しでは、レシーバーから推論されます。

```onion
extension[T extends Comparable[T]] List[T] {
  def biggest(): T { ... }
}
extension[T extends Object] List[T?] {     // null があり得る要素のリスト
  def gaps(): Int = this.count { x -> x == null }
}
```

レシーバーは、型パラメータそのものでもかまいません。`extension[T] T` は、上限が受け取るすべての値に
使えます。`?` を付けたレシーバーと、上限のない型パラメータは、null も受け取ります。そのため、`m` を
宣言しているのがこうした拡張だけなら、null があり得る `x` でも、確認なしで `x.m()` と書けます。

一緒にコンパイルするファイルは、互いの拡張を使えます。コンパイル済みライブラリの拡張は、そのモジュールを
ワイルドカードで import したファイルと、同じモジュールのファイルで使えます。

```onion
import { geo.text.* }        // モジュール geo.text のすべての拡張
println("a".shout())
```

- `import { geo.text.Point }` は、そのクラスだけを取り込みます。
- モジュールのないファイルは、モジュールのないクラスファイルの拡張を使えます。そのため、プロジェクトの
  テストは `src/` の拡張を使えます。
- レシーバーとパラメータが同じなら、自分の拡張がライブラリの拡張に置き換わります。
- 二つのライブラリに同じ拡張があると、呼び出しは曖昧になります（E0006）。

### 構文定義

ファイルのトップレベルに `syntax(名前)` と書くと、マクロを定義できます。パターンは各部品に構文の型を
与えます。使い方は、展開する前にその型と照合されます。規則は[マクロ](../guide/macros.md)にあります。

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = { ... }
```

- ほかのファイルは `import { ... }` の後ろに `import syntax { timing.seconds }` か
  `import syntax { timing.* }` と書いて使います。定義したファイルの中や、import なしで使うと E0124 です。
- `import syntax` は、一緒にコンパイルするファイル、import するファイルの隣、クラスパスの順にモジュールを探します。
- 雛形が `x match { case k: Literal[Int] if k.value < 0 => ...; case _ => ... }` のとき、分岐はコンパイル時に決まります。
  `x.text` は引数の元の文字列です。
- パターンに合わない使い方は E0123 です。定義が独自のメッセージを持つときは E0127 です。
- 成り立たない定義は E0126 です。import の誤りや、どちらか決まらない import は E0125 です。

### 型エイリアス

```onion
type Names = List[String]
type Table[K, V] = Map[K, List[V]]
```

エイリアスは、コンパイルした後も使えます。`import { geo.* }` はモジュール `geo` のエイリアスをすべて取り込みます。
`import { geo.Names }` や `import { geo.Names as N }` は一つだけ取り込みます。

### ライブラリのトップレベルの関数と値

`import { geo.* }` は、モジュール `geo` のトップレベルの関数と値も取り込みます。同じモジュールのファイルには
import は要りません。`internal def` は、そのモジュールの中でだけ使えます。

名前だけの呼び出しに当てはまる関数がいくつもあるときは、次の順で、引数を受け取れる最初のものが選ばれます。

1. そのファイル自身の関数
2. そのファイルに書いた静的 import の関数（`import { onion.Csv::parse }`）
3. 一緒にコンパイルしたファイルの関数
4. ライブラリの関数
5. どのファイルにも取り込まれている関数：`Math`、`Strings`、`Regex`、`Csv` の関数と `println`

### 委譲

```onion
class MyClass conforms Interface {
  forward val member: Interface
  ...
}
```

`forward` は、インターフェースのメソッドをメンバーに自動的に委譲します。

## 文と式

制御フロー構造は式です。ブロックは最後の式を評価し、`if`/`match`/`try` は値を生成し、
ループは `void` を評価し、`return`/`throw`/`break`/`continue` はボトム型です。
戻り値の型を `Nothing` と書いたメソッドの呼び出しも同じです。その本体は末尾に到達できず（E0067）、
オーバーライドできるのは同じ型のメソッドだけです。ほかの場所にはこの型を書けません。

### 条件分岐

```onion
if cond { ... } else if cond2 { ... } else { ... }
val label = if ok { "yes" } else { "no" }
```

括弧付き条件内の代入が許可されます:
`while (line = reader.readLine()) != null { ... }`。

### ループ

```onion
while cond { ... }
do { ... } while cond                  // 本体優先
for var i = 0; i < n; i += 1 { ... }
foreach x in collection { ... }        // 型はコレクションから推論
foreach x: Type in collection { ... }
foreach i: Int in 0..<n { ... }
foreach (k, v) in map { ... }
break / continue
```

### match（パターンマッチング）

```onion
expr match {
case 1 | 2 => ...                    // 値ケース（任意の式）
case Color::RED => ...               // enum 定数（網羅性チェック）
case s: String => ...                // 型パターン、s を狭めて束縛
case Circle(r) if r > 9 => ...       // record 分解 + ガード
case Rect(w, _) => ...               // _ はコンポーネントを無視
case [first, rest...] => ...         // リストや配列を要素に分ける
case re"(\w+)@(\w+)" (u, h) => ...   // 正規表現パターン: キャプチャグループを束縛
case other => ...                    // 小文字で始まる名前は値を束縛
case _ => ...                        // それ以外
}
```

- `match` は値の後ろに書きます: `value match { ... }`。どの演算子よりも弱く結合するので、
  `a + b match { ... }` は `a + b` に対するマッチです。
- `|` は選択肢を区切ります。選択肢はすべて同じ名前を束縛するか、何も束縛しません（E0100）：`case Add(l, r) | Sub(l, r) =>`。
  名前の型は、それぞれの値に共通の型です。ガードは 1 つで、すべての選択肢に
  かかります。`|` を使う値そのものは括弧で囲みます: `case (A | B) =>`。
- `name @ pattern` は、パターンに合った値を束縛します。パターンを書ける場所ならどこでも使えます: `case v @ TVar(id) =>`。
  名前の型は、パターンが調べる型です。選択肢はかっこで囲みます: `op @ ("+" | "-")`。`@TVar` はアノテーションなので、`@` の後に空白を置きます。
- `|` は、レコードやリストのパターンの1つの場所でも使えます: `case Bin("+" | "-", l, r) =>`。
- 小文字で始まる名前は値を束縛します。大文字で始まる名前と、バッククォートで囲んだ名前
  （`` case `limit` => ``）は、値と比較します。enum に対するマッチでは、定数の名前は常にその定数です。
- レコードパターンやリストパターンの中では、大文字で始まる名前は、その名前の定数、値、フィールドのないケースが
  あれば比較になります（`case Paint(RED, n) =>`）。どこにもない名前は束縛になります。
- `case Cell.Blank =>` は、フィールドのないケースを型の名前から書いたものです。その書き方で値を読める場合は、値と比較します。
- リストパターンは `List` か配列を要素に分けます（`[]`、`[a, b]`、`[first, rest...]`、`[_..., last]`）。`...` が
  なければ、要素の数が一致する必要があります。`...` の前には名前か `_` を書きます。1つのパターンに1回だけ使え、
  新しい `List` になります。網羅性は、長さも数えて調べます。
- 正規表現パターンは、要素やレコードの成分の位置にも書けます（`case ["get", re"id=(\d+)" (id)] =>`）。グループの名前もその場で付けます。
- 1つのパターンの中で、同じ名前は1回だけ使えます。`P(a, a)` は E0007 です。
- ケースの本体は次の `case` まで続きます。次のケースへ落ちることはありません。
- `match` がキーワードになるのはこの位置だけです。`match` という名前のメソッドや変数も使えます。

`sealed` インターフェースと enum に対するマッチングは、`case _` がない場合に
網羅性をチェックします（E0042）。網羅的なマッチは式として使えます。

正規表現パターンは、`String`（`String?` も可。null はどれにも合いません）の対象に対して **アンカー付き** の正規表現リテラルで
マッチし（対象全体がマッチする必要がある）、キャプチャグループを `String` のローカルに
束縛します。ガードは束縛されたグループを使えます。パターンはリテラルなので、
コンパイル時に検証されます。不正な正規表現は E0059、キャプチャグループ/束縛数の
不一致は E0060 です。

### 例外

```onion
try { ... }
catch e: IllegalArgumentException | IllegalStateException { ... }  // 複数キャッチ
catch e: Exception { ... }
finally { ... }

try (val r = open(); val w = openOther()) { ... }   // try-with-resources
throw new IllegalStateException("message")
```

リソースは宣言の逆順で自動的にクローズされます。

### ラムダと関数値

```onion
val f: Int -> Int = x -> x * 2          // 裸パラメータ、式本体
val g = (a: Int, b: Int) -> a + b
list.map { x -> x * 2 }                 // 末尾ラムダ
Future::async { compute() }             // 引数なしなら矢印も不要
val r: Runnable = () -> println("hi")   // SAM 変換
```

### Do 記法

```onion
do[Option] { a <- getA(); b <- getB(); yield a + b }
do[Future] { x <- fetch(); yield x.size() }
do[List]   { x <- [1, 2]; y <- ["a", "b"]; yield x + y }   // 内包表記
```

`x <- e; rest` は `e.bind((x) -> rest)` に脱糖されます。`yield e2` の直前の束縛は
`e.map((x) -> e2)` になります。`bind`/`map` を持つ（インスタンスまたは拡張メソッド）
任意の型が do 記法で使えます: `Option`、`Result`、`Future`、`List`（内包表記）、
およびユーザー型。自作のクラスでは、`bind` の代わりに `flatMap` という名前も使えます。
スクリプトのトップレベルでも動作します。

### スキーム接頭辞リテラル

```onion
val p    = re"\d+-\d+"                        // コンパイル済み Pattern（RAW: \\ エスケープなし）
val text = file"notes.txt".text()             // FileResource: text/lines/csv/csvRows/json/yaml/toml/xml/write/append
val rows = file"data.csv".csvRows()           // Map（ヘッダ -> 値）の List、RFC 4180
val body = http"https://api.example.com".get() // HttpResource: get/getJson/post/postJson/put/delete
```

`prefix"raw"` は、`prefix("raw")` という呼び出しの意味です。**どの識別子でも**接頭辞になります。
`re`、`file`、`http`、`duration` は、デフォルトで import される `onion.Resources` の関数です。関数を定義すれば、
自分の接頭辞を作れます。`sql"SELECT ..."` は `sql("SELECT ...")` を呼びます。リテラルでない値には、
関数を呼びます: `file(path)`。

- 本体は raw です。バックスラッシュはそのままの文字です。`\"` は引用符で、バックスラッシュも残ります。
- `prefix"""raw"""` は、複数行にわたって書け、引用符も含められます: `sql"""SELECT "id" FROM t"""`。補間はされません。
- 接頭辞と引用符の間に空白は置けません。
- キーワードは接頭辞になりません。`return"x"` は `return "x"` の意味です。
- 未定義の接頭辞は、通常の「メソッドが見つかりません」エラーです。

#### shape でリソースを読む

`file"…"` には決まったゲッタがあります: `text`、`lines`、`json`、`yaml`、`toml`、`xml`、`csv`、`csvRows`。
`http"…"` には `get`、`getJson`、`post`、`postJson`、`put`、`delete` があります。リソースを自分の型として
読むには、`read` に shape を渡します。

```onion
record Pt(x: Int, y: Int) {
  shape doc = json
  shape line = re"(-?\d+),(-?\d+)"
}

val one  = file"point.json".read(Pt::doc())        // Outcome[Pt]
val many = file"points.txt".eachLine(Pt::line())   // List[Outcome[Pt]]
val api  = http"https://example.com/p".read(Pt::doc())
```

どの defect も、ファイル名か URL を示します。読めないファイルや失敗したリクエストも、例外ではなく
defect になります。

### パイプライン演算子

```onion
5 |> double               // double(5)
5 |> add(3)               // add(5, 3) — 第1引数注入
xs.map { x -> x * 2 }
  |> println              // |> の前の改行でパイプラインを継続
"7" |> { s -> s + "!" }   // その場のラムダ。`s` は値の型になる
```

`e |> f(args...)` は `e` を第1引数として注入します。右辺は裸の関数名、
修飾なし呼び出し、メソッド/static 呼び出し、またはラムダにできます。
ラムダは `e` を引数にして呼ばれます。`m[key] |>` の後では、引数は `T?` です。
優先順位は代入と `||` の間です。

### 演算子

優先順位（高い順）:

1. メンバーアクセス / static アクセス / インデックス: `.` `?.` `::` `[]` `?[]`
2. 後置: `++` `--` `!!` / キャスト `as`
3. 単項: `!` `-` `+` `~`
4. 乗算: `*` `/` `%`
5. 加算: `+` `-`
6. シフト: `<<` `>>` `>>>`（コレクションでの `<<` は追加。ラムダは波かっこで続けて書けます: `handlers << { e -> log(e) }`）
7. 範囲: `..` `..<`
8. 関係: `<` `>` `<=` `>=` `is` `in` `!in`
9. 等価: `==` `!=`（値）、`===` `!==`（参照）
10. ビット AND: `&`
11. ビット XOR: `^`
12. ビット OR: `|`
13. 論理 AND: `&&`
14. 論理 OR / Elvis: `||` `?:`（同じ優先順位、左から右へ）
15. 代入: `=` および複合代入 `+=` `-=` `*=` `/=` `%=` `&=` `|=` `^=` `<<=` `>>=` `>>>=`

各行はその下の行より強く結合します。`6 | 1 & 2` は `(6 | 1) & 2` ではなく
`6 | (1 & 2)`、`a || b && c` は `(a || b) && c` ではなく `a || (b && c)` です。

オブジェクトの `==` は値の等価性（`equals`）で、`null` と等しいのは `null` だけです。`===` は参照を比較します。2つの数値は、型が違っても値で比べます。null になり得る数値でも同じで、`1L` を持つ `Long?` は `1` と等しくなります。
null でない `Comparable`（String、BigDecimal、LocalDate、`Comparable` に適合するクラス）に対する
`<` `<=` `>` `>=` は `a.compareTo(b) < 0` などを意味します。
`BigDecimal` や `BigInteger` と並ぶ `Int` と `Long` は、`<` `<=` `>` `>=` `+` `-` `*` `/` `%` の左右どちらでも、相手の型の値として扱います。
`x in xs` は `xs.contains(x)`、`x !in xs` は `!xs.contains(x)` と同じです。Mapの `contains` はキーを調べます。
オペランドのいずれかが `String` の場合、`+` は文字列連結を行います。

## インポートとモジュール

<!-- onion-example: fragment reason="Only the head of a file" -->
```onion
module my.pkg

import {
  java.util.*
  java.lang.Long as JLong;
}
```

`onion.*`、`java.lang.*`、`java.io.*`、`java.util.*` はデフォルトでインポートされます。
存在しないクラスの単一クラスインポートはコンパイルエラーです。

複数のインポートに同じ単純名があるときは、次の順で最初に見つかったものを指します。

1. 単一クラスインポートのクラス（`import { geo.Server }`）
2. ファイル自身のモジュール、またはワイルドカードで取り込んだモジュール（`import { geo.* }`）にある、Onion で書かれたクラス
3. デフォルトインポート（`onion.*` が最初）
4. その他のワイルドカードインポート

そのため、`import { geo.* }` の後の `Server` は `geo.Server` です。Java のパッケージは、デフォルトインポートを
隠しません。`import { java.nio.file.* }` の後も `Files` は `onion.Files` です。もう一方を使うときは
`java.nio.file.Files as JFiles` とインポートします。
もう一方だけにあるメソッドを呼ぶと、エラーがそのことを示します。

## エントリーポイント

`onion`/`runScript` のエントリーポイントは、順に: `main` メソッドを持つ明示的なクラス、
トップクラスの `main` メソッド、それ以外の場合は最初のトップレベル文です。
トップレベルの文、`def` 関数、`val`/`var` 宣言は暗黙のスクリプトを形成します。
`args: String[]` が利用可能です。

### Auto-CLI

パラメータが CLI 変換可能な型（`String`、`Int`、`Long`、`Double`、`Float`、
`Boolean`、`Short`、`Byte`、または同じモジュールの enum）であるトップレベル `main` は、コマンドラインから
パースされた引数で自動的に呼び出されます。

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void { ... }
// $ onion greet.on world --count 5 --loud
```

- 既定値のないパラメータは位置引数です。既定値のあるものは `--name` フラグになり、`Boolean` なら
  スイッチになります。
- camelCase の名前は kebab-case でも指定できます。`makeSample` は `--make-sample` と `--makeSample` の
  どちらでも受け付けます。`parseURL` と `parseUrl` のように、同じフラグになる2つのパラメータは
  **E0093** です。
- 値は宣言した型に変換されます。フラグがないときは既定値を計算します。エラーのときは使用法を1行で
  表示します。
- `main` が `Int` を返すと、それが終了コードになります。`onion run` とパッケージした jar は、0 以外の
  どの値でも `1` で終了します。
- `onion` のコマンドラインで、スクリプトファイルより後ろはすべてスクリプトに渡されます。

配列を受け取る形が、さらに2つあります。

```onion
def main(args: String[]): void { ... }              // 生の argv（未パース）
def main(cmd: String, files: String[]): void { ... } // スカラーの接頭列 + rest コレクタ
```

- 唯一のパラメータが `String[]` なら、コマンドラインをそのまま受け取ります。
- 末尾の `String[]` は、必須の引数より後ろの引数をすべて集めます。
- どちらも `List[String]` と書けます。その場合はリストで受け取ります。
- ほかの位置にある `String[]` と、既定値の付いた `String[]` は **E0095** です。

変換できる型の `List[T]` は、`main` でも `tool` でも、フラグと並べられます。

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void { ... }
// $ onion index.on a.md b.md --tags x --tags y
```

- 既定値がなければ、残りの位置引数をすべて受け取ります。1つもなくてもかまいません。既定値のない
  最後のパラメータでなければなりません。そうでなければ **E0095**（`main`）か **E0081**（`tool`）です。
- 既定値があれば、繰り返し指定できるフラグになります。指定した値は、既定値と置き換わります。

## クラスファイル

### パラメータ名とデフォルト値

コンパイル済みのクラスは、パラメータの名前とデフォルト値を保ちます。呼び出し側は、引数を
名前で渡すことも、デフォルト値のある引数を省くこともできます。

```onion
// geo.on。先にコンパイルします
record Endpoint(host: String, port: Int = 8080)
```

```onion
// use.on。geo.on のクラスファイルを使って実行します
println(new Endpoint("a"))                  // Endpoint(host=a, port=8080)
println(new Endpoint("a").copy(port = 9))   // Endpoint(host=a, port=9)
```

デフォルト値はライブラリ側が計算します。ライブラリがデフォルト値を変えると、使う側を
再コンパイルしなくても新しい値になります。

### OnionSignature 属性

コンパイル済みのクラスは nullable 型を保ちます。戻り値型・パラメータ・フィールド・
型引数の `T?` は、別のコンパイルがクラスファイルを読んでも `T?` のままです。

```onion
// Lib.on。先に `onionc -d out Lib.on` でコンパイルします
class Lib {
public:
  static def maybe(s: String): String? = if s == "" { null } else { s }
}
```

```onion
// use.on。`-classpath out` を付けて実行します
println(Lib::maybe("a").length())   // E0070。1 回のコンパイルと同じです
```

JVM のディスクリプタと `Signature` 属性は `T?` を表せません。
そこでコンパイラは `OnionSignature` という名前のクラスファイル属性を書きます。

- **場所:** メソッド、コンストラクタ、フィールドに付きます。
- **条件:** メンバーの型に `?` が現れるときだけ書きます。それ以外のメンバーには付きません。
- **内容:** シグネチャ文字列を UTF-8 で書きます。属性全体がこの文字列です。
  定数プールのインデックスは含みません。

文字列は、バージョン、コロン、メンバーの型の順です。

```
OnionSignature ::= Version ':' ( MethodType | Type )
Version        ::= digit+
MethodType     ::= '(' Type* ')' Type
Type           ::= '?' NonNull | NonNull
NonNull        ::= Primitive | 'V' | 'N' | ClassType | TypeVariable | ArrayType
Primitive      ::= 'Z' | 'B' | 'S' | 'C' | 'I' | 'J' | 'F' | 'D'
ClassType      ::= 'L' BinaryName ( '<' TypeArgument+ '>' )? ';'
TypeVariable   ::= '!'? 'T' Name ';'
ArrayType      ::= '[' Type
TypeArgument   ::= '*' | '+' Type | '-' Type | Type
```

| 表記 | 意味 |
|------|------|
| 型の前の `?` | nullable（`T?`） |
| `Z B S C I J F D` | `Boolean Byte Short Char Int Long Float Double` |
| `V`、`N` | `void`、`Nothing` |
| `Lpkg/Outer$Inner;` | クラス。JVM の内部名で書きます |
| クラス名の後の `<...>` | 型引数 |
| `TName;` | 型変数。前に `!` があれば non-null に狭めた型です |
| `[` | 配列の 1 次元 |
| `*`、`+T`、`-T` | ワイルドカード `?`、`? extends T`、`? super T` |

`?`・`!`・`N` を除けば、JVM のシグネチャと同じ文法です。`?I` は `Int?` です。

| 宣言 | 属性の文字列 |
|------|--------------|
| `def maybe(s: String): String?` | `1:(Ljava/lang/String;)?Ljava/lang/String;` |
| `def f(xs: List[String?], n: Int): Map[String, T?]?` | `1:(Ljava/util/List<?Ljava/lang/String;>;I)?Ljava/util/Map<Ljava/lang/String;?TT;>;` |
| `var note: String?` | `1:?Ljava/lang/String;` |

バージョンは `1` です。古いリーダーが読めない変更をするときは、番号を変えます。

**フォールバック規則。** 次のすべてを満たすときだけ、属性がメンバーの型になります。

1. 文字列を構文解析でき、バージョンが既知である。
2. 文字列中のクラスと型変数がすべて解決できる。
3. 型を消去した結果が、メンバーのディスクリプタと一致する。

満たさないときは、ディスクリプタと `Signature` からメンバーを読みます。
これは Java のクラスを読むときと同じです。不正な属性でコンパイルが失敗することはありません。

古い Onion コンパイラが書いたクラスファイルには、この属性がありません。
その nullable パラメータは、当時のコンパイラが書いたパラメータ注釈
`onion.internal.Nullable` から今も読み取ります。

## 警告

`--warn off|on|error` でレベルを設定します。`--Wno codes` で特定の警告を抑制します。
注目: W0006 未使用パラメータ、W0012 null リテラルが非 nullable 型に流れる。

## 現在の制限

1. ジェネリクスは消去されます。実行時に型引数の情報はありません。型引数は不変で、変性の代わりに
   ワイルドカードを使います。`Option`、`Result`、`Outcome`、`Future`、`Pair` と関数型は、
   取り出す値の派生関係に従います
2. 末尾呼び出し最適化は直接自己再帰と相互自己再帰をカバー。一般的な CPS は対象外
3. 一部の診断メッセージは理想的にはパイプラインのより早い段階で報告されるべき

コンパイラは、変異ファザー・クラッシュ再現コーパス・コード生成正当性テストによって
「クラッシュしない／誤コンパイルしない」基準を維持しています。もしクラッシュや誤
コンパイルに遭遇したら、最小の再現例を報告してください。

## 文法リファレンス

文法の概略は `docs/grammar.txt` にあります。パーサーは
`src/main/onion-late/onion/compiler/parser/` です。

## 次のステップ

- [標準ライブラリ](stdlib.md) - 組み込み関数とクラス
- [コンパイラアーキテクチャ](compiler-architecture.md) - コンパイラの仕組み
- [例](../examples/index.md) - コード例
