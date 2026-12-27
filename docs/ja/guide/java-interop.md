# Javaとの相互運用

OnionはJavaとシームレスに連携できます。あらゆるJavaライブラリをOnionから直接使用できます。

## Javaクラスのインポート

`import { }` でJavaクラスをインポートします。エイリアスも使えます：

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
  java.io.File;
  java.lang.Long as JLong;
}

val list: ArrayList[String] = new ArrayList[String]()
val map: HashMap[String, String] = new HashMap[String, String]()
val file: File = new File("data.txt")
val str: String = JLong::toString(42L)
```

インポートなしで完全修飾名を使うこともできます：

```onion
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
```

これはstaticメンバーやメソッドにも使えます。ドット区切りのクラス名に対して `::` で直接呼び出せ、インポートは不要です：

```onion
val m: Int = java.lang.Math::max(3, 7)             // 7
val s: String = java.lang.Integer::toString(255)   // "255"
val mx: Int = java.lang.Integer::MAX_VALUE         // 2147483647
```

基本型のキーワード（`Long`・`Int`・`Double` など）も static レシーバとして使えます。対応するボックス型クラスにマップされます：

```onion
val s: String = Long::toString(42L)     // "42"（java.lang.Long）
val n: Int = Int::parseInt("7")         // 7    （java.lang.Integer）
val mx: Long = Long::MAX_VALUE          // 9223372036854775807
```

**注意：** これは単純なキーワード形式のみで動きます。キーワードで終わる*完全修飾*パス `java.lang.Long::toString(42L)` は構文エラーになります（`Long` セグメントが識別子ではなくキーワードのため）。上記の単純な `Long::` 形式を使うか、エイリアスでインポートしてください：

```onion
import { java.lang.Long as JLong; }

val s: String = JLong::toString(42L)  // "42"
```

## Javaオブジェクトの生成とメソッド呼び出し

`new` でオブジェクトを生成し、メソッドを通常どおり呼び出せます：

```onion
import { java.lang.StringBuilder; }

val result: String = new StringBuilder("Hello")
  .append(" ")
  .append("World")
  .append("!")
  .toString()

println(result)  // "Hello World!"
```

staticメソッドには `::` を使います：

```onion
val random: Double = Math::random()
val sqrt: Double = Math::sqrt(16.0)
val time: Long = System::currentTimeMillis()
val number: Int = JInteger::parseInt("42")
```

### クラスリテラル

`Type::class` は、その型の `java.lang.Class` オブジェクトです。Java の `String.class` にあたります。

```onion
val c: Class[String] = String::class
println(c.getName())                        // "java.lang.String"
println(java.util.ArrayList::class)         // "class java.util.ArrayList"
println(Map.Entry::class.getName())         // "java.util.Map$Entry"
```

- 型は `Class[T]` です。ジェネリッククラスは raw クラス（型引数のないクラス）になります。`List::class` は Java の `List.class` と同じです。
- 配列にも書けます。`Int[]::class` は Java の `int[].class`、`String[]::class` は `String[].class` です。
- ジェネリックなクラスの配列は、型引数なしで作れます。`new Class[0]` の型は `Class[?][]` です。
- 基本型は、そのボックス化クラスを指します。`Int::class` は `java.lang.Integer` です。
  プリミティブのクラス（`int.class`）には `JInteger::TYPE` を使います。
- 値は定数です（`ldc` 命令ひとつ）。実行時にクラス名で検索することはありません。

### staticメソッドのインポート

`Class::method` で特定のstaticメソッドをインポートし、修飾なしで呼べます：

```onion
import { java.lang.Math::max; }

println(max(10, 20))  // 20
```

クラス全体のstaticメンバーをインポートすることもできます：

```onion
import { java.lang.Math }

println(max(10, 20))
println(min(10, 20))
println(abs(-7))
```

型インポートと単一メソッドのstaticインポートを同じブロックで混在させられます：

```onion
import {
  java.util.ArrayList;
  java.lang.Math::abs;
}

val xs = new ArrayList[Int]()
xs.add(abs(-5))
```

## Javaインターフェースの実装

`conforms` でJavaインターフェースを実装します：

```onion
import { java.lang.Runnable; }

class MyTask conforms Runnable {
  val name: String

  public:
    def this(n: String) {
      this.name = n
    }

    def run: void {
      println("Task " + this.name + " is running")
    }
}

val task: MyTask = new MyTask("Background Task")
val thread: Thread = new Thread(task)
thread.start()
```

抽象メソッドが 1 つのインターフェースなら、ラムダで足ります：

```onion
val thread: Thread = new Thread(() -> println("Task is running"))
thread.start()
```

メソッドが複数あるときや Java のクラスを継承するときは、Java の匿名クラスのようにその場で実装できます（[詳しくは](inheritance.md#implementing-on-the-spot)）：

```onion
import { java.util.* }

val recent = new LinkedHashMap[String, Int](16, 0.75f, true) {
  override def removeEldestEntry(e: Map.Entry[String, Int]): Boolean = size() > 2
}
recent["a"] = 1
recent["b"] = 2
recent["c"] = 3
println(recent)   // {b=2, c=3}
```

### null を返し得る結果

Java のメソッドは、null を返し得るかどうかを型に書いていません。実装する側で書けます。

```onion
class Lookup conforms java.util.concurrent.Callable[String] {
public:
  override def call(): String? = System::getenv("EDITOR")
}
```

## Java のライブラリで record を使う

Onion の record は、Java の record です。`isRecord()` は true で、`java.lang.Record` を継承します。
Jackson のように Java の record を扱えるライブラリは、そのまま読み書きできます。

```onion
//> using dep "com.fasterxml.jackson.core:jackson-databind:2.17.2"
import {
  com.fasterxml.jackson.annotation.JsonProperty
  com.fasterxml.jackson.databind.ObjectMapper
}

record User(id: Int, @JsonProperty("full_name") name: String)

val mapper = new ObjectMapper()
println(mapper.writeValueAsString(new User(1, "Ann")))   // {"id":1,"full_name":"Ann"}
println(mapper.readValue("{\"id\":2,\"full_name\":\"Bob\"}", User::class))   // User(id=2, name=Bob)
```

Onion だけで JSON を扱うなら、`derive!(Json)` や `shape` を使えます。ライブラリは要りません。

## アノテーション

アノテーションは、Java と同じように対象の前に書きます。次は JUnit 5 のテストクラスです。

```onion
//> using dep "org.junit.jupiter:junit-jupiter:5.10.2"
import {
  org.junit.jupiter.api.*
  org.junit.jupiter.params.ParameterizedTest
  org.junit.jupiter.params.provider.CsvSource
}

@DisplayName("Strings")
class StringTest {
public:
  def this { }

  @Test
  def isEmpty(): void { Assertions::assertTrue("".isEmpty()) }

  @ParameterizedTest
  @CsvSource(["a, 1", "bb, 2"])
  def lengths(s: String, n: Int): void { Assertions::assertEquals(n, s.length()) }
}
```

- 配列はリストで書きます：`["a, 1", "bb, 2"]`。値が1つなら、角括弧を省けます。
- enum の定数は、名前だけで書けます：`@Retention(RUNTIME)`。
- 自分のアノテーションは `annotation Route(path: String) on METHOD` で宣言します。

書ける場所と値の一覧は、[アノテーションを付ける](../reference/specification.md#using-annotations)にあります。

## Javaクラスの拡張

`extends` でJavaクラスを継承できます：

```onion
import {
  javax.swing.JFrame;
  javax.swing.JButton;
  java.awt.FlowLayout;
}

class MyWindow extends JFrame {
  public:
    def this {
      setTitle("My Window")
      setSize(400, 300)
      setLayout(new FlowLayout())

      val button: JButton = new JButton("Click me")
      add(button)

      setDefaultCloseOperation(JFrame::EXIT_ON_CLOSE)
      setVisible(true)
    }
}

val window: MyWindow = new MyWindow
```

## 型キャスト

`as` 演算子でJavaオブジェクトをキャストします：

```onion
val obj: Object = "Hello"
val str: String = (obj as String)

val list: ArrayList[String] = new ArrayList[String]()
list.add("Item")
val item: String = list.get(0) as String

val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int
```

## よく使うJavaクラス

### String

```onion
val text: String = "Hello, World!"
val upper: String = text.toUpperCase()
val lower: String = text.toLowerCase()
val length: Int = text.length()
val sub: String = text.substring(0, 5)
val contains: Boolean = text.contains("World")
```

### 数値ユーティリティ

```onion
val i: Int = JInteger::parseInt("42")
val l: Long = JLong::parseLong("1234567890")
val max: Int = JInteger::MAX_VALUE
```

### Math

```onion
val abs: Int = Math::abs(-10)
val ceil: Double = Math::ceil(3.14)
val pow: Double = Math::pow(2.0, 3.0)
```

## ファイルI/O

```onion
import {
  java.io.File;
  java.io.FileReader;
  java.io.BufferedReader;
  java.io.IOException;
}

def readFile(filename: String): void {
  try {
    val reader: BufferedReader = new BufferedReader(
      new FileReader(filename)
    )

    var line: String? = null
    while (line = reader.readLine()) != null {
      println(line)
    }

    reader.close()
  } catch e: IOException {
    println("Error reading file: " + e.getMessage())
  }
}
```

なお、Onionには `file"path"` リテラルを使った簡潔なファイル操作もあります：

```onion
val text: String = file"data.txt".text()
val lines: List[String] = file"data.txt".lines()
```

## メソッドハンドル

`MethodHandle` と `VarHandle` の呼び出しには、Java と同じく、その場に書いた型が使われます。
結果の型は `as` で書きます。

```onion
import { java.lang.invoke.* }

val length = MethodHandles::lookup().findVirtual(
  String::class, "length", MethodType::methodType(JInteger::TYPE))
println(length.invokeExact("abcd") as Int)   // 4
```

## Java から Onion を呼び出す

`onionc` は通常のクラスファイルを作ります。`onion.jar` と一緒に、Java のクラスパスに置いてください。

```onion
module shop

record Item(name: String, price: Int = 0)

class Till(val rate: Double = 0.1) {
public:
  def tax(item: Item, count: Int = 1): Double = item.price() * count * rate
}
```

```java
import shop.Item;
import shop.Till;

Till till = new Till();                      // rate は 0.1
till.tax(new Item("tea", 300));              // count は 1
till.tax(new Item("tea", 300), 2);
```

- `module shop` は、Java のパッケージになります。
- **デフォルト引数:** 末尾の既定値ごとに、引数を省いたオーバーロードがクラスファイルに入ります。
  同じ引数のメソッドがあるときと、継承したメソッドを上書きしてしまうときは作りません。
- レコードは `java.lang.Record`、enum は `java.lang.Enum` になります。sealed 型は Java からも sealed です。
- `prices.on` のトップレベル関数は、クラス `pricesMain` の static メソッドになります。

### 1つのプロジェクトで Java と Onion を使う

`src/` の `.on` ファイルの隣に `.java` ファイルを置けます。`onion build`、`run`、`test`、`check`、`package` が両方をコンパイルします。

```
src/
  main.on
  till.on             shop.Price を使う
  shop/Price.java
  shop/Report.java    till.on のクラス Till を使う
```

- どちらの言語からも、もう一方のクラスを使えます。互いに相手を必要とする Java のクラスと Onion のクラスだけは、
  コンパイルできません。間にインターフェースを置いてください。
- JDK が必要です。JRE には Java のコンパイラがありません。

## 次のステップ

- [継承](inheritance.md) - Javaクラスの拡張方法
- [クラスとオブジェクト](classes-and-objects.md) - Onionのクラス設計
- [標準ライブラリ](../reference/stdlib.md) - Onion組み込みのユーティリティ
