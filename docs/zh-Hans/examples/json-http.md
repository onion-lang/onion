<!-- en: 1cd5162c29 -->
# JSON 与 HTTP 示例

Onion 内置支持解析 JSON 和 YAML、发送 HTTP 请求，以及为记录派生序列化器。

<!-- en: 902d3699d0 -->
## 为记录派生 JSON

在记录上使用 `derive!(Json)`，自动生成静态方法 `toJson` 和 `fromJson`。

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

输出：

```json
{"id":1,"name":"Alice","email":"alice@example.com"}
```

<!-- en: 9963f5d374 -->
## 解析 JSON 字符串

临时处理 JSON 时，直接使用 `Json` 模块。

```onion
val raw = "{\"count\": 42, \"items\": [\"a\", \"b\", \"c\"]}"
val map = Json::parse(raw) as Map
println("count=" + map.get("count"))
```

<!-- en: 056f28b29a -->
## YAML 配置文件

记录也可以用 `derive!(Yaml)` 派生对 YAML 的支持。

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val yaml = "host: localhost\nport: 8080\ndebug: false\n"
val cfg: ServerConfig? = ServerConfig::fromYaml(yaml)
if cfg != null {
  println(cfg.host() + ":" + cfg.port())
}
```

<!-- en: a9de70338f -->
## HTTP GET 请求

简单的 HTTP 调用使用 `Http` 模块。

```onion
try {
  val response = Http::get("https://api.example.com/users")
  println("length=" + response.length())
} catch e: Exception {
  println("request failed: " + e.getMessage())
}
```

<!-- en: 53282bbd17 -->
## 用 HTTP POST 发送 JSON

在 POST 请求中发送 JSON：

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
## 完整示例：JSON API 客户端

**`JsonApiClient.on`** 演示记录的序列化、HTTP GET，以及网络不可用时的妥善处理。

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
## 提供 HTTP 服务

**`MiniService.on`** 不发出请求，而是回答请求。路由写在对路径的 `match` 中，所以正则模式会把捕获的组绑定为值。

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

端口 `0` 向操作系统请求一个空闲端口，`port()` 报告选中的端口。这样，在测试中启动服务器时就不必随便挑一个号码再碰运气。`run/MiniWebService.on` 是完整的版本，它会回答自己发出的请求，然后退出。

<!-- en: bd577fc71e -->
## 原始 TCP

**`TcpClient.on`** 使用 `Http` 不支持的协议。

```onion
val conn = Net::connect("example.com", 80, 5000)
conn.writeLine("GET / HTTP/1.0")
conn.writeLine("Host: example.com")
conn.writeLine("")
IO::println(conn.readAll())
conn.close()
```

接受连接则正好相反：

```onion
val listener = Net::listen("localhost", 0, 4)
val peer = listener.accept()
peer.writeLine("echo: " + peer.readLine())
peer.close()
listener.close()
```

<!-- en: ed6a699c78 -->
## URL 工具

构建查询字符串并对值进行编码：

```onion
val query = Http::buildQuery(["q", "onion lang", "limit", "10"])
val url = "https://api.example.com/search?" + query
println(url)
```

<!-- en: e1a6a511c3 -->
## 下一步

- [脚本与命令行](scripting.md) - 命令行参数与执行进程
- [异步与并发](async.md) - 并发地进行 HTTP 调用
- [标准库](../reference/stdlib.md) - 完整的 Http/Json/Yaml API
