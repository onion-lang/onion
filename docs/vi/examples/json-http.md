<!-- en: 1cd5162c29 -->
# Ví dụ JSON và HTTP

Onion hỗ trợ sẵn việc phân tích JSON và YAML, gửi yêu cầu HTTP, và sinh bộ tuần tự hóa cho record.

<!-- en: 902d3699d0 -->
## Sinh JSON cho record

Dùng `derive!(Json)` trên record để tự động sinh các phương thức tĩnh `toJson` và `fromJson`.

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

Kết quả:

```json
{"id":1,"name":"Alice","email":"alice@example.com"}
```

<!-- en: 9963f5d374 -->
## Phân tích chuỗi JSON

Với JSON dùng một lần, hãy dùng trực tiếp module `Json`.

```onion
val raw = "{\"count\": 42, \"items\": [\"a\", \"b\", \"c\"]}"
val map = Json::parse(raw) as Map
println("count=" + map.get("count"))
```

<!-- en: 056f28b29a -->
## Tệp cấu hình YAML

Record cũng có thể sinh hỗ trợ YAML bằng `derive!(Yaml)`.

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val yaml = "host: localhost\nport: 8080\ndebug: false\n"
val cfg: ServerConfig? = ServerConfig::fromYaml(yaml)
if cfg != null {
  println(cfg.host() + ":" + cfg.port())
}
```

<!-- en: a9de70338f -->
## Yêu cầu HTTP GET

Dùng module `Http` cho các lời gọi HTTP đơn giản.

```onion
try {
  val response = Http::get("https://api.example.com/users")
  println("length=" + response.length())
} catch e: Exception {
  println("request failed: " + e.getMessage())
}
```

<!-- en: 53282bbd17 -->
## HTTP POST với JSON

Gửi JSON trong yêu cầu POST:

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
## Ví dụ hoàn chỉnh: client của API JSON

**`JsonApiClient.on`** minh họa việc tuần tự hóa record, HTTP GET và phương án dự phòng êm thấm khi không có mạng.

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
## Phục vụ HTTP

**`MiniService.on`** trả lời yêu cầu thay vì gửi yêu cầu. Việc định tuyến nằm trong `match` trên đường dẫn, nên mẫu biểu thức chính quy gắn nhóm bắt giữ được vào một giá trị.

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

Cổng `0` yêu cầu hệ điều hành cấp một cổng trống, và `port()` cho biết cổng đã được chọn. Đó là cách khởi động máy chủ trong bài kiểm thử mà không phải chọn một con số rồi cầu may. `run/MiniWebService.on` là phiên bản hoàn chỉnh, tự trả lời các yêu cầu của mình rồi thoát.

<!-- en: bd577fc71e -->
## TCP thuần

**`TcpClient.on`** dùng một giao thức mà `Http` không hỗ trợ.

```onion
val conn = Net::connect("example.com", 80, 5000)
conn.writeLine("GET / HTTP/1.0")
conn.writeLine("Host: example.com")
conn.writeLine("")
IO::println(conn.readAll())
conn.close()
```

Phía chấp nhận kết nối là hình ảnh đối xứng:

```onion
val listener = Net::listen("localhost", 0, 4)
val peer = listener.accept()
peer.writeLine("echo: " + peer.readLine())
peer.close()
listener.close()
```

<!-- en: ed6a699c78 -->
## Tiện ích URL

Dựng chuỗi truy vấn và mã hóa giá trị:

```onion
val query = Http::buildQuery(["q", "onion lang", "limit", "10"])
val url = "https://api.example.com/search?" + query
println(url)
```

<!-- en: e1a6a511c3 -->
## Bước tiếp theo

- [Ví dụ viết script](scripting.md) - Đối số CLI và chạy tiến trình
- [Ví dụ bất đồng bộ](async.md) - Gọi HTTP đồng thời
- [Tham khảo thư viện chuẩn](../reference/stdlib.md) - API đầy đủ của Http/Json/Yaml
