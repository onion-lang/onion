<!-- en: 0adba3b5cc -->
# Onion dengan Agen AI

Agen AI seperti Claude Code atau Codex menebak Onion dari Java, Scala, dan Kotlin, dan tebakannya salah. `onion mcp` memungkinkannya bertanya: memeriksa kode, mencari metode, dan membaca dokumentasi versi yang Anda pasang.

<!-- en: 8b91556a0a -->
## Menyiapkannya

Pasang Onion yang lebih baru dari 0.170.0, lalu plugin untuk agen Anda:

| Agen | Yang harus dilakukan |
|---|---|
| Claude Code | `claude plugin marketplace add onion-lang/onion`, lalu `claude plugin install onion@onion-lang` |
| Codex | `codex plugin marketplace add onion-lang/onion`, lalu `codex plugin add onion@onion-lang` |
| Antigravity | `git clone --depth 1 https://github.com/onion-lang/onion`, lalu `agy plugin install ./onion/plugins/onion` |
| Lainnya | Mulai `onion` dengan argumen `mcp`, melalui masukan dan keluaran standar |

Plugin ini membawa:

| Bagian | Fungsinya | Di mana |
|---|---|---|
| Skill | Mengajarkan bahasa ini dalam satu halaman, hanya saat agen menulis Onion | Ketiganya |
| Server MCP | Alat-alat di bawah | Ketiganya |
| Pemeriksaan setelah setiap penyuntingan | Menjalankan `onion check` pada proyek dan menyerahkan kesalahannya kepada agen, yang memperbaikinya tanpa bertanya | Claude Code, Codex |
| Server bahasa | Buka definisi, cari referensi | Claude Code |

- **Codex bertanya sekali** apakah pemeriksaan ini dipercaya. Lihat dengan `/hooks`.
- **Pemeriksaan ini tidak mengatakan apa pun** jika tidak ada kesalahan, dan tidak memulai apa pun untuk berkas selain `.on`.
- **Tanpa plugin,** `claude mcp add onion -- onion mcp` atau `codex mcp add onion -- onion mcp` hanya menambahkan alat-alatnya.

Untuk berbagi alat ini dengan semua yang mengerjakan proyek, commit `.mcp.json` di direktori teratas proyek:

```json
{
  "mcpServers": {
    "onion": { "command": "onion", "args": ["mcp"] }
  }
}
```

`onion` harus ada di `PATH`. Jika tidak, tulis path lengkapnya.

<!-- en: 5e963057cd -->
## Yang didapat agen

| Alat | Fungsinya |
|---|---|
| `check` | Kesalahan dan peringatan dari cuplikan, berkas, atau seluruh proyek. Tidak menjalankan apa pun |
| `run` | Menjalankan cuplikan, skrip, atau proyek; mengembalikan kode keluar dan keluarannya |
| `test` | Menjalankan pengujian proyek, atau yang bernama tertentu |
| `debug` | Menjalankannya dan menampilkan variabel: pada exception, pada suatu baris, atau untuk setiap baris sebuah fungsi |
| `members` | Metode sebuah tipe beserta tanda tangannya, seperti milik `List[Int]` |
| `docs` | Mencari di dokumentasi ini dan mengembalikan bagian yang menjawab. Juga satu halaman, atau satu bagiannya |
| `explain` | Arti sebuah kode kesalahan |

- **Path relatif** dimulai dari direktori tempat server dimulai.
- **`run`, `test`, dan `debug` menjalankan kode dengan hak akses Anda.** Agen biasanya bertanya sebelum memanggilnya. `onion mcp --read-only` meniadakannya.
- **Semuanya berhenti sendiri:** setelah 60 detik, atau batas yang diberikan agen, hingga 10 menit. Keluaran dipotong pada 30.000 byte untuk setiap aliran.
- **`check` dapat mengunduh** pustaka yang disebutkan proyek atau baris `//> using dep`.

<!-- en: 6e2185b66c -->
## Petunjuk untuk proyek

Agen lebih dulu membaca berkas seperti `AGENTS.md` atau `CLAUDE.md`. Beberapa baris sudah cukup:

```markdown
This project is written in Onion. Before writing it, load the onion skill, or read
the page tools/ai-agents, section "The language on one page", with the `docs` tool of the onion MCP server.
After each edit run `onion check`. Before you finish run `onion test`.
When a result is wrong, look at the variables with `onion debug` instead of adding println.
```

<!-- en: 4c4c33ec92 -->
## Melihat ke dalam program

Agen tidak dapat mengeklik di dalam debugger. `debug` menjawab dalam satu pemanggilan: ia menjalankan program, mencatat variabel di tempat yang diminta, lalu melanjutkan.

| Pertanyaannya | Argumennya |
|---|---|
| Mengapa melempar exception? | `{"path": "cart.on"}` |
| Berapa nilai-nilainya di sini? | `{"path": "cart.on", "at": ["7 if sum > 100"]}` |
| Baris mana yang membuat hasilnya salah? | `{"path": "cart.on", "trace": ["total"]}` |
| Mengapa pengujian ini gagal? | `{"tests": ["empty cart"], "at": ["cart.on:7"]}` |
| Di mana ia macet? | `{"path": "cart.on", "timeoutSeconds": 5}` |

Baris perintah memiliki hal yang sama: [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).

<!-- en: a5489367f7 -->
## Bahasa ini dalam satu halaman

Program ini dapat dijalankan apa adanya. Isinya bagian yang paling berbeda dari Java, Scala, dan Kotlin.

```onion
import {
  java.time.LocalDate
  java.util.concurrent.ConcurrentHashMap as Table
}

// Values. Types are inferred; `var` can change.
val name: String = "Onion"
var count = 0
val big = 42L
val maybe: String? = System::getenv("HOME")       // `?`: may be null
val home = maybe ?: "/tmp"                        // a default instead of null
val length = maybe?.length()                      // null when maybe is null
println("#{name} has #{count + 1} user in #{home}, #{length}")

// Control flow: no parentheses around the condition. `if` and `match` are also expressions.
val size = if big > 10L { "large" } else if big > 5L { "medium" } else { "small" }
foreach i in 1..3 { count += i }
for var i: Int = 0; i < 3; i++ { if i == 1 { continue } }
while count > 0 { count -= 1 }

// Collections. A List and a Map read and write with [].
val xs = [3, 1, 2]
val ages = ["ann": 31, "bob": 25]
val none: Map[String, Int] = [:]
println(xs[0] + xs.size)
println(xs.map { x -> x * 2 }.filter { x -> x > 2 }.sorted())
foreach (person, age) in ages { println(person + " " + age) }
val table = new Table[String, Int]()

// Functions. The last expression is returned only from an expression body and a lambda.
def add(a: Int, b: Int = 1): Int = a + b
def sign(n: Int): String {
  if n < 0 { return "-" }
  return "+"
}
val twice: Int -> Int = x -> x * 2
println(add(b = 5, a = twice(2)) + sign(-1))

// Types. A member section starts with `public:` or `private:`; before it, members are private.
interface Greeter { def greet(who: String): String }
class Polite(val prefix: String) conforms Greeter {
  var used: Int = 0
public:
  def greet(who: String): String {
    used += 1
    return prefix + ", " + who
  }
  static def standard(): Polite = new Polite("Hello")
}
println(Polite::standard().greet("Ann"))

// Records have accessor methods. An enum with `case`s is a closed set of records.
record Point(x: Int, y: Int)
println(new Point(1, 2).copy(y = 9).y())
enum Shape {
  case Circle(radius: Double)
  case Square(side: Double)
}
def area(s: Shape): Double = s match {
  case Circle(r) => 3.14 * r * r
  case q: Square => q.side() * q.side()
}
def word(n: Int): String = n match {
  case 1 | 2 => "few"
  case _ => "many"
}
def kind(v: Object?): String = v match {
  case s: String if s.isEmpty() => "empty"
  case s: String => s
  case _ => "other"
}
println(area(new Circle(1.0)) + kind("text") + word(2))

// Errors.
try {
  println(Integer::parseInt("x"))
} catch e: NumberFormatException {
  println("not a number: " + e.getMessage())
} finally { println(LocalDate::of(2026, 1, 2)) }

// JSON, read into a typed value.
record User(name: String, tags: List[String]) { shape doc = json }
User::doc().parse("{\"name\": \"ann\", \"tags\": [\"a\"]}") match {
  case ok: Outcome.Ok => println(ok.value().name())
  case bad: Outcome.Bad => println(bad.defects())
}

// Files. The other modules are listed in reference/stdlib.
if Files::exists("data.csv") { println(file"data.csv".csvRows()) }
```

<!-- en: 24b4f64f7a -->
### Kesalahan umum

| Salah | Onion |
|---|---|
| `if (x > 0) { }`, `switch`, `x ? a : b` | `if x > 0 { }`, `x match { case ... => ... }`, `if x { a } else { b }` |
| `List<String>`, `int`, `String \| null` | `List[String]`, `Int`, `String?` |
| `Files.readText(p)`, `System.out` | `Files::readText(p)`, `System::out` |
| `(String) x`, `x as String.length()` | `(x as String).length()` |
| `x => x * 2` di dalam lambda | `x -> x * 2`; `=>` milik `case` |
| `list.stream().map(f).collect(...)` | `list.map(f)` |
| `"$name"`, `"${name}"` | `"#{name}"` |
| `class A : B`, `implements I` | `class A extends B conforms I` |
| `A(int x) { }` sebagai konstruktor | `def this(x: Int) { }` |
| `point.x` pada record | `point.x()` |
| `x ?? y` | `x ?: y` |
| `import java.util.*;` | `import { java.util.* }` |

<!-- en: e5c5a1cc5b -->
## Memeriksa dari agen lain

`onion check --hook` membaca apa yang baru saja dilakukan agen, sebagai JSON di masukan standar, dan memeriksa berkas `.on` yang disebutkannya. Jika ada kesalahan, ia mencetaknya ke standard error dan keluar dengan `2`.

| Agen | Peristiwa yang dibacanya |
|---|---|
| Claude Code | `{"tool_input": {"file_path": "/work/cart.on"}}` |
| Codex | `{"cwd": "/work", "tool_input": {"command": "*** Update File: cart.on ..."}}` |

<!-- en: e0d1c58e29 -->
## Tanpa MCP

Jawaban yang sama tersedia dari baris perintah: [`onion check`](project-cli.md#onion-check) dengan `--format json`, [`onion explain`](project-cli.md#onion-explain), dan [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).
