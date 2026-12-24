<!-- en: 82bb94413a -->
# Ứng dụng web

Onion phục vụ một ứng dụng một trang (SPA) và API JSON phía sau nó chỉ bằng thư viện chuẩn. Trình duyệt vẽ trang. Máy chủ làm việc với record.

Không có ngôn ngữ khuôn mẫu HTML. **Record chính là hợp đồng:** nó kiểm tra dữ liệu vào, định hình dữ liệu ra và trở thành kiểu TypeScript dùng để kiểm tra trang.

<!-- en: f333b4c26d -->
## Tạo một ứng dụng

```bash
onion new --web shop
cd shop
onion run                  # http://localhost:8080/
onion test
```

Lệnh này tạo API trong `src/app.on`, trang trong `web/` và một bài kiểm thử. `onion init --web` làm điều tương tự trong thư mục hiện tại.

<!-- en: 18d775c8e1 -->
## Một ứng dụng hoàn chỉnh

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

Máy chủ tự sinh ra `/api/client.js`, nên không cần Node.js hay bước dựng nào. Ví dụ lớn hơn, có cập nhật trực tiếp và định tuyến trong trang, là [`dogfood/todo-spa`](https://github.com/onion-lang/onion/tree/main/dogfood/todo-spa).

<!-- en: 8a8269d096 -->
## Route

Một route bắt đầu bằng phương thức và đường dẫn, rồi cho biết nó đọc gì và trả lời gì:

| Bước | Ý nghĩa |
|---|---|
| `.takes(shape)` | phần thân là record này; handler nhận nó làm tham số thứ hai |
| `.returns(shape) { ... }` | 200 cùng record này; `null` là 404 |
| `.runs { ... }` | 204 không có phần thân |

- Các shape là shape JSON: `shape doc = json` trong một record. `Todo::doc().list()` là một mảng của chúng.
- Enum có các `case` cũng có thể có shape. Client nhận một kiểu hợp, phân biệt bằng `type` ([shape](shapes.md#one-of-several)).
- `req.longParam("id")` đọc id từ đường dẫn. Văn bản không phải là số sẽ là 404.
- `req.setCookie(Server::cookie("sid", token))` đặt cookie trong câu trả lời.
- Các route thêm thẳng vào máy chủ, chẳng hạn `server.get(...)`, hoạt động song song với API.

<!-- en: b23a1225ed -->
## Tham số truy vấn

Một record đọc chúng, giống như đọc phần thân:

```onion
record Search(text: String, page: Int?, tags: List[String]) { shape doc = json }

api.get("/todos").query(Search::doc()).returns(Todo::doc().list()) { req, search ->
  store.find(search.text(), search.page() ?: 1, search.tags())
}
```

```javascript
await api.get("/todos", { query: { text: "milk", tags: ["home", "today"] } });
```

- Các trường là giá trị vô hướng hoặc danh sách giá trị vô hướng. Danh sách là một tên xuất hiện nhiều lần: `?tags=a&tags=b`.
- `T?` và trường có giá trị mặc định có thể bỏ qua. Danh sách bị bỏ qua là danh sách rỗng.
- Thứ không khớp là 422, có nêu tên từng tham số sai.
- Trong mọi route khác, `req.params(Search::doc())` đọc cùng record đó.

<!-- en: ca03361299 -->
## Lỗi

| Trạng thái | Khi nào |
|---|---|
| 400 | phần thân không phải JSON, hoặc không phải đối tượng |
| 403 | trang từ nguồn khác yêu cầu một thay đổi |
| 404 | không có route như vậy, hoặc handler trả về `null` |
| 415 | phần thân không được gửi dưới dạng `application/json` |
| 422 | một trường sai; mọi trường sai đều được nêu tên |
| bất kỳ | handler ném `Server::failure(status, message)` |

Câu trả lời là problem JSON (RFC 9457). Client chuyển nó thành `ApiError` với `status`, `message` và `errors`.

Quy tắc của riêng bạn nằm trong record. `IllegalArgumentException` từ đó là 422 kèm thông báo của nó:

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
## Đăng nhập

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

- `require(req)` cho thứ mà phiên đang giữ, hoặc trả lời 401. `find(req)` thì cho `null`.
- `Hash::password(text)` tạo văn bản cần lưu cho mật khẩu mới. Nó chậm một cách có chủ ý.
- Với tên không tồn tại, hãy truyền `null` cho `checkPassword`. Nó mất thời gian như khi mật khẩu sai, nên không ai biết được những tên nào tồn tại.
- Cookie giữ một token ngẫu nhiên, script của trang không thấy được. Phía sau HTTPS, nó được đánh dấu `Secure`.
- Phiên kéo dài hai tuần kể từ lần dùng cuối. `lifetimeSeconds(n)` thay đổi thời gian đó.

<!-- en: f364c74538 -->
### Giới hạn số lần thử

`take` đếm một lần thử. Vượt quá là 429, cho biết cần chờ bao lâu:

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

- Địa chỉ là một phần của khóa, nên người lạ không thể khóa người dùng ở ngoài bằng cách đoán.
- Phía sau proxy, hãy gọi `server.behindProxy(true)`. Nếu không, mọi client đều mang địa chỉ của proxy.
- Số đếm được giữ trong bộ nhớ, riêng ở từng máy chủ.

<!-- en: 5ddebedd71 -->
### Giữ phiên qua lần khởi động lại

Phiên được giữ trong bộ nhớ, nên khởi động lại sẽ đăng xuất mọi người. Cơ sở dữ liệu thì giữ được chúng:

```onion
val logins = new Sessions[String](Sessions::database(Db::pool("jdbc:h2:./app")))
```

- Bảng `onion_session` được tạo nếu chưa có. Các phiên hết hạn sẽ bị xóa.
- Driver của cơ sở dữ liệu là một phụ thuộc, như với mọi cách dùng `Db`.
- `Sessions::database(db, User::doc())` giữ record thay vì văn bản.

<!-- en: 78fe28a5fb -->
## TypeScript, React, Vue, Vite

`api.typescript()` trả về client dưới dạng module có kiểu. Hãy ghi nó vào mã nguồn của ứng dụng:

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

Đổi tên một trường trong record Onion, ghi lại tệp, và trình biên dịch TypeScript sẽ liệt kê mọi chỗ cần sửa trong trang.

- **Khi phát triển**, hãy để Vite phục vụ trang và chuyển tiếp các lời gọi API: `server: { proxy: { "/api": { target: "http://localhost:8080", ws: true } } }` trong `vite.config.ts`.
- Sau `npm create vite@latest web -- --template react-ts`, dòng proxy đó là thay đổi duy nhất Vite cần. Cookie và các thay đổi được đẩy đều đi qua nó.
- **Trên môi trường thật**, hãy phục vụ thứ nó đã dựng: `server.spa("web/dist")`.
- `Long` là `number` trong trang, chính xác đến 2^53.

<!-- en: 55837c9d2d -->
## Phục vụ trang

`server.spa(directory)` phục vụ các tệp của ứng dụng, và `index.html` cho mọi địa chỉ mà trang tự định tuyến. Tải lại `/todos/7` vẫn hoạt động.

- Chỉ lần tải trang mới nhận `index.html`. Script bị thiếu và đường dẫn API không tồn tại vẫn là 404.
- `index.html` được gửi với `Cache-Control: no-cache`, nên phiên bản mới hiện ra ngay.
- Script và style được gửi ở dạng nén, và trình duyệt đã có chúng sẽ nhận 304.

<!-- en: 15c32cc640 -->
## Đẩy thay đổi tới trang

```onion
val changes = api.events("/changes", Todo::doc())
changes.send(todo)               // to every page listening
```

Một phép kiểm tra quyết định ai được lắng nghe: `api.events("/changes", Todo::doc()) { req -> logins.require(req) }`. Khi có truy vấn, phép kiểm tra nhận nó: `api.events("/changes", Todo::doc(), Search::doc()) { req, search -> ... }`.

```javascript
const stop = api.subscribe("/changes", (todo) => show(todo), {
  onOpen: async () => showAll(await api.get("/todos")),
});
```

- Nó dùng WebSocket, nên ứng dụng có thể mở trong bao nhiêu thẻ cũng được. Client tự kết nối lại sau khi bị ngắt.
- Khi proxy không cho WebSocket đi qua, client dùng server-sent events thay thế. Lúc đó, qua HTTP thường, trình duyệt mở tối đa sáu kết nối tới một máy chủ, tính chung mọi thẻ. Hãy cho WebSocket đi qua proxy, hoặc để proxy dùng HTTP/2.
- Những gì được gửi trong lúc bị ngắt sẽ không được gửi lại. Hãy tải trạng thái hiện tại trong `onOpen`.
- Trang quá chậm để theo kịp sẽ bị ngắt kết nối, và không bao giờ làm chậm các trang khác.
- `onLost` được gọi khi kết nối bị ngắt, để báo cho người dùng.

<!-- en: c062207329 -->
### Phòng, và ai đang ở trong đó

Một luồng sự kiện phục vụ nhiều phòng. Hãy nêu phòng trong đường dẫn và cho biết ai nhận một giá trị:

```onion
val changes = api.events("/rooms/:id/changes", Change::doc())
changes.onOpen { page -> page.send(stateOf(page.param("id"))) }      // to this page only
changes.onClose { page -> println("left " + page.param("id")) }
changes.send(change) { page -> page.param("id") == room }
```

- `onOpen` cũng chạy sau mỗi lần bị ngắt, nên trang nhận trạng thái ở đó không cần yêu cầu nào khác.
- Để không bỏ sót thay đổi nào, hãy giữ cùng một khóa trong `onOpen` và ở nơi các thay đổi được thực hiện và gửi đi.
- `page.request()` là yêu cầu mà trang dùng để lắng nghe, để lấy cookie hoặc truy vấn của nó.
- Trang bị đóng được nhận ra ngay. Trang bị đứt mạng được nhận ra trong vòng nửa phút.

[`dogfood/sheet`](https://github.com/onion-lang/onion/tree/main/dogfood/sheet), một bảng tính nhiều người cùng sửa một lúc, được xây trên cơ chế này.

<!-- en: e719608b03 -->
### Thông điệp từ trang

Trang gửi bằng `api.post`, thứ được kiểm tra và trả lời. Với giao thức của riêng bạn, chẳng hạn của một trò chơi hay một client sẵn có, có WebSocket thuần:

```onion
server.webSocket("/rooms/:id") { socket ->
  val room = rooms.find(socket.param("id"))
  room.add(socket)
  socket.onText { text -> room.tell(text) }
  socket.onClose { room.remove(socket) }
}
```

Chi tiết nằm ở `Server` trong [thư viện chuẩn](../reference/stdlib.md#server).

<!-- en: aa0502096b -->
## Bộ lọc

Bộ lọc chạy bao quanh mỗi yêu cầu, để ghi log hoặc áp dụng quy tắc truy cập:

```onion
server.use { req, next ->
  if req.path().startsWith("/api/admin") && !isAdmin(req) {
    throw Server::failure(403, "admins only")
  }
  next.handle(req)
}
```

Bộ lọc được thêm đầu tiên là bộ lọc ngoài cùng.

<!-- en: c1a67834a5 -->
## Yêu cầu giữa các nguồn khác nhau

- **CSRF:** API từ chối `POST`, `PUT`, `PATCH` hoặc `DELETE` do trang của một trang web khác gửi. Trình duyệt cho biết yêu cầu đến từ đâu, nên không cần token.
- **CORS:** `api.allowOrigin("https://app.example.com")` cho phép ứng dụng được phục vụ từ nơi khác. Trong trang, hãy dùng `createClient({ baseUrl: "https://api.example.com" })`.
- Các quy tắc này áp dụng cho những đường dẫn dưới tiền tố của API. Chúng không áp dụng cho các route ở nơi khác.
