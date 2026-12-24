<!-- en: 1cd5162c29 -->
# JSON과 HTTP 예제

Onion은 JSON과 YAML 해석, HTTP 요청, 레코드의 직렬화 파생을 기본으로 지원합니다.

<!-- en: 902d3699d0 -->
## 레코드에 JSON 파생하기

레코드에 `derive!(Json)`을 쓰면 정적 메서드 `toJson`과 `fromJson`이 자동으로 생깁니다.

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

출력:

```json
{"id":1,"name":"Alice","email":"alice@example.com"}
```

<!-- en: 9963f5d374 -->
## JSON 문자열 해석하기

임시로 JSON을 다룰 때는 `Json` 모듈을 직접 쓰세요.

```onion
val raw = "{\"count\": 42, \"items\": [\"a\", \"b\", \"c\"]}"
val map = Json::parse(raw) as Map
println("count=" + map.get("count"))
```

<!-- en: 056f28b29a -->
## YAML 설정 파일

레코드는 `derive!(Yaml)`로 YAML 지원도 파생할 수 있습니다.

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val yaml = "host: localhost\nport: 8080\ndebug: false\n"
val cfg: ServerConfig? = ServerConfig::fromYaml(yaml)
if cfg != null {
  println(cfg.host() + ":" + cfg.port())
}
```

<!-- en: a9de70338f -->
## HTTP GET 요청

간단한 HTTP 호출에는 `Http` 모듈을 쓰세요.

```onion
try {
  val response = Http::get("https://api.example.com/users")
  println("length=" + response.length())
} catch e: Exception {
  println("request failed: " + e.getMessage())
}
```

<!-- en: 53282bbd17 -->
## HTTP POST로 JSON 보내기

POST 요청으로 JSON을 보냅니다.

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
## 완성 예제: JSON API 클라이언트

**`JsonApiClient.on`** 은 레코드 직렬화, HTTP GET, 네트워크를 쓸 수 없을 때의 매끄러운 대처를 보여 줍니다.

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
## HTTP 서비스 제공하기

**`MiniService.on`** 은 요청을 보내는 대신 요청에 답합니다. 라우팅은 경로에 대한 `match`로 쓰므로, 정규식 패턴이 캡처한 그룹을 값으로 바인딩합니다.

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

포트 `0`은 운영체제에 빈 포트를 요청하고, `port()`는 선택된 포트를 알려 줍니다. 그래서 테스트에서 아무 번호나 고르고 운에 맡기지 않아도 서버를 시작할 수 있습니다. `run/MiniWebService.on`은 스스로 보낸 요청에 답하고 종료하는 완성된 버전입니다.

<!-- en: bd577fc71e -->
## 원시 TCP

**`TcpClient.on`** 은 `Http`가 지원하지 않는 프로토콜을 사용합니다.

```onion
val conn = Net::connect("example.com", 80, 5000)
conn.writeLine("GET / HTTP/1.0")
conn.writeLine("Host: example.com")
conn.writeLine("")
IO::println(conn.readAll())
conn.close()
```

연결을 받는 쪽은 그 반대입니다.

```onion
val listener = Net::listen("localhost", 0, 4)
val peer = listener.accept()
peer.writeLine("echo: " + peer.readLine())
peer.close()
listener.close()
```

<!-- en: ed6a699c78 -->
## URL 유틸리티

쿼리 문자열을 만들고 값을 인코딩합니다.

```onion
val query = Http::buildQuery(["q", "onion lang", "limit", "10"])
val url = "https://api.example.com/search?" + query
println(url)
```

<!-- en: e1a6a511c3 -->
## 다음 단계

- [스크립팅과 CLI](scripting.md) - CLI 인수와 프로세스 실행
- [비동기와 동시성](async.md) - HTTP 호출을 동시에 하기
- [표준 라이브러리](../reference/stdlib.md) - Http/Json/Yaml API 전체
