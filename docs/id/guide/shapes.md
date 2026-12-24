<!-- en: fa95b38a87 -->
# Shape

**Shape** menjelaskan bagaimana teks dan nilai bertipe saling bersesuaian. Anda mendeklarasikannya sekali; penguraian, pencetakan, dan pelaporan kegagalan semuanya berasal dari satu deskripsi itu.

<!-- en: 18daa864af -->
## `from re"…"` atau `shape`? {#from-re-or-shape}

Keduanya menurunkan pengurai untuk record dari sebuah regex. Bedanya terletak pada apa yang Anda peroleh saat gagal.

| Anda memerlukan | Tulis |
|---|---|
| sebuah nilai atau `null`; melewati baris yang salah | `record R(...) from re"…"` → `R::parse`, `R::parseAll` |
| alasan sebuah baris gagal, atau menulis kembali dengan `print` | `record R(...) { shape name = re"…" }` → `R::name()` |
| beberapa format untuk satu record | beberapa klausa `shape` (`from` boleh berada di sampingnya) |

Singkatnya: `from` jika Anda hanya peduli pada yang cocok; `shape` jika Anda juga peduli pada sisanya.

<!-- en: a750fa35e5 -->
## `derive!(Json, Yaml)` atau `shape doc = json`? {#derive-or-json-shape}

Keduanya mengubah record menjadi JSON dan sebaliknya. Bedanya terletak pada jangkauan dan apa yang Anda peroleh saat gagal.

|  | `derive!(Json, Yaml)` | `shape doc = json` |
|---|---|---|
| Komponen | skalar, tanggal, enum, `T?` | skalar, tanggal, enum, `T?`, `List`, `Map`, record bersarang |
| Kegagalan | `null` | `Outcome` dengan setiap cacat dan jalurnya |
| Format | JSON dan YAML | JSON; juga `= yaml`, `= toml` |
| Panggilan | `u.toJson()`, `User::fromJson(s)` | `Doc::doc().print(d)`, `Doc::doc().parse(s)` |
| Tambahan | `toMap` / `fromMap` | `jsonSchema()`, hukum |

- **`derive!(Json, Yaml)`:** record datar, Anda menginginkan panggilan satu baris, atau memerlukan YAML.
- **`shape doc = json`:** record memiliki list atau record bersarang, Anda harus menyatakan *mengapa* masukan gagal, atau memerlukan JSON Schema.

<!-- en: 8a2247b95e -->
## Masalah yang diselesaikannya

Membaca baris log menjadi record sejak dulu bisa dilakukan:

```onion
record Access(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val rows = Access::parseAll(logText)
```

Jalankan itu pada seribu baris dengan lima baris rusak, dan Anda memperoleh 995 baris. Lima lainnya hilang: tidak dihitung, tidak dilaporkan, dan tidak dapat dibedakan dari berkas yang memang hanya berisi 995 baris. `Access::parse` mengembalikan `null` untuk baris seperti itu, sama seperti untuk baris yang sama sekali bukan entri log akses.

<!-- en: f7052a78f6 -->
## Mendeklarasikan shape

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}
```

`shape name = ...` memberi nama pada batasnya, jadi sebuah record dapat memiliki sebanyak yang diperlukan:

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
  shape tabbed = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
  shape doc    = json
}
```

`shape` adalah kata kunci lunak: tetap dapat dipakai sebagai pengenal biasa.

<!-- en: fadba0313c -->
## Membaca

`parse` mengembalikan `Outcome`: sebuah nilai, atau **semua** alasan mengapa nilainya tidak ada.

```onion
val o = Access::common().parse(line)
if o.isOk() { println(o.get().path()) }
else        { println(o.describe()) }
```

Sebuah cacat mengetahui asalnya dan apa yang diharapkan:

```onion
Access::common().parse("10.0.0.1 GET")
// ip: ... no. The whole line did not match:
//   expected "match of /(\S+) (\w+) (\S+) (\d+)/", found "10.0.0.1 GET"

Access::common().parse("10.0.0.1 GET /x 99999999999")
//   status: expected Int, found 99999999999      <- a broken field, not a non-match
```

Perbedaan itulah yang tidak dapat dinyatakan `from re"..."`: ia mengembalikan `null` untuk keduanya.

<!-- en: 01a9d23661 -->
## Membaca banyak baris

```onion
val each = Access::common().eachLine(logText)

val rows    = Outcome::values(each)     // the 995 that read
val defects = Outcome::defects(each)    // the 5 that did not, with line numbers

foreach d: Defect in defects {
  println("line " + d.origin().line() + ": " + d.expected())
}
```

Gunakan `lines()` jika hasil sebagian tidak bermakna: semuanya atau tidak sama sekali, dan cacat setiap baris yang salah dilaporkan bersama-sama.

<!-- en: 8c2aa9eb3d -->
## Menulis

Shape mencetak selain mengurai, dan keduanya selaras:

```onion
val s = Access::common()
s.parse(s.print(row)).get() == row     // true
```

Tidak semua pola dapat dicetak. `\s+` sebagai pemisah tidak memiliki satu penulisan pasti (berapa spasi?), jadi shape seperti itu hanya bisa membaca dan menyatakannya:

```onion
record Pt(x: Int, y: Int) {
  shape loose = re"(-?\d+)\s+(-?\d+)"
}

Pt::loose().canPrint()     // false
```

Ini pertanyaan yang dapat Anda ajukan, bukan metode yang diam-diam tidak ada.

Beberapa shape dapat mencetak tetapi tetap menolak nilai tertentu, jika mencetaknya akan merusak perjalanan bolak-balik. `lines()` dan `sepBy(separator)` menggabungkan hasil cetak setiap elemen dengan pembatas (baris baru, atau teks pemisah), agar saat dibaca kembali batas yang sebenarnya dapat dibedakan dari isi elemen. Jika hasil cetak sebuah elemen sudah berisi pembatas itu, penggabungan akan diam-diam memecahnya menjadi elemen tambahan palsu. Alih-alih mencetak yang salah, keduanya melempar `IllegalArgumentException` yang menyebut indeks elemen bermasalah:

```onion
val intList: Shape[List[Int]] = intShape.sepBy(",")
intList.print(evilInts)   // throws: element at index 1 contains the separator, ...
```

`shape name = config` memiliki perlindungan yang sama satu tingkat di atasnya: baris `key = value` berlanjut sampai akhir baris, jadi nilai yang teksnya berisi ganti baris juga tidak dapat diwakili. `print` dan `printLossless` melempar exception yang menyebut field bermasalah, alih-alih menyisipkan entri palsu.

<!-- en: a0f46e4061 -->
## Dokumen

Menyebut format alih-alih pola akan membaca dokumen terstruktur, dengan nama komponen sebagai kunci:

```onion
record Person(name: String, age: Int) {
  shape doc = json
}

Person::doc().parse("{\"age\": 30}")
//   name: expected String, found absent
```

Format yang didukung adalah `json`, `yaml`, `toml`, dan `config`. Nama yang tidak dikenal adalah kesalahan kompilasi (E0076).

<!-- en: d1e2b8041e -->
### List, record bersarang, dan kunci yang tidak ada

Shape `json`, `yaml`, atau `toml` membaca struktur, bukan hanya skalar. Di luar tipe skalar, komponennya boleh berupa:

- `List[S]` untuk skalar `S`: array JSON dari skalar itu
- `R`, record yang mendeklarasikan shape json, yaml, atau toml sendiri: objek bersarang
- `List[R]` dari record seperti itu: array objek
- enum dengan `case` yang mendeklarasikan shape json: [salah satu dari beberapa objek](#one-of-several)
- enum tanpa `case`: nama sebuah konstanta
- nilai `java.time`, `BigDecimal`, `BigInteger`, `UUID`, atau `URI`: [lihat di bawah](#dates-money-and-enums)
- `Map[String, T]` dari salah satu di atas: objek dengan kunci apa pun
- `T?` dari salah satu di atas: kuncinya boleh tidak ada atau `null`, dan komponennya lalu bernilai `null`

```onion
record Action(owner: String, task: String) {
  shape doc = json
}

record Summary(title: String, decisions: List[String], actions: List[Action], lead: Action?) {
  shape doc = json
public:
  static def nested(): Boolean
    ensures result
  {
    val v = new Summary("sync", ["ship"], [new Action("sato", "review")], null)
    return Summary::doc().parse(Summary::doc().print(v)).get() == v
  }
}
```

Record bersarang dibaca lewat shape json **pertama** menurut urutan deklarasi, atau shape yaml atau toml pertama jika tidak ada shape json. Record itu boleh dideklarasikan di mana saja, bahkan boleh berisi dirinya sendiri (`record Node(name: String, kids: List[Node])`).

Kegagalan tetap dikumpulkan, dan masing-masing menyebut jalur lengkap ke tempat terjadinya. Elemen yang salah tidak pernah menyembunyikan elemen lainnya:

```onion
Summary::doc().parse("{\"title\": \"t\", \"decisions\": [\"a\", 3], \"actions\": [{\"owner\": \"o\"}, 5]}")
//   decisions[1]: expected String, found 3
//   actions[0].task: expected String, found absent
//   actions[1]: expected object, found 5
```

Shape `yaml` membaca berkas workflow atau compose dengan cara yang sama, shape `toml` membaca `Cargo.toml`, dan cacatnya menyebut nomor baris:

```onion
record Step(name: String?, uses: String?, run: String?) { shape doc = yaml }
record Job(steps: List[Step]) { shape doc = yaml }

val job = Job::doc().parse(Files::readText("job.yaml"))
job.defects().forEach { d -> println(d) }
// <input>:4: steps[1].run: expected String, found 5
```

<!-- en: 65ae96a76b -->
### Tanggal, uang, dan enum

Tipe-tipe ini tidak memerlukan shape sendiri:

```onion
import {
  java.math.BigDecimal
  java.time.LocalDate
}

enum State { DRAFT, SENT, PAID }

record Invoice(number: String, due: LocalDate, state: State, amounts: Map[String, BigDecimal]) {
  shape doc = json
}

val text = """{"number": "A-1", "due": "2026-01-31", "state": "SENT", "amounts": {"JPY": 1200, "USD": 19.99}}"""
val invoice = Invoice::doc().parse(text).get()
println(invoice.due().plusDays(30L))       // 2026-03-02
println(invoice.amounts()["USD"])          // 19.99

Invoice::doc().parse(text.replace("SENT", "sent")).defects().forEach { d -> println(d) }
// <input>:1: state: expected "DRAFT" or "SENT" or "PAID", found "sent"
```

| Komponen | Di dalam dokumen |
|---|---|
| `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime`, `Instant` | teks ISO 8601; di TOML, tipe tanggalnya sendiri |
| `Duration` | `1h30m`, `2d 4h`, `1.5s`, `250ms`, atau teks ISO 8601 seperti `PT1H30M`. Ditulis sebagai ISO 8601 |
| `BigDecimal`, `BigInteger` | bilangan, dibaca dengan semua digitnya; teks yang berisi bilangan juga dibaca |
| enum | nama konstanta, persis |
| `UUID`, `URI` | teks |

<!-- en: 5c7ade45af -->
### Nilai bawaan

Nilai bawaan komponen dipakai jika kuncinya tidak ada, dalam dokumen `json`, `yaml`, `toml`, atau `config`:

```onion
record Service(host: String, port: Int = 8080, note: String? = "none") {
  shape doc = json
}

println(Service::doc().parse("{\"host\": \"a\"}").get())
println(Service::doc().parse("{\"host\": \"a\", \"note\": null}").get())
// Service(host=a, port=8080, note=none)
// Service(host=a, port=8080, note=null)
```

- Kunci yang ada dibaca seperti biasa. Nilai yang salah adalah cacat, dan tidak beralih ke nilai bawaan.
- `null` yang ditulis eksplisit dipertahankan untuk `T?`. Untuk komponen lain, itu adalah cacat.
- Nilai bawaan boleh membaca komponen sebelumnya: `record Span(from: Int, to: Int = from + 1)`.
- `print` menulis setiap komponen. `parseLossless` dan `printLossless` dari shape `config` tidak menambah baris untuk nilai bawaan yang dipakai. Shape `config` tidak dapat menulis `null` untuk komponen yang memiliki nilai bawaan, dan melempar `IllegalArgumentException`.
- Shape regex dan `derive!` tidak memakai nilai bawaan.

<!-- en: c64a14effd -->
### Yang dibaca setiap format

Hanya `json`, `yaml`, dan `toml` yang membaca daftar, map, dan record bersarang. Shape regex atau `config` membaca satu nilai per komponen: skalar, tanggal, enum, `BigDecimal`, `UUID`:

```onion
import { java.time.Instant }

enum Level { INFO, WARN, ERROR }
record Line(at: Instant, level: Level, text: String) from re"(\S+) (\w+) (.*)"

val line = Line::parse("2026-12-24T10:00:00Z WARN disk is full")
println(line?.level())                                        // WARN
println(Line::parse("2026-12-24T10:00:00Z LOUD disk"))        // null: no such Level
```

Karena semua shape sebuah record membaca komponen yang sama, record yang mencampurnya pun demikian. E0061 menyebut klausa yang tidak dapat membaca komponen itu.

Shape regex atau `config` juga menerima `T?`, sama seperti yang lain: kunci yang tidak ada, atau grup tangkapan yang tidak ikut dalam pencocokan, dibaca sebagai `null`, bukan nilai pengganti bukan-null yang diperoleh komponen non-nullable yang hilang (`""` untuk `String`). `derive!(Json, Yaml)` juga menerima `T?`: kunci yang hilang atau null JSON dibaca sebagai `null`, dan komponen `null` ditulis sebagai `null` JSON/YAML yang sesungguhnya, bukan kunci yang dihilangkan. Pada keduanya, kunci yang ada tetapi tipenya salah tetap menggagalkan seluruh record.

<!-- en: c74b8c01ce -->
### Salah satu dari beberapa {#one-of-several}

Enum dengan `case` membaca objek yang merupakan salah satu dari beberapa jenis. Kunci `type` menyatakan yang mana:

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Left(number: Int)
  case Closed
}

Event::doc().parse(text) match {
  case Outcome.Ok(Renamed(title)) => println("now " + title)
  case Outcome.Ok(event) => println("something else: " + event)
  case Outcome.Bad(defects) => foreach d in defects { println(d) }
}
```

| Nilai | Teks |
|---|---|
| `new Renamed("Plan")` | `{"type":"Renamed","title":"Plan"}` |
| `new Closed()` | `{"type":"Closed"}` |

- Klausanya berada sebelum `case` pertama.
- `type` yang tidak dikenal atau tidak ada adalah cacat pada `type` yang mencantumkan daftar case.
- JSON Schema-nya berupa `anyOf`, dan tipe TypeScript-nya berupa union.

<!-- en: d62ad7f053 -->
### JSON Schema untuk keluaran terstruktur

Shape json dapat menggambarkan dokumen yang dibacanya sebagai JSON Schema, bentuk yang diterima mode keluaran terstruktur sebuah LLM. Dengan begitu record menjadi satu-satunya deskripsi jawaban, bukan record ditambah skema tulisan tangan yang harus terus diselaraskan:

```onion
Summary::doc().jsonSchema()
// {"type":"object",
//  "properties":{"title":{"type":"string"},
//                "decisions":{"type":"array","items":{"type":"string"}},
//                "actions":{"type":"array","items":{"type":"object", ... }},
//                "lead":{"anyOf":[{"type":"object", ... },{"type":"null"}]}},
//  "required":["title","decisions","actions"],
//  "additionalProperties":false}
```

Setiap objek tertutup (`additionalProperties: false`) dan mewajibkan setiap komponen non-nullable tanpa nilai bawaan; komponen nullable menerima `null`. Bilangan bulat menjadi `integer`, `Double`/`Float` menjadi `number`. Skemanya berupa teks JSON; `Json::parse` mengubahnya menjadi map untuk disisipkan ke isi permintaan.

`hasJsonSchema()` menjawab apakah sebuah shape dapat melakukan ini: hanya shape json yang dapat, dan `jsonSchema()` dari shape lain melempar exception alih-alih menggambarkan dokumen yang tidak dibacanya.

`describe(component, text)` memasang `"description"` pada satu komponen, yaitu petunjuk field yang biasa dibawa skema tulisan tangan. Mutu keluaran terstruktur bergantung padanya, dan ini tidak memerlukan perubahan bahasa:

```onion
val schema = Summary::doc()
  .describe("title", "a one-line summary of the decision")
  .describe("risk", "1 (low) to 5 (high)")
  .jsonSchema()
```

Metode ini mengembalikan shape baru; penguraian dan pencetakan tidak berubah, dan panggilannya dapat dirangkai. Ia melempar `UnsupportedOperationException` di tempat `jsonSchema()` juga akan melempar, dan `IllegalArgumentException` untuk nama komponen yang tidak dimiliki shape.

<!-- en: 05c294239e -->
## Berkas dan URL

```onion
val one  = file"person.json".read(Person::doc())
val many = file"access.log".eachLine(Access::common())
val api  = http"https://example.com/p".read(Person::doc())
```

Setiap cacat membawa jalur atau URL, jadi kegagalan menyatakan sumber daya *yang mana*. Berkas yang tidak dapat dibaca juga merupakan cacat, bukan exception: di batas program, membaca sesuatu yang mungkin tidak ada adalah hal biasa.

Metodenya bernama `read`, bukan `as`: `as` adalah kata kunci konversi tipe.

<!-- en: c690ea02eb -->
## Shape tanpa kehilangan: L1 dan L2

Setiap shape yang dapat mencetak menjamin **L1**, hukum bolak-balik: `parse(print(v)) == Ok(v)`. Hukum sebaliknya, **L2**, `print(parse(t)) == t`, umumnya tidak berlaku, karena alasan yang biasa: `"007"` adalah `Int` yang sah tetapi dicetak kembali sebagai `"7"`, dan dua dokumen yang hanya berbeda spasinya diurai sama. Shape yang juga memenuhi L2 bersifat **tanpa kehilangan (lossless)**, dan di atas sifat itulah penyuntingan lalu penulisan kembali dibangun.

`shape name = config` adalah shape tanpa kehilangan yang pertama: dokumen `key = value` berkomentar. `parseLossless` mengembalikan nilai bersama `Residue`, yaitu semua yang tidak dipakai shape: komentar, baris kosong, urutan kunci, spasi, kunci yang tidak dikenal, dan penulisan asli setiap nilai. `printLossless` menyatukan kembali keduanya:

```onion
record Server(host: String, port: Int, debug: Boolean) {
  shape cfg = config
public:
  static def l2(): Boolean
    ensures result
  {
    val t = "# prod\nhost = h\nport = 007\ndebug = true\n"
    val r = Server::cfg().parseLossless(t).get()
    return Server::cfg().printLossless(r.value(), r.residue()) == t
  }
}
```

Intinya ada pada predikat `ensures result`: L2 bukan komentar, melainkan diperiksa mesin saat build, dan shape yang tidak lagi memenuhinya tidak akan bisa dikompilasi. Penyuntingan melewati pasangan yang sama: ubah satu komponen dan hanya nilainya yang dicetak ulang; komponen yang *tidak berubah* mempertahankan penulisan aslinya, jadi `007` tetap `007` kecuali program benar-benar mengubah port-nya.

Sifat tanpa kehilangan adalah klaim, bukan bawaan: `isLossless()` menjawab dengan jujur, shape yang berkehilangan menolak `parseLossless` alih-alih berpura-pura dengan residue kosong, dan residue hanya diterima oleh shape yang menghasilkannya.

Nilai `String` dalam berkas config mengikuti satu aturan: teks dalam tanda kutip ganda diambil apa adanya, selain itu spasi di kedua ujungnya dipangkas. `print` memberi tanda kutip pada nilai hanya jika perlu (ada spasi di ujungnya, diawali `"`, atau berisi ` #`), jadi perjalanan bolak-balik L1 tidak pernah kehilangan spasi:

| Di dalam berkas | Dibaca sebagai |
|---|---|
| `name = "Alice"` | `Alice` |
| `name =   Alice  ` | `Alice` |
| `name = "  Alice  "` | `  Alice  ` |
| `name = Alice   # admin` | `Alice` |
| `name = "A #1"  # admin` | `A #1` |
| `name = a#b` | `a#b` |

Spasi yang diikuti `#` memulai komentar akhir baris, pada komponen mana pun. Beri tanda kutip pada nilai yang memerlukan ` #`. Penyuntingan lewat `printLossless` mempertahankan komentar baris itu.

Di dalam tanda kutip, `\"` adalah tanda kutip dan `\\` garis miring terbalik; garis miring terbalik lain dibiarkan apa adanya. Nilai berkutip tanpa `"` penutup, atau dengan `"` polos di dalamnya, adalah `Defect` pada barisnya.

<!-- en: 3c7a3189b5 -->
### Menyunting berkas lewat lensa

`Lossless` adalah lensa: `edit` memusatkan perubahan pada nilai, `render` menyusun kembali teks melalui residue. Karena `file"..."` membaca dengan setia setiap byte, tugas "ubah satu kunci di config tanpa merusaknya", yang selalu salah dikerjakan penyunting config dadakan, cukup tiga baris; dan penulisan kembalinya adalah efek yang dideklarasikan dan diperiksa jika berada dalam `tool`:

```onion
val lens = file(path).readLossless(Server::cfg()).get()
val out  = lens.edit { v -> v.copy(port = 9090) }.render()
Files::writeText(path, out)
```

Setelah itu `diff` menunjukkan tepat satu baris yang berubah. Demonya (`run/ConfigEditDemo.on`) menjalankannya sebagai tool, jadi `--plan` menampilkan pembacaan dan penulisan sebelum apa pun terjadi.

<!-- en: 6023207c41 -->
## Memeriksa shape saat build

`static def` yang mengembalikan `Boolean` dan menyatakan `ensures result` berjalan saat kompilasi, jadi sifat bolak-balik dapat diperiksa mesin. Jika memiliki parameter, pemeriksaannya memakai sampel:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

Predikat yang tipe parameternya tidak dapat dibuat sampelnya adalah kesalahan (E0113), bukan dilewati diam-diam: pemeriksaan yang tidak berjalan tidak boleh terlihat seperti pemeriksaan yang lulus.

<!-- en: 13975a5aed -->
## Menulis shape sendiri

Turunan yang disertakan (`re""`, `json`, `yaml`, `toml`, `config`) sengaja merupakan himpunan tertutup; hukumnya ikut bersamanya. Untuk format yang belum pernah dikenal kompilator, seperti rekaman lebar tetap, pembingkaian biner, atau protokol khusus, implementasikan `onion.Shape[T]` secara langsung:

```onion
class FixedWidth conforms Shape[Person] {
public:
  def this {}
  def parse(text: String, origin: Origin): Outcome[Person] { ... }
  def canPrint(): Boolean = true
  def print(v: Person): String { ... }
  def describe(): String = "fixed-width Person"
}

def fixedWidthL1(): Boolean
  ensures result
{
  val s = new FixedWidth()
  val v = new Person("KOTA", 42)
  return s.parse(s.print(v)).get() == v
}
```

Kombinator `eachLine`, `sepBy`, `xmap`, dan `orElse` tersedia begitu saja, dan kegagalan memakai kosakata `Outcome`/`Defect` yang sama dengan semua shape yang disertakan.

Build memeriksa sifat bolak-balik shape yang Anda tulis, tanpa diminta. Ia membuat nilai sampel dan mengharuskan `parse(print(v))` mengembalikan `v`:

- Nilai yang tidak kembali adalah kesalahan kompilasi (**E0114**), dan pesannya menampilkan nilai itu.
- Timpa `printable(v)` jika shape hanya dapat mencetak sebagian nilai.
- Tipe nilai yang tidak dapat dibuat sampelnya memberi peringatan W0022, dan shape yang melakukan I/O memberi W0023.
- Shape yang hanya mengurai menyatakannya dengan `canPrint(): false`, dan tidak diperiksa.

Predikat seperti `fixedWidthL1` menambahkan nilai yang Anda pilih sendiri. Jika salah, itu E0113.

<!-- en: 7b40655664 -->
## Kapan memakai `Shapes` secara langsung

`onion.Shapes` menyediakan empat konstruksi yang sama dengan yang diturunkan `shape name = ...`, sebagai API biasa, untuk shape atas tipe yang tidak Anda deklarasikan:

- `Shapes::regex`: bentuk `re"..."`
- `Shapes::json`: bentuk `json`; overload lima argumennya menerima tag komponen yang diperluas (`List[Int]`, `Nested`, `?` di akhir) dan satu thunk shape bersarang per komponen
- `Shapes::yaml`: bentuk `yaml`
- `Shapes::toml`: bentuk `toml`
- `Shapes::config`: bentuk `config`, tanpa kehilangan (`parseLossless`/`printLossless`) seperti `shape name = config`

<!-- en: 357ead54ab -->
## Lihat juga

- [Membuat Skrip](scripting.md): literal berawalan, `|>`, CLI otomatis
- [Spesifikasi bahasa](../reference/specification.md#records)
- `run/BrokenLogDemo.on`: semuanya dalam satu program
