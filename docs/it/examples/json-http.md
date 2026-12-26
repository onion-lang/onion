<!-- en: 1cd5162c29 -->
# Esempi JSON e HTTP

Onion supporta in modo nativo la lettura di JSON e YAML, le richieste HTTP e la derivazione di serializzatori per i record.

<!-- en: 902d3699d0 -->
## Derivare JSON per i record

Usa `derive!(Json)` su un record per generare automaticamente i metodi statici `toJson` e `fromJson`.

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

Output:

```json
{"id":1,"name":"Alice","email":"alice@example.com"}
```

<!-- en: 9963f5d374 -->
## Leggere stringhe JSON

Per JSON occasionale, usa direttamente il modulo `Json`.

```onion
val raw = "{\"count\": 42, \"items\": [\"a\", \"b\", \"c\"]}"
val map = Json::parse(raw) as Map
println("count=" + map.get("count"))
```

<!-- en: 056f28b29a -->
## File di configurazione YAML

I record possono derivare anche il supporto YAML con `derive!(Yaml)`.

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val yaml = "host: localhost\nport: 8080\ndebug: false\n"
val cfg: ServerConfig? = ServerConfig::fromYaml(yaml)
if cfg != null {
  println(cfg.host() + ":" + cfg.port())
}
```

<!-- en: a9de70338f -->
## Richieste HTTP GET

Usa il modulo `Http` per semplici chiamate HTTP.

```onion
try {
  val response = Http::get("https://api.example.com/users")
  println("length=" + response.length())
} catch e: Exception {
  println("request failed: " + e.getMessage())
}
```

<!-- en: 53282bbd17 -->
## HTTP POST con JSON

Inviare JSON in una richiesta POST:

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
## Esempio completo: client di API JSON

**`JsonApiClient.on`** mostra la serializzazione di record, una HTTP GET e un ripiego ordinato quando la rete non è disponibile.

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
## Servire HTTP

**`MiniService.on`** risponde alle richieste invece di farle. Il routing sta in un `match` sul percorso, quindi un pattern con espressione regolare associa a un valore il gruppo catturato.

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

La porta `0` chiede al sistema operativo una porta libera e `port()` riporta quella scelta: è così che si avvia un server in un test, senza scegliere un numero e sperare. `run/MiniWebService.on` è una versione completa che risponde alle proprie richieste ed esce.

<!-- en: bd577fc71e -->
## TCP puro

**`TcpClient.on`** parla un protocollo che `Http` non parla.

```onion
val conn = Net::connect("example.com", 80, 5000)
conn.writeLine("GET / HTTP/1.0")
conn.writeLine("Host: example.com")
conn.writeLine("")
IO::println(conn.readAll())
conn.close()
```

Accettare connessioni è l'operazione speculare:

```onion
val listener = Net::listen("localhost", 0, 4)
val peer = listener.accept()
peer.writeLine("echo: " + peer.readLine())
peer.close()
listener.close()
```

<!-- en: ed6a699c78 -->
## Utilità per gli URL

Costruire stringhe di query e codificare valori:

```onion
val query = Http::buildQuery(["q", "onion lang", "limit", "10"])
val url = "https://api.example.com/search?" + query
println(url)
```

<!-- en: e1a6a511c3 -->
## Prossimi passi

- [Esempi di script](scripting.md) - Argomenti da CLI ed esecuzione di processi
- [Esempi asincroni](async.md) - Fare chiamate HTTP in parallelo
- [Riferimento della libreria standard](../reference/stdlib.md) - API completa di Http/Json/Yaml
