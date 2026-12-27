# 継承

Onionはクラスの継承とインターフェースの実装をサポートし、型の階層構造を構築できます。

## クラスの継承

`extends` で親クラスを継承します：

```onion
class Animal {
  val name: String

  public:
    def this(n: String) {
      this.name = n
    }

    def speak: String = "Some sound"
}

class Dog(n: String) extends Animal(n) {   // 親コンストラクタの呼び出しは extends 節に書く
  public:
    def speak: String = "Woof!"    // メソッドのオーバーライド
}

val dog: Dog = new Dog("Buddy")
println(dog.speak())  // "Woof!"
```

親コンストラクタへの引数は `extends` 節に書きます。`class Car(b: String, val model: String) extends Vehicle(b)` のように、プライマリコンストラクタのパラメータをそのまま渡せます：

```onion
class Vehicle {
  val brand: String

  public:
    def this(b: String) {
      this.brand = b
    }
}

class Car(b: String, val model: String) extends Vehicle(b) { }
```

ほかのメソッドを上書きまたは実装するメソッドは、戻り値の型を省けます。型は本体からではなく、上にあるメソッドから決まります：

```onion
interface Priced { def price(): Double }

class Book(title: String, cost: Double) conforms Priced {
  val title = title
  val cost = cost
public:
  def price() = cost * 1.1          // Priced から Double に決まる
  def toString() = "Book: " + title // Object から String に決まる
}
```

何も上書きしないメソッドには、今までどおり戻り値の型が必要です（E0051）。

## インターフェースの実装

`conforms` でインターフェースを実装します。複数のインターフェースはカンマ区切りで列挙します：

```onion
import { java.lang.Comparable; }

class Person conforms Comparable[Object] {
  val name: String
  val age: Int

  public:
    def this(n: String, a: Int) {
      this.name = n
      this.age = a
    }

    def compareTo(other: Object): Int {
      val otherPerson: Person = (other as Person)
      return this.age - otherPerson.age
    }
}
```

## デフォルトメソッド

インターフェースのメソッドにボディを書くとJVMのデフォルトメソッドになります：

```onion
interface Greeter {
  def name(): String
  def greet(): String { return "Hello, " + this.name() }
}

class K conforms Greeter {
public:
  def this {}
  def name(): String { return "kota" }
}

println(new K().greet())   // Hello, kota（overrideなしで使える）
```

overrideしたメソッドから、元のデフォルトメソッドを `super.m()` で呼べます。
同じ名前のメソッドがスーパークラスにあれば、そちらが優先されます。
二つのインターフェースが別々のデフォルトを持つ場合、`super.m()` は曖昧です（E0006）。`Greeter.super.greet()` のように、どちらかを名前で選びます。

```onion
class Loud conforms Greeter {
public:
  def this {}
  def name(): String { return "kota" }
  override def greet(): String = super.greet().toUpperCase()
}

println(new Loud().greet())   // HELLO, KOTA
```

`private def` で書いたメソッドは、そのインターフェースのメソッドからだけ呼べます。本体が必要です。

```onion
interface Report {
  def daily(): String = line("daily")
  def weekly(): String = line("weekly")
  private def line(kind: String): String = "[" + kind + "]"
}

class Sales conforms Report {}

println(new Sales().weekly())   // [weekly]
```

## その場での実装 {: #implementing-on-the-spot }

`new L { ... }` は、オブジェクトを作る場所でインターフェースを実装します。クラスの継承もできます。
実装を使うのが 1 か所だけで、ラムダでは足りないときに使います。メソッドが複数あるときや、状態を持つときです。

```onion
interface Counter {
  def add(n: Int): void
  def total(): Int
}

def startingAt(start: Int): Counter = new Counter {
  var sum: Int = start
  def add(n: Int): void { sum += n }
  def total(): Int = sum
}

val c = startingAt(10)
c.add(5)
println(c.total())   // 15
```

- 本体に書けるのは `def`、`override def`、`val`、`var` です。どれも公開され、メソッドには必ず本体を書きます。
- 本体からは、周りのローカル変数を読み書きできます。周りのクラスの private メンバーも使えます。
- `this` は新しいオブジェクトです。周りのオブジェクトを使うには、先に名前を付けます：`val outer = this`。
- クラスにはコンストラクタの引数を渡せます：`new Thread("worker") { override def run(): void { ... } }`。
- `L` が宣言しているメソッドは、戻り値の型を省けます：`new Comparator[String] { def compare(a: String, b: String) = a.length() - b.length() }`。
- 型引数は期待される型から決まります：`val it: Iterator[Int] = new Iterator { ... }`。
- 値の型は `L` です。`L` が宣言していないメソッドは、本体の中だけで見えます。
- `if`、`while`、`foreach`、`match` の後では、式を括弧で囲みます。囲まないと `{` がブロックの始まりになります。
- フィールドには、周りのローカル変数と同じ名前を付けられません（E0007）。別パッケージのクラスの `protected` フィールドは使えません（E0014）。

抽象メソッドが 1 つのインターフェースなら、ラムダのほうが短く書けます。

`{` の後ろが引数と矢印なら、ラムダになります。コンストラクタの最後の引数です。
`new Handler("log") { event -> println(event) }` は `new Handler("log", (event) -> println(event))` と同じ意味です。

## 継承とインターフェースの組み合わせ

`extends` と `conforms` を組み合わせて使えます：

```onion
// 構文
class Child extends ParentClass conforms Interface1, Interface2 {
  // ...
}
```

## Delegationパターン（`forward`）

`forward` でインターフェースのメソッド委譲を自動生成します：

```onion
interface Logger {
  def log(message: String): void
  def count(): Int
}

class BasicLogger conforms Logger {
  var n: Int

  public:
    def this { this.n = 0 }
    def log(message: String): void {
      this.n = this.n + 1
      println(message)
    }
    def count(): Int = n
}

class PrefixLogger conforms Logger {
  forward val delegate: Logger

  public:
    def this(delegate: Logger) {
      this.delegate = delegate
    }

    // 独自メソッドを追加
    def logAll(items: String[]): void {
      foreach item: String in items {
        this.delegate.log("[app] " + item)
      }
    }
}
```

`forward` はインターフェースのメソッド（`log`/`count`）を `delegate` メンバーへの委譲として自動実装するので、`PrefixLogger` は独自の振る舞いを足すだけで済みます。

### ジェネリックインターフェースへの委譲

`forward` は非ジェネリックなインターフェースだけでなく、**型引数を持つジェネリックインターフェース**に対しても機能します。`List[String]` のメンバーへ委譲すれば、そのクラスはそのまま `List[String]` として扱えます：

```onion
import {
  java.util.List;
  java.util.ArrayList;
}

class MyList conforms List[String] {
  forward val backing: List[String]

  public:
    def this(xs: List[String]) { backing = xs }
}

def main(args: String[]): void {
  val base: List[String] = new ArrayList[String]()
  base.add("a")
  base.add("b")

  // MyList は List[String] が期待される場所でそのまま使える
  val list: List[String] = new MyList(base)
  list.add("c")
  println("size=" + list.size())   // size=3
  foreach s: String in list {
    println(s)                      // a, b, c
  }
}
```

**ユーザー定義のジェネリックインターフェース**でも同様です。`Container[Int]` のメンバーへ委譲すれば、そのクラスは `Container[Int]` を実装したことになります：

```onion
interface Container[T] {
  def first(): T
  def count(): Int
}

class IntBox conforms Container[Int] {
  public:
    def this {}
    def first(): Int { return 42 }
    def count(): Int { return 3 }
}

class Wrapper conforms Container[Int] {
  forward val inner: Container[Int]

  public:
    def this(c: Container[Int]) { inner = c }
}

def main(args: String[]): void {
  val w: Container[Int] = new Wrapper(new IntBox())
  println("count=" + w.count())   // count=3
  println("first=" + w.first())   // first=42
}
```

## ポリモーフィズム

子クラスのオブジェクトを親型の変数に代入できます：

```onion
class Animal {
  public:
    def speak: String = "Generic sound"
}

class Dog extends Animal {
  public:
    def speak: String = "Woof!"
}

class Cat extends Animal {
  public:
    def speak: String = "Meow!"
}

val animals: Animal[] = new Animal[3]
animals[0] = new Dog
animals[1] = new Cat
animals[2] = new Animal

foreach animal: Animal in animals {
  println(animal.speak())
}
// Woof!
// Meow!
// Generic sound
```

## 抽象クラス

`abstract` で抽象クラスとメソッドを宣言します：

```onion
abstract class Shape {
  public:
    abstract def area(): Double;
}

class Circle extends Shape {
  val radius: Double

  public:
    def this(r: Double) {
      this.radius = r
    }

    def area(): Double = 3.14159 * this.radius * this.radius
}
```

## 継承のベストプラクティス

### 継承よりコンポジションを優先する

可能な場合は委譲を使いましょう：

```onion
interface Logger {
  def log(message: String): void
  def count(): Int
}

// 具象クラス BasicLogger を継承するのではなく…
// class PrefixLogger extends BasicLogger { ... }

// …Logger インターフェースへの委譲を優先します。
class PrefixLogger conforms Logger {
  forward val delegate: Logger

  public:
    def this(delegate: Logger) {
      this.delegate = delegate
    }
}
```

### 階層は浅く保つ

深い継承チェーンは避けましょう：

```text
// 良い例: 浅い階層
Animal
  ├─ Dog
  └─ Cat

// 悪い例: 深い階層
Vehicle
  └─ MotorVehicle
      └─ Car
          └─ Sedan
              └─ LuxurySedan
```

### オーバーライドは一貫性を保つ

メソッドをオーバーライドするときは、親の契約を維持しましょう：

```onion
class Parent {
  public:
    def process(value: Int): Int {
      if value < 0 {
        return 0
      }
      return value * 2
    }
}

class Child extends Parent {
  public:
    def process(value: Int): Int {
      // 親の振る舞いを維持する
      if value < 0 {
        return 0
      }
      return value * 3  // 実装は異なるが契約は同じ
    }
}
```

## 次のステップ

- [Javaとの相互運用](java-interop.md) - Javaクラスの拡張
- [ラムダ式](lambda-expressions.md) - 関数型プログラミング
- [クラスとオブジェクト](classes-and-objects.md) - Records・Enums・演算子オーバーロード
