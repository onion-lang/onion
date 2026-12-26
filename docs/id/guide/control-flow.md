<!-- en: 91544410c9 -->
# Alur Kendali

Onion menyediakan beberapa konstruksi alur kendali untuk kondisi, perulangan, dan pencocokan pola.

<!-- en: f00e805083 -->
## Pernyataan Kondisional

<!-- en: 4fad95e061 -->
### Alur Kendali sebagai Ekspresi

Bentuk-bentuk alur kendali adalah ekspresi. Nilai sebuah blok adalah ekspresi terakhirnya, dan `return`/`throw`/`break`/`continue` bertipe terbawah (tidak pernah menghasilkan nilai). Perulangan bernilai `void`.

```onion
val label: String = if age >= 18 { "Adult" } else { "Minor" }

val word: String = {
  val base = "a"
  base + "!"
}
```

<!-- en: 4f3f76b076 -->
### If-Else

Eksekusi kondisional dasar:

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

Beberapa kondisi:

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
### Penugasan dalam Kondisi

Anda dapat memberi nilai dan mengujinya dalam satu ekspresi:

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
## Perulangan

<!-- en: 5247c5dcb1 -->
### Perulangan While

Jalankan selama kondisinya benar:

```onion
var count: Int = 0
while count < 5 {
  println("Count: " + count)
  count = count + 1
}
```

Keluaran:
```
Count: 0
Count: 1
Count: 2
Count: 3
Count: 4
```

<!-- en: 72fb5a5fe9 -->
### Perulangan For

Perulangan for tradisional bergaya C:

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println(i)
}
```

Sintaks: `for init; condition; update { body }`

<!-- en: d4e41addba -->
### Perulangan Do-While

Menjalankan isinya setidaknya sekali, lalu memeriksa kondisinya. `continue` melompat ke pemeriksaan, `break` keluar:

```onion
var i = 0
do {
  i = i + 1
} while i < 3
```

<!-- en: aa9b70dd48 -->
### Perulangan Foreach

Telusuri list, array, karakter-karakter sebuah String, atau apa pun yang memiliki `iterator()`:

```onion
val fruits = ["apple", "banana", "cherry"]

foreach fruit: String in fruits {
  println("Fruit: " + fruit)
}
```

Dengan koleksi:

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

Rentang ditelusuri tanpa membuat array (`a..b` menyertakan akhirnya, `a..<b` tidak), dan map diuraikan menjadi pasangan kunci/nilai:

```onion
foreach i: Int in 0..<5 { println("" + i) }     // 0 1 2 3 4

val ages = ["alice": 30, "bob": 25]
foreach (name, age) in ages {
  println(name + " is " + age)
}
```

Tanggal, `Long`, dan karakter juga punya rentang, dan `in` menanyakan apakah sebuah nilai ada di dalamnya:

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 2026-01-31, 2026-02-01
foreach c in 'a'..'e' { print(c) }                       // abcde
println(0.5 in 0.0..<1.0)                                // true
```

Elemen lain juga diuraikan, jika berupa record, entri, list, atau array:

```onion
record Point(x: Int, y: Int, z: Int)
foreach (x, y, z) in [new Point(1, 2, 3)] { println(x + y + z) }   // 6
foreach (key, value) in ["a=1", "b=2"].map { s -> s.split("=") } { println(key) }
```

<!-- en: 7de67cf867 -->
## Pencocokan Pola

<!-- en: 788164a69b -->
### Match

Pencocokan pola bergaya switch dengan beberapa nilai per kasus:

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

`match` juga dapat menghasilkan nilai:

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
### Rentang

`case 90..100 =>` menerima setiap nilai di antara kedua batas, termasuk keduanya. `80..<90` tidak menyertakan akhirnya.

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

- Batasnya dibandingkan seperti `<=` dan `<`, jadi `String` atau `LocalDate` juga bisa: `case start..end =>`.
- `null` tidak ada dalam rentang mana pun.
- Rentang tidak pernah mencakup sebuah tipe sepenuhnya, jadi `match` yang dipakai sebagai nilai tetap memerlukan `case _ =>`.

<!-- en: 9b7f23766e -->
### Nilai yang Mungkin Null

`case null =>` menerima null dari `T?`. Kasus lainnya harus mencakup sisanya, seperti untuk `T`:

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

Tanpa `case null =>` atau `case _ =>`, `match` pada `T?` adalah E0070.

<!-- en: 2ed8f76c66 -->
### Beberapa Nilai per Kasus

Kelompokkan beberapa nilai dalam satu kasus:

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
### Match dengan Ekspresi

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
### Pola Tipe, Penguraian, dan Penjaga

`match` juga mencocokkan tipe dan struktur record. Pola tipe mengikat nama baru dengan tipe yang dipersempit di cabangnya:

```onion
o match {
  case s: String => println("string of length " + s.length())
  case i: Integer => println("int " + i)
  case _ => println("something else")
}
```

Record diuraikan menurut posisi (`_` mengabaikan komponen), dan `if` menambahkan penjaga pada pola apa pun:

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

Pola dapat bersarang, termasuk pola tipe, jadi sebuah komponen dapat dipersempit di tempat dan dipakai dengan tipe yang dipersempit:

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

Komponen juga boleh berupa nilai yang dibandingkan dengan `==`: literal, `null`, `Color::RED`, atau ekspresi seperti `limit + 1`:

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

- Kasus seperti itu tidak mencakup seluruh record-nya: tanpa `case` terakhir, `match` ini adalah E0042.
- Beberapa kasus dapat bersama-sama mencakup sebuah record: `F(true, _)`, `F(false, true)`, dan `F(false, false)` tidak memerlukan `case _`.
- Nama saja selalu mengikat, jadi tulis konstanta beserta kelasnya: `Color::RED`.

Jika tipe nilai yang dicocokkan adalah antarmuka `sealed`, kompilator memeriksa kelengkapannya (E0042) dan mencantumkan subtipe yang belum tercakup; `case _` tidak diperlukan setelah semua kasus ditangani.

<!-- en: 472410891e -->
### Mencocokkan Tipe Java Bersarang

Pola tipe dapat menyebut kelas Java bersarang dengan titik, seperti dalam kode Java: `Result.Ok`, `onion.Result.Ok`, `Map.Entry`. Begitulah tipe jumlah milik pustaka standar dicocokkan per kasus: `onion.Result` (`Ok`/`Err`), `onion.Outcome` (`Ok`/`Bad`), dan `onion.Option` (`Some`/`None`):

```onion
def describe(r: Result[Int, String]): String = r match {
  case o: Result.Ok => "ok " + (o.value() + 1)    // o: Result.Ok[Int, String]
  case e: Result.Err => "failed: " + e.error()
}
```

Pengikatannya memulihkan argumen tipe dari nilai yang dicocokkan, seperti pada `enum` Onion, jadi `o.value()` adalah `Int` dan `e.error()` adalah `String`. Ketiga antarmuka itu adalah antarmuka Java `sealed`, dan pemeriksaan kelengkapan juga membaca daftar `permits` kelas Java: hilangkan `Result.Err` di atas dan match itu menjadi E0042; jika kedua kasus ada, `case _` tidak diperlukan. Hal yang sama berlaku untuk hierarki sealed dalam jar Anda sendiri.

Kelas bersarang juga dapat diimpor dengan nama bertitiknya, dengan atau tanpa alias, lalu dipakai dengan nama sederhananya:

```onion
import {
  onion.Result.Ok
  onion.Result.Err as Failed
}
```

Nama bertitik dibaca seperti di Java: awalan terpanjang yang menamai kelas tingkat atas yang dipilih, dan sisanya adalah kelas anggota di dalamnya. Jadi `a.b.C.D` adalah `D` di dalam kelas `a.b.C` sebelum dianggap `C.D` di dalam kelas `a.b`. Anggota yang tidak dikenal (`Result.Okk`) adalah E0003 dengan saran dari anggota kelas luarnya (`did you mean: Result.Ok`).

Penguraian menerima record apa pun, termasuk dari pustaka yang sudah dikompilasi, ditulis dengan nama bertitiknya: `case Result.Ok(v) => v`.

<!-- en: 93dbef94cc -->
### Pola Regex

Literal regex adalah pola kelas satu: `case re"..." (g1, g2)` mencocokkan `String` dengan regex yang **berjangkar** (seluruh string harus cocok) dan mengikat grup tangkapannya sebagai variabel lokal `String`. Penjaga dapat memakai grup yang terikat:

```onion
request match {
  case re"GET (\S+) HTTP/(\S+)" (path, ver) => handleGet(path, ver)
  case re"POST (\S+)" (path) => handlePost(path)
  case re"(\d+)-(\d+)" (lo, hi) if Integer::parseInt(lo) < 20 => low(lo, hi)
  case re"PING" => pong()   // exact-match test
  case _ => bad()
}
```

Karena polanya berupa literal, ia divalidasi saat kompilasi: regex yang salah bentuk adalah E0059 dan ketidakcocokan jumlah grup dengan nama adalah E0060. Isinya mentah, jadi `\d` tidak perlu di-escape dua kali.

<!-- en: 2a48c18871 -->
## Notasi Do (Komposisi Monadik)

Notasi do menyediakan sintaks yang bersih untuk merangkai operasi pada tipe monadik seperti `Option`, `Result`, dan `Future`. Notasi ini diterjemahkan menjadi panggilan `flatMap`/`map`.

<!-- en: 64e9a022f0 -->
### Sintaks Dasar

```onion
do[MonadType] {
  x <- expr1   // Bind: extract value from monad
  y <- expr2   // Chain multiple bindings
  yield result   // Return: wrap result in monad
}
```

<!-- en: ee371df477 -->
### Dengan Option

Rangkai operasi yang mungkin gagal:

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
### Dengan Result

Tangani kesalahan dengan rapi:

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
### Dengan Future

Susun operasi asinkron:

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
### Dengan List (List Comprehension)

`do[List]` menelusuri setiap kombinasi pengikatannya, yaitu sebuah list comprehension:

```onion
val pairs = do[List] {
  x <- [1, 2]
  y <- ["a", "b"]
  yield x + y
}
// [1a, 1b, 2a, 2b]
```

<!-- en: f6d7b5825a -->
### Nilai Antara dan Efek Samping

Blok do hanya berisi pengikatan `x <- expr` dan satu `yield` di akhir. Tidak ada `val`/`var` dan tidak ada pernyataan yang berdiri sendiri.

- Untuk memberi nama pada nilai antara, ikatlah: `doubled <- Option::some(x * 2)`.
- Dalam `do[Result]`, `y <- Result::ok(e)` (atau `Result::successful(e)`) sama dengan `val y = e`; tipe kesalahan blok itu lalu berasal dari pengikatan lainnya. Ini hanya berlaku untuk `onion.Result`, bukan untuk kelas Anda sendiri yang bernama `Result`.
- Untuk menjalankan efek samping, letakkan di blok `yield`, sebelum hasilnya.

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

Keluaran:
```
Valid: 42
42
```

<!-- en: a22c073db5 -->
### Berhenti pada Kesalahan

Jika ada langkah yang gagal, seluruh blok do berhenti:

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
## Break dan Continue

<!-- en: 27e7f3b3b4 -->
### Pernyataan Break

Keluar dari perulangan lebih awal:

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
### Pernyataan Continue

Lompat ke iterasi berikutnya:

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  if i % 2 == 0 {
    continue  // Skip even numbers
  }
  println(i)  // Print odd numbers only
}
```

Keluaran: `1 3 5 7 9`

<!-- en: 1837eea4d8 -->
### Break dan Continue Berlabel

Perulangan dapat diberi label: `name: while ...`, `name: for ...`, `name: foreach ...`, atau `name: do { ... } while ...`. `break name` / `continue name` (labelnya harus pada baris yang sama dengan `break`/`continue`) menuju perulangan luar tersebut, bukan yang paling dalam. Inilah satu-satunya cara untuk keluar dari, atau melanjutkan, perulangan luar dari dalam perulangan bersarang. Menyebut label yang bukan milik perulangan luar mana pun adalah `[E0058]`.

`break name` keluar sepenuhnya dari perulangan berlabel:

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

Keluaran:
```
0,0
0,1
0,2
1,0
```

`continue name` melewati sisa kedua isi perulangan dan langsung ke iterasi berikutnya dari perulangan berlabel:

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

Keluaran:
```
0,0
1,0
2,0
```

`break`/`continue` berlabel juga keluar dengan benar dari blok `synchronized` dan `try` (termasuk try-with-resources) yang ada di antaranya dan perulangan berlabel: monitor dilepas dan sumber daya ditutup persis seperti saat keluar secara normal.

<!-- en: f1798268cb -->
## Penanganan Exception

<!-- en: db5b2636c7 -->
### Try-Catch

Tangani exception dengan blok try-catch:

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
### Beberapa Blok Catch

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
### Multi-Catch

Satu penangan untuk beberapa tipe exception:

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

Sumber daya yang dideklarasikan dalam tanda kurung setelah `try` ditutup otomatis saat blok berakhir, baik secara normal maupun karena exception. Beberapa sumber daya ditutup dalam urutan terbalik dari deklarasinya; `catch`/`finally` digabungkan seperti biasa:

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

Tipe sumber dayanya memerlukan metode `close(): void` (`AutoCloseable` / `Closeable` dari Java langsung dapat dipakai).

<!-- en: d81e833c93 -->
### Mengakses Informasi Exception

```onion
try {
  val result: Int = 10 / 0
} catch e: ArithmeticException {
  println("Error: " + e.getMessage())
  println("Type: " + e.getClass().getName())
}
```

<!-- en: aae7097a88 -->
## Praktik Terbaik Alur Kendali

<!-- en: 9d3767a844 -->
### Keluar Lebih Awal

Gunakan return lebih awal untuk mengurangi penyarangan:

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
### Klausa Penjaga

Validasi prasyarat lebih awal:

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
### Hindari Penyarangan yang Dalam

Utamakan kode yang datar daripada kondisi yang bersarang dalam:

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
## Langkah Berikutnya

- [Fungsi](functions.md) - Definisi fungsi dan lambda
- [Kelas dan Objek](classes-and-objects.md) - Pemrograman berorientasi objek di Onion
- [Contoh](../examples/basic.md) - Lihat alur kendali dalam praktik
