<!-- en: 1b80019c20 -->
# Hızlı Başlangıç

Bu kılavuz, kısa sürede üretken olmanız için Onion'ın temel özelliklerini anlatır.

<!-- en: 60cd8713c2 -->
## Değişkenler ve Tipler

Onion statik tiplidir. Yerel `val` / `var` bildirimleri bir tip bildirimi içerebilir; başlangıç değeri varsa bu atlanabilir:

```onion
// Type annotation
val name: String = "Alice"
val age: Int = 30
val price: Double = 19.99

// Type inference (local only)
val count = 42         // Inferred as Int
var greeting = "Hello" // Inferred as String
```

<!-- en: a4f7c290de -->
## Denetim Akışı

<!-- en: f5f0d312b7 -->
### If-Else

```onion
val x: Int = 10

if x > 5 {
  println("x is greater than 5")
} else {
  println("x is 5 or less")
}
```

<!-- en: 5a5f1ae0bd -->
### While Döngüsü

```onion
var i: Int = 0
while i < 5 {
  println(i)
  i = i + 1
}
```

<!-- en: 387dcc6b5a -->
### For Döngüsü

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println("Count: " + i)
}
```

<!-- en: e8f96be3f1 -->
### Foreach Döngüsü

```onion
val names: java.util.List[String] = ["Alice", "Bob", "Charlie"]
foreach name: String in names {
  println("Hello, " + name)
}
```

<!-- en: 8ad39685c3 -->
### Match (Desen Eşleştirme)

```onion
val score: Int = 85

score match {
  case 90..100 =>
    println("Grade: A")
  case 80..<90 =>
    println("Grade: B")
  case 70..<80 =>
    println("Grade: C")
  case _ =>
    println("Grade: F")
}
```

<!-- en: 98c1a37df1 -->
## Fonksiyonlar

<!-- en: 5551b8c5bd -->
### Temel Fonksiyon

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("World")
println(message)
```

<!-- en: ef684bfe77 -->
### Lambda İfadeleri

```onion
// Lambda syntax: (params) -> { body }
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val result: Int = add(5, 3)  // 8
println(result)
```

<!-- en: 6700d53fb5 -->
### Birden Çok Parametreli Fonksiyon

```onion
def multiply(a: Int, b: Int): Int = a * b

println(multiply(6, 7))  // 42
```

<!-- en: 6985cd4223 -->
## Listeler ve Map'ler

```onion
val colors = ["red", "green", "blue"]
val ages = ["alice": 30, "bob": 25]

println(colors[0])        // "red"
println(colors.size)      // 3
println(ages["alice"])    // 30

foreach color: String in colors {
  println(color)
}
```

İşlem hatları yerleşiktir, bu yüzden nadiren indekse ihtiyaç duyarsınız:

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

Standart kütüphane liste alır ve liste döndürür. Diziler, `main(args: String[])` ve `byte[]` gibi, Java ile konuşmak için vardır; listenin `.size` kullandığı yerde dizi `.length` kullanır.

<!-- en: 42b1456afd -->
## Sınıflar ve Nesneler

<!-- en: 68d284783b -->
### Temel Sınıf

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

val person: Person = new Person("Alice", 30)
println(person.greet)
```

Önemli noktalar:
- Alanlara `this.field` ile erişilir
- Üyeler varsayılan olarak özeldir
- Herkese açık üyeler için `public:` kullanın
- `def this` bir kurucu bildirir

<!-- en: 7f72ddf620 -->
### Kalıtım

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

// `forward` auto-implements the Logger interface by delegating to `delegate`.
class PrefixLogger conforms Logger {
  forward val delegate: Logger

  public:
    def this(delegate: Logger) {
      this.delegate = delegate
    }
}
```

Sözdizimi:
- `class Child extends Parent` - bir sınıfı genişletir
- `class Impl conforms Interface` - bir arayüzü gerçekleştirir
- `class Multi extends Parent conforms Interface` - ikisi birden
- `forward val m: Interface` - işi `m` nesnesine devrederek `Interface` arayüzünü otomatik gerçekleştirir

<!-- en: b5ca04976f -->
## Java ile Birlikte Çalışma

Onion, Java kütüphanelerini sorunsuzca kullanır:

```onion
import {
  java.io.File;
  javax.swing.JFrame;
  javax.swing.JButton;
}

val frame: JFrame = new JFrame("My Window")
frame.setSize(400, 300)
frame.setVisible(true)

val file: File = new File("data.txt")
if file.exists {
  println("File exists!")
}
```

<!-- en: a67cc138b0 -->
### Sık Kullanılan Java Sınıfları

```onion
// Math operations
val random: Double = Math::random()
val sqrt: Double = Math::sqrt(16.0)

// String operations
val upper: String = "hello".toUpperCase()
val length: Int = "hello".length

// Parsing
val num: Int = JInteger::parseInt("42")
```

<!-- en: d45c27e5f4 -->
## İstisna Yönetimi

```onion
try {
  val value: Int = JInteger::parseInt("not a number")
  println(value)
} catch e: NumberFormatException {
  println("Invalid number format: " + e.getMessage)
}
```

<!-- en: 7d8adcd05c -->
## Tip Dönüşümü

Tip dönüşümü için `as` anahtar sözcüğünü kullanın. Ardından metot çağıracaksanız parantez kullanın:

```onion
val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int

val obj: Object = "Hello"
val str: String = obj as String

// When chaining method calls, parentheses are required
val btn: Object = getButton()
val text: String = (btn as JButton).getText()
```

<!-- en: c3a530ad0a -->
## Modül Sistemi

```onion
// Import Java classes
import {
  java.util.ArrayList;
  java.util.HashMap;
  java.io.File;
}

// Use fully qualified names without import
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
```

<!-- en: c148b716b0 -->
## Shape'ler: dağınık verileri okumak

Onion'ın yukarıdaki dillere benzemeyen kısmı budur. Bir `shape` yan tümcesi, metin ile record'un nasıl eşleştiğini anlatır ve iki yön de bu tek tanımdan gelir:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
  shape doc  = json
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

Okuma bir `Outcome` döndürür: bir değer ya da değer olmamasının **her** nedeni:

```onion
val o = Pt::text().parse("3,x")
if o.isOk() { println(o.get().x()) }
else        { println(o.describe()) }
// <input>:1: : expected match of /(-?\d+),(-?\d+)/, found 3,x
```

Bir başarısızlık nereden geldiğini ve ne beklediğini bilir. `null` bunların hiçbirini söyleyemez.

Çok sayıda satır okunurken, başarısız olanlar atılmaz, saklanır:

```onion
val each = file"points.txt".eachLine(Pt::text())
println(Outcome::values(each).size + " read, " + Outcome::defects(each).size + " not")
```

Yukarıdaki `ensures result` bir yorum değildir. Derleyici, derleme sırasında `roundtrip` fonksiyonunu örnek değerlerle çalıştırır ve false yanıtı bir derleme hatasıdır. Bkz. [Shape kılavuzu](../guide/shapes.md).

<!-- en: 3985b147e9 -->
## Sonraki Adımlar

- [Shape'ler](../guide/shapes.md) - Farklı olan kısım: sınırlar, `Outcome`, tersine çevrilebilirlik
- [Dil Kılavuzu](../guide/overview.md) - Dil özelliklerini derinlemesine öğrenin
- [Örnekler](../examples/overview.md) - Daha fazla eksiksiz örnek program
- [Araç Başvurusu](../tools/compiler.md) - Derleyici seçeneklerini öğrenin
