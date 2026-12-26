<!-- en: 1cd5162c29 -->
# JSON 與 HTTP 範例

Onion 內建支援 JSON 與 YAML 剖析、HTTP 請求，以及為記錄衍生序列化程式。

<!-- en: 902d3699d0 -->
## 為記錄衍生 JSON

在記錄上使用 `derive!(Json)`，即可自動產生靜態方法 `toJson` 與 `fromJson`。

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

輸出：

```json
{"id":1,"name":"Alice","email":"alice@example.com"}
```

<!-- en: 9963f5d374 -->
## 剖析 JSON 字串

對於臨時的 JSON，請直接使用 `Json` 模組。

```onion
val raw = "{\"count\": 42, \"items\": [\"a\", \"b\", \"c\"]}"
val map = Json::parse(raw) as Map
println("count=" + map.get("count"))
```

<!-- en: 056f28b29a -->
## YAML 設定檔

記錄也可以用 `derive!(Yaml)` 衍生 YAML 支援。

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val yaml = "host: localhost\nport: 8080\ndebug: false\n"
val cfg: ServerConfig? = ServerConfig::fromYaml(yaml)
if cfg != null {
  println(cfg.host() + ":" + cfg.port())
}
```

<!-- en: a9de70338f -->
## HTTP GET 請求

簡單的 HTTP 呼叫請使用 `Http` 模組。

```onion
try {
  val response = Http::get("https://api.example.com/users")
  println("length=" + response.length())
} catch e: Exception {
  println("request failed: " + e.getMessage())
}
```

<!-- en: 53282bbd17 -->
## 以 HTTP POST 傳送 JSON

在 POST 請求中傳送 JSON：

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
## 完整範例：JSON API 用戶端

**`JsonApiClient.on`** 展示記錄序列化、HTTP GET，以及網路無法使用時的平順退路。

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
## 提供 HTTP 服務

**`MiniService.on`** 回應請求，而不是發出請求。路由寫在對路徑的 `match` 中，因此正規表示式模式會將擷取的群組繫結為值。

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

連接埠 `0` 會請作業系統提供空閒的連接埠，`port()` 則回報它所選的連接埠。在測試中就該這樣啟動伺服器，不必挑一個號碼碰運氣。`run/MiniWebService.on` 是完整的版本，會回應自己的請求然後結束。

<!-- en: bd577fc71e -->
## 原始 TCP

**`TcpClient.on`** 使用 `Http` 不支援的協定。

```onion
val conn = Net::connect("example.com", 80, 5000)
conn.writeLine("GET / HTTP/1.0")
conn.writeLine("Host: example.com")
conn.writeLine("")
IO::println(conn.readAll())
conn.close()
```

接受連線則是相反的一側：

```onion
val listener = Net::listen("localhost", 0, 4)
val peer = listener.accept()
peer.writeLine("echo: " + peer.readLine())
peer.close()
listener.close()
```

<!-- en: ed6a699c78 -->
## URL 工具

建立查詢字串並編碼值：

```onion
val query = Http::buildQuery(["q", "onion lang", "limit", "10"])
val url = "https://api.example.com/search?" + query
println(url)
```

<!-- en: e1a6a511c3 -->
## 下一步

- [腳本範例](scripting.md) - CLI 參數與執行行程
- [非同步範例](async.md) - 並行發出 HTTP 呼叫
- [標準函式庫參考](../reference/stdlib.md) - 完整的 Http/Json/Yaml API
