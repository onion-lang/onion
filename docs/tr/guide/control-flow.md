<!-- en: 91544410c9 -->
# Denetim Akışı

Onion; koşullar, döngüler ve desen eşleştirme için çeşitli denetim akışı yapıları sunar.

<!-- en: f00e805083 -->
## Koşul Deyimleri

<!-- en: 4fad95e061 -->
### İfade Olarak Denetim Akışı

Denetim akışı biçimleri ifadedir. Blokların değeri son ifadedir; `return`/`throw`/`break`/`continue` alt tiptedir (hiçbir zaman değer üretmezler). Döngülerin değeri `void`'dir.

```onion
val label: String = if age >= 18 { "Adult" } else { "Minor" }

val word: String = {
  val base = "a"
  base + "!"
}
```

<!-- en: 4f3f76b076 -->
### If-Else

Temel koşullu yürütme:

```onion
val age: Int = 18

if age >= 18 {
  println("Adult")
} else {
  println("Minor")
}
```

<!-- en: 6ebcea8014 -->
### If-Else If-Else

Birden çok koşul:

```onion
val score: Int = 85

if score >= 90 {
  println("Grade: A")
} else if score >= 80 {
  println("Grade: B")
} else if score >= 70 {
  println("Grade: C")
} else if score >= 60 {
  println("Grade: D")
} else {
  println("Grade: F")
}
```

<!-- en: f8ea4708df -->
### Koşullarda Atama

Tek bir ifadede hem atayıp hem sınayabilirsiniz:

```onion
import {
  java.io.BufferedReader;
  java.io.InputStreamReader;
}

val reader: BufferedReader = new BufferedReader(
  new InputStreamReader(System::in)
)

var line: String? = null
while (line = reader.readLine()) != null {
  println("Read: " + line)
}
```

<!-- en: 98a40227ba -->
## Döngüler

<!-- en: 5247c5dcb1 -->
### While Döngüsü

Koşul doğru olduğu sürece çalışır:

```onion
var count: Int = 0
while count < 5 {
  println("Count: " + count)
  count = count + 1
}
```

Çıktı:
```
Count: 0
Count: 1
Count: 2
Count: 3
Count: 4
```

<!-- en: 72fb5a5fe9 -->
### For Döngüsü

Geleneksel C tarzı for döngüsü:

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println(i)
}
```

Sözdizimi: `for init; condition; update { body }`

<!-- en: d4e41addba -->
### Do-While Döngüsü

Gövdeyi en az bir kez çalıştırır, koşulu sonra denetler. `continue` denetime atlar, `break` çıkar:

```onion
var i = 0
do {
  i = i + 1
} while i < 3
```

<!-- en: aa9b70dd48 -->
### Foreach Döngüsü

Bir listeyi, diziyi, bir String'in karakterlerini veya `iterator()`'ı olan her şeyi dolaşın:

```onion
val fruits = ["apple", "banana", "cherry"]

foreach fruit: String in fruits {
  println("Fruit: " + fruit)
}
```

Koleksiyonlarla:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"

foreach item: Object in list {
  println((item as String))
}
```

Aralıklar dizi oluşturmadan dolaşılır (`a..b` sonu içerir, `a..<b` içermez), map'ler ise anahtar/değer çiftlerine parçalanır:

```onion
foreach i: Int in 0..<5 { println("" + i) }     // 0 1 2 3 4

val ages = ["alice": 30, "bob": 25]
foreach (name, age) in ages {
  println(name + " is " + age)
}
```

Tarihlerin, `Long` değerlerin ve karakterlerin de aralıkları vardır; `in` ise bir değerin aralıkta olup olmadığını sorar:

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 2026-01-31, 2026-02-01
foreach c in 'a'..'e' { print(c) }                       // abcde
println(0.5 in 0.0..<1.0)                                // true
```

Record, girdi, liste veya dizi olan diğer öğeler de parçalanır:

```onion
record Point(x: Int, y: Int, z: Int)
foreach (x, y, z) in [new Point(1, 2, 3)] { println(x + y + z) }   // 6
foreach (key, value) in ["a=1", "b=2"].map { s -> s.split("=") } { println(key) }
```

<!-- en: 7de67cf867 -->
## Desen Eşleştirme

<!-- en: 788164a69b -->
### Match

Her durumda birden çok değere izin veren, switch benzeri desen eşleştirme:

```onion
val day: Int = 3

day match {
  case 1 =>
    println("Monday")
  case 2 =>
    println("Tuesday")
  case 3 =>
    println("Wednesday")
  case 4 =>
    println("Thursday")
  case 5 =>
    println("Friday")
  case 6 | 7 =>
    println("Weekend")
  case _ =>
    println("Invalid day")
}
```

`match` bir değer de üretebilir:

```onion
val grade: String = score match {
  case 90..100 =>
    "A"
  case 80..<90 =>
    "B"
  case _ =>
    "F"
}
```

<!-- en: 3c7bb213c3 -->
### Aralıklar

`case 90..100 =>`, iki uç dahil aradaki her değeri alır. `80..<90` sonu dışarıda bırakır.

```onion
def kind(c: Char): String = c match {
  case 'a'..'z' | 'A'..'Z' => "letter"
  case '0'..'9' => "digit"
  case _ => "other"
}

def level(load: Double): String = load match {
  case 0.0..<0.5 => "low"
  case 0.5..<0.9 => "busy"
  case _ => "full"
}
```

- Uçlar `<=` ve `<` gibi karşılaştırılır; bu yüzden `String` veya `LocalDate` de olur: `case start..end =>`.
- `null` hiçbir aralıkta değildir.
- Aralıklar hiçbir tipi tamamen kapsamaz; bu yüzden değer olarak kullanılan bir `match` yine `case _ =>` ister.

<!-- en: 9b7f23766e -->
### Null Olabilecek Değerler

`case null =>`, bir `T?`'nin null'ını alır. Diğer durumlar, `T` için olduğu gibi kalanını kapsamalıdır:

```onion
def label(n: Int?): String = n match {
  case null => "none"
  case 0 => "zero"
  case k => "#{k + 1}"      // k is an Int here, not an Int?
}

def show(p: Pair[Int, String]?): String = p match {
  case null => "none"
  case Pair(id, name) => "#{id}: #{name.trim()}"
}
```

`case null =>` veya `case _ =>` olmadan bir `T?` üzerinde `match` E0070'tir.

<!-- en: 2ed8f76c66 -->
### Bir Durumda Birden Çok Değer

Birden çok değeri tek bir durumda toplayın:

```onion
val num: Int = (Math::random() * 10) as Int

num match {
  case 0 | 1 | 2 | 3 =>
    println("Low")
  case 4 | 5 | 6 =>
    println("Medium")
  case 7 | 8 | 9 =>
    println("High")
  case _ =>
    println("Other")
}
```

<!-- en: 0189587d1d -->
### İfadelerle Match

```onion
val score: Int = 85
var grade: String? = null

score match {
  case 90..100 =>
    grade = "A"
  case 80..<90 =>
    grade = "B"
  case 70..<80 =>
    grade = "C"
  case _ =>
    grade = "F"
}

println("Grade: " + grade)
```

<!-- en: d85e2e5ab3 -->
### Tip Desenleri, Parçalama ve Koruyucular

`match`, tiplerle ve record yapısıyla da eşleşir. Tip deseni, kendi dalında daraltılmış tiple yeni bir ad bağlar:

```onion
o match {
  case s: String => println("string of length " + s.length())
  case i: Integer => println("int " + i)
  case _ => println("something else")
}
```

Record'lar sıraya göre parçalanır (`_` bir bileşeni yok sayar) ve `if` herhangi bir desene koruyucu ekler:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape

val shape: Shape = new Circle(12)
shape match {
  case Circle(r) if r > 10 => println("big circle")
  case Circle(r) => println("circle " + r)
  case Rect(w, _) => println("rect of width " + w)
}
```

Desenler, tip desenleri dahil, iç içe yazılabilir; böylece bir bileşen yerinde daraltılıp daraltılmış tiple kullanılabilir:

```onion
sealed interface E {}
record Num(v: Int) conforms E
record Add(l: E, r: E) conforms E
record Wrap(x: Object)

e match {
  case Add(l, n: Num) => println("added " + n.v())  // n is a Num here
  case Add(l, r) => println("added something else")
  case n: Num => println("just " + n.v())
}

// Works for a component whose declared type is not a record, which a
// nested constructor pattern cannot express:
w match {
  case Wrap(s: String) => println(s.toUpperCase())
  case Wrap(o) => println("not a string")
}
```

Bir bileşen `==` ile karşılaştırılan bir değer de olabilir: bir sabit, `null`, `Color::RED` veya `limit + 1` gibi bir ifade:

```onion
sealed interface Expr {}
record Lit(n: Int) conforms Expr
record Bin(op: String, l: Expr, r: Expr) conforms Expr

def eval(e: Expr): Int = e match {
  case Lit(n) => n
  case Bin("+", l, r) => eval(l) + eval(r)
  case Bin("*", l, r) => eval(l) * eval(r)
  case Bin(op, _, _) => throw new Exception("unknown operator: " + op)
}
```

- Böyle bir durum, record'unu tam kapsamaz: son `case` olmadan bu `match` E0042'dir.
- Durumlar bir record'u birlikte kapsayabilir: `F(true, _)`, `F(false, true)` ve `F(false, false)` için `case _` gerekmez.
- Tek başına bir ad her zaman bağlama yapar; bu yüzden bir sabiti sınıfıyla yazın: `Color::RED`.

Eşleştirilen değerin tipi `sealed` bir arayüzse derleyici eksiksizliği denetler (E0042) ve kapsanmayan alt tipleri listeler; tüm durumlar ele alındığında `case _` gereksizdir.

<!-- en: 472410891e -->
### İç İçe Java Tiplerini Eşleştirme

Tip deseni, iç içe bir Java sınıfını Java kaynağındaki gibi noktalarla adlandırabilir: `Result.Ok`, `onion.Result.Ok`, `Map.Entry`. Standart kütüphanenin toplam tipleri de durum durum böyle eşleştirilir: `onion.Result` (`Ok`/`Err`), `onion.Outcome` (`Ok`/`Bad`) ve `onion.Option` (`Some`/`None`):

```onion
def describe(r: Result[Int, String]): String = r match {
  case o: Result.Ok => "ok " + (o.value() + 1)    // o: Result.Ok[Int, String]
  case e: Result.Err => "failed: " + e.error()
}
```

Bağlama, bir Onion `enum`'unda olduğu gibi eşleştirilen değerin tip argümanlarını geri kazanır; bu yüzden `o.value()` bir `Int`, `e.error()` bir `String`'dir. Üç arayüz de `sealed` Java arayüzüdür ve eksiksizlik denetimi bir Java sınıfının `permits` listesini de okur: yukarıda `Result.Err`'i çıkarırsanız match E0042 olur; iki durum da varsa `case _` gerekmez. Kendi jar'ınızdaki kapalı bir hiyerarşi için de aynısı geçerlidir.

İç içe bir sınıf, noktalı adıyla, takma adla veya takma adsız içe aktarılıp sonra yalın adıyla da kullanılabilir:

```onion
import {
  onion.Result.Ok
  onion.Result.Err as Failed
}
```

Noktalı ad Java'daki gibi okunur: üst düzey bir sınıfı adlandıran en uzun önek kazanır, kalanlar onun içindeki üye sınıflardır. Yani `a.b.C.D`, `a.b` sınıfındaki `C.D` olmadan önce `a.b.C` sınıfındaki `D`'dir. Bilinmeyen bir üye (`Result.Okk`), dış sınıfın üyelerinden bir öneriyle E0003 olur (`did you mean: Result.Ok`).

Parçalama, derlenmiş bir kütüphanedekiler dahil her record'u, noktalı adıyla kabul eder: `case Result.Ok(v) => v`.

<!-- en: 93dbef94cc -->
### Düzenli İfade Desenleri

Düzenli ifade sabiti birinci sınıf bir desendir: `case re"..." (g1, g2)`, bir `String`'i **iki ucundan sabitlenmiş** bir düzenli ifadeyle eşleştirir (metnin tamamı uymalıdır) ve yakalama gruplarını yerel `String` değişkenlerine bağlar. Koruyucular bağlanan grupları kullanabilir:

```onion
request match {
  case re"GET (\S+) HTTP/(\S+)" (path, ver) => handleGet(path, ver)
  case re"POST (\S+)" (path) => handlePost(path)
  case re"(\d+)-(\d+)" (lo, hi) if Integer::parseInt(lo) < 20 => low(lo, hi)
  case re"PING" => pong()   // exact-match test
  case _ => bad()
}
```

Desen bir sabit olduğu için derleme sırasında doğrulanır: bozuk bir düzenli ifade E0059, grup sayısı ile bağlanan ad sayısının tutmaması E0060'tır. Gövde ham metindir; `\d` için çift kaçış gerekmez.

<!-- en: 2a48c18871 -->
## Do Gösterimi (Monadik Birleştirme)

Do gösterimi, `Option`, `Result` ve `Future` gibi monadik tiplerdeki işlemleri zincirlemek için temiz bir sözdizimi sağlar. `flatMap`/`map` çağrılarına çevrilir.

<!-- en: 64e9a022f0 -->
### Temel Sözdizimi

```onion
do[MonadType] {
  x <- expr1   // Bind: extract value from monad
  y <- expr2   // Chain multiple bindings
  yield result   // Return: wrap result in monad
}
```

<!-- en: ee371df477 -->
### Option ile

Başarısız olabilecek işlemleri zincirleyin:

```onion
def findUser(id: Int): Option[User] { /* ... */ }
def getEmail(user: User): Option[String] { /* ... */ }

val email: Option[String] = do[Option] {
  user <- findUser(42)
  email <- getEmail(user)
  yield email
}

// Equivalent to:
// findUser(42).flatMap((user) -> getEmail(user).map((email) -> email))
```

<!-- en: 4a4c792ba2 -->
### Result ile

Hataları zarifçe ele alın:

```onion
def parseNumber(s: String): Result[Int, String] { /* ... */ }
def divide(a: Int, b: Int): Result[Int, String] { /* ... */ }

val result: Result[Int, String] = do[Result] {
  x <- parseNumber("10")
  y <- parseNumber("2")
  z <- divide(x, y)
  yield z
}
```

<!-- en: 247211eded -->
### Future ile

Asenkron işlemleri birleştirin:

```onion
def fetchUser(id: Int): Future[User] { /* ... */ }
def fetchPosts(user: User): Future[List[String]] { /* ... */ }

val posts: Future[List[String]] = do[Future] {
  user <- fetchUser(42)
  posts <- fetchPosts(user)
  yield posts
}
```

<!-- en: d55f381280 -->
### List ile (Liste Kavrayışları)

`do[List]`, bağlamalarının her bileşimini dolaşır; yani bir list comprehension'dır:

```onion
val pairs = do[List] {
  x <- [1, 2]
  y <- ["a", "b"]
  yield x + y
}
// [1a, 1b, 2a, 2b]
```

<!-- en: f6d7b5825a -->
### Ara Değerler ve Yan Etkiler

Bir do bloğu yalnızca `x <- expr` bağlamalarını ve sondaki bir `yield`'i içerir. `val`/`var` ve tek başına deyimler yer alamaz.

- Ara değere ad vermek için onu bağlayın: `doubled <- Option::some(x * 2)`.
- `do[Result]` içinde `y <- Result::ok(e)` (veya `Result::successful(e)`), `val y = e` ile aynıdır; bloğun hata tipi o zaman diğer bağlamalardan gelir. Bu yalnızca `onion.Result` için geçerlidir, `Result` adlı kendi sınıfınız için değil.
- Bir yan etki çalıştırmak için onu `yield` bloğuna, sonuçtan önce koyun.

```onion
def parseNumber(s: String): Option[Int] = Option::some(JInteger::parseInt(s))
def validateRange(n: Int): Option[Int] = if n < 100 { Option::some(n) } else { Option::none() }

val result: Option[Int] = do[Option] {
  x <- parseNumber("21")
  doubled <- Option::some(x * 2)   // an intermediate value
  y <- validateRange(doubled)
  yield {
    println("Valid: " + y)         // a side effect
    y
  }
}
println(result.get())
```

Çıktı:
```
Valid: 42
42
```

<!-- en: a22c073db5 -->
### Hatada Kısa Devre

Herhangi bir adım başarısız olursa do bloğunun tamamı kısa devre yapar:

```onion
val result: Option[Int] = do[Option] {
  x <- Option::some(10)    // Success
  y <- Option::none()      // Fails here - short circuits
  z <- Option::some(30)    // Never executed
  yield x + y + z
}
// result is Option::none()
```

<!-- en: 589f10c26d -->
## Break ve Continue

<!-- en: 27e7f3b3b4 -->
### Break Deyimi

Döngüden erken çıkın:

```onion
var i: Int = 0
while true {
  if i >= 5 {
    break
  }
  println(i)
  i = i + 1
}
```

<!-- en: 80fb453194 -->
### Continue Deyimi

Sonraki yinelemeye geçin:

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  if i % 2 == 0 {
    continue  // Skip even numbers
  }
  println(i)  // Print odd numbers only
}
```

Çıktı: `1 3 5 7 9`

<!-- en: 1837eea4d8 -->
### Etiketli Break ve Continue

Bir döngü etiket taşıyabilir: `name: while ...`, `name: for ...`, `name: foreach ...` veya `name: do { ... } while ...`. `break name` / `continue name` (etiket `break`/`continue` ile aynı satırda olmalıdır) en içteki döngü yerine o çevreleyen döngüyü hedefler. İç içe bir döngüden dıştaki döngüden çıkmanın veya onu sürdürmenin tek yolu budur. Çevreleyen hiçbir döngüye ait olmayan bir etiket `[E0058]`'dir.

`break name`, etiketli döngüden tamamen çıkar:

```onion
outer: for var i: Int = 0; i < 3; i = i + 1 {
  for var j: Int = 0; j < 3; j = j + 1 {
    if i == 1 && j == 1 {
      break outer
    }
    println(i + "," + j)
  }
}
```

Çıktı:
```
0,0
0,1
0,2
1,0
```

`continue name`, iki döngü gövdesinin de kalanını atlar ve doğrudan etiketli döngünün sonraki yinelemesine geçer:

```onion
outer: for var i: Int = 0; i < 3; i = i + 1 {
  for var j: Int = 0; j < 3; j = j + 1 {
    if j == 1 {
      continue outer
    }
    println(i + "," + j)
  }
}
```

Çıktı:
```
0,0
1,0
2,0
```

Etiketli bir `break`/`continue`, kendisiyle etiketli döngü arasındaki `synchronized` bloklarından ve `try`'lardan (try-with-resources dahil) da doğru biçimde çıkar: denetim olağan yoldan ayrılmış gibi monitörler bırakılır ve kaynaklar kapatılır.

<!-- en: f1798268cb -->
## İstisna Yönetimi

<!-- en: db5b2636c7 -->
### Try-Catch

İstisnaları try-catch bloklarıyla ele alın:

```onion
import { java.lang.NumberFormatException; }

val input: String = "not a number"

try {
  val number: Int = JInteger::parseInt(input)
  println("Parsed: " + number)
} catch e: NumberFormatException {
  println("Invalid number: " + e.getMessage())
}
```

<!-- en: 26deef558d -->
### Birden Çok Catch Bloğu

```onion
import {
  java.io.FileReader;
  java.io.FileNotFoundException;
  java.io.IOException;
}

try {
  val reader: FileReader = new FileReader("file.txt")
  // Use reader...
} catch e: FileNotFoundException {
  println("File not found: " + e.getMessage())
} catch e: IOException {
  println("IO error: " + e.getMessage())
}
```

<!-- en: 60df600088 -->
### Çoklu Catch

Birkaç istisna tipi için tek işleyici:

```onion
try {
  risky()
} catch e: IllegalArgumentException | IllegalStateException {
  println("bad state or argument: " + e.getMessage())
} catch e: Exception {
  println("anything else")
}
```

<!-- en: 82485388b8 -->
### Try-With-Resources

`try`'dan sonra parantez içinde bildirilen kaynaklar, bloktan olağan yolla veya istisnayla çıkıldığında kendiliğinden kapatılır. Birden çok kaynak, bildirimin ters sırasıyla kapanır; `catch`/`finally` her zamanki gibi birleşir:

```onion
import { java.io.* }

try (val reader = new BufferedReader(new FileReader("file.txt"))) {
  println(reader.readLine())
} catch e: IOException {
  println("IO error: " + e.getMessage())
}

try (val a = openA(); val b = openB()) {
  // b closes first, then a
}
```

Kaynak tipinin bir `close(): void` metodu olmalıdır (Java'daki `AutoCloseable` / `Closeable` doğrudan çalışır).

<!-- en: d81e833c93 -->
### İstisna Bilgilerine Erişme

```onion
try {
  val result: Int = 10 / 0
} catch e: ArithmeticException {
  println("Error: " + e.getMessage())
  println("Type: " + e.getClass().getName())
}
```

<!-- en: aae7097a88 -->
## Denetim Akışında İyi Uygulamalar

<!-- en: 9d3767a844 -->
### Erken Dönüş

İç içe geçmeyi azaltmak için erken dönüş kullanın:

```onion
def processData(data: String): Int {
  if data == null {
    return 0
  }

  if data.length() == 0 {
    return 0
  }

  // Process data...
  return data.length()
}
```

<!-- en: 26721a7557 -->
### Koruyucu Koşullar

Ön koşulları erken doğrulayın:

```onion
def divide(a: Int, b: Int): Int {
  if b == 0 {
    println("Error: Division by zero")
    return 0
  }

  return a / b
}
```

<!-- en: ebc8d9eadc -->
### Derin İç İçe Geçmeden Kaçının

Derin iç içe koşullar yerine düz kodu yeğleyin:

```onion
// Bad: Deep nesting
if condition1 {
  if condition2 {
    if condition3 {
      // Code here
    }
  }
}

// Good: Early returns or guard clauses
if !condition1 { return }
if !condition2 { return }
if !condition3 { return }
// Code here
```

<!-- en: cd577e93da -->
## Sonraki Adımlar

- [Fonksiyonlar](functions.md) - Fonksiyon tanımları ve lambda'lar
- [Sınıflar ve Nesneler](classes-and-objects.md) - Onion'da nesne yönelimli programlama
- [Örnekler](../examples/basic.md) - Denetim akışını iş başında görün
