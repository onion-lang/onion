# Java 経験者のための Onion

Onion は Java と同じクラスファイルを作り、Java のライブラリを直接呼び出します。この頁では、書き方が
違うところと、戸惑いやすいところを挙げます。

## 同じプログラムを書くと

<!-- onion-example: run -->
```onion
record Order(customer: String, amount: Int)

def totals(orders: List[Order]): Map[String, Int] {
  val result: Map[String, Int] = [:]
  foreach o in orders {
    result[o.customer()] = result.getOrDefault(o.customer(), 0) + o.amount()
  }
  return result
}

val orders = [new Order("ann", 30), new Order("bob", 5), new Order("ann", 12)]
foreach (name, total) in totals(orders) { println("#{name}: #{total}") }
```
<!-- onion-output: stdout -->
```text
ann: 42
bob: 5
```

`public static void main` も、セミコロンも、全体を包むクラスも要りません。`totals.on` に保存して
`onion totals.on` で動かします。

## 書き方の対応

| Java | Onion |
|---|---|
| `final int n = 1;` / `int n = 1;` | `val n = 1` / `var n = 1` |
| `int`, `long`, `boolean` | `Int`, `Long`, `Boolean` |
| `List<String>` | `List[String]` |
| `String[] a = new String[3]` | `val a: String[] = new String[3]` |
| `int add(int a, int b) { return a + b; }` | `def add(a: Int, b: Int): Int = a + b` |
| `if (x > 0) { ... }` | `if x > 0 { ... }` |
| `for (var x : xs) { ... }` | `foreach x in xs { ... }` |
| `switch (v) { case 1 -> ...; default -> ... }` | `v match { case 1 => ... case _ => ... }` |
| `cond ? a : b` | `if cond { a } else { b }` |
| `(Dog) animal` | `animal as Dog` |
| `animal instanceof Dog` | `animal is Dog` |
| `Math.max(1, 2)`, `System.out` | `Math::max(1, 2)`, `System::out` |
| `String.class`, `String[].class` | `String::class`, `String[]::class` |
| 関数としての `String::trim` | `String::trim` |
| `log::add`, `this::add` | `log::add`, `this::add` |
| `ArrayList::new`, `String[]::new` | `ArrayList::new`, `String[]::new` |
| `Named.super.hello()` | `Named.super.hello()` |
| `transient int cache;` | `transient var cache: Int = 0` |
| `"a" + x + "b"` | 同じ。`"a#{x}b"` とも書けます |
| `import java.util.*;` | `import { java.util.* }` |
| `catch (IOException e)` | `catch e: IOException` |
| `try (var in = open()) { ... }` | `try (val in = open()) { ... }` |
| `class A extends B implements C` | `class A extends B conforms C` |

## クラス

<!-- onion-example: run -->
```onion
interface Greeter {
  def greet(name: String): String
}

class Polite(title: String) conforms Greeter {
  val prefix: String = "Dear " + title
  var count: Int = 0
public:
  def greet(name: String): String {
    count += 1
    return "#{prefix} #{name} (#{count})"
  }
  static def formal(): Polite = new Polite("Dr.")
}

val g = Polite::formal()
println(g.greet("Ito"))
println(g.greet("Sato"))
```
<!-- onion-output: stdout -->
```text
Dear Dr. Ito (1)
Dear Dr. Sato (2)
```

- **公開範囲は、メンバごとではなく区画で決めます。** `public:` より後ろはすべて公開です。最初の区画より
  前のメンバは非公開です。
- **クラス名の後ろの引数**がコンストラクタです。別のコンストラクタは `def this(...) { ... }` と書きます。
- **getter を書く必要はありません。** `class Point(val x: Int)` の `x` は公開フィールドになります。
  データを持つだけなら `record` を使います。

## 戸惑いやすいところ

| Java では | Onion では |
|---|---|
| `==` は参照を比べる | `==` は値を比べます。`null` でも安全です。参照を比べるのは `===` です |
| どの参照も `null` になりうる | `null` になりうるのは `String?` だけです。使う前の確認をコンパイラが求めます |
| 検査例外は宣言が必要 | どの例外も、宣言や捕捉を強制されません |
| `[1, 2]` という式はない | 変更できる `List[Int]` です。`["a": 1]` は `Map` です |
| `list.get(0)`, `map.get("a")` | `list[0]`, `map["a"]` |
| `list.stream().map(f).toList()` | `list.map(f)` |
| `if` は処理を選ぶだけ | `if`、`match`、`try` は値にもなります |
| ラムダには `BiFunction` などのインタフェースが要る | `(Int, Int) -> Int` という型もあります |
| `? extends T` | ワイルドカードはありません。`List[Dog]` は `List[Animal]` ではありません |

<!-- onion-example: run -->
```onion
def lookup(id: Int): String? = if id == 1 { "ann" } else { null }

val name = lookup(2)
println(name ?: "nobody")            // a default
println(name?.length() ?: 0)         // a call only when it is there

val found = lookup(1)
if found != null { println(found.toUpperCase()) }   // found is a String in here

val words = ["pear", "fig", "apple"]
println(words.filter { w -> w.length > 3 }.map(String::toUpperCase).sorted())
```
<!-- onion-output: stdout -->
```text
nobody
0
ANN
[APPLE, PEAR]
```

`null` になりえないものとして `name` を使うと、コンパイルエラーです。

<!-- onion-example: reject code=E0070 -->
```onion
def lookup(id: Int): String? = if id == 1 { "ann" } else { null }
val name: String = lookup(2)
```

## Java のライブラリを使う

ライブラリを指定し、クラスを import して呼び出します。ラッパーは要りません。

<!-- onion-example: run -->
```onion
import {
  java.time.LocalDate
  java.util.concurrent.Executors
}

println(LocalDate::of(2026, 1, 31).plusMonths(1L))

val pool = Executors::newFixedThreadPool(2)
val answer = pool.submit(() -> 6 * 7)     // a lambda is a Callable where Java wants one
println(answer.get())
pool.shutdown()
```
<!-- onion-output: stdout -->
```text
2026-02-28
42
```

Java のメソッドの戻り値が `null` になるかどうかを、Onion は知りません。Java と同じように、そのまま使えます。
`null` がありうると分かっているときは、`?` の付いた型を書いてください。

## 道具の対応

| 使ってきたもの | Onion では |
|---|---|
| `javac`, `java` | `onionc`, `onion` |
| Maven や Gradle | `onion.toml` と `onion build`、`onion test`、`onion package` |
| `mvn dependency:tree`、ロック用プラグイン | `onion.lock`。ビルドが書きます |
| JUnit | `onion.test.FunSuite`。[テスト](testing.md)を参照 |
| IDE | [言語サーバー](../tools/language-server.md) |
| デバッガ | JVM のデバッガ。[デバッグ](debugging.md)を参照 |

## 次のステップ

- [Null安全](null-safety.md)と[クラスとオブジェクト](classes-and-objects.md)
- [Shape](shapes.md) - JSON、ログ、設定をレコードに読み込む
- [Javaとの相互運用](java-interop.md)
