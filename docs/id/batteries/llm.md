<!-- en: 8520e57242 -->
# Pustaka tambahan LLM (`onion-llm`)

`onion-llm` adalah *pustaka tambahan* (battery) pertama Onion: sifatnya opsional, dan diterbitkan sebagai artefak Maven tersendiri di samping `onion.jar`, bukan di dalamnya. Pustaka ini memanggil Claude melalui Anthropic Messages API dan membaca jawabannya sebagai record bertipe, melalui `Shape` yang sama yang sudah membaca berkas JSON Anda:

```onion
//> using dep "org.onion-lang:onion-llm:<version>"
import { onion.llm.Llm; onion.llm.LlmError }

record Action(owner: String, task: String) { shape doc = json }
record Summary(title: String, actions: List[Action], risk: Int?) { shape doc = json }

val claude = Llm::claude().effort("low").system("You summarize meetings.")
val r: Result[Summary, LlmError] = claude.ask(Summary::doc(), "Summarize: " + notes)
r match {
  case ok: Result.Ok => println(ok.value().title())
  case err: Result.Err =>
    err.error() match {
      case e: LlmError.Refusal => println("declined: " + e.category())
      case e: LlmError.Invalid => foreach d: Defect in e.defects() { println(d.describe()) }
      case e: LlmError.Truncated => println("output cut at max_tokens")
      case e: LlmError.Api => println("api " + e.status() + ": " + e.message())
      case e: LlmError.Transport => println("network: " + e.message())
    }
}

val t: Result[String, LlmError] = claude.text("Say hi in Japanese")
```

Record itu adalah satu-satunya deskripsi jawaban. `Summary::doc().jsonSchema()` dikirim sebagai format keluaran terstruktur, sehingga model dibatasi pada bentuk itu, dan `Summary::doc().parse(...)` membaca balasannya, sehingga apa pun yang tetap tidak cocok kembali sebagai cacat dengan jalur seperti `actions[1].owner`, bukan sebagai exception.

<!-- en: 7f2ba5e6dd -->
## Instalasi

Rilis diterbitkan di Maven Central sebagai `org.onion-lang:onion-llm`, dengan versi yang sama dengan Onion sendiri. Skrip hanya memerlukan baris `//> using dep` (lihat [Penjalan Skrip](../tools/script-runner.md)):

```onion
//> using dep "org.onion-lang:onion-llm:<version>"
```

Proyek mencantumkannya di `onion.toml`:

```toml
[dependencies]
"org.onion-lang:onion-llm" = "<version>"
```

| | |
|---|---|
| Koordinat | `org.onion-lang:onion-llm:<version>` |
| Paket | `onion.llm` (`Llm`, `Claude`, `LlmError`) |
| Bergantung pada | `com.anthropic:anthropic-java` 2.68.0 (SDK Java resmi) |
| Runtime Onion | `org.onion-lang:onion`, `provided`: skrip sudah berjalan dengan `onion.jar`, jadi pustaka tambahan ini tidak membawa salinan kedua |

Runtime Onion sengaja dijadikan `provided`. `//> using dep` dan `[dependencies]` menaruh seluruh himpunan transitif di classpath, jadi dependensi biasa akan memuat kompilator kedua (beserta ASM, JLine, dan LSP4J-nya), mungkin dalam versi lain, di samping kompilator yang menjalankan skrip. Program Java atau Kotlin yang memakai pustaka ini secara langsung mendeklarasikan sendiri `org.onion-lang:onion`, dengan versi yang sama.

<!-- en: 7ed3376294 -->
### Build yang belum dirilis

Untuk mencoba pustaka tambahan yang belum dirilis, bangun repositori Maven dari checkout Onion:

```bash
./build.on maven --version 0.135.0-local
```

Ini juga menjalankan pengujian pustaka itu. Repositorinya adalah `target/standalone/maven` di dalam checkout, dan hanya memuat versi yang Anda sebutkan.

Lalu sebutkan repositori itu di samping dependensinya, sebagai URL `file:` absolut. Gunakan `//> using repository` dalam skrip atau `[[repositories]]` di `onion.toml`:

```onion
//> using dep "org.onion-lang:onion-llm:0.135.0-local"
//> using repository "file:///home/you/onion/target/standalone/maven"
```

```toml
[dependencies]
"org.onion-lang:onion-llm" = "0.135.0-local"

[[repositories]]
url = "file:///home/you/onion/target/standalone/maven"
```

Di Windows, URL-nya berbentuk `file:///C:/Users/you/onion/target/standalone/maven`.

`onion.jar` sendiri tidak berubah: pustaka tambahan dan SDK hanya ada di classpath skrip dan proyek yang memintanya.

<!-- en: 3ce6432584 -->
## API

`Llm::claude()` mengembalikan sebuah `Claude`: deskripsi klien yang tidak dapat diubah. Setiap langkah builder mengembalikan `Claude` baru dan membiarkan penerimanya seperti semula, sehingga klien dasar dapat dipakai bersama dan dikhususkan. Penyusunannya bebas efek; hanya `ask` dan `text` yang memanggil API.

| Metode | Arti |
|---|---|
| `Llm::claude()` | Nilai bawaan di bawah |
| `Llm::claude(model)` | Nilai bawaan dengan model lain |
| `.model(id)` | Id model, misalnya `"claude-sonnet-5-5"` |
| `.effort(level)` | `output_config.effort`: `"low"`, `"medium"`, `"high"`, `"xhigh"`, `"max"` |
| `.maxTokens(n)` | `max_tokens`, batas keluaran |
| `.system(text)` | Prompt sistem (`null` menghapusnya) |
| `.fallbacks(on)` | Cadangan di sisi server saat ditolak, aktif secara bawaan |
| `.baseUrl(url)` | Mengirim permintaan ke tempat lain: gateway, proxy, server tiruan lokal dalam pengujian |
| `.apiKey(key)` | Memakai kunci ini, bukan mencarinya dari lingkungan |
| `.ask(shape, prompt)` | `Result[T, LlmError]`: jawaban yang dibaca melalui shape `json` |
| `.text(prompt)` | `Result[String, LlmError]`: jawaban berupa teks bebas |

Langkah builder yang diberi nilai salah (`effort("extreme")`, `maxTokens(0)`, `baseUrl` relatif) melempar `IllegalArgumentException` di tempat ia ditulis. Begitu pula `ask` dengan shape yang tidak memiliki JSON Schema: hanya shape `shape name = json` yang memilikinya (`Shape.hasJsonSchema()`), dan memberikan shape regex atau config adalah kesalahan pemrograman, bukan sesuatu yang baru diketahui dari sebuah respons. Aturan ini sama dengan builder `Http::request`.

<!-- en: bd992bc019 -->
### Nilai bawaan

| Pengaturan | Bawaan | Diubah dengan |
|---|---|---|
| Model | `claude-opus-5-5` | `.model(...)` |
| Tingkat upaya | `"medium"` | `.effort(...)` |
| `max_tokens` | 16000 | `.maxTokens(...)` |
| Cadangan saat ditolak | **aktif**: `fallbacks: "default"` dengan header beta `server-side-fallback-2026-07-01` | `.fallbacks(false)` |
| Kredensial | `ANTHROPIC_API_KEY`, atau profil `ant auth login` | `.apiKey(...)` |
| Percobaan ulang | milik SDK: 2 percobaan ulang dengan jeda yang makin panjang untuk 429, 5xx, dan kegagalan koneksi | — |

Cadangan saat ditolak aktif secara bawaan. Ketika pengklasifikasi keamanan menolak sebuah permintaan, API menjalankannya kembali di sisi server pada model cadangan yang disarankan Anthropic untuk kategori penolakan itu, alih-alih mengembalikan penolakannya kepada Anda. Anda hanya melihat `LlmError.Refusal` jika semua model dalam rantai menolak. `.fallbacks(false)` tidak mengirim field `fallbacks` maupun header beta, jadi permintaan yang ditolak langsung kembali sebagai penolakan.

Pustaka ini tidak pernah mengirim parameter `thinking`. Claude Opus 5.5 selalu berpikir, dan menolak baik `thinking: {type: "disabled"}` maupun anggaran token dengan 400. Kendalinya adalah tingkat upaya: upaya yang lebih rendah berarti lebih sedikit berpikir. Permintaannya tidak memakai streaming.

Kredensial dicari seperti `fromEnv()` milik SDK: `ANTHROPIC_API_KEY` (atau `ANTHROPIC_AUTH_TOKEN`), jika tidak ada maka profil `ant auth login`. `ANTHROPIC_BASE_URL` dipatuhi, dan `.baseUrl(...)` menimpanya. Tanpa kredensial sama sekali, permintaan tetap dikirim tanpa autentikasi, dan kembali sebagai `LlmError.Api` 401 `authentication_error`.

<!-- en: f4a5c69ac9 -->
### Cara respons dibaca

Setiap pemanggilan memeriksa respons dalam urutan tetap:

1. `stop_reason: "refusal"` menjadi `LlmError.Refusal`, dengan kategori dan penjelasan dari `stop_details` jika API memberikannya. Penolakan adalah HTTP 200, jadi diperiksa sebelum isi apa pun dibaca.
2. `stop_reason: "max_tokens"` (atau `"model_context_window_exceeded"`) menjadi `LlmError.Truncated`, dengan mempertahankan teks sebagian.
3. Jika tidak, jawabannya adalah teks dari blok-blok teks dalam respons; blok pemikiran dilewati. `text` mengembalikannya. `ask` membacanya dengan `shape.parse`, dan `Outcome.Bad` menjadi `LlmError.Invalid` dengan setiap cacat dan teks mentahnya.

<!-- en: 411b743897 -->
## Kesalahan

`LlmError` adalah antarmuka sealed dengan lima record bersarang di dalamnya. Sebuah pola menyebut tipe bersarang dengan titik, dan `match` pada tipe sealed diperiksa kelengkapannya. Jadi `match` di awal halaman ini tidak memerlukan `case _`, dan melewatkan sebuah kasus adalah kesalahan kompilasi (E0042).

| Kasus | Komponen | Kapan |
|---|---|---|
| `LlmError.Transport` | `message()`, `cause()` | Tidak ada respons HTTP: koneksi gagal atau terputus, respons tidak dapat dibaca, atau sumber kredensial yang dikonfigurasi tidak dapat diselesaikan |
| `LlmError.Api` | `status()`, `errorType()`, `message()`, `retryable()` | API menjawab dengan status kesalahan. `errorType()` adalah jenis kesalahan API (`"invalid_request_error"`, `"rate_limit_error"`, `"overloaded_error"`, ...). `retryable()` bernilai true untuk 429 dan 5xx; SDK sudah mencobanya ulang |
| `LlmError.Refusal` | `category()`, `explanation()` | `stop_reason: "refusal"`. Kedua komponen mungkin null |
| `LlmError.Truncated` | `stopReason()`, `partialText()` | Keluaran mencapai `max_tokens`: naikkan `.maxTokens(...)` |
| `LlmError.Invalid` | `defects()`, `rawText()` | Jawabannya tidak terbaca sebagai shape itu |

Setiap kasus juga memiliki `describe()`, penjelasan satu baris tentangnya.

Jenis kesalahan API adalah `errorType()`, bukan `type()`: `type` adalah kata yang dicadangkan di Onion, jadi `e.type()` tidak dapat di-parse.

Kesalahan adalah nilai: `ask` dan `text` mengembalikannya dalam `Err` dan tidak pernah melempar. Pengecualiannya adalah kesalahan pemrograman di atas (`IllegalArgumentException`), dan thread yang diinterupsi.

<!-- en: 90ba1f8fa3 -->
## Efek dan `--plan`

Jar pustaka ini menyertakan tabel efek di `META-INF/onion/effect-table.txt`:

```
onion.llm.Llm#*=pure
onion.llm.Claude#*=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Claude#text=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.LlmError#*=pure
```

Menyusun klien adalah `pure`. `ask` dan `text` adalah `net` (ke `api.anthropic.com`) dan `env` (keduanya membaca `ANTHROPIC_API_KEY`). Nilai kesalahannya `pure`.

Kompilator membaca tabel ini dari jar di classpath (lihat [referensi efek](../reference/effects.md)). Jadi `tool` yang memanggil Claude mendeklarasikan efek yang sebenarnya, dan melewatkan `net` atau `env` adalah kesalahan (E0077):

```onion
tool summarize(notes: String, out: String): Int
  requires { read(notes), write(out), net, env, console } {
  Llm::claude().ask(Summary::doc(), Files::readText(notes)) match {
    case Result.Ok(s) => Files::writeText(out, s.title()); return 0
    case Result.Err(e) => println(e.describe()); return 1
  }
}
```

`--plan` menunjukkan apa yang akan disentuh tool, tanpa memanggil API:

```
$ onion summarize.on --plan notes.txt summary.txt
plan: `summarize` would
  read    derived from notes = notes.txt
  write   derived from out = summary.txt
  net     api.anthropic.com
  env     ANTHROPIC_API_KEY
  console
```

<!-- en: 43b81c73e9 -->
## Menguji tanpa kunci API

Arahkan klien ke server lokal yang menjawab seperti Messages API. `baseUrl` dan `apiKey` ada untuk ini. Pengujian yang tidak boleh menjangkau jaringan dapat menjalankan `onion.Server`, menyajikan respons yang sudah disiapkan, lalu menghentikannya:

```onion
import { onion.llm.Llm; onion.llm.Claude; onion.llm.LlmError }

def summarizeAgainst(fixture: String): Result[Summary, LlmError] {
  val body = Files::readText("tests/fixtures/" + fixture)
  val server = Server::start("127.0.0.1", 0).handleAll { req ->
    Server::status(200, body).withHeader("Content-Type", "application/json")
  }
  try {
    val claude: Claude = Llm::claude().baseUrl("http://127.0.0.1:" + server.port()).apiKey("test-key")
    return claude.ask(Summary::doc(), "notes")
  } finally {
    server.stop()
  }
}
```

Respons yang disiapkan berbentuk seperti Messages API: `content` dengan blok pemikiran lalu blok teks, dan sebuah `stop_reason`. Untuk penolakan, `content` kosong, `stop_reason` adalah `"refusal"`, dan `stop_details` memuat `category` dan `explanation`.

<!-- en: 9bbc546767 -->
## Membangun pustaka tambahan ini

Pustaka ini berada di `batteries/llm`. Pustaka ini tidak pernah menjadi bagian dari `onion.jar`. Satu tugas membangun dan mengujinya:

```bash
./build.on test-llm   # writes target/standalone/onion-llm.jar
```

Pengujiannya tidak pernah menjangkau jaringan. Pengujian mengarahkan klien ke `com.sun.net.httpserver.HttpServer` lokal yang mengembalikan JSON Messages API yang sudah disiapkan dan mencatat setiap permintaan, sehingga dapat memeriksa apa yang dikirim: model, `output_config.effort`, JSON Schema dari shape sebagai `output_config.format`, `fallbacks: "default"`, dan header beta.
