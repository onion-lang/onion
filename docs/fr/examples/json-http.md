<!-- en: 1cd5162c29 -->
# Exemples JSON et HTTP

Onion sait, sans ajout, analyser du JSON et du YAML, envoyer des requêtes HTTP et dériver des sérialiseurs pour les enregistrements.

<!-- en: 902d3699d0 -->
## Dériver du JSON pour les enregistrements

Utilisez `derive!(Json)` sur un enregistrement pour générer automatiquement les méthodes statiques `toJson` et `fromJson`.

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

Sortie :

```json
{"id":1,"name":"Alice","email":"alice@example.com"}
```

<!-- en: 9963f5d374 -->
## Analyser des chaînes JSON

Pour du JSON ponctuel, utilisez directement le module `Json`.

```onion
val raw = "{\"count\": 42, \"items\": [\"a\", \"b\", \"c\"]}"
val map = Json::parse(raw) as Map
println("count=" + map.get("count"))
```

<!-- en: 056f28b29a -->
## Fichiers de configuration YAML

Les enregistrements peuvent aussi dériver la prise en charge de YAML avec `derive!(Yaml)`.

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val yaml = "host: localhost\nport: 8080\ndebug: false\n"
val cfg: ServerConfig? = ServerConfig::fromYaml(yaml)
if cfg != null {
  println(cfg.host() + ":" + cfg.port())
}
```

<!-- en: a9de70338f -->
## Requêtes HTTP GET

Utilisez le module `Http` pour les appels HTTP simples.

```onion
try {
  val response = Http::get("https://api.example.com/users")
  println("length=" + response.length())
} catch e: Exception {
  println("request failed: " + e.getMessage())
}
```

<!-- en: 53282bbd17 -->
## HTTP POST avec du JSON

Envoyer du JSON dans une requête POST :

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
## Exemple complet : client d'une API JSON

**`JsonApiClient.on`** montre la sérialisation d'enregistrements, HTTP GET et une solution de repli propre quand le réseau n'est pas disponible.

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
## Servir du HTTP

**`MiniService.on`** répond à des requêtes au lieu d'en envoyer. Le routage est un `match` sur le chemin : un motif d'expression régulière lie donc le groupe capturé à une valeur.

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

Le port `0` demande au système d'exploitation un port libre, et `port()` indique celui qu'il a choisi. C'est ainsi qu'on démarre un serveur dans un test sans choisir un numéro au hasard. `run/MiniWebService.on` est une version complète qui répond à ses propres requêtes puis se termine.

<!-- en: bd577fc71e -->
## TCP brut

**`TcpClient.on`** parle un protocole que `Http` ne connaît pas.

```onion
val conn = Net::connect("example.com", 80, 5000)
conn.writeLine("GET / HTTP/1.0")
conn.writeLine("Host: example.com")
conn.writeLine("")
IO::println(conn.readAll())
conn.close()
```

Accepter des connexions en est l'image miroir :

```onion
val listener = Net::listen("localhost", 0, 4)
val peer = listener.accept()
peer.writeLine("echo: " + peer.readLine())
peer.close()
listener.close()
```

<!-- en: ed6a699c78 -->
## Utilitaires pour les URL

Construire des chaînes de requête et encoder des valeurs :

```onion
val query = Http::buildQuery(["q", "onion lang", "limit", "10"])
val url = "https://api.example.com/search?" + query
println(url)
```

<!-- en: e1a6a511c3 -->
## Étapes suivantes

- [Scripts et ligne de commande](scripting.md) - Arguments et exécution de processus
- [Asynchronisme et concurrence](async.md) - Faire des appels HTTP en parallèle
- [Bibliothèque standard](../reference/stdlib.md) - API complète de Http/Json/Yaml
