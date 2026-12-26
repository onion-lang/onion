<!-- en: 1cd5162c29 -->
# JSON ve HTTP Örnekleri

Onion; JSON ve YAML ayrıştırmayı, HTTP isteklerini ve record'lar için serileştirici türetmeyi yerleşik olarak destekler.

<!-- en: 902d3699d0 -->
## Record'lar için JSON Türetme

`toJson` ve `fromJson` statik metotlarını otomatik üretmek için record'da `derive!(Json)` kullanın.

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

Çıktı:

```json
{"id":1,"name":"Alice","email":"alice@example.com"}
```

<!-- en: 9963f5d374 -->
## JSON String'lerini Ayrıştırma

Tek seferlik JSON için doğrudan `Json` modülünü kullanın.

```onion
val raw = "{\"count\": 42, \"items\": [\"a\", \"b\", \"c\"]}"
val map = Json::parse(raw) as Map
println("count=" + map.get("count"))
```

<!-- en: 056f28b29a -->
## YAML Yapılandırma Dosyaları

Record'lar `derive!(Yaml)` ile YAML desteği de türetebilir.

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val yaml = "host: localhost\nport: 8080\ndebug: false\n"
val cfg: ServerConfig? = ServerConfig::fromYaml(yaml)
if cfg != null {
  println(cfg.host() + ":" + cfg.port())
}
```

<!-- en: a9de70338f -->
## HTTP GET İstekleri

Basit HTTP çağrıları için `Http` modülünü kullanın.

```onion
try {
  val response = Http::get("https://api.example.com/users")
  println("length=" + response.length())
} catch e: Exception {
  println("request failed: " + e.getMessage())
}
```

<!-- en: 53282bbd17 -->
## JSON ile HTTP POST

POST isteğinde JSON gönderme:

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
## Eksiksiz Örnek: JSON API İstemcisi

**`JsonApiClient.on`**; record serileştirmeyi, HTTP GET'i ve ağ kullanılamadığında sorunsuz geri dönüşü gösterir.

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
## HTTP Sunma

**`MiniService.on`** istek yapmak yerine istekleri yanıtlar. Yönlendirme, adres üzerindeki `match` içindedir; bu yüzden düzenli ifade kalıbı yakaladığı grubu bir değere bağlar.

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

`0` portu, işletim sisteminden boş bir port ister; `port()` seçilen portu bildirir. Testte sunucu, bir sayı seçip şansa bırakmadan böyle başlatılır. `run/MiniWebService.on`, kendi isteklerini yanıtlayıp çıkan eksiksiz bir sürümdür.

<!-- en: bd577fc71e -->
## Ham TCP

**`TcpClient.on`**, `Http`'nin konuşmadığı bir protokolü konuşur.

```onion
val conn = Net::connect("example.com", 80, 5000)
conn.writeLine("GET / HTTP/1.0")
conn.writeLine("Host: example.com")
conn.writeLine("")
IO::println(conn.readAll())
conn.close()
```

Bağlantı kabul etmek bunun aynadaki görüntüsüdür:

```onion
val listener = Net::listen("localhost", 0, 4)
val peer = listener.accept()
peer.writeLine("echo: " + peer.readLine())
peer.close()
listener.close()
```

<!-- en: ed6a699c78 -->
## URL Yardımcıları

Sorgu dizgisi kurma ve değerleri kodlama:

```onion
val query = Http::buildQuery(["q", "onion lang", "limit", "10"])
val url = "https://api.example.com/search?" + query
println(url)
```

<!-- en: e1a6a511c3 -->
## Sonraki Adımlar

- [Betik Örnekleri](scripting.md) - CLI argümanları ve süreç çalıştırma
- [Asenkron Örnekler](async.md) - HTTP çağrılarını eşzamanlı yapma
- [Standart Kütüphane Başvurusu](../reference/stdlib.md) - Http/Json/Yaml API'sinin tamamı
