<!-- en: e8ec7d6bd8 -->
# Ekspresi Lambda

Ekspresi lambda adalah cara ringkas untuk membuat fungsi anonim di Onion.

<!-- en: db4ac7975e -->
## Sintaks Lambda

Lambda ditulis `(parameters) -> body`, dengan isi berupa ekspresi atau blok:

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
### Trailing Lambda

Jika lambda adalah argumen terakhir sebuah panggilan, ia boleh mengikuti panggilan itu sebagai blok kurung kurawal. Parameternya ditulis sebelum `->` di dalam kurung kurawal, dan lambda tanpa parameter tidak memerlukan panah sama sekali: ekspresi terakhir blok adalah nilainya. Ini berlaku pada panggilan instans, statis, dan tanpa kualifikasi, dengan atau tanpa daftar argumen di antaranya:

```onion
list.map { x -> x * 2 }
list.fold(0) { acc, x -> acc + x }
val f: Future[Int] = Future::async { compute() }
val g: Future[Int] = Future::async { -> compute() }   // same, with an explicit arrow
Timing::measure("step") { expensiveOperation() }
```

Parameter dengan nilai bawaan boleh dihilangkan sebelum lambda, dan argumen sebelumnya boleh diberi nama:

```onion
def retry(times: Int, wait: Int = 100, body: () -> Int): Int = body()

retry(3) { 5 }               // retry(3, body = () -> 5)
retry(times = 3) { 5 }
```

Overload yang menerima argumen sesuai urutan penulisannya didahulukan.

Parameter berupa record, `Map.Entry`, list, atau array dapat diuraikan di tempat. Tanda kurung menandai bagian-bagiannya, dan `_` mengabaikan satu bagian:

```onion
val prices = ["tea", "milk"].zip([300, 200])
println(prices.map { (name, yen) -> "#{name}: #{yen}" })       // [tea: 300, milk: 200]
println(prices.fold(0) { total, (_, yen) -> total + yen })     // 500
```

- `{ (a, b) -> ... }` menerima **satu** nilai yang terdiri dari dua bagian. `{ a, b -> ... }` menerima **dua** nilai, seperti yang diberikan metode milik map: `ages.filter { name, age -> age > 20 }`.
- Memakai yang satu ketika yang lain diperlukan adalah E0101, dengan petunjuk yang menunjukkan bentuk yang benar.

Pada posisi kondisi (kondisi `if`, `while`, dan `do ... while`, koleksi `foreach ... in`, nilai `match`, kepala `for`), `{` saja adalah blok pernyataan, jadi `if flag { ... }` dan `foreach x in xs { ... }` tetap berarti seperti biasa. Di sana hanya bentuk dengan panah yang merupakan lambda; untuk memberikan lambda tanpa panah di dalam kondisi, letakkan panggilannya dalam tanda kurung:

```onion
if xs.any { x -> x > 0 } { println("positive") }   // arrow form: a lambda
if (once { 1 }) == 1 { println("one") }             // parenthesized: a lambda
if ready { println("go") }                          // block of the if
```

Di dalam daftar argumen, atau di mana pun nilai diharapkan, lambda kurung kurawal memerlukan panah. `{ -> body }` di sana adalah lambda tanpa parameter, jadi panggilan yang menerima dua lambda tetap dapat memakai kurung kurawal untuk keduanya. Tanpa panah, `{ "c" }` adalah blok yang bernilai `"c"`, bukan lambda:

```onion
opt.fold({ -> "none" }, { s -> s.toUpperCase() })
val h: () -> Int = { -> 7 }
twice({ "c" })     // E0005: the argument is the String "c"
```

<!-- en: 3046f6048b -->
## Inferensi Tipe

Jika tipe fungsi yang dituju diketahui, tipe parameter boleh dihilangkan:

```onion
val add: (Int, Int) -> Int = (x, y) -> { return x + y; }
```

Jika lambda tidak memiliki tipe fungsi eksplisit, tipe kembaliannya disimpulkan dari isinya:

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

Jika tidak ada tipe fungsi yang dituju, tipe parameter harus ditulis.

Lambda juga mengambil tipe parameternya dari argumen lain, di mana pun letaknya:

```onion
def check[T](test: T -> Boolean, make: () -> T): Boolean = test.call(make.call())
def chain[T, U](x: T, f: T -> U, g: U -> Boolean): Boolean = g.call(f.call(x))

check((n) -> n > 2) { 3 }                  // `make` gives an Int, so `n` is an Int
chain(3, (x) -> "n" + x) { s -> s.length() == 2 }   // `f` gives a String, so `s` is a String
```

Argumen tetap dijalankan sesuai urutan penulisannya.

<!-- en: 9386a1368a -->
## Memanggil Lambda

Nilai fungsi dipanggil langsung dengan sintaks panggilan fungsi:

```onion
val double = (x: Int) -> x * 2
println(double(21))   // 42
```

Di balik layar, nilai fungsi adalah objek yang mengimplementasikan `onion.Function0` .. `onion.Function10`, dengan satu-satunya metode `call`; `double(21)` dikompilasi menjadi `double.call(21)`. Kode Java memanggilnya dengan nama itu.

Nilai apa pun yang berupa fungsi dipanggil dengan cara yang sama, dengan `(` pada baris yang sama:

```onion
def adder(n: Int): Int -> Int = x -> x + n
val steps: List[Int -> Int] = [adder(1), adder(10)]

println(adder(1)(2))             // 3
println(steps[1](5))             // 15
println(((x: Int) -> x * x)(7))  // 49
```

Begitu pula field yang menyimpan fungsi. Metode atau metode ekstensi dengan nama itu didahulukan:

```onion
class Rule(val check: Int -> Boolean) { }

val even = new Rule(n -> n % 2 == 0)
println(even.check(4))           // true
```

<!-- en: dce76680e1 -->
## Tipe Fungsi

Tipe lambda dapat ditulis dengan sintaks panah `(A, B) -> R`. Untuk satu parameter, tanda kurung bersifat opsional (`A -> R`):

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

Tipe fungsi boleh diletakkan dalam tanda kurung. `(Int -> Int)` adalah `Int -> Int`, dan lebih enak dibaca setelah `as`:

```onion
val stored: Object = (x: Int) -> x * 2
val twice = stored as (Int -> Int)
println(twice(21))   // 42
```

<!-- en: bd66163707 -->
### Fungsi Tanpa Nilai Kembalian

Untuk lambda yang hanya memiliki efek samping, tipe kembaliannya dapat ditulis `void` atau `Unit`. Saat berjalan keduanya dihapus menjadi `Object`, jadi isi lambda mengembalikan `null`:

```onion
def repeat(n: Int, block: () -> Unit): void {
  for var i: Int = 0; i < n; i = i + 1 {
    block()
  }
}

repeat(3, () -> { println("tick") })
```

Tidak ada yang mengambil nilai lambda seperti itu, jadi cabang-cabang `try`, `if`, atau `match` terakhir tidak memerlukan tipe yang sama. Hal yang sama berlaku untuk antarmuka Java yang metodenya mengembalikan `void`:

```onion
repeat(1) { try { Integer::parseInt("x") } catch e: Exception { println("not a number") } }
```

Jika hasilnya dipakai, setiap cabang tetap harus memberikan nilai (`E0000`).

<!-- en: c9a26fadc8 -->
## Memberikan Fungsi atau Metode

Di tempat fungsi diharapkan, namanya saja sudah cukup:

```onion
def twice(n: Int): Int = n * 2

println([1, 2].map(twice))        // [2, 4]
val f: Int -> Int = twice
[1, 2].forEach(println)
```

Nama itu boleh berupa fungsi dari berkas ini, berkas lain, atau pustaka yang diimpor, metode dari kelas tempat Anda berada, atau metode statis yang Anda impor. Variabel dengan nama yang sama didahulukan.

Untuk metode dari kelas lain, tulis `Type::method`:

```onion
val nums = ["1", "2"].map(Json::parse)       // s -> Json::parse(s)
val names = [" a ", "b "].map(String::trim)  // (s: String) -> s.trim()
["x", "y"].forEach(IO::println)
val larger: (Int, Int) -> Int = Math::max
```

- Metode statis menerima argumen fungsi. Metode instans menerima penerimanya terlebih dahulu.
- Metode statis dipilih jika kedua jenis memiliki nama itu.
- Sebagai argumen panggilan, overload dengan parameter paling sedikit yang dipakai. Tulis lambda untuk overload lain.
- Field statis, atau fungsi yang mengembalikan nilai tanpa argumen, tetap berupa nilai itu.
- `val f = String::trim` adalah E0004 dan `val f = twice` adalah E0002, karena tidak ada yang menyatakan tipe fungsi mana yang dimaksud.

<!-- en: 8a805bdc18 -->
## Antarmuka Fungsional Java (Konversi SAM)

Lambda dapat dikonversi ke antarmuka Java apa pun yang memiliki satu metode abstrak:

```onion
val r: Runnable = () -> println("ran")
new Thread(r).start()

val cmp: Comparator[Integer] = (a, b) -> (b as Int) - (a as Int)
Collections::sort(xs, cmp)

// Argument position works too
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 7d154db864 -->
### Argumen Tipe Primitif

Onion melakukan boxing argumen tipe primitif pada tingkat antarmuka generik, jadi `Comparator[Int]` secara internal diwakili sebagai `Comparator[Integer]`. Anda tetap dapat menulis parameter lambda dengan tipe primitifnya:

```onion
import { java.util.Comparator }

val cmp: Comparator[Int] = (a: Int, b: Int) -> a - b
Collections::sort(xs, cmp)

// The same lambda can be written directly at argument position.
Collections::sort(xs, (a: Int, b: Int) -> a - b)
```

Kompilator mencocokkan tipe parameter primitif dengan tanda tangan antarmuka yang sudah di-boxing dan otomatis membuat metode jembatan yang diperlukan. Ini juga berlaku untuk tipe kembalian primitif:

```onion
import { java.util.function.Supplier }

val s: Supplier[Int] = () -> 42
```

<!-- en: c2cb8346fe -->
## Closure

Lambda dapat menangkap variabel dari cakupan yang melingkupinya:

<!-- en: c509e36649 -->
### Closure Sederhana

```onion
val multiplier: Int = 10
val multiply: (Int) -> Int = (x: Int) -> { return x * multiplier; }

println(multiply(5))  // 50
```

<!-- en: 4b554d65fb -->
### Closure yang Mengubah

Closure dapat mengubah variabel yang ditangkapnya:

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
### Pabrik Penghitung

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
## Fungsi Tingkat Tinggi

Fungsi yang menerima lambda sebagai parameter:

<!-- en: 6310b98a8f -->
### Fungsi Filter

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
### Fungsi Map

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
### Fungsi Reduce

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
## Contoh Praktis

<!-- en: 8231e5035b -->
### Menyaring Baris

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
### Pembanding Pengurutan Khusus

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
### Penangan Peristiwa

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
## Praktik Terbaik Lambda

<!-- en: 297e99483a -->
### Jaga Lambda Tetap Pendek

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
### Gunakan Nama Variabel yang Deskriptif

```onion
// Good
val filterErrors: (String) -> Boolean = (logLine: String) -> { return logLine.startsWith("ERROR"); }

// Bad
val f: (String) -> Boolean = (x: String) -> { return x.startsWith("ERROR"); }
```

<!-- en: fb012a786b -->
### Hindari Efek Samping jika Memungkinkan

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
## Langkah Berikutnya

- [Fungsi](functions.md) - Fungsi bernama dan metode
- [Kelas dan Objek](classes-and-objects.md) - Pemrograman berorientasi objek
- [Contoh](../examples/functional.md) - Contoh pemrograman fungsional
