<!-- en: 82bb94413a -->
# 웹 앱

Onion은 표준 라이브러리만으로 단일 페이지 앱(SPA)과 그 뒤의 JSON API를 제공합니다. 화면은 브라우저가 그리고, 서버는 레코드를 다룹니다.

HTML 템플릿 언어는 없습니다. **레코드가 곧 계약입니다.** 들어오는 것을 검증하고, 나가는 것의 형태를 정하며, 페이지를 검사하는 TypeScript 타입이 됩니다.

<!-- en: f333b4c26d -->
## 시작하기

```bash
onion new --web shop
cd shop
onion run                  # http://localhost:8080/
onion test
```

`src/app.on`에 API를, `web/`에 페이지를, 그리고 테스트 하나를 만듭니다. `onion init --web`은 현재 디렉터리에서 같은 일을 합니다.

<!-- en: 18d775c8e1 -->
## 완전한 앱

**`todos.on`**

```onion
import {
  onion.Server
  java.util.concurrent.ConcurrentSkipListMap
  java.util.concurrent.atomic.AtomicLong
}

record Todo(id: Long, title: String) { shape doc = json }
record Draft(title: String) { shape doc = json }

val todos = new ConcurrentSkipListMap[Long, Todo]()
val ids = new AtomicLong()

val server = Server::start("localhost", 8080)
val api = server.api("/api")

api.get("/todos").returns(Todo::doc().list()) { req -> todos.values().toList }

api.post("/todos").takes(Draft::doc()).returns(Todo::doc()) { req, draft ->
  val todo = new Todo(ids.incrementAndGet(), draft.title())
  todos.put(todo.id(), todo)
  todo
}

api.delete("/todos/:id").runs { req ->
  if todos.remove(req.longParam("id")) == null { throw Server::failure(404, "no such todo") }
}

server.spa("web")
server.await()
```

**`web/index.html`**

```html
<!doctype html>
<ul id="list"></ul>
<script type="module">
  import { api } from "/api/client.js";
  await api.post("/todos", { body: { title: "milk" } });
  const todos = await api.get("/todos");
  document.querySelector("#list").append(...todos.map((todo) => {
    const item = document.createElement("li");
    item.textContent = todo.title;
    return item;
  }));
</script>
```

서버가 `/api/client.js`를 직접 만들므로 Node.js도 빌드 단계도 필요 없습니다. 실시간 갱신과 페이지 안의 라우팅까지 갖춘 더 큰 예제는 [`dogfood/todo-spa`](https://github.com/onion-lang/onion/tree/main/dogfood/todo-spa)입니다.

<!-- en: 8a8269d096 -->
## 라우트

라우트는 메서드와 경로로 시작하고, 이어서 무엇을 읽고 무엇으로 답하는지 적습니다.

| 단계 | 의미 |
|---|---|
| `.takes(shape)` | 본문이 이 레코드이며, 핸들러는 두 번째 매개변수로 받습니다 |
| `.returns(shape) { ... }` | 이 레코드를 담은 200. `null`이면 404 |
| `.runs { ... }` | 본문 없는 204 |

- shape은 레코드에 `shape doc = json`이라고 쓴 JSON shape입니다. `Todo::doc().list()`는 그 배열입니다.
- `case`가 있는 열거형에도 쓸 수 있습니다. 클라이언트는 `type`으로 구별되는 유니언을 받습니다([shape](shapes.md#one-of-several)).
- `req.longParam("id")`는 경로에서 id를 읽습니다. 숫자가 아닌 텍스트는 404입니다.
- `req.setCookie(Server::cookie("sid", token))`은 응답에 쿠키를 설정합니다.
- `server.get(...)`처럼 서버에 직접 추가한 라우트도 API와 함께 쓸 수 있습니다.

<!-- en: b23a1225ed -->
## 쿼리 매개변수

본문을 읽을 때처럼 레코드로 읽습니다.

```onion
record Search(text: String, page: Int?, tags: List[String]) { shape doc = json }

api.get("/todos").query(Search::doc()).returns(Todo::doc().list()) { req, search ->
  store.find(search.text(), search.page() ?: 1, search.tags())
}
```

```javascript
await api.get("/todos", { query: { text: "milk", tags: ["home", "today"] } });
```

- 필드는 스칼라 또는 스칼라의 리스트입니다. 리스트는 같은 이름이 여러 번 나오는 것입니다: `?tags=a&tags=b`.
- `T?`와 기본값이 있는 필드는 생략할 수 있습니다. 생략한 리스트는 빈 리스트입니다.
- 맞지 않는 것은 422이며, 잘못된 매개변수를 하나하나 알려 줍니다.
- 다른 라우트에서는 `req.params(Search::doc())`가 같은 레코드를 읽습니다.

<!-- en: ca03361299 -->
## 오류

| 상태 | 언제 |
|---|---|
| 400 | 본문이 JSON이 아니거나 객체가 아닐 때 |
| 403 | 다른 출처의 페이지가 변경을 요청했을 때 |
| 404 | 그런 라우트가 없거나 핸들러가 `null`을 반환했을 때 |
| 415 | 본문을 `application/json`으로 보내지 않았을 때 |
| 422 | 필드가 잘못되었을 때. 잘못된 필드를 모두 알려 줍니다 |
| 임의 | 핸들러가 `Server::failure(status, message)`를 던졌을 때 |

응답은 problem JSON(RFC 9457)입니다. 클라이언트는 이를 `status`, `message`, `errors`가 있는 `ApiError`로 바꿉니다.

자신만의 규칙은 레코드에 넣습니다. 거기서 던진 `IllegalArgumentException`은 그 메시지를 담은 422가 됩니다.

```onion
record Draft(title: String) {
  shape doc = json
public:
  def this {
    if title.isBlank() { throw new IllegalArgumentException("a todo needs a title") }
  }
}
```

<!-- en: f32d196144 -->
## 로그인

```onion
record Login(name: String, password: String) { shape doc = json }
record User(name: String) { shape doc = json }

val logins = new Sessions[String]()          // a session holds the user's name

api.post("/login").takes(Login::doc()).returns(User::doc()) { req, login ->
  if !Hash::checkPassword(login.password(), store.passwordOf(login.name())) {
    throw Server::failure(401, "wrong name or password")
  }
  logins.start(req, login.name())
  new User(login.name())
}
api.get("/me").returns(User::doc()) { req -> new User(logins.require(req)) }
api.post("/logout").runs { req -> logins.end(req) }
```

- `require(req)`는 세션에 든 값을 돌려주거나 401로 답합니다. `find(req)`는 대신 `null`을 돌려줍니다.
- `Hash::password(text)`는 새 비밀번호를 위해 저장할 텍스트를 만듭니다. 일부러 느리게 만들었습니다.
- 없는 이름이라면 `checkPassword`에 `null`을 넘기세요. 비밀번호가 틀렸을 때와 같은 시간이 걸리므로 어떤 이름이 존재하는지 아무도 알 수 없습니다.
- 쿠키에는 무작위 토큰이 들어 있고 페이지 스크립트에서는 보이지 않습니다. HTTPS를 쓰면 `Secure`로 표시됩니다.
- 세션은 마지막으로 사용한 때부터 2주 동안 유지됩니다. `lifetimeSeconds(n)`으로 바꿀 수 있습니다.

<!-- en: f364c74538 -->
### 시도 횟수 제한하기

`take`는 시도를 한 번 셉니다. 한도를 넘으면 얼마나 기다려야 하는지 알려 주는 429가 됩니다.

```onion
val tries = new RateLimit(10, 900L)          // 10 times in 15 minutes

api.post("/login").takes(Login::doc()).returns(User::doc()) { req, login ->
  val who = req.clientAddress() + " " + login.name()
  tries.take(who)
  if !Hash::checkPassword(login.password(), store.passwordOf(login.name())) {
    throw Server::failure(401, "wrong name or password")
  }
  tries.clear(who)
  logins.start(req, login.name())
  new User(login.name())
}
```

- 키에 주소가 들어가므로, 모르는 사람이 비밀번호를 추측해 사용자를 잠가 버릴 수 없습니다.
- 프록시 뒤에서는 `server.behindProxy(true)`를 호출하세요. 그렇지 않으면 모든 클라이언트가 프록시의 주소를 갖게 됩니다.
- 횟수는 메모리에 저장되며 서버마다 따로 셉니다.

<!-- en: 5ddebedd71 -->
### 재시작해도 세션 유지하기

세션은 메모리에 있으므로 재시작하면 모두 로그아웃됩니다. 데이터베이스를 쓰면 유지됩니다.

```onion
val logins = new Sessions[String](Sessions::database(Db::pool("jdbc:h2:./app")))
```

- `onion_session` 테이블이 없으면 만듭니다. 만료된 세션은 삭제합니다.
- `Db`를 쓸 때와 마찬가지로 데이터베이스 드라이버는 의존성으로 추가합니다.
- `Sessions::database(db, User::doc())`는 텍스트 대신 레코드를 저장합니다.

<!-- en: 78fe28a5fb -->
## TypeScript, React, Vue, Vite

`api.typescript()`는 클라이언트를 타입이 있는 모듈로 돌려줍니다. 앱의 소스에 써 넣으세요.

```onion
Files::writeText("web/src/api.ts", api.typescript())
```

```javascript
import { api } from "./api";

const todos = await api.get("/todos");                       // Todo[]
await api.post("/todos", { body: { title: "milk" } });       // checked against Draft
await api.delete("/todos/:id", { params: { id: 3 } });
await api.get("/todo");                                      // does not compile
```

Onion 레코드의 필드 이름을 바꾸고 파일을 다시 쓰면, TypeScript 컴파일러가 페이지에서 고쳐야 할 곳을 모두 알려 줍니다.

- **개발할 때**는 Vite가 페이지를 제공하고 API 호출을 넘기게 하세요. `vite.config.ts`에 `server: { proxy: { "/api": { target: "http://localhost:8080", ws: true } } }`라고 씁니다.
- `npm create vite@latest web -- --template react-ts`를 실행한 뒤 Vite에 필요한 변경은 이 프록시 줄뿐입니다. 쿠키와 푸시된 변경도 이를 통과합니다.
- **운영 환경에서**는 빌드 결과를 제공하세요: `server.spa("web/dist")`.
- `Long`은 페이지에서 `number`이며, 2^53까지 정확합니다.

<!-- en: 55837c9d2d -->
## 페이지 제공하기

`server.spa(directory)`는 앱의 파일을 제공하고, 페이지가 스스로 라우팅하는 주소에는 `index.html`을 보냅니다. `/todos/7`을 새로 고쳐도 동작합니다.

- 페이지를 불러올 때에만 `index.html`을 받습니다. 없는 스크립트와 알 수 없는 API 경로는 그대로 404입니다.
- `index.html`은 `Cache-Control: no-cache`와 함께 보내므로 새 릴리스가 바로 보입니다.
- 스크립트와 스타일은 압축해 보내며, 이미 가지고 있는 브라우저에는 304로 답합니다.

<!-- en: 15c32cc640 -->
## 변경을 페이지로 푸시하기

```onion
val changes = api.events("/changes", Todo::doc())
changes.send(todo)               // to every page listening
```

누가 받을 수 있는지는 검사 함수로 정합니다: `api.events("/changes", Todo::doc()) { req -> logins.require(req) }`. 쿼리가 있으면 검사 함수도 그것을 받습니다: `api.events("/changes", Todo::doc(), Search::doc()) { req, search -> ... }`.

```javascript
const stop = api.subscribe("/changes", (todo) => show(todo), {
  onOpen: async () => showAll(await api.get("/todos")),
});
```

- WebSocket을 사용하므로 앱을 탭 여러 개에 얼마든지 열어 둘 수 있습니다. 끊기면 클라이언트가 다시 연결합니다.
- 프록시가 WebSocket을 통과시키지 않으면 클라이언트는 대신 서버 전송 이벤트(SSE)를 사용합니다. 이때 일반 HTTP에서는 브라우저가 서버 하나에 모든 탭을 합쳐 최대 여섯 개의 연결만 엽니다. 프록시가 WebSocket을 통과시키게 하거나 HTTP/2를 쓰게 하세요.
- 끊긴 동안 보낸 것은 다시 보내지 않습니다. `onOpen`에서 현재 상태를 불러오세요.
- 너무 느려 따라오지 못하는 페이지는 연결을 끊으므로, 다른 페이지를 붙잡아 두는 일이 없습니다.
- 연결이 끊기면 사용자에게 알릴 수 있도록 `onLost`가 호출됩니다.

<!-- en: c062207329 -->
### 방, 그리고 누가 있는지

피드 하나로 방 여러 개를 다룰 수 있습니다. 경로에 방을 적고 누가 값을 받을지 정하세요.

```onion
val changes = api.events("/rooms/:id/changes", Change::doc())
changes.onOpen { page -> page.send(stateOf(page.param("id"))) }      // to this page only
changes.onClose { page -> println("left " + page.param("id")) }
changes.send(change) { page -> page.param("id") == room }
```

- `onOpen`은 끊겼다가 다시 연결될 때마다 실행되므로, 거기서 상태를 받는 페이지에는 다른 요청이 필요 없습니다.
- 변경을 하나도 놓치지 않으려면 `onOpen`에서, 그리고 변경을 만들고 보내는 곳에서 같은 락을 잡으세요.
- `page.request()`는 페이지가 수신을 시작한 요청이며, 쿠키나 쿼리를 읽을 때 사용합니다.
- 닫힌 페이지는 바로 알 수 있습니다. 네트워크가 끊긴 페이지는 30초 안에 알 수 있습니다.

여러 사람이 동시에 편집하는 스프레드시트 [`dogfood/sheet`](https://github.com/onion-lang/onion/tree/main/dogfood/sheet)가 이 위에 만들어졌습니다.

<!-- en: e719608b03 -->
### 페이지에서 보내는 메시지

페이지는 `api.post`로 보내며, 내용은 검사를 거쳐 응답을 받습니다. 게임이나 기존 클라이언트의 것처럼 자신만의 프로토콜이 필요하면 WebSocket을 그대로 쓸 수 있습니다.

```onion
server.webSocket("/rooms/:id") { socket ->
  val room = rooms.find(socket.param("id"))
  room.add(socket)
  socket.onText { text -> room.tell(text) }
  socket.onClose { room.remove(socket) }
}
```

자세한 내용은 [표준 라이브러리](../reference/stdlib.md#server)의 `Server`에 있습니다.

<!-- en: aa0502096b -->
## 필터

필터는 모든 요청을 감싸고 실행되며, 로그나 접근 규칙에 씁니다.

```onion
server.use { req, next ->
  if req.path().startsWith("/api/admin") && !isAdmin(req) {
    throw Server::failure(403, "admins only")
  }
  next.handle(req)
}
```

가장 먼저 추가한 필터가 가장 바깥쪽입니다.

<!-- en: c1a67834a5 -->
## 교차 출처 요청

- **CSRF:** API는 다른 사이트의 페이지가 보내는 `POST`, `PUT`, `PATCH`, `DELETE`를 거부합니다. 요청이 어디서 왔는지는 브라우저가 알려 주므로 토큰이 필요 없습니다.
- **CORS:** `api.allowOrigin("https://app.example.com")`은 다른 곳에서 제공되는 앱을 허용합니다. 페이지에서는 `createClient({ baseUrl: "https://api.example.com" })`을 사용하세요.
- 이 규칙은 API 접두사 아래의 경로에 적용됩니다. 다른 곳의 라우트에는 적용되지 않습니다.
