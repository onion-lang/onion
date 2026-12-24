<!-- en: e8ec7d6bd8 -->
# Lambda İfadeleri

Lambda ifadeleri, Onion'da adsız fonksiyon oluşturmanın kısa bir yoludur.

<!-- en: db4ac7975e -->
## Lambda Sözdizimi

Lambda'lar `(parameters) -> body` biçiminde yazılır; gövde bir ifade veya bloktur:

```onion
// Expression body
val double = (x: Int) -> x * 2

// Bare single parameter (type inferred from the expected function type)
val triple: Int -> Int = x -> x * 3

// Multiple parameters
val add = (a: Int, b: Int) -> a + b

// Block body for multiple statements
val greet: () -> String = () -> { println("Hello!"); return "done"; }
```

<!-- en: 495dc7635d -->
### Sondaki Lambda'lar

Bir çağrının son argümanı lambda ise çağrıdan sonra süslü parantezli blok olarak gelebilir. Parametreler, parantezlerin içinde `->`'dan önce yazılır; parametresiz bir lambda ok işareti istemez: bloğun son ifadesi onun değeridir. Bu; örnek, statik ve nitelenmemiş çağrılarda, arada argüman listesi olsa da olmasa da çalışır:

```onion
list.map { x -> x * 2 }
list.fold(0) { acc, x -> acc + x }
val f: Future[Int] = Future::async { compute() }
val g: Future[Int] = Future::async { -> compute() }   // same, with an explicit arrow
Timing::measure("step") { expensiveOperation() }
```

Lambda'dan önce, varsayılan değeri olan parametreler atlanabilir ve ondan önceki argümanlar adlandırılabilir:

```onion
def retry(times: Int, wait: Int = 100, body: () -> Int): Int = body()

retry(3) { 5 }               // retry(3, body = () -> 5)
retry(times = 3) { 5 }
```

Argümanları yazıldıkları sırayla alan bir aşırı yükleme önceliklidir.

Record, `Map.Entry`, liste veya dizi olan bir parametre yerinde parçalanabilir. Parantezler parçaları gösterir, `_` birini yok sayar:

```onion
val prices = ["tea", "milk"].zip([300, 200])
println(prices.map { (name, yen) -> "#{name}: #{yen}" })       // [tea: 300, milk: 200]
println(prices.fold(0) { total, (_, yen) -> total + yen })     // 500
```

- `{ (a, b) -> ... }` iki parçalı **tek** bir değer alır. `{ a, b -> ... }` ise bir map'in kendi metotlarının verdiği gibi **iki** değer alır: `ages.filter { name, age -> age > 20 }`.
- Biri gerekirken diğerini kullanmak, doğru biçimi gösteren bir ipucuyla E0101'dir.

Koşul konumunda (`if`, `while` ve `do ... while` koşulu, `foreach ... in` koleksiyonu, `match`'in değeri, `for` başlığı) tek başına `{` deyim bloğudur; yani `if flag { ... }` ve `foreach x in xs { ... }` her zamanki anlamlarını korur. Orada yalnızca oklu biçim lambda'dır; koşul içinde oksuz bir lambda geçirmek için çağrıyı parantez içine alın:

```onion
if xs.any { x -> x > 0 } { println("positive") }   // arrow form: a lambda
if (once { 1 }) == 1 { println("one") }             // parenthesized: a lambda
if ready { println("go") }                          // block of the if
```

Argüman listesinde veya değer beklenen başka bir yerde, süslü parantezli lambda ok işareti ister. `{ -> body }` orada parametresiz bir lambda'dır; bu yüzden iki lambda alan bir çağrı ikisi için de süslü parantez kullanabilir. Ok olmadan `{ "c" }` lambda değil, değeri `"c"` olan bir bloktur:

```onion
opt.fold({ -> "none" }, { s -> s.toUpperCase() })
val h: () -> Int = { -> 7 }
twice({ "c" })     // E0005: the argument is the String "c"
```

<!-- en: 3046f6048b -->
## Tip Çıkarımı

Hedef fonksiyon tipi biliniyorsa parametre tipleri yazılmayabilir:

```onion
val add: (Int, Int) -> Int = (x, y) -> { return x + y; }
```

Lambda'nın açık bir fonksiyon tipi yoksa dönüş tipi gövdesinden çıkarılır:

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

Hedef fonksiyon tipi yoksa parametre tipleri açıkça yazılmalıdır.

Lambda, parametre tiplerini nerede olurlarsa olsunlar diğer argümanlardan da alır:

```onion
def check[T](test: T -> Boolean, make: () -> T): Boolean = test.call(make.call())
def chain[T, U](x: T, f: T -> U, g: U -> Boolean): Boolean = g.call(f.call(x))

check((n) -> n > 2) { 3 }                  // `make` gives an Int, so `n` is an Int
chain(3, (x) -> "n" + x) { s -> s.length() == 2 }   // `f` gives a String, so `s` is a String
```

Argümanlar yine yazıldıkları sırayla çalışır.

<!-- en: 9386a1368a -->
## Lambda'ları Çağırma

Fonksiyon değerleri doğrudan fonksiyon çağrısı sözdizimiyle çağrılır:

```onion
val double = (x: Int) -> x * 2
println(double(21))   // 42
```

Arka planda bir fonksiyon değeri, tek metodu `call` olan `onion.Function0` .. `onion.Function10` arayüzlerinden birini gerçekleştiren bir nesnedir; `double(21)`, `double.call(21)` olarak derlenir. Java kodu onu bu adla çağırır.

Fonksiyon olan her değer, `(` aynı satırda olmak üzere aynı biçimde çağrılır:

```onion
def adder(n: Int): Int -> Int = x -> x + n
val steps: List[Int -> Int] = [adder(1), adder(10)]

println(adder(1)(2))             // 3
println(steps[1](5))             // 15
println(((x: Int) -> x * x)(7))  // 49
```

Fonksiyon tutan bir alan da öyle. O adı taşıyan bir metot veya uzantı metodu önceliklidir:

```onion
class Rule(val check: Int -> Boolean) { }

val even = new Rule(n -> n % 2 == 0)
println(even.check(4))           // true
```

<!-- en: dce76680e1 -->
## Fonksiyon Tipleri

Lambda'ların tipi ok sözdizimi `(A, B) -> R` ile yazılabilir. Tek parametrede parantez isteğe bağlıdır (`A -> R`):

```onion
// Function with 0 parameters
val func0: () -> Int = () -> { return 42; }
val value: Int = func0()

// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }
val doubled: Int = func1(10)

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val sum: Int = func2(3, 7)
```

Fonksiyon tipi parantez içine alınabilir. `(Int -> Int)`, `Int -> Int` demektir ve `as`'ten sonra daha iyi okunur:

```onion
val stored: Object = (x: Int) -> x * 2
val twice = stored as (Int -> Int)
println(twice(21))   // 42
```

<!-- en: bd66163707 -->
### Değer Döndürmeyen Fonksiyonlar

Yalnızca yan etkisi için yazılan lambda'larda dönüş tipi `void` veya `Unit` yazılabilir. Çalışma sırasında bunlar `Object`'e silinir, bu yüzden lambda gövdesi `null` döndürür:

```onion
def repeat(n: Int, block: () -> Unit): void {
  for var i: Int = 0; i < n; i = i + 1 {
    block()
  }
}

repeat(3, () -> { println("tick") })
```

Böyle bir lambda'nın değerini kimse almaz; bu yüzden sondaki bir `try`, `if` veya `match`'in dalları ortak bir tip istemez. Metodu `void` döndüren bir Java arayüzü için de aynısı geçerlidir:

```onion
repeat(1) { try { Integer::parseInt("x") } catch e: Exception { println("not a number") } }
```

Sonucun kullanıldığı yerde her dal yine bir değer vermelidir (`E0000`).

<!-- en: c9a26fadc8 -->
## Fonksiyon veya Metot Geçirme

Fonksiyon beklenen yerde adı yeterlidir:

```onion
def twice(n: Int): Int = n * 2

println([1, 2].map(twice))        // [2, 4]
val f: Int -> Int = twice
[1, 2].forEach(println)
```

Ad; bu dosyanın, başka bir dosyanın veya içe aktarılan bir kütüphanenin fonksiyonu, içinde bulunduğunuz sınıfın metodu veya içe aktardığınız statik bir metot olabilir. Aynı adlı bir değişken önceliklidir.

Başka bir sınıfın metodu için `Type::method` yazın:

```onion
val nums = ["1", "2"].map(Json::parse)       // s -> Json::parse(s)
val names = [" a ", "b "].map(String::trim)  // (s: String) -> s.trim()
["x", "y"].forEach(IO::println)
val larger: (Int, Int) -> Int = Math::max
```

- Statik metot, fonksiyonun argümanlarını alır. Örnek metodu ise önce alıcısını alır.
- Ad her iki türde de varsa statik metot seçilir.
- Çağrı argümanı olarak, en az parametreli aşırı yükleme kullanılır. Başka biri için lambda yazın.
- Statik bir alan veya argümansız değer döndüren bir fonksiyon yine o değerdir.
- `val f = String::trim` E0004, `val f = twice` E0002'dir; çünkü hangi fonksiyon tipinin kastedildiğini söyleyen bir şey yoktur.

<!-- en: 8a805bdc18 -->
## Java Fonksiyonel Arayüzleri (SAM Dönüşümü)

Lambda'lar, tek soyut metodu olan her Java arayüzüne dönüşür:

```onion
val r: Runnable = () -> println("ran")
new Thread(r).start()

val cmp: Comparator[Integer] = (a, b) -> (b as Int) - (a as Int)
Collections::sort(xs, cmp)

// Argument position works too
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 7d154db864 -->
### İlkel Tip Argümanları

Onion, ilkel tip argümanlarını jenerik arayüz düzeyinde kutular; bu yüzden `Comparator[Int]` içeride `Comparator[Integer]` olarak temsil edilir. Lambda parametrelerini yine ilkel tipleriyle yazabilirsiniz:

```onion
import { java.util.Comparator }

val cmp: Comparator[Int] = (a: Int, b: Int) -> a - b
Collections::sort(xs, cmp)

// The same lambda can be written directly at argument position.
Collections::sort(xs, (a: Int, b: Int) -> a - b)
```

Derleyici, ilkel parametre tiplerini kutulanmış arayüz imzasıyla eşleştirir ve gerekli köprü metodunu kendiliğinden üretir. Bu, ilkel dönüş tiplerinde de çalışır:

```onion
import { java.util.function.Supplier }

val s: Supplier[Int] = () -> 42
```

<!-- en: c2cb8346fe -->
## Kapanışlar

Lambda'lar çevreleyen kapsamın değişkenlerini yakalayabilir:

<!-- en: c509e36649 -->
### Basit Kapanış

```onion
val multiplier: Int = 10
val multiply: (Int) -> Int = (x: Int) -> { return x * multiplier; }

println(multiply(5))  // 50
```

<!-- en: 4b554d65fb -->
### Değiştiren Kapanışlar

Kapanışlar, yakaladıkları değişkenleri değiştirebilir:

```onion
var count: Int = 0
val increment: () -> Int = () -> {
  count = count + 1
  return count;
}

println(increment())  // 1
println(increment())  // 2
println(increment())  // 3
```

<!-- en: 4521bfba4a -->
### Sayaç Fabrikası

```onion
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1
    return count;
  };
}

val counter1: () -> Int = makeCounter()
val counter2: () -> Int = makeCounter()

println(counter1())  // 1
println(counter1())  // 2
println(counter2())  // 1
println(counter1())  // 3
```

<!-- en: 3563a451d1 -->
## Yüksek Mertebeden Fonksiyonlar

Parametre olarak lambda alan fonksiyonlar:

<!-- en: 6310b98a8f -->
### Filter Fonksiyonu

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
  "INFO: Processing data",
  "ERROR: Timeout"
]

val isError: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

val errors: List[String] = filter(lines, isError)
foreach error: String in errors {
  println(error)
}
// Output:
// ERROR: Connection failed
// ERROR: Timeout
```

<!-- en: f46926caa9 -->
### Map Fonksiyonu

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def map(items: List[String], transform: (String) -> String): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach item: String in items {
    result << transform(item)
  }

  return result
}

val words: List[String] = ["hello", "world", "onion"]
val toUpper: (String) -> String = (s: String) -> { return s.toUpperCase(); }

val upper: List[String] = map(words, toUpper)
foreach word: String in upper {
  println(word)
}
// Output:
// HELLO
// WORLD
// ONION
```

<!-- en: a80322774b -->
### Reduce Fonksiyonu

```onion
import { java.util.List; }

def reduce(items: List[Int], operation: (Int, Int) -> Int, initial: Int): Int {
  var accumulator: Int = initial

  foreach item: Int in items {
    accumulator = operation(accumulator, item)
  }

  return accumulator
}

val numbers: List[Int] = [1, 2, 3, 4, 5]
val sum: (Int, Int) -> Int = (acc: Int, n: Int) -> { return acc + n; }

val total: Int = reduce(numbers, sum, 0)
println(total)  // 15
```

<!-- en: f818a3ffba -->
## Uygulamalı Örnekler

<!-- en: 8231e5035b -->
### Satır Süzme

```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

def filterFile(filename: String, predicate: (String) -> Boolean): void {
  val reader: BufferedReader = new BufferedReader(
    new FileReader(filename)
  )

  var line: String? = null
  while (line = reader.readLine()) != null {
    if predicate(line) {
      println(line)
    }
  }

  reader.close()
}

// Filter lines starting with ERROR
val errorFilter: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

filterFile("logfile.txt", errorFilter)
```

<!-- en: 840ee27c53 -->
### Özel Sıralama Karşılaştırıcısı

```onion
import {
  java.util.ArrayList;
  java.util.Collections;
  java.util.Comparator;
}

class LambdaComparator conforms Comparator[Object] {
  val compareFunc: (Object, Object) -> Int

  public:
    def this(func: (Object, Object) -> Int) {
      this.compareFunc = func
    }

    def compare(a: Object, b: Object): Int = compareFunc(a, b)
}

val list: ArrayList[String] = new ArrayList[String]()
list << "banana"
list << "apple"
list << "cherry"

val alphabetical: (Object, Object) -> Int = (a: Object, b: Object) -> {
  val s1: String = (a as String)
  val s2: String = (b as String)
  return s1.compareTo(s2);
}

val comparator: LambdaComparator = new LambdaComparator(alphabetical)
Collections::sort(list, comparator)

foreach item: Object in list {
  println((item as String))
}
// Output:
// apple
// banana
// cherry
```

<!-- en: fa8e633f5d -->
### Olay İşleyicileri

```onion
import {
  javax.swing.JButton;
  java.awt.event.ActionListener;
  java.awt.event.ActionEvent;
}

class LambdaActionListener conforms ActionListener {
  val handler: (ActionEvent) -> Int

  public:
    def this(h: (ActionEvent) -> Int) {
      this.handler = h
    }

    def actionPerformed(event: ActionEvent): void {
      handler(event)
    }
}

val button: JButton = new JButton("Click me")

val onClick: (ActionEvent) -> Int = (event: ActionEvent) -> {
  println("Button was clicked!")
  return 0
}

val listener: LambdaActionListener = new LambdaActionListener(onClick)
button.addActionListener(listener)
```

<!-- en: b570f1fa73 -->
## Lambda'larda İyi Uygulamalar

<!-- en: 297e99483a -->
### Lambda'ları Kısa Tutun

```onion
// Good: Simple, focused lambda
val isEven: (Int) -> Boolean = (n: Int) -> { return n % 2 == 0; }

// Bad: Complex lambda (use named function instead)
val complex: (Int) -> Int = (n: Int) -> {
  val temp: Int = n * 2
  val result: Int = temp + 10
  if result > 100 {
    return result / 2;
  } else {
    return result * 3;
  }
}
```

<!-- en: b37fd52d7f -->
### Açıklayıcı Değişken Adları Kullanın

```onion
// Good
val filterErrors: (String) -> Boolean = (logLine: String) -> { return logLine.startsWith("ERROR"); }

// Bad
val f: (String) -> Boolean = (x: String) -> { return x.startsWith("ERROR"); }
```

<!-- en: fb012a786b -->
### Mümkün Olduğunda Yan Etkilerden Kaçının

```onion
// Good: Pure function
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

// Less ideal: Side effect
var count: Int = 0
val incrementCounter: () -> Int = () -> {
  count = count + 1  // Modifies external state
  return count
}
```

<!-- en: 8968c2b685 -->
## Sonraki Adımlar

- [Fonksiyonlar](functions.md) - Adlı fonksiyonlar ve metotlar
- [Sınıflar ve Nesneler](classes-and-objects.md) - Nesne yönelimli programlama
- [Örnekler](../examples/functional.md) - Fonksiyonel programlama örnekleri
