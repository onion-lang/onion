<!-- en: 6904097b73 -->
# Fungsi

Fungsi di Onion memungkinkan Anda membungkus kode yang dapat dipakai ulang. Onion mendukung fungsi bernama (metode) dan fungsi anonim (lambda).

<!-- en: 9d24e45942 -->
## Definisi Fungsi

<!-- en: 2de40987e8 -->
### Fungsi Dasar

Definisikan fungsi dengan kata kunci `def`:

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("Alice")
println(message)  // "Hello, Alice!"
```

<!-- en: dcbbbac98e -->
### Fungsi dengan Beberapa Parameter

```onion
def add(a: Int, b: Int): Int = a + b

val sum: Int = add(5, 3)
println(sum)  // 8
```

Daftar parameter yang panjang boleh dipecah menjadi beberapa baris: setelah `(`, setelah `,`, dan sebelum `)`.

```onion
def volume(
  width: Int,
  height: Int,
  depth: Int
): Int = width * height * depth

println(volume(2, 3, 4))  // 24
```

<!-- en: 00409adc3c -->
### Fungsi Tanpa Parameter

```onion
def getCurrentTime: String = "#{System::currentTimeMillis()}"

println(getCurrentTime())
```

<!-- en: 27000ce52e -->
### Fungsi Tanpa Nilai Kembalian

Fungsi yang tidak mengembalikan nilai memiliki tipe kembalian `void`:

```onion
def printMessage(msg: String): void {
  println("Message: " + msg)
}

printMessage("Hello")
```

<!-- en: adf6d2eb25 -->
### Nilai Bawaan Parameter dan Argumen Bernama

Parameter dapat mendeklarasikan nilai bawaan; pemanggil boleh menghilangkannya atau memberikan argumen menurut nama (dalam urutan apa pun). Keduanya berlaku untuk metode dan konstruktor:

```onion
def greet(name: String, greeting: String = "Hello"): String {
  return greeting + ", " + name
}

greet("kota")                  // Hello, kota
greet("kota", "Yo")            // Yo, kota
greet(greeting = "Hi", name = "kota")
```

Nilai bawaan dievaluasi di dalam metode yang dipanggil, setiap kali argumennya dihilangkan. Nilai itu dapat memakai:
- parameter yang dideklarasikan sebelumnya: `def range(from: Int, to: Int = from + 10)`
- field dan metode penerimanya, termasuk yang privat: `def f(n: Int, m: Int = this.limit)`

Nilai bawaan yang menyebut parameternya sendiri atau parameter sesudahnya adalah `E0002`.

Nilai bawaan dimiliki oleh metode yang dituju panggilan saat dikompilasi, bukan oleh kelas objeknya saat berjalan:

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

Metode subkelas dengan nama yang sama tidak pernah menggantikan nilai bawaan yang diwarisi.

<!-- en: 8d2888d715 -->
### Varargs

Parameter `Type...` di akhir mengumpulkan argumen tambahan ke dalam array; memberikan array secara langsung juga bisa:

```onion
def join(parts: String...): String {
  var r = ""
  foreach p: String in parts { r = r + p }
  return r
}

join("a", "b", "c")   // "abc"
join(existingArray)   // array passes through
```

Lambda pada posisi varargs dikonversi ke tipe elemennya, seperti di tempat lain:

```onion
def runAll(tasks: Runnable...): void {
  foreach t: Runnable in tasks { t.run() }
}

runAll(() -> println("first"), () -> println("second"))
```

<!-- en: 209b493212 -->
### Metode Ekstensi

Blok `extension` menambahkan metode ke tipe yang sudah ada, termasuk kelas Java, dan diselesaikan secara statis di tempat pemanggilan:

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}

println("hello".shout())   // HELLO!
```

Sebuah blok mendeklarasikan parameter tipenya sendiri setelah kata kunci. Parameter itu berlaku untuk tipe penerima dan setiap metode, dan panggilan menyimpulkannya dari penerima:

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

- Batas ditulis seperti pada kelas: `extension[T extends Comparable[T]] List[T]`.
- Metode boleh menambahkan miliknya sendiri: `def pairWith[U](u: U): Map[T, U]`.
- `extension[T] List[T]` di samping `extension List[Int]` membuat panggilan pada `List[Int]` menjadi ambigu (E0006), begitu pula jika di sampingnya ada `extension List`.
- Ekstensi sebuah pustaka datang bersama modulnya: `import { geo.text.* }`. Tes sebuah proyek melihat ekstensi dari `src/` tanpa impor, kecuali `src/` mendeklarasikan modul.

Metode ekstensi berikut disertakan dalam Onion dan tidak perlu diimpor. Semuanya ditulis dalam Onion (`src/main/onion/onion/prelude/Prelude.on`):

| Panggilan | Hasil |
|---|---|
| `(0..<10).step(3)` | `[0, 3, 6, 9]`: setiap nilai ke-n dari sebuah rentang |
| `m.toList` pada `Map[K, V]` | `List[Map.Entry[K, V]]`, dalam urutan map |
| `arr.toList` pada `Int[]`, `Double[]`, ... | `List[Int]`, `List[Double]`, ... |
| `m.mapValues { ... }`, `m.filter { k, v -> ... }`, ... pada `Map[K, V]` | lihat [Metode Map](../reference/stdlib.md#map-methods) |
| `xs.groupBy { ... }`, `xs.countBy { ... }` pada `List[T]` | sebuah `Map` dari setiap kunci ke elemen-elemennya, atau ke jumlahnya |
| `a.union(b)`, `a.filter { ... }`, ... pada `Set[T]` | lihat [Metode Set](../reference/stdlib.md#set-methods) |
| `(1..5).map { ... }`, `it.foldl(0) { acc, x -> ... }`, ... pada `Iterable[T]` | lihat [Metode Iterable](../reference/stdlib.md#iterable-methods) |

`extension` Anda sendiri dengan nama yang sama didahulukan daripada metode-metode ini.

<!-- en: 7473bfa133 -->
## Pernyataan Return

<!-- en: 5500bc572e -->
### Return Eksplisit

Gunakan `return` untuk keluar dari fungsi lebih awal:

```onion
def max(a: Int, b: Int): Int {
  if a > b {
    return a
  }
  return b
}
```

<!-- en: a8303a19c0 -->
### Isi Berupa Ekspresi

Untuk fungsi yang ringkas, utamakan isi berupa ekspresi dengan `=`:

```onion
def square(x: Int): Int = x * x
```

<!-- en: 140bbbf7d8 -->
## Fungsi Lokal

`def` di dalam metode, atau di dalam blok apa pun, mendeklarasikan fungsi yang hanya terlihat oleh blok itu:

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

- Ia membaca dan mengisi variabel lokal di sekitarnya (`sum` di atas).
- Ia boleh memanggil dirinya sendiri. Ia terlihat dari deklarasinya sampai akhir blok.
- Fungsi yang dideklarasikan tepat berurutan boleh saling memanggil dalam urutan apa pun ([contoh](#local-functions-that-call-each-other)).
- Di dalam blok, ia menyembunyikan fungsi atau metode lain dengan nama yang sama. Argumen yang tidak dapat diterimanya adalah kesalahan kompilasi; fungsi luarnya tidak dicoba.
- Ia adalah nilai fungsi, jadi dapat diteruskan: `val f: (Int) -> Int = fact`.
- Tanda kurung wajib ada, juga tanpa parameter: `def now(): Long = ...`.
- Parameter-parameter terakhirnya boleh memiliki nilai bawaan: `def log(text: String, level: Int = 1): void { ... }`. Nilai bawaan dihitung pada setiap panggilan yang menghilangkannya.
- Argumennya diberikan sesuai urutan, bukan dengan nama. Ia tidak menerima varargs maupun parameter tipe, tetapi parameter tipe milik metode yang melingkupinya dapat dipakai.
- Panggilan ke diri sendiri pada posisi return adalah [sebuah perulangan](#tail-recursion), seperti dalam metode: tumpukan tidak bertambah.

<!-- en: da65e290b9 -->
### Fungsi lokal yang saling memanggil

`sum` memanggil `atom`, yang dideklarasikan sesudahnya:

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

Ini berlaku untuk fungsi yang dideklarasikan tepat berurutan. Pernyataan lain di antaranya, seperti `val`, mengakhiri kelompok itu: fungsi di atasnya tidak melihat fungsi di bawahnya.

<!-- en: d0b7621d36 -->
## Ekspresi Lambda

<!-- en: f7478270b5 -->
### Sintaks Lambda

Fungsi anonim memakai sintaks `(params) -> { body }`. Panggil nilai fungsi seperti fungsi lainnya, dengan `f(args)`:

```onion
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

val result: Int = double(5)  // 10
```

Jika tipe fungsi yang dituju sudah diketahui, tipe parameternya boleh dihilangkan:

```onion
val double: (Int) -> Int = (x) -> { return x * 2; }
```

Jika tipe fungsi tidak ditulis, tipe kembaliannya disimpulkan:

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

<!-- en: 7fdd9b70b0 -->
### Lambda dengan Beberapa Parameter

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val sum: Int = add(3, 7)  // 10
```

<!-- en: 334fecef6e -->
### Lambda Tanpa Parameter

```onion
val sayHello: () -> String = () -> { println("Hello!"); return "done"; }

sayHello()
```

<!-- en: 07680e65a0 -->
### Lambda yang Memanggil Dirinya Sendiri

`val` dengan tipe fungsi boleh memakai namanya sendiri di dalam lambda:

```onion
val fact: (Int) -> Int = n -> if n <= 1 { 1 } else { n * fact(n - 1) }

println(fact(5))  // 120
```

Tipenya wajib ditulis. Jika fungsi bernama `fact` sudah dapat dijangkau, panggilan menuju fungsi itu.

<!-- en: 176abfa0c9 -->
## Closure

Lambda dapat menangkap variabel dari cakupan yang melingkupinya:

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
### Menangkap Variabel Perulangan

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
## Tipe Fungsi

Anda dapat memakai antarmuka `Function0` sampai `Function10`, atau sintaks panah `(A, B) -> R` (untuk satu parameter, tanda kurung bersifat opsional: `A -> R`):

```onion
// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

// Function with no parameters
val func0: () -> Int = () -> { return 42; }
```

Angkanya menunjukkan jumlah parameter:
- `Function0` - Tanpa parameter
- `Function1` - Satu parameter
- `Function2` - Dua parameter
- ... sampai `Function10` - Sepuluh parameter

<!-- en: 4438d4847c -->
## Fungsi Tingkat Tinggi

Fungsi yang menerima atau mengembalikan fungsi lain:

```onion
def applyTwice(f: (Int) -> Int, value: Int): Int {
  val temp: Int = f(value)
  return f(temp)
}

val increment: (Int) -> Int = (x: Int) -> { return x + 1; }
val result: Int = applyTwice(increment, 5)  // 7
```

<!-- en: 073e300c63 -->
## Fungsi Rekursif

Fungsi dapat memanggil dirinya sendiri:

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
### Rekursi Ekor

**Optimisasi Panggilan Ekor:** Onion otomatis mengoptimalkan fungsi rekursif ekor dengan mengubahnya menjadi perulangan. Ini mencegah stack overflow pada rekursi yang dalam.

Saat mengompilasi dengan `--verbose`, kompilator mencatat metode mana yang dioptimalkan untuk rekursi ekor.

Fungsi rekursif ekor dapat menangani kedalaman rekursi yang besar tanpa stack overflow:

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

**Apa itu rekursi ekor?** Panggilan rekursif berada pada "posisi ekor" jika ia adalah operasi terakhir sebelum kembali. Kompilator otomatis mengenali pola ini dan mengubah rekursinya menjadi perulangan yang efisien.

**Manfaat:**
- Mencegah `StackOverflowError` pada rekursi yang dalam
- Pemakaian tumpukan yang konstan
- Kinerja setara dengan perulangan

**Batasan:**
- Rekursi langsung dioptimalkan otomatis; rekursi timbal balik (dua metode atau lebih yang saling memanggil pada posisi ekor) *tidak* dikenali secara otomatis
- Panggilan rekursifnya harus pada posisi return (tidak ada operasi setelah panggilan)
- [Fungsi lokal](#local-functions) juga dioptimalkan, begitu pula [lambda yang memanggil dirinya sendiri](#lambda-that-calls-itself)

<!-- en: 4bd7b91da8 -->
### Rekursi Timbal Balik

Dua metode yang saling memanggil pada posisi ekor tidak tertangkap oleh pengenalan otomatis di atas: setiap panggilan menuju metode *lain*, jadi tidak pernah tampak seperti "metode yang memanggil dirinya sendiri". Tandai setiap metode dalam kelompok itu dengan `@TailRecursive` untuk mengaktifkannya; kompilator menggabungkannya menjadi satu metode mesin keadaan, bukan perulangan:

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

Kelompok itu hanya dioptimalkan jika setiap anggotanya `private`, memiliki tipe kembalian dan tipe parameter yang sama, dan setiap panggilan ekor di dalamnya menuju anggota lain dari kelompok itu. Kelompok beranotasi yang tidak memenuhi syarat ini bukan kesalahan; anotasinya hanya tidak berpengaruh, dan kompilator mengeluarkan peringatan `W0016` saat kompilasi alih-alih membiarkan `StackOverflowError` muncul kelak. Lihat [Optimisasi Panggilan Ekor](../compiler/tail-call-optimization.md#mutual-recursion-with-tailrecursive) untuk syarat lengkapnya.

<!-- en: d80357b363 -->
## Overloading Metode

Kelas dapat memiliki beberapa metode dengan nama yang sama tetapi tipe parameter berbeda:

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
## Metode Statis

Metode dapat bersifat statis (tingkat kelas), bukan tingkat instans:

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
## Contoh Fungsi

<!-- en: 542dbb6421 -->
### Fungsi Filter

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
### Fungsi Map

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
## Praktik Terbaik

<!-- en: 4cdee96386 -->
### Satu Tanggung Jawab

Setiap fungsi sebaiknya melakukan satu hal dengan baik:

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
### Nama yang Deskriptif

Gunakan nama fungsi yang jelas dan deskriptif:

```onion
// Good
def calculateTotalPrice(items: Item[]): Double { ... }
def isValidEmail(email: String): Boolean { ... }

// Bad
def calc(arr: Item[]): Double { ... }
def check(s: String): Boolean { ... }
```

<!-- en: 65833d821b -->
### Jaga Fungsi Tetap Pendek

Usahakan fungsi muat dalam satu layar:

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
## Langkah Berikutnya

- [Kelas dan Objek](classes-and-objects.md) - Metode di dalam kelas
- [Ekspresi Lambda](lambda-expressions.md) - Lambda secara mendalam
- [Contoh](../examples/functional.md) - Contoh pemrograman fungsional
