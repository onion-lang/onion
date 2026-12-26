<!-- en: 30948890a4 -->
# Contoh Skrip dan CLI

Onion cocok untuk skrip baris perintah dan tugas otomatisasi kecil. Halaman ini menunjukkan pola praktis untuk penguraian argumen, menjalankan proses, dan I/O berkas.

<!-- en: cc857aecb2 -->
## Mengurai Argumen Baris Perintah

Gunakan modul `Args` untuk mengurai flag, opsi, dan argumen posisional.

```onion
val parsed = Args::parse(args)

val name: String = parsed.option("name", "World")
val count: Int = parsed.intOption("count", 1)
val verbose: Boolean = parsed.flag("verbose")
val rest: List[String] = parsed.positional()

if verbose {
  println("name=" + name + " count=" + count)
}

for var i: Int = 0; i < count; i = i + 1 {
  println("Hello, " + name + "!")
}
```

Jalankan dengan:

```bash
onion greet.on --name Alice --count 3 --verbose
```

<!-- en: 251f0aaa47 -->
## Membaca dan Menulis Berkas

Gunakan literal sumber daya `file"..."`, atau fungsi `file(...)` untuk path dinamis.

```onion
val content: String = file("input.txt").text()
println("Read " + content.length() + " characters")

file("output.txt").write("Hello from Onion\n")
```

Berkas CSV juga didukung:

```onion
val rows: List[Map[String, String]] = file("data.csv").csvRows()
foreach row: Object in rows {
  val m = row as Map
  println("name=" + m.get("name") + " age=" + m.get("age"))
}
```

<!-- en: d7aed3cb24 -->
## Menjalankan Perintah Shell

Modul `Proc` memudahkan menjalankan program eksternal dan mengambil keluarannya.

```onion
val result = Proc::capture("git", "status")
if result.succeeded() {
  println(result.stdout())
} else {
  println("failed: " + result.stderr())
}
```

Anda juga dapat menjalankan pipeline melalui shell:

```onion
val sorted = Proc::capture("sh", "-c", "cat words.txt | sort | uniq -c")
println(sorted.stdout())
```

<!-- en: 223a3c8ce8 -->
## Impor Statis untuk Skrip yang Lebih Bersih

Impor metode statis satu per satu agar nama kelas tidak perlu diulang:

```onion
import { java.lang.Math::max; java.lang.Math::min; }

println(max(10, 20))
println(min(10, 20))
```

Anda juga dapat mengimpor semua anggota statis sebuah kelas:

```onion
import { java.lang.Math }

println(max(10, 20))
println(Math::PI)
```

<!-- en: 6c7c37b0c4 -->
## Contoh Lengkap: CLI dan Berkas Konfigurasi

**`ConfigApp.on`** menggabungkan penguraian argumen dengan berkas konfigurasi YAML.

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

def defaultConfig(): ServerConfig {
  return new ServerConfig("localhost", 8080, false)
}

val parsed = Args::parse(args)
val configPath: String = parsed.option("config", "")
val portOverride: Int = parsed.intOption("port", -1)
val debugFlag: Boolean = parsed.flag("debug")

val base: ServerConfig =
  if configPath.length() > 0 {
    val loaded = ServerConfig::fromYaml(file(configPath).text())
    if loaded != null { loaded } else { defaultConfig() }
  } else {
    defaultConfig()
  }

val port = if portOverride >= 0 { portOverride } else { base.port() }
val debug = if debugFlag { true } else { base.debug() }

println("host=" + base.host())
println("port=" + port)
println("debug=" + debug)
```

Jalankan dengan:

```bash
onion ConfigApp.on --config server.yaml --port 9000 --debug
```

<!-- en: 6b3779d669 -->
## Contoh Pipeline Proses

**`ShellPipeline.on`** menjalankan `wc`, `sort`, dan `head` sebagai pipeline.

```onion
val inputPath = "words.txt"

val countResult = Proc::capture("wc", "-l", inputPath)
println("wc exit=" + countResult.status() + " out=" + countResult.stdout().trim())

val pipelineResult = Proc::capture("sh", "-c", "sort " + inputPath + " | head -n 3")
println(pipelineResult.stdout())
```

<!-- en: b5a512c21c -->
## Pengonversi Satuan dengan Metode Ekstensi

**`UnitConverter.on`** menggunakan metode ekstensi untuk menambahkan konversi satuan ke `Double`.

```onion
extension Double {
  def celsiusToFahrenheit(): Double {
    return this * 9.0 / 5.0 + 32.0
  }
  def kilometersToMiles(): Double {
    return this * 0.621371
  }
  def rounded(decimals: Int): Double {
    val factor = Math::pow(10.0, decimals as Double)
    return (Math::round(this * factor) as Double) / factor
  }
}

val celsius = 25.0
println(celsius + "C = " + celsius.celsiusToFahrenheit().rounded(2) + "F")
```

<!-- en: 841fe08d68 -->
## Membaca log, dan melaporkan baris yang tidak terbaca

`parseAll` membuang baris yang salah bentuk tanpa jejak. Shape mengembalikan satu `Outcome` per baris, sehingga Anda memiliki baris yang terbaca sekaligus alasan sisanya gagal, lengkap dengan nomor baris.

**`LogLines.on`**

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}

def main(): void {
  val log = "10.0.0.1 GET /a 200\nbroken line\n10.0.0.2 GET /b 404"
  val each = Access::common().eachLine(log, Origin::atLine("access.log", 1))

  val rows = Outcome::values(each)
  val bad = Outcome::defects(each)

  println(rows.size + " read, " + bad.size + " not read")
  foreach d: Defect in bad {
    println("  line " + d.origin().line() + ": " + d.expected())
  }

  val first = rows[0] as Access
  println(Access::common().print(first))
}
```

<!-- en: 722b67310f -->
## Menyunting konfigurasi tanpa merusaknya

**ConfigEdit.on**

```onion
record Server(host: String, port: Int, debug: Boolean) {
  shape cfg = config
}

tool setport(path: String, port: Int): Int
  requires { read(path), write(path), console }
{
  val read = file(path).readLossless(Server::cfg())
  if read.isBad() { return 1 }
  val out = read.get().edit { v -> v.copy(port = port) }.render()
  Files::writeText(path, out)
  IO::println("port -> " + port)
  return 0
}
```

Komentar, baris kosong, urutan kunci, spasi, dan kunci yang tidak dikenal semuanya bertahan; `diff` hanya menampilkan satu baris. `--plan` menampilkan pembacaan dan penulisan sebelum apa pun terjadi.

<!-- en: 33ccf282a7 -->
## Langkah Berikutnya

- [Contoh JSON dan HTTP](json-http.md) - Skrip untuk jaringan dan format data
- [Contoh Penanganan Kesalahan](error-handling.md) - Memvalidasi masukan dan menangani kegagalan
- [Alat: Penjalan Skrip](../tools/script-runner.md) - Menjalankan skrip secara langsung
