<!-- en: 592c9d6056 -->
# Membuat Skrip

Onion dibuat untuk menggantikan skrip shell yang sudah terlalu besar untuk bash. Halaman ini memperkenalkan perangkat pembuatan skrip dari awal sampai akhir.

<!-- en: 275a0da261 -->
## Menjalankan Skrip

```bash
onion script.on arg1 arg2     # compile in memory and run
onion --watch script.on       # rerun on every save
onion repl                    # interactive REPL
```

Skrip dapat memakai shebang:

```onion
#!/usr/bin/env onion
println("hello")
```

Pernyataan tingkat atas berjalan berurutan; `args` berisi baris perintah. Kesalahan kompilasi keluar dengan status bukan nol.

<!-- en: fa4e5194d6 -->
## Argumen Baris Perintah

```onion
val opts = Args::parse(args)

if opts.flag("verbose") { ... }          // --verbose (-v is flag("v"))
val out = opts.option("output", "a.txt") // --output=x or --output x
val n = opts.intOption("count", 1)       // numeric with default
val files = opts.positional()            // everything else
```

Tanyakan `flag(..)` dan `option(..)` **sebelum** `positional()`. `--verbose a.txt` bisa berarti flag ditambah berkas, atau opsi dengan nilai; pengurai memutuskannya saat Anda bertanya. Jika hanya `flag("verbose")` yang ditanyakan, `a.txt` kembali ke `positional()`. Jika `positional()` dibaca lebih dulu, `a.txt` belum ada di sana.

<!-- en: c64dc96ceb -->
## Menjalankan Perintah Eksternal

```onion
val branch = Proc::run("git", "branch", "--show-current")  // capture stdout, throw on failure

val r = Proc::capture("sh", "-c", "ls missing")            // never throws
if r.failed() { println(r.stderr()) }

val code = Proc::exec("make", "build")                     // inherit console, exit status
```

Varian `Proc::runIn(dir, ...)` menerima direktori kerja. `Proc::command("make").eachLine { l -> ... }` memberikan keluaran begitu tiba, dan `Proc::command("node", "api.js").start()` menjalankan perintah [di samping skrip](../reference/stdlib.md#proc-module).

<!-- en: 5c0426ca91 -->
## Pertanyaan, Warna, dan Kemajuan

```onion
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }
if Terminal::confirm("Start on #{port}?", true) { println(Terminal::green("started")) }
Terminal::progress("Copying", Files::glob(".", "*.txt")) { f -> Files::copy(f, f + ".bak") }
```

Semuanya berperilaku baik di dalam pipe dan CI: tanpa warna, tanpa bilah, dan pertanyaan yang punya jawaban siap pakai memakai jawaban itu. Lihat [modul Terminal](../reference/stdlib.md#terminal-module).

<!-- en: fcc4af613c -->
## Berkas dan Glob

```onion
val text = Files::readText("config.txt")
Files::writeText("out.txt", text.toUpperCase())

foreach f: String in Files::glob(".", "*.on") {
  println(f)
}
Files::glob("src", "**/*.java")    // recursive
```

<!-- en: 74f8e50199 -->
## JSON dan HTTP

```onion
val body = Http::get("https://api.github.com/repos/onion-lang/onion")
val v = Json::value(body)
println(v["name"].asString() + " stars=" + v["stargazers_count"].asInt())
```

`Json::value` mengembalikan nilai yang dapat ditelusuri: masuk ke objek dan array dengan indeks, lalu konversikan dengan `asString` / `asInt` / `asDouble` / `asBoolean`; `isNull()` melaporkan jalur yang tidak ada alih-alih melempar exception.

<!-- en: ebf03e4cff -->
## Literal Berawalan

`re"..."` / `file"..."` / `http"..."` adalah literal string MENTAH (garis miring terbalik dibiarkan apa adanya, tanpa menulis `\\d`) yang diterjemahkan menjadi panggilan `re(...)`, `file(...)`, `http(...)`:

```onion
val p    = re"\d+-\d+"                        // compiled Pattern
val rows = file"data.csv".csvRows()           // read + RFC 4180 parse, header-mapped
val text = file"notes.txt".text()             // also: lines() / json() / write() / append()
val body = http"https://api.example.com".get() // also: getJson() / post() / postJson()
```

Bentuk literal dan bentuk fungsi setara, jadi untuk nilai dinamis cukup gunakan `file(path)`.

Awalannya tidak terbatas pada `re`/`file`/`http`: **pengenal apa pun** yang langsung diikuti string mentah adalah literal berawalan yang diterjemahkan menjadi `prefix("...")`. Jadi Anda dapat membuat awalan sendiri dengan mendefinisikan fungsi bernama itu, tanpa mekanisme lain:

```onion
def sql(query: String): String = "[SQL] " + query.trim()
def money(raw: String): Double = Double::parseDouble(raw.substring(1))

sql"SELECT * FROM users WHERE id = 5"   // -> sql("SELECT ...")
money"$19.99"                            // -> money("$19.99") -> 19.99
```

Pengenal harus menempel pada tanda kutip (`prefix"..."`); dengan spasi (`prefix "..."`) ia hanyalah pengenal biasa yang diikuti string. Kata kunci cadangan yang langsung diikuti string tidak terpengaruh: `return"x"` tetap `return "x"`, bukan panggilan berawalan. Awalan yang tidak didefinisikan adalah kesalahan "metode tidak ditemukan" biasa, bukan kesalahan leksikal.

<!-- en: d2171cc26b -->
## Record dengan Pola

Pasang regex pada record, dan pengurai bertipe diturunkan dari bentuknya; grup tangkapan dikonversi ke tipe komponennya:

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val hits = Access::parseAll(file"access.log".text())   // List[Access], bad lines skipped
val one  = Access::parse(line)                          // Access? (null on no match)
```

Untuk mengetahui mengapa sebuah baris gagal, alih-alih hanya mendapat `null`, gunakan klausa `shape`. Panduan shape memiliki tabel tentang [mana yang sebaiknya dipakai](shapes.md#from-re-or-shape).

<!-- en: 6014fea5de -->
## Menurunkan Serialisasi dengan `derive!`

`derive!(Json)` / `derive!(Yaml)` menghasilkan kedua arah sebuah format dari bentuk record, tanpa serializer yang ditulis tangan. `derive!` adalah makro (`!` menandai ekspansi di tempat pemakaian), bukan type class. Tulis dengan `u.toJson()`, dan baca dengan `User::fromJson(s)`.

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

u.toJson()                   // {"name":"ko","age":3}
val a = User::fromJson(s)    // User?  (null on bad input)
u.toYaml()                   // name: ko\nage: 3
val b = User::fromYaml(s)    // User?
```

Semua format berbagi satu inti `toMap` / `fromMap`, jadi menambah format hanya memerlukan tipe pustaka standar dengan `parse` / `stringify` atas `Map` bersama itu; makronya tidak berubah. `derive!(...)` dan klausa `from re"..."` boleh ada pada satu record. Tipe komponen yang didukung adalah skalar String / Int / Long / Double / Float / Boolean / Short / Byte, enum, nilai `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, dan `T?`-nya; daftar atau record bersarang adalah kesalahan kompilasi (E0062). Penanda yang tidak dikenal adalah E0063.

<!-- en: 57c99ab3eb -->
## Pemeriksaan yang Dijalankan Build

Setiap kali membangun skrip, kompilator menjalankan `static def` yang mengembalikan `Boolean` dan menyatakan `ensures result`. Spesifikasinya berada di samping kode, bukan di rangkaian pengujian terpisah:

```onion
record Pt(x: Int, y: Int) from re"(-?\d+),(-?\d+)" {
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::parse(Pt::format(p)) == p
  static def parsesThreeFour(): Boolean
    ensures result
    = Pt::parse("3,4") == new Pt(3, 4)
}
```

- **Tanpa parameter:** metode harus mengembalikan `true`.
- **Dengan parameter:** kompilator membuat nilai sampel, dan metode harus mengembalikan `true` untuk semuanya. `roundtrip` memeriksa bahwa `parse` membaca kembali apa yang ditulis `format`.
- **Pemeriksaan yang gagal** adalah kesalahan kompilasi (E0113). Pesannya menampilkan nilai yang gagal.
- **Tipe parameter yang tidak dapat dibuat sampelnya** juga E0113, bukan dilewati diam-diam.

<!-- en: 3ba22ea000 -->
## Operator Pipeline

`e |> f` memanggil `f(e)`; `e |> f(a)` menyisipkan `e` sebagai argumen pertama. Baris baru sebelum `|>` melanjutkan pipeline:

```onion
file"access.log".lines()
  .map { l -> classify(l) }
  .groupBy { c -> c }
  .mapValues { xs -> xs.size }
  |> println
```

<!-- en: 12f5a57859 -->
## CLI Otomatis

`main` tingkat atas dengan parameter bertipe menurunkan seluruh antarmuka baris perintahnya: parameter wajib bersifat posisional, parameter dengan nilai bawaan menjadi flag `--name` (nilai bawaan `Boolean` menjadi sakelar), dan baris cara pakai dibuat saat terjadi kesalahan:

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void {
  var msg = "hello " + name + " x" + count
  if loud { msg = msg.toUpperCase() }
  println(msg)
}
```

```console
$ onion greet.on world --count 5 --loud
HELLO WORLD X5
$ onion greet.on world --count=5 --loud     # --name=value form works too
HELLO WORLD X5
$ onion greet.on --help                      # prints usage and exits 0
usage: greet.on <name> [--count VALUE] [--loud] [--help]
$ onion greet.on
error: missing argument: name
usage: greet.on <name> [--count VALUE] [--loud] [--help]
```

Flag menerima `--name value` maupun `--name=value`; `--help` (atau `-h`) mencetak cara pakai yang dibuat lalu keluar. Parameter camelCase juga menjadi flag kebab-case: `def main(makeSample: Boolean = false)` menerima `--make-sample` (ditampilkan pada cara pakai) dan `--makeSample`.

Sebuah `List` menerima beberapa nilai. Tanpa nilai bawaan, ia mengumpulkan argumen yang tersisa; dengan nilai bawaan, ia menjadi flag yang boleh diulang:

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void {
  println("#{files.size} files, tags #{tags}, depth #{depth}")
}
```

```console
$ onion index.on a.md b.md --tags x --tags y
2 files, tags [x, y], depth 3
```

`Int` yang dikembalikan `main` adalah kode keluar, sehingga shell atau job CI dapat mengetahui kegagalan:

```onion
def main(path: String): Int {
  if !Files::exists(path) {
    System::err.println("no such file: " + path)
    return 1
  }
  println(Files::readLines(path).size)
  return 0
}
```

<!-- en: eccfe8ed0f -->
## Menggabungkan Semuanya

```onion
#!/usr/bin/env onion
record Hit(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

def main(log: String, minStatus: Int = 500): void {
  Hit::parseAll(file(log).text())
    .filter { h -> h.status() >= minStatus }
    .groupBy { h -> h.path() }
    .mapValues { xs -> xs.size }
    |> println
}
```
