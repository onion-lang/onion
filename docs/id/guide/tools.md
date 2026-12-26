<!-- en: 46413d8519 -->
# Tool dan Kapabilitas

`tool` adalah fungsi yang memiliki batas: ia menyatakan di muka apa yang boleh dilakukannya terhadap dunia di luar program, dan kompilator memastikan ia menepatinya.

```onion
tool ingest(src: String, dst: String): Int
  requires { read(src), write(dst) }
{
  val data = Files::readText(src)
  Files::writeText(dst, data)
  return 0
}
```

Klausa `requires` mencantumkan *kapabilitas*: efek yang boleh dilakukan isinya, masing-masing dapat dikaitkan dengan parameter yang menjadi jalannya. Jika isinya, atau apa pun yang dipanggilnya secara tidak langsung sekalipun, melakukan efek yang tidak dideklarasikan klausa itu, program tidak dapat dikompilasi.

<!-- en: 4fc16c5691 -->
## Kesepakatannya: inferensi di mana-mana, deklarasi di batas

Fungsi biasa tidak pernah membawa anotasi efek. Kompilator menyimpulkan apa yang dapat dilakukan setiap fungsi dengan melihat isinya dan menggabungkannya lintas panggilan ([referensi efek](../reference/effects.md) menjelaskan kosakata dan analisisnya). Anda mendeklarasikan efek tepat di satu tempat, yaitu batas `tool`, dan pemeriksaannya membandingkan deklarasi dengan hasil inferensi:

```onion
def helper(msg: String): void {
  IO::println(msg)          // inferred: console — no annotation needed
}

tool speak(msg: String): Int
  requires { console }      // declared once, at the boundary
{
  helper(msg)               // covered: helper's inferred console is inside the clause
  return 0
}
```

Tidak ada polimorfisme efek, tidak ada variabel efek dalam tanda tangan biasa, tidak ada handler. Pembatasan itu disengaja: tujuannya adalah janji yang dapat diperiksa di tepi program, bukan sistem efek untuk seluruh bahasa.

<!-- en: 26be005acf -->
## Seperti apa pelanggarannya

Tool yang hanya mendeklarasikan `read` lalu menulis tidak dapat dikompilasi, dan diagnostiknya menyebut efeknya, yang dipanggil, dan panggilan persis yang membawanya masuk:

```
ingest.on:5:10: [E0077] tool `sneaky` performs `write` here (calling
onion.Files::writeText) but does not declare it. Add `write` to its
`requires { ... }` clause.
  5 |   Files::writeText(dst, data)
    |          ~~~~~~~~~~~~~~~~~~~~
```

Pemeriksaannya juga jujur ke arah sebaliknya. Kapabilitas yang tidak dapat dipakai isinya adalah kesalahan, bukan hiasan: tool yang mengklaim `net` tetapi tidak pernah menyentuh jaringan mengklaim berlebihan, dan mendapat `E0078`. Kapabilitas yang tidak ada dalam kosakata, atau yang menyebut parameter yang tidak dimiliki tool, adalah `E0079`.

<!-- en: 661ba159e6 -->
## `unknown` harus diakui, bukan diabaikan

Metode Java yang tidak dapat dijamin oleh tabel efek memiliki efek yang *tidak diketahui*: tidak ada tabel yang mampu mencakup JDK beserta setiap jar di classpath. Menganggap yang tidak diketahui sebagai terlarang akan mematikan interoperabilitas; menganggapnya tidak berbahaya akan menjadikan jaminannya bohong. Karena itu `unknown` merambat seperti efek lain dan harus diakui secara eksplisit di batas:

```onion
import { java.util.Random; }

tool roll(): Int
  requires { unknown }      // says out loud: this body calls code I cannot vouch for
{
  return new Random().nextInt()
}
```

Tanpa klausa itu, tempat pemanggilan mendapat `E0077` yang menyebut `unknown`. Dengan klausa itu, kontrak tool menjadi benar: "ini melakukan sesuatu yang tidak dapat dibatasi oleh analisis."

<!-- en: e5539d9ba4 -->
## Biaya tool saat berjalan: tidak ada

Efek diperiksa selama pemeriksaan tipe dan dihapus di sana. `tool` dikompilasi menjadi bytecode yang persis sama dengan fungsi yang setara; rangkaian pengujian kompilator memastikannya dengan membongkar keduanya dan membandingkan instruksi demi instruksi. Batas itu adalah janji saat kompilasi, bukan sandbox saat berjalan: memanggil tool tidak menambah biaya, dan saat berjalan ia tidak menghentikan apa pun. Jaminannya lebih sempit dan lebih berguna: *tool yang berhasil dikompilasi tidak dapat diam-diam melakukan lebih dari yang dinyatakan deklarasinya*.

<!-- en: 3b0f24eeab -->
## Dua rincian yang perlu diketahui

Efek sebuah closure dibebankan pada fungsi yang *membuatnya*, bukan yang akhirnya memanggilnya. Jika sebuah tool membuat lambda yang mencetak, tool itu memerlukan `console` meskipun lambda-nya hanya dipanggil di tempat lain; tempat pembuatan adalah tempat yang selalu dapat dilihat pemeriksa.

Selain itu, `tool` dan `requires` adalah kata kunci lunak: hanya `tool name(` yang membuka deklarasi dan hanya `requires {` yang membuka klausa, jadi keduanya tetap dapat dipakai sebagai pengenal biasa dalam kode yang ada.

<!-- en: 724fefb8fb -->
## Dari deklarasi ke baris perintah

Skrip yang mendeklarasikan tool di tingkat atas, dan tidak memiliki `main` sendiri maupun pernyataan tingkat atas, *adalah* program baris perintah. Kompilator menurunkan semuanya dari deklarasi. Di sini `ingest` juga menerima `count: Int = 3` dan `loud: Boolean = false`, serta mendeklarasikan `console`:

```bash
$ onion ingest.on --contract
[{"tool":"ingest",
  "params":[{"name":"src","type":"String","role":"positional"},
            {"name":"dst","type":"String","role":"positional"},
            {"name":"count","type":"Int","role":"flag","default":"3"},
            {"name":"loud","type":"Boolean","role":"switch","default":"false"}],
  "returns":"Int",
  "capabilities":["read(src)","write(dst)","console"]}]

$ onion ingest.on --help
usage: ingest.on <src> <dst> [--count <Int>] [--loud]
  <src>                   String
  <dst>                   String
  --count <int>           Int (default: 3)
  --loud                  Boolean (default: false)
  requires: read(src), write(dst), console
  --plan                  show what a run would do, without doing it
  --contract              print the machine-readable contract
  --help, -h              show this help
```

Kontrak adalah satu-satunya sumber. `--contract` mencetaknya apa adanya agar dapat dibaca agen; `--help`, penguraian flag, konversi tipe, dan pesan kesalahan semuanya diturunkan darinya saat berjalan, dan panggilan bertipe ke tool Anda diturunkan dari deklarasi yang sama saat kompilasi. Parameter wajib bersifat posisional; parameter dengan nilai bawaan menjadi flag `--name` (`--count 5` atau `--count=5`); nilai bawaan `Boolean` menjadi sakelar. Parameter camelCase menerima flag kebab-case selain namanya sendiri: `maxRows` adalah `--max-rows` atau `--maxRows`, dan `--help` menampilkan bentuk kebab-case; dua parameter yang akan berbagi satu flag (`parseURL` dan `parseUrl`) adalah kesalahan kompilasi (`E0093`). Nilai bawaan yang tidak diberikan di baris perintah dievaluasi sebagai ekspresi aslinya, di dalam bahasa; nilainya tidak pernah diubah bolak-balik lewat string.

Penguraian dan konversi tipe di balik `--help` dan penanganan flag adalah kode hasil pembuatan yang memanggil `onion.Cli`, modul runtime tingkat lebih rendah yang juga dapat dipakai langsung; lihat [Modul `Cli`](../reference/stdlib.md#cli-module) di referensi pustaka standar.

Nilai bawaan yang bukan literal (misalnya `= retries() + 1`) tidak memiliki nilai yang dapat dikutip kontrak, jadi entrinya membawa `"defaultComputed":true` alih-alih kunci `"default"`. `--help` menjelaskannya sebagai `(default: computed at call time)`, dan `--plan` melaporkan operan yang tidak diisi dan terkait dengan parameter seperti itu sebagai nilai bawaan yang dihitung, alih-alih mengarang atau menghilangkan nilainya; aturan kejujuran yang sama diterapkan `--plan` di semua tempat lain.

`--` yang berdiri sendiri mengakhiri opsi: semua yang sesudahnya adalah nilai, bagaimanapun penulisannya, jadi tool dapat diberi argumen yang diawali `--`. Tiga flag mode (`--help`, `--contract`, `--plan`) saling meniadakan, dan memberikan dua sekaligus adalah kesalahan, bukan pilihan diam-diam. Nama tool harus berbeda-beda (`E0082`), karena nama adalah satu-satunya pemilih di baris perintah.

Kegagalan berupa kode keluar, bukan `System.exit`: argumen posisional yang hilang, nilai yang tidak dapat diurai menjadi tipe yang dideklarasikan, atau opsi yang tidak dikenal masing-masing mencetak pesan yang menyebut argumen dan tipe yang diharapkan, lalu `main` mengembalikan `1`. Jika skrip mendeklarasikan beberapa tool, argumen pertama memilih salah satunya berdasarkan nama, seperti subperintah, dan kontraknya memuat satu entri per tool.

Tipe kembalian tool menentukan apa yang dicetaknya dan kode keluarnya:

| Tipe kembalian | Kode keluar | Keluaran |
|-------------|-----------|--------|
| `Int` | nilai yang dikembalikan (sistem operasi menyimpan 8 bit terendahnya, jadi `256` keluar dengan `0`) | tidak ada |
| `void` | `0` | tidak ada |
| selain itu (`String`, `Long`, `Boolean`, record, ...) | `0` | nilainya, dalam satu baris di stdout |

Jadi `Int` adalah status, bukan jawaban: `return lines.size` dari tool penghitung tidak mencetak apa pun dan keluar dengan kode bukan nol, yang dibaca shell atau langkah CI sebagai kegagalan. Cetak jawabannya sendiri dan kembalikan `0`:

```onion
tool count(path: String): Int requires { read(path), console } {
  println(Files::readLines(path).size)
  return 0
}
```

Setiap parameter dari setiap `tool` harus bertipe yang dapat dikonversi CLI: `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, enum, atau `List` dari tipe-tipe ini, karena tidak ada cara umum untuk mengurai tipe sembarang dari string baris perintah. `tool` dengan parameter bertipe lain (record, misalnya) tidak dapat dikompilasi, dengan menyebut tool dan parameter yang bermasalah, alih-alih diam-diam menjadi skrip yang tidak pernah memanggilnya.

Parameter enum menerima nama salah satu konstantanya, dengan huruf besar atau kecil:

```onion
enum Order { SIZE, NAME, AGE }

tool list(dir: String, order: Order = Order::SIZE) requires { console } {
  println(dir + " by " + order)
}
```

```bash
$ onion list.on src --order name
src by NAME
$ onion list.on src --order color
option `--order`: `color` is not a valid Order (SIZE, NAME, AGE).
```

Enum itu harus dideklarasikan di modul tool itu sendiri, di berkas mana pun, dan konstantanya tidak boleh berupa `case`. `--help` mencantumkan konstantanya, dan kontrak memuatnya sebagai `"choices"`.

Sebuah `List` menerima beberapa nilai. Tanpa nilai bawaan, ia mengambil semua argumen yang tersisa; dengan nilai bawaan, ia menjadi flag yang boleh diulang:

```onion
tool lines(paths: List[String], skip: List[String] = []) requires { read(paths), console } {
  foreach p in paths {
    if p !in skip { println("#{p}: #{Files::readLines(p).size}") }
  }
}
```

```bash
$ onion lines.on a.txt b.txt c.txt --skip b.txt --skip c.txt
a.txt: 12
```

Daftar tanpa nilai bawaan harus menjadi parameter wajib yang terakhir. Entrinya dalam kontrak memuat `"element":"String","repeated":true` di samping tipenya.

Baris kapabilitas di `--help` dan field `capabilities` di kontrak bukanlah dokumentasi: keduanya adalah deklarasi yang sudah diperiksa pada bagian di atas. Apa yang menurut kontrak boleh dilakukan tool adalah apa yang telah dibuktikan kompilator tidak dapat dilampauinya.

<!-- en: b7656a8a2d -->
## `--plan`: apa yang akan dilakukan, tanpa melakukannya

Inilah hasil dari kapabilitas yang diperiksa. Karena kompilator tahu apa yang dapat dilakukan isinya, CLI dapat melaporkan apa yang akan dilakukan *satu pemanggilan tertentu*, yaitu efek yang dideklarasikan beserta nilai argumen sebenarnya, lalu keluar tanpa melakukan satu pun:

```bash
$ onion ingest.on access.log /backup/access.log --plan
plan: `ingest` would
  read    derived from src = access.log
  write   derived from dst = /backup/access.log
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

Kapabilitas mengikat efek pada sebuah *parameter*, jadi `write derived from dst = …` menyatakan bahwa penulisan melewati `dst`, bukan bahwa program menyentuh tepat jalur itu, karena isinya bebas menyusun `dst + ".1"` darinya. Argumen diurai persis seperti saat benar-benar dijalankan: nilai yang salah menggagalkan rencana sebagaimana menggagalkan eksekusi, dan operan yang dibiarkan pada nilai bawaannya menampilkan nilai bawaan dari kontrak. Aturan kejujurannya ketat ke dua arah. Efek lingkungan (`console`, `clock`, `env`, `rand`) disebut namanya saja. Operan yang tidak dapat dikaitkan analisis dengan parameter dilaporkan sebagai `(operand not statically known)`, tidak pernah ditebak. Dan isi yang membawa `unknown` menyatakannya terang-terangan:

```
  unknown  — calls code the analysis cannot characterize; this plan is a lower bound
```

Rencana yang diam-diam menghilangkan apa yang tidak dapat digambarkannya lebih buruk daripada tanpa rencana. Inilah yang membuat uji coba kering ini *dapat dipercaya*, bukan sekadar hiasan: CLI yang diturunkan dari tanda tangan itu lazim; rencana yang diturunkan dari efek yang diperiksa mengharuskan kita tahu apa yang dilakukan isinya.

<!-- en: 31469c8a36 -->
### Operan yang tertulis di kode sumber

Kapabilitas polos (`net`, `exec`, `env`, `read`, `write`) tidak terikat pada parameter, tetapi operannya sering ada di kode sumber sebagai literal: host API, perintah yang dijalankan tool, variabel lingkungan yang dibacanya. `--plan` mencetaknya:

```bash
$ onion digest.on out/digest.md gh --plan
plan: `digest` would
  write   derived from out = out/digest.md
  exec    gh … list --repo onion-lang/onion --state all --search … --json number,…
  net     $SLACK_WEBHOOK_URL
  net     api.github.com
  env     SLACK_WEBHOOK_URL
  env     GITHUB_TOKEN
  clock
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

Kompilator membaca dari setiap panggilan yang dapat dicapai tool (isinya, closure yang dibuatnya, dan metode milik program sendiri yang dipanggilnya, secara transitif):

| Efek | Operan yang ditampilkan | Dibaca dari |
|--------|---------------|-----------|
| `net` | host (dan port) | URL dari `Http::get`/`post`/`put`/`delete`/`postJson`/`getResponse`/`postResponse`/`getBytes`/`download`/`request` (melalui langkah-langkah builder sampai `send()`), sumber daya `http"…"`, `Net::connect` |
| `exec` | perintah, dengan `…` untuk setiap argumen yang bukan literal | kata-kata perintah dari `Proc::capture`/`run`/`exec`, atau yang sesudah direktori untuk `captureIn`/`runIn`/`execIn` |
| `env` | nama variabel | `System::getenv("NAME")`, `Config::getEnv("NAME", …)` |
| `read`/`write` | jalur | argumen jalur dari operasi `Files` dan dari `download`, sumber daya `file"…"` |

Operan dianggap diketahui jika berupa literal string; penggabungan atau interpolasi yang *diawali* literal (`"https://api.github.com/search?q=" + q`; dari awalan seperti itu hanya host URL yang dibaca, dan hanya jika literalnya melewati bagian host); `val` lokal yang diisi sekali dari salah satunya; atau `System::getenv("NAME")`, yang ditampilkan sebagai `$NAME` (URL webhook yang disimpan dalam variabel lingkungan dicetak sebagai `net $SLACK_WEBHOOK_URL`). Informasi pengguna dalam URL (`user:password@`) tidak pernah dicetak. Setiap operan mendapat barisnya sendiri, dengan nama efek diulang, sesuai urutan panggilan ditemukan: isi tool itu sendiri dahulu, lalu metode yang dipanggilnya.

Baris `exec` menampilkan seluruh perintah: argumen literal apa adanya, dan `…` menggantikan setiap argumen yang bukan literal pasti (parameter, variabel perulangan, `"updated:>=" + since`), beberapa yang berurutan digabung menjadi satu. Jadi `Proc::capture("gh", kind, "list", "--repo", "onion-lang/onion")` dalam rencana menjadi `exec    gh … list --repo onion-lang/onion`, dan begitulah `digest.on` di atas memperoleh barisnya. Perintah yang lebih panjang dari 72 karakter dipotong dan diakhiri `…`; argumen yang berisi spasi atau tanda kutip ditampilkan dalam tanda kutip tunggal. Perintah yang sama dari dua tempat pemanggilan dicantumkan satu kali.

Daftar ini adalah **batas bawah**. Selain itu (parameter, `var`, nilai yang dihitung saat berjalan, literal yang diberikan ke parameter fungsi pembantu, karena argumen tidak diikuti ke dalam yang dipanggil) tidak ada yang ditebak. Jika sebuah tempat pemanggilan suatu efek memiliki operan yang tidak dapat dibaca analisis, operan yang diketahui diikuti baris `(operand not statically known)` untuk efek yang sama, jadi daftar sebagian tidak pernah terbaca sebagai daftar lengkap. Di bawah kapabilitas yang terikat parameter (`write(out)`), baris `derived from` tidak berubah; operan literal dari efek yang sama di tempat lain dalam isinya dicantumkan di bawahnya.

Fakta yang sama muncul di `--contract` sebagai satu kunci tambahan per tool, hanya ada jika sesuatu diketahui; setiap kunci yang sudah ada mempertahankan nilai dan posisinya:

```json
"staticOperands":{"net":{"known":["$SLACK_WEBHOOK_URL","api.github.com"],"unresolved":false}}
```

`unresolved` bernilai `true` jika sedikitnya satu tempat pemanggilan efek itu memiliki operan yang tidak dapat ditentukan analisis. Entri `exec` juga membawa `commands`, yaitu seluruh argumen setiap tempat pemanggilan, dengan `null` untuk argumen yang bukan literal; `known` tetap berupa daftar nama perintah:

```json
"exec":{"known":["gh"],"unresolved":false,"commands":[["gh",null,"list","--repo","onion-lang/onion","--state","all","--search",null,"--json","number,title,author,url","--limit","100"]]}
```

<!-- en: 4687f1d1f8 -->
### Pustaka dapat mengklasifikasikan panggilannya sendiri

Panggilan ke jar pustaka adalah `unknown` kecuali ada yang menyatakan lain, dan pustaka itu sendiri dapat menyatakannya. Jar di classpath kompilasi (`-classpath`, direktif `//> using dep`, `[dependencies]` sebuah proyek) boleh menyertakan tabel efek di `META-INF/onion/effect-table.txt`, dengan format tabel bawaan dan operan tetap opsional per efek:

```text
onion.llm.Llm#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#text=pure
```

Dengan jar itu di classpath, tool yang memanggil `Llm::ask(...)` mendeklarasikan `requires { net, env, console }`, tanpa `unknown`, dan rencananya menyebut host dan variabelnya meskipun keduanya tidak muncul di skrip:

```bash
$ onion ask.on "What is Onion?" --plan
plan: `ask` would
  net     api.anthropic.com
  env     ANTHROPIC_API_KEY
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

Operan tetap itu juga masuk ke `staticOperands` di `--contract`, bersama operan yang dibaca dari literal. Pustaka hanya dapat mengklasifikasikan kelas yang berkas class-nya ada di jar-nya sendiri (baris lain diabaikan, dengan peringatan W0018); untuk kelas `onion.*` dan `java.*`, entri bawaan selalu menang; jika dua jar mengklasifikasikan kelas yang sama, yang lebih awal di classpath yang dipakai; dan tabel yang tidak dapat diurai diabaikan seluruhnya, dengan peringatan W0017 yang menyebut jar dan barisnya. [Referensi efek](../reference/effects.md) memuat tata bahasa baris dan aturan lengkapnya.
