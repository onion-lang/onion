<!-- en: 1cd5162c29 -->
# Beispiele zu JSON und HTTP

Onion kann von Haus aus JSON und YAML lesen, HTTP-Anfragen senden und Serialisierer für Records ableiten.

<!-- en: 902d3699d0 -->
## JSON für Records ableiten

Verwenden Sie `derive!(Json)` an einem Record, um die statischen Methoden `toJson` und `fromJson` automatisch zu erzeugen.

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

Ausgabe:

```json
{"id":1,"name":"Alice","email":"alice@example.com"}
```

<!-- en: 9963f5d374 -->
## JSON-Zeichenketten lesen

Für gelegentliches JSON verwenden Sie das Modul `Json` direkt.

```onion
val raw = "{\"count\": 42, \"items\": [\"a\", \"b\", \"c\"]}"
val map = Json::parse(raw) as Map
println("count=" + map.get("count"))
```

<!-- en: 056f28b29a -->
## YAML-Konfigurationsdateien

Records können mit `derive!(Yaml)` auch YAML-Unterstützung ableiten.

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val yaml = "host: localhost\nport: 8080\ndebug: false\n"
val cfg: ServerConfig? = ServerConfig::fromYaml(yaml)
if cfg != null {
  println(cfg.host() + ":" + cfg.port())
}
```

<!-- en: a9de70338f -->
## HTTP-GET-Anfragen

Für einfache HTTP-Aufrufe verwenden Sie das Modul `Http`.

```onion
try {
  val response = Http::get("https://api.example.com/users")
  println("length=" + response.length())
} catch e: Exception {
  println("request failed: " + e.getMessage())
}
```

<!-- en: 53282bbd17 -->
## HTTP POST mit JSON

JSON in einer POST-Anfrage senden:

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
## Vollständiges Beispiel: Client für eine JSON-API

**`JsonApiClient.on`** zeigt die Serialisierung von Records, HTTP GET und einen sauberen Ausweichweg, wenn das Netzwerk nicht verfügbar ist.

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
## HTTP bereitstellen

**`MiniService.on`** beantwortet Anfragen, statt sie zu stellen. Das Routing steht in einem `match` über den Pfad, sodass ein Muster mit regulärem Ausdruck die eingefangene Gruppe als Wert bindet.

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

Port `0` bittet das Betriebssystem um einen freien Port, und `port()` meldet, welchen es gewählt hat. So startet man einen Server in einem Test, ohne eine Nummer zu wählen und zu hoffen. `run/MiniWebService.on` ist eine vollständige Fassung, die ihre eigenen Anfragen beantwortet und sich dann beendet.

<!-- en: bd577fc71e -->
## Reines TCP

**`TcpClient.on`** spricht ein Protokoll, das `Http` nicht kennt.

```onion
val conn = Net::connect("example.com", 80, 5000)
conn.writeLine("GET / HTTP/1.0")
conn.writeLine("Host: example.com")
conn.writeLine("")
IO::println(conn.readAll())
conn.close()
```

Verbindungen anzunehmen ist das Spiegelbild:

```onion
val listener = Net::listen("localhost", 0, 4)
val peer = listener.accept()
peer.writeLine("echo: " + peer.readLine())
peer.close()
listener.close()
```

<!-- en: ed6a699c78 -->
## Hilfsmittel für URLs

Query-Strings aufbauen und Werte kodieren:

```onion
val query = Http::buildQuery(["q", "onion lang", "limit", "10"])
val url = "https://api.example.com/search?" + query
println(url)
```

<!-- en: e1a6a511c3 -->
## Nächste Schritte

- [Skripte und Kommandozeile](scripting.md) - Argumente und Prozesse
- [Asynchronität und Nebenläufigkeit](async.md) - HTTP-Aufrufe nebenläufig ausführen
- [Standardbibliothek](../reference/stdlib.md) - Vollständige API von Http/Json/Yaml
