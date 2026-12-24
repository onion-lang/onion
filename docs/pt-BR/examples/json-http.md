<!-- en: 1cd5162c29 -->
# Exemplos de JSON e HTTP

O Onion já vem com suporte para ler JSON e YAML, fazer requisições HTTP e derivar serializadores para registros.

<!-- en: 902d3699d0 -->
## Derivar JSON para registros

Use `derive!(Json)` em um registro para gerar automaticamente os métodos estáticos `toJson` e `fromJson`.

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

Saída:

```json
{"id":1,"name":"Alice","email":"alice@example.com"}
```

<!-- en: 9963f5d374 -->
## Ler strings JSON

Para JSON ocasional, use diretamente o módulo `Json`.

```onion
val raw = "{\"count\": 42, \"items\": [\"a\", \"b\", \"c\"]}"
val map = Json::parse(raw) as Map
println("count=" + map.get("count"))
```

<!-- en: 056f28b29a -->
## Arquivos de configuração YAML

Registros também podem derivar suporte a YAML com `derive!(Yaml)`.

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val yaml = "host: localhost\nport: 8080\ndebug: false\n"
val cfg: ServerConfig? = ServerConfig::fromYaml(yaml)
if cfg != null {
  println(cfg.host() + ":" + cfg.port())
}
```

<!-- en: a9de70338f -->
## Requisições HTTP GET

Use o módulo `Http` para chamadas HTTP simples.

```onion
try {
  val response = Http::get("https://api.example.com/users")
  println("length=" + response.length())
} catch e: Exception {
  println("request failed: " + e.getMessage())
}
```

<!-- en: 53282bbd17 -->
## HTTP POST com JSON

Enviar JSON em uma requisição POST:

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
## Exemplo completo: cliente de uma API JSON

**`JsonApiClient.on`** mostra a serialização de registros, HTTP GET e uma saída adequada quando a rede não está disponível.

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
## Servir HTTP

**`MiniService.on`** responde a requisições em vez de fazê-las. As rotas ficam em um `match` sobre o caminho, então um padrão de expressão regular vincula o grupo capturado como um valor.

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

A porta `0` pede ao sistema operacional uma porta livre, e `port()` informa qual ele escolheu. É assim que se inicia um servidor em um teste sem escolher um número e torcer. `run/MiniWebService.on` é uma versão completa que responde às próprias requisições e termina.

<!-- en: bd577fc71e -->
## TCP puro

**`TcpClient.on`** fala um protocolo que `Http` não conhece.

```onion
val conn = Net::connect("example.com", 80, 5000)
conn.writeLine("GET / HTTP/1.0")
conn.writeLine("Host: example.com")
conn.writeLine("")
IO::println(conn.readAll())
conn.close()
```

Aceitar conexões é a imagem espelhada:

```onion
val listener = Net::listen("localhost", 0, 4)
val peer = listener.accept()
peer.writeLine("echo: " + peer.readLine())
peer.close()
listener.close()
```

<!-- en: ed6a699c78 -->
## Utilitários para URL

Montar strings de consulta e codificar valores:

```onion
val query = Http::buildQuery(["q", "onion lang", "limit", "10"])
val url = "https://api.example.com/search?" + query
println(url)
```

<!-- en: e1a6a511c3 -->
## Próximos passos

- [Scripts e linha de comando](scripting.md) - Argumentos e execução de processos
- [Assincronia e concorrência](async.md) - Fazer chamadas HTTP ao mesmo tempo
- [Biblioteca padrão](../reference/stdlib.md) - API completa de Http/Json/Yaml
