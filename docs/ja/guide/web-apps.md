# Webアプリ

Onion は標準ライブラリだけで、シングルページアプリ（SPA）とその裏の JSON API を配信できます。
画面を描くのはブラウザです。サーバは record を扱います。

HTML テンプレート言語はありません。**record が契約です。** 入力を検証し、出力の形を決め、
画面側をチェックする TypeScript の型にもなります。

## 始め方

```bash
onion new --web shop
cd shop
onion run                  # http://localhost:8080/
onion test
```

API の `src/app.on`、画面の `web/`、テストができます。`onion init --web` は、今のディレクトリに同じものを
作ります。

## 完全なアプリ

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

`/api/client.js` はサーバが自分で作ります。Node.js もビルドも要りません。
即時更新と画面内ルーティングを含む大きめの例は
[`dogfood/todo-spa`](https://github.com/onion-lang/onion/tree/main/dogfood/todo-spa) にあります。

## ルート

ルートはメソッドとパスから始め、何を読み、何を返すかを続けて書きます。

| 書き方 | 意味 |
|---|---|
| `.takes(shape)` | 本文はこの record です。ハンドラの第 2 引数になります |
| `.returns(shape) { ... }` | この record を 200 で返します。`null` は 404 です |
| `.runs { ... }` | 本文なしの 204 を返します |

- shape は JSON の shape です。record に `shape doc = json` と書きます。`Todo::doc().list()` はその配列です。
- `case` つきの enum も shape を持てます。クライアントでは `type` で見分ける union になります（[shape](shapes.md#one-of-several)）。
- `req.longParam("id")` はパスから id を読みます。数値でなければ 404 です。
- `req.setCookie(Server::cookie("sid", token))` はレスポンスに Cookie を付けます。
- `server.get(...)` のようにサーバへ直接追加したルートも、API と並べて使えます。

## クエリパラメータ

本文と同じように、record で読みます。

```onion
record Search(text: String, page: Int?, tags: List[String]) { shape doc = json }

api.get("/todos").query(Search::doc()).returns(Todo::doc().list()) { req, search ->
  store.find(search.text(), search.page() ?: 1, search.tags())
}
```

```javascript
await api.get("/todos", { query: { text: "milk", tags: ["home", "today"] } });
```

- フィールドに使えるのは、スカラーとそのリストです。リストは `?tags=a&tags=b` のように、同じ名前を繰り返したものです。
- `T?` と、既定値のある項目は省略できます。省略したリストは空になります。
- 合わないものがあれば 422 です。誤ったパラメータはすべて名前つきで返ります。
- ほかのルートでは、`req.params(Search::doc())` が同じ record を読みます。

## エラー

| ステータス | 場面 |
|---|---|
| 400 | 本文が JSON でない、またはオブジェクトでない |
| 403 | 別オリジンのページが変更を求めた |
| 404 | ルートがない、またはハンドラが `null` を返した |
| 415 | 本文が `application/json` として送られていない |
| 422 | フィールドが誤っている。誤りはすべて名前つきで返る |
| 任意 | ハンドラが `Server::failure(status, message)` を投げた |

レスポンスは problem JSON（RFC 9457）です。クライアントはそれを、`status`・`message`・`errors` を持つ
`ApiError` に変えます。

独自の規則は record に書きます。そこで投げた `IllegalArgumentException` は、そのメッセージを持つ
422 になります。

```onion
record Draft(title: String) {
  shape doc = json
public:
  def this {
    if title.isBlank() { throw new IllegalArgumentException("a todo needs a title") }
  }
}
```

## ログイン

```onion
record Login(name: String, password: String) { shape doc = json }
record User(name: String) { shape doc = json }

val logins = new Sessions[String]()          // セッションが持つのはユーザー名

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

- `require(req)` はセッションの中身を返します。ログインしていなければ 401 です。`find(req)` は代わりに
  `null` を返します。
- `Hash::password(text)` は、新しいパスワードについて保存するテキストを作ります。わざと時間をかけます。
- 知らない名前のときは `checkPassword` に `null` を渡します。誤ったパスワードと同じ時間がかかるので、
  どの名前が存在するかは分かりません。
- Cookie が持つのは乱数のトークンだけで、画面のスクリプトからは読めません。HTTPS の後ろでは `Secure` が付きます。
- セッションは最後に使ってから 2 週間有効です。`lifetimeSeconds(n)` で変えられます。

### 試行回数を制限する

`take` は試行を 1 回数えます。上限を超えると、待ち時間を示す 429 を返します。

```onion
val tries = new RateLimit(10, 900L)          // 15 分に 10 回まで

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

- キーにアドレスを含めるので、他人が当てずっぽうを繰り返しても、本人は締め出されません。
- プロキシの後ろでは `server.behindProxy(true)` を呼びます。呼ばないと、全員がプロキシのアドレスになります。
- 回数はサーバごとにメモリで数えます。

### 再起動後もセッションを残す

セッションはメモリにあるので、再起動すると全員がログアウトします。データベースに置けば残ります。

```onion
val logins = new Sessions[String](Sessions::database(Db::pool("jdbc:h2:./app")))
```

- テーブル `onion_session` は、なければ作ります。期限切れのセッションは削除します。
- ほかの `Db` の使い方と同じく、データベースのドライバを依存関係に加えてください。
- `Sessions::database(db, User::doc())` は、テキストの代わりに record を保存します。

## TypeScript、React、Vue、Vite

`api.typescript()` は、型つきのクライアントモジュールを返します。アプリのソースに書き出してください。

```onion
Files::writeText("web/src/api.ts", api.typescript())
```

```javascript
import { api } from "./api";

const todos = await api.get("/todos");                       // Todo[]
await api.post("/todos", { body: { title: "milk" } });       // Draft と照合される
await api.delete("/todos/:id", { params: { id: 3 } });
await api.get("/todo");                                      // コンパイルできない
```

Onion の record でフィールド名を変えてファイルを書き直すと、画面側で直すべき場所を TypeScript
コンパイラがすべて挙げます。

- **開発中**は Vite に画面を配信させ、API の呼び出しを転送します。`vite.config.ts` に
  `server: { proxy: { "/api": { target: "http://localhost:8080", ws: true } } }` と書きます。
- `npm create vite@latest web -- --template react-ts` の後、Vite に必要な変更はこのプロキシの 1 行だけです。
  Cookie もサーバから送る変更も通ります。
- **本番**ではビルド結果を配信します。`server.spa("web/dist")` です。
- `Long` は画面では `number` です。正確に表せるのは 2^53 までです。

## OpenAPI

`api.openapi(title, version)` は、同じルートを OpenAPI 3.1 の文書にします。API の説明ページ、ほかの言語の
クライアント、ゲートウェイなどが読みます。

```onion
server.get("/openapi.json") { req -> Server::json(api.openapi("Todos", "1.0")) }
```

- record と enum は、それぞれの名前のスキーマになります。
- `Search::doc().describe("text", "Words to look for")` と書くと、文書に説明が入ります。
- エラーは、サーバが返す problem JSON として説明されます。
- このアドレスを開ける人は、API の全体を読めます。公開しない API では、確認を加えてください。

## 画面の配信

`server.spa(directory)` は、アプリのファイルと、画面が自分でルーティングするアドレスへの `index.html` を
配信します。`/todos/7` を再読み込みしても動きます。

- `index.html` を返すのはページの読み込みだけです。存在しないスクリプトや未知の API パスは 404 のままです。
- `index.html` には `Cache-Control: no-cache` が付きます。新しいリリースはすぐに反映されます。
- スクリプトやスタイルは圧縮して送ります。ブラウザーがすでに持っていれば、中身のない 304 を返します。

## 変更を画面へ送る

```onion
val changes = api.events("/changes", Todo::doc())
changes.send(todo)               // 聞いているすべてのページへ
```

誰が聞けるかは検査で決めます。`api.events("/changes", Todo::doc()) { req -> logins.require(req) }`

クエリも型つきで受け取れます。`api.events("/changes", Todo::doc(), Search::doc()) { req, search -> ... }`

```javascript
const stop = api.subscribe("/changes", (todo) => show(todo), {
  onOpen: async () => showAll(await api.get("/todos")),
});
```

- WebSocket を使うので、アプリをいくつのタブで開いても動きます。切断されると、クライアントがつなぎ直します。
- プロキシが WebSocket を通さない環境では、代わりに Server-Sent Events を使います。その場合、暗号化なしの
  HTTP では、ブラウザは 1 つのサーバーに全タブ合計で 6 本までしか接続しません。プロキシで WebSocket を通すか、
  HTTP/2 を使ってください。
- 切断中に送った値は再送しません。`onOpen` で現在の状態を読み込んでください。
- 受信が追いつかないページは切断します。ほかのページを待たせることはありません。
- 接続が切れると `onLost` が呼ばれます。利用者に知らせるために使います。

### 部屋と、そこにいる人

1 つのフィードで多くの部屋を扱えます。パスに部屋の名前を入れ、値を誰に送るかを指定します。

```onion
val changes = api.events("/rooms/:id/changes", Change::doc())
changes.onOpen { page -> page.send(stateOf(page.param("id"))) }      // このページだけへ
changes.onClose { page -> println("left " + page.param("id")) }
changes.send(change) { page -> page.param("id") == room }
```

- `onOpen` は切断から戻るたびに動きます。ここで状態を送れば、ページは別のリクエストを出さずに済みます。
- 変更を取りこぼさないためには、`onOpen` の中と、変更して送る場所とで、同じロックを取ってください。
- `page.request()` は、ページが接続に使ったリクエストです。Cookie やクエリを読めます。
- ページが閉じられたことには、すぐに気づきます。ネットワークが切れた場合は 30 秒以内に気づきます。

多人数で同時に編集する表計算
[`dogfood/sheet`](https://github.com/onion-lang/onion/tree/main/dogfood/sheet) は、この機能で作っています。

### 画面からのメッセージ

画面から送るときは `api.post` を使います。内容が検査され、返事も届きます。ゲームや既存のクライアントのように
独自のプロトコルが要るときは、WebSocket をそのまま使えます。

```onion
server.webSocket("/rooms/:id") { socket ->
  val room = rooms.find(socket.param("id"))
  room.add(socket)
  socket.onText { text -> room.tell(text) }
  socket.onClose { room.remove(socket) }
}
```

詳しくは[標準ライブラリ](../reference/stdlib.md#server)の `Server` にあります。

## フィルタ

フィルタはすべてのリクエストの前後で動きます。ログやアクセス制限に使います。

```onion
server.use { req, next ->
  if req.path().startsWith("/api/admin") && !isAdmin(req) {
    throw Server::failure(403, "admins only")
  }
  next.handle(req)
}
```

最初に追加したフィルタがいちばん外側です。

## 別オリジンからのリクエスト

- **CSRF:** 別サイトのページからの `POST`・`PUT`・`PATCH`・`DELETE` を API は拒否します。リクエストの
  出どころはブラウザが知らせるので、トークンは要りません。
- **CORS:** `api.allowOrigin("https://app.example.com")` は、別の場所から配信するアプリを許可します。
  画面側では `createClient({ baseUrl: "https://api.example.com" })` を使います。
- この規則が及ぶのは API の接頭辞以下のパスだけです。ほかのルートには及びません。
