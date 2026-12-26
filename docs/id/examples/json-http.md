<!-- en: 1cd5162c29 -->
# Contoh JSON dan HTTP

Onion memiliki dukungan bawaan untuk penguraian JSON dan YAML, permintaan HTTP, serta penurunan serializer untuk record.

<!-- en: 902d3699d0 -->
## Menurunkan JSON untuk Record

Gunakan `derive!(Json)` pada record untuk membuat metode statis `toJson` dan `fromJson` secara otomatis.

```onion
record User(id: Int, name: String, email: String) derive!(Json)

val user = new User(1, "Alice", "alice@example.com")
val json = user.toJson()
println(json)

val parsed: User? = User::fromJson(json)
if parsed != null {
  println("name=" + parsed.name())
}
```

Keluaran:

```json
{"id":1,"name":"Alice","email":"alice@example.com"}
```

<!-- en: 9963f5d374 -->
## Mengurai String JSON

Untuk JSON sekali pakai, gunakan modul `Json` secara langsung.

```onion
val raw = "{\"count\": 42, \"items\": [\"a\", \"b\", \"c\"]}"
val map = Json::parse(raw) as Map
println("count=" + map.get("count"))
```

<!-- en: 056f28b29a -->
## Berkas Konfigurasi YAML

Record juga dapat menurunkan dukungan YAML dengan `derive!(Yaml)`.

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val yaml = "host: localhost\nport: 8080\ndebug: false\n"
val cfg: ServerConfig? = ServerConfig::fromYaml(yaml)
if cfg != null {
  println(cfg.host() + ":" + cfg.port())
}
```

<!-- en: a9de70338f -->
## Permintaan HTTP GET

Gunakan modul `Http` untuk pemanggilan HTTP sederhana.

```onion
try {
  val response = Http::get("https://api.example.com/users")
  println("length=" + response.length())
} catch e: Exception {
  println("request failed: " + e.getMessage())
}
```

<!-- en: 53282bbd17 -->
## HTTP POST dengan JSON

Mengirim JSON dalam permintaan POST:

```onion
val payload = "{\"name\":\"Alice\",\"age\":30}"
try {
  val response = Http::postJson("https://api.example.com/users", payload)
  println(response)
} catch e: Exception {
  println("request failed")
}
```

<!-- en: 394f7f2ad6 -->
## Contoh Lengkap: Klien API JSON

**`JsonApiClient.on`** menunjukkan serialisasi record, HTTP GET, dan cadangan yang mulus saat jaringan tidak tersedia.

```onion
record User(id: Int, name: String, email: String) derive!(Json)

val userJson = "{\"id\":1,\"name\":\"Alice\",\"email\":\"alice@example.com\"}"
val user = User::fromJson(userJson)
if user != null {
  println("parsed " + user.name())
}

val url = "https://httpbin.org/get"
try {
  val response = Http::get(url)
  println("http status length=" + response.length())
} catch e: Exception {
  println("network request skipped")
}

// Round-trip
val bob = new User(42, "Bob", "bob@example.com")
val back = User::fromJson(bob.toJson())
if back != null {
  println("roundtrip=" + back.name())
}
```

<!-- en: e9c1153ad3 -->
## Melayani HTTP

**`MiniService.on`** menjawab permintaan, bukan membuatnya. Perutean ada di `match` atas path, sehingga pola regex mengikat grup yang ditangkapnya sebagai nilai.

```onion
val server = Server::start("localhost", 8080)

server.handleAll((req) -> req.path() match {
  case re"/users/(\d+)" (id) => Server::json("{\"id\": " + id + "}")
  case "/health" => Server::text("ok")
  case _ => Server::notFound()
})

IO::println("listening on " + server.port())
server.await()
```

Port `0` meminta port kosong kepada sistem operasi, dan `port()` melaporkan port yang dipilih. Begitulah cara memulai server dalam pengujian tanpa memilih angka dan berharap-harap. `run/MiniWebService.on` adalah versi lengkap yang menjawab permintaannya sendiri lalu keluar.

<!-- en: bd577fc71e -->
## TCP Mentah

**`TcpClient.on`** menggunakan protokol yang tidak dikenal `Http`.

```onion
val conn = Net::connect("example.com", 80, 5000)
conn.writeLine("GET / HTTP/1.0")
conn.writeLine("Host: example.com")
conn.writeLine("")
IO::println(conn.readAll())
conn.close()
```

Menerima koneksi adalah kebalikannya:

```onion
val listener = Net::listen("localhost", 0, 4)
val peer = listener.accept()
peer.writeLine("echo: " + peer.readLine())
peer.close()
listener.close()
```

<!-- en: ed6a699c78 -->
## Utilitas URL

Menyusun string kueri dan mengodekan nilai:

```onion
val query = Http::buildQuery(["q", "onion lang", "limit", "10"])
val url = "https://api.example.com/search?" + query
println(url)
```

<!-- en: e1a6a511c3 -->
## Langkah Berikutnya

- [Contoh Skrip](scripting.md) - Argumen CLI dan menjalankan proses
- [Contoh Asinkron](async.md) - Melakukan pemanggilan HTTP secara konkuren
- [Referensi Pustaka Standar](../reference/stdlib.md) - API Http/Json/Yaml selengkapnya
