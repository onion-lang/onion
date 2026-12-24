<!-- en: 82bb94413a -->
# Web 应用

Onion 只用标准库，就能提供单页应用（SPA）以及它背后的 JSON API。页面由浏览器渲染，服务器只处理记录。

没有 HTML 模板语言。**记录就是契约：**它校验输入，决定输出的形状，并成为用来检查页面的 TypeScript 类型。

<!-- en: f333b4c26d -->
## 创建一个应用

```bash
onion new --web shop
cd shop
onion run                  # http://localhost:8080/
onion test
```

这会在 `src/app.on` 中创建 API，在 `web/` 中创建页面，并创建一个测试。`onion init --web` 在当前目录中做同样的事。

<!-- en: 18d775c8e1 -->
## 一个完整的应用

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

服务器自己生成 `/api/client.js`，所以不需要 Node.js，也没有构建步骤。更大的示例是 [`dogfood/todo-spa`](https://github.com/onion-lang/onion/tree/main/dogfood/todo-spa)，其中有实时更新和页面内的路由。

<!-- en: 8a8269d096 -->
## 路由

路由以方法和路径开头，然后说明它读取什么、回答什么：

| 步骤 | 含义 |
|---|---|
| `.takes(shape)` | 请求体是这个记录，处理函数以第二个参数得到它 |
| `.returns(shape) { ... }` | 200，内容为这个记录；`null` 则是 404 |
| `.runs { ... }` | 204，没有响应体 |

- shape 都是 JSON shape，即记录中的 `shape doc = json`。`Todo::doc().list()` 是它们的数组。
- 带有 `case` 的枚举也可以有 shape。客户端得到一个以 `type` 区分的联合类型（[Shape](shapes.md#one-of-several)）。
- `req.longParam("id")` 从路径中读取 id。不是数字的文本得到 404。
- `req.setCookie(Server::cookie("sid", token))` 在响应中设置 cookie。
- 直接添加到服务器的路由，例如 `server.get(...)`，可以与 API 并存。

<!-- en: b23a1225ed -->
## 查询参数

用记录读取它们，就像读取请求体一样：

```onion
record Search(text: String, page: Int?, tags: List[String]) { shape doc = json }

api.get("/todos").query(Search::doc()).returns(Todo::doc().list()) { req, search ->
  store.find(search.text(), search.page() ?: 1, search.tags())
}
```

```javascript
await api.get("/todos", { query: { text: "milk", tags: ["home", "today"] } });
```

- 字段是标量或标量的列表。列表就是出现多次的同一个名称：`?tags=a&tags=b`。
- `T?` 和有默认值的字段可以省略。省略的列表为空。
- 不符合的内容得到 422，并指明每个错误的参数。
- 在其他任何路由中，`req.params(Search::doc())` 读取同样的记录。

<!-- en: ca03361299 -->
## 错误

| 状态 | 何时出现 |
|---|---|
| 400 | 请求体不是 JSON，或不是对象 |
| 403 | 其他来源的页面请求进行更改 |
| 404 | 没有这个路由，或处理函数返回了 `null` |
| 415 | 请求体没有以 `application/json` 发送 |
| 422 | 某个字段有误；会指明每个有误的字段 |
| 任意 | 处理函数抛出了 `Server::failure(status, message)` |

响应是 problem JSON（RFC 9457）。客户端把它转换成带有 `status`、`message` 和 `errors` 的 `ApiError`。

你自己的规则写在记录里。它抛出的 `IllegalArgumentException` 会成为带有其消息的 422：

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
## 登录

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

- `require(req)` 给出会话中保存的值，否则回答 401。`find(req)` 则返回 `null`。
- `Hash::password(text)` 生成新密码要保存的文本。它是故意做得慢的。
- 对于不存在的用户名，请把 `null` 传给 `checkPassword`。它耗费的时间与密码错误时相同，所以没有人能看出哪些用户名存在。
- cookie 中是一个随机令牌，页面脚本无法读取。使用 HTTPS 时会标记为 `Secure`。
- 会话从最后一次使用起保留两周。用 `lifetimeSeconds(n)` 更改。

<!-- en: f364c74538 -->
### 限制尝试次数

`take` 记录一次尝试。超出次数时得到 429，并说明需要等待多久：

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

- 地址是键的一部分，所以陌生人无法靠猜测把某个用户锁在外面。
- 在代理后面时，请调用 `server.behindProxy(true)`。否则所有客户端的地址都是代理的地址。
- 计数保存在内存中，每个服务器各自计数。

<!-- en: 5ddebedd71 -->
### 重启后保留会话

会话保存在内存中，所以重启会让所有人退出登录。数据库可以保留它们：

```onion
val logins = new Sessions[String](Sessions::database(Db::pool("jdbc:h2:./app")))
```

- 如果没有 `onion_session` 表，就会创建它。过期的会话会被删除。
- 数据库的驱动程序是一个依赖，与使用 `Db` 的其他情况一样。
- `Sessions::database(db, User::doc())` 保存的是记录，而不是文本。

<!-- en: 78fe28a5fb -->
## TypeScript、React、Vue、Vite

`api.typescript()` 以带类型的模块形式返回客户端。请把它写入应用的源代码：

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

在 Onion 的记录中重命名一个字段，重新写出文件，TypeScript 编译器就会列出页面中所有需要修改的地方。

- **在开发时**，由 Vite 提供页面，并把 API 调用转发过去：在 `vite.config.ts` 中写 `server: { proxy: { "/api": { target: "http://localhost:8080", ws: true } } }`。
- 执行 `npm create vite@latest web -- --template react-ts` 之后，Vite 只需要加上这行代理设置。cookie 和推送的更改都能通过它。
- **在生产环境中**，提供它构建出的内容：`server.spa("web/dist")`。
- `Long` 在页面中是 `number`，精确范围到 2^53 为止。

<!-- en: 55837c9d2d -->
## 提供页面

`server.spa(directory)` 提供应用的文件；对于由页面自己处理路由的地址，则返回 `index.html`。重新加载 `/todos/7` 也没有问题。

- 只有加载页面时才会得到 `index.html`。不存在的脚本和未知的 API 路径仍然是 404。
- `index.html` 带有 `Cache-Control: no-cache`，所以新版本会立刻被看到。
- 脚本和样式会压缩后发送，已经拥有它们的浏览器得到 304。

<!-- en: 15c32cc640 -->
## 把更改推送到页面

```onion
val changes = api.events("/changes", Todo::doc())
changes.send(todo)               // to every page listening
```

用一个检查决定谁可以接收：`api.events("/changes", Todo::doc()) { req -> logins.require(req) }`。如果有查询，检查函数也会得到它：`api.events("/changes", Todo::doc(), Search::doc()) { req, search -> ... }`。

```javascript
const stop = api.subscribe("/changes", (todo) => show(todo), {
  onOpen: async () => showAll(await api.get("/todos")),
});
```

- 它使用 WebSocket，所以应用可以在任意多个标签页中打开。连接中断后客户端会重新连接。
- 如果代理不允许 WebSocket 通过，客户端会改用服务器发送事件（SSE）。这时，在普通 HTTP 下，浏览器对一个服务器最多打开六个连接，所有标签页合计。请让代理放行 WebSocket，或让它使用 HTTP/2。
- 中断期间发送的内容不会重新发送。请在 `onOpen` 中加载当前状态。
- 跟不上速度的页面会被断开，绝不会拖慢其他页面。
- 连接中断时会调用 `onLost`，以便告知用户。

<!-- en: c062207329 -->
### 房间，以及谁在其中

一个推送通道可以服务多个房间。在路径中写明房间，并指定谁能得到某个值：

```onion
val changes = api.events("/rooms/:id/changes", Change::doc())
changes.onOpen { page -> page.send(stateOf(page.param("id"))) }      // to this page only
changes.onClose { page -> println("left " + page.param("id")) }
changes.send(change) { page -> page.param("id") == room }
```

- 每次中断恢复后也会运行 `onOpen`，所以在那里接收状态的页面不需要其他请求。
- 为了不丢失任何更改，请在 `onOpen` 中，以及进行并发送更改的地方，持有同一把锁。
- `page.request()` 是页面用来监听的请求，可以从中取得 cookie 或查询。
- 页面关闭会立即被发现。网络中断的页面会在半分钟之内被发现。

[`dogfood/sheet`](https://github.com/onion-lang/onion/tree/main/dogfood/sheet) 是一个可供多人同时编辑的电子表格，就是在此基础上构建的。

<!-- en: e719608b03 -->
### 来自页面的消息

页面用 `api.post` 发送，内容会经过检查并得到回答。如果要用自己的协议，例如游戏的协议或现有客户端的协议，可以直接使用 WebSocket：

```onion
server.webSocket("/rooms/:id") { socket ->
  val room = rooms.find(socket.param("id"))
  room.add(socket)
  socket.onText { text -> room.tell(text) }
  socket.onClose { room.remove(socket) }
}
```

详细内容见[标准库](../reference/stdlib.md#server)中的 `Server`。

<!-- en: aa0502096b -->
## 过滤器

过滤器包在每个请求的外面运行，用于日志或访问规则：

```onion
server.use { req, next ->
  if req.path().startsWith("/api/admin") && !isAdmin(req) {
    throw Server::failure(403, "admins only")
  }
  next.handle(req)
}
```

最先添加的过滤器在最外层。

<!-- en: c1a67834a5 -->
## 跨源请求

- **CSRF：**API 会拒绝其他网站的页面发出的 `POST`、`PUT`、`PATCH` 或 `DELETE`。浏览器会说明请求来自哪里，所以不需要令牌。
- **CORS：**`api.allowOrigin("https://app.example.com")` 允许在别处提供的应用访问。在页面中使用 `createClient({ baseUrl: "https://api.example.com" })`。
- 这些规则适用于 API 前缀下的路径，不适用于其他地方的路由。
