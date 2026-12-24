# Onion コンパイラ エラーコード

Onion は、安定したコードを持つコンパイルエラーを報告します。このページでは最も一般的なコードを説明し、修正方法を提案します。

## 内部エラー

### `I0000` — 内部コンパイラエラー

コンパイラフェーズから予期しない例外が発生しました。これはコンパイラのバグであり、プログラムのバグではありません。ソースを最小限の再現例に減らして、イシューを報告してください。

## 型エラー

### `E0000` — 互換性のない型

ある型の値が、別の型が期待される場所で使われました。

```onion
val x: Int = "hello"   // E0000: Int が期待される場所で String
```

よくある修正方法:
- 期待される型を確認し、値を明示的に変換します（例: `Int::parseInt(s)`）。
- nullable から non-null への不一致の場合、コンパイラは `!!`、`?:`、または null チェックを提案するヒントを追加します。

```onion
val name: String? = lookup()
val sure: String = name     // E0000 + nullable ヒント
val fixed: String = name ?: ""
```

### `E0001` — 互換性のない被演算子の型

演算子がサポートしていない型に適用されました。

```onion
val b = true + 1   // E0001
```

### `E0066` — raw なジェネリック型は使用できない

ジェネリック型が型引数なしで使われました。Onion は raw なジェネリック型を禁止して
います。型引数を明示的に指定してください。

```onion
val xs: List = [1]        // E0066: raw な List
val ok: List[Int] = [1]   // 修正版
```

### `E0067` — return の欠落

値を返すメソッドのブロック本体が、値を返さずに末尾へ到達する可能性があります。
すべてのパスで値を返すか、式本体を使ってください。

```onion
class C {
public:
  static def f(): Int { 5 + 10 }   // E0067: 値が返されない
}
```

修正方法:
- 明示的な `return` を追加: `{ return 5 + 10 }`。
- 式本体を使う: `def f(): Int = 5 + 10`。

### `E0027` — boxing できない型

`void` 型の式（`void` メソッドの呼び出し結果）が、値が必要な場所（文字列連結の
被演算子など）で使われました。`void` には box 化した形が存在しないため、box する
対象がありません。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a" + IO::println("b")   // E0027: IO::println は void を返す
    return 0
  }
}
```

修正方法: `void` を返す呼び出しの結果を値として使わず、単独の文として呼び出して
ください。

### `E0028` — lvalue が必要

代入式の左辺が代入可能な場所（ローカル変数・フィールド・配列要素）ではありません
（メソッド呼び出しの結果やリテラルなど）。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    "a".length() = 3   // E0028: 左辺が代入可能な場所ではない
    return 0
  }
}
```

修正方法: 変数・フィールド・配列要素に代入してください。

### `E0036` — val に代入できない

`val` で宣言された束縛 ― ローカル変数、またはコンストラクタの外から書き込まれた
インスタンスフィールド ― に、初回の代入のあとで再代入（あるいはインクリメント・
デクリメント）が行われました。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: Int = 1
    x = 2   // E0036: x は val であり var ではない
    return x
  }
}
```

修正方法: 値を変更する必要があるなら `var` として宣言してください。インスタンスの
`val` フィールドはコンストラクタ内で一度だけ代入するようにしてください。

### `E0030` — 型はジェネリックではない

型引数を取らない型に対して型引数が渡されました。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String[Int] = null   // E0030: String は型引数を取らない
    return 0
  }
}
```

修正方法: 型引数を外してください（`String[Int]` ではなく `String`）。

### `E0031` — 型引数の個数が一致しない

ジェネリック型に渡された型引数の個数が誤っています。

```onion
class Box[T] { public: def this {} }
class Test {
public:
  static def main(args: String[]): Int {
    val b = new Box[String, String]()   // E0031: Box は1個であり2個ではない
    return 0
  }
}
```

このエラーは、`val b: Box[String, String]? = null` のように nullable な型注釈の
中に個数不一致が書かれた場合にも発生します。

### `E0032` — 型引数は参照型でなければならない

型パラメータに `void` を代入することを防ぐチェックです。型チェッカ内には実際に
報告箇所がありますが、現時点の Onion の正しい構文からは到達できません。文法上、
型引数や型エイリアスの代入先など `type()` が使われる位置は `void_type()` を経由
せず（メソッドの `return_type()` だけが経由します）、そのため `void`/`Unit` を型
引数として書くこと自体ができません。`new Box[void]()`・`Box[void]`・
`type T = void` はいずれも E0032 ではなく構文エラーになります。この状態をあえて
実例で無理に到達させず未到達のままにしている理由は `SemanticErrorCodeCoverageSpec`
を参照してください。

### `E0033` — メソッドはジェネリックではない

型引数を取らないメソッドの呼び出しに型引数が渡されました。

```onion
class Test {
public:
  static def main(args: String[]): Int { return "abc".length[String]() }   // E0033
}
```

修正方法: 呼び出しから型引数を外してください（`"abc".length()`）。

### `E0034` — メソッド型引数の個数が一致しない

ジェネリックメソッド呼び出しに渡された明示的な型引数の個数が誤っています。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val l = java.util.Collections::emptyList[String, String]()   // E0034: 1個であり2個ではない
    return 0
  }
}
```

### `E0035` — erasure 後の JVM シグネチャが衝突している

Onion の型システムでは異なる2つのオーバーロードが、同じ JVM メソッド記述子に
erasure されてしまう場合があります（ジェネリクスは erasure ベースであり、
`List[String]` と `List[Integer]` はバイトコードレベルでは区別できません）。
その結果、クラスファイルは両方を保持できません。

```onion
class C {
public:
  def this {}
  def f(x: java.util.List[String]): Int = 1
  def f(x: java.util.List[Integer]): Int = 2   // E0035: どちらも f(List)I に erasure される
}
```

修正方法: オーバーロードの erasure 後シグネチャを変える（引数の個数を変える、
同じクラスに erasure されない引数型にするなど）か、内部で分岐する1つの
メソッドに統合してください。

## 名前解決エラー

### `E0002` — 変数が見つからない

参照されたローカル変数がスコープ内に存在しません。可能な場合、コンパイラは類似した名前を提案します。

```onion
val userName = "ok"
println(usrName)   // E0002、userName を提案
```

### `E0003` — クラスが見つからない

型名を解決できません。スペルとインポートを確認してください。

```onion
val xs = new ArrayLst[String]()   // E0003、ArrayList を提案
```

`extension` ブロックは、キーワードの直後で型パラメータを宣言します。そこで宣言していない
型引数は、通常の型参照として解決されます:

```onion
extension List[T] {               // E0003: T が宣言されていない
  def second: T = this[1]
}

extension[T] List[T] {            // OK
  def second: T = this[1]
}
```

診断には、2つの書き方を示すヒントが付きます: `extension[T] List[T] { ... }` は
すべての `List` を対象にします。`extension List[Int] { ... }` は1つの具体的な型だけを
対象にします。

### `E0004` — フィールドが見つからない

対象の型にその名前のフィールドが存在しません。スペルとフィールドの可視性を確認してください。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a".noSuchField   // E0004
    return 0
  }
}
```

### `E0005` — メソッドが見つからない

呼び出しに一致するメソッドがありません。同じ名前のメソッドが存在するが引数の型が異なる場合、コンパイラは利用可能なシグネチャを一覧表示します。

トップレベル関数は関数名だけで示されます（`helper(Int, Int)` のように）。ファイルの合成コンテナクラスの名前は出ません。
「did you mean」の候補は、その呼び出しから届くメンバー（ライブラリクラスの private メンバーではなく、その個数の引数を
受け取れるもの）に限られ、引数の型も受け取れる候補が優先されます。
そうした候補に名前の近いものがなければ、引数の個数が合わないメンバーのうち最も名前の近いものに
フォールバックします（`Strings::trimm(s, 1)` には `trim` を提案）。この場合もライブラリクラスの private メンバーは候補になりません。

### `E0006` — メソッド呼び出しが曖昧

2つのオーバーロードが呼び出しに対して同等に適用可能で、どちらがより特定的かを
決められません。しばしば、引数の静的型（`null` や共通のスーパータイプなど）が
複数の無関係なパラメータ型に同時に一致することが原因です。

```onion
class A {}
class B {}
class Test {
public:
  static def foo(x: A): Int = 1
  static def foo(x: B): Int = 2
  static def main(args: String[]): Int {
    foo(null)   // E0006: foo(A) と foo(B) の両方に適用可能
    return 0
  }
}
```

対処: 引数をキャストしてオーバーロードを確定させるか（`foo(null as A)`）、
どちらか一方しか一致しないようにオーバーロードをリネーム・統合してください。

### `E0011` — トップレベルのグローバル変数定義の重複

同じ名前のトップレベル `var`/`val` が2回宣言されています。修飾子付き（`static var x = ...`
を2回）でも、修飾子なし（ベアなトップレベル `var`/`val` はスクリプトの合成クラスの
`public static` フィールドに昇格されるため、修飾子付きの形と同様にグローバルです）でも
該当します。

```onion
static var x: Int = 1
static var x: Int = 2   // E0011: x は既に定義されている
```

### `E0012` — トップレベル関数定義の重複

2つのトップレベル `def` 関数が同じ名前・同じ引数型を持っています。引数型が異なる
オーバーロードは引き続き許可されます。

```onion
def foo(x: Int): Int { return x }
def foo(x: Int): Int { return x + 1 }   // E0012: foo(Int) は既に定義されている

def bar(x: Int): Int { return x }
def bar(x: String): String { return x }   // OK: 引数型が異なる
```

### `E0013` — メソッドにアクセスできない

`private`（またはアクセスが不十分な）メソッド・コンストラクタ・静的メソッドが、
それを参照できないクラスの外部から呼び出されています。

```onion
class C {
private:
  static def s(): Int = 1
}
def main(args: String[]): void { IO::println(C::s()) }   // E0013
```

`internal` を付けたメソッドは、同じモジュールの中でだけ呼べます。アクセス修飾子のない Java の
メソッドは、パッケージと同じ名前のモジュールからだけ呼べます。それ以外の場所からは E0013 です。

### `E0014` — フィールドにアクセスできない

非公開フィールドがその宣言クラスの外部から読み書きされています。

```onion
class Plain {
  var value: String
public:
  def this(v: String) { value = v }
}
val p = new Plain("orig")
p.value = "changed"   // E0014: value は public ではない
```

### `E0015` — クラスにアクセスできない

静的型が別モジュールで宣言された `internal` クラスである値に対して、メンバーが
選択されています。可視性はモジュール単位（クラス名の最後のドットより前の接頭辞）
で決まり、`internal` クラスはそれを宣言したモジュール内からのみアクセスできます。

```onion
module pkg.a
internal class Hidden {
public:
  var n: Int
  def this { n = 1 }
}
```

```onion
module pkg.b
import { pkg.a.Hidden }
class UseIt {
public:
  static def main(args: String[]): Int {
    val h: Hidden = null
    return h.n   // E0015: Hidden は pkg.a に internal
  }
}
```

このようなクラスの名前を書くこと（`new Hidden()`、`val h: Hidden`）も E0015 です。
public でない Java のクラスを別のパッケージから書いた場合も同じです。

`private:` セクションに書いた入れ子の型を、それを囲む最も外側の型の外で書いた場合も、
同じコードを報告します。

```onion
class Outer {
private:
  record Secret(n: Int)
}
val s = new Outer.Secret(1)   // E0015: Secret は Outer に private
```

### `E0016` — 継承関係が循環している

クラスまたはインタフェースのスーパータイプ連鎖（`extends`/`conforms`）が、直接
または中間の型を経由して自分自身に戻ってしまっています。

```onion
class A extends B {
}
class B extends A {   // E0016: A -> B -> A の循環
}
```

対処: 循環を断ち切ります。どちらか一方が他方を継承しないようにしてください。

### `E0018` — 不正な継承

クラスまたはインタフェースが、使用できないスーパータイプを `extends`/`conforms`
しています。スーパータイプが `final` であるか、インタフェースの位置にクラスが
（またはその逆が）指定されています。別の場所でコンパイルされた `sealed` 型を継承した
場合もこのエラーです。ラムダも sealed インターフェースを実装できません。

```onion
class A extends java.lang.String { public: def this {} }   // E0018: String は final
```

対処: `final` でないクラスを継承するか、`conforms` はインタフェースにのみ、
`extends` はクラスにのみ使用してください。

### `E0019` — 不正なメソッド呼び出し

`static` メソッドが、クラス自体ではなくインスタンスレシーバー（`obj.m(...)` や
`obj?.m(...)`）経由で呼び出されました。

```onion
class A {
public:
  def this {}
  static def s(): Int = 1
}
class Test {
public:
  static def main(args: String[]): Int { return new A().s() }   // E0019
}
```

対処: クラス経由で呼び出してください（`A::s()`）。

### `E0071` — インスタンスに対する静的呼び出し

`s::m()` が使われましたが、`s` は型ではなくローカル変数に解決されました —
Java/Kotlin の癖でインスタンスに `::` を使ってしまうケースです。汎用的な
「型が見つからない」エラーではなく、修正方法を直接示します。

```onion
class Test {
public:
  static def main(args: String[]): void {
    val s: String = "hi"
    IO::println(s::length())   // E0071: s は変数であり、型ではない
  }
}
```

対処: インスタンスメソッドの呼び出しには `.` を使ってください（`s.length()`）。
`::` は型の静的メンバー専用です。ローカル変数と同名の実在する型に対しては
正しく解決されます — このエラーは `::` が変数に対して使われた場合にのみ発生します。

### `E0091` — 値として使われたクラス

`E0071` の鏡像です。ローカル変数でもフィールドでもない、実在するクラスに
解決される大文字始まりのベアな名前が、値が期待される位置（典型的には
`.member` の対象）で使われました。汎用的な「ローカル変数が見つからない」
エラーではなく、`::` を直接示します。

```onion
static def main(args: String[]): void {
  IO::println(System.currentTimeMillis())   // E0091: System は変数ではなくクラス
}
```

対処: 静的メンバーには `::` を使ってください（`System::currentTimeMillis()`）。
`.` はインスタンスのメンバー専用です。クラスと同名の実在するローカル変数に
対しては正しく解決されます — このエラーは名前が変数にもフィールドにも
解決されない場合にのみ発生します。

### `E0092` — プリミティブ型はインスタンス化できない

`new` が Onion の大文字始まりのプリミティブ型名（`Int`、`Long`、`Double`、
`Boolean`、`Byte`、`Short`、`Char`、`Float`）に対して使われました —
`new Integer(...)`／`new Double(...)` で boxing する Java/Kotlin の癖です。
これらの名前はクラスではなくプリミティブな `BasicType` に解決されるため、
このチェックがなければ汎用的な `E0000`「type Object is expected, but type
Double is used」として表面化し、修正方法を何も示しませんでした。

```onion
static def main(args: String[]): void {
  val d = new Double(1.5)   // E0092: Double はプリミティブ型でありクラスではない
}
```

対処: プリミティブ値の生成にコンストラクタは不要です — リテラルをそのまま
書いてください（`val d = 1.5`）。boxing された `java.lang.Object` が本当に
必要な場合は、代わりにラッパークラス（`JByte`、`JShort`、`JCharacter`、
`JInteger`、`JLong`、`JFloat`、`JDouble`、`JBoolean`）を構築してください。

### `E0020` — 値を返すことができない

宣言された戻り値の型が `void` ではないメソッド内でベアな `return;` が使われて
いるか、値が必要な位置で `return` が `void` 型の式を返しています。

```onion
class Test {
public:
  static def f(): Int { return }   // E0020: f は Int を返す必要がある
  static def main(args: String[]): Int { return 0 }
}
```

対処: 宣言された型の値を返す（`return 0`）か、メソッドの戻り値の型を `void`
に変更してください。

### `E0021` — コンストラクタが見つからない

引数に一致するコンストラクタがありません。コンパイラは利用可能なコンストラクタを一覧表示します。

### `E0022` — コンストラクタ呼び出しが曖昧

`new` 呼び出しに対して2つのコンストラクタオーバーロードが同等に適合します。
多くの場合、引数の静的型（`null` など）が複数の無関係な仮引数型に同時に
適合することが原因です。

```onion
class C {
public:
  def this(a: String) {}
  def this(b: StringBuilder) {}
}
class Test {
public:
  static def main(args: String[]): Int { val c = new C(null); return 0 }   // E0022
}
```

対処: 引数をキャストしてオーバーロードを確定させる（`new C(null as String)`）か、
候補が1つだけになるようコンストラクタの一方を改名・統合してください。

### `E0023` — インタフェースが要求されている

インタフェース型を要求する位置（`forward` で委譲するフィールドの宣言型、または
`{ ... }` クロージャリテラルの対象型）に、インタフェースではない型（クラスなど）
が指定されました。

```onion
class A {
  forward val x: String   // E0023: String はクラスであり、インタフェースではない
public:
  def this { x = "a" }
}
```

対処: フィールド／対象をインタフェース型で宣言するか、委譲が本当に不要であれば
`forward` を取り除いてください。

### `E0037` — 抽象メソッドが実装されていない

クラスが `conforms` したインタフェース（または `extends` した抽象クラス）が宣言する
抽象メソッドの実装を提供しておらず、かつそのクラス自身も `abstract` として宣言され
ていません。

```onion
interface I { def m(): Int }
class A conforms I {   // E0037: A は m() を実装するか abstract 宣言が必要
public:
  def this {}
}
```

対処: 不足しているメソッドを実装するか、クラスを `abstract` として宣言してください。

### `E0038` — 抽象クラスをインスタンス化できない

`new` 式が `abstract` として宣言されたクラスを対象にしています。そのクラス自身が
抽象メソッドを宣言しているかどうかは問いません。

```onion
abstract class Shape {
public:
  abstract def area(): Int
}
class Test {
public:
  static def main(args: String[]): Int {
    val s: Shape = new Shape();   // E0038: Shape は abstract
    return 0
  }
}
```

対処: 代わりに具象サブクラスをインスタンス化してください。

### `E0039` — final メソッドをオーバーライドできない

`override` を付けたメソッドが、スーパークラスで `final` として宣言されたメソッドを
対象にしています。

```onion
class A {
public:
  def this {}
  final def m(): Int = 1
}
class B extends A {
public:
  def this {}
  override def m(): Int = 2   // E0039: A.m は final
}
```

対処: `override` を取り除くか、オーバーライドが本当に必要であればスーパークラス側の
`final` を外してください。

### `E0068` — オーバーライド対象が見つからない

`override` を付けたメソッドが、実際には何もオーバーライドしていません —
そのスーパータイプ連鎖（基底クラスまたはインタフェース）に同名（同シグネチャ）の
メソッドが存在しません。

```onion
class Base {
public:
  def helper(): Int { return 1; }
}
class Sub extends Base {
public:
  override def notInBase(): Int { return 2; }   // E0068: Base にそのようなメソッドはない
}
```

対処: オーバーライド対象のメソッド名・シグネチャを一致させるか、新規メソッドであれば
`override` を外してください。

### `E0072` — 本体を持つ abstract メソッド

`abstract` として明示的に宣言されたメソッドが本体を持っています。本体はコード生成時に
黙って破棄されてしまうため — `abstract` と本体は矛盾する組み合わせなので、何も言わずに
無視するメソッドとしてコンパイルするのではなく、エラーとして拒否します。

```onion
abstract class B {
public:
  abstract def foo(): Int { return 99 }   // E0072: abstract メソッドは本体を持てない
}
```

対処: 本体を残すなら `abstract` を外して具象メソッドにするか、abstract のままにするなら
本体を削除してください。インタフェースのデフォルトメソッド（`abstract` キーワードのない
本体）はこのエラーの対象外です。

### `E0040` — プリミティブ型に対するメソッド呼び出し

メソッド呼び出しの対象式が `void` 型を持っています。典型的には、何も返さない
呼び出しの結果に対して直接メソッドを連鎖させた場合に発生します。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    IO::println("a").toString()   // E0040: println は void を返す
    return 0
  }
}
```

対処: 2つの呼び出しを別々の文に分けてください。

### `E0041` — 不正なメソッド呼び出しターゲット

メソッド呼び出し（または `[...]` によるインデックスアクセス）の対象式の型が、
呼び出し可能なレシーバーとして使えません。たとえば `null` 除去前の nullable な
クラス型の値（`T?`）や、具体的な上限を持たないワイルドカード型などです。

```onion
class Box {
public:
  def this {}
}
class Test {
public:
  static def main(args: String[]): Int {
    val b: Box? = null;
    val v = b[0];   // E0041: Box? はメソッド呼び出しのターゲットとして不正
    return 0
  }
}
```

対処: まず `null` を除外してください（`if b != null { ... }`、`b ?: default`、
`b?.method()` / `b?[...]` など）。レシーバーが確定した非 null 型を持つようにします。

### `E0061` — `from re"..."` や `shape` 句がサポートしないレコード成分型

`record ... from re"..."` 句は、各正規表現キャプチャグループをレコード成分の型に
変換することで `parse`/`parseAll` を導出します。この方法で生成できるのは
`String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short`、`Byte` の成分だけです。

```onion
record Inner(x: Int)
record R(a: String, b: Inner) from re"(\S+) (\S+)"   // E0061: Inner はサポートされていない成分型
```

`shape name = ...` 句（正規表現、`config`）も同じ方法で成分を読むため、
同じ制限がかかります。メッセージには成分を作れなかった句（`shape line = re"..."`、`from re"..."`）が表示されます。

`from re"..."` と正規表現/`config` の shape は、これらスカラーの `T?` も受け付けます
—— キャプチャグループ（またはキー）が欠けていてもよく、その場合は成分が非 null の代替値
（`String` なら `""`）ではなく `null` になります。`T?` が受け付けられるのは内側の型 `T` 自体が
サポートされるスカラーの場合だけで、サポートされない `Inner` に対する `Inner?` は依然 E0061
です。`derive!(Json, Yaml)` も同じ「欠けていれば null」という意味論で `T?` を受け付けます
—— 詳細は E0062 を参照してください。

`shape name = json`、`yaml`、`toml` の句はそれより多くを読みます。スカラーに加えて、スカラーの `List[S]`、
自身も json か yaml か toml の shape を宣言したレコード `R`、`List[R]`、およびこれらすべての `T?` です。
それ以外は json 句でも E0061 のままです —— `Map`、配列、`List[List[S]]`、`List[S?]`、
json shape を持たないレコード、受け付ける型を指す型エイリアスなど。

```onion
record Inner(x: Int)                                   // json shape を持たない
record R(a: String, b: Inner) { shape doc = json }     // E0061: shape doc = json は Inner を読めない
```

レコードの shape はすべて同じ成分を読むため、json shape が `List[String]` を読めても、
同じレコードが `shape line = re"..."` も宣言していれば、正規表現の句を名指しする E0061 になります。

対処: すべての成分をサポートされているスカラー型にとどめる（json shape なら上の拡張された
範囲にとどめ、入れ子のレコードにはそれ自身の `shape doc = json` を与える）か、通常の
`from re"..."` マッチのあとで該当フィールドを手動でパースしてください。

### `E0062` — `derive!` がサポートしないレコード成分型

`derive!(Json)` と `derive!(Yaml)` はどちらも、各成分をスカラー値にマッピングする
ことで `fromX`/`toX` の対を生成します。両者は同じ `toMap`/`fromMap` コアを共有して
いるため、この制約はどちらでも同一です。サポートされる成分型は `from re"..."` と
同じ、`String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short`、`Byte`、
そしてそれらの `T?` です（#1969）。

```onion
record Inner(z: Int)
record Bad(a: String, b: Inner) derive!(Json)   // E0062: Inner はシリアライズできない
```

nullable な成分は、キーが欠けている場合や JSON/YAML の `null` を `null` として読み、
`null` を書き戻すときも（キーを省略せず）実際の JSON/YAML `null` として書きます。
キーが存在していても型が違う場合は、非 nullable な成分が欠けている場合と同様に
レコード全体が失敗します —— nullable が意味を持つのは「値が無いこと」だけで、
「型が違うこと」には効きません:

```onion
record Person(name: String, nickname: String?) derive!(Json)
Person::fromJson("{\"name\": \"Ko\"}")                 // ok: nickname() は null
Person::fromJson("{\"name\": \"Ko\", \"nickname\": 5}") // null: nickname が数値で存在している
```

対処: すべての成分をサポートされているスカラー型（`T` またはその `T?`）にとどめてください。

### `E0063` — 未知の `derive!` マーカー

`derive!(...)` が、コンパイラが実装していないフォーマット名を指定しています。
サポートされているマーカーは `Json` と `Yaml` で、単独でも
`derive!(Json, Yaml)` のように併用してもかまいません。

```onion
record U(a: String) derive!(Bogus)   // E0063: 未知の derive! マーカー Bogus
```

対処: `derive!(Json)`、`derive!(Yaml)`、`derive!(Json, Yaml)` のいずれかを使うか、
この句を削除してください。

### `E0086` — レコード成分名の重複

同じレコード内の2つの成分が同じ名前を宣言しています。成分名はそれぞれ private
フィールドと public アクセサメソッドを1つずつ生成するため、名前が重複すると
それ自身と衝突します。以前はこれを検査しておらず、生成されたクラスが実際に
ロードされたときに初めて（`ClassFormatError` が内部エラー I0000 として現れる
形で）失敗していました。

```onion
record R(a: Int, a: Int)   // E0086: レコード R の成分 a が重複しています
```

対処: どちらかの成分名を変更してください。



### `E0073` — Map は直接反復できない

`foreach` は配列か `iterator()` を持つ値を走査しますが、`Map` はそのどちらでもありません。

```onion
val m = ["a": 1]
foreach k: String in m { println(k) }   // E0073
```

エントリを回す分割代入形式を使うか、ビューを選んでください。

```onion
foreach (k, v) in m { println(k + "=" + v) }
foreach k: String in m.keySet() { println(k) }
```



### `E0076` — 未知の shape フォーマット

`shape name = <format>` 句が、コンパイラの知らない文書フォーマットを指しています。
推測すると「何も読まない shape」が黙って出来上がるため、サポート対象を列挙した
エラーにしています。

```onion
record Pt(x: Int, y: Int) {
  shape doc = xml      // E0076: サポートしているのは json, yaml, toml, config
}
```

インラインのパターンを書く場合は `shape name = re"..."` としてください。


## Capability エラー

`tool` 宣言は `requires { ... }` 節で境界を引きます。コンパイラは本体全体の効果を
（通常の関数を通じても推移的に）推論し、宣言をそれと突き合わせて検査します。

### `E0077` — tool が未宣言の効果を実行している

本体が `requires` 節でカバーされていない効果を実行しています。診断は不足している
効果、呼び出し先、呼び出し箇所を示します。

```onion
tool sneaky(src: String, dst: String): void
  requires { read(src) }
{
  Files::writeText(dst, Files::readText(src))   // E0077: `write` を実行 (writeText)
}
```

プログラム内の関数がさらに先で効果を実行しているときは、そこまでの呼び出しも示します。
例: `calling app.Report.save -> onion.Files::writeText`。

修正方法: 不足している capability を追加する — `requires { read(src), write(dst) }`。

### `E0078` — 本体が実行できない capability が宣言されている

`requires` 内の capability が未使用です: 本体のどこもそれを実行していません。誠実な
境界は、実際に起きることだけを列挙します。

```onion
tool overclaim(src: String): String
  requires { read(src), net }   // E0078: `net` が未使用
{
  return Files::readText(src)
}
```

修正方法: 未使用の capability を削除する。

### `E0079` — 不正な capability エントリ

`requires` のエントリが有効な capability ではありません: 未知の効果名、常に ambient な
効果へのパラメータ引数、またはこの tool のパラメータ名を指していない引数です。

```onion
tool t(): Int requires { teleport } { return 0 }
  // E0079: `teleport` は効果ではない

tool t2(x: String): Int requires { console(x) } { IO::println(x); return 0 }
  // E0079: `console` はパラメータ引数を取らない

tool t3(src: String): String requires { read(nope) } { return Files::readText(src) }
  // E0079: `nope` はパラメータ名ではない
```

効果の語彙は `read write net exec env clock rand console unknown` で、パラメータ引数
を取るのは `read`, `write`, `net`, `exec` のみです。

## Null 安全エラー

### `E0057` — 型引数が null の可能性がある

裸の型引数 `[T]` は nullable な型で実体化される可能性があるため、null チェックまたは非 null 制限なしには直接デリファレンスできません。

```onion
class Box[T] {
public:
  def size(x: T): Int = x.toString().length()   // E0057
}
```

修正方法:
- `?.` / `?:` / `if x != null` を使う。
- 非 null 制限を宣言: `class Box[T extends Object]`。

### `E0070` — null チェックなしで nullable な値を使用

nullable な型（`T?`）の値が、間に null チェックを挟まないまま、非 null が
前提の箇所で使われました。このコードは以下のような複数の形をまとめて
カバーしており、対処方法はどれも共通です:

- **メンバアクセス** — フィールド（メソッドではない）を nullable な受け手に直接アクセス（`x: String?` に対する `x.length`）。
- **添字アクセス** — nullable な配列・`List`・`Map`（`b: List[Int]?`）に対する `b[i]` / `b[i] = v` / `b[i] += v`。
- **演算子** — 単項（`-n`、`+n`、`~n`、`!b`）、二項（`+ - * / % < > <= >= & | ^`）、シフト（`<< >> >>>`）、後置インクリメント/デクリメント（`n++` / `n--`）、複合代入（`n += 1`、`n <<= 1` など）の各演算子に対する nullable なオペランド。
- **条件式** — `if` / `while` / `do-while` / `for` の条件や `match` のガード（`case x if ...`）に nullable な `Boolean?` を直接使用。
- **`foreach` のコレクション** — `foreach x: T in expr` で `expr` が nullable な型を持つ場合。
- **分解代入** — `val (a, b) = expr` で `expr` が nullable なレコードの場合。
- **配列サイズ** — `new T[n]` で次元 `n` が nullable な型（`n: Int?`）を持つ場合。
- **`try`-with-resources の初期化子** — `try (val r = res) { }` で `res` が nullable な型の場合。
- **`throw` のオペランド** — `throw expr` で `expr` が nullable な型の場合。
- **`match` のスクルーティニー** — `match s { ... }` で `s` が nullable な型の場合（`case _` のような無条件のパターンがない場合に限る。どちらかがあれば `null` は正しく処理される）。
- **範囲の境界値** — `a..b` / `a..<b` で `a` または `b` が nullable な型の場合（この構文は `Range` のコンストラクタ呼び出しに脱糖されるため、nullable な境界値は他の直接参照と同様に拒否される）。
- **代入・宣言** — 非 null 型が期待される箇所に nullable な値を代入した場合: `val`/`var` 宣言の初期化子、`return` の値、単純な再代入、フィールドの初期化子（代入先自体が null を許容する場合 -- nullable 型で宣言されている、または bare/platform な型パラメータである場合 -- は対象外）。
- **`catch` 節の型** — `catch e: E?` のように、宣言された例外の型が nullable な場合。上記の各形式と異なり、ここには null チェックすべき値そのものが存在しない -- catch される値が null になることはないため、対処は catch 節の宣言型から `?` を取り除くこと。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String? = "abc"
    return x.length   // E0070: x は null の可能性がある
  }
}
```

対処: 安全にアクセスするには `?.` / `?[`、デフォルト値を与えるには `?:`、非 null を
断言するには `!!`、または先に null チェック（`if x != null { ... }`）を行って
ください。

**特殊ケース — トップレベルスクリプトの `var`:** トップレベルの `val` やメソッド
ローカルの `var` と異なり、トップレベルスクリプトの `var` はローカル変数ではなく
可変フィールドに昇格されるため、null チェックで絞り込まれません:

```onion
var s: String? = "hi"
if s != null {
  IO::println(s.length)   // E0070。直前のチェックがまさにその対処のはずなのに失敗する
}
```

この診断には、実際の回避策 -- 先にローカル変数へコピーする（`val t = s` として
`t` を使う）-- を示すヒントが付きます。このケースも他と同様に絞り込むべきかは
未解決の設計上の論点です（#2026, #2031）。今回は診断のみの修正であり、
セマンティクスの変更ではありません。

### `E0081` — tool のパラメータがコマンドラインから読めない

CLI は `tool` のパラメータから導出されるので、パラメータはすべてコマンドライン引数から
読める型でなければなりません。

```onion
record P(x: Int)

tool takeRec(p: P): Int requires { console } { IO::println("" + p.x()); return 0 }
// E0081: パラメータ `p` の型 P は引数から読み取れません。
//        使える型: String, Int, Long, Double, Float, Boolean, Short, Byte、
//        または同じモジュールの enum。
```

以前はこれが無言でした。CLI 合成がそのスクリプトを黙って飛ばし、`main` のない何も実行
しないプログラムがコンパイルされていました（issue #424）。

`List[String]` や `String[]` のパラメータには専用のメッセージが出ます。`tool` はまだ引数の
リストを受け取れません。代わりにフラグを1つ受け取って分割してください。

```onion
tool greet(csv: String = "") requires { console } {
  if csv != "" {
    foreach n: String in Strings::split(csv, ",") { IO::println("Hello, " + n) }
  }
}
// $ onion greet.on --csv ann,bob
```

### `E0082` — tool 名の重複

2つの `tool` が同じ名前を持っています。関数のオーバーロード自体は正当ですが、コマンド
ラインは**名前だけ**で tool を選ぶため、2つ目は決して呼び出せず、`--contract` にも同名
で2件並んでどちらも指定できません。

```onion
tool same(a: Int): Int requires { console } { IO::println("A"); return 0 }
tool same(b: String): Int requires { console } { IO::println("B"); return 0 }
// E0082: tool 名 `same` が重複しています。
```

### `E0093` — 2つのパラメータが同じコマンドラインフラグに対応する

`def main` の自動 CLI や `tool` のフラグパラメータは、パラメータ名そのままでも kebab-case
でも受け付けます（`makeSample` は `--makeSample` と `--make-sample` の両方に対応）。2つの
フラグパラメータの綴りが重なると片方は決して指定できないため、実行時に黙って解決するの
ではなく、2つ目のパラメータをコンパイル時に報告します。

```onion
def main(parseURL: Int = 1, parseUrl: Int = 2): void { IO::println(parseURL + parseUrl) }
// E0093: `main` のパラメータ `parseURL` と `parseUrl` は、どちらもコマンドラインの
//        フラグ `--parse-url` で指定されることになります。
```

どちらかを改名してください。位置パラメータ（デフォルト値のないもの）はフラグを持たない
ので対象外です。

### `E0094` — `main` のパラメータの型をコマンドラインから読み取れない

トップレベルの自動 CLI `main` のパラメータの型が、対応するスカラー型（`String`、`Int`、
`Long`、`Double`、`Float`、`Boolean`、`Short`、`Byte`）でも、同じモジュールの enum でも、最後のパラメータとしての
`String[]` か `List[String]` の rest collector でもありません。

```onion
def main(name: String, count: Int = 3, opts: Map[String, String] = [:]): Int {
  return 0
}
// E0094: `main` はコマンドラインを導出できません: パラメータ `opts` の型
//        Map[String,String] は引数から読み取れません。
```

スカラー型を使ってください。末尾の引数を集めたいなら、最後のパラメータを `String[]` か
`List[String]` にしてください（例: `def main(cmd: String, files: List[String])`）。

可変長引数のパラメータ（`files: String...`）も E0094 です。`files: String[]` と書いてください。
`tool` では同じ誤りが `E0081` になります。

### `E0095` — `main` の `String[]` / `List[String]` パラメータが未対応の位置にある

トップレベルの自動 CLI `main` に `String[]` か `List[String]` のパラメータがありますが、その位置が未対応です
（単独の引数でも、最後のパラメータでもありません）。

```onion
def main(args: String[], flag: Boolean = false): void {
  IO::println("BODY RAN")
}
// E0095: `main` のパラメータ `args` (String[] または List[String]) は未対応の位置にあります。
```

このパラメータは単独のパラメータ（raw argv）か、デフォルト値のない最後のパラメータ
（それより前はすべて必須のスカラー）のいずれかでなければなりません。既定値付きの
`List[String]`（`tags: List[String] = []`）も E0095 です。既定値を外してください。残りの
引数がなければ、空のリストになります。

## try/catch エラー

### `E0083` — 到達不能な catch 節

後ろにある `catch` 節の例外型が、手前の節の型のサブタイプ（または同じ型）である場合、
その節には決して到達できません。手前の節が先に処理してしまうためです。

```onion
try {
  risky()
} catch e: RuntimeException {
  handle(e)
} catch e: IllegalArgumentException {
  // E0083: IllegalArgumentException は RuntimeException のサブタイプで、
  //        すでに手前の節が処理してしまう
}
```

より具体的な型を先に書くよう並べ替えるか、到達不能な節を削除してください。1つの
multi-catch 節（`catch e: A | B`）の候補同士は互いにチェックされません。

## extension メソッドエラー

### `E0084` — extension メソッドの重複

同じ `extension` ブロック内に、同じ名前・同じパラメータ型を持つメソッドが2つ宣言され
ています。チェックせずに放置すると、生成されるコンテナクラスが同一の JVM シグネチャを
持つメソッドを2つ持つことになり、コンパイル時ではなくクラスをロードした瞬間に初めて
（`ClassFormatError` が内部エラー I0000 として現れる形で）失敗します。

```onion
extension Double {
  def pct(): String = "" + this
  def pct(): String = "" + this   // E0084: duplicated extension method pct() on Double
}
```

対処: 重複を削除するかリネームしてください。名前は同じでもパラメータ型が異なる
extension メソッド同士は影響を受けません — 通常のオーバーロードです。

### `E0102` — 同じ受け取り型に対する `extension` ブロックの重複

同じ受け取り型に対する `extension` ブロックが1つのファイル内に2つ存在しています
— 同じ具体的なインスタンス化を2回書いた場合も、同じ非ジェネリック型を関心ごとに
2つのブロックへ分けて書いた場合も対象です。いずれも同じ生成コンテナクラスへ
下げられるため、このチェックがなければ2番目のブロックは内部的なマングル名
（`Extension$List_int`）を名乗る汎用的な重複クラスエラーとして後から衝突し、
2番目のブロックが宣言したメソッドはすべて静かに到達不能になり、呼び出し箇所で
無関係な「メソッドが見つからない」エラーとして（報告されるとしても）現れていました。

```onion
extension List[Int] { def foo(): Int = 1 }
extension List[Int] { def bar(): Int = 2 }   // E0102: List[int] 用の extension ブロックは既に定義されている
```

対処: メソッドを最初のブロックにまとめてください。同じジェネリックな受け取り型の
異なる具体的インスタンス化は衝突しません（`extension List[Int]` と
`extension List[String]` は共存できます）。

### `E0103` — 分解できない要素に対する `foreach (a, b)`

`foreach (a, b) in xs` は `Map`（または自前の `entrySet()` を持つクラス）のエントリを回します。
それ以外では、`val (a, b) = p` と同じように要素を1つずつ分解します。分解できるのは、レコード、
`Map.Entry`、`List`、配列です。ほかの型の要素にはこのエラーが出ます。

```onion
record P(x: Int, y: Int)
foreach (x, y) in [new P(1, 2), new P(3, 4)] { println(x + y) }   // 3, 7
foreach (a, b) in [1, 2, 3] { println(a) }                        // E0103: List[Int]
```

修正: 要素全体に1つの名前をつけます。

```onion
foreach a in [1, 2, 3] { println(a) }
```

### `E0104` — オーバーライドでプリミティブの戻り値型が変わる

メソッド、またはレコードのコンポーネントのアクセサが、継承したメソッドを別の戻り値型でオーバーライドしています。
しかも、どちらかの型がプリミティブ型です。
JVM はオーバーライドを正確なディスクリプタ（引数と戻り値の型の組）で照合します。
そのため `Int` は `Double` や `JInteger` をオーバーライドしません。
上位型を通した呼び出しでは、継承元のメソッドが実行されてしまいます。

```onion
interface Shape { def area(): JInteger }
record Circle(area: Int) conforms Shape   // E0104: area(): Int は Shape.area(): JInteger をオーバーライドできない
```

対処: コンポーネントやメソッドを継承元と同じ型にするか（`area: Integer`）、名前を変えてください。

### `E0105` — 契約が無効なのに契約の節がある

`requires`、`ensures`、`invariant`、`history` の節が、`--contracts off`（既定は `check`）でコンパイルした
プログラムにあります。契約はプレビュー機能です（RFC #2557）。節は無視されずエラーになります。
黙って何もしない契約は、無い方が悪くないからです。

```onion
class Counter {
  var n: Int
public:
  def get(): Int ensures result == n { return n }   // E0105: 契約が無効
}
```

直し方: `--contracts check` を付けてコンパイルするか、節を取り除きます。

### `E0106` — 純粋でない契約

契約の式が、I/O をするもの、メモリに書き込むもの、効果推論が保証できないものを呼んでいます。
契約は「何が成り立つか」を述べるもので、何も変えてはいけません。プログラム自身のメソッドは、
それが純粋なら呼べます。

```onion
import { java.util.* }
class A {
public:
  def f(xs: List[Int]): Int requires xs.add(1) { return 0 }   // E0106: List.add はメモリに書き込む
}
```

直し方: 純粋なメソッド（`xs.size`、`xs.get(0)`）を呼ぶか、処理を契約の外に出します。

### `E0107` — 置けない場所の `old(...)`

`old(e)` は、メソッドに入った時点での `e` の値です。その意味になるのは `ensures` と `history`
の中だけです。`requires` や `invariant` には、見に行く以前の状態がありません。

```onion
class A {
  var n: Int
public:
  def f(): void requires old(n) > 0 { }   // E0107
}
```

直し方: `requires` では普通の値を使うか、条件を `ensures` に移します。

ラムダ式の中の `old(...)` は、`ensures` や `history` の中でも E0107 です。入口の値はメソッド自身のフレームにあり、
ラムダ式からは読めないためです(`result` や引数は捕捉できますが、`old(...)` はできません)。代わりに、値を引数として渡します。

```onion
def f(): void ensures ((o: Int) -> n >= o).call(old(n)) { n = n + 1 }
```

### `E0108` — 前順序でない `history`

`history` は同じオブジェクトの二つの状態の関係です。反射的（`h(a, a)` が成り立つ）で推移的でなければ、
一回の呼び出しごとの検査が履歴全体の検査になりません。
`n == old(n) + 1` はどちらでもなく、`n > old(n)` は反射的ではありません。

```onion
class A {
  var n: Int
  history n == old(n) + 1   // E0108
  history n >= old(n)       // 通る
}
```

直し方: `x >= old(x)`、`x <= old(x)`、`x == old(x)` のいずれかを使います。

### `E0109` — `history` を壊しうる書き込み

`history n >= old(n)` は `n` が減らないという意味です。`n` を減らすメソッドや、別のメソッドが `n` を増やすのに
`n` へ定数を入れるメソッドは、これを壊しえます。部分型の `reset` がその例で、事前条件も事後条件も守ったまま
history を壊します。

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def inc(): void requires n < 2147483647 { n = n + 1 }
}
class ResettableCounter extends Counter {
public:
  def reset(): void { n = 0 }   // E0109: inc が n を増やすので、n は 0 より大きくなりえます
}
```

構文だけで決まるものだけを報告します。直し方: その書き込みをなくすか、history を弱めます。

書き込みは、メソッドのどこで起きても数えます。メソッドが作るラムダの中も対象です。
ラムダの中の書き込みで、構文から決まらないものには、その行に警告 W0024 を出します。
別のオブジェクトを通した書き込み (`o.n = 0`) は、下の E0110 です。

サブクラスで宣言した history は、サブクラスがオーバーライドせずに継承したメソッドにも及びます。
`class Up extends Base` が `history n >= old(n)` を宣言すると、`n` を減らす継承メソッド `Base.dec` は、
その書き込みの位置で E0109 になります。直し方: `Up` で `dec` をオーバーライドするか、history を `Base` で宣言して `dec` がそれを守るようにします。
private メソッドも対象です。継承メソッドから呼ばれるときに検査され、エラーはその継承メソッドの名前を示します。
構文から決まらない継承メソッドの書き込みには W0024 を出します。

### `E0110` — 可変オブジェクトに対する `invariant` / `history`、または別のオブジェクトを通したそのフィールドへの書き込み

契約が名指しできるのは、基本型・`String`・enum・record のフィールドだけです。`List` や別のクラスは、
このクラスのコードが動かなくても変わりうるので、一回の呼び出しごとの検査ができません。

```onion
class A {
  var items: java.util.List
  invariant items != null   // E0110
}
```

直し方: 値型のフィールドを使うか、そのオブジェクトを読む純粋なメソッドを使います。

契約が名指すフィールドには、`this` を通してだけ書き込めます (`n`、`this.n`)。
ほかの参照を通した書き込みは、宣言された型にかかわらず E0110 です。
一回の呼び出しごとの検査では、その書き込みを追えないからです。

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def copyFrom(o: Counter): void { o.n = n }                      // E0110
  static def at(k: Int): Counter { val c = new Counter(); c.n = k; return c }   // E0110
}
```

直し方: そのオブジェクトのメソッドを呼びます (そのメソッドの書き込みは検査されます)。
または、コンストラクタで値を設定します (`def this(k: Int) { n = k }`)。

### `E0111` — Java の親クラスを持つクラスの `invariant` / `history`

Java の親クラスは状態を変えるメソッドを持ちえて、コンパイラはそれを証明も監視もできません。
継承してよいのは `Object` か Onion のクラスだけです。

```onion
class A extends java.util.ArrayList[String] {
  invariant size >= 0   // E0111
}
```

### `E0112` — 実行すると壊れる `history`

ソルバーが、メソッドが `history` を壊す状態を見つけ、コンパイル済みのコードをその状態から実行しても
壊れることを確かめました。`history n >= old(n)` に対する `n = n + 1` は、`n + 1` が負の数へ
桁あふれする `n = 2147483647` で壊れます。

直し方: その状態を除く `invariant` か `requires` を足すか、`history` を弱めます。実行しても壊れなかった
反例は、警告 `W0021` のままです。

### `E0113` — 偽になる閉じた述語

引数がなく、`Boolean` を返し、`ensures` を持つ `static def` は、ビルド時に実行されます。
`true` を返さなければなりません。偽の `example` の置き換えです。

```onion
def sums(): Boolean
  ensures result
  = 1 + 1 == 3   // E0113: ビルドで実行すると偽です
```

直し方: 式か、検査しているコードを直します。

ビルドが実行するのは、効果が `mutate` までの述語だけです。出力する述語、ファイルを読み書きする述語、効果表が保証できないもの（`unknown`）を呼ぶ述語は実行されません。代わりに警告 `W0023` が出ます。10 秒以内に終わらない述語も同じです。
効果には、実行が届くものすべてを数えます。

- 述語と同じ名前、同じ引数の数を持つすべてのオーバーロード
- プログラムが定義したオーバーライドやインターフェースの実装
- ライブラリがプログラムの値に対して呼び返すメソッド。`+` と `#{}` からの `toString`、マップリテラルからの `hashCode`、`==` からの `equals`、投げた例外の `getMessage` です
- 述語が使う各クラスとそのスーパークラスの静的初期化子（static initializer）
- 引数がプログラムのクラス（`Foo` または `Foo?`）のとき、そのクラスのコンストラクタ、静的初期化子、`toString`。ビルドは見本の引数を作るときにこれらを動かします。コンストラクタの引数のクラスも同じです

`E0112` の再現も同じ規則に従います。再現が実行されないとき、または時間内に終わらないときは、そのメソッドの `W0021` が残ります。`W0023` が、ビルドが確かめなかった理由を示します。

効果が述語自身の本体にないときは、`W0023` がその場所を示します。呼び出し、効果を持つ静的初期化子のクラス、または引数のクラスです。

### `E0114` — 往復しない `Shape`

`onion.Shape` はどれも契約を持ちます。print できる値 `v` について、`parse(print(v))` が `v` と
等しくなければなりません。ビルドは shape の値型からサンプルを作って確かめます。戻ってこない値は
E0114 になり、その値と、再現用の `--contract-seed` / `--contract-samples` を示します。

```onion
class FixedWidth conforms Shape[Person] {
public:
  // ... print は name を 10 桁に詰めるが、切り詰めない ...
  def printable(v: Person): Boolean =   // 範囲を述べる。既定はすべての値
    v.name().length() <= 10 && v.name() == v.name().trim()
}
```

直し方: `printable` を上書きして print できる値を述べるか、`print` / `parse` を直します。
`canPrint() == false` の shape は何も求められません。サンプルを作れない値型は、黙って通さず
警告 `W0022` になります。


### `E0115` — abstract メソッドへの `super` 呼び出し

`super.f()` はスーパークラス自身の本体を実行します。そこで `f` が abstract だと、実行する本体がありません。
インターフェースを実装した abstract クラスが残した未実装メソッドも同じです。このエラーがないころは、
コンパイルは通り、実行時に `AbstractMethodError` になりました。

```onion
abstract class Base {
public:
  abstract def f(): Int
}
class Child extends Base {
public:
  override def f(): Int = 2
  def g(): Int = super.f()   // E0115
}
```

直し方: `this` 側のオーバーライドを呼ぶ（`f()`）か、スーパークラスのメソッドに本体を与えます。

### `E0116` — 一つのメソッドに無関係なインターフェースの既定実装が複数ある

クラスが二つのインターフェースに準拠し、どちらも同じメソッドに本体を与えています。
どちらのインターフェースも他方を継承していません。JVM はどちらも選べません。
このエラーがないころは、コンパイルは通り、呼び出しで `AbstractMethodError` になりました。
Java もこのクラスを拒否します。

```onion
interface A { def g(): Int = 1 }
interface B { def g(): Int = 2 }
class C conforms A, B {   // E0116
public:
  def this {}
}
```

直し方: クラスでメソッドをオーバーライドします（`override def g(): Int = 1`）。
スーパークラスから継承したメソッドがあれば、それでも解決します。
他方を継承するインターフェースの既定実装も同じです。

## 宣言エラー

### `E0007` — ローカル変数の重複

同じスコープ内で、同じ名前のローカル変数が2回宣言されています。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x = 1
    val x = 2   // E0007: x はこのスコープで既に宣言済み
    return 0
  }
}
```

対処: どちらか一方の変数をリネームするか、冗長な宣言を削除してください。

### `E0008` — クラスの重複

トップレベルのクラス（インターフェース・レコード・enum を含む）が同じ名前で
2つ宣言されています。

```onion
class A { public: def this {} }
class A { public: def this {} }   // E0008: A は既に宣言済み
```

対処: どちらか一方の宣言をリネームまたは削除してください。

### `E0009` — フィールドの重複

同じフィールド名がクラス上で2回宣言されています。

```onion
class A {
  var x: Int
  var x: Int   // E0009: x は A 上に既に宣言済み
public:
  def this {}
}
```

対処: 重複したフィールドを削除するか、別の名前を付けてください。

### `E0010` — メソッドの重複

同じクラス上で、同じ名前・同じパラメータリストを持つメソッドが2つ宣言されて
おり、どちらも他方の正当なオーバーロードになっていません。

```onion
class Test {
public:
  def m(): Int = 1
  def m(): Int = 2   // E0010: m() は Test 上に既に宣言済み
  static def main(args: String[]): Int { return 0 }
}
```

対処: どちらか一方のメソッドをリネームするか、パラメータ型を変えて正当な
オーバーロードにしてください。

レコードの成分（コンポーネント）はアクセサを自動生成します。そのため、レコード本体で
同じ名前の引数なしメソッドは定義できません。戻り値の型や修飾子が違っても同じです。

```onion
record R(a: Int) {
public:
  def a(): Int = 42   // E0010: 成分 a: Int がアクセサ a(): Int を生成済み
}
```

対処: メソッドか成分の名前を変えてください。引数のあるメソッド `a(x: Int)` は正当な
オーバーロードなので、コンパイルできます。

レコードは public なインスタンスメソッド `equals(Object)`・`hashCode()`・`toString()` も
自動生成します。本体のメソッドがこれと同じシグネチャなら、生成されたメソッドを置き換えます。
ただし置き換えられるのは、public か protected のインスタンスメソッドだけです。`static` の
メソッドや private のメソッドは E0010 になります。`==` や文字列変換から呼べないためです。

```onion
record R(name: String) {
public:
  static def toString(): String = "s"   // E0010: 自動生成される toString() と衝突
}
```

対処: 生成されたメソッドを置き換えるなら `static` を外す（または `public:` の下に移す）か、
メソッドの名前を変えてください。

### `E0025` — コンストラクタの重複

同じクラスの2つのコンストラクタがまったく同じパラメータ型を持っており、
どちらも他方の正当なオーバーロードになっていません。

```onion
class A {
public:
  def this(x: Int) {}
  def this(y: Int) {}   // E0025: this(Int) は A に既に定義されている
}
```

対処: 一方のコンストラクタのパラメータ型を変えるか、重複を削除してください。

### `E0026` — 生成されたメソッドの重複

record の `law`/`example` 節は、節ごとに検査用メソッドを1つ合成し、その節の名前を
付けます。同じ名前・同じパラメータ型を持つ2つの `law`（または2つの `example`）は
同じメソッドへとマングルされ、コード生成時に衝突します。このチェックがなければ、
この衝突は通常の診断ではなく、生の JVM `ClassFormatError` として後になって表面化
していました。

```onion
record Point(x: Int, y: Int) from re"(-?\d+),(-?\d+)" {
  law roundtrip(p: Point) { Point::parse(Point::format(p)) == p }
  law roundtrip(p: Point) { Point::parse(Point::format(p)) == p }   // E0026
}
```

対処: 一方の節の名前を変更するか、重複を削除してください。

### `E0029` — 型パラメータの重複

同じ型パラメータ名が、1つのクラス・インタフェース・メソッドの型パラメータリスト内で
2回出現しています。

```onion
class Box[T, T] { public: def this {} }   // E0029: T は既に宣言されている
```

対処: 型パラメータに異なる名前を付けてください。

### `E0051` — 戻り値の型が必要

トップレベル関数または extension メソッドに戻り値の型が宣言されておらず、
コンパイラがそれを推論できません。典型的には、その関数が自己再帰的で、
型付け済みの本体から型を推論する手がかりがない場合に発生します。

```onion
def f(n: Int) = f(n)   // E0051: f には明示的な戻り値の型が必要
def main(): void { }
```

対処: 関数に明示的な戻り値の型を与えてください（例: `def f(n: Int): Int = f(n)`）。

### `E0052` — ラムダのパラメータに型指定が必要

ラムダのパラメータに型注釈がなく、そのラムダが現れている文脈からは
コンパイラがパラメータの型を推論するための関数型インタフェースが得られません。

```onion
val f = (x) -> x + 1   // E0052: x の型をここでは推論できない
def main(): void { }
```

対処: パラメータに明示的に型を注釈する（`(x: Int) -> x + 1`）か、目的の型が
わかる文脈でラムダを使ってください — 例えば、関数型のパラメータが宣言された
メソッドへ直接引数として渡す、など。

### `E0053` — 循環した型エイリアス

2つ以上の `type` エイリアスが互いを参照しており、どれを解決しようとしても
無限に再帰してしまいます。

```onion
type A = B
type B = A   // E0053: A -> B -> A
```

対処: 少なくとも一方のエイリアスを具体的な型に向けることで循環を断ち切って
ください。

### `E0054` — 型エイリアスの重複

同じ `type` エイリアス名が同じスコープで2回宣言されています。

```onion
type A = java.lang.String
type A = java.lang.Integer   // E0054: A は既に宣言されている
```

対処: 一方の宣言をリネームするか削除してください。

### `E0055` — 関数には本体が必要

トップレベル関数が本体なし（`{ ... }` も `= expr` もなし）で宣言されています。
クラスのメソッドと異なり、トップレベル関数は決して abstract にはなれないため、
常に実装を持つ必要があります。

```onion
def f(): Int;   // E0055: f には本体が必要
def main(): void { }
```

対処: 関数に本体を与えてください。

### `E0085` — 本体のない static メソッド

`static` と宣言されたメソッドに本体（`{ ... }` も `= expr` も）がありません。文法上
本体のないメソッドは abstract/interface 的な宣言として受理されますが、`static` と
abstract は矛盾します — static メソッドはオーバーライドできないため、abstract にも
なり得ません。もしクラスファイルを生成すれば `ACC_STATIC` と `ACC_ABSTRACT` の両方が
必要になり、これは JVM が拒否します。

```onion
class LineFilter {
public:
  static def main(args: String[]): void
  // E0085: static method main must have a body
}
```

対処: 本体を追加するか、`static` を外して通常の abstract インスタンスメソッドとして
宣言してください。

### `E0120` — 不正なアノテーション宣言

`annotation` 宣言が、クラスファイルに書けない内容になっています。要素の型が使えない型である、
既定値が要素の型のリテラルでない、`on` や `retention` の名前が存在しない、のどれかです。

```onion
annotation Route(path: Object)            // E0120: 要素の型に Object は使えない
annotation Retry(times: Int = "three")    // E0120: 既定値が Int ではない
```

対処: 要素の型は、プリミティブ、`String`、`Class`、enum、アノテーション、それらの配列に
してください。既定値にはその型のリテラルを書いてください。

### `E0096` — private な abstract メソッド

abstract メソッド（本体のない `def`）が private になっています。`public:`/`protected:`
節より前に宣言されたメンバーや `private:` 節の下のメンバーは private で、private
メソッドはオーバーライドできないため、どのサブクラスも実装できません。JVM は
`ACC_PRIVATE|ACC_ABSTRACT` の組み合わせを拒否します。

```onion
abstract class Shape {
  abstract def area(): Double
  // E0096: abstract method area cannot be private ...
}
```

対処: `public:` または `protected:` の下に宣言してください。

### `E0097` — 同じ (trait, type) に対する `instance` の重複

同じトレイト適用（例: `Numeric[Integer]`）に対する `instance` 宣言が、1つの
コンパイル単位の中に2つ以上あります。(trait, type) の組み合わせごとに
instance は1つまでです — どちらも同じマングル化されたクラス名に変換されるためです。

```onion
trait Numeric[T] { def zero(): T }
instance Numeric[Integer] { def zero(): Integer = 0 }
instance Numeric[Integer] { def zero(): Integer = 1 }
// E0097: instance Numeric[Integer] is already defined ...
```

対処: 重複を削除するかまとめてください。プリミティブ型とそのボックス型（`Int` と
`Integer` など）は消去後に同じ instance になるため、これらも衝突します。

### `E0098` — ADT enum が共有パラメータと `case` ケースを混在させている

Scala 3 風の ADT enum（`case` ケースを持つ enum）が、自身の共有コンストラクタ
パラメータも宣言しています。ADT enum はケースごとに生成されるレコードを通じて
ケースごとのフィールドのみを持てます。enum レベルの共有パラメータと `case`
ケースの混在は別の（未実装の）機能です。

```onion
enum Mixed(tag: String) {
  case A(x: Int)
  case B
}
// E0098: enum Mixed mixes shared parameters with `case` cases ...
```

対処: 共有データを各ケース自身のフィールドに移すか、`case` ケースをやめて
データを持つ通常の enum（`enum Mixed(tag: String) { A, B }`）にしてください。

### `E0121` — `case` enum の本体にあるフィールドやコンストラクタ

`case` ケースを持つ enum の本体で `val`、`var`、`def this` を宣言しています。この enum は
sealed interface になり、interface はメソッドしか持てません。以前はエラーを出さずに
捨てていました。

```onion
enum Shape {
  case Circle(radius: Double)
  case Origin
public:
  static val PI: Double = 3.14
}
// E0121: enum Shape has `case` cases, so its body can declare only methods ...
```

対処: 定数は `static def` にしてください（`static def pi(): Double = 3.14`）。ケースごとの
値はケース自身のフィールドにしてください。

### `E0122` — enum が持てない shape 句

`case` ケースを持つ enum は `json` の shape を持てます。ケースの名前はキー `type` に入ります。
次のものは、この形では表せません。

- `shape doc = yaml` や `shape line = re"..."` のような、ほかの形式
- `case` ケースのない enum
- 型パラメータを持つ enum
- `type` という名前のフィールドを持つケース

```onion
enum Event {
  shape doc = yaml
  case Closed(reason: String)
}
// E0122: enum Event can only have a json shape ...
```

対処: `shape doc = json` と書いてください。定数だけの enum は `String` として読み、
`Color::valueOf(name)` で変換してください。`type` というフィールドは名前を変えてください。

### `E0123` — 使い方が構文の形に合わない

使った部品の「構文の型」か、並べ方が合っていません。

```onion
import syntax { timing.* }

val a = "3"s                 // E0123: Expr[Int] の場所に Literal[String] がある
retry!(3 time) { poll() }    // E0123: "times" の場所に `time` がある
```

対処: メッセージに出ている形で書いてください。[マクロ](../guide/macros.md)を参照してください。

### `E0124` — 構文が import されていない

`1s` や `retry!(...)` に当たる構文が import されていません。定義したファイルの中で使った場合も
このエラーです。

```onion
println(1s)
// E0124: `s` is not imported. Add this line after `module`: import syntax { timing.seconds }
```

対処: `import syntax` の行を足してください。構文は、使うファイルとは別のファイルで定義してください。

### `E0125` — `import syntax` の誤り

存在しないモジュールや構文を挙げています。または、2 つの import が同じ形の構文を持ち込んでいます。

```onion
import syntax { timing.*; other.* }

val t = 1s    // E0125: timing.seconds と other.sec のどちらか決まらない
```

対処: どちらかを名前で import してください。名前を挙げた import は `.*` より優先されます。

### `E0126` — 成り立たない構文定義

パターンが読めないか、雛形が使用箇所の周りのコードに影響してしまいます。

```onion
module lib

syntax(days) n:Expr[Int] "d" : Int = n                 // E0126: `3d` はすでに Double
syntax(now)[T] now!() body:Block[T] : T = { return body }  // E0126: 雛形で `return` は使えない
```

対処: メッセージに従ってください。規則は[マクロ](../guide/macros.md#定義の規則)にあります。

### `E0127` — 構文が拒否した使い方

定義が `error("...")` と書いて、この使い方を独自のメッセージで断っています。

```onion
within!(3) { poll() }    // E0127: 3s や 500ms のように書きます (from syntax timing.within)
```

対処: メッセージのとおりに直してください。

### `E0128` — インターフェースのメソッドの実装が public でない

インターフェースのメソッドを実装するメソッドが、`protected` か `internal` です。
インターフェースを通した呼び出しは、このメソッドに届きません。

```onion
interface Greeter { def greet(): String }
class Impl conforms Greeter {
public:
  def this {}
protected:
  def greet(): String = "hi"   // E0128: greet() は Greeter のメソッドを実装するため、public でなければならない
}
```

対処: メソッドを `public:` セクションに移すか、`internal` を外してください。
抽象クラスでは、すべての具象サブクラスが public なメソッドでオーバーライドするなら、そのままで構いません。

### `E0129` — 値として使う `match` に既定の case がない

結果を使う `match`（代入、`return`、引数）に `case _ =>` がありません。
どの case にも一致しないと、値がありません。

```onion
val r: String = v match { case 1 => "a" }   // E0129
```

対処: `case _ => ...` を加えます。sealed 型の全 case を並べた `match` には不要です（足りなければ E0042）。

成分の中まで調べるレコードのパターンは、一致する値だけを扱います。扱っていない値の例がメッセージに出ます。

```onion
record Flags(a: Boolean, b: Boolean)

val n: Int = flags match {     // E0129: 扱っていない値: Flags(false, _)
  case Flags(true, _) => 1
}
```

### `E0130` — フィールドに値が入らない

コンストラクタが、フィールドに値を入れずに終わることがあります。そのまま読むと `null` になります。`val` の数値なら `0` です。

```onion
class User {
  val name: String        // コンストラクタが値を入れないと E0130
  var nickname: String?   // 問題なし: null も String? の値
  var visits: Int         // 問題なし: 0 で始まる
public:
  def this(name: String) {
    if name != "" { this.name = name }   // name が "" のとき値が入らない
  }
}
```

対象は、すべての `val` と、型が `null` を許さない `var` です。`static` フィールドは、宣言で値を入れます。

対処は次のどれかです。

- 宣言で値を入れます: `var name: String = ""`
- すべてのコンストラクタの、すべての経路で値を入れます。例外を投げて終わる経路は数えません。
- `null` も正しい値なら、型を `T?` にします。

### `E0099` — 型パラメータを持つ通常の enum

`case` ケースを持たない通常の enum が型パラメータを宣言しています。通常の
enum は `java.lang.Enum` にコンパイルされ、JVM はジェネリックな enum を許可
しません。ジェネリックにできるのは `case` ケースを持つ ADT enum（sealed
interface + レコード群に展開されるもの）のみです。

```onion
enum Color[T] { RED, GREEN }
// E0099: enum Color cannot take type parameters ...
```

対処: 型パラメータを外すか、各ケースが本当に自分の型引数を必要とするなら
ADT（`case`）enum として再構成してください。

### `E0100` — 1つの `case` に名前を束縛する選択肢を並べている

`match` の1つの `case` の `|` 区切りの選択肢に、型パターン・分解パ
ターン・正規表現パターン・無条件束縛パターンのうち2つ以上が含まれていま
す。生成されるコードはそのうち1つのバインディング/キャストしか使えないた
め、実際に実行時に一致した側の別の代替パターン ── もう一つの型パターン、
あるいは記録されたバインディングの型に関係なく一致する無条件のワイルドカ
ード（`_`）さえも ── が、その1つの代替パターンの型に誤ってキャストされ
てしまいます。

```onion
enum Shape { case Circle(radius: Double); case Square(side: Double); case Triangle(base: Double, height: Double) }
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square | t: Triangle => false   // E0100: Triangle側のバインディングしか残らない
    case _ => false
  }
}
isRound(new Square(2.0))   // 本来: class Square cannot be cast to class Triangle で例外になる
```

対処: それぞれの代替パターンを個別の `case` 節として書いてください:

```onion
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square => false
    case t: Triangle => false
  }
}
```

値だけを `|` で並べたケース（`case 1 | 2 | 3 =>`）は対象外です。型・分
解・正規表現・無条件束縛パターンのいずれかが含まれる場合のみ検出されます。

### `E0101` — ラムダの引数の数が合わない

ラムダの引数の数が、そこで期待される関数型の引数の数と違います。メッセージには両方の数と、期待される型が出ます。

```onion
val m = ["a": 1, "b": 2]
m.filter { e -> e.getValue() > 0 }      // E0101: Map の filter は (key, value) を取る
[1, 2].fold(0) { acc -> acc }           // E0101: fold の関数は (acc, element) を取る
```

修正: 関数型が取る引数どおりにラムダを書きます。
`m.filter { k, v -> v > 0 }`、`[1, 2].fold(0) { acc, x -> acc + x }`。

### `E0069` — ローカル val に初期化子が必要

ローカル `val` が初期化子（`= expr`）なしで宣言されました。`var` と異なり `val` は
後から代入できないため、初期化子のない `val` は JVM のゼロ値デフォルトしか読み取れず
— それはバグであって、値ではありません。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String   // E0069: x は初期化されていない
    IO::println(x)
    return 0
  }
}
```

対処: 宣言時に初期化子を与える（`val x: String = ...`）か、後から代入する必要が
本当にあるなら `var` を使ってください。コンストラクタ内で初期化されるフィールドの
`val` はこのエラーの対象外です。

## コンストラクタエラー

### `E0087` — セカンダリコンストラクタはプライマリに委譲する必要がある

プライマリコンストラクタ（クラス名の後ろのパラメータリスト、または `extends` 節の引数、
またはその両方）を持つクラスで、`: this(...)` で委譲しない `def this` を宣言しています。
親クラスのコンストラクタを呼び、`val`/`var` パラメータをフィールドに格納するのは
プライマリコンストラクタだけです。それを経由しないコンストラクタは、クラスが書いていない
暗黙の `super()` で親に到達し、フィールドを既定値のまま残します。この検査ができる前は
`class P(val x: Int) { def this { } }` がコンパイルでき、`new P().x` は `0` でした。

```onion
class Point(val x: Int, val y: Int) {
public:
  def this(x: Int) { }   // E0087: 委譲が必要 — `: this(x, 0)` と書く
}
```

修正: `def this(x: Int) : this(x, 0) { }` のように委譲を追加してください。プライマリ
コンストラクタを持たないクラスは影響を受けません。その `def this` は今まで通り親クラスの
引数なしコンストラクタを呼びます。

### `E0088` — コンストラクタ委譲の循環

複数のコンストラクタが互いに委譲し合って循環しており、親クラスのコンストラクタを呼ぶ
コンストラクタにどの経路からも到達しません。`new` すると `StackOverflowError` になります。

```onion
class C {
public:
  def this(a: Int) : this("s") { }   // E0088
  def this(s: String) : this(1) { }
}
```

修正: 循環の中の 1 つを委譲しないコンストラクタにする（プライマリを持つクラスでは
プライマリに委譲する）。

### `E0089` — record / enum 本体のコンストラクタ

`record` または `enum` の本体に `def this` があります。どちらも成分リスト／パラメータ
リストから正準コンストラクタが生成されるので、2 つ目のコンストラクタに意味を与えられません。
以前はこれが診断ではなくコンパイラのクラッシュでした。本体は型付けされず、コード生成が
record の「パラメータをフィールドに格納する」処理を引数の数が違うコンストラクタに対して
行っていました。

```onion
record R(a: Int, b: Int) {
public:
  def this(a: Int) { }   // E0089
}
```

修正: static なファクトリメソッドを使ってください（`static def of(a: Int): R = new R(a, 0)`）。
成分を検査したいときは、パラメータも `return` もない `def this { ... }` を 1 つ書けます（record のみ）。

### `E0090` — コンストラクタ委譲より前の `this`

`: this(...)` の委譲や `extends B(...)` の親呼び出しの引数の中で、`this` が（明示的に、
または裸のフィールド名を通して）使われています。この時点ではオブジェクトがまだ存在しません。
JVM の検証器は `uninitializedThis` に対するフィールド読み出しを拒否するため、この検査が
無いとプログラムはロードに失敗するクラスにコンパイルされ、内部エラーとして報告されて
いました。Java の "cannot reference `x` before supertype constructor has been called" と
同じ規則です。

```onion
class F(val x: Int) {
public:
  var seed: Int = 3
  def this : this(seed) { }   // E0090: `seed` はまだ構築されていないオブジェクトのフィールド
}
```

修正: パラメータか定数を渡してください。クロージャは `this` を捕捉して後で（オブジェクトが
存在してから）実行されるので、この位置に書いても問題ありません。

## 制御フローエラー

### `E0048` — ループの外での break

`break`（ラベル付き・なし問わず）が、囲むループのない場所に出現しています。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    break   // E0048: 囲むループがない
    return 0
  }
}
```

対処: `break` は `while`・`for`・`foreach` ループの内側でのみ使用してください。

### `E0049` — ループの外での continue

`continue`（ラベル付き・なし問わず）が、囲むループのない場所に出現しています。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    continue   // E0049: 囲むループがない
    return 0
  }
}
```

対処: `continue` は `while`・`for`・`foreach` ループの内側でのみ使用してください。

### `E0050` — static コンテキストで現在のインスタンスが利用できない

`static` メソッドの内部で `this` が使われています。static メソッドには
レシーバインスタンスが存在しません。

```onion
class Test {
public:
  static def s(): Int { return this.hashCode() }   // E0050: s は static
  static def main(args: String[]): Int { return 0 }
}
```

対処: `static` を外すか、インスタンスを明示的にパラメータとして渡してください。

`extension` メソッド内の `super` も E0050 です。専用のメッセージが出ます。
レシーバは `this` なので、`this` に対してメソッドを呼んでください。

### `E0117` — `self` は廃止された

`self` は `this` の別の書き方でした。廃止されたため（RFC #2788）、`self` はすべてこのエラーになります。
ファイル中の `self` は一度にすべて報告されます。static なコードでは E0050 の代わりに E0117 が出ます。

```onion
class Counter {
  var n: Int
public:
  def this { self.n = 0 }   // E0117: this.n と書く
}
```

対処: `this` と書いてください。`onion migrate <path>` は、指定したファイル中の `self` をすべて書き換えます。
文字列の `#{...}` の中の `self` も対象です。

### `E0118` — do ブロックの段がモナドの値ではない

`do[M]` ブロックでは、`x <- e` の右辺と単独の文は、どれも `M` の値でなければなりません。
段の型によらず、コードはこの一つです（以前は `void` なら E0040、それ以外の型なら E0005 でした）。

```onion
val r = do[Option] { x <- 42; yield x }   // E0118: 42 は Int で、Option ではない
val s = do[Option] { x <- [1, 2]; yield x } // E0118: List は別のモナドで、Option ではない
```

別のモナドの値も E0118 です。一つの `do` ブロックは一つのモナドだけを扱います。

対処: 値を包んでください（`x <- Option::some(42)`）。普通の値はブロックの外で `val` に束縛します。
副作用は `yield` ブロックに書いてください: `yield { println(".."); x }`。

### `E0119` — `sum` に要素型の `Numeric` インスタンスが必要

`sum` が使えるのは、要素型に `Numeric` インスタンスがあるリストです。`Int`、`Long`、`Double`、`Float`、`BigInteger`、`BigDecimal` が該当します。ほかの要素型（`Short`、`Number`、自作の型）は E0119 です。以前は `instance` という名前の型が見つからない、という読めない形で報告していました。

```onion
val xs: List[Short] = [1 as Short]
xs.sum()   // E0119: sum には Short の Numeric インスタンスが必要
```

直し方: `Double` で合計するなら `xs.sumBy { x -> x.doubleValue() }` と書きます。または `import { onion.typeclass.Numeric }` のあとに `instance Numeric[Short] { ... }` を宣言します。

### `E0058` — ラベルが見つからない

ラベル付きの `break`/`continue` が、囲んでいるどのループにも束縛されていない
ラベルを指定しています。

```onion
class Test {
public:
  static def main(args: String[]): void {
    foreach i: Int in 0..3 {
      break nosuch   // E0058: nosuch というラベルの付いた囲みループがない
    }
  }
}
```

対処: 対象のループにラベルを付ける（`outer: foreach ... { break outer }`）か、
ラベルの綴りを修正してください。

## パターンマッチングエラー

### `E0042` — 網羅性のないパターンマッチング

sealed 型に対する `match` がすべてのケースを網羅していません。

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape

shape match {
  case Circle(r) => println("circle")
  // Rect ケースが欠けている → E0042
}
```

### `E0043` — 未知の名前付き引数

呼び出しが `name = value` 構文を使ったが、その名前が解決されたメソッド・
コンストラクタ・関数のどのパラメータとも一致しません。

```onion
class T {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, nope = 2) }   // E0043: f に nope という名前のパラメータはない
}
```

対処: 引数名のスペルを対象の宣言と照らし合わせてください。

### `E0044` — 引数の重複

同じパラメータが1回の呼び出しの中で2回束縛されています — 例えば、同じ呼び出し内で
既に使われた名前を繰り返す名前付き引数などです。

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, x = 2) }   // E0044: x は既に束縛されている
}
```

対処: 重複した束縛を削除してください。

### `E0045` — 名前付き引数の後の位置引数

呼び出しで、名前付き引数の後に位置引数が置かれています。呼び出しが一度名前付き
引数を使い始めたら、それ以降の引数もすべて名前で指定する必要があります —
そうでなければ、位置引数がどのパラメータを埋めるのか曖昧になるためです。

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, 2) }   // E0045: 2 が名前付き引数の後に来ている
}
```

対処: 残りの引数もすべて名前付きにするか、位置引数を先頭にまとめてください。

### `E0046` — 分割宣言パターンの束縛数が一致しない

分割宣言の `val`/`var (a, b, ...)`（またはネストした分割パターン）で指定した
変数の数が、record のコンポーネント数と一致していません。

```onion
record Point(x: Int, y: Int)
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b, c) = new Point(1, 2)   // E0046: Point は2フィールドだが3つの束縛が指定された
    return 0
  }
}
```

対処: 束縛の数を record のコンポーネント数に合わせてください。

### `E0047` — record 型ではない

分割宣言の `val`/`var (a, b, ...) = expr` が、record ではない型の値に対して
使われたため、位置で束縛できるコンポーネントがありません。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b) = "not a record"   // E0047: String は record 型ではない
    return 0
  }
}
```

対処: record の値を分割するか、通常の `val`/`var` で値全体を束縛してください。

### `E0059` — 不正な正規表現リテラル

`re"..."` リテラル（裸の式、`match case`、`from re"..."` 句のいずれでも）が
正しい正規表現になっていません。コンパイル時に検証されるため、不正なパターンは
実行時に `PatternSyntaxException` をスローする代わりにここで捕捉されます。

```onion
val p = re"(unclosed"   // E0059: 不正な正規表現リテラル
```

対処: パターンを修正してください。

### `E0060` — 正規表現のキャプチャグループ数とバインディング数の不一致

`case re"..." (b1, b2, ...)` パターン（または `record ... from re"..."` 句）が、
パターンのキャプチャグループ数とは異なる数のバインディング／成分を指定しています。

```onion
"x" match {
  case re"(\d+)-(\d+)" (a) => a   // E0060: パターンは2グループだが、バインディングは1個
  case _ => "no"
}
```

対処: バインディング（またはレコード成分）の数をパターンのキャプチャグループ数に
合わせてください。

## パーサーエラー

パーサーエラーには `E` コードは付きません。出現したトークンと期待されるトークンが報告されます。

```
Test.on:2:10: Syntax error. Encountered "{", but expecting ";"
```

## 警告

`E` コードと異なり `W` コードは既定ではコンパイルを失敗させません（`--warn error` で
エラー扱いにできます）。`--Wno` で個別に抑制することもできます（各コードの `--Wno` 名は
[コンパイラツール](../tools/compiler.md#-wno-codes) を参照）。

**(予約)** と付いたコードは宣言されており `--Wno` で名指しできますが、実際に報告する
コンパイラのパスがまだ無いため、ビルドログに出現することはありません。

| コード | 意味 |
|--------|------|
| `W0001` | 未使用の変数 |
| `W0002` | 未使用の import（予約） |
| `W0003` | 到達不能コード |
| `W0004` | 非推奨の機能（予約） |
| `W0005` | 変数のシャドーイング |
| `W0006` | 未使用の引数 |
| `W0007` | 空のブロック（予約） |
| `W0008` | 冗長なキャスト（予約） |
| `W0009` | null 参照の可能性（予約） |
| `W0010` | 不要な型変換（予約） |
| `W0011` | 未検査キャスト: 実行時の検査では D の型引数を確かめられない `e as D`（`o as List[String]`）、または型変数への `o as T`。アップキャスト、型引数がすべて `Object` のもの、型引数が元の型から決まるダウンキャスト（`ls as ArrayList[String]`）は警告しません |
| `W0012` | 非 null 型への null 代入 |
| `W0013` | 疑わしい文字列補間構文 |
| `W0014` | main が定義されているためトップレベル文が無視された |
| `W0015` | ボックス化されたプラットフォーム値が非 null プリミティブへ暗黙的にアンボックスされた |
| `W0016` | `@TailRecursive` が付与されているが、そのメソッドまたは相互再帰グループを最適化できなかった |
| `W0017` | ライブラリ jar の `META-INF/onion/effect-table.txt` が壊れていて、表全体が無視された（jar と行で報告） |
| `W0018` | ライブラリ jar の効果表が jar の外のクラスを名指しており、それらのエントリは無視された |
| `W0019` | イミュータブルなビルダーのメソッド（`Http.Request.header` など）の結果が文として捨てられており、呼び出しが何も行わない |
| `W0020` | `extension` メソッドの名前とアリティが既存のメンバー（自身または継承）と完全に一致している。既存のメンバーが常に優先されるため、その extension メソッドは呼び出されない |
| `W0021` | メソッドが `history` を壊しうる。ソルバーが反例を見つけた（整数の桁あふれなど、プログラムが到達しないことがあるので警告） |
| `W0022` | the contract of a Shape was not checked: its value type cannot be sampled |
| `W0023` | ビルドが契約の述語を実行しなかった。効果が `mutate` を超える（出力、入出力、`unknown` の呼び出し）か、10 秒以内に終わらなかった。`E0114` のラウンドトリップ検査がそのような効果を持つコードを実行することになる、または時間内に終わらなかった `Shape` も対象 |
| `W0024` | `history` が名指すフィールドにメソッドが書き込むが、`history` が保たれるかをどの検査も決めていない。フィールドが `Int` でない、ソルバーがメソッド本体を扱えない、書き込みがラムダの中にある、証明にクラスの `invariant` が必要（invariant はまだコンパイル時に証明されないので、コンストラクタが破る可能性がある）、または `history` が `x >= old(x)`・`x <= old(x)`・`x == old(x)` の形でない場合です。そこでは `history` は保証されません |
| `W0025` | オーバーライドが継承した契約を壊しうる。ソルバーが反例を見つけた（整数の桁あふれなど、プログラムが到達しないことがあるので警告） |
| `W0026` | `--contracts runtime` が実行時に守らない契約の節がある。理由を示す（守られない節が黙って残ることはない） |
| `W0027` | メソッドの契約は `@Trusted` により、検証されず信じられている。本体は検査されず、呼び出し側はそれを前提にする。使うたびに一覧される |
| `W0028` | メソッドが `ensures` を破りうる。本体が節を偽にして終わる値をソルバーが見つけた |
| `W0030` | `override` のないメソッドが、継承した具象メソッドと `?` かボックス化だけ違う（`Base.dec(k: Int)` に対する `dec(k: Int?)`、またはその逆）。これは別のオーバーロードで、基底型を通した呼び出しは基底のメソッドを実行する。オーバーライドは基底のパラメータ型をそのまま使うので、その型で `override` を付ける（`override def dec(k: Int)`）か、別のメソッドとして残すなら名前を変える |
| `W0031` | ワイルドカード import（`import { totally.nonexistent.pkg.* }`）の package に、JDK・クラスパス・ソースのどこにもクラスがありません。綴りを確認するか、jar をクラスパスに追加してください。 |
| `W0032` | 現在は報告されません。トップレベルの `val` を読むクラスは、どのファイルから始まっても、設定済みの値を読みます。 |
| `W0033` | 関数型を型の位置で `Function1[A, B]`（`Function0[R]`、`Function2[A, B, R]` なども）と書いています。`A -> B`、`() -> R`、`(A, B) -> R` と同じ型です。矢印の形で書いてください。`onion migrate` がすべての箇所を書き換えます。`onion.Function1[...]` のような修飾名や `import` では報告しません。 |

## 診断コード一覧

上の各節は遭遇しやすいコードを例つきで説明しています。この表は `E` と `I` の全コードの
一覧なので、ビルドログで見たコードは必ずここで引けます。`W` コードは上の[警告](#警告)を
参照してください。

| コード | 意味 |
|--------|------|
| `I0000` | コンパイラ内部エラー — あなたのプログラムではなくコンパイラのバグです |
| `E0000` | type … is expected, but type … is used |
| `E0001` | operator … is not applicable for type … |
| `E0002` | variable not found |
| `E0003` | class not found |
| `E0004` | field ….… is not found |
| `E0005` | a method applicable for ….…(…) is not found |
| `E0006` | ambiguous method |
| `E0007` | duplicated local variable definition … |
| `E0008` | duplicated class definition … |
| `E0009` | duplicated field definition ….… |
| `E0010` | duplicated method definition ….…(…) |
| `E0011` | duplicated global variable definition … |
| `E0012` | duplicated function definition …(…) |
| `E0013` | method ….…(…) is not accessible from class … |
| `E0014` | field ….… is not accessible from class … |
| `E0015` | class … is not accessible from class … |
| `E0016` | inheritance relations which include … have cyclicity |
| `E0018` | class … has illegal inheritance: … |
| `E0019` | method ….… cannot be called |
| `E0020` | this method cannot return a value |
| `E0021` | a constructor applicable for …(…) is not found |
| `E0022` | ambiguous constructor |
| `E0023` | an interface is required, but type … is used |
| `E0025` | duplicated constructor definition …(…) |
| `E0026` | duplicated generated method ….…(…) |
| `E0027` | type … is not a boxable type |
| `E0028` | an lvalue is required |
| `E0029` | duplicated type parameter definition … |
| `E0030` | type … does not take type arguments |
| `E0031` | type … expects … type argument(s), but … is/are supplied |
| `E0032` | type argument … must be a reference type |
| `E0033` | method ….… does not take type arguments |
| `E0034` | method ….… expects … type argument(s), but … is/are supplied |
| `E0035` | Erased JVM signature collision: ….…… |
| `E0036` | cannot assign to val … |
| `E0037` | class … must implement abstract method …(…) or be declared abstract |
| `E0038` | cannot instantiate abstract class … |
| `E0039` | method …(…) cannot override final method in … |
| `E0040` | cannot call method … on primitive type … |
| `E0041` | type … is not a valid method call target |
| `E0042` | non exhaustive pattern match |
| `E0043` | unknown parameter name: … |
| `E0044` | duplicate argument: … |
| `E0045` | positional argument after named argument is not allowed |
| `E0046` | wrong number of bindings in destructuring pattern |
| `E0047` | … is not a record type or does not exist |
| `E0048` | break is only allowed inside a loop |
| `E0049` | continue is only allowed inside a loop |
| `E0050` | current instance is not available in a static context |
| `E0051` | a return type is required for method … |
| `E0052` | lambda parameter … must specify a type |
| `E0053` | cyclic type alias detected: … |
| `E0054` | duplicate type alias: … |
| `E0055` | function … requires a body |
| `E0057` | value of type parameter … may be null and cannot be dereferenced directly |
| `E0058` | label … is not defined on any enclosing loop |
| `E0059` | invalid regular expression literal: … |
| `E0060` | the regex pattern has … capture group(s) but … binding(s) was/were given |
| `E0061` | record component … has type …, which cannot be derived from a `…` clause |
| `E0062` | record component … has type …, which derive! cannot serialize |
| `E0063` | unknown derive! marker `…` |
| `E0066` | raw type … is not allowed; supply type arguments (e.g |
| `E0067` | method … may reach the end of its body without returning a … |
| `E0068` | method …(…) is marked override but does not override any method in a base class or interface of … |
| `E0069` | local val … must be initialized at its declaration |
| `E0070` | value of type … may be null and cannot be dereferenced directly |
| `E0071` | … is a variable, not a type |
| `E0072` | abstract method … cannot have a body (the body would be silently ignored) |
| `E0073` | a Map (…) cannot be iterated directly by foreach |
| `E0076` | unknown shape format `…` |
| `E0077` | tool `…` performs `…` here (calling …) but does not declare it |
| `E0078` | tool `…` declares capability `…` but nothing in its body can perform it |
| `E0079` | tool `…` has an invalid capability `…`: … |
| `E0081` | tool parameter not cli convertible |
| `E0082` | duplicate tool name `…` |
| `E0083` | this catch clause for … can never be reached: an earlier catch clause for … already handles it |
| `E0084` | duplicated extension method …(…) on … |
| `E0085` | static method … must have a body |
| `E0086` | duplicated record component … in … |
| `E0087` | class … has a primary constructor, so every `def this` must delegate to it |
| `E0088` | constructor delegation in … never reaches a constructor that calls the superclass |
| `E0089` | a record / an enum cannot declare `def this`: … already has its canonical constructor |
| `E0090` | `this` is used in a constructor's delegation arguments before the object of … exists |
| `E0091` | … is a class, not a variable |
| `E0092` | cannot instantiate primitive type … with `new` |
| `E0093` | parameters `…` and `…` of `…` would both answer to the command-line flag `--…` |
| `E0094` | `main` parameter `…` has type … which cannot be read from an argument |
| `E0095` | `main` has a String[] or List[String] parameter, `…`, that is not in a supported position |
| `E0096` | abstract method … cannot be private |
| `E0097` | instance … is already defined (at most one instance is allowed per (trait, type)) |
| `E0098` | enum … mixes shared parameters with `case` cases |
| `E0099` | enum … cannot take type parameters |
| `E0100` | this `case` combines more than one type/destructuring/regex/binding pattern with `,` |
| `E0101` | this lambda takes … parameter(s), but the expected function type … takes … |
| `E0102` | an extension block for … is already defined (combine the methods for the same type into one block) |
| `E0103` | `foreach (a, b) in ...` walks the entries of a Map, or takes apart elements that are records, entries, lists or arrays, but this is … |
| `E0104` | …(): … cannot override ….…(): … (when either return type is primitive, both must be the same type) |
| `E0105` | the `…` clause is a contract, and contracts are off (compile with `--contracts check`) |
| `E0106` | this contract calls …, which … (a contract may not do I/O or write memory) |
| `E0107` | `old(...)` is allowed only in an `ensures` or a `history` |
| `E0108` | this `history` is not a preorder: … is not both reflexive and transitive |
| `E0109` | this write can break the history … on … |
| `E0110` | an `invariant` or `history` names a field that holds a mutable object, or such a field is written through another object |
| `E0111` | a class with an `invariant` or `history` extends a Java class |
| `E0112` | this method breaks the history … when run from … |
| `E0113` | the closed predicate … is … when the build runs it |
| `E0114` | the Shape … breaks its round-trip contract |
| `E0115` | `super.…(...)` calls an abstract method of … |
| `E0116` | class … inherits a default …(…) from each of …, and none of them overrides the others |
| `E0117` | `self` is retired; write `this` |
| `E0118` | the right side of `<-` (or a statement) in a do block must be a value of the monad, but this one is … |
| `E0119` | `sum` needs a `Numeric` instance for the element type: Int, Long, Double, Float, BigInteger and BigDecimal work; write `xs.sumBy { x -> x.doubleValue() }` for others |
| `E0120` | annotation …: unknown target, unknown retention, a component type, or a default that is not allowed |
| `E0121` | enum … has `case` cases, so its body can declare only methods |
| `E0122` | enum … can only have a json shape |
| `E0123` | expected … here, but this is …. The form is: … |
| `E0124` | … is not imported; add `import syntax { … }` |
| `E0125` | no such syntax to import, or … could be … or … |
| `E0126` | syntax definition: the pattern or the template cannot work |
| `E0127` | the message a syntax definition gives with `error("...")` |
| `E0128` | method …(…) in … implements a method of interface …, so it must be public |
| `E0129` | この `match` は値として使われています。`case _ =>` が必要です |
| `E0130` | フィールド … に値が入りません |

## 関連項目

- [言語仕様](specification.md)
- [標準ライブラリ](stdlib.md)
