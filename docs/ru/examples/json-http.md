<!-- en: 1cd5162c29 -->
# Примеры JSON и HTTP

Onion из коробки умеет разбирать JSON и YAML, отправлять HTTP-запросы и порождать сериализаторы для записей.

<!-- en: 902d3699d0 -->
## Порождение JSON для записей

Укажите у записи `derive!(Json)`, чтобы автоматически получить статические методы `toJson` и `fromJson`.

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

Вывод:

```json
{"id":1,"name":"Alice","email":"alice@example.com"}
```

<!-- en: 9963f5d374 -->
## Разбор строк JSON

Для разовой работы с JSON используйте модуль `Json` напрямую.

```onion
val raw = "{\"count\": 42, \"items\": [\"a\", \"b\", \"c\"]}"
val map = Json::parse(raw) as Map
println("count=" + map.get("count"))
```

<!-- en: 056f28b29a -->
## Файлы конфигурации YAML

Записи могут получить и поддержку YAML с помощью `derive!(Yaml)`.

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val yaml = "host: localhost\nport: 8080\ndebug: false\n"
val cfg: ServerConfig? = ServerConfig::fromYaml(yaml)
if cfg != null {
  println(cfg.host() + ":" + cfg.port())
}
```

<!-- en: a9de70338f -->
## Запросы HTTP GET

Для простых HTTP-вызовов используйте модуль `Http`.

```onion
try {
  val response = Http::get("https://api.example.com/users")
  println("length=" + response.length())
} catch e: Exception {
  println("request failed: " + e.getMessage())
}
```

<!-- en: 53282bbd17 -->
## HTTP POST с JSON

Отправка JSON в запросе POST:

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
## Полный пример: клиент JSON API

**`JsonApiClient.on`** показывает сериализацию записей, HTTP GET и аккуратный запасной путь, когда сеть недоступна.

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
## Обслуживание HTTP

**`MiniService.on`** отвечает на запросы, а не отправляет их. Маршруты заданы в `match` по пути, поэтому образец с регулярным выражением связывает захваченную группу со значением.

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

Порт `0` просит у операционной системы свободный порт, а `port()` сообщает, какой она выбрала. Так сервер запускают в тесте, не выбирая номер наугад. `run/MiniWebService.on` - полный вариант, который отвечает на собственные запросы и завершается.

<!-- en: bd577fc71e -->
## Чистый TCP

**`TcpClient.on`** говорит по протоколу, которого `Http` не знает.

```onion
val conn = Net::connect("example.com", 80, 5000)
conn.writeLine("GET / HTTP/1.0")
conn.writeLine("Host: example.com")
conn.writeLine("")
IO::println(conn.readAll())
conn.close()
```

Приём соединений - зеркальное отражение:

```onion
val listener = Net::listen("localhost", 0, 4)
val peer = listener.accept()
peer.writeLine("echo: " + peer.readLine())
peer.close()
listener.close()
```

<!-- en: ed6a699c78 -->
## Утилиты для URL

Построение строки запроса и кодирование значений:

```onion
val query = Http::buildQuery(["q", "onion lang", "limit", "10"])
val url = "https://api.example.com/search?" + query
println(url)
```

<!-- en: e1a6a511c3 -->
## Что дальше

- [Скрипты и командная строка](scripting.md) - аргументы и запуск процессов
- [Асинхронность и параллелизм](async.md) - параллельные HTTP-вызовы
- [Стандартная библиотека](../reference/stdlib.md) - полный API Http/Json/Yaml
