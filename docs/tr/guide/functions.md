<!-- en: 6904097b73 -->
# Fonksiyonlar

Onion'daki fonksiyonlar, yeniden kullanılabilir kodu bir araya toplamanızı sağlar. Onion hem adlı fonksiyonları (metotları) hem adsız fonksiyonları (lambda'ları) destekler.

<!-- en: 9d24e45942 -->
## Fonksiyon Tanımları

<!-- en: 2de40987e8 -->
### Temel Fonksiyon

Fonksiyonları `def` anahtar sözcüğüyle tanımlayın:

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("Alice")
println(message)  // "Hello, Alice!"
```

<!-- en: dcbbbac98e -->
### Birden Çok Parametreli Fonksiyon

```onion
def add(a: Int, b: Int): Int = a + b

val sum: Int = add(5, 3)
println(sum)  // 8
```

Uzun bir parametre listesi satırlara bölünebilir: `(` sonrasında, `,` sonrasında ve `)` öncesinde.

```onion
def volume(
  width: Int,
  height: Int,
  depth: Int
): Int = width * height * depth

println(volume(2, 3, 4))  // 24
```

<!-- en: 00409adc3c -->
### Parametresiz Fonksiyon

```onion
def getCurrentTime: String = "#{System::currentTimeMillis()}"

println(getCurrentTime())
```

<!-- en: 27000ce52e -->
### Değer Döndürmeyen Fonksiyon

Değer döndürmeyen bir fonksiyonun dönüş tipi `void`'dir:

```onion
def printMessage(msg: String): void {
  println("Message: " + msg)
}

printMessage("Hello")
```

<!-- en: adf6d2eb25 -->
### Varsayılan Parametre Değerleri ve Adlı Argümanlar

Parametreler varsayılan değer bildirebilir; çağıran yer bunları yazmayabilir veya argümanları adıyla (herhangi bir sırada) verebilir. İkisi de metotlarda ve kurucularda çalışır:

```onion
def greet(name: String, greeting: String = "Hello"): String {
  return greeting + ", " + name
}

greet("kota")                  // Hello, kota
greet("kota", "Yo")            // Yo, kota
greet(greeting = "Hi", name = "kota")
```

Varsayılan değer, bir argüman her atlandığında çağrılan metodun içinde hesaplanır. Şunları kullanabilir:
- kendisinden önce bildirilen parametreleri: `def range(from: Int, to: Int = from + 10)`
- özel olanlar dahil alıcının alanlarını ve metotlarını: `def f(n: Int, m: Int = this.limit)`

Kendi parametresini veya daha sonraki birini adlandıran varsayılan değer `E0002`'dir.

Varsayılan değer, nesnenin çalışma anındaki sınıfına değil, çağrının derleme sırasında çözüldüğü metoda aittir:

```onion
class A {
public:
  def this {}
  def f(n: Int = 5): Int = n
}
class B extends A {
public:
  def this {}
  override def f(n: Int = 9): Int = n * 100
}

val b = new B()
val a: A = b
a.f()   // 500: A's default (5), then B's f
b.f()   // 900: B's default (9)
```

Alt sınıftaki aynı adlı bir metot, miras alınan varsayılan değerin yerini hiçbir zaman almaz.

<!-- en: 8d2888d715 -->
### Değişken Sayıda Argüman

Sondaki bir `Type...` parametresi fazladan argümanları bir dizide toplar; doğrudan bir dizi vermek de olur:

```onion
def join(parts: String...): String {
  var r = ""
  foreach p: String in parts { r = r + p }
  return r
}

join("a", "b", "c")   // "abc"
join(existingArray)   // array passes through
```

Değişken sayıda argüman konumundaki bir lambda, her yerde olduğu gibi öğe tipine dönüşür:

```onion
def runAll(tasks: Runnable...): void {
  foreach t: Runnable in tasks { t.run() }
}

runAll(() -> println("first"), () -> println("second"))
```

<!-- en: 209b493212 -->
### Uzantı Metotları

`extension` blokları, Java sınıfları dahil var olan tiplere, çağrı yerinde statik olarak çözülen metotlar ekler:

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}

println("hello".shout())   // HELLO!
```

Bir blok kendi tip parametrelerini anahtar sözcükten sonra bildirir. Bunlar alıcı tipinde ve her metotta geçerlidir; bir çağrı onları alıcıdan çıkarır:

```onion
extension[K, V] Map[K, V] {
  def firstKey(): K? {
    foreach e in this.entrySet() { return e.getKey() }
    return null
  }
}

val ages: Map[String, Int] = ["ann": 31]
val name: String? = ages.firstKey()   // K is String
```

- Sınır, sınıftaki gibi yazılır: `extension[T extends Comparable[T]] List[T]`.
- Bir metot kendi parametrelerini ekleyebilir: `def pairWith[U](u: U): Map[T, U]`.
- `extension List[Int]` yanında `extension[T] List[T]`, `List[Int]` üzerindeki bir çağrıyı belirsiz kılar (E0006); yanında `extension List` bulunması da öyle.
- Bir kütüphanenin uzantıları modülüyle gelir: `import { geo.text.* }`. Bir projenin testleri, `src/` bir modül bildirmediği sürece `src/`'dekileri içe aktarmadan görür.

Şu uzantı metotları Onion ile birlikte gelir ve içe aktarma gerektirmez. Onion ile yazılmışlardır (`src/main/onion/onion/prelude/Prelude.on`):

| Çağrı | Sonuç |
|---|---|
| `(0..<10).step(3)` | `[0, 3, 6, 9]`: bir aralığın her n'inci değeri |
| `Map[K, V]` üzerinde `m.toList` | map'in sırasıyla `List[Map.Entry[K, V]]` |
| `Int[]`, `Double[]`, ... üzerinde `arr.toList` | `List[Int]`, `List[Double]`, ... |
| `Map[K, V]` üzerinde `m.mapValues { ... }`, `m.filter { k, v -> ... }`, ... | bkz. [Map Metotları](../reference/stdlib.md#map-methods) |
| `List[T]` üzerinde `xs.groupBy { ... }`, `xs.countBy { ... }` | her anahtardan öğelerine veya öğe sayısına bir `Map` |
| `Set[T]` üzerinde `a.union(b)`, `a.filter { ... }`, ... | bkz. [Set Metotları](../reference/stdlib.md#set-methods) |
| `Iterable[T]` üzerinde `(1..5).map { ... }`, `it.foldl(0) { acc, x -> ... }`, ... | bkz. [Iterable Metotları](../reference/stdlib.md#iterable-methods) |

Aynı adlı kendi `extension`'ınız bunlara göre önceliklidir.

<!-- en: 7473bfa133 -->
## Return Deyimleri

<!-- en: 5500bc572e -->
### Açık Return

Bir fonksiyondan erken çıkmak için `return` kullanın:

```onion
def max(a: Int, b: Int): Int {
  if a > b {
    return a
  }
  return b
}
```

<!-- en: a8303a19c0 -->
### İfade Gövdesi

Kısa fonksiyonlarda `=` ile yazılan ifade gövdesini yeğleyin:

```onion
def square(x: Int): Int = x * x
```

<!-- en: 140bbbf7d8 -->
## Yerel Fonksiyonlar

Bir metodun veya herhangi bir bloğun içindeki `def`, yalnızca o bloğun gördüğü bir fonksiyon bildirir:

```onion
def total(xs: List[Int]): Int {
  var sum = 0
  def add(x: Int): void { sum += x }
  def fact(k: Int): Int {
    if k <= 1 { return 1 }
    return k * fact(k - 1)
  }
  foreach x in xs { add(fact(x)) }
  return sum
}
```

- Çevresindeki yerel değişkenleri okur ve onlara atama yapar (yukarıdaki `sum`).
- Kendini çağırabilir. Bildirildiği yerden bloğun sonuna kadar görünür.
- Hemen art arda bildirilen fonksiyonlar birbirini herhangi bir sırada çağırabilir ([örnek](#local-functions-that-call-each-other)).
- Bloğun içinde aynı adlı her fonksiyonu veya metodu gizler. Kabul edemeyeceği argümanlar derleme hatasıdır; dıştaki fonksiyon denenmez.
- Bir fonksiyon değeridir, bu yüzden aktarılabilir: `val f: (Int) -> Int = fact`.
- Parametre olmasa da parantezler zorunludur: `def now(): Long = ...`.
- Son parametrelerinin varsayılan değeri olabilir: `def log(text: String, level: Int = 1): void { ... }`. Varsayılan değer, onu atlayan her çağrıda hesaplanır.
- Argümanları adla değil, sırayla verilir. Değişken sayıda argüman ve tip parametresi almaz, ama çevreleyen metodun tip parametreleri kullanılabilir.
- Dönüş konumunda kendini çağırmak, metotta olduğu gibi [bir döngüdür](#tail-recursion): yığını büyütmez.

<!-- en: da65e290b9 -->
### Birbirini çağıran yerel fonksiyonlar

`sum`, kendisinden sonra bildirilen `atom`'u çağırır:

```onion
def value(s: String): Int {
  var at = 0
  def sum(): Int {
    var n = atom()
    while at < s.length() && s[at] == '+' { at++; n += atom() }
    return n
  }
  def atom(): Int {
    if s[at] == '(' { at++; val n = sum(); at++; return n }
    at++
    return s[at - 1] - '0'
  }
  return sum()
}

println(value("1+(2+3)+4"))   // 10
```

Bu, hemen art arda bildirilen fonksiyonlarda çalışır. Araya giren başka bir deyim, örneğin bir `val`, grubu bitirir: üstteki bir fonksiyon alttakini görmez.

<!-- en: d0b7621d36 -->
## Lambda İfadeleri

<!-- en: f7478270b5 -->
### Lambda Sözdizimi

Adsız fonksiyonlar `(params) -> { body }` sözdizimini kullanır. Bir fonksiyon değerini her fonksiyon gibi `f(args)` ile çağırın:

```onion
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

val result: Int = double(5)  // 10
```

Hedef fonksiyon tipi biliniyorsa parametre tipleri yazılmayabilir:

```onion
val double: (Int) -> Int = (x) -> { return x * 2; }
```

Açık bir fonksiyon tipi verilmediğinde dönüş tipi çıkarılır:

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

<!-- en: 7fdd9b70b0 -->
### Birden Çok Parametreli Lambda

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val sum: Int = add(3, 7)  // 10
```

<!-- en: 334fecef6e -->
### Parametresiz Lambda

```onion
val sayHello: () -> String = () -> { println("Hello!"); return "done"; }

sayHello()
```

<!-- en: 07680e65a0 -->
### Kendini Çağıran Lambda

Fonksiyon tipli bir `val`, lambda'nın içinde kendi adını kullanabilir:

```onion
val fact: (Int) -> Int = n -> if n <= 1 { 1 } else { n * fact(n - 1) }

println(fact(5))  // 120
```

Tip zorunludur. `fact` adlı bir fonksiyona zaten erişilebiliyorsa çağrı ona gider.

<!-- en: 176abfa0c9 -->
## Kapanışlar

Lambda'lar çevreleyen kapsamın değişkenlerini yakalayabilir:

```onion
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1
    return count;
  };
}

val counter: () -> Int = makeCounter()
println(counter())  // 1
println(counter())  // 2
println(counter())  // 3
```

<!-- en: ff8688f098 -->
### Döngü Değişkenlerini Yakalama

```onion
var i: Int = 0
val filter: (String) -> String = (line: String) -> {
  i = i + 1
  return line + " (line " + i + ")";
}

println(filter("First"))   // "First (line 1)"
println(filter("Second"))  // "Second (line 2)"
```

<!-- en: 57dfc6c85f -->
## Fonksiyon Tipleri

`Function0` ile `Function10` arasındaki arayüzleri veya ok sözdizimi `(A, B) -> R`'yi kullanabilirsiniz (tek parametrede parantez isteğe bağlıdır: `A -> R`):

```onion
// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

// Function with no parameters
val func0: () -> Int = () -> { return 42; }
```

Sayı, parametre sayısını gösterir:
- `Function0` - Parametresiz
- `Function1` - Bir parametre
- `Function2` - İki parametre
- ... `Function10`'a kadar - On parametre

<!-- en: 4438d4847c -->
## Yüksek Mertebeden Fonksiyonlar

Başka fonksiyonları alan veya döndüren fonksiyonlar:

```onion
def applyTwice(f: (Int) -> Int, value: Int): Int {
  val temp: Int = f(value)
  return f(temp)
}

val increment: (Int) -> Int = (x: Int) -> { return x + 1; }
val result: Int = applyTwice(increment, 5)  // 7
```

<!-- en: 073e300c63 -->
## Özyinelemeli Fonksiyonlar

Fonksiyonlar kendilerini çağırabilir:

```onion
def factorial(n: Int): Int {
  if n <= 1 {
    return 1
  }
  return n * factorial(n - 1)
}

println(factorial(5))  // 120
```

<!-- en: b5735f3c4d -->
### Kuyruk Özyinelemesi

**Kuyruk Çağrısı Eniyilemesi:** Onion, kuyruk özyinelemeli fonksiyonları kendiliğinden döngüye çevirir. Bu, derin özyinelemede yığın taşmasını önler.

`--verbose` ile derlerken derleyici, hangi metotların kuyruk özyinelemesi için eniyilendiğini günlüğe yazar.

Kuyruk özyinelemeli fonksiyonlar, yığın taşması olmadan büyük özyineleme derinlikleriyle baş edebilir:

```onion
// Tail-recursive factorial with accumulator
def factorialTail(n: Int, acc: Int): Int {
  if (n <= 1) {
    return acc
  }
  return factorialTail(n - 1, n * acc)  // Tail call - optimized to loop
}

def factorial(n: Int): Int {
  return factorialTail(n, 1)
}

println(factorial(5))     // 120
println(factorial(1000))  // Works without stack overflow!
```

**Kuyruk özyinelemesi nedir?** Bir özyinelemeli çağrı, dönmeden önceki son işlem olduğunda «kuyruk konumundadır». Derleyici bu kalıbı kendiliğinden algılar ve özyinelemeyi verimli bir döngüye çevirir.

**Yararları:**
- Derin özyinelemede `StackOverflowError`'ı önler
- Sabit yığın kullanımı
- Döngülerle eşdeğer performans

**Sınırlamalar:**
- Doğrudan özyineleme kendiliğinden eniyilenir; karşılıklı özyineleme (kuyruk konumunda birbirini çağıran iki veya daha çok metot) kendiliğinden *algılanmaz*
- Özyinelemeli çağrı dönüş konumunda olmalıdır (çağrıdan sonra işlem yok)
- Bir [yerel fonksiyon](#local-functions) da eniyilenir, [kendini çağıran bir lambda](#lambda-that-calls-itself) da

<!-- en: 4bd7b91da8 -->
### Karşılıklı Özyineleme

Birbirini kuyrukta çağıran iki metot, yukarıdaki otomatik algılamaya yakalanmaz: her çağrı *farklı* bir metodu hedefler, yani hiçbir zaman «kendini çağıran bir metot» gibi görünmez. Etkinleştirmek için gruptaki her metodu `@TailRecursive` ile işaretleyin; derleyici onları döngü yerine tek bir durum makinesi metodunda birleştirir:

```onion
class Parity {
private:
  @TailRecursive
  def isEven(n: Int): Boolean {
    if n == 0 { return true }
    return isOdd(n - 1)
  }

  @TailRecursive
  def isOdd(n: Int): Boolean {
    if n == 0 { return false }
    return isEven(n - 1)
  }
public:
  def check(n: Int): Boolean = isEven(n)
}

println(new Parity().check(100000))  // true, no stack overflow
```

Grup yalnızca her üye `private` olduğunda, aynı dönüş tipini ve parametre tiplerini paylaştığında ve grup içindeki her kuyruk çağrısı grubun başka bir üyesini hedeflediğinde eniyilenir. Bu koşulları karşılamayan işaretli bir grup hata değildir; işaret yalnızca etkisiz kalır ve derleyici, ileride bir `StackOverflowError` yerine bunu derleme sırasında `W0016` uyarısıyla bildirir. Tüm koşullar için [Kuyruk Çağrısı Eniyilemesi](../compiler/tail-call-optimization.md#mutual-recursion-with-tailrecursive) sayfasına bakın.

<!-- en: d80357b363 -->
## Metot Aşırı Yükleme

Sınıflar, aynı adlı ama farklı parametre tipli birden çok metoda sahip olabilir:

```onion
class Calculator {
  public:
    def add(a: Int, b: Int): Int = a + b

    def add(a: Double, b: Double): Double = a + b

    def add(a: String, b: String): String = a + b
}

val calc: Calculator = new Calculator
println(calc.add(5, 3))           // 8
println(calc.add(2.5, 3.7))       // 6.2
println(calc.add("Hello", "!"))   // "Hello!"
```

<!-- en: 7fe1b3439e -->
## Statik Metotlar

Metotlar örnek düzeyinde değil, statik (sınıf düzeyinde) olabilir:

```onion
class MathUtils {
  public:
    static def square(x: Int): Int = x * x

    static def cube(x: Int): Int = x * x * x
}

// Call static methods with ::
println(MathUtils::square(5))  // 25
println(MathUtils::cube(3))    // 27
```

<!-- en: 24c1feb7d8 -->
## Fonksiyon Örnekleri

<!-- en: 542dbb6421 -->
### Filter Fonksiyonu

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def filterLines(lines: List[String], predicate: (String) -> Boolean): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach line: String in lines {
    if predicate(line) {
      result << line
    }
  }

  return result
}

val startsWithError: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

val lines: List[String] = ["INFO: OK", "ERROR: Failed", "ERROR: Timeout"]
val errors: List[String] = filterLines(lines, startsWithError)
```

<!-- en: 569c06a01e -->
### Map Fonksiyonu

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def mapLines(lines: List[String], transform: (String) -> String): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach line: String in lines {
    result << transform(line)
  }

  return result
}

val toUpper: (String) -> String = (s: String) -> { return s.toUpperCase(); }

val lines: List[String] = ["hello", "world"]
val upper: List[String] = mapLines(lines, toUpper)
```

<!-- en: 0f443fd6dc -->
## İyi Uygulamalar

<!-- en: 4cdee96386 -->
### Tek Sorumluluk

Her fonksiyon tek bir işi iyi yapmalıdır:

```onion
// Good: Each function has a single purpose
def readFile(path: String): String { ... }
def parseData(content: String): Data { ... }
def validateData(data: Data): Boolean { ... }

// Bad: Function does too much
def processFile(path: String): Boolean {
  // Reads, parses, validates, and saves
  ...
}
```

<!-- en: 44f668c5d2 -->
### Açıklayıcı Adlar

Açık ve açıklayıcı fonksiyon adları kullanın:

```onion
// Good
def calculateTotalPrice(items: Item[]): Double { ... }
def isValidEmail(email: String): Boolean { ... }

// Bad
def calc(arr: Item[]): Double { ... }
def check(s: String): Boolean { ... }
```

<!-- en: 65833d821b -->
### Fonksiyonları Kısa Tutun

Tek ekrana sığan fonksiyonlar hedefleyin:

```onion
def processOrder(order: Order): Boolean {
  if !validateOrder(order) {
    return false
  }

  if !chargePayment(order) {
    return false
  }

  if !shipOrder(order) {
    return false
  }

  true
}
```

<!-- en: ba2a621d7a -->
## Sonraki Adımlar

- [Sınıflar ve Nesneler](classes-and-objects.md) - Sınıflardaki metotlar
- [Lambda İfadeleri](lambda-expressions.md) - Lambda'lara yakından bakış
- [Örnekler](../examples/functional.md) - Fonksiyonel programlama örnekleri
