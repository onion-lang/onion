<!-- en: 82bb94413a -->
# 網頁應用程式

Onion 只用標準函式庫，就能提供單頁應用程式（SPA）及其背後的 JSON API。瀏覽器負責呈現頁面，伺服器則處理記錄。

沒有 HTML 範本語言。**記錄就是契約：**它驗證傳入的內容、決定傳出的形狀，並成為檢查頁面所用的 TypeScript 型別。

<!-- en: f333b4c26d -->
## 建立一個

```bash
onion new --web shop
cd shop
onion run                  # http://localhost:8080/
onion test
```

這會在 `src/app.on` 建立 API、在 `web/` 建立頁面，並建立一個測試。`onion init --web` 會在目前目錄做同樣的事。

<!-- en: 18d775c8e1 -->
## 完整的應用程式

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

伺服器會自行產生 `/api/client.js`，因此不需要 Node.js，也不需要建置步驟。[`dogfood/todo-spa`](https://github.com/onion-lang/onion/tree/main/dogfood/todo-spa) 是較大的範例，具有即時更新與頁面內路由。

<!-- en: 8a8269d096 -->
## 路由

路由以方法與路徑開頭，接著說明它讀取什麼、回應什麼：

| 步驟 | 意義 |
|---|---|
| `.takes(shape)` | 主體是這個記錄；處理程序以第二個參數接收它 |
| `.returns(shape) { ... }` | 以 200 回傳這個記錄；`null` 則是 404 |
| `.runs { ... }` | 204，沒有主體 |

- shape 是 JSON shape：記錄中的 `shape doc = json`。`Todo::doc().list()` 是它們的陣列。
- 帶有 `case` 的 enum 也可以有 shape。用戶端會得到以 `type` 區分的聯集（[shape](shapes.md#one-of-several)）。
- `req.longParam("id")` 從路徑讀取 id。不是數字的文字會得到 404。
- `req.setCookie(Server::cookie("sid", token))` 在回應中設定 cookie。
- 直接加到伺服器的路由，例如 `server.get(...)`，可以與 API 並存。

<!-- en: b23a1225ed -->
## 查詢參數

由記錄讀取，就像讀取主體一樣：

```onion
record Search(text: String, page: Int?, tags: List[String]) { shape doc = json }

api.get("/todos").query(Search::doc()).returns(Todo::doc().list()) { req, search ->
  store.find(search.text(), search.page() ?: 1, search.tags())
}
```

```javascript
await api.get("/todos", { query: { text: "milk", tags: ["home", "today"] } });
```

- 欄位是純量或純量的清單。清單是重複出現多次的名稱：`?tags=a&tags=b`。
- `T?` 與有預設值的欄位可以省略。省略的清單是空的。
- 不符合的內容會得到 422，並指出每個錯誤的參數。
- 在其他任何路由中，`req.params(Search::doc())` 會讀取相同的記錄。

<!-- en: ca03361299 -->
## 錯誤

| 狀態 | 時機 |
|---|---|
| 400 | 主體不是 JSON，或不是物件 |
| 403 | 其他來源的頁面要求變更 |
| 404 | 沒有這個路由，或處理程序回傳 `null` |
| 415 | 主體未以 `application/json` 傳送 |
| 422 | 欄位有誤；會指出每個錯誤的欄位 |
| 任意 | 處理程序擲出 `Server::failure(status, message)` |

回應是 problem JSON（RFC 9457）。用戶端會將它轉為帶有 `status`、`message` 與 `errors` 的 `ApiError`。

您自己的規則寫在記錄中。由它擲出的 `IllegalArgumentException` 會成為帶有其訊息的 422：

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
## 登入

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

- `require(req)` 會給出工作階段所存放的內容，否則回應 401。`find(req)` 則改為給出 `null`。
- `Hash::password(text)` 產生要為新密碼保存的文字。它是刻意設計得緩慢的。
- 名稱不存在時，請將 `null` 傳給 `checkPassword`。它所花的時間與密碼錯誤時相同，因此沒有人能得知哪些名稱存在。
- cookie 存放隨機權杖，頁面腳本無法看到。在 HTTPS 之後，它會標記為 `Secure`。
- 工作階段從最後一次使用起持續兩週。`lifetimeSeconds(n)` 可以更改。

<!-- en: f364c74538 -->
### 限制嘗試次數

`take` 計算一次嘗試。超過次數就是 429，並說明需要等待多久：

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

- 位址是鍵的一部分，因此陌生人無法靠猜測把使用者鎖在外面。
- 在代理之後，請呼叫 `server.behindProxy(true)`。否則每個用戶端的位址都會是代理的位址。
- 次數保存在記憶體中，由每台伺服器各自計算。

<!-- en: 5ddebedd71 -->
### 重新啟動後保留工作階段

工作階段保存在記憶體中，因此重新啟動會讓所有人登出。資料庫則可以保留它們：

```onion
val logins = new Sessions[String](Sessions::database(Db::pool("jdbc:h2:./app")))
```

- `onion_session` 資料表不存在時會自動建立。過期的工作階段會刪除。
- 資料庫的驅動程式是相依項目，和任何使用 `Db` 的情況相同。
- `Sessions::database(db, User::doc())` 保存記錄而不是文字。

<!-- en: 78fe28a5fb -->
## TypeScript、React、Vue、Vite

`api.typescript()` 以具型別的模組形式回傳用戶端。請將它寫入應用程式的原始碼中：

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

在 Onion 記錄中重新命名欄位，再次寫出檔案，TypeScript 編譯器就會列出頁面中所有需要更改的地方。

- **開發時**，讓 Vite 提供頁面並轉送 API 呼叫：在 `vite.config.ts` 中寫 `server: { proxy: { "/api": { target: "http://localhost:8080", ws: true } } }`。
- 執行 `npm create vite@latest web -- --template react-ts` 之後，那一行 proxy 就是 Vite 唯一需要的更改。cookie 與推送的變更都會通過它。
- **在正式環境中**，提供它建置的內容：`server.spa("web/dist")`。
- `Long` 在頁面中是 `number`，在 2^53 以內是精確的。

<!-- en: 55837c9d2d -->
## 提供頁面

`server.spa(directory)` 提供應用程式的檔案，並為頁面自行處理路由的任何位址提供 `index.html`。重新載入 `/todos/7` 也能運作。

- 只有載入頁面時才會得到 `index.html`。不存在的腳本與未知的 API 路徑仍是 404。
- `index.html` 會帶著 `Cache-Control: no-cache` 傳送，因此新版本會立即生效。
- 腳本與樣式會壓縮後傳送，已經擁有它們的瀏覽器會得到 304。

<!-- en: 15c32cc640 -->
## 將變更推送到頁面

```onion
val changes = api.events("/changes", Todo::doc())
changes.send(todo)               // to every page listening
```

檢查會決定誰可以接聽：`api.events("/changes", Todo::doc()) { req -> logins.require(req) }`。若有查詢，檢查也會收到它：`api.events("/changes", Todo::doc(), Search::doc()) { req, search -> ... }`。

```javascript
const stop = api.subscribe("/changes", (todo) => show(todo), {
  onOpen: async () => showAll(await api.get("/todos")),
});
```

- 它使用 WebSocket，因此應用程式可以在任意數量的分頁中開啟。中斷後用戶端會重新連線。
- 若代理不允許 WebSocket 通過，用戶端會改用 server-sent events。此時瀏覽器透過一般 HTTP 對同一台伺服器最多開啟六個連線，所有分頁合計。請讓 WebSocket 通過代理，或讓代理使用 HTTP/2。
- 中斷期間傳送的內容不會重新傳送。請在 `onOpen` 中載入目前的狀態。
- 速度太慢而跟不上的頁面會被中斷連線，絕不會拖住其他頁面。
- 連線中斷時會呼叫 `onLost`，以便告知使用者。

<!-- en: c062207329 -->
### 房間，以及誰在裡面

一個 feed 可以服務許多房間。在路徑中指明房間，並說明誰會得到某個值：

```onion
val changes = api.events("/rooms/:id/changes", Change::doc())
changes.onOpen { page -> page.send(stateOf(page.param("id"))) }      // to this page only
changes.onClose { page -> println("left " + page.param("id")) }
changes.send(change) { page -> page.param("id") == room }
```

- `onOpen` 在每次中斷之後也會執行，因此在那裡接收狀態的頁面不需要其他請求。
- 若不想遺漏任何變更，請在 `onOpen` 以及進行並傳送變更的地方持有同一個鎖。
- `page.request()` 是頁面用來接聽的請求，可取得其 cookie 或查詢。
- 頁面關閉時會立即察覺。網路中斷的頁面則會在半分鐘內察覺。

許多人可以同時編輯的試算表 [`dogfood/sheet`](https://github.com/onion-lang/onion/tree/main/dogfood/sheet) 就建立在這之上。

<!-- en: e719608b03 -->
### 來自頁面的訊息

頁面以 `api.post` 傳送，它會受到檢查並得到回應。若是您自己的協定，例如遊戲或既有用戶端的協定，則可使用單純的 WebSocket：

```onion
server.webSocket("/rooms/:id") { socket ->
  val room = rooms.find(socket.param("id"))
  room.add(socket)
  socket.onText { text -> room.tell(text) }
  socket.onClose { room.remove(socket) }
}
```

[標準函式庫](../reference/stdlib.md#server)中的 `Server` 有詳細說明。

<!-- en: aa0502096b -->
## 過濾器

過濾器在每個請求的前後執行，用於日誌或存取規則：

```onion
server.use { req, next ->
  if req.path().startsWith("/api/admin") && !isAdmin(req) {
    throw Server::failure(403, "admins only")
  }
  next.handle(req)
}
```

最先加入的過濾器位於最外層。

<!-- en: c1a67834a5 -->
## 跨來源請求

- **CSRF：**API 會拒絕由其他網站的頁面發出的 `POST`、`PUT`、`PATCH` 或 `DELETE`。瀏覽器會說明請求來自何處，因此不需要權杖。
- **CORS：**`api.allowOrigin("https://app.example.com")` 允許從其他地方提供的應用程式。在頁面中請使用 `createClient({ baseUrl: "https://api.example.com" })`。
- 這些規則涵蓋 API 前綴之下的路徑，不涵蓋其他地方的路由。
